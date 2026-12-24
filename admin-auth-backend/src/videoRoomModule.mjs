import crypto from "node:crypto";
import {
  buildActorInfo,
  canManageAudioRoom,
  mintLiveKitAccessToken,
  resolveIceConfigFromEnv,
  resolvePublicLiveKitUrl,
  syncLiveKitParticipantPermissions,
} from "./liveMediaCore.mjs";
import { hasActiveMembershipInSection, normalizeSectionType } from "./sectionMembershipModule.mjs";

export const VIDEO_ROOM_TYPES = Object.freeze(["AUDIO", "VIDEO"]);
export const VIDEO_QUALITY_PRESETS = Object.freeze(["720p30", "480p30", "360p15"]);
export const VIDEO_ROOM_STATUSES = Object.freeze(["SCHEDULED", "ACTIVE", "ENDED"]);
export const VIDEO_MODERATION_ACTIONS = Object.freeze([
  "APPROVE_SPEAK",
  "PROMOTE_PUBLISHER",
  "DENY_SPEAK",
  "DEMOTE_VIEWER",
  "MUTE",
  "UNMUTE",
  "DISABLE_CAMERA",
  "ALLOW_CAMERA",
  "KICK",
  "END_ROOM",
]);

function genId(prefix) {
  return `${prefix}_${Date.now().toString(36)}_${crypto.randomBytes(4).toString("hex")}`;
}

function ensureLiveVideoStore(state) {
  if (!state || typeof state !== "object") throw new Error("INVALID_STATE_CONTAINER");
  if (!Array.isArray(state.liveVideoRooms)) state.liveVideoRooms = [];
  if (!Array.isArray(state.liveVideoParticipants)) state.liveVideoParticipants = [];
  if (!Array.isArray(state.liveVideoAuditLogs)) state.liveVideoAuditLogs = [];
  return state;
}

function appendVideoAudit(authService, { actor, roomId, action, summary, targetUserId = "", meta = null, nowMs = Date.now() }) {
  const s = ensureLiveVideoStore(authService.state);
  const entry = {
    id: genId("vr_audit"),
    roomId: String(roomId || ""),
    actorUserId: actor?.userId || "system",
    actorDisplayName: actor?.displayName || "system",
    action: String(action || ""),
    targetUserId: String(targetUserId || ""),
    summary: String(summary || ""),
    meta: meta || null,
    createdAt: new Date(nowMs).toISOString(),
  };
  s.liveVideoAuditLogs.push(entry);
  if (s.liveVideoAuditLogs.length > 2000) {
    s.liveVideoAuditLogs = s.liveVideoAuditLogs.slice(-2000);
  }
  return entry;
}

function normalizeQualityPreset(raw) {
  const clean = String(raw || "720p30").trim().toLowerCase();
  if (clean === "480p30" || clean === "360p15" || clean === "720p30") return clean;
  return "720p30";
}

function resolveAllowedSources({ room, participant }) {
  if (!participant || !participant.canPublish || participant.isKicked) return [];
  const sources = [];
  if (!participant.isServerMuted) sources.push("microphone");
  if (
    room.roomType === "VIDEO" &&
    Boolean(room.allowCamera) &&
    !Boolean(participant.isCameraServerDisabled)
  ) {
    sources.push("camera");
  }
  if (
    room.roomType === "VIDEO" &&
    Boolean(room.allowScreenShare) &&
    Boolean(participant.canScreenShare)
  ) {
    sources.push("screen_share");
  }
  return sources;
}

function buildVideoSfuCredentials({ room, participant, tokenSecret, nowMs = Date.now() }) {
  const sfuRoomName = room.sfuRoomName || room.id;
  const canPublishSources = resolveAllowedSources({ room, participant });
  const canPublish = Boolean(participant.canPublish) && canPublishSources.length > 0;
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
      canPublishSources,
      nowMs,
    });
    return {
      sfuMode: "LIVEKIT_SFU",
      sfuUrl: livekitPublicUrl,
      sfuRoomName,
      sfuToken,
      canPublish,
      canSubscribe: true,
      canPublishData: true,
      canPublishSources,
      iceServers: iceConfig.iceServers,
      iceTransportPolicy: iceConfig.iceTransportPolicy,
      iceConfigSource: iceConfig.iceConfigSource,
      turnConfigured: iceConfig.turnConfigured,
      turnExpiresAt: iceConfig.turnExpiresAt,
      signalingPath: "/ws/live-rooms",
      videoQualityPreset: room.videoQualityPreset,
    };
  }

  const sigPayload = Buffer.from(
    JSON.stringify({
      rid: room.id,
      uid: participant.userId,
      canPublish,
      canPublishSources,
      exp: nowMs + 6 * 3600 * 1000,
    }),
    "utf8"
  ).toString("base64url");
  const sig = crypto.createHmac("sha256", tokenSecret || "mok-live-video-secret").update(sigPayload).digest("base64url");

  return {
    sfuMode: "WEBRTC_SFU_SIGNALING",
    sfuUrl: "",
    sfuRoomName,
    sfuToken: `${sigPayload}.${sig}`,
    canPublish,
    canSubscribe: true,
    canPublishData: true,
    canPublishSources,
    iceServers: iceConfig.iceServers,
    iceTransportPolicy: iceConfig.iceTransportPolicy,
    iceConfigSource: iceConfig.iceConfigSource,
    turnConfigured: iceConfig.turnConfigured,
    turnExpiresAt: iceConfig.turnExpiresAt,
    signalingPath: "/ws/live-rooms",
    videoQualityPreset: room.videoQualityPreset,
  };
}

function formatParticipant(p) {
  return {
    id: p.id,
    roomId: p.roomId,
    userId: p.userId,
    displayName: p.displayName,
    userRole: p.userRole || "USER",
    roomRole: p.roomRole || (p.canPublish ? "PUBLISHER" : "VIEWER"),
    canPublish: Boolean(p.canPublish),
    canScreenShare: Boolean(p.canScreenShare),
    isMicOn: Boolean(p.canPublish) && !Boolean(p.isServerMuted) && Boolean(p.isMicOn),
    isCameraOn: Boolean(p.canPublish) && !Boolean(p.isCameraServerDisabled) && Boolean(p.isCameraOn),
    isScreenSharing: Boolean(p.canPublish) && Boolean(p.canScreenShare) && Boolean(p.isScreenSharing),
    isServerMuted: Boolean(p.isServerMuted),
    isCameraServerDisabled: Boolean(p.isCameraServerDisabled),
    isSpeaking: Boolean(p.isSpeaking),
    handRaised: Boolean(p.handRaised),
    handRaisedAt: p.handRaisedAt || "",
    isKicked: Boolean(p.isKicked),
    networkQuality: p.networkQuality || "GOOD",
    connectionState: p.connectionState || "CONNECTED",
    joinedAt: p.joinedAt || "",
  };
}

function formatRoom(state, room) {
  const active = state.liveVideoParticipants.filter((p) => p.roomId === room.id && !p.isKicked && !p.leftAt);
  const publishers = active.filter((p) => p.canPublish);
  const speakQueue = active
    .filter((p) => p.handRaised && !p.canPublish)
    .sort((a, b) => String(a.handRaisedAt || "").localeCompare(String(b.handRaisedAt || "")));

  return {
    id: room.id,
    title: room.title,
    description: room.description || "",
    roomType: room.roomType,
    hallId: room.hallId || "",
    sectionType: room.sectionType || "HALL",
    sectionId: room.sectionId || "",
    sectionTitle: room.sectionTitle || "",
    accessLevel: room.accessLevel || "PUBLIC",
    allowCamera: Boolean(room.allowCamera),
    allowScreenShare: Boolean(room.allowScreenShare),
    maxVideoPublishers: Number(room.maxVideoPublishers) || 6,
    videoQualityPreset: normalizeQualityPreset(room.videoQualityPreset),
    capacity: Number(room.capacity) || 200,
    status: room.status,
    ownerUserId: room.ownerUserId,
    ownerName: room.ownerName,
    sfuRoomName: room.sfuRoomName,
    scheduledStartAt: room.scheduledStartAt || "",
    startedAt: room.startedAt || "",
    endedAt: room.endedAt || "",
    createdAt: room.createdAt,
    participantsCount: active.length,
    publishersCount: publishers.length,
    speakQueueCount: speakQueue.length,
    participants: active.map(formatParticipant),
  };
}

function canManageVideoRoom(actor, room) {
  if (!actor) return false;
  if (actor.isOwnerOrAdmin) return true;
  if (canManageAudioRoom(actor, room)) return true;
  const perms = Array.isArray(actor.permissions) ? actor.permissions.map((p) => String(p).toUpperCase()) : [];
  if (perms.includes("ALL") || perms.includes("*") || perms.includes("VENUES") || perms.includes("HALLS")) return true;
  return false;
}

function checkSectionAccess({ actor, room, state }) {
  if (canManageVideoRoom(actor, room)) return { ok: true, isModerator: true };
  if (room.accessLevel === "ADMINISTRATIVE") {
    return { ok: false, status: 403, code: "FORBIDDEN", message: "این اتاق زنده فقط برای مدیران مجاز است." };
  }
  const sType = normalizeSectionType(room.sectionType);
  const sId = String(room.sectionId || "").trim();
  if (room.accessLevel === "PRIVATE" && sType && sId) {
    const memberships = Array.isArray(state.sectionMemberships) ? state.sectionMemberships : [];
    const check = hasActiveMembershipInSection(memberships, actor.userId, sType, sId);
    if (!check.hasAccess || check.isSuspended) {
      return {
        ok: false,
        status: 403,
        code: "SECTION_FORBIDDEN",
        message: "ورود به این رویداد نیازمند عضویت فعال در بخش مربوطه است.",
      };
    }
  }
  return { ok: true, isModerator: false };
}

function countActivePublishers(state, roomId, excludeUserId = "") {
  return state.liveVideoParticipants.filter(
    (p) =>
      p.roomId === roomId &&
      !p.isKicked &&
      !p.leftAt &&
      Boolean(p.canPublish) &&
      p.userId !== excludeUserId
  ).length;
}

export function createVideoRoom(authService, { auth, payload = {}, nowMs = Date.now() }) {
  const actor = buildActorInfo(auth);
  if (!actor) {
    return { ok: false, status: 401, code: "UNAUTHORIZED", message: "لطفاً ابتدا وارد حساب کاربری خود شوید." };
  }
  if (!canManageVideoRoom(actor, { sectionType: payload.sectionType || "HALL", sectionId: payload.sectionId || "" })) {
    return { ok: false, status: 403, code: "FORBIDDEN", message: "مجوز ایجاد اتاق پخش زنده برای حساب شما فعال نیست." };
  }
  const title = String(payload.title || "").trim().slice(0, 140);
  if (title.length < 2) {
    return { ok: false, status: 400, code: "INVALID_TITLE", message: "عنوان اتاق زنده الزامی است." };
  }
  const roomType = String(payload.roomType || "VIDEO").trim().toUpperCase() === "AUDIO" ? "AUDIO" : "VIDEO";
  const accessLevelRaw = String(payload.accessLevel || "PUBLIC").trim().toUpperCase();
  const accessLevel = ["PUBLIC", "PRIVATE", "ADMINISTRATIVE"].includes(accessLevelRaw) ? accessLevelRaw : "PUBLIC";
  const maxVideoPublishers = Math.max(1, Math.min(24, Number.parseInt(String(payload.maxVideoPublishers ?? 6), 10) || 6));
  const capacity = Math.max(2, Math.min(5000, Number.parseInt(String(payload.capacity ?? 200), 10) || 200));
  const scheduledStartAt = String(payload.scheduledStartAt || "").trim();
  const nowIso = new Date(nowMs).toISOString();
  const id = genId("lvr");
  const status = scheduledStartAt && Date.parse(scheduledStartAt) > nowMs ? "SCHEDULED" : "ACTIVE";

  const s = ensureLiveVideoStore(authService.state);
  const room = {
    id,
    title,
    description: String(payload.description || "").trim().slice(0, 1000),
    roomType,
    hallId: String(payload.hallId || "").trim().slice(0, 100),
    sectionType: String(payload.sectionType || "HALL").trim().toUpperCase(),
    sectionId: String(payload.sectionId || payload.hallId || "").trim().slice(0, 100),
    sectionTitle: String(payload.sectionTitle || "").trim().slice(0, 140),
    accessLevel,
    allowCamera: roomType === "VIDEO" ? (payload.allowCamera !== false) : false,
    allowScreenShare: roomType === "VIDEO" ? Boolean(payload.allowScreenShare) : false,
    maxVideoPublishers,
    videoQualityPreset: normalizeQualityPreset(payload.videoQualityPreset),
    capacity,
    status,
    ownerUserId: actor.userId,
    ownerName: actor.displayName,
    sfuRoomName: `mok_live_${id}`,
    scheduledStartAt,
    startedAt: status === "ACTIVE" ? nowIso : "",
    endedAt: "",
    createdAt: nowIso,
  };
  s.liveVideoRooms.unshift(room);
  appendVideoAudit(authService, {
    actor,
    roomId: id,
    action: "CREATE_LIVE_ROOM",
    summary: `ایجاد اتاق زنده ${roomType} «${title}»`,
    nowMs,
  });
  if (typeof authService._persist === "function") authService._persist();
  return { ok: true, status: 201, data: { room: formatRoom(s, room) } };
}

export function listVideoRooms(authService, { auth = null, hallId = "", roomType = "", includeEnded = false } = {}) {
  const s = ensureLiveVideoStore(authService.state);
  const actor = buildActorInfo(auth);
  const filterHall = String(hallId || "").trim();
  const filterType = String(roomType || "").trim().toUpperCase();
  const items = s.liveVideoRooms
    .filter((r) => includeEnded || r.status !== "ENDED")
    .filter((r) => !filterHall || r.hallId === filterHall || r.sectionId === filterHall)
    .filter((r) => !filterType || r.roomType === filterType)
    .filter((r) => r.accessLevel !== "ADMINISTRATIVE" || (actor && canManageVideoRoom(actor, r)))
    .map((r) => formatRoom(s, r));
  return { ok: true, status: 200, data: { rooms: items, count: items.length } };
}

export function getVideoRoomDetail(authService, { auth, roomId }) {
  const actor = buildActorInfo(auth);
  if (!actor) return { ok: false, status: 401, code: "UNAUTHORIZED", message: "احراز هویت الزامی است." };
  const s = ensureLiveVideoStore(authService.state);
  const room = s.liveVideoRooms.find((r) => r.id === roomId);
  if (!room) return { ok: false, status: 404, code: "ROOM_NOT_FOUND", message: "اتاق زنده یافت نشد." };
  const access = checkSectionAccess({ actor, room, state: s });
  if (!access.ok) return access;
  return {
    ok: true,
    status: 200,
    data: {
      room: formatRoom(s, room),
      canManage: canManageVideoRoom(actor, room),
    },
  };
}

export function joinVideoRoom(authService, { auth, roomId, nowMs = Date.now(), wsBroadcaster = null }) {
  const actor = buildActorInfo(auth);
  if (!actor) return { ok: false, status: 401, code: "UNAUTHORIZED", message: "لطفاً ابتدا وارد حساب کاربری خود شوید." };
  const s = ensureLiveVideoStore(authService.state);
  const room = s.liveVideoRooms.find((r) => r.id === roomId);
  if (!room) return { ok: false, status: 404, code: "ROOM_NOT_FOUND", message: "اتاق زنده یافت نشد." };
  if (room.status === "ENDED") return { ok: false, status: 410, code: "ROOM_ENDED", message: "این پخش زنده به پایان رسیده است." };

  const access = checkSectionAccess({ actor, room, state: s });
  if (!access.ok) return access;

  const isMod = access.isModerator;
  let participant = s.liveVideoParticipants.find((p) => p.roomId === roomId && p.userId === actor.userId);
  if (participant?.isKicked) {
    return { ok: false, status: 403, code: "FORBIDDEN", message: "شما از این اتاق زنده اخراج شده‌اید." };
  }

  const activeCount = s.liveVideoParticipants.filter((p) => p.roomId === roomId && !p.isKicked && !p.leftAt && p.userId !== actor.userId).length;
  if (!isMod && activeCount >= room.capacity) {
    return { ok: false, status: 403, code: "ROOM_FULL", message: "ظرفیت اتاق زنده تکمیل شده است." };
  }

  const activePublishers = countActivePublishers(s, roomId, actor.userId);
  const grantPublish = isMod && (activePublishers < room.maxVideoPublishers || actor.userId === room.ownerUserId);

  if (!participant) {
    participant = {
      id: genId("vrp"),
      roomId,
      userId: actor.userId,
      displayName: actor.displayName,
      userRole: actor.userRole,
      roomRole: actor.userId === room.ownerUserId ? "OWNER" : isMod ? "MODERATOR" : "VIEWER",
      canPublish: grantPublish,
      canScreenShare: grantPublish && Boolean(room.allowScreenShare),
      isMicOn: grantPublish,
      isCameraOn: grantPublish && room.roomType === "VIDEO" && Boolean(room.allowCamera),
      isScreenSharing: false,
      isServerMuted: false,
      isCameraServerDisabled: false,
      isSpeaking: false,
      handRaised: false,
      handRaisedAt: "",
      isKicked: false,
      networkQuality: "GOOD",
      connectionState: "CONNECTED",
      joinedAt: new Date(nowMs).toISOString(),
      leftAt: "",
    };
    s.liveVideoParticipants.push(participant);
  } else {
    participant.leftAt = "";
    participant.displayName = actor.displayName;
    participant.connectionState = "CONNECTED";
    if (isMod && !participant.canPublish && activePublishers < room.maxVideoPublishers) {
      participant.canPublish = true;
      participant.roomRole = actor.userId === room.ownerUserId ? "OWNER" : "MODERATOR";
      participant.canScreenShare = Boolean(room.allowScreenShare);
    }
  }

  if (room.status === "SCHEDULED" && isMod) {
    room.status = "ACTIVE";
    room.startedAt = new Date(nowMs).toISOString();
  }

  const sfu = buildVideoSfuCredentials({ room, participant, tokenSecret: authService.jwtSecret, nowMs });
  if (typeof authService._persist === "function") authService._persist();

  const formattedRoom = formatRoom(s, room);
  if (typeof wsBroadcaster === "function") {
    wsBroadcaster(roomId, { type: "ROOM_UPDATED", room: formattedRoom });
  }

  return {
    ok: true,
    status: 200,
    data: {
      room: formattedRoom,
      participant: formatParticipant(participant),
      canManage: isMod,
      sfu,
    },
  };
}

export function leaveVideoRoom(authService, { auth, roomId, nowMs = Date.now(), wsBroadcaster = null }) {
  const actor = buildActorInfo(auth);
  if (!actor) return { ok: false, status: 401, code: "UNAUTHORIZED", message: "احراز هویت الزامی است." };
  const s = ensureLiveVideoStore(authService.state);
  const room = s.liveVideoRooms.find((r) => r.id === roomId);
  if (!room) return { ok: false, status: 404, code: "ROOM_NOT_FOUND", message: "اتاق زنده یافت نشد." };
  const p = s.liveVideoParticipants.find((x) => x.roomId === roomId && x.userId === actor.userId);
  if (p) {
    p.leftAt = new Date(nowMs).toISOString();
    p.isMicOn = false;
    p.isCameraOn = false;
    p.isScreenSharing = false;
    p.isSpeaking = false;
    p.connectionState = "DISCONNECTED";
  }
  if (typeof authService._persist === "function") authService._persist();
  const formattedRoom = formatRoom(s, room);
  if (typeof wsBroadcaster === "function") {
    wsBroadcaster(roomId, { type: "ROOM_UPDATED", room: formattedRoom });
  }
  return { ok: true, status: 200, data: { room: formattedRoom } };
}

export function updateVideoMediaState(authService, { auth, roomId, payload = {}, wsBroadcaster = null }) {
  const actor = buildActorInfo(auth);
  if (!actor) return { ok: false, status: 401, code: "UNAUTHORIZED", message: "احراز هویت الزامی است." };
  const s = ensureLiveVideoStore(authService.state);
  const room = s.liveVideoRooms.find((r) => r.id === roomId);
  if (!room || room.status === "ENDED") {
    return { ok: false, status: 404, code: "ROOM_NOT_FOUND", message: "اتاق زنده فعال نیست." };
  }
  const p = s.liveVideoParticipants.find((x) => x.roomId === roomId && x.userId === actor.userId && !x.isKicked);
  if (!p) return { ok: false, status: 404, code: "PARTICIPANT_NOT_FOUND", message: "ابتدا وارد اتاق شوید." };

  const wantsMic = payload.micOn;
  const wantsCam = payload.cameraOn;
  const wantsScreen = payload.screenShareOn;

  if (wantsMic === true && (!p.canPublish || p.isServerMuted)) {
    return { ok: false, status: 403, code: "FORBIDDEN", message: "مجوز روشن کردن میکروفون برای شما فعال نیست." };
  }
  if (wantsCam === true) {
    if (room.roomType !== "VIDEO" || !room.allowCamera || p.isCameraServerDisabled || !p.canPublish) {
      return { ok: false, status: 403, code: "CAMERA_NOT_ALLOWED", message: "دوربین در این اتاق یا برای حساب شما مجاز نیست." };
    }
  }
  if (wantsScreen === true && (!room.allowScreenShare || !p.canScreenShare || !p.canPublish)) {
    return { ok: false, status: 403, code: "INVALID_MEDIA_STATE", message: "اشتراک‌گذاری صفحه در این اتاق مجاز نیست." };
  }

  if (typeof wantsMic === "boolean") p.isMicOn = wantsMic && p.canPublish && !p.isServerMuted;
  if (typeof wantsCam === "boolean") p.isCameraOn = wantsCam && room.roomType === "VIDEO" && room.allowCamera && p.canPublish && !p.isCameraServerDisabled;
  if (typeof wantsScreen === "boolean") p.isScreenSharing = wantsScreen && room.allowScreenShare && p.canScreenShare && p.canPublish;
  if (typeof payload.isSpeaking === "boolean") p.isSpeaking = payload.isSpeaking && p.isMicOn;
  if (typeof payload.networkQuality === "string" && ["EXCELLENT", "GOOD", "POOR", "LOST"].includes(payload.networkQuality.toUpperCase())) {
    p.networkQuality = payload.networkQuality.toUpperCase();
  }

  if (typeof authService._persist === "function") authService._persist();
  const formattedRoom = formatRoom(s, room);
  if (typeof wsBroadcaster === "function") {
    wsBroadcaster(roomId, { type: "MEDIA_STATE_UPDATED", participant: formatParticipant(p), room: formattedRoom });
  }
  return { ok: true, status: 200, data: { participant: formatParticipant(p), room: formattedRoom } };
}

export function requestSpeakInVideoRoom(authService, { auth, roomId, raised = true, nowMs = Date.now(), wsBroadcaster = null }) {
  const actor = buildActorInfo(auth);
  if (!actor) return { ok: false, status: 401, code: "UNAUTHORIZED", message: "احراز هویت الزامی است." };
  const s = ensureLiveVideoStore(authService.state);
  const room = s.liveVideoRooms.find((r) => r.id === roomId);
  if (!room || room.status === "ENDED") return { ok: false, status: 404, code: "ROOM_NOT_FOUND", message: "اتاق فعال یافت نشد." };
  const p = s.liveVideoParticipants.find((x) => x.roomId === roomId && x.userId === actor.userId && !x.isKicked);
  if (!p) return { ok: false, status: 404, code: "PARTICIPANT_NOT_FOUND", message: "ابتدا وارد اتاق شوید." };
  p.handRaised = Boolean(raised);
  p.handRaisedAt = p.handRaised ? new Date(nowMs).toISOString() : "";
  if (typeof authService._persist === "function") authService._persist();
  const formattedRoom = formatRoom(s, room);
  if (typeof wsBroadcaster === "function") {
    wsBroadcaster(roomId, { type: "ROOM_UPDATED", room: formattedRoom });
  }
  return { ok: true, status: 200, data: { participant: formatParticipant(p), room: formattedRoom } };
}

export async function moderateVideoParticipant(authService, { auth, roomId, targetUserId, action, nowMs = Date.now(), wsBroadcaster = null }) {
  const actor = buildActorInfo(auth);
  if (!actor) return { ok: false, status: 401, code: "UNAUTHORIZED", message: "احراز هویت الزامی است." };
  const s = ensureLiveVideoStore(authService.state);
  const room = s.liveVideoRooms.find((r) => r.id === roomId);
  if (!room) return { ok: false, status: 404, code: "ROOM_NOT_FOUND", message: "اتاق زنده یافت نشد." };
  if (!canManageVideoRoom(actor, room)) {
    return { ok: false, status: 403, code: "FORBIDDEN", message: "فقط مدیران مجاز قادر به مدیریت شرکت‌کنندگان هستند." };
  }
  const act = String(action || "").trim().toUpperCase();
  if (!VIDEO_MODERATION_ACTIONS.includes(act)) {
    return { ok: false, status: 400, code: "INVALID_MEDIA_STATE", message: "عملیات مدیریتی نامعتبر است." };
  }

  if (act === "END_ROOM") {
    return endVideoRoom(authService, { auth, roomId, nowMs, wsBroadcaster });
  }

  const target = s.liveVideoParticipants.find((x) => x.roomId === roomId && x.userId === String(targetUserId || ""));
  if (!target) {
    return { ok: false, status: 404, code: "PARTICIPANT_NOT_FOUND", message: "کاربر مورد نظر در اتاق حضور ندارد." };
  }

  if (act === "APPROVE_SPEAK" || act === "PROMOTE_PUBLISHER") {
    if (!target.canPublish && countActivePublishers(s, roomId, target.userId) >= room.maxVideoPublishers) {
      return {
        ok: false,
        status: 409,
        code: "ROOM_FULL_PUBLISHERS",
        message: `ظرفیت پخش‌کنندگان هم‌زمان (${room.maxVideoPublishers} نفر) تکمیل است.`,
      };
    }
    target.canPublish = true;
    target.roomRole = "PUBLISHER";
    target.handRaised = false;
    target.isServerMuted = false;
    target.canScreenShare = Boolean(room.allowScreenShare);
    await syncLiveKitParticipantPermissions({
      roomName: room.sfuRoomName,
      identity: target.userId,
      canPublish: true,
      canPublishSources: resolveAllowedSources({ room, participant: target }),
    });
  } else if (act === "DENY_SPEAK") {
    target.handRaised = false;
  } else if (act === "DEMOTE_VIEWER") {
    target.canPublish = false;
    target.canScreenShare = false;
    target.isMicOn = false;
    target.isCameraOn = false;
    target.isScreenSharing = false;
    target.roomRole = "VIEWER";
    await syncLiveKitParticipantPermissions({
      roomName: room.sfuRoomName,
      identity: target.userId,
      canPublish: false,
      canPublishSources: [],
    });
  } else if (act === "MUTE") {
    target.isServerMuted = true;
    target.isMicOn = false;
    await syncLiveKitParticipantPermissions({
      roomName: room.sfuRoomName,
      identity: target.userId,
      canPublish: target.canPublish,
      canPublishSources: resolveAllowedSources({ room, participant: target }),
    });
  } else if (act === "UNMUTE") {
    target.isServerMuted = false;
    await syncLiveKitParticipantPermissions({
      roomName: room.sfuRoomName,
      identity: target.userId,
      canPublish: target.canPublish,
      canPublishSources: resolveAllowedSources({ room, participant: target }),
    });
  } else if (act === "DISABLE_CAMERA") {
    target.isCameraServerDisabled = true;
    target.isCameraOn = false;
    await syncLiveKitParticipantPermissions({
      roomName: room.sfuRoomName,
      identity: target.userId,
      canPublish: target.canPublish,
      canPublishSources: resolveAllowedSources({ room, participant: target }),
    });
  } else if (act === "ALLOW_CAMERA") {
    target.isCameraServerDisabled = false;
    await syncLiveKitParticipantPermissions({
      roomName: room.sfuRoomName,
      identity: target.userId,
      canPublish: target.canPublish,
      canPublishSources: resolveAllowedSources({ room, participant: target }),
    });
  } else if (act === "KICK") {
    target.isKicked = true;
    target.canPublish = false;
    target.isMicOn = false;
    target.isCameraOn = false;
    target.leftAt = new Date(nowMs).toISOString();
    await syncLiveKitParticipantPermissions({ roomName: room.sfuRoomName, identity: target.userId, kick: true });
  }

  appendVideoAudit(authService, {
    actor,
    roomId,
    action: act,
    targetUserId: target.userId,
    summary: `اجرای عملیات ${act} روی ${target.displayName}`,
    nowMs,
  });
  if (typeof authService._persist === "function") authService._persist();

  const formattedRoom = formatRoom(s, room);
  const sfuRefresh = act === "APPROVE_SPEAK" || act === "PROMOTE_PUBLISHER" || act === "DEMOTE_VIEWER" || act === "DISABLE_CAMERA" || act === "ALLOW_CAMERA"
    ? buildVideoSfuCredentials({ room, participant: target, tokenSecret: authService.jwtSecret, nowMs })
    : null;

  if (typeof wsBroadcaster === "function") {
    wsBroadcaster(roomId, {
      type: act === "KICK" ? "PARTICIPANT_KICKED" : "ROOM_UPDATED",
      targetUserId: target.userId,
      action: act,
      room: formattedRoom,
      sfu: sfuRefresh,
    });
  }

  return {
    ok: true,
    status: 200,
    data: { participant: formatParticipant(target), room: formattedRoom },
  };
}

export async function endVideoRoom(authService, { auth, roomId, nowMs = Date.now(), wsBroadcaster = null }) {
  const actor = buildActorInfo(auth);
  if (!actor) return { ok: false, status: 401, code: "UNAUTHORIZED", message: "احراز هویت الزامی است." };
  const s = ensureLiveVideoStore(authService.state);
  const room = s.liveVideoRooms.find((r) => r.id === roomId);
  if (!room) return { ok: false, status: 404, code: "ROOM_NOT_FOUND", message: "اتاق زنده یافت نشد." };
  if (!canManageVideoRoom(actor, room)) {
    return { ok: false, status: 403, code: "FORBIDDEN", message: "مجوز پایان دادن به این پخش زنده را ندارید." };
  }
  room.status = "ENDED";
  room.endedAt = new Date(nowMs).toISOString();
  s.liveVideoParticipants
    .filter((p) => p.roomId === roomId)
    .forEach((p) => {
      p.isMicOn = false;
      p.isCameraOn = false;
      p.isScreenSharing = false;
      p.isSpeaking = false;
    });

  await syncLiveKitParticipantPermissions({ roomName: room.sfuRoomName, endRoom: true });
  appendVideoAudit(authService, { actor, roomId, action: "END_ROOM", summary: `پایان پخش زنده «${room.title}»`, nowMs });
  if (typeof authService._persist === "function") authService._persist();

  const formattedRoom = formatRoom(s, room);
  if (typeof wsBroadcaster === "function") {
    wsBroadcaster(roomId, { type: "ROOM_ENDED", room: formattedRoom });
  }
  return { ok: true, status: 200, data: { room: formattedRoom } };
}

// --- RFC-6455 WebSocket Coordinator for `/ws/live-rooms` ---
const WS_MAGIC_GUID = "258EAFA5-E914-47DA-95CA-C5AB0DC85B11";

function encodeWsFrame(textPayload, opcode = 0x1) {
  const payload = Buffer.from(String(textPayload), "utf8");
  const len = payload.length;
  let header;
  if (len < 126) {
    header = Buffer.alloc(2);
    header[0] = 0x80 | opcode;
    header[1] = len;
  } else if (len < 65536) {
    header = Buffer.alloc(4);
    header[0] = 0x80 | opcode;
    header[1] = 126;
    header.writeUInt16BE(len, 2);
  } else {
    header = Buffer.alloc(10);
    header[0] = 0x80 | opcode;
    header[1] = 127;
    header.writeBigUInt64BE(BigInt(len), 2);
  }
  return Buffer.concat([header, payload]);
}

function decodeWsFrames(buffer) {
  const messages = [];
  let offset = 0;
  while (offset + 2 <= buffer.length) {
    const byte1 = buffer[offset];
    const byte2 = buffer[offset + 1];
    const opcode = byte1 & 0x0f;
    const masked = (byte2 & 0x80) !== 0;
    let payloadLen = byte2 & 0x7f;
    let cursor = offset + 2;
    if (payloadLen === 126) {
      if (cursor + 2 > buffer.length) break;
      payloadLen = buffer.readUInt16BE(cursor);
      cursor += 2;
    } else if (payloadLen === 127) {
      if (cursor + 8 > buffer.length) break;
      payloadLen = Number(buffer.readBigUInt64BE(cursor));
      cursor += 8;
    }
    const maskSize = masked ? 4 : 0;
    if (cursor + maskSize + payloadLen > buffer.length) break;
    const maskKey = masked ? buffer.subarray(cursor, cursor + 4) : null;
    cursor += maskSize;
    const rawPayload = Buffer.from(buffer.subarray(cursor, cursor + payloadLen));
    if (masked && maskKey) {
      for (let i = 0; i < rawPayload.length; i++) rawPayload[i] ^= maskKey[i % 4];
    }
    messages.push({ opcode, payload: rawPayload });
    offset = cursor + payloadLen;
  }
  return { messages, remaining: buffer.subarray(offset) };
}

export class VideoRoomWsCoordinator {
  constructor(authService, resolveAuthFn) {
    this.authService = authService;
    this.resolveAuthFn = resolveAuthFn;
    this.rooms = new Map();
  }

  broadcast(roomId, event) {
    const clients = this.rooms.get(String(roomId || ""));
    if (!clients) return;
    const frame = encodeWsFrame(JSON.stringify(event));
    for (const ctx of clients) {
      if (!ctx.closed) {
        try {
          ctx.socket.write(frame);
        } catch {
          this._remove(ctx);
        }
      }
    }
  }

  sendToUser(roomId, userId, event) {
    const clients = this.rooms.get(String(roomId || ""));
    if (!clients) return;
    const frame = encodeWsFrame(JSON.stringify(event));
    for (const ctx of clients) {
      if (ctx.userId === userId && !ctx.closed) {
        try {
          ctx.socket.write(frame);
        } catch {
          this._remove(ctx);
        }
      }
    }
  }

  _remove(ctx) {
    if (ctx.closed) return;
    ctx.closed = true;
    const clients = this.rooms.get(ctx.roomId);
    if (clients) {
      clients.delete(ctx);
      if (clients.size === 0) this.rooms.delete(ctx.roomId);
    }
    try { ctx.socket.destroy(); } catch {}
  }

  async handleUpgrade(req, socket) {
    const url = new URL(req.url || "/", "http://localhost");
    const roomId = String(url.searchParams.get("roomId") || "").trim();
    const token =
      url.searchParams.get("token") ||
      (String(req.headers.authorization || "").startsWith("Bearer ")
        ? String(req.headers.authorization).slice(7).trim()
        : "");
    const auth = this.resolveAuthFn ? await this.resolveAuthFn(token) : null;
    if (!roomId || !auth?.ok) {
      socket.write("HTTP/1.1 401 Unauthorized\r\n\r\n");
      socket.destroy();
      return;
    }
    const joined = joinVideoRoom(this.authService, { auth, roomId });
    if (!joined.ok) {
      socket.write(`HTTP/1.1 ${joined.status || 403} Forbidden\r\n\r\n`);
      socket.destroy();
      return;
    }
    const key = req.headers["sec-websocket-key"];
    if (!key) {
      socket.write("HTTP/1.1 400 Bad Request\r\n\r\n");
      socket.destroy();
      return;
    }
    const acceptKey = crypto.createHash("sha1").update(`${key}${WS_MAGIC_GUID}`).digest("base64");
    socket.write(
      [
        "HTTP/1.1 101 Switching Protocols",
        "Upgrade: websocket",
        "Connection: Upgrade",
        `Sec-WebSocket-Accept: ${acceptKey}`,
        "\r\n",
      ].join("\r\n")
    );
    const ctx = {
      socket,
      roomId,
      userId: joined.data.participant.userId,
      auth,
      closed: false,
      buffer: Buffer.alloc(0),
    };
    if (!this.rooms.has(roomId)) this.rooms.set(roomId, new Set());
    this.rooms.get(roomId).add(ctx);
    socket.write(encodeWsFrame(JSON.stringify({ type: "ROOM_SNAPSHOT", ...joined.data })));

    socket.on("data", (chunk) => {
      ctx.buffer = Buffer.concat([ctx.buffer, chunk]);
      const { messages, remaining } = decodeWsFrames(ctx.buffer);
      ctx.buffer = remaining;
      for (const msg of messages) {
        if (msg.opcode === 0x8) {
          this._remove(ctx);
          return;
        }
        if (msg.opcode === 0x9) {
          try { socket.write(encodeWsFrame(msg.payload.toString("utf8"), 0xA)); } catch {}
          continue;
        }
        if (msg.opcode !== 0x1) continue;
        let parsed;
        try { parsed = JSON.parse(msg.payload.toString("utf8")); } catch { continue; }
        this._handleSignal(ctx, parsed);
      }
    });
    socket.on("close", () => this._remove(ctx));
    socket.on("error", () => this._remove(ctx));
  }

  _handleSignal(ctx, msg) {
    const type = String(msg?.type || "").toUpperCase();
    if (!type) return;
    if (type === "WEBRTC_OFFER" || type === "WEBRTC_ANSWER" || type === "WEBRTC_ICE") {
      if (type === "WEBRTC_OFFER") {
        const s = ensureLiveVideoStore(this.authService.state);
        const p = s.liveVideoParticipants.find((x) => x.roomId === ctx.roomId && x.userId === ctx.userId && !x.isKicked);
        if (!p || !p.canPublish) {
          this.sendToUser(ctx.roomId, ctx.userId, { type: "FORBIDDEN", code: "FORBIDDEN", message: "مجوز انتشار رسانه ندارید." });
          return;
        }
      }
      const targetUserId = String(msg.targetUserId || "");
      const relay = {
        type,
        fromUserId: ctx.userId,
        targetUserId,
        sdp: msg.sdp || "",
        candidate: msg.candidate || null,
      };
      if (targetUserId) this.sendToUser(ctx.roomId, targetUserId, relay);
      else this.broadcast(ctx.roomId, relay);
    }
  }
}
