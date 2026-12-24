import test from "node:test";
import assert from "node:assert/strict";
import {
  buildOunBaManStatePayload,
  getOunBaManNeedDetail,
  listOunBaManNeedsQuery,
  listOunBaManParticipationsQuery,
  submitOunBaManParticipation,
  updateOunBaManParticipation,
  upsertOunBaManNeed,
} from "../src/ounBaManModule.mjs";
import {
  buildUserDataHubDashboard,
  buildUserDataHubDossier,
  canAccessUserDataHub,
  exportUserDataHubXlsx,
  queryUserDataHubSection,
  queryUserDataHubUsers,
  recordUserDataHubAudit,
  stripFinancialFields,
} from "../src/userDataHubModule.mjs";

function makeState() {
  return {
    users: {
      u_1: {
        userId: "u_1",
        firstName: "سارا",
        lastName: "محمدی",
        fullName: "سارا محمدی",
        phone: "09121112233",
        city: "کرمانشاه",
        primaryInstrument: "تار",
        role: "USER",
        angelsStatus: "APPROVED",
        organizationId: "org_uni",
        createdAt: "2026-12-01T10:00:00Z",
        lastActiveAt: new Date().toISOString(),
      },
      u_2: {
        userId: "u_2",
        firstName: "رضا",
        lastName: "کریمی",
        fullName: "رضا کریمی",
        phone: "09124445566",
        city: "تهران",
        primaryInstrument: "کمانچه",
        role: "USER",
        angelsStatus: "NONE",
        createdAt: "2026-12-10T10:00:00Z",
        lastActiveAt: new Date().toISOString(),
      },
    },
    admins: {},
    cmsItems: {
      organizations: [{ id: "org_uni", name: "تشکل دانشجویی موسیقی" }],
      houses: [],
      clubs: [],
      venues: [],
    },
    sectionMemberships: [
      {
        id: "sm_1",
        userId: "u_1",
        userPhone: "09121112233",
        sectionType: "ORGANIZATION",
        sectionId: "org_uni",
        sectionTitle: "تشکل دانشجویی موسیقی",
        status: "ACTIVE",
        createdAt: "2026-12-02T10:00:00Z",
      },
      {
        id: "sm_2",
        userId: "u_1",
        userPhone: "09121112233",
        sectionType: "CLUB",
        sectionId: "club_rock",
        sectionTitle: "کلوب موسیقی مدرن",
        status: "PENDING",
        createdAt: "2026-12-03T10:00:00Z",
      },
    ],
    orgMemberships: [],
    unifiedMembershipRequests: [],
    btmoNetwork: {
      subscriptions: [
        {
          id: "sub_1",
          userId: "u_1",
          phone: "09121112233",
          entityTitle: "اشتراک فردی BTMO",
          status: "ACTIVE",
          startAtMs: Date.now() - 86_400_000,
          endAtMs: Date.now() + 20 * 86_400_000,
          priceToman: 500000,
          paymentTrackingCode: "TRK-SECRET-999",
          gatewayRefId: "ZP-12345",
        },
      ],
    },
    chairRegistrations: [
      { id: "ch_1", userId: "u_1", fullName: "سارا محمدی", eventTitle: "کرسی آزاداندیشی موسیقی", status: "NEW", createdAt: new Date().toISOString() },
    ],
    socialEventRegistrations: [],
    eventPerformerApplications: [],
    groupProductions: [],
    requests: [
      { id: "req_1", userId: "u_2", userName: "رضا کریمی", requestType: "AMBASSADOR", targetTitle: "درخواست سفیر", status: "NEW", createdAt: new Date().toISOString() },
    ],
    tickets: [],
    suggestions: [],
    atlasRestrictedIdentities: [],
    musicHallFollowers: [],
    musicHallGuests: [],
    musicHallComments: [],
    audioRoomParticipants: [],
    liveVideoParticipants: [],
    chatMessages: [],
    auditLogs: [],
    portalConfig: {},
  };
}

const OWNER_AUTH = { ok: true, audience: "admin", admin: { id: "a_owner", username: "owner", role: "Owner", isRevoked: false } };
const ADMIN_AUTH = { ok: true, audience: "admin", admin: { id: "a_senior", username: "senior", role: "Admin", isRevoked: false } };
const ORG_MGR_AUTH = { ok: true, audience: "admin", admin: { id: "a_mgr", username: "mgr", role: "Org Manager", isRevoked: false } };
const CONTENT_MGR_AUTH = { ok: true, audience: "admin", admin: { id: "a_cnt", username: "cnt", role: "Content Manager", isRevoked: false } };
const USER_AUTH = { ok: true, audience: "user", user: { userId: "u_1" } };

test("On Ba Man: validates all 4 content types and rejects missing required media", () => {
  const state = makeState();

  // IMAGE requires image, NO video
  const badImg = upsertOunBaManNeed(state, { title: "نیازمندی تصویری", contentType: "IMAGE", description: "توضیح کامل نیازمندی تصویری" }, 1000, { admin: OWNER_AUTH.admin });
  assert.equal(badImg.ok, false);
  assert.equal(badImg.code, "IMAGE_REQUIRED");

  const goodImg = upsertOunBaManNeed(state, {
    title: "نیازمندی تصویری معتبر",
    contentType: "IMAGE",
    coverImageUrl: "https://example.com/cover.jpg",
    description: "توضیح کامل نیازمندی تصویری",
    urgencyLevel: "URGENT",
    publicationStatus: "PUBLISHED",
  }, 1000, { admin: OWNER_AUTH.admin });
  assert.equal(goodImg.ok, true);
  assert.equal(goodImg.data.need.contentType, "IMAGE");
  assert.equal(goodImg.data.need.urgencyLevel, "URGENT");

  // VIDEO requires videoUrl
  const badVid = upsertOunBaManNeed(state, { title: "نیازمندی ویدیویی", contentType: "VIDEO", description: "توضیح ویدیو" }, 2000, { admin: OWNER_AUTH.admin });
  assert.equal(badVid.ok, false);
  assert.equal(badVid.code, "VIDEO_REQUIRED");

  // TEXT requires NO media
  const goodText = upsertOunBaManNeed(state, {
    title: "نیازمندی متنی",
    contentType: "TEXT",
    description: "این یک نیازمندی متنی بدون نیاز به تصویر یا ویدیو است.",
    publicationStatus: "PUBLISHED",
  }, 3000, { admin: OWNER_AUTH.admin });
  assert.equal(goodText.ok, true);
  assert.equal(goodText.data.need.contentType, "TEXT");

  // GALLERY requires at least 2 images
  const badGal = upsertOunBaManNeed(state, {
    title: "گالری ناقص",
    contentType: "GALLERY",
    imageUrls: ["https://example.com/one.jpg"],
  }, 4000, { admin: OWNER_AUTH.admin });
  assert.equal(badGal.ok, false);
  assert.equal(badGal.code, "GALLERY_MIN_IMAGES");

  const goodGal = upsertOunBaManNeed(state, {
    title: "گالری کامل",
    contentType: "GALLERY",
    mediaItems: [
      { url: "https://example.com/1.jpg", caption: "تصویر اول", order: 0, isFeatured: true },
      { url: "https://example.com/2.jpg", caption: "تصویر دوم", order: 1 },
    ],
    publicationStatus: "DRAFT",
  }, 5000, { admin: OWNER_AUTH.admin });
  assert.equal(goodGal.ok, true);
  assert.equal(goodGal.data.need.mediaItems.length, 2);

  // DRAFT hidden from regular users, visible to admin
  const publicList = listOunBaManNeedsQuery(state, {}, { isAdmin: false });
  assert.equal(publicList.total, 2);
  const adminList = listOunBaManNeedsQuery(state, {}, { isAdmin: true });
  assert.equal(adminList.total, 3);

  // View counter increments on non-admin detail fetch
  const det1 = getOunBaManNeedDetail(state, goodImg.data.need.id, { isAdmin: false, incrementView: true });
  assert.equal(det1.data.need.viewCount, 1);

  // Sort by most_viewed puts goodImg first
  const byViews = listOunBaManNeedsQuery(state, { sort: "most_viewed" }, { isAdmin: false });
  assert.equal(byViews.items[0].id, goodImg.data.need.id);
});

test("On Ba Man: persists promo, invitation, video metadata, and validates linkedNeedId", () => {
  const state = makeState();
  const baseNeed = upsertOunBaManNeed(state, {
    title: "تأمین ساز تار برای هنرآموزان",
    contentType: "TEXT",
    description: "نیازمند دو عدد ساز تار آموزشی سالم برای کلاس رایگان هستیم.",
    publicationStatus: "PUBLISHED",
  }, 1000, { admin: OWNER_AUTH.admin });
  assert.equal(baseNeed.ok, true);
  const baseId = baseNeed.data.need.id;

  // Reject nonexistent linkedNeedId
  const invalidLink = upsertOunBaManNeed(state, {
    title: "آگهی با لینک نامعتبر",
    contentType: "TEXT",
    description: "توضیح تست برای لینک نیازمندی نامعتبر",
    linkedNeedId: "non_existent_need_id",
  }, 1500, { admin: OWNER_AUTH.admin });
  assert.equal(invalidLink.ok, false);
  assert.equal(invalidLink.status, 400);
  assert.equal(invalidLink.code, "LINKED_NEED_NOT_FOUND");

  // Valid video ad with promoText, invitationText, video metadata, and linkedNeedId
  const videoAd = upsertOunBaManNeed(state, {
    title: "فراخوان ویدیویی تأمین ساز",
    contentType: "VIDEO",
    description: "توضیح کامل آگهی ویدیویی پویش اون با من.",
    promoText: "با یک حرکت کوچک یک استعداد را روشن کنید",
    invitationText: "دعوت از هنردوستان و آموزشگاه‌های کرمانشاه",
    videoUrl: "https://example.com/call.mp4",
    videoTitle: "گزارش نیاز فوری کلاس تار",
    videoDescription: "توضیحات کامل ویدیوی فراخوان پویش اون با من",
    videoCoverUrl: "https://example.com/call-cover.jpg",
    linkedNeedId: baseId,
    publicationStatus: "PUBLISHED",
  }, 2000, { admin: OWNER_AUTH.admin });
  assert.equal(videoAd.ok, true);
  const saved = videoAd.data.need;
  assert.equal(saved.promoText, "با یک حرکت کوچک یک استعداد را روشن کنید");
  assert.equal(saved.invitationText, "دعوت از هنردوستان و آموزشگاه‌های کرمانشاه");
  assert.equal(saved.videoTitle, "گزارش نیاز فوری کلاس تار");
  assert.equal(saved.videoDescription, "توضیحات کامل ویدیوی فراخوان پویش اون با من");
  assert.equal(saved.videoCoverUrl, "https://example.com/call-cover.jpg");
  assert.equal(saved.linkedNeedId, baseId);
  assert.equal(saved.linkedNeedTitle, "تأمین ساز تار برای هنرآموزان");

  // Self-linking is cleared safely without crashing
  const selfLink = upsertOunBaManNeed(state, {
    id: saved.id,
    title: saved.title,
    contentType: "VIDEO",
    videoUrl: saved.videoUrl,
    linkedNeedId: saved.id,
  }, 2500, { admin: OWNER_AUTH.admin });
  assert.equal(selfLink.ok, true);
  assert.equal(selfLink.data.need.linkedNeedId, "");
  assert.equal(selfLink.data.need.linkedNeedTitle, "");
});

test("On Ba Man: short guest/user participation (NO OTP), safe linking, dedup, 7 specialist statuses, internalNotes isolation", () => {
  const state = makeState();
  const needRes = upsertOunBaManNeed(state, {
    title: "تأمین تجهیزات آموزشگاه",
    contentType: "TEXT",
    description: "نیازمند تأمین چند ساز آموزشی برای هنرجویان نوجوان هستیم.",
    totalCapacity: 2,
    publicationStatus: "PUBLISHED",
  }, 1000, { admin: OWNER_AUTH.admin });
  const needId = needRes.data.need.id;

  // Guest with phone matching existing user u_1: MUST NOT auto-link or leak account!
  const guestMatch = submitOunBaManParticipation(state, {
    needId,
    firstName: "ناشناس",
    lastName: "تست",
    phone: "09121112233",
    message: "می‌توانم یک گیتار اهدا کنم.",
    idempotencyKey: "idem-1",
  }, { actorUser: null, nowMs: 2000 });
  assert.equal(guestMatch.ok, true);
  assert.equal(guestMatch.data.participation.statusKey, "NEW");
  assert.equal(guestMatch.data.participation.isGuest, true);
  assert.equal(guestMatch.data.participation.linkingStatus, "GUEST_PHONE_MATCH_UNVERIFIED");
  assert.equal(guestMatch.data.participation.applicantUserId, "");

  // Idempotency retry deduplicates cleanly
  const retry = submitOunBaManParticipation(state, {
    needId,
    firstName: "ناشناس",
    lastName: "تست",
    phone: "09121112233",
    idempotencyKey: "idem-1",
  }, { actorUser: null, nowMs: 2100 });
  assert.equal(retry.ok, true);
  assert.equal(retry.data.deduplicated, true);

  // Admin transitions status through specialist workflow with internal note & call outcome
  const pId = guestMatch.data.participation.id;
  const upd = updateOunBaManParticipation(state, pId, {
    statusKey: "CONTACTED",
    assignedSpecialistName: "کارشناس حسینی",
    internalNotes: "یادداشت محرمانه داخلی — نباید به کاربر نمایش داده شود",
    publicResponse: "کارشناس ما با شما تماس گرفت.",
    callOutcome: { outcome: "ANSWERED", note: "قرار ارسال ساز شنبه" },
  }, 3000, { admin: ADMIN_AUTH.admin });
  assert.equal(upd.ok, true);
  assert.equal(upd.data.statusChanged, true);
  assert.equal(upd.data.participation.statusKey, "CONTACTED");
  assert.equal(upd.data.participation.internalNotes.includes("محرمانه"), true);

  // Regular user state MUST strip internalNotes
  const userState = buildOunBaManStatePayload(state, { isAdmin: false, actorUserId: "u_1" });
  assert.equal(userState.participations.length, 0); // unverified guest NOT leaked to u_1

  // Authenticated submission DOES link via persistent userId and strips internalNotes for user
  const authPart = submitOunBaManParticipation(state, {
    needId,
    message: "مشارکت از طریق حساب کاربری",
  }, { actorUser: state.users.u_2, nowMs: 4000 });
  assert.equal(authPart.ok, true);
  assert.equal(authPart.data.participation.applicantUserId, "u_2");
  updateOunBaManParticipation(state, authPart.data.participation.id, {
    statusKey: "IN_PROGRESS",
    internalNotes: "مخفی از رضا",
    publicResponse: "در حال هماهنگی نهایی",
  }, 5000, { admin: OWNER_AUTH.admin });

  const u2State = buildOunBaManStatePayload(state, { isAdmin: false, actorUserId: "u_2" });
  assert.equal(u2State.participations.length, 1);
  assert.equal(u2State.participations[0].internalNotes, "");
  assert.equal(u2State.participations[0].statusKey, "IN_PROGRESS");

  // Search works in admin participations query
  const searched = listOunBaManParticipationsQuery(state, { q: "حسینی" });
  assert.equal(searched.length, 1);
});

test("User Data Hub: strict RBAC, zero financial data, KPIs, filters, dossier, audit, and XLSX export", () => {
  // RBAC matrix
  assert.equal(canAccessUserDataHub(OWNER_AUTH), true);
  assert.equal(canAccessUserDataHub(ADMIN_AUTH), true);
  assert.equal(canAccessUserDataHub(ORG_MGR_AUTH), false);
  assert.equal(canAccessUserDataHub(CONTENT_MGR_AUTH), false);
  assert.equal(canAccessUserDataHub(USER_AUTH), false);
  assert.equal(canAccessUserDataHub(null), false);

  const state = makeState();

  // Dashboard real KPIs & independent unread badges
  const dash = buildUserDataHubDashboard(state, { timeframe: "30d", auth: OWNER_AUTH });
  assert.equal(dash.kpis.totalUsers, 2);
  assert.equal(dash.kpis.goldenAngels, 1);
  assert.equal(dash.kpis.orgMembers, 1);
  assert.equal(dash.kpis.clubMembers, 1);
  assert.equal(dash.kpis.ambassadors, 1);
  assert.equal(dash.sectionCounters.EVENTS, 1);
  assert.equal(dash.sectionCounters.CLUBS, 1);
  assert.equal(dash.sectionCounters.AMBASSADORS, 1);

  // Combinable user filter
  const filtered = queryUserDataHubUsers(state, { sectionKey: "ORGANIZATIONS", orgSubCategory: "UNIVERSITY", subscriptionStatus: "ACTIVE" }, { auth: ADMIN_AUTH });
  assert.equal(filtered.total, 1);
  assert.equal(filtered.items[0].userId, "u_1");

  // Dossier strictly strips ALL financial fields (priceToman, paymentTrackingCode, gatewayRefId)
  const dossier = buildUserDataHubDossier(state, "u_1", { auth: OWNER_AUTH });
  assert.equal(dossier.ok, true);
  const rawJson = JSON.stringify(dossier.data);
  assert.equal(rawJson.includes("priceToman"), false);
  assert.equal(rawJson.includes("paymentTrackingCode"), false);
  assert.equal(rawJson.includes("TRK-SECRET-999"), false);
  assert.equal(rawJson.includes("ZP-12345"), false);
  assert.equal(dossier.data.subscriptions.length, 1);
  assert.equal(dossier.data.organizations.length, 1);
  assert.equal(dossier.data.events.length, 1);

  // Audit log entry
  recordUserDataHubAudit(state, { admin: OWNER_AUTH.admin, action: "VIEW_USER_DOSSIER", section: "DOSSIER", recordId: "u_1", summary: "تست" });
  assert.equal(state.auditLogs.length, 1);

  // XLSX export returns valid ZIP/OOXML buffer (PK magic bytes) respecting filters
  const xlsx = exportUserDataHubXlsx(state, { scope: "USERS", query: { sectionKey: "AMBASSADORS" }, auth: OWNER_AUTH });
  assert.equal(xlsx.ok, true);
  assert.equal(xlsx.data.count, 1);
  assert.equal(xlsx.data.buffer[0], 0x50); // 'P'
  assert.equal(xlsx.data.buffer[1], 0x4b); // 'K'

  // Section query returns real items
  const eventsSec = queryUserDataHubSection(state, "EVENTS", {}, { auth: ADMIN_AUTH });
  assert.equal(eventsSec.total, 1);

  // stripFinancialFields deep safety check
  const cleaned = stripFinancialFields({ ok: true, amount: 1200, nested: { paid: true, paymentId: "x", title: "keep" } });
  assert.deepEqual(cleaned, { ok: true, nested: { title: "keep" } });
});
