import assert from "node:assert/strict";
import test from "node:test";
import {
  normalizeWorkshopPriceLabel,
  normalizeWorkshopRecord,
  resolveWorkshopIsPublic,
  WORKSHOP_CATEGORY_EXCLUSIVE,
  WORKSHOP_CATEGORY_PUBLIC,
  WORKSHOP_LABEL_EXCLUSIVE_FA,
  WORKSHOP_LABEL_PUBLIC_FA,
} from "../src/workshopNormalization.mjs";

test("normalizeWorkshopRecord preserves existing fields and maps legacy free/paid labels to عمومی/اختصاصی", () => {
  const legacyPublic = normalizeWorkshopRecord({
    id: "ws_1",
    title: "کارگاه اصول ریتم",
    instructor: "استاد نمونه",
    free: true,
    priceText: "رایگان",
    active: true,
  });
  assert.equal(legacyPublic.id, "ws_1");
  assert.equal(legacyPublic.title, "کارگاه اصول ریتم");
  assert.equal(legacyPublic.instructor, "استاد نمونه");
  assert.equal(legacyPublic.active, true);
  assert.equal(legacyPublic.free, true);
  assert.equal(legacyPublic.workshopCategory, WORKSHOP_CATEGORY_PUBLIC);
  assert.equal(legacyPublic.workshopCategoryFa, WORKSHOP_LABEL_PUBLIC_FA);
  assert.equal(legacyPublic.priceText, "عمومی");

  const legacyExclusive = normalizeWorkshopRecord({
    id: "ws_2",
    title: "مسترکلاس تخصصی",
    free: false,
    priceText: "غیررایگان",
  });
  assert.equal(legacyExclusive.id, "ws_2");
  assert.equal(legacyExclusive.free, false);
  assert.equal(legacyExclusive.workshopCategory, WORKSHOP_CATEGORY_EXCLUSIVE);
  assert.equal(legacyExclusive.workshopCategoryFa, WORKSHOP_LABEL_EXCLUSIVE_FA);
  assert.equal(legacyExclusive.priceText, "اختصاصی");

  const legacySpaced = normalizeWorkshopRecord({
    id: "ws_3",
    free: false,
    priceText: "غیر رایگان",
  });
  assert.equal(legacySpaced.priceText, "اختصاصی");

  const customPrice = normalizeWorkshopRecord({
    id: "ws_4",
    free: false,
    priceText: "۳۵۰ هزار تومان",
  });
  assert.equal(customPrice.free, false);
  assert.equal(customPrice.workshopCategory, WORKSHOP_CATEGORY_EXCLUSIVE);
  assert.equal(customPrice.priceText, "۳۵۰ هزار تومان");
});

test("resolveWorkshopIsPublic understands new PUBLIC/EXCLUSIVE and legacy Arabic/Persian variants", () => {
  assert.equal(resolveWorkshopIsPublic({ workshopCategory: "PUBLIC" }), true);
  assert.equal(resolveWorkshopIsPublic({ workshopCategory: "EXCLUSIVE" }), false);
  assert.equal(resolveWorkshopIsPublic({ categoryType: "عمومی" }), true);
  assert.equal(resolveWorkshopIsPublic({ categoryType: "اختصاصی" }), false);
  assert.equal(resolveWorkshopIsPublic({ priceText: "غیر\u200Cرایگان" }), false);
  assert.equal(resolveWorkshopIsPublic({ free: false }), false);
  assert.equal(resolveWorkshopIsPublic({ free: true }), true);
});

test("normalizeWorkshopPriceLabel handles blank and compound legacy labels", () => {
  assert.equal(normalizeWorkshopPriceLabel("", true), "عمومی");
  assert.equal(normalizeWorkshopPriceLabel("", false), "اختصاصی");
  assert.equal(normalizeWorkshopPriceLabel("کارگاه رایگان", true), "عمومی");
  assert.equal(normalizeWorkshopPriceLabel("کارگاه غیر\u200Cرایگان", false), "اختصاصی");
});
