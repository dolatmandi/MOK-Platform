import test from "node:test";
import assert from "node:assert/strict";
import {
  classifyPortalRequest,
  isValidCategoryId,
  summarizeRequestCategories,
  REQUEST_GROUPS,
  REQUEST_SUBTYPES,
} from "../src/requestCategoryModule.mjs";

test("hierarchical request classification routes all MOK sections accurately without mixing org sectors", () => {
  const orgsById = new Map([
    ["org_school_1", { id: "org_school_1", name: "تشکل دانش‌آموزی", categoryType: "دانش‌آموزی" }],
    ["org_uni_1", { id: "org_uni_1", name: "تشکل دانشجویی", categoryType: "دانشجویی" }],
    ["org_cit_1", { id: "org_cit_1", name: "تشکل شهروندی", categoryType: "شهروندی" }],
  ]);

  // A. Membership & Smart Profiles — strictly separated sectors with dual subtypes
  const stuSmart = classifyPortalRequest({
    requestType: "SMART_MEMBERSHIP",
    participantRole: "SMART_MEMBERSHIP_STUDENT",
    organizationId: "org_school_1",
  }, orgsById);
  assert.equal(stuSmart.categoryGroup, REQUEST_GROUPS.MEMBERSHIP_SMART_PROFILES);
  assert.equal(stuSmart.categoryId, "STUDENT_ORGS");
  assert.equal(stuSmart.requestSubtype, REQUEST_SUBTYPES.SMART_PROFILE_COMPLETION);

  const stuDirect = classifyPortalRequest({
    requestType: "ORG_MEMBERSHIP",
    organizationId: "org_school_1",
  }, orgsById);
  assert.equal(stuDirect.categoryId, "STUDENT_ORGS");
  assert.equal(stuDirect.requestSubtype, REQUEST_SUBTYPES.DIRECT_MEMBERSHIP_REQUEST);

  const uniDirect = classifyPortalRequest({
    requestType: "ORG_MEMBERSHIP",
    organizationId: "org_uni_1",
  }, orgsById);
  assert.equal(uniDirect.categoryId, "UNIVERSITY_ORGS");
  assert.equal(uniDirect.requestSubtype, REQUEST_SUBTYPES.DIRECT_MEMBERSHIP_REQUEST);

  const citSmart = classifyPortalRequest({
    requestType: "SMART_MEMBERSHIP",
    organizationId: "org_cit_1",
  }, orgsById);
  assert.equal(citSmart.categoryId, "CITIZEN_ORGS");
  assert.equal(citSmart.requestSubtype, REQUEST_SUBTYPES.SMART_PROFILE_COMPLETION);

  const external = classifyPortalRequest({
    requestType: "POSITION_ATLAS",
    targetTitle: "نوازندگان خارج از مجموعه",
  }, orgsById);
  assert.equal(external.categoryId, "EXTERNAL_MUSICIANS");

  // B. Performances & Events
  const panjPerf = classifyPortalRequest({
    requestType: "PANJEREH_PERFORMER",
    targetTitle: "رویداد پنجره — اجراکننده",
  }, orgsById);
  assert.equal(panjPerf.categoryGroup, REQUEST_GROUPS.PERFORMANCES_EVENTS);
  assert.equal(panjPerf.categoryId, "PANJEREH");
  assert.equal(panjPerf.subcategoryId, "PANJEREH_PERFORMERS");

  const panjSpec = classifyPortalRequest({
    requestType: "EVENT_SPECTATOR",
    targetTitle: "تماشاگر رویداد پنجره",
  }, orgsById);
  assert.equal(panjSpec.subcategoryId, "PANJEREH_SPECTATORS");

  const biComp = classifyPortalRequest({
    requestType: "BI_BARANDE",
    participantRole: "COMPETITOR",
  }, orgsById);
  assert.equal(biComp.subcategoryId, "BI_BARANDE_COMPETITORS");

  const openDisc = classifyPortalRequest({
    requestType: "FREE_THINKING_CHAIR",
    targetTitle: "کرسی آزاداندیشی",
  }, orgsById);
  assert.equal(openDisc.subcategoryId, "OPEN_DISCUSSION_RESEARCHERS");

  const onBaMan = classifyPortalRequest({
    requestType: "OUN_BA_MAN",
  }, orgsById);
  assert.equal(onBaMan.subcategoryId, "ON_BA_MAN_APPLICATIONS");

  const musicNight = classifyPortalRequest({
    requestType: "MUSIC_NIGHT",
    participantRole: "SPECTATOR",
  }, orgsById);
  assert.equal(musicNight.subcategoryId, "MUSIC_NIGHTS_SPECTATORS");

  // C. Orgs & Venues
  assert.equal(classifyPortalRequest({ requestType: "HOUSE_MEMBERSHIP" }, orgsById).categoryId, "KHANEH_SARA");
  assert.equal(classifyPortalRequest({ requestType: "CLUB_MEMBERSHIP" }, orgsById).categoryId, "CLUBS");
  assert.equal(classifyPortalRequest({ requestType: "KLOOB_MEMBERSHIP" }, orgsById).categoryId, "KLOOB");
  assert.equal(classifyPortalRequest({ requestType: "HALL_BOOKING" }, orgsById).categoryId, "HALLS");

  // D. General
  assert.equal(classifyPortalRequest({ requestType: "CONTACT" }, orgsById).categoryId, "GENERAL_MESSAGES");
  assert.equal(classifyPortalRequest({ requestType: "OTHER_SOMETHING" }, orgsById).categoryId, "PUBLIC_REQUESTS");

  assert.equal(isValidCategoryId("PANJEREH_PERFORMERS"), true);
  assert.equal(isValidCategoryId("NON_EXISTENT"), false);

  const summary = summarizeRequestCategories([
    { requestType: "PANJEREH_PERFORMER", status: "NEW" },
    { requestType: "SMART_MEMBERSHIP", organizationId: "org_school_1", status: "NEW" },
    { requestType: "ORG_MEMBERSHIP", organizationId: "org_uni_1", status: "APPROVED" },
  ], orgsById);
  assert.equal(summary.total, 3);
  assert.equal(summary.bySubcategory.PANJEREH_PERFORMERS, 1);
  assert.equal(summary.byCategory.STUDENT_ORGS, 1);
  assert.equal(summary.byCategory.UNIVERSITY_ORGS, 1);
});
