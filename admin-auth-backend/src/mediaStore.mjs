import fs from "node:fs";
import path from "node:path";
import crypto from "node:crypto";

const ALLOWED_MIME_EXT = {
  "image/jpeg": ".jpg",
  "image/jpg": ".jpg",
  "image/png": ".png",
  "image/webp": ".webp",
  "image/gif": ".gif",
  "audio/mp4": ".m4a",
  "audio/m4a": ".m4a",
  "audio/x-m4a": ".m4a",
  "audio/aac": ".aac",
  "audio/mpeg": ".mp3",
  "audio/ogg": ".ogg",
  "audio/webm": ".webm",
  "audio/wav": ".wav",
  "audio/x-wav": ".wav",
  "video/mp4": ".mp4",
  "video/webm": ".webm",
  "video/quicktime": ".mov",
  "video/3gpp": ".3gp",
  "video/x-matroska": ".mkv",
  "application/pdf": ".pdf",
  "application/msword": ".doc",
  "application/vnd.openxmlformats-officedocument.wordprocessingml.document": ".docx",
  "application/vnd.ms-excel": ".xls",
  "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet": ".xlsx",
  "application/vnd.ms-powerpoint": ".ppt",
  "application/vnd.openxmlformats-officedocument.presentationml.presentation": ".pptx",
  "application/rtf": ".rtf",
  "text/rtf": ".rtf",
  "text/csv": ".csv",
  "application/csv": ".csv",
  "text/plain": ".txt",
};

const EXT_TO_CANONICAL_MIME = {
  ".jpg": "image/jpeg",
  ".jpeg": "image/jpeg",
  ".png": "image/png",
  ".webp": "image/webp",
  ".gif": "image/gif",
  ".m4a": "audio/mp4",
  ".aac": "audio/aac",
  ".mp3": "audio/mpeg",
  ".ogg": "audio/ogg",
  ".wav": "audio/wav",
  ".mp4": "video/mp4",
  ".mov": "video/quicktime",
  ".3gp": "video/3gpp",
  ".mkv": "video/x-matroska",
  ".webm": "video/webm",
  ".pdf": "application/pdf",
  ".doc": "application/msword",
  ".docx": "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
  ".xls": "application/vnd.ms-excel",
  ".xlsx": "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
  ".ppt": "application/vnd.ms-powerpoint",
  ".pptx": "application/vnd.openxmlformats-officedocument.presentationml.presentation",
  ".rtf": "application/rtf",
  ".csv": "text/csv",
  ".txt": "text/plain",
};

export function getMaxBytesByCategory(overrides = {}) {
  const toPositiveInt = (val, fallback) => {
    const n = Number(val);
    return Number.isFinite(n) && n >= 1024 ? Math.floor(n) : fallback;
  };
  return {
    image: toPositiveInt(overrides.image ?? process.env.MOK_MAX_IMAGE_BYTES, 10 * 1024 * 1024),
    audio: toPositiveInt(overrides.audio ?? process.env.MOK_MAX_AUDIO_BYTES, 15 * 1024 * 1024),
    video: toPositiveInt(overrides.video ?? process.env.MOK_MAX_VIDEO_BYTES, 50 * 1024 * 1024),
    application: toPositiveInt(overrides.application ?? process.env.MOK_MAX_DOC_BYTES, 25 * 1024 * 1024),
    text: toPositiveInt(overrides.text ?? process.env.MOK_MAX_TEXT_BYTES, 5 * 1024 * 1024),
  };
}

export function normalizeDeclaredMime(mimeType, fileName = "") {
  const clean = String(mimeType || "").trim().toLowerCase().split(";")[0];
  if (clean && clean !== "application/octet-stream" && clean !== "binary/octet-stream") {
    return clean;
  }
  const ext = path.extname(String(fileName || "").trim()).toLowerCase();
  return EXT_TO_CANONICAL_MIME[ext] || clean;
}

export function computeBufferSha256(buffer) {
  return crypto.createHash("sha256").update(buffer).digest("hex");
}

/**
 * Parses an HTTP RFC 9110 Range header (bytes=start-end, bytes=start-, bytes=-suffix).
 * Returns { ok: true, start, end } or { ok: false }.
 */
export function parseByteRangeHeader(rangeHeader, totalBytes) {
  const total = Number(totalBytes);
  if (!Number.isFinite(total) || total <= 0) return { ok: false };
  const raw = String(rangeHeader || "").trim();
  const match = /^bytes=(\d*)-(\d*)$/i.exec(raw);
  if (!match) return { ok: false };
  const [, startStr, endStr] = match;
  if (!startStr && !endStr) return { ok: false };

  let start;
  let end;
  if (!startStr && endStr) {
    // Suffix byte-range-spec: last N bytes of the representation
    const suffixLength = Number.parseInt(endStr, 10);
    if (!Number.isFinite(suffixLength) || suffixLength <= 0) return { ok: false };
    start = Math.max(0, total - suffixLength);
    end = total - 1;
  } else {
    start = Number.parseInt(startStr, 10);
    end = endStr ? Math.min(Number.parseInt(endStr, 10), total - 1) : total - 1;
  }

  if (!Number.isFinite(start) || !Number.isFinite(end) || start < 0 || start > end || start >= total) {
    return { ok: false };
  }
  return { ok: true, start, end };
}

function writeFileAtomicSync(targetPath, data, mode = 0o600) {
  fs.mkdirSync(path.dirname(targetPath), { recursive: true });
  const tmpPath = `${targetPath}.tmp.${process.pid}.${crypto.randomBytes(4).toString("hex")}`;
  try {
    fs.writeFileSync(tmpPath, data, { mode });
    fs.renameSync(tmpPath, targetPath);
  } catch (err) {
    try {
      if (fs.existsSync(tmpPath)) fs.unlinkSync(tmpPath);
    } catch {
      // ignore cleanup error
    }
    throw err;
  }
}

function startsWithAscii(buffer, offset, text) {
  if (buffer.length < offset + text.length) return false;
  return buffer.subarray(offset, offset + text.length).toString("ascii") === text;
}

function isSafePlainText(buffer) {
  if (!buffer.length) return false;
  if (buffer.includes(0x00)) return false;
  const sample = buffer.subarray(0, Math.min(buffer.length, 512)).toString("utf8").trimStart().toLowerCase();
  if (
    sample.startsWith("<html") ||
    sample.startsWith("<!doctype") ||
    sample.startsWith("<script") ||
    sample.startsWith("<svg") ||
    sample.startsWith("<?xml") ||
    sample.startsWith("#!/")
  ) {
    return false;
  }
  return true;
}

export function detectBinaryMime(buffer) {
  if (!Buffer.isBuffer(buffer) || buffer.length === 0) return null;

  // Reject executable formats immediately
  if (buffer.length >= 2 && buffer[0] === 0x4d && buffer[1] === 0x5a) return null; // PE/MZ
  if (buffer.length >= 4 && buffer[0] === 0x7f && startsWithAscii(buffer, 1, "ELF")) return null;
  if (buffer.length >= 4 && buffer[0] === 0xca && buffer[1] === 0xfe && buffer[2] === 0xba && buffer[3] === 0xbe) return null; // Mach-O

  // Images
  if (buffer.length >= 3 && buffer[0] === 0xff && buffer[1] === 0xd8 && buffer[2] === 0xff) {
    return "image/jpeg";
  }
  if (
    buffer.length >= 8 &&
    buffer[0] === 0x89 &&
    buffer[1] === 0x50 &&
    buffer[2] === 0x4e &&
    buffer[3] === 0x47 &&
    buffer[4] === 0x0d &&
    buffer[5] === 0x0a &&
    buffer[6] === 0x1a &&
    buffer[7] === 0x0a
  ) {
    return "image/png";
  }
  if (startsWithAscii(buffer, 0, "GIF87a") || startsWithAscii(buffer, 0, "GIF89a")) {
    return "image/gif";
  }
  if (startsWithAscii(buffer, 0, "RIFF") && startsWithAscii(buffer, 8, "WEBP")) {
    return "image/webp";
  }

  // Audio / Video containers
  if (startsWithAscii(buffer, 0, "RIFF") && startsWithAscii(buffer, 8, "WAVE")) {
    return "audio/wav";
  }
  if (startsWithAscii(buffer, 0, "OggS")) {
    return "audio/ogg";
  }
  if (startsWithAscii(buffer, 0, "ID3") || (buffer.length >= 2 && buffer[0] === 0xff && (buffer[1] & 0xe0) === 0xe0)) {
    if (buffer.length >= 2 && buffer[0] === 0xff && (buffer[1] & 0xf6) === 0xf0) {
      return "audio/aac";
    }
    return "audio/mpeg";
  }
  if (buffer.length >= 4 && buffer[0] === 0x1a && buffer[1] === 0x45 && buffer[2] === 0xdf && buffer[3] === 0xa3) {
    return "video/webm";
  }
  if (startsWithAscii(buffer, 4, "ftyp")) {
    return "video/mp4";
  }

  // Documents
  if (startsWithAscii(buffer, 0, "%PDF-")) {
    return "application/pdf";
  }
  if (startsWithAscii(buffer, 0, "{\\rtf")) {
    return "application/rtf";
  }
  if (buffer.length >= 4 && buffer[0] === 0x50 && buffer[1] === 0x4b && buffer[2] === 0x03 && buffer[3] === 0x04) {
    return "application/zip";
  }
  if (
    buffer.length >= 8 &&
    buffer[0] === 0xd0 &&
    buffer[1] === 0xcf &&
    buffer[2] === 0x11 &&
    buffer[3] === 0xe0 &&
    buffer[4] === 0xa1 &&
    buffer[5] === 0xb1 &&
    buffer[6] === 0x1a &&
    buffer[7] === 0xe1
  ) {
    return "application/msword";
  }

  return isSafePlainText(buffer) ? "text/plain" : null;
}

function isMimeCompatible(declaredMime, detectedMime) {
  if (!detectedMime) return false;
  if (declaredMime === detectedMime) return true;
  if (declaredMime === "image/jpg" && detectedMime === "image/jpeg") return true;
  if (
    (declaredMime === "audio/mp4" ||
      declaredMime === "audio/m4a" ||
      declaredMime === "audio/x-m4a" ||
      declaredMime === "audio/aac" ||
      declaredMime === "video/mp4" ||
      declaredMime === "video/quicktime" ||
      declaredMime === "video/3gpp") &&
    detectedMime === "video/mp4"
  ) {
    return true;
  }
  if (declaredMime === "audio/x-wav" && detectedMime === "audio/wav") return true;
  if (
    (declaredMime === "audio/webm" || declaredMime === "video/webm" || declaredMime === "video/x-matroska") &&
    detectedMime === "video/webm"
  ) {
    return true;
  }
  if (
    (declaredMime === "application/vnd.openxmlformats-officedocument.wordprocessingml.document" ||
      declaredMime === "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet" ||
      declaredMime === "application/vnd.openxmlformats-officedocument.presentationml.presentation") &&
    detectedMime === "application/zip"
  ) {
    return true;
  }
  if (
    (declaredMime === "application/vnd.ms-excel" || declaredMime === "application/vnd.ms-powerpoint") &&
    detectedMime === "application/msword"
  ) {
    return true;
  }
  if ((declaredMime === "text/csv" || declaredMime === "application/csv") && detectedMime === "text/plain") {
    return true;
  }
  if ((declaredMime === "text/rtf" || declaredMime === "application/rtf") && detectedMime === "application/rtf") {
    return true;
  }
  if (declaredMime === "audio/aac" && detectedMime === "audio/mpeg") return true;
  return false;
}

export function extractMediaIdFromUrl(rawUrl) {
  const s = String(rawUrl || "").trim();
  const match = s.match(/\/api\/portal\/media\/([^/?#]+)/);
  if (!match) return "";
  try {
    return path.basename(decodeURIComponent(match[1]));
  } catch {
    return "";
  }
}

export function sanitizeOriginalFileName(rawName, fallback = "upload.bin") {
  const clean = path
    .basename(String(rawName || "").trim())
    .replace(/[\r\n\t\x00-\x1f]/g, "")
    .replace(/[\\/:*?"<>|]/g, "_")
    .slice(0, 160);
  return clean || fallback;
}

export function createPortalMediaStore(baseDir = "./data/media", options = {}) {
  const configuredDir =
    baseDir ||
    process.env.PORTAL_MEDIA_DIR ||
    (process.env.MOK_STORAGE_DIR ? path.join(process.env.MOK_STORAGE_DIR, "media") : "./data/media");
  const rootDir = path.resolve(configuredDir);
  const chunksDir = path.join(rootDir, ".uploads");
  const trashDir = path.join(rootDir, ".trash");
  const secretFilePath = path.join(rootDir, ".signing-secret");
  const defaultRetentionDays = Math.max(
    1,
    Number(options.retentionDays || process.env.MOK_MEDIA_RETENTION_DAYS || 30) || 30
  );

  fs.mkdirSync(rootDir, { recursive: true });
  fs.mkdirSync(chunksDir, { recursive: true });
  fs.mkdirSync(trashDir, { recursive: true });

  function getSigningSecret() {
    const envSecret =
      process.env.MEDIA_SIGNING_SECRET ||
      process.env.ADMIN_JWT_SECRET ||
      process.env.ADMIN_TOKEN_SECRET ||
      process.env.BTMO_PORTAL_SIGNING_SECRET;
    if (envSecret && String(envSecret).trim().length >= 16) {
      return String(envSecret).trim();
    }
    try {
      if (fs.existsSync(secretFilePath)) {
        const stored = fs.readFileSync(secretFilePath, "utf8").trim();
        if (stored.length >= 32) return stored;
      }
      const generated = crypto.randomBytes(32).toString("hex");
      writeFileAtomicSync(secretFilePath, generated, 0o600);
      return generated;
    } catch {
      return crypto.createHash("sha256").update(rootDir).digest("hex");
    }
  }

  function isValidMediaId(cleanId) {
    return Boolean(cleanId && /^[a-zA-Z0-9._-]{6,140}$/.test(cleanId) && !cleanId.startsWith("."));
  }

  function sanitizeFolderHierarchy(rawFolder) {
    const parts = String(rawFolder || "cms-media")
      .replace(/\\/g, "/")
      .split("/")
      .map((s) => s.trim().toLowerCase().replace(/[^a-z0-9_-]/g, "-").replace(/-+/g, "-").replace(/^-+|-+$/g, ""))
      .filter((s) => s && s !== "." && s !== "..")
      .slice(0, 5);
    return parts.length ? parts.join("/") : "cms-media";
  }

  function resolveHierarchicalPath(cleanId, folderHierarchy, inTrash = false) {
    const base = inTrash ? trashDir : rootDir;
    if (inTrash) return path.resolve(base, cleanId);
    const safeRel = sanitizeFolderHierarchy(folderHierarchy);
    if (!safeRel || !safeRel.includes("/")) return path.resolve(base, cleanId);
    const candidate = path.resolve(base, "catalog", ...safeRel.split("/"), cleanId);
    return candidate.startsWith(base + path.sep) ? candidate : path.resolve(base, cleanId);
  }

  function findStoredFileRecursive(dir, targetName, maxDepth = 5) {
    if (maxDepth < 0 || !fs.existsSync(dir)) return null;
    let entries;
    try {
      entries = fs.readdirSync(dir, { withFileTypes: true });
    } catch {
      return null;
    }
    for (const ent of entries) {
      const full = path.join(dir, ent.name);
      if (ent.isFile() && ent.name === targetName) return full;
      if (ent.isDirectory() && ent.name !== "trash" && ent.name !== "uploads") {
        const found = findStoredFileRecursive(full, targetName, maxDepth - 1);
        if (found) return found;
      }
    }
    return null;
  }

  function metaPathForId(cleanId, inTrash = false) {
    const dir = inTrash ? trashDir : rootDir;
    const flat = path.resolve(dir, `${cleanId}.meta.json`);
    if (inTrash || fs.existsSync(flat)) return flat;
    const catalogDir = path.join(rootDir, "catalog");
    const nested = findStoredFileRecursive(catalogDir, `${cleanId}.meta.json`);
    return nested || flat;
  }

  function dataPathForId(cleanId, inTrash = false) {
    const dir = inTrash ? trashDir : rootDir;
    const flat = path.resolve(dir, cleanId);
    if (inTrash || fs.existsSync(flat)) return flat;
    const catalogDir = path.join(rootDir, "catalog");
    const nested = findStoredFileRecursive(catalogDir, cleanId);
    return nested || flat;
  }

  function readMetaById(cleanId, inTrash = false) {
    if (!isValidMediaId(cleanId)) return null;
    const dir = inTrash ? trashDir : rootDir;
    const mp = metaPathForId(cleanId, inTrash);
    if (!mp.startsWith(dir + path.sep) || !fs.existsSync(mp)) return null;
    try {
      return JSON.parse(fs.readFileSync(mp, "utf8"));
    } catch {
      return null;
    }
  }

  function writeMetaById(cleanId, meta, inTrash = false) {
    if (!isValidMediaId(cleanId)) return;
    const dir = inTrash ? trashDir : rootDir;
    const mp = metaPathForId(cleanId, inTrash);
    if (!mp.startsWith(dir + path.sep)) return;
    writeFileAtomicSync(mp, JSON.stringify(meta, null, 2), 0o600);
  }

  function signMediaQuery(mediaId, ttlMs = 3600 * 1000, actorScope = "") {
    const cleanId = path.basename(String(mediaId || "").trim());
    if (!isValidMediaId(cleanId)) return "";
    const exp = Date.now() + Math.max(30_000, Number(ttlMs) || 3600_000);
    const cleanActor = String(actorScope || "").trim().slice(0, 128);
    const signingInput = cleanActor ? `${cleanId}:${exp}:${cleanActor}` : `${cleanId}:${exp}`;
    const sig = crypto
      .createHmac("sha256", getSigningSecret())
      .update(signingInput)
      .digest("hex");
    const actorPart = cleanActor ? `&actor=${encodeURIComponent(cleanActor)}` : "";
    return `/api/portal/media/${encodeURIComponent(cleanId)}?access=${sig}&exp=${exp}${actorPart}`;
  }

  function verifyMediaQuery(mediaId, accessSig, expParam, actorScope = "") {
    const cleanId = path.basename(String(mediaId || "").trim());
    const sig = String(accessSig || "").trim();
    const exp = Number(expParam);
    const cleanActor = String(actorScope || "").trim().slice(0, 128);
    if (!isValidMediaId(cleanId) || !sig || !Number.isFinite(exp) || exp < Date.now()) return false;
    const signingInput = cleanActor ? `${cleanId}:${exp}:${cleanActor}` : `${cleanId}:${exp}`;
    const expected = crypto
      .createHmac("sha256", getSigningSecret())
      .update(signingInput)
      .digest("hex");
    if (sig.length !== expected.length) return false;
    try {
      return crypto.timingSafeEqual(Buffer.from(sig), Buffer.from(expected));
    } catch {
      return false;
    }
  }

  function validateUploadDescriptor({ fileName, mimeType, sizeBytes = 0, maxOverrides = {} }) {
    const cleanMime = normalizeDeclaredMime(mimeType, fileName);
    const ext = ALLOWED_MIME_EXT[cleanMime];
    if (!ext) {
      return {
        ok: false,
        status: 400,
        code: "UNSUPPORTED_MEDIA_TYPE",
        message: "فرمت فایل مجاز نیست (تصویر، صوت، ویدئو، PDF، Word، Excel و فایل متنی استاندارد پشتیبانی می‌شود).",
      };
    }
    const maxMap = getMaxBytesByCategory(maxOverrides);
    const category = cleanMime.split("/")[0];
    const maxBytes = maxMap[category] || 15 * 1024 * 1024;
    if (Number(sizeBytes) > maxBytes) {
      return {
        ok: false,
        status: 413,
        code: "FILE_TOO_LARGE",
        message: `حجم فایل بیش از حد مجاز (${Math.round(maxBytes / (1024 * 1024))} مگابایت) است.`,
      };
    }
    return { ok: true, cleanMime, ext, category, maxBytes };
  }

  function findActiveByIdempotencyKey({ idempotencyKey, ownerUserId = "", scopeId = "" }) {
    const cleanKey = String(idempotencyKey || "").trim();
    if (!cleanKey) return null;
    let files;
    try {
      files = fs.readdirSync(rootDir);
    } catch {
      return null;
    }
    for (const entry of files) {
      if (!entry.endsWith(".meta.json")) continue;
      const cleanId = entry.slice(0, -".meta.json".length);
      const meta = readMetaById(cleanId);
      if (!meta) continue;
      if (
        meta.idempotencyKey === cleanKey &&
        (!ownerUserId || meta.ownerUserId === ownerUserId) &&
        (!scopeId || meta.scopeId === scopeId)
      ) {
        const blobPath = dataPathForId(cleanId);
        if (fs.existsSync(blobPath)) {
          return { id: cleanId, meta };
        }
      }
    }
    return null;
  }

  function formatPublicMediaData(meta) {
    return {
      id: meta.id,
      url: `/api/portal/media/${encodeURIComponent(meta.id)}`,
      signedUrl: signMediaQuery(meta.id),
      mimeType: meta.mimeType,
      sizeBytes: meta.sizeBytes,
      sha256: meta.sha256 || "",
      originalName: meta.originalName,
      uploadedAt: meta.uploadedAt,
      uploadStatus: meta.uploadStatus || "COMPLETED",
      visibility: meta.visibility,
      scopeId: meta.scopeId || "",
      storageKey: meta.storageKey || meta.id,
      deduplicated: Boolean(meta.deduplicated),
    };
  }

  function saveBufferMedia({
    fileName = "upload.bin",
    mimeType = "",
    buffer,
    folder = "cms-media",
    visibility = "public",
    scopeId = "",
    ownerUserId = "",
    expectedSha256 = "",
    idempotencyKey = "",
    messageId = "",
    roomId = "",
    ticketId = "",
  }) {
    const descriptor = validateUploadDescriptor({
      fileName,
      mimeType,
      sizeBytes: Buffer.isBuffer(buffer) ? buffer.length : 0,
    });
    if (!descriptor.ok) return descriptor;

    if (!Buffer.isBuffer(buffer) || !buffer.length) {
      return { ok: false, status: 400, code: "EMPTY_MEDIA", message: "محتوای فایل خالی است." };
    }
    if (buffer.length > descriptor.maxBytes) {
      return {
        ok: false,
        status: 413,
        code: "FILE_TOO_LARGE",
        message: `حجم فایل بیش از حد مجاز (${Math.round(descriptor.maxBytes / (1024 * 1024))} مگابایت) است.`,
      };
    }

    const cleanIdempotency = String(idempotencyKey || "").trim().slice(0, 128);
    if (cleanIdempotency) {
      const existing = findActiveByIdempotencyKey({
        idempotencyKey: cleanIdempotency,
        ownerUserId: String(ownerUserId || ""),
        scopeId: String(scopeId || ""),
      });
      if (existing) {
        return {
          ok: true,
          status: 200,
          data: formatPublicMediaData({ ...existing.meta, deduplicated: true }),
        };
      }
    }

    const actualSha256 = computeBufferSha256(buffer);
    const cleanExpectedSha = String(expectedSha256 || "").trim().toLowerCase();
    if (cleanExpectedSha && cleanExpectedSha !== actualSha256) {
      return {
        ok: false,
        status: 422,
        code: "CHECKSUM_MISMATCH",
        message: "یکپارچگی فایل تأیید نشد (عدم تطابق امضای SHA-256). لطفاً دوباره بارگذاری کنید.",
      };
    }

    const detectedMime = detectBinaryMime(buffer);
    if (!isMimeCompatible(descriptor.cleanMime, detectedMime)) {
      return {
        ok: false,
        status: 400,
        code: "INVALID_FILE_SIGNATURE",
        message: "امضای باینری فایل با نوع اعلام‌شده مطابقت ندارد و از نظر امنیتی رد شد.",
      };
    }

    const folderHierarchy = sanitizeFolderHierarchy(folder);
    const leafFolder = folderHierarchy.split("/").pop().replace(/[^a-zA-Z0-9_-]/g, "_").slice(0, 36) || "cms-media";
    const id = `${leafFolder}_${Date.now()}_${crypto.randomBytes(8).toString("hex")}${descriptor.ext}`;
    const targetPath = resolveHierarchicalPath(id, folderHierarchy, false);
    if (!targetPath.startsWith(rootDir + path.sep)) {
      return { ok: false, status: 400, code: "INVALID_PATH", message: "مسیر فایل نامعتبر است." };
    }
    writeFileAtomicSync(targetPath, buffer, 0o600);

    const nowIso = new Date().toISOString();
    const relStorageKey = path.relative(rootDir, targetPath).replace(/\\/g, "/");
    const meta = {
      id,
      storageKey: relStorageKey,
      mimeType: descriptor.cleanMime,
      fileCategory: descriptor.category,
      sizeBytes: buffer.length,
      sha256: actualSha256,
      originalName: sanitizeOriginalFileName(fileName, id),
      folder: folderHierarchy,
      visibility: String(visibility || "public"),
      scopeId: String(scopeId || ""),
      roomId: String(roomId || ""),
      ticketId: String(ticketId || ""),
      messageId: String(messageId || ""),
      ownerUserId: String(ownerUserId || ""),
      idempotencyKey: cleanIdempotency,
      uploadStatus: "COMPLETED",
      uploadedAt: nowIso,
      updatedAt: nowIso,
    };
    const metaTarget = `${targetPath}.meta.json`;
    writeFileAtomicSync(metaTarget, JSON.stringify(meta, null, 2), 0o600);

    return {
      ok: true,
      status: 201,
      data: formatPublicMediaData(meta),
    };
  }

  function saveBase64Media({
    fileName = "upload.bin",
    mimeType = "",
    base64Data = "",
    folder = "cms-media",
    visibility = "public",
    scopeId = "",
    ownerUserId = "",
    expectedSha256 = "",
    idempotencyKey = "",
    messageId = "",
    roomId = "",
    ticketId = "",
  }) {
    const rawB64 = String(base64Data || "").trim().replace(/^data:[^;]+;base64,/, "");
    if (!rawB64) {
      return { ok: false, status: 400, code: "EMPTY_MEDIA", message: "محتوای فایل خالی است." };
    }
    const buffer = Buffer.from(rawB64, "base64");
    return saveBufferMedia({
      fileName,
      mimeType,
      buffer,
      folder,
      visibility,
      scopeId,
      ownerUserId,
      expectedSha256,
      idempotencyKey,
      messageId,
      roomId,
      ticketId,
    });
  }

  // --- Chunked / Resumable Upload Sessions ---
  function sessionMetaPath(uploadId) {
    return path.resolve(chunksDir, `${uploadId}.json`);
  }

  function sessionPartPath(uploadId) {
    return path.resolve(chunksDir, `${uploadId}.part`);
  }

  function readUploadSession(uploadId) {
    const cleanId = path.basename(String(uploadId || "").trim());
    if (!/^[a-zA-Z0-9_-]{8,80}$/.test(cleanId)) return null;
    const mp = sessionMetaPath(cleanId);
    if (!mp.startsWith(chunksDir + path.sep) || !fs.existsSync(mp)) return null;
    try {
      return JSON.parse(fs.readFileSync(mp, "utf8"));
    } catch {
      return null;
    }
  }

  function initUploadSession({
    fileName = "upload.bin",
    mimeType = "",
    totalBytes = 0,
    expectedSha256 = "",
    folder = "chat",
    visibility = "public",
    scopeId = "",
    ownerUserId = "",
    idempotencyKey = "",
    roomId = "",
    ticketId = "",
  }) {
    const cleanTotal = Number(totalBytes);
    if (!Number.isFinite(cleanTotal) || cleanTotal <= 0) {
      return { ok: false, status: 400, code: "INVALID_SIZE", message: "اندازه فایل برای بارگذاری معتبر نیست." };
    }
    const descriptor = validateUploadDescriptor({
      fileName,
      mimeType,
      sizeBytes: cleanTotal,
    });
    if (!descriptor.ok) return descriptor;

    const cleanIdempotency = String(idempotencyKey || "").trim().slice(0, 128);
    if (cleanIdempotency) {
      const existing = findActiveByIdempotencyKey({
        idempotencyKey: cleanIdempotency,
        ownerUserId: String(ownerUserId || ""),
        scopeId: String(scopeId || ""),
      });
      if (existing) {
        return {
          ok: true,
          status: 200,
          data: {
            uploadId: `dedup_${existing.id}`,
            status: "COMPLETED",
            deduplicated: true,
            receivedBytes: existing.meta.sizeBytes,
            totalBytes: existing.meta.sizeBytes,
            chunkSizeBytes: 512 * 1024,
            media: formatPublicMediaData({ ...existing.meta, deduplicated: true }),
          },
        };
      }
    }

    const uploadId = `up_${Date.now()}_${crypto.randomBytes(8).toString("hex")}`;
    const nowIso = new Date().toISOString();
    const session = {
      uploadId,
      fileName: sanitizeOriginalFileName(fileName, "upload.bin"),
      mimeType: descriptor.cleanMime,
      ext: descriptor.ext,
      totalBytes: cleanTotal,
      maxBytes: descriptor.maxBytes,
      receivedBytes: 0,
      expectedSha256: String(expectedSha256 || "").trim().toLowerCase(),
      folder: sanitizeFolderHierarchy(folder || "chat"),
      visibility: String(visibility || "public"),
      scopeId: String(scopeId || ""),
      roomId: String(roomId || ""),
      ticketId: String(ticketId || ""),
      ownerUserId: String(ownerUserId || ""),
      idempotencyKey: cleanIdempotency,
      status: "UPLOADING",
      createdAt: nowIso,
      updatedAt: nowIso,
    };
    writeFileAtomicSync(sessionPartPath(uploadId), Buffer.alloc(0), 0o600);
    writeFileAtomicSync(sessionMetaPath(uploadId), JSON.stringify(session, null, 2), 0o600);

    return {
      ok: true,
      status: 201,
      data: {
        uploadId,
        status: "UPLOADING",
        deduplicated: false,
        receivedBytes: 0,
        totalBytes: cleanTotal,
        chunkSizeBytes: 512 * 1024,
      },
    };
  }

  function appendUploadChunk({ uploadId, offset = null, chunkBuffer, ownerUserId = "" }) {
    const session = readUploadSession(uploadId);
    if (!session) {
      return { ok: false, status: 404, code: "UPLOAD_SESSION_NOT_FOUND", message: "نشست بارگذاری یافت نشد یا منقضی شده است." };
    }
    if (session.ownerUserId && ownerUserId && session.ownerUserId !== ownerUserId) {
      return { ok: false, status: 403, code: "FORBIDDEN", message: "شما مجاز به ادامه این بارگذاری نیستید." };
    }
    if (!Buffer.isBuffer(chunkBuffer) || chunkBuffer.length === 0) {
      return { ok: false, status: 400, code: "EMPTY_CHUNK", message: "قطعه داده ارسالی خالی است." };
    }
    const targetOffset = offset === null || offset === undefined || offset === "" ? session.receivedBytes : Number(offset);
    if (!Number.isFinite(targetOffset) || targetOffset < 0) {
      return { ok: false, status: 400, code: "INVALID_CHUNK_OFFSET", message: "موقعیت قطعه فایل نامعتبر است." };
    }

    const partPath = sessionPartPath(session.uploadId);
    const currentPartSize = fs.existsSync(partPath) ? fs.statSync(partPath).size : 0;

    // Idempotent retry if chunk at already-written range matches
    if (targetOffset + chunkBuffer.length <= currentPartSize) {
      return {
        ok: true,
        status: 200,
        data: {
          uploadId: session.uploadId,
          receivedBytes: currentPartSize,
          totalBytes: session.totalBytes,
          progress: Math.min(1, currentPartSize / Math.max(1, session.totalBytes)),
          status: "UPLOADING",
          deduplicatedChunk: true,
        },
      };
    }

    if (targetOffset !== currentPartSize) {
      return {
        ok: false,
        status: 409,
        code: "CHUNK_OFFSET_MISMATCH",
        message: `عدم تطابق بایت دریافت‌شده (${currentPartSize} به جای ${targetOffset}).`,
      };
    }
    if (currentPartSize + chunkBuffer.length > session.maxBytes || currentPartSize + chunkBuffer.length > session.totalBytes) {
      return {
        ok: false,
        status: 413,
        code: "FILE_TOO_LARGE",
        message: "حجم قطعات ارسالی از حجم مجاز یا اعلام‌شده بیشتر است.",
      };
    }

    fs.appendFileSync(partPath, chunkBuffer);
    const nextSize = currentPartSize + chunkBuffer.length;
    session.receivedBytes = nextSize;
    session.updatedAt = new Date().toISOString();
    writeFileAtomicSync(sessionMetaPath(session.uploadId), JSON.stringify(session, null, 2), 0o600);

    return {
      ok: true,
      status: 200,
      data: {
        uploadId: session.uploadId,
        receivedBytes: nextSize,
        totalBytes: session.totalBytes,
        progress: Math.min(1, nextSize / Math.max(1, session.totalBytes)),
        status: "UPLOADING",
      },
    };
  }

  function getUploadSessionStatus({ uploadId, ownerUserId = "" }) {
    const session = readUploadSession(uploadId);
    if (!session) {
      return { ok: false, status: 404, code: "UPLOAD_SESSION_NOT_FOUND", message: "نشست بارگذاری یافت نشد." };
    }
    if (session.ownerUserId && ownerUserId && session.ownerUserId !== ownerUserId) {
      return { ok: false, status: 403, code: "FORBIDDEN", message: "دسترسی به این نشست بارگذاری مجاز نیست." };
    }
    const partPath = sessionPartPath(session.uploadId);
    const currentPartSize = fs.existsSync(partPath) ? fs.statSync(partPath).size : 0;
    return {
      ok: true,
      status: 200,
      data: {
        uploadId: session.uploadId,
        fileName: session.fileName,
        mimeType: session.mimeType,
        receivedBytes: currentPartSize,
        totalBytes: session.totalBytes,
        status: session.status,
        visibility: session.visibility || "public",
        scopeId: session.scopeId || "",
      },
    };
  }

  function finalizeUploadSession({ uploadId, expectedSha256 = "", ownerUserId = "" }) {
    const session = readUploadSession(uploadId);
    if (!session) {
      return { ok: false, status: 404, code: "UPLOAD_SESSION_NOT_FOUND", message: "نشست بارگذاری یافت نشد." };
    }
    if (session.ownerUserId && ownerUserId && session.ownerUserId !== ownerUserId) {
      return { ok: false, status: 403, code: "FORBIDDEN", message: "شما مجاز به نهایی‌سازی این بارگذاری نیستید." };
    }
    const partPath = sessionPartPath(session.uploadId);
    if (!fs.existsSync(partPath)) {
      return { ok: false, status: 404, code: "UPLOAD_PART_MISSING", message: "فایل موقت قطعات بارگذاری یافت نشد." };
    }
    const buffer = fs.readFileSync(partPath);
    if (buffer.length !== session.totalBytes) {
      return {
        ok: false,
        status: 409,
        code: "INCOMPLETE_UPLOAD",
        message: `بارگذاری هنوز کامل نشده است (${buffer.length} از ${session.totalBytes} بایت).`,
      };
    }

    const saved = saveBufferMedia({
      fileName: session.fileName,
      mimeType: session.mimeType,
      buffer,
      folder: session.folder,
      visibility: session.visibility,
      scopeId: session.scopeId,
      ownerUserId: session.ownerUserId,
      expectedSha256: expectedSha256 || session.expectedSha256,
      idempotencyKey: session.idempotencyKey,
      roomId: session.roomId,
      ticketId: session.ticketId,
    });
    if (!saved.ok) return saved;

    try { fs.unlinkSync(partPath); } catch {}
    try { fs.unlinkSync(sessionMetaPath(session.uploadId)); } catch {}
    return saved;
  }

  function abortUploadSession({ uploadId, ownerUserId = "" }) {
    const session = readUploadSession(uploadId);
    if (!session) {
      return { ok: false, status: 404, code: "UPLOAD_SESSION_NOT_FOUND", message: "نشست بارگذاری یافت نشد." };
    }
    if (session.ownerUserId && ownerUserId && session.ownerUserId !== ownerUserId) {
      return { ok: false, status: 403, code: "FORBIDDEN", message: "شما مجاز به لغو این بارگذاری نیستید." };
    }
    try { fs.unlinkSync(sessionPartPath(session.uploadId)); } catch {}
    try { fs.unlinkSync(sessionMetaPath(session.uploadId)); } catch {}
    return { ok: true, status: 200, data: { uploadId: session.uploadId, aborted: true } };
  }

  function updateMediaMeta(rawUrlOrId, patch = {}) {
    const idFromUrl = extractMediaIdFromUrl(rawUrlOrId) || path.basename(String(rawUrlOrId || "").trim());
    if (!isValidMediaId(idFromUrl)) return null;
    const existing = readMetaById(idFromUrl) || { id: idFromUrl };
    const updated = {
      ...existing,
      ...patch,
      id: idFromUrl,
      updatedAt: new Date().toISOString(),
    };
    writeMetaById(idFromUrl, updated);
    return updated;
  }

  function getMediaStreamInfo(rawId) {
    const cleanId = path.basename(String(rawId || "").trim());
    if (!isValidMediaId(cleanId)) return null;
    const targetPath = dataPathForId(cleanId);
    if (!targetPath.startsWith(rootDir + path.sep) || !fs.existsSync(targetPath)) {
      return null;
    }
    const stat = fs.statSync(targetPath);
    if (!stat.isFile()) return null;
    const meta = readMetaById(cleanId);
    const ext = path.extname(cleanId).toLowerCase();
    const mimeEntry = Object.entries(ALLOWED_MIME_EXT).find(([, e]) => e === ext);
    const mimeType = meta?.mimeType || (mimeEntry ? mimeEntry[0] : "application/octet-stream");
    return {
      filePath: targetPath,
      sizeBytes: stat.size,
      mtimeMs: stat.mtimeMs,
      mimeType,
      id: cleanId,
      sha256: meta?.sha256 || "",
      meta: meta
        ? { ...meta }
        : { id: cleanId, visibility: "public", scopeId: "", ownerUserId: "" },
    };
  }

  function readMediaById(rawId) {
    const cleanId = path.basename(String(rawId || "").trim());
    if (!isValidMediaId(cleanId)) return null;
    const targetPath = dataPathForId(cleanId);
    if (!targetPath.startsWith(rootDir + path.sep) || !fs.existsSync(targetPath)) {
      return null;
    }
    const meta = readMetaById(cleanId);
    const buffer = fs.readFileSync(targetPath);
    const ext = path.extname(cleanId).toLowerCase();
    const mimeEntry = Object.entries(ALLOWED_MIME_EXT).find(([, e]) => e === ext);
    const mimeType = meta?.mimeType || (mimeEntry ? mimeEntry[0] : "application/octet-stream");
    const computedSha256 = meta?.sha256 || computeBufferSha256(buffer);
    return {
      buffer,
      mimeType,
      id: cleanId,
      sha256: computedSha256,
      meta: meta
        ? { ...meta, sha256: meta.sha256 || computedSha256 }
        : { id: cleanId, visibility: "public", scopeId: "", ownerUserId: "", sha256: computedSha256 },
    };
  }

  function verifyMediaIntegrity(rawId) {
    const cleanId = path.basename(String(rawId || "").trim());
    if (!isValidMediaId(cleanId)) return { ok: false, code: "INVALID_MEDIA_ID" };
    const targetPath = dataPathForId(cleanId);
    if (!targetPath.startsWith(rootDir + path.sep) || !fs.existsSync(targetPath)) {
      return { ok: false, code: "MEDIA_NOT_FOUND" };
    }
    const buf = fs.readFileSync(targetPath);
    const actualSha = computeBufferSha256(buf);
    const meta = readMetaById(cleanId);
    const sizeMatch = meta?.sizeBytes ? Number(meta.sizeBytes) === buf.length : true;
    const shaMatch = meta?.sha256 ? meta.sha256 === actualSha : true;
    return {
      ok: sizeMatch && shaMatch,
      id: cleanId,
      actualBytes: buf.length,
      expectedBytes: meta?.sizeBytes ?? buf.length,
      actualSha256: actualSha,
      expectedSha256: meta?.sha256 || actualSha,
    };
  }

  function deleteMediaById(rawId, { permanent = false, reason = "", deletedBy = "", retentionDays = defaultRetentionDays } = {}) {
    const cleanId = path.basename(String(rawId || "").trim());
    if (!isValidMediaId(cleanId)) {
      return { ok: false, status: 400, code: "INVALID_MEDIA_ID", message: "شناسه فایل نامعتبر است." };
    }
    const targetPath = dataPathForId(cleanId);
    if (!targetPath.startsWith(rootDir + path.sep)) {
      return { ok: false, status: 400, code: "INVALID_PATH", message: "مسیر فایل نامعتبر است." };
    }
    if (!fs.existsSync(targetPath)) {
      return { ok: false, status: 404, code: "MEDIA_NOT_FOUND", message: "فایل یافت نشد." };
    }

    if (permanent) {
      fs.unlinkSync(targetPath);
      const mp = metaPathForId(cleanId);
      if (fs.existsSync(mp)) {
        try { fs.unlinkSync(mp); } catch {}
      }
      return { ok: true, status: 200, data: { deleted: true, permanent: true, id: cleanId } };
    }

    // Soft-delete with retention hold into trashDir
    const existingMeta = readMetaById(cleanId) || { id: cleanId };
    const deletedAtIso = new Date().toISOString();
    const purgeAfterIso = new Date(Date.now() + Math.max(1, retentionDays) * 24 * 60 * 60 * 1000).toISOString();
    const trashFilePath = dataPathForId(cleanId, true);
    fs.renameSync(targetPath, trashFilePath);
    const origMetaPath = metaPathForId(cleanId, false);
    if (fs.existsSync(origMetaPath)) {
      try { fs.unlinkSync(origMetaPath); } catch {}
    }
    writeMetaById(
      cleanId,
      {
        ...existingMeta,
        deletedAt: deletedAtIso,
        purgeAfterIso,
        deleteReason: String(reason || "SOFT_DELETE"),
        deletedBy: String(deletedBy || ""),
      },
      true
    );
    return {
      ok: true,
      status: 200,
      data: {
        deleted: true,
        softDeleted: true,
        recoverableUntil: purgeAfterIso,
        id: cleanId,
      },
    };
  }

  function restoreMediaById(rawId) {
    const cleanId = path.basename(String(rawId || "").trim());
    if (!isValidMediaId(cleanId)) {
      return { ok: false, status: 400, code: "INVALID_MEDIA_ID", message: "شناسه فایل نامعتبر است." };
    }
    const activePath = dataPathForId(cleanId, false);
    if (fs.existsSync(activePath)) {
      return { ok: true, status: 200, data: { id: cleanId, alreadyActive: true } };
    }
    const trashPath = dataPathForId(cleanId, true);
    if (!fs.existsSync(trashPath)) {
      return { ok: false, status: 404, code: "TRASH_MEDIA_NOT_FOUND", message: "فایل در مخزن بازیابی یافت نشد." };
    }
    fs.renameSync(trashPath, activePath);
    const trashMeta = readMetaById(cleanId, true) || { id: cleanId };
    const trashMetaPath = metaPathForId(cleanId, true);
    if (fs.existsSync(trashMetaPath)) {
      try { fs.unlinkSync(trashMetaPath); } catch {}
    }
    const restoredMeta = { ...trashMeta };
    delete restoredMeta.deletedAt;
    delete restoredMeta.purgeAfterIso;
    delete restoredMeta.deleteReason;
    delete restoredMeta.deletedBy;
    restoredMeta.restoredAt = new Date().toISOString();
    writeMetaById(cleanId, restoredMeta, false);
    return { ok: true, status: 200, data: formatPublicMediaData(restoredMeta) };
  }

  function listStoredMediaFiles({ includeTrash = false } = {}) {
    const active = [];
    const trashed = [];
    for (const entry of fs.readdirSync(rootDir)) {
      if (entry.startsWith(".") || entry.endsWith(".meta.json") || entry.includes(".tmp.")) continue;
      const full = dataPathForId(entry, false);
      if (!fs.existsSync(full) || !fs.statSync(full).isFile()) continue;
      const st = fs.statSync(full);
      const meta = readMetaById(entry, false) || {
        id: entry,
        sizeBytes: st.size,
        visibility: "public",
        uploadedAt: st.mtime.toISOString(),
      };
      active.push({ ...meta, sizeBytes: st.size });
    }
    if (includeTrash && fs.existsSync(trashDir)) {
      for (const entry of fs.readdirSync(trashDir)) {
        if (entry.startsWith(".") || entry.endsWith(".meta.json") || entry.includes(".tmp.")) continue;
        const full = dataPathForId(entry, true);
        if (!fs.existsSync(full) || !fs.statSync(full).isFile()) continue;
        const st = fs.statSync(full);
        const meta = readMetaById(entry, true) || { id: entry, sizeBytes: st.size };
        trashed.push({ ...meta, sizeBytes: st.size });
      }
    }
    return { active, trashed };
  }

  function getStorageHealth() {
    let writable = false;
    try {
      fs.accessSync(rootDir, fs.constants.R_OK | fs.constants.W_OK);
      writable = true;
    } catch {
      writable = false;
    }
    const { active, trashed } = listStoredMediaFiles({ includeTrash: true });
    const activeBytes = active.reduce((sum, item) => sum + Number(item.sizeBytes || 0), 0);
    const trashBytes = trashed.reduce((sum, item) => sum + Number(item.sizeBytes || 0), 0);
    let pendingUploadSessions = 0;
    try {
      pendingUploadSessions = fs.readdirSync(chunksDir).filter((f) => f.endsWith(".json")).length;
    } catch {}
    let diskFreeBytes = null;
    let diskTotalBytes = null;
    try {
      if (typeof fs.statfsSync === "function") {
        const sfs = fs.statfsSync(rootDir);
        diskFreeBytes = Number(sfs.bavail) * Number(sfs.bsize);
        diskTotalBytes = Number(sfs.blocks) * Number(sfs.bsize);
      }
    } catch {}
    const usesDefaultRelativeDir =
      !process.env.PORTAL_MEDIA_DIR &&
      !process.env.MOK_STORAGE_DIR &&
      path.resolve(configuredDir) === path.resolve("./data/media");

    return {
      rootDir,
      writable,
      activeFileCount: active.length,
      activeTotalBytes: activeBytes,
      trashFileCount: trashed.length,
      trashTotalBytes: trashBytes,
      pendingUploadSessions,
      retentionDays: defaultRetentionDays,
      diskFreeBytes,
      diskTotalBytes,
      usesDefaultRelativeDir,
      checkedAt: new Date().toISOString(),
    };
  }

  function exportMediaBackupToDir(destMediaDir) {
    const absDest = path.resolve(destMediaDir);
    fs.mkdirSync(absDest, { recursive: true });
    const absTrashDest = path.join(absDest, ".trash");
    fs.mkdirSync(absTrashDest, { recursive: true });
    const manifest = [];
    const { active, trashed } = listStoredMediaFiles({ includeTrash: true });

    for (const item of active) {
      const srcFile = dataPathForId(item.id, false);
      const buf = fs.readFileSync(srcFile);
      const sha256 = computeBufferSha256(buf);
      if (item.sha256 && item.sha256 !== sha256) {
        throw new Error(`Integrity verification failed for active media ${item.id}`);
      }
      writeFileAtomicSync(path.join(absDest, item.id), buf, 0o600);
      const meta = readMetaById(item.id, false) || { ...item, sha256 };
      writeFileAtomicSync(path.join(absDest, `${item.id}.meta.json`), JSON.stringify({ ...meta, sha256 }, null, 2), 0o600);
      manifest.push({ id: item.id, sha256, sizeBytes: buf.length, state: "ACTIVE" });
    }
    for (const item of trashed) {
      const srcFile = dataPathForId(item.id, true);
      const buf = fs.readFileSync(srcFile);
      const sha256 = computeBufferSha256(buf);
      writeFileAtomicSync(path.join(absTrashDest, item.id), buf, 0o600);
      const meta = readMetaById(item.id, true) || { ...item, sha256 };
      writeFileAtomicSync(path.join(absTrashDest, `${item.id}.meta.json`), JSON.stringify({ ...meta, sha256 }, null, 2), 0o600);
      manifest.push({ id: item.id, sha256, sizeBytes: buf.length, state: "TRASH" });
    }
    return {
      fileCount: manifest.length,
      totalBytes: manifest.reduce((s, m) => s + m.sizeBytes, 0),
      manifest,
    };
  }

  function restoreMediaBackupFromDir(srcMediaDir, expectedManifest = null) {
    const absSrc = path.resolve(srcMediaDir);
    if (!fs.existsSync(absSrc)) {
      return { ok: false, code: "BACKUP_MEDIA_MISSING", message: "پوشه فایل‌های پشتیبان یافت نشد." };
    }
    if (Array.isArray(expectedManifest)) {
      for (const entry of expectedManifest) {
        const srcPath = entry.state === "TRASH"
          ? path.join(absSrc, ".trash", entry.id)
          : path.join(absSrc, entry.id);
        if (!fs.existsSync(srcPath)) {
          return { ok: false, code: "BACKUP_CORRUPT", message: `فایل پشتیبان ${entry.id} مفقود است.` };
        }
        const buf = fs.readFileSync(srcPath);
        if (entry.sha256 && computeBufferSha256(buf) !== entry.sha256) {
          return { ok: false, code: "BACKUP_CHECKSUM_MISMATCH", message: `امضای فایل پشتیبان ${entry.id} معتبر نیست.` };
        }
      }
    }

    let restoredCount = 0;
    for (const entry of fs.readdirSync(absSrc)) {
      if (entry.startsWith(".") || entry.includes(".tmp.")) continue;
      const srcFile = path.join(absSrc, entry);
      if (!fs.statSync(srcFile).isFile()) continue;
      const destFile = path.join(rootDir, entry);
      const sourceBuffer = fs.readFileSync(srcFile);
      const destinationExists = fs.existsSync(destFile);
      const destinationMatches =
        destinationExists &&
        fs.statSync(destFile).isFile() &&
        fs.readFileSync(destFile).equals(sourceBuffer);

      if (!destinationMatches) {
        writeFileAtomicSync(destFile, sourceBuffer, 0o600);
        if (!entry.endsWith(".meta.json")) restoredCount += 1;
      }
    }
    const srcTrash = path.join(absSrc, ".trash");
    if (fs.existsSync(srcTrash)) {
      for (const entry of fs.readdirSync(srcTrash)) {
        if (entry.startsWith(".") || entry.includes(".tmp.")) continue;
        const srcFile = path.join(srcTrash, entry);
        if (!fs.statSync(srcFile).isFile()) continue;
        const destFile = path.join(trashDir, entry);
        const sourceBuffer = fs.readFileSync(srcFile);
        const destinationExists = fs.existsSync(destFile);
        const destinationMatches =
          destinationExists &&
          fs.statSync(destFile).isFile() &&
          fs.readFileSync(destFile).equals(sourceBuffer);

        if (!destinationMatches) {
          writeFileAtomicSync(destFile, sourceBuffer, 0o600);
        }
      }
    }
    return { ok: true, restoredCount };
  }

  return {
    rootDir,
    defaultRetentionDays,
    saveBase64Media,
    saveBufferMedia,
    initUploadSession,
    appendUploadChunk,
    getUploadSessionStatus,
    finalizeUploadSession,
    abortUploadSession,
    getMediaStreamInfo,
    readMediaById,
    verifyMediaIntegrity,
    deleteMediaById,
    restoreMediaById,
    updateMediaMeta,
    signMediaQuery,
    verifyMediaQuery,
    listStoredMediaFiles,
    getStorageHealth,
    exportMediaBackupToDir,
    restoreMediaBackupFromDir,
  };
}
