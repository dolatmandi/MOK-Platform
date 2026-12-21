import test from "node:test";
import assert from "node:assert/strict";
import {
  buildCityNeedApplicantContext,
  buildOunBaManStatePayload,
  createOunBaManComment,
  createOunBaManSubmittedNeed,
  ensureOunBaManStore,
  listOunBaManSubmittedNeeds,
  updateOunBaManSubmittedNeed,
} from "../src/ounBaManModule.mjs";

function makeBaseState() {
  return {
    portalConfig: {},
    users: {
      "09121112233": {
        userId: "usr_registered_1",
        firstName: "سارا",
        lastName: "احمدی",
        fullName: "سارا احمدی",
        phone: "09121112233",
        city: "کرمانشاه",
        primaryInstrument: "تار",
        createdAt: "2025-01-10T08:00:00.000Z",
      },
    },
    sectionMemberships: [
      {
        id: "sm_1",
        userId: "usr_registered_1",
        sectionType: "CLUB",
        sectionTitle: "باشگاه سنتی",
        status: "ACTIVE",
        createdAt: "2025-02-01T10:00:00.000Z",
      },
    ],
    orgMemberships: [],
    unifiedMembershipRequests: [],
    chairRegistrations: [
      {
        id: "cr_1",
        userId: "usr_registered_1",
        chairId: "chair_1",
        proposedTopic: "بررسی موسیقی مقامی",
        status: "PENDING",
        createdAt: "2025-03-01T10:00:00.000Z",
      },
    ],
    requests: [
      {
        id: "req_1",
        userId: "usr_registered_1",
        isGuest: false,
        requestType: "CONTACT",
        subject: "پیشنهاد کارگاه آموزشی",
        status: "NEW",
        createdAt: "2025-04-01T10:00:00.000Z",
      },
      {
        id: "req_guest_should_not_leak",
        userId: "usr_registered_1",
        isGuest: true,
        requestType: "CLUB_MEMBERSHIP",
        subject: "Guest record",
        status: "NEW",
        createdAt: "2025-04-02T10:00:00.000Z",
      },
    ],
  };
}

test("guest can submit city music need without account and proposedSolution is optional", () => {
  const state = makeBaseState();
  const res = createOunBaManSubmittedNeed(
    state,
    {
      firstName: "علی",
      lastName: "رضایی",
      phone: "۰۹۱۸۳۳۳۴۴۵۵",
      title: "کمبود سالن تمرین آکوستیک",
      description: "در محله مرکزی کرمانشاه فضای تمرین مناسب گروه‌های جوان وجود ندارد.",
      proposedSolution: "",
    },
    { actorUser: null, clientIp: "10.0.0.1", rateMap: new Map(), nowMs: 1_700_000_000_000 }
  );

  assert.equal(res.ok, true);
  assert.equal(res.status, 201);
  assert.equal(res.data.need.isGuest, true);
  assert.equal(res.data.need.statusKey, "NEW");
  assert.equal(state.ounBaMan.submittedNeeds.length, 1);
  assert.equal(state.ounBaMan.submittedNeeds[0].phone, "09183334455");
  assert.equal(state.ounBaMan.submittedNeeds[0].userId, "");
  assert.equal(state.ounBaMan.submittedNeeds[0].proposedSolution, "");
});

test("rejects missing fields, invalid mobile, and fake placeholder guest names", () => {
  const state = makeBaseState();
  const nowMs = 1_700_000_000_000;

  assert.equal(
    createOunBaManSubmittedNeed(
      state,
      { firstName: "مهمان", lastName: "MOK", phone: "09123456789", title: "عنوان تست", description: "شرح کامل تست نیازمندی" },
      { nowMs }
    ).ok,
    false
  );
  assert.equal(
    createOunBaManSubmittedNeed(
      state,
      { firstName: "مهدی", lastName: "کریمی", phone: "12345", title: "عنوان تست", description: "شرح کامل تست نیازمندی" },
      { nowMs }
    ).ok,
    false
  );
  assert.equal(
    createOunBaManSubmittedNeed(
      state,
      { firstName: "مهدی", lastName: "کریمی", phone: "09123456789", title: "آ", description: "شرح کامل تست نیازمندی" },
      { nowMs }
    ).ok,
    false
  );
  assert.equal(
    createOunBaManSubmittedNeed(
      state,
      { firstName: "مهدی", lastName: "کریمی", phone: "09123456789", title: "عنوان معتبر", description: "کم" },
      { nowMs }
    ).ok,
    false
  );
  assert.equal(state.ounBaMan.submittedNeeds.length, 0);
});

test("prevents duplicate submissions via idempotencyKey and 60s content check, and enforces rate limit", () => {
  const state = makeBaseState();
  const rateMap = new Map();
  const nowMs = 1_700_000_000_000;

  const first = createOunBaManSubmittedNeed(
    state,
    {
      firstName: "نازنین",
      lastName: "شریفی",
      phone: "09125556677",
      title: "کمبود مدرس سازهای بومی",
      description: "نیاز به آموزش سیستماتیک تنبور برای نوجوانان در شهر.",
      idempotencyKey: "key_1",
    },
    { clientIp: "10.0.0.9", rateMap, nowMs }
  );
  assert.equal(first.ok, true);
  assert.equal(first.status, 201);

  // Same idempotencyKey returns deduplicated without inserting second record
  const idem = createOunBaManSubmittedNeed(
    state,
    {
      firstName: "نازنین",
      lastName: "شریفی",
      phone: "09125556677",
      title: "کمبود مدرس سازهای بومی",
      description: "نیاز به آموزش سیستماتیک تنبور برای نوجوانان در شهر.",
      idempotencyKey: "key_1",
    },
    { clientIp: "10.0.0.9", rateMap, nowMs: nowMs + 500 }
  );
  assert.equal(idem.ok, true);
  assert.equal(idem.data.deduplicated, true);
  assert.equal(state.ounBaMan.submittedNeeds.length, 1);

  // Different idempotencyKey with identical content within 60s -> 409
  const dup = createOunBaManSubmittedNeed(
    state,
    {
      firstName: "نازنین",
      lastName: "شریفی",
      phone: "09125556677",
      title: "کمبود مدرس سازهای بومی",
      description: "نیاز به آموزش سیستماتیک تنبور برای نوجوانان در شهر.",
      idempotencyKey: "key_2",
    },
    { clientIp: "10.0.0.9", rateMap, nowMs: nowMs + 1000 }
  );
  assert.equal(dup.ok, false);
  assert.equal(dup.status, 409);

  // Rate limit triggers at 21st distinct submission within window
  for (let i = 0; i < 19; i++) {
    const r = createOunBaManSubmittedNeed(
      state,
      {
        firstName: "کاربر",
        lastName: "آزمایشی",
        phone: "09125556677",
        title: `نیازمندی شماره ${i}`,
        description: `شرح کامل نیازمندی شماره ${i} برای تست محدودیت.`,
      },
      { clientIp: "10.0.0.9", rateMap, nowMs: nowMs + 2000 + i }
    );
    assert.equal(r.ok, true);
  }
  const blocked = createOunBaManSubmittedNeed(
    state,
    {
      firstName: "کاربر",
      lastName: "آزمایشی",
      phone: "09125556677",
      title: "نیازمندی اضافه",
      description: "این درخواست باید محدود شود.",
    },
    { clientIp: "10.0.0.9", rateMap, nowMs: nowMs + 5000 }
  );
  assert.equal(blocked.ok, false);
  assert.equal(blocked.status, 429);
});

test("non-admin payload never exposes submittedNeeds or PII; admin receives real applicant history only", () => {
  const state = makeBaseState();
  const nowMs = 1_700_000_000_000;

  // Registered user submission
  createOunBaManSubmittedNeed(
    state,
    {
      firstName: "سارا",
      lastName: "احمدی",
      phone: "09121112233",
      title: "نیاز به استودیو ضبط محلی",
      description: "برای ضبط آثار گروه‌های بومی استودیوی استاندارد نیاز است.",
      proposedSolution: "آماده همکاری در صدابرداری و تنظیم هستم.",
    },
    { actorUser: state.users["09121112233"], nowMs }
  );

  // Guest submission
  createOunBaManSubmittedNeed(
    state,
    {
      firstName: "امیر",
      lastName: "حسینی",
      phone: "09187778899",
      title: "کمبود ساز کوبه‌ای در مراکز آموزشی",
      description: "هنرجویان به دف و تنبک استاندارد دسترسی ندارند.",
    },
    { actorUser: null, nowMs: nowMs + 10_000 }
  );

  // Public / non-admin state payload must leak ZERO submitted needs
  const publicPayload = buildOunBaManStatePayload(state, { isAdmin: false, actorUserId: "usr_registered_1", nowMs });
  assert.deepEqual(publicPayload.submittedNeeds, []);
  assert.equal(publicPayload.totalSubmittedNeedsCount, 0);
  assert.equal(publicPayload.newSubmittedNeedsCount, 0);

  // Admin state payload receives full items + real applicant history
  const adminPayload = buildOunBaManStatePayload(state, { isAdmin: true, nowMs });
  assert.equal(adminPayload.submittedNeeds.length, 2);
  assert.equal(adminPayload.totalSubmittedNeedsCount, 2);
  assert.equal(adminPayload.newSubmittedNeedsCount, 2);

  const guestItem = adminPayload.submittedNeeds.find((x) => x.isGuest);
  assert.equal(guestItem.applicantContext.hasAccount, false);
  assert.equal(guestItem.applicantContext.memberships.length, 0);
  assert.equal(guestItem.applicantContext.participations.length, 0);
  assert.equal(guestItem.applicantContext.previousRequests.length, 0);

  const regItem = adminPayload.submittedNeeds.find((x) => !x.isGuest);
  assert.equal(regItem.applicantContext.hasAccount, true);
  assert.equal(regItem.applicantContext.city, "کرمانشاه");
  assert.equal(regItem.applicantContext.primaryInstrument, "تار");
  assert.equal(regItem.applicantContext.memberships.length, 1);
  assert.equal(regItem.applicantContext.memberships[0].title, "باشگاه سنتی");
  assert.equal(regItem.applicantContext.participations.length, 1);
  assert.equal(regItem.applicantContext.previousRequests.length, 1);
  assert.equal(regItem.applicantContext.previousRequests[0].id, "req_1");

  // Sorting asc/desc and filtering by status + status updates + history
  const upd = updateOunBaManSubmittedNeed(
    state,
    regItem.id,
    { statusKey: "REVIEWING", adminNotes: "در حال بررسی با کارشناس مربوطه" },
    { admin: { username: "owner", displayName: "مدیر کل" }, nowMs: nowMs + 20_000 }
  );
  assert.equal(upd.ok, true);
  assert.equal(upd.data.need.statusKey, "REVIEWING");
  assert.equal(upd.data.need.statusHistory.length, 2);

  const filtered = listOunBaManSubmittedNeeds(state, { statusKey: "REVIEWING", sortOrder: "desc", nowMs });
  assert.equal(filtered.items.length, 1);
  assert.equal(filtered.items[0].id, regItem.id);
  assert.equal(filtered.newCount, 1);

  const sortedAsc = listOunBaManSubmittedNeeds(state, { sortOrder: "asc", nowMs });
  assert.equal(sortedAsc.items[0].id, regItem.id);
  assert.equal(sortedAsc.items[1].id, guestItem.id);
});

test("legacy comments remain untouched when submittedNeeds are created (zero data loss) and survive JSON persistence", () => {
  const state = makeBaseState();
  const cRes = createOunBaManComment(
    state,
    { authorName: "رضا", title: "دیدگاه قدیمی", statement: "این دیدگاه نباید حذف شود." },
    { nowMs: 1_700_000_000_000 }
  );
  assert.equal(cRes.ok, true);

  createOunBaManSubmittedNeed(
    state,
    {
      firstName: "مریم",
      lastName: "قاسمی",
      phone: "09129990011",
      title: "کمبود نورپردازی سالن اجرا",
      description: "سیستم نورپردازی سالن شهر نیاز به به‌روزرسانی دارد.",
    },
    { nowMs: 1_700_000_050_000 }
  );

  // Simulate full server restart persistence roundtrip
  const reloaded = JSON.parse(JSON.stringify(state));
  ensureOunBaManStore(reloaded);
  assert.equal(reloaded.ounBaMan.comments.length, 1);
  assert.equal(reloaded.ounBaMan.comments[0].title, "دیدگاه قدیمی");
  assert.equal(reloaded.ounBaMan.submittedNeeds.length, 1);
  assert.equal(reloaded.ounBaMan.submittedNeeds[0].title, "کمبود نورپردازی سالن اجرا");
  assert.equal(buildCityNeedApplicantContext(reloaded, reloaded.ounBaMan.submittedNeeds[0]).hasAccount, false);
});

test("authenticated user's previous city needs appear in applicantContext.previousRequests excluding current record", () => {
  const state = makeBaseState();
  const actor = state.users["09121112233"];
  const nowMs = 1_700_100_000_000;

  const first = createOunBaManSubmittedNeed(
    state,
    {
      firstName: "سارا",
      lastName: "احمدی",
      phone: "09121112233",
      title: "کمبود میکروفون کاندنسر",
      description: "برای ضبط سازهای زهی به میکروفون مناسب نیاز است.",
    },
    { actorUser: actor, nowMs }
  );
  const second = createOunBaManSubmittedNeed(
    state,
    {
      firstName: "سارا",
      lastName: "احمدی",
      phone: "09121112233",
      title: "نیاز به کارگاه صدابرداری",
      description: "برگزاری کارگاه تخصصی صدابرداری صحنه در کرمانشاه.",
    },
    { actorUser: actor, nowMs: nowMs + 10_000 }
  );
  assert.equal(first.ok, true);
  assert.equal(second.ok, true);

  const storedSecond = state.ounBaMan.submittedNeeds.find((n) => n.id === second.data.need.id);
  const ctxSecond = buildCityNeedApplicantContext(state, storedSecond);
  assert.equal(ctxSecond.hasAccount, true);
  const prevCityNeeds = ctxSecond.previousRequests.filter((r) => r.type === "OUN_BA_MAN_CITY_NEED");
  assert.equal(prevCityNeeds.length, 1);
  assert.equal(prevCityNeeds[0].id, first.data.need.id);
  assert.equal(prevCityNeeds[0].title, "کمبود میکروفون کاندنسر");
});

