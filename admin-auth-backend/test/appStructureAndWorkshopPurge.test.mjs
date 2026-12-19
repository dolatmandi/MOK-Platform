import assert from "node:assert/strict";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import test from "node:test";
import { BtmoAuthService } from "../src/authCore.mjs";
import { createBetmoHttpServer } from "../src/server.mjs";
import { runWorkshopPurgeMigration } from "../scripts/purge-legacy-workshops.mjs";

function makeTempStore(initial = {}) {
  const dir = fs.mkdtempSync(path.join(os.tmpdir(), "mok-sdui-test-"));
  const storePath = path.join(dir, "admin-auth-store.json");
  const base = {
    bootstrapCompleted: true,
    admins: [],
    users: [{ id: "u1", fullName: "Test User", phone: "09120000001", role: "USER" }],
    requests: [
      { id: "r_fin_1", type: "PAYMENT", amount: 500000, status: "APPROVED" },
      { id: "r_ws_1", type: "WORKSHOP_REGISTRATION", workshopId: "ws_ensemble_kermanshah", status: "PENDING" },
    ],
    cmsItems: {
      workshops: [
        { id: "ws_ensemble_kermanshah", title: "کارگاه رایگان هم‌نوازی و اصول اجرای صحنه‌ای", active: true },
        { id: "ws_free_rhythm_kermanshah", title: "کارگاه رایگان آشنایی با ریتم، دف و موسیقی بومی", active: true },
        { id: "ws_sound_production", title: "کارگاه تخصصی صدابرداری و تولید اثر گروهی", active: true },
        { id: "ws_paid_arrangement", title: "مسترکلاس آهنگسازی، تنظیم و پارتیتورنویسی", active: true },
      ],
      events: [{ id: "ev_1", title: "شب موسیقی کرمانشاه", active: true }],
    },
    portalConfig: {},
    auditLogs: [],
    ...initial,
  };
  fs.writeFileSync(storePath, JSON.stringify(base, null, 2), "utf8");
  return { dir, storePath };
}

test("Mission 1: purge migration creates backup, deletes all workshops, preserves users & financial records", () => {
  const { storePath } = makeTempStore();
  const res = runWorkshopPurgeMigration({ storePath, mode: "all" });

  assert.equal(res.ok, true);
  assert.equal(res.removedCount, 4);
  assert.equal(res.keptCount, 0);
  assert.equal(res.flaggedRequestsCount, 1);
  assert.ok(fs.existsSync(res.backupPath), "Backup file must exist before deletion");

  const backupState = JSON.parse(fs.readFileSync(res.backupPath, "utf8"));
  assert.equal(backupState.cmsItems.workshops.length, 4);

  const afterState = JSON.parse(fs.readFileSync(storePath, "utf8"));
  assert.equal(afterState.cmsItems.workshops.length, 0);
  assert.equal(afterState.users.length, 1);
  assert.equal(afterState.cmsItems.events.length, 1);
  assert.equal(afterState.requests.find((r) => r.id === "r_fin_1").amount, 500000);
  assert.equal(afterState.requests.find((r) => r.id === "r_ws_1").archivedByWorkshopPurge, true);
  assert.equal(afterState.portalConfig.mok_workshops_migration.removedCount, 4);
});

test("Mission 2: end-to-end SDUI HTTP lifecycle (ETag/304, RBAC, add, rename, submenu, disable, reorder, publish, rollback)", async () => {
  const tmpDir = fs.mkdtempSync(path.join(os.tmpdir(), "mok-sdui-http-"));
  const storePath = path.join(tmpDir, "store.json");
  let now = 1_760_200_000_000;

  const service = new BtmoAuthService({
    storePath,
    tokenSecret: "test-sdui-structure-secret-32-chars",
    nowFn: () => now,
  });

  service.bootstrapOwnerIfNeeded({ username: "admin", initialPassword: "admin" });
  const initLogin = service.loginAdmin({ username: "admin", password: "admin", clientIp: "127.0.0.1" });
  assert.equal(initLogin.ok, true);
  const rotated = service.changePassword({
    token: initLogin.data.token,
    newPassword: "OwnerSdui#2026!",
    confirmPassword: "OwnerSdui#2026!",
  });
  assert.equal(rotated.ok, true);
  const token = rotated.data.token;

  // Limited admin WITHOUT PAGES permission must be blocked (403)
  const limitedCreate = service.createAdmin({
    token,
    username: "events_only_sdui",
    password: "EventsSdui#2026!",
    role: "Content Manager",
    permissions: ["EVENTS"],
  });
  assert.equal(limitedCreate.ok, true);
  const limLogin1 = service.loginAdmin({ username: "events_only_sdui", password: "EventsSdui#2026!", clientIp: "127.0.0.2" });
  const limLogin = service.changePassword({
    token: limLogin1.data.token,
    newPassword: "EventsSduiRot#2026!",
    confirmPassword: "EventsSduiRot#2026!",
  });
  const limitedToken = limLogin.data.token;

  // Seed legacy workshops then run safe purge migration before HTTP checks
  const persisted = JSON.parse(fs.readFileSync(storePath, "utf8"));
  persisted.cmsItems = persisted.cmsItems || {};
  persisted.cmsItems.workshops = [
    { id: "ws_ensemble_kermanshah", title: "کارگاه رایگان هم‌نوازی و اصول اجرای صحنه‌ای", active: true },
  ];
  fs.writeFileSync(storePath, JSON.stringify(persisted, null, 2), "utf8");
  const purgeRes = runWorkshopPurgeMigration({ storePath, mode: "all", nowMs: now });
  assert.equal(purgeRes.removedCount, 1);

  const reloaded = new BtmoAuthService({
    storePath,
    tokenSecret: "test-sdui-structure-secret-32-chars",
    nowFn: () => now,
  });

  const server = createBetmoHttpServer(reloaded, "file");
  await new Promise((resolve) => server.listen(0, "127.0.0.1", resolve));
  const addr = server.address();
  const baseUrl = `http://127.0.0.1:${addr.port}`;

  try {
    // 1. Public sync returns empty workshops + appStructure + ETag + Cache-Control
    const sync1 = await fetch(`${baseUrl}/api/portal/sync`);
    assert.equal(sync1.status, 200);
    const syncEtag = sync1.headers.get("etag");
    assert.ok(syncEtag && syncEtag.includes("mok-sync-v1"));
    assert.ok((sync1.headers.get("cache-control") || "").includes("must-revalidate"));
    const syncData = await sync1.json();
    assert.deepEqual(syncData.collections.workshops, []);
    assert.ok(Array.isArray(syncData.appStructure.nodes));

    // 2. Conditional GET with If-None-Match returns 304
    const sync304 = await fetch(`${baseUrl}/api/portal/sync`, { headers: { "If-None-Match": syncEtag } });
    assert.equal(sync304.status, 304);

    // 3. Unauthorized / under-privileged access to admin structure endpoints fails closed (401 / 403)
    const unauth = await fetch(`${baseUrl}/api/admin/app-structure`);
    assert.equal(unauth.status, 401);
    const forbidden = await fetch(`${baseUrl}/api/admin/app-structure`, {
      headers: { Authorization: `Bearer ${limitedToken}` },
    });
    assert.equal(forbidden.status, 403);

    // 4. Add a test menu + submenu + admin-only node
    const addMenu = await fetch(`${baseUrl}/api/admin/app-structure/nodes`, {
      method: "POST",
      headers: { "Content-Type": "application/json", Authorization: `Bearer ${token}` },
      body: JSON.stringify({
        node: {
          id: "test_menu_alpha",
          title: "منوی آزمایشی اول",
          subtitle: "ایجادشده بدون APK جدید",
          iconKey: "auto_awesome",
          placement: "HOME_FEATURED",
          targetType: "SUBMENU",
          targetRoute: "submenu:test_menu_alpha",
          sortOrder: 0,
          enabled: true,
          visibleToRoles: ["ALL"],
        },
      }),
    });
    assert.equal(addMenu.status, 200);

    const addSub = await fetch(`${baseUrl}/api/admin/app-structure/nodes`, {
      method: "POST",
      headers: { "Content-Type": "application/json", Authorization: `Bearer ${token}` },
      body: JSON.stringify({
        node: {
          id: "test_submenu_beta",
          parentId: "test_menu_alpha",
          title: "زیرمنوی آزمایشی",
          iconKey: "star",
          placement: "SUBMENU",
          targetType: "DYNAMIC_PAGE",
          targetRoute: "page:test_beta",
          description: "محتوای کاملاً پویا از سرور",
          imageUrl: "javascript:alert(1)", // must be sanitized out
          sortOrder: 0,
          enabled: true,
          visibleToRoles: ["ALL"],
        },
      }),
    });
    assert.equal(addSub.status, 200);

    const addAdminOnly = await fetch(`${baseUrl}/api/admin/app-structure/nodes`, {
      method: "POST",
      headers: { "Content-Type": "application/json", Authorization: `Bearer ${token}` },
      body: JSON.stringify({
        node: {
          id: "admin_secret_node",
          title: "گزارش ویژه مدیران",
          iconKey: "dashboard",
          placement: "HOME_GRID",
          targetRoute: "admin",
          enabled: true,
          visibleToRoles: ["ADMIN"],
        },
      }),
    });
    assert.equal(addAdminOnly.status, 200);

    // Public MUST still see v1 until publish
    const beforePub = await (await fetch(`${baseUrl}/api/app/structure`)).json();
    assert.equal(beforePub.version, 1);
    assert.equal(beforePub.nodes.some((n) => n.id === "test_menu_alpha"), false);

    // 5. Cycle detection rejects circular parent-child graphs
    const cycleRes = await fetch(`${baseUrl}/api/admin/app-structure/draft`, {
      method: "PUT",
      headers: { "Content-Type": "application/json", Authorization: `Bearer ${token}` },
      body: JSON.stringify({
        nodes: [
          { id: "a", parentId: "b", title: "A" },
          { id: "b", parentId: "a", title: "B" },
        ],
      }),
    });
    assert.equal(cycleRes.status, 400);

    // 6. Publish v2
    const pub2 = await fetch(`${baseUrl}/api/admin/app-structure/publish`, {
      method: "POST",
      headers: { "Content-Type": "application/json", Authorization: `Bearer ${token}` },
      body: JSON.stringify({ note: "انتشار منوی آزمایشی" }),
    });
    assert.equal(pub2.status, 200);
    const pub2Data = await pub2.json();
    assert.equal(pub2Data.publishedVersion, 2);

    // Public now receives v2 with menu + submenu, WITHOUT unsafe javascript URL and WITHOUT admin-only node
    const live2Resp = await fetch(`${baseUrl}/api/app/structure`);
    const live2Etag = live2Resp.headers.get("etag");
    const live2 = await live2Resp.json();
    assert.equal(live2.version, 2);
    assert.equal(live2.nodes.some((n) => n.id === "test_menu_alpha"), true);
    const subNode = live2.nodes.find((n) => n.id === "test_submenu_beta");
    assert.ok(subNode);
    assert.equal(subNode.imageUrl, "", "Unsafe javascript: URL must be stripped");
    assert.equal(live2.nodes.some((n) => n.id === "admin_secret_node"), false, "Admin-only node must be filtered server-side");

    // Structure ETag 304 check
    const live2_304 = await fetch(`${baseUrl}/api/app/structure`, { headers: { "If-None-Match": live2Etag } });
    assert.equal(live2_304.status, 304);

    // Authenticated Admin DOES receive admin-only node
    const live2Admin = await (await fetch(`${baseUrl}/api/app/structure`, {
      headers: { Authorization: `Bearer ${token}` },
    })).json();
    assert.equal(live2Admin.nodes.some((n) => n.id === "admin_secret_node"), true);

    // 7. Rename + reorder + disable a section and publish v3
    const draftNodes = pub2Data.draftNodes.map((n) => {
      if (n.id === "test_menu_alpha") return { ...n, title: "منوی تغییرنام‌یافته", sortOrder: 10 };
      if (n.id === "grid_stores") return { ...n, enabled: false };
      return n;
    });
    const saveDraft = await fetch(`${baseUrl}/api/admin/app-structure/draft`, {
      method: "PUT",
      headers: { "Content-Type": "application/json", Authorization: `Bearer ${token}` },
      body: JSON.stringify({ nodes: draftNodes }),
    });
    assert.equal(saveDraft.status, 200);

    const pub3 = await fetch(`${baseUrl}/api/admin/app-structure/publish`, {
      method: "POST",
      headers: { "Content-Type": "application/json", Authorization: `Bearer ${token}` },
      body: JSON.stringify({ note: "تغییر نام و غیرفعال‌سازی فروشگاه" }),
    });
    assert.equal(pub3.status, 200);

    const live3 = await (await fetch(`${baseUrl}/api/app/structure`)).json();
    assert.equal(live3.version, 3);
    assert.equal(live3.nodes.find((n) => n.id === "test_menu_alpha").title, "منوی تغییرنام‌یافته");
    assert.equal(live3.nodes.some((n) => n.id === "grid_stores"), false, "Disabled section must be hidden");

    // 8. Rollback back to v1 publishes v4 restoring original state
    const rollback = await fetch(`${baseUrl}/api/admin/app-structure/rollback`, {
      method: "POST",
      headers: { "Content-Type": "application/json", Authorization: `Bearer ${token}` },
      body: JSON.stringify({ version: 1 }),
    });
    assert.equal(rollback.status, 200);
    const live4 = await (await fetch(`${baseUrl}/api/app/structure`)).json();
    assert.equal(live4.version, 4);
    assert.equal(live4.nodes.some((n) => n.id === "test_menu_alpha"), false);
    assert.equal(live4.nodes.some((n) => n.id === "grid_stores"), true);
  } finally {
    await new Promise((resolve) => server.close(resolve));
  }
});
