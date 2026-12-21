import test from "node:test";
import assert from "node:assert/strict";
import {
  sanitizeSafeHttpUrl,
  sanitizeOunBaManConfig,
  normalizeCampaignStatus,
  ensureOunBaManStore,
  buildOunBaManStatePayload,
  createOunBaManComment,
  moderateOunBaManComment,
  deleteOunBaManComment,
  upsertOunBaManNeed,
  patchOunBaManNeed,
  deleteOunBaManNeed,
  upsertOunBaManVideo,
  patchOunBaManVideo,
  deleteOunBaManVideo,
  submitOunBaManParticipation,
  updateOunBaManParticipation,
  deleteOunBaManParticipation
} from "../src/ounBaManModule.mjs";

function makeBaseState() {
  return {
    portalConfig: {}
  };
}

test("sanitizeSafeHttpUrl allows https, http, and portal media paths, rejects javascript/data", () => {
  assert.equal(sanitizeSafeHttpUrl("https://mok.ir/video.mp4"), "https://mok.ir/video.mp4");
  assert.equal(sanitizeSafeHttpUrl("http://example.com/a"), "http://example.com/a");
  assert.equal(sanitizeSafeHttpUrl("/api/portal/media/file.mp4"), "/api/portal/media/file.mp4");
  assert.equal(sanitizeSafeHttpUrl("javascript:alert(1)"), "");
  assert.equal(sanitizeSafeHttpUrl("data:text/html,<script>"), "");
});

test("sanitizeOunBaManConfig recovers malformed configs with safe defaults", () => {
  const cfg = sanitizeOunBaManConfig({ branches: "not-an-array" });
  assert.equal(cfg.heroTitle, "پویش اون با من");
  assert.ok(Array.isArray(cfg.branches));
  assert.equal(normalizeCampaignStatus("OPEN"), "ACTIVE");
  assert.equal(normalizeCampaignStatus("IN_PROGRESS"), "ACTIVE");
  assert.equal(normalizeCampaignStatus("COMPLETED"), "CLOSED");
  assert.equal(normalizeCampaignStatus("FULL"), "FULL");
  assert.equal(normalizeCampaignStatus("PAUSED"), "PAUSED");
  assert.equal(normalizeCampaignStatus("HIDDEN"), "HIDDEN");
});

test("ensureOunBaManStore migrates legacy portalConfig arrays once without losing data", () => {
  const state = {
    portalConfig: {
      mok_oun_ba_man_viewpoints: [
        {
          id: "legacy_vp_1",
          authorName: "سارا محمدی",
          authorPhone: "09120001111",
          title: "نیاز به سالن تمرین",
          statement: "سالن‌های تمرین گروهی در کرمانشاه کم است.",
          approved: true
        }
      ],
      mok_oun_ba_man_needs: [
        {
          id: "legacy_need_1",
          title: "کمبود نوازنده کمانچه",
          description: "برای گروه شهری",
          statusKey: "OPEN",
          isBandRequirement: true,
          active: true
        }
      ]
    }
  };
  const store = ensureOunBaManStore(state, 1000);
  assert.equal(store.comments.length, 1);
  assert.equal(store.comments[0].authorName, "سارا محمدی");
  assert.equal(store.comments[0].visibility, "VISIBLE");
  assert.equal(store.needs.length, 1);
  assert.equal(store.needs[0].statusKey, "ACTIVE");
  assert.equal(store.needs[0].isBandRequirement, true);

  // Calling again does not duplicate
  const store2 = ensureOunBaManStore(state, 2000);
  assert.equal(store2.comments.length, 1);
  assert.equal(store2.needs.length, 1);
});

test("comments: submit, duplicate protection, hide/restore, reply/edit/delete_reply, permanent delete", () => {
  const state = makeBaseState();
  const res1 = createOunBaManComment(
    state,
    {
      authorName: "علی رضایی",
      authorPhone: "09181234567",
      title: "پیشنهاد تمرین آزاد",
      statement: "برگزاری جلسات هفتگی تمرین آزاد کمک بزرگی می‌کند.",
      idempotencyKey: "key_c1"
    },
    { nowMs: 10_000 }
  );
  assert.equal(res1.ok, true);
  assert.equal(res1.status, 201);
  const c1 = res1.data.comment;
  assert.equal(c1.authorName, "علی رضایی");
  assert.equal(c1.visibility, "VISIBLE");

  // Same idempotencyKey deduplicates safely without duplicating record
  const resDupKey = createOunBaManComment(
    state,
    {
      authorName: "علی رضایی",
      title: "پیشنهاد تمرین آزاد",
      statement: "برگزاری جلسات هفتگی تمرین آزاد کمک بزرگی می‌کند.",
      idempotencyKey: "key_c1"
    },
    { nowMs: 11_000 }
  );
  assert.equal(resDupKey.ok, true);
  assert.equal(resDupKey.data.deduplicated, true);
  assert.equal(resDupKey.data.comment.id, c1.id);
  assert.equal(ensureOunBaManStore(state).comments.length, 1);

  // Same content within 60s without idempotencyKey returns 409 DUPLICATE_COMMENT
  const resDupContent = createOunBaManComment(
    state,
    {
      authorName: "علی رضایی",
      title: "پیشنهاد تمرین آزاد",
      statement: "برگزاری جلسات هفتگی تمرین آزاد کمک بزرگی می‌کند."
    },
    { nowMs: 20_000 }
  );
  assert.equal(resDupContent.ok, false);
  assert.equal(resDupContent.status, 409);
  assert.equal(resDupContent.code, "DUPLICATE_COMMENT");

  // Non-admin view masks authorPhone
  const userView = buildOunBaManStatePayload(state, { isAdmin: false, nowMs: 21_000 });
  assert.equal(userView.comments.length, 1);
  assert.equal(userView.comments[0].authorPhone, "");

  // Admin hide removes from public view without deleting
  const admin = { displayName: "مدیر پویش", username: "owner" };
  assert.equal(moderateOunBaManComment(state, c1.id, { action: "hide" }, { admin, nowMs: 22_000 }).ok, true);
  assert.equal(buildOunBaManStatePayload(state, { isAdmin: false }).comments.length, 0);
  assert.equal(buildOunBaManStatePayload(state, { isAdmin: true }).comments.length, 1);
  assert.equal(buildOunBaManStatePayload(state, { isAdmin: true }).comments[0].visibility, "HIDDEN");

  // Admin restore brings it back
  assert.equal(moderateOunBaManComment(state, c1.id, { action: "restore" }, { admin, nowMs: 23_000 }).ok, true);
  assert.equal(buildOunBaManStatePayload(state, { isAdmin: false }).comments.length, 1);

  // Admin reply, edit_reply, delete_reply
  assert.equal(
    moderateOunBaManComment(state, c1.id, { action: "reply", replyText: "سپاس از پیشنهاد شما" }, { admin, nowMs: 24_000 }).ok,
    true
  );
  let c = buildOunBaManStatePayload(state, { isAdmin: false }).comments[0];
  assert.equal(c.adminReply?.text, "سپاس از پیشنهاد شما");

  assert.equal(
    moderateOunBaManComment(state, c1.id, { action: "edit_reply", replyText: "پاسخ ویرایش‌شده مدیریت" }, { admin, nowMs: 25_000 }).ok,
    true
  );
  c = buildOunBaManStatePayload(state, { isAdmin: false }).comments[0];
  assert.equal(c.adminReply?.text, "پاسخ ویرایش‌شده مدیریت");

  assert.equal(moderateOunBaManComment(state, c1.id, { action: "delete_reply" }, { admin, nowMs: 26_000 }).ok, true);
  c = buildOunBaManStatePayload(state, { isAdmin: false }).comments[0];
  assert.equal(c.adminReply, null);

  // Permanent delete removes from admin & public views
  assert.equal(deleteOunBaManComment(state, c1.id, 27_000).ok, true);
  assert.equal(buildOunBaManStatePayload(state, { isAdmin: true }).comments.length, 0);
});

test("needs, videos, and atomic participation enforce capacity and preserve content when FULL", () => {
  const state = makeBaseState();
  const needRes = upsertOunBaManNeed(
    state,
    {
      title: "تأمین میکروفون استودیویی",
      city: "کرمانشاه",
      category: "تجهیزات",
      description: "برای ضبط گروه‌های جوان شهر",
      requiredSkills: "صدابرداری",
      totalCapacity: 2,
      statusKey: "ACTIVE"
    },
    1_000
  );
  assert.equal(needRes.ok, true);
  const need = needRes.data.need;
  assert.equal(need.totalCapacity, 2);
  assert.equal(need.registeredCount, 0);

  const videoRes = upsertOunBaManVideo(
    state,
    {
      title: "معرفی نیاز ضبط موسیقی کرمانشاه",
      description: "توضیحات کامل ویدیو",
      explanatoryText: "متن توضیحی زیر ویدیو",
      promoText: "با همکاری هنرمندان کرمانشاه",
      videoUrl: "https://cdn.mok.ir/oun-ba-man/intro.mp4",
      externalLink: "https://mok.ir/campaign",
      contactPhone: "08338221100",
      linkedNeedId: need.id,
      statusKey: "ACTIVE"
    },
    { admin: { displayName: "مدیر" }, nowMs: 2_000 }
  );
  assert.equal(videoRes.ok, true);
  const video = videoRes.data.video;
  assert.equal(video.linkedNeedId, need.id);

  // Participation #1 via video
  const p1Res = submitOunBaManParticipation(
    state,
    {
      videoId: video.id,
      applicantName: "مریم کریمی",
      phone: "09121112222",
      city: "کرمانشاه",
      skillOrPlan: "اهدا میکروفون"
    },
    { actorUser: { id: "u1" }, nowMs: 3_000 }
  );
  assert.equal(p1Res.ok, true);
  assert.equal(p1Res.status, 201);
  const p1 = p1Res.data.participation;
  assert.equal(p1.needId, need.id);
  assert.equal(p1.videoId, video.id);

  // Duplicate participation by same phone/user fails cleanly
  const dupPart = submitOunBaManParticipation(
    state,
    {
      videoId: video.id,
      applicantName: "مریم کریمی",
      phone: "09121112222",
      city: "کرمانشاه"
    },
    { actorUser: { id: "u1" }, nowMs: 4_000 }
  );
  assert.equal(dupPart.ok, false);
  assert.equal(dupPart.code, "DUPLICATE_PARTICIPATION");

  // Participation #2 fills capacity and flips status to FULL
  const p2Res = submitOunBaManParticipation(
    state,
    {
      needId: need.id,
      applicantName: "رضا امیری",
      phone: "09123334444",
      city: "کرمانشاه"
    },
    { actorUser: { id: "u2" }, nowMs: 5_000 }
  );
  assert.equal(p2Res.ok, true);

  // Third submission MUST fail with CAPACITY_FULL (atomic overbooking guard)
  const p3Blocked = submitOunBaManParticipation(
    state,
    {
      videoId: video.id,
      applicantName: "نیما کاظمی",
      phone: "09125556666",
      city: "کرمانشاه"
    },
    { actorUser: { id: "u3" }, nowMs: 6_000 }
  );
  assert.equal(p3Blocked.ok, false);
  assert.equal(p3Blocked.status, 409);
  assert.equal(p3Blocked.code, "CAPACITY_FULL");

  // Video and descriptions remain VISIBLE even though status is FULL
  const publicPayload = buildOunBaManStatePayload(state, { isAdmin: false, actorUserId: "u9" });
  assert.equal(publicPayload.videos.length, 1);
  assert.equal(publicPayload.videos[0].effectiveStatusKey, "FULL");
  assert.equal(publicPayload.videos[0].description, "توضیحات کامل ویدیو");
  assert.equal(publicPayload.needs[0].statusKey, "FULL");
  assert.equal(publicPayload.needs[0].registeredCount, 2);
  // Non-admin cannot see other users' participations
  assert.equal(publicPayload.participations.length, 0);

  // Raising capacity reopens ACTIVE automatically
  assert.equal(patchOunBaManNeed(state, need.id, { totalCapacity: 3 }, 7_000).ok, true);
  const afterRaise = buildOunBaManStatePayload(state, { isAdmin: true });
  assert.equal(afterRaise.needs[0].statusKey, "ACTIVE");
  assert.equal(afterRaise.needs[0].totalCapacity, 3);

  // Participation #3 now succeeds and flips back to FULL
  const p3Res = submitOunBaManParticipation(
    state,
    {
      videoId: video.id,
      applicantName: "نیما کاظمی",
      phone: "09125556666",
      city: "کرمانشاه"
    },
    { actorUser: { id: "u3" }, nowMs: 8_000 }
  );
  assert.equal(p3Res.ok, true);
  assert.equal(buildOunBaManStatePayload(state, { isAdmin: true }).needs[0].statusKey, "FULL");

  // Rejecting or deleting a participation frees a slot and reopens ACTIVE
  assert.equal(updateOunBaManParticipation(state, p3Res.data.participation.id, { statusKey: "REJECTED" }, 9_000).ok, true);
  assert.equal(buildOunBaManStatePayload(state, { isAdmin: true }).needs[0].statusKey, "ACTIVE");
  assert.equal(buildOunBaManStatePayload(state, { isAdmin: true }).needs[0].registeredCount, 2);

  assert.equal(deleteOunBaManParticipation(state, p1.id, 10_000).ok, true);
  assert.equal(buildOunBaManStatePayload(state, { isAdmin: true }).needs[0].registeredCount, 1);

  // Hide video from public while keeping it visible to admin, then delete video and need
  assert.equal(patchOunBaManVideo(state, video.id, { statusKey: "HIDDEN" }, 11_000).ok, true);
  assert.equal(buildOunBaManStatePayload(state, { isAdmin: false }).videos.length, 0);
  assert.equal(buildOunBaManStatePayload(state, { isAdmin: true }).videos.length, 1);

  assert.equal(deleteOunBaManVideo(state, video.id, 12_000).ok, true);
  assert.equal(deleteOunBaManNeed(state, need.id, 13_000).ok, true);
  const empty = buildOunBaManStatePayload(state, { isAdmin: true });
  assert.equal(empty.videos.length, 0);
  assert.equal(empty.needs.length, 0);
});
