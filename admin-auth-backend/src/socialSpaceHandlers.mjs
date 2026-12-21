import {
  applyApprovalValidityDates,
  applyRenewalValidityDates,
  buildSectionAuditEntry,
  canAdminManageSection,
  canAdminViewApplicantPii,
  mapActionToStatus,
  maskPhoneNumber,
  normalizeSectionStatus,
  normalizeSectionType,
} from "./sectionMembershipModule.mjs";
import {
  buildDynamicStructureCatalog,
  canonicalStructureId,
} from "./unifiedAdminModule.mjs";
import {
  ACTIVITY_STATUSES,
  ACTIVITY_STATUS_LABELS_FA,
  COMMUNITY_ROLES,
  COMMUNITY_ROLE_LABELS_FA,
  COMMUNITY_ROLE_RANK,
  canActOnTargetRole,
  collectSpaceMediaAndFiles,
  computeSpacePermissions,
  isActorBlockedInSpace,
  isManagerChatRoomId,
  isSafeObjectKey,
  isSafeSocialSpaceMediaUrl,
  managerRoomIdForSpace,
  newSocialSpaceId,
  normalizeSpaceIdentity,
  normalizeSpaceRecord,
  parseSocialSpaceRoomId,
  publicRoomIdForSpace,
  resolveActorIdFromAuth,
  resolveCommunityRole,
  resolveMembershipStatusForUser,
  sanitizeHexColor,
  socialSpaceCategoryLabelFa,
} from "./socialSpaceModule.mjs";
import { computeRsvpSummary, effectiveEventStatus } from "./socialEventModule.mjs";
import {
  buildBtmoLockedSpaceMessages,
  evaluateSpaceBtmoAccess,
  isBtmoGatedCommunitySpace,
} from "./btmoCommunityGateModule.mjs";

const ASSIGNABLE_ROLES = new Set([
  COMMUNITY_ROLES.COMMUNITY_MANAGER,
  COMMUNITY_ROLES.CHAT_MODERATOR,
  COMMUNITY_ROLES.MEMBER,
]);

function ensureSpaceRecord(svc, spaceKey, { mutate = false } = {}) {
  if (!svc.state.socialSpaces || typeof svc.state.socialSpaces !== "object" || Array.isArray(svc.state.socialSpaces)) {
    svc.state.socialSpaces = {};
  }
  const has = Object.prototype.hasOwnProperty.call(svc.state.socialSpaces, spaceKey);
  const rec = normalizeSpaceRecord(has ? svc.state.socialSpaces[spaceKey] : null, spaceKey);
  if (mutate) {
    svc.state.socialSpaces[spaceKey] = rec;
  }
  return rec;
}

function resolveTargetActor(svc, rawTarget) {
  const clean = String(rawTarget || "").trim().slice(0, 160);
  if (!clean || !isSafeObjectKey(clean)) return null;
  if (clean.startsWith("admin:")) {
    const uname = clean.slice(6).toLowerCase();
    const adm = svc.state.admins?.[uname];
    if (!adm || adm.isDeleted) return null;
    return {
      actorId: `admin:${uname}`,
      kind: "admin",
      admin: adm,
      user: null,
      fakeAuth: { ok: true, audience: "admin", admin: adm },
    };
  }
  const user = svc._findUser(clean);
  if (user && !user.isDeleted) {
    return {
      actorId: user.userId,
      kind: "user",
      user,
      admin: null,
      fakeAuth: { ok: true, audience: "user", user },
    };
  }
  const lower = clean.replace(/^@/, "").toLowerCase();
  const byUsername = Object.values(svc.state.users || {}).find(
    (u) => u && !u.isDeleted && String(u.publicUsername || "").toLowerCase() === lower
  );
  if (byUsername) {
    return {
      actorId: byUsername.userId,
      kind: "user",
      user: byUsername,
      admin: null,
      fakeAuth: { ok: true, audience: "user", user: byUsername },
    };
  }
  return null;
}

function buildActorContext(svc, auth, ident, nowMs) {
  const spaceRecord = ensureSpaceRecord(svc, ident.spaceKey);
  const publicRoomId = publicRoomIdForSpace(ident.sectionType, ident.sectionId, ident.rawId);
  const managerRoomId = managerRoomIdForSpace(ident.sectionType, ident.sectionId);
  const actorId = resolveActorIdFromAuth(auth);
  const modBans = Array.isArray(svc.state.portalConfig?.mok_chat_moderation?.bans)
    ? svc.state.portalConfig.mok_chat_moderation.bans
    : [];
  const blockInfo = auth?.ok ? isActorBlockedInSpace(spaceRecord, actorId, modBans, publicRoomId) : null;
  const membership =
    auth?.ok && auth.audience === "user"
      ? resolveMembershipStatusForUser({ state: svc.state, user: auth.user, ident, nowMs })
      : { status: "NONE", recordId: "", isActive: false, startAt: "", endAt: "", daysRemaining: -1 };
  const role = resolveCommunityRole({
    auth,
    ident,
    spaceRecord,
    isActiveMember: membership.isActive,
    isBlocked: Boolean(blockInfo),
  });
  const permissions = computeSpacePermissions(role, {
    isBlocked: Boolean(blockInfo),
    isAuthenticated: Boolean(auth?.ok),
  });
  const isAdminActor =
    auth?.ok &&
    (auth.audience === "admin" || (["Owner", "Admin"].includes(auth.user?.role) && Boolean(auth.user?.phoneVerified)));
  const btmoAccess = isBtmoGatedCommunitySpace(ident.sectionType)
    ? evaluateSpaceBtmoAccess(svc.state, auth?.ok ? auth.user : null, ident.sectionType, ident.sectionId, {
        nowMs,
        context: "CHAT",
        isAdminActor: Boolean(isAdminActor),
      })
    : { ok: true, required: false, isApproved: true, gate: null };
  if ((ident.sectionType === "HALL" || (ident.sectionType === "CLUB" && ident.sectionId === "club_public")) && auth?.ok && !blockInfo) {
    if (ident.sectionType === "HALL" || btmoAccess.ok) {
      permissions.canReadPublicChat = true;
      permissions.canPostPublicChat = true;
    }
  }
  if (isBtmoGatedCommunitySpace(ident.sectionType) && !isAdminActor && !btmoAccess.ok) {
    permissions.canReadPublicChat = false;
    permissions.canPostPublicChat = false;
    permissions.canViewExclusiveContent = false;
  }
  return { spaceRecord, publicRoomId, managerRoomId, actorId, blockInfo, membership, role, permissions, btmoAccess };
}

function resolveBaseMetadata(svc, ident, nowMs) {
  const cms = svc.state.cmsItems || {};
  const aliasSet = new Set(ident.aliases.map((a) => String(a).trim().toLowerCase()));
  const catalog = buildDynamicStructureCatalog(svc.state, null, nowMs);
  const struct =
    ident.sectionType === "COMMUNITY"
      ? null
      : catalog.structures.find(
          (s) => s.sectionType === ident.sectionType && (s.id === ident.sectionId || aliasSet.has(s.id.toLowerCase()))
        );

  let rawRecord = null;
  if (ident.sectionType === "HOUSE") {
    rawRecord = (cms.houses || []).find((h) => h && aliasSet.has(String(h.id || "").toLowerCase()));
  } else if (ident.sectionType === "CLUB") {
    rawRecord =
      (cms.venues || []).find((v) => v && aliasSet.has(String(v.id || "").toLowerCase())) ||
      (cms.clubs || []).find((c) => c && aliasSet.has(String(c.id || "").toLowerCase()));
  } else if (ident.sectionType === "HALL") {
    rawRecord =
      (cms.venues || []).find((v) => v && aliasSet.has(String(v.id || "").toLowerCase())) ||
      (svc.state.portalConfig?.mok_managed_halls?.items || []).find(
        (h) => h && aliasSet.has(String(h.id || "").toLowerCase())
      );
  } else if (ident.sectionType === "ORGANIZATION") {
    rawRecord = (cms.organizations || []).find((o) => o && aliasSet.has(String(o.id || "").toLowerCase()));
  } else if (ident.sectionType === "COMMUNITY") {
    rawRecord = (cms.categories || []).find((c) => c && aliasSet.has(String(c.id || "").toLowerCase()));
  }

  return {
    name: struct?.title || rawRecord?.name || rawRecord?.title || ident.sectionId,
    subtitle: struct?.subtitle || rawRecord?.subtitle || rawRecord?.categoryType || rawRecord?.activityType || "",
    description: struct?.description || rawRecord?.description || "",
    logoUrl: rawRecord?.logoUrl || rawRecord?.imageUrl || rawRecord?.coverImage || "",
    bannerUrl: rawRecord?.bannerImageUrl || rawRecord?.coverImage || rawRecord?.imageUrl || "",
    address: struct?.address || rawRecord?.address || rawRecord?.contactInfo || "",
    activitiesSummary: struct?.activitiesSummary || rawRecord?.activities || rawRecord?.upcomingPrograms || "",
    capacityCount: ident.sectionType === "CLUB" ? 0 : Number(struct?.capacityCount || rawRecord?.capacityCount || 0),
    active: struct ? Boolean(struct.active) : rawRecord ? rawRecord.active !== false : true,
    assignedManagerLabels: Array.isArray(struct?.assignedManagers) ? struct.assignedManagers : [],
  };
}

function collectSpaceStaffSummaries(svc, ident, spaceRecord) {
  const staff = [];
  const seen = new Set();
  const pushStaff = (actorId, role, customTitle = "") => {
    if (!actorId || seen.has(actorId)) return;
    seen.add(actorId);
    const info = svc._resolveSenderDisplayInfo(actorId);
    staff.push({
      actorId,
      displayName: info.fullName || actorId.replace(/^admin:/, ""),
      publicUsername: info.publicUsername || "",
      avatarUrl: info.avatarUrl || "",
      role,
      roleLabelFa: COMMUNITY_ROLE_LABELS_FA[role] || "",
      customTitle: String(customTitle || "").slice(0, 80),
    });
  };

  for (const adm of Object.values(svc.state.admins || {})) {
    if (!adm || adm.isDeleted || adm.isRevoked || adm.active === false) continue;
    const aid = `admin:${adm.username}`;
    const fakeAuth = { ok: true, audience: "admin", admin: adm };
    if (adm.role === "Owner") {
      pushStaff(aid, COMMUNITY_ROLES.MAIN_ADMIN, adm.displayTitle || "مدیر اصلی پلتفرم");
    } else if (ident.aliases.some((alias) => canAdminManageSection(fakeAuth, ident.membershipSectionType, alias))) {
      const r = adm.role === "Admin" ? COMMUNITY_ROLES.MAIN_ADMIN : COMMUNITY_ROLES.COMMUNITY_MANAGER;
      pushStaff(aid, r, adm.displayTitle || "");
    }
  }

  for (const [aid, entry] of Object.entries(spaceRecord.roles || {})) {
    if (!isSafeObjectKey(aid) || !entry) continue;
    const r = String(entry.role || "").toUpperCase();
    if (r === COMMUNITY_ROLES.COMMUNITY_MANAGER || r === COMMUNITY_ROLES.CHAT_MODERATOR) {
      pushStaff(aid, r, entry.customTitle || "");
    }
  }

  staff.sort((a, b) => (COMMUNITY_ROLE_RANK[b.role] || 0) - (COMMUNITY_ROLE_RANK[a.role] || 0));
  return staff;
}

function collectUnifiedMembersForSpace(svc, ident, nowMs) {
  const aliasSet = new Set(ident.aliases.map((a) => String(a).trim()));
  const memType = ident.membershipSectionType;
  const byUserId = new Map();

  const upsert = (uid, row) => {
    if (!uid) return;
    const prev = byUserId.get(uid);
    if (!prev || row.priority > prev.priority) {
      byUserId.set(uid, row);
    }
  };

  for (const sm of svc.state.sectionMemberships || []) {
    if (!sm || normalizeSectionType(sm.sectionType) !== memType) continue;
    if (!aliasSet.has(String(sm.sectionId || "").trim()) && !aliasSet.has(canonicalStructureId(memType, sm.sectionId))) {
      continue;
    }
    const status = normalizeSectionStatus(sm.status) || "PENDING";
    upsert(sm.userId, {
      priority: 3,
      membershipId: sm.id || "",
      userId: sm.userId,
      userName: sm.userName || "",
      userPhone: sm.userPhone || "",
      status,
      requestNote: sm.requestNote || "",
      joinedAt: sm.approvedAt || sm.startAt || sm.createdAt || "",
      createdAt: sm.createdAt || "",
      endAt: sm.endAt || "",
      version: Number(sm.version || 1),
    });
  }

  if (memType === "CLUB" || memType === "HOUSE") {
    for (const sp of svc.state.portalConfig?.mok_space_memberships?.items || []) {
      if (!sp || String(sp.targetType || "").toUpperCase() !== memType) continue;
      if (!aliasSet.has(String(sp.targetId || "").trim()) && !aliasSet.has(canonicalStructureId(memType, sp.targetId))) {
        continue;
      }
      const status = normalizeSectionStatus(sp.status) || "PENDING";
      upsert(sp.userId, {
        priority: 2,
        membershipId: sp.id || "",
        userId: sp.userId,
        userName: sp.userName || "",
        userPhone: sp.phone || "",
        status,
        requestNote: sp.notes || "",
        joinedAt: sp.startedAtEpochMs ? new Date(sp.startedAtEpochMs).toISOString() : "",
        createdAt: sp.createdAtText || "",
        endAt: sp.expiresAtEpochMs ? new Date(sp.expiresAtEpochMs).toISOString() : "",
        version: Number(sp.version || 1),
      });
    }
  }

  if (memType === "ORGANIZATION") {
    for (const om of svc.state.orgMemberships || []) {
      if (!om) continue;
      if (
        !aliasSet.has(String(om.organizationId || "").trim()) &&
        !aliasSet.has(canonicalStructureId("ORGANIZATION", om.organizationId))
      ) {
        continue;
      }
      const status = normalizeSectionStatus(om.status) || "PENDING";
      upsert(om.userId, {
        priority: 1,
        membershipId: om.id || "",
        userId: om.userId,
        userName: "",
        userPhone: "",
        status,
        requestNote: "",
        joinedAt: om.startAt || om.createdAt || "",
        createdAt: om.createdAt || "",
        endAt: om.endAt || "",
        version: Number(om.version || 1),
      });
    }
  }

  return Array.from(byUserId.values()).filter((r) => {
    const u = svc._findUser(r.userId);
    return !u || !u.isDeleted;
  });
}

function actorLabel(auth) {
  if (!auth?.ok) return "system";
  return auth.audience === "admin"
    ? auth.admin.username
    : auth.user.publicUsername || auth.user.userId;
}

function actorRoleLabel(auth, spaceRole) {
  if (auth?.audience === "admin") return auth.admin.role || "Admin";
  return spaceRole || auth?.user?.role || "USER";
}

function emitAccessRevokedForSpace(svc, targetActorId, ident, status, reason) {
  const pubRoom = publicRoomIdForSpace(ident.sectionType, ident.sectionId, ident.rawId);
  const mgmtRoom = managerRoomIdForSpace(ident.sectionType, ident.sectionId);
  svc._emitChatEvent({ type: "ACCESS_REVOKED", targetActorId, roomId: pubRoom, status, reason });
  svc._emitChatEvent({ type: "ACCESS_REVOKED", targetActorId, roomId: mgmtRoom, status, reason });
}

export function getSocialSpaceRoleForRoom(svc, auth, roomId) {
  const parsed = parseSocialSpaceRoomId(roomId);
  if (!parsed || parsed.malformed) return parsed;
  const nowMs = svc.nowFn();
  const ctx = buildActorContext(svc, auth, parsed, nowMs);
  return { ...parsed, ...ctx };
}

export function isUserBlockedFromSection(svc, userId, sectionType, sectionId) {
  const ident = normalizeSpaceIdentity(sectionType, sectionId);
  if (!ident || !userId) return null;
  const spaceRecord = ensureSpaceRecord(svc, ident.spaceKey);
  const publicRoomId = publicRoomIdForSpace(ident.sectionType, ident.sectionId, ident.rawId);
  const modBans = Array.isArray(svc.state.portalConfig?.mok_chat_moderation?.bans)
    ? svc.state.portalConfig.mok_chat_moderation.bans
    : [];
  return isActorBlockedInSpace(spaceRecord, userId, modBans, publicRoomId);
}

export function getSocialSpaceOverview(svc, { token = "", sectionType, sectionId }) {
  const ident = normalizeSpaceIdentity(sectionType, sectionId);
  if (!ident) {
    return { ok: false, status: 400, code: "INVALID_SPACE", message: "شناسه یا نوع مجموعه اجتماعی معتبر نیست." };
  }
  svc._expireTimedOutMemberships({ persist: false });
  const nowMs = svc.nowFn();
  const auth = token ? svc.verifyToken(token) : { ok: false };
  const ctx = buildActorContext(svc, auth.ok ? auth : null, ident, nowMs);
  const base = resolveBaseMetadata(svc, ident, nowMs);
  const ov = ctx.spaceRecord.profileOverrides || {};
  const members = collectUnifiedMembersForSpace(svc, ident, nowMs);
  const blockedIds = new Set(
    Object.entries(ctx.spaceRecord.blockedMembers || {})
      .filter(([, v]) => v && v.active !== false)
      .map(([k]) => k)
  );
  const activeMembersCount = members.filter((m) => m.status === "ACTIVE" && !blockedIds.has(m.userId)).length;
  const pendingCount = members.filter((m) => m.status === "PENDING" || m.status === "UNDER_REVIEW").length;
  const managers = collectSpaceStaffSummaries(svc, ident, ctx.spaceRecord);
  const rawActivity = String(ov.activityStatus || (base.active ? "ACTIVE" : "ARCHIVED")).toUpperCase();
  const activityStatus = ACTIVITY_STATUSES.includes(rawActivity) ? rawActivity : "ACTIVE";

  const deletedSet = new Set(svc.state.portalConfig?.mok_chat_moderation?.deletedMessageIds || []);
  const { media, files } = collectSpaceMediaAndFiles({
    state: svc.state,
    ident,
    spaceRecord: ctx.spaceRecord,
    publicRoomId: ctx.permissions.canReadPublicChat ? ctx.publicRoomId : "",
    deletedMessageIds: deletedSet,
    canViewExclusive: ctx.permissions.canViewExclusiveContent,
  });

  const pinnedPublicIds = Array.isArray(ctx.spaceRecord.pinnedByRoom?.[ctx.publicRoomId])
    ? ctx.spaceRecord.pinnedByRoom[ctx.publicRoomId]
    : [];
  const pinnedManagerIds =
    ctx.permissions.canAccessManagerChat && Array.isArray(ctx.spaceRecord.pinnedByRoom?.[ctx.managerRoomId])
      ? ctx.spaceRecord.pinnedByRoom[ctx.managerRoomId]
      : [];

  return {
    ok: true,
    status: 200,
    data: {
      spaceKey: ident.spaceKey,
      sectionType: ident.sectionType,
      sectionId: ident.sectionId,
      rawId: ident.rawId,
      categoryLabelFa: socialSpaceCategoryLabelFa(ident.sectionType),
      name: String(ov.name || base.name),
      subtitle: String(ov.subtitle || base.subtitle),
      description: String(ov.description ?? base.description),
      logoUrl: String(ov.logoUrl || base.logoUrl),
      bannerUrl: String(ov.bannerUrl || base.bannerUrl),
      accentColorHex: String(ov.accentColorHex || ""),
      activityStatus,
      activityStatusLabelFa: ACTIVITY_STATUS_LABELS_FA[activityStatus] || "فعال",
      rulesText: String(ov.rulesText || ""),
      aboutExtra: String(ov.aboutExtra || ""),
      address: String(ov.address ?? base.address),
      activitiesSummary: String(base.activitiesSummary || ""),
      capacityCount: base.capacityCount,
      memberCount: activeMembersCount,
      pendingRequestsCount: ctx.permissions.canReviewRequests ? pendingCount : 0,
      blockedCount: ctx.permissions.canManageMembers ? blockedIds.size : 0,
      announcementsCount: ctx.spaceRecord.announcements.length,
      mediaCount: media.length,
      filesCount: files.length,
      exclusiveCount: ctx.spaceRecord.exclusiveContent.filter(
        (c) => !c.membersOnly || ctx.permissions.canViewExclusiveContent
      ).length,
      publicRoomId: ctx.publicRoomId,
      managerRoomId: ctx.permissions.canAccessManagerChat ? ctx.managerRoomId : "",
      pinnedPublicMessageIds: pinnedPublicIds,
      pinnedManagerMessageIds: pinnedManagerIds,
      managers: managers.map((m) => ({
        ...m,
        actorId: ctx.permissions.canManageMembers || m.actorId === ctx.actorId ? m.actorId : "",
      })),
      myMembership: {
        status: ctx.blockInfo ? "BLOCKED" : ctx.membership.status,
        recordId: ctx.membership.recordId,
        isActive: !ctx.blockInfo && ctx.membership.isActive,
        isBlocked: Boolean(ctx.blockInfo),
        blockReason: ctx.blockInfo?.reason || "",
        startAt: ctx.membership.startAt,
        endAt: ctx.membership.endAt,
        daysRemaining: ctx.membership.daysRemaining,
        allowResubmit: Boolean(ctx.membership.allowResubmit),
      },
      permissions: ctx.permissions,
      btmoGate: isBtmoGatedCommunitySpace(ident.sectionType)
        ? (() => {
            const copy = buildBtmoLockedSpaceMessages({
              sectionType: ident.sectionType,
              sectionId: ident.sectionId,
              spaceTitle: String(ov.name || base.name),
            });
            const g = ctx.btmoAccess?.gate;
            return {
              required: true,
              isApproved: Boolean(ctx.btmoAccess?.ok),
              status: ctx.btmoAccess?.adminBypass ? "APPROVED" : (g?.status || "NOT_REGISTERED"),
              membershipId: g?.membershipId || "",
              approvedAtMs: Number(g?.approvedAtMs || 0),
              rejectionReason: g?.rejectionReason || "",
              deactivationReason: g?.deactivationReason || "",
              lockedMembershipMessageFa: copy.membershipMessageFa,
              lockedMembershipButtonFa: copy.membershipButtonFa,
              lockedChatMessageFa: copy.chatMessageFa,
              lockedChatButtonFa: copy.chatButtonFa,
            };
          })()
        : null,
    },
  };
}

export function updateSocialSpaceInfo(svc, { token, sectionType, sectionId, patch = {} }) {
  const auth = svc.verifyToken(token);
  if (!auth.ok) return auth;
  const ident = normalizeSpaceIdentity(sectionType, sectionId);
  if (!ident) return { ok: false, status: 400, code: "INVALID_SPACE", message: "شناسه مجموعه معتبر نیست." };
  const nowMs = svc.nowFn();
  const ctx = buildActorContext(svc, auth, ident, nowMs);
  if (!ctx.permissions.canManageInfo) {
    return { ok: false, status: 403, code: "FORBIDDEN", message: "فقط مدیر اصلی یا مدیر مجموعه مجاز به ویرایش اطلاعات این مجموعه است." };
  }
  const cleanPatch = patch && typeof patch === "object" ? patch : {};
  const urlFields = ["logoUrl", "bannerUrl"];
  for (const field of urlFields) {
    if (cleanPatch[field] !== undefined && !isSafeSocialSpaceMediaUrl(cleanPatch[field])) {
      return { ok: false, status: 400, code: "INVALID_URL", message: "نشانی تصویر واردشده معتبر یا ایمن نیست." };
    }
  }
  const rec = ensureSpaceRecord(svc, ident.spaceKey, { mutate: true });
  const next = { ...(rec.profileOverrides || {}) };
  if (cleanPatch.name !== undefined) {
    const v = String(cleanPatch.name || "").trim().slice(0, 160);
    if (!v) return { ok: false, status: 400, code: "INVALID_NAME", message: "نام مجموعه نمی‌تواند خالی باشد." };
    next.name = v;
  }
  if (cleanPatch.subtitle !== undefined) next.subtitle = String(cleanPatch.subtitle || "").trim().slice(0, 200);
  if (cleanPatch.description !== undefined) next.description = String(cleanPatch.description || "").trim().slice(0, 2500);
  if (cleanPatch.logoUrl !== undefined) next.logoUrl = String(cleanPatch.logoUrl || "").trim().slice(0, 1000);
  if (cleanPatch.bannerUrl !== undefined) next.bannerUrl = String(cleanPatch.bannerUrl || "").trim().slice(0, 1000);
  if (cleanPatch.rulesText !== undefined) next.rulesText = String(cleanPatch.rulesText || "").trim().slice(0, 3000);
  if (cleanPatch.aboutExtra !== undefined) next.aboutExtra = String(cleanPatch.aboutExtra || "").trim().slice(0, 3000);
  if (cleanPatch.address !== undefined) next.address = String(cleanPatch.address || "").trim().slice(0, 400);
  if (cleanPatch.accentColorHex !== undefined) next.accentColorHex = sanitizeHexColor(cleanPatch.accentColorHex);
  if (cleanPatch.activityStatus !== undefined) {
    const st = String(cleanPatch.activityStatus || "").trim().toUpperCase();
    if (!ACTIVITY_STATUSES.includes(st)) {
      return { ok: false, status: 400, code: "INVALID_ACTIVITY_STATUS", message: "وضعیت فعالیت معتبر نیست." };
    }
    next.activityStatus = st;
  }
  const nowIso = new Date(nowMs).toISOString();
  rec.profileOverrides = next;
  rec.updatedAt = nowIso;
  svc._recordAuditLog({
    actorUsername: actorLabel(auth),
    actorRole: actorRoleLabel(auth, ctx.role),
    action: "SOCIAL_SPACE_UPDATE_INFO",
    targetType: "social_space",
    targetId: ident.spaceKey,
    summary: `به‌روزرسانی اطلاعات مجموعه ${ident.spaceKey}`,
  });
  svc._persist();
  return getSocialSpaceOverview(svc, { token, sectionType, sectionId });
}

export function joinOrRequestSocialSpace(svc, { token, sectionType, sectionId, note = "", sectionTitle = "" }) {
  const auth = svc.verifyToken(token);
  if (!auth.ok) return auth;
  if (auth.audience !== "user" || !auth.user) {
    return { ok: false, status: 403, code: "USER_ACCOUNT_REQUIRED", message: "ثبت درخواست عضویت تنها با حساب کاربری امکان‌پذیر است." };
  }
  const ident = normalizeSpaceIdentity(sectionType, sectionId);
  if (!ident) return { ok: false, status: 400, code: "INVALID_SPACE", message: "شناسه مجموعه معتبر نیست." };
  const blockInfo = isUserBlockedFromSection(svc, auth.user.userId, ident.sectionType, ident.sectionId);
  if (blockInfo) {
    return { ok: false, status: 403, code: "USER_BLOCKED", message: blockInfo.reason || "دسترسی شما به این مجموعه مسدود شده است." };
  }
  const base = resolveBaseMetadata(svc, ident, svc.nowFn());
  if (isBtmoGatedCommunitySpace(ident.sectionType)) {
    const btmoCheck = evaluateSpaceBtmoAccess(svc.state, auth.user, ident.sectionType, ident.sectionId, {
      nowMs: svc.nowFn(),
      spaceTitle: String(sectionTitle || base.name || ident.sectionId),
      context: "MEMBERSHIP",
      isAdminActor: false,
    });
    if (!btmoCheck.ok) {
      return {
        ok: false,
        status: btmoCheck.status || 403,
        code: btmoCheck.code || "BTMO_MEMBERSHIP_REQUIRED",
        gateStatus: btmoCheck.gateStatus || "NOT_REGISTERED",
        message: btmoCheck.message,
      };
    }
  }
  return svc.requestSectionMembership({
    token,
    sectionType: ident.membershipSectionType,
    sectionId: ident.sectionId,
    sectionTitle: String(sectionTitle || base.name || ident.sectionId).slice(0, 200),
    requestNote: String(note || "").slice(0, 1000),
  });
}

export function leaveSocialSpace(svc, { token, sectionType, sectionId, reason = "" }) {
  const auth = svc.verifyToken(token);
  if (!auth.ok) return auth;
  if (auth.audience !== "user" || !auth.user) {
    return { ok: false, status: 403, code: "USER_ACCOUNT_REQUIRED", message: "خروج از مجموعه تنها برای اعضای کاربری قابل انجام است." };
  }
  const ident = normalizeSpaceIdentity(sectionType, sectionId);
  if (!ident) return { ok: false, status: 400, code: "INVALID_SPACE", message: "شناسه مجموعه معتبر نیست." };
  const uid = auth.user.userId;
  const nowMs = svc.nowFn();
  const nowIso = new Date(nowMs).toISOString();
  const cleanReason = String(reason || "خروج داوطلبانه عضو").trim().slice(0, 400);
  const aliasSet = new Set(ident.aliases.map((a) => String(a).trim()));
  const memType = ident.membershipSectionType;
  let updated = false;

  for (const sm of svc.state.sectionMemberships || []) {
    if (!sm || sm.userId !== uid || normalizeSectionType(sm.sectionType) !== memType) continue;
    if (!aliasSet.has(String(sm.sectionId || "").trim()) && !aliasSet.has(canonicalStructureId(memType, sm.sectionId))) continue;
    const prevStatus = normalizeSectionStatus(sm.status) || "PENDING";
    if (["ACTIVE", "PENDING", "UNDER_REVIEW"].includes(prevStatus)) {
      sm.status = "REVOKED";
      sm.cancellationReason = cleanReason;
      sm.allowResubmit = true;
      sm.leftVoluntarily = true;
      sm.updatedAt = nowIso;
      sm.version = Number(sm.version || 1) + 1;
      svc._syncSectionToLegacySpaces(sm, auth.user.phone || uid);
      svc.state.sectionMembershipAuditLogs = svc.state.sectionMembershipAuditLogs || [];
      svc.state.sectionMembershipAuditLogs.push(
        buildSectionAuditEntry({
          membershipId: sm.id,
          userId: uid,
          sectionType: sm.sectionType,
          sectionId: sm.sectionId,
          actorUsername: auth.user.publicUsername || uid,
          actorRole: auth.user.role || "USER",
          action: "VOLUNTARY_LEAVE",
          previousStatus: prevStatus,
          newStatus: "REVOKED",
          note: cleanReason,
          nowIso,
        })
      );
      updated = true;
    }
  }

  const spaceItems = svc.state.portalConfig?.mok_space_memberships?.items;
  if ((memType === "CLUB" || memType === "HOUSE") && Array.isArray(spaceItems)) {
    for (const sp of spaceItems) {
      if (!sp || String(sp.targetType || "").toUpperCase() !== memType) continue;
      if (!aliasSet.has(String(sp.targetId || "").trim()) && !aliasSet.has(canonicalStructureId(memType, sp.targetId))) continue;
      if (sp.userId !== uid && (!auth.user.phone || sp.phone !== auth.user.phone)) continue;
      if (["ACTIVE", "APPROVED", "PENDING"].includes(String(sp.status || "").toUpperCase())) {
        sp.status = "REVOKED";
        sp.cancellationReason = cleanReason;
        sp.updatedAtEpochMs = nowMs;
        updated = true;
      }
    }
  }

  if (memType === "ORGANIZATION" && Array.isArray(svc.state.orgMemberships)) {
    for (const om of svc.state.orgMemberships) {
      if (!om || om.userId !== uid) continue;
      if (!aliasSet.has(String(om.organizationId || "").trim()) && !aliasSet.has(canonicalStructureId("ORGANIZATION", om.organizationId))) continue;
      if (["APPROVED", "ACTIVE", "PENDING"].includes(String(om.status || "").toUpperCase())) {
        om.status = "REVOKED";
        om.updatedAt = nowIso;
        updated = true;
      }
    }
  }

  const rec = ensureSpaceRecord(svc, ident.spaceKey, { mutate: true });
  if (Object.prototype.hasOwnProperty.call(rec.roles, uid)) {
    delete rec.roles[uid];
    updated = true;
  }

  if (!updated) {
    return { ok: false, status: 404, code: "NOT_A_MEMBER", message: "عضویت فعالی برای شما در این مجموعه یافت نشد." };
  }

  rec.updatedAt = nowIso;
  svc._persist();
  emitAccessRevokedForSpace(svc, uid, ident, "REVOKED", "از این مجموعه خارج شدید.");
  return { ok: true, status: 200, data: { left: true, spaceKey: ident.spaceKey, allowResubmit: true } };
}

export function listSocialSpaceMembers(svc, { token = "", sectionType, sectionId, query = "", filter = "ALL" }) {
  const ident = normalizeSpaceIdentity(sectionType, sectionId);
  if (!ident) return { ok: false, status: 400, code: "INVALID_SPACE", message: "شناسه مجموعه معتبر نیست." };
  svc._expireTimedOutMemberships({ persist: false });
  const nowMs = svc.nowFn();
  const auth = token ? svc.verifyToken(token) : { ok: false };
  const ctx = buildActorContext(svc, auth.ok ? auth : null, ident, nowMs);
  const canManage = ctx.permissions.canManageMembers;
  const canReview = ctx.permissions.canReviewRequests;
  const canViewPii = Boolean(auth.ok && auth.audience === "admin" && canAdminViewApplicantPii(auth));
  const q = String(query || "").trim().toLowerCase();
  const f = String(filter || "ALL").trim().toUpperCase();

  const staffList = collectSpaceStaffSummaries(svc, ident, ctx.spaceRecord);
  const staffMap = new Map(staffList.map((s) => [s.actorId, s]));
  const rawMembers = collectUnifiedMembersForSpace(svc, ident, nowMs);
  const modBans = Array.isArray(svc.state.portalConfig?.mok_chat_moderation?.bans)
    ? svc.state.portalConfig.mok_chat_moderation.bans
    : [];

  const memberItems = [];
  const seen = new Set();
  const pendingRequests = [];
  const blockedMembers = [];

  for (const s of staffList) {
    seen.add(s.actorId);
    const entry = {
      id: canManage || s.actorId === ctx.actorId ? s.actorId : "",
      publicUsername: s.publicUsername,
      displayName: s.displayName,
      avatarUrl: s.avatarUrl,
      primaryInstrument: "",
      communityRole: s.role,
      roleLabelFa: s.roleLabelFa,
      customTitle: s.customTitle,
      membershipStatus: "ACTIVE",
      joinedAt: "",
      isBlocked: false,
      isStaff: true,
    };
    if (
      (!q || entry.displayName.toLowerCase().includes(q) || entry.publicUsername.toLowerCase().includes(q)) &&
      (f === "ALL" || f === "STAFF" || f === "ACTIVE")
    ) {
      memberItems.push(entry);
    }
  }

  for (const row of rawMembers) {
    const info = svc._resolveSenderDisplayInfo(row.userId);
    const user = svc._findUser(row.userId);
    const block = isActorBlockedInSpace(ctx.spaceRecord, row.userId, modBans, ctx.publicRoomId);
    const displayName = info.fullName || row.userName || "عضو MOK";
    const publicUsername = info.publicUsername || "";

    if ((row.status === "PENDING" || row.status === "UNDER_REVIEW") && canReview && !block) {
      pendingRequests.push({
        membershipId: row.membershipId,
        userId: row.userId,
        displayName,
        publicUsername,
        avatarUrl: info.avatarUrl || "",
        maskedPhone: canViewPii ? maskPhoneNumber(row.userPhone || user?.phone || "") : "",
        primaryInstrument: user?.primaryInstrument || "",
        status: row.status,
        requestNote: row.requestNote || "",
        createdAt: row.createdAt || "",
        version: row.version || 1,
      });
    }

    if (seen.has(row.userId)) continue;
    if (row.status !== "ACTIVE" && !canManage) continue;
    if (block && !canManage) continue;
    if (row.status !== "ACTIVE" && !block) continue;

    seen.add(row.userId);
    const staffInfo = staffMap.get(row.userId);
    const role = staffInfo ? staffInfo.role : COMMUNITY_ROLES.MEMBER;
    const item = {
      id: canManage || ctx.permissions.canModerateMessages || row.userId === ctx.actorId ? row.userId : "",
      publicUsername,
      displayName,
      avatarUrl: info.avatarUrl || "",
      primaryInstrument: user?.primaryInstrument || "",
      communityRole: role,
      roleLabelFa: COMMUNITY_ROLE_LABELS_FA[role] || COMMUNITY_ROLE_LABELS_FA.MEMBER,
      customTitle: staffInfo?.customTitle || "",
      membershipStatus: block ? "BLOCKED" : row.status,
      joinedAt: row.joinedAt || "",
      endAt: canManage || row.userId === ctx.actorId ? row.endAt || "" : "",
      isBlocked: Boolean(block),
      isStaff: role !== COMMUNITY_ROLES.MEMBER,
    };

    const matchesQuery = !q || displayName.toLowerCase().includes(q) || publicUsername.toLowerCase().includes(q);
    const matchesFilter =
      f === "ALL" ||
      (f === "ACTIVE" && !block) ||
      (f === "STAFF" && item.isStaff) ||
      (f === "BLOCKED" && Boolean(block) && canManage);
    if (matchesQuery && matchesFilter) {
      memberItems.push(item);
    }
  }

  if (canManage || ctx.permissions.canBlockMembers) {
    for (const [uid, b] of Object.entries(ctx.spaceRecord.blockedMembers || {})) {
      if (!b || b.active === false) continue;
      const info = svc._resolveSenderDisplayInfo(uid);
      blockedMembers.push({
        userId: uid,
        displayName: info.fullName || b.userName || "کاربر مسدود",
        publicUsername: info.publicUsername || "",
        avatarUrl: info.avatarUrl || "",
        reason: String(b.reason || ""),
        blockedBy: String(b.blockedBy || ""),
        blockedAt: String(b.blockedAt || ""),
      });
    }
  }

  memberItems.sort(
    (a, b) =>
      (COMMUNITY_ROLE_RANK[b.communityRole] || 0) - (COMMUNITY_ROLE_RANK[a.communityRole] || 0) ||
      a.displayName.localeCompare(b.displayName, "fa")
  );

  return {
    ok: true,
    status: 200,
    data: {
      spaceKey: ident.spaceKey,
      members: memberItems,
      pendingRequests: canReview ? pendingRequests : [],
      blockedMembers: canManage || ctx.permissions.canBlockMembers ? blockedMembers : [],
      totalCount: memberItems.length,
    },
  };
}

export function updateSocialSpaceMemberRole(svc, { token, sectionType, sectionId, targetUserId, role, customTitle = "" }) {
  const auth = svc.verifyToken(token);
  if (!auth.ok) return auth;
  const ident = normalizeSpaceIdentity(sectionType, sectionId);
  if (!ident) return { ok: false, status: 400, code: "INVALID_SPACE", message: "شناسه مجموعه معتبر نیست." };
  const nowMs = svc.nowFn();
  const ctx = buildActorContext(svc, auth, ident, nowMs);
  const desiredRole = String(role || "").trim().toUpperCase();
  if (!ASSIGNABLE_ROLES.has(desiredRole)) {
    return { ok: false, status: 400, code: "INVALID_ROLE", message: "نقش انتخاب‌شده معتبر نیست. نقش مدیر اصلی فقط از طریق مدیریت کل سیستم تعیین می‌شود." };
  }
  if (desiredRole === COMMUNITY_ROLES.COMMUNITY_MANAGER && !ctx.permissions.canAssignCommunityManager) {
    return { ok: false, status: 403, code: "FORBIDDEN", message: "فقط مدیر اصلی می‌تواند مدیر مجموعه تعیین کند." };
  }
  if (desiredRole !== COMMUNITY_ROLES.COMMUNITY_MANAGER && !ctx.permissions.canAssignChatModerator) {
    return { ok: false, status: 403, code: "FORBIDDEN", message: "شما مجوز تغییر سطح دسترسی اعضا را ندارید." };
  }
  const target = resolveTargetActor(svc, targetUserId);
  if (!target) return { ok: false, status: 404, code: "USER_NOT_FOUND", message: "کاربر موردنظر یافت نشد." };
  if (target.actorId === ctx.actorId && ctx.role !== COMMUNITY_ROLES.MAIN_ADMIN) {
    return { ok: false, status: 403, code: "SELF_ROLE_FORBIDDEN", message: "امکان تغییر نقش کاربری خودتان وجود ندارد." };
  }
  const modBans = Array.isArray(svc.state.portalConfig?.mok_chat_moderation?.bans)
    ? svc.state.portalConfig.mok_chat_moderation.bans
    : [];
  if (
    desiredRole !== COMMUNITY_ROLES.MEMBER &&
    isActorBlockedInSpace(ctx.spaceRecord, target.actorId, modBans, ctx.publicRoomId)
  ) {
    return { ok: false, status: 409, code: "USER_BLOCKED", message: "این کاربر در مجموعه مسدود است؛ ابتدا رفع مسدودیت کنید." };
  }
  const targetMem =
    target.kind === "user"
      ? resolveMembershipStatusForUser({ state: svc.state, user: target.user, ident, nowMs })
      : { isActive: true };
  const targetRole = resolveCommunityRole({
    auth: target.fakeAuth,
    ident,
    spaceRecord: ctx.spaceRecord,
    isActiveMember: targetMem.isActive,
  });
  if (!canActOnTargetRole(ctx.role, targetRole)) {
    return { ok: false, status: 403, code: "INSUFFICIENT_RANK", message: "امکان تغییر نقش مدیران هم‌رده یا بالاتر وجود ندارد." };
  }
  const rec = ensureSpaceRecord(svc, ident.spaceKey, { mutate: true });
  const nowIso = new Date(nowMs).toISOString();
  if (desiredRole === COMMUNITY_ROLES.MEMBER) {
    delete rec.roles[target.actorId];
    if (targetRole === COMMUNITY_ROLES.COMMUNITY_MANAGER || targetRole === COMMUNITY_ROLES.CHAT_MODERATOR) {
      svc._emitChatEvent({
        type: "ACCESS_REVOKED",
        targetActorId: target.actorId,
        roomId: ctx.managerRoomId,
        status: "ROLE_CHANGED",
        reason: "دسترسی شما به گفتگوی مدیران این مجموعه تغییر یافت.",
      });
    }
  } else {
    rec.roles[target.actorId] = {
      role: desiredRole,
      customTitle: String(customTitle || "").trim().slice(0, 80),
      assignedBy: ctx.actorId,
      assignedAt: nowIso,
    };
  }
  rec.updatedAt = nowIso;
  svc._recordAuditLog({
    actorUsername: actorLabel(auth),
    actorRole: actorRoleLabel(auth, ctx.role),
    action: "SOCIAL_SPACE_ROLE_UPDATE",
    targetType: "social_space",
    targetId: ident.spaceKey,
    summary: `تغییر نقش ${target.actorId} در ${ident.spaceKey} از ${targetRole} به ${desiredRole}`,
  });
  svc._persist();
  return {
    ok: true,
    status: 200,
    data: {
      spaceKey: ident.spaceKey,
      targetUserId: target.actorId,
      role: desiredRole,
      roleLabelFa: COMMUNITY_ROLE_LABELS_FA[desiredRole] || "",
    },
  };
}

export function removeSocialSpaceMember(svc, { token, sectionType, sectionId, targetUserId, reason = "" }) {
  const auth = svc.verifyToken(token);
  if (!auth.ok) return auth;
  const ident = normalizeSpaceIdentity(sectionType, sectionId);
  if (!ident) return { ok: false, status: 400, code: "INVALID_SPACE", message: "شناسه مجموعه معتبر نیست." };
  const nowMs = svc.nowFn();
  const ctx = buildActorContext(svc, auth, ident, nowMs);
  if (!ctx.permissions.canRemoveMembers) {
    return { ok: false, status: 403, code: "FORBIDDEN", message: "شما مجوز حذف عضو از این مجموعه را ندارید." };
  }
  const target = resolveTargetActor(svc, targetUserId);
  if (!target) return { ok: false, status: 404, code: "USER_NOT_FOUND", message: "کاربر موردنظر یافت نشد." };
  if (target.actorId === ctx.actorId) {
    return { ok: false, status: 400, code: "USE_LEAVE", message: "برای خروج از مجموعه از گزینه خروج استفاده کنید." };
  }
  const targetMem =
    target.kind === "user"
      ? resolveMembershipStatusForUser({ state: svc.state, user: target.user, ident, nowMs })
      : { isActive: true };
  const targetRole = resolveCommunityRole({
    auth: target.fakeAuth,
    ident,
    spaceRecord: ctx.spaceRecord,
    isActiveMember: targetMem.isActive,
  });
  if (!canActOnTargetRole(ctx.role, targetRole)) {
    return { ok: false, status: 403, code: "INSUFFICIENT_RANK", message: "امکان حذف مدیران هم‌رده یا بالاتر وجود ندارد." };
  }
  const cleanReason = String(reason || "حذف عضو توسط مدیریت مجموعه").trim().slice(0, 400);
  const nowIso = new Date(nowMs).toISOString();
  const aliasSet = new Set(ident.aliases.map((a) => String(a).trim()));
  const memType = ident.membershipSectionType;

  if (target.kind === "user") {
    for (const sm of svc.state.sectionMemberships || []) {
      if (!sm || sm.userId !== target.actorId || normalizeSectionType(sm.sectionType) !== memType) continue;
      if (!aliasSet.has(String(sm.sectionId || "").trim()) && !aliasSet.has(canonicalStructureId(memType, sm.sectionId))) continue;
      sm.status = "REVOKED";
      sm.cancellationReason = cleanReason;
      sm.allowResubmit = false;
      sm.reviewedBy = actorLabel(auth);
      sm.reviewedAt = nowIso;
      sm.updatedAt = nowIso;
      sm.version = Number(sm.version || 1) + 1;
      svc._syncSectionToLegacySpaces(sm, actorLabel(auth));
    }
    if ((memType === "CLUB" || memType === "HOUSE") && Array.isArray(svc.state.portalConfig?.mok_space_memberships?.items)) {
      for (const sp of svc.state.portalConfig.mok_space_memberships.items) {
        if (!sp || String(sp.targetType || "").toUpperCase() !== memType) continue;
        if (!aliasSet.has(String(sp.targetId || "").trim()) && !aliasSet.has(canonicalStructureId(memType, sp.targetId))) continue;
        if (sp.userId !== target.actorId) continue;
        sp.status = "REVOKED";
        sp.cancellationReason = cleanReason;
        sp.updatedAtEpochMs = nowMs;
      }
    }
    if (memType === "ORGANIZATION" && Array.isArray(svc.state.orgMemberships)) {
      for (const om of svc.state.orgMemberships) {
        if (!om || om.userId !== target.actorId) continue;
        if (!aliasSet.has(String(om.organizationId || "").trim()) && !aliasSet.has(canonicalStructureId("ORGANIZATION", om.organizationId))) continue;
        om.status = "REVOKED";
        om.updatedAt = nowIso;
      }
    }
  }
  const rec = ensureSpaceRecord(svc, ident.spaceKey, { mutate: true });
  delete rec.roles[target.actorId];
  rec.updatedAt = nowIso;
  svc._recordAuditLog({
    actorUsername: actorLabel(auth),
    actorRole: actorRoleLabel(auth, ctx.role),
    action: "SOCIAL_SPACE_REMOVE_MEMBER",
    targetType: "social_space",
    targetId: ident.spaceKey,
    summary: `حذف عضو ${target.actorId} از ${ident.spaceKey}: ${cleanReason}`,
  });
  svc._persist();
  emitAccessRevokedForSpace(svc, target.actorId, ident, "REVOKED", cleanReason);
  return { ok: true, status: 200, data: { removed: true, targetUserId: target.actorId } };
}

export function setSocialSpaceMemberBlock(svc, { token, sectionType, sectionId, targetUserId, blocked = true, reason = "" }) {
  const auth = svc.verifyToken(token);
  if (!auth.ok) return auth;
  const ident = normalizeSpaceIdentity(sectionType, sectionId);
  if (!ident) return { ok: false, status: 400, code: "INVALID_SPACE", message: "شناسه مجموعه معتبر نیست." };
  const nowMs = svc.nowFn();
  const ctx = buildActorContext(svc, auth, ident, nowMs);
  if (!ctx.permissions.canBlockMembers) {
    return { ok: false, status: 403, code: "FORBIDDEN", message: "شما مجوز مسدودسازی یا رفع مسدودیت اعضا را ندارید." };
  }
  const target = resolveTargetActor(svc, targetUserId);
  if (!target) return { ok: false, status: 404, code: "USER_NOT_FOUND", message: "کاربر موردنظر یافت نشد." };
  if (target.actorId === ctx.actorId) {
    return { ok: false, status: 400, code: "SELF_BLOCK_FORBIDDEN", message: "امکان مسدود کردن حساب خودتان وجود ندارد." };
  }
  const targetMem =
    target.kind === "user"
      ? resolveMembershipStatusForUser({ state: svc.state, user: target.user, ident, nowMs })
      : { isActive: true };
  const targetRole = resolveCommunityRole({
    auth: target.fakeAuth,
    ident,
    spaceRecord: ctx.spaceRecord,
    isActiveMember: targetMem.isActive,
  });
  if (!canActOnTargetRole(ctx.role, targetRole)) {
    return { ok: false, status: 403, code: "INSUFFICIENT_RANK", message: "امکان مسدودسازی مدیران هم‌رده یا بالاتر وجود ندارد." };
  }
  const rec = ensureSpaceRecord(svc, ident.spaceKey, { mutate: true });
  const nowIso = new Date(nowMs).toISOString();
  const cleanReason = String(reason || "مسدودسازی توسط مدیریت مجموعه").trim().slice(0, 400);
  svc.state.portalConfig = svc.state.portalConfig || {};
  const mod = svc.state.portalConfig.mok_chat_moderation || { disabledRoomIds: [], bans: [], deletedMessageIds: [], messageReactions: {} };
  mod.bans = Array.isArray(mod.bans) ? mod.bans : [];

  if (blocked) {
    const info = svc._resolveSenderDisplayInfo(target.actorId);
    rec.blockedMembers[target.actorId] = {
      userId: target.actorId,
      userName: info.fullName || target.actorId,
      reason: cleanReason,
      blockedBy: ctx.actorId,
      blockedAt: nowIso,
      active: true,
    };
    delete rec.roles[target.actorId];
    mod.bans = mod.bans.filter((b) => !(b.roomId === ctx.publicRoomId && b.userId === target.actorId));
    mod.bans.push({
      roomId: ctx.publicRoomId,
      userId: target.actorId,
      userName: info.fullName || "",
      banned: true,
      muted: true,
      reason: cleanReason,
      updatedBy: actorLabel(auth),
      updatedAt: nowIso,
    });
    emitAccessRevokedForSpace(svc, target.actorId, ident, "BLOCKED", cleanReason);
  } else {
    delete rec.blockedMembers[target.actorId];
    mod.bans = mod.bans.filter((b) => !(b.roomId === ctx.publicRoomId && b.userId === target.actorId));
  }
  svc.state.portalConfig.mok_chat_moderation = mod;
  rec.updatedAt = nowIso;
  svc._recordAuditLog({
    actorUsername: actorLabel(auth),
    actorRole: actorRoleLabel(auth, ctx.role),
    action: blocked ? "SOCIAL_SPACE_BLOCK_MEMBER" : "SOCIAL_SPACE_UNBLOCK_MEMBER",
    targetType: "social_space",
    targetId: ident.spaceKey,
    summary: `${blocked ? "مسدودسازی" : "رفع مسدودیت"} ${target.actorId} در ${ident.spaceKey}`,
  });
  svc._persist();
  return { ok: true, status: 200, data: { targetUserId: target.actorId, blocked: Boolean(blocked) } };
}

export function reviewSocialSpaceMembershipRequest(svc, { token, sectionType, sectionId, membershipId, action, note = "", allowResubmit = undefined }) {
  const auth = svc.verifyToken(token);
  if (!auth.ok) return auth;
  const ident = normalizeSpaceIdentity(sectionType, sectionId);
  if (!ident) return { ok: false, status: 400, code: "INVALID_SPACE", message: "شناسه مجموعه معتبر نیست." };
  const nowMs = svc.nowFn();
  const ctx = buildActorContext(svc, auth, ident, nowMs);
  if (!ctx.permissions.canReviewRequests) {
    return { ok: false, status: 403, code: "FORBIDDEN", message: "شما مجوز بررسی درخواست‌های عضویت این مجموعه را ندارید." };
  }
  const cleanId = String(membershipId || "").trim();
  const target = (svc.state.sectionMemberships || []).find((m) => m && m.id === cleanId);
  if (!target) {
    return { ok: false, status: 404, code: "NOT_FOUND", message: "درخواست عضویت یافت نشد." };
  }
  const aliasSet = new Set(ident.aliases.map((a) => String(a).trim()));
  if (
    normalizeSectionType(target.sectionType) !== ident.membershipSectionType ||
    (!aliasSet.has(String(target.sectionId || "").trim()) &&
      !aliasSet.has(canonicalStructureId(ident.membershipSectionType, target.sectionId)))
  ) {
    return { ok: false, status: 403, code: "CROSS_SPACE_FORBIDDEN", message: "این درخواست متعلق به مجموعه دیگری است." };
  }
  if (String(action || "").trim().toUpperCase() === "APPROVE") {
    const blocked = isUserBlockedFromSection(svc, target.userId, ident.sectionType, ident.sectionId);
    if (blocked) {
      return { ok: false, status: 409, code: "USER_BLOCKED", message: "این کاربر در مجموعه مسدود است؛ ابتدا رفع مسدودیت کنید." };
    }
  }
  if (auth.audience === "admin" && canAdminManageSection(auth, target.sectionType, target.sectionId)) {
    return svc.updateSectionMembershipAction({
      token,
      membershipId: cleanId,
      action,
      adminNote: note,
      reason: note,
      allowResubmit,
    });
  }
  const prevStatus = normalizeSectionStatus(target.status) || "PENDING";
  const transition = mapActionToStatus(action, prevStatus);
  if (!transition.ok) return { ok: false, status: 400, code: "INVALID_ACTION", message: transition.message };
  if (transition.action === "APPROVE") {
    const blocked = isUserBlockedFromSection(svc, target.userId, ident.sectionType, ident.sectionId);
    if (blocked) {
      return { ok: false, status: 409, code: "USER_BLOCKED", message: "این کاربر در مجموعه مسدود است؛ ابتدا رفع مسدودیت کنید." };
    }
  }
  const nowIso = new Date(nowMs).toISOString();
  const reviewer = actorLabel(auth);
  if (transition.action === "RENEW") {
    applyRenewalValidityDates(target, nowMs, { actorUsername: reviewer, actorRole: ctx.role, reason: note || "تمدید عضویت" });
  } else {
    target.status = transition.status;
    target.reviewedBy = reviewer;
    target.reviewedAt = nowIso;
    target.updatedAt = nowIso;
    if (transition.action === "APPROVE") {
      applyApprovalValidityDates(target, nowMs, { actorUsername: reviewer });
    } else {
      target.version = Number(target.version || 1) + 1;
      if (transition.action === "REJECT") target.rejectionReason = String(note || "").slice(0, 600);
      if (transition.action === "REVOKE") target.cancellationReason = String(note || "").slice(0, 600);
    }
  }
  if (typeof allowResubmit === "boolean") target.allowResubmit = allowResubmit;
  if (note) target.adminNote = String(note).slice(0, 600);
  svc._syncSectionToLegacySpaces(target, reviewer);
  svc.state.sectionMembershipAuditLogs = svc.state.sectionMembershipAuditLogs || [];
  svc.state.sectionMembershipAuditLogs.push(
    buildSectionAuditEntry({
      membershipId: target.id,
      userId: target.userId,
      sectionType: target.sectionType,
      sectionId: target.sectionId,
      actorUsername: reviewer,
      actorRole: ctx.role,
      action: transition.action,
      previousStatus: prevStatus,
      newStatus: target.status,
      note: String(note || "").slice(0, 600),
      nowIso,
    })
  );
  if (["REJECTED", "REVOKED", "SUSPENDED"].includes(target.status)) {
    emitAccessRevokedForSpace(svc, target.userId, ident, target.status, String(note || "وضعیت عضویت شما تغییر کرد."));
  }
  svc._persist();
  return { ok: true, status: 200, data: { membershipId: target.id, status: target.status, version: target.version } };
}

export function listSocialSpaceAnnouncements(svc, { token = "", sectionType, sectionId }) {
  const ident = normalizeSpaceIdentity(sectionType, sectionId);
  if (!ident) return { ok: false, status: 400, code: "INVALID_SPACE", message: "شناسه مجموعه معتبر نیست." };
  const auth = token ? svc.verifyToken(token) : { ok: false };
  const ctx = buildActorContext(svc, auth.ok ? auth : null, ident, svc.nowFn());
  const items = [...ctx.spaceRecord.announcements]
    .sort(
      (a, b) => Number(Boolean(b.isPinned)) - Number(Boolean(a.isPinned)) || (b.createdAtEpochMs || 0) - (a.createdAtEpochMs || 0)
    )
    .map((a) => ({
      ...a,
      authorId: ctx.permissions.canManageMembers || a.authorId === ctx.actorId ? a.authorId : "",
    }));
  return { ok: true, status: 200, data: { spaceKey: ident.spaceKey, announcements: items } };
}

export function createSocialSpaceAnnouncement(svc, { token, sectionType, sectionId, title, body, attachmentUrl = "", attachmentName = "", attachmentMime = "", isPinned = false, alsoPostToChat = true }) {
  const auth = svc.verifyToken(token);
  if (!auth.ok) return auth;
  const ident = normalizeSpaceIdentity(sectionType, sectionId);
  if (!ident) return { ok: false, status: 400, code: "INVALID_SPACE", message: "شناسه مجموعه معتبر نیست." };
  const nowMs = svc.nowFn();
  const ctx = buildActorContext(svc, auth, ident, nowMs);
  if (!ctx.permissions.canManageAnnouncements) {
    return { ok: false, status: 403, code: "FORBIDDEN", message: "فقط مدیر اصلی یا مدیر مجموعه مجاز به ثبت اطلاعیه است." };
  }
  const cleanTitle = String(title || "").trim().slice(0, 200);
  const cleanBody = String(body || "").trim().slice(0, 4000);
  if (!cleanTitle || !cleanBody) {
    return { ok: false, status: 400, code: "INVALID_ANNOUNCEMENT", message: "عنوان و متن اطلاعیه الزامی است." };
  }
  if (attachmentUrl && !isSafeSocialSpaceMediaUrl(attachmentUrl)) {
    return { ok: false, status: 400, code: "INVALID_URL", message: "نشانی پیوست معتبر نیست." };
  }
  const rec = ensureSpaceRecord(svc, ident.spaceKey, { mutate: true });
  const nowIso = new Date(nowMs).toISOString();
  const info = svc._resolveSenderDisplayInfo(ctx.actorId);
  const item = {
    id: newSocialSpaceId("ann"),
    spaceKey: ident.spaceKey,
    title: cleanTitle,
    body: cleanBody,
    attachmentUrl: String(attachmentUrl || "").trim().slice(0, 1000),
    attachmentName: String(attachmentName || "").trim().slice(0, 180),
    attachmentMime: String(attachmentMime || "").trim().slice(0, 120),
    isPinned: Boolean(isPinned),
    authorId: ctx.actorId,
    authorName: info.fullName || actorLabel(auth),
    authorRole: ctx.role,
    authorRoleLabelFa: COMMUNITY_ROLE_LABELS_FA[ctx.role] || "",
    authorAvatarUrl: info.avatarUrl || "",
    createdAt: nowIso,
    updatedAt: nowIso,
    createdAtEpochMs: nowMs,
  };
  rec.announcements.unshift(item);
  rec.updatedAt = nowIso;
  svc._persist();

  if (alsoPostToChat && ctx.publicRoomId) {
    const chatRes = svc.postChatMessage({
      token,
      roomId: ctx.publicRoomId,
      messageType: "ANNOUNCEMENT",
      text: `${cleanTitle}\n${cleanBody}`,
      attachmentUrl: item.attachmentUrl,
      attachmentName: item.attachmentName,
      attachmentMime: item.attachmentMime,
    });
    const postedMsgId = chatRes?.data?.message?.id || chatRes?.data?.id || "";
    if (chatRes?.ok && postedMsgId) {
      item.linkedMessageId = postedMsgId;
      if (item.isPinned) {
        const nextPins = Array.from(
          new Set([postedMsgId, ...(rec.pinnedByRoom[ctx.publicRoomId] || [])])
        ).slice(0, 10);
        rec.pinnedByRoom[ctx.publicRoomId] = nextPins;
        if (!isManagerChatRoomId(ctx.publicRoomId)) {
          svc.state.portalConfig = svc.state.portalConfig || {};
          const mod = svc.state.portalConfig.mok_chat_moderation || { disabledRoomIds: [], bans: [], deletedMessageIds: [], messageReactions: {} };
          mod.pinnedByRoom = mod.pinnedByRoom && typeof mod.pinnedByRoom === "object" ? { ...mod.pinnedByRoom } : {};
          mod.pinnedByRoom[ctx.publicRoomId] = nextPins[0] || "";
          svc.state.portalConfig.mok_chat_moderation = mod;
        }
      }
      svc._persist();
    }
  }
  return { ok: true, status: 201, data: { announcement: item } };
}

export function updateSocialSpaceAnnouncement(svc, { token, sectionType, sectionId, announcementId, patch = {} }) {
  const auth = svc.verifyToken(token);
  if (!auth.ok) return auth;
  const ident = normalizeSpaceIdentity(sectionType, sectionId);
  if (!ident) return { ok: false, status: 400, code: "INVALID_SPACE", message: "شناسه مجموعه معتبر نیست." };
  const nowMs = svc.nowFn();
  const ctx = buildActorContext(svc, auth, ident, nowMs);
  if (!ctx.permissions.canManageAnnouncements) {
    return { ok: false, status: 403, code: "FORBIDDEN", message: "شما مجوز ویرایش اطلاعیه‌های این مجموعه را ندارید." };
  }
  const rec = ensureSpaceRecord(svc, ident.spaceKey, { mutate: true });
  const target = rec.announcements.find((a) => a.id === String(announcementId || "").trim());
  if (!target) return { ok: false, status: 404, code: "NOT_FOUND", message: "اطلاعیه یافت نشد." };
  if (patch.title !== undefined) target.title = String(patch.title || "").trim().slice(0, 200) || target.title;
  if (patch.body !== undefined) target.body = String(patch.body || "").trim().slice(0, 4000) || target.body;
  if (typeof patch.isPinned === "boolean") target.isPinned = patch.isPinned;
  target.updatedAt = new Date(nowMs).toISOString();
  rec.updatedAt = target.updatedAt;
  svc._persist();
  return { ok: true, status: 200, data: { announcement: target } };
}

export function deleteSocialSpaceAnnouncement(svc, { token, sectionType, sectionId, announcementId }) {
  const auth = svc.verifyToken(token);
  if (!auth.ok) return auth;
  const ident = normalizeSpaceIdentity(sectionType, sectionId);
  if (!ident) return { ok: false, status: 400, code: "INVALID_SPACE", message: "شناسه مجموعه معتبر نیست." };
  const nowMs = svc.nowFn();
  const ctx = buildActorContext(svc, auth, ident, nowMs);
  if (!ctx.permissions.canManageAnnouncements) {
    return { ok: false, status: 403, code: "FORBIDDEN", message: "شما مجوز حذف اطلاعیه‌های این مجموعه را ندارید." };
  }
  const rec = ensureSpaceRecord(svc, ident.spaceKey, { mutate: true });
  const cleanId = String(announcementId || "").trim();
  const before = rec.announcements.length;
  rec.announcements = rec.announcements.filter((a) => a.id !== cleanId);
  if (rec.announcements.length === before) {
    return { ok: false, status: 404, code: "NOT_FOUND", message: "اطلاعیه یافت نشد." };
  }
  rec.updatedAt = new Date(nowMs).toISOString();
  svc._persist();
  return { ok: true, status: 200, data: { deleted: true, announcementId: cleanId } };
}

export function togglePinChatMessage(svc, { token, messageId, roomId = "" }) {
  const auth = svc.verifyToken(token);
  if (!auth.ok) return auth;
  const cleanMsgId = String(messageId || "").trim().slice(0, 128);
  const targetMsg = (svc.state.chatMessages || []).find((m) => m && m.id === cleanMsgId);
  const deletedIds = svc.state.portalConfig?.mok_chat_moderation?.deletedMessageIds || [];
  if (!targetMsg || deletedIds.includes(cleanMsgId)) {
    return { ok: false, status: 404, code: "MESSAGE_NOT_FOUND", message: "پیام یافت نشد." };
  }
  const cleanRoomId = svc._canonicalRoomId(targetMsg.roomId);
  if (roomId && svc._canonicalRoomId(roomId) !== cleanRoomId) {
    return { ok: false, status: 400, code: "ROOM_MISMATCH", message: "پیام متعلق به اتاق انتخاب‌شده نیست." };
  }
  const spaceCtx = getSocialSpaceRoleForRoom(svc, auth, cleanRoomId);
  if (spaceCtx?.malformed) {
    return { ok: false, status: 403, code: "FORBIDDEN", message: "شناسه اتاق گفتگو معتبر نیست." };
  }
  let allowed = false;
  if (spaceCtx) {
    allowed = spaceCtx.isManagerRoom
      ? spaceCtx.permissions.canAccessManagerChat && spaceCtx.permissions.canPinMessages
      : spaceCtx.permissions.canPinMessages;
  } else {
    allowed = svc._hasChatModerationPermission(auth);
  }
  if (!allowed) {
    return { ok: false, status: 403, code: "FORBIDDEN", message: "شما مجوز سنجاق کردن پیام در این گفتگو را ندارید." };
  }
  let pinnedIds = [];
  let pinnedNow = false;
  if (spaceCtx && !spaceCtx.malformed) {
    const rec = ensureSpaceRecord(svc, spaceCtx.spaceKey, { mutate: true });
    const prev = Array.isArray(rec.pinnedByRoom[cleanRoomId]) ? rec.pinnedByRoom[cleanRoomId] : [];
    if (prev.includes(cleanMsgId)) {
      pinnedIds = prev.filter((id) => id !== cleanMsgId);
      pinnedNow = false;
    } else {
      pinnedIds = [cleanMsgId, ...prev].slice(0, 10);
      pinnedNow = true;
    }
    rec.pinnedByRoom[cleanRoomId] = pinnedIds;
    rec.updatedAt = new Date(svc.nowFn()).toISOString();
  }
  if (!isManagerChatRoomId(cleanRoomId)) {
    svc.state.portalConfig = svc.state.portalConfig || {};
    const mod = svc.state.portalConfig.mok_chat_moderation || { disabledRoomIds: [], bans: [], deletedMessageIds: [], messageReactions: {} };
    mod.pinnedByRoom = mod.pinnedByRoom && typeof mod.pinnedByRoom === "object" ? { ...mod.pinnedByRoom } : {};
    if (spaceCtx && !spaceCtx.malformed) {
      mod.pinnedByRoom[cleanRoomId] = pinnedIds[0] || "";
    } else {
      pinnedNow = mod.pinnedByRoom[cleanRoomId] !== cleanMsgId;
      mod.pinnedByRoom[cleanRoomId] = pinnedNow ? cleanMsgId : "";
      pinnedIds = pinnedNow ? [cleanMsgId] : [];
    }
    svc.state.portalConfig.mok_chat_moderation = mod;
  }
  svc._persist();
  svc._emitChatEvent({ type: "MESSAGE_PIN_UPDATED", roomId: cleanRoomId, messageId: cleanMsgId, pinned: pinnedNow, pinnedMessageIds: pinnedIds });
  return { ok: true, status: 200, data: { roomId: cleanRoomId, messageId: cleanMsgId, pinned: pinnedNow, pinnedMessageIds: pinnedIds } };
}

export function listSocialSpaceContent(svc, { token = "", sectionType, sectionId }) {
  const ident = normalizeSpaceIdentity(sectionType, sectionId);
  if (!ident) return { ok: false, status: 400, code: "INVALID_SPACE", message: "شناسه مجموعه معتبر نیست." };
  const auth = token ? svc.verifyToken(token) : { ok: false };
  const ctx = buildActorContext(svc, auth.ok ? auth : null, ident, svc.nowFn());
  const items = ctx.spaceRecord.exclusiveContent
    .filter((c) => !c.membersOnly || ctx.permissions.canViewExclusiveContent)
    .sort((a, b) => (b.createdAtEpochMs || 0) - (a.createdAtEpochMs || 0))
    .map((c) => ({
      ...c,
      authorId: ctx.permissions.canManageMembers || c.authorId === ctx.actorId ? c.authorId : "",
    }));
  return {
    ok: true,
    status: 200,
    data: {
      spaceKey: ident.spaceKey,
      items,
      lockedCount: ctx.permissions.canViewExclusiveContent
        ? 0
        : ctx.spaceRecord.exclusiveContent.filter((c) => c.membersOnly).length,
    },
  };
}

export function createSocialSpaceContent(svc, { token, sectionType, sectionId, title, body = "", contentType = "POST", mediaUrl = "", fileName = "", fileMime = "", membersOnly = true }) {
  const auth = svc.verifyToken(token);
  if (!auth.ok) return auth;
  const ident = normalizeSpaceIdentity(sectionType, sectionId);
  if (!ident) return { ok: false, status: 400, code: "INVALID_SPACE", message: "شناسه مجموعه معتبر نیست." };
  const nowMs = svc.nowFn();
  const ctx = buildActorContext(svc, auth, ident, nowMs);
  if (!ctx.permissions.canManageContent) {
    return { ok: false, status: 403, code: "FORBIDDEN", message: "فقط مدیر اصلی یا مدیر مجموعه مجاز به افزودن محتوای اختصاصی است." };
  }
  const cleanTitle = String(title || "").trim().slice(0, 200);
  if (!cleanTitle) return { ok: false, status: 400, code: "TITLE_REQUIRED", message: "عنوان محتوا الزامی است." };
  if (mediaUrl && !isSafeSocialSpaceMediaUrl(mediaUrl)) {
    return { ok: false, status: 400, code: "INVALID_URL", message: "نشانی رسانه یا فایل معتبر نیست." };
  }
  const allowedTypes = new Set(["POST", "ARTICLE", "IMAGE", "VIDEO", "AUDIO", "DOCUMENT"]);
  const cleanType = String(contentType || "POST").trim().toUpperCase();
  const rec = ensureSpaceRecord(svc, ident.spaceKey, { mutate: true });
  const nowIso = new Date(nowMs).toISOString();
  const info = svc._resolveSenderDisplayInfo(ctx.actorId);
  const item = {
    id: newSocialSpaceId("exc"),
    spaceKey: ident.spaceKey,
    title: cleanTitle,
    body: String(body || "").trim().slice(0, 4000),
    contentType: allowedTypes.has(cleanType) ? cleanType : "POST",
    mediaUrl: String(mediaUrl || "").trim().slice(0, 1000),
    fileName: String(fileName || "").trim().slice(0, 180),
    fileMime: String(fileMime || "").trim().slice(0, 120),
    membersOnly: Boolean(membersOnly),
    authorId: ctx.actorId,
    authorName: info.fullName || actorLabel(auth),
    createdAt: nowIso,
    updatedAt: nowIso,
    createdAtEpochMs: nowMs,
  };
  rec.exclusiveContent.unshift(item);
  rec.updatedAt = nowIso;
  svc._persist();
  return { ok: true, status: 201, data: { item } };
}

export function deleteSocialSpaceContent(svc, { token, sectionType, sectionId, contentId }) {
  const auth = svc.verifyToken(token);
  if (!auth.ok) return auth;
  const ident = normalizeSpaceIdentity(sectionType, sectionId);
  if (!ident) return { ok: false, status: 400, code: "INVALID_SPACE", message: "شناسه مجموعه معتبر نیست." };
  const ctx = buildActorContext(svc, auth, ident, svc.nowFn());
  if (!ctx.permissions.canManageContent) {
    return { ok: false, status: 403, code: "FORBIDDEN", message: "شما مجوز حذف محتوای اختصاصی را ندارید." };
  }
  const rec = ensureSpaceRecord(svc, ident.spaceKey, { mutate: true });
  const cleanId = String(contentId || "").trim();
  const before = rec.exclusiveContent.length;
  rec.exclusiveContent = rec.exclusiveContent.filter((c) => c.id !== cleanId);
  if (rec.exclusiveContent.length === before) {
    return { ok: false, status: 404, code: "NOT_FOUND", message: "محتوای موردنظر یافت نشد." };
  }
  rec.updatedAt = new Date(svc.nowFn()).toISOString();
  svc._persist();
  return { ok: true, status: 200, data: { deleted: true, contentId: cleanId } };
}

export function listSocialSpaceMediaAndFiles(svc, { token = "", sectionType, sectionId, kind = "ALL" }) {
  const ident = normalizeSpaceIdentity(sectionType, sectionId);
  if (!ident) return { ok: false, status: 400, code: "INVALID_SPACE", message: "شناسه مجموعه معتبر نیست." };
  const auth = token ? svc.verifyToken(token) : { ok: false };
  const ctx = buildActorContext(svc, auth.ok ? auth : null, ident, svc.nowFn());
  const deletedSet = new Set(svc.state.portalConfig?.mok_chat_moderation?.deletedMessageIds || []);
  const { media, files } = collectSpaceMediaAndFiles({
    state: svc.state,
    ident,
    spaceRecord: ctx.spaceRecord,
    publicRoomId: ctx.permissions.canReadPublicChat ? ctx.publicRoomId : "",
    deletedMessageIds: deletedSet,
    canViewExclusive: ctx.permissions.canViewExclusiveContent,
  });
  const k = String(kind || "ALL").trim().toUpperCase();
  return {
    ok: true,
    status: 200,
    data: {
      spaceKey: ident.spaceKey,
      media: k === "FILES" ? [] : media,
      files: k === "MEDIA" ? [] : files,
    },
  };
}

export function listSocialSpaceEvents(svc, { token = null, sectionType, sectionId }) {
  const ident = normalizeSpaceIdentity(sectionType, sectionId);
  if (!ident) return { ok: false, status: 400, code: "INVALID_SPACE", message: "شناسه مجموعه معتبر نیست." };
  const nowMs = svc.nowFn();
  const base = resolveBaseMetadata(svc, ident, nowMs);
  const aliasSet = new Set(ident.aliases.map((a) => String(a).trim().toLowerCase()));
  const nameLower = String(base.name || "").trim().toLowerCase();
  const cms = svc.state.cmsItems || {};
  const auth = token ? svc.verifyToken(token) : { ok: false };
  const actorId = auth?.ok ? resolveActorIdFromAuth(auth) : "";
  const timers = Array.isArray(cms.event_countdown_timers) ? cms.event_countdown_timers : [];
  const regsStore = svc.state.socialEventRegistrations || {};
  const events = (cms.events || [])
    .filter((ev) => {
      if (!ev || ev.active === false) return false;
      if (ev.spaceKey && String(ev.spaceKey) === ident.spaceKey) return true;
      const ownerId = String(ev.sectionId || ev.organizationId || ev.venueId || ev.clubId || ev.houseId || "").trim().toLowerCase();
      const loc = String(ev.location || "").toLowerCase();
      return (ownerId && aliasSet.has(ownerId)) || (nameLower.length >= 3 && loc.includes(nameLower));
    })
    .map((ev) => {
      const linked = timers.find((t) => t && String(t.eventId || "") === String(ev.id || "")) || null;
      const myRec = actorId && regsStore[ev.id] && Object.prototype.hasOwnProperty.call(regsStore[ev.id], actorId)
        ? regsStore[ev.id][actorId]
        : null;
      return {
        ...ev,
        effectiveStatus: effectiveEventStatus(ev, nowMs),
        rsvpSummary: computeRsvpSummary(svc, ev),
        linkedTimerId: linked?.id || "",
        countdownTargetEpochMs: Number(ev.startEpochMs || linked?.targetEpochMs || 0),
        myRsvpStatus: myRec && myRec.registrationState !== "REMOVED" ? String(myRec.rsvpStatus || "") : "",
      };
    });
  const workshops = (cms.workshops || []).filter((w) => {
    if (!w || w.active === false) return false;
    const ownerId = String(w.organizationId || w.houseId || w.clubId || "").trim().toLowerCase();
    return Boolean(ownerId && aliasSet.has(ownerId));
  });
  const programs = (svc.state.portalConfig?.mok_club_public_programs?.items || []).filter((p) => {
    if (!p) return false;
    const cid = String(p.clubId || p.sectionId || "").trim().toLowerCase();
    return cid ? aliasSet.has(cid) : ident.sectionType === "CLUB";
  });
  return { ok: true, status: 200, data: { spaceKey: ident.spaceKey, events, workshops, programs } };
}
