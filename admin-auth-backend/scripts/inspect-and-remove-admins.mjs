#!/usr/bin/env node
import fs from "node:fs";
import path from "node:path";
import { fileURLToPath } from "node:url";

const PRIMARY_OWNER_PHONE = "09189282867";

function normalizeIdentifier(raw) {
  return String(raw || "").trim().toLowerCase();
}

function parseArgs(argv) {
  const args = {
    storePath:
      process.env.ADMIN_STORE_PATH ||
      (process.env.MOK_STORAGE_DIR
        ? path.join(process.env.MOK_STORAGE_DIR, "admin-auth-store.json")
        : "./data/admin-auth-store.json"),
    targets: [],
    apply: false,
    allowDesignated: false,
  };
  for (let i = 0; i < argv.length; i++) {
    const token = argv[i];
    if (token === "--apply") {
      args.apply = true;
    } else if (token === "--dry-run") {
      args.apply = false;
    } else if (token === "--allow-designated") {
      args.allowDesignated = true;
    } else if (token === "--store" && argv[i + 1]) {
      args.storePath = argv[++i];
    } else if (token.startsWith("--store=")) {
      args.storePath = token.slice("--store=".length);
    } else if (token === "--target" && argv[i + 1]) {
      args.targets.push(argv[++i]);
    } else if (token.startsWith("--target=")) {
      args.targets.push(token.slice("--target=".length));
    }
  }
  return args;
}

function collectAdminEntries(store) {
  const admins = store && typeof store.admins === "object" && store.admins ? store.admins : {};
  return Object.entries(admins).map(([key, record]) => {
    const safe = record && typeof record === "object" ? record : {};
    return {
      storeKey: key,
      id: String(safe.id || ""),
      username: String(safe.username || key),
      phone: String(safe.phone || ""),
      displayTitle: String(safe.displayTitle || safe.fullName || safe.name || ""),
      role: String(safe.role || ""),
      isPrimaryOwner:
        safe.isPrimaryOwner === true ||
        normalizeIdentifier(safe.phone) === PRIMARY_OWNER_PHONE,
    };
  });
}

function matchesExactTarget(entry, rawTarget) {
  const clean = normalizeIdentifier(rawTarget);
  if (!clean) return false;
  const candidates = [
    entry.storeKey,
    entry.id,
    entry.username,
    entry.phone,
  ].map(normalizeIdentifier);
  return candidates.includes(clean);
}

/**
 * Safely audits and optionally removes ONLY explicitly confirmed admin records
 * from a JSON store file. Defaults to dry-run and creates a chmod 0600 backup
 * before writing when apply=true.
 */
export function inspectAndRemoveAdmins({
  storePath,
  targets = [],
  apply = false,
  allowDesignated = false,
}) {
  const resolvedPath = path.resolve(String(storePath || "").trim());
  if (!resolvedPath || !fs.existsSync(resolvedPath)) {
    return {
      ok: false,
      error: "STORE_NOT_FOUND",
      storePath: resolvedPath,
      message: "Store file does not exist; pass --store <path> or set ADMIN_STORE_PATH.",
    };
  }

  let store;
  try {
    store = JSON.parse(fs.readFileSync(resolvedPath, "utf8"));
  } catch (err) {
    return {
      ok: false,
      error: "INVALID_STORE_JSON",
      storePath: resolvedPath,
      message: `Failed to parse store JSON: ${err?.message || String(err)}`,
    };
  }

  const allAdmins = collectAdminEntries(store);
  const cleanTargets = [...new Set(targets.map((t) => String(t || "").trim()).filter(Boolean))];

  if (cleanTargets.length === 0) {
    return {
      ok: true,
      mode: "INSPECT_ONLY",
      storePath: resolvedPath,
      totalAdmins: allAdmins.length,
      admins: allAdmins,
      matchedCount: 0,
      removedCount: 0,
      backupPath: null,
    };
  }

  const matchedKeys = new Set();
  const matched = [];
  const protectedHits = [];
  const targetMatchMap = {};

  for (const target of cleanTargets) {
    const hits = allAdmins.filter((entry) => matchesExactTarget(entry, target));
    targetMatchMap[target] = hits.map((h) => ({
      storeKey: h.storeKey,
      id: h.id,
      username: h.username,
      phone: h.phone,
      displayTitle: h.displayTitle,
      role: h.role,
    }));
    for (const hit of hits) {
      if (hit.isPrimaryOwner) {
        protectedHits.push({ target, storeKey: hit.storeKey, reason: "PRIMARY_OWNER_PROTECTED" });
        continue;
      }
      if (hit.phone === "09183596901" && !allowDesignated) {
        protectedHits.push({ target, storeKey: hit.storeKey, reason: "DESIGNATED_ACCOUNT_REQUIRES_FLAG" });
        continue;
      }
      if (!matchedKeys.has(hit.storeKey)) {
        matchedKeys.add(hit.storeKey);
        matched.push(hit);
      }
    }
  }

  const allHitKeys = new Set();
  for (const target of cleanTargets) {
    for (const h of targetMatchMap[target] || []) {
      allHitKeys.add(h.storeKey);
    }
  }
  const distinctTargetsWithHits = cleanTargets.filter((t) => (targetMatchMap[t] || []).length > 0).length;
  const duplicateViewDetected =
    distinctTargetsWithHits > 1 && allHitKeys.size < distinctTargetsWithHits;

  if (!apply || matched.length === 0) {
    return {
      ok: true,
      mode: apply ? "APPLY_NO_CHANGES" : "DRY_RUN",
      storePath: resolvedPath,
      totalAdmins: allAdmins.length,
      targetMatchMap,
      duplicateViewDetected,
      protectedHits,
      matchedCount: matched.length,
      matched,
      removedCount: 0,
      sessionsRevoked: 0,
      ticketsUnassigned: 0,
      backupPath: null,
    };
  }

  const stamp = new Date().toISOString().replace(/[:.]/g, "-");
  const backupPath = `${resolvedPath}.bak.${stamp}`;
  fs.copyFileSync(resolvedPath, backupPath);
  try {
    fs.chmodSync(backupPath, 0o600);
  } catch {}

  const removedUsernames = new Set(matched.map((m) => normalizeIdentifier(m.username)));
  const removedIds = new Set(matched.map((m) => normalizeIdentifier(m.id)).filter(Boolean));
  const removedKeys = new Set(matched.map((m) => m.storeKey));

  for (const key of removedKeys) {
    delete store.admins[key];
  }

  let sessionsRevoked = 0;
  if (store.sessions && typeof store.sessions === "object") {
    for (const [sid, sess] of Object.entries(store.sessions)) {
      const sUser = normalizeIdentifier(sess?.username || sess?.adminUsername);
      const sId = normalizeIdentifier(sess?.userId || sess?.adminId);
      if (removedUsernames.has(sUser) || (sId && removedIds.has(sId))) {
        delete store.sessions[sid];
        sessionsRevoked += 1;
      }
    }
  }

  if (store.refreshTokens && typeof store.refreshTokens === "object") {
    for (const [tid, tok] of Object.entries(store.refreshTokens)) {
      const tUser = normalizeIdentifier(tok?.username || tok?.adminUsername);
      const tId = normalizeIdentifier(tok?.userId || tok?.adminId);
      if (removedUsernames.has(tUser) || (tId && removedIds.has(tId))) {
        delete store.refreshTokens[tid];
      }
    }
  }

  let ticketsUnassigned = 0;
  if (Array.isArray(store.tickets)) {
    for (const ticket of store.tickets) {
      const assigned = normalizeIdentifier(ticket?.assignedAdminUsername);
      if (assigned && removedUsernames.has(assigned)) {
        ticket.assignedAdminUsername = "";
        ticket.assignedAdminTitle = "";
        ticketsUnassigned += 1;
      }
    }
  }

  if (!Array.isArray(store.auditLogs)) {
    store.auditLogs = [];
  }
  store.auditLogs.push({
    id: `audit_admin_cleanup_${Date.now()}`,
    action: "ADMIN_EXPLICIT_CLEANUP",
    actor: "operator_script",
    removedStoreKeys: [...removedKeys],
    removedUsernames: [...removedUsernames],
    sessionsRevoked,
    ticketsUnassigned,
    createdAt: new Date().toISOString(),
  });

  const tmpWritePath = `${resolvedPath}.tmp.${process.pid}`;
  fs.writeFileSync(tmpWritePath, JSON.stringify(store, null, 2), "utf8");
  fs.renameSync(tmpWritePath, resolvedPath);

  return {
    ok: true,
    mode: "APPLIED",
    storePath: resolvedPath,
    backupPath,
    totalAdminsBefore: allAdmins.length,
    totalAdminsAfter: collectAdminEntries(store).length,
    targetMatchMap,
    duplicateViewDetected,
    protectedHits,
    removedCount: matched.length,
    removed: matched,
    sessionsRevoked,
    ticketsUnassigned,
  };
}

const isMain =
  process.argv[1] &&
  path.resolve(process.argv[1]) === path.resolve(fileURLToPath(import.meta.url));
if (isMain) {
  const parsed = parseArgs(process.argv.slice(2));
  const outcome = inspectAndRemoveAdmins(parsed);
  process.stdout.write(`${JSON.stringify(outcome, null, 2)}\n`);
  process.exit(outcome.ok ? 0 : 1);
}
