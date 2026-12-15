import crypto from "node:crypto";

export const SECTION_TYPES = Object.freeze(["HALL", "CLUB", "HOUSE", "ORGANIZATION"]);
export const SECTION_MEMBERSHIP_STATUSES = Object.freeze([
  "PENDING",
  "UNDER_REVIEW",
  "ACTIVE",
  "SUSPENDED",
  "REJECTED",
  "REVOKED",
]);

export const SECTION_ACTIONS = Object.freeze([
  "APPROVE",
  "REJECT",
  "REVOKE",
  "REVIEW",
  "SUSPEND",
]);

export function normalizeSectionType(raw) {
  const upper = String(raw || "").trim().toUpperCase();
  if (upper === "HALLS" || upper === "VENUE_HALL") return "HALL";
  if (upper === "CLUBS" || upper === "GROUP" || upper === "CLUB_GROUP") return "CLUB";
  if (upper === "HOUSES") return "HOUSE";
  if (upper === "ORG" || upper === "ORGANIZATIONS" || upper === "SOCIETY") return "ORGANIZATION";
  return SECTION_TYPES.includes(upper) ? upper : "";
}

export function normalizeSectionStatus(raw) {
  const upper = String(raw || "").trim().toUpperCase();
  if (upper === "APPROVED") return "ACTIVE";
  if (upper === "REVIEW" || upper === "REVIEWING") return "UNDER_REVIEW";
  if (upper === "CANCELLED") return "REVOKED";
  return SECTION_MEMBERSHIP_STATUSES.includes(upper) ? upper : "";
}

export function mapActionToStatus(action, currentStatus = "PENDING") {
  const cleanAction = String(action || "").trim().toUpperCase();
  const cur = normalizeSectionStatus(currentStatus) || "PENDING";
  switch (cleanAction) {
    case "APPROVE":
      return { ok: true, status: "ACTIVE", action: "APPROVE" };
    case "REJECT":
      return { ok: true, status: "REJECTED", action: "REJECT" };
    case "REVOKE":
      return { ok: true, status: "REVOKED", action: "REVOKE" };
    case "REJECT_OR_REVOKE":
      return {
        ok: true,
        status: cur === "ACTIVE" || cur === "SUSPENDED" ? "REVOKED" : "REJECTED",
        action: cur === "ACTIVE" || cur === "SUSPENDED" ? "REVOKE" : "REJECT",
      };
    case "REVIEW":
      return { ok: true, status: "UNDER_REVIEW", action: "REVIEW" };
    case "SUSPEND":
      return { ok: true, status: "SUSPENDED", action: "SUSPEND" };
    case "REVIEW_OR_SUSPEND":
      return {
        ok: true,
        status: cur === "ACTIVE" ? "SUSPENDED" : "UNDER_REVIEW",
        action: cur === "ACTIVE" ? "SUSPEND" : "REVIEW",
      };
    default:
      return { ok: false, message: "عملیات مدیریتی معتبر نیست." };
  }
}

export function getAdminManagedSectionScopes(auth) {
  if (!auth || !auth.ok || auth.audience !== "admin") return [];
  const admin = auth.admin || {};
  const role = String(admin.role || "").trim();
  if (role === "Owner" || role === "Admin") {
    return ["*"];
  }
  const scopes = [];
  const managedOrg = String(admin.managed_organization_id ?? admin.managedOrganizationId ?? "").trim();
  if (managedOrg) {
    scopes.push(`ORGANIZATION:${managedOrg}`);
    scopes.push(`ORG:${managedOrg}`);
  }
  const extraSections = Array.isArray(admin.managedSections)
    ? admin.managedSections
    : Array.isArray(admin.profileMeta?.managedSections)
      ? admin.profileMeta.managedSections
      : [];
  for (const s of extraSections) {
    const clean = String(s || "").trim();
    if (clean) scopes.push(clean);
  }
  return Array.from(new Set(scopes));
}

export function canAdminManageSection(auth, sectionType, sectionId) {
  if (!auth || !auth.ok || auth.audience !== "admin") return false;
  const admin = auth.admin || {};
  if (admin.is_revoked ?? admin.isRevoked) return false;
  if (admin.must_change_password ?? admin.mustChangePassword) return false;

  const role = String(admin.role || "").trim();
  if (role === "Owner") return true;

  const perms = Array.isArray(admin.permissions) ? admin.permissions : [];
  if (role === "Admin") {
    return perms.includes("ALL") || perms.includes("REQUESTS") || perms.includes("USERS");
  }

  const scopes = getAdminManagedSectionScopes(auth);
  if (scopes.includes("*")) return true;

  const cleanType = normalizeSectionType(sectionType);
  const cleanId = String(sectionId || "").trim();
  return (
    scopes.includes(`${cleanType}:${cleanId}`) ||
    scopes.includes(`${cleanType}:*`) ||
    (cleanType === "ORGANIZATION" && scopes.includes(`ORG:${cleanId}`))
  );
}

export function formatSectionMembershipRecord(row, userMap = null) {
  if (!row) return null;
  const userId = String(row.user_id ?? row.userId ?? "").trim();
  const user = userMap?.get?.(userId);
  const status = normalizeSectionStatus(row.status) || "PENDING";
  return {
    id: row.id,
    userId,
    userName: row.user_name || row.userName || user?.full_name || user?.fullName || "",
    userPhone: row.user_phone || row.userPhone || user?.phone || "",
    sectionType: normalizeSectionType(row.section_type ?? row.sectionType),
    sectionId: String(row.section_id ?? row.sectionId ?? "").trim(),
    sectionTitle: String(row.section_title ?? row.sectionTitle ?? "").trim(),
    trackKey: String(row.track_key ?? row.trackKey ?? "PUBLIC").trim().toUpperCase(),
    subUnit: String(row.sub_unit ?? row.subUnit ?? "").trim(),
    status,
    requestNote: String(row.request_note ?? row.requestNote ?? "").trim(),
    adminNote: String(row.admin_note ?? row.adminNote ?? "").trim(),
    reviewedBy: String(row.reviewed_by ?? row.reviewedBy ?? "").trim(),
    reviewedAt: row.reviewed_at || row.reviewedAt || "",
    createdAt: row.created_at || row.createdAt || "",
    updatedAt: row.updated_at || row.updatedAt || "",
    allowResubmit: Boolean(row.allow_resubmit ?? row.allowResubmit),
    hasAccess: status === "ACTIVE",
  };
}

export function partitionSectionMemberships(items) {
  const normalized = (items || []).map((item) => formatSectionMembershipRecord(item)).filter(Boolean);
  const pendingRequests = normalized.filter((m) => m.status === "PENDING" || m.status === "UNDER_REVIEW");
  const activeMembers = normalized.filter((m) => m.status === "ACTIVE");
  const suspendedMembers = normalized.filter((m) => m.status === "SUSPENDED");
  const revokedOrRejected = normalized.filter((m) => m.status === "REJECTED" || m.status === "REVOKED");

  return {
    memberships: normalized,
    pendingRequests,
    activeMembers,
    suspendedMembers,
    revokedOrRejected,
    counts: {
      total: normalized.length,
      pending: pendingRequests.length,
      pendingOnly: normalized.filter((m) => m.status === "PENDING").length,
      underReview: normalized.filter((m) => m.status === "UNDER_REVIEW").length,
      active: activeMembers.length,
      suspended: suspendedMembers.length,
      rejected: normalized.filter((m) => m.status === "REJECTED").length,
      revoked: normalized.filter((m) => m.status === "REVOKED").length,
    },
  };
}

export function buildSectionAuditEntry({
  membershipId,
  userId,
  sectionType,
  sectionId,
  actorUsername,
  actorRole,
  action,
  previousStatus,
  newStatus,
  note = "",
  nowIso = new Date().toISOString(),
}) {
  return {
    id: `smaudit_${crypto.randomBytes(6).toString("hex")}`,
    membershipId,
    userId,
    sectionType: normalizeSectionType(sectionType),
    sectionId: String(sectionId || "").trim(),
    actorUsername: String(actorUsername || "").slice(0, 120),
    actorRole: String(actorRole || "").slice(0, 60),
    action: String(action || "").toUpperCase(),
    previousStatus: normalizeSectionStatus(previousStatus) || String(previousStatus || ""),
    newStatus: normalizeSectionStatus(newStatus) || String(newStatus || ""),
    note: String(note || "").trim().slice(0, 1000),
    createdAt: nowIso,
  };
}

export function hasActiveMembershipInSection(memberships, userId, sectionType, sectionId) {
  const cleanType = normalizeSectionType(sectionType);
  const cleanId = String(sectionId || "").trim();
  const match = (memberships || []).find(
    (m) =>
      String(m.userId || m.user_id || "") === String(userId || "") &&
      normalizeSectionType(m.sectionType || m.section_type) === cleanType &&
      String(m.sectionId || m.section_id || "").trim() === cleanId
  );
  if (!match) return { found: false, status: "NONE", hasAccess: false, isSuspended: false };
  const status = normalizeSectionStatus(match.status);
  return {
    found: true,
    status,
    hasAccess: status === "ACTIVE",
    isSuspended: status === "SUSPENDED" || status === "REVOKED",
    record: formatSectionMembershipRecord(match),
  };
}
