export const WORKSHOP_CATEGORY_PUBLIC = "PUBLIC";
export const WORKSHOP_CATEGORY_EXCLUSIVE = "EXCLUSIVE";

export const WORKSHOP_LABEL_PUBLIC_FA = "عمومی";
export const WORKSHOP_LABEL_EXCLUSIVE_FA = "اختصاصی";

export function normalizeWorkshopPriceLabel(rawPriceText, isPublic) {
  const clean = String(rawPriceText ?? "").trim();
  if (isPublic) {
    if (!clean || clean === "رایگان" || clean === "کارگاه رایگان" || clean === WORKSHOP_LABEL_PUBLIC_FA) {
      return WORKSHOP_LABEL_PUBLIC_FA;
    }
    return clean
      .replace(/کارگاه رایگان/g, "کارگاه عمومی")
      .replace(/رایگان/g, WORKSHOP_LABEL_PUBLIC_FA);
  }
  if (
    !clean ||
    clean === "غیررایگان" ||
    clean === "غیر رایگان" ||
    clean === "غیر\u200Cرایگان" ||
    clean === "کارگاه غیررایگان" ||
    clean === "کارگاه غیر رایگان" ||
    clean === "کارگاه غیر\u200Cرایگان" ||
    clean === WORKSHOP_LABEL_EXCLUSIVE_FA
  ) {
    return WORKSHOP_LABEL_EXCLUSIVE_FA;
  }
  return clean
    .replace(/غیررایگان/g, WORKSHOP_LABEL_EXCLUSIVE_FA)
    .replace(/غیر رایگان/g, WORKSHOP_LABEL_EXCLUSIVE_FA)
    .replace(/غیر\u200Cرایگان/g, WORKSHOP_LABEL_EXCLUSIVE_FA)
    .replace(/رایگان/g, WORKSHOP_LABEL_PUBLIC_FA);
}

export function resolveWorkshopIsPublic(raw) {
  if (!raw || typeof raw !== "object") return true;
  const catRaw = String(raw.workshopCategory ?? raw.categoryType ?? raw.workshop_category ?? "").trim().toUpperCase();
  if (catRaw === WORKSHOP_CATEGORY_PUBLIC || catRaw === "FREE" || catRaw === "عمومی" || catRaw === "رایگان") {
    return true;
  }
  if (
    catRaw === WORKSHOP_CATEGORY_EXCLUSIVE ||
    catRaw === "PAID" ||
    catRaw === "PRIVATE" ||
    catRaw === "اختصاصی" ||
    catRaw === "غیررایگان" ||
    catRaw === "غیر رایگان" ||
    catRaw === "غیر\u200Cرایگان"
  ) {
    return false;
  }
  if (typeof raw.free === "boolean") return raw.free;
  const priceText = String(raw.priceText ?? raw.price_text ?? "").trim();
  if (
    priceText.includes("غیررایگان") ||
    priceText.includes("غیر رایگان") ||
    priceText.includes("غیر\u200Cرایگان") ||
    priceText === WORKSHOP_LABEL_EXCLUSIVE_FA
  ) {
    return false;
  }
  return true;
}

/**
 * Non-destructively normalizes workshop records so legacy DB entries
 * ("رایگان" / "غیررایگان" / boolean `free`) are preserved intact and
 * surfaced consistently as "عمومی" (PUBLIC) / "اختصاصی" (EXCLUSIVE).
 */
export function normalizeWorkshopRecord(raw) {
  if (!raw || typeof raw !== "object" || Array.isArray(raw)) return raw;
  const isPublic = resolveWorkshopIsPublic(raw);
  const rawPrice = raw.priceText ?? raw.price_text ?? "";
  const normalizedPrice = normalizeWorkshopPriceLabel(rawPrice, isPublic);
  return {
    ...raw,
    free: isPublic,
    workshopCategory: isPublic ? WORKSHOP_CATEGORY_PUBLIC : WORKSHOP_CATEGORY_EXCLUSIVE,
    workshopCategoryFa: isPublic ? WORKSHOP_LABEL_PUBLIC_FA : WORKSHOP_LABEL_EXCLUSIVE_FA,
    priceText: normalizedPrice,
  };
}
