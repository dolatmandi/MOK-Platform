import test from "node:test";
import assert from "node:assert/strict";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import { BtmoAuthService } from "../src/authCore.mjs";
import { createBtmoHttpServer } from "../src/server.mjs";

async function startTempServer() {
  const tmpDir = fs.mkdtempSync(path.join(os.tmpdir(), "mok-pin-nw-test-"));
  const storePath = path.join(tmpDir, "admin-auth-store.json");
  const authService = new BtmoAuthService({
    storePath,
    tokenSecret: "test-secret-key-for-pin-and-no-winner-tests-1234567890",
  });
  authService.bootstrapOwnerIfNeeded({
    username: "owner",
    initialPassword: "TestOwnerPassword#123!",
  });
  const server = createBtmoHttpServer(authService, "test-pin-nw");
  await new Promise((resolve) => server.listen(0, "127.0.0.1", resolve));
  const { port } = server.address();
  const baseUrl = `http://127.0.0.1:${port}`;
  return {
    baseUrl,
    server,
    authService,
    storePath,
    async close() {
      await new Promise((resolve) => server.close(resolve));
      fs.rmSync(tmpDir, { recursive: true, force: true });
    },
  };
}

async function reqJson(baseUrl, method, urlPath, { body = null, token = "", ip = "10.0.0.1" } = {}) {
  const headers = { "X-Forwarded-For": ip };
  if (token) headers.Authorization = `Bearer ${token}`;
  if (body !== null) headers["Content-Type"] = "application/json";
  const res = await fetch(`${baseUrl}${urlPath}`, {
    method,
    headers,
    body: body !== null ? JSON.stringify(body) : undefined,
  });
  const text = await res.text();
  let json = null;
  try { json = text ? JSON.parse(text) : null; } catch { json = { raw: text }; }
  return { status: res.status, json };
}

test("Phase 1–9: update-status, optional personal PIN, admin PIN RBAC, OTP removal, No-Winner guest, tracking & attachment security", async () => {
  const ctx = await startTempServer();
  try {
    // 1. GET /api/app/update-status works cleanly (imports fixed)
    const updateRes = await reqJson(ctx.baseUrl, "GET", "/api/app/update-status");
    assert.equal(updateRes.status, 200, `update-status expected 200, got ${updateRes.status}: ${JSON.stringify(updateRes.json)}`);
    assert.ok(updateRes.json && typeof updateRes.json === "object");

    // 2. Removed SMS OTP routes return 404
    const otpReqRes = await reqJson(ctx.baseUrl, "POST", "/api/portal/requests/claim/request-otp", {
      body: { trackingCode: "MOK-TEST1234", phone: "09120001122" },
    });
    assert.equal(otpReqRes.status, 404, "claim/request-otp must be removed (404)");
    const otpVerifyRes = await reqJson(ctx.baseUrl, "POST", "/api/portal/requests/claim/verify", {
      body: { trackingCode: "MOK-TEST1234", phone: "09120001122", otpCode: "123456" },
    });
    assert.equal(otpVerifyRes.status, 404, "claim/verify must be removed (404)");

    // 3. Register normal user (without PIN — optional!)
    const regUser = await reqJson(ctx.baseUrl, "POST", "/api/auth/register", {
      body: {
        firstName: "سارا",
        lastName: "رضایی",
        phone: "09123334455",
        password: "UserPass#9876",
        confirmPassword: "UserPass#9876",
      },
    });
    assert.equal(regUser.status, 201, `register failed: ${JSON.stringify(regUser.json)}`);
    const userToken = regUser.json.token;
    const userId = regUser.json.userId;
    assert.equal(regUser.json.hasPin, false);
    assert.equal(regUser.json.pinEnabled, false);
    assert.equal(regUser.json.personalPinHash, undefined);

    // 4. User without PIN has full normal login & profile access
    const meRes = await reqJson(ctx.baseUrl, "GET", "/api/portal/profile/me", { token: userToken });
    assert.equal(meRes.status, 200);
    const pinStatusInit = await reqJson(ctx.baseUrl, "GET", "/api/users/me/pin", { token: userToken });
    assert.equal(pinStatusInit.status, 200);
    assert.equal(pinStatusInit.json.hasPin, false);
    assert.equal(pinStatusInit.json.viewSupported, false);
    assert.equal(pinStatusInit.json.personalPinHash, undefined);

    // 5. Reject weak / invalid PINs
    const badShort = await reqJson(ctx.baseUrl, "PUT", "/api/users/me/pin", { token: userToken, body: { pin: "12" } });
    assert.equal(badShort.status, 400);
    const badRepeat = await reqJson(ctx.baseUrl, "PUT", "/api/users/me/pin", { token: userToken, body: { pin: "1111" } });
    assert.equal(badRepeat.status, 400);
    const badSeq = await reqJson(ctx.baseUrl, "PUT", "/api/users/me/pin", { token: userToken, body: { pin: "1234" } });
    assert.equal(badSeq.status, 400);

    // 6. Set valid Personal PIN (Persian digits accepted & normalized)
    const setPinRes = await reqJson(ctx.baseUrl, "PUT", "/api/users/me/pin", { token: userToken, body: { pin: "۴۸۲۹" } });
    assert.equal(setPinRes.status, 200, JSON.stringify(setPinRes.json));
    assert.equal(setPinRes.json.hasPin, true);
    assert.equal(setPinRes.json.pinEnabled, true);
    assert.ok(setPinRes.json.pinUpdatedAt);
    assert.equal(setPinRes.json.personalPinHash, undefined);

    // 7. Verify storage contains ONLY salted bcrypt hash (NO plaintext PIN!)
    const rawStore = fs.readFileSync(ctx.storePath, "utf8");
    const parsedStore = JSON.parse(rawStore);
    const storedUser = parsedStore.users["09123334455"];
    assert.ok(storedUser.personalPinHash.startsWith("$2"), "PIN must be stored as bcrypt hash");
    assert.ok(!JSON.stringify(storedUser).includes("4829"), "Plaintext PIN must NEVER be stored");
    assert.ok(!JSON.stringify(parsedStore.auditLogs).includes("4829"), "Plaintext PIN must NEVER appear in audit logs");

    // 8. Verify correct & wrong PIN
    const okVerify = await reqJson(ctx.baseUrl, "POST", "/api/users/me/pin/verify", { token: userToken, body: { pin: "4829" } });
    assert.equal(okVerify.status, 200);
    assert.equal(okVerify.json.verified, true);
    assert.equal(okVerify.json.pin, undefined);

    const badVerify = await reqJson(ctx.baseUrl, "POST", "/api/users/me/pin/verify", { token: userToken, body: { pin: "9998" } });
    assert.equal(badVerify.status, 400);
    assert.equal(badVerify.json.attemptsRemaining, 4);

    // 9. Changing PIN requires currentPin or currentPassword
    const changeNoCred = await reqJson(ctx.baseUrl, "PUT", "/api/users/me/pin", { token: userToken, body: { pin: "7391" } });
    assert.equal(changeNoCred.status, 400);
    const changeWithPin = await reqJson(ctx.baseUrl, "PUT", "/api/users/me/pin", {
      token: userToken,
      body: { currentPin: "4829", pin: "7391" },
    });
    assert.equal(changeWithPin.status, 200);
    const verifyNew = await reqJson(ctx.baseUrl, "POST", "/api/users/me/pin/verify", { token: userToken, body: { pin: "7391" } });
    assert.equal(verifyNew.status, 200);

    // 10. Lockout after 5 failed PIN attempts does NOT lock out normal password login!
    for (let i = 0; i < 4; i++) {
      const r = await reqJson(ctx.baseUrl, "POST", "/api/users/me/pin/verify", { token: userToken, body: { pin: "5511" }, ip: "10.0.0.2" });
      assert.equal(r.status, 400);
    }
    const lockHit = await reqJson(ctx.baseUrl, "POST", "/api/users/me/pin/verify", { token: userToken, body: { pin: "5511" }, ip: "10.0.0.2" });
    assert.equal(lockHit.status, 429);
    assert.equal(lockHit.json.error, "PIN_LOCKED");

    const normalLogin = await reqJson(ctx.baseUrl, "POST", "/api/auth/login", {
      body: { phone: "09123334455", password: "UserPass#9876" },
    });
    assert.equal(normalLogin.status, 200, "Normal password login must remain active even when PIN is locked");

    // 11. Disable PIN with account password even while PIN is locked
    const disableRes = await reqJson(ctx.baseUrl, "POST", "/api/users/me/pin/disable", {
      token: userToken,
      body: { currentPassword: "UserPass#9876" },
    });
    assert.equal(disableRes.status, 200);
    assert.equal(disableRes.json.pinEnabled, false);

    // 12. Admin auth & RBAC for PIN management
    const ownerLogin = await reqJson(ctx.baseUrl, "POST", "/api/admin/login", {
      body: { username: "owner", password: "TestOwnerPassword#123!" },
    });
    assert.equal(ownerLogin.status, 200, `owner login failed: ${JSON.stringify(ownerLogin.json)}`);
    let ownerToken = ownerLogin.json.token;
    if (ownerLogin.json.mustChangePassword) {
      const rot = await reqJson(ctx.baseUrl, "POST", "/api/admin/change-password", {
        token: ownerToken,
        body: { newPassword: "TestOwnerPassword#Rotated456!", confirmPassword: "TestOwnerPassword#Rotated456!" },
      });
      assert.equal(rot.status, 200, `owner pwd rotation: ${JSON.stringify(rot.json)}`);
      ownerToken = rot.json.token;
    }

    // Regular user CANNOT call admin PIN endpoints
    const userCallAdminPin = await reqJson(ctx.baseUrl, "PATCH", `/api/admin/users/${userId}/pin`, {
      token: userToken,
      body: { pin: "8642" },
    });
    assert.equal(userCallAdminPin.status, 403);

    // Create a limited Admin WITHOUT USERS or REQUESTS permission -> must get 403
    const createLimitedAdmin = await reqJson(ctx.baseUrl, "POST", "/api/admin/admins", {
      token: ownerToken,
      body: {
        username: "limited_editor",
        firstName: "ناظر",
        lastName: "محتوا",
        phone: "09127778899",
        password: "LimitedPass#1234",
        role: "Admin",
        permissions: ["PAGES"],
      },
    });
    assert.ok([200, 201].includes(createLimitedAdmin.status), `create admin: ${JSON.stringify(createLimitedAdmin.json)}`);
    const limitedLogin = await reqJson(ctx.baseUrl, "POST", "/api/admin/login", {
      body: { username: "limited_editor", password: "LimitedPass#1234" },
    });
    assert.equal(limitedLogin.status, 200);
    let limitedToken = limitedLogin.json.token;
    if (limitedLogin.json.mustChangePassword) {
      const chg = await reqJson(ctx.baseUrl, "POST", "/api/admin/change-password", {
        token: limitedToken,
        body: { newPassword: "LimitedPass#New999", confirmPassword: "LimitedPass#New999" },
      });
      assert.equal(chg.status, 200, `limited pwd change: ${JSON.stringify(chg.json)}`);
      limitedToken = chg.json.token;
    }

    const limitedPinReset = await reqJson(ctx.baseUrl, "PATCH", `/api/admin/users/${userId}/pin`, {
      token: limitedToken,
      body: { pin: "8642" },
    });
    assert.equal(limitedPinReset.status, 403, "Admin without USERS permission must be denied");

    // Owner resets user's PIN -> returned ONCE, never retrievable via GET
    const ownerReset = await reqJson(ctx.baseUrl, "PATCH", `/api/admin/users/${userId}/pin`, {
      token: ownerToken,
      body: { pin: "8642" },
    });
    assert.equal(ownerReset.status, 200);
    assert.equal(ownerReset.json.assignedPinOnce, "8642");
    assert.equal(ownerReset.json.personalPinHash, undefined);

    const ownerGetPin = await reqJson(ctx.baseUrl, "GET", `/api/admin/users/${userId}/pin`, {
      token: ownerToken,
    });
    assert.equal(ownerGetPin.status, 200);
    assert.equal(ownerGetPin.json.hasPin, true);
    assert.equal(ownerGetPin.json.assignedPinOnce, undefined);
    assert.equal(ownerGetPin.json.pin, undefined);
    assert.equal(ownerGetPin.json.personalPinHash, undefined);

    // Owner disables user's PIN
    const ownerDisable = await reqJson(ctx.baseUrl, "DELETE", `/api/admin/users/${userId}/pin`, {
      token: ownerToken,
    });
    assert.equal(ownerDisable.status, 200);
    assert.equal(ownerDisable.json.pinEnabled, false);

    // Verify audit logs recorded admin PIN actions WITHOUT plaintext PIN
    const auditRes = await reqJson(ctx.baseUrl, "GET", "/api/admin/audit-logs?limit=50", { token: ownerToken });
    assert.equal(auditRes.status, 200);
    const auditActions = (auditRes.json.logs || []).map((l) => l.action);
    assert.ok(auditActions.includes("ADMIN_USER_PIN_SET") || auditActions.includes("ADMIN_USER_PIN_RESET"));
    assert.ok(auditActions.includes("ADMIN_USER_PIN_DISABLE"));
    assert.ok(!JSON.stringify(auditRes.json.logs).includes("8642"));

    // 13. No-Winner Contest Guest Application (no login, no PIN, no BTMO gate, 3 fields ONLY)
    const nwBad = await reqJson(ctx.baseUrl, "POST", "/api/portal/no-winner/register", {
      body: { firstName: "مهدی", lastName: "", phone: "09123334455" },
    });
    assert.equal(nwBad.status, 400);

    // Even using the same phone as an existing registered user, it must NOT auto-link!
    const nwOk = await reqJson(ctx.baseUrl, "POST", "/api/portal/no-winner/register", {
      body: {
        firstName: "مهدی",
        lastName: "احمدی",
        phone: "۰۹۱۲۳۳۳۴۴۵۵",
        city: "باید حذف شود",
        description: "باید حذف شود",
      },
      ip: "10.0.1.1",
    });
    assert.equal(nwOk.status, 201, `No-Winner guest register failed: ${JSON.stringify(nwOk.json)}`);
    assert.equal(nwOk.json.isGuest, true);
    assert.equal(nwOk.json.linkedUserId, "");
    assert.equal(nwOk.json.firstName, "مهدی");
    assert.equal(nwOk.json.lastName, "احمدی");
    assert.equal(nwOk.json.phone, "09123334455");
    assert.equal(nwOk.json.city, "");
    assert.equal(nwOk.json.description, "");
    assert.ok(nwOk.json.trackingCode.startsWith("MOK-"));

    // Registered user's my-requests must NOT include the unlinked guest No-Winner request
    const myReqs = await reqJson(ctx.baseUrl, "GET", "/api/portal/my-requests", { token: userToken });
    assert.equal(myReqs.status, 200);
    assert.equal((myReqs.json.requests || []).some((r) => r.trackingCode === nwOk.json.trackingCode), false);

    // Admin sees No-Winner guest request in review queue
    const adminReqs = await reqJson(ctx.baseUrl, "GET", "/api/portal/requests", { token: ownerToken });
    assert.equal(adminReqs.status, 200);
    assert.equal((adminReqs.json.requests || []).some((r) => r.trackingCode === nwOk.json.trackingCode), true);

    // No-Winner rate limiting blocks repeated submissions from same phone (> 3 in 15 min)
    for (let i = 0; i < 2; i++) {
      await reqJson(ctx.baseUrl, "POST", "/api/portal/no-winner/register", {
        body: { firstName: "مهدی", lastName: `احمدی${i}`, phone: "09123334455" },
        ip: `10.0.2.${i + 1}`,
      });
    }
    const nwRateBlocked = await reqJson(ctx.baseUrl, "POST", "/api/portal/no-winner/register", {
      body: { firstName: "مهدی", lastName: "چهارم", phone: "09123334455" },
      ip: "10.0.2.9",
    });
    assert.equal(nwRateBlocked.status, 429, "Repeated No-Winner guest submissions on same phone should be rate limited");

    // Other guest request still works without login & stays isolated
    const otherGuest = await reqJson(ctx.baseUrl, "POST", "/api/portal/requests", {
      body: {
        firstName: "نگار",
        lastName: "صادقی",
        phone: "09123334455",
        requestType: "CONTACT",
        targetTitle: "تماس عمومی",
        description: "درخواست مشاوره هنری",
      },
      ip: "10.0.3.1",
    });
    assert.equal(otherGuest.status, 201, JSON.stringify(otherGuest.json));
    assert.equal(otherGuest.json.isGuest, true);
    assert.equal(otherGuest.json.linkedUserId, "");

    // PANJEREH performer application remains strictly gated (NOT weakened!)
    const panjGuest = await reqJson(ctx.baseUrl, "POST", "/api/portal/requests", {
      body: {
        firstName: "مهمان",
        lastName: "آزمایشی",
        phone: "09120009988",
        requestType: "PANJEREH",
        participantRole: "PERFORMER",
      },
    });
    assert.equal(panjGuest.status, 401, "PANJEREH performer request must remain gated for guests");

    // 14. Tracking by code returns ONLY minimal non-private summary
    const trackRes = await reqJson(ctx.baseUrl, "POST", "/api/portal/requests/track", {
      body: { trackingCode: nwOk.json.trackingCode, phone: "09123334455" },
      ip: "10.0.1.2",
    });
    assert.equal(trackRes.status, 200);
    assert.equal(trackRes.json.status, "NEW");
    assert.equal(trackRes.json.firstName, undefined);
    assert.equal(trackRes.json.description, undefined);
    assert.equal(trackRes.json.attachments, undefined);

    // 15. Private request attachment access control (limited admin without REQUESTS denied, another user denied)
    const userReq = await reqJson(ctx.baseUrl, "POST", "/api/portal/requests", {
      token: userToken,
      body: {
        requestType: "CONTACT",
        targetTitle: "درخواست خصوصی",
        description: "پیام خصوصی کاربر",
        attachments: [{ mediaId: "med_test_1", name: "sample.pdf", url: "https://example.com/sample.pdf", mimeType: "application/pdf" }],
      },
    });
    assert.equal(userReq.status, 201);
    const reqId = userReq.json.id;

    // Register a second user to verify cross-user isolation
    const secondUser = await reqJson(ctx.baseUrl, "POST", "/api/auth/register", {
      body: {
        firstName: "علی",
        lastName: "کریمی",
        phone: "09124445566",
        password: "OtherUser#1234",
        confirmPassword: "OtherUser#1234",
      },
    });
    assert.equal(secondUser.status, 201);

    const ownerAtt = await reqJson(ctx.baseUrl, "GET", `/api/portal/requests/${reqId}/attachments/med_test_1`, { token: ownerToken });
    assert.equal(ownerAtt.status, 200);
    const userAtt = await reqJson(ctx.baseUrl, "GET", `/api/portal/requests/${reqId}/attachments/med_test_1`, { token: userToken });
    assert.equal(userAtt.status, 200);
    const otherUserAtt = await reqJson(ctx.baseUrl, "GET", `/api/portal/requests/${reqId}/attachments/med_test_1`, { token: secondUser.json.token });
    assert.equal(otherUserAtt.status, 403, "Another registered user must be denied private attachment access");
    const limitedAtt = await reqJson(ctx.baseUrl, "GET", `/api/portal/requests/${reqId}/attachments/med_test_1`, { token: limitedToken });
    assert.equal(limitedAtt.status, 403, "Admin without REQUESTS permission must be denied attachment access");
    const unauthAtt = await reqJson(ctx.baseUrl, "GET", `/api/portal/requests/${reqId}/attachments/med_test_1`);
    assert.equal(unauthAtt.status, 401);

    // 16. Ensure /api/admin/users does NOT leak personalPinHash
    const listUsersRes = await reqJson(ctx.baseUrl, "GET", "/api/admin/users", { token: ownerToken });
    assert.equal(listUsersRes.status, 200);
    assert.ok(!JSON.stringify(listUsersRes.json).includes("personalPinHash"));
  } finally {
    await ctx.close();
  }
});
