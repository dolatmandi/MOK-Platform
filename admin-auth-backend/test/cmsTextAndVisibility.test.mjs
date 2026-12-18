import test from "node:test";
import assert from "node:assert/strict";
import fs from "node:fs";
import path from "node:path";
import os from "node:os";
import {
  BtmoAuthService,
  PROTECTED_CMS_COMPONENT_IDS,
  sanitizeMokCmsConfig,
} from "../src/authCore.mjs";
import { createBtmoHttpServer } from "../src/server.mjs";

function setupService() {
  const tmpDir = fs.mkdtempSync(path.join(os.tmpdir(), "mok-cms-test-"));
  const storePath = path.join(tmpDir, "store.json");
  const secret = "mok_cms_text_visibility_test_secret_2026_64chars";
  const service = new BtmoAuthService({ storePath, tokenSecret: secret });
  service.bootstrapOwnerIfNeeded({
    username: "admin",
    initialPassword: "BootstrapTempPass#2026!",
  });
  const initLogin = service.loginAdmin({
    username: "admin",
    password: "BootstrapTempPass#2026!",
  });
  assert.equal(initLogin.ok, true);
  const rotated = service.changePassword({
    token: initLogin.data.token,
    newPassword: "OwnerCmsStrongPass#2026!",
    confirmPassword: "OwnerCmsStrongPass#2026!",
  });
  assert.equal(rotated.ok, true);
  return {
    service,
    storePath,
    secret,
    tmpDir,
    ownerToken: rotated.data.token,
  };
}

test("CMS RBAC: Owner & PAGES manager can save mok_cms_config; regular USER, unauth, mustChangePassword, and non-PAGES Content Manager are rejected", async () => {
  const { service, tmpDir, ownerToken } = setupService();
  try {
    // 1. Create a Content Manager WITH PAGES permission and one WITHOUT PAGES (NEWS only)
    const pagesMgrCreate = service.createAdmin({
      token: ownerToken,
      username: "cms_pages_mgr",
      password: "PagesMgrTemp#2026!",
      role: "Content Manager",
      permissions: ["PAGES"],
    });
    assert.equal(pagesMgrCreate.ok, true);
    const pagesBoot = service.loginAdmin({
      username: "cms_pages_mgr",
      password: "PagesMgrTemp#2026!",
    });
    assert.equal(pagesBoot.ok, true);

    // Must-change-password admin cannot save CMS config yet
    const mustChangeAttempt = service.savePortalConfig({
      token: pagesBoot.data.token,
      key: "mok_cms_config",
      value: {
        textOverrides: { "home.hero.title": "BlockedBeforeRotate" },
      },
    });
    assert.equal(mustChangeAttempt.ok, false);

    const pagesMgrToken = service.changePassword({
      token: pagesBoot.data.token,
      newPassword: "PagesMgrFinal#2026!",
      confirmPassword: "PagesMgrFinal#2026!",
    }).data.token;

    const newsOnlyCreate = service.createAdmin({
      token: ownerToken,
      username: "news_only_mgr",
      password: "NewsOnlyTemp#2026!",
      role: "Content Manager",
      permissions: ["NEWS"],
    });
    assert.equal(newsOnlyCreate.ok, true);
    const newsBoot = service.loginAdmin({
      username: "news_only_mgr",
      password: "NewsOnlyTemp#2026!",
    });
    const newsOnlyToken = service.changePassword({
      token: newsBoot.data.token,
      newPassword: "NewsOnlyFinal#2026!",
      confirmPassword: "NewsOnlyFinal#2026!",
    }).data.token;

    // Regular user registration
    const userReg = service.registerUser({
      firstName: "کاربر",
      lastName: "عادی",
      phone: "09120001122",
      nationalId: "0012345679",
      password: "UserNormalPass#2026!",
      confirmPassword: "UserNormalPass#2026!",
    });
    assert.equal(userReg.ok, true);
    const userToken = userReg.data.token;

    // Reject unauthenticated, regular user, and non-PAGES Content Manager
    assert.equal(
      service.savePortalConfig({
        token: "",
        key: "mok_cms_config",
        value: { textOverrides: { "home.hero.title": "Hacked" } },
      }).status,
      401
    );
    const userSave = service.savePortalConfig({
      token: userToken,
      key: "mok_cms_config",
      value: { textOverrides: { "home.hero.title": "UserEdit" } },
    });
    assert.equal(userSave.ok, false);
    assert.equal(userSave.status, 403);

    const newsMgrSave = service.savePortalConfig({
      token: newsOnlyToken,
      key: "mok_cms_config",
      value: { textOverrides: { "home.hero.title": "NewsMgrEdit" } },
    });
    assert.equal(newsMgrSave.ok, false);
    assert.equal(newsMgrSave.status, 403);

    // Allowed: Content Manager with PAGES saves text override + non-protected visibility override
    const pagesMgrSave = service.savePortalConfig({
      token: pagesMgrToken,
      key: "mok_cms_config",
      value: {
        textOverrides: { "home.hero.title": "باشگاه‌های برگزیده MOK" },
        visibilityOverrides: {
          home_hero_card: { isHidden: true, visibilityStatus: "HIDDEN" },
        },
      },
    });
    assert.equal(pagesMgrSave.ok, true);
    const saved = service.getPortalConfig().data.mok_cms_config;
    assert.equal(saved.textOverrides["home.hero.title"], "باشگاه‌های برگزیده MOK");
    assert.equal(saved.visibilityOverrides.home_hero_card.isHidden, true);
    assert.equal(saved.visibilityOverrides.home_hero_card.visibilityStatus, "HIDDEN");
  } finally {
    fs.rmSync(tmpDir, { recursive: true, force: true });
  }
});

test("CMS Protection & Persistence: protected component IDs are stripped, changes survive restart, audit log recorded, and restore clears overrides", async () => {
  const { service, storePath, secret, tmpDir, ownerToken } = setupService();
  const server = createBtmoHttpServer(service);
  await new Promise((resolve) => server.listen(0, "127.0.0.1", resolve));
  const baseUrl = `http://127.0.0.1:${server.address().port}`;

  try {
    // 1. Attempt to hide ALL protected system component IDs alongside a valid hidden structural item & text edits
    const protectedAttempt = {};
    for (const protectedId of PROTECTED_CMS_COMPONENT_IDS) {
      protectedAttempt[protectedId] = { isHidden: true, visibilityStatus: "HIDDEN" };
    }

    const postResp = await fetch(`${baseUrl}/api/portal/config`, {
      method: "POST",
      headers: {
        Authorization: `Bearer ${ownerToken}`,
        "Content-Type": "application/json",
      },
      body: JSON.stringify({
        key: "mok_cms_config",
        value: {
          textOverrides: {
            "chrome.topbar.brand_title": "MOK • نسخه اختصاصی",
            "welcome.hero.title": "خوش‌آمدید به MOK جدید",
            "orgs.atlas.btn_add": "افزودن کارت در اتلس",
          },
          visibilityOverrides: {
            ...protectedAttempt,
            saraye_house_cards: { isHidden: true, visibilityStatus: "HIDDEN" },
            home_hero_card: { isHidden: false, visibilityStatus: "VISIBLE" },
          },
        },
      }),
    });
    assert.equal(postResp.status, 200);

    // 2. Fetch config over HTTP GET and verify protected IDs and non-hidden entries were stripped cleanly
    const getResp = await fetch(`${baseUrl}/api/portal/config`);
    assert.equal(getResp.status, 200);
    const getJson = await getResp.json();
    const cms = getJson.mok_cms_config;
    assert.equal(cms.textOverrides["chrome.topbar.brand_title"], "MOK • نسخه اختصاصی");
    assert.equal(cms.textOverrides["welcome.hero.title"], "خوش‌آمدید به MOK جدید");
    assert.equal(cms.visibilityOverrides.saraye_house_cards?.isHidden, true);
    assert.equal(cms.visibilityOverrides.saraye_house_cards?.visibilityStatus, "HIDDEN");
    assert.equal(cms.visibilityOverrides.home_hero_card, undefined);
    for (const protectedId of PROTECTED_CMS_COMPONENT_IDS) {
      assert.equal(
        cms.visibilityOverrides[protectedId],
        undefined,
        `Protected component ${protectedId} must NEVER remain in visibilityOverrides`
      );
    }

    // 3. Verify UPDATE_CMS_CONFIG audit log exists
    const logs = service.listAuditLogs({ token: ownerToken }).data.logs;
    assert.ok(logs.some((l) => l.action === "UPDATE_CMS_CONFIG" && l.targetId === "mok_cms_config"));

    // 4. Restart / reload BtmoAuthService from persisted storePath -> overrides survive cold reload
    const reloaded = new BtmoAuthService({ storePath, tokenSecret: secret });
    const reloadedCms = reloaded.getPortalConfig().data.mok_cms_config;
    assert.equal(reloadedCms.textOverrides["chrome.topbar.brand_title"], "MOK • نسخه اختصاصی");
    assert.equal(reloadedCms.visibilityOverrides.saraye_house_cards?.isHidden, true);

    // 5. Embedded cmsConfig inside mok_btmo_showcase is also sanitized against protected IDs
    const showcaseSave = reloaded.savePortalConfig({
      token: ownerToken,
      key: "mok_btmo_showcase",
      value: {
        cmsConfig: {
          textOverrides: { "home.hero.desc": "توضیح جدید شوکیس" },
          visibilityOverrides: {
            screen_admin_dashboard: { isHidden: true },
            chrome_support_fab: { isHidden: true },
          },
        },
      },
    });
    assert.equal(showcaseSave.ok, true);
    const savedShowcase = reloaded.getPortalConfig().data.mok_btmo_showcase;
    assert.equal(savedShowcase.cmsConfig.visibilityOverrides.screen_admin_dashboard, undefined);
    assert.equal(savedShowcase.cmsConfig.visibilityOverrides.chrome_support_fab?.isHidden, true);

    // 6. Restore defaults (empty maps) clears all overrides cleanly
    const prevTs = reloadedCms.updatedAtEpochMs;
    const restoredSave = reloaded.savePortalConfig({
      token: ownerToken,
      key: "mok_cms_config",
      value: {
        textOverrides: {},
        visibilityOverrides: {},
        updatedAtEpochMs: prevTs + 1000,
      },
    });
    assert.equal(restoredSave.ok, true);
    const afterRestore = reloaded.getPortalConfig().data.mok_cms_config;
    assert.deepEqual(afterRestore.textOverrides, {});
    assert.deepEqual(afterRestore.visibilityOverrides, {});
  } finally {
    await new Promise((resolve) => server.close(resolve));
    fs.rmSync(tmpDir, { recursive: true, force: true });
  }
});

test("sanitizeMokCmsConfig strips invalid keys, oversized/blank values, and protected components", () => {
  const sanitized = sanitizeMokCmsConfig(
    {
      textOverrides: {
        "valid.key_1": "  متن معتبر  ",
        "bad key with spaces": "ignore",
        blank_value: "   ",
      },
      visibilityOverrides: {
        chrome_top_bar: { isHidden: true, visibilityStatus: "HIDDEN" },
        btn_login_submit: { isHidden: true },
        drawer_item_news: { isHidden: true },
        "bad id!": { isHidden: true },
      },
    },
    "OwnerTest"
  );
  assert.equal(sanitized.textOverrides["valid.key_1"], "  متن معتبر");
  assert.equal(sanitized.textOverrides["bad key with spaces"], undefined);
  assert.equal(sanitized.textOverrides.blank_value, undefined);
  assert.equal(sanitized.visibilityOverrides.chrome_top_bar, undefined);
  assert.equal(sanitized.visibilityOverrides.btn_login_submit, undefined);
  assert.equal(sanitized.visibilityOverrides["bad id!"], undefined);
  assert.equal(sanitized.visibilityOverrides.drawer_item_news?.isHidden, true);
  assert.equal(sanitized.updatedBy, "OwnerTest");
});
