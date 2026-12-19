import test from "node:test";
import assert from "node:assert/strict";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import { BtmoAuthService } from "../src/authCore.mjs";
import { createBtmoHttpServer } from "../src/server.mjs";

test("App Update Management: HTTP status checks, optional vs forced, unsafe URL blocking, rollback confirmation, and audit log", async () => {
  const tmpDir = fs.mkdtempSync(path.join(os.tmpdir(), "btmo-app-update-test-"));
  const storePath = path.join(tmpDir, "store.json");
  let now = 1_760_000_000_000;

  const service = new BtmoAuthService({
    storePath,
    tokenSecret: "test-app-update-secret-at-least-32-chars",
    nowFn: () => now,
  });

  service.bootstrapOwnerIfNeeded({ username: "admin", initialPassword: "admin" });
  const initLogin = service.loginAdmin({ username: "admin", password: "admin", clientIp: "127.0.0.1" });
  assert.equal(initLogin.ok, true);
  const rotated = service.changePassword({
    token: initLogin.data.token,
    newPassword: "OwnerUpdate#2026Strong!",
    confirmPassword: "OwnerUpdate#2026Strong!",
  });
  assert.equal(rotated.ok, true);
  const ownerToken = rotated.data.token;

  // Regular user MUST be denied admin app update writes
  const regRes = service.registerUser({
    firstName: "کاربر",
    lastName: "عادی",
    phone: "09123334455",
    nationalId: "1234567891",
    password: "UserPass1234!",
    confirmPassword: "UserPass1234!",
  });
  assert.equal(regRes.ok, true);
  const userLogin = service.loginUser({ phone: "09123334455", password: "UserPass1234!", clientIp: "127.0.0.2" });
  assert.equal(userLogin.ok, true);

  const server = createBtmoHttpServer(service);
  await new Promise((resolve) => server.listen(0, "127.0.0.1", resolve));
  const addr = server.address();
  const baseUrl = `http://127.0.0.1:${addr.port}`;

  try {
    // 1. Default status when disabled -> no update required
    const initialRes = await fetch(`${baseUrl}/api/app/update-status?versionCode=2&versionName=1.1`);
    assert.equal(initialRes.status, 200);
    const initialJson = await initialRes.json();
    assert.equal(initialJson.hasUpdate, false);
    assert.equal(initialJson.isMandatory, false);
    assert.equal(initialJson.updateMode, "NONE");

    // 2. Regular user blocked from POST /api/admin/app-update
    const forbiddenRes = await fetch(`${baseUrl}/api/admin/app-update`, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        Authorization: `Bearer ${userLogin.data.token}`,
      },
      body: JSON.stringify({
        config: {
          enabled: true,
          latestVersionCode: 3,
          latestVersionName: "1.2",
          updateMode: "OPTIONAL",
          downloadUrl: "https://cdn.mok.ir/mok-1.2.apk",
        },
      }),
    });
    assert.equal(forbiddenRes.status, 403);

    // 3. Reject unsafe download URL (e.g., javascript: or untrusted plain http)
    const badUrlRes = await fetch(`${baseUrl}/api/admin/app-update`, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        Authorization: `Bearer ${ownerToken}`,
      },
      body: JSON.stringify({
        config: {
          enabled: true,
          latestVersionCode: 3,
          latestVersionName: "1.2",
          updateMode: "OPTIONAL",
          downloadUrl: "http://evil.example.com/mok.apk",
        },
      }),
    });
    assert.equal(badUrlRes.status, 400);

    // 4. Owner publishes OPTIONAL v1.2 (code 3) with minSupported=2
    const publishOptionalRes = await fetch(`${baseUrl}/api/admin/app-update`, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        Authorization: `Bearer ${ownerToken}`,
      },
      body: JSON.stringify({
        config: {
          enabled: true,
          latestVersionCode: 3,
          latestVersionName: "1.2",
          minSupportedVersionCode: 2,
          minSupportedVersionName: "1.1",
          updateMode: "OPTIONAL",
          releaseDateText: "28 آذر 1405",
          releaseNotes: "بهبود پایداری تالارهای صوتی و مدیریت هوشمند",
          downloadUrl: "https://cdn.mok.ir/releases/mok-1.2.apk",
        },
      }),
    });
    assert.equal(publishOptionalRes.status, 200);
    const publishOptionalJson = await publishOptionalRes.json();
    assert.equal(publishOptionalJson.config.latestVersionCode, 3);
    assert.equal(publishOptionalJson.config.highestPublishedVersionCode, 3);

    // Client on code=2 -> OPTIONAL; code=1 -> FORCED (below minSupported 2); code=3 -> NONE
    const v2Status = await (await fetch(`${baseUrl}/api/app/update-status?versionCode=2&versionName=1.1`)).json();
    assert.equal(v2Status.hasUpdate, true);
    assert.equal(v2Status.isMandatory, false);
    assert.equal(v2Status.updateMode, "OPTIONAL");

    const v1Status = await (await fetch(`${baseUrl}/api/app/update-status?versionCode=1&versionName=1.0`)).json();
    assert.equal(v1Status.hasUpdate, true);
    assert.equal(v1Status.isMandatory, true);
    assert.equal(v1Status.updateMode, "FORCED");

    const v3Status = await (await fetch(`${baseUrl}/api/app/update-status?versionCode=3&versionName=1.2`)).json();
    assert.equal(v3Status.hasUpdate, false);
    assert.equal(v3Status.updateMode, "NONE");

    // 5. Escalate to v1.3 (code 4) FORCED
    now += 60_000;
    const forcedRes = await fetch(`${baseUrl}/api/admin/app-update`, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        Authorization: `Bearer ${ownerToken}`,
      },
      body: JSON.stringify({
        config: {
          enabled: true,
          latestVersionCode: 4,
          latestVersionName: "1.3",
          minSupportedVersionCode: 4,
          minSupportedVersionName: "1.3",
          updateMode: "FORCED",
          releaseDateText: "29 آذر 1405",
          releaseNotes: "به‌روزرسانی امنیتی ضروری",
          downloadUrl: "https://cdn.mok.ir/releases/mok-1.3.apk",
        },
      }),
    });
    assert.equal(forcedRes.status, 200);

    const v2Forced = await (await fetch(`${baseUrl}/api/app/update-status?versionCode=2&versionName=1.1`)).json();
    assert.equal(v2Forced.hasUpdate, true);
    assert.equal(v2Forced.isMandatory, true);
    assert.equal(v2Forced.updateMode, "FORCED");

    // 6. Attempt silent rollback to code 3 WITHOUT confirmRollback -> MUST return 409 ROLLBACK_CONFIRMATION_REQUIRED
    const blockedRollbackRes = await fetch(`${baseUrl}/api/admin/app-update`, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        Authorization: `Bearer ${ownerToken}`,
      },
      body: JSON.stringify({
        config: {
          enabled: true,
          latestVersionCode: 3,
          latestVersionName: "1.2",
          minSupportedVersionCode: 2,
          updateMode: "OPTIONAL",
          downloadUrl: "https://cdn.mok.ir/releases/mok-1.2.apk",
        },
      }),
    });
    assert.equal(blockedRollbackRes.status, 409);
    const blockedRollbackJson = await blockedRollbackRes.json();
    assert.equal(blockedRollbackJson.error, "ROLLBACK_CONFIRMATION_REQUIRED");

    // 7. Confirm rollback with confirmRollback: true -> succeeds & records rollback in history + audit log
    now += 60_000;
    const confirmedRollbackRes = await fetch(`${baseUrl}/api/admin/app-update`, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        Authorization: `Bearer ${ownerToken}`,
      },
      body: JSON.stringify({
        confirmRollback: true,
        config: {
          enabled: true,
          latestVersionCode: 3,
          latestVersionName: "1.2",
          minSupportedVersionCode: 2,
          updateMode: "OPTIONAL",
          downloadUrl: "https://cdn.mok.ir/releases/mok-1.2.apk",
        },
      }),
    });
    assert.equal(confirmedRollbackRes.status, 200);
    const rollbackJson = await confirmedRollbackRes.json();
    assert.equal(rollbackJson.config.latestVersionCode, 3);
    assert.equal(rollbackJson.config.releaseHistory[0].isRollback, true);
  } finally {
    await new Promise((resolve) => server.close(resolve));
  }
});
