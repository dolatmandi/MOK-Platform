import test from "node:test";
import assert from "node:assert/strict";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import { BtmoAuthService } from "../src/authCore.mjs";
import { createBtmoHttpServer } from "../src/server.mjs";
import { createPortalMediaStore } from "../src/mediaStore.mjs";

async function apiJson(baseUrl, reqPath, { method = "GET", token = "", body = null } = {}) {
  const headers = {};
  if (token) headers.Authorization = `Bearer ${token}`;
  if (body !== null) headers["Content-Type"] = "application/json";
  const resp = await fetch(`${baseUrl}${reqPath}`, {
    method,
    headers,
    body: body !== null ? JSON.stringify(body) : undefined,
  });
  const text = await resp.text();
  let data = null;
  try {
    data = JSON.parse(text);
  } catch {
    data = { raw: text };
  }
  return { status: resp.status, data };
}

test("Atlas & Angels member cards & media uploads enforce MOK admin authorization on backend while preserving existing records and immediate public visibility", async () => {
  const tmpDir = fs.mkdtempSync(path.join(os.tmpdir(), "mok-atlas-angels-"));
  const storePath = path.join(tmpDir, "db.json");
  const mediaDir = path.join(tmpDir, "media");
  const service = new BtmoAuthService({
    storePath,
    tokenSecret: "test-secret-atlas-angels-123456-abcdef",
  });
  service.bootstrapOwnerIfNeeded({
    username: "admin",
    initialPassword: "OwnerBootPassword!123",
  });
  const mediaStore = createPortalMediaStore(mediaDir);
  const httpServer = createBtmoHttpServer(service, "local-json", mediaStore);
  await new Promise((resolve) => httpServer.listen(0, "127.0.0.1", resolve));
  const { port } = httpServer.address();
  const baseUrl = `http://127.0.0.1:${port}`;

  const validJpegBase64 = Buffer.from([
    0xff, 0xd8, 0xff, 0xe0, 0x00, 0x10, 0x4a, 0x46, 0x49, 0x46, 0x00, 0x01, 0xff, 0xd9,
  ]).toString("base64");

  try {
    // 1. Login as Owner & rotate password
    const ownerLogin = await apiJson(baseUrl, "/api/admin/login", {
      method: "POST",
      body: { username: "admin", password: "OwnerBootPassword!123" },
    });
    assert.equal(ownerLogin.status, 200);
    const ownerRot = await apiJson(baseUrl, "/api/admin/change-password", {
      method: "POST",
      token: ownerLogin.data.token,
      body: { newPassword: "OwnerStrongPassword!789", confirmPassword: "OwnerStrongPassword!789" },
    });
    assert.equal(ownerRot.status, 200);
    const ownerToken = ownerRot.data.token;

    // Seed an existing card prior to new operations to verify preservation
    const existingSeed = await apiJson(baseUrl, "/api/portal/cms/notable_members", {
      method: "POST",
      token: ownerToken,
      body: {
        id: "nm_existing_1",
        fullName: "عضو قدیمی اتلس",
        titleOrRole: "اتلس (Atlas) — تشکل‌های دانش‌آموزی موسیقی کرمانشاه",
        sector: "ATLAS",
        organizationOrGroup: "تشکل‌های دانش‌آموزی موسیقی کرمانشاه",
        instrumentOrSpecialty: "سه‌تار",
        published: true,
      },
    });
    assert.equal(existingSeed.status, 200);

    // 2. Register a regular user & login
    const userReg = await apiJson(baseUrl, "/api/auth/register", {
      method: "POST",
      body: {
        firstName: "سارا",
        lastName: "احمدی",
        phone: "09181112233",
        nationalId: "0010000003",
        password: "UserPass!123",
        confirmPassword: "UserPass!123",
        publicUsername: "sara_student",
      },
    });
    assert.equal(userReg.status, 201);
    const userToken = userReg.data.token;

    // Create a restricted Events-only admin (lacks PAGES / ARTISTS)
    const restrictedCreate = await apiJson(baseUrl, "/api/admin/admins", {
      method: "POST",
      token: ownerToken,
      body: {
        username: "events_mgr",
        password: "AdminPass!123",
        role: "Admin",
        permissions: ["EVENTS"],
      },
    });
    assert.equal(restrictedCreate.status, 201);
    const restrictedLogin = await apiJson(baseUrl, "/api/admin/login", {
      method: "POST",
      body: { username: "events_mgr", password: "AdminPass!123" },
    });
    const restrictedRot = await apiJson(baseUrl, "/api/admin/change-password", {
      method: "POST",
      token: restrictedLogin.data.token,
      body: { newPassword: "AdminStrong!123", confirmPassword: "AdminStrong!123" },
    });
    const eventsOnlyToken = restrictedRot.data.token;

    // 3. Regular users & guests MUST be blocked from adding, editing, deleting, config-updating, or uploading card photos
    for (const attempt of [
      // Add / edit card
      { path: "/api/portal/cms/notable_members", method: "POST", body: { fullName: "هکر", sector: "ATLAS", published: true } },
      // Edit existing card
      { path: "/api/portal/cms/notable_members", method: "POST", body: { id: "nm_existing_1", fullName: "تغییر غیرمجاز", sector: "ATLAS" } },
      // Delete existing card
      { path: "/api/portal/cms/notable_members/nm_existing_1", method: "DELETE" },
      // Portal config overwrite
      { path: "/api/portal/config", method: "POST", body: { key: "mok_notable_members", value: { items: [] } } },
      // Upload card photo (notable-members)
      {
        path: "/api/portal/media/upload",
        method: "POST",
        body: { folder: "notable-members", fileName: "card.jpg", mimeType: "image/jpeg", base64Data: validJpegBase64 },
      },
      // Chunked upload init (notable-members)
      {
        path: "/api/portal/media/uploads/init",
        method: "POST",
        body: { folder: "notable-members", fileName: "card.jpg", mimeType: "image/jpeg", totalBytes: 14 },
      },
      // Upload card photo (atlas / angels folder aliases)
      {
        path: "/api/portal/media/upload",
        method: "POST",
        body: { folder: "atlas", fileName: "card.jpg", mimeType: "image/jpeg", base64Data: validJpegBase64 },
      },
    ]) {
      const unauth = await apiJson(baseUrl, attempt.path, { method: attempt.method, body: attempt.body ?? null });
      assert.equal(unauth.status, 401, `Guest must get 401 on ${attempt.method} ${attempt.path}`);

      const regRes = await apiJson(baseUrl, attempt.path, { method: attempt.method, token: userToken, body: attempt.body ?? null });
      assert.equal(regRes.status, 403, `Regular user must get 403 on ${attempt.method} ${attempt.path}`);

      const restrictedRes = await apiJson(baseUrl, attempt.path, { method: attempt.method, token: eventsOnlyToken, body: attempt.body ?? null });
      assert.equal(restrictedRes.status, 403, `Events-only admin must get 403 on ${attempt.method} ${attempt.path}`);
    }

    // Regular user can STILL upload their own profile photo (regression guard)
    const userAvatarUpload = await apiJson(baseUrl, "/api/portal/media/upload", {
      method: "POST",
      token: userToken,
      body: { folder: "avatars", scope: "PROFILE_PHOTO", fileName: "me.jpg", mimeType: "image/jpeg", base64Data: validJpegBase64 },
    });
    assert.equal(userAvatarUpload.status, 201);

    // 4. Authenticated MOK administrator CAN upload photo and manage Atlas & Angels cards
    const adminPhotoUpload = await apiJson(baseUrl, "/api/portal/media/upload", {
      method: "POST",
      token: ownerToken,
      body: { folder: "notable-members", fileName: "atlas_member.jpg", mimeType: "image/jpeg", base64Data: validJpegBase64 },
    });
    assert.equal(adminPhotoUpload.status, 201);
    const uploadedPhotoUrl = adminPhotoUpload.data.url;
    assert.ok(uploadedPhotoUrl.startsWith("/api/portal/media/"));

    const addAtlas = await apiJson(baseUrl, "/api/portal/cms/notable_members", {
      method: "POST",
      token: ownerToken,
      body: {
        id: "nm_atlas_new",
        fullName: "کیانوش فرهادی",
        titleOrRole: "اتلس (Atlas) — تشکل‌های دانش‌آموزی موسیقی کرمانشاه",
        sector: "ATLAS",
        organizationOrGroup: "تشکل‌های دانش‌آموزی موسیقی کرمانشاه",
        instrumentOrSpecialty: "ویولن",
        story: "نوازنده جوان تشکل دانش‌آموزی",
        photoUrl: uploadedPhotoUrl,
        published: true,
      },
    });
    assert.equal(addAtlas.status, 200);

    const addAngels = await apiJson(baseUrl, "/api/portal/cms/notable_members", {
      method: "POST",
      token: ownerToken,
      body: {
        id: "nm_angels_new",
        fullName: "مهسا نادری",
        titleOrRole: "انجلز (Angels) — تشکل‌های دانش‌آموزی موسیقی کرمانشاه",
        sector: "GOLDEN_ANGELS",
        organizationOrGroup: "تشکل‌های دانش‌آموزی موسیقی کرمانشاه",
        instrumentOrSpecialty: "پیانو",
        story: "همکار اجرایی بخش انجلز",
        photoUrl: uploadedPhotoUrl,
        published: true,
      },
    });
    assert.equal(addAngels.status, 200);

    // Edit Atlas card
    const editAtlas = await apiJson(baseUrl, "/api/portal/cms/notable_members", {
      method: "POST",
      token: ownerToken,
      body: {
        ...addAtlas.data,
        instrumentOrSpecialty: "ویولن و کمانچه",
      },
    });
    assert.equal(editAtlas.status, 200);
    assert.equal(editAtlas.data.instrumentOrSpecialty, "ویولن و کمانچه");

    // 5. Public sync immediately reflects existing card + edited Atlas card + new Angels card (visible to regular users & guests)
    const syncRes = await apiJson(baseUrl, "/api/portal/sync", { method: "GET", token: userToken });
    assert.equal(syncRes.status, 200);
    const members = syncRes.data.collections.notable_members;
    assert.ok(members.some((m) => m.id === "nm_existing_1" && m.fullName === "عضو قدیمی اتلس"));
    assert.ok(members.some((m) => m.id === "nm_atlas_new" && m.instrumentOrSpecialty === "ویولن و کمانچه" && m.photoUrl === uploadedPhotoUrl));
    assert.ok(members.some((m) => m.id === "nm_angels_new" && m.sector === "GOLDEN_ANGELS"));

    // Regular user CANNOT delete uploaded media or Angels card
    const mediaPath = new URL(uploadedPhotoUrl, baseUrl).pathname;
    const regDeleteMedia = await apiJson(baseUrl, mediaPath, { method: "DELETE", token: userToken });
    assert.equal(regDeleteMedia.status, 403);

    // Admin deletes Angels card and preserves remaining records
    const adminDelete = await apiJson(baseUrl, "/api/portal/cms/notable_members/nm_angels_new", {
      method: "DELETE",
      token: ownerToken,
    });
    assert.equal(adminDelete.status, 200);

    const syncAfterDelete = await apiJson(baseUrl, "/api/portal/sync", { method: "GET" });
    const membersAfter = syncAfterDelete.data.collections.notable_members;
    assert.equal(membersAfter.some((m) => m.id === "nm_angels_new"), false);
    assert.ok(membersAfter.some((m) => m.id === "nm_existing_1"));
    assert.ok(membersAfter.some((m) => m.id === "nm_atlas_new"));
  } finally {
    httpServer.close();
  }
});
