import crypto from "node:crypto";
import fs from "node:fs";
import path from "node:path";

export const RELEASE_REPO_FOLDERS = [
  "releases",
  "staging",
  "manifests",
  "update-assets",
  "backups",
];

export const ALLOWED_RELEASE_EXTENSIONS = new Set([".apk", ".aab", ".zip"]);
export const DEFAULT_MAX_RELEASE_BYTES = 200 * 1024 * 1024;
export const RELEASE_CHUNK_MAX_BYTES = 12 * 1024 * 1024;

function sanitizeToken(raw, fallback = "item", maxLen = 64) {
  const clean = String(raw || "")
    .trim()
    .replace(/[^A-Za-z0-9._-]+/g, "_")
    .replace(/\.{2,}/g, "_")
    .replace(/^[_.-]+|[_.-]+$/g, "")
    .slice(0, maxLen);
  return clean || fallback;
}

function safeResolveWithin(baseDir, fileName) {
  const base = path.resolve(baseDir);
  const safeName = path.basename(String(fileName || ""));
  if (!safeName || safeName === "." || safeName === "..") {
    throw new Error("Invalid file name");
  }
  const resolved = path.resolve(base, safeName);
  if (!resolved.startsWith(base + path.sep)) {
    throw new Error("Path traversal blocked");
  }
  return resolved;
}

function writeJsonAtomic(filePath, data) {
  fs.mkdirSync(path.dirname(filePath), { recursive: true });
  const tmpPath = `${filePath}.tmp.${process.pid}.${crypto.randomBytes(4).toString("hex")}`;
  try {
    fs.writeFileSync(tmpPath, JSON.stringify(data, null, 2), { mode: 0o600 });
    fs.renameSync(tmpPath, filePath);
  } catch (err) {
    try {
      if (fs.existsSync(tmpPath)) fs.unlinkSync(tmpPath);
    } catch {
      // ignore
    }
    throw err;
  }
}

export function computeFileSha256Sync(filePath) {
  const hash = crypto.createHash("sha256");
  const fd = fs.openSync(filePath, "r");
  try {
    const buf = Buffer.allocUnsafe(64 * 1024);
    let bytesRead = 0;
    while ((bytesRead = fs.readSync(fd, buf, 0, buf.length, null)) > 0) {
      hash.update(bytesRead === buf.length ? buf : buf.subarray(0, bytesRead));
    }
  } finally {
    fs.closeSync(fd);
  }
  return hash.digest("hex");
}

function validateZipContainerSync(filePath, ext) {
  const stat = fs.statSync(filePath);
  if (stat.size < 22) {
    return { ok: false, code: "FILE_TOO_SMALL", message: "فایل بارگذاری‌شده ناقص یا خالی است." };
  }
  const fd = fs.openSync(filePath, "r");
  try {
    const header = Buffer.alloc(4);
    fs.readSync(fd, header, 0, 4, 0);
    // Standard ZIP/APK/AAB local file header magic bytes: PK\x03\x04 (or empty archive PK\x05\x06)
    const isZipMagic =
      header[0] === 0x50 &&
      header[1] === 0x4b &&
      (header[2] === 0x03 || header[2] === 0x05) &&
      (header[3] === 0x04 || header[3] === 0x06);
    if (!isZipMagic) {
      return {
        ok: false,
        code: "INVALID_PACKAGE_FORMAT",
        message: "ساختار فایل معتبر نیست. فایل انتشار باید بسته معتبر APK، AAB یا ZIP باشد.",
      };
    }
    // Verify End-Of-Central-Directory signature (PK\x05\x06) exists within tail 66KB
    const tailLen = Math.min(stat.size, 65557);
    const tailBuf = Buffer.alloc(tailLen);
    fs.readSync(fd, tailBuf, 0, tailLen, stat.size - tailLen);
    const eocdMagic = Buffer.from([0x50, 0x4b, 0x05, 0x06]);
    if (tailBuf.lastIndexOf(eocdMagic) === -1) {
      return {
        ok: false,
        code: "CORRUPTED_ARCHIVE",
        message: "فایل بسته ناقص است یا انتقال آن کامل نشده است.",
      };
    }
    if (ext === ".apk") {
      // Lightweight sanity scan: check for AndroidManifest.xml / classes.dex marker inside archive
      // (Read first 2MB to avoid buffering large APKs in memory)
      const headScanLen = Math.min(stat.size, 2 * 1024 * 1024);
      const headBuf = Buffer.alloc(headScanLen);
      fs.readSync(fd, headBuf, 0, headScanLen, 0);
      const tailHasManifest = tailBuf.includes(Buffer.from("AndroidManifest.xml"));
      const headHasManifest = headBuf.includes(Buffer.from("AndroidManifest.xml"));
      const hasDex = tailBuf.includes(Buffer.from("classes.dex")) || headBuf.includes(Buffer.from("classes.dex"));
      if (!tailHasManifest && !headHasManifest && !hasDex) {
        return {
          ok: false,
          code: "INVALID_APK_CONTENT",
          message: "فایل APK فاقد ساختار استاندارد اندروید (AndroidManifest.xml) است.",
        };
      }
    }
    return { ok: true };
  } finally {
    fs.closeSync(fd);
  }
}

export function createReleaseRepository(baseRootDir, options = {}) {
  const rootDir = path.resolve(baseRootDir);
  const maxBytes = Number.isFinite(Number(options.maxBytes))
    ? Math.max(1024, Math.floor(Number(options.maxBytes)))
    : Number(process.env.MOK_MAX_RELEASE_BYTES || DEFAULT_MAX_RELEASE_BYTES);
  const nowFn = typeof options.nowFn === "function" ? options.nowFn : () => Date.now();

  const dirs = {
    root: rootDir,
    releases: path.join(rootDir, "releases"),
    staging: path.join(rootDir, "staging"),
    manifests: path.join(rootDir, "manifests"),
    updateAssets: path.join(rootDir, "update-assets"),
    backups: path.join(rootDir, "backups"),
    uploads: path.join(rootDir, "staging", ".uploads"),
  };

  function ensureLayout() {
    Object.values(dirs).forEach((d) => fs.mkdirSync(d, { recursive: true, mode: 0o700 }));
  }
  ensureLayout();

  function manifestPathFor(releaseId) {
    return safeResolveWithin(dirs.manifests, `${sanitizeToken(releaseId, "rel", 80)}.json`);
  }

  function readManifest(releaseId) {
    try {
      const p = manifestPathFor(releaseId);
      if (!fs.existsSync(p)) return null;
      return JSON.parse(fs.readFileSync(p, "utf8"));
    } catch {
      return null;
    }
  }

  function writeManifest(manifest) {
    const p = manifestPathFor(manifest.releaseId);
    writeJsonAtomic(p, manifest);
    return manifest;
  }

  function listAllManifests() {
    ensureLayout();
    const out = [];
    for (const file of fs.readdirSync(dirs.manifests)) {
      if (!file.endsWith(".json")) continue;
      try {
        const parsed = JSON.parse(fs.readFileSync(path.join(dirs.manifests, file), "utf8"));
        if (parsed && parsed.releaseId) out.push(parsed);
      } catch {
        // skip corrupted manifest file without crashing
      }
    }
    return out.sort((a, b) => Number(b.uploadedAtMs || 0) - Number(a.uploadedAtMs || 0));
  }

  function listBackups() {
    ensureLayout();
    const out = [];
    for (const file of fs.readdirSync(dirs.backups)) {
      if (!file.endsWith(".json")) continue;
      try {
        const parsed = JSON.parse(fs.readFileSync(path.join(dirs.backups, file), "utf8"));
        if (parsed && parsed.backupId) out.push(parsed);
      } catch {
        // skip unreadable backup
      }
    }
    return out.sort((a, b) => Number(b.createdAtMs || 0) - Number(a.createdAtMs || 0));
  }

  function createBackupSnapshot({ reason = "PRE_PROMOTE", previousConfig = null, previousReleaseId = "", actor = "" } = {}) {
    ensureLayout();
    const ts = nowFn();
    const backupId = `bkp_${ts}_${crypto.randomBytes(3).toString("hex")}`;
    const record = {
      backupId,
      reason: String(reason || "PRE_PROMOTE").slice(0, 60),
      previousReleaseId: String(previousReleaseId || "").slice(0, 80),
      previousConfig: previousConfig ? JSON.parse(JSON.stringify(previousConfig)) : null,
      createdAtMs: ts,
      createdBy: String(actor || "").slice(0, 120),
    };
    writeJsonAtomic(safeResolveWithin(dirs.backups, `${backupId}.json`), record);
    return record;
  }

  function buildReleaseId(versionCode, versionName) {
    const verSlug = sanitizeToken(versionName || `code_${versionCode}`, "release", 28);
    const codeNum = Math.max(0, Number.parseInt(String(versionCode || 0), 10) || 0);
    return sanitizeToken(`rel_v${codeNum}_${verSlug}_${crypto.randomBytes(3).toString("hex")}`, "rel", 80);
  }

  function validateUploadMetadata({ fileName, versionCode, versionName, totalSizeBytes = 0 }) {
    const cleanFileName = String(fileName || "").trim();
    const ext = path.extname(cleanFileName).toLowerCase();
    if (!ALLOWED_RELEASE_EXTENSIONS.has(ext)) {
      return {
        ok: false,
        status: 400,
        code: "UNSUPPORTED_RELEASE_EXTENSION",
        message: "فرمت فایل نسخه مجاز نیست. فقط فایل‌های APK، AAB یا ZIP پشتیبانی می‌شوند.",
      };
    }
    const vCode = Math.max(0, Number.parseInt(String(versionCode ?? 0), 10) || 0);
    const vName = String(versionName || "").trim().slice(0, 64);
    if (vCode <= 0 && !vName) {
      return {
        ok: false,
        status: 400,
        code: "MISSING_VERSION_INFO",
        message: "وارد کردن نام یا کد نسخه جدید پیش از بارگذاری الزامی است.",
      };
    }
    if (Number(totalSizeBytes) > maxBytes) {
      return {
        ok: false,
        status: 413,
        code: "RELEASE_FILE_TOO_LARGE",
        message: `حجم فایل نسخه نباید بیشتر از ${Math.round(maxBytes / (1024 * 1024))} مگابایت باشد.`,
      };
    }
    return { ok: true, ext, versionCode: vCode, versionName: vName, cleanFileName };
  }

  function finalizeStagedTempFile({
    tempPath,
    fileName,
    ext,
    versionCode,
    versionName,
    minSupportedVersionCode = 0,
    minSupportedVersionName = "",
    updateMode = "OPTIONAL",
    releaseNotes = "",
    expectedSha256 = "",
    uploadedBy = "",
  }) {
    const stat = fs.statSync(tempPath);
    if (stat.size <= 0) {
      return { ok: false, status: 400, code: "EMPTY_RELEASE_FILE", message: "فایل نسخه خالی است." };
    }
    if (stat.size > maxBytes) {
      return { ok: false, status: 413, code: "RELEASE_FILE_TOO_LARGE", message: "حجم فایل نسخه بیش از حد مجاز است." };
    }
    const zipCheck = validateZipContainerSync(tempPath, ext);
    if (!zipCheck.ok) {
      return { ok: false, status: 400, code: zipCheck.code, message: zipCheck.message };
    }
    const computedSha256 = computeFileSha256Sync(tempPath);
    const cleanExpected = String(expectedSha256 || "").trim().toLowerCase();
    if (cleanExpected && !/^[a-f0-9]{64}$/.test(cleanExpected)) {
      return { ok: false, status: 400, code: "INVALID_SHA256_FORMAT", message: "قالب کد SHA-256 واردشده معتبر نیست." };
    }
    if (cleanExpected && cleanExpected !== computedSha256) {
      return {
        ok: false,
        status: 400,
        code: "CHECKSUM_MISMATCH",
        message: "عدم تطابق امضای SHA-256! فایل بارگذاری‌شده با هش مرجع مطابقت ندارد و رد شد.",
      };
    }

    const releaseId = buildReleaseId(versionCode, versionName);
    const storedFileName = `${releaseId}${ext}`;
    const destPath = safeResolveWithin(dirs.staging, storedFileName);
    fs.renameSync(tempPath, destPath);

    const nowMs = nowFn();
    const manifest = {
      releaseId,
      versionCode: Math.max(0, Number.parseInt(String(versionCode || 0), 10) || 0),
      versionName: String(versionName || "").trim().slice(0, 64),
      minSupportedVersionCode: Math.max(0, Number.parseInt(String(minSupportedVersionCode || 0), 10) || 0),
      minSupportedVersionName: String(minSupportedVersionName || "").trim().slice(0, 64),
      updateMode: String(updateMode || "OPTIONAL").trim().toUpperCase() === "FORCED" ? "FORCED" : "OPTIONAL",
      packageFormat: ext.replace(".", "").toUpperCase(),
      originalFileName: path.basename(String(fileName || storedFileName)).slice(0, 140),
      storedFileName,
      storageArea: "staging",
      sizeBytes: stat.size,
      sha256: computedSha256,
      integrityVerified: true,
      releaseNotes: String(releaseNotes || "").trim().slice(0, 2000),
      status: "STAGED",
      downloadPath: `/api/app/releases/${releaseId}/download`,
      manifestPath: `/api/app/releases/${releaseId}/manifest`,
      uploadedAtMs: nowMs,
      uploadedBy: String(uploadedBy || "").trim().slice(0, 120),
      verifiedAtMs: nowMs,
      publishedAtMs: 0,
      publishedBy: "",
    };
    writeManifest(manifest);
    return { ok: true, status: 201, data: { manifest } };
  }

  function stageReleaseBuffer(payload = {}) {
    ensureLayout();
    const meta = validateUploadMetadata({
      fileName: payload.fileName,
      versionCode: payload.versionCode,
      versionName: payload.versionName,
      totalSizeBytes: payload.buffer?.length || 0,
    });
    if (!meta.ok) return meta;
    if (!Buffer.isBuffer(payload.buffer) || payload.buffer.length === 0) {
      return { ok: false, status: 400, code: "EMPTY_RELEASE_FILE", message: "محتوای فایل نسخه ارسال نشده است." };
    }
    const tmpPath = safeResolveWithin(dirs.uploads, `direct_${nowFn()}_${crypto.randomBytes(4).toString("hex")}.part`);
    try {
      fs.writeFileSync(tmpPath, payload.buffer, { mode: 0o600 });
      const res = finalizeStagedTempFile({
        tempPath: tmpPath,
        fileName: meta.cleanFileName,
        ext: meta.ext,
        versionCode: meta.versionCode,
        versionName: meta.versionName,
        minSupportedVersionCode: payload.minSupportedVersionCode,
        minSupportedVersionName: payload.minSupportedVersionName,
        updateMode: payload.updateMode,
        releaseNotes: payload.releaseNotes,
        expectedSha256: payload.expectedSha256,
        uploadedBy: payload.uploadedBy,
      });
      if (!res.ok && fs.existsSync(tmpPath)) fs.unlinkSync(tmpPath);
      return res;
    } catch (err) {
      try {
        if (fs.existsSync(tmpPath)) fs.unlinkSync(tmpPath);
      } catch {
        // ignore
      }
      return { ok: false, status: 500, code: "STAGE_FAILED", message: err?.message || "خطا در ذخیره نسخه در فضای انتظار." };
    }
  }

  function initChunkedUpload(payload = {}) {
    ensureLayout();
    const meta = validateUploadMetadata({
      fileName: payload.fileName,
      versionCode: payload.versionCode,
      versionName: payload.versionName,
      totalSizeBytes: Number(payload.totalSizeBytes || 0),
    });
    if (!meta.ok) return meta;
    const uploadId = `upl_${nowFn()}_${crypto.randomBytes(5).toString("hex")}`;
    const session = {
      uploadId,
      fileName: meta.cleanFileName,
      ext: meta.ext,
      versionCode: meta.versionCode,
      versionName: meta.versionName,
      minSupportedVersionCode: Math.max(0, Number.parseInt(String(payload.minSupportedVersionCode || 0), 10) || 0),
      minSupportedVersionName: String(payload.minSupportedVersionName || "").trim().slice(0, 64),
      updateMode: String(payload.updateMode || "OPTIONAL").trim().toUpperCase() === "FORCED" ? "FORCED" : "OPTIONAL",
      releaseNotes: String(payload.releaseNotes || "").trim().slice(0, 2000),
      expectedSha256: String(payload.expectedSha256 || "").trim().toLowerCase(),
      expectedSizeBytes: Math.max(0, Number(payload.totalSizeBytes || 0) || 0),
      receivedBytes: 0,
      uploadedBy: String(payload.uploadedBy || "").trim().slice(0, 120),
      createdAtMs: nowFn(),
    };
    const partPath = safeResolveWithin(dirs.uploads, `${uploadId}.part`);
    fs.writeFileSync(partPath, Buffer.alloc(0), { mode: 0o600 });
    writeJsonAtomic(safeResolveWithin(dirs.uploads, `${uploadId}.json`), session);
    return { ok: true, status: 201, data: { uploadId, maxChunkBytes: RELEASE_CHUNK_MAX_BYTES, session } };
  }

  function appendUploadChunk(uploadId, chunkBuffer) {
    ensureLayout();
    const cleanId = sanitizeToken(uploadId, "", 80);
    if (!cleanId) return { ok: false, status: 400, code: "INVALID_UPLOAD_ID", message: "شناسه بارگذاری نامعتبر است." };
    const metaPath = safeResolveWithin(dirs.uploads, `${cleanId}.json`);
    const partPath = safeResolveWithin(dirs.uploads, `${cleanId}.part`);
    if (!fs.existsSync(metaPath) || !fs.existsSync(partPath)) {
      return { ok: false, status: 404, code: "UPLOAD_NOT_FOUND", message: "نشست بارگذاری یافت نشد یا منقضی شده است." };
    }
    if (!Buffer.isBuffer(chunkBuffer) || chunkBuffer.length === 0) {
      return { ok: false, status: 400, code: "EMPTY_CHUNK", message: "بخش ارسالی خالی است." };
    }
    if (chunkBuffer.length > RELEASE_CHUNK_MAX_BYTES) {
      return { ok: false, status: 413, code: "CHUNK_TOO_LARGE", message: "حجم بخش ارسالی بیش از حد مجاز است." };
    }
    const session = JSON.parse(fs.readFileSync(metaPath, "utf8"));
    const nextSize = Number(session.receivedBytes || 0) + chunkBuffer.length;
    if (nextSize > maxBytes) {
      return { ok: false, status: 413, code: "RELEASE_FILE_TOO_LARGE", message: "حجم کل فایل نسخه از سقف مجاز فراتر رفت." };
    }
    fs.appendFileSync(partPath, chunkBuffer);
    session.receivedBytes = nextSize;
    writeJsonAtomic(metaPath, session);
    return { ok: true, status: 200, data: { uploadId: cleanId, receivedBytes: nextSize } };
  }

  function completeChunkedUpload(uploadId, overrides = {}) {
    ensureLayout();
    const cleanId = sanitizeToken(uploadId, "", 80);
    if (!cleanId) return { ok: false, status: 400, code: "INVALID_UPLOAD_ID", message: "شناسه بارگذاری نامعتبر است." };
    const metaPath = safeResolveWithin(dirs.uploads, `${cleanId}.json`);
    const partPath = safeResolveWithin(dirs.uploads, `${cleanId}.part`);
    if (!fs.existsSync(metaPath) || !fs.existsSync(partPath)) {
      return { ok: false, status: 404, code: "UPLOAD_NOT_FOUND", message: "نشست بارگذاری یافت نشد." };
    }
    const session = JSON.parse(fs.readFileSync(metaPath, "utf8"));
    try {
      const stat = fs.statSync(partPath);
      if (session.expectedSizeBytes > 0 && stat.size !== session.expectedSizeBytes) {
        return {
          ok: false,
          status: 400,
          code: "INCOMPLETE_UPLOAD",
          message: `حجم دریافت‌شده (${stat.size}) با حجم اعلام‌شده (${session.expectedSizeBytes}) برابر نیست.`,
        };
      }
      const res = finalizeStagedTempFile({
        tempPath: partPath,
        fileName: session.fileName,
        ext: session.ext,
        versionCode: session.versionCode,
        versionName: session.versionName,
        minSupportedVersionCode: session.minSupportedVersionCode,
        minSupportedVersionName: session.minSupportedVersionName,
        updateMode: session.updateMode,
        releaseNotes: session.releaseNotes,
        expectedSha256: overrides.expectedSha256 || session.expectedSha256,
        uploadedBy: overrides.uploadedBy || session.uploadedBy,
      });
      if (fs.existsSync(metaPath)) fs.unlinkSync(metaPath);
      if (!res.ok && fs.existsSync(partPath)) fs.unlinkSync(partPath);
      return res;
    } catch (err) {
      try {
        if (fs.existsSync(partPath)) fs.unlinkSync(partPath);
        if (fs.existsSync(metaPath)) fs.unlinkSync(metaPath);
      } catch {
        // ignore
      }
      return { ok: false, status: 500, code: "COMPLETE_UPLOAD_FAILED", message: err?.message || "خطا در تکمیل بارگذاری." };
    }
  }

  function resolveArtifactPath(manifest) {
    if (!manifest || !manifest.storedFileName) return "";
    const baseDir = manifest.storageArea === "releases" ? dirs.releases : dirs.staging;
    try {
      return safeResolveWithin(baseDir, manifest.storedFileName);
    } catch {
      return "";
    }
  }

  function verifyRelease(releaseId) {
    const manifest = readManifest(releaseId);
    if (!manifest) {
      return { ok: false, status: 404, code: "RELEASE_NOT_FOUND", message: "نسخه موردنظر در مخزن سرور یافت نشد." };
    }
    const artifactPath = resolveArtifactPath(manifest);
    if (!artifactPath || !fs.existsSync(artifactPath)) {
      manifest.integrityVerified = false;
      manifest.status = manifest.status === "PUBLISHED" ? "PUBLISHED" : "CORRUPTED";
      writeManifest(manifest);
      return { ok: false, status: 404, code: "ARTIFACT_MISSING", message: "فایل فیزیکی نسخه روی سرور یافت نشد." };
    }
    const stat = fs.statSync(artifactPath);
    if (stat.size !== Number(manifest.sizeBytes || 0)) {
      manifest.integrityVerified = false;
      manifest.status = manifest.status === "PUBLISHED" ? manifest.status : "CORRUPTED";
      writeManifest(manifest);
      return { ok: false, status: 409, code: "SIZE_MISMATCH", message: "حجم فایل روی دیسک با اطلاعات Manifest مطابقت ندارد." };
    }
    const ext = path.extname(manifest.storedFileName).toLowerCase();
    const zipCheck = validateZipContainerSync(artifactPath, ext);
    if (!zipCheck.ok) {
      manifest.integrityVerified = false;
      manifest.status = manifest.status === "PUBLISHED" ? manifest.status : "CORRUPTED";
      writeManifest(manifest);
      return { ok: false, status: 409, code: zipCheck.code, message: zipCheck.message };
    }
    const recomputed = computeFileSha256Sync(artifactPath);
    if (recomputed !== manifest.sha256) {
      manifest.integrityVerified = false;
      manifest.status = manifest.status === "PUBLISHED" ? manifest.status : "CORRUPTED";
      writeManifest(manifest);
      return {
        ok: false,
        status: 409,
        code: "CHECKSUM_MISMATCH",
        message: "کد SHA-256 فایل روی سرور با مقدار ثبت‌شده در Manifest همخوانی ندارد.",
      };
    }
    manifest.integrityVerified = true;
    manifest.verifiedAtMs = nowFn();
    if (manifest.status === "STAGED" || manifest.status === "CORRUPTED") {
      manifest.status = "VERIFIED";
    }
    writeManifest(manifest);
    return { ok: true, status: 200, data: { manifest } };
  }

  function promoteRelease(releaseId, { actor = "", previousConfig = null, previousReleaseId = "" } = {}) {
    const verification = verifyRelease(releaseId);
    if (!verification.ok) return verification;
    const manifest = verification.data.manifest;
    const currentPath = resolveArtifactPath(manifest);
    if (!currentPath || !fs.existsSync(currentPath)) {
      return { ok: false, status: 404, code: "ARTIFACT_MISSING", message: "فایل نسخه یافت نشد." };
    }

    const backup = createBackupSnapshot({
      reason: "PRE_PROMOTE",
      previousConfig,
      previousReleaseId,
      actor,
    });

    const targetPath = safeResolveWithin(dirs.releases, manifest.storedFileName);
    if (manifest.storageArea !== "releases") {
      fs.copyFileSync(currentPath, `${targetPath}.tmp`);
      fs.renameSync(`${targetPath}.tmp`, targetPath);
      try {
        fs.unlinkSync(currentPath);
      } catch {
        // non-fatal cleanup
      }
      manifest.storageArea = "releases";
    }

    // Mark previously published manifests as ARCHIVED (kept intact on disk for rollback!)
    for (const existing of listAllManifests()) {
      if (existing.releaseId !== manifest.releaseId && existing.status === "PUBLISHED") {
        existing.status = "ARCHIVED";
        writeManifest(existing);
      }
    }

    manifest.status = "PUBLISHED";
    manifest.publishedAtMs = nowFn();
    manifest.publishedBy = String(actor || "").trim().slice(0, 120);
    manifest.backupId = backup.backupId;
    writeManifest(manifest);
    return { ok: true, status: 200, data: { manifest, backup } };
  }

  function deleteStagedRelease(releaseId) {
    const manifest = readManifest(releaseId);
    if (!manifest) {
      return { ok: false, status: 404, code: "RELEASE_NOT_FOUND", message: "نسخه یافت نشد." };
    }
    if (manifest.status === "PUBLISHED") {
      return {
        ok: false,
        status: 409,
        code: "CANNOT_DELETE_PUBLISHED",
        message: "نسخه منتشرشده فعال قابل حذف نیست. ابتدا آن را متوقف یا به نسخه دیگری بازگردانید.",
      };
    }
    const artifactPath = resolveArtifactPath(manifest);
    try {
      if (artifactPath && fs.existsSync(artifactPath)) fs.unlinkSync(artifactPath);
    } catch {
      // ignore
    }
    try {
      const mPath = manifestPathFor(releaseId);
      if (fs.existsSync(mPath)) fs.unlinkSync(mPath);
    } catch {
      // ignore
    }
    return { ok: true, status: 200, data: { deletedReleaseId: releaseId } };
  }

  function getRepositorySnapshot() {
    ensureLayout();
    const manifests = listAllManifests();
    const backups = listBackups();
    const active = manifests.find((m) => m.status === "PUBLISHED") || null;
    const totalStoredBytes = manifests.reduce((sum, m) => sum + Number(m.sizeBytes || 0), 0);
    return {
      folders: RELEASE_REPO_FOLDERS.map((name) => ({
        name,
        exists: fs.existsSync(path.join(rootDir, name)),
      })),
      maxReleaseBytes: maxBytes,
      totalStoredBytes,
      activeRelease: active,
      stagedReleases: manifests.filter((m) => m.storageArea === "staging" || m.status === "STAGED" || m.status === "VERIFIED" || m.status === "CORRUPTED"),
      publishedReleases: manifests.filter((m) => m.storageArea === "releases" || m.status === "PUBLISHED" || m.status === "ARCHIVED"),
      backups: backups.slice(0, 20),
    };
  }

  function getPublishedArtifactForDownload(releaseId) {
    const manifest = readManifest(releaseId);
    if (!manifest || manifest.storageArea !== "releases") {
      return { ok: false, status: 404, code: "RELEASE_NOT_FOUND", message: "نسخه منتشرشده یافت نشد." };
    }
    if (!manifest.integrityVerified) {
      return { ok: false, status: 409, code: "ARTIFACT_UNVERIFIED", message: "صحت فایل این نسخه تأیید نشده یا آسیب‌دیده است و امکان دانلود ندارد." };
    }
    const filePath = resolveArtifactPath(manifest);
    if (!filePath || !fs.existsSync(filePath)) {
      return { ok: false, status: 404, code: "ARTIFACT_MISSING", message: "فایل نسخه روی سرور در دسترس نیست." };
    }
    const stat = fs.statSync(filePath);
    if (manifest.sizeBytes > 0 && stat.size !== Number(manifest.sizeBytes)) {
      return { ok: false, status: 409, code: "SIZE_MISMATCH", message: "حجم فایل روی سرور با Manifest مطابقت ندارد و دانلود متوقف شد." };
    }
    const ext = path.extname(manifest.storedFileName).toLowerCase();
    const contentType = ext === ".apk"
      ? "application/vnd.android.package-archive"
      : "application/octet-stream";
    return { ok: true, manifest, filePath, contentType };
  }

  function toPublicManifest(manifest) {
    if (!manifest) return null;
    return {
      releaseId: manifest.releaseId,
      versionCode: manifest.versionCode,
      versionName: manifest.versionName,
      minSupportedVersionCode: manifest.minSupportedVersionCode,
      minSupportedVersionName: manifest.minSupportedVersionName,
      updateMode: manifest.updateMode,
      packageFormat: manifest.packageFormat,
      fileName: manifest.originalFileName,
      sizeBytes: manifest.sizeBytes,
      sha256: manifest.sha256,
      integrityVerified: Boolean(manifest.integrityVerified),
      releaseNotes: manifest.releaseNotes,
      status: manifest.status,
      downloadUrl: manifest.downloadPath,
      manifestUrl: manifest.manifestPath,
      publishedAtMs: manifest.publishedAtMs || manifest.uploadedAtMs || 0,
    };
  }

  return {
    rootDir,
    dirs,
    ensureLayout,
    readManifest,
    listAllManifests,
    listBackups,
    createBackupSnapshot,
    stageReleaseBuffer,
    initChunkedUpload,
    appendUploadChunk,
    completeChunkedUpload,
    verifyRelease,
    promoteRelease,
    deleteStagedRelease,
    getRepositorySnapshot,
    getPublishedArtifactForDownload,
    toPublicManifest,
  };
}
