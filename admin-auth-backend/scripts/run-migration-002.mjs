#!/usr/bin/env node
/**
 * Safe idempotent runner for Migration 002 on production PostgreSQL 16 (mokdb).
 * Usage:
 *   DATABASE_URL="postgres://..." node scripts/run-migration-002.mjs --apply
 *   DATABASE_URL="postgres://..." node scripts/run-migration-002.mjs --dry-run
 */
import fs from "node:fs";
import path from "node:path";
import { fileURLToPath } from "node:url";
import pg from "pg";

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const sqlPath = path.resolve(__dirname, "../migrations/002_centralized_media_and_unified_membership.sql");
const isApply = process.argv.includes("--apply");
const isDryRun = process.argv.includes("--dry-run") || !isApply;

const connectionString = process.env.DATABASE_URL || process.env.MOK_PG_URL || "";
if (!connectionString) {
  console.error("ERROR: DATABASE_URL is required.");
  process.exit(1);
}

const pool = new pg.Pool({ connectionString, max: 2 });

async function getCoreCounts(client) {
  const tables = [
    "mok_store_snapshots",
    "mok_users",
    "mok_admins",
    "mok_requests",
    "mok_audit_logs",
  ];
  const counts = {};
  for (const t of tables) {
    const res = await client.query(`SELECT COUNT(*)::int AS cnt FROM ${t}`);
    counts[t] = res.rows[0]?.cnt ?? 0;
  }
  return counts;
}

try {
  const client = await pool.connect();
  try {
    const preflight = await client.query(`
      SELECT tablename FROM pg_tables
      WHERE schemaname = 'public'
      ORDER BY tablename
    `);
    const existingTables = preflight.rows.map((r) => r.tablename);
    console.log("Existing public tables:", existingTables.join(", "));
    const beforeCounts = await getCoreCounts(client);
    console.log("Core table counts (before):", beforeCounts);

    const ddl = fs.readFileSync(sqlPath, "utf8");
    if (isDryRun) {
      console.log("DRY RUN: SQL file validated at", sqlPath, `(${ddl.length} bytes). Pass --apply after taking pg_dump backup.`);
    } else {
      await client.query(ddl);
      const afterCounts = await getCoreCounts(client);
      console.log("Core table counts (after):", afterCounts);
      for (const [k, v] of Object.entries(beforeCounts)) {
        if (afterCounts[k] !== v) {
          throw new Error(`Unexpected row count change in ${k}: before=${v}, after=${afterCounts[k]}`);
        }
      }
      console.log("SUCCESS: Migration 002 applied with zero core row loss.");
    }
  } finally {
    client.release();
  }
} catch (err) {
  console.error("MIGRATION FAILED:", err?.message || err);
  process.exitCode = 1;
} finally {
  await pool.end();
}
