#!/usr/bin/env node
/**
 * Safe runner for Migration 004 (Music Halls & Live Experience).
 * Usage:
 *   DATABASE_URL="postgres://..." node admin-auth-backend/scripts/run-migration-004.mjs          # dry-run
 *   DATABASE_URL="postgres://..." node admin-auth-backend/scripts/run-migration-004.mjs --apply  # apply in transaction
 */
import fs from "node:fs";
import path from "node:path";
import { fileURLToPath } from "node:url";

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const sqlPath = path.resolve(__dirname, "../migrations/004_music_halls_and_live.sql");
const shouldApply = process.argv.includes("--apply");
const databaseUrl = String(process.env.DATABASE_URL || "").trim();

const CORE_TABLES = [
  "mok_store_snapshots",
  "mok_users",
  "mok_admins",
  "mok_requests",
  "mok_audit_logs",
];

async function main() {
  const sql = fs.readFileSync(sqlPath, "utf8");
  console.log(`[Migration 004] Mode: ${shouldApply ? "APPLY" : "DRY-RUN"}`);
  console.log(`[Migration 004] SQL file: ${sqlPath} (${sql.length} bytes)`);

  if (!databaseUrl) {
    if (!shouldApply) {
      console.log("[Migration 004] DATABASE_URL not set — DRY-RUN OK (no database mutated).");
      return;
    }
    throw new Error("DATABASE_URL is required when running with --apply.");
  }

  let pg;
  try {
    pg = await import("pg");
  } catch {
    throw new Error("Package 'pg' is not installed in this environment. Run inside /opt/mok/app/admin-auth-backend.");
  }
  const Client = pg.default?.Client || pg.Client;
  const client = new Client({ connectionString: databaseUrl });
  await client.connect();

  try {
    const beforeCounts = {};
    for (const t of CORE_TABLES) {
      const r = await client.query(`SELECT count(*)::bigint AS c FROM ${t}`);
      beforeCounts[t] = r.rows[0]?.c ?? "0";
    }
    console.log("[Migration 004] Pre-migration counts:", beforeCounts);
    if (!shouldApply) {
      console.log("[Migration 004] DRY-RUN complete.");
      return;
    }
    await client.query("BEGIN");
    await client.query(sql);
    await client.query("COMMIT");
    for (const t of CORE_TABLES) {
      const r = await client.query(`SELECT count(*)::bigint AS c FROM ${t}`);
      const c = r.rows[0]?.c ?? "0";
      if (c !== beforeCounts[t]) throw new Error(`Row count changed on ${t}`);
    }
    console.log("[Migration 004] APPLY succeeded with all core tables intact.");
  } catch (err) {
    try { await client.query("ROLLBACK"); } catch {}
    throw err;
  } finally {
    await client.end();
  }
}

main().catch((err) => {
  console.error("[Migration 004] ERROR:", err.message || err);
  process.exit(1);
});
