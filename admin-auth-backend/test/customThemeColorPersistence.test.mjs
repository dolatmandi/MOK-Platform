import test from "node:test";
import assert from "node:assert/strict";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import { BtmoAuthService, sanitizeMokCardThemeConfig } from "../src/authCore.mjs";
import { createBtmoHttpServer } from "../src/server.mjs";

test("Custom Theme & Color Management: RBAC, 13-role sanitization, HTTP sync, explicit reset, and audit log", async () => {
  const tmpDir = fs.mkdtempSync(path.join(os.tmpdir(), "btmo-theme-test-"));
  const storePath = path.join(tmpDir, "store.json");
  let now = 1_750_000_000_000;

  const service = new BtmoAuthService({
    storePath,
    tokenSecret: "test-theme-secret-key-at-least-32-chars",
    nowFn: () => now,
  });

  // Bootstrap owner and rotate password
  service.bootstrapOwnerIfNeeded({ username: "admin", initialPassword: "admin" });
  const initLogin = service.loginAdmin({ username: "admin", password: "admin", clientIp: "127.0.0.1" });
  assert.equal(initLogin.ok, true);
  const rotated = service.changePassword({
    token: initLogin.data.token,
    newPassword: "OwnerStrong#2026Theme!",
    confirmPassword: "OwnerStrong#2026Theme!",
  });
  assert.equal(rotated.ok, true);
  const ownerToken = rotated.data.token;

  // Create regular user (MUST be denied)
  service.registerUser({
    firstName: "کاربر",
    lastName: "عادی",
    phone: "09121112233",
    nationalId: "1234567891",
    password: "UserPass1234!",
    confirmPassword: "UserPass1234!",
  });
  const userLogin = service.loginUser({ phone: "09121112233", password: "UserPass1234!", clientIp: "127.0.0.2" });
  assert.equal(userLogin.ok, true);
  const userToken = userLogin.data.token;

  const deniedUser = service.savePortalConfig({
    token: userToken,
    key: "mok_card_theme_config",
    value: { cardOverrides: { hero_banner: { hex: "#112233" } } },
  });
  assert.equal(deniedUser.ok, false);
  assert.equal(deniedUser.status, 403);

  // Create senior Admin WITHOUT PAGES permission -> allowed because Admin/Owner manage MOK theme
  const createdAdmin = service.createAdmin({
    token: ownerToken,
    username: "09183596901",
    password: "AdminTheme#2026Strong!",
    role: "Admin",
    permissions: ["EVENTS"],
  });
  assert.equal(createdAdmin.ok, true);
  const adminInit = service.loginAdmin({ username: "09183596901", password: "AdminTheme#2026Strong!", clientIp: "127.0.0.3" });
  assert.equal(adminInit.ok, true);
  // Before password rotation, Admin MUST be blocked
  const mustChangeBlocked = service.savePortalConfig({
    token: adminInit.data.token,
    key: "mok_card_theme_config",
    value: { cardOverrides: { chrome_top_bar: { hex: "#0F172A" } } },
  });
  assert.equal(mustChangeBlocked.ok, false);
  assert.equal(mustChangeBlocked.status, 403);

  const adminRotated = service.changePassword({
    token: adminInit.data.token,
    newPassword: "AdminRotated#2026Theme!",
    confirmPassword: "AdminRotated#2026Theme!",
  });
  const adminToken = adminRotated.data.token;

  // Save multi-role + gradient payload with 65 independent component overrides + invalid injection cleanup
  const richCardOverrides = {
    chrome_top_bar: {
      surfaceHex: "#0f172a",
      backgroundHex: "0F172A",
      titleHex: "#F8FAFC",
      subtitleHex: "#cbd5e1",
      textHex: "#F8FAFC",
      borderHex: "#D4AF37",
      iconHex: "#FDE047",
      buttonHex: "#1E40AF",
      buttonTextHex: "#FFFFFF",
      selectedHex: "#3B82F6",
      unselectedHex: "#94A3B8",
      pressedHex: "#1D4ED8",
      gradientColors: ["#0F172A", "#1E3A8A", "#3B82F6", "#60A5FA", "#IGNORED"],
      gradientAngleDeg: 135,
    },
    dialog_guest_auth_prompt: {
      surfaceHex: "#1F122B",
      titleHex: "#F5D0FE",
      buttonHex: "#A855F7",
      buttonTextHex: "#FFFFFF",
    },
    malicious_invalid_only: {
      surfaceHex: "javascript:alert(1)",
      hex: "not-hex",
    },
  };
  for (let i = 0; i < 65; i += 1) {
    richCardOverrides[`component_slot_${i}`] = {
      surfaceHex: `#${String(10 + i).padStart(2, "0")}44AA`,
    };
  }

  now += 5_000;
  const savedRes = service.savePortalConfig({
    token: adminToken,
    key: "mok_card_theme_config",
    value: {
      globalOverride: { paletteId: "midnight_emerald", shadeIndex: 2, hex: "#174d38" },
      sectionOverrides: {
        ORGANIZATIONS: { surfaceHex: "#0B2A3D", borderHex: "#4DB6D6" },
      },
      cardOverrides: richCardOverrides,
      updatedAtEpochMs: now,
    },
  });
  assert.equal(savedRes.ok, true);
  assert.equal(savedRes.data.value.globalOverride.hex, "#174D38");
  assert.equal(savedRes.data.value.cardOverrides.chrome_top_bar.surfaceHex, "#0F172A");
  assert.equal(savedRes.data.value.cardOverrides.chrome_top_bar.backgroundHex, "#0F172A");
  assert.equal(savedRes.data.value.cardOverrides.chrome_top_bar.gradientColors.length, 4);
  assert.equal(savedRes.data.value.cardOverrides.chrome_top_bar.gradientAngleDeg, 135);
  assert.equal(savedRes.data.value.cardOverrides.malicious_invalid_only, undefined);
  assert.equal(Object.keys(savedRes.data.value.cardOverrides).length, 67);

  // Verify audit log recorded UPDATE_CARD_THEME_CONFIG
  const logsRes = service.listAuditLogs({ token: ownerToken, limit: 20 });
  assert.equal(logsRes.ok, true);
  assert.ok(logsRes.data.logs.some((log) => log.action === "UPDATE_CARD_THEME_CONFIG"));

  // Reload from disk into fresh instance -> verify durable persistence
  const reloadedService = new BtmoAuthService({
    storePath,
    tokenSecret: "test-theme-secret-key-at-least-32-chars",
    nowFn: () => now,
  });
  const portalCfg = reloadedService.getPortalConfig();
  assert.equal(portalCfg.ok, true);
  const persistedTheme = portalCfg.data.mok_card_theme_config;
  assert.equal(persistedTheme.cardOverrides.chrome_top_bar.buttonHex, "#1E40AF");
  assert.equal(persistedTheme.cardOverrides.dialog_guest_auth_prompt.titleHex, "#F5D0FE");
  assert.equal(Object.keys(persistedTheme.cardOverrides).length, 67);

  // Verify over live HTTP endpoints (POST/GET /api/portal/config) + regular user HTTP 403
  const httpServer = createBtmoHttpServer(reloadedService);
  await new Promise((resolve) => httpServer.listen(0, "127.0.0.1", resolve));
  const { port } = httpServer.address();
  try {
    const userHttpAttempt = await fetch(`http://127.0.0.1:${port}/api/portal/config`, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        Authorization: `Bearer ${userToken}`,
      },
      body: JSON.stringify({
        key: "mok_card_theme_config",
        value: { cardOverrides: { chrome_top_bar: { hex: "#FF0000" } } },
      }),
    });
    assert.equal(userHttpAttempt.status, 403);

    now += 10_000;
    const resetHttpRes = await fetch(`http://127.0.0.1:${port}/api/portal/config`, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        Authorization: `Bearer ${ownerToken}`,
      },
      body: JSON.stringify({
        key: "mok_card_theme_config",
        value: {
          sectionOverrides: {},
          cardOverrides: {},
          updatedAtEpochMs: now,
          updatedBy: "سهیل دولتمندی",
        },
      }),
    });
    assert.equal(resetHttpRes.status, 200);

    const getRes = await fetch(`http://127.0.0.1:${port}/api/portal/config`);
    assert.equal(getRes.status, 200);
    const getBody = await getRes.json();
    const afterReset = getBody.mok_card_theme_config;
    assert.equal(afterReset.updatedAtEpochMs, now);
    assert.deepEqual(afterReset.sectionOverrides, {});
    assert.deepEqual(afterReset.cardOverrides, {});
  } finally {
    await new Promise((resolve) => httpServer.close(resolve));
  }

  // Unit check direct sanitizer angle clamping
  const sanitizedDirect = sanitizeMokCardThemeConfig({
    cardOverrides: {
      sample_btn: { buttonHex: "#abc123", gradientColors: ["#112233", "#445566"], gradientAngleDeg: 999 },
    },
  });
  assert.equal(sanitizedDirect.cardOverrides.sample_btn.buttonHex, "#ABC123");
  assert.equal(sanitizedDirect.cardOverrides.sample_btn.gradientAngleDeg, 360);
});
