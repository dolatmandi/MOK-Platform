import crypto from "node:crypto";
import {
  canAdminManageSection,
  normalizeSectionStatus,
  normalizeSectionType,
  parseValidityEpochMs,
} from "./sectionMembershipModule.mjs";
import {
  buildStructureAliases,
  canonicalStructureId,
} from "./unifiedAdminModule.mjs";

export const SOCIAL_SPACE_TYPES = Object.freeze([
  "CLUB",
  "HOUSE",
  "ORGANIZATION",
  "HALL",
  "COMMUNITY",
]);

export const COMMUNITY_ROLES = Object.freeze({
  MAIN_ADMIN: "MAIN_ADMIN",
  COMMUNITY_MANAGER: "COMMUNITY_MANAGER",
  CHAT_MODERATOR: "CHAT_MODERATOR",
  MEMBER: "MEMBER",
  NONE: "NONE",
});

export const COMMUNITY_ROLE_RANK = Object.freeze({
  MAIN_ADMIN: 100,
  COMMUNITY_MANAGER: 70,
  CHAT_MODERATOR: 40,
  MEMBER: 10,
  NONE: 0,
});

export const COMMUNITY_ROLE_LABELS_FA = Object.freeze({
  MAIN_ADMIN: "مدیر اصلی",
  COMMUNITY_MANAGER: "مدیر مجموعه",
  CHAT_MODERATOR: "مدیر گفتگو",
  MEMBER: "عضو عادی",
  NONE: "بازدیدکننده",
});

export const ACTIVITY_STATUSES = Object.freeze(["ACTIVE", "QUIET", "ARCHIVED"]);

export const ACTIVITY_STATUS_LABELS_FA = Object.freeze({
  ACTIVE: "فعال",
  QUIET: "نیمه‌فعال",
  ARCHIVED: "آرشیوشده",
});

const FORBIDDEN_OBJECT_KEYS = new Set(["__proto__", "constructor", "prototype"]);
const MANAGER_ROOM_PREFIX = "room_space_mgmt_";
const IMAGE_EXT_RE = /\.(png|jpe?g|webp|gif)(\?|#|$)/i;
const VIDEO_EXT_RE = /\.(mp4|webm|mov|m4v|3gp|mkv)(\?|#|$)/i;
const AUDIO_EXT_RE = /\.(mp3|m4a|aac|wav|ogg|opus)(\?|#|$)/i;

export function isSafeObjectKey(raw) {
  const s = String(raw || "").trim();
  return Boolean(s) && s.length <= 160 && !FORBIDDEN_OBJECT_KEYS.has(s);
}

export function normalizeSocialSpaceType(raw) {
  const upper = String(raw || "").trim().toUpperCase();
  if (upper === "COMMUNITY" || upper === "COMMUNITIES" || upper === "COMMUNITY_GROUP") {
    return "COMMUNITY";
  }
  if (upper === "SOCIETY") return "CLUB";
  return normalizeSectionType(upper);
}

export function membershipSectionTypeForSpace(spaceType) {
  const clean = normalizeSocialSpaceType(spaceType);
  if (clean === "COMMUNITY") return "ORGANIZATION";
  return clean;
}

export function socialSpaceCategoryLabelFa(spaceType) {
  switch (normalizeSocialSpaceType(spaceType)) {
    case "CLUB":
      return "باشگاه و کلوب";
    case "HOUSE":
      return "خانه ساز";
    case "ORGANIZATION":
      return "تشکل و انجمن";
    case "HALL":
      return "تالار و فضای اجرا";
    case "COMMUNITY":
      return "گروه اجتماعی";
    default:
      return "مجموعه اجتماعی";
  }
}

export function normalizeSpaceIdentity(sectionType, sectionId) {
  const cleanType = normalizeSocialSpaceType(sectionType);
  const rawId = String(sectionId || "").trim().slice(0, 128);
  if (!cleanType || !rawId || FORBIDDEN_OBJECT_KEYS.has(rawId)) {
    return null;
  }
  if (!/^[a-zA-Z0-9_.:-]+$/.test(rawId)) {
    return null;
  }
  const canonicalId =
    cleanType === "COMMUNITY"
      ? rawId
      : canonicalStructureId(cleanType, rawId) || rawId;
  if (!isSafeObjectKey(canonicalId)) return null;
  const spaceKey = `${cleanType}:${canonicalId}`;
  return {
    sectionType: cleanType,
    membershipSectionType: membershipSectionTypeForSpace(cleanType),
    rawId,
    sectionId: canonicalId,
    spaceKey,
    aliases: buildSpaceAliases(cleanType, canonicalId, rawId),
  };
}

export function buildSpaceAliases(spaceType, canonicalId, rawId = "") {
  const set = new Set();
  const add = (v) => {
    const clean = String(v || "").trim();
    if (clean) set.add(clean);
  };
  add(canonicalId);
  add(rawId);
  if (spaceType !== "COMMUNITY") {
    for (const a of buildStructureAliases(spaceType, canonicalId, rawId)) {
      add(a);
    }
  }
  if (spaceType === "CLUB") {
    add(`venue_${canonicalId}`);
    if (canonicalId === "club_public") {
      add("club_general");
      add("venue_club_general");
      add("venue_club_public");
    }
  }
  return Array.from(set);
}

export function publicRoomIdForSpace(spaceType, canonicalId, rawId = "") {
  const cleanType = normalizeSocialSpaceType(spaceType);
  const cid = String(canonicalId || "").trim();
  const rid = String(rawId || cid).trim();
  if (!cleanType || !cid) return "";
  switch (cleanType) {
    case "HOUSE":
      return cid.startsWith("room_") ? cid : `room_${cid}`;
    case "CLUB":
      return cid.startsWith("room_") ? cid : `room_${cid.replace(/^venue_/, "")}`;
    case "HALL":
      return rid.startsWith("room_hall_")
        ? rid
        : `room_hall_${rid.replace(/^room_hall_/, "")}`;
    case "ORGANIZATION":
      return cid.startsWith("room_org_")
        ? cid
        : `room_org_${cid.replace(/^org_/, "")}`;
    case "COMMUNITY":
      return cid.startsWith("room_community_")
        ? cid
        : `room_community_${cid.replace(/^community_/, "")}`;
    default:
      return `room_space_${cid}`;
  }
}

export function managerRoomIdForSpace(spaceType, canonicalId) {
  const cleanType = normalizeSocialSpaceType(spaceType);
  const cid = String(canonicalId || "").trim();
  if (!cleanType || !cid) return "";
  return `${MANAGER_ROOM_PREFIX}${cleanType.toLowerCase()}_${cid}`;
}

export function parseSocialSpaceRoomId(roomId) {
  const clean = String(roomId || "").trim();
  if (!clean) return null;
  if (clean.startsWith(MANAGER_ROOM_PREFIX)) {
    const rest = clean.slice(MANAGER_ROOM_PREFIX.length);
    for (const type of ["ORGANIZATION", "COMMUNITY", "HOUSE", "CLUB", "HALL"]) {
      const prefix = `${type.toLowerCase()}_`;
      if (rest.startsWith(prefix)) {
        const rawId = rest.slice(prefix.length);
        const ident = normalizeSpaceIdentity(type, rawId);
        if (ident) {
          return { ...ident, isManagerRoom: true, roomId: clean };
        }
      }
    }
    return {
      sectionType: "",
      sectionId: "",
      spaceKey: "",
      isManagerRoom: true,
      roomId: clean,
      malformed: true,
    };
  }
  if (clean.startsWith("room_club_")) {
    const ident = normalizeSpaceIdentity("CLUB", clean.slice("room_".length));
    return ident ? { ...ident, isManagerRoom: false, roomId: clean } : null;
  }
  if (clean.startsWith("room_house_")) {
    const ident = normalizeSpaceIdentity("HOUSE", clean.slice("room_".length));
    return ident ? { ...ident, isManagerRoom: false, roomId: clean } : null;
  }
  if (clean.startsWith("room_org_")) {
    const ident = normalizeSpaceIdentity("ORGANIZATION", `org_${clean.slice("room_org_".length)}`);
    return ident ? { ...ident, isManagerRoom: false, roomId: clean } : null;
  }
  if (clean.startsWith("room_community_")) {
    const ident = normalizeSpaceIdentity("COMMUNITY", clean.slice("room_community_".length));
    return ident ? { ...ident, isManagerRoom: false, roomId: clean } : null;
  }
  if (clean.startsWith("room_hall_")) {
    const ident = normalizeSpaceIdentity("HALL", clean.slice("room_hall_".length));
    return ident ? { ...ident, isManagerRoom: false, roomId: clean } : null;
  }
  return null;
}

export function isManagerChatRoomId(roomId) {
  return String(roomId || "").trim().startsWith(MANAGER_ROOM_PREFIX);
}

export function isSafeSocialSpaceMediaUrl(raw) {
  const s = String(raw || "").trim();
  if (!s) return true;
  if (s.length > 1000) return false;
  if (/[\r\n\0]/.test(s)) return false;
  if (/^(javascript|data|vbscript|file|content|intent):/i.test(s)) return false;
  if (/^\/api\/portal\/media\/[a-zA-Z0-9._%-]+(\?[^#\s]*)?$/.test(s)) return true;
  if (/^https?:\/\/[^/\s]+/i.test(s)) return true;
  return false;
}

export function sanitizeHexColor(raw) {
  const s = String(raw || "").trim();
  if (!s) return "";
  return /^#[0-9a-fA-F]{6}([0-9a-fA-F]{2})?$/.test(s) ? s.toUpperCase() : "";
}

export function createEmptySpaceRecord(spaceKey) {
  return {
    spaceKey,
    profileOverrides: {},
    roles: {},
    blockedMembers: {},
    announcements: [],
    exclusiveContent: [],
    pinnedByRoom: {},
    files: [],
    updatedAt: "",
  };
}

export function normalizeSpaceRecord(raw, spaceKey) {
  const base = createEmptySpaceRecord(spaceKey);
  if (!raw || typeof raw !== "object" || Array.isArray(raw)) return base;
  return {
    spaceKey,
    profileOverrides:
      raw.profileOverrides && typeof raw.profileOverrides === "object" && !Array.isArray(raw.profileOverrides)
        ? { ...raw.profileOverrides }
        : {},
    roles:
      raw.roles && typeof raw.roles === "object" && !Array.isArray(raw.roles)
        ? { ...raw.roles }
        : {},
    blockedMembers:
      raw.blockedMembers && typeof raw.blockedMembers === "object" && !Array.isArray(raw.blockedMembers)
        ? { ...raw.blockedMembers }
        : {},
    announcements: Array.isArray(raw.announcements) ? raw.announcements.filter((a) => a && typeof a === "object") : [],
    exclusiveContent: Array.isArray(raw.exclusiveContent)
      ? raw.exclusiveContent.filter((c) => c && typeof c === "object")
      : [],
    pinnedByRoom:
      raw.pinnedByRoom && typeof raw.pinnedByRoom === "object" && !Array.isArray(raw.pinnedByRoom)
        ? { ...raw.pinnedByRoom }
        : {},
    files: Array.isArray(raw.files) ? raw.files.filter((f) => f && typeof f === "object") : [],
    updatedAt: String(raw.updatedAt || ""),
  };
}

export function resolveActorIdFromAuth(auth) {
  if (!auth || !auth.ok) return "";
  if (auth.audience === "admin" && auth.admin?.username) {
    return `admin:${String(auth.admin.username).trim().toLowerCase()}`;
  }
  if (auth.audience === "user" && auth.user?.userId) {
    return String(auth.user.userId).trim();
  }
  return "";
}

export function getGlobalSystemRoleTier(auth) {
  if (!auth || !auth.ok) return "NONE";
  if (auth.audience === "admin") {
    const adm = auth.admin;
    if (!adm || adm.isRevoked || adm.isDeleted || adm.active === false) return "NONE";
    if (adm.mustChangePassword) return "NONE";
    if (adm.role === "Owner") return "MAIN_ADMIN";
    if (adm.role === "Admin") {
      const perms = Array.isArray(adm.permissions) ? adm.permissions : [];
      if (
        perms.includes("ALL") ||
        perms.includes("USERS") ||
        perms.includes("REQUESTS") ||
        perms.includes("CHAT")
      ) {
        return "MAIN_ADMIN";
      }
      return "SCOPED_ADMIN";
    }
    return "SCOPED_ADMIN";
  }
  if (auth.audience === "user") {
    const u = auth.user;
    if (!u || u.isRevoked || u.isDeleted || u.active === false) return "NONE";
    if (u.role === "Owner" && Boolean(u.phoneVerified)) return "MAIN_ADMIN";
    if (u.role === "Admin" && Boolean(u.phoneVerified)) {
      const perms = Array.isArray(u.permissions) ? u.permissions : [];
      if (
        perms.length === 0 ||
        perms.includes("ALL") ||
        perms.includes("USERS") ||
        perms.includes("CHAT")
      ) {
        return "MAIN_ADMIN";
      }
    }
  }
  return "NONE";
}

export function isActorBlockedInSpace(spaceRecord, actorId, modBans = [], publicRoomId = "") {
  if (!actorId) return null;
  const blockedMap = spaceRecord?.blockedMembers || {};
  const direct =
    Object.prototype.hasOwnProperty.call(blockedMap, actorId) ? blockedMap[actorId] : null;
  if (direct && direct.active !== false) {
    return {
      userId: actorId,
      reason: String(direct.reason || "دسترسی شما در این مجموعه مسدود شده است."),
      blockedBy: String(direct.blockedBy || ""),
      blockedAt: String(direct.blockedAt || ""),
    };
  }
  if (publicRoomId && Array.isArray(modBans)) {
    const roomBan = modBans.find(
      (b) => b && b.roomId === publicRoomId && b.userId === actorId && Boolean(b.banned)
    );
    if (roomBan) {
      return {
        userId: actorId,
        reason: String(roomBan.reason || "دسترسی شما به این گفتگو مسدود شده است."),
        blockedBy: String(roomBan.updatedBy || ""),
        blockedAt: String(roomBan.updatedAt || ""),
      };
    }
  }
  return null;
}

export function resolveCommunityRole({
  auth,
  ident,
  spaceRecord,
  isActiveMember = false,
  isBlocked = false,
}) {
  if (!auth || !auth.ok || !ident) return COMMUNITY_ROLES.NONE;
  const globalTier = getGlobalSystemRoleTier(auth);
  if (globalTier === "MAIN_ADMIN") return COMMUNITY_ROLES.MAIN_ADMIN;

  if (isBlocked) return COMMUNITY_ROLES.NONE;

  if (auth.audience === "admin") {
    const canManage = ident.aliases.some((alias) =>
      canAdminManageSection(auth, ident.membershipSectionType, alias)
    );
    if (canManage) return COMMUNITY_ROLES.COMMUNITY_MANAGER;
  }

  const actorId = resolveActorIdFromAuth(auth);
  const rolesMap = spaceRecord?.roles || {};
  const assigned =
    actorId && Object.prototype.hasOwnProperty.call(rolesMap, actorId) ? rolesMap[actorId] : null;
  const assignedRole = String(assigned?.role || "").trim().toUpperCase();
  if (assignedRole === COMMUNITY_ROLES.COMMUNITY_MANAGER) {
    return COMMUNITY_ROLES.COMMUNITY_MANAGER;
  }
  if (assignedRole === COMMUNITY_ROLES.CHAT_MODERATOR) {
    return COMMUNITY_ROLES.CHAT_MODERATOR;
  }

  if (auth.audience === "admin") {
    const adm = auth.admin || {};
    const admRole = String(adm.role || "").trim();
    if (
      admRole === "Admin" &&
      !adm.isRevoked &&
      !adm.isDeleted &&
      adm.active !== false &&
      !adm.mustChangePassword
    ) {
      // Active platform Admins can always enter clubs/spaces as members without hitting a join/login block
      return COMMUNITY_ROLES.MEMBER;
    }
    // Unscoped Org Manager / Content Manager is NOT granted member/manager chat automatically
    return COMMUNITY_ROLES.NONE;
  }

  return isActiveMember ? COMMUNITY_ROLES.MEMBER : COMMUNITY_ROLES.NONE;
}

export function computeSpacePermissions(role, { isBlocked = false, isAuthenticated = false } = {}) {
  if (!isAuthenticated || isBlocked) {
    return {
      role: COMMUNITY_ROLES.NONE,
      roleLabelFa: COMMUNITY_ROLE_LABELS_FA.NONE,
      canJoinOrRequest: !isBlocked,
      canLeave: false,
      canReadPublicChat: false,
      canPostPublicChat: false,
      canAccessManagerChat: false,
      canPostManagerChat: false,
      canModerateMessages: false,
      canPinMessages: false,
      canManageAnnouncements: false,
      canManageInfo: false,
      canManageMembers: false,
      canAssignCommunityManager: false,
      canAssignChatModerator: false,
      canRemoveMembers: false,
      canBlockMembers: false,
      canReviewRequests: false,
      canManageContent: false,
      canViewExclusiveContent: false,
      canViewMembersList: true,
    };
  }

  const isMain = role === COMMUNITY_ROLES.MAIN_ADMIN;
  const isManager = role === COMMUNITY_ROLES.COMMUNITY_MANAGER;
  const isMod = role === COMMUNITY_ROLES.CHAT_MODERATOR;
  const isMember = role === COMMUNITY_ROLES.MEMBER;
  const hasAnyActiveAccess = isMain || isManager || isMod || isMember;

  return {
    role,
    roleLabelFa: COMMUNITY_ROLE_LABELS_FA[role] || COMMUNITY_ROLE_LABELS_FA.NONE,
    canJoinOrRequest: !hasAnyActiveAccess,
    canLeave: isMember || isMod || isManager,
    canReadPublicChat: hasAnyActiveAccess,
    canPostPublicChat: hasAnyActiveAccess,
    canAccessManagerChat: isMain || isManager || isMod,
    canPostManagerChat: isMain || isManager || isMod,
    canModerateMessages: isMain || isManager || isMod,
    canPinMessages: isMain || isManager || isMod,
    canManageAnnouncements: isMain || isManager,
    canManageInfo: isMain || isManager,
    canManageMembers: isMain || isManager,
    canAssignCommunityManager: isMain,
    canAssignChatModerator: isMain || isManager,
    canRemoveMembers: isMain || isManager,
    canBlockMembers: isMain || isManager || isMod,
    canReviewRequests: isMain || isManager,
    canManageContent: isMain || isManager,
    canViewExclusiveContent: hasAnyActiveAccess,
    canViewMembersList: true,
  };
}

export function canActOnTargetRole(actorRole, targetRole) {
  if (targetRole === COMMUNITY_ROLES.MAIN_ADMIN) return false;
  const actorRank = COMMUNITY_ROLE_RANK[actorRole] || 0;
  const targetRank = COMMUNITY_ROLE_RANK[targetRole] || 0;
  return actorRank > targetRank;
}

export function resolveMembershipStatusForUser({ state, user, ident, nowMs = Date.now() }) {
  if (!user || !ident) {
    return { status: "NONE", recordId: "", isActive: false, endAt: "", startAt: "", daysRemaining: -1 };
  }
  const uid = String(user.userId || "").trim();
  const phone = String(user.phone || "").trim();
  const aliasSet = new Set(ident.aliases.map((a) => String(a).trim()));
  const memType = ident.membershipSectionType;

  const sectionRow = (state.sectionMemberships || []).find(
    (m) =>
      m &&
      normalizeSectionType(m.sectionType) === memType &&
      (aliasSet.has(String(m.sectionId || "").trim()) ||
        aliasSet.has(canonicalStructureId(memType, m.sectionId))) &&
      (m.userId === uid || (phone && m.userPhone === phone))
  );
  if (sectionRow) {
    let st = normalizeSectionStatus(sectionRow.status) || "PENDING";
    const endMs = Number(sectionRow.endAtMs || parseValidityEpochMs(sectionRow.endAt || "")) || 0;
    if (st === "ACTIVE" && endMs > 0 && nowMs >= endMs) st = "EXPIRED";
    const daysRemaining = endMs > 0 ? Math.max(0, Math.ceil((endMs - nowMs) / 86400000)) : -1;
    return {
      status: st,
      recordId: sectionRow.id || "",
      isActive: st === "ACTIVE",
      startAt: sectionRow.startAt || "",
      endAt: sectionRow.endAt || "",
      daysRemaining,
      allowResubmit: Boolean(sectionRow.allowResubmit),
    };
  }

  if (memType === "CLUB" || memType === "HOUSE") {
    const legacySpace = (state.portalConfig?.mok_space_memberships?.items || []).find(
      (m) =>
        m &&
        String(m.targetType || "").toUpperCase() === memType &&
        (aliasSet.has(String(m.targetId || "").trim()) ||
          aliasSet.has(canonicalStructureId(memType, m.targetId))) &&
        (m.userId === uid || (phone && m.phone === phone))
    );
    if (legacySpace) {
      let st = normalizeSectionStatus(legacySpace.status) || "PENDING";
      const endMs = Number(legacySpace.expiresAtEpochMs || 0);
      if (st === "ACTIVE" && endMs > 0 && nowMs >= endMs) st = "EXPIRED";
      return {
        status: st,
        recordId: legacySpace.id || "",
        isActive: st === "ACTIVE",
        startAt: legacySpace.startedAtEpochMs ? new Date(legacySpace.startedAtEpochMs).toISOString() : "",
        endAt: endMs > 0 ? new Date(endMs).toISOString() : "",
        daysRemaining: endMs > 0 ? Math.max(0, Math.ceil((endMs - nowMs) / 86400000)) : -1,
        allowResubmit: true,
      };
    }
  }

  if (memType === "ORGANIZATION") {
    const legacyOrg = (state.orgMemberships || []).find(
      (m) =>
        m &&
        (aliasSet.has(String(m.organizationId || "").trim()) ||
          aliasSet.has(canonicalStructureId("ORGANIZATION", m.organizationId))) &&
        m.userId === uid
    );
    if (legacyOrg) {
      let st = normalizeSectionStatus(legacyOrg.status) || "PENDING";
      const endMs = Number(legacyOrg.endAtMs || parseValidityEpochMs(legacyOrg.endAt || "")) || 0;
      if (st === "ACTIVE" && endMs > 0 && nowMs >= endMs) st = "EXPIRED";
      return {
        status: st,
        recordId: legacyOrg.id || "",
        isActive: st === "ACTIVE",
        startAt: legacyOrg.startAt || "",
        endAt: legacyOrg.endAt || "",
        daysRemaining: endMs > 0 ? Math.max(0, Math.ceil((endMs - nowMs) / 86400000)) : -1,
        allowResubmit: true,
      };
    }
  }

  return { status: "NONE", recordId: "", isActive: false, endAt: "", startAt: "", daysRemaining: -1 };
}

export function collectSpaceMediaAndFiles({
  state,
  ident,
  spaceRecord,
  publicRoomId,
  deletedMessageIds,
  canViewExclusive = false,
}) {
  const media = [];
  const files = [];
  const seen = new Set();
  const aliasSet = new Set(ident.aliases.map((a) => String(a).trim().toLowerCase()));

  const classifyAndPush = (entry) => {
    const url = String(entry.url || "").trim();
    if (!url || !isSafeSocialSpaceMediaUrl(url)) return;
    const dedupKey = `${url}|${entry.id || ""}`;
    if (seen.has(dedupKey)) return;
    seen.add(dedupKey);
    const mime = String(entry.mimeType || "").toLowerCase();
    const kindHint = String(entry.kind || "").toUpperCase();
    const isImage =
      kindHint === "IMAGE" || mime.startsWith("image/") || IMAGE_EXT_RE.test(url) || IMAGE_EXT_RE.test(entry.name || "");
    const isVideo =
      kindHint === "VIDEO" || mime.startsWith("video/") || VIDEO_EXT_RE.test(url) || VIDEO_EXT_RE.test(entry.name || "");
    const isAudio =
      kindHint === "AUDIO" || mime.startsWith("audio/") || AUDIO_EXT_RE.test(url) || AUDIO_EXT_RE.test(entry.name || "");
    const normalized = {
      id: entry.id || `smf_${crypto.randomBytes(4).toString("hex")}`,
      title: String(entry.title || entry.name || "فایل مجموعه").slice(0, 180),
      fileName: String(entry.name || entry.title || "").slice(0, 180),
      url,
      thumbnailUrl: isSafeSocialSpaceMediaUrl(entry.thumbnailUrl) ? String(entry.thumbnailUrl || "") : "",
      mimeType: String(entry.mimeType || "").slice(0, 120),
      kind: isImage ? "IMAGE" : isVideo ? "VIDEO" : isAudio ? "AUDIO" : "DOCUMENT",
      sizeBytes: Math.max(0, Number(entry.sizeBytes || 0)),
      source: String(entry.source || "CHAT"),
      sourceMessageId: String(entry.sourceMessageId || ""),
      uploaderName: String(entry.uploaderName || "").slice(0, 120),
      createdAt: String(entry.createdAt || ""),
      createdAtEpochMs: Number(entry.createdAtEpochMs || parseValidityEpochMs(entry.createdAt || "")) || 0,
    };
    if (isImage || isVideo) {
      media.push(normalized);
    } else {
      files.push(normalized);
    }
  };

  // 1. Public chat room attachments (never leak manager-chat media into public media tab!)
  if (publicRoomId) {
    for (const msg of state.chatMessages || []) {
      if (!msg || deletedMessageIds.has(msg.id)) continue;
      if (String(msg.roomId || "").trim() !== publicRoomId) continue;
      const singleUrl = String(msg.attachmentUrl || msg.mediaUrl || "").trim();
      if (singleUrl) {
        classifyAndPush({
          id: `msg_${msg.id}`,
          title: msg.text?.slice(0, 80) || msg.attachmentName || "پیوست گفتگو",
          name: msg.attachmentName || "",
          url: singleUrl,
          mimeType: msg.attachmentMime || "",
          kind: msg.messageType || msg.mediaType || "",
          sizeBytes: msg.attachmentSizeBytes || 0,
          source: "CHAT",
          sourceMessageId: msg.id,
          uploaderName: msg.senderName || "",
          createdAt: msg.createdAt || "",
          createdAtEpochMs: msg.createdAtEpochMs || 0,
        });
      }
      if (Array.isArray(msg.attachments)) {
        msg.attachments.forEach((att, idx) => {
          if (!att?.url) return;
          classifyAndPush({
            id: `msg_${msg.id}_${idx}`,
            title: att.name || msg.text?.slice(0, 80) || "پیوست گفتگو",
            name: att.name || "",
            url: att.url,
            mimeType: att.mimeType || "",
            sizeBytes: att.sizeBytes || 0,
            source: "CHAT",
            sourceMessageId: msg.id,
            uploaderName: msg.senderName || "",
            createdAt: msg.createdAt || "",
            createdAtEpochMs: msg.createdAtEpochMs || 0,
          });
        });
      }
    }
  }

  // 2. Announcements attachments
  for (const ann of spaceRecord?.announcements || []) {
    if (!ann?.attachmentUrl) continue;
    classifyAndPush({
      id: `ann_${ann.id}`,
      title: ann.title || ann.attachmentName || "پیوست اطلاعیه",
      name: ann.attachmentName || "",
      url: ann.attachmentUrl,
      mimeType: ann.attachmentMime || "",
      source: "ANNOUNCEMENT",
      uploaderName: ann.authorName || "",
      createdAt: ann.createdAt || "",
    });
  }

  // 3. Dedicated space files & exclusive content attachments
  for (const f of spaceRecord?.files || []) {
    if (f.membersOnly && !canViewExclusive) continue;
    classifyAndPush({ ...f, source: "SPACE_FILE" });
  }
  for (const item of spaceRecord?.exclusiveContent || []) {
    if (!item?.mediaUrl) continue;
    if (item.membersOnly && !canViewExclusive) continue;
    classifyAndPush({
      id: `exc_${item.id}`,
      title: item.title || item.fileName || "محتوای اختصاصی",
      name: item.fileName || "",
      url: item.mediaUrl,
      mimeType: item.fileMime || "",
      kind: item.contentType || "",
      source: "EXCLUSIVE",
      uploaderName: item.authorName || "",
      createdAt: item.createdAt || "",
    });
  }

  // 4. Existing CMS media items linked to this space
  for (const m of state.cmsItems?.media || []) {
    if (!m || m.active === false) continue;
    const ownerId = String(m.ownerId || m.categoryId || m.organizationId || "").trim().toLowerCase();
    if (!ownerId || !aliasSet.has(ownerId)) continue;
    const mediaUrl = String(m.videoUrl || m.mediaUrl || m.url || m.thumbnailUrl || "").trim();
    if (!mediaUrl) continue;
    classifyAndPush({
      id: `cms_${m.id}`,
      title: m.title || "رسانه مجموعه",
      name: m.title || "",
      url: mediaUrl,
      thumbnailUrl: m.thumbnailUrl || m.coverImage || "",
      kind: m.mediaType || (m.videoUrl ? "VIDEO" : "IMAGE"),
      source: "CMS_MEDIA",
      uploaderName: m.artistName || "",
      createdAt: m.createdAt || "",
    });
  }

  const byNewest = (a, b) => (b.createdAtEpochMs || 0) - (a.createdAtEpochMs || 0);
  media.sort(byNewest);
  files.sort(byNewest);
  return { media, files };
}

export function newSocialSpaceId(prefix) {
  return `${prefix}_${crypto.randomBytes(6).toString("hex")}`;
}
