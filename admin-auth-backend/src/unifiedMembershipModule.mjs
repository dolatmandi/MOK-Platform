import crypto from "node:crypto";
import { resolveEnsembleHierarchy, getBandHierarchyCatalog } from "./bandHierarchy.mjs";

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

export const REQUEST_KINDS = Object.freeze({
  MEMBERSHIP: "MEMBERSHIP",
  RENEWAL: "RENEWAL",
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
 */
export const MEMBERSHIP_ACCESS_CATALOG = Object.freeze([
  // 1. Open / Free (no membership, login, request, or expert approval needed)
  { key: "GENERAL_CLUB", titleFa: "باشگاه عمومی", tier: MEMBERSHIP_TIERS.OPEN_FREE, categoryFa: "بخش آزاد", requiresApproval: false, requiresSubscription: false, clinicRequest: false, guestAccessible: true },
  { key: "BARG_RIZAN", titleFa: "برگ‌ریزان", tier: MEMBERSHIP_TIERS.OPEN_FREE, categoryFa: "بخش آزاد", requiresApproval: false, requiresSubscription: false, clinicRequest: false, guestAccessible: true },
  { key: "STORE", titleFa: "نمایشگاه موسیقی", tier: MEMBERSHIP_TIERS.OPEN_FREE, categoryFa: "بخش آزاد", requiresApproval: false, requiresSubscription: false, clinicRequest: false, guestAccessible: true },
  { key: "HALL", titleFa: "تالار", tier: MEMBERSHIP_TIERS.OPEN_FREE, categoryFa: "بخش آزاد", requiresApproval: false, requiresSubscription: false, clinicRequest: false, guestAccessible: true },
  { key: "EVENTS_OPEN", titleFa: "رویدادها", tier: MEMBERSHIP_TIERS.OPEN_FREE, categoryFa: "بخش آزاد", requiresApproval: false, requiresSubscription: false, clinicRequest: false, guestAccessible: true },
  { key: "WORKSHOP_VIEWER", titleFa: "تماشاگر کارگاه عمومی", tier: MEMBERSHIP_TIERS.OPEN_FREE, categoryFa: "رویدادهای آزاد", requiresApproval: false, requiresSubscription: false, clinicRequest: false, guestAccessible: true },
  { key: "CHAIR_VOTER", titleFa: "تماشاگر کرسی آزاداندیشی", tier: MEMBERSHIP_TIERS.OPEN_FREE, categoryFa: "رویدادهای آزاد", requiresApproval: false, requiresSubscription: false, clinicRequest: false, guestAccessible: true },
  { key: "BIBARANDEH_VIEWER", titleFa: "تماشاگر مسابقه بی‌برنده", tier: MEMBERSHIP_TIERS.OPEN_FREE, categoryFa: "رویدادهای آزاد", requiresApproval: false, requiresSubscription: false, clinicRequest: false, guestAccessible: true },
  { key: "PANJEREH_VIEWER", titleFa: "تماشاگر رویداد پنجره", tier: MEMBERSHIP_TIERS.OPEN_FREE, categoryFa: "رویدادهای آزاد", requiresApproval: false, requiresSubscription: false, clinicRequest: false, guestAccessible: true },
  { key: "MUSIC_NIGHTS_VIEWER", titleFa: "تماشاگر شب‌های موسیقی", tier: MEMBERSHIP_TIERS.OPEN_FREE, categoryFa: "رویدادهای آزاد", requiresApproval: false, requiresSubscription: false, clinicRequest: false, guestAccessible: true },
  { key: "PANJEREH_BUILDER", titleFa: "سازنده رویداد پنجره", tier: MEMBERSHIP_TIERS.OPEN_FREE, categoryFa: "رویدادهای آزاد", requiresApproval: false, requiresSubscription: false, clinicRequest: false, guestAccessible: true },

  // 2. Permanent / Approval-based non-30d memberships
  { key: "EVENTS_PERMANENT", titleFa: "عضویت دائمی رویدادها", tier: MEMBERSHIP_TIERS.PERMANENT, categoryFa: "عضویت دائمی", requiresApproval: false, requiresSubscription: false, clinicRequest: false },
  { key: "ORGANIZATION_MEMBER", titleFa: "اعضای تشکل‌ها", tier: MEMBERSHIP_TIERS.PERMANENT, categoryFa: "عضویت دائمی (نیازمند تکمیل پروفایل)", requiresApproval: false, requiresSubscription: false, clinicRequest: false, requiresCompletedProfile: true },
  { key: "SPECIALIZED_CLUB_MEMBER", titleFa: "باشگاه‌های تخصصی", tier: MEMBERSHIP_TIERS.PERMANENT, categoryFa: "عضویت دائمی (نیازمند تأیید کارشناس)", requiresApproval: true, requiresSubscription: false, clinicRequest: false },
  { key: "BASES_AND_ATLAS", titleFa: "پایگاه‌ها و آتلس‌ها", tier: MEMBERSHIP_TIERS.PERMANENT, categoryFa: "عضویت دائمی", requiresApproval: false, requiresSubscription: false, clinicRequest: false },
  { key: "MUSIC_SERVICE_CENTERS", titleFa: "نمایشگاه‌های تخصصی موسیقی", tier: MEMBERSHIP_TIERS.PERMANENT, categoryFa: "عضویت دائمی", requiresApproval: false, requiresSubscription: false, clinicRequest: false },
  { key: "WORKSHOP_ATTENDEE_REVIEW", titleFa: "تماشای کارگاه", tier: MEMBERSHIP_TIERS.PERMANENT, categoryFa: "عضویت دائمی (نیازمند تأیید کارشناس)", requiresApproval: true, requiresSubscription: false, clinicRequest: false },
  { key: "CHAIR_AMBASSADOR", titleFa: "سفیر کرسی آزاداندیشی", tier: MEMBERSHIP_TIERS.PERMANENT, categoryFa: "نقش رویداد (نیازمند تأیید کارشناس)", requiresApproval: true, requiresSubscription: false, clinicRequest: false, eventRole: true },
  { key: "CHAIR_RESEARCHER", titleFa: "محقق کرسی آزاداندیشی", tier: MEMBERSHIP_TIERS.PERMANENT, categoryFa: "نقش رویداد (نیازمند تأیید کارشناس)", requiresApproval: true, requiresSubscription: false, clinicRequest: false, eventRole: true },
  { key: "CHAIR_SPEAKER_PERMANENT", titleFa: "سخنران و محقق کرسی آزاداندیشی (دائمی)", tier: MEMBERSHIP_TIERS.PERMANENT, categoryFa: "عضویت دائمی (نیازمند تأیید کارشناس)", requiresApproval: true, requiresSubscription: false, clinicRequest: false },
  { key: "MUSIC_NIGHTS_PERFORMER", titleFa: "اجراکننده شب‌های موسیقی", tier: MEMBERSHIP_TIERS.PERMANENT, categoryFa: "نقش رویداد (نیازمند تأیید کارشناس)", requiresApproval: true, requiresSubscription: false, clinicRequest: true, clinicLabelFa: "درخواست اجراکننده شب‌های موسیقی", eventRole: true },

  // 3 & 4. 30-day Subscription + Expert Approval required
  { key: "ENSEMBLE_SUBSCRIPTION", titleFa: "عضویت در گروه‌نوازی", tier: MEMBERSHIP_TIERS.SUB_AND_APPROVAL, categoryFa: "اشتراک ۳۰ روزه + تأیید کارشناس", requiresApproval: true, requiresSubscription: true, clinicRequest: false },
  { key: "AMBASSADOR_PORTAL", titleFa: "پورتال سفیران Golden Jazz", tier: MEMBERSHIP_TIERS.SUB_AND_APPROVAL, categoryFa: "اشتراک ۳۰ روزه + تأیید کارشناس", requiresApproval: true, requiresSubscription: true, clinicRequest: false, requiresCompletedProfile: true },
  { key: "GOLDEN_ANGELS_PORTAL", titleFa: "پورتال سفیران Golden Jazz / آنجلز", tier: MEMBERSHIP_TIERS.SUB_AND_APPROVAL, categoryFa: "اشتراک ۳۰ روزه + تأیید کارشناس", requiresApproval: true, requiresSubscription: true, clinicRequest: false, requiresCompletedProfile: true },
  { key: "ATLAS_PORTAL", titleFa: "پورتال آتلس‌ها", tier: MEMBERSHIP_TIERS.SUB_AND_APPROVAL, categoryFa: "اشتراک ۳۰ روزه + تأیید کارشناس", requiresApproval: true, requiresSubscription: true, clinicRequest: false, requiresCompletedProfile: true },
  { key: "BTMO_SUBSCRIPTION", titleFa: "عضویت BTMO", tier: MEMBERSHIP_TIERS.SUB_AND_APPROVAL, categoryFa: "اشتراک ۳۰ روزه + تأیید کارشناس", requiresApproval: true, requiresSubscription: true, clinicRequest: true, clinicLabelFa: "درخواست و ثبت‌نام در BTMO", btmoEligibleSection: true },
  { key: "BIBARANDEH_PERFORMER", titleFa: "اجراکننده مسابقه بی‌برنده", tier: MEMBERSHIP_TIERS.SUB_AND_APPROVAL, categoryFa: "نقش رویداد (اشتراک ۳۰ روزه + تأیید کارشناس)", requiresApproval: true, requiresSubscription: true, clinicRequest: false, eventRole: true },
  { key: "PANJEREH_PERFORMER", titleFa: "اجراکننده رویداد پنجره", tier: MEMBERSHIP_TIERS.SUB_AND_APPROVAL, categoryFa: "نقش رویداد (اشتراک ۳۰ روزه + تأیید کارشناس)", requiresApproval: true, requiresSubscription: true, clinicRequest: false, eventRole: true },
  { key: "CLUB_MEMBER", titleFa: "عضویت در کلوب", tier: MEMBERSHIP_TIERS.SUB_AND_APPROVAL, categoryFa: "ویژه اعضای BTMO — اشتراک ۳۰ روزه + تأیید کارشناس", requiresApproval: true, requiresSubscription: true, clinicRequest: false, btmoEligibleSection: true, requiresBtmoMembership: true },
  { key: "HOUSE_MEMBER", titleFa: "عضویت در سرای نوازنده‌ها", tier: MEMBERSHIP_TIERS.SUB_AND_APPROVAL, categoryFa: "ویژه اعضای BTMO — اشتراک ۳۰ روزه + تأیید کارشناس", requiresApproval: true, requiresSubscription: true, clinicRequest: false, btmoEligibleSection: true, requiresBtmoMembership: true },
  { key: "CHAIR_SPEAKER", titleFa: "سخنران و محقق کرسی آزاداندیشی", tier: MEMBERSHIP_TIERS.SUB_AND_APPROVAL, categoryFa: "اشتراک ۳۰ روزه + تأیید کارشناس", requiresApproval: true, requiresSubscription: true, clinicRequest: true, clinicLabelFa: "درخواست سخنران و محقق کرسی آزاداندیشی" },
]);

export const GUEST_OPEN_SECTIONS = Object.freeze([
  "GENERAL_CLUB",
  "STORE",
  "HALL",
  "EVENTS_OPEN",
]);

export const OPEN_EVENT_ROLE_KEYS = Object.freeze([
  "WORKSHOP_VIEWER",
  "CHAIR_VOTER",
  "BIBARANDEH_VIEWER",
  "PANJEREH_VIEWER",
  "MUSIC_NIGHTS_VIEWER",
  "PANJEREH_BUILDER",
]);

export const APPROVAL_REQUIRED_EVENT_ROLE_KEYS = Object.freeze([
  "CHAIR_AMBASSADOR",
  "CHAIR_RESEARCHER",
  "MUSIC_NIGHTS_PERFORMER",
  "BIBARANDEH_PERFORMER",
  "PANJEREH_PERFORMER",
]);

export const CHAIR_EXPERT_ROLE_KEYS = Object.freeze([
  "CHAIR_AMBASSADOR",
  "CHAIR_RESEARCHER",
  "CHAIR_SPEAKER",
  "CHAIR_SPEAKER_PERMANENT",
]);

export const BTMO_ELIGIBLE_SECTION_KEYS = Object.freeze([
  "CLUB_MEMBER",
  "HOUSE_MEMBER",
  "BTMO_SUBSCRIPTION",
]);

const CATALOG_MAP = new Map(MEMBERSHIP_ACCESS_CATALOG.map((item) => [item.key, item]));

export const CLINIC_KEY_ALIASES = Object.freeze({
  CLINIC_BTMO_REGISTRATION: "BTMO_SUBSCRIPTION",
  CLINIC_CHAIR_SPEAKER: "CHAIR_SPEAKER",
  CLINIC_MUSIC_NIGHTS_PERFORMER: "MUSIC_NIGHTS_PERFORMER",
  CHAIR_VIEWER: "CHAIR_VOTER",
  FREE_WORKSHOP_VIEWER: "WORKSHOP_VIEWER",
  PANJEREH_CREATOR: "PANJEREH_BUILDER",
  PANJEREH_MAKER: "PANJEREH_BUILDER",
  PANJEREH_SUSPEND: "PANJEREH_BUILDER",
  CLUB_PUBLIC: "GENERAL_CLUB",
  PUBLIC_CLUB: "GENERAL_CLUB",
  EVENTS: "EVENTS_OPEN",
  AMBASSADOR: "AMBASSADOR_PORTAL",
  GOLDEN_ANGELS: "GOLDEN_ANGELS_PORTAL",
  ANGELS: "GOLDEN_ANGELS_PORTAL",
  ATLAS: "ATLAS_PORTAL",
  POSITION_ATLAS: "ATLAS_PORTAL",
  ENSEMBLE: "ENSEMBLE_SUBSCRIPTION",
  BAND: "ENSEMBLE_SUBSCRIPTION",
  ACTIVE_ENSEMBLES: "ENSEMBLE_SUBSCRIPTION",
  CLUB: "CLUB_MEMBER",
  HOUSE: "HOUSE_MEMBER",
  SARAY: "HOUSE_MEMBER",
});

export function normalizeEntitlementKey(raw) {
  const upper = String(raw || "").trim().toUpperCase();
  if (!upper) return "";
  return CLINIC_KEY_ALIASES[upper] || upper;
}

export function normalizeRequestKind(raw) {
  const upper = String(raw || "MEMBERSHIP").trim().toUpperCase();
  return upper === REQUEST_KINDS.RENEWAL ? REQUEST_KINDS.RENEWAL : REQUEST_KINDS.MEMBERSHIP;
}

export function getMembershipCatalogEntry(rawKey) {
  const key = normalizeEntitlementKey(rawKey);
  return CATALOG_MAP.get(key) || null;
}

export function isOpenGuestEntitlement(rawKey) {
  const entry = getMembershipCatalogEntry(rawKey);
  return Boolean(entry && entry.tier === MEMBERSHIP_TIERS.OPEN_FREE && !entry.requiresApproval && !entry.requiresSubscription);
}

export function isAtlasEntitlementKey(rawKey) {
  const key = normalizeEntitlementKey(rawKey);
  return key === "ATLAS_PORTAL" || key === "BASES_AND_ATLAS" || key === "GOLDEN_ANGELS_PORTAL" || key === "AMBASSADOR_PORTAL";
}

function normalizePhoneDigits(raw) {
  return String(raw || "")
    .replace(/[۰-۹]/g, (d) => String(d.charCodeAt(0) - "۰".charCodeAt(0)))
    .replace(/[٠-٩]/g, (d) => String(d.charCodeAt(0) - "٠".charCodeAt(0)))
    .replace(/\D/g, "");
}

export function isUserProfileCompleteForMembership(user, applicantProfileSnapshot = null) {
  const first = String(applicantProfileSnapshot?.firstName || user?.firstName || "").trim();
  const last = String(applicantProfileSnapshot?.lastName || user?.lastName || "").trim();
  const fullName = String(applicantProfileSnapshot?.fullName || user?.fullName || user?.full_name || `${first} ${last}`.trim()).trim();
  const phoneDigits = normalizePhoneDigits(applicantProfileSnapshot?.phone || user?.phone || "");
  const nameParts = fullName.split(/\s+/).filter(Boolean);
  const hasName = (first.length >= 2 && last.length >= 2) || nameParts.length >= 2;
  const hasPhone = phoneDigits.length >= 10;
  return hasName && hasPhone;
}

/**
 * Checks whether the user currently holds an active, non-expired BTMO membership/subscription
 * via either unified membership (BTMO_SUBSCRIPTION) or the dedicated BTMO network module.
 */
export function hasActiveBtmoMembership(state, userId, nowMs = Date.now()) {
  const uid = String(userId || "").trim();
  if (!uid || !state || typeof state !== "object") return false;

  const unified = Array.isArray(state.unifiedMembershipRequests) ? state.unifiedMembershipRequests : [];
  const hasUnifiedBtmo = unified.some((r) => {
    if (!r || String(r.userId || "") !== uid || r.entitlementKey !== "BTMO_SUBSCRIPTION") return false;
    return computeSubscriptionCountdown(r, nowMs).status === "ACTIVE";
  });
  if (hasUnifiedBtmo) return true;

  const netSubs = Array.isArray(state.btmoNetwork?.subscriptions) ? state.btmoNetwork.subscriptions : [];
  return netSubs.some((s) => {
    if (!s || String(s.userId || "") !== uid) return false;
    const st = String(s.status || "").toUpperCase();
    const endMs = Number(s.endAtMs || 0);
    if (st === "REVOKED" || st === "DEACTIVATED" || st === "EXPIRED" || st === "CANCELLED") return false;
    if (endMs > 0) return endMs > nowMs;
    return st === "ACTIVE" || st === "EXPIRING_SOON";
  });
}

export function getMembershipStatusLabelFa(status, effectiveUiStatus = "") {
  const eff = String(effectiveUiStatus || status || "").toUpperCase();
  if (eff === "RENEWAL_PENDING") return "تمدید در انتظار بررسی";
  switch (String(status || "").toUpperCase()) {
    case "PENDING":
      return "در انتظار بررسی";
    case "ACTIVE":
      return "تأیید شده";
    case "REJECTED":
      return "رد شده";
    case "EXPIRED":
      return "منقضی‌شده";
    case "DEACTIVATED":
      return "غیرفعال‌شده";
    default:
      return "نامشخص";
  }
}

/**
 * Resolves an event + participation role (and optional subRole) into its canonical entitlement key.
 */
export function resolveEventRoleEntitlement({ eventKey = "", roleKey = "", subRole = "" } = {}) {
  const ev = String(eventKey || "").trim().toUpperCase();
  const role = String(roleKey || "").trim().toUpperCase();
  const sub = String(subRole || "").trim().toUpperCase();

  if (CATALOG_MAP.has(normalizeEntitlementKey(role))) {
    return normalizeEntitlementKey(role);
  }
  if (ev === "FREE_THINKING_CHAIRS" || ev === "CHAIR" || ev === "CHAIRS") {
    if (role === "AMBASSADOR" || sub === "AMBASSADOR" || role === "DEBATER_AMBASSADOR") return "CHAIR_AMBASSADOR";
    if (role === "RESEARCHER" || sub === "RESEARCHER" || role === "DEBATER_RESEARCHER") return "CHAIR_RESEARCHER";
    if (role === "SPEAKER" || role === "DEBATER" || role === "DEBATER_AGREE" || role === "DEBATER_OPPOSE") {
      return sub === "RESEARCHER" ? "CHAIR_RESEARCHER" : "CHAIR_SPEAKER";
    }
    if (role === "VOTER" || role === "ATTENDEE" || role === "SPECTATOR" || role === "VIEWER" || role === "DEBATE_VOTE_AGREE" || role === "DEBATE_VOTE_DISAGREE") {
      return "CHAIR_VOTER";
    }
  }
  if (ev === "MUSIC_NIGHTS") {
    if (role === "PERFORMER" || role === "MUSICIAN" || role === "ENSEMBLE") return "MUSIC_NIGHTS_PERFORMER";
    if (role === "SPECTATOR" || role === "VIEWER" || role === "INTERESTED_SPECTATOR") return "MUSIC_NIGHTS_VIEWER";
  }
  if (ev === "NO_WINNER_CONTEST" || ev === "BIBARANDEH") {
    if (role === "PERFORMER" || role === "MUSICIAN" || role === "ENSEMBLE") return "BIBARANDEH_PERFORMER";
    if (role === "SPECTATOR" || role === "VIEWER" || role === "INTERESTED_SPECTATOR") return "BIBARANDEH_VIEWER";
  }
  if (ev === "PANJEREH") {
    if (role === "PERFORMER" || role === "MUSICIAN" || role === "ENSEMBLE") return "PANJEREH_PERFORMER";
    if (role === "BUILDER" || role === "CREATOR" || role === "MAKER" || role === "SUSPEND") return "PANJEREH_BUILDER";
    if (role === "SPECTATOR" || role === "VIEWER" || role === "INTERESTED_SPECTATOR") return "PANJEREH_VIEWER";
  }
  if (ev === "WORKSHOP" || ev === "FREE_WORKSHOP") {
    if (role === "VIEWER" || role === "SPECTATOR" || role === "ATTENDEE" || role === "FREE_VIEWER") return "WORKSHOP_VIEWER";
  }
  return "";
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
  requestKind = REQUEST_KINDS.MEMBERSHIP,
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
    requestKind: normalizeRequestKind(requestKind),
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

export function formatUnifiedMembershipRecord(
  record,
  userMap = null,
  nowMs = Date.now()
) {
  if (!record) return null;
  const entry = getMembershipCatalogEntry(record.entitlementKey);
  const user = userMap?.get?.(record.userId) || null;
  const cd = computeSubscriptionCountdown(record, nowMs);
  const requestKind = normalizeRequestKind(record.requestKind);
  const firstName = String(record.firstName || record.applicantProfileSnapshot?.firstName || user?.firstName || "").trim();
  const lastName = String(record.lastName || record.applicantProfileSnapshot?.lastName || user?.lastName || "").trim();
  const fullName = String(record.userName || `${firstName} ${lastName}`.trim() || user?.fullName || user?.full_name || "").trim();
  const isBtmoEligible = Boolean(
    cd.status === "ACTIVE" && BTMO_ELIGIBLE_SECTION_KEYS.includes(record.entitlementKey)
  );

  const effectiveUiStatus = requestKind === REQUEST_KINDS.RENEWAL && cd.status === "PENDING"
    ? "RENEWAL_PENDING"
    : cd.status;

  const resolvedHierarchy = record.ensemblePathId || record.pillarId
    ? {
        ensemblePathId: String(record.ensemblePathId || record.targetRef || "").trim(),
        pillarId: String(record.pillarId || "").trim().toUpperCase(),
        pillarTitle: String(record.pillarTitle || "").trim(),
        categoryId: String(record.categoryId || "").trim().toLowerCase(),
        categoryTitle: String(record.categoryTitle || "").trim(),
        subCategoryId: String(record.subCategoryId || "").trim().toLowerCase(),
        subCategoryTitle: String(record.subCategoryTitle || "").trim(),
        ageGroupKey: String(record.ageGroupKey || "").trim().toUpperCase(),
        ageGroupTitleFa: String(record.ageGroupTitleFa || "").trim(),
        pathBreadcrumbFa: String(record.pathBreadcrumbFa || "").trim(),
      }
    : (record.entitlementKey === "ENSEMBLE_SUBSCRIPTION"
        ? resolveEnsembleHierarchy({ targetRef: record.targetRef || "" })
        : null);

  return {
    id: record.id,
    userId: record.userId,
    firstName,
    lastName,
    userName: fullName,
    userPhone: record.userPhone || user?.phone || "",
    entitlementKey: record.entitlementKey,
    entitlementTitleFa: record.entitlementTitleFa || entry?.titleFa || record.entitlementKey,
    tier: record.tier || entry?.tier || MEMBERSHIP_TIERS.PERMANENT,
    categoryFa: entry?.categoryFa || "",
    requiresApproval: Boolean(record.requiresApproval ?? entry?.requiresApproval ?? false),
    requiresSubscription: cd.isSubscription,
    requestKind,
    requestKindLabelFa: requestKind === REQUEST_KINDS.RENEWAL ? "تمدید عضویت" : "درخواست عضویت",
    parentRecordId: record.parentRecordId || "",
    appliedToRecordId: record.appliedToRecordId || "",
    source: record.source || "APP",
    isClinicRequest: Boolean(record.isClinicRequest || record.source === "MUSIC_CLINIC"),
    targetRef: record.targetRef || resolvedHierarchy?.ensemblePathId || "",
    ensemblePathId: resolvedHierarchy?.ensemblePathId || "",
    pillarId: resolvedHierarchy?.pillarId || "",
    pillarTitle: resolvedHierarchy?.pillarTitle || "",
    categoryId: resolvedHierarchy?.categoryId || "",
    categoryTitle: resolvedHierarchy?.categoryTitle || "",
    subCategoryId: resolvedHierarchy?.subCategoryId || "",
    subCategoryTitle: resolvedHierarchy?.subCategoryTitle || "",
    ageGroupKey: resolvedHierarchy?.ageGroupKey || "",
    ageGroupTitleFa: resolvedHierarchy?.ageGroupTitleFa || "",
    pathBreadcrumbFa: resolvedHierarchy?.pathBreadcrumbFa || "",
    isDuplicate: false,
    duplicateCount: 1,
    requestNote: record.requestNote || "",
    adminNote: record.adminNote || "",
    rejectionReason: record.rejectionReason || "",
    status: cd.status,
    statusLabelFa: getMembershipStatusLabelFa(cd.status, effectiveUiStatus),
    effectiveUiStatus,
    rawStatus: record.status,
    hasAccess: cd.status === "ACTIVE",
    btmoEligible: isBtmoEligible,
    btmoStatusLabelFa: isBtmoEligible ? "مجاز برای BTMO" : "",
    requiresBtmoMembership: Boolean(entry?.requiresBtmoMembership),
    ...(record.identityConflict ? { identityConflict: record.identityConflict } : {}),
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
  requestKind = REQUEST_KINDS.MEMBERSHIP,
  source = "APP",
  note = "",
  targetRef = "",
  ensemblePathId = "",
  ensemblePath = null,
  identityConflict = null,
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

  const cleanKind = normalizeRequestKind(requestKind);
  if (cleanKind === REQUEST_KINDS.RENEWAL && !entry.requiresSubscription) {
    return {
      ok: false,
      status: 400,
      code: "RENEWAL_NOT_APPLICABLE",
      message: `بخش «${entry.titleFa}» اشتراک ۳۰ روزه ندارد و نیاز به تمدید دوره‌ای ندارد.`,
    };
  }

  const cleanSource = String(source || "APP").trim().toUpperCase().slice(0, 40);
  const resolvedHierarchy = entry.key === "ENSEMBLE_SUBSCRIPTION"
    ? resolveEnsembleHierarchy({ targetRef, ensemblePathId, ensemblePath })
    : null;
  const cleanTargetRef = String(resolvedHierarchy?.ensemblePathId || ensemblePathId || targetRef || "").trim().slice(0, 140);
  const cleanNote = String(note || "").trim().slice(0, 1000);
  const userId = String(user.userId).trim();

  // Check matching user records for same entitlement + exact targetRef (allows independent band paths!)
  const matching = state.unifiedMembershipRequests
    .filter((r) => {
      if (!r || r.userId !== userId || r.entitlementKey !== entry.key) return false;
      const rTarget = String(r.ensemblePathId || r.targetRef || "").trim();
      if (cleanTargetRef) {
        return rTarget === cleanTargetRef;
      }
      return true;
    })
    .sort((a, b) => Number(b.updatedAtMs || b.createdAtMs || 0) - Number(a.updatedAtMs || a.createdAtMs || 0));

  const pendingReq = matching.find((r) => computeSubscriptionCountdown(r, nowMs).status === "PENDING");
  if (pendingReq) {
    const isRen = normalizeRequestKind(pendingReq.requestKind) === REQUEST_KINDS.RENEWAL;
    const scopeLabel = resolvedHierarchy?.pathBreadcrumbFa ? `«${resolvedHierarchy.pathBreadcrumbFa}»` : `«${entry.titleFa}»`;
    return {
      ok: false,
      status: 409,
      code: isRen ? "DUPLICATE_RENEWAL_REQUEST" : "DUPLICATE_REQUEST",
      message: isRen
        ? `درخواست تمدید عضویت شما برای ${scopeLabel} قبلاً ثبت شده و در انتظار تأیید کارشناس است.`
        : `درخواست شما برای ${scopeLabel} قبلاً ثبت شده و در انتظار بررسی کارشناس است.`,
      record: formatUnifiedMembershipRecord(pendingReq, null, nowMs),
    };
  }

  const activeRec = matching.find((r) => computeSubscriptionCountdown(r, nowMs).status === "ACTIVE");

  if (cleanKind === REQUEST_KINDS.MEMBERSHIP && activeRec) {
    const scopeLabel = resolvedHierarchy?.pathBreadcrumbFa ? `«${resolvedHierarchy.pathBreadcrumbFa}»` : `«${entry.titleFa}»`;
    return {
      ok: false,
      status: 409,
      code: "ALREADY_ACTIVE",
      message: `عضویت شما در ${scopeLabel} هم‌اکنون فعال است. برای تمدید از گزینه «تمدید عضویت» استفاده کنید.`,
      record: formatUnifiedMembershipRecord(activeRec, null, nowMs),
    };
  }

  // Enforce completed profile for sections that require it (Organizations, Atlas, Golden Jazz Ambassadors)
  if (entry.requiresCompletedProfile && !isUserProfileCompleteForMembership(user, applicantProfileSnapshot)) {
    return {
      ok: false,
      status: 403,
      code: "PROFILE_INCOMPLETE",
      message: "برای ثبت درخواست این بخش، ابتدا اطلاعات پروفایل کاربری (نام، نام خانوادگی و شماره تماس معتبر) را تکمیل کنید.",
    };
  }

  // Enforce active valid BTMO membership/subscription for Club and Musicians' House / Saray
  if (entry.requiresBtmoMembership && !hasActiveBtmoMembership(state, userId, nowMs)) {
    return {
      ok: false,
      status: 403,
      code: "BTMO_MEMBERSHIP_REQUIRED",
      message: `بخش «${entry.titleFa}» مخصوص اعضای دارای عضویت و اشتراک معتبر BTMO است.`,
    };
  }

  const parentPrimary = cleanKind === REQUEST_KINDS.RENEWAL
    ? (activeRec || matching.find((r) => normalizeRequestKind(r.requestKind) === REQUEST_KINDS.MEMBERSHIP) || matching[0] || null)
    : null;

  const nowIso = new Date(nowMs).toISOString();
  const autoActivate = cleanKind === REQUEST_KINDS.MEMBERSHIP && !entry.requiresApproval && !entry.requiresSubscription;
  const snapshotFirst = String(applicantProfileSnapshot?.firstName || user.firstName || "").trim();
  const snapshotLast = String(applicantProfileSnapshot?.lastName || user.lastName || "").trim();
  const snapshotFullName = String(applicantProfileSnapshot?.fullName || `${snapshotFirst} ${snapshotLast}`.trim() || "").trim();
  const snapshotPhone = String(applicantProfileSnapshot?.phone || "").trim();
  const recordId = `um_${crypto.randomBytes(6).toString("hex")}`;

  const record = {
    id: recordId,
    userId,
    firstName: snapshotFirst.slice(0, 80),
    lastName: snapshotLast.slice(0, 80),
    userName: (snapshotFullName || String(user.fullName || user.full_name || "").trim()).slice(0, 120),
    userPhone: (snapshotPhone || String(user.phone || "").trim()).slice(0, 32),
    entitlementKey: entry.key,
    entitlementTitleFa: entry.titleFa,
    tier: entry.tier,
    requiresApproval: entry.requiresApproval,
    requiresSubscription: entry.requiresSubscription,
    requestKind: cleanKind,
    parentRecordId: parentPrimary?.id || "",
    appliedToRecordId: "",
    source: cleanSource,
    isClinicRequest: cleanSource === "MUSIC_CLINIC",
    targetRef: cleanTargetRef,
    ...(resolvedHierarchy ? {
      ensemblePathId: resolvedHierarchy.ensemblePathId,
      pillarId: resolvedHierarchy.pillarId,
      pillarTitle: resolvedHierarchy.pillarTitle,
      categoryId: resolvedHierarchy.categoryId,
      categoryTitle: resolvedHierarchy.categoryTitle,
      subCategoryId: resolvedHierarchy.subCategoryId,
      subCategoryTitle: resolvedHierarchy.subCategoryTitle,
      ageGroupKey: resolvedHierarchy.ageGroupKey,
      ageGroupTitleFa: resolvedHierarchy.ageGroupTitleFa,
      pathBreadcrumbFa: resolvedHierarchy.pathBreadcrumbFa,
    } : {}),
    requestNote: cleanNote,
    adminNote: "",
    rejectionReason: "",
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
    ...(identityConflict?.hasConflict ? { identityConflict } : {}),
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
    requestKind: cleanKind,
    action: autoActivate ? "AUTO_ACTIVATE_PERMANENT" : (cleanKind === REQUEST_KINDS.RENEWAL ? "RENEWAL_REQUEST_CREATED" : "REQUEST_CREATED"),
    previousStatus: activeRec ? "ACTIVE" : "NONE",
    newStatus: record.status,
    actorUsername: user.phone || userId,
    actorRole: "USER",
    note: cleanNote || (cleanKind === REQUEST_KINDS.RENEWAL
      ? "ثبت درخواست تمدید اشتراک ۳۰ روزه (در انتظار تأیید کارشناس)"
      : (record.isClinicRequest ? "ثبت درخواست از کلینیک موسیقی" : (resolvedHierarchy ? `ثبت درخواست گروه‌نوازی: ${resolvedHierarchy.pathBreadcrumbFa}` : "ثبت درخواست عضویت"))),
    metadata: {
      source: cleanSource,
      targetRef: cleanTargetRef,
      requestKind: cleanKind,
      parentRecordId: record.parentRecordId,
      ...(resolvedHierarchy ? { ensemblePathId: resolvedHierarchy.ensemblePathId, pillarId: resolvedHierarchy.pillarId, categoryId: resolvedHierarchy.categoryId, subCategoryId: resolvedHierarchy.subCategoryId, ageGroupKey: resolvedHierarchy.ageGroupKey } : {}),
    },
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
  const recordKind = normalizeRequestKind(record.requestKind);

  if (cleanAction === "APPROVE") {
    record.status = "ACTIVE";
    record.rejectionReason = "";
    record.approvedBy = actorUsername;
    record.approvedAt = nowIso;
    record.reviewedBy = actorUsername;
    record.reviewedAt = nowIso;

    if (recordKind === REQUEST_KINDS.RENEWAL && record.requiresSubscription) {
      // Find primary subscription to extend or activate
      const parent = (record.parentRecordId
        ? state.unifiedMembershipRequests.find((r) => r && r.id === record.parentRecordId)
        : null) || state.unifiedMembershipRequests.find(
          (r) => r && r.id !== record.id && r.userId === record.userId && r.entitlementKey === record.entitlementKey && computeSubscriptionCountdown(r, nowMs).status === "ACTIVE"
        ) || state.unifiedMembershipRequests.find(
          (r) => r && r.id !== record.id && r.userId === record.userId && r.entitlementKey === record.entitlementKey
        );

      const parentCd = parent ? computeSubscriptionCountdown(parent, nowMs) : null;
      const hasRemaining = Boolean(parent && parentCd?.status === "ACTIVE" && Number(parent.endAtMs || 0) > nowMs);
      const prevEndMs = parent ? Number(parent.endAtMs || 0) : 0;
      const targetStartMs = hasRemaining ? (Number(parent.startAtMs || 0) || nowMs) : nowMs;
      const targetEndMs = hasRemaining ? prevEndMs + durationMs : nowMs + durationMs;

      if (parent) {
        parent.status = "ACTIVE";
        parent.requiresSubscription = true;
        parent.startAtMs = targetStartMs;
        parent.startAt = new Date(targetStartMs).toISOString();
        parent.endAtMs = targetEndMs;
        parent.endAt = new Date(targetEndMs).toISOString();
        parent.lastRenewedBy = actorUsername;
        parent.lastRenewedAt = nowIso;
        parent.reviewedBy = actorUsername;
        parent.reviewedAt = nowIso;
        parent.updatedAt = nowIso;
        parent.updatedAtMs = nowMs;
        parent.renewalCount = Number(parent.renewalCount || 0) + 1;
        parent.renewalHistory = Array.isArray(parent.renewalHistory) ? parent.renewalHistory : [];
        parent.renewalHistory.push({
          id: `uren_${crypto.randomBytes(5).toString("hex")}`,
          renewalRequestId: record.id,
          renewedBy: actorUsername,
          actorRole,
          renewedAt: nowIso,
          durationDays: safeDays,
          previousEndAt: prevEndMs > 0 ? new Date(prevEndMs).toISOString() : "",
          newEndAt: parent.endAt,
          preservedRemainingDays: hasRemaining,
          note: cleanNote || `تأیید و اعمال تمدید ${safeDays} روزه اشتراک`,
        });
        record.appliedToRecordId = parent.id;
      }

      record.startAtMs = nowMs;
      record.startAt = nowIso;
      record.endAtMs = targetEndMs;
      record.endAt = new Date(targetEndMs).toISOString();
      record.lastRenewedBy = actorUsername;
      record.lastRenewedAt = nowIso;
      record.renewalCount = Number(record.renewalCount || 0) + 1;
    } else if (record.requiresSubscription) {
      // Exact 30-day counter starts from expert approval time
      if (prevStatus === "ACTIVE" && Number(record.endAtMs || 0) > nowMs) {
        // Already active: keep existing end date unless renewed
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
    record.rejectionReason = "";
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
    record.rejectionReason = "";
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
    record.rejectionReason = "";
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
    // Rejecting a renewal leaves any existing parent active subscription untouched
    record.status = "REJECTED";
    record.rejectionReason = cleanNote || "درخواست توسط کارشناس رد شد.";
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
    requestKind: recordKind,
    action: cleanAction,
    previousStatus: prevStatus,
    newStatus: record.status,
    actorUsername,
    actorRole,
    note: cleanNote || `${cleanAction} روی ${entry?.titleFa || record.entitlementKey}`,
    metadata: {
      requestKind: recordKind,
      startAt: record.startAt,
      endAt: record.endAt,
      durationDays: cleanAction === "ACTIVATE_30D" || cleanAction === "RENEW_30D" || (cleanAction === "APPROVE" && record.requiresSubscription) ? safeDays : undefined,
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
    return { allowed: false, code: "UNKNOWN_KEY", status: "NONE", effectiveUiStatus: "NONE", reason: "بخش درخواستی نامعتبر است." };
  }
  if (entry.tier === MEMBERSHIP_TIERS.OPEN_FREE) {
    return {
      allowed: true,
      code: "OPEN_FREE",
      tier: entry.tier,
      entitlementKey: entry.key,
      titleFa: entry.titleFa,
      status: "ACTIVE",
      effectiveUiStatus: "ACTIVE",
      hasPendingRenewal: false,
      btmoEligible: false,
      btmoStatusLabelFa: "",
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
      effectiveUiStatus: "GUEST",
      hasPendingRenewal: false,
      btmoEligible: false,
      btmoStatusLabelFa: "",
      requiresApproval: entry.requiresApproval,
      requiresSubscription: entry.requiresSubscription,
      reason: "برای دسترسی به این بخش ابتدا وارد حساب کاربری خود شوید.",
    };
  }

  // Enforce active valid BTMO membership/subscription for Club & Musicians' House / Saray
  if (entry.requiresBtmoMembership && !hasActiveBtmoMembership(state, userId, nowMs)) {
    return {
      allowed: false,
      code: "BTMO_MEMBERSHIP_REQUIRED",
      tier: entry.tier,
      entitlementKey: entry.key,
      titleFa: entry.titleFa,
      status: "BTMO_REQUIRED",
      effectiveUiStatus: "BTMO_REQUIRED",
      hasPendingRenewal: false,
      btmoEligible: false,
      btmoStatusLabelFa: "نیازمند عضویت فعال BTMO",
      requiresApproval: entry.requiresApproval,
      requiresSubscription: entry.requiresSubscription,
      requiresBtmoMembership: true,
      reason: `دسترسی به «${entry.titleFa}» مخصوص اعضای دارای عضویت و اشتراک معتبر BTMO است.`,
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
      effectiveUiStatus: "NONE",
      hasPendingRenewal: false,
      btmoEligible: false,
      btmoStatusLabelFa: "",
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

  const activeRecords = matching
    .filter((r) => computeSubscriptionCountdown(r, nowMs).status === "ACTIVE")
    .sort((a, b) => Number(b.endAtMs || 0) - Number(a.endAtMs || 0));
  const activeRec = activeRecords[0] || null;
  const pendingRenewal = matching.find(
    (r) => normalizeRequestKind(r.requestKind) === REQUEST_KINDS.RENEWAL && computeSubscriptionCountdown(r, nowMs).status === "PENDING"
  ) || null;
  const pendingMembership = matching.find(
    (r) => normalizeRequestKind(r.requestKind) === REQUEST_KINDS.MEMBERSHIP && computeSubscriptionCountdown(r, nowMs).status === "PENDING"
  ) || null;
  const latestRejected = matching.find((r) => computeSubscriptionCountdown(r, nowMs).status === "REJECTED") || null;
  const latestRejectionReason = String(latestRejected?.rejectionReason || latestRejected?.adminNote || "").trim();

  if (activeRec) {
    const cd = computeSubscriptionCountdown(activeRec, nowMs);
    const btmoEligible = BTMO_ELIGIBLE_SECTION_KEYS.includes(entry.key);
    return {
      allowed: true,
      code: "GRANTED",
      tier: entry.tier,
      entitlementKey: entry.key,
      titleFa: entry.titleFa,
      status: "ACTIVE",
      effectiveUiStatus: pendingRenewal ? "RENEWAL_PENDING" : "ACTIVE",
      hasPendingRenewal: Boolean(pendingRenewal),
      pendingRenewalRecordId: pendingRenewal?.id || "",
      latestRejectionReason,
      btmoEligible,
      btmoStatusLabelFa: btmoEligible ? "مجاز برای BTMO" : "",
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
      reason: pendingRenewal
        ? "اشتراک فعلی شما تا پایان مهلت فعال است و درخواست تمدید در انتظار تأیید کارشناس می‌باشد."
        : "دسترسی فعال است.",
    };
  }

  if (pendingRenewal) {
    const cd = computeSubscriptionCountdown(pendingRenewal, nowMs);
    return {
      allowed: false,
      code: "RENEWAL_PENDING",
      tier: entry.tier,
      entitlementKey: entry.key,
      titleFa: entry.titleFa,
      status: "PENDING",
      effectiveUiStatus: "RENEWAL_PENDING",
      hasPendingRenewal: true,
      pendingRenewalRecordId: pendingRenewal.id,
      latestRejectionReason,
      btmoEligible: false,
      btmoStatusLabelFa: "",
      requiresApproval: entry.requiresApproval,
      requiresSubscription: cd.isSubscription,
      startAt: cd.startAt,
      startAtMs: cd.startAtMs,
      endAt: cd.endAt,
      endAtMs: cd.endAtMs,
      daysRemaining: cd.daysRemaining,
      hoursRemaining: cd.hoursRemaining,
      isExpiringSoon: false,
      countdownLabelFa: cd.countdownLabelFa,
      reason: "درخواست تمدید شما ارسال شده و در انتظار بررسی کارشناس است.",
    };
  }

  const targetRec = pendingMembership || latest;
  const cd = computeSubscriptionCountdown(targetRec, nowMs);
  const reason = cd.status === "PENDING"
    ? "درخواست شما ثبت شده و تا زمان تأیید کارشناس دسترسی غیرفعال است."
    : cd.status === "EXPIRED"
      ? "اعتبار اشتراک ۳۰ روزه شما به پایان رسیده است. لطفاً درخواست تمدید ارسال کنید."
      : cd.status === "REJECTED"
        ? (latestRejectionReason ? `درخواست شما رد شده است: ${latestRejectionReason}` : "درخواست شما توسط کارشناس رد شده است.")
        : "دسترسی شما توسط کارشناس غیرفعال شده است.";

  return {
    allowed: false,
    code: cd.status,
    tier: entry.tier,
    entitlementKey: entry.key,
    titleFa: entry.titleFa,
    status: cd.status,
    effectiveUiStatus: cd.status,
    hasPendingRenewal: false,
    pendingRenewalRecordId: "",
    latestRejectionReason,
    btmoEligible: false,
    btmoStatusLabelFa: "",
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
 * Strict server-side authorization gate for exclusive event role features.
 */
export function evaluateEventRoleFeatureAccess(state, userId, rawKey, nowMs = Date.now(), { isAdmin = false } = {}) {
  const entry = getMembershipCatalogEntry(rawKey);
  if (!entry) {
    return { ok: false, status: 404, allowed: false, code: "UNKNOWN_KEY", statusLabel: "NONE", reason: "نقش درخواستی معتبر نیست." };
  }
  if (isAdmin) {
    return {
      ok: true,
      status: 200,
      allowed: true,
      code: "ADMIN_OVERRIDE",
      tier: entry.tier,
      entitlementKey: entry.key,
      titleFa: entry.titleFa,
      statusLabel: "ACTIVE",
      requiresApproval: entry.requiresApproval,
      requiresSubscription: entry.requiresSubscription,
      reason: "دسترسی کامل مدیر و کارشناس",
    };
  }
  const access = evaluateUserAccess(state, userId, entry.key, nowMs);
  if (access.allowed) {
    return { ok: true, ...access, status: 200, statusLabel: access.status };
  }
  const httpStatus = access.code === "AUTH_REQUIRED" ? 401 : 403;
  return { ok: false, ...access, status: httpStatus, statusLabel: access.status };
}

/**
 * Runs automatic expiry transitions AND sends one daily renewal reminder notification
 * during the final 5 days of any active 30-day subscription.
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
        requestKind: rec.requestKind || REQUEST_KINDS.MEMBERSHIP,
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
  pillarId = "",
  categoryId = "",
  subCategoryId = "",
  ageGroupKey = "",
  requestKind = "",
  entitlementKey = "",
  pathId = "",
  sortBy = "newest",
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

  // Duplicate detection by normalized phone + entitlement + targetRef/pathId + requestKind
  const dupMap = new Map();
  for (const r of allRecords) {
    const phoneKey = normalizePhoneDigits(r.userPhone) || r.userId || "";
    const scopeKey = String(r.ensemblePathId || r.targetRef || "").trim().toLowerCase();
    const key = `${phoneKey}|${r.entitlementKey}|${scopeKey}|${r.requestKind}`;
    dupMap.set(key, (dupMap.get(key) || 0) + 1);
  }
  for (const r of allRecords) {
    const phoneKey = normalizePhoneDigits(r.userPhone) || r.userId || "";
    const scopeKey = String(r.ensemblePathId || r.targetRef || "").trim().toLowerCase();
    const key = `${phoneKey}|${r.entitlementKey}|${scopeKey}|${r.requestKind}`;
    const count = dupMap.get(key) || 1;
    r.duplicateCount = count;
    r.isDuplicate = count > 1;
  }

  const ensembleRecords = allRecords.filter((r) => r.entitlementKey === "ENSEMBLE_SUBSCRIPTION");
  const ensembleCounts = {
    total: ensembleRecords.length,
    pending: ensembleRecords.filter((r) => r.status === "PENDING").length,
    renewalPending: ensembleRecords.filter((r) => r.status === "PENDING" && r.requestKind === REQUEST_KINDS.RENEWAL).length,
    membershipRequests: ensembleRecords.filter((r) => r.requestKind === REQUEST_KINDS.MEMBERSHIP).length,
    renewalRequests: ensembleRecords.filter((r) => r.requestKind === REQUEST_KINDS.RENEWAL).length,
    duplicates: ensembleRecords.filter((r) => r.isDuplicate).length,
    byPillar: {},
    byCategory: {},
    byAgeGroup: {},
    bySubCategory: {},
  };
  for (const r of ensembleRecords) {
    if (r.pillarId) ensembleCounts.byPillar[r.pillarId] = (ensembleCounts.byPillar[r.pillarId] || 0) + 1;
    if (r.categoryId) ensembleCounts.byCategory[r.categoryId] = (ensembleCounts.byCategory[r.categoryId] || 0) + 1;
    if (r.ageGroupKey) ensembleCounts.byAgeGroup[r.ageGroupKey] = (ensembleCounts.byAgeGroup[r.ageGroupKey] || 0) + 1;
    if (r.subCategoryId) ensembleCounts.bySubCategory[r.subCategoryId] = (ensembleCounts.bySubCategory[r.subCategoryId] || 0) + 1;
  }

  const counts = {
    total: allRecords.length,
    pending: allRecords.filter((r) => r.status === "PENDING").length,
    renewalPending: allRecords.filter((r) => r.status === "PENDING" && r.requestKind === REQUEST_KINDS.RENEWAL).length,
    clinicPending: allRecords.filter((r) => r.isClinicRequest && r.status === "PENDING").length,
    clinicTotal: allRecords.filter((r) => r.isClinicRequest).length,
    activePermanent: allRecords.filter((r) => r.status === "ACTIVE" && !r.requiresSubscription).length,
    activeSubscription: allRecords.filter((r) => r.status === "ACTIVE" && r.requiresSubscription).length,
    eventRolesPending: allRecords.filter((r) => APPROVAL_REQUIRED_EVENT_ROLE_KEYS.includes(r.entitlementKey) && r.status === "PENDING").length,
    atlasPending: allRecords.filter((r) => isAtlasEntitlementKey(r.entitlementKey) && r.status === "PENDING").length,
    ensemblesTotal: ensembleRecords.length,
    ensemblesPending: ensembleCounts.pending,
    expiringSoon: allRecords.filter((r) => r.isExpiringSoon).length,
    expired: allRecords.filter((r) => r.status === "EXPIRED").length,
    rejected: allRecords.filter((r) => r.status === "REJECTED").length,
    deactivated: allRecords.filter((r) => r.status === "DEACTIVATED").length,
  };

  const cleanCat = String(category || "ALL").trim().toUpperCase();
  const cleanSt = String(status || "ALL").trim().toUpperCase();
  const cleanQ = String(q || "").trim().toLowerCase();
  const cleanPillar = String(pillarId || "").trim().toUpperCase();
  const cleanBandCat = String(categoryId || "").trim().toLowerCase();
  const cleanSubCat = String(subCategoryId || "").trim().toLowerCase();
  const cleanAge = String(ageGroupKey || "").trim().toUpperCase();
  const cleanReqKind = String(requestKind || "").trim().toUpperCase();
  const cleanEntitlement = normalizeEntitlementKey(entitlementKey);
  const cleanPathId = String(pathId || "").trim().toLowerCase();
  const cleanSort = String(sortBy || "newest").trim().toLowerCase();

  const filtered = allRecords.filter((r) => {
    if (cleanCat === "CLINIC_REQUESTS" && !r.isClinicRequest) return false;
    if (cleanCat === "EVENT_APPROVAL_ROLES" && !APPROVAL_REQUIRED_EVENT_ROLE_KEYS.includes(r.entitlementKey)) return false;
    if (cleanCat === "ENSEMBLES" && r.entitlementKey !== "ENSEMBLE_SUBSCRIPTION") return false;
    if (cleanCat === "RENEWAL" && r.requestKind !== REQUEST_KINDS.RENEWAL) return false;
    if (cleanCat === "RENEWAL_PENDING" && !(r.requestKind === REQUEST_KINDS.RENEWAL && r.status === "PENDING")) return false;
    if (cleanCat === "ATLAS" && !isAtlasEntitlementKey(r.entitlementKey)) return false;
    if (cleanCat === "ACTIVE" && r.status !== "ACTIVE") return false;
    if (cleanCat === "PENDING" && r.status !== "PENDING") return false;
    if (cleanCat === "REJECTED" && r.status !== "REJECTED") return false;
    if (cleanCat === "EXPIRING_SOON" && !r.isExpiringSoon) return false;
    if (cleanCat === "EXPIRED" && r.status !== "EXPIRED") return false;
    if (cleanCat === "PERMANENT" && r.tier !== MEMBERSHIP_TIERS.PERMANENT) return false;
    if (cleanCat === "SUBSCRIPTION_30D" && r.tier !== MEMBERSHIP_TIERS.SUBSCRIPTION_30D) return false;
    if (cleanCat === "SUB_AND_APPROVAL" && r.tier !== MEMBERSHIP_TIERS.SUB_AND_APPROVAL) return false;

    if (cleanEntitlement && cleanEntitlement !== "ALL" && r.entitlementKey !== cleanEntitlement) return false;
    if (cleanPillar && cleanPillar !== "ALL" && r.pillarId !== cleanPillar) return false;
    if (cleanBandCat && cleanBandCat !== "all" && r.categoryId !== cleanBandCat) return false;
    if (cleanSubCat && cleanSubCat !== "all" && r.subCategoryId !== cleanSubCat) return false;
    if (cleanAge && cleanAge !== "ALL" && r.ageGroupKey !== cleanAge) return false;
    if (cleanReqKind && cleanReqKind !== "ALL" && r.requestKind !== cleanReqKind) return false;
    if (cleanPathId && r.ensemblePathId.toLowerCase() !== cleanPathId && r.targetRef.toLowerCase() !== cleanPathId) return false;

    if (cleanSt !== "ALL" && cleanSt !== "" && r.status !== cleanSt) return false;

    if (cleanQ) {
      const hay = `${r.firstName} ${r.lastName} ${r.userName} ${r.userPhone} ${r.entitlementTitleFa} ${r.entitlementKey} ${r.requestKindLabelFa} ${r.requestNote} ${r.ensemblePathId} ${r.pillarTitle} ${r.categoryTitle} ${r.subCategoryTitle} ${r.ageGroupTitleFa} ${r.pathBreadcrumbFa}`.toLowerCase();
      if (!hay.includes(cleanQ)) return false;
    }
    return true;
  });

  filtered.sort((a, b) => {
    switch (cleanSort) {
      case "oldest":
        return Number(a.createdAtMs || 0) - Number(b.createdAtMs || 0);
      case "type":
        return String(a.requestKind || "").localeCompare(String(b.requestKind || "")) || (Number(b.createdAtMs || 0) - Number(a.createdAtMs || 0));
      case "status":
        return String(a.status || "").localeCompare(String(b.status || "")) || (Number(b.createdAtMs || 0) - Number(a.createdAtMs || 0));
      case "newest":
      default:
        return Number(b.updatedAtMs || b.createdAtMs || 0) - Number(a.updatedAtMs || a.createdAtMs || 0);
    }
  });

  // Per-user subscription countdown lookup for Phone Management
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
        effectiveUiStatus: r.effectiveUiStatus,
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
    ensembleCounts,
    ensembleCatalog: getBandHierarchyCatalog(),
    byUserCountdown,
    auditLogs: state.unifiedMembershipAuditLogs.slice(0, 100),
    serverTimeMs: nowMs,
  };
}

