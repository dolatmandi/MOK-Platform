import crypto from "node:crypto";

export const THIRTY_DAYS_MS = 30 * 24 * 60 * 60 * 1000;
export const EXPIRING_SOON_WINDOW_MS = 5 * 24 * 60 * 60 * 1000;

export const SECTION_TYPES = Object.freeze(["HALL", "CLUB", "HOUSE", "ORGANIZATION"]);
export const SECTION_MEMBERSHIP_STATUSES = Object.freeze([
  "PENDING",
  "UNDER_REVIEW",
  "ACTIVE",
  "SUSPENDED",
  "REJECTED",
  "REVOKED",
  "EXPIRED",
]);

export const SECTION_ACTIONS = Object.freeze([
  "APPROVE",
  "REJECT",
  "REVOKE",
  "REVIEW",
  "SUSPEND",
  "RENEW",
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

export function parseValidityEpochMs(isoOrMs) {
  if (!isoOrMs) return 0;
  if (typeof isoOrMs === "number" && Number.isFinite(isoOrMs)) return isoOrMs;
  const parsed = Date.parse(String(isoOrMs));
  return Number.isNaN(parsed) ? 0 : parsed;
}

export function evaluateSectionMembershipExpiry(row, nowMs = Date.now()) {
  if (!row) return { expiredNow: false, status: "NONE" };
  const curStatus = normalizeSectionStatus(row.status) || "PENDING";
  const endMs = Number(row.endAtMs || row.expiresAtEpochMs || parseValidityEpochMs(row.endAt || row.end_at || "")) || 0;
  if (curStatus === "ACTIVE" && endMs > 0 && nowMs >= endMs) {
    const expiredIso = new Date(nowMs).toISOString();
    row.status = "EXPIRED";
    row.expiredAt = row.expiredAt || new Date(endMs).toISOString();
    row.updatedAt = expiredIso;
    row.version = Number(row.version || 1) + 1;
    return { expiredNow: true, status: "EXPIRED", previousStatus: "ACTIVE", endMs };
  }
  return { expiredNow: false, status: curStatus, endMs };
}

export function applyApprovalValidityDates(row, nowMs = Date.now(), { actorUsername = "" } = {}) {
  const startIso = new Date(nowMs).toISOString();
  const endMs = nowMs + THIRTY_DAYS_MS;
  const endIso = new Date(endMs).toISOString();
  row.startAt = startIso;
  row.startAtMs = nowMs;
  row.endAt = endIso;
  row.endAtMs = endMs;
  row.expiredAt = "";
  row.rejectionReason = "";
  row.cancellationReason = "";
  row.approvedAt = startIso;
  if (actorUsername) row.approvedBy = actorUsername;
  row.version = Number(row.version || 1) + 1;
  return { startAt: startIso, startAtMs: nowMs, endAt: endIso, endAtMs: endMs };
}

export function applyRenewalValidityDates(
  row,
  nowMs = Date.now(),
  { actorUsername = "", actorRole = "", reason = "", durationDays = 30 } = {}
) {
  const cleanDays = Math.max(1, Math.min(365, Number(durationDays) || 30));
  const durationMs = cleanDays * 24 * 60 * 60 * 1000;
  const nowIso = new Date(nowMs).toISOString();
  const curStatus = normalizeSectionStatus(row.status) || "PENDING";
  const currentStartMs = Number(row.startAtMs || parseValidityEpochMs(row.startAt || "")) || 0;
  const currentEndMs = Number(row.endAtMs || row.expiresAtEpochMs || parseValidityEpochMs(row.endAt || "")) || 0;

  // Preserve remaining days only if membership is currently active and endAt is strictly in the future
  const hasRemainingActiveDays = curStatus === "ACTIVE" && currentEndMs > nowMs;
  const newStartAtMs = hasRemainingActiveDays ? (currentStartMs || nowMs) : nowMs;
  const newEndAtMs = hasRemainingActiveDays ? currentEndMs + durationMs : nowMs + durationMs;
  const newStartAt = new Date(newStartAtMs).toISOString();
  const newEndAt = new Date(newEndAtMs).toISOString();
  const previousEndAt = currentEndMs > 0 ? new Date(currentEndMs).toISOString() : "";

  const renewalEntry = {
    id: `ren_${crypto.randomBytes(5).toString("hex")}`,
    renewedBy: String(actorUsername || "").slice(0, 120),
    actorRole: String(actorRole || "").slice(0, 60),
    renewedAt: nowIso,
    durationDays: cleanDays,
    previousStatus: curStatus,
    previousEndAt,
    newStartAt,
    newEndAt,
    preservedRemainingDays: hasRemainingActiveDays,
    reason: String(reason || "تمدید ۳۰ روزه عضویت").trim().slice(0, 500),
  };

  row.status = "ACTIVE";
  row.startAt = newStartAt;
  row.startAtMs = newStartAtMs;
  row.endAt = newEndAt;
  row.endAtMs = newEndAtMs;
  row.expiredAt = "";
  row.cancellationReason = "";
  row.rejectionReason = "";
  row.lastRenewedAt = nowIso;
  row.lastRenewedBy = String(actorUsername || "");
  row.renewalCount = Number(row.renewalCount || 0) + 1;
  row.renewalHistory = Array.isArray(row.renewalHistory) ? [...row.renewalHistory, renewalEntry] : [renewalEntry];
  row.reviewedBy = String(actorUsername || row.reviewedBy || "");
  row.reviewedAt = nowIso;
  row.updatedAt = nowIso;
  row.version = Number(row.version || 1) + 1;

  return {
    previousStatus: curStatus,
    newStartAt,
    newStartAtMs,
    newEndAt,
    newEndAtMs,
    preservedRemainingDays: hasRemainingActiveDays,
    renewalEntry,
  };
}

export function mapActionToStatus(action, currentStatus = "PENDING") {
  const cleanAction = String(action || "").trim().toUpperCase();
  const cur = normalizeSectionStatus(currentStatus) || "PENDING";
  switch (cleanAction) {
    case "APPROVE":
      return { ok: true, status: "ACTIVE", action: "APPROVE" };
    case "RENEW":
      return { ok: true, status: "ACTIVE", action: "RENEW" };
    case "REJECT":
      return { ok: true, status: "REJECTED", action: "REJECT" };
    case "REVOKE":
    case "CANCEL":
      return { ok: true, status: "REVOKED", action: "REVOKE" };
    case "REJECT_OR_REVOKE":
      return {
        ok: true,
        status: cur === "ACTIVE" || cur === "SUSPENDED" || cur === "EXPIRED" ? "REVOKED" : "REJECTED",
        action: cur === "ACTIVE" || cur === "SUSPENDED" || cur === "EXPIRED" ? "REVOKE" : "REJECT",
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

  const perms = Array.isArray(admin.permissions) ? admin.permissions.map((p) => String(p || "").trim().toUpperCase()) : [];
  const cleanType = normalizeSectionType(sectionType);
  if (role === "Admin" || role === "Content Manager") {
    if (role === "Admin" && (perms.includes("ALL") || perms.includes("REQUESTS") || perms.includes("USERS"))) {
      return true;
    }
    if (cleanType === "CLUB" && (perms.includes("VENUES") || perms.includes("CLUBS") || perms.includes("ARTISTS"))) {
      return true;
    }
    if (cleanType === "HALL" && perms.includes("VENUES")) {
      return true;
    }
    if (cleanType === "HOUSE" && (perms.includes("HOUSES") || perms.includes("VENUES"))) {
      return true;
    }
    if (cleanType === "ORGANIZATION" && perms.includes("ORGANIZATIONS")) {
      return true;
    }
    return false;
  }

  const scopes = getAdminManagedSectionScopes(auth);
  if (scopes.includes("*")) return true;

  const cleanId = String(sectionId || "").trim();
  return (
    scopes.includes(`${cleanType}:${cleanId}`) ||
    scopes.includes(`${cleanType}:*`) ||
    (cleanType === "ORGANIZATION" && scopes.includes(`ORG:${cleanId}`))
  );
}

export function canAdminViewApplicantPii(auth) {
  if (!auth || !auth.ok || auth.audience !== "admin") return false;
  const admin = auth.admin || {};
  if (admin.is_revoked ?? admin.isRevoked) return false;
  if (admin.role === "Owner" || admin.role === "Org Manager") return true;
  const perms = Array.isArray(admin.permissions) ? admin.permissions : [];
  return perms.includes("ALL") || perms.includes("USERS") || perms.includes("REQUESTS");
}

export function maskPhoneNumber(raw) {
  const s = String(raw || "").trim();
  if (!s) return "";
  if (s.length <= 4) return "****";
  return `${s.slice(0, 4)}***${s.slice(-2)}`;
}

export function formatSectionMembershipRecord(row, userMap = null, nowMs = Date.now(), { maskPii = false } = {}) {
  if (!row) return null;
  const userId = String(row.user_id ?? row.userId ?? "").trim();
  const user = userMap?.get?.(userId);
  const rawStatus = normalizeSectionStatus(row.status) || "PENDING";
  const startAtMs = Number(row.startAtMs || parseValidityEpochMs(row.startAt || row.start_at || "")) || 0;
  const endAtMs = Number(row.endAtMs || row.expiresAtEpochMs || parseValidityEpochMs(row.endAt || row.end_at || "")) || 0;
  const isTimedOut = rawStatus === "ACTIVE" && endAtMs > 0 && nowMs >= endAtMs;
  const status = isTimedOut ? "EXPIRED" : rawStatus;
  const daysRemaining = endAtMs > 0
    ? Math.max(0, Math.ceil((endAtMs - nowMs) / (24 * 60 * 60 * 1000)))
    : -1;
  const isExpiringSoon = status === "ACTIVE" && endAtMs > nowMs && (endAtMs - nowMs) <= EXPIRING_SOON_WINDOW_MS;
  const rawPhone = String(row.user_phone || row.userPhone || user?.phone || "").trim();

  return {
    id: row.id,
    userId,
    userName: row.user_name || row.userName || user?.full_name || user?.fullName || "",
    userPhone: maskPii ? maskPhoneNumber(rawPhone) : rawPhone,
    userAvatarUrl: row.userAvatarUrl || user?.avatarUrl || "",
    sectionType: normalizeSectionType(row.section_type ?? row.sectionType),
    sectionId: String(row.section_id ?? row.sectionId ?? "").trim(),
    sectionTitle: String(row.section_title ?? row.sectionTitle ?? "").trim(),
    trackKey: String(row.track_key ?? row.trackKey ?? "PUBLIC").trim().toUpperCase(),
    subUnit: String(row.sub_unit ?? row.subUnit ?? "").trim(),
    status,
    requestNote: String(row.request_note ?? row.requestNote ?? "").trim(),
    adminNote: String(row.admin_note ?? row.adminNote ?? "").trim(),
    rejectionReason: String(row.rejectionReason || "").trim(),
    cancellationReason: String(row.cancellationReason || "").trim(),
    reviewedBy: String(row.reviewed_by ?? row.reviewedBy ?? "").trim(),
    reviewedAt: row.reviewed_at || row.reviewedAt || "",
    approvedBy: String(row.approvedBy || row.reviewedBy || "").trim(),
    approvedAt: row.approvedAt || "",
    startAt: row.startAt || (startAtMs > 0 ? new Date(startAtMs).toISOString() : ""),
    startAtMs,
    endAt: row.endAt || (endAtMs > 0 ? new Date(endAtMs).toISOString() : ""),
    endAtMs,
    expiredAt: row.expiredAt || (status === "EXPIRED" && endAtMs > 0 ? new Date(endAtMs).toISOString() : ""),
    daysRemaining,
    isExpiringSoon,
    renewalCount: Number(row.renewalCount || 0),
    renewalHistory: Array.isArray(row.renewalHistory) ? row.renewalHistory : [],
    lastRenewedAt: row.lastRenewedAt || "",
    lastRenewedBy: row.lastRenewedBy || "",
    version: Number(row.version || 1),
    createdAt: row.created_at || row.createdAt || "",
    updatedAt: row.updated_at || row.updatedAt || "",
    allowResubmit: Boolean(row.allow_resubmit ?? row.allowResubmit),
    hasAccess: status === "ACTIVE",
  };
}

export function partitionSectionMemberships(items, nowMs = Date.now(), { maskPii = false } = {}) {
  const normalized = (items || [])
    .map((item) => formatSectionMembershipRecord(item, null, nowMs, { maskPii }))
    .filter(Boolean);
  const pendingRequests = normalized.filter((m) => m.status === "PENDING" || m.status === "UNDER_REVIEW");
  const activeMembers = normalized.filter((m) => m.status === "ACTIVE");
  const expiringSoonMembers = activeMembers.filter((m) => m.isExpiringSoon);
  const expiredMembers = normalized.filter((m) => m.status === "EXPIRED");
  const suspendedMembers = normalized.filter((m) => m.status === "SUSPENDED");
  const revokedOrRejected = normalized.filter(
    (m) => m.status === "REJECTED" || m.status === "REVOKED" || m.status === "EXPIRED"
  );

  return {
    memberships: normalized,
    pendingRequests,
    activeMembers,
    expiringSoonMembers,
    expiredMembers,
    suspendedMembers,
    revokedOrRejected,
    counts: {
      total: normalized.length,
      pending: pendingRequests.length,
      pendingOnly: normalized.filter((m) => m.status === "PENDING").length,
      underReview: normalized.filter((m) => m.status === "UNDER_REVIEW").length,
      active: activeMembers.length,
      expiringSoon: expiringSoonMembers.length,
      expired: expiredMembers.length,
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
  metadata = undefined,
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
    ...(metadata ? { metadata } : {}),
    createdAt: nowIso,
  };
}

export function hasActiveMembershipInSection(memberships, userId, sectionType, sectionId, nowMs = Date.now()) {
  const cleanType = normalizeSectionType(sectionType);
  const cleanId = String(sectionId || "").trim();
  const match = (memberships || []).find(
    (m) =>
      String(m.userId || m.user_id || "") === String(userId || "") &&
      normalizeSectionType(m.sectionType || m.section_type) === cleanType &&
      String(m.sectionId || m.section_id || "").trim() === cleanId
  );
  if (!match) return { found: false, status: "NONE", hasAccess: false, isSuspended: false, isExpired: false };
  const formatted = formatSectionMembershipRecord(match, null, nowMs);
  const status = formatted.status;
  return {
    found: true,
    status,
    hasAccess: status === "ACTIVE",
    isSuspended: status === "SUSPENDED" || status === "REVOKED",
    isExpired: status === "EXPIRED",
    record: formatted,
  };
}
