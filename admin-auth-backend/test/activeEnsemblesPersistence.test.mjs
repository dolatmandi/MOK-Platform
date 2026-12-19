import test from "node:test";
import assert from "node:assert/strict";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import { BtmoAuthService } from "../src/authCore.mjs";
import { createBtmoHttpServer } from "../src/server.mjs";

test("Active Ensembles: defaults, RBAC, age-group toggling, custom additions, and server restart persistence", async () => {
  const tmpDir = fs.mkdtempSync(path.join(os.tmpdir(), "btmo-active-ensembles-test-"));
  const storePath = path.join(tmpDir, "store.json");
  let now = 1_760_100_000_000;

  const service = new BtmoAuthService({
    storePath,
    tokenSecret: "test-active-ensembles-secret-32-characters",
    nowFn: () => now,
  });

  service.bootstrapOwnerIfNeeded({ username: "admin", initialPassword: "admin" });
  const initLogin = service.loginAdmin({ username: "admin", password: "admin", clientIp: "127.0.0.1" });
  assert.equal(initLogin.ok, true);
  const rotated = service.changePassword({
    token: initLogin.data.token,
    newPassword: "OwnerEnsemble#2026!",
    confirmPassword: "OwnerEnsemble#2026!",
  });
  assert.equal(rotated.ok, true);
  const ownerToken = rotated.data.token;

  // Create one limited admin WITHOUT PAGES (EVENTS only) and one WITH PAGES
  const eventsAdminCreate = service.createAdmin({
    token: ownerToken,
    username: "events_only_admin",
    password: "EventsAdmin#2026!",
    role: "Content Manager",
    permissions: ["EVENTS"],
  });
  assert.equal(eventsAdminCreate.ok, true);
  const eventsLogin1 = service.loginAdmin({
    username: "events_only_admin",
    password: "EventsAdmin#2026!",
    clientIp: "127.0.0.2",
  });
  const eventsLogin = service.changePassword({
    token: eventsLogin1.data.token,
    newPassword: "EventsAdminRotated#2026!",
    confirmPassword: "EventsAdminRotated#2026!",
  });
  assert.equal(eventsLogin.ok, true);

  const pagesAdminCreate = service.createAdmin({
    token: ownerToken,
    username: "pages_admin",
    password: "PagesAdmin#2026!",
    role: "Content Manager",
    permissions: ["PAGES"],
  });
  assert.equal(pagesAdminCreate.ok, true);
  const pagesLogin1 = service.loginAdmin({
    username: "pages_admin",
    password: "PagesAdmin#2026!",
    clientIp: "127.0.0.3",
  });
  const pagesLogin = service.changePassword({
    token: pagesLogin1.data.token,
    newPassword: "PagesAdminRotated#2026!",
    confirmPassword: "PagesAdminRotated#2026!",
  });
  assert.equal(pagesLogin.ok, true);

  // Regular user
  const regRes = service.registerUser({
    firstName: "سارا",
    lastName: "احمدی",
    phone: "09128887766",
    nationalId: "1234567891",
    password: "UserPass1234!",
    confirmPassword: "UserPass1234!",
  });
  assert.equal(regRes.ok, true);
  const userLogin = service.loginUser({
    phone: "09128887766",
    password: "UserPass1234!",
    clientIp: "127.0.0.4",
  });
  assert.equal(userLogin.ok, true);

  const server = createBtmoHttpServer(service);
  await new Promise((resolve) => server.listen(0, "127.0.0.1", resolve));
  const addr = server.address();
  const baseUrl = `http://127.0.0.1:${addr.port}`;

  try {
    // 1. Default 5 active ensembles are exposed publicly via /api/portal/config
    const initialRes = await fetch(`${baseUrl}/api/portal/config`);
    assert.equal(initialRes.status, 200);
    const initialCfg = await initialRes.json();
    const defaults = initialCfg.mok_active_ensembles_config;
    assert.ok(defaults);
    assert.equal(defaults.items.length, 5);
    assert.equal(defaults.items[0].pillarId, "core");
    assert.equal(defaults.items[0].categoryId, "fusion");
    assert.equal(defaults.items[0].subCategoryId, "group_performance");
    assert.deepEqual(defaults.items[0].enabledAgeGroups, ["child"]);

    assert.equal(defaults.items[4].title, "ارکستر کوبه‌ای");
    assert.deepEqual(defaults.items[4].enabledAgeGroups, ["child", "teen", "adult"]);

    // 2. Regular user and non-PAGES admin MUST be denied with 403
    for (const forbiddenToken of [userLogin.data.token, eventsLogin.data.token]) {
      const denyRes = await fetch(`${baseUrl}/api/portal/config`, {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
          Authorization: `Bearer ${forbiddenToken}`,
        },
        body: JSON.stringify({
          key: "mok_active_ensembles_config",
          value: defaults,
        }),
      });
      assert.equal(denyRes.status, 403);
    }

    // 3. PAGES admin modifies ارکستر کوبه‌ای age groups and appends a new custom option
    now += 5000;
    const modifiedItems = [
      ...defaults.items.slice(0, 4),
      {
        ...defaults.items[4],
        enabledAgeGroups: ["child", "adult"], // Disable teen for Percussion Orchestra
      },
      {
        id: "ensemble_custom_water_serood_teen",
        title: "سرود تلفیقی نوجوان",
        subtitle: "مسیر اضافه‌شده توسط مدیریت",
        pillarId: "water",
        categoryId: "fusion",
        subCategoryId: "chorus_anthem",
        primaryAgeGroup: "teen",
        enabledAgeGroups: ["teen"],
        enabled: true,
        sortOrder: 5,
      },
    ];

    const saveRes = await fetch(`${baseUrl}/api/portal/config`, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        Authorization: `Bearer ${pagesLogin.data.token}`,
      },
      body: JSON.stringify({
        key: "mok_active_ensembles_config",
        value: {
          initialized: true,
          updatedAtEpochMs: now,
          items: modifiedItems,
        },
      }),
    });
    assert.equal(saveRes.status, 200);
    const saveJson = await saveRes.json();
    assert.equal(saveJson.value.items.length, 6);
    assert.deepEqual(saveJson.value.items[4].enabledAgeGroups, ["child", "adult"]);
    assert.equal(saveJson.value.items[5].title, "سرود تلفیقی نوجوان");
  } finally {
    await new Promise((resolve) => server.close(resolve));
  }

  // 4. Reload service from disk and verify persistence across restart / logout-login
  const reloadedService = new BtmoAuthService({
    storePath,
    tokenSecret: "test-active-ensembles-secret-32-characters",
    nowFn: () => now + 1000,
  });
  const syncRes = reloadedService.getPortalSync();
  assert.equal(syncRes.ok, true);
  const persisted = syncRes.data.portalConfig.mok_active_ensembles_config;
  assert.equal(persisted.items.length, 6);
  assert.deepEqual(persisted.items[4].enabledAgeGroups, ["child", "adult"]);
  assert.equal(persisted.items[5].pillarId, "water");
  assert.equal(persisted.items[5].subCategoryId, "chorus_anthem");
  assert.deepEqual(persisted.items[5].enabledAgeGroups, ["teen"]);
});
