import test from "node:test";
import assert from "node:assert/strict";
import {
  LIVE_HALL_THEME_PRESETS,
  LIVE_RING_SEMANTIC_GREEN,
  controlHallLive,
  evaluateMusicHallSchedules,
  getHallLiveMonitoring,
  getLiveHallsTheme,
  joinHallLive,
  listLiveMusicHalls,
  listMusicHalls,
  saveLiveHallsTheme,
  setHallStatus,
  startHallLive,
  transitionHallLifecycle,
  upsertMusicHall,
  blockUserInHall,
  postHallComment,
  deleteHallCommentSoft,
  toggleHallFollow,
  setHallFollowNotifications,
  getMusicHallDetail,
} from "../src/musicHallsModule.mjs";
import { HallLiveWsCoordinator } from "../src/hallLiveWsServer.mjs";

function makeMockAuthService() {
  return {
    tokenSecret: "test-secret-key-for-live-halls-v2",
    state: {
      musicHalls: [],
      musicHallEvents: [],
      musicHallMedia: [],
      musicHallLivestreams: [],
      musicHallComments: [],
      musicHallLikes: [],
      musicHallViewers: [],
      musicHallFollowers: [],
      musicHallSchedules: [],
      musicHallGuests: [],
      musicHallReports: [],
      musicHallBlocks: [],
      musicHallAuditLogs: [],
    },
    _persist() {},
    _recordAuditLog() {},
    verifyToken() {
      return { ok: false };
    },
  };
}

const ownerAuth = {
  ok: true,
  admin: { id: "adm_1", username: "owner", displayName: "مالک سیستم", role: "OWNER", permissions: ["ALL"] },
};
const unprivilegedAdmin = {
  ok: true,
  admin: { id: "adm_2", username: "scoped", displayName: "مدیر محدود", role: "EDITOR", managedOrganizationId: "org_other", permissions: ["NEWS"] },
};

function decodeJwtPayload(jwt) {
  const parts = String(jwt || "").split(".");
  assert.equal(parts.length, 3, "Expected 3-part LiveKit JWT");
  return JSON.parse(Buffer.from(parts[1], "base64url").toString("utf8"));
}

test("Live Halls 2.0: CRUD with custom event_type, performer, coords, links, and discovery events", () => {
  const svc = makeMockAuthService();
  const discoveryEvents = [];
  const res = upsertMusicHall(svc, {
    auth: ownerAuth,
    nowMs: 1_700_000_000_000,
    discoveryBroadcaster: (ev) => discoveryEvents.push(ev),
    payload: {
      name: "تالار قصر طلایی",
      event_type: "مراسم ویژه شب موسیقی سنتی",
      location: "کرمانشاه، بلوار مصطفی امامی",
      address: "پلاک ۲۴",
      latitude: 34.3277,
      longitude: 47.0778,
      event_date: "1405/09/10",
      start_time: "19:30",
      end_time: "23:30",
      performer_name: "استاد علی رضایی",
      performer_image_url: "https://example.com/p.jpg",
      external_links: [
        { label: "اینستاگرام", url: "https://instagram.com/mok" },
        { label: "خطرناک", url: "javascript:alert(1)" },
      ],
      status: "INACTIVE",
    },
  });
  assert.equal(res.ok, true);
  assert.equal(res.status, 201);
  assert.equal(res.data.hall.event_type, "مراسم ویژه شب موسیقی سنتی");
  assert.equal(res.data.hall.latitude, 34.3277);
  assert.equal(res.data.hall.external_links.length, 1);
  assert.equal(discoveryEvents[0].type, "HALL_CREATED");

  // Unauthorized admin rejected
  const denied = upsertMusicHall(svc, { auth: unprivilegedAdmin, payload: { name: "هک" } });
  assert.equal(denied.ok, false);
  assert.equal(denied.status, 403);
});

test("Live Halls 2.0: Lifecycle transitions, countdown never auto-grants LIVE, duplicate start idempotent", () => {
  const svc = makeMockAuthService();
  const now = 1_700_000_000_000;
  const discoveryEvents = [];
  const liveEvents = [];

  const created = upsertMusicHall(svc, {
    auth: ownerAuth,
    nowMs: now,
    payload: { name: "باغ تالار سپید", status: "INACTIVE" },
  });
  const hallId = created.data.hall.hall_id;

  // Schedule for future
  const sched = transitionHallLifecycle(svc, {
    auth: ownerAuth,
    hallId,
    action: "SCHEDULE",
    payload: { scheduled_start_epoch_ms: now + 60_000, reason: "مراسم آغاز می‌شود" },
    nowMs: now,
    discoveryBroadcaster: (e) => discoveryEvents.push(e),
  });
  assert.equal(sched.ok, true);
  assert.equal(sched.data.hall.status, "SCHEDULED");

  // Enter countdown
  const cd = transitionHallLifecycle(svc, {
    auth: ownerAuth,
    hallId,
    action: "START_COUNTDOWN",
    nowMs: now + 10_000,
    discoveryBroadcaster: (e) => discoveryEvents.push(e),
  });
  assert.equal(cd.ok, true);
  assert.equal(cd.data.hall.status, "COUNTDOWN");

  // Countdown reaches zero -> MUST become OPEN (ready), NEVER LIVE automatically!
  evaluateMusicHallSchedules(svc, now + 120_000);
  const afterSweep = listMusicHalls(svc, { isAdmin: false, nowMs: now + 120_000 }).data.items[0];
  assert.notEqual(afterSweep.status, "LIVE");
  assert.equal(afterSweep.has_active_live, false);

  // Manual start during countdown/open succeeds
  const started1 = transitionHallLifecycle(svc, {
    auth: ownerAuth,
    hallId,
    action: "START_NOW",
    payload: { title: "پخش زنده باغ سپید" },
    nowMs: now + 125_000,
    liveBroadcaster: (id, e) => liveEvents.push({ id, e }),
    discoveryBroadcaster: (e) => discoveryEvents.push(e),
  });
  assert.equal(started1.ok, true);
  assert.equal(started1.data.live.status, "LIVE");

  // Duplicate start is idempotent (reuses active live session)
  const started2 = startHallLive(svc, {
    auth: ownerAuth,
    hallId,
    nowMs: now + 130_000,
  });
  assert.equal(started2.ok, true);
  assert.equal(started2.data.reused, true);
  assert.equal(started2.data.live.live_id, started1.data.live.live_id);

  // Postpone works cleanly
  const postponed = transitionHallLifecycle(svc, {
    auth: ownerAuth,
    hallId,
    action: "POSTPONE",
    payload: { scheduled_start_epoch_ms: now + 500_000, reason: "تأخیر ۳۰ دقیقه‌ای" },
    nowMs: now + 135_000,
    discoveryBroadcaster: (e) => discoveryEvents.push(e),
  });
  assert.equal(postponed.ok, true);
  assert.equal(postponed.data.hall.status, "SCHEDULED");

  // Restart & cancel -> terminates live session cleanly
  const restarted = startHallLive(svc, { auth: ownerAuth, hallId, payload: { force_new: true }, nowMs: now + 140_000 });
  const cancelled = transitionHallLifecycle(svc, {
    auth: ownerAuth,
    hallId,
    action: "CANCEL",
    payload: { reason: "لغو به دلیل شرایط جوی" },
    nowMs: now + 145_000,
    liveBroadcaster: (id, e) => liveEvents.push({ id, e }),
    discoveryBroadcaster: (e) => discoveryEvents.push(e),
  });
  assert.equal(cancelled.ok, true);
  assert.equal(cancelled.data.hall.status, "CANCELLED");

  // Viewer cannot join cancelled hall's live
  const blockedJoin = joinHallLive(svc, { hallId, liveId: restarted.data.live.live_id, nowMs: now + 146_000 });
  assert.equal(blockedJoin.ok, false);
  assert.equal(blockedJoin.status, 403);
});

test("Live Halls 2.0: One-way LiveKit JWT token grants (broadcaster vs viewer)", () => {
  const prevUrl = process.env.LIVEKIT_PUBLIC_WSS_URL;
  const prevKey = process.env.LIVEKIT_API_KEY;
  const prevSecret = process.env.LIVEKIT_API_SECRET;
  process.env.LIVEKIT_PUBLIC_WSS_URL = "wss://live.mok.test";
  process.env.LIVEKIT_API_KEY = "lk_key_test";
  process.env.LIVEKIT_API_SECRET = "lk_secret_test_1234567890";

  try {
    const svc = makeMockAuthService();
    const hall = upsertMusicHall(svc, {
      auth: ownerAuth,
      payload: { name: "تالار آریا", status: "OPEN" },
    }).data.hall;

    const startRes = startHallLive(svc, { auth: ownerAuth, hallId: hall.hall_id, payload: { title: "اجرای آریا" } });
    assert.equal(startRes.ok, true);
    assert.equal(startRes.data.sfu.sfuMode, "LIVEKIT_SFU");
    assert.equal(startRes.data.sfu.canPublish, true);
    const hostClaims = decodeJwtPayload(startRes.data.sfu.sfuToken);
    assert.equal(hostClaims.video.canPublish, true);
    assert.equal(hostClaims.video.canSubscribe, true);
    assert.deepEqual(hostClaims.video.canPublishSources, ["camera", "microphone"]);

    const joinRes = joinHallLive(svc, {
      hallId: hall.hall_id,
      liveId: startRes.data.live.live_id,
    });
    assert.equal(joinRes.ok, true);
    assert.equal(joinRes.data.sfu.canPublish, false);
    const viewerClaims = decodeJwtPayload(joinRes.data.sfu.sfuToken);
    assert.equal(viewerClaims.video.canPublish, false);
    assert.equal(viewerClaims.video.canSubscribe, true);
    assert.equal(viewerClaims.video.canPublishData, true);
    assert.deepEqual(viewerClaims.video.canPublishSources || [], []);

    // End live transitions hall to FINISHED by default
    const endRes = controlHallLive(svc, {
      auth: ownerAuth,
      hallId: hall.hall_id,
      liveId: startRes.data.live.live_id,
      action: "END",
    });
    assert.equal(endRes.ok, true);
    assert.equal(endRes.data.hall_status, "FINISHED");
  } finally {
    if (prevUrl === undefined) delete process.env.LIVEKIT_PUBLIC_WSS_URL;
    else process.env.LIVEKIT_PUBLIC_WSS_URL = prevUrl;
    if (prevKey === undefined) delete process.env.LIVEKIT_API_KEY;
    else process.env.LIVEKIT_API_KEY = prevKey;
    if (prevSecret === undefined) delete process.env.LIVEKIT_API_SECRET;
    else process.env.LIVEKIT_API_SECRET = prevSecret;
  }
});

test("Live Halls 2.0: Theme persistence, presets, and green LIVE ring invariant", () => {
  const svc = makeMockAuthService();
  const broadcasts = [];

  const initial = getLiveHallsTheme(svc);
  assert.equal(initial.data.theme.preset_key, "MOK_BLACK_GOLD");
  assert.equal(initial.data.theme.colors.live_ring, LIVE_RING_SEMANTIC_GREEN);
  assert.ok(Object.keys(LIVE_HALL_THEME_PRESETS).length >= 4);

  const updated = saveLiveHallsTheme(svc, {
    auth: ownerAuth,
    discoveryBroadcaster: (ev) => broadcasts.push(ev),
    payload: {
      preset_key: "CUSTOM",
      custom_colors: {
        background: "#120A1A",
        primary_accent: "#E879F9",
        live_ring: "#FF0000", // MUST be overridden back to semantic green!
      },
    },
  });
  assert.equal(updated.ok, true);
  assert.equal(updated.data.theme.preset_key, "CUSTOM");
  assert.equal(updated.data.theme.colors.background, "#120A1A");
  assert.equal(updated.data.theme.colors.primary_accent, "#E879F9");
  assert.equal(updated.data.theme.colors.live_ring, LIVE_RING_SEMANTIC_GREEN);
  assert.equal(broadcasts[0].type, "HALL_THEME_UPDATED");

  // Unauthorized admin cannot change theme
  const denied = saveLiveHallsTheme(svc, { auth: unprivilegedAdmin, payload: { preset_key: "PURPLE_PINK" } });
  assert.equal(denied.ok, false);
  assert.equal(denied.status, 403);
});

test("Live Halls 2.0: Public listing keeps inactive/scheduled for circle row, live_count counts ONLY active LIVE", () => {
  const svc = makeMockAuthService();
  const hLive = upsertMusicHall(svc, { auth: ownerAuth, payload: { name: "زنده", status: "OPEN" } }).data.hall;
  upsertMusicHall(svc, { auth: ownerAuth, payload: { name: "غیرفعال", status: "INACTIVE" } });
  upsertMusicHall(svc, { auth: ownerAuth, payload: { name: "زمان‌بندی‌شده", status: "SCHEDULED" } });
  upsertMusicHall(svc, { auth: ownerAuth, payload: { name: "پایان‌یافته", status: "FINISHED" } });
  upsertMusicHall(svc, { auth: ownerAuth, payload: { name: "بایگانی‌شده", status: "ARCHIVED" } });

  startHallLive(svc, { auth: ownerAuth, hallId: hLive.hall_id });

  const pub = listMusicHalls(svc, { isAdmin: false });
  assert.equal(pub.ok, true);
  assert.equal(pub.data.total, 4); // ARCHIVED hidden from public
  assert.equal(pub.data.live_count, 1);
  assert.equal(pub.data.items[0].hall_id, hLive.hall_id);
  assert.equal(pub.data.items[0].has_active_live, true);
});

test("Live Halls 2.0: Moderation (comment delete, block user) & monitoring diagnostics", () => {
  const svc = makeMockAuthService();
  const ws = new HallLiveWsCoordinator(svc);
  const hall = upsertMusicHall(svc, { auth: ownerAuth, payload: { name: "تالار نظارت", status: "OPEN" } }).data.hall;
  const live = startHallLive(svc, { auth: ownerAuth, hallId: hall.hall_id }).data.live;

  // Registered user posts comment
  const userAuth = { ok: true, user: { id: "u_77", username: "sahar", displayName: "سحر محمدی" } };
  const cmt = postHallComment(svc, {
    hallId: hall.hall_id,
    targetType: "LIVE",
    targetId: live.live_id,
    body: "اجرای فوق‌العاده‌ای بود!",
    userAuth,
  });
  assert.equal(cmt.ok, true);

  // Admin blocks user & deletes comment
  const blk = blockUserInHall(svc, {
    auth: ownerAuth,
    hallId: hall.hall_id,
    commentId: cmt.data.comment.comment_id,
    reason: "تخلف",
    active: true,
  });
  assert.equal(blk.ok, true);

  const del = deleteHallCommentSoft(svc, {
    auth: ownerAuth,
    hallId: hall.hall_id,
    commentId: cmt.data.comment.comment_id,
  });
  assert.equal(del.ok, true);

  // Blocked user cannot comment or join
  const deniedCmt = postHallComment(svc, {
    hallId: hall.hall_id,
    targetType: "LIVE",
    targetId: live.live_id,
    body: "دوباره",
    userAuth,
  });
  assert.equal(deniedCmt.ok, false);
  assert.equal(deniedCmt.status, 403);

  const mon = getHallLiveMonitoring(svc, { auth: ownerAuth, hallId: hall.hall_id, wsCoordinator: ws });
  assert.equal(mon.ok, true);
  assert.equal(mon.data.blocked_users_count, 1);
  assert.equal(mon.data.has_active_live, true);
  assert.ok(mon.data.recent_moderation_events.length >= 2);

  // Clean deactivation ends live
  const deact = setHallStatus(svc, { auth: ownerAuth, hallId: hall.hall_id, status: "INACTIVE" });
  assert.equal(deact.data.hall.has_active_live, false);
});

test("Live Halls 2.0: Separate catalog (all 25 non-archived halls) vs live-only feed", () => {
  const svc = makeMockAuthService();
  const statusCycle = ["INACTIVE", "SCHEDULED", "COUNTDOWN", "OPEN", "FINISHED", "CANCELLED"];
  const createdIds = [];
  for (let i = 1; i <= 25; i++) {
    const status = statusCycle[(i - 1) % statusCycle.length];
    const res = upsertMusicHall(svc, {
      auth: ownerAuth,
      payload: { name: `تالار ${i}`, cover_image_url: `https://cdn.example.com/hall_${i}.jpg`, status },
    });
    assert.equal(res.ok, true);
    createdIds.push(res.data.hall.hall_id);
  }
  startHallLive(svc, { auth: ownerAuth, hallId: createdIds[0], payload: { title: "پخش اول" } });
  startHallLive(svc, { auth: ownerAuth, hallId: createdIds[5], payload: { title: "پخش دوم" } });

  const catalog = listMusicHalls(svc, { isAdmin: false });
  assert.equal(catalog.ok, true);
  assert.equal(catalog.data.items.length, 25, "All 25 non-archived halls must be returned with no limit");
  assert.equal(catalog.data.live_count, 2);

  const liveOnly = listLiveMusicHalls(svc);
  assert.equal(liveOnly.ok, true);
  assert.equal(liveOnly.data.items.length, 2, "Live-only endpoint must return strictly 2 broadcasting halls");
  assert.ok(liveOnly.data.items.every((h) => h.status === "LIVE" && h.has_active_live));
});

test("Halls Upgrade: 10+ distinct themes, MOK_SIGNATURE toggle, per-hall override & revert", () => {
  const svc = makeMockAuthService();
  const keys = Object.keys(LIVE_HALL_THEME_PRESETS);
  assert.ok(keys.length >= 12, `Expected at least 12 theme presets, got ${keys.length}`);
  for (const required of [
    "GOLDEN_ROYAL",
    "ROSE_GARDEN",
    "MIDNIGHT_LUXURY",
    "PERSIAN_HERITAGE",
    "CRYSTAL_BLUE",
    "EMERALD_PALACE",
    "PURPLE_GALAXY",
    "ROMANTIC_NIGHT",
    "MINIMAL_GOLD",
    "FLORAL_FANTASY",
    "MOK_SIGNATURE",
  ]) {
    assert.ok(LIVE_HALL_THEME_PRESETS[required], `Missing preset ${required}`);
    assert.equal(LIVE_HALL_THEME_PRESETS[required].live_ring, LIVE_RING_SEMANTIC_GREEN);
  }
  assert.equal(LIVE_HALL_THEME_PRESETS.MOK_SIGNATURE.is_html_theme, true);
  assert.equal(LIVE_HALL_THEME_PRESETS.MOK_SIGNATURE.asset_name, "queen_of_the_night.html");

  // Global save & revert
  const s1 = saveLiveHallsTheme(svc, { auth: ownerAuth, payload: { preset_key: "PERSIAN_HERITAGE" } });
  assert.equal(s1.ok, true);
  assert.equal(s1.data.theme.preset_key, "PERSIAN_HERITAGE");
  assert.equal(s1.data.theme.has_previous_theme, true);
  assert.equal(s1.data.theme.previous_preset_key, "MOK_BLACK_GOLD");

  // Disable MOK_SIGNATURE globally -> attempting to select it must fail cleanly
  const disabledSig = saveLiveHallsTheme(svc, {
    auth: ownerAuth,
    payload: { preset_key: "MOK_SIGNATURE", mok_signature_enabled: false },
  });
  assert.equal(disabledSig.ok, false);
  assert.equal(disabledSig.code, "MOK_SIGNATURE_DISABLED");

  // Per-hall theme override (does not mutate global theme)
  const hall = upsertMusicHall(svc, { auth: ownerAuth, payload: { name: "تالار ارکیده", status: "OPEN" } }).data.hall;
  const hallSave = saveLiveHallsTheme(svc, {
    auth: ownerAuth,
    payload: { hall_id: hall.hall_id, preset_key: "ROSE_GARDEN" },
  });
  assert.equal(hallSave.ok, true);
  assert.equal(hallSave.data.has_custom_theme, true);
  assert.equal(hallSave.data.theme.preset_key, "ROSE_GARDEN");

  const globalCheck = getLiveHallsTheme(svc);
  assert.equal(globalCheck.data.theme.preset_key, "PERSIAN_HERITAGE");

  const detailCheck = getMusicHallDetail(svc, { hallId: hall.hall_id, incrementView: false });
  assert.equal(detailCheck.data.hall.theme.preset_key, "ROSE_GARDEN");
  assert.equal(detailCheck.data.hall.has_custom_theme, true);

  // Revert per-hall theme to previous
  const hallSave2 = saveLiveHallsTheme(svc, {
    auth: ownerAuth,
    payload: { hall_id: hall.hall_id, preset_key: "EMERALD_PALACE" },
  });
  assert.equal(hallSave2.data.theme.preset_key, "EMERALD_PALACE");
  const reverted = saveLiveHallsTheme(svc, {
    auth: ownerAuth,
    payload: { hall_id: hall.hall_id, revert: true },
  });
  assert.equal(reverted.ok, true);
  assert.equal(reverted.data.theme.preset_key, "ROSE_GARDEN");

  // Reset per-hall back to global theme
  const reset = saveLiveHallsTheme(svc, {
    auth: ownerAuth,
    payload: { hall_id: hall.hall_id, reset_to_global: true },
  });
  assert.equal(reset.ok, true);
  assert.equal(reset.data.has_custom_theme, false);
  assert.equal(reset.data.theme.preset_key, "PERSIAN_HERITAGE");
});

test("Halls Upgrade: Follower-only deduplicated live-start notifications route to HALL_DETAIL", () => {
  const svc = makeMockAuthService();
  svc.state.notifications = [];
  const hall = upsertMusicHall(svc, { auth: ownerAuth, payload: { name: "تالار فیروزه", status: "OPEN" } }).data.hall;

  const userA = { ok: true, user: { id: "u_alice", username: "alice", displayName: "آلیس" } };
  const userB = { ok: true, user: { id: "u_bob", username: "bob", displayName: "بابک" } };
  const userC = { ok: true, user: { id: "u_charlie", username: "charlie", displayName: "سارا" } };

  // Alice follows (notifications ON by default)
  const fA = toggleHallFollow(svc, { hallId: hall.hall_id, userAuth: userA });
  assert.equal(fA.ok, true);
  assert.equal(fA.data.following, true);
  assert.equal(fA.data.notifications_enabled, true);

  // Bob follows then turns notifications OFF
  toggleHallFollow(svc, { hallId: hall.hall_id, userAuth: userB });
  const prefB = setHallFollowNotifications(svc, { hallId: hall.hall_id, enabled: false, userAuth: userB });
  assert.equal(prefB.ok, true);
  assert.equal(prefB.data.notifications_enabled, false);

  // Charlie does NOT follow
  const started = startHallLive(svc, { auth: ownerAuth, hallId: hall.hall_id, payload: { title: "شب موسیقی" } });
  assert.equal(started.ok, true);
  assert.equal(started.data.notified_followers_count, 1);

  assert.equal(svc.state.notifications.length, 1);
  const ntf = svc.state.notifications[0];
  assert.equal(ntf.targetUserId, "u_alice");
  assert.equal(ntf.routeKey, `HALL_DETAIL:${hall.hall_id}`);
  assert.ok(ntf.body.includes("تالار فیروزه"));

  // Duplicate start call must NOT duplicate notification
  const dup = startHallLive(svc, { auth: ownerAuth, hallId: hall.hall_id, payload: { title: "شب موسیقی" } });
  assert.equal(dup.data.reused, true);
  assert.equal(svc.state.notifications.length, 1);

  // Verify userC never received a notification
  assert.equal(svc.state.notifications.some((n) => n.targetUserId === userC.user.id), false);
});

