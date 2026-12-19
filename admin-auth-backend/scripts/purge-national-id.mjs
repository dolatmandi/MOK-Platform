#!/usr/bin/env node
import fs from "node:fs";
import path from "node:path";

const NATIONAL_ID_KEYS = [
  "nationalId",
  "national_id",
  "nationalCode",
  "nationalIdDigest",
];

export function collectNationalIdStats(state) {
  const counts = {
    users: 0,
    admins: 0,
    deletedAdmins: 0,
    identityChangeRequests: 0,
    recoveryRequests: 0,
    profileMeta: 0,
    totalFields: 0,
  };
  if (!state || typeof state !== "object") return counts;

  const inspectRecord = (record, bucket) => {
    if (!record || typeof record !== "object") return;
    for (const key of NATIONAL_ID_KEYS) {
      if (Object.prototype.hasOwnProperty.call(record, key)) {
        counts[bucket] += 1;
        counts.totalFields += 1;
      }
    }
    if (record.profileMeta && typeof record.profileMeta === "object" && !Array.isArray(record.profileMeta)) {
      for (const key of NATIONAL_ID_KEYS) {
        if (Object.prototype.hasOwnProperty.call(record.profileMeta, key)) {
          counts.profileMeta += 1;
          counts.totalFields += 1;
        }
      }
    }
  };

  for (const mapKey of ["users", "admins", "deletedAdmins"]) {
    const mapObj = state[mapKey];
    if (mapObj && typeof mapObj === "object" && !Array.isArray(mapObj)) {
      for (const rec of Object.values(mapObj)) inspectRecord(rec, mapKey);
    }
  }
  for (const arrKey of ["identityChangeRequests", "recoveryRequests"]) {
    const arr = state[arrKey];
    if (Array.isArray(arr)) {
      for (const rec of arr) inspectRecord(rec, arrKey);
    }
  }
  return counts;
}

export function purgeNationalIdFromState(state) {
  const clone = structuredClone(state);
  const removed = {
    users: 0,
    admins: 0,
    deletedAdmins: 0,
    identityChangeRequests: 0,
    recoveryRequests: 0,
    profileMeta: 0,
    totalFields: 0,
  };

  const cleanRecord = (record, bucket) => {
    if (!record || typeof record !== "object") return;
    for (const key of NATIONAL_ID_KEYS) {
      if (Object.prototype.hasOwnProperty.call(record, key)) {
        delete record[key];
        removed[bucket] += 1;
        removed.totalFields += 1;
      }
    }
    if (record.profileMeta && typeof record.profileMeta === "object" && !Array.isArray(record.profileMeta)) {
      for (const key of NATIONAL_ID_KEYS) {
        if (Object.prototype.hasOwnProperty.call(record.profileMeta, key)) {
          delete record.profileMeta[key];
          removed.profileMeta += 1;
          removed.totalFields += 1;
        }
      }
    }
  };

  for (const mapKey of ["users", "admins", "deletedAdmins"]) {
    const mapObj = clone[mapKey];
    if (mapObj && typeof mapObj === "object" && !Array.isArray(mapObj)) {
      for (const rec of Object.values(mapObj)) cleanRecord(rec, mapKey);
    }
  }
  for (const arrKey of ["identityChangeRequests", "recoveryRequests"]) {
    const arr = clone[arrKey];
    if (Array.isArray(arr)) {
      for (const rec of arr) cleanRecord(rec, arrKey);
    }
  }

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
  if (counts.totalFields > 0) {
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
