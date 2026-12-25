import { buildUnifiedCrmMembers, normalizeIranPhone } from "./adminCrmModule.mjs";
import { ensureOunBaManStore } from "./ounBaManModule.mjs";
import { buildXlsxWorkbookBuffer } from "./xlsxBuilder.mjs";
import {
  BAND_PILLARS,
  BAND_CATEGORIES,
  BAND_AGE_GROUPS,
  resolveEnsembleHierarchy,
} from "./bandHierarchy.mjs";

const DAY_MS = 24 * 60 * 60 * 1000;

/**
 * Keys forbidden in ALL User Data Hub responses, dossiers, and exports.
 * Enforces the non-negotiable requirement: ZERO financial or payment data.
 */
const FINANCIAL_KEY_RE =
  /(price|amount|payment|paid|transaction|gateway|receipt|tracking_?num|iban|sheba|card_?num|bank|fee|cost|invoice|refund|wallet|balance|currency|discount|coupon|zarinpal|shaparak|ref_?id|authority|order_?total|checkout|billing|financial|salary|wage|revenue|profit|tax)/i;

export function stripFinancialFields(value) {
  if (Array.isArray(value)) {
    return value.map((item) => stripFinancialFields(item));
  }
  if (value && typeof value === "object") {
    const out = {};
    for (const [k, v] of Object.entries(value)) {
      if (FINANCIAL_KEY_RE.test(k)) continue;
      out[k] = stripFinancialFields(v);
    }
    return out;
  }
  return value;
}

/**
 * Strict RBAC: ONLY Primary Owners ("Owner") and Senior Admins ("Admin")
 * may enter the User Data Hub, view dossiers, or export reports.
 * Scoped Org Managers, Content Managers, and regular users are strictly denied.
 */
export function canAccessUserDataHub(auth) {
  if (!auth || !auth.ok || auth.audience !== "admin" || !auth.admin) return false;
  if (auth.admin.isRevoked || auth.admin.isDeleted) return false;
  const role = String(auth.admin.role || "").trim();
  return role === "Owner" || role === "Admin";
}

export const USER_DATA_HUB_SECTIONS = Object.freeze([
  { key: "ON_BA_MAN", titleFa: "اون با من", subtitleFa: "درخواست‌های مشارکت و نیازهای مردمی", iconKey: "volunteer" },
  { key: "ATLAS", titleFa: "اطلس موسیقی", subtitleFa: "نوازندگان، موقعیت و محدودیت‌های هویتی اطلس", iconKey: "map" },
  { key: "GOLDEN_ANGELS", titleFa: "Golden Angels", subtitleFa: "وضعیت عضویت و فعالیت Golden Angels", iconKey: "star" },
  { key: "AMBASSADORS", titleFa: "درگاه سفیران", subtitleFa: "سفیران و درخواست‌های همکاری", iconKey: "campaign" },
  { key: "ORGANIZATIONS", titleFa: "تشکل‌ها", subtitleFa: "دانش‌آموزی، دانشجویی، آزاد، موزیسین‌ها", iconKey: "groups" },
  { key: "ENSEMBLE", titleFa: "گروه‌نوازی", subtitleFa: "تولیدات گروهی و هم‌نوازی", iconKey: "music" },
  { key: "CLUBS", titleFa: "باشگاه‌ها و خانه‌ها", subtitleFa: "کلوب‌ها، باشگاه‌ها و خانه‌های ساز", iconKey: "home" },
  { key: "SUBSCRIPTIONS", titleFa: "اشتراک‌ها (بدون اطلاعات مالی)", subtitleFa: "وضعیت اعتبار، شروع، پایان و تمدید", iconKey: "verified" },
  { key: "EVENTS", titleFa: "رویدادها", subtitleFa: "کرسی آزاداندیشی، مسابقه بی‌برنده، پنجره، شب‌های موسیقی", iconKey: "event" },
  { key: "HALLS", titleFa: "تالارها و اجراها", subtitleFa: "دنبال‌کنندگان، مهمانان و تعاملات تالار", iconKey: "stadium" },
  { key: "REQUESTS_TICKETS", titleFa: "درخواست‌ها و پشتیبانی", subtitleFa: "تیکت‌ها، پیشنهادها و درخواست‌های عمومی", iconKey: "support" },
  { key: "ROOMS_CHAT", titleFa: "اتاق‌ها و گفتگو", subtitleFa: "حضور در اتاق‌های صوتی/ویدیویی و گفتگو", iconKey: "forum" },
]);

function normalizeFa(raw) {
  return String(raw || "")
    .replace(/ي/g, "ی")
    .replace(/ك/g, "ک")
    .replace(/ة/g, "ه")
    .replace(/[۰-۹]/g, (d) => String(d.charCodeAt(0) - 0x06f0))
    .replace(/[٠-٩]/g, (d) => String(d.charCodeAt(0) - 0x0660))
    .trim()
    .toLowerCase();
}

function parseMs(val) {
  if (!val) return 0;
  if (typeof val === "number" && Number.isFinite(val)) return val;
  const parsed = Date.parse(String(val));
  return Number.isNaN(parsed) ? 0 : parsed;
}

function timeframeToStartMs(timeframe, nowMs) {
  const tf = String(timeframe || "30d").trim().toLowerCase();
  if (tf === "7d") return nowMs - 7 * DAY_MS;
  if (tf === "30d") return nowMs - 30 * DAY_MS;
  if (tf === "90d") return nowMs - 90 * DAY_MS;
  if (tf === "365d" || tf === "1y") return nowMs - 365 * DAY_MS;
  if (tf === "today" || tf === "1d") return nowMs - DAY_MS;
  return 0; // ALL
}

function classifyOrgSubCategory(title = "", orgId = "", trackKey = "") {
  const hay = normalizeFa(`${title} ${orgId} ${trackKey}`);
  if (hay.includes("دانش آموز") || hay.includes("دانش‌آموز") || hay.includes("student") || hay.includes("school") || hay.includes("مدرسه")) {
    return { key: "SCHOOL_STUDENT", labelFa: "دانش‌آموزی" };
  }
  if (hay.includes("دانشجو") || hay.includes("university") || hay.includes("uni") || hay.includes("دانشگاه")) {
    return { key: "UNIVERSITY", labelFa: "دانشجویی" };
  }
  if (hay.includes("موزیسین") || hay.includes("موسیقی") || hay.includes("نوازند") || hay.includes("musician") || hay.includes("artist")) {
    return { key: "MUSICIANS", labelFa: "موزیسین‌ها" };
  }
  return { key: "CIVIC_FREE", labelFa: "آزاد / شهروندان" };
}

function classifyEventType(item = {}) {
  const hay = normalizeFa(`${item.eventKey || ""} ${item.eventType || ""} ${item.category || ""} ${item.title || ""} ${item.targetTitle || ""}`);
  if (hay.includes("کرسی") || hay.includes("آزاداندیش") || hay.includes("مناظره") || hay.includes("chair") || hay.includes("debate")) {
    return { key: "FREE_THOUGHT_CHAIR", labelFa: "کرسی‌های آزاداندیشی" };
  }
  if (hay.includes("بی‌برنده") || hay.includes("بی برنده") || hay.includes("مسابقه") || hay.includes("contest") || hay.includes("no_winner")) {
    return { key: "NO_WINNER_CONTEST", labelFa: "مسابقه بی‌برنده" };
  }
  if (hay.includes("پنجره") || hay.includes("panjareh")) {
    return { key: "PANJAREH", labelFa: "پنجره" };
  }
  if (hay.includes("شب‌های موسیقی") || hay.includes("شب های موسیقی") || hay.includes("music_night")) {
    return { key: "MUSIC_NIGHTS", labelFa: "شب‌های موسیقی کرمانشاه" };
  }
  return { key: "OTHER_EVENT", labelFa: "سایر رویدادها" };
}

function isNewStatus(statusRaw) {
  const s = String(statusRaw || "").trim().toUpperCase();
  return !s || s === "NEW" || s === "PENDING" || s === "PENDING_REVIEW" || s === "PENDING_APPROVAL" || s === "OPEN" || s === "REVIEWING" || s === "UNDER_REVIEW";
}

function safeStr(v, max = 300) {
  return String(v ?? "").trim().slice(0, max);
}

/**
 * Records an immutable audit entry in MOK's existing state.auditLogs store.
 */
export function recordUserDataHubAudit(state, { admin, action, section = "HUB", recordId = "", summary = "" }, nowMs = Date.now()) {
  if (!Array.isArray(state.auditLogs)) state.auditLogs = [];
  const entry = {
    id: `aud_hub_${nowMs}_${Math.random().toString(36).slice(2, 8)}`,
    actorUsername: safeStr(admin?.username || admin?.id || "unknown", 120),
    actorRole: safeStr(admin?.role || "", 60),
    action: safeStr(action, 100),
    targetType: `USER_DATA_HUB:${safeStr(section, 60)}`,
    targetId: safeStr(recordId, 160),
    summary: safeStr(summary, 500),
    createdAt: new Date(nowMs).toISOString(),
    timestampMs: nowMs,
  };
  state.auditLogs.unshift(entry);
  if (state.auditLogs.length > 5000) {
    state.auditLogs.length = 5000;
  }
  return entry;
}

/**
 * Collects real raw datasets from every discovered state.* store in MOK.
 * Zero financial fields are retained.
 */
function collectAllSourceDatasets(state, nowMs) {
  const obm = ensureOunBaManStore(state, nowMs);
  const users = Object.values(state.users || {}).filter((u) => u && u.userId && !u.isDeleted);
  const atlasRestricted = Array.isArray(state.atlasRestrictedIdentities) ? state.atlasRestrictedIdentities : Object.values(state.atlasRestrictedIdentities || {});
  const chairRegs = Array.isArray(state.chairRegistrations) ? state.chairRegistrations : [];
  const socialEventRegs = Array.isArray(state.socialEventRegistrations) ? state.socialEventRegistrations : [];
  const performerApps = Array.isArray(state.eventPerformerApplications) ? state.eventPerformerApplications : [];
  const groupProductions = Array.isArray(state.groupProductions) ? state.groupProductions : [];
  const socialSpaces = Array.isArray(state.socialSpaces) ? state.socialSpaces : Object.values(state.socialSpaces || {});
  const requests = Array.isArray(state.requests) ? state.requests : [];
  const tickets = Array.isArray(state.tickets) ? state.tickets.filter((t) => t && !t.isDeleted) : [];
  const suggestions = Array.isArray(state.suggestions) ? state.suggestions : [];
  const unifiedReqs = Array.isArray(state.unifiedMembershipRequests) ? state.unifiedMembershipRequests : [];
  const sectionMems = Array.isArray(state.sectionMemberships) ? state.sectionMemberships : [];
  const orgMems = Array.isArray(state.orgMemberships) ? state.orgMemberships : [];
  const btmoSubs = Array.isArray(state.btmoNetwork?.subscriptions) ? state.btmoNetwork.subscriptions : [];
  const hallFollowers = Array.isArray(state.musicHallFollowers) ? state.musicHallFollowers : [];
  const hallGuests = Array.isArray(state.musicHallGuests) ? state.musicHallGuests : [];
  const hallComments = Array.isArray(state.musicHallComments) ? state.musicHallComments : [];
  const audioParticipants = Array.isArray(state.audioRoomParticipants) ? state.audioRoomParticipants : [];
  const liveVideoParticipants = Array.isArray(state.liveVideoParticipants) ? state.liveVideoParticipants : [];
  const chatMessages = Array.isArray(state.chatMessages) ? state.chatMessages : [];

  return {
    obm,
    users,
    atlasRestricted,
    chairRegs,
    socialEventRegs,
    performerApps,
    groupProductions,
    socialSpaces,
    requests,
    tickets,
    suggestions,
    unifiedReqs,
    sectionMems,
    orgMems,
    btmoSubs,
    hallFollowers,
    hallGuests,
    hallComments,
    audioParticipants,
    liveVideoParticipants,
    chatMessages,
  };
}

function buildSectionUnreadCounters(ds) {
  const obmNewParticipations = ds.obm.participations.filter((p) => isNewStatus(p.statusKey)).length;
  const obmNewCityNeeds = ds.obm.submittedNeeds.filter((n) => isNewStatus(n.statusKey)).length;
  const atlasFlagged = ds.atlasRestricted.filter((a) => isNewStatus(a?.status)).length;
  const goldenAngelsNew = ds.unifiedReqs.filter(
    (r) => String(r.entitlementKey || "").toUpperCase().includes("ANGEL") && isNewStatus(r.status)
  ).length;
  const ambassadorsNew = [
    ...ds.requests.filter((r) => normalizeFa(`${r.requestType} ${r.categoryId} ${r.targetTitle}`).includes("سفیر") || String(r.requestType || "").toUpperCase().includes("AMBASSADOR")),
    ...ds.unifiedReqs.filter((r) => String(r.entitlementKey || "").toUpperCase().includes("AMBASSADOR")),
  ].filter((r) => isNewStatus(r.status)).length;
  const orgsNew = ds.sectionMems.filter((m) => String(m.sectionType || "").toUpperCase() === "ORGANIZATION" && isNewStatus(m.status)).length +
    ds.orgMems.filter((m) => isNewStatus(m.status)).length;
  const ensembleNew = ds.groupProductions.filter((g) => isNewStatus(g?.status)).length +
    ds.unifiedReqs.filter((r) => String(r.entitlementKey || "").toUpperCase().includes("ENSEMBLE") && isNewStatus(r.status)).length;
  const clubsNew = ds.sectionMems.filter((m) => ["CLUB", "HOUSE"].includes(String(m.sectionType || "").toUpperCase()) && isNewStatus(m.status)).length;
  const subsNew = ds.btmoSubs.filter((s) => isNewStatus(s.status)).length +
    ds.unifiedReqs.filter((r) => r.requiresSubscription && isNewStatus(r.status)).length;
  const eventsNew = ds.chairRegs.filter((c) => isNewStatus(c.status)).length +
    ds.socialEventRegs.filter((e) => isNewStatus(e.status)).length +
    ds.performerApps.filter((a) => isNewStatus(a.status)).length;
  const hallsNew = ds.hallGuests.filter((g) => isNewStatus(g.status)).length;
  const ticketsNew = ds.tickets.filter((t) => isNewStatus(t.status)).length +
    ds.requests.filter((r) => isNewStatus(r.status)).length +
    ds.suggestions.filter((s) => isNewStatus(s?.status)).length;
  const roomsNew = 0;

  return {
    ON_BA_MAN: obmNewParticipations + obmNewCityNeeds,
    ATLAS: atlasFlagged,
    GOLDEN_ANGELS: goldenAngelsNew,
    AMBASSADORS: ambassadorsNew,
    ORGANIZATIONS: orgsNew,
    ENSEMBLE: ensembleNew,
    CLUBS: clubsNew,
    SUBSCRIPTIONS: subsNew,
    EVENTS: eventsNew,
    HALLS: hallsNew,
    REQUESTS_TICKETS: ticketsNew,
    ROOMS_CHAT: roomsNew,
  };
}

/**
 * Computes per-user module tags so the Users Table supports combinable multi-module filters.
 */
function enrichHubUsers(state, auth, nowMs) {
  const ds = collectAllSourceDatasets(state, nowMs);
  const crmMembers = buildUnifiedCrmMembers(state, nowMs, auth, { includeStandaloneAdmins: false });
  const obmByUid = new Map();
  for (const p of ds.obm.participations) {
    if (!p.applicantUserId) continue;
    if (!obmByUid.has(p.applicantUserId)) obmByUid.set(p.applicantUserId, []);
    obmByUid.get(p.applicantUserId).push(p);
  }
  const cityNeedsByUid = new Map();
  for (const n of ds.obm.submittedNeeds) {
    if (!n.userId) continue;
    if (!cityNeedsByUid.has(n.userId)) cityNeedsByUid.set(n.userId, []);
    cityNeedsByUid.get(n.userId).push(n);
  }
  const eventsByUid = new Map();
  for (const ev of [...ds.chairRegs, ...ds.socialEventRegs, ...ds.performerApps]) {
    const uid = ev?.userId || ev?.applicantUserId || "";
    if (!uid) continue;
    if (!eventsByUid.has(uid)) eventsByUid.set(uid, []);
    eventsByUid.get(uid).push(ev);
  }
  const ensembleByUid = new Map();
  for (const gp of ds.groupProductions) {
    const uid = gp?.ownerUserId || gp?.leaderUserId || gp?.userId || "";
    if (uid) {
      if (!ensembleByUid.has(uid)) ensembleByUid.set(uid, []);
      ensembleByUid.get(uid).push(gp);
    }
    if (Array.isArray(gp?.members)) {
      for (const mem of gp.members) {
        const mUid = mem?.userId || "";
        if (mUid && mUid !== uid) {
          if (!ensembleByUid.has(mUid)) ensembleByUid.set(mUid, []);
          ensembleByUid.get(mUid).push(gp);
        }
      }
    }
  }
  const reqsByUid = new Map();
  for (const r of [...ds.requests, ...ds.tickets, ...ds.suggestions]) {
    const uid = r?.userId || "";
    if (!uid) continue;
    if (!reqsByUid.has(uid)) reqsByUid.set(uid, []);
    reqsByUid.get(uid).push(r);
  }
  const hallsByUid = new Map();
  for (const h of [...ds.hallFollowers, ...ds.hallGuests, ...ds.hallComments]) {
    const uid = h?.userId || "";
    if (!uid) continue;
    if (!hallsByUid.has(uid)) hallsByUid.set(uid, []);
    hallsByUid.get(uid).push(h);
  }

  return crmMembers.map((m) => {
    const uid = m.userId;
    const sections = new Set();
    const orgSubCategories = new Set();
    const eventTypes = new Set();
    const requestStatuses = new Set();

    const obmList = obmByUid.get(uid) || [];
    const cityNeedsList = cityNeedsByUid.get(uid) || [];
    if (obmList.length > 0 || cityNeedsList.length > 0) {
      sections.add("ON_BA_MAN");
      obmList.forEach((p) => requestStatuses.add(String(p.statusKey || "").toUpperCase()));
      cityNeedsList.forEach((n) => requestStatuses.add(String(n.statusKey || "").toUpperCase()));
    }

    const isAtlas = Boolean(m.city || m.primaryInstrument);
    if (isAtlas) sections.add("ATLAS");

    const isAngel = (m.angelsStatus && m.angelsStatus !== "NONE") ||
      m.memberships.some((mem) => String(mem.sectionType || "").toUpperCase().includes("ANGEL"));
    if (isAngel) sections.add("GOLDEN_ANGELS");

    const isAmbassador = m.memberships.some((mem) => String(mem.sectionType || "").toUpperCase().includes("AMBASSADOR")) ||
      (reqsByUid.get(uid) || []).some((r) => normalizeFa(`${r.requestType} ${r.categoryId} ${r.targetTitle}`).includes("سفیر"));
    if (isAmbassador) sections.add("AMBASSADORS");

    const orgMems = m.memberships.filter((mem) => mem.sectionType === "ORGANIZATION" || mem.source === "ORG");
    if (orgMems.length > 0 || m.organizationId) {
      sections.add("ORGANIZATIONS");
      for (const om of orgMems) {
        orgSubCategories.add(classifyOrgSubCategory(om.sectionTitle, om.sectionId, om.trackKey).key);
      }
      if (m.organizationId && orgMems.length === 0) {
        orgSubCategories.add(classifyOrgSubCategory(m.organizationTitle, m.organizationId, "").key);
      }
    }

    if ((ensembleByUid.get(uid) || []).length > 0 || m.memberships.some((mem) => String(mem.sectionType || "").toUpperCase().includes("ENSEMBLE"))) {
      sections.add("ENSEMBLE");
    }

    if (m.memberships.some((mem) => ["CLUB", "HOUSE"].includes(String(mem.sectionType || "").toUpperCase()))) {
      sections.add("CLUBS");
    }

    if (m.memberships.some((mem) => mem.source === "BTMO" || mem.requiresSubscription || mem.endAtMs > 0)) {
      sections.add("SUBSCRIPTIONS");
    }

    const evList = eventsByUid.get(uid) || [];
    if (evList.length > 0) {
      sections.add("EVENTS");
      evList.forEach((ev) => {
        eventTypes.add(classifyEventType(ev).key);
        if (ev?.status) requestStatuses.add(String(ev.status).toUpperCase());
      });
    }

    if ((hallsByUid.get(uid) || []).length > 0) sections.add("HALLS");

    const rList = reqsByUid.get(uid) || [];
    if (rList.length > 0) {
      sections.add("REQUESTS_TICKETS");
      rList.forEach((r) => {
        if (r?.status) requestStatuses.add(String(r.status).toUpperCase());
      });
    }

    return stripFinancialFields({
      userId: m.userId,
      username: m.publicUsername || m.username || "",
      firstName: m.firstName || "",
      lastName: m.lastName || "",
      fullName: m.fullName || "",
      phone: m.phone || "",
      city: m.city || "",
      primaryInstrument: m.primaryInstrument || "",
      role: m.role || "USER",
      roleLabel: m.roleLabel || "کاربر عادی",
      accountStatus: m.accountActivityStatus || "INACTIVE",
      isRevoked: Boolean(m.isRevoked),
      subscriptionStatus: m.subscriptionStatus || "NONE",
      subscriptionTitle: m.subscriptionTitle || "",
      subscriptionEndAt: m.subscriptionEndAt || "",
      angelsStatus: m.angelsStatus || "NONE",
      organizationId: m.organizationId || "",
      organizationTitle: m.organizationTitle || "",
      orgSubCategories: Array.from(orgSubCategories),
      sections: Array.from(sections),
      eventTypes: Array.from(eventTypes),
      requestStatuses: Array.from(requestStatuses),
      membershipCount: m.membershipCount || 0,
      activeMembershipCount: m.activeMembershipCount || 0,
      onBaManRequestsCount: obmList.length + cityNeedsList.length,
      eventsCount: evList.length,
      openTicketsCount: m.openTicketsCount || 0,
      createdAt: m.createdAt || "",
      createdAtMs: m.createdAtMs || 0,
      lastActiveAt: m.lastActiveAt || "",
      lastActiveAtMs: m.lastActiveAtMs || 0,
    });
  });
}

export function buildUserDataHubDashboard(state, { timeframe = "30d", auth, nowMs = Date.now() } = {}) {
  const ds = collectAllSourceDatasets(state, nowMs);
  const startMs = timeframeToStartMs(timeframe, nowMs);
  const hubUsers = enrichHubUsers(state, auth, nowMs);
  const sectionCounters = buildSectionUnreadCounters(ds);

  const totalUsers = hubUsers.length;
  const activeUsers = hubUsers.filter((u) => u.accountStatus === "ACTIVE").length;
  const newUsersInRange = startMs > 0 ? hubUsers.filter((u) => u.createdAtMs >= startMs).length : totalUsers;
  const activeSubscriptions = hubUsers.filter((u) => u.subscriptionStatus === "ACTIVE").length;
  const expiredSubscriptions = hubUsers.filter((u) => u.subscriptionStatus === "EXPIRED").length;
  const orgMembers = hubUsers.filter((u) => u.sections.includes("ORGANIZATIONS")).length;
  const clubMembers = hubUsers.filter((u) => u.sections.includes("CLUBS")).length;
  const ambassadors = hubUsers.filter((u) => u.sections.includes("AMBASSADORS")).length;
  const goldenAngels = hubUsers.filter((u) => u.sections.includes("GOLDEN_ANGELS")).length;
  const atlasUsers = hubUsers.filter((u) => u.sections.includes("ATLAS")).length;
  const onBaManRequests = ds.obm.participations.length + ds.obm.submittedNeeds.length;
  const newUnreviewedRequests = Object.values(sectionCounters).reduce((sum, n) => sum + Number(n || 0), 0);
  const eventParticipations = ds.chairRegs.length + ds.socialEventRegs.length + ds.performerApps.length;

  // Build real growth trend series (up to 7 buckets inside selected timeframe)
  const bucketCount = 7;
  const spanMs = startMs > 0 ? (nowMs - startMs) : (90 * DAY_MS);
  const bucketSize = Math.max(DAY_MS, Math.ceil(spanMs / bucketCount));
  const seriesStart = nowMs - bucketCount * bucketSize;
  const growthTrend = [];
  for (let i = 0; i < bucketCount; i++) {
    const bStart = seriesStart + i * bucketSize;
    const bEnd = bStart + bucketSize;
    const newUsers = hubUsers.filter((u) => u.createdAtMs >= bStart && u.createdAtMs < bEnd).length;
    const newRequests = ds.obm.participations.filter((p) => (p.createdAtMs || 0) >= bStart && (p.createdAtMs || 0) < bEnd).length +
      ds.chairRegs.filter((c) => parseMs(c.createdAt || c.createdAtMs) >= bStart && parseMs(c.createdAt || c.createdAtMs) < bEnd).length;
    growthTrend.push({
      label: new Date(bEnd).toISOString().slice(5, 10),
      startMs: bStart,
      endMs: bEnd,
      newUsers,
      newRequests,
    });
  }

  const moduleBreakdown = USER_DATA_HUB_SECTIONS.map((sec) => {
    const usersCount = hubUsers.filter((u) => u.sections.includes(sec.key)).length;
    return {
      key: sec.key,
      titleFa: sec.titleFa,
      subtitleFa: sec.subtitleFa,
      iconKey: sec.iconKey,
      usersCount,
      unreadCount: sectionCounters[sec.key] || 0,
    };
  });

  return stripFinancialFields({
    timeframe: String(timeframe || "30d"),
    generatedAtMs: nowMs,
    kpis: {
      totalUsers,
      activeUsers,
      newUsersInRange,
      activeSubscriptions,
      expiredSubscriptions,
      orgMembers,
      clubMembers,
      ambassadors,
      goldenAngels,
      atlasUsers,
      onBaManRequests,
      newUnreviewedRequests,
      eventParticipations,
    },
    sectionCounters,
    moduleBreakdown,
    growthTrend,
  });
}

export function queryUserDataHubUsers(state, query = {}, { auth, nowMs = Date.now() } = {}) {
  const all = enrichHubUsers(state, auth, nowMs);
  const q = normalizeFa(query.q || query.search || "");
  const sectionKey = String(query.sectionKey || query.module || "ALL").trim().toUpperCase();
  const orgSubCategory = String(query.orgSubCategory || "ALL").trim().toUpperCase();
  const organizationId = String(query.organizationId || "").trim();
  const accountStatus = String(query.accountStatus || "ALL").trim().toUpperCase();
  const subscriptionStatus = String(query.subscriptionStatus || "ALL").trim().toUpperCase();
  const requestStatus = String(query.requestStatus || "ALL").trim().toUpperCase();
  const eventType = String(query.eventType || "ALL").trim().toUpperCase();
  const cityFilter = normalizeFa(query.city || "");
  const regFromMs = parseMs(query.registeredFrom);
  const regToMs = parseMs(query.registeredTo);
  const activeFromMs = parseMs(query.lastActiveFrom);
  const activeToMs = parseMs(query.lastActiveTo);
  const sortBy = String(query.sortBy || "newest").trim().toLowerCase();
  const page = Math.max(1, Number.parseInt(String(query.page || "1"), 10) || 1);
  const pageSize = Math.min(100, Math.max(1, Number.parseInt(String(query.pageSize || "25"), 10) || 25));

  const filtered = all.filter((u) => {
    if (q) {
      const hay = normalizeFa([u.fullName, u.firstName, u.lastName, u.phone, u.userId, u.username, u.city, u.organizationTitle].join(" "));
      const normQ = normalizeIranPhone(q);
      if (!hay.includes(q) && (!normQ || !String(u.phone || "").includes(normQ))) return false;
    }
    if (sectionKey && sectionKey !== "ALL" && !u.sections.includes(sectionKey)) return false;
    if (orgSubCategory && orgSubCategory !== "ALL" && !u.orgSubCategories.includes(orgSubCategory)) return false;
    if (organizationId && u.organizationId !== organizationId) return false;
    if (accountStatus && accountStatus !== "ALL" && u.accountStatus !== accountStatus) return false;
    if (subscriptionStatus && subscriptionStatus !== "ALL" && u.subscriptionStatus !== subscriptionStatus) return false;
    if (requestStatus && requestStatus !== "ALL" && !u.requestStatuses.includes(requestStatus)) return false;
    if (eventType && eventType !== "ALL" && !u.eventTypes.includes(eventType)) return false;
    if (cityFilter && cityFilter !== "all" && !normalizeFa(u.city).includes(cityFilter)) return false;
    if (regFromMs > 0 && u.createdAtMs < regFromMs) return false;
    if (regToMs > 0 && u.createdAtMs > regToMs + DAY_MS) return false;
    if (activeFromMs > 0 && u.lastActiveAtMs < activeFromMs) return false;
    if (activeToMs > 0 && u.lastActiveAtMs > activeToMs + DAY_MS) return false;
    return true;
  });

  const sorted = [...filtered].sort((a, b) => {
    if (sortBy === "oldest") return (a.createdAtMs || 0) - (b.createdAtMs || 0);
    if (sortBy === "last_active") return (b.lastActiveAtMs || 0) - (a.lastActiveAtMs || 0);
    if (sortBy === "name_asc") return String(a.fullName || "").localeCompare(String(b.fullName || ""), "fa");
    if (sortBy === "name_desc") return String(b.fullName || "").localeCompare(String(a.fullName || ""), "fa");
    if (sortBy === "most_requests") return (b.onBaManRequestsCount + b.eventsCount) - (a.onBaManRequestsCount + a.eventsCount);
    return (b.createdAtMs || 0) - (a.createdAtMs || 0);
  });

  const total = sorted.length;
  const totalPages = Math.max(1, Math.ceil(total / pageSize));
  const safePage = Math.min(page, totalPages);
  const items = sorted.slice((safePage - 1) * pageSize, safePage * pageSize);

  const cities = Array.from(new Set(all.map((u) => u.city).filter(Boolean))).sort((a, b) => a.localeCompare(b, "fa"));
  return stripFinancialFields({
    items,
    total,
    page: safePage,
    pageSize,
    totalPages,
    availableCities: cities,
    appliedFilters: {
      q, sectionKey, orgSubCategory, organizationId, accountStatus, subscriptionStatus, requestStatus, eventType, city: cityFilter, sortBy,
    },
  });
}

/**
 * Builds a complete, single-user dossier strictly aggregated under persistent userId.
 * Zero name-only matching. Zero financial or payment data.
 */
export function buildUserDataHubDossier(state, userId, { auth, nowMs = Date.now() } = {}) {
  const cleanId = safeStr(userId, 160);
  if (!cleanId) return { ok: false, status: 400, code: "INVALID_USER_ID", message: "شناسه کاربر نامعتبر است." };
  const crmMembers = buildUnifiedCrmMembers(state, nowMs, auth, { includeStandaloneAdmins: false });
  const baseUser = crmMembers.find((m) => m.userId === cleanId);
  if (!baseUser) {
    return { ok: false, status: 404, code: "USER_NOT_FOUND", message: "کاربر مورد نظر یافت نشد." };
  }

  const ds = collectAllSourceDatasets(state, nowMs);

  const onBaManParticipations = ds.obm.participations.filter((p) => p.applicantUserId === cleanId);
  const onBaManCityNeeds = ds.obm.submittedNeeds.filter((n) => n.userId === cleanId);

  const atlasFlags = ds.atlasRestricted.filter((a) => a?.userId === cleanId);
  const goldenAngels = baseUser.memberships.filter((m) => String(m.sectionType || "").toUpperCase().includes("ANGEL"));
  const ambassadors = [
    ...baseUser.memberships.filter((m) => String(m.sectionType || "").toUpperCase().includes("AMBASSADOR")),
    ...ds.requests.filter((r) => r.userId === cleanId && (normalizeFa(`${r.requestType} ${r.targetTitle}`).includes("سفیر") || String(r.requestType || "").toUpperCase().includes("AMBASSADOR"))),
  ];
  const organizations = baseUser.memberships
    .filter((m) => m.sectionType === "ORGANIZATION" || m.source === "ORG")
    .map((m) => ({ ...m, subCategory: classifyOrgSubCategory(m.sectionTitle, m.sectionId, m.trackKey) }));
  const ensemble = [
    ...ds.groupProductions.filter(
      (g) => g?.ownerUserId === cleanId || g?.leaderUserId === cleanId || g?.userId === cleanId ||
        (Array.isArray(g?.members) && g.members.some((mem) => mem?.userId === cleanId))
    ),
    ...baseUser.memberships.filter((m) => String(m.sectionType || "").toUpperCase().includes("ENSEMBLE")),
  ];
  const clubs = baseUser.memberships.filter((m) => ["CLUB", "HOUSE"].includes(String(m.sectionType || "").toUpperCase()));
  // ZERO financial fields in subscriptions — only status, title, startAt, endAt, daysRemaining, renewalCount!
  const subscriptions = baseUser.memberships
    .filter((m) => m.source === "BTMO" || m.requiresSubscription || m.endAtMs > 0)
    .map((m) => ({
      id: m.id,
      title: m.sectionTitle,
      categoryLabel: m.categoryLabel,
      status: m.status,
      startAt: m.startAt || "",
      endAt: m.endAt || "",
      daysRemaining: m.daysRemaining ?? -1,
      renewalCount: m.renewalCount || 0,
    }));
  const events = [
    ...ds.chairRegs.filter((c) => c?.userId === cleanId).map((c) => ({ ...c, eventCategory: classifyEventType(c) })),
    ...ds.socialEventRegs.filter((e) => e?.userId === cleanId).map((e) => ({ ...e, eventCategory: classifyEventType(e) })),
    ...ds.performerApps.filter((a) => a?.userId === cleanId || a?.applicantUserId === cleanId).map((a) => ({ ...a, eventCategory: classifyEventType(a) })),
  ];
  const halls = {
    followedHalls: ds.hallFollowers.filter((f) => f?.userId === cleanId),
    guestEntries: ds.hallGuests.filter((g) => g?.userId === cleanId),
    comments: ds.hallComments.filter((c) => c?.userId === cleanId),
  };
  const otherActivities = {
    requests: ds.requests.filter((r) => r?.userId === cleanId),
    tickets: ds.tickets.filter((t) => t?.userId === cleanId),
    suggestions: ds.suggestions.filter((s) => s?.userId === cleanId),
    audioRoomVisits: ds.audioParticipants.filter((a) => a?.userId === cleanId).length,
    liveVideoVisits: ds.liveVideoParticipants.filter((v) => v?.userId === cleanId).length,
    chatMessagesCount: ds.chatMessages.filter((c) => c?.senderUserId === cleanId || c?.userId === cleanId).length,
  };

  return {
    ok: true,
    status: 200,
    data: stripFinancialFields({
      summary: {
        userId: baseUser.userId,
        username: baseUser.publicUsername || baseUser.username || "",
        firstName: baseUser.firstName || "",
        lastName: baseUser.lastName || "",
        fullName: baseUser.fullName || "",
        phone: baseUser.phone || "",
        city: baseUser.city || "",
        primaryInstrument: baseUser.primaryInstrument || "",
        specialty: baseUser.specialty || "",
        roleLabel: baseUser.roleLabel || "کاربر عادی",
        accountStatus: baseUser.accountActivityStatus || "INACTIVE",
        subscriptionStatus: baseUser.subscriptionStatus || "NONE",
        angelsStatus: baseUser.angelsStatus || "NONE",
        organizationTitle: baseUser.organizationTitle || "",
        createdAt: baseUser.createdAt || "",
        lastActiveAt: baseUser.lastActiveAt || "",
        profileCompletionPercent: baseUser.profileCompletionPercent || 0,
      },
      memberships: baseUser.memberships,
      subscriptions,
      onBaMan: { participations: onBaManParticipations, cityNeeds: onBaManCityNeeds },
      atlas: { city: baseUser.city || "", primaryInstrument: baseUser.primaryInstrument || "", restrictedFlags: atlasFlags },
      goldenAngels: { status: baseUser.angelsStatus || "NONE", records: goldenAngels },
      ambassadors,
      organizations,
      ensemble,
      clubs,
      events,
      halls,
      otherActivities,
    }),
  };
}

export function queryUserDataHubSection(state, sectionKey, query = {}, { auth, nowMs = Date.now() } = {}) {
  const key = String(sectionKey || "").trim().toUpperCase();
  const ds = collectAllSourceDatasets(state, nowMs);
  const q = normalizeFa(query.q || query.search || "");
  const statusFilter = String(query.status || "ALL").trim().toUpperCase();
  const page = Math.max(1, Number.parseInt(String(query.page || "1"), 10) || 1);
  const pageSize = Math.min(100, Math.max(1, Number.parseInt(String(query.pageSize || "25"), 10) || 25));

  let records = [];
  if (key === "ON_BA_MAN") {
    records = [
      ...ds.obm.participations.map((p) => ({
        id: p.id,
        kind: "PARTICIPATION",
        userId: p.applicantUserId || "",
        title: p.needTitle || p.videoTitle || "مشارکت در اون با من",
        userName: p.applicantName || "",
        phone: p.phone || "",
        city: p.city || "",
        status: p.statusKey || "NEW",
        createdAtMs: p.createdAtMs || 0,
        subtitle: p.assignedSpecialistName ? `کارشناس: ${p.assignedSpecialistName}` : (p.skillOrPlan || ""),
      })),
      ...ds.obm.submittedNeeds.map((n) => ({
        id: n.id,
        kind: "CITY_NEED",
        userId: n.userId || "",
        title: n.title || "نیاز شهری",
        userName: n.fullName || `${n.firstName || ""} ${n.lastName || ""}`.trim(),
        phone: n.phone || "",
        city: "",
        status: n.statusKey || "NEW",
        createdAtMs: n.createdAtMs || 0,
        subtitle: "پیشنهاد نیاز مردمی",
      })),
    ];
  } else if (key === "ATLAS") {
    records = ds.users
      .filter((u) => u.city || u.primaryInstrument)
      .map((u) => ({
        id: u.userId,
        kind: "ATLAS_PROFILE",
        userId: u.userId,
        title: u.primaryInstrument || "نوازنده",
        userName: u.fullName || `${u.firstName || ""} ${u.lastName || ""}`.trim() || u.phone,
        phone: u.phone || "",
        city: u.city || "",
        status: u.isRevoked ? "SUSPENDED" : "ACTIVE",
        createdAtMs: parseMs(u.createdAt),
        subtitle: u.specialty || "",
      }));
  } else if (key === "GOLDEN_ANGELS") {
    records = ds.users
      .filter((u) => u.angelsStatus && u.angelsStatus !== "NONE")
      .map((u) => ({
        id: u.userId,
        kind: "GOLDEN_ANGEL",
        userId: u.userId,
        title: "Golden Angels",
        userName: u.fullName || `${u.firstName || ""} ${u.lastName || ""}`.trim() || u.phone,
        phone: u.phone || "",
        city: u.city || "",
        status: u.angelsStatus,
        createdAtMs: parseMs(u.updatedAt || u.createdAt),
        subtitle: u.organizationTitle || "",
      }));
  } else if (key === "AMBASSADORS") {
    records = ds.requests
      .filter((r) => normalizeFa(`${r.requestType} ${r.categoryId} ${r.targetTitle}`).includes("سفیر") || String(r.requestType || "").toUpperCase().includes("AMBASSADOR"))
      .map((r) => ({
        id: r.id,
        kind: "AMBASSADOR_REQUEST",
        userId: r.userId || "",
        title: r.targetTitle || "درخواست سفیر",
        userName: r.userName || `${r.firstName || ""} ${r.lastName || ""}`.trim(),
        phone: r.phone || "",
        city: r.city || "",
        status: r.status || "NEW",
        createdAtMs: parseMs(r.createdAt),
        subtitle: r.requestType || "",
      }));
  } else if (key === "ORGANIZATIONS") {
    const subFilter = String(query.orgSubCategory || "ALL").trim().toUpperCase();
    records = [
      ...ds.sectionMems.filter((m) => String(m.sectionType || "").toUpperCase() === "ORGANIZATION"),
      ...ds.orgMems,
    ]
      .map((m) => {
        const sub = classifyOrgSubCategory(m.sectionTitle || "", m.sectionId || m.organizationId || "", m.trackKey || "");
        return {
          id: m.id,
          kind: "ORGANIZATION",
          userId: m.userId || "",
          title: m.sectionTitle || m.organizationId || "تشکل",
          userName: m.userName || m.applicantName || "",
          phone: m.userPhone || "",
          city: "",
          status: m.status || "PENDING",
          createdAtMs: parseMs(m.requestedAt || m.createdAt),
          subCategoryKey: sub.key,
          subtitle: sub.labelFa,
        };
      })
      .filter((r) => !subFilter || subFilter === "ALL" || r.subCategoryKey === subFilter);
  } else if (key === "ENSEMBLE") {
    const pillarDisplayTitles = {
      WATER: "Water",
      CRUST: "Crust",
      MANTLE: "Mantle",
      CORE: "Core",
    };

    const isActiveEnsembleStatus = (statusRaw) => {
      const s = String(statusRaw || "").trim().toUpperCase();
      return s === "ACTIVE" || s === "APPROVED";
    };

    const resolveRecordHierarchy = (raw = {}) => {
      const hasStructured =
        raw.ensemblePathId ||
        raw.pillarId ||
        (raw.ensemblePath && typeof raw.ensemblePath === "object") ||
        (typeof raw.targetRef === "string" && raw.targetRef.toLowerCase().startsWith("band_"));
      if (!hasStructured) return null;
      return resolveEnsembleHierarchy({
        targetRef: raw.targetRef || "",
        ensemblePathId: raw.ensemblePathId || "",
        ensemblePath:
          raw.ensemblePath && typeof raw.ensemblePath === "object"
            ? raw.ensemblePath
            : raw.pillarId
              ? {
                  pillarId: raw.pillarId,
                  categoryId: raw.categoryId || "",
                  subCategoryId: raw.subCategoryId || "",
                  ageGroupKey: raw.ageGroupKey || "",
                }
              : null,
      });
    };

    const usersById = new Map(ds.users.map((u) => [String(u.userId || ""), u]));

    const subscriptionRecords = ds.unifiedReqs
      .filter((r) => String(r.entitlementKey || "").toUpperCase() === "ENSEMBLE_SUBSCRIPTION")
      .map((r) => {
        const h = resolveRecordHierarchy(r);
        const u = usersById.get(String(r.userId || "")) || null;
        const userName = safeStr(
          r.userName || `${r.firstName || ""} ${r.lastName || ""}`.trim() || `${u?.firstName || ""} ${u?.lastName || ""}`.trim(),
          160
        );
        const phone = safeStr(r.userPhone || u?.phone || "", 40);
        const city = safeStr(r.city || u?.city || "", 80);
        const title = h?.pathBreadcrumbFa
          ? h.pathBreadcrumbFa
          : safeStr(r.entitlementTitleFa || "عضویت در گروه‌نوازی", 180);
        const subtitleParts = [];
        if (r.requestKind === "RENEWAL") subtitleParts.push("تمدید عضویت");
        if (h?.ageGroupTitleFa) subtitleParts.push(`رده سنی: ${h.ageGroupTitleFa}`);
        if (r.requestNote) subtitleParts.push(safeStr(r.requestNote, 120));
        return {
          id: safeStr(r.id || "", 120),
          kind: "ENSEMBLE_SUBSCRIPTION",
          sourceType: "ENSEMBLE_SUBSCRIPTION",
          userId: safeStr(r.userId || "", 120),
          title,
          userName,
          phone,
          city,
          status: safeStr(r.status || "PENDING", 60),
          createdAtMs: parseMs(r.createdAt || r.requestedAt || r.createdAtMs),
          subtitle: subtitleParts.join(" • ") || "درخواست عضویت گروه‌نوازی",
          pillarId: h?.pillarId || "",
          pillarTitle: h ? pillarDisplayTitles[h.pillarId] || h.pillarTitle : "",
          categoryId: h?.categoryId || "",
          categoryTitle: h?.categoryTitle || "",
          subCategoryId: h?.subCategoryId || "",
          subCategoryTitle: h?.subCategoryTitle || "",
          ageGroupKey: h?.ageGroupKey || "",
          ageGroupTitleFa: h?.ageGroupTitleFa || "",
          ensemblePathId: h?.ensemblePathId || "",
          pathBreadcrumbFa: h?.pathBreadcrumbFa || "",
        };
      });

    const groupProdRecords = ds.groupProductions.map((g) => {
      const h = resolveRecordHierarchy(g);
      const memberCount = Array.isArray(g.members)
        ? g.members.length
        : Array.isArray(g.memberNames)
          ? g.memberNames.length
          : 0;
      const ownerId = safeStr(g.ownerUserId || g.leaderUserId || g.userId || g.creatorId || "", 120);
      const ownerUser = ownerId ? usersById.get(ownerId) || null : null;
      const subtitleParts = [];
      if (memberCount > 0) subtitleParts.push(`${memberCount} عضو`);
      if (g.activityType) subtitleParts.push(safeStr(g.activityType, 80));
      if (g.genre) subtitleParts.push(`سبک: ${safeStr(g.genre, 80)}`);
      if (!h) subtitleParts.push("سابقه قدیمی بدون شاخه ثبت‌شده");
      return {
        id: safeStr(g.id || "", 120),
        kind: "GROUP_PRODUCTION",
        sourceType: "GROUP_PRODUCTION",
        userId: ownerId,
        title: safeStr(g.title || g.name || g.orgTitle || "تولید گروهی", 180),
        userName: safeStr(g.leaderName || g.ownerName || g.creatorName || `${ownerUser?.firstName || ""} ${ownerUser?.lastName || ""}`.trim(), 160),
        phone: safeStr(g.phone || ownerUser?.phone || "", 40),
        city: safeStr(g.city || ownerUser?.city || "", 80),
        status: safeStr(g.status || "ACTIVE", 60),
        createdAtMs: parseMs(g.createdAt || g.createdAtMs),
        subtitle: subtitleParts.join(" • "),
        pillarId: h?.pillarId || "",
        pillarTitle: h ? pillarDisplayTitles[h.pillarId] || h.pillarTitle : "",
        categoryId: h?.categoryId || "",
        categoryTitle: h?.categoryTitle || "",
        subCategoryId: h?.subCategoryId || "",
        subCategoryTitle: h?.subCategoryTitle || "",
        ageGroupKey: h?.ageGroupKey || "",
        ageGroupTitleFa: h?.ageGroupTitleFa || "",
        ensemblePathId: h?.ensemblePathId || "",
        pathBreadcrumbFa: h?.pathBreadcrumbFa || "",
      };
    });

    const baseEnsembleRecords = [...subscriptionRecords, ...groupProdRecords].filter((r) => {
      if (statusFilter && statusFilter !== "ALL" && String(r.status || "").toUpperCase() !== statusFilter) return false;
      if (q) {
        const hay = normalizeFa(
          [
            r.title,
            r.userName,
            r.phone,
            r.userId,
            r.subtitle,
            r.city,
            r.pillarTitle,
            r.pillarId,
            r.categoryTitle,
            r.subCategoryTitle,
            r.ageGroupTitleFa,
            r.pathBreadcrumbFa,
          ].join(" ")
        );
        if (!hay.includes(q)) return false;
      }
      return true;
    });

    const buildAgeCounts = (list) => {
      const counts = { CHILD: 0, TEEN: 0, ADULT: 0 };
      for (const item of list) {
        const ak = String(item.ageGroupKey || "").toUpperCase();
        if (ak === "CHILD" || ak === "TEEN" || ak === "ADULT") counts[ak] += 1;
      }
      return counts;
    };

    const countUniqueUsers = (list) => new Set(list.map((r) => r.userId).filter(Boolean)).size;

    const pillarSummaries = BAND_PILLARS.map((pillar) => {
      const pItems = baseEnsembleRecords.filter((r) => r.pillarId === pillar.id);
      const categories = BAND_CATEGORIES.map((cat) => {
        const cItems = pItems.filter((r) => r.categoryId === cat.id);
        const subCategories = cat.subCategories.map((sub) => {
          const sItems = cItems.filter((r) => r.subCategoryId === sub.id);
          return {
            id: sub.id,
            titleFa: sub.titleFa,
            totalCount: sItems.length,
            pendingCount: sItems.filter((r) => isNewStatus(r.status)).length,
            activeCount: sItems.filter((r) => isActiveEnsembleStatus(r.status)).length,
            uniqueUsersCount: countUniqueUsers(sItems),
            ageCounts: buildAgeCounts(sItems),
          };
        });
        return {
          id: cat.id,
          titleFa: cat.titleFa,
          totalCount: cItems.length,
          pendingCount: cItems.filter((r) => isNewStatus(r.status)).length,
          activeCount: cItems.filter((r) => isActiveEnsembleStatus(r.status)).length,
          uniqueUsersCount: countUniqueUsers(cItems),
          ageCounts: buildAgeCounts(cItems),
          subCategories,
        };
      });
      return {
        id: pillar.id,
        title: pillarDisplayTitles[pillar.id] || pillar.titleFa,
        subtitleFa: pillar.shortTitleFa || "",
        totalCount: pItems.length,
        pendingCount: pItems.filter((r) => isNewStatus(r.status)).length,
        activeCount: pItems.filter((r) => isActiveEnsembleStatus(r.status)).length,
        uniqueUsersCount: countUniqueUsers(pItems),
        categories,
      };
    });

    const unassignedItems = baseEnsembleRecords.filter((r) => !r.pillarId);
    const ensembleHierarchy = {
      totalCount: baseEnsembleRecords.length,
      pendingCount: baseEnsembleRecords.filter((r) => isNewStatus(r.status)).length,
      activeCount: baseEnsembleRecords.filter((r) => isActiveEnsembleStatus(r.status)).length,
      uniqueUsersCount: countUniqueUsers(baseEnsembleRecords),
      unassignedCount: unassignedItems.length,
      unassignedPendingCount: unassignedItems.filter((r) => isNewStatus(r.status)).length,
      unassignedActiveCount: unassignedItems.filter((r) => isActiveEnsembleStatus(r.status)).length,
      unassignedUniqueUsersCount: countUniqueUsers(unassignedItems),
      pillars: pillarSummaries,
      ageGroups: BAND_AGE_GROUPS.map((a) => ({ key: a.key, titleFa: a.titleFa })),
    };

    const pillarFilter = String(query.pillarId || "ALL").trim().toUpperCase();
    const categoryFilter = String(query.categoryId || "ALL").trim().toLowerCase();
    const subCategoryFilter = String(query.subCategoryId || "ALL").trim().toLowerCase();
    const ageFilter = String(query.ageGroupKey || "ALL").trim().toUpperCase();

    const filteredEnsemble = baseEnsembleRecords
      .filter((r) => {
        if (pillarFilter && pillarFilter !== "ALL") {
          if (pillarFilter === "UNASSIGNED") {
            if (r.pillarId) return false;
          } else if (r.pillarId !== pillarFilter) {
            return false;
          }
        }
        if (categoryFilter && categoryFilter !== "all" && r.categoryId !== categoryFilter) return false;
        if (subCategoryFilter && subCategoryFilter !== "all" && r.subCategoryId !== subCategoryFilter) return false;
        if (ageFilter && ageFilter !== "ALL" && r.ageGroupKey !== ageFilter) return false;
        return true;
      })
      .sort((a, b) => (b.createdAtMs || 0) - (a.createdAtMs || 0));

    const ensembleTotal = filteredEnsemble.length;
    const ensembleTotalPages = Math.max(1, Math.ceil(ensembleTotal / pageSize));
    const ensembleSafePage = Math.min(page, ensembleTotalPages);
    const ensembleItems = filteredEnsemble.slice((ensembleSafePage - 1) * pageSize, ensembleSafePage * pageSize);

    return stripFinancialFields({
      sectionKey: key,
      items: ensembleItems,
      total: ensembleTotal,
      page: ensembleSafePage,
      pageSize,
      totalPages: ensembleTotalPages,
      ensembleHierarchy,
    });
  } else if (key === "CLUBS") {
    records = ds.sectionMems
      .filter((m) => ["CLUB", "HOUSE"].includes(String(m.sectionType || "").toUpperCase()))
      .map((m) => ({
        id: m.id,
        kind: String(m.sectionType || "CLUB").toUpperCase(),
        userId: m.userId || "",
        title: m.sectionTitle || m.sectionId || "باشگاه / خانه",
        userName: m.userName || m.applicantName || "",
        phone: m.userPhone || "",
        city: "",
        status: m.status || "PENDING",
        createdAtMs: parseMs(m.requestedAt || m.createdAt),
        subtitle: String(m.sectionType || "").toUpperCase() === "HOUSE" ? "خانه ساز" : "باشگاه",
      }));
  } else if (key === "SUBSCRIPTIONS") {
    // ZERO financial fields — dates, status, renewals ONLY
    records = [
      ...ds.btmoSubs.map((s) => ({
        id: s.id,
        kind: "BTMO_SUBSCRIPTION",
        userId: s.userId || "",
        title: s.entityTitle || "اشتراک BTMO",
        userName: s.userName || "",
        phone: s.phone || "",
        city: "",
        status: s.status || "PENDING",
        createdAtMs: Number(s.createdAtMs || s.startAtMs || 0),
        subtitle: s.endAtMs ? `پایان: ${new Date(s.endAtMs).toISOString().slice(0, 10)}` : "بدون تاریخ پایان",
      })),
      ...ds.unifiedReqs
        .filter((u) => u.requiresSubscription || u.endAtMs > 0)
        .map((u) => ({
          id: u.id,
          kind: "UNIFIED_SUBSCRIPTION",
          userId: u.userId || "",
          title: u.entitlementTitleFa || u.entitlementKey || "اشتراک پلتفرم",
          userName: u.userName || "",
          phone: u.userPhone || "",
          city: "",
          status: u.status || "PENDING",
          createdAtMs: parseMs(u.createdAt),
          subtitle: u.endAt ? `پایان: ${String(u.endAt).slice(0, 10)}` : "",
        })),
    ];
  } else if (key === "EVENTS") {
    const evTypeFilter = String(query.eventType || "ALL").trim().toUpperCase();
    records = [
      ...ds.chairRegs.map((c) => ({ ...c, _src: "CHAIR" })),
      ...ds.socialEventRegs.map((e) => ({ ...e, _src: "SOCIAL_EVENT" })),
      ...ds.performerApps.map((a) => ({ ...a, _src: "PERFORMER" })),
    ]
      .map((item) => {
        const cls = classifyEventType(item);
        return {
          id: item.id || "",
          kind: item._src,
          userId: item.userId || item.applicantUserId || "",
          title: item.eventTitle || item.title || item.targetTitle || cls.labelFa,
          userName: item.fullName || item.applicantName || item.userName || "",
          phone: item.phone || "",
          city: item.city || "",
          status: item.status || "NEW",
          createdAtMs: parseMs(item.createdAt || item.createdAtMs),
          eventTypeKey: cls.key,
          subtitle: cls.labelFa,
        };
      })
      .filter((r) => !evTypeFilter || evTypeFilter === "ALL" || r.eventTypeKey === evTypeFilter);
  } else if (key === "HALLS") {
    records = [
      ...ds.hallGuests.map((g) => ({
        id: g.id || "",
        kind: "HALL_GUEST",
        userId: g.userId || "",
        title: g.hallTitle || g.hallId || "تالار",
        userName: g.displayName || g.fullName || "",
        phone: g.phone || "",
        city: "",
        status: g.status || "ACTIVE",
        createdAtMs: parseMs(g.createdAt || g.createdAtMs),
        subtitle: "مهمان تالار",
      })),
      ...ds.hallFollowers.map((f) => ({
        id: f.id || `${f.hallId}:${f.userId}`,
        kind: "HALL_FOLLOWER",
        userId: f.userId || "",
        title: f.hallTitle || f.hallId || "تالار",
        userName: f.userName || "",
        phone: "",
        city: "",
        status: "ACTIVE",
        createdAtMs: parseMs(f.createdAt || f.createdAtMs),
        subtitle: "دنبال‌کننده",
      })),
    ];
  } else if (key === "REQUESTS_TICKETS") {
    records = [
      ...ds.tickets.map((t) => ({
        id: t.id || "",
        kind: "TICKET",
        userId: t.userId || "",
        title: t.subject || t.title || "تیکت پشتیبانی",
        userName: t.userName || "",
        phone: t.phone || "",
        city: "",
        status: t.status || "OPEN",
        createdAtMs: parseMs(t.createdAt),
        subtitle: "پشتیبانی",
      })),
      ...ds.requests.map((r) => ({
        id: r.id || "",
        kind: "REQUEST",
        userId: r.userId || "",
        title: r.targetTitle || r.requestType || "درخواست",
        userName: r.userName || "",
        phone: r.phone || "",
        city: r.city || "",
        status: r.status || "NEW",
        createdAtMs: parseMs(r.createdAt),
        subtitle: r.categoryId || "",
      })),
    ];
  } else if (key === "ROOMS_CHAT") {
    records = [
      ...ds.audioParticipants.map((p, idx) => ({
        id: p.id || `audio_${idx}`,
        kind: "AUDIO_ROOM",
        userId: p.userId || "",
        title: p.roomTitle || p.roomId || "اتاق صوتی",
        userName: p.displayName || "",
        phone: "",
        city: "",
        status: "ACTIVE",
        createdAtMs: parseMs(p.joinedAt || p.createdAt),
        subtitle: "اتاق صوتی",
      })),
      ...ds.liveVideoParticipants.map((p, idx) => ({
        id: p.id || `video_${idx}`,
        kind: "LIVE_VIDEO",
        userId: p.userId || "",
        title: p.roomTitle || p.roomId || "اتاق ویدیویی",
        userName: p.displayName || "",
        phone: "",
        city: "",
        status: "ACTIVE",
        createdAtMs: parseMs(p.joinedAt || p.createdAt),
        subtitle: "پخش ویدیویی",
      })),
    ];
  }

  const filtered = records
    .filter((r) => {
      if (statusFilter && statusFilter !== "ALL" && String(r.status || "").toUpperCase() !== statusFilter) return false;
      if (q) {
        const hay = normalizeFa([r.title, r.userName, r.phone, r.userId, r.subtitle, r.city].join(" "));
        if (!hay.includes(q)) return false;
      }
      return true;
    })
    .sort((a, b) => (b.createdAtMs || 0) - (a.createdAtMs || 0));

  const total = filtered.length;
  const totalPages = Math.max(1, Math.ceil(total / pageSize));
  const safePage = Math.min(page, totalPages);
  const items = filtered.slice((safePage - 1) * pageSize, safePage * pageSize);

  return stripFinancialFields({
    sectionKey: key,
    items,
    total,
    page: safePage,
    pageSize,
    totalPages,
  });
}

/**
 * Generates clean tabular dataset respecting active filters, used by both
 * XLSX builder and PDF report endpoint. Strictly zero financial columns.
 */
export function buildUserDataHubExportDataset(state, { scope = "USERS", sectionKey = "", userId = "", query = {}, auth, nowMs = Date.now() } = {}) {
  const upperScope = String(scope || "USERS").trim().toUpperCase();
  const safeDate = new Date(nowMs).toISOString().slice(0, 10);

  if (upperScope === "DOSSIER" && userId) {
    const dossierRes = buildUserDataHubDossier(state, userId, { auth, nowMs });
    if (!dossierRes.ok) return dossierRes;
    const d = dossierRes.data;
    const headers = ["بخش", "عنوان / توضیح", "وضعیت", "جزئیات"];
    const rows = [
      ["خلاصه حساب", d.summary.fullName || d.summary.userId, d.summary.accountStatus, `شناسه: ${d.summary.userId} | تماس: ${d.summary.phone || "—"} | شهر: ${d.summary.city || "—"}`],
      ["اشتراک‌ها", `${d.subscriptions.length} اشتراک (بدون اطلاعات مالی)`, d.summary.subscriptionStatus, d.subscriptions.map((s) => `${s.title} (${s.status})`).join("؛ ") || "—"],
      ["اون با من", `${d.onBaMan.participations.length} مشارکت / ${d.onBaMan.cityNeeds.length} نیاز شهری`, "فعال", d.onBaMan.participations.map((p) => `${p.needTitle || p.videoTitle} (${p.statusKey})`).join("؛ ") || "—"],
      ["Golden Angels", "وضعیت Golden Angels", d.goldenAngels.status, `${d.goldenAngels.records.length} رکورد`],
      ["سفیران", "درخواست‌های سفیران", "-", `${d.ambassadors.length} رکورد`],
      ["تشکل‌ها", `${d.organizations.length} عضویت تشکل`, "-", d.organizations.map((o) => `${o.sectionTitle} (${o.subCategory?.labelFa || ""})`).join("؛ ") || "—"],
      ["گروه‌نوازی", `${d.ensemble.length} فعالیت گروهی`, "-", "-"],
      ["باشگاه‌ها و خانه‌ها", `${d.clubs.length} عضویت`, "-", d.clubs.map((c) => `${c.sectionTitle} (${c.status})`).join("؛ ") || "—"],
      ["رویدادها", `${d.events.length} مشارکت رویداد`, "-", d.events.map((e) => `${e.eventTitle || e.title || e.eventCategory?.labelFa} (${e.status || ""})`).join("؛ ") || "—"],
      ["درخواست‌ها و پشتیبانی", `${d.otherActivities.tickets.length} تیکت / ${d.otherActivities.requests.length} درخواست`, "-", "-"],
    ];
    return {
      ok: true,
      data: {
        title: `پرونده جامع کاربر: ${d.summary.fullName || d.summary.userId}`,
        sheetName: "پرونده کاربر MOK",
        filename: `mok_user_dossier_${safeStr(userId, 40).replace(/[^a-zA-Z0-9_-]/g, "_")}_${safeDate}.xlsx`,
        filterSummary: `شناسه کاربر: ${d.summary.userId}`,
        headers,
        rows,
        count: rows.length,
        generatedAtIso: new Date(nowMs).toISOString(),
      },
    };
  }

  if (upperScope === "SECTION" && sectionKey) {
    const res = queryUserDataHubSection(state, sectionKey, { ...query, page: 1, pageSize: 2000 }, { auth, nowMs });
    const secMeta = USER_DATA_HUB_SECTIONS.find((s) => s.key === sectionKey.toUpperCase());
    const headers = ["ردیف", "شناسه", "کاربر", "شماره تماس", "عنوان", "شهر", "وضعیت", "جزئیات"];
    const rows = res.items.map((it, idx) => [
      { value: idx + 1, type: "number" },
      { value: it.id, type: "text" },
      { value: it.userName || "—", type: "text" },
      { value: it.phone || "—", type: "text" },
      { value: it.title || "—", type: "text" },
      { value: it.city || "—", type: "text" },
      { value: it.status || "—", type: "text" },
      { value: it.pathBreadcrumbFa ? [it.pathBreadcrumbFa, it.subtitle].filter(Boolean).join(" | ") : (it.subtitle || "—"), type: "text" },
    ]);
    return {
      ok: true,
      data: {
        title: `گزارش بخش ${secMeta?.titleFa || sectionKey}`,
        sheetName: secMeta?.titleFa || sectionKey,
        filename: `mok_hub_${sectionKey.toLowerCase()}_${safeDate}.xlsx`,
        filterSummary: `جستجو: ${query.q || "همه"} | وضعیت: ${query.status || "همه"}`,
        headers,
        rows,
        count: rows.length,
        generatedAtIso: new Date(nowMs).toISOString(),
      },
    };
  }

  const usersRes = queryUserDataHubUsers(state, { ...query, page: 1, pageSize: 2000 }, { auth, nowMs });
  const headers = [
    "ردیف", "شناسه کاربر", "نام و نام خانوادگی", "شماره تماس", "شهر", "ساز اصلی",
    "نقش", "وضعیت حساب", "وضعیت اشتراک", "تشکل", "اون با من", "رویدادها", "تیکت باز", "تاریخ ثبت‌نام",
  ];
  const rows = usersRes.items.map((u, idx) => [
    { value: idx + 1, type: "number" },
    { value: u.userId, type: "text" },
    { value: u.fullName || "—", type: "text" },
    { value: u.phone || "—", type: "text" },
    { value: u.city || "—", type: "text" },
    { value: u.primaryInstrument || "—", type: "text" },
    { value: u.roleLabel || "—", type: "text" },
    { value: u.accountStatus || "—", type: "text" },
    { value: u.subscriptionStatus || "NONE", type: "text" },
    { value: u.organizationTitle || "—", type: "text" },
    { value: u.onBaManRequestsCount || 0, type: "number" },
    { value: u.eventsCount || 0, type: "number" },
    { value: u.openTicketsCount || 0, type: "number" },
    { value: u.createdAt ? String(u.createdAt).slice(0, 10) : "—", type: "text" },
  ]);
  return {
    ok: true,
    data: {
      title: "گزارش جامع کاربران MOK (بدون اطلاعات مالی)",
      sheetName: "کاربران MOK",
      filename: `mok_user_data_hub_${safeDate}.xlsx`,
      filterSummary: `بخش: ${query.sectionKey || "همه"} | اشتراک: ${query.subscriptionStatus || "همه"} | جستجو: ${query.q || "ندارد"}`,
      headers,
      rows,
      count: rows.length,
      generatedAtIso: new Date(nowMs).toISOString(),
    },
  };
}

export function exportUserDataHubXlsx(state, opts) {
  const dsRes = buildUserDataHubExportDataset(state, opts);
  if (!dsRes.ok) return dsRes;
  const { title, sheetName, filename, headers, rows, count } = dsRes.data;
  const buffer = buildXlsxWorkbookBuffer({ sheetName, headers, rows });
  return {
    ok: true,
    status: 200,
    data: { title, sheetName, filename, count, buffer },
  };
}
