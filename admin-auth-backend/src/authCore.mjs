import crypto from "node:crypto";
import dns from "node:dns/promises";
import fs from "node:fs";
import net from "node:net";
import path from "node:path";
import bcrypt from "bcryptjs";
import { PgStoreError } from "./pgStore.mjs";
import {
  CENTRAL_REQUEST_SECTIONS,
  FULL_ADMIN_SECTIONS,
  collectAllUnifiedRequests,
  computeFullAdminLiveStats,
  ensureFullAdminState,
  findSubBranchByKey,
  isValidPageCmsKey,
  mutateCentralRequest,
  sanitizePageCmsConfig,
} from "./fullAdminCatalog.mjs";
import {
  stripSensitiveIdentityFields,
  verifyIdentityRecoveryFlow,
} from "./recoveryModule.mjs";
import { normalizeWorkshopRecord } from "./workshopNormalization.mjs";
import {
  buildPublicStructurePayload,
  deleteDraftNode,
  ensureAppStructureState,
  getAdminStructurePayload,
  publishAppStructure,
  rollbackAppStructure,
  saveDraftStructure,
  upsertDraftNode,
} from "./appStructureModule.mjs";
import {
  applyApprovalValidityDates,
  applyRenewalValidityDates,
  buildSectionAuditEntry,
  canAdminManageSection,
  canAdminViewApplicantPii,
  evaluateSectionMembershipExpiry,
  formatSectionMembershipRecord,
  hasActiveMembershipInSection,
  mapActionToStatus,
  normalizeSectionStatus,
  normalizeSectionType,
  parseValidityEpochMs,
  partitionSectionMemberships,
  THIRTY_DAYS_MS,
} from "./sectionMembershipModule.mjs";
import {
  buildAdminAnalyticsReport,
  buildDynamicStructureCatalog,
  buildMembershipDetailDossier,
  buildMembershipsCsv,
  buildUnifiedXlsxDataset,
  canonicalStructureId,
  collectUnifiedMembershipRecords,
  queryUnifiedMemberships,
} from "./unifiedAdminModule.mjs";
import {
  addBargRizanVideoComment,
  deleteBargRizanVideoComment,
  enrichArchiveVideosConfigWithEngagement,
  enrichMediaListWithEngagement,
  listBargRizanVideoComments,
  listBargRizanVideos,
  recordBargRizanVideoShare,
  recordBargRizanVideoView,
  resolveVideoTimestampMs,
  stampArchiveVideoTimestamps,
  toggleBargRizanVideoLike,
  toggleBargRizanVideoSave,
} from "./bargRizanVideoModule.mjs";
import {
  buildOunBaManStatePayload,
  createOunBaManComment,
  createOunBaManSubmittedNeed,
  deleteOunBaManComment,
  deleteOunBaManNeed,
  deleteOunBaManParticipation,
  deleteOunBaManVideo,
  ensureOunBaManStore,
  getOunBaManNeedDetail,
  listOunBaManNeedsQuery,
  listOunBaManParticipationsQuery,
  listOunBaManSubmittedNeeds,
  moderateOunBaManComment,
  patchOunBaManNeed,
  patchOunBaManVideo,
  sanitizeOunBaManConfig,
  submitOunBaManParticipation,
  updateOunBaManParticipation,
  updateOunBaManSubmittedNeed,
  upsertOunBaManNeed,
  upsertOunBaManVideo,
} from "./ounBaManModule.mjs";
import {
  buildUserDataHubDashboard,
  buildUserDataHubDossier,
  buildUserDataHubExportDataset,
  canAccessUserDataHub,
  exportUserDataHubXlsx as exportUserDataHubXlsxPure,
  queryUserDataHubSection,
  queryUserDataHubUsers,
  recordUserDataHubAudit,
  USER_DATA_HUB_SECTIONS,
} from "./userDataHubModule.mjs";
import {
  buildBtmoLockedErrorForEvent,
  listAdminPerformerApplications as listAdminPerformerApplicationsPure,
  listBtmoSyncLogs as listBtmoSyncLogsPure,
  listMyPerformerApplications as listMyPerformerApplicationsPure,
  normalizeGatedEventKey,
  resolveUserBtmoMembershipGate,
  retryBtmoMembershipSyncLog as retryBtmoMembershipSyncLogPure,
  reviewEventPerformerApplication as reviewEventPerformerApplicationPure,
  submitEventPerformerApplication as submitEventPerformerApplicationPure,
} from "./btmoEventGateModule.mjs";
import {
  buildAdminMemberDossier as buildAdminMemberDossierPure,
  buildAdminMembersDirectory as buildAdminMembersDirectoryPure,
  evaluateSpaceBtmoAccess,
  isBtmoGatedCommunitySpace,
} from "./btmoCommunityGateModule.mjs";
import {
  applyAdminMembershipAction,
  APPROVAL_REQUIRED_EVENT_ROLE_KEYS,
  CHAIR_EXPERT_ROLE_KEYS,
  createUnifiedMembershipRequest,
  evaluateEventRoleFeatureAccess,
  evaluateUserAccess,
  GUEST_OPEN_SECTIONS,
  isAtlasEntitlementKey,
  isOpenGuestEntitlement,
  listUnifiedMembershipsForAdmin,
  listUnifiedMembershipsForUser,
  MEMBERSHIP_ACCESS_CATALOG,
  OPEN_EVENT_ROLE_KEYS,
  resolveEventRoleEntitlement,
  runMembershipLifecycleSweep,
  SUBSCRIPTION_EXPIRY_WARNING_TEXT,
} from "./unifiedMembershipModule.mjs";
import {
  AUDIO_MODERATION_ACTIONS,
  AUDIO_ROOM_ACCESS_LEVELS,
  buildActorInfo,
  buildSfuSessionCredentials,
  canManageAudioRoom,
  evaluateRoomJoinAuthorization,
  formatAudioParticipant,
  formatAudioRoom,
  resolveIceConfigFromEnv,
  resolveIceServersFromEnv,
  syncLiveKitParticipantPermissions,
} from "./audioRoomModule.mjs";
import {
  TICKET_PRIORITIES,
  TICKET_STATUSES,
  buildUnifiedCrmMembers,
  canAdminManageTargetMembership,
  canAdminManageTargetedNotifications,
  canAdminManageTickets,
  canAdminMutateUserAccount,
  canAdminViewCrmMembers,
  doesMemberMatchNotificationTarget,
  doesNotificationHaveTargeting,
  filterAndSortCrmMembers,
  findDuplicatePhoneGroups,
  formatTicketForAdmin,
  formatTicketForUser,
  hasAdminPermission,
  mergeDuplicateUserAccounts,
  normalizeMembershipStatus,
  queryAdminTickets,
} from "./adminCrmModule.mjs";
import {
  APP_UPDATE_LIFECYCLE_STATES,
  APP_UPDATE_SCHEDULE_MODES,
  DEFAULT_UPDATE_MAIN_MESSAGE,
  applyDueScheduledRelease,
  buildDefaultDraftConfig,
  buildDefaultUpdateAudio,
  buildDefaultUpdateCopy,
  buildDefaultUpdateVideo,
  canAdminManageAppUpdates,
  deriveLifecycleState,
  listBuiltInUpdateVideoPresets,
  mergeCustomUpdateVideo,
  recordAppUpdateTelemetryEvent,
  sanitizeCustomUpdateVideos,
  sanitizeDraftConfig,
  sanitizeUpdateAudioSettings,
  sanitizeUpdateCopy,
  sanitizeUpdateVideoSettings,
  summarizeAppUpdateTelemetry,
  validateUpdateMediaPayload,
} from "./appUpdateCenterModule.mjs";
import {
  TEAM_FORUM_PERMISSION_KEY,
  TEAM_FORUM_PUBLIC_INFO,
  TEAM_FORUM_ROOM_ID,
  applyTeamForumMemberAction,
  enrichTeamForumMemberRecord,
  hasImplicitTeamForumRoleAccess,
  isTeamForumRoom,
  lookupTeamForumCandidateUsers,
  normalizeTeamForumAccessConfig,
  resolveCanonicalAccount,
} from "./teamForumAccessModule.mjs";
import {
  COMMUNITY_ROLES,
  COMMUNITY_ROLE_RANK,
  canActOnTargetRole,
  isManagerChatRoomId,
} from "./socialSpaceModule.mjs";
import * as socialSpaces from "./socialSpaceHandlers.mjs";
import * as socialEvents from "./socialEventModule.mjs";
import {
  deleteBtmoCenter,
  deleteBtmoDisplayItem,
  deleteBtmoIndividual,
  ensureBtmoNetworkState,
  getAdminBtmoWorkspace,
  getBtmoPublicOverview,
  getMyBtmoStatus,
  manageBtmoSubscription,
  reorderBtmoCenters,
  requestBtmoIndividualDeletion,
  reviewBtmoRequest,
  runBtmoLifecycleSweep,
  saveBtmoCenter,
  saveBtmoDisplayConfig,
  saveBtmoIndividual,
  submitBtmoRequest,
} from "./btmoNetworkModule.mjs";
import {
  buildApplicantProfileSnapshot,
  computeProfileState,
  migrateLegacyProfilesAndSnapshots,
  normalizeOptionalProfileFields,
  resolveSubmittedContact,
  stripNationalIdKeys,
  syncUserProfileFromSubmission,
} from "./profileModule.mjs";
import {
  classifyPortalRequest,
  summarizeRequestCategories,
} from "./requestCategoryModule.mjs";

const BCRYPT_ROUNDS = 10;
const MAX_FAILED_ATTEMPTS = 5;
const LOCKOUT_MS = 15 * 60 * 1000;
const SESSION_TTL_MS = 365 * 24 * 60 * 60 * 1000;

export const ADMIN_ROLES = ["Owner", "Admin", "Content Manager", "Org Manager"];
export const USER_ROLES = ["USER", "STUDENT", "AMBASSADOR", "ORG_MANAGER", "Admin", "Owner"];
export const SELF_REGISTER_ROLES = ["USER", "STUDENT"];
export const ADMIN_ACCOUNT_STATUSES = Object.freeze(["ACTIVE", "INACTIVE", "SUSPENDED"]);
export const PRIMARY_OWNER_IDENTITY = Object.freeze({
  id: "owner_primary_admin",
  username: "admin",
  fullName: "soheildolatmandi",
  phone: "09189282867",
  role: "Owner",
});
export const ADMIN_TIER_RANK = Object.freeze({
  PRIMARY_OWNER: 100,
  SECONDARY_OWNER: 85,
  ADMIN: 70,
  ORG_MANAGER: 50,
  CONTENT_MANAGER: 30,
  USER: 10,
});
export const ADMIN_PERMISSION_KEYS = [
  "PAGES", "ARTISTS", "MEDIA", "EVENTS",
  "EVENTS_VIEW", "EVENTS_CREATE", "EVENTS_EDIT", "EVENTS_PUBLISH", "EVENTS_POSTERS", "EVENTS_DELETE", "EVENT_CATEGORIES",
  "VENUES", "CAMPAIGNS", "REQUESTS", "TIMERS", "CHAIRS", "USERS", "CHAT", TEAM_FORUM_PERMISSION_KEY,
];
export const ANGELS_STATUSES = ["NONE", "PENDING", "APPROVED", "REJECTED"];
export const USER_POSITIONS = ["PUBLIC", "SPECIALIZED", "ATLAS", "ANGELS"];
export const MEMBERSHIP_STATUSES = ["PENDING", "APPROVED", "REJECTED", "SUSPENDED"];
export const REQUEST_STATUSES = [
  "NEW", "SUBMITTED", "PENDING_REVIEW", "REVIEWED", "REVIEWING",
  "NEEDS_INFO", "NEEDS_REVISION", "WAITLISTED",
  "APPROVED", "COMPLETED", "REJECTED", "CANCELLED",
  "SUSPENDED", "RESOLVED", "CLOSED",
];

const USER_EDITABLE_REQUEST_STATUSES = new Set([
  "NEW", "SUBMITTED", "NEEDS_INFO", "NEEDS_REVISION",
]);
const USER_CANCELLABLE_REQUEST_STATUSES = new Set([
  "NEW", "SUBMITTED", "PENDING_REVIEW", "REVIEWING", "NEEDS_INFO", "NEEDS_REVISION", "WAITLISTED",
]);

export const DEFAULT_CLUB_VENUES = Object.freeze([
  {
    id: "venue_club_traditional",
    venueType: "CLUB",
    genreKey: "traditional",
    name: "کلوب سنتی",
    activityType: "کلوب تخصصی ردیف و سازهای اصیل",
    address: "کرمانشاه — بخش کلوب‌های MOK",
    capacity: "",
    styles: "ردیف‌دستگاهی، تار، سنتور، دف و آواز اصیل",
    upcomingPrograms: "",
    description: "",
    active: true,
  },
  {
    id: "venue_club_pop",
    venueType: "CLUB",
    genreKey: "pop",
    name: "کلوب پاپ",
    activityType: "کلوب ترانه، ملودی و تنظیم معاصر",
    address: "کرمانشاه — بخش کلوب‌های MOK",
    capacity: "",
    styles: "پاپ معاصر، کیبورد، گیتار، آواز پاپ",
    upcomingPrograms: "",
    description: "",
    active: true,
  },
  {
    id: "venue_club_rock",
    venueType: "CLUB",
    genreKey: "rock",
    name: "کلوب راک",
    activityType: "کلوب گروه‌ها و بندهای آلترناتیو و راک",
    address: "کرمانشاه — پلاتوی بندهای مستقل",
    capacity: "",
    styles: "راک، آلترناتیو، گیتار الکتریک، بیس و درامز",
    upcomingPrograms: "",
    description: "",
    active: true,
  },
  {
    id: "venue_club_classic",
    venueType: "CLUB",
    genreKey: "classic",
    name: "کلوب کلاسیک",
    activityType: "کلوب آنسامبل و موسیقی مجلسی",
    address: "کرمانشاه — پلاتوی آنسامبل کلاسیک",
    capacity: "",
    styles: "کوارتت زهی، پیانو، فلوت و رپرتوار کلاسیک",
    upcomingPrograms: "",
    description: "",
    active: true,
  },
  {
    id: "venue_club_fusion",
    venueType: "CLUB",
    genreKey: "fusion",
    name: "کلوب تلفیقی",
    activityType: "کلوب موسیقی تلفیقی، تجربه و ترکیب سازهای ایرانی و مدرن",
    address: "کرمانشاه — بخش کلوب‌های MOK",
    capacity: "",
    styles: "تلفیقی، جز-ایرانی، پرکاشن، گیتار، تار و سازهای الکترونیک",
    upcomingPrograms: "",
    description: "",
    active: true,
  },
  {
    id: "venue_club_folk",
    venueType: "CLUB",
    genreKey: "folk",
    name: "کلوب محلی",
    activityType: "کلوب موسیقی نواحی، مقامی و فولکلور",
    address: "کرمانشاه — بخش کلوب‌های MOK",
    capacity: "",
    styles: "مقامی، تنبور، دیوان، دوتار، سرنا، دهل و نغمه‌های محلی",
    upcomingPrograms: "",
    description: "",
    active: true,
  },
]);

// Authoritative registry of designated MOK leadership accounts (verified server-side only; zero hardcoded credentials).
export const DESIGNATED_PRIVILEGED_ACCOUNTS = Object.freeze({
  "09189282867": Object.freeze({
    fullName: "سهیل دولتمندی",
    role: "Owner",
    roleLabel: "مالک",
    permissions: Object.freeze(["ALL"]),
  }),
  "09183596901": Object.freeze({
    fullName: "زهرا آرام",
    role: "Admin",
    roleLabel: "مدیر / ادمین",
    permissions: Object.freeze(["PAGES", "ARTISTS", "MEDIA", "EVENTS", "VENUES", "CAMPAIGNS", "REQUESTS", "TIMERS", "CHAIRS", "CHAT"]),
  }),
});

export function roleToPersianLabel(role) {
  switch (String(role || "").trim()) {
    case "Owner":
    case "OWNER":
      return "مالک";
    case "Admin":
    case "ADMIN":
      return "مدیر / ادمین";
    case "Content Manager":
    case "EDITOR":
      return "مدیر محتوا";
    case "Org Manager":
    case "ORG_MANAGER":
      return "مدیر تشکل";
    case "AMBASSADOR":
      return "سفیر MOK";
    case "STUDENT":
      return "هنرجو / دانش‌آموز";
    default:
      return "کاربر عادی";
  }
}

export function getAdminRoleRank(role, isPrimaryOwner = false) {
  if (isPrimaryOwner) return ADMIN_TIER_RANK.PRIMARY_OWNER;
  switch (String(role || "").trim()) {
    case "Owner":
    case "OWNER":
      return ADMIN_TIER_RANK.SECONDARY_OWNER;
    case "Admin":
    case "ADMIN":
      return ADMIN_TIER_RANK.ADMIN;
    case "Org Manager":
    case "ORG_MANAGER":
      return ADMIN_TIER_RANK.ORG_MANAGER;
    case "Content Manager":
    case "EDITOR":
      return ADMIN_TIER_RANK.CONTENT_MANAGER;
    default:
      return ADMIN_TIER_RANK.USER;
  }
}

export function normalizeAdminAccountStatus(rawStatus, isRevoked = false) {
  const s = String(rawStatus || "").trim().toUpperCase();
  if (s === "SUSPENDED") return "SUSPENDED";
  if (s === "INACTIVE" || s === "REVOKED" || isRevoked) return "INACTIVE";
  return "ACTIVE";
}

export function sanitizeAuditMetadata(raw) {
  const SENSITIVE_KEYS = new Set([
    "password", "newpassword", "confirmpassword", "oldpassword", "currentpassword",
    "passwordhash", "initialpassword", "initialpassworddigest", "token", "secret",
    "tokensecret", "internaltokensecret", "nationalcode", "nationalid", "authorization",
    "pin", "personalpin", "pinhash", "personalpinhash", "currentpin", "newpin",
    "assignedpin", "assignedpinonce", "resetpin", "confirmpin",
  ]);
  const cleanVal = (val, depth = 0) => {
    if (depth > 3) return "[truncated]";
    if (val === null || val === undefined) return "";
    if (typeof val === "boolean" || typeof val === "number") return val;
    if (typeof val === "string") return val.slice(0, 200);
    if (Array.isArray(val)) return val.slice(0, 20).map((item) => cleanVal(item, depth + 1));
    if (typeof val === "object") {
      const out = {};
      for (const [k, v] of Object.entries(val).slice(0, 25)) {
        if (SENSITIVE_KEYS.has(String(k).toLowerCase())) {
          out[k] = "[REDACTED]";
        } else {
          out[k] = cleanVal(v, depth + 1);
        }
      }
      return out;
    }
    return String(val).slice(0, 200);
  };
  if (!raw || typeof raw !== "object" || Array.isArray(raw)) return {};
  return cleanVal(raw, 0);
}

export function defaultPermissionsForAdminRole(role) {
  switch (role) {
    case "Owner":
      return ["ALL"];
    case "Admin":
      return ["PAGES", "ARTISTS", "MEDIA", "EVENTS", "VENUES", "CAMPAIGNS", "REQUESTS", "TIMERS", "CHAIRS", "CHAT", "USERS"];
    case "Org Manager":
      return ["EVENTS", "REQUESTS", "CHAIRS"];
    default:
      return ["PAGES"];
  }
}

export function generateSixDigitCode() {
  return String(crypto.randomInt(100000, 1000000));
}

export function isSafeHttpUrl(raw) {
  const s = String(raw || "").trim();
  if (!s) return true;
  if (/^(javascript|data|vbscript|file):/i.test(s)) return false;
  return /^https?:\/\/.+/i.test(s);
}

export function isSafePosterImageUrl(raw) {
  const s = String(raw || "").trim();
  if (!s) return true;
  if (/^(javascript|data|vbscript|file):/i.test(s)) return false;
  if (/\.(svg|html?|js|mjs|exe|sh|bat|php|apk)(\?|#|$)/i.test(s)) return false;
  return /^https?:\/\/.+/i.test(s) || /^content:\/\/.+/.test(s) || /^file:\/\/.+\.(jpe?g|png|webp)$/i.test(s);
}

export function isSafeUpdateDownloadUrl(raw) {
  const s = String(raw || "").trim();
  if (!s) return true;
  if (/^(javascript|data|vbscript|file|content|intent):/i.test(s)) return false;
  if (/^\/api\/app\/releases\/[A-Za-z0-9._-]+\/download$/.test(s)) return true;
  if (/^https:\/\/.+/i.test(s)) return true;
  return /^http:\/\/(5\.160\.203\.192(:\d+)?|localhost(:\d+)?|127\.0\.0\.1(:\d+)?|10\.0\.2\.2(:\d+)?)(\/.*)?$/i.test(s);
}

export function normalizeNotificationCategory(raw) {
  const clean = String(raw || "ANNOUNCEMENT").trim().toUpperCase().slice(0, 60);
  if (clean === "UPDATE" || clean === "APP_UPDATE") return "APP_UPDATE";
  return clean || "ANNOUNCEMENT";
}

function hasEffectivePermission(perms, requiredPermission) {
  if (!requiredPermission) return true;
  if (perms.includes("ALL")) return true;
  if (perms.includes(requiredPermission)) return true;
  if (requiredPermission.startsWith("EVENTS_") && perms.includes("EVENTS")) return true;
  if (requiredPermission === "TIMERS" && perms.includes("EVENTS")) return true;
  return false;
}

export function hashPassword(plainText) {
  if (typeof plainText !== "string" || plainText.length === 0) {
    throw new Error("Password must be a non-empty string");
  }
  return bcrypt.hashSync(plainText, BCRYPT_ROUNDS);
}

export function verifyPassword(plainText, encodedHash) {
  if (typeof plainText !== "string" || typeof encodedHash !== "string" || !encodedHash) {
    return false;
  }
  if (encodedHash.startsWith("$2a$") || encodedHash.startsWith("$2b$") || encodedHash.startsWith("$2y$")) {
    return bcrypt.compareSync(plainText, encodedHash);
  }
  return false;
}

export function normalizeDigits(raw) {
  return String(raw || "")
    .replace(/[۰-۹]/g, (ch) => String(ch.charCodeAt(0) - 0x06F0))
    .replace(/[٠-٩]/g, (ch) => String(ch.charCodeAt(0) - 0x0660));
}

export const PIN_MAX_FAILED_ATTEMPTS = 5;
export const PIN_LOCKOUT_MS = 15 * 60 * 1000;
export const PIN_VIEW_LIMITATION_NOTE =
  "پین شخصی به‌صورت یک‌طرفه (هش‌شده با bcrypt و نمک تصادفی) ذخیره می‌شود و متن اصلی آن قابل بازیابی یا نمایش مجدد نیست. می‌توانید پین خود را بررسی، تغییر یا غیرفعال کنید.";

export function validatePersonalPin(rawPin) {
  const clean = normalizeDigits(rawPin).trim();
  if (!/^\d{4,8}$/.test(clean)) {
    return {
      ok: false,
      code: "INVALID_PIN_FORMAT",
      message: "پین شخصی باید شامل ۴ تا ۸ رقم عددی باشد.",
    };
  }
  if (/^(\d)\1+$/.test(clean)) {
    return {
      ok: false,
      code: "WEAK_PIN",
      message: "پین شخصی نباید شامل ارقام کاملاً تکراری باشد.",
    };
  }
  if ("0123456789".includes(clean) || "9876543210".includes(clean)) {
    return {
      ok: false,
      code: "WEAK_PIN",
      message: "پین شخصی نباید یک توالی ساده مانند ۱۲۳۴ باشد.",
    };
  }
  return { ok: true, pin: clean };
}

export function buildSafePinStatus(user, nowMs = Date.now()) {
  const hasPin = Boolean(user && user.pinEnabled && typeof user.personalPinHash === "string" && user.personalPinHash.length > 0);
  const lockedUntilRaw = String(user?.pinLockedUntil || "");
  const lockedUntilMs = lockedUntilRaw ? (Date.parse(lockedUntilRaw) || 0) : 0;
  const isLocked = lockedUntilMs > nowMs;
  const failed = isLocked ? PIN_MAX_FAILED_ATTEMPTS : Math.max(0, Number(user?.pinFailedAttempts || 0));
  const attemptsRemaining = Math.max(0, PIN_MAX_FAILED_ATTEMPTS - failed);
  return {
    hasPin,
    pinEnabled: hasPin,
    pinUpdatedAt: String(user?.pinUpdatedAt || ""),
    pinUpdatedBy: String(user?.pinUpdatedBy || ""),
    isLocked,
    pinLockedUntil: isLocked ? lockedUntilRaw : "",
    retryAfterSeconds: isLocked ? Math.ceil((lockedUntilMs - nowMs) / 1000) : 0,
    attemptsRemaining,
    viewSupported: false,
    viewLimitationNote: PIN_VIEW_LIMITATION_NOTE,
  };
}


export function isStrictIranianMobile(rawPhone) {
  const digits = normalizeDigits(rawPhone)
    .replace(/[\s\-()]/g, "")
    .replace(/^\+98/, "0")
    .replace(/^0098/, "0");
  return /^09\d{9}$/.test(digits) ? digits : null;
}

export function normalizePhone(rawPhone) {
  const digits = normalizeDigits(rawPhone)
    .replace(/[\s\-()]/g, "")
    .replace(/^\+98/, "0")
    .replace(/^0098/, "0");
  if (!/^09\d{9}$/.test(digits) && !/^\d{10,15}$/.test(digits)) {
    return null;
  }
  return digits;
}

const PUBLIC_GUEST_REQUEST_TYPES = new Set([
  "MEMBERSHIP",
  "CLUB_MEMBERSHIP",
  "SPECIALIZED_CLUB_MEMBER",
  "CHAIR_RESEARCHER",
  "RESEARCHER",
  "FREE_THINKING_CHAIRS",
  "CHAIR_SPEAKER",
  "CHAIR_AMBASSADOR",
  "AMBASSADOR",
  "AMBASSADOR_APPLICATION",
  "AMBASSADOR_LIAISON",
  "ANGELS",
  "GOLDEN_ANGELS",
  "GOLDEN_ANGELS_PORTAL",
  "ATLAS",
  "POSITION_ATLAS",
  "ATLAS_PORTAL",
  "WORKSHOP",
  "WORKSHOP_REG",
  "ARC_MUSIC",
  "ART_MUSIC",
  "MUSIC_CLINIC",
  "CLINIC_MUSIC",
  "CLINIC_CHAIR_SPEAKER",
  "CLINIC_MUSIC_NIGHTS_PERFORMER",
  "BAND_PATH",
  "ENSEMBLE",
  "ENSEMBLE_SUBSCRIPTION",
  "CAMPAIGN",
  "CAMPAIGN_REG",
  "OUN_BA_MAN",
  "OUN_BA_MAN_COMMITMENT",
  "CITY_NEED",
  "NO_WINNER_CONTEST",
  "EVENT_SPECTATOR",
  "EVENT_PARTICIPANT",
  "EVENT",
  "PANJEREH",
  "MUSIC_NIGHTS",
  "CONTACT",
  "SUGGESTION",
  "CRITICISM",
  "TALENT_PLAN",
  "SKILL_CENTER",
  "MUSIC_SERVICE",
  "STUDENT_ONBOARDING",
  "CREATE_ORGANIZATION",
  "GENERAL",
]);

function generateRequestTrackingCode() {
  const alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
  const bytes = crypto.randomBytes(8);
  let suffix = "";
  for (let i = 0; i < 8; i++) {
    suffix += alphabet[bytes[i] % alphabet.length];
  }
  return `MOK-${suffix}`;
}

function resolveRequestSourceModule(requestType) {
  const t = String(requestType || "GENERAL").trim().toUpperCase();
  if (t.includes("AMBASSADOR")) return "AMBASSADOR";
  if (t.includes("ANGEL")) return "GOLDEN_ANGELS";
  if (t.includes("ATLAS")) return "ATLAS";
  if (t.includes("WORKSHOP")) return "WORKSHOPS";
  if (t.includes("ARC_MUSIC") || t.includes("ART_MUSIC") || t.includes("TALENT")) return "ARC_MUSIC";
  if (t.includes("CLINIC")) return "MUSIC_CLINIC";
  if (t.includes("BAND") || t.includes("ENSEMBLE")) return "ENSEMBLES";
  if (t.includes("CITY_NEED")) return "CITY_NEEDS";
  if (t.includes("OUN_BA_MAN") || t.includes("CAMPAIGN")) return "CAMPAIGNS";
  if (t.includes("CHAIR") || t.includes("RESEARCHER")) return "FREE_THINKING_CHAIRS";
  if (t.includes("NO_WINNER") || t.includes("BIBARANDEH")) return "NO_WINNER_CONTEST";
  if (t.includes("PANJEREH") || t.includes("MUSIC_NIGHTS") || t.includes("EVENT")) return "EVENTS";
  if (t.includes("CLUB") || t.includes("ORG")) return "CLUBS";
  if (t.includes("MEMBERSHIP")) return "MEMBERSHIP";
  if (t.includes("SUGGESTION")) return "SUGGESTIONS";
  if (t.includes("CRITICISM")) return "CRITICISM";
  return "CONTACT";
}

function sanitizeAmbassadorLiaisons(rawLiaisons) {
  if (!Array.isArray(rawLiaisons)) return { ok: true, liaisons: [] };
  if (rawLiaisons.length > 10) {
    return { ok: false, status: 400, code: "TOO_MANY_LIAISONS", message: "حداکثر ۱۰ رابط همزمان مجاز است." };
  }
  const clean = [];
  for (const entry of rawLiaisons) {
    if (!entry || typeof entry !== "object") continue;
    const firstName = String(entry.firstName || "").trim().slice(0, 80);
    const lastName = String(entry.lastName || "").trim().slice(0, 80);
    const fullName = (String(entry.fullName || "").trim() || `${firstName} ${lastName}`.trim()).slice(0, 120);
    const phone = normalizePhone(entry.phone || "") || String(entry.phone || "").trim().slice(0, 40);
    const relation = String(entry.relation || entry.role || "").trim().slice(0, 80);
    const notes = String(entry.notes || "").trim().slice(0, 400);
    if (!fullName && !phone) continue;
    if (fullName && fullName.length < 2) {
      return { ok: false, status: 400, code: "INVALID_LIAISON_NAME", message: "نام هر رابط باید حداقل ۲ کاراکتر باشد." };
    }
    if (phone && !normalizePhone(phone)) {
      return { ok: false, status: 400, code: "INVALID_LIAISON_PHONE", message: "شماره تماس یکی از رابط‌ها معتبر نیست." };
    }
    clean.push({
      id: String(entry.id || `lia_${crypto.randomBytes(4).toString("hex")}`).slice(0, 64),
      firstName,
      lastName,
      fullName,
      phone,
      relation,
      notes,
    });
  }
  return { ok: true, liaisons: clean };
}

function sanitizeRequestForUser(record) {
  if (!record || typeof record !== "object") return null;
  const copy = stripNationalIdKeys(record);
  delete copy.internalNote;
  delete copy.atlasRestrictedRef;
  delete copy.maskedNationalId;
  delete copy.restrictedNationalId;
  delete copy.claimOtpHash;
  delete copy.claimOtpSalt;
  delete copy.claimOtpExpiresAt;
  delete copy.claimOtpAttempts;
  return {
    ...copy,
    trackingCode: String(copy.trackingCode || copy.id || ""),
    sourceModule: String(copy.sourceModule || resolveRequestSourceModule(copy.requestType)),
    publicResponse: String(copy.publicResponse || copy.reviewNotes || ""),
    reviewNotes: String(copy.publicResponse || copy.reviewNotes || ""),
    liaisons: Array.isArray(copy.liaisons) ? copy.liaisons : [],
  };
}

function maskPhoneNumber(rawPhone) {
  const digits = String(rawPhone || "").replace(/\D/g, "");
  if (digits.length < 6) return "****";
  return `${digits.slice(0, 4)}***${digits.slice(-2)}`;
}

const ALLOWED_REQUEST_ATTACHMENT_MIMES = new Set([
  "application/pdf",
  "application/msword",
  "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
  "image/jpeg",
  "image/jpg",
  "image/png",
  "image/webp",
]);

const FAKE_GUEST_NAMES = new Set(["مهمان", "mok", "مهمان mok", "کاربر مهمان", "بازدیدکننده مهمان mok", "بازدیدکننده مهمان"]);

function isFakeGuestName(raw) {
  const clean = String(raw || "").trim().toLowerCase().replace(/\s+/g, " ");
  return !clean || FAKE_GUEST_NAMES.has(clean);
}

function sanitizeRequestAttachments(rawAttachments) {
  if (!Array.isArray(rawAttachments)) return { ok: true, attachments: [] };
  if (rawAttachments.length > 6) {
    return { ok: false, status: 400, code: "TOO_MANY_ATTACHMENTS", message: "حداکثر ۶ فایل پیوست مجاز است." };
  }
  const clean = [];
  for (const entry of rawAttachments) {
    if (!entry || typeof entry !== "object") continue;
    const rawUrl = String(entry.url || "").trim();
    const isSafeUrl =
      rawUrl.startsWith("/api/portal/media/") ||
      rawUrl.startsWith("https://") ||
      rawUrl.startsWith("http://");
    if (!rawUrl || !isSafeUrl) {
      return { ok: false, status: 400, code: "INVALID_ATTACHMENT_URL", message: "نشانی فایل پیوست معتبر نیست." };
    }
    const lowerUrl = rawUrl.toLowerCase();
    if (lowerUrl.startsWith("javascript:") || lowerUrl.startsWith("data:") || lowerUrl.includes("..")) {
      return { ok: false, status: 400, code: "INVALID_ATTACHMENT_URL", message: "نشانی فایل پیوست غیرمجاز است." };
    }
    const mimeType = String(entry.mimeType || "").trim().toLowerCase();
    if (mimeType && !ALLOWED_REQUEST_ATTACHMENT_MIMES.has(mimeType)) {
      return { ok: false, status: 400, code: "INVALID_ATTACHMENT_MIME", message: "فرمت فایل پیوست مجاز نیست. فقط PDF، Word و تصاویر مجاز هستند." };
    }
    const sizeBytes = Number(entry.sizeBytes || 0);
    if (!Number.isFinite(sizeBytes) || sizeBytes < 0 || sizeBytes > 5 * 1024 * 1024) {
      return { ok: false, status: 400, code: "INVALID_ATTACHMENT_SIZE", message: "حجم هر فایل پیوست باید حداکثر ۵ مگابایت باشد." };
    }
    const name = String(entry.name || "attachment").replace(/[\\/:*?"<>|\r\n]/g, "_").trim().slice(0, 120) || "attachment";
    const kind = String(entry.kind || "DOCUMENT").trim().toUpperCase().slice(0, 32);
    const mediaId = String(entry.mediaId || "").trim().slice(0, 120);
    clean.push({
      id: mediaId || `att_${crypto.randomBytes(4).toString("hex")}`,
      mediaId,
      name,
      mimeType: mimeType || "application/octet-stream",
      sizeBytes: Math.round(sizeBytes),
      kind,
      url: rawUrl.slice(0, 512),
    });
  }
  return { ok: true, attachments: clean };
}

export function sanitizePublicProfileMeta(meta) {
  if (!meta || typeof meta !== "object" || Array.isArray(meta)) return {};
  const copy = { ...meta };
  delete copy.nationalId;
  delete copy.national_id;
  delete copy.nationalCode;
  delete copy.nationalIdDigest;
  return copy;
}

export function stripLegacyNationalIdFromStoreState(state) {
  if (!state || typeof state !== "object") return { removedFields: 0 };
  const nidKeys = [
    "nationalId",
    "national_id",
    "nationalCode",
    "national_code",
    "nationalIdDigest",
    "iranian_national_id",
    "iranianNationalId",
    "melliCode",
    "codeMelli",
    "code_melli",
    "kodMelli",
    "kod_melli",
    "shenaseMelli",
    "shenase_melli",
    "maskedNationalId",
    "restrictedNationalId",
    "atlasRestrictedRef",
  ];
  let removedFields = 0;
  const stripObj = (record) => {
    if (!record || typeof record !== "object" || Array.isArray(record)) return;
    for (const key of nidKeys) {
      if (Object.prototype.hasOwnProperty.call(record, key)) {
        delete record[key];
        removedFields += 1;
      }
    }
    for (const nestedKey of ["profileMeta", "applicantProfileSnapshot", "profileSnapshot", "payloadSnapshot"]) {
      const nested = record[nestedKey];
      if (nested && typeof nested === "object" && !Array.isArray(nested)) {
        for (const key of nidKeys) {
          if (Object.prototype.hasOwnProperty.call(nested, key)) {
            delete nested[key];
            removedFields += 1;
          }
        }
      }
    }
  };
  for (const mapKey of ["users", "admins", "deletedAdmins"]) {
    const mapObj = state[mapKey];
    if (mapObj && typeof mapObj === "object" && !Array.isArray(mapObj)) {
      for (const rec of Object.values(mapObj)) stripObj(rec);
    }
  }
  for (const arrKey of [
    "identityChangeRequests",
    "recoveryRequests",
    "requests",
    "unifiedMembershipRequests",
    "sectionMemberships",
    "suggestions",
    "eventRegistrations",
    "eventPerformerApplications",
    "auditLogs",
    "unifiedMembershipAuditLogs",
    "centralRequestAuditLogs",
    "btmoRequests",
    "btmoSyncLogs",
  ]) {
    const arr = state[arrKey];
    if (Array.isArray(arr)) {
      for (const rec of arr) stripObj(rec);
    }
  }
  if (Array.isArray(state.portalConfig?.mok_event_registrations)) {
    for (const rec of state.portalConfig.mok_event_registrations) stripObj(rec);
  }
  if (state.atlasRestrictedIdentities && typeof state.atlasRestrictedIdentities === "object") {
    removedFields += Object.keys(state.atlasRestrictedIdentities).length;
    delete state.atlasRestrictedIdentities;
  }
  return { removedFields };
}

const MOK_THEME_COLOR_ROLE_KEYS = [
  "hex",
  "backgroundHex",
  "surfaceHex",
  "textHex",
  "titleHex",
  "subtitleHex",
  "borderHex",
  "iconHex",
  "buttonHex",
  "buttonTextHex",
  "selectedHex",
  "unselectedHex",
  "pressedHex",
];

function sanitizeThemeHex(raw) {
  if (typeof raw !== "string") return null;
  const clean = raw.trim().replace(/^#/, "").toUpperCase();
  if (/^[0-9A-F]{6}$/.test(clean) || /^[0-9A-F]{8}$/.test(clean)) {
    return `#${clean}`;
  }
  return null;
}

function sanitizeThemeKey(raw) {
  if (typeof raw !== "string") return null;
  const clean = raw.trim();
  if (!clean || clean.length > 80 || !/^[A-Za-z0-9_.:-]+$/.test(clean)) return null;
  return clean;
}

function sanitizeThemeOverride(raw) {
  if (!raw || typeof raw !== "object" || Array.isArray(raw)) return null;
  const out = {};
  let hasAnyValue = false;

  if (typeof raw.paletteId === "string" && raw.paletteId.trim()) {
    out.paletteId = raw.paletteId.trim().slice(0, 64);
    hasAnyValue = true;
  }
  if (Number.isFinite(Number(raw.shadeIndex))) {
    const shade = Math.trunc(Number(raw.shadeIndex));
    if (shade >= 0 && shade <= 5) {
      out.shadeIndex = shade;
      hasAnyValue = true;
    }
  }

  for (const key of MOK_THEME_COLOR_ROLE_KEYS) {
    const normalized = sanitizeThemeHex(raw[key]);
    if (normalized) {
      out[key] = normalized;
      hasAnyValue = true;
    }
  }

  if (Array.isArray(raw.gradientColors)) {
    const stops = raw.gradientColors
      .map((item) => sanitizeThemeHex(item))
      .filter(Boolean)
      .slice(0, 4);
    if (stops.length > 0) {
      out.gradientColors = stops;
      hasAnyValue = true;
    }
  }
  if (Number.isFinite(Number(raw.gradientAngleDeg))) {
    const angle = Math.max(0, Math.min(360, Number(raw.gradientAngleDeg)));
    out.gradientAngleDeg = angle;
  }

  return hasAnyValue ? out : null;
}

export function sanitizeMokCardThemeConfig(raw, fallbackActor = "") {
  const src = raw && typeof raw === "object" && !Array.isArray(raw) ? raw : {};
  const globalOverride = sanitizeThemeOverride(src.globalOverride);

  const sectionOverrides = {};
  if (src.sectionOverrides && typeof src.sectionOverrides === "object" && !Array.isArray(src.sectionOverrides)) {
    for (const [k, v] of Object.entries(src.sectionOverrides)) {
      if (Object.keys(sectionOverrides).length >= 1000) break;
      const cleanKey = sanitizeThemeKey(k);
      const cleanOverride = cleanKey ? sanitizeThemeOverride(v) : null;
      if (cleanKey && cleanOverride) {
        sectionOverrides[cleanKey] = cleanOverride;
      }
    }
  }

  const cardOverrides = {};
  if (src.cardOverrides && typeof src.cardOverrides === "object" && !Array.isArray(src.cardOverrides)) {
    for (const [k, v] of Object.entries(src.cardOverrides)) {
      if (Object.keys(cardOverrides).length >= 2500) break;
      const cleanKey = sanitizeThemeKey(k);
      const cleanOverride = cleanKey ? sanitizeThemeOverride(v) : null;
      if (cleanKey && cleanOverride) {
        cardOverrides[cleanKey] = cleanOverride;
      }
    }
  }

  const updatedAtEpochMs = Number.isFinite(Number(src.updatedAtEpochMs)) && Number(src.updatedAtEpochMs) > 0
    ? Math.trunc(Number(src.updatedAtEpochMs))
    : Date.now();
  const updatedBy = String(src.updatedBy || fallbackActor || "").trim().slice(0, 120);

  return {
    ...(globalOverride ? { globalOverride } : {}),
    sectionOverrides,
    cardOverrides,
    updatedAtEpochMs,
    ...(updatedBy ? { updatedBy } : {}),
  };
}

export const PROTECTED_CMS_COMPONENT_IDS = new Set([
  "screen_admin_dashboard",
  "screen_auth",
  "screen_force_change_password",
  "chrome_top_bar",
  "admin_tile_CMS_TEXT_VISIBILITY",
  "admin_tile_SECURITY_USERS",
  "admin_tile_CARD_COLOR_THEME",
  "btn_login_submit",
]);

function sanitizeCmsKey(raw) {
  const clean = String(raw || "").trim().slice(0, 120);
  if (!clean) return "";
  return /^[a-zA-Z0-9_.-:]+$/.test(clean) ? clean : "";
}

export function sanitizeMokCmsConfig(raw, fallbackActor = "") {
  const src = raw && typeof raw === "object" && !Array.isArray(raw) ? raw : {};

  const textOverrides = {};
  if (src.textOverrides && typeof src.textOverrides === "object" && !Array.isArray(src.textOverrides)) {
    for (const [k, v] of Object.entries(src.textOverrides)) {
      if (Object.keys(textOverrides).length >= 3000) break;
      const cleanKey = sanitizeCmsKey(k);
      const val = typeof v === "string" ? v.replace(/\s+$/g, "").slice(0, 4000) : "";
      if (cleanKey && val.trim().length > 0) {
        textOverrides[cleanKey] = val;
      }
    }
  }

  const updatedAtEpochMs = Number.isFinite(Number(src.updatedAtEpochMs)) && Number(src.updatedAtEpochMs) > 0
    ? Math.trunc(Number(src.updatedAtEpochMs))
    : Date.now();
  const updatedBy = String(src.updatedBy || fallbackActor || "").trim().slice(0, 120);

  const textMetadata = {};
  if (src.textMetadata && typeof src.textMetadata === "object" && !Array.isArray(src.textMetadata)) {
    for (const [k, v] of Object.entries(src.textMetadata)) {
      if (Object.keys(textMetadata).length >= 3000) break;
      const cleanKey = sanitizeCmsKey(k);
      if (!cleanKey) continue;
      const item = v && typeof v === "object" && !Array.isArray(v) ? v : null;
      if (!item) continue;
      const itemStamp = Number.isFinite(Number(item.updatedAtEpochMs)) && Number(item.updatedAtEpochMs) > 0
        ? Math.trunc(Number(item.updatedAtEpochMs))
        : updatedAtEpochMs;
      const itemActor = String(item.updatedBy || updatedBy || fallbackActor || "").trim().slice(0, 120);
      const visible = item.visible !== false;
      textMetadata[cleanKey] = {
        visible,
        updatedAtEpochMs: itemStamp,
        ...(itemActor ? { updatedBy: itemActor } : {}),
      };
    }
  }

  const visibilityOverrides = {};
  if (src.visibilityOverrides && typeof src.visibilityOverrides === "object" && !Array.isArray(src.visibilityOverrides)) {
    for (const [k, v] of Object.entries(src.visibilityOverrides)) {
      if (Object.keys(visibilityOverrides).length >= 2000) break;
      const cleanId = sanitizeCmsKey(k);
      if (!cleanId || PROTECTED_CMS_COMPONENT_IDS.has(cleanId)) continue;
      const item = v && typeof v === "object" && !Array.isArray(v) ? v : null;
      if (!item) continue;
      const rawHidden = Boolean(item.isHidden) || String(item.visibilityStatus || "").toUpperCase() === "HIDDEN";
      if (!rawHidden) continue;
      const itemStamp = Number.isFinite(Number(item.updatedAtEpochMs)) && Number(item.updatedAtEpochMs) > 0
        ? Math.trunc(Number(item.updatedAtEpochMs))
        : updatedAtEpochMs;
      const itemActor = String(item.updatedBy || updatedBy || fallbackActor || "").trim().slice(0, 120);
      visibilityOverrides[cleanId] = {
        isHidden: true,
        visibilityStatus: "HIDDEN",
        updatedAtEpochMs: itemStamp,
        ...(itemActor ? { updatedBy: itemActor } : {}),
      };
    }
  }

  const elementRegistryMeta = {};
  if (src.elementRegistryMeta && typeof src.elementRegistryMeta === "object" && !Array.isArray(src.elementRegistryMeta)) {
    for (const [k, v] of Object.entries(src.elementRegistryMeta)) {
      if (Object.keys(elementRegistryMeta).length >= 4000) break;
      const cleanKey = sanitizeCmsKey(k);
      if (!cleanKey || !v || typeof v !== "object" || Array.isArray(v)) continue;
      elementRegistryMeta[cleanKey] = {
        module_id: String(v.module_id || "mok").slice(0, 64),
        section_id: String(v.section_id || "general").slice(0, 64),
        subsection_id: String(v.subsection_id || "general").slice(0, 64),
        screen_id: String(v.screen_id || "global").slice(0, 64),
        element_id: String(v.element_id || cleanKey).slice(0, 120),
        ...(v.text_key ? { text_key: sanitizeCmsKey(v.text_key) } : {}),
        element_type: String(v.element_type || "COMPONENT").slice(0, 40),
        ...(typeof v.default_value === "string" ? { default_value: v.default_value.slice(0, 4000) } : {}),
        visibility_status: String(v.visibility_status || "VISIBLE").toUpperCase() === "HIDDEN" ? "HIDDEN" : "VISIBLE",
        ...(v.updated_by ? { updated_by: String(v.updated_by).slice(0, 120) } : {}),
        ...(v.updated_at ? { updated_at: String(v.updated_at).slice(0, 64) } : {}),
        ...(Number.isFinite(Number(v.updated_at_epoch_ms)) ? { updated_at_epoch_ms: Math.trunc(Number(v.updated_at_epoch_ms)) } : {}),
      };
    }
  }

  return {
    textOverrides,
    textMetadata,
    visibilityOverrides,
    ...(Object.keys(elementRegistryMeta).length > 0 ? { elementRegistryMeta } : {}),
    updatedAtEpochMs,
    ...(updatedBy ? { updatedBy } : {}),
  };
}

const VALID_SMART_TREBLE_CLEF_TARGETS = new Set([
  "FREE_THINKING_CHAIRS",
  "OUN_BA_MAN",
  "NO_WINNER_CONTEST",
  "MUSIC_NIGHTS",
  "EVENTS",
  "PANJEREH",
  "WORKSHOPS",
  "BARG_RIZAN",
  "HALL",
]);

export function sanitizeSmartTrebleClefConfig(raw, fallbackActor = "") {
  const src = raw && typeof raw === "object" && !Array.isArray(raw) ? raw : {};
  const enabled = Boolean(src.enabled);
  const rawTarget = String(src.targetKey || "").trim().toUpperCase();
  const normalizedTarget = rawTarget === "CAMPAIGN_NEEDS" ? "OUN_BA_MAN" : rawTarget;
  const targetKey = VALID_SMART_TREBLE_CLEF_TARGETS.has(normalizedTarget) ? normalizedTarget : "";
  const announcementText = String(src.announcementText || "").trim().slice(0, 240);
  const updatedAtEpochMs = Number.isFinite(Number(src.updatedAtEpochMs)) && Number(src.updatedAtEpochMs) > 0
    ? Math.trunc(Number(src.updatedAtEpochMs))
    : Date.now();
  const updatedBy = String(src.updatedBy || fallbackActor || "").trim().slice(0, 120);
  return {
    enabled,
    targetKey,
    announcementText,
    updatedAtEpochMs,
    ...(updatedBy ? { updatedBy } : {}),
  };
}

export function sanitizeAppUpdateConfig(raw, fallbackActor = "", previous = null, nowEpochMs = Date.now()) {
  const src = raw && typeof raw === "object" && !Array.isArray(raw) ? raw : {};
  const prev = previous && typeof previous === "object" && !Array.isArray(previous) ? previous : {};
  const enabled = Boolean(src.enabled);
  const latestVersionCode = Math.max(0, Number.parseInt(String(src.latestVersionCode ?? 0), 10) || 0);
  const latestVersionName = String(src.latestVersionName || "").trim().slice(0, 64);
  const minSupportedVersionCode = Math.max(0, Number.parseInt(String(src.minSupportedVersionCode ?? 0), 10) || 0);
  const minSupportedVersionName = String(src.minSupportedVersionName || "").trim().slice(0, 64);
  const rawMode = String(src.updateMode || "OPTIONAL").trim().toUpperCase();
  const updateMode = rawMode === "FORCED" ? "FORCED" : "OPTIONAL";
  const releaseDateText = String(src.releaseDateText || "").trim().slice(0, 80);
  const releaseNotes = String(src.releaseNotes || "").trim().slice(0, 2000);
  const downloadUrl = String(src.downloadUrl || "").trim().slice(0, 500);
  const actionLabel = String(src.actionLabel || "دریافت نسخه جدید").trim().slice(0, 60) || "دریافت نسخه جدید";
  const updatedAtEpochMs = Number.isFinite(Number(src.updatedAtEpochMs)) && Number(src.updatedAtEpochMs) > 0
    ? Math.trunc(Number(src.updatedAtEpochMs))
    : nowEpochMs;
  const updatedBy = String(src.updatedBy || fallbackActor || "").trim().slice(0, 120);
  const prevHighest = Math.max(
    Number.parseInt(String(prev.highestPublishedVersionCode ?? 0), 10) || 0,
    Number.parseInt(String(prev.latestVersionCode ?? 0), 10) || 0
  );
  const incomingHighest = Number.parseInt(String(src.highestPublishedVersionCode ?? 0), 10) || 0;
  const highestPublishedVersionCode = Math.max(prevHighest, incomingHighest, latestVersionCode);

  const prevHistory = Array.isArray(prev.releaseHistory) ? prev.releaseHistory : [];
  const srcHistory = Array.isArray(src.releaseHistory) ? src.releaseHistory : prevHistory;
  const normalizedHistory = srcHistory
    .filter((entry) => entry && typeof entry === "object")
    .slice(0, 30)
    .map((entry) => ({
      versionCode: Math.max(0, Number.parseInt(String(entry.versionCode ?? 0), 10) || 0),
      versionName: String(entry.versionName || "").trim().slice(0, 64),
      minSupportedVersionCode: Math.max(0, Number.parseInt(String(entry.minSupportedVersionCode ?? 0), 10) || 0),
      updateMode: String(entry.updateMode || "OPTIONAL").trim().toUpperCase() === "FORCED" ? "FORCED" : "OPTIONAL",
      releaseDateText: String(entry.releaseDateText || "").trim().slice(0, 80),
      releaseNotes: String(entry.releaseNotes || "").trim().slice(0, 1000),
      downloadUrl: String(entry.downloadUrl || "").trim().slice(0, 500),
      publishedAtEpochMs: Number(entry.publishedAtEpochMs) || updatedAtEpochMs,
      publishedBy: String(entry.publishedBy || updatedBy || "").trim().slice(0, 120),
      isRollback: Boolean(entry.isRollback),
    }));

  const isRollbackAction = Boolean(src.confirmRollback) && (
    (prevHighest > 0 && latestVersionCode > 0 && latestVersionCode < prevHighest) ||
    ((Number(prev.minSupportedVersionCode || 0) > 0) && minSupportedVersionCode > 0 && minSupportedVersionCode < Number(prev.minSupportedVersionCode || 0))
  );
  const versionChanged =
    latestVersionCode > 0 && (
      latestVersionCode !== Number(prev.latestVersionCode || 0) ||
      latestVersionName !== String(prev.latestVersionName || "") ||
      updateMode !== String(prev.updateMode || "") ||
      isRollbackAction
    );
  const finalHistory = versionChanged
    ? [
        {
          versionCode: latestVersionCode,
          versionName: latestVersionName,
          minSupportedVersionCode,
          updateMode,
          releaseDateText,
          releaseNotes: releaseNotes.slice(0, 1000),
          downloadUrl,
          publishedAtEpochMs: updatedAtEpochMs,
          publishedBy: updatedBy,
          isRollback: isRollbackAction,
        },
        ...normalizedHistory,
      ].slice(0, 30)
    : normalizedHistory;

  const lifecycleState = deriveLifecycleState(
    APP_UPDATE_LIFECYCLE_STATES.has(String(src.lifecycleState || "").trim().toUpperCase())
      ? src
      : { ...prev, ...src, enabled }
  );
  const rawScheduleMode = String(src.scheduleMode ?? prev.scheduleMode ?? "IMMEDIATE").trim().toUpperCase();
  const scheduleMode = APP_UPDATE_SCHEDULE_MODES.has(rawScheduleMode) ? rawScheduleMode : "IMMEDIATE";
  const scheduledAtEpochMs = Math.max(0, Number(src.scheduledAtEpochMs ?? prev.scheduledAtEpochMs ?? 0) || 0);
  const video = sanitizeUpdateVideoSettings(src.video, prev.video);
  const audio = sanitizeUpdateAudioSettings(src.audio, prev.audio);
  const copy = sanitizeUpdateCopy(src.copy, prev.copy);
  const fallbackCustomVideos = mergeCustomUpdateVideo(
    sanitizeCustomUpdateVideos(src.customVideos, prev.customVideos || prev.draft?.customVideos),
    video
  );
  const draft = src.draft !== undefined
    ? sanitizeDraftConfig(src.draft, prev.draft, {
        latestVersionCode,
        latestVersionName,
        minSupportedVersionCode,
        minSupportedVersionName,
        updateMode,
        releaseDateText,
        releaseNotes,
        downloadUrl,
        actionLabel,
        scheduleMode,
        scheduledAtEpochMs,
        video,
        customVideos: fallbackCustomVideos,
        audio,
        copy,
      })
    : (prev.draft && typeof prev.draft === "object"
        ? sanitizeDraftConfig(
            { ...prev.draft, customVideos: prev.draft.customVideos ?? fallbackCustomVideos },
            prev.draft
          )
        : buildDefaultDraftConfig({
            latestVersionCode,
            latestVersionName,
            minSupportedVersionCode,
            minSupportedVersionName,
            updateMode,
            releaseDateText,
            releaseNotes,
            downloadUrl,
            actionLabel,
            scheduleMode,
            scheduledAtEpochMs,
            video,
            customVideos: fallbackCustomVideos,
            audio,
            copy,
          }));
  const customVideos = mergeCustomUpdateVideo(
    sanitizeCustomUpdateVideos(draft.customVideos, fallbackCustomVideos),
    video
  );

  return {
    enabled,
    lifecycleState,
    scheduleMode,
    scheduledAtEpochMs,
    latestVersionCode,
    latestVersionName,
    minSupportedVersionCode,
    minSupportedVersionName,
    updateMode,
    releaseDateText,
    releaseNotes,
    downloadUrl,
    actionLabel,
    video,
    customVideos,
    audio,
    copy,
    draft: { ...draft, customVideos },
    draftUpdatedAtEpochMs: Number(src.draftUpdatedAtEpochMs ?? prev.draftUpdatedAtEpochMs ?? 0) || 0,
    draftUpdatedBy: String(src.draftUpdatedBy ?? prev.draftUpdatedBy ?? "").trim().slice(0, 120),
    publishedAtEpochMs: Number(src.publishedAtEpochMs ?? prev.publishedAtEpochMs ?? 0) || 0,
    publishedBy: String(src.publishedBy ?? prev.publishedBy ?? "").trim().slice(0, 120),
    startedAtEpochMs: Number(src.startedAtEpochMs ?? prev.startedAtEpochMs ?? 0) || 0,
    pausedAtEpochMs: Number(src.pausedAtEpochMs ?? prev.pausedAtEpochMs ?? 0) || 0,
    cancelledAtEpochMs: Number(src.cancelledAtEpochMs ?? prev.cancelledAtEpochMs ?? 0) || 0,
    highestPublishedVersionCode,
    updatedAtEpochMs,
    ...(updatedBy ? { updatedBy } : {}),
    releaseHistory: finalHistory,
  };
}

const VALID_ENSEMBLE_PILLARS = new Set(["water", "crust", "mantle", "core"]);
const VALID_ENSEMBLE_CATEGORIES = new Set(["traditional", "pop", "rock", "folk", "classic", "fusion"]);
const VALID_ENSEMBLE_SUBCATEGORIES_BY_CAT = {
  classic: new Set([
    "recital",
    "duet",
    "trio",
    "quartet",
    "national_orchestra",
    "philharmonic_orchestra",
    "symphony_orchestra",
    "percussion_orchestra",
    "choral",
  ]),
  fusion: new Set([
    "ensemble_vocal_instrument",
    "group_performance",
    "chorus_anthem",
  ]),
};
const VALID_ENSEMBLE_AGE_GROUPS = ["child", "teen", "adult"];

export const DEFAULT_ACTIVE_ENSEMBLES_ITEMS = Object.freeze([
  {
    id: "ensemble_core_fusion_group_child",
    title: "تلفیقی گروه‌نوازی کودک",
    subtitle: "مسیر مستقیم گروه‌نوازی تلفیقی رده سنی کودک",
    pillarId: "core",
    categoryId: "fusion",
    subCategoryId: "group_performance",
    primaryAgeGroup: "child",
    enabledAgeGroups: ["child"],
    enabled: true,
    sortOrder: 0,
  },
  {
    id: "ensemble_crust_pop_adult",
    title: "پاپ بزرگسال",
    subtitle: "شاخه Crust • گروه‌نوازی پاپ رده سنی بزرگسال",
    pillarId: "crust",
    categoryId: "pop",
    subCategoryId: "",
    primaryAgeGroup: "adult",
    enabledAgeGroups: ["adult"],
    enabled: true,
    sortOrder: 1,
  },
  {
    id: "ensemble_water_pop_adult",
    title: "پاپ بزرگسال",
    subtitle: "شاخه Water • گروه‌نوازی پاپ رده سنی بزرگسال",
    pillarId: "water",
    categoryId: "pop",
    subCategoryId: "",
    primaryAgeGroup: "adult",
    enabledAgeGroups: ["adult"],
    enabled: true,
    sortOrder: 2,
  },
  {
    id: "ensemble_mantle_classic_quartet_adult",
    title: "کوارتت بزرگسال",
    subtitle: "شاخه Mantle • کلاسیک / کوارتت رده سنی بزرگسال",
    pillarId: "mantle",
    categoryId: "classic",
    subCategoryId: "quartet",
    primaryAgeGroup: "adult",
    enabledAgeGroups: ["adult"],
    enabled: true,
    sortOrder: 3,
  },
  {
    id: "ensemble_crust_percussion_orchestra",
    title: "ارکستر کوبه‌ای",
    subtitle: "شاخه Crust • کلاسیک / ارکستر کوبه‌ای (کودک، نوجوان، بزرگسال)",
    pillarId: "crust",
    categoryId: "classic",
    subCategoryId: "percussion_orchestra",
    primaryAgeGroup: "child",
    enabledAgeGroups: ["child", "teen", "adult"],
    enabled: true,
    sortOrder: 4,
  },
]);

export function createDefaultActiveEnsemblesConfig() {
  return {
    initialized: true,
    updatedAtEpochMs: 0,
    items: DEFAULT_ACTIVE_ENSEMBLES_ITEMS.map((item) => ({
      ...item,
      enabledAgeGroups: [...item.enabledAgeGroups],
    })),
  };
}

export function sanitizeActiveEnsemblesConfig(raw, fallbackActor = "", nowEpochMs = Date.now()) {
  const src = raw && typeof raw === "object" && !Array.isArray(raw) ? raw : {};
  const initialized = Boolean(src.initialized);
  const rawItems = Array.isArray(src.items)
    ? src.items
    : (!initialized ? DEFAULT_ACTIVE_ENSEMBLES_ITEMS : []);

  const updatedAtEpochMs = Number.isFinite(Number(src.updatedAtEpochMs)) && Number(src.updatedAtEpochMs) > 0
    ? Math.trunc(Number(src.updatedAtEpochMs))
    : nowEpochMs;
  const updatedBy = String(src.updatedBy || fallbackActor || "").trim().slice(0, 120);

  const seenIds = new Set();
  const items = [];
  for (let i = 0; i < rawItems.length && items.length < 100; i++) {
    const entry = rawItems[i];
    if (!entry || typeof entry !== "object") continue;
    const rawPillar = String(entry.pillarId || "").trim().toLowerCase();
    const pillarId = VALID_ENSEMBLE_PILLARS.has(rawPillar) ? rawPillar : "water";
    const rawCat = String(entry.categoryId || "").trim().toLowerCase();
    const categoryId = VALID_ENSEMBLE_CATEGORIES.has(rawCat) ? rawCat : "pop";
    const validSubs = VALID_ENSEMBLE_SUBCATEGORIES_BY_CAT[categoryId];
    let subCategoryId = "";
    if (validSubs) {
      const rawSub = String(entry.subCategoryId || "").trim().toLowerCase();
      subCategoryId = validSubs.has(rawSub) ? rawSub : [...validSubs][0];
    }

    const rawAges = Array.isArray(entry.enabledAgeGroups) ? entry.enabledAgeGroups : [];
    const parsedAges = VALID_ENSEMBLE_AGE_GROUPS.filter((ageKey) =>
      rawAges.some((r) => String(r || "").trim().toLowerCase() === ageKey)
    );
    const rawPrimaryAge = String(entry.primaryAgeGroup || "").trim().toLowerCase();
    const primaryAgeGroup = VALID_ENSEMBLE_AGE_GROUPS.includes(rawPrimaryAge)
      ? rawPrimaryAge
      : (parsedAges[0] || "adult");
    const enabledAgeGroups = parsedAges.length > 0 ? parsedAges : [primaryAgeGroup];
    const resolvedPrimaryAge = enabledAgeGroups.includes(primaryAgeGroup)
      ? primaryAgeGroup
      : enabledAgeGroups[0];

    const rawId = String(entry.id || "").trim().replace(/[^a-zA-Z0-9_-]/g, "_").slice(0, 80);
    const id = rawId || ["ensemble", pillarId, categoryId, subCategoryId || null, resolvedPrimaryAge]
      .filter(Boolean)
      .join("_");
    if (seenIds.has(id)) continue;
    seenIds.add(id);

    const title = String(entry.title || "").trim().slice(0, 120) || id;
    const subtitle = String(entry.subtitle || "").trim().slice(0, 200);
    const itemUpdatedAt = Number.isFinite(Number(entry.updatedAtEpochMs)) && Number(entry.updatedAtEpochMs) > 0
      ? Math.trunc(Number(entry.updatedAtEpochMs))
      : updatedAtEpochMs;
    const itemUpdatedBy = String(entry.updatedBy || updatedBy || fallbackActor || "").trim().slice(0, 120);

    items.push({
      id,
      title,
      subtitle,
      pillarId,
      categoryId,
      subCategoryId,
      primaryAgeGroup: resolvedPrimaryAge,
      enabledAgeGroups,
      enabled: entry.enabled !== false,
      sortOrder: items.length,
      updatedAtEpochMs: itemUpdatedAt,
      ...(itemUpdatedBy ? { updatedBy: itemUpdatedBy } : {}),
    });
  }

  return {
    initialized: true,
    items,
    updatedAtEpochMs,
    ...(updatedBy ? { updatedBy } : {}),
  };
}

export function isEphemeralOrUnsafeClientUrl(raw) {
  const s = String(raw || "").trim();
  if (!s) return false;
  return /^(content|file|data|blob|javascript|vbscript|intent):/i.test(s);
}

export function isSafeInternalOrHttpUrl(raw) {
  const s = String(raw || "").trim();
  if (!s) return false;
  if (isSafeHttpUrl(s)) return true;
  return /^\/api\/portal\/media\/[a-zA-Z0-9._%+-]+(\?access=[a-f0-9]+&exp=\d+(&actor=[a-zA-Z0-9._:%-]+)?)?$/i.test(s);
}

export const RESERVED_PUBLIC_USERNAMES = new Set([
  "admin", "owner", "mok", "btmo", "system", "support", "moderator",
  "staff", "root", "null", "undefined", "me", "api", "guest", "user",
]);

export function normalizePublicUsername(raw) {
  return String(raw || "")
    .trim()
    .replace(/^@+/, "")
    .toLowerCase();
}

export function validatePublicUsername(raw, { required = false } = {}) {
  const clean = normalizePublicUsername(raw);
  if (!clean) {
    return {
      valid: !required,
      normalized: "",
      code: required ? "PUBLIC_USERNAME_REQUIRED" : "EMPTY",
      message: required ? "وارد کردن نام کاربری عمومی الزامی است." : "",
    };
  }
  if (!/^[a-z][a-z0-9_]{2,23}$/.test(clean)) {
    return {
      valid: false,
      normalized: clean,
      code: "INVALID_PUBLIC_USERNAME",
      message: "نام کاربری عمومی باید با حرف انگلیسی شروع شود و شامل ۳ تا ۲۴ کاراکتر (حروف کوچک انگلیسی، عدد یا _) باشد.",
    };
  }
  if (clean.includes("__")) {
    return {
      valid: false,
      normalized: clean,
      code: "INVALID_PUBLIC_USERNAME",
      message: "استفاده از دو خط زیر پیاپی (__) در نام کاربری مجاز نیست.",
    };
  }
  if (RESERVED_PUBLIC_USERNAMES.has(clean)) {
    return {
      valid: false,
      normalized: clean,
      code: "RESERVED_PUBLIC_USERNAME",
      message: "این نام کاربری رزرو شده است و قابل انتخاب نیست.",
    };
  }
  return { valid: true, normalized: clean, code: "OK", message: "" };
}

export class BetmoAuthService {
  constructor({
    storePath = null,
    pgStore = null,
    requirePostgres = false,
    tokenSecret,
    recoveryWebhookUrl = null,
    nowFn = () => Date.now(),
  } = {}) {
    if (requirePostgres && !pgStore) {
      throw new PgStoreError(
        "PG_STORE_REQUIRED",
        "حالت PostgreSQL فعال است اما اتصال pgStore فراهم نشده است.",
        { status: 500 }
      );
    }
    this.pgStore = pgStore || null;
    this.requirePostgres = Boolean(requirePostgres || pgStore);
    // In PostgreSQL mode never read or write any legacy JSON store file.
    this.storePath = this.pgStore ? null : (storePath ? path.resolve(storePath) : null);
    this.recoveryWebhookUrl = (recoveryWebhookUrl || process.env.RECOVERY_WEBHOOK_URL || "").trim() || null;
    this.nowFn = nowFn;
    this.attempts = new Map();
    this._audioRoomBroadcaster = null;
    this._configuredTokenSecret = typeof tokenSecret === "string" ? tokenSecret : "";
    this._pgInitialized = false;
    this._initializingPg = false;
    this._pgPersistQueue = Promise.resolve();
    this._pendingPersistCount = 0;
    this._lastPersistError = null;
    this._lastPersistMeta = null;
    this._lastSnapshotMeta = null;
    this._lastCommittedStateJson = null;
    this.state = this.pgStore ? this._emptyState() : this._loadState();
    this._migrateState();
    if (this._configuredTokenSecret && this._configuredTokenSecret.length >= 16) {
      this.tokenSecret = this._configuredTokenSecret;
    } else if (this.state.internalTokenSecret && this.state.internalTokenSecret.length >= 32) {
      this.tokenSecret = this.state.internalTokenSecret;
    } else {
      this.tokenSecret = crypto.randomBytes(32).toString("hex");
      if (!this.pgStore && this.storePath) {
        this.state.internalTokenSecret = this.tokenSecret;
        this._persist();
      }
    }
  }

  _emptyState() {
    return {
      bootstrapCompleted: false,
      primaryOwnerSubject: "",
      admins: {},
      deletedAdmins: {},
      users: {},
      requests: [],
      orgMemberships: [],
      recoveryRequests: [],
      cmsItems: {},
      chatMessages: [],
      chatReports: [],
      groupProductions: [],
      chatRooms: [],
      tickets: [],
      notifications: [],
      portalConfig: {},
      auditLogs: [],
      chairRegistrations: [],
      pushTokens: [],
      notificationDeliveryLogs: [],
      recoveryAttempts: {},
      recoveryAuditLogs: [],
      identityChangeRequests: [],
      sectionMemberships: [],
      sectionMembershipAuditLogs: [],
      audioRooms: [],
      audioRoomParticipants: [],
      chatPreferences: {},
      mediaFiles: {},
      mediaBackups: [],
      mediaRetentionPolicy: { retentionDays: 30, softDeleteEnabled: true },
      socialSpaces: {},
      bargRizanEngagement: { viewCounts: {}, viewEventsByUserVideo: {}, likesByVideo: {}, commentsByVideo: {}, savesByVideo: {}, shareCounts: {} },
      unifiedMembershipRequests: [],
      unifiedMembershipAuditLogs: [],
    };
  }

  _normalizeLoadedState(parsed) {
    if (!parsed || typeof parsed !== "object" || Array.isArray(parsed)) {
      return this._emptyState();
    }
    const loaded = {
      bootstrapCompleted: Boolean(parsed.bootstrapCompleted),
      admins: parsed.admins || {},
      deletedAdmins: parsed.deletedAdmins && typeof parsed.deletedAdmins === "object" && !Array.isArray(parsed.deletedAdmins)
        ? parsed.deletedAdmins
        : {},
      users: parsed.users || {},
      requests: parsed.requests || [],
      orgMemberships: parsed.orgMemberships || [],
      recoveryRequests: parsed.recoveryRequests || [],
      cmsItems: parsed.cmsItems || {},
      chatMessages: parsed.chatMessages || [],
      chatReports: parsed.chatReports || [],
      groupProductions: parsed.groupProductions || [],
      chatRooms: parsed.chatRooms || [],
      tickets: parsed.tickets || [],
      notifications: parsed.notifications || [],
      portalConfig: parsed.portalConfig || {},
      auditLogs: parsed.auditLogs || [],
      chairRegistrations: parsed.chairRegistrations || [],
      pushTokens: Array.isArray(parsed.pushTokens) ? parsed.pushTokens : [],
      notificationDeliveryLogs: Array.isArray(parsed.notificationDeliveryLogs) ? parsed.notificationDeliveryLogs : [],
      recoveryAttempts: parsed.recoveryAttempts || {},
      recoveryAuditLogs: Array.isArray(parsed.recoveryAuditLogs) ? parsed.recoveryAuditLogs : [],
      identityChangeRequests: Array.isArray(parsed.identityChangeRequests) ? parsed.identityChangeRequests : [],
      sectionMemberships: Array.isArray(parsed.sectionMemberships) ? parsed.sectionMemberships : [],
      sectionMembershipAuditLogs: Array.isArray(parsed.sectionMembershipAuditLogs) ? parsed.sectionMembershipAuditLogs : [],
      audioRooms: Array.isArray(parsed.audioRooms) ? parsed.audioRooms : [],
      audioRoomParticipants: Array.isArray(parsed.audioRoomParticipants) ? parsed.audioRoomParticipants : [],
      chatPreferences: parsed.chatPreferences && typeof parsed.chatPreferences === "object" ? parsed.chatPreferences : {},
      mediaFiles: parsed.mediaFiles && typeof parsed.mediaFiles === "object" && !Array.isArray(parsed.mediaFiles) ? parsed.mediaFiles : {},
      mediaBackups: Array.isArray(parsed.mediaBackups) ? parsed.mediaBackups : [],
      mediaRetentionPolicy: parsed.mediaRetentionPolicy && typeof parsed.mediaRetentionPolicy === "object"
        ? parsed.mediaRetentionPolicy
        : { retentionDays: 30, softDeleteEnabled: true },
      primaryOwnerSubject: typeof parsed.primaryOwnerSubject === "string" ? parsed.primaryOwnerSubject : "",
      internalTokenSecret: typeof parsed.internalTokenSecret === "string" ? parsed.internalTokenSecret : "",
      socialSpaces: parsed.socialSpaces && typeof parsed.socialSpaces === "object" && !Array.isArray(parsed.socialSpaces)
        ? parsed.socialSpaces
        : {},
      bargRizanEngagement: parsed.bargRizanEngagement && typeof parsed.bargRizanEngagement === "object" && !Array.isArray(parsed.bargRizanEngagement)
        ? parsed.bargRizanEngagement
        : { viewCounts: {}, viewEventsByUserVideo: {}, likesByVideo: {}, commentsByVideo: {} },
      unifiedMembershipRequests: Array.isArray(parsed.unifiedMembershipRequests) ? parsed.unifiedMembershipRequests : [],
      unifiedMembershipAuditLogs: Array.isArray(parsed.unifiedMembershipAuditLogs) ? parsed.unifiedMembershipAuditLogs : [],
      btmoNetwork: parsed.btmoNetwork && typeof parsed.btmoNetwork === "object" ? parsed.btmoNetwork : undefined,
      ounBaMan: parsed.ounBaMan && typeof parsed.ounBaMan === "object" && !Array.isArray(parsed.ounBaMan)
        ? parsed.ounBaMan
        : undefined,
    };
    stripLegacyNationalIdFromStoreState(loaded);
    return loaded;
  }

  _loadState() {
    if (this.pgStore) {
      return this._emptyState();
    }
    if (this.storePath && fs.existsSync(this.storePath)) {
      const parsed = JSON.parse(fs.readFileSync(this.storePath, "utf8"));
      return this._normalizeLoadedState(parsed);
    }
    return this._emptyState();
  }

  async initFromPostgres() {
    if (!this.pgStore) {
      throw new PgStoreError(
        "PG_STORE_REQUIRED",
        "initFromPostgres بدون اتصال فعال pgStore قابل اجرا نیست.",
        { status: 500 }
      );
    }
    this._initializingPg = true;
    try {
      const latest = await this.pgStore.loadLatestSnapshot();
      this.state = latest.exists ? this._normalizeLoadedState(latest.state) : this._emptyState();
      this._lastSnapshotMeta = latest.meta || null;
      if (latest.exists) {
        this._lastCommittedStateJson = JSON.stringify(this.state);
      }
      this._pgInitialized = true;
      this._migrateState();

      let secretGenerated = false;
      if (this._configuredTokenSecret && this._configuredTokenSecret.length >= 16) {
        this.tokenSecret = this._configuredTokenSecret;
      } else if (this.state.internalTokenSecret && this.state.internalTokenSecret.length >= 32) {
        this.tokenSecret = this.state.internalTokenSecret;
      } else {
        this.tokenSecret = crypto.randomBytes(32).toString("hex");
        this.state.internalTokenSecret = this.tokenSecret;
        secretGenerated = true;
      }

      if (!latest.exists || secretGenerated) {
        this._persist("bootstrap-init");
      }
      await this.flushPersistence();
      return {
        initialized: true,
        snapshotExisted: Boolean(latest.exists),
        snapshotMeta: this._lastSnapshotMeta,
      };
    } finally {
      this._initializingPg = false;
    }
  }

  async flushPersistence() {
    if (!this.pgStore) return { flushed: true, storageMode: this.storePath ? "local-json" : "memory" };
    await this._pgPersistQueue;
    if (this._lastPersistError) {
      const err = this._lastPersistError;
      this._lastPersistError = null;
      if (this._pendingPersistCount === 0 && this._lastCommittedStateJson) {
        try {
          this.state = this._normalizeLoadedState(JSON.parse(this._lastCommittedStateJson));
        } catch {}
      }
      throw err;
    }
    return { flushed: true, storageMode: "postgresql", lastPersistMeta: this._lastPersistMeta };
  }

  _isPublicUsernameTaken(normalizedUsername, excludeActorId = "") {
    const clean = normalizePublicUsername(normalizedUsername);
    if (!clean) return false;
    for (const u of Object.values(this.state.users || {})) {
      if (!u || u.isDeleted) continue;
      if (excludeActorId && u.userId === excludeActorId) continue;
      if (normalizePublicUsername(u.publicUsername) === clean) return true;
    }
    for (const a of Object.values(this.state.admins || {})) {
      if (!a || a.isDeleted) continue;
      const adminActorId = `admin:${a.username}`;
      if (excludeActorId && adminActorId === excludeActorId) continue;
      if (normalizePublicUsername(a.publicUsername || a.username) === clean) return true;
      if (normalizePublicUsername(a.username) === clean) return true;
    }
    return false;
  }

  _generateDefaultPublicUsername(hint = "", seed = "", excludeActorId = "", allowReserved = false) {
    const asciiBase = String(hint || "")
      .toLowerCase()
      .replace(/[^a-z0-9_]+/g, "_")
      .replace(/_+/g, "_")
      .replace(/^[^a-z]+/, "")
      .replace(/_+$/, "");
    const fallbackSeed = String(seed || crypto.randomBytes(3).toString("hex"))
      .toLowerCase()
      .replace(/[^a-z0-9]/g, "")
      .slice(-6) || "member";
    let base = asciiBase.length >= 3 ? asciiBase.slice(0, 18) : `mok_${fallbackSeed}`.slice(0, 18);
    if (!/^[a-z]/.test(base)) base = `u_${base}`.slice(0, 18);
    if (base.length < 3) base = `${base}_mok`.slice(0, 18);
    if (!allowReserved && RESERVED_PUBLIC_USERNAMES.has(base)) {
      base = `${base}_mok`.slice(0, 18);
    }
    let candidate = base;
    let counter = 1;
    while (
      (!allowReserved && RESERVED_PUBLIC_USERNAMES.has(candidate)) ||
      this._isPublicUsernameTaken(candidate, excludeActorId)
    ) {
      const suffix = `_${counter++}`;
      candidate = `${base.slice(0, 24 - suffix.length)}${suffix}`;
    }
    return candidate;
  }

  _migrateState() {
    let changed = false;
    ensureBtmoNetworkState(this.state, this.nowFn());
    const profileMig = migrateLegacyProfilesAndSnapshots(this.state, new Date(this.nowFn()).toISOString());
    if (profileMig.changed) changed = true;
    for (const user of Object.values(this.state.users || {})) {
      const current = normalizePublicUsername(user.publicUsername || "");
      const check = validatePublicUsername(current, { required: true });
      if (!current || !check.valid) {
        user.publicUsername = this._generateDefaultPublicUsername(
          user.fullName || user.firstName || "",
          user.userId || user.phone || "",
          user.userId
        );
        changed = true;
      } else if (user.publicUsername !== current) {
        user.publicUsername = current;
        changed = true;
      }
    }
    // Reconcile Primary Owner and administrator structure
    let canonicalAdmin = this.state.admins?.[PRIMARY_OWNER_IDENTITY.username];
    if (!canonicalAdmin) {
      for (const [storageKey, candidate] of Object.entries(this.state.admins || {})) {
        if (
          candidate &&
          !candidate.isDeleted &&
          String(candidate.id || "").trim() === PRIMARY_OWNER_IDENTITY.id &&
          String(candidate.username || "").trim().toLowerCase() === PRIMARY_OWNER_IDENTITY.username
        ) {
          canonicalAdmin = candidate;
          if (storageKey !== PRIMARY_OWNER_IDENTITY.username) {
            delete this.state.admins[storageKey];
            this.state.admins[PRIMARY_OWNER_IDENTITY.username] = canonicalAdmin;
            changed = true;
          }
          break;
        }
      }
    }
    const canonicalPhoneUser = this.state.users?.[PRIMARY_OWNER_IDENTITY.phone];
    if (canonicalAdmin) {
      if (canonicalAdmin.isDeleted) {
        canonicalAdmin.isDeleted = false;
        canonicalAdmin.deletedAt = "";
        changed = true;
      }
      if (canonicalAdmin.id !== PRIMARY_OWNER_IDENTITY.id) {
        canonicalAdmin.id = PRIMARY_OWNER_IDENTITY.id;
        changed = true;
      }
      if (!canonicalAdmin.isPrimaryOwner) {
        canonicalAdmin.isPrimaryOwner = true;
        changed = true;
      }
      if (canonicalAdmin.role !== "Owner") {
        canonicalAdmin.role = "Owner";
        changed = true;
      }
      if (!Array.isArray(canonicalAdmin.permissions) || !canonicalAdmin.permissions.includes("ALL")) {
        canonicalAdmin.permissions = ["ALL"];
        changed = true;
      }
      if (!canonicalAdmin.phone) {
        canonicalAdmin.phone = PRIMARY_OWNER_IDENTITY.phone;
        changed = true;
      }
      if (!canonicalAdmin.displayTitle && !canonicalAdmin.firstName && !canonicalAdmin.lastName) {
        canonicalAdmin.displayTitle = PRIMARY_OWNER_IDENTITY.fullName;
        canonicalAdmin.firstName = PRIMARY_OWNER_IDENTITY.fullName;
        changed = true;
      }
      if (canonicalPhoneUser && !canonicalPhoneUser.isDeleted && canonicalAdmin.linkedUserId !== canonicalPhoneUser.userId) {
        canonicalAdmin.linkedUserId = canonicalPhoneUser.userId;
        changed = true;
      }
      if (canonicalAdmin.isRevoked || canonicalAdmin.accountStatus !== "ACTIVE") {
        canonicalAdmin.isRevoked = false;
        canonicalAdmin.accountStatus = "ACTIVE";
        canonicalAdmin.membershipStatus = "ACTIVE";
        changed = true;
      }
      if (this.state.primaryOwnerSubject !== "admin:admin") {
        this.state.primaryOwnerSubject = "admin:admin";
        changed = true;
      }
    } else if (canonicalPhoneUser && !canonicalPhoneUser.isDeleted && canonicalPhoneUser.phoneVerified && canonicalPhoneUser.role === "Owner") {
      if (this.state.primaryOwnerSubject !== `user:${PRIMARY_OWNER_IDENTITY.phone}`) {
        this.state.primaryOwnerSubject = `user:${PRIMARY_OWNER_IDENTITY.phone}`;
        changed = true;
      }
    }

    const usedAdminIds = new Set();
    if (canonicalAdmin) usedAdminIds.add(PRIMARY_OWNER_IDENTITY.id);
    for (const [storageKey, admin] of Object.entries(this.state.admins || {})) {
      if (!admin) continue;
      if (canonicalAdmin && admin !== canonicalAdmin && String(admin.id || "").trim() === PRIMARY_OWNER_IDENTITY.id) {
        const base = String(admin.username || storageKey || "secondary").trim().toLowerCase().replace(/[^a-z0-9_.-]/g, "_") || "secondary";
        let candidateId = `admin_${base}`;
        let suffix = 1;
        while (candidateId === PRIMARY_OWNER_IDENTITY.id || usedAdminIds.has(candidateId)) {
          candidateId = `admin_${base}_${suffix++}`;
        }
        admin.id = candidateId;
        changed = true;
      }
      const adminActorId = `admin:${admin.username}`;
      const isPrimary = this._isPrimaryOwnerAdminEntry(admin);
      if (!admin.id) {
        admin.id = isPrimary ? PRIMARY_OWNER_IDENTITY.id : `admin_${admin.username || storageKey}`;
        changed = true;
      }
      if (!isPrimary && (admin.id === PRIMARY_OWNER_IDENTITY.id || usedAdminIds.has(admin.id))) {
        const base = String(admin.username || storageKey || "admin").trim().toLowerCase().replace(/[^a-z0-9_.-]/g, "_") || "admin";
        let candidateId = `admin_${base}`;
        let suffix = 1;
        while (candidateId === PRIMARY_OWNER_IDENTITY.id || usedAdminIds.has(candidateId)) {
          candidateId = `admin_${base}_${suffix++}`;
        }
        admin.id = candidateId;
        changed = true;
      }
      usedAdminIds.add(admin.id);
      if (Boolean(admin.isPrimaryOwner) !== isPrimary) {
        admin.isPrimaryOwner = isPrimary;
        changed = true;
      }
      const normStatus = isPrimary ? "ACTIVE" : normalizeAdminAccountStatus(admin.accountStatus || admin.membershipStatus, admin.isRevoked || admin.isDeleted);
      if (admin.accountStatus !== normStatus) {
        admin.accountStatus = normStatus;
        changed = true;
      }
      const expectedRevoked = normStatus !== "ACTIVE";
      if (Boolean(admin.isRevoked) !== expectedRevoked) {
        admin.isRevoked = expectedRevoked;
        changed = true;
      }
      if (!admin.membershipStatus || admin.membershipStatus !== normStatus) {
        admin.membershipStatus = normStatus;
        changed = true;
      }
      const current = normalizePublicUsername(admin.publicUsername || "");
      if (!current || !/^[a-z][a-z0-9_]{2,23}$/.test(current) || current.includes("__")) {
        const preferred = normalizePublicUsername(admin.username || "");
        if (/^[a-z][a-z0-9_]{2,23}$/.test(preferred) && !preferred.includes("__") && !RESERVED_PUBLIC_USERNAMES.has(preferred) && !this._isPublicUsernameTaken(preferred, adminActorId)) {
          admin.publicUsername = preferred;
        } else {
          admin.publicUsername = this._generateDefaultPublicUsername(
            admin.username === "owner" ? "owner_mok" : (admin.username || "admin_mok"),
            admin.username || "",
            adminActorId,
            true
          );
        }
        changed = true;
      } else if (admin.publicUsername !== current) {
        admin.publicUsername = current;
        changed = true;
      }
    }

    // Consolidate legacy duplicate management chat into the single Management Hall
    if (Array.isArray(this.state.chatMessages)) {
      for (const msg of this.state.chatMessages) {
        if (msg && msg.roomId === "room_mok_management") {
          msg.roomId = "room_mok_team_forum";
          changed = true;
        }
        if (msg && !msg.senderUsername && msg.senderId) {
          const info = this._resolveSenderDisplayInfo(msg.senderId);
          if (info.publicUsername) {
            msg.senderUsername = info.publicUsername;
            changed = true;
          }
          if (info.avatarUrl && !msg.senderAvatarUrl) {
            msg.senderAvatarUrl = info.avatarUrl;
            changed = true;
          }
        }
      }
    }
    if (Array.isArray(this.state.chatRooms)) {
      const beforeLen = this.state.chatRooms.length;
      this.state.chatRooms = this.state.chatRooms.filter(
        (r) => r && r.id !== "room_mok_management" && String(r.roomType || "").toUpperCase() !== "MANAGEMENT"
      );
      if (this.state.chatRooms.length !== beforeLen) changed = true;
      const forumRoom = this.state.chatRooms.find((r) => r.id === "room_mok_team_forum");
      if (forumRoom) {
        if (forumRoom.title !== "تالار هم‌اندیشی و مدیریت MOK") {
          forumRoom.title = "تالار هم‌اندیشی و مدیریت MOK";
          changed = true;
        }
        if (!forumRoom.description || forumRoom.description.length > 90) {
          forumRoom.description = "گفتگو و هماهنگی اعضای مجاز مدیریت";
          changed = true;
        }
      }
    }
    this.state.cmsItems = this.state.cmsItems && typeof this.state.cmsItems === "object" ? this.state.cmsItems : {};
    const currentVenues = Array.isArray(this.state.cmsItems.venues) ? [...this.state.cmsItems.venues] : [];
    let venuesAdded = false;
    for (const defClub of DEFAULT_CLUB_VENUES) {
      if (!currentVenues.some((v) => v && v.id === defClub.id)) {
        currentVenues.push({ ...defClub });
        venuesAdded = true;
      }
    }
    if (venuesAdded) {
      this.state.cmsItems.venues = currentVenues;
      changed = true;
    }

    if (!this.state.mediaFiles || typeof this.state.mediaFiles !== "object" || Array.isArray(this.state.mediaFiles)) {
      this.state.mediaFiles = {};
      changed = true;
    }
    if (!Array.isArray(this.state.mediaBackups)) {
      this.state.mediaBackups = [];
      changed = true;
    }
    if (!this.state.mediaRetentionPolicy || typeof this.state.mediaRetentionPolicy !== "object") {
      this.state.mediaRetentionPolicy = { retentionDays: 30, softDeleteEnabled: true };
      changed = true;
    }
    const extractIdFromRef = (raw) => {
      const m = String(raw || "").match(/\/api\/portal\/media\/([^/?#]+)/);
      if (!m) return "";
      try {
        return path.basename(decodeURIComponent(m[1]));
      } catch {
        return "";
      }
    };
    const nowIsoMig = new Date(this.nowFn()).toISOString();
    const ensureMigratedMediaRef = (url, seed = {}) => {
      const mediaId = extractIdFromRef(url);
      if (!mediaId || this.state.mediaFiles[mediaId]) return;
      this.state.mediaFiles[mediaId] = {
        id: mediaId,
        originalName: String(seed.originalName || mediaId).slice(0, 160),
        fileType: String(seed.fileType || "other"),
        mimeType: String(seed.mimeType || "application/octet-stream").slice(0, 120),
        sizeBytes: Math.max(0, Number(seed.sizeBytes || 0)),
        storageKey: mediaId,
        uploaderUserId: String(seed.uploaderUserId || ""),
        uploaderPublicUsername: String(seed.uploaderPublicUsername || ""),
        messageId: String(seed.messageId || ""),
        roomId: String(seed.roomId || ""),
        ticketId: String(seed.ticketId || ""),
        visibility: String(seed.visibility || "public"),
        scopeId: String(seed.scopeId || ""),
        uploadStatus: "COMPLETED",
        sha256: String(seed.sha256 || ""),
        idempotencyKey: "",
        uploadedAt: String(seed.uploadedAt || nowIsoMig),
        updatedAt: nowIsoMig,
        deletedAt: "",
        purgeAfterIso: "",
        restoredAt: "",
      };
      changed = true;
    };
    for (const msg of this.state.chatMessages || []) {
      if (!msg) continue;
      const msgUrl = msg.attachmentUrl || msg.mediaUrl || "";
      if (msgUrl) {
        ensureMigratedMediaRef(msgUrl, {
          originalName: msg.attachmentName || "",
          mimeType: msg.attachmentMime || "",
          sizeBytes: msg.attachmentSizeBytes || 0,
          uploaderUserId: msg.senderId || "",
          uploaderPublicUsername: msg.senderUsername || "",
          messageId: msg.id || "",
          roomId: this._canonicalRoomId(msg.roomId || ""),
          visibility: "room",
          scopeId: this._canonicalRoomId(msg.roomId || ""),
          uploadedAt: msg.createdAt || nowIsoMig,
        });
      }
      if (Array.isArray(msg.attachments)) {
        for (const att of msg.attachments) {
          if (att?.url) {
            ensureMigratedMediaRef(att.url, {
              originalName: att.name || "",
              mimeType: att.mimeType || "",
              sizeBytes: att.sizeBytes || 0,
              uploaderUserId: msg.senderId || "",
              uploaderPublicUsername: msg.senderUsername || "",
              messageId: msg.id || "",
              roomId: this._canonicalRoomId(msg.roomId || ""),
              visibility: "room",
              scopeId: this._canonicalRoomId(msg.roomId || ""),
              uploadedAt: msg.createdAt || nowIsoMig,
            });
          }
        }
      }
    }
    for (const ticket of this.state.tickets || []) {
      if (!ticket || ticket.isDeleted) continue;
      if (ticket?.audioUrl) {
        ensureMigratedMediaRef(ticket.audioUrl, {
          originalName: ticket.audioFileName || "support_voice.m4a",
          mimeType: ticket.audioMime || "audio/mp4",
          uploaderUserId: ticket.userId || "",
          ticketId: ticket.id || "",
          visibility: "ticket",
          scopeId: ticket.id || "",
          uploadedAt: ticket.createdAt || nowIsoMig,
        });
      }
    }
    for (const u of Object.values(this.state.users || {})) {
      if (u?.avatarUrl) {
        ensureMigratedMediaRef(u.avatarUrl, {
          originalName: "avatar.jpg",
          fileType: "image",
          mimeType: "image/jpeg",
          uploaderUserId: u.userId || "",
          uploaderPublicUsername: u.publicUsername || "",
          visibility: "profile_photo",
          scopeId: u.userId || "",
        });
      }
    }
    for (const a of Object.values(this.state.admins || {})) {
      if (a?.avatarUrl) {
        ensureMigratedMediaRef(a.avatarUrl, {
          originalName: "avatar.jpg",
          fileType: "image",
          mimeType: "image/jpeg",
          uploaderUserId: `admin:${a.username}`,
          uploaderPublicUsername: a.publicUsername || a.username || "",
          visibility: "profile_photo",
          scopeId: `admin:${a.username}`,
        });
      }
    }

    if (!this.state.socialSpaces || typeof this.state.socialSpaces !== "object" || Array.isArray(this.state.socialSpaces)) {
      this.state.socialSpaces = {};
    }

    if (changed && (this.storePath || (this.pgStore && this._pgInitialized))) {
      this._persist("migrate-state");
    }
  }

  _canonicalRoomId(roomId) {
    const clean = String(roomId || "").trim().slice(0, 128);
    if (clean === "room_mok_management") return "room_mok_team_forum";
    return clean;
  }

  _resolveSenderDisplayInfo(senderId) {
    const clean = String(senderId || "").trim();
    if (!clean) return { publicUsername: "", avatarUrl: "", fullName: "", role: "" };
    if (clean.startsWith("admin:")) {
      const uname = clean.slice(6).toLowerCase();
      const adm = this.state.admins?.[uname];
      if (adm) {
        const photos = Array.isArray(adm.profilePhotos) ? adm.profilePhotos : [];
        const primary = photos.find((p) => p.isPrimary) || photos[0] || null;
        return {
          publicUsername: adm.publicUsername || adm.username || "",
          avatarUrl: primary?.imageUrl || adm.avatarUrl || adm.profileMeta?.avatarUrl || "",
          fullName: adm.displayTitle || [adm.firstName, adm.lastName].filter(Boolean).join(" ").trim() || adm.username,
          role: adm.role || "Admin",
        };
      }
    }
    const adminDirect = this.state.admins?.[clean.toLowerCase()];
    if (adminDirect) {
      const photos = Array.isArray(adminDirect.profilePhotos) ? adminDirect.profilePhotos : [];
      const primary = photos.find((p) => p.isPrimary) || photos[0] || null;
      return {
        publicUsername: adminDirect.publicUsername || adminDirect.username || "",
        avatarUrl: primary?.imageUrl || adminDirect.avatarUrl || adminDirect.profileMeta?.avatarUrl || "",
        fullName: adminDirect.displayTitle || [adminDirect.firstName, adminDirect.lastName].filter(Boolean).join(" ").trim() || adminDirect.username,
        role: adminDirect.role || "Admin",
      };
    }
    const user = this._findUser(clean);
    if (user) {
      const photos = Array.isArray(user.profilePhotos) ? user.profilePhotos : [];
      const primary = photos.find((p) => p.isPrimary) || photos[0] || null;
      return {
        publicUsername: user.publicUsername || "",
        avatarUrl: primary?.imageUrl || user.avatarUrl || user.profileMeta?.avatarUrl || "",
        fullName: user.fullName || [user.firstName, user.lastName].filter(Boolean).join(" ").trim() || "",
        role: user.role || "USER",
      };
    }
    return { publicUsername: "", avatarUrl: "", fullName: "", role: "" };
  }

  _formatChatMessageForViewer(msg, { viewerActorId = "", isMgmtViewer = false } = {}) {
    if (!msg || typeof msg !== "object") return msg;
    const rawSenderId = String(msg.senderId || "").trim();
    const senderInfo = this._resolveSenderDisplayInfo(rawSenderId);
    const normalizedViewer = String(viewerActorId || "").trim();
    const isMine = Boolean(
      normalizedViewer && (
        rawSenderId === normalizedViewer ||
        `admin:${rawSenderId}` === normalizedViewer ||
        rawSenderId === `admin:${normalizedViewer}`
      )
    );
    const readByArr = Array.isArray(msg.readBy) ? msg.readBy : [];
    const isReadByOthers = readByArr.some((id) => id && id !== rawSenderId && `admin:${id}` !== rawSenderId);
    const resolvedUsername = senderInfo.publicUsername || msg.senderUsername || "";
    const resolvedAvatar = senderInfo.avatarUrl || msg.senderAvatarUrl || "";
    const resolvedName = senderInfo.fullName || msg.senderName || "";
    const modReactions = this.state.portalConfig?.mok_chat_moderation?.messageReactions?.[msg.id];
    const mergedReactions = (modReactions && typeof modReactions === "object")
      ? modReactions
      : (msg.reactions && typeof msg.reactions === "object" ? msg.reactions : {});
    const resolvedType = String(msg.messageType || msg.mediaType || "TEXT").trim() || "TEXT";
    const resolvedAttachment = String(msg.attachmentUrl || msg.mediaUrl || "").trim();
    const parsedEpoch = msg.createdAtEpochMs || (msg.createdAt ? Date.parse(msg.createdAt) || 0 : 0);
    return {
      ...msg,
      roomId: this._canonicalRoomId(msg.roomId),
      senderId: isMgmtViewer || isMine ? rawSenderId : "",
      senderName: resolvedName,
      senderUsername: resolvedUsername,
      senderAvatarUrl: resolvedAvatar,
      messageType: resolvedType,
      mediaType: resolvedType,
      attachmentUrl: resolvedAttachment,
      mediaUrl: resolvedAttachment,
      clientMessageId: String(msg.clientMessageId || ""),
      editedAt: String(msg.editedAt || ""),
      isEdited: Boolean(msg.isEdited || msg.editedAt),
      forwardedFromName: String(msg.forwardedFromName || ""),
      replyToSenderName: String(msg.replyToSenderName || ""),
      linkPreview: msg.linkPreview && typeof msg.linkPreview === "object" ? msg.linkPreview : null,
      attachments: Array.isArray(msg.attachments) ? msg.attachments : [],
      reactions: mergedReactions,
      createdAtEpochMs: parsedEpoch,
      isMine,
      isReadByOthers,
      readCount: readByArr.length,
      readBy: isMgmtViewer ? readByArr : [],
    };
  }

  _resolvePrimaryOwnerSubject() {
    const canonicalAdmin = this.state.admins?.[PRIMARY_OWNER_IDENTITY.username];
    if (canonicalAdmin && !canonicalAdmin.isDeleted) {
      return `admin:${PRIMARY_OWNER_IDENTITY.username}`;
    }
    const byStableId = Object.values(this.state.admins || {}).find(
      (a) => a && !a.isDeleted && String(a.id || "").trim() === PRIMARY_OWNER_IDENTITY.id
    );
    if (byStableId) {
      return `admin:${String(byStableId.username || PRIMARY_OWNER_IDENTITY.username).trim().toLowerCase()}`;
    }
    const phoneOwner = this.state.users?.[PRIMARY_OWNER_IDENTITY.phone];
    if (phoneOwner && !phoneOwner.isDeleted && Boolean(phoneOwner.phoneVerified) && phoneOwner.role === "Owner") {
      return `user:${PRIMARY_OWNER_IDENTITY.phone}`;
    }
    const storedSubject = String(this.state.primaryOwnerSubject || "").trim().toLowerCase();
    if (storedSubject.startsWith("admin:")) {
      const uname = storedSubject.slice(6);
      const adm = this.state.admins?.[uname];
      if (adm && !adm.isDeleted && adm.role === "Owner") return storedSubject;
    }
    // Never fall back to an arbitrary admin merely because role === "Owner".
    return "";
  }

  _isPrimaryOwnerAdminEntry(admin) {
    if (!admin || admin.isDeleted) return false;
    const aid = String(admin.id || "").trim();
    const uname = String(admin.username || "").trim().toLowerCase();
    const canonicalAdmin = this.state.admins?.[PRIMARY_OWNER_IDENTITY.username];
    if (canonicalAdmin && !canonicalAdmin.isDeleted) {
      if (aid) {
        return aid === PRIMARY_OWNER_IDENTITY.id && uname === PRIMARY_OWNER_IDENTITY.username;
      }
      return uname === PRIMARY_OWNER_IDENTITY.username;
    }
    const byStableId = Object.values(this.state.admins || {}).find(
      (a) => a && !a.isDeleted && String(a.id || "").trim() === PRIMARY_OWNER_IDENTITY.id
    );
    if (byStableId) {
      return (
        aid === PRIMARY_OWNER_IDENTITY.id &&
        uname === String(byStableId.username || "").trim().toLowerCase()
      );
    }
    const phoneOwner = this.state.users?.[PRIMARY_OWNER_IDENTITY.phone];
    if (phoneOwner && !phoneOwner.isDeleted && Boolean(phoneOwner.phoneVerified) && phoneOwner.role === "Owner") {
      return false;
    }
    const storedSubject = String(this.state.primaryOwnerSubject || "").trim().toLowerCase();
    if (storedSubject && storedSubject === `admin:${uname}` && admin.role === "Owner") {
      return true;
    }
    return false;
  }

  _isPrimaryOwnerUserEntry(user) {
    if (!user || user.isDeleted || !Boolean(user.phoneVerified) || user.role !== "Owner") return false;
    if (String(user.userId || "").trim() === PRIMARY_OWNER_IDENTITY.id) return true;
    const normPhone = normalizePhone(user.phone || "");
    if (normPhone === PRIMARY_OWNER_IDENTITY.phone || String(user.phone || "") === PRIMARY_OWNER_IDENTITY.phone) return true;
    return false;
  }

  _recordAuditLog({
    actorId = "",
    actorUsername,
    actorRole = "",
    actorFullName = "",
    actorPhone = "",
    ipAddress = "",
    loginAt = "",
    action,
    targetType = "",
    targetId = "",
    result = "SUCCESS",
    summary = "",
    metadata = {},
  }) {
    this.state.auditLogs = this.state.auditLogs || [];
    const safeActorUsername = String(actorUsername || "system").slice(0, 120);
    const resolvedActorId = String(actorId || (safeActorUsername === "system" ? "system" : `admin:${safeActorUsername}`)).slice(0, 128);
    const cleanResult = String(result || "SUCCESS").trim().toUpperCase() === "FAILURE" ? "FAILURE" : "SUCCESS";
    const matchedAdmin = this.state.admins?.[safeActorUsername]
      || Object.values(this.state.admins || {}).find((a) => a && (a.id === resolvedActorId || a.username === safeActorUsername))
      || null;
    const resolvedFullName = String(
      actorFullName
        || matchedAdmin?.fullName
        || `${matchedAdmin?.firstName || ""} ${matchedAdmin?.lastName || ""}`.trim()
        || matchedAdmin?.displayTitle
        || ""
    ).trim().slice(0, 140);
    const resolvedPhone = String(actorPhone || matchedAdmin?.phone || "").trim().slice(0, 40);
    const resolvedIp = String(ipAddress || metadata?.ipAddress || metadata?.ip || "").trim().slice(0, 64);
    const resolvedLoginAt = String(loginAt || matchedAdmin?.lastLoginAt || "").trim().slice(0, 64);
    const safeMeta = sanitizeAuditMetadata(metadata);
    const entry = {
      id: `audit_${crypto.randomBytes(6).toString("hex")}`,
      actorId: resolvedActorId,
      actorUsername: safeActorUsername,
      actorFullName: resolvedFullName,
      actorPhone: resolvedPhone,
      actorRole: String(actorRole || matchedAdmin?.role || "").slice(0, 60),
      ipAddress: resolvedIp,
      loginAt: resolvedLoginAt,
      action: String(action || "ACTION").slice(0, 80),
      actionType: String(action || "ACTION").slice(0, 80),
      targetType: String(targetType || "").slice(0, 80),
      targetId: String(targetId || "").slice(0, 128),
      result: cleanResult,
      summary: String(summary || "").slice(0, 500),
      changeDetails: String(summary || "").slice(0, 500),
      metadata: safeMeta,
      createdAt: new Date(this.nowFn()).toISOString(),
    };
    this.state.auditLogs.unshift(entry);
    if (this.state.auditLogs.length > 500) {
      this.state.auditLogs = this.state.auditLogs.slice(0, 500);
    }
    return entry;
  }

  _persist(reason = "mutation") {
    if (this.pgStore) {
      if (!this._pgInitialized && !this._initializingPg) {
        throw new PgStoreError(
          "PG_NOT_INITIALIZED",
          "ذخیره‌سازی PostgreSQL پیش از مقداردهی اولیه مجاز نیست.",
          { status: 503, retryable: true }
        );
      }
      const snapshotCopy = JSON.parse(JSON.stringify(this.state));
      const serializedCopy = JSON.stringify(snapshotCopy);
      this._pendingPersistCount += 1;
      this._pgPersistQueue = this._pgPersistQueue
        .catch(() => {})
        .then(async () => {
          try {
            const meta = await this.pgStore.saveSnapshot(snapshotCopy, { reason });
            this._lastPersistMeta = meta;
            this._lastSnapshotMeta = meta;
            this._lastCommittedStateJson = serializedCopy;
            this._lastPersistError = null;
          } catch (err) {
            this._lastPersistError = err;
          } finally {
            this._pendingPersistCount = Math.max(0, this._pendingPersistCount - 1);
          }
        });
      return;
    }
    if (this.requirePostgres) {
      throw new PgStoreError(
        "PG_STORE_REQUIRED",
        "حالت PostgreSQL فعال است و هیچ ذخیره جایگزین JSON مجاز نیست.",
        { status: 500 }
      );
    }
    if (!this.storePath) return;
    const dir = path.dirname(this.storePath);
    fs.mkdirSync(dir, { recursive: true });
    const tmpPath = `${this.storePath}.tmp.${process.pid}.${crypto.randomBytes(4).toString("hex")}`;
    try {
      fs.writeFileSync(tmpPath, JSON.stringify(this.state, null, 2), { mode: 0o600 });
      fs.renameSync(tmpPath, this.storePath);
    } catch (err) {
      try {
        if (fs.existsSync(tmpPath)) fs.unlinkSync(tmpPath);
      } catch {}
      throw err;
    }
  }

  bootstrapOwnerIfNeeded({ username, initialPassword } = {}) {
    if (this.state.bootstrapCompleted) {
      return { created: false, reason: "BOOTSTRAP_ALREADY_COMPLETED" };
    }
    const existingOwners = Object.values(this.state.admins).filter((a) => a && !a.isDeleted && a.role === "Owner");
    if (existingOwners.length > 0) {
      this.state.bootstrapCompleted = true;
      this._persist();
      return { created: false, reason: "EXISTING_OWNER_PRESERVED" };
    }
    if (!username || !initialPassword) {
      return { created: false, reason: "BOOTSTRAP_ENV_NOT_CONFIGURED" };
    }

    const normalized = String(username).trim().toLowerCase();
    if (this.state.admins[normalized]) {
      return { created: false, reason: "USERNAME_EXISTS" };
    }

    const isCanonicalAdmin = normalized === PRIMARY_OWNER_IDENTITY.username;
    const linkedPhoneUser = isCanonicalAdmin ? this.state.users?.[PRIMARY_OWNER_IDENTITY.phone] : null;
    const existingPhoneOwner = this.state.users?.[PRIMARY_OWNER_IDENTITY.phone];
    const hasVerifiedPhoneOwner = Boolean(
      existingPhoneOwner && !existingPhoneOwner.isDeleted && existingPhoneOwner.phoneVerified && existingPhoneOwner.role === "Owner"
    );
    this.state.admins[normalized] = {
      id: isCanonicalAdmin ? PRIMARY_OWNER_IDENTITY.id : `admin_${normalized}`,
      username: normalized,
      publicUsername: this._generateDefaultPublicUsername(
        normalized === "owner" ? "owner_mok" : normalized,
        normalized,
        `admin:${normalized}`,
        true
      ),
      role: "Owner",
      isPrimaryOwner: isCanonicalAdmin || !hasVerifiedPhoneOwner,
      permissions: ["ALL"],
      phone: isCanonicalAdmin ? PRIMARY_OWNER_IDENTITY.phone : "",
      firstName: isCanonicalAdmin ? PRIMARY_OWNER_IDENTITY.fullName : "",
      lastName: "",
      displayTitle: isCanonicalAdmin ? PRIMARY_OWNER_IDENTITY.fullName : "",
      linkedUserId: linkedPhoneUser?.userId || "",
      accountStatus: "ACTIVE",
      membershipStatus: "ACTIVE",
      isRevoked: false,
      revokedAt: "",
      mustChangePassword: true,
      initialPasswordInvalidated: false,
      initialPasswordDigest: crypto.createHash("sha256").update(String(initialPassword)).digest("hex"),
      passwordHash: hashPassword(String(initialPassword)),
      tokenVersion: 1,
      createdAt: new Date(this.nowFn()).toISOString(),
      updatedAt: new Date(this.nowFn()).toISOString(),
    };
    this.state.primaryOwnerSubject = `admin:${normalized}`;
    this.state.bootstrapCompleted = true;
    this._persist();
    return { created: true, username: normalized };
  }

  _issueToken({ subject, audience, role, tokenVersion, mustChangePassword = false }) {
    const payload = {
      sub: subject,
      aud: audience,
      role,
      tv: tokenVersion,
      mcp: Boolean(mustChangePassword),
      exp: this.nowFn() + SESSION_TTL_MS,
    };
    const encoded = Buffer.from(JSON.stringify(payload), "utf8").toString("base64url");
    const sig = crypto
      .createHmac("sha256", this.tokenSecret)
      .update(encoded)
      .digest("base64url");
    return `${encoded}.${sig}`;
  }

  verifyToken(token) {
    if (typeof token !== "string" || !token.includes(".")) {
      return { ok: false, status: 401, code: "INVALID_TOKEN", message: "نشست نامعتبر است." };
    }
    const [encoded, sig] = token.split(".");
    const expectedSig = crypto
      .createHmac("sha256", this.tokenSecret)
      .update(encoded)
      .digest("base64url");
    const sigBuf = Buffer.from(sig);
    const expBuf = Buffer.from(expectedSig);
    if (sigBuf.length !== expBuf.length || !crypto.timingSafeEqual(sigBuf, expBuf)) {
      return { ok: false, status: 401, code: "INVALID_SIGNATURE", message: "توکن نامعتبر است." };
    }
    let payload;
    try {
      payload = JSON.parse(Buffer.from(encoded, "base64url").toString("utf8"));
    } catch {
      return { ok: false, status: 401, code: "MALFORMED_TOKEN", message: "توکن نامعتبر است." };
    }
    if (this.nowFn() > payload.exp) {
      return { ok: false, status: 401, code: "TOKEN_EXPIRED", message: "نشست شما منقضی شده است." };
    }

    if (payload.aud === "admin") {
      const admin = this.state.admins[payload.sub];
      if (!admin || admin.isDeleted || admin.tokenVersion !== payload.tv) {
        return { ok: false, status: 401, code: "SESSION_REVOKED", message: "نشست قبلی لغو شده است. لطفاً مجدداً وارد شوید." };
      }
      const isPrimary = this._isPrimaryOwnerAdminEntry(admin);
      const acctStatus = isPrimary ? "ACTIVE" : normalizeAdminAccountStatus(admin.accountStatus || admin.membershipStatus, admin.isRevoked);
      if (acctStatus === "SUSPENDED") {
        return { ok: false, status: 401, code: "ADMIN_SUSPENDED", message: "این حساب مدیریتی موقتاً تعلیق شده است." };
      }
      if (admin.isRevoked || acctStatus === "INACTIVE") {
        return { ok: false, status: 401, code: "SESSION_REVOKED", message: "نشست قبلی لغو شده است. لطفاً مجدداً وارد شوید." };
      }
      admin.isPrimaryOwner = isPrimary;
      admin.accountStatus = acctStatus;
      return { ok: true, audience: "admin", admin, payload };
    }

    if (payload.aud === "user") {
      const user = this.state.users[payload.sub];
      if (!user || user.tokenVersion !== payload.tv || user.isRevoked || user.isDeleted) {
        return { ok: false, status: 401, code: "SESSION_REVOKED", message: "نشست شما لغو شده است." };
      }
      if (String(user.accountStatus || "").toUpperCase() === "SUSPENDED") {
        return { ok: false, status: 401, code: "ADMIN_SUSPENDED", message: "این حساب موقتاً تعلیق شده است." };
      }
      const isVerifiedStaff = Boolean(user.phoneVerified) && ["Owner", "Admin"].includes(user.role);
      if (isVerifiedStaff) {
        const perms = Array.isArray(user.permissions) && user.permissions.length > 0
          ? user.permissions
          : defaultPermissionsForAdminRole(user.role);
        const isPrimary = this._isPrimaryOwnerUserEntry(user);
        const projectedAdmin = {
          id: user.userId,
          username: user.phone,
          role: user.role,
          isPrimaryOwner: isPrimary,
          permissions: perms,
          managedOrganizationId: user.managedOrganizationId || "",
          displayTitle: user.fullName || "",
          accountStatus: normalizeAdminAccountStatus(user.accountStatus || user.membershipStatus, user.isRevoked),
          isRevoked: Boolean(user.isRevoked),
          mustChangePassword: false,
          tokenVersion: user.tokenVersion,
        };
        return { ok: true, audience: "admin", admin: projectedAdmin, user, payload };
      }
      return { ok: true, audience: "user", user, payload };
    }

    return { ok: false, status: 401, code: "INVALID_AUDIENCE", message: "نشست نامعتبر است." };
  }

  _checkRateLimit(key) {
    const now = this.nowFn();
    const record = this.attempts.get(key) || { count: 0, lockedUntil: 0 };
    if (record.lockedUntil > now) {
      const retryAfterSeconds = Math.ceil((record.lockedUntil - now) / 1000);
      return {
        blocked: true,
        status: 429,
        code: "RATE_LIMITED",
        retryAfterSeconds,
        message: `تلاش‌های ناموفق بیش از حد مجاز بوده است. لطفاً ${Math.ceil(retryAfterSeconds / 60)} دقیقه دیگر تلاش کنید.`,
      };
    }
    return { blocked: false, record, now };
  }

  _recordFailure(key, record, now) {
    const nextCount = record.count + 1;
    const lockedUntil = nextCount >= MAX_FAILED_ATTEMPTS ? now + LOCKOUT_MS : 0;
    this.attempts.set(key, { count: nextCount, lockedUntil });
    return {
      ok: false,
      status: lockedUntil > 0 ? 429 : 401,
      code: lockedUntil > 0 ? "RATE_LIMITED" : "INVALID_CREDENTIALS",
      retryAfterSeconds: lockedUntil > 0 ? Math.ceil(LOCKOUT_MS / 1000) : 0,
      message: lockedUntil > 0
        ? "حساب موقتاً به دلیل تلاش‌های ناموفق متعدد قفل شد."
        : "نام کاربری/شماره موبایل یا رمز عبور نادرست است.",
    };
  }

  // --- REGULAR USER & AMBASSADOR AUTH (MOBILE PHONE + PASSWORD, NO GMAIL, NO OTP) ---

  registerUser({
    firstName = "",
    lastName = "",
    phone,
    password,
    confirmPassword,
    publicUsername,
    role = "USER",
    organizationId = "",
    position = "PUBLIC",
    ageGroup = "",
    primaryInstrument = "",
    goalSummary = "",
    city = "",
    specialty = "",
    bio = "",
    profileMeta = {},
  }) {
    const normalizedPhone = isStrictIranianMobile(phone);
    if (!normalizedPhone) {
      return { ok: false, status: 400, code: "INVALID_PHONE", message: "شماره موبایل معتبر وارد کنید (مثال: 09123456789)." };
    }
    const rawMeta = profileMeta && typeof profileMeta === "object" && !Array.isArray(profileMeta)
      ? stripNationalIdKeys(profileMeta)
      : {};
    if (typeof password !== "string" || password.length < 8) {
      return { ok: false, status: 400, code: "WEAK_PASSWORD", message: "رمز عبور باید حداقل ۸ کاراکتر باشد." };
    }
    if (password !== confirmPassword) {
      return { ok: false, status: 400, code: "PASSWORD_MISMATCH", message: "رمز عبور و تکرار آن مطابقت ندارند." };
    }
    if (this.state.users[normalizedPhone]) {
      return { ok: false, status: 409, code: "DUPLICATE_PHONE", message: "این شماره موبایل قبلاً ثبت شده است." };
    }

    const normFields = normalizeOptionalProfileFields({
      firstName,
      lastName,
      city,
      specialty,
      bio,
      ageGroup,
      primaryInstrument,
      goalSummary,
      profileMeta: rawMeta,
    });
    const rawPublicUsername = publicUsername !== undefined ? publicUsername : rawMeta.publicUsername;
    const hasExplicitUsername = String(rawPublicUsername || "").trim().length > 0;
    const userId = `u_${crypto.randomBytes(8).toString("hex")}`;
    let resolvedPublicUsername = "";
    if (hasExplicitUsername) {
      const uCheck = validatePublicUsername(rawPublicUsername, { required: true });
      if (!uCheck.valid) {
        return { ok: false, status: 400, code: uCheck.code, message: uCheck.message };
      }
      if (this._isPublicUsernameTaken(uCheck.normalized, userId)) {
        return {
          ok: false,
          status: 409,
          code: "DUPLICATE_PUBLIC_USERNAME",
          message: "این نام کاربری قبلاً انتخاب شده است. لطفاً نام کاربری دیگری انتخاب کنید.",
        };
      }
      resolvedPublicUsername = uCheck.normalized;
    } else {
      const hint = `${normFields.firstName}_${normFields.lastName}`.replace(/^_+$/, "");
      resolvedPublicUsername = this._generateDefaultPublicUsername(hint, userId, userId);
    }

    const safeRole = role === "STUDENT" ? "STUDENT" : "USER";
    const cleanMeta = sanitizePublicProfileMeta(normFields.profileMeta);
    delete cleanMeta.publicUsername;
    const nowIso = new Date(this.nowFn()).toISOString();
    const draftState = computeProfileState({
      ...normFields,
      phone: normalizedPhone,
      profileMeta: cleanMeta,
    });
    const userRecord = {
      userId,
      publicUsername: resolvedPublicUsername,
      firstName: normFields.firstName,
      lastName: normFields.lastName,
      fullName: normFields.fullName,
      city: normFields.city,
      specialty: normFields.specialty,
      bio: normFields.bio,
      phone: normalizedPhone,
      phoneVerified: false, // SMS/OTP disabled in current release
      role: safeRole, // Only USER or STUDENT allowed at self-registration
      angelsStatus: "NONE",
      organizationId: String(organizationId || "").slice(0, 128),
      managedOrganizationId: "",
      assignedOrgTitle: "",
      position: String(position || "PUBLIC").slice(0, 32),
      ageGroup: normFields.ageGroup,
      primaryInstrument: normFields.primaryInstrument,
      goalSummary: normFields.goalSummary,
      avatarUrl: String(normFields.avatarUrl || cleanMeta.avatarUrl || "").trim().slice(0, 1200),
      profilePhotos: [],
      profileMeta: cleanMeta,
      isProfileCreated: draftState.isProfileCreated,
      profileCompletedBy: draftState.isProfileCreated ? "USER" : "",
      profileCreatedAt: draftState.isProfileCreated ? nowIso : "",
      profileUpdatedAt: draftState.isProfileCreated ? nowIso : "",
      chatRulesAccepted: false,
      blockedUserIds: [],
      passwordHash: hashPassword(password),
      tokenVersion: 1,
      createdAt: nowIso,
      updatedAt: nowIso,
    };
    this.state.users[normalizedPhone] = userRecord;
    this._persist();

    const token = this._issueToken({
      subject: normalizedPhone,
      audience: "user",
      role: safeRole,
      tokenVersion: 1,
    });
    return {
      ok: true,
      status: 201,
      data: this._formatUserSessionResponse(userRecord, token),
    };
  }

  updateOwnProfile({
    token,
    firstName,
    lastName,
    phone,
    publicUsername,
    position,
    organizationId,
    role,
    angelsStatus,
    ageGroup,
    primaryInstrument,
    goalSummary,
    city,
    specialty,
    bio,
    profileMeta,
  }) {
    const auth = this.verifyToken(token);
    if (!auth.ok) return auth;
    if (role !== undefined && String(role).trim()) {
      const currentRole = auth.user ? (auth.user.role || "USER") : auth.admin?.role;
      if (String(role).trim() !== currentRole) {
        return {
          ok: false,
          status: 403,
          code: "SELF_ROLE_CHANGE_FORBIDDEN",
          message: "امکان تغییر نقش کاربری خود از طریق ویرایش پروفایل وجود ندارد.",
        };
      }
    }

    const mergedMetaInput = stripNationalIdKeys(
      profileMeta && typeof profileMeta === "object" && !Array.isArray(profileMeta)
        ? { ...profileMeta }
        : {}
    );

    if (position !== undefined) {
      const cleanPos = String(position || "").trim().toUpperCase();
      if (!USER_POSITIONS.includes(cleanPos)) {
        return {
          ok: false,
          status: 400,
          code: "INVALID_POSITION",
          message: "دسته‌بندی عضویت انتخاب‌شده معتبر نیست.",
        };
      }
    }

    const rawPublicUsername = publicUsername !== undefined ? publicUsername : mergedMetaInput.publicUsername;
    delete mergedMetaInput.publicUsername;
    let validatedPublicUsername = undefined;
    if (rawPublicUsername !== undefined && String(rawPublicUsername).trim().length > 0) {
      const actorId = auth.user ? auth.user.userId : `admin:${auth.admin.username}`;
      const uCheck = validatePublicUsername(rawPublicUsername, { required: true });
      if (!uCheck.valid) {
        return { ok: false, status: 400, code: uCheck.code, message: uCheck.message };
      }
      if (this._isPublicUsernameTaken(uCheck.normalized, actorId)) {
        return {
          ok: false,
          status: 409,
          code: "DUPLICATE_PUBLIC_USERNAME",
          message: "این نام کاربری قبلاً انتخاب شده است. لطفاً نام کاربری دیگری انتخاب کنید.",
        };
      }
      validatedPublicUsername = uCheck.normalized;
    }

    if (auth.audience === "admin" && !auth.user) {
      const admin = auth.admin;
      if (admin.mustChangePassword) {
        return {
          ok: false,
          status: 403,
          code: "PASSWORD_CHANGE_REQUIRED",
          message: "ابتدا باید رمز عبور اولیه را تغییر دهید.",
        };
      }
      const fName = String(firstName ?? admin.firstName ?? admin.displayTitle ?? admin.username).trim().slice(0, 80);
      const lName = String(lastName ?? admin.lastName ?? "").trim().slice(0, 80);
      const isPrimarySelf = this._isPrimaryOwnerAdminEntry(admin);
      if (phone !== undefined && String(phone).trim()) {
        const normalizedPhone = normalizePhone(phone);
        if (!normalizedPhone) {
          return { ok: false, status: 400, code: "INVALID_PHONE", message: "شماره تماس معتبر وارد کنید." };
        }
        if (normalizedPhone === PRIMARY_OWNER_IDENTITY.phone && !isPrimarySelf) {
          return {
            ok: false,
            status: 403,
            code: "RESERVED_PRIMARY_OWNER_PHONE",
            message: "این شماره تماس متعلق به مالک اصلی سیستم است و قابل ثبت برای سایر مدیران نیست.",
          };
        }
        admin.phone = normalizedPhone;
      } else if (phone !== undefined) {
        admin.phone = "";
      }
      admin.firstName = fName;
      admin.lastName = lName;
      admin.displayTitle = `${fName} ${lName}`.trim().slice(0, 120) || admin.username;
      if (validatedPublicUsername !== undefined) {
        admin.publicUsername = validatedPublicUsername;
      }
      if (organizationId !== undefined) {
        admin.managedOrganizationId = String(organizationId || "").trim().slice(0, 128);
      }
      if (position !== undefined) {
        admin.position = String(position).trim().toUpperCase();
      }
      if (ageGroup !== undefined) admin.ageGroup = String(ageGroup || "").trim().slice(0, 60);
      if (primaryInstrument !== undefined) admin.primaryInstrument = String(primaryInstrument || "").trim().slice(0, 120);
      if (goalSummary !== undefined) admin.goalSummary = String(goalSummary || "").trim().slice(0, 500);
      if (city !== undefined) admin.city = String(city || "").trim().slice(0, 100);
      if (specialty !== undefined) admin.specialty = String(specialty || "").trim().slice(0, 140);
      if (bio !== undefined) admin.bio = String(bio || "").trim().slice(0, 600);
      if (angelsStatus !== undefined && ANGELS_STATUSES.includes(String(angelsStatus).trim().toUpperCase())) {
        admin.angelsStatus = String(angelsStatus).trim().toUpperCase();
      }
      if (role !== undefined && String(role).trim()) {
        const nextRole = String(role).trim();
        if (nextRole !== admin.role) {
          return {
            ok: false,
            status: 403,
            code: "SELF_ROLE_CHANGE_FORBIDDEN",
            message: "امکان تغییر نقش کاربری خود از طریق ویرایش پروفایل وجود ندارد.",
          };
        }
      }
      const nextMeta = sanitizePublicProfileMeta(stripNationalIdKeys({ ...(admin.profileMeta || {}), ...mergedMetaInput }));
      if (city !== undefined) nextMeta.city = admin.city;
      if (specialty !== undefined) nextMeta.specialty = admin.specialty;
      if (bio !== undefined) nextMeta.bio = admin.bio;
      delete admin.nationalCode;
      delete admin.nationalId;
      if (profileMeta?.avatarUrl !== undefined) {
        const cleanAv = String(profileMeta.avatarUrl || "").trim().slice(0, 350000);
        if (cleanAv) {
          nextMeta.avatarUrl = cleanAv;
          admin.avatarUrl = cleanAv;
        } else {
          delete nextMeta.avatarUrl;
          admin.avatarUrl = "";
          admin.profilePhotos = [];
        }
      } else {
        const photos = Array.isArray(admin.profilePhotos) ? admin.profilePhotos : [];
        const primaryPhoto = photos.find((p) => p.isPrimary) || photos[0] || null;
        admin.avatarUrl = primaryPhoto?.imageUrl || admin.avatarUrl || nextMeta.avatarUrl || "";
      }
      admin.profileMeta = nextMeta;
      const photos = Array.isArray(admin.profilePhotos) ? admin.profilePhotos : [];
      admin.updatedAt = new Date(this.nowFn()).toISOString();
      this._persist();
      const isPrimary = this._isPrimaryOwnerAdminEntry(admin);
      return {
        ok: true,
        status: 200,
        data: {
          token,
          authenticated: true,
          audience: "admin",
          id: isPrimary ? PRIMARY_OWNER_IDENTITY.id : (admin.id || `admin_${admin.username}`),
          userId: `admin:${admin.username}`,
          username: admin.username,
          publicUsername: admin.publicUsername || "",
          firstName: admin.firstName || "",
          lastName: admin.lastName || "",
          fullName: admin.displayTitle || admin.username,
          displayTitle: admin.displayTitle || admin.username,
          phone: admin.phone || "",
          city: admin.city || nextMeta.city || "",
          specialty: admin.specialty || nextMeta.specialty || "",
          bio: admin.bio || nextMeta.bio || "",
          isProfileCreated: true,
          profileCompletedBy: "ADMIN",
          profileCompletionPercent: 100,
          identityComplete: true,
          missingIdentityFields: [],
          phoneVerified: true,
          role: admin.role,
          roleLabel: isPrimary ? "مالک اصلی سیستم" : (admin.role === "Owner" ? "مالک فرعی" : roleToPersianLabel(admin.role)),
          isPrimaryOwner: isPrimary,
          adminTier: getAdminRoleRank(admin.role, isPrimary),
          accountStatus: isPrimary ? "ACTIVE" : normalizeAdminAccountStatus(admin.accountStatus || admin.membershipStatus, admin.isRevoked),
          permissions: admin.permissions || [],
          organizationId: admin.managedOrganizationId || "",
          managedOrganizationId: admin.managedOrganizationId || "",
          position: admin.position || "SPECIALIZED",
          isRevoked: Boolean(admin.isRevoked),
          mustChangePassword: Boolean(admin.mustChangePassword),
          tokenVersion: admin.tokenVersion || 1,
          angelsStatus: admin.angelsStatus || "APPROVED",
          ageGroup: admin.ageGroup || "",
          primaryInstrument: admin.primaryInstrument || "",
          goalSummary: admin.goalSummary || "",
          avatarUrl: admin.avatarUrl || "",
          profilePhotos: photos,
          profileMeta: admin.profileMeta || {},
          createdAt: admin.createdAt || "",
        },
      };
    }

    if (auth.audience !== "user" && !auth.user) {
      return { ok: false, status: 400, code: "USER_REQUIRED", message: "ویرایش پروفایل فقط برای حساب کاربری مجاز است." };
    }

    const u = auth.user;
    const isAdminActor = auth.audience === "admin";
    if (!isAdminActor) {
      if (role !== undefined && String(role).trim() && String(role).trim() !== String(u.role || "USER")) {
        return {
          ok: false,
          status: 403,
          code: "ROLE_ESCALATION_FORBIDDEN",
          message: "تغییر سطح کاربری فقط توسط مدیر مجاز است.",
        };
      }
      if (angelsStatus !== undefined && String(angelsStatus).trim() && String(angelsStatus).trim().toUpperCase() !== String(u.angelsStatus || "NONE").toUpperCase()) {
        return {
          ok: false,
          status: 403,
          code: "ANGELS_STATUS_FORBIDDEN",
          message: "تغییر وضعیت عضویت انجلز فقط توسط مدیر مجاز است.",
        };
      }
    }

    let nextToken = token;
    const effectivePhoneInput = phone !== undefined ? phone : u.phone;
    const normalizedPhone = isStrictIranianMobile(effectivePhoneInput);
    if (!normalizedPhone) {
      return { ok: false, status: 400, code: "INVALID_PHONE", message: "شماره موبایل معتبر وارد کنید (مثال: 09123456789)." };
    }
    if (normalizedPhone !== u.phone) {
      if (normalizedPhone === PRIMARY_OWNER_IDENTITY.phone && u.role === "Owner" && !this._isPrimaryOwnerUserEntry(u)) {
        return {
          ok: false,
          status: 403,
          code: "RESERVED_PRIMARY_OWNER_PHONE",
          message: "این شماره موبایل متعلق به مالک اصلی سیستم است.",
        };
      }
      const clash = this.state.users[normalizedPhone];
      if (clash && clash.userId !== u.userId) {
        return { ok: false, status: 409, code: "DUPLICATE_PHONE", message: "این شماره موبایل قبلاً برای حساب دیگری ثبت شده است." };
      }
      const oldPhone = u.phone;
      delete this.state.users[oldPhone];
      u.phone = normalizedPhone;
      this.state.users[normalizedPhone] = u;
      const effectiveRole = (["Owner", "Admin"].includes(u.role) && !u.phoneVerified) ? "USER" : (u.role || "USER");
      nextToken = this._issueToken({
        subject: normalizedPhone,
        audience: "user",
        role: effectiveRole,
        tokenVersion: u.tokenVersion || 1,
      });
    }

    const norm = normalizeOptionalProfileFields({
      firstName,
      lastName,
      city,
      specialty,
      bio,
      ageGroup,
      primaryInstrument,
      goalSummary,
      profileMeta: mergedMetaInput,
    }, u);

    u.firstName = norm.firstName;
    u.lastName = norm.lastName;
    u.fullName = norm.fullName;
    u.city = norm.city;
    u.specialty = norm.specialty;
    u.bio = norm.bio;
    if (validatedPublicUsername !== undefined) {
      u.publicUsername = validatedPublicUsername;
    }
    delete u.nationalId;
    delete u.nationalCode;
    u.ageGroup = norm.ageGroup;
    u.primaryInstrument = norm.primaryInstrument;
    u.goalSummary = norm.goalSummary;
    if (organizationId !== undefined) {
      u.organizationId = String(organizationId || "").trim().slice(0, 128);
    }
    if (position !== undefined) {
      u.position = String(position).trim().toUpperCase();
    }
    const nextMeta = sanitizePublicProfileMeta(norm.profileMeta);
    if (profileMeta?.avatarUrl !== undefined) {
      const cleanAv = String(profileMeta.avatarUrl || "").trim().slice(0, 350000);
      if (cleanAv) {
        nextMeta.avatarUrl = cleanAv;
        u.avatarUrl = cleanAv;
      } else {
        delete nextMeta.avatarUrl;
        u.avatarUrl = "";
        u.profilePhotos = [];
      }
    } else {
      const photos = Array.isArray(u.profilePhotos) ? u.profilePhotos : [];
      const primaryPhoto = photos.find((p) => p.isPrimary) || photos[0] || null;
      u.avatarUrl = primaryPhoto?.imageUrl || u.avatarUrl || nextMeta.avatarUrl || "";
    }
    u.profileMeta = nextMeta;
    if (isAdminActor) {
      if (angelsStatus !== undefined && ANGELS_STATUSES.includes(String(angelsStatus).trim().toUpperCase())) {
        u.angelsStatus = String(angelsStatus).trim().toUpperCase();
      }
    }
    const nowIso = new Date(this.nowFn()).toISOString();
    u.isProfileCreated = true;
    if (!u.profileCreatedAt) u.profileCreatedAt = nowIso;
    u.profileUpdatedAt = nowIso;
    if (!u.profileCompletedBy) {
      u.profileCompletedBy = isAdminActor ? "ADMIN" : "USER";
    } else if (isAdminActor && u.profileCompletedBy === "USER") {
      u.profileCompletedBy = "USER_AND_ADMIN";
    } else if (!isAdminActor && u.profileCompletedBy === "ADMIN") {
      u.profileCompletedBy = "USER_AND_ADMIN";
    }
    u.updatedAt = nowIso;
    this._persist();
    return { ok: true, status: 200, data: this._formatUserSessionResponse(u, nextToken) };
  }

  getOwnProfileIdentity({ token }) {
    const auth = this.verifyToken(token);
    if (!auth.ok) return auth;
    if (auth.user) {
      const pState = computeProfileState(auth.user);
      return {
        ok: true,
        status: 200,
        data: {
          userId: auth.user.userId,
          firstName: auth.user.firstName || "",
          lastName: auth.user.lastName || "",
          fullName: auth.user.fullName || "",
          phone: auth.user.phone || "",
          isProfileComplete: pState.isProfileComplete,
          isProfileCreated: pState.isProfileCreated,
          missingIdentityFields: pState.missingIdentityFields,
        },
      };
    }
    return {
      ok: true,
      status: 200,
      data: {
        userId: `admin:${auth.admin.username}`,
        firstName: auth.admin.firstName || "",
        lastName: auth.admin.lastName || "",
        fullName: auth.admin.displayTitle || auth.admin.username,
        phone: auth.admin.phone || "",
        isProfileComplete: true,
        isProfileCreated: true,
        missingIdentityFields: [],
      },
    };
  }

  _checkPinIpRateLimit(clientIp = "unknown", action = "pin", nowMs = this.nowFn()) {
    if (!this._pinRateMap) this._pinRateMap = new Map();
    const key = `${action}:${String(clientIp || "unknown").slice(0, 64)}`;
    const windowMs = 10 * 60 * 1000;
    const maxHits = action === "verify" ? 20 : 15;
    const recent = (this._pinRateMap.get(key) || []).filter((ts) => nowMs - ts < windowMs);
    if (recent.length >= maxHits) {
      return {
        blocked: true,
        status: 429,
        code: "PIN_RATE_LIMITED",
        message: "تعداد تلاش‌های مربوط به پین بیش از حد مجاز است. لطفاً کمی بعد دوباره تلاش کنید.",
      };
    }
    recent.push(nowMs);
    this._pinRateMap.set(key, recent);
    return { blocked: false };
  }

  _verifyCurrentPinOrPassword(user, { currentPin = "", currentPassword = "", nowMs = this.nowFn() }) {
    const cleanPassword = String(currentPassword || "");
    if (cleanPassword) {
      if (verifyPassword(cleanPassword, user.passwordHash)) {
        return { ok: true, method: "PASSWORD" };
      }
      return {
        ok: false,
        status: 403,
        code: "INVALID_CURRENT_PASSWORD",
        message: "رمز عبور فعلی حساب کاربری نادرست است.",
      };
    }

    const cleanPin = normalizeDigits(currentPin).trim();
    if (!cleanPin) {
      return {
        ok: false,
        status: 400,
        code: "CURRENT_CREDENTIAL_REQUIRED",
        message: "برای تغییر یا غیرفعال‌سازی پین، وارد کردن پین فعلی یا رمز عبور حساب الزامی است.",
      };
    }

    const lockedUntilMs = user.pinLockedUntil ? (Date.parse(user.pinLockedUntil) || 0) : 0;
    if (lockedUntilMs > nowMs) {
      const retryAfterSeconds = Math.ceil((lockedUntilMs - nowMs) / 1000);
      return {
        ok: false,
        status: 429,
        code: "PIN_LOCKED",
        message: "پین شخصی به دلیل تلاش‌های ناموفق متعدد موقتاً قفل شده است. می‌توانید با رمز عبور حساب اقدام کنید.",
        retryAfterSeconds,
      };
    }

    if (verifyPassword(cleanPin, user.personalPinHash)) {
      user.pinFailedAttempts = 0;
      user.pinLockedUntil = "";
      return { ok: true, method: "PIN" };
    }

    user.pinFailedAttempts = Number(user.pinFailedAttempts || 0) + 1;
    if (user.pinFailedAttempts >= PIN_MAX_FAILED_ATTEMPTS) {
      user.pinLockedUntil = new Date(nowMs + PIN_LOCKOUT_MS).toISOString();
      this._persist();
      return {
        ok: false,
        status: 429,
        code: "PIN_LOCKED",
        message: "تعداد تلاش‌های ناموفق پین به حد مجاز رسید و پین موقتاً قفل شد. ورود عادی با رمز عبور بدون تغییر فعال است.",
        retryAfterSeconds: Math.ceil(PIN_LOCKOUT_MS / 1000),
      };
    }
    this._persist();
    return {
      ok: false,
      status: 403,
      code: "INVALID_PIN",
      message: "پین فعلی واردشده نادرست است.",
      attemptsRemaining: Math.max(0, PIN_MAX_FAILED_ATTEMPTS - user.pinFailedAttempts),
    };
  }

  getOwnPinStatus({ token }) {
    const auth = this.verifyToken(token);
    if (!auth.ok) return auth;
    if (!auth.user) {
      return {
        ok: false,
        status: 403,
        code: "USER_ACCOUNT_REQUIRED",
        message: "پین شخصی فقط برای حساب‌های کاربری ثبت‌شده در دسترس است.",
      };
    }
    return {
      ok: true,
      status: 200,
      data: buildSafePinStatus(auth.user, this.nowFn()),
    };
  }

  verifyOwnPin({ token, pin = "", clientIp = "unknown" }) {
    const auth = this.verifyToken(token);
    if (!auth.ok) return auth;
    if (!auth.user) {
      return { ok: false, status: 403, code: "USER_ACCOUNT_REQUIRED", message: "پین شخصی فقط برای حساب‌های کاربری ثبت‌شده در دسترس است." };
    }
    const nowMs = this.nowFn();
    const ipLimit = this._checkPinIpRateLimit(clientIp, "verify", nowMs);
    if (ipLimit.blocked) {
      return { ok: false, status: ipLimit.status, code: ipLimit.code, message: ipLimit.message };
    }
    const user = auth.user;
    if (!user.pinEnabled || !user.personalPinHash) {
      return {
        ok: false,
        status: 404,
        code: "PIN_NOT_CONFIGURED",
        message: "هنوز پین شخصی برای حساب شما تنظیم نشده است.",
      };
    }
    const lockedUntilMs = user.pinLockedUntil ? (Date.parse(user.pinLockedUntil) || 0) : 0;
    if (lockedUntilMs > nowMs) {
      return {
        ok: false,
        status: 429,
        code: "PIN_LOCKED",
        message: "پین شخصی به دلیل تلاش‌های ناموفق متعدد موقتاً قفل شده است. ورود عادی به حساب بدون تغییر فعال است.",
        retryAfterSeconds: Math.ceil((lockedUntilMs - nowMs) / 1000),
      };
    }
    const cleanPin = normalizeDigits(pin).trim();
    if (!/^\d{4,8}$/.test(cleanPin)) {
      return { ok: false, status: 400, code: "INVALID_PIN_FORMAT", message: "پین شخصی باید شامل ۴ تا ۸ رقم عددی باشد." };
    }
    const ok = verifyPassword(cleanPin, user.personalPinHash);
    if (!ok) {
      user.pinFailedAttempts = Number(user.pinFailedAttempts || 0) + 1;
      if (user.pinFailedAttempts >= PIN_MAX_FAILED_ATTEMPTS) {
        user.pinLockedUntil = new Date(nowMs + PIN_LOCKOUT_MS).toISOString();
        this._recordAuditLog({
          actorId: user.userId,
          actorUsername: user.phone,
          actorRole: user.role || "USER",
          action: "USER_PIN_LOCKED",
          targetType: "USER",
          targetId: user.userId,
          result: "FAILURE",
          summary: "قفل موقت پین شخصی پس از تلاش‌های ناموفق متعدد",
        });
        this._persist();
        return {
          ok: false,
          status: 429,
          code: "PIN_LOCKED",
          message: "تعداد تلاش‌های ناموفق پین به حد مجاز رسید و پین موقتاً قفل شد. ورود عادی به حساب با رمز عبور فعال است.",
          retryAfterSeconds: Math.ceil(PIN_LOCKOUT_MS / 1000),
        };
      }
      this._persist();
      return {
        ok: false,
        status: 400,
        code: "INVALID_PIN",
        message: "پین واردشده نادرست است.",
        attemptsRemaining: Math.max(0, PIN_MAX_FAILED_ATTEMPTS - user.pinFailedAttempts),
      };
    }
    user.pinFailedAttempts = 0;
    user.pinLockedUntil = "";
    this._persist();
    return {
      ok: true,
      status: 200,
      data: {
        verified: true,
        ...buildSafePinStatus(user, nowMs),
      },
    };
  }

  setOrChangeOwnPin({ token, pin = "", currentPin = "", currentPassword = "", clientIp = "unknown" }) {
    const auth = this.verifyToken(token);
    if (!auth.ok) return auth;
    if (!auth.user) {
      return { ok: false, status: 403, code: "USER_ACCOUNT_REQUIRED", message: "پین شخصی فقط برای حساب‌های کاربری ثبت‌شده در دسترس است." };
    }
    const nowMs = this.nowFn();
    const ipLimit = this._checkPinIpRateLimit(clientIp, "update", nowMs);
    if (ipLimit.blocked) {
      return { ok: false, status: ipLimit.status, code: ipLimit.code, message: ipLimit.message };
    }
    const validation = validatePersonalPin(pin);
    if (!validation.ok) {
      return { ok: false, status: 400, code: validation.code, message: validation.message };
    }
    const user = auth.user;
    const isReplacing = Boolean(user.pinEnabled && user.personalPinHash);
    if (isReplacing) {
      const credCheck = this._verifyCurrentPinOrPassword(user, { currentPin, currentPassword, nowMs });
      if (!credCheck.ok) return credCheck;
    }
    const nowIso = new Date(nowMs).toISOString();
    user.personalPinHash = hashPassword(validation.pin);
    user.pinEnabled = true;
    user.pinUpdatedAt = nowIso;
    user.pinUpdatedBy = "USER";
    user.pinFailedAttempts = 0;
    user.pinLockedUntil = "";
    user.updatedAt = nowIso;

    this._recordAuditLog({
      actorId: user.userId,
      actorUsername: user.phone,
      actorRole: user.role || "USER",
      action: isReplacing ? "USER_PIN_CHANGE" : "USER_PIN_SET",
      targetType: "USER",
      targetId: user.userId,
      summary: isReplacing ? "تغییر پین شخصی توسط کاربر" : "فعال‌سازی پین شخصی اختیاری توسط کاربر",
    });
    this._persist();
    return {
      ok: true,
      status: 200,
      data: {
        message: isReplacing ? "پین شخصی با موفقیت تغییر کرد." : "پین شخصی با موفقیت فعال شد.",
        ...buildSafePinStatus(user, nowMs),
      },
    };
  }

  disableOwnPin({ token, currentPin = "", currentPassword = "", clientIp = "unknown" }) {
    const auth = this.verifyToken(token);
    if (!auth.ok) return auth;
    if (!auth.user) {
      return { ok: false, status: 403, code: "USER_ACCOUNT_REQUIRED", message: "پین شخصی فقط برای حساب‌های کاربری ثبت‌شده در دسترس است." };
    }
    const nowMs = this.nowFn();
    const ipLimit = this._checkPinIpRateLimit(clientIp, "disable", nowMs);
    if (ipLimit.blocked) {
      return { ok: false, status: ipLimit.status, code: ipLimit.code, message: ipLimit.message };
    }
    const user = auth.user;
    if (!user.pinEnabled || !user.personalPinHash) {
      return {
        ok: true,
        status: 200,
        data: {
          message: "پین شخصی از قبل غیرفعال است.",
          ...buildSafePinStatus(user, nowMs),
        },
      };
    }
    const credCheck = this._verifyCurrentPinOrPassword(user, { currentPin, currentPassword, nowMs });
    if (!credCheck.ok) return credCheck;

    const nowIso = new Date(nowMs).toISOString();
    delete user.personalPinHash;
    user.pinEnabled = false;
    user.pinUpdatedAt = nowIso;
    user.pinUpdatedBy = "USER";
    user.pinFailedAttempts = 0;
    user.pinLockedUntil = "";
    user.updatedAt = nowIso;

    this._recordAuditLog({
      actorId: user.userId,
      actorUsername: user.phone,
      actorRole: user.role || "USER",
      action: "USER_PIN_DISABLE",
      targetType: "USER",
      targetId: user.userId,
      summary: "غیرفعال‌سازی پین شخصی توسط کاربر",
    });
    this._persist();
    return {
      ok: true,
      status: 200,
      data: {
        message: "پین شخصی غیرفعال شد. حساب کاربری شما بدون هیچ محدودیتی فعال است.",
        ...buildSafePinStatus(user, nowMs),
      },
    };
  }

  syncOwnProfileIdentity({ token, firstName = "", lastName = "", phone = "", confirmOverwrite = false }) {
    const auth = this.verifyToken(token);
    if (!auth.ok) return auth;
    if (!auth.user) {
      return { ok: false, status: 403, code: "USER_REQUIRED", message: "همگام‌سازی پروفایل فقط برای حساب کاربر انجام می‌شود." };
    }
    const nowIso = new Date(this.nowFn()).toISOString();
    const syncRes = syncUserProfileFromSubmission(
      auth.user,
      { firstName, lastName, phone },
      { usersMap: this.state.users, nowIso, confirmOverwrite: Boolean(confirmOverwrite) }
    );
    if (syncRes.changed) {
      this._persist();
    }
    return {
      ok: true,
      status: 200,
      data: {
        ...syncRes,
        profile: this._formatUserSessionResponse(auth.user, token),
      },
    };
  }

  loginUser({ phone, password, clientIp = "unknown" }) {
    const normalizedPhone = normalizePhone(phone) || String(phone || "").trim();
    const attemptKey = `user:${normalizedPhone}:${clientIp}`;
    const limit = this._checkRateLimit(attemptKey);
    if (limit.blocked) return { ok: false, ...limit };

    const user = this.state.users[normalizedPhone];
    const valid = Boolean(user && verifyPassword(String(password || ""), user.passwordHash));
    if (!valid) {
      return this._recordFailure(attemptKey, limit.record, limit.now);
    }
    if (user.isRevoked || user.isDeleted) {
      return {
        ok: false,
        status: 403,
        code: "ACCOUNT_REVOKED",
        message: "دسترسی این حساب کاربری لغو شده است.",
      };
    }
    if (String(user.accountStatus || "").toUpperCase() === "SUSPENDED") {
      return {
        ok: false,
        status: 403,
        code: "ADMIN_SUSPENDED",
        message: "این حساب موقتاً تعلیق شده است.",
      };
    }

    this.attempts.delete(attemptKey);
    const effectiveRole = (["Owner", "Admin"].includes(user.role) && !user.phoneVerified)
      ? "USER"
      : (user.role || "USER");
    const token = this._issueToken({
      subject: user.phone,
      audience: "user",
      role: effectiveRole,
      tokenVersion: user.tokenVersion,
    });
    return {
      ok: true,
      status: 200,
      data: this._formatUserSessionResponse(user, token),
    };
  }

  _formatUserSessionResponse(user, token) {
    const isVerifiedStaff =
      Boolean(user.phoneVerified) &&
      ["Owner", "Admin"].includes(user.role) &&
      !user.isRevoked &&
      !user.isDeleted &&
      String(user.accountStatus || "").toUpperCase() !== "SUSPENDED";
    const isPrimary = this._isPrimaryOwnerUserEntry(user);
    const effectiveRole = (["Owner", "Admin"].includes(user.role) && !user.phoneVerified)
      ? "USER"
      : (user.role || "USER");
    const permissions = isVerifiedStaff
      ? (Array.isArray(user.permissions) && user.permissions.length > 0 ? user.permissions : defaultPermissionsForAdminRole(effectiveRole))
      : [];
    const missingIdentityFields = [];
    if (String(user.firstName || "").trim().length < 2) missingIdentityFields.push("firstName");
    if (String(user.lastName || "").trim().length < 2) missingIdentityFields.push("lastName");
    if (!isStrictIranianMobile(user.phone)) missingIdentityFields.push("phone");
    const photos = Array.isArray(user.profilePhotos) ? user.profilePhotos : [];
    const primaryPhoto = photos.find((p) => p.isPrimary) || photos[0] || null;
    const cleanMeta = sanitizePublicProfileMeta(stripNationalIdKeys(user.profileMeta));
    const avatarUrl = primaryPhoto?.imageUrl || user.avatarUrl || cleanMeta.avatarUrl || "";
    if (avatarUrl) cleanMeta.avatarUrl = avatarUrl;
    const pState = computeProfileState(user);
    return {
      token,
      authenticated: true,
      audience: isVerifiedStaff ? "admin" : "user",
      userId: user.userId,
      username: isVerifiedStaff ? user.phone : "",
      publicUsername: user.publicUsername || "",
      firstName: user.firstName || "",
      lastName: user.lastName || "",
      fullName: user.fullName || "",
      displayTitle: isVerifiedStaff ? (user.fullName || user.phone) : "",
      phone: user.phone,
      city: user.city || cleanMeta.city || "",
      specialty: user.specialty || cleanMeta.specialty || "",
      bio: user.bio || cleanMeta.bio || "",
      isProfileCreated: pState.isProfileCreated,
      isProfileComplete: pState.isProfileComplete,
      profileCompletedBy: pState.profileCompletedBy,
      profileCompletionPercent: pState.completionPercent,
      profileCreatedAt: user.profileCreatedAt || "",
      profileUpdatedAt: user.profileUpdatedAt || "",
      createdAt: user.createdAt || "",
      identityComplete: missingIdentityFields.length === 0,
      missingIdentityFields,
      phoneVerified: Boolean(user.phoneVerified),
      role: effectiveRole,
      roleLabel: roleToPersianLabel(effectiveRole),
      isPrimaryOwner: isPrimary,
      adminTier: isVerifiedStaff ? getAdminRoleRank(effectiveRole, isPrimary) : ADMIN_TIER_RANK.USER,
      accountStatus: normalizeAdminAccountStatus(user.accountStatus || user.membershipStatus, user.isRevoked),
      permissions,
      isRevoked: Boolean(user.isRevoked),
      mustChangePassword: false,
      angelsStatus: user.angelsStatus || "NONE",
      organizationId: user.organizationId || "",
      managedOrganizationId: user.managedOrganizationId || "",
      assignedOrgTitle: user.assignedOrgTitle || "",
      position: user.position || "PUBLIC",
      chatRulesAccepted: Boolean(user.chatRulesAccepted) || isVerifiedStaff,
      tokenVersion: user.tokenVersion || 1,
      ageGroup: user.ageGroup || "",
      primaryInstrument: user.primaryInstrument || "",
      goalSummary: user.goalSummary || "",
      avatarUrl,
      profilePhotos: photos,
      profileMeta: cleanMeta,
      hasPin: Boolean(user.pinEnabled && user.personalPinHash),
      pinEnabled: Boolean(user.pinEnabled && user.personalPinHash),
      pinUpdatedAt: String(user.pinUpdatedAt || ""),
      isPinLocked: Boolean(user.pinLockedUntil && (Date.parse(user.pinLockedUntil) || 0) > this.nowFn()),
    };
  }

  getSession({ token }) {
    const auth = this.verifyToken(token);
    if (!auth.ok) return auth;
    if (auth.user) {
      return {
        ok: true,
        status: 200,
        data: {
          ...this._formatUserSessionResponse(auth.user, token),
          serverNowMs: this.nowFn(),
        },
      };
    }
    const admin = auth.admin;
    const photos = Array.isArray(admin.profilePhotos) ? admin.profilePhotos : [];
    const primaryPhoto = photos.find((p) => p.isPrimary) || photos[0] || null;
    const cleanMeta = sanitizePublicProfileMeta(stripNationalIdKeys(admin.profileMeta));
    const avatarUrl = primaryPhoto?.imageUrl || admin.avatarUrl || cleanMeta.avatarUrl || "";
    if (avatarUrl) cleanMeta.avatarUrl = avatarUrl;
    const isPrimary = this._isPrimaryOwnerAdminEntry(admin);
    return {
      ok: true,
      status: 200,
      data: {
        token,
        authenticated: true,
        audience: "admin",
        id: admin.id || `admin_${admin.username}`,
        userId: `admin:${admin.username}`,
        username: admin.username,
        publicUsername: admin.publicUsername || "",
        firstName: admin.firstName || "",
        lastName: admin.lastName || "",
        fullName: admin.displayTitle || admin.username,
        displayTitle: admin.displayTitle || admin.username,
        phone: admin.phone || "",
        city: admin.city || cleanMeta.city || "",
        specialty: admin.specialty || cleanMeta.specialty || "",
        bio: admin.bio || cleanMeta.bio || "",
        isProfileCreated: true,
        isProfileComplete: true,
        profileCompletedBy: "ADMIN",
        profileCompletionPercent: 100,
        identityComplete: true,
        missingIdentityFields: [],
        phoneVerified: true,
        role: admin.role,
        roleLabel: isPrimary ? "مالک اصلی سیستم" : roleToPersianLabel(admin.role),
        isPrimaryOwner: isPrimary,
        adminTier: getAdminRoleRank(admin.role, isPrimary),
        accountStatus: isPrimary ? "ACTIVE" : normalizeAdminAccountStatus(admin.accountStatus || admin.membershipStatus, admin.isRevoked),
        permissions: admin.permissions || [],
        organizationId: admin.managedOrganizationId || "",
        managedOrganizationId: admin.managedOrganizationId || "",
        position: admin.position || "SPECIALIZED",
        isRevoked: Boolean(admin.isRevoked),
        mustChangePassword: Boolean(admin.mustChangePassword),
        tokenVersion: admin.tokenVersion || 1,
        angelsStatus: "APPROVED",
        ageGroup: admin.ageGroup || "",
        primaryInstrument: admin.primaryInstrument || "",
        goalSummary: admin.goalSummary || "",
        avatarUrl,
        profilePhotos: photos,
        profileMeta: cleanMeta,
        createdAt: admin.createdAt || "",
        serverNowMs: this.nowFn(),
      },
    };
  }

  // --- ADMIN AUTH (USERNAME + PASSWORD ONLY, SEPARATE ROUTE) ---

  loginAdmin({ username, password, clientIp = "unknown" }) {
    const normalized = String(username || "").trim().toLowerCase();
    const attemptKey = `admin:${normalized}:${clientIp}`;
    const limit = this._checkRateLimit(attemptKey);
    if (limit.blocked) return { ok: false, ...limit };

    const admin = this.state.admins[normalized];
    const valid = Boolean(admin && !admin.isDeleted && verifyPassword(String(password || ""), admin.passwordHash));
    if (!valid) {
      return this._recordFailure(attemptKey, limit.record, limit.now);
    }
    const isPrimary = this._isPrimaryOwnerAdminEntry(admin);
    const acctStatus = isPrimary ? "ACTIVE" : normalizeAdminAccountStatus(admin.accountStatus || admin.membershipStatus, admin.isRevoked);
    if (acctStatus === "SUSPENDED") {
      return {
        ok: false,
        status: 403,
        code: "ADMIN_SUSPENDED",
        message: "این حساب مدیریتی موقتاً تعلیق شده است.",
      };
    }
    if (admin.isRevoked || acctStatus === "INACTIVE") {
      return {
        ok: false,
        status: 403,
        code: "ADMIN_REVOKED",
        message: "دسترسی این حساب مدیریتی توسط مدیر کل لغو شده است.",
      };
    }

    this.attempts.delete(attemptKey);
    const token = this._issueToken({
      subject: admin.username,
      audience: "admin",
      role: admin.role,
      tokenVersion: admin.tokenVersion,
      mustChangePassword: admin.mustChangePassword,
    });
    const loginIso = new Date(this.nowFn()).toISOString();
    admin.lastLoginAt = loginIso;
    const realIp = clientIp && clientIp !== "unknown" ? String(clientIp).trim() : "";
    this._recordAuditLog({
      actorId: admin.id || `admin:${admin.username}`,
      actorUsername: admin.username,
      actorFullName: admin.fullName || `${admin.firstName || ""} ${admin.lastName || ""}`.trim(),
      actorPhone: admin.phone || "",
      actorRole: admin.role,
      ipAddress: realIp,
      loginAt: loginIso,
      action: "ADMIN_LOGIN",
      targetType: "ADMIN",
      targetId: admin.username,
      summary: `ورود مدیر ${admin.username} (${admin.role})`,
    });
    this._persist();
    const photos = Array.isArray(admin.profilePhotos) ? admin.profilePhotos : [];
    const primaryPhoto = photos.find((p) => p.isPrimary) || photos[0] || null;
    const resolvedAvatar = primaryPhoto?.imageUrl || admin.avatarUrl || admin.profileMeta?.avatarUrl || "";
    return {
      ok: true,
      status: 200,
      data: {
        token,
        id: admin.id || `admin_${admin.username}`,
        userId: `admin:${admin.username}`,
        username: admin.username,
        publicUsername: admin.publicUsername || "",
        firstName: admin.firstName || "",
        lastName: admin.lastName || "",
        phone: admin.phone || "",
        phoneVerified: true,
        role: admin.role,
        roleLabel: isPrimary ? "مالک اصلی سیستم" : roleToPersianLabel(admin.role),
        isPrimaryOwner: isPrimary,
        adminTier: getAdminRoleRank(admin.role, isPrimary),
        accountStatus: acctStatus,
        permissions: admin.permissions,
        organizationId: admin.managedOrganizationId || "",
        managedOrganizationId: admin.managedOrganizationId || "",
        position: admin.position || "SPECIALIZED",
        displayTitle: admin.displayTitle || "",
        isRevoked: Boolean(admin.isRevoked),
        mustChangePassword: Boolean(admin.mustChangePassword),
        tokenVersion: admin.tokenVersion,
        angelsStatus: "APPROVED",
        ageGroup: admin.ageGroup || "",
        primaryInstrument: admin.primaryInstrument || "",
        goalSummary: admin.goalSummary || "",
        avatarUrl: resolvedAvatar,
        profilePhotos: photos,
        profileMeta: admin.profileMeta || {},
      },
    };
  }

  requireAuthenticatedUserOrAdmin(token) {
    return this.verifyToken(token);
  }

  requireActiveAdmin(token, { allowWhenPasswordChangeRequired = false, requiredRoles = ADMIN_ROLES, requiredPermission = null } = {}) {
    const check = this.verifyToken(token);
    if (!check.ok) return check;
    if (check.audience !== "admin" || !ADMIN_ROLES.includes(check.admin.role)) {
      return {
        ok: false,
        status: 403,
        code: "FORBIDDEN_USER_ROUTE",
        message: "کاربران عادی و سفیران اجازه دسترسی به پنل مدیریت را ندارند.",
      };
    }
    if (check.admin.isDeleted || check.user?.isDeleted) {
      return {
        ok: false,
        status: 401,
        code: "SESSION_REVOKED",
        message: "نشست قبلی لغو شده است. لطفاً مجدداً وارد شوید.",
      };
    }
    const isPrimary = check.user
      ? this._isPrimaryOwnerUserEntry(check.user)
      : this._isPrimaryOwnerAdminEntry(check.admin);
    const acctStatus = isPrimary ? "ACTIVE" : normalizeAdminAccountStatus(check.admin.accountStatus || check.admin.membershipStatus, check.admin.isRevoked);
    if (acctStatus === "SUSPENDED") {
      return {
        ok: false,
        status: 403,
        code: "ADMIN_SUSPENDED",
        message: "این حساب مدیریتی موقتاً تعلیق شده است.",
      };
    }
    if (!isPrimary && (check.admin.isRevoked || acctStatus === "INACTIVE")) {
      return {
        ok: false,
        status: 403,
        code: "ADMIN_REVOKED",
        message: "دسترسی این حساب مدیریتی لغو شده است.",
      };
    }
    if (!allowWhenPasswordChangeRequired && check.admin.mustChangePassword) {
      return {
        ok: false,
        status: 403,
        code: "PASSWORD_CHANGE_REQUIRED",
        message: "ابتدا باید رمز عبور اولیه را تغییر دهید.",
      };
    }
    if (!requiredRoles.includes(check.admin.role)) {
      return {
        ok: false,
        status: 403,
        code: "INSUFFICIENT_ROLE",
        message: "نقش شما مجوز انجام این عملیات مدیریتی را ندارد.",
      };
    }
    if (requiredPermission && check.admin.role !== "Owner") {
      const perms = Array.isArray(check.admin.permissions) ? check.admin.permissions : [];
      if (!hasEffectivePermission(perms, requiredPermission)) {
        return {
          ok: false,
          status: 403,
          code: "INSUFFICIENT_PERMISSION",
          message: "دسترسی به این بخش برای حساب شما فعال نیست.",
        };
      }
    }
    return check;
  }

  changePassword({ token, newPassword, confirmPassword }) {
    const auth = this.requireActiveAdmin(token, { allowWhenPasswordChangeRequired: true });
    if (!auth.ok) return auth;

    if (typeof newPassword !== "string" || newPassword.length < 12) {
      return {
        ok: false,
        status: 400,
        code: "WEAK_PASSWORD",
        message: "رمز عبور جدید باید حداقل ۱۲ کاراکتر داشته باشد.",
      };
    }
    if (newPassword !== confirmPassword) {
      return {
        ok: false,
        status: 400,
        code: "PASSWORD_MISMATCH",
        message: "رمز جدید و تکرار آن با یکدیگر مطابقت ندارند.",
      };
    }

    const admin = auth.admin;
    const newDigest = crypto.createHash("sha256").update(newPassword).digest("hex");
    if (
      (admin.initialPasswordDigest && newDigest === admin.initialPasswordDigest) ||
      verifyPassword(newPassword, admin.passwordHash)
    ) {
      return {
        ok: false,
        status: 400,
        code: "INITIAL_PASSWORD_FORBIDDEN",
        message: "امکان استفاده مجدد از رمز اولیه یا رمز فعلی وجود ندارد.",
      };
    }

    admin.passwordHash = hashPassword(newPassword);
    admin.mustChangePassword = false;
    admin.initialPasswordInvalidated = true;
    admin.tokenVersion += 1;
    admin.updatedAt = new Date(this.nowFn()).toISOString();
    this._recordAuditLog({
      actorId: admin.id || `admin:${admin.username}`,
      actorUsername: admin.username,
      actorRole: admin.role,
      action: "ADMIN_PASSWORD_CHANGE",
      targetType: "ADMIN",
      targetId: admin.username,
      summary: `تغییر رمز عبور حساب مدیر ${admin.username}`,
      metadata: { selfChange: true, sessionsInvalidated: true },
    });
    this._persist();

    const freshToken = this._issueToken({
      subject: admin.username,
      audience: "admin",
      role: admin.role,
      tokenVersion: admin.tokenVersion,
      mustChangePassword: false,
    });
    const isPrimary = this._isPrimaryOwnerAdminEntry(admin);
    return {
      ok: true,
      status: 200,
      data: {
        token: freshToken,
        id: isPrimary ? PRIMARY_OWNER_IDENTITY.id : (admin.id || `admin_${admin.username}`),
        username: admin.username,
        firstName: admin.firstName || "",
        lastName: admin.lastName || "",
        phone: admin.phone || "",
        phoneVerified: true,
        role: admin.role,
        isPrimaryOwner: isPrimary,
        adminTier: getAdminRoleRank(admin.role, isPrimary),
        accountStatus: isPrimary ? "ACTIVE" : normalizeAdminAccountStatus(admin.accountStatus || admin.membershipStatus, admin.isRevoked),
        permissions: admin.permissions,
        organizationId: admin.managedOrganizationId || "",
        managedOrganizationId: admin.managedOrganizationId || "",
        position: admin.position || "SPECIALIZED",
        displayTitle: admin.displayTitle || "",
        isRevoked: Boolean(admin.isRevoked),
        mustChangePassword: false,
        tokenVersion: admin.tokenVersion,
        angelsStatus: "APPROVED",
        profileMeta: admin.profileMeta || {},
      },
    };
  }

  logoutAllSessions({ token }) {
    const auth = this.requireActiveAdmin(token, { allowWhenPasswordChangeRequired: false });
    if (!auth.ok) return auth;
    auth.admin.tokenVersion += 1;
    auth.admin.updatedAt = new Date(this.nowFn()).toISOString();
    this._persist();
    this._emitChatEvent({
      type: "ACCESS_REVOKED",
      roomId: "room_mok_team_forum",
      targetActorId: `admin:${auth.admin.username}`,
      reason: "همه نشست‌های فعال شما توسط مدیر لغو شد.",
    });
    const freshToken = this._issueToken({
      subject: auth.admin.username,
      audience: "admin",
      role: auth.admin.role,
      tokenVersion: auth.admin.tokenVersion,
      mustChangePassword: false,
    });
    return {
      ok: true,
      status: 200,
      data: {
        token: freshToken,
        tokenVersion: auth.admin.tokenVersion,
      },
    };
  }

  _getActorHierarchy(auth) {
    const isPrimaryOwner = Boolean(
      auth?.user
        ? this._isPrimaryOwnerUserEntry(auth.user)
        : this._isPrimaryOwnerAdminEntry(auth?.admin)
    );
    const role = auth?.admin?.role || "USER";
    const rank = getAdminRoleRank(role, isPrimaryOwner);
    const actorUsername = String(auth?.admin?.username || "").trim().toLowerCase();
    const actorId = isPrimaryOwner
      ? PRIMARY_OWNER_IDENTITY.id
      : String(auth?.admin?.id || auth?.user?.userId || `admin:${actorUsername}`);
    return {
      isPrimaryOwner,
      role,
      rank,
      actorUsername,
      actorId,
    };
  }

  _buildAdminTargetFromEntry(storageKey, adminEntry) {
    if (!adminEntry || adminEntry.isDeleted) return null;
    const rawLinkedUser =
      (adminEntry.linkedUserId &&
        Object.values(this.state.users || {}).find(
          (u) => u && !u.isDeleted && u.userId === adminEntry.linkedUserId
        )) ||
      (adminEntry.phone && (() => {
        const u = this._findUser(adminEntry.phone);
        return u && !u.isDeleted ? u : null;
      })()) ||
      null;
    const adminIsPrimary = this._isPrimaryOwnerAdminEntry(adminEntry);
    const cleanAdminId = String(adminEntry.id || "").trim();
    const hasDistinctNonPrimaryId =
      Boolean(cleanAdminId) && cleanAdminId !== PRIMARY_OWNER_IDENTITY.id;
    const linkedIsPrimary = Boolean(rawLinkedUser && this._isPrimaryOwnerUserEntry(rawLinkedUser));
    // Never elevate a distinct non-primary admin record to Primary Owner merely via a colliding phone/linkedUserId.
    const isPrimary = adminIsPrimary || (!hasDistinctNonPrimaryId && linkedIsPrimary && String(adminEntry.username || "").trim().toLowerCase() === PRIMARY_OWNER_IDENTITY.username);
    const linkedUser = (!isPrimary && linkedIsPrimary) ? null : rawLinkedUser;
    const acctStatus = isPrimary
      ? "ACTIVE"
      : normalizeAdminAccountStatus(adminEntry.accountStatus || adminEntry.membershipStatus, adminEntry.isRevoked);
    const canonicalUsername = String(adminEntry.username || storageKey || adminEntry.id || "").trim().toLowerCase();
    return {
      source: "ADMIN_ACCOUNT",
      key: canonicalUsername,
      storageKey: storageKey || canonicalUsername,
      username: canonicalUsername,
      record: adminEntry,
      adminEntry,
      linkedUser,
      staffUser: null,
      isPrimaryOwner: isPrimary,
      rank: getAdminRoleRank(adminEntry.role, isPrimary),
      accountStatus: acctStatus,
    };
  }

  _findAdminTarget(identifier) {
    const raw = String(identifier || "").trim();
    if (!raw) return null;
    const strippedAt = raw.replace(/^@+/, "");
    const strippedPrefix = strippedAt.replace(/^admin:/i, "");
    const normalized = strippedPrefix.toLowerCase();
    const rawLower = raw.toLowerCase();
    const normalizedPhone = normalizePhone(raw);

    // Direct canonical stable-ID lookup for Primary Owner
    if (rawLower === PRIMARY_OWNER_IDENTITY.id || normalized === PRIMARY_OWNER_IDENTITY.id) {
      const canonicalAdmin = this.state.admins?.[PRIMARY_OWNER_IDENTITY.username];
      if (canonicalAdmin && !canonicalAdmin.isDeleted) {
        return this._buildAdminTargetFromEntry(PRIMARY_OWNER_IDENTITY.username, canonicalAdmin);
      }
      for (const [storageKey, candidate] of Object.entries(this.state.admins || {})) {
        if (candidate && !candidate.isDeleted && this._isPrimaryOwnerAdminEntry(candidate)) {
          return this._buildAdminTargetFromEntry(storageKey, candidate);
        }
      }
      const phoneOwner = this.state.users?.[PRIMARY_OWNER_IDENTITY.phone];
      if (phoneOwner && this._isPrimaryOwnerUserEntry(phoneOwner)) {
        const userStorageKey = this._findUserStorageKey(phoneOwner) || phoneOwner.phone || phoneOwner.userId;
        return {
          source: "USER_ROLE",
          key: userStorageKey,
          storageKey: userStorageKey,
          username: String(phoneOwner.phone || phoneOwner.userId || "").trim().toLowerCase(),
          record: phoneOwner,
          adminEntry: null,
          linkedUser: phoneOwner,
          staffUser: phoneOwner,
          isPrimaryOwner: true,
          rank: getAdminRoleRank(phoneOwner.role, true),
          accountStatus: "ACTIVE",
        };
      }
      return null;
    }

    // Pass 1: exact stable id match (highest priority so unique IDs can never be shadowed by phone/username collisions)
    const entries = Object.entries(this.state.admins || {});
    for (const [storageKey, candidate] of entries) {
      if (!candidate || candidate.isDeleted) continue;
      const candId = String(candidate.id || "").trim().toLowerCase();
      if (candId && (candId === rawLower || candId === normalized)) {
        return this._buildAdminTargetFromEntry(storageKey, candidate);
      }
    }

    // Pass 2: direct storage key or exact username match
    const directCandidate = this.state.admins?.[normalized];
    if (directCandidate && !directCandidate.isDeleted) {
      return this._buildAdminTargetFromEntry(normalized, directCandidate);
    }
    for (const [storageKey, candidate] of entries) {
      if (!candidate || candidate.isDeleted) continue;
      const candUsername = String(candidate.username || "").trim().toLowerCase();
      if ((candUsername && candUsername === normalized) || storageKey.trim().toLowerCase() === normalized) {
        return this._buildAdminTargetFromEntry(storageKey, candidate);
      }
    }

    // Pass 3: secondary lookup by linkedUserId / phone / publicUsername (preferring Primary Owner if colliding)
    let fuzzyMatch = null;
    for (const [storageKey, candidate] of entries) {
      if (!candidate || candidate.isDeleted) continue;
      const candLinkedUserId = String(candidate.linkedUserId || "").trim().toLowerCase();
      const candPublic = normalizePublicUsername(candidate.publicUsername || "");
      const candPhone = normalizePhone(candidate.phone || "");
      const matched =
        (candLinkedUserId && (candLinkedUserId === rawLower || candLinkedUserId === normalized)) ||
        (normalizedPhone && candPhone && candPhone === normalizedPhone) ||
        (candidate.phone && String(candidate.phone).trim() === raw) ||
        (candPublic && candPublic === normalizePublicUsername(strippedAt));
      if (matched) {
        if (this._isPrimaryOwnerAdminEntry(candidate)) {
          return this._buildAdminTargetFromEntry(storageKey, candidate);
        }
        if (!fuzzyMatch) fuzzyMatch = [storageKey, candidate];
      }
    }
    if (fuzzyMatch) {
      // If looking up Primary Owner's phone while only a non-primary admin shares that phone, prefer the verified Primary Owner user when present.
      if (normalizedPhone === PRIMARY_OWNER_IDENTITY.phone) {
        const phoneOwner = this.state.users?.[PRIMARY_OWNER_IDENTITY.phone];
        if (phoneOwner && this._isPrimaryOwnerUserEntry(phoneOwner)) {
          const userStorageKey = this._findUserStorageKey(phoneOwner) || phoneOwner.phone || phoneOwner.userId;
          return {
            source: "USER_ROLE",
            key: userStorageKey,
            storageKey: userStorageKey,
            username: String(phoneOwner.phone || phoneOwner.userId || "").trim().toLowerCase(),
            record: phoneOwner,
            adminEntry: null,
            linkedUser: phoneOwner,
            staffUser: phoneOwner,
            isPrimaryOwner: true,
            rank: getAdminRoleRank(phoneOwner.role, true),
            accountStatus: "ACTIVE",
          };
        }
      }
      return this._buildAdminTargetFromEntry(fuzzyMatch[0], fuzzyMatch[1]);
    }

    const staffUser =
      this._findUser(raw) ||
      this._findUser(strippedAt) ||
      Object.values(this.state.users || {}).find(
        (u) => u && !u.isDeleted && u.publicUsername && normalizePublicUsername(u.publicUsername) === normalizePublicUsername(strippedAt)
      ) ||
      null;
    if (staffUser && !staffUser.isDeleted) {
      const staffIsPrimary = this._isPrimaryOwnerUserEntry(staffUser);
      // Check if this user is already consolidated into an active ADMIN_ACCOUNT record (e.g., 09189282867 -> @admin)
      for (const [storageKey, a] of entries) {
        if (!a || a.isDeleted) continue;
        if (staffIsPrimary && !this._isPrimaryOwnerAdminEntry(a)) continue;
        const sameLinkedId = a.linkedUserId && a.linkedUserId === staffUser.userId;
        const aPhone = normalizePhone(a.phone || "");
        const uPhone = normalizePhone(staffUser.phone || "");
        const samePhone = Boolean(aPhone && uPhone && aPhone === uPhone) || Boolean(a.phone && staffUser.phone && a.phone === staffUser.phone);
        if (sameLinkedId || samePhone) {
          return this._buildAdminTargetFromEntry(storageKey, a);
        }
      }

      if (["Owner", "Admin"].includes(staffUser.role) && !staffUser.isDeleted) {
        const isPrimary = staffIsPrimary;
        const acctStatus = isPrimary
          ? "ACTIVE"
          : normalizeAdminAccountStatus(staffUser.accountStatus || staffUser.membershipStatus, staffUser.isRevoked);
        const userStorageKey = this._findUserStorageKey(staffUser) || staffUser.phone || staffUser.userId;
        return {
          source: "USER_ROLE",
          key: userStorageKey,
          storageKey: userStorageKey,
          username: String(staffUser.phone || staffUser.userId || "").trim().toLowerCase(),
          record: staffUser,
          adminEntry: null,
          linkedUser: staffUser,
          staffUser,
          isPrimaryOwner: isPrimary,
          rank: getAdminRoleRank(staffUser.role, isPrimary),
          accountStatus: acctStatus,
        };
      }
    }

    return null;
  }

  _isSameActor(actorHierarchy, targetInfo) {
    if (!actorHierarchy || !targetInfo) return false;
    if (actorHierarchy.isPrimaryOwner && targetInfo.isPrimaryOwner) return true;
    if (actorHierarchy.isPrimaryOwner !== targetInfo.isPrimaryOwner) {
      const targetId = String(targetInfo.record?.id || targetInfo.record?.userId || "").trim();
      if (targetId && targetId !== actorHierarchy.actorId) return false;
    }
    if (targetInfo.username && targetInfo.username === actorHierarchy.actorUsername) return true;
    if (targetInfo.record?.id && targetInfo.record.id === actorHierarchy.actorId) return true;
    if (targetInfo.linkedUser?.userId && targetInfo.linkedUser.userId === actorHierarchy.actorId) return true;
    return false;
  }

  _recordUnauthorizedAdminAttempt(auth, { actionName, targetId = "", reason = "" }) {
    const actor = this._getActorHierarchy(auth);
    this._recordAuditLog({
      actorId: actor.actorId,
      actorUsername: auth?.admin?.username || "unknown",
      actorRole: auth?.admin?.role || "",
      action: "UNAUTHORIZED_ADMIN_ACTION",
      targetType: "ADMIN",
      targetId: String(targetId || ""),
      result: "FAILURE",
      summary: `تلاش غیرمجاز برای ${actionName}: ${reason}`,
      metadata: { attemptedAction: actionName, reason },
    });
    this._persist();
  }

  _authorizeAdminTargetAction({ auth, targetInfo, actionName, requestedNewRole = null }) {
    const actor = this._getActorHierarchy(auth);
    if (this._isSameActor(actor, targetInfo)) {
      this._recordUnauthorizedAdminAttempt(auth, {
        actionName,
        targetId: targetInfo.username,
        reason: "تلاش برای تغییر وضعیت/سطح/حذف حساب خود",
      });
      return {
        ok: false,
        status: 403,
        code: actionName === "ADMIN_REMOVE" ? "CANNOT_REMOVE_SELF" : "SELF_MANAGEMENT_FORBIDDEN",
        message: "امکان تغییر سطح، تعلیق یا حذف حساب خودتان از این بخش وجود ندارد.",
      };
    }

    if (targetInfo.isPrimaryOwner) {
      this._recordUnauthorizedAdminAttempt(auth, {
        actionName,
        targetId: targetInfo.username,
        reason: "تلاش برای تغییر یا حذف مالک اصلی سیستم",
      });
      return {
        ok: false,
        status: 403,
        code: "PRIMARY_OWNER_PROTECTED",
        message: "مالک اصلی سیستم قابل ویرایش، تغییر سطح، تعلیق، تغییر رمز یا حذف توسط هیچ حساب دیگری نیست.",
      };
    }

    if (String(targetInfo.record?.role || "").trim() === "Owner" && !actor.isPrimaryOwner) {
      this._recordUnauthorizedAdminAttempt(auth, {
        actionName,
        targetId: targetInfo.username,
        reason: "تلاش مدیر غیرمالک اصلی برای تغییر یا حذف حساب Owner فرعی",
      });
      return {
        ok: false,
        status: 403,
        code: "OWNER_PROTECTED",
        message: "فقط مالک اصلی سیستم می‌تواند سایر حساب‌های Owner را مدیریت، ویرایش یا حذف کند.",
      };
    }

    if (actor.rank <= targetInfo.rank) {
      this._recordUnauthorizedAdminAttempt(auth, {
        actionName,
        targetId: targetInfo.username,
        reason: `رتبه ناکافی (${actor.rank} <= ${targetInfo.rank})`,
      });
      return {
        ok: false,
        status: 403,
        code: "HIERARCHY_FORBIDDEN",
        message: "شما فقط مجاز به مدیریت مدیران سطوح پایین‌تر از خود هستید.",
      };
    }

    if (requestedNewRole !== null && requestedNewRole !== undefined) {
      const cleanNewRole = String(requestedNewRole || "").trim();
      if (!ADMIN_ROLES.includes(cleanNewRole)) {
        return { ok: false, status: 400, code: "INVALID_ROLE", message: "نقش انتخاب‌شده معتبر نیست." };
      }
      if (cleanNewRole === "Owner" && targetInfo.record.role !== "Owner") {
        this._recordUnauthorizedAdminAttempt(auth, {
          actionName,
          targetId: targetInfo.username,
          reason: "تلاش برای ارتقای حساب به Owner",
        });
        return {
          ok: false,
          status: 403,
          code: "PRIMARY_OWNER_CREATION_FORBIDDEN",
          message: "هیچ مدیری مجاز به ارتقای حساب دیگر به Owner یا ایجاد مالک جدید نیست.",
        };
      }
      const newRank = getAdminRoleRank(cleanNewRole, false);
      if (newRank >= actor.rank) {
        this._recordUnauthorizedAdminAttempt(auth, {
          actionName,
          targetId: targetInfo.username,
          reason: `ارتقا به سطح هم‌رده یا بالاتر (${cleanNewRole})`,
        });
        return {
          ok: false,
          status: 403,
          code: "ROLE_ESCALATION_FORBIDDEN",
          message: "امکان تخصیص نقشی هم‌سطح یا بالاتر از سطح دسترسی خودتان وجود ندارد.",
        };
      }
    }

    return { ok: true, actor };
  }

  _collectAdminDependencies(targetInfo) {
    const recordPhone = targetInfo.record?.phone;
    const normRecordPhone = normalizePhone(recordPhone || "");
    const safeRecordPhone =
      recordPhone && (targetInfo.isPrimaryOwner || normRecordPhone !== PRIMARY_OWNER_IDENTITY.phone)
        ? recordPhone
        : null;
    const safeLinkedUser =
      targetInfo.linkedUser && (targetInfo.isPrimaryOwner || !this._isPrimaryOwnerUserEntry(targetInfo.linkedUser))
        ? targetInfo.linkedUser
        : null;
    const candidateIds = new Set(
      [
        targetInfo.record?.id,
        targetInfo.username,
        `admin:${targetInfo.username}`,
        safeLinkedUser?.userId,
        safeLinkedUser?.phone,
        safeRecordPhone,
      ].filter(Boolean)
    );
    const ticketCount = (this.state.tickets || []).filter(
      (t) => t && !t.isDeleted && (candidateIds.has(t.userId) || candidateIds.has(t.assignedTo) || candidateIds.has(t.assignedAdminUsername))
    ).length;
    const requestCount = (this.state.requests || []).filter(
      (r) => candidateIds.has(r.userId) || candidateIds.has(r.reviewedByAdminId) || candidateIds.has(r.assignedTo)
    ).length;
    const messageCount = (this.state.chatMessages || []).filter(
      (m) => candidateIds.has(m.senderId)
    ).length;
    const orgMembershipCount = (this.state.orgMemberships || []).filter(
      (m) => candidateIds.has(m.userId)
    ).length;
    const sectionMembershipCount = (this.state.sectionMemberships || []).filter(
      (m) => candidateIds.has(m.userId)
    ).length;
    const auditCount = (this.state.auditLogs || []).filter(
      (l) => candidateIds.has(l.actorId) || candidateIds.has(l.actorUsername) || candidateIds.has(l.targetId)
    ).length;
    const total = ticketCount + requestCount + messageCount + orgMembershipCount + sectionMembershipCount + auditCount;
    return {
      total,
      tickets: ticketCount,
      requests: requestCount,
      chatMessages: messageCount,
      orgMemberships: orgMembershipCount,
      sectionMemberships: sectionMembershipCount,
      auditLogs: auditCount,
      hasBlockingDependencies: total > 0,
    };
  }

  _formatAdminEntryForResponse(targetInfo, actorHierarchy = null) {
    const r = targetInfo.record;
    const isAdminSource = targetInfo.source === "ADMIN_ACCOUNT";
    const isPrimary = targetInfo.isPrimaryOwner;
    const acctStatus = isPrimary
      ? "ACTIVE"
      : normalizeAdminAccountStatus(r.accountStatus || r.membershipStatus, r.isRevoked);
    const nameParts = String(r.fullName || "").trim().split(/\s+/).filter(Boolean);
    const resolvedId = isPrimary
      ? PRIMARY_OWNER_IDENTITY.id
      : isAdminSource
        ? (r.id || `admin_${r.username || targetInfo.key}`)
        : (r.userId || r.phone || targetInfo.key || "");
    const resolvedUsername = isAdminSource
      ? (r.username || targetInfo.username || resolvedId)
      : (r.phone || r.userId || resolvedId);
    const roleLabel = isPrimary
      ? "مالک اصلی"
      : (r.role === "Owner" ? "مالک فرعی" : roleToPersianLabel(r.role));

    const isSelf = actorHierarchy ? this._isSameActor(actorHierarchy, targetInfo) : false;
    const isTargetOwner = String(r.role || "").trim() === "Owner";
    const canManage = Boolean(
      actorHierarchy &&
      !isSelf &&
      !isPrimary &&
      (!isTargetOwner || actorHierarchy.isPrimaryOwner) &&
      actorHierarchy.rank > targetInfo.rank &&
      ["Owner", "Admin"].includes(actorHierarchy.role)
    );
    const allowedActions = [];
    if (canManage || isSelf) allowedActions.push("VIEW_DETAILS");
    if (canManage) {
      allowedActions.push("EDIT_INFO", "RESET_PASSWORD", "CHANGE_ROLE");
      if (isAdminSource) allowedActions.push("CHANGE_USERNAME");
      if (acctStatus === "ACTIVE") {
        allowedActions.push("SUSPEND", "DEACTIVATE");
      } else {
        allowedActions.push("ACTIVATE", "RESTORE");
      }
      if (!r.isRevoked) allowedActions.push("REVOKE_ROLE");
      allowedActions.push("DELETE_ACCOUNT");
    }

    return {
      id: resolvedId,
      username: resolvedUsername,
      role: r.role,
      roleLabel,
      isPrimaryOwner: isPrimary,
      adminTier: targetInfo.rank,
      accountStatus: acctStatus,
      permissions: Array.isArray(r.permissions) && r.permissions.length > 0
        ? r.permissions
        : defaultPermissionsForAdminRole(r.role),
      managedOrganizationId: r.managedOrganizationId || "",
      displayTitle: r.displayTitle || r.fullName || "",
      firstName: r.firstName || nameParts[0] || "",
      lastName: r.lastName || nameParts.slice(1).join(" ") || "",
      phone: r.phone || "",
      membershipCategory: r.membershipCategory || "",
      userLevel: r.userLevel || r.role || "",
      membershipStatus: r.membershipStatus || (acctStatus === "ACTIVE" ? "ACTIVE" : acctStatus),
      notes: r.notes || "",
      linkedUserId: isAdminSource ? (r.linkedUserId || targetInfo.linkedUser?.userId || "") : (r.userId || ""),
      publicUsername: r.publicUsername || "",
      accountSource: targetInfo.source,
      isRevoked: Boolean(r.isRevoked),
      revokedAt: r.revokedAt || "",
      suspendedAt: r.suspendedAt || "",
      suspendedReason: r.suspendedReason || "",
      mustChangePassword: isAdminSource ? Boolean(r.mustChangePassword) : false,
      createdAt: r.createdAt || "",
      updatedAt: r.updatedAt || "",
      canManage,
      allowedActions,
    };
  }

  _collectAllAdminTargets({ includeUnverifiedOwnerUsers = false } = {}) {
    const targets = [];
    const seenTargetKeys = new Set();
    const seenUserIds = new Set();
    const seenPhones = new Set();
    const seenUsernames = new Set();
    const primaryPhoneUser = this.state.users?.[PRIMARY_OWNER_IDENTITY.phone];
    const primaryPhoneUserId = primaryPhoneUser && this._isPrimaryOwnerUserEntry(primaryPhoneUser) ? primaryPhoneUser.userId : "";

    for (const [storageKey, a] of Object.entries(this.state.admins || {})) {
      if (!a || a.isDeleted) continue;
      const targetInfo = this._buildAdminTargetFromEntry(storageKey, a);
      if (!targetInfo) continue;
      const dedupKey = `ADMIN_ACCOUNT:${targetInfo.storageKey || targetInfo.record?.id || targetInfo.username}`;
      if (seenTargetKeys.has(dedupKey)) continue;
      seenTargetKeys.add(dedupKey);
      if (targetInfo.username && (targetInfo.isPrimaryOwner || targetInfo.username !== PRIMARY_OWNER_IDENTITY.phone)) {
        seenUsernames.add(targetInfo.username);
      }
      if (targetInfo.linkedUser?.userId && (targetInfo.isPrimaryOwner || targetInfo.linkedUser.userId !== primaryPhoneUserId)) {
        seenUserIds.add(targetInfo.linkedUser.userId);
      }
      if (a.linkedUserId && (targetInfo.isPrimaryOwner || a.linkedUserId !== primaryPhoneUserId)) {
        seenUserIds.add(a.linkedUserId);
      }
      const addPhoneIfSafe = (ph) => {
        if (!ph) return;
        const np = normalizePhone(ph);
        if (!targetInfo.isPrimaryOwner && np === PRIMARY_OWNER_IDENTITY.phone) return;
        seenPhones.add(ph);
        if (np) seenPhones.add(np);
      };
      addPhoneIfSafe(a.phone);
      addPhoneIfSafe(targetInfo.linkedUser?.phone);
      targets.push(targetInfo);
    }

    for (const u of Object.values(this.state.users || {})) {
      if (!u || u.isDeleted) continue;
      const isStaff = ["Owner", "Admin"].includes(u.role) && Boolean(u.phoneVerified);
      const isUnverifiedOwner = includeUnverifiedOwnerUsers && u.role === "Owner";
      if (!isStaff && !isUnverifiedOwner) continue;
      const normPhone = normalizePhone(u.phone || "");
      if (
        (u.userId && seenUserIds.has(u.userId)) ||
        (u.phone && seenPhones.has(u.phone)) ||
        (normPhone && seenPhones.has(normPhone)) ||
        seenUsernames.has(String(u.phone || u.userId || "").toLowerCase())
      ) {
        continue;
      }
      const isPrimary = this._isPrimaryOwnerUserEntry(u);
      const userStorageKey = this._findUserStorageKey(u) || u.phone || u.userId;
      const dedupKey = `USER_ROLE:${userStorageKey}`;
      if (seenTargetKeys.has(dedupKey)) continue;
      seenTargetKeys.add(dedupKey);
      targets.push({
        source: "USER_ROLE",
        key: userStorageKey,
        storageKey: userStorageKey,
        username: String(u.phone || u.userId || "").trim().toLowerCase(),
        record: u,
        adminEntry: null,
        linkedUser: u,
        staffUser: u,
        isPrimaryOwner: isPrimary,
        rank: getAdminRoleRank(u.role, isPrimary),
        accountStatus: isPrimary
          ? "ACTIVE"
          : normalizeAdminAccountStatus(u.accountStatus || u.membershipStatus, u.isRevoked),
      });
    }

    return targets;
  }

  listAdmins({ token }) {
    const auth = this.requireActiveAdmin(token, { requiredRoles: ["Owner", "Admin"], requiredPermission: "USERS" });
    if (!auth.ok) return auth;
    const actor = this._getActorHierarchy(auth);
    const targets = this._collectAllAdminTargets();

    const visibleTargets = targets.filter((t) => {
      if (actor.isPrimaryOwner) return true;
      if (t.isPrimaryOwner) return false;
      if (actor.role === "Admin") {
        // Tier-1 Admin manages only strictly lower tiers (never sees Owner or peer Admin)
        return t.rank < actor.rank;
      }
      // Secondary Owner sees non-primary accounts up to Secondary Owner tier
      return t.rank <= actor.rank;
    });

    const admins = visibleTargets
      .sort((a, b) => b.rank - a.rank)
      .map((t) => this._formatAdminEntryForResponse(t, actor));
    return { ok: true, status: 200, data: { admins } };
  }

  getAdminDetails({ token, targetUsername }) {
    const auth = this.requireActiveAdmin(token, { requiredRoles: ["Owner", "Admin"], requiredPermission: "USERS" });
    if (!auth.ok) return auth;
    const actor = this._getActorHierarchy(auth);
    const targetInfo = this._findAdminTarget(targetUsername);
    if (!targetInfo) {
      return { ok: false, status: 404, code: "ADMIN_NOT_FOUND", message: "حساب مدیر مورد نظر یافت نشد یا قبلاً حذف شده است." };
    }
    const isSelf = this._isSameActor(actor, targetInfo);
    if (targetInfo.isPrimaryOwner && !actor.isPrimaryOwner) {
      this._recordUnauthorizedAdminAttempt(auth, {
        actionName: "VIEW_PRIMARY_OWNER_DETAILS",
        targetId: targetInfo.username,
        reason: "تلاش غیرمجاز برای مشاهده جزئیات مالک اصلی",
      });
      return {
        ok: false,
        status: 403,
        code: "PRIMARY_OWNER_PROTECTED",
        message: "مشاهده و مدیریت حساب مالک اصلی برای سایر مدیران مجاز نیست.",
      };
    }
    if (!isSelf && actor.rank <= targetInfo.rank) {
      this._recordUnauthorizedAdminAttempt(auth, {
        actionName: "VIEW_ADMIN_DETAILS",
        targetId: targetInfo.username,
        reason: "تلاش برای مشاهده جزئیات مدیر هم‌سطح یا بالاتر",
      });
      return {
        ok: false,
        status: 403,
        code: "HIERARCHY_FORBIDDEN",
        message: "مشاهده جزئیات مدیران هم‌سطح یا بالاتر از شما مجاز نیست.",
      };
    }

    const formatted = this._formatAdminEntryForResponse(targetInfo, actor);
    const dependencies = this._collectAdminDependencies(targetInfo);
    const candidateIds = new Set(
      [formatted.id, formatted.username, `admin:${formatted.username}`, formatted.linkedUserId].filter(Boolean)
    );
    const recentAuditLogs = (this.state.auditLogs || [])
      .filter((log) => candidateIds.has(log.targetId) || candidateIds.has(log.actorId) || candidateIds.has(log.actorUsername))
      .slice(0, 20);

    return {
      ok: true,
      status: 200,
      data: {
        admin: formatted,
        dependencies,
        recentAuditLogs,
      },
    };
  }

  listAuditLogs({ token, limit = 100 }) {
    const auth = this.requireActiveAdmin(token, { requiredRoles: ["Owner"] });
    if (!auth.ok) return auth;
    const actor = this._getActorHierarchy(auth);
    if (!actor.isPrimaryOwner) {
      this._recordUnauthorizedAdminAttempt(auth, {
        actionName: "LIST_AUDIT_LOGS",
        targetId: "auditLogs",
        reason: "تلاش مدیر غیرمالک اصلی برای مشاهده گزارش‌های امنیتی",
      });
      return {
        ok: false,
        status: 403,
        code: "PRIMARY_OWNER_REQUIRED",
        message: "مشاهده گزارش‌های امنیتی و ممیزی فقط برای مالک اصلی سیستم مجاز است.",
      };
    }
    const max = Math.min(Math.max(1, Number(limit) || 100), 500);
    const adminsList = Object.values(this.state.admins || {}).filter(Boolean);
    const logs = (this.state.auditLogs || []).slice(0, max).map((log) => {
      if (!log || typeof log !== "object") return log;
      const matched = this.state.admins?.[log.actorUsername]
        || adminsList.find((a) => a.id === log.actorId || a.username === log.actorUsername)
        || null;
      const fullName = String(
        log.actorFullName
          || matched?.fullName
          || `${matched?.firstName || ""} ${matched?.lastName || ""}`.trim()
          || matched?.displayTitle
          || ""
      ).trim();
      const phone = String(log.actorPhone || matched?.phone || "").trim();
      const ipAddress = String(log.ipAddress || log.metadata?.ipAddress || log.metadata?.ip || "").trim();
      const loginAt = String(log.loginAt || matched?.lastLoginAt || "").trim();
      return {
        ...log,
        actorFullName: fullName,
        actorPhone: phone,
        actorRole: String(log.actorRole || matched?.role || "").trim(),
        ipAddress,
        loginAt,
        changeDetails: String(log.changeDetails || log.summary || "").trim(),
      };
    });
    return {
      ok: true,
      status: 200,
      data: { logs, totalCount: (this.state.auditLogs || []).length },
    };
  }

  listUsers({ token }) {
    const auth = this.requireActiveAdmin(token, { requiredRoles: ["Owner"] });
    if (!auth.ok) return auth;
    const users = Object.values(this.state.users || {}).filter((u) => u && !u.isDeleted).map((u) => {
      const missingIdentityFields = [];
      if (String(u.firstName || "").trim().length < 2) missingIdentityFields.push("firstName");
      if (String(u.lastName || "").trim().length < 2) missingIdentityFields.push("lastName");
      if (!isStrictIranianMobile(u.phone)) missingIdentityFields.push("phone");
      const pState = computeProfileState(u);
      return {
        userId: u.userId,
        publicUsername: u.publicUsername || "",
        firstName: u.firstName || "",
        lastName: u.lastName || "",
        fullName: u.fullName || "",
        phone: u.phone,
        phoneVerified: Boolean(u.phoneVerified),
        city: u.city || u.profileMeta?.city || "",
        specialty: u.specialty || u.profileMeta?.specialty || "",
        bio: u.bio || u.profileMeta?.bio || "",
        isProfileCreated: pState.isProfileCreated,
        profileCompletedBy: pState.profileCompletedBy,
        profileCompletionPercent: pState.completionPercent,
        identityComplete: missingIdentityFields.length === 0,
        missingIdentityFields,
        role: u.role || "USER",
        roleLabel: roleToPersianLabel(u.role || "USER"),
        angelsStatus: u.angelsStatus || "NONE",
        organizationId: u.organizationId || "",
        managedOrganizationId: u.managedOrganizationId || "",
        assignedOrgTitle: u.assignedOrgTitle || "",
        position: u.position || "PUBLIC",
        avatarUrl: u.avatarUrl || "",
        isRevoked: Boolean(u.isRevoked),
        hasPin: Boolean(u.pinEnabled && u.personalPinHash),
        pinEnabled: Boolean(u.pinEnabled && u.personalPinHash),
        pinUpdatedAt: String(u.pinUpdatedAt || ""),
        pinUpdatedBy: String(u.pinUpdatedBy || ""),
        isPinLocked: Boolean(u.pinLockedUntil && (Date.parse(u.pinLockedUntil) || 0) > this.nowFn()),
        createdAt: u.createdAt,
      };
    });
    return { ok: true, status: 200, data: { users } };
  }

  setUserRole({
    token,
    phoneOrUserId,
    newRole,
    organizationId = "",
    assignedOrgTitle = "",
    managedOrganizationId = "",
    verifyPhone = false,
    permissions = null,
    isRevoked = null,
  }) {
    const auth = this.requireActiveAdmin(token, { requiredRoles: ["Owner"] });
    if (!auth.ok) return auth;
    const actor = this._getActorHierarchy(auth);
    if (!USER_ROLES.includes(newRole)) {
      return {
        ok: false,
        status: 400,
        code: "INVALID_USER_ROLE",
        message: "نقش انتخاب‌شده معتبر نیست (USER, STUDENT, AMBASSADOR, ORG_MANAGER, Admin, Owner).",
      };
    }
    const target = this._findUser(phoneOrUserId);
    if (!target || target.isDeleted) {
      return { ok: false, status: 404, code: "USER_NOT_FOUND", message: "کاربر مورد نظر یافت نشد." };
    }
    if (this._isPrimaryOwnerUserEntry(target)) {
      this._recordUnauthorizedAdminAttempt(auth, {
        actionName: "SET_USER_ROLE",
        targetId: target.userId,
        reason: "تلاش برای تغییر نقش یا وضعیت مالک اصلی",
      });
      return {
        ok: false,
        status: 403,
        code: "PRIMARY_OWNER_PROTECTED",
        message: "حساب مالک اصلی سیستم قابل تغییر یا لغو دسترسی نیست.",
      };
    }
    if (target.userId === actor.actorId || target.phone === actor.actorUsername) {
      return {
        ok: false,
        status: 403,
        code: "SELF_ROLE_CHANGE_FORBIDDEN",
        message: "امکان تغییر نقش حساب خودتان وجود ندارد.",
      };
    }
    if (target.role === "Owner" && !actor.isPrimaryOwner) {
      return {
        ok: false,
        status: 403,
        code: "OWNER_PROTECTED",
        message: "فقط مالک اصلی سیستم می‌تواند سطح سایر حساب‌های Owner را مدیریت کند.",
      };
    }
    if (newRole === "Owner") {
      const targetIsCanonicalPrimary =
        String(target.userId || "").trim() === PRIMARY_OWNER_IDENTITY.id ||
        normalizePhone(target.phone || "") === PRIMARY_OWNER_IDENTITY.phone;
      if (!actor.isPrimaryOwner || !targetIsCanonicalPrimary) {
        this._recordUnauthorizedAdminAttempt(auth, {
          actionName: "PROMOTE_TO_OWNER",
          targetId: target.userId,
          reason: "تلاش برای ارتقای حساب غیرمالک اصلی به Owner",
        });
        return {
          ok: false,
          status: 403,
          code: "PRIMARY_OWNER_CREATION_FORBIDDEN",
          message: "ایجاد یا ارتقای حساب جدید به Owner مجاز نیست؛ فقط یک مالک اصلی در سیستم می‌تواند وجود داشته باشد.",
        };
      }
    }
    if (verifyPhone === true) {
      target.phoneVerified = true;
    }
    if (["Owner", "Admin"].includes(newRole) && !target.phoneVerified) {
      return {
        ok: false,
        status: 403,
        code: "PHONE_VERIFICATION_REQUIRED",
        message: "تخصیص نقش مالک یا مدیر مستلزم احراز مالکیت شماره موبایل است.",
      };
    }
    target.role = newRole;
    if (["Owner", "Admin"].includes(newRole)) {
      target.permissions = newRole === "Owner"
        ? ["ALL"]
        : (Array.isArray(permissions) && permissions.length > 0
          ? permissions
          : defaultPermissionsForAdminRole("Admin"));
    } else if (Array.isArray(permissions)) {
      target.permissions = permissions;
    }
    if (typeof isRevoked === "boolean" && !this._isPrimaryOwnerUserEntry(target)) {
      target.isRevoked = isRevoked;
      target.accountStatus = isRevoked ? "INACTIVE" : "ACTIVE";
      target.revokedAt = isRevoked ? new Date(this.nowFn()).toISOString() : "";
      if (isRevoked) {
        target.tokenVersion = (target.tokenVersion || 1) + 1;
      }
    }
    if (organizationId) target.organizationId = String(organizationId).slice(0, 128);
    if (assignedOrgTitle) target.assignedOrgTitle = String(assignedOrgTitle).slice(0, 160);
    if (newRole === "ORG_MANAGER") {
      target.managedOrganizationId = String(managedOrganizationId || organizationId || target.organizationId || "").slice(0, 128);
    } else if (managedOrganizationId !== undefined) {
      target.managedOrganizationId = String(managedOrganizationId || "").slice(0, 128);
    }
    target.updatedAt = new Date(this.nowFn()).toISOString();
    this._recordAuditLog({
      actorId: actor.actorId,
      actorUsername: auth.admin.username,
      actorRole: auth.admin.role,
      action: "USER_ROLE_CHANGE",
      targetType: "USER",
      targetId: target.userId,
      summary: `تغییر نقش ${target.fullName} به ${newRole} (${roleToPersianLabel(newRole)})`,
      metadata: { newRole, isRevoked: Boolean(target.isRevoked) },
    });
    if (isRevoked === true && !this._isPrimaryOwnerUserEntry(target)) {
      const revokedIds = new Set([target.userId, target.phone].filter(Boolean));
      if (target.phone) revokedIds.add(`admin:${String(target.phone).toLowerCase()}`);
      this._revokeTeamForumIdentities(revokedIds, auth.admin.username, "دسترسی حساب کاربری لغو شد.");
      this.state.pushTokens = (this.state.pushTokens || []).filter((t) => !revokedIds.has(t?.actorId));
    }
    this._persist();
    if (isRevoked === true && !this._isPrimaryOwnerUserEntry(target)) {
      const actorTargets = new Set([target.userId, target.phone].filter(Boolean));
      if (target.phone) actorTargets.add(`admin:${String(target.phone).toLowerCase()}`);
      for (const actorTarget of actorTargets) {
        this._emitChatEvent({
          type: "ACCESS_REVOKED",
          roomId: "room_mok_team_forum",
          targetActorId: actorTarget,
          reason: "دسترسی مدیریتی شما لغو شد.",
        });
      }
    }
    return {
      ok: true,
      status: 200,
      data: {
        userId: target.userId,
        phone: target.phone,
        phoneVerified: Boolean(target.phoneVerified),
        fullName: target.fullName,
        role: target.role,
        roleLabel: roleToPersianLabel(target.role),
        permissions: target.permissions || [],
        isRevoked: Boolean(target.isRevoked),
        organizationId: target.organizationId,
        managedOrganizationId: target.managedOrganizationId || "",
        assignedOrgTitle: target.assignedOrgTitle,
      },
    };
  }

  setUserAngelsStatus({ token, phoneOrUserId, angelsStatus }) {
    const auth = this.requireActiveAdmin(token, { requiredRoles: ["Owner"] });
    if (!auth.ok) return auth;
    if (!ANGELS_STATUSES.includes(angelsStatus)) {
      return { ok: false, status: 400, code: "INVALID_ANGELS_STATUS", message: "وضعیت انجلز نامعتبر است." };
    }
    const target = this._findUser(phoneOrUserId);
    if (!target) {
      return { ok: false, status: 404, code: "USER_NOT_FOUND", message: "کاربر مورد نظر یافت نشد." };
    }
    target.angelsStatus = angelsStatus;
    target.updatedAt = new Date(this.nowFn()).toISOString();
    this._persist();
    return {
      ok: true,
      status: 200,
      data: {
        userId: target.userId,
        phone: target.phone,
        angelsStatus: target.angelsStatus,
      },
    };
  }

  adminUpdateUserProfile({
    token,
    phoneOrUserId,
    firstName,
    lastName,
    phone,
    publicUsername,
    position,
    organizationId,
    role,
    angelsStatus,
    isRevoked,
    ageGroup,
    primaryInstrument,
    goalSummary,
    city,
    specialty,
    bio,
    profileMeta,
  }) {
    const auth = this.requireActiveAdmin(token, { requiredPermission: "USERS" });
    if (!auth.ok) return auth;
    const actor = this._getActorHierarchy(auth);
    const target = this._findUser(phoneOrUserId);
    if (!target || target.isDeleted) {
      return { ok: false, status: 404, code: "USER_NOT_FOUND", message: "کاربر مورد نظر یافت نشد." };
    }
    const targetIsPrimary = this._isPrimaryOwnerUserEntry(target);
    if (targetIsPrimary && !actor.isPrimaryOwner) {
      return { ok: false, status: 403, code: "PRIMARY_OWNER_PROTECTED", message: "ویرایش حساب مالک اصلی برای سایر مدیران مجاز نیست." };
    }
    if (target.role === "Owner" && !actor.isPrimaryOwner) {
      return { ok: false, status: 403, code: "OWNER_PROTECTED", message: "ویرایش حساب مالک فقط توسط مالک اصلی مجاز است." };
    }
    if (role !== undefined) {
      const cleanRole = String(role || "").trim();
      if (!USER_ROLES.includes(cleanRole)) {
        return { ok: false, status: 400, code: "INVALID_USER_ROLE", message: "سطح کاربری انتخاب‌شده معتبر نیست." };
      }
      if (targetIsPrimary && cleanRole !== "Owner") {
        return { ok: false, status: 403, code: "PRIMARY_OWNER_PROTECTED", message: "امکان کاهش سطح مالک اصلی وجود ندارد." };
      }
      if (cleanRole === "Owner" && target.role !== "Owner") {
        const targetIsCanonicalPrimary =
          String(target.userId || "").trim() === PRIMARY_OWNER_IDENTITY.id ||
          normalizePhone(target.phone || "") === PRIMARY_OWNER_IDENTITY.phone;
        if (!actor.isPrimaryOwner || !targetIsCanonicalPrimary) {
          return { ok: false, status: 403, code: "PRIMARY_OWNER_CREATION_FORBIDDEN", message: "ارتقای حساب دیگر به Owner مجاز نیست." };
        }
      }
      if (["Owner", "Admin", "ORG_MANAGER"].includes(cleanRole) && auth.admin.role !== "Owner") {
        return { ok: false, status: 403, code: "INSUFFICIENT_ROLE", message: "تخصیص نقش‌های مدیریتی فقط توسط مالک انجام می‌شود." };
      }
    }
    if (angelsStatus !== undefined) {
      const cleanAngels = String(angelsStatus || "").trim().toUpperCase();
      if (!ANGELS_STATUSES.includes(cleanAngels)) {
        return { ok: false, status: 400, code: "INVALID_ANGELS_STATUS", message: "وضعیت عضویت انتخاب‌شده معتبر نیست." };
      }
    }
    if (position !== undefined) {
      const cleanPos = String(position || "").trim().toUpperCase();
      if (!USER_POSITIONS.includes(cleanPos)) {
        return { ok: false, status: 400, code: "INVALID_POSITION", message: "دسته‌بندی عضویت انتخاب‌شده معتبر نیست." };
      }
    }
    let validatedPublicUsername = undefined;
    if (publicUsername !== undefined && String(publicUsername).trim().length > 0) {
      const uCheck = validatePublicUsername(publicUsername, { required: true });
      if (!uCheck.valid) {
        return { ok: false, status: 400, code: uCheck.code, message: uCheck.message };
      }
      if (this._isPublicUsernameTaken(uCheck.normalized, target.userId)) {
        return {
          ok: false,
          status: 409,
          code: "DUPLICATE_PUBLIC_USERNAME",
          message: "این نام کاربری قبلاً انتخاب شده است.",
        };
      }
      validatedPublicUsername = uCheck.normalized;
    }

    const rawMeta = profileMeta && typeof profileMeta === "object" && !Array.isArray(profileMeta)
      ? stripNationalIdKeys(profileMeta)
      : {};
    const effectivePhoneInput = phone !== undefined ? phone : target.phone;
    const normalizedPhone = isStrictIranianMobile(effectivePhoneInput);
    if (!normalizedPhone) {
      return { ok: false, status: 400, code: "INVALID_PHONE", message: "شماره تماس معتبر وارد کنید (مثال: 09123456789)." };
    }
    if (normalizedPhone !== target.phone) {
      if (normalizedPhone === PRIMARY_OWNER_IDENTITY.phone && !targetIsPrimary && (target.role === "Owner" || String(role || "").trim() === "Owner")) {
        return { ok: false, status: 403, code: "RESERVED_PRIMARY_OWNER_PHONE", message: "این شماره موبایل متعلق به مالک اصلی سیستم است." };
      }
      const clash = this.state.users[normalizedPhone];
      if (clash && clash.userId !== target.userId) {
        return { ok: false, status: 409, code: "DUPLICATE_PHONE", message: "این شماره موبایل قبلاً برای حساب دیگری ثبت شده است." };
      }
      const oldPhone = target.phone;
      delete this.state.users[oldPhone];
      target.phone = normalizedPhone;
      this.state.users[normalizedPhone] = target;
    }

    const norm = normalizeOptionalProfileFields({
      firstName,
      lastName,
      city,
      specialty,
      bio,
      ageGroup,
      primaryInstrument,
      goalSummary,
      profileMeta: rawMeta,
    }, target);

    target.firstName = norm.firstName;
    target.lastName = norm.lastName;
    target.fullName = norm.fullName;
    target.city = norm.city;
    target.specialty = norm.specialty;
    target.bio = norm.bio;
    if (validatedPublicUsername !== undefined) {
      target.publicUsername = validatedPublicUsername;
    }
    delete target.nationalId;
    delete target.nationalCode;
    if (position !== undefined) target.position = String(position).trim().toUpperCase();
    if (organizationId !== undefined) target.organizationId = String(organizationId || "").trim().slice(0, 128);
    if (role !== undefined) target.role = String(role).trim();
    if (angelsStatus !== undefined) target.angelsStatus = String(angelsStatus).trim().toUpperCase();
    if (typeof isRevoked === "boolean" && !targetIsPrimary) {
      target.isRevoked = isRevoked;
      target.accountStatus = isRevoked ? "INACTIVE" : "ACTIVE";
      if (isRevoked) target.tokenVersion = (target.tokenVersion || 1) + 1;
    }
    target.ageGroup = norm.ageGroup;
    target.primaryInstrument = norm.primaryInstrument;
    target.goalSummary = norm.goalSummary;
    target.profileMeta = sanitizePublicProfileMeta(norm.profileMeta);
    const nowIso = new Date(this.nowFn()).toISOString();
    target.isProfileCreated = true;
    if (!target.profileCreatedAt) target.profileCreatedAt = nowIso;
    target.profileUpdatedAt = nowIso;
    if (!target.profileCompletedBy) {
      target.profileCompletedBy = "ADMIN";
    } else if (target.profileCompletedBy === "USER") {
      target.profileCompletedBy = "USER_AND_ADMIN";
    }
    target.updatedAt = nowIso;

    this._recordAuditLog({
      actorUsername: auth.admin.username,
      actorRole: auth.admin.role,
      action: "USER_PROFILE_ADMIN_UPDATE",
      targetType: "USER",
      targetId: target.userId,
      summary: `ویرایش/تکمیل پروفایل کاربر ${target.fullName || target.phone} توسط ${auth.admin.username}`,
    });
    this._persist();
    return {
      ok: true,
      status: 200,
      data: this._formatUserSessionResponse(target, ""),
    };
  }

  getAdminUserPinStatus({ token, phoneOrUserId }) {
    const auth = this.requireActiveAdmin(token, { requiredRoles: ["Owner", "Admin"], requiredPermission: "USERS" });
    if (!auth.ok) return auth;
    const target = this._findUser(phoneOrUserId);
    if (!target || target.isDeleted) {
      return { ok: false, status: 404, code: "USER_NOT_FOUND", message: "کاربر مورد نظر یافت نشد." };
    }
    const actor = this._getActorHierarchy(auth);
    if ((this._isPrimaryOwnerUserEntry(target) || target.role === "Owner") && !actor.isPrimaryOwner) {
      return { ok: false, status: 403, code: "OWNER_PROTECTED", message: "مشاهده وضعیت امنیتی حساب مالک فقط برای مالک اصلی مجاز است." };
    }
    return {
      ok: true,
      status: 200,
      data: {
        userId: target.userId,
        fullName: target.fullName || target.phone,
        phone: target.phone,
        ...buildSafePinStatus(target, this.nowFn()),
      },
    };
  }

  adminSetOrResetUserPin({ token, phoneOrUserId, pin = "" }) {
    const auth = this.requireActiveAdmin(token, { requiredRoles: ["Owner", "Admin"], requiredPermission: "USERS" });
    if (!auth.ok) return auth;
    const actor = this._getActorHierarchy(auth);
    const target = this._findUser(phoneOrUserId);
    if (!target || target.isDeleted) {
      return { ok: false, status: 404, code: "USER_NOT_FOUND", message: "کاربر مورد نظر یافت نشد." };
    }
    const targetIsPrimary = this._isPrimaryOwnerUserEntry(target);
    if ((targetIsPrimary || target.role === "Owner") && !actor.isPrimaryOwner) {
      this._recordUnauthorizedAdminAttempt(auth, {
        actionName: "ADMIN_USER_PIN_RESET",
        targetId: target.userId,
        reason: "تلاش غیرمجاز برای تغییر پین حساب مالک",
      });
      return { ok: false, status: 403, code: "OWNER_PROTECTED", message: "مدیریت پین حساب مالک فقط توسط مالک اصلی مجاز است." };
    }
    const validation = validatePersonalPin(pin);
    if (!validation.ok) {
      return { ok: false, status: 400, code: validation.code, message: validation.message };
    }
    const nowMs = this.nowFn();
    const nowIso = new Date(nowMs).toISOString();
    const hadPin = Boolean(target.pinEnabled && target.personalPinHash);
    target.personalPinHash = hashPassword(validation.pin);
    target.pinEnabled = true;
    target.pinUpdatedAt = nowIso;
    target.pinUpdatedBy = `ADMIN:${auth.admin.username}`;
    target.pinFailedAttempts = 0;
    target.pinLockedUntil = "";
    target.updatedAt = nowIso;

    this._recordAuditLog({
      actorId: actor.actorId,
      actorUsername: auth.admin.username,
      actorRole: auth.admin.role,
      action: hadPin ? "ADMIN_USER_PIN_RESET" : "ADMIN_USER_PIN_SET",
      targetType: "USER",
      targetId: target.userId,
      summary: hadPin
        ? `بازنشانی پین شخصی کاربر ${target.fullName || target.phone} توسط مدیر ${auth.admin.username}`
        : `تخصیص پین شخصی به کاربر ${target.fullName || target.phone} توسط مدیر ${auth.admin.username}`,
      metadata: { hadPin },
    });
    this._persist();
    return {
      ok: true,
      status: 200,
      data: {
        userId: target.userId,
        fullName: target.fullName || target.phone,
        message: "پین جدید تنظیم شد. این مقدار فقط همین یک‌بار نمایش داده می‌شود و در سرور به‌صورت هش یک‌طرفه ذخیره شده است.",
        assignedPinOnce: validation.pin,
        ...buildSafePinStatus(target, nowMs),
      },
    };
  }

  adminDisableUserPin({ token, phoneOrUserId }) {
    const auth = this.requireActiveAdmin(token, { requiredRoles: ["Owner", "Admin"], requiredPermission: "USERS" });
    if (!auth.ok) return auth;
    const actor = this._getActorHierarchy(auth);
    const target = this._findUser(phoneOrUserId);
    if (!target || target.isDeleted) {
      return { ok: false, status: 404, code: "USER_NOT_FOUND", message: "کاربر مورد نظر یافت نشد." };
    }
    const targetIsPrimary = this._isPrimaryOwnerUserEntry(target);
    if ((targetIsPrimary || target.role === "Owner") && !actor.isPrimaryOwner) {
      this._recordUnauthorizedAdminAttempt(auth, {
        actionName: "ADMIN_USER_PIN_DISABLE",
        targetId: target.userId,
        reason: "تلاش غیرمجاز برای غیرفعال‌سازی پین حساب مالک",
      });
      return { ok: false, status: 403, code: "OWNER_PROTECTED", message: "مدیریت پین حساب مالک فقط توسط مالک اصلی مجاز است." };
    }
    const nowMs = this.nowFn();
    const nowIso = new Date(nowMs).toISOString();
    delete target.personalPinHash;
    target.pinEnabled = false;
    target.pinUpdatedAt = nowIso;
    target.pinUpdatedBy = `ADMIN:${auth.admin.username}`;
    target.pinFailedAttempts = 0;
    target.pinLockedUntil = "";
    target.updatedAt = nowIso;

    this._recordAuditLog({
      actorId: actor.actorId,
      actorUsername: auth.admin.username,
      actorRole: auth.admin.role,
      action: "ADMIN_USER_PIN_DISABLE",
      targetType: "USER",
      targetId: target.userId,
      summary: `غیرفعال‌سازی پین شخصی کاربر ${target.fullName || target.phone} توسط مدیر ${auth.admin.username}`,
    });
    this._persist();
    return {
      ok: true,
      status: 200,
      data: {
        userId: target.userId,
        fullName: target.fullName || target.phone,
        message: "پین شخصی کاربر غیرفعال شد. حساب کاربری بدون محدودیت فعال است.",
        ...buildSafePinStatus(target, nowMs),
      },
    };
  }

  adminCreateUserProfile({
    token,
    firstName = "",
    lastName = "",
    phone,
    password = "",
    publicUsername = "",
    role = "USER",
    position = "PUBLIC",
    organizationId = "",
    ageGroup = "",
    primaryInstrument = "",
    goalSummary = "",
    city = "",
    specialty = "",
    bio = "",
    attachToExisting = false,
    profileMeta = {},
  }) {
    const auth = this.requireActiveAdmin(token, { requiredPermission: "USERS" });
    if (!auth.ok) return auth;

    const normalizedPhone = isStrictIranianMobile(phone);
    if (!normalizedPhone) {
      return { ok: false, status: 400, code: "INVALID_PHONE", message: "شماره موبایل معتبر وارد کنید (مثال: 09123456789)." };
    }
    const actor = this._getActorHierarchy(auth);
    if (normalizedPhone === PRIMARY_OWNER_IDENTITY.phone && !actor.isPrimaryOwner) {
      return {
        ok: false,
        status: 403,
        code: "RESERVED_PRIMARY_OWNER_PHONE",
        message: "این شماره موبایل متعلق به مالک اصلی سیستم است.",
      };
    }

    const existing = this._findUser(normalizedPhone);
    if (existing && !existing.isDeleted) {
      if (!attachToExisting) {
        return {
          ok: false,
          status: 409,
          code: "DUPLICATE_PHONE",
          message: "این شماره موبایل قبلاً ثبت شده است. می‌توانید پروفایل همین کاربر را ویرایش یا تکمیل کنید.",
        };
      }
      if (existing.isProfileCreated) {
        return {
          ok: false,
          status: 409,
          code: "PROFILE_ALREADY_EXISTS",
          message: "برای این کاربر قبلاً پروفایل ثبت شده است؛ از گزینه ویرایش پروفایل استفاده کنید.",
        };
      }
      return this.adminUpdateUserProfile({
        token,
        phoneOrUserId: existing.userId,
        firstName,
        lastName,
        phone: normalizedPhone,
        publicUsername,
        position,
        organizationId,
        ageGroup,
        primaryInstrument,
        goalSummary,
        city,
        specialty,
        bio,
        profileMeta,
      });
    }

    const cleanRole = String(role || "USER").trim() || "USER";
    const allowedCreateRoles = auth.admin.role === "Owner"
      ? ["USER", "STUDENT", "AMBASSADOR", "ORG_MANAGER"]
      : ["USER", "STUDENT", "AMBASSADOR"];
    if (!allowedCreateRoles.includes(cleanRole)) {
      return {
        ok: false,
        status: 403,
        code: "ROLE_CREATION_FORBIDDEN",
        message: "تخصیص این نقش کاربری در زمان ایجاد پروفایل مجاز نیست.",
      };
    }

    const cleanPos = String(position || "PUBLIC").trim().toUpperCase();
    if (!USER_POSITIONS.includes(cleanPos)) {
      return { ok: false, status: 400, code: "INVALID_POSITION", message: "دسته‌بندی عضویت انتخاب‌شده معتبر نیست." };
    }

    const cleanPass = typeof password === "string" ? password : "";
    if (cleanPass.length > 0 && cleanPass.length < 8) {
      return { ok: false, status: 400, code: "WEAK_PASSWORD", message: "رمز عبور در صورت واردشدن باید حداقل ۸ کاراکتر باشد." };
    }
    const effectivePass = cleanPass.length >= 8 ? cleanPass : `Mok#${crypto.randomBytes(12).toString("hex")}`;

    const rawMeta = profileMeta && typeof profileMeta === "object" && !Array.isArray(profileMeta)
      ? stripNationalIdKeys(profileMeta)
      : {};
    const norm = normalizeOptionalProfileFields({
      firstName,
      lastName,
      city,
      specialty,
      bio,
      ageGroup,
      primaryInstrument,
      goalSummary,
      profileMeta: rawMeta,
    });

    const userId = `u_${crypto.randomBytes(8).toString("hex")}`;
    const rawPublicUsername = publicUsername !== undefined ? publicUsername : rawMeta.publicUsername;
    let resolvedPublicUsername = "";
    if (String(rawPublicUsername || "").trim().length > 0) {
      const uCheck = validatePublicUsername(rawPublicUsername, { required: true });
      if (!uCheck.valid) {
        return { ok: false, status: 400, code: uCheck.code, message: uCheck.message };
      }
      if (this._isPublicUsernameTaken(uCheck.normalized, userId)) {
        return {
          ok: false,
          status: 409,
          code: "DUPLICATE_PUBLIC_USERNAME",
          message: "این نام کاربری قبلاً انتخاب شده است.",
        };
      }
      resolvedPublicUsername = uCheck.normalized;
    } else {
      const hint = `${norm.firstName}_${norm.lastName}`.replace(/^_+$/, "");
      resolvedPublicUsername = this._generateDefaultPublicUsername(hint, userId, userId);
    }

    const cleanMeta = sanitizePublicProfileMeta(norm.profileMeta);
    delete cleanMeta.publicUsername;
    const nowIso = new Date(this.nowFn()).toISOString();
    const userRecord = {
      userId,
      publicUsername: resolvedPublicUsername,
      firstName: norm.firstName,
      lastName: norm.lastName,
      fullName: norm.fullName,
      city: norm.city,
      specialty: norm.specialty,
      bio: norm.bio,
      phone: normalizedPhone,
      phoneVerified: false,
      role: cleanRole,
      angelsStatus: "NONE",
      organizationId: String(organizationId || "").trim().slice(0, 128),
      managedOrganizationId: cleanRole === "ORG_MANAGER" ? String(organizationId || "").trim().slice(0, 128) : "",
      assignedOrgTitle: "",
      position: cleanPos,
      ageGroup: norm.ageGroup,
      primaryInstrument: norm.primaryInstrument,
      goalSummary: norm.goalSummary,
      avatarUrl: String(norm.avatarUrl || cleanMeta.avatarUrl || "").trim().slice(0, 1200),
      profilePhotos: [],
      profileMeta: cleanMeta,
      isProfileCreated: true,
      profileCompletedBy: "ADMIN",
      profileCreatedAt: nowIso,
      profileUpdatedAt: nowIso,
      createdByAdmin: auth.admin.username,
      chatRulesAccepted: false,
      blockedUserIds: [],
      passwordHash: hashPassword(effectivePass),
      tokenVersion: 1,
      createdAt: nowIso,
      updatedAt: nowIso,
    };

    this.state.users[normalizedPhone] = userRecord;
    this._recordAuditLog({
      actorUsername: auth.admin.username,
      actorRole: auth.admin.role,
      action: "USER_PROFILE_ADMIN_CREATE",
      targetType: "USER",
      targetId: userRecord.userId,
      summary: `ایجاد حساب و پروفایل کاربر ${userRecord.fullName || normalizedPhone} توسط ${auth.admin.username}`,
    });
    this._persist();
    return {
      ok: true,
      status: 201,
      data: this._formatUserSessionResponse(userRecord, ""),
    };
  }

  _findUser(phoneOrUserId) {
    const raw = String(phoneOrUserId || "").trim();
    if (!raw) return null;
    const normalized = normalizePhone(raw);
    if (normalized && this.state.users[normalized]) {
      return this.state.users[normalized];
    }
    const lower = raw.toLowerCase();
    return Object.values(this.state.users || {}).find(
      (u) =>
        u &&
        (u.userId === raw ||
          String(u.userId || "").toLowerCase() === lower ||
          u.phone === raw ||
          (normalized && normalizePhone(u.phone) === normalized))
    ) || null;
  }

  _findUserStorageKey(user) {
    if (!user) return "";
    for (const [k, u] of Object.entries(this.state.users || {})) {
      if (u === user || (u && user.userId && u.userId === user.userId)) {
        return k;
      }
    }
    return user.phone || "";
  }

  _resolvePhotoOwner(auth, requestedUserId = "me") {
    const isAdmin = auth.audience === "admin";
    const actorId = isAdmin && !auth.user ? `admin:${auth.admin.username}` : auth.user.userId;
    const cleanTarget = String(requestedUserId || "me").trim();
    if (!cleanTarget || cleanTarget === "me" || cleanTarget === actorId) {
      if (auth.user) return { ok: true, kind: "user", record: auth.user, ownerId: auth.user.userId };
      const adminObj = this.state.admins[auth.admin.username] || auth.admin;
      return { ok: true, kind: "admin", record: adminObj, ownerId: `admin:${adminObj.username}` };
    }
    if (cleanTarget.startsWith("admin:")) {
      const uname = cleanTarget.slice(6).toLowerCase();
      const adm = this.state.admins[uname];
      if (!adm || adm.isDeleted) return { ok: false, status: 404, code: "USER_NOT_FOUND", message: "کاربر یافت نشد." };
      return { ok: true, kind: "admin", record: adm, ownerId: `admin:${adm.username}` };
    }
    const adminByHandle = Object.values(this.state.admins || {}).find(
      (a) => a && !a.isDeleted && normalizePublicUsername(a.publicUsername) === normalizePublicUsername(cleanTarget)
    );
    if (adminByHandle) {
      return { ok: true, kind: "admin", record: adminByHandle, ownerId: `admin:${adminByHandle.username}` };
    }
    const foundUser = this._findUser(cleanTarget);
    const targetUser = (foundUser && !foundUser.isDeleted ? foundUser : null) || Object.values(this.state.users || {}).find(
      (u) => u && !u.isDeleted && normalizePublicUsername(u.publicUsername) === normalizePublicUsername(cleanTarget)
    );
    if (!targetUser) return { ok: false, status: 404, code: "USER_NOT_FOUND", message: "کاربر یافت نشد." };
    return { ok: true, kind: "user", record: targetUser, ownerId: targetUser.userId };
  }

  checkPublicUsername({ token = null, username = "" }) {
    let excludeActorId = "";
    if (token) {
      const auth = this.verifyToken(token);
      if (auth.ok) {
        excludeActorId = auth.user ? auth.user.userId : `admin:${auth.admin.username}`;
      }
    }
    const check = validatePublicUsername(username, { required: true });
    if (!check.valid) {
      return {
        ok: true,
        status: 200,
        data: {
          valid: false,
          available: false,
          normalized: check.normalized,
          code: check.code,
          message: check.message,
        },
      };
    }
    const taken = this._isPublicUsernameTaken(check.normalized, excludeActorId);
    return {
      ok: true,
      status: 200,
      data: {
        valid: true,
        available: !taken,
        normalized: check.normalized,
        code: taken ? "DUPLICATE_PUBLIC_USERNAME" : "AVAILABLE",
        message: taken ? "این نام کاربری قبلاً انتخاب شده است." : "این نام کاربری آزاد و قابل انتخاب است.",
      },
    };
  }

  updateOwnPublicUsername({ token, publicUsername = "" }) {
    const auth = this.verifyToken(token);
    if (!auth.ok) return auth;
    const actorId = auth.user ? auth.user.userId : `admin:${auth.admin.username}`;
    const check = validatePublicUsername(publicUsername, { required: true });
    if (!check.valid) {
      return { ok: false, status: 400, code: check.code, message: check.message };
    }
    if (this._isPublicUsernameTaken(check.normalized, actorId)) {
      return {
        ok: false,
        status: 409,
        code: "DUPLICATE_PUBLIC_USERNAME",
        message: "این نام کاربری قبلاً انتخاب شده است. لطفاً نام کاربری دیگری انتخاب کنید.",
      };
    }
    const record = auth.user ? auth.user : (this.state.admins[auth.admin.username] || auth.admin);
    record.publicUsername = check.normalized;
    record.updatedAt = new Date(this.nowFn()).toISOString();
    this._persist();
    return {
      ok: true,
      status: 200,
      data: {
        publicUsername: check.normalized,
        session: auth.user
          ? this._formatUserSessionResponse(auth.user, token)
          : {
              ...this.getSession({ token }).data,
              publicUsername: check.normalized,
            },
      },
    };
  }

  getPublicUserProfile({ token, identifier = "" }) {
    const auth = this.verifyToken(token);
    if (!auth.ok) return auth;
    const isMgmtViewer = auth.audience === "admin" || (["Owner", "Admin"].includes(auth.user?.role) && auth.user?.phoneVerified);
    const clean = String(identifier || "").trim();
    if (!clean) {
      return { ok: false, status: 400, code: "IDENTIFIER_REQUIRED", message: "نام کاربری عضو الزامی است." };
    }
    const normHandle = normalizePublicUsername(clean);
    let targetRecord = null;
    let internalId = "";
    let isTargetAdmin = false;

    const matchedAdmin = Object.values(this.state.admins || {}).find((a) =>
      a && !a.isDeleted && (
        normalizePublicUsername(a.publicUsername) === normHandle ||
        (clean.startsWith("admin:") && a.username === clean.slice(6).toLowerCase()) ||
        normalizePublicUsername(a.username) === normHandle
      )
    );
    if (matchedAdmin) {
      targetRecord = matchedAdmin;
      internalId = `admin:${matchedAdmin.username}`;
      isTargetAdmin = true;
    } else {
      const matchedUser = Object.values(this.state.users || {}).find((u) =>
        u && !u.isDeleted && (
          normalizePublicUsername(u.publicUsername) === normHandle ||
          u.userId === clean ||
          (isMgmtViewer && u.phone === clean)
        )
      );
      if (matchedUser) {
        targetRecord = matchedUser;
        internalId = matchedUser.userId;
      }
    }

    if (!targetRecord || targetRecord.isRevoked || targetRecord.isDeleted) {
      return { ok: false, status: 404, code: "USER_NOT_FOUND", message: "پروفایل عضو مورد نظر یافت نشد." };
    }
    const photos = Array.isArray(targetRecord.profilePhotos) ? targetRecord.profilePhotos : [];
    const primary = photos.find((p) => p.isPrimary) || photos[0] || null;
    const avatarUrl = primary?.imageUrl || targetRecord.avatarUrl || targetRecord.profileMeta?.avatarUrl || "";
    const displayName = isTargetAdmin
      ? (targetRecord.displayTitle || [targetRecord.firstName, targetRecord.lastName].filter(Boolean).join(" ").trim() || targetRecord.username)
      : (targetRecord.fullName || [targetRecord.firstName, targetRecord.lastName].filter(Boolean).join(" ").trim() || "عضو MOK");
    const role = targetRecord.role || "USER";
    return {
      ok: true,
      status: 200,
      data: {
        publicUsername: targetRecord.publicUsername || "",
        displayName,
        avatarUrl,
        role,
        roleLabel: roleToPersianLabel(role),
        primaryInstrument: targetRecord.primaryInstrument || "",
        ageGroup: targetRecord.ageGroup || "",
        organizationId: targetRecord.organizationId || targetRecord.managedOrganizationId || "",
        goalSummary: targetRecord.goalSummary || "",
        angelsStatus: targetRecord.angelsStatus || (isTargetAdmin ? "APPROVED" : "NONE"),
        ...(isMgmtViewer ? { userId: internalId } : {}),
      },
    };
  }

  setSingleProfilePhoto({
    token,
    mediaStore,
    fileName = "avatar.jpg",
    mimeType = "image/jpeg",
    base64Data = "",
    thumbBase64Data = "",
    thumbMimeType = "",
    width = 0,
    height = 0,
  }) {
    const auth = this.verifyToken(token);
    if (!auth.ok) return auth;
    if (!mediaStore) {
      return { ok: false, status: 500, code: "MEDIA_STORE_UNAVAILABLE", message: "سرویس ذخیره تصویر فعال نیست." };
    }
    const owner = this._resolvePhotoOwner(auth, "me");
    if (!owner.ok) return owner;
    const rec = owner.record;
    const cleanMime = String(mimeType || "image/jpeg").trim().toLowerCase();
    if (!cleanMime.startsWith("image/")) {
      return { ok: false, status: 400, code: "UNSUPPORTED_MEDIA_TYPE", message: "فقط فایل تصویری مجاز است." };
    }
    const savedFull = mediaStore.saveBase64Media({
      fileName: fileName || "profile_photo.jpg",
      mimeType: cleanMime,
      base64Data,
      folder: "profile_photos",
      visibility: "profile_photo",
      scopeId: owner.ownerId,
      ownerUserId: owner.ownerId,
    });
    if (!savedFull.ok) return savedFull;

    let savedThumbData = savedFull.data;
    if (String(thumbBase64Data || "").trim()) {
      const cleanThumbMime = String(thumbMimeType || cleanMime || "image/jpeg").trim().toLowerCase();
      if (cleanThumbMime.startsWith("image/")) {
        const savedThumb = mediaStore.saveBase64Media({
          fileName: `thumb_${fileName || "profile_photo.jpg"}`,
          mimeType: cleanThumbMime,
          base64Data: thumbBase64Data,
          folder: "profile_thumbs",
          visibility: "profile_photo",
          scopeId: owner.ownerId,
          ownerUserId: owner.ownerId,
        });
        if (savedThumb.ok) savedThumbData = savedThumb.data;
      }
    }

    const oldPhotos = Array.isArray(rec.profilePhotos) ? rec.profilePhotos : [];
    for (const old of oldPhotos) {
      if (old.mediaId && old.mediaId !== savedFull.data.id) mediaStore.deleteMediaById(old.mediaId);
      if (old.thumbMediaId && old.thumbMediaId !== savedThumbData.id) mediaStore.deleteMediaById(old.thumbMediaId);
    }

    const nowIso = new Date(this.nowFn()).toISOString();
    const photoItem = {
      id: `pimg_${crypto.randomBytes(6).toString("hex")}`,
      userId: owner.ownerId,
      imageUrl: savedFull.data.url,
      thumbnailUrl: savedThumbData.url,
      mediaId: savedFull.data.id,
      thumbMediaId: savedThumbData.id === savedFull.data.id ? "" : savedThumbData.id,
      mimeType: savedFull.data.mimeType,
      width: Math.max(0, Number(width) || 0),
      height: Math.max(0, Number(height) || 0),
      sizeBytes: savedFull.data.sizeBytes,
      thumbSizeBytes: savedThumbData.sizeBytes,
      sortOrder: 0,
      isPrimary: true,
      createdAt: nowIso,
      updatedAt: nowIso,
    };
    rec.profilePhotos = [photoItem];
    rec.avatarUrl = savedFull.data.url;
    rec.profileMeta = sanitizePublicProfileMeta({ ...(rec.profileMeta || {}), avatarUrl: rec.avatarUrl });
    rec.updatedAt = nowIso;
    this.registerMediaRecord({
      mediaData: savedFull.data,
      uploaderUserId: owner.ownerId,
      uploaderPublicUsername: rec.publicUsername || rec.username || "",
      visibility: "profile_photo",
      scopeId: owner.ownerId,
    });
    if (savedThumbData?.id && savedThumbData.id !== savedFull.data.id) {
      this.registerMediaRecord({
        mediaData: savedThumbData,
        uploaderUserId: owner.ownerId,
        uploaderPublicUsername: rec.publicUsername || rec.username || "",
        visibility: "profile_photo",
        scopeId: owner.ownerId,
      });
    }
    this._persist();
    return {
      ok: true,
      status: 200,
      data: {
        photo: photoItem,
        photos: [photoItem],
        avatarUrl: rec.avatarUrl,
      },
    };
  }

  deleteSingleProfilePhoto({ token, mediaStore = null }) {
    const auth = this.verifyToken(token);
    if (!auth.ok) return auth;
    const owner = this._resolvePhotoOwner(auth, "me");
    if (!owner.ok) return owner;
    const rec = owner.record;
    const photos = Array.isArray(rec.profilePhotos) ? rec.profilePhotos : [];
    if (mediaStore) {
      for (const p of photos) {
        if (p.mediaId) mediaStore.deleteMediaById(p.mediaId);
        if (p.thumbMediaId) mediaStore.deleteMediaById(p.thumbMediaId);
      }
    }
    rec.profilePhotos = [];
    rec.avatarUrl = "";
    const nextMeta = sanitizePublicProfileMeta(rec.profileMeta || {});
    delete nextMeta.avatarUrl;
    rec.profileMeta = nextMeta;
    rec.updatedAt = new Date(this.nowFn()).toISOString();
    this._persist();
    return {
      ok: true,
      status: 200,
      data: {
        avatarUrl: "",
        photos: [],
      },
    };
  }

  listProfilePhotos({ token, userId = "me" }) {
    const auth = this.verifyToken(token);
    if (!auth.ok) return auth;
    const target = this._resolvePhotoOwner(auth, userId);
    if (!target.ok) return target;
    const isMgmtViewer = auth.audience === "admin" || (["Owner", "Admin"].includes(auth.user?.role) && auth.user?.phoneVerified);
    const actorId = auth.user ? auth.user.userId : `admin:${auth.admin.username}`;
    const showInternalId = isMgmtViewer || target.ownerId === actorId;
    const rawPhotos = Array.isArray(target.record.profilePhotos) ? [...target.record.profilePhotos] : [];
    rawPhotos.sort((a, b) => (a.sortOrder ?? 0) - (b.sortOrder ?? 0));
    const photos = showInternalId ? rawPhotos : rawPhotos.map((p) => ({ ...p, userId: "" }));
    const primary = rawPhotos.find((p) => p.isPrimary) || rawPhotos[0] || null;
    return {
      ok: true,
      status: 200,
      data: {
        ...(showInternalId ? { userId: target.ownerId } : {}),
        publicUsername: target.record.publicUsername || "",
        photos,
        maxPhotos: 1,
        avatarUrl: primary?.imageUrl || target.record.avatarUrl || "",
      },
    };
  }

  addProfilePhoto({
    token,
    mediaStore,
    fileName = "avatar.jpg",
    mimeType = "image/jpeg",
    base64Data = "",
    thumbBase64Data = "",
    thumbMimeType = "",
    width = 0,
    height = 0,
    setAsPrimary = false,
  }) {
    const auth = this.verifyToken(token);
    if (!auth.ok) return auth;
    if (!mediaStore) {
      return { ok: false, status: 500, code: "MEDIA_STORE_UNAVAILABLE", message: "سرویس ذخیره تصویر فعال نیست." };
    }
    const owner = this._resolvePhotoOwner(auth, "me");
    if (!owner.ok) return owner;
    const rec = owner.record;
    const photos = Array.isArray(rec.profilePhotos) ? [...rec.profilePhotos] : [];
    if (photos.length >= 5) {
      return { ok: false, status: 400, code: "MAX_PROFILE_PHOTOS_REACHED", message: "حداکثر ۵ تصویر پروفایل برای هر کاربر مجاز است." };
    }
    const cleanMime = String(mimeType || "image/jpeg").trim().toLowerCase();
    if (!cleanMime.startsWith("image/")) {
      return { ok: false, status: 400, code: "UNSUPPORTED_MEDIA_TYPE", message: "فقط فایل تصویری مجاز است." };
    }
    const savedFull = mediaStore.saveBase64Media({
      fileName: fileName || "profile_photo.jpg",
      mimeType: cleanMime,
      base64Data,
      folder: "profile_photos",
      visibility: "profile_photo",
      scopeId: owner.ownerId,
      ownerUserId: owner.ownerId,
    });
    if (!savedFull.ok) return savedFull;

    let savedThumbData = savedFull.data;
    if (String(thumbBase64Data || "").trim()) {
      const cleanThumbMime = String(thumbMimeType || cleanMime || "image/jpeg").trim().toLowerCase();
      if (!cleanThumbMime.startsWith("image/")) {
        mediaStore.deleteMediaById(savedFull.data.id);
        return { ok: false, status: 400, code: "UNSUPPORTED_MEDIA_TYPE", message: "تصویر بندانگشتی باید فرمت تصویری معتبر داشته باشد." };
      }
      const savedThumb = mediaStore.saveBase64Media({
        fileName: `thumb_${fileName || "profile_photo.jpg"}`,
        mimeType: cleanThumbMime,
        base64Data: thumbBase64Data,
        folder: "profile_thumbs",
        visibility: "profile_photo",
        scopeId: owner.ownerId,
        ownerUserId: owner.ownerId,
      });
      if (!savedThumb.ok) {
        mediaStore.deleteMediaById(savedFull.data.id);
        return savedThumb;
      }
      savedThumbData = savedThumb.data;
    }

    const makePrimary = photos.length === 0 || Boolean(setAsPrimary);
    const updatedPhotos = photos.map((p, idx) => ({
      ...p,
      sortOrder: idx,
      isPrimary: makePrimary ? false : Boolean(p.isPrimary),
    }));
    const nowIso = new Date(this.nowFn()).toISOString();
    const photoItem = {
      id: `pimg_${crypto.randomBytes(6).toString("hex")}`,
      userId: owner.ownerId,
      imageUrl: savedFull.data.url,
      thumbnailUrl: savedThumbData.url,
      mediaId: savedFull.data.id,
      thumbMediaId: savedThumbData.id === savedFull.data.id ? "" : savedThumbData.id,
      mimeType: savedFull.data.mimeType,
      width: Math.max(0, Number(width) || 0),
      height: Math.max(0, Number(height) || 0),
      sizeBytes: savedFull.data.sizeBytes,
      thumbSizeBytes: savedThumbData.sizeBytes,
      sortOrder: updatedPhotos.length,
      isPrimary: makePrimary,
      createdAt: nowIso,
      updatedAt: nowIso,
    };
    updatedPhotos.push(photoItem);
    rec.profilePhotos = updatedPhotos;
    const primary = updatedPhotos.find((p) => p.isPrimary) || updatedPhotos[0];
    rec.avatarUrl = primary?.imageUrl || "";
    rec.profileMeta = sanitizePublicProfileMeta({ ...(rec.profileMeta || {}), avatarUrl: rec.avatarUrl });
    rec.updatedAt = nowIso;
    this.registerMediaRecord({
      mediaData: savedFull.data,
      uploaderUserId: owner.ownerId,
      uploaderPublicUsername: rec.publicUsername || rec.username || "",
      visibility: "profile_photo",
      scopeId: owner.ownerId,
    });
    if (savedThumbData?.id && savedThumbData.id !== savedFull.data.id) {
      this.registerMediaRecord({
        mediaData: savedThumbData,
        uploaderUserId: owner.ownerId,
        uploaderPublicUsername: rec.publicUsername || rec.username || "",
        visibility: "profile_photo",
        scopeId: owner.ownerId,
      });
    }
    this._persist();
    return {
      ok: true,
      status: 201,
      data: {
        photo: photoItem,
        photos: updatedPhotos,
        avatarUrl: rec.avatarUrl,
      },
    };
  }

  replaceProfilePhoto({
    token,
    photoId,
    mediaStore,
    fileName = "avatar.jpg",
    mimeType = "image/jpeg",
    base64Data = "",
    thumbBase64Data = "",
    thumbMimeType = "",
    width = 0,
    height = 0,
  }) {
    const auth = this.verifyToken(token);
    if (!auth.ok) return auth;
    if (!mediaStore) {
      return { ok: false, status: 500, code: "MEDIA_STORE_UNAVAILABLE", message: "سرویس ذخیره تصویر فعال نیست." };
    }
    const owner = this._resolvePhotoOwner(auth, "me");
    if (!owner.ok) return owner;
    const rec = owner.record;
    const photos = Array.isArray(rec.profilePhotos) ? [...rec.profilePhotos] : [];
    const idx = photos.findIndex((p) => p.id === photoId);
    if (idx < 0) {
      return { ok: false, status: 404, code: "PHOTO_NOT_FOUND", message: "تصویر مورد نظر یافت نشد." };
    }
    const prev = photos[idx];
    const cleanMime = String(mimeType || "image/jpeg").trim().toLowerCase();
    if (!cleanMime.startsWith("image/")) {
      return { ok: false, status: 400, code: "UNSUPPORTED_MEDIA_TYPE", message: "فقط فایل تصویری مجاز است." };
    }
    const savedFull = mediaStore.saveBase64Media({
      fileName: fileName || "profile_photo.jpg",
      mimeType: cleanMime,
      base64Data,
      folder: "profile_photos",
      visibility: "profile_photo",
      scopeId: owner.ownerId,
      ownerUserId: owner.ownerId,
    });
    if (!savedFull.ok) return savedFull;

    let savedThumbData = savedFull.data;
    if (String(thumbBase64Data || "").trim()) {
      const cleanThumbMime = String(thumbMimeType || cleanMime || "image/jpeg").trim().toLowerCase();
      if (!cleanThumbMime.startsWith("image/")) {
        mediaStore.deleteMediaById(savedFull.data.id);
        return { ok: false, status: 400, code: "UNSUPPORTED_MEDIA_TYPE", message: "تصویر بندانگشتی نامعتبر است." };
      }
      const savedThumb = mediaStore.saveBase64Media({
        fileName: `thumb_${fileName || "profile_photo.jpg"}`,
        mimeType: cleanThumbMime,
        base64Data: thumbBase64Data,
        folder: "profile_thumbs",
        visibility: "profile_photo",
        scopeId: owner.ownerId,
        ownerUserId: owner.ownerId,
      });
      if (!savedThumb.ok) {
        mediaStore.deleteMediaById(savedFull.data.id);
        return savedThumb;
      }
      savedThumbData = savedThumb.data;
    }

    if (prev.mediaId) mediaStore.deleteMediaById(prev.mediaId);
    if (prev.thumbMediaId) mediaStore.deleteMediaById(prev.thumbMediaId);

    const nowIso = new Date(this.nowFn()).toISOString();
    const updatedPhoto = {
      ...prev,
      imageUrl: savedFull.data.url,
      thumbnailUrl: savedThumbData.url,
      mediaId: savedFull.data.id,
      thumbMediaId: savedThumbData.id === savedFull.data.id ? "" : savedThumbData.id,
      mimeType: savedFull.data.mimeType,
      width: Math.max(0, Number(width) || 0),
      height: Math.max(0, Number(height) || 0),
      sizeBytes: savedFull.data.sizeBytes,
      thumbSizeBytes: savedThumbData.sizeBytes,
      updatedAt: nowIso,
    };
    photos[idx] = updatedPhoto;
    rec.profilePhotos = photos;
    const primary = photos.find((p) => p.isPrimary) || photos[0];
    rec.avatarUrl = primary?.imageUrl || "";
    rec.profileMeta = sanitizePublicProfileMeta({ ...(rec.profileMeta || {}), avatarUrl: rec.avatarUrl });
    rec.updatedAt = nowIso;
    this.registerMediaRecord({
      mediaData: savedFull.data,
      uploaderUserId: owner.ownerId,
      uploaderPublicUsername: rec.publicUsername || rec.username || "",
      visibility: "profile_photo",
      scopeId: owner.ownerId,
    });
    if (savedThumbData?.id && savedThumbData.id !== savedFull.data.id) {
      this.registerMediaRecord({
        mediaData: savedThumbData,
        uploaderUserId: owner.ownerId,
        uploaderPublicUsername: rec.publicUsername || rec.username || "",
        visibility: "profile_photo",
        scopeId: owner.ownerId,
      });
    }
    this._persist();
    return {
      ok: true,
      status: 200,
      data: {
        photo: updatedPhoto,
        photos,
        avatarUrl: rec.avatarUrl,
      },
    };
  }

  setPrimaryProfilePhoto({ token, photoId }) {
    const auth = this.verifyToken(token);
    if (!auth.ok) return auth;
    const owner = this._resolvePhotoOwner(auth, "me");
    if (!owner.ok) return owner;
    const rec = owner.record;
    const photos = Array.isArray(rec.profilePhotos) ? [...rec.profilePhotos] : [];
    const target = photos.find((p) => p.id === photoId);
    if (!target) {
      return { ok: false, status: 404, code: "PHOTO_NOT_FOUND", message: "تصویر مورد نظر یافت نشد." };
    }
    const nowIso = new Date(this.nowFn()).toISOString();
    const updatedPhotos = photos.map((p) => ({
      ...p,
      isPrimary: p.id === photoId,
      updatedAt: p.id === photoId ? nowIso : p.updatedAt,
    }));
    const updatedTarget = updatedPhotos.find((p) => p.id === photoId);
    rec.profilePhotos = updatedPhotos;
    rec.avatarUrl = updatedTarget.imageUrl;
    rec.profileMeta = sanitizePublicProfileMeta({ ...(rec.profileMeta || {}), avatarUrl: rec.avatarUrl });
    rec.updatedAt = nowIso;
    this._persist();
    return {
      ok: true,
      status: 200,
      data: {
        photo: updatedTarget,
        photos: updatedPhotos,
        avatarUrl: rec.avatarUrl,
      },
    };
  }

  deleteProfilePhoto({ token, photoId, mediaStore = null }) {
    const auth = this.verifyToken(token);
    if (!auth.ok) return auth;
    const owner = this._resolvePhotoOwner(auth, "me");
    if (!owner.ok) return owner;
    const rec = owner.record;
    const photos = Array.isArray(rec.profilePhotos) ? [...rec.profilePhotos] : [];
    const target = photos.find((p) => p.id === photoId);
    if (!target) {
      return { ok: false, status: 404, code: "PHOTO_NOT_FOUND", message: "تصویر مورد نظر یافت نشد." };
    }
    if (mediaStore) {
      if (target.mediaId) mediaStore.deleteMediaById(target.mediaId);
      if (target.thumbMediaId) mediaStore.deleteMediaById(target.thumbMediaId);
    }
    const remaining = photos
      .filter((p) => p.id !== photoId)
      .map((p, idx) => ({ ...p, sortOrder: idx }));
    if (target.isPrimary && remaining.length > 0 && !remaining.some((p) => p.isPrimary)) {
      remaining[0].isPrimary = true;
    }
    const primary = remaining.find((p) => p.isPrimary) || remaining[0] || null;
    const nowIso = new Date(this.nowFn()).toISOString();
    rec.profilePhotos = remaining;
    rec.avatarUrl = primary?.imageUrl || "";
    const nextMeta = sanitizePublicProfileMeta(rec.profileMeta || {});
    if (rec.avatarUrl) nextMeta.avatarUrl = rec.avatarUrl;
    else delete nextMeta.avatarUrl;
    rec.profileMeta = nextMeta;
    rec.updatedAt = nowIso;
    this._persist();
    return {
      ok: true,
      status: 200,
      data: {
        deletedId: photoId,
        photos: remaining,
        avatarUrl: rec.avatarUrl,
      },
    };
  }

  createAdmin({
    token,
    username,
    password,
    role = "Content Manager",
    permissions = ["PAGES"],
    managedOrganizationId = "",
    displayTitle = "",
    firstName = "",
    lastName = "",
    phone = "",
    membershipCategory = "",
    userLevel = "",
    membershipStatus = "ACTIVE",
    accountStatus = "",
    notes = "",
  }) {
    const auth = this.requireActiveAdmin(token, { requiredRoles: ["Owner", "Admin"], requiredPermission: "USERS" });
    if (!auth.ok) return auth;
    const actor = this._getActorHierarchy(auth);

    const rawRole = String(role || "Content Manager").trim();
    if (!ADMIN_ROLES.includes(rawRole)) {
      return { ok: false, status: 400, code: "INVALID_ROLE", message: "نقش انتخاب‌شده معتبر نیست." };
    }
    if (rawRole === "Owner") {
      this._recordUnauthorizedAdminAttempt(auth, {
        actionName: "CREATE_OWNER_ADMIN",
        targetId: String(username || "").trim().toLowerCase(),
        reason: "تلاش برای ایجاد حساب Owner جدید",
      });
      return {
        ok: false,
        status: 403,
        code: "PRIMARY_OWNER_CREATION_FORBIDDEN",
        message: "ایجاد حساب جدید با سطح Owner مجاز نیست.",
      };
    }

    const targetRole = rawRole;
    const targetRank = getAdminRoleRank(targetRole, false);
    if (targetRank >= actor.rank) {
      this._recordUnauthorizedAdminAttempt(auth, {
        actionName: "CREATE_HIGHER_OR_PEER_ADMIN",
        targetId: String(username || "").trim().toLowerCase(),
        reason: `تلاش برای ایجاد مدیر با نقش ${targetRole}`,
      });
      return {
        ok: false,
        status: 403,
        code: "ROLE_ESCALATION_FORBIDDEN",
        message: "امکان ایجاد مدیر هم‌سطح یا بالاتر از سطح دسترسی خودتان وجود ندارد.",
      };
    }

    const normalized = String(username || "").trim().toLowerCase();
    if (!normalized || !/^[a-z0-9_.-]{3,32}$/.test(normalized)) {
      return { ok: false, status: 400, code: "INVALID_USERNAME", message: "نام کاربری معتبر وارد کنید (۳ تا ۳۲ کاراکتر لاتین)." };
    }
    if (normalized === PRIMARY_OWNER_IDENTITY.username || (this.state.admins[normalized] && !this.state.admins[normalized].isDeleted)) {
      return { ok: false, status: 409, code: "ADMIN_EXISTS", message: "این نام کاربری قبلاً ثبت شده یا رزرو است." };
    }
    if (typeof password !== "string" || password.length < 12) {
      return { ok: false, status: 400, code: "WEAK_PASSWORD", message: "رمز مدیر جدید باید حداقل ۱۲ کاراکتر باشد." };
    }

    const perms = Array.isArray(permissions) && permissions.length > 0
      ? permissions
      : defaultPermissionsForAdminRole(targetRole);

    const cleanFirst = String(firstName || "").trim().slice(0, 80);
    const cleanLast = String(lastName || "").trim().slice(0, 80);
    const cleanDisplay = String(displayTitle || "").trim().slice(0, 120) || [cleanFirst, cleanLast].filter(Boolean).join(" ").trim();
    const cleanPhone = String(phone || "").trim().slice(0, 24);
    if (cleanPhone && normalizePhone(cleanPhone) === PRIMARY_OWNER_IDENTITY.phone) {
      return {
        ok: false,
        status: 403,
        code: "RESERVED_PRIMARY_OWNER_PHONE",
        message: "شماره تماس مالک اصلی سیستم قابل اختصاص به سایر مدیران نیست.",
      };
    }
    const cleanCategory = String(membershipCategory || "").trim().slice(0, 80);
    const cleanLevel = String(userLevel || targetRole).trim().slice(0, 60);
    const resolvedAcctStatus = normalizeAdminAccountStatus(accountStatus || membershipStatus || "ACTIVE", false);
    const isRevokedInitial = resolvedAcctStatus === "INACTIVE";
    const cleanStatus = resolvedAcctStatus;
    const cleanNotes = String(notes || "").trim().slice(0, 500);
    const nowIso = new Date(this.nowFn()).toISOString();

    this.state.admins[normalized] = {
      id: `admin_${normalized}`,
      username: normalized,
      publicUsername: this._generateDefaultPublicUsername(normalized, normalized, `admin:${normalized}`, true),
      role: targetRole,
      isPrimaryOwner: false,
      permissions: perms,
      managedOrganizationId: String(managedOrganizationId || "").trim().slice(0, 128),
      displayTitle: cleanDisplay,
      firstName: cleanFirst,
      lastName: cleanLast,
      phone: cleanPhone,
      membershipCategory: cleanCategory,
      userLevel: cleanLevel,
      membershipStatus: cleanStatus,
      accountStatus: resolvedAcctStatus,
      notes: cleanNotes,
      isRevoked: isRevokedInitial,
      revokedAt: isRevokedInitial ? nowIso : "",
      suspendedAt: resolvedAcctStatus === "SUSPENDED" ? nowIso : "",
      suspendedReason: "",
      mustChangePassword: true,
      initialPasswordInvalidated: true,
      initialPasswordDigest: null,
      passwordHash: hashPassword(password),
      tokenVersion: 1,
      createdAt: nowIso,
      updatedAt: nowIso,
    };
    this._recordAuditLog({
      actorId: actor.actorId,
      actorUsername: auth.admin.username,
      actorRole: auth.admin.role,
      action: "ADMIN_CREATE",
      targetType: "ADMIN",
      targetId: normalized,
      summary: `ایجاد مدیر ${normalized} با نقش ${targetRole} و دسترسی‌های [${perms.join(", ")}]`,
      metadata: { role: targetRole, accountStatus: resolvedAcctStatus, permissions: perms },
    });
    this._persist();
    const targetInfo = this._findAdminTarget(normalized);
    return {
      ok: true,
      status: 201,
      data: this._formatAdminEntryForResponse(targetInfo, actor),
    };
  }

  updateAdminRole({
    token,
    targetUsername,
    newUsername,
    newRole,
    permissions,
    isRevoked,
    accountStatus,
    suspendedReason,
    password,
    confirmPassword,
    requirePasswordChange = true,
    managedOrganizationId,
    displayTitle,
    firstName,
    lastName,
    phone,
    membershipCategory,
    userLevel,
    membershipStatus,
    notes,
  }) {
    const auth = this.requireActiveAdmin(token, { requiredRoles: ["Owner", "Admin"], requiredPermission: "USERS" });
    if (!auth.ok) return auth;
    const targetInfo = this._findAdminTarget(targetUsername);
    if (!targetInfo) {
      return { ok: false, status: 404, code: "ADMIN_NOT_FOUND", message: "مدیر مورد نظر یافت نشد." };
    }

    const authz = this._authorizeAdminTargetAction({
      auth,
      targetInfo,
      actionName: "ADMIN_UPDATE",
      requestedNewRole: newRole !== undefined ? newRole : null,
    });
    if (!authz.ok) return authz;
    const actor = authz.actor;

    const record = targetInfo.record;
    const isAdminSource = targetInfo.source === "ADMIN_ACCOUNT";
    let currentKey = targetInfo.username;
    const currentStorageKey = targetInfo.storageKey || currentKey;
    const resolvedRole = newRole || record.role;
    if (!ADMIN_ROLES.includes(resolvedRole)) {
      return { ok: false, status: 400, code: "INVALID_ROLE", message: "نقش انتخاب‌شده معتبر نیست." };
    }

    // Optional username change (supported for ADMIN_ACCOUNT entries)
    let usernameChanged = false;
    let oldUsername = currentKey;
    if (typeof newUsername === "string" && newUsername.trim().length > 0) {
      const cleanNew = newUsername.trim().toLowerCase();
      if (cleanNew !== currentKey) {
        if (!isAdminSource) {
          return {
            ok: false,
            status: 400,
            code: "USERNAME_CHANGE_UNSUPPORTED",
            message: "تغییر نام کاربری فقط برای حساب‌های مدیریتی اختصاصی پشتیبانی می‌شود.",
          };
        }
        if (!/^[a-z0-9_.-]{3,32}$/.test(cleanNew)) {
          return { ok: false, status: 400, code: "INVALID_USERNAME", message: "نام کاربری جدید باید ۳ تا ۳۲ کاراکتر لاتین معتبر باشد." };
        }
        if (cleanNew === PRIMARY_OWNER_IDENTITY.username || (this.state.admins[cleanNew] && !this.state.admins[cleanNew].isDeleted)) {
          return { ok: false, status: 409, code: "ADMIN_EXISTS", message: "نام کاربری جدید قبلاً استفاده شده یا رزرو است." };
        }
        delete this.state.admins[currentStorageKey];
        if (currentKey && currentKey !== currentStorageKey) {
          delete this.state.admins[currentKey];
        }
        record.username = cleanNew;
        this.state.admins[cleanNew] = record;
        const oldActorId = `admin:${currentKey}`;
        const newActorId = `admin:${cleanNew}`;
        for (const t of (this.state.pushTokens || [])) {
          if (t && t.actorId === oldActorId) t.actorId = newActorId;
        }
        record.tokenVersion = (record.tokenVersion || 1) + 1;
        currentKey = cleanNew;
        usernameChanged = true;
      }
    }

    // Optional password reset inside edit flow
    let passwordChanged = false;
    if (typeof password === "string" && password.length > 0) {
      if (password.length < 12) {
        return { ok: false, status: 400, code: "WEAK_PASSWORD", message: "رمز عبور جدید باید حداقل ۱۲ کاراکتر داشته باشد." };
      }
      if (confirmPassword !== undefined && password !== confirmPassword) {
        return { ok: false, status: 400, code: "PASSWORD_MISMATCH", message: "رمز جدید و تکرار آن مطابقت ندارند." };
      }
      record.passwordHash = hashPassword(password);
      record.initialPasswordInvalidated = true;
      record.mustChangePassword = Boolean(requirePasswordChange);
      record.tokenVersion = (record.tokenVersion || 1) + 1;
      passwordChanged = true;
    }

    record.role = resolvedRole;
    if (Array.isArray(permissions)) {
      record.permissions = resolvedRole === "Owner" ? ["ALL"] : permissions;
    }
    if (typeof managedOrganizationId === "string") {
      record.managedOrganizationId = managedOrganizationId.trim().slice(0, 128);
    }
    if (typeof displayTitle === "string") {
      record.displayTitle = displayTitle.trim().slice(0, 120);
    }
    if (typeof firstName === "string") record.firstName = firstName.trim().slice(0, 80);
    if (typeof lastName === "string") record.lastName = lastName.trim().slice(0, 80);
    if (typeof phone === "string" && isAdminSource) {
      const nextPhone = phone.trim().slice(0, 24);
      if (nextPhone && normalizePhone(nextPhone) === PRIMARY_OWNER_IDENTITY.phone && !targetInfo.isPrimaryOwner) {
        return {
          ok: false,
          status: 403,
          code: "RESERVED_PRIMARY_OWNER_PHONE",
          message: "شماره تماس مالک اصلی سیستم قابل اختصاص به سایر مدیران نیست.",
        };
      }
      record.phone = nextPhone;
    }
    if (typeof membershipCategory === "string") record.membershipCategory = membershipCategory.trim().slice(0, 80);
    if (typeof userLevel === "string") record.userLevel = userLevel.trim().slice(0, 60);
    if (typeof membershipStatus === "string") record.membershipStatus = membershipStatus.trim().slice(0, 40);
    if (typeof notes === "string") record.notes = notes.trim().slice(0, 500);
    if (!isAdminSource && (typeof firstName === "string" || typeof lastName === "string")) {
      const combined = [record.firstName, record.lastName].filter(Boolean).join(" ").trim();
      if (combined) record.fullName = combined;
    }

    const nowIso = new Date(this.nowFn()).toISOString();
    if (typeof accountStatus === "string" && accountStatus.trim().length > 0) {
      const normStatus = normalizeAdminAccountStatus(accountStatus, false);
      record.accountStatus = normStatus;
      record.membershipStatus = normStatus;
      if (normStatus === "SUSPENDED") {
        record.isRevoked = false;
        record.suspendedAt = nowIso;
        if (typeof suspendedReason === "string") {
          record.suspendedReason = suspendedReason.trim().slice(0, 240);
        }
        record.tokenVersion = (record.tokenVersion || 1) + 1;
      } else if (normStatus === "INACTIVE") {
        record.isRevoked = true;
        record.revokedAt = nowIso;
        record.tokenVersion = (record.tokenVersion || 1) + 1;
      } else {
        record.isRevoked = false;
        record.revokedAt = "";
        record.suspendedAt = "";
        record.suspendedReason = "";
      }
    } else if (typeof isRevoked === "boolean") {
      record.isRevoked = isRevoked;
      record.revokedAt = isRevoked ? nowIso : "";
      record.accountStatus = isRevoked ? "INACTIVE" : "ACTIVE";
      record.membershipStatus = isRevoked ? "INACTIVE" : "ACTIVE";
      if (!isRevoked) {
        record.suspendedAt = "";
        record.suspendedReason = "";
      } else {
        record.tokenVersion = (record.tokenVersion || 1) + 1;
      }
    }

    record.updatedAt = nowIso;
    const actionLabel =
      record.accountStatus === "SUSPENDED"
        ? "ADMIN_SUSPEND"
        : (isRevoked === true || record.accountStatus === "INACTIVE"
          ? "ADMIN_REVOKE"
          : (isRevoked === false ? "ADMIN_RESTORE" : "ADMIN_UPDATE"));

    this._recordAuditLog({
      actorId: actor.actorId,
      actorUsername: auth.admin.username,
      actorRole: auth.admin.role,
      action: actionLabel,
      targetType: "ADMIN",
      targetId: currentKey,
      summary: `به‌روزرسانی ${currentKey}: نقش=${record.role}، وضعیت=${record.accountStatus || "ACTIVE"}، لغو=${Boolean(record.isRevoked)}`,
      metadata: {
        role: record.role,
        accountStatus: record.accountStatus || "ACTIVE",
        isRevoked: Boolean(record.isRevoked),
        usernameChanged,
        ...(usernameChanged ? { oldUsername, newUsername: currentKey } : {}),
        passwordReset: passwordChanged,
      },
    });

    const accessBlocked = Boolean(record.isRevoked) || record.accountStatus === "SUSPENDED" || record.accountStatus === "INACTIVE";
    if (accessBlocked) {
      const revokedIds = new Set([`admin:${oldUsername}`, oldUsername, `admin:${currentKey}`, currentKey].filter(Boolean));
      if (targetInfo.linkedUser?.userId) revokedIds.add(targetInfo.linkedUser.userId);
      this._revokeTeamForumIdentities(revokedIds, auth.admin.username, "وضعیت حساب مدیریتی غیرفعال یا تعلیق شد.");
    }
    this._persist();

    if (accessBlocked || usernameChanged || passwordChanged) {
      const actorTargets = new Set([`admin:${oldUsername}`, oldUsername, `admin:${currentKey}`, currentKey]);
      if (targetInfo.linkedUser?.userId) actorTargets.add(targetInfo.linkedUser.userId);
      for (const actorTarget of actorTargets) {
        this._emitChatEvent({
          type: "ACCESS_REVOKED",
          roomId: "room_mok_team_forum",
          targetActorId: actorTarget,
          reason: record.accountStatus === "SUSPENDED"
            ? "حساب مدیریتی شما موقتاً تعلیق شد."
            : (passwordChanged || usernameChanged ? "اطلاعات امنیتی حساب شما تغییر کرد. لطفاً مجدداً وارد شوید." : "دسترسی مدیریتی شما لغو شد."),
        });
      }
    }
    const updatedInfo = this._findAdminTarget(currentKey);
    return {
      ok: true,
      status: 200,
      data: this._formatAdminEntryForResponse(updatedInfo, actor),
    };
  }

  resetAdminPassword({
    token,
    targetUsername,
    newPassword,
    confirmPassword,
    requirePasswordChange = true,
  }) {
    const auth = this.requireActiveAdmin(token, { requiredRoles: ["Owner", "Admin"], requiredPermission: "USERS" });
    if (!auth.ok) return auth;
    const targetInfo = this._findAdminTarget(targetUsername);
    if (!targetInfo) {
      return { ok: false, status: 404, code: "ADMIN_NOT_FOUND", message: "مدیر مورد نظر یافت نشد." };
    }

    const authz = this._authorizeAdminTargetAction({
      auth,
      targetInfo,
      actionName: "ADMIN_PASSWORD_RESET",
    });
    if (!authz.ok) return authz;
    const actor = authz.actor;

    if (typeof newPassword !== "string" || newPassword.length < 12) {
      return {
        ok: false,
        status: 400,
        code: "WEAK_PASSWORD",
        message: "رمز عبور جدید مدیر باید حداقل ۱۲ کاراکتر باشد.",
      };
    }
    if (confirmPassword !== undefined && newPassword !== confirmPassword) {
      return {
        ok: false,
        status: 400,
        code: "PASSWORD_MISMATCH",
        message: "رمز جدید و تکرار آن مطابقت ندارند.",
      };
    }

    const record = targetInfo.record;
    const nowIso = new Date(this.nowFn()).toISOString();
    record.passwordHash = hashPassword(newPassword);
    record.initialPasswordInvalidated = true;
    record.initialPasswordDigest = null;
    if (targetInfo.source === "ADMIN_ACCOUNT") {
      record.mustChangePassword = Boolean(requirePasswordChange);
    }
    record.tokenVersion = (record.tokenVersion || 1) + 1;
    record.updatedAt = nowIso;

    this._recordAuditLog({
      actorId: actor.actorId,
      actorUsername: auth.admin.username,
      actorRole: auth.admin.role,
      action: "ADMIN_PASSWORD_RESET",
      targetType: "ADMIN",
      targetId: targetInfo.username,
      summary: `بازنشانی رمز عبور مدیر ${targetInfo.username} و ابطال نشست‌های فعال`,
      metadata: { sessionsInvalidated: true, requirePasswordChange: Boolean(requirePasswordChange) },
    });
    this._persist();

    const actorTargets = new Set([`admin:${targetInfo.username}`, targetInfo.username]);
    if (targetInfo.linkedUser?.userId) actorTargets.add(targetInfo.linkedUser.userId);
    for (const actorTarget of actorTargets) {
      this._emitChatEvent({
        type: "ACCESS_REVOKED",
        roomId: "room_mok_team_forum",
        targetActorId: actorTarget,
        reason: "رمز عبور حساب شما توسط مدیر ارشد بازنشانی شد. لطفاً با رمز جدید وارد شوید.",
      });
    }

    return {
      ok: true,
      status: 200,
      data: {
        username: targetInfo.username,
        sessionsInvalidated: true,
        mustChangePassword: targetInfo.source === "ADMIN_ACCOUNT" ? Boolean(record.mustChangePassword) : false,
        message: "رمز عبور با موفقیت تغییر یافت و تمام نشست‌های قبلی باطل شدند.",
      },
    };
  }

  setAdminAccountStatus({
    token,
    targetUsername,
    action,
    reason = "",
  }) {
    const auth = this.requireActiveAdmin(token, { requiredRoles: ["Owner", "Admin"], requiredPermission: "USERS" });
    if (!auth.ok) return auth;
    const targetInfo = this._findAdminTarget(targetUsername);
    if (!targetInfo) {
      return { ok: false, status: 404, code: "ADMIN_NOT_FOUND", message: "مدیر مورد نظر یافت نشد." };
    }

    const cleanAction = String(action || "").trim().toUpperCase();
    const allowedActions = ["ACTIVATE", "DEACTIVATE", "SUSPEND", "RESTORE", "REVOKE_ROLE"];
    if (!allowedActions.includes(cleanAction)) {
      return {
        ok: false,
        status: 400,
        code: "INVALID_STATUS_ACTION",
        message: "عملیات وضعیت انتخاب‌شده معتبر نیست.",
      };
    }

    const authz = this._authorizeAdminTargetAction({
      auth,
      targetInfo,
      actionName: `ADMIN_${cleanAction}`,
    });
    if (!authz.ok) return authz;
    const actor = authz.actor;

    const record = targetInfo.record;
    const nowIso = new Date(this.nowFn()).toISOString();
    const cleanReason = String(reason || "").trim().slice(0, 240);
    let auditAction = "ADMIN_UPDATE";
    let shouldInvalidate = false;

    if (cleanAction === "SUSPEND") {
      record.accountStatus = "SUSPENDED";
      record.membershipStatus = "SUSPENDED";
      record.isRevoked = false;
      record.suspendedAt = nowIso;
      record.suspendedReason = cleanReason;
      record.tokenVersion = (record.tokenVersion || 1) + 1;
      auditAction = "ADMIN_SUSPEND";
      shouldInvalidate = true;
    } else if (cleanAction === "DEACTIVATE") {
      record.accountStatus = "INACTIVE";
      record.membershipStatus = "INACTIVE";
      record.isRevoked = true;
      record.revokedAt = nowIso;
      record.tokenVersion = (record.tokenVersion || 1) + 1;
      auditAction = "ADMIN_DEACTIVATE";
      shouldInvalidate = true;
    } else if (cleanAction === "REVOKE_ROLE") {
      auditAction = "ADMIN_ROLE_REVOKE";
      shouldInvalidate = true;
      if (targetInfo.source === "USER_ROLE") {
        record.role = "USER";
        record.permissions = [];
        record.managedOrganizationId = "";
        record.accountStatus = "ACTIVE";
        record.isRevoked = false;
        record.tokenVersion = (record.tokenVersion || 1) + 1;
      } else {
        record.isRevoked = true;
        record.revokedAt = nowIso;
        record.accountStatus = "INACTIVE";
        record.membershipStatus = "INACTIVE";
        record.permissions = [];
        record.tokenVersion = (record.tokenVersion || 1) + 1;
        if (targetInfo.linkedUser && !this._isPrimaryOwnerUserEntry(targetInfo.linkedUser)) {
          if (["Owner", "Admin", "ORG_MANAGER", "Content Manager", "Org Manager"].includes(targetInfo.linkedUser.role)) {
            targetInfo.linkedUser.role = "USER";
            targetInfo.linkedUser.permissions = [];
            targetInfo.linkedUser.managedOrganizationId = "";
            targetInfo.linkedUser.tokenVersion = (targetInfo.linkedUser.tokenVersion || 1) + 1;
          }
        }
      }
    } else {
      // ACTIVATE / RESTORE
      record.accountStatus = "ACTIVE";
      record.membershipStatus = "ACTIVE";
      record.isRevoked = false;
      record.revokedAt = "";
      record.suspendedAt = "";
      record.suspendedReason = "";
      auditAction = cleanAction === "ACTIVATE" ? "ADMIN_ACTIVATE" : "ADMIN_RESTORE";
    }
    record.updatedAt = nowIso;

    if (shouldInvalidate) {
      const revokedIds = new Set([`admin:${targetInfo.username}`, targetInfo.username].filter(Boolean));
      if (targetInfo.linkedUser?.userId) revokedIds.add(targetInfo.linkedUser.userId);
      this._revokeTeamForumIdentities(revokedIds, auth.admin.username, cleanReason || "سمت یا دسترسی مدیریتی لغو شد.");
    }

    this._recordAuditLog({
      actorId: actor.actorId,
      actorUsername: auth.admin.username,
      actorRole: auth.admin.role,
      action: auditAction,
      targetType: "ADMIN",
      targetId: targetInfo.username,
      summary: `تغییر وضعیت مدیر ${targetInfo.username}: ${cleanAction}${cleanReason ? ` (${cleanReason})` : ""}`,
      metadata: { statusAction: cleanAction, accountStatus: record.accountStatus, reason: cleanReason },
    });
    this._persist();

    if (shouldInvalidate) {
      const actorTargets = new Set([`admin:${targetInfo.username}`, targetInfo.username]);
      if (targetInfo.linkedUser?.userId) actorTargets.add(targetInfo.linkedUser.userId);
      for (const actorTarget of actorTargets) {
        this._emitChatEvent({
          type: "ACCESS_REVOKED",
          roomId: "room_mok_team_forum",
          targetActorId: actorTarget,
          reason: cleanAction === "SUSPEND"
            ? "حساب مدیریتی شما موقتاً تعلیق شد."
            : "سمت یا دسترسی مدیریتی شما لغو شد.",
        });
      }
    }

    const refreshed = this._findAdminTarget(targetInfo.username);
    return {
      ok: true,
      status: 200,
      data: refreshed
        ? this._formatAdminEntryForResponse(refreshed, actor)
        : {
          username: targetInfo.username,
          role: record.role,
          accountStatus: record.accountStatus,
          isRevoked: Boolean(record.isRevoked),
        },
    };
  }

  updateOwnAdminProfile({
    token,
    displayTitle,
    firstName,
    lastName,
    phone,
    membershipCategory,
  }) {
    const auth = this.requireActiveAdmin(token);
    if (!auth.ok) return auth;
    const username = auth.admin.username;
    const record = this.state.admins[username] || this._findUser(username);
    if (!record) {
      return { ok: false, status: 404, code: "NOT_FOUND", message: "پروفایل مدیر یافت نشد." };
    }
    let validatedNextPhone = null;
    if (typeof phone === "string" && this.state.admins[username]) {
      const nextPhone = phone.trim().slice(0, 24);
      if (nextPhone && normalizePhone(nextPhone) === PRIMARY_OWNER_IDENTITY.phone && !this._isPrimaryOwnerAdminEntry(record)) {
        return {
          ok: false,
          status: 403,
          code: "RESERVED_PRIMARY_OWNER_PHONE",
          message: "شماره تماس مالک اصلی سیستم قابل ثبت برای سایر مدیران نیست.",
        };
      }
      validatedNextPhone = nextPhone;
    }
    if (typeof firstName === "string") record.firstName = firstName.trim().slice(0, 80);
    if (typeof lastName === "string") record.lastName = lastName.trim().slice(0, 80);
    if (typeof displayTitle === "string") record.displayTitle = displayTitle.trim().slice(0, 120);
    if (validatedNextPhone !== null) record.phone = validatedNextPhone;
    if (typeof membershipCategory === "string") record.membershipCategory = membershipCategory.trim().slice(0, 80);
    if (!this.state.admins[username] && (record.firstName || record.lastName)) {
      record.fullName = [record.firstName, record.lastName].filter(Boolean).join(" ").trim();
    }
    record.updatedAt = new Date(this.nowFn()).toISOString();
    this._recordAuditLog({
      actorId: record.id || `admin:${username}`,
      actorUsername: username,
      actorRole: auth.admin.role,
      action: "ADMIN_SELF_PROFILE_UPDATE",
      targetType: "ADMIN",
      targetId: username,
      summary: `ویرایش اطلاعات پروفایل توسط مدیر ${username}`,
    });
    this._persist();
    return {
      ok: true,
      status: 200,
      data: {
        username,
        role: auth.admin.role,
        displayTitle: record.displayTitle || record.fullName || "",
        firstName: record.firstName || "",
        lastName: record.lastName || "",
        phone: record.phone || "",
        membershipCategory: record.membershipCategory || "",
      },
    };
  }

  _executeAdminRemoval({
    targetInfo,
    actorId,
    actorUsername,
    actorRole,
    mode = "REMOVE",
    preserveUserAccount = true,
    reason = "",
    persist = true,
  }) {
    if (!targetInfo || targetInfo.isPrimaryOwner) {
      return {
        ok: false,
        status: 403,
        code: "PRIMARY_OWNER_PROTECTED",
        message: "مالک اصلی سیستم قابل حذف نیست.",
      };
    }

    const cleanMode = String(mode || "REMOVE").trim().toUpperCase();
    const shouldDeleteFullAccount = cleanMode === "DELETE_ACCOUNT" || preserveUserAccount === false;
    const deps = this._collectAdminDependencies(targetInfo);
    const adminEntry = targetInfo.adminEntry;
    const linkedUser =
      targetInfo.linkedUser && !this._isPrimaryOwnerUserEntry(targetInfo.linkedUser)
        ? targetInfo.linkedUser
        : null;
    const nowIso = new Date(this.nowFn()).toISOString();
    const targetRecordId = targetInfo.record?.id || targetInfo.record?.userId || targetInfo.username;
    const previousRole = String(targetInfo.record?.role || "");
    const rawTargetPhone = String(targetInfo.record?.phone || "").trim();
    const safeTargetPhone =
      rawTargetPhone && normalizePhone(rawTargetPhone) !== PRIMARY_OWNER_IDENTITY.phone ? rawTargetPhone : "";

    let preservedUser = false;
    let softDeleted = false;
    let hardDeleted = false;

    if (adminEntry) {
      adminEntry.tokenVersion = (adminEntry.tokenVersion || 1) + 1;
      for (const [k, candidate] of Object.entries(this.state.admins || {})) {
        if (!candidate || this._isPrimaryOwnerAdminEntry(candidate)) continue;
        if (
          candidate === adminEntry ||
          k === targetInfo.storageKey ||
          (adminEntry.id && candidate.id === adminEntry.id)
        ) {
          delete this.state.admins[k];
        }
      }
      if (shouldDeleteFullAccount) {
        if (deps.hasBlockingDependencies) {
          adminEntry.previousRole = previousRole;
          adminEntry.role = "USER";
          adminEntry.isPrimaryOwner = false;
          adminEntry.isDeleted = true;
          adminEntry.deletedAt = nowIso;
          adminEntry.deletedBy = actorId;
          adminEntry.accountStatus = "INACTIVE";
          adminEntry.membershipStatus = "INACTIVE";
          adminEntry.isRevoked = true;
          adminEntry.revokedAt = nowIso;
          adminEntry.permissions = [];
          adminEntry.managedOrganizationId = "";
          adminEntry.passwordHash = "";
          adminEntry.initialPasswordDigest = null;
          adminEntry.updatedAt = nowIso;
          this.state.deletedAdmins = this.state.deletedAdmins || {};
          const archiveKey = adminEntry.id || targetInfo.storageKey || targetInfo.username;
          this.state.deletedAdmins[archiveKey] = adminEntry;
          softDeleted = true;
        } else {
          hardDeleted = true;
        }
      }
    }

    if (linkedUser) {
      if (shouldDeleteFullAccount) {
        if (deps.hasBlockingDependencies) {
          linkedUser.previousRole = String(linkedUser.role || previousRole);
          linkedUser.isPrimaryOwner = false;
          linkedUser.isDeleted = true;
          linkedUser.deletedAt = nowIso;
          linkedUser.deletedBy = actorId;
          linkedUser.accountStatus = "INACTIVE";
          linkedUser.isRevoked = true;
          linkedUser.revokedAt = nowIso;
          linkedUser.phoneVerified = false;
          linkedUser.role = "USER";
          linkedUser.permissions = [];
          linkedUser.managedOrganizationId = "";
          linkedUser.passwordHash = "";
          linkedUser.tokenVersion = (linkedUser.tokenVersion || 1) + 1;
          linkedUser.updatedAt = nowIso;
          softDeleted = true;
        } else {
          linkedUser.tokenVersion = (linkedUser.tokenVersion || 1) + 1;
          for (const [k, u] of Object.entries(this.state.users || {})) {
            if (!u || this._isPrimaryOwnerUserEntry(u)) continue;
            if (u === linkedUser || (linkedUser.userId && u.userId === linkedUser.userId)) {
              delete this.state.users[k];
            }
          }
          hardDeleted = true;
        }
      } else {
        if (["Owner", "Admin", "ORG_MANAGER", "Content Manager", "Org Manager"].includes(linkedUser.role)) {
          linkedUser.role = "USER";
        }
        linkedUser.isPrimaryOwner = false;
        linkedUser.permissions = [];
        linkedUser.managedOrganizationId = "";
        linkedUser.tokenVersion = (linkedUser.tokenVersion || 1) + 1;
        linkedUser.updatedAt = nowIso;
        preservedUser = true;
      }
    }

    // Revoke push tokens, forum access, and active realtime sessions strictly for the removed non-primary identity
    const primaryProtectedIds = new Set([
      PRIMARY_OWNER_IDENTITY.id,
      PRIMARY_OWNER_IDENTITY.username,
      `admin:${PRIMARY_OWNER_IDENTITY.username}`,
      PRIMARY_OWNER_IDENTITY.phone,
      `admin:${PRIMARY_OWNER_IDENTITY.phone}`,
    ]);
    const primaryPhoneUser = this.state.users?.[PRIMARY_OWNER_IDENTITY.phone];
    if (primaryPhoneUser && this._isPrimaryOwnerUserEntry(primaryPhoneUser) && primaryPhoneUser.userId) {
      primaryProtectedIds.add(primaryPhoneUser.userId);
    }

    const removedAdminActorId = `admin:${targetInfo.username}`;
    const revokedIdentitySet = new Set(
      [
        removedAdminActorId,
        targetInfo.username,
        targetRecordId,
        adminEntry?.id,
        safeTargetPhone,
        safeTargetPhone ? `admin:${safeTargetPhone.toLowerCase()}` : "",
        linkedUser?.userId,
        linkedUser?.phone,
        linkedUser?.phone ? `admin:${String(linkedUser.phone).toLowerCase()}` : "",
      ].filter((id) => Boolean(id) && !primaryProtectedIds.has(String(id)))
    );

    this.state.pushTokens = (this.state.pushTokens || []).filter(
      (t) => !revokedIdentitySet.has(t?.actorId) && !revokedIdentitySet.has(t?.userId)
    );
    this._revokeTeamForumIdentities(revokedIdentitySet, actorUsername, reason || "دسترسی مدیریتی برکنار شد.");

    const deleteAuditAction = softDeleted
      ? "ADMIN_DELETE_SOFT"
      : (hardDeleted ? "ADMIN_DELETE_HARD" : "ADMIN_REMOVE");

    this._recordAuditLog({
      actorId,
      actorUsername,
      actorRole,
      action: deleteAuditAction,
      targetType: "ADMIN",
      targetId: targetInfo.username,
      summary: softDeleted
        ? `حذف نرم حساب مدیر ${targetInfo.username} (${previousRole}) با حفظ ${deps.total} سابقه وابسته و ممیزی`
        : (hardDeleted
          ? `حذف کامل حساب مدیر ${targetInfo.username} (${previousRole}) (بدون وابستگی فعال)`
          : `برکناری و حذف دسترسی مدیر ${targetInfo.username}${preservedUser ? " (حساب کاربری عادی حفظ شد)" : ""}`),
      metadata: {
        mode: cleanMode,
        previousRole,
        targetRecordId,
        softDeleted,
        hardDeleted,
        preservedUserAccount: preservedUser,
        dependencyCount: deps.total,
        ...(reason ? { reason } : {}),
      },
    });
    if (persist) {
      this._persist();
    }

    for (const actorTarget of revokedIdentitySet) {
      this._emitChatEvent({
        type: "ACCESS_REVOKED",
        roomId: "room_mok_team_forum",
        targetActorId: actorTarget,
        reason: "دسترسی مدیریتی شما برکنار شد.",
      });
    }
    return {
      ok: true,
      status: 200,
      data: {
        removed: true,
        mode: cleanMode,
        id: targetRecordId,
        username: targetInfo.username,
        previousRole,
        removedAccount: {
          id: targetRecordId,
          username: targetInfo.username,
          phone: safeTargetPhone,
          linkedUserId: linkedUser?.userId || "",
        },
        preservedUserAccount: preservedUser,
        softDeleted,
        hardDeleted,
        dependencyCount: deps.total,
        message: softDeleted
          ? "حساب مدیر با حفظ سوابق تاریخی و ممیزی به‌صورت امن غیرفعال و حذف شد."
          : "مدیر با موفقیت برکنار و تمام نشست‌های مدیریتی او باطل شد.",
      },
    };
  }

  removeAdmin({ token, targetUsername, targetId = "", preserveUserAccount = true, mode = "REMOVE" }) {
    const auth = this.requireActiveAdmin(token, { requiredRoles: ["Owner", "Admin"], requiredPermission: "USERS" });
    if (!auth.ok) return auth;
    const rawIdentifier = String(targetId || targetUsername || "").trim();
    if (!rawIdentifier) {
      return { ok: false, status: 400, code: "INVALID_IDENTIFIER", message: "شناسه مدیر نامعتبر است." };
    }
    const targetInfo =
      (targetId ? this._findAdminTarget(targetId) : null) ||
      (targetUsername ? this._findAdminTarget(targetUsername) : null);
    if (!targetInfo) {
      return { ok: false, status: 404, code: "ADMIN_NOT_FOUND", message: "حساب مدیر مورد نظر یافت نشد یا قبلاً حذف شده است." };
    }

    const authz = this._authorizeAdminTargetAction({
      auth,
      targetInfo,
      actionName: "ADMIN_REMOVE",
    });
    if (!authz.ok) return authz;
    const actor = authz.actor;

    return this._executeAdminRemoval({
      targetInfo,
      actorId: actor.actorId,
      actorUsername: auth.admin.username,
      actorRole: auth.admin.role,
      mode,
      preserveUserAccount,
    });
  }

  purgeSecondaryOwners({
    dryRun = true,
    actorId = "system_migration",
    actorUsername = "system_migration",
    mode = "DELETE_ACCOUNT",
  } = {}) {
    const allTargets = this._collectAllAdminTargets({ includeUnverifiedOwnerUsers: true });
    const primaryTarget = allTargets.find((t) => t.isPrimaryOwner) || null;
    const secondaryTargets = allTargets.filter(
      (t) => !t.isPrimaryOwner && String(t.record?.role || "").trim() === "Owner" && !t.record?.isDeleted
    );
    const summarize = (t) => ({
      id: t.isPrimaryOwner ? PRIMARY_OWNER_IDENTITY.id : String(t.record?.id || t.record?.userId || t.username),
      username: t.username,
      source: t.source,
      role: t.record?.role || "",
      phone: normalizePhone(t.record?.phone || "") === PRIMARY_OWNER_IDENTITY.phone && !t.isPrimaryOwner
        ? "[COLLIDING_PRIMARY_PHONE_IGNORED]"
        : String(t.record?.phone || ""),
      isPrimaryOwner: t.isPrimaryOwner,
    });
    const primarySummary = primaryTarget ? summarize(primaryTarget) : null;
    const secondarySummaries = secondaryTargets.map(summarize);

    if (dryRun) {
      return {
        ok: true,
        dryRun: true,
        primaryOwner: primarySummary,
        secondaryOwnersFound: secondarySummaries,
        removed: [],
        remainingOwnersCount: (primarySummary ? 1 : 0) + secondarySummaries.length,
      };
    }

    const removed = [];
    for (const target of secondaryTargets) {
      const res = this._executeAdminRemoval({
        targetInfo: target,
        actorId,
        actorUsername,
        actorRole: "SYSTEM",
        mode,
        preserveUserAccount: String(mode || "").trim().toUpperCase() === "REMOVE",
        reason: "SECONDARY_OWNER_CLEANUP_MIGRATION",
        persist: false,
      });
      if (res.ok) {
        removed.push({
          id: res.data.id,
          username: res.data.username,
          source: target.source,
          softDeleted: res.data.softDeleted,
          hardDeleted: res.data.hardDeleted,
          preservedUserAccount: res.data.preservedUserAccount,
          dependencyCount: res.data.dependencyCount,
        });
      }
    }
    this._persist();

    const afterTargets = this._collectAllAdminTargets({ includeUnverifiedOwnerUsers: true });
    const remainingOwners = afterTargets.filter((t) => String(t.record?.role || "").trim() === "Owner" && !t.record?.isDeleted);
    const remainingPrimary = afterTargets.find((t) => t.isPrimaryOwner) || null;
    return {
      ok: true,
      dryRun: false,
      primaryOwner: primarySummary,
      secondaryOwnersFound: secondarySummaries,
      removed,
      remainingOwnersCount: remainingOwners.length,
      remainingPrimaryOwner: remainingPrimary ? summarize(remainingPrimary) : null,
    };
  }

  submitUserRequest({
    token = "",
    clientIp = "",
    userName = "",
    phone = "",
    requestType = "CONTACT",
    targetTitle = "",
    description = "",
    organizationId = "",
    participantRole = "",
    instrument = "",
    ambassadorId = "",
    ambassadorName = "",
    firstName = "",
    lastName = "",
    city = "",
    specialty = "",
    resumeText = "",
    attachments = [],
    liaisons = [],
    idempotencyKey = "",
    sourceModule = "",
    workshopId = "",
    confirmProfileOverwrite = false,
    applicantProfileSnapshot = null,
  }) {
    const nowMs = this.nowFn();
    const nowIso = new Date(nowMs).toISOString();
    const upperReqType = String(requestType || "CONTACT").trim().toUpperCase();
    const cleanToken = String(token || "").trim();
    const rawAuth = cleanToken ? this.verifyToken(cleanToken) : { ok: false, status: 401, code: "UNAUTHORIZED", message: "ورود به حساب کاربری الزامی است." };
    const isGuestAllowedType = PUBLIC_GUEST_REQUEST_TYPES.has(upperReqType);
    const hadInvalidTokenOnGuestForm = Boolean(cleanToken && !rawAuth.ok && isGuestAllowedType);
    const auth = rawAuth;

    if (!auth.ok && !isGuestAllowedType) {
      return auth;
    }

    const isNoWinnerContest = upperReqType === "NO_WINNER_CONTEST";
    const isGuest = isNoWinnerContest ? true : !auth.ok;
    const gatedPerformerEventKey = isNoWinnerContest
      ? ""
      : (normalizeGatedEventKey(upperReqType) || normalizeGatedEventKey(participantRole));
    if (gatedPerformerEventKey) {
      if (isGuest || !auth.ok) {
        return {
          ok: false,
          status: 401,
          code: "UNAUTHORIZED",
          message: "برای ثبت درخواست اجراکنندگی، ابتدا وارد حساب کاربری خود شوید.",
        };
      }
      if (auth.audience === "user" && auth.user?.userId) {
        const btmoGate = resolveUserBtmoMembershipGate(this.state, auth.user.userId, nowMs);
        if (!btmoGate.isApproved) {
          return buildBtmoLockedErrorForEvent(gatedPerformerEventKey, btmoGate);
        }
      }
    }
    const attachmentCheck = isNoWinnerContest ? { ok: true, attachments: [] } : sanitizeRequestAttachments(attachments);
    if (!attachmentCheck.ok) return attachmentCheck;
    const liaisonsCheck = isNoWinnerContest ? { ok: true, liaisons: [] } : sanitizeAmbassadorLiaisons(liaisons);
    if (!liaisonsCheck.ok) return liaisonsCheck;

    const cleanSpecialty = isNoWinnerContest ? "" : String(specialty || "").trim().slice(0, 240);
    const cleanResumeText = isNoWinnerContest ? "" : String(resumeText || "").trim().slice(0, 4000);
    const cleanAttachments = attachmentCheck.attachments;
    const cleanLiaisons = liaisonsCheck.liaisons;
    const cleanIdempotencyKey = String(idempotencyKey || "").trim().slice(0, 128);
    const resolvedSourceModule = isNoWinnerContest
      ? "NO_WINNER_CONTEST"
      : (String(sourceModule || "").trim().toUpperCase().slice(0, 48) || resolveRequestSourceModule(upperReqType));

    let actorObj = null;
    let actorId = "";
    let profileSync = null;
    let snapshot = null;
    let contact = null;

    if (isGuest) {
      const cleanFirst = String(firstName || "").trim();
      const cleanLast = String(lastName || "").trim();
      const combinedName = `${cleanFirst} ${cleanLast}`.trim() || (isNoWinnerContest ? "" : String(userName || "").trim());
      const normalizedGuestPhone = normalizePhone(phone);

      if (isNoWinnerContest) {
        if (cleanFirst.length < 2 || isFakeGuestName(cleanFirst)) {
          return { ok: false, status: 400, code: "INVALID_FIRST_NAME", message: "لطفاً نام واقعی خود را وارد کنید (حداقل ۲ کاراکتر)." };
        }
        if (cleanLast.length < 2 || isFakeGuestName(cleanLast)) {
          return { ok: false, status: 400, code: "INVALID_LAST_NAME", message: "لطفاً نام خانوادگی واقعی خود را وارد کنید (حداقل ۲ کاراکتر)." };
        }
        if (!normalizedGuestPhone) {
          return { ok: false, status: 400, code: "INVALID_PHONE", message: "لطفاً شماره تماس معتبر وارد کنید." };
        }
        if (!this._noWinnerRateMap) this._noWinnerRateMap = new Map();
        const nwWindowMs = 15 * 60 * 1000;
        const ipKey = `nw-ip:${String(clientIp || "unknown").slice(0, 64)}`;
        const phKey = `nw-ph:${normalizedGuestPhone}`;
        const ipHits = (this._noWinnerRateMap.get(ipKey) || []).filter((ts) => nowMs - ts < nwWindowMs);
        const phHits = (this._noWinnerRateMap.get(phKey) || []).filter((ts) => nowMs - ts < nwWindowMs);
        if (ipHits.length >= 10 || phHits.length >= 3) {
          return {
            ok: false,
            status: 429,
            code: "RATE_LIMITED",
            message: "تعداد ثبت‌نام‌های مسابقه بی‌برنده از این نشانی یا شماره در دقایق اخیر بیش از حد مجاز است.",
          };
        }
        ipHits.push(nowMs);
        phHits.push(nowMs);
        this._noWinnerRateMap.set(ipKey, ipHits);
        this._noWinnerRateMap.set(phKey, phHits);
      } else {
        if (isFakeGuestName(cleanFirst) && isFakeGuestName(combinedName)) {
          return { ok: false, status: 400, code: "INVALID_FIRST_NAME", message: "لطفاً نام واقعی خود را وارد کنید." };
        }
        if (cleanFirst && isFakeGuestName(cleanFirst)) {
          return { ok: false, status: 400, code: "INVALID_FIRST_NAME", message: "نام وارد شده معتبر نیست." };
        }
        if (cleanLast && isFakeGuestName(cleanLast)) {
          return { ok: false, status: 400, code: "INVALID_LAST_NAME", message: "نام خانوادگی وارد شده معتبر نیست." };
        }
        if (combinedName.length < 2) {
          return { ok: false, status: 400, code: "INVALID_NAME", message: "نام و نام خانوادگی الزامی است." };
        }
        if (!normalizedGuestPhone) {
          return { ok: false, status: 400, code: "INVALID_PHONE", message: "لطفاً شماره تماس معتبر وارد کنید." };
        }
      }

      // Lightweight sliding-window rate limiting per IP & phone for guest requests
      if (!this._guestRequestRateMap) this._guestRequestRateMap = new Map();
      const rateKeys = [`ip:${String(clientIp || "unknown").slice(0, 64)}`, `ph:${normalizedGuestPhone}`];
      const windowMs = 10 * 60 * 1000;
      for (const rk of rateKeys) {
        const list = (this._guestRequestRateMap.get(rk) || []).filter((ts) => nowMs - ts < windowMs);
        if (list.length >= 20) {
          return {
            ok: false,
            status: 429,
            code: "RATE_LIMITED",
            message: "تعداد درخواست‌های شما در دقایق اخیر زیاد بوده است. لطفاً کمی بعد دوباره تلاش کنید.",
          };
        }
        list.push(nowMs);
        this._guestRequestRateMap.set(rk, list);
      }

      const phoneDigest = crypto.createHash("sha256").update(normalizedGuestPhone).digest("hex").slice(0, 12);
      actorId = `guest:${phoneDigest}`;
      const derivedParts = combinedName.split(/\s+/).filter(Boolean);
      const finalFirst = (cleanFirst || derivedParts[0] || "").slice(0, 80);
      const finalLast = (cleanLast || derivedParts.slice(1).join(" ") || "").slice(0, 80);
      const finalFull = `${finalFirst} ${finalLast}`.trim().slice(0, 120) || combinedName.slice(0, 120);
      contact = {
        firstName: finalFirst,
        lastName: finalLast,
        fullName: finalFull,
        phone: normalizedGuestPhone,
      };
      snapshot = isNoWinnerContest
        ? {
            firstName: finalFirst,
            lastName: finalLast,
            fullName: finalFull,
            phone: normalizedGuestPhone,
            isGuest: true,
            submittedAt: nowIso,
          }
        : {
            firstName: finalFirst,
            lastName: finalLast,
            fullName: finalFull,
            phone: normalizedGuestPhone,
            city: String(city || "").trim().slice(0, 80),
            specialty: cleanSpecialty,
            primaryInstrument: String(instrument || "").trim().slice(0, 120),
            isGuest: true,
            submittedAt: nowIso,
          };
    } else {
      actorObj = auth.audience === "user" ? auth.user : auth.admin;
      actorId = auth.audience === "user" ? auth.user.userId : auth.admin.username;
      if (auth.audience === "user" && auth.user) {
        profileSync = syncUserProfileFromSubmission(
          auth.user,
          { firstName, lastName, userName, phone, applicantProfileSnapshot },
          { usersMap: this.state.users, nowIso, confirmOverwrite: Boolean(confirmProfileOverwrite) }
        );
      }
      snapshot = buildApplicantProfileSnapshot(
        actorObj,
        {
          firstName,
          lastName,
          userName,
          phone,
          instrument,
          organizationId,
          city,
          specialty: cleanSpecialty,
          applicantProfileSnapshot,
        },
        nowIso
      );
      contact = resolveSubmittedContact(actorObj, { firstName, lastName, userName, phone });
    }
    const isAtlasReq = upperReqType === "POSITION_ATLAS" || upperReqType === "ATLAS" || upperReqType === "ATLAS_PORTAL";
    const resolvedEntitlementKey = resolveEventRoleEntitlement({
      eventKey: requestType,
      roleKey: participantRole || requestType,
      subRole: "",
    });
    const isResearcherReq = upperReqType === "CHAIR_RESEARCHER" || upperReqType === "RESEARCHER" || upperReqType === "FREE_THINKING_CHAIRS";
    const isOpenEventRole = !isResearcherReq && Boolean(resolvedEntitlementKey && isOpenGuestEntitlement(resolvedEntitlementKey));
    const isApprovalEventRole = isResearcherReq || Boolean(
      resolvedEntitlementKey && APPROVAL_REQUIRED_EVENT_ROLE_KEYS.includes(resolvedEntitlementKey)
    );
    let initialStatus = isOpenEventRole ? "ACTIVE" : "NEW";
    const cleanWorkshopId = String(workshopId || "").trim().slice(0, 128);
    if (cleanWorkshopId && (upperReqType === "WORKSHOP" || upperReqType === "WORKSHOP_REG")) {
      const wsItem = (this.state.portalData?.workshops || []).find((w) => w && w.id === cleanWorkshopId);
      const maxCap = Number(wsItem?.capacity || wsItem?.maxCapacity || 0);
      if (maxCap > 0) {
        const occupied = (this.state.requests || []).filter((r) =>
          r &&
          (r.workshopId === cleanWorkshopId || (r.targetTitle && wsItem?.title && r.targetTitle === wsItem.title)) &&
          ["NEW", "SUBMITTED", "PENDING_REVIEW", "REVIEWING", "APPROVED", "COMPLETED", "ACTIVE"].includes(String(r.status || "").toUpperCase())
        ).length;
        if (occupied >= maxCap) {
          initialStatus = "WAITLISTED";
        }
      }
    }
    const reqId = `req_${crypto.randomBytes(6).toString("hex")}`;
    const trackingCode = generateRequestTrackingCode();
    const orgsById = new Map((this.state.portalData?.organizations || []).map((o) => [o.id, o]));
    const classification = classifyPortalRequest({
      requestType,
      participantRole: participantRole || (isResearcherReq ? "CHAIR_RESEARCHER" : ""),
      entitlementKey: isAtlasReq ? "ATLAS_PORTAL" : (isResearcherReq ? "CHAIR_RESEARCHER" : (resolvedEntitlementKey || "")),
      targetTitle,
      description,
      organizationId,
    }, orgsById);

    if (cleanIdempotencyKey) {
      const existingByKey = (this.state.requests || []).find((r) => r && r.idempotencyKey === cleanIdempotencyKey);
      if (existingByKey) {
        return {
          ok: true,
          status: 200,
          data: {
            ...(isGuest ? sanitizeRequestForUser(existingByKey) : sanitizeRequestForUser(existingByKey)),
            deduplicated: true,
            ...(profileSync ? { profileSync } : {}),
          },
        };
      }
    }

    const recentDup = (this.state.requests || []).find((r) => {
      if (!r) return false;
      if (isGuest) {
        if (!r.isGuest || String(r.phone || "").trim() !== String(contact.phone || "").trim()) return false;
      } else if (r.userId !== actorId) {
        return false;
      }
      if (String(r.status || "").toUpperCase() !== initialStatus) return false;
      const rTime = Date.parse(r.createdAt || "") || 0;
      if (nowMs - rTime > 120_000) return false;
      return String(r.requestType || "").toUpperCase() === upperReqType
        && String(r.targetTitle || "").trim() === String(targetTitle || "").trim()
        && String(r.description || "").trim() === String(description || "").trim();
    });
    if (recentDup) {
      return {
        ok: true,
        status: 200,
        data: {
          ...sanitizeRequestForUser(recentDup),
          deduplicated: true,
          ...(profileSync ? { profileSync } : {}),
        },
      };
    }

    const item = {
      id: reqId,
      trackingCode,
      sourceModule: resolvedSourceModule,
      idempotencyKey: cleanIdempotencyKey,
      workshopId: cleanWorkshopId,
      userId: actorId,
      linkedUserId: isGuest ? "" : actorId,
      isGuest,
      staleSessionFallback: hadInvalidTokenOnGuestForm,
      guestContact: isGuest
        ? {
            firstName: contact.firstName,
            lastName: contact.lastName,
            fullName: contact.fullName,
            phone: contact.phone,
          }
        : null,
      firstName: String(snapshot.firstName || "").trim().slice(0, 80),
      lastName: String(snapshot.lastName || "").trim().slice(0, 80),
      userName: String(contact.fullName || snapshot.fullName || "").trim().slice(0, 120),
      phone: String(contact.phone || snapshot.phone || "").trim().slice(0, 40),
      city: isNoWinnerContest ? "" : String(city || snapshot.city || "").trim().slice(0, 80),
      specialty: cleanSpecialty,
      resumeText: cleanResumeText,
      attachments: cleanAttachments,
      liaisons: cleanLiaisons,
      requestType: isNoWinnerContest ? "NO_WINNER_CONTEST" : String(requestType || "CONTACT"),
      categoryGroup: classification.categoryGroup,
      categoryId: classification.categoryId,
      subcategoryId: classification.subcategoryId,
      requestSubtype: classification.requestSubtype,
      targetTitle: isNoWinnerContest ? "مسابقه بی‌برنده" : String(targetTitle || "").trim().slice(0, 160),
      description: isNoWinnerContest ? "" : String(description || "").trim().slice(0, 4000),
      organizationId: isNoWinnerContest ? "" : String(organizationId || "").trim().slice(0, 128),
      participantRole: isNoWinnerContest ? "" : String(participantRole || (isResearcherReq ? "CHAIR_RESEARCHER" : "")).trim().slice(0, 40),
      entitlementKey: isNoWinnerContest ? "" : (isAtlasReq ? "ATLAS_PORTAL" : (isResearcherReq ? "CHAIR_RESEARCHER" : (resolvedEntitlementKey || ""))),
      requiresExpertApproval: isNoWinnerContest || isApprovalEventRole || isAtlasReq,
      accessTier: isNoWinnerContest ? "APPROVAL_REQUIRED" : (isOpenEventRole ? "OPEN_FREE" : ((isApprovalEventRole || isAtlasReq) ? "APPROVAL_REQUIRED" : "")),
      instrument: isNoWinnerContest ? "" : String(instrument || snapshot.primaryInstrument || "").trim().slice(0, 120),
      ambassadorId: isNoWinnerContest ? "" : String(ambassadorId || "").trim().slice(0, 128),
      ambassadorName: isNoWinnerContest ? "" : String(ambassadorName || "").trim().slice(0, 120),
      ...(profileSync?.hasConflict ? { identityConflict: { hasConflict: true, conflicts: profileSync.conflicts } } : {}),
      applicantProfileSnapshot: snapshot,
      status: isNoWinnerContest ? "NEW" : initialStatus,
      assignedTo: "",
      reviewNotes: "",
      publicResponse: "",
      internalNote: "",
      oneTimeCode: "",
      codeGeneratedAt: "",
      codeUsedAt: "",
      reviewedByAdminId: "",
      reviewedAt: "",
      unifiedMembershipRecordId: "",
      statusHistory: [
        {
          fromStatus: "",
          toStatus: initialStatus,
          adminId: actorId,
          adminRole: isGuest ? "GUEST" : (auth.audience === "user" ? (auth.user.role || "USER") : auth.admin.role),
          timestamp: nowIso,
          codeGenerated: false,
          note: initialStatus === "WAITLISTED"
            ? "ظرفیت تکمیل بود و درخواست در لیست انتظار ثبت شد"
            : (isOpenEventRole
              ? "دسترسی آزاد بدون نیاز به تأیید کارشناس"
              : (isGuest
                ? (hadInvalidTokenOnGuestForm ? "ثبت درخواست به‌صورت مهمان (نشست قبلی منقضی بود)" : "ثبت اولیه درخواست بدون نیاز به حساب کاربری")
                : "ثبت اولیه درخواست")),
        },
      ],
      createdAt: nowIso,
      updatedAt: nowIso,
    };
    if (requestType === "ANGELS" && !isGuest && auth.audience === "user") {
      auth.user.angelsStatus = "PENDING";
      auth.user.updatedAt = nowIso;
    }
    if (!isGuest && (isApprovalEventRole || isAtlasReq) && auth.audience === "user" && auth.user?.userId) {
      const mirrored = createUnifiedMembershipRequest(this.state, {
        user: auth.user,
        entitlementKey: isAtlasReq ? "ATLAS_PORTAL" : (isResearcherReq ? "CHAIR_RESEARCHER" : resolvedEntitlementKey),
        source: isAtlasReq ? "ATLAS_POSITION" : "EVENT_REQUEST",
        note: item.description || item.targetTitle,
        targetRef: item.id,
        identityConflict: profileSync?.hasConflict ? { hasConflict: true, conflicts: profileSync.conflicts } : null,
        applicantProfileSnapshot: snapshot,
        nowMs: this.nowFn(),
      });
      if (mirrored.ok && mirrored.data?.id) {
        item.unifiedMembershipRecordId = mirrored.data.id;
      } else if (mirrored.record?.id) {
        item.unifiedMembershipRecordId = mirrored.record.id;
      }
    }
    this.state.requests.push(item);
    this._persist();
    return {
      ok: true,
      status: 201,
      data: {
        ...sanitizeRequestForUser(item),
        ...(profileSync ? { profileSync } : {}),
      },
    };
  }

  submitAmbassadorRequest({
    token,
    recruitName,
    recruitPhone,
    organizationId,
    organizationTitle,
    positionType = "SPECIALIZED",
    instrument = "",
    notes = "",
  }) {
    const auth = this.verifyToken(token);
    if (!auth.ok) return auth;
    const isAdmin = auth.audience === "admin" && !auth.admin.mustChangePassword;
    const isAmbassador = auth.audience === "user" && auth.user.role === "AMBASSADOR";
    if (!isAdmin && !isAmbassador) {
      return {
        ok: false,
        status: 403,
        code: "AMBASSADOR_REQUIRED",
        message: "فقط سفیران تاییدشده (Ambassador) یا مدیران مجاز به ثبت معرفی‌نامه سفیر هستند.",
      };
    }
    const rName = String(recruitName || "").trim();
    const rPhone = String(recruitPhone || "").trim();
    if (rName.length < 2 || rPhone.length < 5) {
      return { ok: false, status: 400, code: "INVALID_RECRUIT", message: "نام و شماره تماس متقاضی را به‌درستی وارد کنید." };
    }
    const ambassadorId = auth.audience === "user" ? auth.user.userId : auth.admin.username;
    const ambassadorName = auth.audience === "user" ? auth.user.fullName : auth.admin.username;
    const orgsById = new Map((this.state.portalData?.organizations || []).map((o) => [o.id, o]));
    const rawItem = {
      id: `amb_${crypto.randomBytes(6).toString("hex")}`,
      userId: ambassadorId,
      userName: rName.slice(0, 120),
      phone: rPhone.slice(0, 40),
      requestType: "AMBASSADOR_REFERRAL",
      targetTitle: String(organizationTitle || organizationId || "تشکل موسیقی").trim().slice(0, 160),
      description: String(notes || `معرفی از طریق سفیر (${positionType})`).trim().slice(0, 4000),
      organizationId: String(organizationId || "").trim().slice(0, 128),
      participantRole: String(positionType || "SPECIALIZED").slice(0, 40),
      instrument: String(instrument || "").trim().slice(0, 120),
      ambassadorId,
      ambassadorName,
      status: "NEW",
      createdAt: new Date(this.nowFn()).toISOString(),
    };
    const cls = classifyPortalRequest(rawItem, orgsById);
    const item = {
      ...rawItem,
      categoryGroup: cls.categoryGroup,
      categoryId: cls.categoryId,
      subcategoryId: cls.subcategoryId,
      requestSubtype: cls.requestSubtype,
    };
    this.state.requests.push(item);
    this._persist();
    return { ok: true, status: 201, data: item };
  }

  listAmbassadorRequests({ token }) {
    const auth = this.verifyToken(token);
    if (!auth.ok) return auth;
    const isAdmin = auth.audience === "admin" && !auth.admin.mustChangePassword;
    const isAmbassador = auth.audience === "user" && auth.user.role === "AMBASSADOR";
    if (!isAdmin && !isAmbassador) {
      return { ok: false, status: 403, code: "FORBIDDEN", message: "دسترسی غیرمجاز." };
    }
    const filtered = isAdmin
      ? this.state.requests.filter((r) => r.requestType === "AMBASSADOR_REFERRAL")
      : this.state.requests.filter(
        (r) => r.requestType === "AMBASSADOR_REFERRAL" && r.ambassadorId === auth.user.userId
      );
    return { ok: true, status: 200, data: { requests: filtered } };
  }

  listRequests({ token, categoryId = "", categoryGroup = "" } = {}) {
    const auth = this.requireActiveAdmin(token, { requiredPermission: "REQUESTS" });
    if (!auth.ok) return auth;
    const orgsById = new Map((this.state.portalData?.organizations || []).map((o) => [o.id, o]));
    const allRequests = (this.state.requests || [])
      .filter((r) => r && typeof r === "object")
      .map((r) => {
        const clean = stripNationalIdKeys(r);
        delete clean.atlasRestrictedRef;
        delete clean.maskedNationalId;
        delete clean.restrictedNationalId;
        const cls = classifyPortalRequest(clean, orgsById);
        return {
          ...clean,
          categoryGroup: cls.categoryGroup,
          categoryId: cls.categoryId,
          subcategoryId: cls.subcategoryId,
          requestSubtype: cls.requestSubtype,
        };
      });
    const normCat = String(categoryId || "").trim().toUpperCase();
    const normGrp = String(categoryGroup || "").trim().toUpperCase();
    const filtered = allRequests.filter((r) => {
      if (normGrp && normGrp !== "ALL" && r.categoryGroup !== normGrp) return false;
      if (normCat && normCat !== "ALL" && r.categoryId !== normCat && r.subcategoryId !== normCat) return false;
      return true;
    });
    const categorySummary = summarizeRequestCategories(allRequests, orgsById);
    return { ok: true, status: 200, data: { requests: filtered, categorySummary } };
  }

  updateUserRequestStatus({ token, requestId, status, reviewNotes = "", publicResponse = "", internalNote = undefined, assignedTo = "" }) {
    const auth = this.requireActiveAdmin(token, { requiredPermission: "REQUESTS" });
    if (!auth.ok) return auth;
    const normalizedStatus = String(status || "").trim().toUpperCase();
    if (!REQUEST_STATUSES.includes(normalizedStatus)) {
      return { ok: false, status: 400, code: "INVALID_STATUS", message: "وضعیت درخواست معتبر نیست." };
    }
    const target = this.state.requests.find((r) => r.id === requestId);
    if (!target) {
      return { ok: false, status: 404, code: "NOT_FOUND", message: "درخواست مورد نظر یافت نشد." };
    }
    const prevStatus = target.status || "NEW";
    const nowIso = new Date(this.nowFn()).toISOString();
    const cleanPublic = String(publicResponse || reviewNotes || "").trim().slice(0, 1500);
    const cleanAssigned = String(assignedTo || "").trim().slice(0, 120);
    const codeGenerated = normalizedStatus === "APPROVED";
    if (codeGenerated) {
      target.oneTimeCode = generateSixDigitCode();
      target.codeGeneratedAt = nowIso;
      target.codeUsedAt = "";
    } else if (["REJECTED", "SUSPENDED", "NEW", "CANCELLED"].includes(normalizedStatus)) {
      target.oneTimeCode = "";
      target.codeGeneratedAt = "";
      target.codeUsedAt = "";
    }
    target.status = normalizedStatus;
    if (cleanPublic) {
      target.reviewNotes = cleanPublic;
      target.publicResponse = cleanPublic;
    }
    if (internalNote !== undefined) {
      target.internalNote = String(internalNote || "").trim().slice(0, 2000);
    }
    if (cleanAssigned) target.assignedTo = cleanAssigned;
    target.reviewedByAdminId = auth.admin.username;
    target.reviewedAt = nowIso;
    target.updatedAt = nowIso;
    target.statusHistory = Array.isArray(target.statusHistory) ? target.statusHistory : [];
    target.statusHistory.push({
      fromStatus: prevStatus,
      toStatus: normalizedStatus,
      adminId: auth.admin.username,
      adminRole: auth.admin.role,
      timestamp: nowIso,
      codeGenerated,
      note: cleanPublic,
    });
    const verifiedOwnerId = target.linkedUserId || (!target.isGuest ? target.userId : "");
    if (verifiedOwnerId && target.unifiedMembershipRecordId && ["APPROVED", "REJECTED", "SUSPENDED", "CANCELLED"].includes(normalizedStatus)) {
      const mappedAction = normalizedStatus === "APPROVED"
        ? "APPROVE"
        : normalizedStatus === "REJECTED"
          ? "REJECT"
          : "DEACTIVATE";
      applyAdminMembershipAction(this.state, {
        recordId: target.unifiedMembershipRecordId,
        action: mappedAction,
        admin: auth.admin,
        note: cleanPublic,
        nowMs: this.nowFn(),
      });
    }
    this._recordAuditLog({
      actorUsername: auth.admin.username,
      actorRole: auth.admin.role,
      action: "REQUEST_STATUS_CHANGE",
      targetType: "user_requests",
      targetId: requestId,
      summary: `تغییر وضعیت درخواست ${target.trackingCode || target.phone || requestId} از ${prevStatus} به ${normalizedStatus}${codeGenerated ? " (کد یک‌بارمصرف ۶ رقمی صادر شد)" : ""}`,
      metadata: {
        fromStatus: prevStatus,
        toStatus: normalizedStatus,
        phone: target.phone || "",
        codeGenerated,
      },
    });
    this._persist();
    return { ok: true, status: 200, data: target };
  }

  listMyRequests({ token, status = "", requestType = "" } = {}) {
    const auth = this.verifyToken(token);
    if (!auth.ok) return auth;
    if (auth.audience !== "user" || !auth.user?.userId) {
      return { ok: true, status: 200, data: { requests: [], summary: { total: 0 } } };
    }
    const uid = auth.user.userId;
    const normStatus = String(status || "").trim().toUpperCase();
    const normType = String(requestType || "").trim().toUpperCase();
    const mine = (this.state.requests || [])
      .filter((r) => r && (r.linkedUserId === uid || (!r.isGuest && r.userId === uid)))
      .map(sanitizeRequestForUser)
      .filter((r) => {
        if (!r) return false;
        if (normStatus && normStatus !== "ALL" && String(r.status || "").toUpperCase() !== normStatus) return false;
        if (normType && normType !== "ALL" && String(r.requestType || "").toUpperCase() !== normType && String(r.sourceModule || "").toUpperCase() !== normType) return false;
        return true;
      })
      .sort((a, b) => (Date.parse(b.updatedAt || b.createdAt || "") || 0) - (Date.parse(a.updatedAt || a.createdAt || "") || 0));
    const summary = mine.reduce((acc, r) => {
      acc.total += 1;
      const st = String(r.status || "NEW").toUpperCase();
      acc[st] = (acc[st] || 0) + 1;
      return acc;
    }, { total: 0 });
    return { ok: true, status: 200, data: { requests: mine, summary } };
  }

  updateMyRequest({ token, requestId, action = "UPDATE", description = undefined, specialty = undefined, resumeText = undefined, attachments = undefined } = {}) {
    const auth = this.verifyToken(token);
    if (!auth.ok) return auth;
    if (auth.audience !== "user" || !auth.user?.userId) {
      return { ok: false, status: 403, code: "USER_REQUIRED", message: "فقط کاربر صاحب درخواست مجاز به ویرایش یا لغو است." };
    }
    const uid = auth.user.userId;
    const target = (this.state.requests || []).find((r) => r && r.id === requestId);
    if (!target) {
      return { ok: false, status: 404, code: "NOT_FOUND", message: "درخواست مورد نظر یافت نشد." };
    }
    const isOwner = target.linkedUserId === uid || (!target.isGuest && target.userId === uid);
    if (!isOwner) {
      return { ok: false, status: 403, code: "FORBIDDEN", message: "شما فقط می‌توانید درخواست‌های خودتان را مدیریت کنید." };
    }
    const nowIso = new Date(this.nowFn()).toISOString();
    const curStatus = String(target.status || "NEW").toUpperCase();
    const upperAction = String(action || "UPDATE").trim().toUpperCase();

    if (upperAction === "CANCEL") {
      if (!USER_CANCELLABLE_REQUEST_STATUSES.has(curStatus)) {
        return { ok: false, status: 409, code: "CANNOT_CANCEL", message: "این درخواست در وضعیت فعلی قابل لغو نیست." };
      }
      target.status = "CANCELLED";
      target.updatedAt = nowIso;
      target.statusHistory = Array.isArray(target.statusHistory) ? target.statusHistory : [];
      target.statusHistory.push({
        fromStatus: curStatus,
        toStatus: "CANCELLED",
        adminId: uid,
        adminRole: auth.user.role || "USER",
        timestamp: nowIso,
        codeGenerated: false,
        note: "لغو درخواست توسط خود متقاضی",
      });
      this._persist();
      return { ok: true, status: 200, data: sanitizeRequestForUser(target) };
    }

    if (!USER_EDITABLE_REQUEST_STATUSES.has(curStatus)) {
      return { ok: false, status: 409, code: "NOT_EDITABLE", message: "این درخواست در وضعیت فعلی قابل ویرایش نیست." };
    }
    if (attachments !== undefined) {
      const check = sanitizeRequestAttachments(attachments);
      if (!check.ok) return check;
      target.attachments = check.attachments;
    }
    if (description !== undefined) target.description = String(description || "").trim().slice(0, 4000);
    if (specialty !== undefined) target.specialty = String(specialty || "").trim().slice(0, 240);
    if (resumeText !== undefined) target.resumeText = String(resumeText || "").trim().slice(0, 4000);

    const movedFromRevision = curStatus === "NEEDS_INFO" || curStatus === "NEEDS_REVISION";
    if (movedFromRevision) {
      target.status = "PENDING_REVIEW";
    }
    target.updatedAt = nowIso;
    target.statusHistory = Array.isArray(target.statusHistory) ? target.statusHistory : [];
    target.statusHistory.push({
      fromStatus: curStatus,
      toStatus: target.status,
      adminId: uid,
      adminRole: auth.user.role || "USER",
      timestamp: nowIso,
      codeGenerated: false,
      note: movedFromRevision ? "تکمیل و ارسال اصلاحیه توسط متقاضی" : "ویرایش اطلاعات درخواست توسط متقاضی",
    });
    this._persist();
    return { ok: true, status: 200, data: sanitizeRequestForUser(target) };
  }

  trackRequestByCode({ trackingCode = "", phone = "", clientIp = "unknown" } = {}) {
    const nowMs = this.nowFn();
    if (!this._trackRateMap) this._trackRateMap = new Map();
    const ipKey = `tr-ip:${String(clientIp || "unknown").slice(0, 64)}`;
    const recent = (this._trackRateMap.get(ipKey) || []).filter((ts) => nowMs - ts < 10 * 60 * 1000);
    if (recent.length >= 20) {
      return {
        ok: false,
        status: 429,
        code: "RATE_LIMITED",
        message: "تعداد درخواست‌های پیگیری بیش از حد مجاز است. لطفاً کمی بعد دوباره تلاش کنید.",
      };
    }
    recent.push(nowMs);
    this._trackRateMap.set(ipKey, recent);

    const cleanCode = String(trackingCode || "").trim().toUpperCase();
    const normPhone = normalizePhone(phone);
    if (!cleanCode || !normPhone) {
      return { ok: false, status: 400, code: "INVALID_TRACK_INPUT", message: "کد پیگیری و شماره تماس ثبت‌شده را وارد کنید." };
    }
    const match = (this.state.requests || []).find((r) => {
      if (!r) return false;
      const codeMatch = String(r.trackingCode || "").toUpperCase() === cleanCode || String(r.id || "").toUpperCase() === cleanCode;
      if (!codeMatch) return false;
      return normalizePhone(r.phone || "") === normPhone;
    });
    if (!match) {
      return { ok: false, status: 404, code: "REQUEST_NOT_FOUND", message: "درخواستی با این کد پیگیری و شماره تماس یافت نشد." };
    }
    return {
      ok: true,
      status: 200,
      data: {
        id: match.id,
        trackingCode: match.trackingCode || match.id,
        requestType: match.requestType,
        sourceModule: match.sourceModule || resolveRequestSourceModule(match.requestType),
        targetTitle: match.targetTitle || "",
        status: match.status || "NEW",
        publicResponse: String(match.publicResponse || match.reviewNotes || ""),
        maskedPhone: maskPhoneNumber(match.phone),
        isGuest: Boolean(match.isGuest),
        isClaimed: Boolean(match.linkedUserId),
        createdAt: match.createdAt,
        updatedAt: match.updatedAt,
      },
    };
  }

  authorizeRequestAttachmentAccess({ token = "", requestId = "", mediaId = "" } = {}) {
    const auth = this.verifyToken(token);
    if (!auth.ok) return auth;
    const reqItem = (this.state.requests || []).find((r) => r && r.id === requestId);
    if (!reqItem) {
      return { ok: false, status: 404, code: "NOT_FOUND", message: "درخواست مورد نظر یافت نشد." };
    }
    const isAdmin = auth.audience === "admin"
      && !auth.admin?.mustChangePassword
      && (auth.admin?.role === "Owner" || hasAdminPermission(auth, ["REQUESTS"]));
    const isOwner = auth.audience === "user" && (reqItem.linkedUserId === auth.user.userId || (!reqItem.isGuest && reqItem.userId === auth.user.userId));
    if (!isAdmin && !isOwner) {
      return { ok: false, status: 403, code: "FORBIDDEN", message: "دسترسی به فایل پیوست این درخواست مجاز نیست." };
    }
    const found = (reqItem.attachments || []).find((a) => a && (a.mediaId === mediaId || a.id === mediaId));
    if (!found) {
      return { ok: false, status: 404, code: "ATTACHMENT_NOT_FOUND", message: "پیوست مورد نظر در این درخواست یافت نشد." };
    }
    return { ok: true, status: 200, data: { attachment: found, request: reqItem } };
  }

  acceptChatRules({ token }) {
    const auth = this.verifyToken(token);
    if (!auth.ok) return auth;
    if (auth.audience === "user") {
      auth.user.chatRulesAccepted = true;
      auth.user.updatedAt = new Date(this.nowFn()).toISOString();
      this._persist();
    }
    return { ok: true, status: 200, data: { chatRulesAccepted: true } };
  }

  createChatRoom({ token, title, roomType = "GROUP", scopeKey = "", memberIds = [], description = "", targetUsername = "" }) {
    const auth = this.verifyToken(token);
    if (!auth.ok) return auth;
    const validType = ["MANAGEMENT", "TEAM_FORUM", "HALL", "HOUSE", "CLUB", "GROUP", "DIRECT"].includes(roomType) ? roomType : "GROUP";
    if ((validType === "MANAGEMENT" || validType === "TEAM_FORUM") && !this._canManageTeamForum(auth)) {
      return { ok: false, status: 403, code: "INSUFFICIENT_PERMISSION", message: "ساخت اتاق رسمی تالار هم‌اندیشی و مدیریت فقط توسط مالک یا مدیران دارای مجوز تالار مجاز است." };
    }
    if ((validType === "HALL" || validType === "HOUSE" || validType === "CLUB") && auth.audience !== "admin") {
      return { ok: false, status: 403, code: "ADMIN_REQUIRED", message: "ساخت اتاق رسمی تالار، خانه یا کلوب فقط توسط مدیر مجاز است." };
    }
    const actorId = auth.audience === "user" ? auth.user.userId : `admin:${auth.admin.username}`;
    const resolvedExtraMembers = [];
    if (targetUsername) {
      const normU = normalizePublicUsername(targetUsername);
      const uMatch = Object.values(this.state.users || {}).find((u) => normalizePublicUsername(u.publicUsername) === normU);
      if (uMatch) resolvedExtraMembers.push(uMatch.userId);
      else {
        const aMatch = Object.values(this.state.admins || {}).find((a) => normalizePublicUsername(a.publicUsername || a.username) === normU);
        if (aMatch) resolvedExtraMembers.push(`admin:${aMatch.username}`);
      }
    }
    const members = Array.from(
      new Set([actorId, ...(Array.isArray(memberIds) ? memberIds.map(String) : []), ...resolvedExtraMembers].filter(Boolean))
    );
    if (validType === "DIRECT" && members.length === 2) {
      const existingDirect = (this.state.chatRooms || []).find(
        (r) =>
          r.roomType === "DIRECT" &&
          Array.isArray(r.memberIds) &&
          r.memberIds.length === 2 &&
          members.every((m) => r.memberIds.includes(m))
      );
      if (existingDirect) {
        return { ok: true, status: 200, data: existingDirect };
      }
    }
    const cleanTitle = String(title || "").trim() || (validType === "DIRECT" ? "گفتگوی خصوصی" : "");
    if (!cleanTitle) return { ok: false, status: 400, code: "TITLE_REQUIRED", message: "عنوان اتاق گفتگو الزامی است." };
    const room = {
      id: `room_${crypto.randomBytes(6).toString("hex")}`,
      title: cleanTitle.slice(0, 160),
      roomType: validType,
      scopeKey: String(scopeKey || "").slice(0, 128),
      description: String(description || "").slice(0, 500),
      allowMedia: true,
      memberIds: members,
      createdBy: actorId,
      active: true,
      createdAt: new Date(this.nowFn()).toISOString(),
    };
    this.state.chatRooms.push(room);
    this._persist();
    return { ok: true, status: 201, data: room };
  }

  manageChatRoomMembers({ token, roomId, addUserId = "", removeUserId = "" }) {
    const auth = this.verifyToken(token);
    if (!auth.ok) return auth;
    if (isTeamForumRoom(roomId, null)) {
      return {
        ok: false,
        status: this._canManageTeamForum(auth) ? 400 : 403,
        code: this._canManageTeamForum(auth) ? "USE_DEDICATED_ENDPOINT" : "TEAM_FORUM_ONLY",
        message: "مدیریت اعضای تالار هم‌اندیشی و مدیریت MOK فقط از طریق بخش اختصاصی مدیریت دسترسی تالار انجام می‌شود.",
      };
    }
    const room = this.state.chatRooms.find((r) => r.id === roomId);
    if (!room) return { ok: false, status: 404, code: "ROOM_NOT_FOUND", message: "اتاق گفتگو یافت نشد." };
    if (isTeamForumRoom(roomId, room)) {
      return {
        ok: false,
        status: this._canManageTeamForum(auth) ? 400 : 403,
        code: this._canManageTeamForum(auth) ? "USE_DEDICATED_ENDPOINT" : "TEAM_FORUM_ONLY",
        message: "مدیریت اعضای تالار هم‌اندیشی و مدیریت MOK فقط از طریق بخش اختصاصی مدیریت دسترسی تالار انجام می‌شود.",
      };
    }
    const actorId = auth.audience === "user" ? auth.user.userId : `admin:${auth.admin.username}`;
    if (auth.audience !== "admin" && room.createdBy !== actorId) {
      return { ok: false, status: 403, code: "FORBIDDEN", message: "فقط سازنده اتاق یا مدیر می‌تواند اعضا را تغییر دهد." };
    }
    if (addUserId && !room.memberIds.includes(addUserId)) room.memberIds.push(addUserId);
    if (removeUserId && removeUserId !== room.createdBy) room.memberIds = room.memberIds.filter((m) => m !== removeUserId);
    this._persist();
    return { ok: true, status: 200, data: room };
  }

  postChatMessage({
    token,
    roomId,
    text = "",
    mediaType = "TEXT",
    messageType = "",
    mediaUrl = "",
    attachmentUrl = "",
    sharedWorkTitle = "",
    replyToId = "",
    replyPreview = "",
    replyToSenderName = "",
    attachmentName = "",
    attachmentSizeBytes = 0,
    attachmentMime = "",
    durationSec = 0,
    clientMessageId = "",
    forwardedFromName = "",
    linkPreview = null,
    attachments = [],
  }) {
    const auth = this.verifyToken(token);
    if (!auth.ok) return auth;
    const actorId = auth.audience === "user" ? auth.user.userId : `admin:${auth.admin.username}`;
    const isMgmtActor = auth.audience === "admin" || (["Owner", "Admin"].includes(auth.user?.role) && Boolean(auth.user?.phoneVerified));
    const cleanRoomId = this._canonicalRoomId(roomId);
    const room = (this.state.chatRooms || []).find((r) => r.id === cleanRoomId);
    if ((cleanRoomId === "room_mok_team_forum" || room?.roomType === "TEAM_FORUM" || room?.roomType === "MANAGEMENT") && !this._canAccessTeamForum(auth)) {
      return {
        ok: false,
        status: 403,
        code: "TEAM_FORUM_ONLY",
        message: "تالار هم‌اندیشی و مدیریت MOK منحصراً ویژه مالک و اعضای مجاز تیم مدیریت است.",
      };
    }
    const modState = this.state.portalConfig?.mok_chat_moderation || {};
    const disabledRooms = Array.isArray(modState.disabledRoomIds) ? modState.disabledRoomIds : [];
    if (!isMgmtActor && (disabledRooms.includes(cleanRoomId) || (room && room.active === false))) {
      return {
        ok: false,
        status: 403,
        code: "ROOM_DISABLED",
        message: "این اتاق گفتگو در حال حاضر توسط مدیریت غیرفعال شده است.",
      };
    }
    const bans = Array.isArray(modState.bans) ? modState.bans : [];
    const activeBan = !isMgmtActor
      ? bans.find((b) => b.roomId === cleanRoomId && b.userId === actorId && (b.banned || b.muted))
      : null;
    if (activeBan) {
      return {
        ok: false,
        status: 403,
        code: activeBan.banned ? "USER_BANNED" : "USER_MUTED",
        message: activeBan.banned
          ? "دسترسی شما به این اتاق گفتگو توسط مدیریت مسدود شده است."
          : "امکان ارسال پیام شما در این اتاق توسط مدیریت محدود شده است.",
      };
    }
    if (room && (room.roomType === "GROUP" || room.roomType === "DIRECT")) {
      const isMember = room.createdBy === actorId || (Array.isArray(room.memberIds) && room.memberIds.includes(actorId));
      if (!isMember) {
        return { ok: false, status: 403, code: "ROOM_ACCESS_DENIED", message: "شما عضو این گفتگوی خصوصی نیستید." };
      }
    }
    const spaceRoomCtx = socialSpaces.getSocialSpaceRoleForRoom(this, auth, cleanRoomId);
    if (spaceRoomCtx?.malformed) {
      return { ok: false, status: 403, code: "FORBIDDEN", message: "دسترسی به این اتاق گفتگو مجاز نیست." };
    }
    if (spaceRoomCtx?.isManagerRoom && !spaceRoomCtx.permissions.canPostManagerChat) {
      return {
        ok: false,
        status: 403,
        code: "MANAGER_CHAT_ONLY",
        message: "گفتگوی مدیران منحصراً ویژه مدیر اصلی، مدیر مجموعه و مدیران گفتگوی این مجموعه است.",
      };
    }
    if (spaceRoomCtx && spaceRoomCtx.blockInfo && spaceRoomCtx.role !== COMMUNITY_ROLES.MAIN_ADMIN) {
      return {
        ok: false,
        status: 403,
        code: "USER_BLOCKED",
        message: spaceRoomCtx.blockInfo.reason || "دسترسی شما در این مجموعه مسدود شده است.",
      };
    }
    const requestedMsgType = String(messageType || mediaType || "TEXT").trim().toUpperCase();
    const isAuthorizedSpaceStaffPost = Boolean(
      (spaceRoomCtx?.isManagerRoom && spaceRoomCtx.permissions.canPostManagerChat) ||
      (requestedMsgType === "ANNOUNCEMENT" && spaceRoomCtx?.permissions?.canManageAnnouncements)
    );
    if (auth.audience === "user" && !auth.user.chatRulesAccepted && !isMgmtActor && !isAuthorizedSpaceStaffPost) {
      return {
        ok: false,
        status: 403,
        code: "RULES_NOT_ACCEPTED",
        message: "ابتدا باید قوانین تالار گفتگو و شبکه اجتماعی BTMO را بپذیرید.",
      };
    }
    if (requestedMsgType === "ANNOUNCEMENT") {
      const canPostAnnouncement = spaceRoomCtx
        ? spaceRoomCtx.permissions.canManageAnnouncements
        : this._hasChatModerationPermission(auth);
      if (!canPostAnnouncement) {
        return {
          ok: false,
          status: 403,
          code: "ANNOUNCEMENT_FORBIDDEN",
          message: "فقط مدیر اصلی یا مدیر مجموعه مجاز به ارسال پیام اطلاعیه رسمی است.",
        };
      }
    }
    const sectionReq = this._resolveRoomSectionRequirement(cleanRoomId, room);
    if (sectionReq && auth.audience !== "admin") {
      if (isBtmoGatedCommunitySpace(sectionReq.sectionType)) {
        const isMgmtUser = ["Owner", "Admin"].includes(auth.user?.role) && Boolean(auth.user?.phoneVerified);
        const btmoCheck = evaluateSpaceBtmoAccess(this.state, auth.user, sectionReq.sectionType, sectionReq.scopeKey, {
          nowMs: this.nowFn(),
          context: "CHAT",
          isAdminActor: isMgmtUser,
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
      const hasSpaceStaff = Boolean(spaceRoomCtx && spaceRoomCtx.permissions.canPostPublicChat);
      if (!hasSpaceStaff && !this._hasActiveHouseOrClubAccess(auth, sectionReq)) {
        return {
          ok: false,
          status: 403,
          code: "MEMBERSHIP_REQUIRED",
          message: sectionReq.sectionType === "HOUSE"
            ? "ورود به گفتگوی خانه ساز نیازمند تأیید درخواست عضویت است."
            : sectionReq.sectionType === "ORGANIZATION" || sectionReq.sectionType === "COMMUNITY"
              ? "ورود به گفتگوی این مجموعه نیازمند تأیید درخواست عضویت است."
              : "ورود به گفتگوی کلوب نیازمند تأیید درخواست عضویت است.",
        };
      }
    }
    const resolvedUrl = String(attachmentUrl || mediaUrl || "").trim();
    const cleanAttachments = Array.isArray(attachments)
      ? attachments.slice(0, 10).map((a) => ({
          url: String(a?.url || "").trim().slice(0, 1000),
          name: String(a?.name || "").trim().slice(0, 180),
          mimeType: String(a?.mimeType || "").trim().slice(0, 120),
          sizeBytes: Math.max(0, Number(a?.sizeBytes || 0)),
        })).filter((a) => a.url)
      : [];
    if (
      (resolvedUrl && isEphemeralOrUnsafeClientUrl(resolvedUrl)) ||
      cleanAttachments.some((a) => isEphemeralOrUnsafeClientUrl(a.url))
    ) {
      return {
        ok: false,
        status: 400,
        code: "EPHEMERAL_MEDIA_REJECTED",
        message: "فایل پیوست باید ابتدا به صورت کامل روی سرور بارگذاری و ثبت شود (نشانی موقت دستگاه پذیرفته نمی‌شود).",
      };
    }
    const referencedUrls = [resolvedUrl, ...cleanAttachments.map((a) => a.url)].filter(Boolean);
    const referencedMediaIds = [];
    for (const refUrl of referencedUrls) {
      const mIdMatch = refUrl.match(/\/api\/portal\/media\/([^/?#]+)/);
      if (mIdMatch) {
        let cleanMediaId = "";
        try {
          cleanMediaId = path.basename(decodeURIComponent(mIdMatch[1]));
        } catch {
          cleanMediaId = "";
        }
        if (cleanMediaId) {
          const mediaRec = this.state.mediaFiles?.[cleanMediaId];
          if (mediaRec && mediaRec.deletedAt) {
            return {
              ok: false,
              status: 410,
              code: "MEDIA_UNAVAILABLE",
              message: "فایل پیوست‌شده حذف شده یا منقضی است و قابل ارسال نیست.",
            };
          }
          if (mediaRec && mediaRec.uploadStatus && mediaRec.uploadStatus !== "COMPLETED") {
            return {
              ok: false,
              status: 409,
              code: "MEDIA_UPLOAD_INCOMPLETE",
              message: "بارگذاری فایل پیوست هنوز روی سرور کامل نشده است.",
            };
          }
          referencedMediaIds.push(cleanMediaId);
        }
      }
    }
    const sizeNum = Number(attachmentSizeBytes || 0);
    if (sizeNum > 52428800) {
      return { ok: false, status: 400, code: "FILE_TOO_LARGE", message: "حجم فایل پیوست نباید بیش از ۵۰ مگابایت باشد." };
    }
    const cleanText = String(text || "").trim();
    if (!cleanText && !resolvedUrl && cleanAttachments.length === 0) {
      return { ok: false, status: 400, code: "EMPTY_MESSAGE", message: "متن یا رسانه پیام نمی‌تواند خالی باشد." };
    }
    const senderId = auth.audience === "user" ? auth.user.userId : auth.admin.username;
    const cleanClientId = String(clientMessageId || "").trim().slice(0, 128);
    if (cleanClientId) {
      const existingDup = (this.state.chatMessages || []).find(
        (m) =>
          this._canonicalRoomId(m.roomId) === cleanRoomId &&
          m.senderId === senderId &&
          m.clientMessageId === cleanClientId
      );
      if (existingDup) {
        const formattedDup = this._formatChatMessageForViewer(existingDup, { viewerActorId: actorId, isMgmtViewer: isMgmtActor });
        return {
          ok: true,
          status: 200,
          data: { ...formattedDup, message: formattedDup, deduplicated: true },
        };
      }
    }

    const senderInfo = this._resolveSenderDisplayInfo(actorId);
    const senderRole = auth.audience === "user" ? (auth.user.role || "USER") : (auth.admin.role || "Admin");
    const effectiveType = String(messageType || mediaType || "TEXT").trim().slice(0, 24) || "TEXT";
    const nowEpoch = this.nowFn();
    const safeLinkPreview = linkPreview && typeof linkPreview === "object" && isSafeHttpUrl(linkPreview.url)
      ? {
          url: String(linkPreview.url || "").slice(0, 1000),
          domain: String(linkPreview.domain || "").slice(0, 160),
          title: String(linkPreview.title || "").slice(0, 240),
          description: String(linkPreview.description || "").slice(0, 400),
          imageUrl: isSafePosterImageUrl(linkPreview.imageUrl) ? String(linkPreview.imageUrl || "").slice(0, 1000) : "",
        }
      : null;

    const msg = {
      id: `msg_${crypto.randomBytes(6).toString("hex")}`,
      clientMessageId: cleanClientId,
      roomId: cleanRoomId,
      senderId,
      senderName: senderInfo.fullName || (auth.audience === "user" ? auth.user.fullName : auth.admin.username),
      senderUsername: senderInfo.publicUsername || "",
      senderAvatarUrl: senderInfo.avatarUrl || "",
      senderRole,
      text: cleanText.slice(0, 4000),
      messageType: effectiveType,
      mediaType: effectiveType,
      mediaUrl: resolvedUrl.slice(0, 1000),
      attachmentUrl: resolvedUrl.slice(0, 1000),
      sharedWorkTitle: String(sharedWorkTitle || "").slice(0, 160),
      replyToId: String(replyToId || "").slice(0, 128),
      replyPreview: String(replyPreview || "").slice(0, 240),
      replyToSenderName: String(replyToSenderName || "").slice(0, 120),
      attachmentName: String(attachmentName || "").slice(0, 180),
      attachmentSizeBytes: Math.max(0, sizeNum),
      attachmentMime: String(attachmentMime || "").slice(0, 120),
      attachments: cleanAttachments,
      mediaIds: Array.from(new Set(referencedMediaIds)),
      forwardedFromName: String(forwardedFromName || "").slice(0, 160),
      linkPreview: safeLinkPreview,
      durationSec: Math.max(0, Number(durationSec || 0)),
      deliveryStatus: "DELIVERED",
      isEdited: false,
      editedAt: "",
      readBy: [senderId],
      createdAtEpochMs: nowEpoch,
      createdAt: new Date(nowEpoch).toISOString(),
    };
    this.state.chatMessages.push(msg);
    this.state.mediaFiles = this.state.mediaFiles || {};
    const nowIsoLink = new Date(nowEpoch).toISOString();
    for (const linkedId of msg.mediaIds) {
      const existingRec = this.state.mediaFiles[linkedId];
      if (existingRec) {
        if (!existingRec.messageId) existingRec.messageId = msg.id;
        if (!existingRec.roomId) existingRec.roomId = cleanRoomId;
        existingRec.linkedMessageIds = Array.from(new Set([...(existingRec.linkedMessageIds || []), msg.id]));
        existingRec.updatedAt = nowIsoLink;
      }
    }
    this._persist();
    this._emitChatEvent({
      type: "MESSAGE_CREATED",
      roomId: cleanRoomId,
      rawMessage: msg,
    });
    const formatted = this._formatChatMessageForViewer(msg, { viewerActorId: actorId, isMgmtViewer: isMgmtActor });
    return {
      ok: true,
      status: 201,
      data: { ...formatted, message: formatted },
    };
  }

  markChatMessagesRead({ token, roomId }) {
    const auth = this.verifyToken(token);
    if (!auth.ok) return auth;
    const cleanRoomId = this._canonicalRoomId(roomId);
    const access = this.canAccessChatRoom({ token, roomId: cleanRoomId });
    if (!access.ok) return access;
    const actorId = auth.audience === "user" ? auth.user.userId : auth.admin.username;
    const info = this._resolveSenderDisplayInfo(auth.audience === "user" ? actorId : `admin:${actorId}`);
    let updatedCount = 0;
    const readMessageIds = [];
    for (const m of this.state.chatMessages) {
      if (this._canonicalRoomId(m.roomId) === cleanRoomId) {
        m.readBy = Array.isArray(m.readBy) ? m.readBy : [];
        if (!m.readBy.includes(actorId)) {
          m.readBy.push(actorId);
          updatedCount += 1;
          readMessageIds.push(m.id);
        }
      }
    }
    this._persist();
    if (updatedCount > 0) {
      this._emitChatEvent({
        type: "ROOM_READ",
        roomId: cleanRoomId,
        readerActorId: actorId,
        readerPublicUsername: info.publicUsername || "",
        readMessageIds,
        updatedCount,
      });
    }
    return { ok: true, status: 200, data: { updatedCount, readMessageIds } };
  }

  reportChatViolation({ token, roomId, messageId = "", reportedUserId = "", reportedUsername = "", reportedUserName = "", reason }) {
    const auth = this.verifyToken(token);
    if (!auth.ok) return auth;
    const cleanReason = String(reason || "").trim();
    if (!cleanReason) {
      return { ok: false, status: 400, code: "REASON_REQUIRED", message: "علت گزارش تخلف را وارد کنید." };
    }
    const cleanRoomId = this._canonicalRoomId(roomId);
    if (isTeamForumRoom(cleanRoomId) && !this._canAccessTeamForum(auth)) {
      return {
        ok: false,
        status: 403,
        code: "TEAM_FORUM_ONLY",
        message: "دسترسی به تالار هم‌اندیشی و مدیریت MOK مجاز نیست.",
      };
    }
    const cleanMessageId = String(messageId || "").trim().slice(0, 128);
    let resolvedUserId = String(reportedUserId || "").trim().slice(0, 128);
    let resolvedUserName = String(reportedUserName || "").trim().slice(0, 120);
    if (cleanMessageId) {
      const targetMsg = (this.state.chatMessages || []).find((m) => m.id === cleanMessageId);
      if (targetMsg) {
        if (isTeamForumRoom(this._canonicalRoomId(targetMsg.roomId)) && !this._canAccessTeamForum(auth)) {
          return {
            ok: false,
            status: 403,
            code: "TEAM_FORUM_ONLY",
            message: "دسترسی به پیام تالار هم‌اندیشی و مدیریت MOK مجاز نیست.",
          };
        }
        if (!resolvedUserId) resolvedUserId = String(targetMsg.senderId || "").slice(0, 128);
        if (!resolvedUserName) resolvedUserName = String(targetMsg.senderName || "").slice(0, 120);
      }
    }
    if (!resolvedUserId && reportedUsername) {
      const normU = normalizePublicUsername(reportedUsername);
      const uMatch = Object.values(this.state.users || {}).find((u) => normalizePublicUsername(u.publicUsername) === normU);
      if (uMatch) resolvedUserId = uMatch.userId;
      else {
        const aMatch = Object.values(this.state.admins || {}).find((a) => normalizePublicUsername(a.publicUsername || a.username) === normU);
        if (aMatch) resolvedUserId = `admin:${aMatch.username}`;
      }
    }
    const report = {
      id: `rep_${crypto.randomBytes(6).toString("hex")}`,
      reporterId: auth.audience === "user" ? auth.user.userId : auth.admin.username,
      reporterName: auth.audience === "user" ? auth.user.fullName : auth.admin.username,
      roomId: this._canonicalRoomId(roomId).slice(0, 128),
      messageId: cleanMessageId,
      reportedUserId: resolvedUserId,
      reportedUserName: resolvedUserName,
      reason: cleanReason.slice(0, 1000),
      status: "NEW",
      createdAt: new Date(this.nowFn()).toISOString(),
    };
    this.state.chatReports.push(report);
    this._persist();
    return { ok: true, status: 201, data: report };
  }

  submitGroupProduction({
    token,
    orgId,
    orgTitle,
    memberNames,
    activityType,
    genre,
    neededInstruments,
    projectDetails,
    venuePreference = "",
  }) {
    const auth = this.verifyToken(token);
    if (!auth.ok) return auth;
    const prod = {
      id: `prod_${crypto.randomBytes(6).toString("hex")}`,
      creatorId: auth.audience === "user" ? auth.user.userId : auth.admin.username,
      creatorName: auth.audience === "user" ? auth.user.fullName : auth.admin.username,
      orgId: String(orgId || "").trim().slice(0, 128),
      orgTitle: String(orgTitle || "").trim().slice(0, 160),
      memberNames: String(memberNames || "").trim().slice(0, 600),
      activityType: String(activityType || "").trim().slice(0, 160),
      genre: String(genre || "").trim().slice(0, 120),
      neededInstruments: String(neededInstruments || "").trim().slice(0, 300),
      projectDetails: String(projectDetails || "").trim().slice(0, 2000),
      venuePreference: String(venuePreference || "").trim().slice(0, 300),
      status: "PENDING",
      createdAt: new Date(this.nowFn()).toISOString(),
    };
    this.state.groupProductions.push(prod);
    this._persist();
    return { ok: true, status: 201, data: prod };
  }

  upsertCmsItem({ token, collection, item }) {
    const collectionPermMap = {
      categories: "PAGES",
      pages: "PAGES",
      organizations: "PAGES",
      floors: "PAGES",
      positions_config: "PAGES",
      social_links: "CAMPAIGNS",
      houses: "VENUES",
      clubs: "VENUES",
      chat_rooms: "REQUESTS",
      media: "MEDIA",
      events: "EVENTS_VIEW",
      event_categories: "EVENT_CATEGORIES",
      workshops: "EVENTS",
      artists: "ARTISTS",
      venues: "VENUES",
      stores: "VENUES",
      products: "VENUES",
      campaigns: "CAMPAIGNS",
      external_links: "CAMPAIGNS",
      contact_settings: "PAGES",
      news_posts: "MEDIA",
      internal_banners: "PAGES",
      barg_rizan_entries: "MEDIA",
      notable_members: "PAGES",
      suggestions: "REQUESTS",
      event_countdown_timers: "TIMERS",
      free_thinking_chairs: "CHAIRS",
    };
    const perm = collectionPermMap[collection];
    if (!perm) {
      return { ok: false, status: 400, code: "INVALID_COLLECTION", message: "مجموعه نامعتبر است." };
    }
    const auth = this.requireActiveAdmin(
      token,
      collection === "notable_members" ? {} : { requiredPermission: perm }
    );
    if (!auth.ok) return auth;

    if (collection === "notable_members" && auth.admin.role !== "Owner") {
      const perms = Array.isArray(auth.admin.permissions) ? auth.admin.permissions : [];
      if (!hasEffectivePermission(perms, "PAGES") && !hasEffectivePermission(perms, "ARTISTS")) {
        return { ok: false, status: 403, code: "INSUFFICIENT_PERMISSION", message: "دسترسی به مدیریت کارت‌های اعضا برای حساب شما فعال نیست." };
      }
    }

    if (collection === "event_categories" && auth.admin.role !== "Owner") {
      return { ok: false, status: 403, code: "OWNER_REQUIRED", message: "فقط مالک سامانه مجاز به مدیریت دسته‌بندی رویدادها است." };
    }

    // Validate links & posters server-side
    if (collection === "events" || collection === "event_countdown_timers") {
      const webFields = [item?.ticketUrl, item?.ticket_url, item?.registrationLink, item?.registration_link, item?.registrationUrl, item?.registration_url, item?.websiteUrl, item?.website_url, item?.mapUrl, item?.map_url, item?.videoLink, item?.video_link];
      if (webFields.some((u) => !isSafeHttpUrl(u))) {
        return { ok: false, status: 400, code: "INVALID_URL", message: "لینک‌های ثبت‌نام، بلیت، نقشه یا وب‌سایت باید با http/https معتبر باشند." };
      }
      const posterFields = [item?.imageUrl, item?.image_url, item?.posterUrl, item?.poster_url];
      if (posterFields.some((p) => !isSafePosterImageUrl(p))) {
        return { ok: false, status: 400, code: "INVALID_POSTER", message: "فرمت یا نشانی پوستر مجاز نیست." };
      }
    }
    if (collection === "notable_members") {
      const cleanName = String(item?.fullName || "").trim();
      if (!cleanName) {
        return { ok: false, status: 400, code: "INVALID_INPUT", message: "نام و نام خانوادگی عضو الزامی است." };
      }
      const rawPhoto = String(item?.photoUrl || "").trim();
      if (rawPhoto && !isSafePosterImageUrl(rawPhoto) && !/^\/api\/portal\/media\/[a-zA-Z0-9._-]+(\?.*)?$/i.test(rawPhoto)) {
        return { ok: false, status: 400, code: "INVALID_POSTER", message: "فرمت یا نشانی تصویر کارت مجاز نیست." };
      }
    }

    const list = this.state.cmsItems[collection] || [];
    const existing = list.find((x) => x.id === item?.id);
    if (collection === "venues" && String(item?.venueType || "").trim().toUpperCase() === "CLUB") {
      const cleanName = String(item?.name || "").trim().toLowerCase();
      const cleanGenre = String(item?.genreKey || "").trim().toLowerCase();
      const dupClub = list.find((v) => {
        if (!v || v.id === item?.id) return false;
        if (String(v.venueType || "").trim().toUpperCase() !== "CLUB") return false;
        const vName = String(v.name || "").trim().toLowerCase();
        const vGenre = String(v.genreKey || "").trim().toLowerCase();
        return (cleanName && vName === cleanName) || (cleanGenre && vGenre === cleanGenre);
      });
      if (dupClub) {
        return {
          ok: false,
          status: 409,
          code: "DUPLICATE_CLUB_CATEGORY",
          message: "این دسته‌بندی کلوب قبلاً ثبت شده است و امکان ثبت تکراری وجود ندارد.",
        };
      }
    }
    if (collection === "events" && auth.admin.role !== "Owner") {
      const perms = Array.isArray(auth.admin.permissions) ? auth.admin.permissions : [];
      const needed = [];
      if (!existing) needed.push("EVENTS_CREATE");
      else {
        const nextStatus = String(item?.status || existing.status || "").toUpperCase();
        const prevStatus = String(existing.status || "").toUpperCase();
        if (nextStatus === "ARCHIVED") needed.push("EVENTS_DELETE");
        else if (nextStatus !== prevStatus && ["PUBLISHED", "CANCELLED", "SCHEDULED", "DRAFT", "ACTIVE", "INACTIVE"].includes(nextStatus)) {
          needed.push("EVENTS_PUBLISH");
        }
        const onlyPosterChanged =
          (item?.imageUrl !== existing.imageUrl || JSON.stringify(item?.galleryImages || []) !== JSON.stringify(existing.galleryImages || [])) &&
          (item?.title || existing.title) === existing.title &&
          Number(item?.startEpochMs ?? existing.startEpochMs ?? 0) === Number(existing.startEpochMs ?? 0);
        if (onlyPosterChanged) {
          needed.push("EVENTS_POSTERS");
        } else {
          needed.push("EVENTS_EDIT");
        }
      }
      const missing = needed.find((p) => !hasEffectivePermission(perms, p));
      if (missing) {
        return { ok: false, status: 403, code: "INSUFFICIENT_PERMISSION", message: "مجوز کافی برای تغییر یا انتشار رویداد ندارید." };
      }
    }

    // Org Manager isolation check when managedOrganizationId is configured
    const managedOrg = String(auth.admin.managedOrganizationId || "").trim();
    if (auth.admin.role === "Org Manager" && managedOrg) {
      const targetOrg = String(item?.organizationId || item?.ownerId || item?.id || "").trim();
      if (targetOrg && targetOrg !== managedOrg) {
        return {
          ok: false,
          status: 403,
          code: "ORG_SCOPE_FORBIDDEN",
          message: "مدیر تشکل فقط مجاز به ویرایش داده‌های تشکل متبوع خود است.",
        };
      }
    }

    const id = item?.id || `${collection}_${crypto.randomBytes(4).toString("hex")}`;
    const nowMs = this.nowFn();
    const nowIso = new Date(nowMs).toISOString();
    const mediaMeta = collection === "media"
      ? (() => {
          const existingTs = resolveVideoTimestampMs(existing) || resolveVideoTimestampMs(item);
          const publishedAtMs = existingTs > 0 ? existingTs : nowMs;
          const preservedViews = Math.max(
            Number(existing?.viewCount || 0) || 0,
            Number(item?.viewCount || 0) || 0
          );
          return {
            publishedAtMs,
            createdAtMs: existing ? (Number(existing.createdAtMs) || publishedAtMs) : publishedAtMs,
            createdAt: existing?.createdAt || item?.createdAt || new Date(publishedAtMs).toISOString(),
            viewCount: Math.max(0, Math.floor(preservedViews)),
          };
        })()
      : {};
    const rawSaved = {
      ...item,
      ...mediaMeta,
      ...(auth.admin.role === "Org Manager" && managedOrg && !item?.organizationId ? { organizationId: managedOrg } : {}),
      id,
      updatedBy: auth.admin.username,
      createdBy: existing?.createdBy || item?.createdBy || auth.admin.username,
      updatedAt: nowIso,
    };
    const saved = collection === "workshops" ? normalizeWorkshopRecord(rawSaved) : rawSaved;
    const idx = list.findIndex((x) => x.id === id);
    if (idx >= 0) list[idx] = saved;
    else list.push(saved);
    this.state.cmsItems[collection] = list;

    let auditAction = "CMS_UPSERT";
    if (collection === "events") {
      if (!existing) auditAction = "CREATE_EVENT";
      else if (String(saved.status).toUpperCase() === "ARCHIVED") auditAction = "ARCHIVE_EVENT";
      else if (String(saved.status).toUpperCase() !== String(existing.status).toUpperCase()) auditAction = "PUBLISH_OR_STATUS_EVENT";
      else if (Number(saved.startEpochMs || 0) !== Number(existing.startEpochMs || 0) || Number(saved.endEpochMs || 0) !== Number(existing.endEpochMs || 0)) auditAction = "CHANGE_EVENT_SCHEDULE";
      else auditAction = "UPDATE_EVENT";
    } else if (collection === "event_countdown_timers") {
      auditAction = "UPDATE_TIMER";
    } else if (collection === "event_categories") {
      auditAction = "UPDATE_EVENT_CATEGORIES";
    }

    this._recordAuditLog({
      actorUsername: auth.admin.username,
      actorRole: auth.admin.role,
      action: auditAction,
      targetType: collection,
      targetId: id,
      summary: `ثبت/ویرایش در ${collection}: ${item?.title || item?.name || id}`,
    });
    this._persist();
    return { ok: true, status: 200, data: saved };
  }

  deleteCmsItem({ token, collection, id }) {
    const collectionPermMap = {
      categories: "PAGES",
      pages: "PAGES",
      organizations: "PAGES",
      floors: "PAGES",
      positions_config: "PAGES",
      social_links: "CAMPAIGNS",
      houses: "VENUES",
      clubs: "VENUES",
      chat_rooms: "REQUESTS",
      media: "MEDIA",
      events: "EVENTS_DELETE",
      event_categories: "EVENT_CATEGORIES",
      workshops: "EVENTS",
      artists: "ARTISTS",
      venues: "VENUES",
      stores: "VENUES",
      products: "VENUES",
      campaigns: "CAMPAIGNS",
      external_links: "CAMPAIGNS",
      news_posts: "MEDIA",
      internal_banners: "PAGES",
      barg_rizan_entries: "MEDIA",
      notable_members: "PAGES",
      suggestions: "REQUESTS",
      event_countdown_timers: "TIMERS",
      free_thinking_chairs: "CHAIRS",
    };
    const perm = collectionPermMap[collection];
    if (!perm) {
      return { ok: false, status: 400, code: "INVALID_COLLECTION", message: "مجموعه نامعتبر است." };
    }
    const auth = this.requireActiveAdmin(
      token,
      collection === "notable_members" ? {} : { requiredPermission: perm }
    );
    if (!auth.ok) return auth;
    if (collection === "notable_members" && auth.admin.role !== "Owner") {
      const perms = Array.isArray(auth.admin.permissions) ? auth.admin.permissions : [];
      if (!hasEffectivePermission(perms, "PAGES") && !hasEffectivePermission(perms, "ARTISTS")) {
        return { ok: false, status: 403, code: "INSUFFICIENT_PERMISSION", message: "دسترسی به حذف کارت‌های اعضا برای حساب شما فعال نیست." };
      }
    }
    if (collection === "event_categories" && auth.admin.role !== "Owner") {
      return { ok: false, status: 403, code: "OWNER_REQUIRED", message: "فقط مالک سامانه مجاز به حذف دسته‌بندی رویدادها است." };
    }
    const list = this.state.cmsItems[collection] || [];
    const target = list.find((x) => x.id === id);
    const managedOrg = String(auth.admin.managedOrganizationId || "").trim();
    if (auth.admin.role === "Org Manager" && managedOrg && target) {
      const targetOrg = String(target.organizationId || target.ownerId || "").trim();
      if (targetOrg && targetOrg !== managedOrg) {
        return { ok: false, status: 403, code: "ORG_SCOPE_FORBIDDEN", message: "حذف خارج از محدوده تشکل مجاز نیست." };
      }
    }
    this.state.cmsItems[collection] = list.filter((x) => x.id !== id);
    this._recordAuditLog({
      actorUsername: auth.admin.username,
      actorRole: auth.admin.role,
      action: collection === "events" ? "DELETE_EVENT" : "CMS_DELETE",
      targetType: collection,
      targetId: id,
      summary: `حذف از ${collection}: ${id}`,
    });
    this._persist();
    return { ok: true, status: 200, data: { deleted: true, id } };
  }

  submitChairRegistration({ token = "", chairId = "", userName = "", phone = "", firstName = "", lastName = "", submissionKind = "ATTENDEE", proposedTopic = "", notes = "", applicantProfileSnapshot = null }) {
    const cleanToken = String(token || "").trim();
    const rawAuth = cleanToken ? this.verifyToken(cleanToken) : { ok: false, code: "UNAUTHORIZED" };
    const allowedKinds = ["ATTENDEE", "VIEWER", "SPEAKER", "AMBASSADOR", "RESEARCHER", "TOPIC_PROPOSAL"];
    const upperKind = String(submissionKind || "ATTENDEE").trim().toUpperCase();
    const validKind = allowedKinds.includes(upperKind) ? upperKind : "ATTENDEE";
    const isGuestAllowedChairKind = ["ATTENDEE", "VIEWER", "RESEARCHER", "SPEAKER", "AMBASSADOR", "TOPIC_PROPOSAL"].includes(validKind);
    const isGuest = !rawAuth.ok || !rawAuth.user;
    if (isGuest && !isGuestAllowedChairKind) {
      return rawAuth.ok ? { ok: false, status: 400, code: "USER_REQUIRED", message: "ثبت درخواست کرسی از حساب کاربری انجام می‌شود." } : rawAuth;
    }
    const isOpenViewer = validKind === "ATTENDEE" || validKind === "VIEWER";
    const chairEntitlementKey = resolveEventRoleEntitlement({
      eventKey: "FREE_THINKING_CHAIRS",
      roleKey: validKind,
    });
    const nowIso = new Date(this.nowFn()).toISOString();
    const contact = isGuest
      ? {
          firstName: String(firstName || "").trim(),
          lastName: String(lastName || "").trim(),
          fullName: `${String(firstName || "").trim()} ${String(lastName || "").trim()}`.trim() || String(userName || "").trim(),
          phone: normalizePhone(phone) || String(phone || "").trim(),
        }
      : resolveSubmittedContact(rawAuth.user, { firstName, lastName, userName, phone });
    const cleanName = String(contact.fullName || "").trim();
    const cleanPhone = String(contact.phone || (!isGuest ? rawAuth.user.phone : "") || "").trim();
    if (cleanName.length < 2 || (isGuest && isFakeGuestName(cleanName))) {
      return { ok: false, status: 400, code: "INVALID_NAME", message: "لطفاً نام و نام خانوادگی واقعی خود را وارد کنید." };
    }
    if (!normalizePhone(cleanPhone)) {
      return { ok: false, status: 400, code: "INVALID_CONTACT", message: "شماره تماس معتبر وارد کنید." };
    }
    if (validKind === "TOPIC_PROPOSAL" && String(proposedTopic || "").trim().length < 3) {
      return { ok: false, status: 400, code: "TOPIC_REQUIRED", message: "موضوع پیشنهادی را بنویسید." };
    }
    const actorId = isGuest
      ? `guest:${crypto.createHash("sha256").update(normalizePhone(cleanPhone)).digest("hex").slice(0, 12)}`
      : rawAuth.user.userId;
    const snapshot = isGuest
      ? {
          firstName: String(contact.firstName || cleanName.split(/\s+/)[0] || "").slice(0, 80),
          lastName: String(contact.lastName || cleanName.split(/\s+/).slice(1).join(" ") || "").slice(0, 80),
          fullName: cleanName.slice(0, 120),
          phone: normalizePhone(cleanPhone),
          isGuest: true,
          submittedAt: nowIso,
        }
      : buildApplicantProfileSnapshot(
          rawAuth.user,
          { firstName, lastName, userName: cleanName, phone: cleanPhone, applicantProfileSnapshot },
          nowIso
        );
    this.state.chairRegistrations = this.state.chairRegistrations || [];
    const trackingCode = generateRequestTrackingCode();
    const item = {
      id: `chreg_${crypto.randomBytes(6).toString("hex")}`,
      trackingCode,
      chairId: String(chairId || "").trim().slice(0, 128),
      userId: actorId,
      linkedUserId: isGuest ? "" : actorId,
      isGuest,
      userName: (cleanName || cleanPhone).slice(0, 120),
      phone: cleanPhone.slice(0, 40),
      submissionKind: validKind,
      entitlementKey: chairEntitlementKey || "",
      requiresExpertApproval: !isOpenViewer,
      proposedTopic: String(proposedTopic || "").trim().slice(0, 400),
      notes: String(notes || "").trim().slice(0, 2000),
      applicantProfileSnapshot: snapshot,
      status: isOpenViewer ? "APPROVED" : "PENDING",
      adminNote: isOpenViewer ? "دسترسی آزاد تماشاگر کرسی آزاداندیشی" : "",
      unifiedMembershipRecordId: "",
      createdAt: nowIso,
    };
    if (!isGuest && ["AMBASSADOR", "RESEARCHER", "SPEAKER"].includes(validKind) && chairEntitlementKey) {
      const mirrored = createUnifiedMembershipRequest(this.state, {
        user: rawAuth.user,
        entitlementKey: chairEntitlementKey,
        source: "FREE_THINKING_CHAIRS",
        note: item.notes || item.proposedTopic || `درخواست ${validKind} در کرسی آزاداندیشی`,
        targetRef: item.id,
        applicantProfileSnapshot: snapshot,
        nowMs: this.nowFn(),
      });
      if (mirrored.ok && mirrored.data?.id) {
        item.unifiedMembershipRecordId = mirrored.data.id;
      } else if (mirrored.record?.id) {
        item.unifiedMembershipRecordId = mirrored.record.id;
      }
    }
    this.state.chairRegistrations.unshift(item);
    // Mirror into central requests queue so admin & My Requests stay unified
    this.state.requests = this.state.requests || [];
    this.state.requests.push({
      id: item.id,
      trackingCode,
      sourceModule: "FREE_THINKING_CHAIRS",
      userId: actorId,
      linkedUserId: isGuest ? "" : actorId,
      isGuest,
      firstName: snapshot.firstName || "",
      lastName: snapshot.lastName || "",
      userName: item.userName,
      phone: item.phone,
      requestType: validKind === "RESEARCHER" ? "CHAIR_RESEARCHER" : "FREE_THINKING_CHAIRS",
      categoryGroup: "PROGRAMS",
      categoryId: "CHAIRS",
      subcategoryId: validKind,
      requestSubtype: validKind,
      targetTitle: item.proposedTopic || `کرسی آزاداندیشی (${validKind})`,
      description: item.notes || item.proposedTopic || "",
      participantRole: validKind,
      entitlementKey: item.entitlementKey,
      status: isOpenViewer ? "APPROVED" : "NEW",
      reviewNotes: item.adminNote || "",
      publicResponse: item.adminNote || "",
      internalNote: "",
      attachments: [],
      liaisons: [],
      createdAt: nowIso,
      updatedAt: nowIso,
    });
    this._persist();
    return { ok: true, status: 201, data: item };
  }

  listChairRegistrations({ token }) {
    const auth = this.verifyToken(token);
    if (!auth.ok) return auth;
    const all = this.state.chairRegistrations || [];
    if (auth.audience === "admin") {
      const check = this.requireActiveAdmin(token, { requiredPermission: "CHAIRS" });
      if (!check.ok) {
        const reqCheck = this.requireActiveAdmin(token, { requiredPermission: "REQUESTS" });
        if (!reqCheck.ok) return check;
      }
      return { ok: true, status: 200, data: { registrations: all } };
    }
    return {
      ok: true,
      status: 200,
      data: { registrations: all.filter((r) => r.userId === auth.user.userId) },
    };
  }

  updateChairRegistrationStatus({ token, registrationId, status, adminNote = "" }) {
    const auth = this.requireActiveAdmin(token, { requiredPermission: "CHAIRS" });
    if (!auth.ok) return auth;
    if (!["PENDING", "APPROVED", "REJECTED"].includes(status)) {
      return { ok: false, status: 400, code: "INVALID_STATUS", message: "وضعیت معتبر نیست." };
    }
    const target = (this.state.chairRegistrations || []).find((r) => r.id === registrationId);
    if (!target) {
      return { ok: false, status: 404, code: "NOT_FOUND", message: "ثبت‌نام یا پیشنهاد کرسی یافت نشد." };
    }
    target.status = status;
    if (adminNote) target.adminNote = String(adminNote).trim().slice(0, 1000);
    target.updatedAt = new Date(this.nowFn()).toISOString();
    if (target.unifiedMembershipRecordId && (status === "APPROVED" || status === "REJECTED")) {
      applyAdminMembershipAction(this.state, {
        recordId: target.unifiedMembershipRecordId,
        action: status === "APPROVED" ? "APPROVE" : "REJECT",
        admin: auth.admin,
        note: target.adminNote || "",
        nowMs: this.nowFn(),
      });
    }
    this._recordAuditLog({
      actorUsername: auth.admin.username,
      actorRole: auth.admin.role,
      action: "CHAIR_REGISTRATION_REVIEW",
      targetType: "chair_registrations",
      targetId: registrationId,
      summary: `تغییر وضعیت درخواست کرسی ${registrationId} به ${status}`,
    });
    this._persist();
    return { ok: true, status: 200, data: target };
  }

  _enrichMembership(item) {
    const u = this.state.users[item.userId];
    return {
      ...item,
      userName: item.userName || u?.fullName || "",
      userPhone: item.userPhone || u?.phone || "",
      oneTimeCode: item.oneTimeCode || "",
      codeGeneratedAt: item.codeGeneratedAt || "",
      codeUsedAt: item.codeUsedAt || "",
      reviewedByAdminId: item.reviewedByAdminId || "",
      reviewedAt: item.reviewedAt || "",
      reviewNotes: item.reviewNotes || "",
      statusHistory: Array.isArray(item.statusHistory) ? item.statusHistory : [],
    };
  }

  _normalizeOrganizationId(orgId) {
    const clean = String(orgId || "").trim().slice(0, 128);
    if (clean === "org_independent" || clean === "org_external_musicians") return "org_musicians";
    return clean;
  }

  _normalizeOrganizationSectorKey(sectorKey, orgId = "") {
    const upper = String(sectorKey || "").trim().toUpperCase();
    if (upper === "STUDENT_SCHOOL" || upper === "UNIVERSITY" || upper === "CIVIC" || upper === "MUSICIANS") {
      return upper;
    }
    if (upper === "INDEPENDENT") return "MUSICIANS";
    const id = String(orgId || "").trim();
    if (id === "org_student") return "STUDENT_SCHOOL";
    if (id === "org_university") return "UNIVERSITY";
    if (id === "org_citizens") return "CIVIC";
    return "MUSICIANS";
  }

  _normalizeOrganizationRecord(org) {
    if (!org || typeof org !== "object") return org;
    const id = this._normalizeOrganizationId(org.id);
    const sectorKey = this._normalizeOrganizationSectorKey(org.sectorKey || org.sector_key, id);
    const isUnifiedMusicians = id === "org_musicians";
    const rawName = String(org.name || "").trim();
    const consolidatedName = isUnifiedMusicians && (!rawName || rawName === "تشکل نوازندگان")
      ? "تشکل نوازندگان و موزیسین‌های خارج از مجموعه"
      : rawName;
    return {
      ...org,
      id,
      name: consolidatedName,
      sectorKey,
      sector_key: sectorKey,
    };
  }

  _deduplicateMemberships(list) {
    const statusPriority = { APPROVED: 3, PENDING: 2, REJECTED: 1 };
    const merged = new Map();
    for (const raw of list || []) {
      const normalizedOrgId = this._normalizeOrganizationId(raw.organizationId || raw.organization_id);
      const userId = String(raw.userId || raw.user_id || "").trim();
      const trackKey = String(raw.trackKey || raw.track_key || "PUBLIC").trim().toUpperCase();
      const subUnit = String(raw.subUnit || raw.sub_unit || "").trim();
      const dedupeKey = `${userId}|${normalizedOrgId}|${trackKey}|${subUnit}`;
      const candidate = { ...raw, organizationId: normalizedOrgId };
      const prev = merged.get(dedupeKey);
      if (!prev) {
        merged.set(dedupeKey, candidate);
      } else {
        const prevPrio = statusPriority[String(prev.status || "").toUpperCase()] || 0;
        const candPrio = statusPriority[String(candidate.status || "").toUpperCase()] || 0;
        if (candPrio > prevPrio) {
          merged.set(dedupeKey, candidate);
        }
      }
    }
    return Array.from(merged.values());
  }

  listUserMemberships({ token }) {
    const auth = this.verifyToken(token);
    if (!auth.ok) return auth;
    const rawItems = auth.audience === "admin"
      ? this.state.orgMemberships
      : this.state.orgMemberships.filter((m) => m.userId === auth.user.userId);
    const items = this._deduplicateMemberships(rawItems).map((m) => this._enrichMembership(m));
    return { ok: true, status: 200, data: { memberships: items } };
  }

  requestOrgMembership({
    token,
    organizationId,
    trackKey = "PUBLIC",
    subUnit = "",
    firstName = "",
    lastName = "",
    userName = "",
    phone = "",
    applicantProfileSnapshot = null,
    confirmProfileOverwrite = false,
  }) {
    const auth = this.verifyToken(token);
    if (!auth.ok) return auth;
    if (!auth.user) {
      return { ok: false, status: 400, code: "USER_REQUIRED", message: "ثبت عضویت تشکل از حساب کاربری انجام می‌شود." };
    }
    const cleanOrg = this._normalizeOrganizationId(organizationId);
    if (!cleanOrg) {
      return { ok: false, status: 400, code: "ORG_REQUIRED", message: "تشکل مورد نظر را انتخاب کنید." };
    }
    const validTrack = ["PUBLIC", "SPECIALIZED", "ATLAS", "ANGELS"].includes(trackKey) ? trackKey : "PUBLIC";
    const cleanSubUnit = String(subUnit || "").trim().slice(0, 160);
    const nowIso = new Date(this.nowFn()).toISOString();
    const profileSync = syncUserProfileFromSubmission(
      auth.user,
      { firstName, lastName, userName, phone, applicantProfileSnapshot },
      { usersMap: this.state.users, nowIso, confirmOverwrite: Boolean(confirmProfileOverwrite) }
    );
    const contact = resolveSubmittedContact(auth.user, { firstName, lastName, userName, phone });
    const snapshot = buildApplicantProfileSnapshot(
      auth.user,
      { firstName, lastName, userName: contact.fullName, phone: contact.phone, organizationId: cleanOrg, applicantProfileSnapshot },
      nowIso
    );
    const existing = this.state.orgMemberships.find(
      (m) =>
        m.userId === auth.user.userId &&
        this._normalizeOrganizationId(m.organizationId) === cleanOrg &&
        m.trackKey === validTrack &&
        m.subUnit === cleanSubUnit
    );
    if (existing) {
      if (profileSync.changed) this._persist();
      return {
        ok: true,
        status: 200,
        data: {
          ...this._enrichMembership({ ...existing, organizationId: cleanOrg }),
          profileSync,
        },
      };
    }
    const item = {
      id: `mem_${crypto.randomBytes(6).toString("hex")}`,
      userId: auth.user.userId,
      firstName: (snapshot.firstName || auth.user.firstName || "").slice(0, 80),
      lastName: (snapshot.lastName || auth.user.lastName || "").slice(0, 80),
      userName: (contact.fullName || auth.user.fullName || "").slice(0, 120),
      userPhone: (contact.phone || auth.user.phone || "").slice(0, 40),
      applicantProfileSnapshot: snapshot,
      ...(profileSync.hasConflict ? { identityConflict: { hasConflict: true, conflicts: profileSync.conflicts } } : {}),
      organizationId: cleanOrg,
      trackKey: validTrack,
      subUnit: cleanSubUnit,
      status: "PENDING",
      oneTimeCode: "",
      codeGeneratedAt: "",
      codeUsedAt: "",
      reviewedByAdminId: "",
      reviewedAt: "",
      reviewNotes: "",
      statusHistory: [
        {
          fromStatus: "",
          toStatus: "PENDING",
          adminId: auth.user.userId,
          adminRole: auth.user.role || "USER",
          timestamp: nowIso,
          codeGenerated: false,
          note: "ثبت درخواست عضویت",
        },
      ],
      createdAt: nowIso,
      updatedAt: nowIso,
    };
    this.state.orgMemberships.push(item);
    this._persist();
    return {
      ok: true,
      status: 201,
      data: {
        ...this._enrichMembership(item),
        profileSync,
      },
    };
  }

  updateOrgMembershipStatus({ token, membershipId, status, reviewNotes = "" }) {
    const auth = this.requireActiveAdmin(token, { requiredPermission: "REQUESTS" });
    if (!auth.ok) return auth;
    const normalizedStatus = String(status || "").trim().toUpperCase();
    if (!MEMBERSHIP_STATUSES.includes(normalizedStatus)) {
      return { ok: false, status: 400, code: "INVALID_STATUS", message: "وضعیت عضویت معتبر نیست." };
    }
    const target = this.state.orgMemberships.find((m) => m.id === membershipId);
    if (!target) {
      return { ok: false, status: 404, code: "NOT_FOUND", message: "درخواست عضویت یافت نشد." };
    }
    const prevStatus = target.status || "PENDING";
    const nowIso = new Date(this.nowFn()).toISOString();
    const cleanNotes = String(reviewNotes || "").trim().slice(0, 1500);
    const codeGenerated = normalizedStatus === "APPROVED";
    if (codeGenerated) {
      target.oneTimeCode = generateSixDigitCode();
      target.codeGeneratedAt = nowIso;
      target.codeUsedAt = "";
    } else {
      target.oneTimeCode = "";
      target.codeGeneratedAt = "";
      target.codeUsedAt = "";
    }
    target.status = normalizedStatus;
    if (cleanNotes) target.reviewNotes = cleanNotes;
    target.reviewedByAdminId = auth.admin.username;
    target.reviewedAt = nowIso;
    target.updatedAt = nowIso;
    target.statusHistory = Array.isArray(target.statusHistory) ? target.statusHistory : [];
    target.statusHistory.push({
      fromStatus: prevStatus,
      toStatus: normalizedStatus,
      adminId: auth.admin.username,
      adminRole: auth.admin.role,
      timestamp: nowIso,
      codeGenerated,
      note: cleanNotes,
    });
    const enriched = this._enrichMembership(target);
    this._recordAuditLog({
      actorUsername: auth.admin.username,
      actorRole: auth.admin.role,
      action: "MEMBERSHIP_STATUS_CHANGE",
      targetType: "user_organization_memberships",
      targetId: membershipId,
      summary: `تغییر وضعیت عضویت ${enriched.userPhone || target.userId} از ${prevStatus} به ${normalizedStatus}${codeGenerated ? " (کد یک‌بارمصرف ۶ رقمی صادر شد)" : ""}`,
      metadata: {
        fromStatus: prevStatus,
        toStatus: normalizedStatus,
        userId: target.userId,
        userPhone: enriched.userPhone,
        codeGenerated,
      },
    });
    this._persist();
    return { ok: true, status: 200, data: enriched };
  }

  verifyMembershipOneTimeCode({ token, code, membershipId = "", requestId = "" }) {
    const auth = this.verifyToken(token);
    if (!auth.ok) return auth;
    const cleanCode = String(code || "").trim();
    if (!/^\d{6}$/.test(cleanCode)) {
      return { ok: false, status: 400, code: "INVALID_CODE_FORMAT", message: "کد یک‌بارمصرف باید ۶ رقم باشد." };
    }
    const nowIso = new Date(this.nowFn()).toISOString();
    const isAdmin = auth.audience === "admin";
    if (membershipId) {
      const target = this.state.orgMemberships.find((m) => m.id === membershipId);
      if (!target) return { ok: false, status: 404, code: "NOT_FOUND", message: "درخواست عضویت یافت نشد." };
      if (!isAdmin && target.userId !== auth.user.userId) {
        return { ok: false, status: 403, code: "FORBIDDEN", message: "دسترسی غیرمجاز." };
      }
      if (target.status !== "APPROVED" || !target.oneTimeCode || target.oneTimeCode !== cleanCode) {
        return { ok: false, status: 400, code: "INVALID_CODE", message: "کد واردشده معتبر یا فعال نیست." };
      }
      if (target.codeUsedAt) {
        return { ok: false, status: 409, code: "CODE_ALREADY_USED", message: "این کد یک‌بارمصرف قبلاً استفاده شده است." };
      }
      target.codeUsedAt = nowIso;
      target.updatedAt = nowIso;
      this._persist();
      return { ok: true, status: 200, data: this._enrichMembership(target) };
    }
    if (requestId) {
      const target = this.state.requests.find((r) => r.id === requestId);
      if (!target) return { ok: false, status: 404, code: "NOT_FOUND", message: "درخواست یافت نشد." };
      if (!isAdmin && target.userId !== auth.user.userId) {
        return { ok: false, status: 403, code: "FORBIDDEN", message: "دسترسی غیرمجاز." };
      }
      if (target.status !== "APPROVED" || !target.oneTimeCode || target.oneTimeCode !== cleanCode) {
        return { ok: false, status: 400, code: "INVALID_CODE", message: "کد واردشده معتبر یا فعال نیست." };
      }
      if (target.codeUsedAt) {
        return { ok: false, status: 409, code: "CODE_ALREADY_USED", message: "این کد یک‌بارمصرف قبلاً استفاده شده است." };
      }
      target.codeUsedAt = nowIso;
      target.updatedAt = nowIso;
      this._persist();
      return { ok: true, status: 200, data: target };
    }
    return { ok: false, status: 400, code: "TARGET_REQUIRED", message: "شناسه عضویت یا درخواست الزامی است." };
  }

  getServerTime() {
    const serverNowMs = this.nowFn();
    return { ok: true, status: 200, data: { serverNowMs, iso: new Date(serverNowMs).toISOString() } };
  }

  _resolveBargRizanActorId(token) {
    if (!token) return "";
    const auth = this.verifyToken(token);
    if (!auth?.ok) return "";
    if (auth.audience === "admin" && auth.admin) return `admin:${auth.admin.id || auth.admin.username}`;
    if (auth.audience === "user" && auth.user?.userId) return `user:${auth.user.userId}`;
    return "";
  }

  _canManageBargRizanMedia(auth) {
    if (!auth?.ok || auth.audience !== "admin" || !auth.admin) return false;
    if (auth.admin.role === "Owner" || auth.admin.role === "Admin") return true;
    const perms = Array.isArray(auth.admin.permissions) ? auth.admin.permissions : [];
    return hasEffectivePermission(perms, "MEDIA");
  }

  getPortalConfig(args = {}) {
    const viewerActorId = this._resolveBargRizanActorId(args?.token || "");
    const cfg = { ...(this.state.portalConfig || {}) };
    delete cfg.mok_team_forum_access;
    if (cfg.mok_barg_rizan_videos) {
      cfg.mok_barg_rizan_videos = enrichArchiveVideosConfigWithEngagement(
        this.state,
        cfg.mok_barg_rizan_videos,
        viewerActorId
      );
    }
    if (!cfg.mok_active_ensembles_config) {
      cfg.mok_active_ensembles_config = createDefaultActiveEnsemblesConfig();
    } else {
      cfg.mok_active_ensembles_config = sanitizeActiveEnsemblesConfig(
        cfg.mok_active_ensembles_config,
        cfg.mok_active_ensembles_config.updatedBy || "",
        cfg.mok_active_ensembles_config.updatedAtEpochMs || this.nowFn()
      );
    }
    if (!cfg.mok_events_banners && cfg.mok_event_banners) cfg.mok_events_banners = cfg.mok_event_banners;
    if (!cfg.mok_event_banners && cfg.mok_events_banners) cfg.mok_event_banners = cfg.mok_events_banners;
    if (!cfg.mok_event_calendar_entries && cfg.mok_event_calendar) cfg.mok_event_calendar_entries = cfg.mok_event_calendar;
    if (!cfg.mok_event_calendar && cfg.mok_event_calendar_entries) cfg.mok_event_calendar = cfg.mok_event_calendar_entries;
    return { ok: true, status: 200, data: { ...cfg, serverNowMs: this.nowFn() } };
  }

  getPortalSync(args = {}) {
    const viewerActorId = this._resolveBargRizanActorId(args?.token || "");
    const cms = this.state.cmsItems || {};
    const collections = {};
    const publicCollections = [
      "categories", "pages", "organizations", "floors", "positions_config",
      "social_links", "houses", "clubs", "media", "events", "event_categories",
      "workshops", "artists", "venues", "stores", "products", "campaigns",
      "external_links", "contact_settings", "news_posts", "internal_banners",
      "barg_rizan_entries", "notable_members", "event_countdown_timers", "free_thinking_chairs",
    ];
    for (const key of publicCollections) {
      const arr = Array.isArray(cms[key]) ? cms[key] : [];
      if (key === "organizations") {
        collections[key] = arr.map((org) => this._normalizeOrganizationRecord(org));
      } else if (key === "workshops") {
        collections[key] = arr.map((ws) => normalizeWorkshopRecord(ws));
      } else if (key === "media") {
        collections[key] = enrichMediaListWithEngagement(this.state, arr, viewerActorId);
      } else {
        collections[key] = arr;
      }
    }
    const safePortalConfig = { ...(this.state.portalConfig || {}) };
    delete safePortalConfig.mok_team_forum_access;
    if (safePortalConfig.mok_barg_rizan_videos) {
      safePortalConfig.mok_barg_rizan_videos = enrichArchiveVideosConfigWithEngagement(
        this.state,
        safePortalConfig.mok_barg_rizan_videos,
        viewerActorId
      );
    }
    if (!safePortalConfig.mok_events_banners && safePortalConfig.mok_event_banners) {
      safePortalConfig.mok_events_banners = safePortalConfig.mok_event_banners;
    }
    if (!safePortalConfig.mok_event_banners && safePortalConfig.mok_events_banners) {
      safePortalConfig.mok_event_banners = safePortalConfig.mok_events_banners;
    }
    if (!safePortalConfig.mok_event_calendar_entries && safePortalConfig.mok_event_calendar) {
      safePortalConfig.mok_event_calendar_entries = safePortalConfig.mok_event_calendar;
    }
    if (!safePortalConfig.mok_event_calendar && safePortalConfig.mok_event_calendar_entries) {
      safePortalConfig.mok_event_calendar = safePortalConfig.mok_event_calendar_entries;
    }
    if (!safePortalConfig.mok_active_ensembles_config) {
      safePortalConfig.mok_active_ensembles_config = createDefaultActiveEnsemblesConfig();
    } else {
      safePortalConfig.mok_active_ensembles_config = sanitizeActiveEnsemblesConfig(
        safePortalConfig.mok_active_ensembles_config,
        safePortalConfig.mok_active_ensembles_config.updatedBy || "",
        safePortalConfig.mok_active_ensembles_config.updatedAtEpochMs || this.nowFn()
      );
    }
    const callerRole = this._resolveStructureCallerRole(args?.token || "");
    const appStructure = buildPublicStructurePayload(this.state, callerRole, this.nowFn());
    safePortalConfig.mok_app_structure = appStructure;
    const syncHashInput = JSON.stringify({
      structEtag: appStructure.etag,
      wsIds: (collections.workshops || []).map((w) => `${w.id}:${w.updatedAt || ""}:${w.active !== false}`),
      evIds: (collections.events || []).map((e) => `${e.id}:${e.updatedAt || ""}`),
      cmsAt: safePortalConfig.mok_cms_config?.updatedAtEpochMs || 0,
      themeAt: safePortalConfig.mok_card_theme_config?.updatedAtEpochMs || 0,
      ensAt: safePortalConfig.mok_active_ensembles_config?.updatedAtEpochMs || 0,
    });
    const syncEtag = `"mok-sync-v${appStructure.version}-${crypto.createHash("sha256").update(syncHashInput).digest("hex").slice(0, 20)}"`;
    return {
      ok: true,
      status: 200,
      etag: syncEtag,
      data: {
        serverNowMs: this.nowFn(),
        syncVersion: appStructure.version,
        syncEtag,
        portalConfig: safePortalConfig,
        appStructure,
        teamForumPublicInfo: { ...TEAM_FORUM_PUBLIC_INFO },
        btmoOverview: getBtmoPublicOverview(this.state, this.nowFn()).data,
        collections,
      },
    };
  }

  _resolveStructureCallerRole(token = "") {
    const clean = String(token || "").trim();
    if (!clean) return "";
    const adminRes = this.requireActiveAdmin(clean);
    if (adminRes.ok) {
      return adminRes.admin.role === "Owner" ? "OWNER" : "ADMIN";
    }
    const userRes = typeof this.verifyUserSession === "function" ? this.verifyUserSession(clean) : null;
    if (userRes?.ok && userRes.user) {
      const role = String(userRes.user.role || "USER").toUpperCase();
      if (role === "MEMBER" || userRes.user.isMember) return "MEMBER";
      return "AUTHENTICATED";
    }
    return "";
  }

  _requireAppStructureAdmin(token) {
    const auth = this.requireActiveAdmin(token);
    if (!auth.ok) return auth;
    if (auth.admin.role !== "Owner" && auth.admin.role !== "Admin") {
      const perms = Array.isArray(auth.admin.permissions) ? auth.admin.permissions : [];
      if (!hasEffectivePermission(perms, "PAGES")) {
        return {
          ok: false,
          status: 403,
          code: "INSUFFICIENT_PERMISSION",
          message: "فقط مالک، مدیر ارشد یا ادمین دارای دسترسی صفحات مجاز به مدیریت ساختار برنامه است.",
        };
      }
    }
    return auth;
  }

  getPublicAppStructure({ token = "" } = {}) {
    const role = this._resolveStructureCallerRole(token);
    const payload = buildPublicStructurePayload(this.state, role, this.nowFn());
    return { ok: true, status: 200, etag: payload.etag, data: payload };
  }

  getAdminAppStructure({ token = "" } = {}) {
    const auth = this._requireAppStructureAdmin(token);
    if (!auth.ok) return auth;
    return { ok: true, status: 200, data: getAdminStructurePayload(this.state, this.nowFn()) };
  }

  saveAppStructureDraft({ token = "", nodes = [], featureFlags = null } = {}) {
    const auth = this._requireAppStructureAdmin(token);
    if (!auth.ok) return auth;
    const actor = auth.admin.displayName || auth.admin.username || auth.admin.phone || "";
    const res = saveDraftStructure(this.state, nodes, featureFlags, actor, this.nowFn());
    if (!res.ok) return { ok: false, status: 400, code: res.code, message: res.message };
    this._recordAuditLog({
      actorUsername: auth.admin.username,
      actorRole: auth.admin.role,
      action: "UPDATE_APP_STRUCTURE_DRAFT",
      targetType: "portal_config",
      targetId: "mok_app_structure",
      summary: `به‌روزرسانی پیش‌نویس ساختار برنامه (${res.config.draftNodes.length} بخش)`,
    });
    this._persist();
    return { ok: true, status: 200, data: getAdminStructurePayload(this.state, this.nowFn()) };
  }

  upsertAppStructureNode({ token = "", node = null } = {}) {
    const auth = this._requireAppStructureAdmin(token);
    if (!auth.ok) return auth;
    const actor = auth.admin.displayName || auth.admin.username || auth.admin.phone || "";
    const res = upsertDraftNode(this.state, node, actor, this.nowFn());
    if (!res.ok) return { ok: false, status: 400, code: res.code, message: res.message };
    this._recordAuditLog({
      actorUsername: auth.admin.username,
      actorRole: auth.admin.role,
      action: "UPSERT_APP_STRUCTURE_NODE",
      targetType: "app_structure_node",
      targetId: String(node?.id || ""),
      summary: `ذخیره بخش «${String(node?.title || "").slice(0, 60)}» در پیش‌نویس ساختار برنامه`,
    });
    this._persist();
    return { ok: true, status: 200, data: getAdminStructurePayload(this.state, this.nowFn()) };
  }

  deleteAppStructureNode({ token = "", nodeId = "" } = {}) {
    const auth = this._requireAppStructureAdmin(token);
    if (!auth.ok) return auth;
    const actor = auth.admin.displayName || auth.admin.username || auth.admin.phone || "";
    const res = deleteDraftNode(this.state, nodeId, actor, this.nowFn());
    if (!res.ok) return { ok: false, status: res.code === "NOT_FOUND" ? 404 : 400, code: res.code, message: res.message };
    this._recordAuditLog({
      actorUsername: auth.admin.username,
      actorRole: auth.admin.role,
      action: "DELETE_APP_STRUCTURE_NODE",
      targetType: "app_structure_node",
      targetId: String(nodeId || ""),
      summary: `حذف بخش ${String(nodeId || "")} از پیش‌نویس ساختار برنامه`,
    });
    this._persist();
    return { ok: true, status: 200, data: getAdminStructurePayload(this.state, this.nowFn()) };
  }

  publishAppStructure({ token = "", note = "" } = {}) {
    const auth = this._requireAppStructureAdmin(token);
    if (!auth.ok) return auth;
    const actor = auth.admin.displayName || auth.admin.username || auth.admin.phone || "";
    const res = publishAppStructure(this.state, note, actor, this.nowFn());
    if (!res.ok) return { ok: false, status: 400, code: res.code, message: res.message };
    this._recordAuditLog({
      actorUsername: auth.admin.username,
      actorRole: auth.admin.role,
      action: "PUBLISH_APP_STRUCTURE",
      targetType: "portal_config",
      targetId: "mok_app_structure",
      summary: `انتشار نسخه ${res.config.publishedVersion} ساختار برنامه (${res.config.publishedNodes.length} بخش)`,
    });
    this._persist();
    return { ok: true, status: 200, data: getAdminStructurePayload(this.state, this.nowFn()) };
  }

  rollbackAppStructure({ token = "", version = 0 } = {}) {
    const auth = this._requireAppStructureAdmin(token);
    if (!auth.ok) return auth;
    const actor = auth.admin.displayName || auth.admin.username || auth.admin.phone || "";
    const res = rollbackAppStructure(this.state, version, actor, this.nowFn());
    if (!res.ok) return { ok: false, status: 404, code: res.code, message: res.message };
    this._recordAuditLog({
      actorUsername: auth.admin.username,
      actorRole: auth.admin.role,
      action: "ROLLBACK_APP_STRUCTURE",
      targetType: "portal_config",
      targetId: "mok_app_structure",
      summary: `بازگشت ساختار برنامه به نسخه ${version} و انتشار نسخه جدید ${res.config.publishedVersion}`,
    });
    this._persist();
    return { ok: true, status: 200, data: getAdminStructurePayload(this.state, this.nowFn()) };
  }

  savePortalConfig({ token, key, value }) {
    if (key === "mok_team_forum_access") {
      const authCheck = this.requireActiveAdmin(token);
      if (!authCheck.ok) return authCheck;
      return {
        ok: false,
        status: 400,
        code: "USE_DEDICATED_ENDPOINT",
        message: "برای مدیریت دسترسی تالار هم‌اندیشی و مدیریت MOK باید از مسیر اختصاصی استفاده شود.",
      };
    }
    const isOwnerOnlyKey = ["mok_events_display_config", "mok_event_categories"].includes(key);
    const isCardThemeKey = key === "mok_card_theme_config";
    const isCmsConfigKey = key === "mok_cms_config";
    const isTrebleClefKey = key === "mok_smart_treble_clef_config";
    const isAppUpdateKey = key === "mok_app_update_config";
    const isActiveEnsemblesKey = key === "mok_active_ensembles_config";
    const isBtmoShowcaseKey = key === "mok_btmo_showcase";
    const perm = key === "mok_barg_rizan_videos" ? "MEDIA" : "PAGES";
    const auth = this.requireActiveAdmin(
      token,
      isOwnerOnlyKey
        ? { requiredRoles: ["Owner"] }
        : (key === "mok_notable_members" || isBtmoShowcaseKey || isCardThemeKey || isCmsConfigKey || isTrebleClefKey || isAppUpdateKey || isActiveEnsemblesKey)
          ? {}
          : { requiredPermission: perm }
    );
    if (!auth.ok) return auth;
    if (key === "mok_notable_members" && auth.admin.role !== "Owner") {
      const perms = Array.isArray(auth.admin.permissions) ? auth.admin.permissions : [];
      if (!hasEffectivePermission(perms, "PAGES") && !hasEffectivePermission(perms, "ARTISTS")) {
        return { ok: false, status: 403, code: "INSUFFICIENT_PERMISSION", message: "دسترسی به تنظیمات کارت‌های اعضا برای حساب شما فعال نیست." };
      }
    }
    if (isBtmoShowcaseKey && auth.admin.role !== "Owner" && auth.admin.role !== "Admin") {
      const perms = Array.isArray(auth.admin.permissions) ? auth.admin.permissions : [];
      const allowedBtmo = ["PAGES", "BTMO", "BTMO_CONTENT", "MEDIA", "CONTENT"].some((p) => hasEffectivePermission(perms, p));
      if (!allowedBtmo) {
        return {
          ok: false,
          status: 403,
          code: "INSUFFICIENT_PERMISSION",
          message: "دسترسی به مدیریت محتوای معرفی و ویدیوهای BTMO برای حساب شما فعال نیست.",
        };
      }
    }
    if ((isCardThemeKey || isCmsConfigKey || isTrebleClefKey || isAppUpdateKey || isActiveEnsemblesKey) && auth.admin.role !== "Owner" && auth.admin.role !== "Admin") {
      const perms = Array.isArray(auth.admin.permissions) ? auth.admin.permissions : [];
      const hasUpdatePerm = isAppUpdateKey && (hasEffectivePermission(perms, "APP_UPDATES") || hasEffectivePermission(perms, "PAGES"));
      if (!(isAppUpdateKey ? hasUpdatePerm : hasEffectivePermission(perms, "PAGES"))) {
        return {
          ok: false,
          status: 403,
          code: "INSUFFICIENT_PERMISSION",
          message: isTrebleClefKey
            ? "فقط مالک، مدیر ارشد یا ادمین دارای دسترسی صفحات مجاز به کنترل کلید سل هوشمند است."
            : isAppUpdateKey
              ? "فقط مالک، مدیر ارشد یا ادمین دارای دسترسی مدیریت به‌روزرسانی مجاز به مدیریت به‌روزرسانی برنامه است."
            : isActiveEnsemblesKey
              ? "فقط مالک، مدیر ارشد یا ادمین دارای دسترسی صفحات مجاز به مدیریت گروه‌نوازی‌های فعال است."
            : isCmsConfigKey
              ? "فقط مالک، مدیر ارشد یا ادمین دارای دسترسی صفحات مجاز به ویرایش متن‌ها و تنظیمات نمایش است."
              : "فقط مالک، مدیر ارشد یا ادمین دارای دسترسی صفحات مجاز به تغییر سیستم رنگ است.",
        };
      }
    }
    if (!["oun_ba_man_config", "mok_oun_ba_man_viewpoints", "mok_oun_ba_man_needs", "mok_oun_ba_man_videos", "mok_oun_ba_man_participations", "mok_event_registrations", "mok_event_banners", "mok_events_banners", "mok_event_calendar", "mok_event_calendar_entries", "mok_event_page_configs", "mok_debate_topic_config", "mok_debate_participants", "registration_form_config", "mok_events_display_config", "mok_event_categories", "mok_notable_members", "mok_suggestions_public", "mok_club_public_programs", "mok_clinic_problems", "mok_house_subscriptions", "mok_club_subscriptions", "mok_space_memberships", "mok_club_executive_requests", "mok_managed_halls", "mok_btmo_showcase", "mok_barg_rizan_videos", "mok_card_theme_config", "mok_cms_config", "mok_smart_treble_clef_config", "mok_app_update_config", "mok_active_ensembles_config", "mok_chat_moderation", "mok_hall_media_configs", "mok_admin_profiles"].includes(key)) {
      console.warn(`[PortalConfig] Rejected unknown config key: ${String(key || "")}`);
      return { ok: false, status: 400, code: "INVALID_CONFIG_KEY", message: "کلید تنظیمات معتبر نیست." };
    }
    if (key === "oun_ba_man_config") {
      this.state.portalConfig[key] = sanitizeOunBaManConfig(value, this.state.portalConfig[key] || {});
      this._recordAuditLog({
        actorUsername: auth.admin.username,
        actorRole: auth.admin.role,
        action: "UPDATE_OUN_BA_MAN_CONFIG",
        targetType: "portal_config",
        targetId: "oun_ba_man_config",
        summary: "به‌روزرسانی تنظیمات پویش اون با من",
      });
      this._persist();
      return { ok: true, status: 200, data: { key, saved: true, config: this.state.portalConfig[key] } };
    }
    if (isAppUpdateKey) {
      const rawCfg = value && typeof value === "object" && !Array.isArray(value) ? value : {};
      const cleanUrl = String(rawCfg.downloadUrl || "").trim();
      if (cleanUrl && !isSafeUpdateDownloadUrl(cleanUrl)) {
        return {
          ok: false,
          status: 400,
          code: "INVALID_DOWNLOAD_URL",
          message: "نشانی دانلود نسخه جدید معتبر نیست (فقط HTTPS یا سرور رسمی موک مجاز است).",
        };
      }
      const nextLatest = Math.max(0, Number.parseInt(String(rawCfg.latestVersionCode ?? 0), 10) || 0);
      const nextMin = Math.max(0, Number.parseInt(String(rawCfg.minSupportedVersionCode ?? 0), 10) || 0);
      if (Boolean(rawCfg.enabled) && nextLatest <= 0 && !String(rawCfg.latestVersionName || "").trim()) {
        return {
          ok: false,
          status: 400,
          code: "INVALID_APP_VERSION",
          message: "برای فعال‌سازی به‌روزرسانی، شماره یا کد نسخه جدید الزامی است.",
        };
      }
      const prevCfg = this.state.portalConfig[key] || {};
      const prevHighest = Math.max(
        Number.parseInt(String(prevCfg.highestPublishedVersionCode ?? 0), 10) || 0,
        Number.parseInt(String(prevCfg.latestVersionCode ?? 0), 10) || 0
      );
      const prevMin = Number.parseInt(String(prevCfg.minSupportedVersionCode ?? 0), 10) || 0;
      const isDowngradeLatest = prevHighest > 0 && nextLatest > 0 && nextLatest < prevHighest;
      const isDowngradeMin = prevMin > 0 && nextMin > 0 && nextMin < prevMin;
      if ((isDowngradeLatest || isDowngradeMin) && Boolean(rawCfg.confirmRollback) !== true) {
        return {
          ok: false,
          status: 409,
          code: "ROLLBACK_CONFIRMATION_REQUIRED",
          message: "بازگشت به نسخه قبلی بدون تأیید صریح مدیر مجاز نیست.",
        };
      }
      const actor = auth.admin.displayName || auth.admin.username || auth.admin.phone || "";
      const sanitized = sanitizeAppUpdateConfig(rawCfg, actor, prevCfg, this.nowFn());
      this.state.portalConfig[key] = sanitized;
      this._recordAuditLog({
        actorUsername: auth.admin.username,
        actorRole: auth.admin.role,
        action: (isDowngradeLatest || isDowngradeMin) ? "ROLLBACK_APP_RELEASE_CONFIG" : "UPDATE_APP_RELEASE_CONFIG",
        targetType: "portal_config",
        targetId: "mok_app_update_config",
        summary: sanitized.enabled
          ? `به‌روزرسانی برنامه: نسخه ${sanitized.latestVersionName || sanitized.latestVersionCode} (حالت: ${sanitized.updateMode === "FORCED" ? "اجباری" : "اختیاری"}، حداقل مجاز: ${sanitized.minSupportedVersionCode})`
          : "غیرفعال‌سازی وضعیت به‌روزرسانی برنامه",
      });
    } else if (isTrebleClefKey) {
      const actor = auth.admin.displayName || auth.admin.username || auth.admin.phone || "";
      const sanitized = sanitizeSmartTrebleClefConfig(value, actor);
      this.state.portalConfig[key] = sanitized;
      this._recordAuditLog({
        actorUsername: auth.admin.username,
        actorRole: auth.admin.role,
        action: "UPDATE_SMART_TREBLE_CLEF_CONFIG",
        targetType: "portal_config",
        targetId: "mok_smart_treble_clef_config",
        summary: sanitized.enabled
          ? `فعال‌سازی کلید سل هوشمند (مقصد: ${sanitized.targetKey || "تعیین‌نشده"})`
          : "غیرفعال‌سازی کلید سل هوشمند",
      });
    } else if (isCardThemeKey) {
      const actor = auth.admin.displayName || auth.admin.username || auth.admin.phone || "";
      this.state.portalConfig[key] = sanitizeMokCardThemeConfig(value, actor);
      this._recordAuditLog({
        actorUsername: auth.admin.username,
        actorRole: auth.admin.role,
        action: "UPDATE_CARD_THEME_CONFIG",
        targetType: "portal_config",
        targetId: "mok_card_theme_config",
        summary: "به‌روزرسانی سیستم مدیریت رنگ و ظاهر MOK",
      });
    } else if (isCmsConfigKey) {
      const actor = auth.admin.displayName || auth.admin.username || auth.admin.phone || "";
      const prevCms = this.state.portalConfig[key] && typeof this.state.portalConfig[key] === "object"
        ? this.state.portalConfig[key]
        : { textOverrides: {}, visibilityOverrides: {}, elementRegistryMeta: {} };
      const mergedInput = value && typeof value === "object" && !Array.isArray(value)
        ? {
            ...value,
            elementRegistryMeta: {
              ...(prevCms.elementRegistryMeta && typeof prevCms.elementRegistryMeta === "object" ? prevCms.elementRegistryMeta : {}),
              ...(value.elementRegistryMeta && typeof value.elementRegistryMeta === "object" ? value.elementRegistryMeta : {}),
            },
          }
        : value;
      const nextCms = sanitizeMokCmsConfig(mergedInput, actor);
      this.state.portalConfig[key] = nextCms;
      if (!Array.isArray(this.state.cmsAuditLogs)) this.state.cmsAuditLogs = [];
      const diffNowMs = this.nowFn();
      const diffNowIso = new Date(diffNowMs).toISOString();
      const prevTexts = prevCms.textOverrides || {};
      const nextTexts = nextCms.textOverrides || {};
      for (const tk of new Set([...Object.keys(prevTexts), ...Object.keys(nextTexts)])) {
        const beforeVal = prevTexts[tk] ?? null;
        const afterVal = nextTexts[tk] ?? null;
        if (beforeVal === afterVal) continue;
        this.state.cmsAuditLogs.push({
          id: `cms_audit_${diffNowMs}_${Math.random().toString(36).slice(2, 8)}`,
          actor_username: String(auth.admin.username || ""),
          actor_role: String(auth.admin.role || ""),
          actor_display_name: actor,
          action: afterVal === null ? "RESTORE_TEXT" : "EDIT_TEXT",
          module_id: String(nextCms.elementRegistryMeta?.[tk]?.module_id || "mok"),
          section_id: String(nextCms.elementRegistryMeta?.[tk]?.section_id || "general"),
          subsection_id: String(nextCms.elementRegistryMeta?.[tk]?.subsection_id || "general"),
          screen_id: String(nextCms.elementRegistryMeta?.[tk]?.screen_id || "central_cms"),
          element_id: String(nextCms.elementRegistryMeta?.[tk]?.element_id || tk),
          text_key: tk,
          previous_value: beforeVal,
          new_value: afterVal,
          previous_visibility: null,
          new_visibility: null,
          created_at: diffNowIso,
          created_at_epoch_ms: diffNowMs,
        });
      }
      const prevVis = prevCms.visibilityOverrides || {};
      const nextVis = nextCms.visibilityOverrides || {};
      for (const cid of new Set([...Object.keys(prevVis), ...Object.keys(nextVis)])) {
        const beforeHidden = Boolean(prevVis[cid]?.isHidden || prevVis[cid]?.visibilityStatus === "HIDDEN");
        const afterHidden = Boolean(nextVis[cid]?.isHidden || nextVis[cid]?.visibilityStatus === "HIDDEN");
        if (beforeHidden === afterHidden) continue;
        this.state.cmsAuditLogs.push({
          id: `cms_audit_${diffNowMs}_${Math.random().toString(36).slice(2, 8)}`,
          actor_username: String(auth.admin.username || ""),
          actor_role: String(auth.admin.role || ""),
          actor_display_name: actor,
          action: afterHidden ? "HIDE_ELEMENT" : "SHOW_ELEMENT",
          module_id: String(nextCms.elementRegistryMeta?.[cid]?.module_id || "mok"),
          section_id: String(nextCms.elementRegistryMeta?.[cid]?.section_id || "general"),
          subsection_id: String(nextCms.elementRegistryMeta?.[cid]?.subsection_id || "general"),
          screen_id: String(nextCms.elementRegistryMeta?.[cid]?.screen_id || "central_cms"),
          element_id: cid,
          text_key: "",
          previous_value: null,
          new_value: null,
          previous_visibility: beforeHidden ? "HIDDEN" : "VISIBLE",
          new_visibility: afterHidden ? "HIDDEN" : "VISIBLE",
          created_at: diffNowIso,
          created_at_epoch_ms: diffNowMs,
        });
      }
      if (this.state.cmsAuditLogs.length > 5000) {
        this.state.cmsAuditLogs.splice(0, this.state.cmsAuditLogs.length - 5000);
      }
      this._recordAuditLog({
        actorUsername: auth.admin.username,
        actorRole: auth.admin.role,
        action: "UPDATE_CMS_CONFIG",
        targetType: "portal_config",
        targetId: "mok_cms_config",
        summary: "به‌روزرسانی متن‌ها و وضعیت نمایش اجزای رابط کاربری MOK",
      });
    } else if (isActiveEnsemblesKey) {
      const actor = auth.admin.displayName || auth.admin.username || auth.admin.phone || "";
      const sanitized = sanitizeActiveEnsemblesConfig(value, actor, this.nowFn());
      this.state.portalConfig[key] = sanitized;
      this._recordAuditLog({
        actorUsername: auth.admin.username,
        actorRole: auth.admin.role,
        action: "UPDATE_ACTIVE_ENSEMBLES_CONFIG",
        targetType: "portal_config",
        targetId: "mok_active_ensembles_config",
        summary: `به‌روزرسانی فهرست گروه‌نوازی‌های فعال (${sanitized.items.length} گزینه، ${sanitized.items.filter((x) => x.enabled).length} فعال)`,
      });
    } else if (key === "mok_btmo_showcase" && value && typeof value === "object" && !Array.isArray(value)) {
      const prevShowcase = this.state.portalConfig[key] && typeof this.state.portalConfig[key] === "object"
        ? this.state.portalConfig[key]
        : {};
      const copy = { ...value };
      const actor = auth.admin.displayName || auth.admin.username || auth.admin.phone || "";
      const perms = Array.isArray(auth.admin.permissions) ? auth.admin.permissions : [];
      const isPrivilegedRole = auth.admin.role === "Owner" || auth.admin.role === "Admin";
      const canEditPagesNested = isPrivilegedRole || hasEffectivePermission(perms, "PAGES");
      const canEditUpdatesNested = isPrivilegedRole || hasEffectivePermission(perms, "APP_UPDATES") || hasEffectivePermission(perms, "PAGES");

      if (canEditPagesNested) {
        if (copy.cardThemeConfig && typeof copy.cardThemeConfig === "object") {
          copy.cardThemeConfig = sanitizeMokCardThemeConfig(copy.cardThemeConfig, actor);
        }
        if (copy.cmsConfig && typeof copy.cmsConfig === "object") {
          copy.cmsConfig = sanitizeMokCmsConfig(copy.cmsConfig, actor);
        }
        if (copy.smartTrebleClefConfig && typeof copy.smartTrebleClefConfig === "object") {
          copy.smartTrebleClefConfig = sanitizeSmartTrebleClefConfig(copy.smartTrebleClefConfig, actor);
        }
        if (copy.activeEnsemblesConfig && typeof copy.activeEnsemblesConfig === "object") {
          copy.activeEnsemblesConfig = sanitizeActiveEnsemblesConfig(copy.activeEnsemblesConfig, actor, this.nowFn());
        }
      } else {
        // Prevent non-PAGES admins from overwriting privileged nested configs via mok_btmo_showcase
        for (const k of ["cardThemeConfig", "cmsConfig", "smartTrebleClefConfig", "activeEnsemblesConfig"]) {
          if (Object.prototype.hasOwnProperty.call(prevShowcase, k)) {
            copy[k] = prevShowcase[k];
          } else {
            delete copy[k];
          }
        }
      }

      if (canEditUpdatesNested) {
        if (copy.appUpdateConfig && typeof copy.appUpdateConfig === "object") {
          const prevAppUpdate = this.state.portalConfig.mok_app_update_config || {};
          copy.appUpdateConfig = sanitizeAppUpdateConfig(copy.appUpdateConfig, actor, prevAppUpdate, this.nowFn());
        }
      } else if (Object.prototype.hasOwnProperty.call(prevShowcase, "appUpdateConfig")) {
        copy.appUpdateConfig = prevShowcase.appUpdateConfig;
      } else {
        delete copy.appUpdateConfig;
      }

      this.state.portalConfig[key] = copy;
    } else if (key === "mok_barg_rizan_videos") {
      this.state.portalConfig[key] = stampArchiveVideoTimestamps(
        this.state.portalConfig[key],
        value,
        this.nowFn()
      );
    } else {
      this.state.portalConfig[key] = value || {};
      // Keep canonical and legacy alias keys in sync for event banners and calendar entries
      if (key === "mok_events_banners") {
        this.state.portalConfig.mok_event_banners = this.state.portalConfig[key];
      } else if (key === "mok_event_banners") {
        this.state.portalConfig.mok_events_banners = this.state.portalConfig[key];
      } else if (key === "mok_event_calendar_entries") {
        this.state.portalConfig.mok_event_calendar = this.state.portalConfig[key];
      } else if (key === "mok_event_calendar") {
        this.state.portalConfig.mok_event_calendar_entries = this.state.portalConfig[key];
      }
    }
    if (key === "mok_club_subscriptions" && Array.isArray(value?.items)) {
      this.state.portalConfig.mok_structure_settings = this.state.portalConfig.mok_structure_settings || {};
      const nowIso = new Date(this.nowFn()).toISOString();
      for (const item of value.items) {
        if (!item?.clubId) continue;
        const canonId = canonicalStructureId("CLUB", item.clubId);
        const sKey = `CLUB:${canonId}`;
        const prev = this.state.portalConfig.mok_structure_settings[sKey] || {};
        this.state.portalConfig.mok_structure_settings[sKey] = {
          ...prev,
          capacityCount: 0,
          ...(typeof item.active === "boolean" ? { active: item.active } : {}),
          version: Number(prev.version || 1) + 1,
          updatedBy: auth.admin.username,
          updatedAt: nowIso,
        };
      }
    }
    if (key === "mok_house_subscriptions" && Array.isArray(value?.items)) {
      this.state.portalConfig.mok_structure_settings = this.state.portalConfig.mok_structure_settings || {};
      const nowIso = new Date(this.nowFn()).toISOString();
      for (const item of value.items) {
        if (!item?.houseId) continue;
        const sKey = `HOUSE:${item.houseId}`;
        const prev = this.state.portalConfig.mok_structure_settings[sKey] || {};
        this.state.portalConfig.mok_structure_settings[sKey] = {
          ...prev,
          ...(item.capacityCount !== undefined ? { capacityCount: Math.max(0, Number(item.capacityCount) || 0) } : {}),
          ...(typeof item.membershipEnabled === "boolean" ? { active: item.membershipEnabled } : {}),
          version: Number(prev.version || 1) + 1,
          updatedBy: auth.admin.username,
          updatedAt: nowIso,
        };
      }
    }
    if (isOwnerOnlyKey) {
      this._recordAuditLog({
        actorUsername: auth.admin.username,
        actorRole: auth.admin.role,
        action: key === "mok_events_display_config" ? "UPDATE_HOME_EVENT_DISPLAY" : "UPDATE_EVENT_CATEGORIES",
        targetType: "portal_config",
        targetId: key,
        summary: key === "mok_events_display_config" ? "تغییر تنظیمات نمایش رویداد در صفحه اصلی" : "به‌روزرسانی دسته‌بندی رویدادها",
      });
    }
    this._persist();
    return { ok: true, status: 200, data: { key, value: this.state.portalConfig[key] } };
  }

  _requireAppUpdateAdmin(token) {
    const auth = this.requireActiveAdmin(token, {});
    if (!auth.ok) return auth;
    if (!canAdminManageAppUpdates(auth.admin, hasEffectivePermission)) {
      return {
        ok: false,
        status: 403,
        code: "INSUFFICIENT_PERMISSION",
        message: "فقط مالک، مدیر ارشد یا مدیر دارای مجوز «مدیریت به‌روزرسانی برنامه» به این بخش دسترسی دارد.",
      };
    }
    return auth;
  }

  evaluateScheduledAppUpdate() {
    const rawCfg = this.state.portalConfig?.mok_app_update_config;
    if (!rawCfg || typeof rawCfg !== "object") return { changed: false };
    const result = applyDueScheduledRelease(rawCfg, this.nowFn());
    if (result.changed) {
      this.state.portalConfig.mok_app_update_config = result.config;
      this._recordAuditLog({
        actorUsername: "system-scheduler",
        actorRole: "System",
        action: "SCHEDULED_APP_UPDATE_ACTIVATED",
        targetType: "portal_config",
        targetId: "mok_app_update_config",
        summary: `فعال‌سازی خودکار به‌روزرسانی زمان‌بندی‌شده: نسخه ${result.config.latestVersionName || result.config.latestVersionCode}`,
      });
      this._persist();
      return { changed: true, config: result.config };
    }
    return { changed: false, config: rawCfg };
  }

  _buildNormalizedAppUpdateConfig() {
    this.evaluateScheduledAppUpdate();
    const rawCfg = this.state.portalConfig?.mok_app_update_config;
    if (rawCfg && typeof rawCfg === "object") {
      return sanitizeAppUpdateConfig(rawCfg, rawCfg.updatedBy || "", rawCfg, rawCfg.updatedAtEpochMs || this.nowFn());
    }
    return sanitizeAppUpdateConfig(
      {
        enabled: false,
        lifecycleState: "IDLE",
        scheduleMode: "IMMEDIATE",
        scheduledAtEpochMs: 0,
        latestVersionCode: 0,
        latestVersionName: "",
        minSupportedVersionCode: 0,
        minSupportedVersionName: "",
        updateMode: "OPTIONAL",
        releaseDateText: "",
        releaseNotes: "",
        downloadUrl: "",
        actionLabel: "دریافت نسخه جدید",
        video: buildDefaultUpdateVideo(),
        audio: buildDefaultUpdateAudio(),
        copy: buildDefaultUpdateCopy(),
        updatedAtEpochMs: 0,
      },
      "",
      null,
      0
    );
  }

  getAppUpdateStatus({ installedVersionCode = 0, installedVersionName = "" } = {}) {
    const config = this._buildNormalizedAppUpdateConfig();
    const isClientEligibleState = config.enabled && config.lifecycleState !== "PAUSED" && config.lifecycleState !== "CANCELLED" && config.lifecycleState !== "SCHEDULED";
    const installedCode = Math.max(0, Number.parseInt(String(installedVersionCode || 0), 10) || 0);
    const belowMin = Boolean(
      isClientEligibleState &&
      config.minSupportedVersionCode > 0 &&
      installedCode > 0 &&
      installedCode < config.minSupportedVersionCode
    );
    const hasNewerLatest = Boolean(
      isClientEligibleState && (
        (config.latestVersionCode > 0 && installedCode > 0 && config.latestVersionCode > installedCode) ||
        (config.latestVersionCode === installedCode &&
          config.latestVersionName &&
          installedVersionName &&
          config.latestVersionName.trim() !== String(installedVersionName).trim())
      )
    );
    const hasUpdate = isClientEligibleState && (belowMin || hasNewerLatest);
    const isMandatory = hasUpdate && (belowMin || config.updateMode === "FORCED");
    return {
      ok: true,
      status: 200,
      data: {
        config,
        hasUpdate,
        isMandatory,
        lifecycleState: config.lifecycleState,
        scheduleMode: config.scheduleMode,
        scheduledAtEpochMs: config.scheduledAtEpochMs,
        updateMode: isMandatory ? "FORCED" : (hasUpdate ? "OPTIONAL" : "NONE"),
        presentation: {
          video: config.video,
          audio: config.audio,
          copy: config.copy,
        },
        serverNowMs: this.nowFn(),
      },
    };
  }

  getAppUpdateCenterState({ token } = {}) {
    const auth = this._requireAppUpdateAdmin(token);
    if (!auth.ok) return auth;
    const config = this._buildNormalizedAppUpdateConfig();
    const telemetry = summarizeAppUpdateTelemetry(
      this.state,
      config.latestVersionName,
      config.latestVersionCode
    );
    const auditLogs = (Array.isArray(this.state.auditLogs) ? this.state.auditLogs : [])
      .filter((log) => log && (log.targetId === "mok_app_update_config" || String(log.action || "").includes("APP_UPDATE") || String(log.action || "").includes("APP_RELEASE")))
      .slice(0, 25)
      .map((log) => ({
        id: log.id || "",
        action: log.action || "",
        actorUsername: log.actorUsername || "",
        actorRole: log.actorRole || "",
        summary: log.summary || "",
        timestampMs: Number(log.timestampMs || log.createdAtMs || 0) || 0,
      }));
    return {
      ok: true,
      status: 200,
      data: {
        published: config,
        draft: config.draft || buildDefaultDraftConfig(config),
        lifecycleState: config.lifecycleState,
        scheduleMode: config.scheduleMode,
        scheduledAtEpochMs: config.scheduledAtEpochMs,
        builtInVideoPresets: listBuiltInUpdateVideoPresets(),
        customVideos: Array.isArray(config.draft?.customVideos) ? config.draft.customVideos : (Array.isArray(config.customVideos) ? config.customVideos : []),
        telemetry,
        auditLogs,
        defaultMainMessage: DEFAULT_UPDATE_MAIN_MESSAGE,
        serverNowMs: this.nowFn(),
      },
    };
  }

  saveAppUpdateDraft({ token, draft } = {}) {
    const auth = this._requireAppUpdateAdmin(token);
    if (!auth.ok) return auth;
    const rawDraft = draft && typeof draft === "object" && !Array.isArray(draft) ? draft : {};
    const cleanUrl = String(rawDraft.downloadUrl || "").trim();
    if (cleanUrl && !isSafeUpdateDownloadUrl(cleanUrl)) {
      return {
        ok: false,
        status: 400,
        code: "INVALID_DOWNLOAD_URL",
        message: "نشانی دانلود نسخه جدید معتبر نیست (فقط HTTPS یا سرور رسمی موک مجاز است).",
      };
    }
    const mediaValidation = validateUpdateMediaPayload(rawDraft.video, rawDraft.audio);
    if (!mediaValidation.ok) {
      return { ok: false, status: 400, code: mediaValidation.code, message: mediaValidation.message };
    }
    const prevCfg = this._buildNormalizedAppUpdateConfig();
    const actor = auth.admin.displayName || auth.admin.username || auth.admin.phone || "";
    const nowMs = this.nowFn();
    const sanitizedDraft = sanitizeDraftConfig(rawDraft, prevCfg.draft, prevCfg);
    const nextCfg = {
      ...prevCfg,
      draft: sanitizedDraft,
      draftUpdatedAtEpochMs: nowMs,
      draftUpdatedBy: actor,
    };
    this.state.portalConfig.mok_app_update_config = nextCfg;
    this._recordAuditLog({
      actorUsername: auth.admin.username,
      actorRole: auth.admin.role,
      action: "SAVE_APP_UPDATE_DRAFT",
      targetType: "portal_config",
      targetId: "mok_app_update_config",
      summary: `ذخیره پیش‌نویس مرکز به‌روزرسانی (نسخه آماده: ${sanitizedDraft.latestVersionName || sanitizedDraft.latestVersionCode || "تعیین‌نشده"}) بدون فعال‌سازی برای کاربران`,
    });
    this._persist();
    return this.getAppUpdateCenterState({ token });
  }

  publishAppUpdateConfig({ token, config, confirmRollback = false } = {}) {
    const auth = this._requireAppUpdateAdmin(token);
    if (!auth.ok) return auth;
    const prevCfg = this._buildNormalizedAppUpdateConfig();
    const incoming = config && typeof config === "object" && !Array.isArray(config)
      ? config
      : (prevCfg.draft || buildDefaultDraftConfig(prevCfg));
    const cleanUrl = String(incoming.downloadUrl || "").trim();
    if (cleanUrl && !isSafeUpdateDownloadUrl(cleanUrl)) {
      return {
        ok: false,
        status: 400,
        code: "INVALID_DOWNLOAD_URL",
        message: "نشانی دانلود نسخه جدید معتبر نیست (فقط HTTPS یا سرور رسمی موک مجاز است).",
      };
    }
    const mediaValidation = validateUpdateMediaPayload(incoming.video, incoming.audio);
    if (!mediaValidation.ok) {
      return { ok: false, status: 400, code: mediaValidation.code, message: mediaValidation.message };
    }
    const nextLatest = Math.max(0, Number.parseInt(String(incoming.latestVersionCode ?? prevCfg.latestVersionCode ?? 0), 10) || 0);
    const nextMin = Math.max(0, Number.parseInt(String(incoming.minSupportedVersionCode ?? prevCfg.minSupportedVersionCode ?? 0), 10) || 0);
    const prevHighest = Math.max(
      Number.parseInt(String(prevCfg.highestPublishedVersionCode ?? 0), 10) || 0,
      Number.parseInt(String(prevCfg.latestVersionCode ?? 0), 10) || 0
    );
    const prevMin = Number.parseInt(String(prevCfg.minSupportedVersionCode ?? 0), 10) || 0;
    const isDowngrade = (prevHighest > 0 && nextLatest > 0 && nextLatest < prevHighest) ||
      (prevMin > 0 && nextMin > 0 && nextMin < prevMin);
    if (isDowngrade && !confirmRollback) {
      return {
        ok: false,
        status: 409,
        code: "ROLLBACK_CONFIRMATION_REQUIRED",
        message: "بازگشت به نسخه قبلی بدون تأیید صریح مدیر مجاز نیست.",
      };
    }
    const actor = auth.admin.displayName || auth.admin.username || auth.admin.phone || "";
    const nowMs = this.nowFn();
    // Publishing config updates screen presentation & release metadata WITHOUT auto-starting rollout!
    const nextLifecycle = prevCfg.lifecycleState === "ACTIVE" ? "ACTIVE" : (prevCfg.lifecycleState === "PAUSED" ? "PAUSED" : "READY");
    const nextDraft = sanitizeDraftConfig(incoming, prevCfg.draft, prevCfg);
    const sanitized = sanitizeAppUpdateConfig(
      {
        ...prevCfg,
        ...nextDraft,
        enabled: prevCfg.enabled,
        lifecycleState: nextLifecycle,
        draft: nextDraft,
        publishedAtEpochMs: nowMs,
        publishedBy: actor,
        updatedAtEpochMs: nowMs,
        updatedBy: actor,
        ...(confirmRollback ? { confirmRollback: true } : {}),
      },
      actor,
      prevCfg,
      nowMs
    );
    this.state.portalConfig.mok_app_update_config = sanitized;
    this._recordAuditLog({
      actorUsername: auth.admin.username,
      actorRole: auth.admin.role,
      action: "PUBLISH_APP_UPDATE_CONFIG",
      targetType: "portal_config",
      targetId: "mok_app_update_config",
      summary: `انتشار تنظیمات صفحه و متادیتای نسخه ${sanitized.latestVersionName || sanitized.latestVersionCode || "-"} (وضعیت انتشار: ${sanitized.lifecycleState})`,
    });
    this._persist();
    return this.getAppUpdateCenterState({ token });
  }

  startAppUpdateRollout({
    token,
    confirmStart = false,
    confirmRollback = false,
    scheduleMode = "",
    scheduledAtEpochMs = 0,
    fromDraft = true,
  } = {}) {
    const auth = this._requireAppUpdateAdmin(token);
    if (!auth.ok) return auth;
    if (confirmStart !== true) {
      return {
        ok: false,
        status: 409,
        code: "START_CONFIRMATION_REQUIRED",
        message: "برای شروع به‌روزرسانی واقعی برنامه، تأیید نهایی مدیر الزامی است.",
      };
    }
    const prevCfg = this._buildNormalizedAppUpdateConfig();
    const source = fromDraft && prevCfg.draft ? prevCfg.draft : prevCfg;
    const nextLatest = Math.max(0, Number.parseInt(String(source.latestVersionCode ?? 0), 10) || 0);
    const nextLatestName = String(source.latestVersionName || "").trim();
    if (nextLatest <= 0 && !nextLatestName) {
      return {
        ok: false,
        status: 400,
        code: "VERSION_NOT_READY",
        message: "ابتدا نام یا کد نسخه جدید را در بخش مدیریت نسخه‌ها تنظیم کنید.",
      };
    }
    const cleanUrl = String(source.downloadUrl || "").trim();
    if (cleanUrl && !isSafeUpdateDownloadUrl(cleanUrl)) {
      return {
        ok: false,
        status: 400,
        code: "INVALID_DOWNLOAD_URL",
        message: "نشانی دانلود نسخه جدید معتبر نیست (فقط HTTPS یا سرور رسمی موک مجاز است).",
      };
    }
    const mediaValidation = validateUpdateMediaPayload(source.video, source.audio);
    if (!mediaValidation.ok) {
      return { ok: false, status: 400, code: mediaValidation.code, message: mediaValidation.message };
    }
    const nowMs = this.nowFn();
    const resolvedScheduleMode = APP_UPDATE_SCHEDULE_MODES.has(String(scheduleMode || source.scheduleMode || "IMMEDIATE").toUpperCase())
      ? String(scheduleMode || source.scheduleMode || "IMMEDIATE").toUpperCase()
      : "IMMEDIATE";
    const resolvedScheduledAt = Number(scheduledAtEpochMs || source.scheduledAtEpochMs || 0) || 0;
    if (resolvedScheduleMode === "SCHEDULED" && resolvedScheduledAt <= nowMs) {
      return {
        ok: false,
        status: 400,
        code: "INVALID_SCHEDULE_TIME",
        message: "زمان‌بندی انتشار باید در آینده باشد (بر اساس ساعت سرور).",
      };
    }
    const prevHighest = Math.max(
      Number.parseInt(String(prevCfg.highestPublishedVersionCode ?? 0), 10) || 0,
      Number.parseInt(String(prevCfg.latestVersionCode ?? 0), 10) || 0
    );
    if (prevHighest > 0 && nextLatest > 0 && nextLatest < prevHighest && !confirmRollback) {
      return {
        ok: false,
        status: 409,
        code: "ROLLBACK_CONFIRMATION_REQUIRED",
        message: "نسخه انتخاب‌شده پایین‌تر از آخرین نسخه منتشرشده است و نیاز به تأیید بازگشت دارد.",
      };
    }

    const isScheduledFuture = resolvedScheduleMode === "SCHEDULED" && resolvedScheduledAt > nowMs;
    const actor = auth.admin.displayName || auth.admin.username || auth.admin.phone || "";
    const nextDraft = sanitizeDraftConfig(
      {
        ...source,
        scheduleMode: resolvedScheduleMode,
        scheduledAtEpochMs: isScheduledFuture ? resolvedScheduledAt : 0,
      },
      prevCfg.draft,
      prevCfg
    );
    const sanitized = sanitizeAppUpdateConfig(
      {
        ...prevCfg,
        ...nextDraft,
        enabled: !isScheduledFuture,
        lifecycleState: isScheduledFuture ? "SCHEDULED" : "ACTIVE",
        scheduleMode: resolvedScheduleMode,
        scheduledAtEpochMs: isScheduledFuture ? resolvedScheduledAt : 0,
        draft: nextDraft,
        publishedAtEpochMs: nowMs,
        publishedBy: actor,
        startedAtEpochMs: isScheduledFuture ? 0 : nowMs,
        pausedAtEpochMs: 0,
        cancelledAtEpochMs: 0,
        updatedAtEpochMs: nowMs,
        updatedBy: actor,
        ...(confirmRollback ? { confirmRollback: true } : {}),
      },
      actor,
      prevCfg,
      nowMs
    );
    this.state.portalConfig.mok_app_update_config = sanitized;
    this._recordAuditLog({
      actorUsername: auth.admin.username,
      actorRole: auth.admin.role,
      action: isScheduledFuture ? "SCHEDULE_APP_UPDATE_ROLLOUT" : "START_APP_UPDATE_ROLLOUT",
      targetType: "portal_config",
      targetId: "mok_app_update_config",
      summary: isScheduledFuture
        ? `زمان‌بندی انتشار نسخه ${sanitized.latestVersionName || sanitized.latestVersionCode} برای ${new Date(resolvedScheduledAt).toISOString()}`
        : `شروع رسمی به‌روزرسانی برنامه: نسخه ${sanitized.latestVersionName || sanitized.latestVersionCode} (${sanitized.updateMode === "FORCED" ? "اجباری" : "اختیاری"})`,
    });
    this._persist();
    return this.getAppUpdateCenterState({ token });
  }

  pauseAppUpdateRollout({ token } = {}) {
    const auth = this._requireAppUpdateAdmin(token);
    if (!auth.ok) return auth;
    const prevCfg = this._buildNormalizedAppUpdateConfig();
    const actor = auth.admin.displayName || auth.admin.username || auth.admin.phone || "";
    const nowMs = this.nowFn();
    const nextCfg = sanitizeAppUpdateConfig(
      {
        ...prevCfg,
        enabled: false,
        lifecycleState: "PAUSED",
        pausedAtEpochMs: nowMs,
        updatedAtEpochMs: nowMs,
        updatedBy: actor,
      },
      actor,
      prevCfg,
      nowMs
    );
    this.state.portalConfig.mok_app_update_config = nextCfg;
    this._recordAuditLog({
      actorUsername: auth.admin.username,
      actorRole: auth.admin.role,
      action: "PAUSE_APP_UPDATE_ROLLOUT",
      targetType: "portal_config",
      targetId: "mok_app_update_config",
      summary: `توقف موقت نمایش به‌روزرسانی نسخه ${nextCfg.latestVersionName || nextCfg.latestVersionCode || "-"} برای کاربران جدید`,
    });
    this._persist();
    return this.getAppUpdateCenterState({ token });
  }

  cancelAppUpdateRollout({ token, restoreNormal = true } = {}) {
    const auth = this._requireAppUpdateAdmin(token);
    if (!auth.ok) return auth;
    const prevCfg = this._buildNormalizedAppUpdateConfig();
    const actor = auth.admin.displayName || auth.admin.username || auth.admin.phone || "";
    const nowMs = this.nowFn();
    const nextCfg = sanitizeAppUpdateConfig(
      {
        ...prevCfg,
        enabled: false,
        lifecycleState: restoreNormal ? "IDLE" : "CANCELLED",
        scheduledAtEpochMs: 0,
        cancelledAtEpochMs: nowMs,
        updatedAtEpochMs: nowMs,
        updatedBy: actor,
      },
      actor,
      prevCfg,
      nowMs
    );
    this.state.portalConfig.mok_app_update_config = nextCfg;
    this._recordAuditLog({
      actorUsername: auth.admin.username,
      actorRole: auth.admin.role,
      action: restoreNormal ? "RESTORE_NORMAL_APP_STATE" : "CANCEL_APP_UPDATE_ROLLOUT",
      targetType: "portal_config",
      targetId: "mok_app_update_config",
      summary: restoreNormal
        ? "بازگردانی برنامه به حالت عادی و غیرفعال‌سازی حالت به‌روزرسانی"
        : `لغو فرآیند به‌روزرسانی نسخه ${nextCfg.latestVersionName || nextCfg.latestVersionCode || "-"}`,
    });
    this._persist();
    return this.getAppUpdateCenterState({ token });
  }

  rollbackAppUpdateVersion({ token, versionCode = 0, versionName = "", confirmRollback = false } = {}) {
    const auth = this._requireAppUpdateAdmin(token);
    if (!auth.ok) return auth;
    if (confirmRollback !== true) {
      return {
        ok: false,
        status: 409,
        code: "ROLLBACK_CONFIRMATION_REQUIRED",
        message: "برای بازگشت به نسخه قبلی، تأیید صریح مدیر الزامی است.",
      };
    }
    const prevCfg = this._buildNormalizedAppUpdateConfig();
    const targetCode = Math.max(0, Number.parseInt(String(versionCode || 0), 10) || 0);
    const targetName = String(versionName || "").trim();
    const history = Array.isArray(prevCfg.releaseHistory) ? prevCfg.releaseHistory : [];
    const matched = history.find((item) =>
      (targetCode > 0 && Number(item.versionCode) === targetCode) ||
      (targetName && String(item.versionName || "").trim() === targetName)
    );
    if (!matched) {
      return {
        ok: false,
        status: 404,
        code: "VERSION_NOT_FOUND",
        message: "نسخه انتخاب‌شده در تاریخچه نسخه‌ها یافت نشد.",
      };
    }
    const actor = auth.admin.displayName || auth.admin.username || auth.admin.phone || "";
    const nowMs = this.nowFn();
    const nextDraft = sanitizeDraftConfig(
      {
        ...(prevCfg.draft || {}),
        latestVersionCode: matched.versionCode,
        latestVersionName: matched.versionName,
        minSupportedVersionCode: matched.minSupportedVersionCode,
        updateMode: matched.updateMode,
        releaseDateText: matched.releaseDateText,
        releaseNotes: matched.releaseNotes,
        downloadUrl: matched.downloadUrl,
      },
      prevCfg.draft,
      prevCfg
    );
    const nextCfg = sanitizeAppUpdateConfig(
      {
        ...prevCfg,
        enabled: prevCfg.enabled,
        lifecycleState: prevCfg.enabled ? "ACTIVE" : "READY",
        latestVersionCode: matched.versionCode,
        latestVersionName: matched.versionName,
        minSupportedVersionCode: matched.minSupportedVersionCode,
        updateMode: matched.updateMode,
        releaseDateText: matched.releaseDateText,
        releaseNotes: matched.releaseNotes,
        downloadUrl: matched.downloadUrl,
        draft: nextDraft,
        updatedAtEpochMs: nowMs,
        updatedBy: actor,
        confirmRollback: true,
      },
      actor,
      prevCfg,
      nowMs
    );
    this.state.portalConfig.mok_app_update_config = nextCfg;
    this._recordAuditLog({
      actorUsername: auth.admin.username,
      actorRole: auth.admin.role,
      action: "ROLLBACK_APP_RELEASE_VERSION",
      targetType: "portal_config",
      targetId: "mok_app_update_config",
      summary: `بازگشت کنترل‌شده به نسخه سالم قبلی: ${matched.versionName || matched.versionCode}`,
    });
    this._persist();
    return this.getAppUpdateCenterState({ token });
  }

  recordAppUpdateTelemetry(payload = {}) {
    const result = recordAppUpdateTelemetryEvent(this.state, payload, this.nowFn());
    if (!result.ok) return result;
    this._persist();
    return result;
  }

  saveAppUpdateConfig({ token, config, confirmRollback = false } = {}) {
    const payload = {
      ...(config && typeof config === "object" ? config : {}),
      ...(confirmRollback ? { confirmRollback: true } : {}),
    };
    const result = this.savePortalConfig({
      token,
      key: "mok_app_update_config",
      value: payload,
    });
    if (!result.ok) return result;
    return {
      ok: true,
      status: 200,
      data: {
        config: result.data.value,
        serverNowMs: this.nowFn(),
      },
    };
  }

  canAccessSupportTicket({ token, ticketId }) {
    const auth = this.verifyToken(token);
    if (!auth.ok) return auth;
    const ticket = this.state.tickets.find((t) => t && !t.isDeleted && t.id === ticketId);
    if (!ticket) return { ok: false, status: 404, code: "NOT_FOUND", message: "تیکت یافت نشد." };
    const isAdmin = canAdminManageTickets(auth) && !auth.admin?.mustChangePassword;
    if (!isAdmin && (!auth.user || ticket.userId !== auth.user.userId)) {
      return { ok: false, status: 403, code: "FORBIDDEN", message: "دسترسی به این تیکت مجاز نیست." };
    }
    return { ok: true, status: 200, data: { ticket, isAdmin, auth } };
  }

  listSupportTickets({ token }) {
    const auth = this.verifyToken(token);
    if (!auth.ok) return auth;
    const isAdmin = canAdminManageTickets(auth) && !auth.admin?.mustChangePassword;
    const activeTickets = (this.state.tickets || []).filter((t) => t && !t.isDeleted);
    const rawTickets = isAdmin
      ? activeTickets
      : activeTickets.filter((t) => t.userId === auth.user?.userId);
    const tickets = isAdmin
      ? rawTickets.map((t) => ({ ...formatTicketForAdmin(t), messages: t.messages || [] }))
      : rawTickets.map((t) => formatTicketForUser(t));
    const messages = tickets.flatMap((t) => t.messages || []);
    return { ok: true, status: 200, data: { tickets, messages } };
  }

  createSupportTicket({
    token,
    subject,
    category = "GENERAL",
    priority = "NORMAL",
    initialMessage = "",
    messageType = "TEXT",
    audioUrl = "",
    audioFileName = "",
    audioMime = "",
    audioSizeBytes = 0,
    durationSec = 0,
    contactName = "",
    contactPhone = "",
    applicantProfileSnapshot = null,
  }) {
    const auth = this.verifyToken(token);
    if (!auth.ok) return auth;
    if (!auth.user) {
      return { ok: false, status: 400, code: "USER_REQUIRED", message: "ایجاد تیکت توسط کاربر انجام می‌شود." };
    }
    const cleanSubject = String(subject || "").trim().slice(0, 180);
    const cleanBody = String(initialMessage || "").trim().slice(0, 4000);
    const cleanType = String(messageType || "TEXT").trim().toUpperCase() === "VOICE" ? "VOICE" : "TEXT";
    const cleanAudioUrl = String(audioUrl || "").trim();
    if (cleanSubject.length < 3) {
      return { ok: false, status: 400, code: "INVALID_SUBJECT", message: "موضوع تیکت باید حداقل ۳ کاراکتر باشد." };
    }
    if (cleanType === "VOICE") {
      if (!cleanAudioUrl || !isSafeInternalOrHttpUrl(cleanAudioUrl)) {
        return { ok: false, status: 400, code: "INVALID_AUDIO", message: "آدرس فایل صوتی معتبر نیست." };
      }
      if (Number(audioSizeBytes || 0) > 10 * 1024 * 1024) {
        return { ok: false, status: 400, code: "AUDIO_TOO_LARGE", message: "حجم پیام صوتی نباید بیشتر از ۱۰ مگابایت باشد." };
      }
    } else if (!cleanBody) {
      return { ok: false, status: 400, code: "EMPTY_MESSAGE", message: "متن پیام تیکت الزامی است." };
    }
    const id = `tkt_${crypto.randomBytes(6).toString("hex")}`;
    const ticketCode = `MOK-${id.replace(/^tkt_/, "").slice(0, 6).toUpperCase()}`;
    const now = new Date(this.nowFn()).toISOString();
    const safePriority = TICKET_PRIORITIES.includes(String(priority || "NORMAL").toUpperCase())
      ? String(priority).toUpperCase()
      : "NORMAL";
    const contact = resolveSubmittedContact(auth.user, { userName: contactName, phone: contactPhone });
    const snapshot = buildApplicantProfileSnapshot(
      auth.user,
      { userName: contact.fullName, phone: contact.phone, applicantProfileSnapshot },
      now
    );
    const displayName = (contact.fullName || auth.user.phone || "کاربر موک").slice(0, 120);
    const displayPhone = (contact.phone || auth.user.phone || "").slice(0, 40);
    const firstMsg = {
      id: `tmsg_${crypto.randomBytes(6).toString("hex")}`,
      ticketId: id,
      senderId: auth.user.userId,
      senderName: displayName,
      isAdmin: false,
      body: cleanBody,
      messageType: cleanType,
      audioUrl: cleanType === "VOICE" ? cleanAudioUrl : "",
      audioFileName: cleanType === "VOICE" ? String(audioFileName || "voice_ticket.m4a").slice(0, 160) : "",
      audioMime: cleanType === "VOICE" ? String(audioMime || "audio/mp4").slice(0, 80) : "",
      audioSizeBytes: cleanType === "VOICE" ? Math.max(0, Number(audioSizeBytes) || 0) : 0,
      durationSec: cleanType === "VOICE" ? Math.max(0, Math.min(600, Number(durationSec) || 0)) : 0,
      createdAt: now,
    };
    const ticket = {
      id,
      ticketCode,
      userId: auth.user.userId,
      userName: displayName,
      phone: displayPhone,
      applicantProfileSnapshot: snapshot,
      subject: cleanSubject,
      category: String(category || "GENERAL").trim().toUpperCase().slice(0, 60) || "GENERAL",
      status: "OPEN",
      priority: safePriority,
      assignedAdminUsername: "",
      assignedAdminTitle: "",
      assignedAt: "",
      lastResponseAt: now,
      lastResponderIsAdmin: false,
      internalNotes: [],
      statusHistory: [
        {
          fromStatus: "",
          toStatus: "OPEN",
          actorId: auth.user.userId,
          actorUsername: auth.user.phone || auth.user.userId,
          actorRole: "USER",
          timestamp: now,
        },
      ],
      createdAt: now,
      updatedAt: now,
      messages: [firstMsg],
    };
    this.state.tickets.unshift(ticket);
    this._persist();
    return { ok: true, status: 201, data: { ticket: formatTicketForUser(ticket), message: firstMsg } };
  }

  replySupportTicket({
    token,
    ticketId,
    body = "",
    messageType = "TEXT",
    audioUrl = "",
    audioFileName = "",
    audioMime = "",
    audioSizeBytes = 0,
    durationSec = 0,
  }) {
    const access = this.canAccessSupportTicket({ token, ticketId });
    if (!access.ok) return access;
    const { ticket, isAdmin, auth } = access.data;
    const cleanBody = String(body || "").trim().slice(0, 4000);
    const cleanType = String(messageType || "TEXT").trim().toUpperCase() === "VOICE" ? "VOICE" : "TEXT";
    const cleanAudioUrl = String(audioUrl || "").trim();
    if (cleanType === "VOICE") {
      if (!cleanAudioUrl || !isSafeInternalOrHttpUrl(cleanAudioUrl)) {
        return { ok: false, status: 400, code: "INVALID_AUDIO", message: "فایل صوتی معتبر نیست." };
      }
      if (Number(audioSizeBytes || 0) > 10 * 1024 * 1024) {
        return { ok: false, status: 400, code: "AUDIO_TOO_LARGE", message: "حجم پیام صوتی نباید بیشتر از ۱۰ مگابایت باشد." };
      }
    } else if (!cleanBody) {
      return { ok: false, status: 400, code: "EMPTY_REPLY", message: "متن پاسخ نمی‌تواند خالی باشد." };
    }
    const msg = {
      id: `tmsg_${crypto.randomBytes(6).toString("hex")}`,
      ticketId,
      senderId: isAdmin ? `admin:${auth.admin.username}` : auth.user.userId,
      senderName: isAdmin ? `پشتیبانی (${auth.admin.displayTitle || auth.admin.username})` : auth.user.fullName,
      isAdmin,
      body: cleanBody,
      messageType: cleanType,
      audioUrl: cleanType === "VOICE" ? cleanAudioUrl : "",
      audioFileName: cleanType === "VOICE" ? String(audioFileName || "voice_reply.m4a").slice(0, 160) : "",
      audioMime: cleanType === "VOICE" ? String(audioMime || "audio/mp4").slice(0, 80) : "",
      audioSizeBytes: cleanType === "VOICE" ? Math.max(0, Number(audioSizeBytes) || 0) : 0,
      durationSec: cleanType === "VOICE" ? Math.max(0, Math.min(600, Number(durationSec) || 0)) : 0,
      createdAt: new Date(this.nowFn()).toISOString(),
    };
    ticket.messages = ticket.messages || [];
    ticket.messages.push(msg);
    const prevReplyStatus = ticket.status || "OPEN";
    if (isAdmin && ticket.status !== "CLOSED") {
      ticket.status = "ANSWERED";
    } else if (!isAdmin && ticket.status === "ANSWERED") {
      ticket.status = "OPEN";
    }
    if (ticket.status !== prevReplyStatus) {
      ticket.statusHistory = Array.isArray(ticket.statusHistory) ? ticket.statusHistory : [];
      ticket.statusHistory.push({
        fromStatus: prevReplyStatus,
        toStatus: ticket.status,
        actorId: isAdmin ? auth.admin.username : auth.user.userId,
        actorUsername: isAdmin ? auth.admin.username : (auth.user.phone || auth.user.userId),
        actorRole: isAdmin ? auth.admin.role : "USER",
        timestamp: msg.createdAt,
      });
    }
    ticket.lastResponseAt = msg.createdAt;
    ticket.lastResponderIsAdmin = isAdmin;
    ticket.updatedAt = msg.createdAt;
    this._persist();
    return { ok: true, status: 201, data: msg };
  }

  updateSupportTicketStatus({ token, ticketId, status }) {
    const auth = this.verifyToken(token);
    if (!auth.ok) return auth;
    if (!canAdminManageTickets(auth)) {
      return { ok: false, status: 403, code: "FORBIDDEN", message: "مجوز تغییر وضعیت تیکت وجود ندارد." };
    }
    const cleanStatus = String(status || "").trim().toUpperCase();
    if (!TICKET_STATUSES.includes(cleanStatus)) {
      return { ok: false, status: 400, code: "INVALID_STATUS", message: "وضعیت تیکت معتبر نیست." };
    }
    const ticket = (this.state.tickets || []).find((t) => t && !t.isDeleted && t.id === ticketId);
    if (!ticket) return { ok: false, status: 404, code: "NOT_FOUND", message: "تیکت یافت نشد." };
    const prevStatus = ticket.status || "OPEN";
    const nextStatus = cleanStatus === "NEW" ? "OPEN" : cleanStatus;
    const nowIso = new Date(this.nowFn()).toISOString();
    ticket.status = nextStatus;
    ticket.updatedAt = nowIso;
    ticket.statusHistory = Array.isArray(ticket.statusHistory) ? ticket.statusHistory : [];
    if (nextStatus !== prevStatus) {
      ticket.statusHistory.push({
        fromStatus: prevStatus,
        toStatus: nextStatus,
        actorId: auth.admin.username,
        actorUsername: auth.admin.username,
        actorRole: auth.admin.role,
        timestamp: nowIso,
      });
    }
    this._recordAuditLog({
      actorUsername: auth.admin.username,
      actorRole: auth.admin.role,
      action: "TICKET_STATUS_CHANGE",
      targetType: "TICKET",
      targetId: ticket.id,
      summary: `تغییر وضعیت تیکت ${ticket.ticketCode || ticket.id} از ${prevStatus} به ${nextStatus}`,
      metadata: {
        fromStatus: prevStatus,
        toStatus: nextStatus,
      },
    });
    this._persist();
    return { ok: true, status: 200, data: formatTicketForAdmin(ticket) };
  }

  listAdminTickets({ token, query = {} }) {
    const auth = this.verifyToken(token);
    if (!auth.ok) return auth;
    if (!canAdminManageTickets(auth)) {
      return { ok: false, status: 403, code: "FORBIDDEN", message: "مجوز دسترسی به داشبورد تیکت‌ها وجود ندارد." };
    }
    return {
      ok: true,
      status: 200,
      data: queryAdminTickets(this.state.tickets || [], query),
    };
  }

  getAdminTicketDetail({ token, ticketId }) {
    const auth = this.verifyToken(token);
    if (!auth.ok) return auth;
    if (!canAdminManageTickets(auth)) {
      return { ok: false, status: 403, code: "FORBIDDEN", message: "مجوز دسترسی به جزئیات تیکت وجود ندارد." };
    }
    const ticket = (this.state.tickets || []).find((t) => t && !t.isDeleted && t.id === ticketId);
    if (!ticket) {
      return { ok: false, status: 404, code: "NOT_FOUND", message: "تیکت یافت نشد." };
    }
    return {
      ok: true,
      status: 200,
      data: {
        ticket: {
          ...formatTicketForAdmin(ticket),
          messages: ticket.messages || [],
        },
      },
    };
  }

  updateAdminTicket({ token, ticketId, status, priority, assignedAdminUsername, subject, category }) {
    const auth = this.verifyToken(token);
    if (!auth.ok) return auth;
    if (!canAdminManageTickets(auth)) {
      return { ok: false, status: 403, code: "FORBIDDEN", message: "مجوز بروزرسانی تیکت وجود ندارد." };
    }
    const ticket = (this.state.tickets || []).find((t) => t && !t.isDeleted && t.id === ticketId);
    if (!ticket) {
      return { ok: false, status: 404, code: "NOT_FOUND", message: "تیکت یافت نشد." };
    }
    const nowIso = new Date(this.nowFn()).toISOString();
    if (typeof subject === "string") {
      const cleanSubject = subject.trim().slice(0, 180);
      if (!cleanSubject) {
        return { ok: false, status: 400, code: "INVALID_SUBJECT", message: "موضوع تیکت نمی‌تواند خالی باشد." };
      }
      ticket.subject = cleanSubject;
    }
    if (typeof category === "string" && category.trim()) {
      const cleanCat = category.trim().toUpperCase();
      if (!["GENERAL", "ORG", "TECH", "MEMBERSHIP", "BILLING"].includes(cleanCat)) {
        return { ok: false, status: 400, code: "INVALID_CATEGORY", message: "دسته‌بندی تیکت معتبر نیست." };
      }
      ticket.category = cleanCat;
    }
    if (typeof status === "string" && status.trim()) {
      const cleanStatus = status.trim().toUpperCase();
      if (!TICKET_STATUSES.includes(cleanStatus)) {
        return { ok: false, status: 400, code: "INVALID_STATUS", message: "وضعیت تیکت معتبر نیست." };
      }
      const prevStatus = ticket.status || "OPEN";
      const nextStatus = cleanStatus === "NEW" ? "OPEN" : cleanStatus;
      ticket.status = nextStatus;
      if (nextStatus !== prevStatus) {
        ticket.statusHistory = Array.isArray(ticket.statusHistory) ? ticket.statusHistory : [];
        ticket.statusHistory.push({
          fromStatus: prevStatus,
          toStatus: nextStatus,
          actorId: auth.admin.username,
          actorUsername: auth.admin.username,
          actorRole: auth.admin.role,
          timestamp: nowIso,
        });
      }
    }
    if (typeof priority === "string" && priority.trim()) {
      const cleanPriority = priority.trim().toUpperCase();
      if (!TICKET_PRIORITIES.includes(cleanPriority)) {
        return { ok: false, status: 400, code: "INVALID_PRIORITY", message: "اولویت تیکت معتبر نیست." };
      }
      ticket.priority = cleanPriority;
    }
    if (typeof assignedAdminUsername === "string") {
      const cleanAdmin = assignedAdminUsername.trim().toLowerCase();
      if (!cleanAdmin) {
        ticket.assignedAdminUsername = "";
        ticket.assignedAdminTitle = "";
        ticket.assignedAt = "";
      } else {
        const targetInfo = this._findAdminTarget(cleanAdmin);
        const adm = targetInfo?.adminEntry || targetInfo?.linkedUser;
        if (!adm) {
          return { ok: false, status: 404, code: "ADMIN_NOT_FOUND", message: "کارشناس یا مدیر انتخاب‌شده یافت نشد." };
        }
        ticket.assignedAdminUsername = targetInfo.username || cleanAdmin;
        ticket.assignedAdminTitle = adm.displayTitle || adm.fullName || [adm.firstName, adm.lastName].filter(Boolean).join(" ").trim() || targetInfo.username;
        ticket.assignedAt = nowIso;
      }
    }
    ticket.updatedAt = nowIso;
    this._recordAuditLog({
      actorUsername: auth.admin.username,
      actorRole: auth.admin.role,
      action: "TICKET_UPDATE",
      targetType: "TICKET",
      targetId: ticket.id,
      summary: `بروزرسانی تیکت ${ticket.ticketCode || ticket.id}: وضعیت=${ticket.status}، اولویت=${ticket.priority}`,
    });
    this._persist();
    return {
      ok: true,
      status: 200,
      data: formatTicketForAdmin(ticket),
    };
  }

  addTicketInternalNote({ token, ticketId, note }) {
    const auth = this.verifyToken(token);
    if (!auth.ok) return auth;
    if (!canAdminManageTickets(auth)) {
      return { ok: false, status: 403, code: "FORBIDDEN", message: "مجوز ثبت یادداشت محرمانه وجود ندارد." };
    }
    const ticket = (this.state.tickets || []).find((t) => t && !t.isDeleted && t.id === ticketId);
    if (!ticket) {
      return { ok: false, status: 404, code: "NOT_FOUND", message: "تیکت یافت نشد." };
    }
    const cleanNote = String(note || "").trim().slice(0, 2000);
    if (!cleanNote) {
      return { ok: false, status: 400, code: "EMPTY_NOTE", message: "متن یادداشت داخلی نمی‌تواند خالی باشد." };
    }
    const nowIso = new Date(this.nowFn()).toISOString();
    const noteEntry = {
      id: `tnote_${crypto.randomBytes(6).toString("hex")}`,
      note: cleanNote,
      authorUsername: auth.admin.username,
      authorTitle: auth.admin.displayTitle || auth.admin.username,
      createdAt: nowIso,
    };
    ticket.internalNotes = Array.isArray(ticket.internalNotes) ? ticket.internalNotes : [];
    ticket.internalNotes.push(noteEntry);
    ticket.updatedAt = nowIso;
    this._recordAuditLog({
      actorUsername: auth.admin.username,
      actorRole: auth.admin.role,
      action: "TICKET_INTERNAL_NOTE",
      targetType: "TICKET",
      targetId: ticket.id,
      summary: `ثبت یادداشت داخلی محرمانه برای تیکت ${ticket.ticketCode || ticket.id}`,
    });
    this._persist();
    return {
      ok: true,
      status: 201,
      data: {
        ticket: formatTicketForAdmin(ticket),
        note: noteEntry,
      },
    };
  }

  deleteAdminTicket({ token, ticketId, mediaStore = null }) {
    const auth = this.requireActiveAdmin(token, { requiredPermission: "REQUESTS" });
    if (!auth.ok) return auth;
    const cleanId = String(ticketId || "").trim();
    if (!cleanId || cleanId.length > 160 || cleanId.includes("/")) {
      return { ok: false, status: 400, code: "INVALID_TICKET_ID", message: "شناسه تیکت معتبر نیست." };
    }
    const list = Array.isArray(this.state.tickets) ? this.state.tickets : [];
    const idx = list.findIndex((t) => t && !t.isDeleted && t.id === cleanId);
    if (idx < 0) {
      return { ok: false, status: 404, code: "TICKET_NOT_FOUND", message: "تیکت مورد نظر یافت نشد یا قبلاً حذف شده است." };
    }
    const ticket = list[idx];
    if (auth.admin.role === "Org Manager") {
      const managedOrgId = String(auth.admin.managedOrganizationId || "").trim();
      const ticketUserOrgs = ticket.userId ? this._userApprovedOrgIds(ticket.userId) : [];
      const inScope = managedOrgId && (
        String(ticket.organizationId || "").trim() === managedOrgId ||
        ticketUserOrgs.includes(managedOrgId)
      );
      if (!inScope) {
        return {
          ok: false,
          status: 403,
          code: "OUT_OF_SCOPE",
          message: "شما فقط مجاز به حذف تیکت‌های اعضای تشکل تحت مدیریت خود هستید.",
        };
      }
    }

    const extractMediaId = (rawUrl) => {
      const m = String(rawUrl || "").match(/\/api\/portal\/media\/([^/?#]+)/);
      if (!m) return "";
      try {
        return path.basename(decodeURIComponent(m[1]));
      } catch {
        return "";
      }
    };
    const linkedMediaSet = new Set();
    const topMediaId = extractMediaId(ticket.audioUrl);
    if (topMediaId) linkedMediaSet.add(topMediaId);
    const messages = Array.isArray(ticket.messages) ? ticket.messages : [];
    for (const msg of messages) {
      const mId = extractMediaId(msg?.audioUrl);
      if (mId) linkedMediaSet.add(mId);
    }
    for (const [mId, rec] of Object.entries(this.state.mediaFiles || {})) {
      if (!rec) continue;
      if (rec.ticketId === cleanId || (rec.visibility === "ticket" && rec.scopeId === cleanId)) {
        linkedMediaSet.add(mId);
      }
    }
    const linkedMediaIds = Array.from(linkedMediaSet);
    const messagesCount = messages.length;
    const internalNotesCount = Array.isArray(ticket.internalNotes) ? ticket.internalNotes.length : 0;
    const hasDependencies = messagesCount > 0 || internalNotesCount > 0 || linkedMediaIds.length > 0;
    const deletionMode = hasDependencies ? "SOFT" : "HARD";
    const nowMs = this.nowFn();
    const nowIso = new Date(nowMs).toISOString();
    const actorId = String(auth.admin.id || auth.admin.stableId || `admin:${auth.admin.username}`).slice(0, 128);
    const previousStatus = String(ticket.status || "");

    if (hasDependencies) {
      ticket.isDeleted = true;
      ticket.deletedAt = nowIso;
      ticket.deletedBy = auth.admin.username;
      ticket.deletedById = actorId;
      ticket.deletedByRole = auth.admin.role;
      ticket.deletionMode = "SOFT";
      ticket.updatedAt = nowIso;

      const retentionDays = Math.max(1, Number(this.state.mediaRetentionPolicy?.retentionDays || 30));
      const purgeAfterIso = new Date(nowMs + retentionDays * 24 * 60 * 60 * 1000).toISOString();
      for (const mId of linkedMediaIds) {
        const rec = this.state.mediaFiles?.[mId];
        if (rec) {
          rec.uploadStatus = "SOFT_DELETED";
          rec.deletedAt = nowIso;
          rec.purgeAfterIso = purgeAfterIso;
          rec.deletedBy = actorId;
          rec.updatedAt = nowIso;
        }
        if (mediaStore && typeof mediaStore.deleteMediaById === "function") {
          mediaStore.deleteMediaById(mId, {
            permanent: false,
            reason: "TICKET_DELETED",
            deletedBy: actorId,
            retentionDays,
          });
        }
      }
    } else {
      list.splice(idx, 1);
      this.state.tickets = list;
    }

    this._recordAuditLog({
      actorId,
      actorUsername: auth.admin.username,
      actorRole: auth.admin.role,
      action: "DELETE_SUPPORT_TICKET",
      targetType: "support_ticket",
      targetId: ticket.id,
      result: "SUCCESS",
      summary: `حذف تیکت ${ticket.ticketCode || ticket.id} (${deletionMode === "SOFT" ? "حذف نرم" : "حذف کامل"})`,
      metadata: {
        ticketCode: ticket.ticketCode || "",
        deletionMode,
        previousStatus,
        category: ticket.category || "",
        messagesCount,
        internalNotesCount,
        mediaCount: linkedMediaIds.length,
        deletedAt: nowIso,
      },
    });
    this._persist();
    return {
      ok: true,
      status: 200,
      data: {
        deleted: true,
        ticketId: ticket.id,
        ticketCode: ticket.ticketCode || "",
        deletionMode,
        dependencies: {
          messagesCount,
          internalNotesCount,
          mediaCount: linkedMediaIds.length,
        },
        deletedAt: nowIso,
        message: "تیکت با موفقیت حذف شد.",
      },
    };
  }

  _userApprovedOrgIds(userId) {
    if (!userId) return [];
    const fromMemberships = (this.state.orgMemberships || [])
      .filter((m) => m.userId === userId && m.status === "APPROVED" && m.organizationId)
      .map((m) => String(m.organizationId));
    const user = this._findUser(userId);
    const directOrg = user?.organizationId ? [String(user.organizationId)] : [];
    const managedOrg = user?.managedOrganizationId ? [String(user.managedOrganizationId)] : [];
    return [...new Set([...fromMemberships, ...directOrg, ...managedOrg])];
  }

  _buildMemberSnapshotForUser(userId, nowMs = this.nowFn()) {
    if (!userId) return null;
    const allMembers = buildUnifiedCrmMembers(this.state, nowMs, null);
    return allMembers.find((m) => m.userId === userId) || null;
  }

  _isNotificationVisibleToActor(n, { isAdmin, actorId, role, orgIds, nowMs, memberSnapshot = null }) {
    if (!n || n.isDeleted) return false;
    if (isAdmin) return true;
    const status = String(n.status || "PUBLISHED").toUpperCase();
    if (status === "DRAFT") return false;
    if (n.scheduledAt) {
      const scheduledMs = Date.parse(n.scheduledAt);
      if (!Number.isNaN(scheduledMs) && scheduledMs > nowMs) return false;
    }
    if (doesNotificationHaveTargeting(n)) {
      if (memberSnapshot) {
        return doesMemberMatchNotificationTarget(memberSnapshot, n);
      }
      if (n.targetUserId && n.targetUserId !== actorId) return false;
      if (Array.isArray(n.targetUserIds) && n.targetUserIds.length > 0 && !n.targetUserIds.includes(actorId)) return false;
      if (n.targetRole && n.targetRole !== role) return false;
      if (n.targetOrganizationId && !orgIds.includes(n.targetOrganizationId)) return false;
      if (n.targetSectionType || n.targetSectionId || n.targetMembershipStatus) return false;
      return true;
    }
    if (n.targetUserId && n.targetUserId !== actorId) return false;
    if (n.targetRole && n.targetRole !== role) return false;
    if (n.targetOrganizationId && !orgIds.includes(n.targetOrganizationId)) return false;
    return true;
  }

  _computeTargetedNotificationRecipients(notif) {
    const allMembers = buildUnifiedCrmMembers(this.state, this.nowFn(), null);
    const hasTargeting = doesNotificationHaveTargeting(notif);
    const matchedMembers = hasTargeting
      ? allMembers.filter((m) => doesMemberMatchNotificationTarget(m, notif))
      : allMembers;
    const matchedIds = new Set(matchedMembers.map((m) => m.userId));
    const allTokens = (this.state.pushTokens || []).filter((t) => t.valid !== false && t.deviceToken);
    const matchingTokens = hasTargeting
      ? allTokens.filter((t) => matchedIds.has(t.actorId))
      : allTokens;
    return {
      matchedMembers,
      matchedIds,
      matchingTokens,
    };
  }

  registerPushToken({ token, deviceToken, platform = "ANDROID", deviceId = "" }) {
    const auth = this.verifyToken(token);
    if (!auth.ok) return auth;
    const cleanToken = String(deviceToken || "").trim();
    if (cleanToken.length < 8 || cleanToken.length > 512) {
      return { ok: false, status: 400, code: "INVALID_PUSH_TOKEN", message: "توکن اعلان دستگاه نامعتبر است." };
    }
    const isAdmin = auth.audience === "admin";
    const actorId = isAdmin ? `admin:${auth.admin.username}` : auth.user.userId;
    const role = isAdmin ? auth.admin.role : (auth.user.role || "USER");
    const orgIds = isAdmin
      ? (auth.admin.managedOrganizationId ? [auth.admin.managedOrganizationId] : [])
      : this._userApprovedOrgIds(actorId);
    const cleanDeviceId = String(deviceId || "").trim().slice(0, 128);
    const nowIso = new Date(this.nowFn()).toISOString();
    this.state.pushTokens = (this.state.pushTokens || []).filter(
      (t) => t.deviceToken !== cleanToken && (!cleanDeviceId || t.deviceId !== cleanDeviceId || t.actorId !== actorId)
    );
    const entry = {
      id: `ptok_${crypto.randomBytes(6).toString("hex")}`,
      actorId,
      role,
      organizationIds: orgIds,
      deviceToken: cleanToken,
      deviceId: cleanDeviceId,
      platform: String(platform || "ANDROID").toUpperCase().slice(0, 24),
      valid: true,
      updatedAt: nowIso,
      createdAt: nowIso,
    };
    this.state.pushTokens.push(entry);
    this._persist();
    return { ok: true, status: 200, data: { registered: true, id: entry.id, updatedAt: nowIso } };
  }

  unregisterPushToken({ token, deviceToken = "", deviceId = "" }) {
    const auth = this.verifyToken(token);
    if (!auth.ok) return auth;
    const isAdmin = auth.audience === "admin";
    const actorId = isAdmin ? `admin:${auth.admin.username}` : auth.user.userId;
    const cleanToken = String(deviceToken || "").trim();
    const cleanDeviceId = String(deviceId || "").trim();
    const before = (this.state.pushTokens || []).length;
    this.state.pushTokens = (this.state.pushTokens || []).filter((t) => {
      if (t.actorId !== actorId) return true;
      if (cleanToken && t.deviceToken === cleanToken) return false;
      if (cleanDeviceId && t.deviceId === cleanDeviceId) return false;
      if (!cleanToken && !cleanDeviceId) return false;
      return true;
    });
    this._persist();
    return { ok: true, status: 200, data: { unregistered: before - this.state.pushTokens.length } };
  }

  async _dispatchMobilePushNotification(notif) {
    const { matchedMembers, matchingTokens } = this._computeTargetedNotificationRecipients(notif);
    const matching = matchingTokens;
    const fcmServerKey = String(process.env.FCM_SERVER_KEY || "").trim();
    let delivered = 0;
    let failed = 0;
    const invalidTokens = new Set();
    let deliveryStatus = matching.length > 0 ? "DISPATCHED_PULL_READY" : "SAVED_NO_TOKENS";

    if (fcmServerKey && matching.length > 0 && typeof fetch === "function") {
      for (const entry of matching) {
        let sent = false;
        for (let attempt = 0; attempt < 2 && !sent; attempt++) {
          try {
            const resp = await fetch("https://fcm.googleapis.com/fcm/send", {
              method: "POST",
              headers: {
                "Content-Type": "application/json",
                Authorization: `key=${fcmServerKey}`,
              },
              body: JSON.stringify({
                to: entry.deviceToken,
                priority: "high",
                notification: {
                  title: notif.title,
                  body: notif.body,
                  image: notif.imageUrl || undefined,
                },
                data: {
                  notificationId: notif.id,
                  category: notif.category,
                  routeKey: notif.routeKey || (notif.category === "APP_UPDATE" ? "APP_UPDATE" : "NOTIFICATIONS"),
                  imageUrl: notif.imageUrl || "",
                  targetVersionCode: String(notif.targetVersionCode || 0),
                  targetVersionName: notif.targetVersionName || "",
                  downloadUrl: notif.downloadUrl || "",
                  actionLabel: notif.actionLabel || "",
                  publishedAt: notif.publishedAt || notif.dispatchedAt || notif.createdAt || "",
                },
              }),
            });
            const json = await resp.json().catch(() => ({}));
            if (resp.ok && Number(json.failure || 0) === 0) {
              delivered++;
              sent = true;
            } else {
              const errCode = json?.results?.[0]?.error || "";
              if (errCode === "NotRegistered" || errCode === "InvalidRegistration") {
                invalidTokens.add(entry.deviceToken);
                failed++;
                break;
              }
              if (attempt === 1) failed++;
            }
          } catch {
            if (attempt === 1) failed++;
          }
        }
      }
      if (invalidTokens.size > 0) {
        this.state.pushTokens = (this.state.pushTokens || []).filter((t) => !invalidTokens.has(t.deviceToken));
      }
      deliveryStatus = failed === 0 ? "SENT" : (delivered > 0 ? "PARTIAL" : "FAILED");
    } else if (matching.length > 0) {
      delivered = matching.length;
    }

    notif.deliveryStatus = deliveryStatus;
    notif.deliveredCount = delivered;
    notif.failedCount = failed;
    notif.targetedRecipientsCount = matchedMembers.length;
    notif.targetedTokensCount = matching.length;
    notif.dispatchedAt = new Date(this.nowFn()).toISOString();

    this.state.notificationDeliveryLogs = this.state.notificationDeliveryLogs || [];
    this.state.notificationDeliveryLogs.unshift({
      id: `ndlog_${crypto.randomBytes(6).toString("hex")}`,
      notificationId: notif.id,
      title: notif.title,
      audienceMode: notif.audienceMode || "ALL",
      targetSummary: notif.targetSummary || "",
      status: deliveryStatus,
      targetedRecipientsCount: matchedMembers.length,
      targetedTokensCount: matching.length,
      deliveredCount: delivered,
      failedCount: failed,
      prunedTokensCount: invalidTokens.size,
      createdAt: notif.dispatchedAt,
    });
    if (this.state.notificationDeliveryLogs.length > 300) {
      this.state.notificationDeliveryLogs = this.state.notificationDeliveryLogs.slice(0, 300);
    }
    return notif;
  }

  previewNotificationAudience({
    token,
    targetUserId = "",
    targetUserIds = [],
    targetRole = "",
    targetOrganizationId = "",
    targetSectionType = "",
    targetSectionId = "",
    targetMembershipStatus = "",
  }) {
    const auth = this.verifyToken(token);
    if (!auth.ok) return auth;
    if (!canAdminManageTargetedNotifications(auth)) {
      return { ok: false, status: 403, code: "FORBIDDEN", message: "مجوز پیش‌نمایش مخاطبان اعلان وجود ندارد." };
    }
    const probe = {
      targetUserId: String(targetUserId || "").trim(),
      targetUserIds: Array.isArray(targetUserIds) ? targetUserIds.map((x) => String(x || "").trim()).filter(Boolean) : [],
      targetRole: String(targetRole || "").trim(),
      targetOrganizationId: String(targetOrganizationId || "").trim(),
      targetSectionType: String(targetSectionType || "").trim(),
      targetSectionId: String(targetSectionId || "").trim(),
      targetMembershipStatus: String(targetMembershipStatus || "").trim(),
    };
    const { matchedMembers, matchingTokens } = this._computeTargetedNotificationRecipients(probe);
    return {
      ok: true,
      status: 200,
      data: {
        matchedCount: matchedMembers.length,
        pushReadyTokensCount: matchingTokens.length,
        sampleRecipients: matchedMembers.slice(0, 15).map((m) => ({
          userId: m.userId,
          fullName: m.fullName,
          phone: m.phone,
          role: m.role,
          membershipStatusSummary: m.membershipStatusSummary,
        })),
      },
    };
  }

  listNotificationDeliveryHistory({ token, limit = 100 }) {
    const auth = this.verifyToken(token);
    if (!auth.ok) return auth;
    if (!canAdminManageTargetedNotifications(auth)) {
      return { ok: false, status: 403, code: "FORBIDDEN", message: "مجوز مشاهده سوابق ارسال اعلانات وجود ندارد." };
    }
    const safeLimit = Math.max(1, Math.min(300, Number(limit) || 100));
    return {
      ok: true,
      status: 200,
      data: {
        deliveryLogs: (this.state.notificationDeliveryLogs || []).filter((l) => l && !l.notificationDeleted).slice(0, safeLimit),
        notifications: (this.state.notifications || []).filter((n) => n && !n.isDeleted).slice(0, safeLimit),
      },
    };
  }

  listNotifications({ token, limit = 50, offset = 0 }) {
    const auth = this.verifyToken(token);
    if (!auth.ok) return auth;
    const isAdmin = auth.audience === "admin";
    const actorId = isAdmin ? `admin:${auth.admin.username}` : auth.user.userId;
    const role = isAdmin ? auth.admin.role : (auth.user.role || "USER");
    const orgIds = isAdmin
      ? (auth.admin.managedOrganizationId ? [auth.admin.managedOrganizationId] : [])
      : this._userApprovedOrgIds(actorId);
    const nowMs = this.nowFn();
    const memberSnapshot = !isAdmin ? this._buildMemberSnapshotForUser(actorId, nowMs) : null;
    const visible = (this.state.notifications || []).filter((n) =>
      this._isNotificationVisibleToActor(n, { isAdmin, actorId, role, orgIds, nowMs, memberSnapshot })
    );
    const safeLimit = Math.max(1, Math.min(200, Number(limit) || 50));
    const safeOffset = Math.max(0, Number(offset) || 0);
    const paged = visible.slice(safeOffset, safeOffset + safeLimit);
    const unreadCount = visible.filter((n) => {
      const readBy = Array.isArray(n.readBy) ? n.readBy : [];
      return !readBy.includes(actorId) && !(n.targetUserId === actorId && n.isRead);
    }).length;
    return {
      ok: true,
      status: 200,
      data: {
        notifications: paged,
        total: visible.length,
        hasMore: safeOffset + safeLimit < visible.length,
        unreadCount,
      },
    };
  }

  async sendNotification({
    token,
    title,
    body,
    category = "ANNOUNCEMENT",
    routeKey = "HOME",
    audienceMode = "ALL",
    targetUserId = "",
    targetUserIds = [],
    targetRole = "",
    targetOrganizationId = "",
    targetSectionType = "",
    targetSectionId = "",
    targetMembershipStatus = "",
    targetSummary = "",
    imageUrl = "",
    status = "PUBLISHED",
    scheduledAt = "",
    dedupKey = "",
    targetVersionCode = 0,
    targetVersionName = "",
    downloadUrl = "",
    actionLabel = "",
  }) {
    const auth = this.verifyToken(token);
    if (!auth.ok) return auth;
    if (!canAdminManageTargetedNotifications(auth)) {
      return { ok: false, status: 403, code: "FORBIDDEN", message: "مجوز ارسال اعلان برای حساب شما فعال نیست." };
    }
    const cleanTitle = String(title || "").trim().slice(0, 160);
    const cleanBody = String(body || "").trim().slice(0, 1500);
    if (!cleanTitle || !cleanBody) {
      return { ok: false, status: 400, code: "INVALID_NOTIFICATION", message: "عنوان و متن اعلان الزامی است." };
    }
    const cleanImage = String(imageUrl || "").trim();
    if (cleanImage && !isSafePosterImageUrl(cleanImage)) {
      return { ok: false, status: 400, code: "INVALID_IMAGE_URL", message: "نشانی تصویر اعلان معتبر نیست." };
    }
    const cleanDownloadUrl = String(downloadUrl || "").trim().slice(0, 500);
    if (cleanDownloadUrl && !isSafeUpdateDownloadUrl(cleanDownloadUrl)) {
      return {
        ok: false,
        status: 400,
        code: "INVALID_DOWNLOAD_URL",
        message: "نشانی دانلود نسخه جدید معتبر نیست (فقط HTTPS یا سرور رسمی موک مجاز است).",
      };
    }
    const cleanDedup = String(dedupKey || "").trim().slice(0, 120);
    if (cleanDedup) {
      const duplicate = (this.state.notifications || []).find((n) => n && !n.isDeleted && n.dedupKey === cleanDedup);
      if (duplicate) {
        return { ok: true, status: 200, data: duplicate };
      }
    }
    const nowMs = this.nowFn();
    const nowIso = new Date(nowMs).toISOString();
    const cleanScheduled = String(scheduledAt || "").trim().slice(0, 64);
    const scheduledMs = cleanScheduled ? Date.parse(cleanScheduled) : NaN;
    let resolvedStatus = ["DRAFT", "SCHEDULED", "PUBLISHED"].includes(String(status || "").toUpperCase())
      ? String(status).toUpperCase()
      : "PUBLISHED";
    if (resolvedStatus === "PUBLISHED" && !Number.isNaN(scheduledMs) && scheduledMs > nowMs) {
      resolvedStatus = "SCHEDULED";
    }
    const resolvedCategory = normalizeNotificationCategory(category);
    const cleanRouteKey = String(routeKey || "").trim().slice(0, 120)
      || (resolvedCategory === "APP_UPDATE" ? "APP_UPDATE" : "HOME");
    const parsedVersionCode = Math.max(0, Number.parseInt(String(targetVersionCode ?? 0), 10) || 0);
    const cleanVersionName = String(targetVersionName || "").trim().slice(0, 40);
    const cleanActionLabel = String(actionLabel || "").trim().slice(0, 80);
    const notif = {
      id: `notif_${crypto.randomBytes(6).toString("hex")}`,
      audienceMode: String(audienceMode || "ALL").trim().toUpperCase().slice(0, 40),
      targetUserId: String(targetUserId || "").trim().slice(0, 128),
      targetUserIds: Array.isArray(targetUserIds) ? targetUserIds.map((x) => String(x || "").trim()).filter(Boolean) : [],
      targetRole: String(targetRole || "").trim().slice(0, 60),
      targetOrganizationId: String(targetOrganizationId || "").trim().slice(0, 128),
      targetSectionType: String(targetSectionType || "").trim().toUpperCase().slice(0, 40),
      targetSectionId: String(targetSectionId || "").trim().slice(0, 128),
      targetMembershipStatus: String(targetMembershipStatus || "").trim().toUpperCase().slice(0, 40),
      targetSummary: String(targetSummary || "").trim().slice(0, 200),
      title: cleanTitle,
      body: cleanBody,
      category: resolvedCategory,
      routeKey: cleanRouteKey,
      imageUrl: cleanImage,
      targetVersionCode: parsedVersionCode,
      targetVersionName: cleanVersionName,
      downloadUrl: cleanDownloadUrl,
      actionLabel: cleanActionLabel,
      publishedAt: resolvedStatus === "PUBLISHED" ? nowIso : "",
      status: resolvedStatus,
      scheduledAt: cleanScheduled,
      dedupKey: cleanDedup,
      deliveryStatus: resolvedStatus === "PUBLISHED" ? "PENDING" : resolvedStatus,
      deliveredCount: 0,
      failedCount: 0,
      targetedRecipientsCount: 0,
      targetedTokensCount: 0,
      createdBy: auth.admin.username,
      readBy: [],
      isRead: false,
      createdAt: nowIso,
    };
    this.state.notifications.unshift(notif);
    if (resolvedStatus === "PUBLISHED") {
      await this._dispatchMobilePushNotification(notif);
    }
    this._recordAuditLog({
      actorUsername: auth.admin.username,
      actorRole: auth.admin.role,
      action: "NOTIFICATION_CREATE",
      targetType: "NOTIFICATION",
      targetId: notif.id,
      summary: `ثبت اعلان «${notif.title}» (${notif.category} / ${notif.status})`,
    });
    this._persist();
    return { ok: true, status: 201, data: notif };
  }

  async updateNotification({
    token,
    notificationId,
    title,
    body,
    category,
    routeKey,
    audienceMode,
    targetUserId,
    targetUserIds,
    targetRole,
    targetOrganizationId,
    targetSectionType,
    targetSectionId,
    targetMembershipStatus,
    targetSummary,
    imageUrl,
    status,
    scheduledAt,
    targetVersionCode,
    targetVersionName,
    downloadUrl,
    actionLabel,
  }) {
    const auth = this.requireActiveAdmin(token, { requiredPermission: "PAGES" });
    if (!auth.ok) return auth;
    const notif = (this.state.notifications || []).find((n) => n && !n.isDeleted && n.id === notificationId);
    if (!notif) return { ok: false, status: 404, code: "NOT_FOUND", message: "اعلان یافت نشد." };
    const prevStatus = notif.status || "PUBLISHED";
    if (typeof title === "string" && title.trim()) notif.title = title.trim().slice(0, 160);
    if (typeof body === "string" && body.trim()) notif.body = body.trim().slice(0, 1500);
    if (typeof category === "string" && category.trim()) notif.category = normalizeNotificationCategory(category);
    if (typeof routeKey === "string" && routeKey.trim()) notif.routeKey = routeKey.trim().slice(0, 120);
    if (typeof audienceMode === "string" && audienceMode.trim()) {
      notif.audienceMode = audienceMode.trim().toUpperCase().slice(0, 40) || "ALL";
    }
    if (typeof targetUserId === "string") notif.targetUserId = targetUserId.trim().slice(0, 128);
    if (Array.isArray(targetUserIds)) {
      notif.targetUserIds = targetUserIds.map((x) => String(x || "").trim()).filter(Boolean);
    }
    if (typeof targetRole === "string") notif.targetRole = targetRole.trim().slice(0, 60);
    if (typeof targetOrganizationId === "string") notif.targetOrganizationId = targetOrganizationId.trim().slice(0, 128);
    if (typeof targetSectionType === "string") notif.targetSectionType = targetSectionType.trim().toUpperCase().slice(0, 40);
    if (typeof targetSectionId === "string") notif.targetSectionId = targetSectionId.trim().slice(0, 128);
    if (typeof targetMembershipStatus === "string") notif.targetMembershipStatus = targetMembershipStatus.trim().toUpperCase().slice(0, 40);
    if (typeof targetSummary === "string") notif.targetSummary = targetSummary.trim().slice(0, 200);
    // Keep audience targeting consistent if mode changed cleanly without residual fields
    const activeMode = String(notif.audienceMode || "ALL").trim().toUpperCase();
    if (activeMode === "ALL") {
      notif.targetUserId = "";
      notif.targetUserIds = [];
      notif.targetRole = "";
      notif.targetOrganizationId = "";
      notif.targetSectionType = "";
      notif.targetSectionId = "";
      notif.targetMembershipStatus = "";
    } else if (activeMode === "ORG") {
      notif.targetUserId = "";
      notif.targetUserIds = [];
      notif.targetRole = "";
      notif.targetSectionType = "";
      notif.targetSectionId = "";
      notif.targetMembershipStatus = "";
    } else if (activeMode === "ROLE") {
      notif.targetUserId = "";
      notif.targetUserIds = [];
      notif.targetOrganizationId = "";
      notif.targetSectionType = "";
      notif.targetSectionId = "";
      notif.targetMembershipStatus = "";
    } else if (activeMode === "USER") {
      notif.targetUserIds = [];
      notif.targetRole = "";
      notif.targetOrganizationId = "";
      notif.targetSectionType = "";
      notif.targetSectionId = "";
      notif.targetMembershipStatus = "";
    } else if (activeMode === "SELECTED_USERS") {
      notif.targetUserId = "";
      notif.targetRole = "";
      notif.targetOrganizationId = "";
      notif.targetSectionType = "";
      notif.targetSectionId = "";
      notif.targetMembershipStatus = "";
    } else if (activeMode === "SECTION") {
      notif.targetUserId = "";
      notif.targetUserIds = [];
      notif.targetRole = "";
      notif.targetMembershipStatus = "";
    } else if (activeMode === "MEMBERSHIP") {
      notif.targetUserId = "";
      notif.targetUserIds = [];
      notif.targetRole = "";
      notif.targetOrganizationId = "";
      notif.targetSectionType = "";
      notif.targetSectionId = "";
    }
    if (typeof imageUrl === "string") {
      const cleanImage = imageUrl.trim();
      if (cleanImage && !isSafePosterImageUrl(cleanImage)) {
        return { ok: false, status: 400, code: "INVALID_IMAGE_URL", message: "نشانی تصویر اعلان معتبر نیست." };
      }
      notif.imageUrl = cleanImage;
    }
    if (typeof downloadUrl === "string") {
      const cleanDownloadUrl = downloadUrl.trim().slice(0, 500);
      if (cleanDownloadUrl && !isSafeUpdateDownloadUrl(cleanDownloadUrl)) {
        return {
          ok: false,
          status: 400,
          code: "INVALID_DOWNLOAD_URL",
          message: "نشانی دانلود نسخه جدید معتبر نیست (فقط HTTPS یا سرور رسمی موک مجاز است).",
        };
      }
      notif.downloadUrl = cleanDownloadUrl;
    }
    if (targetVersionCode !== undefined && targetVersionCode !== null) {
      notif.targetVersionCode = Math.max(0, Number.parseInt(String(targetVersionCode), 10) || 0);
    }
    if (typeof targetVersionName === "string") {
      notif.targetVersionName = targetVersionName.trim().slice(0, 40);
    }
    if (typeof actionLabel === "string") {
      notif.actionLabel = actionLabel.trim().slice(0, 80);
    }
    if (typeof scheduledAt === "string") notif.scheduledAt = scheduledAt.trim().slice(0, 64);
    if (typeof status === "string" && ["DRAFT", "SCHEDULED", "PUBLISHED"].includes(status.toUpperCase())) {
      notif.status = status.toUpperCase();
    }
    if (notif.status !== "SCHEDULED") {
      notif.scheduledAt = "";
    }
    const nowIso = new Date(this.nowFn()).toISOString();
    notif.updatedAt = nowIso;
    if (prevStatus !== "PUBLISHED" && notif.status === "PUBLISHED") {
      if (!notif.publishedAt) notif.publishedAt = nowIso;
      await this._dispatchMobilePushNotification(notif);
    }
    this._recordAuditLog({
      actorUsername: auth.admin.username,
      actorRole: auth.admin.role,
      action: "NOTIFICATION_UPDATE",
      targetType: "NOTIFICATION",
      targetId: notif.id,
      summary: `ویرایش اعلان «${notif.title}» (${notif.status} / ${notif.audienceMode || "ALL"})`,
    });
    this._persist();
    return { ok: true, status: 200, data: notif };
  }

  deleteNotification({ token, notificationId }) {
    const auth = this.requireActiveAdmin(token, { requiredPermission: "PAGES" });
    if (!auth.ok) return auth;
    const cleanId = String(notificationId || "").trim();
    if (!cleanId || cleanId.length > 160 || cleanId.includes("/")) {
      return { ok: false, status: 400, code: "INVALID_NOTIFICATION_ID", message: "شناسه اعلان معتبر نیست." };
    }
    const list = Array.isArray(this.state.notifications) ? this.state.notifications : [];
    const idx = list.findIndex((n) => n && !n.isDeleted && n.id === cleanId);
    if (idx < 0) {
      return { ok: false, status: 404, code: "NOTIFICATION_NOT_FOUND", message: "اعلان مورد نظر یافت نشد یا قبلاً حذف شده است." };
    }
    const notif = list[idx];
    if (auth.admin.role === "Org Manager") {
      const managedOrgId = String(auth.admin.managedOrganizationId || "").trim();
      const inScope = managedOrgId &&
        String(notif.targetOrganizationId || "").trim() === managedOrgId &&
        String(notif.audienceMode || "").trim().toUpperCase() === "ORG";
      if (!inScope) {
        return {
          ok: false,
          status: 403,
          code: "OUT_OF_SCOPE",
          message: "شما فقط مجاز به حذف اعلان‌های اختصاصی تشکل تحت مدیریت خود هستید.",
        };
      }
    }

    const deliveredCount = Math.max(0, Number(notif.deliveredCount) || 0);
    const readCount = Array.isArray(notif.readBy) ? notif.readBy.length : 0;
    const allLogs = Array.isArray(this.state.notificationDeliveryLogs) ? this.state.notificationDeliveryLogs : [];
    const matchingLogs = allLogs.filter((l) => l && l.notificationId === cleanId && !l.notificationDeleted);
    const deliveryLogsCount = matchingLogs.length;
    const hasDependencies = deliveredCount > 0 || readCount > 0 || deliveryLogsCount > 0;
    const deletionMode = hasDependencies ? "SOFT" : "HARD";
    const nowIso = new Date(this.nowFn()).toISOString();
    const actorId = String(auth.admin.id || auth.admin.stableId || `admin:${auth.admin.username}`).slice(0, 128);
    const previousStatus = String(notif.status || "PUBLISHED");

    if (hasDependencies) {
      notif.isDeleted = true;
      notif.deletedAt = nowIso;
      notif.deletedBy = auth.admin.username;
      notif.deletedById = actorId;
      notif.deletedByRole = auth.admin.role;
      notif.deletionMode = "SOFT";
      notif.updatedAt = nowIso;
      for (const log of allLogs) {
        if (log && log.notificationId === cleanId) {
          log.notificationDeleted = true;
          log.notificationDeletedAt = nowIso;
        }
      }
    } else {
      list.splice(idx, 1);
      this.state.notifications = list;
      this.state.notificationDeliveryLogs = allLogs.filter((l) => l && l.notificationId !== cleanId);
    }

    this._recordAuditLog({
      actorId,
      actorUsername: auth.admin.username,
      actorRole: auth.admin.role,
      action: "DELETE_NOTIFICATION",
      targetType: "notification",
      targetId: notif.id,
      result: "SUCCESS",
      summary: `حذف اعلان ${notif.id} (${deletionMode === "SOFT" ? "حذف نرم" : "حذف کامل"})`,
      metadata: {
        category: notif.category || "",
        previousStatus,
        audienceMode: notif.audienceMode || "ALL",
        deletionMode,
        deliveredCount,
        readCount,
        deliveryLogsCount,
        deletedAt: nowIso,
      },
    });
    this._persist();
    return {
      ok: true,
      status: 200,
      data: {
        deleted: true,
        notificationId: notif.id,
        deletionMode,
        dependencies: {
          deliveredCount,
          readCount,
          deliveryLogsCount,
        },
        deletedAt: nowIso,
        message: "اعلان با موفقیت حذف شد.",
      },
    };
  }

  markNotificationRead({ token, notificationId }) {
    const auth = this.verifyToken(token);
    if (!auth.ok) return auth;
    const isAdmin = auth.audience === "admin";
    const actorId = isAdmin ? `admin:${auth.admin.username}` : auth.user.userId;
    const role = isAdmin ? auth.admin.role : (auth.user.role || "USER");
    const orgIds = isAdmin
      ? (auth.admin.managedOrganizationId ? [auth.admin.managedOrganizationId] : [])
      : this._userApprovedOrgIds(actorId);
    const nowMs = this.nowFn();
    const memberSnapshot = !isAdmin ? this._buildMemberSnapshotForUser(actorId, nowMs) : null;
    const n = (this.state.notifications || []).find((x) => x && !x.isDeleted && x.id === notificationId);
    if (!n) return { ok: false, status: 404, code: "NOT_FOUND", message: "اعلان یافت نشد." };
    if (!this._isNotificationVisibleToActor(n, { isAdmin, actorId, role, orgIds, nowMs, memberSnapshot })) {
      return { ok: false, status: 403, code: "FORBIDDEN", message: "دسترسی به این اعلان مجاز نیست." };
    }
    n.readBy = Array.isArray(n.readBy) ? n.readBy : [];
    if (!n.readBy.includes(actorId)) n.readBy.push(actorId);
    if (n.targetUserId === actorId) n.isRead = true;
    this._persist();
    return { ok: true, status: 200, data: n };
  }

  markAllNotificationsRead({ token }) {
    const auth = this.verifyToken(token);
    if (!auth.ok) return auth;
    const isAdmin = auth.audience === "admin";
    const actorId = isAdmin ? `admin:${auth.admin.username}` : auth.user.userId;
    const role = isAdmin ? auth.admin.role : (auth.user.role || "USER");
    const orgIds = isAdmin
      ? (auth.admin.managedOrganizationId ? [auth.admin.managedOrganizationId] : [])
      : this._userApprovedOrgIds(actorId);
    const nowMs = this.nowFn();
    const memberSnapshot = !isAdmin ? this._buildMemberSnapshotForUser(actorId, nowMs) : null;
    let markedCount = 0;
    for (const n of this.state.notifications || []) {
      if (!this._isNotificationVisibleToActor(n, { isAdmin, actorId, role, orgIds, nowMs, memberSnapshot })) continue;
      n.readBy = Array.isArray(n.readBy) ? n.readBy : [];
      if (!n.readBy.includes(actorId)) {
        n.readBy.push(actorId);
        markedCount++;
      }
      if (n.targetUserId === actorId) n.isRead = true;
    }
    this._persist();
    return { ok: true, status: 200, data: { markedCount } };
  }

  getAdminStats({ token }) {
    const auth = this.requireActiveAdmin(token);
    if (!auth.ok) return auth;
    const users = Object.values(this.state.users || {});
    const rooms = this.state.chatRooms || [];
    const tickets = (this.state.tickets || []).filter((t) => t && !t.isDeleted);
    return {
      ok: true,
      status: 200,
      data: {
        usersCount: users.length,
        organizationsCount: (this.state.cmsItems.organizations || []).length,
        productsCount: (this.state.cmsItems.products || []).length,
        eventsCount: (this.state.cmsItems.events || []).length,
        workshopsCount: (this.state.cmsItems.workshops || []).length,
        membershipsCount: this.state.orgMemberships.length,
        pendingMembershipsCount: this.state.orgMemberships.filter((m) => m.status === "PENDING").length,
        requestsCount: this.state.requests.length,
        newRequestsCount: this.state.requests.filter((r) => r.status === "NEW").length,
        chatRoomsCount: rooms.length,
        directOrGroupRoomsCount: rooms.filter((r) => r.roomType === "GROUP" || r.roomType === "DIRECT").length,
        ticketsCount: tickets.length,
        unansweredTicketsCount: tickets.filter((t) => t.status === "OPEN").length,
      },
    };
  }

  async requestPasswordRecovery({ phone }) {
    const normalizedPhone = normalizePhone(phone);
    if (!normalizedPhone) {
      return { ok: false, status: 400, code: "INVALID_PHONE", message: "شماره موبایل معتبر وارد کنید (مثال: 09123456789)." };
    }
    if (!this.recoveryWebhookUrl) {
      return {
        ok: false,
        status: 503,
        code: "RECOVERY_PROVIDER_NOT_CONFIGURED",
        message: "سرویس خودکار بازیابی رمز عبور هنوز به درگاه ارسال کد متصل نشده است. برای بازیابی حساب با پشتیبانی BTMO (+989183596901) یا گفتگوی آنلاین تماس بگیرید.",
      };
    }
    const reqItem = {
      id: `rec_${crypto.randomBytes(6).toString("hex")}`,
      phone: normalizedPhone,
      status: "QUEUED",
      createdAt: new Date(this.nowFn()).toISOString(),
    };
    this.state.recoveryRequests.push(reqItem);
    this._persist();
    return {
      ok: true,
      status: 202,
      data: {
        requestId: reqItem.id,
        status: "QUEUED",
        message: "درخواست بازیابی رمز عبور ثبت و به درگاه بازیابی ارسال شد.",
      },
    };
  }

  // --- REAL-TIME PRESENCE, REACTIONS & CENTRALIZED CHAT OVERSIGHT ---

  recordPresenceHeartbeat({ token, roomId = "" }) {
    const auth = this.verifyToken(token);
    if (!auth.ok) return auth;
    const cleanRoom = this._canonicalRoomId(roomId).slice(0, 128);
    if (cleanRoom && isTeamForumRoom(cleanRoom) && !this._canAccessTeamForum(auth)) {
      return {
        ok: false,
        status: 403,
        code: "TEAM_FORUM_ONLY",
        message: "دسترسی به تالار هم‌اندیشی و مدیریت MOK مجاز نیست.",
      };
    }
    const now = this.nowFn();
    if (!this._presenceMap) this._presenceMap = new Map();
    const userId = auth.audience === "user" ? auth.user.userId : `admin:${auth.admin.username}`;
    const info = this._resolveSenderDisplayInfo(userId);
    const displayName = info.fullName || (
      auth.audience === "user"
        ? (auth.user.fullName || auth.user.publicUsername || "عضو MOK")
        : (auth.admin.displayTitle || auth.admin.username)
    );
    const role = auth.audience === "user" ? (auth.user.role || "USER") : (auth.admin.role || "Admin");
    this._presenceMap.set(userId, {
      userId,
      publicUsername: info.publicUsername || "",
      avatarUrl: info.avatarUrl || "",
      displayName,
      role,
      roomId: cleanRoom,
      lastSeenMs: now,
    });
    return this.getOnlinePresence({ token, roomId: cleanRoom });
  }

  getOnlinePresence({ token, roomId = "", includeInternalIds = false, canViewTeamForum = null } = {}) {
    let isMgmtViewer = Boolean(includeInternalIds);
    let viewerActorId = "";
    let resolvedAuth = null;
    if (token) {
      const auth = this.verifyToken(token);
      if (!auth.ok) return auth;
      resolvedAuth = auth;
      viewerActorId = auth.user ? auth.user.userId : `admin:${auth.admin.username}`;
      if (auth.audience === "admin" || (["Owner", "Admin"].includes(auth.user?.role) && auth.user?.phoneVerified)) {
        isMgmtViewer = true;
      }
    }
    const cleanRoom = this._canonicalRoomId(roomId);
    const allowTeamForum = typeof canViewTeamForum === "boolean"
      ? canViewTeamForum
      : Boolean(resolvedAuth && this._canAccessTeamForum(resolvedAuth));
    if (cleanRoom && isTeamForumRoom(cleanRoom) && !allowTeamForum) {
      return {
        ok: false,
        status: resolvedAuth ? 403 : 401,
        code: resolvedAuth ? "TEAM_FORUM_ONLY" : "AUTH_REQUIRED",
        message: resolvedAuth
          ? "مشاهده اعضای حاضر در تالار هم‌اندیشی و مدیریت MOK فقط برای اعضای مجاز امکان‌پذیر است."
          : "احراز هویت برای مشاهده این بخش الزامی است.",
      };
    }
    const now = this.nowFn();
    const ttlMs = 90_000;
    const users = [];
    if (this._presenceMap) {
      for (const [k, entry] of this._presenceMap.entries()) {
        if (now - entry.lastSeenMs > ttlMs) {
          this._presenceMap.delete(k);
        } else if (!cleanRoom || entry.roomId === cleanRoom) {
          if (isTeamForumRoom(entry.roomId) && !allowTeamForum) continue;
          const fresh = this._resolveSenderDisplayInfo(entry.userId);
          users.push({
            userId: isMgmtViewer || entry.userId === viewerActorId ? entry.userId : "",
            publicUsername: fresh.publicUsername || entry.publicUsername || "",
            avatarUrl: fresh.avatarUrl || entry.avatarUrl || "",
            displayName: fresh.fullName || entry.displayName,
            role: entry.role,
            roomId: entry.roomId,
            lastSeenMs: entry.lastSeenMs,
          });
        }
      }
    }
    return { ok: true, status: 200, data: { serverNowMs: now, users } };
  }

  toggleChatMessageReaction({ token, messageId, reactionKey }) {
    const auth = this.verifyToken(token);
    if (!auth.ok) return auth;
    const cleanMsgId = String(messageId || "").trim().slice(0, 128);
    const cleanKey = String(reactionKey || "").trim().toUpperCase().slice(0, 40);
    if (!cleanMsgId || !cleanKey) {
      return { ok: false, status: 400, code: "INVALID_REACTION", message: "شناسه پیام یا واکنش نامعتبر است." };
    }
    const targetMsg = (this.state.chatMessages || []).find((m) => m.id === cleanMsgId);
    if (targetMsg) {
      const access = this.canAccessChatRoom({ token, roomId: targetMsg.roomId });
      if (!access.ok) return access;
    }
    const actorId = auth.audience === "user" ? auth.user.userId : `admin:${auth.admin.username}`;
    const mod = this.state.portalConfig.mok_chat_moderation || { disabledRoomIds: [], bans: [], deletedMessageIds: [], messageReactions: {} };
    mod.messageReactions = mod.messageReactions || {};
    const perMsg = { ...(mod.messageReactions[cleanMsgId] || {}) };
    const list = Array.isArray(perMsg[cleanKey]) ? [...perMsg[cleanKey]] : [];
    const idx = list.indexOf(actorId);
    if (idx >= 0) list.splice(idx, 1);
    else list.push(actorId);
    perMsg[cleanKey] = list;
    mod.messageReactions[cleanMsgId] = perMsg;
    if (targetMsg) {
      targetMsg.reactions = perMsg;
    }
    this.state.portalConfig.mok_chat_moderation = mod;
    this._persist();
    if (targetMsg) {
      this._emitChatEvent({
        type: "REACTION_UPDATED",
        roomId: this._canonicalRoomId(targetMsg.roomId),
        messageId: cleanMsgId,
        reactions: perMsg,
      });
    }
    return { ok: true, status: 200, data: { messageId: cleanMsgId, reactions: perMsg } };
  }

  _hasChatModerationPermission(auth) {
    if (!auth || !auth.ok) return false;
    if (auth.admin?.isRevoked || auth.user?.isRevoked) return false;
    if (auth.audience === "admin") {
      if (auth.admin?.role === "Owner") return true;
      if (auth.admin?.role !== "Admin") return false;
      const perms = Array.isArray(auth.admin.permissions) ? auth.admin.permissions : [];
      return hasEffectivePermission(perms, "CHAT") || hasEffectivePermission(perms, "USERS");
    }
    if (auth.user?.role === "Owner" && Boolean(auth.user?.phoneVerified)) return true;
    if (auth.user?.role === "Admin" && Boolean(auth.user?.phoneVerified)) {
      const perms = Array.isArray(auth.user.permissions) ? auth.user.permissions : [];
      return perms.length === 0 || hasEffectivePermission(perms, "CHAT") || hasEffectivePermission(perms, "USERS");
    }
    return false;
  }

  adminSetChatRoomStatus({ token, roomId, active }) {
    const auth = this.requireActiveAdmin(token, { requiredRoles: ["Owner", "Admin"] });
    if (!auth.ok) return auth;
    if (!this._hasChatModerationPermission(auth)) {
      return { ok: false, status: 403, code: "INSUFFICIENT_PERMISSION", message: "مجوز مدیریت اتاق‌های گفتگو برای حساب شما فعال نیست." };
    }
    const cleanRoomId = String(roomId || "").trim().slice(0, 128);
    if (!cleanRoomId) return { ok: false, status: 400, code: "ROOM_REQUIRED", message: "شناسه اتاق الزامی است." };
    const mod = this.state.portalConfig.mok_chat_moderation || { disabledRoomIds: [], bans: [], deletedMessageIds: [], messageReactions: {} };
    const set = new Set(Array.isArray(mod.disabledRoomIds) ? mod.disabledRoomIds : []);
    if (active) set.delete(cleanRoomId);
    else set.add(cleanRoomId);
    mod.disabledRoomIds = Array.from(set);
    this.state.portalConfig.mok_chat_moderation = mod;
    const room = (this.state.chatRooms || []).find((r) => r.id === cleanRoomId);
    if (room) room.active = Boolean(active);
    this._recordAuditLog({
      actorUsername: auth.admin.username,
      actorRole: auth.admin.role,
      action: active ? "ENABLE_CHAT_ROOM" : "DISABLE_CHAT_ROOM",
      targetType: "chat_room",
      targetId: cleanRoomId,
      summary: `${active ? "فعال‌سازی" : "غیرفعال‌سازی"} اتاق گفتگو ${cleanRoomId}`,
    });
    this._persist();
    return { ok: true, status: 200, data: { roomId: cleanRoomId, active: Boolean(active), moderation: mod } };
  }

  adminDeleteChatMessage({ token, messageId }) {
    const auth = this.requireActiveAdmin(token, { requiredRoles: ["Owner", "Admin"] });
    if (!auth.ok) return auth;
    if (!this._hasChatModerationPermission(auth)) {
      return { ok: false, status: 403, code: "INSUFFICIENT_PERMISSION", message: "مجوز حذف پیام‌های دیگران برای حساب شما فعال نیست." };
    }
    const cleanMsgId = String(messageId || "").trim().slice(0, 128);
    if (!cleanMsgId) return { ok: false, status: 400, code: "MESSAGE_REQUIRED", message: "شناسه پیام الزامی است." };
    const targetMsg = (this.state.chatMessages || []).find((m) => m.id === cleanMsgId);
    const targetRoomId = targetMsg ? this._canonicalRoomId(targetMsg.roomId) : "";
    this.state.chatMessages = (this.state.chatMessages || []).filter((m) => m.id !== cleanMsgId);
    const mod = this.state.portalConfig.mok_chat_moderation || { disabledRoomIds: [], bans: [], deletedMessageIds: [], messageReactions: {} };
    const delSet = new Set(Array.isArray(mod.deletedMessageIds) ? mod.deletedMessageIds : []);
    delSet.add(cleanMsgId);
    mod.deletedMessageIds = Array.from(delSet);
    this.state.portalConfig.mok_chat_moderation = mod;
    this._recordAuditLog({
      actorUsername: auth.admin.username,
      actorRole: auth.admin.role,
      action: "DELETE_CHAT_MESSAGE",
      targetType: "chat_message",
      targetId: cleanMsgId,
      summary: `حذف پیام گفتگو ${cleanMsgId}`,
    });
    this._persist();
    if (targetRoomId) {
      this._emitChatEvent({
        type: "MESSAGE_DELETED",
        roomId: targetRoomId,
        messageId: cleanMsgId,
      });
    }
    return { ok: true, status: 200, data: { messageId: cleanMsgId, deleted: true, roomId: targetRoomId } };
  }

  adminUpsertChatBan({ token, roomId, userId, userName = "", banned = false, muted = false, reason = "" }) {
    const auth = this.requireActiveAdmin(token, { requiredRoles: ["Owner", "Admin"] });
    if (!auth.ok) return auth;
    if (!this._hasChatModerationPermission(auth)) {
      return { ok: false, status: 403, code: "INSUFFICIENT_PERMISSION", message: "مجوز مسدودسازی کاربران گفتگو برای حساب شما فعال نیست." };
    }
    const cleanRoomId = String(roomId || "").trim().slice(0, 128);
    const cleanUserId = String(userId || "").trim().slice(0, 128);
    if (!cleanRoomId || !cleanUserId) {
      return { ok: false, status: 400, code: "INVALID_BAN_TARGET", message: "شناسه اتاق و کاربر الزامی است." };
    }
    const mod = this.state.portalConfig.mok_chat_moderation || { disabledRoomIds: [], bans: [], deletedMessageIds: [], messageReactions: {} };
    const nextBans = (Array.isArray(mod.bans) ? mod.bans : []).filter(
      (b) => !(b.roomId === cleanRoomId && b.userId === cleanUserId)
    );
    if (banned || muted) {
      nextBans.push({
        roomId: cleanRoomId,
        userId: cleanUserId,
        userName: String(userName || "").slice(0, 120),
        banned: Boolean(banned),
        muted: Boolean(muted),
        reason: String(reason || "").slice(0, 240),
        updatedBy: auth.admin.username,
        updatedAtMs: this.nowFn(),
      });
    }
    mod.bans = nextBans;
    this.state.portalConfig.mok_chat_moderation = mod;
    this._recordAuditLog({
      actorUsername: auth.admin.username,
      actorRole: auth.admin.role,
      action: banned ? "BAN_CHAT_USER" : muted ? "MUTE_CHAT_USER" : "UNBAN_CHAT_USER",
      targetType: "chat_room",
      targetId: `${cleanRoomId}:${cleanUserId}`,
      summary: `${banned ? "مسدودسازی" : muted ? "محدودسازی پیام" : "رفع محدودیت"} کاربر ${userName || cleanUserId} در اتاق ${cleanRoomId}`,
    });
    this._persist();
    if (banned) {
      this._emitChatEvent({
        type: "ACCESS_REVOKED",
        roomId: cleanRoomId,
        targetActorId: cleanUserId,
        reason: "دسترسی شما به این اتاق گفتگو توسط مدیریت مسدود شد.",
      });
    }
    return { ok: true, status: 200, data: { moderation: mod } };
  }

  _teamForumHelperOptions() {
    return {
      normalizePhone,
      normalizeUsername: normalizePublicUsername,
      nowMs: this.nowFn(),
      isPrimaryOwnerUser: (u) => this._isPrimaryOwnerUserEntry(u),
      isPrimaryOwnerAdmin: (a) => this._isPrimaryOwnerAdminEntry(a),
    };
  }

  _readNormalizedTeamForumConfig({ includeRoomMemberIds = false } = {}) {
    return normalizeTeamForumAccessConfig(
      this.state.portalConfig?.mok_team_forum_access,
      this.state,
      { ...this._teamForumHelperOptions(), includeRoomMemberIds }
    );
  }

  _revokeTeamForumIdentities(identitySet, actorUsername = "system", reason = "") {
    if (!identitySet || identitySet.size === 0) return;
    const cfg = this.state.portalConfig?.mok_team_forum_access;
    if (!cfg || typeof cfg !== "object") return;
    const lowerSet = new Set(Array.from(identitySet).map((x) => String(x || "").trim().toLowerCase()).filter(Boolean));
    if (Array.isArray(cfg.authorizedUserIds)) {
      cfg.authorizedUserIds = cfg.authorizedUserIds.filter((id) => !identitySet.has(id) && !lowerSet.has(String(id || "").trim().toLowerCase()));
    }
    if (Array.isArray(cfg.members)) {
      const now = this.nowFn();
      for (const m of cfg.members) {
        if (!m || !m.userId) continue;
        const mKey = String(m.userId).trim().toLowerCase();
        if (lowerSet.has(mKey) && m.status !== "REVOKED") {
          const fromStatus = m.status;
          m.status = "REVOKED";
          m.revokedAtMs = now;
          m.revokedBy = actorUsername;
          m.updatedAtMs = now;
          m.updatedBy = actorUsername;
          if (reason) m.reason = String(reason).slice(0, 300);
          m.history = Array.isArray(m.history) ? m.history : [];
          m.history.push({ action: "REVOKE", atMs: now, by: actorUsername, fromStatus, toStatus: "REVOKED", note: String(reason || "account_revoked").slice(0, 200) });
        }
      }
    }
  }

  _collectTeamForumActorTargets(account) {
    const targets = new Set();
    if (!account) return targets;
    if (account.userId) targets.add(account.userId);
    if (account.adminKey) targets.add(account.adminKey);
    const accPhone = normalizePhone(account.phone || "");
    for (const adm of Object.values(this.state.admins || {})) {
      if (!adm || !adm.username) continue;
      const uname = String(adm.username).trim().toLowerCase();
      const linkedMatch = adm.linkedUserId && String(adm.linkedUserId).trim().toLowerCase() === account.userId.toLowerCase();
      const phoneMatch = accPhone && accPhone.length >= 10 && normalizePhone(adm.phone || "") === accPhone;
      const keyMatch = `admin:${uname}` === account.userId.toLowerCase();
      if (linkedMatch || phoneMatch || keyMatch) {
        targets.add(`admin:${uname}`);
        targets.add(uname);
      }
    }
    return targets;
  }

  _getTeamForumAuthorizedUserIds() {
    return this._readNormalizedTeamForumConfig().config.authorizedUserIds;
  }

  _canManageTeamForum(auth) {
    if (!auth || !auth.ok || auth.audience !== "admin" || !auth.admin) return false;
    if (auth.admin.isDeleted || auth.user?.isDeleted) return false;
    const isPrimary = auth.user
      ? this._isPrimaryOwnerUserEntry(auth.user)
      : this._isPrimaryOwnerAdminEntry(auth.admin);
    if (isPrimary) return !auth.admin.mustChangePassword;
    const acctStatus = normalizeAdminAccountStatus(auth.admin.accountStatus || auth.admin.membershipStatus, auth.admin.isRevoked);
    if (auth.admin.isRevoked || acctStatus === "SUSPENDED" || acctStatus === "INACTIVE") return false;
    if (auth.admin.mustChangePassword) return false;
    if (auth.admin.role === "Owner") return true;
    const perms = Array.isArray(auth.admin.permissions) ? auth.admin.permissions : [];
    return hasEffectivePermission(perms, TEAM_FORUM_PERMISSION_KEY);
  }

  _findTeamForumMemberForAuth(auth, members = []) {
    if (!auth || !auth.ok || !Array.isArray(members) || members.length === 0) return null;
    const keys = new Set();
    if (auth.user?.userId) keys.add(String(auth.user.userId).trim().toLowerCase());
    if (auth.user?.id) keys.add(String(auth.user.id).trim().toLowerCase());
    if (auth.admin?.username) {
      const uname = String(auth.admin.username).trim().toLowerCase();
      keys.add(`admin:${uname}`);
      // Also resolve linked canonical userId if admin login didn't attach auth.user
      const res = resolveCanonicalAccount(this.state, `admin:${uname}`, { ...this._teamForumHelperOptions(), includeDeleted: true });
      if (res.ok && res.account?.userId) keys.add(res.account.userId.toLowerCase());
    }
    if (keys.size === 0) return null;
    return members.find((m) => m?.userId && keys.has(String(m.userId).trim().toLowerCase())) || null;
  }

  _evaluateTeamForumAccess(auth) {
    if (!auth || !auth.ok) {
      return { canAccess: false, accessStatus: "NONE", reason: "احراز هویت الزامی است.", grantedAtMs: 0, updatedAtMs: 0 };
    }
    const isPrimary = Boolean(
      (auth.user && this._isPrimaryOwnerUserEntry(auth.user)) ||
      (auth.admin && this._isPrimaryOwnerAdminEntry(auth.admin))
    );
    if (isPrimary) {
      return { canAccess: true, accessStatus: "GRANTED", reason: "PRIMARY_OWNER", grantedAtMs: 0, updatedAtMs: 0 };
    }
    if (auth.admin) {
      const acctStatus = normalizeAdminAccountStatus(auth.admin.accountStatus || auth.admin.membershipStatus, auth.admin.isRevoked);
      if (auth.admin.isDeleted || auth.admin.isRevoked || auth.admin.active === false || acctStatus === "SUSPENDED" || acctStatus === "INACTIVE") {
        return { canAccess: false, accessStatus: "REVOKED", reason: "حساب مدیریتی غیرفعال یا لغو شده است.", grantedAtMs: 0, updatedAtMs: 0 };
      }
    }
    if (auth.user && (auth.user.isDeleted || auth.user.isRevoked || auth.user.active === false)) {
      return { canAccess: false, accessStatus: "REVOKED", reason: "حساب کاربری غیرفعال یا لغو شده است.", grantedAtMs: 0, updatedAtMs: 0 };
    }

    const { config } = this._readNormalizedTeamForumConfig();
    const member = this._findTeamForumMemberForAuth(auth, config.members);
    if (member) {
      if (member.status === "DISABLED") {
        return {
          canAccess: false,
          accessStatus: "DISABLED",
          reason: member.reason || "دسترسی شما به تالار هم‌اندیشی و مدیریت MOK موقتاً غیرفعال شده است.",
          grantedAtMs: member.grantedAtMs || 0,
          updatedAtMs: member.updatedAtMs || 0,
        };
      }
      if (member.status === "REVOKED") {
        return {
          canAccess: false,
          accessStatus: "REVOKED",
          reason: member.reason || "دسترسی شما به تالار هم‌اندیشی و مدیریت MOK لغو شده است.",
          grantedAtMs: member.grantedAtMs || 0,
          updatedAtMs: member.updatedAtMs || 0,
        };
      }
      if (member.status === "ACTIVE") {
        return {
          canAccess: true,
          accessStatus: "GRANTED",
          reason: "EXPLICIT_GRANT",
          grantedAtMs: member.grantedAtMs || 0,
          updatedAtMs: member.updatedAtMs || 0,
        };
      }
    }

    if (this._canManageTeamForum(auth)) {
      return { canAccess: true, accessStatus: "GRANTED", reason: "FORUM_MANAGER", grantedAtMs: 0, updatedAtMs: 0 };
    }

    const implicit = auth.audience === "admin"
      ? hasImplicitTeamForumRoleAccess({ accountType: "admin", role: auth.admin?.role, phoneVerified: true, isPrimaryOwner: false })
      : hasImplicitTeamForumRoleAccess({ accountType: "user", role: auth.user?.role, phoneVerified: Boolean(auth.user?.phoneVerified), isPrimaryOwner: false });

    if (implicit) {
      return { canAccess: true, accessStatus: "GRANTED", reason: "ROLE_ACCESS", grantedAtMs: 0, updatedAtMs: 0 };
    }

    return {
      canAccess: false,
      accessStatus: "NONE",
      reason: "ورود به تالار هم‌اندیشی و مدیریت MOK فقط برای اعضای مجاز مدیریت امکان‌پذیر است.",
      grantedAtMs: 0,
      updatedAtMs: 0,
    };
  }

  _canAccessTeamForum(auth) {
    return this._evaluateTeamForumAccess(auth).canAccess;
  }

  getTeamForumPublicInfo() {
    return {
      ok: true,
      status: 200,
      data: { ...TEAM_FORUM_PUBLIC_INFO, serverNowMs: this.nowFn() },
    };
  }

  getTeamForumAccess({ token }) {
    const auth = this.verifyToken(token);
    if (!auth.ok) return auth;
    const evaluation = this._evaluateTeamForumAccess(auth);
    const canManage = this._canManageTeamForum(auth);
    const opts = this._teamForumHelperOptions();
    const { config } = this._readNormalizedTeamForumConfig();
    const enrichedMembers = canManage
      ? config.members.map((m) => enrichTeamForumMemberRecord(m, this.state, opts)).filter(Boolean)
      : [];
    return {
      ok: true,
      status: 200,
      data: {
        ...TEAM_FORUM_PUBLIC_INFO,
        canAccess: evaluation.canAccess,
        canManage,
        accessStatus: evaluation.accessStatus,
        reason: evaluation.reason,
        grantedAtMs: evaluation.grantedAtMs,
        updatedAtMs: evaluation.updatedAtMs,
        authorizedUserIds: canManage ? config.authorizedUserIds : [],
        members: enrichedMembers,
        unresolvedLegacyCount: canManage ? config.unresolvedLegacyIds.length : 0,
        serverNowMs: this.nowFn(),
      },
    };
  }

  lookupTeamForumUsers({ token, query = "", limit = 15 }) {
    const auth = this.requireActiveAdmin(token, { requiredPermission: TEAM_FORUM_PERMISSION_KEY });
    if (!auth.ok) return auth;
    const cleanQuery = String(query || "").trim();
    if (cleanQuery.length < 2) {
      return {
        ok: false,
        status: 400,
        code: "QUERY_TOO_SHORT",
        message: "برای جست‌وجو حداقل ۲ کاراکتر (شماره موبایل، نام کاربری یا شناسه کاربری) وارد کنید.",
      };
    }
    const opts = this._teamForumHelperOptions();
    const { config } = this._readNormalizedTeamForumConfig();
    const users = lookupTeamForumCandidateUsers(this.state, cleanQuery, {
      ...opts,
      members: config.members,
      limit,
    });
    return {
      ok: true,
      status: 200,
      data: { query: cleanQuery, users, total: users.length },
    };
  }

  updateTeamForumAccess({
    token,
    userId = "",
    identifier = "",
    action = "",
    grant = true,
    reason = "",
    authorizedUserIds = null,
  }) {
    const auth = this.requireActiveAdmin(token, { requiredPermission: TEAM_FORUM_PERMISSION_KEY });
    if (!auth.ok) return auth;
    const now = this.nowFn();
    const opts = { ...this._teamForumHelperOptions(), nowMs: now };
    const { config } = this._readNormalizedTeamForumConfig();
    const previousActiveIds = new Set(config.authorizedUserIds);

    const rawId = String(userId || identifier || "").trim().slice(0, 160);
    if (Array.isArray(authorizedUserIds) && !rawId) {
      const requestedRaw = Array.from(new Set(authorizedUserIds.map((x) => String(x || "").trim()).filter(Boolean)));
      const resolvedAccounts = [];
      for (const entry of requestedRaw) {
        const res = resolveCanonicalAccount(this.state, entry, { ...opts, includeDeleted: false });
        if (!res.ok) {
          return {
            ok: false,
            status: res.reason === "AMBIGUOUS" ? 409 : 404,
            code: res.reason === "AMBIGUOUS" ? "AMBIGUOUS_USER" : "USER_NOT_FOUND",
            message: `کاربر واقعی برای شناسه «${entry}» یافت نشد.`,
          };
        }
        if (!resolvedAccounts.some((a) => a.userId === res.account.userId)) {
          resolvedAccounts.push(res.account);
        }
      }
      let nextMembers = [...config.members];
      const nextActiveSet = new Set();
      const addedAccounts = [];
      const removedAccounts = [];
      for (const acc of resolvedAccounts) {
        nextActiveSet.add(acc.userId);
        if (!previousActiveIds.has(acc.userId)) {
          const applied = applyTeamForumMemberAction({
            members: nextMembers,
            account: acc,
            action: "GRANT",
            actorUsername: auth.admin.username,
            reason,
            nowMs: now,
          });
          if (!applied.ok) return applied;
          nextMembers = applied.members;
          addedAccounts.push(acc);
        }
      }
      for (const prevId of previousActiveIds) {
        if (!nextActiveSet.has(prevId)) {
          const res = resolveCanonicalAccount(this.state, prevId, { ...opts, includeDeleted: true });
          const acc = res.ok
            ? res.account
            : { userId: prevId, accountType: prevId.startsWith("admin:") ? "admin" : "user", fullName: "", username: "", phone: "", isPrimaryOwner: false };
          const applied = applyTeamForumMemberAction({
            members: nextMembers,
            account: acc,
            action: "REVOKE",
            actorUsername: auth.admin.username,
            reason,
            nowMs: now,
          });
          if (!applied.ok) return applied;
          nextMembers = applied.members;
          removedAccounts.push(acc);
        }
      }
      const nextIds = nextMembers.filter((m) => m.status === "ACTIVE").map((m) => m.userId);
      this.state.portalConfig.mok_team_forum_access = {
        ...config,
        schemaVersion: 2,
        authorizedUserIds: nextIds,
        members: nextMembers,
        updatedBy: auth.admin.username,
        updatedAtMs: now,
      };
      this._recordAuditLog({
        actorUsername: auth.admin.username,
        actorRole: auth.admin.role,
        action: "UPDATE_TEAM_FORUM_ACCESS",
        targetType: "team_forum",
        targetId: TEAM_FORUM_ROOM_ID,
        summary: `به‌روزرسانی فهرست اعضای مجاز تالار هم‌اندیشی (${nextIds.length} نفر فعال)`,
        metadata: { addedCount: addedAccounts.length, removedCount: removedAccounts.length },
      });
      this._persist();
      for (const acc of removedAccounts) {
        for (const targetActorId of this._collectTeamForumActorTargets(acc)) {
          this._emitChatEvent({
            type: "ACCESS_REVOKED",
            roomId: TEAM_FORUM_ROOM_ID,
            targetActorId,
            status: "REVOKED",
            reason: "دسترسی شما به تالار هم‌اندیشی و مدیریت MOK لغو شد.",
          });
        }
      }
      for (const acc of addedAccounts) {
        for (const targetActorId of this._collectTeamForumActorTargets(acc)) {
          this._emitChatEvent({
            type: "TEAM_FORUM_ACCESS_UPDATED",
            roomId: TEAM_FORUM_ROOM_ID,
            targetActorId,
            canAccess: true,
            accessStatus: "GRANTED",
            reason: "دسترسی شما به تالار هم‌اندیشی و مدیریت MOK فعال شد.",
          });
        }
      }
      return {
        ok: true,
        status: 200,
        data: {
          roomId: TEAM_FORUM_ROOM_ID,
          authorizedUserIds: nextIds,
          members: nextMembers.map((m) => enrichTeamForumMemberRecord(m, this.state, opts)).filter(Boolean),
        },
      };
    }

    if (!rawId) {
      return { ok: false, status: 400, code: "USER_ID_REQUIRED", message: "شناسه، نام کاربری یا شماره موبایل کاربر الزامی است." };
    }

    const cleanAction = String(action || "").trim().toUpperCase();
    const resolvedAction = cleanAction
      ? (cleanAction === "REENABLE" ? "ENABLE" : cleanAction)
      : (grant ? "GRANT" : "REVOKE");
    const isRemovalAction = resolvedAction === "DISABLE" || resolvedAction === "REVOKE";

    const lookup = resolveCanonicalAccount(this.state, rawId, { ...opts, includeDeleted: isRemovalAction });
    let targetAccount = null;
    if (lookup.ok) {
      targetAccount = lookup.account;
    } else if (lookup.reason === "AMBIGUOUS") {
      return {
        ok: false,
        status: 409,
        code: "AMBIGUOUS_USER",
        message: "بیش از یک حساب با این مشخصات یافت شد. لطفاً از طریق جست‌وجو حساب دقیق را انتخاب کنید.",
      };
    } else if (isRemovalAction) {
      const existingMember = config.members.find(
        (m) => m.userId.toLowerCase() === rawId.toLowerCase() || (m.legacyRawId && m.legacyRawId.toLowerCase() === rawId.toLowerCase())
      );
      if (existingMember) {
        targetAccount = {
          userId: existingMember.userId,
          accountType: existingMember.accountType || "user",
          fullName: existingMember.fullName || "",
          username: existingMember.username || "",
          phone: existingMember.phone || "",
          isPrimaryOwner: false,
          isDeleted: false,
          isRevoked: false,
        };
      }
    }

    if (!targetAccount) {
      return {
        ok: false,
        status: 404,
        code: "USER_NOT_FOUND",
        message: "کاربر واقعی با این مشخصات در سیستم یافت نشد. لطفاً ابتدا کاربر را جست‌وجو و انتخاب کنید.",
      };
    }

    const applied = applyTeamForumMemberAction({
      members: config.members,
      account: targetAccount,
      action: resolvedAction,
      actorUsername: auth.admin.username,
      reason,
      nowMs: now,
    });
    if (!applied.ok) return applied;

    this.state.portalConfig.mok_team_forum_access = {
      ...config,
      schemaVersion: 2,
      authorizedUserIds: applied.authorizedUserIds,
      members: applied.members,
      updatedBy: auth.admin.username,
      updatedAtMs: now,
    };

    const actionLabels = {
      GRANT: "اعطای",
      ENABLE: "فعال‌سازی مجدد",
      DISABLE: "غیرفعال‌سازی موقت",
      REVOKE: "لغو",
    };
    this._recordAuditLog({
      actorUsername: auth.admin.username,
      actorRole: auth.admin.role,
      action: applied.auditAction,
      targetType: "team_forum",
      targetId: targetAccount.userId,
      summary: `${actionLabels[applied.action] || "تغییر"} دسترسی تالار هم‌اندیشی و مدیریت MOK برای ${targetAccount.fullName || targetAccount.userId} (${targetAccount.userId})`,
      metadata: {
        roomId: TEAM_FORUM_ROOM_ID,
        action: applied.action,
        fromStatus: applied.fromStatus,
        toStatus: applied.toStatus,
        accountType: targetAccount.accountType,
        ...(reason ? { reason: String(reason).trim().slice(0, 200) } : {}),
      },
    });
    this._persist();

    const actorTargets = this._collectTeamForumActorTargets(targetAccount);
    if (applied.toStatus === "DISABLED" || applied.toStatus === "REVOKED") {
      if (this._presenceMap) {
        for (const t of actorTargets) {
          const p = this._presenceMap.get(t);
          if (p && isTeamForumRoom(p.roomId)) this._presenceMap.delete(t);
        }
      }
      const revokeMsg = applied.toStatus === "DISABLED"
        ? "دسترسی شما به تالار هم‌اندیشی و مدیریت MOK موقتاً غیرفعال شد."
        : "دسترسی شما به تالار هم‌اندیشی و مدیریت MOK لغو شد.";
      for (const targetActorId of actorTargets) {
        this._emitChatEvent({
          type: "ACCESS_REVOKED",
          roomId: TEAM_FORUM_ROOM_ID,
          targetActorId,
          status: applied.toStatus,
          reason: revokeMsg,
        });
      }
    } else if (applied.toStatus === "ACTIVE") {
      for (const targetActorId of actorTargets) {
        this._emitChatEvent({
          type: "TEAM_FORUM_ACCESS_UPDATED",
          roomId: TEAM_FORUM_ROOM_ID,
          targetActorId,
          canAccess: true,
          accessStatus: "GRANTED",
          reason: "دسترسی شما به تالار هم‌اندیشی و مدیریت MOK فعال شد.",
        });
      }
    }

    return {
      ok: true,
      status: 200,
      data: {
        roomId: TEAM_FORUM_ROOM_ID,
        action: applied.action,
        member: enrichTeamForumMemberRecord(applied.member, this.state, opts),
        authorizedUserIds: applied.authorizedUserIds,
        members: applied.members.map((m) => enrichTeamForumMemberRecord(m, this.state, opts)).filter(Boolean),
      },
    };
  }

  migrateTeamForumAccess({ dryRun = true, includeRoomMemberIds = true } = {}) {
    const rawBefore = this.state.portalConfig?.mok_team_forum_access || {};
    const beforeSummary = {
      schemaVersion: Number(rawBefore.schemaVersion) || 1,
      authorizedUserIdsCount: Array.isArray(rawBefore.authorizedUserIds) ? rawBefore.authorizedUserIds.length : 0,
      membersCount: Array.isArray(rawBefore.members) ? rawBefore.members.length : 0,
      unresolvedLegacyCount: Array.isArray(rawBefore.unresolvedLegacyIds) ? rawBefore.unresolvedLegacyIds.length : 0,
    };
    const { config, report } = this._readNormalizedTeamForumConfig({ includeRoomMemberIds });
    const afterSummary = {
      schemaVersion: config.schemaVersion,
      authorizedUserIdsCount: config.authorizedUserIds.length,
      membersCount: config.members.length,
      unresolvedLegacyCount: config.unresolvedLegacyIds.length,
    };
    const changed = JSON.stringify(rawBefore) !== JSON.stringify(config);
    if (!dryRun && changed) {
      this.state.portalConfig = this.state.portalConfig || {};
      this.state.portalConfig.mok_team_forum_access = config;
      this._recordAuditLog({
        actorUsername: "system_migration",
        actorRole: "Owner",
        action: "MIGRATE_TEAM_FORUM_ACCESS",
        targetType: "team_forum",
        targetId: TEAM_FORUM_ROOM_ID,
        summary: `مهاجرت ایمن دسترسی‌های تالار هم‌اندیشی (${afterSummary.authorizedUserIdsCount} فعال، ${afterSummary.unresolvedLegacyCount} نیازمند بررسی)`,
        metadata: {
          remappedCount: report.remappedToCanonical.length,
          revokedOrDeletedCount: report.revokedOrDeletedAccounts.length,
          ambiguousCount: report.ambiguous.length,
          unresolvedCount: report.unresolved.length,
        },
      });
      this._persist();
    }
    return {
      ok: true,
      dryRun: Boolean(dryRun),
      changed,
      beforeSummary,
      afterSummary,
      report,
    };
  }

  _resolveRoomSectionRequirement(cleanRoomId, room = null) {
    const roomType = String(room?.roomType || "").trim().toUpperCase();
    if (roomType === "HOUSE" || roomType === "CLUB") {
      return { sectionType: roomType, scopeKey: room?.scopeKey || cleanRoomId, roomId: cleanRoomId };
    }
    if (cleanRoomId.startsWith("room_club_")) {
      return { sectionType: "CLUB", scopeKey: cleanRoomId.replace(/^room_/, ""), roomId: cleanRoomId };
    }
    if (cleanRoomId.startsWith("room_house_")) {
      return { sectionType: "HOUSE", scopeKey: cleanRoomId.replace(/^room_/, ""), roomId: cleanRoomId };
    }
    if (cleanRoomId.startsWith("room_org_")) {
      return { sectionType: "ORGANIZATION", scopeKey: `org_${cleanRoomId.slice("room_org_".length)}`, roomId: cleanRoomId };
    }
    if (cleanRoomId.startsWith("room_community_")) {
      return { sectionType: "ORGANIZATION", scopeKey: cleanRoomId.slice("room_community_".length), roomId: cleanRoomId };
    }
    return null;
  }

  _expireTimedOutMemberships({ persist = true } = {}) {
    const nowMs = this.nowFn();
    let changed = false;
    const newlyExpired = [];

    for (const sm of this.state.sectionMemberships || []) {
      const res = evaluateSectionMembershipExpiry(sm, nowMs);
      if (res.expiredNow) {
        changed = true;
        newlyExpired.push({
          membershipId: sm.id,
          userId: sm.userId,
          sectionType: sm.sectionType,
          sectionId: sm.sectionId,
          endMs: res.endMs,
        });
        this._syncSectionToLegacySpaces(sm, "system_expiry");
        this.state.sectionMembershipAuditLogs = this.state.sectionMembershipAuditLogs || [];
        this.state.sectionMembershipAuditLogs.push(
          buildSectionAuditEntry({
            membershipId: sm.id,
            userId: sm.userId,
            sectionType: sm.sectionType,
            sectionId: sm.sectionId,
            actorUsername: "system_expiry",
            actorRole: "SYSTEM",
            action: "EXPIRE",
            previousStatus: "ACTIVE",
            newStatus: "EXPIRED",
            note: "انقضای خودکار پس از پایان اعتبار ۳۰ روزه",
            nowIso: new Date(nowMs).toISOString(),
          })
        );
      }
    }

    for (const om of this.state.orgMemberships || []) {
      const curSt = String(om?.status || "").toUpperCase();
      const endMs = Number(om?.endAtMs || parseValidityEpochMs(om?.endAt || "")) || 0;
      if ((curSt === "APPROVED" || curSt === "ACTIVE") && endMs > 0 && nowMs >= endMs) {
        om.status = "EXPIRED";
        om.expiredAt = om.expiredAt || new Date(endMs).toISOString();
        om.updatedAt = new Date(nowMs).toISOString();
        changed = true;
      }
    }

    const spaceItems = this.state.portalConfig?.mok_space_memberships?.items;
    if (Array.isArray(spaceItems)) {
      for (const sp of spaceItems) {
        const curSt = String(sp?.status || "").toUpperCase();
        const endMs = Number(sp?.expiresAtEpochMs || 0);
        if ((curSt === "ACTIVE" || curSt === "APPROVED") && endMs > 0 && nowMs >= endMs) {
          sp.status = "EXPIRED";
          sp.updatedBy = "system_expiry";
          sp.updatedAtEpochMs = nowMs;
          changed = true;
        }
      }
    }

    const sweep = runMembershipLifecycleSweep(this.state, {
      nowMs,
      pushNotification: (notif) => {
        try { this._dispatchMobilePushNotification(notif); } catch { /* ignore push error */ }
      },
    });
    if (sweep.changed) {
      changed = true;
    }

    const btmoSweep = runBtmoLifecycleSweep(this.state, {
      nowMs,
      pushNotification: (notif) => {
        try { this._dispatchMobilePushNotification(notif); } catch { /* ignore push error */ }
      },
    });
    if (btmoSweep.changed) {
      changed = true;
    }

    if (changed && persist) {
      this._persist();
    }
    return {
      changed,
      newlyExpired,
      unifiedExpired: sweep.newlyExpired,
      warningsSent: sweep.warningsSent,
      btmoExpired: btmoSweep.newlyExpired,
      btmoWarningsSent: btmoSweep.expiringWarnings,
    };
  }

  _hasActiveHouseOrClubAccess(auth, sectionReq) {
    if (!auth || !auth.ok || !sectionReq) return false;
    if (auth.audience === "admin") return true;
    const user = auth.user;
    if (!user) return false;
    if (["Owner", "Admin"].includes(user.role) && Boolean(user.phoneVerified)) return true;

    this._expireTimedOutMemberships();
    const nowMs = this.nowFn();

    // Server-side BTMO gate for all Clubs and Music Houses (revokes access immediately if suspended/unapproved while preserving records)
    if (isBtmoGatedCommunitySpace(sectionReq.sectionType)) {
      const btmoCheck = evaluateSpaceBtmoAccess(this.state, user, sectionReq.sectionType, sectionReq.scopeKey, {
        nowMs,
        context: "CHAT",
        isAdminActor: false,
      });
      if (!btmoCheck.ok) {
        return false;
      }
    }

    const memberships = Array.isArray(this.state.portalConfig?.mok_space_memberships?.items)
      ? this.state.portalConfig.mok_space_memberships.items
      : [];
    const sectionMemberships = Array.isArray(this.state.sectionMemberships)
      ? this.state.sectionMemberships
      : [];
    const norm = (val) => String(val || "").trim().replace(/^(room_|venue_)+/, "");
    const candidates = new Set(
      [
        sectionReq.scopeKey,
        norm(sectionReq.scopeKey),
        `venue_${norm(sectionReq.scopeKey)}`,
        sectionReq.roomId,
        norm(sectionReq.roomId),
        `venue_${norm(sectionReq.roomId)}`,
      ].filter(Boolean)
    );
    const hasLegacyActive = memberships.some((m) => {
      if (String(m?.targetType || "").toUpperCase() !== sectionReq.sectionType) return false;
      const mTarget = String(m?.targetId || "").trim();
      if (!candidates.has(mTarget) && !candidates.has(norm(mTarget))) return false;
      const userMatch = m.userId === user.userId || (user.phone && m.phone === user.phone);
      if (!userMatch) return false;
      const st = String(m?.status || "").toUpperCase();
      if (st !== "ACTIVE" && st !== "APPROVED") return false;
      const exp = Number(m?.expiresAtEpochMs || 0);
      return exp <= 0 || nowMs < exp;
    });
    const hasSectionActive = sectionMemberships.some((sm) => {
      if (String(sm?.sectionType || "").toUpperCase() !== sectionReq.sectionType) return false;
      const smTarget = String(sm?.sectionId || "").trim();
      if (!candidates.has(smTarget) && !candidates.has(norm(smTarget))) return false;
      const userMatch = sm.userId === user.userId || (user.phone && sm.userPhone === user.phone);
      if (!userMatch) return false;
      if (String(sm?.status || "").toUpperCase() !== "ACTIVE") return false;
      const exp = Number(sm?.endAtMs || sm?.expiresAtEpochMs || parseValidityEpochMs(sm?.endAt || "")) || 0;
      return exp <= 0 || nowMs < exp;
    });
    const hasOrgActive = sectionReq.sectionType === "ORGANIZATION"
      ? (this.state.orgMemberships || []).some((om) => {
          if (!om || om.userId !== user.userId) return false;
          const oTarget = String(om.organizationId || "").trim();
          const canonReq = canonicalStructureId("ORGANIZATION", sectionReq.scopeKey);
          if (!candidates.has(oTarget) && canonicalStructureId("ORGANIZATION", oTarget) !== canonReq) return false;
          const st = String(om.status || "").toUpperCase();
          if (st !== "APPROVED" && st !== "ACTIVE") return false;
          const exp = Number(om.endAtMs || parseValidityEpochMs(om.endAt || "")) || 0;
          return exp <= 0 || nowMs < exp;
        })
      : false;
    return hasLegacyActive || hasSectionActive || hasOrgActive;
  }

  canAccessChatRoom({ token, roomId }) {
    const auth = this.verifyToken(token);
    if (!auth.ok) return auth;
    const cleanRoomId = this._canonicalRoomId(roomId);
    if (!cleanRoomId) {
      return { ok: false, status: 400, code: "ROOM_REQUIRED", message: "شناسه اتاق گفتگو الزامی است." };
    }
    const actorId = auth.audience === "user" ? auth.user.userId : `admin:${auth.admin.username}`;
    const isMgmtActor = auth.audience === "admin" || (["Owner", "Admin"].includes(auth.user?.role) && auth.user?.phoneVerified);
    const room = (this.state.chatRooms || []).find((r) => r.id === cleanRoomId);
    const roomType = String(room?.roomType || "").toUpperCase();
    if (cleanRoomId === "room_mok_team_forum" || roomType === "TEAM_FORUM" || roomType === "MANAGEMENT") {
      if (!this._canAccessTeamForum(auth)) {
        return {
          ok: false,
          status: 403,
          code: "TEAM_FORUM_ONLY",
          message: "تالار هم‌اندیشی و مدیریت MOK منحصراً ویژه مالک و اعضای مجاز تیم مدیریت است.",
        };
      }
      return { ok: true, status: 200, data: { roomId: cleanRoomId, isPrivate: true, actorId } };
    }
    if (room && (roomType === "GROUP" || roomType === "DIRECT")) {
      const isMember = isMgmtActor || room.createdBy === actorId || (Array.isArray(room.memberIds) && room.memberIds.includes(actorId));
      if (!isMember) {
        return { ok: false, status: 403, code: "ROOM_ACCESS_DENIED", message: "شما عضو این گفتگوی خصوصی نیستید." };
      }
      return { ok: true, status: 200, data: { roomId: cleanRoomId, isPrivate: true, actorId } };
    }
    const spaceRoomCtx = socialSpaces.getSocialSpaceRoleForRoom(this, auth, cleanRoomId);
    if (spaceRoomCtx?.malformed) {
      return { ok: false, status: 403, code: "FORBIDDEN", message: "دسترسی به این اتاق گفتگو مجاز نیست." };
    }
    if (spaceRoomCtx?.isManagerRoom) {
      if (!spaceRoomCtx.permissions.canAccessManagerChat) {
        return {
          ok: false,
          status: 403,
          code: "MANAGER_CHAT_ONLY",
          message: "گفتگوی مدیران منحصراً ویژه مدیر اصلی، مدیر مجموعه و مدیران گفتگوی این مجموعه است.",
        };
      }
      return { ok: true, status: 200, data: { roomId: cleanRoomId, isPrivate: true, actorId, permissions: spaceRoomCtx.permissions } };
    }
    if (spaceRoomCtx && spaceRoomCtx.blockInfo && spaceRoomCtx.role !== COMMUNITY_ROLES.MAIN_ADMIN) {
      return {
        ok: false,
        status: 403,
        code: "USER_BLOCKED",
        message: spaceRoomCtx.blockInfo.reason || "دسترسی شما در این مجموعه مسدود شده است.",
      };
    }
    const sectionReq = this._resolveRoomSectionRequirement(cleanRoomId, room);
    const isPublicClubRoom = Boolean(
      sectionReq &&
      sectionReq.sectionType === "CLUB" &&
      String(sectionReq.scopeKey || "").trim().toLowerCase() === "club_public"
    );
    if (sectionReq && auth.audience !== "admin") {
      const isMgmtUser = ["Owner", "Admin"].includes(auth.user?.role) && Boolean(auth.user?.phoneVerified);
      if (isBtmoGatedCommunitySpace(sectionReq.sectionType)) {
        const btmoCheck = evaluateSpaceBtmoAccess(this.state, auth.user, sectionReq.sectionType, sectionReq.scopeKey, {
          nowMs: this.nowFn(),
          context: "CHAT",
          isAdminActor: isMgmtUser,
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
      if (!isPublicClubRoom) {
        const hasSpaceStaff = Boolean(spaceRoomCtx && spaceRoomCtx.permissions.canReadPublicChat);
        if (!hasSpaceStaff && !this._hasActiveHouseOrClubAccess(auth, sectionReq)) {
          return {
            ok: false,
            status: 403,
            code: "MEMBERSHIP_REQUIRED",
            message: sectionReq.sectionType === "HOUSE"
              ? "ورود به گفتگوی خانه ساز نیازمند تأیید درخواست عضویت است."
              : sectionReq.sectionType === "ORGANIZATION"
                ? "ورود به گفتگوی این مجموعه نیازمند تأیید درخواست عضویت است."
                : "ورود به گفتگوی کلوب نیازمند تأیید درخواست عضویت است.",
          };
        }
        return { ok: true, status: 200, data: { roomId: cleanRoomId, isPrivate: true, actorId } };
      }
    }
    return { ok: true, status: 200, data: { roomId: cleanRoomId, isPrivate: Boolean(sectionReq), actorId } };
  }

  listChatMessages({ token, roomId, limit = 30, beforeId = "", query = "", messageType = "" }) {
    const auth = this.verifyToken(token);
    if (!auth.ok) return auth;
    const cleanRoomId = this._canonicalRoomId(roomId);
    if (!cleanRoomId) {
      return { ok: false, status: 400, code: "ROOM_REQUIRED", message: "شناسه اتاق گفتگو الزامی است." };
    }
    const actorId = auth.audience === "user" ? auth.user.userId : `admin:${auth.admin.username}`;
    const isMgmtActor = auth.audience === "admin" || (["Owner", "Admin"].includes(auth.user?.role) && auth.user?.phoneVerified);
    const room = (this.state.chatRooms || []).find((r) => r.id === cleanRoomId);
    if ((cleanRoomId === "room_mok_team_forum" || room?.roomType === "TEAM_FORUM" || room?.roomType === "MANAGEMENT") && !this._canAccessTeamForum(auth)) {
      return {
        ok: false,
        status: 403,
        code: "TEAM_FORUM_ONLY",
        message: "تالار هم‌اندیشی و مدیریت MOK منحصراً ویژه مالک و اعضای مجاز تیم مدیریت است.",
      };
    }
    if (room && (room.roomType === "GROUP" || room.roomType === "DIRECT") && !isMgmtActor) {
      const isMember = room.createdBy === actorId || (Array.isArray(room.memberIds) && room.memberIds.includes(actorId));
      if (!isMember) {
        return { ok: false, status: 403, code: "ROOM_ACCESS_DENIED", message: "شما عضو این گفتگوی خصوصی نیستید." };
      }
    }
    const spaceRoomCtx = socialSpaces.getSocialSpaceRoleForRoom(this, auth, cleanRoomId);
    if (spaceRoomCtx?.malformed) {
      return { ok: false, status: 403, code: "FORBIDDEN", message: "دسترسی به این اتاق گفتگو مجاز نیست." };
    }
    if (spaceRoomCtx?.isManagerRoom && !spaceRoomCtx.permissions.canAccessManagerChat) {
      return {
        ok: false,
        status: 403,
        code: "MANAGER_CHAT_ONLY",
        message: "گفتگوی مدیران منحصراً ویژه مدیر اصلی، مدیر مجموعه و مدیران گفتگوی این مجموعه است.",
      };
    }
    if (spaceRoomCtx && spaceRoomCtx.blockInfo && spaceRoomCtx.role !== COMMUNITY_ROLES.MAIN_ADMIN) {
      return {
        ok: false,
        status: 403,
        code: "USER_BLOCKED",
        message: spaceRoomCtx.blockInfo.reason || "دسترسی شما در این مجموعه مسدود شده است.",
      };
    }
    const sectionReq = this._resolveRoomSectionRequirement(cleanRoomId, room);
    if (sectionReq && auth.audience !== "admin") {
      const isMgmtUser = ["Owner", "Admin"].includes(auth.user?.role) && Boolean(auth.user?.phoneVerified);
      if (isBtmoGatedCommunitySpace(sectionReq.sectionType)) {
        const btmoCheck = evaluateSpaceBtmoAccess(this.state, auth.user, sectionReq.sectionType, sectionReq.scopeKey, {
          nowMs: this.nowFn(),
          context: "CHAT",
          isAdminActor: isMgmtUser,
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
      const hasSpaceStaff = Boolean(spaceRoomCtx && spaceRoomCtx.permissions.canReadPublicChat);
      if (!hasSpaceStaff && !this._hasActiveHouseOrClubAccess(auth, sectionReq)) {
        return {
          ok: false,
          status: 403,
          code: "MEMBERSHIP_REQUIRED",
          message: sectionReq.sectionType === "HOUSE"
            ? "ورود به گفتگوی خانه ساز نیازمند تأیید درخواست عضویت است."
            : sectionReq.sectionType === "ORGANIZATION"
              ? "ورود به گفتگوی این مجموعه نیازمند تأیید درخواست عضویت است."
              : "ورود به گفتگوی کلوب نیازمند تأیید درخواست عضویت است.",
        };
      }
    }
    const mod = this.state.portalConfig?.mok_chat_moderation || {};
    const deletedSet = new Set(Array.isArray(mod.deletedMessageIds) ? mod.deletedMessageIds : []);
    const cleanQuery = String(query || "").trim().toLowerCase().slice(0, 120);
    const cleanType = String(messageType || "").trim().toUpperCase();
    const allRoomMsgs = (this.state.chatMessages || []).filter((m) => {
      if (this._canonicalRoomId(m.roomId) !== cleanRoomId || deletedSet.has(m.id)) return false;
      if (cleanType && String(m.messageType || m.mediaType || "TEXT").toUpperCase() !== cleanType) return false;
      if (cleanQuery) {
        const hay = `${m.text || ""} ${m.senderName || ""} ${m.attachmentName || ""}`.toLowerCase();
        if (!hay.includes(cleanQuery)) return false;
      }
      return true;
    });
    const safeLimit = Math.max(1, Math.min(100, Number(limit) || 30));
    let endIdx = allRoomMsgs.length;
    const cleanBeforeId = String(beforeId || "").trim();
    if (cleanBeforeId) {
      const foundIdx = allRoomMsgs.findIndex((m) => m.id === cleanBeforeId);
      if (foundIdx >= 0) endIdx = foundIdx;
    }
    const startIdx = Math.max(0, endIdx - safeLimit);
    const page = allRoomMsgs
      .slice(startIdx, endIdx)
      .map((m) => this._formatChatMessageForViewer(m, { viewerActorId: actorId, isMgmtViewer: isMgmtActor }));
    const pinnedMessageIds = spaceRoomCtx && !spaceRoomCtx.malformed
      ? (this.state.socialSpaces?.[spaceRoomCtx.spaceKey]?.pinnedByRoom?.[cleanRoomId] || [])
      : (mod.pinnedByRoom?.[cleanRoomId] ? [mod.pinnedByRoom[cleanRoomId]] : []);
    return {
      ok: true,
      status: 200,
      data: {
        roomId: cleanRoomId,
        messages: page,
        hasMore: startIdx > 0,
        nextBeforeId: page.length > 0 ? page[0].id : "",
        pinnedMessageIds,
      },
    };
  }

  getAdminChatOversight({ token }) {
    const auth = this.requireActiveAdmin(token);
    if (!auth.ok) return auth;
    const canAccessForum = this._canAccessTeamForum(auth);
    const canManageForum = this._canManageTeamForum(auth);
    const presence = this.getOnlinePresence({ includeInternalIds: true, canViewTeamForum: canAccessForum });
    const opts = this._teamForumHelperOptions();
    const { config } = this._readNormalizedTeamForumConfig();
    const rooms = (this.state.chatRooms || []).filter((r) => canAccessForum || !isTeamForumRoom(r?.id, r));
    const reports = (this.state.chatReports || []).filter((rep) => canAccessForum || !isTeamForumRoom(rep?.roomId));
    return {
      ok: true,
      status: 200,
      data: {
        rooms,
        messagesCount: (this.state.chatMessages || []).filter((m) => canAccessForum || !isTeamForumRoom(m?.roomId)).length,
        reports,
        moderation: this.state.portalConfig?.mok_chat_moderation || { disabledRoomIds: [], bans: [], deletedMessageIds: [], messageReactions: {} },
        onlineUsers: presence.data?.users || [],
        canManageTeamForum: canManageForum,
        teamForumAuthorizedUserIds: canManageForum ? config.authorizedUserIds : [],
        teamForumMembers: canManageForum
          ? config.members.map((m) => enrichTeamForumMemberRecord(m, this.state, opts)).filter(Boolean)
          : [],
        auditLogs: (this.state.auditLogs || []).slice(-100),
      },
    };
  }

  // --- SECTION 2: PASSWORDLESS IDENTITY-BASED ACCOUNT RECOVERY ---

  async verifyIdentityRecovery({
    phone,
    fullName = "",
    newPassword = "",
    confirmPassword = "",
    stepUpFullName = "",
    deviceHint = "",
    clientIp = "unknown",
  }) {
    const adapter = {
      getAttemptState: async (key) => {
        const rec = this.state.recoveryAttempts?.[key];
        return rec ? { ...rec } : { failedCount: 0, suspiciousScore: 0, lockedUntilMs: 0, lastAttemptMs: 0 };
      },
      saveAttemptState: async (key, state) => {
        this.state.recoveryAttempts = this.state.recoveryAttempts || {};
        this.state.recoveryAttempts[key] = { ...state };
        this._persist();
      },
      clearAttemptState: async (key) => {
        if (this.state.recoveryAttempts && key in this.state.recoveryAttempts) {
          delete this.state.recoveryAttempts[key];
          this._persist();
        }
      },
      findUserByPhone: async (normalizedPhone) => this.state.users[normalizedPhone] || null,
      isUserRevoked: (user) => Boolean(user.isRevoked),
      getUserId: (user) => user.userId,
      getUserFullName: (user) => user.fullName || "",
      getUserFirstName: (user) => user.firstName || "",
      getUserLastName: (user) => user.lastName || "",
      updateRecoveredPassword: async (user, passwordHash) => {
        user.passwordHash = passwordHash;
        user.updatedAt = new Date(this.nowFn()).toISOString();
        this._persist();
        return user;
      },
      buildRestoredSessionBundle: async (user) => {
        const effectiveRole = (["Owner", "Admin"].includes(user.role) && !user.phoneVerified)
          ? "USER"
          : (user.role || "USER");
        const token = this._issueToken({
          subject: user.phone,
          audience: "user",
          role: effectiveRole,
          tokenVersion: user.tokenVersion || 1,
        });
        const session = this._formatUserSessionResponse(user, token);
        const uid = user.userId;
        const restoredMemberships = (this.state.orgMemberships || [])
          .filter((m) => m.userId === uid)
          .map((m) => this._enrichMembership(m));
        const restoredSectionMemberships = (this.state.sectionMemberships || [])
          .filter((m) => m.userId === uid)
          .map((m) => formatSectionMembershipRecord(m, null, this.nowFn()));
        const restoredRequests = (this.state.requests || []).filter((r) => r.userId === uid);
        const rawSpace = Array.isArray(this.state.portalConfig?.mok_space_memberships?.items)
          ? this.state.portalConfig.mok_space_memberships.items
          : [];
        const restoredSpaceMemberships = rawSpace.filter(
          (m) => m.userId === uid || (user.phone && m.phone === user.phone)
        );
        return {
          ...session,
          session,
          restoredMemberships,
          restoredSectionMemberships,
          restoredSpaceMemberships,
          restoredRequests,
        };
      },
      recordRecoveryAudit: async ({ userId, phone: p, eventType, clientIp: ip, deviceHint: dh, details }) => {
        this.state.recoveryAuditLogs = this.state.recoveryAuditLogs || [];
        const cleanDetails = stripSensitiveIdentityFields(details || {});
        const entry = {
          id: `recaudit_${crypto.randomBytes(6).toString("hex")}`,
          userId: String(userId || ""),
          phone: String(p || ""),
          eventType: String(eventType || "VERIFY"),
          clientIp: String(ip || ""),
          deviceHint: String(dh || "").slice(0, 120),
          details: cleanDetails,
          createdAt: new Date(this.nowFn()).toISOString(),
        };
        this.state.recoveryAuditLogs.push(entry);
        this._recordAuditLog({
          actorUsername: p || userId || "anonymous",
          actorRole: "RECOVERY",
          action: `RECOVERY_${entry.eventType}`,
          targetType: "btmo_users",
          targetId: userId || p || "",
          summary: `عملیات بازیابی حساب (${entry.eventType}) برای ${p || userId || "کاربر"}`,
          metadata: cleanDetails,
        });
        this._persist();
      },
    };

    return verifyIdentityRecoveryFlow({
      adapter,
      normalizePhoneFn: normalizePhone,
      isStrictMobileFn: isStrictIranianMobile,
      hashPasswordFn: hashPassword,
      phone,
      fullName,
      newPassword,
      confirmPassword,
      stepUpFullName,
      deviceHint,
      clientIp,
      nowMs: this.nowFn(),
    });
  }

  submitIdentityChangeRequest({
    oldPhone = "",
    newPhone,
    firstName,
    lastName,
    reason = "",
    note = "",
    clientIp = "unknown",
  }) {
    const cleanNewPhone = isStrictIranianMobile(newPhone);
    if (!cleanNewPhone) {
      return { ok: false, status: 400, code: "INVALID_NEW_PHONE", message: "شماره موبایل جدید معتبر وارد کنید." };
    }
    const cleanOldPhone = normalizePhone(oldPhone) || String(oldPhone || "").trim();
    const fName = String(firstName || "").trim();
    const lName = String(lastName || "").trim();
    if (fName.length < 2 || lName.length < 2) {
      return { ok: false, status: 400, code: "INVALID_NAME", message: "نام و نام خانوادگی معتبر وارد کنید." };
    }
    const matchedByOldPhone = cleanOldPhone ? this.state.users[cleanOldPhone] : null;
    const targetUser = matchedByOldPhone || null;
    const nowIso = new Date(this.nowFn()).toISOString();

    const reqItem = {
      id: `idchg_${crypto.randomBytes(6).toString("hex")}`,
      userId: targetUser?.userId || "",
      oldPhone: cleanOldPhone || targetUser?.phone || "",
      newPhone: cleanNewPhone,
      requestedFirstName: fName.slice(0, 80),
      requestedLastName: lName.slice(0, 80),
      reason: String(reason || "تغییر شماره یا اطلاعات هویتی").trim().slice(0, 200),
      evidenceNote: String(note || "").trim().slice(0, 1000),
      status: "PENDING",
      reviewedBy: "",
      adminNote: "",
      createdAt: nowIso,
      updatedAt: nowIso,
      reviewedAt: "",
    };
    this.state.identityChangeRequests = this.state.identityChangeRequests || [];
    this.state.identityChangeRequests.push(reqItem);
    this.state.recoveryAuditLogs = this.state.recoveryAuditLogs || [];
    this.state.recoveryAuditLogs.push({
      id: `recaudit_${crypto.randomBytes(6).toString("hex")}`,
      userId: reqItem.userId,
      phone: cleanNewPhone,
      eventType: "IDENTITY_CHANGE_REQUESTED",
      clientIp,
      deviceHint: "",
      details: { requestId: reqItem.id, matchedExistingUser: Boolean(targetUser) },
      createdAt: nowIso,
    });
    this._persist();
    return {
      ok: true,
      status: 201,
      data: stripSensitiveIdentityFields({
        ...reqItem,
        message: "درخواست بازیابی با اطلاعات هویتی جدید ثبت شد و پس از بررسی مدیر تأیید خواهد شد.",
      }),
    };
  }

  listIdentityChangeRequests({ token, status = "" }) {
    const auth = this.requireActiveAdmin(token, { requiredPermission: "USERS" });
    if (!auth.ok) return auth;
    const cleanStatus = String(status || "").trim().toUpperCase();
    const items = (this.state.identityChangeRequests || [])
      .filter((r) => !cleanStatus || String(r.status || "").toUpperCase() === cleanStatus)
      .map((r) => stripSensitiveIdentityFields({ ...r }))
      .reverse();
    return { ok: true, status: 200, data: { requests: items } };
  }

  reviewIdentityChangeRequest({ token, requestId, status, adminNote = "" }) {
    const auth = this.requireActiveAdmin(token, { requiredPermission: "USERS" });
    if (!auth.ok) return auth;
    const cleanStatus = String(status || "").trim().toUpperCase();
    if (!["APPROVED", "REJECTED", "REVIEWING"].includes(cleanStatus)) {
      return { ok: false, status: 400, code: "INVALID_STATUS", message: "وضعیت بررسی معتبر نیست." };
    }
    const targetReq = (this.state.identityChangeRequests || []).find((r) => r.id === requestId);
    if (!targetReq) {
      return { ok: false, status: 404, code: "NOT_FOUND", message: "درخواست تغییر هویت یافت نشد." };
    }

    const nowIso = new Date(this.nowFn()).toISOString();
    targetReq.status = cleanStatus;
    targetReq.reviewedBy = auth.admin.username;
    targetReq.reviewedAt = nowIso;
    targetReq.updatedAt = nowIso;
    if (adminNote) targetReq.adminNote = String(adminNote).trim().slice(0, 1000);

    if (cleanStatus === "APPROVED") {
      let user =
        (targetReq.userId && this._findUser(targetReq.userId)) ||
        (targetReq.oldPhone && this.state.users[targetReq.oldPhone]) ||
        null;
      if (user) {
        const clash = this.state.users[targetReq.newPhone];
        if (clash && clash.userId !== user.userId) {
          return { ok: false, status: 409, code: "DUPLICATE_PHONE", message: "شماره موبایل جدید به حساب دیگری تعلق دارد." };
        }
        if (targetReq.newPhone && user.phone !== targetReq.newPhone) {
          const oldPhone = user.phone;
          delete this.state.users[oldPhone];
          user.phone = targetReq.newPhone;
          this.state.users[targetReq.newPhone] = user;
        }
        if (targetReq.requestedFirstName) user.firstName = targetReq.requestedFirstName;
        if (targetReq.requestedLastName) user.lastName = targetReq.requestedLastName;
        user.fullName = `${user.firstName} ${user.lastName}`.trim();
        user.updatedAt = nowIso;
      }
    }

    this._recordAuditLog({
      actorUsername: auth.admin.username,
      actorRole: auth.admin.role,
      action: `IDENTITY_CHANGE_${cleanStatus}`,
      targetType: "identity_change_requests",
      targetId: targetReq.id,
      summary: `${cleanStatus === "APPROVED" ? "تأیید" : "بررسی"} درخواست بازیابی هویت ${targetReq.newPhone}`,
    });
    this._persist();
    return {
      ok: true,
      status: 200,
      data: stripSensitiveIdentityFields({ ...targetReq }),
    };
  }

  listRecoveryAuditLogs({ token, limit = 100 }) {
    const auth = this.requireActiveAdmin(token, { requiredPermission: "USERS" });
    if (!auth.ok) return auth;
    const safeLimit = Math.max(1, Math.min(300, Number(limit) || 100));
    const logs = (this.state.recoveryAuditLogs || [])
      .slice(-safeLimit)
      .reverse()
      .map((entry) => stripSensitiveIdentityFields(entry));
    return { ok: true, status: 200, data: { logs } };
  }

  // --- SECTION 3: INDEPENDENT SECTION MEMBERSHIP APPROVAL SYSTEM ---

  _syncSectionToLegacySpaces(record, actorUsername = "system") {
    const cleanType = normalizeSectionType(record.sectionType);
    const cleanStatus = normalizeSectionStatus(record.status);
    const nowMs = this.nowFn();
    const nowIso = new Date(nowMs).toISOString();
    const user = this._findUser(record.userId);
    const userName = record.userName || user?.fullName || "";
    const userPhone = record.userPhone || user?.phone || "";
    const startAtMs = Number(record.startAtMs || parseValidityEpochMs(record.startAt || "")) || 0;
    const endAtMs = Number(record.endAtMs || record.expiresAtEpochMs || parseValidityEpochMs(record.endAt || "")) || 0;

    if (cleanType === "HOUSE" || cleanType === "CLUB") {
      this.state.portalConfig = this.state.portalConfig || {};
      const existingCfg = this.state.portalConfig.mok_space_memberships || { items: [] };
      const items = Array.isArray(existingCfg.items) ? [...existingCfg.items] : [];
      const idx = items.findIndex(
        (m) =>
          String(m?.targetType || "").toUpperCase() === cleanType &&
          (String(m?.targetId || "").trim() === record.sectionId ||
            canonicalStructureId(cleanType, m?.targetId) === canonicalStructureId(cleanType, record.sectionId)) &&
          (m.userId === record.userId || (userPhone && m.phone === userPhone))
      );
      const legacyStatus =
        cleanStatus === "ACTIVE"
          ? "ACTIVE"
          : cleanStatus === "EXPIRED"
            ? "EXPIRED"
            : cleanStatus === "SUSPENDED"
              ? "SUSPENDED"
              : cleanStatus === "REJECTED"
                ? "REJECTED"
                : cleanStatus === "REVOKED"
                  ? "REVOKED"
                  : "PENDING";
      const nextEntry = {
        ...(idx >= 0 ? items[idx] : {}),
        id: idx >= 0 ? items[idx].id : `sm_sync_${record.id}`,
        userId: record.userId,
        userName,
        phone: userPhone,
        targetType: cleanType,
        targetId: record.sectionId,
        targetTitle: record.sectionTitle || record.sectionId,
        status: legacyStatus,
        startedAtEpochMs: startAtMs || (idx >= 0 ? Number(items[idx].startedAtEpochMs || 0) : 0),
        expiresAtEpochMs: endAtMs,
        renewalCount: Number(record.renewalCount || 0),
        renewalHistory: Array.isArray(record.renewalHistory) ? record.renewalHistory : [],
        rejectionReason: record.rejectionReason || "",
        cancellationReason: record.cancellationReason || "",
        updatedBy: actorUsername,
        updatedAtEpochMs: nowMs,
      };
      if (idx >= 0) items[idx] = nextEntry;
      else items.push(nextEntry);
      this.state.portalConfig.mok_space_memberships = { ...existingCfg, items, updatedAtMs: nowMs };
    } else if (cleanType === "ORGANIZATION") {
      this.state.orgMemberships = this.state.orgMemberships || [];
      const legacyOrgStatus =
        cleanStatus === "ACTIVE"
          ? "APPROVED"
          : cleanStatus === "EXPIRED"
            ? "EXPIRED"
            : cleanStatus === "SUSPENDED"
              ? "SUSPENDED"
              : cleanStatus === "REJECTED" || cleanStatus === "REVOKED"
                ? "REJECTED"
                : "PENDING";
      const idx = this.state.orgMemberships.findIndex(
        (m) => m.userId === record.userId && m.organizationId === record.sectionId
      );
      if (idx >= 0) {
        this.state.orgMemberships[idx].status = legacyOrgStatus;
        this.state.orgMemberships[idx].startAt = record.startAt || "";
        this.state.orgMemberships[idx].startAtMs = startAtMs;
        this.state.orgMemberships[idx].endAt = record.endAt || "";
        this.state.orgMemberships[idx].endAtMs = endAtMs;
        this.state.orgMemberships[idx].renewalCount = Number(record.renewalCount || 0);
        this.state.orgMemberships[idx].renewalHistory = Array.isArray(record.renewalHistory) ? record.renewalHistory : [];
        this.state.orgMemberships[idx].updatedAt = nowIso;
        this.state.orgMemberships[idx].reviewedByAdminId = actorUsername;
        this.state.orgMemberships[idx].reviewedAt = nowIso;
      }
    }
  }

  listSectionMemberships({ token, sectionType = "", sectionId = "", status = "" }) {
    const auth = this.verifyToken(token);
    if (!auth.ok) return auth;
    this._expireTimedOutMemberships();
    const nowMs = this.nowFn();
    const filterType = sectionType ? normalizeSectionType(sectionType) : "";
    const filterId = String(sectionId || "").trim();
    const filterStatus = status ? normalizeSectionStatus(status) : "";

    const userMap = new Map(
      Object.values(this.state.users || {}).map((u) => [u.userId, u])
    );

    const isAdmin = auth.audience === "admin";
    const maskPii = isAdmin && !canAdminViewApplicantPii(auth);
    let list = (this.state.sectionMemberships || []).map((m) =>
      formatSectionMembershipRecord(m, userMap, nowMs, { maskPii })
    );

    if (!isAdmin) {
      const uid = auth.user.userId;
      list = list.filter((m) => m.userId === uid);
    } else if (filterType && filterId && !canAdminManageSection(auth, filterType, filterId)) {
      return { ok: false, status: 403, code: "SECTION_FORBIDDEN", message: "شما مجوز مدیریت این بخش را ندارید." };
    } else if (auth.admin?.role === "Org Manager") {
      list = list.filter((m) => canAdminManageSection(auth, m.sectionType, m.sectionId));
    }

    if (filterType) list = list.filter((m) => m.sectionType === filterType);
    if (filterId) list = list.filter((m) => m.sectionId === filterId || canonicalStructureId(m.sectionType, m.sectionId) === canonicalStructureId(m.sectionType, filterId));
    if (filterStatus) list = list.filter((m) => m.status === filterStatus);

    return {
      ok: true,
      status: 200,
      data: partitionSectionMemberships(list, nowMs, { maskPii }),
    };
  }

  requestSectionMembership({
    token,
    sectionType,
    sectionId,
    sectionTitle = "",
    trackKey = "PUBLIC",
    subUnit = "",
    requestNote = "",
    firstName = "",
    lastName = "",
    userName = "",
    phone = "",
    applicantProfileSnapshot = null,
    confirmProfileOverwrite = false,
  }) {
    const auth = this.verifyToken(token);
    if (!auth.ok) return auth;
    if (!auth.user) {
      return { ok: false, status: 403, code: "USER_ACCOUNT_REQUIRED", message: "ثبت درخواست عضویت تنها با حساب کاربری امکان‌پذیر است." };
    }
    this._expireTimedOutMemberships();
    const cleanType = normalizeSectionType(sectionType);
    if (!cleanType) {
      return { ok: false, status: 400, code: "INVALID_SECTION_TYPE", message: "نوع بخش معتبر نیست (تالار، باشگاه، خانه یا تشکل)." };
    }
    const cleanId = String(sectionId || "").trim().slice(0, 128);
    if (!cleanId) {
      return { ok: false, status: 400, code: "SECTION_ID_REQUIRED", message: "شناسه بخش الزامی است." };
    }

    this.state.sectionMemberships = this.state.sectionMemberships || [];
    const uid = auth.user.userId;
    const nowMs = this.nowFn();
    const nowIso = new Date(nowMs).toISOString();
    const cleanTitle = String(sectionTitle || cleanId).trim().slice(0, 200);
    // Server-side BTMO gate prevents direct API bypass of socialSpaceHandlers.mjs for Clubs and Music Houses
    if (isBtmoGatedCommunitySpace(cleanType)) {
      const btmoCheck = evaluateSpaceBtmoAccess(this.state, auth.user, cleanType, cleanId, {
        nowMs,
        spaceTitle: cleanTitle,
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
    const cleanNote = String(requestNote || "").trim().slice(0, 1000);
    const cleanTrack = String(trackKey || "PUBLIC").trim().toUpperCase().slice(0, 40);
    const cleanSubUnit = String(subUnit || "").trim().slice(0, 120);
    syncUserProfileFromSubmission(
      auth.user,
      { firstName, lastName, userName, phone, applicantProfileSnapshot },
      { usersMap: this.state.users, nowIso, confirmOverwrite: Boolean(confirmProfileOverwrite) }
    );
    const contact = resolveSubmittedContact(auth.user, { firstName, lastName, userName, phone });
    const snapshot = buildApplicantProfileSnapshot(
      auth.user,
      { firstName, lastName, userName: contact.fullName, phone: contact.phone, applicantProfileSnapshot },
      nowIso
    );

    const spaceBlock = socialSpaces.isUserBlockedFromSection(this, uid, cleanType, cleanId);
    if (spaceBlock) {
      return {
        ok: false,
        status: 403,
        code: "USER_BLOCKED",
        message: spaceBlock.reason || "دسترسی شما به این مجموعه مسدود شده است.",
      };
    }

    const normSectionAlias = (val) => canonicalStructureId(cleanType, String(val || "").trim());
    const cleanAlias = normSectionAlias(cleanId);
    const existing = this.state.sectionMemberships.find(
      (m) =>
        m.userId === uid &&
        m.sectionType === cleanType &&
        (m.sectionId === cleanId || normSectionAlias(m.sectionId) === cleanAlias)
    );
    if (existing) {
      const curStatus = formatSectionMembershipRecord(existing, null, nowMs).status;
      if (curStatus === "SUSPENDED" || (curStatus === "REVOKED" && !existing.allowResubmit)) {
        return {
          ok: false,
          status: 403,
          code: "MEMBERSHIP_RESTRICTED",
          message: "عضویت شما در این بخش معلق یا لغو شده است. برای رفع محدودیت با مدیر بخش تماس بگیرید.",
        };
      }
      if (curStatus === "PENDING" || curStatus === "UNDER_REVIEW") {
        return {
          ok: false,
          status: 409,
          code: "DUPLICATE_PENDING_REQUEST",
          message: "درخواست عضویت شما برای این بخش هم‌اکنون در صف بررسی است.",
        };
      }
      if (curStatus === "REJECTED" && !existing.allowResubmit) {
        return {
          ok: false,
          status: 403,
          code: "RESUBMISSION_NOT_ALLOWED",
          message: "درخواست قبلی شما رد شده و امکان ارسال مجدد برای این بخش فعال نشده است.",
        };
      }
      if (curStatus === "ACTIVE") {
        return { ok: true, status: 200, data: formatSectionMembershipRecord(existing, null, nowMs) };
      }
      if (cleanNote) existing.requestNote = cleanNote;
      if (cleanTitle) existing.sectionTitle = cleanTitle;
      if (contact.fullName) existing.userName = contact.fullName.slice(0, 120);
      if (contact.phone) existing.userPhone = contact.phone.slice(0, 40);
      existing.applicantProfileSnapshot = snapshot;
      existing.status = "PENDING";
      existing.expiredAt = "";
      existing.updatedAt = nowIso;
      existing.version = Number(existing.version || 1) + 1;
      this.state.sectionMembershipAuditLogs = this.state.sectionMembershipAuditLogs || [];
      this.state.sectionMembershipAuditLogs.push(
        buildSectionAuditEntry({
          membershipId: existing.id,
          userId: uid,
          sectionType: cleanType,
          sectionId: existing.sectionId,
          actorUsername: auth.user.phone || uid,
          actorRole: auth.user.role || "USER",
          action: "RESUBMIT_REQUEST",
          previousStatus: curStatus,
          newStatus: "PENDING",
          note: cleanNote,
          nowIso,
        })
      );
      this._syncSectionToLegacySpaces(existing, auth.user.phone);
      this._persist();
      return { ok: true, status: 200, data: formatSectionMembershipRecord(existing, null, nowMs) };
    }

    const record = {
      id: `sm_${crypto.randomBytes(6).toString("hex")}`,
      userId: uid,
      userName: (contact.fullName || auth.user.fullName || "").slice(0, 120),
      userPhone: (contact.phone || auth.user.phone || "").slice(0, 40),
      sectionType: cleanType,
      sectionId: cleanId,
      sectionTitle: cleanTitle,
      trackKey: cleanTrack,
      subUnit: cleanSubUnit,
      status: "PENDING",
      requestNote: cleanNote,
      applicantProfileSnapshot: snapshot,
      adminNote: "",
      rejectionReason: "",
      cancellationReason: "",
      reviewedBy: "",
      reviewedAt: "",
      approvedBy: "",
      approvedAt: "",
      startAt: "",
      startAtMs: 0,
      endAt: "",
      endAtMs: 0,
      expiredAt: "",
      renewalCount: 0,
      renewalHistory: [],
      version: 1,
      allowResubmit: false,
      createdAt: nowIso,
      updatedAt: nowIso,
    };
    this.state.sectionMemberships.push(record);
    this.state.sectionMembershipAuditLogs = this.state.sectionMembershipAuditLogs || [];
    this.state.sectionMembershipAuditLogs.push(
      buildSectionAuditEntry({
        membershipId: record.id,
        userId: uid,
        sectionType: cleanType,
        sectionId: cleanId,
        actorUsername: auth.user.phone || uid,
        actorRole: auth.user.role || "USER",
        action: "REQUEST",
        previousStatus: "",
        newStatus: "PENDING",
        note: cleanNote,
        nowIso,
      })
    );
    this._syncSectionToLegacySpaces(record, auth.user.phone);
    this._persist();
    return { ok: true, status: 201, data: formatSectionMembershipRecord(record, null, nowMs) };
  }

  updateSectionMembershipAction({
    token,
    membershipId,
    action,
    adminNote = "",
    reason = "",
    allowResubmit = undefined,
    expectedStatus = "",
    expectedVersion = undefined,
    durationDays = 30,
  }) {
    const auth = this.requireActiveAdmin(token, { allowWhenPasswordChangeRequired: false });
    if (!auth.ok) return auth;
    this._expireTimedOutMemberships({ persist: false });
    this.state.sectionMemberships = this.state.sectionMemberships || [];
    const target = this.state.sectionMemberships.find((m) => m.id === String(membershipId || "").trim());
    if (!target) {
      return { ok: false, status: 404, code: "NOT_FOUND", message: "درخواست یا عضویت بخش یافت نشد." };
    }
    if (!canAdminManageSection(auth, target.sectionType, target.sectionId)) {
      return { ok: false, status: 403, code: "SECTION_FORBIDDEN", message: "شما مجوز مدیریت این بخش را ندارید." };
    }

    const nowMs = this.nowFn();
    const prevStatus = formatSectionMembershipRecord(target, null, nowMs).status;
    if (expectedVersion !== undefined && expectedVersion !== null && Number(target.version || 1) !== Number(expectedVersion)) {
      return { ok: false, status: 409, code: "CONCURRENT_MODIFICATION", message: "این رکورد هم‌زمان توسط مدیر دیگری تغییر یافته است. فهرست را به‌روزرسانی کنید." };
    }
    if (expectedStatus && normalizeSectionStatus(expectedStatus) !== prevStatus) {
      return { ok: false, status: 409, code: "STATUS_CHANGED", message: "وضعیت فعلی این عضویت با وضعیت نمایش‌داده‌شده متفاوت است." };
    }

    const transition = mapActionToStatus(action, prevStatus);
    if (!transition.ok) {
      return { ok: false, status: 400, code: "INVALID_ACTION", message: transition.message };
    }

    if (transition.action === "APPROVE" && prevStatus === "ACTIVE") {
      return { ok: false, status: 409, code: "ALREADY_ACTIVE", message: "این عضویت هم‌اکنون فعال است؛ برای افزایش مدت از عملیات تمدید استفاده کنید." };
    }
    if (transition.action === "REJECT" && prevStatus === "REJECTED" && typeof allowResubmit !== "boolean") {
      return { ok: false, status: 409, code: "ALREADY_REJECTED", message: "این درخواست قبلاً رد شده است." };
    }
    if (transition.action === "REVOKE" && prevStatus === "REVOKED") {
      return { ok: false, status: 409, code: "ALREADY_REVOKED", message: "این عضویت قبلاً لغو شده است." };
    }

    const nowIso = new Date(nowMs).toISOString();
    const cleanNote = String(adminNote || "").trim().slice(0, 1000);
    const cleanReason = String(reason || cleanNote || "").trim().slice(0, 1000);
    let extraMeta = {};

    if (transition.action === "RENEW") {
      const renResult = applyRenewalValidityDates(target, nowMs, {
        actorUsername: auth.admin.username,
        actorRole: auth.admin.role,
        reason: cleanReason || "تمدید ۳۰ روزه عضویت",
        durationDays,
      });
      extraMeta = {
        startAt: renResult.newStartAt,
        endAt: renResult.newEndAt,
        preservedRemainingDays: renResult.preservedRemainingDays,
        durationDays: renResult.renewalEntry.durationDays,
      };
    } else {
      target.status = transition.status;
      target.reviewedBy = auth.admin.username;
      target.reviewedAt = nowIso;
      target.updatedAt = nowIso;
      if (transition.action === "APPROVE") {
        const validity = applyApprovalValidityDates(target, nowMs, { actorUsername: auth.admin.username });
        extraMeta = { startAt: validity.startAt, endAt: validity.endAt };
      } else {
        target.version = Number(target.version || 1) + 1;
        if (transition.action === "REJECT") {
          target.rejectionReason = cleanReason;
        } else if (transition.action === "REVOKE") {
          target.cancellationReason = cleanReason;
        }
      }
    }

    if (cleanNote) target.adminNote = cleanNote;
    else if (cleanReason) target.adminNote = cleanReason;
    if (typeof allowResubmit === "boolean") {
      target.allowResubmit = allowResubmit;
    }

    const auditEntry = buildSectionAuditEntry({
      membershipId: target.id,
      userId: target.userId,
      sectionType: target.sectionType,
      sectionId: target.sectionId,
      actorUsername: auth.admin.username,
      actorRole: auth.admin.role,
      action: transition.action,
      previousStatus: prevStatus,
      newStatus: target.status,
      note: cleanReason || cleanNote,
      metadata: extraMeta,
      nowIso,
    });
    this.state.sectionMembershipAuditLogs = this.state.sectionMembershipAuditLogs || [];
    this.state.sectionMembershipAuditLogs.push(auditEntry);

    this._syncSectionToLegacySpaces(target, auth.admin.username);
    this._recordAuditLog({
      actorUsername: auth.admin.username,
      actorRole: auth.admin.role,
      action: `SECTION_MEMBERSHIP_${transition.action}`,
      targetType: `section:${target.sectionType}`,
      targetId: target.sectionId,
      summary: `${transition.action} عضویت ${target.userName || target.userId} در ${target.sectionType}:${target.sectionTitle || target.sectionId} (${prevStatus} -> ${target.status})`,
      metadata: {
        membershipId: target.id,
        sectionType: target.sectionType,
        sectionId: target.sectionId,
        previousStatus: prevStatus,
        newStatus: target.status,
        ...extraMeta,
      },
    });
    this._persist();
    return {
      ok: true,
      status: 200,
      data: {
        membership: formatSectionMembershipRecord(target, null, nowMs),
        auditEntry,
      },
    };
  }

  // --- UNIFIED ADMIN CRM & MULTI-COMMUNITY MEMBERSHIP MANAGEMENT ---

  listCrmMembers({ token, query = {} }) {
    const auth = this.verifyToken(token);
    if (!auth.ok) return auth;
    if (!canAdminViewCrmMembers(auth)) {
      return { ok: false, status: 403, code: "FORBIDDEN", message: "مجوز دسترسی به فهرست جامع اعضا وجود ندارد." };
    }
    this._expireTimedOutMemberships();
    const nowMs = this.nowFn();
    const acctCat = String(query?.accountCategory || "").trim().toUpperCase();
    const includeStandaloneAdmins =
      String(query?.includeAdmins || "").trim().toLowerCase() === "true" ||
      acctCat === "ADMINS" ||
      acctCat === "ALL_ACCOUNTS";
    const allMembers = buildUnifiedCrmMembers(this.state, nowMs, auth, { includeStandaloneAdmins });
    const result = filterAndSortCrmMembers(allMembers, query, nowMs);
    return {
      ok: true,
      status: 200,
      data: {
        members: result.members,
        total: result.total,
        page: result.page,
        pageSize: result.pageSize,
        totalPages: result.totalPages,
        summary: result.summary,
      },
    };
  }

  getCrmMemberDetail({ token, userId }) {
    const auth = this.verifyToken(token);
    if (!auth.ok) return auth;
    if (!canAdminViewCrmMembers(auth)) {
      return { ok: false, status: 403, code: "FORBIDDEN", message: "مجوز مشاهده پرونده عضو وجود ندارد." };
    }
    this._expireTimedOutMemberships();
    const cleanUserId = String(userId || "").trim();
    const allMembers = buildUnifiedCrmMembers(this.state, this.nowFn(), auth, { includeStandaloneAdmins: true });
    const member = allMembers.find((m) => m.userId === cleanUserId || m.phone === cleanUserId);
    if (!member) {
      return { ok: false, status: 404, code: "NOT_FOUND", message: "عضو مورد نظر یافت نشد یا در محدوده دسترسی شما نیست." };
    }
    const memberTickets = (this.state.tickets || [])
      .filter((t) => t && !t.isDeleted && (t.userId === member.userId || (member.phone && t.phone === member.phone)))
      .map((t) => formatTicketForAdmin(t));
    const memIdSet = new Set((member.memberships || []).map((x) => x.id));
    const secAuditLogs = (this.state.sectionMembershipAuditLogs || [])
      .filter((l) => l.userId === member.userId || memIdSet.has(l.membershipId))
      .map((l) => ({
        id: l.id,
        action: `SECTION_MEMBERSHIP_${l.action || "UPDATE"}`,
        actorUsername: l.actorUsername || "",
        actorRole: l.actorRole || "",
        targetType: `section:${l.sectionType || ""}`,
        targetId: l.sectionId || l.membershipId || "",
        summary: `${l.action || ""} (${l.previousStatus || "—"} -> ${l.newStatus || "—"})${l.note ? ` • ${l.note}` : ""}`,
        createdAt: l.createdAt || "",
      }));
    const coreAuditLogs = (this.state.auditLogs || [])
      .filter((l) =>
        l.targetId === member.userId ||
        l.targetId === member.adminUsername ||
        l.metadata?.primaryUserId === member.userId ||
        l.metadata?.secondaryUserId === member.userId ||
        memIdSet.has(l.targetId) ||
        memIdSet.has(l.metadata?.membershipId)
      );
    const auditLogs = [...secAuditLogs, ...coreAuditLogs]
      .sort((a, b) => Date.parse(String(b.createdAt || "")) - Date.parse(String(a.createdAt || "")))
      .slice(0, 60);

    return {
      ok: true,
      status: 200,
      data: {
        member,
        tickets: memberTickets,
        auditLogs,
        canEditProfile: canAdminMutateUserAccount(auth),
      },
    };
  }

  getCrmDuplicatePhones({ token }) {
    const auth = this.verifyToken(token);
    if (!auth.ok) return auth;
    if (!canAdminViewCrmMembers(auth)) {
      return { ok: false, status: 403, code: "FORBIDDEN", message: "مجوز بررسی شماره‌های تکراری وجود ندارد." };
    }
    this._expireTimedOutMemberships();
    return {
      ok: true,
      status: 200,
      data: findDuplicatePhoneGroups(this.state, auth, this.nowFn()),
    };
  }

  mergeCrmDuplicateUsers({
    token,
    primaryUserId,
    secondaryUserId,
    resolvedPhone = "",
    confirmMerge = false,
    reason = "",
  }) {
    const auth = this.verifyToken(token);
    if (!auth.ok) return auth;
    if (!canAdminMutateUserAccount(auth)) {
      return {
        ok: false,
        status: 403,
        code: "FORBIDDEN",
        message: "فقط مالک یا مدیر دارای مجوز کاربران می‌تواند ادغام دستی حساب‌ها را انجام دهد.",
      };
    }
    const primaryUser = this._findUser(primaryUserId);
    const secondaryUser = this._findUser(secondaryUserId);
    if (secondaryUser && this._isPrimaryOwnerUserEntry(secondaryUser)) {
      return {
        ok: false,
        status: 403,
        code: "PRIMARY_OWNER_PROTECTED",
        message: "امکان ادغام یا غیرفعال‌سازی حساب مالک اصلی سیستم وجود ندارد.",
      };
    }
    const actor = this._getActorHierarchy(auth);
    if (secondaryUser && secondaryUser.role === "Owner" && !actor.isPrimaryOwner) {
      return {
        ok: false,
        status: 403,
        code: "HIERARCHY_FORBIDDEN",
        message: "ادغام حساب با سطح مالک فقط توسط مالک اصلی سیستم مجاز است.",
      };
    }
    const nowMs = this.nowFn();
    const nowIso = new Date(nowMs).toISOString();
    const res = mergeDuplicateUserAccounts({
      state: this.state,
      primaryUserId: primaryUser?.userId || primaryUserId,
      secondaryUserId: secondaryUser?.userId || secondaryUserId,
      resolvedPhone,
      confirmMerge: Boolean(confirmMerge),
      reason,
      actorUsername: auth.admin.username,
      nowIso,
    });
    if (!res.ok) return res;

    this._recordAuditLog({
      actorUsername: auth.admin.username,
      actorRole: auth.admin.role,
      action: "CRM_MANUAL_USER_MERGE",
      targetType: "CRM_USERS",
      targetId: res.data.primaryUserId,
      summary: `ادغام دستی حساب ${res.data.secondaryUserId} در ${res.data.primaryUserId} (انتقال ${res.data.migratedSectionCount} عضویت بخش)${reason ? ` • علت: ${reason}` : ""}`,
      metadata: {
        primaryUserId: res.data.primaryUserId,
        secondaryUserId: res.data.secondaryUserId,
        migratedSectionCount: res.data.migratedSectionCount,
        reason: String(reason || ""),
      },
    });
    this._persist();
    return res;
  }

  reviewCrmMembership({ token, source, membershipId, action, adminNote = "", reason = "", allowResubmit = undefined, durationDays = 30 }) {
    const auth = this.verifyToken(token);
    if (!auth.ok) return auth;
    if (!canAdminViewCrmMembers(auth)) {
      return { ok: false, status: 403, code: "FORBIDDEN", message: "مجوز بررسی عضویت‌ها وجود ندارد." };
    }
    const cleanSource = String(source || "SECTION").trim().toUpperCase();
    const cleanId = String(membershipId || "").trim();
    const cleanAction = String(action || "").trim().toUpperCase();
    const cleanNote = String(reason || adminNote || "").trim().slice(0, 1000);
    const nowMs = this.nowFn();
    const nowIso = new Date(nowMs).toISOString();

    if (cleanSource === "SECTION") {
      return this.updateSectionMembershipAction({
        token,
        membershipId: cleanId,
        action: cleanAction,
        adminNote,
        reason: cleanNote,
        allowResubmit,
        durationDays,
      });
    }

    if (cleanSource === "SPACE_SUBSCRIPTION" || cleanSource === "SPACE_MEMBERSHIP") {
      const items = this.state.portalConfig?.mok_space_memberships?.items;
      const target = Array.isArray(items) ? items.find((x) => x.id === cleanId) : null;
      if (!target) {
        return { ok: false, status: 404, code: "NOT_FOUND", message: "اشتراک فضا یافت نشد." };
      }
      if (!canAdminManageTargetMembership(auth, target.targetType || "HOUSE", target.targetId || "")) {
        return { ok: false, status: 403, code: "SECTION_FORBIDDEN", message: "شما مجوز مدیریت این بخش را ندارید." };
      }
      if (cleanAction === "RENEW") {
        const ren = applyRenewalValidityDates(target, nowMs, {
          actorUsername: auth.admin.username,
          actorRole: auth.admin.role,
          reason: cleanNote || "تمدید ۳۰ روزه اشتراک",
          durationDays,
        });
        target.startedAtEpochMs = ren.newStartAtMs;
        target.expiresAtEpochMs = ren.newEndAtMs;
        target.updatedBy = auth.admin.username;
        target.updatedAtEpochMs = nowMs;
      } else {
        const nextStatus = cleanAction === "APPROVE"
          ? "ACTIVE"
          : cleanAction === "REJECT"
            ? "REJECTED"
            : cleanAction === "SUSPEND"
              ? "SUSPENDED"
              : cleanAction === "REVOKE"
                ? "REVOKED"
                : normalizeMembershipStatus(cleanAction);
        target.status = nextStatus;
        if (nextStatus === "ACTIVE") {
          target.startedAtEpochMs = nowMs;
          target.expiresAtEpochMs = nowMs + THIRTY_DAYS_MS;
        } else if (nextStatus === "REJECTED") {
          target.rejectionReason = cleanNote;
        } else if (nextStatus === "REVOKED") {
          target.cancellationReason = cleanNote;
        }
        if (cleanNote) target.adminNote = cleanNote;
        target.reviewedAt = nowIso;
        target.updatedBy = auth.admin.username;
        target.updatedAtEpochMs = nowMs;
      }
      this._recordAuditLog({
        actorUsername: auth.admin.username,
        actorRole: auth.admin.role,
        action: `CRM_SPACE_MEMBERSHIP_${cleanAction}`,
        targetType: `space:${target.targetType || "HOUSE"}`,
        targetId: cleanId,
        summary: `تغییر وضعیت اشتراک ${target.targetTitle || target.targetId} به ${target.status}`,
      });
      this._persist();
      return { ok: true, status: 200, data: { ...target, membership: target } };
    }

    if (cleanSource === "ORG") {
      const target = (this.state.orgMemberships || []).find((m) => m.id === cleanId);
      if (!target) {
        return { ok: false, status: 404, code: "NOT_FOUND", message: "عضویت تشکل یافت نشد." };
      }
      if (!canAdminManageTargetMembership(auth, "ORGANIZATION", target.organizationId)) {
        return { ok: false, status: 403, code: "SECTION_FORBIDDEN", message: "شما مجوز مدیریت این تشکل را ندارید." };
      }
      if (cleanAction === "RENEW") {
        applyRenewalValidityDates(target, nowMs, {
          actorUsername: auth.admin.username,
          actorRole: auth.admin.role,
          reason: cleanNote || "تمدید ۳۰ روزه عضویت تشکل",
          durationDays,
        });
        target.status = "APPROVED";
        this._persist();
        return { ok: true, status: 200, data: this._enrichMembership(target) };
      }
      const mapped = cleanAction === "APPROVE" ? "APPROVED" : cleanAction === "SUSPEND" ? "SUSPENDED" : "REJECTED";
      if (mapped === "APPROVED") {
        applyApprovalValidityDates(target, nowMs, { actorUsername: auth.admin.username });
      }
      return this.updateOrgMembershipStatus({ token, membershipId: cleanId, status: mapped, reviewNotes: cleanNote });
    }

    if (cleanSource === "SMART_REQUEST") {
      const target = (this.state.requests || []).find((r) => r.id === cleanId);
      if (!target) {
        return { ok: false, status: 404, code: "NOT_FOUND", message: "درخواست عضویت هوشمند یافت نشد." };
      }
      if (!canAdminManageTargetMembership(auth, "ORGANIZATION", target.organizationId || "")) {
        return { ok: false, status: 403, code: "SECTION_FORBIDDEN", message: "شما مجوز بررسی این درخواست را ندارید." };
      }
      const mapped = cleanAction === "APPROVE" ? "APPROVED" : cleanAction === "SUSPEND" ? "SUSPENDED" : "REJECTED";
      return this.updateUserRequestStatus({ token, requestId: cleanId, status: mapped, reviewNotes: cleanNote });
    }

    return { ok: false, status: 400, code: "INVALID_MEMBERSHIP_SOURCE", message: "منبع عضویت معتبر نیست." };
  }

  bulkCrmMemberAction({ token, userIds = [], membershipIds = [], items = [], action = "", adminNote = "", reason = "" }) {
    const auth = this.verifyToken(token);
    if (!auth.ok) return auth;
    const cleanAction = String(action || "").trim().toUpperCase();
    const targetIds = Array.isArray(userIds) ? Array.from(new Set(userIds.map((x) => String(x || "").trim()).filter(Boolean))) : [];
    const targetMembershipIds = Array.isArray(membershipIds) ? Array.from(new Set(membershipIds.map((x) => String(x || "").trim()).filter(Boolean))) : [];
    const targetItems = Array.isArray(items) ? items : [];
    const cleanNote = String(reason || adminNote || "").trim().slice(0, 1000);
    const nowMs = this.nowFn();
    const nowIso = new Date(nowMs).toISOString();

    if (["BULK_APPROVE_MEMBERSHIPS", "BULK_REJECT_MEMBERSHIPS", "BULK_REVOKE_MEMBERSHIPS", "BULK_RENEW_MEMBERSHIPS"].includes(cleanAction)) {
      if (!canAdminViewCrmMembers(auth)) {
        return { ok: false, status: 403, code: "FORBIDDEN", message: "مجوز اقدام گروهی بر روی عضویت‌ها وجود ندارد." };
      }
      const mappedAction = cleanAction === "BULK_APPROVE_MEMBERSHIPS"
        ? "APPROVE"
        : cleanAction === "BULK_REJECT_MEMBERSHIPS"
          ? "REJECT"
          : cleanAction === "BULK_REVOKE_MEMBERSHIPS"
            ? "REVOKE"
            : "RENEW";
      const candidates = [
        ...targetItems.map((it) => ({ source: String(it?.source || "SECTION").toUpperCase(), id: String(it?.id || "").trim() })).filter((x) => x.id),
        ...targetMembershipIds.map((id) => ({ source: "SECTION", id })),
      ];
      if (candidates.length === 0) {
        return { ok: false, status: 400, code: "MEMBERSHIP_IDS_REQUIRED", message: "حداقل یک رکورد عضویت باید انتخاب شود." };
      }
      let updatedCount = 0;
      const errors = [];
      for (const c of candidates) {
        const res = this.reviewCrmMembership({
          token,
          source: c.source,
          membershipId: c.id,
          action: mappedAction,
          adminNote: cleanNote,
          reason: cleanNote,
        });
        if (res.ok) updatedCount += 1;
        else errors.push({ id: c.id, code: res.code, message: res.message });
      }
      return {
        ok: true,
        status: 200,
        data: {
          updatedCount,
          skippedCount: errors.length,
          errors,
          action: cleanAction,
        },
      };
    }

    if (targetIds.length === 0) {
      return { ok: false, status: 400, code: "USER_IDS_REQUIRED", message: "فهرست شناسه اعضا الزامی است." };
    }

    if (cleanAction === "SUSPEND_USER" || cleanAction === "UNSUSPEND_USER" || cleanAction === "ACTIVATE_USER") {
      if (!canAdminMutateUserAccount(auth)) {
        return { ok: false, status: 403, code: "INSUFFICIENT_PERMISSION", message: "مجوز مسدود یا فعال‌سازی حساب کاربران را ندارید." };
      }
      let updatedCount = 0;
      const suspendFlag = cleanAction === "SUSPEND_USER";
      const actor = this._getActorHierarchy(auth);
      for (const uid of targetIds) {
        const user = this._findUser(uid);
        if (!user || user.isDeleted || this._isPrimaryOwnerUserEntry(user) || (user.role === "Owner" && !actor.isPrimaryOwner)) continue;
        user.isRevoked = suspendFlag;
        user.revokedAt = suspendFlag ? nowIso : "";
        if (suspendFlag) {
          user.tokenVersion = (user.tokenVersion || 1) + 1;
        }
        user.updatedAt = nowIso;
        updatedCount++;
      }
      this._recordAuditLog({
        actorUsername: auth.admin.username,
        actorRole: auth.admin.role,
        action: `CRM_BULK_${cleanAction}`,
        targetType: "CRM_MEMBERS",
        targetId: targetIds.join(","),
        summary: `اقدام گروهی ${cleanAction} برای ${updatedCount} عضو`,
      });
      this._persist();
      return { ok: true, status: 200, data: { updatedCount, action: cleanAction } };
    }

    if (cleanAction === "APPROVE_PENDING_MEMBERSHIPS") {
      if (!canAdminViewCrmMembers(auth)) {
        return { ok: false, status: 403, code: "FORBIDDEN", message: "مجوز تایید گروهی عضویت‌ها وجود ندارد." };
      }
      let updatedCount = 0;
      for (const sm of this.state.sectionMemberships || []) {
        if (!targetIds.includes(sm.userId)) continue;
        const st = normalizeSectionStatus(sm.status);
        if (st !== "PENDING" && st !== "UNDER_REVIEW") continue;
        if (!canAdminManageTargetMembership(auth, sm.sectionType, sm.sectionId)) continue;
        sm.status = "ACTIVE";
        applyApprovalValidityDates(sm, nowMs, { actorUsername: auth.admin.username });
        sm.reviewedBy = auth.admin.username;
        sm.reviewedAt = nowIso;
        sm.updatedAt = nowIso;
        if (cleanNote) sm.adminNote = cleanNote;
        this._syncSectionToLegacySpaces(sm, auth.admin.username);
        updatedCount++;
      }
      for (const sp of this.state.portalConfig?.mok_space_memberships?.items || []) {
        if (!targetIds.includes(sp.userId)) continue;
        const st = normalizeMembershipStatus(sp.status);
        if (st !== "PENDING") continue;
        if (!canAdminManageTargetMembership(auth, sp.targetType || "HOUSE", sp.targetId || "")) continue;
        sp.status = "ACTIVE";
        sp.startedAtEpochMs = nowMs;
        sp.expiresAtEpochMs = nowMs + THIRTY_DAYS_MS;
        if (cleanNote) sp.adminNote = cleanNote;
        sp.updatedBy = auth.admin.username;
        sp.updatedAtEpochMs = nowMs;
        updatedCount++;
      }
      for (const om of this.state.orgMemberships || []) {
        if (!targetIds.includes(om.userId)) continue;
        if (normalizeMembershipStatus(om.status) !== "PENDING") continue;
        if (!canAdminManageTargetMembership(auth, "ORGANIZATION", om.organizationId)) continue;
        om.status = "APPROVED";
        applyApprovalValidityDates(om, nowMs, { actorUsername: auth.admin.username });
        om.reviewedByAdminId = auth.admin.username;
        om.reviewedAt = nowIso;
        om.updatedAt = nowIso;
        if (cleanNote) om.reviewNotes = cleanNote;
        updatedCount++;
      }
      this._recordAuditLog({
        actorUsername: auth.admin.username,
        actorRole: auth.admin.role,
        action: "CRM_BULK_APPROVE_PENDING_MEMBERSHIPS",
        targetType: "CRM_MEMBERS",
        targetId: targetIds.join(","),
        summary: `تایید گروهی عضویت‌های در انتظار (${updatedCount} مورد)`,
      });
      this._persist();
      return { ok: true, status: 200, data: { updatedCount, action: cleanAction } };
    }

    return { ok: false, status: 400, code: "INVALID_BULK_ACTION", message: "عملیات گروهی معتبر نیست." };
  }

  // --- UNIFIED ADMIN CENTER: STRUCTURE CATALOG, DETAIL, SETTINGS, MEMBERSHIP QUERIES, ANALYTICS & EXPORT ---

  getUnifiedStructureCatalog({ token }) {
    const auth = this.requireActiveAdmin(token);
    if (!auth.ok) return auth;
    this._expireTimedOutMemberships();
    const nowMs = this.nowFn();
    return {
      ok: true,
      status: 200,
      data: buildDynamicStructureCatalog(this.state, auth, nowMs),
    };
  }

  getUnifiedStructureDetail({ token, sectionType, sectionId }) {
    const auth = this.requireActiveAdmin(token);
    if (!auth.ok) return auth;
    this._expireTimedOutMemberships();
    const nowMs = this.nowFn();
    const cleanType = normalizeSectionType(sectionType);
    const cleanId = canonicalStructureId(cleanType, sectionId);
    if (!cleanType || !cleanId) {
      return { ok: false, status: 400, code: "INVALID_STRUCTURE", message: "نوع یا شناسه ساختار معتبر نیست." };
    }
    if (!canAdminManageSection(auth, cleanType, cleanId)) {
      return { ok: false, status: 403, code: "SECTION_FORBIDDEN", message: "شما مجوز مشاهده این ساختار را ندارید." };
    }
    const catalog = buildDynamicStructureCatalog(this.state, auth, nowMs);
    const structure = catalog.structures.find(
      (s) => s.sectionType === cleanType && (s.id === cleanId || s.aliases.includes(sectionId))
    );
    if (!structure) {
      return { ok: false, status: 404, code: "STRUCTURE_NOT_FOUND", message: "ساختار مورد نظر یافت نشد." };
    }
    const memberships = collectUnifiedMembershipRecords(this.state, auth, nowMs).filter(
      (m) => m.sectionType === cleanType && (structure.aliases.includes(m.sectionId) || m.canonicalSectionId === structure.id)
    );
    const history = (this.state.sectionMembershipAuditLogs || [])
      .filter((l) => normalizeSectionType(l.sectionType) === cleanType && structure.aliases.includes(l.sectionId))
      .slice(-50)
      .reverse();

    return {
      ok: true,
      status: 200,
      data: {
        structure,
        pendingRequests: memberships.filter((m) => m.status === "PENDING" || m.status === "UNDER_REVIEW"),
        activeMembers: memberships.filter((m) => m.status === "ACTIVE"),
        expiredMembers: memberships.filter((m) => m.status === "EXPIRED"),
        revokedOrRejected: memberships.filter((m) => m.status === "REVOKED" || m.status === "REJECTED" || m.status === "SUSPENDED"),
        history,
      },
    };
  }

  updateUnifiedStructureSettings({ token, sectionType, sectionId, settings = {} }) {
    const auth = this.requireActiveAdmin(token, { allowWhenPasswordChangeRequired: false });
    if (!auth.ok) return auth;
    const cleanType = normalizeSectionType(sectionType);
    const cleanId = canonicalStructureId(cleanType, sectionId);
    if (!cleanType || !cleanId) {
      return { ok: false, status: 400, code: "INVALID_STRUCTURE", message: "نوع یا شناسه ساختار معتبر نیست." };
    }
    if (!canAdminManageSection(auth, cleanType, cleanId)) {
      return { ok: false, status: 403, code: "SECTION_FORBIDDEN", message: "شما مجوز ویرایش تنظیمات این ساختار را ندارید." };
    }
    const key = `${cleanType}:${cleanId}`;
    this.state.portalConfig = this.state.portalConfig || {};
    this.state.portalConfig.mok_structure_settings = this.state.portalConfig.mok_structure_settings || {};
    const prev = this.state.portalConfig.mok_structure_settings[key] || {};
    const currentVersion = Number(prev.version || 1);
    if (
      settings.expectedVersion !== undefined &&
      settings.expectedVersion !== null &&
      Number(settings.expectedVersion) !== currentVersion
    ) {
      return {
        ok: false,
        status: 409,
        code: "CONCURRENT_MODIFICATION",
        message: "تنظیمات این ساختار هم‌زمان توسط مدیر دیگری تغییر کرده است. اطلاعات را تازه‌سازی کنید.",
      };
    }

    const beforeCatalog = buildDynamicStructureCatalog(this.state, auth, this.nowFn());
    const beforeStruct = beforeCatalog.structures.find((s) => s.sectionType === cleanType && s.id === cleanId);
    const previousCapacity = beforeStruct ? Number(beforeStruct.capacityCount || 0) : Number(prev.capacityCount || 0);
    const nextCapacity = cleanType === "CLUB"
      ? 0
      : settings.capacityCount !== undefined
        ? Math.max(0, Number(settings.capacityCount) || 0)
        : previousCapacity;

    const next = {
      ...prev,
      ...(typeof settings.title === "string" && settings.title.trim() ? { title: settings.title.trim().slice(0, 160) } : {}),
      ...(typeof settings.subtitle === "string" ? { subtitle: settings.subtitle.trim().slice(0, 200) } : {}),
      ...(typeof settings.description === "string" ? { description: settings.description.trim().slice(0, 2000) } : {}),
      ...(typeof settings.address === "string" ? { address: settings.address.trim().slice(0, 300) } : {}),
      ...(cleanType === "CLUB"
        ? { capacityCount: 0 }
        : settings.capacityCount !== undefined
          ? { capacityCount: Math.max(0, Number(settings.capacityCount) || 0) }
          : {}),
      ...(typeof settings.active === "boolean" ? { active: settings.active } : {}),
      ...(typeof settings.infrastructure === "string" ? { infrastructure: settings.infrastructure.trim().slice(0, 1000) } : {}),
      ...(typeof settings.facilities === "string" ? { facilities: settings.facilities.trim().slice(0, 1000) } : {}),
      ...(typeof settings.equipment === "string" ? { equipment: settings.equipment.trim().slice(0, 1000) } : {}),
      ...(typeof settings.activitiesSummary === "string" ? { activitiesSummary: settings.activitiesSummary.trim().slice(0, 1000) } : {}),
      ...(typeof settings.ticketUrl === "string" && isSafeHttpUrl(settings.ticketUrl) ? { ticketUrl: settings.ticketUrl.trim().slice(0, 500) } : {}),
      ...(typeof settings.eventDateTimeText === "string" ? { eventDateTimeText: settings.eventDateTimeText.trim().slice(0, 160) } : {}),
      ...(Array.isArray(settings.assignedManagers) ? { assignedManagers: settings.assignedManagers.map((x) => String(x || "").trim()).filter(Boolean).slice(0, 20) } : {}),
      version: currentVersion + 1,
      updatedBy: auth.admin.username,
      updatedAt: new Date(this.nowFn()).toISOString(),
    };
    this.state.portalConfig.mok_structure_settings[key] = next;

    // Sync active/capacity with legacy house/club/hall subscription lists if applicable
    if (cleanType === "HOUSE" && (typeof settings.active === "boolean" || settings.capacityCount !== undefined)) {
      const cfg = this.state.portalConfig.mok_house_subscriptions || { items: [] };
      const items = Array.isArray(cfg.items) ? [...cfg.items] : [];
      const hIdx = items.findIndex((x) => x.houseId === cleanId);
      const prevHouse = hIdx >= 0 ? items[hIdx] : { houseId: cleanId, membershipEnabled: true };
      const merged = {
        ...prevHouse,
        ...(typeof settings.active === "boolean" ? { membershipEnabled: settings.active } : {}),
        ...(settings.capacityCount !== undefined ? { capacityCount: Math.max(0, Number(settings.capacityCount) || 0) } : {}),
      };
      if (hIdx >= 0) items[hIdx] = merged;
      else items.push(merged);
      this.state.portalConfig.mok_house_subscriptions = { ...cfg, items };
    }
    if (cleanType === "CLUB" && (typeof settings.active === "boolean" || settings.capacityCount !== undefined)) {
      const cfg = this.state.portalConfig.mok_club_subscriptions || { items: [] };
      const items = Array.isArray(cfg.items) ? [...cfg.items] : [];
      const cIdx = items.findIndex((x) => x.clubId === cleanId || x.clubId === `venue_${cleanId}`);
      const prevClub = cIdx >= 0 ? items[cIdx] : { clubId: cleanId, capacityCount: 0, active: true };
      const merged = {
        ...prevClub,
        ...(typeof settings.active === "boolean" ? { active: settings.active } : {}),
        capacityCount: 0,
      };
      if (cIdx >= 0) items[cIdx] = merged;
      else items.push(merged);
      this.state.portalConfig.mok_club_subscriptions = { ...cfg, items };
    }
    if (cleanType === "HALL") {
      const hallsCfg = this.state.portalConfig.mok_managed_halls || { items: [] };
      const items = Array.isArray(hallsCfg.items) ? [...hallsCfg.items] : [];
      const hIdx = items.findIndex((x) => x.id === cleanId);
      if (hIdx >= 0) {
        items[hIdx] = {
          ...items[hIdx],
          ...(typeof settings.active === "boolean" ? { active: settings.active } : {}),
          ...(settings.capacityCount !== undefined ? { capacityCount: Math.max(0, Number(settings.capacityCount) || 0) } : {}),
          ...(typeof settings.title === "string" && settings.title.trim() ? { title: settings.title.trim() } : {}),
          ...(typeof settings.ticketUrl === "string" && isSafeHttpUrl(settings.ticketUrl) ? { ticketUrl: settings.ticketUrl.trim() } : {}),
          ...(typeof settings.eventDateTimeText === "string" ? { eventDateTimeText: settings.eventDateTimeText.trim() } : {}),
        };
        this.state.portalConfig.mok_managed_halls = { ...hallsCfg, items };
      }
    }

    const capChanged = settings.capacityCount !== undefined && nextCapacity !== previousCapacity;
    this._recordAuditLog({
      actorUsername: auth.admin.username,
      actorRole: auth.admin.role,
      action: capChanged ? "UPDATE_STRUCTURE_CAPACITY" : "UPDATE_STRUCTURE_SETTINGS",
      targetType: `structure:${cleanType}`,
      targetId: cleanId,
      summary: capChanged
        ? `تغییر ظرفیت ساختار ${cleanType}:${cleanId} از ${previousCapacity === 0 ? "نامحدود" : previousCapacity} به ${nextCapacity === 0 ? "نامحدود" : nextCapacity}`
        : `به‌روزرسانی تنظیمات ساختار ${cleanType}:${cleanId}`,
      metadata: {
        sectionType: cleanType,
        sectionId: cleanId,
        previousCapacity,
        newCapacity: nextCapacity,
        version: next.version,
      },
    });
    this._persist();
    return this.getUnifiedStructureDetail({ token, sectionType: cleanType, sectionId: cleanId });
  }

  listUnifiedMemberships({ token, query = {} }) {
    const auth = this.requireActiveAdmin(token);
    if (!auth.ok) return auth;
    this._expireTimedOutMemberships();
    const nowMs = this.nowFn();
    const result = queryUnifiedMemberships(this.state, auth, query, nowMs);
    return {
      ok: true,
      status: 200,
      data: {
        items: result.items,
        total: result.total,
        page: result.page,
        pageSize: result.pageSize,
        totalPages: result.totalPages,
        kpis: result.kpis,
        filterTree: result.filterTree,
      },
    };
  }

  getUnifiedMembershipDossier({ token, source = "SECTION", membershipId }) {
    const auth = this.requireActiveAdmin(token);
    if (!auth.ok) return auth;
    this._expireTimedOutMemberships();
    const dossier = buildMembershipDetailDossier(this.state, auth, { source, membershipId }, this.nowFn());
    if (!dossier) {
      return { ok: false, status: 404, code: "NOT_FOUND", message: "پرونده عضویت یافت نشد یا خارج از محدوده دسترسی شماست." };
    }
    if (!canAdminManageSection(auth, dossier.membership.sectionType, dossier.membership.sectionId)) {
      return { ok: false, status: 403, code: "SECTION_FORBIDDEN", message: "شما مجوز مشاهده پرونده این بخش را ندارید." };
    }
    return { ok: true, status: 200, data: dossier };
  }

  getUnifiedAnalyticsReport({ token }) {
    const auth = this.requireActiveAdmin(token);
    if (!auth.ok) return auth;
    this._expireTimedOutMemberships();
    return {
      ok: true,
      status: 200,
      data: buildAdminAnalyticsReport(this.state, auth, this.nowFn()),
    };
  }

  exportUnifiedMembershipsCsv({ token, query = {} }) {
    const auth = this.requireActiveAdmin(token);
    if (!auth.ok) return auth;
    this._expireTimedOutMemberships();
    const nowMs = this.nowFn();
    const result = queryUnifiedMemberships(this.state, auth, { ...query, page: 1, pageSize: 10000 }, nowMs);
    const csv = buildMembershipsCsv(result.allMatchingItems);
    return {
      ok: true,
      status: 200,
      data: {
        csv,
        count: result.allMatchingItems.length,
        filename: `mok-memberships-${new Date(nowMs).toISOString().slice(0, 10)}.csv`,
      },
    };
  }

  exportUnifiedXlsx({ token, dataset = "APPLICATIONS", query = {} }) {
    const auth = this.requireActiveAdmin(token);
    if (!auth.ok) return auth;
    this._expireTimedOutMemberships();
    const nowMs = this.nowFn();
    const result = buildUnifiedXlsxDataset({
      state: this.state,
      auth,
      dataset,
      query,
      nowMs,
    });
    if (!result.ok) return result;
    this._recordAuditLog({
      actorUsername: auth.admin.username,
      actorRole: auth.admin.role,
      action: "ADMIN_XLSX_EXPORT",
      targetType: `xlsx:${result.data.dataset}`,
      targetId: result.data.filename,
      summary: `خروجی اکسل ${result.data.sheetName} (${result.data.count} ردیف) با رعایت فیلترهای فعال`,
      metadata: {
        dataset: result.data.dataset,
        count: result.data.count,
        filters: query,
      },
    });
    this._persist();
    return result;
  }

  listSectionMembershipAuditLogs({ token, sectionType = "", sectionId = "", limit = 100 }) {
    const auth = this.requireActiveAdmin(token);
    if (!auth.ok) return auth;
    const filterType = sectionType ? normalizeSectionType(sectionType) : "";
    const filterId = String(sectionId || "").trim();
    if (filterType && filterId && !canAdminManageSection(auth, filterType, filterId)) {
      return { ok: false, status: 403, code: "SECTION_FORBIDDEN", message: "دسترسی به تاریخچه این بخش مجاز نیست." };
    }
    const safeLimit = Math.max(1, Math.min(300, Number(limit) || 100));
    let logs = (this.state.sectionMembershipAuditLogs || []);
    if (auth.admin?.role === "Org Manager") {
      logs = logs.filter((l) => canAdminManageSection(auth, l.sectionType, l.sectionId));
    }
    if (filterType) logs = logs.filter((l) => normalizeSectionType(l.sectionType) === filterType);
    if (filterId) logs = logs.filter((l) => String(l.sectionId || "") === filterId);
    return {
      ok: true,
      status: 200,
      data: { logs: logs.slice(-safeLimit).reverse() },
    };
  }

  // --- REAL-TIME CHAT WEBSOCKET BROADCAST, EDIT/DELETE/FORWARD, PREFERENCES & SAFE LINK PREVIEW ---

  setChatBroadcaster(fn) {
    this._chatBroadcaster = typeof fn === "function" ? fn : null;
  }

  _emitChatEvent(event) {
    if (typeof this._chatBroadcaster === "function") {
      try {
        this._chatBroadcaster(event);
      } catch {
        // ignore broadcaster error
      }
    }
  }

  editChatMessage({ token, messageId, text }) {
    const auth = this.verifyToken(token);
    if (!auth.ok) return auth;
    const cleanMsgId = String(messageId || "").trim().slice(0, 128);
    const cleanText = String(text || "").trim();
    if (!cleanMsgId || !cleanText) {
      return { ok: false, status: 400, code: "INVALID_EDIT", message: "شناسه پیام و متن جدید الزامی است." };
    }
    const targetMsg = (this.state.chatMessages || []).find((m) => m.id === cleanMsgId);
    if (!targetMsg) {
      return { ok: false, status: 404, code: "MESSAGE_NOT_FOUND", message: "پیام یافت نشد." };
    }
    const actorId = auth.audience === "user" ? auth.user.userId : `admin:${auth.admin.username}`;
    const rawSenderId = String(targetMsg.senderId || "").trim();
    const isOwnerOfMsg = rawSenderId === actorId || `admin:${rawSenderId}` === actorId || rawSenderId === `admin:${actorId}`;
    if (!isOwnerOfMsg) {
      return { ok: false, status: 403, code: "FORBIDDEN", message: "تنها فرستنده پیام می‌تواند متن پیام خود را ویرایش کند." };
    }
    const cleanRoomId = this._canonicalRoomId(targetMsg.roomId);
    const access = this.canAccessChatRoom({ token, roomId: cleanRoomId });
    if (!access.ok) return access;
    const isMgmtActor = auth.audience === "admin" || (["Owner", "Admin"].includes(auth.user?.role) && Boolean(auth.user?.phoneVerified));
    const modState = this.state.portalConfig?.mok_chat_moderation || {};
    const activeBan = !isMgmtActor
      ? (Array.isArray(modState.bans) ? modState.bans : []).find((b) => b.roomId === cleanRoomId && b.userId === actorId && (b.banned || b.muted))
      : null;
    if (activeBan) {
      return { ok: false, status: 403, code: "USER_RESTRICTED", message: "در وضعیت محدودیت، امکان ویرایش پیام ندارید." };
    }
    targetMsg.text = cleanText.slice(0, 4000);
    targetMsg.isEdited = true;
    targetMsg.editedAt = new Date(this.nowFn()).toISOString();
    this._persist();
    this._emitChatEvent({
      type: "MESSAGE_UPDATED",
      roomId: cleanRoomId,
      rawMessage: targetMsg,
    });
    const formatted = this._formatChatMessageForViewer(targetMsg, { viewerActorId: actorId, isMgmtViewer: isMgmtActor });
    return { ok: true, status: 200, data: { ...formatted, message: formatted } };
  }

  deleteChatMessage({ token, messageId, mediaStore = null }) {
    const auth = this.verifyToken(token);
    if (!auth.ok) return auth;
    const cleanMsgId = String(messageId || "").trim().slice(0, 128);
    if (!cleanMsgId) {
      return { ok: false, status: 400, code: "MESSAGE_REQUIRED", message: "شناسه پیام الزامی است." };
    }
    const targetMsg = (this.state.chatMessages || []).find((m) => m.id === cleanMsgId);
    if (!targetMsg) {
      return { ok: false, status: 404, code: "MESSAGE_NOT_FOUND", message: "پیام یافت نشد." };
    }
    const actorId = auth.audience === "user" ? auth.user.userId : `admin:${auth.admin.username}`;
    const rawSenderId = String(targetMsg.senderId || "").trim();
    const isOwnerOfMsg = rawSenderId === actorId || `admin:${rawSenderId}` === actorId || rawSenderId === `admin:${actorId}`;
    const isAdminModerator = this._hasChatModerationPermission(auth);
    const cleanRoomId = this._canonicalRoomId(targetMsg.roomId);
    const spaceRoomCtx = socialSpaces.getSocialSpaceRoleForRoom(this, auth, cleanRoomId);
    let isSpaceModerator = false;
    if (!isOwnerOfMsg && spaceRoomCtx && !spaceRoomCtx.malformed && spaceRoomCtx.permissions.canModerateMessages) {
      if (spaceRoomCtx.isManagerRoom && spaceRoomCtx.role !== COMMUNITY_ROLES.MAIN_ADMIN && spaceRoomCtx.role !== COMMUNITY_ROLES.COMMUNITY_MANAGER) {
        isSpaceModerator = false;
      } else if (String(targetMsg.messageType || "").toUpperCase() === "ANNOUNCEMENT" && !spaceRoomCtx.permissions.canManageAnnouncements) {
        isSpaceModerator = false;
      } else {
        const cleanAdminLookup = rawSenderId.replace(/^admin:/i, "").toLowerCase();
        const senderAdm = this.state.admins?.[cleanAdminLookup];
        const senderUser = !senderAdm ? this._findUser(rawSenderId) : null;
        const senderFakeAuth = senderAdm
          ? { ok: true, audience: "admin", admin: senderAdm }
          : senderUser
            ? { ok: true, audience: "user", user: senderUser }
            : null;
        const senderCtx = senderFakeAuth ? socialSpaces.getSocialSpaceRoleForRoom(this, senderFakeAuth, cleanRoomId) : null;
        const senderRole = senderCtx?.role || COMMUNITY_ROLES.MEMBER;
        isSpaceModerator =
          spaceRoomCtx.role === COMMUNITY_ROLES.MAIN_ADMIN ||
          canActOnTargetRole(spaceRoomCtx.role, senderRole) ||
          (COMMUNITY_ROLE_RANK[spaceRoomCtx.role] >= COMMUNITY_ROLE_RANK[senderRole] && senderRole === COMMUNITY_ROLES.MEMBER);
      }
    }
    if (spaceRoomCtx?.isManagerRoom && (spaceRoomCtx.malformed || !spaceRoomCtx.permissions.canAccessManagerChat)) {
      return { ok: false, status: 403, code: "MANAGER_CHAT_ONLY", message: "شما مجوز حذف پیام در گفتگوی مدیران این مجموعه را ندارید." };
    }
    if (!isOwnerOfMsg && !isAdminModerator && !isSpaceModerator) {
      return { ok: false, status: 403, code: "FORBIDDEN", message: "شما مجوز حذف این پیام را ندارید." };
    }
    if (isTeamForumRoom(cleanRoomId) && !this._canAccessTeamForum(auth) && !this._canManageTeamForum(auth)) {
      return { ok: false, status: 403, code: "TEAM_FORUM_ONLY", message: "شما مجوز حذف پیام در تالار هم‌اندیشی و مدیریت MOK را ندارید." };
    }
    if (!isAdminModerator) {
      const access = this.canAccessChatRoom({ token, roomId: cleanRoomId });
      if (!access.ok) return access;
    }
    const extractMediaId = (rawUrl) => {
      const m = String(rawUrl || "").match(/\/api\/portal\/media\/([^/?#]+)/);
      if (!m) return "";
      try {
        return path.basename(decodeURIComponent(m[1]));
      } catch {
        return "";
      }
    };
    const deletedMediaRefs = new Set([
      extractMediaId(targetMsg.attachmentUrl || targetMsg.mediaUrl),
      ...(Array.isArray(targetMsg.attachments) ? targetMsg.attachments.map((a) => extractMediaId(a?.url)) : []),
      ...(Array.isArray(targetMsg.mediaIds) ? targetMsg.mediaIds : []),
    ].filter(Boolean));

    const remainingMessages = (this.state.chatMessages || []).filter((m) => m.id !== cleanMsgId);
    this.state.chatMessages = remainingMessages;
    const mod = this.state.portalConfig.mok_chat_moderation || { disabledRoomIds: [], bans: [], deletedMessageIds: [], messageReactions: {} };
    const delSet = new Set(Array.isArray(mod.deletedMessageIds) ? mod.deletedMessageIds : []);
    delSet.add(cleanMsgId);
    mod.deletedMessageIds = Array.from(delSet);
    let nextPinnedHead = "";
    if (spaceRoomCtx && !spaceRoomCtx.malformed && this.state.socialSpaces?.[spaceRoomCtx.spaceKey]?.pinnedByRoom?.[cleanRoomId]) {
      const prevPins = this.state.socialSpaces[spaceRoomCtx.spaceKey].pinnedByRoom[cleanRoomId];
      if (Array.isArray(prevPins) && prevPins.includes(cleanMsgId)) {
        const nextPins = prevPins.filter((id) => id !== cleanMsgId);
        this.state.socialSpaces[spaceRoomCtx.spaceKey].pinnedByRoom[cleanRoomId] = nextPins;
        nextPinnedHead = nextPins[0] || "";
      }
    }
    if (mod.pinnedByRoom && typeof mod.pinnedByRoom === "object" && mod.pinnedByRoom[cleanRoomId] === cleanMsgId) {
      mod.pinnedByRoom[cleanRoomId] = nextPinnedHead;
    }
    this.state.portalConfig.mok_chat_moderation = mod;

    // Explicit retention handling: keep media intact if still referenced by other messages (e.g. forwards),
    // otherwise move to soft-delete trash with retention hold instead of abrupt irreversible wipe.
    const retentionDays = Math.max(1, Number(this.state.mediaRetentionPolicy?.retentionDays || 30));
    const nowIsoDel = new Date(this.nowFn()).toISOString();
    const purgeAfterIso = new Date(this.nowFn() + retentionDays * 24 * 60 * 60 * 1000).toISOString();
    const retainedMediaIds = [];
    const softDeletedMediaIds = [];
    for (const mId of deletedMediaRefs) {
      const stillReferencedMsg = remainingMessages.find((m) => {
        if (!m) return false;
        if (extractMediaId(m.attachmentUrl || m.mediaUrl) === mId) return true;
        if (Array.isArray(m.attachments) && m.attachments.some((a) => extractMediaId(a?.url) === mId)) return true;
        return Array.isArray(m.mediaIds) && m.mediaIds.includes(mId);
      });
      const rec = this.state.mediaFiles?.[mId];
      if (stillReferencedMsg) {
        retainedMediaIds.push(mId);
        if (rec) {
          rec.linkedMessageIds = (rec.linkedMessageIds || []).filter((id) => id !== cleanMsgId);
          if (rec.messageId === cleanMsgId) {
            rec.messageId = stillReferencedMsg.id;
            rec.roomId = this._canonicalRoomId(stillReferencedMsg.roomId || rec.roomId);
          }
          rec.updatedAt = nowIsoDel;
        }
      } else {
        softDeletedMediaIds.push(mId);
        if (rec) {
          rec.uploadStatus = "SOFT_DELETED";
          rec.deletedAt = nowIsoDel;
          rec.purgeAfterIso = purgeAfterIso;
          rec.deletedBy = actorId;
          rec.updatedAt = nowIsoDel;
        }
        if (mediaStore && typeof mediaStore.deleteMediaById === "function") {
          mediaStore.deleteMediaById(mId, {
            permanent: false,
            reason: "CHAT_MESSAGE_DELETED",
            deletedBy: actorId,
            retentionDays,
          });
        }
      }
    }

    if (!isOwnerOfMsg && isAdminModerator) {
      this._recordAuditLog({
        actorUsername: auth.admin?.username || auth.user?.userId || actorId,
        actorRole: auth.admin?.role || auth.user?.role || "Admin",
        action: "DELETE_CHAT_MESSAGE",
        targetType: "chat_message",
        targetId: cleanMsgId,
        summary: `حذف مدیریتی پیام گفتگو ${cleanMsgId} در اتاق ${cleanRoomId}`,
      });
    }
    this._persist();
    this._emitChatEvent({
      type: "MESSAGE_DELETED",
      roomId: cleanRoomId,
      messageId: cleanMsgId,
    });
    return {
      ok: true,
      status: 200,
      data: {
        messageId: cleanMsgId,
        deleted: true,
        roomId: cleanRoomId,
        retainedMediaIds,
        softDeletedMediaIds,
        retentionDays,
      },
    };
  }

  forwardChatMessages({ token, sourceMessageIds = [], targetRoomId = "" }) {
    const auth = this.verifyToken(token);
    if (!auth.ok) return auth;
    const ids = Array.isArray(sourceMessageIds)
      ? Array.from(new Set(sourceMessageIds.map((x) => String(x || "").trim()).filter(Boolean))).slice(0, 20)
      : [];
    const cleanTargetRoom = this._canonicalRoomId(targetRoomId);
    if (ids.length === 0 || !cleanTargetRoom) {
      return { ok: false, status: 400, code: "INVALID_FORWARD", message: "پیام‌ها و اتاق مقصد برای هدایت الزامی است." };
    }
    const created = [];
    for (const srcId of ids) {
      const src = (this.state.chatMessages || []).find((m) => m.id === srcId);
      if (!src) continue;
      const srcAccess = this.canAccessChatRoom({ token, roomId: src.roomId });
      if (!srcAccess.ok) {
        return { ok: false, status: 403, code: "SOURCE_ROOM_FORBIDDEN", message: "شما دسترسی به پیام مبدا برای هدایت ندارید." };
      }
      const srcSenderInfo = this._resolveSenderDisplayInfo(src.senderId);
      const fwdFrom = srcSenderInfo.fullName || src.senderName || "عضو MOK";
      const res = this.postChatMessage({
        token,
        roomId: cleanTargetRoom,
        text: src.text || "",
        messageType: src.messageType || src.mediaType || "TEXT",
        attachmentUrl: src.attachmentUrl || src.mediaUrl || "",
        attachmentName: src.attachmentName || "",
        attachmentSizeBytes: src.attachmentSizeBytes || 0,
        attachmentMime: src.attachmentMime || "",
        durationSec: src.durationSec || 0,
        forwardedFromName: fwdFrom,
        linkPreview: src.linkPreview || null,
        attachments: Array.isArray(src.attachments) ? src.attachments : [],
      });
      if (!res.ok) return res;
      created.push(res.data?.message || res.data);
    }
    return { ok: true, status: 201, data: { messages: created } };
  }

  getChatAppearancePreferences({ token }) {
    const auth = this.verifyToken(token);
    if (!auth.ok) return auth;
    const actorKey = auth.audience === "user" ? auth.user.userId : `admin:${auth.admin.username}`;
    const stored = this.state.chatPreferences?.[actorKey] || {};
    return {
      ok: true,
      status: 200,
      data: {
        preferences: {
          themeMode: ["LIGHT", "DARK", "AUTO"].includes(String(stored.themeMode || "").toUpperCase())
            ? String(stored.themeMode).toUpperCase()
            : "AUTO",
          backgroundId: String(stored.backgroundId || "default"),
          customBackgroundUrl: String(stored.customBackgroundUrl || ""),
          patternEnabled: stored.patternEnabled !== false,
          dimAmount: typeof stored.dimAmount === "number" ? Math.min(0.75, Math.max(0, stored.dimAmount)) : 0.15,
          updatedAt: String(stored.updatedAt || ""),
        },
      },
    };
  }

  saveChatAppearancePreferences({ token, preferences = {} }) {
    const auth = this.verifyToken(token);
    if (!auth.ok) return auth;
    const actorKey = auth.audience === "user" ? auth.user.userId : `admin:${auth.admin.username}`;
    const themeRaw = String(preferences.themeMode || "AUTO").trim().toUpperCase();
    const themeMode = ["LIGHT", "DARK", "AUTO"].includes(themeRaw) ? themeRaw : "AUTO";
    const backgroundId = String(preferences.backgroundId || "default").trim().slice(0, 80) || "default";
    const rawCustomUrl = String(preferences.customBackgroundUrl || "").trim().slice(0, 1000);
    const safeCustomUrl = (!rawCustomUrl || rawCustomUrl.startsWith("/api/portal/media/") || isSafePosterImageUrl(rawCustomUrl))
      ? rawCustomUrl
      : "";
    const dimNum = Number(preferences.dimAmount);
    const dimAmount = Number.isFinite(dimNum) ? Math.min(0.75, Math.max(0, dimNum)) : 0.15;
    const nextPref = {
      themeMode,
      backgroundId,
      customBackgroundUrl: safeCustomUrl,
      patternEnabled: preferences.patternEnabled !== false,
      dimAmount,
      updatedAt: new Date(this.nowFn()).toISOString(),
    };
    this.state.chatPreferences = this.state.chatPreferences || {};
    this.state.chatPreferences[actorKey] = nextPref;
    this._persist();
    return { ok: true, status: 200, data: { preferences: nextPref } };
  }

  getChatConfig() {
    const stored = this.state.portalConfig?.mok_chat_config || {};
    const clampCap = (val, max) => {
      const n = Number(val);
      return Number.isFinite(n) && n > 0 ? Math.min(n, max) : max;
    };
    return {
      ok: true,
      status: 200,
      data: {
        maxUploadBytesByCategory: {
          image: clampCap(stored.maxImageBytes, 10 * 1024 * 1024),
          audio: clampCap(stored.maxAudioBytes, 15 * 1024 * 1024),
          video: clampCap(stored.maxVideoBytes, 50 * 1024 * 1024),
          application: clampCap(stored.maxFileBytes, 15 * 1024 * 1024),
          text: clampCap(stored.maxTextBytes, 5 * 1024 * 1024),
        },
        maxGeneralUploadBytes: clampCap(stored.maxGeneralBytes, 50 * 1024 * 1024),
        allowedReactions: ["👍", "❤️", "😂", "😮", "😢", "👏🎉", "🔥", "🙏"],
      },
    };
  }

  async fetchLinkPreview({ token, rawUrl }) {
    const auth = this.verifyToken(token);
    if (!auth.ok) return auth;
    const trimmed = String(rawUrl || "").trim().slice(0, 1000);
    if (!isSafeHttpUrl(trimmed) || !/^https?:\/\//i.test(trimmed)) {
      return { ok: false, status: 400, code: "INVALID_URL", message: "نشانی پیوند باید با http یا https معتبر باشد." };
    }
    let parsed;
    try {
      parsed = new URL(trimmed);
    } catch {
      return { ok: false, status: 400, code: "INVALID_URL", message: "نشانی پیوند نامعتبر است." };
    }
    const hostname = parsed.hostname.toLowerCase();
    const isPrivateIp = (ip) => {
      if (!net.isIP(ip)) return true;
      if (net.isIPv4(ip)) {
        const parts = ip.split(".").map(Number);
        if (parts[0] === 10 || parts[0] === 127 || parts[0] === 0) return true;
        if (parts[0] === 169 && parts[1] === 254) return true;
        if (parts[0] === 172 && parts[1] >= 16 && parts[1] <= 31) return true;
        if (parts[0] === 192 && parts[1] === 168) return true;
        if (parts[0] >= 224) return true;
        return false;
      }
      const lower = ip.toLowerCase();
      return (
        lower === "::1" ||
        lower === "::" ||
        lower.startsWith("fe80:") ||
        lower.startsWith("fc") ||
        lower.startsWith("fd") ||
        lower.startsWith("::ffff:127.") ||
        lower.startsWith("::ffff:10.") ||
        lower.startsWith("::ffff:192.168.") ||
        lower.startsWith("::ffff:169.254.")
      );
    };
    if (
      hostname === "localhost" ||
      hostname.endsWith(".local") ||
      hostname.endsWith(".internal") ||
      (net.isIP(hostname) && isPrivateIp(hostname))
    ) {
      return { ok: false, status: 403, code: "BLOCKED_URL_HOST", message: "پیش‌نمایش برای نشانی‌های داخلی مجاز نیست." };
    }
    try {
      const resolved = await dns.lookup(hostname, { all: true });
      if (!resolved.length || resolved.some((r) => isPrivateIp(r.address))) {
        return { ok: false, status: 403, code: "BLOCKED_URL_HOST", message: "پیش‌نمایش برای نشانی‌های شبکه داخلی مجاز نیست." };
      }
    } catch {
      return {
        ok: true,
        status: 200,
        data: { url: trimmed, domain: hostname, title: hostname, description: "", imageUrl: "" },
      };
    }

    const controller = new AbortController();
    const timer = setTimeout(() => controller.abort(), 3500);
    try {
      const resp = await fetch(parsed.toString(), {
        method: "GET",
        redirect: "manual",
        signal: controller.signal,
        headers: { "User-Agent": "MOK-LinkPreview/1.0", Accept: "text/html,application/xhtml+xml" },
      });
      const contentType = String(resp.headers.get("content-type") || "").toLowerCase();
      if (!resp.ok || !contentType.includes("text/html")) {
        return {
          ok: true,
          status: 200,
          data: { url: trimmed, domain: hostname, title: hostname, description: "", imageUrl: "" },
        };
      }
      const html = (await resp.text()).slice(0, 200_000);
      const extractMeta = (prop) => {
        const re = new RegExp(`<meta[^>]+(?:property|name)=["']${prop}["'][^>]+content=["']([^"']+)["']`, "i");
        const reRev = new RegExp(`<meta[^>]+content=["']([^"']+)["'][^>]+(?:property|name)=["']${prop}["']`, "i");
        return (html.match(re)?.[1] || html.match(reRev)?.[1] || "").replace(/<[^>]*>/g, "").trim();
      };
      const rawTitle = extractMeta("og:title") || extractMeta("twitter:title") || (html.match(/<title[^>]*>([\s\S]*?)<\/title>/i)?.[1] || "");
      const title = rawTitle.replace(/\s+/g, " ").replace(/<[^>]*>/g, "").trim().slice(0, 200) || hostname;
      const description = (extractMeta("og:description") || extractMeta("description")).replace(/\s+/g, " ").trim().slice(0, 320);
      const rawImg = extractMeta("og:image") || extractMeta("twitter:image");
      let imageUrl = "";
      if (rawImg) {
        try {
          const absImg = new URL(rawImg, parsed).toString();
          if (isSafePosterImageUrl(absImg) && /^https?:\/\//i.test(absImg)) imageUrl = absImg.slice(0, 1000);
        } catch {
          imageUrl = "";
        }
      }
      return {
        ok: true,
        status: 200,
        data: { url: trimmed, domain: hostname, title, description, imageUrl },
      };
    } catch {
      return {
        ok: true,
        status: 200,
        data: { url: trimmed, domain: hostname, title: hostname, description: "", imageUrl: "" },
      };
    } finally {
      clearTimeout(timer);
    }
  }

  // --- SECTION 4: LIVE AUDIO CONFERENCE ROOMS (WEBRTC + SFU) ---

  setAudioRoomBroadcaster(fn) {
    this._audioRoomBroadcaster = typeof fn === "function" ? fn : null;
  }

  _emitAudioRoomEvent(roomId, event) {
    if (typeof this._audioRoomBroadcaster === "function") {
      try {
        this._audioRoomBroadcaster(roomId, event);
      } catch {
        // ignore broadcaster listener error
      }
    }
  }

  getAudioRoomIceConfig({ token }) {
    const auth = this.verifyToken(token);
    if (!auth.ok) return auth;
    const actor = buildActorInfo(auth);
    const iceConfig = resolveIceConfigFromEnv(process.env, {
      userId: actor?.userId || "mok_user",
      forLiveKitSfu: false,
    });
    return {
      ok: true,
      status: 200,
      data: {
        iceServers: iceConfig.iceServers,
        iceTransportPolicy: iceConfig.iceTransportPolicy,
        iceConfigSource: iceConfig.iceConfigSource,
        turnConfigured: iceConfig.turnConfigured,
        turnExpiresAt: iceConfig.turnExpiresAt,
      },
    };
  }

  listAudioRooms({ token, sectionType = "", sectionId = "", includeEnded = false }) {
    const auth = this.verifyToken(token);
    if (!auth.ok) return auth;
    const actor = buildActorInfo(auth);
    const filterType = sectionType ? normalizeSectionType(sectionType) : "";
    const filterId = String(sectionId || "").trim();
    const rooms = (this.state.audioRooms || []).filter((r) => {
      if (!includeEnded && String(r.status || "ACTIVE").toUpperCase() === "ENDED") return false;
      if (filterType && normalizeSectionType(r.sectionType) !== filterType) return false;
      if (filterId && String(r.sectionId || "") !== filterId) return false;
      if (String(r.accessLevel || "").toUpperCase() === "ADMINISTRATIVE" && !canManageAudioRoom(actor, r)) {
        return false;
      }
      return true;
    });
    const allParticipants = this.state.audioRoomParticipants || [];
    const formatted = rooms.map((r) =>
      formatAudioRoom(r, allParticipants.filter((p) => p.roomId === r.id))
    );
    return {
      ok: true,
      status: 200,
      data: { rooms: formatted },
    };
  }

  getAudioRoomDetails({ token, roomId }) {
    const auth = this.verifyToken(token);
    if (!auth.ok) return auth;
    const room = (this.state.audioRooms || []).find((r) => r.id === String(roomId || "").trim());
    if (!room) {
      return { ok: false, status: 404, code: "ROOM_NOT_FOUND", message: "اتاق کنفرانس صوتی یافت نشد." };
    }
    const actor = buildActorInfo(auth);
    if (String(room.status || "ACTIVE").toUpperCase() === "ACTIVE") {
      const joinCheck = evaluateRoomJoinAuthorization({
        actor,
        room,
        sectionMemberships: this.state.sectionMemberships || [],
        legacyOrgMemberships: this.state.orgMemberships || [],
      });
      if (!joinCheck.ok) return joinCheck;
    }
    const participants = (this.state.audioRoomParticipants || []).filter((p) => p.roomId === room.id);
    return {
      ok: true,
      status: 200,
      data: { room: formatAudioRoom(room, participants) },
    };
  }

  createAudioRoom({
    token,
    title,
    description = "",
    sectionType = "HALL",
    sectionId = "",
    sectionTitle = "",
    accessLevel = "PUBLIC",
  }) {
    const auth = this.verifyToken(token);
    if (!auth.ok) return auth;
    const actor = buildActorInfo(auth);
    if (!actor || !actor.isAdmin) {
      return {
        ok: false,
        status: 403,
        code: "FORBIDDEN",
        message: "فقط مالک یا مدیران مجاز امکان ایجاد اتاق کنفرانس صوتی زنده را دارند.",
      };
    }
    const cleanType = normalizeSectionType(sectionType) || String(sectionType || "GENERAL").trim().toUpperCase();
    const cleanId = String(sectionId || "").trim().slice(0, 128);
    if (auth.audience === "admin" && cleanType && cleanId && !canAdminManageSection(auth, cleanType, cleanId)) {
      return { ok: false, status: 403, code: "SECTION_FORBIDDEN", message: "شما مدیر مجاز این بخش نیستید." };
    }
    const cleanTitle = String(title || "").trim().slice(0, 160);
    if (cleanTitle.length < 2) {
      return { ok: false, status: 400, code: "INVALID_TITLE", message: "عنوان اتاق کنفرانس صوتی معتبر وارد کنید." };
    }
    const cleanAccess = AUDIO_ROOM_ACCESS_LEVELS.includes(String(accessLevel || "").trim().toUpperCase())
      ? String(accessLevel || "").trim().toUpperCase()
      : "PUBLIC";

    const nowIso = new Date(this.nowFn()).toISOString();
    const roomId = `aroom_${crypto.randomBytes(6).toString("hex")}`;
    const room = {
      id: roomId,
      title: cleanTitle,
      description: String(description || "").trim().slice(0, 1000),
      sectionType: cleanType,
      sectionId: cleanId,
      sectionTitle: String(sectionTitle || cleanId).trim().slice(0, 200),
      accessLevel: cleanAccess,
      status: "ACTIVE",
      ownerUserId: actor.userId,
      ownerName: actor.displayName,
      sfuRoomName: roomId,
      createdAt: nowIso,
      endedAt: "",
      updatedAt: nowIso,
    };
    this.state.audioRooms = this.state.audioRooms || [];
    this.state.audioRooms.unshift(room);

    // Creator automatically joins as room OWNER speaker
    const ownerParticipant = {
      id: `ap_${crypto.randomBytes(6).toString("hex")}`,
      roomId,
      userId: actor.userId,
      displayName: actor.displayName,
      userRole: actor.userRole,
      roomRole: "OWNER",
      canSpeak: true,
      isMicOn: false,
      isServerMuted: false,
      handRaised: false,
      handRaisedAt: "",
      isKicked: false,
      connectionState: "CONNECTED",
      joinedAt: nowIso,
      updatedAt: nowIso,
    };
    this.state.audioRoomParticipants = this.state.audioRoomParticipants || [];
    this.state.audioRoomParticipants.push(ownerParticipant);

    this._recordAuditLog({
      actorUsername: actor.userId,
      actorRole: actor.userRole,
      action: "CREATE_AUDIO_ROOM",
      targetType: `audio_room:${cleanType}`,
      targetId: roomId,
      summary: `ایجاد اتاق کنفرانس صوتی «${cleanTitle}» (${cleanAccess})`,
    });
    this._persist();
    const formatted = formatAudioRoom(room, [ownerParticipant]);
    return {
      ok: true,
      status: 201,
      data: {
        room: formatted,
        participant: formatAudioParticipant(ownerParticipant),
        sfu: buildSfuSessionCredentials({ room, participant: ownerParticipant, tokenSecret: this.tokenSecret, nowMs: this.nowFn() }),
      },
    };
  }

  joinAudioRoom({ token, roomId }) {
    const auth = this.verifyToken(token);
    if (!auth.ok) return auth;
    const actor = buildActorInfo(auth);
    const room = (this.state.audioRooms || []).find((r) => r.id === String(roomId || "").trim());
    const check = evaluateRoomJoinAuthorization({
      actor,
      room,
      sectionMemberships: this.state.sectionMemberships || [],
      legacyOrgMemberships: this.state.orgMemberships || [],
    });
    if (!check.ok) return check;

    this.state.audioRoomParticipants = this.state.audioRoomParticipants || [];
    let participant = this.state.audioRoomParticipants.find(
      (p) => p.roomId === room.id && p.userId === actor.userId
    );
    if (participant?.isKicked) {
      return { ok: false, status: 403, code: "ROOM_KICKED", message: "شما توسط مدیر از این اتاق صوتی خارج شده‌اید." };
    }
    const nowIso = new Date(this.nowFn()).toISOString();
    const isOwner = room.ownerUserId === actor.userId;
    const isMod = isOwner || check.isModerator;

    if (!participant) {
      participant = {
        id: `ap_${crypto.randomBytes(6).toString("hex")}`,
        roomId: room.id,
        userId: actor.userId,
        displayName: actor.displayName,
        userRole: actor.userRole,
        roomRole: isOwner ? "OWNER" : isMod ? "MODERATOR" : "LISTENER",
        canSpeak: Boolean(isMod),
        isMicOn: false,
        isServerMuted: false,
        handRaised: false,
        handRaisedAt: "",
        isKicked: false,
        connectionState: "CONNECTED",
        joinedAt: nowIso,
        updatedAt: nowIso,
      };
      this.state.audioRoomParticipants.push(participant);
    } else {
      participant.connectionState = "CONNECTED";
      participant.updatedAt = nowIso;
    }

    this._persist();
    const participants = this.state.audioRoomParticipants.filter((p) => p.roomId === room.id);
    const formattedRoom = formatAudioRoom(room, participants);
    const formattedParticipant = formatAudioParticipant(participant);
    this._emitAudioRoomEvent(room.id, { type: "PARTICIPANT_JOINED", room: formattedRoom, participant: formattedParticipant });
    return {
      ok: true,
      status: 200,
      data: {
        room: formattedRoom,
        participant: formattedParticipant,
        sfu: buildSfuSessionCredentials({ room, participant: formattedParticipant, tokenSecret: this.tokenSecret, nowMs: this.nowFn() }),
      },
    };
  }

  leaveAudioRoom({ token, roomId }) {
    const auth = this.verifyToken(token);
    if (!auth.ok) return auth;
    const actor = buildActorInfo(auth);
    const room = (this.state.audioRooms || []).find((r) => r.id === String(roomId || "").trim());
    if (!room) {
      return { ok: false, status: 404, code: "ROOM_NOT_FOUND", message: "اتاق صوتی یافت نشد." };
    }
    this.state.audioRoomParticipants = (this.state.audioRoomParticipants || []).filter(
      (p) => !(p.roomId === room.id && p.userId === actor.userId && !p.isKicked)
    );
    this._persist();
    const participants = this.state.audioRoomParticipants.filter((p) => p.roomId === room.id);
    const formattedRoom = formatAudioRoom(room, participants);
    this._emitAudioRoomEvent(room.id, { type: "PARTICIPANT_LEFT", userId: actor.userId, room: formattedRoom });
    return { ok: true, status: 200, data: { left: true, room: formattedRoom } };
  }

  requestToSpeakInAudioRoom({ token, roomId, raised = true }) {
    const auth = this.verifyToken(token);
    if (!auth.ok) return auth;
    const actor = buildActorInfo(auth);
    const room = (this.state.audioRooms || []).find((r) => r.id === String(roomId || "").trim());
    if (!room || String(room.status || "ACTIVE").toUpperCase() === "ENDED") {
      return { ok: false, status: 404, code: "ROOM_NOT_ACTIVE", message: "این اتاق صوتی فعال نیست." };
    }
    const participant = (this.state.audioRoomParticipants || []).find(
      (p) => p.roomId === room.id && p.userId === actor.userId && !p.isKicked
    );
    if (!participant) {
      return { ok: false, status: 403, code: "NOT_IN_ROOM", message: "ابتدا وارد اتاق صوتی شوید." };
    }
    const nowIso = new Date(this.nowFn()).toISOString();
    participant.handRaised = Boolean(raised);
    participant.handRaisedAt = raised ? nowIso : "";
    participant.updatedAt = nowIso;
    this._persist();
    const participants = this.state.audioRoomParticipants.filter((p) => p.roomId === room.id);
    const formattedRoom = formatAudioRoom(room, participants);
    this._emitAudioRoomEvent(room.id, {
      type: "HAND_RAISED_UPDATED",
      userId: actor.userId,
      handRaised: participant.handRaised,
      room: formattedRoom,
    });
    return {
      ok: true,
      status: 200,
      data: { room: formattedRoom, participant: formatAudioParticipant(participant) },
    };
  }

  updateAudioRoomMicState({ token, roomId, micOn = false }) {
    const auth = this.verifyToken(token);
    if (!auth.ok) return auth;
    const actor = buildActorInfo(auth);
    const room = (this.state.audioRooms || []).find((r) => r.id === String(roomId || "").trim());
    if (!room || String(room.status || "ACTIVE").toUpperCase() === "ENDED") {
      return { ok: false, status: 404, code: "ROOM_NOT_ACTIVE", message: "این اتاق صوتی فعال نیست." };
    }
    const participant = (this.state.audioRoomParticipants || []).find(
      (p) => p.roomId === room.id && p.userId === actor.userId && !p.isKicked
    );
    if (!participant) {
      return { ok: false, status: 403, code: "NOT_IN_ROOM", message: "ابتدا وارد اتاق صوتی شوید." };
    }
    if (Boolean(micOn) && (!participant.canSpeak || participant.isServerMuted)) {
      return {
        ok: false,
        status: 403,
        code: "MIC_RESTRICTED",
        message: participant.isServerMuted
          ? "میکروفون شما توسط مدیر اتاق بسته شده است."
          : "شما در حالت شنونده هستید و برای صحبت باید اجازه صحبت دریافت کنید.",
      };
    }
    participant.isMicOn = Boolean(micOn) && participant.canSpeak && !participant.isServerMuted;
    participant.updatedAt = new Date(this.nowFn()).toISOString();
    this._persist();
    const participants = this.state.audioRoomParticipants.filter((p) => p.roomId === room.id);
    const formattedRoom = formatAudioRoom(room, participants);
    const formattedParticipant = formatAudioParticipant(participant);
    this._emitAudioRoomEvent(room.id, {
      type: "MIC_STATE_UPDATED",
      userId: actor.userId,
      isMicOn: formattedParticipant.isMicOn,
      room: formattedRoom,
    });
    return { ok: true, status: 200, data: { room: formattedRoom, participant: formattedParticipant } };
  }

  async moderateAudioRoomParticipant({ token, roomId, targetUserId = "", action }) {
    const auth = this.verifyToken(token);
    if (!auth.ok) return auth;
    const actor = buildActorInfo(auth);
    const room = (this.state.audioRooms || []).find((r) => r.id === String(roomId || "").trim());
    if (!room) {
      return { ok: false, status: 404, code: "ROOM_NOT_FOUND", message: "اتاق صوتی یافت نشد." };
    }
    if (!canManageAudioRoom(actor, room)) {
      return { ok: false, status: 403, code: "MODERATOR_REQUIRED", message: "تنها مالک یا مدیر اتاق مجاز به مدیریت شرکت‌کنندگان است." };
    }
    const cleanAction = String(action || "").trim().toUpperCase();
    if (!AUDIO_MODERATION_ACTIONS.includes(cleanAction)) {
      return { ok: false, status: 400, code: "INVALID_ACTION", message: "عملیات مدیریتی اتاق صوتی معتبر نیست." };
    }

    const nowIso = new Date(this.nowFn()).toISOString();
    this.state.audioRoomParticipants = this.state.audioRoomParticipants || [];

    if (cleanAction === "END_ROOM") {
      room.status = "ENDED";
      room.endedAt = nowIso;
      room.updatedAt = nowIso;
      for (const p of this.state.audioRoomParticipants) {
        if (p.roomId === room.id) {
          p.isMicOn = false;
          p.updatedAt = nowIso;
        }
      }
      this._persist();
      await syncLiveKitParticipantPermissions({ roomName: room.sfuRoomName, endRoom: true });
      const formattedRoom = formatAudioRoom(room, this.state.audioRoomParticipants.filter((p) => p.roomId === room.id));
      this._emitAudioRoomEvent(room.id, { type: "ROOM_ENDED", room: formattedRoom });
      return { ok: true, status: 200, data: { room: formattedRoom } };
    }

    const cleanTargetId = String(targetUserId || "").trim();
    const target = this.state.audioRoomParticipants.find(
      (p) => p.roomId === room.id && p.userId === cleanTargetId && !p.isKicked
    );
    if (!target) {
      return { ok: false, status: 404, code: "PARTICIPANT_NOT_FOUND", message: "شرکت‌کننده در اتاق یافت نشد." };
    }

    if (cleanAction === "APPROVE_SPEAK") {
      target.canSpeak = true;
      target.isServerMuted = false;
      target.handRaised = false;
      target.handRaisedAt = "";
      if (target.roomRole === "LISTENER") target.roomRole = "SPEAKER";
      await syncLiveKitParticipantPermissions({ roomName: room.sfuRoomName, identity: target.userId, canPublish: true });
    } else if (cleanAction === "DENY_SPEAK") {
      target.handRaised = false;
      target.handRaisedAt = "";
      target.canSpeak = false;
      target.isMicOn = false;
      if (target.roomRole === "SPEAKER") target.roomRole = "LISTENER";
      await syncLiveKitParticipantPermissions({ roomName: room.sfuRoomName, identity: target.userId, canPublish: false });
    } else if (cleanAction === "MUTE") {
      target.isServerMuted = true;
      target.isMicOn = false;
      await syncLiveKitParticipantPermissions({ roomName: room.sfuRoomName, identity: target.userId, canPublish: false });
    } else if (cleanAction === "UNMUTE") {
      target.isServerMuted = false;
      await syncLiveKitParticipantPermissions({ roomName: room.sfuRoomName, identity: target.userId, canPublish: target.canSpeak });
    } else if (cleanAction === "REVOKE_SPEAK") {
      target.canSpeak = false;
      target.isMicOn = false;
      target.handRaised = false;
      target.handRaisedAt = "";
      if (target.roomRole === "SPEAKER") target.roomRole = "LISTENER";
      await syncLiveKitParticipantPermissions({ roomName: room.sfuRoomName, identity: target.userId, canPublish: false });
    } else if (cleanAction === "KICK") {
      target.isKicked = true;
      target.canSpeak = false;
      target.isMicOn = false;
      target.handRaised = false;
      await syncLiveKitParticipantPermissions({ roomName: room.sfuRoomName, identity: target.userId, kick: true });
    }
    target.updatedAt = nowIso;
    this._persist();

    const participants = this.state.audioRoomParticipants.filter((p) => p.roomId === room.id);
    const formattedRoom = formatAudioRoom(room, participants);
    const formattedTarget = formatAudioParticipant(target);
    this._emitAudioRoomEvent(room.id, {
      type: cleanAction === "KICK" ? "PARTICIPANT_KICKED" : "PARTICIPANT_UPDATED",
      action: cleanAction,
      targetUserId: target.userId,
      participant: formattedTarget,
      room: formattedRoom,
    });
    return {
      ok: true,
      status: 200,
      data: {
        room: formattedRoom,
        participant: formattedTarget,
      },
    };
  }

  // --- PERSISTENT MEDIA METADATA REGISTRY, RETENTION & COORDINATED BACKUPS ---

  registerMediaRecord({
    mediaData,
    uploaderUserId = "",
    uploaderPublicUsername = "",
    visibility = "public",
    scopeId = "",
    roomId = "",
    ticketId = "",
    messageId = "",
    idempotencyKey = "",
  }) {
    if (!mediaData || !mediaData.id) return null;
    this.state.mediaFiles = this.state.mediaFiles || {};
    const nowIso = new Date(this.nowFn()).toISOString();
    const mime = String(mediaData.mimeType || "application/octet-stream").toLowerCase();
    const fileType = mime.startsWith("image/")
      ? "image"
      : mime.startsWith("audio/")
        ? "audio"
        : mime.startsWith("video/")
          ? "video"
          : (mime.includes("pdf") || mime.includes("word") || mime.includes("excel") || mime.includes("spreadsheet") || mime.includes("powerpoint") || mime.includes("csv") || mime.includes("rtf"))
            ? "document"
            : mime.startsWith("text/")
              ? "text"
              : "other";
    const existing = this.state.mediaFiles[mediaData.id] || {};
    const record = {
      id: mediaData.id,
      originalName: String(mediaData.originalName || existing.originalName || mediaData.id).slice(0, 160),
      fileType,
      mimeType: mime,
      sizeBytes: Math.max(0, Number(mediaData.sizeBytes ?? existing.sizeBytes ?? 0)),
      storageKey: String(mediaData.storageKey || mediaData.id),
      uploaderUserId: String(uploaderUserId || existing.uploaderUserId || ""),
      uploaderPublicUsername: String(uploaderPublicUsername || existing.uploaderPublicUsername || ""),
      messageId: String(messageId || existing.messageId || ""),
      roomId: String(roomId ? this._canonicalRoomId(roomId) : existing.roomId || ""),
      ticketId: String(ticketId || existing.ticketId || ""),
      visibility: String(visibility || existing.visibility || "public"),
      scopeId: String(scopeId || existing.scopeId || ""),
      uploadStatus: String(mediaData.uploadStatus || "COMPLETED"),
      sha256: String(mediaData.sha256 || existing.sha256 || ""),
      idempotencyKey: String(idempotencyKey || existing.idempotencyKey || ""),
      linkedMessageIds: Array.isArray(existing.linkedMessageIds) ? existing.linkedMessageIds : [],
      uploadedAt: String(mediaData.uploadedAt || existing.uploadedAt || nowIso),
      updatedAt: nowIso,
      deletedAt: "",
      purgeAfterIso: "",
      restoredAt: String(existing.restoredAt || ""),
    };
    this.state.mediaFiles[mediaData.id] = record;
    this._persist();
    return record;
  }

  findMediaByIdempotencyKey({ idempotencyKey, uploaderUserId = "", scopeId = "" }) {
    const cleanKey = String(idempotencyKey || "").trim();
    if (!cleanKey) return null;
    for (const rec of Object.values(this.state.mediaFiles || {})) {
      if (!rec || rec.deletedAt || rec.uploadStatus !== "COMPLETED") continue;
      if (rec.idempotencyKey !== cleanKey) continue;
      if (uploaderUserId && rec.uploaderUserId && rec.uploaderUserId !== uploaderUserId) continue;
      if (scopeId && rec.scopeId && rec.scopeId !== scopeId) continue;
      return rec;
    }
    return null;
  }

  formatMediaMetadataForViewer(record, { viewerActorId = "", isMgmtViewer = false } = {}) {
    if (!record) return null;
    const isOwner = Boolean(viewerActorId && record.uploaderUserId && record.uploaderUserId === viewerActorId);
    const showInternal = isMgmtViewer || isOwner;
    return {
      id: record.id,
      originalName: record.originalName,
      fileType: record.fileType,
      mimeType: record.mimeType,
      sizeBytes: record.sizeBytes,
      sha256: record.sha256 || "",
      uploadStatus: record.uploadStatus || "COMPLETED",
      visibility: record.visibility || "public",
      roomId: record.roomId || "",
      messageId: record.messageId || "",
      ticketId: record.ticketId || "",
      uploadedAt: record.uploadedAt || "",
      uploaderPublicUsername: record.uploaderPublicUsername || "",
      isMine: isOwner,
      ...(showInternal
        ? {
            uploaderUserId: record.uploaderUserId || "",
            storageKey: record.storageKey || record.id,
            scopeId: record.scopeId || "",
            deletedAt: record.deletedAt || "",
            purgeAfterIso: record.purgeAfterIso || "",
          }
        : {}),
    };
  }

  canAccessMediaRecord({ token = "", meta = null }) {
    const cleanMeta = meta || { visibility: "public", scopeId: "" };
    const vis = String(cleanMeta.visibility || "public").trim();
    if (vis === "public" || vis === "profile_photo") {
      return { ok: true, status: 200, data: { visibility: vis, actorId: "" } };
    }
    if (!token) {
      return { ok: false, status: 403, code: "MEDIA_ACCESS_DENIED", message: "دسترسی به این فایل خصوصی مجاز نیست." };
    }
    if (vis === "ticket") {
      const ticketAccess = this.canAccessSupportTicket({ token, ticketId: cleanMeta.scopeId || cleanMeta.ticketId || "" });
      if (!ticketAccess.ok) {
        return { ok: false, status: 403, code: "MEDIA_ACCESS_DENIED", message: "فقط صاحب تیکت یا تیم پشتیبانی به فایل تیکت دسترسی دارد." };
      }
      return ticketAccess;
    }
    if (vis === "room") {
      const roomAccess = this.canAccessChatRoom({ token, roomId: cleanMeta.scopeId || cleanMeta.roomId || "" });
      if (!roomAccess.ok) {
        return { ok: false, status: 403, code: "MEDIA_ACCESS_DENIED", message: "دسترسی به فایل اتاق گفتگو مجاز نیست." };
      }
      return roomAccess;
    }
    if (vis === "private_owner") {
      const auth = this.verifyToken(token);
      if (!auth.ok) {
        return { ok: false, status: 403, code: "MEDIA_ACCESS_DENIED", message: "احراز هویت برای دریافت این فایل الزامی است." };
      }
      const viewerActorId = auth.audience === "user"
        ? (auth.user?.userId || auth.user?.id || "")
        : `admin:${auth.admin?.username || ""}`;
      const isOwnerViewer = Boolean(viewerActorId && cleanMeta.ownerUserId && viewerActorId === cleanMeta.ownerUserId);
      const isHighAdmin = auth.audience === "admin" && auth.admin?.role === "Owner";
      if (!isOwnerViewer && !isHighAdmin) {
        return { ok: false, status: 403, code: "MEDIA_ACCESS_DENIED", message: "این فایل خصوصی متعلق به کاربر دیگری است." };
      }
      return { ok: true, status: 200, data: { actorId: viewerActorId, isOwnerViewer } };
    }
    if (vis === "request_attachment") {
      const reqAdminAuth = this.requireActiveAdmin(token, { requiredPermission: "REQUESTS" });
      if (!reqAdminAuth.ok) {
        return { ok: false, status: 403, code: "MEDIA_ACCESS_DENIED", message: "فقط کارشناسان مجاز بخش درخواست‌ها به فایل‌های پیوست دسترسی دارند." };
      }
      return { ok: true, status: 200, data: { actorId: `admin:${reqAdminAuth.admin.username}`, visibility: vis } };
    }
    return { ok: false, status: 403, code: "MEDIA_ACCESS_DENIED", message: "دسترسی به این فایل مجاز نیست." };
  }

  canActorStillAccessSignedMedia({ actorScope = "", meta = null }) {
    const cleanActor = String(actorScope || "").trim();
    const cleanMeta = meta || { visibility: "public", scopeId: "" };
    const vis = String(cleanMeta.visibility || "public").trim();
    if (vis === "public" || vis === "profile_photo") return true;
    if (vis === "ticket" && !cleanActor) {
      const legacyTicket = (this.state.tickets || []).find((x) => x && x.id === (cleanMeta.scopeId || cleanMeta.ticketId));
      return Boolean(legacyTicket && !legacyTicket.isDeleted);
    }
    if (!cleanActor) return false;

    if (cleanActor.startsWith("admin:")) {
      const uname = cleanActor.slice(6).toLowerCase();
      const adm = this.state.admins?.[uname];
      const admStatus = adm ? normalizeAdminAccountStatus(adm.accountStatus || adm.membershipStatus, adm.isRevoked) : "INACTIVE";
      if (!adm || adm.isDeleted || adm.isRevoked || adm.active === false || admStatus === "SUSPENDED" || admStatus === "INACTIVE") return false;
      if (vis === "ticket") {
        const t = (this.state.tickets || []).find((x) => x && x.id === (cleanMeta.scopeId || cleanMeta.ticketId));
        if (t && t.isDeleted) return false;
        return canAdminManageTickets(adm);
      }
      if (vis === "room") {
        const roomId = this._canonicalRoomId(cleanMeta.scopeId || cleanMeta.roomId || "");
        const room = (this.state.chatRooms || []).find((r) => r.id === roomId);
        if (roomId === "room_mok_team_forum" || room?.roomType === "TEAM_FORUM" || room?.roomType === "MANAGEMENT") {
          return this._canAccessTeamForum({ ok: true, audience: "admin", admin: adm });
        }
        if (isManagerChatRoomId(roomId)) {
          const ctx = socialSpaces.getSocialSpaceRoleForRoom(this, { ok: true, audience: "admin", admin: adm }, roomId);
          return Boolean(ctx && !ctx.malformed && ctx.permissions.canAccessManagerChat);
        }
        return true;
      }
      if (vis === "private_owner") {
        return cleanActor === cleanMeta.ownerUserId || adm.role === "Owner";
      }
      return false;
    }

    const user = this._findUser(cleanActor);
    if (!user || user.isDeleted || user.isRevoked || user.active === false) return false;
    const fakeAuth = { ok: true, audience: "user", user };
    if (vis === "ticket") {
      const t = (this.state.tickets || []).find((x) => x && !x.isDeleted && x.id === (cleanMeta.scopeId || cleanMeta.ticketId));
      if (!t) return false;
      const isAdminSupport = (user.role === "Owner" || user.role === "Admin") && user.phoneVerified;
      return isAdminSupport || t.userId === user.userId;
    }
    if (vis === "room") {
      const roomId = this._canonicalRoomId(cleanMeta.scopeId || cleanMeta.roomId || "");
      const room = (this.state.chatRooms || []).find((r) => r.id === roomId);
      const roomType = String(room?.roomType || "").toUpperCase();
      const isMgmtUser = (user.role === "Owner" || user.role === "Admin") && Boolean(user.phoneVerified);
      if (roomId === "room_mok_team_forum" || roomType === "TEAM_FORUM" || roomType === "MANAGEMENT") {
        return this._canAccessTeamForum(fakeAuth);
      }
      if (isManagerChatRoomId(roomId)) {
        const ctx = socialSpaces.getSocialSpaceRoleForRoom(this, fakeAuth, roomId);
        return Boolean(ctx && !ctx.malformed && ctx.permissions.canAccessManagerChat);
      }
      const spaceCtx = socialSpaces.getSocialSpaceRoleForRoom(this, fakeAuth, roomId);
      if (spaceCtx && !spaceCtx.malformed && spaceCtx.blockInfo && spaceCtx.role !== COMMUNITY_ROLES.MAIN_ADMIN) {
        return false;
      }
      if (room && (roomType === "GROUP" || roomType === "DIRECT")) {
        return isMgmtUser || room.createdBy === user.userId || (Array.isArray(room.memberIds) && room.memberIds.includes(user.userId));
      }
      const sectionReq = this._resolveRoomSectionRequirement(roomId, room);
      if (sectionReq) {
        return Boolean(spaceCtx?.permissions?.canReadPublicChat) || this._hasActiveHouseOrClubAccess(fakeAuth, sectionReq);
      }
      return true;
    }
    if (vis === "private_owner") {
      return user.userId === cleanMeta.ownerUserId;
    }
    return false;
  }

  getMediaMetadata({ token, mediaId, mediaStore = null }) {
    const auth = this.verifyToken(token);
    if (!auth.ok) return auth;
    const cleanId = path.basename(String(mediaId || "").trim());
    if (!cleanId) {
      return { ok: false, status: 400, code: "INVALID_MEDIA_ID", message: "شناسه فایل نامعتبر است." };
    }
    const dbRec = this.state.mediaFiles?.[cleanId] || null;
    const diskMedia = mediaStore ? mediaStore.readMediaById(cleanId) : null;
    if (!dbRec && !diskMedia) {
      return { ok: false, status: 404, code: "MEDIA_NOT_FOUND", message: "فایل یافت نشد." };
    }
    const effectiveMeta = {
      visibility: dbRec?.visibility || diskMedia?.meta?.visibility || "public",
      scopeId: dbRec?.scopeId || diskMedia?.meta?.scopeId || "",
      ownerUserId: dbRec?.uploaderUserId || diskMedia?.meta?.ownerUserId || "",
      roomId: dbRec?.roomId || diskMedia?.meta?.roomId || "",
      ticketId: dbRec?.ticketId || diskMedia?.meta?.ticketId || "",
    };
    const access = this.canAccessMediaRecord({ token, meta: effectiveMeta });
    if (!access.ok) return access;
    const viewerActorId = auth.audience === "user" ? auth.user.userId : `admin:${auth.admin.username}`;
    const isMgmtViewer = auth.audience === "admin" || (["Owner", "Admin"].includes(auth.user?.role) && auth.user?.phoneVerified);
    const merged = dbRec || {
      id: cleanId,
      originalName: diskMedia?.meta?.originalName || cleanId,
      fileType: "other",
      mimeType: diskMedia?.mimeType || "application/octet-stream",
      sizeBytes: diskMedia?.buffer?.length || 0,
      storageKey: cleanId,
      uploaderUserId: diskMedia?.meta?.ownerUserId || "",
      uploaderPublicUsername: "",
      messageId: "",
      roomId: effectiveMeta.roomId,
      ticketId: effectiveMeta.ticketId,
      visibility: effectiveMeta.visibility,
      scopeId: effectiveMeta.scopeId,
      uploadStatus: "COMPLETED",
      sha256: diskMedia?.sha256 || "",
      uploadedAt: diskMedia?.meta?.uploadedAt || "",
    };
    return {
      ok: true,
      status: 200,
      data: {
        media: this.formatMediaMetadataForViewer(merged, { viewerActorId, isMgmtViewer }),
      },
    };
  }

  issueAuthorizedMediaDownloadUrl({ token, mediaId, mediaStore, ttlMs = 10 * 60 * 1000 }) {
    const auth = this.verifyToken(token);
    if (!auth.ok) return auth;
    if (!mediaStore) {
      return { ok: false, status: 500, code: "MEDIA_STORE_UNAVAILABLE", message: "سرویس فایل در دسترس نیست." };
    }
    const cleanId = path.basename(String(mediaId || "").trim());
    const media = mediaStore.readMediaById(cleanId);
    if (!media) {
      return { ok: false, status: 404, code: "MEDIA_NOT_FOUND", message: "فایل یافت نشد." };
    }
    const dbRec = this.state.mediaFiles?.[cleanId];
    if (dbRec?.deletedAt) {
      return { ok: false, status: 410, code: "MEDIA_DELETED", message: "این فایل در صف بازیابی/حذف قرار دارد." };
    }
    const effectiveMeta = {
      visibility: dbRec?.visibility || media.meta?.visibility || "public",
      scopeId: dbRec?.scopeId || media.meta?.scopeId || "",
      ownerUserId: dbRec?.uploaderUserId || media.meta?.ownerUserId || "",
      roomId: dbRec?.roomId || media.meta?.roomId || "",
      ticketId: dbRec?.ticketId || media.meta?.ticketId || "",
    };
    const access = this.canAccessMediaRecord({ token, meta: effectiveMeta });
    if (!access.ok) return access;
    const actorScope = auth.audience === "user" ? auth.user.userId : `admin:${auth.admin.username}`;
    const signedUrl = mediaStore.signMediaQuery(cleanId, ttlMs, actorScope);
    return {
      ok: true,
      status: 200,
      data: {
        id: cleanId,
        signedUrl,
        expiresInMs: Math.max(30_000, Number(ttlMs) || 600_000),
      },
    };
  }

  _resolveBackupBaseDir(mediaStore = null) {
    if (process.env.MOK_BACKUP_DIR) return path.resolve(process.env.MOK_BACKUP_DIR);
    if (this.storePath) return path.join(path.dirname(this.storePath), "backups");
    if (mediaStore?.rootDir) return path.join(path.dirname(mediaStore.rootDir), "backups");
    return path.resolve("./data/backups");
  }

  getStorageHealth({ token, mediaStore = null }) {
    const auth = this.requireActiveAdmin(token, "MEDIA");
    if (!auth.ok) return auth;
    const mediaHealth = mediaStore ? mediaStore.getStorageHealth() : null;
    const allDbMedia = Object.values(this.state.mediaFiles || {});
    const activeDbCount = allDbMedia.filter((m) => !m.deletedAt && m.uploadStatus === "COMPLETED").length;
    const softDeletedDbCount = allDbMedia.filter((m) => Boolean(m.deletedAt)).length;
    const dbFileExists = this.pgStore ? false : (this.storePath ? fs.existsSync(this.storePath) : false);
    const dbFileBytes = dbFileExists ? fs.statSync(this.storePath).size : 0;
    return {
      ok: true,
      status: 200,
      data: {
        database: {
          storageMode: this.pgStore ? "postgresql" : (this.storePath ? "local-json" : "memory"),
          postgresConnected: Boolean(this.pgStore && this._pgInitialized),
          pendingPersistCount: this._pendingPersistCount || 0,
          lastPersistMeta: this._lastPersistMeta || null,
          lastSnapshotMeta: this._lastSnapshotMeta || null,
          storePathConfigured: Boolean(this.storePath),
          dbFileExists,
          dbFileBytes,
          registeredMediaCount: activeDbCount,
          softDeletedMediaCount: softDeletedDbCount,
          retentionPolicy: this.state.mediaRetentionPolicy || { retentionDays: 30, softDeleteEnabled: true },
        },
        mediaStorage: mediaHealth,
        backupCount: Array.isArray(this.state.mediaBackups) ? this.state.mediaBackups.length : 0,
        lastBackup: (this.state.mediaBackups || [])[0] || null,
      },
    };
  }

  createSystemBackup({ token, mediaStore, reason = "MANUAL" }) {
    const auth = this.requireActiveAdmin(token, "MEDIA");
    if (!auth.ok) return auth;
    if (!mediaStore) {
      return { ok: false, status: 500, code: "MEDIA_STORE_UNAVAILABLE", message: "سرویس ذخیره فایل در دسترس نیست." };
    }
    const actorUsername = auth.admin?.username || auth.user?.publicUsername || "admin";
    const backupRoot = this._resolveBackupBaseDir(mediaStore);
    const backupId = `bkp_${this.nowFn()}_${crypto.randomBytes(4).toString("hex")}`;
    const backupDir = path.join(backupRoot, backupId);
    const backupMediaDir = path.join(backupDir, "media");
    const storeSnapshotPath = path.join(backupDir, "store-snapshot.json");
    const manifestPath = path.join(backupDir, "manifest.json");

    try {
      this._persist();
      fs.mkdirSync(backupDir, { recursive: true });
      const stateJson = JSON.stringify(this.state, null, 2);
      const dbChecksumSha256 = crypto.createHash("sha256").update(stateJson, "utf8").digest("hex");
      const tmpStore = `${storeSnapshotPath}.tmp`;
      fs.writeFileSync(tmpStore, stateJson, { mode: 0o600 });
      fs.renameSync(tmpStore, storeSnapshotPath);

      const mediaExport = mediaStore.exportMediaBackupToDir(backupMediaDir);
      const createdAt = new Date(this.nowFn()).toISOString();
      const backupMeta = {
        id: backupId,
        createdAt,
        createdBy: actorUsername,
        reason: String(reason || "MANUAL").slice(0, 80),
        dbChecksumSha256,
        mediaFileCount: mediaExport.fileCount,
        mediaTotalBytes: mediaExport.totalBytes,
        status: "VERIFIED",
        manifest: mediaExport.manifest,
      };
      const tmpManifest = `${manifestPath}.tmp`;
      fs.writeFileSync(tmpManifest, JSON.stringify(backupMeta, null, 2), { mode: 0o600 });
      fs.renameSync(tmpManifest, manifestPath);

      this.state.mediaBackups = this.state.mediaBackups || [];
      this.state.mediaBackups.unshift({
        id: backupMeta.id,
        createdAt: backupMeta.createdAt,
        createdBy: backupMeta.createdBy,
        reason: backupMeta.reason,
        dbChecksumSha256: backupMeta.dbChecksumSha256,
        mediaFileCount: backupMeta.mediaFileCount,
        mediaTotalBytes: backupMeta.mediaTotalBytes,
        status: backupMeta.status,
      });
      if (this.state.mediaBackups.length > 50) {
        this.state.mediaBackups = this.state.mediaBackups.slice(0, 50);
      }
      this._recordAuditLog({
        actorUsername,
        actorRole: auth.admin?.role || "Admin",
        action: "CREATE_SYSTEM_BACKUP",
        targetType: "system_backup",
        targetId: backupId,
        summary: `پشتیبان‌گیری هماهنگ پایگاه داده و ${mediaExport.fileCount} فایل رسانه با شناسه ${backupId}`,
      });
      this._persist();
      return { ok: true, status: 201, data: { backup: backupMeta } };
    } catch (err) {
      this._recordAuditLog({
        actorUsername,
        actorRole: auth.admin?.role || "Admin",
        action: "CREATE_SYSTEM_BACKUP_FAILED",
        targetType: "system_backup",
        targetId: backupId,
        summary: `خطا در پشتیبان‌گیری هماهنگ: ${err.message}`,
      });
      this._persist();
      return { ok: false, status: 500, code: "BACKUP_FAILED", message: `پشتیبان‌گیری با خطا مواجه شد: ${err.message}` };
    }
  }

  listSystemBackups({ token, mediaStore = null }) {
    const auth = this.requireActiveAdmin(token, "MEDIA");
    if (!auth.ok) return auth;
    const backupRoot = this._resolveBackupBaseDir(mediaStore);
    const onDisk = [];
    if (fs.existsSync(backupRoot)) {
      for (const entry of fs.readdirSync(backupRoot)) {
        const mf = path.join(backupRoot, entry, "manifest.json");
        if (!fs.existsSync(mf)) continue;
        try {
          const parsed = JSON.parse(fs.readFileSync(mf, "utf8"));
          onDisk.push({
            id: parsed.id || entry,
            createdAt: parsed.createdAt || "",
            createdBy: parsed.createdBy || "",
            reason: parsed.reason || "",
            dbChecksumSha256: parsed.dbChecksumSha256 || "",
            mediaFileCount: Number(parsed.mediaFileCount || 0),
            mediaTotalBytes: Number(parsed.mediaTotalBytes || 0),
            status: parsed.status || "VERIFIED",
          });
        } catch {}
      }
    }
    onDisk.sort((a, b) => String(b.createdAt).localeCompare(String(a.createdAt)));
    return { ok: true, status: 200, data: { backups: onDisk } };
  }

  restoreSystemBackup({ token, backupId, mediaStore }) {
    const auth = this.requireActiveAdmin(token, "MEDIA");
    if (!auth.ok) return auth;

    if (!mediaStore || !mediaStore.rootDir) {
      return {
        ok: false,
        status: 500,
        code: "MEDIA_STORE_UNAVAILABLE",
        message: "سرویس فایل در دسترس نیست."
      };
    }

    const cleanBackupId = path.basename(String(backupId || "").trim());

    if (
      !cleanBackupId ||
      !/^[a-zA-Z0-9_-]{6,80}$/.test(cleanBackupId)
    ) {
      return {
        ok: false,
        status: 400,
        code: "INVALID_BACKUP_ID",
        message: "شناسه نسخه پشتیبان نامعتبر است."
      };
    }

    const backupRoot = this._resolveBackupBaseDir(mediaStore);
    const backupDir = path.join(backupRoot, cleanBackupId);
    const manifestPath = path.join(backupDir, "manifest.json");
    const snapshotPath = path.join(backupDir, "store-snapshot.json");
    const mediaBackupDir = path.join(backupDir, "media");

    let emergencyDir = null;
    let previousState = null;
    let mediaChanged = false;
    let databaseExisted = false;
    let databaseChanged = false;

    try {
      if (
        !fs.existsSync(manifestPath) ||
        !fs.existsSync(snapshotPath) ||
        !fs.statSync(backupDir).isDirectory()
      ) {
        return {
          ok: false,
          status: 404,
          code: "BACKUP_NOT_FOUND",
          message: "نسخه پشتیبان مورد نظر یافت نشد."
        };
      }

      const manifest = JSON.parse(
        fs.readFileSync(manifestPath, "utf8")
      );

      if (
        !manifest ||
        typeof manifest !== "object" ||
        (manifest.id && manifest.id !== cleanBackupId) ||
        !Array.isArray(manifest.manifest)
      ) {
        return {
          ok: false,
          status: 422,
          code: "BACKUP_MANIFEST_INVALID",
          message: "ساختار سند نسخه پشتیبان معتبر نیست."
        };
      }

      const rawSnapshot = fs.readFileSync(snapshotPath, "utf8");
      const snapshotSha = crypto
        .createHash("sha256")
        .update(rawSnapshot, "utf8")
        .digest("hex");

      if (
        !/^[a-f0-9]{64}$/i.test(manifest.dbChecksumSha256 || "") ||
        manifest.dbChecksumSha256 !== snapshotSha
      ) {
        return {
          ok: false,
          status: 422,
          code: "BACKUP_DB_CHECKSUM_MISMATCH",
          message: "یکپارچگی فایل پشتیبان پایگاه داده تأیید نشد."
        };
      }

      const parsedSnapshot = JSON.parse(rawSnapshot);

      if (
        !parsedSnapshot ||
        typeof parsedSnapshot !== "object" ||
        Array.isArray(parsedSnapshot)
      ) {
        return {
          ok: false,
          status: 422,
          code: "BACKUP_DB_INVALID",
          message: "ساختار پایگاه داده پشتیبان معتبر نیست."
        };
      }

      // Validate every manifest entry before changing live storage.
      for (const entry of manifest.manifest) {
        if (
          !entry ||
          typeof entry.id !== "string" ||
          !/^[a-zA-Z0-9_.-]{1,200}$/.test(entry.id) ||
          entry.id.includes("..") ||
          !["ACTIVE", "TRASH"].includes(entry.state) ||
          !/^[a-f0-9]{64}$/i.test(entry.sha256 || "")
        ) {
          return {
            ok: false,
            status: 422,
            code: "BACKUP_MEDIA_MANIFEST_INVALID",
            message: "فهرست فایل‌های رسانه پشتیبان معتبر نیست."
          };
        }

        const source = entry.state === "TRASH"
          ? path.join(mediaBackupDir, ".trash", entry.id)
          : path.join(mediaBackupDir, entry.id);

        if (!fs.existsSync(source) || !fs.statSync(source).isFile()) {
          return {
            ok: false,
            status: 422,
            code: "BACKUP_MEDIA_MISSING",
            message: "یکی از فایل‌های رسانه نسخه پشتیبان وجود ندارد."
          };
        }

        const bytes = fs.readFileSync(source);
        const checksum = crypto
          .createHash("sha256")
          .update(bytes)
          .digest("hex");

        if (checksum !== entry.sha256) {
          return {
            ok: false,
            status: 422,
            code: "BACKUP_MEDIA_CHECKSUM_MISMATCH",
            message: "صحت یکی از فایل‌های رسانه تأیید نشد."
          };
        }

        if (
          Number.isFinite(Number(entry.sizeBytes)) &&
          bytes.length !== Number(entry.sizeBytes)
        ) {
          return {
            ok: false,
            status: 422,
            code: "BACKUP_MEDIA_SIZE_MISMATCH",
            message: "اندازه یکی از فایل‌های رسانه با فهرست پشتیبان مطابقت ندارد."
          };
        }
      }

      const liveMediaDir = path.resolve(mediaStore.rootDir);

      if (
        liveMediaDir === path.parse(liveMediaDir).root ||
        liveMediaDir.length < 8
      ) {
        throw new Error("Unsafe live media directory.");
      }

      // Preserve current state before touching either live store.
      fs.mkdirSync(backupRoot, { recursive: true, mode: 0o700 });

      emergencyDir = fs.mkdtempSync(
        path.join(backupRoot, ".restore-safety-")
      );

      fs.chmodSync(emergencyDir, 0o700);

      const emergencyMediaDir = path.join(emergencyDir, "media");
      fs.cpSync(liveMediaDir, emergencyMediaDir, {
        recursive: true,
        preserveTimestamps: true
      });

      if (this.storePath) {
        databaseExisted = fs.existsSync(this.storePath);

        if (databaseExisted) {
          fs.copyFileSync(
            this.storePath,
            path.join(emergencyDir, "database.json")
          );
        }
      }

      previousState = JSON.parse(JSON.stringify(this.state));

      // Restore media only after all backup validation and emergency backup.
      // Set rollback guard BEFORE media mutation begins.
      mediaChanged = true;

      const mediaRestore = mediaStore.restoreMediaBackupFromDir(
        mediaBackupDir,
        manifest.manifest
      );

      if (!mediaRestore.ok) {
        throw new Error(
          mediaRestore.message || "Media restore failed."
        );
      }

      // Enable database rollback before changing live state.
      databaseChanged = true;

      // Apply database snapshot and persist.
      this.state = {
        ...this._emptyState(),
        ...this._normalizeLoadedState(parsedSnapshot),
      };

      this._migrateState();

      const actorUsername =
        auth.admin?.username || auth.user?.publicUsername || "admin";

      this._recordAuditLog({
        actorUsername,
        actorRole: auth.admin?.role || "Admin",
        action: "RESTORE_SYSTEM_BACKUP",
        targetType: "system_backup",
        targetId: cleanBackupId,
        summary:
          `بازیابی پایگاه داده و ${mediaRestore.restoredCount} فایل رسانه از نسخه ${cleanBackupId}`
      });

      this._persist();

      return {
        ok: true,
        status: 200,
        data: {
          restored: true,
          backupId: cleanBackupId,
          restoredMediaCount: mediaRestore.restoredCount,
          verifiedDbChecksumSha256: snapshotSha,
          emergencyBackup: emergencyDir
        }
      };

    } catch (err) {
      const rollbackErrors = [];

      // Restore in-memory state and the exact original database file.
      if (previousState) {
        try {
          this.state = previousState;
        } catch (rollbackError) {
          rollbackErrors.push(
            "Database memory rollback: " + rollbackError.message
          );
        }
      }

      if (databaseChanged && this.storePath) {
        let rollbackTemp = null;

        try {
          if (databaseExisted) {
            const emergencyDatabase = path.join(
              emergencyDir,
              "database.json"
            );

            if (!fs.existsSync(emergencyDatabase)) {
              throw new Error("Emergency database backup is missing.");
            }

            const originalMode =
              fs.statSync(emergencyDatabase).mode & 0o777;

            rollbackTemp =
              `${this.storePath}.rollback.${process.pid}.` +
              crypto.randomBytes(6).toString("hex");

            fs.copyFileSync(emergencyDatabase, rollbackTemp);
            fs.chmodSync(rollbackTemp, originalMode);
            fs.renameSync(rollbackTemp, this.storePath);
            rollbackTemp = null;
          } else if (fs.existsSync(this.storePath)) {
            fs.unlinkSync(this.storePath);
          }
        } catch (rollbackError) {
          rollbackErrors.push(
            "Database file rollback: " + rollbackError.message
          );
        } finally {
          if (rollbackTemp && fs.existsSync(rollbackTemp)) {
            try {
              fs.unlinkSync(rollbackTemp);
            } catch {}
          }
        }
      }

      // Restore the original media directory if it was modified.
      if (mediaChanged && emergencyDir) {
        try {
          const emergencyMediaDir = path.join(emergencyDir, "media");

          if (fs.existsSync(emergencyMediaDir)) {
            const liveMediaDir = path.resolve(mediaStore.rootDir);

            fs.rmSync(liveMediaDir, {
              recursive: true,
              force: true
            });

            fs.cpSync(emergencyMediaDir, liveMediaDir, {
              recursive: true,
              preserveTimestamps: true
            });
          }
        } catch (rollbackError) {
          rollbackErrors.push(
            "Media rollback: " + rollbackError.message
          );
        }
      }

      return {
        ok: false,
        status: 500,
        code: rollbackErrors.length
          ? "RESTORE_FAILED_ROLLBACK_INCOMPLETE"
          : "RESTORE_FAILED_ROLLED_BACK",
        message:
          "بازیابی انجام نشد. " +
          String(err.message || err) +
          (rollbackErrors.length
            ? " | خطاهای بازگشت: " + rollbackErrors.join("; ")
            : " | وضعیت قبلی بازیابی شد."),
        emergencyBackup: emergencyDir
      };
    }
  }

  restoreSoftDeletedMedia({ token, mediaId, mediaStore }) {
    const auth = this.requireActiveAdmin(token, "MEDIA");
    if (!auth.ok) return auth;
    if (!mediaStore) {
      return { ok: false, status: 500, code: "MEDIA_STORE_UNAVAILABLE", message: "سرویس فایل در دسترس نیست." };
    }
    const cleanId = path.basename(String(mediaId || "").trim());
    const res = mediaStore.restoreMediaById(cleanId);
    if (!res.ok) return res;
    if (this.state.mediaFiles?.[cleanId]) {
      this.state.mediaFiles[cleanId].deletedAt = "";
      this.state.mediaFiles[cleanId].purgeAfterIso = "";
      this.state.mediaFiles[cleanId].uploadStatus = "COMPLETED";
      this.state.mediaFiles[cleanId].restoredAt = new Date(this.nowFn()).toISOString();
      this.state.mediaFiles[cleanId].updatedAt = new Date(this.nowFn()).toISOString();
      this._persist();
    }
    return { ok: true, status: 200, data: { restored: true, media: res.data } };
  }

  // --- PHASE 4: DEDICATED SOCIAL SPACES ---
  getSocialSpaceOverview(args) { return socialSpaces.getSocialSpaceOverview(this, args); }
  updateSocialSpaceInfo(args) { return socialSpaces.updateSocialSpaceInfo(this, args); }
  joinOrRequestSocialSpace(args) { return socialSpaces.joinOrRequestSocialSpace(this, args); }
  leaveSocialSpace(args) { return socialSpaces.leaveSocialSpace(this, args); }
  listSocialSpaceMembers(args) { return socialSpaces.listSocialSpaceMembers(this, args); }
  updateSocialSpaceMemberRole(args) { return socialSpaces.updateSocialSpaceMemberRole(this, args); }
  removeSocialSpaceMember(args) { return socialSpaces.removeSocialSpaceMember(this, args); }
  setSocialSpaceMemberBlock(args) { return socialSpaces.setSocialSpaceMemberBlock(this, args); }
  reviewSocialSpaceMembershipRequest(args) { return socialSpaces.reviewSocialSpaceMembershipRequest(this, args); }
  listSocialSpaceAnnouncements(args) { return socialSpaces.listSocialSpaceAnnouncements(this, args); }
  createSocialSpaceAnnouncement(args) { return socialSpaces.createSocialSpaceAnnouncement(this, args); }
  updateSocialSpaceAnnouncement(args) { return socialSpaces.updateSocialSpaceAnnouncement(this, args); }
  deleteSocialSpaceAnnouncement(args) { return socialSpaces.deleteSocialSpaceAnnouncement(this, args); }
  togglePinChatMessage(args) { return socialSpaces.togglePinChatMessage(this, args); }
  listSocialSpaceContent(args) { return socialSpaces.listSocialSpaceContent(this, args); }
  createSocialSpaceContent(args) { return socialSpaces.createSocialSpaceContent(this, args); }
  deleteSocialSpaceContent(args) { return socialSpaces.deleteSocialSpaceContent(this, args); }
  listSocialSpaceMediaAndFiles(args) { return socialSpaces.listSocialSpaceMediaAndFiles(this, args); }
  listSocialSpaceEvents(args) { return socialSpaces.listSocialSpaceEvents(this, args); }
  // --- SOCIAL EVENTS & CALENDAR ---
  listSocialEvents(args) { return socialEvents.listSocialEvents(this, args); }
  getSocialEventDetail(args) { return socialEvents.getSocialEventDetail(this, args); }
  createSocialEvent(args) { return socialEvents.createSocialEvent(this, args); }
  updateSocialEvent(args) { return socialEvents.updateSocialEvent(this, args); }
  cancelSocialEvent(args) { return socialEvents.cancelSocialEvent(this, args); }
  rsvpSocialEvent(args) { return socialEvents.rsvpSocialEvent(this, args); }
  listSocialEventAttendees(args) { return socialEvents.listSocialEventAttendees(this, args); }
  manageSocialEventAttendee(args) { return socialEvents.manageSocialEventAttendee(this, args); }
  dispatchDueEventReminders(args) { return socialEvents.dispatchDueEventReminders(this, args); }
  // --- BARG-RIZAN VIDEO ENGAGEMENT & SERVER-SIDE SORTING ---
  listBargRizanVideos(args) {
    return listBargRizanVideos(this, {
      ...args,
      canManageMediaFn: (auth) => this._canManageBargRizanMedia(auth),
    });
  }
  recordBargRizanVideoView(args) { return recordBargRizanVideoView(this, args); }
  toggleBargRizanVideoLike(args) { return toggleBargRizanVideoLike(this, args); }
  toggleBargRizanVideoSave(args) { return toggleBargRizanVideoSave(this, args); }
  recordBargRizanVideoShare(args) { return recordBargRizanVideoShare(this, args); }
  listBargRizanVideoComments(args) {
    return listBargRizanVideoComments(this, {
      ...args,
      canManageMediaFn: (auth) => this._canManageBargRizanMedia(auth),
    });
  }
  addBargRizanVideoComment(args) { return addBargRizanVideoComment(this, args); }
  deleteBargRizanVideoComment(args) {
    return deleteBargRizanVideoComment(this, {
      ...args,
      canManageMediaFn: (auth) => this._canManageBargRizanMedia(auth),
    });
  }
  // --- OUN BA MAN CAMPAIGN: COMMENTS, NEEDS, VIDEOS & ATOMIC CAPACITY PARTICIPATIONS ---
  _requireOunBaManAdmin(token = "") {
    const auth = this.requireActiveAdmin(token);
    if (!auth.ok) return auth;
    if (auth.admin.role === "Owner" || auth.admin.role === "Admin") return auth;
    const perms = Array.isArray(auth.admin.permissions) ? auth.admin.permissions : [];
    const allowed = ["PAGES", "EVENTS", "MEDIA", "MODERATION", "ALL"].some((p) => hasEffectivePermission(perms, p));
    if (!allowed) {
      return { ok: false, status: 403, code: "INSUFFICIENT_PERMISSION", message: "شما مجوز مدیریت پویش اون با من را ندارید." };
    }
    return auth;
  }
  _resolveOunBaManActor(token = "") {
    if (!token) return { isAdmin: false, actorUser: null };
    const adminCheck = this._requireOunBaManAdmin(token);
    if (adminCheck.ok) return { isAdmin: true, admin: adminCheck.admin, actorUser: null };
    const verified = this.verifyToken(token);
    if (verified.ok && verified.audience === "user" && verified.user) {
      return { isAdmin: false, actorUser: verified.user };
    }
    return { isAdmin: false, actorUser: null };
  }
  getOunBaManState({ token = "" } = {}) {
    const actor = this._resolveOunBaManActor(token);
    const data = buildOunBaManStatePayload(this.state, {
      isAdmin: actor.isAdmin,
      actorUserId: actor.actorUser?.userId || actor.actorUser?.id || "",
      nowMs: this.nowFn(),
    });
    return { ok: true, status: 200, data };
  }
  listOunBaManNeeds({ token = "", query = {} } = {}) {
    const actor = this._resolveOunBaManActor(token);
    const data = listOunBaManNeedsQuery(this.state, query, {
      isAdmin: actor.isAdmin,
      nowMs: this.nowFn(),
    });
    return { ok: true, status: 200, data };
  }
  getOunBaManNeedDetail({ token = "", needId = "", incrementView = true } = {}) {
    const actor = this._resolveOunBaManActor(token);
    const res = getOunBaManNeedDetail(this.state, needId, {
      isAdmin: actor.isAdmin,
      incrementView: Boolean(incrementView) && !actor.isAdmin,
      nowMs: this.nowFn(),
    });
    if (res.ok && incrementView && !actor.isAdmin) this._persist();
    return res;
  }
  submitOunBaManComment({ token = "", payload = {} } = {}) {
    const actor = this._resolveOunBaManActor(token);
    const res = createOunBaManComment(this.state, payload, { actorUser: actor.actorUser, nowMs: this.nowFn() });
    if (res.ok) this._persist();
    return res;
  }
  moderateOunBaManComment({ token = "", commentId = "", payload = {} } = {}) {
    const auth = this._requireOunBaManAdmin(token);
    if (!auth.ok) return auth;
    const res = moderateOunBaManComment(this.state, commentId, payload, { admin: auth.admin, nowMs: this.nowFn() });
    if (res.ok) {
      this._recordAuditLog({
        actorUsername: auth.admin.username,
        actorRole: auth.admin.role,
        action: `OUN_BA_MAN_COMMENT_${String(payload?.action || "").toUpperCase()}`,
        targetType: "oun_ba_man_comment",
        targetId: String(commentId),
        summary: `مدیریت دیدگاه پویش اون با من: ${String(payload?.action || "")}`,
      });
      this._persist();
    }
    return res;
  }
  deleteOunBaManComment({ token = "", commentId = "" } = {}) {
    const auth = this._requireOunBaManAdmin(token);
    if (!auth.ok) return auth;
    const res = deleteOunBaManComment(this.state, commentId, this.nowFn());
    if (res.ok) {
      this._recordAuditLog({
        actorUsername: auth.admin.username,
        actorRole: auth.admin.role,
        action: "DELETE_OUN_BA_MAN_COMMENT",
        targetType: "oun_ba_man_comment",
        targetId: String(commentId),
        summary: `حذف دائم دیدگاه پویش اون با من: ${String(commentId)}`,
      });
      this._persist();
    }
    return res;
  }
  upsertOunBaManNeed({ token = "", payload = {} } = {}) {
    const auth = this._requireOunBaManAdmin(token);
    if (!auth.ok) return auth;
    const res = upsertOunBaManNeed(this.state, payload, this.nowFn(), { admin: auth.admin });
    if (res.ok) {
      this._recordAuditLog({
        actorUsername: auth.admin.username,
        actorRole: auth.admin.role,
        action: "UPSERT_OUN_BA_MAN_NEED",
        targetType: "oun_ba_man_need",
        targetId: res.data.need.id,
        summary: `ثبت/ویرایش نیازمندی پویش اون با من: ${res.data.need.title} (${res.data.need.contentType || "TEXT"})`,
      });
      this._persist();
    }
    return res;
  }
  patchOunBaManNeed({ token = "", needId = "", payload = {} } = {}) {
    const auth = this._requireOunBaManAdmin(token);
    if (!auth.ok) return auth;
    const res = patchOunBaManNeed(this.state, needId, payload, this.nowFn(), { admin: auth.admin });
    if (res.ok) {
      this._recordAuditLog({
        actorUsername: auth.admin.username,
        actorRole: auth.admin.role,
        action: "PATCH_OUN_BA_MAN_NEED",
        targetType: "oun_ba_man_need",
        targetId: String(needId),
        summary: `به‌روزرسانی نیازمندی پویش اون با من: ${res.data.need.title} (${res.data.need.publicationStatus || res.data.need.statusKey})`,
      });
      this._persist();
    }
    return res;
  }
  deleteOunBaManNeed({ token = "", needId = "", archiveOnly = false } = {}) {
    const auth = this._requireOunBaManAdmin(token);
    if (!auth.ok) return auth;
    const res = deleteOunBaManNeed(this.state, needId, this.nowFn(), { archiveOnly: Boolean(archiveOnly) });
    if (res.ok) {
      this._recordAuditLog({
        actorUsername: auth.admin.username,
        actorRole: auth.admin.role,
        action: archiveOnly ? "ARCHIVE_OUN_BA_MAN_NEED" : "DELETE_OUN_BA_MAN_NEED",
        targetType: "oun_ba_man_need",
        targetId: String(needId),
        summary: `${archiveOnly ? "بایگانی" : "حذف"} نیازمندی پویش اون با من: ${String(needId)}`,
      });
      this._persist();
    }
    return res;
  }
  upsertOunBaManVideo({ token = "", payload = {} } = {}) {
    const auth = this._requireOunBaManAdmin(token);
    if (!auth.ok) return auth;
    const res = upsertOunBaManVideo(this.state, payload, { admin: auth.admin, nowMs: this.nowFn() });
    if (res.ok) {
      this._recordAuditLog({
        actorUsername: auth.admin.username,
        actorRole: auth.admin.role,
        action: "UPSERT_OUN_BA_MAN_VIDEO",
        targetType: "oun_ba_man_video",
        targetId: res.data.video.id,
        summary: `انتشار/ویرایش ویدیوی پویش اون با من: ${res.data.video.title}`,
      });
      this._persist();
    }
    return res;
  }
  patchOunBaManVideo({ token = "", videoId = "", payload = {} } = {}) {
    const auth = this._requireOunBaManAdmin(token);
    if (!auth.ok) return auth;
    const res = patchOunBaManVideo(this.state, videoId, payload, this.nowFn());
    if (res.ok) {
      this._recordAuditLog({
        actorUsername: auth.admin.username,
        actorRole: auth.admin.role,
        action: "PATCH_OUN_BA_MAN_VIDEO",
        targetType: "oun_ba_man_video",
        targetId: String(videoId),
        summary: `به‌روزرسانی وضعیت/توضیحات ویدیوی پویش اون با من: ${res.data.video.title}`,
      });
      this._persist();
    }
    return res;
  }
  deleteOunBaManVideo({ token = "", videoId = "" } = {}) {
    const auth = this._requireOunBaManAdmin(token);
    if (!auth.ok) return auth;
    const res = deleteOunBaManVideo(this.state, videoId, this.nowFn());
    if (res.ok) {
      this._recordAuditLog({
        actorUsername: auth.admin.username,
        actorRole: auth.admin.role,
        action: "DELETE_OUN_BA_MAN_VIDEO",
        targetType: "oun_ba_man_video",
        targetId: String(videoId),
        summary: `حذف ویدیوی پویش اون با من: ${String(videoId)}`,
      });
      this._persist();
    }
    return res;
  }
  _emitOunBaManNotification({ audienceMode, targetUserId = "", targetRole = "", title, body, dedupKey = "" }) {
    try {
      if (!Array.isArray(this.state.notifications)) this.state.notifications = [];
      const nowIso = new Date(this.nowFn()).toISOString();
      const notif = {
        id: `notif_obm_${crypto.randomBytes(5).toString("hex")}`,
        audienceMode,
        targetUserId,
        targetUserIds: targetUserId ? [targetUserId] : [],
        targetRole,
        targetOrganizationId: "",
        targetSectionType: "OUN_BA_MAN",
        targetSectionId: "",
        targetMembershipStatus: "",
        targetSummary: audienceMode === "ROLE" ? "مدیران و کارشناسان اون با من" : "کاربر متقاضی مشارکت",
        title: String(title || "").slice(0, 140),
        body: String(body || "").slice(0, 400),
        category: "SYSTEM",
        routeKey: "oun_ba_man",
        imageUrl: "",
        targetVersionCode: 0,
        targetVersionName: "",
        downloadUrl: "",
        actionLabel: "مشاهده در اون با من",
        publishedAt: nowIso,
        status: "PUBLISHED",
        scheduledAt: "",
        dedupKey,
        deliveryStatus: "PENDING",
        deliveredCount: 0,
        failedCount: 0,
        targetedRecipientsCount: 0,
        targetedTokensCount: 0,
        createdBy: "system:oun-ba-man",
        readBy: [],
        isRead: false,
        createdAt: nowIso,
      };
      this.state.notifications.unshift(notif);
      if (typeof this._dispatchMobilePushNotification === "function") {
        Promise.resolve(this._dispatchMobilePushNotification(notif)).catch(() => {});
      }
      return notif;
    } catch {
      return null;
    }
  }
  submitOunBaManParticipation({ token = "", payload = {} } = {}) {
    const actor = this._resolveOunBaManActor(token);
    const res = submitOunBaManParticipation(this.state, payload, { actorUser: actor.actorUser, nowMs: this.nowFn() });
    if (res.ok) {
      if (!res.data?.deduplicated && res.data?.participation) {
        const p = res.data.participation;
        this._emitOunBaManNotification({
          audienceMode: "ROLE",
          targetRole: "Admin",
          title: "درخواست مشارکت جدید در «اون با من»",
          body: `${p.applicantName} برای «${p.needTitle || p.videoTitle || "پویش اون با من"}» درخواست ثبت کرد.`,
          dedupKey: `obm_new_${p.id}`,
        });
      }
      this._persist();
    }
    return res;
  }
  listOunBaManParticipations({ token = "", needId = "", videoId = "", status = "", query = {} } = {}) {
    const auth = this._requireOunBaManAdmin(token);
    if (!auth.ok) return auth;
    const items = listOunBaManParticipationsQuery(this.state, {
      ...query,
      needId: needId || query.needId || "",
      videoId: videoId || query.videoId || "",
      status: status || query.status || "",
    }, this.nowFn());
    return { ok: true, status: 200, data: { items } };
  }
  updateOunBaManParticipation({ token = "", participationId = "", payload = {} } = {}) {
    const auth = this._requireOunBaManAdmin(token);
    if (!auth.ok) return auth;
    const res = updateOunBaManParticipation(this.state, participationId, payload, this.nowFn(), { admin: auth.admin });
    if (res.ok) {
      const p = res.data.participation;
      this._recordAuditLog({
        actorUsername: auth.admin.username,
        actorRole: auth.admin.role,
        action: "UPDATE_OUN_BA_MAN_PARTICIPATION",
        targetType: "oun_ba_man_participation",
        targetId: String(participationId),
        summary: `تغییر وضعیت/ارجاع مشارکت اون با من: ${p.statusKey}${p.assignedSpecialistName ? ` | کارشناس: ${p.assignedSpecialistName}` : ""}`,
      });
      if (res.data.statusChanged && p.applicantUserId) {
        const statusFaMap = {
          NEW: "جدید",
          PENDING_REVIEW: "در انتظار بررسی",
          CONTACTED: "تماس گرفته شده",
          APPROVED: "تأیید شده",
          IN_PROGRESS: "در حال انجام",
          COMPLETED: "انجام شده",
          REJECTED: "رد شده",
          CANCELLED: "لغو شده",
        };
        const stFa = statusFaMap[p.statusKey] || p.statusKey;
        this._emitOunBaManNotification({
          audienceMode: "USER",
          targetUserId: p.applicantUserId,
          title: "به‌روزرسانی وضعیت درخواست «اون با من»",
          body: `وضعیت درخواست شما برای «${p.needTitle || p.videoTitle || "پویش اون با من"}» به «${stFa}» تغییر کرد.`,
          dedupKey: `obm_st_${p.id}_${p.statusKey}_${this.nowFn()}`,
        });
      }
      this._persist();
    }
    return res;
  }
  deleteOunBaManParticipation({ token = "", participationId = "" } = {}) {
    const auth = this._requireOunBaManAdmin(token);
    if (!auth.ok) return auth;
    const res = deleteOunBaManParticipation(this.state, participationId, this.nowFn());
    if (res.ok) {
      this._recordAuditLog({
        actorUsername: auth.admin.username,
        actorRole: auth.admin.role,
        action: "DELETE_OUN_BA_MAN_PARTICIPATION",
        targetType: "oun_ba_man_participation",
        targetId: String(participationId),
        summary: `حذف درخواست مشارکت اون با من: ${String(participationId)}`,
      });
      this._persist();
    }
    return res;
  }

  // --- UNIFIED USER DATA AT A GLANCE HUB (STRICT OWNER / SENIOR ADMIN ONLY, ZERO FINANCIAL DATA) ---
  _requireUserDataHubAdmin(token = "") {
    const auth = this.requireActiveAdmin(token);
    if (!auth.ok) return auth;
    if (!canAccessUserDataHub(auth)) {
      return {
        ok: false,
        status: 403,
        code: "USER_DATA_HUB_FORBIDDEN",
        message: "دسترسی به بخش «داده‌های کاربران در یک نگاه» فقط برای مالک اصلی و مدیر ارشد مجاز است.",
      };
    }
    return auth;
  }
  getUserDataHubDashboard({ token = "", timeframe = "30d" } = {}) {
    const auth = this._requireUserDataHubAdmin(token);
    if (!auth.ok) return auth;
    const data = buildUserDataHubDashboard(this.state, { timeframe, auth, nowMs: this.nowFn() });
    recordUserDataHubAudit(this.state, {
      admin: auth.admin,
      action: "ENTER_HUB_DASHBOARD",
      section: "DASHBOARD",
      summary: `مشاهده داشبورد داده‌های کاربران (بازه: ${timeframe})`,
    }, this.nowFn());
    this._persist();
    return { ok: true, status: 200, data };
  }
  getUserDataHubCounters({ token = "" } = {}) {
    const auth = this._requireUserDataHubAdmin(token);
    if (!auth.ok) return auth;
    const dash = buildUserDataHubDashboard(this.state, { timeframe: "30d", auth, nowMs: this.nowFn() });
    return {
      ok: true,
      status: 200,
      data: {
        sections: USER_DATA_HUB_SECTIONS,
        sectionCounters: dash.sectionCounters,
        totalUnread: dash.kpis.newUnreviewedRequests,
        updatedAtMs: dash.generatedAtMs,
      },
    };
  }
  listUserDataHubUsers({ token = "", query = {} } = {}) {
    const auth = this._requireUserDataHubAdmin(token);
    if (!auth.ok) return auth;
    const data = queryUserDataHubUsers(this.state, query, { auth, nowMs: this.nowFn() });
    if (query.q && String(query.q).trim().length > 0) {
      recordUserDataHubAudit(this.state, {
        admin: auth.admin,
        action: "SEARCH_USERS",
        section: query.sectionKey || "USERS",
        summary: `جستجو در داده‌های کاربران: «${String(query.q).trim().slice(0, 60)}»`,
      }, this.nowFn());
      this._persist();
    }
    return { ok: true, status: 200, data };
  }
  getUserDataHubDossier({ token = "", userId = "" } = {}) {
    const auth = this._requireUserDataHubAdmin(token);
    if (!auth.ok) return auth;
    const res = buildUserDataHubDossier(this.state, userId, { auth, nowMs: this.nowFn() });
    if (res.ok) {
      recordUserDataHubAudit(this.state, {
        admin: auth.admin,
        action: "VIEW_USER_DOSSIER",
        section: "DOSSIER",
        recordId: String(userId),
        summary: `مشاهده پرونده جامع کاربر: ${res.data.summary.fullName || userId}`,
      }, this.nowFn());
      this._persist();
    }
    return res;
  }
  listUserDataHubSection({ token = "", sectionKey = "", query = {} } = {}) {
    const auth = this._requireUserDataHubAdmin(token);
    if (!auth.ok) return auth;
    const data = queryUserDataHubSection(this.state, sectionKey, query, { auth, nowMs: this.nowFn() });
    return { ok: true, status: 200, data };
  }
  exportUserDataHubXlsx({ token = "", scope = "USERS", sectionKey = "", userId = "", query = {} } = {}) {
    const auth = this._requireUserDataHubAdmin(token);
    if (!auth.ok) return auth;
    const res = exportUserDataHubXlsxPure(this.state, { scope, sectionKey, userId, query, auth, nowMs: this.nowFn() });
    if (res.ok) {
      recordUserDataHubAudit(this.state, {
        admin: auth.admin,
        action: "EXPORT_XLSX",
        section: sectionKey || scope,
        recordId: userId || "",
        summary: `خروجی اکسل ${res.data.filename} (${res.data.count} رکورد)`,
      }, this.nowFn());
      this._persist();
    }
    return res;
  }
  getUserDataHubPdfData({ token = "", scope = "USERS", sectionKey = "", userId = "", query = {} } = {}) {
    const auth = this._requireUserDataHubAdmin(token);
    if (!auth.ok) return auth;
    const res = buildUserDataHubExportDataset(this.state, { scope, sectionKey, userId, query, auth, nowMs: this.nowFn() });
    if (res.ok) {
      recordUserDataHubAudit(this.state, {
        admin: auth.admin,
        action: "EXPORT_PDF",
        section: sectionKey || scope,
        recordId: userId || "",
        summary: `خروجی PDF ${res.data.title} (${res.data.count} رکورد)`,
      }, this.nowFn());
      this._persist();
      return { ok: true, status: 200, data: res.data };
    }
    return { ok: false, status: res.status || 404, code: res.code || "EXPORT_ERROR", message: res.message || "خطا در تهیه گزارش PDF." };
  }
  listUserDataHubAuditLogs({ token = "", limit = 100 } = {}) {
    const auth = this._requireUserDataHubAdmin(token);
    if (!auth.ok) return auth;
    const logs = (Array.isArray(this.state.auditLogs) ? this.state.auditLogs : [])
      .filter((l) => String(l?.targetType || "").startsWith("USER_DATA_HUB:") || String(l?.targetType || "").startsWith("oun_ba_man"))
      .slice(0, Math.min(300, Math.max(1, Number(limit) || 100)));
    return { ok: true, status: 200, data: { items: logs } };
  }
  submitOunBaManCityNeed({ token = "", payload = {}, clientIp = "unknown" } = {}) {
    const actor = this._resolveOunBaManActor(token);
    if (!this._ounBaManCityNeedRateMap) this._ounBaManCityNeedRateMap = new Map();
    const res = createOunBaManSubmittedNeed(this.state, payload, {
      actorUser: actor.actorUser,
      clientIp,
      rateMap: this._ounBaManCityNeedRateMap,
      nowMs: this.nowFn(),
    });
    if (res.ok && !res.data?.deduplicated && res.data?.need) {
      const need = res.data.need;
      const isGuest = Boolean(need.isGuest || !actor.actorUser?.userId);
      const actorId = isGuest
        ? `guest:${crypto.createHash("sha256").update(String(payload?.phone || need.id)).digest("hex").slice(0, 12)}`
        : actor.actorUser.userId;
      const trackingCode = generateRequestTrackingCode();
      const nowIso = need.createdAtIso || new Date(this.nowFn()).toISOString();
      this.state.requests = this.state.requests || [];
      this.state.requests.push({
        id: need.id,
        trackingCode,
        sourceModule: "CITY_NEEDS",
        userId: actorId,
        linkedUserId: isGuest ? "" : actorId,
        isGuest,
        firstName: String(payload?.firstName || "").trim().slice(0, 80),
        lastName: String(payload?.lastName || "").trim().slice(0, 80),
        userName: `${String(payload?.firstName || "").trim()} ${String(payload?.lastName || "").trim()}`.trim().slice(0, 120),
        phone: String(payload?.phone || actor.actorUser?.phone || "").trim().slice(0, 40),
        requestType: "CITY_NEED",
        categoryGroup: "PROGRAMS",
        categoryId: "CAMPAIGNS",
        subcategoryId: "CITY_NEEDS",
        requestSubtype: "CITY_NEED",
        targetTitle: String(need.title || "نیاز محله / شهر").slice(0, 160),
        description: String(payload?.description || "").trim().slice(0, 4000),
        status: "NEW",
        reviewNotes: "",
        publicResponse: "",
        internalNote: "",
        attachments: [],
        liaisons: [],
        createdAt: nowIso,
        updatedAt: nowIso,
      });
      res.data.need.trackingCode = trackingCode;
      this._persist();
    }
    return res;
  }
  listOunBaManCityNeeds({ token = "", status = "", sort = "desc" } = {}) {
    const auth = this._requireOunBaManAdmin(token);
    if (!auth.ok) return auth;
    const data = listOunBaManSubmittedNeeds(this.state, {
      statusKey: status,
      sortOrder: sort,
      nowMs: this.nowFn(),
    });
    return { ok: true, status: 200, data };
  }
  updateOunBaManCityNeed({ token = "", needId = "", payload = {} } = {}) {
    const auth = this._requireOunBaManAdmin(token);
    if (!auth.ok) return auth;
    const res = updateOunBaManSubmittedNeed(this.state, needId, payload, {
      admin: auth.admin,
      nowMs: this.nowFn(),
    });
    if (res.ok) {
      this._recordAuditLog({
        actorUsername: auth.admin.username,
        actorRole: auth.admin.role,
        action: "UPDATE_OUN_BA_MAN_CITY_NEED",
        targetType: "oun_ba_man_submitted_need",
        targetId: String(needId),
        summary: `به‌روزرسانی وضعیت نیازمندی ثبت‌شده پویش آن با من: ${res.data.need.title} (${res.data.need.statusKey})`,
      });
      this._persist();
    }
    return res;
  }
  canManageSocialSpaceMedia({ token, sectionType, sectionId }) {
    const ov = socialSpaces.getSocialSpaceOverview(this, { token, sectionType, sectionId });
    if (!ov.ok) return ov;
    const p = ov.data?.permissions;
    if (p?.canManageInfo || p?.canManageAnnouncements || p?.canManageContent) {
      return { ok: true, status: 200, data: { spaceKey: ov.data.spaceKey } };
    }
    return { ok: false, status: 403, code: "FORBIDDEN", message: "شما مجوز بارگذاری فایل برای این مجموعه را ندارید." };
  }
  // --- UNIFIED MEMBERSHIP, 30-DAY SUBSCRIPTION, EXPERT APPROVAL & DAILY RENEWAL REMINDERS ---
  getUnifiedMembershipCatalog({ token = "" } = {}) {
    this._expireTimedOutMemberships();
    const nowMs = this.nowFn();
    const auth = token ? this.verifyToken(token) : { ok: false };
    const userId = auth.ok && auth.audience === "user" ? auth.user?.userId || "" : "";
    const catalog = MEMBERSHIP_ACCESS_CATALOG.map((item) => ({
      ...item,
      access: evaluateUserAccess(this.state, userId, item.key, nowMs),
    }));
    return {
      ok: true,
      status: 200,
      data: {
        catalog,
        guestOpenSections: GUEST_OPEN_SECTIONS,
        openEventRoles: OPEN_EVENT_ROLE_KEYS,
        approvalRequiredEventRoles: APPROVAL_REQUIRED_EVENT_ROLE_KEYS,
        warningText: SUBSCRIPTION_EXPIRY_WARNING_TEXT,
        serverTimeMs: nowMs,
      },
    };
  }
  getMyUnifiedMemberships({ token }) {
    const auth = this.verifyToken(token);
    if (!auth.ok) return auth;
    if (auth.audience !== "user" || !auth.user?.userId) {
      return { ok: true, status: 200, data: listUnifiedMembershipsForUser(this.state, "", this.nowFn()) };
    }
    this._expireTimedOutMemberships();
    const data = listUnifiedMembershipsForUser(this.state, auth.user.userId, this.nowFn());
    return { ok: true, status: 200, data };
  }
  submitUnifiedMembershipRequest({
    token,
    entitlementKey,
    source = "APP",
    note = "",
    targetRef = "",
    ensemblePathId = "",
    ensemblePath = null,
    requestKind = "MEMBERSHIP",
    confirmProfileOverwrite = false,
    firstName = "",
    lastName = "",
    userName = "",
    phone = "",
    applicantProfileSnapshot = null,
  }) {
    const auth = this.verifyToken(token);
    if (!auth.ok) return auth;
    if (auth.audience !== "user" || !auth.user?.userId) {
      return { ok: false, status: 403, code: "USER_ONLY", message: "ثبت درخواست عضویت باید با حساب کاربر انجام شود." };
    }
    this._expireTimedOutMemberships();
    const nowMs = this.nowFn();
    const nowIso = new Date(nowMs).toISOString();
    const profileSync = syncUserProfileFromSubmission(
      auth.user,
      { firstName, lastName, userName, phone, applicantProfileSnapshot },
      { usersMap: this.state.users, nowIso, confirmOverwrite: Boolean(confirmProfileOverwrite) }
    );
    const snapshot = buildApplicantProfileSnapshot(
      auth.user,
      { firstName, lastName, userName, phone, applicantProfileSnapshot },
      nowIso
    );
    const res = createUnifiedMembershipRequest(this.state, {
      user: auth.user,
      entitlementKey,
      source,
      note,
      targetRef,
      ensemblePathId,
      ensemblePath,
      requestKind,
      identityConflict: profileSync.hasConflict ? { hasConflict: true, conflicts: profileSync.conflicts } : null,
      applicantProfileSnapshot: snapshot,
      nowMs,
    });
    if (res.ok) {
      const pathSuffix = res.data.pathBreadcrumbFa ? ` — ${res.data.pathBreadcrumbFa}` : "";
      this._recordAuditLog({
        actorUsername: auth.user.phone || auth.user.userId,
        actorRole: "USER",
        action: res.data.requestKind === "RENEWAL" ? "UNIFIED_MEMBERSHIP_RENEWAL_REQUEST" : "UNIFIED_MEMBERSHIP_REQUEST",
        targetType: "unified_membership",
        targetId: res.data.id,
        summary: `ثبت ${res.data.requestKindLabelFa || "درخواست"} «${res.data.entitlementTitleFa}» (${res.data.source})${pathSuffix}`,
      });
      this._persist();
      return {
        ...res,
        data: {
          ...res.data,
          profileSync,
          userProfile: profileSync.userSnapshot,
        },
      };
    }
    return res;
  }
  checkUnifiedMembershipAccess({ token = "", key = "" }) {
    this._expireTimedOutMemberships();
    const auth = token ? this.verifyToken(token) : { ok: false };
    if (auth.ok && auth.audience === "admin") {
      return { ok: true, status: 200, data: { allowed: true, code: "ADMIN_OVERRIDE", status: "ACTIVE", entitlementKey: String(key || "").toUpperCase() } };
    }
    const userId = auth.ok && auth.audience === "user" ? auth.user?.userId || "" : "";
    return { ok: true, status: 200, data: evaluateUserAccess(this.state, userId, key, this.nowFn()) };
  }
  checkEventRoleFeatureAccess({ token = "", entitlementKey = "", eventKey = "", roleKey = "", subRole = "" }) {
    this._expireTimedOutMemberships();
    const resolvedKey = entitlementKey || resolveEventRoleEntitlement({ eventKey, roleKey, subRole });
    const auth = token ? this.verifyToken(token) : { ok: false };
    const isAdmin = Boolean(auth.ok && auth.audience === "admin");
    const userId = auth.ok && auth.audience === "user" ? auth.user?.userId || "" : "";
    const decision = evaluateEventRoleFeatureAccess(this.state, userId, resolvedKey, this.nowFn(), { isAdmin });
    return {
      ok: decision.ok,
      status: decision.status,
      code: decision.code,
      message: decision.reason,
      data: decision,
    };
  }
  listAdminUnifiedMemberships({
    token,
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
  }) {
    const auth = this.verifyToken(token);
    if (!auth.ok) return auth;
    if (auth.audience !== "admin") {
      return { ok: false, status: 403, code: "FORBIDDEN", message: "این بخش فقط برای مدیران و کارشناسان در دسترس است." };
    }
    const isFullReviewer = auth.admin.role === "Owner" || auth.admin.role === "Admin"
      || auth.admin.role === "Org Manager" || hasAdminPermission(auth, ["USERS", "REQUESTS"]);
    const canReviewEvents = hasAdminPermission(auth, ["EVENTS"]);
    const canReviewChairs = hasAdminPermission(auth, ["CHAIRS"]);
    const canReviewAtlas = hasAdminPermission(auth, ["ATLAS", "BASES"]);
    const canReviewClubs = hasAdminPermission(auth, ["CLUBS", "BTMO"]);
    const canReviewBands = hasAdminPermission(auth, ["BANDS", "ENSEMBLES"]);
    if (!isFullReviewer && !canReviewEvents && !canReviewChairs && !canReviewAtlas && !canReviewClubs && !canReviewBands) {
      return { ok: false, status: 403, code: "FORBIDDEN", message: "شما مجوز مشاهده و مدیریت عضویت‌ها را ندارید." };
    }
    this._expireTimedOutMemberships();
    const data = listUnifiedMembershipsForAdmin(this.state, {
      category,
      status,
      q,
      pillarId,
      categoryId,
      subCategoryId,
      ageGroupKey,
      requestKind,
      entitlementKey,
      pathId,
      sortBy,
      nowMs: this.nowFn(),
    });
    if (!isFullReviewer) {
      const allowedKeys = new Set([
        ...(canReviewEvents ? APPROVAL_REQUIRED_EVENT_ROLE_KEYS : []),
        ...(canReviewChairs ? CHAIR_EXPERT_ROLE_KEYS : []),
        ...(canReviewAtlas ? ["ATLAS_PORTAL", "AMBASSADOR_PORTAL", "GOLDEN_ANGELS_PORTAL"] : []),
        ...(canReviewClubs ? ["CLUB_MEMBER", "HOUSE_MEMBER", "BTMO_SUBSCRIPTION"] : []),
        ...(canReviewBands ? ["ENSEMBLE_SUBSCRIPTION"] : []),
      ]);
      const scopedRecords = data.records.filter((r) => allowedKeys.has(r.entitlementKey));
      return {
        ok: true,
        status: 200,
        data: {
          ...data,
          records: scopedRecords,
          auditLogs: data.auditLogs.filter((l) => allowedKeys.has(l.entitlementKey)),
          byUserCountdown: {},
        },
      };
    }
    return { ok: true, status: 200, data };
  }
  performAdminUnifiedMembershipAction({ token, recordId, action, note = "", durationDays = 30 }) {
    const auth = this.verifyToken(token);
    if (!auth.ok) return auth;
    if (auth.audience !== "admin") {
      return { ok: false, status: 403, code: "FORBIDDEN", message: "تأیید و تغییر وضعیت عضویت فقط توسط کارشناس یا مدیر مجاز است." };
    }
    const isFullReviewer = auth.admin.role === "Owner" || auth.admin.role === "Admin"
      || auth.admin.role === "Org Manager" || hasAdminPermission(auth, ["USERS", "REQUESTS"]);
    const targetRecord = (this.state.unifiedMembershipRequests || []).find((r) => r && r.id === String(recordId || "").trim());
    const targetKey = targetRecord?.entitlementKey || "";
    const canReviewTargetAsExpert = Boolean(
      targetKey && (
        (hasAdminPermission(auth, ["EVENTS"]) && APPROVAL_REQUIRED_EVENT_ROLE_KEYS.includes(targetKey)) ||
        (hasAdminPermission(auth, ["CHAIRS"]) && CHAIR_EXPERT_ROLE_KEYS.includes(targetKey)) ||
        (hasAdminPermission(auth, ["ATLAS", "BASES"]) && ["ATLAS_PORTAL", "AMBASSADOR_PORTAL", "GOLDEN_ANGELS_PORTAL"].includes(targetKey)) ||
        (hasAdminPermission(auth, ["CLUBS", "BTMO"]) && ["CLUB_MEMBER", "HOUSE_MEMBER", "BTMO_SUBSCRIPTION"].includes(targetKey)) ||
        (hasAdminPermission(auth, ["BANDS", "ENSEMBLES"]) && targetKey === "ENSEMBLE_SUBSCRIPTION")
      )
    );
    if (!isFullReviewer && !canReviewTargetAsExpert) {
      return { ok: false, status: 403, code: "FORBIDDEN", message: "شما مجوز تغییر وضعیت این عضویت را ندارید." };
    }
    this._expireTimedOutMemberships();
    const res = applyAdminMembershipAction(this.state, {
      recordId,
      action,
      admin: auth.admin,
      note,
      durationDays,
      nowMs: this.nowFn(),
    });
    if (res.ok) {
      this._recordAuditLog({
        actorUsername: auth.admin.username,
        actorRole: auth.admin.role,
        action: `UNIFIED_MEMBERSHIP_${String(action || "").toUpperCase()}`,
        targetType: "unified_membership",
        targetId: recordId,
        summary: `عملیات ${action} روی «${res.data.record.entitlementTitleFa}» برای ${res.data.record.userPhone || res.data.record.userId}`,
      });
      this._persist();
    }
    return res;
  }
  triggerUnifiedMembershipLifecycleSweep({ token }) {
    const auth = this.verifyToken(token);
    if (!auth.ok) return auth;
    if (auth.audience !== "admin") {
      return { ok: false, status: 403, code: "FORBIDDEN", message: "دسترسی فقط برای مدیران مجاز است." };
    }
    const result = this._expireTimedOutMemberships({ persist: true });
    return { ok: true, status: 200, data: result };
  }

  // --- BTMO NETWORK (CENTERS, INDIVIDUALS, REQUESTS, 30-DAY SUBSCRIPTIONS & DISPLAY CONFIG) ---
  _resolveBtmoActorUser(auth) {
    if (!auth || !auth.ok) return null;
    if (auth.audience === "user" && auth.user?.userId) return auth.user;
    if (auth.audience === "admin" && auth.admin?.username) {
      return {
        userId: `admin:${auth.admin.username}`,
        fullName: auth.admin.displayName || auth.admin.username,
        phone: auth.admin.phone || "",
      };
    }
    return null;
  }

  getBtmoPublicOverview() {
    ensureBtmoNetworkState(this.state, this.nowFn());
    return getBtmoPublicOverview(this.state, this.nowFn());
  }

  getMyBtmoStatus({ token }) {
    const auth = this.verifyToken(token);
    if (!auth.ok) return auth;
    const actorUser = this._resolveBtmoActorUser(auth);
    if (!actorUser) {
      return { ok: false, status: 401, code: "UNAUTHORIZED", message: "لطفاً وارد حساب کاربری خود شوید." };
    }
    const sweepRes = this._expireTimedOutMemberships({ persist: true });
    const res = getMyBtmoStatus(this.state, actorUser, {
      nowMs: this.nowFn(),
      pushNotification: (notif) => {
        try { this._dispatchMobilePushNotification(notif); } catch { /* ignore push error */ }
      },
    });
    if (sweepRes?.changed) this._persist();
    return res;
  }

  submitBtmoRequest({ token, trackType, serviceType, body = {} }) {
    const auth = this.verifyToken(token);
    if (!auth.ok) return auth;
    const actorUser = this._resolveBtmoActorUser(auth);
    if (!actorUser) {
      return { ok: false, status: 401, code: "UNAUTHORIZED", message: "برای ثبت درخواست ابتدا وارد حساب کاربری شوید." };
    }
    this._expireTimedOutMemberships({ persist: false });
    const nowMs = this.nowFn();
    const nowIso = new Date(nowMs).toISOString();
    if (auth.audience === "user" && auth.user) {
      syncUserProfileFromSubmission(
        auth.user,
        body && typeof body === "object" ? body : {},
        { usersMap: this.state.users, nowIso, confirmOverwrite: Boolean(body?.confirmProfileOverwrite) }
      );
    }
    const snapshot = buildApplicantProfileSnapshot(
      actorUser,
      body && typeof body === "object" ? body : {},
      nowIso
    );
    const enrichedBody = {
      ...(body && typeof body === "object" ? stripNationalIdKeys(body) : {}),
      applicantProfileSnapshot: snapshot,
    };
    const res = submitBtmoRequest(this.state, {
      user: actorUser,
      trackType,
      serviceType,
      body: enrichedBody,
      nowMs,
      pushNotification: (notif) => {
        try { this._dispatchMobilePushNotification(notif); } catch { /* ignore push error */ }
      },
    });
    if (res.ok) this._persist();
    return res;
  }

  requestBtmoIndividualDeletion({ token, individualId = "", reason = "" }) {
    const auth = this.verifyToken(token);
    if (!auth.ok) return auth;
    const actorUser = this._resolveBtmoActorUser(auth);
    if (!actorUser) {
      return { ok: false, status: 401, code: "UNAUTHORIZED", message: "لطفاً وارد حساب کاربری خود شوید." };
    }
    const res = requestBtmoIndividualDeletion(this.state, {
      user: actorUser,
      individualId,
      reason,
      nowMs: this.nowFn(),
    });
    if (res.ok) this._persist();
    return res;
  }

  getAdminBtmoWorkspace({ token }) {
    const auth = this.requireActiveAdmin(token);
    if (!auth.ok) return auth;
    this._expireTimedOutMemberships({ persist: true });
    return getAdminBtmoWorkspace(this.state, {
      admin: auth.admin,
      nowMs: this.nowFn(),
      pushNotification: (notif) => {
        try { this._dispatchMobilePushNotification(notif); } catch { /* ignore push error */ }
      },
    });
  }

  saveBtmoCenter({ token, center }) {
    const auth = this.requireActiveAdmin(token);
    if (!auth.ok) return auth;
    const res = saveBtmoCenter(this.state, { admin: auth.admin, center, nowMs: this.nowFn() });
    if (res.ok) this._persist();
    return res;
  }

  reorderBtmoCenters({ token, orderedIds }) {
    const auth = this.requireActiveAdmin(token);
    if (!auth.ok) return auth;
    const res = reorderBtmoCenters(this.state, { admin: auth.admin, orderedIds, nowMs: this.nowFn() });
    if (res.ok) this._persist();
    return res;
  }

  deleteBtmoCenter({ token, centerId, confirmDelete = false, reason = "" }) {
    const auth = this.requireActiveAdmin(token);
    if (!auth.ok) return auth;
    const res = deleteBtmoCenter(this.state, {
      admin: auth.admin,
      centerId,
      confirmDelete,
      reason,
      nowMs: this.nowFn(),
    });
    if (res.ok) this._persist();
    return res;
  }

  saveBtmoIndividual({ token, member }) {
    const auth = this.requireActiveAdmin(token);
    if (!auth.ok) return auth;
    const res = saveBtmoIndividual(this.state, { admin: auth.admin, member, nowMs: this.nowFn() });
    if (res.ok) this._persist();
    return res;
  }

  deleteBtmoIndividual({ token, individualId, confirmDelete = false, reason = "" }) {
    const auth = this.requireActiveAdmin(token);
    if (!auth.ok) return auth;
    const res = deleteBtmoIndividual(this.state, {
      admin: auth.admin,
      individualId,
      confirmDelete,
      reason,
      nowMs: this.nowFn(),
    });
    if (res.ok) this._persist();
    return res;
  }

  reviewBtmoRequest({ token, requestId, status, note = "" }) {
    const auth = this.requireActiveAdmin(token);
    if (!auth.ok) return auth;
    this._expireTimedOutMemberships({ persist: false });
    const res = reviewBtmoRequest(this.state, {
      admin: auth.admin,
      requestId,
      status,
      note,
      nowMs: this.nowFn(),
      pushNotification: (notif) => {
        try { this._dispatchMobilePushNotification(notif); } catch { /* ignore push error */ }
      },
    });
    if (res.ok) this._persist();
    return res;
  }

  manageBtmoSubscription({ token, subscriptionId, action, reason = "", status = "", startAtMs = 0, endAtMs = 0, days = 30 }) {
    const auth = this.requireActiveAdmin(token);
    if (!auth.ok) return auth;
    this._expireTimedOutMemberships({ persist: false });
    const res = manageBtmoSubscription(this.state, {
      admin: auth.admin,
      subscriptionId,
      action,
      reason,
      status,
      startAtMs,
      endAtMs,
      days,
      nowMs: this.nowFn(),
      pushNotification: (notif) => {
        try { this._dispatchMobilePushNotification(notif); } catch { /* ignore push error */ }
      },
    });
    if (res.ok) this._persist();
    return res;
  }

  saveBtmoDisplayConfig({ token, displayConfig }) {
    const auth = this.requireActiveAdmin(token);
    if (!auth.ok) return auth;
    const res = saveBtmoDisplayConfig(this.state, { admin: auth.admin, displayConfig, nowMs: this.nowFn() });
    if (res.ok) this._persist();
    return res;
  }

  deleteBtmoDisplayItem({ token, itemId, confirmDelete = false }) {
    const auth = this.requireActiveAdmin(token);
    if (!auth.ok) return auth;
    const res = deleteBtmoDisplayItem(this.state, {
      admin: auth.admin,
      itemId,
      confirmDelete,
      nowMs: this.nowFn(),
    });
    if (res.ok) this._persist();
    return res;
  }

  getMyBtmoMembershipStatus({ token }) {
    const auth = this.verifyToken(token);
    if (!auth.ok) return auth;
    this._expireTimedOutMemberships({ persist: false });
    const nowMs = this.nowFn();
    if (auth.audience !== "user" || !auth.user?.userId) {
      return {
        ok: true,
        status: 200,
        data: resolveUserBtmoMembershipGate(this.state, "", nowMs),
      };
    }
    return {
      ok: true,
      status: 200,
      data: resolveUserBtmoMembershipGate(this.state, auth.user.userId, nowMs),
    };
  }

  submitEventPerformerApplication({ token, eventKey, formData = {} }) {
    const auth = this.verifyToken(token);
    if (!auth.ok) return auth;
    if (auth.audience !== "user" || !auth.user?.userId) {
      return { ok: false, status: 403, code: "USER_SESSION_REQUIRED", message: "این فرم فقط برای حساب کاربری متقاضی در دسترس است." };
    }
    this._expireTimedOutMemberships({ persist: false });
    const res = submitEventPerformerApplicationPure(this.state, {
      user: auth.user,
      eventKey,
      formData,
      nowMs: this.nowFn(),
      pushNotification: (notif) => {
        try { this._dispatchMobilePushNotification(notif); } catch { /* ignore push error */ }
      },
    });
    if (res.ok) this._persist();
    return res;
  }

  listMyPerformerApplications({ token, eventKey = "" }) {
    const auth = this.verifyToken(token);
    if (!auth.ok) return auth;
    if (auth.audience !== "user" || !auth.user?.userId) {
      return { ok: true, status: 200, data: { applications: [], serverNowMs: this.nowFn() } };
    }
    return listMyPerformerApplicationsPure(this.state, { user: auth.user, eventKey });
  }

  listAdminPerformerApplications({ token, eventKey = "", status = "" }) {
    const auth = this.requireActiveAdmin(token);
    if (!auth.ok) return auth;
    return listAdminPerformerApplicationsPure(this.state, { admin: auth.admin, eventKey, status });
  }

  reviewEventPerformerApplication({ token, applicationId, status, reviewerNotes = "", rejectionReason = "" }) {
    const auth = this.requireActiveAdmin(token);
    if (!auth.ok) return auth;
    const res = reviewEventPerformerApplicationPure(this.state, {
      admin: auth.admin,
      applicationId,
      status,
      reviewerNotes,
      rejectionReason,
      nowMs: this.nowFn(),
      pushNotification: (notif) => {
        try { this._dispatchMobilePushNotification(notif); } catch { /* ignore push error */ }
      },
    });
    if (res.ok) this._persist();
    return res;
  }

  listBtmoSyncLogs({ token, userId = "", status = "", limit = 100 }) {
    const auth = this.requireActiveAdmin(token);
    if (!auth.ok) return auth;
    return listBtmoSyncLogsPure(this.state, { admin: auth.admin, userId, status, limit });
  }

  retryBtmoMembershipSyncLog({ token, syncLogId }) {
    const auth = this.requireActiveAdmin(token);
    if (!auth.ok) return auth;
    const res = retryBtmoMembershipSyncLogPure(this.state, {
      admin: auth.admin,
      syncLogId,
      nowMs: this.nowFn(),
    });
    if (res.ok) this._persist();
    return res;
  }

  getAdminMembersDirectory({ token }) {
    const auth = this.requireActiveAdmin(token);
    if (!auth.ok) return auth;
    return buildAdminMembersDirectoryPure(this.state, { admin: auth.admin, nowMs: this.nowFn() });
  }

  getAdminMemberDossier({ token, userId }) {
    const auth = this.requireActiveAdmin(token);
    if (!auth.ok) return auth;
    return buildAdminMemberDossierPure(this.state, { admin: auth.admin, userId, nowMs: this.nowFn() });
  }

  _canAdminAccessFullSection(admin, requiredPermission) {
    if (!admin) return false;
    if (admin.role === "Owner") return true;
    const perms = Array.isArray(admin.permissions) ? admin.permissions : [];
    if (!requiredPermission) return true;
    return hasEffectivePermission(perms, requiredPermission);
  }

  getFullAdminCatalog({ token }) {
    const auth = this.requireActiveAdmin(token);
    if (!auth.ok) return auth;
    ensureFullAdminState(this.state);
    const nowMs = this.nowFn();
    const visibleSections = FULL_ADMIN_SECTIONS.filter((sec) =>
      auth.admin.role === "Owner" ||
      this._canAdminAccessFullSection(auth.admin, sec.requiredPermission) ||
      (sec.key === "PROGRAMS" && this._canAdminAccessFullSection(auth.admin, "PAGES"))
    );
    const canViewRequests = this._canAdminAccessFullSection(auth.admin, "REQUESTS");
    const stats = computeFullAdminLiveStats(this.state, nowMs);
    return {
      ok: true,
      status: 200,
      data: {
        sections: visibleSections,
        allSectionsCount: FULL_ADMIN_SECTIONS.length,
        stats,
        pageCmsConfigs: this.state.pageCmsConfigs,
        requestSections: canViewRequests ? CENTRAL_REQUEST_SECTIONS : [],
        canEditPages: this._canAdminAccessFullSection(auth.admin, "PAGES"),
        canEditEvents: this._canAdminAccessFullSection(auth.admin, "EVENTS"),
        canManageRequests: canViewRequests,
        serverNowMs: nowMs,
      },
    };
  }

  getFullAdminPageCms({ token, pageKey = "" }) {
    const auth = this.requireActiveAdmin(token);
    if (!auth.ok) return auth;
    ensureFullAdminState(this.state);
    const cleanKey = String(pageKey || "").trim();
    if (cleanKey) {
      if (!isValidPageCmsKey(cleanKey)) {
        return { ok: false, status: 400, code: "INVALID_PAGE_KEY", message: "شناسه صفحه معتبر نیست." };
      }
      return {
        ok: true,
        status: 200,
        data: {
          pageKey: cleanKey,
          config: this.state.pageCmsConfigs[cleanKey] || null,
          stats: computeFullAdminLiveStats(this.state, this.nowFn()),
        },
      };
    }
    return {
      ok: true,
      status: 200,
      data: {
        configs: this.state.pageCmsConfigs,
        stats: computeFullAdminLiveStats(this.state, this.nowFn()),
      },
    };
  }

  saveFullAdminPageCms({ token, pageKey, config = {} }) {
    const auth = this.requireActiveAdmin(token);
    if (!auth.ok) return auth;
    const cleanKey = String(pageKey || "").trim();
    if (!isValidPageCmsKey(cleanKey)) {
      return { ok: false, status: 400, code: "INVALID_PAGE_KEY", message: "شناسه صفحه برای ذخیره CMS معتبر نیست." };
    }
    const meta = findSubBranchByKey(cleanKey);
    const isEventOrWorkshop = meta?.subBranch?.sectionKey === "EVENTS" || meta?.subBranch?.sectionKey === "WORKSHOPS";
    const allowed = auth.admin.role === "Owner" ||
      this._canAdminAccessFullSection(auth.admin, "PAGES") ||
      (isEventOrWorkshop && this._canAdminAccessFullSection(auth.admin, "EVENTS"));
    if (!allowed) {
      return {
        ok: false,
        status: 403,
        code: "INSUFFICIENT_PERMISSION",
        message: "مجوز ویرایش محتوای این صفحه برای حساب شما فعال نیست.",
      };
    }
    ensureFullAdminState(this.state);
    const nowMs = this.nowFn();
    const actor = auth.admin.username || auth.admin.fullName || auth.admin.adminId || "admin";
    const sanitized = sanitizePageCmsConfig(cleanKey, config || {}, actor, nowMs);
    this.state.pageCmsConfigs[cleanKey] = sanitized;
    this._persist();
    return {
      ok: true,
      status: 200,
      data: {
        pageKey: cleanKey,
        config: sanitized,
        stats: computeFullAdminLiveStats(this.state, nowMs),
      },
    };
  }

  getPublicPageCms({ pageKey = "" } = {}) {
    ensureFullAdminState(this.state);
    const cleanKey = String(pageKey || "").trim();
    const isLive = (cfg) => Boolean(cfg && cfg.published !== false && cfg.active !== false);
    if (cleanKey) {
      const cfg = this.state.pageCmsConfigs[cleanKey];
      if (!isLive(cfg)) {
        return { ok: true, status: 200, data: { pageKey: cleanKey, config: null } };
      }
      const { updatedBy: _omit, ...publicCfg } = cfg;
      return { ok: true, status: 200, data: { pageKey: cleanKey, config: publicCfg } };
    }
    const published = {};
    for (const [k, cfg] of Object.entries(this.state.pageCmsConfigs)) {
      if (isLive(cfg)) {
        const { updatedBy: _omit, ...publicCfg } = cfg;
        published[k] = publicCfg;
      }
    }
    return { ok: true, status: 200, data: { configs: published } };
  }

  listCentralAllRequests({
    token,
    sectionKey = "ALL",
    subBranchKey = "",
    requestKind = "ALL",
    status = "ALL",
    search = "",
    sortBy = "newest",
  }) {
    const auth = this.requireActiveAdmin(token, { requiredPermission: "REQUESTS" });
    if (!auth.ok) return auth;
    ensureFullAdminState(this.state);
    const nowMs = this.nowFn();
    const aggregated = collectAllUnifiedRequests(this.state, {
      sectionKey,
      subBranchKey,
      requestKind,
      status,
      search,
      sortBy,
      nowMs,
    });
    return {
      ok: true,
      status: 200,
      data: {
        ...aggregated,
        auditLogs: this.state.centralRequestAuditLogs.slice(-80).reverse(),
        serverNowMs: nowMs,
      },
    };
  }

  actOnCentralRequest({
    token,
    sourceType,
    sourceId,
    action = "",
    status = "",
    note = "",
    assignedTo = undefined,
  }) {
    const auth = this.requireActiveAdmin(token, { requiredPermission: "REQUESTS" });
    if (!auth.ok) return auth;
    const actor = auth.admin.username || auth.admin.fullName || auth.admin.adminId || "admin";
    const res = mutateCentralRequest(this.state, {
      sourceType,
      sourceId,
      action,
      status,
      note,
      assignedTo,
      actor,
      nowMs: this.nowFn(),
    });
    if (res.ok) this._persist();
    return res;
  }
}

export { BetmoAuthService as AdminAuthService, BetmoAuthService as BtmoAuthService };
