#!/usr/bin/env node
import fs from "node:fs";
import path from "node:path";

const NATIONAL_ID_KEYS = [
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

const NESTED_SNAPSHOT_KEYS = [
  "profileMeta",
  "applicantProfileSnapshot",
  "profileSnapshot",
  "payloadSnapshot",
];

const MAP_BUCKETS = ["users", "admins", "deletedAdmins"];
const ARRAY_BUCKETS = [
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
];

function createEmptyStats() {
  return {
    users: 0,
    admins: 0,
    deletedAdmins: 0,
    identityChangeRequests: 0,
    recoveryRequests: 0,
    requests: 0,
    unifiedMembershipRequests: 0,
    sectionMemberships: 0,
    suggestions: 0,
    eventRegistrations: 0,
    eventPerformerApplications: 0,
    auditLogs: 0,
    unifiedMembershipAuditLogs: 0,
    centralRequestAuditLogs: 0,
    btmoRequests: 0,
    btmoSyncLogs: 0,
    atlasRestrictedIdentities: 0,
    profileMeta: 0,
    totalFields: 0,
  };
}

function processRecord(record, bucket, stats, mutate) {
  if (!record || typeof record !== "object" || Array.isArray(record)) return;
  for (const key of NATIONAL_ID_KEYS) {
    if (Object.prototype.hasOwnProperty.call(record, key)) {
      if (mutate) delete record[key];
      stats[bucket] = (stats[bucket] || 0) + 1;
      stats.totalFields += 1;
    }
  }
  for (const nestedKey of NESTED_SNAPSHOT_KEYS) {
    const nested = record[nestedKey];
    if (nested && typeof nested === "object" && !Array.isArray(nested)) {
      for (const key of NATIONAL_ID_KEYS) {
        if (Object.prototype.hasOwnProperty.call(nested, key)) {
          if (mutate) delete nested[key];
          stats.profileMeta += 1;
          stats.totalFields += 1;
        }
      }
    }
  }
}

function scanOrPurge(state, mutate) {
  const stats = createEmptyStats();
  if (!state || typeof state !== "object") return stats;

  for (const mapKey of MAP_BUCKETS) {
    const mapObj = state[mapKey];
    if (mapObj && typeof mapObj === "object" && !Array.isArray(mapObj)) {
      for (const rec of Object.values(mapObj)) processRecord(rec, mapKey, stats, mutate);
    }
  }

  for (const arrKey of ARRAY_BUCKETS) {
    const arr = state[arrKey];
    if (Array.isArray(arr)) {
      for (const rec of arr) processRecord(rec, arrKey, stats, mutate);
    }
  }

  if (Array.isArray(state.portalConfig?.mok_event_registrations)) {
    for (const rec of state.portalConfig.mok_event_registrations) {
      processRecord(rec, "eventRegistrations", stats, mutate);
    }
  }

  if (
    state.atlasRestrictedIdentities &&
    typeof state.atlasRestrictedIdentities === "object" &&
    !Array.isArray(state.atlasRestrictedIdentities)
  ) {
    const count = Object.keys(state.atlasRestrictedIdentities).length;
    stats.atlasRestrictedIdentities = count;
    stats.totalFields += count;
    if (mutate) delete state.atlasRestrictedIdentities;
  }

  return stats;
}

export function collectNationalIdStats(state) {
  return scanOrPurge(state, false);
}

export function purgeNationalIdFromState(state) {
  const clone = structuredClone(state);
  const removed = scanOrPurge(clone, true);
  return { cleanedState: clone, removed };
}

function writeAtomicJson(targetPath, data) {
  const dir = path.dirname(targetPath);
  fs.mkdirSync(dir, { recursive: true });
  const tmpPath = `${targetPath}.tmp-${process.pid}-${Date.now()}`;
  fs.writeFileSync(tmpPath, `${JSON.stringify(data, null, 2)}\n`, { mode: 0o600 });
  fs.renameSync(tmpPath, targetPath);
}

export function runPurgeCli(argv = process.argv.slice(2)) {
  let storePath = process.env.ADMIN_AUTH_STORE_PATH || "data/admin-auth-store.json";
  let apply = false;
  let rollbackPath = "";

  for (let i = 0; i < argv.length; i += 1) {
    const arg = argv[i];
    if (arg === "--store" && argv[i + 1]) {
      storePath = argv[++i];
    } else if (arg === "--apply") {
      apply = true;
    } else if (arg === "--rollback" && argv[i + 1]) {
      rollbackPath = argv[++i];
    }
  }

  const resolvedStore = path.resolve(storePath);
  if (rollbackPath) {
    const resolvedBackup = path.resolve(rollbackPath);
    if (!fs.existsSync(resolvedBackup)) {
      return { ok: false, error: `Backup file not found: ${resolvedBackup}` };
    }
    const backupData = JSON.parse(fs.readFileSync(resolvedBackup, "utf8"));
    let preRollbackBackup = "";
    if (fs.existsSync(resolvedStore)) {
      const ts = new Date().toISOString().replace(/[:.]/g, "-");
      preRollbackBackup = `${resolvedStore}.pre-rollback-${ts}.bak.json`;
      fs.copyFileSync(resolvedStore, preRollbackBackup);
      fs.chmodSync(preRollbackBackup, 0o600);
    }
    writeAtomicJson(resolvedStore, backupData);
    return {
      ok: true,
      mode: "rollback",
      storePath: resolvedStore,
      restoredFrom: resolvedBackup,
      preRollbackBackup,
    };
  }

  if (!fs.existsSync(resolvedStore)) {
    return {
      ok: true,
      mode: apply ? "apply" : "dry-run",
      storePath: resolvedStore,
      exists: false,
      counts: collectNationalIdStats({}),
      removed: null,
      backupPath: "",
    };
  }

  const parsed = JSON.parse(fs.readFileSync(resolvedStore, "utf8"));
  const counts = collectNationalIdStats(parsed);

  if (!apply) {
    return {
      ok: true,
      mode: "dry-run",
      storePath: resolvedStore,
      exists: true,
      counts,
      removed: null,
      backupPath: "",
    };
  }

  let backupPath = "";
  if (counts.totalFields > 0 || Object.prototype.hasOwnProperty.call(parsed, "atlasRestrictedIdentities")) {
    const ts = new Date().toISOString().replace(/[:.]/g, "-");
    backupPath = `${resolvedStore}.pre-nid-purge-${ts}.bak.json`;
    fs.copyFileSync(resolvedStore, backupPath);
    fs.chmodSync(backupPath, 0o600);
    const { cleanedState, removed } = purgeNationalIdFromState(parsed);
    writeAtomicJson(resolvedStore, cleanedState);
    return {
      ok: true,
      mode: "apply",
      storePath: resolvedStore,
      exists: true,
      counts,
      removed,
      backupPath,
    };
  }

  return {
    ok: true,
    mode: "apply",
    storePath: resolvedStore,
    exists: true,
    counts,
    removed: counts,
    backupPath: "",
  };
}

const isDirectRun =
  process.argv[1] && path.resolve(process.argv[1]) === path.resolve(new URL(import.meta.url).pathname);

if (isDirectRun) {
  const result = runPurgeCli();
  console.log(JSON.stringify(result, null, 2));
  process.exit(result.ok ? 0 : 1);
}
