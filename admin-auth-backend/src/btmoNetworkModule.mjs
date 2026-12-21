import crypto from "node:crypto";
import {
  DAY_MS,
  FIVE_DAYS_MS,
  THIRTY_DAYS_MS,
  toTehranDateKey,
} from "./unifiedMembershipModule.mjs";
import {
  resolveUserBtmoMembershipGate,
  syncBtmoMembershipToMokUser,
} from "./btmoEventGateModule.mjs";

export const BTMO_TRACK_TYPES = Object.freeze(["ACADEMY", "INDIVIDUAL"]);
export const BTMO_SERVICE_TYPES = Object.freeze(["JOIN", "RENEW", "CONSULTATION"]);
export const BTMO_REQUEST_STATUSES = Object.freeze(["NEW", "IN_REVIEW", "APPROVED", "REJECTED"]);
export const BTMO_SUBSCRIPTION_STATUSES = Object.freeze([
  "NONE",
  "PENDING_APPROVAL",
  "ACTIVE",
  "EXPIRED",
  "DEACTIVATED",
]);

export const DEFAULT_BTMO_COVERED_CENTERS = Object.freeze([
  { id: "azad_uni", name: "دانشگاه آزاد اسلامی", city: "کرمانشاه", certNote: "(ایتای مدرک)", noteIsDiploma: false, sortOrder: 1 },
  { id: "applied_science_uni", name: "دانشگاه علمی کاربردی", city: "کرمانشاه", certNote: "(ایتای مدرک)", noteIsDiploma: false, sortOrder: 2 },
  { id: "kanoon_emam", name: "کانون امام", city: "کرمانشاه", certNote: "", noteIsDiploma: false, sortOrder: 3 },
  { id: "municipality_cultural", name: "فرهنگسرای شهرداری", city: "کرمانشاه", certNote: "", noteIsDiploma: false, sortOrder: 4 },
  { id: "skill_center", name: "مرکز مهارت‌آموزی", city: "کرمانشاه", certNote: "(صدور مدرک دیپلم)", noteIsDiploma: true, sortOrder: 5 },
  { id: "taranom_zagros_harsin", name: "ترنم زاگرس هرسین", city: "هرسین", certNote: "", noteIsDiploma: false, sortOrder: 6 },
  { id: "chang_academy", name: "آموزشگاه موسیقی چنگ", city: "کرمانشاه", certNote: "", noteIsDiploma: false, sortOrder: 7 },
  { id: "beethoven_academy", name: "آموزشگاه موسیقی بتهوون", city: "کرمانشاه", certNote: "", noteIsDiploma: false, sortOrder: 8 },
]);

export const DEFAULT_BTMO_DISPLAY_ITEMS = Object.freeze([
  {
    id: "btmo_track_academy",
    itemKind: "TRACK",
    trackScope: "ACADEMY",
    actionKey: "TRACK_ACADEMY",
    title: "درخواست عضویت آموزشگاه و مرکز آموزشی",
    description: "مشخصات آموزشگاه موسیقی یا مرکز آموزشی خود را برای بررسی و الحاق به شبکه BTMO ثبت کنید.",
    iconKey: "SCHOOL",
    imageUrl: "",
    enabled: true,
    hidden: false,
    sortOrder: 1,
    isBuiltIn: true,
  },
  {
    id: "btmo_track_individual",
    itemKind: "TRACK",
    trackScope: "INDIVIDUAL",
    actionKey: "TRACK_INDIVIDUAL",
    title: "درخواست عضویت هنرجو و متقاضی",
    description: "مسیر مستقل برای هنرجویان، کارآموزان، نوازندگان و سایر افرادی که به‌صورت فردی قصد عضویت در BTMO را دارند.",
    iconKey: "PERSON",
    imageUrl: "",
    enabled: true,
    hidden: false,
    sortOrder: 2,
    isBuiltIn: true,
  },
  {
    id: "btmo_service_join",
    itemKind: "SERVICE",
    trackScope: "ALL",
    actionKey: "SERVICE_JOIN",
    title: "درخواست عضویت",
    description: "ثبت درخواست عضویت جدید با اشتراک ۳۰ روزه پس از تأیید کارشناس BTMO",
    iconKey: "HOW_TO_REG",
    imageUrl: "",
    enabled: true,
    hidden: false,
    sortOrder: 1,
    isBuiltIn: true,
  },
  {
    id: "btmo_service_renew",
    itemKind: "SERVICE",
    trackScope: "ALL",
    actionKey: "SERVICE_RENEW",
    title: "تمدید عضویت",
    description: "افزودن ۳۰ روز اعتبار جدید با حفظ کامل روزهای باقی‌مانده اشتراک فعلی",
    iconKey: "AUTORENEW",
    imageUrl: "",
    enabled: true,
    hidden: false,
    sortOrder: 2,
    isBuiltIn: true,
  },
  {
    id: "btmo_service_consult",
    itemKind: "SERVICE",
    trackScope: "ALL",
    actionKey: "SERVICE_CONSULT",
    title: "درخواست مشاوره",
    description: "ارسال درخواست مشاوره مستقیم به کارشناسان BTMO بدون نیاز به اشتراک",
    iconKey: "SUPPORT_AGENT",
    imageUrl: "",
    enabled: true,
    hidden: false,
    sortOrder: 3,
    isBuiltIn: true,
  },
]);

function hasPerm(admin, perm) {
  if (!admin) return false;
  const role = String(admin.role || "").trim();
  if (role === "Owner" || role === "Admin") return true;
  const perms = Array.isArray(admin.permissions) ? admin.permissions.map((p) => String(p || "").trim().toUpperCase()) : [];
  if (perms.includes("ALL")) return true;
  return perms.includes(String(perm || "").trim().toUpperCase());
}

export function hasBtmoExpertPermission(admin) {
  return hasPerm(admin, "REQUESTS") || hasPerm(admin, "BTMO_EXPERT") || hasPerm(admin, "BTMO_REVIEW");
}

export function hasBtmoCatalogPermission(admin) {
  return hasPerm(admin, "PAGES") || hasPerm(admin, "BTMO_CONTENT");
}

export function hasBtmoSubscriptionAdminPermission(admin) {
  if (!admin) return false;
  const role = String(admin.role || "").trim();
  if (role === "Owner" || role === "Admin") return true;
  return hasPerm(admin, "BTMO_SUBSCRIPTION_ADMIN");
}

export function hasBtmoAnyAdminAccess(admin) {
  return hasBtmoExpertPermission(admin) || hasBtmoCatalogPermission(admin) || hasBtmoSubscriptionAdminPermission(admin) || hasPerm(admin, "USERS");
}

function createDefaultDisplayConfig(nowMs = Date.now()) {
  return {
    items: DEFAULT_BTMO_DISPLAY_ITEMS.map((item) => ({
      ...item,
      updatedAtMs: 0,
      updatedBy: "",
    })),
    updatedAtMs: nowMs,
    updatedBy: "system_seed",
  };
}

export function ensureBtmoNetworkState(state, nowMs = Date.now()) {
  if (!state || typeof state !== "object") return;
  if (!state.btmoNetwork || typeof state.btmoNetwork !== "object") {
    state.btmoNetwork = {};
  }
  const net = state.btmoNetwork;
  if (!Array.isArray(net.centers)) net.centers = [];
  if (!Array.isArray(net.individuals)) net.individuals = [];
  if (!Array.isArray(net.requests)) net.requests = [];
  if (!Array.isArray(net.subscriptions)) net.subscriptions = [];
  if (!Array.isArray(net.auditLogs)) net.auditLogs = [];

  if (!net.seededCenters && net.centers.length === 0) {
    net.centers = DEFAULT_BTMO_COVERED_CENTERS.map((c) => ({
      id: c.id,
      name: c.name,
      city: c.city || "کرمانشاه",
      address: "",
      phone: "",
      managerName: "",
      description: "",
      certNote: c.certNote || "",
      noteIsDiploma: Boolean(c.noteIsDiploma),
      logoUrl: "",
      membershipStatus: "ACTIVE",
      subscriptionId: "",
      hidden: false,
      deleted: false,
      deletedAtMs: 0,
      deletedBy: "",
      sortOrder: c.sortOrder,
      createdAtMs: nowMs,
      updatedAtMs: nowMs,
      updatedBy: "system_seed",
    }));
    net.seededCenters = true;
  }

  if (!net.displayConfig || !Array.isArray(net.displayConfig.items) || net.displayConfig.items.length === 0) {
    net.displayConfig = createDefaultDisplayConfig(nowMs);
  } else {
    const indTrack = net.displayConfig.items.find((i) => i && i.id === "btmo_track_individual");
    if (indTrack) {
      if (indTrack.title === "درخواست عضویت هنرجو و متقاضی حقیقی") {
        indTrack.title = "درخواست عضویت هنرجو و متقاضی";
      }
      if (typeof indTrack.description === "string" && indTrack.description.includes("متقاضیان حقیقی")) {
        indTrack.description = "مسیر مستقل برای هنرجویان، کارآموزان، نوازندگان و سایر افرادی که به‌صورت فردی قصد عضویت در BTMO را دارند.";
      }
    }
  }

  // Safely mirror any legacy BTMO center requests stored in state.requests without mutating state.requests
  if (Array.isArray(state.requests) && state.requests.length > 0) {
    const importedIds = new Set(net.requests.map((r) => r.legacyRequestId).filter(Boolean));
    for (const legacy of state.requests) {
      if (!legacy || importedIds.has(legacy.id)) continue;
      const title = String(legacy.targetTitle || "");
      if (!title.includes("درخواست پیوستن مرکز به شبکه BTMO")) continue;
      const centerName = title.replace("درخواست پیوستن مرکز به شبکه BTMO:", "").trim() || legacy.userName || "آموزشگاه";
      const rawStatus = String(legacy.status || "NEW").toUpperCase();
      const mappedStatus = rawStatus === "APPROVED" ? "APPROVED"
        : rawStatus === "REJECTED" ? "REJECTED"
          : rawStatus === "IN_REVIEW" ? "IN_REVIEW"
            : "NEW";
      const createdAtMs = Number(legacy.createdAtMs || Date.parse(legacy.createdAt || "") || nowMs) || nowMs;
      net.requests.push({
        id: `btmo_req_legacy_${legacy.id}`,
        legacyRequestId: legacy.id,
        userId: String(legacy.userId || ""),
        trackType: "ACADEMY",
        serviceType: "JOIN",
        status: mappedStatus,
        applicantName: String(legacy.userName || "").trim(),
        firstName: "",
        lastName: "",
        phone: String(legacy.phone || "").trim(),
        centerId: "",
        centerName,
        city: "",
        address: "",
        roleTitle: "",
        instrumentOrField: "",
        details: String(legacy.description || "").trim(),
        adminNote: String(legacy.adminNote || "").trim(),
        reviewerName: "",
        reviewerRole: "",
        reviewHistory: [],
        subscriptionId: "",
        createdAtMs,
        updatedAtMs: createdAtMs,
        reviewedAtMs: 0,
      });
      importedIds.add(legacy.id);
    }
  }
}

function appendBtmoAudit(state, {
  action = "",
  actorUsername = "system",
  actorRole = "SYSTEM",
  previousStatus = "",
  newStatus = "",
  previousEndAtMs = 0,
  newEndAtMs = 0,
  preservedRemainingDays = false,
  addedDays = 0,
  reason = "",
  timestampMs = Date.now(),
}) {
  ensureBtmoNetworkState(state, timestampMs);
  const entry = {
    id: `btmo_aud_${crypto.randomBytes(6).toString("hex")}`,
    action: String(action || "").toUpperCase(),
    actorUsername: String(actorUsername || "system").slice(0, 120),
    actorRole: String(actorRole || "SYSTEM").slice(0, 60),
    previousStatus: String(previousStatus || ""),
    newStatus: String(newStatus || ""),
    previousEndAtMs: Number(previousEndAtMs || 0),
    newEndAtMs: Number(newEndAtMs || 0),
    preservedRemainingDays: Boolean(preservedRemainingDays),
    addedDays: Number(addedDays || 0),
    reason: String(reason || "").trim().slice(0, 600),
    timestampMs: Number(timestampMs || Date.now()),
  };
  state.btmoNetwork.auditLogs.unshift(entry);
  if (state.btmoNetwork.auditLogs.length > 3000) {
    state.btmoNetwork.auditLogs = state.btmoNetwork.auditLogs.slice(0, 3000);
  }
  return entry;
}

export function computeBtmoSubscriptionView(sub, nowMs = Date.now()) {
  if (!sub) return null;
  const startAtMs = Number(sub.startAtMs || 0) || 0;
  const endAtMs = Number(sub.endAtMs || 0) || 0;
  let status = String(sub.status || "PENDING_APPROVAL").toUpperCase();
  if (status === "ACTIVE" && endAtMs > 0 && nowMs >= endAtMs) {
    status = "EXPIRED";
  }
  const remainingMs = status === "ACTIVE" && endAtMs > nowMs ? endAtMs - nowMs : 0;
  const daysRemaining = remainingMs > 0 ? Math.ceil(remainingMs / DAY_MS) : 0;
  const hoursRemaining = remainingMs > 0 ? Math.floor((remainingMs % DAY_MS) / (60 * 60 * 1000)) : 0;
  const isExpiringSoon = status === "ACTIVE" && remainingMs > 0 && remainingMs <= FIVE_DAYS_MS;

  return {
    ...sub,
    status,
    startAtMs,
    endAtMs,
    daysRemaining,
    hoursRemaining,
    isExpiringSoon,
    renewalCount: Number(sub.renewalCount || 0),
    renewalHistory: Array.isArray(sub.renewalHistory) ? sub.renewalHistory : [],
  };
}

function emitBtmoNotification(state, {
  userId = "",
  title = "",
  body = "",
  dedupKey = "",
  nowMs = Date.now(),
  pushNotification = null,
}) {
  const uid = String(userId || "").trim();
  if (!uid || !title || !body) return null;
  state.notifications = Array.isArray(state.notifications) ? state.notifications : [];
  if (dedupKey) {
    const exists = state.notifications.some((n) => n && !n.isDeleted && n.dedupKey === dedupKey);
    if (exists) return null;
  }
  const nowIso = new Date(nowMs).toISOString();
  const notif = {
    id: `notif_${crypto.randomBytes(6).toString("hex")}`,
    audienceMode: "USER",
    targetUserId: uid,
    targetUserIds: [uid],
    targetRole: "",
    targetOrganizationId: "",
    targetSectionType: "",
    targetSectionId: "",
    targetMembershipStatus: "",
    targetSummary: `اعلان BTMO: ${title}`,
    title: String(title).slice(0, 160),
    body: String(body).slice(0, 1500),
    category: "MEMBERSHIP_EXPIRY",
    routeKey: "ABOUT_BTMO",
    imageUrl: "",
    targetVersionCode: 0,
    targetVersionName: "",
    downloadUrl: "",
    actionLabel: "مشاهده BTMO",
    publishedAt: nowIso,
    status: "PUBLISHED",
    scheduledAt: "",
    dedupKey: String(dedupKey || ""),
    deliveryStatus: "PUBLISHED",
    deliveredCount: 1,
    failedCount: 0,
    targetedRecipientsCount: 1,
    targetedTokensCount: 0,
    createdBy: "btmo_network_system",
    readBy: [],
    isRead: false,
    createdAt: nowIso,
  };
  state.notifications.unshift(notif);
  if (typeof pushNotification === "function") {
    try { pushNotification(notif); } catch { /* ignore push error */ }
  }
  return notif;
}

export function runBtmoLifecycleSweep(state, { nowMs = Date.now(), pushNotification = null } = {}) {
  ensureBtmoNetworkState(state, nowMs);
  const net = state.btmoNetwork;
  const todayKey = toTehranDateKey(nowMs);
  let changed = false;
  const newlyExpired = [];
  const expiringWarnings = [];

  for (const sub of net.subscriptions) {
    if (!sub) continue;
    const endAtMs = Number(sub.endAtMs || 0);
    if (String(sub.status || "").toUpperCase() !== "ACTIVE" || endAtMs <= 0) continue;

    if (nowMs >= endAtMs) {
      sub.status = "EXPIRED";
      sub.updatedAtMs = nowMs;
      sub.updatedBy = "system_expiry";
      changed = true;
      // Sync center membershipStatus if academy center exists
      if (sub.trackType === "ACADEMY" && sub.entityId) {
        const center = net.centers.find((c) => c.id === sub.entityId);
        if (center) center.membershipStatus = "EXPIRED";
      }
      if (sub.trackType === "INDIVIDUAL" && sub.entityId) {
        const ind = net.individuals.find((m) => m.id === sub.entityId);
        if (ind) ind.active = false;
      }
      appendBtmoAudit(state, {
        action: "SUBSCRIPTION_AUTO_EXPIRED",
        actorUsername: "system_expiry",
        actorRole: "SYSTEM",
        previousStatus: "ACTIVE",
        newStatus: "EXPIRED",
        previousEndAtMs: endAtMs,
        newEndAtMs: endAtMs,
        reason: `انقضای خودکار اشتراک ۳۰ روزه BTMO (${sub.entityTitle})`,
        timestampMs: nowMs,
      });
      emitBtmoNotification(state, {
        userId: sub.userId,
        title: "منقضی‌شدن اشتراک BTMO",
        body: `اعتبار اشتراک ۳۰ روزه «${sub.entityTitle || "عضویت BTMO"}» به پایان رسید. برای تمدید از بخش BTMO اقدام کنید.`,
        dedupKey: `btmo_sub_expired:${sub.id}:${endAtMs}`,
        nowMs,
        pushNotification,
      });
      if (sub.userId) {
        const expGate = resolveUserBtmoMembershipGate(state, sub.userId, nowMs);
        syncBtmoMembershipToMokUser(state, {
          userId: sub.userId,
          applicationId: expGate.applicationId || sub.lastRequestId || "",
          membershipId: expGate.membershipId || sub.entityId || sub.id,
          trackType: sub.trackType,
          membershipStatus: expGate.status,
          membershipRole: expGate.membershipRole,
          approvedAtMs: expGate.approvedAtMs,
          expiresAtMs: endAtMs,
          deactivationReason: expGate.deactivationReason || "اعتبار عضویت ۳۰ روزه BTMO به پایان رسیده است.",
          verifiedProfile: expGate.verifiedProfile,
          operation: "SUBSCRIPTION_AUTO_EXPIRED",
          idempotencyKey: `btmo_sync_expired:${sub.id}:${endAtMs}`,
          nowMs,
        });
      }
      newlyExpired.push(sub.id);
    } else if ((endAtMs - nowMs) <= FIVE_DAYS_MS) {
      const daysLeft = Math.max(1, Math.ceil((endAtMs - nowMs) / DAY_MS));
      const sent = emitBtmoNotification(state, {
        userId: sub.userId,
        title: "نزدیک‌شدن پایان اعتبار اشتراک BTMO",
        body: `تنها ${daysLeft} روز از اعتبار اشتراک «${sub.entityTitle || "عضویت BTMO"}» باقی مانده است. در صورت تمدید، روزهای باقی‌مانده شما کاملاً حفظ می‌شود.`,
        dedupKey: `btmo_sub_expiring:${sub.id}:${todayKey}`,
        nowMs,
        pushNotification,
      });
      if (sent) {
        changed = true;
        expiringWarnings.push(sub.id);
      }
    }
  }

  return { changed, newlyExpired, expiringWarnings };
}

export function getBtmoPublicOverview(state, nowMs = Date.now()) {
  ensureBtmoNetworkState(state, nowMs);
  const net = state.btmoNetwork;
  const visibleCenters = net.centers
    .filter((c) => c && !c.deleted && !c.hidden)
    .slice()
    .sort((a, b) => Number(a.sortOrder || 0) - Number(b.sortOrder || 0));
  const rawDisplay = net.displayConfig || createDefaultDisplayConfig(nowMs);
  const visibleDisplayItems = (rawDisplay.items || [])
    .filter((item) => item && !item.hidden)
    .slice()
    .sort((a, b) => Number(a.sortOrder || 0) - Number(b.sortOrder || 0));

  return {
    ok: true,
    status: 200,
    data: {
      centers: visibleCenters,
      displayConfig: {
        items: visibleDisplayItems,
        updatedAtMs: Number(rawDisplay.updatedAtMs || nowMs),
        updatedBy: String(rawDisplay.updatedBy || ""),
      },
      serverNowMs: nowMs,
    },
  };
}

export function getMyBtmoStatus(state, user, { nowMs = Date.now(), pushNotification = null } = {}) {
  if (!user || !user.userId) {
    return { ok: false, status: 401, code: "UNAUTHORIZED", message: "لطفاً ابتدا وارد حساب کاربری خود شوید." };
  }
  ensureBtmoNetworkState(state, nowMs);
  runBtmoLifecycleSweep(state, { nowMs, pushNotification });

  const uid = String(user.userId).trim();
  const myRequests = state.btmoNetwork.requests
    .filter((r) => r && r.userId === uid)
    .slice()
    .sort((a, b) => Number(b.createdAtMs || 0) - Number(a.createdAtMs || 0));

  const mySubscriptions = state.btmoNetwork.subscriptions
    .filter((s) => s && s.userId === uid)
    .map((s) => computeBtmoSubscriptionView(s, nowMs))
    .sort((a, b) => Number(b.updatedAtMs || 0) - Number(a.updatedAtMs || 0));

  const academySub = mySubscriptions.find((s) => s.trackType === "ACADEMY") || null;
  const individualSub = mySubscriptions.find((s) => s.trackType === "INDIVIDUAL") || null;
  const individualProfile = state.btmoNetwork.individuals.find((m) => m && !m.deleted && m.userId === uid) || null;

  return {
    ok: true,
    status: 200,
    data: {
      requests: myRequests,
      subscriptions: mySubscriptions,
      academySubscription: academySub,
      individualSubscription: individualSub,
      individualProfile,
      serverNowMs: nowMs,
    },
  };
}

function isDisplayActionEnabled(displayConfig, actionKey) {
  const item = (displayConfig?.items || []).find((i) => i && i.actionKey === actionKey);
  if (!item) return true;
  return Boolean(item.enabled) && !Boolean(item.hidden);
}

export function submitBtmoRequest(state, {
  user,
  trackType = "ACADEMY",
  serviceType = "JOIN",
  body = {},
  nowMs = Date.now(),
  pushNotification = null,
}) {
  if (!user || !user.userId) {
    return { ok: false, status: 401, code: "UNAUTHORIZED", message: "برای ثبت درخواست ابتدا وارد حساب کاربری خود شوید." };
  }
  ensureBtmoNetworkState(state, nowMs);
  const net = state.btmoNetwork;

  const cleanTrack = String(trackType || "").trim().toUpperCase();
  const cleanService = String(serviceType || "").trim().toUpperCase();
  if (!BTMO_TRACK_TYPES.includes(cleanTrack)) {
    return { ok: false, status: 400, code: "INVALID_TRACK", message: "مسیر انتخاب‌شده معتبر نیست." };
  }
  if (!BTMO_SERVICE_TYPES.includes(cleanService)) {
    return { ok: false, status: 400, code: "INVALID_SERVICE", message: "نوع خدمت انتخاب‌شده معتبر نیست." };
  }

  // Enforce display config toggles on server
  const trackActionKey = cleanTrack === "ACADEMY" ? "TRACK_ACADEMY" : "TRACK_INDIVIDUAL";
  const svcActionKey = cleanService === "JOIN"
    ? "SERVICE_JOIN"
    : cleanService === "RENEW"
      ? "SERVICE_RENEW"
      : "SERVICE_CONSULT";
  if (!isDisplayActionEnabled(net.displayConfig, trackActionKey) || !isDisplayActionEnabled(net.displayConfig, svcActionKey)) {
    return { ok: false, status: 403, code: "SERVICE_DISABLED", message: "این بخش یا خدمت در حال حاضر توسط مدیریت غیرفعال شده است." };
  }

  const uid = String(user.userId).trim();
  const clientRequestId = String(body.clientRequestId || "").trim().slice(0, 80);
  if (clientRequestId) {
    const dupClient = net.requests.find((r) => r && r.userId === uid && r.clientRequestId === clientRequestId);
    if (dupClient) {
      return { ok: false, status: 409, code: "DUPLICATE_REQUEST", message: "این درخواست قبلاً ثبت شده است.", data: dupClient };
    }
  }

  const centerName = String(body.centerName || "").trim().slice(0, 160);
  const applicantName = String(body.applicantName || user.fullName || "").trim().slice(0, 160);
  const firstName = String(body.firstName || "").trim().slice(0, 80);
  const lastName = String(body.lastName || "").trim().slice(0, 80);
  const phone = String(body.phone || user.phone || "").trim().slice(0, 32);
  const city = String(body.city || "").trim().slice(0, 100);
  const address = String(body.address || "").trim().slice(0, 300);
  const roleTitle = String(body.roleTitle || (cleanTrack === "INDIVIDUAL" ? "" : "مدیر آموزشگاه")).trim().slice(0, 80);
  const instrumentOrField = String(body.instrumentOrField || "").trim().slice(0, 120);
  const details = String(body.details || "").trim().slice(0, 1200);
  const centerId = String(body.centerId || "").trim().slice(0, 100);

  if (cleanService === "CONSULTATION") {
    if (firstName.length < 2 || lastName.length < 2 || phone.length < 7) {
      return {
        ok: false,
        status: 400,
        code: "INVALID_CONSULTATION_FORM",
        message: "نام، نام خانوادگی و شماره تماس معتبر برای درخواست مشاوره الزامی است.",
      };
    }
  } else if (cleanService === "JOIN") {
    if (cleanTrack === "ACADEMY") {
      if (centerName.length < 2 || applicantName.length < 2 || phone.length < 7) {
        return {
          ok: false,
          status: 400,
          code: "INVALID_ACADEMY_FORM",
          message: "نام آموزشگاه، نام مدیر/متقاضی و شماره تماس معتبر الزامی است.",
        };
      }
    } else {
      const resolvedFull = `${firstName} ${lastName}`.trim() || applicantName;
      if (resolvedFull.length < 2 || firstName.length < 2 || lastName.length < 2 || phone.length < 7) {
        return {
          ok: false,
          status: 400,
          code: "INVALID_INDIVIDUAL_FORM",
          message: "نام، نام خانوادگی و شماره تماس معتبر برای عضویت هنرجو/متقاضی الزامی است.",
        };
      }
    }
    const existingPendingJoin = net.requests.find((r) =>
      r &&
      r.userId === uid &&
      r.trackType === cleanTrack &&
      r.serviceType === "JOIN" &&
      (r.status === "NEW" || r.status === "IN_REVIEW")
    );
    if (existingPendingJoin) {
      return {
        ok: false,
        status: 409,
        code: "DUPLICATE_JOIN_REQUEST",
        message: "درخواست عضویت قبلی شما در این مسیر در انتظار بررسی کارشناس است.",
      };
    }
  } else if (cleanService === "RENEW") {
    if (phone.length < 7) {
      return { ok: false, status: 400, code: "INVALID_PHONE", message: "شماره تماس معتبر الزامی است." };
    }
    const existingPendingRenew = net.requests.find((r) =>
      r &&
      r.userId === uid &&
      r.trackType === cleanTrack &&
      r.serviceType === "RENEW" &&
      (r.status === "NEW" || r.status === "IN_REVIEW")
    );
    if (existingPendingRenew) {
      return {
        ok: false,
        status: 409,
        code: "DUPLICATE_RENEWAL_REQUEST",
        message: "درخواست تمدید عضویت شما قبلاً ثبت شده و در انتظار بررسی کارشناس است.",
      };
    }
  }

  let linkedSub = null;
  if (cleanService === "JOIN" || cleanService === "RENEW") {
    linkedSub = net.subscriptions.find((s) => s && s.userId === uid && s.trackType === cleanTrack) || null;
    if (!linkedSub) {
      const entityTitle = cleanTrack === "ACADEMY"
        ? (centerName || applicantName || "آموزشگاه")
        : (`${firstName} ${lastName}`.trim() || applicantName || "عضو فردی");
      linkedSub = {
        id: `btmo_sub_${crypto.randomBytes(6).toString("hex")}`,
        trackType: cleanTrack,
        entityId: centerId || "",
        userId: uid,
        entityTitle,
        phone,
        status: "PENDING_APPROVAL",
        startAtMs: 0,
        endAtMs: 0,
        renewalCount: 0,
        renewalHistory: [],
        deactivationReason: "",
        lastRequestId: "",
        createdAtMs: nowMs,
        updatedAtMs: nowMs,
        updatedBy: uid,
      };
      net.subscriptions.unshift(linkedSub);
    }
  }

  const reqObj = {
    id: `btmo_req_${crypto.randomBytes(6).toString("hex")}`,
    userId: uid,
    trackType: cleanTrack,
    serviceType: cleanService,
    status: "NEW",
    applicantName: applicantName || `${firstName} ${lastName}`.trim(),
    firstName,
    lastName,
    phone,
    centerId,
    centerName,
    city,
    address,
    roleTitle,
    instrumentOrField,
    details,
    clientRequestId,
    adminNote: "",
    reviewerName: "",
    reviewerRole: "",
    reviewHistory: [
      {
        id: `btmo_rh_${crypto.randomBytes(4).toString("hex")}`,
        previousStatus: "",
        status: "NEW",
        reviewerName: applicantName || `${firstName} ${lastName}`.trim() || phone,
        reviewerRole: "USER",
        note: "ثبت اولیه درخواست توسط متقاضی",
        timestampMs: nowMs,
      },
    ],
    subscriptionId: linkedSub ? linkedSub.id : "",
    ...(body?.applicantProfileSnapshot && typeof body.applicantProfileSnapshot === "object"
      ? { applicantProfileSnapshot: body.applicantProfileSnapshot }
      : {}),
    createdAtMs: nowMs,
    updatedAtMs: nowMs,
    reviewedAtMs: 0,
  };
  net.requests.unshift(reqObj);
  if (linkedSub) {
    linkedSub.lastRequestId = reqObj.id;
    linkedSub.updatedAtMs = nowMs;
  }

  const serviceTitleFa = cleanService === "CONSULTATION"
    ? "درخواست مشاوره"
    : cleanService === "RENEW"
      ? "تمدید عضویت"
      : "درخواست عضویت";
  const trackTitleFa = cleanTrack === "ACADEMY" ? "آموزشگاه و مرکز آموزشی" : "هنرجو و متقاضی";

  appendBtmoAudit(state, {
    action: `BTMO_${cleanService}_SUBMITTED`,
    actorUsername: user.phone || uid,
    actorRole: "USER",
    previousStatus: "NONE",
    newStatus: "NEW",
    reason: `${serviceTitleFa} (${trackTitleFa}) ثبت شد`,
    timestampMs: nowMs,
  });

  emitBtmoNotification(state, {
    userId: uid,
    title: "ثبت موفق درخواست BTMO",
    body: `${serviceTitleFa} شما در مسیر «${trackTitleFa}» ثبت شد و برای بررسی به کارشناسان BTMO ارسال گردید.`,
    dedupKey: `btmo_req_submitted:${reqObj.id}`,
    nowMs,
    pushNotification,
  });

  return {
    ok: true,
    status: 201,
    data: {
      request: reqObj,
      subscription: linkedSub ? computeBtmoSubscriptionView(linkedSub, nowMs) : null,
      serverNowMs: nowMs,
    },
  };
}

export function requestBtmoIndividualDeletion(state, { user, individualId = "", reason = "", nowMs = Date.now() }) {
  if (!user || !user.userId) {
    return { ok: false, status: 401, code: "UNAUTHORIZED", message: "لطفاً وارد حساب کاربری خود شوید." };
  }
  ensureBtmoNetworkState(state, nowMs);
  const uid = String(user.userId).trim();
  const ind = state.btmoNetwork.individuals.find((m) =>
    m && !m.deleted && ((individualId && m.id === individualId && m.userId === uid) || m.userId === uid)
  );
  if (!ind) {
    return { ok: false, status: 404, code: "NOT_FOUND", message: "پروفایل عضو فردی یافت نشد." };
  }
  ind.deleteRequested = true;
  ind.deleteRequestReason = String(reason || "درخواست حذف عضویت توسط متقاضی").trim().slice(0, 400);
  ind.deleteRequestedAtMs = nowMs;
  ind.updatedAtMs = nowMs;
  appendBtmoAudit(state, {
    action: "INDIVIDUAL_DELETE_REQUESTED",
    actorUsername: user.phone || uid,
    actorRole: "USER",
    reason: ind.deleteRequestReason,
    timestampMs: nowMs,
  });
  return { ok: true, status: 200, data: ind };
}

export function getAdminBtmoWorkspace(state, { admin, nowMs = Date.now(), pushNotification = null }) {
  if (!hasBtmoAnyAdminAccess(admin)) {
    return { ok: false, status: 403, code: "INSUFFICIENT_PERMISSION", message: "شما مجوز دسترسی به مدیریت BTMO را ندارید." };
  }
  ensureBtmoNetworkState(state, nowMs);
  runBtmoLifecycleSweep(state, { nowMs, pushNotification });

  const net = state.btmoNetwork;
  return {
    ok: true,
    status: 200,
    data: {
      centers: net.centers.filter((c) => c && !c.deleted).slice().sort((a, b) => Number(a.sortOrder || 0) - Number(b.sortOrder || 0)),
      individuals: net.individuals.filter((m) => m && !m.deleted),
      requests: net.requests.slice().sort((a, b) => Number(b.createdAtMs || 0) - Number(a.createdAtMs || 0)),
      subscriptions: net.subscriptions.map((s) => computeBtmoSubscriptionView(s, nowMs)),
      displayConfig: net.displayConfig || createDefaultDisplayConfig(nowMs),
      auditLogs: net.auditLogs.slice(0, 200),
      serverNowMs: nowMs,
    },
  };
}

export function saveBtmoCenter(state, { admin, center = {}, nowMs = Date.now() }) {
  if (!hasBtmoCatalogPermission(admin)) {
    return { ok: false, status: 403, code: "INSUFFICIENT_PERMISSION", message: "مجوز مدیریت آموزشگاه‌ها و مراکز BTMO را ندارید." };
  }
  ensureBtmoNetworkState(state, nowMs);
  const net = state.btmoNetwork;
  const cleanName = String(center.name || "").trim().slice(0, 160);
  if (cleanName.length < 2) {
    return { ok: false, status: 400, code: "INVALID_CENTER_NAME", message: "نام آموزشگاه یا مرکز آموزشی الزامی است." };
  }
  const actor = String(admin.displayName || admin.username || "admin");
  const cleanId = String(center.id || "").trim();
  let existing = cleanId ? net.centers.find((c) => c && c.id === cleanId) : null;

  if (existing) {
    existing.name = cleanName;
    existing.city = String(center.city ?? existing.city ?? "").trim().slice(0, 100);
    existing.address = String(center.address ?? existing.address ?? "").trim().slice(0, 300);
    existing.phone = String(center.phone ?? existing.phone ?? "").trim().slice(0, 32);
    existing.managerName = String(center.managerName ?? existing.managerName ?? "").trim().slice(0, 120);
    existing.description = String(center.description ?? existing.description ?? "").trim().slice(0, 1000);
    existing.certNote = String(center.certNote ?? existing.certNote ?? "").trim().slice(0, 100);
    if (typeof center.noteIsDiploma === "boolean") existing.noteIsDiploma = center.noteIsDiploma;
    existing.logoUrl = String(center.logoUrl ?? existing.logoUrl ?? "").trim().slice(0, 500);
    if (typeof center.membershipStatus === "string" && center.membershipStatus.trim()) {
      existing.membershipStatus = center.membershipStatus.trim().toUpperCase();
    }
    if (typeof center.hidden === "boolean") existing.hidden = center.hidden;
    if (Number.isFinite(Number(center.sortOrder))) existing.sortOrder = Number(center.sortOrder);
    existing.deleted = false;
    existing.updatedAtMs = nowMs;
    existing.updatedBy = actor;
  } else {
    const maxSort = net.centers.reduce((acc, c) => Math.max(acc, Number(c?.sortOrder || 0)), 0);
    existing = {
      id: cleanId || `btmo_center_${crypto.randomBytes(5).toString("hex")}`,
      name: cleanName,
      city: String(center.city || "کرمانشاه").trim().slice(0, 100),
      address: String(center.address || "").trim().slice(0, 300),
      phone: String(center.phone || "").trim().slice(0, 32),
      managerName: String(center.managerName || "").trim().slice(0, 120),
      description: String(center.description || "").trim().slice(0, 1000),
      certNote: String(center.certNote || "").trim().slice(0, 100),
      noteIsDiploma: Boolean(center.noteIsDiploma),
      logoUrl: String(center.logoUrl || "").trim().slice(0, 500),
      membershipStatus: String(center.membershipStatus || "ACTIVE").trim().toUpperCase(),
      subscriptionId: String(center.subscriptionId || "").trim(),
      hidden: Boolean(center.hidden),
      deleted: false,
      deletedAtMs: 0,
      deletedBy: "",
      sortOrder: Number.isFinite(Number(center.sortOrder)) && Number(center.sortOrder) > 0 ? Number(center.sortOrder) : maxSort + 1,
      createdAtMs: nowMs,
      updatedAtMs: nowMs,
      updatedBy: actor,
    };
    net.centers.push(existing);
  }

  appendBtmoAudit(state, {
    action: cleanId ? "CENTER_UPDATED" : "CENTER_CREATED",
    actorUsername: admin.username,
    actorRole: admin.role,
    newStatus: existing.hidden ? "HIDDEN" : "VISIBLE",
    reason: `ذخیره مرکز/آموزشگاه «${existing.name}»`,
    timestampMs: nowMs,
  });

  return { ok: true, status: 200, data: existing };
}

export function reorderBtmoCenters(state, { admin, orderedIds = [], nowMs = Date.now() }) {
  if (!hasBtmoCatalogPermission(admin)) {
    return { ok: false, status: 403, code: "INSUFFICIENT_PERMISSION", message: "مجوز تغییر ترتیب مراکز را ندارید." };
  }
  ensureBtmoNetworkState(state, nowMs);
  const net = state.btmoNetwork;
  const orderMap = new Map();
  orderedIds.forEach((id, idx) => {
    const clean = String(id || "").trim();
    if (clean) orderMap.set(clean, idx + 1);
  });
  let fallback = orderMap.size + 1;
  for (const c of net.centers) {
    if (orderMap.has(c.id)) {
      c.sortOrder = orderMap.get(c.id);
    } else {
      c.sortOrder = fallback++;
    }
    c.updatedAtMs = nowMs;
  }
  appendBtmoAudit(state, {
    action: "CENTERS_REORDERED",
    actorUsername: admin.username,
    actorRole: admin.role,
    reason: "تغییر ترتیب نمایش مراکز تحت پوشش BTMO",
    timestampMs: nowMs,
  });
  return {
    ok: true,
    status: 200,
    data: net.centers.filter((c) => c && !c.deleted).slice().sort((a, b) => a.sortOrder - b.sortOrder),
  };
}

export function deleteBtmoCenter(state, { admin, centerId, confirmDelete = false, reason = "", nowMs = Date.now() }) {
  if (!hasBtmoCatalogPermission(admin)) {
    return { ok: false, status: 403, code: "INSUFFICIENT_PERMISSION", message: "مجوز حذف مرکز BTMO را ندارید." };
  }
  if (!confirmDelete) {
    return { ok: false, status: 400, code: "CONFIRMATION_REQUIRED", message: "برای حذف مرکز، تأیید مجدد مدیریت الزامی است." };
  }
  ensureBtmoNetworkState(state, nowMs);
  const net = state.btmoNetwork;
  const center = net.centers.find((c) => c && c.id === centerId && !c.deleted);
  if (!center) {
    return { ok: false, status: 404, code: "NOT_FOUND", message: "مرکز موردنظر یافت نشد." };
  }
  const hasLinkedRecords = net.requests.some((r) => r.centerId === centerId || (center.subscriptionId && r.subscriptionId === center.subscriptionId)) ||
    net.subscriptions.some((s) => s.entityId === centerId || s.id === center.subscriptionId);

  // Always Soft-Delete when linked records exist (or preserve safely)
  center.deleted = true;
  center.hidden = true;
  center.deletedAtMs = nowMs;
  center.deletedBy = admin.username || "";
  center.updatedAtMs = nowMs;

  appendBtmoAudit(state, {
    action: "CENTER_SOFT_DELETED",
    actorUsername: admin.username,
    actorRole: admin.role,
    previousStatus: "ACTIVE",
    newStatus: "SOFT_DELETED",
    reason: reason || `حذف نرم مرکز «${center.name}» با حفظ کامل سوابق مرتبط`,
    timestampMs: nowMs,
  });

  return {
    ok: true,
    status: 200,
    data: {
      deleted: true,
      softDeleted: true,
      preservedLinkedRecords: hasLinkedRecords,
      centerId: center.id,
      message: hasLinkedRecords
        ? "مرکز به‌صورت حذف نرم حذف شد و تمام درخواست‌ها و اشتراک‌های مرتبط در سوابق حفظ گردیدند."
        : "مرکز با موفقیت حذف شد.",
    },
  };
}

export function saveBtmoIndividual(state, { admin, member = {}, nowMs = Date.now() }) {
  if (!hasBtmoCatalogPermission(admin) && !hasPerm(admin, "USERS")) {
    return { ok: false, status: 403, code: "INSUFFICIENT_PERMISSION", message: "مجوز مدیریت اعضای فردی BTMO را ندارید." };
  }
  ensureBtmoNetworkState(state, nowMs);
  const net = state.btmoNetwork;
  const firstName = String(member.firstName || "").trim().slice(0, 80);
  const lastName = String(member.lastName || "").trim().slice(0, 80);
  const fullName = String(member.fullName || `${firstName} ${lastName}`.trim()).trim().slice(0, 160);
  if (fullName.length < 2) {
    return { ok: false, status: 400, code: "INVALID_MEMBER_NAME", message: "نام عضو فردی الزامی است." };
  }
  const actor = String(admin.displayName || admin.username || "admin");
  const cleanId = String(member.id || "").trim();
  let existing = cleanId ? net.individuals.find((m) => m && m.id === cleanId) : null;

  if (existing) {
    existing.firstName = firstName || existing.firstName;
    existing.lastName = lastName || existing.lastName;
    existing.fullName = fullName;
    existing.phone = String(member.phone ?? existing.phone ?? "").trim().slice(0, 32);
    existing.roleTitle = String(member.roleTitle ?? existing.roleTitle ?? "هنرجو").trim().slice(0, 80);
    existing.instrumentOrField = String(member.instrumentOrField ?? existing.instrumentOrField ?? "").trim().slice(0, 120);
    existing.city = String(member.city ?? existing.city ?? "").trim().slice(0, 100);
    existing.notes = String(member.notes ?? existing.notes ?? "").trim().slice(0, 1000);
    if (typeof member.active === "boolean") existing.active = member.active;
    if (typeof member.hidden === "boolean") existing.hidden = member.hidden;
    if (member.clearDeleteRequest === true) {
      existing.deleteRequested = false;
      existing.deleteRequestReason = "";
    }
    existing.updatedAtMs = nowMs;
    existing.updatedBy = actor;
  } else {
    existing = {
      id: cleanId || `btmo_ind_${crypto.randomBytes(5).toString("hex")}`,
      userId: String(member.userId || "").trim(),
      firstName,
      lastName,
      fullName,
      phone: String(member.phone || "").trim().slice(0, 32),
      roleTitle: String(member.roleTitle || "هنرجو").trim().slice(0, 80),
      instrumentOrField: String(member.instrumentOrField || "").trim().slice(0, 120),
      city: String(member.city || "کرمانشاه").trim().slice(0, 100),
      notes: String(member.notes || "").trim().slice(0, 1000),
      active: member.active !== false,
      hidden: Boolean(member.hidden),
      deleted: false,
      deleteRequested: false,
      deleteRequestReason: "",
      deleteRequestedAtMs: 0,
      subscriptionId: String(member.subscriptionId || "").trim(),
      createdAtMs: nowMs,
      updatedAtMs: nowMs,
      updatedBy: actor,
    };
    net.individuals.unshift(existing);
  }

  appendBtmoAudit(state, {
    action: cleanId ? "INDIVIDUAL_UPDATED" : "INDIVIDUAL_CREATED",
    actorUsername: admin.username,
    actorRole: admin.role,
    newStatus: existing.hidden ? "HIDDEN" : (existing.active ? "ACTIVE" : "INACTIVE"),
    reason: `ذخیره عضو فردی «${existing.fullName}»`,
    timestampMs: nowMs,
  });

  return { ok: true, status: 200, data: existing };
}

export function deleteBtmoIndividual(state, { admin, individualId, confirmDelete = false, reason = "", nowMs = Date.now() }) {
  if (!hasBtmoCatalogPermission(admin) && !hasPerm(admin, "USERS")) {
    return { ok: false, status: 403, code: "INSUFFICIENT_PERMISSION", message: "مجوز حذف عضو فردی را ندارید." };
  }
  if (!confirmDelete) {
    return { ok: false, status: 400, code: "CONFIRMATION_REQUIRED", message: "برای حذف عضو، تأیید مجدد مدیریت الزامی است." };
  }
  ensureBtmoNetworkState(state, nowMs);
  const net = state.btmoNetwork;
  const ind = net.individuals.find((m) => m && m.id === individualId && !m.deleted);
  if (!ind) {
    return { ok: false, status: 404, code: "NOT_FOUND", message: "عضو فردی یافت نشد." };
  }
  ind.deleted = true;
  ind.hidden = true;
  ind.active = false;
  ind.deleteRequested = false;
  ind.updatedAtMs = nowMs;
  ind.updatedBy = admin.username || "";

  appendBtmoAudit(state, {
    action: "INDIVIDUAL_SOFT_DELETED",
    actorUsername: admin.username,
    actorRole: admin.role,
    previousStatus: "ACTIVE",
    newStatus: "SOFT_DELETED",
    reason: reason || `حذف نرم عضو فردی «${ind.fullName}» با حفظ سوابق`,
    timestampMs: nowMs,
  });
  return { ok: true, status: 200, data: { deleted: true, softDeleted: true, individualId: ind.id } };
}

export function reviewBtmoRequest(state, {
  admin,
  requestId,
  status,
  note = "",
  nowMs = Date.now(),
  pushNotification = null,
}) {
  if (!hasBtmoExpertPermission(admin)) {
    return { ok: false, status: 403, code: "INSUFFICIENT_PERMISSION", message: "مجوز بررسی یا تأیید درخواست‌های BTMO را ندارید." };
  }
  ensureBtmoNetworkState(state, nowMs);
  const net = state.btmoNetwork;
  const req = net.requests.find((r) => r && r.id === requestId);
  if (!req) {
    return { ok: false, status: 404, code: "NOT_FOUND", message: "درخواست یافت نشد." };
  }
  const cleanStatus = String(status || "").trim().toUpperCase();
  if (!BTMO_REQUEST_STATUSES.includes(cleanStatus)) {
    return { ok: false, status: 400, code: "INVALID_STATUS", message: "وضعیت انتخاب‌شده معتبر نیست." };
  }

  const prevStatus = String(req.status || "NEW").toUpperCase();
  // Prevent double-approval or double-extension by repeated clicks
  if ((prevStatus === "APPROVED" || prevStatus === "REJECTED") && cleanStatus === prevStatus) {
    return { ok: false, status: 409, code: "ALREADY_PROCESSED", message: "این درخواست قبلاً بررسی و نهایی شده است." };
  }

  const actorName = String(admin.displayName || admin.username || "کارشناس BTMO").slice(0, 120);
  const actorRole = String(admin.role || "Admin").slice(0, 60);
  const cleanNote = String(note || "").trim().slice(0, 1000);

  req.status = cleanStatus;
  if (cleanNote) req.adminNote = cleanNote;
  req.reviewerName = actorName;
  req.reviewerRole = actorRole;
  req.reviewedAtMs = nowMs;
  req.updatedAtMs = nowMs;
  req.reviewHistory = Array.isArray(req.reviewHistory) ? req.reviewHistory : [];
  req.reviewHistory.unshift({
    id: `btmo_rh_${crypto.randomBytes(4).toString("hex")}`,
    previousStatus: prevStatus,
    status: cleanStatus,
    reviewerName: actorName,
    reviewerRole: actorRole,
    note: cleanNote || `تغییر وضعیت به ${cleanStatus}`,
    timestampMs: nowMs,
  });

  // Also keep legacy state.requests in sync if mirrored
  if (req.legacyRequestId && Array.isArray(state.requests)) {
    const legacy = state.requests.find((x) => x.id === req.legacyRequestId);
    if (legacy) {
      legacy.status = cleanStatus;
      if (cleanNote) legacy.adminNote = cleanNote;
    }
  }

  let updatedSub = null;
  if (cleanStatus === "APPROVED" && (req.serviceType === "JOIN" || req.serviceType === "RENEW")) {
    // Ensure entity record exists for JOIN
    let entityId = "";
    let entityTitle = "";
    if (req.trackType === "ACADEMY") {
      let center = (req.centerId ? net.centers.find((c) => c.id === req.centerId && !c.deleted) : null) ||
        net.centers.find((c) => !c.deleted && c.name === req.centerName) || null;
      if (!center && req.serviceType === "JOIN") {
        const maxSort = net.centers.reduce((acc, c) => Math.max(acc, Number(c?.sortOrder || 0)), 0);
        center = {
          id: `btmo_center_${crypto.randomBytes(5).toString("hex")}`,
          name: req.centerName || req.applicantName || "آموزشگاه جدید",
          city: req.city || "کرمانشاه",
          address: req.address || "",
          phone: req.phone || "",
          managerName: req.applicantName || "",
          description: req.details || "",
          certNote: "",
          noteIsDiploma: false,
          logoUrl: "",
          membershipStatus: "ACTIVE",
          subscriptionId: "",
          hidden: false,
          deleted: false,
          deletedAtMs: 0,
          deletedBy: "",
          sortOrder: maxSort + 1,
          createdAtMs: nowMs,
          updatedAtMs: nowMs,
          updatedBy: actorName,
        };
        net.centers.push(center);
      }
      if (center) {
        center.membershipStatus = "ACTIVE";
        center.updatedAtMs = nowMs;
        entityId = center.id;
        entityTitle = center.name;
      } else {
        entityTitle = req.centerName || req.applicantName || "آموزشگاه";
      }
    } else {
      let ind = net.individuals.find((m) => !m.deleted && ((req.userId && m.userId === req.userId) || m.phone === req.phone)) || null;
      if (!ind && req.serviceType === "JOIN") {
        const full = `${req.firstName} ${req.lastName}`.trim() || req.applicantName || "عضو فردی";
        ind = {
          id: `btmo_ind_${crypto.randomBytes(5).toString("hex")}`,
          userId: req.userId || "",
          firstName: req.firstName || full,
          lastName: req.lastName || "",
          fullName: full,
          phone: req.phone || "",
          roleTitle: req.roleTitle || "",
          instrumentOrField: req.instrumentOrField || "",
          city: req.city || "کرمانشاه",
          notes: req.details || "",
          active: true,
          hidden: false,
          deleted: false,
          deleteRequested: false,
          deleteRequestReason: "",
          deleteRequestedAtMs: 0,
          subscriptionId: "",
          createdAtMs: nowMs,
          updatedAtMs: nowMs,
          updatedBy: actorName,
        };
        net.individuals.unshift(ind);
      }
      if (ind) {
        ind.active = true;
        ind.updatedAtMs = nowMs;
        entityId = ind.id;
        entityTitle = ind.fullName;
      } else {
        entityTitle = `${req.firstName} ${req.lastName}`.trim() || req.applicantName || "عضو فردی";
      }
    }

    let sub = (req.subscriptionId ? net.subscriptions.find((s) => s.id === req.subscriptionId) : null) ||
      net.subscriptions.find((s) => s.userId === req.userId && s.trackType === req.trackType) || null;
    if (!sub) {
      sub = {
        id: `btmo_sub_${crypto.randomBytes(6).toString("hex")}`,
        trackType: req.trackType,
        entityId,
        userId: req.userId,
        entityTitle,
        phone: req.phone,
        status: "PENDING_APPROVAL",
        startAtMs: 0,
        endAtMs: 0,
        renewalCount: 0,
        renewalHistory: [],
        deactivationReason: "",
        lastRequestId: req.id,
        createdAtMs: nowMs,
        updatedAtMs: nowMs,
        updatedBy: actorName,
      };
      net.subscriptions.unshift(sub);
    }

    const subViewBefore = computeBtmoSubscriptionView(sub, nowMs);
    const prevSubStatus = subViewBefore.status;
    const prevEndMs = Number(sub.endAtMs || 0);
    const hasRemaining = prevSubStatus === "ACTIVE" && prevEndMs > nowMs;

    if (req.serviceType === "JOIN" && !hasRemaining) {
      sub.startAtMs = nowMs;
      sub.endAtMs = nowMs + THIRTY_DAYS_MS;
      sub.status = "ACTIVE";
    } else {
      // RENEW (or approving JOIN when active sub already exists): preserve remaining days!
      sub.startAtMs = hasRemaining ? (Number(sub.startAtMs || 0) || nowMs) : nowMs;
      sub.endAtMs = hasRemaining ? prevEndMs + THIRTY_DAYS_MS : nowMs + THIRTY_DAYS_MS;
      sub.status = "ACTIVE";
      sub.renewalCount = Number(sub.renewalCount || 0) + 1;
    }
    sub.entityId = entityId || sub.entityId;
    sub.entityTitle = entityTitle || sub.entityTitle;
    sub.lastRequestId = req.id;
    sub.updatedAtMs = nowMs;
    sub.updatedBy = actorName;
    req.subscriptionId = sub.id;

    if (req.trackType === "ACADEMY" && entityId) {
      const center = net.centers.find((c) => c.id === entityId);
      if (center) center.subscriptionId = sub.id;
    } else if (req.trackType === "INDIVIDUAL" && entityId) {
      const ind = net.individuals.find((m) => m.id === entityId);
      if (ind) ind.subscriptionId = sub.id;
    }

    sub.renewalHistory = Array.isArray(sub.renewalHistory) ? sub.renewalHistory : [];
    sub.renewalHistory.unshift({
      id: `btmo_subh_${crypto.randomBytes(4).toString("hex")}`,
      action: req.serviceType === "RENEW" ? "RENEWED_30D" : "ACTIVATED_30D",
      actorUsername: actorName,
      actorRole,
      previousStatus: prevSubStatus,
      newStatus: "ACTIVE",
      previousEndAtMs: prevEndMs,
      newEndAtMs: sub.endAtMs,
      preservedRemainingDays: hasRemaining,
      addedDays: 30,
      reason: cleanNote || (req.serviceType === "RENEW" ? "تأیید تمدید ۳۰ روزه" : "تأیید درخواست عضویت و فعال‌سازی اشتراک ۳۰ روزه"),
      timestampMs: nowMs,
    });

    updatedSub = computeBtmoSubscriptionView(sub, nowMs);

    if (req.serviceType === "JOIN") {
      emitBtmoNotification(state, {
        userId: req.userId,
        title: "تأیید عضویت و فعال‌سازی اشتراک BTMO",
        body: `درخواست عضویت «${sub.entityTitle}» توسط کارشناس BTMO تأیید شد و اشتراک ۳۰ روزه شما فعال گردید.`,
        dedupKey: `btmo_approved_${req.id}`,
        nowMs,
        pushNotification,
      });
    } else {
      emitBtmoNotification(state, {
        userId: req.userId,
        title: "تمدید اشتراک ۳۰ روزه BTMO",
        body: hasRemaining
          ? `تمدید اشتراک «${sub.entityTitle}» تأیید شد؛ ۳۰ روز جدید به اعتبار باقی‌مانده شما اضافه شد (مجموع اعتبار: ${updatedSub.daysRemaining} روز).`
          : `تمدید اشتراک ۳۰ روزه «${sub.entityTitle}» از هم‌اکنون فعال شد.`,
        dedupKey: `btmo_renewed_${req.id}`,
        nowMs,
        pushNotification,
      });
    }
  } else if (cleanStatus === "REJECTED") {
    emitBtmoNotification(state, {
      userId: req.userId,
      title: "نتیجه بررسی درخواست BTMO",
      body: cleanNote
        ? `درخواست شما در BTMO رد شد. توضیح کارشناس: ${cleanNote}`
        : "متأسفانه درخواست شما در BTMO تأیید نشد.",
      dedupKey: `btmo_rejected_${req.id}_${nowMs}`,
      nowMs,
      pushNotification,
    });
  } else if (cleanStatus === "IN_REVIEW" || (cleanStatus === "APPROVED" && req.serviceType === "CONSULTATION")) {
    emitBtmoNotification(state, {
      userId: req.userId,
      title: cleanStatus === "IN_REVIEW" ? "درخواست BTMO در حال بررسی" : "رسیدگی به درخواست مشاوره BTMO",
      body: cleanStatus === "IN_REVIEW"
        ? "درخواست شما در BTMO توسط کارشناس در دست بررسی قرار گرفت."
        : (cleanNote ? `درخواست مشاوره شما تأیید/بررسی شد: ${cleanNote}` : "درخواست مشاوره شما توسط کارشناس BTMO بررسی و تأیید شد."),
      dedupKey: `btmo_status_${req.id}_${cleanStatus}_${nowMs}`,
      nowMs,
      pushNotification,
    });
  }

  appendBtmoAudit(state, {
    action: `REQUEST_${cleanStatus}`,
    actorUsername: admin.username,
    actorRole,
    previousStatus: prevStatus,
    newStatus: cleanStatus,
    previousEndAtMs: updatedSub ? updatedSub.startAtMs : 0,
    newEndAtMs: updatedSub ? updatedSub.endAtMs : 0,
    reason: cleanNote || `بررسی درخواست ${req.id} (${req.trackType}/${req.serviceType})`,
    timestampMs: nowMs,
  });

  let syncResult = null;
  let membershipGate = null;
  if (req.userId && (
    (cleanStatus === "APPROVED" && (req.serviceType === "JOIN" || req.serviceType === "RENEW")) ||
    (cleanStatus === "REJECTED" && req.serviceType === "JOIN")
  )) {
    membershipGate = resolveUserBtmoMembershipGate(state, req.userId, nowMs);
    syncResult = syncBtmoMembershipToMokUser(state, {
      userId: req.userId,
      applicationId: req.id,
      membershipId: membershipGate.membershipId || updatedSub?.entityId || updatedSub?.id || "",
      trackType: req.trackType,
      membershipStatus: membershipGate.status,
      membershipRole: membershipGate.membershipRole || req.roleTitle || "",
      approvedAtMs: membershipGate.approvedAtMs || (cleanStatus === "APPROVED" ? nowMs : 0),
      expiresAtMs: membershipGate.expiresAtMs || updatedSub?.endAtMs || 0,
      rejectionReason: cleanStatus === "REJECTED" ? cleanNote : "",
      deactivationReason: membershipGate.deactivationReason || "",
      verifiedProfile: membershipGate.verifiedProfile,
      operation: `REQUEST_${cleanStatus}_${req.serviceType}`,
      idempotencyKey: `btmo_sync_req:${req.id}:${cleanStatus}:${nowMs}`,
      nowMs,
    });
  }

  return {
    ok: true,
    status: 200,
    data: {
      request: req,
      subscription: updatedSub,
      membershipGate,
      syncLog: syncResult?.syncLog || null,
      serverNowMs: nowMs,
    },
  };
}

export function manageBtmoSubscription(state, {
  admin,
  subscriptionId,
  action,
  reason = "",
  status = "",
  startAtMs = 0,
  endAtMs = 0,
  days = 30,
  nowMs = Date.now(),
  pushNotification = null,
}) {
  ensureBtmoNetworkState(state, nowMs);
  const net = state.btmoNetwork;
  const sub = net.subscriptions.find((s) => s && s.id === subscriptionId);
  if (!sub) {
    return { ok: false, status: 404, code: "NOT_FOUND", message: "رکورد اشتراک یافت نشد." };
  }

  const cleanAction = String(action || "").trim().toUpperCase();
  const actorName = String(admin.displayName || admin.username || "admin").slice(0, 120);
  const actorRole = String(admin.role || "Admin").slice(0, 60);
  const cleanReason = String(reason || "").trim().slice(0, 600);

  if (cleanAction === "CORRECT") {
    if (!hasBtmoSubscriptionAdminPermission(admin)) {
      return {
        ok: false,
        status: 403,
        code: "INSUFFICIENT_PERMISSION",
        message: "اصلاح دستی اشتراک فقط با مجوز مدیریت اصلی مجاز است.",
      };
    }
    if (!cleanReason) {
      return { ok: false, status: 400, code: "REASON_REQUIRED", message: "ثبت دلیل اصلاح اشتراک الزامی است." };
    }
  } else {
    if (!hasBtmoExpertPermission(admin) && !hasBtmoSubscriptionAdminPermission(admin)) {
      return {
        ok: false,
        status: 403,
        code: "INSUFFICIENT_PERMISSION",
        message: "شما مجوز مدیریت اشتراک‌های BTMO را ندارید.",
      };
    }
  }

  const viewBefore = computeBtmoSubscriptionView(sub, nowMs);
  const prevStatus = viewBefore.status;
  const prevEndMs = Number(sub.endAtMs || 0);
  let preserved = false;
  let addedDays = 0;

  if (cleanAction === "ACTIVATE_30D") {
    sub.status = "ACTIVE";
    sub.startAtMs = nowMs;
    sub.endAtMs = nowMs + THIRTY_DAYS_MS;
    sub.deactivationReason = "";
    addedDays = 30;
    emitBtmoNotification(state, {
      userId: sub.userId,
      title: "فعال‌شدن اشتراک ۳۰ روزه BTMO",
      body: `اشتراک ۳۰ روزه «${sub.entityTitle}» توسط مدیریت فعال شد.`,
      dedupKey: `btmo_sub_act_${sub.id}_${nowMs}`,
      nowMs,
      pushNotification,
    });
  } else if (cleanAction === "RENEW_30D") {
    const safeDays = Math.max(1, Math.min(365, Number(days) || 30));
    const durMs = safeDays * DAY_MS;
    const hasRemaining = prevStatus === "ACTIVE" && prevEndMs > nowMs;
    sub.status = "ACTIVE";
    sub.startAtMs = hasRemaining ? (Number(sub.startAtMs || 0) || nowMs) : nowMs;
    sub.endAtMs = hasRemaining ? prevEndMs + durMs : nowMs + durMs;
    sub.deactivationReason = "";
    sub.renewalCount = Number(sub.renewalCount || 0) + 1;
    preserved = hasRemaining;
    addedDays = safeDays;
    const afterView = computeBtmoSubscriptionView(sub, nowMs);
    emitBtmoNotification(state, {
      userId: sub.userId,
      title: "تمدید اشتراک BTMO",
      body: hasRemaining
        ? `اشتراک «${sub.entityTitle}» به مدت ${safeDays} روز تمدید شد (مجموع اعتبار باقی‌مانده: ${afterView.daysRemaining} روز).`
        : `اشتراک ${safeDays} روزه «${sub.entityTitle}» فعال و تمدید شد.`,
      dedupKey: `btmo_sub_ren_${sub.id}_${nowMs}`,
      nowMs,
      pushNotification,
    });
  } else if (cleanAction === "DEACTIVATE") {
    if (!cleanReason) {
      return { ok: false, status: 400, code: "REASON_REQUIRED", message: "برای غیرفعال‌سازی اشتراک، ثبت دلیل الزامی است." };
    }
    sub.status = "DEACTIVATED";
    sub.deactivationReason = cleanReason;
  } else if (cleanAction === "CORRECT") {
    const nextStatus = String(status || prevStatus).trim().toUpperCase();
    if (!BTMO_SUBSCRIPTION_STATUSES.includes(nextStatus)) {
      return { ok: false, status: 400, code: "INVALID_STATUS", message: "وضعیت اشتراک معتبر نیست." };
    }
    sub.status = nextStatus;
    if (Number(startAtMs) > 0) sub.startAtMs = Number(startAtMs);
    if (Number(endAtMs) > 0) sub.endAtMs = Number(endAtMs);
  } else {
    return { ok: false, status: 400, code: "INVALID_ACTION", message: "عملیات اشتراک معتبر نیست." };
  }

  sub.updatedAtMs = nowMs;
  sub.updatedBy = actorName;
  if (sub.trackType === "ACADEMY" && sub.entityId) {
    const c = net.centers.find((x) => x.id === sub.entityId);
    if (c) c.membershipStatus = sub.status;
  } else if (sub.trackType === "INDIVIDUAL" && sub.entityId) {
    const ind = net.individuals.find((x) => x.id === sub.entityId);
    if (ind) ind.active = sub.status === "ACTIVE";
  }

  const histEntry = {
    id: `btmo_subh_${crypto.randomBytes(4).toString("hex")}`,
    action: cleanAction,
    actorUsername: actorName,
    actorRole,
    previousStatus: prevStatus,
    newStatus: sub.status,
    previousEndAtMs: prevEndMs,
    newEndAtMs: sub.endAtMs,
    preservedRemainingDays: preserved,
    addedDays,
    reason: cleanReason || `عملیات ${cleanAction}`,
    timestampMs: nowMs,
  };
  sub.renewalHistory = Array.isArray(sub.renewalHistory) ? sub.renewalHistory : [];
  sub.renewalHistory.unshift(histEntry);

  appendBtmoAudit(state, {
    action: `SUBSCRIPTION_${cleanAction}`,
    actorUsername: admin.username,
    actorRole,
    previousStatus: prevStatus,
    newStatus: sub.status,
    previousEndAtMs: prevEndMs,
    newEndAtMs: sub.endAtMs,
    preservedRemainingDays: preserved,
    addedDays,
    reason: cleanReason || `عملیات ${cleanAction} روی اشتراک ${sub.entityTitle}`,
    timestampMs: nowMs,
  });

  let membershipGate = null;
  let syncResult = null;
  if (sub.userId) {
    membershipGate = resolveUserBtmoMembershipGate(state, sub.userId, nowMs);
    syncResult = syncBtmoMembershipToMokUser(state, {
      userId: sub.userId,
      applicationId: membershipGate.applicationId || sub.lastRequestId || "",
      membershipId: membershipGate.membershipId || sub.entityId || sub.id,
      trackType: sub.trackType,
      membershipStatus: membershipGate.status,
      membershipRole: membershipGate.membershipRole,
      approvedAtMs: membershipGate.approvedAtMs,
      expiresAtMs: sub.endAtMs || 0,
      deactivationReason: cleanAction === "DEACTIVATE" ? cleanReason : (membershipGate.deactivationReason || ""),
      verifiedProfile: membershipGate.verifiedProfile,
      operation: `SUBSCRIPTION_${cleanAction}`,
      idempotencyKey: `btmo_sync_sub:${sub.id}:${cleanAction}:${nowMs}`,
      nowMs,
    });
  }

  return {
    ok: true,
    status: 200,
    data: {
      subscription: computeBtmoSubscriptionView(sub, nowMs),
      historyEntry: histEntry,
      membershipGate,
      syncLog: syncResult?.syncLog || null,
      serverNowMs: nowMs,
    },
  };
}

export function saveBtmoDisplayConfig(state, { admin, displayConfig = {}, nowMs = Date.now() }) {
  if (!hasBtmoCatalogPermission(admin)) {
    return {
      ok: false,
      status: 403,
      code: "INSUFFICIENT_PERMISSION",
      message: "فقط مدیر مجاز دسترسی صفحات/محتوا امکان ویرایش آیکون‌ها و بخش‌های نمایشی BTMO را دارد.",
    };
  }
  ensureBtmoNetworkState(state, nowMs);
  const net = state.btmoNetwork;
  const actor = String(admin.displayName || admin.username || "admin");
  const rawItems = Array.isArray(displayConfig.items) ? displayConfig.items : [];
  if (rawItems.length === 0) {
    return { ok: false, status: 400, code: "EMPTY_DISPLAY_ITEMS", message: "فهرست بخش‌های نمایشی نمی‌تواند خالی باشد." };
  }
  const cleanItems = rawItems
    .filter((x) => x && typeof x === "object" && String(x.id || "").trim() && String(x.title || "").trim())
    .map((x, idx) => ({
      id: String(x.id).trim().slice(0, 80),
      itemKind: ["TRACK", "SERVICE", "CUSTOM_SECTION"].includes(String(x.itemKind || "").toUpperCase())
        ? String(x.itemKind).toUpperCase()
        : "SERVICE",
      trackScope: ["ALL", "ACADEMY", "INDIVIDUAL"].includes(String(x.trackScope || "").toUpperCase())
        ? String(x.trackScope).toUpperCase()
        : "ALL",
      actionKey: String(x.actionKey || "CUSTOM_INFO").trim().toUpperCase().slice(0, 60),
      title: String(x.title).trim().slice(0, 140),
      description: String(x.description || "").trim().slice(0, 600),
      iconKey: String(x.iconKey || "SCHOOL").trim().toUpperCase().slice(0, 40),
      imageUrl: String(x.imageUrl || "").trim().slice(0, 500),
      enabled: x.enabled !== false,
      hidden: Boolean(x.hidden),
      sortOrder: Number.isFinite(Number(x.sortOrder)) ? Number(x.sortOrder) : idx + 1,
      isBuiltIn: Boolean(x.isBuiltIn),
      updatedAtMs: nowMs,
      updatedBy: actor,
    }))
    .sort((a, b) => a.sortOrder - b.sortOrder);

  net.displayConfig = {
    items: cleanItems,
    updatedAtMs: nowMs,
    updatedBy: actor,
  };

  appendBtmoAudit(state, {
    action: "DISPLAY_CONFIG_UPDATED",
    actorUsername: admin.username,
    actorRole: admin.role,
    reason: `به‌روزرسانی آیکون‌ها و بخش‌های نمایشی BTMO (${cleanItems.length} بخش)`,
    timestampMs: nowMs,
  });

  return { ok: true, status: 200, data: net.displayConfig };
}

export function deleteBtmoDisplayItem(state, { admin, itemId, confirmDelete = false, nowMs = Date.now() }) {
  if (!hasBtmoCatalogPermission(admin)) {
    return { ok: false, status: 403, code: "INSUFFICIENT_PERMISSION", message: "مجوز حذف بخش نمایشی BTMO را ندارید." };
  }
  if (!confirmDelete) {
    return { ok: false, status: 400, code: "CONFIRMATION_REQUIRED", message: "تأیید مجدد مدیریت برای حذف بخش الزامی است." };
  }
  ensureBtmoNetworkState(state, nowMs);
  const net = state.btmoNetwork;
  const items = net.displayConfig?.items || [];
  const target = items.find((i) => i && i.id === itemId);
  if (!target) {
    return { ok: false, status: 404, code: "NOT_FOUND", message: "بخش نمایشی یافت نشد." };
  }
  net.displayConfig.items = items.filter((i) => i.id !== itemId);
  net.displayConfig.updatedAtMs = nowMs;
  net.displayConfig.updatedBy = admin.username || "";

  appendBtmoAudit(state, {
    action: "DISPLAY_ITEM_DELETED",
    actorUsername: admin.username,
    actorRole: admin.role,
    reason: `حذف بخش نمایشی «${target.title}» با حفظ تمام درخواست‌های ثبت‌شده`,
    timestampMs: nowMs,
  });
  return { ok: true, status: 200, data: net.displayConfig };
}
