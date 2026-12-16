/**
 * Canonical MOK Management Forum ("تالار هم‌اندیشی و مدیریت MOK") access helper.
 *
 * Reuses the existing `state.portalConfig.mok_team_forum_access` record — no parallel
 * invitation, membership, or permission store is created.
 *
 * Schema v2 (stored at `state.portalConfig.mok_team_forum_access`):
 * {
 *   schemaVersion: 2,
 *   authorizedUserIds: string[],          // strictly synced to ACTIVE canonical IDs (backward-compatible)
 *   members: TeamForumMemberRecord[],     // ACTIVE | DISABLED | REVOKED (history preserved; never hard-deleted)
 *   unresolvedLegacyIds: LegacyEntry[],   // legacy entries not matched to a real account (never silently dropped)
 *   updatedBy: string,
 *   updatedAtMs: number
 * }
 */

export const TEAM_FORUM_ROOM_ID = "room_mok_team_forum";
export const TEAM_FORUM_LEGACY_ROOM_ID = "room_mok_management";
export const TEAM_FORUM_PERMISSION_KEY = "TEAM_FORUM";

export const TEAM_FORUM_PUBLIC_INFO = Object.freeze({
  roomId: TEAM_FORUM_ROOM_ID,
  title: "تالار هم‌اندیشی و مدیریت MOK",
  description: "فضای اختصاصی تعامل، هم‌اندیشی و هماهنگی مالک و اعضای مجاز مدیریت MOK",
  isPrivate: true,
});

export const TEAM_FORUM_MEMBER_STATUSES = Object.freeze(["ACTIVE", "DISABLED", "REVOKED"]);
export const TEAM_FORUM_ACCESS_ACTIONS = Object.freeze(["GRANT", "DISABLE", "ENABLE", "REENABLE", "REVOKE"]);

const MAX_HISTORY_ENTRIES = 25;

export function isTeamForumRoom(roomId, room = null) {
  const cleanId = String(roomId || "").trim();
  if (cleanId === TEAM_FORUM_ROOM_ID || cleanId === TEAM_FORUM_LEGACY_ROOM_ID) return true;
  const rType = String(room?.roomType || "").trim().toUpperCase();
  return rType === "TEAM_FORUM" || rType === "MANAGEMENT";
}

function defaultNormalizePhone(raw) {
  const digits = String(raw || "")
    .replace(/[۰-۹]/g, (d) => String(d.charCodeAt(0) - 0x06f0))
    .replace(/[٠-٩]/g, (d) => String(d.charCodeAt(0) - 0x0660))
    .replace(/[^\d+]/g, "");
  if (!digits) return "";
  if (digits.startsWith("+98")) return `0${digits.slice(3)}`;
  if (digits.startsWith("0098")) return `0${digits.slice(4)}`;
  if (digits.startsWith("98") && digits.length === 12) return `0${digits.slice(2)}`;
  if (digits.startsWith("9") && digits.length === 10) return `0${digits}`;
  return digits.startsWith("+") ? digits.slice(1) : digits;
}

function defaultNormalizeUsername(raw) {
  return String(raw || "").trim().replace(/^@+/, "").trim().toLowerCase();
}

function normalizeTextQuery(raw) {
  return String(raw || "")
    .replace(/[۰-۹]/g, (d) => String(d.charCodeAt(0) - 0x06f0))
    .replace(/[٠-٩]/g, (d) => String(d.charCodeAt(0) - 0x0660))
    .trim();
}

function isAdminInactiveOrDeleted(admin) {
  if (!admin) return true;
  if (admin.isDeleted || admin.isRevoked || admin.active === false) return true;
  const st = String(admin.accountStatus || admin.membershipStatus || "").trim().toUpperCase();
  return st === "INACTIVE" || st === "SUSPENDED" || st === "REVOKED";
}

function isUserInactiveOrDeleted(user) {
  if (!user) return true;
  return Boolean(user.isDeleted || user.isRevoked || user.active === false);
}

function buildAdminFullName(admin) {
  const combined = [String(admin?.firstName || "").trim(), String(admin?.lastName || "").trim()]
    .filter(Boolean)
    .join(" ");
  return combined || String(admin?.fullName || admin?.displayTitle || admin?.username || "").trim();
}

function buildUserFullName(user) {
  const combined = [String(user?.firstName || "").trim(), String(user?.lastName || "").trim()]
    .filter(Boolean)
    .join(" ");
  return combined || String(user?.fullName || user?.name || user?.publicUsername || user?.userId || "").trim();
}

/**
 * Checks whether an account has an explicit role that traditionally grants access
 * to the management forum when no DISABLED/REVOKED override exists.
 */
export function hasImplicitTeamForumRoleAccess({ accountType = "user", role = "", phoneVerified = false, isPrimaryOwner = false }) {
  if (isPrimaryOwner) return true;
  const roleUpper = String(role || "").trim().toUpperCase();
  if (accountType === "admin") {
    return ["OWNER", "ADMIN", "ORG MANAGER", "ORG_MANAGER", "CONTENT MANAGER"].includes(roleUpper);
  }
  if (["ORG_MANAGER", "ORGMANAGER", "CONTENT MANAGER", "ORG MANAGER"].includes(roleUpper)) {
    return true;
  }
  if (["OWNER", "ADMIN"].includes(roleUpper) && Boolean(phoneVerified)) {
    return true;
  }
  return false;
}

/**
 * Resolves a single identifier (userId, phone, username, @username, or admin:username)
 * strictly against real accounts in `state.users` and `state.admins`.
 * Never fabricates accounts or matches arbitrary display names.
 */
export function resolveCanonicalAccount(state, rawIdentifier, {
  normalizePhone = defaultNormalizePhone,
  normalizeUsername = defaultNormalizeUsername,
  includeDeleted = false,
  isPrimaryOwnerUser = () => false,
  isPrimaryOwnerAdmin = () => false,
} = {}) {
  const raw = normalizeTextQuery(rawIdentifier);
  if (!raw) {
    return { ok: false, reason: "EMPTY_IDENTIFIER", candidates: [] };
  }
  const lower = raw.toLowerCase();
  const normUser = normalizeUsername(raw);
  const normPhone = normalizePhone(raw);
  const hasAdminPrefix = lower.startsWith("admin:");
  const adminKeyPart = hasAdminPrefix ? lower.slice(6).trim() : "";

  const matchesByCanonicalId = new Map();
  const addMatch = (entry, priority) => {
    const existing = matchesByCanonicalId.get(entry.userId);
    if (!existing || priority < existing.priority) {
      matchesByCanonicalId.set(entry.userId, { entry, priority });
    }
  };

  const users = Object.values(state?.users || {});
  const admins = Object.values(state?.admins || {});

  const userToEntry = (u) => {
    const primary = Boolean(isPrimaryOwnerUser(u));
    return {
      userId: String(u.userId || "").trim(),
      accountType: "user",
      fullName: buildUserFullName(u),
      username: String(u.publicUsername || u.username || "").trim(),
      phone: String(u.phone || "").trim(),
      role: String(u.role || "USER").trim(),
      phoneVerified: Boolean(u.phoneVerified),
      isRevoked: Boolean(u.isRevoked || u.active === false),
      isDeleted: Boolean(u.isDeleted),
      isPrimaryOwner: primary,
      hasImplicitRoleAccess: hasImplicitTeamForumRoleAccess({
        accountType: "user",
        role: u.role,
        phoneVerified: u.phoneVerified,
        isPrimaryOwner: primary,
      }),
    };
  };

  const adminToEntry = (a, linkedUser = null) => {
    const uname = String(a.username || "").trim().toLowerCase();
    const primary = Boolean(isPrimaryOwnerAdmin(a) || (linkedUser && isPrimaryOwnerUser(linkedUser)));
    const canonicalId = linkedUser?.userId
      ? String(linkedUser.userId).trim()
      : `admin:${uname}`;
    const accountType = linkedUser?.userId ? "user" : "admin";
    return {
      userId: canonicalId,
      adminKey: uname ? `admin:${uname}` : "",
      accountType,
      fullName: buildAdminFullName(a) || (linkedUser ? buildUserFullName(linkedUser) : uname),
      username: String(a.publicUsername || linkedUser?.publicUsername || a.username || "").trim(),
      phone: String(a.phone || linkedUser?.phone || "").trim(),
      role: String(a.role || linkedUser?.role || "Admin").trim(),
      phoneVerified: Boolean(linkedUser?.phoneVerified || a.phone),
      isRevoked: isAdminInactiveOrDeleted(a) || (linkedUser ? isUserInactiveOrDeleted(linkedUser) : false),
      isDeleted: Boolean(a.isDeleted || linkedUser?.isDeleted),
      isPrimaryOwner: primary,
      hasImplicitRoleAccess: hasImplicitTeamForumRoleAccess({
        accountType: "admin",
        role: a.role,
        phoneVerified: true,
        isPrimaryOwner: primary,
      }),
    };
  };

  const findLinkedUserForAdmin = (a) => {
    if (!a) return null;
    const aPhone = normalizePhone(a.phone || "");
    const aUserId = String(a.linkedUserId || a.userId || "").trim().toLowerCase();
    const aUname = normalizeUsername(a.publicUsername || a.username || "");
    return users.find((u) => {
      if (!u || (!includeDeleted && u.isDeleted)) return false;
      if (aUserId && String(u.userId || "").trim().toLowerCase() === aUserId) return true;
      if (aPhone && aPhone.length >= 10 && normalizePhone(u.phone || "") === aPhone) return true;
      if (aUname && aUname === normalizeUsername(u.publicUsername || "")) return true;
      return false;
    }) || null;
  };

  for (const u of users) {
    if (!u || !u.userId) continue;
    if (!includeDeleted && u.isDeleted) continue;
    const uId = String(u.userId).trim();
    const uAltId = String(u.id || "").trim();
    const uPhone = normalizePhone(u.phone || "");
    const uPublic = normalizeUsername(u.publicUsername || "");
    const uUsername = normalizeUsername(u.username || "");

    if (!hasAdminPrefix) {
      if (uId === raw) addMatch(userToEntry(u), 1);
      else if (uId.toLowerCase() === lower) addMatch(userToEntry(u), 2);
      else if (uAltId && uAltId.toLowerCase() === lower) addMatch(userToEntry(u), 2);
      if (normPhone && normPhone.length >= 10 && uPhone === normPhone) addMatch(userToEntry(u), 3);
      if (normUser && (uPublic === normUser || uUsername === normUser)) addMatch(userToEntry(u), 4);
    }
  }

  for (const a of admins) {
    if (!a || !a.username) continue;
    if (!includeDeleted && a.isDeleted) continue;
    const uname = String(a.username).trim().toLowerCase();
    const stableId = String(a.id || a.stableId || "").trim().toLowerCase();
    const aPublic = normalizeUsername(a.publicUsername || "");
    const aPhone = normalizePhone(a.phone || "");
    const linked = findLinkedUserForAdmin(a);

    if (hasAdminPrefix) {
      if (uname === adminKeyPart) {
        addMatch(adminToEntry(a, linked), 1);
      } else if (normPhone && normPhone.length >= 10 && aPhone === normPhone) {
        addMatch(adminToEntry(a, linked), 2);
      }
      continue;
    }

    if (stableId && stableId === lower) addMatch(adminToEntry(a, linked), 1);
    if (normUser && uname === normUser) addMatch(adminToEntry(a, linked), 4);
    if (normUser && aPublic && aPublic === normUser) addMatch(adminToEntry(a, linked), 4);
    if (normPhone && normPhone.length >= 10 && aPhone === normPhone) addMatch(adminToEntry(a, linked), 3);
  }

  if (matchesByCanonicalId.size === 0) {
    return { ok: false, reason: "NOT_FOUND", candidates: [] };
  }

  const ranked = Array.from(matchesByCanonicalId.values()).sort((a, b) => a.priority - b.priority);
  const bestPriority = ranked[0].priority;
  const topMatches = ranked.filter((r) => r.priority === bestPriority).map((r) => r.entry);

  if (topMatches.length > 1) {
    return { ok: false, reason: "AMBIGUOUS", candidates: topMatches };
  }

  return { ok: true, account: topMatches[0] };
}

/**
 * Normalizes a raw `mok_team_forum_access` object into Schema v2 without losing
 * valid legacy entries or silently dropping unresolved entries.
 */
export function normalizeTeamForumAccessConfig(rawConfig, state = null, {
  normalizePhone = defaultNormalizePhone,
  normalizeUsername = defaultNormalizeUsername,
  nowMs = Date.now(),
  isPrimaryOwnerUser = () => false,
  isPrimaryOwnerAdmin = () => false,
  includeRoomMemberIds = false,
} = {}) {
  const cfg = rawConfig && typeof rawConfig === "object" && !Array.isArray(rawConfig) ? rawConfig : {};
  const memberById = new Map();
  const unresolvedByRaw = new Map();
  const report = {
    alreadyCanonicalActive: [],
    alreadyStructured: [],
    remappedToCanonical: [],
    revokedOrDeletedAccounts: [],
    ambiguous: [],
    unresolved: [],
  };

  const pushUnresolved = (rawId, source, reason, candidates = []) => {
    const key = String(rawId || "").trim();
    if (!key) return;
    if (!unresolvedByRaw.has(key)) {
      unresolvedByRaw.set(key, {
        rawId: key,
        source,
        reason,
        candidateUserIds: candidates.map((c) => c.userId),
        detectedAtMs: nowMs,
      });
    }
  };

  const upsertMember = (rec) => {
    const cleanId = String(rec?.userId || "").trim();
    if (!cleanId) return;
    const statusRaw = String(rec.status || "ACTIVE").trim().toUpperCase();
    const status = TEAM_FORUM_MEMBER_STATUSES.includes(statusRaw) ? statusRaw : "ACTIVE";
    const existing = memberById.get(cleanId);
    if (!existing) {
      memberById.set(cleanId, {
        userId: cleanId,
        accountType: rec.accountType === "admin" ? "admin" : "user",
        fullName: String(rec.fullName || "").trim(),
        username: String(rec.username || "").trim(),
        phone: String(rec.phone || "").trim(),
        status,
        grantedAtMs: Number(rec.grantedAtMs) || 0,
        grantedBy: String(rec.grantedBy || "").trim(),
        updatedAtMs: Number(rec.updatedAtMs) || Number(rec.grantedAtMs) || 0,
        updatedBy: String(rec.updatedBy || rec.grantedBy || "").trim(),
        disabledAtMs: rec.disabledAtMs ? Number(rec.disabledAtMs) : null,
        disabledBy: String(rec.disabledBy || "").trim(),
        revokedAtMs: rec.revokedAtMs ? Number(rec.revokedAtMs) : null,
        revokedBy: String(rec.revokedBy || "").trim(),
        reason: String(rec.reason || "").trim().slice(0, 300),
        legacyRawId: String(rec.legacyRawId || "").trim(),
        history: Array.isArray(rec.history) ? rec.history.slice(-MAX_HISTORY_ENTRIES) : [],
      });
      return;
    }
    // Preserve explicit DISABLED/REVOKED over stale legacy ACTIVE grants; otherwise keep latest timestamp.
    if (existing.status !== "ACTIVE" && rec._fromLegacyArray) {
      if (!existing.legacyRawId && rec.legacyRawId) existing.legacyRawId = rec.legacyRawId;
      return;
    }
    if (existing._fromLegacyArray && !rec._fromLegacyArray) {
      memberById.set(cleanId, {
        ...existing,
        ...rec,
        status,
        legacyRawId: rec.legacyRawId || existing.legacyRawId,
        history: Array.isArray(rec.history) && rec.history.length > 0 ? rec.history.slice(-MAX_HISTORY_ENTRIES) : existing.history,
      });
      return;
    }
    if ((Number(rec.updatedAtMs) || 0) >= (Number(existing.updatedAtMs) || 0)) {
      memberById.set(cleanId, {
        ...existing,
        ...rec,
        status,
        fullName: String(rec.fullName || existing.fullName || "").trim(),
        username: String(rec.username || existing.username || "").trim(),
        phone: String(rec.phone || existing.phone || "").trim(),
        legacyRawId: rec.legacyRawId || existing.legacyRawId,
        history: Array.isArray(rec.history) && rec.history.length > 0 ? rec.history.slice(-MAX_HISTORY_ENTRIES) : existing.history,
      });
    }
  };

  // 1. Preserve existing unresolved legacy IDs
  if (Array.isArray(cfg.unresolvedLegacyIds)) {
    for (const item of cfg.unresolvedLegacyIds) {
      if (typeof item === "string" && item.trim()) {
        pushUnresolved(item, "previous_migration", "UNRESOLVED");
      } else if (item && typeof item === "object" && item.rawId) {
        unresolvedByRaw.set(String(item.rawId).trim(), {
          rawId: String(item.rawId).trim(),
          source: String(item.source || "previous_migration"),
          reason: String(item.reason || "UNRESOLVED"),
          candidateUserIds: Array.isArray(item.candidateUserIds) ? item.candidateUserIds.map(String) : [],
          detectedAtMs: Number(item.detectedAtMs) || nowMs,
        });
      }
    }
  }

  // 2. Load structured `members` first so explicit DISABLED/REVOKED always take precedence
  if (Array.isArray(cfg.members)) {
    for (const m of cfg.members) {
      if (!m || typeof m !== "object") continue;
      const rawId = String(m.userId || "").trim();
      if (!rawId) continue;
      let targetId = rawId;
      let resolvedAcc = null;
      if (state) {
        const res = resolveCanonicalAccount(state, rawId, {
          normalizePhone,
          normalizeUsername,
          includeDeleted: true,
          isPrimaryOwnerUser,
          isPrimaryOwnerAdmin,
        });
        if (res.ok) {
          resolvedAcc = res.account;
          targetId = res.account.userId;
          unresolvedByRaw.delete(rawId);
          unresolvedByRaw.delete(targetId);
        }
      }
      const nextRec = {
        ...m,
        userId: targetId,
        accountType: resolvedAcc?.accountType || m.accountType || (targetId.startsWith("admin:") ? "admin" : "user"),
        fullName: resolvedAcc?.fullName || m.fullName || "",
        username: resolvedAcc?.username || m.username || "",
        phone: resolvedAcc?.phone || m.phone || "",
        legacyRawId: targetId !== rawId ? (m.legacyRawId || rawId) : (m.legacyRawId || ""),
      };
      if (targetId !== rawId) {
        report.remappedToCanonical.push({ rawId, canonicalUserId: targetId, source: "members" });
      } else {
        report.alreadyStructured.push({ userId: targetId, status: nextRec.status || "ACTIVE" });
      }
      upsertMember(nextRec);
    }
  }

  // 3. Collect legacy `authorizedUserIds` (plus optional `chatRooms` memberIds during migration)
  const legacyEntries = [];
  if (Array.isArray(cfg.authorizedUserIds)) {
    for (const raw of cfg.authorizedUserIds) {
      const clean = String(raw || "").trim();
      if (clean) legacyEntries.push({ rawId: clean, source: "authorizedUserIds" });
    }
  }
  if (includeRoomMemberIds && Array.isArray(state?.chatRooms)) {
    for (const room of state.chatRooms) {
      if (!isTeamForumRoom(room?.id, room)) continue;
      if (Array.isArray(room?.memberIds)) {
        for (const raw of room.memberIds) {
          const clean = String(raw || "").trim();
          if (clean) legacyEntries.push({ rawId: clean, source: `chatRoom:${room.id}` });
        }
      }
    }
  }

  const seenLegacy = new Set();
  for (const { rawId, source } of legacyEntries) {
    if (seenLegacy.has(rawId)) continue;
    seenLegacy.add(rawId);

    if (!state) {
      if (!memberById.has(rawId)) {
        upsertMember({
          userId: rawId,
          accountType: rawId.startsWith("admin:") ? "admin" : "user",
          status: "ACTIVE",
          grantedAtMs: Number(cfg.updatedAtMs) || nowMs,
          grantedBy: String(cfg.updatedBy || "legacy").trim(),
          updatedAtMs: Number(cfg.updatedAtMs) || nowMs,
          updatedBy: String(cfg.updatedBy || "legacy").trim(),
          legacyRawId: rawId,
          _fromLegacyArray: true,
        });
      }
      continue;
    }

    const res = resolveCanonicalAccount(state, rawId, {
      normalizePhone,
      normalizeUsername,
      includeDeleted: true,
      isPrimaryOwnerUser,
      isPrimaryOwnerAdmin,
    });

    if (!res.ok) {
      if (res.reason === "AMBIGUOUS") {
        report.ambiguous.push({ rawId, source, candidates: res.candidates.map((c) => c.userId) });
        pushUnresolved(rawId, source, "AMBIGUOUS", res.candidates);
      } else {
        report.unresolved.push({ rawId, source });
        pushUnresolved(rawId, source, "NOT_FOUND");
      }
      continue;
    }

    const acc = res.account;
    unresolvedByRaw.delete(rawId);
    unresolvedByRaw.delete(acc.userId);

    // Never re-grant a soft-deleted or revoked account during migration.
    if (acc.isDeleted || acc.isRevoked) {
      report.revokedOrDeletedAccounts.push({
        rawId,
        canonicalUserId: acc.userId,
        source,
        isDeleted: acc.isDeleted,
        isRevoked: acc.isRevoked,
      });
      if (!memberById.has(acc.userId)) {
        upsertMember({
          userId: acc.userId,
          accountType: acc.accountType,
          fullName: acc.fullName,
          username: acc.username,
          phone: acc.phone,
          status: "REVOKED",
          grantedAtMs: Number(cfg.updatedAtMs) || nowMs,
          grantedBy: String(cfg.updatedBy || "legacy").trim(),
          updatedAtMs: nowMs,
          updatedBy: "system_migration",
          revokedAtMs: nowMs,
          revokedBy: "system_migration",
          reason: "حساب در زمان مهاجرت غیرفعال یا حذف شده بود.",
          legacyRawId: rawId,
          history: [
            {
              action: "MIGRATE_REVOKED_ACCOUNT",
              atMs: nowMs,
              by: "system_migration",
              fromStatus: "LEGACY",
              toStatus: "REVOKED",
              note: rawId,
            },
          ],
          _fromLegacyArray: true,
        });
      }
      continue;
    }

    // If an explicit DISABLED/REVOKED member record already exists, honor it (do not reactivate).
    const existing = memberById.get(acc.userId);
    if (existing) {
      if (rawId !== acc.userId) {
        report.remappedToCanonical.push({ rawId, canonicalUserId: acc.userId, source, mergedIntoExisting: true });
      }
      continue;
    }

    if (rawId === acc.userId) {
      report.alreadyCanonicalActive.push({ userId: acc.userId, source });
    } else {
      report.remappedToCanonical.push({ rawId, canonicalUserId: acc.userId, source });
    }

    upsertMember({
      userId: acc.userId,
      accountType: acc.accountType,
      fullName: acc.fullName,
      username: acc.username,
      phone: acc.phone,
      status: "ACTIVE",
      grantedAtMs: Number(cfg.updatedAtMs) || nowMs,
      grantedBy: String(cfg.updatedBy || "legacy").trim(),
      updatedAtMs: Number(cfg.updatedAtMs) || nowMs,
      updatedBy: String(cfg.updatedBy || "legacy").trim(),
      legacyRawId: rawId !== acc.userId ? rawId : "",
      history: [
        {
          action: "MIGRATE_LEGACY_GRANT",
          atMs: nowMs,
          by: "system_migration",
          fromStatus: "LEGACY",
          toStatus: "ACTIVE",
          note: rawId !== acc.userId ? `remapped:${rawId}` : "canonical",
        },
      ],
      _fromLegacyArray: true,
    });
  }

  const members = Array.from(memberById.values()).map((m) => {
    const clean = { ...m };
    delete clean._fromLegacyArray;
    return clean;
  });

  // Sort: ACTIVE first, then DISABLED, then REVOKED; newest update first within status.
  const statusOrder = { ACTIVE: 0, DISABLED: 1, REVOKED: 2 };
  members.sort((a, b) => {
    const diff = (statusOrder[a.status] ?? 9) - (statusOrder[b.status] ?? 9);
    if (diff !== 0) return diff;
    return (Number(b.updatedAtMs) || 0) - (Number(a.updatedAtMs) || 0);
  });

  const authorizedUserIds = members
    .filter((m) => m.status === "ACTIVE")
    .map((m) => m.userId);

  // Preserve previously-unmigrated raw IDs ONLY in `unresolvedLegacyIds` (not in `authorizedUserIds`)
  // so bogus/stale strings never masquerade as active authorized users.
  const unresolvedLegacyIds = Array.from(unresolvedByRaw.values());

  return {
    config: {
      schemaVersion: 2,
      authorizedUserIds,
      members,
      unresolvedLegacyIds,
      updatedBy: String(cfg.updatedBy || "").trim(),
      updatedAtMs: Number(cfg.updatedAtMs) || nowMs,
    },
    report,
  };
}

/**
 * Searches real accounts in `state.users` and `state.admins` by exact/partial
 * phone number, username (with or without `@`), or userId.
 * Never returns sensitive credentials (password hashes, tokens, national IDs).
 */
export function lookupTeamForumCandidateUsers(state, rawQuery, {
  normalizePhone = defaultNormalizePhone,
  normalizeUsername = defaultNormalizeUsername,
  members = [],
  limit = 15,
  isPrimaryOwnerUser = () => false,
  isPrimaryOwnerAdmin = () => false,
} = {}) {
  const query = normalizeTextQuery(rawQuery);
  if (!query || query.length < 2) return [];

  const lower = query.toLowerCase();
  const normUser = normalizeUsername(query);
  const normPhone = normalizePhone(query);
  const digitsOnly = query.replace(/\D/g, "");
  const hasAdminPrefix = lower.startsWith("admin:");
  const adminPart = hasAdminPrefix ? lower.slice(6).trim() : "";

  const memberStatusMap = new Map();
  for (const m of members) {
    if (m?.userId) memberStatusMap.set(String(m.userId).trim().toLowerCase(), m);
  }

  const results = new Map();
  const addCandidate = (entry, score) => {
    const key = entry.userId.toLowerCase();
    const prev = results.get(key);
    if (!prev || score > prev.score) {
      results.set(key, { entry, score });
    }
  };

  const toSafeCandidate = (acc) => {
    const existingMember = memberStatusMap.get(acc.userId.toLowerCase()) || null;
    return {
      userId: acc.userId,
      accountType: acc.accountType,
      fullName: acc.fullName,
      username: acc.username,
      phone: acc.phone,
      role: acc.role,
      isRevoked: Boolean(acc.isRevoked),
      isPrimaryOwner: Boolean(acc.isPrimaryOwner),
      hasImplicitRoleAccess: Boolean(acc.hasImplicitRoleAccess),
      currentForumStatus: existingMember ? existingMember.status : "NONE",
    };
  };

  const users = Object.values(state?.users || {});
  const admins = Object.values(state?.admins || {});

  for (const u of users) {
    if (!u || !u.userId || u.isDeleted) continue;
    if (hasAdminPrefix) continue;
    const uId = String(u.userId).trim();
    const uIdLower = uId.toLowerCase();
    const uPublic = normalizeUsername(u.publicUsername || "");
    const uUsername = normalizeUsername(u.username || "");
    const uPhone = normalizePhone(u.phone || "");

    let score = 0;
    if (uIdLower === lower) score = 100;
    else if (normPhone && normPhone.length >= 10 && uPhone === normPhone) score = 98;
    else if (normUser && (uPublic === normUser || uUsername === normUser)) score = 96;
    else if (uIdLower.includes(lower)) score = 70;
    else if (digitsOnly.length >= 4 && uPhone.includes(digitsOnly)) score = 68;
    else if (normUser.length >= 2 && ((uPublic && uPublic.includes(normUser)) || (uUsername && uUsername.includes(normUser)))) score = 65;

    if (score > 0) {
      const primary = Boolean(isPrimaryOwnerUser(u));
      addCandidate(
        toSafeCandidate({
          userId: uId,
          accountType: "user",
          fullName: buildUserFullName(u),
          username: String(u.publicUsername || u.username || "").trim(),
          phone: String(u.phone || "").trim(),
          role: String(u.role || "USER").trim(),
          isRevoked: isUserInactiveOrDeleted(u),
          isPrimaryOwner: primary,
          hasImplicitRoleAccess: hasImplicitTeamForumRoleAccess({
            accountType: "user",
            role: u.role,
            phoneVerified: u.phoneVerified,
            isPrimaryOwner: primary,
          }),
        }),
        score
      );
    }
  }

  for (const a of admins) {
    if (!a || !a.username || a.isDeleted) continue;
    const uname = String(a.username).trim().toLowerCase();
    const aPublic = normalizeUsername(a.publicUsername || "");
    const aPhone = normalizePhone(a.phone || "");
    const stableId = String(a.id || a.stableId || "").trim().toLowerCase();

    let score = 0;
    if (hasAdminPrefix) {
      if (uname === adminPart) score = 100;
      else if (adminPart && uname.includes(adminPart)) score = 70;
    } else {
      if (stableId && stableId === lower) score = 100;
      else if (normPhone && normPhone.length >= 10 && aPhone === normPhone) score = 98;
      else if (normUser && (uname === normUser || (aPublic && aPublic === normUser))) score = 96;
      else if (digitsOnly.length >= 4 && aPhone.includes(digitsOnly)) score = 68;
      else if (normUser.length >= 2 && (uname.includes(normUser) || (aPublic && aPublic.includes(normUser)))) score = 65;
    }

    if (score > 0) {
      const linked = users.find((u) => {
        if (!u || u.isDeleted) return false;
        if (aPhone && aPhone.length >= 10 && normalizePhone(u.phone || "") === aPhone) return true;
        if (a.linkedUserId && String(u.userId || "").trim().toLowerCase() === String(a.linkedUserId).trim().toLowerCase()) return true;
        return false;
      }) || null;
      const canonicalId = linked?.userId ? String(linked.userId).trim() : `admin:${uname}`;
      const primary = Boolean(isPrimaryOwnerAdmin(a) || (linked && isPrimaryOwnerUser(linked)));
      addCandidate(
        toSafeCandidate({
          userId: canonicalId,
          accountType: linked?.userId ? "user" : "admin",
          fullName: buildAdminFullName(a) || (linked ? buildUserFullName(linked) : uname),
          username: String(a.publicUsername || linked?.publicUsername || a.username || "").trim(),
          phone: String(a.phone || linked?.phone || "").trim(),
          role: String(a.role || "Admin").trim(),
          isRevoked: isAdminInactiveOrDeleted(a) || (linked ? isUserInactiveOrDeleted(linked) : false),
          isPrimaryOwner: primary,
          hasImplicitRoleAccess: hasImplicitTeamForumRoleAccess({
            accountType: "admin",
            role: a.role,
            phoneVerified: true,
            isPrimaryOwner: primary,
          }),
        }),
        score
      );
    }
  }

  return Array.from(results.values())
    .sort((a, b) => {
      if (b.score !== a.score) return b.score - a.score;
      return a.entry.userId.localeCompare(b.entry.userId);
    })
    .slice(0, Math.max(1, Math.min(50, limit)))
    .map((x) => x.entry);
}

export function applyTeamForumMemberAction({
  members = [],
  account,
  action,
  actorUsername = "admin",
  reason = "",
  nowMs = Date.now(),
}) {
  const cleanAction = String(action || "").trim().toUpperCase();
  const normalizedAction = cleanAction === "REENABLE" ? "ENABLE" : cleanAction;
  if (!["GRANT", "DISABLE", "ENABLE", "REVOKE"].includes(normalizedAction)) {
    return { ok: false, status: 400, code: "INVALID_ACTION", message: "عملیات انتخاب‌شده معتبر نیست." };
  }
  const cleanReason = String(reason || "").trim().slice(0, 300);
  const nextMembers = members.map((m) => ({
    ...m,
    history: Array.isArray(m.history) ? [...m.history] : [],
  }));
  const idx = nextMembers.findIndex(
    (m) => String(m.userId || "").trim().toLowerCase() === account.userId.toLowerCase()
  );
  const existing = idx >= 0 ? nextMembers[idx] : null;
  const fromStatus = existing ? existing.status : "NONE";

  if ((normalizedAction === "DISABLE" || normalizedAction === "REVOKE") && account.isPrimaryOwner) {
    return {
      ok: false,
      status: 403,
      code: "PRIMARY_OWNER_PROTECTED",
      message: "دسترسی مالک اصلی به تالار هم‌اندیشی و مدیریت قابل غیرفعال‌سازی یا لغو نیست.",
    };
  }
  if ((normalizedAction === "GRANT" || normalizedAction === "ENABLE") && (account.isDeleted || account.isRevoked)) {
    return {
      ok: false,
      status: 400,
      code: "ACCOUNT_INACTIVE",
      message: "این حساب کاربری غیرفعال یا لغو شده است و امکان اعطای دسترسی تالار وجود ندارد.",
    };
  }

  let toStatus = fromStatus;
  let auditAction = "UPDATE_TEAM_FORUM_ACCESS";
  if (normalizedAction === "GRANT") {
    toStatus = "ACTIVE";
    auditAction = "GRANT_TEAM_FORUM_ACCESS";
  } else if (normalizedAction === "ENABLE") {
    toStatus = "ACTIVE";
    auditAction = "ENABLE_TEAM_FORUM_ACCESS";
  } else if (normalizedAction === "DISABLE") {
    toStatus = "DISABLED";
    auditAction = "DISABLE_TEAM_FORUM_ACCESS";
  } else if (normalizedAction === "REVOKE") {
    toStatus = "REVOKED";
    auditAction = "REVOKE_TEAM_FORUM_ACCESS";
  }

  const baseRecord = existing || {
    userId: account.userId,
    accountType: account.accountType,
    fullName: account.fullName,
    username: account.username,
    phone: account.phone,
    status: toStatus,
    grantedAtMs: toStatus === "ACTIVE" ? nowMs : 0,
    grantedBy: toStatus === "ACTIVE" ? actorUsername : "",
    updatedAtMs: nowMs,
    updatedBy: actorUsername,
    disabledAtMs: null,
    disabledBy: "",
    revokedAtMs: null,
    revokedBy: "",
    reason: "",
    legacyRawId: "",
    history: [],
  };

  baseRecord.userId = account.userId;
  baseRecord.accountType = account.accountType;
  baseRecord.fullName = account.fullName || baseRecord.fullName;
  baseRecord.username = account.username || baseRecord.username;
  baseRecord.phone = account.phone || baseRecord.phone;
  baseRecord.status = toStatus;
  baseRecord.updatedAtMs = nowMs;
  baseRecord.updatedBy = actorUsername;
  if (cleanReason) baseRecord.reason = cleanReason;

  if (toStatus === "ACTIVE") {
    if (!baseRecord.grantedAtMs || fromStatus === "REVOKED" || fromStatus === "NONE") {
      baseRecord.grantedAtMs = nowMs;
      baseRecord.grantedBy = actorUsername;
    }
    baseRecord.disabledAtMs = null;
    baseRecord.disabledBy = "";
    baseRecord.revokedAtMs = null;
    baseRecord.revokedBy = "";
  } else if (toStatus === "DISABLED") {
    baseRecord.disabledAtMs = nowMs;
    baseRecord.disabledBy = actorUsername;
  } else if (toStatus === "REVOKED") {
    baseRecord.revokedAtMs = nowMs;
    baseRecord.revokedBy = actorUsername;
  }

  baseRecord.history.push({
    action: normalizedAction,
    atMs: nowMs,
    by: actorUsername,
    fromStatus,
    toStatus,
    ...(cleanReason ? { note: cleanReason } : {}),
  });
  if (baseRecord.history.length > MAX_HISTORY_ENTRIES) {
    baseRecord.history = baseRecord.history.slice(-MAX_HISTORY_ENTRIES);
  }

  if (idx >= 0) nextMembers[idx] = baseRecord;
  else nextMembers.unshift(baseRecord);

  const statusOrder = { ACTIVE: 0, DISABLED: 1, REVOKED: 2 };
  nextMembers.sort((a, b) => {
    const diff = (statusOrder[a.status] ?? 9) - (statusOrder[b.status] ?? 9);
    if (diff !== 0) return diff;
    return (Number(b.updatedAtMs) || 0) - (Number(a.updatedAtMs) || 0);
  });

  const authorizedUserIds = nextMembers.filter((m) => m.status === "ACTIVE").map((m) => m.userId);

  return {
    ok: true,
    members: nextMembers,
    authorizedUserIds,
    member: baseRecord,
    fromStatus,
    toStatus,
    action: normalizedAction,
    auditAction,
  };
}

export function enrichTeamForumMemberRecord(record, state, opts = {}) {
  if (!record || !record.userId) return null;
  let live = null;
  if (state) {
    const res = resolveCanonicalAccount(state, record.userId, { ...opts, includeDeleted: true });
    if (res.ok) live = res.account;
  }
  return {
    userId: record.userId,
    accountType: live?.accountType || record.accountType || "user",
    fullName: live?.fullName || record.fullName || "",
    username: live?.username || record.username || "",
    phone: live?.phone || record.phone || "",
    role: live?.role || "",
    accountRevoked: Boolean(live?.isRevoked),
    accountDeleted: Boolean(live?.isDeleted),
    isPrimaryOwner: Boolean(live?.isPrimaryOwner),
    status: record.status || "ACTIVE",
    grantedAtMs: Number(record.grantedAtMs) || 0,
    grantedBy: record.grantedBy || "",
    updatedAtMs: Number(record.updatedAtMs) || 0,
    updatedBy: record.updatedBy || "",
    disabledAtMs: record.disabledAtMs || null,
    disabledBy: record.disabledBy || "",
    revokedAtMs: record.revokedAtMs || null,
    revokedBy: record.revokedBy || "",
    reason: record.reason || "",
  };
}
