import assert from "node:assert/strict";
import test from "node:test";
import {
  ensureBtmoNetworkState,
  submitBtmoRequest,
} from "../src/btmoNetworkModule.mjs";

test("submitBtmoRequest accepts individual JOIN without roleTitle and persists selected instrumentOrField", () => {
  const state = {};
  ensureBtmoNetworkState(state);

  const res = submitBtmoRequest(state, {
    user: { userId: "u_test_1", fullName: "کیانوش نادری", phone: "09187771122" },
    trackType: "INDIVIDUAL",
    serviceType: "JOIN",
    body: {
      firstName: "کیانوش",
      lastName: "نادری",
      phone: "09187771122",
      instrumentOrField: "سه‌تار",
      city: "کرمانشاه",
      details: "سابقه سه سال نوازندگی",
    },
    nowMs: 1_766_000_000_000,
  });

  assert.equal(res.ok, true);
  assert.equal(res.status, 201);
  assert.equal(res.data.request.firstName, "کیانوش");
  assert.equal(res.data.request.lastName, "نادری");
  assert.equal(res.data.request.phone, "09187771122");
  assert.equal(res.data.request.roleTitle, "");
  assert.equal(res.data.request.instrumentOrField, "سه‌تار");
  assert.equal(res.data.request.city, "کرمانشاه");
  assert.equal(res.data.request.details, "سابقه سه سال نوازندگی");
  assert.equal(res.data.subscription.status, "PENDING_APPROVAL");
});

test("submitBtmoRequest validates required firstName/lastName/phone without requiring roleTitle", () => {
  const state = {};
  ensureBtmoNetworkState(state);

  const badPhone = submitBtmoRequest(state, {
    user: { userId: "u_test_2", fullName: "سارا محمدی", phone: "" },
    trackType: "INDIVIDUAL",
    serviceType: "JOIN",
    body: {
      firstName: "سارا",
      lastName: "محمدی",
      phone: "123",
      instrumentOrField: "ویولن",
    },
    nowMs: 1_766_000_001_000,
  });

  assert.equal(badPhone.ok, false);
  assert.equal(badPhone.status, 400);
  assert.equal(badPhone.code, "INVALID_INDIVIDUAL_FORM");
});

test("submitBtmoRequest keeps backward compatibility for legacy roleTitle and ACADEMY default", () => {
  const state = {};
  ensureBtmoNetworkState(state);

  const legacyInd = submitBtmoRequest(state, {
    user: { userId: "u_legacy", fullName: "رضا کریمی", phone: "09181112233" },
    trackType: "INDIVIDUAL",
    serviceType: "JOIN",
    body: {
      firstName: "رضا",
      lastName: "کریمی",
      phone: "09181112233",
      roleTitle: "نوازنده",
      instrumentOrField: "تنبور",
    },
    nowMs: 1_766_000_002_000,
  });
  assert.equal(legacyInd.ok, true);
  assert.equal(legacyInd.data.request.roleTitle, "نوازنده");
  assert.equal(legacyInd.data.request.instrumentOrField, "تنبور");

  const academy = submitBtmoRequest(state, {
    user: { userId: "u_acad", fullName: "آموزشگاه هنر", phone: "09182223344" },
    trackType: "ACADEMY",
    serviceType: "JOIN",
    body: {
      centerName: "آموزشگاه موسیقی هنر",
      applicantName: "امیر حسینی",
      phone: "09182223344",
    },
    nowMs: 1_766_000_003_000,
  });
  assert.equal(academy.ok, true);
  assert.equal(academy.data.request.roleTitle, "مدیر آموزشگاه");
});
