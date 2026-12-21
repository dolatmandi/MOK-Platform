import test from "node:test";
import assert from "node:assert/strict";
import {
  toggleBargRizanVideoLike,
  toggleBargRizanVideoSave,
  recordBargRizanVideoShare,
  addBargRizanVideoComment,
  listBargRizanVideoComments,
  listBargRizanVideos,
} from "../src/bargRizanVideoModule.mjs";

function makeService() {
  const users = {
    tok_a: {
      userId: "u_a",
      firstName: "سارا",
      lastName: "احمدی",
      fullName: "سارا احمدی",
      phone: "09123456789",
      isProfileCreated: true,
      profileCompletedBy: "USER",
    },
    tok_b: {
      userId: "u_b",
      firstName: "رضا",
      lastName: "کریمی",
      fullName: "رضا کریمی",
      phone: "09121112233",
      isProfileCreated: true,
      profileCompletedBy: "USER",
    },
  };
  let persistCalls = 0;
  return {
    get persistCalls() {
      return persistCalls;
    },
    state: {
      portalConfig: {
        mok_barg_rizan_videos: {
          items: [
            {
              id: "vid_1",
              title: "اجرای آزمایشی",
              videoUrl: "https://example.com/api/portal/media/vid_1.mp4",
              published: true,
            },
          ],
        },
      },
      bargRizanEngagement: {
        viewCounts: {},
        viewEventsByUserVideo: {},
        likesByVideo: {},
        commentsByVideo: {},
        savesByVideo: {},
        shareCounts: {},
      },
    },
    nowFn: () => Date.UTC(2026, 11, 21, 10, 0, 0),
    verifyToken(token) {
      const user = users[token];
      if (!user) return { ok: false, status: 401, code: "UNAUTHORIZED", message: "unauthorized" };
      return { ok: true, audience: "user", user };
    },
    _persist() {
      persistCalls += 1;
    },
  };
}

test("video save toggle is duplicate-safe and persists per user/guest", () => {
  const service = makeService();

  const first = toggleBargRizanVideoSave(service, { token: "tok_a", videoId: "vid_1", videoType: "ARCHIVE" });
  assert.equal(first.ok, true);
  assert.equal(first.data.savedByMe, true);
  assert.equal(first.data.savesCount, 1);

  const second = toggleBargRizanVideoSave(service, { token: "tok_b", videoId: "vid_1", videoType: "ARCHIVE" });
  assert.equal(second.ok, true);
  assert.equal(second.data.savedByMe, true);
  assert.equal(second.data.savesCount, 2);

  const guest = toggleBargRizanVideoSave(service, { guestId: "guest_device_1", videoId: "vid_1", videoType: "ARCHIVE" });
  assert.equal(guest.ok, true);
  assert.equal(guest.data.savedByMe, true);
  assert.equal(guest.data.savesCount, 3);

  // Toggling again by user A removes only user A's save
  const unsave = toggleBargRizanVideoSave(service, { token: "tok_a", videoId: "vid_1", videoType: "ARCHIVE" });
  assert.equal(unsave.ok, true);
  assert.equal(unsave.data.savedByMe, false);
  assert.equal(unsave.data.savesCount, 2);
  assert.equal(service.persistCalls, 4);
});

test("video share count increments persistently and appears in video listings", () => {
  const service = makeService();

  const s1 = recordBargRizanVideoShare(service, { videoId: "vid_1", videoType: "ARCHIVE" });
  assert.equal(s1.ok, true);
  assert.equal(s1.data.sharesCount, 1);

  const s2 = recordBargRizanVideoShare(service, { videoId: "vid_1", videoType: "ARCHIVE" });
  assert.equal(s2.ok, true);
  assert.equal(s2.data.sharesCount, 2);

  toggleBargRizanVideoLike(service, { token: "tok_a", videoId: "vid_1", videoType: "ARCHIVE" });
  toggleBargRizanVideoSave(service, { token: "tok_a", videoId: "vid_1", videoType: "ARCHIVE" });

  const list = listBargRizanVideos(service, { token: "tok_a", page: 1, limit: 10 });
  assert.equal(list.ok, true);
  assert.equal(list.data.items.length, 1);
  assert.equal(list.data.items[0].likesCount, 1);
  assert.equal(list.data.items[0].likedByMe, true);
  assert.equal(list.data.items[0].savesCount, 1);
  assert.equal(list.data.items[0].savedByMe, true);
  assert.equal(list.data.items[0].sharesCount, 2);
});

test("comments and threaded replies persist and report accurate counts", () => {
  const service = makeService();
  const root = addBargRizanVideoComment(service, {
    token: "tok_a",
    videoId: "vid_1",
    videoType: "ARCHIVE",
    body: "اجرای بسیار درخشان!",
  });
  assert.equal(root.ok, true);

  const reply = addBargRizanVideoComment(service, {
    token: "tok_b",
    videoId: "vid_1",
    videoType: "ARCHIVE",
    body: "سپاس از اشتراک‌گذاری",
    parentCommentId: root.data.comment.id,
  });
  assert.equal(reply.ok, true);
  assert.equal(reply.data.comment.parentCommentId, root.data.comment.id);

  const listing = listBargRizanVideoComments(service, { token: "tok_a", videoId: "vid_1", videoType: "ARCHIVE" });
  assert.equal(listing.ok, true);
  assert.equal(listing.data.commentsCount, 2);
  assert.equal(listing.data.comments.some((c) => c.parentCommentId === root.data.comment.id), true);
});
