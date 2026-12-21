import test from "node:test";
import assert from "node:assert/strict";
import { FULL_ADMIN_SECTIONS, CENTRAL_REQUEST_SECTIONS, collectAllUnifiedRequests } from "../src/fullAdminCatalog.mjs";
import { BAND_CATEGORIES, BAND_PILLARS, getAllBandPaths } from "../src/bandHierarchy.mjs";
import { MEMBERSHIP_ACCESS_CATALOG } from "../src/unifiedMembershipModule.mjs";

test("Arc Music title is standardized to آرک موزیک with legacy ART_MUSIC matching preserved", () => {
  const arcSubBranch = FULL_ADMIN_SECTIONS.flatMap((s) => s.subBranches || []).find((b) => b.key === "art_music");
  assert.ok(arcSubBranch, "art_music subBranch should remain for backward compatibility");
  assert.ok(arcSubBranch.titleFa.includes("آرک موزیک"));
  assert.ok(!arcSubBranch.titleFa.includes("آرت موزیک"));
  const arcCentral = CENTRAL_REQUEST_SECTIONS.find((s) => s.key === "ART_MUSIC");
  assert.ok(arcCentral && arcCentral.titleFa === "آرک موزیک");

  const fakeState = {
    requests: [
      { id: "r1", requestType: "ART_MUSIC", targetTitle: "درخواست آرت موزیک", status: "NEW", createdAt: "2026-01-01T00:00:00.000Z" },
      { id: "r2", requestType: "ARC_MUSIC", targetTitle: "درخواست آرک موزیک", status: "NEW", createdAt: "2026-01-02T00:00:00.000Z" },
    ],
  };
  const unified = collectAllUnifiedRequests(fakeState);
  const items = unified.records || [];
  const arcItems = items.filter((item) => item.sectionKey === "ART_MUSIC");
  assert.equal(arcItems.length, 2, "Both legacy ART_MUSIC and new ARC_MUSIC requests should classify under ART_MUSIC");
  assert.ok(arcItems.every((item) => item.requestKind === "ARC_MUSIC"));
});

test("Central admin request sections include CAMPAIGNS and CITY_NEEDS", () => {
  const keys = CENTRAL_REQUEST_SECTIONS.map((s) => s.key);
  assert.ok(keys.includes("CAMPAIGNS"));
  assert.ok(keys.includes("CITY_NEEDS"));
  assert.ok(keys.includes("ENSEMBLES"));
  assert.ok(keys.includes("WORKSHOPS"));
  assert.ok(keys.includes("ART_MUSIC"));
});

test("Band hierarchy has unified titles and keeps سرود under all 4 pillars", () => {
  const classic = BAND_CATEGORIES.find((c) => c.id === "classic");
  const fusion = BAND_CATEGORIES.find((c) => c.id === "fusion");
  const choral = classic.subCategories.find((s) => s.id === "choral");
  const ensemble = fusion.subCategories.find((s) => s.id === "ensemble_vocal_instrument");
  assert.equal(choral.titleFa, "کرال (آواز گروهی)");
  assert.equal(ensemble.titleFa, "همنوازی ساز و آواز");
  assert.equal(BAND_PILLARS.length, 4);

  const catalog = getAllBandPaths();
  for (const pillar of BAND_PILLARS) {
    const anthemPaths = catalog.filter((p) => p.pillarId === pillar.id && p.subCategoryId === "chorus_anthem");
    assert.ok(anthemPaths.length > 0, `Expected سرود path under pillar ${pillar.id}`);
  }
});

test("BTMO subscription is removed from Music Clinic request cards while entitlement remains", () => {
  const btmo = MEMBERSHIP_ACCESS_CATALOG.find((item) => item.key === "BTMO_SUBSCRIPTION");
  assert.ok(btmo, "BTMO_SUBSCRIPTION must remain in catalog");
  assert.equal(btmo.clinicRequest, false);
});
