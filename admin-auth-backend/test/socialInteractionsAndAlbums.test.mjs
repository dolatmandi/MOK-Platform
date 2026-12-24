import assert from "node:assert/strict";
import { describe, it, beforeEach } from "node:test";
import {
  ALLOWED_QUICK_REACTIONS,
  DEFAULT_MAX_ALBUM_ITEMS,
  getContentAlbum,
  getContentEngagementSummary,
  listContentComments,
  listContentLikers,
  postContentComment,
  deleteContentComment,
  reportContentComment,
  toggleContentLike,
  toggleContentReaction,
  saveContentAlbum,
  resetSocialRateLimitsForTest,
} from "../src/socialInteractionsModule.mjs";
import {
  listHallComments,
  postHallComment,
  deleteHallCommentSoft,
} from "../src/musicHallsModule.mjs";

function makeAuthService() {
  const state = {
    notifications: [],
    musicHalls: [
      {
        hall_id: "hall_test",
        name: "تالار تست",
        status: "OPEN",
        is_active: true,
        deleted_at: null,
        videos: [{ media_id: "vid_1", title: "ویدیو ۱", deleted_at: null }],
        events: [],
      },
    ],
    musicHallComments: [],
    musicHallLikes: [],
    musicHallFollows: [],
    musicHallBlocks: [],
    musicHallGuests: [],
    musicHallReports: [],
  };
  let persistCount = 0;
  return {
    state,
    get persistCount() {
      return persistCount;
    },
    _persist() {
      persistCount += 1;
    },
  };
}

const userA = {
  ok: true,
  user: { id: "u_alice", displayName: "سارا محمدی", avatarUrl: "https://cdn.mok.ir/a.jpg", isVerified: false },
};
const userB = {
  ok: true,
  user: { id: "u_bob", displayName: "علی رضایی", avatarUrl: "https://cdn.mok.ir/b.jpg", isVerified: true },
};
const userC = {
  ok: true,
  user: { id: "u_carol", displayName: "مینا کریمی", avatarUrl: "", isVerified: false },
};
const adminUser = {
  ok: true,
  admin: { id: "adm_1", username: "mok_owner", displayName: "مدیریت MOK", role: "OWNER", isPrimaryOwner: true, permissions: ["ALL"] },
};

describe("socialInteractionsModule — Comments, Replies, Likes, Reactions & Albums", () => {
  beforeEach(() => {
    resetSocialRateLimitsForTest();
  });

  it("validates comment body, auth, pagination, and returns replies nested", () => {
    const svc = makeAuthService();

    // Unauthenticated rejected
    const unauth = postContentComment(svc, { contentType: "NEWS", contentId: "news_1", body: "سلام", userAuth: null });
    assert.equal(unauth.ok, false);
    assert.equal(unauth.status, 401);

    // Empty body rejected
    const empty = postContentComment(svc, { contentType: "NEWS", contentId: "news_1", body: "   ", userAuth: userA });
    assert.equal(empty.ok, false);
    assert.equal(empty.status, 400);
    assert.equal(empty.code, "COMMENT_EMPTY");

    // Post 3 top-level comments
    const c1 = postContentComment(svc, { contentType: "NEWS", contentId: "news_1", body: "نظر اول", userAuth: userA, nowMs: 1000 });
    const c2 = postContentComment(svc, { contentType: "NEWS", contentId: "news_1", body: "نظر دوم", userAuth: userB, nowMs: 2000 });
    const c3 = postContentComment(svc, { contentType: "NEWS", contentId: "news_1", body: "نظر سوم", userAuth: userC, nowMs: 3000 });
    assert.equal(c1.ok, true);
    assert.equal(c2.ok, true);
    assert.equal(c3.ok, true);
    assert.equal(c3.data.comments_count, 3);

    // Pagination page 1
    const p1 = listContentComments(svc, { contentType: "NEWS", contentId: "news_1", limit: 2, offset: 0, userAuth: userA });
    assert.equal(p1.ok, true);
    assert.equal(p1.data.total, 3);
    assert.equal(p1.data.top_level_total, 3);
    assert.equal(p1.data.comments.length, 2);
    assert.equal(p1.data.has_more, true);
    assert.equal(p1.data.next_offset, 2);
    assert.equal(p1.data.comments[0].comment_id, c3.data.comment.comment_id);

    // Pagination page 2
    const p2 = listContentComments(svc, { contentType: "NEWS", contentId: "news_1", limit: 2, offset: 2, userAuth: userA });
    assert.equal(p2.data.comments.length, 1);
    assert.equal(p2.data.has_more, false);
    assert.equal(p2.data.next_offset, null);
    assert.equal(p2.data.comments[0].is_own_comment, true);
  });

  it("flattens nested replies onto root thread and pushes native reply notification", () => {
    const svc = makeAuthService();

    const root = postContentComment(svc, { contentType: "NEWS", contentId: "news_2", body: "اجرای عالی بود!", userAuth: userA, nowMs: 1000 });
    const reply1 = postContentComment(svc, {
      contentType: "NEWS",
      contentId: "news_2",
      parentCommentId: root.data.comment.comment_id,
      body: "ممنون از شما",
      userAuth: userB,
      nowMs: 2000,
    });
    assert.equal(reply1.ok, true);
    assert.equal(reply1.data.comment.parent_comment_id, root.data.comment.comment_id);
    assert.equal(reply1.data.comment.reply_to_name, "سارا محمدی");

    // Notification delivered to userA
    assert.equal(svc.state.notifications.length, 1);
    assert.equal(svc.state.notifications[0].targetUserId, "u_alice");
    assert.equal(svc.state.notifications[0].category, "SOCIAL_REPLY");
    assert.equal(svc.state.notifications[0].audienceMode, "USER");

    // Reply to reply1 flattens onto root but keeps @ali reply_to_name
    const reply2 = postContentComment(svc, {
      contentType: "NEWS",
      contentId: "news_2",
      parentCommentId: reply1.data.comment.comment_id,
      body: "دقیقاً موافقم",
      userAuth: userC,
      nowMs: 3000,
    });
    assert.equal(reply2.ok, true);
    assert.equal(reply2.data.comment.parent_comment_id, root.data.comment.comment_id);
    assert.equal(reply2.data.comment.reply_to_name, "علی رضایی");
    assert.equal(svc.state.notifications[0].targetUserId, "u_bob");

    // Self-reply does not notify self
    const selfReply = postContentComment(svc, {
      contentType: "NEWS",
      contentId: "news_2",
      parentCommentId: root.data.comment.comment_id,
      body: "تکمیل نظر خودم",
      userAuth: userA,
      nowMs: 4000,
    });
    assert.equal(selfReply.ok, true);
    assert.equal(svc.state.notifications.length, 2);

    const listed = listContentComments(svc, { contentType: "NEWS", contentId: "news_2", userAuth: userA });
    assert.equal(listed.data.comments.length, 1);
    assert.equal(listed.data.comments[0].reply_count, 3);
    assert.equal(listed.data.comments[0].replies.length, 3);
  });

  it("enforces RBAC on comment deletion (owner ok, stranger 403, admin ok)", () => {
    const svc = makeAuthService();
    const created = postContentComment(svc, { contentType: "NEWS", contentId: "news_3", body: "قابل حذف", userAuth: userA });
    const cid = created.data.comment.comment_id;

    // Stranger denied
    const strangerDel = deleteContentComment(svc, { contentType: "NEWS", contentId: "news_3", commentId: cid, userAuth: userB });
    assert.equal(strangerDel.ok, false);
    assert.equal(strangerDel.status, 403);

    // Owner allowed
    const ownerDel = deleteContentComment(svc, { contentType: "NEWS", contentId: "news_3", commentId: cid, userAuth: userA });
    assert.equal(ownerDel.ok, true);
    assert.equal(ownerDel.data.comments_count, 0);

    // Admin can delete another user's comment
    const created2 = postContentComment(svc, { contentType: "NEWS", contentId: "news_3", body: "مدیریتی", userAuth: userB });
    const admDel = deleteContentComment(svc, { contentType: "NEWS", contentId: "news_3", commentId: created2.data.comment.comment_id, userAuth: adminUser });
    assert.equal(admDel.ok, true);
    assert.equal(admDel.data.comments_count, 0);
  });

  it("handles duplicate-free content likes and independent comment likes", () => {
    const svc = makeAuthService();
    const cmt = postContentComment(svc, { contentType: "NEWS", contentId: "news_4", body: "عالی", userAuth: userA });
    const cid = cmt.data.comment.comment_id;

    // Double like with action=like never duplicates
    const l1 = toggleContentLike(svc, { contentType: "NEWS", contentId: "news_4", action: "like", userAuth: userB });
    const l2 = toggleContentLike(svc, { contentType: "NEWS", contentId: "news_4", action: "like", userAuth: userB });
    assert.equal(l1.data.liked, true);
    assert.equal(l2.data.liked, true);
    assert.equal(l2.data.likes_count, 1);

    // Comment like is completely independent
    const cl = toggleContentLike(svc, { contentType: "COMMENT", contentId: cid, action: "toggle", userAuth: userB });
    assert.equal(cl.data.liked, true);
    assert.equal(cl.data.likes_count, 1);

    // Content summary unaffected by comment like
    const summary = getContentEngagementSummary(svc, { contentType: "NEWS", contentId: "news_4", userAuth: userB });
    assert.equal(summary.data.likes_count, 1);
    assert.equal(summary.data.is_liked, true);
    assert.equal(summary.data.comments_count, 1);

    // Comment list reflects comment like
    const comments = listContentComments(svc, { contentType: "NEWS", contentId: "news_4", userAuth: userB });
    assert.equal(comments.data.comments[0].likes_count, 1);
    assert.equal(comments.data.comments[0].is_liked, true);

    // Unlike content does not affect comment like
    const ul = toggleContentLike(svc, { contentType: "NEWS", contentId: "news_4", action: "unlike", userAuth: userB });
    assert.equal(ul.data.liked, false);
    assert.equal(ul.data.likes_count, 0);
    const commentsAfter = listContentComments(svc, { contentType: "NEWS", contentId: "news_4", userAuth: userB });
    assert.equal(commentsAfter.data.comments[0].likes_count, 1);
  });

  it("handles quick reactions: validate emoji, replace, and toggle off", () => {
    const svc = makeAuthService();
    assert.equal(ALLOWED_QUICK_REACTIONS.length, 8);

    const invalid = toggleContentReaction(svc, { contentType: "NEWS", contentId: "news_5", emoji: "💩", userAuth: userA });
    assert.equal(invalid.ok, false);
    assert.equal(invalid.status, 400);
    assert.equal(invalid.code, "INVALID_REACTION");

    // Add 🔥
    const r1 = toggleContentReaction(svc, { contentType: "NEWS", contentId: "news_5", emoji: "🔥", userAuth: userA });
    assert.equal(r1.ok, true);
    assert.equal(r1.data.my_reaction, "🔥");
    assert.equal(r1.data.total_reactions, 1);

    // Replace with ❤️ (no duplicate)
    const r2 = toggleContentReaction(svc, { contentType: "NEWS", contentId: "news_5", emoji: "❤️", userAuth: userA });
    assert.equal(r2.data.my_reaction, "❤️");
    assert.equal(r2.data.total_reactions, 1);

    // Toggle off ❤️
    const r3 = toggleContentReaction(svc, { contentType: "NEWS", contentId: "news_5", emoji: "❤️", userAuth: userA });
    assert.equal(r3.data.my_reaction, "");
    assert.equal(r3.data.total_reactions, 0);
  });

  it("saves, orders, validates, and enforces RBAC + max-4 on multi-image albums", () => {
    const svc = makeAuthService();
    assert.equal(DEFAULT_MAX_ALBUM_ITEMS, 4);

    // More than 4 rejected
    const tooMany = saveContentAlbum(svc, {
      contentType: "NEWS",
      contentId: "news_alb",
      items: [
        "https://cdn.mok.ir/1.jpg",
        "https://cdn.mok.ir/2.jpg",
        "https://cdn.mok.ir/3.jpg",
        "https://cdn.mok.ir/4.jpg",
        "https://cdn.mok.ir/5.jpg",
      ],
      userAuth: userA,
    });
    assert.equal(tooMany.ok, false);
    assert.equal(tooMany.status, 400);
    assert.equal(tooMany.code, "ALBUM_LIMIT_EXCEEDED");

    // Unsafe URLs rejected
    for (const badUrl of ["content://media/external/1", "javascript:alert(1)", "file:///etc/passwd", "data:image/png;base64,abc"]) {
      const bad = saveContentAlbum(svc, {
        contentType: "NEWS",
        contentId: "news_alb",
        items: [{ media_url: badUrl, mime_type: "image/jpeg" }],
        userAuth: userA,
      });
      assert.equal(bad.ok, false, `Should reject ${badUrl}`);
      assert.equal(bad.code, "INVALID_MEDIA_URL");
    }

    // Non-image MIME rejected
    const badMime = saveContentAlbum(svc, {
      contentType: "NEWS",
      contentId: "news_alb",
      items: [{ media_url: "https://cdn.mok.ir/file.pdf", mime_type: "application/pdf" }],
      userAuth: userA,
    });
    assert.equal(badMime.ok, false);
    assert.equal(badMime.code, "INVALID_MIME_TYPE");

    // Valid ordered album with index 0 as cover
    const saved = saveContentAlbum(svc, {
      contentType: "NEWS",
      contentId: "news_alb",
      items: [
        { media_url: "/api/portal/media/m1", mime_type: "image/webp" },
        { media_url: "https://cdn.mok.ir/2.jpg", mime_type: "image/jpeg" },
        { media_url: "https://cdn.mok.ir/3.png", mime_type: "image/png" },
      ],
      userAuth: userA,
    });
    assert.equal(saved.ok, true);
    assert.equal(saved.data.cover_url, "/api/portal/media/m1");
    assert.equal(saved.data.items.length, 3);
    assert.equal(saved.data.items[0].sort_order, 0);
    assert.equal(saved.data.items[0].is_cover, true);
    assert.equal(saved.data.items[1].is_cover, false);

    // Non-owner non-admin cannot overwrite
    const forbidden = saveContentAlbum(svc, {
      contentType: "NEWS",
      contentId: "news_alb",
      items: ["https://cdn.mok.ir/hacked.jpg"],
      userAuth: userB,
    });
    assert.equal(forbidden.ok, false);
    assert.equal(forbidden.status, 403);

    // Admin can reorder
    const reordered = saveContentAlbum(svc, {
      contentType: "NEWS",
      contentId: "news_alb",
      items: ["https://cdn.mok.ir/3.png", "https://cdn.mok.ir/2.jpg"],
      userAuth: adminUser,
    });
    assert.equal(reordered.ok, true);
    const loaded = getContentAlbum(svc, { contentType: "NEWS", contentId: "news_alb" });
    assert.equal(loaded.data.count, 2);
    assert.equal(loaded.data.cover_url, "https://cdn.mok.ir/3.png");
  });

  it("enforces comment rate limit per actor", () => {
    const svc = makeAuthService();
    for (let i = 0; i < 20; i += 1) {
      const ok = postContentComment(svc, { contentType: "NEWS", contentId: "news_rl", body: `msg ${i}`, userAuth: userA, nowMs: 10000 + i });
      assert.equal(ok.ok, true);
    }
    const blocked = postContentComment(svc, { contentType: "NEWS", contentId: "news_rl", body: "overflow", userAuth: userA, nowMs: 10025 });
    assert.equal(blocked.ok, false);
    assert.equal(blocked.status, 429);
    assert.equal(blocked.code, "RATE_LIMITED");
  });

  it("supports Music Hall reply notification, pagination, and author self-delete", () => {
    const svc = makeAuthService();
    const root = postHallComment(svc, {
      hallId: "hall_test",
      targetType: "VIDEO",
      targetId: "vid_1",
      body: "دیدگاه تالار",
      userAuth: userA,
      nowMs: 1000,
    });
    assert.equal(root.ok, true);

    const reply = postHallComment(svc, {
      hallId: "hall_test",
      targetType: "VIDEO",
      targetId: "vid_1",
      parentCommentId: root.data.comment.comment_id,
      body: "پاسخ به دیدگاه",
      userAuth: userB,
      nowMs: 2000,
    });
    assert.equal(reply.ok, true);
    assert.equal(reply.data.comment.reply_to_name, "سارا محمدی");
    assert.equal(svc.state.notifications.length, 1);

    const listed = listHallComments(svc, {
      hallId: "hall_test",
      targetType: "VIDEO",
      targetId: "vid_1",
      userAuth: userA,
      limit: 10,
      offset: 0,
    });
    assert.equal(listed.ok, true);
    assert.equal(listed.data.comments[0].is_own_comment, true);
    assert.equal(listed.data.comments[0].reply_count, 1);

    // Stranger cannot delete userB's reply
    const stranger = deleteHallCommentSoft(svc, {
      auth: null,
      userAuth: userC,
      hallId: "hall_test",
      commentId: reply.data.comment.comment_id,
    });
    assert.equal(stranger.ok, false);
    assert.equal(stranger.status, 403);

    // Author can delete own reply
    const selfDel = deleteHallCommentSoft(svc, {
      auth: null,
      userAuth: userB,
      hallId: "hall_test",
      commentId: reply.data.comment.comment_id,
    });
    assert.equal(selfDel.ok, true);
  });

  it("lists likers with pagination and falls back cleanly for legacy likes without metadata", () => {
    const svc = makeAuthService();
    svc.state.users = [
      { id: "u_legacy", displayName: "مریم قدیمی", avatarUrl: "https://cdn.mok.ir/leg.jpg", isVerified: true },
    ];
    svc.state.contentLikes = [
      { id: "lk_old", content_type: "NEWS", content_id: "news_likers", actor_key: "user:u_legacy", created_at: "2026-01-01T10:00:00.000Z" },
    ];

    const l1 = toggleContentLike(svc, { contentType: "NEWS", contentId: "news_likers", action: "like", userAuth: userA, nowMs: Date.parse("2026-01-02T10:00:00.000Z") });
    const l2 = toggleContentLike(svc, { contentType: "NEWS", contentId: "news_likers", action: "like", userAuth: userB, nowMs: Date.parse("2026-01-03T10:00:00.000Z") });
    assert.equal(l1.ok, true);
    assert.equal(l2.ok, true);

    const p1 = listContentLikers(svc, { contentType: "NEWS", contentId: "news_likers", limit: 2, offset: 0 });
    assert.equal(p1.ok, true);
    assert.equal(p1.data.total, 3);
    assert.equal(p1.data.has_more, true);
    assert.equal(p1.data.next_offset, 2);
    assert.equal(p1.data.likers[0].display_name, "علی رضایی");
    assert.equal(p1.data.likers[0].is_verified, true);
    assert.equal(p1.data.likers[1].display_name, "سارا محمدی");

    const p2 = listContentLikers(svc, { contentType: "NEWS", contentId: "news_likers", limit: 2, offset: 2 });
    assert.equal(p2.data.has_more, false);
    assert.equal(p2.data.likers.length, 1);
    assert.equal(p2.data.likers[0].display_name, "مریم قدیمی");
    assert.equal(p2.data.likers[0].avatar_url, "https://cdn.mok.ir/leg.jpg");
    assert.equal(p2.data.likers[0].is_verified, true);
  });

  it("supports comment reporting with deduplication, auth checks, and is_post_author flag + WS events", () => {
    const svc = makeAuthService();
    const events = [];
    const onSocialEvent = (evt) => events.push(evt);

    const c = postContentComment(svc, {
      contentType: "NEWS",
      contentId: "news_author",
      body: "توضیح تکمیلی نویسنده",
      authorUserId: "u_alice",
      userAuth: userA,
      onSocialEvent,
    });
    assert.equal(c.ok, true);
    assert.equal(c.data.comment.is_post_author, true);
    assert.equal(events.length, 1);
    assert.equal(events[0].type, "SOCIAL_COMMENT_CREATED");

    const listed = listContentComments(svc, {
      contentType: "NEWS",
      contentId: "news_author",
      userAuth: userB,
      authorUserId: "u_alice",
    });
    assert.equal(listed.data.comments[0].is_post_author, true);

    const cid = c.data.comment.comment_id;
    const unauth = reportContentComment(svc, { contentType: "NEWS", contentId: "news_author", commentId: cid, reason: "SPAM", userAuth: null });
    assert.equal(unauth.ok, false);
    assert.equal(unauth.status, 401);

    const r1 = reportContentComment(svc, { contentType: "NEWS", contentId: "news_author", commentId: cid, reason: "محتوای نامناسب", userAuth: userB });
    assert.equal(r1.ok, true);
    assert.equal(r1.data.duplicate, false);

    const r2 = reportContentComment(svc, { contentType: "NEWS", contentId: "news_author", commentId: cid, reason: "اسپم", userAuth: userB });
    assert.equal(r2.ok, true);
    assert.equal(r2.data.duplicate, true);
    assert.equal(svc.state.contentCommentReports.length, 1);

    toggleContentLike(svc, { contentType: "NEWS", contentId: "news_author", action: "toggle", userAuth: userB, onSocialEvent });
    toggleContentReaction(svc, { contentType: "NEWS", contentId: "news_author", emoji: "🔥", userAuth: userB, onSocialEvent });
    assert.equal(events.some((e) => e.type === "SOCIAL_LIKE_UPDATED"), true);
    assert.equal(events.some((e) => e.type === "SOCIAL_REACTION_UPDATED"), true);
  });
});
