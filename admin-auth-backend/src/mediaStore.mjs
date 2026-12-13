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
  "text/plain": ".txt",
};

const MAX_BYTES_BY_CATEGORY = {
  image: 10 * 1024 * 1024,
  audio: 15 * 1024 * 1024,
  video: 50 * 1024 * 1024,
  application: 15 * 1024 * 1024,
  text: 5 * 1024 * 1024,
};

const EPHEMERAL_SIGNING_SECRET = crypto.randomBytes(32).toString("hex");

function getSigningSecret() {
  return (
    process.env.MEDIA_SIGNING_SECRET ||
    process.env.ADMIN_JWT_SECRET ||
    process.env.SUPABASE_SECRET_KEY ||
    process.env.BTMO_PORTAL_SIGNING_SECRET ||
    EPHEMERAL_SIGNING_SECRET
  );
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
    // Distinguish ADTS AAC (sync word 0xFFFx layer 00) from MP3 (layer != 00)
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
  if ((declaredMime === "audio/webm" || declaredMime === "video/webm" || declaredMime === "video/x-matroska") && detectedMime === "video/webm") {
    return true;
  }
  if (
    declaredMime === "application/vnd.openxmlformats-officedocument.wordprocessingml.document" &&
    detectedMime === "application/zip"
  ) {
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

export function createPortalMediaStore(baseDir = "./data/media") {
  const rootDir = path.resolve(baseDir);
  fs.mkdirSync(rootDir, { recursive: true });

  function metaPathForId(cleanId) {
    return path.resolve(rootDir, `${cleanId}.meta.json`);
  }

  function readMetaById(cleanId) {
    const mp = metaPathForId(cleanId);
    if (!mp.startsWith(rootDir + path.sep) || !fs.existsSync(mp)) return null;
    try {
      return JSON.parse(fs.readFileSync(mp, "utf8"));
    } catch {
      return null;
    }
  }

  function writeMetaById(cleanId, meta) {
    const mp = metaPathForId(cleanId);
    if (!mp.startsWith(rootDir + path.sep)) return;
    fs.writeFileSync(mp, JSON.stringify(meta));
  }

  function signMediaQuery(mediaId, ttlMs = 3600 * 1000) {
    const cleanId = path.basename(String(mediaId || "").trim());
    if (!cleanId) return "";
    const exp = Date.now() + Math.max(60_000, Number(ttlMs) || 3600_000);
    const sig = crypto
      .createHmac("sha256", getSigningSecret())
      .update(`${cleanId}:${exp}`)
      .digest("hex");
    return `/api/portal/media/${encodeURIComponent(cleanId)}?access=${sig}&exp=${exp}`;
  }

  function verifyMediaQuery(mediaId, accessSig, expParam) {
    const cleanId = path.basename(String(mediaId || "").trim());
    const sig = String(accessSig || "").trim();
    const exp = Number(expParam);
    if (!cleanId || !sig || !Number.isFinite(exp) || exp < Date.now()) return false;
    const expected = crypto
      .createHmac("sha256", getSigningSecret())
      .update(`${cleanId}:${exp}`)
      .digest("hex");
    if (sig.length !== expected.length) return false;
    try {
      return crypto.timingSafeEqual(Buffer.from(sig), Buffer.from(expected));
    } catch {
      return false;
    }
  }

  function saveBase64Media({
    fileName = "upload.bin",
    mimeType = "",
    base64Data = "",
    folder = "cms-media",
    visibility = "public",
    scopeId = "",
    ownerUserId = "",
  }) {
    const cleanMime = String(mimeType || "").trim().toLowerCase().split(";")[0];
    const ext = ALLOWED_MIME_EXT[cleanMime];
    if (!ext) {
      return {
        ok: false,
        status: 400,
        code: "UNSUPPORTED_MEDIA_TYPE",
        message: "فرمت فایل مجاز نیست (فقط تصویر، صوت، ویدئو و اسناد استاندارد مانند PDF پشتیبانی می‌شود).",
      };
    }
    const category = cleanMime.split("/")[0];
    const maxBytes = MAX_BYTES_BY_CATEGORY[category] || 10 * 1024 * 1024;
    const rawB64 = String(base64Data || "").trim().replace(/^data:[^;]+;base64,/, "");
    if (!rawB64) {
      return { ok: false, status: 400, code: "EMPTY_MEDIA", message: "محتوای فایل خالی است." };
    }
    const buffer = Buffer.from(rawB64, "base64");
    if (!buffer.length || buffer.length > maxBytes) {
      return {
        ok: false,
        status: 413,
        code: "FILE_TOO_LARGE",
        message: `حجم فایل بیش از حد مجاز (${Math.round(maxBytes / (1024 * 1024))} مگابایت) است.`,
      };
    }

    const detectedMime = detectBinaryMime(buffer);
    if (!isMimeCompatible(cleanMime, detectedMime)) {
      return {
        ok: false,
        status: 400,
        code: "INVALID_FILE_SIGNATURE",
        message: "امضای باینری فایل با نوع اعلام‌شده مطابقت ندارد و از نظر امنیتی رد شد.",
      };
    }

    const cleanFolder = String(folder || "cms-media").replace(/[^a-zA-Z0-9_-]/g, "_").slice(0, 40) || "cms-media";
    const id = `${cleanFolder}_${Date.now()}_${crypto.randomBytes(8).toString("hex")}${ext}`;
    const targetPath = path.resolve(rootDir, id);
    if (!targetPath.startsWith(rootDir + path.sep)) {
      return { ok: false, status: 400, code: "INVALID_PATH", message: "مسیر فایل نامعتبر است." };
    }
    fs.writeFileSync(targetPath, buffer);
    const meta = {
      id,
      mimeType: cleanMime,
      sizeBytes: buffer.length,
      originalName: String(fileName || id).slice(0, 140),
      visibility: String(visibility || "public"),
      scopeId: String(scopeId || ""),
      ownerUserId: String(ownerUserId || ""),
      uploadedAt: new Date().toISOString(),
    };
    writeMetaById(id, meta);

    return {
      ok: true,
      status: 201,
      data: {
        id,
        url: `/api/portal/media/${encodeURIComponent(id)}`,
        signedUrl: signMediaQuery(id),
        mimeType: cleanMime,
        sizeBytes: buffer.length,
        originalName: meta.originalName,
        uploadedAt: meta.uploadedAt,
        visibility: meta.visibility,
      },
    };
  }

  function updateMediaMeta(rawUrlOrId, patch = {}) {
    const idFromUrl = extractMediaIdFromUrl(rawUrlOrId) || path.basename(String(rawUrlOrId || "").trim());
    if (!idFromUrl || !/^[a-zA-Z0-9._-]{6,140}$/.test(idFromUrl)) return null;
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

  function readMediaById(rawId) {
    const cleanId = path.basename(String(rawId || "").trim());
    if (!cleanId || !/^[a-zA-Z0-9._-]{6,140}$/.test(cleanId)) {
      return null;
    }
    const targetPath = path.resolve(rootDir, cleanId);
    if (!targetPath.startsWith(rootDir + path.sep) || !fs.existsSync(targetPath)) {
      return null;
    }
    const meta = readMetaById(cleanId);
    const ext = path.extname(cleanId).toLowerCase();
    const mimeEntry = Object.entries(ALLOWED_MIME_EXT).find(([, e]) => e === ext);
    const mimeType = meta?.mimeType || (mimeEntry ? mimeEntry[0] : "application/octet-stream");
    return {
      buffer: fs.readFileSync(targetPath),
      mimeType,
      id: cleanId,
      meta: meta || { id: cleanId, visibility: "public", scopeId: "", ownerUserId: "" },
    };
  }

  function deleteMediaById(rawId) {
    const cleanId = path.basename(String(rawId || "").trim());
    if (!cleanId || !/^[a-zA-Z0-9._-]{6,140}$/.test(cleanId)) {
      return { ok: false, status: 400, code: "INVALID_MEDIA_ID", message: "شناسه فایل نامعتبر است." };
    }
    const targetPath = path.resolve(rootDir, cleanId);
    if (!targetPath.startsWith(rootDir + path.sep)) {
      return { ok: false, status: 400, code: "INVALID_PATH", message: "مسیر فایل نامعتبر است." };
    }
    if (!fs.existsSync(targetPath)) {
      return { ok: false, status: 404, code: "MEDIA_NOT_FOUND", message: "فایل یافت نشد." };
    }
    fs.unlinkSync(targetPath);
    const mp = metaPathForId(cleanId);
    if (fs.existsSync(mp)) {
      try { fs.unlinkSync(mp); } catch {}
    }
    return { ok: true, status: 200, data: { deleted: true, id: cleanId } };
  }

  return {
    saveBase64Media,
    readMediaById,
    deleteMediaById,
    updateMediaMeta,
    signMediaQuery,
    verifyMediaQuery,
  };
}
