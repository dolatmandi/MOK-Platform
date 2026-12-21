import crypto from "node:crypto";

export const BTMO_GATE_STATUSES = Object.freeze([
  "NOT_REGISTERED",
  "PENDING",
  "APPROVED",
  "REJECTED",
  "SUSPENDED",
]);

export const PERFORMER_GATED_EVENTS = Object.freeze([
  "NO_WINNER_CONTEST",
  "PANJEREH",
]);

export const PERFORMER_APP_STATUSES = Object.freeze([
  "DRAFT",
  "SUBMITTED",
  "UNDER_REVIEW",
  "APPROVED",
  "REJECTED",
  "NEEDS_CORRECTION",
  "CANCELLED",
]);

export const ACTIVE_PERFORMER_APP_STATUSES = Object.freeze([
  "DRAFT",
  "SUBMITTED",
  "UNDER_REVIEW",
  "NEEDS_CORRECTION",
  "APPROVED",
]);

export const EVENT_META = Object.freeze({
  NO_WINNER_CONTEST: Object.freeze({
    titleFa: "مسابقه بی‌برنده",
    routeKey: "no_winner_contest",
    lockedMessageFa: "برای ارسال درخواست اجراکنندگی مسابقه بی‌برنده، باید در BTMO عضو شوید.",
    lockedButtonFa: "ورود به BTMO",
  }),
  PANJEREH: Object.freeze({
    titleFa: "رویداد پنجره",
    routeKey: "panjereh_event",
    lockedMessageFa: "برای ثبت درخواست اجراکنندگی رویداد پنجره باید در BTMO عضو شوید.",
    lockedButtonFa: "عضویت در BTMO",
  }),
});

export const BTMO_STATUS_MESSAGES_FA = Object.freeze({
  PENDING: "درخواست عضویت شما در BTMO ثبت شده و در انتظار بررسی کارشناس است.",
  REJECTED: "درخواست عضویت شما در BTMO تأیید نشده است.",
  SUSPENDED: "عضویت BTMO شما در حال حاضر غیرفعال یا منقضی شده است. برای فعال‌سازی مجدد یا تمدید به بخش BTMO مراجعه کنید.",
});

const SENSITIVE_SYNC_KEYS = new Set([
  "nationalid",
  "national_id",
  "nationalcode",
  "national_code",
  "nationaliddigest",
  "iranian_national_id",
  "iraniannationalid",
  "mellicode",
  "codemelli",
  "code_melli",
  "kodmelli",
  "kod_melli",
  "shenasemelli",
  "shenase_melli",
  "maskednationalid",
  "restrictednationalid",
  "atlasrestrictedref",
  "password",
  "passwordhash",
  "token",
  "accesstoken",
  "refreshtoken",
  "documents",
  "attachments",
  "idcardurl",
]);

const PERFORMER_STATUS_LABELS_FA = Object.freeze({
  DRAFT: "پیش‌نویس",
  SUBMITTED: "ثبت‌شده",
  UNDER_REVIEW: "در حال بررسی",
  APPROVED: "تأییدشده",
  REJECTED: "ردشده",
  NEEDS_CORRECTION: "نیازمند اصلاح",
  CANCELLED: "لغوشده",
});

function cleanStr(value, maxLen = 200) {
  return String(value ?? "").trim().slice(0, maxLen);
}

function safePortfolioUrl(raw) {
  const s = cleanStr(raw, 500);
  if (!s) return "";
  if (/^https?:\/\/\S+$/i.test(s)) return s;
  return "";
}

export function normalizeGatedEventKey(raw) {
  const upper = cleanStr(raw, 80).toUpperCase();
  if (!upper) return "";
  if (
    upper === "NO_WINNER_CONTEST" ||
    upper === "BIBARANDEH" ||
    upper === "BIBARANDEH_PERFORMER" ||
    upper === "NO_WINNER" ||
    upper === "NO_WINNER_PERFORMER"
  ) {
    return "NO_WINNER_CONTEST";
  }
  if (
    upper === "PANJEREH" ||
    upper === "PANJEREH_PERFORMER" ||
    upper === "PANJEREH_EVENT"
  ) {
    return "PANJEREH";
  }
  return "";
}

export function ensureBtmoSyncAndPerformerState(state) {
  if (!state || typeof state !== "object") return state;
  if (!state.btmoNetwork || typeof state.btmoNetwork !== "object") {
    state.btmoNetwork = {
      centers: [],
      individuals: [],
      requests: [],
      subscriptions: [],
      displayConfig: [],
      auditLogs: [],
    };
  }
  if (!Array.isArray(state.btmoNetwork.requests)) state.btmoNetwork.requests = [];
  if (!Array.isArray(state.btmoNetwork.subscriptions)) state.btmoNetwork.subscriptions = [];
  if (!Array.isArray(state.btmoNetwork.individuals)) state.btmoNetwork.individuals = [];
  if (!Array.isArray(state.btmoNetwork.centers)) state.btmoNetwork.centers = [];
  if (!Array.isArray(state.btmoNetwork.auditLogs)) state.btmoNetwork.auditLogs = [];
  if (!Array.isArray(state.btmoNetwork.syncLogs)) state.btmoNetwork.syncLogs = [];
  if (!Array.isArray(state.eventPerformerApplications)) state.eventPerformerApplications = [];
  if (!Array.isArray(state.notifications)) state.notifications = [];
  return state;
}

export function findMokUserEntry(state, userId) {
  const cleanId = cleanStr(userId, 120);
  if (!cleanId || !state?.users) return null;
  if (Array.isArray(state.users)) {
    const idx = state.users.findIndex((u) => u && String(u.userId || u.id || "") === cleanId);
    return idx >= 0 ? { key: idx, user: state.users[idx], container: state.users } : null;
  }
  if (typeof state.users === "object") {
    if (state.users[cleanId]) {
      return { key: cleanId, user: state.users[cleanId], container: state.users };
    }
    for (const [k, u] of Object.entries(state.users)) {
      if (u && String(u.userId || u.id || "") === cleanId) {
        return { key: k, user: u, container: state.users };
      }
    }
  }
  return null;
}

export function hasPerformerAdminPermission(admin) {
  if (!admin || typeof admin !== "object") return false;
  const role = cleanStr(admin.role, 60);
  if (role === "Owner" || role === "Admin") return true;
  const perms = Array.isArray(admin.permissions)
    ? admin.permissions.map((p) => String(p || "").trim().toUpperCase())
    : [];
  return perms.includes("ALL") ||
    perms.includes("REQUESTS") ||
    perms.includes("EVENTS") ||
    perms.includes("EVENTS_EDIT") ||
    perms.includes("BTMO_EXPERT") ||
    perms.includes("BTMO_REVIEW");
}

function hasSyncAdminPermission(admin) {
  if (!admin || typeof admin !== "object") return false;
  const role = cleanStr(admin.role, 60);
  if (role === "Owner" || role === "Admin") return true;
  const perms = Array.isArray(admin.permissions)
    ? admin.permissions.map((p) => String(p || "").trim().toUpperCase())
    : [];
  return perms.includes("ALL") ||
    perms.includes("REQUESTS") ||
    perms.includes("BTMO_EXPERT") ||
    perms.includes("BTMO_REVIEW") ||
    perms.includes("BTMO_SUBSCRIPTION_ADMIN");
}

function effectiveSubStatus(sub, nowMs) {
  if (!sub) return "NONE";
  const raw = cleanStr(sub.status, 40).toUpperCase();
  if (raw === "ACTIVE") {
    const endAtMs = Number(sub.endAtMs || 0);
    if (endAtMs > 0 && nowMs >= endAtMs) return "EXPIRED";
    return "ACTIVE";
  }
  return raw || "NONE";
}

function emitEventGateNotification(state, {
  userId = "",
  title = "",
  body = "",
  dedupKey = "",
  routeKey = "",
  category = "BTMO_EVENT_GATE",
  nowMs = Date.now(),
  pushNotification = null,
}) {
  if (!userId) return null;
  ensureBtmoSyncAndPerformerState(state);
  if (dedupKey && state.notifications.some((n) => n && n.dedupKey === dedupKey)) {
    return null;
  }
  const notif = {
    id: `notif_${crypto.randomBytes(6).toString("hex")}`,
    userId,
    title: cleanStr(title, 160),
    body: cleanStr(body, 600),
    category,
    routeKey: cleanStr(routeKey, 80),
    dedupKey: cleanStr(dedupKey, 160),
    read: false,
    createdAtMs: nowMs,
    createdAt: new Date(nowMs).toISOString(),
  };
  state.notifications.unshift(notif);
  if (state.notifications.length > 1000) state.notifications.length = 1000;
  if (typeof pushNotification === "function") {
    try { pushNotification(notif); } catch { /* ignore push delivery failure */ }
  }
  return notif;
}

function appendGateAudit(state, entry) {
  ensureBtmoSyncAndPerformerState(state);
  state.btmoNetwork.auditLogs.unshift({
    id: `btmo_aud_${crypto.randomBytes(5).toString("hex")}`,
    ...entry,
    timestampMs: Number(entry.timestampMs || Date.now()),
  });
  if (state.btmoNetwork.auditLogs.length > 1000) state.btmoNetwork.auditLogs.length = 1000;
}

export function resolveUserBtmoMembershipGate(state, userId, nowMs = Date.now()) {
  ensureBtmoSyncAndPerformerState(state);
  const cleanUserId = cleanStr(userId, 120);
  const baseEmpty = {
    status: "NOT_REGISTERED",
    isApproved: false,
    membershipId: "",
    applicationId: "",
    trackType: "",
    membershipRole: "",
    approvedAtMs: 0,
    expiresAtMs: 0,
    rejectionReason: "",
    deactivationReason: "",
    syncStatus: "NONE",
    lastSyncedAtMs: 0,
    verifiedProfile: {
      userId: cleanUserId,
      firstName: "",
      lastName: "",
      fullName: "",
      phone: "",
      city: "",
      instrumentOrField: "",
      roleTitle: "",
      organizationName: "",
    },
    serverNowMs: nowMs,
  };
  if (!cleanUserId) return baseEmpty;

  const userEntry = findMokUserEntry(state, cleanUserId);
  const user = userEntry?.user || null;
  const cached = user?.btmoMembership && typeof user.btmoMembership === "object"
    ? user.btmoMembership
    : null;

  const net = state.btmoNetwork;
  const userRequests = net.requests
    .filter((r) => r && r.userId === cleanUserId)
    .sort((a, b) => Number(b.updatedAtMs || b.createdAtMs || 0) - Number(a.updatedAtMs || a.createdAtMs || 0));
  const joinRequests = userRequests.filter((r) => cleanStr(r.serviceType, 30).toUpperCase() === "JOIN");

  const userSubs = net.subscriptions
    .filter((s) => s && s.userId === cleanUserId)
    .sort((a, b) => {
      // Prefer INDIVIDUAL track when both exist, then newest update
      const aScore = a.trackType === "INDIVIDUAL" ? 1 : 0;
      const bScore = b.trackType === "INDIVIDUAL" ? 1 : 0;
      if (aScore !== bScore) return bScore - aScore;
      return Number(b.updatedAtMs || b.createdAtMs || 0) - Number(a.updatedAtMs || a.createdAtMs || 0);
    });

  const indProfile = net.individuals.find((m) => m && !m.deleted && m.userId === cleanUserId) || null;
  const activeSub = userSubs.find((s) => effectiveSubStatus(s, nowMs) === "ACTIVE") || null;
  const latestSub = userSubs[0] || null;
  const latestSubEff = latestSub ? effectiveSubStatus(latestSub, nowMs) : "NONE";
  const latestJoinReq = joinRequests[0] || null;
  const latestPendingJoin = joinRequests.find((r) => ["NEW", "IN_REVIEW"].includes(cleanStr(r.status, 30).toUpperCase())) || null;
  const latestRejectedJoin = joinRequests.find((r) => cleanStr(r.status, 30).toUpperCase() === "REJECTED") || null;
  const latestApprovedJoin = joinRequests.find((r) => cleanStr(r.status, 30).toUpperCase() === "APPROVED") || null;

  const buildVerifiedProfile = (trackType, sourceSub, sourceReq) => {
    const isInd = trackType === "INDIVIDUAL" || (!trackType && Boolean(indProfile));
    const center = sourceSub?.entityId && trackType === "ACADEMY"
      ? net.centers.find((c) => c && c.id === sourceSub.entityId && !c.deleted) || null
      : null;
    const firstName = cleanStr(
      (isInd && indProfile?.firstName) ||
        sourceReq?.firstName ||
        cached?.firstName ||
        user?.firstName ||
        "",
      80
    );
    const lastName = cleanStr(
      (isInd && indProfile?.lastName) ||
        sourceReq?.lastName ||
        cached?.lastName ||
        user?.lastName ||
        "",
      80
    );
    const fullName = cleanStr(
      (isInd && indProfile?.fullName) ||
        `${firstName} ${lastName}`.trim() ||
        sourceReq?.applicantName ||
        cached?.fullName ||
        user?.fullName ||
        "",
      140
    );
    const phone = cleanStr(
      (isInd && indProfile?.phone) ||
        center?.phone ||
        sourceReq?.phone ||
        cached?.phone ||
        user?.phone ||
        "",
      30
    );
    const city = cleanStr(
      (isInd && indProfile?.city) ||
        center?.city ||
        sourceReq?.city ||
        cached?.city ||
        user?.city ||
        "",
      80
    );
    const instrumentOrField = cleanStr(
      (isInd && indProfile?.instrumentOrField) ||
        sourceReq?.instrumentOrField ||
        cached?.instrumentOrField ||
        user?.primaryInstrument ||
        "",
      120
    );
    const roleTitle = cleanStr(
      (isInd && indProfile?.roleTitle) ||
        sourceReq?.roleTitle ||
        cached?.membershipRole ||
        (trackType === "ACADEMY" ? "نماینده آموزشگاه" : "متقاضی"),
      80
    );
    const organizationName = cleanStr(
      center?.name || (trackType === "ACADEMY" ? sourceSub?.entityTitle : "") || "",
      140
    );
    return {
      userId: cleanUserId,
      firstName,
      lastName,
      fullName,
      phone,
      city,
      instrumentOrField,
      roleTitle,
      organizationName,
    };
  };

  const userSyncLogs = net.syncLogs.filter((l) => l && l.userId === cleanUserId);
  const latestSyncLog = userSyncLogs[0] || null;
  const syncStatus = latestSyncLog ? cleanStr(latestSyncLog.status, 20).toUpperCase() : (cached ? "SUCCESS" : "NONE");
  const lastSyncedAtMs = Number(latestSyncLog?.createdAtMs || cached?.syncedAtMs || 0);

  // 1. Active approved membership (authoritative server subscription)
  if (activeSub) {
    const linkedCenter = activeSub.trackType === "ACADEMY"
      ? net.centers.find((c) => c && c.id === activeSub.entityId)
      : null;
    const entitySuspended = (activeSub.trackType === "INDIVIDUAL" && indProfile && indProfile.active === false) ||
      (activeSub.trackType === "ACADEMY" && linkedCenter && linkedCenter.membershipStatus === "DEACTIVATED");
    if (!entitySuspended) {
      const reqRef = joinRequests.find((r) => r.id === activeSub.lastRequestId) || latestApprovedJoin || latestJoinReq;
      const profile = buildVerifiedProfile(activeSub.trackType, activeSub, reqRef);
      return {
        status: "APPROVED",
        isApproved: true,
        membershipId: cleanStr(activeSub.entityId || activeSub.id, 120),
        applicationId: cleanStr(activeSub.lastRequestId || reqRef?.id || cached?.applicationId || "", 120),
        trackType: cleanStr(activeSub.trackType, 30),
        membershipRole: profile.roleTitle,
        approvedAtMs: Number(reqRef?.reviewedAtMs || activeSub.startAtMs || cached?.approvedAtMs || 0),
        expiresAtMs: Number(activeSub.endAtMs || 0),
        rejectionReason: "",
        deactivationReason: "",
        syncStatus,
        lastSyncedAtMs,
        verifiedProfile: profile,
        serverNowMs: nowMs,
      };
    }
  }

  // 2. Deactivated or expired subscription -> SUSPENDED (revokes access immediately!)
  const suspendedSub = userSubs.find((s) => {
    const eff = effectiveSubStatus(s, nowMs);
    return eff === "DEACTIVATED" || eff === "EXPIRED";
  }) || null;
  if (suspendedSub) {
    const eff = effectiveSubStatus(suspendedSub, nowMs);
    const reason = cleanStr(
      suspendedSub.deactivationReason ||
        (eff === "EXPIRED" ? "اعتبار عضویت ۳۰ روزه BTMO شما به پایان رسیده است." : "عضویت BTMO شما توسط مدیریت تعلیق یا غیرفعال شده است."),
      400
    );
    const reqRef = joinRequests.find((r) => r.id === suspendedSub.lastRequestId) || latestApprovedJoin || latestJoinReq;
    const profile = buildVerifiedProfile(suspendedSub.trackType, suspendedSub, reqRef);
    return {
      status: "SUSPENDED",
      isApproved: false,
      membershipId: cleanStr(suspendedSub.entityId || suspendedSub.id, 120),
      applicationId: cleanStr(suspendedSub.lastRequestId || reqRef?.id || "", 120),
      trackType: cleanStr(suspendedSub.trackType, 30),
      membershipRole: profile.roleTitle,
      approvedAtMs: Number(reqRef?.reviewedAtMs || suspendedSub.startAtMs || 0),
      expiresAtMs: Number(suspendedSub.endAtMs || 0),
      rejectionReason: "",
      deactivationReason: reason,
      syncStatus,
      lastSyncedAtMs,
      verifiedProfile: profile,
      serverNowMs: nowMs,
    };
  }

  // 3. Explicit pending JOIN request or pending approval subscription NOT tied to a rejected JOIN request
  const pendingSubNotRejected = latestSubEff === "PENDING_APPROVAL" &&
    !(latestRejectedJoin && (!latestSub?.lastRequestId || latestSub.lastRequestId === latestRejectedJoin.id) &&
      Number(latestRejectedJoin.updatedAtMs || latestRejectedJoin.reviewedAtMs || 0) >= Number(latestSub?.createdAtMs || 0));
  if (latestPendingJoin || pendingSubNotRejected) {
    const pendingRef = latestPendingJoin || latestJoinReq;
    const track = cleanStr(pendingRef?.trackType || latestSub?.trackType || "INDIVIDUAL", 30);
    return {
      status: "PENDING",
      isApproved: false,
      membershipId: "",
      applicationId: cleanStr(pendingRef?.id || latestSub?.lastRequestId || "", 120),
      trackType: track,
      membershipRole: cleanStr(pendingRef?.roleTitle || (track === "ACADEMY" ? "نماینده آموزشگاه" : "متقاضی"), 80),
      approvedAtMs: 0,
      expiresAtMs: 0,
      rejectionReason: "",
      deactivationReason: "",
      syncStatus,
      lastSyncedAtMs,
      verifiedProfile: buildVerifiedProfile(track, latestSub, pendingRef),
      serverNowMs: nowMs,
    };
  }

  // 4. Individual record explicitly deactivated with no active sub
  if (indProfile && indProfile.active === false) {
    return {
      status: "SUSPENDED",
      isApproved: false,
      membershipId: cleanStr(indProfile.id, 120),
      applicationId: cleanStr(latestApprovedJoin?.id || "", 120),
      trackType: "INDIVIDUAL",
      membershipRole: cleanStr(indProfile.roleTitle || "متقاضی", 80),
      approvedAtMs: Number(latestApprovedJoin?.reviewedAtMs || indProfile.createdAtMs || 0),
      expiresAtMs: 0,
      rejectionReason: "",
      deactivationReason: cleanStr(cached?.deactivationReason || "عضویت فردی BTMO شما غیرفعال شده است.", 400),
      syncStatus,
      lastSyncedAtMs,
      verifiedProfile: buildVerifiedProfile("INDIVIDUAL", latestSub, latestApprovedJoin),
      serverNowMs: nowMs,
    };
  }

  // 5. Latest JOIN request rejected
  if (latestRejectedJoin) {
    return {
      status: "REJECTED",
      isApproved: false,
      membershipId: "",
      applicationId: cleanStr(latestRejectedJoin.id, 120),
      trackType: cleanStr(latestRejectedJoin.trackType || "INDIVIDUAL", 30),
      membershipRole: cleanStr(latestRejectedJoin.roleTitle || "متقاضی", 80),
      approvedAtMs: 0,
      expiresAtMs: 0,
      rejectionReason: cleanStr(latestRejectedJoin.adminNote || "مدارک یا اطلاعات عضویت تأیید نشد.", 600),
      deactivationReason: "",
      syncStatus,
      lastSyncedAtMs,
      verifiedProfile: buildVerifiedProfile(latestRejectedJoin.trackType, latestSub, latestRejectedJoin),
      serverNowMs: nowMs,
    };
  }

  // 6. Fallback strictly to synced user flag only if SUSPENDED (never grant APPROVED without live active record)
  if (cached && cleanStr(cached.membershipStatus, 30).toUpperCase() === "SUSPENDED") {
    return {
      ...baseEmpty,
      status: "SUSPENDED",
      membershipId: cleanStr(cached.membershipId, 120),
      applicationId: cleanStr(cached.applicationId, 120),
      deactivationReason: cleanStr(cached.deactivationReason || "عضویت BTMO شما تعلیق شده است.", 400),
      syncStatus,
      lastSyncedAtMs,
    };
  }

  return baseEmpty;
}

export function sanitizeVerifiedProfileForSync(rawProfile = {}) {
  const safe = {};
  for (const [k, v] of Object.entries(rawProfile || {})) {
    if (SENSITIVE_SYNC_KEYS.has(String(k).toLowerCase())) continue;
    if (typeof v === "string") {
      safe[k] = cleanStr(v, 200);
    } else if (typeof v === "number" && Number.isFinite(v)) {
      safe[k] = v;
    }
  }
  return safe;
}

export function syncBtmoMembershipToMokUser(state, {
  userId,
  applicationId = "",
  membershipId = "",
  trackType = "",
  membershipStatus = "",
  membershipRole = "",
  approvedAtMs = 0,
  expiresAtMs = 0,
  rejectionReason = "",
  deactivationReason = "",
  verifiedProfile = {},
  operation = "MEMBERSHIP_SYNC",
  idempotencyKey = "",
  nowMs = Date.now(),
  simulateFailure = false,
  failureReason = "",
} = {}) {
  ensureBtmoSyncAndPerformerState(state);
  const cleanUserId = cleanStr(userId, 120);
  if (!cleanUserId) {
    return { ok: false, status: 400, code: "USER_ID_REQUIRED", message: "شناسه کاربر برای همگام‌سازی BTMO مشخص نیست." };
  }

  const idemKey = cleanStr(
    idempotencyKey || `${operation}:${cleanUserId}:${applicationId || membershipId}:${membershipStatus}:${approvedAtMs}`,
    200
  );

  // Idempotency guard: if already succeeded with same key, skip duplicate write & log
  const existingSuccess = state.btmoNetwork.syncLogs.find(
    (l) => l && l.idempotencyKey === idemKey && l.status === "SUCCESS"
  );
  if (existingSuccess && !simulateFailure) {
    return { ok: true, idempotent: true, skipped: true, syncLog: existingSuccess };
  }

  const safeProfile = sanitizeVerifiedProfileForSync(verifiedProfile);
  const normalizedStatus = BTMO_GATE_STATUSES.includes(cleanStr(membershipStatus, 30).toUpperCase())
    ? cleanStr(membershipStatus, 30).toUpperCase()
    : resolveUserBtmoMembershipGate(state, cleanUserId, nowMs).status;

  const logEntry = {
    id: `btmo_sync_${crypto.randomBytes(6).toString("hex")}`,
    userId: cleanUserId,
    sourceSystem: "BTMO",
    targetSystem: "MOK",
    operation: cleanStr(operation, 60),
    idempotencyKey: idemKey,
    referenceId: cleanStr(applicationId || membershipId, 120),
    membershipId: cleanStr(membershipId, 120),
    membershipStatus: normalizedStatus,
    status: "FAILED",
    errorMessage: "",
    retryCount: 0,
    retriedAtMs: 0,
    retriedBy: "",
    payloadSnapshot: {
      trackType: cleanStr(trackType, 30),
      membershipRole: cleanStr(membershipRole || safeProfile.roleTitle, 80),
      fullName: cleanStr(safeProfile.fullName, 140),
      firstName: cleanStr(safeProfile.firstName, 80),
      lastName: cleanStr(safeProfile.lastName, 80),
      phone: cleanStr(safeProfile.phone, 30),
      city: cleanStr(safeProfile.city, 80),
      instrumentOrField: cleanStr(safeProfile.instrumentOrField, 120),
      approvedAtMs: Number(approvedAtMs || 0),
      expiresAtMs: Number(expiresAtMs || 0),
      rejectionReason: cleanStr(rejectionReason, 600),
      deactivationReason: cleanStr(deactivationReason, 400),
    },
    createdAtMs: nowMs,
    createdAt: new Date(nowMs).toISOString(),
  };

  if (simulateFailure) {
    logEntry.status = "FAILED";
    logEntry.errorMessage = cleanStr(failureReason || "خطای موقت در همگام‌سازی پروفایل BTMO با MOK.", 400);
    state.btmoNetwork.syncLogs.unshift(logEntry);
    if (state.btmoNetwork.syncLogs.length > 500) state.btmoNetwork.syncLogs.length = 500;
    return { ok: false, status: 500, code: "SYNC_FAILED", message: logEntry.errorMessage, syncLog: logEntry };
  }

  const userEntry = findMokUserEntry(state, cleanUserId);
  if (!userEntry) {
    logEntry.status = "FAILED";
    logEntry.errorMessage = "حساب کاربری متناظر در MOK یافت نشد.";
    state.btmoNetwork.syncLogs.unshift(logEntry);
    if (state.btmoNetwork.syncLogs.length > 500) state.btmoNetwork.syncLogs.length = 500;
    return { ok: false, status: 404, code: "USER_NOT_FOUND", message: logEntry.errorMessage, syncLog: logEntry };
  }

  const user = userEntry.user;
  const prevSyncVersion = Number(user.btmoMembership?.syncVersion || 0);
  const p = logEntry.payloadSnapshot;
  user.btmoMembership = {
    userId: cleanUserId,
    membershipId: logEntry.membershipId,
    applicationId: cleanStr(applicationId, 120),
    trackType: p.trackType,
    membershipStatus: normalizedStatus,
    membershipRole: p.membershipRole,
    fullName: p.fullName,
    firstName: p.firstName,
    lastName: p.lastName,
    phone: p.phone,
    city: p.city,
    instrumentOrField: p.instrumentOrField,
    approvedAtMs: p.approvedAtMs,
    expiresAtMs: p.expiresAtMs,
    rejectionReason: p.rejectionReason,
    deactivationReason: p.deactivationReason,
    sourceSystem: "BTMO",
    syncedAtMs: nowMs,
    syncVersion: prevSyncVersion + 1,
  };

  // Fill blank non-sensitive MOK profile fields without overwriting existing user data
  if (normalizedStatus === "APPROVED") {
    if (!cleanStr(user.firstName, 80) && p.firstName) user.firstName = p.firstName;
    if (!cleanStr(user.lastName, 80) && p.lastName) user.lastName = p.lastName;
    if (!cleanStr(user.fullName, 140) && p.fullName) user.fullName = p.fullName;
    if (!cleanStr(user.city, 80) && p.city) user.city = p.city;
    if (!cleanStr(user.primaryInstrument, 120) && p.instrumentOrField) {
      user.primaryInstrument = p.instrumentOrField;
    }
  }

  logEntry.status = "SUCCESS";
  state.btmoNetwork.syncLogs.unshift(logEntry);
  if (state.btmoNetwork.syncLogs.length > 500) state.btmoNetwork.syncLogs.length = 500;
  return { ok: true, idempotent: false, skipped: false, syncLog: logEntry, btmoMembership: user.btmoMembership };
}

export function listBtmoSyncLogs(state, { admin, userId = "", status = "", limit = 100 } = {}) {
  if (!hasSyncAdminPermission(admin)) {
    return { ok: false, status: 403, code: "INSUFFICIENT_PERMISSION", message: "مجوز مشاهده لاگ‌های همگام‌سازی BTMO را ندارید." };
  }
  ensureBtmoSyncAndPerformerState(state);
  const filterUserId = cleanStr(userId, 120);
  const filterStatus = cleanStr(status, 20).toUpperCase();
  const maxItems = Math.max(1, Math.min(200, Number(limit) || 100));
  const logs = state.btmoNetwork.syncLogs.filter((l) => {
    if (!l) return false;
    if (filterUserId && l.userId !== filterUserId) return false;
    if (filterStatus && filterStatus !== "ALL" && String(l.status || "").toUpperCase() !== filterStatus) return false;
    return true;
  }).slice(0, maxItems);
  return { ok: true, status: 200, data: { logs, totalCount: logs.length } };
}

export function retryBtmoMembershipSyncLog(state, { admin, syncLogId, nowMs = Date.now() } = {}) {
  if (!hasSyncAdminPermission(admin)) {
    return { ok: false, status: 403, code: "INSUFFICIENT_PERMISSION", message: "مجوز تلاش مجدد برای همگام‌سازی BTMO را ندارید." };
  }
  ensureBtmoSyncAndPerformerState(state);
  const orig = state.btmoNetwork.syncLogs.find((l) => l && l.id === syncLogId);
  if (!orig) {
    return { ok: false, status: 404, code: "NOT_FOUND", message: "رکورد لاگ همگام‌سازی یافت نشد." };
  }
  if (orig.status === "SUCCESS") {
    return { ok: true, status: 200, idempotent: true, data: { syncLog: orig, alreadySucceeded: true } };
  }
  const liveGate = resolveUserBtmoMembershipGate(state, orig.userId, nowMs);
  const res = syncBtmoMembershipToMokUser(state, {
    userId: orig.userId,
    applicationId: liveGate.applicationId || orig.referenceId,
    membershipId: liveGate.membershipId || orig.membershipId,
    trackType: liveGate.trackType || orig.payloadSnapshot?.trackType || "",
    membershipStatus: liveGate.status,
    membershipRole: liveGate.membershipRole || orig.payloadSnapshot?.membershipRole || "",
    approvedAtMs: liveGate.approvedAtMs || orig.payloadSnapshot?.approvedAtMs || 0,
    expiresAtMs: liveGate.expiresAtMs || orig.payloadSnapshot?.expiresAtMs || 0,
    rejectionReason: liveGate.rejectionReason || orig.payloadSnapshot?.rejectionReason || "",
    deactivationReason: liveGate.deactivationReason || orig.payloadSnapshot?.deactivationReason || "",
    verifiedProfile: liveGate.verifiedProfile,
    operation: `${orig.operation || "MEMBERSHIP_SYNC"}_RETRY`,
    idempotencyKey: `retry:${orig.id}:${liveGate.status}`,
    nowMs,
  });
  orig.retryCount = Number(orig.retryCount || 0) + 1;
  orig.retriedAtMs = nowMs;
  orig.retriedBy = cleanStr(admin.displayName || admin.username || "admin", 120);
  if (res.ok) {
    orig.status = "RESOLVED_BY_RETRY";
    appendGateAudit(state, {
      action: "BTMO_SYNC_RETRIED_SUCCESS",
      actorUsername: orig.retriedBy,
      actorRole: cleanStr(admin.role, 60),
      previousStatus: "FAILED",
      newStatus: liveGate.status,
      reason: `تلاش مجدد موفق برای همگام‌سازی کاربر ${orig.userId}`,
      timestampMs: nowMs,
    });
  }
  return res.ok
    ? { ok: true, status: 200, data: { originalLog: orig, syncLog: res.syncLog, idempotent: Boolean(res.skipped), btmoMembership: res.btmoMembership || null } }
    : res;
}

export function buildBtmoLockedErrorForEvent(eventKey, gate) {
  const meta = EVENT_META[eventKey] || EVENT_META.NO_WINNER_CONTEST;
  if (gate.status === "PENDING") {
    return {
      ok: false,
      status: 403,
      code: "BTMO_MEMBERSHIP_PENDING",
      gateStatus: "PENDING",
      message: BTMO_STATUS_MESSAGES_FA.PENDING,
    };
  }
  if (gate.status === "REJECTED") {
    return {
      ok: false,
      status: 403,
      code: "BTMO_MEMBERSHIP_REJECTED",
      gateStatus: "REJECTED",
      rejectionReason: gate.rejectionReason || "",
      message: gate.rejectionReason
        ? `${BTMO_STATUS_MESSAGES_FA.REJECTED} دلیل: ${gate.rejectionReason}`
        : BTMO_STATUS_MESSAGES_FA.REJECTED,
    };
  }
  if (gate.status === "SUSPENDED") {
    return {
      ok: false,
      status: 403,
      code: "BTMO_MEMBERSHIP_SUSPENDED",
      gateStatus: "SUSPENDED",
      message: gate.deactivationReason || BTMO_STATUS_MESSAGES_FA.SUSPENDED,
    };
  }
  return {
    ok: false,
    status: 403,
    code: "BTMO_MEMBERSHIP_REQUIRED",
    gateStatus: "NOT_REGISTERED",
    message: meta.lockedMessageFa,
  };
}

export function submitEventPerformerApplication(state, {
  user,
  eventKey,
  formData = {},
  nowMs = Date.now(),
  pushNotification = null,
} = {}) {
  ensureBtmoSyncAndPerformerState(state);
  const userId = cleanStr(user?.userId, 120);
  if (!userId) {
    return { ok: false, status: 401, code: "UNAUTHORIZED", message: "برای ثبت درخواست اجراکنندگی، ابتدا وارد حساب کاربری خود شوید." };
  }

  const normalizedEvent = normalizeGatedEventKey(eventKey);
  if (!normalizedEvent) {
    return { ok: false, status: 400, code: "INVALID_EVENT", message: "رویداد انتخاب‌شده برای ثبت درخواست اجراکنندگی معتبر نیست." };
  }

  // Server-authoritative BTMO membership verification (NEVER trusts client state or payload!)
  const gate = resolveUserBtmoMembershipGate(state, userId, nowMs);
  if (!gate.isApproved) {
    return buildBtmoLockedErrorForEvent(normalizedEvent, gate);
  }

  // Duplicate active application check per (userId, eventKey)
  const existingActive = state.eventPerformerApplications.find(
    (app) => app &&
      app.userId === userId &&
      app.eventKey === normalizedEvent &&
      ACTIVE_PERFORMER_APP_STATUSES.includes(cleanStr(app.status, 30).toUpperCase())
  );
  if (existingActive) {
    return {
      ok: false,
      status: 409,
      code: "DUPLICATE_ACTIVE_APPLICATION",
      existingApplicationId: existingActive.id,
      message: `شما یک درخواست فعال برای «${EVENT_META[normalizedEvent].titleFa}» دارید (کد: ${existingActive.id}).`,
    };
  }

  const safeForm = formData && typeof formData === "object" ? formData : {};
  const verified = gate.verifiedProfile;
  const durationRaw = Number(safeForm.durationMinutes || 0);
  const groupSizeRaw = Number(safeForm.groupSize || 1);
  const cleanFormData = {
    performanceTitle: cleanStr(safeForm.performanceTitle || safeForm.title, 180),
    genreOrStyle: cleanStr(safeForm.genreOrStyle || safeForm.genre, 120),
    instrumentOrSkill: cleanStr(safeForm.instrumentOrSkill || verified.instrumentOrField, 140),
    experience: cleanStr(safeForm.experience || safeForm.resumeText, 2000),
    notes: cleanStr(safeForm.notes || safeForm.description, 2000),
    preferredSlot: cleanStr(safeForm.preferredSlot, 120),
    durationMinutes: Number.isFinite(durationRaw) ? Math.max(0, Math.min(240, Math.round(durationRaw))) : 0,
    groupSize: Number.isFinite(groupSizeRaw) ? Math.max(1, Math.min(100, Math.round(groupSizeRaw))) : 1,
    portfolioUrl: safePortfolioUrl(safeForm.portfolioUrl),
    city: cleanStr(safeForm.city || verified.city, 80),
  };

  if (!cleanFormData.instrumentOrSkill && !cleanFormData.performanceTitle && !cleanFormData.experience && !cleanFormData.notes) {
    return {
      ok: false,
      status: 400,
      code: "EVENT_DETAILS_REQUIRED",
      message: "لطفاً جزئیات اجرای پیشنهادی (ساز/تخصص، عنوان یا توضیحات) را وارد کنید.",
    };
  }

  const appId = `perf_${crypto.randomBytes(6).toString("hex")}`;
  const meta = EVENT_META[normalizedEvent];
  const record = {
    id: appId,
    userId,
    eventKey: normalizedEvent,
    eventTitleFa: meta.titleFa,
    status: "SUBMITTED",
    statusLabelFa: PERFORMER_STATUS_LABELS_FA.SUBMITTED,
    btmoMembershipSnapshot: {
      membershipId: gate.membershipId,
      applicationId: gate.applicationId,
      trackType: gate.trackType,
      membershipRole: gate.membershipRole,
      approvedAtMs: gate.approvedAtMs,
      verifiedAtSubmissionMs: nowMs,
    },
    applicantSnapshot: {
      userId,
      firstName: verified.firstName,
      lastName: verified.lastName,
      fullName: verified.fullName,
      phone: verified.phone,
      city: verified.city,
      instrumentOrField: verified.instrumentOrField,
      membershipRole: gate.membershipRole,
    },
    formData: cleanFormData,
    reviewerId: "",
    reviewerName: "",
    reviewerRole: "",
    reviewerNotes: "",
    rejectionReason: "",
    reviewedAtMs: 0,
    reviewHistory: [],
    createdAtMs: nowMs,
    createdAt: new Date(nowMs).toISOString(),
    updatedAtMs: nowMs,
  };

  state.eventPerformerApplications.unshift(record);
  appendGateAudit(state, {
    action: "PERFORMER_APPLICATION_SUBMITTED",
    actorUsername: userId,
    actorRole: "USER",
    previousStatus: "NONE",
    newStatus: "SUBMITTED",
    reason: `ثبت درخواست اجراکنندگی ${meta.titleFa} (${appId}) با عضویت تأییدشده BTMO (${gate.membershipId})`,
    timestampMs: nowMs,
  });
  emitEventGateNotification(state, {
    userId,
    title: `درخواست اجراکنندگی ${meta.titleFa} ثبت شد`,
    body: `درخواست شما برای اجرا در «${meta.titleFa}» با موفقیت ثبت شد و پس از بررسی کارشناس نتیجه آن اطلاع‌رسانی می‌شود.`,
    dedupKey: `perf_submitted_${appId}`,
    routeKey: meta.routeKey,
    nowMs,
    pushNotification,
  });

  return { ok: true, status: 201, data: { application: record } };
}

export function listMyPerformerApplications(state, { user, eventKey = "" } = {}) {
  const userId = cleanStr(user?.userId, 120);
  if (!userId) {
    return { ok: false, status: 401, code: "UNAUTHORIZED", message: "ورود به حساب کاربری الزامی است." };
  }
  ensureBtmoSyncAndPerformerState(state);
  const normalizedEvent = eventKey ? normalizeGatedEventKey(eventKey) : "";
  const items = state.eventPerformerApplications.filter((app) => {
    if (!app || app.userId !== userId) return false;
    if (normalizedEvent && app.eventKey !== normalizedEvent) return false;
    return true;
  });
  return { ok: true, status: 200, data: { applications: items, serverNowMs: Date.now() } };
}

export function listAdminPerformerApplications(state, { admin, eventKey = "", status = "" } = {}) {
  if (!hasPerformerAdminPermission(admin)) {
    return { ok: false, status: 403, code: "INSUFFICIENT_PERMISSION", message: "مجوز مشاهده درخواست‌های اجراکنندگان را ندارید." };
  }
  ensureBtmoSyncAndPerformerState(state);
  const normalizedEvent = eventKey && eventKey.toUpperCase() !== "ALL" ? normalizeGatedEventKey(eventKey) : "";
  const normalizedStatus = cleanStr(status, 30).toUpperCase();
  const items = state.eventPerformerApplications.filter((app) => {
    if (!app) return false;
    if (normalizedEvent && app.eventKey !== normalizedEvent) return false;
    if (normalizedStatus && normalizedStatus !== "ALL" && app.status !== normalizedStatus) return false;
    return true;
  });
  return {
    ok: true,
    status: 200,
    data: {
      applications: items,
      counts: {
        total: items.length,
        noWinnerContest: items.filter((x) => x.eventKey === "NO_WINNER_CONTEST").length,
        panjereh: items.filter((x) => x.eventKey === "PANJEREH").length,
      },
    },
  };
}

export function reviewEventPerformerApplication(state, {
  admin,
  applicationId,
  status,
  reviewerNotes = "",
  rejectionReason = "",
  nowMs = Date.now(),
  pushNotification = null,
} = {}) {
  if (!hasPerformerAdminPermission(admin)) {
    return { ok: false, status: 403, code: "INSUFFICIENT_PERMISSION", message: "مجوز بررسی درخواست‌های اجراکنندگان را ندارید." };
  }
  ensureBtmoSyncAndPerformerState(state);
  const app = state.eventPerformerApplications.find((x) => x && x.id === applicationId);
  if (!app) {
    return { ok: false, status: 404, code: "NOT_FOUND", message: "درخواست اجراکنندگی یافت نشد." };
  }
  const nextStatus = cleanStr(status, 30).toUpperCase();
  const allowedNext = ["UNDER_REVIEW", "APPROVED", "REJECTED", "NEEDS_CORRECTION", "CANCELLED"];
  if (!allowedNext.includes(nextStatus)) {
    return { ok: false, status: 400, code: "INVALID_STATUS", message: "وضعیت بررسی انتخاب‌شده معتبر نیست." };
  }
  const cleanNotes = cleanStr(reviewerNotes, 1000);
  const cleanReason = cleanStr(rejectionReason || (nextStatus === "REJECTED" ? reviewerNotes : ""), 1000);
  const reviewerId = cleanStr(admin.id || admin.username || "", 120);
  const reviewerName = cleanStr(admin.displayName || admin.username || "کارشناس", 120);
  const reviewerRole = cleanStr(admin.role || "Admin", 60);
  const prevStatus = app.status;

  app.status = nextStatus;
  app.statusLabelFa = PERFORMER_STATUS_LABELS_FA[nextStatus] || nextStatus;
  app.reviewerId = reviewerId;
  app.reviewerName = reviewerName;
  app.reviewerRole = reviewerRole;
  if (cleanNotes) app.reviewerNotes = cleanNotes;
  if (nextStatus === "REJECTED" || cleanReason) app.rejectionReason = cleanReason;
  app.reviewedAtMs = nowMs;
  app.updatedAtMs = nowMs;
  app.reviewHistory = Array.isArray(app.reviewHistory) ? app.reviewHistory : [];
  app.reviewHistory.unshift({
    id: `perf_rh_${crypto.randomBytes(4).toString("hex")}`,
    previousStatus: prevStatus,
    status: nextStatus,
    reviewerId,
    reviewerName,
    reviewerRole,
    notes: cleanNotes,
    rejectionReason: cleanReason,
    timestampMs: nowMs,
  });

  const meta = EVENT_META[app.eventKey] || EVENT_META.NO_WINNER_CONTEST;
  appendGateAudit(state, {
    action: "PERFORMER_APPLICATION_REVIEWED",
    actorUsername: reviewerName,
    actorRole: reviewerRole,
    previousStatus: prevStatus,
    newStatus: nextStatus,
    reason: `بررسی درخواست اجراکنندگی ${meta.titleFa} (${app.id})`,
    timestampMs: nowMs,
  });

  const notifBodies = {
    UNDER_REVIEW: `درخواست اجراکنندگی شما در «${meta.titleFa}» توسط کارشناس در حال بررسی است.`,
    APPROVED: `درخواست اجراکنندگی شما در «${meta.titleFa}» تأیید شد.`,
    REJECTED: cleanReason
      ? `درخواست اجراکنندگی شما در «${meta.titleFa}» تأیید نشد. دلیل: ${cleanReason}`
      : `درخواست اجراکنندگی شما در «${meta.titleFa}» تأیید نشد.`,
    NEEDS_CORRECTION: cleanNotes
      ? `درخواست اجراکنندگی شما در «${meta.titleFa}» نیازمند اصلاح است: ${cleanNotes}`
      : `درخواست اجراکنندگی شما در «${meta.titleFa}» نیازمند اصلاح اطلاعات است.`,
    CANCELLED: `درخواست اجراکنندگی شما در «${meta.titleFa}» لغو شد.`,
  };
  emitEventGateNotification(state, {
    userId: app.userId,
    title: `نتیجه بررسی اجراکنندگی ${meta.titleFa}`,
    body: notifBodies[nextStatus] || `وضعیت درخواست شما تغییر کرد: ${app.statusLabelFa}`,
    dedupKey: `perf_review_${app.id}_${nextStatus}_${nowMs}`,
    routeKey: meta.routeKey,
    nowMs,
    pushNotification,
  });

  return { ok: true, status: 200, data: { application: app } };
}
