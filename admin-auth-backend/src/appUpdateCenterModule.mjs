import crypto from "node:crypto";
import fs from "node:fs";
import path from "node:path";

export const DEFAULT_UPDATE_MAIN_MESSAGE =
  "داریم یه سری تغییرات خوب روی برنامه انجام می‌دیم. کمی صبوری کنین، خبرای خوبی در راهه.";

export const APP_UPDATE_LIFECYCLE_STATES = new Set([
  "IDLE",
  "READY",
  "SCHEDULED",
  "ACTIVE",
  "PAUSED",
  "CANCELLED",
]);

export const APP_UPDATE_SCHEDULE_MODES = new Set(["IMMEDIATE", "SCHEDULED"]);

export const APP_UPDATE_VIDEO_SOURCE_TYPES = new Set([
  "BUILTIN_PIANO",
  "BUILTIN_AUTUMN",
  "BUILTIN_ATTACHED",
  "UPLOADED_URL",
]);

export const APP_UPDATE_DISPLAY_MODES = new Set(["COVER", "CONTAIN"]);

export const APP_UPDATE_TELEMETRY_EVENTS = new Set([
  "NOTIFIED",
  "DOWNLOAD_STARTED",
  "DOWNLOAD_COMPLETED",
  "DOWNLOAD_FAILED",
  "CHECKSUM_VERIFIED",
  "CHECKSUM_FAILED",
  "INSTALL_SUCCESS",
  "ERROR",
  "HEARTBEAT",
]);

export const UPDATE_MEDIA_LIMITS = {
  VIDEO_MAX_BYTES: 50 * 1024 * 1024,
  AUDIO_MAX_BYTES: 15 * 1024 * 1024,
  IMAGE_MAX_BYTES: 10 * 1024 * 1024,
  ALLOWED_VIDEO_MIMES: new Set(["video/mp4", "video/webm", "video/quicktime"]),
  ALLOWED_AUDIO_MIMES: new Set([
    "audio/mpeg",
    "audio/mp3",
    "audio/mp4",
    "audio/x-m4a",
    "audio/ogg",
    "audio/wav",
    "audio/webm",
  ]),
  ALLOWED_IMAGE_MIMES: new Set(["image/jpeg", "image/jpg", "image/png", "image/webp"]),
};

const ATTACHED_VIDEO_RELATIVE_PATH = path.join(
  "public",
  "assets",
  "aistudio",
  "ayahdaib_20261220_024058607_50602c99.mp4"
);

export const ATTACHED_VIDEO_ROUTE = "/api/app/update-media/attached-video";

export function resolveAttachedUpdateVideoPath(cwd = process.cwd()) {
  const candidates = [
    path.resolve(cwd, ATTACHED_VIDEO_RELATIVE_PATH),
    path.resolve(cwd, "..", ATTACHED_VIDEO_RELATIVE_PATH),
  ];
  for (const candidate of candidates) {
    try {
      if (fs.existsSync(candidate) && fs.statSync(candidate).isFile()) {
        return candidate;
      }
    } catch {
      // ignore inaccessible candidates
    }
  }
  return "";
}

export function listBuiltInUpdateVideoPresets(cwd = process.cwd()) {
  const presets = [
    {
      sourceType: "BUILTIN_PIANO",
      label: "ویدئوی پیانوی پیش‌فرض MOK",
      description: "سبک و هماهنگ با فضای لوکس مینیمال موک (داخلی اپلیکیشن)",
      url: "",
      sizeBytes: 529 * 1024,
      mimeType: "video/mp4",
      available: true,
    },
    {
      sourceType: "BUILTIN_AUTUMN",
      label: "ویدئوی طبیعت پاییزی MOK",
      description: "فضای آرام و سینمایی (داخلی اپلیکیشن)",
      url: "",
      sizeBytes: 2600 * 1024,
      mimeType: "video/mp4",
      available: true,
    },
  ];
  const attachedPath = resolveAttachedUpdateVideoPath(cwd);
  if (attachedPath) {
    let sizeBytes = 0;
    try {
      sizeBytes = fs.statSync(attachedPath).size;
    } catch {
      sizeBytes = 0;
    }
    presets.push({
      sourceType: "BUILTIN_ATTACHED",
      label: "ویدئوی بارگذاری‌شده پیوست",
      description: "فایل ویدئوی ارسالی برای پس‌زمینه صفحه به‌روزرسانی (استریم از سرور)",
      url: ATTACHED_VIDEO_ROUTE,
      sizeBytes,
      mimeType: "video/mp4",
      available: true,
    });
  }
  return presets;
}

export function isSafeUpdateMediaUrl(raw) {
  const s = String(raw || "").trim();
  if (!s) return true;
  if (/^(javascript|data|vbscript|file|content|intent):/i.test(s)) return false;
  if (s === ATTACHED_VIDEO_ROUTE) return true;
  if (/^\/api\/portal\/media\/[A-Za-z0-9._-]+(\?.*)?$/.test(s)) return true;
  if (/^https:\/\/.+/i.test(s)) return true;
  return /^http:\/\/(5\.160\.203\.192(:\d+)?|localhost(:\d+)?|127\.0\.0\.1(:\d+)?|10\.0\.2\.2(:\d+)?)(\/.*)?$/i.test(s);
}

export function clampNumber(value, min, max, fallback) {
  const n = Number(value);
  if (!Number.isFinite(n)) return fallback;
  return Math.max(min, Math.min(max, n));
}

export function buildDefaultUpdateCopy() {
  return {
    title: "MOK",
    mainMessage: DEFAULT_UPDATE_MAIN_MESSAGE,
    description: "پس از پایان دریافت، می‌توانید با اطمینان نسخه جدید را نصب و استفاده کنید.",
    downloadingText: "در حال دریافت نسخه جدید...",
    successText: "به‌روزرسانی با موفقیت انجام شد.",
    errorText: "دریافت نسخه جدید با خطا مواجه شد. لطفاً اتصال اینترنت را بررسی کنید.",
    primaryButtonText: "دریافت نسخه جدید",
    retryButtonText: "تلاش مجدد",
    laterButtonText: "بعداً",
  };
}

export function buildDefaultUpdateVideo() {
  return {
    sourceType: "BUILTIN_PIANO",
    url: "",
    posterUrl: "",
    fileName: "bg_piano_mok.mp4",
    sizeBytes: 0,
    mimeType: "video/mp4",
    displayModeMobile: "COVER",
    displayModeDesktop: "COVER",
    scrimOpacity: 0.56,
  };
}

export function buildDefaultUpdateAudio() {
  return {
    enabled: true,
    url: "",
    fileName: "",
    sizeBytes: 0,
    mimeType: "",
    defaultVolume: 0.45,
  };
}

export function sanitizeUpdateVideoSettings(raw, prev = null) {
  const def = buildDefaultUpdateVideo();
  const base = prev && typeof prev === "object" ? { ...def, ...prev } : def;
  const src = raw && typeof raw === "object" && !Array.isArray(raw) ? raw : base;
  const rawType = String(src.sourceType || base.sourceType || "BUILTIN_PIANO")
    .trim()
    .toUpperCase();
  const sourceType = APP_UPDATE_VIDEO_SOURCE_TYPES.has(rawType) ? rawType : "BUILTIN_PIANO";
  const rawUrl = String(src.url ?? "").trim().slice(0, 600);
  const url =
    sourceType === "BUILTIN_ATTACHED"
      ? ATTACHED_VIDEO_ROUTE
      : sourceType === "UPLOADED_URL"
        ? (isSafeUpdateMediaUrl(rawUrl) ? rawUrl : "")
        : "";
  const rawPoster = String(src.posterUrl ?? "").trim().slice(0, 600);
  const posterUrl = isSafeUpdateMediaUrl(rawPoster) ? rawPoster : "";
  const rawMobileMode = String(src.displayModeMobile || base.displayModeMobile || "COVER")
    .trim()
    .toUpperCase();
  const rawDesktopMode = String(src.displayModeDesktop || base.displayModeDesktop || "COVER")
    .trim()
    .toUpperCase();
  return {
    sourceType,
    url,
    posterUrl,
    fileName: String(src.fileName || "").trim().slice(0, 140),
    sizeBytes: Math.max(0, Number.parseInt(String(src.sizeBytes ?? 0), 10) || 0),
    mimeType: String(src.mimeType || "").trim().slice(0, 80),
    displayModeMobile: APP_UPDATE_DISPLAY_MODES.has(rawMobileMode) ? rawMobileMode : "COVER",
    displayModeDesktop: APP_UPDATE_DISPLAY_MODES.has(rawDesktopMode) ? rawDesktopMode : "COVER",
    scrimOpacity: Number(clampNumber(src.scrimOpacity, 0.0, 0.92, base.scrimOpacity ?? 0.56).toFixed(2)),
  };
}

export function sanitizeCustomUpdateVideos(rawList, fallbackList = []) {
  const source = Array.isArray(rawList) ? rawList : Array.isArray(fallbackList) ? fallbackList : [];
  const seen = new Set();
  const out = [];
  for (const item of source) {
    if (!item || typeof item !== "object") continue;
    const url = String(item.url || "").trim().slice(0, 600);
    if (!url || !isSafeUpdateMediaUrl(url) || seen.has(url)) continue;
    seen.add(url);
    out.push({
      sourceType: "UPLOADED_URL",
      label: String(item.label || item.fileName || url.split("/").pop() || "ویدئوی بارگذاری‌شده").trim().slice(0, 120),
      description: String(item.description || "ویدئوی پس‌زمینه بارگذاری‌شده توسط مدیریت").trim().slice(0, 220),
      url,
      sizeBytes: Math.max(0, Number.parseInt(String(item.sizeBytes ?? 0), 10) || 0),
      mimeType: String(item.mimeType || "video/mp4").trim().slice(0, 80),
      available: true,
    });
    if (out.length >= 24) break;
  }
  return out;
}

export function mergeCustomUpdateVideo(existingList, video) {
  const list = sanitizeCustomUpdateVideos(existingList);
  if (!video || typeof video !== "object") return list;
  if (String(video.sourceType || "").toUpperCase() !== "UPLOADED_URL") return list;
  const url = String(video.url || "").trim().slice(0, 600);
  if (!url || !isSafeUpdateMediaUrl(url)) return list;
  if (list.some((item) => item.url === url)) return list;
  return sanitizeCustomUpdateVideos([
    {
      sourceType: "UPLOADED_URL",
      label: String(video.fileName || url.split("/").pop() || "ویدئوی بارگذاری‌شده").trim().slice(0, 120),
      description: "ویدئوی پس‌زمینه بارگذاری‌شده توسط مدیریت",
      url,
      sizeBytes: Number(video.sizeBytes || 0),
      mimeType: String(video.mimeType || "video/mp4"),
      available: true,
    },
    ...list,
  ]);
}

export function sanitizeUpdateAudioSettings(raw, prev = null) {
  const def = buildDefaultUpdateAudio();
  const base = prev && typeof prev === "object" ? { ...def, ...prev } : def;
  const src = raw && typeof raw === "object" && !Array.isArray(raw) ? raw : base;
  const rawUrl = String(src.url ?? "").trim().slice(0, 600);
  const url = isSafeUpdateMediaUrl(rawUrl) ? rawUrl : "";
  return {
    enabled: typeof src.enabled === "boolean" ? src.enabled : Boolean(base.enabled),
    url,
    fileName: String(src.fileName || "").trim().slice(0, 140),
    sizeBytes: Math.max(0, Number.parseInt(String(src.sizeBytes ?? 0), 10) || 0),
    mimeType: String(src.mimeType || "").trim().slice(0, 80),
    defaultVolume: Number(clampNumber(src.defaultVolume, 0.0, 1.0, base.defaultVolume ?? 0.45).toFixed(2)),
  };
}

export function sanitizeUpdateCopy(raw, prev = null) {
  const def = buildDefaultUpdateCopy();
  const base = prev && typeof prev === "object" ? { ...def, ...prev } : def;
  const src = raw && typeof raw === "object" && !Array.isArray(raw) ? raw : base;
  const pick = (key, maxLen, fallback) => {
    const val = src[key] !== undefined ? String(src[key]).trim() : String(base[key] ?? fallback).trim();
    return (val || fallback).slice(0, maxLen);
  };
  return {
    title: pick("title", 80, def.title),
    mainMessage: pick("mainMessage", 500, def.mainMessage),
    description: src.description !== undefined ? String(src.description).trim().slice(0, 800) : String(base.description ?? def.description).slice(0, 800),
    downloadingText: pick("downloadingText", 180, def.downloadingText),
    successText: pick("successText", 180, def.successText),
    errorText: pick("errorText", 220, def.errorText),
    primaryButtonText: pick("primaryButtonText", 60, def.primaryButtonText),
    retryButtonText: pick("retryButtonText", 60, def.retryButtonText),
    laterButtonText: pick("laterButtonText", 60, def.laterButtonText),
  };
}

export function validateUpdateMediaPayload(rawVideo, rawAudio) {
  if (rawVideo && typeof rawVideo === "object") {
    const vType = String(rawVideo.sourceType || "BUILTIN_PIANO").trim().toUpperCase();
    if (!APP_UPDATE_VIDEO_SOURCE_TYPES.has(vType)) {
      return { ok: false, code: "INVALID_VIDEO_SOURCE", message: "نوع منبع ویدئوی پس‌زمینه معتبر نیست." };
    }
    const vUrl = String(rawVideo.url || "").trim();
    if (vType === "UPLOADED_URL" && vUrl && !isSafeUpdateMediaUrl(vUrl)) {
      return { ok: false, code: "INVALID_VIDEO_URL", message: "نشانی ویدئوی پس‌زمینه معتبر یا امن نیست." };
    }
    const posterUrl = String(rawVideo.posterUrl || "").trim();
    if (posterUrl && !isSafeUpdateMediaUrl(posterUrl)) {
      return { ok: false, code: "INVALID_POSTER_URL", message: "نشانی تصویر پیش‌نمایش ویدئو معتبر یا امن نیست." };
    }
    const vMime = String(rawVideo.mimeType || "").trim().toLowerCase();
    if (vType === "UPLOADED_URL" && vMime && !UPDATE_MEDIA_LIMITS.ALLOWED_VIDEO_MIMES.has(vMime)) {
      return { ok: false, code: "UNSUPPORTED_VIDEO_FORMAT", message: "فرمت ویدئو مجاز نیست. فقط MP4، WebM یا MOV پشتیبانی می‌شود." };
    }
    const vSize = Number(rawVideo.sizeBytes || 0);
    if (Number.isFinite(vSize) && vSize > UPDATE_MEDIA_LIMITS.VIDEO_MAX_BYTES) {
      return { ok: false, code: "VIDEO_TOO_LARGE", message: "حجم ویدئوی پس‌زمینه نباید بیشتر از ۵۰ مگابایت باشد." };
    }
  }
  if (rawAudio && typeof rawAudio === "object") {
    const aUrl = String(rawAudio.url || "").trim();
    if (aUrl && !isSafeUpdateMediaUrl(aUrl)) {
      return { ok: false, code: "INVALID_AUDIO_URL", message: "نشانی فایل موسیقی پس‌زمینه معتبر یا امن نیست." };
    }
    const aMime = String(rawAudio.mimeType || "").trim().toLowerCase();
    if (aUrl && aMime && !UPDATE_MEDIA_LIMITS.ALLOWED_AUDIO_MIMES.has(aMime)) {
      return { ok: false, code: "UNSUPPORTED_AUDIO_FORMAT", message: "فرمت فایل صوتی مجاز نیست. فقط MP3، M4A، OGG یا WAV پشتیبانی می‌شود." };
    }
    const aSize = Number(rawAudio.sizeBytes || 0);
    if (Number.isFinite(aSize) && aSize > UPDATE_MEDIA_LIMITS.AUDIO_MAX_BYTES) {
      return { ok: false, code: "AUDIO_TOO_LARGE", message: "حجم فایل موسیقی پس‌زمینه نباید بیشتر از ۱۵ مگابایت باشد." };
    }
  }
  return { ok: true };
}

export function buildDefaultDraftConfig(baseConfig = null) {
  const b = baseConfig && typeof baseConfig === "object" ? baseConfig : {};
  return {
    latestVersionCode: Math.max(0, Number.parseInt(String(b.latestVersionCode ?? 0), 10) || 0),
    latestVersionName: String(b.latestVersionName || "").trim().slice(0, 64),
    minSupportedVersionCode: Math.max(0, Number.parseInt(String(b.minSupportedVersionCode ?? 0), 10) || 0),
    minSupportedVersionName: String(b.minSupportedVersionName || "").trim().slice(0, 64),
    updateMode: String(b.updateMode || "OPTIONAL").trim().toUpperCase() === "FORCED" ? "FORCED" : "OPTIONAL",
    releaseDateText: String(b.releaseDateText || "").trim().slice(0, 80),
    releaseNotes: String(b.releaseNotes || "").trim().slice(0, 2000),
    downloadUrl: String(b.downloadUrl || "").trim().slice(0, 500),
    actionLabel: String(b.actionLabel || "دریافت نسخه جدید").trim().slice(0, 60) || "دریافت نسخه جدید",
    scheduleMode: APP_UPDATE_SCHEDULE_MODES.has(String(b.scheduleMode || "").toUpperCase())
      ? String(b.scheduleMode).toUpperCase()
      : "IMMEDIATE",
    scheduledAtEpochMs: Math.max(0, Number(b.scheduledAtEpochMs) || 0),
    video: sanitizeUpdateVideoSettings(b.video),
    customVideos: sanitizeCustomUpdateVideos(b.customVideos),
    audio: sanitizeUpdateAudioSettings(b.audio),
    copy: sanitizeUpdateCopy(b.copy),
  };
}

export function sanitizeDraftConfig(raw, prevDraft = null, fallbackBase = null) {
  const base = prevDraft && typeof prevDraft === "object"
    ? buildDefaultDraftConfig(prevDraft)
    : buildDefaultDraftConfig(fallbackBase);
  const src = raw && typeof raw === "object" && !Array.isArray(raw) ? raw : {};
  const rawMode = String(src.updateMode ?? base.updateMode ?? "OPTIONAL").trim().toUpperCase();
  const rawSchedMode = String(src.scheduleMode ?? base.scheduleMode ?? "IMMEDIATE").trim().toUpperCase();
  const nextVideo = sanitizeUpdateVideoSettings(src.video, base.video);
  const mergedCustom = mergeCustomUpdateVideo(
    sanitizeCustomUpdateVideos(src.customVideos, base.customVideos),
    nextVideo
  );
  return {
    latestVersionCode: Math.max(0, Number.parseInt(String(src.latestVersionCode ?? base.latestVersionCode ?? 0), 10) || 0),
    latestVersionName: String(src.latestVersionName ?? base.latestVersionName ?? "").trim().slice(0, 64),
    minSupportedVersionCode: Math.max(0, Number.parseInt(String(src.minSupportedVersionCode ?? base.minSupportedVersionCode ?? 0), 10) || 0),
    minSupportedVersionName: String(src.minSupportedVersionName ?? base.minSupportedVersionName ?? "").trim().slice(0, 64),
    updateMode: rawMode === "FORCED" ? "FORCED" : "OPTIONAL",
    releaseDateText: String(src.releaseDateText ?? base.releaseDateText ?? "").trim().slice(0, 80),
    releaseNotes: String(src.releaseNotes ?? base.releaseNotes ?? "").trim().slice(0, 2000),
    downloadUrl: String(src.downloadUrl ?? base.downloadUrl ?? "").trim().slice(0, 500),
    actionLabel: String(src.actionLabel ?? base.actionLabel ?? "دریافت نسخه جدید").trim().slice(0, 60) || "دریافت نسخه جدید",
    scheduleMode: APP_UPDATE_SCHEDULE_MODES.has(rawSchedMode) ? rawSchedMode : "IMMEDIATE",
    scheduledAtEpochMs: Math.max(0, Number(src.scheduledAtEpochMs ?? base.scheduledAtEpochMs ?? 0) || 0),
    video: nextVideo,
    customVideos: mergedCustom,
    audio: sanitizeUpdateAudioSettings(src.audio, base.audio),
    copy: sanitizeUpdateCopy(src.copy, base.copy),
  };
}

export function deriveLifecycleState(rawCfg) {
  const explicit = String(rawCfg?.lifecycleState || "").trim().toUpperCase();
  if (APP_UPDATE_LIFECYCLE_STATES.has(explicit)) return explicit;
  if (Boolean(rawCfg?.enabled)) return "ACTIVE";
  if (Number(rawCfg?.latestVersionCode || 0) > 0 || String(rawCfg?.latestVersionName || "").trim()) return "READY";
  return "IDLE";
}

export function ensureUpdateCenterTelemetryState(state) {
  if (!state.appUpdateTelemetry || typeof state.appUpdateTelemetry !== "object") {
    state.appUpdateTelemetry = {
      byVersion: {},
      deviceVersions: {},
      recentErrors: [],
    };
  }
  const t = state.appUpdateTelemetry;
  if (!t.byVersion || typeof t.byVersion !== "object") t.byVersion = {};
  if (!t.deviceVersions || typeof t.deviceVersions !== "object") t.deviceVersions = {};
  if (!Array.isArray(t.recentErrors)) t.recentErrors = [];
  return t;
}

function hashDeviceKey(rawDeviceId) {
  const clean = String(rawDeviceId || "").trim().slice(0, 160);
  if (!clean) return "";
  return crypto.createHash("sha256").update(clean).digest("hex").slice(0, 24);
}

export function recordAppUpdateTelemetryEvent(state, payload = {}, nowMs = Date.now()) {
  const eventType = String(payload.eventType || "").trim().toUpperCase();
  if (!APP_UPDATE_TELEMETRY_EVENTS.has(eventType)) {
    return { ok: false, status: 400, code: "INVALID_EVENT_TYPE", message: "نوع رویداد گزارش معتبر نیست." };
  }
  const telemetry = ensureUpdateCenterTelemetryState(state);
  const deviceHash = hashDeviceKey(payload.deviceId);
  if (!deviceHash) {
    return { ok: false, status: 400, code: "MISSING_DEVICE_ID", message: "شناسه دستگاه برای ثبت آمار واقعی الزامی است." };
  }
  const targetVersionCode = Math.max(0, Number.parseInt(String(payload.versionCode ?? 0), 10) || 0);
  const targetVersionName = String(payload.versionName || "").trim().slice(0, 64);
  const versionKey = targetVersionName || (targetVersionCode > 0 ? `code-${targetVersionCode}` : "unknown");
  const installedVersionName = String(payload.installedVersionName || "").trim().slice(0, 64);
  const installedVersionCode = Math.max(0, Number.parseInt(String(payload.installedVersionCode ?? 0), 10) || 0);

  if (installedVersionName || installedVersionCode > 0) {
    const label = installedVersionName || `کد ${installedVersionCode}`;
    telemetry.deviceVersions[deviceHash] = {
      versionLabel: label,
      versionCode: installedVersionCode,
      lastSeenAtMs: nowMs,
    };
  }

  // Keep memory bounded while keeping realistic device counts
  const deviceKeys = Object.keys(telemetry.deviceVersions);
  if (deviceKeys.length > 50000) {
    const oldest = deviceKeys
      .map((k) => [k, Number(telemetry.deviceVersions[k]?.lastSeenAtMs || 0)])
      .sort((a, b) => a[1] - b[1])
      .slice(0, deviceKeys.length - 50000);
    for (const [k] of oldest) delete telemetry.deviceVersions[k];
  }

  if (eventType !== "HEARTBEAT") {
    if (!telemetry.byVersion[versionKey]) {
      telemetry.byVersion[versionKey] = {
        versionCode: targetVersionCode,
        versionName: targetVersionName,
        notified: [],
        downloadStarted: [],
        downloadCompleted: [],
        checksumVerified: [],
        installSuccess: [],
        errors: [],
        lastEventAtMs: nowMs,
      };
    }
    const bucket = telemetry.byVersion[versionKey];
    const fieldMap = {
      NOTIFIED: "notified",
      DOWNLOAD_STARTED: "downloadStarted",
      DOWNLOAD_COMPLETED: "downloadCompleted",
      CHECKSUM_VERIFIED: "checksumVerified",
      INSTALL_SUCCESS: "installSuccess",
      ERROR: "errors",
      DOWNLOAD_FAILED: "errors",
      CHECKSUM_FAILED: "errors",
    };
    const field = fieldMap[eventType];
    if (field) {
      if (!Array.isArray(bucket[field])) bucket[field] = [];
      if (!bucket[field].includes(deviceHash) && bucket[field].length < 50000) {
        bucket[field].push(deviceHash);
      }
      bucket.lastEventAtMs = nowMs;
    }
    if (eventType === "ERROR" || eventType === "DOWNLOAD_FAILED" || eventType === "CHECKSUM_FAILED") {
      const errorMessage = String(payload.errorMessage || "").trim().slice(0, 220);
      telemetry.recentErrors.unshift({
        versionKey,
        versionName: targetVersionName,
        message: errorMessage || (eventType === "CHECKSUM_FAILED" ? "عدم تطابق امضای SHA-256 فایل دریافتی" : "خطای نامشخص هنگام دریافت یا نصب"),
        recordedAtMs: nowMs,
      });
      if (telemetry.recentErrors.length > 50) {
        telemetry.recentErrors.length = 50;
      }
    }
  }

  return { ok: true, status: 200, data: { recorded: true, eventType, versionKey } };
}

export function summarizeAppUpdateTelemetry(state, activeVersionName = "", activeVersionCode = 0) {
  const telemetry = ensureUpdateCenterTelemetryState(state);
  const versionKey = activeVersionName || (activeVersionCode > 0 ? `code-${activeVersionCode}` : "");
  const activeBucket = versionKey && telemetry.byVersion[versionKey] ? telemetry.byVersion[versionKey] : null;

  let totalNotified = 0;
  let totalDownloadStarted = 0;
  let totalDownloadCompleted = 0;
  let totalInstallSuccess = 0;
  let totalErrors = 0;

  for (const bucket of Object.values(telemetry.byVersion)) {
    totalNotified += Array.isArray(bucket?.notified) ? bucket.notified.length : 0;
    totalDownloadStarted += Array.isArray(bucket?.downloadStarted) ? bucket.downloadStarted.length : 0;
    totalDownloadCompleted += Array.isArray(bucket?.downloadCompleted) ? bucket.downloadCompleted.length : 0;
    totalInstallSuccess += Array.isArray(bucket?.installSuccess) ? bucket.installSuccess.length : 0;
    totalErrors += Array.isArray(bucket?.errors) ? bucket.errors.length : 0;
  }

  const versionCountMap = new Map();
  for (const entry of Object.values(telemetry.deviceVersions)) {
    const label = String(entry?.versionLabel || "").trim();
    if (!label) continue;
    versionCountMap.set(label, (versionCountMap.get(label) || 0) + 1);
  }
  const activeVersionBreakdown = Array.from(versionCountMap.entries())
    .map(([versionLabel, count]) => ({ versionLabel, count }))
    .sort((a, b) => b.count - a.count)
    .slice(0, 12);

  return {
    activeVersionKey: versionKey,
    notifiedCount: activeBucket ? (activeBucket.notified?.length || 0) : totalNotified,
    downloadStartedCount: activeBucket ? (activeBucket.downloadStarted?.length || 0) : totalDownloadStarted,
    downloadCompletedCount: activeBucket ? (activeBucket.downloadCompleted?.length || 0) : totalDownloadCompleted,
    installSuccessCount: activeBucket ? (activeBucket.installSuccess?.length || 0) : totalInstallSuccess,
    errorCount: activeBucket ? (activeBucket.errors?.length || 0) : totalErrors,
    totalRecordedDevices: Object.keys(telemetry.deviceVersions).length,
    totalNotifiedAllVersions: totalNotified,
    totalInstallSuccessAllVersions: totalInstallSuccess,
    activeVersionBreakdown,
    recentErrors: (telemetry.recentErrors || []).slice(0, 10),
  };
}

export function canAdminManageAppUpdates(admin, hasEffectivePermissionFn) {
  if (!admin || admin.mustChangePassword) return false;
  if (admin.role === "Owner" || admin.role === "Admin") return true;
  const perms = Array.isArray(admin.permissions) ? admin.permissions : [];
  if (typeof hasEffectivePermissionFn === "function") {
    return hasEffectivePermissionFn(perms, "APP_UPDATES") || hasEffectivePermissionFn(perms, "PAGES");
  }
  return perms.includes("ALL") || perms.includes("APP_UPDATES") || perms.includes("PAGES");
}

export function applyDueScheduledRelease(rawCfg, nowMs = Date.now()) {
  if (!rawCfg || typeof rawCfg !== "object") return { changed: false, config: rawCfg };
  const state = deriveLifecycleState(rawCfg);
  const scheduledAt = Number(rawCfg.scheduledAtEpochMs || 0);
  if (state === "SCHEDULED" && scheduledAt > 0 && nowMs >= scheduledAt) {
    const nextHistory = Array.isArray(rawCfg.releaseHistory) ? rawCfg.releaseHistory.slice(0, 30) : [];
    const nextCfg = {
      ...rawCfg,
      enabled: true,
      lifecycleState: "ACTIVE",
      startedAtEpochMs: nowMs,
      updatedAtEpochMs: nowMs,
      releaseHistory: nextHistory,
    };
    return { changed: true, config: nextCfg };
  }
  return { changed: false, config: rawCfg };
}
