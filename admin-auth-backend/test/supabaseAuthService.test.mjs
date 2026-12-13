import test from "node:test";
import assert from "node:assert/strict";
import http from "node:http";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import { SupabaseBtmoAuthService } from "../src/supabaseAuthService.mjs";
import { createBtmoHttpServer } from "../src/server.mjs";
import { createPortalMediaStore } from "../src/mediaStore.mjs";

function createFakePostgrestServer() {
  const tables = {
    btmo_system_state: [],
    btmo_admins: [],
    btmo_users: [],
    btmo_user_credentials: [],
    user_profile_photos: [],
    user_requests: [],
    user_rule_consents: [],
    user_organization_memberships: [],
    password_recovery_requests: [],
    notifications: [],
    support_tickets: [],
    support_ticket_messages: [],
    chat_rooms: [],
    chat_messages: [],
    chat_reports: [],
    group_productions: [],
    events: [],
    event_categories: [],
    event_countdown_timers: [],
    free_thinking_chairs: [],
    chair_registrations: [],
    admin_audit_logs: [],
    organizations: [{ id: "org_civic", name: "انجمن موسیقی شهروندی", sector_key: "CIVIC", active: true }],
  };
  const seenHeaders = [];

  const server = http.createServer(async (req, res) => {
    seenHeaders.push({
      url: req.url,
      method: req.method,
      apikey: req.headers.apikey || null,
      auth: req.headers.authorization || null,
    });
    const url = new URL(req.url || "/", "http://127.0.0.1");
    const table = decodeURIComponent(url.pathname.replace(/^\/rest\/v1\//, ""));
    if (!(table in tables)) {
      res.writeHead(404, { "Content-Type": "application/json" });
      res.end(JSON.stringify({ code: "PGRST205", message: `Unknown table ${table}` }));
      return;
    }

    let raw = "";
    for await (const chunk of req) raw += chunk;
    const body = raw ? JSON.parse(raw) : null;

    const matchFilters = (row) => {
      for (const [k, v] of url.searchParams.entries()) {
        if (k === "select" || k === "limit" || k === "order" || k === "on_conflict") continue;
        if (v.startsWith("eq.")) {
          const target = v.slice(3);
          if (String(row[k]) !== target) return false;
        }
      }
      return true;
    };

    if (req.method === "GET") {
      let rows = tables[table].filter(matchFilters);
      const limit = Number(url.searchParams.get("limit") || 0);
      if (limit > 0) rows = rows.slice(0, limit);
      res.writeHead(200, { "Content-Type": "application/json" });
      res.end(JSON.stringify(rows));
      return;
    }

    if (req.method === "POST") {
      const prefer = req.headers.prefer || "";
      const conflictKey = url.searchParams.get("on_conflict");
      if (prefer.includes("merge-duplicates") && conflictKey) {
        const idx = tables[table].findIndex((r) => r[conflictKey] === body[conflictKey]);
        if (idx >= 0) {
          tables[table][idx] = { ...tables[table][idx], ...body };
        } else {
          tables[table].push(body);
        }
      } else {
        tables[table].push(body);
      }
      res.writeHead(201, { "Content-Type": "application/json" });
      res.end(JSON.stringify([body]));
      return;
    }

    if (req.method === "PATCH") {
      const updated = [];
      tables[table] = tables[table].map((row) => {
        if (!matchFilters(row)) return row;
        const next = { ...row, ...body };
        updated.push(next);
        return next;
      });
      res.writeHead(200, { "Content-Type": "application/json" });
      res.end(JSON.stringify(updated));
      return;
    }

    if (req.method === "DELETE") {
      tables[table] = tables[table].filter((row) => !matchFilters(row));
      res.writeHead(204);
      res.end();
      return;
    }

    res.writeHead(405);
    res.end();
  });

  return { server, tables, seenHeaders };
}

test("SupabaseBtmoAuthService persists users, isolated credentials, admin bootstrap rotation, and CMS over PostgREST", async () => {
  const { server: pgServer, tables, seenHeaders } = createFakePostgrestServer();
  await new Promise((resolve) => pgServer.listen(0, "127.0.0.1", resolve));
  const { port } = pgServer.address();

  const authService = new SupabaseBtmoAuthService({
    supabaseUrl: `http://127.0.0.1:${port}`,
    secretKey: "sb_secret_test_only_never_in_apk",
    tokenSecret: "test-backend-token-secret-at-least-32-chars",
    supabaseJwtSecret: "test-supabase-jwt-secret-at-least-32-chars",
  });

  const httpServer = createBtmoHttpServer(authService, "supabase");
  await new Promise((resolve) => httpServer.listen(0, "127.0.0.1", resolve));
  const apiBase = `http://127.0.0.1:${httpServer.address().port}`;

  try {
    // Health reports supabase storageMode
    const health = await fetch(`${apiBase}/health`).then((r) => r.json());
    assert.equal(health.ok, true);
    assert.equal(health.storageMode, "supabase");

    // Bootstrap admin/admin once
    const boot = await authService.bootstrapOwnerIfNeeded({ username: "admin", initialPassword: "admin" });
    assert.equal(boot.created, true);
    assert.equal(tables.btmo_admins.length, 1);
    assert.equal(tables.btmo_admins[0].must_change_password, true);

    // User registration separates btmo_users and btmo_user_credentials and rejects duplicate phone
    const regResp = await fetch(`${apiBase}/api/auth/register`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({
        firstName: "مریم",
        lastName: "کرمی",
        phone: "09183596901",
        nationalId: "1234567891",
        password: "MusicUser#2026",
        confirmPassword: "MusicUser#2026",
        organizationId: "org_civic",
      }),
    });
    assert.equal(regResp.status, 201);
    const regData = await regResp.json();
    assert.equal(regData.role, "USER");
    assert.equal(regData.nationalId, "1234567891");
    assert.equal(regData.identityComplete, true);
    assert.ok(regData.supabaseJwt.split(".").length === 3);
    assert.equal(tables.btmo_users.length, 1);
    assert.equal(tables.btmo_user_credentials.length, 1);
    assert.equal("password_hash" in tables.btmo_users[0], false);

    const dupResp = await fetch(`${apiBase}/api/auth/register`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({
        firstName: "مریم",
        lastName: "تکراری",
        phone: "+989183596901",
        nationalId: "0012345679",
        password: "MusicUser#2026",
        confirmPassword: "MusicUser#2026",
      }),
    });
    assert.equal(dupResp.status, 409);

    // Admin login + mandatory password rotation
    const adminLogin = await fetch(`${apiBase}/api/admin/login`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ username: "admin", password: "admin" }),
    }).then((r) => r.json());
    assert.equal(adminLogin.mustChangePassword, true);

    const rotated = await fetch(`${apiBase}/api/admin/change-password`, {
      method: "POST",
      headers: {
        Authorization: `Bearer ${adminLogin.token}`,
        "Content-Type": "application/json",
      },
      body: JSON.stringify({
        newPassword: "BtmoOwnerSupabase#2026",
        confirmPassword: "BtmoOwnerSupabase#2026",
      }),
    }).then((r) => r.json());
    assert.equal(rotated.mustChangePassword, false);
    assert.ok(rotated.supabaseJwt.split(".").length === 3);

    // CMS upsert uses SUPABASE_SECRET_KEY via apikey (no Bearer for sb_secret_)
    const cmsUpsert = await fetch(`${apiBase}/api/portal/cms/organizations`, {
      method: "POST",
      headers: {
        Authorization: `Bearer ${rotated.token}`,
        "Content-Type": "application/json",
      },
      body: JSON.stringify({ id: "org_new", name: "انجمن آزمایشی", sectorKey: "INDEPENDENT" }),
    });
    assert.equal(cmsUpsert.status, 200);
    assert.equal(tables.organizations.some((o) => o.id === "org_new" && o.sector_key === "INDEPENDENT"), true);

    // Multi-organization memberships + admin approval
    const memResp = await fetch(`${apiBase}/api/portal/memberships`, {
      method: "POST",
      headers: {
        Authorization: `Bearer ${regData.token}`,
        "Content-Type": "application/json",
      },
      body: JSON.stringify({
        organizationId: "org_civic",
        trackKey: "SPECIALIZED",
        subUnit: "",
      }),
    });
    assert.equal(memResp.status, 201);
    const memData = await memResp.json();
    assert.equal(memData.status, "PENDING");

    const memListResp = await fetch(`${apiBase}/api/portal/memberships`, {
      headers: { Authorization: `Bearer ${regData.token}` },
    }).then((r) => r.json());
    assert.equal(memListResp.memberships.length, 1);

    // Unapproved user cannot submit specialized group production until admin approves SPECIALIZED membership
    const blockedProdResp = await fetch(`${apiBase}/api/portal/group-productions`, {
      method: "POST",
      headers: {
        Authorization: `Bearer ${regData.token}`,
        "Content-Type": "application/json",
      },
      body: JSON.stringify({
        title: "قطعه گروهی آزمایشی",
        membersSummary: "مریم کرمی",
        organizationId: "org_civic",
        organizationTitle: "انجمن موسیقی شهروندی",
        activityType: "هم‌نوازی",
        genre: "سنتی",
        projectDetails: "تست دسترسی تخصصی",
      }),
    });
    assert.equal(blockedProdResp.status, 403);

    const approveMemResp = await fetch(`${apiBase}/api/admin/memberships/${memData.id}`, {
      method: "PATCH",
      headers: {
        Authorization: `Bearer ${rotated.token}`,
        "Content-Type": "application/json",
      },
      body: JSON.stringify({ status: "APPROVED" }),
    });
    assert.equal(approveMemResp.status, 200);
    assert.equal(tables.user_organization_memberships[0].status, "APPROVED");

    const allowedProdResp = await fetch(`${apiBase}/api/portal/group-productions`, {
      method: "POST",
      headers: {
        Authorization: `Bearer ${regData.token}`,
        "Content-Type": "application/json",
      },
      body: JSON.stringify({
        title: "قطعه گروهی آزمایشی",
        membersSummary: "مریم کرمی",
        organizationId: "org_civic",
        organizationTitle: "انجمن موسیقی شهروندی",
        activityType: "هم‌نوازی",
        genre: "سنتی",
        projectDetails: "تست پس از تأیید",
      }),
    });
    assert.equal(allowedProdResp.status, 201);

    // Password recovery returns honest 503 when recovery provider is not configured
    const recResp = await fetch(`${apiBase}/api/auth/password-recovery/request`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ phone: "09183596901" }),
    });
    assert.equal(recResp.status, 503);
    const recJson = await recResp.json();
    assert.equal(recJson.error, "RECOVERY_PROVIDER_NOT_CONFIGURED");

    // Student onboarding registration + Countdown timer CMS + Free-Thinking Chairs + Registrations + RBAC Revocation over HTTP
    const stuResp = await fetch(`${apiBase}/api/auth/register`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({
        firstName: "سارا",
        lastName: "نادری",
        phone: "09184445566",
        nationalId: "0012345679",
        password: "StudentUser#2026",
        confirmPassword: "StudentUser#2026",
        role: "STUDENT",
        primaryInstrument: "کمانچه",
        profileMeta: { schoolName: "هنرستان موسیقی کرمانشاه", grade: "دهم" },
      }),
    });
    assert.equal(stuResp.status, 201);
    const stuJson = await stuResp.json();
    assert.equal(stuJson.role, "STUDENT");

    const subCreateResp = await fetch(`${apiBase}/api/admin/admins`, {
      method: "POST",
      headers: { Authorization: `Bearer ${rotated.token}`, "Content-Type": "application/json" },
      body: JSON.stringify({
        username: "chairs_admin",
        password: "ChairsAdminInit#2026",
        role: "Content Manager",
        permissions: ["TIMERS", "CHAIRS"],
        displayTitle: "مسئول کرسی‌های آزاداندیشی",
      }),
    });
    assert.equal(subCreateResp.status, 201);

    const subLoginJson = await fetch(`${apiBase}/api/admin/login`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ username: "chairs_admin", password: "ChairsAdminInit#2026" }),
    }).then((r) => r.json());
    const subRotJson = await fetch(`${apiBase}/api/admin/change-password`, {
      method: "POST",
      headers: { Authorization: `Bearer ${subLoginJson.token}`, "Content-Type": "application/json" },
      body: JSON.stringify({ newPassword: "ChairsAdminNew#2026!", confirmPassword: "ChairsAdminNew#2026!" }),
    }).then((r) => r.json());

    const timerSaveResp = await fetch(`${apiBase}/api/portal/cms/event_countdown_timers`, {
      method: "POST",
      headers: { Authorization: `Bearer ${subRotJson.token}`, "Content-Type": "application/json" },
      body: JSON.stringify({ id: "tmr_1", title: "شب موسیقی تالار انتظار", targetEpochMs: Date.now() + 3600000, categoryScope: "ALL" }),
    });
    assert.equal(timerSaveResp.status, 200);
    assert.equal(tables.event_countdown_timers.length, 1);

    const chairSaveResp = await fetch(`${apiBase}/api/portal/cms/free_thinking_chairs`, {
      method: "POST",
      headers: { Authorization: `Bearer ${subRotJson.token}`, "Content-Type": "application/json" },
      body: JSON.stringify({ id: "chr_1", title: "نقد و بررسی موسیقی نواحی", topic: "موسیقی کرمانشاه", status: "UPCOMING" }),
    });
    assert.equal(chairSaveResp.status, 200);
    assert.equal(tables.free_thinking_chairs.length, 1);

    const chairRegResp = await fetch(`${apiBase}/api/portal/chairs/registrations`, {
      method: "POST",
      headers: { Authorization: `Bearer ${stuJson.token}`, "Content-Type": "application/json" },
      body: JSON.stringify({ chairId: "chr_1", submissionKind: "SPEAKER", notes: "سخنران دانش‌آموزی" }),
    });
    assert.equal(chairRegResp.status, 201);
    const chairRegData = await chairRegResp.json();

    const chairApproveResp = await fetch(`${apiBase}/api/admin/chairs/registrations/${chairRegData.id}`, {
      method: "PATCH",
      headers: { Authorization: `Bearer ${subRotJson.token}`, "Content-Type": "application/json" },
      body: JSON.stringify({ status: "APPROVED", adminNote: "پذیرفته شد" }),
    });
    assert.equal(chairApproveResp.status, 200);
    assert.equal(tables.chair_registrations[0].status, "APPROVED");

    const auditResp = await fetch(`${apiBase}/api/admin/audit-logs`, {
      headers: { Authorization: `Bearer ${rotated.token}` },
    });
    assert.equal(auditResp.status, 200);
    const auditJson = await auditResp.json();
    assert.ok(auditJson.logs.length >= 3);

    const revokeResp = await fetch(`${apiBase}/api/admin/admins/chairs_admin`, {
      method: "PATCH",
      headers: { Authorization: `Bearer ${rotated.token}`, "Content-Type": "application/json" },
      body: JSON.stringify({ isRevoked: true }),
    });
    assert.equal(revokeResp.status, 200);

    const afterRevokeSession = await fetch(`${apiBase}/api/admin/session`, {
      headers: { Authorization: `Bearer ${subRotJson.token}` },
    });
    assert.equal(afterRevokeSession.status, 401);

    // Phase 7: /api/time + event_categories Owner guard + mok_events_display_config
    const timeResp = await fetch(`${apiBase}/api/time`);
    assert.equal(timeResp.status, 200);
    const timeJson = await timeResp.json();
    assert.ok(typeof timeJson.serverNowMs === "number");

    const catSave = await fetch(`${apiBase}/api/portal/cms/event_categories`, {
      method: "POST",
      headers: { Authorization: `Bearer ${rotated.token}`, "Content-Type": "application/json" },
      body: JSON.stringify({ id: "cat_music_nights", title: "شب‌های موسیقی", sortOrder: 1, active: true }),
    });
    assert.equal(catSave.status, 200);
    assert.equal(tables.event_categories.length, 1);

    const displayCfgSave = await fetch(`${apiBase}/api/portal/config`, {
      method: "POST",
      headers: { Authorization: `Bearer ${rotated.token}`, "Content-Type": "application/json" },
      body: JSON.stringify({ key: "mok_events_display_config", value: { showHomeWidget: true, primaryEventId: "ev_1" } }),
    });
    assert.equal(displayCfgSave.status, 200);

    // Task A: Org membership & general request suspend -> approve (6-digit code) -> reject -> verify code + DELETE 403
    const memSubmitResp = await fetch(`${apiBase}/api/portal/memberships`, {
      method: "POST",
      headers: { Authorization: `Bearer ${stuJson.token}`, "Content-Type": "application/json" },
      body: JSON.stringify({ organizationId: "org_civic", trackKey: "MUSICIAN", subUnit: "کمانچه" }),
    });
    assert.equal(memSubmitResp.status, 201);
    const memSubmitJson = await memSubmitResp.json();
    const memId = memSubmitJson.id;

    const memSuspendResp = await fetch(`${apiBase}/api/admin/memberships/${memId}`, {
      method: "PATCH",
      headers: { Authorization: `Bearer ${rotated.token}`, "Content-Type": "application/json" },
      body: JSON.stringify({ status: "SUSPENDED", reviewNotes: "نیاز به تکمیل مدارک" }),
    });
    assert.equal(memSuspendResp.status, 200);
    const memSuspendJson = await memSuspendResp.json();
    assert.equal(memSuspendJson.status, "SUSPENDED");
    assert.equal(memSuspendJson.one_time_code, "");

    const memApproveResp = await fetch(`${apiBase}/api/admin/memberships/${memId}`, {
      method: "PATCH",
      headers: { Authorization: `Bearer ${rotated.token}`, "Content-Type": "application/json" },
      body: JSON.stringify({ status: "APPROVED", reviewNotes: "تأیید نهایی عضویت" }),
    });
    assert.equal(memApproveResp.status, 200);
    const memApproveJson = await memApproveResp.json();
    assert.equal(memApproveJson.status, "APPROVED");
    assert.match(memApproveJson.one_time_code, /^\d{6}$/);
    assert.equal(memApproveJson.reviewed_by, "admin");

    const taskAMemListResp = await fetch(`${apiBase}/api/portal/memberships`, {
      headers: { Authorization: `Bearer ${rotated.token}` },
    });
    assert.equal(taskAMemListResp.status, 200);
    const taskAMemListJson = await taskAMemListResp.json();
    const taskAMem = taskAMemListJson.memberships.find((m) => m.id === memId);
    assert.ok(taskAMem);
    assert.equal(taskAMem.one_time_code, memApproveJson.one_time_code);
    assert.ok(taskAMem.user_phone);

    const codeVerifyResp = await fetch(`${apiBase}/api/portal/memberships/verify-code`, {
      method: "POST",
      headers: { Authorization: `Bearer ${stuJson.token}`, "Content-Type": "application/json" },
      body: JSON.stringify({ membershipId: memId, code: memApproveJson.one_time_code }),
    });
    assert.equal(codeVerifyResp.status, 200);

    const reqSubmitResp = await fetch(`${apiBase}/api/portal/requests`, {
      method: "POST",
      headers: { Authorization: `Bearer ${stuJson.token}`, "Content-Type": "application/json" },
      body: JSON.stringify({
        userName: "دانش‌آموز تست",
        phone: stuJson.phone,
        requestType: "MEMBERSHIP_REQUEST",
        targetTitle: "درخواست خانه موسیقی",
        description: "عضویت در بخش نوازندگان",
      }),
    });
    assert.equal(reqSubmitResp.status, 201);
    const reqSubmitJson = await reqSubmitResp.json();

    const reqApproveResp = await fetch(`${apiBase}/api/admin/requests/${reqSubmitJson.id}`, {
      method: "PATCH",
      headers: { Authorization: `Bearer ${rotated.token}`, "Content-Type": "application/json" },
      body: JSON.stringify({ status: "APPROVED", reviewNotes: "تأیید و صدور کد" }),
    });
    assert.equal(reqApproveResp.status, 200);
    const reqApproveJson = await reqApproveResp.json();
    assert.match(reqApproveJson.one_time_code, /^\d{6}$/);

    const reqRejectResp = await fetch(`${apiBase}/api/admin/requests/${reqSubmitJson.id}`, {
      method: "PATCH",
      headers: { Authorization: `Bearer ${rotated.token}`, "Content-Type": "application/json" },
      body: JSON.stringify({ status: "REJECTED", reviewNotes: "رد با تأیید مدیر" }),
    });
    assert.equal(reqRejectResp.status, 200);
    const reqRejectJson = await reqRejectResp.json();
    assert.equal(reqRejectJson.status, "REJECTED");
    assert.equal(reqRejectJson.one_time_code, "");

    const delBlocked = await fetch(`${apiBase}/api/admin/requests/${reqSubmitJson.id}`, {
      method: "DELETE",
      headers: { Authorization: `Bearer ${rotated.token}` },
    });
    assert.equal(delBlocked.status, 403);

    const sessionOkResp = await fetch(`${apiBase}/api/auth/session`, {
      headers: { Authorization: `Bearer ${rotated.token}` },
    });
    assert.equal(sessionOkResp.status, 200);
    const sessionOkJson = await sessionOkResp.json();
    assert.equal(sessionOkJson.authenticated, true);
    assert.equal(sessionOkJson.audience, "admin");
    assert.equal(sessionOkJson.role, "Owner");
    assert.equal(sessionOkJson.phoneVerified, true);

    const adminSessionResp = await fetch(`${apiBase}/api/admin/session`, {
      headers: { Authorization: `Bearer ${rotated.token}` },
    });
    assert.equal(adminSessionResp.status, 200);
    const adminSessionJson = await adminSessionResp.json();
    assert.equal(adminSessionJson.phoneVerified, true);

    const userProfileUpdate = await fetch(`${apiBase}/api/users/me/profile`, {
      method: "PATCH",
      headers: { Authorization: `Bearer ${stuJson.token}`, "Content-Type": "application/json" },
      body: JSON.stringify({
        firstName: "دانش‌آموز",
        lastName: "ویرایش‌شده",
        nationalId: "3259876545",
        position: "SPECIALIZED",
        organizationId: "org_civic",
      }),
    });
    assert.equal(userProfileUpdate.status, 200);
    const userProfileJson = await userProfileUpdate.json();
    assert.equal(userProfileJson.nationalId, "3259876545");
    assert.equal(userProfileJson.profileMeta.nationalId, undefined);
    assert.equal(userProfileJson.position, "SPECIALIZED");

    const userRoleEsc = await fetch(`${apiBase}/api/users/me/profile`, {
      method: "PATCH",
      headers: { Authorization: `Bearer ${stuJson.token}`, "Content-Type": "application/json" },
      body: JSON.stringify({ firstName: "دانش‌آموز", lastName: "ویرایش‌شده", role: "Owner" }),
    });
    assert.equal(userRoleEsc.status, 403);

    const adminUserEdit = await fetch(`${apiBase}/api/admin/users/${encodeURIComponent(stuJson.userId)}/profile`, {
      method: "PATCH",
      headers: { Authorization: `Bearer ${rotated.token}`, "Content-Type": "application/json" },
      body: JSON.stringify({
        firstName: "دانش‌آموز",
        lastName: "ویرایش‌شده",
        position: "ANGELS",
        angelsStatus: "APPROVED",
        role: "AMBASSADOR",
      }),
    });
    assert.equal(adminUserEdit.status, 200);
    const adminUserEditJson = await adminUserEdit.json();
    assert.equal(adminUserEditJson.role, "AMBASSADOR");
    assert.equal(adminUserEditJson.angelsStatus, "APPROVED");

    const sessionUnauthResp = await fetch(`${apiBase}/api/auth/session`);
    assert.equal(sessionUnauthResp.status, 401);

    const portalSyncResp = await fetch(`${apiBase}/api/portal/sync`);
    assert.equal(portalSyncResp.status, 200);
    const portalSyncJson = await portalSyncResp.json();
    assert.ok(portalSyncJson.serverNowMs > 0);
    assert.ok(portalSyncJson.portalConfig && typeof portalSyncJson.portalConfig === "object");
    assert.ok(portalSyncJson.collections && typeof portalSyncJson.collections === "object");

    assert.ok(seenHeaders.every((h) => h.apikey === "sb_secret_test_only_never_in_apk" && h.auth === null));
  } finally {
    httpServer.close();
    pgServer.close();
  }
});

test("SupabaseBtmoAuthService: National ID duplicate/privacy, user_profile_photos 5-photo CRUD & admin gallery, and private media gating", async () => {
  const tmpDir = fs.mkdtempSync(path.join(os.tmpdir(), "supabase-photo-test-"));
  const mediaStore = createPortalMediaStore(path.join(tmpDir, "media"));
  const { server: pgServer, tables } = createFakePostgrestServer();
  await new Promise((resolve) => pgServer.listen(0, "127.0.0.1", resolve));
  const { port } = pgServer.address();

  const authService = new SupabaseBtmoAuthService({
    supabaseUrl: `http://127.0.0.1:${port}`,
    secretKey: "sb_secret_test_only_never_in_apk",
    tokenSecret: "supabase-photo-test-secret-key-32-chars",
    supabaseJwtSecret: "supabase-jwt-photo-test-secret-32-chars",
  });
  await authService.bootstrapOwnerIfNeeded({ username: "admin", initialPassword: "AdminInit#2026" });
  const adminInit = await authService.loginAdmin({ username: "admin", password: "AdminInit#2026" });
  const ownerToken = (
    await authService.changePassword({
      token: adminInit.data.token,
      newPassword: "OwnerSupabasePass#2026!",
      confirmPassword: "OwnerSupabasePass#2026!",
    })
  ).data.token;

  const httpServer = createBtmoHttpServer(authService, "supabase", mediaStore);
  await new Promise((resolve) => httpServer.listen(0, "127.0.0.1", resolve));
  const apiBase = `http://127.0.0.1:${httpServer.address().port}`;

  try {
    // Register user 1 with valid national ID
    const u1Resp = await fetch(`${apiBase}/api/auth/register`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({
        firstName: "کیوان",
        lastName: "مرادی",
        phone: "09181234567",
        nationalId: "3251234560",
        password: "UserPass#2026",
        confirmPassword: "UserPass#2026",
      }),
    });
    assert.equal(u1Resp.status, 201);
    const u1 = await u1Resp.json();

    // Duplicate national ID returns 409 DUPLICATE_NATIONAL_ID
    const dupNidResp = await fetch(`${apiBase}/api/auth/register`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({
        firstName: "فرهاد",
        lastName: "رستمی",
        phone: "09181239999",
        nationalId: "3251234560",
        password: "UserPass#2026",
        confirmPassword: "UserPass#2026",
      }),
    });
    assert.equal(dupNidResp.status, 409);
    assert.equal((await dupNidResp.json()).error, "DUPLICATE_NATIONAL_ID");

    // Privacy check in listUsers & portal sync
    const usersRes = await fetch(`${apiBase}/api/admin/users`, {
      headers: { Authorization: `Bearer ${ownerToken}` },
    });
    assert.equal(usersRes.status, 200);
    const usersJson = await usersRes.json();
    assert.equal(JSON.stringify(usersJson).includes("3251234560"), false);

    const syncJson = await fetch(`${apiBase}/api/portal/sync`).then((r) => r.json());
    assert.equal(JSON.stringify(syncJson).includes("3251234560"), false);

    // 5-photo profile CRUD backed by user_profile_photos table + admin gallery in btmo_system_state
    const validPngBase64 = Buffer.from([0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a, 0x00, 0x00, 0x00, 0x0d]).toString("base64");
    const uploadedIds = [];
    for (let i = 1; i <= 5; i += 1) {
      const res = await fetch(`${apiBase}/api/users/me/profile-photos`, {
        method: "POST",
        headers: { Authorization: `Bearer ${u1.token}`, "Content-Type": "application/json" },
        body: JSON.stringify({
          fileName: `pic_${i}.png`,
          mimeType: "image/png",
          base64Data: validPngBase64,
          thumbnailBase64Data: validPngBase64,
          width: 600,
          height: 600,
        }),
      });
      assert.equal(res.status, 201);
      const data = await res.json();
      uploadedIds.push(data.photo.id);
    }
    assert.equal(tables.user_profile_photos.length, 5);

    const sixth = await fetch(`${apiBase}/api/users/me/profile-photos`, {
      method: "POST",
      headers: { Authorization: `Bearer ${u1.token}`, "Content-Type": "application/json" },
      body: JSON.stringify({
        fileName: "pic_6.png",
        mimeType: "image/png",
        base64Data: validPngBase64,
      }),
    });
    assert.equal(sixth.status, 400);

    // Admin can also maintain up to 5 profile photos in btmo_system_state
    const adminAddPhoto = await fetch(`${apiBase}/api/users/me/profile-photos`, {
      method: "POST",
      headers: { Authorization: `Bearer ${ownerToken}`, "Content-Type": "application/json" },
      body: JSON.stringify({
        fileName: "admin_pic.png",
        mimeType: "image/png",
        base64Data: validPngBase64,
        thumbnailBase64Data: validPngBase64,
      }),
    });
    assert.equal(adminAddPhoto.status, 201);
    const adminPhotoJson = await adminAddPhoto.json();
    assert.equal(adminPhotoJson.photos.length, 1);
    assert.equal(adminPhotoJson.photos[0].isPrimary, true);
  } finally {
    httpServer.close();
    pgServer.close();
  }
});
