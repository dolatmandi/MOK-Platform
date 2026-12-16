#!/usr/bin/env node
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import crypto from "node:crypto";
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
    mode: "DELETE_ACCOUNT",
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
    } else if (token === "--mode" && argv[i + 1]) {
      args.mode = String(argv[++i]).trim().toUpperCase();
    } else if (token.startsWith("--mode=")) {
      args.mode = token.slice("--mode=".length).trim().toUpperCase();
    }
  }
  return args;
}

export function runSecondaryOwnerMigration({ storePath, apply = false, mode = "DELETE_ACCOUNT" }) {
  const resolvedPath = path.resolve(String(storePath || "").trim());
  if (!resolvedPath || !fs.existsSync(resolvedPath)) {
    return {
      ok: false,
      error: "STORE_NOT_FOUND",
      storePath: resolvedPath,
      message: "Store file does not exist; pass --store <path> or set ADMIN_STORE_PATH.",
    };
  }
  const cleanMode = String(mode || "DELETE_ACCOUNT").trim().toUpperCase();
  if (cleanMode !== "DELETE_ACCOUNT" && cleanMode !== "REMOVE") {
    return {
      ok: false,
      error: "INVALID_MODE",
      storePath: resolvedPath,
      message: "Mode must be DELETE_ACCOUNT or REMOVE.",
    };
  }

  if (!apply) {
    // Copy to an ephemeral temp file so constructor migrations/secret initialization can NEVER modify the target store.
    const tmpDir = fs.mkdtempSync(path.join(os.tmpdir(), "mok-owner-dryrun-"));
    const tmpStore = path.join(tmpDir, "admin-auth-store.json");
    try {
      fs.copyFileSync(resolvedPath, tmpStore);
      const service = new BtmoAuthService({
        storePath: tmpStore,
        tokenSecret: process.env.ADMIN_TOKEN_SECRET || crypto.randomBytes(32).toString("hex"),
      });
      const result = service.purgeSecondaryOwners({
        dryRun: true,
        mode: cleanMode,
      });
      return {
        ...result,
        storePath: resolvedPath,
        mode: cleanMode,
        backupPath: null,
      };
    } finally {
      fs.rmSync(tmpDir, { recursive: true, force: true });
    }
  }

  const stamp = new Date().toISOString().replace(/[:.]/g, "-");
  const backupPath = `${resolvedPath}.bak.${stamp}`;
  fs.copyFileSync(resolvedPath, backupPath);
  try {
    fs.chmodSync(backupPath, 0o600);
  } catch {}

  const service = new BtmoAuthService({
    storePath: resolvedPath,
    tokenSecret: process.env.ADMIN_TOKEN_SECRET,
  });
  const result = service.purgeSecondaryOwners({
    dryRun: false,
    mode: cleanMode,
  });
  return {
    ...result,
    storePath: resolvedPath,
    mode: cleanMode,
    backupPath,
  };
}

const isMain = process.argv[1] && path.resolve(process.argv[1]) === path.resolve(fileURLToPath(import.meta.url));
if (isMain) {
  const parsed = parseArgs(process.argv.slice(2));
  const outcome = runSecondaryOwnerMigration(parsed);
  process.stdout.write(`${JSON.stringify(outcome, null, 2)}\n`);
  process.exit(outcome.ok ? 0 : 1);
}
