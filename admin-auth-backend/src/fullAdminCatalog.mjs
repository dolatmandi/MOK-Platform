/**
 * MOK Full Admin Control Catalog, Full-Option Page CMS, Live Store KPIs,
 * and Single-Source-of-Truth Central All Requests Aggregator.
 *
 * Design guarantees:
 * - Zero duplicate request storage: central requests are aggregated live from
 *   authoritative store collections and mutations update the original record.
 * - Backward-compatible: preserves all existing store keys and records.
 * - Shared IDs: `music_clinic` (under both Clubs & Programs) and
 *   `feedback_suggestions` (under both Feedback & Community/News/Feedback)
 *   resolve to a single canonical key and dataset.
 */

export const FULL_ADMIN_SECTIONS = Object.freeze([
  {
    key: "CLUBS_COLLECTIONS",
    titleFa: "باشگاه‌ها و مجموعه‌ها",
    iconKey: "GROUPS",
    requiredPermission: "PAGES",
    subBranches: Object.freeze([
      { key: "ensembles_water", groupFa: "گروه‌نوازی", titleFa: "گروه‌نوازی — Water (آب)", legacyTileKey: "MEMBERS_CRM", sectionKey: "ENSEMBLES", subFilter: "WATER" },
      { key: "ensembles_crust", groupFa: "گروه‌نوازی", titleFa: "گروه‌نوازی — Crust (پوسته)", legacyTileKey: "MEMBERS_CRM", sectionKey: "ENSEMBLES", subFilter: "CRUST" },
      { key: "ensembles_mantle", groupFa: "گروه‌نوازی", titleFa: "گروه‌نوازی — Mantle (گوشته)", legacyTileKey: "MEMBERS_CRM", sectionKey: "ENSEMBLES", subFilter: "MANTLE" },
      { key: "ensembles_core", groupFa: "گروه‌نوازی", titleFa: "گروه‌نوازی — Core (هسته)", legacyTileKey: "MEMBERS_CRM", sectionKey: "ENSEMBLES", subFilter: "CORE" },
      { key: "music_exhibitions", groupFa: "نمایشگاه‌ها", titleFa: "نمایشگاه‌های موسیقی", legacyTileKey: "VENUES", sectionKey: "EXHIBITIONS", subFilter: "" },
      { key: "org_student_school", groupFa: "تشکل‌ها", titleFa: "تشکل‌های دانش‌آموزی", legacyTileKey: "BTMO_STRUCTURE", sectionKey: "ORGANIZATIONS", subFilter: "org_student_school" },
      { key: "org_university_student", groupFa: "تشکل‌ها", titleFa: "تشکل‌های دانشجویی", legacyTileKey: "BTMO_STRUCTURE", sectionKey: "ORGANIZATIONS", subFilter: "org_university_student" },
      { key: "org_civic", groupFa: "تشکل‌ها", titleFa: "تشکل‌های شهروندی", legacyTileKey: "BTMO_STRUCTURE", sectionKey: "ORGANIZATIONS", subFilter: "org_civic" },
      { key: "org_musicians", groupFa: "تشکل‌ها", titleFa: "نوازندگان آزاد", legacyTileKey: "BTMO_STRUCTURE", sectionKey: "ORGANIZATIONS", subFilter: "org_musicians" },
      { key: "org_external_musicians", groupFa: "تشکل‌ها", titleFa: "موزیسین‌های خارج از مجموعه", legacyTileKey: "BTMO_STRUCTURE", sectionKey: "ORGANIZATIONS", subFilter: "org_external_musicians" },
      { key: "base_ambassador", groupFa: "پایگاه‌ها", titleFa: "پورتال سفیران", legacyTileKey: "BTMO_MANAGEMENT", sectionKey: "BASES", subFilter: "AMBASSADOR_PORTAL" },
      { key: "base_golden_angels", groupFa: "پایگاه‌ها", titleFa: "Golden Angels", legacyTileKey: "BTMO_MANAGEMENT", sectionKey: "BASES", subFilter: "GOLDEN_ANGELS_PORTAL" },
      { key: "base_atlas", groupFa: "پایگاه‌ها", titleFa: "پورتال Atlas", legacyTileKey: "BTMO_MANAGEMENT", sectionKey: "BASES", subFilter: "ATLAS_PORTAL" },
      { key: "music_clinic", groupFa: "کلینیک موسیقی", titleFa: "کلینیک موسیقی", legacyTileKey: "MEMBERS_CRM", sectionKey: "MUSIC_CLINIC", subFilter: "", sharedFrom: "SHARED_CLINIC" },
    ]),
  },
  {
    key: "PROGRAMS",
    titleFa: "برنامه‌ها",
    iconKey: "EVENT",
    requiredPermission: "EVENTS",
    subBranches: Object.freeze([
      { key: "events_hub", groupFa: "رویدادها", titleFa: "همه رویدادها و تقویم", legacyTileKey: "EVENTS", sectionKey: "EVENTS", subFilter: "" },
      { key: "event_chairs", groupFa: "رویدادها", titleFa: "کرسی‌های آزاداندیشی", legacyTileKey: "EVENTS", sectionKey: "EVENTS", subFilter: "FREE_THINKING_CHAIRS" },
      { key: "event_oun_ba_man", groupFa: "رویدادها", titleFa: "پویش اون با من / محله و کاستی شهر", legacyTileKey: "EVENTS", sectionKey: "EVENTS", subFilter: "OUN_BA_MAN" },
      { key: "event_no_winner", groupFa: "رویدادها", titleFa: "مسابقه بی‌برنده", legacyTileKey: "EVENTS", sectionKey: "EVENTS", subFilter: "NO_WINNER_CONTEST" },
      { key: "event_panjereh", groupFa: "رویدادها", titleFa: "رویداد پنجره", legacyTileKey: "EVENTS", sectionKey: "EVENTS", subFilter: "PANJEREH" },
      { key: "event_music_nights", groupFa: "رویدادها", titleFa: "شب‌های موسیقی", legacyTileKey: "EVENTS", sectionKey: "EVENTS", subFilter: "MUSIC_NIGHTS" },
      { key: "campaigns_hub", groupFa: "پویش‌ها", titleFa: "مدیریت پویش‌ها", legacyTileKey: "EVENTS", sectionKey: "CAMPAIGNS", subFilter: "" },
      { key: "city_needs_hub", groupFa: "محله", titleFa: "کاستی موسیقی شهر (محله)", legacyTileKey: "EVENTS", sectionKey: "CITY_NEEDS", subFilter: "" },
      { key: "workshops", groupFa: "کارگاه‌ها", titleFa: "مدیریت کارگاه‌های عمومی و اختصاصی", legacyTileKey: "EVENTS", sectionKey: "WORKSHOPS", subFilter: "" },
      { key: "workshops_public", groupFa: "کارگاه‌ها", titleFa: "کارگاه‌های عمومی", legacyTileKey: "EVENTS", sectionKey: "WORKSHOPS", subFilter: "PUBLIC" },
      { key: "workshops_exclusive", groupFa: "کارگاه‌ها", titleFa: "کارگاه‌های اختصاصی", legacyTileKey: "EVENTS", sectionKey: "WORKSHOPS", subFilter: "EXCLUSIVE" },
      { key: "art_music", groupFa: "آرک موزیک", titleFa: "آرک موزیک", legacyTileKey: "MEDIA", sectionKey: "ART_MUSIC", subFilter: "" },
      { key: "music_clinic", groupFa: "کلینیک موسیقی", titleFa: "کلینیک موسیقی (مشترک)", legacyTileKey: "MEMBERS_CRM", sectionKey: "MUSIC_CLINIC", subFilter: "", sharedFrom: "SHARED_CLINIC" },
    ]),
  },
  {
    key: "FEEDBACK_SUGGESTIONS",
    titleFa: "انتقادات و پیشنهادات",
    iconKey: "LIGHTBULB",
    requiredPermission: "REQUESTS",
    subBranches: Object.freeze([
      { key: "feedback_criticisms", groupFa: "بازخورد", titleFa: "انتقادات دریافتی", legacyTileKey: "SUGGESTIONS", sectionKey: "FEEDBACK", subFilter: "CRITICISM" },
      { key: "feedback_suggestions", groupFa: "بازخورد", titleFa: "پیشنهادات دریافتی", legacyTileKey: "SUGGESTIONS", sectionKey: "FEEDBACK", subFilter: "SUGGESTION" },
    ]),
  },
  {
    key: "HOUSES_HALL",
    titleFa: "تالار و سرای نوازندگان (خانه‌ها)",
    iconKey: "APARTMENT",
    requiredPermission: "PAGES",
    subBranches: Object.freeze([
      { key: "hall_main", groupFa: "تالار", titleFa: "مدیریت تالار", legacyTileKey: "UNIFIED_ADMIN_CENTER", sectionKey: "HALLS", subFilter: "" },
      { key: "house_violin", groupFa: "خانه‌ها", titleFa: "خانه ویولن", legacyTileKey: "SPACE_SUBSCRIPTIONS", sectionKey: "HOUSES", subFilter: "house_violin" },
      { key: "house_piano", groupFa: "خانه‌ها", titleFa: "خانه پیانو", legacyTileKey: "SPACE_SUBSCRIPTIONS", sectionKey: "HOUSES", subFilter: "house_piano" },
      { key: "house_guitar", groupFa: "خانه‌ها", titleFa: "خانه گیتار", legacyTileKey: "SPACE_SUBSCRIPTIONS", sectionKey: "HOUSES", subFilter: "house_guitar" },
      { key: "house_flute", groupFa: "خانه‌ها", titleFa: "خانه فلوت", legacyTileKey: "SPACE_SUBSCRIPTIONS", sectionKey: "HOUSES", subFilter: "house_flute" },
      { key: "house_santoor", groupFa: "خانه‌ها", titleFa: "خانه سنتور", legacyTileKey: "SPACE_SUBSCRIPTIONS", sectionKey: "HOUSES", subFilter: "house_santoor" },
      { key: "house_vocals", groupFa: "خانه‌ها", titleFa: "خانه آواز", legacyTileKey: "SPACE_SUBSCRIPTIONS", sectionKey: "HOUSES", subFilter: "house_vocals" },
      { key: "house_singers", groupFa: "خانه‌ها", titleFa: "خانه خوانندگان", legacyTileKey: "SPACE_SUBSCRIPTIONS", sectionKey: "HOUSES", subFilter: "house_singers" },
      { key: "house_tar_setar", groupFa: "خانه‌ها", titleFa: "خانه تار و سه‌تار", legacyTileKey: "SPACE_SUBSCRIPTIONS", sectionKey: "HOUSES", subFilter: "house_tar_setar" },
      { key: "house_daf", groupFa: "خانه‌ها", titleFa: "خانه دف", legacyTileKey: "SPACE_SUBSCRIPTIONS", sectionKey: "HOUSES", subFilter: "house_daf" },
      { key: "house_percussion", groupFa: "خانه‌ها", titleFa: "خانه سازهای کوبه‌ای", legacyTileKey: "SPACE_SUBSCRIPTIONS", sectionKey: "HOUSES", subFilter: "house_percussion" },
    ]),
  },
  {
    key: "CLUBS",
    titleFa: "کلوب‌ها",
    iconKey: "HUB",
    requiredPermission: "PAGES",
    subBranches: Object.freeze([
      { key: "club_traditional", groupFa: "کلوب", titleFa: "کلوب سنتی", legacyTileKey: "SPACE_SUBSCRIPTIONS", sectionKey: "CLUBS", subFilter: "club_traditional" },
      { key: "club_pop", groupFa: "کلوب", titleFa: "کلوب پاپ", legacyTileKey: "SPACE_SUBSCRIPTIONS", sectionKey: "CLUBS", subFilter: "club_pop" },
      { key: "club_rock", groupFa: "کلوب", titleFa: "کلوب راک", legacyTileKey: "SPACE_SUBSCRIPTIONS", sectionKey: "CLUBS", subFilter: "club_rock" },
      { key: "club_classic", groupFa: "کلوب", titleFa: "کلوب کلاسیک", legacyTileKey: "SPACE_SUBSCRIPTIONS", sectionKey: "CLUBS", subFilter: "club_classic" },
      { key: "club_fusion", groupFa: "کلوب", titleFa: "کلوب تلفیقی", legacyTileKey: "SPACE_SUBSCRIPTIONS", sectionKey: "CLUBS", subFilter: "club_fusion" },
      { key: "club_folk", groupFa: "کلوب", titleFa: "کلوب محلی", legacyTileKey: "SPACE_SUBSCRIPTIONS", sectionKey: "CLUBS", subFilter: "club_folk" },
    ]),
  },
  {
    key: "SPECIALIZED_CLUBS",
    titleFa: "باشگاه‌های تخصصی",
    iconKey: "STARS",
    requiredPermission: "PAGES",
    subBranches: Object.freeze([
      { key: "spec_club_pop", groupFa: "باشگاه تخصصی", titleFa: "باشگاه تخصصی پاپ", legacyTileKey: "UNIFIED_ADMIN_CENTER", sectionKey: "SPECIALIZED_CLUBS", subFilter: "pop" },
      { key: "spec_club_rock", groupFa: "باشگاه تخصصی", titleFa: "باشگاه تخصصی راک", legacyTileKey: "UNIFIED_ADMIN_CENTER", sectionKey: "SPECIALIZED_CLUBS", subFilter: "rock" },
      { key: "spec_club_classic", groupFa: "باشگاه تخصصی", titleFa: "باشگاه تخصصی کلاسیک", legacyTileKey: "UNIFIED_ADMIN_CENTER", sectionKey: "SPECIALIZED_CLUBS", subFilter: "classic" },
      { key: "spec_club_traditional", groupFa: "باشگاه تخصصی", titleFa: "باشگاه تخصصی سنتی", legacyTileKey: "UNIFIED_ADMIN_CENTER", sectionKey: "SPECIALIZED_CLUBS", subFilter: "traditional" },
      { key: "spec_club_folk", groupFa: "باشگاه تخصصی", titleFa: "باشگاه تخصصی محلی", legacyTileKey: "UNIFIED_ADMIN_CENTER", sectionKey: "SPECIALIZED_CLUBS", subFilter: "folk" },
      { key: "spec_club_fusion", groupFa: "باشگاه تخصصی", titleFa: "باشگاه تخصصی تلفیقی", legacyTileKey: "UNIFIED_ADMIN_CENTER", sectionKey: "SPECIALIZED_CLUBS", subFilter: "fusion" },
    ]),
  },
  {
    key: "COMMUNITY_NEWS_FEEDBACK",
    titleFa: "تالار، اخبار، پیشنهادات و انتقادات",
    iconKey: "FORUM",
    requiredPermission: "PAGES",
    subBranches: Object.freeze([
      { key: "forum_hub", groupFa: "تالار", titleFa: "مدیریت تالار و گفت‌وگو", legacyTileKey: "CHAT_OVERSIGHT", sectionKey: "FORUM", subFilter: "" },
      { key: "news_hub", groupFa: "اخبار", titleFa: "مدیریت اخبار و اطلاعیه‌ها", legacyTileKey: "NEWS", sectionKey: "NEWS", subFilter: "" },
      { key: "feedback_suggestions", groupFa: "بازخورد", titleFa: "پیشنهادات و انتقادات (مشترک)", legacyTileKey: "SUGGESTIONS", sectionKey: "FEEDBACK", subFilter: "", sharedFrom: "SHARED_FEEDBACK" },
    ]),
  },
  {
    key: "ALL_REQUESTS",
    titleFa: "مدیریت تمامی درخواست‌ها (All Requests)",
    iconKey: "LIST_ALT",
    requiredPermission: "REQUESTS",
    subBranches: Object.freeze([
      { key: "all_requests_hub", groupFa: "مرکز درخواست‌ها", titleFa: "همه درخواست‌ها", legacyTileKey: "CENTRAL_ALL_REQUESTS", sectionKey: "ALL", subFilter: "" },
    ]),
  },
]);

export const CENTRAL_REQUEST_SECTIONS = Object.freeze([
  { key: "ALL", titleFa: "همه بخش‌ها" },
  { key: "ENSEMBLES", titleFa: "گروه‌نوازی (عضویت و تمدید)" },
  { key: "EVENTS", titleFa: "رویدادها" },
  { key: "CAMPAIGNS", titleFa: "پویش‌ها" },
  { key: "CITY_NEEDS", titleFa: "محله / کاستی موسیقی شهر" },
  { key: "WORKSHOPS", titleFa: "کارگاه‌های عمومی و اختصاصی" },
  { key: "ART_MUSIC", titleFa: "آرک موزیک" },
  { key: "EXHIBITIONS", titleFa: "نمایشگاه‌های موسیقی" },
  { key: "ORGANIZATIONS", titleFa: "تشکل‌ها" },
  { key: "BASES", titleFa: "پایگاه‌ها (سفیران، انجلز، اطلس)" },
  { key: "MUSIC_CLINIC", titleFa: "کلینیک موسیقی" },
  { key: "HOUSES", titleFa: "خانه‌های تخصصی" },
  { key: "HALLS", titleFa: "تالار" },
  { key: "CLUBS", titleFa: "کلوب‌ها" },
  { key: "SPECIALIZED_CLUBS", titleFa: "باشگاه‌های تخصصی" },
  { key: "FEEDBACK", titleFa: "انتقادات و پیشنهادات" },
  { key: "GENERAL", titleFa: "درخواست‌ها و تیکت‌های عمومی" },
]);

export function findSubBranchByKey(pageKey) {
  const clean = String(pageKey || "").trim();
  for (const sec of FULL_ADMIN_SECTIONS) {
    for (const sub of sec.subBranches) {
      if (sub.key === clean) return { section: sec, subBranch: sub };
    }
  }
  return null;
}

export function isValidPageCmsKey(pageKey) {
  const clean = String(pageKey || "").trim();
  if (!clean) return false;
  if (findSubBranchByKey(clean)) return true;
  return /^[a-z0-9][a-z0-9_-]{1,79}$/i.test(clean);
}

function isSafeUrlOrEmpty(raw) {
  const s = String(raw || "").trim();
  if (!s) return "";
  if (s.startsWith("/")) return s;
  try {
    const u = new URL(s);
    if (u.protocol === "http:" || u.protocol === "https:") return s;
  } catch {
    return "";
  }
  return "";
}

function str(v, max = 4000) {
  return String(v ?? "").trim().slice(0, max);
}

export function ensureFullAdminState(state) {
  if (!state.pageCmsConfigs || typeof state.pageCmsConfigs !== "object" || Array.isArray(state.pageCmsConfigs)) {
    state.pageCmsConfigs = {};
  }
  if (!Array.isArray(state.centralRequestAuditLogs)) {
    state.centralRequestAuditLogs = [];
  }
  return state;
}

export function sanitizePageCmsConfig(pageKey, raw = {}, updatedBy = "", nowMs = Date.now()) {
  const cleanKey = str(pageKey, 80);
  const meta = findSubBranchByKey(cleanKey);
  const rawButtons = raw.buttonLabels && typeof raw.buttonLabels === "object" && !Array.isArray(raw.buttonLabels)
    ? raw.buttonLabels
    : {};
  const buttonLabels = {};
  for (const [k, v] of Object.entries(rawButtons)) {
    const ck = str(k, 60);
    if (ck) buttonLabels[ck] = str(v, 140);
  }
  const sectionOrder = Array.isArray(raw.sectionOrder)
    ? raw.sectionOrder.map((x) => str(x, 60)).filter(Boolean).slice(0, 40)
    : [];
  const disabledSections = Array.isArray(raw.disabledSections)
    ? raw.disabledSections.map((x) => str(x, 60)).filter(Boolean).slice(0, 40)
    : [];
  const mediaUrls = Array.isArray(raw.mediaUrls)
    ? raw.mediaUrls.map((x) => isSafeUrlOrEmpty(x)).filter(Boolean).slice(0, 30)
    : [];
  const cards = Array.isArray(raw.cards)
    ? raw.cards
        .filter((c) => c && typeof c === "object")
        .map((c, idx) => ({
          id: str(c.id, 80) || `card_${idx + 1}`,
          title: str(c.title, 200),
          subtitle: str(c.subtitle, 240),
          body: str(c.body, 3000),
          imageUrl: isSafeUrlOrEmpty(c.imageUrl),
          actionLabel: str(c.actionLabel, 120),
          actionUrl: isSafeUrlOrEmpty(c.actionUrl),
          order: Number.isFinite(Number(c.order)) ? Math.round(Number(c.order)) : idx,
          active: c.active !== false,
        }))
        .sort((a, b) => a.order - b.order)
        .slice(0, 60)
    : [];
  const formFields = Array.isArray(raw.formFields)
    ? raw.formFields
        .filter((f) => f && typeof f === "object")
        .map((f, idx) => ({
          key: str(f.key, 60) || `field_${idx + 1}`,
          label: str(f.label, 160),
          fieldType: ["TEXT", "TEXTAREA", "PHONE", "NUMBER", "SELECT", "DATE"].includes(String(f.fieldType || "").toUpperCase())
            ? String(f.fieldType).toUpperCase()
            : "TEXT",
          placeholder: str(f.placeholder, 200),
          required: f.required === true,
          enabled: f.enabled !== false,
          options: Array.isArray(f.options) ? f.options.map((o) => str(o, 100)).filter(Boolean).slice(0, 20) : [],
          order: Number.isFinite(Number(f.order)) ? Math.round(Number(f.order)) : idx,
        }))
        .sort((a, b) => a.order - b.order)
        .slice(0, 40)
    : [];
  const rawMeta = raw.extraMeta && typeof raw.extraMeta === "object" && !Array.isArray(raw.extraMeta) ? raw.extraMeta : {};
  const extraMeta = {};
  for (const [k, v] of Object.entries(rawMeta)) {
    const ck = str(k, 60);
    if (ck) extraMeta[ck] = str(v, 500);
  }
  return {
    pageKey: cleanKey,
    sectionKey: str(raw.sectionKey, 60) || meta?.subBranch?.sectionKey || "",
    pageTitle: str(raw.pageTitle, 240) || meta?.subBranch?.titleFa || cleanKey,
    subtitle: str(raw.subtitle, 300),
    description: str(raw.description, 4000),
    announcementText: str(raw.announcementText, 1000),
    imageUrl: isSafeUrlOrEmpty(raw.imageUrl),
    mediaUrls,
    buttonLabels,
    sectionOrder,
    disabledSections,
    cards,
    formFields,
    extraMeta,
    published: raw.published !== false,
    active: raw.active !== false,
    updatedAtMs: nowMs,
    updatedAt: new Date(nowMs).toISOString(),
    updatedBy: str(updatedBy, 120),
  };
}

function normalizeStatus(raw) {
  const s = String(raw || "").trim().toUpperCase();
  if (["NEW", "PENDING", "OPEN", "SUBMITTED"].includes(s)) return "NEW";
  if (["REVIEWING", "REVIEWED", "IN_REVIEW", "RENEWAL_PENDING", "NEEDS_INFO"].includes(s)) return "REVIEWING";
  if (["APPROVED", "ACTIVE", "ACCEPTED"].includes(s)) return "APPROVED";
  if (["REJECTED", "DECLINED", "DENIED"].includes(s)) return "REJECTED";
  if (["COMPLETED", "RESOLVED", "CLOSED", "DONE"].includes(s)) return "COMPLETED";
  if (["ARCHIVED", "SUSPENDED", "REVOKED", "EXPIRED"].includes(s)) return "ARCHIVED";
  return "NEW";
}

function toTimestampMs(val) {
  if (typeof val === "number" && Number.isFinite(val) && val > 0) return val;
  const parsed = Date.parse(String(val || ""));
  return Number.isNaN(parsed) ? 0 : parsed;
}

function normDigits(v) {
  return String(v || "")
    .replace(/[۰-۹]/g, (d) => String(d.charCodeAt(0) - 0x06f0))
    .replace(/[٠-٩]/g, (d) => String(d.charCodeAt(0) - 0x0660))
    .replace(/[^\d+]/g, "");
}

function splitFullName(fullName, firstName = "", lastName = "") {
  const f = str(firstName, 100);
  const l = str(lastName, 100);
  if (f || l) return { firstName: f, lastName: l, fullName: `${f} ${l}`.trim() };
  const parts = str(fullName, 200).split(/\s+/).filter(Boolean);
  if (parts.length >= 2) {
    return { firstName: parts[0], lastName: parts.slice(1).join(" "), fullName: parts.join(" ") };
  }
  return { firstName: parts[0] || "", lastName: "", fullName: parts.join(" ") };
}

function mapPortalRequestToSection(r) {
  const t = String(r.requestType || "").toUpperCase();
  const target = String(r.targetTitle || "").toLowerCase();
  const combined = `${t} ${target} ${String(r.description || "").toLowerCase()}`;
  if (t.includes("WORKSHOP") || combined.includes("کارگاه")) return { sectionKey: "WORKSHOPS", subBranchKey: "workshops", requestKind: "WORKSHOP" };
  if (t.includes("ART_MUSIC") || t.includes("ARC_MUSIC") || combined.includes("آرک موزیک") || combined.includes("آرت موزیک")) return { sectionKey: "ART_MUSIC", subBranchKey: "art_music", requestKind: "ARC_MUSIC" };
  if (t.includes("EXHIBITION") || combined.includes("نمایشگاه")) return { sectionKey: "EXHIBITIONS", subBranchKey: "music_exhibitions", requestKind: "EXHIBITION" };
  if (t.includes("CLINIC") || combined.includes("کلینیک")) return { sectionKey: "MUSIC_CLINIC", subBranchKey: "music_clinic", requestKind: "CLINIC" };
  if (t.includes("PANJEREH") || combined.includes("پنجره")) return { sectionKey: "EVENTS", subBranchKey: "event_panjereh", requestKind: "EVENT" };
  if (t.includes("NO_WINNER") || t.includes("BI_BARANDE") || combined.includes("بی‌برنده") || combined.includes("بی برنده")) return { sectionKey: "EVENTS", subBranchKey: "event_no_winner", requestKind: "EVENT" };
  if (t.includes("MUSIC_NIGHT") || combined.includes("شب‌های موسیقی") || combined.includes("شب های موسیقی")) return { sectionKey: "EVENTS", subBranchKey: "event_music_nights", requestKind: "EVENT" };
  if (t.includes("CHAIR") || t.includes("DEBATE") || combined.includes("آزاداندیشی")) return { sectionKey: "EVENTS", subBranchKey: "event_chairs", requestKind: "EVENT" };
  if (t.includes("OUN_BA_MAN") || t.includes("CAMPAIGN") || combined.includes("اون با من") || combined.includes("اون با مهر")) return { sectionKey: "EVENTS", subBranchKey: "event_oun_ba_man", requestKind: "EVENT" };
  if (t.includes("EVENT") || t.includes("PERFORMANCE")) return { sectionKey: "EVENTS", subBranchKey: "events_hub", requestKind: "PERFORMANCE" };
  if (t.includes("BAND") || t.includes("ENSEMBLE") || combined.includes("گروه‌نوازی")) return { sectionKey: "ENSEMBLES", subBranchKey: str(r.targetRef || r.ensemblePathId, 80), requestKind: "ENSEMBLE" };
  if (t.includes("AMBASSADOR") || combined.includes("سفیر")) return { sectionKey: "BASES", subBranchKey: "base_ambassador", requestKind: "BASE" };
  if (t.includes("ANGEL") || combined.includes("golden angel")) return { sectionKey: "BASES", subBranchKey: "base_golden_angels", requestKind: "BASE" };
  if (t.includes("ATLAS") || combined.includes("آتلس") || combined.includes("اطلس")) return { sectionKey: "BASES", subBranchKey: "base_atlas", requestKind: "BASE" };
  if (t.includes("HOUSE") || combined.includes("خانه")) return { sectionKey: "HOUSES", subBranchKey: str(r.organizationId || "", 80), requestKind: "HOUSE_MEMBERSHIP" };
  if (t.includes("HALL") || combined.includes("تالار")) return { sectionKey: "HALLS", subBranchKey: "hall_main", requestKind: "HALL" };
  if (t.includes("SPEC") || combined.includes("باشگاه تخصصی")) return { sectionKey: "SPECIALIZED_CLUBS", subBranchKey: str(r.organizationId || "", 80), requestKind: "SPECIALIZED_CLUB" };
  if (t.includes("CLUB") || combined.includes("کلوب")) return { sectionKey: "CLUBS", subBranchKey: str(r.organizationId || "", 80), requestKind: "CLUB_MEMBERSHIP" };
  if (t.includes("STUDENT") || combined.includes("دانش‌آموز") || combined.includes("دانش آموز")) return { sectionKey: "ORGANIZATIONS", subBranchKey: "org_student_school", requestKind: "ORG_MEMBERSHIP" };
  if (t.includes("UNIVERSITY") || combined.includes("دانشجو")) return { sectionKey: "ORGANIZATIONS", subBranchKey: "org_university_student", requestKind: "ORG_MEMBERSHIP" };
  if (t.includes("CIVIC") || combined.includes("شهروند")) return { sectionKey: "ORGANIZATIONS", subBranchKey: "org_civic", requestKind: "ORG_MEMBERSHIP" };
  if (t.includes("EXTERNAL") || t.includes("MUSICIAN") || combined.includes("نوازندگان آزاد") || combined.includes("خارج از مجموعه")) return { sectionKey: "ORGANIZATIONS", subBranchKey: "org_external_musicians", requestKind: "ORG_MEMBERSHIP" };
  if (t.includes("ORG")) return { sectionKey: "ORGANIZATIONS", subBranchKey: str(r.organizationId || "", 80), requestKind: "ORG_MEMBERSHIP" };
  if (t.includes("SUGGESTION") || t.includes("CRITIC")) return { sectionKey: "FEEDBACK", subBranchKey: t.includes("CRITIC") ? "feedback_criticisms" : "feedback_suggestions", requestKind: "FEEDBACK" };
  if (t.includes("COLLAB")) return { sectionKey: "GENERAL", subBranchKey: "", requestKind: "COLLABORATION" };
  return { sectionKey: "GENERAL", subBranchKey: "", requestKind: t || "GENERAL" };
}

function mapUnifiedMembershipToSection(r) {
  const k = String(r.entitlementKey || "").toUpperCase();
  const isRenewal = String(r.requestKind || "").toUpperCase() === "RENEWAL";
  if (k === "ENSEMBLE_SUBSCRIPTION") return { sectionKey: "ENSEMBLES", subBranchKey: str(r.pillarId || r.ensemblePathId || "", 80), requestKind: isRenewal ? "RENEWAL" : "MEMBERSHIP" };
  if (k === "AMBASSADOR_PORTAL") return { sectionKey: "BASES", subBranchKey: "base_ambassador", requestKind: isRenewal ? "RENEWAL" : "MEMBERSHIP" };
  if (k === "GOLDEN_ANGELS_PORTAL") return { sectionKey: "BASES", subBranchKey: "base_golden_angels", requestKind: isRenewal ? "RENEWAL" : "MEMBERSHIP" };
  if (k === "ATLAS_PORTAL") return { sectionKey: "BASES", subBranchKey: "base_atlas", requestKind: isRenewal ? "RENEWAL" : "MEMBERSHIP" };
  if (k === "HOUSE_MEMBER") return { sectionKey: "HOUSES", subBranchKey: str(r.targetRef || "", 80), requestKind: isRenewal ? "RENEWAL" : "MEMBERSHIP" };
  if (k === "CLUB_MEMBER") return { sectionKey: "CLUBS", subBranchKey: str(r.targetRef || "", 80), requestKind: isRenewal ? "RENEWAL" : "MEMBERSHIP" };
  if (k === "SPECIALIZED_CLUB_MEMBER") return { sectionKey: "SPECIALIZED_CLUBS", subBranchKey: str(r.targetRef || "", 80), requestKind: isRenewal ? "RENEWAL" : "MEMBERSHIP" };
  if (k.startsWith("CLINIC_") || k === "BTMO_SUBSCRIPTION") return { sectionKey: "MUSIC_CLINIC", subBranchKey: "music_clinic", requestKind: isRenewal ? "RENEWAL" : "CLINIC" };
  if (k.includes("PANJEREH")) return { sectionKey: "EVENTS", subBranchKey: "event_panjereh", requestKind: "EVENT" };
  if (k.includes("MUSIC_NIGHT")) return { sectionKey: "EVENTS", subBranchKey: "event_music_nights", requestKind: "EVENT" };
  if (k.includes("CHAIR")) return { sectionKey: "EVENTS", subBranchKey: "event_chairs", requestKind: "EVENT" };
  if (k === "ORGANIZATION_MEMBER") return { sectionKey: "ORGANIZATIONS", subBranchKey: str(r.targetRef || "", 80), requestKind: isRenewal ? "RENEWAL" : "ORG_MEMBERSHIP" };
  return { sectionKey: "GENERAL", subBranchKey: k, requestKind: isRenewal ? "RENEWAL" : "MEMBERSHIP" };
}

function mapSectionMembershipToSection(sm) {
  const st = String(sm.sectionType || "").toUpperCase();
  if (st === "HOUSE") return { sectionKey: "HOUSES", subBranchKey: str(sm.sectionId, 80), requestKind: "HOUSE_MEMBERSHIP" };
  if (st === "CLUB") return { sectionKey: "CLUBS", subBranchKey: str(sm.sectionId, 80), requestKind: "CLUB_MEMBERSHIP" };
  if (st === "HALL") return { sectionKey: "HALLS", subBranchKey: str(sm.sectionId || "hall_main", 80), requestKind: "HALL_MEMBERSHIP" };
  if (st === "ORGANIZATION") return { sectionKey: "ORGANIZATIONS", subBranchKey: str(sm.sectionId, 80), requestKind: "ORG_MEMBERSHIP" };
  return { sectionKey: "GENERAL", subBranchKey: str(sm.sectionId, 80), requestKind: "MEMBERSHIP" };
}

/**
 * Single-source-of-truth live aggregator over all existing store collections.
 */
export function collectAllUnifiedRequests(state, options = {}) {
  ensureFullAdminState(state);
  const items = [];
  const auditByKey = new Map();
  for (const log of state.centralRequestAuditLogs) {
    const k = `${log.sourceType}|${log.sourceId}`;
    if (!auditByKey.has(k)) auditByKey.set(k, []);
    auditByKey.get(k).push(log);
  }

  // 1. Portal requests
  for (const r of state.requests || []) {
    if (!r || !r.id) continue;
    const mapped = mapPortalRequestToSection(r);
    const name = splitFullName(r.userName, r.firstName, r.lastName);
    const createdAtMs = toTimestampMs(r.createdAtEpochMs || r.createdAt);
    items.push({
      uid: `PORTAL_REQUEST:${r.id}`,
      sourceType: "PORTAL_REQUEST",
      sourceId: String(r.id),
      sectionKey: mapped.sectionKey,
      subBranchKey: mapped.subBranchKey,
      requestKind: mapped.requestKind,
      title: str(r.targetTitle || r.requestType || "درخواست کاربری", 220),
      description: str(r.description || r.adminNote || "", 2000),
      firstName: name.firstName,
      lastName: name.lastName,
      fullName: name.fullName,
      phone: str(r.phone, 40),
      status: normalizeStatus(r.status),
      rawStatus: String(r.status || "NEW"),
      assignedTo: str(r.assignedTo, 120),
      adminNote: str(r.adminNote || r.rejectionReason, 1000),
      createdAtMs,
      createdAt: createdAtMs ? new Date(createdAtMs).toISOString() : String(r.createdAt || ""),
      history: (auditByKey.get(`PORTAL_REQUEST|${r.id}`) || []).slice(-10),
    });
  }

  // 2. Unified memberships & renewals (incl. 4-level ensembles & bases)
  for (const r of state.unifiedMembershipRequests || []) {
    if (!r || !r.id) continue;
    const mapped = mapUnifiedMembershipToSection(r);
    const name = splitFullName(r.userName, r.firstName, r.lastName);
    const createdAtMs = toTimestampMs(r.createdAtMs || r.createdAt);
    items.push({
      uid: `UNIFIED_MEMBERSHIP:${r.id}`,
      sourceType: "UNIFIED_MEMBERSHIP",
      sourceId: String(r.id),
      sectionKey: mapped.sectionKey,
      subBranchKey: mapped.subBranchKey,
      requestKind: mapped.requestKind,
      title: str(r.pathBreadcrumbFa || r.entitlementTitleFa || r.entitlementKey, 240),
      description: str(r.requestNote || r.targetRef || "", 2000),
      firstName: name.firstName,
      lastName: name.lastName,
      fullName: name.fullName,
      phone: str(r.userPhone, 40),
      status: normalizeStatus(r.status),
      rawStatus: String(r.status || "PENDING"),
      assignedTo: str(r.assignedTo, 120),
      adminNote: str(r.adminNote || r.rejectionReason, 1000),
      createdAtMs,
      createdAt: createdAtMs ? new Date(createdAtMs).toISOString() : String(r.createdAt || ""),
      history: (auditByKey.get(`UNIFIED_MEMBERSHIP|${r.id}`) || []).slice(-10),
    });
  }

  // 3. Section memberships (houses/clubs/halls/orgs)
  for (const sm of state.sectionMemberships || []) {
    if (!sm || !sm.id) continue;
    const mapped = mapSectionMembershipToSection(sm);
    const name = splitFullName(sm.userName, sm.firstName, sm.lastName);
    const createdAtMs = toTimestampMs(sm.createdAtMs || sm.createdAt);
    items.push({
      uid: `SECTION_MEMBERSHIP:${sm.id}`,
      sourceType: "SECTION_MEMBERSHIP",
      sourceId: String(sm.id),
      sectionKey: mapped.sectionKey,
      subBranchKey: mapped.subBranchKey,
      requestKind: mapped.requestKind,
      title: str(sm.sectionTitle || sm.sectionId || sm.sectionType, 220),
      description: str(sm.requestNote || "", 2000),
      firstName: name.firstName,
      lastName: name.lastName,
      fullName: name.fullName,
      phone: str(sm.userPhone, 40),
      status: normalizeStatus(sm.status),
      rawStatus: String(sm.status || "PENDING"),
      assignedTo: str(sm.assignedTo, 120),
      adminNote: str(sm.adminNote || sm.rejectionReason, 1000),
      createdAtMs,
      createdAt: createdAtMs ? new Date(createdAtMs).toISOString() : String(sm.createdAt || ""),
      history: (auditByKey.get(`SECTION_MEMBERSHIP|${sm.id}`) || []).slice(-10),
    });
  }

  // 4. Suggestions & Criticisms
  for (const sg of state.suggestions || []) {
    if (!sg || !sg.id) continue;
    const isCriticism = String(sg.kind || sg.type || sg.category || "").toUpperCase().includes("CRITIC") ||
      String(sg.title || "").includes("انتقاد");
    const name = splitFullName(sg.senderName || sg.fullName || sg.userName || sg.authorName, sg.firstName, sg.lastName);
    const createdAtMs = toTimestampMs(sg.createdAtEpochMs || sg.createdAt);
    items.push({
      uid: `SUGGESTION:${sg.id}`,
      sourceType: "SUGGESTION",
      sourceId: String(sg.id),
      sectionKey: "FEEDBACK",
      subBranchKey: isCriticism ? "feedback_criticisms" : "feedback_suggestions",
      requestKind: isCriticism ? "CRITICISM" : "SUGGESTION",
      title: str(sg.title || (isCriticism ? "انتقاد" : "پیشنهاد"), 220),
      description: str(sg.body || sg.message || sg.description || "", 2000),
      firstName: name.firstName,
      lastName: name.lastName,
      fullName: name.fullName,
      phone: str(sg.phone || sg.senderPhone, 40),
      status: normalizeStatus(sg.status),
      rawStatus: String(sg.status || "PENDING"),
      assignedTo: str(sg.assignedTo, 120),
      adminNote: str(sg.adminReply || sg.reply || sg.adminNote || "", 1000),
      createdAtMs,
      createdAt: createdAtMs ? new Date(createdAtMs).toISOString() : String(sg.createdAt || ""),
      history: (auditByKey.get(`SUGGESTION|${sg.id}`) || []).slice(-10),
    });
  }

  // 5. Event registrations stored inside portalConfig (single source of truth!)
  const eventRegs = Array.isArray(state.portalConfig?.mok_event_registrations)
    ? state.portalConfig.mok_event_registrations
    : [];
  for (const er of eventRegs) {
    if (!er || !er.id) continue;
    const evKey = String(er.eventKey || "").toUpperCase();
    const subKey = evKey === "PANJEREH" ? "event_panjereh"
      : evKey === "NO_WINNER_CONTEST" ? "event_no_winner"
      : evKey === "MUSIC_NIGHTS" ? "event_music_nights"
      : evKey === "FREE_THINKING_CHAIRS" ? "event_chairs"
      : evKey === "OUN_BA_MAN" ? "event_oun_ba_man"
      : "events_hub";
    const name = splitFullName(er.applicantName, er.firstName, er.lastName);
    const createdAtMs = toTimestampMs(er.createdAtEpochMs || er.createdAt);
    items.push({
      uid: `EVENT_REGISTRATION:${er.id}`,
      sourceType: "EVENT_REGISTRATION",
      sourceId: String(er.id),
      sectionKey: "EVENTS",
      subBranchKey: subKey,
      requestKind: str(er.participationRoleKey || "EVENT", 60),
      title: str(`${er.eventTitle || er.eventKey} — ${er.participationRoleLabel || "درخواست"}`, 220),
      description: str(er.notes || er.selectedDateLabel || "", 2000),
      firstName: name.firstName,
      lastName: name.lastName,
      fullName: name.fullName,
      phone: str(er.phone, 40),
      status: normalizeStatus(er.statusKey || er.status),
      rawStatus: String(er.statusKey || er.status || "PENDING"),
      assignedTo: str(er.assignedTo, 120),
      adminNote: str(er.adminNotes || er.adminNote || "", 1000),
      createdAtMs,
      createdAt: createdAtMs ? new Date(createdAtMs).toISOString() : String(er.createdAt || ""),
      history: (auditByKey.get(`EVENT_REGISTRATION|${er.id}`) || []).slice(-10),
    });
  }

  // Compute duplicate counts by normalized phone + section + requestKind
  const dupCounts = new Map();
  for (const it of items) {
    const p = normDigits(it.phone);
    if (!p) continue;
    const key = `${p}|${it.sectionKey}|${it.subBranchKey}|${it.requestKind}`;
    dupCounts.set(key, (dupCounts.get(key) || 0) + 1);
  }
  for (const it of items) {
    const p = normDigits(it.phone);
    const key = p ? `${p}|${it.sectionKey}|${it.subBranchKey}|${it.requestKind}` : "";
    const count = key ? dupCounts.get(key) || 1 : 1;
    it.isDuplicate = count > 1;
    it.duplicateCount = count;
  }

  // Summary counts over ALL records before filter
  const summary = {
    total: items.length,
    newCount: 0,
    reviewingCount: 0,
    approvedCount: 0,
    rejectedCount: 0,
    completedCount: 0,
    archivedCount: 0,
    duplicateCount: 0,
    bySection: {},
  };
  for (const it of items) {
    if (it.status === "NEW") summary.newCount++;
    else if (it.status === "REVIEWING") summary.reviewingCount++;
    else if (it.status === "APPROVED") summary.approvedCount++;
    else if (it.status === "REJECTED") summary.rejectedCount++;
    else if (it.status === "COMPLETED") summary.completedCount++;
    else if (it.status === "ARCHIVED") summary.archivedCount++;
    if (it.isDuplicate) summary.duplicateCount++;
    summary.bySection[it.sectionKey] = (summary.bySection[it.sectionKey] || 0) + 1;
  }

  // Apply filters
  const fSection = String(options.sectionKey || "").trim().toUpperCase();
  const fSub = String(options.subBranchKey || "").trim().toLowerCase();
  const fKind = String(options.requestKind || "").trim().toUpperCase();
  const fStatus = String(options.status || "").trim().toUpperCase();
  const fSearch = String(options.search || "").trim().toLowerCase();
  const fSearchDigits = normDigits(fSearch);
  const sortBy = String(options.sortBy || "newest").trim().toLowerCase();

  let filtered = items.filter((it) => {
    if (fSection && fSection !== "ALL" && it.sectionKey !== fSection) return false;
    if (fSub && !it.subBranchKey.toLowerCase().includes(fSub)) return false;
    if (fKind && fKind !== "ALL" && it.requestKind.toUpperCase() !== fKind) return false;
    if (fStatus && fStatus !== "ALL" && it.status !== fStatus) return false;
    if (fSearch) {
      const hay = `${it.firstName} ${it.lastName} ${it.fullName} ${it.title} ${it.description} ${it.sectionKey} ${it.subBranchKey}`.toLowerCase();
      const phoneDigits = normDigits(it.phone);
      const matchesText = hay.includes(fSearch);
      const matchesPhone = Boolean(fSearchDigits) && phoneDigits.includes(fSearchDigits);
      if (!matchesText && !matchesPhone) return false;
    }
    return true;
  });

  if (sortBy === "oldest") {
    filtered.sort((a, b) => a.createdAtMs - b.createdAtMs);
  } else if (sortBy === "type") {
    filtered.sort((a, b) => `${a.sectionKey}:${a.requestKind}`.localeCompare(`${b.sectionKey}:${b.requestKind}`, "fa"));
  } else if (sortBy === "status") {
    filtered.sort((a, b) => a.status.localeCompare(b.status));
  } else {
    filtered.sort((a, b) => b.createdAtMs - a.createdAtMs);
  }

  return {
    records: filtered.slice(0, 500),
    totalMatched: filtered.length,
    summary,
    sections: CENTRAL_REQUEST_SECTIONS,
  };
}

/**
 * Updates the EXACT underlying authoritative record (zero duplicate DB copies)
 * and appends an audit log entry.
 */
export function mutateCentralRequest(state, {
  sourceType,
  sourceId,
  action = "",
  status = "",
  note = "",
  assignedTo = undefined,
  actor = "admin",
  nowMs = Date.now(),
}) {
  ensureFullAdminState(state);
  const srcType = String(sourceType || "").trim().toUpperCase();
  const srcId = String(sourceId || "").trim();
  const cleanAction = String(action || "").trim().toUpperCase();
  const requestedStatus = status ? normalizeStatus(status) : (
    cleanAction === "APPROVE" ? "APPROVED"
      : cleanAction === "REJECT" ? "REJECTED"
      : cleanAction === "REVIEWING" ? "REVIEWING"
      : cleanAction === "COMPLETE" ? "COMPLETED"
      : cleanAction === "ARCHIVE" ? "ARCHIVED"
      : ""
  );
  const cleanNote = str(note, 1000);
  if (requestedStatus === "REJECTED" && !cleanNote) {
    return { ok: false, status: 400, code: "REJECTION_REASON_REQUIRED", message: "برای رد درخواست، وارد کردن علت رد الزامی است." };
  }

  const nowIso = new Date(nowMs).toISOString();
  let previousStatus = "";
  let target = null;

  if (srcType === "PORTAL_REQUEST") {
    target = (state.requests || []).find((r) => String(r.id) === srcId);
    if (target) {
      previousStatus = String(target.status || "");
      if (requestedStatus) {
        target.status = requestedStatus === "COMPLETED" ? "RESOLVED" : (requestedStatus === "ARCHIVED" ? "CLOSED" : requestedStatus);
      }
      if (cleanNote) target.adminNote = cleanNote;
      if (assignedTo !== undefined) target.assignedTo = str(assignedTo, 120);
      target.updatedAt = nowIso;
    }
  } else if (srcType === "UNIFIED_MEMBERSHIP") {
    target = (state.unifiedMembershipRequests || []).find((r) => String(r.id) === srcId);
    if (target) {
      previousStatus = String(target.status || "");
      if (requestedStatus === "APPROVED") {
        target.status = "ACTIVE";
        if (!target.startAtMs) target.startAtMs = nowMs;
        if (target.requiresSubscription && (!target.endAtMs || target.endAtMs < nowMs)) {
          target.endAtMs = nowMs + 30 * 24 * 60 * 60 * 1000;
        }
      } else if (requestedStatus === "REJECTED") {
        target.status = "REJECTED";
        target.rejectionReason = cleanNote;
      } else if (requestedStatus === "REVIEWING") {
        target.status = "PENDING";
      } else if (requestedStatus === "ARCHIVED") {
        target.status = "EXPIRED";
      }
      if (cleanNote) target.adminNote = cleanNote;
      if (assignedTo !== undefined) target.assignedTo = str(assignedTo, 120);
      target.updatedAt = nowIso;
    }
  } else if (srcType === "SECTION_MEMBERSHIP") {
    target = (state.sectionMemberships || []).find((r) => String(r.id) === srcId);
    if (target) {
      previousStatus = String(target.status || "");
      if (requestedStatus === "APPROVED") target.status = "ACTIVE";
      else if (requestedStatus === "REJECTED") { target.status = "REJECTED"; target.rejectionReason = cleanNote; }
      else if (requestedStatus === "REVIEWING") target.status = "UNDER_REVIEW";
      else if (requestedStatus === "ARCHIVED") target.status = "REVOKED";
      if (cleanNote) target.adminNote = cleanNote;
      if (assignedTo !== undefined) target.assignedTo = str(assignedTo, 120);
      target.updatedAt = nowIso;
    }
  } else if (srcType === "SUGGESTION") {
    target = (state.suggestions || []).find((r) => String(r.id) === srcId);
    if (target) {
      previousStatus = String(target.status || "");
      if (requestedStatus) target.status = requestedStatus === "COMPLETED" ? "REVIEWED" : requestedStatus;
      if (cleanNote) target.adminReply = cleanNote;
      if (assignedTo !== undefined) target.assignedTo = str(assignedTo, 120);
      target.updatedAt = nowIso;
    }
  } else if (srcType === "EVENT_REGISTRATION") {
    const arr = state.portalConfig?.mok_event_registrations;
    target = Array.isArray(arr) ? arr.find((r) => String(r.id) === srcId) : null;
    if (target) {
      previousStatus = String(target.statusKey || target.status || "");
      if (requestedStatus) target.statusKey = requestedStatus === "NEW" ? "PENDING" : requestedStatus;
      if (cleanNote) target.adminNotes = cleanNote;
      if (assignedTo !== undefined) target.assignedTo = str(assignedTo, 120);
      target.updatedAt = nowIso;
    }
  } else {
    return { ok: false, status: 400, code: "UNKNOWN_SOURCE_TYPE", message: "نوع منبع درخواست نامعتبر است." };
  }

  if (!target) {
    return { ok: false, status: 404, code: "REQUEST_NOT_FOUND", message: "درخواست موردنظر در پایگاه داده یافت نشد." };
  }

  const auditEntry = {
    id: `cral_${nowMs}_${Math.random().toString(36).slice(2, 8)}`,
    sourceType: srcType,
    sourceId: srcId,
    action: cleanAction || requestedStatus || "UPDATE",
    previousStatus,
    newStatus: requestedStatus || previousStatus,
    note: cleanNote,
    assignedTo: assignedTo !== undefined ? str(assignedTo, 120) : "",
    actor: str(actor, 120),
    createdAt: nowIso,
    createdAtMs: nowMs,
  };
  state.centralRequestAuditLogs.push(auditEntry);
  if (state.centralRequestAuditLogs.length > 2000) {
    state.centralRequestAuditLogs = state.centralRequestAuditLogs.slice(-2000);
  }

  return { ok: true, status: 200, data: { auditEntry, updatedStatus: auditEntry.newStatus } };
}

export function computeFullAdminLiveStats(state, nowMs = Date.now()) {
  ensureFullAdminState(state);
  const usersCount = Object.values(state.users || {}).filter((u) => u && !u.isDeleted).length;
  const reqAgg = collectAllUnifiedRequests(state, { nowMs });
  const cmsConfigs = Object.values(state.pageCmsConfigs || {});
  const publishedCmsCount = cmsConfigs.filter((c) => c && c.published !== false && c.active !== false).length;
  const activeEvents = Array.isArray(state.events) ? state.events.filter((e) => e && e.active !== false).length : 0;
  const activeWorkshops = Array.isArray(state.workshops) ? state.workshops.filter((w) => w && w.active !== false).length : 0;
  const activeNews = Array.isArray(state.newsPosts) ? state.newsPosts.filter((n) => n && n.published !== false).length : 0;
  const activeCal = Array.isArray(state.portalConfig?.mok_event_calendar_entries || state.portalConfig?.mok_event_calendar)
    ? (state.portalConfig.mok_event_calendar_entries || state.portalConfig.mok_event_calendar).filter((c) => c && c.active !== false).length
    : 0;
  return {
    totalMembers: usersCount,
    newRequests: reqAgg.summary.newCount,
    reviewingRequests: reqAgg.summary.reviewingCount,
    approvedRequests: reqAgg.summary.approvedCount,
    rejectedRequests: reqAgg.summary.rejectedCount,
    completedRequests: reqAgg.summary.completedCount,
    duplicateRequests: reqAgg.summary.duplicateCount,
    publishedContentCount: publishedCmsCount + activeNews,
    activeActivitiesCount: activeEvents + activeWorkshops + activeCal,
    totalRequests: reqAgg.summary.total,
    bySection: reqAgg.summary.bySection,
  };
}
