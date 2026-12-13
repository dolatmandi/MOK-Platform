import test from "node:test";
import assert from "node:assert/strict";
import http from "node:http";
import crypto from "node:crypto";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import { BtmoAuthService } from "../src/authCore.mjs";
import { SupabaseBtmoAuthService } from "../src/supabaseAuthService.mjs";
import { createBtmoHttpServer } from "../src/server.mjs";
import { createPortalMediaStore } from "../src/mediaStore.mjs";

function encodeClientWsTextFrame(text) {
  const payload = Buffer.from(String(text), "utf8");
  const maskKey = crypto.randomBytes(4);
  const len = payload.length;
  let header;
  if (len < 126) {
    header = Buffer.alloc(2);
    header[0] = 0x81;
    header[1] = 0x80 | len;
  } else {
    header = Buffer.alloc(4);
    header[0] = 0x81;
    header[1] = 0x80 | 126;
    header.writeUInt16BE(len, 2);
  }
  const masked = Buffer.from(payload);
  for (let i = 0; i < masked.length; i++) masked[i] ^= maskKey[i % 4];
  return Buffer.concat([header, maskKey, masked]);
}

function decodeServerWsFrames(buf) {
  const frames = [];
  let offset = 0;
  while (offset + 2 <= buf.length) {
    const opcode = buf[offset] & 0x0f;
    let len = buf[offset + 1] & 0x7f;
    let cursor = offset + 2;
    if (len === 126) {
      if (cursor + 2 > buf.length) break;
      len = buf.readUInt16BE(cursor);
      cursor += 2;
    }
    if (cursor + len > buf.length) break;
    frames.push({ opcode, text: buf.subarray(cursor, cursor + len).toString("utf8") });
    offset = cursor + len;
  }
  return frames;
}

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
    recovery_attempts: [],
    recovery_audit_logs: [],
    identity_change_requests: [],
    section_memberships: [],
    section_membership_audit_logs: [],
    audio_rooms: [],
    audio_room_participants: [],
  };

  const server = http.createServer(async (req, res) => {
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
          if (String(row[k]) !== v.slice(3)) return false;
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
        const cols = conflictKey.split(",");
        const idx = tables[table].findIndex((r) => cols.every((c) => r[c] === body[c]));
        if (idx >= 0) tables[table][idx] = { ...tables[table][idx], ...body };
        else tables[table].push(body);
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

  return { server, tables };
}

test("Section 2: Passwordless identity recovery restores original userId, memberships, and enforces rate-limit/step-up/privacy", async () => {
  const tmpDir = fs.mkdtempSync(path.join(os.tmpdir(), "btmo-rec-"));
  const storePath = path.join(tmpDir, "store.json");
  let fakeNow = 1_750_000_000_000;
  const authService = new BtmoAuthService({ storePath, tokenSecret: "test-secret-key-minimum-32-chars-long", nowFn: () => fakeNow });
  await authService.bootstrapOwnerIfNeeded({ username: "admin", initialPassword: "admin" });

  const mediaStore = createPortalMediaStore(path.join(tmpDir, "media"));
  const server = createBtmoHttpServer(authService, "local-json", mediaStore);
  await new Promise((resolve) => server.listen(0, "127.0.0.1", resolve));
  const apiBase = `http://127.0.0.1:${server.address().port}`;

  try {
    // Rotate admin password
    const admLogin = await fetch(`${apiBase}/api/admin/login`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ username: "admin", password: "admin" }),
    }).then((r) => r.json());
    const admRot = await fetch(`${apiBase}/api/admin/change-password`, {
      method: "POST",
      headers: { Authorization: `Bearer ${admLogin.token}`, "Content-Type": "application/json" },
      body: JSON.stringify({ newPassword: "OwnerStrongPassword#2026", confirmPassword: "OwnerStrongPassword#2026" }),
    }).then((r) => r.json());

    // Register user
    const reg = await fetch(`${apiBase}/api/auth/register`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({
        firstName: "سارا",
        lastName: "شجاعی",
        phone: "09121112233",
        nationalId: "1234567891",
        password: "UserPass#2026",
        confirmPassword: "UserPass#2026",
      }),
    }).then((r) => r.json());
    const originalUserId = reg.userId;

    // Request memberships in Hall & Club: approve Hall, suspend Club
    const hallReq = await fetch(`${apiBase}/api/portal/section-memberships`, {
      method: "POST",
      headers: { Authorization: `Bearer ${reg.token}`, "Content-Type": "application/json" },
      body: JSON.stringify({ sectionType: "HALL", sectionId: "hall_1", sectionTitle: "تالار آینه" }),
    }).then((r) => r.json());
    const clubReq = await fetch(`${apiBase}/api/portal/section-memberships`, {
      method: "POST",
      headers: { Authorization: `Bearer ${reg.token}`, "Content-Type": "application/json" },
      body: JSON.stringify({ sectionType: "CLUB", sectionId: "club_jazz", sectionTitle: "کلوب جاز" }),
    }).then((r) => r.json());

    await fetch(`${apiBase}/api/admin/section-memberships/${hallReq.id}`, {
      method: "PATCH",
      headers: { Authorization: `Bearer ${admRot.token}`, "Content-Type": "application/json" },
      body: JSON.stringify({ action: "APPROVE" }),
    });
    await fetch(`${apiBase}/api/admin/section-memberships/${clubReq.id}`, {
      method: "PATCH",
      headers: { Authorization: `Bearer ${admRot.token}`, "Content-Type": "application/json" },
      body: JSON.stringify({ action: "APPROVE" }),
    });
    await fetch(`${apiBase}/api/admin/section-memberships/${clubReq.id}`, {
      method: "PATCH",
      headers: { Authorization: `Bearer ${admRot.token}`, "Content-Type": "application/json" },
      body: JSON.stringify({ action: "SUSPEND", adminNote: "معلق موقت" }),
    });

    // 2 failed attempts trigger step-up challenge without exposing nationalId
    for (let i = 0; i < 2; i++) {
      const bad = await fetch(`${apiBase}/api/auth/recovery/verify-identity`, {
        method: "POST",
        headers: { "Content-Type": "application/json", "X-Forwarded-For": "10.1.1.5" },
        body: JSON.stringify({ phone: "09121112233", nationalId: "0012345679" }),
      });
      assert.equal(bad.status, 401);
      const badBody = await bad.json();
      assert.equal(JSON.stringify(badBody).includes("1234567891"), false);
    }

    // 3rd attempt with correct phone + nationalId requires step-up full name
    const stepUpPrompt = await fetch(`${apiBase}/api/auth/recovery/verify-identity`, {
      method: "POST",
      headers: { "Content-Type": "application/json", "X-Forwarded-For": "10.1.1.5" },
      body: JSON.stringify({ phone: "09121112233", nationalId: "1234567891" }),
    });
    assert.equal(stepUpPrompt.status, 403);
    const stepBody = await stepUpPrompt.json();
    assert.equal(stepBody.error, "STEP_UP_REQUIRED");
    assert.equal(stepBody.requiresStepUp, true);

    // Succeeds with stepUpFullName and restores original userId + memberships + never leaks nationalId
    const recoveredResp = await fetch(`${apiBase}/api/auth/recovery/verify-identity`, {
      method: "POST",
      headers: { "Content-Type": "application/json", "X-Forwarded-For": "10.1.1.5" },
      body: JSON.stringify({
        phone: "09121112233",
        nationalId: "1234567891",
        stepUpFullName: "سارا شجاعی",
        newPassword: "RecoveredPass#2026",
        confirmPassword: "RecoveredPass#2026",
      }),
    });
    assert.equal(recoveredResp.status, 200);
    const recData = await recoveredResp.json();
    assert.equal(recData.userId, originalUserId);
    assert.equal(recData.recoveryMethod, "IDENTITY_WITHOUT_OTP");
    assert.equal(recData.nationalId, "");
    assert.equal(JSON.stringify(recData).includes("1234567891"), false);
    assert.equal(recData.restoredSectionMemberships.length, 2);
    assert.equal(recData.restoredSectionMemberships.find((m) => m.sectionType === "HALL")?.status, "ACTIVE");
    assert.equal(recData.restoredSectionMemberships.find((m) => m.sectionType === "CLUB")?.status, "SUSPENDED");

    // Repeated brute force from new IP triggers 429 RECOVERY_TEMP_BLOCKED
    for (let i = 0; i < 4; i++) {
      await fetch(`${apiBase}/api/auth/recovery/verify-identity`, {
        method: "POST",
        headers: { "Content-Type": "application/json", "X-Forwarded-For": "10.9.9.9" },
        body: JSON.stringify({ phone: "09121112233", nationalId: "0012345679" }),
      });
    }
    const blocked = await fetch(`${apiBase}/api/auth/recovery/verify-identity`, {
      method: "POST",
      headers: { "Content-Type": "application/json", "X-Forwarded-For": "10.9.9.9" },
      body: JSON.stringify({ phone: "09121112233", nationalId: "0012345679" }),
    });
    assert.equal(blocked.status, 429);
    const blkBody = await blocked.json();
    assert.equal(blkBody.error, "RECOVERY_TEMP_BLOCKED");

    // Identity-change recovery request + admin approval updates registered phone while keeping original userId
    const idChg = await fetch(`${apiBase}/api/auth/recovery/identity-change-request`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({
        oldPhone: "09121112233",
        newPhone: "09129998877",
        firstName: "سارا",
        lastName: "شجاعی",
        nationalId: "1234567891",
        reason: "تغییر سیم‌کارت و شماره موبایل",
      }),
    });
    assert.equal(idChg.status, 201);
    const idChgData = await idChg.json();

    const approvedChg = await fetch(`${apiBase}/api/admin/recovery/identity-change-requests/${idChgData.id}`, {
      method: "PATCH",
      headers: { Authorization: `Bearer ${admRot.token}`, "Content-Type": "application/json" },
      body: JSON.stringify({ status: "APPROVED", adminNote: "تأیید هویت شد" }),
    });
    assert.equal(approvedChg.status, 200);

    // Now recover using NEW mobile number -> same original userId!
    fakeNow += 20 * 60 * 1000;
    const recAfterChg = await fetch(`${apiBase}/api/auth/recovery/verify-identity`, {
      method: "POST",
      headers: { "Content-Type": "application/json", "X-Forwarded-For": "10.2.2.2" },
      body: JSON.stringify({ phone: "09129998877", nationalId: "1234567891" }),
    });
    assert.equal(recAfterChg.status, 200);
    const recAfterChgBody = await recAfterChg.json();
    assert.equal(recAfterChgBody.userId, originalUserId);

    // Recovery audit logs do not leak nationalId
    const auditLogsResp = await fetch(`${apiBase}/api/admin/recovery/audit-logs`, {
      headers: { Authorization: `Bearer ${admRot.token}` },
    }).then((r) => r.json());
    assert.ok(auditLogsResp.logs.length >= 5);
    assert.equal(JSON.stringify(auditLogsResp).includes("1234567891"), false);
  } finally {
    server.close();
  }
});

test("Section 3 & 4: Independent membership isolation across 4 sections + WebRTC SFU live audio room authorization & moderation (Supabase PostgREST)", async () => {
  const { server: pgServer, tables } = createFakePostgrestServer();
  await new Promise((resolve) => pgServer.listen(0, "127.0.0.1", resolve));
  const pgPort = pgServer.address().port;

  const authService = new SupabaseBtmoAuthService({
    supabaseUrl: `http://127.0.0.1:${pgPort}`,
    secretKey: "sb_secret_test_only",
    tokenSecret: "test-backend-token-secret-at-least-32-chars",
    supabaseJwtSecret: "test-supabase-jwt-secret-at-least-32-chars",
  });
  const server = createBtmoHttpServer(authService, "supabase");
  await new Promise((resolve) => server.listen(0, "127.0.0.1", resolve));
  const apiPort = server.address().port;
  const apiBase = `http://127.0.0.1:${apiPort}`;

  try {
    await authService.bootstrapOwnerIfNeeded({ username: "admin", initialPassword: "admin" });
    const admLogin = await fetch(`${apiBase}/api/admin/login`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ username: "admin", password: "admin" }),
    }).then((r) => r.json());
    const adm = await fetch(`${apiBase}/api/admin/change-password`, {
      method: "POST",
      headers: { Authorization: `Bearer ${admLogin.token}`, "Content-Type": "application/json" },
      body: JSON.stringify({ newPassword: "OwnerPassword#2026", confirmPassword: "OwnerPassword#2026" }),
    }).then((r) => r.json());

    // Create Org Manager scoped only to org_civic
    const orgMgr = await fetch(`${apiBase}/api/admin/admins`, {
      method: "POST",
      headers: { Authorization: `Bearer ${adm.token}`, "Content-Type": "application/json" },
      body: JSON.stringify({
        username: "org_mgr_1",
        password: "MgrPassword#2026!",
        role: "Org Manager",
        permissions: ["PAGES", "EVENTS", "REQUESTS"],
        managedOrganizationId: "org_civic",
      }),
    });
    assert.equal(orgMgr.status, 201);
    const orgMgrLogin = await fetch(`${apiBase}/api/admin/login`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ username: "org_mgr_1", password: "MgrPassword#2026!" }),
    }).then((r) => r.json());
    const orgMgrRot = await fetch(`${apiBase}/api/admin/change-password`, {
      method: "POST",
      headers: { Authorization: `Bearer ${orgMgrLogin.token}`, "Content-Type": "application/json" },
      body: JSON.stringify({ newPassword: "MgrRotatedPassword#2026!", confirmPassword: "MgrRotatedPassword#2026!" }),
    }).then((r) => r.json());
    const orgMgrToken = orgMgrRot.token;

    // Register normal user
    const user = await fetch(`${apiBase}/api/auth/register`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({
        firstName: "علی",
        lastName: "رضایی",
        phone: "09131112233",
        nationalId: "1234567891",
        password: "UserPassword#2026",
        confirmPassword: "UserPassword#2026",
      }),
    }).then((r) => r.json());

    // Submit requests across all 4 sections
    const hallReq = await fetch(`${apiBase}/api/portal/section-memberships`, {
      method: "POST",
      headers: { Authorization: `Bearer ${user.token}`, "Content-Type": "application/json" },
      body: JSON.stringify({ sectionType: "HALL", sectionId: "hall_main", sectionTitle: "تالار مرکزی" }),
    }).then((r) => r.json());
    const clubReq = await fetch(`${apiBase}/api/portal/section-memberships`, {
      method: "POST",
      headers: { Authorization: `Bearer ${user.token}`, "Content-Type": "application/json" },
      body: JSON.stringify({ sectionType: "CLUB", sectionId: "club_a", sectionTitle: "کلوب الف" }),
    }).then((r) => r.json());
    const houseReq = await fetch(`${apiBase}/api/portal/section-memberships`, {
      method: "POST",
      headers: { Authorization: `Bearer ${user.token}`, "Content-Type": "application/json" },
      body: JSON.stringify({ sectionType: "HOUSE", sectionId: "house_tar", sectionTitle: "خانه تار" }),
    }).then((r) => r.json());
    const orgReq = await fetch(`${apiBase}/api/portal/section-memberships`, {
      method: "POST",
      headers: { Authorization: `Bearer ${user.token}`, "Content-Type": "application/json" },
      body: JSON.stringify({ sectionType: "ORGANIZATION", sectionId: "org_civic", sectionTitle: "انجمن موسیقی شهروندی" }),
    }).then((r) => r.json());

    // Org Manager cannot approve Hall/Club/House (403)
    const crossForbidden = await fetch(`${apiBase}/api/admin/section-memberships/${hallReq.id}`, {
      method: "PATCH",
      headers: { Authorization: `Bearer ${orgMgrToken}`, "Content-Type": "application/json" },
      body: JSON.stringify({ action: "APPROVE" }),
    });
    assert.equal(crossForbidden.status, 403);

    // Owner approves Club A ONLY (Green), places Org under review (Blue), rejects Hall (Red)
    await fetch(`${apiBase}/api/admin/section-memberships/${clubReq.id}`, {
      method: "PATCH",
      headers: { Authorization: `Bearer ${adm.token}`, "Content-Type": "application/json" },
      body: JSON.stringify({ action: "APPROVE", adminNote: "تایید کلوب الف" }),
    });
    await fetch(`${apiBase}/api/admin/section-memberships/${orgReq.id}`, {
      method: "PATCH",
      headers: { Authorization: `Bearer ${orgMgrToken}`, "Content-Type": "application/json" },
      body: JSON.stringify({ action: "REVIEW", adminNote: "در دست بررسی تشکل" }),
    });
    await fetch(`${apiBase}/api/admin/section-memberships/${hallReq.id}`, {
      method: "PATCH",
      headers: { Authorization: `Bearer ${adm.token}`, "Content-Type": "application/json" },
      body: JSON.stringify({ action: "REJECT", adminNote: "عدم احراز شرایط تالار" }),
    });

    // Separate lists & strict per-section isolation check
    const partitionedClub = await fetch(`${apiBase}/api/portal/section-memberships?sectionType=CLUB&sectionId=club_a`, {
      headers: { Authorization: `Bearer ${adm.token}` },
    }).then((r) => r.json());
    assert.equal(partitionedClub.counts.active, 1);
    assert.equal(partitionedClub.counts.pending, 0);

    const partitionedHouse = await fetch(`${apiBase}/api/portal/section-memberships?sectionType=HOUSE&sectionId=house_tar`, {
      headers: { Authorization: `Bearer ${adm.token}` },
    }).then((r) => r.json());
    assert.equal(partitionedHouse.counts.pending, 1);
    assert.equal(partitionedHouse.counts.active, 0); // Approving Club A did NOT approve House

    const auditResp = await fetch(`${apiBase}/api/admin/section-memberships/audit-logs`, {
      headers: { Authorization: `Bearer ${adm.token}` },
    }).then((r) => r.json());
    assert.ok(auditResp.logs.length >= 4);

    // --- LIVE AUDIO CONFERENCE ROOMS ---
    // Normal user cannot create room (403)
    const userCreateDenied = await fetch(`${apiBase}/api/audio-rooms`, {
      method: "POST",
      headers: { Authorization: `Bearer ${user.token}`, "Content-Type": "application/json" },
      body: JSON.stringify({ title: "اتاق غیرمجاز", sectionType: "CLUB", sectionId: "club_a", accessLevel: "PUBLIC" }),
    });
    assert.equal(userCreateDenied.status, 403);

    // Owner creates PRIVATE room in House Tar (user is still PENDING in House Tar -> must be blocked!)
    const privHouseRoom = await fetch(`${apiBase}/api/audio-rooms`, {
      method: "POST",
      headers: { Authorization: `Bearer ${adm.token}`, "Content-Type": "application/json" },
      body: JSON.stringify({ title: "نشست خصوصی خانه تار", sectionType: "HOUSE", sectionId: "house_tar", accessLevel: "PRIVATE" }),
    }).then((r) => r.json());
    const joinHouseBlocked = await fetch(`${apiBase}/api/audio-rooms/${privHouseRoom.room.id}/join`, {
      method: "POST",
      headers: { Authorization: `Bearer ${user.token}` },
    });
    assert.equal(joinHouseBlocked.status, 403);

    // Owner creates PRIVATE room in Club A (user IS ACTIVE in Club A -> allowed to join as LISTENER!)
    const privClubRoom = await fetch(`${apiBase}/api/audio-rooms`, {
      method: "POST",
      headers: { Authorization: `Bearer ${adm.token}`, "Content-Type": "application/json" },
      body: JSON.stringify({ title: "نشست زنده کلوب الف", sectionType: "CLUB", sectionId: "club_a", accessLevel: "PRIVATE" }),
    }).then((r) => r.json());
    assert.ok(privClubRoom.sfu.iceServers.length >= 1);

    const joinClubResp = await fetch(`${apiBase}/api/audio-rooms/${privClubRoom.room.id}/join`, {
      method: "POST",
      headers: { Authorization: `Bearer ${user.token}` },
    });
    assert.equal(joinClubResp.status, 200);
    const joinClub = await joinClubResp.json();
    assert.equal(joinClub.participant.roomRole, "LISTENER");
    assert.equal(joinClub.participant.canSpeak, false);

    // Listener CANNOT unmute mic on REST (403 MIC_RESTRICTED)
    const micDenied = await fetch(`${apiBase}/api/audio-rooms/${privClubRoom.room.id}/mic-state`, {
      method: "POST",
      headers: { Authorization: `Bearer ${user.token}`, "Content-Type": "application/json" },
      body: JSON.stringify({ micOn: true }),
    });
    assert.equal(micDenied.status, 403);

    // Connect real WebSocket SFU Signaling to /ws/audio-rooms and verify server-enforced MIC_RESTRICTED on SFU_OFFER
    const wsKey = crypto.randomBytes(16).toString("base64");
    const wsEvents = await new Promise((resolve, reject) => {
      const collected = [];
      const req = http.request({
        host: "127.0.0.1",
        port: apiPort,
        path: `/ws/audio-rooms?token=${encodeURIComponent(user.token)}&roomId=${encodeURIComponent(privClubRoom.room.id)}`,
        headers: {
          Connection: "Upgrade",
          Upgrade: "websocket",
          "Sec-WebSocket-Key": wsKey,
          "Sec-WebSocket-Version": "13",
        },
      });
      req.on("upgrade", (res, socket, head) => {
        assert.equal(res.statusCode, 101);
        const handleChunk = (chunk) => {
          if (!chunk || chunk.length === 0) return;
          const decoded = decodeServerWsFrames(chunk);
          for (const f of decoded) {
            if (f.opcode === 0x1) {
              collected.push(JSON.parse(f.text));
              if (collected.length === 1) {
                // Attempt unauthorized SFU_OFFER as listener
                socket.write(encodeClientWsTextFrame(JSON.stringify({ type: "SFU_OFFER", sdp: "v=0..." })));
              } else if (collected.some((e) => e.type === "MIC_RESTRICTED")) {
                socket.destroy();
                resolve(collected);
              }
            }
          }
        };
        socket.on("data", handleChunk);
        socket.on("error", reject);
        if (head && head.length > 0) handleChunk(head);
      });
      req.on("error", reject);
      req.end();
    });
    assert.equal(wsEvents[0].type, "ROOM_SNAPSHOT");
    assert.equal(wsEvents.some((e) => e.type === "MIC_RESTRICTED"), true);

    // Listener raises hand -> moderator approves speak -> user can turn mic ON -> moderator mutes -> mic OFF & blocked again
    await fetch(`${apiBase}/api/audio-rooms/${privClubRoom.room.id}/hand-raise`, {
      method: "POST",
      headers: { Authorization: `Bearer ${user.token}`, "Content-Type": "application/json" },
      body: JSON.stringify({ raised: true }),
    });
    const afterApprove = await fetch(`${apiBase}/api/audio-rooms/${privClubRoom.room.id}/moderate`, {
      method: "POST",
      headers: { Authorization: `Bearer ${adm.token}`, "Content-Type": "application/json" },
      body: JSON.stringify({ targetUserId: user.userId, action: "APPROVE_SPEAK" }),
    }).then((r) => r.json());
    assert.equal(afterApprove.participant.canSpeak, true);

    const micOk = await fetch(`${apiBase}/api/audio-rooms/${privClubRoom.room.id}/mic-state`, {
      method: "POST",
      headers: { Authorization: `Bearer ${user.token}`, "Content-Type": "application/json" },
      body: JSON.stringify({ micOn: true }),
    });
    assert.equal(micOk.status, 200);
    assert.equal((await micOk.json()).participant.isMicOn, true);

    const mutedRes = await fetch(`${apiBase}/api/audio-rooms/${privClubRoom.room.id}/moderate`, {
      method: "POST",
      headers: { Authorization: `Bearer ${adm.token}`, "Content-Type": "application/json" },
      body: JSON.stringify({ targetUserId: user.userId, action: "MUTE" }),
    }).then((r) => r.json());
    assert.equal(mutedRes.participant.isServerMuted, true);
    assert.equal(mutedRes.participant.isMicOn, false);

    // End room -> subsequent join fails with 410
    await fetch(`${apiBase}/api/audio-rooms/${privClubRoom.room.id}/moderate`, {
      method: "POST",
      headers: { Authorization: `Bearer ${adm.token}`, "Content-Type": "application/json" },
      body: JSON.stringify({ action: "END_ROOM" }),
    });
    const rejoinEnded = await fetch(`${apiBase}/api/audio-rooms/${privClubRoom.room.id}/join`, {
      method: "POST",
      headers: { Authorization: `Bearer ${user.token}` },
    });
    assert.equal(rejoinEnded.status, 410);
    assert.ok(tables.audio_rooms.length >= 2);
  } finally {
    server.closeAllConnections?.();
    server.close();
    pgServer.closeAllConnections?.();
    pgServer.close();
  }
});

test("App update announcements: RBAC, safe URL validation, version metadata, single push dispatch on publish/edit, and Supabase hydration", async () => {
  const { server: pgServer, tables } = createFakePostgrestServer();
  await new Promise((resolve) => pgServer.listen(0, "127.0.0.1", resolve));
  const supaUrl = `http://127.0.0.1:${pgServer.address().port}`;
  const authService = new SupabaseBtmoAuthService({
    supabaseUrl: supaUrl,
    secretKey: "test-service-role-key",
    tokenSecret: "test-secret-key-minimum-32-chars-long",
  });
  await authService.bootstrapOwnerIfNeeded({ username: "admin", initialPassword: "admin" });

  const tmpDir = fs.mkdtempSync(path.join(os.tmpdir(), "btmo-update-"));
  const mediaStore = createPortalMediaStore(path.join(tmpDir, "media"));
  const server = createBtmoHttpServer(authService, "supabase-rest", mediaStore);
  await new Promise((resolve) => server.listen(0, "127.0.0.1", resolve));
  const apiBase = `http://127.0.0.1:${server.address().port}`;

  try {
    const admLogin = await fetch(`${apiBase}/api/admin/login`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ username: "admin", password: "admin" }),
    }).then((r) => r.json());
    const adm = await fetch(`${apiBase}/api/admin/change-password`, {
      method: "POST",
      headers: { Authorization: `Bearer ${admLogin.token}`, "Content-Type": "application/json" },
      body: JSON.stringify({ newPassword: "OwnerStrongPassword#2026", confirmPassword: "OwnerStrongPassword#2026" }),
    }).then((r) => r.json());

    const reg = await fetch(`${apiBase}/api/auth/register`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({
        firstName: "مهدی",
        lastName: "کرمی",
        phone: "09123334455",
        nationalId: "1234567891",
        password: "UserPass#2026",
        confirmPassword: "UserPass#2026",
      }),
    }).then((r) => r.json());

    // Normal user cannot publish update announcement
    const deniedResp = await fetch(`${apiBase}/api/admin/notifications`, {
      method: "POST",
      headers: { Authorization: `Bearer ${reg.token}`, "Content-Type": "application/json" },
      body: JSON.stringify({
        title: "نسخه جدید",
        body: "توضیح",
        category: "APP_UPDATE",
        targetVersionCode: 2,
        targetVersionName: "1.1",
      }),
    });
    assert.equal(deniedResp.status, 403);

    // Unsafe javascript: downloadUrl is rejected
    const badUrlResp = await fetch(`${apiBase}/api/admin/notifications`, {
      method: "POST",
      headers: { Authorization: `Bearer ${adm.token}`, "Content-Type": "application/json" },
      body: JSON.stringify({
        title: "به‌روزرسانی امنیتی",
        body: "تست لینک غیرمجاز",
        category: "APP_UPDATE",
        downloadUrl: "javascript:alert(1)",
      }),
    });
    assert.equal(badUrlResp.status, 400);

    // Register push token for user
    await fetch(`${apiBase}/api/portal/push-tokens`, {
      method: "POST",
      headers: { Authorization: `Bearer ${reg.token}`, "Content-Type": "application/json" },
      body: JSON.stringify({ deviceToken: "mok-device-token-12345678", platform: "ANDROID", deviceId: "dev_1" }),
    });

    // Publish valid APP_UPDATE announcement
    const createResp = await fetch(`${apiBase}/api/admin/notifications`, {
      method: "POST",
      headers: { Authorization: `Bearer ${adm.token}`, "Content-Type": "application/json" },
      body: JSON.stringify({
        title: "نسخه جدید ۱.۱ منتشر شد",
        body: "بهبود پایداری تالارهای صوتی و به‌روزرسانی امنیتی",
        category: "APP_UPDATE",
        routeKey: "APP_UPDATE",
        targetVersionCode: 2,
        targetVersionName: "1.1",
        downloadUrl: "https://example.org/releases/mok-1.1.apk",
        actionLabel: "دریافت نسخه ۱.۱",
        status: "PUBLISHED",
      }),
    });
    assert.equal(createResp.status, 201);
    const created = await createResp.json();
    assert.equal(created.category, "APP_UPDATE");
    assert.equal(created.targetVersionCode, 2);
    assert.equal(created.targetVersionName, "1.1");
    assert.equal(created.downloadUrl, "https://example.org/releases/mok-1.1.apk");
    assert.equal(created.actionLabel, "دریافت نسخه ۱.۱");
    assert.ok(created.publishedAt);
    const initialDispatchedAt = created.dispatchedAt;

    // Editing an already-published update announcement updates fields without re-dispatching push
    const editResp = await fetch(`${apiBase}/api/admin/notifications/${created.id}`, {
      method: "PATCH",
      headers: { Authorization: `Bearer ${adm.token}`, "Content-Type": "application/json" },
      body: JSON.stringify({
        body: "بهبود پایداری تالارهای صوتی، رفع خطاها و به‌روزرسانی امنیتی",
        targetVersionName: "1.1.1",
      }),
    });
    assert.equal(editResp.status, 200);
    const edited = await editResp.json();
    assert.equal(edited.targetVersionName, "1.1.1");
    assert.equal(edited.dispatchedAt, initialDispatchedAt);

    // User fetches notifications and sees hydrated update metadata + unreadCount=1
    const listResp = await fetch(`${apiBase}/api/portal/notifications`, {
      headers: { Authorization: `Bearer ${reg.token}` },
    }).then((r) => r.json());
    assert.equal(listResp.unreadCount, 1);
    assert.equal(listResp.notifications[0].category, "APP_UPDATE");
    assert.equal(listResp.notifications[0].targetVersionCode, 2);
    assert.equal(listResp.notifications[0].targetVersionName, "1.1.1");
    assert.equal(listResp.notifications[0].downloadUrl, "https://example.org/releases/mok-1.1.apk");
    assert.ok(tables.notifications.length >= 1);
  } finally {
    server.closeAllConnections?.();
    server.close();
    pgServer.closeAllConnections?.();
    pgServer.close();
  }
});

