import crypto from "node:crypto";
import { normalizeSectionType } from "./sectionMembershipModule.mjs";

/**
 * Shared LiveKit / WebRTC / actor authorization primitives used independently by both
 * `audioRoomModule.mjs` and `videoRoomModule.mjs`, preventing false coupling between
 * optional `live_audio_rooms` and `live_video_rooms` backend feature modules.
 */

// LiveKit protobuf TrackSource enum values (livekit_models.proto)
const LIVEKIT_TRACK_SOURCE_CODES = Object.freeze({
  unknown: 0,
  camera: 1,
  microphone: 2,
  screen_share: 3,
  screen_share_audio: 4,
});

export function mapPublishSourcesToLiveKitCodes(sources = []) {
  if (!Array.isArray(sources)) return [];
  const codes = [];
  for (const item of sources) {
    const key = String(item || "").trim().toLowerCase();
    const code = LIVEKIT_TRACK_SOURCE_CODES[key];
    if (typeof code === "number" && code > 0 && !codes.includes(code)) {
      codes.push(code);
    }
  }
  return codes;
}

export function resolveIceServersFromEnv(env = process.env) {
  const rawJson = String(env.WEBRTC_ICE_SERVERS_JSON || "").trim();
  if (rawJson) {
    try {
      const parsed = JSON.parse(rawJson);
      if (Array.isArray(parsed) && parsed.length > 0) return parsed;
    } catch {
      // ignore invalid override
    }
  }
  const stunUrl = String(env.WEBRTC_STUN_URL || "stun:stun.l.google.com:19302").trim();
  const servers = [{ urls: [stunUrl] }];
  const turnUrl = String(env.WEBRTC_TURN_URL || "").trim();
  if (turnUrl) {
    const entry = { urls: [turnUrl] };
    if (env.WEBRTC_TURN_USERNAME) entry.username = String(env.WEBRTC_TURN_USERNAME);
    if (env.WEBRTC_TURN_CREDENTIAL) entry.credential = String(env.WEBRTC_TURN_CREDENTIAL);
    servers.push(entry);
  }
  return servers;
}

function isDisallowedHostForPublicClient(hostname, isProd) {
  const host = String(hostname || "").trim().toLowerCase().replace(/^\[|\]$/g, "");
  if (!host) return true;
  if (
    host === "localhost" ||
    host === "127.0.0.1" ||
    host === "0.0.0.0" ||
    host === "::1" ||
    host.endsWith(".local") ||
    host.endsWith(".internal")
  ) {
    return true;
  }
  if (isProd) {
    // Reject private RFC1918 & link-local addresses in production client URLs
    if (
      host.startsWith("10.") ||
      host.startsWith("192.168.") ||
      host.startsWith("169.254.") ||
      /^172\.(1[6-9]|2\d|3[0-1])\./.test(host)
    ) {
      return true;
    }
  }
  return false;
}

export function resolvePublicLiveKitUrl(env = process.env) {
  const isProd = String(env.NODE_ENV || "").trim().toLowerCase() === "production";
  const candidates = [
    String(env.LIVEKIT_PUBLIC_WSS_URL || "").trim(),
    String(env.LIVEKIT_SFU_URL || "").trim(),
    String(env.LIVEKIT_URL || "").trim(),
  ].filter(Boolean);

  for (const raw of candidates) {
    let parsed;
    try {
      parsed = new URL(raw);
    } catch {
      continue;
    }
    const protocol = parsed.protocol.toLowerCase();
    if (isProd) {
      if (protocol !== "wss:") continue;
    } else {
      if (protocol !== "wss:" && protocol !== "ws:") continue;
    }
    if (isDisallowedHostForPublicClient(parsed.hostname, isProd)) continue;
    return raw.replace(/\/+$/, "");
  }
  return "";
}

export function mintLiveKitAccessToken({
  apiKey,
  apiSecret,
  roomName,
  identity,
  name = "",
  canPublish = false,
  canSubscribe = true,
  canPublishData = true,
  canPublishSources = null,
  ttlSeconds = 3600,
  nowMs = Date.now(),
}) {
  if (!apiKey || !apiSecret) return "";
  const nowSec = Math.floor(nowMs / 1000);
  const resolvedSources = Array.isArray(canPublishSources)
    ? canPublishSources
    : canPublish
      ? ["microphone"]
      : [];
  const payload = {
    iss: apiKey,
    sub: identity,
    nbf: nowSec - 10,
    exp: nowSec + ttlSeconds,
    name: name || identity,
    video: {
      room: roomName,
      roomJoin: true,
      canPublish: Boolean(canPublish),
      canSubscribe: Boolean(canSubscribe),
      canPublishData: Boolean(canPublishData),
      canPublishSources: resolvedSources,
    },
  };
  const headerB64 = Buffer.from(JSON.stringify({ alg: "HS256", typ: "JWT" }), "utf8").toString("base64url");
  const bodyB64 = Buffer.from(JSON.stringify(payload), "utf8").toString("base64url");
  const sig = crypto.createHmac("sha256", apiSecret).update(`${headerB64}.${bodyB64}`).digest("base64url");
  return `${headerB64}.${bodyB64}.${sig}`;
}

export async function syncLiveKitParticipantPermissions({
  livekitUrl = process.env.LIVEKIT_URL || "",
  apiKey = process.env.LIVEKIT_API_KEY || "",
  apiSecret = process.env.LIVEKIT_API_SECRET || "",
  roomName,
  identity,
  canPublish,
  canPublishSources = null,
  kick = false,
  endRoom = false,
  fetchImpl = fetch,
}) {
  const cleanUrl = String(livekitUrl || "").trim().replace(/^wss:/i, "https:").replace(/^ws:/i, "http:").replace(/\/+$/, "");
  if (!cleanUrl || !apiKey || !apiSecret || !roomName) return { configured: false };
  const token = mintLiveKitAccessToken({
    apiKey,
    apiSecret,
    roomName,
    identity: "btmo-backend-controller",
    canPublish: false,
    canSubscribe: false,
  });
  const headers = {
    Authorization: `Bearer ${token}`,
    "Content-Type": "application/json",
  };
  try {
    if (endRoom) {
      await fetchImpl(`${cleanUrl}/twirp/livekit.RoomService/DeleteRoom`, {
        method: "POST",
        headers,
        body: JSON.stringify({ room: roomName }),
      });
      return { configured: true, ok: true };
    }
    if (kick && identity) {
      await fetchImpl(`${cleanUrl}/twirp/livekit.RoomService/RemoveParticipant`, {
        method: "POST",
        headers,
        body: JSON.stringify({ room: roomName, identity }),
      });
      return { configured: true, ok: true };
    }
    if (identity) {
      const effectiveSourceNames = Array.isArray(canPublishSources)
        ? canPublishSources
        : canPublish
          ? ["microphone"]
          : [];
      const sourceCodes = mapPublishSourcesToLiveKitCodes(effectiveSourceNames);
      await fetchImpl(`${cleanUrl}/twirp/livekit.RoomService/UpdateParticipant`, {
        method: "POST",
        headers,
        body: JSON.stringify({
          room: roomName,
          identity,
          permission: {
            canPublish: Boolean(canPublish) && sourceCodes.length > 0,
            canSubscribe: true,
            canPublishData: true,
            canPublishSources: sourceCodes,
          },
        }),
      });
    }
    return { configured: true, ok: true };
  } catch {
    return { configured: true, ok: false };
  }
}

export function buildActorInfo(auth) {
  if (!auth || !auth.ok) return null;
  const isAdmin = auth.audience === "admin";
  if (isAdmin && !auth.user) {
    const admin = auth.admin;
    if (!admin || typeof admin !== "object") return null;
    const username = String(admin.username || admin.id || "").trim();
    if (!username) return null;
    const role = String(admin.role || "Admin");
    return {
      userId: `admin:${username}`,
      displayName: admin.display_title || admin.displayTitle || username,
      userRole: role,
      isAdmin: true,
      isOwnerOrAdmin: ["Owner", "Admin", "OWNER", "ADMIN"].includes(role) || Boolean(admin.isPrimaryOwner),
      managedOrgId: admin.managed_organization_id ?? admin.managedOrganizationId ?? "",
      permissions: Array.isArray(admin.permissions) ? admin.permissions : [],
    };
  }
  const u = auth.user;
  if (!u || typeof u !== "object") return null;
  const uid = String(u.id || u.userId || "").trim();
  if (!uid) return null;
  const role = String(u.role || "USER");
  const isVerifiedStaff = isAdmin || ["Owner", "Admin", "OWNER", "ADMIN"].includes(role);
  return {
    userId: uid,
    displayName: u.full_name || u.fullName || u.displayName || u.phone || uid,
    userRole: role,
    isAdmin: isVerifiedStaff || role === "ORG_MANAGER" || role === "Org Manager",
    isOwnerOrAdmin: isVerifiedStaff,
    managedOrgId: u.managed_organization_id ?? u.managedOrganizationId ?? "",
    permissions: Array.isArray(u.permissions) ? u.permissions : [],
  };
}

export function canManageAudioRoom(actor, room) {
  if (!actor) return false;
  if (actor.isOwnerOrAdmin) return true;
  if (room && room.ownerUserId === actor.userId) return true;
  if (actor.userRole === "ORG_MANAGER" || actor.userRole === "Org Manager") {
    if (!actor.managedOrgId) return true;
    return (
      normalizeSectionType(room?.sectionType) === "ORGANIZATION" &&
      String(room?.sectionId || "") === String(actor.managedOrgId)
    );
  }
  return false;
}
