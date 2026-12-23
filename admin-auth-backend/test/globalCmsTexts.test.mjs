import test from "node:test";
import assert from "node:assert/strict";
import module from "node:module";

// Allow running against real authCore.mjs when node_modules/bcryptjs is absent in CI/container.
if (typeof module.registerHooks === "function") {
  module.registerHooks({
    resolve(specifier, context, nextResolve) {
      if (specifier === "bcryptjs") {
        return { url: "data:text/javascript,export default { hashSync: (s) => s, compareSync: (a, b) => a === b, hash: async (s) => s, compare: async (a, b) => a === b };", shortCircuit: true };
      }
      return nextResolve(specifier, context);
    },
  });
}

const {
  getPublicCmsTexts,
  getPublicCmsTextByKey,
  listAdminCmsTexts,
  upsertCmsTexts,
  rollbackCmsText,
  patchCmsElement,
  getCmsAuditHistory,
} = await import("../src/cmsElementModule.mjs");

function createMockAuthService() {
  let persistCalls = 0;
  return {
    state: {
      portalConfig: {},
      cmsAuditLogs: [],
      cmsTextsByLocale: {},
      cmsTextVersions: [],
    },
    _persist() {
      persistCalls += 1;
    },
    getPersistCalls() {
      return persistCalls;
    },
  };
}

const ownerAuth = {
  ok: true,
  admin: {
    id: "adm_owner",
    username: "owner",
    displayName: "مدیر کل",
    role: "OWNER",
    permissions: ["ALL"],
  },
};

const newsAdminAuth = {
  ok: true,
  admin: {
    id: "adm_news",
    username: "news_editor",
    displayName: "دبیر اخبار",
    role: "SECTION_ADMIN",
    permissions: ["NEWS"],
    assignedSection: "NEWS",
  },
};

const unauthenticated = { ok: false, admin: null };

test("upsertCmsTexts validates authentication and empty payloads", () => {
  const svc = createMockAuthService();

  const resUnauth = upsertCmsTexts(svc, {
    auth: unauthenticated,
    payload: { content_key: "home.header.title", content_value: "تست" },
  });
  assert.equal(resUnauth.ok, false);
  assert.equal(resUnauth.status, 401);

  const resEmpty = upsertCmsTexts(svc, {
    auth: ownerAuth,
    payload: {},
  });
  assert.equal(resEmpty.ok, false);
  assert.equal(resEmpty.status, 400);
  assert.equal(resEmpty.code, "EMPTY_TEXTS_PAYLOAD");
});

test("upsertCmsTexts saves single and batch texts, mirrors fa to mok_cms_config, isolates locales", () => {
  const svc = createMockAuthService();

  const batchRes = upsertCmsTexts(svc, {
    auth: ownerAuth,
    nowMs: 1700000000000,
    payload: {
      locale: "fa",
      items: [
        {
          content_key: "home.header.title",
          content_value: "خانه موسیقی و فرهنگ موک",
          default_value: "موک",
          screen_id: "home",
          section_id: "home",
        },
        {
          content_key: "events.section.title",
          content_value: "رویدادهای پیش‌رو",
          default_value: "رویدادها",
          screen_id: "events",
          section_id: "events",
        },
      ],
    },
  });
  assert.equal(batchRes.ok, true);
  assert.equal(batchRes.data.count, 2);
  assert.equal(svc.getPersistCalls(), 1);
  assert.equal(
    svc.state.portalConfig.mok_cms_config.textOverrides["home.header.title"],
    "خانه موسیقی و فرهنگ موک"
  );

  // Add English locale override without polluting fa
  const enRes = upsertCmsTexts(svc, {
    auth: ownerAuth,
    nowMs: 1700000001000,
    payload: {
      locale: "en",
      content_key: "home.header.title",
      content_value: "MOK Platform",
    },
  });
  assert.equal(enRes.ok, true);

  const faAll = getPublicCmsTexts(svc, { locale: "fa" });
  assert.equal(faAll.ok, true);
  assert.equal(faAll.data.total, 2);
  assert.equal(faAll.data.texts["home.header.title"], "خانه موسیقی و فرهنگ موک");

  const faFiltered = getPublicCmsTexts(svc, {
    locale: "fa",
    keys: ["events.section.title", "missing.key"],
  });
  assert.equal(faFiltered.data.total, 1);
  assert.equal(faFiltered.data.texts["events.section.title"], "رویدادهای پیش‌رو");

  const enAll = getPublicCmsTexts(svc, { locale: "en" });
  assert.equal(enAll.data.total, 1);
  assert.equal(enAll.data.texts["home.header.title"], "MOK Platform");
});

test("getPublicCmsTextByKey handles found, not found, and invalid key", () => {
  const svc = createMockAuthService();
  upsertCmsTexts(svc, {
    auth: ownerAuth,
    payload: {
      content_key: "organizations.citizens.title",
      content_value: "تشکل شهروندان",
      default_value: "شهروندان",
    },
  });

  const found = getPublicCmsTextByKey(svc, { contentKey: "organizations.citizens.title" });
  assert.equal(found.ok, true);
  assert.equal(found.data.found, true);
  assert.equal(found.data.content_value, "تشکل شهروندان");
  assert.equal(found.data.default_value, "شهروندان");

  const missing = getPublicCmsTextByKey(svc, { contentKey: "nonexistent.key" });
  assert.equal(missing.ok, true);
  assert.equal(missing.data.found, false);
  assert.equal(missing.data.content_value, null);

  const invalid = getPublicCmsTextByKey(svc, { contentKey: "   " });
  assert.equal(invalid.ok, false);
  assert.equal(invalid.status, 400);
});

test("upsertCmsTexts enforces atomic RBAC for scoped admins", () => {
  const svc = createMockAuthService();

  const res = upsertCmsTexts(svc, {
    auth: newsAdminAuth,
    payload: {
      items: [
        {
          content_key: "news.header.title",
          content_value: "تازه‌ترین اخبار",
          screen_id: "news",
          section_id: "news",
        },
        {
          content_key: "home.header.title",
          content_value: "تغییر غیرمجاز",
          screen_id: "home",
          section_id: "home",
        },
      ],
    },
  });
  assert.equal(res.ok, false);
  assert.equal(res.status, 403);
  assert.equal(res.code, "FORBIDDEN_CMS_SCOPE");
  // Atomic: neither key was persisted
  const all = getPublicCmsTexts(svc, { locale: "fa" });
  assert.equal(all.data.total, 0);
});

test("listAdminCmsTexts filters by screen, section, search, and reports rollback status", () => {
  const svc = createMockAuthService();
  upsertCmsTexts(svc, {
    auth: ownerAuth,
    payload: {
      items: [
        {
          content_key: "media.catalog.description",
          content_value: "آرشیو تصویری و صوتی موک",
          screen_id: "media",
          section_id: "media",
        },
        {
          content_key: "home.header.description",
          content_value: "توضیح صفحه اصلی",
          screen_id: "home",
          section_id: "home",
        },
      ],
    },
  });

  assert.equal(listAdminCmsTexts(svc, { auth: unauthenticated }).status, 401);

  const filtered = listAdminCmsTexts(svc, { auth: ownerAuth, screenId: "media", q: "آرشیو" });
  assert.equal(filtered.ok, true);
  assert.equal(filtered.data.total, 1);
  assert.equal(filtered.data.items[0].content_key, "media.catalog.description");
  assert.equal(filtered.data.items[0].can_rollback, true);
  assert.equal(filtered.data.items[0].version_count, 1);
});

test("upsertCmsTexts restores default when empty or restoreDefault flag is true", () => {
  const svc = createMockAuthService();
  upsertCmsTexts(svc, {
    auth: ownerAuth,
    payload: {
      content_key: "home.banner.cta",
      content_value: "شروع کنید",
      default_value: "مشاهده بیشتر",
    },
  });
  const restoreRes = upsertCmsTexts(svc, {
    auth: ownerAuth,
    payload: {
      content_key: "home.banner.cta",
      restoreDefault: true,
    },
  });
  assert.equal(restoreRes.ok, true);
  assert.equal(restoreRes.data.items[0].restored_default, true);
  assert.equal(
    getPublicCmsTextByKey(svc, { contentKey: "home.banner.cta" }).data.found,
    false
  );
});

test("rollbackCmsText restores previous value, reverts first edit to default, and falls back to patchCmsElement audit logs", () => {
  const svc = createMockAuthService();

  // Case 1: no history -> 404
  const noHist = rollbackCmsText(svc, { auth: ownerAuth, contentKey: "missing.key" });
  assert.equal(noHist.ok, false);
  assert.equal(noHist.status, 404);
  assert.equal(noHist.code, "NO_PREVIOUS_VERSION");

  // Case 2: edit v1 -> edit v2 -> rollback to v1
  upsertCmsTexts(svc, {
    auth: ownerAuth,
    nowMs: 1000,
    payload: { content_key: "events.section.title", content_value: "نسخه یک", screen_id: "events", section_id: "events" },
  });
  upsertCmsTexts(svc, {
    auth: ownerAuth,
    nowMs: 2000,
    payload: { content_key: "events.section.title", content_value: "نسخه دو", screen_id: "events", section_id: "events" },
  });

  // Unauthorized scoped admin cannot rollback outside scope
  const forbidden = rollbackCmsText(svc, { auth: newsAdminAuth, contentKey: "events.section.title" });
  assert.equal(forbidden.ok, false);
  assert.equal(forbidden.status, 403);

  const rb1 = rollbackCmsText(svc, { auth: ownerAuth, contentKey: "events.section.title", nowMs: 3000 });
  assert.equal(rb1.ok, true);
  assert.equal(rb1.data.previous_value, "نسخه دو");
  assert.equal(rb1.data.restored_value, "نسخه یک");
  assert.equal(
    getPublicCmsTextByKey(svc, { contentKey: "events.section.title" }).data.content_value,
    "نسخه یک"
  );

  // Case 3: single edit -> rollback reverts to null (default)
  upsertCmsTexts(svc, {
    auth: ownerAuth,
    nowMs: 4000,
    payload: { content_key: "home.subtitle", content_value: "زیرعنوان جدید" },
  });
  const rb2 = rollbackCmsText(svc, { auth: ownerAuth, contentKey: "home.subtitle", nowMs: 5000 });
  assert.equal(rb2.ok, true);
  assert.equal(rb2.data.restored_value, null);
  assert.equal(getPublicCmsTextByKey(svc, { contentKey: "home.subtitle" }).data.found, false);

  // Case 4: fallback to audit logs written by patchCmsElement
  const patchRes = patchCmsElement(svc, {
    auth: ownerAuth,
    payload: {
      element_id: "news_banner",
      text_key: "news.banner.title",
      customized_value: "ویرایش از مسیر قدیمی",
      screen_id: "news",
      section_id: "news",
    },
  });
  assert.equal(patchRes.ok, true);
  const rbLegacy = rollbackCmsText(svc, { auth: ownerAuth, contentKey: "news.banner.title" });
  assert.equal(rbLegacy.ok, true);
  assert.equal(rbLegacy.data.restored_value, null);

  const history = getCmsAuditHistory(svc, { auth: ownerAuth, elementId: "events.section.title" });
  assert.equal(history.ok, true);
  assert.ok(history.data.logs.some((entry) => entry.action === "ROLLBACK_TEXT"));
});
