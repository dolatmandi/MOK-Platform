import crypto from "node:crypto";

export const MEDIA_STATUSES = Object.freeze([
  "pending",
  "approved",
  "published",
  "rejected",
  "archived",
]);

export const MEDIA_ACTIONS = Object.freeze([
  "APPROVE",
  "PUBLISH",
  "UNPUBLISH",
  "REJECT",
  "ARCHIVE",
  "RESTORE",
  "EDIT",
  "DELETE",
]);

/**
 * Canonical MOK -> subsystem module/section hierarchy.
 * Every existing section (including BTMO) is preserved as an isolated namespace.
 */
export const CANONICAL_MEDIA_MODULES = Object.freeze([
  { module_id: "mok", section_id: "barg-rizan", subsection_id: "general", label_fa: "برگ‌ریزان" },
  { module_id: "mok", section_id: "btmo", subsection_id: "general", label_fa: "BTMO" },
  { module_id: "mok", section_id: "music-groups", subsection_id: "general", label_fa: "گروه‌های موسیقی" },
  { module_id: "mok", section_id: "exhibitions", subsection_id: "general", label_fa: "نمایشگاه‌ها" },
  { module_id: "mok", section_id: "organizations", subsection_id: "general", label_fa: "تشکل‌ها" },
  { module_id: "mok", section_id: "payekar", subsection_id: "general", label_fa: "پایه‌کار" },
  { module_id: "mok", section_id: "ark-music", subsection_id: "general", label_fa: "آرک موزیک" },
  { module_id: "mok", section_id: "music-clinic", subsection_id: "general", label_fa: "کلینیک موسیقی" },
  { module_id: "mok", section_id: "musicians-house", subsection_id: "general", label_fa: "خانه موسیقی‌دانان" },
  { module_id: "mok", section_id: "halls", subsection_id: "general", label_fa: "تالارها" },
  { module_id: "mok", section_id: "performances", subsection_id: "general", label_fa: "اجراها" },
  { module_id: "mok", section_id: "clubs", subsection_id: "general", label_fa: "باشگاه‌ها" },
  { module_id: "mok", section_id: "events", subsection_id: "free-thinking-chairs", label_fa: "کرسی‌های آزاداندیشی" },
  { module_id: "mok", section_id: "events", subsection_id: "oun-ba-man", label_fa: "پویش اون با من" },
  { module_id: "mok", section_id: "events", subsection_id: "no-winner-contest", label_fa: "مسابقه بی‌برنده" },
  { module_id: "mok", section_id: "events", subsection_id: "panjereh", label_fa: "رویداد پنجره" },
  { module_id: "mok", section_id: "events", subsection_id: "music-nights", label_fa: "شب‌های موسیقی کرمانشاه" },
]);

export function sanitizeHierarchySegment(raw, fallback = "general") {
  const cleaned = String(raw || "")
    .trim()
    .toLowerCase()
    .replace(/[^a-z0-9_-]/g, "-")
    .replace(/-+/g, "-")
    .replace(/^-+|-+$/g, "")
    .slice(0, 64);
  if (!cleaned || cleaned === "." || cleaned === "..") return fallback;
  return cleaned;
}

export function normalizeMediaStatus(raw, fallback = "pending") {
  const s = String(raw || "").trim().toLowerCase();
  if (MEDIA_STATUSES.includes(s)) return s;
  if (s === "draft") return "pending";
  if (s === "active") return "published";
  if (s === "inactive") return "archived";
  return fallback;
}

export function deriveScopeFromLegacyRecord(record = {}, sourceHint = "") {
  const hint = String(sourceHint || "").trim().toUpperCase();
  const secRaw = String(record.sourceSection || record.source_section || record.categoryId || record.category_id || "").trim().toUpperCase();

  if (hint === "OUN_BA_MAN" || secRaw === "OUN_BA_MAN") {
    return { module_id: "mok", section_id: "events", subsection_id: "oun-ba-man" };
  }
  if (secRaw === "FREE_THINKING_CHAIRS") {
    return { module_id: "mok", section_id: "events", subsection_id: "free-thinking-chairs" };
  }
  if (secRaw === "PANJEREH") {
    return { module_id: "mok", section_id: "events", subsection_id: "panjereh" };
  }
  if (secRaw === "NO_WINNER_CONTEST") {
    return { module_id: "mok", section_id: "events", subsection_id: "no-winner-contest" };
  }
  if (secRaw === "MUSIC_NIGHTS") {
    return { module_id: "mok", section_id: "events", subsection_id: "music-nights" };
  }
  if (secRaw.includes("BTMO")) {
    return { module_id: "mok", section_id: "btmo", subsection_id: "general" };
  }
  if (secRaw.includes("CLUB") || secRaw.includes("کلوب") || secRaw.includes("باشگاه")) {
    return {
      module_id: "mok",
      section_id: "clubs",
      subsection_id: sanitizeHierarchySegment(record.clubId || record.categoryId || "general", "general"),
    };
  }
  if (secRaw.includes("HOUSE") || secRaw.includes("خانه")) {
    return { module_id: "mok", section_id: "musicians-house", subsection_id: "general" };
  }
  if (secRaw.includes("HALL") || secRaw.includes("تالار")) {
    return { module_id: "mok", section_id: "halls", subsection_id: "general" };
  }
  if (secRaw.includes("CLINIC") || secRaw.includes("کلینیک")) {
    return { module_id: "mok", section_id: "music-clinic", subsection_id: "general" };
  }
  if (secRaw.includes("ARK") || secRaw.includes("آرک")) {
    return { module_id: "mok", section_id: "ark-music", subsection_id: "general" };
  }
  if (secRaw.includes("PAYEKAR") || secRaw.includes("پایه‌کار")) {
    return { module_id: "mok", section_id: "payekar", subsection_id: "general" };
  }
  if (secRaw.includes("EXHIBIT") || secRaw.includes("نمایشگاه")) {
    return { module_id: "mok", section_id: "exhibitions", subsection_id: "general" };
  }
  if (secRaw.includes("GROUP") || secRaw.includes("گروه")) {
    return { module_id: "mok", section_id: "music-groups", subsection_id: "general" };
  }
  if (secRaw.includes("ORG") || secRaw.includes("تشکل")) {
    return { module_id: "mok", section_id: "organizations", subsection_id: "general" };
  }
  return { module_id: "mok", section_id: "barg-rizan", subsection_id: "general" };
}

function resolveStatusFromLegacyFlags(rec = {}) {
  if (rec.status) return normalizeMediaStatus(rec.status, "published");
  if (rec.deletedAt) return "archived";
  if (rec.active === false || rec.published === false) return "archived";
  if (rec.approved === false) return "pending";
  return "published";
}

function parseTimestampIso(val, fallbackIso = "") {
  if (typeof val === "number" && Number.isFinite(val) && val > 0) {
    return new Date(val).toISOString();
  }
  const s = String(val || "").trim();
  if (!s) return fallbackIso;
  const parsed = Date.parse(s);
  return Number.isFinite(parsed) ? new Date(parsed).toISOString() : fallbackIso;
}

export function normalizeMediaTags(rawTags, instrumentTag = "", genreTag = "") {
  const out = [];
  const seen = new Set();
  const push = (t) => {
    const clean = String(t || "").trim().slice(0, 48);
    if (!clean) return;
    const key = clean.toLowerCase();
    if (seen.has(key)) return;
    seen.add(key);
    out.push(clean);
  };
  if (Array.isArray(rawTags)) rawTags.forEach(push);
  else if (typeof rawTags === "string") rawTags.split(/[,،#]/).forEach(push);
  push(instrumentTag);
  push(genreTag);
  return out.slice(0, 20);
}

export function ensureMediaCatalogStores(state) {
  if (!state.mediaCatalog || typeof state.mediaCatalog !== "object" || Array.isArray(state.mediaCatalog)) {
    state.mediaCatalog = {};
  }
  if (!Array.isArray(state.mediaAuditLogs)) {
    state.mediaAuditLogs = [];
  }
  return state;
}

function recordMediaAudit(state, {
  mediaId,
  moduleId,
  sectionId,
  subsectionId,
  actorUsername,
  actorRole,
  action,
  previousStatus = "",
  newStatus = "",
  note = "",
  nowIso,
}) {
  ensureMediaCatalogStores(state);
  const entry = {
    id: `mal_${Date.now()}_${crypto.randomBytes(3).toString("hex")}`,
    media_id: String(mediaId || ""),
    module_id: String(moduleId || "mok"),
    section_id: String(sectionId || "barg-rizan"),
    subsection_id: String(subsectionId || "general"),
    actor_username: String(actorUsername || ""),
    actor_role: String(actorRole || ""),
    action: String(action || "UPDATE").toUpperCase(),
    previous_status: String(previousStatus || ""),
    new_status: String(newStatus || ""),
    note: String(note || "").slice(0, 1000),
    created_at: nowIso || new Date().toISOString(),
  };
  state.mediaAuditLogs.push(entry);
  if (state.mediaAuditLogs.length > 5000) {
    state.mediaAuditLogs = state.mediaAuditLogs.slice(-5000);
  }
  return entry;
}

/**
 * Non-destructive synchronization from legacy CMS/archive/Oun-Ba-Man arrays into
 * the centralized media catalog without deleting or breaking any existing records.
 */
export function ensureCatalogSyncedFromLegacy(state, nowMs = Date.now()) {
  ensureMediaCatalogStores(state);
  const nowIso = new Date(nowMs).toISOString();
  let added = 0;

  const upsertLegacy = (mediaId, data, sourceHint) => {
    const cleanId = String(mediaId || "").trim();
    if (!cleanId) return;
    if (state.mediaCatalog[cleanId]) return;
    const scope = deriveScopeFromLegacyRecord(data, sourceHint);
    const status = resolveStatusFromLegacyFlags(data);
    const createdAt = parseTimestampIso(data.createdAt || data.publishedAtMs || data.uploadedAt, nowIso);
    const updatedAt = parseTimestampIso(data.updatedAt || data.publishedAtMs || data.createdAt, createdAt);
    const filePath = String(data.sourceUrl || data.source_url || data.videoUrl || data.url || "");
    const thumbPath = String(data.thumbnailUrl || data.thumbnail_url || data.coverUrl || "");
    const mediaType = String(data.mediaType || data.media_type || (filePath.includes("aparat.com") ? "APARAT" : "DIRECT_VIDEO")).toUpperCase();
    state.mediaCatalog[cleanId] = {
      media_id: cleanId,
      module_id: scope.module_id,
      section_id: scope.section_id,
      subsection_id: scope.subsection_id,
      uploader_id: String(data.uploaderId || data.uploader_id || data.ownerUserId || "legacy_system"),
      uploader_name: String(data.uploaderName || data.uploader_name || data.artistName || "مدیریت MOK"),
      title: String(data.title || "رسانه بدون عنوان").slice(0, 200),
      description: String(data.description || "").slice(0, 4000),
      tags: normalizeMediaTags(data.tags, data.instrumentTag || data.instrument_tag, data.genreTag || data.genre_tag),
      file_path: filePath,
      thumbnail_path: thumbPath,
      media_type: mediaType,
      mime_type: String(data.mimeType || data.mime_type || (mediaType === "IMAGE" ? "image/jpeg" : "video/mp4")),
      file_size: Math.max(0, Number(data.fileSize ?? data.sizeBytes ?? 0) || 0),
      status,
      rejection_reason: String(data.rejectionReason || data.rejection_reason || ""),
      reviewed_by: String(data.reviewedBy || data.reviewed_by || ""),
      legacy_source: sourceHint,
      legacy_ref_id: cleanId,
      created_at: createdAt,
      updated_at: updatedAt,
      published_at: status === "published" ? parseTimestampIso(data.publishedAt || data.publishedAtMs || createdAt, createdAt) : "",
    };
    added++;
  };

  for (const item of state.cmsItems?.media || []) {
    if (item?.id) upsertLegacy(`cms:${item.id}`, item, "CMS_MEDIA");
  }
  for (const item of state.portalConfig?.mok_barg_rizan_videos?.items || []) {
    if (item?.id) upsertLegacy(`archive:${item.id}`, { ...item, sourceSection: "BARG_RIZAN" }, "BARG_RIZAN_ARCHIVE");
  }
  for (const item of state.ounBaMan?.videos || []) {
    if (item?.id) upsertLegacy(`obm:${item.id}`, item, "OUN_BA_MAN");
  }
  return { added, total: Object.keys(state.mediaCatalog).length };
}

export function isSuperMediaAdmin(auth) {
  if (!auth || auth.audience !== "admin") return false;
  const role = String(auth.admin?.role || "").trim();
  if (["Owner", "Super Admin", "Master Admin", "Admin"].includes(role)) return true;
  const perms = Array.isArray(auth.admin?.permissions) ? auth.admin.permissions : [];
  return perms.includes("ALL") || perms.includes("MEDIA") || perms.includes("SUPER_ADMIN");
}

export function canAdminManageMediaScope(auth, moduleId, sectionId, subsectionId = "") {
  if (!auth || auth.audience !== "admin") return false;
  if (isSuperMediaAdmin(auth)) return true;
  const managed = Array.isArray(auth.admin?.managedSections) ? auth.admin.managedSections : [];
  const normMod = sanitizeHierarchySegment(moduleId, "mok");
  const normSec = sanitizeHierarchySegment(sectionId, "");
  const normSub = sanitizeHierarchySegment(subsectionId, "");
  return managed.some((entry) => {
    if (typeof entry === "string") {
      const low = entry.toLowerCase();
      return low === "*" || low === normSec || low === `${normMod}/${normSec}` || (normSub && low === `${normMod}/${normSec}/${normSub}`);
    }
    if (!entry || typeof entry !== "object") return false;
    const eMod = sanitizeHierarchySegment(entry.moduleId || entry.module_id || "mok", "mok");
    const eSec = sanitizeHierarchySegment(entry.sectionId || entry.section_id || entry.sectionType || "", "");
    const eSub = sanitizeHierarchySegment(entry.subsectionId || entry.subsection_id || "", "");
    if (eMod !== normMod) return false;
    if (eSec && eSec !== normSec) return false;
    if (eSub && normSub && eSub !== normSub) return false;
    return true;
  });
}

function mirrorCatalogStatusToLegacy(state, item) {
  if (!item || !item.legacy_ref_id) return;
  const rawId = item.legacy_ref_id.replace(/^(cms|archive|obm):/, "");
  const isPublished = item.status === "published";
  const isApproved = item.status === "approved" || item.status === "published";
  if (item.legacy_source === "CMS_MEDIA" && Array.isArray(state.cmsItems?.media)) {
    const idx = state.cmsItems.media.findIndex((m) => m && String(m.id) === rawId);
    if (idx >= 0) {
      state.cmsItems.media[idx] = {
        ...state.cmsItems.media[idx],
        title: item.title,
        description: item.description,
        tags: item.tags,
        approved: isApproved,
        active: isPublished,
        moderationStatus: item.status,
        rejectionReason: item.rejection_reason,
        reviewedBy: item.reviewed_by,
        publishedAt: item.published_at || state.cmsItems.media[idx].publishedAt || "",
        updatedAt: item.updated_at,
      };
    }
  } else if (item.legacy_source === "BARG_RIZAN_ARCHIVE" && Array.isArray(state.portalConfig?.mok_barg_rizan_videos?.items)) {
    const idx = state.portalConfig.mok_barg_rizan_videos.items.findIndex((v) => v && String(v.id) === rawId);
    if (idx >= 0) {
      state.portalConfig.mok_barg_rizan_videos.items[idx] = {
        ...state.portalConfig.mok_barg_rizan_videos.items[idx],
        title: item.title,
        description: item.description,
        tags: item.tags,
        published: isPublished,
        moderationStatus: item.status,
        rejectionReason: item.rejection_reason,
        reviewedBy: item.reviewed_by,
        updatedAt: item.updated_at,
      };
    }
  } else if (item.legacy_source === "OUN_BA_MAN" && Array.isArray(state.ounBaMan?.videos)) {
    const idx = state.ounBaMan.videos.findIndex((v) => v && String(v.id) === rawId);
    if (idx >= 0) {
      state.ounBaMan.videos[idx] = {
        ...state.ounBaMan.videos[idx],
        title: item.title,
        description: item.description,
        active: isPublished,
        moderationStatus: item.status,
        updatedAt: item.updated_at,
      };
    }
  }
}

export function listCatalogMedia(service, {
  auth = null,
  isAdminMode = false,
  moduleId = "",
  sectionId = "",
  subsectionId = "",
  status = "",
  mediaType = "",
  q = "",
  sort = "newest",
  page = 1,
  pageSize = 30,
} = {}) {
  const nowMs = service.nowFn();
  ensureCatalogSyncedFromLegacy(service.state, nowMs);

  const normMod = moduleId ? sanitizeHierarchySegment(moduleId, "") : "";
  const normSec = sectionId ? sanitizeHierarchySegment(sectionId, "") : "";
  const normSub = subsectionId ? sanitizeHierarchySegment(subsectionId, "") : "";
  const normStatus = status && status.toUpperCase() !== "ALL" ? normalizeMediaStatus(status, "") : "";
  const normType = String(mediaType || "").trim().toUpperCase();
  const normQ = String(q || "").trim().toLowerCase();
  const safePage = Math.max(1, Math.floor(Number(page) || 1));
  const safeSize = Math.min(100, Math.max(1, Math.floor(Number(pageSize) || 30)));

  let items = Object.values(service.state.mediaCatalog || {}).filter(Boolean);

  if (isAdminMode) {
    if (!auth || auth.audience !== "admin") {
      return { ok: false, status: 403, code: "ADMIN_REQUIRED", message: "دسترسی مدیریت رسانه الزامی است." };
    }
    if (!isSuperMediaAdmin(auth)) {
      items = items.filter((item) => canAdminManageMediaScope(auth, item.module_id, item.section_id, item.subsection_id));
    }
    if (normStatus) items = items.filter((item) => item.status === normStatus);
  } else {
    // Public gallery: ONLY strictly published items
    items = items.filter((item) => item.status === "published");
  }

  if (normMod) items = items.filter((item) => item.module_id === normMod);
  if (normSec) items = items.filter((item) => item.section_id === normSec);
  if (normSub) items = items.filter((item) => item.subsection_id === normSub);
  if (normType && normType !== "ALL") items = items.filter((item) => String(item.media_type || "").toUpperCase() === normType);
  if (normQ) {
    items = items.filter((item) => {
      const hay = [
        item.title,
        item.description,
        item.uploader_name,
        item.section_id,
        item.subsection_id,
        ...(Array.isArray(item.tags) ? item.tags : []),
      ].join(" ").toLowerCase();
      return normQ.split(/\s+/).filter(Boolean).every((term) => hay.includes(term));
    });
  }

  // Default: newest to oldest
  items.sort((a, b) => {
    const aMs = Date.parse(a.published_at || a.created_at || "") || 0;
    const bMs = Date.parse(b.published_at || b.created_at || "") || 0;
    return sort === "oldest" ? aMs - bMs : bMs - aMs;
  });

  const statusCounts = { pending: 0, approved: 0, published: 0, rejected: 0, archived: 0 };
  if (isAdminMode) {
    const baseForCounts = isSuperMediaAdmin(auth)
      ? Object.values(service.state.mediaCatalog || {}).filter(Boolean)
      : Object.values(service.state.mediaCatalog || {}).filter((x) =>
          x && canAdminManageMediaScope(auth, x.module_id, x.section_id, x.subsection_id)
        );
    for (const rec of baseForCounts) {
      if (statusCounts[rec.status] !== undefined) statusCounts[rec.status]++;
    }
  }

  const total = items.length;
  const start = (safePage - 1) * safeSize;
  const paged = items.slice(start, start + safeSize);
  return {
    ok: true,
    status: 200,
    data: {
      items: paged,
      total,
      page: safePage,
      pageSize: safeSize,
      hasMore: start + paged.length < total,
      statusCounts,
      modules: CANONICAL_MEDIA_MODULES,
      serverNowMs: nowMs,
    },
  };
}

export function createCatalogMediaItem(service, { auth, payload = {} }) {
  if (!auth?.ok) return auth;
  const nowMs = service.nowFn();
  const nowIso = new Date(nowMs).toISOString();
  ensureMediaCatalogStores(service.state);

  const module_id = sanitizeHierarchySegment(payload.module_id || payload.moduleId || "mok", "mok");
  const section_id = sanitizeHierarchySegment(payload.section_id || payload.sectionId || "barg-rizan", "barg-rizan");
  const subsection_id = sanitizeHierarchySegment(payload.subsection_id || payload.subsectionId || "general", "general");
  const title = String(payload.title || "").trim().slice(0, 200);
  if (title.length < 2) {
    return { ok: false, status: 400, code: "TITLE_REQUIRED", message: "عنوان رسانه الزامی است." };
  }
  const file_path = String(payload.file_path || payload.filePath || payload.sourceUrl || "").trim().slice(0, 1000);
  if (!file_path) {
    return { ok: false, status: 400, code: "FILE_PATH_REQUIRED", message: "فایل یا نشانی رسانه الزامی است." };
  }

  const isAdmin = auth.audience === "admin";
  if (isAdmin && !canAdminManageMediaScope(auth, module_id, section_id, subsection_id)) {
    return { ok: false, status: 403, code: "MEDIA_SCOPE_FORBIDDEN", message: "شما مجوز ثبت رسانه در این بخش را ندارید." };
  }

  const media_id = String(payload.media_id || payload.mediaId || `med_${nowMs}_${crypto.randomBytes(4).toString("hex")}`).trim();
  // Always start pending unless super admin explicitly approves/publishes later via moderation endpoint
  const initialStatus = "pending";
  const uploaderId = isAdmin ? `admin:${auth.admin?.username || ""}` : String(auth.user?.userId || auth.user?.id || "");
  const uploaderName = isAdmin
    ? String(auth.admin?.displayName || auth.admin?.username || "مدیریت MOK")
    : (`${String(auth.user?.firstName || "").trim()} ${String(auth.user?.lastName || "").trim()}`.trim() || auth.user?.fullName || "عضو MOK");

  const record = {
    media_id,
    module_id,
    section_id,
    subsection_id,
    uploader_id: uploaderId,
    uploader_name: uploaderName.slice(0, 120),
    title,
    description: String(payload.description || "").trim().slice(0, 4000),
    tags: normalizeMediaTags(payload.tags, payload.instrumentTag, payload.genreTag),
    file_path,
    thumbnail_path: String(payload.thumbnail_path || payload.thumbnailPath || payload.thumbnailUrl || "").trim().slice(0, 1000),
    media_type: String(payload.media_type || payload.mediaType || (file_path.includes("aparat.com") ? "APARAT" : "VIDEO")).toUpperCase(),
    mime_type: String(payload.mime_type || payload.mimeType || "video/mp4").toLowerCase(),
    file_size: Math.max(0, Number(payload.file_size ?? payload.fileSize ?? 0) || 0),
    status: initialStatus,
    rejection_reason: "",
    reviewed_by: "",
    legacy_source: "",
    legacy_ref_id: "",
    created_at: nowIso,
    updated_at: nowIso,
    published_at: "",
  };

  service.state.mediaCatalog[media_id] = record;
  const audit = recordMediaAudit(service.state, {
    mediaId: media_id,
    moduleId: module_id,
    sectionId: section_id,
    subsectionId: subsection_id,
    actorUsername: isAdmin ? auth.admin?.username : (auth.user?.phone || uploaderId),
    actorRole: isAdmin ? auth.admin?.role : "USER",
    action: "CREATE",
    previousStatus: "",
    newStatus: initialStatus,
    note: `بارگذاری در ${module_id}/${section_id}/${subsection_id}`,
    nowIso,
  });
  service._persist();
  return { ok: true, status: 201, data: { item: record, auditEntry: audit } };
}

export function moderateCatalogMediaItem(service, { auth, mediaId, action, payload = {} }) {
  if (!auth?.ok || auth.audience !== "admin") {
    return { ok: false, status: 403, code: "ADMIN_REQUIRED", message: "این عملیات فقط برای مدیر مجاز است." };
  }
  const nowMs = service.nowFn();
  const nowIso = new Date(nowMs).toISOString();
  ensureCatalogSyncedFromLegacy(service.state, nowMs);

  const cleanId = String(mediaId || "").trim();
  const item = service.state.mediaCatalog[cleanId];
  if (!item) {
    return { ok: false, status: 404, code: "MEDIA_NOT_FOUND", message: "رسانه مورد نظر یافت نشد." };
  }
  if (!canAdminManageMediaScope(auth, item.module_id, item.section_id, item.subsection_id)) {
    return { ok: false, status: 403, code: "MEDIA_SCOPE_FORBIDDEN", message: "شما مجوز مدیریت رسانهٔ این بخش را ندارید." };
  }

  const normAction = String(action || "").trim().toUpperCase();
  if (!MEDIA_ACTIONS.includes(normAction)) {
    return { ok: false, status: 400, code: "INVALID_MEDIA_ACTION", message: "عملیات رسانه معتبر نیست." };
  }

  const prevStatus = item.status;
  let note = String(payload.note || payload.reason || "").trim().slice(0, 1000);

  switch (normAction) {
    case "APPROVE":
      // Deliberately separate from PUBLISH
      item.status = "approved";
      item.reviewed_by = auth.admin.username;
      item.rejection_reason = "";
      break;
    case "PUBLISH":
      if (item.status !== "approved" && item.status !== "published" && !isSuperMediaAdmin(auth)) {
        return {
          ok: false,
          status: 409,
          code: "APPROVAL_REQUIRED_BEFORE_PUBLISH",
          message: "پیش از انتشار، رسانه باید ابتدا تأیید شود.",
        };
      }
      item.status = "published";
      item.reviewed_by = item.reviewed_by || auth.admin.username;
      item.published_at = item.published_at || nowIso;
      item.rejection_reason = "";
      break;
    case "UNPUBLISH":
      item.status = "approved";
      break;
    case "REJECT":
      if (!note) {
        return { ok: false, status: 400, code: "REJECTION_REASON_REQUIRED", message: "درج دلیل رد رسانه الزامی است." };
      }
      item.status = "rejected";
      item.rejection_reason = note;
      item.reviewed_by = auth.admin.username;
      break;
    case "ARCHIVE":
      item.status = "archived";
      break;
    case "RESTORE":
      item.status = "pending";
      item.rejection_reason = "";
      break;
    case "EDIT": {
      if (payload.title !== undefined) {
        const t = String(payload.title || "").trim().slice(0, 200);
        if (t.length < 2) return { ok: false, status: 400, code: "TITLE_REQUIRED", message: "عنوان رسانه نمی‌تواند خالی باشد." };
        item.title = t;
      }
      if (payload.description !== undefined) item.description = String(payload.description || "").trim().slice(0, 4000);
      if (payload.tags !== undefined) item.tags = normalizeMediaTags(payload.tags);
      if (payload.module_id || payload.moduleId) item.module_id = sanitizeHierarchySegment(payload.module_id || payload.moduleId, item.module_id);
      if (payload.section_id || payload.sectionId) item.section_id = sanitizeHierarchySegment(payload.section_id || payload.sectionId, item.section_id);
      if (payload.subsection_id || payload.subsectionId) item.subsection_id = sanitizeHierarchySegment(payload.subsection_id || payload.subsectionId, item.subsection_id);
      if (payload.thumbnail_path !== undefined) item.thumbnail_path = String(payload.thumbnail_path || "").trim().slice(0, 1000);
      note = note || "ویرایش مشخصات رسانه";
      break;
    }
    case "DELETE":
      if (!isSuperMediaAdmin(auth)) {
        return { ok: false, status: 403, code: "DELETE_FORBIDDEN", message: "حذف رسانه فقط توسط مدیر ارشد مجاز است." };
      }
      item.status = "archived";
      item.deleted_at = nowIso;
      item.deleted_by = auth.admin.username;
      note = note || "حذف نرم رسانه";
      break;
  }

  item.updated_at = nowIso;
  mirrorCatalogStatusToLegacy(service.state, item);
  const auditEntry = recordMediaAudit(service.state, {
    mediaId: item.media_id,
    moduleId: item.module_id,
    sectionId: item.section_id,
    subsectionId: item.subsection_id,
    actorUsername: auth.admin.username,
    actorRole: auth.admin.role,
    action: normAction,
    previousStatus: prevStatus,
    newStatus: item.status,
    note,
    nowIso,
  });
  service._persist();
  return { ok: true, status: 200, data: { item, auditEntry } };
}

export function getMediaAuditHistory(service, { auth, mediaId = "", sectionId = "", limit = 100 } = {}) {
  if (!auth?.ok || auth.audience !== "admin") {
    return { ok: false, status: 403, code: "ADMIN_REQUIRED", message: "دسترسی مدیریت الزامی است." };
  }
  ensureMediaCatalogStores(service.state);
  let logs = [...(service.state.mediaAuditLogs || [])];
  if (!isSuperMediaAdmin(auth)) {
    logs = logs.filter((l) => canAdminManageMediaScope(auth, l.module_id, l.section_id, l.subsection_id));
  }
  if (mediaId) logs = logs.filter((l) => l.media_id === String(mediaId).trim());
  if (sectionId) {
    const cleanSec = sanitizeHierarchySegment(sectionId, "");
    logs = logs.filter((l) => l.section_id === cleanSec);
  }
  logs.sort((a, b) => Date.parse(b.created_at || "") - Date.parse(a.created_at || ""));
  const safeLimit = Math.min(500, Math.max(1, Number(limit) || 100));
  return { ok: true, status: 200, data: { logs: logs.slice(0, safeLimit), total: logs.length } };
}
