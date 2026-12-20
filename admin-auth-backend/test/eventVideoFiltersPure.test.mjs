import test from "node:test";
import assert from "node:assert/strict";
import { listBargRizanVideos } from "../src/bargRizanVideoModule.mjs";

function makeService(mediaItems = []) {
  return {
    nowFn: () => 1760000000000,
    verifyToken: () => ({ ok: false }),
    state: {
      cmsItems: { media: mediaItems },
      portalConfig: { mok_barg_rizan_videos: { items: [] } },
      bargRizanEngagement: {
        viewCounts: {
          "media:p_1": 12,
          "media:p_2": 45,
          "media:d_1": 9,
          "media:d_2": 22,
        },
        likesByVideo: {
          "media:p_1": ["user:a", "user:b"],
          "media:d_1": ["user:c"],
        },
      },
    },
  };
}

test("event video filters support eventKey, genreTag, mediaType, search, and oldest-first sort", () => {
  const svc = makeService([
    {
      id: "p_2",
      title: "مستند پنجره شبانه",
      description: "روایت پشت صحنه گروه تار",
      sourceSection: "PANJEREH",
      categoryId: "PANJEREH",
      genreTag: "مستند و روایت",
      instrumentTag: "تار",
      mediaType: "APARAT",
      publishedAtMs: 2000,
      approved: true,
      active: true,
    },
    {
      id: "p_1",
      title: "اجرای زنده پنجره",
      description: "اجرای صحنه‌ای کرمانشاه",
      sourceSection: "PANJEREH",
      categoryId: "PANJEREH",
      genreTag: "اجرای زنده",
      instrumentTag: "کمانچه",
      mediaType: "DIRECT_VIDEO",
      publishedAtMs: 1000,
      approved: true,
      active: true,
    },
    {
      id: "d_2",
      title: "پرسش و پاسخ کرسی اول",
      description: "پاسخ به سوالات دانشجویان",
      sourceSection: "FREE_THINKING_CHAIRS",
      categoryId: "FREE_THINKING_CHAIRS",
      genreTag: "پرسش و پاسخ",
      tags: ["موسیقی", "نقد"],
      mediaType: "DIRECT_VIDEO",
      publishedAtMs: 4000,
      approved: true,
      active: true,
    },
    {
      id: "d_1",
      title: "مناظره اصلی کرسی اول",
      description: "بررسی جایگاه ردیف موسیقی",
      sourceSection: "FREE_THINKING_CHAIRS",
      categoryId: "FREE_THINKING_CHAIRS",
      genreTag: "مناظره",
      tags: ["ردیف", "سنتی"],
      mediaType: "APARAT",
      publishedAtMs: 3000,
      approved: true,
      active: true,
    },
  ]);

  // 1. Default oldest-first order for Free Thinking Chairs + real likes/views
  const debateAll = listBargRizanVideos(svc, {
    eventKey: "FREE_THINKING_CHAIRS",
    sort: "oldest",
  });
  assert.equal(debateAll.ok, true);
  assert.deepEqual(debateAll.data.items.map((x) => x.id), ["d_1", "d_2"]);
  assert.equal(debateAll.data.items[0].viewCount, 9);
  assert.equal(debateAll.data.items[0].likesCount, 1);

  // 2. Category filter on Free Thinking Chairs
  const debateQa = listBargRizanVideos(svc, {
    eventKey: "FREE_THINKING_CHAIRS",
    genreTag: "پرسش و پاسخ",
    sort: "oldest",
  });
  assert.deepEqual(debateQa.data.items.map((x) => x.id), ["d_2"]);

  // 3. Search by tag on Free Thinking Chairs
  const debateTag = listBargRizanVideos(svc, {
    eventKey: "FREE_THINKING_CHAIRS",
    q: "ردیف",
    sort: "oldest",
  });
  assert.deepEqual(debateTag.data.items.map((x) => x.id), ["d_1"]);

  // 4. Publish type (mediaType) filter on Panjereh
  const panjDirect = listBargRizanVideos(svc, {
    eventKey: "PANJEREH",
    mediaType: "DIRECT_VIDEO",
    sort: "oldest",
  });
  assert.deepEqual(panjDirect.data.items.map((x) => x.id), ["p_1"]);
  assert.equal(panjDirect.data.items[0].likesCount, 2);
  assert.equal(panjDirect.data.items[0].viewCount, 12);

  // 5. Video style (genreTag) filter + description search on Panjereh
  const panjDoc = listBargRizanVideos(svc, {
    eventKey: "PANJEREH",
    genreTag: "مستند و روایت",
    q: "تار",
    sort: "oldest",
  });
  assert.deepEqual(panjDoc.data.items.map((x) => x.id), ["p_2"]);
  assert.equal(panjDoc.data.items[0].viewCount, 45);
});
