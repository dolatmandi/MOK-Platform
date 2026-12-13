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

export function createPortalMediaStore(baseDir = "./data/media") {
  const rootDir = path.resolve(baseDir);
  fs.mkdirSync(rootDir, { recursive: true });

  function saveBase64Media({ fileName = "upload.bin", mimeType = "", base64Data = "", folder = "cms-media" }) {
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
    const cleanFolder = String(folder || "cms-media").replace(/[^a-zA-Z0-9_-]/g, "_").slice(0, 40) || "cms-media";
    const id = `${cleanFolder}_${Date.now()}_${crypto.randomBytes(8).toString("hex")}${ext}`;
    const targetPath = path.resolve(rootDir, id);
    if (!targetPath.startsWith(rootDir + path.sep)) {
      return { ok: false, status: 400, code: "INVALID_PATH", message: "مسیر فایل نامعتبر است." };
    }
    fs.writeFileSync(targetPath, buffer);
    return {
      ok: true,
      status: 201,
      data: {
        id,
        url: `/api/portal/media/${encodeURIComponent(id)}`,
        mimeType: cleanMime,
        sizeBytes: buffer.length,
        originalName: String(fileName || id).slice(0, 140),
        uploadedAt: new Date().toISOString(),
      },
    };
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
    const ext = path.extname(cleanId).toLowerCase();
    const mimeEntry = Object.entries(ALLOWED_MIME_EXT).find(([, e]) => e === ext);
    const mimeType = mimeEntry ? mimeEntry[0] : "application/octet-stream";
    return {
      buffer: fs.readFileSync(targetPath),
      mimeType,
      id: cleanId,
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
    return { ok: true, status: 200, data: { deleted: true, id: cleanId } };
  }

  return { saveBase64Media, readMediaById, deleteMediaById };
}
