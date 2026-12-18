import crypto from "node:crypto";
import {
  canAdminManageSection,
  canAdminViewApplicantPii,
  maskPhoneNumber,
} from "./sectionMembershipModule.mjs";
import {
  computeSpacePermissions,
  isActorBlockedInSpace,
  isSafeObjectKey,
  isSafeSocialSpaceMediaUrl,
  normalizeSpaceIdentity,
  normalizeSpaceRecord,
  publicRoomIdForSpace,
  resolveActorIdFromAuth,
  resolveCommunityRole,
  resolveMembershipStatusForUser,
} from "./socialSpaceModule.mjs";

export const RSVP_STATUSES = Object.freeze({
  GOING: "GOING",
  MAYBE: "MAYBE",
  NOT_GOING: "NOT_GOING",
});

export const REGISTRATION_STATES = Object.freeze({
  CONFIRMED: "CONFIRMED",
  WAITLISTED: "WAITLISTED",
  CANCELLED: "CANCELLED",
  REMOVED: "REMOVED",
});

export const SUPPORTED_TIMEZONES = new Set(["Asia/Tehran", "UTC"]);
const DEFAULT_EVENT_DURATION_MS = 3 * 60 * 60 * 1000;
const DAY_MS = 24 * 60 * 60 * 1000;
const HOUR_MS = 60 * 60 * 1000;
const NEARBY_WINDOW_MS = 14 * DAY_MS;

function newId(prefix) {
  return `${prefix}_${crypto.randomBytes(6).toString("hex")}`;
}

function cleanStr(raw, maxLen = 400) {
  return String(raw ?? "").trim().slice(0, maxLen);
}

function cleanEpoch(raw) {
  const num = Number(raw);
  if (!Number.isFinite(num) || num <= 0) return 0;
  return Math.floor(num);
}

function cleanTimezone(raw) {
  const tz = cleanStr(raw, 40);
  return SUPPORTED_TIMEZONES.has(tz) ? tz : "Asia/Tehran";
}

function ensureCmsArrays(svc) {
  if (!svc.state.cmsItems || typeof svc.state.cmsItems !== "object") {
    svc.state.cmsItems = {};
  }
  if (!Array.isArray(svc.state.cmsItems.events)) {
    svc.state.cmsItems.events = [];
  }
  if (!Array.isArray(svc.state.cmsItems.event_countdown_timers)) {
    svc.state.cmsItems.event_countdown_timers = [];
  }
}

function ensureRegistrationsStore(svc) {
  if (
    !svc.state.socialEventRegistrations ||
    typeof svc.state.socialEventRegistrations !== "object" ||
    Array.isArray(svc.state.socialEventRegistrations)
  ) {
    svc.state.socialEventRegistrations = {};
  }
  return svc.state.socialEventRegistrations;
}

function ensureRemindersStore(svc) {
  if (
    !svc.state.socialEventRemindersSent ||
    typeof svc.state.socialEventRemindersSent !== "object" ||
    Array.isArray(svc.state.socialEventRemindersSent)
  ) {
    svc.state.socialEventRemindersSent = {};
  }
  return svc.state.socialEventRemindersSent;
}

function ensureSpaceRecord(svc, spaceKey) {
  if (!svc.state.socialSpaces || typeof svc.state.socialSpaces !== "object" || Array.isArray(svc.state.socialSpaces)) {
    svc.state.socialSpaces = {};
  }
  const has = Object.prototype.hasOwnProperty.call(svc.state.socialSpaces, spaceKey);
  return normalizeSpaceRecord(has ? svc.state.socialSpaces[spaceKey] : null, spaceKey);
}

function buildActorContext(svc, auth, ident, nowMs) {
  const spaceRecord = ensureSpaceRecord(svc, ident.spaceKey);
  const publicRoomId = publicRoomIdForSpace(ident.sectionType, ident.sectionId, ident.rawId);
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
  return { spaceRecord, publicRoomId, actorId, blockInfo, membership, role, permissions };
}

function resolveEventIdentity(ev) {
  if (!ev || typeof ev !== "object") return null;
  const sType = cleanStr(ev.sectionType || "", 32).toUpperCase();
  const sId = cleanStr(ev.sectionId || ev.clubId || ev.houseId || ev.organizationId || ev.venueId || "", 128);
  if (sType && sId) {
    return normalizeSpaceIdentity(sType, sId);
  }
  if (ev.spaceKey && String(ev.spaceKey).includes(":")) {
    const [t, ...rest] = String(ev.spaceKey).split(":");
    return normalizeSpaceIdentity(t, rest.join(":"));
  }
  return null;
}

function canAdminManageEventByPermission(auth, permissionKey = "EVENTS_EDIT") {
  if (!auth?.ok || auth.audience !== "admin" || !auth.admin) return false;
  const role = String(auth.admin.role || "").trim();
  if (role === "Owner" || role === "System Owner" || role === "Super Admin") return true;
  const perms = Array.isArray(auth.admin.permissions) ? auth.admin.permissions : [];
  if (perms.includes("ALL") || perms.includes("EVENTS") || perms.includes(permissionKey)) {
    return true;
  }
  return false;
}

function canManageSocialEvent(svc, auth, ev, nowMs, permissionKey = "EVENTS_EDIT") {
  if (!auth?.ok) return { allowed: false, ident: null, ctx: null };
  const ident = resolveEventIdentity(ev);
  if (auth.audience === "admin") {
    const admin = auth.admin;
    const role = String(admin?.role || "").trim();
    if (role === "Owner" || role === "System Owner" || role === "Super Admin") {
      return { allowed: true, ident, ctx: ident ? buildActorContext(svc, auth, ident, nowMs) : null };
    }
    if (ident) {
      if (canAdminManageSection(admin, ident.sectionType, ident.sectionId)) {
        return { allowed: true, ident, ctx: buildActorContext(svc, auth, ident, nowMs) };
      }
      const ctx = buildActorContext(svc, auth, ident, nowMs);
      if (ctx.permissions.canManageInfo || ctx.permissions.canManageContent) {
        return { allowed: true, ident, ctx };
      }
      // Org Manager / scoped admin must NOT cross into another space
      const hasSectionScope = Boolean(admin?.managedSectionType || admin?.managedSectionId || admin?.organizationId);
      if (!hasSectionScope && canAdminManageEventByPermission(auth, permissionKey)) {
        return { allowed: true, ident, ctx };
      }
      return { allowed: false, ident, ctx };
    }
    return { allowed: canAdminManageEventByPermission(auth, permissionKey), ident: null, ctx: null };
  }
  if (!ident) return { allowed: false, ident: null, ctx: null };
  const ctx = buildActorContext(svc, auth, ident, nowMs);
  const allowed = Boolean(!ctx.blockInfo && (ctx.role === "MAIN_ADMIN" || ctx.role === "COMMUNITY_MANAGER"));
  return { allowed, ident, ctx };
}

function canCreateEventInSpace(svc, auth, ident, nowMs) {
  if (!auth?.ok) return { allowed: false, ctx: null };
  const ctx = buildActorContext(svc, auth, ident, nowMs);
  if (ctx.blockInfo) return { allowed: false, ctx };
  if (auth.audience === "admin") {
    const admin = auth.admin;
    const role = String(admin?.role || "").trim();
    if (role === "Owner" || role === "System Owner" || role === "Super Admin") {
      return { allowed: true, ctx };
    }
    if (canAdminManageSection(admin, ident.sectionType, ident.sectionId)) {
      return { allowed: true, ctx };
    }
    const hasSectionScope = Boolean(admin?.managedSectionType || admin?.managedSectionId || admin?.organizationId);
    if (!hasSectionScope && (canAdminManageEventByPermission(auth, "EVENTS_CREATE") || canAdminManageEventByPermission(auth, "EVENTS"))) {
      return { allowed: true, ctx };
    }
    return { allowed: false, ctx };
  }
  return { allowed: ctx.role === "MAIN_ADMIN" || ctx.role === "COMMUNITY_MANAGER", ctx };
}

export function effectiveEventStatus(ev, nowMs = Date.now()) {
  const raw = cleanStr(ev?.status || "PUBLISHED", 32).toUpperCase();
  if (raw === "CANCELLED" || raw === "DRAFT" || raw === "ARCHIVED") return raw;
  const startMs = cleanEpoch(ev?.startEpochMs);
  const endMs = cleanEpoch(ev?.endEpochMs);
  if (endMs > 0 && nowMs >= endMs) return "ENDED";
  if (endMs <= 0 && startMs > 0 && nowMs >= startMs + DEFAULT_EVENT_DURATION_MS) return "ENDED";
  if (startMs > 0 && nowMs >= startMs) return "ONGOING";
  if (raw === "SCHEDULED") {
    const publishMs = cleanEpoch(ev?.publishAtEpochMs);
    if (publishMs > 0 && nowMs >= publishMs) return "PUBLISHED";
    return "SCHEDULED";
  }
  return raw === "ENDED" ? "ENDED" : "PUBLISHED";
}

function getEventRegMap(svc, eventId, { mutate = false } = {}) {
  const store = ensureRegistrationsStore(svc);
  if (!isSafeObjectKey(eventId)) return {};
  const exists = Object.prototype.hasOwnProperty.call(store, eventId);
  if (!exists) {
    if (!mutate) return {};
    store[eventId] = {};
  }
  const map = store[eventId];
  if (!map || typeof map !== "object" || Array.isArray(map)) {
    if (!mutate) return {};
    store[eventId] = {};
  }
  return store[eventId];
}

export function computeRsvpSummary(svc, ev) {
  const eventId = cleanStr(ev?.id, 128);
  const maxCapacity = Math.max(0, Number.parseInt(String(ev?.maxCapacity ?? 0), 10) || 0);
  const map = getEventRegMap(svc, eventId);
  let goingCount = 0;
  let maybeCount = 0;
  let notGoingCount = 0;
  let waitlistedCount = 0;
  for (const [k, rec] of Object.entries(map)) {
    if (!isSafeObjectKey(k) || !rec || typeof rec !== "object") continue;
    const regState = cleanStr(rec.registrationState || REGISTRATION_STATES.CONFIRMED, 24).toUpperCase();
    if (regState === REGISTRATION_STATES.REMOVED || regState === REGISTRATION_STATES.CANCELLED) continue;
    if (regState === REGISTRATION_STATES.WAITLISTED) {
      waitlistedCount += 1;
      continue;
    }
    const rsvp = cleanStr(rec.rsvpStatus || "", 24).toUpperCase();
    if (rsvp === RSVP_STATUSES.GOING) goingCount += 1;
    else if (rsvp === RSVP_STATUSES.MAYBE) maybeCount += 1;
    else if (rsvp === RSVP_STATUSES.NOT_GOING) notGoingCount += 1;
  }
  const registeredCount = goingCount;
  const remainingCapacity = maxCapacity > 0 ? Math.max(0, maxCapacity - goingCount) : -1;
  return {
    goingCount,
    maybeCount,
    notGoingCount,
    waitlistedCount,
    registeredCount,
    maxCapacity,
    remainingCapacity,
    isFull: maxCapacity > 0 && goingCount >= maxCapacity,
  };
}

function findLinkedTimer(svc, eventId) {
  ensureCmsArrays(svc);
  return svc.state.cmsItems.event_countdown_timers.find(
    (t) => t && cleanStr(t.eventId, 128) === cleanStr(eventId, 128)
  ) || null;
}

function countdownScopeForSectionType(sectionType) {
  const t = String(sectionType || "").trim().toUpperCase();
  if (t === "CLUB") return "CLUBS";
  if (t === "HALL") return "HALLS";
  return "ALL";
}

function syncLinkedCountdownTimer(svc, ev, nowIso, { showCountdown = undefined, isCancelled = false } = {}) {
  ensureCmsArrays(svc);
  const startMs = cleanEpoch(ev.startEpochMs);
  const existingIdx = svc.state.cmsItems.event_countdown_timers.findIndex(
    (t) => t && cleanStr(t.eventId, 128) === cleanStr(ev.id, 128)
  );
  const existing = existingIdx >= 0 ? svc.state.cmsItems.event_countdown_timers[existingIdx] : null;
  if (startMs <= 0 && !existing) return null;

  const timerActive =
    showCountdown !== undefined
      ? Boolean(showCountdown) && ev.active !== false
      : existing
        ? existing.active !== false && ev.active !== false
        : ev.active !== false && startMs > 0;

  const scope = existing?.categoryScope || countdownScopeForSectionType(ev.sectionType);
  const placement = existing?.displayPlacement || (ev.featuredOnHome ? "HOME_AND_EVENT" : "EVENT_ONLY");
  const timer = {
    ...(existing || {}),
    id: existing?.id || `timer_ev_${ev.id}`,
    eventId: ev.id,
    title: cleanStr(ev.title, 180),
    displayTitle: cleanStr(ev.title, 180),
    description: cleanStr(ev.shortDescription || ev.description, 500),
    subText: cleanStr(ev.shortDescription || ev.location, 240),
    location: cleanStr(ev.location || ev.fullAddress, 240),
    eventDateText: cleanStr(ev.dateText, 120),
    eventTimeText: cleanStr(ev.timeText, 120),
    targetEpochMs: startMs || cleanEpoch(existing?.targetEpochMs),
    posterUrl: cleanStr(ev.imageUrl, 500),
    registrationUrl: cleanStr(ev.registrationLink, 500),
    ticketUrl: cleanStr(ev.ticketUrl, 500),
    contactPhone: cleanStr(ev.organizerPhone || ev.supportPhone, 40),
    categoryScope: scope,
    displayPlacement: placement,
    active: timerActive,
    showDays: existing?.showDays !== false,
    showHours: existing?.showHours !== false,
    showMinutes: existing?.showMinutes !== false,
    showSeconds: existing?.showSeconds !== false,
    expiredMessage: existing?.expiredMessage || "این رویداد هم‌اکنون در حال برگزاری یا به پایان رسیده است.",
    cancelledMessage: isCancelled
      ? (cleanStr(ev.cancellationReason, 240)
        ? `این رویداد لغو شده است: ${cleanStr(ev.cancellationReason, 240)}`
        : "این رویداد توسط برگزارکننده لغو شده است.")
      : (existing?.cancelledMessage || "این رویداد توسط برگزارکننده لغو شده است."),
    sectionType: cleanStr(ev.sectionType, 32).toUpperCase(),
    sectionId: cleanStr(ev.sectionId, 128),
    spaceKey: cleanStr(ev.spaceKey, 180),
    updatedAt: nowIso,
    createdAt: existing?.createdAt || nowIso,
  };

  if (existingIdx >= 0) {
    svc.state.cmsItems.event_countdown_timers[existingIdx] = timer;
  } else {
    svc.state.cmsItems.event_countdown_timers.unshift(timer);
  }
  return timer;
}

async function emitUsersNotification(svc, {
  userIds,
  title,
  body,
  routeKey,
  category = "EVENTS",
  imageUrl = "",
  dedupKey = "",
  sectionType = "",
  sectionId = "",
  actorUsername = "system",
  nowMs,
}) {
  const uniqueIds = Array.from(new Set((userIds || []).map((x) => cleanStr(x, 128)).filter(Boolean)));
  if (uniqueIds.length === 0) return null;
  if (!Array.isArray(svc.state.notifications)) {
    svc.state.notifications = [];
  }
  const cleanDedup = cleanStr(dedupKey, 160);
  if (cleanDedup) {
    const existing = svc.state.notifications.find((n) => n && !n.isDeleted && n.dedupKey === cleanDedup);
    if (existing) return existing;
  }
  const nowIso = new Date(nowMs).toISOString();
  const notif = {
    id: newId("notif"),
    audienceMode: uniqueIds.length === 1 ? "SPECIFIC_USER" : "SPECIFIC_USERS",
    targetUserId: uniqueIds.length === 1 ? uniqueIds[0] : "",
    targetUserIds: uniqueIds,
    targetRole: "",
    targetOrganizationId: "",
    targetSectionType: cleanStr(sectionType, 40).toUpperCase(),
    targetSectionId: cleanStr(sectionId, 128),
    targetMembershipStatus: "",
    targetSummary: `${uniqueIds.length} شرکت‌کننده رویداد`,
    title: cleanStr(title, 160),
    body: cleanStr(body, 1500),
    category: cleanStr(category, 40).toUpperCase() || "EVENTS",
    routeKey: cleanStr(routeKey, 140) || "HOME",
    imageUrl: isSafeSocialSpaceMediaUrl(imageUrl) ? cleanStr(imageUrl, 500) : "",
    publishedAt: nowIso,
    status: "PUBLISHED",
    scheduledAt: "",
    dedupKey: cleanDedup,
    deliveryStatus: "PENDING",
    deliveredCount: 0,
    failedCount: 0,
    targetedRecipientsCount: uniqueIds.length,
    targetedTokensCount: 0,
    createdBy: cleanStr(actorUsername, 80) || "system",
    readBy: [],
    isRead: false,
    createdAt: nowIso,
  };
  svc.state.notifications.unshift(notif);
  if (typeof svc._dispatchMobilePushNotification === "function") {
    try {
      await svc._dispatchMobilePushNotification(notif);
    } catch {
      // Non-fatal: notification record stays persisted in inbox
    }
  }
  return notif;
}

function getRegisteredRecipientIds(svc, eventId, { includeMaybe = true } = {}) {
  const map = getEventRegMap(svc, eventId);
  const out = [];
  for (const [uid, rec] of Object.entries(map)) {
    if (!isSafeObjectKey(uid) || !rec || typeof rec !== "object") continue;
    const regState = cleanStr(rec.registrationState || REGISTRATION_STATES.CONFIRMED, 24).toUpperCase();
    if (regState !== REGISTRATION_STATES.CONFIRMED && regState !== REGISTRATION_STATES.WAITLISTED) continue;
    const rsvp = cleanStr(rec.rsvpStatus || "", 24).toUpperCase();
    if (rsvp === RSVP_STATUSES.GOING || (includeMaybe && rsvp === RSVP_STATUSES.MAYBE)) {
      out.push(uid);
    }
  }
  return out;
}

function decorateEvent(svc, ev, auth, nowMs) {
  const effStatus = effectiveEventStatus(ev, nowMs);
  const rsvpSummary = computeRsvpSummary(svc, ev);
  const linkedTimer = findLinkedTimer(svc, ev.id);
  const map = getEventRegMap(svc, ev.id);
  const myActorId = auth?.ok ? resolveActorIdFromAuth(auth) : "";
  const myRec = myActorId && isSafeObjectKey(myActorId) && Object.prototype.hasOwnProperty.call(map, myActorId)
    ? map[myActorId]
    : null;
  const deadlineMs = cleanEpoch(ev.registrationDeadlineEpochMs);
  const isRegistrationClosed =
    effStatus === "CANCELLED" ||
    effStatus === "ENDED" ||
    effStatus === "ARCHIVED" ||
    ev.registrationEnabled === false ||
    (deadlineMs > 0 && nowMs > deadlineMs);
  const manageCheck = canManageSocialEvent(svc, auth, ev, nowMs, "EVENTS_EDIT");
  return {
    ...ev,
    effectiveStatus: effStatus,
    linkedTimerId: linkedTimer?.id || "",
    countdownTargetEpochMs: cleanEpoch(ev.startEpochMs) || cleanEpoch(linkedTimer?.targetEpochMs),
    rsvpSummary,
    myRsvpStatus: myRec && myRec.registrationState !== REGISTRATION_STATES.REMOVED
      ? cleanStr(myRec.rsvpStatus, 24)
      : "",
    myRegistrationState: myRec ? cleanStr(myRec.registrationState, 24) : "",
    isRegistrationClosed,
    canManage: manageCheck.allowed,
    linkedTimer: linkedTimer || null,
  };
}

function validateEventUrls(input) {
  const urlFields = ["imageUrl", "registrationLink", "ticketUrl", "websiteUrl", "videoLink", "mapUrl"];
  for (const field of urlFields) {
    const val = cleanStr(input[field], 500);
    if (val && !isSafeSocialSpaceMediaUrl(val)) {
      return { ok: false, field, message: "نشانی اینترنتی واردشده معتبر یا ایمن نیست." };
    }
  }
  return { ok: true };
}

function extractJalaliYearMonth(epochMs, tz = "Asia/Tehran") {
  // Approximate/exact UTC-to-Jalali conversion using standard algorithm
  const offsetMs = tz === "UTC" ? 0 : 3.5 * HOUR_MS;
  const d = new Date(epochMs + offsetMs);
  let gy = d.getUTCFullYear();
  const gm = d.getUTCMonth() + 1;
  const gd = d.getUTCDate();
  const gDaysInMonth = [0, 31, 59, 90, 120, 151, 181, 212, 243, 273, 304, 334];
  const gy2 = gm > 2 ? gy + 1 : gy;
  let days =
    355666 +
    365 * gy +
    Math.floor((gy2 + 3) / 4) -
    Math.floor((gy2 + 99) / 100) +
    Math.floor((gy2 + 399) / 400) +
    gd +
    gDaysInMonth[gm - 1];
  let jy = -1595 + 33 * Math.floor(days / 12053);
  days %= 12053;
  jy += 4 * Math.floor(days / 1461);
  days %= 1461;
  if (days > 365) {
    jy += Math.floor((days - 1) / 365);
    days = (days - 1) % 365;
  }
  let jm;
  let jd;
  if (days < 186) {
    jm = 1 + Math.floor(days / 31);
    jd = 1 + (days % 31);
  } else {
    jm = 7 + Math.floor((days - 186) / 30);
    jd = 1 + ((days - 186) % 30);
  }
  return { jy, jm, jd };
}

export function listSocialEvents(svc, {
  token = null,
  sectionType = "",
  sectionId = "",
  bucket = "ALL",
  year = 0,
  month = 0,
  includeDraft = false,
} = {}) {
  ensureCmsArrays(svc);
  const nowMs = svc.nowFn();
  const auth = token ? svc.verifyToken(token) : { ok: false };
  const cleanBucket = cleanStr(bucket || "ALL", 24).toUpperCase();
  const targetYear = Number.parseInt(String(year || 0), 10) || 0;
  const targetMonth = Number.parseInt(String(month || 0), 10) || 0;

  let ident = null;
  let aliasSet = null;
  if (sectionType && sectionId) {
    ident = normalizeSpaceIdentity(sectionType, sectionId);
    if (!ident) {
      return { ok: false, status: 400, code: "INVALID_SPACE", message: "شناسه مجموعه معتبر نیست." };
    }
    aliasSet = new Set(ident.aliases.map((a) => String(a).trim().toLowerCase()));
  }

  let items = svc.state.cmsItems.events
    .filter((ev) => ev && ev.active !== false)
    .filter((ev) => {
      if (!ident) return true;
      const evType = cleanStr(ev.sectionType || "", 32).toUpperCase();
      const evOwner = cleanStr(ev.sectionId || ev.organizationId || ev.venueId || ev.clubId || ev.houseId || "", 128).toLowerCase();
      if (evType && evType !== ident.sectionType) return false;
      if (ev.spaceKey && ev.spaceKey === ident.spaceKey) return true;
      return Boolean(evOwner && aliasSet.has(evOwner));
    })
    .map((ev) => decorateEvent(svc, ev, auth, nowMs))
    .filter((ev) => {
      if (ev.effectiveStatus === "DRAFT" || ev.effectiveStatus === "ARCHIVED") {
        return Boolean(includeDraft && ev.canManage);
      }
      return true;
    });

  if (targetYear > 0 && targetMonth >= 1 && targetMonth <= 12) {
    items = items.filter((ev) => {
      const startMs = cleanEpoch(ev.startEpochMs);
      if (startMs <= 0) return false;
      const { jy, jm } = extractJalaliYearMonth(startMs, cleanTimezone(ev.timezoneId));
      return jy === targetYear && jm === targetMonth;
    });
  }

  if (cleanBucket === "UPCOMING") {
    items = items.filter((ev) => ev.effectiveStatus !== "ENDED" && ev.effectiveStatus !== "ARCHIVED");
    items.sort((a, b) => (cleanEpoch(a.startEpochMs) || Number.MAX_SAFE_INTEGER) - (cleanEpoch(b.startEpochMs) || Number.MAX_SAFE_INTEGER));
  } else if (cleanBucket === "NEARBY") {
    items = items.filter((ev) => {
      if (ev.effectiveStatus === "ENDED" || ev.effectiveStatus === "ARCHIVED" || ev.effectiveStatus === "CANCELLED") {
        return false;
      }
      const s = cleanEpoch(ev.startEpochMs);
      return s === 0 || s <= nowMs + NEARBY_WINDOW_MS;
    });
    items.sort((a, b) => (cleanEpoch(a.startEpochMs) || Number.MAX_SAFE_INTEGER) - (cleanEpoch(b.startEpochMs) || Number.MAX_SAFE_INTEGER));
    items = items.slice(0, 12);
  } else if (cleanBucket === "PAST") {
    items = items.filter((ev) => ev.effectiveStatus === "ENDED" || ev.effectiveStatus === "ARCHIVED");
    items.sort((a, b) => cleanEpoch(b.startEpochMs) - cleanEpoch(a.startEpochMs));
  } else {
    items.sort((a, b) => (cleanEpoch(a.startEpochMs) || 0) - (cleanEpoch(b.startEpochMs) || 0));
  }

  return {
    ok: true,
    status: 200,
    data: {
      nowMs,
      bucket: cleanBucket,
      spaceKey: ident?.spaceKey || "",
      events: items,
    },
  };
}

export function getSocialEventDetail(svc, { token = null, eventId }) {
  ensureCmsArrays(svc);
  const cleanId = cleanStr(eventId, 128);
  const ev = svc.state.cmsItems.events.find((x) => x && cleanStr(x.id, 128) === cleanId);
  if (!ev || ev.active === false) {
    return { ok: false, status: 404, code: "EVENT_NOT_FOUND", message: "رویداد مورد نظر پیدا نشد." };
  }
  const nowMs = svc.nowFn();
  const auth = token ? svc.verifyToken(token) : { ok: false };
  const decorated = decorateEvent(svc, ev, auth, nowMs);
  if ((decorated.effectiveStatus === "DRAFT" || decorated.effectiveStatus === "ARCHIVED") && !decorated.canManage) {
    return { ok: false, status: 404, code: "EVENT_NOT_FOUND", message: "رویداد مورد نظر پیدا نشد." };
  }
  return {
    ok: true,
    status: 200,
    data: {
      nowMs,
      event: decorated,
      linkedTimer: decorated.linkedTimer,
    },
  };
}

export function createSocialEvent(svc, { token, sectionType, sectionId, payload = {} }) {
  const auth = svc.verifyToken(token);
  if (!auth.ok) return auth;
  const ident = normalizeSpaceIdentity(sectionType, sectionId);
  if (!ident) {
    return { ok: false, status: 400, code: "INVALID_SPACE", message: "شناسه مجموعه معتبر نیست." };
  }
  const nowMs = svc.nowFn();
  const nowIso = new Date(nowMs).toISOString();
  const perm = canCreateEventInSpace(svc, auth, ident, nowMs);
  if (!perm.allowed) {
    return { ok: false, status: 403, code: "FORBIDDEN", message: "شما مجوز ایجاد رویداد در این مجموعه را ندارید." };
  }
  const title = cleanStr(payload.title, 180);
  if (!title) {
    return { ok: false, status: 400, code: "INVALID_TITLE", message: "عنوان رویداد الزامی است." };
  }
  const urlCheck = validateEventUrls(payload);
  if (!urlCheck.ok) {
    return { ok: false, status: 400, code: "INVALID_URL", message: urlCheck.message };
  }
  const startEpochMs = cleanEpoch(payload.startEpochMs);
  if (startEpochMs <= 0) {
    return { ok: false, status: 400, code: "INVALID_SCHEDULE", message: "تاریخ و ساعت شروع رویداد الزامی است." };
  }
  const endEpochMs = cleanEpoch(payload.endEpochMs);
  if (endEpochMs > 0 && endEpochMs < startEpochMs) {
    return { ok: false, status: 400, code: "INVALID_SCHEDULE", message: "زمان پایان نمی‌تواند پیش از شروع رویداد باشد." };
  }
  const maxCapacity = Math.max(0, Number.parseInt(String(payload.maxCapacity ?? 0), 10) || 0);
  const registrationDeadlineEpochMs = cleanEpoch(payload.registrationDeadlineEpochMs);
  if (registrationDeadlineEpochMs > 0 && registrationDeadlineEpochMs > endEpochMs && endEpochMs > 0) {
    return { ok: false, status: 400, code: "INVALID_DEADLINE", message: "مهلت ثبت‌نام باید پیش از پایان رویداد باشد." };
  }

  const actorLabel = auth.audience === "admin"
    ? cleanStr(auth.admin?.displayName || auth.admin?.username, 80)
    : cleanStr(auth.user?.displayName || auth.user?.publicUsername || auth.user?.userId, 80);

  ensureCmsArrays(svc);
  const ev = {
    id: newId("ev_soc"),
    title,
    subtitle: cleanStr(payload.subtitle, 200),
    shortDescription: cleanStr(payload.shortDescription || payload.description, 260),
    description: cleanStr(payload.description, 4000),
    location: cleanStr(payload.location, 240),
    fullAddress: cleanStr(payload.fullAddress || payload.location, 400),
    city: cleanStr(payload.city || "کرمانشاه", 80),
    venueNotes: cleanStr(payload.venueNotes, 400),
    mapUrl: cleanStr(payload.mapUrl, 500),
    dateText: cleanStr(payload.dateText, 120),
    timeText: cleanStr(payload.timeText, 120),
    startEpochMs,
    endEpochMs,
    publishAtEpochMs: cleanEpoch(payload.publishAtEpochMs),
    timezoneId: cleanTimezone(payload.timezoneId),
    imageUrl: cleanStr(payload.imageUrl, 500),
    registrationLink: cleanStr(payload.registrationLink, 500),
    ticketUrl: cleanStr(payload.ticketUrl, 500),
    websiteUrl: cleanStr(payload.websiteUrl, 500),
    videoLink: cleanStr(payload.videoLink, 500),
    organizer: cleanStr(payload.organizer || actorLabel, 140),
    organizerPhone: cleanStr(payload.organizerPhone, 40),
    supportPhone: cleanStr(payload.supportPhone, 40),
    organizationId: ident.sectionId,
    sectionType: ident.sectionType,
    sectionId: ident.sectionId,
    spaceKey: ident.spaceKey,
    categoryId: cleanStr(payload.categoryId || "cat_social_events", 80),
    maxCapacity,
    capacityText: cleanStr(payload.capacityText || (maxCapacity > 0 ? `${maxCapacity} نفر` : "نامحدود"), 80),
    registrationDeadlineEpochMs,
    registrationEnabled: payload.registrationEnabled !== false,
    membersOnly: Boolean(payload.membersOnly),
    attendanceConditions: cleanStr(payload.attendanceConditions, 500),
    status: cleanStr(payload.status || "PUBLISHED", 24).toUpperCase() === "DRAFT" ? "DRAFT" : "PUBLISHED",
    cancellationReason: "",
    featuredOnHome: Boolean(payload.featuredOnHome),
    active: true,
    createdBy: actorLabel,
    updatedBy: actorLabel,
    createdAt: nowIso,
    updatedAt: nowIso,
  };

  svc.state.cmsItems.events.unshift(ev);
  const linkedTimer = syncLinkedCountdownTimer(svc, ev, nowIso, {
    showCountdown: payload.showCountdown !== false,
    isCancelled: false,
  });
  svc._recordAuditLog?.({
    actorUsername: actorLabel,
    actorRole: auth.audience === "admin" ? auth.admin.role : perm.ctx?.role || "COMMUNITY_MANAGER",
    action: "SOCIAL_EVENT_CREATE",
    targetType: "EVENT",
    targetId: ev.id,
    summary: `ایجاد رویداد اجتماعی «${ev.title}» در ${ident.spaceKey}`,
  });
  svc._persist();

  return {
    ok: true,
    status: 201,
    data: {
      event: decorateEvent(svc, ev, auth, nowMs),
      linkedTimer,
    },
  };
}

export async function updateSocialEvent(svc, { token, eventId, patch = {} }) {
  const auth = svc.verifyToken(token);
  if (!auth.ok) return auth;
  ensureCmsArrays(svc);
  const cleanId = cleanStr(eventId, 128);
  const idx = svc.state.cmsItems.events.findIndex((x) => x && cleanStr(x.id, 128) === cleanId);
  if (idx < 0) {
    return { ok: false, status: 404, code: "EVENT_NOT_FOUND", message: "رویداد مورد نظر پیدا نشد." };
  }
  const existing = svc.state.cmsItems.events[idx];
  const nowMs = svc.nowFn();
  const nowIso = new Date(nowMs).toISOString();
  const manage = canManageSocialEvent(svc, auth, existing, nowMs, "EVENTS_EDIT");
  if (!manage.allowed) {
    return { ok: false, status: 403, code: "FORBIDDEN", message: "شما مجوز ویرایش این رویداد را ندارید." };
  }
  const urlCheck = validateEventUrls(patch);
  if (!urlCheck.ok) {
    return { ok: false, status: 400, code: "INVALID_URL", message: urlCheck.message };
  }
  const nextStart = patch.startEpochMs !== undefined ? cleanEpoch(patch.startEpochMs) : cleanEpoch(existing.startEpochMs);
  const nextEnd = patch.endEpochMs !== undefined ? cleanEpoch(patch.endEpochMs) : cleanEpoch(existing.endEpochMs);
  if (nextEnd > 0 && nextStart > 0 && nextEnd < nextStart) {
    return { ok: false, status: 400, code: "INVALID_SCHEDULE", message: "زمان پایان نمی‌تواند پیش از شروع رویداد باشد." };
  }
  const nextCap = patch.maxCapacity !== undefined
    ? Math.max(0, Number.parseInt(String(patch.maxCapacity), 10) || 0)
    : Math.max(0, Number.parseInt(String(existing.maxCapacity ?? 0), 10) || 0);

  const actorLabel = auth.audience === "admin"
    ? cleanStr(auth.admin?.displayName || auth.admin?.username, 80)
    : cleanStr(auth.user?.displayName || auth.user?.publicUsername || auth.user?.userId, 80);

  const changedDetails = [];
  if (patch.title !== undefined && cleanStr(patch.title, 180) !== existing.title) changedDetails.push("عنوان");
  if (patch.startEpochMs !== undefined && nextStart !== cleanEpoch(existing.startEpochMs)) changedDetails.push("زمان برگزاری");
  if (patch.location !== undefined && cleanStr(patch.location, 240) !== existing.location) changedDetails.push("محل برگزاری");
  if (patch.registrationLink !== undefined && cleanStr(patch.registrationLink, 500) !== existing.registrationLink) changedDetails.push("لینک شرکت");

  const updated = {
    ...existing,
    title: patch.title !== undefined ? cleanStr(patch.title, 180) || existing.title : existing.title,
    subtitle: patch.subtitle !== undefined ? cleanStr(patch.subtitle, 200) : existing.subtitle,
    shortDescription: patch.shortDescription !== undefined
      ? cleanStr(patch.shortDescription, 260)
      : patch.description !== undefined
        ? cleanStr(patch.description, 260)
        : existing.shortDescription,
    description: patch.description !== undefined ? cleanStr(patch.description, 4000) : existing.description,
    location: patch.location !== undefined ? cleanStr(patch.location, 240) : existing.location,
    fullAddress: patch.fullAddress !== undefined ? cleanStr(patch.fullAddress, 400) : existing.fullAddress,
    city: patch.city !== undefined ? cleanStr(patch.city, 80) : existing.city,
    venueNotes: patch.venueNotes !== undefined ? cleanStr(patch.venueNotes, 400) : existing.venueNotes,
    mapUrl: patch.mapUrl !== undefined ? cleanStr(patch.mapUrl, 500) : existing.mapUrl,
    dateText: patch.dateText !== undefined ? cleanStr(patch.dateText, 120) : existing.dateText,
    timeText: patch.timeText !== undefined ? cleanStr(patch.timeText, 120) : existing.timeText,
    startEpochMs: nextStart,
    endEpochMs: nextEnd,
    timezoneId: patch.timezoneId !== undefined ? cleanTimezone(patch.timezoneId) : cleanTimezone(existing.timezoneId),
    imageUrl: patch.imageUrl !== undefined ? cleanStr(patch.imageUrl, 500) : existing.imageUrl,
    registrationLink: patch.registrationLink !== undefined ? cleanStr(patch.registrationLink, 500) : existing.registrationLink,
    ticketUrl: patch.ticketUrl !== undefined ? cleanStr(patch.ticketUrl, 500) : existing.ticketUrl,
    websiteUrl: patch.websiteUrl !== undefined ? cleanStr(patch.websiteUrl, 500) : existing.websiteUrl,
    videoLink: patch.videoLink !== undefined ? cleanStr(patch.videoLink, 500) : existing.videoLink,
    organizer: patch.organizer !== undefined ? cleanStr(patch.organizer, 140) : existing.organizer,
    organizerPhone: patch.organizerPhone !== undefined ? cleanStr(patch.organizerPhone, 40) : existing.organizerPhone,
    supportPhone: patch.supportPhone !== undefined ? cleanStr(patch.supportPhone, 40) : existing.supportPhone,
    maxCapacity: nextCap,
    capacityText: patch.capacityText !== undefined
      ? cleanStr(patch.capacityText, 80)
      : (nextCap > 0 ? `${nextCap} نفر` : "نامحدود"),
    registrationDeadlineEpochMs: patch.registrationDeadlineEpochMs !== undefined
      ? cleanEpoch(patch.registrationDeadlineEpochMs)
      : cleanEpoch(existing.registrationDeadlineEpochMs),
    registrationEnabled: patch.registrationEnabled !== undefined ? Boolean(patch.registrationEnabled) : existing.registrationEnabled !== false,
    membersOnly: patch.membersOnly !== undefined ? Boolean(patch.membersOnly) : Boolean(existing.membersOnly),
    attendanceConditions: patch.attendanceConditions !== undefined ? cleanStr(patch.attendanceConditions, 500) : existing.attendanceConditions,
    featuredOnHome: patch.featuredOnHome !== undefined ? Boolean(patch.featuredOnHome) : Boolean(existing.featuredOnHome),
    updatedBy: actorLabel,
    updatedAt: nowIso,
  };

  svc.state.cmsItems.events[idx] = updated;
  const linkedTimer = syncLinkedCountdownTimer(svc, updated, nowIso, {
    showCountdown: patch.showCountdown !== undefined ? Boolean(patch.showCountdown) : undefined,
    isCancelled: updated.status === "CANCELLED",
  });

  if (changedDetails.length > 0 && patch.notifyRegistrants !== false) {
    const recipients = getRegisteredRecipientIds(svc, updated.id, { includeMaybe: true });
    if (recipients.length > 0) {
      await emitUsersNotification(svc, {
        userIds: recipients,
        title: `به‌روزرسانی رویداد: ${updated.title}`,
        body: `اطلاعات رویداد «${updated.title}» (${changedDetails.join("، ")}) تغییر کرد. لطفاً جزئیات جدید را بررسی کنید.`,
        routeKey: `event:${updated.id}`,
        category: "EVENTS",
        imageUrl: updated.imageUrl,
        dedupKey: "",
        sectionType: updated.sectionType,
        sectionId: updated.sectionId,
        actorUsername: actorLabel,
        nowMs,
      });
    }
  }

  svc._recordAuditLog?.({
    actorUsername: actorLabel,
    actorRole: auth.audience === "admin" ? auth.admin.role : manage.ctx?.role || "COMMUNITY_MANAGER",
    action: "SOCIAL_EVENT_UPDATE",
    targetType: "EVENT",
    targetId: updated.id,
    summary: `ویرایش رویداد «${updated.title}»`,
  });
  svc._persist();

  return {
    ok: true,
    status: 200,
    data: {
      event: decorateEvent(svc, updated, auth, nowMs),
      linkedTimer,
      notifiedCount: changedDetails.length > 0 && patch.notifyRegistrants !== false
        ? getRegisteredRecipientIds(svc, updated.id, { includeMaybe: true }).length
        : 0,
    },
  };
}

export async function cancelSocialEvent(svc, { token, eventId, reason = "", notifyRegistrants = true }) {
  const auth = svc.verifyToken(token);
  if (!auth.ok) return auth;
  ensureCmsArrays(svc);
  const cleanId = cleanStr(eventId, 128);
  const idx = svc.state.cmsItems.events.findIndex((x) => x && cleanStr(x.id, 128) === cleanId);
  if (idx < 0) {
    return { ok: false, status: 404, code: "EVENT_NOT_FOUND", message: "رویداد مورد نظر پیدا نشد." };
  }
  const existing = svc.state.cmsItems.events[idx];
  const nowMs = svc.nowFn();
  const nowIso = new Date(nowMs).toISOString();
  const manage = canManageSocialEvent(svc, auth, existing, nowMs, "EVENTS_EDIT");
  if (!manage.allowed) {
    return { ok: false, status: 403, code: "FORBIDDEN", message: "شما مجوز لغو این رویداد را ندارید." };
  }
  const actorLabel = auth.audience === "admin"
    ? cleanStr(auth.admin?.displayName || auth.admin?.username, 80)
    : cleanStr(auth.user?.displayName || auth.user?.publicUsername || auth.user?.userId, 80);

  const cleanReason = cleanStr(reason, 400);
  const updated = {
    ...existing,
    status: "CANCELLED",
    registrationEnabled: false,
    cancellationReason: cleanReason,
    cancelledAt: nowIso,
    cancelledBy: actorLabel,
    updatedBy: actorLabel,
    updatedAt: nowIso,
  };
  svc.state.cmsItems.events[idx] = updated;
  const linkedTimer = syncLinkedCountdownTimer(svc, updated, nowIso, { isCancelled: true });

  const recipients = notifyRegistrants !== false ? getRegisteredRecipientIds(svc, updated.id, { includeMaybe: true }) : [];
  if (recipients.length > 0) {
    const reasonSuffix = cleanReason ? ` دلیل: ${cleanReason}` : "";
    await emitUsersNotification(svc, {
      userIds: recipients,
      title: `لغو رویداد: ${updated.title}`,
      body: `رویداد «${updated.title}» توسط برگزارکننده لغو شد.${reasonSuffix}`,
      routeKey: `event:${updated.id}`,
      category: "EVENTS",
      imageUrl: updated.imageUrl,
      dedupKey: `event_cancel:${updated.id}`,
      sectionType: updated.sectionType,
      sectionId: updated.sectionId,
      actorUsername: actorLabel,
      nowMs,
    });
  }

  svc._recordAuditLog?.({
    actorUsername: actorLabel,
    actorRole: auth.audience === "admin" ? auth.admin.role : manage.ctx?.role || "COMMUNITY_MANAGER",
    action: "SOCIAL_EVENT_CANCEL",
    targetType: "EVENT",
    targetId: updated.id,
    summary: `لغو رویداد «${updated.title}»${cleanReason ? ` (${cleanReason})` : ""}`,
  });
  svc._persist();

  return {
    ok: true,
    status: 200,
    data: {
      event: decorateEvent(svc, updated, auth, nowMs),
      linkedTimer,
      notifiedCount: recipients.length,
    },
  };
}

export function rsvpSocialEvent(svc, { token, eventId, status, note = "" }) {
  const auth = svc.verifyToken(token);
  if (!auth.ok) return auth;
  ensureCmsArrays(svc);
  const cleanId = cleanStr(eventId, 128);
  const ev = svc.state.cmsItems.events.find((x) => x && cleanStr(x.id, 128) === cleanId);
  if (!ev || ev.active === false) {
    return { ok: false, status: 404, code: "EVENT_NOT_FOUND", message: "رویداد مورد نظر پیدا نشد." };
  }
  const cleanRsvp = cleanStr(status, 24).toUpperCase();
  if (!Object.prototype.hasOwnProperty.call(RSVP_STATUSES, cleanRsvp)) {
    return { ok: false, status: 400, code: "INVALID_RSVP", message: "وضعیت حضور معتبر نیست." };
  }
  const nowMs = svc.nowFn();
  const nowIso = new Date(nowMs).toISOString();
  const effStatus = effectiveEventStatus(ev, nowMs);
  if (effStatus === "CANCELLED") {
    return { ok: false, status: 409, code: "EVENT_CANCELLED", message: "این رویداد لغو شده است." };
  }
  if (effStatus === "ENDED" || effStatus === "ARCHIVED") {
    return { ok: false, status: 409, code: "EVENT_ENDED", message: "این رویداد به پایان رسیده است." };
  }
  if (ev.registrationEnabled === false && cleanRsvp !== RSVP_STATUSES.NOT_GOING) {
    return { ok: false, status: 409, code: "REGISTRATION_CLOSED", message: "ثبت‌نام این رویداد بسته است." };
  }

  const actorId = resolveActorIdFromAuth(auth);
  if (!actorId || !isSafeObjectKey(actorId)) {
    return { ok: false, status: 400, code: "INVALID_ACTOR", message: "حساب کاربری معتبر نیست." };
  }

  const ident = resolveEventIdentity(ev);
  if (ident) {
    const ctx = buildActorContext(svc, auth, ident, nowMs);
    if (ctx.blockInfo) {
      return { ok: false, status: 403, code: "USER_BLOCKED", message: "دسترسی شما به این مجموعه محدود شده است." };
    }
    if (ev.membersOnly && cleanRsvp !== RSVP_STATUSES.NOT_GOING) {
      const isPrivileged = auth.audience === "admin" || ctx.role === "MAIN_ADMIN" || ctx.role === "COMMUNITY_MANAGER" || ctx.role === "CHAT_MODERATOR";
      if (!isPrivileged && !ctx.membership.isActive) {
        return {
          ok: false,
          status: 403,
          code: "MEMBERSHIP_REQUIRED",
          message: "ثبت‌نام در این رویداد فقط برای اعضای فعال این مجموعه مجاز است.",
        };
      }
    }
  }

  const deadlineMs = cleanEpoch(ev.registrationDeadlineEpochMs);
  if (deadlineMs > 0 && nowMs > deadlineMs && cleanRsvp !== RSVP_STATUSES.NOT_GOING) {
    return {
      ok: false,
      status: 409,
      code: "REGISTRATION_CLOSED",
      message: "مهلت ثبت‌نام در این رویداد به پایان رسیده است.",
    };
  }

  const map = getEventRegMap(svc, ev.id, { mutate: true });
  const prev = Object.prototype.hasOwnProperty.call(map, actorId) ? map[actorId] : null;
  const alreadyHoldingSeat =
    prev &&
    prev.rsvpStatus === RSVP_STATUSES.GOING &&
    prev.registrationState === REGISTRATION_STATES.CONFIRMED;

  const summaryBefore = computeRsvpSummary(svc, ev);
  if (
    cleanRsvp === RSVP_STATUSES.GOING &&
    !alreadyHoldingSeat &&
    summaryBefore.maxCapacity > 0 &&
    summaryBefore.goingCount >= summaryBefore.maxCapacity
  ) {
    return {
      ok: false,
      status: 409,
      code: "CAPACITY_FULL",
      message: "ظرفیت ثبت‌نام این رویداد تکمیل شده است.",
    };
  }

  const user = auth.audience === "user" ? auth.user : null;
  const admin = auth.audience === "admin" ? auth.admin : null;
  const record = {
    userId: actorId,
    displayName: cleanStr(user?.displayName || admin?.displayName || user?.publicUsername || admin?.username || actorId, 120),
    publicUsername: cleanStr(user?.publicUsername || admin?.username || "", 80),
    phone: cleanStr(user?.phone || "", 40),
    role: cleanStr(user?.role || admin?.role || "USER", 40),
    rsvpStatus: cleanRsvp,
    registrationState: REGISTRATION_STATES.CONFIRMED,
    note: cleanStr(note, 300),
    createdAt: prev?.createdAt || nowIso,
    updatedAt: nowIso,
  };
  map[actorId] = record;
  svc._persist();

  return {
    ok: true,
    status: 200,
    data: {
      eventId: ev.id,
      rsvpStatus: record.rsvpStatus,
      registrationState: record.registrationState,
      rsvpSummary: computeRsvpSummary(svc, ev),
    },
  };
}

export function listSocialEventAttendees(svc, { token, eventId, statusFilter = "ALL" }) {
  const auth = svc.verifyToken(token);
  if (!auth.ok) return auth;
  ensureCmsArrays(svc);
  const cleanId = cleanStr(eventId, 128);
  const ev = svc.state.cmsItems.events.find((x) => x && cleanStr(x.id, 128) === cleanId);
  if (!ev) {
    return { ok: false, status: 404, code: "EVENT_NOT_FOUND", message: "رویداد مورد نظر پیدا نشد." };
  }
  const nowMs = svc.nowFn();
  const manage = canManageSocialEvent(svc, auth, ev, nowMs, "EVENTS_EDIT");
  if (!manage.allowed) {
    return { ok: false, status: 403, code: "FORBIDDEN", message: "مشاهده فهرست شرکت‌کنندگان فقط برای مدیران رویداد مجاز است." };
  }
  const canViewPii = auth.audience === "admin" && canAdminViewApplicantPii(auth.admin);
  const cleanFilter = cleanStr(statusFilter || "ALL", 24).toUpperCase();
  const map = getEventRegMap(svc, ev.id);
  const attendees = [];
  for (const [uid, rec] of Object.entries(map)) {
    if (!isSafeObjectKey(uid) || !rec || typeof rec !== "object") continue;
    const rsvp = cleanStr(rec.rsvpStatus || "", 24).toUpperCase();
    const regState = cleanStr(rec.registrationState || REGISTRATION_STATES.CONFIRMED, 24).toUpperCase();
    if (cleanFilter !== "ALL" && rsvp !== cleanFilter && regState !== cleanFilter) continue;
    attendees.push({
      userId: uid,
      displayName: cleanStr(rec.displayName || uid, 120),
      publicUsername: cleanStr(rec.publicUsername || "", 80),
      phone: canViewPii ? cleanStr(rec.phone || "", 40) : maskPhoneNumber(rec.phone || ""),
      role: cleanStr(rec.role || "", 40),
      rsvpStatus: rsvp,
      registrationState: regState,
      note: cleanStr(rec.note || "", 300),
      createdAt: cleanStr(rec.createdAt || "", 40),
      updatedAt: cleanStr(rec.updatedAt || "", 40),
    });
  }
  attendees.sort((a, b) => String(b.updatedAt).localeCompare(String(a.updatedAt)));
  return {
    ok: true,
    status: 200,
    data: {
      eventId: ev.id,
      rsvpSummary: computeRsvpSummary(svc, ev),
      attendees,
    },
  };
}

export async function manageSocialEventAttendee(svc, { token, eventId, targetUserId, action, note = "" }) {
  const auth = svc.verifyToken(token);
  if (!auth.ok) return auth;
  ensureCmsArrays(svc);
  const cleanId = cleanStr(eventId, 128);
  const cleanUid = cleanStr(targetUserId, 160);
  if (!isSafeObjectKey(cleanUid)) {
    return { ok: false, status: 400, code: "INVALID_USER", message: "شناسه کاربر معتبر نیست." };
  }
  const ev = svc.state.cmsItems.events.find((x) => x && cleanStr(x.id, 128) === cleanId);
  if (!ev) {
    return { ok: false, status: 404, code: "EVENT_NOT_FOUND", message: "رویداد مورد نظر پیدا نشد." };
  }
  const nowMs = svc.nowFn();
  const nowIso = new Date(nowMs).toISOString();
  const manage = canManageSocialEvent(svc, auth, ev, nowMs, "EVENTS_EDIT");
  if (!manage.allowed) {
    return { ok: false, status: 403, code: "FORBIDDEN", message: "شما مجوز مدیریت ثبت‌نام‌های این رویداد را ندارید." };
  }
  const map = getEventRegMap(svc, ev.id, { mutate: true });
  const rec = Object.prototype.hasOwnProperty.call(map, cleanUid) ? map[cleanUid] : null;
  if (!rec) {
    return { ok: false, status: 404, code: "REGISTRATION_NOT_FOUND", message: "ثبت‌نام مورد نظر پیدا نشد." };
  }
  const act = cleanStr(action, 24).toUpperCase();
  if (act === "APPROVE" || act === "CONFIRM") {
    const summary = computeRsvpSummary(svc, ev);
    const alreadyGoing = rec.rsvpStatus === RSVP_STATUSES.GOING && rec.registrationState === REGISTRATION_STATES.CONFIRMED;
    if (!alreadyGoing && summary.maxCapacity > 0 && summary.goingCount >= summary.maxCapacity) {
      return { ok: false, status: 409, code: "CAPACITY_FULL", message: "ظرفیت رویداد تکمیل است." };
    }
    rec.registrationState = REGISTRATION_STATES.CONFIRMED;
  } else if (act === "WAITLIST") {
    rec.registrationState = REGISTRATION_STATES.WAITLISTED;
  } else if (act === "CANCEL") {
    rec.registrationState = REGISTRATION_STATES.CANCELLED;
  } else if (act === "REMOVE") {
    rec.registrationState = REGISTRATION_STATES.REMOVED;
  } else {
    return { ok: false, status: 400, code: "INVALID_ACTION", message: "اقدام مدیریتی معتبر نیست." };
  }
  if (note) rec.adminNote = cleanStr(note, 300);
  rec.updatedAt = nowIso;
  map[cleanUid] = rec;

  const actorLabel = auth.audience === "admin"
    ? cleanStr(auth.admin?.displayName || auth.admin?.username, 80)
    : cleanStr(auth.user?.displayName || auth.user?.publicUsername || auth.user?.userId, 80);

  const labelFa = act === "REMOVE" ? "حذف شد"
    : act === "CANCEL" ? "لغو شد"
      : act === "WAITLIST" ? "در فهرست انتظار قرار گرفت"
        : "تأیید شد";
  await emitUsersNotification(svc, {
    userIds: [cleanUid],
    title: `وضعیت ثبت‌نام رویداد: ${ev.title}`,
    body: `ثبت‌نام شما برای رویداد «${ev.title}» ${labelFa}.`,
    routeKey: `event:${ev.id}`,
    category: "EVENTS",
    imageUrl: ev.imageUrl,
    sectionType: ev.sectionType,
    sectionId: ev.sectionId,
    actorUsername: actorLabel,
    nowMs,
  });

  svc._persist();
  return {
    ok: true,
    status: 200,
    data: {
      eventId: ev.id,
      userId: cleanUid,
      registrationState: rec.registrationState,
      rsvpSummary: computeRsvpSummary(svc, ev),
    },
  };
}

export async function dispatchDueEventReminders(svc, { nowMsOverride = 0 } = {}) {
  ensureCmsArrays(svc);
  const nowMs = nowMsOverride > 0 ? nowMsOverride : svc.nowFn();
  const nowIso = new Date(nowMs).toISOString();
  const sentStore = ensureRemindersStore(svc);
  const dispatched = [];

  for (const ev of svc.state.cmsItems.events) {
    if (!ev || ev.active === false) continue;
    const startMs = cleanEpoch(ev.startEpochMs);
    if (startMs <= nowMs) continue;
    const eff = effectiveEventStatus(ev, nowMs);
    if (eff === "CANCELLED" || eff === "DRAFT" || eff === "ARCHIVED" || eff === "ENDED") continue;
    const diffMs = startMs - nowMs;
    let windowKey = "";
    let windowLabelFa = "";
    if (diffMs <= HOUR_MS) {
      windowKey = "1h";
      windowLabelFa = "کمتر از یک ساعت دیگر";
    } else if (diffMs <= DAY_MS) {
      windowKey = "24h";
      windowLabelFa = "کمتر از ۲۴ ساعت دیگر";
    } else {
      continue;
    }

    const recipients = getRegisteredRecipientIds(svc, ev.id, { includeMaybe: true });
    if (recipients.length === 0) continue;
    const unsent = recipients.filter((uid) => {
      const k = `${ev.id}:${windowKey}:${uid}`;
      return isSafeObjectKey(k) && !Object.prototype.hasOwnProperty.call(sentStore, k);
    });
    if (unsent.length === 0) continue;

    const batchTag = crypto.createHash("sha1").update(unsent.sort().join("|")).digest("hex").slice(0, 8);
    await emitUsersNotification(svc, {
      userIds: unsent,
      title: `یادآوری رویداد: ${ev.title}`,
      body: `رویداد «${ev.title}» ${windowLabelFa} آغاز می‌شود.${ev.location ? ` محل برگزاری: ${ev.location}` : ""}`,
      routeKey: `event:${ev.id}`,
      category: "EVENTS",
      imageUrl: ev.imageUrl,
      dedupKey: `event_rem:${ev.id}:${windowKey}:${batchTag}`,
      sectionType: ev.sectionType,
      sectionId: ev.sectionId,
      actorUsername: "event-reminder",
      nowMs,
    });
    for (const uid of unsent) {
      const k = `${ev.id}:${windowKey}:${uid}`;
      if (isSafeObjectKey(k)) sentStore[k] = nowIso;
    }
    dispatched.push({ eventId: ev.id, windowKey, recipientsCount: unsent.length });
  }

  if (dispatched.length > 0) {
    svc._persist();
  }
  return { ok: true, status: 200, data: { dispatched } };
}
