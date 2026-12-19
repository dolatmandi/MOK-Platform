#!/usr/bin/env node
import fs from "node:fs";
import path from "node:path";

const LEGACY_WORKSHOP_IDS = new Set([
  "ws_ensemble_kermanshah",
  "ws_free_rhythm_kermanshah",
  "ws_sound_production",
  "ws_paid_arrangement",
]);

function parseArgs(argv) {
  let storePath = "";
  let backupDir = "";
  let mode = "all"; // "all" removes all current workshops per Mission 1; "legacy" removes only known legacy IDs
  for (let i = 2; i < argv.length; i++) {
    const arg = argv[i];
    if (arg === "--store" && argv[i + 1]) {
      storePath = argv[++i];
    } else if (arg === "--backup-dir" && argv[i + 1]) {
      backupDir = argv[++i];
    } else if (arg === "--mode" && argv[i + 1]) {
      mode = argv[++i];
    }
  }
  if (!storePath) {
    storePath = path.resolve(process.cwd(), "data", "admin-auth-store.json");
  } else {
    storePath = path.resolve(process.cwd(), storePath);
  }
  return { storePath, backupDir: backupDir ? path.resolve(process.cwd(), backupDir) : "", mode };
}

export function runWorkshopPurgeMigration({ storePath, backupDir = "", mode = "all", nowMs = Date.now() }) {
  if (!fs.existsSync(storePath)) {
    throw new Error(`Store file not found: ${storePath}`);
  }
  const raw = fs.readFileSync(storePath, "utf8");
  const state = JSON.parse(raw);

  const safeStamp = new Date(nowMs).toISOString().replace(/[:.]/g, "-");
  const targetBackupDir = backupDir || path.join(path.dirname(storePath), "backups");
  fs.mkdirSync(targetBackupDir, { recursive: true });
  const backupPath = path.join(targetBackupDir, `${path.basename(storePath, ".json")}.pre-workshop-purge-${safeStamp}.json`);
  fs.writeFileSync(backupPath, raw, "utf8");

  if (!state.cmsItems || typeof state.cmsItems !== "object") {
    state.cmsItems = {};
  }
  const existingWorkshops = Array.isArray(state.cmsItems.workshops) ? state.cmsItems.workshops : [];
  const removedWorkshops = [];
  const keptWorkshops = [];

  for (const ws of existingWorkshops) {
    const id = String(ws?.id || "").trim();
    const shouldRemove = mode === "legacy" ? LEGACY_WORKSHOP_IDS.has(id) : true;
    if (shouldRemove) {
      removedWorkshops.push({ id, title: String(ws?.title || "") });
    } else {
      keptWorkshops.push(ws);
    }
  }

  state.cmsItems.workshops = keptWorkshops;

  // Preserve financial records, user accounts, and unrelated requests.
  // Only mark workshop-specific pending registrations as cancelled/orphaned if referencing a removed ID (non-destructive audit).
  const removedIds = new Set(removedWorkshops.map((w) => w.id).filter(Boolean));
  let flaggedRequestsCount = 0;
  if (Array.isArray(state.requests)) {
    for (const req of state.requests) {
      const targetId = String(req?.workshopId || req?.targetId || "").trim();
      const type = String(req?.type || "").toUpperCase();
      if (type.includes("WORKSHOP") && (removedIds.has(targetId) || (mode === "all" && targetId))) {
        req.archivedByWorkshopPurge = true;
        flaggedRequestsCount++;
      }
    }
  }

  if (!state.portalConfig || typeof state.portalConfig !== "object") {
    state.portalConfig = {};
  }
  state.portalConfig.mok_workshops_migration = {
    version: 1,
    purgedMode: mode,
    purgedAtEpochMs: nowMs,
    removedCount: removedWorkshops.length,
    removedIds: [...removedIds],
    backupFile: path.basename(backupPath),
  };

  if (!Array.isArray(state.auditLogs)) {
    state.auditLogs = [];
  }
  state.auditLogs.unshift({
    id: `audit_ws_purge_${nowMs}`,
    timestamp: new Date(nowMs).toISOString(),
    actorUsername: "system_migration",
    actorRole: "Owner",
    action: "PURGE_LEGACY_WORKSHOPS",
    targetType: "cms_collection",
    targetId: "workshops",
    summary: `حذف ایمن ${removedWorkshops.length} کارگاه قبلی (پشتیبان: ${path.basename(backupPath)}، حفظ کامل داده‌های مالی و کاربران)`,
  });

  const tmpPath = `${storePath}.tmp-${process.pid}-${nowMs}`;
  fs.writeFileSync(tmpPath, JSON.stringify(state, null, 2), "utf8");
  fs.renameSync(tmpPath, storePath);

  return {
    ok: true,
    storePath,
    backupPath,
    removedCount: removedWorkshops.length,
    keptCount: keptWorkshops.length,
    flaggedRequestsCount,
  };
}

const isDirectRun = process.argv[1] && path.resolve(process.argv[1]) === path.resolve(new URL(import.meta.url).pathname);
if (isDirectRun) {
  const args = parseArgs(process.argv);
  const res = runWorkshopPurgeMigration(args);
  console.log(JSON.stringify(res, null, 2));
}
