#!/usr/bin/env node
/**
 * Safe runner for Migration 003 (CMS elements & audit logs).
 *
 * Usage:
 *   DATABASE_URL="postgres://..." node admin-auth-backend/scripts/run-migration-003.mjs           # dry-run
 *   DATABASE_URL="postgres://..." node admin-auth-backend/scripts/run-migration-003.mjs --apply   # apply in transaction
 *
 * Backup before running with --apply:
 *   pg_dump "$DATABASE_URL" -Fc -f "/opt/mok/backups/mokdb_pre_003_$(date +%Y%m%d_%H%M%S).dump"
 */
import fs from "node:fs";
import path from "node:path";
import { fileURLToPath } from "node:url";

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const sqlPath = path.resolve(__dirname, "../migrations/003_cms_elements_and_audit.sql");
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
  console.log(`[Migration 003] Mode: ${shouldApply ? "APPLY" : "DRY-RUN"}`);
  console.log(`[Migration 003] SQL file: ${sqlPath} (${sql.length} bytes)`);

  if (!databaseUrl) {
    console.log("[Migration 003] DATABASE_URL not set — dry-run SQL inspection only.");
    if (!shouldApply) {
      console.log("[Migration 003] DRY-RUN OK (no database mutated).");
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
    for (const table of CORE_TABLES) {
      const r = await client.query(`SELECT count(*)::bigint AS c FROM ${table}`);
      beforeCounts[table] = r.rows[0]?.c ?? "0";
    }
    console.log("[Migration 003] Pre-migration core table counts:", beforeCounts);

    if (!shouldApply) {
      console.log("[Migration 003] DRY-RUN completed. Re-run with --apply to execute.");
      return;
    }

    await client.query("BEGIN");
    await client.query(sql);

    // Backfill current mok_cms_config snapshot into mok_cms_elements if present
    const snap = await client.query(
      "SELECT payload FROM mok_store_snapshots ORDER BY id DESC LIMIT 1"
    );
    const cms = snap.rows[0]?.payload?.portalConfig?.mok_cms_config || null;
    if (cms && typeof cms === "object") {
      const metaMap = cms.elementRegistryMeta && typeof cms.elementRegistryMeta === "object"
        ? cms.elementRegistryMeta
        : {};
      const textOverrides = cms.textOverrides && typeof cms.textOverrides === "object"
        ? cms.textOverrides
        : {};
      const visibilityOverrides = cms.visibilityOverrides && typeof cms.visibilityOverrides === "object"
        ? cms.visibilityOverrides
        : {};
      const allKeys = new Set([
        ...Object.keys(metaMap),
        ...Object.keys(textOverrides),
        ...Object.keys(visibilityOverrides),
      ]);
      for (const k of allKeys) {
        const m = metaMap[k] || {};
        const elId = String(m.element_id || k);
        const visHidden = Boolean(
          visibilityOverrides[elId]?.isHidden ||
          visibilityOverrides[elId]?.visibilityStatus === "HIDDEN" ||
          visibilityOverrides[k]?.isHidden
        );
        await client.query(
          `INSERT INTO mok_cms_elements (
             element_key, module_id, section_id, subsection_id, screen_id,
             element_id, text_key, element_type, default_value, customized_value,
             visibility_status, is_protected, updated_by, updated_at
           ) VALUES ($1,$2,$3,$4,$5,$6,$7,$8,$9,$10,$11,false,$12,now())
           ON CONFLICT (element_key) DO UPDATE SET
             customized_value = EXCLUDED.customized_value,
             visibility_status = EXCLUDED.visibility_status,
             updated_by = EXCLUDED.updated_by,
             updated_at = now()`,
          [
            k,
            String(m.module_id || "mok"),
            String(m.section_id || "general"),
            String(m.subsection_id || "general"),
            String(m.screen_id || "global"),
            elId,
            m.text_key || (k in textOverrides ? k : null),
            String(m.element_type || "COMPONENT"),
            typeof m.default_value === "string" ? m.default_value : null,
            typeof textOverrides[k] === "string" ? textOverrides[k] : null,
            visHidden ? "HIDDEN" : "VISIBLE",
            String(m.updated_by || cms.updatedBy || ""),
          ]
        );
      }
      console.log(`[Migration 003] Backfilled ${allKeys.size} CMS element rows from latest snapshot.`);
    }

    await client.query("COMMIT");

    const afterCounts = {};
    for (const table of CORE_TABLES) {
      const r = await client.query(`SELECT count(*)::bigint AS c FROM ${table}`);
      afterCounts[table] = r.rows[0]?.c ?? "0";
      if (afterCounts[table] !== beforeCounts[table]) {
        throw new Error(`Integrity check failed: row count changed on ${table}`);
      }
    }
    console.log("[Migration 003] Post-migration core table counts (unchanged):", afterCounts);
    console.log("[Migration 003] APPLY completed successfully.");
  } catch (err) {
    try { await client.query("ROLLBACK"); } catch {}
    throw err;
  } finally {
    await client.end();
  }
}

main().catch((err) => {
  console.error("[Migration 003] ERROR:", err.message || err);
  process.exit(1);
});
