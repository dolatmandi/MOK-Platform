import test from "node:test";
import assert from "node:assert/strict";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import { BtmoAuthService } from "../src/authCore.mjs";
import { createBtmoHttpServer } from "../src/server.mjs";
import { createPortalMediaStore } from "../src/mediaStore.mjs";

const DAY_MS = 24 * 60 * 60 * 1000;

async function startTestServer(service, mediaStore) {
  const server = createBtmoHttpServer(service, "file", mediaStore);
  await new Promise((resolve) => server.listen(0, "127.0.0.1", resolve));
  const addr = server.address();
  return {
    server,
    baseUrl: `http://127.0.0.1:${addr.port}`,
  };
}

async function httpJson(baseUrl, method, pathUrl, token = "", body = null) {
  const headers = { "Content-Type": "application/json" };
  if (token) headers.Authorization = `Bearer ${token}`;
  const res = await fetch(`${baseUrl}${pathUrl}`, {
    method,
    headers,
    body: body ? JSON.stringify(body) : undefined,
  });
  const data = await res.json().catch(() => ({}));
  return { status: res.status, data };
}

test("CRM Unified Member Identity, Multi-Community Memberships, Filtering, Sorting, Pagination, Bulk Actions, Targeted Notifications & Tickets", async () => {
  const tmpDir = fs.mkdtempSync(path.join(os.tmpdir(), "btmo-crm-test-"));
  const storePath = path.join(tmpDir, "store.json");
  let now = 1_710_000_000_000;

  const service = new BtmoAuthService({
    storePath,
    tokenSecret: "crm-test-secret-key-at-least-32-chars",
    nowFn: () => now,
  });
  const mediaStore = createPortalMediaStore(path.join(tmpDir, "media"));

  // Bootstrap Owner and rotate password
  service.bootstrapOwnerIfNeeded({ username: "owner_root", initialPassword: "InitPass99!" });
  const initLogin = service.loginAdmin({ username: "owner_root", password: "InitPass99!", clientIp: "127.0.0.1" });
  assert.equal(initLogin.ok, true);
  const rotated = service.changePassword({
    token: initLogin.data.token,
    newPassword: "OwnerStrongPass99!",
    confirmPassword: "OwnerStrongPass99!",
  });
  assert.equal(rotated.ok, true);
  const ownerToken = rotated.data.token;

  // Create Org Manager & Support Admin and rotate their initial passwords
  const orgAdminCreate = service.createAdmin({
    token: ownerToken,
    username: "org_student_mgr",
    password: "OrgMgrPass123!",
    role: "Org Manager",
    permissions: ["MEMBERSHIPS", "USERS", "NOTIFICATIONS", "TICKETS"],
    managedOrganizationId: "org_university_student",
    displayTitle: "مدیر تشکل دانشجویی",
  });
  assert.equal(orgAdminCreate.ok, true);
  const orgInit = service.loginAdmin({ username: "org_student_mgr", password: "OrgMgrPass123!", clientIp: "127.0.0.1" });
  const orgRotated = service.changePassword({ token: orgInit.data.token, newPassword: "OrgMgrPass123!Rotated", confirmPassword: "OrgMgrPass123!Rotated" });
  assert.equal(orgRotated.ok, true);

  const supportAdminCreate = service.createAdmin({
    token: ownerToken,
    username: "support_agent_1",
    password: "SupportPass123!",
    role: "Content Manager",
    permissions: ["REQUESTS", "PAGES"],
    displayTitle: "کارشناس پشتیبانی اول",
  });
  assert.equal(supportAdminCreate.ok, true);
  const supInit = service.loginAdmin({ username: "support_agent_1", password: "SupportPass123!", clientIp: "127.0.0.1" });
  const supRotated = service.changePassword({ token: supInit.data.token, newPassword: "SupportPass123!Rotated", confirmPassword: "SupportPass123!Rotated" });
  assert.equal(supRotated.ok, true);

  // Register 3 distinct users with valid unique Iranian nationalIds
  const u1Reg = service.registerUser({
    firstName: "سارا",
    lastName: "احمدی",
    phone: "09121112233",
    nationalId: "1234567891",
    password: "UserPass123!",
    confirmPassword: "UserPass123!",
    organizationId: "org_university_student",
  });
  assert.equal(u1Reg.ok, true);

  now += 2 * DAY_MS;
  const u2Reg = service.registerUser({
    firstName: "امیر",
    lastName: "کریمی",
    phone: "09122223344",
    nationalId: "0012345679",
    password: "UserPass123!",
    confirmPassword: "UserPass123!",
    organizationId: "org_artists",
  });
  assert.equal(u2Reg.ok, true);

  now += 3 * DAY_MS;
  const u3Reg = service.registerUser({
    firstName: "نازنین",
    lastName: "شریفی",
    phone: "09123334455",
    nationalId: "0499370899",
    password: "UserPass123!",
    confirmPassword: "UserPass123!",
  });
  assert.equal(u3Reg.ok, true);

  const u1Login = service.loginUser({ phone: "09121112233", password: "UserPass123!", clientIp: "127.0.0.1" });
  const u2Login = service.loginUser({ phone: "09122223344", password: "UserPass123!", clientIp: "127.0.0.1" });
  const u3Login = service.loginUser({ phone: "09123334455", password: "UserPass123!", clientIp: "127.0.0.1" });
  assert.equal(u1Login.ok, true);
  assert.equal(u2Login.ok, true);
  assert.equal(u3Login.ok, true);

  const u1Token = u1Login.data.token;
  const u2Token = u2Login.data.token;
  const u3Token = u3Login.data.token;
  const u1Id = u1Login.data.userId;
  const u2Id = u2Login.data.userId;
  const u3Id = u3Login.data.userId;

  // Register push tokens to verify targeted delivery isolation
  service.registerPushToken({ token: u1Token, deviceToken: "fcm_u1_sara", platform: "ANDROID", deviceId: "dev_u1" });
  service.registerPushToken({ token: u2Token, deviceToken: "fcm_u2_amir", platform: "ANDROID", deviceId: "dev_u2" });

  // Sara joins House + Club + Hall + Org (multiple communities under 1 unique identity!)
  const sHouse = service.requestSectionMembership({
    token: u1Token,
    sectionType: "HOUSE",
    sectionId: "house_tar",
    sectionTitle: "خانه تار",
    requestNote: "نوازنده تار",
  });
  assert.equal(sHouse.ok, true);

  const sClub = service.requestSectionMembership({
    token: u1Token,
    sectionType: "CLUB",
    sectionId: "club_chamber",
    sectionTitle: "کلوب موسیقی مجلسی",
    requestNote: "علاقه‌مند موسیقی مجلسی",
  });
  assert.equal(sClub.ok, true);

  const sHall = service.requestSectionMembership({
    token: u1Token,
    sectionType: "HALL",
    sectionId: "hall_main",
    sectionTitle: "تالار مرکزی",
  });
  assert.equal(sHall.ok, true);

  // Amir joins Hall (stays PENDING)
  const aHall = service.requestSectionMembership({
    token: u2Token,
    sectionType: "HALL",
    sectionId: "hall_main",
    sectionTitle: "تالار مرکزی",
  });
  assert.equal(aHall.ok, true);

  // Add House/Club space memberships: Sara ACTIVE in کلوب موسیقی مجلسی, Amir PENDING_APPROVAL in خانه ویولن
  service.state.portalConfig.mok_space_memberships = {
    items: [
      {
        id: "sub_sara_1",
        targetType: "CLUB",
        targetId: "club_chamber",
        targetTitle: "کلوب موسیقی مجلسی",
        userId: u1Id,
        userName: "سارا احمدی",
        phone: "09121112233",
        status: "ACTIVE",
        startedAtEpochMs: now - 26 * DAY_MS,
        createdAtText: new Date(now - 26 * DAY_MS).toISOString(),
      },
      {
        id: "sub_amir_1",
        targetType: "HOUSE",
        targetId: "house_violin",
        targetTitle: "خانه ویولن",
        userId: u2Id,
        userName: "امیر کریمی",
        phone: "09122223344",
        status: "PENDING_APPROVAL",
        createdAtText: new Date(now - 2 * DAY_MS).toISOString(),
      },
    ],
  };

  // Mark Nazanin as inactive (lastActiveAt 45 days ago)
  const u3Record = service._findUser(u3Id);
  u3Record.lastActiveAt = new Date(now - 45 * DAY_MS).toISOString();
  service._persist();

  const { server, baseUrl } = await startTestServer(service, mediaStore);

  try {
    // 1. Unified CRM list: verify unique identity (1 record per user), masked national IDs, no passwordHash
    const crmAll = await httpJson(baseUrl, "GET", "/api/admin/crm/members?pageSize=2&page=1", ownerToken);
    assert.equal(crmAll.status, 200);
    assert.equal(crmAll.data.total, 3);
    assert.equal(crmAll.data.totalPages, 2);
    assert.equal(crmAll.data.members.length, 2);

    const serializedAll = JSON.stringify(crmAll.data);
    assert.equal(serializedAll.includes("1234567891"), false, "Raw nationalId must never leak");
    assert.equal(serializedAll.includes("0012345679"), false, "Raw nationalId must never leak");
    assert.equal(serializedAll.includes("passwordHash"), false, "passwordHash must never leak");

    // 2. Search Sara by phone & verify all her multi-community memberships live under 1 user
    const searchSara = await httpJson(baseUrl, "GET", "/api/admin/crm/members?q=09121112233", ownerToken);
    assert.equal(searchSara.status, 200);
    assert.equal(searchSara.data.total, 1);
    const saraRow = searchSara.data.members[0];
    assert.equal(saraRow.userId, u1Id);
    assert.ok(saraRow.membershipCount >= 3);
    assert.equal(saraRow.membershipStatusSummary, "ACTIVE");

    // 3. Combined filters: CLUB + ACTIVE
    const clubActive = await httpJson(
      baseUrl,
      "GET",
      "/api/admin/crm/members?sectionType=CLUB&membershipStatus=ACTIVE",
      ownerToken
    );
    assert.equal(clubActive.status, 200);
    assert.equal(clubActive.data.total, 1);
    assert.equal(clubActive.data.members[0].userId, u1Id);

    // 4. Filter PENDING memberships & inactive users
    const pendingMem = await httpJson(baseUrl, "GET", "/api/admin/crm/members?membershipStatus=PENDING", ownerToken);
    assert.equal(pendingMem.status, 200);
    assert.ok(pendingMem.data.members.some((m) => m.userId === u2Id));

    const inactiveUsers = await httpJson(baseUrl, "GET", "/api/admin/crm/members?accountStatus=INACTIVE", ownerToken);
    assert.equal(inactiveUsers.status, 200);
    assert.equal(inactiveUsers.data.total, 1);
    assert.equal(inactiveUsers.data.members[0].userId, u3Id);

    // 5. Org Manager scoping check: can only see organizationId == org_university_student (Sara)
    const orgLogin = service.loginAdmin({ username: "org_student_mgr", password: "OrgMgrPass123!Rotated", clientIp: "127.0.0.1" });
    assert.equal(orgLogin.ok, true);
    const orgToken = orgLogin.data.token;

    const orgCrm = await httpJson(baseUrl, "GET", "/api/admin/crm/members", orgToken);
    assert.equal(orgCrm.status, 200);
    assert.equal(orgCrm.data.total, 1);
    assert.equal(orgCrm.data.members[0].userId, u1Id);

    const orgOutOfScopeDetail = await httpJson(baseUrl, "GET", `/api/admin/crm/members/${u2Id}`, orgToken);
    assert.equal(orgOutOfScopeDetail.status, 404);

    // 6. Owner inspects Sara's detail & extends subscription + reviews House membership
    const saraDetail = await httpJson(baseUrl, "GET", `/api/admin/crm/members/${u1Id}`, ownerToken);
    assert.equal(saraDetail.status, 200);
    assert.equal(saraDetail.data.member.memberships.some((m) => m.sectionType === "HOUSE"), true);
    assert.equal(saraDetail.data.member.memberships.some((m) => m.sectionType === "CLUB"), true);
    assert.equal(saraDetail.data.member.memberships.some((m) => m.sectionType === "HALL"), true);

    const approveHouse = await httpJson(
      baseUrl,
      "PATCH",
      `/api/admin/crm/memberships/SECTION/${encodeURIComponent(sHouse.data.id)}`,
      ownerToken,
      { action: "APPROVE", adminNote: "تایید مدیرکل" }
    );
    assert.equal(approveHouse.status, 200);
    assert.equal(approveHouse.data.membership.status, "ACTIVE");

    const approveSpaceHouse = await httpJson(
      baseUrl,
      "PATCH",
      "/api/admin/crm/memberships/SPACE_SUBSCRIPTION/sub_amir_1",
      ownerToken,
      { action: "APPROVE", adminNote: "تایید درخواست عضویت خانه ویولن" }
    );
    assert.equal(approveSpaceHouse.status, 200);
    assert.equal(approveSpaceHouse.data.status, "ACTIVE");

    // Verify Amir's house membership is now ACTIVE
    const amirAfterApprove = await httpJson(baseUrl, "GET", `/api/admin/crm/members/${u2Id}`, ownerToken);
    const amirHouseMem = amirAfterApprove.data.member.memberships.find((m) => m.id === "sub_amir_1");
    assert.equal(amirHouseMem?.status, "ACTIVE");

    // 7. Bulk actions: suspend Nazanin & approve Amir pending memberships
    const bulkApprove = await httpJson(baseUrl, "POST", "/api/admin/crm/members/bulk-action", ownerToken, {
      userIds: [u2Id],
      action: "APPROVE_PENDING_MEMBERSHIPS",
      adminNote: "تایید گروهی تالار",
    });
    assert.equal(bulkApprove.status, 200);
    assert.equal(bulkApprove.data.updatedCount, 1);

    const bulkSuspend = await httpJson(baseUrl, "POST", "/api/admin/crm/members/bulk-action", ownerToken, {
      userIds: [u3Id],
      action: "SUSPEND_USER",
    });
    assert.equal(bulkSuspend.status, 200);
    assert.equal(bulkSuspend.data.updatedCount, 1);

    const suspendedFilter = await httpJson(baseUrl, "GET", "/api/admin/crm/members?accountStatus=SUSPENDED", ownerToken);
    assert.equal(suspendedFilter.data.total, 1);
    assert.equal(suspendedFilter.data.members[0].userId, u3Id);

    // Non-USERS admin (support_agent_1) cannot suspend user accounts
    const supportLogin = service.loginAdmin({ username: "support_agent_1", password: "SupportPass123!Rotated", clientIp: "127.0.0.1" });
    const forbiddenBulk = await httpJson(baseUrl, "POST", "/api/admin/crm/members/bulk-action", supportLogin.data.token, {
      userIds: [u1Id],
      action: "SUSPEND_USER",
    });
    assert.equal(forbiddenBulk.status, 403);

    // 8. Targeted Notification: Preview + Send to HOUSE members only -> Sara sees it, Amir does NOT!
    const previewRes = await httpJson(baseUrl, "POST", "/api/admin/notifications/preview-audience", ownerToken, {
      targetSectionType: "HOUSE",
      targetSectionId: "house_tar",
      targetMembershipStatus: "ACTIVE",
    });
    assert.equal(previewRes.status, 200);
    assert.equal(previewRes.data.matchedCount, 1);
    assert.equal(previewRes.data.pushReadyTokensCount, 1);
    assert.equal(previewRes.data.sampleRecipients[0].userId, u1Id);

    const sentTarget = await httpJson(baseUrl, "POST", "/api/admin/notifications", ownerToken, {
      title: "اطلاعیه اختصاصی خانه تار",
      body: "تمرین گروهی روز پنجشنبه برگزار می‌شود.",
      category: "ANNOUNCEMENT",
      audienceMode: "COMMUNITY",
      targetSectionType: "HOUSE",
      targetSectionId: "house_tar",
      targetMembershipStatus: "ACTIVE",
      targetSummary: "اعضای فعال خانه تار",
    });
    assert.equal(sentTarget.status, 201);
    assert.equal(sentTarget.data.targetedRecipientsCount, 1);
    assert.equal(sentTarget.data.targetedTokensCount, 1);

    // Check push delivery isolated ONLY to Sara's device token
    const deliveryLogs = service.state.notificationDeliveryLogs || [];
    assert.equal(deliveryLogs.length >= 1, true);
    const lastDelivery = deliveryLogs[0];
    assert.equal(lastDelivery.targetedRecipientsCount, 1);
    assert.equal(lastDelivery.targetedTokensCount, 1);

    // Check user notification feeds: Sara receives it, Amir does NOT
    const u1Notifs = await httpJson(baseUrl, "GET", "/api/portal/notifications", u1Token);
    const u2Notifs = await httpJson(baseUrl, "GET", "/api/portal/notifications", u2Token);
    assert.equal(u1Notifs.data.notifications.some((n) => n.id === sentTarget.data.id), true);
    assert.equal(u2Notifs.data.notifications.some((n) => n.id === sentTarget.data.id), false);

    const notifHistory = await httpJson(baseUrl, "GET", "/api/admin/notifications/history", ownerToken);
    assert.equal(notifHistory.status, 200);
    assert.equal(notifHistory.data.deliveryLogs.length >= 1, true);

    // 9. Professional Ticket Management Dashboard: create, search/filter buckets, assign, internal notes privacy
    const tCreate = await httpJson(baseUrl, "POST", "/api/portal/tickets", u1Token, {
      subject: "مشکل تمدید عضویت کلوب",
      category: "MEMBERSHIP",
      priority: "HIGH",
      initialMessage: "لطفا وضعیت اشتراک کلوب من را بررسی کنید.",
    });
    assert.equal(tCreate.status, 201);
    const createdTicket = tCreate.data.ticket;
    assert.ok(createdTicket.ticketCode.startsWith("MOK-"));
    assert.equal(createdTicket.internalNotes, undefined, "Users must never see internalNotes");

    // Admin queries NEW tickets
    const ticketsNew = await httpJson(baseUrl, "GET", "/api/admin/tickets?status=NEW&q=09121112233", supportLogin.data.token);
    assert.equal(ticketsNew.status, 200);
    assert.equal(ticketsNew.data.counts.NEW, 1);
    assert.equal(ticketsNew.data.tickets[0].id, createdTicket.id);

    // Admin assigns ticket and sets IN_PROGRESS
    const assignRes = await httpJson(baseUrl, "PATCH", `/api/admin/tickets/${createdTicket.id}`, ownerToken, {
      assignedAdminUsername: "support_agent_1",
      status: "IN_PROGRESS",
      priority: "URGENT",
    });
    assert.equal(assignRes.status, 200);
    assert.equal(assignRes.data.assignedAdminUsername, "support_agent_1");
    assert.equal(assignRes.data.status, "IN_PROGRESS");
    assert.equal(assignRes.data.priority, "URGENT");

    // Admin adds confidential internal note
    const noteRes = await httpJson(baseUrl, "POST", `/api/admin/tickets/${createdTicket.id}/internal-notes`, supportLogin.data.token, {
      note: "بررسی مالی انجام شد؛ اشتراک تایید شود (محرمانه)",
    });
    assert.equal(noteRes.status, 201);
    assert.equal(noteRes.data.ticket.internalNotes.length, 1);

    // Support replies to user -> status becomes ANSWERED
    const replyRes = await httpJson(baseUrl, "POST", `/api/portal/tickets/${createdTicket.id}/messages`, supportLogin.data.token, {
      body: "اشتراک شما با موفقیت تمدید و فعال شد.",
    });
    assert.equal(replyRes.status, 201);
    assert.equal(replyRes.data.isAdmin, true);

    const detailAfterReply = await httpJson(baseUrl, "GET", `/api/admin/tickets/${createdTicket.id}`, supportLogin.data.token);
    assert.equal(detailAfterReply.status, 200);
    assert.equal(detailAfterReply.data.ticket.status, "ANSWERED");

    // Regular user checks GET /api/portal/tickets -> NEVER sees internalNotes or assignedAdminUsername!
    const userTicketList = await httpJson(baseUrl, "GET", "/api/portal/tickets", u1Token);
    assert.equal(userTicketList.status, 200);
    const userTicketJson = JSON.stringify(userTicketList.data);
    assert.equal(userTicketJson.includes("محرمانه"), false, "Internal admin notes MUST be stripped for normal users");
    assert.equal(userTicketJson.includes("support_agent_1"), false, "Assigned admin username MUST be stripped for normal users");

    // Verify audit logs recorded CRM, bulk, notification, and ticket actions
    const auditLogs = await httpJson(baseUrl, "GET", "/api/admin/audit-logs", ownerToken);
    assert.equal(auditLogs.status, 200);
    const actions = auditLogs.data.logs.map((l) => l.action);
    assert.equal(actions.some((a) => a.startsWith("CRM_BULK_")), true);
    assert.equal(actions.includes("TICKET_INTERNAL_NOTE"), true);
    assert.equal(actions.includes("TICKET_UPDATE"), true);
    assert.equal(actions.includes("NOTIFICATION_CREATE"), true);

    // 10. Dedicated ticket status endpoint: invalid status, RBAC, statusHistory, message/note preservation & disk reload
    const invalidStatusRes = await httpJson(
      baseUrl,
      "PATCH",
      `/api/admin/tickets/${createdTicket.id}/status`,
      ownerToken,
      { status: "INVALID_STATUS_XYZ" }
    );
    assert.equal(invalidStatusRes.status, 400);
    assert.equal(invalidStatusRes.data.error, "INVALID_STATUS");

    const userStatusForbidden = await httpJson(
      baseUrl,
      "PATCH",
      `/api/admin/tickets/${createdTicket.id}/status`,
      u1Token,
      { status: "CLOSED" }
    );
    assert.equal(userStatusForbidden.status, 403);

    const statusChangeRes = await httpJson(
      baseUrl,
      "PATCH",
      `/api/admin/tickets/${createdTicket.id}/status`,
      supportLogin.data.token,
      { status: "CLOSED" }
    );
    assert.equal(statusChangeRes.status, 200);
    assert.equal(statusChangeRes.data.status, "CLOSED");
    assert.equal(Array.isArray(statusChangeRes.data.statusHistory), true);
    assert.equal(statusChangeRes.data.statusHistory.length >= 3, true);
    const lastTransition = statusChangeRes.data.statusHistory[statusChangeRes.data.statusHistory.length - 1];
    assert.equal(lastTransition.fromStatus, "ANSWERED");
    assert.equal(lastTransition.toStatus, "CLOSED");
    assert.equal(lastTransition.actorUsername, "support_agent_1");
    assert.equal(statusChangeRes.data.internalNotes.length, 1);

    const auditAfterStatus = await httpJson(baseUrl, "GET", "/api/admin/audit-logs", ownerToken);
    assert.equal(auditAfterStatus.data.logs.some((l) => l.action === "TICKET_STATUS_CHANGE" && l.targetId === createdTicket.id), true);

    // Reload service from disk and verify ticket status, messages, notes & history survived
    const reloadedService = new BtmoAuthService({
      storePath,
      tokenSecret: "crm-test-secret-key-at-least-32-chars",
      nowFn: () => now,
    });
    const persistedTicket = reloadedService.state.tickets.find((t) => t.id === createdTicket.id);
    assert.equal(persistedTicket?.status, "CLOSED");
    assert.equal(persistedTicket?.messages?.length >= 2, true);
    assert.equal(persistedTicket?.internalNotes?.length, 1);
    assert.equal(persistedTicket?.statusHistory?.length >= 3, true);
  } finally {
    await new Promise((resolve) => server.close(resolve));
    fs.rmSync(tmpDir, { recursive: true, force: true });
  }
});
