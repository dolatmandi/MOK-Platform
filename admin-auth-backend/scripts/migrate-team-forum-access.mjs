#!/usr/bin/env node
/**
 * Safe migration script for legacy `mok_team_forum_access` grants.
 *
 * Defaults to `--dry-run` (copies the store into an ephemeral temp directory so
 * the target file is NEVER touched during preview).
 * Pass `--apply` to create a timestamped `0o600` backup first and then migrate
 * legacy `authorizedUserIds` (and any `room_mok_team_forum` / `room_mok_management`
 * `memberIds`) into canonical Schema v2 `members` records.
 *
 * Unresolved or ambiguous legacy entries are NEVER silently deleted; they are
 * preserved under `unresolvedLegacyIds` and listed in the migration report.
 *
 * Usage:
 *   node scripts/migrate-team-forum-access.mjs --store /path/to/admin-auth-store.json --dry-run
 *   node scripts/migrate-team-forum-access.mjs --store /path/to/admin-auth-store.json --apply [--backup-dir /path/to/backups]
 */
import crypto from "node:crypto";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import { fileURLToPath } from "node:url";
import { BtmoAuthService } from "../src/authCore.mjs";

function parseArgs(argv) {
  const args = {
    storePath:
      process.env.ADMIN_STORE_PATH ||
      (process.env.MOK_STORAGE_DIR
        ? path.join(process.env.MOK_STORAGE_DIR, "admin-auth-store.json")
        : "./data/admin-auth-store.json"),
    apply: false,
    backupDir: "",
    includeRoomMemberIds: true,
  };
  for (let i = 0; i < argv.length; i++) {
    const token = argv[i];
    if (token === "--apply") {
      args.apply = true;
    } else if (token === "--dry-run") {
      args.apply = false;
    } else if (token === "--store" && argv[i + 1]) {
      args.storePath = argv[++i];
    } else if (token.startsWith("--store=")) {
      args.storePath = token.slice("--store=".length);
    } else if (token === "--backup-dir" && argv[i + 1]) {
      args.backupDir = argv[++i];
    } else if (token.startsWith("--backup-dir=")) {
      args.backupDir = token.slice("--backup-dir=".length);
    } else if (token === "--no-room-members") {
      args.includeRoomMemberIds = false;
    }
  }
  return args;
}

export function runTeamForumAccessMigration({
  storePath,
  apply = false,
  backupDir = "",
  includeRoomMemberIds = true,
} = {}) {
  const rawPath = String(storePath || "").trim();
  if (!rawPath) {
    return {
      ok: false,
      error: "STORE_PATH_REQUIRED",
      message: "Pass --store <path> or set ADMIN_STORE_PATH.",
    };
  }
  const resolvedPath = path.resolve(rawPath);
  if (!fs.existsSync(resolvedPath) || !fs.statSync(resolvedPath).isFile()) {
    return {
      ok: false,
      error: "STORE_NOT_FOUND",
      storePath: resolvedPath,
      message: "Store file does not exist; pass --store <path> or set ADMIN_STORE_PATH.",
    };
  }

  if (!apply) {
    const tmpDir = fs.mkdtempSync(path.join(os.tmpdir(), "mok-forum-migrate-dryrun-"));
    const tmpStore = path.join(tmpDir, "admin-auth-store.json");
    try {
      fs.copyFileSync(resolvedPath, tmpStore);
      const service = new BtmoAuthService({
        storePath: tmpStore,
        tokenSecret: process.env.ADMIN_TOKEN_SECRET || crypto.randomBytes(32).toString("hex"),
      });
      const result = service.migrateTeamForumAccess({
        dryRun: true,
        includeRoomMemberIds: Boolean(includeRoomMemberIds),
      });
      return {
        ...result,
        storePath: resolvedPath,
        backupPath: null,
      };
    } finally {
      fs.rmSync(tmpDir, { recursive: true, force: true });
    }
  }

  const stamp = new Date().toISOString().replace(/[:.]/g, "-");
  const baseName = path.basename(resolvedPath);
  let backupPath = `${resolvedPath}.bak.${stamp}`;
  if (backupDir && String(backupDir).trim()) {
    const resolvedBackupDir = path.resolve(String(backupDir).trim());
    fs.mkdirSync(resolvedBackupDir, { recursive: true });
    backupPath = path.join(resolvedBackupDir, `${baseName}.bak.${stamp}`);
  }
  if (fs.existsSync(backupPath)) {
    return {
      ok: false,
      error: "BACKUP_ALREADY_EXISTS",
      backupPath,
      message: "Refusing to overwrite an existing backup file.",
    };
  }
  fs.copyFileSync(resolvedPath, backupPath);
  try {
    fs.chmodSync(backupPath, 0o600);
  } catch {
    // ignore chmod failure on platforms that do not support POSIX modes
  }

  // Run migration against an ephemeral copy first, then atomically replace target store.
  const tmpDir = fs.mkdtempSync(path.join(os.tmpdir(), "mok-forum-migrate-apply-"));
  const tmpStore = path.join(tmpDir, "admin-auth-store.json");
  try {
    fs.copyFileSync(resolvedPath, tmpStore);
    const service = new BtmoAuthService({
      storePath: tmpStore,
      tokenSecret: process.env.ADMIN_TOKEN_SECRET || undefined,
    });
    const result = service.migrateTeamForumAccess({
      dryRun: false,
      includeRoomMemberIds: Boolean(includeRoomMemberIds),
    });
    if (result.changed) {
      const stagedPath = `${resolvedPath}.tmp.${crypto.randomBytes(6).toString("hex")}`;
      const origMode = fs.statSync(resolvedPath).mode & 0o777;
      fs.copyFileSync(tmpStore, stagedPath);
      try {
        fs.chmodSync(stagedPath, origMode || 0o600);
      } catch {
        // ignore chmod failure on platforms that do not support POSIX modes
      }
      fs.renameSync(stagedPath, resolvedPath);
    }
    return {
      ...result,
      storePath: resolvedPath,
      backupPath,
    };
  } finally {
    fs.rmSync(tmpDir, { recursive: true, force: true });
  }
}

const isMain =
  process.argv[1] &&
  path.resolve(process.argv[1]) === path.resolve(fileURLToPath(import.meta.url));
if (isMain) {
  const parsed = parseArgs(process.argv.slice(2));
  const outcome = runTeamForumAccessMigration(parsed);
  process.stdout.write(`${JSON.stringify(outcome, null, 2)}\n`);
  process.exit(outcome.ok ? 0 : 1);
}
