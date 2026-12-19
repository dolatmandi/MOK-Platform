import test from "node:test";
import assert from "node:assert/strict";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import { BtmoAuthService } from "../src/authCore.mjs";
import { createBtmoHttpServer } from "../src/server.mjs";
import { DEFAULT_UPDATE_MAIN_MESSAGE } from "../src/appUpdateCenterModule.mjs";

test("MOK Update Center: RBAC, draft/publish/start separation, scheduling, pause/cancel/rollback, media validation, and real telemetry", async () => {
  const tmpDir = fs.mkdtempSync(path.join(os.tmpdir(), "mok-update-center-test-"));
  const storePath = path.join(tmpDir, "store.json");
  let now = 1_760_000_000_000;

  const service = new BtmoAuthService({
    storePath,
    tokenSecret: "test-mok-update-center-secret-32-chars!!",
    nowFn: () => now,
  });

  service.bootstrapOwnerIfNeeded({ username: "admin", initialPassword: "admin" });
  const initLogin = service.loginAdmin({ username: "admin", password: "admin", clientIp: "127.0.0.1" });
  const rotated = service.changePassword({
    token: initLogin.data.token,
    newPassword: "OwnerCenter#2026Strong!",
    confirmPassword: "OwnerCenter#2026Strong!",
  });
  assert.equal(rotated.ok, true);
  const ownerToken = rotated.data.token;

  // Regular user must get 403
  service.registerUser({
    firstName: "کاربر",
    lastName: "عادی",
    phone: "09120001122",
    password: "UserPass1234!",
    confirmPassword: "UserPass1234!",
  });
  const userLogin = service.loginUser({ phone: "09120001122", password: "UserPass1234!", clientIp: "127.0.0.2" });
  assert.equal(userLogin.ok, true);

  // Create limited admin without APP_UPDATES/PAGES -> 403
  const limitedAdmin = service.createAdmin({
    token: ownerToken,
    username: "media_only_admin",
    displayName: "ادمین رسانه",
    phone: "09120003344",
    role: "Editor",
    permissions: ["MEDIA"],
    initialPassword: "MediaAdmin#2026Strong!",
  });
  assert.equal(limitedAdmin.ok, true);
  const limitedLogin = service.loginAdmin({
    username: "media_only_admin",
    password: "MediaAdmin#2026Strong!",
    clientIp: "127.0.0.3",
  });
  const limitedRotated = service.changePassword({
    token: limitedLogin.data.token,
    newPassword: "MediaAdmin#2026Updated!",
    confirmPassword: "MediaAdmin#2026Updated!",
  });
  const limitedToken = limitedRotated.data.token;

  const server = createBtmoHttpServer(service);
  await new Promise((resolve) => server.listen(0, "127.0.0.1", resolve));
  const baseUrl = `http://127.0.0.1:${server.address().port}`;

  try {
    // 1. RBAC blocks regular user & unrelated editor
    const userRes = await fetch(`${baseUrl}/api/admin/app-update/center`, {
      headers: { Authorization: `Bearer ${userLogin.data.token}` },
    });
    assert.equal(userRes.status, 403);

    const limitedRes = await fetch(`${baseUrl}/api/admin/app-update/center`, {
      headers: { Authorization: `Bearer ${limitedToken}` },
    });
    assert.equal(limitedRes.status, 403);

    // 2. Owner gets clean initial center state with exact default copy and zero telemetry
    const initCenterRes = await fetch(`${baseUrl}/api/admin/app-update/center`, {
      headers: { Authorization: `Bearer ${ownerToken}` },
    });
    assert.equal(initCenterRes.status, 200);
    const initCenter = await initCenterRes.json();
    assert.equal(initCenter.defaultMainMessage, DEFAULT_UPDATE_MAIN_MESSAGE);
    assert.equal(initCenter.lifecycleState, "IDLE");
    assert.equal(initCenter.telemetry.notifiedCount, 0);
    assert.equal(initCenter.telemetry.installSuccessCount, 0);

    // 3. Reject unsafe media URL & unsupported MIME format
    const badMediaRes = await fetch(`${baseUrl}/api/admin/app-update/draft`, {
      method: "POST",
      headers: { "Content-Type": "application/json", Authorization: `Bearer ${ownerToken}` },
      body: JSON.stringify({
        draft: {
          latestVersionCode: 5,
          latestVersionName: "1.4",
          video: { sourceType: "UPLOADED_URL", url: "javascript:alert(1)", mimeType: "video/mp4" },
        },
      }),
    });
    assert.equal(badMediaRes.status, 400);

    // 4. Saving draft does NOT activate update for real users
    const draftRes = await fetch(`${baseUrl}/api/admin/app-update/draft`, {
      method: "POST",
      headers: { "Content-Type": "application/json", Authorization: `Bearer ${ownerToken}` },
      body: JSON.stringify({
        draft: {
          latestVersionCode: 4,
          latestVersionName: "1.3",
          minSupportedVersionCode: 4,
          updateMode: "FORCED",
          downloadUrl: "https://mok.example/downloads/mok-1.3.apk",
          releaseNotes: "بهبود تایپوگرافی و مرکز به‌روزرسانی",
          video: { sourceType: "BUILTIN_PIANO", scrimOpacity: 0.62, displayModeMobile: "COVER", displayModeDesktop: "CONTAIN" },
          audio: { enabled: true, defaultVolume: 0.4 },
          copy: { title: "MOK", mainMessage: DEFAULT_UPDATE_MAIN_MESSAGE },
        },
      }),
    });
    assert.equal(draftRes.status, 200);
    const statusAfterDraft = await (await fetch(`${baseUrl}/api/app/update-status?versionCode=3&versionName=1.2`)).json();
    assert.equal(statusAfterDraft.hasUpdate, false);

    // 5. Publishing config updates screen metadata WITHOUT starting rollout
    const pubRes = await fetch(`${baseUrl}/api/admin/app-update/publish`, {
      method: "POST",
      headers: { "Content-Type": "application/json", Authorization: `Bearer ${ownerToken}` },
      body: JSON.stringify({}),
    });
    assert.equal(pubRes.status, 200);
    const pubJson = await pubRes.json();
    assert.equal(pubJson.lifecycleState, "READY");
    const statusAfterPub = await (await fetch(`${baseUrl}/api/app/update-status?versionCode=3&versionName=1.2`)).json();
    assert.equal(statusAfterPub.hasUpdate, false);

    // 6. Starting without confirmStart returns 409
    const noConfirmStart = await fetch(`${baseUrl}/api/admin/app-update/start`, {
      method: "POST",
      headers: { "Content-Type": "application/json", Authorization: `Bearer ${ownerToken}` },
      body: JSON.stringify({ confirmStart: false }),
    });
    assert.equal(noConfirmStart.status, 409);

    // 7. Scheduled release stays inactive before target server clock, activates after
    const scheduledTime = now + 10 * 60 * 1000;
    const schedRes = await fetch(`${baseUrl}/api/admin/app-update/start`, {
      method: "POST",
      headers: { "Content-Type": "application/json", Authorization: `Bearer ${ownerToken}` },
      body: JSON.stringify({ confirmStart: true, scheduleMode: "SCHEDULED", scheduledAtEpochMs: scheduledTime }),
    });
    assert.equal(schedRes.status, 200);
    const schedJson = await schedRes.json();
    assert.equal(schedJson.lifecycleState, "SCHEDULED");

    const beforeClock = await (await fetch(`${baseUrl}/api/app/update-status?versionCode=3&versionName=1.2`)).json();
    assert.equal(beforeClock.hasUpdate, false);

    // Advance server clock past schedule
    now = scheduledTime + 1000;
    const afterClock = await (await fetch(`${baseUrl}/api/app/update-status?versionCode=3&versionName=1.2`)).json();
    assert.equal(afterClock.hasUpdate, true);
    assert.equal(afterClock.isMandatory, true);
    assert.equal(afterClock.lifecycleState, "ACTIVE");
    assert.equal(afterClock.presentation.copy.mainMessage, DEFAULT_UPDATE_MAIN_MESSAGE);

    // 8. Pause stops rollout for new checks
    const pauseRes = await fetch(`${baseUrl}/api/admin/app-update/pause`, {
      method: "POST",
      headers: { Authorization: `Bearer ${ownerToken}` },
    });
    assert.equal(pauseRes.status, 200);
    assert.equal((await pauseRes.json()).lifecycleState, "PAUSED");
    const statusWhilePaused = await (await fetch(`${baseUrl}/api/app/update-status?versionCode=3&versionName=1.2`)).json();
    assert.equal(statusWhilePaused.hasUpdate, false);

    // 9. Real telemetry deduplicates by deviceId
    for (const evt of ["NOTIFIED", "NOTIFIED", "DOWNLOAD_STARTED", "DOWNLOAD_COMPLETED", "INSTALL_SUCCESS"]) {
      const tRes = await fetch(`${baseUrl}/api/app/update-telemetry`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          eventType: evt,
          deviceId: "device-alpha-001",
          versionCode: 4,
          versionName: "1.3",
          installedVersionCode: 3,
          installedVersionName: "1.2",
        }),
      });
      assert.equal(tRes.status, 200);
    }
    const centerAfterTelemetry = await (await fetch(`${baseUrl}/api/admin/app-update/center`, {
      headers: { Authorization: `Bearer ${ownerToken}` },
    })).json();
    assert.equal(centerAfterTelemetry.telemetry.notifiedCount, 1);
    assert.equal(centerAfterTelemetry.telemetry.downloadStartedCount, 1);
    assert.equal(centerAfterTelemetry.telemetry.downloadCompletedCount, 1);
    assert.equal(centerAfterTelemetry.telemetry.installSuccessCount, 1);
    assert.equal(centerAfterTelemetry.telemetry.activeVersionBreakdown[0].versionLabel, "1.2");
    assert.equal(centerAfterTelemetry.telemetry.activeVersionBreakdown[0].count, 1);

    // 10. Cancel / restore normal state
    const cancelRes = await fetch(`${baseUrl}/api/admin/app-update/cancel`, {
      method: "POST",
      headers: { "Content-Type": "application/json", Authorization: `Bearer ${ownerToken}` },
      body: JSON.stringify({ restoreNormal: true }),
    });
    assert.equal(cancelRes.status, 200);
    assert.equal((await cancelRes.json()).lifecycleState, "IDLE");

    // 11. Rollback requires explicit confirmation
    const rbNoConfirm = await fetch(`${baseUrl}/api/admin/app-update/rollback`, {
      method: "POST",
      headers: { "Content-Type": "application/json", Authorization: `Bearer ${ownerToken}` },
      body: JSON.stringify({ versionCode: 4, versionName: "1.3", confirmRollback: false }),
    });
    assert.equal(rbNoConfirm.status, 409);
  } finally {
    await new Promise((resolve) => server.close(resolve));
    fs.rmSync(tmpDir, { recursive: true, force: true });
  }
});
