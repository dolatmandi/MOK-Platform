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

export const MIN_TURN_TTL_SECONDS = 12 * 3600; // 12 hours
export const MAX_TURN_TTL_SECONDS = 24 * 3600; // 24 hours
export const DEFAULT_TURN_TTL_SECONDS = 12 * 3600;

function isTruthyEnv(value) {
  const normalized = String(value || "").trim().toLowerCase();
  return normalized === "true" || normalized === "1" || normalized === "yes";
}

function clampTurnTtlSeconds(raw) {
  const parsed = Number.parseInt(String(raw ?? ""), 10);
  if (!Number.isFinite(parsed) || parsed <= 0) return DEFAULT_TURN_TTL_SECONDS;
  return Math.max(MIN_TURN_TTL_SECONDS, Math.min(MAX_TURN_TTL_SECONDS, parsed));
}

function sanitizeTurnUserId(userId) {
  const cleaned = String(userId || "mok_user")
    .trim()
    .replace(/[:\s\x00-\x1f\x7f]+/g, "_")
    .slice(0, 64);
  return cleaned || "mok_user";
}

/**
 * Generates standard coturn TURN REST API ephemeral credentials (`use-auth-secret`).
 * Formula:
 *   username   = "<unix_expiry_timestamp>:<user_id>"
 *   credential = Base64(HMAC-SHA1(TURN_SHARED_SECRET, username))
 * Never logs secrets or generated credentials.
 */
export function generateTurnRestCredentials({
  secret,
  userId = "mok_user",
  ttlSeconds = DEFAULT_TURN_TTL_SECONDS,
  nowMs = Date.now(),
}) {
  const cleanSecret = String(secret || "").trim();
  if (!cleanSecret) return null;
  const effectiveTtl = clampTurnTtlSeconds(ttlSeconds);
  const expiresAt = Math.floor(nowMs / 1000) + effectiveTtl;
  const safeUser = sanitizeTurnUserId(userId);
  const username = `${expiresAt}:${safeUser}`;
  const credential = crypto
    .createHmac("sha1", cleanSecret)
    .update(username, "utf8")
    .digest("base64");
  return {
    username,
    credential,
    ttlSeconds: effectiveTtl,
    expiresAt,
  };
}

function resolveTurnUrlsFromEnv(env = process.env) {
  const listRaw = String(env.TURN_URLS || "").trim();
  const singleRaw = String(env.TURN_URL || env.WEBRTC_TURN_URL || "").trim();
  const rawEntries = [];
  if (listRaw) {
    rawEntries.push(...listRaw.split(","));
  } else if (singleRaw) {
    rawEntries.push(...singleRaw.split(","));
  }
  const seen = new Set();
  const urls = [];
  for (const item of rawEntries) {
    const clean = String(item || "").trim();
    if (!clean) continue;
    const lower = clean.toLowerCase();
    if (!lower.startsWith("turn:") && !lower.startsWith("turns:")) continue;
    if (!seen.has(clean)) {
      seen.add(clean);
      urls.push(clean);
    }
  }
  // When only a bare turn:host:port URL without ?transport= is provided, expose both UDP and TCP
  // so mobile 4G/CGNAT networks blocking UDP can transparently fall back to TURN/TCP.
  if (urls.length === 1 && urls[0].toLowerCase().startsWith("turn:") && !urls[0].includes("?transport=")) {
    const base = urls[0];
    return [`${base}?transport=udp`, `${base}?transport=tcp`];
  }
  return urls;
}

export function isTurnConfigured(env = process.env) {
  if (isTruthyEnv(env.LIVEKIT_TURN_MANAGED_BY_SERVER)) return true;
  const turnUrls = resolveTurnUrlsFromEnv(env);
  if (turnUrls.length === 0) return false;
  if (String(env.TURN_SHARED_SECRET || "").trim()) return true;
  if (String(env.WEBRTC_TURN_USERNAME || "").trim() && String(env.WEBRTC_TURN_CREDENTIAL || "").trim()) {
    return true;
  }
  return false;
}

/**
 * Resolves unified ICE configuration for LiveKit & WebRTC clients.
 * Precedence:
 * 1) `WEBRTC_ICE_SERVERS_JSON` explicit override (legacy/custom setups)
 * 2) `TURN_SHARED_SECRET` + `TURN_URLS`/`TURN_URL`/`WEBRTC_TURN_URL` (TURN REST HMAC-SHA1)
 * 3) Static `WEBRTC_TURN_URL` + `WEBRTC_TURN_USERNAME` + `WEBRTC_TURN_CREDENTIAL`
 * 4) STUN-only fallback (`WEBRTC_STUN_URL`)
 *
 * When `forLiveKitSfu === true` and `LIVEKIT_TURN_MANAGED_BY_SERVER === "true"`, the backend
 * returns an empty `iceServers` array with `iceConfigSource: "LIVEKIT_SERVER"` so LiveKit Server's
 * own `JoinResponse.ice_servers` remains the single source of truth without duplicate conflicts.
 */
export function resolveIceConfigFromEnv(
  env = process.env,
  { userId = "mok_user", ttlSeconds = undefined, nowMs = Date.now(), forLiveKitSfu = false } = {}
) {
  const turnRealm = String(env.TURN_REALM || "").trim();
  const managedByLiveKit = isTruthyEnv(env.LIVEKIT_TURN_MANAGED_BY_SERVER);

  if (forLiveKitSfu && managedByLiveKit) {
    return {
      iceServers: [],
      iceTransportPolicy: "all",
      iceConfigSource: "LIVEKIT_SERVER",
      turnConfigured: true,
      turnExpiresAt: 0,
      turnTtlSeconds: 0,
      turnRealm,
    };
  }

  const rawJson = String(env.WEBRTC_ICE_SERVERS_JSON || "").trim();
  if (rawJson) {
    try {
      const parsed = JSON.parse(rawJson);
      if (Array.isArray(parsed) && parsed.length > 0) {
        const hasTurn = parsed.some((entry) => {
          const urls = Array.isArray(entry?.urls) ? entry.urls : [entry?.urls];
          return urls.some((u) => /^turns?:/i.test(String(u || "").trim()));
        });
        return {
          iceServers: parsed,
          iceTransportPolicy: "all",
          iceConfigSource: "STATIC_JSON",
          turnConfigured: hasTurn,
          turnExpiresAt: 0,
          turnTtlSeconds: 0,
          turnRealm,
        };
      }
    } catch {
      // ignore invalid override
    }
  }

  const stunUrl = String(env.WEBRTC_STUN_URL || "stun:stun.l.google.com:19302").trim();
  const servers = stunUrl ? [{ urls: [stunUrl] }] : [];
  const turnUrls = resolveTurnUrlsFromEnv(env);
  const sharedSecret = String(env.TURN_SHARED_SECRET || "").trim();

  if (turnUrls.length > 0 && sharedSecret) {
    const creds = generateTurnRestCredentials({
      secret: sharedSecret,
      userId,
      ttlSeconds: ttlSeconds ?? env.TURN_TTL_SECONDS,
      nowMs,
    });
    if (creds) {
      servers.push({
        urls: turnUrls,
        username: creds.username,
        credential: creds.credential,
      });
      return {
        iceServers: servers,
        iceTransportPolicy: "all",
        iceConfigSource: "BACKEND_TURN_REST",
        turnConfigured: true,
        turnExpiresAt: creds.expiresAt,
        turnTtlSeconds: creds.ttlSeconds,
        turnRealm,
      };
    }
  }

  if (turnUrls.length > 0) {
    const entry = { urls: turnUrls };
    if (env.WEBRTC_TURN_USERNAME) entry.username = String(env.WEBRTC_TURN_USERNAME);
    if (env.WEBRTC_TURN_CREDENTIAL) entry.credential = String(env.WEBRTC_TURN_CREDENTIAL);
    servers.push(entry);
    return {
      iceServers: servers,
      iceTransportPolicy: "all",
      iceConfigSource: "STATIC_ENV",
      turnConfigured: Boolean(env.WEBRTC_TURN_USERNAME && env.WEBRTC_TURN_CREDENTIAL),
      turnExpiresAt: 0,
      turnTtlSeconds: 0,
      turnRealm,
    };
  }

  return {
    iceServers: servers,
    iceTransportPolicy: "all",
    iceConfigSource: "STUN_ONLY",
    turnConfigured: false,
    turnExpiresAt: 0,
    turnTtlSeconds: 0,
    turnRealm,
  };
}

export function resolveIceServersFromEnv(env = process.env, options = {}) {
  return resolveIceConfigFromEnv(env, options).iceServers;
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

function isIpv4Literal(hostname) {
  const host = String(hostname || "").trim();
  const parts = host.split(".");
  if (parts.length !== 4) return false;
  return parts.every((p) => /^\d{1,3}$/.test(p) && Number(p) >= 0 && Number(p) <= 255);
}

export function resolvePublicLiveKitUrl(env = process.env) {
  const isProd = String(env.NODE_ENV || "").trim().toLowerCase() === "production";
  const allowInsecureIpWs = isTruthyEnv(env.LIVEKIT_ALLOW_INSECURE_IP_WS);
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
    if (isDisallowedHostForPublicClient(parsed.hostname, isProd)) continue;
    if (isProd) {
      if (protocol === "wss:") {
        return raw.replace(/\/+$/, "");
      }
      // Explicit operator opt-in strictly for direct public-IP deployments without a TLS domain yet
      // (intended for Native Android only; browsers require WSS/HTTPS).
      if (protocol === "ws:" && allowInsecureIpWs && isIpv4Literal(parsed.hostname)) {
        return raw.replace(/\/+$/, "");
      }
      continue;
    }
    if (protocol !== "wss:" && protocol !== "ws:") continue;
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
  roomAdmin = false,
  roomCreate = false,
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
  const videoGrant = {
    room: roomName,
    roomJoin: true,
    canPublish: Boolean(canPublish),
    canSubscribe: Boolean(canSubscribe),
    canPublishData: Boolean(canPublishData),
    canPublishSources: resolvedSources,
  };
  if (roomAdmin) videoGrant.roomAdmin = true;
  if (roomCreate) videoGrant.roomCreate = true;
  const payload = {
    iss: apiKey,
    sub: identity,
    nbf: nowSec - 10,
    exp: nowSec + ttlSeconds,
    name: name || identity,
    video: videoGrant,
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
  // Backend-only controller token: LiveKit RoomService (DeleteRoom, RemoveParticipant,
  // UpdateParticipant) requires roomAdmin/roomCreate grants. Never expose these on client tokens.
  const token = mintLiveKitAccessToken({
    apiKey,
    apiSecret,
    roomName,
    identity: "btmo-backend-controller",
    canPublish: false,
    canSubscribe: false,
    canPublishData: false,
    canPublishSources: [],
    roomAdmin: true,
    roomCreate: true,
    ttlSeconds: 120,
  });
  const headers = {
    Authorization: `Bearer ${token}`,
    "Content-Type": "application/json",
  };
  try {
    let res = null;
    let rpcName = "";
    if (endRoom) {
      rpcName = "DeleteRoom";
      res = await fetchImpl(`${cleanUrl}/twirp/livekit.RoomService/DeleteRoom`, {
        method: "POST",
        headers,
        body: JSON.stringify({ room: roomName }),
      });
    } else if (kick && identity) {
      rpcName = "RemoveParticipant";
      res = await fetchImpl(`${cleanUrl}/twirp/livekit.RoomService/RemoveParticipant`, {
        method: "POST",
        headers,
        body: JSON.stringify({ room: roomName, identity }),
      });
    } else if (identity) {
      rpcName = "UpdateParticipant";
      const effectiveSourceNames = Array.isArray(canPublishSources)
        ? canPublishSources
        : canPublish
          ? ["microphone"]
          : [];
      const sourceCodes = mapPublishSourcesToLiveKitCodes(effectiveSourceNames);
      res = await fetchImpl(`${cleanUrl}/twirp/livekit.RoomService/UpdateParticipant`, {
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
    if (res && typeof res.ok === "boolean" && !res.ok) {
      const status = typeof res.status === "number" ? res.status : 0;
      console.warn(`[liveMediaCore] RoomService.${rpcName} rejected room=${roomName} status=${status}`);
      return { configured: true, ok: false, status };
    }
    return { configured: true, ok: true, status: res && typeof res.status === "number" ? res.status : 200 };
  } catch (err) {
    console.warn(`[liveMediaCore] RoomService error room=${roomName} err=${err?.name || "Error"}`);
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
