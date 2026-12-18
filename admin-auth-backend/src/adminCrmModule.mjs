import {
  canAdminManageSection,
  canAdminViewApplicantPii,
  EXPIRING_SOON_WINDOW_MS,
  maskPhoneNumber,
  normalizeSectionType,
  parseValidityEpochMs,
} from "./sectionMembershipModule.mjs";

const DAY_MS = 24 * 60 * 60 * 1000;
const INACTIVE_THRESHOLD_DAYS = 30;

export const CRM_MEMBERSHIP_STATUSES = [
  "ACTIVE",
  "EXPIRED",
  "INACTIVE",
  "PENDING",
  "SUSPENDED",
  "REJECTED",
  "REVOKED",
  "NONE",
];


export const TICKET_STATUSES = [
  "NEW",
  "OPEN",
  "PENDING",
  "IN_PROGRESS",
  "ANSWERED",
  "CLOSED",
];

export const TICKET_PRIORITIES = ["LOW", "NORMAL", "HIGH", "URGENT"];

export function normalizeIranPhone(raw) {
  const digits = String(raw || "")
    .replace(/[۰-۹]/g, (d) => String(d.charCodeAt(0) - 0x06f0))
    .replace(/[٠-٩]/g, (d) => String(d.charCodeAt(0) - 0x0660))
    .replace(/\D/g, "");
  if (digits.startsWith("98") && digits.length === 12) return `0${digits.slice(2)}`;
  if (digits.startsWith("0") && digits.length === 11) return digits;
  if (digits.length === 10 && digits.startsWith("9")) return `0${digits}`;
  return digits || String(raw || "").trim();
}

export function normalizeMembershipStatus(rawStatus) {
  const s = String(rawStatus || "").trim().toUpperCase();
  if (!s) return "PENDING";
  if (s === "APPROVED" || s === "ACTIVE") return "ACTIVE";
  if (s === "PENDING_APPROVAL" || s === "UNDER_REVIEW" || s === "REVIEWING" || s === "NEW" || s === "PENDING") {
    return "PENDING";
  }
  if (s === "SUSPENDED") return "SUSPENDED";
  if (s === "REJECTED") return "REJECTED";
  if (s === "REVOKED" || s === "CANCELLED") return "REVOKED";
  if (s === "EXPIRED") return "EXPIRED";
  if (s === "INACTIVE") return "INACTIVE";
  return s;
}

export function normalizeTicketStatus(rawStatus) {
  const s = String(rawStatus || "").trim().toUpperCase();
  if (!s || s === "OPEN" || s === "NEW") return "OPEN";
  if (s === "PENDING" || s === "WAITING") return "PENDING";
  if (s === "IN_PROGRESS" || s === "INPROGRESS" || s === "REVIEWING") return "IN_PROGRESS";
  if (s === "ANSWERED" || s === "REPLIED") return "ANSWERED";
  if (s === "CLOSED" || s === "RESOLVED") return "CLOSED";
  return s;
}

export function ticketStatusBucket(rawStatus) {
  const s = String(rawStatus || "").trim().toUpperCase();
  if (!s || s === "OPEN" || s === "NEW") return "NEW";
  if (s === "PENDING" || s === "WAITING") return "PENDING";
  if (s === "IN_PROGRESS" || s === "INPROGRESS" || s === "REVIEWING") return "IN_PROGRESS";
  if (s === "ANSWERED" || s === "REPLIED") return "ANSWERED";
  if (s === "CLOSED" || s === "RESOLVED") return "CLOSED";
  return s;
}

export function sectionTypeLabelFa(sectionType) {
  switch (normalizeSectionType(sectionType) || String(sectionType || "").toUpperCase()) {
    case "ORGANIZATION":
      return "تشکل‌ها";
    case "HOUSE":
      return "خانه‌ها";
    case "CLUB":
      return "کلوب‌ها / باشگاه‌ها";
    case "HALL":
      return "تالارها";
    case "SMART_MEMBERSHIP":
      return "عضویت هوشمند";
    default:
      return "سایر بخش‌ها";
  }
}

export function hasAdminPermission(auth, perm) {
  if (!auth || !auth.ok || auth.audience !== "admin" || !auth.admin) return false;
  if (auth.admin.role === "Owner") return true;
  const perms = Array.isArray(auth.admin.permissions) ? auth.admin.permissions : [];
  if (perms.includes("ALL")) return true;
  if (Array.isArray(perm)) {
    return perm.some((p) => perms.includes(p));
  }
  return perms.includes(perm);
}

export function canAdminViewCrmMembers(auth) {
  if (!auth || !auth.ok || auth.audience !== "admin" || !auth.admin || auth.admin.isRevoked) return false;
  if (auth.admin.role === "Owner") return true;
  if (auth.admin.role === "Org Manager") return true;
  return hasAdminPermission(auth, ["USERS", "REQUESTS", "PAGES"]);
}

export function canAdminMutateUserAccount(auth) {
  if (!auth || !auth.ok || auth.audience !== "admin" || !auth.admin || auth.admin.isRevoked) return false;
  return auth.admin.role === "Owner" || hasAdminPermission(auth, "USERS");
}

export function canAdminManageTargetMembership(auth, sectionType, sectionId) {
  if (!auth || !auth.ok || auth.audience !== "admin" || !auth.admin || auth.admin.isRevoked) return false;
  if (auth.admin.role === "Owner") return true;
  if (auth.admin.role === "Org Manager") {
    return canAdminManageSection(auth, sectionType, sectionId);
  }
  return hasAdminPermission(auth, ["USERS", "REQUESTS", "PAGES"]);
}

export function canAdminManageTickets(auth) {
  if (!auth || !auth.ok || auth.audience !== "admin" || !auth.admin || auth.admin.isRevoked) return false;
  if (auth.admin.role === "Owner") return true;
  return hasAdminPermission(auth, ["REQUESTS", "USERS"]);
}

export function canAdminManageTargetedNotifications(auth) {
  if (!auth || !auth.ok || auth.audience !== "admin" || !auth.admin || auth.admin.isRevoked) return false;
  if (auth.admin.role === "Owner") return true;
  return hasAdminPermission(auth, ["PAGES", "USERS", "REQUESTS"]);
}

function parseTimestampMs(val) {
  if (!val) return 0;
  if (typeof val === "number" && Number.isFinite(val)) return val;
  const parsed = Date.parse(String(val));
  return Number.isNaN(parsed) ? 0 : parsed;
}

function maskNationalId(raw) {
  const s = String(raw || "").trim();
  if (!s) return "";
  if (s.length <= 4) return "****";
  return `${"*".repeat(Math.max(4, s.length - 4))}${s.slice(-4)}`;
}

function resolveSectionTitleLookup(state) {
  const cms = state.cmsItems || {};
  const map = new Map();
  for (const org of cms.organizations || []) {
    if (org?.id) map.set(`ORGANIZATION:${org.id}`, org.name || org.shortTitle || org.id);
    if (org?.id) map.set(`ORG:${org.id}`, org.name || org.shortTitle || org.id);
  }
  for (const house of cms.houses || []) {
    if (house?.id) map.set(`HOUSE:${house.id}`, house.name || house.instrument || house.id);
  }
  for (const club of cms.clubs || []) {
    if (club?.id) map.set(`CLUB:${club.id}`, club.title || club.name || club.id);
  }
  for (const venue of cms.venues || []) {
    if (venue?.id) {
      const vt = String(venue.venueType || "").toUpperCase();
      if (vt === "CLUB") {
        map.set(`CLUB:${venue.id}`, venue.name || venue.id);
        map.set(`CLUB:${String(venue.id).replace(/^venue_/, "")}`, venue.name || venue.id);
      } else if (vt === "HALL") {
        map.set(`HALL:${venue.id}`, venue.name || venue.id);
      }
    }
  }
  for (const hall of state.portalConfig?.mok_managed_halls?.items || []) {
    if (hall?.id) map.set(`HALL:${hall.id}`, hall.title || hall.name || hall.id);
  }
  return map;
}

function resolveSpaceMembershipStatus(item, nowMs = Date.now()) {
  const raw = String(item?.status || "").trim().toUpperCase();
  const expiresMs = Number(item?.expiresAtEpochMs || item?.endAtMs || parseValidityEpochMs(item?.endAt || "")) || 0;
  if (raw === "SUSPENDED") {
    return "SUSPENDED";
  }
  if (raw === "REVOKED" || raw === "CANCELLED") {
    return "REVOKED";
  }
  if (raw === "EXPIRED") {
    return "EXPIRED";
  }
  if (raw === "REJECTED") {
    return "REJECTED";
  }
  if (raw === "PENDING" || raw === "PENDING_APPROVAL" || raw === "PENDING_PAYMENT") {
    return "PENDING";
  }
  if (raw === "ACTIVE" || raw === "APPROVED") {
    if (expiresMs > 0 && nowMs >= expiresMs) {
      return "EXPIRED";
    }
    return "ACTIVE";
  }
  return normalizeMembershipStatus(raw || "PENDING");
}

function formatCrmRoleLabel(role, isPrimaryOwner = false) {
  if (isPrimaryOwner) return "مالک اصلی سیستم";
  switch (String(role || "USER").trim()) {
    case "Owner":
      return "مالک";
    case "Admin":
      return "مدیر ارشد";
    case "Org Manager":
      return "مدیر بخش";
    case "Content Manager":
      return "مدیر محتوا";
    default:
      return "کاربر عادی";
  }
}

export function buildUnifiedCrmMembers(state, nowMs = Date.now(), auth = null, options = {}) {
  const includeStandaloneAdmins = Boolean(options?.includeStandaloneAdmins);
  const titleMap = resolveSectionTitleLookup(state);
  const usersById = new Map();
  const usersByPhone = new Map();
  const rawUsers = Object.values(state.users || {});

  for (const u of rawUsers) {
    if (!u || !u.userId || u.isDeleted) continue;
    const normPhone = normalizeIranPhone(u.phone);
    usersById.set(u.userId, u);
    if (normPhone && !usersByPhone.has(normPhone)) usersByPhone.set(normPhone, u);
  }

  // Index admins (never creating new roles; strictly using existing RBAC roles)
  const adminsList = Object.values(state.admins || {}).filter((a) => a && !a.isDeleted);
  const adminByUserId = new Map();
  const adminByPhone = new Map();
  const adminByUsername = new Map();
  for (const a of adminsList) {
    const uname = String(a.username || "").trim().toLowerCase();
    if (uname) adminByUsername.set(uname, a);
    if (a.linkedUserId) adminByUserId.set(String(a.linkedUserId), a);
    const aPhone = normalizeIranPhone(a.phone);
    if (aPhone && aPhone.length >= 7 && !adminByPhone.has(aPhone)) adminByPhone.set(aPhone, a);
  }

  const membersByUserId = new Map();
  const matchedAdminUsernames = new Set();

  for (const u of rawUsers) {
    if (!u || !u.userId || u.isDeleted) continue;
    const normPhone = normalizeIranPhone(u.phone);
    const createdAt = u.createdAt || "";
    const lastActiveAt = u.lastActiveAt || u.updatedAt || u.createdAt || "";
    const lastActiveMs = parseTimestampMs(lastActiveAt);
    const daysSinceActive = lastActiveMs > 0 ? Math.max(0, Math.floor((nowMs - lastActiveMs) / DAY_MS)) : 999;
    const accountActivityStatus = u.isRevoked
      ? "SUSPENDED"
      : daysSinceActive <= INACTIVE_THRESHOLD_DAYS
        ? "ACTIVE"
        : "INACTIVE";

    const orgTitle = u.organizationId
      ? titleMap.get(`ORGANIZATION:${u.organizationId}`) || u.assignedOrgTitle || u.organizationId
      : (u.assignedOrgTitle || "");

    const resolvedNid = String(u.nationalId || u.profileMeta?.nationalId || u.profileMeta?.national_id || "").trim();
    const linkedAdmin =
      adminByUserId.get(u.userId) ||
      (normPhone && adminByPhone.get(normPhone)) ||
      (u.username && adminByUsername.get(String(u.username).trim().toLowerCase())) ||
      null;
    if (linkedAdmin?.username) {
      matchedAdminUsernames.add(String(linkedAdmin.username).trim().toLowerCase());
    }

    const effectiveRole = linkedAdmin?.role || u.role || "USER";
    const isAdminAccount = Boolean(linkedAdmin) || ["Owner", "Admin", "Org Manager", "Content Manager"].includes(effectiveRole);
    const adminUnameLower = String(linkedAdmin?.username || "").toLowerCase();
    const isPrimaryOwner = Boolean(u.isPrimaryOwner) ||
      adminUnameLower === "admin" ||
      linkedAdmin?.id === "owner_primary_admin" ||
      (u.phone === "09182297475" && effectiveRole === "Owner");

    const showFullPii = !auth || canAdminViewApplicantPii(auth);
    const displayPhone = showFullPii ? (u.phone || normPhone) : maskPhoneNumber(u.phone || normPhone);

    membersByUserId.set(u.userId, {
      userId: u.userId,
      username: linkedAdmin?.username || u.publicUsername || u.username || "",
      publicUsername: u.publicUsername || linkedAdmin?.publicUsername || "",
      firstName: u.firstName || "",
      lastName: u.lastName || "",
      fullName: u.fullName || `${u.firstName || ""} ${u.lastName || ""}`.trim() || displayPhone || u.userId,
      phone: displayPhone,
      normalizedPhone: showFullPii ? normPhone : "",
      phoneVerified: Boolean(u.phoneVerified),
      hasNationalId: Boolean(resolvedNid),
      nationalIdMasked: maskNationalId(resolvedNid),
      role: effectiveRole,
      roleLabel: formatCrmRoleLabel(effectiveRole, isPrimaryOwner),
      isAdminAccount,
      isPrimaryOwner,
      adminUsername: linkedAdmin?.username || (isAdminAccount ? (u.username || u.phone || "") : ""),
      adminPermissions: Array.isArray(linkedAdmin?.permissions)
        ? linkedAdmin.permissions
        : Array.isArray(u.permissions)
          ? u.permissions
          : [],
      linkedAdminId: linkedAdmin?.id || "",
      position: u.position || (linkedAdmin?.position || "PUBLIC"),
      angelsStatus: u.angelsStatus || "NONE",
      organizationId: u.organizationId || linkedAdmin?.managedOrganizationId || "",
      managedOrganizationId: u.managedOrganizationId || linkedAdmin?.managedOrganizationId || "",
      organizationTitle: orgTitle,
      primaryInstrument: u.primaryInstrument || linkedAdmin?.primaryInstrument || "",
      ageGroup: u.ageGroup || "",
      goalSummary: u.goalSummary || "",
      avatarUrl: u.avatarUrl || linkedAdmin?.avatarUrl || u.profileMeta?.avatarUrl || "",
      isRevoked: Boolean(u.isRevoked),
      createdAt,
      createdAtMs: parseTimestampMs(createdAt),
      lastActiveAt,
      lastActiveAtMs: lastActiveMs,
      daysSinceActive,
      accountActivityStatus,
      memberships: [],
      ticketsCount: 0,
      openTicketsCount: 0,
    });
  }

  // Include standalone RBAC admin accounts not already linked to a user row (strictly deduplicated)
  const isOrgManagerCaller = auth?.admin?.role === "Org Manager";
  if (includeStandaloneAdmins && !isOrgManagerCaller) {
    for (const a of adminsList) {
      const uname = String(a.username || "").trim();
      if (!uname || matchedAdminUsernames.has(uname.toLowerCase())) continue;
      const adminRowId = a.id || `admin:${uname}`;
      const normPhone = normalizeIranPhone(a.phone);
      const showFullPii = !auth || canAdminViewApplicantPii(auth);
      const displayPhone = a.phone ? (showFullPii ? (a.phone || normPhone) : maskPhoneNumber(a.phone || normPhone)) : "";
      const createdAt = a.createdAt || "";
      const lastActiveAt = a.updatedAt || a.createdAt || "";
      const lastActiveMs = parseTimestampMs(lastActiveAt);
      const daysSinceActive = lastActiveMs > 0 ? Math.max(0, Math.floor((nowMs - lastActiveMs) / DAY_MS)) : 0;
      const isPrimaryOwner = uname.toLowerCase() === "admin" || a.id === "owner_primary_admin" || Boolean(a.isPrimaryOwner);
      const acctStatusRaw = String(a.accountStatus || (a.isRevoked ? "INACTIVE" : "ACTIVE")).toUpperCase();
      const accountActivityStatus = a.isRevoked ? "SUSPENDED" : acctStatusRaw === "SUSPENDED" ? "SUSPENDED" : "ACTIVE";
      const orgTitle = a.managedOrganizationId
        ? (titleMap.get(`ORGANIZATION:${a.managedOrganizationId}`) || a.managedOrganizationId)
        : "";
      membersByUserId.set(`admin:${uname}`, {
        userId: `admin:${uname}`,
        username: uname,
        publicUsername: a.publicUsername || uname,
        firstName: a.firstName || "",
        lastName: a.lastName || "",
        fullName: a.displayTitle || `${a.firstName || ""} ${a.lastName || ""}`.trim() || uname,
        phone: displayPhone,
        normalizedPhone: showFullPii ? normPhone : "",
        phoneVerified: Boolean(normPhone),
        hasNationalId: Boolean(a.nationalCode),
        nationalIdMasked: maskNationalId(a.nationalCode || ""),
        role: a.role || "Admin",
        roleLabel: formatCrmRoleLabel(a.role || "Admin", isPrimaryOwner),
        isAdminAccount: true,
        isPrimaryOwner,
        adminUsername: uname,
        adminPermissions: Array.isArray(a.permissions) ? a.permissions : [],
        linkedAdminId: adminRowId,
        position: a.position || "SPECIALIZED",
        angelsStatus: a.angelsStatus || "APPROVED",
        organizationId: a.managedOrganizationId || "",
        managedOrganizationId: a.managedOrganizationId || "",
        organizationTitle: orgTitle,
        primaryInstrument: a.primaryInstrument || "",
        ageGroup: a.ageGroup || "",
        goalSummary: a.goalSummary || "",
        avatarUrl: a.avatarUrl || a.profileMeta?.avatarUrl || "",
        isRevoked: Boolean(a.isRevoked),
        createdAt,
        createdAtMs: parseTimestampMs(createdAt),
        lastActiveAt,
        lastActiveAtMs: lastActiveMs,
        daysSinceActive,
        accountActivityStatus,
        memberships: [],
        ticketsCount: 0,
        openTicketsCount: 0,
      });
    }
  }

  const attachToUser = (userId, phone) => {
    const cleanUid = String(userId || "").trim();
    if (cleanUid && membersByUserId.has(cleanUid)) return membersByUserId.get(cleanUid);
    const cleanPhone = normalizeIranPhone(phone);
    if (cleanPhone && usersByPhone.has(cleanPhone)) {
      return membersByUserId.get(usersByPhone.get(cleanPhone).userId);
    }
    return null;
  };

  // 1. Section memberships (4 sections: ORGANIZATION, HOUSE, CLUB, HALL)
  for (const sm of state.sectionMemberships || []) {
    const m = attachToUser(sm.userId, sm.userPhone);
    if (!m) continue;
    const sType = normalizeSectionType(sm.sectionType) || String(sm.sectionType || "").toUpperCase();
    const sId = String(sm.sectionId || "").trim();
    const sTitle = String(sm.sectionTitle || "").trim() || titleMap.get(`${sType}:${sId}`) || sId;
    const startAtMs = Number(sm.startAtMs || parseValidityEpochMs(sm.startAt || "")) || 0;
    const endAtMs = Number(sm.endAtMs || sm.expiresAtEpochMs || parseValidityEpochMs(sm.endAt || "")) || 0;
    const baseSt = normalizeMembershipStatus(sm.status);
    const effSt = baseSt === "ACTIVE" && endAtMs > 0 && nowMs >= endAtMs ? "EXPIRED" : baseSt;
    const daysRemaining = endAtMs > 0 ? Math.max(0, Math.ceil((endAtMs - nowMs) / DAY_MS)) : -1;
    const isExpiringSoon = effSt === "ACTIVE" && endAtMs > nowMs && (endAtMs - nowMs) <= EXPIRING_SOON_WINDOW_MS;
    m.memberships.push({
      id: sm.id,
      source: "SECTION",
      sectionType: sType,
      categoryLabel: sectionTypeLabelFa(sType),
      sectionId: sId,
      sectionTitle: sTitle,
      trackKey: sm.trackKey || "",
      subUnit: sm.subUnit || "",
      status: effSt,
      rawStatus: String(sm.status || "PENDING").toUpperCase(),
      createdAt: sm.requestedAt || sm.createdAt || "",
      reviewedAt: sm.reviewedAt || "",
      approvedAt: sm.approvedAt || sm.startAt || "",
      approvedBy: sm.approvedBy || sm.reviewedBy || "",
      adminNote: sm.adminNote || "",
      requestNote: sm.requestNote || "",
      rejectionReason: sm.rejectionReason || "",
      cancellationReason: sm.cancellationReason || "",
      reviewedBy: sm.reviewedBy || "",
      allowResubmit: Boolean(sm.allowResubmit),
      startAt: sm.startAt || (startAtMs > 0 ? new Date(startAtMs).toISOString() : ""),
      startAtMs,
      endAt: sm.endAt || (endAtMs > 0 ? new Date(endAtMs).toISOString() : ""),
      endAtMs,
      daysRemaining,
      isExpiringSoon,
      renewalCount: Number(sm.renewalCount || 0),
      renewalHistory: Array.isArray(sm.renewalHistory) ? sm.renewalHistory : [],
    });
  }

  // 2. Legacy org memberships (only add if not already represented by a matching SECTION ORGANIZATION entry)
  for (const om of state.orgMemberships || []) {
    const m = attachToUser(om.userId, om.userPhone);
    if (!m) continue;
    const sId = String(om.organizationId || "").trim();
    const existsInSection = m.memberships.some(
      (x) => x.source === "SECTION" && x.sectionType === "ORGANIZATION" && x.sectionId === sId
    );
    if (existsInSection) continue;
    const sTitle = titleMap.get(`ORGANIZATION:${sId}`) || sId;
    const startAtMs = Number(om.startAtMs || parseValidityEpochMs(om.startAt || "")) || 0;
    const endAtMs = Number(om.endAtMs || parseValidityEpochMs(om.endAt || "")) || 0;
    const baseSt = normalizeMembershipStatus(om.status);
    const effSt = baseSt === "ACTIVE" && endAtMs > 0 && nowMs >= endAtMs ? "EXPIRED" : baseSt;
    const daysRemaining = endAtMs > 0 ? Math.max(0, Math.ceil((endAtMs - nowMs) / DAY_MS)) : -1;
    const isExpiringSoon = effSt === "ACTIVE" && endAtMs > nowMs && (endAtMs - nowMs) <= EXPIRING_SOON_WINDOW_MS;
    m.memberships.push({
      id: om.id,
      source: "ORG",
      sectionType: "ORGANIZATION",
      categoryLabel: "تشکل‌ها",
      sectionId: sId,
      sectionTitle: sTitle,
      trackKey: om.trackKey || "PUBLIC",
      subUnit: om.subUnit || "",
      status: effSt,
      rawStatus: String(om.status || "PENDING").toUpperCase(),
      createdAt: om.createdAt || "",
      reviewedAt: om.reviewedAt || "",
      approvedAt: om.approvedAt || om.startAt || "",
      approvedBy: om.approvedBy || om.reviewedByAdminId || "",
      adminNote: om.reviewNotes || "",
      requestNote: om.requestNote || "",
      rejectionReason: om.rejectionReason || "",
      cancellationReason: om.cancellationReason || "",
      reviewedBy: om.reviewedByAdminId || "",
      allowResubmit: false,
      startAt: om.startAt || (startAtMs > 0 ? new Date(startAtMs).toISOString() : ""),
      startAtMs,
      endAt: om.endAt || (endAtMs > 0 ? new Date(endAtMs).toISOString() : ""),
      endAtMs,
      daysRemaining,
      isExpiringSoon,
      renewalCount: Number(om.renewalCount || 0),
      renewalHistory: Array.isArray(om.renewalHistory) ? om.renewalHistory : [],
    });
  }

  // 3. Space memberships (HOUSE, CLUB)
  const spaceItems = Array.isArray(state.portalConfig?.mok_space_memberships?.items)
    ? state.portalConfig.mok_space_memberships.items
    : [];
  for (const sp of spaceItems) {
    const m = attachToUser(sp.userId, sp.phone);
    if (!m) continue;
    const sType = String(sp.targetType || "HOUSE").trim().toUpperCase();
    const sId = String(sp.targetId || "").trim();
    const sTitle = String(sp.targetTitle || "").trim() || titleMap.get(`${sType}:${sId}`) || sId;
    const resolvedStatus = resolveSpaceMembershipStatus(sp, nowMs);
    const startedMs = Number(sp.startedAtEpochMs || 0);
    const expiresMs = Number(sp.expiresAtEpochMs || 0);
    const createdIso = sp.createdAtText || (startedMs > 0 ? new Date(startedMs).toISOString() : "");
    const daysRemaining = expiresMs > 0 ? Math.max(0, Math.ceil((expiresMs - nowMs) / DAY_MS)) : -1;
    const isExpiringSoon = resolvedStatus === "ACTIVE" && expiresMs > nowMs && (expiresMs - nowMs) <= EXPIRING_SOON_WINDOW_MS;

    const existingSection = m.memberships.find(
      (x) => x.sectionType === sType && (x.sectionId === sId || x.sectionId === `venue_${sId}` || sId === `venue_${x.sectionId}`)
    );
    if (existingSection && resolvedStatus === "ACTIVE" && existingSection.status !== "ACTIVE") {
      existingSection.status = "ACTIVE";
      existingSection.rawStatus = String(sp.status || "ACTIVE").toUpperCase();
    } else if (!existingSection) {
      m.memberships.push({
        id: sp.id,
        source: "SPACE_MEMBERSHIP",
        sectionType: sType,
        categoryLabel: sectionTypeLabelFa(sType),
        sectionId: sId,
        sectionTitle: sTitle,
        trackKey: "MEMBERSHIP",
        subUnit: "",
        status: resolvedStatus,
        rawStatus: String(sp.status || "PENDING_APPROVAL").toUpperCase(),
        createdAt: createdIso,
        reviewedAt: sp.reviewedAt || "",
        approvedAt: startedMs > 0 ? new Date(startedMs).toISOString() : "",
        approvedBy: sp.updatedBy || "",
        adminNote: sp.adminNote || "",
        requestNote: sp.notes || "",
        rejectionReason: sp.rejectionReason || "",
        cancellationReason: sp.cancellationReason || "",
        reviewedBy: sp.updatedBy || "",
        allowResubmit: false,
        startAt: startedMs > 0 ? new Date(startedMs).toISOString() : "",
        startAtMs: startedMs,
        endAt: expiresMs > 0 ? new Date(expiresMs).toISOString() : "",
        endAtMs: expiresMs,
        daysRemaining,
        isExpiringSoon,
        renewalCount: Number(sp.renewalCount || 0),
        renewalHistory: Array.isArray(sp.renewalHistory) ? sp.renewalHistory : [],
      });
    }
  }

  // 4. Smart membership requests (separate section)
  for (const req of state.requests || []) {
    if (!req) continue;
    const isSmart = String(req.requestType || "").toUpperCase() === "SMART_MEMBERSHIP" ||
      String(req.participantRole || "").toUpperCase().startsWith("SMART_MEMBERSHIP_");
    if (!isSmart) continue;
    const m = attachToUser(req.userId, req.phone);
    if (!m) continue;
    const orgId = String(req.organizationId || "").trim();
    const sTitle = String(req.targetTitle || "").trim() || (orgId ? titleMap.get(`ORGANIZATION:${orgId}`) : "") || "عضویت هوشمند";
    m.memberships.push({
      id: req.id,
      source: "SMART_REQUEST",
      sectionType: "SMART_MEMBERSHIP",
      categoryLabel: "عضویت هوشمند",
      sectionId: orgId || req.id,
      sectionTitle: sTitle,
      trackKey: req.participantRole || "",
      subUnit: req.instrument || "",
      status: normalizeMembershipStatus(req.status),
      rawStatus: String(req.status || "NEW").toUpperCase(),
      createdAt: req.createdAt || "",
      reviewedAt: req.reviewedAt || "",
      adminNote: req.reviewNotes || "",
      reviewedBy: req.reviewedByAdminId || "",
      allowResubmit: false,
    });
  }

  // 5. Ticket counts per user
  for (const t of state.tickets || []) {
    if (!t || t.isDeleted) continue;
    const m = attachToUser(t.userId, t.phone);
    if (!m) continue;
    m.ticketsCount += 1;
    if (ticketStatusBucket(t.status) !== "CLOSED") {
      m.openTicketsCount += 1;
    }
  }

  // Finalize derived summaries for every unique member
  const allMembers = [];
  const isOrgManager = auth?.admin?.role === "Org Manager";
  const managedOrgId = String(auth?.admin?.managedOrganizationId || "").trim();

  for (const m of membersByUserId.values()) {
    // Scope for Org Manager: only expose members belonging to or requesting their managed section/organization
    if (isOrgManager) {
      const inOrg =
        (managedOrgId && (m.organizationId === managedOrgId || m.managedOrganizationId === managedOrgId)) ||
        m.memberships.some((mem) => canAdminManageSection(auth, mem.sectionType, mem.sectionId));
      if (!inOrg) continue;
      // Scope memberships for Org Manager view
      m.memberships = m.memberships.filter(
        (mem) => canAdminManageSection(auth, mem.sectionType, mem.sectionId)
      );
    }

    const categories = Array.from(new Set(m.memberships.map((x) => x.categoryLabel).filter(Boolean)));
    if (categories.length === 0 && m.organizationId) {
      categories.push("تشکل‌ها");
    }
    const destinations = Array.from(
      new Set(
        [
          ...m.memberships.map((x) => x.sectionTitle),
          ...(m.organizationTitle ? [m.organizationTitle] : []),
        ].filter(Boolean)
      )
    );

    const statusSet = Array.from(new Set(m.memberships.map((x) => x.status).filter(Boolean)));
    let membershipStatusSummary = "NONE";
    if (statusSet.includes("ACTIVE")) membershipStatusSummary = "ACTIVE";
    else if (statusSet.includes("PENDING")) membershipStatusSummary = "PENDING";
    else if (statusSet.includes("EXPIRED")) membershipStatusSummary = "EXPIRED";
    else if (statusSet.includes("SUSPENDED")) membershipStatusSummary = "SUSPENDED";
    else if (statusSet.includes("INACTIVE")) membershipStatusSummary = "INACTIVE";
    else if (statusSet.includes("REJECTED")) membershipStatusSummary = "REJECTED";
    else if (statusSet.includes("REVOKED")) membershipStatusSummary = "REVOKED";

    const membershipDates = m.memberships.map((x) => parseTimestampMs(x.createdAt)).filter((ms) => ms > 0);
    const latestMembershipAtMs = membershipDates.length > 0 ? Math.max(...membershipDates) : m.createdAtMs;
    const latestMembershipAt = latestMembershipAtMs > 0 ? new Date(latestMembershipAtMs).toISOString() : m.createdAt;
    const activeMembershipCount = m.memberships.filter((x) => x.status === "ACTIVE").length;
    const pendingMembershipCount = m.memberships.filter((x) => x.status === "PENDING").length;
    const expiredMembershipCount = m.memberships.filter((x) => x.status === "EXPIRED").length;
    const revokedMembershipCount = m.memberships.filter((x) => x.status === "REVOKED").length;
    const rejectedMembershipCount = m.memberships.filter((x) => x.status === "REJECTED").length;
    const expiringSoonCount = m.memberships.filter((x) => Boolean(x.isExpiringSoon)).length;
    const isOrdinaryUser = !m.isAdminAccount && activeMembershipCount === 0;

    allMembers.push({
      ...m,
      isOrdinaryUser,
      categories,
      membershipCategorySummary: categories.join("، ") || (m.isAdminAccount ? "مدیر سیستم" : "کاربر عادی"),
      destinations,
      membershipDestinationSummary: destinations.join("، ") || "ثبت‌نام عمومی پلتفرم",
      membershipStatuses: statusSet,
      membershipStatusSummary,
      membershipCount: m.memberships.length,
      activeMembershipCount,
      pendingMembershipCount,
      expiredMembershipCount,
      revokedMembershipCount,
      rejectedMembershipCount,
      expiringSoonCount,
      latestMembershipAt,
      latestMembershipAtMs,
    });
  }

  // Flag accounts sharing duplicate normalized phone numbers for admin inspection (never auto-merged)
  const phoneCounts = new Map();
  for (const m of allMembers) {
    const p = normalizeIranPhone(m.normalizedPhone || m.phone);
    if (p && p.length >= 7 && !p.includes("*")) {
      phoneCounts.set(p, (phoneCounts.get(p) || 0) + 1);
    }
  }
  for (const m of allMembers) {
    const p = normalizeIranPhone(m.normalizedPhone || m.phone);
    m.hasDuplicatePhone = Boolean(p && (phoneCounts.get(p) || 0) > 1);
  }

  return allMembers;
}

export function filterAndSortCrmMembers(allMembers, query = {}, nowMs = Date.now()) {
  const q = String(query.q || "").trim().toLowerCase();
  const sectionType = String(query.sectionType || "ALL").trim().toUpperCase();
  const sectionId = String(query.sectionId || "").trim();
  const membershipStatus = String(query.membershipStatus || "ALL").trim().toUpperCase();
  const accountStatus = String(query.accountStatus || "ALL").trim().toUpperCase();
  const accountCategory = String(query.accountCategory || "ALL").trim().toUpperCase();
  const roleFilter = String(query.role || "ALL").trim();
  const regFromMs = parseTimestampMs(query.registeredFrom);
  const regToMs = parseTimestampMs(query.registeredTo);
  const activeFromMs = parseTimestampMs(query.lastActiveFrom);
  const activeToMs = parseTimestampMs(query.lastActiveTo);
  const inactiveDaysMin = query.inactiveDaysMin !== undefined && query.inactiveDaysMin !== ""
    ? Number(query.inactiveDaysMin)
    : null;

  const filtered = allMembers.filter((m) => {
    if (q) {
      const hay = [
        m.fullName,
        m.firstName,
        m.lastName,
        m.phone,
        m.userId,
        m.publicUsername,
        m.adminUsername,
        m.roleLabel,
        m.membershipDestinationSummary,
        m.membershipCategorySummary,
        m.primaryInstrument,
        m.organizationTitle,
      ]
        .join(" ")
        .toLowerCase();
      const normQ = normalizeIranPhone(q);
      if (!hay.includes(q) && (!normQ || !String(m.phone || "").includes(normQ))) return false;
    }

    if (accountCategory && accountCategory !== "ALL") {
      if (accountCategory === "ACTIVE_MEMBERS" && !(m.activeMembershipCount > 0)) return false;
      if (accountCategory === "ORDINARY_USERS" && !m.isOrdinaryUser) return false;
      if (accountCategory === "ADMINS" && !m.isAdminAccount) return false;
      if (accountCategory === "PENDING_EXPIRED_REVOKED") {
        const hasTargetSt = (m.pendingMembershipCount > 0 || m.expiredMembershipCount > 0 || m.revokedMembershipCount > 0);
        if (!hasTargetSt) return false;
      }
      if (accountCategory === "DUPLICATE_PHONE" && !m.hasDuplicatePhone) return false;
    }

    if (sectionType !== "ALL" && sectionType) {
      const hasType = m.memberships.some((mem) => mem.sectionType === sectionType) ||
        (sectionType === "ORGANIZATION" && Boolean(m.organizationId));
      if (!hasType) return false;
    }

    if (sectionId) {
      const cleanSId = sectionId.replace(/^venue_/, "");
      const hasSectionId = m.organizationId === sectionId ||
        m.memberships.some((mem) =>
          mem.sectionId === sectionId ||
          mem.sectionId === cleanSId ||
          mem.sectionId === `venue_${cleanSId}`
        );
      if (!hasSectionId) return false;
    }

    if (membershipStatus !== "ALL" && membershipStatus) {
      if (membershipStatus === "NONE") {
        if (m.memberships.length > 0) return false;
      } else if (membershipStatus === "INACTIVE") {
        if (m.membershipStatusSummary !== "INACTIVE" && m.membershipStatusSummary !== "NONE") return false;
      } else {
        const matchesSpecificSection = sectionId
          ? m.memberships.some(
              (mem) =>
                (mem.sectionId === sectionId || mem.sectionId === `venue_${sectionId.replace(/^venue_/, "")}`) &&
                mem.status === membershipStatus
            )
          : m.membershipStatuses.includes(membershipStatus) || m.membershipStatusSummary === membershipStatus;
        if (!matchesSpecificSection) return false;
      }
    }

    if (accountStatus !== "ALL" && accountStatus) {
      if (m.accountActivityStatus !== accountStatus) return false;
    }

    if (roleFilter !== "ALL" && roleFilter) {
      if (String(m.role || "").toUpperCase() !== roleFilter.toUpperCase()) return false;
    }

    if (regFromMs > 0 && (!m.createdAtMs || m.createdAtMs < regFromMs)) return false;
    if (regToMs > 0 && (!m.createdAtMs || m.createdAtMs > regToMs + DAY_MS - 1)) return false;
    if (activeFromMs > 0 && (!m.lastActiveAtMs || m.lastActiveAtMs < activeFromMs)) return false;
    if (activeToMs > 0 && (!m.lastActiveAtMs || m.lastActiveAtMs > activeToMs + DAY_MS - 1)) return false;

    if (Number.isFinite(inactiveDaysMin) && inactiveDaysMin > 0) {
      if (m.daysSinceActive < inactiveDaysMin) return false;
    }

    return true;
  });

  const sortBy = String(query.sortBy || "createdAt").trim();
  const sortDir = String(query.sortDir || "desc").trim().toLowerCase() === "asc" ? 1 : -1;

  const sorted = [...filtered].sort((a, b) => {
    let cmp = 0;
    switch (sortBy) {
      case "fullName":
        cmp = String(a.fullName || "").localeCompare(String(b.fullName || ""), "fa");
        break;
      case "phone":
        cmp = String(a.phone || "").localeCompare(String(b.phone || ""));
        break;
      case "membershipDate":
        cmp = (a.latestMembershipAtMs || 0) - (b.latestMembershipAtMs || 0);
        break;
      case "membershipStatus":
        cmp = String(a.membershipStatusSummary || "").localeCompare(String(b.membershipStatusSummary || ""));
        break;
      case "lastActiveAt":
        cmp = (a.lastActiveAtMs || 0) - (b.lastActiveAtMs || 0);
        break;
      case "accountStatus":
        cmp = String(a.accountActivityStatus || "").localeCompare(String(b.accountActivityStatus || ""));
        break;
      case "membershipCount":
        cmp = (a.membershipCount || 0) - (b.membershipCount || 0);
        break;
      case "createdAt":
      default:
        cmp = (a.createdAtMs || 0) - (b.createdAtMs || 0);
        break;
    }
    if (cmp === 0) cmp = String(a.userId || "").localeCompare(String(b.userId || ""));
    return cmp * sortDir;
  });

  const safePageSize = Math.max(1, Math.min(500, Number(query.pageSize) || 20));
  const total = sorted.length;
  const totalPages = Math.max(1, Math.ceil(total / safePageSize));
  const safePage = Math.max(1, Math.min(totalPages, Number(query.page) || 1));
  const offset = (safePage - 1) * safePageSize;
  const paged = sorted.slice(offset, offset + safePageSize);

  const dupPhonesSet = new Set();
  for (const m of allMembers) {
    if (m.hasDuplicatePhone && m.normalizedPhone) dupPhonesSet.add(m.normalizedPhone);
  }

  const summary = {
    totalMembers: allMembers.length,
    filteredTotal: total,
    activeMembers: allMembers.filter((m) => m.accountActivityStatus === "ACTIVE").length,
    inactiveMembers: allMembers.filter((m) => m.accountActivityStatus === "INACTIVE").length,
    suspendedMembers: allMembers.filter((m) => m.isRevoked || m.membershipStatuses.includes("SUSPENDED")).length,
    ordinaryUsers: allMembers.filter((m) => m.isOrdinaryUser).length,
    adminsCount: allMembers.filter((m) => m.isAdminAccount).length,
    pendingMemberships: allMembers.filter((m) => m.membershipStatuses.includes("PENDING")).length,
    expiredMemberships: allMembers.filter((m) => m.membershipStatuses.includes("EXPIRED")).length,
    revokedMemberships: allMembers.filter((m) => m.membershipStatuses.includes("REVOKED")).length,
    expiringSoonMemberships: allMembers.filter((m) => (m.expiringSoonCount || 0) > 0).length,
    duplicatePhoneGroupsCount: dupPhonesSet.size,
  };

  return {
    members: paged,
    allMatchingMembers: sorted,
    total,
    page: safePage,
    pageSize: safePageSize,
    totalPages,
    summary,
  };
}

/**
 * Detects duplicate phone numbers across active (non-deleted) user and admin accounts.
 * NEVER performs automatic merging.
 */
export function findDuplicatePhoneGroups(state, auth = null, nowMs = Date.now()) {
  const showFullPii = !auth || canAdminViewApplicantPii(auth);
  const allAccounts = buildUnifiedCrmMembers(state, nowMs, auth, { includeStandaloneAdmins: true });
  const grouped = new Map();

  for (const u of Object.values(state.users || {})) {
    if (!u || !u.userId || u.isDeleted) continue;
    const norm = normalizeIranPhone(u.phone);
    if (!norm || norm.length < 7) continue;
    const enriched = allAccounts.find((m) => m.userId === u.userId);
    const list = grouped.get(norm) || [];
    list.push({
      accountKind: enriched?.isAdminAccount ? "ADMIN" : "USER",
      userId: u.userId,
      fullName: u.fullName || `${u.firstName || ""} ${u.lastName || ""}`.trim() || u.userId,
      phone: showFullPii ? (u.phone || norm) : maskPhoneNumber(u.phone || norm),
      normalizedPhone: showFullPii ? norm : "",
      role: enriched?.role || u.role || "USER",
      roleLabel: enriched?.roleLabel || "کاربر عادی",
      createdAt: u.createdAt || "",
      membershipCount: enriched?.membershipCount || 0,
      activeMembershipCount: enriched?.activeMembershipCount || 0,
      isRevoked: Boolean(u.isRevoked),
    });
    grouped.set(norm, list);
  }

  for (const a of Object.values(state.admins || {})) {
    if (!a || a.isDeleted) continue;
    const norm = normalizeIranPhone(a.phone);
    if (!norm || norm.length < 7) continue;
    const list = grouped.get(norm) || [];
    const alreadyInList = list.some(
      (item) => (a.linkedUserId && item.userId === a.linkedUserId) || item.userId === `admin:${a.username}`
    );
    if (alreadyInList) continue;
    list.push({
      accountKind: "ADMIN",
      userId: `admin:${a.username}`,
      fullName: a.displayTitle || `${a.firstName || ""} ${a.lastName || ""}`.trim() || a.username,
      phone: showFullPii ? (a.phone || norm) : maskPhoneNumber(a.phone || norm),
      normalizedPhone: showFullPii ? norm : "",
      role: a.role || "Admin",
      roleLabel: formatCrmRoleLabel(a.role || "Admin", String(a.username || "").toLowerCase() === "admin" || a.id === "owner_primary_admin" || Boolean(a.isPrimaryOwner)),
      createdAt: a.createdAt || "",
      membershipCount: 0,
      activeMembershipCount: 0,
      isRevoked: Boolean(a.isRevoked),
    });
    grouped.set(norm, list);
  }

  const groups = [];
  for (const [phone, accounts] of grouped.entries()) {
    if (accounts.length > 1) {
      groups.push({
        normalizedPhone: showFullPii ? phone : maskPhoneNumber(phone),
        duplicateCount: accounts.length,
        accounts: accounts.sort((a, b) => Date.parse(a.createdAt || "") - Date.parse(b.createdAt || "")),
      });
    }
  }
  groups.sort((a, b) => b.duplicateCount - a.duplicateCount);
  return {
    totalDuplicatePhones: groups.length,
    totalAffectedAccounts: groups.reduce((acc, g) => acc + g.duplicateCount, 0),
    groups,
  };
}

/**
 * Authorized manual merge of two duplicate user accounts.
 * Requires explicit `confirmMerge: true` and audit reason; never runs automatically.
 */
export function mergeDuplicateUserAccounts({
  state,
  primaryUserId,
  secondaryUserId,
  resolvedPhone = "",
  confirmMerge = false,
  reason = "",
  actorUsername = "admin",
  nowIso = new Date().toISOString(),
}) {
  if (!confirmMerge) {
    return {
      ok: false,
      status: 400,
      code: "EXPLICIT_CONFIRM_REQUIRED",
      message: "ادغام حساب‌ها به‌صورت خودکار مجاز نیست و باید صراحتاً توسط مدیر مجاز تأیید شود.",
    };
  }
  const cleanPrimaryId = String(primaryUserId || "").trim();
  const cleanSecondaryId = String(secondaryUserId || "").trim();
  if (!cleanPrimaryId || !cleanSecondaryId || cleanPrimaryId === cleanSecondaryId) {
    return {
      ok: false,
      status: 400,
      code: "INVALID_MERGE_TARGETS",
      message: "دو شناسه حساب متفاوت برای ادغام الزامی است.",
    };
  }
  const allUserEntries = Object.entries(state.users || {});
  const primaryEntry = allUserEntries.find(([, u]) => u && !u.isDeleted && u.userId === cleanPrimaryId);
  const secondaryEntry = allUserEntries.find(([, u]) => u && !u.isDeleted && u.userId === cleanSecondaryId);
  if (!primaryEntry || !secondaryEntry) {
    return {
      ok: false,
      status: 404,
      code: "USER_NOT_FOUND",
      message: "یکی یا هر دو حساب کاربری مورد نظر برای ادغام یافت نشدند.",
    };
  }
  const [primaryKey, primary] = primaryEntry;
  const [, secondary] = secondaryEntry;

  // Transfer sectionMemberships with dedupe by (sectionType, sectionId)
  const existingKeys = new Set(
    (state.sectionMemberships || [])
      .filter((sm) => sm.userId === primary.userId)
      .map((sm) => `${normalizeSectionType(sm.sectionType)}:${sm.sectionId}`)
  );
  let migratedSectionCount = 0;
  for (const sm of state.sectionMemberships || []) {
    if (sm.userId !== secondary.userId) continue;
    const key = `${normalizeSectionType(sm.sectionType)}:${sm.sectionId}`;
    if (!existingKeys.has(key)) {
      sm.userId = primary.userId;
      sm.userName = primary.fullName || sm.userName;
      sm.userPhone = primary.phone || sm.userPhone;
      sm.updatedAt = nowIso;
      existingKeys.add(key);
      migratedSectionCount++;
    } else {
      sm.mergedDuplicate = true;
      sm.mergedIntoUserId = primary.userId;
      sm.updatedAt = nowIso;
    }
  }

  for (const om of state.orgMemberships || []) {
    if (om.userId === secondary.userId) {
      om.userId = primary.userId;
      om.userName = primary.fullName || om.userName;
      om.userPhone = primary.phone || om.userPhone;
      om.updatedAt = nowIso;
    }
  }
  const spaceItems = state.portalConfig?.mok_space_memberships?.items;
  if (Array.isArray(spaceItems)) {
    for (const sp of spaceItems) {
      if (sp.userId === secondary.userId) {
        sp.userId = primary.userId;
        sp.userName = primary.fullName || sp.userName;
        sp.phone = primary.phone || sp.phone;
      }
    }
  }
  for (const req of state.requests || []) {
    if (req.userId === secondary.userId) {
      req.userId = primary.userId;
      req.updatedAt = nowIso;
    }
  }
  for (const t of state.tickets || []) {
    if (t.userId === secondary.userId) {
      t.userId = primary.userId;
      t.userName = primary.fullName || t.userName;
      t.updatedAt = nowIso;
    }
  }

  if (resolvedPhone && normalizeIranPhone(resolvedPhone).length >= 7) {
    const cleanPhone = normalizeIranPhone(resolvedPhone);
    if (cleanPhone !== primary.phone && !state.users[cleanPhone]) {
      delete state.users[primaryKey];
      primary.phone = cleanPhone;
      state.users[cleanPhone] = primary;
    }
  }
  if (!primary.avatarUrl && secondary.avatarUrl) primary.avatarUrl = secondary.avatarUrl;
  if (!primary.primaryInstrument && secondary.primaryInstrument) primary.primaryInstrument = secondary.primaryInstrument;
  if (!primary.organizationId && secondary.organizationId) primary.organizationId = secondary.organizationId;
  primary.updatedAt = nowIso;

  secondary.isDeleted = true;
  secondary.isRevoked = true;
  secondary.tokenVersion = (secondary.tokenVersion || 1) + 1;
  secondary.mergedIntoUserId = primary.userId;
  secondary.mergedAt = nowIso;
  secondary.mergedBy = actorUsername;
  secondary.mergeReason = String(reason || "ادغام دستی شماره تکراری").slice(0, 500);
  secondary.updatedAt = nowIso;

  return {
    ok: true,
    status: 200,
    data: {
      primaryUserId: primary.userId,
      secondaryUserId: secondary.userId,
      migratedSectionCount,
      mergedAt: nowIso,
    },
  };
}

export function doesNotificationHaveTargeting(notif) {
  if (!notif) return false;
  if (notif.targetUserId) return true;
  if (Array.isArray(notif.targetUserIds) && notif.targetUserIds.length > 0) return true;
  if (notif.targetRole) return true;
  if (notif.targetOrganizationId) return true;
  if (notif.targetSectionType) return true;
  if (notif.targetSectionId) return true;
  if (notif.targetMembershipStatus) return true;
  return false;
}

export function doesMemberMatchNotificationTarget(member, notif) {
  if (!member || !notif) return false;

  const targetUserIds = [
    ...(Array.isArray(notif.targetUserIds) ? notif.targetUserIds : []),
    ...(notif.targetUserId ? [notif.targetUserId] : []),
  ]
    .map((x) => String(x || "").trim())
    .filter(Boolean);

  if (targetUserIds.length > 0 && !targetUserIds.includes(member.userId)) {
    return false;
  }

  if (notif.targetRole) {
    const tr = String(notif.targetRole || "").trim().toUpperCase();
    const mr = String(member.role || "").trim().toUpperCase();
    if (tr === "ADMIN") {
      if (!["ADMIN", "OWNER", "ORG_MANAGER"].includes(mr)) return false;
    } else if (mr !== tr) {
      return false;
    }
  }

  if (notif.targetOrganizationId) {
    const orgId = String(notif.targetOrganizationId || "").trim();
    const inOrg =
      member.organizationId === orgId ||
      member.managedOrganizationId === orgId ||
      member.memberships.some(
        (mem) => mem.sectionType === "ORGANIZATION" && mem.sectionId === orgId && mem.status === "ACTIVE"
      );
    if (!inOrg) return false;
  }

  const secType = notif.targetSectionType ? (normalizeSectionType(notif.targetSectionType) || String(notif.targetSectionType).toUpperCase()) : "";
  const secId = String(notif.targetSectionId || "").trim();
  const memStatusFilter = String(notif.targetMembershipStatus || "").trim().toUpperCase();

  if (secType || secId) {
    const cleanSecId = secId.replace(/^venue_/, "");
    const matchingSectionMemberships = member.memberships.filter((mem) => {
      if (secType && mem.sectionType !== secType) return false;
      if (secId) {
        const matchesId = mem.sectionId === secId || mem.sectionId === cleanSecId || mem.sectionId === `venue_${cleanSecId}`;
        if (!matchesId) return false;
      }
      return true;
    });
    if (matchingSectionMemberships.length === 0) return false;
    if (memStatusFilter && memStatusFilter !== "ALL") {
      if (!matchingSectionMemberships.some((mem) => mem.status === memStatusFilter)) return false;
    } else {
      // Default to active/approved members when targeting a community unless status filter says otherwise
      if (!matchingSectionMemberships.some((mem) => mem.status === "ACTIVE")) return false;
    }
  } else if (memStatusFilter && memStatusFilter !== "ALL") {
    if (memStatusFilter === "NONE") {
      if (member.memberships.length > 0) return false;
    } else if (!member.membershipStatuses.includes(memStatusFilter) && member.membershipStatusSummary !== memStatusFilter) {
      return false;
    }
  }

  return true;
}

export function formatTicketForAdmin(ticket) {
  const msgs = Array.isArray(ticket.messages) ? ticket.messages : [];
  const lastMsg = msgs.length > 0 ? msgs[msgs.length - 1] : null;
  const adminMsgs = msgs.filter((m) => Boolean(m.isAdmin));
  const lastAdminMsg = adminMsgs.length > 0 ? adminMsgs[adminMsgs.length - 1] : null;
  const shortCode = ticket.ticketCode || `MOK-${String(ticket.id || "").replace(/^tkt_/, "").slice(0, 6).toUpperCase()}`;
  return {
    id: ticket.id,
    ticketCode: shortCode,
    userId: ticket.userId || "",
    userName: ticket.userName || "",
    phone: ticket.phone || "",
    subject: ticket.subject || "",
    category: ticket.category || "GENERAL",
    status: ticket.status || "OPEN",
    statusBucket: ticketStatusBucket(ticket.status),
    priority: String(ticket.priority || "NORMAL").toUpperCase(),
    assignedAdminUsername: ticket.assignedAdminUsername || "",
    assignedAdminTitle: ticket.assignedAdminTitle || "",
    assignedAt: ticket.assignedAt || "",
    lastResponseAt: ticket.lastResponseAt || lastAdminMsg?.createdAt || lastMsg?.createdAt || ticket.updatedAt || ticket.createdAt || "",
    lastResponderIsAdmin: typeof ticket.lastResponderIsAdmin === "boolean"
      ? ticket.lastResponderIsAdmin
      : Boolean(lastMsg?.isAdmin),
    messagesCount: msgs.length,
    internalNotesCount: Array.isArray(ticket.internalNotes) ? ticket.internalNotes.length : 0,
    internalNotes: Array.isArray(ticket.internalNotes) ? ticket.internalNotes : [],
    statusHistory: Array.isArray(ticket.statusHistory) ? ticket.statusHistory : [],
    createdAt: ticket.createdAt || "",
    updatedAt: ticket.updatedAt || ticket.createdAt || "",
  };
}

export function formatTicketForUser(ticket) {
  const formatted = formatTicketForAdmin(ticket);
  // Strictly strip internal notes & internal admin assignment usernames for non-admin callers
  delete formatted.internalNotes;
  delete formatted.internalNotesCount;
  delete formatted.assignedAdminUsername;
  if (Array.isArray(formatted.statusHistory)) {
    formatted.statusHistory = formatted.statusHistory.map((entry) => ({
      fromStatus: entry?.fromStatus || "",
      toStatus: entry?.toStatus || "",
      actorRole: entry?.actorRole || "",
      timestamp: entry?.timestamp || "",
    }));
  }
  const rawMsgs = Array.isArray(ticket?.messages) ? ticket.messages : [];
  formatted.messages = rawMsgs.map((m) =>
    m?.isAdmin ? { ...m, senderId: "admin_support" } : m
  );
  return formatted;
}

export function queryAdminTickets(tickets = [], query = {}) {
  const formatted = tickets.filter((t) => t && !t.isDeleted).map((t) => formatTicketForAdmin(t));
  const counts = {
    ALL: formatted.length,
    NEW: formatted.filter((t) => t.statusBucket === "NEW").length,
    PENDING: formatted.filter((t) => t.statusBucket === "PENDING").length,
    IN_PROGRESS: formatted.filter((t) => t.statusBucket === "IN_PROGRESS").length,
    ANSWERED: formatted.filter((t) => t.statusBucket === "ANSWERED").length,
    CLOSED: formatted.filter((t) => t.statusBucket === "CLOSED").length,
  };

  const q = String(query.q || "").trim().toLowerCase();
  const statusFilter = String(query.status || "ALL").trim().toUpperCase();
  const categoryFilter = String(query.category || "ALL").trim().toUpperCase();
  const priorityFilter = String(query.priority || "ALL").trim().toUpperCase();
  const assignedAdminFilter = String(query.assignedAdmin || "ALL").trim().toLowerCase();
  const dateFromMs = parseTimestampMs(query.dateFrom);
  const dateToMs = parseTimestampMs(query.dateTo);

  const filtered = formatted.filter((t) => {
    if (q) {
      const hay = [t.ticketCode, t.id, t.userName, t.phone, t.subject, t.category, t.assignedAdminTitle]
        .join(" ")
        .toLowerCase();
      const normQ = normalizeIranPhone(q);
      if (!hay.includes(q) && (!normQ || !String(t.phone || "").includes(normQ))) return false;
    }
    if (statusFilter !== "ALL" && statusFilter) {
      if (statusFilter === "NEW" || statusFilter === "OPEN") {
        if (t.statusBucket !== "NEW") return false;
      } else if (t.statusBucket !== statusFilter && t.status.toUpperCase() !== statusFilter) {
        return false;
      }
    }
    if (categoryFilter !== "ALL" && categoryFilter) {
      if (String(t.category || "").toUpperCase() !== categoryFilter) return false;
    }
    if (priorityFilter !== "ALL" && priorityFilter) {
      if (String(t.priority || "").toUpperCase() !== priorityFilter) return false;
    }
    if (assignedAdminFilter !== "ALL" && assignedAdminFilter !== "all" && assignedAdminFilter) {
      if (assignedAdminFilter === "unassigned") {
        if (t.assignedAdminUsername) return false;
      } else if (String(t.assignedAdminUsername || "").toLowerCase() !== assignedAdminFilter) {
        return false;
      }
    }
    const createdMs = parseTimestampMs(t.createdAt);
    if (dateFromMs > 0 && (!createdMs || createdMs < dateFromMs)) return false;
    if (dateToMs > 0 && (!createdMs || createdMs > dateToMs + DAY_MS - 1)) return false;
    return true;
  });

  const sortBy = String(query.sortBy || "updatedAt").trim();
  const sortDir = String(query.sortDir || "desc").trim().toLowerCase() === "asc" ? 1 : -1;
  const priorityRank = { URGENT: 4, HIGH: 3, NORMAL: 2, LOW: 1 };

  const sorted = [...filtered].sort((a, b) => {
    let cmp = 0;
    switch (sortBy) {
      case "ticketCode":
        cmp = String(a.ticketCode).localeCompare(String(b.ticketCode));
        break;
      case "userName":
        cmp = String(a.userName).localeCompare(String(b.userName), "fa");
        break;
      case "subject":
        cmp = String(a.subject).localeCompare(String(b.subject), "fa");
        break;
      case "category":
        cmp = String(a.category).localeCompare(String(b.category));
        break;
      case "priority":
        cmp = (priorityRank[a.priority] || 0) - (priorityRank[b.priority] || 0);
        break;
      case "status":
        cmp = String(a.statusBucket).localeCompare(String(b.statusBucket));
        break;
      case "assignedAdmin":
        cmp = String(a.assignedAdminTitle || a.assignedAdminUsername).localeCompare(
          String(b.assignedAdminTitle || b.assignedAdminUsername),
          "fa"
        );
        break;
      case "lastResponseAt":
        cmp = parseTimestampMs(a.lastResponseAt) - parseTimestampMs(b.lastResponseAt);
        break;
      case "createdAt":
        cmp = parseTimestampMs(a.createdAt) - parseTimestampMs(b.createdAt);
        break;
      case "updatedAt":
      default:
        cmp = parseTimestampMs(a.updatedAt) - parseTimestampMs(b.updatedAt);
        break;
    }
    if (cmp === 0) cmp = String(a.id).localeCompare(String(b.id));
    return cmp * sortDir;
  });

  const safePageSize = Math.max(1, Math.min(100, Number(query.pageSize) || 20));
  const total = sorted.length;
  const totalPages = Math.max(1, Math.ceil(total / safePageSize));
  const safePage = Math.max(1, Math.min(totalPages, Number(query.page) || 1));
  const offset = (safePage - 1) * safePageSize;

  return {
    tickets: sorted.slice(offset, offset + safePageSize),
    counts,
    total,
    page: safePage,
    pageSize: safePageSize,
    totalPages,
  };
}
