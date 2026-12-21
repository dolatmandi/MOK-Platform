import crypto from "node:crypto";

export const BARG_RIZAN_SORT_OPTIONS = Object.freeze([
  "newest",
  "oldest",
  "most_viewed",
  "most_liked",
  "most_commented",
]);

export const MIN_WATCH_MS = 5000;
export const MIN_WATCH_PERCENT = 30;
export const DEFAULT_VIEW_DEDUPE_WINDOW_MS = 30 * 60 * 1000;
export const MIN_VIEW_BURST_GAP_MS = 10 * 1000;
export const COMMENT_DUPLICATE_WINDOW_MS = 60 * 1000;
export const COMMENT_COOLDOWN_MS = 3 * 1000;
export const DEFAULT_PAGE_SIZE = 20;
export const MAX_PAGE_SIZE = 100;
export const MAX_COMMENT_LENGTH = 1000;
export const COMMENT_PROFILE_INCOMPLETE_MESSAGE =
  "برای ثبت دیدگاه، ابتدا اطلاعات پروفایل کاربری خود را تکمیل کنید.";
export const VIDEO_SHARE_BASE_URL = "https://mok.app/video";

export function normalizeSortOption(raw) {
  const clean = String(raw || "newest").trim().toLowerCase();
  if (clean === "newest" || clean === "latest" || clean === "newest_first") return "newest";
  if (clean === "oldest" || clean === "oldest_first") return "oldest";
  if (clean === "most_viewed" || clean === "views" || clean === "popular") return "most_viewed";
  if (clean === "most_liked" || clean === "likes") return "most_liked";
  if (clean === "most_commented" || clean === "comments") return "most_commented";
  return "newest";
}

export function normalizeVideoType(raw) {
  const clean = String(raw || "").trim().toUpperCase();
  if (clean === "ARCHIVE" || clean === "BARG_ARCHIVE" || clean === "BARG_RIZAN_ARCHIVE") return "ARCHIVE";
  if (clean === "MEDIA" || clean === "MEDIA_ITEM") return "MEDIA";
  return "";
}

export function cleanVideoId(raw) {
  const id = String(raw || "").trim();
  if (!id || id.length > 200) return "";
  // Disallow control characters or path separators in keys
  if (/[\r\n\t\0/\\]/.test(id)) return "";
  return id;
}

export function buildVideoKey(videoType, videoId) {
  const prefix = videoType === "ARCHIVE" ? "archive" : "media";
  return `${prefix}:${videoId}`;
}

export function buildVideoShareUrl({ videoType = "MEDIA", videoId = "", section = "barg-rizan", clubId = "" } = {}) {
  const safeType = encodeURIComponent(String(videoType || "MEDIA").toUpperCase());
  const safeId = encodeURIComponent(String(videoId || "").trim());
  const safeSection = encodeURIComponent(String(section || "barg-rizan").trim().toLowerCase());
  const base = `${VIDEO_SHARE_BASE_URL}?section=${safeSection}&type=${safeType}&id=${safeId}`;
  return clubId ? `${base}&clubId=${encodeURIComponent(String(clubId).trim())}` : base;
}

export function sanitizeGuestId(raw) {
  const clean = String(raw || "").trim();
  if (!clean || clean.length < 8 || clean.length > 64) return "";
  if (!/^[a-zA-Z0-9_-]+$/.test(clean)) return "";
  return clean;
}

function normalizePhoneDigits(raw) {
  return String(raw || "")
    .replace(/[۰-۹]/g, (d) => String(d.charCodeAt(0) - "۰".charCodeAt(0)))
    .replace(/[٠-٩]/g, (d) => String(d.charCodeAt(0) - "٠".charCodeAt(0)))
    .replace(/\D/g, "");
}

export function isProfileCompleteForComment(user) {
  if (!user || typeof user !== "object") return false;
  if (user.isDeleted || user.isSuspended) return false;
  const uid = String(user.userId || user.id || "").trim();
  if (!uid) return false;
  const first = String(user.firstName || "").trim();
  const last = String(user.lastName || "").trim();
  const fullName = String(user.fullName || user.displayName || `${first} ${last}`.trim()).trim();
  const nameParts = fullName.split(/\s+/).filter(Boolean);
  const hasFullName = (first.length >= 2 && last.length >= 2) ||
    (nameParts.length >= 2 && nameParts[0].length >= 2 && nameParts[1].length >= 2);
  const phoneDigits = normalizePhoneDigits(user.phone || "");
  const hasValidPhone = phoneDigits.length >= 10 && phoneDigits.length <= 15;
  return hasFullName && hasValidPhone;
}

export function ensureEngagementStore(state) {
  if (!state.bargRizanEngagement || typeof state.bargRizanEngagement !== "object" || Array.isArray(state.bargRizanEngagement)) {
    state.bargRizanEngagement = {};
  }
  const store = state.bargRizanEngagement;
  if (!store.viewCounts || typeof store.viewCounts !== "object" || Array.isArray(store.viewCounts)) {
    store.viewCounts = {};
  }
  if (!store.viewEventsByUserVideo || typeof store.viewEventsByUserVideo !== "object" || Array.isArray(store.viewEventsByUserVideo)) {
    store.viewEventsByUserVideo = {};
  }
  if (!store.lastViewEventByActor || typeof store.lastViewEventByActor !== "object" || Array.isArray(store.lastViewEventByActor)) {
    store.lastViewEventByActor = {};
  }
  if (!store.likesByVideo || typeof store.likesByVideo !== "object" || Array.isArray(store.likesByVideo)) {
    store.likesByVideo = {};
  }
  if (!store.commentsByVideo || typeof store.commentsByVideo !== "object" || Array.isArray(store.commentsByVideo)) {
    store.commentsByVideo = {};
  }
  if (!store.savesByVideo || typeof store.savesByVideo !== "object" || Array.isArray(store.savesByVideo)) {
    store.savesByVideo = {};
  }
  if (!store.shareCounts || typeof store.shareCounts !== "object" || Array.isArray(store.shareCounts)) {
    store.shareCounts = {};
  }
  return store;
}

function parseEpochFromValue(value) {
  if (typeof value === "number" && Number.isFinite(value) && value > 0) {
    return Math.floor(value);
  }
  if (typeof value === "string" && value.trim()) {
    const trimmed = value.trim();
    if (/^\d{10,16}$/.test(trimmed)) {
      const n = Number(trimmed);
      if (Number.isFinite(n) && n > 0) return trimmed.length <= 10 ? n * 1000 : n;
    }
    const parsed = Date.parse(trimmed);
    if (Number.isFinite(parsed) && parsed > 0) return parsed;
  }
  return 0;
}

function extractEpochFromId(id) {
  const m = String(id || "").match(/(\d{13})/);
  if (!m) return 0;
  const n = Number(m[1]);
  // Guard against arbitrary numeric IDs; only treat plausible epoch ms (2020..2100)
  if (Number.isFinite(n) && n >= 1577836800000 && n <= 4102444800000) {
    return n;
  }
  return 0;
}

export function resolveVideoTimestampMs(record) {
  if (!record || typeof record !== "object") return 0;
  return (
    parseEpochFromValue(record.publishedAtMs) ||
    parseEpochFromValue(record.published_at_ms) ||
    parseEpochFromValue(record.createdAtMs) ||
    parseEpochFromValue(record.created_at_ms) ||
    parseEpochFromValue(record.publishedAt) ||
    parseEpochFromValue(record.published_at) ||
    parseEpochFromValue(record.createdAt) ||
    parseEpochFromValue(record.created_at) ||
    extractEpochFromId(record.id) ||
    parseEpochFromValue(record.updatedAt) ||
    parseEpochFromValue(record.updated_at) ||
    0
  );
}

export function stampArchiveVideoTimestamps(prevConfig, nextConfig, nowMs) {
  const prevItems = Array.isArray(prevConfig?.items) ? prevConfig.items : [];
  const prevById = new Map();
  for (const it of prevItems) {
    if (it && typeof it.id === "string" && it.id.trim()) {
      prevById.set(it.id.trim(), it);
    }
  }
  const safeNext = nextConfig && typeof nextConfig === "object" ? { ...nextConfig } : { items: [] };
  const rawItems = Array.isArray(safeNext.items) ? safeNext.items : [];
  const nowIso = new Date(nowMs).toISOString();
  safeNext.items = rawItems
    .filter((it) => it && typeof it === "object")
    .map((it) => {
      const id = String(it.id || "").trim();
      const prev = id ? prevById.get(id) : null;
      const existingTs = resolveVideoTimestampMs(prev) || resolveVideoTimestampMs(it);
      const publishedAtMs = existingTs > 0 ? existingTs : nowMs;
      const createdAt = prev?.createdAt || it.createdAt || new Date(publishedAtMs).toISOString();
      return {
        ...it,
        id,
        publishedAtMs,
        createdAtMs: resolveVideoTimestampMs(prev) > 0 ? (Number(prev.createdAtMs) || publishedAtMs) : publishedAtMs,
        createdAt,
        updatedAt: nowIso,
      };
    });
  return safeNext;
}

function resolveViewerIdentity(service, token, guestId = "") {
  if (token) {
    const auth = service.verifyToken(token);
    if (auth?.ok) {
      if (auth.audience === "admin" && auth.admin) {
        const actorId = `admin:${auth.admin.id || auth.admin.username}`;
        const displayName = auth.admin.displayTitle || auth.admin.displayName || auth.admin.username || "مدیریت MOK";
        return { ok: true, isGuest: false, isAdmin: true, actorId, userId: String(auth.admin.id || auth.admin.username), displayName, auth };
      }
      if (auth.audience === "user" && auth.user) {
        const uid = String(auth.user.userId || auth.user.id || "");
        if (uid) {
          const actorId = `user:${uid}`;
          const first = String(auth.user.firstName || "").trim();
          const last = String(auth.user.lastName || "").trim();
          const displayName = `${first} ${last}`.trim() || auth.user.fullName || auth.user.displayName || "عضو MOK";
          return { ok: true, isGuest: false, isAdmin: false, actorId, userId: uid, displayName, auth };
        }
      }
    }
  }
  const cleanGuest = sanitizeGuestId(guestId);
  if (cleanGuest) {
    return {
      ok: true,
      isGuest: true,
      isAdmin: false,
      actorId: `guest:${cleanGuest}`,
      userId: "",
      guestId: cleanGuest,
      displayName: "کاربر مهمان",
      auth: null,
    };
  }
  return null;
}

function resolveEngagementActor(service, token, guestId = "") {
  const viewer = resolveViewerIdentity(service, token, guestId);
  if (viewer?.ok) return viewer;
  return {
    ok: false,
    status: 401,
    code: "AUTH_REQUIRED",
    message: "برای ثبت لایک یا بازدید، شناسه مهمان یا ورود به حساب کاربری الزامی است.",
  };
}

function requireViewerIdentity(service, token) {
  if (!token) {
    return { ok: false, status: 401, code: "AUTH_REQUIRED", message: COMMENT_PROFILE_INCOMPLETE_MESSAGE };
  }
  const auth = service.verifyToken(token);
  if (!auth?.ok) return auth;
  if (auth.audience === "admin" && auth.admin) {
    const actorId = `admin:${auth.admin.id || auth.admin.username}`;
    const displayName = auth.admin.displayTitle || auth.admin.displayName || auth.admin.username || "مدیریت MOK";
    return { ok: true, isGuest: false, isAdmin: true, actorId, userId: String(auth.admin.id || auth.admin.username), displayName, auth };
  }
  if (auth.audience === "user" && auth.user) {
    const uid = String(auth.user.userId || auth.user.id || "");
    if (!uid) {
      return { ok: false, status: 401, code: "INVALID_USER", message: "حساب کاربری نامعتبر است." };
    }
    const actorId = `user:${uid}`;
    const first = String(auth.user.firstName || "").trim();
    const last = String(auth.user.lastName || "").trim();
    const displayName = `${first} ${last}`.trim() || auth.user.fullName || auth.user.displayName || "عضو MOK";
    return { ok: true, isGuest: false, isAdmin: false, actorId, userId: uid, displayName, auth };
  }
  return { ok: false, status: 401, code: "AUTH_REQUIRED", message: COMMENT_PROFILE_INCOMPLETE_MESSAGE };
}

function findVideoRecord(state, videoId, requestedType = "") {
  const archiveItems = Array.isArray(state.portalConfig?.mok_barg_rizan_videos?.items)
    ? state.portalConfig.mok_barg_rizan_videos.items
    : [];
  const mediaItems = Array.isArray(state.cmsItems?.media) ? state.cmsItems.media : [];

  const normType = normalizeVideoType(requestedType);
  if (normType === "ARCHIVE") {
    const found = archiveItems.find((v) => v && String(v.id || "").trim() === videoId);
    return found ? { videoType: "ARCHIVE", record: found } : null;
  }
  if (normType === "MEDIA") {
    const found = mediaItems.find((m) => m && String(m.id || "").trim() === videoId);
    return found ? { videoType: "MEDIA", record: found } : null;
  }
  const foundArchive = archiveItems.find((v) => v && String(v.id || "").trim() === videoId);
  if (foundArchive) return { videoType: "ARCHIVE", record: foundArchive };
  const foundMedia = mediaItems.find((m) => m && String(m.id || "").trim() === videoId);
  if (foundMedia) return { videoType: "MEDIA", record: foundMedia };
  return null;
}

function getEngagementStats(store, videoKey, record, viewerActorId = "") {
  const storedViews = Number(store.viewCounts[videoKey] || 0);
  const legacyViews = Number(record?.viewCount ?? record?.view_count ?? 0);
  const viewCount = Math.max(
    Number.isFinite(storedViews) ? Math.floor(storedViews) : 0,
    Number.isFinite(legacyViews) ? Math.floor(legacyViews) : 0
  );
  const rawLikes = store.likesByVideo[videoKey];
  const likesArr = Array.isArray(rawLikes) ? rawLikes : [];
  const likedByMe = Boolean(viewerActorId && likesArr.includes(viewerActorId));
  const rawComments = store.commentsByVideo[videoKey];
  const commentsArr = Array.isArray(rawComments) ? rawComments.filter((c) => c && !c.isDeleted) : [];
  const rawSaves = store.savesByVideo[videoKey];
  const savesArr = Array.isArray(rawSaves) ? rawSaves : [];
  const savedByMe = Boolean(viewerActorId && savesArr.includes(viewerActorId));
  const rawShares = Number(store.shareCounts[videoKey] || 0);
  const sharesCount = Number.isFinite(rawShares) ? Math.max(0, Math.floor(rawShares)) : 0;
  return {
    viewCount,
    likesCount: likesArr.length,
    commentsCount: commentsArr.length,
    likedByMe,
    savesCount: savesArr.length,
    savedByMe,
    sharesCount,
  };
}

export function enrichMediaListWithEngagement(state, mediaList, viewerActorId = "") {
  const store = ensureEngagementStore(state);
  return (Array.isArray(mediaList) ? mediaList : []).map((item) => {
    if (!item || typeof item !== "object") return item;
    const id = String(item.id || "").trim();
    if (!id) return item;
    const key = buildVideoKey("MEDIA", id);
    const stats = getEngagementStats(store, key, item, viewerActorId);
    const publishedAtMs = resolveVideoTimestampMs(item);
    return {
      ...item,
      publishedAtMs,
      viewCount: stats.viewCount,
      likesCount: stats.likesCount,
      commentsCount: stats.commentsCount,
      likedByMe: stats.likedByMe,
      savesCount: stats.savesCount,
      savedByMe: stats.savedByMe,
      sharesCount: stats.sharesCount,
    };
  });
}

export function enrichArchiveVideosConfigWithEngagement(state, rawConfig, viewerActorId = "") {
  if (!rawConfig || typeof rawConfig !== "object") return rawConfig;
  const store = ensureEngagementStore(state);
  const items = Array.isArray(rawConfig.items) ? rawConfig.items : [];
  return {
    ...rawConfig,
    items: items.map((item) => {
      if (!item || typeof item !== "object") return item;
      const id = String(item.id || "").trim();
      if (!id) return item;
      const key = buildVideoKey("ARCHIVE", id);
      const stats = getEngagementStats(store, key, item, viewerActorId);
      const publishedAtMs = resolveVideoTimestampMs(item);
      return {
        ...item,
        publishedAtMs,
        viewCount: stats.viewCount,
        likesCount: stats.likesCount,
        commentsCount: stats.commentsCount,
        likedByMe: stats.likedByMe,
        savesCount: stats.savesCount,
        savedByMe: stats.savedByMe,
        sharesCount: stats.sharesCount,
      };
    }),
  };
}

function compareVideos(a, b, sort) {
  const tieBreak = () => {
    if (b.publishedAtMs !== a.publishedAtMs) return b.publishedAtMs - a.publishedAtMs;
    return String(b.id || "").localeCompare(String(a.id || ""));
  };
  switch (sort) {
    case "oldest":
      if (a.publishedAtMs !== b.publishedAtMs) return a.publishedAtMs - b.publishedAtMs;
      return String(a.id || "").localeCompare(String(b.id || ""));
    case "most_viewed":
      if (b.viewCount !== a.viewCount) return b.viewCount - a.viewCount;
      return tieBreak();
    case "most_liked":
      if (b.likesCount !== a.likesCount) return b.likesCount - a.likesCount;
      return tieBreak();
    case "most_commented":
      if (b.commentsCount !== a.commentsCount) return b.commentsCount - a.commentsCount;
      return tieBreak();
    case "newest":
    default:
      return tieBreak();
  }
}

function matchesVideoSearchQuery(item, normalizedQuery) {
  if (!normalizedQuery) return true;
  const hay = [
    item.title,
    item.description,
    item.instrumentTag,
    item.genreTag,
    item.categoryId,
    Array.isArray(item.tags) ? item.tags.join(" ") : String(item.tags || ""),
  ]
    .join(" ")
    .toLowerCase();
  return normalizedQuery
    .split(/\s+/)
    .filter(Boolean)
    .every((term) => hay.includes(term));
}

export function listBargRizanVideos(service, {
  token = "",
  guestId = "",
  sort = "newest",
  page = 1,
  pageSize = DEFAULT_PAGE_SIZE,
  videoType = "",
  q = "",
  scope = "ALL",
  clubId = "",
  eventKey = "",
  genreTag = "",
  mediaType = "",
  includeUnpublished = false,
  canManageMediaFn = () => false,
} = {}) {
  const viewer = resolveViewerIdentity(service, token, guestId);
  const viewerActorId = viewer?.actorId || "";
  const isMediaAdmin = Boolean(viewer?.auth && canManageMediaFn(viewer.auth));
  const showUnpublished = Boolean(includeUnpublished && isMediaAdmin);

  const normSort = normalizeSortOption(sort);
  const normType = normalizeVideoType(videoType);
  const normQuery = String(q || "").trim().toLowerCase();
  const normScope = String(scope || "ALL").trim().toUpperCase();
  const normClubId = String(clubId || "").trim().toLowerCase();
  const normEventKey = String(eventKey || "").trim().toUpperCase();
  const normGenreTag = String(genreTag || "").trim().toLowerCase();
  const normMediaType = String(mediaType || "").trim().toUpperCase();
  const safePage = Math.max(1, Math.floor(Number(page) || 1));
  const safePageSize = Math.min(MAX_PAGE_SIZE, Math.max(1, Math.floor(Number(pageSize) || DEFAULT_PAGE_SIZE)));

  const store = ensureEngagementStore(service.state);
  const unified = [];

  if ((!normType || normType === "ARCHIVE") && normScope !== "CLUBS" && !normEventKey) {
    const archiveItems = Array.isArray(service.state.portalConfig?.mok_barg_rizan_videos?.items)
      ? service.state.portalConfig.mok_barg_rizan_videos.items
      : [];
    for (const v of archiveItems) {
      if (!v || !v.id) continue;
      if (v.published === false && !showUnpublished) continue;
      const id = String(v.id).trim();
      const key = buildVideoKey("ARCHIVE", id);
      const stats = getEngagementStats(store, key, v, viewerActorId);
      const publishedAtMs = resolveVideoTimestampMs(v);
      const item = {
        id,
        videoKey: key,
        videoType: "ARCHIVE",
        title: String(v.title || ""),
        description: String(v.description || ""),
        videoUrl: String(v.videoUrl || ""),
        embedUrl: "",
        coverUrl: String(v.coverUrl || ""),
        duration: String(v.duration || ""),
        instrumentTag: String(v.instrumentTag || ""),
        genreTag: String(v.genreTag || ""),
        categoryId: String(v.categoryId || ""),
        tags: Array.isArray(v.tags) ? v.tags : [],
        mediaType: "VIDEO",
        published: v.published !== false,
        publishedAtMs,
        createdAtText: String(v.createdAtText || ""),
        sortOrder: Number(v.sortOrder || 0),
        viewCount: stats.viewCount,
        likesCount: stats.likesCount,
        commentsCount: stats.commentsCount,
        likedByMe: stats.likedByMe,
        savesCount: stats.savesCount,
        savedByMe: stats.savedByMe,
        sharesCount: stats.sharesCount,
        shareUrl: buildVideoShareUrl({ videoType: "ARCHIVE", videoId: id, section: "barg-rizan" }),
      };
      if (matchesVideoSearchQuery(item, normQuery)) {
        unified.push(item);
      }
    }
  }

  if (!normType || normType === "MEDIA") {
    const mediaItems = Array.isArray(service.state.cmsItems?.media) ? service.state.cmsItems.media : [];
    for (const m of mediaItems) {
      if (!m || !m.id) continue;
      if (m.active === false && !showUnpublished) continue;
      if (m.approved === false && !showUnpublished) continue;
      const catId = String(m.categoryId || m.category_id || "").trim();
      const sourceSection = String(m.sourceSection || m.source_section || "").trim();
      const genreTagVal = String(m.genreTag || m.genre_tag || "").trim();
      const instrumentTag = String(m.instrumentTag || m.instrument_tag || "").trim();
      const itemMediaType = String(m.mediaType || m.media_type || "APARAT").trim().toUpperCase();
      if (normEventKey) {
        const matchesEvent = sourceSection.toUpperCase() === normEventKey || catId.toUpperCase() === normEventKey;
        if (!matchesEvent) continue;
      }
      if (normGenreTag && normGenreTag !== "all") {
        const tagList = Array.isArray(m.tags) ? m.tags.map((t) => String(t).toLowerCase()) : [];
        const matchesGenre =
          genreTagVal.toLowerCase() === normGenreTag ||
          instrumentTag.toLowerCase().includes(normGenreTag) ||
          tagList.some((t) => t === normGenreTag || t.includes(normGenreTag));
        if (!matchesGenre) continue;
      }
      if (normMediaType && normMediaType !== "ALL") {
        if (itemMediaType !== normMediaType) continue;
      }
      if (normScope === "CLUBS") {
        const hayScope = `${catId} ${genreTagVal} ${m.title || ""} ${m.description || ""}`.toLowerCase();
        const isClub = normClubId
          ? hayScope.includes(normClubId)
          : (hayScope.includes("club") || hayScope.includes("کلوب") || hayScope.includes("باشگاه"));
        if (!isClub) continue;
      }
      const id = String(m.id).trim();
      const key = buildVideoKey("MEDIA", id);
      const stats = getEngagementStats(store, key, m, viewerActorId);
      const publishedAtMs = resolveVideoTimestampMs(m);
      const genreTag = genreTagVal;
      const item = {
        id,
        videoKey: key,
        videoType: "MEDIA",
        title: String(m.title || ""),
        description: String(m.description || ""),
        videoUrl: String(m.sourceUrl || m.source_url || ""),
        embedUrl: String(m.embedUrl || m.embed_url || ""),
        coverUrl: String(m.thumbnailUrl || m.thumbnail_url || ""),
        duration: String(m.duration || ""),
        instrumentTag,
        genreTag,
        categoryId: catId,
        tags: Array.isArray(m.tags) ? m.tags : [],
        mediaType: String(m.mediaType || m.media_type || "APARAT"),
        published: m.approved !== false && m.active !== false,
        publishedAtMs,
        createdAtText: String(m.createdAt || ""),
        sortOrder: Number(m.sortOrder || 0),
        viewCount: stats.viewCount,
        likesCount: stats.likesCount,
        commentsCount: stats.commentsCount,
        likedByMe: stats.likedByMe,
        savesCount: stats.savesCount,
        savedByMe: stats.savedByMe,
        sharesCount: stats.sharesCount,
        shareUrl: buildVideoShareUrl({
          videoType: "MEDIA",
          videoId: id,
          section: normScope === "CLUBS" ? "clubs" : "barg-rizan",
          clubId: normScope === "CLUBS" ? clubId : "",
        }),
      };
      if (matchesVideoSearchQuery(item, normQuery)) {
        unified.push(item);
      }
    }
  }

  unified.sort((a, b) => compareVideos(a, b, normSort));

  const total = unified.length;
  const startIdx = (safePage - 1) * safePageSize;
  const items = unified.slice(startIdx, startIdx + safePageSize);
  const hasMore = startIdx + items.length < total;

  return {
    ok: true,
    status: 200,
    data: {
      items,
      total,
      page: safePage,
      pageSize: safePageSize,
      hasMore,
      sort: normSort,
      q: String(q || "").trim(),
      scope: normScope,
      ...(normEventKey ? { eventKey: normEventKey } : {}),
      ...(normGenreTag ? { genreTag: String(genreTag || "").trim() } : {}),
      ...(normMediaType ? { mediaType: normMediaType } : {}),
      serverNowMs: service.nowFn(),
    },
  };
}

export function recordBargRizanVideoView(service, {
  token = "",
  guestId = "",
  videoId = "",
  videoType = "",
  watchedMs = 0,
  durationMs = 0,
  percentWatched = 0,
  dedupeWindowMs = DEFAULT_VIEW_DEDUPE_WINDOW_MS,
} = {}) {
  const viewer = resolveEngagementActor(service, token, guestId);
  if (!viewer?.ok) return viewer;

  const cleanId = cleanVideoId(videoId);
  if (!cleanId) {
    return { ok: false, status: 400, code: "INVALID_VIDEO_ID", message: "شناسه ویدیو معتبر نیست." };
  }
  const found = findVideoRecord(service.state, cleanId, videoType);
  if (!found) {
    return { ok: false, status: 404, code: "VIDEO_NOT_FOUND", message: "ویدیوی مورد نظر یافت نشد." };
  }

  const safeWatchedMs = Number(watchedMs);
  const safeDurationMs = Number(durationMs);
  const safePercent = Number(percentWatched);
  if (!Number.isFinite(safeWatchedMs) || safeWatchedMs < 0 || safeWatchedMs > 24 * 60 * 60 * 1000 ||
      !Number.isFinite(safeDurationMs) || safeDurationMs < 0 ||
      !Number.isFinite(safePercent) || safePercent < 0 || safePercent > 100) {
    return { ok: false, status: 400, code: "INVALID_WATCH_METRICS", message: "اطلاعات زمان تماشا معتبر نیست." };
  }

  const videoKey = buildVideoKey(found.videoType, cleanId);
  const store = ensureEngagementStore(service.state);
  const currentStats = getEngagementStats(store, videoKey, found.record, viewer.actorId);

  const computedPercent = safeDurationMs > 0 ? Math.min(100, (safeWatchedMs / safeDurationMs) * 100) : 0;
  const effectivePercent = Math.max(safePercent, computedPercent);
  const meetsThreshold = safeWatchedMs >= MIN_WATCH_MS || (safeDurationMs > 0 && effectivePercent >= MIN_WATCH_PERCENT);

  if (!meetsThreshold) {
    return {
      ok: true,
      status: 200,
      data: {
        counted: false,
        reason: "THRESHOLD_NOT_MET",
        videoKey,
        videoType: found.videoType,
        videoId: cleanId,
        viewCount: currentStats.viewCount,
        minWatchMs: MIN_WATCH_MS,
        minWatchPercent: MIN_WATCH_PERCENT,
      },
    };
  }

  const nowMs = service.nowFn();
  // Anti-burst throttling for guest sessions to filter abnormal automated spikes
  if (viewer.isGuest) {
    const lastAnyMs = Number(store.lastViewEventByActor[viewer.actorId] || 0);
    if (lastAnyMs > 0 && nowMs - lastAnyMs < MIN_VIEW_BURST_GAP_MS) {
      return {
        ok: true,
        status: 200,
        data: {
          counted: false,
          reason: "BURST_THROTTLED",
          videoKey,
          videoType: found.videoType,
          videoId: cleanId,
          viewCount: currentStats.viewCount,
        },
      };
    }
  }

  const windowMs = Math.max(60_000, Number(dedupeWindowMs) || DEFAULT_VIEW_DEDUPE_WINDOW_MS);
  const dedupeKey = `${viewer.actorId}::${videoKey}`;
  const lastCountedMs = Number(store.viewEventsByUserVideo[dedupeKey] || 0);
  if (lastCountedMs > 0 && nowMs - lastCountedMs < windowMs) {
    return {
      ok: true,
      status: 200,
      data: {
        counted: false,
        reason: "DUPLICATE_WITHIN_WINDOW",
        videoKey,
        videoType: found.videoType,
        videoId: cleanId,
        viewCount: currentStats.viewCount,
        nextEligibleAtMs: lastCountedMs + windowMs,
      },
    };
  }

  const nextViewCount = currentStats.viewCount + 1;
  store.viewCounts[videoKey] = nextViewCount;
  store.viewEventsByUserVideo[dedupeKey] = nowMs;
  store.lastViewEventByActor[viewer.actorId] = nowMs;

  if (found.videoType === "MEDIA" && Array.isArray(service.state.cmsItems?.media)) {
    const idx = service.state.cmsItems.media.findIndex((m) => m && String(m.id || "").trim() === cleanId);
    if (idx >= 0) {
      service.state.cmsItems.media[idx] = {
        ...service.state.cmsItems.media[idx],
        viewCount: nextViewCount,
      };
    }
  }

  service._persist();
  return {
    ok: true,
    status: 200,
    data: {
      counted: true,
      isGuest: Boolean(viewer.isGuest),
      videoKey,
      videoType: found.videoType,
      videoId: cleanId,
      viewCount: nextViewCount,
      recordedAtMs: nowMs,
    },
  };
}

export function toggleBargRizanVideoLike(service, {
  token = "",
  guestId = "",
  videoId = "",
  videoType = "",
  action = "toggle",
} = {}) {
  const viewer = resolveEngagementActor(service, token, guestId);
  if (!viewer?.ok) return viewer;

  const cleanId = cleanVideoId(videoId);
  if (!cleanId) {
    return { ok: false, status: 400, code: "INVALID_VIDEO_ID", message: "شناسه ویدیو معتبر نیست." };
  }
  const found = findVideoRecord(service.state, cleanId, videoType);
  if (!found) {
    return { ok: false, status: 404, code: "VIDEO_NOT_FOUND", message: "ویدیوی مورد نظر یافت نشد." };
  }

  const videoKey = buildVideoKey(found.videoType, cleanId);
  const store = ensureEngagementStore(service.state);
  const currentSet = new Set(Array.isArray(store.likesByVideo[videoKey]) ? store.likesByVideo[videoKey] : []);

  const normAction = String(action || "toggle").trim().toLowerCase();
  if (normAction === "like") {
    currentSet.add(viewer.actorId);
  } else if (normAction === "unlike") {
    currentSet.delete(viewer.actorId);
  } else {
    if (currentSet.has(viewer.actorId)) currentSet.delete(viewer.actorId);
    else currentSet.add(viewer.actorId);
  }

  const updated = Array.from(currentSet);
  store.likesByVideo[videoKey] = updated;
  const likedByMe = currentSet.has(viewer.actorId);
  service._persist();

  return {
    ok: true,
    status: 200,
    data: {
      videoKey,
      videoType: found.videoType,
      videoId: cleanId,
      likedByMe,
      likesCount: updated.length,
    },
  };
}

export function toggleBargRizanVideoSave(service, {
  token = "",
  guestId = "",
  videoId = "",
  videoType = "",
  action = "toggle",
} = {}) {
  const viewer = resolveEngagementActor(service, token, guestId);
  if (!viewer?.ok) return viewer;

  const cleanId = cleanVideoId(videoId);
  if (!cleanId) {
    return { ok: false, status: 400, code: "INVALID_VIDEO_ID", message: "شناسه ویدیو معتبر نیست." };
  }
  const found = findVideoRecord(service.state, cleanId, videoType);
  if (!found) {
    return { ok: false, status: 404, code: "VIDEO_NOT_FOUND", message: "ویدیوی مورد نظر یافت نشد." };
  }

  const videoKey = buildVideoKey(found.videoType, cleanId);
  const store = ensureEngagementStore(service.state);
  const currentSet = new Set(Array.isArray(store.savesByVideo[videoKey]) ? store.savesByVideo[videoKey] : []);

  const normAction = String(action || "toggle").trim().toLowerCase();
  if (normAction === "save") {
    currentSet.add(viewer.actorId);
  } else if (normAction === "unsave") {
    currentSet.delete(viewer.actorId);
  } else {
    if (currentSet.has(viewer.actorId)) currentSet.delete(viewer.actorId);
    else currentSet.add(viewer.actorId);
  }

  const updated = Array.from(currentSet);
  store.savesByVideo[videoKey] = updated;
  const savedByMe = currentSet.has(viewer.actorId);
  service._persist();

  return {
    ok: true,
    status: 200,
    data: {
      videoKey,
      videoType: found.videoType,
      videoId: cleanId,
      savedByMe,
      savesCount: updated.length,
    },
  };
}

export function recordBargRizanVideoShare(service, {
  videoId = "",
  videoType = "",
} = {}) {
  const cleanId = cleanVideoId(videoId);
  if (!cleanId) {
    return { ok: false, status: 400, code: "INVALID_VIDEO_ID", message: "شناسه ویدیو معتبر نیست." };
  }
  const found = findVideoRecord(service.state, cleanId, videoType);
  if (!found) {
    return { ok: false, status: 404, code: "VIDEO_NOT_FOUND", message: "ویدیوی مورد نظر یافت نشد." };
  }

  const videoKey = buildVideoKey(found.videoType, cleanId);
  const store = ensureEngagementStore(service.state);
  const nextCount = Math.max(0, Math.floor(Number(store.shareCounts[videoKey] || 0))) + 1;
  store.shareCounts[videoKey] = nextCount;
  service._persist();

  return {
    ok: true,
    status: 200,
    data: {
      videoKey,
      videoType: found.videoType,
      videoId: cleanId,
      sharesCount: nextCount,
    },
  };
}

export function listBargRizanVideoComments(service, {
  token = "",
  videoId = "",
  videoType = "",
  canManageMediaFn = () => false,
} = {}) {
  const cleanId = cleanVideoId(videoId);
  if (!cleanId) {
    return { ok: false, status: 400, code: "INVALID_VIDEO_ID", message: "شناسه ویدیو معتبر نیست." };
  }
  const found = findVideoRecord(service.state, cleanId, videoType);
  if (!found) {
    return { ok: false, status: 404, code: "VIDEO_NOT_FOUND", message: "ویدیوی مورد نظر یافت نشد." };
  }

  const viewer = resolveViewerIdentity(service, token);
  const isMediaAdmin = Boolean(viewer && canManageMediaFn(viewer.auth));
  const videoKey = buildVideoKey(found.videoType, cleanId);
  const store = ensureEngagementStore(service.state);
  const raw = Array.isArray(store.commentsByVideo[videoKey]) ? store.commentsByVideo[videoKey] : [];
  const items = raw
    .filter((c) => c && !c.isDeleted)
    .sort((a, b) => Number(b.createdAtMs || 0) - Number(a.createdAtMs || 0))
    .map((c) => ({
      id: c.id,
      videoKey,
      videoType: found.videoType,
      videoId: cleanId,
      parentCommentId: c.parentCommentId || "",
      userId: c.userId || "",
      userName: c.userName || "عضو MOK",
      body: c.body || "",
      createdAtMs: Number(c.createdAtMs || 0),
      createdAtIso: c.createdAtIso || "",
      canDelete: Boolean(viewer && (isMediaAdmin || c.actorId === viewer.actorId)),
    }));

  return {
    ok: true,
    status: 200,
    data: {
      videoKey,
      videoType: found.videoType,
      videoId: cleanId,
      comments: items,
      commentsCount: items.length,
    },
  };
}

export function addBargRizanVideoComment(service, {
  token = "",
  videoId = "",
  videoType = "",
  body = "",
  parentCommentId = "",
} = {}) {
  const viewer = requireViewerIdentity(service, token);
  if (!viewer?.ok) return viewer;

  // Server-side enforcement: non-admin members MUST have a completed verified profile
  if (!viewer.isAdmin && !isProfileCompleteForComment(viewer.auth?.user)) {
    return {
      ok: false,
      status: 403,
      code: "PROFILE_INCOMPLETE",
      message: COMMENT_PROFILE_INCOMPLETE_MESSAGE,
    };
  }

  const cleanId = cleanVideoId(videoId);
  if (!cleanId) {
    return { ok: false, status: 400, code: "INVALID_VIDEO_ID", message: "شناسه ویدیو معتبر نیست." };
  }
  const found = findVideoRecord(service.state, cleanId, videoType);
  if (!found) {
    return { ok: false, status: 404, code: "VIDEO_NOT_FOUND", message: "ویدیوی مورد نظر یافت نشد." };
  }

  const cleanBody = String(body || "").trim();
  if (!cleanBody) {
    return { ok: false, status: 400, code: "EMPTY_COMMENT", message: "متن نظر نمی‌تواند خالی باشد." };
  }
  if (cleanBody.length > MAX_COMMENT_LENGTH) {
    return { ok: false, status: 400, code: "COMMENT_TOO_LONG", message: `طول نظر نباید بیش از ${MAX_COMMENT_LENGTH} کاراکتر باشد.` };
  }

  const videoKey = buildVideoKey(found.videoType, cleanId);
  const store = ensureEngagementStore(service.state);
  const list = Array.isArray(store.commentsByVideo[videoKey]) ? store.commentsByVideo[videoKey] : [];
  const cleanParentId = cleanVideoId(parentCommentId);
  if (cleanParentId) {
    const parentExists = list.some((c) => c && !c.isDeleted && c.id === cleanParentId);
    if (!parentExists) {
      return { ok: false, status: 404, code: "PARENT_COMMENT_NOT_FOUND", message: "دیدگاه مرجع برای پاسخ یافت نشد." };
    }
  }

  const nowMs = service.nowFn();
  // Anti-spam cooldown & duplicate suppression per actor
  const recentActorComments = list.filter((c) => c && !c.isDeleted && c.actorId === viewer.actorId);
  const latestByActor = recentActorComments
    .reduce((max, c) => Math.max(max, Number(c.createdAtMs || 0)), 0);
  if (latestByActor > 0 && nowMs - latestByActor < COMMENT_COOLDOWN_MS) {
    return {
      ok: false,
      status: 429,
      code: "COMMENT_RATE_LIMITED",
      message: "لطفاً چند لحظه پیش از ارسال دیدگاه بعدی صبر کنید.",
    };
  }
  const normalizedBody = cleanBody.toLowerCase().replace(/\s+/g, " ");
  const isDuplicate = recentActorComments.some((c) => {
    const age = nowMs - Number(c.createdAtMs || 0);
    if (age >= COMMENT_DUPLICATE_WINDOW_MS) return false;
    return String(c.body || "").trim().toLowerCase().replace(/\s+/g, " ") === normalizedBody;
  });
  if (isDuplicate) {
    return {
      ok: false,
      status: 409,
      code: "DUPLICATE_COMMENT",
      message: "این دیدگاه قبلاً ثبت شده است. لطفاً متن تکراری ارسال نکنید.",
    };
  }

  // Always derive display name from the server-verified profile (never client input)
  const verifiedDisplayName = viewer.isAdmin
    ? String(viewer.displayName || "مدیریت MOK")
    : (`${String(viewer.auth?.user?.firstName || "").trim()} ${String(viewer.auth?.user?.lastName || "").trim()}`.trim() ||
      String(viewer.auth?.user?.fullName || "").trim() ||
      "عضو MOK");

  const comment = {
    id: `bvc_${nowMs}_${crypto.randomBytes(3).toString("hex")}`,
    videoKey,
    videoType: found.videoType,
    videoId: cleanId,
    parentCommentId: cleanParentId,
    actorId: viewer.actorId,
    userId: viewer.userId,
    userName: verifiedDisplayName.slice(0, 120),
    body: cleanBody,
    createdAtMs: nowMs,
    createdAtIso: new Date(nowMs).toISOString(),
    isDeleted: false,
  };

  list.push(comment);
  store.commentsByVideo[videoKey] = list;
  service._persist();

  const commentsCount = list.filter((c) => c && !c.isDeleted).length;
  return {
    ok: true,
    status: 201,
    data: {
      comment: {
        id: comment.id,
        videoKey,
        videoType: comment.videoType,
        videoId: cleanId,
        parentCommentId: comment.parentCommentId,
        userId: comment.userId,
        userName: comment.userName,
        body: comment.body,
        createdAtMs: comment.createdAtMs,
        createdAtIso: comment.createdAtIso,
        canDelete: true,
      },
      commentsCount,
    },
  };
}

export function deleteBargRizanVideoComment(service, {
  token = "",
  videoId = "",
  videoType = "",
  commentId = "",
  canManageMediaFn = () => false,
} = {}) {
  const viewer = requireViewerIdentity(service, token);
  if (!viewer?.ok) return viewer;

  const cleanId = cleanVideoId(videoId);
  const cleanCommentId = cleanVideoId(commentId);
  if (!cleanId || !cleanCommentId) {
    return { ok: false, status: 400, code: "INVALID_ID", message: "شناسه ویدیو یا نظر معتبر نیست." };
  }
  const found = findVideoRecord(service.state, cleanId, videoType);
  if (!found) {
    return { ok: false, status: 404, code: "VIDEO_NOT_FOUND", message: "ویدیوی مورد نظر یافت نشد." };
  }

  const videoKey = buildVideoKey(found.videoType, cleanId);
  const store = ensureEngagementStore(service.state);
  const list = Array.isArray(store.commentsByVideo[videoKey]) ? store.commentsByVideo[videoKey] : [];
  const idx = list.findIndex((c) => c && !c.isDeleted && c.id === cleanCommentId);
  if (idx < 0) {
    return { ok: false, status: 404, code: "COMMENT_NOT_FOUND", message: "نظر مورد نظر یافت نشد." };
  }

  const target = list[idx];
  const isMediaAdmin = canManageMediaFn(viewer.auth);
  if (target.actorId !== viewer.actorId && !isMediaAdmin) {
    return { ok: false, status: 403, code: "FORBIDDEN", message: "شما مجاز به حذف این نظر نیستید." };
  }

  list[idx] = {
    ...target,
    isDeleted: true,
    deletedAtMs: service.nowFn(),
    deletedBy: viewer.actorId,
  };
  store.commentsByVideo[videoKey] = list;
  service._persist();

  const commentsCount = list.filter((c) => c && !c.isDeleted).length;
  return {
    ok: true,
    status: 200,
    data: {
      deletedId: cleanCommentId,
      videoKey,
      videoType: found.videoType,
      videoId: cleanId,
      commentsCount,
    },
  };
}
