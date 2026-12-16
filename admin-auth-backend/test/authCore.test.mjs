import test from "node:test";
import assert from "node:assert/strict";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import { BtmoAuthService } from "../src/authCore.mjs";
import { createBtmoHttpServer } from "../src/server.mjs";
import { createPortalMediaStore } from "../src/mediaStore.mjs";

test("Complete User Mobile Registration/Login, Bootstrap Admin Rotation, Ambassador & Angels Workflows, Anti-Escalation", async () => {
  const tmpDir = fs.mkdtempSync(path.join(os.tmpdir(), "btmo-auth-test-"));
  const storePath = path.join(tmpDir, "store.json");
  let now = 1_700_000_000_000;

  const service = new BtmoAuthService({
    storePath,
    tokenSecret: "test-secret-key-at-least-32-chars-long",
    nowFn: () => now,
  });

  // 1. Initial bootstrap creates admin/admin (Owner, mustChangePassword: true) hashed with bcrypt
  const boot1 = service.bootstrapOwnerIfNeeded({ username: "admin", initialPassword: "admin" });
  assert.equal(boot1.created, true);

  const rawDisk1 = fs.readFileSync(storePath, "utf8");
  assert.equal(rawDisk1.includes('"admin"'), true);
  assert.equal(rawDisk1.includes("$2"), true);
  assert.equal(rawDisk1.includes('"password":"admin"'), false);

  // 2. Normal user registers via mobile + password WITHOUT Gmail or OTP; duplicate phone rejected
  const regOk = service.registerUser({
    firstName: "سهیل",
    lastName: "دولتمندی",
    phone: "09183596901",
    nationalId: "1234567891",
    password: "UserPass1234",
    confirmPassword: "UserPass1234",
    organizationId: "org_university_student",
  });
  assert.equal(regOk.ok, true);
  assert.equal(regOk.data.role, "USER");
  assert.equal(regOk.data.angelsStatus, "NONE");
  assert.equal(regOk.data.phoneVerified, false);
  assert.equal(regOk.data.nationalId, "1234567891");
  assert.equal(regOk.data.identityComplete, true);

  const regDup = service.registerUser({
    firstName: "تست",
    lastName: "تکراری",
    phone: "+989183596901",
    nationalId: "0012345679",
    password: "UserPass1234",
    confirmPassword: "UserPass1234",
  });
  assert.equal(regDup.ok, false);
  assert.equal(regDup.status, 409);

  // User login works with mobile + password
  const userLogin = service.loginUser({ phone: "09183596901", password: "UserPass1234", clientIp: "1.1.1.1" });
  assert.equal(userLogin.ok, true);
  const userToken = userLogin.data.token;

  // Regular user CANNOT log in via Admin route or use Admin/Ambassador endpoints
  const userAsAdmin = service.loginAdmin({ username: "09183596901", password: "UserPass1234", clientIp: "1.1.1.2" });
  assert.equal(userAsAdmin.ok, false);
  assert.equal(userAsAdmin.status, 401);

  assert.equal(service.requireActiveAdmin(userToken).status, 403);
  assert.equal(service.listAdmins({ token: userToken }).status, 403);
  assert.equal(service.createAdmin({ token: userToken, username: "hack", password: "StrongPassword123!", role: "Owner" }).status, 403);
  assert.equal(service.upsertCmsItem({ token: userToken, collection: "pages", item: { title: "x" } }).status, 403);
  assert.equal(
    service.submitAmbassadorRequest({
      token: userToken,
      recruitName: "دانشجوی نمونه",
      recruitPhone: "09181112233",
      organizationId: "org_university_student",
    }).status,
    403
  );

  // Chat message blocked before rules acceptance
  const blockedMsg = service.postChatMessage({ token: userToken, roomId: "house_guitar", text: "سلام" });
  assert.equal(blockedMsg.ok, false);
  assert.equal(blockedMsg.code, "RULES_NOT_ACCEPTED");

  // Accept rules then post message works
  assert.equal(service.acceptChatRules({ token: userToken }).ok, true);
  assert.equal(service.postChatMessage({ token: userToken, roomId: "house_guitar", text: "سلام به گیتاریست‌ها" }).ok, true);

  // 3. Initial admin login forces password rotation
  const adminInitLogin = service.loginAdmin({ username: "admin", password: "admin", clientIp: "1.1.1.3" });
  assert.equal(adminInitLogin.ok, true);
  assert.equal(adminInitLogin.data.role, "Owner");
  assert.equal(adminInitLogin.data.mustChangePassword, true);
  const initToken = adminInitLogin.data.token;

  assert.equal(service.requireActiveAdmin(initToken).status, 403);
  assert.equal(service.requireActiveAdmin(initToken).code, "PASSWORD_CHANGE_REQUIRED");

  const okChange = service.changePassword({
    token: initToken,
    newPassword: "BtmoOwner#2026Secure!",
    confirmPassword: "BtmoOwner#2026Secure!",
  });
  assert.equal(okChange.ok, true);
  assert.equal(okChange.data.mustChangePassword, false);
  const ownerToken = okChange.data.token;

  assert.equal(service.loginAdmin({ username: "admin", password: "admin", clientIp: "1.1.1.4" }).ok, false);
  assert.equal(service.verifyToken(initToken).code, "SESSION_REVOKED");

  // 4. Owner promotes user to AMBASSADOR and approves Angels status
  const promoteAmb = service.setUserRole({
    token: ownerToken,
    phoneOrUserId: "09183596901",
    newRole: "AMBASSADOR",
    organizationId: "org_university_student",
    assignedOrgTitle: "انجمن موسیقی دانشجویی",
  });
  assert.equal(promoteAmb.ok, true);
  assert.equal(promoteAmb.data.role, "AMBASSADOR");

  const approveAngels = service.setUserAngelsStatus({
    token: ownerToken,
    phoneOrUserId: "09183596901",
    angelsStatus: "APPROVED",
  });
  assert.equal(approveAngels.ok, true);
  assert.equal(approveAngels.data.angelsStatus, "APPROVED");

  // Re-login reflects AMBASSADOR role + APPROVED Angels status, still blocked from Admin panel
  const ambLogin = service.loginUser({ phone: "09183596901", password: "UserPass1234", clientIp: "1.1.1.9" });
  assert.equal(ambLogin.ok, true);
  assert.equal(ambLogin.data.role, "AMBASSADOR");
  assert.equal(ambLogin.data.angelsStatus, "APPROVED");
  const ambToken = ambLogin.data.token;

  assert.equal(service.requireActiveAdmin(ambToken).status, 403);
  assert.equal(service.upsertCmsItem({ token: ambToken, collection: "organizations", item: { title: "X" } }).status, 403);

  // Ambassador can submit referral registrations & list own referrals
  const ambReq = service.submitAmbassadorRequest({
    token: ambToken,
    recruitName: "آرمان حسینی",
    recruitPhone: "09187776655",
    organizationId: "org_university_student",
    organizationTitle: "انجمن موسیقی دانشجویی",
    positionType: "SPECIALIZED",
    instrument: "گیتار",
    notes: "دانشجوی علاقه‌مند در دانشگاه کرمانشاه",
  });
  assert.equal(ambReq.ok, true);
  assert.equal(ambReq.data.requestType, "AMBASSADOR_REFERRAL");

  // 5. Real HTTP server integration check
  const httpServer = createBtmoHttpServer(service);
  await new Promise((resolve) => httpServer.listen(0, "127.0.0.1", resolve));
  const { port } = httpServer.address();
  try {
    const roleEscalationResp = await fetch(`http://127.0.0.1:${port}/api/users/me/role`, {
      method: "PATCH",
      headers: { Authorization: `Bearer ${ambToken}`, "Content-Type": "application/json" },
      body: JSON.stringify({ role: "Owner" }),
    });
    assert.equal(roleEscalationResp.status, 403);

    const ambAdminBlocked = await fetch(`http://127.0.0.1:${port}/api/admin/session`, {
      headers: { Authorization: `Bearer ${ambToken}` },
    });
    assert.equal(ambAdminBlocked.status, 403);

    const ownerOk = await fetch(`http://127.0.0.1:${port}/api/admin/session`, {
      headers: { Authorization: `Bearer ${ownerToken}` },
    });
    assert.equal(ownerOk.status, 200);
  } finally {
    httpServer.close();
  }
});

test("Granular RBAC, Admin Revocation, Org Manager Isolation, Student Onboarding, Timers & Chairs", async () => {
  const tmpDir = fs.mkdtempSync(path.join(os.tmpdir(), "btmo-rbac-test-"));
  const storePath = path.join(tmpDir, "store.json");
  const service = new BtmoAuthService({
    storePath,
    tokenSecret: "rbac-secret-key-at-least-32-chars-long",
  });

  service.bootstrapOwnerIfNeeded({ username: "owner", initialPassword: "OwnerInit#2026" });
  const initLogin = service.loginAdmin({ username: "owner", password: "OwnerInit#2026", clientIp: "127.0.0.1" });
  const ownerRot = service.changePassword({
    token: initLogin.data.token,
    newPassword: "OwnerRotated#2026Secure!",
    confirmPassword: "OwnerRotated#2026Secure!",
  });
  const ownerToken = ownerRot.data.token;

  // Student self-registration succeeds; ORG_MANAGER cannot be self-assigned
  const studentReg = service.registerUser({
    firstName: "پارسا",
    lastName: "احمدی",
    phone: "09181119988",
    nationalId: "0010000003",
    password: "StudentPass#1",
    confirmPassword: "StudentPass#1",
    role: "STUDENT",
    primaryInstrument: "سه‌تار",
    profileMeta: { schoolName: "دبیرستان علامه", grade: "یازدهم" },
  });
  assert.equal(studentReg.ok, true);
  assert.equal(studentReg.data.role, "STUDENT");
  assert.equal(studentReg.data.profileMeta.schoolName, "دبیرستان علامه");

  const forcedOrgReg = service.registerUser({
    firstName: "کاربر",
    lastName: "متقلب",
    phone: "09182229988",
    nationalId: "0010000011",
    password: "StudentPass#1",
    confirmPassword: "StudentPass#1",
    role: "ORG_MANAGER",
  });
  assert.equal(forcedOrgReg.ok, true);
  assert.equal(forcedOrgReg.data.role, "USER");

  // Owner promotes user to ORG_MANAGER
  const promoteOrgMgr = service.setUserRole({
    token: ownerToken,
    phoneOrUserId: "09182229988",
    newRole: "ORG_MANAGER",
    managedOrganizationId: "org_student",
  });
  assert.equal(promoteOrgMgr.ok, true);
  assert.equal(promoteOrgMgr.data.role, "ORG_MANAGER");
  assert.equal(promoteOrgMgr.data.managedOrganizationId, "org_student");

  // Owner creates scoped Org Manager admin & Timer/Chair sub-admin
  const createTimersAdmin = service.createAdmin({
    token: ownerToken,
    username: "timer_mgr",
    password: "TimerAdmin#2026!",
    role: "Admin",
    permissions: ["TIMERS", "CHAIRS"],
    displayTitle: "مسئول شمارش معکوس و کرسی‌ها",
  });
  assert.equal(createTimersAdmin.ok, true);
  const subLogin = service.loginAdmin({ username: "timer_mgr", password: "TimerAdmin#2026!" });
  const subRot = service.changePassword({
    token: subLogin.data.token,
    newPassword: "TimerAdminRotated#2026!",
    confirmPassword: "TimerAdminRotated#2026!",
  });
  const subToken = subRot.data.token;

  // Sub-admin can edit TIMERS & CHAIRS, blocked on EVENTS/PAGES/USERS
  assert.equal(
    service.upsertCmsItem({
      token: subToken,
      collection: "event_countdown_timers",
      item: { id: "t_1", title: "جشنواره موسیقی نواحی", targetEpochMs: Date.now() + 7200000, categoryScope: "ALL" },
    }).ok,
    true
  );
  assert.equal(
    service.upsertCmsItem({
      token: subToken,
      collection: "free_thinking_chairs",
      item: { id: "c_1", title: "آینده موسیقی محلی کرمانشاه", topic: "نواهای زاگرس", status: "UPCOMING" },
    }).ok,
    true
  );
  const blockedEvents = service.upsertCmsItem({
    token: subToken,
    collection: "events",
    item: { id: "e_1", title: "رویداد غیرمجاز" },
  });
  assert.equal(blockedEvents.ok, false);
  assert.equal(blockedEvents.code, "INSUFFICIENT_PERMISSION");

  // Student submits Free-Thinking Chair registration + topic proposal; sub-admin approves
  const chairReg = service.submitChairRegistration({
    token: studentReg.data.token,
    chairId: "c_1",
    submissionKind: "TOPIC_PROPOSAL",
    proposedTopic: "بررسی تنبور در موسیقی دانش‌آموزی",
    notes: "آماده ارائه ۱۰ دقیقه‌ای",
  });
  assert.equal(chairReg.ok, true);
  assert.equal(chairReg.data.status, "PENDING");

  const chairApprove = service.updateChairRegistrationStatus({
    token: subToken,
    registrationId: chairReg.data.id,
    status: "APPROVED",
    adminNote: "تأیید شد",
  });
  assert.equal(chairApprove.ok, true);
  assert.equal(chairApprove.data.status, "APPROVED");

  // Org Manager admin isolation
  service.createAdmin({
    token: ownerToken,
    username: "org_kermanshah",
    password: "OrgAdminPass#2026!",
    role: "Org Manager",
    permissions: ["PAGES", "EVENTS"],
    managedOrganizationId: "org_student",
  });
  const orgLogin = service.loginAdmin({ username: "org_kermanshah", password: "OrgAdminPass#2026!" });
  const orgRot = service.changePassword({
    token: orgLogin.data.token,
    newPassword: "OrgAdminRotated#2026!",
    confirmPassword: "OrgAdminRotated#2026!",
  });
  const orgToken = orgRot.data.token;

  assert.equal(
    service.upsertCmsItem({
      token: orgToken,
      collection: "events",
      item: { id: "ev_own", title: "نشست تشکل خودی", organizationId: "org_student" },
    }).ok,
    true
  );
  const crossOrgAttempt = service.upsertCmsItem({
    token: orgToken,
    collection: "events",
    item: { id: "ev_other", title: "نشست تشکل دیگر", organizationId: "org_civic" },
  });
  assert.equal(crossOrgAttempt.ok, false);
  assert.equal(crossOrgAttempt.code, "ORG_SCOPE_FORBIDDEN");

  // Revoke sub-admin -> existing token fails immediately and login is blocked
  const revoked = service.updateAdminRole({
    token: ownerToken,
    targetUsername: "timer_mgr",
    isRevoked: true,
  });
  assert.equal(revoked.ok, true);
  assert.equal(revoked.data.isRevoked, true);
  assert.equal(service.requireActiveAdmin(subToken).status, 401);
  assert.equal(service.loginAdmin({ username: "timer_mgr", password: "TimerAdminRotated#2026!" }).code, "ADMIN_REVOKED");

  // Audit log captures creation, CMS mutations, chair review, and revocation
  const audits = service.listAuditLogs({ token: ownerToken });
  assert.equal(audits.ok, true);
  assert.ok(audits.data.logs.some((l) => l.action === "ADMIN_REVOKE" && l.targetId === "timer_mgr"));
  assert.ok(audits.data.logs.some((l) => l.action === "CHAIR_REGISTRATION_REVIEW"));
});

test("Addendum 1: Server Time Endpoint, Granular Event RBAC, Category Owner Guard, URL/Poster Validation", async () => {
  const tmpDir = fs.mkdtempSync(path.join(os.tmpdir(), "mok-events-rbac-"));
  const storePath = path.join(tmpDir, "store.json");
  let now = 1_750_000_000_000;
  const service = new BtmoAuthService({
    storePath,
    tokenSecret: "mok-events-secret-key-at-least-32-chars",
    nowFn: () => now,
  });

  service.bootstrapOwnerIfNeeded({ username: "owner", initialPassword: "OwnerInit#2026" });
  const initLogin = service.loginAdmin({ username: "owner", password: "OwnerInit#2026" });
  const ownerToken = service.changePassword({
    token: initLogin.data.token,
    newPassword: "OwnerRotated#2026!",
    confirmPassword: "OwnerRotated#2026!",
  }).data.token;

  // Create editor with EVENTS_CREATE + EVENTS_EDIT only (no EVENTS_PUBLISH, no EVENTS_DELETE, no EVENT_CATEGORIES)
  service.createAdmin({
    token: ownerToken,
    username: "event_editor",
    password: "EventEditor#2026!",
    role: "Content Manager",
    permissions: ["EVENTS_VIEW", "EVENTS_CREATE", "EVENTS_EDIT"],
  });
  const edLogin = service.loginAdmin({ username: "event_editor", password: "EventEditor#2026!" });
  const edToken = service.changePassword({
    token: edLogin.data.token,
    newPassword: "EventEditorRot#2026!",
    confirmPassword: "EventEditorRot#2026!",
  }).data.token;

  // Editor can create DRAFT event
  const createRes = service.upsertCmsItem({
    token: edToken,
    collection: "events",
    item: { id: "ev_add1", title: "شب موسیقی بیستون", status: "DRAFT", startEpochMs: now + 86400000 },
  });
  assert.equal(createRes.ok, true);

  // Editor cannot publish event without EVENTS_PUBLISH
  const pubBlocked = service.upsertCmsItem({
    token: edToken,
    collection: "events",
    item: { id: "ev_add1", title: "شب موسیقی بیستون", status: "PUBLISHED", startEpochMs: now + 86400000 },
  });
  assert.equal(pubBlocked.ok, false);
  assert.equal(pubBlocked.code, "INSUFFICIENT_PERMISSION");

  // Editor cannot edit event_categories or mok_events_display_config (OWNER only)
  assert.equal(
    service.upsertCmsItem({ token: edToken, collection: "event_categories", item: { id: "cat_x", title: "دسته جدید" } }).status,
    403
  );
  assert.equal(
    service.savePortalConfig({ token: edToken, key: "mok_events_display_config", value: { showHomeWidget: false } }).status,
    403
  );

  // Invalid URL or SVG poster rejected
  const badUrlRes = service.upsertCmsItem({
    token: ownerToken,
    collection: "events",
    item: { id: "ev_bad_url", title: "تست", ticketUrl: "javascript:alert(1)" },
  });
  assert.equal(badUrlRes.status, 400);
  const badPosterRes = service.upsertCmsItem({
    token: ownerToken,
    collection: "events",
    item: { id: "ev_bad_img", title: "تست", imageUrl: "https://evil.example/a.svg" },
  });
  assert.equal(badPosterRes.status, 400);

  // Owner updates Home display config and publishes event -> captured in audit logs
  assert.equal(
    service.savePortalConfig({
      token: ownerToken,
      key: "mok_events_display_config",
      value: { showHomeWidget: true, primaryEventId: "ev_add1" },
    }).ok,
    true
  );
  assert.equal(
    service.upsertCmsItem({
      token: ownerToken,
      collection: "events",
      item: { id: "ev_add1", title: "شب موسیقی بیستون", status: "PUBLISHED", startEpochMs: now + 86400000 },
    }).ok,
    true
  );

  const audits = service.listAuditLogs({ token: ownerToken }).data.logs;
  assert.ok(audits.some((l) => l.action === "UPDATE_HOME_EVENT_DISPLAY"));
  assert.ok(audits.some((l) => l.action === "PUBLISH_OR_STATUS_EVENT"));

  // HTTP /api/time and X-Server-Epoch-Ms header check
  const httpServer = createBtmoHttpServer(service);
  await new Promise((resolve) => httpServer.listen(0, "127.0.0.1", resolve));
  try {
    const { port } = httpServer.address();
    const timeResp = await fetch(`http://127.0.0.1:${port}/api/time`);
    assert.equal(timeResp.status, 200);
    assert.equal(timeResp.headers.get("x-server-epoch-ms"), String(now));
    const timeBody = await timeResp.json();
    assert.equal(timeBody.serverNowMs, now);
  } finally {
    httpServer.close();
  }
});

test("Master Prompt: HOUSE & CLUB chat rooms enforce MEMBERSHIP_REQUIRED until active membership", async () => {
  const tmpDir = fs.mkdtempSync(path.join(os.tmpdir(), "mok-sub-chat-"));
  const storePath = path.join(tmpDir, "store.json");
  let now = 1_750_000_000_000;
  const service = new BtmoAuthService({
    storePath,
    tokenSecret: "mok-sub-chat-secret-key-at-least-32-chars",
    nowFn: () => now,
  });

  service.bootstrapOwnerIfNeeded({ username: "owner", initialPassword: "OwnerInit#2026" });
  const ownerInit = service.loginAdmin({ username: "owner", password: "OwnerInit#2026" });
  const ownerToken = service.changePassword({
    token: ownerInit.data.token,
    newPassword: "OwnerRotated#2026!",
    confirmPassword: "OwnerRotated#2026!",
  }).data.token;

  const reg = service.registerUser({
    firstName: "سهراب",
    lastName: "کرمی",
    phone: "09185550011",
    nationalId: "0010000021",
    password: "UserPass#2026",
    confirmPassword: "UserPass#2026",
  });
  const userToken = reg.data.token;
  const userId = reg.data.userId;
  service.acceptChatRules({ token: userToken });

  service.state.chatRooms.push({
    id: "room_house_violin",
    title: "خانه ویولن",
    roomType: "HOUSE",
    scopeKey: "house_violin",
  });

  // Unapproved user blocked with 403 MEMBERSHIP_REQUIRED
  const blocked = service.postChatMessage({
    token: userToken,
    roomId: "room_house_violin",
    text: "سلام اعضای خانه ویولن",
  });
  assert.equal(blocked.ok, false);
  assert.equal(blocked.status, 403);
  assert.equal(blocked.code, "MEMBERSHIP_REQUIRED");

  // Pending membership stays blocked; Active unlocks without expiration
  service.savePortalConfig({
    token: ownerToken,
    key: "mok_space_memberships",
    value: {
      items: [
        {
          id: "m1",
          targetType: "HOUSE",
          targetId: "house_violin",
          userId,
          status: "PENDING_APPROVAL",
        },
      ],
    },
  });
  assert.equal(
    service.postChatMessage({ token: userToken, roomId: "room_house_violin", text: "پیام اول" }).code,
    "MEMBERSHIP_REQUIRED"
  );

  service.savePortalConfig({
    token: ownerToken,
    key: "mok_space_memberships",
    value: {
      items: [
        {
          id: "m1",
          targetType: "HOUSE",
          targetId: "house_violin",
          userId,
          status: "ACTIVE",
        },
      ],
    },
  });
  const allowed = service.postChatMessage({
    token: userToken,
    roomId: "room_house_violin",
    text: "پیام مجاز در خانه ویولن",
  });
  assert.equal(allowed.ok, true);
});

test("RBAC 3-tier security: unverified designated numbers stay USER; verified Owner/Admin enforce strict boundaries", () => {
  const service = new BtmoAuthService({
    tokenSecret: "mok_rbac_test_secret_1234567890",
  });
  service.bootstrapOwnerIfNeeded({
    username: "rootowner",
    initialPassword: "BootstrapRootPassword#2026!",
  });
  const bootLogin = service.loginAdmin({ username: "rootowner", password: "BootstrapRootPassword#2026!" });
  const rootOwnerToken = service.changePassword({
    token: bootLogin.data.token,
    newPassword: "RootOwnerStrongPass#2026!",
    confirmPassword: "RootOwnerStrongPass#2026!",
  }).data.token;

  // Unverified self-registration using designated Owner/Admin phone numbers MUST NOT auto-grant privilege
  const unverifiedOwnerAttempt = service.registerUser({
    firstName: "سهیل",
    lastName: "دولتمندی",
    phone: "09189282867",
    nationalId: "3259876545",
    password: "SoheilUserPass#2026",
    confirmPassword: "SoheilUserPass#2026",
  });
  assert.equal(unverifiedOwnerAttempt.ok, true);
  assert.equal(unverifiedOwnerAttempt.data.role, "USER");
  assert.equal(unverifiedOwnerAttempt.data.audience, "user");
  assert.equal(service.requireActiveAdmin(unverifiedOwnerAttempt.data.token).status, 403);

  const unverifiedAdminAttempt = service.registerUser({
    firstName: "زهرا",
    lastName: "آرام",
    phone: "09183596901",
    nationalId: "3251234560",
    password: "ZahraUserPass#2026",
    confirmPassword: "ZahraUserPass#2026",
  });
  assert.equal(unverifiedAdminAttempt.ok, true);
  assert.equal(unverifiedAdminAttempt.data.role, "USER");
  assert.equal(unverifiedAdminAttempt.data.audience, "user");

  // Promoting to Owner/Admin WITHOUT phone verification MUST fail with 403 PHONE_VERIFICATION_REQUIRED
  const unverifiedPromo = service.setUserRole({
    token: rootOwnerToken,
    phoneOrUserId: "09189282867",
    newRole: "Owner",
    verifyPhone: false,
  });
  assert.equal(unverifiedPromo.ok, false);
  assert.equal(unverifiedPromo.status, 403);
  assert.equal(unverifiedPromo.code, "PHONE_VERIFICATION_REQUIRED");

  // Owner verifies and activates Soheil (Owner) and Zahra (Admin)
  const ownerPromo = service.setUserRole({
    token: rootOwnerToken,
    phoneOrUserId: "09189282867",
    newRole: "Owner",
    verifyPhone: true,
  });
  assert.equal(ownerPromo.ok, true);
  assert.equal(ownerPromo.data.role, "Owner");
  assert.equal(ownerPromo.data.roleLabel, "مالک");

  const adminPromo = service.setUserRole({
    token: rootOwnerToken,
    phoneOrUserId: "09183596901",
    newRole: "Admin",
    verifyPhone: true,
  });
  assert.equal(adminPromo.ok, true);
  assert.equal(adminPromo.data.role, "Admin");
  assert.equal(adminPromo.data.roleLabel, "مدیر / ادمین");

  // Refresh session confirms verified Owner & Admin audiences + permissions
  const soheilLogin = service.loginUser({ phone: "09189282867", password: "SoheilUserPass#2026" });
  assert.equal(soheilLogin.ok, true);
  assert.equal(soheilLogin.data.audience, "admin");
  assert.equal(soheilLogin.data.role, "Owner");
  assert.equal(soheilLogin.data.roleLabel, "مالک");
  assert.deepEqual(soheilLogin.data.permissions, ["ALL"]);

  const zahraSession = service.getSession({ token: unverifiedAdminAttempt.data.token });
  assert.equal(zahraSession.ok, true);
  assert.equal(zahraSession.data.audience, "admin");
  assert.equal(zahraSession.data.role, "Admin");
  assert.equal(zahraSession.data.roleLabel, "مدیر / ادمین");

  // Admin can manage normal CMS content (EVENTS/PAGES)
  const adminUpsertEvent = service.upsertCmsItem({
    token: zahraSession.data.token,
    collection: "events",
    item: { id: "ev_rbac_1", title: "کنسرت فصلی", categoryId: "cat_music_nights", status: "ACTIVE" },
  });
  assert.equal(adminUpsertEvent.ok, true);

  // Admin can list ONLY lower-tier managers (Primary Owner & peer/Owner hidden), and MUST be blocked from creating peer/Owner admins or tampering with ownership
  const zahraAdminList = service.listAdmins({ token: zahraSession.data.token });
  assert.equal(zahraAdminList.status, 200);
  assert.equal(zahraAdminList.data.admins.some((a) => a.username === "09189282867" || a.role === "Owner" || a.role === "Admin"), false);
  assert.equal(
    service.createAdmin({
      token: zahraSession.data.token,
      username: "rogue_admin",
      password: "RogueAdminPassword#123",
      role: "Admin",
    }).status,
    403
  );
  assert.equal(
    service.setUserRole({
      token: zahraSession.data.token,
      phoneOrUserId: "09189282867",
      newRole: "USER",
    }).status,
    403
  );
  assert.equal(
    service.savePortalConfig({
      token: zahraSession.data.token,
      key: "mok_events_display_config",
      value: { showHomeWidget: false },
    }).status,
    403
  );

  // Verified Owner can access listAdmins, listAuditLogs, and portal sync
  assert.equal(service.listAdmins({ token: soheilLogin.data.token }).ok, true);
  assert.equal(service.listAuditLogs({ token: soheilLogin.data.token }).ok, true);
  const syncRes = service.getPortalSync();
  assert.equal(syncRes.ok, true);
  assert.ok(Array.isArray(syncRes.data.collections.events));
  assert.equal(syncRes.data.collections.events[0].id, "ev_rbac_1");
});

test("Admin session includes phoneVerified=true, full 7-field profile editing validates & enforces RBAC", async () => {
  const tmpDir = fs.mkdtempSync(path.join(os.tmpdir(), "btmo-profile-test-"));
  const storePath = path.join(tmpDir, "store.json");
  const service = new BtmoAuthService({
    storePath,
    tokenSecret: "test-profile-secret-key-at-least-32-chars",
  });

  const boot = service.bootstrapOwnerIfNeeded({ username: "admin", initialPassword: "admin" });
  assert.equal(boot.created, true);

  const initAdmin = service.loginAdmin({ username: "admin", password: "admin", clientIp: "127.0.0.1" });
  assert.equal(initAdmin.ok, true);
  assert.equal(initAdmin.data.phoneVerified, true);

  const rotated = service.changePassword({
    token: initAdmin.data.token,
    newPassword: "OwnerStrongPassword#2026",
    confirmPassword: "OwnerStrongPassword#2026",
  });
  assert.equal(rotated.ok, true);
  assert.equal(rotated.data.phoneVerified, true);

  const adminSess = service.getSession({ token: rotated.data.token });
  assert.equal(adminSess.ok, true);
  assert.equal(adminSess.data.phoneVerified, true);
  assert.equal(adminSess.data.audience, "admin");

  // Admin can update own profile fields too
  const adminSelfEdit = service.updateOwnProfile({
    token: rotated.data.token,
    firstName: "مدیر",
    lastName: "کل",
    phone: "۰۹۱۲۱۲۳۴۵۶۷",
    nationalId: "۱۲۳۴۵۶۷۸۹۱",
    position: "SPECIALIZED",
    organizationId: "org_mok_main",
  });
  assert.equal(adminSelfEdit.ok, true);
  assert.equal(adminSelfEdit.data.phone, "09121234567");
  assert.equal(adminSelfEdit.data.nationalId, "1234567891");
  assert.equal(adminSelfEdit.data.profileMeta.nationalId, undefined);
  assert.equal(adminSelfEdit.data.phoneVerified, true);

  // Register two users
  const u1 = service.registerUser({
    firstName: "نگار",
    lastName: "احمدی",
    phone: "09120001122",
    nationalId: "0020000006",
    password: "UserPass#2026",
    confirmPassword: "UserPass#2026",
  });
  assert.equal(u1.ok, true);
  const u2 = service.registerUser({
    firstName: "سارا",
    lastName: "رضایی",
    phone: "09120003344",
    nationalId: "0010000003",
    password: "UserPass#2026",
    confirmPassword: "UserPass#2026",
  });
  assert.equal(u2.ok, true);

  // Invalid national ID rejected
  const badNid = service.updateOwnProfile({
    token: u1.data.token,
    firstName: "نگار",
    lastName: "احمدی",
    nationalId: "12345",
  });
  assert.equal(badNid.ok, false);
  assert.equal(badNid.status, 400);
  assert.equal(badNid.code, "INVALID_NATIONAL_ID");

  // Duplicate phone rejected
  const dupPhone = service.updateOwnProfile({
    token: u1.data.token,
    firstName: "نگار",
    lastName: "احمدی",
    phone: "09120003344",
  });
  assert.equal(dupPhone.ok, false);
  assert.equal(dupPhone.status, 409);

  // Privilege escalation via profile update blocked for regular user
  const escRole = service.updateOwnProfile({
    token: u1.data.token,
    firstName: "نگار",
    lastName: "احمدی",
    role: "Owner",
  });
  assert.equal(escRole.ok, false);
  assert.equal(escRole.status, 403);

  const escAngels = service.updateOwnProfile({
    token: u1.data.token,
    firstName: "نگار",
    lastName: "احمدی",
    angelsStatus: "APPROVED",
  });
  assert.equal(escAngels.ok, false);
  assert.equal(escAngels.status, 403);

  // Authorized user update succeeds with phone update + re-issued token + nationalId + position + organizationId
  const userEdit = service.updateOwnProfile({
    token: u1.data.token,
    firstName: "نگار",
    lastName: "محمدی",
    phone: "۰۹۱۲۹۹۹۸۸۷۷",
    nationalId: "0012345679",
    position: "ATLAS",
    organizationId: "org_artists_atlas",
    primaryInstrument: "کمانچه",
  });
  assert.equal(userEdit.ok, true);
  assert.equal(userEdit.data.phone, "09129998877");
  assert.equal(userEdit.data.position, "ATLAS");
  assert.equal(userEdit.data.organizationId, "org_artists_atlas");
  assert.equal(userEdit.data.nationalId, "0012345679");
  assert.equal(userEdit.data.profileMeta.nationalId, undefined);
  assert.ok(userEdit.data.token !== u1.data.token);

  // Freshly re-issued token validates cleanly on getSession
  const sessAfterPhoneChange = service.getSession({ token: userEdit.data.token });
  assert.equal(sessAfterPhoneChange.ok, true);
  assert.equal(sessAfterPhoneChange.data.phone, "09129998877");

  // Regular user cannot call adminUpdateUserProfile; Owner can edit restricted fields
  const httpServer = createBtmoHttpServer(service);
  await new Promise((resolve) => httpServer.listen(0, "127.0.0.1", resolve));
  const { port } = httpServer.address();
  try {
    const userBlocked = await fetch(`http://127.0.0.1:${port}/api/admin/users/${encodeURIComponent(u1.data.userId)}/profile`, {
      method: "PATCH",
      headers: { Authorization: `Bearer ${userEdit.data.token}`, "Content-Type": "application/json" },
      body: JSON.stringify({ firstName: "نگار", lastName: "محمدی", role: "Owner", angelsStatus: "APPROVED" }),
    });
    assert.equal(userBlocked.status, 403);

    const ownerUpdated = await fetch(`http://127.0.0.1:${port}/api/admin/users/${encodeURIComponent(u1.data.userId)}/profile`, {
      method: "PATCH",
      headers: { Authorization: `Bearer ${rotated.data.token}`, "Content-Type": "application/json" },
      body: JSON.stringify({
        firstName: "نگار",
        lastName: "محمدی",
        phone: "09129998877",
        nationalId: "0012345679",
        position: "ANGELS",
        organizationId: "org_angels",
        role: "AMBASSADOR",
        angelsStatus: "APPROVED",
      }),
    });
    assert.equal(ownerUpdated.status, 200);
    const updatedJson = await ownerUpdated.json();
    assert.equal(updatedJson.role, "AMBASSADOR");
    assert.equal(updatedJson.angelsStatus, "APPROVED");
    assert.equal(updatedJson.position, "ANGELS");
    assert.equal(updatedJson.organizationId, "org_angels");
    assert.equal(updatedJson.nationalId, "0012345679");
    assert.equal(updatedJson.profileMeta.nationalId, undefined);
  } finally {
    httpServer.close();
  }
});

test("Section 1.1 & 1.2: Strict National ID Checksum, Duplicate Guard, Privacy Stripping, 5-Photo Profile Gallery & Private Media Gating", async () => {
  const tmpDir = fs.mkdtempSync(path.join(os.tmpdir(), "mok-identity-photos-"));
  const storePath = path.join(tmpDir, "store.json");
  const mediaDir = path.join(tmpDir, "media");
  const mediaStore = createPortalMediaStore(mediaDir);

  const service = new BtmoAuthService({
    storePath,
    tokenSecret: "mok-identity-gallery-secret-at-least-32-chars",
  });
  service.bootstrapOwnerIfNeeded({ username: "admin", initialPassword: "AdminInit#2026" });
  const initAdmin = service.loginAdmin({ username: "admin", password: "AdminInit#2026" });
  const ownerToken = service.changePassword({
    token: initAdmin.data.token,
    newPassword: "OwnerGalleryPass#2026!",
    confirmPassword: "OwnerGalleryPass#2026!",
  }).data.token;

  // Checksum & identical-digit rejections on registration
  assert.equal(
    service.registerUser({
      firstName: "علی",
      lastName: "رضایی",
      phone: "09181112233",
      nationalId: "0000000000",
      password: "Password#2026",
      confirmPassword: "Password#2026",
    }).code,
    "INVALID_NATIONAL_ID"
  );
  assert.equal(
    service.registerUser({
      firstName: "علی",
      lastName: "رضایی",
      phone: "09181112233",
      nationalId: "1234567890",
      password: "Password#2026",
      confirmPassword: "Password#2026",
    }).code,
    "INVALID_NATIONAL_ID"
  );
  assert.equal(
    service.registerUser({
      firstName: "علی",
      lastName: "رضایی",
      phone: "09181112233",
      password: "Password#2026",
      confirmPassword: "Password#2026",
    }).code,
    "MISSING_NATIONAL_ID"
  );

  // Register user 1 with Persian digits national ID
  const user1 = service.registerUser({
    firstName: "نیما",
    lastName: "شریفی",
    phone: "09183334455",
    nationalId: "۱۲۳۴۵۶۷۸۹۱",
    password: "Password#2026",
    confirmPassword: "Password#2026",
  });
  assert.equal(user1.ok, true);
  assert.equal(user1.data.nationalId, "1234567891");
  assert.equal(user1.data.identityComplete, true);

  // Duplicate national ID rejected with 409 DUPLICATE_NATIONAL_ID
  const dupNid = service.registerUser({
    firstName: "بهرام",
    lastName: "کریمی",
    phone: "09183339988",
    nationalId: "1234567891",
    password: "Password#2026",
    confirmPassword: "Password#2026",
  });
  assert.equal(dupNid.ok, false);
  assert.equal(dupNid.status, 409);
  assert.equal(dupNid.code, "DUPLICATE_NATIONAL_ID");

  // Register user 2 cleanly
  const user2 = service.registerUser({
    firstName: "رویا",
    lastName: "احمدی",
    phone: "09187778899",
    nationalId: "0012345679",
    password: "Password#2026",
    confirmPassword: "Password#2026",
  });
  assert.equal(user2.ok, true);

  // Privacy guard: National ID must NOT leak in listUsers, portal sync, presence, chat oversight, or audit logs
  const listedUsers = service.listUsers({ token: ownerToken });
  assert.equal(listedUsers.ok, true);
  const serializedUsers = JSON.stringify(listedUsers.data);
  assert.equal(serializedUsers.includes("1234567891"), false);
  assert.equal(serializedUsers.includes("0012345679"), false);

  const syncData = service.getPortalSync();
  assert.equal(JSON.stringify(syncData.data).includes("1234567891"), false);

  const oversight = service.getAdminChatOversight({ token: ownerToken });
  assert.equal(JSON.stringify(oversight.data).includes("1234567891"), false);

  const audits = service.listAuditLogs({ token: ownerToken });
  assert.equal(JSON.stringify(audits.data).includes("1234567891"), false);

  // Legacy incomplete user gets identityComplete=false and missingIdentityFields=["nationalId"]
  service.state.users["legacy_u1"] = {
    userId: "legacy_u1",
    firstName: "قدیمی",
    lastName: "عضو",
    phone: "09185554433",
    nationalId: "",
    role: "USER",
    profileMeta: { nationalId: "1234567890" },
  };
  const legacyListItem = service.listUsers({ token: ownerToken }).data.users.find((u) => u.userId === "legacy_u1");
  assert.equal(legacyListItem.identityComplete, false);
  assert.deepEqual(legacyListItem.missingIdentityFields, ["nationalId"]);

  // Valid minimal JPEG bytes (SOI + EOI) for HTTP photo gallery & media signature tests
  const validJpegBase64 = Buffer.from([0xff, 0xd8, 0xff, 0xe0, 0x00, 0x10, 0x4a, 0x46, 0x49, 0x46, 0x00, 0x01, 0xff, 0xd9]).toString("base64");
  const validMp3Base64 = Buffer.from([0x49, 0x44, 0x33, 0x03, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00]).toString("base64");
  const fakeSvgPayload = Buffer.from("<svg xmlns='http://www.w3.org/2000/svg'><script>alert(1)</script></svg>").toString("base64");

  const httpServer = createBtmoHttpServer(service, "local-json", mediaStore);
  await new Promise((resolve) => httpServer.listen(0, "127.0.0.1", resolve));
  const { port } = httpServer.address();
  const baseUrl = `http://127.0.0.1:${port}`;
  try {
    // Reject spoofed SVG claiming to be image/jpeg
    const spoofResp = await fetch(`${baseUrl}/api/portal/media/upload`, {
      method: "POST",
      headers: { Authorization: `Bearer ${user1.data.token}`, "Content-Type": "application/json" },
      body: JSON.stringify({
        fileName: "avatar.jpg",
        mimeType: "image/jpeg",
        base64Data: fakeSvgPayload,
        scope: "PROFILE_PHOTO",
      }),
    });
    assert.equal(spoofResp.status, 400);
    const spoofJson = await spoofResp.json();
    assert.equal(spoofJson.error, "INVALID_FILE_SIGNATURE");

    // Upload 5 profile photos via /api/users/me/profile-photos
    const photoIds = [];
    for (let i = 1; i <= 5; i += 1) {
      const addRes = await fetch(`${baseUrl}/api/users/me/profile-photos`, {
        method: "POST",
        headers: { Authorization: `Bearer ${user1.data.token}`, "Content-Type": "application/json" },
        body: JSON.stringify({
          fileName: `photo_${i}.jpg`,
          mimeType: "image/jpeg",
          base64Data: validJpegBase64,
          thumbnailBase64Data: validJpegBase64,
          width: 800,
          height: 800,
        }),
      });
      assert.equal(addRes.status, 201);
      const addJson = await addRes.json();
      assert.equal(addJson.photos.length, i);
      photoIds.push(addJson.photo.id);
    }

    // 6th photo rejected with 400 MAX_PROFILE_PHOTOS_REACHED
    const sixthRes = await fetch(`${baseUrl}/api/users/me/profile-photos`, {
      method: "POST",
      headers: { Authorization: `Bearer ${user1.data.token}`, "Content-Type": "application/json" },
      body: JSON.stringify({
        fileName: "photo_6.jpg",
        mimeType: "image/jpeg",
        base64Data: validJpegBase64,
      }),
    });
    assert.equal(sixthRes.status, 400);
    assert.equal((await sixthRes.json()).error, "MAX_PROFILE_PHOTOS_REACHED");

    // Switch primary to photo #3 and verify avatarUrl synced on session
    const setPrimaryRes = await fetch(`${baseUrl}/api/users/me/profile-photos/${photoIds[2]}/primary`, {
      method: "POST",
      headers: { Authorization: `Bearer ${user1.data.token}` },
    });
    assert.equal(setPrimaryRes.status, 200);
    const primaryJson = await setPrimaryRes.json();
    const photo3 = primaryJson.photos.find((p) => p.id === photoIds[2]);
    assert.equal(photo3.isPrimary, true);
    assert.equal(primaryJson.avatarUrl, photo3.imageUrl);

    // Replace photo #3 preserves slot & primary status
    const replaceRes = await fetch(`${baseUrl}/api/users/me/profile-photos/${photoIds[2]}/replace`, {
      method: "PATCH",
      headers: { Authorization: `Bearer ${user1.data.token}`, "Content-Type": "application/json" },
      body: JSON.stringify({
        fileName: "photo_3_new.jpg",
        mimeType: "image/jpeg",
        base64Data: validJpegBase64,
        thumbnailBase64Data: validJpegBase64,
      }),
    });
    assert.equal(replaceRes.status, 200);
    const replacedJson = await replaceRes.json();
    assert.equal(replacedJson.photo.isPrimary, true);
    assert.notEqual(replacedJson.photo.imageUrl, photo3.imageUrl);

    // Delete primary photo #3 -> auto-promotes remaining first photo
    const delRes = await fetch(`${baseUrl}/api/users/me/profile-photos/${photoIds[2]}`, {
      method: "DELETE",
      headers: { Authorization: `Bearer ${user1.data.token}` },
    });
    assert.equal(delRes.status, 200);
    const afterDelJson = await delRes.json();
    assert.equal(afterDelJson.photos.length, 4);
    assert.equal(afterDelJson.photos.filter((p) => p.isPrimary).length, 1);
    assert.equal(afterDelJson.avatarUrl, afterDelJson.photos.find((p) => p.isPrimary).imageUrl);

    // Private Support Ticket voice upload & access control
    const ticketRes = await fetch(`${baseUrl}/api/portal/tickets`, {
      method: "POST",
      headers: { Authorization: `Bearer ${user1.data.token}`, "Content-Type": "application/json" },
      body: JSON.stringify({
        subject: "مشکل فنی",
        category: "TECHNICAL",
        initialMessage: "لطفا فایل صوتی را بررسی کنید",
      }),
    });
    assert.equal(ticketRes.status, 201);
    const ticketJson = await ticketRes.json();

    const voiceRes = await fetch(`${baseUrl}/api/portal/tickets/${encodeURIComponent(ticketJson.ticket.id)}/voice`, {
      method: "POST",
      headers: { Authorization: `Bearer ${user1.data.token}`, "Content-Type": "application/json" },
      body: JSON.stringify({
        fileName: "ticket_voice.mp3",
        mimeType: "audio/mpeg",
        base64Data: validMp3Base64,
        durationSeconds: 7,
      }),
    });
    assert.equal(voiceRes.status, 201);
    const voiceJson = await voiceRes.json();
    const signedVoicePath = new URL(voiceJson.url, baseUrl).pathname + new URL(voiceJson.url, baseUrl).search;
    const rawVoicePath = new URL(voiceJson.url, baseUrl).pathname;

    // Unsigned direct request without token -> 403
    const unauthDownload = await fetch(`${baseUrl}${rawVoicePath}`);
    assert.equal(unauthDownload.status, 403);

    // Other ordinary user with Bearer token on unsigned path -> 403
    const user2Download = await fetch(`${baseUrl}${rawVoicePath}`, {
      headers: { Authorization: `Bearer ${user2.data.token}` },
    });
    assert.equal(user2Download.status, 403);

    // Ticket owner or Admin with Bearer OR valid signed URL -> 200 with Cache-Control: private, no-store
    const ownerBearerDownload = await fetch(`${baseUrl}${rawVoicePath}`, {
      headers: { Authorization: `Bearer ${user1.data.token}` },
    });
    assert.equal(ownerBearerDownload.status, 200);
    assert.equal(ownerBearerDownload.headers.get("cache-control"), "private, no-store");

    const signedDownload = await fetch(`${baseUrl}${signedVoicePath}`);
    assert.equal(signedDownload.status, 200);

    // Admin cannot delete non-owned unless admin; ordinary user2 cannot delete user1 media
    const user2DeleteBlocked = await fetch(`${baseUrl}${rawVoicePath}`, {
      method: "DELETE",
      headers: { Authorization: `Bearer ${user2.data.token}` },
    });
    assert.equal(user2DeleteBlocked.status, 403);

    const adminDownload = await fetch(`${baseUrl}${rawVoicePath}`, {
      headers: { Authorization: `Bearer ${ownerToken}` },
    });
    assert.equal(adminDownload.status, 200);

    // Private MOK team forum media gating
    const forumUpload = await fetch(`${baseUrl}/api/portal/media/upload`, {
      method: "POST",
      headers: { Authorization: `Bearer ${ownerToken}`, "Content-Type": "application/json" },
      body: JSON.stringify({
        fileName: "forum_photo.jpg",
        mimeType: "image/jpeg",
        base64Data: validJpegBase64,
        scope: "CHAT_IMAGE",
        roomId: "room_mok_team_forum",
      }),
    });
    assert.equal(forumUpload.status, 201);
    const forumJson = await forumUpload.json();
    const rawForumPath = new URL(forumJson.url, baseUrl).pathname;

    const user1ForumBlocked = await fetch(`${baseUrl}${rawForumPath}`, {
      headers: { Authorization: `Bearer ${user1.data.token}` },
    });
    assert.equal(user1ForumBlocked.status, 403);

    const adminForumAllowed = await fetch(`${baseUrl}${rawForumPath}`, {
      headers: { Authorization: `Bearer ${ownerToken}` },
    });
    assert.equal(adminForumAllowed.status, 200);
  } finally {
    httpServer.close();
  }
});




