import { hasActiveMembershipInSection, normalizeSectionType } from "./sectionMembershipModule.mjs";
import {
  buildActorInfo,
  canManageAudioRoom,
  mapPublishSourcesToLiveKitCodes,
  mintLiveKitAccessToken,
  resolveIceConfigFromEnv,
  resolveIceServersFromEnv,
  resolvePublicLiveKitUrl,
  syncLiveKitParticipantPermissions,
} from "./liveMediaCore.mjs";

export {
  buildActorInfo,
  canManageAudioRoom,
  mapPublishSourcesToLiveKitCodes,
  mintLiveKitAccessToken,
  resolveIceConfigFromEnv,
  resolveIceServersFromEnv,
  resolvePublicLiveKitUrl,
  syncLiveKitParticipantPermissions,
};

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
  const sfuRoomName = room.sfuRoomName || room.sfu_room_name || room.id;
  const canPublish = Boolean(participant.canSpeak) && !Boolean(participant.isServerMuted);

  const livekitPublicUrl = resolvePublicLiveKitUrl(process.env);
  const livekitKey = String(process.env.LIVEKIT_API_KEY || "").trim();
  const livekitSecret = String(process.env.LIVEKIT_API_SECRET || "").trim();
  const useLiveKit = Boolean(livekitPublicUrl && livekitKey && livekitSecret);
  const iceConfig = resolveIceConfigFromEnv(process.env, {
    userId: participant.userId,
    nowMs,
    forLiveKitSfu: useLiveKit,
  });

  if (useLiveKit) {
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
      iceServers: iceConfig.iceServers,
      iceTransportPolicy: iceConfig.iceTransportPolicy,
      iceConfigSource: iceConfig.iceConfigSource,
      turnConfigured: iceConfig.turnConfigured,
      turnExpiresAt: iceConfig.turnExpiresAt,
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
    iceServers: iceConfig.iceServers,
    iceTransportPolicy: iceConfig.iceTransportPolicy,
    iceConfigSource: iceConfig.iceConfigSource,
    turnConfigured: iceConfig.turnConfigured,
    turnExpiresAt: iceConfig.turnExpiresAt,
    signalingPath: "/ws/audio-rooms",
  };
}
