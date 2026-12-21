import test from "node:test";
import assert from "node:assert/strict";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";

import { BtmoAuthService } from "../src/authCore.mjs";
import { createBtmoHttpServer } from "../src/server.mjs";

async function startEphemeralServer() {
  const tmpDir = fs.mkdtempSync(path.join(os.tmpdir(), "mok-account-test-"));
  const storePath = path.join(tmpDir, "store.json");
  const service = new BtmoAuthService({
    storePath,
    tokenSecret: "test-secret-key-for-account-profile-tests-1234567890",
  });
  service.bootstrapOwnerIfNeeded({
    username: "owner_test",
    initialPassword: "OwnerTest!Password123",
  });
  const server = createBtmoHttpServer(service, "test-ephemeral");
  await new Promise((resolve) => server.listen(0, "127.0.0.1", resolve));
  const address = server.address();
  const baseUrl = `http://127.0.0.1:${address.port}`;
  return {
    baseUrl,
    service,
    async close() {
      await new Promise((resolve) => server.close(resolve));
      fs.rmSync(tmpDir, { recursive: true, force: true });
    },
  };
}

async function reqJson(baseUrl, method, route, { token = "", body = undefined } = {}) {
  const headers = { Accept: "application/json" };
  if (token) headers.Authorization = `Bearer ${token}`;
  if (body !== undefined) headers["Content-Type"] = "application/json";
  const res = await fetch(`${baseUrl}${route}`, {
    method,
    headers,
    body: body !== undefined ? JSON.stringify(body) : undefined,
  });
  const text = await res.text();
  let json = {};
  try {
    json = JSON.parse(text);
  } catch {
    json = { raw: text };
  }
  return { status: res.status, json };
}

test("account, profile, and my-requests endpoints work end-to-end over real HTTP", async () => {
  const env = await startEphemeralServer();
  try {
    // 1. Health endpoint
    const health = await reqJson(env.baseUrl, "GET", "/health");
    assert.equal(health.status, 200);
    assert.equal(health.json.ok, true);

    // 2. Unauthenticated guards return 401 (never 404)
    for (const route of [
      "/api/auth/session",
      "/api/portal/profile/me",
      "/api/users/me/profile-photos",
      "/api/portal/my-requests",
      "/api/portal/btmo/membership-status",
      "/api/portal/events/performer-applications/my",
    ]) {
      const r = await reqJson(env.baseUrl, "GET", route);
      assert.equal(r.status, 401, `Expected 401 for unauthenticated ${route}, got ${r.status}`);
    }

    // 3. Unknown route returns 404 with Persian message
    const unknown = await reqJson(env.baseUrl, "GET", "/api/definitely-missing-route");
    assert.equal(unknown.status, 404);
    assert.equal(unknown.json.error, "NOT_FOUND");
    assert.ok(unknown.json.message && unknown.json.message.length > 0);

    // 4. Register user A and user B
    const regA = await reqJson(env.baseUrl, "POST", "/api/auth/register", {
      body: {
        firstName: "سارا",
        lastName: "تهرانی",
        phone: "09120001122",
        password: "UserA!Pass123",
        confirmPassword: "UserA!Pass123",
      },
    });
    assert.equal(regA.status, 201, `register A failed: ${JSON.stringify(regA.json)}`);
    const tokenA = regA.json.token;
    assert.ok(tokenA);

    const regB = await reqJson(env.baseUrl, "POST", "/api/auth/register", {
      body: {
        firstName: "علی",
        lastName: "رضایی",
        phone: "09120003344",
        password: "UserB!Pass123",
        confirmPassword: "UserB!Pass123",
      },
    });
    assert.equal(regB.status, 201, `register B failed: ${JSON.stringify(regB.json)}`);
    const tokenB = regB.json.token;
    assert.ok(tokenB);

    // 5. Session & profile endpoints
    const sessA = await reqJson(env.baseUrl, "GET", "/api/auth/session", { token: tokenA });
    assert.equal(sessA.status, 200);
    assert.equal(sessA.json.authenticated, true);

    const profileMeA = await reqJson(env.baseUrl, "GET", "/api/portal/profile/me", { token: tokenA });
    assert.equal(profileMeA.status, 200);
    assert.equal(profileMeA.json.firstName, "سارا");

    const patchProfileA = await reqJson(env.baseUrl, "PATCH", "/api/users/me/profile", {
      token: tokenA,
      body: { firstName: "سارا", lastName: "تهرانی", primaryInstrument: "پیانو" },
    });
    assert.equal(patchProfileA.status, 200);
    assert.equal(patchProfileA.json.primaryInstrument, "پیانو");

    const photosA = await reqJson(env.baseUrl, "GET", "/api/users/me/profile-photos", { token: tokenA });
    assert.equal(photosA.status, 200);
    assert.ok(Array.isArray(photosA.json.photos));

    // 6. BTMO gate & performer applications return 200 (never 404)
    const btmoStatus = await reqJson(env.baseUrl, "GET", "/api/portal/btmo/membership-status", { token: tokenA });
    assert.equal(btmoStatus.status, 200);

    const myPerformers = await reqJson(env.baseUrl, "GET", "/api/portal/events/performer-applications/my", { token: tokenA });
    assert.equal(myPerformers.status, 200);

    // 7. My Requests: initially empty
    const initialMine = await reqJson(env.baseUrl, "GET", "/api/portal/my-requests", { token: tokenA });
    assert.equal(initialMine.status, 200);
    assert.deepEqual(initialMine.json.requests, []);

    // 8. Submit request as user A, verify it appears in /api/portal/my-requests
    const submitRes = await reqJson(env.baseUrl, "POST", "/api/portal/requests", {
      token: tokenA,
      body: {
        userName: "سارا تهرانی",
        phone: "09120001122",
        requestType: "SUGGESTION",
        targetTitle: "پیشنهاد آزمون پروفایل",
        description: "توضیحات اولیه برای تست رگرسیون",
      },
    });
    assert.ok(submitRes.status === 200 || submitRes.status === 201, `submit failed: ${JSON.stringify(submitRes.json)}`);
    const createdId = submitRes.json.id;
    const trackingCode = submitRes.json.trackingCode;
    assert.ok(createdId);
    assert.ok(trackingCode);

    const mineAfter = await reqJson(env.baseUrl, "GET", "/api/portal/my-requests", { token: tokenA });
    assert.equal(mineAfter.status, 200);
    assert.equal(mineAfter.json.requests.length, 1);
    assert.equal(mineAfter.json.requests[0].id, createdId);
    assert.equal(mineAfter.json.requests[0].internalNote, undefined);

    // 9. User B cannot see or mutate User A's request
    const mineB = await reqJson(env.baseUrl, "GET", "/api/portal/my-requests", { token: tokenB });
    assert.equal(mineB.status, 200);
    assert.equal(mineB.json.requests.length, 0);

    const crossEdit = await reqJson(env.baseUrl, "PATCH", `/api/portal/my-requests/${encodeURIComponent(createdId)}`, {
      token: tokenB,
      body: { action: "UPDATE", description: "تلاش غیرمجاز" },
    });
    assert.equal(crossEdit.status, 403);

    // 10. User A can edit and cancel own request
    const editRes = await reqJson(env.baseUrl, "PATCH", `/api/portal/my-requests/${encodeURIComponent(createdId)}`, {
      token: tokenA,
      body: { action: "UPDATE", description: "توضیحات ویرایش‌شده" },
    });
    assert.equal(editRes.status, 200);
    assert.equal(editRes.json.description, "توضیحات ویرایش‌شده");

    const cancelRes = await reqJson(env.baseUrl, "PATCH", `/api/portal/my-requests/${encodeURIComponent(createdId)}`, {
      token: tokenA,
      body: { action: "CANCEL" },
    });
    assert.equal(cancelRes.status, 200);
    assert.equal(cancelRes.json.status, "CANCELLED");

    // 11. Track request by code + phone
    const trackOk = await reqJson(env.baseUrl, "POST", "/api/portal/requests/track", {
      body: { trackingCode, phone: "09120001122" },
    });
    assert.equal(trackOk.status, 200);
    assert.equal(trackOk.json.status, "CANCELLED");

    const trackMiss = await reqJson(env.baseUrl, "POST", "/api/portal/requests/track", {
      body: { trackingCode: "MOK-000000", phone: "09120001122" },
    });
    assert.equal(trackMiss.status, 404);
    assert.equal(trackMiss.json.error, "REQUEST_NOT_FOUND");
    assert.ok(trackMiss.json.message);

    // 12. Admin login + /api/portal/my-requests returns 200 empty (never 404)
    const adminLogin = await reqJson(env.baseUrl, "POST", "/api/admin/login", {
      body: { username: "owner_test", password: "OwnerTest!Password123" },
    });
    assert.equal(adminLogin.status, 200, `admin login failed: ${JSON.stringify(adminLogin.json)}`);
    const adminMine = await reqJson(env.baseUrl, "GET", "/api/portal/my-requests", { token: adminLogin.json.token });
    assert.equal(adminMine.status, 200);
    assert.deepEqual(adminMine.json.requests, []);
  } finally {
    await env.close();
  }
});
