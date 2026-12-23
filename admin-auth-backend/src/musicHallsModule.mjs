import crypto from "node:crypto";
import { buildSfuSessionCredentials } from "./audioRoomModule.mjs";
import { createCatalogMediaItem } from "./mediaCatalogModule.mjs";
import { pushSocialReplyNotification } from "./socialInteractionsModule.mjs";

const HALL_STATUSES = new Set(["OPEN", "CLOSED", "SCHEDULED", "LIVE", "ARCHIVED", "INACTIVE"]);
const EVENT_STATUSES = new Set(["UPCOMING", "OPEN", "LIVE", "ENDED", "DISABLED", "ARCHIVED"]);
const MEDIA_PUB_STATUSES = new Set(["DRAFT", "SCHEDULED", "PUBLISHED", "ARCHIVED"]);
const DEST_TYPES = new Set(["LIVE", "VIDEO", "MUSIC_PAGE", "EVENT_PAGE"]);

function genId(prefix) {
  return `${prefix}_${Date.now().toString(36)}_${crypto.randomBytes(4).toString("hex")}`;
}

function cleanText(raw, max = 500) {
  return String(raw ?? "").trim().slice(0, max);
}

function cleanStringList(raw, maxItems = 24, maxLen = 80) {
  if (!Array.isArray(raw)) return [];
  const out = [];
  for (const item of raw) {
    const val = cleanText(item, maxLen);
    if (val && !out.includes(val)) out.push(val);
    if (out.length >= maxItems) break;
  }
  return out;
}

export function normalizeIranPhone(raw) {
  const digits = String(raw || "")
    .replace(/[۰-۹]/g, (c) => String("۰۱۲۳۴۵۶۷۸۹".indexOf(c)))
    .replace(/[٠-٩]/g, (c) => String("٠١٢٣٤٥٦٧٨٩".indexOf(c)))
    .replace(/\D/g, "");
  if (digits.startsWith("98") && digits.length === 12) return `0${digits.slice(2)}`;
  if (digits.startsWith("9") && digits.length === 10) return `0${digits}`;
  return digits;
}

export function isValidIranMobile(raw) {
  const p = normalizeIranPhone(raw);
  return /^09\d{9}$/.test(p);
}

function hashPhone(rawPhone, secret = "mok-hall-guest-salt") {
  const p = normalizeIranPhone(rawPhone);
  return crypto.createHmac("sha256", secret).update(`phone:${p}`).digest("hex");
}

function maskPhone(rawPhone) {
  const p = normalizeIranPhone(rawPhone);
  if (p.length < 7) return "***";
  return `${p.slice(0, 4)}***${p.slice(-2)}`;
}

function signGuestToken({ guestId, displayName, secret, nowMs = Date.now() }) {
  const body = Buffer.from(
    JSON.stringify({ gid: guestId, name: displayName, iat: nowMs, exp: nowMs + 180 * 86400 * 1000 }),
    "utf8"
  ).toString("base64url");
  const sig = crypto.createHmac("sha256", secret || "mok-hall-guest-salt").update(body).digest("base64url");
  return `${body}.${sig}`;
}

export function verifyGuestToken(token, secret) {
  if (!token || typeof token !== "string" || !token.includes(".")) return null;
  const [body, sig] = token.split(".");
  if (!body || !sig) return null;
  const expected = crypto.createHmac("sha256", secret || "mok-hall-guest-salt").update(body).digest("base64url");
  try {
    if (expected.length !== sig.length) return null;
    if (!crypto.timingSafeEqual(Buffer.from(expected), Buffer.from(sig))) return null;
    const data = JSON.parse(Buffer.from(body, "base64url").toString("utf8"));
    if (!data?.gid || (data.exp && Number(data.exp) < Date.now())) return null;
    return data;
  } catch {
    return null;
  }
}

function ensureStore(state) {
  if (!Array.isArray(state.musicHalls)) state.musicHalls = [];
  if (!Array.isArray(state.musicHallEvents)) state.musicHallEvents = [];
  if (!Array.isArray(state.musicHallMedia)) state.musicHallMedia = [];
  if (!Array.isArray(state.musicHallLivestreams)) state.musicHallLivestreams = [];
  if (!Array.isArray(state.musicHallComments)) state.musicHallComments = [];
  if (!Array.isArray(state.musicHallLikes)) state.musicHallLikes = [];
  if (!Array.isArray(state.musicHallViewers)) state.musicHallViewers = [];
  if (!Array.isArray(state.musicHallFollowers)) state.musicHallFollowers = [];
  if (!Array.isArray(state.musicHallSchedules)) state.musicHallSchedules = [];
  if (!Array.isArray(state.musicHallGuests)) state.musicHallGuests = [];
  if (!Array.isArray(state.musicHallReports)) state.musicHallReports = [];
  if (!Array.isArray(state.musicHallBlocks)) state.musicHallBlocks = [];
  if (!Array.isArray(state.musicHallAuditLogs)) state.musicHallAuditLogs = [];
  return state;
}

function hasEffectivePerm(perms, needed) {
  const arr = Array.isArray(perms) ? perms.map((p) => String(p || "").trim().toUpperCase()) : [];
  if (arr.includes("ALL") || arr.includes("*")) return true;
  return arr.includes(String(needed || "").toUpperCase());
}

export function canAdminManageHall(admin, hall = null) {
  if (!admin || typeof admin !== "object") return false;
  const role = String(admin.role || "").trim().toUpperCase();
  if (role === "OWNER") return true;
  const managedOrg = String(admin.managedOrganizationId || "").trim().toLowerCase();
  if (role === "ADMIN" && !managedOrg) return true;
  const perms = Array.isArray(admin.permissions) ? admin.permissions : [];
  if (!managedOrg && (hasEffectivePerm(perms, "VENUES") || hasEffectivePerm(perms, "HALLS") || hasEffectivePerm(perms, "SPACES") || hasEffectivePerm(perms, "MEDIA"))) {
    return true;
  }
  if (hall && String(hall.manager_user_id || "") && String(hall.manager_user_id) === String(admin.id || admin.username || "")) {
    return true;
  }
  if (hall && managedOrg && String(hall.organization_id || "").toLowerCase() === managedOrg) {
    return true;
  }
  return false;
}

function appendHallAudit(authService, { admin, hallId, action, targetType, targetId, summary, meta = null, nowMs = Date.now() }) {
  const s = ensureStore(authService.state);
  const entry = {
    id: genId("hall_audit"),
    hall_id: String(hallId || ""),
    actor_username: String(admin?.username || ""),
    actor_role: String(admin?.role || ""),
    actor_display_name: String(admin?.displayName || admin?.username || ""),
    action: String(action || "").toUpperCase(),
    target_type: String(targetType || "hall"),
    target_id: String(targetId || hallId || ""),
    summary: cleanText(summary, 500),
    meta,
    created_at: new Date(nowMs).toISOString(),
    created_at_epoch_ms: nowMs,
  };
  s.musicHallAuditLogs.push(entry);
  if (s.musicHallAuditLogs.length > 5000) {
    s.musicHallAuditLogs.splice(0, s.musicHallAuditLogs.length - 5000);
  }
  if (typeof authService._recordAuditLog === "function") {
    authService._recordAuditLog({
      actorUsername: entry.actor_username || "admin",
      actorRole: entry.actor_role || "Admin",
      action: `HALL_${entry.action}`,
      targetType: entry.target_type,
      targetId: entry.target_id,
      summary: entry.summary,
    });
  }
  return entry;
}

function resolveActorIdentity(authService, { userAuth = null, guestToken = "", guestFallback = null } = {}) {
  const secret = authService.tokenSecret || "mok-hall-guest-salt";
  if (userAuth?.ok && userAuth.user) {
    const u = userAuth.user;
    const displayName = cleanText(
      u.displayName || `${u.firstName || ""} ${u.lastName || ""}`.trim() || u.username || "کاربر MOK",
      120
    );
    return {
      ok: true,
      isGuest: false,
      isRegistered: true,
      actorKey: `user:${u.id || u.userId || u.username}`,
      userId: String(u.id || u.userId || u.username || ""),
      guestId: "",
      firstName: cleanText(u.firstName || displayName.split(" ")[0] || "", 60),
      lastName: cleanText(u.lastName || displayName.split(" ").slice(1).join(" ") || "", 60),
      displayName,
      avatarUrl: cleanText(u.avatarUrl || u.profileImageUrl || "", 400),
      isVerified: true,
    };
  }
  if (userAuth?.ok && userAuth.admin) {
    const a = userAuth.admin;
    const displayName = cleanText(a.displayName || a.username || "مدیر MOK", 120);
    return {
      ok: true,
      isGuest: false,
      isRegistered: true,
      actorKey: `admin:${a.username || a.id}`,
      userId: String(a.id || a.username || ""),
      guestId: "",
      firstName: displayName,
      lastName: "",
      displayName,
      avatarUrl: cleanText(a.avatarUrl || "", 400),
      isVerified: true,
    };
  }
  if (guestToken) {
    const verified = verifyGuestToken(guestToken, secret);
    if (verified) {
      const s = ensureStore(authService.state);
      const guest = s.musicHallGuests.find((g) => g.guest_id === verified.gid);
      if (guest) {
        return {
          ok: true,
          isGuest: true,
          isRegistered: false,
          actorKey: `guest:${guest.guest_id}`,
          userId: "",
          guestId: guest.guest_id,
          firstName: guest.first_name,
          lastName: guest.last_name,
          displayName: `${guest.first_name} ${guest.last_name}`.trim(),
          avatarUrl: "",
          isVerified: false,
        };
      }
    }
  }
  if (guestFallback && typeof guestFallback === "object") {
    const reg = registerOrResolveHallGuest(authService, { payload: guestFallback });
    if (reg.ok) {
      const g = reg.data.guest;
      return {
        ok: true,
        isGuest: true,
        isRegistered: false,
        actorKey: `guest:${g.guest_id}`,
        userId: "",
        guestId: g.guest_id,
        firstName: g.first_name,
        lastName: g.last_name,
        displayName: g.display_name,
        avatarUrl: "",
        isVerified: false,
        guestToken: reg.data.guestToken,
      };
    }
    return reg;
  }
  return { ok: false, status: 401, code: "IDENTITY_REQUIRED", message: "برای ارسال دیدگاه، لطفاً وارد حساب کاربری شوید یا مشخصات مهمان را وارد کنید." };
}

function isActorBlockedInHall(state, hallId, actorKey) {
  if (!actorKey) return false;
  return state.musicHallBlocks.some(
    (b) => b.active !== false && b.hall_id === hallId && b.actor_key === actorKey
  );
}

function parseOpensAtEpochMs({ opensAtIso, dateStr, timeStr, timezone = "Asia/Tehran" }) {
  if (opensAtIso) {
    const parsed = Date.parse(String(opensAtIso));
    if (Number.isFinite(parsed)) return parsed;
  }
  if (dateStr) {
    const d = String(dateStr).trim();
    const t = String(timeStr || "00:00").trim();
    const offset = String(timezone || "").includes("Tehran") ? "+03:30" : "Z";
    const iso = `${d}T${t.length === 5 ? `${t}:00` : t}${offset}`;
    const parsed = Date.parse(iso);
    if (Number.isFinite(parsed)) return parsed;
  }
  return 0;
}

function formatHallPublic(state, hall, { viewerActorKey = "", nowMs = Date.now(), includePrivate = false } = {}) {
  const activeEvents = state.musicHallEvents
    .filter((e) => !e.deleted_at && e.hall_id === hall.hall_id && e.status !== "DISABLED" && e.status !== "ARCHIVED")
    .sort((a, b) => (a.opens_at_epoch_ms || 0) - (b.opens_at_epoch_ms || 0));
  const publishedMedia = state.musicHallMedia.filter(
    (m) => !m.deleted_at && m.hall_id === hall.hall_id && m.status === "PUBLISHED"
  );
  const activeLive = state.musicHallLivestreams.find(
    (l) => !l.deleted_at && l.hall_id === hall.hall_id && (l.status === "LIVE" || l.status === "PAUSED")
  ) || null;
  const activeSchedule = state.musicHallSchedules
    .filter((sc) => !sc.deleted_at && sc.hall_id === hall.hall_id && sc.is_active !== false)
    .sort((a, b) => (b.opens_at_epoch_ms || 0) - (a.opens_at_epoch_ms || 0))[0] || null;
  const followersCount = state.musicHallFollowers.filter((f) => f.hall_id === hall.hall_id).length;
  const isFollowing = Boolean(viewerActorKey && state.musicHallFollowers.some((f) => f.hall_id === hall.hall_id && f.actor_key === viewerActorKey));

  const out = {
    ...hall,
    is_following: isFollowing,
    followers_count: followersCount,
    events_count: activeEvents.length,
    videos_count: publishedMedia.length,
    has_active_live: Boolean(activeLive),
    active_live: activeLive ? {
      live_id: activeLive.live_id,
      title: activeLive.title,
      status: activeLive.status,
      viewer_count: Number(activeLive.viewer_count || 0),
      likes_count: Number(activeLive.likes_count || 0),
      started_at: activeLive.started_at || "",
    } : null,
    active_schedule: activeSchedule ? formatScheduleWithCountdown(activeSchedule, nowMs) : null,
    server_now_epoch_ms: nowMs,
  };
  if (!includePrivate) {
    delete out.manager_phone;
    delete out.manager_user_id;
  }
  return out;
}

function formatScheduleWithCountdown(schedule, nowMs = Date.now()) {
  const targetMs = Number(schedule.opens_at_epoch_ms || 0);
  const remainingMs = targetMs > 0 ? Math.max(0, targetMs - nowMs) : 0;
  const isUnlocked = schedule.status === "OPEN" || (targetMs > 0 && nowMs >= targetMs);
  return {
    ...schedule,
    remaining_ms: remainingMs,
    is_unlocked: isUnlocked,
    server_now_epoch_ms: nowMs,
  };
}

/**
 * Server-authoritative countdown & auto-reopening sweep.
 * Safe to invoke periodically (every 15s) and on every hall read.
 */
export function evaluateMusicHallSchedules(authService, nowMs = Date.now()) {
  const s = ensureStore(authService.state);
  let mutated = 0;

  for (const sc of s.musicHallSchedules) {
    if (sc.deleted_at || sc.is_active === false) continue;
    if (sc.status === "SCHEDULED" && Number(sc.opens_at_epoch_ms || 0) > 0 && nowMs >= Number(sc.opens_at_epoch_ms)) {
      sc.status = "OPEN";
      sc.auto_opened_at = new Date(nowMs).toISOString();
      sc.updated_at = sc.auto_opened_at;
      const hall = s.musicHalls.find((h) => h.hall_id === sc.hall_id && !h.deleted_at);
      if (hall && (hall.status === "SCHEDULED" || hall.status === "CLOSED")) {
        hall.status = sc.destination_type === "LIVE" ? "OPEN" : "OPEN";
        hall.updated_at = sc.auto_opened_at;
      }
      if (sc.event_id) {
        const ev = s.musicHallEvents.find((e) => e.event_id === sc.event_id && !e.deleted_at);
        if (ev && ev.status === "UPCOMING") {
          ev.status = "OPEN";
          ev.updated_at = sc.auto_opened_at;
        }
      }
      appendHallAudit(authService, {
        admin: { username: "system-scheduler", role: "System", displayName: "زمان‌بند خودکار سرور" },
        hallId: sc.hall_id,
        action: "AUTO_OPEN_SCHEDULE",
        targetType: "schedule",
        targetId: sc.schedule_id,
        summary: `بازگشایی خودکار تالار بر اساس ساعت سرور (مقصد: ${sc.destination_type})`,
        nowMs,
      });
      mutated += 1;
    }
  }

  for (const m of s.musicHallMedia) {
    if (m.deleted_at) continue;
    if (m.status === "SCHEDULED" && Number(m.publish_at_epoch_ms || 0) > 0 && nowMs >= Number(m.publish_at_epoch_ms)) {
      m.status = "PUBLISHED";
      m.published_at = new Date(nowMs).toISOString();
      mutated += 1;
    }
  }

  if (mutated > 0 && typeof authService._persist === "function") {
    authService._persist();
  }
  return { mutated, serverNowEpochMs: nowMs };
}

/**
 * Registers or resolves a guest commenter identity securely without creating parallel user accounts.
 * Deduplicates by HMAC phone hash and never exposes phone numbers publicly.
 */
export function registerOrResolveHallGuest(authService, { payload = {}, nowMs = Date.now() }) {
  const s = ensureStore(authService.state);
  const firstName = cleanText(payload.first_name || payload.firstName, 60);
  const lastName = cleanText(payload.last_name || payload.lastName, 60);
  const rawPhone = String(payload.phone || "").trim();
  const consentAccepted = payload.consent !== false;

  if (!firstName || !lastName) {
    return { ok: false, status: 400, code: "NAME_REQUIRED", message: "وارد کردن نام و نام خانوادگی الزامی است." };
  }
  if (!isValidIranMobile(rawPhone)) {
    return { ok: false, status: 400, code: "INVALID_PHONE", message: "شماره تماس معتبر نیست (مثال: 09123456789)." };
  }
  if (!consentAccepted) {
    return { ok: false, status: 400, code: "CONSENT_REQUIRED", message: "تأیید اطلاع‌رسانی ذخیره مشخصات مهمان الزامی است." };
  }

  const secret = authService.tokenSecret || "mok-hall-guest-salt";
  const phoneNormalized = normalizeIranPhone(rawPhone);
  const pHash = hashPhone(phoneNormalized, secret);
  const nowIso = new Date(nowMs).toISOString();

  // Check existing guest record by phone hash to avoid duplicates
  let guest = s.musicHallGuests.find((g) => g.phone_hash === pHash);
  if (guest) {
    guest.first_name = firstName;
    guest.last_name = lastName;
    guest.updated_at = nowIso;
  } else {
    guest = {
      guest_id: genId("guest"),
      first_name: firstName,
      last_name: lastName,
      phone_hash: pHash,
      phone_masked: maskPhone(phoneNormalized),
      // Kept strictly server-side, never returned in public APIs
      phone_private: phoneNormalized,
      consent_accepted_at: nowIso,
      created_at: nowIso,
      updated_at: nowIso,
    };
    s.musicHallGuests.push(guest);
  }

  if (typeof authService._persist === "function") authService._persist();

  const displayName = `${guest.first_name} ${guest.last_name}`.trim();
  const guestToken = signGuestToken({ guestId: guest.guest_id, displayName, secret, nowMs });

  return {
    ok: true,
    status: 200,
    data: {
      guestToken,
      otpRequired: false,
      guest: {
        guest_id: guest.guest_id,
        first_name: guest.first_name,
        last_name: guest.last_name,
        display_name: displayName,
        phone_masked: guest.phone_masked,
      },
    },
  };
}

// --- HALL CRUD ---
export function listMusicHalls(authService, { isAdmin = false, auth = null, userAuth = null, guestToken = "", status = "ALL", q = "", nowMs = Date.now() } = {}) {
  evaluateMusicHallSchedules(authService, nowMs);
  const s = ensureStore(authService.state);
  const actor = resolveActorIdentity(authService, { userAuth: userAuth || auth, guestToken });
  const viewerActorKey = actor.ok ? actor.actorKey : "";
  const query = String(q || "").trim().toLowerCase();
  const statusFilter = String(status || "ALL").trim().toUpperCase();

  let items = s.musicHalls.filter((h) => !h.deleted_at);
  if (!isAdmin) {
    items = items.filter((h) => h.status !== "INACTIVE" && h.status !== "ARCHIVED");
  }
  if (statusFilter && statusFilter !== "ALL") {
    items = items.filter((h) => h.status === statusFilter);
  }
  if (query) {
    items = items.filter((h) =>
      `${h.name} ${h.intro_title} ${h.address} ${(h.music_genres || []).join(" ")} ${h.activity_type}`.toLowerCase().includes(query)
    );
  }
  items.sort((a, b) => (b.has_active_live ? 1 : 0) - (a.has_active_live ? 1 : 0) || (b.updated_at_epoch_ms || 0) - (a.updated_at_epoch_ms || 0));

  const includePrivate = isAdmin && auth?.ok && canAdminManageHall(auth.admin);
  return {
    ok: true,
    status: 200,
    data: {
      total: items.length,
      server_now_epoch_ms: nowMs,
      items: items.map((h) => formatHallPublic(s, h, { viewerActorKey, nowMs, includePrivate })),
    },
  };
}

export function getMusicHallDetail(authService, { hallId, auth = null, userAuth = null, guestToken = "", incrementView = true, nowMs = Date.now() }) {
  evaluateMusicHallSchedules(authService, nowMs);
  const s = ensureStore(authService.state);
  const hall = s.musicHalls.find((h) => h.hall_id === hallId && !h.deleted_at);
  if (!hall) {
    return { ok: false, status: 404, code: "HALL_NOT_FOUND", message: "تالار مورد نظر یافت نشد." };
  }
  if (incrementView) {
    hall.views_count = Number(hall.views_count || 0) + 1;
    if (typeof authService._persist === "function") authService._persist();
  }
  const actor = resolveActorIdentity(authService, { userAuth: userAuth || auth, guestToken });
  const viewerActorKey = actor.ok ? actor.actorKey : "";
  const isAdminMgr = Boolean(auth?.ok && canAdminManageHall(auth.admin, hall));

  const events = s.musicHallEvents
    .filter((e) => !e.deleted_at && e.hall_id === hallId && (isAdminMgr || (e.status !== "DISABLED" && e.status !== "ARCHIVED")))
    .sort((a, b) => (a.opens_at_epoch_ms || 0) - (b.opens_at_epoch_ms || 0));

  const videos = s.musicHallMedia
    .filter((m) => !m.deleted_at && m.hall_id === hallId && (isAdminMgr || m.status === "PUBLISHED"))
    .sort((a, b) => (b.created_at_epoch_ms || 0) - (a.created_at_epoch_ms || 0))
    .map((m) => ({
      ...m,
      is_liked: Boolean(viewerActorKey && s.musicHallLikes.some((l) => l.target_type === "VIDEO" && l.target_id === m.media_id && l.actor_key === viewerActorKey)),
      likes_count: s.musicHallLikes.filter((l) => l.target_type === "VIDEO" && l.target_id === m.media_id).length,
      comments_count: s.musicHallComments.filter((c) => !c.deleted_at && c.target_type === "VIDEO" && c.target_id === m.media_id).length,
      share_url: `/halls/${hallId}/videos/${m.media_id}`,
    }));

  const livestreams = s.musicHallLivestreams
    .filter((l) => !l.deleted_at && l.hall_id === hallId)
    .sort((a, b) => (b.created_at_epoch_ms || 0) - (a.created_at_epoch_ms || 0))
    .slice(0, 12);

  const schedules = s.musicHallSchedules
    .filter((sc) => !sc.deleted_at && sc.hall_id === hallId && sc.is_active !== false)
    .map((sc) => formatScheduleWithCountdown(sc, nowMs));

  return {
    ok: true,
    status: 200,
    data: {
      server_now_epoch_ms: nowMs,
      hall: formatHallPublic(s, hall, { viewerActorKey, nowMs, includePrivate: isAdminMgr }),
      events,
      videos,
      livestreams,
      schedules,
      can_manage: isAdminMgr,
    },
  };
}

export function upsertMusicHall(authService, { auth, payload = {}, nowMs = Date.now() }) {
  if (!auth?.ok || !auth.admin) {
    return { ok: false, status: 401, code: "UNAUTHORIZED", message: "احراز هویت مدیر الزامی است." };
  }
  const s = ensureStore(authService.state);
  const existingId = cleanText(payload.hall_id || payload.hallId, 80);
  const existing = existingId ? s.musicHalls.find((h) => h.hall_id === existingId && !h.deleted_at) : null;

  if (!canAdminManageHall(auth.admin, existing)) {
    return { ok: false, status: 403, code: "FORBIDDEN_HALL_SCOPE", message: "مجوز مدیریت تالارها برای حساب شما فعال نیست." };
  }

  const name = cleanText(payload.name, 140);
  if (!name) {
    return { ok: false, status: 400, code: "HALL_NAME_REQUIRED", message: "نام تالار الزامی است." };
  }

  const statusRaw = String(payload.status || existing?.status || "OPEN").trim().toUpperCase();
  const status = HALL_STATUSES.has(statusRaw) ? statusRaw : "OPEN";
  const nowIso = new Date(nowMs).toISOString();
  const capacity = Math.max(0, Math.min(200000, Number.parseInt(String(payload.capacity ?? existing?.capacity ?? 0), 10) || 0));

  const hall = existing || {
    hall_id: existingId || genId("hall"),
    module_id: "mok",
    section_id: "halls",
    views_count: 0,
    created_at: nowIso,
    created_at_epoch_ms: nowMs,
    created_by: String(auth.admin.username || ""),
    deleted_at: null,
  };

  hall.name = name;
  hall.intro_title = cleanText(payload.intro_title ?? payload.introTitle ?? hall.intro_title, 200);
  hall.history = cleanText(payload.history ?? hall.history, 3000);
  hall.activity_type = cleanText(payload.activity_type ?? payload.activityType ?? hall.activity_type ?? "اجرای زنده موسیقی", 120);
  hall.address = cleanText(payload.address ?? hall.address, 400);
  hall.phone = cleanText(payload.phone ?? hall.phone, 40);
  hall.capacity = capacity;
  hall.music_genres = payload.music_genres !== undefined || payload.musicGenres !== undefined
    ? cleanStringList(payload.music_genres ?? payload.musicGenres, 20, 60)
    : (hall.music_genres || []);
  hall.full_description = cleanText(payload.full_description ?? payload.fullDescription ?? hall.full_description, 5000);
  hall.cover_image_url = cleanText(payload.cover_image_url ?? payload.coverImageUrl ?? hall.cover_image_url, 600);
  hall.gallery_urls = payload.gallery_urls !== undefined || payload.galleryUrls !== undefined
    ? cleanStringList(payload.gallery_urls ?? payload.galleryUrls, 20, 600)
    : (hall.gallery_urls || []);
  hall.status = status;
  hall.manager_name = cleanText(payload.manager_name ?? payload.managerName ?? hall.manager_name, 120);
  hall.manager_phone = cleanText(payload.manager_phone ?? payload.managerPhone ?? hall.manager_phone, 40);
  hall.manager_user_id = cleanText(payload.manager_user_id ?? payload.managerUserId ?? hall.manager_user_id, 120);
  hall.organization_id = cleanText(payload.organization_id ?? payload.organizationId ?? hall.organization_id ?? "", 100);
  hall.closed_message = cleanText(payload.closed_message ?? payload.closedMessage ?? hall.closed_message, 500);
  hall.updated_at = nowIso;
  hall.updated_at_epoch_ms = nowMs;

  if (!existing) s.musicHalls.push(hall);

  appendHallAudit(authService, {
    admin: auth.admin,
    hallId: hall.hall_id,
    action: existing ? "UPDATE_HALL" : "CREATE_HALL",
    targetType: "hall",
    targetId: hall.hall_id,
    summary: existing ? `ویرایش تالار «${hall.name}»` : `ایجاد تالار جدید «${hall.name}»`,
    nowMs,
  });

  if (typeof authService._persist === "function") authService._persist();

  return {
    ok: true,
    status: existing ? 200 : 201,
    data: { hall: formatHallPublic(s, hall, { includePrivate: true, nowMs }) },
  };
}

export function setHallStatus(authService, { auth, hallId, status, closedMessage = "", nowMs = Date.now() }) {
  if (!auth?.ok || !auth.admin) return { ok: false, status: 401, code: "UNAUTHORIZED", message: "احراز هویت مدیر الزامی است." };
  const s = ensureStore(authService.state);
  const hall = s.musicHalls.find((h) => h.hall_id === hallId && !h.deleted_at);
  if (!hall) return { ok: false, status: 404, code: "HALL_NOT_FOUND", message: "تالار یافت نشد." };
  if (!canAdminManageHall(auth.admin, hall)) return { ok: false, status: 403, code: "FORBIDDEN_HALL_SCOPE", message: "مجوز تغییر وضعیت این تالار را ندارید." };

  const cleanStatus = String(status || "").trim().toUpperCase();
  if (!HALL_STATUSES.has(cleanStatus)) return { ok: false, status: 400, code: "INVALID_STATUS", message: "وضعیت معتبر نیست." };
  const nowIso = new Date(nowMs).toISOString();
  hall.status = cleanStatus;
  if (closedMessage !== undefined) hall.closed_message = cleanText(closedMessage, 500);
  hall.updated_at = nowIso;
  hall.updated_at_epoch_ms = nowMs;

  if (cleanStatus === "CLOSED" || cleanStatus === "ARCHIVED" || cleanStatus === "INACTIVE") {
    for (const l of s.musicHallLivestreams) {
      if (l.hall_id === hallId && (l.status === "LIVE" || l.status === "PAUSED")) {
        l.status = "ENDED";
        l.ended_at = nowIso;
      }
    }
  }

  appendHallAudit(authService, {
    admin: auth.admin,
    hallId,
    action: `SET_STATUS_${cleanStatus}`,
    targetType: "hall",
    targetId: hallId,
    summary: `تغییر وضعیت تالار «${hall.name}» به ${cleanStatus}`,
    nowMs,
  });
  if (typeof authService._persist === "function") authService._persist();
  return { ok: true, status: 200, data: { hall: formatHallPublic(s, hall, { includePrivate: true, nowMs }) } };
}

export function deleteMusicHallSoft(authService, { auth, hallId, nowMs = Date.now() }) {
  if (!auth?.ok || !auth.admin) return { ok: false, status: 401, code: "UNAUTHORIZED", message: "احراز هویت مدیر الزامی است." };
  const s = ensureStore(authService.state);
  const hall = s.musicHalls.find((h) => h.hall_id === hallId && !h.deleted_at);
  if (!hall) return { ok: false, status: 404, code: "HALL_NOT_FOUND", message: "تالار یافت نشد." };
  if (!canAdminManageHall(auth.admin, hall)) return { ok: false, status: 403, code: "FORBIDDEN_HALL_SCOPE", message: "مجوز حذف این تالار را ندارید." };
  hall.deleted_at = new Date(nowMs).toISOString();
  hall.status = "ARCHIVED";
  appendHallAudit(authService, { admin: auth.admin, hallId, action: "SOFT_DELETE_HALL", targetType: "hall", targetId: hallId, summary: `بایگانی نرم تالار «${hall.name}»`, nowMs });
  if (typeof authService._persist === "function") authService._persist();
  return { ok: true, status: 200, data: { deleted: true, hall_id: hallId } };
}

// --- EVENTS ---
export function upsertHallEvent(authService, { auth, hallId, payload = {}, nowMs = Date.now() }) {
  if (!auth?.ok || !auth.admin) return { ok: false, status: 401, code: "UNAUTHORIZED", message: "احراز هویت مدیر الزامی است." };
  const s = ensureStore(authService.state);
  const hall = s.musicHalls.find((h) => h.hall_id === hallId && !h.deleted_at);
  if (!hall) return { ok: false, status: 404, code: "HALL_NOT_FOUND", message: "تالار یافت نشد." };
  if (!canAdminManageHall(auth.admin, hall)) return { ok: false, status: 403, code: "FORBIDDEN_HALL_SCOPE", message: "مجوز مدیریت برنامه این تالار را ندارید." };

  const title = cleanText(payload.title, 180);
  if (!title) return { ok: false, status: 400, code: "EVENT_TITLE_REQUIRED", message: "عنوان برنامه الزامی است." };

  const evId = cleanText(payload.event_id || payload.eventId, 80);
  const existing = evId ? s.musicHallEvents.find((e) => e.event_id === evId && e.hall_id === hallId && !e.deleted_at) : null;
  const nowIso = new Date(nowMs).toISOString();
  const stRaw = String(payload.status || existing?.status || "UPCOMING").toUpperCase();
  const opensAtEpochMs = parseOpensAtEpochMs({
    opensAtIso: payload.opens_at || payload.opensAtIso,
    dateStr: payload.event_date || payload.eventDate,
    timeStr: payload.start_time || payload.startTime,
    timezone: payload.timezone || "Asia/Tehran",
  });

  const ev = existing || {
    event_id: evId || genId("hall_ev"),
    hall_id: hallId,
    created_at: nowIso,
    deleted_at: null,
  };
  ev.title = title;
  ev.description = cleanText(payload.description ?? ev.description, 3000);
  ev.event_date = cleanText(payload.event_date ?? payload.eventDate ?? ev.event_date, 30);
  ev.start_time = cleanText(payload.start_time ?? payload.startTime ?? ev.start_time, 16);
  ev.end_time = cleanText(payload.end_time ?? payload.endTime ?? ev.end_time, 16);
  ev.promo_image_url = cleanText(payload.promo_image_url ?? payload.promoImageUrl ?? ev.promo_image_url, 600);
  ev.event_type = cleanText(payload.event_type ?? payload.eventType ?? ev.event_type ?? "اجرای زنده", 80);
  ev.status = EVENT_STATUSES.has(stRaw) ? stRaw : "UPCOMING";
  ev.timezone = cleanText(payload.timezone || ev.timezone || "Asia/Tehran", 60);
  ev.opens_at_epoch_ms = opensAtEpochMs || ev.opens_at_epoch_ms || 0;
  ev.opens_at_iso = ev.opens_at_epoch_ms > 0 ? new Date(ev.opens_at_epoch_ms).toISOString() : "";
  ev.updated_at = nowIso;

  if (!existing) s.musicHallEvents.push(ev);
  appendHallAudit(authService, { admin: auth.admin, hallId, action: existing ? "UPDATE_EVENT" : "CREATE_EVENT", targetType: "event", targetId: ev.event_id, summary: `${existing ? "ویرایش" : "ثبت"} برنامه «${ev.title}»`, nowMs });
  if (typeof authService._persist === "function") authService._persist();
  return { ok: true, status: existing ? 200 : 201, data: { event: ev } };
}

export function deleteHallEventSoft(authService, { auth, hallId, eventId, nowMs = Date.now() }) {
  if (!auth?.ok || !auth.admin) return { ok: false, status: 401, code: "UNAUTHORIZED", message: "احراز هویت مدیر الزامی است." };
  const s = ensureStore(authService.state);
  const hall = s.musicHalls.find((h) => h.hall_id === hallId && !h.deleted_at);
  if (!hall || !canAdminManageHall(auth.admin, hall)) return { ok: false, status: 403, code: "FORBIDDEN_HALL_SCOPE", message: "مجوز حذف برنامه را ندارید." };
  const ev = s.musicHallEvents.find((e) => e.event_id === eventId && e.hall_id === hallId && !e.deleted_at);
  if (!ev) return { ok: false, status: 404, code: "EVENT_NOT_FOUND", message: "برنامه یافت نشد." };
  ev.deleted_at = new Date(nowMs).toISOString();
  ev.status = "ARCHIVED";
  appendHallAudit(authService, { admin: auth.admin, hallId, action: "SOFT_DELETE_EVENT", targetType: "event", targetId: eventId, summary: `بایگانی برنامه «${ev.title}»`, nowMs });
  if (typeof authService._persist === "function") authService._persist();
  return { ok: true, status: 200, data: { deleted: true, event_id: eventId } };
}

// --- HALL VIDEO / MEDIA PUBLISHING (INTEGRATED WITH CENTRALIZED MEDIA CATALOG!) ---
export function upsertHallVideo(authService, { auth, hallId, payload = {}, nowMs = Date.now() }) {
  if (!auth?.ok || !auth.admin) return { ok: false, status: 401, code: "UNAUTHORIZED", message: "احراز هویت مدیر الزامی است." };
  const s = ensureStore(authService.state);
  const hall = s.musicHalls.find((h) => h.hall_id === hallId && !h.deleted_at);
  if (!hall) return { ok: false, status: 404, code: "HALL_NOT_FOUND", message: "تالار یافت نشد." };
  if (!canAdminManageHall(auth.admin, hall)) return { ok: false, status: 403, code: "FORBIDDEN_HALL_SCOPE", message: "مجوز انتشار ویدیو برای این تالار را ندارید." };

  const title = cleanText(payload.title, 180);
  const videoUrl = cleanText(payload.video_url || payload.videoUrl, 600);
  if (!title || !videoUrl) return { ok: false, status: 400, code: "VIDEO_FIELDS_REQUIRED", message: "عنوان ویدیو و نشانی فایل ویدیو الزامی است." };

  const existingId = cleanText(payload.media_id || payload.mediaId, 80);
  const existing = existingId ? s.musicHallMedia.find((m) => m.media_id === existingId && m.hall_id === hallId && !m.deleted_at) : null;
  const nowIso = new Date(nowMs).toISOString();
  const stRaw = String(payload.status || existing?.status || "PUBLISHED").toUpperCase();
  const status = MEDIA_PUB_STATUSES.has(stRaw) ? stRaw : "PUBLISHED";
  const publishAtMs = payload.publish_at_epoch_ms || (payload.publish_at_iso ? Date.parse(payload.publish_at_iso) : 0) || 0;

  let catalogMediaId = existing?.catalog_media_id || "";
  if (!existing && typeof createCatalogMediaItem === "function") {
    try {
      const catRes = createCatalogMediaItem(authService, {
        auth,
        payload: {
          module_id: "mok",
          section_id: "halls",
          subsection_id: hallId,
          title,
          description: cleanText(payload.description, 2000),
          tags: cleanStringList(payload.tags, 15, 40),
          file_path: videoUrl,
          thumbnail_path: cleanText(payload.cover_url || payload.coverUrl, 600),
          media_type: "video",
          mime_type: "video/mp4",
          status: status === "PUBLISHED" ? "published" : "pending",
        },
      });
      if (catRes?.ok && catRes.data?.item?.media_id) {
        catalogMediaId = catRes.data.item.media_id;
      }
    } catch {
      // Non-fatal fallback; local record still strictly isolated by module_id/section_id/subsection_id
    }
  }

  const media = existing || {
    media_id: existingId || genId("hall_vid"),
    catalog_media_id: catalogMediaId,
    module_id: "mok",
    section_id: "halls",
    subsection_id: hallId,
    hall_id: hallId,
    views_count: 0,
    shares_count: 0,
    created_at: nowIso,
    created_at_epoch_ms: nowMs,
    created_by: String(auth.admin.username || ""),
    deleted_at: null,
  };
  media.title = title;
  media.description = cleanText(payload.description ?? media.description, 3000);
  media.video_url = videoUrl;
  media.cover_url = cleanText(payload.cover_url ?? payload.coverUrl ?? media.cover_url, 600);
  media.tags = payload.tags !== undefined ? cleanStringList(payload.tags, 20, 50) : (media.tags || []);
  media.status = status;
  media.publish_at_epoch_ms = Number.isFinite(Number(publishAtMs)) ? Number(publishAtMs) : 0;
  media.published_at = status === "PUBLISHED" ? (media.published_at || nowIso) : "";
  media.updated_at = nowIso;

  if (!existing) s.musicHallMedia.push(media);
  appendHallAudit(authService, { admin: auth.admin, hallId, action: existing ? "UPDATE_VIDEO" : "PUBLISH_VIDEO", targetType: "media", targetId: media.media_id, summary: `${existing ? "ویرایش" : "انتشار"} ویدیو «${media.title}» (catalog: ${media.module_id}/${media.section_id}/${media.subsection_id})`, nowMs });
  if (typeof authService._persist === "function") authService._persist();

  return {
    ok: true,
    status: existing ? 200 : 201,
    data: {
      video: {
        ...media,
        share_url: `/halls/${hallId}/videos/${media.media_id}`,
      },
    },
  };
}

export function trackHallMediaMetric(authService, { hallId, mediaId, metric = "VIEW" }) {
  const s = ensureStore(authService.state);
  const media = s.musicHallMedia.find((m) => m.media_id === mediaId && m.hall_id === hallId && !m.deleted_at);
  if (!media) return { ok: false, status: 404, code: "VIDEO_NOT_FOUND", message: "ویدیو یافت نشد." };
  if (String(metric).toUpperCase() === "SHARE") {
    media.shares_count = Number(media.shares_count || 0) + 1;
  } else {
    media.views_count = Number(media.views_count || 0) + 1;
  }
  if (typeof authService._persist === "function") authService._persist();
  return { ok: true, status: 200, data: { views_count: media.views_count, shares_count: media.shares_count } };
}

// --- LIKES (DUPLICATE-FREE) & FOLLOWS ---
export function toggleHallLike(authService, { hallId, targetType = "VIDEO", targetId, userAuth = null, guestToken = "", guestPayload = null, nowMs = Date.now() }) {
  const s = ensureStore(authService.state);
  const tType = String(targetType || "VIDEO").toUpperCase();
  if (!["VIDEO", "LIVE", "COMMENT"].includes(tType)) return { ok: false, status: 400, code: "INVALID_TARGET_TYPE", message: "نوع هدف معتبر نیست." };
  if (!targetId) return { ok: false, status: 400, code: "TARGET_REQUIRED", message: "شناسه محتوا الزامی است." };

  const actor = resolveActorIdentity(authService, { userAuth, guestToken, guestFallback: guestPayload });
  if (!actor.ok) return actor;
  if (isActorBlockedInHall(s, hallId, actor.actorKey)) {
    return { ok: false, status: 403, code: "BLOCKED_IN_HALL", message: "دسترسی تعامل شما در این تالار محدود شده است." };
  }

  const idx = s.musicHallLikes.findIndex(
    (l) => l.target_type === tType && l.target_id === targetId && l.actor_key === actor.actorKey
  );
  let liked = false;
  if (idx >= 0) {
    s.musicHallLikes.splice(idx, 1);
    liked = false;
  } else {
    s.musicHallLikes.push({
      id: genId("like"),
      hall_id: hallId,
      target_type: tType,
      target_id: targetId,
      actor_key: actor.actorKey,
      is_guest: actor.isGuest,
      created_at: new Date(nowMs).toISOString(),
    });
    liked = true;
  }

  const likesCount = s.musicHallLikes.filter((l) => l.target_type === tType && l.target_id === targetId).length;
  if (tType === "LIVE") {
    const live = s.musicHallLivestreams.find((l) => l.live_id === targetId);
    if (live) live.likes_count = likesCount;
  }
  if (tType === "COMMENT") {
    const c = s.musicHallComments.find((x) => x.comment_id === targetId);
    if (c) c.likes_count = likesCount;
  }

  if (typeof authService._persist === "function") authService._persist();
  return {
    ok: true,
    status: 200,
    data: { liked, likes_count: likesCount, ...(actor.guestToken ? { guestToken: actor.guestToken } : {}) },
  };
}

export function toggleHallFollow(authService, { hallId, userAuth = null, guestToken = "", guestPayload = null, nowMs = Date.now() }) {
  const s = ensureStore(authService.state);
  const hall = s.musicHalls.find((h) => h.hall_id === hallId && !h.deleted_at);
  if (!hall) return { ok: false, status: 404, code: "HALL_NOT_FOUND", message: "تالار یافت نشد." };
  const actor = resolveActorIdentity(authService, { userAuth, guestToken, guestFallback: guestPayload });
  if (!actor.ok) return actor;

  const idx = s.musicHallFollowers.findIndex((f) => f.hall_id === hallId && f.actor_key === actor.actorKey);
  let following = false;
  if (idx >= 0) {
    s.musicHallFollowers.splice(idx, 1);
  } else {
    s.musicHallFollowers.push({ id: genId("flw"), hall_id: hallId, actor_key: actor.actorKey, created_at: new Date(nowMs).toISOString() });
    following = true;
  }
  const followersCount = s.musicHallFollowers.filter((f) => f.hall_id === hallId).length;
  if (typeof authService._persist === "function") authService._persist();
  return { ok: true, status: 200, data: { following, followers_count: followersCount, ...(actor.guestToken ? { guestToken: actor.guestToken } : {}) } };
}

// --- THREADED COMMENTS, REPORTS & MODERATION ---
export function listHallComments(authService, { hallId, targetType = "VIDEO", targetId, userAuth = null, guestToken = "", q = "", includeDeleted = false, limit = 100, offset = 0 }) {
  const s = ensureStore(authService.state);
  const tType = String(targetType || "VIDEO").toUpperCase();
  const actor = resolveActorIdentity(authService, { userAuth, guestToken });
  const viewerActorKey = actor.ok ? actor.actorKey : "";
  const query = String(q || "").trim().toLowerCase();

  let list = s.musicHallComments.filter((c) => c.hall_id === hallId && (targetId ? (c.target_type === tType && c.target_id === targetId) : true));
  if (!includeDeleted) list = list.filter((c) => !c.deleted_at);
  if (query) {
    list = list.filter((c) => `${c.body} ${c.author_name}`.toLowerCase().includes(query));
  }
  list.sort((a, b) => (a.created_at_epoch_ms || 0) - (b.created_at_epoch_ms || 0));

  const enriched = list.map((c) => ({
    comment_id: c.comment_id,
    hall_id: c.hall_id,
    target_type: c.target_type,
    target_id: c.target_id,
    parent_comment_id: c.parent_comment_id || "",
    reply_to_user_id: c.reply_to_user_id || "",
    reply_to_name: c.reply_to_name || "",
    author_name: c.author_name,
    author_avatar_url: c.author_avatar_url || "",
    is_registered_user: Boolean(c.is_registered_user),
    is_verified: Boolean(c.is_verified),
    is_admin_reply: Boolean(c.is_admin_reply),
    is_own_comment: Boolean(viewerActorKey && c.actor_key === viewerActorKey),
    body: c.body,
    likes_count: s.musicHallLikes.filter((l) => l.target_type === "COMMENT" && l.target_id === c.comment_id).length,
    is_liked: Boolean(viewerActorKey && s.musicHallLikes.some((l) => l.target_type === "COMMENT" && l.target_id === c.comment_id && l.actor_key === viewerActorKey)),
    reply_count: list.filter((x) => x.parent_comment_id === c.comment_id).length,
    is_deleted: Boolean(c.deleted_at),
    created_at: c.created_at,
    created_at_epoch_ms: c.created_at_epoch_ms,
  }));

  const safeLimit = Math.max(1, Math.min(200, Number(limit) || 100));
  const safeOffset = Math.max(0, Number(offset) || 0);
  const sliced = enriched.slice(safeOffset, safeOffset + safeLimit);
  const hasMore = safeOffset + safeLimit < enriched.length;

  return {
    ok: true,
    status: 200,
    data: {
      total: enriched.length,
      has_more: hasMore,
      next_offset: hasMore ? safeOffset + safeLimit : null,
      comments: sliced,
    },
  };
}

export function postHallComment(authService, { hallId, targetType = "VIDEO", targetId, parentCommentId = "", body, userAuth = null, guestToken = "", guestPayload = null, nowMs = Date.now(), liveBroadcaster = null }) {
  const s = ensureStore(authService.state);
  const hall = s.musicHalls.find((h) => h.hall_id === hallId && !h.deleted_at);
  if (!hall) return { ok: false, status: 404, code: "HALL_NOT_FOUND", message: "تالار یافت نشد." };
  const tType = String(targetType || "VIDEO").toUpperCase();
  if (!["VIDEO", "LIVE"].includes(tType)) return { ok: false, status: 400, code: "INVALID_TARGET_TYPE", message: "نوع محتوا نامعتبر است." };

  if (tType === "LIVE") {
    const live = s.musicHallLivestreams.find((l) => l.live_id === targetId && !l.deleted_at);
    if (!live) return { ok: false, status: 404, code: "LIVE_NOT_FOUND", message: "پخش زنده یافت نشد." };
    if (live.comments_enabled === false) {
      return { ok: false, status: 403, code: "COMMENTS_DISABLED", message: "ارسال دیدگاه در این پخش زنده توسط مدیر غیرفعال شده است." };
    }
  }

  const cleanBody = cleanText(body, 1000);
  if (!cleanBody) return { ok: false, status: 400, code: "COMMENT_EMPTY", message: "متن دیدگاه نمی‌تواند خالی باشد." };

  const actor = resolveActorIdentity(authService, { userAuth, guestToken, guestFallback: guestPayload });
  if (!actor.ok) return actor;
  if (isActorBlockedInHall(s, hallId, actor.actorKey)) {
    return { ok: false, status: 403, code: "BLOCKED_IN_HALL", message: "شما در این تالار مجاز به ارسال دیدگاه نیستید." };
  }

  let resolvedParentId = "";
  let replyToUserId = "";
  let replyToName = "";
  const reqParent = cleanText(parentCommentId, 80);
  if (reqParent) {
    const parent = s.musicHallComments.find(
      (x) => !x.deleted_at && x.comment_id === reqParent && x.hall_id === hallId && x.target_type === tType && x.target_id === targetId
    );
    if (parent) {
      resolvedParentId = parent.parent_comment_id || parent.comment_id;
      replyToUserId = parent.user_id || "";
      replyToName = parent.author_name || "";
    } else {
      resolvedParentId = reqParent;
    }
  }

  const nowIso = new Date(nowMs).toISOString();
  const comment = {
    comment_id: genId("cmt"),
    hall_id: hallId,
    target_type: tType,
    target_id: targetId,
    parent_comment_id: resolvedParentId,
    reply_to_user_id: replyToUserId,
    reply_to_name: replyToName,
    actor_key: actor.actorKey,
    user_id: actor.userId,
    guest_id: actor.guestId,
    author_name: actor.displayName,
    author_avatar_url: actor.avatarUrl,
    is_registered_user: actor.isRegistered,
    is_verified: actor.isVerified,
    is_admin_reply: Boolean(userAuth?.admin),
    body: cleanBody,
    likes_count: 0,
    deleted_at: null,
    created_at: nowIso,
    created_at_epoch_ms: nowMs,
  };
  s.musicHallComments.push(comment);

  if (replyToUserId && replyToUserId !== actor.userId) {
    pushSocialReplyNotification(s, {
      targetUserId: replyToUserId,
      replyAuthorName: actor.displayName,
      contentType: `HALL_${tType}`,
      contentId: targetId,
      commentId: comment.comment_id,
      excerpt: cleanBody,
      nowMs,
    });
  }
  if (typeof authService._persist === "function") authService._persist();

  const publicComment = {
    comment_id: comment.comment_id,
    hall_id: comment.hall_id,
    target_type: comment.target_type,
    target_id: comment.target_id,
    parent_comment_id: comment.parent_comment_id,
    reply_to_user_id: comment.reply_to_user_id,
    reply_to_name: comment.reply_to_name,
    author_name: comment.author_name,
    author_avatar_url: comment.author_avatar_url,
    is_registered_user: comment.is_registered_user,
    is_verified: comment.is_verified,
    is_admin_reply: comment.is_admin_reply,
    is_own_comment: true,
    body: comment.body,
    likes_count: 0,
    is_liked: false,
    reply_count: 0,
    created_at: comment.created_at,
    created_at_epoch_ms: comment.created_at_epoch_ms,
  };

  if (tType === "LIVE" && typeof liveBroadcaster === "function") {
    liveBroadcaster(targetId, { type: "LIVE_COMMENT", comment: publicComment });
  }

  return {
    ok: true,
    status: 201,
    data: {
      comment: publicComment,
      ...(actor.guestToken ? { guestToken: actor.guestToken } : {}),
    },
  };
}

export function deleteHallCommentSoft(authService, { auth = null, userAuth = null, guestToken = "", hallId, commentId, nowMs = Date.now(), liveBroadcaster = null }) {
  const s = ensureStore(authService.state);
  const hall = s.musicHalls.find((h) => h.hall_id === hallId && !h.deleted_at);
  if (!hall) return { ok: false, status: 404, code: "HALL_NOT_FOUND", message: "تالار یافت نشد." };
  const c = s.musicHallComments.find((x) => x.comment_id === commentId && x.hall_id === hallId && !x.deleted_at);
  if (!c) return { ok: false, status: 404, code: "COMMENT_NOT_FOUND", message: "دیدگاه یافت نشد." };

  const isAllowedAdmin = Boolean(auth?.ok && auth.admin && canAdminManageHall(auth.admin, hall));
  const actor = !isAllowedAdmin ? resolveActorIdentity(authService, { userAuth, guestToken }) : { ok: false };
  const isOwner = Boolean(actor.ok && c.actor_key === actor.actorKey);

  if (!isAllowedAdmin && !isOwner) {
    if (!auth?.ok && !actor.ok) return { ok: false, status: 401, code: "UNAUTHORIZED", message: "احراز هویت الزامی است." };
    return { ok: false, status: 403, code: "FORBIDDEN_HALL_SCOPE", message: "مجوز حذف این دیدگاه را ندارید." };
  }
  c.deleted_at = new Date(nowMs).toISOString();
  c.deleted_by = isAllowedAdmin ? String(auth.admin.username || "") : String(actor.actorKey || "");
  if (isAllowedAdmin) {
    appendHallAudit(authService, { admin: auth.admin, hallId, action: "DELETE_COMMENT", targetType: "comment", targetId: commentId, summary: `حذف دیدگاه ${c.author_name}`, nowMs });
  }
  if (typeof authService._persist === "function") authService._persist();
  if (c.target_type === "LIVE" && typeof liveBroadcaster === "function") {
    liveBroadcaster(c.target_id, { type: "LIVE_COMMENT_DELETED", comment_id: commentId });
  }
  return { ok: true, status: 200, data: { deleted: true, comment_id: commentId } };
}

export function reportHallComment(authService, { hallId, commentId, reason, userAuth = null, guestToken = "", nowMs = Date.now() }) {
  const s = ensureStore(authService.state);
  const c = s.musicHallComments.find((x) => x.comment_id === commentId && x.hall_id === hallId && !x.deleted_at);
  if (!c) return { ok: false, status: 404, code: "COMMENT_NOT_FOUND", message: "دیدگاه یافت نشد." };
  const actor = resolveActorIdentity(authService, { userAuth, guestToken });
  const report = {
    id: genId("rpt"),
    hall_id: hallId,
    comment_id: commentId,
    comment_excerpt: c.body.slice(0, 160),
    author_name: c.author_name,
    reason: cleanText(reason || "محتوای نامناسب", 300),
    reporter_key: actor.ok ? actor.actorKey : "anonymous",
    status: "OPEN",
    created_at: new Date(nowMs).toISOString(),
  };
  s.musicHallReports.push(report);
  if (typeof authService._persist === "function") authService._persist();
  return { ok: true, status: 201, data: { report_id: report.id } };
}

export function blockUserInHall(authService, { auth, hallId, actorKey = "", commentId = "", reason = "", active = true, nowMs = Date.now(), liveBroadcaster = null }) {
  if (!auth?.ok || !auth.admin) return { ok: false, status: 401, code: "UNAUTHORIZED", message: "احراز هویت مدیر الزامی است." };
  const s = ensureStore(authService.state);
  const hall = s.musicHalls.find((h) => h.hall_id === hallId && !h.deleted_at);
  if (!hall || !canAdminManageHall(auth.admin, hall)) return { ok: false, status: 403, code: "FORBIDDEN_HALL_SCOPE", message: "مجوز مسدودسازی در این تالار را ندارید." };

  let targetKey = cleanText(actorKey, 160);
  let targetName = "";
  if (!targetKey && commentId) {
    const c = s.musicHallComments.find((x) => x.comment_id === commentId && x.hall_id === hallId);
    if (c) {
      targetKey = c.actor_key;
      targetName = c.author_name;
    }
  }
  if (!targetKey) return { ok: false, status: 400, code: "ACTOR_REQUIRED", message: "شناسه کاربر نامعتبر است." };

  let block = s.musicHallBlocks.find((b) => b.hall_id === hallId && b.actor_key === targetKey);
  if (block) {
    block.active = Boolean(active);
    block.reason = cleanText(reason || block.reason, 300);
    block.updated_at = new Date(nowMs).toISOString();
  } else {
    block = {
      id: genId("blk"),
      hall_id: hallId,
      actor_key: targetKey,
      display_name: targetName || targetKey,
      reason: cleanText(reason || "تخلف از قوانین تالار", 300),
      active: Boolean(active),
      blocked_by: String(auth.admin.username || ""),
      created_at: new Date(nowMs).toISOString(),
    };
    s.musicHallBlocks.push(block);
  }
  appendHallAudit(authService, { admin: auth.admin, hallId, action: active ? "BLOCK_USER" : "UNBLOCK_USER", targetType: "block", targetId: block.id, summary: `${active ? "مسدودسازی" : "رفع مسدودیت"} ${block.display_name}`, nowMs });
  if (typeof authService._persist === "function") authService._persist();
  if (active && typeof liveBroadcaster === "function") {
    for (const l of s.musicHallLivestreams.filter((x) => x.hall_id === hallId && x.status === "LIVE")) {
      liveBroadcaster(l.live_id, { type: "LIVE_USER_BLOCKED", actor_key: targetKey });
    }
  }
  return { ok: true, status: 200, data: { block } };
}

// --- LIVE STREAMING (REAL WEBRTC / LIVEKIT SFU + SIGNALING) ---
export function startHallLive(authService, { auth, hallId, payload = {}, nowMs = Date.now(), liveBroadcaster = null }) {
  if (!auth?.ok || !auth.admin) return { ok: false, status: 401, code: "UNAUTHORIZED", message: "احراز هویت مدیر الزامی است." };
  const s = ensureStore(authService.state);
  const hall = s.musicHalls.find((h) => h.hall_id === hallId && !h.deleted_at);
  if (!hall) return { ok: false, status: 404, code: "HALL_NOT_FOUND", message: "تالار یافت نشد." };
  if (!canAdminManageHall(auth.admin, hall)) return { ok: false, status: 403, code: "FORBIDDEN_HALL_SCOPE", message: "مجوز شروع پخش زنده این تالار را ندارید." };

  const liveId = genId("hall_live");
  const nowIso = new Date(nowMs).toISOString();
  const title = cleanText(payload.title || `پخش زنده ${hall.name}`, 180);
  const qualityProfile = cleanText(payload.quality_profile || payload.qualityProfile || "AUTO_720P", 40);

  const live = {
    live_id: liveId,
    hall_id: hallId,
    sfu_room_name: `mok_hall_${hallId}_${liveId}`,
    title,
    status: "LIVE",
    host_username: String(auth.admin.username || ""),
    host_display_name: String(auth.admin.displayName || auth.admin.username || "مدیر تالار"),
    comments_enabled: payload.comments_enabled !== false,
    quality_profile: qualityProfile,
    viewer_count: 0,
    peak_viewer_count: 0,
    likes_count: 0,
    archived_media_id: "",
    started_at: nowIso,
    ended_at: "",
    created_at: nowIso,
    created_at_epoch_ms: nowMs,
    deleted_at: null,
  };
  s.musicHallLivestreams.push(live);
  hall.status = "LIVE";
  hall.updated_at = nowIso;

  const sfu = buildSfuSessionCredentials({
    room: { id: liveId, sfuRoomName: live.sfu_room_name },
    participant: { userId: `host_${auth.admin.username || "admin"}`, displayName: live.host_display_name, canSpeak: true, isServerMuted: false },
    tokenSecret: authService.tokenSecret,
    nowMs,
  });
  sfu.signalingPath = "/ws/hall-live";

  appendHallAudit(authService, { admin: auth.admin, hallId, action: "START_LIVE", targetType: "livestream", targetId: liveId, summary: `شروع پخش زنده «${title}» (mode=${sfu.sfuMode})`, nowMs });
  if (typeof authService._persist === "function") authService._persist();
  if (typeof liveBroadcaster === "function") {
    liveBroadcaster(liveId, { type: "LIVE_STATUS", live_id: liveId, status: "LIVE" });
  }
  return { ok: true, status: 201, data: { live, sfu } };
}

export function controlHallLive(authService, { auth, hallId, liveId, action, payload = {}, nowMs = Date.now(), liveBroadcaster = null }) {
  if (!auth?.ok || !auth.admin) return { ok: false, status: 401, code: "UNAUTHORIZED", message: "احراز هویت مدیر الزامی است." };
  const s = ensureStore(authService.state);
  const hall = s.musicHalls.find((h) => h.hall_id === hallId && !h.deleted_at);
  if (!hall || !canAdminManageHall(auth.admin, hall)) return { ok: false, status: 403, code: "FORBIDDEN_HALL_SCOPE", message: "مجوز کنترل پخش زنده این تالار را ندارید." };
  const live = s.musicHallLivestreams.find((l) => l.live_id === liveId && l.hall_id === hallId && !l.deleted_at);
  if (!live) return { ok: false, status: 404, code: "LIVE_NOT_FOUND", message: "پخش زنده یافت نشد." };

  const act = String(action || "").toUpperCase();
  const nowIso = new Date(nowMs).toISOString();
  if (act === "PAUSE") {
    live.status = "PAUSED";
  } else if (act === "RESUME") {
    live.status = "LIVE";
  } else if (act === "TOGGLE_COMMENTS") {
    live.comments_enabled = payload.comments_enabled !== undefined ? Boolean(payload.comments_enabled) : !live.comments_enabled;
  } else if (act === "END") {
    const alreadyEnded = String(live.status || "").toUpperCase() === "ENDED";
    live.status = "ENDED";
    if (!alreadyEnded || !live.ended_at) live.ended_at = nowIso;
    if (hall.status === "LIVE") hall.status = "OPEN";
    if ((!alreadyEnded || !live.archived_media_id) && payload.archive_as_video && payload.recorded_video_url) {
      const vidRes = upsertHallVideo(authService, {
        auth,
        hallId,
        payload: {
          title: payload.archive_title || `آرشیو لایو: ${live.title}`,
          description: `ضبط‌شده از پخش زنده ${hall.name}`,
          video_url: payload.recorded_video_url,
          cover_url: payload.cover_url || hall.cover_image_url || "",
          tags: ["آرشیو-لایو", hall.name],
          status: "PUBLISHED",
        },
        nowMs,
      });
      if (vidRes.ok) live.archived_media_id = vidRes.data.video.media_id;
    }
  } else {
    return { ok: false, status: 400, code: "INVALID_ACTION", message: "عملیات لایو نامعتبر است." };
  }

  appendHallAudit(authService, { admin: auth.admin, hallId, action: `LIVE_${act}`, targetType: "livestream", targetId: liveId, summary: `عملیات ${act} روی پخش زنده «${live.title}»`, nowMs });
  if (typeof authService._persist === "function") authService._persist();
  if (typeof liveBroadcaster === "function") {
    liveBroadcaster(liveId, {
      type: "LIVE_STATUS",
      live_id: liveId,
      status: live.status,
      ended_at: live.ended_at || "",
      comments_enabled: live.comments_enabled,
      archived_media_id: live.archived_media_id || "",
    });
  }
  return { ok: true, status: 200, data: { live } };
}

export function joinHallLive(authService, { hallId, liveId, userAuth = null, guestToken = "", nowMs = Date.now() }) {
  const s = ensureStore(authService.state);
  const hall = s.musicHalls.find((h) => h.hall_id === hallId && !h.deleted_at);
  if (!hall) return { ok: false, status: 404, code: "HALL_NOT_FOUND", message: "تالار یافت نشد." };
  const live = s.musicHallLivestreams.find((l) => l.live_id === liveId && l.hall_id === hallId && !l.deleted_at);
  if (!live) return { ok: false, status: 404, code: "LIVE_NOT_FOUND", message: "پخش زنده یافت نشد." };
  if (String(live.status || "").toUpperCase() === "ENDED") {
    return { ok: false, status: 410, code: "LIVE_ENDED", message: "این پخش زنده به پایان رسیده است." };
  }

  const actor = resolveActorIdentity(authService, { userAuth, guestToken });
  const viewerKey = actor.ok ? actor.actorKey : `anon_${crypto.randomBytes(4).toString("hex")}`;
  if (actor.ok && isActorBlockedInHall(s, hallId, actor.actorKey)) {
    return { ok: false, status: 403, code: "BLOCKED_IN_HALL", message: "دسترسی شما به این پخش زنده محدود شده است." };
  }

  const sfu = buildSfuSessionCredentials({
    room: { id: liveId, sfuRoomName: live.sfu_room_name },
    participant: { userId: viewerKey, displayName: actor.ok ? actor.displayName : "بیننده", canSpeak: false, isServerMuted: true },
    tokenSecret: authService.tokenSecret,
    nowMs,
  });
  sfu.signalingPath = "/ws/hall-live";

  const recentComments = listHallComments(authService, { hallId, targetType: "LIVE", targetId: liveId, userAuth, guestToken }).data.comments.slice(-60);
  return {
    ok: true,
    status: 200,
    data: {
      live,
      sfu,
      comments: recentComments,
      likes_count: s.musicHallLikes.filter((l) => l.target_type === "LIVE" && l.target_id === liveId).length,
      is_liked: Boolean(actor.ok && s.musicHallLikes.some((l) => l.target_type === "LIVE" && l.target_id === liveId && l.actor_key === actor.actorKey)),
      server_now_epoch_ms: nowMs,
    },
  };
}

// --- SCHEDULES (COUNTDOWN & AUTO-REOPENING) ---
export function upsertHallSchedule(authService, { auth, hallId, payload = {}, nowMs = Date.now() }) {
  if (!auth?.ok || !auth.admin) return { ok: false, status: 401, code: "UNAUTHORIZED", message: "احراز هویت مدیر الزامی است." };
  const s = ensureStore(authService.state);
  const hall = s.musicHalls.find((h) => h.hall_id === hallId && !h.deleted_at);
  if (!hall || !canAdminManageHall(auth.admin, hall)) return { ok: false, status: 403, code: "FORBIDDEN_HALL_SCOPE", message: "مجوز زمان‌بندی بازگشایی این تالار را ندارید." };

  const opensAtEpochMs = parseOpensAtEpochMs({
    opensAtIso: payload.opens_at_iso || payload.opensAtIso,
    dateStr: payload.open_date || payload.openDate,
    timeStr: payload.open_time || payload.openTime,
    timezone: payload.timezone || "Asia/Tehran",
  });
  if (!opensAtEpochMs || opensAtEpochMs <= 0) {
    return { ok: false, status: 400, code: "INVALID_SCHEDULE_TIME", message: "تاریخ و ساعت بازگشایی معتبر الزامی است." };
  }
  const destRaw = String(payload.destination_type || payload.destinationType || "MUSIC_PAGE").toUpperCase();
  const destinationType = DEST_TYPES.has(destRaw) ? destRaw : "MUSIC_PAGE";
  const nowIso = new Date(nowMs).toISOString();

  const existing = s.musicHallSchedules.find((sc) => sc.schedule_id === (payload.schedule_id || payload.scheduleId) && sc.hall_id === hallId && !sc.deleted_at);
  const schedule = existing || {
    schedule_id: genId("sch"),
    hall_id: hallId,
    created_at: nowIso,
    deleted_at: null,
  };
  schedule.event_id = cleanText(payload.event_id || payload.eventId || "", 80);
  schedule.open_date = cleanText(payload.open_date || payload.openDate || "", 20);
  schedule.open_time = cleanText(payload.open_time || payload.openTime || "", 12);
  schedule.timezone = cleanText(payload.timezone || "Asia/Tehran", 60);
  schedule.opens_at_epoch_ms = opensAtEpochMs;
  schedule.opens_at_iso = new Date(opensAtEpochMs).toISOString();
  schedule.pre_open_message = cleanText(payload.pre_open_message || payload.preOpenMessage || `تالار «${hall.name}» به‌زودی بازگشایی می‌شود.`, 400);
  schedule.destination_type = destinationType;
  schedule.destination_id = cleanText(payload.destination_id || payload.destinationId || hallId, 120);
  schedule.status = opensAtEpochMs > nowMs ? "SCHEDULED" : "OPEN";
  schedule.is_active = payload.is_active !== false;
  schedule.updated_at = nowIso;

  if (!existing) s.musicHallSchedules.push(schedule);
  hall.status = schedule.status === "SCHEDULED" ? "SCHEDULED" : "OPEN";
  hall.updated_at = nowIso;

  appendHallAudit(authService, { admin: auth.admin, hallId, action: "SET_SCHEDULE", targetType: "schedule", targetId: schedule.schedule_id, summary: `زمان‌بندی بازگشایی برای ${schedule.opens_at_iso} (مقصد: ${destinationType})`, nowMs });
  if (typeof authService._persist === "function") authService._persist();
  return { ok: true, status: 200, data: { schedule: formatScheduleWithCountdown(schedule, nowMs) } };
}

// --- ANALYTICS & MODERATION OVERVIEW ---
export function getHallAnalytics(authService, { auth, hallId }) {
  if (!auth?.ok || !auth.admin) return { ok: false, status: 401, code: "UNAUTHORIZED", message: "احراز هویت مدیر الزامی است." };
  const s = ensureStore(authService.state);
  const hall = s.musicHalls.find((h) => h.hall_id === hallId && !h.deleted_at);
  if (!hall || !canAdminManageHall(auth.admin, hall)) return { ok: false, status: 403, code: "FORBIDDEN_HALL_SCOPE", message: "مجوز مشاهده آمار این تالار را ندارید." };

  const videos = s.musicHallMedia.filter((m) => !m.deleted_at && m.hall_id === hallId);
  const lives = s.musicHallLivestreams.filter((l) => !l.deleted_at && l.hall_id === hallId);
  const comments = s.musicHallComments.filter((c) => !c.deleted_at && c.hall_id === hallId);
  const likesCount = s.musicHallLikes.filter((l) => l.hall_id === hallId).length;
  const followersCount = s.musicHallFollowers.filter((f) => f.hall_id === hallId).length;
  const totalShares = videos.reduce((acc, v) => acc + Number(v.shares_count || 0), 0);
  const peakViewers = lives.reduce((acc, l) => Math.max(acc, Number(l.peak_viewer_count || 0)), 0);
  const reports = s.musicHallReports.filter((r) => r.hall_id === hallId && r.status === "OPEN");
  const blocks = s.musicHallBlocks.filter((b) => b.hall_id === hallId && b.active !== false);
  const auditLogs = s.musicHallAuditLogs.filter((a) => a.hall_id === hallId).slice(-60).reverse();

  return {
    ok: true,
    status: 200,
    data: {
      stats: {
        hall_views: Number(hall.views_count || 0),
        followers_count: followersCount,
        videos_count: videos.length,
        lives_count: lives.length,
        comments_count: comments.length,
        likes_count: likesCount,
        shares_count: totalShares,
        peak_live_viewers: peakViewers,
        open_reports_count: reports.length,
        blocked_users_count: blocks.length,
      },
      reports,
      blocks,
      audit_logs: auditLogs,
      comments: comments.slice(-100).reverse().map((c) => ({
        comment_id: c.comment_id,
        target_type: c.target_type,
        target_id: c.target_id,
        author_name: c.author_name,
        actor_key: c.actor_key,
        is_registered_user: Boolean(c.is_registered_user),
        body: c.body,
        created_at: c.created_at,
      })),
    },
  };
}
