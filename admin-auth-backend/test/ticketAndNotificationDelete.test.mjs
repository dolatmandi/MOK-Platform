import test from "node:test";
import assert from "node:assert/strict";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import { BtmoAuthService } from "../src/authCore.mjs";
import { createBtmoHttpServer } from "../src/server.mjs";
import { createPortalMediaStore } from "../src/mediaStore.mjs";

async function startTestServer(service, mediaStore) {
  const server = createBtmoHttpServer(service, "file", mediaStore);
  await new Promise((resolve) => server.listen(0, "127.0.0.1", resolve));
  const addr = server.address();
  return { server, baseUrl: `http://127.0.0.1:${addr.port}` };
}

async function httpJson(baseUrl, method, pathUrl, token = "", body = null) {
  const headers = { Accept: "application/json" };
  if (body !== null) headers["Content-Type"] = "application/json";
  if (token) headers.Authorization = `Bearer ${token}`;
  const res = await fetch(`${baseUrl}${pathUrl}`, {
    method,
    headers,
    body: body !== null ? JSON.stringify(body) : undefined,
  });
  const data = await res.json().catch(() => ({}));
  return { status: res.status, data };
}

function createRotatedAdmin(service, ownerToken, { username, password, role, permissions, managedOrganizationId = "" }) {
  const created = service.createAdmin({
    token: ownerToken,
    username,
    password,
    role,
    permissions,
    managedOrganizationId,
    displayTitle: username,
  });
  assert.equal(created.ok, true, `createAdmin ${username} failed: ${JSON.stringify(created)}`);
  const initLogin = service.loginAdmin({ username, password, clientIp: "127.0.0.1" });
  assert.equal(initLogin.ok, true);
  const rotated = service.changePassword({
    token: initLogin.data.token,
    newPassword: `${password}Rot!9`,
    confirmPassword: `${password}Rot!9`,
  });
  assert.equal(rotated.ok, true);
  return rotated.data.token;
}

test("Delete tickets & notifications: soft/hard delete, media isolation, RBAC, scope, edit preservation, and sanitized audit logs", async () => {
  const tmpDir = fs.mkdtempSync(path.join(os.tmpdir(), "btmo-del-tn-"));
  const storePath = path.join(tmpDir, "store.json");
  let now = 1_720_000_000_000;

  const service = new BtmoAuthService({
    storePath,
    tokenSecret: "delete-test-secret-key-at-least-32-chars",
    nowFn: () => now,
  });
  const mediaStore = createPortalMediaStore(path.join(tmpDir, "media"));

  service.bootstrapOwnerIfNeeded({ username: "owner_root", initialPassword: "InitPass99!" });
  const initOwner = service.loginAdmin({ username: "owner_root", password: "InitPass99!", clientIp: "127.0.0.1" });
  const ownerToken = service.changePassword({
    token: initOwner.data.token,
    newPassword: "OwnerStrongPass99!",
    confirmPassword: "OwnerStrongPass99!",
  }).data.token;

  const requestsOnlyToken = createRotatedAdmin(service, ownerToken, {
    username: "req_only_admin",
    password: "ReqAdminPass123!",
    role: "Content Manager",
    permissions: ["REQUESTS"],
  });
  const pagesOnlyToken = createRotatedAdmin(service, ownerToken, {
    username: "pages_only_admin",
    password: "PagesAdminPass123!",
    role: "Content Manager",
    permissions: ["PAGES"],
  });
  const eventsOnlyToken = createRotatedAdmin(service, ownerToken, {
    username: "events_only_admin",
    password: "EventsAdminPass123!",
    role: "Content Manager",
    permissions: ["EVENTS"],
  });
  const orgMgrToken = createRotatedAdmin(service, ownerToken, {
    username: "org_a_mgr",
    password: "OrgMgrAdminPass123!",
    role: "Org Manager",
    permissions: ["REQUESTS", "PAGES"],
    managedOrganizationId: "org_alpha",
  });
  const revokedToken = createRotatedAdmin(service, ownerToken, {
    username: "revoked_admin",
    password: "RevokedAdminPass123!",
    role: "Admin",
    permissions: ["REQUESTS", "PAGES"],
  });
  service.state.admins.revoked_admin.isRevoked = true;
  service.state.admins.revoked_admin.accountStatus = "SUSPENDED";
  service._persist();

  const uAlpha = service.registerUser({
    firstName: "مریم",
    lastName: "کاظمی",
    phone: "09121110011",
    nationalId: "0010350829",
    password: "UserPass123!",
    confirmPassword: "UserPass123!",
    organizationId: "org_alpha",
  });
  assert.equal(uAlpha.ok, true);
  const uAlphaToken = uAlpha.data.token;
  const uAlphaId = uAlpha.data.userId || uAlpha.data.user?.userId;

  const uBeta = service.registerUser({
    firstName: "کیوان",
    lastName: "رضایی",
    phone: "09122220022",
    nationalId: "0499370899",
    password: "UserPass123!",
    confirmPassword: "UserPass123!",
    organizationId: "org_beta",
  });
  assert.equal(uBeta.ok, true);
  const uBetaToken = uBeta.data.token;
  const uBetaId = uBeta.data.userId || uBeta.data.user?.userId;

  const { server, baseUrl } = await startTestServer(service, mediaStore);
  try {
    // 1. Create tickets: T1 (with messages + internal note + voice media), T2 (second ticket to delete), T3 (kept & edited), T4 (0-dependency -> HARD delete)
    const secretTicketBody = "SECRET_TICKET_BODY_XYZ_9988";
    const secretInternalNote = "SECRET_NOTE_INTERNAL_7766";
    const t1Res = await httpJson(baseUrl, "POST", "/api/portal/tickets", uAlphaToken, {
      subject: "مشکل صوتی تیکت اول",
      category: "TECH",
      priority: "HIGH",
      initialMessage: secretTicketBody,
    });
    assert.equal(t1Res.status, 201);
    const t1Id = t1Res.data.ticket.id;

    // Upload real MP4/M4A magic-header bytes as voice attachment for T1
    const fakeM4a = Buffer.from([0x00, 0x00, 0x00, 0x18, 0x66, 0x74, 0x79, 0x70, 0x4d, 0x34, 0x41, 0x20, 0x00, 0x00, 0x00, 0x00]);
    const voiceUp = await httpJson(baseUrl, "POST", `/api/portal/tickets/${t1Id}/voice`, uAlphaToken, {
      fileName: "voice_note.m4a",
      mimeType: "audio/mp4",
      base64Data: fakeM4a.toString("base64"),
    });
    assert.equal(voiceUp.status, 201);
    const voiceMediaId = voiceUp.data.id;
    const voiceSignedUrl = voiceUp.data.url;
    assert.ok(voiceMediaId);

    const noteRes = await httpJson(baseUrl, "POST", `/api/admin/tickets/${t1Id}/internal-notes`, ownerToken, {
      note: secretInternalNote,
    });
    assert.equal(noteRes.status, 201);

    const t2Res = await httpJson(baseUrl, "POST", "/api/portal/tickets", uBetaToken, {
      subject: "تیکت قدیمی سازمان بتا",
      category: "ORG",
      priority: "LOW",
      initialMessage: "پیام اول تیکت دوم",
    });
    assert.equal(t2Res.status, 201);
    const t2Id = t2Res.data.ticket.id;

    const t3Res = await httpJson(baseUrl, "POST", "/api/portal/tickets", uAlphaToken, {
      subject: "تیکت باقی‌مانده برای ویرایش",
      category: "GENERAL",
      priority: "NORMAL",
      initialMessage: "سوال عادی",
    });
    assert.equal(t3Res.status, 201);
    const t3Id = t3Res.data.ticket.id;

    // Seed a zero-dependency ticket (0 messages, 0 internalNotes, 0 media) to verify HARD delete
    const t4Id = "tkt_empty_hard_1";
    service.state.tickets.push({
      id: t4Id,
      ticketCode: "MOK-EMPTY-1",
      userId: uAlphaId,
      userName: "مریم کاظمی",
      phone: "09121110011",
      subject: "تیکت بدون پیام",
      category: "GENERAL",
      status: "OPEN",
      priority: "LOW",
      messages: [],
      internalNotes: [],
      createdAt: new Date(now).toISOString(),
      updatedAt: new Date(now).toISOString(),
    });
    service._persist();

    // 2. Create notifications: N1 (PUBLISHED, read by user -> SOFT), N2 (PUBLISHED -> deleted separately), N3 (DRAFT 0 deliveries -> HARD), N4 (kept & edited), N5 (global for org-scope test)
    const secretNotifBody = "SECRET_NOTIF_BODY_ALPHA_5544";
    const n1Res = await httpJson(baseUrl, "POST", "/api/admin/notifications", ownerToken, {
      title: "اعلان منتشرشده اول",
      body: secretNotifBody,
      category: "ANNOUNCEMENT",
      status: "PUBLISHED",
    });
    assert.equal(n1Res.status, 201);
    const n1Id = n1Res.data.id;
    const readRes = await httpJson(baseUrl, "PATCH", `/api/portal/notifications/${n1Id}/read`, uAlphaToken);
    assert.equal(readRes.status, 200);

    const n2Res = await httpJson(baseUrl, "POST", "/api/admin/notifications", ownerToken, {
      title: "اعلان دوم برای حذف جداگانه",
      body: "متن اعلان دوم",
      category: "NEWS",
      status: "PUBLISHED",
    });
    assert.equal(n2Res.status, 201);
    const n2Id = n2Res.data.id;

    const n3Res = await httpJson(baseUrl, "POST", "/api/admin/notifications", ownerToken, {
      title: "پیش‌نویس اعلان بدون ارسال",
      body: "متن پیش‌نویس",
      category: "EVENT",
      status: "DRAFT",
    });
    assert.equal(n3Res.status, 201);
    const n3Id = n3Res.data.id;

    const n4Res = await httpJson(baseUrl, "POST", "/api/admin/notifications", ownerToken, {
      title: "اعلان باقی‌مانده",
      body: "این اعلان ویرایش می‌شود",
      category: "PROGRAM",
      status: "PUBLISHED",
    });
    assert.equal(n4Res.status, 201);
    const n4Id = n4Res.data.id;

    // 3. RBAC enforcement
    assert.equal((await httpJson(baseUrl, "DELETE", `/api/admin/tickets/${t1Id}`)).status, 401);
    assert.equal((await httpJson(baseUrl, "DELETE", `/api/admin/notifications/${n1Id}`)).status, 401);
    assert.equal((await httpJson(baseUrl, "DELETE", `/api/admin/tickets/${t1Id}`, uAlphaToken)).status, 403);
    assert.equal((await httpJson(baseUrl, "DELETE", `/api/admin/notifications/${n1Id}`, uAlphaToken)).status, 403);
    assert.equal((await httpJson(baseUrl, "DELETE", `/api/admin/tickets/${t1Id}`, pagesOnlyToken)).status, 403);
    assert.equal((await httpJson(baseUrl, "DELETE", `/api/admin/notifications/${n1Id}`, requestsOnlyToken)).status, 403);
    assert.equal((await httpJson(baseUrl, "DELETE", `/api/admin/tickets/${t1Id}`, eventsOnlyToken)).status, 403);
    assert.equal((await httpJson(baseUrl, "DELETE", `/api/admin/notifications/${n1Id}`, eventsOnlyToken)).status, 403);
    const revTkt = await httpJson(baseUrl, "DELETE", `/api/admin/tickets/${t1Id}`, revokedToken);
    assert.ok(revTkt.status === 401 || revTkt.status === 403);
    const revNotif = await httpJson(baseUrl, "DELETE", `/api/admin/notifications/${n1Id}`, revokedToken);
    assert.ok(revNotif.status === 401 || revNotif.status === 403);

    // Org Manager cannot delete another org's ticket or a global notification
    const orgOutScopeTkt = await httpJson(baseUrl, "DELETE", `/api/admin/tickets/${t2Id}`, orgMgrToken);
    assert.equal(orgOutScopeTkt.status, 403);
    const orgOutScopeNotif = await httpJson(baseUrl, "DELETE", `/api/admin/notifications/${n1Id}`, orgMgrToken);
    assert.equal(orgOutScopeNotif.status, 403);

    // Malformed / encoded slash IDs rejected with 400
    assert.equal((await httpJson(baseUrl, "DELETE", "/api/admin/tickets/%E0%A4%A", ownerToken)).status, 400);
    assert.equal((await httpJson(baseUrl, "DELETE", "/api/admin/tickets/a/b", ownerToken)).status, 400);
    assert.equal((await httpJson(baseUrl, "DELETE", "/api/admin/notifications/a/b", ownerToken)).status, 400);

    // 4. Delete T1 (has messages + note + voice media -> SOFT delete) by REQUESTS-only admin
    const delT1 = await httpJson(baseUrl, "DELETE", `/api/admin/tickets/${t1Id}`, requestsOnlyToken);
    assert.equal(delT1.status, 200);
    assert.equal(delT1.data.deleted, true);
    assert.equal(delT1.data.deletionMode, "SOFT");
    assert.equal(delT1.data.dependencies.messagesCount, 1);
    assert.equal(delT1.data.dependencies.internalNotesCount, 1);
    assert.equal(delT1.data.dependencies.mediaCount >= 1, true);

    // Double-delete returns 404
    assert.equal((await httpJson(baseUrl, "DELETE", `/api/admin/tickets/${t1Id}`, ownerToken)).status, 404);

    // Soft-deleted ticket is hidden everywhere
    const adminTickets = await httpJson(baseUrl, "GET", "/api/admin/tickets", ownerToken);
    assert.equal(adminTickets.status, 200);
    assert.equal(adminTickets.data.tickets.some((t) => t.id === t1Id), false);
    assert.equal(adminTickets.data.counts.ALL, 3); // T2, T3, T4

    assert.equal((await httpJson(baseUrl, "GET", `/api/admin/tickets/${t1Id}`, ownerToken)).status, 404);
    assert.equal((await httpJson(baseUrl, "PATCH", `/api/admin/tickets/${t1Id}`, ownerToken, { status: "CLOSED" })).status, 404);
    assert.equal((await httpJson(baseUrl, "POST", `/api/admin/tickets/${t1Id}/internal-notes`, ownerToken, { note: "x" })).status, 404);
    assert.equal((await httpJson(baseUrl, "POST", `/api/portal/tickets/${t1Id}/messages`, uAlphaToken, { body: "hi" })).status, 404);

    const userTickets = await httpJson(baseUrl, "GET", "/api/portal/tickets", uAlphaToken);
    assert.equal(userTickets.status, 200);
    assert.equal(userTickets.data.tickets.some((t) => t.id === t1Id), false);

    // CRM member detail and admin stats exclude soft-deleted ticket
    const statsAfterT1 = await httpJson(baseUrl, "GET", "/api/admin/stats", ownerToken);
    assert.equal(statsAfterT1.data.ticketsCount, 3);
    const crmAlpha = await httpJson(baseUrl, "GET", `/api/admin/crm/members/${uAlphaId}`, ownerToken);
    assert.equal(crmAlpha.status, 200);
    assert.equal(crmAlpha.data.tickets.some((t) => t.id === t1Id), false);

    // Linked voice media is soft-deleted and inaccessible via signed URL
    assert.equal(service.state.mediaFiles[voiceMediaId].uploadStatus, "SOFT_DELETED");
    const mediaFetch = await fetch(`${baseUrl}${voiceSignedUrl}`);
    assert.ok(mediaFetch.status === 403 || mediaFetch.status === 404, `expected 403/404, got ${mediaFetch.status}`);
    assert.equal(
      service.canActorStillAccessSignedMedia({
        actorScope: uAlphaId,
        meta: { visibility: "ticket", scopeId: t1Id },
      }),
      false
    );

    // Raw record remains preserved internally for retention/audit
    const rawT1 = service.state.tickets.find((t) => t.id === t1Id);
    assert.equal(rawT1?.isDeleted, true);
    assert.equal(rawT1?.deletedBy, "req_only_admin");

    // 5. Delete T4 (0 dependencies -> HARD delete) & T2 separately by Owner
    const delT4 = await httpJson(baseUrl, "DELETE", `/api/admin/tickets/${t4Id}`, ownerToken);
    assert.equal(delT4.status, 200);
    assert.equal(delT4.data.deletionMode, "HARD");
    assert.equal(service.state.tickets.some((t) => t.id === t4Id), false);

    const delT2 = await httpJson(baseUrl, "DELETE", `/api/admin/tickets/${t2Id}`, ownerToken);
    assert.equal(delT2.status, 200);
    assert.equal(delT2.data.deletionMode, "SOFT");

    const finalTickets = await httpJson(baseUrl, "GET", "/api/admin/tickets", ownerToken);
    assert.deepEqual(finalTickets.data.tickets.map((t) => t.id), [t3Id]);

    // 6. Delete N1 (published + read + delivery log -> SOFT) by PAGES-only admin
    const delN1 = await httpJson(baseUrl, "DELETE", `/api/admin/notifications/${n1Id}`, pagesOnlyToken);
    assert.equal(delN1.status, 200);
    assert.equal(delN1.data.deleted, true);
    assert.equal(delN1.data.deletionMode, "SOFT");
    assert.equal(delN1.data.dependencies.readCount, 1);
    assert.equal(delN1.data.dependencies.deliveryLogsCount >= 1, true);

    // Double-delete, update, and mark-read return 404
    assert.equal((await httpJson(baseUrl, "DELETE", `/api/admin/notifications/${n1Id}`, ownerToken)).status, 404);
    assert.equal((await httpJson(baseUrl, "PATCH", `/api/admin/notifications/${n1Id}`, ownerToken, { title: "x" })).status, 404);
    assert.equal((await httpJson(baseUrl, "PATCH", `/api/portal/notifications/${n1Id}/read`, uBetaToken)).status, 404);

    // Hidden from user list, unreadCount, and admin delivery history (both notifications & deliveryLogs)
    const uBetaNotifs = await httpJson(baseUrl, "GET", "/api/portal/notifications", uBetaToken);
    assert.equal(uBetaNotifs.data.notifications.some((n) => n.id === n1Id), false);
    assert.equal(uBetaNotifs.data.unreadCount, 2); // N2 & N4 (N3 is DRAFT)

    const histAfterN1 = await httpJson(baseUrl, "GET", "/api/admin/notifications/history", ownerToken);
    assert.equal(histAfterN1.data.notifications.some((n) => n.id === n1Id), false);
    assert.equal(histAfterN1.data.deliveryLogs.some((l) => l.notificationId === n1Id), false);

    // Delete N3 (DRAFT 0 deliveries -> HARD) and N2 separately
    const delN3 = await httpJson(baseUrl, "DELETE", `/api/admin/notifications/${n3Id}`, ownerToken);
    assert.equal(delN3.status, 200);
    assert.equal(delN3.data.deletionMode, "HARD");
    assert.equal(service.state.notifications.some((n) => n.id === n3Id), false);

    const delN2 = await httpJson(baseUrl, "DELETE", `/api/admin/notifications/${n2Id}`, ownerToken);
    assert.equal(delN2.status, 200);

    const uBetaNotifsFinal = await httpJson(baseUrl, "GET", "/api/portal/notifications", uBetaToken);
    assert.deepEqual(uBetaNotifsFinal.data.notifications.map((n) => n.id), [n4Id]);
    assert.equal(uBetaNotifsFinal.data.unreadCount, 1);

    // 7. Editing remaining ticket & notification still works
    const editT3 = await httpJson(baseUrl, "PATCH", `/api/admin/tickets/${t3Id}`, ownerToken, {
      subject: "موضوع ویرایش‌شده تیکت",
      category: "BILLING",
      status: "IN_PROGRESS",
      priority: "URGENT",
    });
    assert.equal(editT3.status, 200);
    assert.equal(editT3.data.subject, "موضوع ویرایش‌شده تیکت");
    assert.equal(editT3.data.category, "BILLING");
    assert.equal(editT3.data.status, "IN_PROGRESS");

    const editN4 = await httpJson(baseUrl, "PATCH", `/api/admin/notifications/${n4Id}`, ownerToken, {
      title: "عنوان ویرایش‌شده اعلان",
      body: "متن جدید اعلان باقی‌مانده",
    });
    assert.equal(editN4.status, 200);
    assert.equal(editN4.data.title, "عنوان ویرایش‌شده اعلان");

    // 7b. Switching targeted SCHEDULED notification back to ALL / DRAFT clears stale targeting & scheduledAt
    const nSchedRes = await httpJson(baseUrl, "POST", "/api/admin/notifications", ownerToken, {
      title: "اعلان زمان‌بندی‌شده خانه تار",
      body: "محتوای هدفمند",
      category: "EVENT",
      audienceMode: "SECTION",
      targetSectionType: "HOUSE",
      targetSectionId: "house_tar",
      status: "SCHEDULED",
      scheduledAt: "2026-12-25T10:00:00Z",
    });
    assert.equal(nSchedRes.status, 201);
    assert.equal(nSchedRes.data.audienceMode, "SECTION");
    assert.equal(nSchedRes.data.targetSectionType, "HOUSE");
    assert.equal(nSchedRes.data.targetSectionId, "house_tar");

    const editNSched = await httpJson(baseUrl, "PATCH", `/api/admin/notifications/${nSchedRes.data.id}`, ownerToken, {
      audienceMode: "ALL",
      status: "DRAFT",
    });
    assert.equal(editNSched.status, 200);
    assert.equal(editNSched.data.audienceMode, "ALL");
    assert.equal(editNSched.data.targetSectionType, "");
    assert.equal(editNSched.data.targetSectionId, "");
    assert.equal(editNSched.data.scheduledAt, "");

    // Verify deleted notification & edited notification survive fresh service reload from disk
    const reloaded = new BtmoAuthService({
      storePath,
      tokenSecret: "delete-test-secret-key-at-least-32-chars",
      nowFn: () => now,
    });
    const rawN1AfterReload = reloaded.state.notifications.find((n) => n.id === n1Id);
    assert.equal(rawN1AfterReload?.isDeleted, true);
    assert.equal(reloaded.state.notifications.some((n) => n.id === n3Id), false);
    const reloadedSched = reloaded.state.notifications.find((n) => n.id === nSchedRes.data.id);
    assert.equal(reloadedSched?.audienceMode, "ALL");
    assert.equal(reloadedSched?.targetSectionId, "");

    // 8. Audit logs preserve required fields and leak ZERO sensitive info
    const auditRes = await httpJson(baseUrl, "GET", "/api/admin/audit-logs", ownerToken);
    assert.equal(auditRes.status, 200);
    const logs = auditRes.data.logs;
    const t1Log = logs.find((l) => l.action === "DELETE_SUPPORT_TICKET" && l.targetId === t1Id);
    const n1Log = logs.find((l) => l.action === "DELETE_NOTIFICATION" && l.targetId === n1Id);
    assert.ok(t1Log, "DELETE_SUPPORT_TICKET audit entry must exist");
    assert.ok(n1Log, "DELETE_NOTIFICATION audit entry must exist");
    assert.equal(t1Log.actorUsername, "req_only_admin");
    assert.equal(t1Log.actorRole, "Content Manager");
    assert.ok(t1Log.actorId);
    assert.ok(t1Log.createdAt);
    assert.equal(t1Log.metadata.deletionMode, "SOFT");

    assert.equal(n1Log.actorUsername, "pages_only_admin");
    assert.equal(n1Log.actorRole, "Content Manager");
    assert.ok(n1Log.actorId);
    assert.ok(n1Log.createdAt);
    assert.equal(n1Log.metadata.deletionMode, "SOFT");

    const serializedDeleteLogs = JSON.stringify([t1Log, n1Log]);
    for (const forbidden of [
      secretTicketBody,
      secretInternalNote,
      secretNotifBody,
      "09121110011",
      "0010350829",
      "OwnerStrongPass99!",
      "ReqAdminPass123!",
      ownerToken,
      requestsOnlyToken,
    ]) {
      assert.equal(serializedDeleteLogs.includes(forbidden), false, `Audit log leaked sensitive value: ${forbidden}`);
    }
  } finally {
    await new Promise((resolve) => server.close(resolve));
    fs.rmSync(tmpDir, { recursive: true, force: true });
  }
});
