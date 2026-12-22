import crypto from "node:crypto";

export const EXACT_CORE_COLUMNS = Object.freeze({
  mok_store_snapshots: Object.freeze([
    "id",
    "source_file",
    "sha256",
    "schema_version",
    "payload",
    "created_at",
  ]),
  mok_users: Object.freeze([
    "user_key",
    "payload",
    "snapshot_id",
    "imported_at",
  ]),
  mok_admins: Object.freeze([
    "admin_key",
    "payload",
    "snapshot_id",
    "imported_at",
  ]),
  mok_requests: Object.freeze([
    "request_index",
    "request_id",
    "payload",
    "snapshot_id",
    "imported_at",
  ]),
  mok_audit_logs: Object.freeze([
    "log_index",
    "payload",
    "snapshot_id",
    "imported_at",
  ]),
});

export const KNOWN_CORE_TABLES = Object.freeze(Object.keys(EXACT_CORE_COLUMNS));

const EXPECTED_TYPES = Object.freeze({
  mok_store_snapshots: Object.freeze({
    id: ["bigint", "integer"],
    source_file: ["text", "character varying"],
    sha256: ["text", "character varying"],
    schema_version: ["integer", "bigint", "smallint"],
    payload: ["jsonb", "json"],
    created_at: ["timestamp with time zone", "timestamp without time zone"],
  }),
  mok_users: Object.freeze({
    user_key: ["text", "character varying"],
    payload: ["jsonb", "json"],
    snapshot_id: ["bigint", "integer"],
    imported_at: ["timestamp with time zone", "timestamp without time zone"],
  }),
  mok_admins: Object.freeze({
    admin_key: ["text", "character varying"],
    payload: ["jsonb", "json"],
    snapshot_id: ["bigint", "integer"],
    imported_at: ["timestamp with time zone", "timestamp without time zone"],
  }),
  mok_requests: Object.freeze({
    request_index: ["integer", "bigint", "smallint"],
    request_id: ["text", "character varying"],
    payload: ["jsonb", "json"],
    snapshot_id: ["bigint", "integer"],
    imported_at: ["timestamp with time zone", "timestamp without time zone"],
  }),
  mok_audit_logs: Object.freeze({
    log_index: ["integer", "bigint", "smallint"],
    payload: ["jsonb", "json"],
    snapshot_id: ["bigint", "integer"],
    imported_at: ["timestamp with time zone", "timestamp without time zone"],
  }),
});

const CORE_TABLE_SET = new Set(KNOWN_CORE_TABLES);
const SNAPSHOT_ADVISORY_LOCK_KEY = 724910311;
const IDENT_PATTERN = /^[a-zA-Z_][a-zA-Z0-9_]*$/;
const BATCH_SIZE = 100;

export function sanitizePgMessage(raw) {
  const text = String(raw || "");
  if (!text) return "خطای نامشخص در ارتباط با پایگاه داده PostgreSQL.";
  return text
    .replace(/postgres(?:ql)?:\/\/[^\s"'`]+/gi, "postgresql://[REDACTED]")
    .replace(/password\s*=\s*[^\s;&]+/gi, "password=[REDACTED]")
    .slice(0, 500);
}

export class PgStoreError extends Error {
  constructor(code, message, { status = 500, retryable = false, cause = null, details = null } = {}) {
    super(sanitizePgMessage(message));
    this.name = "PgStoreError";
    this.code = String(code || "PG_ERROR");
    this.status = Number.isInteger(status) ? status : 500;
    this.retryable = Boolean(retryable);
    this.details = details || null;
    if (cause) this.cause = cause;
  }
}

export function mapPgError(err, fallbackContext = "") {
  if (err instanceof PgStoreError) return err;
  const pgCode = String(err?.code || "").trim();
  const message = sanitizePgMessage(err?.message || fallbackContext);
  const suffix = fallbackContext ? ` (${fallbackContext})` : "";

  if (pgCode === "57014" || pgCode === "ETIMEDOUT" || /timeout/i.test(message)) {
    return new PgStoreError(
      "PG_TIMEOUT",
      `زمان انتظار برای پاسخ پایگاه داده PostgreSQL به پایان رسید${suffix}.`,
      { status: 503, retryable: true, cause: err }
    );
  }
  if (
    pgCode.startsWith("08") ||
    pgCode === "57P01" ||
    pgCode === "57P02" ||
    pgCode === "57P03" ||
    pgCode === "53300" ||
    pgCode === "ECONNREFUSED" ||
    pgCode === "ECONNRESET" ||
    pgCode === "ENOTFOUND" ||
    pgCode === "EHOSTUNREACH" ||
    pgCode === "EPIPE"
  ) {
    return new PgStoreError(
      "PG_UNAVAILABLE",
      `اتصال به پایگاه داده PostgreSQL در دسترس نیست${suffix}.`,
      { status: 503, retryable: true, cause: err }
    );
  }
  if (pgCode === "28P01" || pgCode === "28000") {
    return new PgStoreError(
      "PG_AUTH_FAILED",
      `احراز هویت اتصال به پایگاه داده PostgreSQL ناموفق بود${suffix}.`,
      { status: 503, retryable: false, cause: err }
    );
  }
  if (pgCode === "23505") {
    return new PgStoreError(
      "PG_CONFLICT",
      `رکورد تکراری با محدودیت یکتایی پایگاه داده تداخل دارد${suffix}.`,
      { status: 409, retryable: false, cause: err }
    );
  }
  if (pgCode === "23503") {
    return new PgStoreError(
      "PG_FOREIGN_KEY_VIOLATION",
      `ارجاع رکورد در پایگاه داده معتبر نیست${suffix}.`,
      { status: 409, retryable: false, cause: err }
    );
  }
  if (pgCode === "22P02") {
    return new PgStoreError(
      "PG_INVALID_INPUT",
      `فرمت داده ارسالی برای پایگاه داده معتبر نیست${suffix}.`,
      { status: 400, retryable: false, cause: err }
    );
  }
  if (pgCode === "42P01" || pgCode === "42703") {
    return new PgStoreError(
      "PG_SCHEMA_MISMATCH",
      `ساختار جدول یا ستون مورد انتظار در پایگاه داده یافت نشد${suffix}: ${message}`,
      { status: 500, retryable: false, cause: err }
    );
  }
  if (pgCode === "42501") {
    return new PgStoreError(
      "PG_PERMISSION_DENIED",
      `دسترسی کافی برای عملیات در پایگاه داده PostgreSQL وجود ندارد${suffix}.`,
      { status: 500, retryable: false, cause: err }
    );
  }
  return new PgStoreError(
    "PG_ERROR",
    `خطای پایگاه داده PostgreSQL${suffix}: ${message}`,
    { status: 500, retryable: false, cause: err }
  );
}

export function shouldUsePostgres(env = process.env) {
  const dbUrl = String(env.DATABASE_URL || "").trim();
  if (dbUrl.length > 0) return true;
  const storageMode = String(env.MOK_STORAGE_MODE || "").trim().toLowerCase();
  if (storageMode === "postgresql" || storageMode === "postgres" || storageMode === "pg") return true;
  const requireFlag = String(env.MOK_REQUIRE_POSTGRES || "").trim().toLowerCase();
  if (requireFlag === "1" || requireFlag === "true" || requireFlag === "yes") return true;
  if (String(env.NODE_ENV || "").trim().toLowerCase() === "production" && storageMode !== "legacy-json-test") {
    return true;
  }
  return false;
}

function quoteIdent(ident) {
  const clean = String(ident || "");
  if (!IDENT_PATTERN.test(clean)) {
    throw new PgStoreError("PG_INVALID_IDENTIFIER", `شناسه SQL نامعتبر است: ${clean}`, { status: 500 });
  }
  return `"${clean}"`;
}

function resolveSslOption(sslOverride, env = process.env) {
  if (sslOverride !== undefined) return sslOverride;
  const sslMode = String(env.PGSSLMODE || "").trim().toLowerCase();
  if (sslMode === "disable" || sslMode === "") return undefined;
  if (sslMode === "require" || sslMode === "prefer" || sslMode === "no-verify") {
    return { rejectUnauthorized: false };
  }
  if (sslMode === "verify-ca" || sslMode === "verify-full") {
    return { rejectUnauthorized: true };
  }
  return undefined;
}

function hasServerDefault(col) {
  return Boolean(col?.column_default) || String(col?.is_identity || "").toUpperCase() === "YES";
}

function sameColumnSet(a, b) {
  if (!Array.isArray(a) || !Array.isArray(b) || a.length !== b.length) return false;
  const sa = new Set(a);
  return b.every((c) => sa.has(c));
}

function findConflictTarget(tableMeta, keyCol, snapshotCol = "snapshot_id") {
  const pk = Array.isArray(tableMeta?.primaryKey) ? tableMeta.primaryKey : [];
  const uniqueSets = Array.isArray(tableMeta?.uniqueColumnSets) ? tableMeta.uniqueColumnSets : [];
  const candidateSets = [pk, ...uniqueSets].filter((s) => s.length > 0);

  // Prefer single-column key uniqueness when live schema maintains latest row per key.
  for (const cols of candidateSets) {
    if (sameColumnSet(cols, [keyCol])) {
      return { mode: "current-key-upsert", conflictCols: [keyCol] };
    }
  }
  // Support append-only history per snapshot when live schema keys by (snapshot_id, keyCol).
  for (const cols of candidateSets) {
    if (sameColumnSet(cols, [snapshotCol, keyCol])) {
      const ordered = cols.includes(snapshotCol) && cols.includes(keyCol) ? cols : [snapshotCol, keyCol];
      return { mode: "append-snapshot-history", conflictCols: ordered };
    }
  }
  return null;
}

/**
 * Extracts projected records strictly from the real BtmoAuthService state shape:
 * - state.users: object map keyed by normalized phone (user_key)
 * - state.admins: object map keyed by normalized lowercase username (admin_key)
 * - state.requests: ordered array (request_index = array index, request_id = id || requestId || null)
 * - state.auditLogs: ordered array (log_index = array index)
 */
export function extractOperationalRows(state) {
  const safeState = state && typeof state === "object" && !Array.isArray(state) ? state : {};

  const users = [];
  if (safeState.users && typeof safeState.users === "object" && !Array.isArray(safeState.users)) {
    for (const [userKey, record] of Object.entries(safeState.users)) {
      const cleanKey = String(userKey || "").trim();
      if (!cleanKey || !record || typeof record !== "object" || Array.isArray(record)) continue;
      users.push({ user_key: cleanKey, payload: record });
    }
  }

  const admins = [];
  if (safeState.admins && typeof safeState.admins === "object" && !Array.isArray(safeState.admins)) {
    for (const [adminKey, record] of Object.entries(safeState.admins)) {
      const cleanKey = String(adminKey || "").trim();
      if (!cleanKey || !record || typeof record !== "object" || Array.isArray(record)) continue;
      admins.push({ admin_key: cleanKey, payload: record });
    }
  }

  const requests = [];
  if (Array.isArray(safeState.requests)) {
    for (let i = 0; i < safeState.requests.length; i += 1) {
      const item = safeState.requests[i];
      if (!item || typeof item !== "object" || Array.isArray(item)) continue;
      const rawId = item.id ?? item.requestId ?? null;
      const cleanId = rawId !== null && rawId !== undefined && String(rawId).trim() !== ""
        ? String(rawId).trim()
        : null;
      requests.push({ request_index: i, request_id: cleanId, payload: item });
    }
  }

  const auditLogs = [];
  if (Array.isArray(safeState.auditLogs)) {
    for (let i = 0; i < safeState.auditLogs.length; i += 1) {
      const entry = safeState.auditLogs[i];
      if (!entry || typeof entry !== "object" || Array.isArray(entry)) continue;
      auditLogs.push({ log_index: i, payload: entry });
    }
  }

  return { users, admins, requests, auditLogs };
}

export function createPgStore({
  databaseUrl = process.env.DATABASE_URL,
  schema = process.env.PGSCHEMA || "public",
  poolConfig = {},
  ssl = undefined,
  logger = console,
  poolFactory = null,
} = {}) {
  const cleanUrl = String(databaseUrl || "").trim();
  const cleanSchema = String(schema || "public").trim() || "public";
  if (!IDENT_PATTERN.test(cleanSchema)) {
    throw new PgStoreError("PG_INVALID_SCHEMA", "نام schema پایگاه داده معتبر نیست.", { status: 500 });
  }

  let pool = null;
  let poolInitPromise = null;
  let cachedSchemaCheck = null;
  let lastConnectedAtMs = 0;
  let lastKnownSchemaVersion = null;
  let lastSyncStrategies = null;

  async function ensurePool() {
    if (pool) return pool;
    if (poolInitPromise) return poolInitPromise;

    poolInitPromise = (async () => {
      if (!cleanUrl && !poolFactory) {
        throw new PgStoreError(
          "DATABASE_URL_MISSING",
          "متغیر محیطی DATABASE_URL تنظیم نشده است. اجرای حالت PostgreSQL بدون DATABASE_URL مجاز نیست.",
          { status: 500, retryable: false }
        );
      }

      const resolvedConfig = {
        connectionString: cleanUrl || undefined,
        max: Number(process.env.PG_POOL_MAX || poolConfig.max || 12),
        idleTimeoutMillis: Number(process.env.PG_IDLE_TIMEOUT_MS || poolConfig.idleTimeoutMillis || 30_000),
        connectionTimeoutMillis: Number(process.env.PG_CONNECT_TIMEOUT_MS || poolConfig.connectionTimeoutMillis || 8_000),
        statement_timeout: Number(process.env.PG_STATEMENT_TIMEOUT_MS || poolConfig.statement_timeout || 15_000),
        keepAlive: true,
        ...poolConfig,
      };
      const resolvedSsl = resolveSslOption(ssl);
      if (resolvedSsl !== undefined) resolvedConfig.ssl = resolvedSsl;

      let createdPool;
      if (typeof poolFactory === "function") {
        createdPool = await poolFactory(resolvedConfig);
      } else {
        let pgModule;
        try {
          pgModule = await import("pg");
        } catch (err) {
          throw new PgStoreError(
            "PG_DRIVER_MISSING",
            "پکیج pg در بک‌اند نصب نشده است. لطفاً npm install pg را در admin-auth-backend اجرا کنید.",
            { status: 500, retryable: false, cause: err }
          );
        }
        const PoolCtor = pgModule.Pool || pgModule.default?.Pool;
        if (typeof PoolCtor !== "function") {
          throw new PgStoreError(
            "PG_DRIVER_INVALID",
            "کلاس Pool در پکیج pg در دسترس نیست.",
            { status: 500, retryable: false }
          );
        }
        createdPool = new PoolCtor(resolvedConfig);
      }

      if (typeof createdPool.on === "function") {
        createdPool.on("error", (err) => {
          const safe = mapPgError(err, "pool-idle-error");
          logger?.error?.(`[MOK PG] ${safe.code}: ${safe.message}`);
        });
      }

      pool = createdPool;
      return pool;
    })();

    try {
      return await poolInitPromise;
    } catch (err) {
      poolInitPromise = null;
      throw err;
    }
  }

  async function query(text, params = [], executor = null) {
    const active = executor || (await ensurePool());
    try {
      const result = await active.query(text, params);
      lastConnectedAtMs = Date.now();
      return result;
    } catch (err) {
      throw mapPgError(err, "query");
    }
  }

  async function withTransaction(fn) {
    const activePool = await ensurePool();
    let client;
    try {
      client = await activePool.connect();
    } catch (err) {
      throw mapPgError(err, "connect");
    }
    try {
      await client.query("BEGIN");
      const out = await fn(client);
      await client.query("COMMIT");
      lastConnectedAtMs = Date.now();
      return out;
    } catch (err) {
      try {
        await client.query("ROLLBACK");
      } catch {}
      throw mapPgError(err, "transaction");
    } finally {
      if (typeof client.release === "function") {
        client.release();
      }
    }
  }

  async function ping() {
    const started = Date.now();
    const res = await query(
      "SELECT 1 AS ok, current_database() AS database_name, current_setting('server_version') AS server_version"
    );
    const row = res.rows?.[0] || {};
    return {
      ok: Number(row.ok) === 1,
      databaseName: String(row.database_name || ""),
      serverVersion: String(row.server_version || ""),
      latencyMs: Date.now() - started,
      lastConnectedAtMs,
    };
  }

  async function inspectSchema(tables = KNOWN_CORE_TABLES, executor = null) {
    const requestedTables = (Array.isArray(tables) ? tables : KNOWN_CORE_TABLES)
      .map((t) => String(t || "").trim())
      .filter((t) => IDENT_PATTERN.test(t));

    if (requestedTables.length === 0) {
      return { schema: cleanSchema, tables: {} };
    }

    const colRes = await query(
      `SELECT table_name, column_name, data_type, udt_name, is_nullable, column_default, is_identity, ordinal_position
       FROM information_schema.columns
       WHERE table_schema = $1 AND table_name = ANY($2::text[])
       ORDER BY table_name, ordinal_position`,
      [cleanSchema, requestedTables],
      executor
    );

    const constraintRes = await query(
      `SELECT tc.table_name, tc.constraint_name, tc.constraint_type, kcu.column_name, kcu.ordinal_position,
              ccu.table_name AS foreign_table_name, ccu.column_name AS foreign_column_name
       FROM information_schema.table_constraints tc
       LEFT JOIN information_schema.key_column_usage kcu
         ON tc.constraint_name = kcu.constraint_name
        AND tc.table_schema = kcu.table_schema
        AND tc.table_name = kcu.table_name
       LEFT JOIN information_schema.constraint_column_usage ccu
         ON tc.constraint_name = ccu.constraint_name
        AND tc.table_schema = ccu.table_schema
       WHERE tc.table_schema = $1 AND tc.table_name = ANY($2::text[])
       ORDER BY tc.table_name, tc.constraint_name, kcu.ordinal_position`,
      [cleanSchema, requestedTables],
      executor
    );

    const tableMap = {};
    const uniqueByConstraint = {};
    for (const tableName of requestedTables) {
      tableMap[tableName] = {
        exists: false,
        columns: [],
        columnsByName: {},
        primaryKey: [],
        foreignKeys: [],
        uniqueConstraints: [],
        uniqueColumnSets: [],
      };
      uniqueByConstraint[tableName] = new Map();
    }

    for (const row of colRes.rows || []) {
      const entry = tableMap[row.table_name];
      if (!entry) continue;
      entry.exists = true;
      const colInfo = {
        column_name: row.column_name,
        data_type: row.data_type,
        udt_name: row.udt_name,
        is_nullable: row.is_nullable,
        column_default: row.column_default,
        is_identity: row.is_identity,
        ordinal_position: Number(row.ordinal_position || 0),
      };
      entry.columns.push(colInfo);
      entry.columnsByName[row.column_name] = colInfo;
    }

    for (const row of constraintRes.rows || []) {
      const entry = tableMap[row.table_name];
      if (!entry || !row.column_name) continue;
      if (row.constraint_type === "PRIMARY KEY" && !entry.primaryKey.includes(row.column_name)) {
        entry.primaryKey.push(row.column_name);
      } else if (row.constraint_type === "FOREIGN KEY") {
        entry.foreignKeys.push({
          column: row.column_name,
          referencesTable: row.foreign_table_name || "",
          referencesColumn: row.foreign_column_name || "",
          constraintName: row.constraint_name || "",
        });
      } else if (row.constraint_type === "UNIQUE") {
        entry.uniqueConstraints.push({
          column: row.column_name,
          constraintName: row.constraint_name || "",
        });
        const map = uniqueByConstraint[row.table_name];
        const cname = String(row.constraint_name || "");
        if (!map.has(cname)) map.set(cname, []);
        const list = map.get(cname);
        if (!list.includes(row.column_name)) list.push(row.column_name);
      }
    }

    for (const tableName of requestedTables) {
      tableMap[tableName].uniqueColumnSets = Array.from(uniqueByConstraint[tableName].values());
    }

    return { schema: cleanSchema, tables: tableMap };
  }

  async function verifyCoreSchema(executor = null, { forceRefresh = false } = {}) {
    if (cachedSchemaCheck && !forceRefresh) return cachedSchemaCheck;

    const inspected = await inspectSchema(KNOWN_CORE_TABLES, executor);
    const missingTables = [];
    const missingColumns = [];
    const typeMismatches = [];

    for (const tableName of KNOWN_CORE_TABLES) {
      const meta = inspected.tables[tableName];
      if (!meta || !meta.exists) {
        missingTables.push(tableName);
        continue;
      }
      const expectedCols = EXACT_CORE_COLUMNS[tableName];
      const expectedTypeMap = EXPECTED_TYPES[tableName];
      for (const colName of expectedCols) {
        const actualCol = meta.columnsByName[colName];
        if (!actualCol) {
          missingColumns.push(`${tableName}.${colName}`);
          continue;
        }
        const allowedTypes = expectedTypeMap[colName];
        const actualType = String(actualCol.data_type || "").toLowerCase();
        if (allowedTypes && !allowedTypes.includes(actualType)) {
          typeMismatches.push(`${tableName}.${colName} (actual=${actualType}, expected=${allowedTypes.join("|")})`);
        }
      }
    }

    if (missingTables.length > 0 || missingColumns.length > 0 || typeMismatches.length > 0) {
      const parts = [];
      if (missingTables.length) parts.push(`جداول مفقود: ${missingTables.join(", ")}`);
      if (missingColumns.length) parts.push(`ستون‌های مفقود: ${missingColumns.join(", ")}`);
      if (typeMismatches.length) parts.push(`عدم تطابق نوع: ${typeMismatches.join(", ")}`);
      throw new PgStoreError(
        "PG_SCHEMA_MISMATCH",
        `ساختار واقعی دیتابیس PostgreSQL با Schema تأییدشده MOK سازگار نیست — ${parts.join(" | ")}`,
        {
          status: 500,
          details: { missingTables, missingColumns, typeMismatches },
        }
      );
    }

    cachedSchemaCheck = inspected;
    return inspected;
  }

  async function listCoreTablesStatus() {
    const schemaInfo = await inspectSchema(KNOWN_CORE_TABLES);
    const statuses = [];
    for (const tableName of KNOWN_CORE_TABLES) {
      const meta = schemaInfo.tables[tableName];
      if (!meta || !meta.exists) {
        statuses.push({
          table: tableName,
          exists: false,
          rowCount: null,
          columnCount: 0,
          primaryKey: [],
          uniqueColumnSets: [],
          foreignKeys: [],
        });
        continue;
      }
      if (!CORE_TABLE_SET.has(tableName)) continue;
      const countRes = await query(
        `SELECT COUNT(*)::bigint AS total FROM ${quoteIdent(cleanSchema)}.${quoteIdent(tableName)}`
      );
      statuses.push({
        table: tableName,
        exists: true,
        rowCount: Number(countRes.rows?.[0]?.total ?? 0),
        columnCount: meta.columns.length,
        primaryKey: meta.primaryKey,
        uniqueColumnSets: meta.uniqueColumnSets,
        foreignKeys: meta.foreignKeys,
      });
    }
    return { schema: cleanSchema, tables: statuses };
  }

  async function loadLatestSnapshot({ strictSha256 = false } = {}) {
    await verifyCoreSchema();
    const res = await query(
      `SELECT "id", "source_file", "sha256", "schema_version", "payload", "created_at"
       FROM ${quoteIdent(cleanSchema)}."mok_store_snapshots"
       ORDER BY "id" DESC
       LIMIT 1`
    );
    const row = res.rows?.[0];
    if (!row) {
      return { exists: false, state: null, meta: null };
    }

    const rawPayload = row.payload;
    const parsedState = typeof rawPayload === "string" ? JSON.parse(rawPayload) : rawPayload;
    if (!parsedState || typeof parsedState !== "object" || Array.isArray(parsedState)) {
      throw new PgStoreError(
        "PG_SNAPSHOT_INVALID",
        "محتوای ستون payload در آخرین رکورد mok_store_snapshots یک آبجکت معتبر JSONB نیست.",
        { status: 500 }
      );
    }

    const storedSha256 = String(row.sha256 || "").trim().toLowerCase();
    const computedSha256 = crypto
      .createHash("sha256")
      .update(JSON.stringify(parsedState), "utf8")
      .digest("hex");
    const sha256Matches = Boolean(storedSha256 && storedSha256 === computedSha256);

    if (strictSha256 && storedSha256 && !sha256Matches) {
      throw new PgStoreError(
        "PG_SNAPSHOT_CHECKSUM_MISMATCH",
        `عدم تطابق SHA256 برای snapshot شماره ${row.id} در mok_store_snapshots.`,
        { status: 500, details: { snapshotId: row.id, storedSha256, computedSha256 } }
      );
    }

    const schemaVersion =
      row.schema_version === null || row.schema_version === undefined
        ? null
        : Number.parseInt(String(row.schema_version), 10);
    if (Number.isInteger(schemaVersion)) {
      lastKnownSchemaVersion = schemaVersion;
    }

    return {
      exists: true,
      state: parsedState,
      meta: {
        id: row.id !== null && row.id !== undefined ? Number(row.id) : null,
        sourceFile: String(row.source_file || ""),
        sha256: storedSha256,
        computedSha256,
        sha256Matches,
        schemaVersion: Number.isInteger(schemaVersion) ? schemaVersion : null,
        createdAt: row.created_at ? new Date(row.created_at).toISOString() : null,
      },
    };
  }

  async function getLatestSnapshotMeta() {
    await verifyCoreSchema();
    const countRes = await query(
      `SELECT COUNT(*)::bigint AS total FROM ${quoteIdent(cleanSchema)}."mok_store_snapshots"`
    );
    const totalSnapshots = Number(countRes.rows?.[0]?.total ?? 0);
    if (totalSnapshots === 0) {
      return { totalSnapshots: 0, latest: null };
    }
    const latestRes = await query(
      `SELECT "id", "source_file", "sha256", "schema_version", "created_at"
       FROM ${quoteIdent(cleanSchema)}."mok_store_snapshots"
       ORDER BY "id" DESC
       LIMIT 1`
    );
    const row = latestRes.rows?.[0] || null;
    return {
      totalSnapshots,
      latest: row
        ? {
            id: row.id !== null && row.id !== undefined ? Number(row.id) : null,
            sourceFile: String(row.source_file || ""),
            sha256: String(row.sha256 || ""),
            schemaVersion: row.schema_version === null || row.schema_version === undefined ? null : Number(row.schema_version),
            createdAt: row.created_at ? new Date(row.created_at).toISOString() : null,
          }
        : null,
    };
  }

  async function syncProjectedTable({
    client,
    tableMeta,
    tableName,
    keyCol,
    keyCast,
    rows,
    snapshotId,
    importedAt,
    extraColumns = [],
    allowEmptyReconcile = false,
  }) {
    const conflict = findConflictTarget(tableMeta, keyCol, "snapshot_id");
    if (!conflict) {
      throw new PgStoreError(
        "PG_SCHEMA_MISMATCH",
        `برای همگام‌سازی امن جدول ${tableName}، کلید اصلی یا محدودیت UNIQUE روی (${keyCol}) یا (snapshot_id, ${keyCol}) در دیتابیس یافت نشد.`,
        {
          status: 500,
          details: {
            table: tableName,
            primaryKey: tableMeta.primaryKey,
            uniqueColumnSets: tableMeta.uniqueColumnSets,
          },
        }
      );
    }

    const qTable = `${quoteIdent(cleanSchema)}.${quoteIdent(tableName)}`;
    const allCols = [keyCol, ...extraColumns.map((c) => c.name), "payload", "snapshot_id", "imported_at"];
    const qAllCols = allCols.map(quoteIdent).join(", ");
    const qConflictCols = conflict.conflictCols.map(quoteIdent).join(", ");
    const updateCols = allCols.filter((c) => !conflict.conflictCols.includes(c));
    const updateSet = updateCols.map((c) => `${quoteIdent(c)} = EXCLUDED.${quoteIdent(c)}`).join(", ");
    const conflictClause = updateSet
      ? `ON CONFLICT (${qConflictCols}) DO UPDATE SET ${updateSet}`
      : `ON CONFLICT (${qConflictCols}) DO NOTHING`;

    for (let offset = 0; offset < rows.length; offset += BATCH_SIZE) {
      const batch = rows.slice(offset, offset + BATCH_SIZE);
      const params = [];
      const tuples = [];

      for (const item of batch) {
        const vals = [];
        params.push(item[keyCol]);
        vals.push(`$${params.length}`);

        for (const extra of extraColumns) {
          params.push(item[extra.name] ?? null);
          vals.push(`$${params.length}`);
        }

        params.push(JSON.stringify(item.payload));
        vals.push(`$${params.length}::jsonb`);

        params.push(snapshotId);
        vals.push(`$${params.length}::bigint`);

        params.push(importedAt);
        vals.push(`$${params.length}::timestamptz`);

        tuples.push(`(${vals.join(", ")})`);
      }

      const sql = `INSERT INTO ${qTable} (${qAllCols}) VALUES ${tuples.join(", ")} ${conflictClause}`;
      await query(sql, params, client);
    }

    let prunedCount = 0;
    if (conflict.mode === "current-key-upsert") {
      if (rows.length > 0) {
        const activeKeys = rows.map((r) => r[keyCol]);
        const delRes = await query(
          `DELETE FROM ${qTable} WHERE NOT (${quoteIdent(keyCol)} = ANY($1::${keyCast}[]))`,
          [activeKeys],
          client
        );
        prunedCount = Number(delRes.rowCount || 0);
      } else if (allowEmptyReconcile) {
        const delRes = await query(`DELETE FROM ${qTable}`, [], client);
        prunedCount = Number(delRes.rowCount || 0);
      }
    }

    return {
      table: tableName,
      strategy: conflict.mode,
      upserted: rows.length,
      pruned: prunedCount,
    };
  }

  async function saveSnapshot(
    state,
    {
      reason = "runtime-mutation",
      sourceFile = "",
      schemaVersion = undefined,
      actor = "",
      syncProjectedTables = true,
    } = {}
  ) {
    if (!state || typeof state !== "object" || Array.isArray(state)) {
      throw new PgStoreError("PG_SNAPSHOT_INVALID", "داده snapshot برای ذخیره در PostgreSQL معتبر نیست.", { status: 400 });
    }
    const serialized = JSON.stringify(state);
    const byteSize = Buffer.byteLength(serialized, "utf8");
    const sha256 = crypto.createHash("sha256").update(serialized, "utf8").digest("hex");
    const resolvedSourceFile = String(
      sourceFile || (actor ? `mok-pg:${reason}:${actor}` : `mok-pg:${reason}`)
    ).trim().slice(0, 200);
    const resolvedSchemaVersion =
      schemaVersion === undefined
        ? lastKnownSchemaVersion
        : (schemaVersion === null ? null : Number.parseInt(String(schemaVersion), 10));
    const nowIso = new Date().toISOString();
    const extracted = syncProjectedTables ? extractOperationalRows(state) : null;

    return withTransaction(async (client) => {
      await query("SELECT pg_advisory_xact_lock($1)", [SNAPSHOT_ADVISORY_LOCK_KEY], client);
      const inspected = await verifyCoreSchema(client);

      const snapMeta = inspected.tables.mok_store_snapshots;
      const snapIdCol = snapMeta.columnsByName.id;
      const snapCreatedCol = snapMeta.columnsByName.created_at;

      const cols = [];
      const placeholders = [];
      const params = [];

      if (!hasServerDefault(snapIdCol)) {
        const nextRes = await query(
          `SELECT COALESCE(MAX("id"), 0) + 1 AS next_id FROM ${quoteIdent(cleanSchema)}."mok_store_snapshots"`,
          [],
          client
        );
        params.push(Number(nextRes.rows?.[0]?.next_id ?? 1));
        cols.push('"id"');
        placeholders.push(`$${params.length}::bigint`);
      }

      params.push(resolvedSourceFile);
      cols.push('"source_file"');
      placeholders.push(`$${params.length}`);

      params.push(sha256);
      cols.push('"sha256"');
      placeholders.push(`$${params.length}`);

      params.push(Number.isInteger(resolvedSchemaVersion) ? resolvedSchemaVersion : null);
      cols.push('"schema_version"');
      placeholders.push(`$${params.length}::integer`);

      params.push(serialized);
      cols.push('"payload"');
      placeholders.push(`$${params.length}::jsonb`);

      if (!hasServerDefault(snapCreatedCol)) {
        params.push(nowIso);
        cols.push('"created_at"');
        placeholders.push(`$${params.length}::timestamptz`);
      }

      const insertRes = await query(
        `INSERT INTO ${quoteIdent(cleanSchema)}."mok_store_snapshots" (${cols.join(", ")})
         VALUES (${placeholders.join(", ")})
         RETURNING "id", "created_at", "schema_version"`,
        params,
        client
      );
      const inserted = insertRes.rows?.[0] || {};
      const snapshotId = inserted.id !== null && inserted.id !== undefined ? Number(inserted.id) : null;
      const createdAt = inserted.created_at ? new Date(inserted.created_at).toISOString() : nowIso;

      if (snapshotId === null || !Number.isFinite(snapshotId)) {
        throw new PgStoreError(
          "PG_SNAPSHOT_ID_MISSING",
          "شناسه snapshot جدید از mok_store_snapshots برگردانده نشد.",
          { status: 500 }
        );
      }

      let syncReport = null;
      if (syncProjectedTables && extracted) {
        const usersSync = await syncProjectedTable({
          client,
          tableMeta: inspected.tables.mok_users,
          tableName: "mok_users",
          keyCol: "user_key",
          keyCast: "text",
          rows: extracted.users,
          snapshotId,
          importedAt: createdAt,
          allowEmptyReconcile: false,
        });
        const adminsSync = await syncProjectedTable({
          client,
          tableMeta: inspected.tables.mok_admins,
          tableName: "mok_admins",
          keyCol: "admin_key",
          keyCast: "text",
          rows: extracted.admins,
          snapshotId,
          importedAt: createdAt,
          allowEmptyReconcile: false,
        });
        const requestsSync = await syncProjectedTable({
          client,
          tableMeta: inspected.tables.mok_requests,
          tableName: "mok_requests",
          keyCol: "request_index",
          keyCast: "integer",
          extraColumns: [{ name: "request_id" }],
          rows: extracted.requests,
          snapshotId,
          importedAt: createdAt,
          allowEmptyReconcile: true,
        });
        const auditLogsSync = await syncProjectedTable({
          client,
          tableMeta: inspected.tables.mok_audit_logs,
          tableName: "mok_audit_logs",
          keyCol: "log_index",
          keyCast: "integer",
          rows: extracted.auditLogs,
          snapshotId,
          importedAt: createdAt,
          allowEmptyReconcile: true,
        });

        syncReport = {
          users: usersSync,
          admins: adminsSync,
          requests: requestsSync,
          auditLogs: auditLogsSync,
        };
        lastSyncStrategies = {
          mok_users: usersSync.strategy,
          mok_admins: adminsSync.strategy,
          mok_requests: requestsSync.strategy,
          mok_audit_logs: auditLogsSync.strategy,
        };
      }

      if (Number.isInteger(resolvedSchemaVersion)) {
        lastKnownSchemaVersion = resolvedSchemaVersion;
      }

      return {
        saved: true,
        snapshotId,
        sourceFile: resolvedSourceFile,
        sha256,
        schemaVersion: Number.isInteger(resolvedSchemaVersion) ? resolvedSchemaVersion : null,
        byteSize,
        savedAt: createdAt,
        syncReport,
      };
    });
  }

  async function getConsistencyStatus() {
    await verifyCoreSchema();
    const qSchema = quoteIdent(cleanSchema);
    const snapRes = await query(
      `SELECT "id", "source_file", "sha256", "schema_version", "created_at",
              CASE WHEN jsonb_typeof("payload"->'users') = 'object'
                   THEN (SELECT COUNT(*)::bigint FROM jsonb_object_keys("payload"->'users'))
                   ELSE 0 END AS users_count,
              CASE WHEN jsonb_typeof("payload"->'admins') = 'object'
                   THEN (SELECT COUNT(*)::bigint FROM jsonb_object_keys("payload"->'admins'))
                   ELSE 0 END AS admins_count,
              CASE WHEN jsonb_typeof("payload"->'requests') = 'array'
                   THEN jsonb_array_length("payload"->'requests')
                   ELSE 0 END AS requests_count,
              CASE WHEN jsonb_typeof("payload"->'auditLogs') = 'array'
                   THEN jsonb_array_length("payload"->'auditLogs')
                   ELSE 0 END AS audit_logs_count
       FROM ${qSchema}."mok_store_snapshots"
       ORDER BY "id" DESC
       LIMIT 1`
    );

    const latest = snapRes.rows?.[0];
    if (!latest) {
      return {
        hasSnapshot: false,
        consistent: true,
        snapshotId: null,
        snapshotCounts: { users: 0, admins: 0, requests: 0, auditLogs: 0 },
        tableCounts: { users: 0, admins: 0, requests: 0, auditLogs: 0 },
        tableCountsForSnapshot: { users: 0, admins: 0, requests: 0, auditLogs: 0 },
        syncStrategies: lastSyncStrategies,
      };
    }

    const snapshotId = Number(latest.id);
    const [uRes, aRes, rRes, lRes] = await Promise.all([
      query(`SELECT COUNT(*)::bigint AS total, COUNT(*) FILTER (WHERE "snapshot_id" = $1::bigint)::bigint AS for_snap FROM ${qSchema}."mok_users"`, [snapshotId]),
      query(`SELECT COUNT(*)::bigint AS total, COUNT(*) FILTER (WHERE "snapshot_id" = $1::bigint)::bigint AS for_snap FROM ${qSchema}."mok_admins"`, [snapshotId]),
      query(`SELECT COUNT(*)::bigint AS total, COUNT(*) FILTER (WHERE "snapshot_id" = $1::bigint)::bigint AS for_snap FROM ${qSchema}."mok_requests"`, [snapshotId]),
      query(`SELECT COUNT(*)::bigint AS total, COUNT(*) FILTER (WHERE "snapshot_id" = $1::bigint)::bigint AS for_snap FROM ${qSchema}."mok_audit_logs"`, [snapshotId]),
    ]);

    const snapshotCounts = {
      users: Number(latest.users_count || 0),
      admins: Number(latest.admins_count || 0),
      requests: Number(latest.requests_count || 0),
      auditLogs: Number(latest.audit_logs_count || 0),
    };
    const tableCounts = {
      users: Number(uRes.rows?.[0]?.total || 0),
      admins: Number(aRes.rows?.[0]?.total || 0),
      requests: Number(rRes.rows?.[0]?.total || 0),
      auditLogs: Number(lRes.rows?.[0]?.total || 0),
    };
    const tableCountsForSnapshot = {
      users: Number(uRes.rows?.[0]?.for_snap || 0),
      admins: Number(aRes.rows?.[0]?.for_snap || 0),
      requests: Number(rRes.rows?.[0]?.for_snap || 0),
      auditLogs: Number(lRes.rows?.[0]?.for_snap || 0),
    };

    const matchesSnapshotRows =
      tableCountsForSnapshot.users === snapshotCounts.users &&
      tableCountsForSnapshot.admins === snapshotCounts.admins &&
      tableCountsForSnapshot.requests === snapshotCounts.requests &&
      tableCountsForSnapshot.auditLogs === snapshotCounts.auditLogs;

    return {
      hasSnapshot: true,
      consistent: matchesSnapshotRows,
      snapshotId,
      sourceFile: String(latest.source_file || ""),
      sha256: String(latest.sha256 || ""),
      schemaVersion: latest.schema_version === null || latest.schema_version === undefined ? null : Number(latest.schema_version),
      createdAt: latest.created_at ? new Date(latest.created_at).toISOString() : null,
      snapshotCounts,
      tableCounts,
      tableCountsForSnapshot,
      syncStrategies: lastSyncStrategies,
    };
  }

  async function close() {
    if (!pool) return;
    const toClose = pool;
    pool = null;
    poolInitPromise = null;
    if (typeof toClose.end === "function") {
      await toClose.end();
    }
  }

  return {
    schema: cleanSchema,
    knownCoreTables: KNOWN_CORE_TABLES,
    exactCoreColumns: EXACT_CORE_COLUMNS,
    ensurePool,
    ping,
    query,
    withTransaction,
    inspectSchema,
    verifyCoreSchema,
    listCoreTablesStatus,
    loadLatestSnapshot,
    getLatestSnapshotMeta,
    saveSnapshot,
    getConsistencyStatus,
    close,
  };
}
