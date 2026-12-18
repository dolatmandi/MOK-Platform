import test from "node:test";
import assert from "node:assert/strict";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import zlib from "node:zlib";
import { BtmoAuthService } from "../src/authCore.mjs";
import { createBetmoHttpServer } from "../src/server.mjs";
import { createPortalMediaStore } from "../src/mediaStore.mjs";

const DAY_MS = 24 * 60 * 60 * 1000;

async function startTestServer(service, mediaStore) {
  const server = createBetmoHttpServer(service, "file", mediaStore);
  await new Promise((resolve) => server.listen(0, "127.0.0.1", resolve));
  const addr = server.address();
  return {
    server,
    baseUrl: `http://127.0.0.1:${addr.port}`,
  };
}

async function httpJson(baseUrl, method, pathUrl, token = "", body = null) {
  const headers = { "Content-Type": "application/json" };
  if (token) headers.Authorization = `Bearer ${token}`;
  const res = await fetch(`${baseUrl}${pathUrl}`, {
    method,
    headers,
    body: body ? JSON.stringify(body) : undefined,
  });
  const text = await res.text();
  let data = {};
  try {
    data = JSON.parse(text);
  } catch {
    data = { rawText: text };
  }
  return { status: res.status, data, headers: res.headers };
}

function readZipEntries(buffer) {
  // Minimal Central Directory / Local File Header parser to verify genuine OOXML XLSX entries
  const entries = {};
  let offset = 0;
  while (offset + 30 <= buffer.length) {
    const sig = buffer.readUInt32LE(offset);
    if (sig !== 0x04034b50) break;
    const method = buffer.readUInt16LE(offset + 8);
    const compSize = buffer.readUInt32LE(offset + 18);
    const nameLen = buffer.readUInt16LE(offset + 26);
    const extraLen = buffer.readUInt16LE(offset + 28);
    const name = buffer.subarray(offset + 30, offset + 30 + nameLen).toString("utf8");
    const dataStart = offset + 30 + nameLen + extraLen;
    const compData = buffer.subarray(dataStart, dataStart + compSize);
    const content = method === 8 ? zlib.inflateRawSync(compData).toString("utf8") : compData.toString("utf8");
    entries[name] = content;
    offset = dataStart + compSize;
  }
  return entries;
}

test("Part 2 MOK Admin Center: Unified Capacity, User Database, Duplicate Phone Manual Merge, 6-Dataset Real XLSX & Live Analytics", async () => {
  const tmpDir = fs.mkdtempSync(path.join(os.tmpdir(), "mok-part2-"));
  const storePath = path.join(tmpDir, "store.json");
  let now = 1_730_000_000_000;

  const service = new BtmoAuthService({
    storePath,
    tokenSecret: "mok-part2-unified-secret-key-min-32-chars",
    nowFn: () => now,
  });
  const mediaStore = createPortalMediaStore(path.join(tmpDir, "media"));

  service.bootstrapOwnerIfNeeded({ username: "owner_root", initialPassword: "InitPass99!" });
  const ownerInit = service.loginAdmin({ username: "owner_root", password: "InitPass99!", clientIp: "127.0.0.1" });
  const ownerToken = service.changePassword({
    token: ownerInit.data.token,
    newPassword: "OwnerStrongPass99!",
    confirmPassword: "OwnerStrongPass99!",
  }).data.token;

  const contentMgr = service.createAdmin({
    token: ownerToken,
    username: "content_helper",
    password: "ContentPass123!",
    role: "Content Manager",
    permissions: ["PAGES", "REQUESTS"],
    displayTitle: "مدیر محتوای تالار",
  });
  assert.equal(contentMgr.ok, true);
  const contentToken = service.changePassword({
    token: service.loginAdmin({ username: "content_helper", password: "ContentPass123!", clientIp: "127.0.0.1" }).data.token,
    newPassword: "ContentPass123!New",
    confirmPassword: "ContentPass123!New",
  }).data.token;

  // Managed hall + club config
  service.savePortalConfig({
    token: ownerToken,
    key: "mok_managed_halls",
    value: {
      items: [
        {
          id: "hall_farhang",
          title: "تالار فرهنگ و هنر",
          capacityCount: 2,
          active: true,
        },
      ],
    },
  });

  // Register 4 users:
  // u1 & u2 active/pending members, u3 ordinary user with 0 memberships, u4 duplicate phone account
  const reg = (firstName, lastName, phone, nid) =>
    service.registerUser({
      firstName,
      lastName,
      phone,
      nationalId: nid,
      password: "UserPass123!",
      confirmPassword: "UserPass123!",
      organizationId: "org_civic",
    });

  const u1Res = reg("سارا", "محمدی", "09121112233", "1234567891");
  const u2Res = reg("امیر", "حسینی", "09122223344", "0012345679");
  const u3Res = reg("نرگس", "کریمی", "09123334455", "0067749828");
  assert.equal(u1Res.ok && u2Res.ok && u3Res.ok, true);

  // Inject duplicate phone user manually (simulating legacy duplicate account with 09121112233 / +989121112233)
  service.state.users["legacy_dup_09121112233"] = {
    userId: "user_dup_sara_2",
    firstName: "سارا (قدیمی)",
    lastName: "محمدی",
    fullName: "سارا محمدی (حساب دوم)",
    phone: "09121112233",
    nationalId: "1234567891",
    role: "USER",
    createdAt: new Date(now - 5 * DAY_MS).toISOString(),
    updatedAt: new Date(now - 5 * DAY_MS).toISOString(),
    isDeleted: false,
    isRevoked: false,
  };
  service.state.sectionMemberships.push({
    id: "sm_dup_club",
    userId: "user_dup_sara_2",
    userPhone: "09121112233",
    userName: "سارا محمدی (حساب دوم)",
    sectionType: "CLUB",
    sectionId: "club_pop",
    sectionTitle: "باشگاه و کلوب تخصصی پاپ",
    status: "ACTIVE",
    requestedAt: new Date(now - 2 * DAY_MS).toISOString(),
    startAt: new Date(now - 2 * DAY_MS).toISOString(),
    startAtMs: now - 2 * DAY_MS,
    endAt: new Date(now + 28 * DAY_MS).toISOString(),
    endAtMs: now + 28 * DAY_MS,
    version: 1,
  });
  service._persist();

  const u1Token = service.loginUser({ phone: "09121112233", password: "UserPass123!", clientIp: "127.0.0.1" }).data.token;
  const u2Token = service.loginUser({ phone: "09122223344", password: "UserPass123!", clientIp: "127.0.0.1" }).data.token;

  const { server, baseUrl } = await startTestServer(service, mediaStore);
  try {
    // 1. Bidirectional sync between mok_club_subscriptions & unified catalog + unlimited (0) preservation
    const clubSyncSave = await httpJson(baseUrl, "POST", "/api/portal/config", ownerToken, {
      key: "mok_club_subscriptions",
      value: {
        items: [
          { clubId: "club_public", capacityCount: 0, active: true },
          { clubId: "club_pop", capacityCount: 2, active: true },
        ],
      },
    });
    assert.equal(clubSyncSave.status, 200);

    const patchHouse = await httpJson(baseUrl, "PATCH", "/api/admin/unified/structures/HOUSE/house_violin", ownerToken, {
      capacityCount: 2,
      active: true,
    });
    assert.equal(patchHouse.status, 200);
    assert.equal(patchHouse.data.structure.capacityCount, 2);
    assert.equal(patchHouse.data.structure.isUnlimited, false);
    assert.equal(patchHouse.data.structure.remainingCapacity, 2);

    // Concurrent optimistic lock check
    const staleCapPatch = await httpJson(baseUrl, "PATCH", "/api/admin/unified/structures/HOUSE/house_violin", ownerToken, {
      capacityCount: 5,
      expectedVersion: 1,
    });
    assert.equal(staleCapPatch.status, 409);

    // Unlimited (0) preserved on club_public
    const cat1 = await httpJson(baseUrl, "GET", "/api/admin/unified/structures", ownerToken);
    assert.equal(cat1.status, 200);
    const clubPublic = cat1.data.structures.find((s) => s.id === "club_public");
    assert.equal(clubPublic.capacityCount, 0);
    assert.equal(clubPublic.isUnlimited, true);
    assert.equal(clubPublic.capacityStatus, "UNLIMITED");

    // 2. Pending requests do NOT consume capacity; Approve DOES decrement remainingCapacity; Cancel & Auto-expiry restore it
    const reqH1 = await httpJson(baseUrl, "POST", "/api/portal/section-memberships", u1Token, {
      sectionType: "HOUSE",
      sectionId: "house_violin",
      sectionTitle: "خانه ویولن",
    });
    const reqH2 = await httpJson(baseUrl, "POST", "/api/portal/section-memberships", u2Token, {
      sectionType: "HOUSE",
      sectionId: "house_violin",
      sectionTitle: "خانه ویولن",
    });
    assert.equal(reqH1.status, 201);
    assert.equal(reqH2.status, 201);

    const catPending = await httpJson(baseUrl, "GET", "/api/admin/unified/structures", ownerToken);
    const violinPending = catPending.data.structures.find((s) => s.id === "house_violin");
    assert.equal(violinPending.pendingCount, 2);
    assert.equal(violinPending.activeCount, 0);
    assert.equal(violinPending.remainingCapacity, 2, "Pending requests must not consume capacity");

    // Approve both -> fills 2/2 capacity
    await httpJson(baseUrl, "PATCH", `/api/admin/section-memberships/${reqH1.data.id}`, ownerToken, { action: "APPROVE" });
    await httpJson(baseUrl, "PATCH", `/api/admin/section-memberships/${reqH2.data.id}`, ownerToken, { action: "APPROVE" });

    const catFull = await httpJson(baseUrl, "GET", "/api/admin/unified/structures", ownerToken);
    const violinFull = catFull.data.structures.find((s) => s.id === "house_violin");
    assert.equal(violinFull.activeCount, 2);
    assert.equal(violinFull.remainingCapacity, 0);
    assert.equal(violinFull.utilizationPercent, 100);
    assert.equal(violinFull.capacityStatus, "FULL");

    // Revoke u2 -> immediately frees 1 slot (1/2 = 50% AVAILABLE)
    const revRes = await httpJson(baseUrl, "PATCH", `/api/admin/section-memberships/${reqH2.data.id}`, ownerToken, {
      action: "REVOKE",
      reason: "انصراف عضو",
    });
    assert.equal(revRes.status, 200);
    const catAfterRevoke = await httpJson(baseUrl, "GET", "/api/admin/unified/structures", ownerToken);
    const violinAfterRevoke = catAfterRevoke.data.structures.find((s) => s.id === "house_violin");
    assert.equal(violinAfterRevoke.activeCount, 1);
    assert.equal(violinAfterRevoke.remainingCapacity, 1);
    assert.equal(violinAfterRevoke.utilizationPercent, 50);
    assert.equal(violinAfterRevoke.capacityStatus, "AVAILABLE");

    // Advance 31 days -> u1 expires -> remainingCapacity becomes 2 (0% utilization)
    now += 31 * DAY_MS;
    const catExpired = await httpJson(baseUrl, "GET", "/api/admin/unified/structures", ownerToken);
    const violinAfterExp = catExpired.data.structures.find((s) => s.id === "house_violin");
    assert.equal(violinAfterExp.activeCount, 0);
    assert.equal(violinAfterExp.remainingCapacity, 2);
    assert.equal(violinAfterExp.expiredCount >= 1, true);

    // 3. Complete User Database («تمامی کاربران MOK»): users + ordinary users + standalone RBAC admins, strictly deduplicated
    const allUsersRes = await httpJson(baseUrl, "GET", "/api/admin/crm/members?includeAdmins=true&pageSize=100", ownerToken);
    assert.equal(allUsersRes.status, 200);
    const uidSet = new Set(allUsersRes.data.members.map((m) => m.userId));
    assert.equal(uidSet.size, allUsersRes.data.members.length, "Every user must appear strictly once");
    assert.equal(allUsersRes.data.members.some((m) => m.isAdminAccount && m.adminUsername === "owner_root"), true);
    assert.equal(allUsersRes.data.members.some((m) => m.isOrdinaryUser && m.phone === "09123334455"), true);

    const ordinaryRes = await httpJson(baseUrl, "GET", "/api/admin/crm/members?includeAdmins=true&accountCategory=ORDINARY_USERS", ownerToken);
    assert.equal(ordinaryRes.status, 200);
    assert.equal(ordinaryRes.data.members.some((m) => m.phone === "09123334455"), true);
    assert.equal(ordinaryRes.data.members.every((m) => m.isOrdinaryUser), true);

    // 4. Duplicate Phone Detection & Manual Auditable Merge Only
    const dupRes = await httpJson(baseUrl, "GET", "/api/admin/crm/duplicate-phones", ownerToken);
    assert.equal(dupRes.status, 200);
    assert.equal(dupRes.data.totalDuplicatePhones, 1);
    assert.equal(dupRes.data.groups[0].accounts.length, 2);

    // Unauthorized Content Manager cannot merge
    const mergeForbidden = await httpJson(baseUrl, "POST", "/api/admin/crm/users/merge", contentToken, {
      primaryUserId: u1Res.data.userId,
      secondaryUserId: "user_dup_sara_2",
      confirmMerge: true,
      reason: "test",
    });
    assert.equal(mergeForbidden.status, 403);

    // Confirm guard prevents blind/auto merge
    const mergeNoConfirm = await httpJson(baseUrl, "POST", "/api/admin/crm/users/merge", ownerToken, {
      primaryUserId: u1Res.data.userId,
      secondaryUserId: "user_dup_sara_2",
      confirmMerge: false,
      reason: "test",
    });
    assert.equal(mergeNoConfirm.status, 400);

    // Authorized manual merge succeeds and migrates sm_dup_club + logs audit
    const mergeOk = await httpJson(baseUrl, "POST", "/api/admin/crm/users/merge", ownerToken, {
      primaryUserId: u1Res.data.userId,
      secondaryUserId: "user_dup_sara_2",
      confirmMerge: true,
      reason: "تجمیع حساب تکراری پس از تایید هویت",
    });
    assert.equal(mergeOk.status, 200);
    assert.equal(mergeOk.data.migratedSectionCount, 1);

    const dupAfterMerge = await httpJson(baseUrl, "GET", "/api/admin/crm/duplicate-phones", ownerToken);
    assert.equal(dupAfterMerge.data.totalDuplicatePhones, 0);

    const u1Detail = await httpJson(baseUrl, "GET", `/api/admin/crm/members/${u1Res.data.userId}`, ownerToken);
    assert.equal(u1Detail.status, 200);
    assert.equal(u1Detail.data.auditLogs.some((a) => a.action === "CRM_MANUAL_USER_MERGE"), true);

    // 5. Real OOXML XLSX Export across all 6 datasets + RBAC + Audit + leading-zero text format
    const forbiddenAdminsXlsx = await httpJson(baseUrl, "GET", "/api/admin/unified/export.xlsx?dataset=ADMINS&format=json", contentToken);
    assert.equal(forbiddenAdminsXlsx.status, 403);

    for (const ds of ["APPLICATIONS", "ACTIVE_MEMBERS", "STRUCTURES", "USERS", "ADMINS", "CAPACITIES"]) {
      const binRes = await fetch(`${baseUrl}/api/admin/unified/export.xlsx?dataset=${ds}`, {
        headers: { Authorization: `Bearer ${ownerToken}` },
      });
      assert.equal(binRes.status, 200, `XLSX binary export for ${ds} must succeed`);
      assert.equal(
        binRes.headers.get("content-type"),
        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
      );
      const buf = Buffer.from(await binRes.arrayBuffer());
      assert.equal(buf.subarray(0, 2).toString("utf8"), "PK", `${ds} must be a real ZIP/OOXML file`);
      const zipEntries = readZipEntries(buf);
      assert.ok(zipEntries["xl/worksheets/sheet1.xml"], `${ds} must contain xl/worksheets/sheet1.xml`);
      assert.ok(zipEntries["xl/worksheets/sheet1.xml"].includes('rightToLeft="1"'), `${ds} worksheet must be RTL`);
      assert.ok(zipEntries["xl/styles.xml"].includes('numFmtId="49"'), `${ds} must style Text format (@)`);
      if (ds === "USERS") {
        assert.ok(zipEntries["xl/worksheets/sheet1.xml"].includes('t="inlineStr"><is><t xml:space="preserve">09123334455</t>'));
        assert.ok(zipEntries["xl/worksheets/sheet1.xml"].includes("تمامی کاربران MOK") || zipEntries["xl/workbook.xml"].includes("تمامی کاربران MOK"));
      }
      if (ds === "CAPACITIES") {
        assert.ok(zipEntries["xl/worksheets/sheet1.xml"].includes("نامحدود"));
        assert.ok(zipEntries["xl/worksheets/sheet1.xml"].includes("ظرفیت باقی‌مانده"));
      }
    }

    // Export filter check (USERS filtered to ORDINARY_USERS excludes admins)
    const filteredUsersRes = await fetch(
      `${baseUrl}/api/admin/unified/export.xlsx?dataset=USERS&accountCategory=ORDINARY_USERS`,
      { headers: { Authorization: `Bearer ${ownerToken}` } }
    );
    const filteredZip = readZipEntries(Buffer.from(await filteredUsersRes.arrayBuffer()));
    assert.equal(filteredZip["xl/worksheets/sheet1.xml"].includes("owner_root"), false);
    assert.equal(filteredZip["xl/worksheets/sheet1.xml"].includes("09123334455"), true);

    // Audit log check for XLSX export
    assert.equal(
      service.state.auditLogs.some((l) => l.action === "ADMIN_XLSX_EXPORT"),
      true,
      "XLSX export must create an audit log entry"
    );

    // 6. Real DB Analytics verification (including trends & capacity metrics)
    const reportRes = await httpJson(baseUrl, "GET", "/api/admin/unified/reports", ownerToken);
    assert.equal(reportRes.status, 200);
    assert.equal(reportRes.data.userStats.totalAdmins, 2);
    assert.equal(reportRes.data.userStats.ordinaryUsersCount >= 1, true);
    assert.equal(Array.isArray(reportRes.data.registrationTrend), true);
    assert.equal(reportRes.data.registrationTrend.length >= 1, true);
    assert.equal(Array.isArray(reportRes.data.membershipTrend), true);
    assert.equal(reportRes.data.membershipTrend.length >= 1, true);
    assert.equal(reportRes.data.userStats.totalCapacityAllStructures > 0, true);
  } finally {
    server.close();
    fs.rmSync(tmpDir, { recursive: true, force: true });
  }
});
