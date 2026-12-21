import {
  BTMO_STATUS_MESSAGES_FA,
  ensureBtmoSyncAndPerformerState,
  findMokUserEntry,
  resolveUserBtmoMembershipGate,
} from "./btmoEventGateModule.mjs";

export const CANONICAL_CLUBS = Object.freeze([
  Object.freeze({
    id: "venue_club_traditional",
    aliases: Object.freeze(["venue_club_traditional", "club_traditional", "traditional"]),
    titleFa: "کلوب سنتی",
    genreKey: "traditional",
  }),
  Object.freeze({
    id: "venue_club_pop",
    aliases: Object.freeze(["venue_club_pop", "club_pop", "pop"]),
    titleFa: "کلوب پاپ",
    genreKey: "pop",
  }),
  Object.freeze({
    id: "venue_club_rock",
    aliases: Object.freeze(["venue_club_rock", "club_rock", "rock"]),
    titleFa: "کلوب راک",
    genreKey: "rock",
  }),
  Object.freeze({
    id: "venue_club_classic",
    aliases: Object.freeze(["venue_club_classic", "club_classic", "classic"]),
    titleFa: "کلوب کلاسیک",
    genreKey: "classic",
  }),
  Object.freeze({
    id: "venue_club_fusion",
    aliases: Object.freeze(["venue_club_fusion", "club_fusion", "fusion"]),
    titleFa: "کلوب تلفیقی",
    genreKey: "fusion",
  }),
  Object.freeze({
    id: "venue_club_folk",
    aliases: Object.freeze(["venue_club_folk", "club_folk", "folk"]),
    titleFa: "کلوب محلی",
    genreKey: "folk",
  }),
]);

export const CANONICAL_MUSIC_HOUSES = Object.freeze([
  Object.freeze({
    id: "house_violin",
    aliases: Object.freeze(["house_violin", "violin"]),
    titleFa: "خانه ویولن",
    instrument: "ویولن",
  }),
  Object.freeze({
    id: "house_piano",
    aliases: Object.freeze(["house_piano", "piano"]),
    titleFa: "خانه پیانو",
    instrument: "پیانو",
  }),
  Object.freeze({
    id: "house_guitar",
    aliases: Object.freeze(["house_guitar", "guitar"]),
    titleFa: "خانه گیتار",
    instrument: "گیتار",
  }),
  Object.freeze({
    id: "house_flute",
    aliases: Object.freeze(["house_flute", "flute"]),
    titleFa: "خانه فلوت",
    instrument: "فلوت",
  }),
  Object.freeze({
    id: "house_vocals",
    aliases: Object.freeze(["house_vocals", "vocals"]),
    titleFa: "خانه آواز و خوانندگان",
    instrument: "آواز",
  }),
  Object.freeze({
    id: "house_santoor",
    aliases: Object.freeze(["house_santoor", "santoor"]),
    titleFa: "خانه سنتور",
    instrument: "سنتور",
  }),
  Object.freeze({
    id: "house_tar_setar",
    aliases: Object.freeze(["house_tar_setar", "tar_setar"]),
    titleFa: "خانه تار و سه‌تار",
    instrument: "تار و سه‌تار",
  }),
  Object.freeze({
    id: "house_daf",
    aliases: Object.freeze(["house_daf", "daf"]),
    titleFa: "خانه دف",
    instrument: "دف",
  }),
  Object.freeze({
    id: "house_percussion",
    aliases: Object.freeze(["house_percussion", "percussion"]),
    titleFa: "خانه سازهای کوبه‌ای",
    instrument: "سازهای کوبه‌ای",
  }),
]);

const CLUB_ALIAS_TO_META = new Map();
for (const club of CANONICAL_CLUBS) {
  for (const alias of club.aliases) {
    CLUB_ALIAS_TO_META.set(alias.toLowerCase(), club);
  }
}

const HOUSE_ALIAS_TO_META = new Map();
for (const house of CANONICAL_MUSIC_HOUSES) {
  for (const alias of house.aliases) {
    HOUSE_ALIAS_TO_META.set(alias.toLowerCase(), house);
  }
}

function cleanStr(value, maxLen = 200) {
  return String(value ?? "").trim().slice(0, maxLen);
}

function normalizeToken(raw) {
  return cleanStr(raw, 128).toLowerCase().replace(/^(room_|venue_)+/, "");
}

export function normalizeCommunitySectionType(sectionType) {
  const upper = cleanStr(sectionType, 40).toUpperCase();
  if (upper === "CLUB" || upper === "CLUBS") return "CLUB";
  if (upper === "HOUSE" || upper === "HOUSES") return "HOUSE";
  return upper;
}

export function isBtmoGatedCommunitySpace(sectionType) {
  const norm = normalizeCommunitySectionType(sectionType);
  return norm === "CLUB" || norm === "HOUSE";
}

export function resolveCanonicalClubMeta(sectionId) {
  const raw = cleanStr(sectionId, 128).toLowerCase();
  if (!raw) return null;
  return CLUB_ALIAS_TO_META.get(raw) || CLUB_ALIAS_TO_META.get(normalizeToken(raw)) || null;
}

export function resolveCanonicalHouseMeta(sectionId) {
  const raw = cleanStr(sectionId, 128).toLowerCase();
  if (!raw) return null;
  return HOUSE_ALIAS_TO_META.get(raw) || HOUSE_ALIAS_TO_META.get(normalizeToken(raw)) || null;
}

export function canonicalCommunitySpaceId(sectionType, sectionId) {
  const normType = normalizeCommunitySectionType(sectionType);
  if (normType === "CLUB") {
    return resolveCanonicalClubMeta(sectionId)?.id || cleanStr(sectionId, 128);
  }
  if (normType === "HOUSE") {
    return resolveCanonicalHouseMeta(sectionId)?.id || cleanStr(sectionId, 128);
  }
  return cleanStr(sectionId, 128);
}

export function resolveCommunitySpaceTitle(sectionType, sectionId, fallbackTitle = "") {
  const normType = normalizeCommunitySectionType(sectionType);
  const cleanFallback = cleanStr(fallbackTitle, 160);
  if (normType === "CLUB") {
    return resolveCanonicalClubMeta(sectionId)?.titleFa || cleanFallback || "این کلوب";
  }
  if (normType === "HOUSE") {
    return resolveCanonicalHouseMeta(sectionId)?.titleFa || cleanFallback || "این خانه موسیقی";
  }
  return cleanFallback || cleanStr(sectionId, 160);
}

export function buildBtmoLockedSpaceMessages({ sectionType, sectionId = "", spaceTitle = "" }) {
  const normType = normalizeCommunitySectionType(sectionType);
  const title = resolveCommunitySpaceTitle(normType, sectionId, spaceTitle);
  if (normType === "HOUSE") {
    return {
      membershipMessageFa: `برای پیوستن به ${title}، ابتدا باید در BTMO عضو شوید.`,
      membershipButtonFa: "ورود به BTMO",
      chatMessageFa: `برای ورود به گفتگوی ${title} و مشاهده و مشارکت در بحث‌های عمومی، باید عضویت تأییدشده در BTMO داشته باشید.`,
      chatButtonFa: "عضویت در BTMO",
      spaceTitleFa: title,
    };
  }
  return {
    membershipMessageFa: "برای پیوستن به این کلوب، ابتدا باید در BTMO عضو شوید.",
    membershipButtonFa: "ورود به BTMO",
    chatMessageFa: "برای ورود به گفتگوی این کلوب و مشارکت در بحث‌های عمومی، باید عضویت تأییدشده در BTMO داشته باشید.",
    chatButtonFa: "عضویت در BTMO",
    spaceTitleFa: title,
  };
}

export function buildBtmoLockedSpaceError({
  sectionType,
  sectionId = "",
  spaceTitle = "",
  gate,
  context = "MEMBERSHIP",
}) {
  const normType = normalizeCommunitySectionType(sectionType);
  const isChat = cleanStr(context, 20).toUpperCase() === "CHAT";
  const copy = buildBtmoLockedSpaceMessages({ sectionType: normType, sectionId, spaceTitle });
  const baseMessage = isChat ? copy.chatMessageFa : copy.membershipMessageFa;
  const buttonLabel = isChat ? copy.chatButtonFa : copy.membershipButtonFa;
  const status = gate?.status || "NOT_REGISTERED";

  if (status === "PENDING") {
    return {
      ok: false,
      status: 403,
      code: "BTMO_MEMBERSHIP_PENDING",
      gateStatus: "PENDING",
      buttonLabelFa: "پیگیری درخواست در BTMO",
      message: `${BTMO_STATUS_MESSAGES_FA.PENDING} (${copy.spaceTitleFa})`,
      lockedHintFa: baseMessage,
    };
  }
  if (status === "REJECTED") {
    const reason = cleanStr(gate?.rejectionReason, 400);
    return {
      ok: false,
      status: 403,
      code: "BTMO_MEMBERSHIP_REJECTED",
      gateStatus: "REJECTED",
      rejectionReason: reason,
      buttonLabelFa: "اصلاح یا ثبت مجدد در BTMO",
      message: reason
        ? `${BTMO_STATUS_MESSAGES_FA.REJECTED} دلیل: ${reason}`
        : BTMO_STATUS_MESSAGES_FA.REJECTED,
      lockedHintFa: baseMessage,
    };
  }
  if (status === "SUSPENDED") {
    const reason = cleanStr(gate?.deactivationReason, 400);
    return {
      ok: false,
      status: 403,
      code: "BTMO_MEMBERSHIP_SUSPENDED",
      gateStatus: "SUSPENDED",
      buttonLabelFa: "بررسی وضعیت در BTMO",
      message: reason || BTMO_STATUS_MESSAGES_FA.SUSPENDED,
      lockedHintFa: baseMessage,
    };
  }
  return {
    ok: false,
    status: 403,
    code: "BTMO_MEMBERSHIP_REQUIRED",
    gateStatus: "NOT_REGISTERED",
    buttonLabelFa: buttonLabel,
    message: baseMessage,
    lockedHintFa: baseMessage,
  };
}

export function evaluateSpaceBtmoAccess(
  state,
  user,
  sectionType,
  sectionId,
  { nowMs = Date.now(), spaceTitle = "", context = "MEMBERSHIP", isAdminActor = false } = {}
) {
  const normType = normalizeCommunitySectionType(sectionType);
  if (!isBtmoGatedCommunitySpace(normType)) {
    return {
      ok: true,
      required: false,
      isApproved: true,
      gate: null,
    };
  }
  if (isAdminActor) {
    return {
      ok: true,
      required: false,
      isApproved: true,
      adminBypass: true,
      gate: null,
    };
  }
  const userId = cleanStr(user?.userId, 120);
  if (!userId) {
    const copy = buildBtmoLockedSpaceMessages({ sectionType: normType, sectionId, spaceTitle });
    return {
      ok: false,
      required: true,
      isApproved: false,
      status: 403,
      code: "BTMO_MEMBERSHIP_REQUIRED",
      gateStatus: "NOT_REGISTERED",
      buttonLabelFa: context === "CHAT" ? copy.chatButtonFa : copy.membershipButtonFa,
      message: context === "CHAT" ? copy.chatMessageFa : copy.membershipMessageFa,
      gate: resolveUserBtmoMembershipGate(state, "", nowMs),
    };
  }
  const gate = resolveUserBtmoMembershipGate(state, userId, nowMs);
  if (gate.isApproved) {
    return {
      ok: true,
      required: true,
      isApproved: true,
      gate,
    };
  }
  const lockedErr = buildBtmoLockedSpaceError({
    sectionType: normType,
    sectionId,
    spaceTitle,
    gate,
    context,
  });
  return {
    ...lockedErr,
    required: true,
    isApproved: false,
    gate,
  };
}

export function hasMembersDirectoryPermission(admin) {
  if (!admin || typeof admin !== "object") return false;
  const role = cleanStr(admin.role, 60);
  if (role === "Owner" || role === "Admin") return true;
  const perms = Array.isArray(admin.permissions)
    ? admin.permissions.map((p) => String(p || "").trim().toUpperCase())
    : [];
  return (
    perms.includes("ALL") ||
    perms.includes("REQUESTS") ||
    perms.includes("USERS") ||
    perms.includes("PAGES") ||
    perms.includes("EVENTS") ||
    perms.includes("EVENTS_EDIT") ||
    perms.includes("BTMO_EXPERT") ||
    perms.includes("BTMO_REVIEW") ||
    perms.includes("BTMO_SUBSCRIPTION_ADMIN")
  );
}

function listAllUsers(state) {
  if (!state?.users) return [];
  if (Array.isArray(state.users)) {
    return state.users.filter((u) => u && !u.isDeleted && u.userId);
  }
  if (typeof state.users === "object") {
    return Object.values(state.users).filter((u) => u && !u.isDeleted && u.userId);
  }
  return [];
}

function collectNormalizedUserMemberships(state, nowMs = Date.now()) {
  const byKey = new Map();
  const statusRank = {
    ACTIVE: 5,
    APPROVED: 5,
    PENDING: 4,
    UNDER_REVIEW: 4,
    SUSPENDED: 3,
    EXPIRED: 2,
    REJECTED: 1,
    REVOKED: 1,
  };

  const upsert = (entry) => {
    if (!entry.userId || !entry.sectionId) return;
    if (entry.sectionType !== "CLUB" && entry.sectionType !== "HOUSE") return;
    const canonId = canonicalCommunitySpaceId(entry.sectionType, entry.sectionId);
    const key = `${entry.userId}|${entry.sectionType}|${canonId}`;
    const prev = byKey.get(key);
    const nextRank = statusRank[entry.status] || 0;
    const prevRank = prev ? statusRank[prev.status] || 0 : -1;
    const nextTs = Number(entry.updatedAtMs || entry.createdAtMs || 0);
    const prevTs = prev ? Number(prev.updatedAtMs || prev.createdAtMs || 0) : -1;
    if (!prev || nextTs > prevTs || (nextTs === prevTs && nextRank >= prevRank)) {
      byKey.set(key, { ...entry, sectionId: canonId });
    }
  };

  const sectionMemberships = Array.isArray(state.sectionMemberships) ? state.sectionMemberships : [];
  for (const sm of sectionMemberships) {
    if (!sm) continue;
    const st = normalizeCommunitySectionType(sm.sectionType);
    if (st !== "CLUB" && st !== "HOUSE") continue;
    const userId = cleanStr(sm.userId, 120);
    if (!userId) continue;
    const rawStatus = cleanStr(sm.status, 30).toUpperCase() || "PENDING";
    const endAtMs = Number(sm.endAtMs || sm.expiresAtEpochMs || 0);
    const effStatus = rawStatus === "ACTIVE" && endAtMs > 0 && nowMs >= endAtMs ? "EXPIRED" : rawStatus;
    const updatedAtMs = Number(
      Date.parse(sm.updatedAt || sm.approvedAt || sm.createdAt || "") || sm.updatedAtMs || sm.createdAtMs || 0
    );
    const createdAtMs = Number(Date.parse(sm.createdAt || "") || sm.createdAtMs || 0);
    upsert({
      recordId: cleanStr(sm.id, 120),
      source: "SECTION_MEMBERSHIP",
      userId,
      sectionType: st,
      sectionId: cleanStr(sm.sectionId, 128),
      sectionTitle: resolveCommunitySpaceTitle(st, sm.sectionId, sm.sectionTitle),
      status: effStatus === "APPROVED" ? "ACTIVE" : effStatus,
      createdAtMs,
      updatedAtMs,
      approvedAtMs: Number(Date.parse(sm.approvedAt || sm.startAt || "") || 0),
    });
  }

  const legacyMemberships = Array.isArray(state.portalConfig?.mok_space_memberships?.items)
    ? state.portalConfig.mok_space_memberships.items
    : [];
  for (const lm of legacyMemberships) {
    if (!lm) continue;
    const st = normalizeCommunitySectionType(lm.targetType);
    if (st !== "CLUB" && st !== "HOUSE") continue;
    const userId = cleanStr(lm.userId, 120);
    if (!userId) continue;
    const rawStatus = cleanStr(lm.status, 30).toUpperCase() || "PENDING";
    const expMs = Number(lm.expiresAtEpochMs || 0);
    const effStatus = (rawStatus === "ACTIVE" || rawStatus === "APPROVED") && expMs > 0 && nowMs >= expMs
      ? "EXPIRED"
      : rawStatus === "APPROVED"
        ? "ACTIVE"
        : rawStatus;
    const ts = Number(lm.updatedAtEpochMs || lm.createdAtEpochMs || Date.parse(lm.updatedAt || lm.createdAt || "") || 0);
    upsert({
      recordId: cleanStr(lm.id, 120),
      source: "LEGACY_SPACE_MEMBERSHIP",
      userId,
      sectionType: st,
      sectionId: cleanStr(lm.targetId, 128),
      sectionTitle: resolveCommunitySpaceTitle(st, lm.targetId, lm.targetTitle),
      status: effStatus,
      createdAtMs: Number(lm.createdAtEpochMs || ts),
      updatedAtMs: ts,
      approvedAtMs: Number(lm.approvedAtEpochMs || 0),
    });
  }

  return Array.from(byKey.values());
}

function summarizeUserProfile(state, userId, nowMs) {
  const userEntry = findMokUserEntry(state, userId);
  const user = userEntry?.user || null;
  const gate = resolveUserBtmoMembershipGate(state, userId, nowMs);
  const firstName = cleanStr(user?.firstName || gate.verifiedProfile.firstName, 80);
  const lastName = cleanStr(user?.lastName || gate.verifiedProfile.lastName, 80);
  const fullName = cleanStr(
    user?.fullName || `${firstName} ${lastName}`.trim() || gate.verifiedProfile.fullName || user?.publicUsername || userId,
    140
  );
  return {
    userId: cleanStr(userId, 120),
    fullName,
    firstName,
    lastName,
    phone: cleanStr(user?.phone || gate.verifiedProfile.phone, 30),
    city: cleanStr(user?.city || gate.verifiedProfile.city, 80),
    primaryInstrument: cleanStr(user?.primaryInstrument || gate.verifiedProfile.instrumentOrField, 120),
    publicUsername: cleanStr(user?.publicUsername, 80),
    btmoStatus: gate.status,
    btmoApproved: gate.isApproved,
    btmoMembershipId: gate.membershipId,
    btmoRole: gate.membershipRole,
    btmoApprovedAtMs: gate.approvedAtMs,
    btmoExpiresAtMs: gate.expiresAtMs,
    btmoRejectionReason: gate.rejectionReason,
    btmoDeactivationReason: gate.deactivationReason,
    btmoSyncStatus: gate.syncStatus,
    btmoLastSyncedAtMs: gate.lastSyncedAtMs,
  };
}

export function buildAdminMembersDirectory(state, { admin, nowMs = Date.now() } = {}) {
  if (!hasMembersDirectoryPermission(admin)) {
    return {
      ok: false,
      status: 403,
      code: "INSUFFICIENT_PERMISSION",
      message: "مجوز مشاهده فهرست اعضا و مشارکت‌کنندگان را ندارید.",
    };
  }
  ensureBtmoSyncAndPerformerState(state);

  const normalizedMemberships = collectNormalizedUserMemberships(state, nowMs);
  const summaryCache = new Map();
  const getSummary = (uid) => {
    if (!summaryCache.has(uid)) {
      summaryCache.set(uid, summarizeUserProfile(state, uid, nowMs));
    }
    return summaryCache.get(uid);
  };

  // A) Clubs (6 canonical clubs, separated)
  const clubs = CANONICAL_CLUBS.map((club) => {
    const members = normalizedMemberships
      .filter((m) => m.sectionType === "CLUB" && m.sectionId === club.id)
      .map((m) => {
        const u = getSummary(m.userId);
        return {
          recordId: m.recordId,
          userId: m.userId,
          fullName: u.fullName,
          phone: u.phone,
          city: u.city,
          primaryInstrument: u.primaryInstrument,
          membershipStatus: m.status,
          btmoStatus: u.btmoStatus,
          btmoApproved: u.btmoApproved,
          joinedAtMs: m.approvedAtMs || m.createdAtMs,
        };
      })
      .sort((a, b) => Number(b.joinedAtMs || 0) - Number(a.joinedAtMs || 0));
    return {
      id: club.id,
      titleFa: club.titleFa,
      genreKey: club.genreKey,
      totalMembers: members.length,
      activeMembers: members.filter((m) => m.membershipStatus === "ACTIVE" && m.btmoApproved).length,
      members,
    };
  });

  // B) Music Houses (9 canonical houses, separated)
  const houses = CANONICAL_MUSIC_HOUSES.map((house) => {
    const members = normalizedMemberships
      .filter((m) => m.sectionType === "HOUSE" && m.sectionId === house.id)
      .map((m) => {
        const u = getSummary(m.userId);
        return {
          recordId: m.recordId,
          userId: m.userId,
          fullName: u.fullName,
          phone: u.phone,
          city: u.city,
          primaryInstrument: u.primaryInstrument,
          membershipStatus: m.status,
          btmoStatus: u.btmoStatus,
          btmoApproved: u.btmoApproved,
          joinedAtMs: m.approvedAtMs || m.createdAtMs,
        };
      })
      .sort((a, b) => Number(b.joinedAtMs || 0) - Number(a.joinedAtMs || 0));
    return {
      id: house.id,
      titleFa: house.titleFa,
      instrument: house.instrument,
      totalMembers: members.length,
      activeMembers: members.filter((m) => m.membershipStatus === "ACTIVE" && m.btmoApproved).length,
      members,
    };
  });

  // C) Event Performer Applications (kept distinct from club/house memberships)
  const allPerformerApps = Array.isArray(state.eventPerformerApplications) ? state.eventPerformerApplications : [];
  const mapPerfApp = (app) => {
    const u = getSummary(app.userId);
    return {
      id: app.id,
      userId: app.userId,
      fullName: u.fullName || app.applicantSnapshot?.fullName || "",
      phone: u.phone || app.applicantSnapshot?.phone || "",
      eventKey: app.eventKey,
      eventTitleFa: app.eventTitleFa,
      status: app.status,
      statusLabelFa: app.statusLabelFa || app.status,
      performanceTitle: app.formData?.performanceTitle || "",
      instrumentOrSkill: app.formData?.instrumentOrSkill || u.primaryInstrument || "",
      btmoStatus: u.btmoStatus,
      createdAtMs: Number(app.createdAtMs || 0),
    };
  };
  const events = {
    noWinnerContest: allPerformerApps
      .filter((a) => a && a.eventKey === "NO_WINNER_CONTEST")
      .map(mapPerfApp),
    panjereh: allPerformerApps
      .filter((a) => a && a.eventKey === "PANJEREH")
      .map(mapPerfApp),
  };

  // D) BTMO Members grouped by canonical status
  const candidateUserIds = new Set();
  for (const u of listAllUsers(state)) candidateUserIds.add(u.userId);
  for (const r of state.btmoNetwork.requests || []) {
    if (r?.userId) candidateUserIds.add(r.userId);
  }
  for (const s of state.btmoNetwork.subscriptions || []) {
    if (s?.userId) candidateUserIds.add(s.userId);
  }
  for (const i of state.btmoNetwork.individuals || []) {
    if (i?.userId && !i.deleted) candidateUserIds.add(i.userId);
  }

  const btmoMembers = {
    approved: [],
    pending: [],
    rejected: [],
    suspended: [],
  };
  for (const uid of candidateUserIds) {
    const s = getSummary(uid);
    const clubCount = normalizedMemberships.filter((m) => m.userId === uid && m.sectionType === "CLUB").length;
    const houseCount = normalizedMemberships.filter((m) => m.userId === uid && m.sectionType === "HOUSE").length;
    const eventAppCount = allPerformerApps.filter((a) => a && a.userId === uid).length;
    const row = {
      ...s,
      joinedClubsCount: clubCount,
      joinedHousesCount: houseCount,
      performerApplicationsCount: eventAppCount,
    };
    if (s.btmoStatus === "APPROVED") btmoMembers.approved.push(row);
    else if (s.btmoStatus === "PENDING") btmoMembers.pending.push(row);
    else if (s.btmoStatus === "REJECTED") btmoMembers.rejected.push(row);
    else if (s.btmoStatus === "SUSPENDED") btmoMembers.suspended.push(row);
  }

  return {
    ok: true,
    status: 200,
    data: {
      clubs,
      houses,
      events,
      btmoMembers,
      summary: {
        totalClubs: clubs.length,
        totalClubMemberships: clubs.reduce((acc, c) => acc + c.totalMembers, 0),
        totalHouses: houses.length,
        totalHouseMemberships: houses.reduce((acc, h) => acc + h.totalMembers, 0),
        noWinnerContestApps: events.noWinnerContest.length,
        panjerehApps: events.panjereh.length,
        btmoApproved: btmoMembers.approved.length,
        btmoPending: btmoMembers.pending.length,
        btmoRejected: btmoMembers.rejected.length,
        btmoSuspended: btmoMembers.suspended.length,
      },
      serverNowMs: nowMs,
    },
  };
}

export function buildAdminMemberDossier(state, { admin, userId, nowMs = Date.now() } = {}) {
  if (!hasMembersDirectoryPermission(admin)) {
    return {
      ok: false,
      status: 403,
      code: "INSUFFICIENT_PERMISSION",
      message: "مجوز مشاهده پرونده کامل عضو را ندارید.",
    };
  }
  const cleanUserId = cleanStr(userId, 120);
  if (!cleanUserId) {
    return { ok: false, status: 400, code: "USER_ID_REQUIRED", message: "شناسه کاربر الزامی است." };
  }
  ensureBtmoSyncAndPerformerState(state);
  const userEntry = findMokUserEntry(state, cleanUserId);
  const gate = resolveUserBtmoMembershipGate(state, cleanUserId, nowMs);
  if (!userEntry && gate.status === "NOT_REGISTERED") {
    return { ok: false, status: 404, code: "NOT_FOUND", message: "کاربر مورد نظر یافت نشد." };
  }

  const profile = summarizeUserProfile(state, cleanUserId, nowMs);
  const allMemberships = collectNormalizedUserMemberships(state, nowMs).filter((m) => m.userId === cleanUserId);
  const joinedClubs = allMemberships.filter((m) => m.sectionType === "CLUB");
  const joinedHouses = allMemberships.filter((m) => m.sectionType === "HOUSE");
  const performerApplications = (state.eventPerformerApplications || [])
    .filter((a) => a && a.userId === cleanUserId)
    .map((a) => ({
      id: a.id,
      eventKey: a.eventKey,
      eventTitleFa: a.eventTitleFa,
      status: a.status,
      statusLabelFa: a.statusLabelFa || a.status,
      performanceTitle: a.formData?.performanceTitle || "",
      instrumentOrSkill: a.formData?.instrumentOrSkill || "",
      reviewerNotes: a.reviewerNotes || "",
      rejectionReason: a.rejectionReason || "",
      createdAtMs: Number(a.createdAtMs || 0),
      reviewedAtMs: Number(a.reviewedAtMs || 0),
    }));

  const syncHistory = (state.btmoNetwork.syncLogs || [])
    .filter((l) => l && l.userId === cleanUserId)
    .slice(0, 25)
    .map((l) => ({
      id: l.id,
      operation: l.operation,
      status: l.status,
      membershipStatus: l.membershipStatus,
      errorMessage: l.errorMessage || "",
      timestampMs: Number(l.createdAtMs || 0),
    }));

  const sectionAudit = (state.sectionMembershipAuditLogs || [])
    .filter((a) => a && a.userId === cleanUserId)
    .slice(-25)
    .reverse()
    .map((a) => ({
      id: a.id || `sm_aud_${a.timestampMs || ""}`,
      action: a.action || "MEMBERSHIP_CHANGE",
      sectionType: a.sectionType || "",
      sectionId: a.sectionId || "",
      previousStatus: a.previousStatus || "",
      newStatus: a.newStatus || "",
      actor: a.actorUsername || "",
      note: a.note || "",
      timestampMs: Number(Date.parse(a.createdAt || "") || a.timestampMs || 0),
    }));

  const btmoAudit = (state.btmoNetwork.auditLogs || [])
    .filter((a) => a && (a.actorUsername === cleanUserId || String(a.reason || "").includes(cleanUserId)))
    .slice(0, 25)
    .map((a) => ({
      id: a.id,
      action: a.action || "BTMO_EVENT",
      previousStatus: a.previousStatus || "",
      newStatus: a.newStatus || "",
      actor: a.actorUsername || "",
      note: a.reason || "",
      timestampMs: Number(a.timestampMs || 0),
    }));

  return {
    ok: true,
    status: 200,
    data: {
      profile: {
        userId: profile.userId,
        fullName: profile.fullName,
        firstName: profile.firstName,
        lastName: profile.lastName,
        phone: profile.phone,
        city: profile.city,
        primaryInstrument: profile.primaryInstrument,
        publicUsername: profile.publicUsername,
      },
      btmoMembership: {
        status: gate.status,
        isApproved: gate.isApproved,
        membershipId: gate.membershipId,
        applicationId: gate.applicationId,
        trackType: gate.trackType,
        membershipRole: gate.membershipRole,
        approvedAtMs: gate.approvedAtMs,
        expiresAtMs: gate.expiresAtMs,
        rejectionReason: gate.rejectionReason,
        deactivationReason: gate.deactivationReason,
        syncStatus: gate.syncStatus,
        lastSyncedAtMs: gate.lastSyncedAtMs,
      },
      joinedClubs,
      joinedHouses,
      performerApplications,
      auditHistory: {
        syncHistory,
        sectionAudit,
        btmoAudit,
      },
      serverNowMs: nowMs,
    },
  };
}
