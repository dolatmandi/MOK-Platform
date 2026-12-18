import assert from "node:assert/strict";
import test from "node:test";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import { BetmoAuthService } from "../src/authCore.mjs";

const HOUR_MS = 60 * 60 * 1000;
const DAY_MS = 24 * HOUR_MS;

async function setupFixture() {
  const dir = fs.mkdtempSync(path.join(os.tmpdir(), "mok-soc-events-"));
  let currentNow = Date.UTC(2026, 5, 10, 10, 0, 0);
  const svc = new BetmoAuthService({
    dataFile: path.join(dir, "state.json"),
    mediaDir: path.join(dir, "media"),
    jwtSecret: "test-secret-social-events-0123456789abcdef",
    nowFn: () => currentNow,
  });

  // Legacy countdown timer & event that MUST remain untouched
  if (!svc.state.cmsItems) svc.state.cmsItems = {};
  if (!Array.isArray(svc.state.cmsItems.events)) svc.state.cmsItems.events = [];
  if (!Array.isArray(svc.state.cmsItems.event_countdown_timers)) svc.state.cmsItems.event_countdown_timers = [];
  svc.state.cmsItems.events.push({
    id: "ev_legacy_1",
    title: "رویداد قدیمی حفظ‌شده",
    status: "PUBLISHED",
    startEpochMs: currentNow + 5 * DAY_MS,
    active: true,
  });
  svc.state.cmsItems.event_countdown_timers.push({
    id: "timer_legacy_1",
    eventId: "ev_legacy_1",
    title: "شمارنده قدیمی",
    targetEpochMs: currentNow + 5 * DAY_MS,
    categoryScope: "ALL",
    displayPlacement: "HOME_AND_EVENT",
    active: true,
  });

  const makeNationalId = (nineDigits) => {
    const digits = String(nineDigits).padStart(9, "0").slice(0, 9).split("").map(Number);
    const sum = digits.reduce((acc, d, i) => acc + d * (10 - i), 0);
    const rem = sum % 11;
    const check = rem < 2 ? rem : 11 - rem;
    return digits.join("") + String(check);
  };

  const boot = await svc.bootstrapOwnerIfNeeded({
    username: "owner_ev",
    initialPassword: "StrongOwnerPassword!123",
  });
  assert.equal(boot.created, true);
  const ownerLogin = await svc.loginAdmin({ username: "owner_ev", password: "StrongOwnerPassword!123" });
  assert.equal(ownerLogin.ok, true, JSON.stringify(ownerLogin));
  let ownerToken = ownerLogin.data.token;
  if (ownerLogin.data.mustChangePassword) {
    const ch = await svc.changePassword({
      token: ownerToken,
      newPassword: "RotatedOwnerPassword!456",
      confirmPassword: "RotatedOwnerPassword!456",
    });
    assert.equal(ch.ok, true, JSON.stringify(ch));
    const ownerRelogin = await svc.loginAdmin({ username: "owner_ev", password: "RotatedOwnerPassword!456" });
    assert.equal(ownerRelogin.ok, true, JSON.stringify(ownerRelogin));
    ownerToken = ownerRelogin.data.token;
  }

  const reg = async (phone, firstName, lastName, nidPrefix, publicUsername) => {
    const r = await svc.registerUser({
      firstName,
      lastName,
      phone,
      nationalId: makeNationalId(nidPrefix),
      password: "UserPass!12345",
      confirmPassword: "UserPass!12345",
      publicUsername,
    });
    assert.equal(r.ok, true, JSON.stringify(r));
    const l = await svc.loginUser({ phone, password: "UserPass!12345" });
    assert.equal(l.ok, true, JSON.stringify(l));
    const userId = l.data?.userId || l.data?.user?.userId || l.data?.profile?.userId || r.data?.userId || r.data?.profile?.userId || "";
    assert.ok(userId, `Missing userId in ${JSON.stringify(l.data)}`);
    return { token: l.data.token, userId };
  };

  const memberA = await reg("09180001001", "سارا", "نوازنده", "325001101", "sara_player");
  const memberB = await reg("09180001002", "رضا", "خواننده", "325001102", "reza_singer");
  const outsider = await reg("09180001003", "امید", "مهمان", "325001103", "omid_guest");

  // Join & approve memberA in CLUB/club_pop
  const joinA = svc.joinOrRequestSocialSpace({
    token: memberA.token,
    sectionType: "CLUB",
    sectionId: "club_pop",
    sectionTitle: "کلوب پاپ",
  });
  assert.equal(joinA.ok, true, JSON.stringify(joinA));
  if (joinA.data?.membership?.status !== "ACTIVE") {
    const mId = joinA.data?.membership?.recordId || joinA.data?.membership?.id;
    if (mId) {
      svc.reviewSocialSpaceMembershipRequest({
        token: ownerToken,
        sectionType: "CLUB",
        sectionId: "club_pop",
        membershipId: mId,
        action: "APPROVE",
      });
    }
  }

  // Promote memberA to COMMUNITY_MANAGER of CLUB/club_pop ONLY
  const promote = svc.updateSocialSpaceMemberRole({
    token: ownerToken,
    sectionType: "CLUB",
    sectionId: "club_pop",
    targetUserId: memberA.userId,
    role: "COMMUNITY_MANAGER",
  });
  assert.equal(promote.ok, true, JSON.stringify(promote));

  // Join & approve memberB in CLUB/club_pop
  const joinB = svc.joinOrRequestSocialSpace({
    token: memberB.token,
    sectionType: "CLUB",
    sectionId: "club_pop",
    sectionTitle: "کلوب پاپ",
  });
  const approveIfNeeded = (joinRes) => {
    const mId =
      joinRes.data?.membershipId ||
      joinRes.data?.requestId ||
      joinRes.data?.id ||
      joinRes.data?.membership?.recordId ||
      joinRes.data?.membership?.id ||
      joinRes.data?.request?.id;
    const status = joinRes.data?.status || joinRes.data?.membership?.status || "";
    if (status === "ACTIVE" || status === "APPROVED") return;
    assert.ok(mId, `Expected membershipId in ${JSON.stringify(joinRes.data)}`);
    const rev = svc.reviewSocialSpaceMembershipRequest({
      token: ownerToken,
      sectionType: "CLUB",
      sectionId: "club_pop",
      membershipId: mId,
      action: "APPROVE",
    });
    assert.equal(rev.ok, true, JSON.stringify(rev));
  };

  approveIfNeeded(joinB);

  return {
    svc,
    dir,
    getNow: () => currentNow,
    advanceNow: (ms) => { currentNow += ms; },
    ownerToken,
    memberA,
    memberB,
    outsider,
  };
}

test("social events reuse existing countdown system without touching legacy timers", async () => {
  const fx = await setupFixture();
  try {
    const startMs = fx.getNow() + 2 * DAY_MS;
    const created = fx.svc.createSocialEvent({
      token: fx.memberA.token,
      sectionType: "CLUB",
      sectionId: "club_pop",
      payload: {
        title: "شب اجرای پاپ",
        description: "دورهمی و اجرای زنده اعضای کلوب پاپ",
        location: "تالار انتظار کرمانشاه",
        organizer: "سارا نوازنده",
        startEpochMs: startMs,
        endEpochMs: startMs + 2 * HOUR_MS,
        timezoneId: "Asia/Tehran",
        maxCapacity: 1,
        registrationDeadlineEpochMs: startMs - 2 * HOUR_MS,
        membersOnly: true,
        showCountdown: true,
      },
    });
    assert.equal(created.ok, true);
    assert.equal(created.status, 201);
    const evId = created.data.event.id;
    const linkedTimer = created.data.linkedTimer;
    assert.ok(linkedTimer);
    assert.equal(linkedTimer.eventId, evId);
    assert.equal(linkedTimer.targetEpochMs, startMs);
    assert.equal(linkedTimer.displayPlacement, "EVENT_ONLY");

    // Legacy timer MUST remain completely intact
    const legacy = fx.svc.state.cmsItems.event_countdown_timers.find((t) => t.id === "timer_legacy_1");
    assert.ok(legacy);
    assert.equal(legacy.title, "شمارنده قدیمی");
    assert.equal(legacy.displayPlacement, "HOME_AND_EVENT");
    assert.equal(legacy.active, true);

    // Reject unsafe URL
    const badUrl = fx.svc.createSocialEvent({
      token: fx.memberA.token,
      sectionType: "CLUB",
      sectionId: "club_pop",
      payload: {
        title: "لینک نامعتبر",
        startEpochMs: startMs,
        imageUrl: "javascript:alert(1)",
      },
    });
    assert.equal(badUrl.ok, false);
    assert.equal(badUrl.status, 400);
  } finally {
    fs.rmSync(fx.dir, { recursive: true, force: true });
  }
});

test("social event RSVP enforces membersOnly, capacity, seat release, and RBAC cross-space isolation", async () => {
  const fx = await setupFixture();
  try {
    const startMs = fx.getNow() + 2 * DAY_MS;
    // MemberA (manager of club_pop) cannot create event in club_rock
    const crossCreate = fx.svc.createSocialEvent({
      token: fx.memberA.token,
      sectionType: "CLUB",
      sectionId: "club_rock",
      payload: { title: "تجاوز به کلوب راک", startEpochMs: startMs },
    });
    assert.equal(crossCreate.ok, false);
    assert.equal(crossCreate.status, 403);

    // Create event in club_pop with capacity=1 and membersOnly=true
    const created = fx.svc.createSocialEvent({
      token: fx.memberA.token,
      sectionType: "CLUB",
      sectionId: "club_pop",
      payload: {
        title: "کارگاه تنظیم پاپ",
        startEpochMs: startMs,
        endEpochMs: startMs + 2 * HOUR_MS,
        maxCapacity: 1,
        registrationDeadlineEpochMs: startMs - HOUR_MS,
        membersOnly: true,
      },
    });
    assert.equal(created.ok, true);
    const evId = created.data.event.id;

    // Outsider cannot RSVP to members-only event
    const outRsvp = fx.svc.rsvpSocialEvent({ token: fx.outsider.token, eventId: evId, status: "GOING" });
    assert.equal(outRsvp.ok, false);
    assert.equal(outRsvp.status, 403);
    assert.equal(outRsvp.code, "MEMBERSHIP_REQUIRED");

    // MemberB takes the single seat
    const rsvpB = fx.svc.rsvpSocialEvent({ token: fx.memberB.token, eventId: evId, status: "GOING" });
    assert.equal(rsvpB.ok, true);
    assert.equal(rsvpB.data.rsvpSummary.goingCount, 1);
    assert.equal(rsvpB.data.rsvpSummary.remainingCapacity, 0);
    assert.equal(rsvpB.data.rsvpSummary.isFull, true);

    // MemberA tries GOING -> CAPACITY_FULL
    const rsvpAFull = fx.svc.rsvpSocialEvent({ token: fx.memberA.token, eventId: evId, status: "GOING" });
    assert.equal(rsvpAFull.ok, false);
    assert.equal(rsvpAFull.status, 409);
    assert.equal(rsvpAFull.code, "CAPACITY_FULL");

    // MemberB switches to MAYBE -> frees seat!
    const rsvpBMaybe = fx.svc.rsvpSocialEvent({ token: fx.memberB.token, eventId: evId, status: "MAYBE" });
    assert.equal(rsvpBMaybe.ok, true);
    assert.equal(rsvpBMaybe.data.rsvpSummary.goingCount, 0);
    assert.equal(rsvpBMaybe.data.rsvpSummary.remainingCapacity, 1);

    // Now MemberA can RSVP GOING
    const rsvpAGoing = fx.svc.rsvpSocialEvent({ token: fx.memberA.token, eventId: evId, status: "GOING" });
    assert.equal(rsvpAGoing.ok, true);

    // Regular member cannot view attendees list
    const forbiddenAttendees = fx.svc.listSocialEventAttendees({ token: fx.memberB.token, eventId: evId });
    assert.equal(forbiddenAttendees.ok, false);
    assert.equal(forbiddenAttendees.status, 403);

    // Manager can view attendees list and see masked phone (non-admin PII)
    const mgrAttendees = fx.svc.listSocialEventAttendees({ token: fx.memberA.token, eventId: evId });
    assert.equal(mgrAttendees.ok, true);
    assert.equal(mgrAttendees.data.attendees.length, 2);
    const bEntry = mgrAttendees.data.attendees.find((a) => a.userId === fx.memberB.userId);
    assert.ok(bEntry);
    assert.notEqual(bEntry.phone, "09180001002"); // masked for community manager

    // Deadline enforcement
    fx.advanceNow(2 * DAY_MS - 30 * 60 * 1000);
    const lateRsvp = fx.svc.rsvpSocialEvent({ token: fx.memberB.token, eventId: evId, status: "GOING" });
    assert.equal(lateRsvp.ok, false);
    assert.equal(lateRsvp.code, "REGISTRATION_CLOSED");
  } finally {
    fs.rmSync(fx.dir, { recursive: true, force: true });
  }
});

test("social event updates, cancellations, reminders, and past auto-transition work end-to-end", async () => {
  const fx = await setupFixture();
  try {
    const startMs = fx.getNow() + 2 * DAY_MS;
    const created = fx.svc.createSocialEvent({
      token: fx.memberA.token,
      sectionType: "CLUB",
      sectionId: "club_pop",
      payload: {
        title: "اجرای زنده پاییزه",
        location: "سالن اصلی",
        startEpochMs: startMs,
        endEpochMs: startMs + 2 * HOUR_MS,
      },
    });
    const evId = created.data.event.id;

    // MemberB marks GOING, Outsider marks NOT_GOING
    assert.equal(fx.svc.rsvpSocialEvent({ token: fx.memberB.token, eventId: evId, status: "GOING" }).ok, true);
    assert.equal(fx.svc.rsvpSocialEvent({ token: fx.outsider.token, eventId: evId, status: "NOT_GOING" }).ok, true);

    // Update event schedule -> linked timer syncs and notification sent to GOING/MAYBE
    const newStartMs = startMs + 3 * HOUR_MS;
    const upd = await fx.svc.updateSocialEvent({
      token: fx.memberA.token,
      eventId: evId,
      patch: { location: "سالن جدید", startEpochMs: newStartMs, endEpochMs: newStartMs + 2 * HOUR_MS },
    });
    assert.equal(upd.ok, true);
    assert.equal(upd.data.linkedTimer.targetEpochMs, newStartMs);
    assert.equal(upd.data.notifiedCount, 1);

    // Advance into 24h reminder window
    fx.advanceNow(newStartMs - fx.getNow() - 10 * HOUR_MS);
    const rem1 = await fx.svc.dispatchDueEventReminders();
    assert.equal(rem1.ok, true);
    assert.equal(rem1.data.dispatched.length, 1);
    assert.equal(rem1.data.dispatched[0].windowKey, "24h");
    assert.equal(rem1.data.dispatched[0].recipientsCount, 1); // Only MemberB, not NOT_GOING outsider

    // Second dispatch in same window must be idempotent (0 duplicates)
    const rem2 = await fx.svc.dispatchDueEventReminders();
    assert.equal(rem2.data.dispatched.length, 0);

    // Advance into 1h reminder window
    fx.advanceNow(9 * HOUR_MS + 30 * 60 * 1000);
    const rem3 = await fx.svc.dispatchDueEventReminders();
    assert.equal(rem3.data.dispatched.length, 1);
    assert.equal(rem3.data.dispatched[0].windowKey, "1h");

    // Cancel event (no hard delete!)
    const cancelled = await fx.svc.cancelSocialEvent({
      token: fx.memberA.token,
      eventId: evId,
      reason: "شرایط جوی نامناسب",
      notifyRegistrants: true,
    });
    assert.equal(cancelled.ok, true);
    assert.equal(cancelled.data.event.status, "CANCELLED");
    assert.equal(cancelled.data.notifiedCount, 1);
    assert.ok(cancelled.data.linkedTimer.cancelledMessage.includes("شرایط جوی نامناسب"));

    // Event still exists in CMS store
    const stored = fx.svc.state.cmsItems.events.find((e) => e.id === evId);
    assert.ok(stored);
    assert.equal(stored.status, "CANCELLED");

    // Past auto-transition test on a second event
    const pastStart = fx.getNow() - 5 * HOUR_MS;
    const pastEv = fx.svc.createSocialEvent({
      token: fx.memberA.token,
      sectionType: "CLUB",
      sectionId: "club_pop",
      payload: {
        title: "رویداد برگزار شده",
        startEpochMs: pastStart,
        endEpochMs: pastStart + 2 * HOUR_MS,
      },
    });
    assert.equal(pastEv.ok, true);
    const pastList = fx.svc.listSocialEvents({ sectionType: "CLUB", sectionId: "club_pop", bucket: "PAST" });
    assert.equal(pastList.ok, true);
    assert.ok(pastList.data.events.some((e) => e.id === pastEv.data.event.id && e.effectiveStatus === "ENDED"));
  } finally {
    fs.rmSync(fx.dir, { recursive: true, force: true });
  }
});
