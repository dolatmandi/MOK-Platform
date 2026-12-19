import test from "node:test";
import assert from "node:assert/strict";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import { BetmoAuthService } from "../src/authCore.mjs";
import { createBetmoHttpServer } from "../src/server.mjs";

function makeTempStore() {
  const dir = fs.mkdtempSync(path.join(os.tmpdir(), "mok-br-videos-"));
  return { dir, storePath: path.join(dir, "store.json") };
}

async function createAuthedUsers(service, ownerToken) {
  const u1 = await service.registerUser({
    firstName: "سارا",
    lastName: "احمدی",
    phone: "09181110001",
    nationalId: "1234567891",
    password: "StrongPassword1!",
    confirmPassword: "StrongPassword1!",
  });
  const u2 = await service.registerUser({
    firstName: "رضا",
    lastName: "کریمی",
    phone: "09181110002",
    nationalId: "0012345679",
    password: "StrongPassword2!",
    confirmPassword: "StrongPassword2!",
  });
  assert.equal(u1.ok, true);
  assert.equal(u2.ok, true);
  assert.ok(ownerToken);
  return { user1: u1.data, user2: u2.data };
}

test("Barg-Rizan videos default newest-first with 10 videos, support all 5 sorts, real view tracking, dedupe, likes, comments, and persist across reload", async () => {
  const { dir, storePath } = makeTempStore();
  let clock = 1_766_000_000_000;
  const nowFn = () => clock;

  try {
    const service = new BetmoAuthService({ storePath, nowFn });
    await service.bootstrapOwnerIfNeeded({
      username: "owner_br",
      initialPassword: "OwnerPassword#123",
    });
    const loginAdmin = await service.loginAdmin({
      username: "owner_br",
      password: "OwnerPassword#123",
    });
    assert.equal(loginAdmin.ok, true);
    const rotated = service.changePassword({
      token: loginAdmin.data.token,
      newPassword: "OwnerPasswordRotated#2026!",
      confirmPassword: "OwnerPasswordRotated#2026!",
    });
    assert.equal(rotated.ok, true);
    const ownerToken = rotated.data.token;

    const { user1, user2 } = await createAuthedUsers(service, ownerToken);

    // Seed 10 archive videos sequentially at distinct server timestamps
    for (let i = 1; i <= 10; i++) {
      clock += 60_000; // 1 minute apart
      const currentCfg = service.getPortalConfig().data.mok_barg_rizan_videos || { items: [] };
      const nextItems = [
        ...currentCfg.items,
        {
          id: `br_v${i}`,
          title: `ویدیو ${i}`,
          description: `اجرای شماره ${i}`,
          videoUrl: `https://example.com/v${i}.mp4`,
          published: true,
          sortOrder: i,
        },
      ];
      const saveRes = service.savePortalConfig({
        token: ownerToken,
        key: "mok_barg_rizan_videos",
        value: { items: nextItems },
      });
      assert.equal(saveRes.ok, true);
    }

    // 1. Default sort: newest (10) first, oldest (1) last
    const newestRes = service.listBargRizanVideos({ sort: "newest", page: 1, pageSize: 20 });
    assert.equal(newestRes.ok, true);
    assert.equal(newestRes.data.total, 10);
    assert.equal(newestRes.data.items[0].id, "br_v10");
    assert.equal(newestRes.data.items[9].id, "br_v1");

    // 2. Oldest to newest
    const oldestRes = service.listBargRizanVideos({ sort: "oldest", page: 1, pageSize: 20 });
    assert.equal(oldestRes.data.items[0].id, "br_v1");
    assert.equal(oldestRes.data.items[9].id, "br_v10");

    // Pagination check
    const page1 = service.listBargRizanVideos({ sort: "newest", page: 1, pageSize: 4 });
    const page2 = service.listBargRizanVideos({ sort: "newest", page: 2, pageSize: 4 });
    assert.equal(page1.data.items.length, 4);
    assert.equal(page1.data.hasMore, true);
    assert.equal(page2.data.items[0].id, "br_v6");

    // 3. Real view tracking: guest rejected
    const guestView = service.recordBargRizanVideoView({
      token: "",
      videoId: "br_v3",
      videoType: "ARCHIVE",
      watchedMs: 10_000,
    });
    assert.equal(guestView.ok, false);
    assert.equal(guestView.status, 401);

    // Below threshold NOT counted
    const shortView = service.recordBargRizanVideoView({
      token: user1.token,
      videoId: "br_v3",
      videoType: "ARCHIVE",
      watchedMs: 1_500,
      durationMs: 60_000,
      percentWatched: 2.5,
    });
    assert.equal(shortView.ok, true);
    assert.equal(shortView.data.counted, false);
    assert.equal(shortView.data.reason, "THRESHOLD_NOT_MET");
    assert.equal(shortView.data.viewCount, 0);

    // Valid watch counted
    const v1User1 = service.recordBargRizanVideoView({
      token: user1.token,
      videoId: "br_v3",
      videoType: "ARCHIVE",
      watchedMs: 6_000,
      durationMs: 60_000,
    });
    assert.equal(v1User1.data.counted, true);
    assert.equal(v1User1.data.viewCount, 1);

    // Duplicate within cooldown window NOT counted
    clock += 2 * 60_000;
    const dupView = service.recordBargRizanVideoView({
      token: user1.token,
      videoId: "br_v3",
      videoType: "ARCHIVE",
      watchedMs: 8_000,
      durationMs: 60_000,
    });
    assert.equal(dupView.data.counted, false);
    assert.equal(dupView.data.reason, "DUPLICATE_WITHIN_WINDOW");
    assert.equal(dupView.data.viewCount, 1);

    // Second user view counted
    const v1User2 = service.recordBargRizanVideoView({
      token: user2.token,
      videoId: "br_v3",
      videoType: "ARCHIVE",
      watchedMs: 2_000,
      durationMs: 5_000,
      percentWatched: 40, // >= 30% threshold for short video
    });
    assert.equal(v1User2.data.counted, true);
    assert.equal(v1User2.data.viewCount, 2);

    // After cooldown expires (31 mins), user1 can count another view
    clock += 31 * 60_000;
    const afterCooldown = service.recordBargRizanVideoView({
      token: user1.token,
      videoId: "br_v3",
      videoType: "ARCHIVE",
      watchedMs: 7_000,
      durationMs: 60_000,
    });
    assert.equal(afterCooldown.data.counted, true);
    assert.equal(afterCooldown.data.viewCount, 3);

    // Single view on br_v7
    service.recordBargRizanVideoView({
      token: user1.token,
      videoId: "br_v7",
      videoType: "ARCHIVE",
      watchedMs: 6_000,
    });

    const mostViewed = service.listBargRizanVideos({ sort: "most_viewed" });
    assert.equal(mostViewed.data.items[0].id, "br_v3");
    assert.equal(mostViewed.data.items[0].viewCount, 3);
    assert.equal(mostViewed.data.items[1].id, "br_v7");
    assert.equal(mostViewed.data.items[1].viewCount, 1);

    // 4. Likes: unique per user, toggle/unlike decrements
    const l1 = service.toggleBargRizanVideoLike({ token: user1.token, videoId: "br_v5", videoType: "ARCHIVE", action: "like" });
    const l1Dup = service.toggleBargRizanVideoLike({ token: user1.token, videoId: "br_v5", videoType: "ARCHIVE", action: "like" });
    const l2 = service.toggleBargRizanVideoLike({ token: user2.token, videoId: "br_v5", videoType: "ARCHIVE", action: "like" });
    assert.equal(l1.data.likesCount, 1);
    assert.equal(l1Dup.data.likesCount, 1); // no duplicate!
    assert.equal(l2.data.likesCount, 2);

    service.toggleBargRizanVideoLike({ token: user1.token, videoId: "br_v2", videoType: "ARCHIVE", action: "like" });
    let mostLiked = service.listBargRizanVideos({ sort: "most_liked", token: user1.token });
    assert.equal(mostLiked.data.items[0].id, "br_v5");
    assert.equal(mostLiked.data.items[0].likesCount, 2);
    assert.equal(mostLiked.data.items[0].likedByMe, true);

    // Unlike updates count immediately
    const unlikeRes = service.toggleBargRizanVideoLike({ token: user2.token, videoId: "br_v5", videoType: "ARCHIVE", action: "unlike" });
    assert.equal(unlikeRes.data.likesCount, 1);
    assert.equal(unlikeRes.data.likedByMe, false);

    // 5. Comments: add, sort most_commented, ownership check on delete, decrement on delete
    const c1 = service.addBargRizanVideoComment({ token: user1.token, videoId: "br_v4", videoType: "ARCHIVE", body: "اجرای فوق‌العاده!" });
    const c2 = service.addBargRizanVideoComment({ token: user2.token, videoId: "br_v4", videoType: "ARCHIVE", body: "صدابرداری عالی بود" });
    assert.equal(c1.ok, true);
    assert.equal(c2.data.commentsCount, 2);

    service.addBargRizanVideoComment({ token: user1.token, videoId: "br_v8", videoType: "ARCHIVE", body: "زیبا" });
    let mostCommented = service.listBargRizanVideos({ sort: "most_commented" });
    assert.equal(mostCommented.data.items[0].id, "br_v4");
    assert.equal(mostCommented.data.items[0].commentsCount, 2);

    // user1 cannot delete user2's comment
    const forbiddenDel = service.deleteBargRizanVideoComment({
      token: user1.token,
      videoId: "br_v4",
      videoType: "ARCHIVE",
      commentId: c2.data.comment.id,
    });
    assert.equal(forbiddenDel.ok, false);
    assert.equal(forbiddenDel.status, 403);

    // user2 deletes own comment -> count decrements
    const ownDel = service.deleteBargRizanVideoComment({
      token: user2.token,
      videoId: "br_v4",
      videoType: "ARCHIVE",
      commentId: c2.data.comment.id,
    });
    assert.equal(ownDel.ok, true);
    assert.equal(ownDel.data.commentsCount, 1);

    // 6. Persistence across fresh service instance (simulating logout/restart/re-login)
    const reloaded = new BetmoAuthService({ storePath, nowFn });
    const synced = reloaded.getPortalSync({ token: user1.token });
    const syncedBrV3 = synced.data.portalConfig.mok_barg_rizan_videos.items.find((v) => v.id === "br_v3");
    const syncedBrV5 = synced.data.portalConfig.mok_barg_rizan_videos.items.find((v) => v.id === "br_v5");
    const syncedBrV4 = synced.data.portalConfig.mok_barg_rizan_videos.items.find((v) => v.id === "br_v4");
    assert.equal(syncedBrV3.viewCount, 3);
    assert.equal(syncedBrV5.likesCount, 1);
    assert.equal(syncedBrV5.likedByMe, true);
    assert.equal(syncedBrV4.commentsCount, 1);

    // 7. HTTP route smoke test
    const server = createBetmoHttpServer(reloaded, "file");
    await new Promise((resolve) => server.listen(0, "127.0.0.1", resolve));
    const { port } = server.address();
    try {
      const httpRes = await fetch(`http://127.0.0.1:${port}/api/portal/barg-rizan/videos?sort=most_viewed&page=1&pageSize=5`);
      assert.equal(httpRes.status, 200);
      const body = await httpRes.json();
      assert.equal(body.items[0].id, "br_v3");
      assert.equal(body.items[0].viewCount, 3);
    } finally {
      server.close();
    }
  } finally {
    fs.rmSync(dir, { recursive: true, force: true });
  }
});
