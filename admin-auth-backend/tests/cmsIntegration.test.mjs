import test from "node:test";
import assert from "node:assert/strict";
import moduleApi, { createRequire } from "node:module";

const require = createRequire(import.meta.url);
try {
  require.resolve("bcryptjs");
} catch {
  if (typeof moduleApi.registerHooks === "function") {
    moduleApi.registerHooks({
      resolve(specifier, context, nextResolve) {
        if (specifier === "bcryptjs") {
          return {
            url: "data:text/javascript,export default { hashSync:()=>'', compareSync:()=>false };",
            shortCircuit: true,
          };
        }
        return nextResolve(specifier, context);
      },
    });
  }
}

const cmsModule = await import("../src/cmsElementModule.mjs");

const {
  resolveCmsElementScope,
  upsertCmsTexts,
  getPublicCmsTexts,
  rollbackCmsText,
} = cmsModule;

function createMockAuthService() {
  let persistCount = 0;
  return {
    state: {
      portalConfig: {},
    },
    _persist() {
      persistCount += 1;
    },
    getPersistCount() {
      return persistCount;
    },
  };
}

const OWNER_AUTH = {
  ok: true,
  admin: {
    id: "admin_owner",
    username: "owner",
    displayName: "مدیر کل",
    role: "Owner",
    permissions: ["ALL"],
  },
};

const LIMITED_NEWS_ADMIN_AUTH = {
  ok: true,
  admin: {
    id: "admin_news",
    username: "news_editor",
    displayName: "دبیر خبر",
    role: "Editor",
    permissions: ["NEWS"],
    managedSections: ["news"],
  },
};

test("resolveCmsElementScope maps user_data_hub and oun_ba_man keys accurately", () => {
  const hubScope = resolveCmsElementScope({ textKey: "screen.user_data_hub.txt_1a2b3c4d5e" });
  assert.equal(hubScope.module_id, "mok");
  assert.equal(hubScope.section_id, "profile");
  assert.equal(hubScope.subsection_id, "user-data-hub");
  assert.equal(hubScope.screen_id, "user_data_hub");

  const obmScope = resolveCmsElementScope({ textKey: "screen.oun_ba_man.txt_9f8e7d6c5b" });
  assert.equal(obmScope.module_id, "mok");
  assert.equal(obmScope.section_id, "events");
  assert.equal(obmScope.subsection_id, "oun-ba-man");
  assert.equal(obmScope.screen_id, "oun_ba_man");

  const liveHallsScope = resolveCmsElementScope({ textKey: "screen.halls_live.txt_0123456789" });
  assert.equal(liveHallsScope.module_id, "mok");
  assert.equal(liveHallsScope.section_id, "spaces");
  assert.equal(liveHallsScope.subsection_id, "halls");
  assert.equal(liveHallsScope.screen_id, "performance_halls");
});

test("upsertCmsTexts enforces authentication and atomic per-scope RBAC", () => {
  const svc = createMockAuthService();

  // Unauthenticated caller -> 401
  const unauth = upsertCmsTexts(svc, {
    auth: { ok: false, admin: null },
    payload: {
      locale: "fa",
      items: [{ content_key: "screen.user_data_hub.txt_1111111111", content_value: "ویرایش" }],
    },
  });
  assert.equal(unauth.ok, false);
  assert.equal(unauth.status, 401);

  // Scoped news admin trying to edit profile/user_data_hub -> 403 and zero writes
  const forbidden = upsertCmsTexts(svc, {
    auth: LIMITED_NEWS_ADMIN_AUTH,
    payload: {
      locale: "fa",
      items: [
        { content_key: "screen.news.txt_aaaaaaaaaa", content_value: "تیتر جدید" },
        { content_key: "screen.user_data_hub.txt_bbbbbbbbbb", content_value: "متن غیرمجاز" },
      ],
    },
  });
  assert.equal(forbidden.ok, false);
  assert.equal(forbidden.status, 403);
  assert.equal(svc.getPersistCount(), 0);
  const pubAfterForbidden = getPublicCmsTexts(svc, { locale: "fa" });
  assert.equal(pubAfterForbidden.data.total, 0);
});

test("upsertCmsTexts creates, updates in-place without duplicates, serves public API, and rolls back", () => {
  const svc = createMockAuthService();
  const hubKey = "screen.user_data_hub.txt_1234567890";
  const obmKey = "screen.oun_ba_man.txt_abcdef1234";
  const missingKey = "screen.user_data_hub.txt_0000000000";

  // Initial create
  const createRes = upsertCmsTexts(svc, {
    auth: OWNER_AUTH,
    nowMs: 1_700_000_001_000,
    payload: {
      locale: "fa",
      items: [
        {
          content_key: hubKey,
          content_value: "داده‌های کاربران — نمای زنده",
          default_value: "داده‌های کاربران در یک نگاه",
          screen_id: "user_data_hub",
          element_type: "TITLE",
        },
        {
          content_key: obmKey,
          content_value: "من این نیازمندی را بر عهده می‌گیرم",
          default_value: "من این نیازمندی را به عهده می‌گیرم",
          screen_id: "oun_ba_man",
          element_type: "BUTTON_LABEL",
        },
      ],
    },
  });
  assert.equal(createRes.ok, true);
  assert.equal(createRes.status, 200);
  assert.equal(createRes.data.count, 2);

  // Update same key in place (no duplicate entries)
  const updateRes = upsertCmsTexts(svc, {
    auth: OWNER_AUTH,
    nowMs: 1_700_000_002_000,
    payload: {
      locale: "fa",
      items: [
        {
          content_key: hubKey,
          content_value: "مرکز داده‌های کاربران MOK",
          default_value: "داده‌های کاربران در یک نگاه",
          screen_id: "user_data_hub",
          element_type: "TITLE",
        },
      ],
    },
  });
  assert.equal(updateRes.ok, true);

  // Public API returns latest text overrides & omits missing keys cleanly
  const pubAll = getPublicCmsTexts(svc, { locale: "fa" });
  assert.equal(pubAll.ok, true);
  assert.equal(pubAll.data.total, 2);
  assert.equal(pubAll.data.texts[hubKey], "مرکز داده‌های کاربران MOK");
  assert.equal(pubAll.data.texts[obmKey], "من این نیازمندی را بر عهده می‌گیرم");
  assert.equal(Object.prototype.hasOwnProperty.call(pubAll.data.texts, missingKey), false);

  // Rollback restores previous value cleanly
  const rbRes = rollbackCmsText(svc, {
    auth: OWNER_AUTH,
    contentKey: hubKey,
    locale: "fa",
    nowMs: 1_700_000_003_000,
  });
  assert.equal(rbRes.ok, true);
  const pubAfterRb = getPublicCmsTexts(svc, { locale: "fa", keys: [hubKey] });
  assert.equal(pubAfterRb.data.texts[hubKey], "داده‌های کاربران — نمای زنده");
});

test("invalid CMS keys are rejected safely", () => {
  const svc = createMockAuthService();
  const bad = upsertCmsTexts(svc, {
    auth: OWNER_AUTH,
    payload: {
      locale: "fa",
      items: [{ content_key: "bad key with spaces;DROP TABLE", content_value: "x" }],
    },
  });
  assert.equal(bad.ok, false);
  assert.equal(bad.status, 400);
  assert.equal(bad.code, "INVALID_CONTENT_KEY");
});
