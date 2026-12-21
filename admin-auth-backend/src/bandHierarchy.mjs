/**
 * Canonical 4-level Ensemble (گروه‌نوازی) hierarchy matching Android BandCatalog:
 *   Level 1: Pillar (WATER, CRUST, MANTLE, CORE)
 *   Level 2: Category / Style (traditional, pop, rock, folk, classic, fusion)
 *   Level 3: Age Group (child, teen, adult)
 *   Level 4: Activity / Performance Structure (subCategoryId for classic & fusion, or general_ensemble)
 *
 * Deterministic pathId format:
 *   Without subCategory: band_<pillar>_<category>_<age>
 *   With subCategory:    band_<pillar>_<category>_<subCategory>_<age>
 */

export const BAND_PILLARS = Object.freeze([
  { id: "WATER", titleFa: "Water (آب)", shortTitleFa: "آب" },
  { id: "CRUST", titleFa: "Crust (پوسته)", shortTitleFa: "پوسته" },
  { id: "MANTLE", titleFa: "Mantle (گوشته)", shortTitleFa: "گوشته" },
  { id: "CORE", titleFa: "Core (هسته)", shortTitleFa: "هسته" },
]);

export const BAND_AGE_GROUPS = Object.freeze([
  { key: "CHILD", slug: "child", titleFa: "کودک" },
  { key: "TEEN", slug: "teen", titleFa: "نوجوان" },
  { key: "ADULT", slug: "adult", titleFa: "بزرگسال" },
]);

export const BAND_CATEGORIES = Object.freeze([
  { id: "traditional", titleFa: "سنتی", subCategories: Object.freeze([]) },
  { id: "pop", titleFa: "پاپ", subCategories: Object.freeze([]) },
  { id: "rock", titleFa: "راک", subCategories: Object.freeze([]) },
  { id: "folk", titleFa: "محلی", subCategories: Object.freeze([]) },
  {
    id: "classic",
    titleFa: "کلاسیک",
    subCategories: Object.freeze([
      { id: "recital", titleFa: "رسیتال" },
      { id: "duet", titleFa: "دوئت" },
      { id: "trio", titleFa: "تریو" },
      { id: "quartet", titleFa: "کوارتت" },
      { id: "national_orchestra", titleFa: "ارکستر ملی" },
      { id: "philharmonic_orchestra", titleFa: "ارکستر فیلارمونیک" },
      { id: "symphony_orchestra", titleFa: "ارکستر سمفونی" },
      { id: "percussion_orchestra", titleFa: "ارکستر کوبه‌ای" },
      { id: "choral", titleFa: "کرال (آواز گروهی)" },
    ]),
  },
  {
    id: "fusion",
    titleFa: "تلفیقی",
    subCategories: Object.freeze([
      { id: "ensemble_vocal_instrument", titleFa: "همنوازی ساز و آواز" },
      { id: "group_performance", titleFa: "گروه‌نوازی" },
      { id: "chorus_anthem", titleFa: "سرود" },
    ]),
  },
]);

const PILLAR_MAP = new Map(BAND_PILLARS.map((p) => [p.id, p]));
const AGE_BY_KEY = new Map(BAND_AGE_GROUPS.map((a) => [a.key, a]));
const AGE_BY_SLUG = new Map(BAND_AGE_GROUPS.map((a) => [a.slug, a]));
const CATEGORY_MAP = new Map(BAND_CATEGORIES.map((c) => [c.id, c]));

export function buildBandPathId({ pillarId, categoryId, subCategoryId = "", ageGroupKey }) {
  const pillar = PILLAR_MAP.get(String(pillarId || "").trim().toUpperCase());
  const cat = CATEGORY_MAP.get(String(categoryId || "").trim().toLowerCase());
  const ageRaw = String(ageGroupKey || "").trim();
  const age = AGE_BY_KEY.get(ageRaw.toUpperCase()) || AGE_BY_SLUG.get(ageRaw.toLowerCase());
  if (!pillar || !cat || !age) return "";
  const cleanSub = String(subCategoryId || "").trim().toLowerCase();
  if (cleanSub) {
    const validSub = cat.subCategories.find((s) => s.id === cleanSub);
    if (!validSub) return "";
    return `band_${pillar.id.toLowerCase()}_${cat.id}_${validSub.id}_${age.slug}`;
  }
  return `band_${pillar.id.toLowerCase()}_${cat.id}_${age.slug}`;
}

function buildHierarchyResult(pillar, cat, sub, age) {
  const subId = sub ? sub.id : "";
  const subTitle = sub ? sub.titleFa : "";
  const pathId = sub
    ? `band_${pillar.id.toLowerCase()}_${cat.id}_${sub.id}_${age.slug}`
    : `band_${pillar.id.toLowerCase()}_${cat.id}_${age.slug}`;
  const parts = [pillar.titleFa, cat.titleFa];
  if (subTitle) parts.push(subTitle);
  parts.push(age.titleFa);
  return {
    ensemblePathId: pathId,
    pillarId: pillar.id,
    pillarTitle: pillar.titleFa,
    categoryId: cat.id,
    categoryTitle: cat.titleFa,
    subCategoryId: subId,
    subCategoryTitle: subTitle,
    ageGroupKey: age.key,
    ageGroupTitleFa: age.titleFa,
    pathBreadcrumbFa: parts.join(" ← "),
  };
}

export function parseBandPathId(rawPathId) {
  const clean = String(rawPathId || "").trim().toLowerCase();
  if (!clean.startsWith("band_")) return null;
  const body = clean.slice("band_".length);
  for (const pillar of BAND_PILLARS) {
    const pPrefix = `${pillar.id.toLowerCase()}_`;
    if (!body.startsWith(pPrefix)) continue;
    const afterPillar = body.slice(pPrefix.length);
    for (const cat of BAND_CATEGORIES) {
      const cPrefix = `${cat.id}_`;
      if (!afterPillar.startsWith(cPrefix)) continue;
      const afterCat = afterPillar.slice(cPrefix.length);
      if (cat.subCategories.length === 0) {
        const age = AGE_BY_SLUG.get(afterCat);
        if (age) return buildHierarchyResult(pillar, cat, null, age);
      } else {
        for (const sub of cat.subCategories) {
          const sPrefix = `${sub.id}_`;
          if (!afterCat.startsWith(sPrefix)) continue;
          const ageSlug = afterCat.slice(sPrefix.length);
          const age = AGE_BY_SLUG.get(ageSlug);
          if (age) return buildHierarchyResult(pillar, cat, sub, age);
        }
        // Also gracefully parse category-level direct age path if ever passed
        const directAge = AGE_BY_SLUG.get(afterCat);
        if (directAge) return buildHierarchyResult(pillar, cat, null, directAge);
      }
    }
  }
  return null;
}

export function resolveEnsembleHierarchy({
  targetRef = "",
  ensemblePathId = "",
  ensemblePath = null,
} = {}) {
  // 1. Exact deterministic pathId match (preferred single source of truth)
  const fromPathId = parseBandPathId(ensemblePathId) || parseBandPathId(targetRef);
  if (fromPathId) return fromPathId;

  // 2. Structured ensemblePath payload fallback (strictly validated against catalog)
  if (ensemblePath && typeof ensemblePath === "object") {
    const builtId = buildBandPathId({
      pillarId: ensemblePath.pillarId,
      categoryId: ensemblePath.categoryId,
      subCategoryId: ensemblePath.subCategoryId || "",
      ageGroupKey: ensemblePath.ageGroupKey || ensemblePath.ageGroup || "",
    });
    if (builtId) {
      const parsed = parseBandPathId(builtId);
      if (parsed) return parsed;
    }
  }

  return null;
}

export function getAllBandPaths() {
  const out = [];
  for (const pillar of BAND_PILLARS) {
    for (const cat of BAND_CATEGORIES) {
      if (cat.subCategories.length === 0) {
        for (const age of BAND_AGE_GROUPS) {
          out.push(buildHierarchyResult(pillar, cat, null, age));
        }
      } else {
        for (const sub of cat.subCategories) {
          for (const age of BAND_AGE_GROUPS) {
            out.push(buildHierarchyResult(pillar, cat, sub, age));
          }
        }
      }
    }
  }
  return out;
}

export function getBandHierarchyCatalog() {
  return {
    pillars: BAND_PILLARS,
    categories: BAND_CATEGORIES,
    ageGroups: BAND_AGE_GROUPS,
  };
}
