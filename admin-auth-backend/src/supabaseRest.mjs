/**
 * Server-side Supabase PostgREST adapter for BTMO Auth Backend.
 * Uses SUPABASE_URL and SUPABASE_SECRET_KEY strictly on the server (never in Android APK).
 */

export function buildSupabaseHeaders(secretKey, extra = {}) {
  const headers = {
    apikey: secretKey,
    Accept: "application/json",
    "Content-Type": "application/json; charset=utf-8",
    ...extra,
  };
  // Legacy service_role JWTs require Authorization: Bearer <jwt>; sb_secret_ keys authenticate via apikey.
  if (!secretKey.startsWith("sb_secret_")) {
    headers.Authorization = `Bearer ${secretKey}`;
  }
  return headers;
}

export class SupabaseAdminRest {
  constructor({ supabaseUrl, secretKey, fetchImpl = fetch }) {
    if (!supabaseUrl || !secretKey) {
      throw new Error("SUPABASE_URL and SUPABASE_SECRET_KEY are required on the server.");
    }
    this.baseUrl = String(supabaseUrl).trim().replace(/\/+$/, "");
    this.secretKey = String(secretKey).trim();
    this.fetch = fetchImpl;
  }

  async request(method, table, { filters = {}, select = "*", body = null, prefer = null } = {}) {
    const params = new URLSearchParams();
    if (method === "GET" && select) {
      params.set("select", select);
    }
    for (const [col, expr] of Object.entries(filters)) {
      if (expr !== undefined && expr !== null) {
        params.set(col, String(expr));
      }
    }
    const qs = params.toString();
    const url = `${this.baseUrl}/rest/v1/${encodeURIComponent(table)}${qs ? `?${qs}` : ""}`;

    const extra = {};
    if (prefer) extra.Prefer = prefer;
    const res = await this.fetch(url, {
      method,
      headers: buildSupabaseHeaders(this.secretKey, extra),
      body: body !== null ? JSON.stringify(body) : undefined,
    });

    const text = await res.text();
    let parsed = null;
    if (text) {
      try {
        parsed = JSON.parse(text);
      } catch {
        parsed = { raw: text };
      }
    }
    if (!res.ok) {
      const errMsg = parsed?.message || parsed?.error || `Supabase HTTP ${res.status}`;
      const err = new Error(errMsg);
      err.status = res.status;
      err.code = parsed?.code || `HTTP_${res.status}`;
      throw err;
    }
    return parsed;
  }

  async selectAll(table, filters = {}, select = "*") {
    const rows = await this.request("GET", table, { filters, select });
    return Array.isArray(rows) ? rows : [];
  }

  async selectOne(table, filters = {}, select = "*") {
    const rows = await this.selectAll(table, { ...filters, limit: "1" }, select);
    return rows[0] || null;
  }

  async insertOne(table, row) {
    const rows = await this.request("POST", table, {
      body: row,
      prefer: "return=representation",
    });
    return Array.isArray(rows) ? rows[0] : rows;
  }

  async upsertOne(table, row, onConflict = "id") {
    const rows = await this.request("POST", table, {
      filters: { on_conflict: onConflict },
      body: row,
      prefer: "resolution=merge-duplicates,return=representation",
    });
    return Array.isArray(rows) ? rows[0] : rows;
  }

  async updateWhere(table, filters, patch) {
    const rows = await this.request("PATCH", table, {
      filters,
      body: patch,
      prefer: "return=representation",
    });
    return Array.isArray(rows) ? rows : [];
  }

  async deleteWhere(table, filters) {
    return this.request("DELETE", table, {
      filters,
      prefer: "return=minimal",
    });
  }
}
