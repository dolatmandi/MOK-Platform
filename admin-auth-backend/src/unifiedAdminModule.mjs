import {
  canAdminManageSection,
  canAdminViewApplicantPii,
  EXPIRING_SOON_WINDOW_MS,
  formatSectionMembershipRecord,
  maskPhoneNumber,
  normalizeSectionStatus,
  normalizeSectionType,
  parseValidityEpochMs,
} from "./sectionMembershipModule.mjs";
import {
  buildUnifiedCrmMembers,
  filterAndSortCrmMembers,
  hasAdminPermission,
  normalizeIranPhone,
  sectionTypeLabelFa,
} from "./adminCrmModule.mjs";
import { buildXlsxWorkbookBuffer } from "./xlsxBuilder.mjs";

const DAY_MS = 24 * 60 * 60 * 1000;

export const DEFAULT_ADMIN_HOUSES = Object.freeze([
  { id: "house_violin", name: "خانه ویولن", instrument: "ویولن", subGroup: "violin", description: "فضای تخصصی نوازندگان ویولن ایرانی و کلاسیک برای هم‌اندیشی و پروژه‌های مشترک.", capacityCount: 40, sortOrder: 1, active: true },
  { id: "house_piano", name: "خانه پیانو", instrument: "پیانو", subGroup: "piano", description: "تجمع تخصصی پیانیست‌ها، آکومپانیمنت و تنظیم آثار گروهی.", capacityCount: 40, sortOrder: 2, active: true },
  { id: "house_guitar", name: "خانه گیتار", instrument: "گیتار", subGroup: "guitar", description: "فضای تخصصی گیتاریست‌های کلاسیک، فلامنکو، پاپ و الکتریک.", capacityCount: 45, sortOrder: 3, active: true },
  { id: "house_flute", name: "خانه فلوت", instrument: "فلوت", subGroup: "flute", description: "محفل نوازندگان فلوت و سازهای بادی چوبی جهت اجراهای مجلسی و ارکسترال.", capacityCount: 30, sortOrder: 4, active: true },
  { id: "house_vocals", name: "خانه آواز و خوانندگان", instrument: "آواز", subGroup: "vocals", description: "فضای تخصصی خوانندگان موسیقی سنتی، پاپ، کلاسیک و کردی/محلی کرمانشاه.", capacityCount: 50, sortOrder: 5, active: true },
  { id: "house_santoor", name: "خانه سنتور", instrument: "سنتور", subGroup: "santoor", description: "محفل تخصصی سنتورنوازان موسیقی اصیل ایرانی و گروه‌نوازی سنتی.", capacityCount: 40, sortOrder: 6, active: true },
  { id: "house_tar_setar", name: "خانه تار و سه‌تار", instrument: "تار و سه‌تار", subGroup: "tar_setar", description: "فضای تخصصی نوازندگان تار و سه‌تار در ردیف‌نوازی و موسیقی معاصر.", capacityCount: 40, sortOrder: 7, active: true },
  { id: "house_daf", name: "خانه دف", instrument: "دف", subGroup: "daf", description: "کانون دف‌نوازان کرمانشاه برای گروه‌نوازی آیینی، مقامی و سنتی.", capacityCount: 50, sortOrder: 8, active: true },
  { id: "house_percussion", name: "خانه سازهای کوبه‌ای", instrument: "سازهای کوبه‌ای", subGroup: "percussion", description: "فضای تخصصی نوازندگان تنبک، کاخن، درامز و پرکاشن.", capacityCount: 35, sortOrder: 9, active: true },
]);

export const DEFAULT_ADMIN_CLUBS = Object.freeze([
  { id: "club_public", name: "باشگاه عمومی MOK", genre: "عمومی", subGroup: "PUBLIC", clubTier: "PUBLIC", description: "", capacityCount: 0, sortOrder: 0, active: true },
  { id: "club_pop", name: "باشگاه و کلوب تخصصی پاپ", genre: "پاپ", subGroup: "pop", clubTier: "SPECIALIZED", description: "", capacityCount: 0, sortOrder: 1, active: true },
  { id: "club_rock", name: "باشگاه و کلوب تخصصی راک", genre: "راک", subGroup: "rock", clubTier: "SPECIALIZED", description: "", capacityCount: 0, sortOrder: 2, active: true },
  { id: "club_classic", name: "باشگاه و کلوب تخصصی کلاسیک", genre: "کلاسیک", subGroup: "classic", clubTier: "SPECIALIZED", description: "", capacityCount: 0, sortOrder: 3, active: true },
  { id: "club_traditional", name: "باشگاه و کلوب تخصصی سنتی", genre: "سنتی", subGroup: "traditional", clubTier: "SPECIALIZED", description: "", capacityCount: 0, sortOrder: 4, active: true },
  { id: "club_folk", name: "باشگاه و کلوب تخصصی محلی", genre: "محلی", subGroup: "folk", clubTier: "SPECIALIZED", description: "", capacityCount: 0, sortOrder: 5, active: true },
  { id: "club_fusion", name: "باشگاه و کلوب تخصصی تلفیقی", genre: "تلفیقی", subGroup: "fusion", clubTier: "SPECIALIZED", description: "", capacityCount: 0, sortOrder: 6, active: true },
]);

export const DEFAULT_ADMIN_ORGANIZATIONS = Object.freeze([
  { id: "org_student_school", name: "تشکل دانش‌آموزی", shortTitle: "دانش‌آموزی", sectorKey: "STUDENT_SCHOOL", categoryType: "انجمن", description: "تشکل مستقل دانش‌آموزان علاقه‌مند و مستعد موسیقی.", capacityCount: 150, sortOrder: 1, active: true },
  { id: "org_university_student", name: "تشکل‌های دانشجویی", shortTitle: "دانشجویی", sectorKey: "UNIVERSITY", categoryType: "انجمن", description: "کانون مستقل دانشجویان فعال موسیقی در دانشگاه‌ها.", capacityCount: 120, sortOrder: 2, active: true },
  { id: "org_azad_uni", name: "دانشگاه آزاد اسلامی", shortTitle: "دانشگاه آزاد", sectorKey: "UNIVERSITY", categoryType: "دانشگاه", description: "فعالیت‌ها و کانون‌های موسیقی دانشگاه آزاد اسلامی.", capacityCount: 100, sortOrder: 3, active: true },
  { id: "org_azad_kanoon_honari", name: "کانون هنری دانشگاه آزاد", shortTitle: "کانون هنری", sectorKey: "UNIVERSITY", categoryType: "دانشگاه", description: "کانون هنری دانشجویان دانشگاه آزاد اسلامی کرمانشاه.", capacityCount: 80, sortOrder: 4, active: true },
  { id: "org_applied_science", name: "دانشگاه علمی‌کاربردی", shortTitle: "علمی‌کاربردی", sectorKey: "UNIVERSITY", categoryType: "دانشگاه", description: "تشکل‌ها و گروه‌های مهارتی موسیقی مراکز علمی‌کاربردی.", capacityCount: 80, sortOrder: 5, active: true },
  { id: "org_civic", name: "تشکل شهروندان آزاد", shortTitle: "شهروندان آزاد", sectorKey: "CIVIC", categoryType: "انجمن", description: "شبکه آزاد شهروندان، مخاطبان و فعالان مستقل موسیقی.", capacityCount: 200, sortOrder: 6, active: true },
  { id: "org_musicians", name: "تشکل نوازندگان و موزیسین‌های خارج از مجموعه", shortTitle: "نوازندگان و موزیسین‌ها", sectorKey: "MUSICIANS", categoryType: "تشکل تخصصی", description: "تشکل یکپارچه نوازندگان، خوانندگان، مدرسان و آموزشگاه‌های همکار.", capacityCount: 150, sortOrder: 7, active: true },
  { id: "org_institutes", name: "آموزشگاه‌های آزاد موسیقی همکار", shortTitle: "آموزشگاه‌های آزاد", sectorKey: "MUSICIANS", categoryType: "آموزشگاه", description: "شبکه آموزشگاه‌های آزاد موسیقی همکار در استان کرمانشاه.", capacityCount: 100, sortOrder: 8, active: true },
]);

export const ORG_SECTOR_LABELS = Object.freeze({
  STUDENT_SCHOOL: "تشکل‌های دانش‌آموزی",
  UNIVERSITY: "تشکل‌های دانشجویی",
  CIVIC: "تشکل‌های شهروندان آزاد",
  MUSICIANS: "تشکل نوازندگان و موزیسین‌ها",
});

export function canonicalStructureId(sectionType, rawId) {
  const cleanType = normalizeSectionType(sectionType);
  const raw = String(rawId || "").trim();
  if (!raw) return "";
  if (cleanType === "ORGANIZATION") {
    if (raw === "org_independent" || raw === "org_external_musicians") return "org_musicians";
    if (raw === "org_student") return "org_student_school";
    if (raw === "org_university") return "org_university_student";
    if (raw === "org_citizens") return "org_civic";
    return raw;
  }
  if (cleanType === "CLUB") {
    if (raw === "venue_club_general" || raw === "club_general") return "club_public";
    if (raw.startsWith("venue_club_")) return raw.replace(/^venue_/, "");
    return raw;
  }
  return raw;
}

export function buildStructureAliases(sectionType, canonicalId, extraAlias = "") {
  const aliases = new Set([canonicalId]);
  if (extraAlias) aliases.add(extraAlias);
  if (sectionType === "CLUB" && canonicalId.startsWith("club_") && canonicalId !== "club_public") {
    aliases.add(`venue_${canonicalId}`);
  }
  if (sectionType === "CLUB" && canonicalId === "club_public") {
    aliases.add("club_general");
    aliases.add("venue_club_general");
  }
  if (sectionType === "ORGANIZATION" && canonicalId === "org_musicians") {
    aliases.add("org_independent");
    aliases.add("org_external_musicians");
  }
  return Array.from(aliases).filter(Boolean);
}

export function parseCapacityCount(rawCapacity) {
  if (typeof rawCapacity === "number" && Number.isFinite(rawCapacity)) {
    return Math.max(0, Math.round(rawCapacity));
  }
  const str = String(rawCapacity ?? "").trim();
  if (!str) return null;
  if (str.includes("نامحدود")) return 0;
  const normalized = str
    .replace(/[۰-۹]/g, (d) => String(d.charCodeAt(0) - 0x06f0))
    .replace(/[٠-٩]/g, (d) => String(d.charCodeAt(0) - 0x0660));
  const m = normalized.match(/\d+/);
  return m ? Math.max(0, Number(m[0])) : null;
}

export function resolveExplicitCapacity(candidates, defaultCap = 40) {
  for (const val of candidates) {
    if (val === 0) return 0;
    if (val !== undefined && val !== null && String(val).trim() !== "") {
      const parsed = parseCapacityCount(val);
      if (parsed !== null) return parsed;
    }
  }
  return defaultCap;
}

export function computeCapacityMetrics(capacityCount, activeCount) {
  const cap = Math.max(0, Number(capacityCount) || 0);
  const active = Math.max(0, Number(activeCount) || 0);
  const isUnlimited = cap <= 0;
  const remainingCapacity = isUnlimited ? -1 : Math.max(0, cap - active);
  const utilizationPercent = isUnlimited
    ? 0
    : Math.min(999, Math.round((active * 1000) / cap) / 10);
  let capacityStatus = "UNLIMITED";
  if (!isUnlimited) {
    if (active > cap) capacityStatus = "OVER_CAPACITY";
    else if (active === cap) capacityStatus = "FULL";
    else if (utilizationPercent >= 85) capacityStatus = "NEAR_FULL";
    else capacityStatus = "AVAILABLE";
  }
  return {
    capacityCount: cap,
    isUnlimited,
    remainingCapacity,
    utilizationPercent,
    capacityStatus,
  };
}

export function formatElapsedTimeFa(createdIsoOrMs, nowMs = Date.now()) {
  const ts = typeof createdIsoOrMs === "number" ? createdIsoOrMs : Date.parse(String(createdIsoOrMs || ""));
  if (!ts || Number.isNaN(ts)) return "نامشخص";
  const diff = Math.max(0, nowMs - ts);
  const mins = Math.floor(diff / 60000);
  if (mins < 1) return "لحظاتی پیش";
  if (mins < 60) return `${mins} دقیقه پیش`;
  const hours = Math.floor(mins / 60);
  if (hours < 24) return `${hours} ساعت پیش`;
  const days = Math.floor(hours / 24);
  if (days < 30) return `${days} روز پیش`;
  const months = Math.floor(days / 30);
  return `${months} ماه پیش`;
}

function getUserAvatarMap(state) {
  const map = new Map();
  for (const u of Object.values(state.users || {})) {
    if (u && u.userId && !u.isDeleted) {
      map.set(u.userId, u);
    }
  }
  return map;
}

export function collectUnifiedMembershipRecords(state, auth = null, nowMs = Date.now()) {
  const userMap = getUserAvatarMap(state);
  const showFullPii = !auth || canAdminViewApplicantPii(auth);
  const maskPii = !showFullPii;
  const rows = [];
  const seenKeys = new Set();

  const pushRecord = (item) => {
    if (!item) return;
    if (auth?.audience === "admin" && auth.admin?.role === "Org Manager") {
      if (!canAdminManageSection(auth, item.sectionType, item.sectionId)) return;
    }
    const canonId = canonicalStructureId(item.sectionType, item.sectionId);
    const dedupeKey = `${item.userId}|${item.sectionType}|${canonId}`;
    if (seenKeys.has(dedupeKey)) return;
    seenKeys.add(dedupeKey);
    rows.push({
      ...item,
      canonicalSectionId: canonId,
      elapsedText: formatElapsedTimeFa(item.createdAt, nowMs),
    });
  };

  // 1. Primary authoritative sectionMemberships
  for (const sm of state.sectionMemberships || []) {
    const formatted = formatSectionMembershipRecord(sm, userMap, nowMs, { maskPii });
    if (!formatted) continue;
    const u = userMap.get(formatted.userId);
    pushRecord({
      ...formatted,
      source: "SECTION",
      userAvatarUrl: formatted.userAvatarUrl || u?.avatarUrl || "",
      userPosition: u?.position || "PUBLIC",
      userAngelsStatus: u?.angelsStatus || "NONE",
      userPrimaryInstrument: u?.primaryInstrument || "",
      userIsRevoked: Boolean(u?.isRevoked),
      requestedAtMs: parseValidityEpochMs(formatted.createdAt),
    });
  }

  // 2. Legacy orgMemberships fallback (for records not yet mirrored in sectionMemberships)
  for (const om of state.orgMemberships || []) {
    const u = userMap.get(om.userId);
    const canonId = canonicalStructureId("ORGANIZATION", om.organizationId);
    const startAtMs = Number(om.startAtMs || parseValidityEpochMs(om.startAt || "")) || 0;
    const endAtMs = Number(om.endAtMs || parseValidityEpochMs(om.endAt || "")) || 0;
    let status = normalizeSectionStatus(om.status) || "PENDING";
    if (status === "ACTIVE" && endAtMs > 0 && nowMs >= endAtMs) status = "EXPIRED";
    const daysRemaining = endAtMs > 0 ? Math.max(0, Math.ceil((endAtMs - nowMs) / DAY_MS)) : -1;
    const rawPhone = String(om.userPhone || u?.phone || "").trim();
    pushRecord({
      id: om.id,
      source: "ORG",
      userId: om.userId,
      userName: om.userName || u?.fullName || "",
      userPhone: maskPii ? maskPhoneNumber(rawPhone) : rawPhone,
      userAvatarUrl: u?.avatarUrl || "",
      userPosition: u?.position || "PUBLIC",
      userAngelsStatus: u?.angelsStatus || "NONE",
      userPrimaryInstrument: u?.primaryInstrument || "",
      userIsRevoked: Boolean(u?.isRevoked),
      sectionType: "ORGANIZATION",
      sectionId: canonId,
      sectionTitle: om.organizationTitle || DEFAULT_ADMIN_ORGANIZATIONS.find((o) => o.id === canonId)?.name || canonId,
      trackKey: om.trackKey || "PUBLIC",
      subUnit: om.subUnit || "",
      status,
      requestNote: om.requestNote || "",
      adminNote: om.reviewNotes || "",
      rejectionReason: om.rejectionReason || "",
      cancellationReason: om.cancellationReason || "",
      reviewedBy: om.reviewedByAdminId || "",
      reviewedAt: om.reviewedAt || "",
      approvedBy: om.approvedBy || om.reviewedByAdminId || "",
      approvedAt: om.approvedAt || om.startAt || "",
      startAt: om.startAt || (startAtMs > 0 ? new Date(startAtMs).toISOString() : ""),
      startAtMs,
      endAt: om.endAt || (endAtMs > 0 ? new Date(endAtMs).toISOString() : ""),
      endAtMs,
      expiredAt: om.expiredAt || (status === "EXPIRED" && endAtMs > 0 ? new Date(endAtMs).toISOString() : ""),
      daysRemaining,
      isExpiringSoon: status === "ACTIVE" && endAtMs > nowMs && (endAtMs - nowMs) <= EXPIRING_SOON_WINDOW_MS,
      renewalCount: Number(om.renewalCount || 0),
      renewalHistory: Array.isArray(om.renewalHistory) ? om.renewalHistory : [],
      version: Number(om.version || 1),
      createdAt: om.createdAt || "",
      updatedAt: om.updatedAt || "",
      requestedAtMs: parseValidityEpochMs(om.createdAt),
    });
  }

  // 3. Space subscriptions fallback (for records created only in mok_space_memberships)
  const spaceItems = Array.isArray(state.portalConfig?.mok_space_memberships?.items)
    ? state.portalConfig.mok_space_memberships.items
    : [];
  for (const sp of spaceItems) {
    const sType = normalizeSectionType(sp.targetType || "HOUSE") || "HOUSE";
    const sId = canonicalStructureId(sType, sp.targetId);
    const u = userMap.get(sp.userId);
    const startAtMs = Number(sp.startedAtEpochMs || 0);
    const endAtMs = Number(sp.expiresAtEpochMs || 0);
    let status = normalizeSectionStatus(sp.status) || "PENDING";
    if (status === "ACTIVE" && endAtMs > 0 && nowMs >= endAtMs) status = "EXPIRED";
    const daysRemaining = endAtMs > 0 ? Math.max(0, Math.ceil((endAtMs - nowMs) / DAY_MS)) : -1;
    const rawPhone = String(sp.phone || u?.phone || "").trim();
    pushRecord({
      id: sp.id,
      source: "SPACE_SUBSCRIPTION",
      userId: sp.userId || u?.userId || "",
      userName: sp.userName || u?.fullName || "",
      userPhone: maskPii ? maskPhoneNumber(rawPhone) : rawPhone,
      userAvatarUrl: u?.avatarUrl || "",
      userPosition: u?.position || "PUBLIC",
      userAngelsStatus: u?.angelsStatus || "NONE",
      userPrimaryInstrument: u?.primaryInstrument || "",
      userIsRevoked: Boolean(u?.isRevoked),
      sectionType: sType,
      sectionId: sId,
      sectionTitle: sp.targetTitle || sId,
      trackKey: "MEMBERSHIP",
      subUnit: "",
      status,
      requestNote: sp.notes || "",
      adminNote: sp.adminNote || "",
      rejectionReason: sp.rejectionReason || "",
      cancellationReason: sp.cancellationReason || "",
      reviewedBy: sp.updatedBy || "",
      reviewedAt: sp.reviewedAt || "",
      approvedBy: sp.updatedBy || "",
      approvedAt: startAtMs > 0 ? new Date(startAtMs).toISOString() : "",
      startAt: startAtMs > 0 ? new Date(startAtMs).toISOString() : "",
      startAtMs,
      endAt: endAtMs > 0 ? new Date(endAtMs).toISOString() : "",
      endAtMs,
      expiredAt: status === "EXPIRED" && endAtMs > 0 ? new Date(endAtMs).toISOString() : "",
      daysRemaining,
      isExpiringSoon: status === "ACTIVE" && endAtMs > nowMs && (endAtMs - nowMs) <= EXPIRING_SOON_WINDOW_MS,
      renewalCount: Number(sp.renewalCount || 0),
      renewalHistory: Array.isArray(sp.renewalHistory) ? sp.renewalHistory : [],
      version: Number(sp.version || 1),
      createdAt: sp.createdAtText || (startAtMs > 0 ? new Date(startAtMs).toISOString() : ""),
      updatedAt: sp.updatedAtEpochMs ? new Date(sp.updatedAtEpochMs).toISOString() : "",
      requestedAtMs: sp.createdAtText ? parseValidityEpochMs(sp.createdAtText) : startAtMs,
    });
  }

  // 4. Unified Membership Requests (BTMO, Ensembles, Chairs, Events, Specialized Clubs)
  for (const ur of state.unifiedMembershipRequests || []) {
    if (!ur || !ur.id) continue;
    const u = userMap.get(ur.userId);
    const rawKey = String(ur.entitlementKey || ur.key || "GENERAL").toUpperCase();
    // Map entitlement key into the 4-section taxonomy while preserving original key
    const sType = rawKey.includes("HOUSE")
      ? "HOUSE"
      : rawKey.includes("HALL")
        ? "HALL"
        : rawKey.includes("ORG") || rawKey.includes("BTMO") || rawKey.includes("ENSEMBLE") || rawKey.includes("CHAIR")
          ? "ORGANIZATION"
          : "CLUB";
    const sId = canonicalStructureId(sType, ur.targetRef || rawKey);
    const startAtMs = Number(ur.startAtMs || ur.accessStartedAtMs || parseValidityEpochMs(ur.approvedAt || ur.startAt || "")) || 0;
    const endAtMs = Number(ur.endAtMs || ur.accessExpiresAtMs || parseValidityEpochMs(ur.endAt || "")) || 0;
    let status = normalizeSectionStatus(ur.status || ur.requestStatus) || "PENDING";
    if (status === "ACTIVE" && endAtMs > 0 && nowMs >= endAtMs) status = "EXPIRED";
    if (status === "APPROVED" && endAtMs > 0 && nowMs >= endAtMs) status = "EXPIRED";
    const daysRemaining = endAtMs > 0 ? Math.max(0, Math.ceil((endAtMs - nowMs) / DAY_MS)) : -1;
    const rawPhone = String(ur.phone || ur.userPhone || u?.phone || "").trim();
    pushRecord({
      id: ur.id,
      source: "UNIFIED",
      userId: ur.userId || u?.userId || "",
      userName: ur.userName || `${ur.firstName || ""} ${ur.lastName || ""}`.trim() || u?.fullName || "",
      userPhone: maskPii ? maskPhoneNumber(rawPhone) : rawPhone,
      userAvatarUrl: u?.avatarUrl || "",
      userPosition: u?.position || "PUBLIC",
      userAngelsStatus: u?.angelsStatus || "NONE",
      userPrimaryInstrument: u?.primaryInstrument || "",
      userIsRevoked: Boolean(u?.isRevoked),
      sectionType: sType,
      sectionId: sId,
      sectionTitle: ur.entitlementTitle || ur.targetTitle || rawKey,
      trackKey: rawKey,
      subUnit: ur.requestKind || "MEMBERSHIP",
      status,
      requestNote: ur.note || "",
      adminNote: ur.adminNote || "",
      rejectionReason: ur.rejectionReason || "",
      cancellationReason: ur.cancellationReason || "",
      reviewedBy: ur.reviewedBy || "",
      reviewedAt: ur.reviewedAt || "",
      approvedBy: ur.approvedBy || ur.reviewedBy || "",
      approvedAt: ur.approvedAt || (startAtMs > 0 ? new Date(startAtMs).toISOString() : ""),
      startAt: startAtMs > 0 ? new Date(startAtMs).toISOString() : (ur.startAt || ""),
      startAtMs,
      endAt: endAtMs > 0 ? new Date(endAtMs).toISOString() : (ur.endAt || ""),
      endAtMs,
      expiredAt: ur.expiredAt || (status === "EXPIRED" && endAtMs > 0 ? new Date(endAtMs).toISOString() : ""),
      daysRemaining,
      isExpiringSoon: status === "ACTIVE" && endAtMs > nowMs && (endAtMs - nowMs) <= EXPIRING_SOON_WINDOW_MS,
      renewalCount: Number(ur.renewalCount || 0),
      renewalHistory: Array.isArray(ur.renewalHistory) ? ur.renewalHistory : [],
      version: Number(ur.version || 1),
      createdAt: ur.createdAt || ur.requestedAt || "",
      updatedAt: ur.updatedAt || "",
      requestedAtMs: parseValidityEpochMs(ur.createdAt || ur.requestedAt),
    });
  }

  return rows;
}

export function buildDynamicStructureCatalog(state, auth = null, nowMs = Date.now()) {
  const cms = state.cmsItems || {};
  const settingsMap = state.portalConfig?.mok_structure_settings || {};
  const houseSubs = Array.isArray(state.portalConfig?.mok_house_subscriptions?.items)
    ? state.portalConfig.mok_house_subscriptions.items
    : [];
  const clubSubs = Array.isArray(state.portalConfig?.mok_club_subscriptions?.items)
    ? state.portalConfig.mok_club_subscriptions.items
    : [];

  const structureMap = new Map();
  const upsertStructure = (entry) => {
    const canonId = canonicalStructureId(entry.sectionType, entry.id);
    if (!canonId) return;
    const key = `${entry.sectionType}:${canonId}`;
    const prev = structureMap.get(key);
    const savedSettings = settingsMap[key] || settingsMap[`${entry.sectionType}:${entry.id}`] || {};
    const mergedAliases = new Set([
      ...(prev?.aliases || []),
      ...buildStructureAliases(entry.sectionType, canonId, entry.id),
    ]);
    structureMap.set(key, {
      ...(prev || {}),
      ...entry,
      id: canonId,
      aliases: Array.from(mergedAliases),
      title: savedSettings.title || entry.title || prev?.title || canonId,
      subtitle: savedSettings.subtitle || entry.subtitle || prev?.subtitle || "",
      description: savedSettings.description ?? entry.description ?? prev?.description ?? "",
      address: savedSettings.address ?? entry.address ?? prev?.address ?? "",
      capacityCount: entry.sectionType === "CLUB"
        ? 0
        : savedSettings.capacityCount !== undefined
          ? Math.max(0, Number(savedSettings.capacityCount) || 0)
          : entry.capacityCount !== undefined
            ? Math.max(0, Number(entry.capacityCount) || 0)
            : (prev?.capacityCount ?? 0),
      version: Number(savedSettings.version || prev?.version || 1),
      active: typeof savedSettings.active === "boolean"
        ? savedSettings.active
        : typeof entry.active === "boolean"
          ? entry.active
          : (prev?.active ?? true),
      infrastructure: savedSettings.infrastructure ?? entry.infrastructure ?? prev?.infrastructure ?? "",
      facilities: savedSettings.facilities ?? entry.facilities ?? prev?.facilities ?? "",
      equipment: savedSettings.equipment ?? entry.equipment ?? prev?.equipment ?? "",
      ticketUrl: savedSettings.ticketUrl ?? entry.ticketUrl ?? prev?.ticketUrl ?? "",
      eventDateTimeText: savedSettings.eventDateTimeText ?? entry.eventDateTimeText ?? prev?.eventDateTimeText ?? "",
      activitiesSummary: savedSettings.activitiesSummary ?? entry.activitiesSummary ?? prev?.activitiesSummary ?? "",
      assignedManagers: Array.isArray(savedSettings.assignedManagers)
        ? savedSettings.assignedManagers
        : (prev?.assignedManagers || []),
    });
  };

  // 1. Houses (Defaults + CMS)
  for (const h of DEFAULT_ADMIN_HOUSES) {
    const subCfg = houseSubs.find((s) => s.houseId === h.id);
    upsertStructure({
      id: h.id,
      sectionType: "HOUSE",
      subGroup: h.subGroup,
      subGroupLabel: h.instrument,
      title: h.name,
      subtitle: `ساز تخصصی: ${h.instrument}`,
      description: h.description,
      capacityCount: resolveExplicitCapacity([subCfg?.capacityCount, h.capacityCount], 40),
      active: subCfg ? Boolean(subCfg.membershipEnabled ?? h.active) : h.active,
      sortOrder: h.sortOrder,
    });
  }
  for (const h of cms.houses || []) {
    if (!h?.id) continue;
    const subCfg = houseSubs.find((s) => s.houseId === h.id);
    upsertStructure({
      id: h.id,
      sectionType: "HOUSE",
      subGroup: h.subGroup || h.id.replace(/^house_/, ""),
      subGroupLabel: h.instrument || h.name,
      title: h.name || h.id,
      subtitle: h.instrument ? `ساز تخصصی: ${h.instrument}` : "خانه ساز",
      description: h.description || "",
      capacityCount: resolveExplicitCapacity([subCfg?.capacityCount, h.capacityCount, h.capacity], 40),
      active: subCfg ? Boolean(subCfg.membershipEnabled ?? h.active ?? true) : Boolean(h.active ?? true),
      sortOrder: Number(h.sortOrder || 50),
    });
  }

  // 2. Clubs & Societies (Defaults + CMS clubs + CMS CLUB/SOCIETY venues)
  for (const c of DEFAULT_ADMIN_CLUBS) {
    const subCfg = clubSubs.find((s) => s.clubId === c.id || s.clubId === `venue_${c.id}`);
    upsertStructure({
      id: c.id,
      sectionType: "CLUB",
      subGroup: c.subGroup,
      subGroupLabel: c.clubTier === "PUBLIC" ? "باشگاه عمومی" : `باشگاه تخصصی (${c.genre})`,
      clubTier: c.clubTier,
      title: c.name,
      subtitle: c.clubTier === "PUBLIC" ? "عضویت و فعالیت عمومی" : `ژانر ${c.genre}`,
      description: c.description,
      capacityCount: 0,
      active: subCfg ? Boolean(subCfg.active ?? c.active) : c.active,
      sortOrder: c.sortOrder,
    });
  }
  for (const c of cms.clubs || []) {
    if (!c?.id) continue;
    const canonId = canonicalStructureId("CLUB", c.id);
    const subGroup = c.subGroup || c.genreKey || (canonId === "club_public" ? "PUBLIC" : canonId.replace(/^club_/, ""));
    const isPublic = subGroup.toUpperCase() === "PUBLIC" || String(c.clubTier || "").toUpperCase() === "PUBLIC";
    const subCfg = clubSubs.find((s) => s.clubId === c.id || s.clubId === canonId);
    upsertStructure({
      id: canonId,
      sectionType: "CLUB",
      subGroup: isPublic ? "PUBLIC" : subGroup,
      subGroupLabel: isPublic ? "باشگاه عمومی" : `باشگاه تخصصی (${c.genre || c.name || subGroup})`,
      clubTier: isPublic ? "PUBLIC" : "SPECIALIZED",
      title: c.title || c.name || canonId,
      subtitle: c.genre || (isPublic ? "باشگاه عمومی" : "کلوب تخصصی"),
      description: c.description || "",
      capacityCount: 0,
      active: subCfg ? Boolean(subCfg.active ?? c.active ?? true) : Boolean(c.active ?? true),
      sortOrder: Number(c.sortOrder || 30),
    });
  }
  for (const v of cms.venues || []) {
    if (!v?.id) continue;
    const vt = String(v.venueType || "").trim().toUpperCase();
    if (vt === "CLUB" || vt === "SOCIETY") {
      const canonId = canonicalStructureId("CLUB", v.id);
      const genre = String(v.genreKey || "").trim().toLowerCase();
      const isPublic = genre === "public" || genre === "general" || canonId === "club_public";
      const subCfg = clubSubs.find((s) => s.clubId === v.id || s.clubId === canonId);
      upsertStructure({
        id: canonId,
        sectionType: "CLUB",
        subGroup: isPublic ? "PUBLIC" : (genre || (vt === "SOCIETY" ? "society" : "specialized")),
        subGroupLabel: isPublic ? "باشگاه عمومی" : (vt === "SOCIETY" ? `باشگاه ${v.name || genre}` : `کلوب تخصصی (${v.name || genre})`),
        clubTier: isPublic ? "PUBLIC" : "SPECIALIZED",
        title: v.name || canonId,
        subtitle: v.activityType || v.styles || "",
        description: v.description || "",
        address: v.address || "",
        activitiesSummary: v.upcomingPrograms || "",
        capacityCount: 0,
        active: subCfg ? Boolean(subCfg.active ?? v.active ?? true) : Boolean(v.active ?? true),
        sortOrder: vt === "SOCIETY" ? 40 : 10,
      });
    } else if (vt === "HALL") {
      upsertStructure({
        id: v.id,
        sectionType: "HALL",
        subGroup: "HALL",
        subGroupLabel: "تالارهای اجرا",
        title: v.name || v.id,
        subtitle: v.activityType || "تالار رسمی اجرا",
        description: v.description || "",
        address: v.address || "",
        capacityCount: resolveExplicitCapacity([v.capacityCount, v.capacity], 250),
        infrastructure: v.styles || "",
        facilities: v.upcomingPrograms || "",
        equipment: v.equipment || "",
        active: Boolean(v.active ?? true),
        sortOrder: 10,
      });
    }
  }

  // 3. Managed Dynamic Halls (mok_managed_halls)
  const managedHalls = Array.isArray(state.portalConfig?.mok_managed_halls?.items)
    ? state.portalConfig.mok_managed_halls.items
    : [];
  for (const hall of managedHalls) {
    if (!hall?.id) continue;
    upsertStructure({
      id: hall.id,
      sectionType: "HALL",
      subGroup: "HALL",
      subGroupLabel: "تالارهای فعال MOK",
      title: hall.title || hall.name || hall.id,
      subtitle: hall.subtitle || hall.eventDateTimeText || "تالار برنامه‌های موسیقی",
      description: hall.description || "",
      address: hall.address || "",
      capacityCount: resolveExplicitCapacity([hall.capacityCount, hall.capacity], 300),
      infrastructure: hall.infrastructure || "",
      facilities: hall.facilities || "",
      equipment: hall.equipment || "",
      ticketUrl: hall.ticketUrl || "",
      eventDateTimeText: hall.eventDateTimeText || "",
      active: Boolean(hall.active ?? true),
      sortOrder: Number(hall.sortOrder || 20),
    });
  }

  // 4. Organizations (Defaults + CMS)
  for (const org of DEFAULT_ADMIN_ORGANIZATIONS) {
    upsertStructure({
      id: org.id,
      sectionType: "ORGANIZATION",
      subGroup: org.sectorKey,
      subGroupLabel: ORG_SECTOR_LABELS[org.sectorKey] || "سایر تشکل‌ها",
      title: org.name,
      subtitle: org.categoryType,
      description: org.description,
      capacityCount: org.capacityCount,
      active: org.active,
      sortOrder: org.sortOrder,
    });
  }
  for (const org of cms.organizations || []) {
    if (!org?.id) continue;
    const canonId = canonicalStructureId("ORGANIZATION", org.id);
    const sectorKey = String(org.sectorKey || org.sector_key || "MUSICIANS").trim().toUpperCase();
    upsertStructure({
      id: canonId,
      sectionType: "ORGANIZATION",
      subGroup: sectorKey,
      subGroupLabel: ORG_SECTOR_LABELS[sectorKey] || "تشکل‌ها",
      title: org.name || org.shortTitle || canonId,
      subtitle: org.categoryType || "تشکل",
      description: org.description || "",
      activitiesSummary: org.activities || "",
      address: org.contactInfo || "",
      capacityCount: resolveExplicitCapacity([org.capacityCount, org.capacity], 120),
      active: Boolean(org.active ?? true),
      sortOrder: Number(org.sortOrder || 20),
    });
  }

  // Compute live counts for each structure + assigned managers from admin registry
  const allMemberships = collectUnifiedMembershipRecords(state, auth, nowMs);
  const admins = Object.values(state.admins || {}).filter((a) => a && !a.isDeleted && !a.isRevoked);

  const structures = [];
  for (const s of structureMap.values()) {
    if (auth?.audience === "admin" && auth.admin?.role === "Org Manager") {
      if (!canAdminManageSection(auth, s.sectionType, s.id)) continue;
    }
    const matching = allMemberships.filter(
      (m) => m.sectionType === s.sectionType && (s.aliases.includes(m.sectionId) || m.canonicalSectionId === s.id)
    );
    const activeMembers = matching.filter((m) => m.status === "ACTIVE");
    const pendingRequests = matching.filter((m) => m.status === "PENDING" || m.status === "UNDER_REVIEW");
    const expiringSoon = activeMembers.filter((m) => m.isExpiringSoon);
    const expired = matching.filter((m) => m.status === "EXPIRED");
    const revoked = matching.filter((m) => m.status === "REVOKED");
    const rejected = matching.filter((m) => m.status === "REJECTED");

    const scopedManagers = admins
      .filter((a) => {
        if (s.sectionType === "ORGANIZATION" && String(a.managedOrganizationId || "") === s.id) return true;
        const mSecs = Array.isArray(a.managedSections) ? a.managedSections : [];
        return mSecs.some((ms) => ms === `${s.sectionType}:${s.id}` || ms === `${s.sectionType}:*`);
      })
      .map((a) => a.displayTitle || a.fullName || a.username);

    const combinedManagers = Array.from(new Set([...(s.assignedManagers || []), ...scopedManagers].filter(Boolean)));
    const capMetrics = computeCapacityMetrics(s.capacityCount, activeMembers.length);

    structures.push({
      ...s,
      ...capMetrics,
      categoryLabel: sectionTypeLabelFa(s.sectionType),
      assignedManagers: combinedManagers,
      activeCount: activeMembers.length,
      pendingCount: pendingRequests.length,
      expiringSoonCount: expiringSoon.length,
      expiredCount: expired.length,
      revokedCount: revoked.length,
      rejectedCount: rejected.length,
      totalRecordsCount: matching.length,
    });
  }

  structures.sort((a, b) => (a.sortOrder || 99) - (b.sortOrder || 99) || String(a.title).localeCompare(String(b.title), "fa"));

  const filterTree = buildHierarchicalFilterTree(structures, allMemberships);

  return {
    structures,
    filterTree,
    totals: {
      totalStructures: structures.length,
      organizationsCount: structures.filter((s) => s.sectionType === "ORGANIZATION").length,
      housesCount: structures.filter((s) => s.sectionType === "HOUSE").length,
      clubsCount: structures.filter((s) => s.sectionType === "CLUB").length,
      hallsCount: structures.filter((s) => s.sectionType === "HALL").length,
      totalPending: allMemberships.filter((m) => m.status === "PENDING" || m.status === "UNDER_REVIEW").length,
      totalActive: allMemberships.filter((m) => m.status === "ACTIVE").length,
      totalExpiringSoon: allMemberships.filter((m) => m.isExpiringSoon).length,
      totalExpired: allMemberships.filter((m) => m.status === "EXPIRED").length,
    },
  };
}

export function buildHierarchicalFilterTree(structures, memberships) {
  const sumStats = (list) => ({
    pendingCount: list.filter((m) => m.status === "PENDING" || m.status === "UNDER_REVIEW").length,
    activeCount: list.filter((m) => m.status === "ACTIVE").length,
    expiringSoonCount: list.filter((m) => m.isExpiringSoon).length,
    expiredCount: list.filter((m) => m.status === "EXPIRED").length,
    totalCount: list.length,
  });

  const nodes = [];
  const allStats = sumStats(memberships);
  nodes.push({
    key: "ALL",
    label: "همه بخش‌ها",
    level: 0,
    parentKey: "",
    sectionType: "ALL",
    subGroup: "",
    sectionId: "",
    ...allStats,
  });

  // 1. Organizations & sectors
  const orgStructs = structures.filter((s) => s.sectionType === "ORGANIZATION");
  const orgMems = memberships.filter((m) => m.sectionType === "ORGANIZATION");
  nodes.push({
    key: "TYPE:ORGANIZATION",
    label: "تشکل‌ها و انواع آن‌ها",
    level: 0,
    parentKey: "ALL",
    sectionType: "ORGANIZATION",
    subGroup: "",
    sectionId: "",
    ...sumStats(orgMems),
  });
  for (const [sectorKey, sectorLabel] of Object.entries(ORG_SECTOR_LABELS)) {
    const sectorStructs = orgStructs.filter((s) => s.subGroup === sectorKey);
    const sectorAliasSet = new Set(sectorStructs.flatMap((s) => s.aliases || [s.id]));
    const sectorMems = orgMems.filter((m) => sectorAliasSet.has(m.sectionId) || sectorAliasSet.has(m.canonicalSectionId));
    nodes.push({
      key: `ORG_SECTOR:${sectorKey}`,
      label: sectorLabel,
      level: 1,
      parentKey: "TYPE:ORGANIZATION",
      sectionType: "ORGANIZATION",
      subGroup: sectorKey,
      sectionId: "",
      ...sumStats(sectorMems),
    });
    for (const s of sectorStructs) {
      nodes.push({
        key: `STRUCT:ORGANIZATION:${s.id}`,
        label: s.title,
        level: 2,
        parentKey: `ORG_SECTOR:${sectorKey}`,
        sectionType: "ORGANIZATION",
        subGroup: sectorKey,
        sectionId: s.id,
        pendingCount: s.pendingCount,
        activeCount: s.activeCount,
        expiringSoonCount: s.expiringSoonCount,
        expiredCount: s.expiredCount,
        totalCount: s.totalRecordsCount,
      });
    }
  }

  // 2. Houses
  const houseStructs = structures.filter((s) => s.sectionType === "HOUSE");
  const houseMems = memberships.filter((m) => m.sectionType === "HOUSE");
  nodes.push({
    key: "TYPE:HOUSE",
    label: "خانه‌ها و زیرمجموعه‌های تخصصی",
    level: 0,
    parentKey: "ALL",
    sectionType: "HOUSE",
    subGroup: "",
    sectionId: "",
    ...sumStats(houseMems),
  });
  for (const h of houseStructs) {
    nodes.push({
      key: `STRUCT:HOUSE:${h.id}`,
      label: h.title,
      level: 1,
      parentKey: "TYPE:HOUSE",
      sectionType: "HOUSE",
      subGroup: h.subGroup,
      sectionId: h.id,
      pendingCount: h.pendingCount,
      activeCount: h.activeCount,
      expiringSoonCount: h.expiringSoonCount,
      expiredCount: h.expiredCount,
      totalCount: h.totalRecordsCount,
    });
  }

  // 3. Clubs & Societies (Public + Specialized)
  const clubStructs = structures.filter((s) => s.sectionType === "CLUB");
  const clubMems = memberships.filter((m) => m.sectionType === "CLUB");
  nodes.push({
    key: "TYPE:CLUB",
    label: "باشگاه‌ها و کلوب‌ها",
    level: 0,
    parentKey: "ALL",
    sectionType: "CLUB",
    subGroup: "",
    sectionId: "",
    ...sumStats(clubMems),
  });
  const pubClubs = clubStructs.filter((c) => c.clubTier === "PUBLIC" || c.subGroup === "PUBLIC");
  const pubAliases = new Set(pubClubs.flatMap((c) => c.aliases || [c.id]));
  const pubMems = clubMems.filter((m) => pubAliases.has(m.sectionId) || pubAliases.has(m.canonicalSectionId));
  nodes.push({
    key: "CLUB_TIER:PUBLIC",
    label: "باشگاه عمومی",
    level: 1,
    parentKey: "TYPE:CLUB",
    sectionType: "CLUB",
    subGroup: "PUBLIC",
    sectionId: "",
    ...sumStats(pubMems),
  });
  for (const c of pubClubs) {
    nodes.push({
      key: `STRUCT:CLUB:${c.id}`,
      label: c.title,
      level: 2,
      parentKey: "CLUB_TIER:PUBLIC",
      sectionType: "CLUB",
      subGroup: "PUBLIC",
      sectionId: c.id,
      pendingCount: c.pendingCount,
      activeCount: c.activeCount,
      expiringSoonCount: c.expiringSoonCount,
      expiredCount: c.expiredCount,
      totalCount: c.totalRecordsCount,
    });
  }

  const specClubs = clubStructs.filter((c) => !(c.clubTier === "PUBLIC" || c.subGroup === "PUBLIC"));
  const specAliases = new Set(specClubs.flatMap((c) => c.aliases || [c.id]));
  const specMems = clubMems.filter((m) => specAliases.has(m.sectionId) || specAliases.has(m.canonicalSectionId));
  nodes.push({
    key: "CLUB_TIER:SPECIALIZED",
    label: "باشگاه و کلوب تخصصی (پاپ، راک، کلاسیک، سنتی، محلی، تلفیقی)",
    level: 1,
    parentKey: "TYPE:CLUB",
    sectionType: "CLUB",
    subGroup: "SPECIALIZED",
    sectionId: "",
    ...sumStats(specMems),
  });
  for (const c of specClubs) {
    nodes.push({
      key: `STRUCT:CLUB:${c.id}`,
      label: c.title,
      level: 2,
      parentKey: "CLUB_TIER:SPECIALIZED",
      sectionType: "CLUB",
      subGroup: c.subGroup,
      sectionId: c.id,
      pendingCount: c.pendingCount,
      activeCount: c.activeCount,
      expiringSoonCount: c.expiringSoonCount,
      expiredCount: c.expiredCount,
      totalCount: c.totalRecordsCount,
    });
  }

  // 4. Dynamic Halls
  const hallStructs = structures.filter((s) => s.sectionType === "HALL");
  const hallMems = memberships.filter((m) => m.sectionType === "HALL");
  nodes.push({
    key: "TYPE:HALL",
    label: "تمام تالارهای واقعی",
    level: 0,
    parentKey: "ALL",
    sectionType: "HALL",
    subGroup: "",
    sectionId: "",
    ...sumStats(hallMems),
  });
  for (const hall of hallStructs) {
    nodes.push({
      key: `STRUCT:HALL:${hall.id}`,
      label: hall.title,
      level: 1,
      parentKey: "TYPE:HALL",
      sectionType: "HALL",
      subGroup: "HALL",
      sectionId: hall.id,
      pendingCount: hall.pendingCount,
      activeCount: hall.activeCount,
      expiringSoonCount: hall.expiringSoonCount,
      expiredCount: hall.expiredCount,
      totalCount: hall.totalRecordsCount,
    });
  }

  return nodes;
}

export function queryUnifiedMemberships(state, auth, query = {}, nowMs = Date.now()) {
  const catalog = buildDynamicStructureCatalog(state, auth, nowMs);
  const allRows = collectUnifiedMembershipRecords(state, auth, nowMs).map((r) => {
    const struct = catalog.structures.find(
      (s) => s.sectionType === r.sectionType && (s.aliases.includes(r.sectionId) || s.id === r.canonicalSectionId)
    );
    return {
      ...r,
      sectionTitle: r.sectionTitle || struct?.title || r.sectionId,
      categoryLabel: sectionTypeLabelFa(r.sectionType),
      subGroupLabel: struct?.subGroupLabel || r.subUnit || sectionTypeLabelFa(r.sectionType),
      subGroup: struct?.subGroup || "",
      clubTier: struct?.clubTier || "",
    };
  });

  const filterKey = String(query.filterKey || "").trim();
  const qSectionType = normalizeSectionType(query.sectionType || "");
  const qSubGroup = String(query.subGroup || "").trim();
  const qSectionId = String(query.sectionId || "").trim();
  const statusFilter = String(query.status || "ALL").trim().toUpperCase();
  const q = String(query.q || "").trim().toLowerCase();
  const newOnly = String(query.newOnly || "").toLowerCase() === "true";
  const unreviewedOnly = String(query.unreviewedOnly || "").toLowerCase() === "true";

  // Pre-build matching structure id set for hierarchical parent-includes-children filtering
  let targetStructIds = null;
  let targetType = qSectionType;
  if (filterKey && filterKey !== "ALL") {
    if (filterKey.startsWith("TYPE:")) {
      targetType = normalizeSectionType(filterKey.replace("TYPE:", ""));
    } else if (filterKey.startsWith("ORG_SECTOR:")) {
      targetType = "ORGANIZATION";
      const sector = filterKey.replace("ORG_SECTOR:", "");
      targetStructIds = new Set(
        catalog.structures
          .filter((s) => s.sectionType === "ORGANIZATION" && s.subGroup === sector)
          .flatMap((s) => s.aliases || [s.id])
      );
    } else if (filterKey === "CLUB_TIER:PUBLIC") {
      targetType = "CLUB";
      targetStructIds = new Set(
        catalog.structures
          .filter((s) => s.sectionType === "CLUB" && (s.clubTier === "PUBLIC" || s.subGroup === "PUBLIC"))
          .flatMap((s) => s.aliases || [s.id])
      );
    } else if (filterKey === "CLUB_TIER:SPECIALIZED") {
      targetType = "CLUB";
      targetStructIds = new Set(
        catalog.structures
          .filter((s) => s.sectionType === "CLUB" && s.clubTier !== "PUBLIC" && s.subGroup !== "PUBLIC")
          .flatMap((s) => s.aliases || [s.id])
      );
    } else if (filterKey.startsWith("STRUCT:")) {
      const [, st, sid] = filterKey.split(":");
      targetType = normalizeSectionType(st);
      const canon = canonicalStructureId(targetType, sid);
      const found = catalog.structures.find((s) => s.sectionType === targetType && s.id === canon);
      targetStructIds = new Set(found ? found.aliases : buildStructureAliases(targetType, canon, sid));
    }
  } else if (qSectionId) {
    const canon = canonicalStructureId(targetType, qSectionId);
    const found = catalog.structures.find(
      (s) => (!targetType || s.sectionType === targetType) && (s.id === canon || s.aliases.includes(qSectionId))
    );
    targetStructIds = new Set(found ? found.aliases : buildStructureAliases(targetType, canon, qSectionId));
  } else if (qSubGroup && targetType) {
    targetStructIds = new Set(
      catalog.structures
        .filter((s) => s.sectionType === targetType && (s.subGroup === qSubGroup || (qSubGroup === "SPECIALIZED" && s.clubTier === "SPECIALIZED")))
        .flatMap((s) => s.aliases || [s.id])
    );
  }

  const filteredByScope = allRows.filter((r) => {
    if (targetType && r.sectionType !== targetType) return false;
    if (targetStructIds && !targetStructIds.has(r.sectionId) && !targetStructIds.has(r.canonicalSectionId)) {
      return false;
    }
    return true;
  });

  const ONE_DAY_MS = 24 * 60 * 60 * 1000;
  const kpis = {
    totalRequests: filteredByScope.length,
    pendingCount: filteredByScope.filter((r) => r.status === "PENDING" || r.status === "UNDER_REVIEW").length,
    newCount: filteredByScope.filter(
      (r) => (r.status === "PENDING" || r.status === "UNDER_REVIEW") && r.requestedAtMs > 0 && (nowMs - r.requestedAtMs) <= ONE_DAY_MS
    ).length,
    unreviewedCount: filteredByScope.filter((r) => r.status === "PENDING" && !r.reviewedAt).length,
    activeCount: filteredByScope.filter((r) => r.status === "ACTIVE").length,
    expiringSoonCount: filteredByScope.filter((r) => r.isExpiringSoon).length,
    expiredCount: filteredByScope.filter((r) => r.status === "EXPIRED").length,
    rejectedCount: filteredByScope.filter((r) => r.status === "REJECTED").length,
    revokedCount: filteredByScope.filter((r) => r.status === "REVOKED").length,
    suspendedCount: filteredByScope.filter((r) => r.status === "SUSPENDED").length,
  };

  const filtered = filteredByScope.filter((r) => {
    if (statusFilter && statusFilter !== "ALL") {
      if (statusFilter === "PENDING_ALL") {
        if (r.status !== "PENDING" && r.status !== "UNDER_REVIEW") return false;
      } else if (statusFilter === "EXPIRING_SOON") {
        if (!r.isExpiringSoon) return false;
      } else if (statusFilter === "REVOKED_OR_EXPIRED") {
        if (r.status !== "REVOKED" && r.status !== "EXPIRED") return false;
      } else if (r.status !== statusFilter) {
        return false;
      }
    }
    if (newOnly && !(r.requestedAtMs > 0 && (nowMs - r.requestedAtMs) <= ONE_DAY_MS)) return false;
    if (unreviewedOnly && !(r.status === "PENDING" && !r.reviewedAt)) return false;
    if (q) {
      const hay = [
        r.userName,
        r.userPhone,
        r.sectionTitle,
        r.categoryLabel,
        r.subGroupLabel,
        r.id,
        r.userId,
        r.requestNote,
      ]
        .join(" ")
        .toLowerCase();
      const normPhoneQ = normalizeIranPhone(q);
      if (!hay.includes(q) && (!normPhoneQ || !String(r.userPhone || "").includes(normPhoneQ))) return false;
    }
    return true;
  });

  const sortBy = String(query.sortBy || "createdAt").trim();
  const sortDir = String(query.sortDir || "desc").trim().toLowerCase() === "asc" ? 1 : -1;
  const sorted = [...filtered].sort((a, b) => {
    let cmp = 0;
    switch (sortBy) {
      case "userName":
        cmp = String(a.userName || "").localeCompare(String(b.userName || ""), "fa");
        break;
      case "sectionTitle":
        cmp = String(a.sectionTitle || "").localeCompare(String(b.sectionTitle || ""), "fa");
        break;
      case "status":
        cmp = String(a.status || "").localeCompare(String(b.status || ""));
        break;
      case "endAtMs":
        cmp = (a.endAtMs || 0) - (b.endAtMs || 0);
        break;
      case "createdAt":
      default:
        cmp = (a.requestedAtMs || 0) - (b.requestedAtMs || 0);
        break;
    }
    if (cmp === 0) cmp = String(a.id || "").localeCompare(String(b.id || ""));
    return cmp * sortDir;
  });

  const safePageSize = Math.max(1, Math.min(200, Number(query.pageSize) || 25));
  const total = sorted.length;
  const totalPages = Math.max(1, Math.ceil(total / safePageSize));
  const safePage = Math.max(1, Math.min(totalPages, Number(query.page) || 1));
  const offset = (safePage - 1) * safePageSize;

  return {
    items: sorted.slice(offset, offset + safePageSize),
    allMatchingItems: sorted,
    total,
    page: safePage,
    pageSize: safePageSize,
    totalPages,
    kpis,
    filterTree: catalog.filterTree,
  };
}

export function buildMembershipDetailDossier(state, auth, { source = "SECTION", membershipId }, nowMs = Date.now()) {
  const allRows = collectUnifiedMembershipRecords(state, auth, nowMs);
  const cleanId = String(membershipId || "").trim();
  const record = allRows.find(
    (r) => r.id === cleanId && (!source || String(r.source).toUpperCase() === String(source).toUpperCase())
  ) || allRows.find((r) => r.id === cleanId);
  if (!record) return null;

  const user = Object.values(state.users || {}).find((u) => u && !u.isDeleted && u.userId === record.userId) || null;
  const showFullPii = !auth || canAdminViewApplicantPii(auth);
  const otherMemberships = allRows.filter((r) => r.userId === record.userId && r.id !== record.id);
  const auditLogs = [
    ...(state.sectionMembershipAuditLogs || []).filter((l) => l.membershipId === record.id || l.userId === record.userId),
    ...(state.auditLogs || []).filter((l) => l.targetId === record.id || l.metadata?.membershipId === record.id),
  ]
    .sort((a, b) => Date.parse(String(b.createdAt || "")) - Date.parse(String(a.createdAt || "")))
    .slice(0, 50);

  return {
    membership: record,
    applicantProfile: user
      ? {
          userId: user.userId,
          fullName: user.fullName || `${user.firstName || ""} ${user.lastName || ""}`.trim(),
          phone: showFullPii ? user.phone : maskPhoneNumber(user.phone),
          avatarUrl: user.avatarUrl || "",
          role: user.role || "USER",
          position: user.position || "PUBLIC",
          angelsStatus: user.angelsStatus || "NONE",
          primaryInstrument: user.primaryInstrument || "",
          organizationId: user.organizationId || "",
          ageGroup: user.ageGroup || "",
          goalSummary: user.goalSummary || "",
          isRevoked: Boolean(user.isRevoked),
          createdAt: user.createdAt || "",
          lastActiveAt: user.lastActiveAt || user.updatedAt || "",
        }
      : null,
    otherMemberships,
    auditLogs,
  };
}

function formatDateBucketIso(isoOrMs) {
  const ms = typeof isoOrMs === "number" ? isoOrMs : Date.parse(String(isoOrMs || ""));
  if (!ms || Number.isNaN(ms)) return "";
  return new Date(ms).toISOString().slice(0, 10);
}

export function buildAdminAnalyticsReport(state, auth, nowMs = Date.now()) {
  const catalog = buildDynamicStructureCatalog(state, auth, nowMs);
  const allRows = collectUnifiedMembershipRecords(state, auth, nowMs);
  const users = Object.values(state.users || {}).filter((u) => u && !u.isDeleted);
  const admins = Object.values(state.admins || {}).filter((a) => a && !a.isDeleted);
  const crmAccounts = buildUnifiedCrmMembers(state, nowMs, auth, { includeStandaloneAdmins: true });
  const uniqueMemberUserIds = new Set(allRows.filter((r) => r.status === "ACTIVE").map((r) => r.userId));

  const categoryBreakdown = ["ORGANIZATION", "HOUSE", "CLUB", "HALL"].map((st) => {
    const structs = catalog.structures.filter((s) => s.sectionType === st);
    const mems = allRows.filter((m) => m.sectionType === st);
    const finiteCap = structs.filter((s) => !s.isUnlimited).reduce((acc, s) => acc + (s.capacityCount || 0), 0);
    return {
      sectionType: st,
      label: sectionTypeLabelFa(st),
      structuresCount: structs.length,
      totalCapacity: finiteCap,
      activeCount: mems.filter((m) => m.status === "ACTIVE").length,
      pendingCount: mems.filter((m) => m.status === "PENDING" || m.status === "UNDER_REVIEW").length,
      expiringSoonCount: mems.filter((m) => m.isExpiringSoon).length,
      expiredCount: mems.filter((m) => m.status === "EXPIRED").length,
      rejectedCount: mems.filter((m) => m.status === "REJECTED").length,
      revokedCount: mems.filter((m) => m.status === "REVOKED").length,
    };
  });

  // Manager performance aggregation from sectionMembershipAuditLogs + auditLogs
  const managerStatsMap = new Map();
  const bumpManager = (actorUsername, actorRole, field, createdAt) => {
    const key = String(actorUsername || "system").trim() || "system";
    const cur = managerStatsMap.get(key) || {
      actorUsername: key,
      actorRole: actorRole || "",
      approvals: 0,
      rejections: 0,
      renewals: 0,
      revocations: 0,
      totalActions: 0,
      lastActionAt: "",
    };
    if (field) cur[field] += 1;
    cur.totalActions += 1;
    if (createdAt && (!cur.lastActionAt || createdAt > cur.lastActionAt)) {
      cur.lastActionAt = createdAt;
    }
    managerStatsMap.set(key, cur);
  };
  for (const log of state.sectionMembershipAuditLogs || []) {
    const act = String(log.action || "").toUpperCase();
    if (act === "APPROVE") bumpManager(log.actorUsername, log.actorRole, "approvals", log.createdAt);
    else if (act === "REJECT") bumpManager(log.actorUsername, log.actorRole, "rejections", log.createdAt);
    else if (act === "RENEW") bumpManager(log.actorUsername, log.actorRole, "renewals", log.createdAt);
    else if (act === "REVOKE" || act === "CANCEL") bumpManager(log.actorUsername, log.actorRole, "revocations", log.createdAt);
  }

  // Real DB-extracted registration & membership date trends (last 14 active dates)
  const regBucketMap = new Map();
  for (const u of users) {
    const d = formatDateBucketIso(u.createdAt);
    if (d) regBucketMap.set(d, (regBucketMap.get(d) || 0) + 1);
  }
  const registrationTrend = Array.from(regBucketMap.entries())
    .sort((a, b) => a[0].localeCompare(b[0]))
    .slice(-14)
    .map(([date, count]) => ({ date, count }));

  const memBucketMap = new Map();
  for (const r of allRows) {
    const d = formatDateBucketIso(r.createdAt || r.requestedAtMs);
    if (!d) continue;
    const cur = memBucketMap.get(d) || { date: d, total: 0, active: 0, pending: 0, expired: 0 };
    cur.total += 1;
    if (r.status === "ACTIVE") cur.active += 1;
    else if (r.status === "PENDING" || r.status === "UNDER_REVIEW") cur.pending += 1;
    else if (r.status === "EXPIRED") cur.expired += 1;
    memBucketMap.set(d, cur);
  }
  const membershipTrend = Array.from(memBucketMap.values())
    .sort((a, b) => a.date.localeCompare(b.date))
    .slice(-14);

  const finiteStructures = catalog.structures.filter((s) => !s.isUnlimited);
  const totalCapacityAllStructures = finiteStructures.reduce((acc, s) => acc + (s.capacityCount || 0), 0);
  const totalOccupiedSlots = finiteStructures.reduce((acc, s) => acc + (s.activeCount || 0), 0);
  const overallUtilizationPercent = totalCapacityAllStructures > 0
    ? Math.round((totalOccupiedSlots * 1000) / totalCapacityAllStructures) / 10
    : 0;

  return {
    generatedAt: new Date(nowMs).toISOString(),
    userStats: {
      totalUsers: users.length,
      totalUnifiedAccounts: crmAccounts.length,
      totalAdmins: admins.length,
      activeAdminsCount: admins.filter((a) => !a.isRevoked).length,
      ordinaryUsersCount: crmAccounts.filter((m) => m.isOrdinaryUser).length,
      verifiedPhoneUsers: users.filter((u) => Boolean(u.phoneVerified)).length,
      activeStructureMembersUsers: uniqueMemberUserIds.size,
      totalMembershipRecords: allRows.length,
      pendingRequestsCount: allRows.filter((r) => r.status === "PENDING" || r.status === "UNDER_REVIEW").length,
      activeMembershipsCount: allRows.filter((r) => r.status === "ACTIVE").length,
      expiringSoonCount: allRows.filter((r) => r.isExpiringSoon).length,
      expiredCount: allRows.filter((r) => r.status === "EXPIRED").length,
      rejectedCount: allRows.filter((r) => r.status === "REJECTED").length,
      revokedCount: allRows.filter((r) => r.status === "REVOKED").length,
      totalCapacityAllStructures,
      totalOccupiedSlots,
      overallUtilizationPercent,
    },
    categoryBreakdown,
    registrationTrend,
    membershipTrend,
    structures: catalog.structures,
    managerPerformance: Array.from(managerStatsMap.values()).sort((a, b) => b.totalActions - a.totalActions),
  };
}

function csvSafeCell(val) {
  const s = String(val ?? "");
  const safe = /^[=+\-@\t\r]/.test(s) ? `'${s}` : s;
  return `"${safe.replace(/"/g, '""')}"`;
}

export function buildMembershipsCsv(rows = []) {
  const header = [
    "ردیف",
    "شناسه رکورد",
    "نام و نام خانوادگی",
    "شماره تماس",
    "بخش / ساختار",
    "دسته اصلی",
    "زیرمجموعه",
    "وضعیت",
    "تاریخ ثبت",
    "تاریخ شروع اعتبار",
    "تاریخ پایان اعتبار",
    "روزهای باقی‌مانده",
    "تعداد تمدید",
    "تأییدکننده",
    "دلیل رد یا لغو",
  ];
  const statusFa = (st) => {
    switch (String(st || "").toUpperCase()) {
      case "ACTIVE": return "تأییدشده / فعال";
      case "PENDING": return "در انتظار بررسی";
      case "UNDER_REVIEW": return "در حال بررسی";
      case "EXPIRED": return "منقضی‌شده";
      case "REVOKED": return "لغوشده";
      case "REJECTED": return "ردشده";
      case "SUSPENDED": return "معلق";
      default: return st || "";
    }
  };
  const lines = [header.map(csvSafeCell).join(",")];
  rows.forEach((r, idx) => {
    lines.push(
      [
        idx + 1,
        r.id,
        r.userName,
        r.userPhone,
        r.sectionTitle,
        r.categoryLabel || sectionTypeLabelFa(r.sectionType),
        r.subGroupLabel || r.subUnit || "",
        statusFa(r.status),
        r.createdAt || "",
        r.startAt || "",
        r.endAt || "",
        r.daysRemaining >= 0 ? r.daysRemaining : "نامحدود/قدیمی",
        r.renewalCount || 0,
        r.approvedBy || r.reviewedBy || "",
        r.rejectionReason || r.cancellationReason || r.adminNote || "",
      ]
        .map(csvSafeCell)
        .join(",")
    );
  });
  return `\uFEFF${lines.join("\r\n")}`;
}

function formatReadableDateForExport(isoStr) {
  const s = String(isoStr || "").trim();
  if (!s) return "—";
  const ms = Date.parse(s);
  if (Number.isNaN(ms)) return s;
  try {
    const fmt = new Intl.DateTimeFormat("fa-IR-u-ca-persian-nu-latn", {
      year: "numeric",
      month: "2-digit",
      day: "2-digit",
      hour: "2-digit",
      minute: "2-digit",
      hour12: false,
      timeZone: "Asia/Tehran",
    }).format(new Date(ms));
    return fmt;
  } catch {
    return new Date(ms).toISOString().replace("T", " ").slice(0, 16);
  }
}

function membershipStatusFa(st) {
  switch (String(st || "").toUpperCase()) {
    case "ACTIVE": return "فعال";
    case "PENDING": return "در انتظار بررسی";
    case "UNDER_REVIEW": return "در حال بررسی";
    case "EXPIRED": return "منقضی‌شده";
    case "REVOKED": return "لغوشده";
    case "REJECTED": return "ردشده";
    case "SUSPENDED": return "معلق";
    default: return st || "نامشخص";
  }
}

function capacityStatusFa(st) {
  switch (String(st || "").toUpperCase()) {
    case "UNLIMITED": return "نامحدود";
    case "AVAILABLE": return "دارای ظرفیت";
    case "NEAR_FULL": return "نزدیک به تکمیل";
    case "FULL": return "تکمیل";
    case "OVER_CAPACITY": return "بیش از ظرفیت";
    default: return st || "نامشخص";
  }
}

function txtCell(v) {
  return { value: String(v ?? ""), type: "text" };
}

function numCell(v) {
  return { value: Number(v) || 0, type: "number" };
}

export const XLSX_EXPORT_DATASETS = [
  "APPLICATIONS",
  "ACTIVE_MEMBERS",
  "STRUCTURES",
  "USERS",
  "ADMINS",
  "CAPACITIES",
];

/**
 * Generates a real OOXML (.xlsx) workbook Buffer for any of the 6 MOK datasets.
 * Honors active filters & caller RBAC permissions, preserves leading-zero phone numbers as Text,
 * preserves IDs, formats readable dates, and guarantees zero duplicate rows.
 */
export function buildUnifiedXlsxDataset({ state, auth, dataset = "APPLICATIONS", query = {}, nowMs = Date.now() }) {
  const ds = String(dataset || "APPLICATIONS").trim().toUpperCase();
  if (!XLSX_EXPORT_DATASETS.includes(ds)) {
    return {
      ok: false,
      status: 400,
      code: "INVALID_EXPORT_DATASET",
      message: "نوع خروجی اکسل انتخاب‌شده معتبر نیست.",
    };
  }
  const isOwnerOrAdmin = auth?.admin?.role === "Owner" || auth?.admin?.role === "Admin";
  if (ds === "ADMINS" && !isOwnerOrAdmin && !hasAdminPermission(auth, ["USERS", "ADMINS"])) {
    return {
      ok: false,
      status: 403,
      code: "FORBIDDEN_EXPORT_ADMINS",
      message: "شما مجوز دریافت خروجی اکسل مدیران سیستم را ندارید.",
    };
  }
  if (ds === "USERS" && auth?.admin?.role !== "Owner" && auth?.admin?.role !== "Org Manager" && !hasAdminPermission(auth, ["USERS", "REQUESTS", "PAGES"])) {
    return {
      ok: false,
      status: 403,
      code: "FORBIDDEN_EXPORT_USERS",
      message: "شما مجوز دریافت خروجی اکسل بانک کاربران را ندارید.",
    };
  }

  const dateTag = new Date(nowMs).toISOString().slice(0, 10);
  let sheetName = "گزارش MOK";
  let headers = [];
  let rows = [];
  let filename = `mok-${ds.toLowerCase()}-${dateTag}.xlsx`;

  if (ds === "APPLICATIONS" || ds === "ACTIVE_MEMBERS") {
    const effectiveQuery = {
      ...query,
      status: ds === "ACTIVE_MEMBERS" ? "ACTIVE" : (query.status || "ALL"),
      page: 1,
      pageSize: 50000,
    };
    const res = queryUnifiedMemberships(state, auth, effectiveQuery, nowMs);
    sheetName = ds === "ACTIVE_MEMBERS" ? "اعضای فعال MOK" : "درخواست‌های عضویت MOK";
    headers = [
      "ردیف",
      "شناسه عضویت",
      "شناسه کاربر",
      "نام و نام خانوادگی",
      "شماره تماس",
      "دسته ساختار",
      "عنوان ساختار",
      "زیرگروه",
      "وضعیت عضویت",
      "تاریخ ثبت",
      "تاریخ شروع اعتبار",
      "تاریخ پایان اعتبار",
      "روزهای باقی‌مانده",
      "تعداد تمدید",
      "تأییدکننده / بررسی‌کننده",
      "یادداشت / دلیل",
    ];
    const seenIds = new Set();
    res.allMatchingItems.forEach((r) => {
      if (!r.id || seenIds.has(r.id)) return;
      seenIds.add(r.id);
      const idx = rows.length + 1;
      rows.push([
        numCell(idx),
        txtCell(r.id),
        txtCell(r.userId),
        txtCell(r.userName),
        txtCell(r.userPhone),
        txtCell(r.categoryLabel || sectionTypeLabelFa(r.sectionType)),
        txtCell(r.sectionTitle),
        txtCell(r.subGroupLabel || r.subUnit || "—"),
        txtCell(membershipStatusFa(r.status)),
        txtCell(formatReadableDateForExport(r.createdAt)),
        txtCell(formatReadableDateForExport(r.startAt)),
        txtCell(formatReadableDateForExport(r.endAt)),
        r.daysRemaining >= 0 ? numCell(r.daysRemaining) : txtCell("نامحدود/قدیمی"),
        numCell(r.renewalCount || 0),
        txtCell(r.approvedBy || r.reviewedBy || "—"),
        txtCell(r.rejectionReason || r.cancellationReason || r.adminNote || "—"),
      ]);
    });
  } else if (ds === "STRUCTURES" || ds === "CAPACITIES") {
    const catalog = buildDynamicStructureCatalog(state, auth, nowMs);
    const filterType = normalizeSectionType(query.sectionType || "");
    const searchQ = String(query.q || "").trim().toLowerCase();
    const filteredStructs = catalog.structures.filter((s) => {
      if (filterType && s.sectionType !== filterType) return false;
      if (searchQ && !`${s.title} ${s.id} ${s.subGroupLabel}`.toLowerCase().includes(searchQ)) return false;
      return true;
    });
    sheetName = ds === "CAPACITIES" ? "ظرفیت یکپارچه ساختارها" : "ساختارهای MOK";
    headers = ds === "CAPACITIES"
      ? [
          "ردیف",
          "شناسه ساختار",
          "نوع ساختار",
          "نام ساختار",
          "ظرفیت کل",
          "اعضای فعال",
          "ظرفیت باقی‌مانده",
          "درخواست‌های در انتظار",
          "درصد تکمیل",
          "وضعیت ظرفیت",
          "نمایش / عضویت فعال",
        ]
      : [
          "ردیف",
          "شناسه ساختار",
          "نوع ساختار",
          "نام ساختار",
          "زیرگروه / بخش",
          "ظرفیت کل",
          "اعضای فعال",
          "درخواست‌های در انتظار",
          "در حال انقضا / منقضی",
          "وضعیت نمایش",
          "مدیران منتسب",
        ];
    const seenKeys = new Set();
    filteredStructs.forEach((s) => {
      const k = `${s.sectionType}:${s.id}`;
      if (seenKeys.has(k)) return;
      seenKeys.add(k);
      const idx = rows.length + 1;
      if (ds === "CAPACITIES") {
        rows.push([
          numCell(idx),
          txtCell(s.id),
          txtCell(sectionTypeLabelFa(s.sectionType)),
          txtCell(s.title),
          s.isUnlimited ? txtCell("نامحدود") : numCell(s.capacityCount),
          numCell(s.activeCount),
          s.isUnlimited ? txtCell("نامحدود") : numCell(s.remainingCapacity),
          numCell(s.pendingCount),
          txtCell(s.isUnlimited ? "نامحدود" : `${s.utilizationPercent}%`),
          txtCell(capacityStatusFa(s.capacityStatus)),
          txtCell(s.active ? "فعال" : "غیرفعال"),
        ]);
      } else {
        rows.push([
          numCell(idx),
          txtCell(s.id),
          txtCell(sectionTypeLabelFa(s.sectionType)),
          txtCell(s.title),
          txtCell(s.subGroupLabel || "—"),
          s.isUnlimited ? txtCell("نامحدود") : numCell(s.capacityCount),
          numCell(s.activeCount),
          numCell(s.pendingCount),
          txtCell(`${s.expiringSoonCount || 0} / ${s.expiredCount || 0}`),
          txtCell(s.active ? "فعال و قابل نمایش" : "مخفی / غیرفعال"),
          txtCell((s.assignedManagers || []).join("، ") || "مدیریت مرکزی"),
        ]);
      }
    });
  } else if (ds === "USERS") {
    const allMembers = buildUnifiedCrmMembers(state, nowMs, auth, { includeStandaloneAdmins: true });
    const res = filterAndSortCrmMembers(allMembers, { ...query, page: 1, pageSize: 50000 }, nowMs);
    sheetName = "تمامی کاربران MOK";
    headers = [
      "ردیف",
      "شناسه کاربر",
      "نام کاربری",
      "نام و نام خانوادگی",
      "شماره تماس",
      "نقش کاربری",
      "نوع حساب",
      "وضعیت حساب",
      "تاریخ ثبت‌نام",
      "تعداد کل عضویت‌ها",
      "عضویت‌های فعال",
      "در انتظار / منقضی / لغوشده",
      "ساختارهای مرتبط",
    ];
    const seenUids = new Set();
    res.allMatchingMembers.forEach((m) => {
      if (!m.userId || seenUids.has(m.userId)) return;
      seenUids.add(m.userId);
      const idx = rows.length + 1;
      rows.push([
        numCell(idx),
        txtCell(m.userId),
        txtCell(m.publicUsername || m.adminUsername || "—"),
        txtCell(m.fullName),
        txtCell(m.phone || "—"),
        txtCell(m.roleLabel || m.role),
        txtCell(m.isAdminAccount ? "مدیر سیستم" : m.isOrdinaryUser ? "کاربر عادی" : "عضو ساختار"),
        txtCell(m.isRevoked ? "مسدود / تعلیق" : m.accountActivityStatus === "ACTIVE" ? "فعال" : "کم‌فعالیت"),
        txtCell(formatReadableDateForExport(m.createdAt)),
        numCell(m.membershipCount || 0),
        numCell(m.activeMembershipCount || 0),
        txtCell(`${m.pendingMembershipCount || 0} / ${m.expiredMembershipCount || 0} / ${m.revokedMembershipCount || 0}`),
        txtCell(m.membershipDestinationSummary || "—"),
      ]);
    });
  } else if (ds === "ADMINS") {
    const allMembers = buildUnifiedCrmMembers(state, nowMs, auth, { includeStandaloneAdmins: true });
    const res = filterAndSortCrmMembers(allMembers, { ...query, accountCategory: "ADMINS", page: 1, pageSize: 5000 }, nowMs);
    sheetName = "مدیران MOK";
    headers = [
      "ردیف",
      "شناسه",
      "نام کاربری مدیریتی",
      "نام و نام خانوادگی",
      "شماره تماس",
      "نقش RBAC",
      "دسترسی‌ها",
      "وضعیت حساب",
      "تاریخ ثبت",
    ];
    const seenAdminKeys = new Set();
    res.allMatchingMembers.forEach((a) => {
      const k = a.adminUsername || a.userId;
      if (!k || seenAdminKeys.has(k)) return;
      seenAdminKeys.add(k);
      const idx = rows.length + 1;
      rows.push([
        numCell(idx),
        txtCell(a.linkedAdminId || a.userId),
        txtCell(a.adminUsername || a.publicUsername || "—"),
        txtCell(a.fullName),
        txtCell(a.phone || "—"),
        txtCell(a.roleLabel || a.role),
        txtCell((a.adminPermissions || []).join("، ") || "استاندارد"),
        txtCell(a.isRevoked ? "غیرفعال / لغوشده" : "فعال"),
        txtCell(formatReadableDateForExport(a.createdAt)),
      ]);
    });
  }

  const buffer = buildXlsxWorkbookBuffer({ sheetName, headers, rows });
  return {
    ok: true,
    status: 200,
    data: {
      dataset: ds,
      sheetName,
      filename,
      count: rows.length,
      buffer,
    },
  };
}
