import crypto from "node:crypto";

export const THIRTY_DAYS_MS = 30 * 24 * 60 * 60 * 1000;
export const FIVE_DAYS_MS = 5 * 24 * 60 * 60 * 1000;
export const DAY_MS = 24 * 60 * 60 * 1000;
const TEHRAN_OFFSET_MS = (3 * 60 + 30) * 60 * 1000;

export const SUBSCRIPTION_EXPIRY_WARNING_TITLE = "هشدار پایان اعتبار اشتراک";
export const SUBSCRIPTION_EXPIRY_WARNING_TEXT =
  "اعتبار اشتراک شما در حال پایان است. برای تمدید اشتراک خود با کارشناس تماس بگیرید یا تیکت پشتیبانی ثبت کنید.";

export const MEMBERSHIP_TIERS = Object.freeze({
  OPEN_FREE: "OPEN_FREE",
  PERMANENT: "PERMANENT",
  SUBSCRIPTION_30D: "SUBSCRIPTION_30D",
  SUB_AND_APPROVAL: "SUB_AND_APPROVAL",
});

export const MEMBERSHIP_STATUSES = Object.freeze([
  "PENDING",
  "ACTIVE",
  "REJECTED",
  "EXPIRED",
  "DEACTIVATED",
]);

export const MEMBERSHIP_ADMIN_ACTIONS = Object.freeze([
  "APPROVE",
  "REJECT",
  "ACTIVATE_PERMANENT",
  "ACTIVATE_30D",
  "RENEW_30D",
  "DEACTIVATE",
]);

/**
 * Canonical single-source-of-truth access catalog for MOK Platform.
 * Covers all 4 requested tiers plus the 3 Music Clinic expert-review requests.
 */
export const MEMBERSHIP_ACCESS_CATALOG = Object.freeze([
  // 1. Open / Free (no membership needed — guest & ordinary account)
  { key: "GENERAL_CLUB", titleFa: "باشگاه عمومی", tier: MEMBERSHIP_TIERS.OPEN_FREE, categoryFa: "بخش آزاد", requiresApproval: false, requiresSubscription: false, clinicRequest: false },
  { key: "BARG_RIZAN", titleFa: "برگ‌ریزان", tier: MEMBERSHIP_TIERS.OPEN_FREE, categoryFa: "بخش آزاد", requiresApproval: false, requiresSubscription: false, clinicRequest: false },
  { key: "STORE", titleFa: "فروشگاه", tier: MEMBERSHIP_TIERS.OPEN_FREE, categoryFa: "بخش آزاد", requiresApproval: false, requiresSubscription: false, clinicRequest: false },
  { key: "HALL", titleFa: "تالار", tier: MEMBERSHIP_TIERS.OPEN_FREE, categoryFa: "بخش آزاد", requiresApproval: false, requiresSubscription: false, clinicRequest: false },
  { key: "EVENTS_OPEN", titleFa: "رویدادها", tier: MEMBERSHIP_TIERS.OPEN_FREE, categoryFa: "بخش آزاد", requiresApproval: false, requiresSubscription: false, clinicRequest: false },
  { key: "WORKSHOP_VIEWER", titleFa: "تماشاگر کارگاه", tier: MEMBERSHIP_TIERS.OPEN_FREE, categoryFa: "رویدادهای آزاد", requiresApproval: false, requiresSubscription: false, clinicRequest: false },
  { key: "CHAIR_VOTER", titleFa: "رأی‌دهنده کرسی آزاداندیشی", tier: MEMBERSHIP_TIERS.OPEN_FREE, categoryFa: "رویدادهای آزاد", requiresApproval: false, requiresSubscription: false, clinicRequest: false },
  { key: "BIBARANDEH_VIEWER", titleFa: "تماشاگر مسابقه بی‌برنده", tier: MEMBERSHIP_TIERS.OPEN_FREE, categoryFa: "رویدادهای آزاد", requiresApproval: false, requiresSubscription: false, clinicRequest: false },
  { key: "PANJEREH_VIEWER", titleFa: "تماشاگر و سازپند رویداد پنجره", tier: MEMBERSHIP_TIERS.OPEN_FREE, categoryFa: "رویدادهای آزاد", requiresApproval: false, requiresSubscription: false, clinicRequest: false },
  { key: "MUSIC_NIGHTS_VIEWER", titleFa: "تماشاگر شب‌های موسیقی", tier: MEMBERSHIP_TIERS.OPEN_FREE, categoryFa: "رویدادهای آزاد", requiresApproval: false, requiresSubscription: false, clinicRequest: false },

  // 2. Permanent membership (no 30-day subscription)
  { key: "EVENTS_PERMANENT", titleFa: "عضویت دائمی رویدادها", tier: MEMBERSHIP_TIERS.PERMANENT, categoryFa: "عضویت دائمی", requiresApproval: false, requiresSubscription: false, clinicRequest: false },
  { key: "ORGANIZATION_MEMBER", titleFa: "اعضای تشکل‌ها", tier: MEMBERSHIP_TIERS.PERMANENT, categoryFa: "عضویت دائمی", requiresApproval: false, requiresSubscription: false, clinicRequest: false },
  { key: "SPECIALIZED_CLUB_MEMBER", titleFa: "باشگاه‌های تخصصی", tier: MEMBERSHIP_TIERS.PERMANENT, categoryFa: "عضویت دائمی", requiresApproval: false, requiresSubscription: false, clinicRequest: false },
  { key: "BASES_AND_ATLAS", titleFa: "پایگاه‌ها و اطلس‌ها", tier: MEMBERSHIP_TIERS.PERMANENT, categoryFa: "عضویت دائمی", requiresApproval: false, requiresSubscription: false, clinicRequest: false },
  { key: "MUSIC_SERVICE_CENTERS", titleFa: "مراکز خدمات موسیقی", tier: MEMBERSHIP_TIERS.PERMANENT, categoryFa: "عضویت دائمی", requiresApproval: false, requiresSubscription: false, clinicRequest: false },
  { key: "WORKSHOP_ATTENDEE_REVIEW", titleFa: "تماشای کارگاه", tier: MEMBERSHIP_TIERS.PERMANENT, categoryFa: "عضویت دائمی (نیازمند تأیید کارشناس)", requiresApproval: true, requiresSubscription: false, clinicRequest: false },
  { key: "CHAIR_SPEAKER_PERMANENT", titleFa: "سخنران و محقق کرسی آزاداندیشی (دائمی)", tier: MEMBERSHIP_TIERS.PERMANENT, categoryFa: "عضویت دائمی (نیازمند تأیید کارشناس)", requiresApproval: true, requiresSubscription: false, clinicRequest: false },
  { key: "MUSIC_NIGHTS_PERFORMER", titleFa: "اجراکننده شب‌های موسیقی", tier: MEMBERSHIP_TIERS.PERMANENT, categoryFa: "عضویت دائمی (نیازمند تأیید کارشناس)", requiresApproval: true, requiresSubscription: false, clinicRequest: true, clinicLabelFa: "درخواست اجراکننده شب‌های موسیقی" },

  // 3. 30-day Subscription memberships
  { key: "ENSEMBLE_SUBSCRIPTION", titleFa: "عضویت در گروه‌نوازی", tier: MEMBERSHIP_TIERS.SUBSCRIPTION_30D, categoryFa: "اشتراک ۳۰ روزه (نیازمند تأیید کارشناس)", requiresApproval: true, requiresSubscription: true, clinicRequest: false },
  { key: "BTMO_SUBSCRIPTION", titleFa: "عضویت BTMO", tier: MEMBERSHIP_TIERS.SUBSCRIPTION_30D, categoryFa: "اشتراک ۳۰ روزه", requiresApproval: false, requiresSubscription: true, clinicRequest: true, clinicLabelFa: "درخواست و ثبت‌نام در BTMO" },
  { key: "GOLDEN_ANGELS_PORTAL", titleFa: "پورتال سفیران گلدن آنجلز", tier: MEMBERSHIP_TIERS.SUBSCRIPTION_30D, categoryFa: "اشتراک ۳۰ روزه", requiresApproval: false, requiresSubscription: true, clinicRequest: false },

  // 4. 30-day Subscription + Expert Approval required
  { key: "BIBARANDEH_PERFORMER", titleFa: "اجراکننده مسابقه بی‌برنده", tier: MEMBERSHIP_TIERS.SUB_AND_APPROVAL, categoryFa: "اشتراک ۳۰ روزه + تأیید کارشناس", requiresApproval: true, requiresSubscription: true, clinicRequest: false },
  { key: "PANJEREH_PERFORMER", titleFa: "اجراکننده رویداد پنجره", tier: MEMBERSHIP_TIERS.SUB_AND_APPROVAL, categoryFa: "اشتراک ۳۰ روزه + تأیید کارشناس", requiresApproval: true, requiresSubscription: true, clinicRequest: false },
  { key: "CLUB_MEMBER", titleFa: "عضویت در کلوب", tier: MEMBERSHIP_TIERS.SUB_AND_APPROVAL, categoryFa: "اشتراک ۳۰ روزه + تأیید کارشناس", requiresApproval: true, requiresSubscription: true, clinicRequest: false },
  { key: "HOUSE_MEMBER", titleFa: "عضویت در خانه یا سرای نوازنده‌ها", tier: MEMBERSHIP_TIERS.SUB_AND_APPROVAL, categoryFa: "اشتراک ۳۰ روزه + تأیید کارشناس", requiresApproval: true, requiresSubscription: true, clinicRequest: false },
  { key: "CHAIR_SPEAKER", titleFa: "سخنران و محقق کرسی آزاداندیشی", tier: MEMBERSHIP_TIERS.SUB_AND_APPROVAL, categoryFa: "اشتراک ۳۰ روزه + تأیید کارشناس", requiresApproval: true, requiresSubscription: true, clinicRequest: true, clinicLabelFa: "درخواست سخنران و محقق کرسی آزاداندیشی" },
]);

const CATALOG_MAP = new Map(MEMBERSHIP_ACCESS_CATALOG.map((item) => [item.key, item]));

export const CLINIC_KEY_ALIASES = Object.freeze({
  CLINIC_BTMO_REGISTRATION: "BTMO_SUBSCRIPTION",
  CLINIC_CHAIR_SPEAKER: "CHAIR_SPEAKER",
  CLINIC_MUSIC_NIGHTS_PERFORMER: "MUSIC_NIGHTS_PERFORMER",
});

export function normalizeEntitlementKey(raw) {
  const upper = String(raw || "").trim().toUpperCase();
  if (!upper) return "";
  return CLINIC_KEY_ALIASES[upper] || upper;
}

export function getMembershipCatalogEntry(rawKey) {
  const key = normalizeEntitlementKey(rawKey);
  return CATALOG_MAP.get(key) || null;
}

export function ensureUnifiedMembershipState(state) {
  if (!state || typeof state !== "object") return;
  if (!Array.isArray(state.unifiedMembershipRequests)) {
    state.unifiedMembershipRequests = [];
  }
  if (!Array.isArray(state.unifiedMembershipAuditLogs)) {
    state.unifiedMembershipAuditLogs = [];
  }
}

export function toTehranDateKey(epochMs) {
  const d = new Date(epochMs + TEHRAN_OFFSET_MS);
  const yyyy = d.getUTCFullYear();
  const mm = String(d.getUTCMonth() + 1).padStart(2, "0");
  const dd = String(d.getUTCDate()).padStart(2, "0");
  return `${yyyy}-${mm}-${dd}`;
}

export function computeSubscriptionCountdown(record, nowMs = Date.now()) {
  if (!record) {
    return {
      isSubscription: false,
      status: "NONE",
      startAt: "",
      startAtMs: 0,
      endAt: "",
      endAtMs: 0,
      remainingMs: 0,
      daysRemaining: 0,
      hoursRemaining: 0,
      isExpiringSoon: false,
      isExpired: false,
      countdownLabelFa: "",
    };
  }
  const entry = getMembershipCatalogEntry(record.entitlementKey);
  const isSubscription = Boolean(record.requiresSubscription ?? entry?.requiresSubscription ?? false);
  const startAtMs = Number(record.startAtMs || 0) || 0;
  const endAtMs = Number(record.endAtMs || 0) || 0;
  let status = String(record.status || "PENDING").toUpperCase();

  if (isSubscription && status === "ACTIVE" && endAtMs > 0 && nowMs >= endAtMs) {
    status = "EXPIRED";
  }

  const remainingMs = isSubscription && endAtMs > nowMs ? endAtMs - nowMs : 0;
  const daysRemaining = isSubscription && remainingMs > 0 ? Math.floor(remainingMs / DAY_MS) : 0;
  const hoursRemaining = isSubscription && remainingMs > 0 ? Math.floor((remainingMs % DAY_MS) / (60 * 60 * 1000)) : 0;
  const displayDaysCeil = isSubscription && remainingMs > 0 ? Math.ceil(remainingMs / DAY_MS) : 0;
  const isExpiringSoon = isSubscription && status === "ACTIVE" && remainingMs > 0 && remainingMs <= FIVE_DAYS_MS;
  const isExpired = isSubscription && (status === "EXPIRED" || (endAtMs > 0 && nowMs >= endAtMs));

  let countdownLabelFa = "";
  if (isSubscription) {
    if (status === "ACTIVE" && remainingMs > 0) {
      countdownLabelFa = daysRemaining > 0
        ? `${daysRemaining} روز و ${hoursRemaining} ساعت مانده`
        : `${Math.max(1, hoursRemaining)} ساعت مانده`;
    } else if (isExpired) {
      countdownLabelFa = "منقضی‌شده";
    }
  } else if (status === "ACTIVE") {
    countdownLabelFa = "عضویت دائمی فعال";
  }

  return {
    isSubscription,
    status,
    startAt: startAtMs > 0 ? new Date(startAtMs).toISOString() : "",
    startAtMs,
    endAt: endAtMs > 0 ? new Date(endAtMs).toISOString() : "",
    endAtMs,
    remainingMs,
    daysRemaining: displayDaysCeil,
    fullDaysRemaining: daysRemaining,
    hoursRemaining,
    isExpiringSoon,
    isExpired,
    countdownLabelFa,
  };
}

function appendAudit(state, {
  recordId = "",
  userId = "",
  entitlementKey = "",
  action = "",
  previousStatus = "",
  newStatus = "",
  actorUsername = "",
  actorRole = "",
  note = "",
  metadata = null,
  nowMs = Date.now(),
}) {
  ensureUnifiedMembershipState(state);
  const entry = {
    id: `um_audit_${crypto.randomBytes(6).toString("hex")}`,
    recordId: String(recordId || ""),
    userId: String(userId || ""),
    entitlementKey: String(entitlementKey || ""),
    action: String(action || "").toUpperCase(),
    previousStatus: String(previousStatus || ""),
    newStatus: String(newStatus || ""),
    actorUsername: String(actorUsername || "system").slice(0, 120),
    actorRole: String(actorRole || "SYSTEM").slice(0, 60),
    note: String(note || "").trim().slice(0, 1000),
    ...(metadata && typeof metadata === "object" ? { metadata } : {}),
    createdAt: new Date(nowMs).toISOString(),
    createdAtMs: nowMs,
  };
  state.unifiedMembershipAuditLogs.unshift(entry);
  if (state.unifiedMembershipAuditLogs.length > 5000) {
    state.unifiedMembershipAuditLogs = state.unifiedMembershipAuditLogs.slice(0, 5000);
  }
  return entry;
}

export function formatUnifiedMembershipRecord(record, userMap = null, nowMs = Date.now()) {
  if (!record) return null;
  const entry = getMembershipCatalogEntry(record.entitlementKey);
  const user = userMap?.get?.(record.userId) || null;
  const cd = computeSubscriptionCountdown(record, nowMs);

  return {
    id: record.id,
    userId: record.userId,
    userName: record.userName || user?.fullName || user?.full_name || "",
    userPhone: record.userPhone || user?.phone || "",
    entitlementKey: record.entitlementKey,
    entitlementTitleFa: record.entitlementTitleFa || entry?.titleFa || record.entitlementKey,
    tier: record.tier || entry?.tier || MEMBERSHIP_TIERS.PERMANENT,
    categoryFa: entry?.categoryFa || "",
    requiresApproval: Boolean(record.requiresApproval ?? entry?.requiresApproval ?? false),
    requiresSubscription: cd.isSubscription,
    source: record.source || "APP",
    isClinicRequest: Boolean(record.isClinicRequest || record.source === "MUSIC_CLINIC"),
    targetRef: record.targetRef || "",
    requestNote: record.requestNote || "",
    adminNote: record.adminNote || "",
    status: cd.status,
    rawStatus: record.status,
    hasAccess: cd.status === "ACTIVE",
    startAt: cd.startAt,
    startAtMs: cd.startAtMs,
    endAt: cd.endAt,
    endAtMs: cd.endAtMs,
    remainingMs: cd.remainingMs,
    daysRemaining: cd.daysRemaining,
    fullDaysRemaining: cd.fullDaysRemaining,
    hoursRemaining: cd.hoursRemaining,
    isExpiringSoon: cd.isExpiringSoon,
    isExpired: cd.isExpired,
    countdownLabelFa: cd.countdownLabelFa,
    renewalCount: Number(record.renewalCount || 0),
    renewalHistory: Array.isArray(record.renewalHistory) ? record.renewalHistory : [],
    approvedBy: record.approvedBy || "",
    approvedAt: record.approvedAt || "",
    reviewedBy: record.reviewedBy || "",
    reviewedAt: record.reviewedAt || "",
    lastRenewedBy: record.lastRenewedBy || "",
    lastRenewedAt: record.lastRenewedAt || "",
    ...(record.applicantProfileSnapshot ? { applicantProfileSnapshot: record.applicantProfileSnapshot } : {}),
    createdAt: record.createdAt || "",
    createdAtMs: Number(record.createdAtMs || 0),
    updatedAt: record.updatedAt || "",
    updatedAtMs: Number(record.updatedAtMs || 0),
  };
}

export function createUnifiedMembershipRequest(state, {
  user,
  entitlementKey,
  source = "APP",
  note = "",
  targetRef = "",
  applicantProfileSnapshot = null,
  nowMs = Date.now(),
}) {
  ensureUnifiedMembershipState(state);
  if (!user || !user.userId) {
    return { ok: false, status: 401, code: "UNAUTHORIZED", message: "لطفاً ابتدا وارد حساب کاربری خود شوید." };
  }
  const entry = getMembershipCatalogEntry(entitlementKey);
  if (!entry) {
    return { ok: false, status: 400, code: "INVALID_ENTITLEMENT", message: "نوع عضویت یا دسترسی انتخاب‌شده معتبر نیست." };
  }
  if (entry.tier === MEMBERSHIP_TIERS.OPEN_FREE) {
    return { ok: false, status: 400, code: "NO_MEMBERSHIP_REQUIRED", message: "این بخش آزاد است و نیازی به ثبت درخواست عضویت ندارد." };
  }

  const cleanSource = String(source || "APP").trim().toUpperCase().slice(0, 40);
  const cleanTargetRef = String(targetRef || "").trim().slice(0, 120);
  const cleanNote = String(note || "").trim().slice(0, 1000);
  const userId = String(user.userId).trim();

  // Deduplicate existing PENDING or ACTIVE request for same user + entitlementKey + targetRef
  const existing = state.unifiedMembershipRequests.find((r) => {
    if (!r || r.userId !== userId || r.entitlementKey !== entry.key) return false;
    if (cleanTargetRef && r.targetRef && r.targetRef !== cleanTargetRef) return false;
    const cd = computeSubscriptionCountdown(r, nowMs);
    return cd.status === "PENDING" || cd.status === "ACTIVE";
  });
  if (existing) {
    const cd = computeSubscriptionCountdown(existing, nowMs);
    if (cd.status === "ACTIVE") {
      return {
        ok: false,
        status: 409,
        code: "ALREADY_ACTIVE",
        message: `عضویت شما در «${entry.titleFa}» هم‌اکنون فعال است.`,
        record: formatUnifiedMembershipRecord(existing, null, nowMs),
      };
    }
    return {
      ok: false,
      status: 409,
      code: "DUPLICATE_REQUEST",
      message: `درخواست شما برای «${entry.titleFa}» قبلاً ثبت شده و در انتظار بررسی کارشناس است.`,
      record: formatUnifiedMembershipRecord(existing, null, nowMs),
    };
  }

  const nowIso = new Date(nowMs).toISOString();
  const autoActivate = !entry.requiresApproval && !entry.requiresSubscription;
  const snapshotFullName = String(applicantProfileSnapshot?.fullName || "").trim();
  const snapshotPhone = String(applicantProfileSnapshot?.phone || "").trim();
  const record = {
    id: `um_${crypto.randomBytes(6).toString("hex")}`,
    userId,
    userName: (snapshotFullName || String(user.fullName || user.full_name || "").trim()).slice(0, 120),
    userPhone: (snapshotPhone || String(user.phone || "").trim()).slice(0, 32),
    entitlementKey: entry.key,
    entitlementTitleFa: entry.titleFa,
    tier: entry.tier,
    requiresApproval: entry.requiresApproval,
    requiresSubscription: entry.requiresSubscription,
    source: cleanSource,
    isClinicRequest: cleanSource === "MUSIC_CLINIC",
    targetRef: cleanTargetRef,
    requestNote: cleanNote,
    adminNote: "",
    status: autoActivate ? "ACTIVE" : "PENDING",
    startAt: autoActivate ? nowIso : "",
    startAtMs: autoActivate ? nowMs : 0,
    endAt: "",
    endAtMs: 0,
    renewalCount: 0,
    renewalHistory: [],
    approvedBy: autoActivate ? "system_auto" : "",
    approvedAt: autoActivate ? nowIso : "",
    reviewedBy: "",
    reviewedAt: "",
    lastRenewedBy: "",
    lastRenewedAt: "",
    ...(applicantProfileSnapshot && typeof applicantProfileSnapshot === "object"
      ? { applicantProfileSnapshot }
      : {}),
    createdAt: nowIso,
    createdAtMs: nowMs,
    updatedAt: nowIso,
    updatedAtMs: nowMs,
  };

  state.unifiedMembershipRequests.unshift(record);
  appendAudit(state, {
    recordId: record.id,
    userId,
    entitlementKey: entry.key,
    action: autoActivate ? "AUTO_ACTIVATE_PERMANENT" : "REQUEST_CREATED",
    previousStatus: "NONE",
    newStatus: record.status,
    actorUsername: user.phone || userId,
    actorRole: "USER",
    note: cleanNote || (record.isClinicRequest ? "ثبت درخواست از کلینیک موسیقی" : "ثبت درخواست عضویت"),
    metadata: { source: cleanSource, targetRef: cleanTargetRef },
    nowMs,
  });

  return {
    ok: true,
    status: 201,
    data: formatUnifiedMembershipRecord(record, null, nowMs),
  };
}

export function applyAdminMembershipAction(state, {
  recordId,
  action,
  admin,
  note = "",
  durationDays = 30,
  nowMs = Date.now(),
}) {
  ensureUnifiedMembershipState(state);
  const cleanId = String(recordId || "").trim();
  const cleanAction = String(action || "").trim().toUpperCase();
  if (!MEMBERSHIP_ADMIN_ACTIONS.includes(cleanAction)) {
    return { ok: false, status: 400, code: "INVALID_ACTION", message: "عملیات کارشناسی معتبر نیست." };
  }

  const record = state.unifiedMembershipRequests.find((r) => r && r.id === cleanId);
  if (!record) {
    return { ok: false, status: 404, code: "NOT_FOUND", message: "رکورد عضویت یا درخواست یافت نشد." };
  }

  const entry = getMembershipCatalogEntry(record.entitlementKey);
  const prevCountdown = computeSubscriptionCountdown(record, nowMs);
  const prevStatus = prevCountdown.status;
  const nowIso = new Date(nowMs).toISOString();
  const cleanNote = String(note || "").trim().slice(0, 1000);
  const actorUsername = String(admin?.username || "admin").slice(0, 120);
  const actorRole = String(admin?.role || "Admin").slice(0, 60);
  const safeDays = Math.max(1, Math.min(365, Number(durationDays) || 30));
  const durationMs = safeDays * DAY_MS;

  if (cleanAction === "APPROVE") {
    record.status = "ACTIVE";
    record.approvedBy = actorUsername;
    record.approvedAt = nowIso;
    record.reviewedBy = actorUsername;
    record.reviewedAt = nowIso;
    if (record.requiresSubscription) {
      // Approving a subscription-gated item activates its 30-day counter immediately from server clock
      if (prevStatus === "ACTIVE" && Number(record.endAtMs || 0) > nowMs) {
        // Keep current end date
      } else {
        record.startAtMs = nowMs;
        record.startAt = nowIso;
        record.endAtMs = nowMs + THIRTY_DAYS_MS;
        record.endAt = new Date(record.endAtMs).toISOString();
      }
    } else {
      record.startAtMs = nowMs;
      record.startAt = nowIso;
      record.endAtMs = 0;
      record.endAt = "";
    }
  } else if (cleanAction === "ACTIVATE_PERMANENT") {
    record.status = "ACTIVE";
    record.requiresSubscription = false;
    record.startAtMs = nowMs;
    record.startAt = nowIso;
    record.endAtMs = 0;
    record.endAt = "";
    record.approvedBy = actorUsername;
    record.approvedAt = nowIso;
    record.reviewedBy = actorUsername;
    record.reviewedAt = nowIso;
  } else if (cleanAction === "ACTIVATE_30D") {
    record.status = "ACTIVE";
    record.requiresSubscription = true;
    record.startAtMs = nowMs;
    record.startAt = nowIso;
    record.endAtMs = nowMs + durationMs;
    record.endAt = new Date(record.endAtMs).toISOString();
    record.approvedBy = actorUsername;
    record.approvedAt = nowIso;
    record.reviewedBy = actorUsername;
    record.reviewedAt = nowIso;
  } else if (cleanAction === "RENEW_30D") {
    const hasRemaining = prevStatus === "ACTIVE" && Number(record.endAtMs || 0) > nowMs;
    const prevEndMs = Number(record.endAtMs || 0);
    const newStartMs = hasRemaining ? (Number(record.startAtMs || 0) || nowMs) : nowMs;
    const newEndMs = hasRemaining ? prevEndMs + durationMs : nowMs + durationMs;
    record.status = "ACTIVE";
    record.requiresSubscription = true;
    record.startAtMs = newStartMs;
    record.startAt = new Date(newStartMs).toISOString();
    record.endAtMs = newEndMs;
    record.endAt = new Date(newEndMs).toISOString();
    record.lastRenewedBy = actorUsername;
    record.lastRenewedAt = nowIso;
    record.reviewedBy = actorUsername;
    record.reviewedAt = nowIso;
    record.renewalCount = Number(record.renewalCount || 0) + 1;
    record.renewalHistory = Array.isArray(record.renewalHistory) ? record.renewalHistory : [];
    record.renewalHistory.push({
      id: `uren_${crypto.randomBytes(5).toString("hex")}`,
      renewedBy: actorUsername,
      actorRole,
      renewedAt: nowIso,
      durationDays: safeDays,
      previousEndAt: prevEndMs > 0 ? new Date(prevEndMs).toISOString() : "",
      newEndAt: record.endAt,
      preservedRemainingDays: hasRemaining,
      note: cleanNote || `تمدید ${safeDays} روزه اشتراک`,
    });
  } else if (cleanAction === "REJECT") {
    record.status = "REJECTED";
    record.reviewedBy = actorUsername;
    record.reviewedAt = nowIso;
  } else if (cleanAction === "DEACTIVATE") {
    record.status = "DEACTIVATED";
    record.reviewedBy = actorUsername;
    record.reviewedAt = nowIso;
  }

  if (cleanNote) {
    record.adminNote = cleanNote;
  }
  record.updatedAt = nowIso;
  record.updatedAtMs = nowMs;

  const audit = appendAudit(state, {
    recordId: record.id,
    userId: record.userId,
    entitlementKey: record.entitlementKey,
    action: cleanAction,
    previousStatus: prevStatus,
    newStatus: record.status,
    actorUsername,
    actorRole,
    note: cleanNote || `${cleanAction} روی ${entry?.titleFa || record.entitlementKey}`,
    metadata: {
      startAt: record.startAt,
      endAt: record.endAt,
      durationDays: cleanAction === "ACTIVATE_30D" || cleanAction === "RENEW_30D" ? safeDays : undefined,
    },
    nowMs,
  });

  return {
    ok: true,
    status: 200,
    data: {
      record: formatUnifiedMembershipRecord(record, null, nowMs),
      audit,
    },
  };
}

/**
 * Evaluates server-side access for a user (or guest when userId is empty) on a canonical entitlement key.
 */
export function evaluateUserAccess(state, userId, rawKey, nowMs = Date.now()) {
  const entry = getMembershipCatalogEntry(rawKey);
  if (!entry) {
    return { allowed: false, code: "UNKNOWN_KEY", status: "NONE", reason: "بخش درخواستی نامعتبر است." };
  }
  if (entry.tier === MEMBERSHIP_TIERS.OPEN_FREE) {
    return {
      allowed: true,
      code: "OPEN_FREE",
      tier: entry.tier,
      entitlementKey: entry.key,
      titleFa: entry.titleFa,
      status: "ACTIVE",
      requiresApproval: false,
      requiresSubscription: false,
      reason: "دسترسی آزاد بدون نیاز به عضویت",
    };
  }
  if (!userId) {
    return {
      allowed: false,
      code: "AUTH_REQUIRED",
      tier: entry.tier,
      entitlementKey: entry.key,
      titleFa: entry.titleFa,
      status: "GUEST",
      requiresApproval: entry.requiresApproval,
      requiresSubscription: entry.requiresSubscription,
      reason: "برای دسترسی به این بخش ابتدا وارد حساب کاربری خود شوید.",
    };
  }

  ensureUnifiedMembershipState(state);
  const matching = state.unifiedMembershipRequests
    .filter((r) => r && r.userId === String(userId) && r.entitlementKey === entry.key)
    .sort((a, b) => Number(b.updatedAtMs || b.createdAtMs || 0) - Number(a.updatedAtMs || a.createdAtMs || 0));

  const latest = matching[0] || null;
  if (!latest) {
    return {
      allowed: false,
      code: entry.requiresApproval ? "APPROVAL_REQUIRED" : "SUBSCRIPTION_REQUIRED",
      tier: entry.tier,
      entitlementKey: entry.key,
      titleFa: entry.titleFa,
      status: "NONE",
      requiresApproval: entry.requiresApproval,
      requiresSubscription: entry.requiresSubscription,
      reason: entry.requiresApproval && entry.requiresSubscription
        ? "دسترسی نیازمند اشتراک ۳۰ روزه و تأیید کارشناس است."
        : entry.requiresApproval
          ? "دسترسی نیازمند ثبت درخواست و تأیید کارشناس است."
          : entry.requiresSubscription
            ? "دسترسی نیازمند اشتراک ۳۰ روزه فعال است."
            : "دسترسی نیازمند عضویت دائمی در این بخش است.",
    };
  }

  const cd = computeSubscriptionCountdown(latest, nowMs);
  if (cd.status === "ACTIVE") {
    return {
      allowed: true,
      code: "GRANTED",
      tier: entry.tier,
      entitlementKey: entry.key,
      titleFa: entry.titleFa,
      status: "ACTIVE",
      requiresApproval: entry.requiresApproval,
      requiresSubscription: cd.isSubscription,
      startAt: cd.startAt,
      startAtMs: cd.startAtMs,
      endAt: cd.endAt,
      endAtMs: cd.endAtMs,
      daysRemaining: cd.daysRemaining,
      hoursRemaining: cd.hoursRemaining,
      isExpiringSoon: cd.isExpiringSoon,
      countdownLabelFa: cd.countdownLabelFa,
      reason: "دسترسی فعال است.",
    };
  }

  const reason = cd.status === "PENDING"
    ? "درخواست شما ثبت شده و تا زمان تأیید کارشناس دسترسی غیرفعال است."
    : cd.status === "EXPIRED"
      ? "اعتبار اشتراک ۳۰ روزه شما به پایان رسیده است. لطفاً برای تمدید اقدام کنید."
      : cd.status === "REJECTED"
        ? "درخواست شما توسط کارشناس رد شده است."
        : "دسترسی شما توسط کارشناس غیرفعال شده است.";

  return {
    allowed: false,
    code: cd.status,
    tier: entry.tier,
    entitlementKey: entry.key,
    titleFa: entry.titleFa,
    status: cd.status,
    requiresApproval: entry.requiresApproval,
    requiresSubscription: cd.isSubscription,
    startAt: cd.startAt,
    startAtMs: cd.startAtMs,
    endAt: cd.endAt,
    endAtMs: cd.endAtMs,
    daysRemaining: cd.daysRemaining,
    hoursRemaining: cd.hoursRemaining,
    isExpiringSoon: cd.isExpiringSoon,
    countdownLabelFa: cd.countdownLabelFa,
    reason,
  };
}

/**
 * Runs automatic expiry transitions AND sends one daily renewal reminder notification
 * during the final 5 days of any active 30-day subscription.
 * Strict dedupKey guarantees zero duplicate notifications on the same Tehran calendar day.
 */
export function runMembershipLifecycleSweep(state, { nowMs = Date.now(), pushNotification = null } = {}) {
  ensureUnifiedMembershipState(state);
  state.notifications = Array.isArray(state.notifications) ? state.notifications : [];
  const todayKey = toTehranDateKey(nowMs);
  const nowIso = new Date(nowMs).toISOString();

  let changed = false;
  const newlyExpired = [];
  const warningsSent = [];

  const existingDedupKeys = new Set(
    state.notifications
      .filter((n) => n && !n.isDeleted && n.dedupKey)
      .map((n) => String(n.dedupKey))
  );

  const tryEmitDailyWarning = (recordId, userId, endAtMs, labelFa) => {
    if (!userId || !endAtMs || endAtMs <= nowMs) return;
    if ((endAtMs - nowMs) > FIVE_DAYS_MS) return;
    const dedupKey = `sub_expiry_warn:${recordId}:${todayKey}`;
    if (existingDedupKeys.has(dedupKey)) return;

    const notif = {
      id: `notif_${crypto.randomBytes(6).toString("hex")}`,
      audienceMode: "USER",
      targetUserId: String(userId),
      targetUserIds: [String(userId)],
      targetRole: "",
      targetOrganizationId: "",
      targetSectionType: "",
      targetSectionId: "",
      targetMembershipStatus: "",
      targetSummary: labelFa ? `هشدار تمدید ${labelFa}` : "هشدار تمدید اشتراک",
      title: SUBSCRIPTION_EXPIRY_WARNING_TITLE,
      body: SUBSCRIPTION_EXPIRY_WARNING_TEXT,
      category: "MEMBERSHIP_EXPIRY",
      routeKey: "PROFILE",
      imageUrl: "",
      targetVersionCode: 0,
      targetVersionName: "",
      downloadUrl: "",
      actionLabel: "تمدید / پشتیبانی",
      publishedAt: nowIso,
      status: "PUBLISHED",
      scheduledAt: "",
      dedupKey,
      deliveryStatus: "PUBLISHED",
      deliveredCount: 1,
      failedCount: 0,
      targetedRecipientsCount: 1,
      targetedTokensCount: 0,
      createdBy: "system_subscription_monitor",
      readBy: [],
      isRead: false,
      createdAt: nowIso,
    };

    state.notifications.unshift(notif);
    existingDedupKeys.add(dedupKey);
    warningsSent.push({ recordId, userId, dedupKey, notificationId: notif.id });
    changed = true;
    if (typeof pushNotification === "function") {
      try { pushNotification(notif); } catch { /* ignore push error */ }
    }
  };

  // 1. Unified membership records
  for (const rec of state.unifiedMembershipRequests) {
    if (!rec || !rec.requiresSubscription) continue;
    const endAtMs = Number(rec.endAtMs || 0);
    if (String(rec.status || "").toUpperCase() !== "ACTIVE" || endAtMs <= 0) continue;

    if (nowMs >= endAtMs) {
      rec.status = "EXPIRED";
      rec.updatedAt = nowIso;
      rec.updatedAtMs = nowMs;
      changed = true;
      newlyExpired.push({ recordId: rec.id, userId: rec.userId, entitlementKey: rec.entitlementKey, endAtMs });
      appendAudit(state, {
        recordId: rec.id,
        userId: rec.userId,
        entitlementKey: rec.entitlementKey,
        action: "AUTO_EXPIRE",
        previousStatus: "ACTIVE",
        newStatus: "EXPIRED",
        actorUsername: "system_expiry",
        actorRole: "SYSTEM",
        note: "انقضای خودکار پس از پایان اعتبار ۳۰ روزه",
        nowMs,
      });
    } else if ((endAtMs - nowMs) <= FIVE_DAYS_MS) {
      tryEmitDailyWarning(rec.id, rec.userId, endAtMs, rec.entitlementTitleFa);
    }
  }

  // 2. Also emit daily 5-day reminders for existing legacy sectionMemberships with active 30-day endAtMs
  for (const sm of state.sectionMemberships || []) {
    if (!sm || String(sm.status || "").toUpperCase() !== "ACTIVE") continue;
    const endMs = Number(sm.endAtMs || sm.expiresAtEpochMs || 0);
    const uid = String(sm.userId || sm.user_id || "");
    if (uid && endMs > nowMs && (endMs - nowMs) <= FIVE_DAYS_MS) {
      tryEmitDailyWarning(sm.id, uid, endMs, sm.sectionTitle || "");
    }
  }

  // 3. Also emit daily 5-day reminders for existing mok_space_memberships with active expiresAtEpochMs
  const spaceItems = state.portalConfig?.mok_space_memberships?.items;
  if (Array.isArray(spaceItems)) {
    for (const sp of spaceItems) {
      if (!sp || String(sp.status || "").toUpperCase() !== "ACTIVE") continue;
      const endMs = Number(sp.expiresAtEpochMs || 0);
      const uid = String(sp.userId || "");
      if (uid && endMs > nowMs && (endMs - nowMs) <= FIVE_DAYS_MS) {
        tryEmitDailyWarning(sp.id, uid, endMs, sp.targetTitle || "");
      }
    }
  }

  return { changed, newlyExpired, warningsSent, dateKey: todayKey };
}

export function listUnifiedMembershipsForUser(state, userId, nowMs = Date.now()) {
  ensureUnifiedMembershipState(state);
  const uid = String(userId || "").trim();
  const userRecords = state.unifiedMembershipRequests
    .filter((r) => r && r.userId === uid)
    .map((r) => formatUnifiedMembershipRecord(r, null, nowMs))
    .sort((a, b) => Number(b.updatedAtMs || b.createdAtMs || 0) - Number(a.updatedAtMs || a.createdAtMs || 0));

  const catalogWithAccess = MEMBERSHIP_ACCESS_CATALOG.map((item) => ({
    ...item,
    access: evaluateUserAccess(state, uid, item.key, nowMs),
  }));

  const activeSubscriptions = userRecords.filter((r) => r.requiresSubscription && r.status === "ACTIVE");
  const expiringSoon = activeSubscriptions.filter((r) => r.isExpiringSoon);
  const primarySubscription = activeSubscriptions
    .slice()
    .sort((a, b) => a.endAtMs - b.endAtMs)[0] || null;

  return {
    records: userRecords,
    activeSubscriptions,
    expiringSoon,
    primarySubscription,
    catalog: catalogWithAccess,
    warningText: expiringSoon.length > 0 ? SUBSCRIPTION_EXPIRY_WARNING_TEXT : "",
    serverTimeMs: nowMs,
  };
}

export function listUnifiedMembershipsForAdmin(state, {
  category = "ALL",
  status = "ALL",
  q = "",
  nowMs = Date.now(),
} = {}) {
  ensureUnifiedMembershipState(state);
  const userMap = new Map();
  for (const u of Object.values(state.users || {})) {
    if (u && u.userId) userMap.set(u.userId, u);
  }

  const allRecords = state.unifiedMembershipRequests
    .map((r) => formatUnifiedMembershipRecord(r, userMap, nowMs))
    .filter(Boolean)
    .sort((a, b) => Number(b.updatedAtMs || b.createdAtMs || 0) - Number(a.updatedAtMs || a.createdAtMs || 0));

  const counts = {
    total: allRecords.length,
    pending: allRecords.filter((r) => r.status === "PENDING").length,
    clinicPending: allRecords.filter((r) => r.isClinicRequest && r.status === "PENDING").length,
    clinicTotal: allRecords.filter((r) => r.isClinicRequest).length,
    activePermanent: allRecords.filter((r) => r.status === "ACTIVE" && !r.requiresSubscription).length,
    activeSubscription: allRecords.filter((r) => r.status === "ACTIVE" && r.requiresSubscription).length,
    expiringSoon: allRecords.filter((r) => r.isExpiringSoon).length,
    expired: allRecords.filter((r) => r.status === "EXPIRED").length,
    rejected: allRecords.filter((r) => r.status === "REJECTED").length,
    deactivated: allRecords.filter((r) => r.status === "DEACTIVATED").length,
  };

  const cleanCat = String(category || "ALL").trim().toUpperCase();
  const cleanSt = String(status || "ALL").trim().toUpperCase();
  const cleanQ = String(q || "").trim().toLowerCase();

  const filtered = allRecords.filter((r) => {
    if (cleanCat === "CLINIC_REQUESTS" && !r.isClinicRequest) return false;
    if (cleanCat === "PENDING" && r.status !== "PENDING") return false;
    if (cleanCat === "EXPIRING_SOON" && !r.isExpiringSoon) return false;
    if (cleanCat === "EXPIRED" && r.status !== "EXPIRED") return false;
    if (cleanCat === "PERMANENT" && r.tier !== MEMBERSHIP_TIERS.PERMANENT) return false;
    if (cleanCat === "SUBSCRIPTION_30D" && r.tier !== MEMBERSHIP_TIERS.SUBSCRIPTION_30D) return false;
    if (cleanCat === "SUB_AND_APPROVAL" && r.tier !== MEMBERSHIP_TIERS.SUB_AND_APPROVAL) return false;

    if (cleanSt !== "ALL" && cleanSt !== "" && r.status !== cleanSt) return false;

    if (cleanQ) {
      const hay = `${r.userName} ${r.userPhone} ${r.entitlementTitleFa} ${r.entitlementKey} ${r.requestNote}`.toLowerCase();
      if (!hay.includes(cleanQ)) return false;
    }
    return true;
  });

  // Per-user subscription countdown lookup for Phone Management («مدیریت شماره‌ها»)
  const byUserCountdown = {};
  for (const r of allRecords) {
    if (!r.requiresSubscription) continue;
    const prev = byUserCountdown[r.userId];
    const shouldReplace =
      !prev ||
      (r.status === "ACTIVE" && prev.status !== "ACTIVE") ||
      (r.status === "ACTIVE" && prev.status === "ACTIVE" && r.endAtMs < prev.endAtMs) ||
      (r.status === "EXPIRED" && prev.status !== "ACTIVE" && r.endAtMs > prev.endAtMs);
    if (shouldReplace) {
      byUserCountdown[r.userId] = {
        recordId: r.id,
        entitlementKey: r.entitlementKey,
        entitlementTitleFa: r.entitlementTitleFa,
        status: r.status,
        startAtMs: r.startAtMs,
        endAtMs: r.endAtMs,
        daysRemaining: r.daysRemaining,
        hoursRemaining: r.hoursRemaining,
        isExpiringSoon: r.isExpiringSoon,
        isExpired: r.isExpired,
        countdownLabelFa: r.countdownLabelFa,
      };
    }
  }

  return {
    records: filtered,
    counts,
    byUserCountdown,
    auditLogs: state.unifiedMembershipAuditLogs.slice(0, 100),
    serverTimeMs: nowMs,
  };
}
