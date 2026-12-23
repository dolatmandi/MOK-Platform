import crypto from "node:crypto";
import { hasActiveMembershipInSection, normalizeSectionType } from "./sectionMembershipModule.mjs";

export const AUDIO_ROOM_ACCESS_LEVELS = Object.freeze(["PUBLIC", "PRIVATE", "ADMINISTRATIVE"]);
export const AUDIO_ROOM_STATUSES = Object.freeze(["ACTIVE", "ENDED"]);
export const AUDIO_PARTICIPANT_ROLES = Object.freeze(["OWNER", "MODERATOR", "SPEAKER", "LISTENER"]);
export const AUDIO_MODERATION_ACTIONS = Object.freeze([
  "APPROVE_SPEAK",
  "DENY_SPEAK",
  "MUTE",
  "UNMUTE",
  "REVOKE_SPEAK",
  "KICK",
  "END_ROOM",
]);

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

export function resolvePublicLiveKitUrl(env = process.env) {
  const isProd = String(env.NODE_ENV || "").trim().toLowerCase() === "production";
  const candidates = [
    String(env.LIVEKIT_PUBLIC_WSS_URL || "").trim(),
    String(env.LIVEKIT_SFU_URL || "").trim(),
    String(env.LIVEKIT_URL || "").trim(),
  ].filter(Boolean);

  for (const raw of candidates) {
    const lower = raw.toLowerCase();
    const isLoopback = lower.includes("127.0.0.1") || lower.includes("://localhost") || lower.includes("0.0.0.0");
    if (isLoopback) continue;
    if (isProd && lower.startsWith("ws://")) continue;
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
      await fetchImpl(`${cleanUrl}/twirp/livekit.RoomService/UpdateParticipant`, {
        method: "POST",
        headers,
        body: JSON.stringify({
          room: roomName,
          identity,
          permission: {
            canPublish: Boolean(canPublish),
            canSubscribe: true,
            canPublishData: true,
            canPublishSources: canPublish ? [1] : [],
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
  if (
    actor.userRole === "ORG_MANAGER" ||
    actor.userRole === "Org Manager"
  ) {
    if (!actor.managedOrgId) return true;
    return (
      normalizeSectionType(room?.sectionType) === "ORGANIZATION" &&
      String(room?.sectionId || "") === String(actor.managedOrgId)
    );
  }
  return false;
}

export function evaluateRoomJoinAuthorization({ actor, room, sectionMemberships = [], legacyOrgMemberships = [] }) {
  if (!actor) {
    return { ok: false, status: 401, code: "UNAUTHORIZED", message: "لطفاً ابتدا وارد حساب کاربری خود شوید." };
  }
  if (!room) {
    return { ok: false, status: 404, code: "ROOM_NOT_FOUND", message: "اتاق کنفرانس صوتی یافت نشد." };
  }
  if (String(room.status || "ACTIVE").toUpperCase() === "ENDED") {
    return { ok: false, status: 410, code: "ROOM_ENDED", message: "این جلسه صوتی به پایان رسیده است." };
  }

  const accessLevel = String(room.accessLevel || "PUBLIC").toUpperCase();
  const sType = normalizeSectionType(room.sectionType);
  const sId = String(room.sectionId || "").trim();

  if (canManageAudioRoom(actor, room)) {
    return { ok: true, isModerator: true };
  }

  if (accessLevel === "ADMINISTRATIVE") {
    return {
      ok: false,
      status: 403,
      code: "ADMIN_ROOM_ONLY",
      message: "این اتاق کنفرانس صوتی منحصراً ویژه مدیران مجاز است.",
    };
  }

  // Check section suspension/membership isolation if tied to a section
  if (sType && sId) {
    const check = hasActiveMembershipInSection(sectionMemberships, actor.userId, sType, sId);
    if (check.isSuspended) {
      return {
        ok: false,
        status: 403,
        code: "SECTION_MEMBERSHIP_SUSPENDED",
        message: "عضویت شما در این بخش معلق یا لغو شده و امکان ورود به اتاق صوتی وجود ندارد.",
      };
    }
    let hasSectionAccess = check.hasAccess;
    if (!hasSectionAccess && sType === "ORGANIZATION") {
      hasSectionAccess = (legacyOrgMemberships || []).some(
        (m) =>
          String(m.userId || m.user_id || "") === actor.userId &&
          String(m.organizationId || m.organization_id || "") === sId &&
          String(m.status || "").toUpperCase() === "APPROVED"
      );
    }
    if (accessLevel === "PRIVATE" && !hasSectionAccess) {
      return {
        ok: false,
        status: 403,
        code: "PRIVATE_ROOM_MEMBERS_ONLY",
        message: "ورود به این اتاق صوتی خصوصی نیازمند عضویت فعال و تأییدشده در همین بخش است.",
      };
    }
  } else if (accessLevel === "PRIVATE" && !actor.isAdmin) {
    return {
      ok: false,
      status: 403,
      code: "PRIVATE_ROOM_MEMBERS_ONLY",
      message: "دسترسی به این اتاق صوتی خصوصی محدود شده است.",
    };
  }

  return { ok: true, isModerator: false };
}

export function formatAudioRoom(roomRow, participants = []) {
  if (!roomRow) return null;
  const activeParticipants = (participants || []).filter((p) => !p.is_kicked && !p.isKicked);
  const speakers = activeParticipants.filter((p) => Boolean(p.can_speak ?? p.canSpeak));
  const listeners = activeParticipants.filter((p) => !Boolean(p.can_speak ?? p.canSpeak));
  const speakQueue = activeParticipants
    .filter((p) => Boolean(p.hand_raised ?? p.handRaised) && !Boolean(p.can_speak ?? p.canSpeak))
    .sort((a, b) => String(a.hand_raised_at || a.handRaisedAt || "").localeCompare(String(b.hand_raised_at || b.handRaisedAt || "")));

  return {
    id: roomRow.id,
    title: roomRow.title,
    description: roomRow.description || "",
    sectionType: roomRow.section_type || roomRow.sectionType || "GENERAL",
    sectionId: roomRow.section_id || roomRow.sectionId || "",
    sectionTitle: roomRow.section_title || roomRow.sectionTitle || "",
    accessLevel: String(roomRow.access_level || roomRow.accessLevel || "PUBLIC").toUpperCase(),
    status: String(roomRow.status || "ACTIVE").toUpperCase(),
    ownerUserId: roomRow.owner_user_id || roomRow.ownerUserId || "",
    ownerName: roomRow.owner_name || roomRow.ownerName || "",
    sfuRoomName: roomRow.sfu_room_name || roomRow.sfuRoomName || roomRow.id,
    createdAt: roomRow.created_at || roomRow.createdAt || "",
    endedAt: roomRow.ended_at || roomRow.endedAt || "",
    participants: activeParticipants.map(formatAudioParticipant),
    speakersCount: speakers.length,
    listenersCount: listeners.length,
    speakQueueCount: speakQueue.length,
  };
}

export function formatAudioParticipant(p) {
  if (!p) return null;
  const canSpeak = Boolean(p.can_speak ?? p.canSpeak);
  const isServerMuted = Boolean(p.is_server_muted ?? p.isServerMuted);
  const rawMicOn = Boolean(p.is_mic_on ?? p.isMicOn);
  return {
    id: p.id,
    roomId: p.room_id || p.roomId || "",
    userId: p.user_id || p.userId || "",
    displayName: p.display_name || p.displayName || "",
    userRole: p.user_role || p.userRole || "USER",
    roomRole: p.room_role || p.roomRole || (canSpeak ? "SPEAKER" : "LISTENER"),
    canSpeak,
    isMicOn: canSpeak && !isServerMuted && rawMicOn,
    isServerMuted,
    handRaised: Boolean(p.hand_raised ?? p.handRaised),
    handRaisedAt: p.hand_raised_at || p.handRaisedAt || "",
    isKicked: Boolean(p.is_kicked ?? p.isKicked),
    connectionState: p.connection_state || p.connectionState || "CONNECTED",
    joinedAt: p.joined_at || p.joinedAt || "",
  };
}

export function buildSfuSessionCredentials({ room, participant, tokenSecret, nowMs = Date.now() }) {
  const iceServers = resolveIceServersFromEnv(process.env);
  const sfuRoomName = room.sfuRoomName || room.sfu_room_name || room.id;
  const canPublish = Boolean(participant.canSpeak) && !Boolean(participant.isServerMuted);

  const livekitPublicUrl = resolvePublicLiveKitUrl(process.env);
  const livekitKey = String(process.env.LIVEKIT_API_KEY || "").trim();
  const livekitSecret = String(process.env.LIVEKIT_API_SECRET || "").trim();

  if (livekitPublicUrl && livekitKey && livekitSecret) {
    const sfuToken = mintLiveKitAccessToken({
      apiKey: livekitKey,
      apiSecret: livekitSecret,
      roomName: sfuRoomName,
      identity: participant.userId,
      name: participant.displayName,
      canPublish,
      canSubscribe: true,
      canPublishData: true,
      canPublishSources: canPublish ? ["microphone"] : [],
      nowMs,
    });
    return {
      sfuMode: "LIVEKIT_SFU",
      sfuUrl: livekitPublicUrl,
      sfuRoomName,
      sfuToken,
      canPublish,
      canPublishSources: canPublish ? ["microphone"] : [],
      iceServers,
      signalingPath: "/ws/audio-rooms",
    };
  }

  const sigPayload = Buffer.from(
    JSON.stringify({
      rid: room.id,
      uid: participant.userId,
      canPublish,
      exp: nowMs + 6 * 3600 * 1000,
    }),
    "utf8"
  ).toString("base64url");
  const sig = crypto.createHmac("sha256", tokenSecret || "mok-sfu-secret").update(sigPayload).digest("base64url");

  return {
    sfuMode: "WEBRTC_SFU_SIGNALING",
    sfuUrl: "",
    sfuRoomName,
    sfuToken: `${sigPayload}.${sig}`,
    canPublish,
    iceServers,
    signalingPath: "/ws/audio-rooms",
  };
}
