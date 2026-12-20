import test from "node:test";
import assert from "node:assert/strict";
import {
  COMMENT_PROFILE_INCOMPLETE_MESSAGE,
  listBargRizanVideos,
  recordBargRizanVideoView,
  toggleBargRizanVideoLike,
  listBargRizanVideoComments,
  addBargRizanVideoComment,
  deleteBargRizanVideoComment,
} from "../src/bargRizanVideoModule.mjs";

function makeMockService() {
  const users = {
    incomplete: {
      userId: "user_incomplete",
      firstName: "علی",
      lastName: "",
      fullName: "علی",
      phone: "09120001111",
      role: "USER",
      accountStatus: "ACTIVE",
    },
    complete: {
      userId: "user_complete",
      firstName: "سارا",
      lastName: "احمدی",
      fullName: "سارا احمدی",
      phone: "09123334455",
      role: "USER",
      accountStatus: "ACTIVE",
    },
    admin: {
      userId: "admin_1",
      username: "admin",
      firstName: "مدیر",
      lastName: "موک",
      fullName: "مدیر موک",
      phone: "09129990000",
      role: "OWNER",
      permissions: ["MEDIA", "MODERATE"],
      isAdmin: true,
      accountStatus: "ACTIVE",
    },
  };

  const clock = { now: 10_000 };
  const state = {
    portalConfig: {
      mok_barg_rizan_videos: {
        items: [
          {
            id: "arch_1",
            title: "اجرای تار پاییزی در کرمانشاه",
            description: "تکنوازی سنتی",
            published: true,
            videoUrl: "https://cdn.example.com/tar.mp4",
            createdAt: "2026-12-01T10:00:00.000Z",
          },
          {
            id: "arch_2",
            title: "شب جاز در تالار انتظار",
            description: "اجرای زنده کلوب",
            published: true,
            videoUrl: "https://cdn.example.com/jazz.mp4",
            createdAt: "2026-12-02T10:00:00.000Z",
          },
        ],
      },
    },
    cmsItems: {
      media: [
        {
          id: "club_vid_1",
          title: "ویدئوی کلوب پاپ",
          description: "تمرین گروهی کلوب پاپ",
          categoryId: "club_pop",
          genreTag: "پاپ",
          approved: true,
          sourceUrl: "https://cdn.example.com/pop.mp4",
          createdAt: "2026-12-03T10:00:00.000Z",
        },
      ],
    },
    users,
  };

  const tokenMap = {
    tok_incomplete: { ok: true, audience: "user", user: users.incomplete },
    tok_complete: { ok: true, audience: "user", user: users.complete },
    tok_admin: { ok: true, audience: "admin", admin: users.admin },
  };

  return {
    state,
    clock,
    persistCount: 0,
    nowFn: () => clock.now,
    _persist() {
      this.persistCount += 1;
    },
    verifyToken(token) {
      if (!token || !tokenMap[token]) {
        return { ok: false, status: 401, message: "توکن نامعتبر است." };
      }
      return tokenMap[token];
    },
  };
}

test("All 10 Barg Rizan & Clubs video search and social engagement scenarios", () => {
  const service = makeMockService();

  // 1. Search by title/topic/keyword + independent scoping for Barg Rizan vs Clubs
  const allSearch = listBargRizanVideos(service, { q: "تار" });
  assert.equal(allSearch.ok, true);
  assert.equal(allSearch.data.items.length, 1);
  assert.equal(allSearch.data.items[0].id, "arch_1");
  assert.ok(allSearch.data.items[0].shareUrl.includes("id=arch_1"));

  const clubOnly = listBargRizanVideos(service, { scope: "CLUBS", q: "پاپ" });
  assert.equal(clubOnly.ok, true);
  assert.equal(clubOnly.data.items.length, 1);
  assert.equal(clubOnly.data.items[0].id, "club_vid_1");

  const emptySearch = listBargRizanVideos(service, { q: "عبارت_ناموجود_xyz" });
  assert.equal(emptySearch.ok, true);
  assert.equal(emptySearch.data.items.length, 0);

  // 2 & 5. Guest can like/unlike with deduplication via guestId
  const gLike1 = toggleBargRizanVideoLike(service, { videoId: "arch_1", videoType: "ARCHIVE", guestId: "guest_alpha_123" });
  assert.equal(gLike1.ok, true);
  assert.equal(gLike1.data.likedByMe, true);
  assert.equal(gLike1.data.likesCount, 1);

  const gLike2 = toggleBargRizanVideoLike(service, { videoId: "arch_1", videoType: "ARCHIVE", guestId: "guest_alpha_123" });
  assert.equal(gLike2.ok, true);
  assert.equal(gLike2.data.likedByMe, false);
  assert.equal(gLike2.data.likesCount, 0);

  // 3. Authenticated member can like independently
  const mLike = toggleBargRizanVideoLike(service, { token: "tok_complete", videoId: "arch_1", videoType: "ARCHIVE" });
  assert.equal(mLike.ok, true);
  assert.equal(mLike.data.likesCount, 1);

  // 4. Real view tracking for BOTH guest & member + threshold + burst/dedupe
  service.clock.now = 10_000;
  const shortView = recordBargRizanVideoView(service, {
    videoId: "arch_1",
    videoType: "ARCHIVE",
    guestId: "guest_alpha_123",
    watchedMs: 1000,
    durationMs: 60000,
    percentWatched: 0.02,
  });
  assert.equal(shortView.ok, true);
  assert.equal(shortView.data.counted, false);

  service.clock.now = 20_000;
  const guestView = recordBargRizanVideoView(service, {
    videoId: "arch_1",
    videoType: "ARCHIVE",
    guestId: "guest_alpha_123",
    watchedMs: 6000,
    durationMs: 60000,
    percentWatched: 0.1,
  });
  assert.equal(guestView.ok, true);
  assert.equal(guestView.data.counted, true);
  assert.equal(guestView.data.viewCount, 1);

  service.clock.now = 22_000;
  const guestBurst = recordBargRizanVideoView(service, {
    videoId: "arch_1",
    videoType: "ARCHIVE",
    guestId: "guest_alpha_123",
    watchedMs: 6000,
    durationMs: 60000,
    percentWatched: 0.1,
  });
  assert.equal(guestBurst.data.counted, false);
  assert.equal(guestBurst.data.viewCount, 1);

  service.clock.now = 25_000;
  const memberView = recordBargRizanVideoView(service, {
    token: "tok_complete",
    videoId: "arch_1",
    videoType: "ARCHIVE",
    watchedMs: 7000,
    durationMs: 60000,
    percentWatched: 0.12,
  });
  assert.equal(memberView.ok, true);
  assert.equal(memberView.data.counted, true);
  assert.equal(memberView.data.viewCount, 2);

  // 6. Guest comment blocked
  const guestComment = addBargRizanVideoComment(service, { videoId: "arch_1", videoType: "ARCHIVE", body: "سلام" });
  assert.equal(guestComment.ok, false);
  assert.equal(guestComment.status, 401);

  // 7. Incomplete profile comment blocked with exact Persian message
  service.clock.now = 30_000;
  const incompleteComment = addBargRizanVideoComment(service, {
    token: "tok_incomplete",
    videoId: "arch_1",
    videoType: "ARCHIVE",
    body: "اجرای عالی بود",
  });
  assert.equal(incompleteComment.ok, false);
  assert.equal(incompleteComment.status, 403);
  assert.equal(incompleteComment.code, "PROFILE_INCOMPLETE");
  assert.equal(incompleteComment.message || incompleteComment.error, COMMENT_PROFILE_INCOMPLETE_MESSAGE);

  // 8 & 9. Complete profile comment allowed + server-derived name + reply + duplicate/spam throttle + admin delete
  service.clock.now = 40_000;
  const c1 = addBargRizanVideoComment(service, {
    token: "tok_complete",
    videoId: "arch_1",
    videoType: "ARCHIVE",
    body: "اجرای بسیار زیبا و دلنشین بود",
    userName: "Fake Spoofed Name",
  });
  assert.equal(c1.ok, true);
  assert.equal(c1.data.comment.userName, "سارا احمدی");

  service.clock.now = 50_000;
  const dup = addBargRizanVideoComment(service, {
    token: "tok_complete",
    videoId: "arch_1",
    videoType: "ARCHIVE",
    body: "اجرای بسیار زیبا و دلنشین بود",
  });
  assert.equal(dup.ok, false);
  assert.equal(dup.status, 409);

  service.clock.now = 55_000;
  const reply = addBargRizanVideoComment(service, {
    token: "tok_complete",
    videoId: "arch_1",
    videoType: "ARCHIVE",
    body: "ممنون از تیم موک",
    parentCommentId: c1.data.comment.id,
  });
  assert.equal(reply.ok, true);
  assert.equal(reply.data.comment.parentCommentId, c1.data.comment.id);

  const listComments = listBargRizanVideoComments(service, { videoId: "arch_1", videoType: "ARCHIVE" });
  assert.equal(listComments.ok, true);
  assert.equal(listComments.data.commentsCount, 2);

  // Per-video independence check
  const otherComments = listBargRizanVideoComments(service, { videoId: "arch_2", videoType: "ARCHIVE" });
  assert.equal(otherComments.data.commentsCount, 0);

  // Unauthorized non-owner cannot delete comment
  const deniedDel = deleteBargRizanVideoComment(service, {
    token: "tok_incomplete",
    videoId: "arch_1",
    videoType: "ARCHIVE",
    commentId: reply.data.comment.id,
    canManageMediaFn: (auth) => auth?.audience === "admin",
  });
  assert.equal(deniedDel.ok, false);
  assert.equal(deniedDel.status, 403);

  // Admin can delete comment
  const del = deleteBargRizanVideoComment(service, {
    token: "tok_admin",
    videoId: "arch_1",
    videoType: "ARCHIVE",
    commentId: reply.data.comment.id,
    canManageMediaFn: (auth) => auth?.audience === "admin",
  });
  assert.equal(del.ok, true);
  assert.equal(del.data.commentsCount, 1);

  // 10. Dedicated share URL generated per video
  assert.equal(allSearch.data.items[0].shareUrl, "https://mok.app/video?section=barg-rizan&type=ARCHIVE&id=arch_1");
});
