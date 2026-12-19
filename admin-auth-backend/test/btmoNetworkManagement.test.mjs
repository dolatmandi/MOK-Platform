import test from "node:test";
import assert from "node:assert/strict";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import { BtmoAuthService } from "../src/authCore.mjs";
import { createBetmoHttpServer } from "../src/server.mjs";
import { createPortalMediaStore } from "../src/mediaStore.mjs";

const DAY_MS = 24 * 60 * 60 * 1000;

async function startTestServer(service, mediaStore) {
  const server = createBetmoHttpServer(service, "file", mediaStore);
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
  const text = await res.text();
  let data = {};
  try {
    data = JSON.parse(text);
  } catch {
    data = { rawText: text };
  }
  return { status: res.status, data };
}

test("BTMO Network Full Lifecycle: Tracks, 30-Day Subscription, +30d Remaining Preservation, Consultation, RBAC, Display Config, Notifications & Persistence", async () => {
  const tmpDir = fs.mkdtempSync(path.join(os.tmpdir(), "mok-btmo-network-"));
  const storePath = path.join(tmpDir, "store.json");
  let now = 1_760_000_000_000;

  const service = new BtmoAuthService({
    storePath,
    tokenSecret: "btmo-network-test-secret-key-min-32-chars",
    nowFn: () => now,
  });
  const mediaStore = createPortalMediaStore(path.join(tmpDir, "media"));

  // Bootstrap Owner + create BTMO Expert (REQUESTS only) + create two regular portal users
  service.bootstrapOwnerIfNeeded({ username: "owner_btmo", initialPassword: "InitPass#2026!" });
  const initLogin = service.loginAdmin({ username: "owner_btmo", password: "InitPass#2026!", clientIp: "127.0.0.1" });
  const rotatedOwner = service.changePassword({
    token: initLogin.data.token,
    newPassword: "OwnerStrongPass#2026!",
    confirmPassword: "OwnerStrongPass#2026!",
  });
  assert.equal(rotatedOwner.ok, true);
  const ownerToken = rotatedOwner.data.token;

  const expertCreate = service.createAdmin({
    token: ownerToken,
    username: "btmo_expert_1",
    password: "ExpertPass#2026!",
    role: "Content Manager",
    permissions: ["REQUESTS"],
    displayTitle: "کارشناس تایید BTMO",
  });
  assert.equal(expertCreate.ok, true);
  const expertLogin = service.loginAdmin({ username: "btmo_expert_1", password: "ExpertPass#2026!", clientIp: "127.0.0.1" });
  const expertRot = service.changePassword({
    token: expertLogin.data.token,
    newPassword: "ExpertStrongPass#2026!",
    confirmPassword: "ExpertStrongPass#2026!",
  });
  assert.equal(expertRot.ok, true);
  const expertToken = expertRot.data.token;

  const u1 = service.registerUser({
    firstName: "سارا",
    lastName: "شریفی",
    phone: "09185551101",
    nationalId: "1234567891",
    password: "UserPass1!#2026",
    confirmPassword: "UserPass1!#2026",
  });
  const u2 = service.registerUser({
    firstName: "بهرام",
    lastName: "کلهر",
    phone: "09185551102",
    nationalId: "0012345679",
    password: "UserPass2!#2026",
    confirmPassword: "UserPass2!#2026",
  });
  assert.equal(u1.ok, true);
  assert.equal(u2.ok, true);
  const user1Login = service.loginUser({ phone: "09185551101", password: "UserPass1!#2026", clientIp: "127.0.0.1" });
  const user2Login = service.loginUser({ phone: "09185551102", password: "UserPass2!#2026", clientIp: "127.0.0.1" });
  assert.equal(user1Login.ok, true);
  assert.equal(user2Login.ok, true);
  const user1Token = user1Login.data.token;
  const user2Token = user2Login.data.token;
  const user2Id = user2Login.data.userId || u2.data.userId;

  // Inject a legacy BTMO request in state.requests to verify non-destructive mirroring
  service.state.requests = [
    {
      id: "legacy_req_btmo_1",
      userId: user2Id,
      userName: "آموزشگاه قدیمی نوا",
      phone: "09185551102",
      targetTitle: "درخواست پیوستن مرکز به شبکه BTMO: آموزشگاه قدیمی نوا",
      description: "درخواست قدیمی ثبت‌شده قبل از ارتقا",
      status: "NEW",
      createdAtMs: now - 5 * DAY_MS,
    },
  ];
  service._persist();

  const { server, baseUrl } = await startTestServer(service, mediaStore);

  try {
    // 1. Public overview returns all 8 covered centers & 5 default display items
    const pub1 = await httpJson(baseUrl, "GET", "/api/btmo/overview");
    assert.equal(pub1.status, 200);
    assert.equal(pub1.data.centers.length, 8);
    assert.equal(pub1.data.centers.some((c) => c.id === "azad_uni"), true);
    assert.equal(pub1.data.displayConfig.items.length, 5);

    // 2. Legacy request is mirrored safely in workspace while state.requests remains intact
    const wsInit = await httpJson(baseUrl, "GET", "/api/admin/btmo/workspace", expertToken);
    assert.equal(wsInit.status, 200);
    assert.equal(wsInit.data.requests.some((r) => r.legacyRequestId === "legacy_req_btmo_1"), true);
    assert.equal(service.state.requests.length, 1);

    // 3. Regular user cannot access admin workspace (403 RBAC)
    const userAdminDeny = await httpJson(baseUrl, "GET", "/api/admin/btmo/workspace", user1Token);
    assert.equal(userAdminDeny.status, 403);

    // 4. User 1 submits ACADEMY JOIN request -> creates PENDING_APPROVAL (NOT active!)
    const acJoinRes = await httpJson(baseUrl, "POST", "/api/btmo/requests", user1Token, {
      trackType: "ACADEMY",
      serviceType: "JOIN",
      centerName: "آموزشگاه تخصصی سرایش",
      applicantName: "سارا شریفی",
      phone: "09185551101",
      city: "کرمانشاه",
      address: "بلوار نوبهار",
      details: "دارای ۵ کلاس تخصصی تار و کمانچه",
      clientRequestId: "cli_acad_join_1",
    });
    assert.equal(acJoinRes.status, 201);
    const acadReqId = acJoinRes.data.request.id;
    assert.equal(acJoinRes.data.request.status, "NEW");
    assert.equal(acJoinRes.data.subscription.status, "PENDING_APPROVAL");

    // 5. Duplicate clientRequestId & duplicate pending JOIN blocked (409)
    const dupClientRes = await httpJson(baseUrl, "POST", "/api/btmo/requests", user1Token, {
      trackType: "ACADEMY",
      serviceType: "JOIN",
      centerName: "آموزشگاه تخصصی سرایش",
      applicantName: "سارا شریفی",
      phone: "09185551101",
      clientRequestId: "cli_acad_join_1",
    });
    assert.equal(dupClientRes.status, 409);

    const dupPendingAcad = await httpJson(baseUrl, "POST", "/api/btmo/requests", user1Token, {
      trackType: "ACADEMY",
      serviceType: "JOIN",
      centerName: "آموزشگاه دیگر",
      applicantName: "سارا شریفی",
      phone: "09185551101",
    });
    assert.equal(dupPendingAcad.status, 409);

    // 6. User 2 submits INDIVIDUAL JOIN request -> separate track, also PENDING_APPROVAL
    const indJoinRes = await httpJson(baseUrl, "POST", "/api/btmo/requests", user2Token, {
      trackType: "INDIVIDUAL",
      serviceType: "JOIN",
      firstName: "بهرام",
      lastName: "کلهر",
      phone: "09185551102",
      roleTitle: "هنرجو",
      instrumentOrField: "تار و تنبور",
      city: "کرمانشاه",
      details: "هنرجوی دوره پیشرفته",
    });
    assert.equal(indJoinRes.status, 201);
    const indReqId = indJoinRes.data.request.id;
    assert.equal(indJoinRes.data.request.trackType, "INDIVIDUAL");
    assert.equal(indJoinRes.data.subscription.status, "PENDING_APPROVAL");

    // 7. User 2 submits 3-field CONSULTATION without requiring subscription
    const consultRes = await httpJson(baseUrl, "POST", "/api/btmo/requests", user2Token, {
      trackType: "INDIVIDUAL",
      serviceType: "CONSULTATION",
      firstName: "بهرام",
      lastName: "کلهر",
      phone: "09185551102",
    });
    assert.equal(consultRes.status, 201);
    const consultReqId = consultRes.data.request.id;
    assert.equal(consultRes.data.request.serviceType, "CONSULTATION");
    assert.equal(consultRes.data.subscription, null);

    // Consultation rejection test on invalid short fields
    const badConsult = await httpJson(baseUrl, "POST", "/api/btmo/requests", user2Token, {
      trackType: "INDIVIDUAL",
      serviceType: "CONSULTATION",
      firstName: "ا",
      lastName: "",
      phone: "123",
    });
    assert.equal(badConsult.status, 400);

    // 8. Expert marks consultation IN_REVIEW then APPROVED, and marks Academy Join APPROVED
    const revConsult1 = await httpJson(baseUrl, "POST", `/api/admin/btmo/requests/${consultReqId}/review`, expertToken, {
      status: "IN_REVIEW",
      note: "در حال تماس با متقاضی",
    });
    assert.equal(revConsult1.status, 200);
    assert.equal(revConsult1.data.request.status, "IN_REVIEW");

    const revConsult2 = await httpJson(baseUrl, "POST", `/api/admin/btmo/requests/${consultReqId}/review`, expertToken, {
      status: "APPROVED",
      note: "مشاوره تلفنی انجام شد",
    });
    assert.equal(revConsult2.status, 200);
    assert.equal(revConsult2.data.request.status, "APPROVED");

    const approveAcad = await httpJson(baseUrl, "POST", `/api/admin/btmo/requests/${acadReqId}/review`, expertToken, {
      status: "APPROVED",
      note: "مدارک آموزشگاه تایید شد",
    });
    assert.equal(approveAcad.status, 200);
    const acadSub = approveAcad.data.subscription;
    assert.equal(acadSub.status, "ACTIVE");
    assert.equal(acadSub.daysRemaining, 30);
    assert.equal(acadSub.endAtMs - acadSub.startAtMs, 30 * DAY_MS);

    // Double-approval of same request must return 409 and NOT add another 30 days
    const doubleApproveAcad = await httpJson(baseUrl, "POST", `/api/admin/btmo/requests/${acadReqId}/review`, expertToken, {
      status: "APPROVED",
      note: "کلیک تکراری",
    });
    assert.equal(doubleApproveAcad.status, 409);

    // Approve Individual JOIN too
    const approveInd = await httpJson(baseUrl, "POST", `/api/admin/btmo/requests/${indReqId}/review`, expertToken, {
      status: "APPROVED",
      note: "عضویت هنرجو تایید شد",
    });
    assert.equal(approveInd.status, 200);
    const indSubId = approveInd.data.subscription.id;
    assert.equal(approveInd.data.subscription.status, "ACTIVE");
    assert.equal(approveInd.data.subscription.daysRemaining, 30);

    // 9. Advance clock 18 days -> 12 days remaining; test active RENEW preserves 12 + 30 = 42 days!
    now += 18 * DAY_MS;
    const myBeforeRenew = await httpJson(baseUrl, "GET", "/api/btmo/my-status", user1Token);
    assert.equal(myBeforeRenew.status, 200);
    assert.equal(myBeforeRenew.data.academySubscription.daysRemaining, 12);

    const renewReqRes = await httpJson(baseUrl, "POST", "/api/btmo/requests", user1Token, {
      trackType: "ACADEMY",
      serviceType: "RENEW",
      centerName: "آموزشگاه تخصصی سرایش",
      phone: "09185551101",
    });
    assert.equal(renewReqRes.status, 201);
    const renewReqId = renewReqRes.data.request.id;

    // Duplicate pending renew is rejected
    const dupRenew = await httpJson(baseUrl, "POST", "/api/btmo/requests", user1Token, {
      trackType: "ACADEMY",
      serviceType: "RENEW",
      phone: "09185551101",
    });
    assert.equal(dupRenew.status, 409);

    const approveRenew = await httpJson(baseUrl, "POST", `/api/admin/btmo/requests/${renewReqId}/review`, expertToken, {
      status: "APPROVED",
      note: "تمدید تایید شد",
    });
    assert.equal(approveRenew.status, 200);
    assert.equal(approveRenew.data.subscription.status, "ACTIVE");
    assert.equal(approveRenew.data.subscription.daysRemaining, 42);
    assert.equal(approveRenew.data.subscription.renewalCount, 1);

    // Advance 9 days on Individual sub -> 3 days left (triggers 5-day expiry warning notification for user2!)
    now += 9 * DAY_MS; // total +27 days from ind start -> 3 days remaining for indSub
    const user2ExpiringCheck = await httpJson(baseUrl, "GET", "/api/btmo/my-status", user2Token);
    assert.equal(user2ExpiringCheck.status, 200);
    assert.equal(user2ExpiringCheck.data.individualSubscription.daysRemaining, 3);
    assert.equal(user2ExpiringCheck.data.individualSubscription.isExpiringSoon, true);

    // Advance 5 more days -> Individual sub expires (total 32 days from ind start), Academy still has 28 days
    now += 5 * DAY_MS;
    const user2ExpiredCheck = await httpJson(baseUrl, "GET", "/api/btmo/my-status", user2Token);
    assert.equal(user2ExpiredCheck.status, 200);
    assert.equal(user2ExpiredCheck.data.individualSubscription.status, "EXPIRED");
    assert.equal(user2ExpiredCheck.data.individualSubscription.daysRemaining, 0);

    // Expired renewal starts 30 days from approval time
    const indRenewReq = await httpJson(baseUrl, "POST", "/api/btmo/requests", user2Token, {
      trackType: "INDIVIDUAL",
      serviceType: "RENEW",
      phone: "09185551102",
    });
    assert.equal(indRenewReq.status, 201);
    const approveIndRenew = await httpJson(baseUrl, "POST", `/api/admin/btmo/requests/${indRenewReq.data.request.id}/review`, expertToken, {
      status: "APPROVED",
      note: "تمدید پس از انقضا",
    });
    assert.equal(approveIndRenew.status, 200);
    assert.equal(approveIndRenew.data.subscription.status, "ACTIVE");
    assert.equal(approveIndRenew.data.subscription.daysRemaining, 30);
    assert.equal(approveIndRenew.data.subscription.endAtMs, now + 30 * DAY_MS);

    // 10. Notification isolation: User 1 sees ONLY User 1 notifications; User 2 sees ONLY User 2 notifications (including 5-day warning & expired)
    const u1Notifs = service.listNotifications({ token: user1Token });
    const u2Notifs = service.listNotifications({ token: user2Token });
    assert.equal(u1Notifs.ok, true);
    assert.equal(u2Notifs.ok, true);
    const u1Titles = u1Notifs.data.notifications.map((n) => `${n.title}: ${n.body}`);
    const u2Titles = u2Notifs.data.notifications.map((n) => `${n.title}: ${n.body}`);
    assert.equal(u1Titles.some((t) => t.includes("سرایش") && t.includes("۴۲") || t.includes("42")), true);
    assert.equal(u1Titles.some((t) => t.includes("بهرام کلهر")), false);
    assert.equal(u2Titles.some((t) => t.includes("بهرام کلهر") && t.includes("منقضی")), true);
    assert.equal(u2Titles.some((t) => t.includes("نزدیک‌شدن پایان اعتبار")), true);
    assert.equal(u2Titles.some((t) => t.includes("سرایش")), false);

    // 11. RBAC checks for Subscription CORRECT & Catalog/Display management
    // Expert (REQUESTS only) CANNOT run CORRECT and CANNOT edit centers or display config
    const expertCorrectDeny = await httpJson(baseUrl, "POST", `/api/admin/btmo/subscriptions/${indSubId}/action`, expertToken, {
      action: "CORRECT",
      status: "ACTIVE",
      reason: "تست اصلاح بدون مجوز",
    });
    assert.equal(expertCorrectDeny.status, 403);

    const expertCenterDeny = await httpJson(baseUrl, "POST", "/api/admin/btmo/centers", expertToken, {
      name: "آموزشگاه غیرمجاز",
    });
    assert.equal(expertCenterDeny.status, 403);

    const expertDisplayDeny = await httpJson(baseUrl, "PUT", "/api/admin/btmo/display-config", expertToken, {
      items: pub1.data.displayConfig.items,
    });
    assert.equal(expertDisplayDeny.status, 403);

    // Owner CAN run CORRECT, requires reason
    const ownerCorrectNoReason = await httpJson(baseUrl, "POST", `/api/admin/btmo/subscriptions/${indSubId}/action`, ownerToken, {
      action: "CORRECT",
      status: "ACTIVE",
      reason: "",
    });
    assert.equal(ownerCorrectNoReason.status, 400);

    const ownerCorrectOk = await httpJson(baseUrl, "POST", `/api/admin/btmo/subscriptions/${indSubId}/action`, ownerToken, {
      action: "CORRECT",
      status: "ACTIVE",
      endAtMs: now + 45 * DAY_MS,
      reason: "اصلاح دستی بازه اعتبار با تایید مدیرکل",
    });
    assert.equal(ownerCorrectOk.status, 200);
    assert.equal(ownerCorrectOk.data.subscription.daysRemaining, 45);

    // 12. Admin Centers: add, hide, reorder, double-confirm soft delete preserving linked records
    const addCenter = await httpJson(baseUrl, "POST", "/api/admin/btmo/centers", ownerToken, {
      name: "آکادمی موسیقی کرماشان",
      city: "کرمانشاه",
      phone: "08338210000",
      managerName: "استاد مرادی",
    });
    assert.equal(addCenter.status, 200);
    const createdCenterId = addCenter.data.id;

    // Hide center -> disappears from public overview, still present in admin workspace
    const hideCenter = await httpJson(baseUrl, "POST", "/api/admin/btmo/centers", ownerToken, {
      id: createdCenterId,
      name: "آکادمی موسیقی کرماشان",
      hidden: true,
    });
    assert.equal(hideCenter.status, 200);

    const pubAfterHide = await httpJson(baseUrl, "GET", "/api/btmo/overview");
    assert.equal(pubAfterHide.data.centers.some((c) => c.id === createdCenterId), false);
    const wsAfterHide = await httpJson(baseUrl, "GET", "/api/admin/btmo/workspace", ownerToken);
    assert.equal(wsAfterHide.data.centers.some((c) => c.id === createdCenterId && c.hidden === true), true);

    // Delete without confirmation returns 400
    const delNoConfirm = await httpJson(baseUrl, "DELETE", `/api/admin/btmo/centers/${createdCenterId}`, ownerToken);
    assert.equal(delNoConfirm.status, 400);

    // Delete with confirm=true soft-deletes & preserves linked requests
    const createdAcademyCenter = wsAfterHide.data.centers.find((c) => c.name === "آموزشگاه تخصصی سرایش");
    assert.ok(createdAcademyCenter);
    const delWithConfirm = await httpJson(
      baseUrl,
      "DELETE",
      `/api/admin/btmo/centers/${createdAcademyCenter.id}?confirm=true`,
      ownerToken
    );
    assert.equal(delWithConfirm.status, 200);
    assert.equal(delWithConfirm.data.softDeleted, true);
    assert.equal(delWithConfirm.data.preservedLinkedRecords, true);

    // Requests remain intact in workspace even after center soft-delete
    const wsAfterDel = await httpJson(baseUrl, "GET", "/api/admin/btmo/workspace", ownerToken);
    assert.equal(wsAfterDel.data.requests.some((r) => r.id === acadReqId), true);

    // 13. Individuals: User 2 requests deletion -> Admin edits / soft-deletes preserving history
    const userDelReq = await httpJson(baseUrl, "POST", "/api/btmo/individual/request-delete", user2Token, {
      reason: "پایان دوره آموزشی",
    });
    assert.equal(userDelReq.status, 200);
    assert.equal(userDelReq.data.deleteRequested, true);

    const indRecordId = userDelReq.data.id;
    const adminEditInd = await httpJson(baseUrl, "POST", "/api/admin/btmo/individuals", ownerToken, {
      id: indRecordId,
      firstName: "بهرام",
      lastName: "کلهر",
      hidden: true,
      clearDeleteRequest: false,
    });
    assert.equal(adminEditInd.status, 200);
    assert.equal(adminEditInd.data.hidden, true);

    const adminDelInd = await httpJson(
      baseUrl,
      "DELETE",
      `/api/admin/btmo/individuals/${indRecordId}?confirm=true`,
      ownerToken
    );
    assert.equal(adminDelInd.status, 200);
    assert.equal(adminDelInd.data.softDeleted, true);

    // 14. Display Config: edit, hide, disable, add custom section, delete with confirmation, server blocks disabled service
    const itemsCopy = wsAfterDel.data.displayConfig.items.map((item) => {
      if (item.id === "btmo_service_consult") {
        return { ...item, title: "مشاوره تخصصی BTMO", enabled: false, hidden: true };
      }
      return item;
    });
    itemsCopy.push({
      id: "btmo_custom_notice_1",
      itemKind: "CUSTOM_SECTION",
      trackScope: "ALL",
      actionKey: "CUSTOM_INFO",
      title: "راهنمای ثبت مدارک آموزشگاه‌ها",
      description: "توضیحات اختصاصی اضافه شده توسط مدیر",
      iconKey: "INFO",
      enabled: true,
      hidden: false,
      sortOrder: 99,
      isBuiltIn: false,
    });
    const saveDisplay = await httpJson(baseUrl, "PUT", "/api/admin/btmo/display-config", ownerToken, { items: itemsCopy });
    assert.equal(saveDisplay.status, 200);

    const pubAfterDisplay = await httpJson(baseUrl, "GET", "/api/btmo/overview");
    assert.equal(pubAfterDisplay.data.displayConfig.items.some((i) => i.id === "btmo_service_consult"), false);
    assert.equal(pubAfterDisplay.data.displayConfig.items.some((i) => i.id === "btmo_custom_notice_1"), true);

    // Disabled/hidden service blocked on server submission (403)
    const blockedConsultSubmit = await httpJson(baseUrl, "POST", "/api/btmo/requests", user1Token, {
      trackType: "INDIVIDUAL",
      serviceType: "CONSULTATION",
      firstName: "سارا",
      lastName: "شریفی",
      phone: "09185551101",
    });
    assert.equal(blockedConsultSubmit.status, 403);

    // Delete custom display section with confirmation (preserves submitted requests!)
    const delCustomDisplay = await httpJson(
      baseUrl,
      "DELETE",
      "/api/admin/btmo/display-config/btmo_custom_notice_1?confirm=true",
      ownerToken
    );
    assert.equal(delCustomDisplay.status, 200);
    assert.equal(delCustomDisplay.data.items.some((i) => i.id === "btmo_custom_notice_1"), false);

    // 15. Reload persistence across fresh BtmoAuthService instance from disk
    const reloaded = new BtmoAuthService({
      storePath,
      tokenSecret: "btmo-network-test-secret-key-min-32-chars",
      nowFn: () => now,
    });
    const persistedWs = reloaded.getAdminBtmoWorkspace({ token: ownerToken });
    assert.equal(persistedWs.ok, true);
    assert.equal(persistedWs.data.requests.some((r) => r.id === acadReqId), true);
    assert.equal(persistedWs.data.requests.some((r) => r.id === consultReqId && r.status === "APPROVED"), true);
    assert.equal(persistedWs.data.subscriptions.some((s) => s.id === acadSub.id && s.renewalCount === 1), true);
    assert.equal(persistedWs.data.subscriptions.some((s) => s.id === indSubId && s.daysRemaining === 45), true);
  } finally {
    await new Promise((resolve) => server.close(resolve));
    fs.rmSync(tmpDir, { recursive: true, force: true });
  }
});
