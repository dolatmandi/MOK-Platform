import crypto from "node:crypto";

export const OUN_BA_MAN_STATUSES = Object.freeze([
  "ACTIVE",
  "FULL",
  "PAUSED",
  "HIDDEN",
  "CLOSED",
]);

export const OUN_BA_MAN_PARTICIPATION_STATUSES = Object.freeze([
  "PENDING",
  "APPROVED",
  "REJECTED",
  "CANCELLED",
]);

export const OUN_BA_MAN_CITY_NEED_STATUSES = Object.freeze([
  "NEW",
  "REVIEWING",
  "REVIEWED",
  "FOLLOW_UP",
  "RESOLVED",
  "ARCHIVED",
]);

const COMMENT_DUPLICATE_WINDOW_MS = 60 * 1000;
const CITY_NEED_DUPLICATE_WINDOW_MS = 60 * 1000;
const CITY_NEED_RATE_WINDOW_MS = 10 * 60 * 1000;
const CITY_NEED_RATE_LIMIT = 20;
const COUNTED_PARTICIPATION_STATUSES = new Set(["PENDING", "APPROVED"]);

const FAKE_PLACEHOLDER_TOKENS = new Set([
  "مهمان",
  "مهمان mok",
  "مهمان ام او کی",
  "مهمان بت مو",
  "کاربر مهمان",
  "mok",
  "guest",
  "guest mok",
  "guest user",
  "unknown",
  "نامشخص",
]);

function cleanText(raw, maxLen = 1000) {
  return String(raw ?? "").trim().slice(0, maxLen);
}

function normalizeDigits(raw) {
  return String(raw ?? "")
    .replace(/[۰-۹]/g, (d) => String(d.charCodeAt(0) - "۰".charCodeAt(0)))
    .replace(/[٠-٩]/g, (d) => String(d.charCodeAt(0) - "٠".charCodeAt(0)));
}

function normalizePhone(raw) {
  return normalizeDigits(raw).replace(/[^\d+]/g, "").slice(0, 40);
}

function normalizeIranianMobile(raw) {
  let digits = normalizeDigits(raw).replace(/[^\d+]/g, "");
  if (digits.startsWith("+98")) digits = `0${digits.slice(3)}`;
  else if (digits.startsWith("0098")) digits = `0${digits.slice(4)}`;
  else if (digits.startsWith("98") && digits.length === 12) digits = `0${digits.slice(2)}`;
  else if (/^9\d{9}$/.test(digits)) digits = `0${digits}`;
  return digits.replace(/\D/g, "").slice(0, 15);
}

function isValidIranianMobile(raw) {
  return /^09\d{9}$/.test(normalizeIranianMobile(raw));
}

function isPlaceholderFakeName(raw) {
  const normalized = cleanText(raw, 160).toLowerCase().replace(/\s+/g, " ");
  if (!normalized) return false;
  return FAKE_PLACEHOLDER_TOKENS.has(normalized);
}

export function normalizeCityNeedStatus(raw, fallback = "NEW") {
  const upper = String(raw ?? "").trim().toUpperCase();
  if (OUN_BA_MAN_CITY_NEED_STATUSES.includes(upper)) return upper;
  return fallback;
}

function parseSafeInt(raw, fallback = 0, min = 0, max = 1_000_000) {
  const num = Number.parseInt(normalizeDigits(raw), 10);
  if (!Number.isFinite(num)) return fallback;
  return Math.max(min, Math.min(max, num));
}

export function sanitizeSafeHttpUrl(raw) {
  const trimmed = String(raw ?? "").trim();
  if (!trimmed) return "";
  if (trimmed.startsWith("/api/portal/media/")) return trimmed.slice(0, 2000);
  try {
    const parsed = new URL(trimmed);
    if (parsed.protocol === "http:" || parsed.protocol === "https:") {
      return parsed.toString().slice(0, 2000);
    }
    console.warn(`[OunBaMan] Rejected unsafe URL scheme: ${parsed.protocol}`);
    return "";
  } catch {
    console.warn(`[OunBaMan] Ignored malformed optional URL`);
    return "";
  }
}

export function normalizeCampaignStatus(raw, fallback = "ACTIVE") {
  const upper = String(raw ?? "").trim().toUpperCase();
  if (OUN_BA_MAN_STATUSES.includes(upper)) return upper;
  if (upper === "OPEN" || upper === "ACCEPTED" || upper === "IN_PROGRESS") return "ACTIVE";
  if (upper === "COMPLETED") return "CLOSED";
  return fallback;
}

export function normalizeParticipationStatus(raw, fallback = "PENDING") {
  const upper = String(raw ?? "").trim().toUpperCase();
  return OUN_BA_MAN_PARTICIPATION_STATUSES.includes(upper) ? upper : fallback;
}

export function sanitizeOunBaManConfig(rawCfg = {}, fallback = {}) {
  const src = rawCfg && typeof rawCfg === "object" && !Array.isArray(rawCfg) ? rawCfg : {};
  const fb = fallback && typeof fallback === "object" && !Array.isArray(fallback) ? fallback : {};
  const pickStr = (key, altKey, def, maxLen = 1000) => {
    const v = src[key] ?? src[altKey] ?? fb[key] ?? def;
    return cleanText(v, maxLen);
  };
  let branches = [];
  if (Array.isArray(src.branches)) {
    branches = src.branches
      .filter((b) => b && typeof b === "object")
      .slice(0, 12)
      .map((b, idx) => ({
        key: cleanText(b.key || `BRANCH_${idx + 1}`, 40) || `BRANCH_${idx + 1}`,
        title: cleanText(b.title, 180),
        subtitle: cleanText(b.subtitle, 300),
        description: cleanText(b.description, 2000),
      }));
  } else if (Array.isArray(fb.branches)) {
    branches = fb.branches;
  }
  return {
    heroTitle: pickStr("heroTitle", "hero_title", "پویش اون با من", 200),
    heroSubtitle: pickStr("heroSubtitle", "hero_subtitle", "هم‌افزایی و مشارکت جامعه موسیقی کرمانشاه", 400),
    mantleTitle: pickStr("mantleTitle", "mantle_title", "", 200),
    mantleDescription: pickStr("mantleDescription", "mantle_description", "", 2000),
    crustTitle: pickStr("crustTitle", "crust_title", "", 200),
    crustDescription: pickStr("crustDescription", "crust_description", "", 2000),
    waterTitle: pickStr("waterTitle", "water_title", "", 200),
    waterDescription: pickStr("waterDescription", "water_description", "", 2000),
    branches,
  };
}

function extractLegacyItems(container, ...keys) {
  if (!container || typeof container !== "object") return [];
  if (Array.isArray(container)) return container;
  for (const key of keys) {
    if (Array.isArray(container[key])) return container[key];
  }
  return [];
}

export function ensureOunBaManStore(state, nowMs = Date.now()) {
  if (!state.portalConfig || typeof state.portalConfig !== "object") {
    state.portalConfig = {};
  }
  if (!state.ounBaMan || typeof state.ounBaMan !== "object" || Array.isArray(state.ounBaMan)) {
    state.ounBaMan = {
      migratedFromLegacy: false,
      comments: [],
      needs: [],
      submittedNeeds: [],
      videos: [],
      participations: [],
      updatedAtMs: nowMs,
    };
  }
  const store = state.ounBaMan;
  if (!Array.isArray(store.comments)) store.comments = [];
  if (!Array.isArray(store.needs)) store.needs = [];
  if (!Array.isArray(store.submittedNeeds)) store.submittedNeeds = [];
  if (!Array.isArray(store.videos)) store.videos = [];
  if (!Array.isArray(store.participations)) store.participations = [];

  // One-time backward-compatible migration from legacy portalConfig keys (preserving all existing records)
  if (!store.migratedFromLegacy) {
    const legacyComments = extractLegacyItems(state.portalConfig.mok_oun_ba_man_viewpoints, "items", "viewpoints");
    if (store.comments.length === 0 && legacyComments.length > 0) {
      store.comments = legacyComments
        .filter((c) => c && typeof c === "object")
        .map((c, idx) => {
          const isApproved = c.approved !== false;
          const visibility = String(c.visibility || "").toUpperCase() === "HIDDEN" || !isApproved ? "HIDDEN" : "VISIBLE";
          return {
            id: cleanText(c.id, 120) || `obmv_legacy_${nowMs}_${idx}`,
            authorUserId: cleanText(c.authorUserId || c.author_user_id, 120),
            authorName: cleanText(c.authorName || c.author_name || "مشارکت‌کننده", 160),
            authorPhone: normalizePhone(c.authorPhone || c.author_phone),
            title: cleanText(c.title, 200),
            statement: cleanText(c.statement, 3000),
            visibility,
            approved: visibility === "VISIBLE",
            createdAtMs: Number(c.createdAtMs) > 0 ? Number(c.createdAtMs) : nowMs - (legacyComments.length - idx) * 1000,
            createdAtText: cleanText(c.createdAtText || c.created_at_text || c.created_at, 80),
            updatedAtMs: Number(c.updatedAtMs) > 0 ? Number(c.updatedAtMs) : nowMs,
            adminReply: c.adminReply && typeof c.adminReply === "object" && cleanText(c.adminReply.text, 2000)
              ? {
                  text: cleanText(c.adminReply.text, 2000),
                  adminName: cleanText(c.adminReply.adminName || "مدیریت پویش", 160),
                  adminUsername: cleanText(c.adminReply.adminUsername, 120),
                  createdAtMs: Number(c.adminReply.createdAtMs) > 0 ? Number(c.adminReply.createdAtMs) : nowMs,
                  updatedAtMs: Number(c.adminReply.updatedAtMs) > 0 ? Number(c.adminReply.updatedAtMs) : nowMs,
                }
              : null,
          };
        });
    }

    const legacyNeeds = extractLegacyItems(state.portalConfig.mok_oun_ba_man_needs, "items", "needs");
    if (store.needs.length === 0 && legacyNeeds.length > 0) {
      store.needs = legacyNeeds
        .filter((n) => n && typeof n === "object")
        .map((n, idx) => {
          const isActive = n.active !== false;
          const legacyStatus = normalizeCampaignStatus(n.campaignStatusKey || n.statusKey || n.status_key, "ACTIVE");
          const effectiveStatus = isActive ? legacyStatus : "HIDDEN";
          return {
            id: cleanText(n.id, 120) || `obmn_legacy_${nowMs}_${idx}`,
            title: cleanText(n.title, 200),
            city: cleanText(n.city || "کرمانشاه", 120) || "کرمانشاه",
            category: cleanText(n.category || (n.isBandRequirement ? "گروه‌نوازی" : "نیازمندی موسیقی"), 120),
            description: cleanText(n.description, 4000),
            requiredSkills: cleanText(n.requiredSkills || n.required_skills, 500),
            requiredEquipment: cleanText(n.requiredEquipment || n.required_equipment, 500),
            opportunities: cleanText(n.opportunities, 1000),
            additionalInfo: cleanText(n.additionalInfo || n.additional_info, 1500),
            participationRequirements: cleanText(n.participationRequirements || n.participation_requirements, 600),
            contactPhone: normalizePhone(n.contactPhone || n.contact_phone),
            externalLink: sanitizeSafeHttpUrl(n.externalLink || n.external_link),
            imageUrls: Array.isArray(n.imageUrls) ? n.imageUrls.map(sanitizeSafeHttpUrl).filter(Boolean).slice(0, 6) : [],
            videoUrl: sanitizeSafeHttpUrl(n.videoUrl || n.video_url),
            isBandRequirement: Boolean(n.isBandRequirement || n.is_band_requirement),
            totalCapacity: parseSafeInt(n.totalCapacity ?? n.total_capacity, 0, 0, 100_000),
            registeredCount: parseSafeInt(n.registeredCount ?? n.registered_count, 0, 0, 100_000),
            legacyStatusKey: cleanText(n.statusKey || n.status_key || "OPEN", 40) || "OPEN",
            statusKey: effectiveStatus,
            responsibleUserId: cleanText(n.responsibleUserId || n.responsible_user_id, 120),
            responsibleName: cleanText(n.responsibleName || n.responsible_name, 160),
            responsiblePhone: normalizePhone(n.responsiblePhone || n.responsible_phone),
            acceptanceNote: cleanText(n.acceptanceNote || n.acceptance_note, 1000),
            adminNotes: cleanText(n.adminNotes || n.admin_notes, 1500),
            sortOrder: Number.isFinite(Number(n.sortOrder ?? n.sort_order)) ? Number(n.sortOrder ?? n.sort_order) : idx + 1,
            createdAtMs: Number(n.createdAtMs) > 0 ? Number(n.createdAtMs) : nowMs,
            updatedAtMs: Number(n.updatedAtMs) > 0 ? Number(n.updatedAtMs) : nowMs,
          };
        });
    }
    store.migratedFromLegacy = true;
  }

  return store;
}

function syncLegacyPortalConfigMirrors(state, store) {
  state.portalConfig.mok_oun_ba_man_viewpoints = {
    items: store.comments.map((c) => ({
      id: c.id,
      authorUserId: c.authorUserId || "",
      authorName: c.authorName || "",
      authorPhone: c.authorPhone || "",
      title: c.title || "",
      statement: c.statement || "",
      approved: c.visibility !== "HIDDEN",
      visibility: c.visibility || "VISIBLE",
      createdAtText: c.createdAtText || "",
      createdAtMs: c.createdAtMs || 0,
      adminReply: c.adminReply || null,
    })),
  };
  state.portalConfig.mok_oun_ba_man_needs = {
    items: store.needs.map((n) => ({
      id: n.id,
      title: n.title || "",
      city: n.city || "کرمانشاه",
      category: n.category || "",
      description: n.description || "",
      requiredSkills: n.requiredSkills || "",
      requiredEquipment: n.requiredEquipment || "",
      opportunities: n.opportunities || "",
      additionalInfo: n.additionalInfo || "",
      participationRequirements: n.participationRequirements || "",
      contactPhone: n.contactPhone || "",
      externalLink: n.externalLink || "",
      imageUrls: Array.isArray(n.imageUrls) ? n.imageUrls : [],
      videoUrl: n.videoUrl || "",
      isBandRequirement: Boolean(n.isBandRequirement),
      statusKey: n.legacyStatusKey || (n.statusKey === "CLOSED" ? "COMPLETED" : "OPEN"),
      campaignStatusKey: n.statusKey || "ACTIVE",
      totalCapacity: n.totalCapacity || 0,
      registeredCount: n.registeredCount || 0,
      responsibleUserId: n.responsibleUserId || "",
      responsibleName: n.responsibleName || "",
      responsiblePhone: n.responsiblePhone || "",
      acceptanceNote: n.acceptanceNote || "",
      adminNotes: n.adminNotes || "",
      sortOrder: n.sortOrder ?? 1,
      active: n.statusKey !== "HIDDEN",
    })),
  };
}

export function recomputeTargetCapacity(store, { needId = "", videoId = "" } = {}) {
  if (needId) {
    const need = store.needs.find((n) => n.id === needId);
    if (need) {
      const counted = store.participations.filter(
        (p) => p.needId === needId && COUNTED_PARTICIPATION_STATUSES.has(p.statusKey)
      ).length;
      need.registeredCount = counted;
      if (need.totalCapacity > 0 && counted >= need.totalCapacity && need.statusKey === "ACTIVE") {
        need.statusKey = "FULL";
      } else if (need.statusKey === "FULL" && !need.manualFull && (need.totalCapacity === 0 || counted < need.totalCapacity)) {
        need.statusKey = "ACTIVE";
      }
    }
  }
  if (videoId) {
    const video = store.videos.find((v) => v.id === videoId);
    if (video) {
      const counted = store.participations.filter(
        (p) => p.videoId === videoId && COUNTED_PARTICIPATION_STATUSES.has(p.statusKey)
      ).length;
      video.registeredCount = counted;
      if (video.totalCapacity > 0 && counted >= video.totalCapacity && video.statusKey === "ACTIVE") {
        video.statusKey = "FULL";
      } else if (video.statusKey === "FULL" && !video.manualFull && (video.totalCapacity === 0 || counted < video.totalCapacity)) {
        video.statusKey = "ACTIVE";
      }
    }
  }
}

export function buildOunBaManStatePayload(state, { isAdmin = false, actorUserId = "", nowMs = Date.now() } = {}) {
  const store = ensureOunBaManStore(state, nowMs);
  for (const n of store.needs) recomputeTargetCapacity(store, { needId: n.id });
  for (const v of store.videos) recomputeTargetCapacity(store, { videoId: v.id });

  const comments = store.comments
    .filter((c) => isAdmin || c.visibility !== "HIDDEN")
    .sort((a, b) => (b.createdAtMs || 0) - (a.createdAtMs || 0))
    .map((c) => ({
      ...c,
      // Do not leak private author phone numbers to non-admin users
      authorPhone: isAdmin ? c.authorPhone : "",
    }));

  const needs = store.needs
    .filter((n) => isAdmin || n.statusKey !== "HIDDEN")
    .sort((a, b) => (a.sortOrder ?? 0) - (b.sortOrder ?? 0) || (b.createdAtMs || 0) - (a.createdAtMs || 0))
    .map((n) => {
      const remaining = n.totalCapacity > 0 ? Math.max(0, n.totalCapacity - (n.registeredCount || 0)) : -1;
      return {
        ...n,
        remainingCapacity: remaining,
        isFull: n.statusKey === "FULL" || (n.totalCapacity > 0 && (n.registeredCount || 0) >= n.totalCapacity),
        responsiblePhone: isAdmin ? n.responsiblePhone : "",
      };
    });

  const videos = store.videos
    .filter((v) => isAdmin || v.statusKey !== "HIDDEN")
    .sort((a, b) => (b.publishedAtMs || 0) - (a.publishedAtMs || 0))
    .map((v) => {
      const linkedNeed = v.linkedNeedId ? store.needs.find((n) => n.id === v.linkedNeedId) : null;
      const effectiveCap = v.totalCapacity > 0 ? v.totalCapacity : (linkedNeed?.totalCapacity || 0);
      const effectiveReg = v.totalCapacity > 0 ? (v.registeredCount || 0) : (linkedNeed?.registeredCount || 0);
      const effectiveStatus = linkedNeed && v.totalCapacity === 0 && v.statusKey === "ACTIVE"
        ? linkedNeed.statusKey
        : v.statusKey;
      const remaining = effectiveCap > 0 ? Math.max(0, effectiveCap - effectiveReg) : -1;
      return {
        ...v,
        effectiveTotalCapacity: effectiveCap,
        effectiveRegisteredCount: effectiveReg,
        effectiveRemainingCapacity: remaining,
        effectiveStatusKey: effectiveStatus,
        linkedNeedTitle: linkedNeed?.title || "",
      };
    });

  const participations = isAdmin
    ? [...store.participations].sort((a, b) => (b.createdAtMs || 0) - (a.createdAtMs || 0))
    : actorUserId
      ? store.participations
          .filter((p) => p.applicantUserId && p.applicantUserId === actorUserId)
          .sort((a, b) => (b.createdAtMs || 0) - (a.createdAtMs || 0))
      : [];

  const submittedNeeds = isAdmin
    ? [...store.submittedNeeds]
        .sort((a, b) => (b.createdAtMs || 0) - (a.createdAtMs || 0))
        .map((item) => ({
          ...item,
          applicantContext: buildCityNeedApplicantContext(state, item),
        }))
    : [];

  return {
    config: sanitizeOunBaManConfig(state.portalConfig.oun_ba_man_config),
    comments,
    needs,
    videos,
    participations,
    submittedNeeds,
    totalSubmittedNeedsCount: isAdmin ? store.submittedNeeds.length : 0,
    newSubmittedNeedsCount: isAdmin
      ? store.submittedNeeds.filter((item) => (item.statusKey || "NEW") === "NEW").length
      : 0,
    totalCommentsCount: store.comments.length,
    hiddenCommentsCount: store.comments.filter((c) => c.visibility === "HIDDEN").length,
    updatedAtMs: store.updatedAtMs || nowMs,
  };
}

export function createOunBaManComment(state, payload = {}, { actorUser = null, nowMs = Date.now() } = {}) {
  const store = ensureOunBaManStore(state, nowMs);
  const authorName = cleanText(payload.authorName || actorUser?.displayName || "", 160);
  const authorPhone = normalizePhone(payload.authorPhone || actorUser?.phone || "");
  const title = cleanText(payload.title, 200);
  const statement = cleanText(payload.statement, 3000);
  const idempotencyKey = cleanText(payload.idempotencyKey, 120);

  if (authorName.length < 2) {
    return { ok: false, status: 400, code: "INVALID_AUTHOR", message: "لطفاً نام و نام خانوادگی خود را وارد کنید." };
  }
  if (title.length < 3) {
    return { ok: false, status: 400, code: "INVALID_TITLE", message: "عنوان دیدگاه باید حداقل ۳ کاراکتر باشد." };
  }
  if (statement.length < 5) {
    return { ok: false, status: 400, code: "INVALID_STATEMENT", message: "متن دیدگاه باید حداقل ۵ کاراکتر باشد." };
  }

  // Idempotency & 60s content deduplication guard
  if (idempotencyKey) {
    const existing = store.comments.find((c) => c.idempotencyKey === idempotencyKey);
    if (existing) {
      return { ok: true, status: 200, data: { comment: existing, deduplicated: true } };
    }
  }
  const dup = store.comments.find(
    (c) =>
      nowMs - (c.createdAtMs || 0) < COMMENT_DUPLICATE_WINDOW_MS &&
      c.authorName.toLowerCase() === authorName.toLowerCase() &&
      c.title.toLowerCase() === title.toLowerCase() &&
      c.statement.toLowerCase() === statement.toLowerCase()
  );
  if (dup) {
    return { ok: false, status: 409, code: "DUPLICATE_COMMENT", message: "این دیدگاه به‌تازگی ثبت شده است. لطفاً از ارسال تکراری خودداری کنید." };
  }

  const comment = {
    id: `obmc_${nowMs}_${crypto.randomBytes(3).toString("hex")}`,
    authorUserId: cleanText(actorUser?.userId || actorUser?.id || "", 120),
    authorName,
    authorPhone,
    title,
    statement,
    visibility: "VISIBLE",
    approved: true,
    idempotencyKey,
    createdAtMs: nowMs,
    createdAtText: cleanText(payload.createdAtText, 80) || new Date(nowMs).toISOString().slice(0, 10),
    updatedAtMs: nowMs,
    adminReply: null,
  };
  store.comments.unshift(comment);
  store.updatedAtMs = nowMs;
  syncLegacyPortalConfigMirrors(state, store);
  return { ok: true, status: 201, data: { comment } };
}

export function moderateOunBaManComment(state, commentId, payload = {}, { admin = {}, nowMs = Date.now() } = {}) {
  const store = ensureOunBaManStore(state, nowMs);
  const comment = store.comments.find((c) => c.id === commentId);
  if (!comment) {
    return { ok: false, status: 404, code: "COMMENT_NOT_FOUND", message: "دیدگاه مورد نظر یافت نشد." };
  }
  const action = String(payload.action || "").trim().toLowerCase();
  if (action === "hide") {
    comment.visibility = "HIDDEN";
    comment.approved = false;
  } else if (action === "restore" || action === "show") {
    comment.visibility = "VISIBLE";
    comment.approved = true;
  } else if (action === "reply" || action === "edit_reply") {
    const replyText = cleanText(payload.replyText, 2000);
    if (replyText.length < 2) {
      return { ok: false, status: 400, code: "INVALID_REPLY", message: "متن پاسخ مدیر نمی‌تواند خالی باشد." };
    }
    const existingCreated = comment.adminReply?.createdAtMs || nowMs;
    comment.adminReply = {
      text: replyText,
      adminName: cleanText(admin.displayName || admin.username || "مدیریت پویش اون با من", 160),
      adminUsername: cleanText(admin.username || "", 120),
      createdAtMs: action === "edit_reply" ? existingCreated : nowMs,
      updatedAtMs: nowMs,
    };
  } else if (action === "delete_reply" || action === "remove_reply") {
    comment.adminReply = null;
  } else {
    return { ok: false, status: 400, code: "INVALID_ACTION", message: "عملیات مدیریت دیدگاه معتبر نیست." };
  }
  comment.updatedAtMs = nowMs;
  store.updatedAtMs = nowMs;
  syncLegacyPortalConfigMirrors(state, store);
  return { ok: true, status: 200, data: { comment } };
}

export function deleteOunBaManComment(state, commentId, nowMs = Date.now()) {
  const store = ensureOunBaManStore(state, nowMs);
  const idx = store.comments.findIndex((c) => c.id === commentId);
  if (idx < 0) {
    return { ok: false, status: 404, code: "COMMENT_NOT_FOUND", message: "دیدگاه مورد نظر یافت نشد." };
  }
  const [removed] = store.comments.splice(idx, 1);
  store.updatedAtMs = nowMs;
  syncLegacyPortalConfigMirrors(state, store);
  return { ok: true, status: 200, data: { deletedId: removed.id } };
}

/**
 * Builds real applicant history strictly from verified DB collections for admin review.
 * Never fabricates or guesses data. Returns hasAccount: false for guests.
 */
export function buildCityNeedApplicantContext(state, need) {
  const uid = cleanText(need?.userId || "", 120);
  if (!uid || need?.isGuest) {
    return {
      hasAccount: false,
      userId: "",
      fullName: "",
      phone: "",
      city: "",
      primaryInstrument: "",
      registeredAt: "",
      memberships: [],
      participations: [],
      previousRequests: [],
    };
  }

  const usersObj = state?.users && typeof state.users === "object" ? state.users : {};
  const matchedUser = Object.values(usersObj).find(
    (u) => u && !u.isDeleted && cleanText(u.userId || u.id || "", 120) === uid
  );
  if (!matchedUser) {
    return {
      hasAccount: false,
      userId: uid,
      fullName: "",
      phone: "",
      city: "",
      primaryInstrument: "",
      registeredAt: "",
      memberships: [],
      participations: [],
      previousRequests: [],
    };
  }

  const memberships = [];
  for (const sm of Array.isArray(state.sectionMemberships) ? state.sectionMemberships : []) {
    if (!sm || cleanText(sm.userId, 120) !== uid) continue;
    memberships.push({
      id: cleanText(sm.id, 120),
      type: cleanText(sm.sectionType || "SECTION", 60),
      title: cleanText(sm.sectionTitle || sm.sectionId || sm.subUnit || "عضویت بخش", 160),
      status: cleanText(sm.status || "", 40),
      createdAt: cleanText(sm.createdAt || "", 80),
    });
  }
  for (const om of Array.isArray(state.orgMemberships) ? state.orgMemberships : []) {
    if (!om || cleanText(om.userId, 120) !== uid) continue;
    memberships.push({
      id: cleanText(om.id, 120),
      type: "ORGANIZATION",
      title: cleanText(om.organizationId || om.subUnit || om.trackKey || "عضویت تشکل", 160),
      status: cleanText(om.status || "", 40),
      createdAt: cleanText(om.createdAt || "", 80),
    });
  }
  for (const um of Array.isArray(state.unifiedMembershipRequests) ? state.unifiedMembershipRequests : []) {
    if (!um || cleanText(um.userId, 120) !== uid) continue;
    memberships.push({
      id: cleanText(um.id, 120),
      type: cleanText(um.source || "UNIFIED", 60),
      title: cleanText(um.entitlementKey || um.targetRef || "درخواست عضویت", 160),
      status: cleanText(um.status || "", 40),
      createdAt: cleanText(um.createdAt || "", 80),
    });
  }

  const participations = [];
  const storeParticipations = Array.isArray(state?.ounBaMan?.participations) ? state.ounBaMan.participations : [];
  for (const p of storeParticipations) {
    if (!p || cleanText(p.applicantUserId, 120) !== uid) continue;
    participations.push({
      id: cleanText(p.id, 120),
      type: "OUN_BA_MAN",
      title: cleanText(p.needTitle || p.videoTitle || "پویش آن با من", 160),
      status: cleanText(p.statusKey || "", 40),
      createdAt: cleanText(p.createdAtText || "", 80),
    });
  }
  for (const cr of Array.isArray(state.chairRegistrations) ? state.chairRegistrations : []) {
    if (!cr || cleanText(cr.userId, 120) !== uid) continue;
    participations.push({
      id: cleanText(cr.id, 120),
      type: "CHAIR",
      title: cleanText(cr.proposedTopic || cr.submissionKind || cr.chairId || "کرسی آزاداندیشی", 160),
      status: cleanText(cr.status || "", 40),
      createdAt: cleanText(cr.createdAt || "", 80),
    });
  }

  const previousRequests = [];
  for (const r of Array.isArray(state.requests) ? state.requests : []) {
    if (!r || r.isGuest || cleanText(r.userId, 120) !== uid) continue;
    previousRequests.push({
      id: cleanText(r.id, 120),
      type: cleanText(r.requestType || "REQUEST", 80),
      title: cleanText(r.subject || r.title || r.message || r.requestType || "درخواست", 160),
      status: cleanText(r.status || "", 40),
      createdAt: cleanText(r.createdAt || "", 80),
    });
  }
  const currentNeedId = cleanText(need?.id || "", 120);
  const allSubmittedNeeds = Array.isArray(state?.ounBaMan?.submittedNeeds) ? state.ounBaMan.submittedNeeds : [];
  for (const prevNeed of allSubmittedNeeds) {
    if (!prevNeed || prevNeed.isGuest || cleanText(prevNeed.userId, 120) !== uid) continue;
    if (currentNeedId && cleanText(prevNeed.id, 120) === currentNeedId) continue;
    previousRequests.push({
      id: cleanText(prevNeed.id, 120),
      type: "OUN_BA_MAN_CITY_NEED",
      title: cleanText(prevNeed.title || "نیازمندی موسیقی شهر", 160),
      status: normalizeCityNeedStatus(prevNeed.statusKey, "NEW"),
      createdAt: cleanText(prevNeed.createdAtText || prevNeed.createdAtIso || "", 80),
    });
  }

  const fullName = cleanText(
    matchedUser.fullName ||
      matchedUser.displayName ||
      `${matchedUser.firstName || ""} ${matchedUser.lastName || ""}`.trim(),
    160
  );

  return {
    hasAccount: true,
    userId: uid,
    fullName,
    phone: normalizePhone(matchedUser.phone || ""),
    city: cleanText(matchedUser.city || matchedUser.province || "", 120),
    primaryInstrument: cleanText(matchedUser.primaryInstrument || matchedUser.instrument || "", 120),
    registeredAt: cleanText(matchedUser.createdAt || matchedUser.registeredAt || "", 80),
    memberships: memberships.slice(0, 25),
    participations: participations.slice(0, 25),
    previousRequests: previousRequests.slice(0, 25),
  };
}

export function createOunBaManSubmittedNeed(
  state,
  payload = {},
  { actorUser = null, clientIp = "unknown", rateMap = null, nowMs = Date.now() } = {}
) {
  const store = ensureOunBaManStore(state, nowMs);
  const nowIso = new Date(nowMs).toISOString();
  const actorUserId = cleanText(actorUser?.userId || actorUser?.id || "", 120);
  const isGuest = !actorUserId;

  const rawFirst = cleanText(payload.firstName ?? (isGuest ? "" : actorUser?.firstName || ""), 100);
  const rawLast = cleanText(payload.lastName ?? (isGuest ? "" : actorUser?.lastName || ""), 100);
  const rawPhone = payload.phone ?? (isGuest ? "" : actorUser?.phone || "");
  const normalizedPhone = normalizeIranianMobile(rawPhone);
  const title = cleanText(payload.title, 200);
  const description = cleanText(payload.description, 4000);
  const proposedSolution = cleanText(payload.proposedSolution, 3000);
  const idempotencyKey = cleanText(payload.idempotencyKey, 120);

  if (rawFirst.length < 2 || isPlaceholderFakeName(rawFirst)) {
    return {
      ok: false,
      status: 400,
      code: "INVALID_FIRST_NAME",
      message: "لطفاً نام واقعی خود را وارد کنید.",
    };
  }
  if (rawLast.length < 2 || isPlaceholderFakeName(rawLast)) {
    return {
      ok: false,
      status: 400,
      code: "INVALID_LAST_NAME",
      message: "لطفاً نام خانوادگی واقعی خود را وارد کنید.",
    };
  }
  const combinedName = `${rawFirst} ${rawLast}`.trim();
  if (isPlaceholderFakeName(combinedName)) {
    return {
      ok: false,
      status: 400,
      code: "INVALID_NAME",
      message: "لطفاً نام و نام خانوادگی واقعی خود را وارد کنید.",
    };
  }
  if (!isValidIranianMobile(rawPhone)) {
    return {
      ok: false,
      status: 400,
      code: "INVALID_PHONE",
      message: "لطفاً شماره تماس معتبر (مانند 09123456789) وارد کنید.",
    };
  }
  if (title.length < 3) {
    return {
      ok: false,
      status: 400,
      code: "INVALID_NEED_TITLE",
      message: "عنوان کاستی موسیقی شهر باید حداقل ۳ کاراکتر باشد.",
    };
  }
  if (description.length < 5) {
    return {
      ok: false,
      status: 400,
      code: "INVALID_NEED_DESCRIPTION",
      message: "شرح کاستی باید حداقل ۵ کاراکتر باشد.",
    };
  }

  // Idempotency key deduplication
  if (idempotencyKey) {
    const existingByKey = store.submittedNeeds.find((item) => item.idempotencyKey === idempotencyKey);
    if (existingByKey) {
      return {
        ok: true,
        status: 200,
        data: {
          need: {
            id: existingByKey.id,
            title: existingByKey.title,
            statusKey: existingByKey.statusKey,
            isGuest: existingByKey.isGuest,
            createdAtMs: existingByKey.createdAtMs,
            createdAtIso: existingByKey.createdAtIso,
            createdAtText: existingByKey.createdAtText,
          },
          deduplicated: true,
        },
      };
    }
  }

  // 60s content deduplication per phone + title + description
  const duplicate = store.submittedNeeds.find(
    (item) =>
      nowMs - (item.createdAtMs || 0) < CITY_NEED_DUPLICATE_WINDOW_MS &&
      item.phone === normalizedPhone &&
      item.title.toLowerCase() === title.toLowerCase() &&
      item.description.toLowerCase() === description.toLowerCase()
  );
  if (duplicate) {
    return {
      ok: false,
      status: 409,
      code: "DUPLICATE_CITY_NEED",
      message: "این نیازمندی به‌تازگی ثبت شده است. لطفاً از ارسال تکراری خودداری کنید.",
    };
  }

  // Sliding-window rate limiting per IP & phone
  if (rateMap instanceof Map) {
    const rateKeys = [`ip:${String(clientIp || "unknown").slice(0, 64)}`, `ph:${normalizedPhone}`];
    for (const rk of rateKeys) {
      const timestamps = (rateMap.get(rk) || []).filter((ts) => nowMs - ts < CITY_NEED_RATE_WINDOW_MS);
      if (timestamps.length >= CITY_NEED_RATE_LIMIT) {
        return {
          ok: false,
          status: 429,
          code: "RATE_LIMITED",
          message: "تعداد ارسال‌های شما در دقایق اخیر زیاد بوده است. لطفاً کمی بعد دوباره تلاش کنید.",
        };
      }
      timestamps.push(nowMs);
      rateMap.set(rk, timestamps);
    }
  }

  const record = {
    id: `obmsn_${nowMs}_${crypto.randomBytes(3).toString("hex")}`,
    firstName: rawFirst,
    lastName: rawLast,
    fullName: combinedName,
    phone: normalizedPhone,
    title,
    description,
    proposedSolution,
    userId: actorUserId,
    isGuest,
    statusKey: "NEW",
    adminNotes: "",
    reviewedByAdminId: "",
    reviewedAtMs: 0,
    reviewedAtIso: "",
    statusHistory: [
      {
        statusKey: "NEW",
        note: isGuest ? "ثبت نیازمندی بدون حساب کاربری" : "ثبت نیازمندی با حساب کاربری",
        actorName: combinedName,
        atMs: nowMs,
        atIso: nowIso,
      },
    ],
    idempotencyKey,
    createdAtMs: nowMs,
    createdAtIso: nowIso,
    createdAtText: cleanText(payload.createdAtText, 80) || nowIso.slice(0, 10),
    updatedAtMs: nowMs,
  };

  store.submittedNeeds.unshift(record);
  store.updatedAtMs = nowMs;

  return {
    ok: true,
    status: 201,
    data: {
      need: {
        id: record.id,
        title: record.title,
        statusKey: record.statusKey,
        isGuest: record.isGuest,
        createdAtMs: record.createdAtMs,
        createdAtIso: record.createdAtIso,
        createdAtText: record.createdAtText,
      },
    },
  };
}

export function listOunBaManSubmittedNeeds(
  state,
  { statusKey = "", sortOrder = "desc", nowMs = Date.now() } = {}
) {
  const store = ensureOunBaManStore(state, nowMs);
  const filterStatus = String(statusKey || "").trim().toUpperCase();
  const isAsc = String(sortOrder || "").trim().toLowerCase() === "asc";

  const statusCounts = {};
  for (const st of OUN_BA_MAN_CITY_NEED_STATUSES) statusCounts[st] = 0;
  for (const item of store.submittedNeeds) {
    const st = normalizeCityNeedStatus(item.statusKey, "NEW");
    statusCounts[st] = (statusCounts[st] || 0) + 1;
  }

  const items = store.submittedNeeds
    .filter((item) => {
      if (!filterStatus || filterStatus === "ALL") return true;
      return normalizeCityNeedStatus(item.statusKey, "NEW") === filterStatus;
    })
    .sort((a, b) =>
      isAsc ? (a.createdAtMs || 0) - (b.createdAtMs || 0) : (b.createdAtMs || 0) - (a.createdAtMs || 0)
    )
    .map((item) => ({
      ...item,
      statusKey: normalizeCityNeedStatus(item.statusKey, "NEW"),
      applicantContext: buildCityNeedApplicantContext(state, item),
    }));

  return {
    items,
    totalCount: store.submittedNeeds.length,
    newCount: statusCounts.NEW || 0,
    statusCounts,
  };
}

export function updateOunBaManSubmittedNeed(
  state,
  needId,
  payload = {},
  { admin = {}, nowMs = Date.now() } = {}
) {
  const store = ensureOunBaManStore(state, nowMs);
  const target = store.submittedNeeds.find((item) => item.id === needId);
  if (!target) {
    return { ok: false, status: 404, code: "CITY_NEED_NOT_FOUND", message: "نیازمندی ثبت‌شده یافت نشد." };
  }
  const nowIso = new Date(nowMs).toISOString();
  let nextStatus = normalizeCityNeedStatus(target.statusKey, "NEW");

  if (payload.statusKey !== undefined) {
    const requested = String(payload.statusKey || "").trim().toUpperCase();
    if (!OUN_BA_MAN_CITY_NEED_STATUSES.includes(requested)) {
      return { ok: false, status: 400, code: "INVALID_STATUS", message: "وضعیت انتخاب‌شده معتبر نیست." };
    }
    nextStatus = requested;
  }

  const statusChanged = nextStatus !== target.statusKey;
  const nextNotes = payload.adminNotes !== undefined
    ? cleanText(payload.adminNotes, 3000)
    : (target.adminNotes || "");
  const notesChanged = payload.adminNotes !== undefined && nextNotes !== (target.adminNotes || "");

  target.statusKey = nextStatus;
  target.adminNotes = nextNotes;
  target.reviewedByAdminId = cleanText(admin.username || admin.id || admin.displayName || "admin", 120);
  target.reviewedAtMs = nowMs;
  target.reviewedAtIso = nowIso;
  target.updatedAtMs = nowMs;

  if (!Array.isArray(target.statusHistory)) target.statusHistory = [];
  if (statusChanged || notesChanged) {
    target.statusHistory.push({
      statusKey: nextStatus,
      note: nextNotes || (statusChanged ? `تغییر وضعیت به ${nextStatus}` : "به‌روزرسانی یادداشت مدیر"),
      actorName: cleanText(admin.displayName || admin.username || "مدیریت پویش", 160),
      atMs: nowMs,
      atIso: nowIso,
    });
  }

  store.updatedAtMs = nowMs;
  return {
    ok: true,
    status: 200,
    data: {
      need: {
        ...target,
        applicantContext: buildCityNeedApplicantContext(state, target),
      },
    },
  };
}


export function upsertOunBaManNeed(state, payload = {}, nowMs = Date.now()) {
  const store = ensureOunBaManStore(state, nowMs);
  const title = cleanText(payload.title, 200);
  if (title.length < 3) {
    return { ok: false, status: 400, code: "INVALID_NEED_TITLE", message: "عنوان نیاز یا فرصت باید حداقل ۳ کاراکتر باشد." };
  }
  const incomingId = cleanText(payload.id, 120);
  const existing = incomingId ? store.needs.find((n) => n.id === incomingId) : null;
  const totalCapacity = parseSafeInt(payload.totalCapacity ?? existing?.totalCapacity ?? 0, 0, 0, 100_000);
  const requestedStatus = payload.statusKey !== undefined
    ? normalizeCampaignStatus(payload.statusKey, existing?.statusKey || "ACTIVE")
    : (existing?.statusKey || "ACTIVE");
  const manualFull = requestedStatus === "FULL" && payload.manualFull !== false;

  const need = {
    id: existing?.id || incomingId || `obmn_${nowMs}_${crypto.randomBytes(3).toString("hex")}`,
    title,
    city: cleanText(payload.city ?? existing?.city ?? "کرمانشاه", 120) || "کرمانشاه",
    category: cleanText(payload.category ?? existing?.category ?? "نیازمندی موسیقی", 120),
    description: cleanText(payload.description ?? existing?.description ?? "", 4000),
    requiredSkills: cleanText(payload.requiredSkills ?? existing?.requiredSkills ?? "", 600),
    requiredEquipment: cleanText(payload.requiredEquipment ?? existing?.requiredEquipment ?? "", 600),
    opportunities: cleanText(payload.opportunities ?? existing?.opportunities ?? "", 1200),
    additionalInfo: cleanText(payload.additionalInfo ?? existing?.additionalInfo ?? "", 1500),
    participationRequirements: cleanText(payload.participationRequirements ?? existing?.participationRequirements ?? "", 600),
    contactPhone: normalizePhone(payload.contactPhone ?? existing?.contactPhone ?? ""),
    externalLink: sanitizeSafeHttpUrl(payload.externalLink ?? existing?.externalLink ?? ""),
    imageUrls: Array.isArray(payload.imageUrls)
      ? payload.imageUrls.map(sanitizeSafeHttpUrl).filter(Boolean).slice(0, 6)
      : (existing?.imageUrls || []),
    videoUrl: sanitizeSafeHttpUrl(payload.videoUrl ?? existing?.videoUrl ?? ""),
    isBandRequirement: Boolean(payload.isBandRequirement ?? existing?.isBandRequirement ?? false),
    totalCapacity,
    registeredCount: existing?.registeredCount || 0,
    manualFull,
    statusKey: requestedStatus,
    legacyStatusKey: requestedStatus === "CLOSED" ? "COMPLETED" : "OPEN",
    responsibleUserId: existing?.responsibleUserId || "",
    responsibleName: cleanText(payload.responsibleName ?? existing?.responsibleName ?? "", 160),
    responsiblePhone: normalizePhone(payload.responsiblePhone ?? existing?.responsiblePhone ?? ""),
    acceptanceNote: cleanText(payload.acceptanceNote ?? existing?.acceptanceNote ?? "", 1000),
    adminNotes: cleanText(payload.adminNotes ?? existing?.adminNotes ?? "", 1500),
    sortOrder: Number.isFinite(Number(payload.sortOrder)) ? Number(payload.sortOrder) : (existing?.sortOrder ?? store.needs.length + 1),
    createdAtMs: existing?.createdAtMs || nowMs,
    updatedAtMs: nowMs,
  };

  if (existing) {
    Object.assign(existing, need);
  } else {
    store.needs.unshift(need);
  }
  recomputeTargetCapacity(store, { needId: need.id });
  store.updatedAtMs = nowMs;
  syncLegacyPortalConfigMirrors(state, store);
  return { ok: true, status: existing ? 200 : 201, data: { need: existing || need } };
}

export function patchOunBaManNeed(state, needId, payload = {}, nowMs = Date.now()) {
  const store = ensureOunBaManStore(state, nowMs);
  const existing = store.needs.find((n) => n.id === needId);
  if (!existing) {
    return { ok: false, status: 404, code: "NEED_NOT_FOUND", message: "نیاز یا فرصت مورد نظر یافت نشد." };
  }
  if (payload.title !== undefined) {
    const t = cleanText(payload.title, 200);
    if (t.length < 3) return { ok: false, status: 400, code: "INVALID_NEED_TITLE", message: "عنوان نیاز باید حداقل ۳ کاراکتر باشد." };
    existing.title = t;
  }
  if (payload.city !== undefined) existing.city = cleanText(payload.city, 120) || "کرمانشاه";
  if (payload.category !== undefined) existing.category = cleanText(payload.category, 120);
  if (payload.description !== undefined) existing.description = cleanText(payload.description, 4000);
  if (payload.requiredSkills !== undefined) existing.requiredSkills = cleanText(payload.requiredSkills, 600);
  if (payload.requiredEquipment !== undefined) existing.requiredEquipment = cleanText(payload.requiredEquipment, 600);
  if (payload.opportunities !== undefined) existing.opportunities = cleanText(payload.opportunities, 1200);
  if (payload.additionalInfo !== undefined) existing.additionalInfo = cleanText(payload.additionalInfo, 1500);
  if (payload.participationRequirements !== undefined) existing.participationRequirements = cleanText(payload.participationRequirements, 600);
  if (payload.contactPhone !== undefined) existing.contactPhone = normalizePhone(payload.contactPhone);
  if (payload.externalLink !== undefined) existing.externalLink = sanitizeSafeHttpUrl(payload.externalLink);
  if (payload.videoUrl !== undefined) existing.videoUrl = sanitizeSafeHttpUrl(payload.videoUrl);
  if (Array.isArray(payload.imageUrls)) existing.imageUrls = payload.imageUrls.map(sanitizeSafeHttpUrl).filter(Boolean).slice(0, 6);
  if (payload.isBandRequirement !== undefined) existing.isBandRequirement = Boolean(payload.isBandRequirement);
  if (payload.adminNotes !== undefined) existing.adminNotes = cleanText(payload.adminNotes, 1500);
  if (payload.totalCapacity !== undefined) {
    existing.totalCapacity = parseSafeInt(payload.totalCapacity, existing.totalCapacity, 0, 100_000);
    if (existing.totalCapacity === 0 || existing.totalCapacity > existing.registeredCount) {
      if (payload.statusKey === undefined && existing.statusKey === "FULL") {
        existing.manualFull = false;
        existing.statusKey = "ACTIVE";
      }
    }
  }
  if (payload.statusKey !== undefined) {
    const nextStatus = normalizeCampaignStatus(payload.statusKey, existing.statusKey);
    existing.statusKey = nextStatus;
    existing.manualFull = nextStatus === "FULL";
    existing.legacyStatusKey = nextStatus === "CLOSED" ? "COMPLETED" : "OPEN";
  }
  existing.updatedAtMs = nowMs;
  recomputeTargetCapacity(store, { needId: existing.id });
  store.updatedAtMs = nowMs;
  syncLegacyPortalConfigMirrors(state, store);
  return { ok: true, status: 200, data: { need: existing } };
}

export function deleteOunBaManNeed(state, needId, nowMs = Date.now()) {
  const store = ensureOunBaManStore(state, nowMs);
  const idx = store.needs.findIndex((n) => n.id === needId);
  if (idx < 0) {
    return { ok: false, status: 404, code: "NEED_NOT_FOUND", message: "نیاز یا فرصت مورد نظر یافت نشد." };
  }
  const [removed] = store.needs.splice(idx, 1);
  store.updatedAtMs = nowMs;
  syncLegacyPortalConfigMirrors(state, store);
  return { ok: true, status: 200, data: { deletedId: removed.id } };
}

export function upsertOunBaManVideo(state, payload = {}, { admin = {}, nowMs = Date.now() } = {}) {
  const store = ensureOunBaManStore(state, nowMs);
  const title = cleanText(payload.title, 200);
  const videoUrl = sanitizeSafeHttpUrl(payload.videoUrl);
  if (title.length < 2) {
    return { ok: false, status: 400, code: "INVALID_VIDEO_TITLE", message: "عنوان ویدیو الزامی است." };
  }
  if (!videoUrl) {
    return { ok: false, status: 400, code: "INVALID_VIDEO_URL", message: "نشانی ویدیوی معتبر (HTTP/HTTPS یا فایل بارگذاری‌شده) الزامی است." };
  }
  const incomingId = cleanText(payload.id, 120);
  const existing = incomingId ? store.videos.find((v) => v.id === incomingId) : null;
  const requestedStatus = payload.statusKey !== undefined
    ? normalizeCampaignStatus(payload.statusKey, existing?.statusKey || "ACTIVE")
    : (existing?.statusKey || "ACTIVE");

  const video = {
    id: existing?.id || incomingId || `obmv_${nowMs}_${crypto.randomBytes(3).toString("hex")}`,
    title,
    description: cleanText(payload.description ?? existing?.description ?? "", 4000),
    explanatoryText: cleanText(payload.explanatoryText ?? existing?.explanatoryText ?? "", 2500),
    promoText: cleanText(payload.promoText ?? existing?.promoText ?? "", 1500),
    externalLink: sanitizeSafeHttpUrl(payload.externalLink ?? existing?.externalLink ?? ""),
    contactPhone: normalizePhone(payload.contactPhone ?? existing?.contactPhone ?? ""),
    videoUrl,
    thumbnailUrl: sanitizeSafeHttpUrl(payload.thumbnailUrl ?? existing?.thumbnailUrl ?? ""),
    mediaType: String(payload.mediaType || existing?.mediaType || (videoUrl.includes("aparat.com") ? "APARAT" : "DIRECT_VIDEO")).toUpperCase() === "APARAT"
      ? "APARAT"
      : "DIRECT_VIDEO",
    linkedNeedId: cleanText(payload.linkedNeedId ?? existing?.linkedNeedId ?? "", 120),
    totalCapacity: parseSafeInt(payload.totalCapacity ?? existing?.totalCapacity ?? 0, 0, 0, 100_000),
    registeredCount: existing?.registeredCount || 0,
    manualFull: requestedStatus === "FULL" && payload.manualFull !== false,
    statusKey: requestedStatus,
    authorName: cleanText(existing?.authorName || admin.displayName || admin.username || "مدیریت پویش اون با من", 160),
    publishedAtMs: existing?.publishedAtMs || nowMs,
    updatedAtMs: nowMs,
  };

  if (existing) {
    Object.assign(existing, video);
  } else {
    store.videos.unshift(video);
  }
  recomputeTargetCapacity(store, { videoId: video.id });
  store.updatedAtMs = nowMs;
  return { ok: true, status: existing ? 200 : 201, data: { video: existing || video } };
}

export function patchOunBaManVideo(state, videoId, payload = {}, nowMs = Date.now()) {
  const store = ensureOunBaManStore(state, nowMs);
  const existing = store.videos.find((v) => v.id === videoId);
  if (!existing) {
    return { ok: false, status: 404, code: "VIDEO_NOT_FOUND", message: "ویدیوی مورد نظر یافت نشد." };
  }
  if (payload.title !== undefined) {
    const t = cleanText(payload.title, 200);
    if (t.length < 2) return { ok: false, status: 400, code: "INVALID_VIDEO_TITLE", message: "عنوان ویدیو الزامی است." };
    existing.title = t;
  }
  if (payload.description !== undefined) existing.description = cleanText(payload.description, 4000);
  if (payload.explanatoryText !== undefined) existing.explanatoryText = cleanText(payload.explanatoryText, 2500);
  if (payload.promoText !== undefined) existing.promoText = cleanText(payload.promoText, 1500);
  if (payload.externalLink !== undefined) existing.externalLink = sanitizeSafeHttpUrl(payload.externalLink);
  if (payload.contactPhone !== undefined) existing.contactPhone = normalizePhone(payload.contactPhone);
  if (payload.thumbnailUrl !== undefined) existing.thumbnailUrl = sanitizeSafeHttpUrl(payload.thumbnailUrl);
  if (payload.videoUrl !== undefined) {
    const url = sanitizeSafeHttpUrl(payload.videoUrl);
    if (!url) return { ok: false, status: 400, code: "INVALID_VIDEO_URL", message: "نشانی ویدیو معتبر نیست." };
    existing.videoUrl = url;
  }
  if (payload.linkedNeedId !== undefined) existing.linkedNeedId = cleanText(payload.linkedNeedId, 120);
  if (payload.totalCapacity !== undefined) {
    existing.totalCapacity = parseSafeInt(payload.totalCapacity, existing.totalCapacity, 0, 100_000);
    if (existing.totalCapacity === 0 || existing.totalCapacity > existing.registeredCount) {
      if (payload.statusKey === undefined && existing.statusKey === "FULL") {
        existing.manualFull = false;
        existing.statusKey = "ACTIVE";
      }
    }
  }
  if (payload.statusKey !== undefined) {
    const nextStatus = normalizeCampaignStatus(payload.statusKey, existing.statusKey);
    existing.statusKey = nextStatus;
    existing.manualFull = nextStatus === "FULL";
  }
  existing.updatedAtMs = nowMs;
  recomputeTargetCapacity(store, { videoId: existing.id });
  store.updatedAtMs = nowMs;
  return { ok: true, status: 200, data: { video: existing } };
}

export function deleteOunBaManVideo(state, videoId, nowMs = Date.now()) {
  const store = ensureOunBaManStore(state, nowMs);
  const idx = store.videos.findIndex((v) => v.id === videoId);
  if (idx < 0) {
    return { ok: false, status: 404, code: "VIDEO_NOT_FOUND", message: "ویدیوی مورد نظر یافت نشد." };
  }
  const [removed] = store.videos.splice(idx, 1);
  store.updatedAtMs = nowMs;
  return { ok: true, status: 200, data: { deletedId: removed.id } };
}

/**
 * Atomically submits a participation request with strict synchronous capacity enforcement.
 * Never yields across async ticks between capacity verification and reservation so
 * concurrent requests can never exceed totalCapacity.
 */
export function submitOunBaManParticipation(state, payload = {}, { actorUser = null, nowMs = Date.now() } = {}) {
  const store = ensureOunBaManStore(state, nowMs);
  const applicantName = cleanText(payload.applicantName || actorUser?.displayName || "", 160);
  const phone = normalizePhone(payload.phone || actorUser?.phone || "");
  const city = cleanText(payload.city || "کرمانشاه", 120) || "کرمانشاه";
  const skillOrPlan = cleanText(payload.skillOrPlan || payload.skills || "", 600);
  const message = cleanText(payload.message || payload.notes || "", 2000);
  const idempotencyKey = cleanText(payload.idempotencyKey, 120);
  const videoId = cleanText(payload.videoId, 120);
  let needId = cleanText(payload.needId, 120);

  if (applicantName.length < 2) {
    return { ok: false, status: 400, code: "INVALID_APPLICANT_NAME", message: "نام و نام خانوادگی الزامی است." };
  }
  if (phone.length < 8) {
    return { ok: false, status: 400, code: "INVALID_PHONE", message: "شماره تماس معتبر وارد کنید." };
  }

  if (idempotencyKey) {
    const existingByKey = store.participations.find((p) => p.idempotencyKey === idempotencyKey);
    if (existingByKey) {
      return { ok: true, status: 200, data: { participation: existingByKey, deduplicated: true } };
    }
  }

  const video = videoId ? store.videos.find((v) => v.id === videoId) : null;
  if (videoId && !video) {
    return { ok: false, status: 404, code: "VIDEO_NOT_FOUND", message: "ویدیوی انتخاب‌شده یافت نشد." };
  }
  if (!needId && video?.linkedNeedId) needId = video.linkedNeedId;
  const need = needId ? store.needs.find((n) => n.id === needId) : null;
  if (needId && !need) {
    return { ok: false, status: 404, code: "NEED_NOT_FOUND", message: "نیازمندی انتخاب‌شده یافت نشد." };
  }

  // Recompute counts synchronously before checking status/capacity
  if (need) recomputeTargetCapacity(store, { needId: need.id });
  if (video) recomputeTargetCapacity(store, { videoId: video.id });

  // Validate availability on video (if provided) and need (if provided)
  for (const [label, target] of [["ویدیو", video], ["نیازمندی", need]]) {
    if (!target) continue;
    if (target.statusKey === "HIDDEN") {
      return { ok: false, status: 404, code: "TARGET_HIDDEN", message: `این ${label} در حال حاضر در دسترس نیست.` };
    }
    if (target.statusKey === "PAUSED") {
      return { ok: false, status: 409, code: "CAMPAIGN_PAUSED", message: `پذیرش مشارکت برای این ${label} موقتاً متوقف شده است.` };
    }
    if (target.statusKey === "CLOSED") {
      return { ok: false, status: 409, code: "CAMPAIGN_CLOSED", message: `مهلت مشارکت در این ${label} به پایان رسیده است.` };
    }
    if (target.statusKey === "FULL" || (target.totalCapacity > 0 && (target.registeredCount || 0) >= target.totalCapacity)) {
      return { ok: false, status: 409, code: "CAPACITY_FULL", message: "ظرفیت تکمیل است" };
    }
  }

  // Prevent duplicate active participation for same phone/user on same target
  const actorId = cleanText(actorUser?.userId || actorUser?.id || "", 120);
  const targetType = video ? "VIDEO" : (need ? "NEED" : "CAMPAIGN");
  const duplicate = store.participations.find((p) => {
    if (!COUNTED_PARTICIPATION_STATUSES.has(p.statusKey)) return false;
    const sameTarget = (video && p.videoId === video.id) || (need && p.needId === need.id && (!video || !p.videoId));
    if (!sameTarget) return false;
    const samePhone = p.phone && phone && p.phone === phone;
    const sameUser = actorId && p.applicantUserId && p.applicantUserId === actorId;
    return samePhone || sameUser;
  });
  if (duplicate) {
    return {
      ok: false,
      status: 409,
      code: "DUPLICATE_PARTICIPATION",
      message: "درخواست مشارکت شما برای این مورد قبلاً ثبت شده است.",
    };
  }

  const participation = {
    id: `obmp_${nowMs}_${crypto.randomBytes(3).toString("hex")}`,
    targetType,
    needId: need?.id || "",
    needTitle: need?.title || "",
    videoId: video?.id || "",
    videoTitle: video?.title || "",
    applicantUserId: actorId,
    applicantName,
    phone,
    city,
    skillOrPlan,
    message,
    statusKey: "PENDING",
    adminNotes: "",
    idempotencyKey,
    createdAtMs: nowMs,
    createdAtText: cleanText(payload.createdAtText, 80) || new Date(nowMs).toISOString().slice(0, 10),
    updatedAtMs: nowMs,
  };
  store.participations.unshift(participation);

  // Atomically update counts & flip status to FULL when capacity is reached (preserving all content!)
  if (need) {
    recomputeTargetCapacity(store, { needId: need.id });
    if (!need.responsibleName) {
      need.responsibleName = applicantName;
      need.responsiblePhone = phone;
      need.responsibleUserId = actorId;
    }
  }
  if (video) {
    recomputeTargetCapacity(store, { videoId: video.id });
  }

  store.updatedAtMs = nowMs;
  syncLegacyPortalConfigMirrors(state, store);
  return {
    ok: true,
    status: 201,
    data: {
      participation,
      need: need || null,
      video: video || null,
    },
  };
}

export function updateOunBaManParticipation(state, participationId, payload = {}, nowMs = Date.now()) {
  const store = ensureOunBaManStore(state, nowMs);
  const existing = store.participations.find((p) => p.id === participationId);
  if (!existing) {
    return { ok: false, status: 404, code: "PARTICIPATION_NOT_FOUND", message: "درخواست مشارکت مورد نظر یافت نشد." };
  }
  if (payload.statusKey !== undefined) {
    existing.statusKey = normalizeParticipationStatus(payload.statusKey, existing.statusKey);
  }
  if (payload.adminNotes !== undefined) {
    existing.adminNotes = cleanText(payload.adminNotes, 1500);
  }
  existing.updatedAtMs = nowMs;
  recomputeTargetCapacity(store, { needId: existing.needId, videoId: existing.videoId });
  store.updatedAtMs = nowMs;
  syncLegacyPortalConfigMirrors(state, store);
  return { ok: true, status: 200, data: { participation: existing } };
}

export function deleteOunBaManParticipation(state, participationId, nowMs = Date.now()) {
  const store = ensureOunBaManStore(state, nowMs);
  const idx = store.participations.findIndex((p) => p.id === participationId);
  if (idx < 0) {
    return { ok: false, status: 404, code: "PARTICIPATION_NOT_FOUND", message: "درخواست مشارکت مورد نظر یافت نشد." };
  }
  const [removed] = store.participations.splice(idx, 1);
  recomputeTargetCapacity(store, { needId: removed.needId, videoId: removed.videoId });
  store.updatedAtMs = nowMs;
  syncLegacyPortalConfigMirrors(state, store);
  return { ok: true, status: 200, data: { deletedId: removed.id } };
}
