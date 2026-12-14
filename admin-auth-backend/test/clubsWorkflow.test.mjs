import test from "node:test";
import assert from "node:assert/strict";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import { BtmoAuthService } from "../src/authCore.mjs";
import { createBtmoHttpServer } from "../src/server.mjs";
import { createPortalMediaStore } from "../src/mediaStore.mjs";

async function jsonReq(baseUrl, pathname, { method = "GET", token = "", body = null } = {}) {
  const headers = {};
  if (token) headers.Authorization = `Bearer ${token}`;
  if (body !== null) headers["Content-Type"] = "application/json";
  const res = await fetch(`${baseUrl}${pathname}`, {
    method,
    headers,
    body: body !== null ? JSON.stringify(body) : undefined,
  });
  const data = await res.json().catch(() => ({}));
  return { status: res.status, data };
}

test("Clubs & Membership Workflow: two new clubs persisted without duplicates, backend-enforced chat access, duplicate prevention, rejection resubmission rules, and persistence across reload/re-login", async () => {
  const tmpDir = fs.mkdtempSync(path.join(os.tmpdir(), "mok-clubs-wf-"));
  const storePath = path.join(tmpDir, "store.json");
  const mediaDir = path.join(tmpDir, "media");

  let authService = new BtmoAuthService({
    storePath,
    tokenSecret: "mok-clubs-workflow-test-secret-32-chars!",
  });
  let server = createBtmoHttpServer(authService, "local-json", createPortalMediaStore(mediaDir));
  await new Promise((resolve) => server.listen(0, "127.0.0.1", resolve));
  let apiBase = `http://127.0.0.1:${server.address().port}`;

  try {
    // 1. Bootstrap & rotate Owner admin password
    await authService.bootstrapOwnerIfNeeded({ username: "admin", initialPassword: "admin" });
    const admInit = await jsonReq(apiBase, "/api/admin/login", {
      method: "POST",
      body: { username: "admin", password: "admin" },
    });
    const admRot = await jsonReq(apiBase, "/api/admin/change-password", {
      method: "POST",
      token: admInit.data.token,
      body: { newPassword: "OwnerStrongPassword#2026!", confirmPassword: "OwnerStrongPassword#2026!" },
    });
    assert.equal(admRot.status, 200);
    const adminToken = admRot.data.token;

    // 2. Verify both new clubs («کلوب تلفیقی» & «کلوب محلی») exist alongside all 4 existing clubs with unique IDs & no duplicates
    const syncRes = await jsonReq(apiBase, "/api/portal/sync");
    assert.equal(syncRes.status, 200);
    const clubVenues = (syncRes.data.collections?.venues || []).filter((v) => v.venueType === "CLUB");
    const clubVenueIds = clubVenues.map((v) => v.id);
    assert.equal(clubVenues.length, 6);
    assert.equal(new Set(clubVenueIds).size, 6);
    assert.ok(clubVenueIds.includes("venue_club_traditional"));
    assert.ok(clubVenueIds.includes("venue_club_pop"));
    assert.ok(clubVenueIds.includes("venue_club_rock"));
    assert.ok(clubVenueIds.includes("venue_club_classic"));
    assert.ok(clubVenueIds.includes("venue_club_fusion"));
    assert.ok(clubVenueIds.includes("venue_club_folk"));
    assert.equal(clubVenues.find((v) => v.id === "venue_club_fusion")?.name, "کلوب تلفیقی");
    assert.equal(clubVenues.find((v) => v.id === "venue_club_folk")?.name, "کلوب محلی");

    // Duplicate club category creation must be blocked (409)
    const dupClub = await jsonReq(apiBase, "/api/portal/cms/venues", {
      method: "POST",
      token: adminToken,
      body: { id: "venue_club_fusion_dup", venueType: "CLUB", name: "کلوب تلفیقی", genreKey: "fusion" },
    });
    assert.equal(dupClub.status, 409);
    assert.equal(dupClub.data.error, "DUPLICATE_CLUB_CATEGORY");

    // 3. Register two users: memberA (new applicant) and legacyMember (pre-existing verified member)
    const regA = await jsonReq(apiBase, "/api/auth/register", {
      method: "POST",
      body: {
        firstName: "مریم",
        lastName: "کرمی",
        phone: "09184445566",
        nationalId: "1234567891",
        password: "UserPass#2026!",
        confirmPassword: "UserPass#2026!",
      },
    });
    assert.equal(regA.status, 201);
    const tokenA = regA.data.token;
    const userIdA = regA.data.userId;

    const regLegacy = await jsonReq(apiBase, "/api/auth/register", {
      method: "POST",
      body: {
        firstName: "کیوان",
        lastName: "مرادی",
        phone: "09187778899",
        nationalId: "0012345679",
        password: "LegacyPass#2026!",
        confirmPassword: "LegacyPass#2026!",
      },
    });
    assert.equal(regLegacy.status, 201);
    const tokenLegacy = regLegacy.data.token;
    const userIdLegacy = regLegacy.data.userId;

    // Accept chat rules for both users
    assert.equal((await jsonReq(apiBase, "/api/portal/chat/accept-rules", { method: "POST", token: tokenA })).status, 200);
    assert.equal((await jsonReq(apiBase, "/api/portal/chat/accept-rules", { method: "POST", token: tokenLegacy })).status, 200);

    // Seed an existing verified legacy membership + existing conversation in Traditional Club
    const saveLegacyCfg = await jsonReq(apiBase, "/api/portal/config", {
      method: "POST",
      token: adminToken,
      body: {
        key: "mok_space_memberships",
        value: {
          items: [
            {
              id: "legacy_trad_1",
              userId: userIdLegacy,
              phone: "09187778899",
              targetType: "CLUB",
              targetId: "venue_club_traditional",
              targetTitle: "کلوب سنتی",
              status: "ACTIVE",
              expiresAtEpochMs: Date.now() + 90 * 86400_000,
            },
          ],
        },
      },
    });
    assert.equal(saveLegacyCfg.status, 200);

    // Existing verified member can immediately read & post in Traditional Club chat without re-applying
    const legacyPost = await jsonReq(apiBase, "/api/portal/chat/messages", {
      method: "POST",
      token: tokenLegacy,
      body: { roomId: "room_club_traditional", text: "پیام عضو تاییدشده قبلی کلوب سنتی" },
    });
    assert.equal(legacyPost.status, 201);
    const legacyRead = await jsonReq(apiBase, "/api/portal/chat/messages?roomId=room_club_traditional", {
      token: tokenLegacy,
    });
    assert.equal(legacyRead.status, 200);
    assert.equal(legacyRead.data.messages.length, 1);

    // 4. Non-member (userA) MUST be blocked (403) from reading AND posting in ALL club chats via direct API URL
    for (const roomId of ["room_club_traditional", "room_club_fusion", "room_club_folk"]) {
      const readDenied = await jsonReq(apiBase, `/api/portal/chat/messages?roomId=${roomId}`, { token: tokenA });
      assert.equal(readDenied.status, 403, `Expected 403 reading ${roomId}`);
      const postDenied = await jsonReq(apiBase, "/api/portal/chat/messages", {
        method: "POST",
        token: tokenA,
        body: { roomId, text: "تلاش غیرمجاز" },
      });
      assert.equal(postDenied.status, 403, `Expected 403 posting to ${roomId}`);
    }

    // 5. UserA submits membership request for کلوب تلفیقی -> PENDING (does NOT grant chat access!)
    const fusionReq = await jsonReq(apiBase, "/api/portal/section-memberships", {
      method: "POST",
      token: tokenA,
      body: {
        sectionType: "CLUB",
        sectionId: "venue_club_fusion",
        sectionTitle: "کلوب تلفیقی",
        requestNote: "نوازنده تار و گیتار الکتریک",
      },
    });
    assert.equal(fusionReq.status, 201);
    assert.equal(fusionReq.data.status, "PENDING");
    assert.equal(fusionReq.data.hasAccess, false);

    // Duplicate submission (even using canonical alias club_fusion) MUST be rejected with 409
    const dupFusionReq = await jsonReq(apiBase, "/api/portal/section-memberships", {
      method: "POST",
      token: tokenA,
      body: {
        sectionType: "CLUB",
        sectionId: "club_fusion",
        sectionTitle: "کلوب تلفیقی",
        requestNote: "ارسال تکراری",
      },
    });
    assert.equal(dupFusionReq.status, 409);
    assert.equal(dupFusionReq.data.error, "DUPLICATE_PENDING_REQUEST");

    // Pending user STILL blocked (403) from reading or posting in کلوب تلفیقی chat
    assert.equal(
      (await jsonReq(apiBase, "/api/portal/chat/messages?roomId=room_club_fusion", { token: tokenA })).status,
      403
    );
    assert.equal(
      (
        await jsonReq(apiBase, "/api/portal/chat/messages", {
          method: "POST",
          token: tokenA,
          body: { roomId: "room_club_fusion", text: "پیام قبل از تایید" },
        })
      ).status,
      403
    );

    // 6. UserA submits membership request for کلوب محلی -> admin REJECTS without allowResubmit -> blocked from resubmitting
    const folkReq = await jsonReq(apiBase, "/api/portal/section-memberships", {
      method: "POST",
      token: tokenA,
      body: {
        sectionType: "CLUB",
        sectionId: "venue_club_folk",
        sectionTitle: "کلوب محلی",
        requestNote: "علاقه‌مند موسیقی مقامی",
      },
    });
    assert.equal(folkReq.status, 201);

    const rejectLocked = await jsonReq(apiBase, `/api/admin/section-memberships/${folkReq.data.id}`, {
      method: "PATCH",
      token: adminToken,
      body: { action: "REJECT", adminNote: "نیاز به تکمیل مدارک", allowResubmit: false },
    });
    assert.equal(rejectLocked.status, 200);
    assert.equal(rejectLocked.data.membership.status, "REJECTED");
    assert.equal(rejectLocked.data.membership.allowResubmit, false);

    // Resubmit blocked when allowResubmit === false (403)
    const resubmitBlocked = await jsonReq(apiBase, "/api/portal/section-memberships", {
      method: "POST",
      token: tokenA,
      body: { sectionType: "CLUB", sectionId: "venue_club_folk", requestNote: "تلاش مجدد غیرمجاز" },
    });
    assert.equal(resubmitBlocked.status, 403);
    assert.equal(resubmitBlocked.data.error, "RESUBMISSION_NOT_ALLOWED");

    // Admin updates rejection rule to allowResubmit: true -> user CAN resubmit back to PENDING (still no chat access!)
    const rejectAllow = await jsonReq(apiBase, `/api/admin/section-memberships/${folkReq.data.id}`, {
      method: "PATCH",
      token: adminToken,
      body: { action: "REJECT", adminNote: "مدارک را تکمیل و دوباره ارسال کنید", allowResubmit: true },
    });
    assert.equal(rejectAllow.status, 200);
    assert.equal(rejectAllow.data.membership.allowResubmit, true);

    const resubmitted = await jsonReq(apiBase, "/api/portal/section-memberships", {
      method: "POST",
      token: tokenA,
      body: { sectionType: "CLUB", sectionId: "venue_club_folk", requestNote: "مدارک تکمیل شد" },
    });
    assert.equal(resubmitted.status, 200);
    assert.equal(resubmitted.data.status, "PENDING");
    assert.equal(
      (await jsonReq(apiBase, "/api/portal/chat/messages?roomId=room_club_folk", { token: tokenA })).status,
      403
    );

    // 7. Admin APPROVES کلوب تلفیقی -> userA gains read & write access to room_club_fusion, while کلوب محلی & کلوب سنتی stay 403!
    const approveFusion = await jsonReq(apiBase, `/api/admin/section-memberships/${fusionReq.data.id}`, {
      method: "PATCH",
      token: adminToken,
      body: { action: "APPROVE", adminNote: "خوش آمدید به کلوب تلفیقی" },
    });
    assert.equal(approveFusion.status, 200);
    assert.equal(approveFusion.data.membership.status, "ACTIVE");

    const postFusionOk = await jsonReq(apiBase, "/api/portal/chat/messages", {
      method: "POST",
      token: tokenA,
      body: { roomId: "room_club_fusion", text: "سلام اعضای کلوب تلفیقی!" },
    });
    assert.equal(postFusionOk.status, 201);

    const readFusionOk = await jsonReq(apiBase, "/api/portal/chat/messages?roomId=room_club_fusion", {
      token: tokenA,
    });
    assert.equal(readFusionOk.status, 200);
    assert.equal(readFusionOk.data.messages.length, 1);

    // Independence check: userA is STILL blocked from کلوب محلی and کلوب سنتی!
    assert.equal(
      (await jsonReq(apiBase, "/api/portal/chat/messages?roomId=room_club_folk", { token: tokenA })).status,
      403
    );
    assert.equal(
      (await jsonReq(apiBase, "/api/portal/chat/messages?roomId=room_club_traditional", { token: tokenA })).status,
      403
    );

    // 8. Restart server from disk & re-login -> verify memberships, both new clubs, and existing conversations survive!
    await new Promise((resolve) => server.close(resolve));
    authService = new BtmoAuthService({
      storePath,
      tokenSecret: "mok-clubs-workflow-test-secret-32-chars!",
    });
    server = createBtmoHttpServer(authService, "local-json", createPortalMediaStore(mediaDir));
    await new Promise((resolve) => server.listen(0, "127.0.0.1", resolve));
    apiBase = `http://127.0.0.1:${server.address().port}`;

    const reloginA = await jsonReq(apiBase, "/api/auth/login", {
      method: "POST",
      body: { phone: "09184445566", password: "UserPass#2026!" },
    });
    assert.equal(reloginA.status, 200);
    const freshTokenA = reloginA.data.token;

    const myMemberships = await jsonReq(apiBase, "/api/portal/section-memberships", { token: freshTokenA });
    assert.equal(myMemberships.status, 200);
    const fusionMemAfter = myMemberships.data.memberships.find((m) => m.sectionId === "venue_club_fusion");
    const folkMemAfter = myMemberships.data.memberships.find((m) => m.sectionId === "venue_club_folk");
    assert.equal(fusionMemAfter?.status, "ACTIVE");
    assert.equal(folkMemAfter?.status, "PENDING");

    // Existing messages in fusion & traditional clubs survived restart cleanly
    const fusionMsgsAfter = await jsonReq(apiBase, "/api/portal/chat/messages?roomId=room_club_fusion", {
      token: freshTokenA,
    });
    assert.equal(fusionMsgsAfter.status, 200);
    assert.equal(fusionMsgsAfter.data.messages.length, 1);

    const reloginLegacy = await jsonReq(apiBase, "/api/auth/login", {
      method: "POST",
      body: { phone: "09187778899", password: "LegacyPass#2026!" },
    });
    assert.equal(reloginLegacy.status, 200);
    const tradMsgsAfter = await jsonReq(apiBase, "/api/portal/chat/messages?roomId=room_club_traditional", {
      token: reloginLegacy.data.token,
    });
    assert.equal(tradMsgsAfter.status, 200);
    assert.equal(tradMsgsAfter.data.messages.length, 1);
  } finally {
    server.close();
  }
});
