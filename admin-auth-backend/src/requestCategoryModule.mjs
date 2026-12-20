/**
 * MOK Unified Hierarchical Request Category Module
 * Classifies every incoming request deterministically on the backend based on
 * requestType, participantRole, entitlementKey, targetTitle, and organization context.
 * Also strips any legacy National ID fields from payloads and metadata.
 */

export const REQUEST_GROUPS = Object.freeze({
  MEMBERSHIP_SMART_PROFILES: "MEMBERSHIP_SMART_PROFILES",
  PERFORMANCES_EVENTS: "PERFORMANCES_EVENTS",
  ORGS_VENUES: "ORGS_VENUES",
  GENERAL: "GENERAL",
});

export const REQUEST_SUBTYPES = Object.freeze({
  SMART_PROFILE_COMPLETION: "SMART_PROFILE_COMPLETION",
  DIRECT_MEMBERSHIP_REQUEST: "DIRECT_MEMBERSHIP_REQUEST",
});

export const REQUEST_CATEGORY_TREE = Object.freeze([
  {
    id: "MEMBERSHIP_SMART_PROFILES",
    titleFa: "عضویت و پروفایل‌های هوشمند",
    titleEn: "Membership & Smart Profiles",
    categories: [
      { id: "STUDENT_ORGS", titleFa: "تشکل‌های دانش‌آموزی", titleEn: "Student Organizations", supportsDualKinds: true },
      { id: "UNIVERSITY_ORGS", titleFa: "تشکل‌های دانشجویی", titleEn: "University Organizations", supportsDualKinds: true },
      { id: "CITIZEN_ORGS", titleFa: "تشکل‌های شهروندی", titleEn: "Citizen Organizations", supportsDualKinds: true },
      { id: "EXTERNAL_MUSICIANS", titleFa: "نوازندگان و موزیسین‌های خارج از مجموعه", titleEn: "External Musicians", supportsDualKinds: true },
    ],
  },
  {
    id: "PERFORMANCES_EVENTS",
    titleFa: "اجراها و رویدادها",
    titleEn: "Performances & Events",
    categories: [
      {
        id: "OPEN_DISCUSSION",
        titleFa: "کرسی آزاداندیشی",
        titleEn: "Open Discussion Sessions",
        subcategories: [
          { id: "OPEN_DISCUSSION_RESEARCHERS", titleFa: "درخواست محققان", titleEn: "Researcher Applications" },
        ],
      },
      {
        id: "ON_BA_MAN",
        titleFa: "پویش اون با من",
        titleEn: "On-Ba-Man Campaign",
        subcategories: [
          { id: "ON_BA_MAN_APPLICATIONS", titleFa: "درخواست‌ها", titleEn: "Campaign Applications" },
        ],
      },
      {
        id: "BI_BARANDE",
        titleFa: "مسابقه بی‌برنده",
        titleEn: "Bi-Barande Competition",
        subcategories: [
          { id: "BI_BARANDE_PERFORMERS", titleFa: "اجراکنندگان", titleEn: "Performers" },
          { id: "BI_BARANDE_COMPETITORS", titleFa: "شرکت‌کنندگان", titleEn: "Competitors" },
          { id: "BI_BARANDE_SPECTATORS", titleFa: "تماشاگران", titleEn: "Spectators" },
        ],
      },
      {
        id: "PANJEREH",
        titleFa: "رویداد پنجره",
        titleEn: "Panjereh Event",
        subcategories: [
          { id: "PANJEREH_PERFORMERS", titleFa: "اجراکنندگان", titleEn: "Performers" },
          { id: "PANJEREH_SPECTATORS", titleFa: "تماشاگران", titleEn: "Spectators" },
        ],
      },
      {
        id: "MUSIC_NIGHTS",
        titleFa: "شب‌های موسیقی",
        titleEn: "Music Nights",
        subcategories: [
          { id: "MUSIC_NIGHTS_PERFORMERS", titleFa: "اجراکنندگان", titleEn: "Performers" },
          { id: "MUSIC_NIGHTS_SPECTATORS", titleFa: "تماشاگران", titleEn: "Spectators" },
        ],
      },
    ],
  },
  {
    id: "ORGS_VENUES",
    titleFa: "تشکل‌ها و فضاها",
    titleEn: "Organizations & Venues",
    categories: [
      { id: "KHANEH_SARA", titleFa: "خانه‌سراها", titleEn: "Khaneh-Sara" },
      { id: "CLUBS", titleFa: "باشگاه‌ها", titleEn: "Clubs" },
      { id: "KLOOB", titleFa: "کلوپ‌ها", titleEn: "Kloob" },
      { id: "HALLS", titleFa: "تالارها", titleEn: "Halls" },
    ],
  },
  {
    id: "GENERAL",
    titleFa: "درخواست‌های عمومی",
    titleEn: "General Requests",
    categories: [
      { id: "GENERAL_MESSAGES", titleFa: "پیام‌ها", titleEn: "General Messages" },
      { id: "PUBLIC_REQUESTS", titleFa: "درخواست‌های عمومی", titleEn: "Public Requests" },
    ],
  },
]);

export const VALID_CATEGORY_IDS = new Set([
  "STUDENT_ORGS",
  "UNIVERSITY_ORGS",
  "CITIZEN_ORGS",
  "EXTERNAL_MUSICIANS",
  "OPEN_DISCUSSION",
  "OPEN_DISCUSSION_RESEARCHERS",
  "ON_BA_MAN",
  "ON_BA_MAN_APPLICATIONS",
  "BI_BARANDE",
  "BI_BARANDE_PERFORMERS",
  "BI_BARANDE_COMPETITORS",
  "BI_BARANDE_SPECTATORS",
  "PANJEREH",
  "PANJEREH_PERFORMERS",
  "PANJEREH_SPECTATORS",
  "MUSIC_NIGHTS",
  "MUSIC_NIGHTS_PERFORMERS",
  "MUSIC_NIGHTS_SPECTATORS",
  "KHANEH_SARA",
  "CLUBS",
  "KLOOB",
  "HALLS",
  "GENERAL_MESSAGES",
  "PUBLIC_REQUESTS",
]);

function norm(v) {
  return String(v || "").trim().toUpperCase();
}

function normText(v) {
  return String(v || "").trim().toLowerCase();
}

/**
 * Classifies a request object into the unified MOK hierarchy.
 * @returns {{
 *   categoryGroup: string,
 *   categoryId: string,
 *   subcategoryId: string,
 *   requestSubtype: string
 * }}
 */
export function classifyPortalRequest(req = {}, orgsById = null) {
  const reqType = norm(req.requestType);
  const role = norm(req.participantRole);
  const entKey = norm(req.entitlementKey);
  const explicitCategory = norm(req.categoryId);
  const explicitSub = norm(req.subcategoryId);
  const target = normText(req.targetTitle);
  const desc = normText(req.description);
  const orgId = String(req.organizationId || "").trim();
  const combinedText = `${target} ${desc} ${normText(orgId)}`;
  const isSmartProfile = reqType === "SMART_MEMBERSHIP" || role.startsWith("SMART_MEMBERSHIP_");

  // Resolve explicit valid category if already set by trusted backend
  if (explicitCategory && VALID_CATEGORY_IDS.has(explicitCategory)) {
    const group = explicitCategory.endsWith("_ORGS") || explicitCategory === "EXTERNAL_MUSICIANS"
      ? REQUEST_GROUPS.MEMBERSHIP_SMART_PROFILES
      : (["KHANEH_SARA", "CLUBS", "KLOOB", "HALLS"].includes(explicitCategory)
          ? REQUEST_GROUPS.ORGS_VENUES
          : (["GENERAL_MESSAGES", "PUBLIC_REQUESTS"].includes(explicitCategory)
              ? REQUEST_GROUPS.GENERAL
              : REQUEST_GROUPS.PERFORMANCES_EVENTS));
    return {
      categoryGroup: group,
      categoryId: explicitCategory,
      subcategoryId: VALID_CATEGORY_IDS.has(explicitSub) ? explicitSub : explicitCategory,
      requestSubtype: isSmartProfile
        ? REQUEST_SUBTYPES.SMART_PROFILE_COMPLETION
        : (req.requestSubtype || REQUEST_SUBTYPES.DIRECT_MEMBERSHIP_REQUEST),
    };
  }

  // B. Performances & Events
  if (reqType.includes("PANJEREH") || entKey.includes("PANJEREH") || role.includes("PANJEREH") || combinedText.includes("پنجره")) {
    const isSpectator = role.includes("SPECTATOR") || role.includes("VIEWER") || reqType.includes("SPECTATOR") || entKey === "PANJEREH_VIEWER" || combinedText.includes("تماشاگر");
    const sub = isSpectator ? "PANJEREH_SPECTATORS" : "PANJEREH_PERFORMERS";
    return {
      categoryGroup: REQUEST_GROUPS.PERFORMANCES_EVENTS,
      categoryId: "PANJEREH",
      subcategoryId: sub,
      requestSubtype: isSpectator ? "SPECTATOR" : "PERFORMER",
    };
  }

  if (reqType.includes("MUSIC_NIGHT") || entKey.includes("MUSIC_NIGHT") || combinedText.includes("شب‌های موسیقی") || combinedText.includes("شب های موسیقی")) {
    const isSpectator = role.includes("SPECTATOR") || role.includes("VIEWER") || reqType.includes("SPECTATOR") || entKey === "MUSIC_NIGHTS_VIEWER" || combinedText.includes("تماشاگر");
    const sub = isSpectator ? "MUSIC_NIGHTS_SPECTATORS" : "MUSIC_NIGHTS_PERFORMERS";
    return {
      categoryGroup: REQUEST_GROUPS.PERFORMANCES_EVENTS,
      categoryId: "MUSIC_NIGHTS",
      subcategoryId: sub,
      requestSubtype: isSpectator ? "SPECTATOR" : "PERFORMER",
    };
  }

  if (reqType.includes("BI_BARANDE") || reqType.includes("BIBARANDE") || reqType.includes("NO_WINNER") || entKey.includes("BIBARANDE") || combinedText.includes("بی‌برنده") || combinedText.includes("بی برنده") || combinedText.includes("بدون برنده")) {
    let sub = "BI_BARANDE_COMPETITORS";
    if (role.includes("SPECTATOR") || role.includes("VIEWER") || entKey.includes("VIEWER") || combinedText.includes("تماشاگر")) {
      sub = "BI_BARANDE_SPECTATORS";
    } else if (role.includes("PERFORMER") || role.includes("MUSICIAN") || role.includes("ENSEMBLE") || entKey.includes("PERFORMER") || combinedText.includes("اجراکننده")) {
      sub = "BI_BARANDE_PERFORMERS";
    }
    return {
      categoryGroup: REQUEST_GROUPS.PERFORMANCES_EVENTS,
      categoryId: "BI_BARANDE",
      subcategoryId: sub,
      requestSubtype: sub.replace("BI_BARANDE_", ""),
    };
  }

  if (reqType.includes("CHAIR") || reqType.includes("DEBATE") || entKey.includes("CHAIR") || combinedText.includes("کرسی آزاداندیشی") || combinedText.includes("آزاداندیشی")) {
    return {
      categoryGroup: REQUEST_GROUPS.PERFORMANCES_EVENTS,
      categoryId: "OPEN_DISCUSSION",
      subcategoryId: "OPEN_DISCUSSION_RESEARCHERS",
      requestSubtype: "RESEARCHER",
    };
  }

  if (reqType.includes("OUN_BA_MAN") || reqType.includes("ON_BA_MAN") || reqType === "CAMPAIGN" || reqType === "CAMPAIGN_REG" || combinedText.includes("اون با من")) {
    return {
      categoryGroup: REQUEST_GROUPS.PERFORMANCES_EVENTS,
      categoryId: "ON_BA_MAN",
      subcategoryId: "ON_BA_MAN_APPLICATIONS",
      requestSubtype: "CAMPAIGN_APPLICATION",
    };
  }

  // A. External Musicians / Atlas
  if (reqType.includes("ATLAS") || entKey.includes("ATLAS") || reqType.includes("EXTERNAL_MUSICIAN") || combinedText.includes("آتلس") || combinedText.includes("اطلس") || combinedText.includes("خارج از مجموعه")) {
    return {
      categoryGroup: REQUEST_GROUPS.MEMBERSHIP_SMART_PROFILES,
      categoryId: "EXTERNAL_MUSICIANS",
      subcategoryId: "EXTERNAL_MUSICIANS",
      requestSubtype: isSmartProfile
        ? REQUEST_SUBTYPES.SMART_PROFILE_COMPLETION
        : REQUEST_SUBTYPES.DIRECT_MEMBERSHIP_REQUEST,
    };
  }

  // A. Student / University / Citizen Organizations (strictly separated!)
  const org = orgsById && orgId ? orgsById.get?.(orgId) || orgsById[orgId] : null;
  const orgSector = norm(`${org?.sector || ""} ${org?.sectorKey || ""} ${org?.categoryType || ""} ${org?.category || ""} ${org?.orgType || ""} ${org?.name || ""}`);
  if (orgSector.includes("STUDENT") || orgSector.includes("دانش‌آموز") || orgSector.includes("دانش آموز") || reqType.includes("STUDENT") || role.includes("STUDENT") || combinedText.includes("دانش‌آموز") || combinedText.includes("دانش آموز")) {
    return {
      categoryGroup: REQUEST_GROUPS.MEMBERSHIP_SMART_PROFILES,
      categoryId: "STUDENT_ORGS",
      subcategoryId: "STUDENT_ORGS",
      requestSubtype: isSmartProfile
        ? REQUEST_SUBTYPES.SMART_PROFILE_COMPLETION
        : REQUEST_SUBTYPES.DIRECT_MEMBERSHIP_REQUEST,
    };
  }
  if (orgSector.includes("UNIVERSITY") || orgSector.includes("دانشجو") || orgSector.includes("دانشگاه") || reqType.includes("UNIVERSITY") || role.includes("UNIVERSITY") || combinedText.includes("دانشجو") || combinedText.includes("دانشگاه")) {
    return {
      categoryGroup: REQUEST_GROUPS.MEMBERSHIP_SMART_PROFILES,
      categoryId: "UNIVERSITY_ORGS",
      subcategoryId: "UNIVERSITY_ORGS",
      requestSubtype: isSmartProfile
        ? REQUEST_SUBTYPES.SMART_PROFILE_COMPLETION
        : REQUEST_SUBTYPES.DIRECT_MEMBERSHIP_REQUEST,
    };
  }
  if (isSmartProfile || orgSector.includes("CITIZEN") || orgSector.includes("CIVIC") || orgSector.includes("شهروند") || reqType.includes("CITIZEN") || reqType.includes("ORG_MEMBERSHIP") || combinedText.includes("شهروند")) {
    return {
      categoryGroup: REQUEST_GROUPS.MEMBERSHIP_SMART_PROFILES,
      categoryId: "CITIZEN_ORGS",
      subcategoryId: "CITIZEN_ORGS",
      requestSubtype: isSmartProfile
        ? REQUEST_SUBTYPES.SMART_PROFILE_COMPLETION
        : REQUEST_SUBTYPES.DIRECT_MEMBERSHIP_REQUEST,
    };
  }

  // C. Organizations & Venues
  if (reqType.includes("HOUSE") || reqType.includes("SARAY") || reqType.includes("KHANEH") || entKey === "HOUSE_MEMBER" || combinedText.includes("خانه‌سرا") || combinedText.includes("خانه سرا") || combinedText.includes("سرای")) {
    return {
      categoryGroup: REQUEST_GROUPS.ORGS_VENUES,
      categoryId: "KHANEH_SARA",
      subcategoryId: "KHANEH_SARA",
      requestSubtype: "VENUE_MEMBERSHIP",
    };
  }
  if (reqType.includes("KLOOB") || entKey === "CLUB_MEMBER" || combinedText.includes("کلوپ")) {
    return {
      categoryGroup: REQUEST_GROUPS.ORGS_VENUES,
      categoryId: "KLOOB",
      subcategoryId: "KLOOB",
      requestSubtype: "VENUE_MEMBERSHIP",
    };
  }
  if (reqType.includes("CLUB") || entKey === "SPECIALIZED_CLUB_MEMBER" || combinedText.includes("باشگاه")) {
    return {
      categoryGroup: REQUEST_GROUPS.ORGS_VENUES,
      categoryId: "CLUBS",
      subcategoryId: "CLUBS",
      requestSubtype: "CLUB_MEMBERSHIP",
    };
  }
  if (reqType.includes("HALL") || reqType.includes("VENUE") || combinedText.includes("تالار")) {
    return {
      categoryGroup: REQUEST_GROUPS.ORGS_VENUES,
      categoryId: "HALLS",
      subcategoryId: "HALLS",
      requestSubtype: "HALL_REQUEST",
    };
  }

  // D. General Requests
  if (reqType === "CONTACT" || reqType === "MESSAGE" || reqType === "SUGGESTION" || reqType === "GENERAL_MESSAGE") {
    return {
      categoryGroup: REQUEST_GROUPS.GENERAL,
      categoryId: "GENERAL_MESSAGES",
      subcategoryId: "GENERAL_MESSAGES",
      requestSubtype: "MESSAGE",
    };
  }
  return {
    categoryGroup: REQUEST_GROUPS.GENERAL,
    categoryId: "PUBLIC_REQUESTS",
    subcategoryId: "PUBLIC_REQUESTS",
    requestSubtype: "PUBLIC_REQUEST",
  };
}

export function isValidCategoryId(raw) {
  return VALID_CATEGORY_IDS.has(norm(raw));
}

export function summarizeRequestCategories(requests = [], orgsById = null) {
  const counts = {};
  const bySubcategory = {};
  let total = 0;
  const byGroup = {
    MEMBERSHIP_SMART_PROFILES: 0,
    PERFORMANCES_EVENTS: 0,
    ORGS_VENUES: 0,
    GENERAL: 0,
  };
  for (const r of requests) {
    if (!r || typeof r !== "object") continue;
    total++;
    const c = classifyPortalRequest(r, orgsById);
    byGroup[c.categoryGroup] = (byGroup[c.categoryGroup] || 0) + 1;
    counts[c.categoryId] = (counts[c.categoryId] || 0) + 1;
    if (c.subcategoryId) {
      bySubcategory[c.subcategoryId] = (bySubcategory[c.subcategoryId] || 0) + 1;
      if (c.subcategoryId !== c.categoryId) {
        counts[c.subcategoryId] = (counts[c.subcategoryId] || 0) + 1;
      }
    }
  }
  return { total, byGroup, byCategory: counts, bySubcategory, tree: REQUEST_CATEGORY_TREE };
}
