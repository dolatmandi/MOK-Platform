import test from "node:test";
import assert from "node:assert/strict";
import http from "node:http";
import crypto from "node:crypto";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import { BtmoAuthService } from "../src/authCore.mjs";
import { createBtmoHttpServer } from "../src/server.mjs";
import { createPortalMediaStore } from "../src/mediaStore.mjs";
import { runTeamForumAccessMigration } from "../scripts/migrate-team-forum-access.mjs";

function encodeClientWsTextFrame(text) {
  const payload = Buffer.from(String(text), "utf8");
  const maskKey = crypto.randomBytes(4);
  const len = payload.length;
  let header;
  if (len < 126) {
    header = Buffer.alloc(2);
    header[0] = 0x81;
    header[1] = 0x80 | len;
  } else {
    header = Buffer.alloc(4);
    header[0] = 0x81;
    header[1] = 0x80 | 126;
    header.writeUInt16BE(len, 2);
  }
  const masked = Buffer.from(payload);
  for (let i = 0; i < masked.length; i++) masked[i] ^= maskKey[i % 4];
  return Buffer.concat([header, maskKey, masked]);
}

function decodeServerWsFrames(buf) {
  const frames = [];
  let offset = 0;
  while (offset + 2 <= buf.length) {
    const opcode = buf[offset] & 0x0f;
    let len = buf[offset + 1] & 0x7f;
    let cursor = offset + 2;
    if (len === 126) {
      if (cursor + 2 > buf.length) break;
      len = buf.readUInt16BE(cursor);
      cursor += 2;
    }
    if (cursor + len > buf.length) break;
    frames.push({ opcode, text: buf.subarray(cursor, cursor + len).toString("utf8") });
    offset = cursor + len;
  }
  return { frames, remaining: buf.subarray(offset) };
}

function connectWs({ port, pathWithQuery }) {
  return new Promise((resolve, reject) => {
    const key = crypto.randomBytes(16).toString("base64");
    const req = http.request({
      hostname: "127.0.0.1",
      port,
      path: pathWithQuery,
      method: "GET",
      headers: {
        Connection: "Upgrade",
        Upgrade: "websocket",
        "Sec-WebSocket-Key": key,
        "Sec-WebSocket-Version": "13",
      },
    });
    req.on("upgrade", (res, socket, head) => {
      const events = [];
      let rawBuf = head && head.length ? Buffer.from(head) : Buffer.alloc(0);
      let closed = false;
      const pushBuf = (chunk) => {
        rawBuf = Buffer.concat([rawBuf, chunk]);
        const { frames, remaining } = decodeServerWsFrames(rawBuf);
        rawBuf = remaining;
        for (const f of frames) {
          if (f.opcode === 0x1) {
            try {
              events.push(JSON.parse(f.text));
            } catch {}
          }
        }
      };
      if (rawBuf.length) pushBuf(Buffer.alloc(0));
      socket.on("data", pushBuf);
      socket.on("close", () => {
        closed = true;
      });
      resolve({
        socket,
        events,
        isClosed: () => closed,
        sendJson: (obj) => socket.write(encodeClientWsTextFrame(JSON.stringify(obj))),
        waitForEvent: async (predicate, timeoutMs = 1500) => {
          const started = Date.now();
          while (Date.now() - started < timeoutMs) {
            const match = events.find(predicate);
            if (match) return match;
            await new Promise((r) => setTimeout(r, 20));
          }
          throw new Error(`Timed out waiting for WS event. Received: ${JSON.stringify(events)}`);
        },
        close: () => socket.destroy(),
      });
    });
    req.on("response", (res) => reject(new Error(`Unexpected HTTP status ${res.statusCode}`)));
    req.on("error", reject);
    req.end();
  });
}

async function apiJson(baseUrl, pathname, { method = "GET", token = "", body = null } = {}) {
  const headers = {};
  if (token) headers.Authorization = `Bearer ${token}`;
  if (body !== null) headers["Content-Type"] = "application/json";
  const resp = await fetch(`${baseUrl}${pathname}`, {
    method,
    headers,
    body: body !== null ? JSON.stringify(body) : undefined,
  });
  const data = await resp.json().catch(() => ({}));
  return { status: resp.status, data };
}

async function loginAdmin(baseUrl, username, password, rotatedPassword = "") {
  const login = await apiJson(baseUrl, "/api/admin/login", {
    method: "POST",
    body: { username, password },
  });
  assert.equal(login.status, 200, `Login failed for ${username}: ${JSON.stringify(login.data)}`);
  let token = login.data.token;
  if (login.data.mustChangePassword && rotatedPassword) {
    const chg = await apiJson(baseUrl, "/api/admin/change-password", {
      method: "POST",
      token,
      body: { newPassword: rotatedPassword, confirmPassword: rotatedPassword },
    });
    assert.equal(chg.status, 200);
    token = chg.data.token || token;
  }
  return token;
}

test("Management Forum: public metadata, private RBAC, lookup, live WS updates, signed media, and full lifecycle", async () => {
  const tmpDir = fs.mkdtempSync(path.join(os.tmpdir(), "mok-forum-sec-"));
  const storePath = path.join(tmpDir, "store.json");
  let fakeNow = 1_760_000_000_000;
  const authService = new BtmoAuthService({
    storePath,
    tokenSecret: "test-secret-key-minimum-32-chars-long-999",
    nowFn: () => fakeNow,
  });
  await authService.bootstrapOwnerIfNeeded({
    username: "admin",
    initialPassword: "OwnerInit!123",
    phone: "09189282867",
  });
  const mediaStore = createPortalMediaStore(path.join(tmpDir, "media"));
  const server = createBtmoHttpServer(authService, "local-json", mediaStore);
  await new Promise((resolve) => server.listen(0, "127.0.0.1", resolve));
  const { port } = server.address();
  const baseUrl = `http://127.0.0.1:${port}`;
  const openSockets = [];

  try {
    const ownerToken = await loginAdmin(baseUrl, "admin", "OwnerInit!123", "OwnerStrong!987");

    // 1. Public metadata endpoint exposes zero member data
    const pubInfo = await apiJson(baseUrl, "/api/portal/team-forum/public-info");
    assert.equal(pubInfo.status, 200);
    assert.equal(pubInfo.data.roomId, "room_mok_team_forum");
    assert.equal(pubInfo.data.title, "تالار هم‌اندیشی و مدیریت MOK");
    assert.equal(pubInfo.data.isPrivate, true);
    assert.equal(pubInfo.data.authorizedUserIds, undefined);
    assert.equal(pubInfo.data.members, undefined);

    // Unauthenticated access checks rejected
    assert.equal((await apiJson(baseUrl, "/api/portal/team-forum/access")).status, 401);
    assert.equal((await apiJson(baseUrl, "/api/portal/chat/messages?roomId=room_mok_team_forum")).status, 401);
    assert.equal((await apiJson(baseUrl, "/api/portal/presence?roomId=room_mok_team_forum")).status, 401);
    assert.equal(
      (await apiJson(baseUrl, "/api/portal/config", {
        method: "POST",
        body: { key: "mok_team_forum_access", value: { authorizedUserIds: ["evil"] } },
      })).status,
      401
    );

    // Portal sync includes public info only and strips mok_team_forum_access
    const syncRes = await apiJson(baseUrl, "/api/portal/sync");
    assert.equal(syncRes.status, 200);
    assert.equal(syncRes.data.teamForumPublicInfo?.roomId, "room_mok_team_forum");
    assert.equal(syncRes.data.portalConfig?.mok_team_forum_access, undefined);

    // 2. Register two ordinary users (Reza & Mina)
    const regReza = await apiJson(baseUrl, "/api/auth/register", {
      method: "POST",
      body: {
        firstName: "رضا",
        lastName: "محمدی",
        phone: "09123334455",
        nationalId: "0010356878",
        password: "UserPass!123",
        confirmPassword: "UserPass!123",
        publicUsername: "reza_kamancheh",
      },
    });
    assert.equal(regReza.status, 201);
    const rezaToken = regReza.data.token;
    const rezaId = regReza.data.userId || regReza.data.user?.userId || authService.verifyToken(rezaToken).user?.userId;
    assert.ok(rezaId);

    const regMina = await apiJson(baseUrl, "/api/auth/register", {
      method: "POST",
      body: {
        firstName: "مینا",
        lastName: "رضایی",
        phone: "09123334466",
        nationalId: "0023456787",
        password: "UserPass!123",
        confirmPassword: "UserPass!123",
        publicUsername: "mina_santour",
      },
    });
    assert.equal(regMina.status, 201);
    const minaToken = regMina.data.token;

    await apiJson(baseUrl, "/api/portal/chat/accept-rules", { method: "POST", token: rezaToken });
    await apiJson(baseUrl, "/api/portal/chat/accept-rules", { method: "POST", token: minaToken });

    // Create two admins: one WITH explicit TEAM_FORUM, one WITHOUT
    const createDelegated = await apiJson(baseUrl, "/api/admin/admins", {
      method: "POST",
      token: ownerToken,
      body: {
        username: "forum_mgr",
        password: "AdminPass!123",
        role: "Admin",
        permissions: ["PAGES", "TEAM_FORUM"],
        displayTitle: "مدیر تالار",
        phone: "09181110001",
      },
    });
    assert.equal(createDelegated.status, 201, JSON.stringify(createDelegated.data));
    const delegatedToken = await loginAdmin(baseUrl, "forum_mgr", "AdminPass!123", "AdminPass!999");

    const createPlainAdmin = await apiJson(baseUrl, "/api/admin/admins", {
      method: "POST",
      token: ownerToken,
      body: {
        username: "plain_editor",
        password: "AdminPass!123",
        role: "Admin",
        permissions: ["PAGES", "EVENTS", "USERS"],
        displayTitle: "مدیر محتوا",
        phone: "09181110002",
      },
    });
    assert.equal(createPlainAdmin.status, 201, JSON.stringify(createPlainAdmin.data));
    const plainAdminToken = await loginAdmin(baseUrl, "plain_editor", "AdminPass!123", "AdminPass!888");

    // Create a general hall room for forwarding & WS side-channel tests
    const hallRoomRes = await apiJson(baseUrl, "/api/portal/chat/rooms", {
      method: "POST",
      token: ownerToken,
      body: { title: "تالار عمومی تست", roomType: "HALL" },
    });
    assert.equal(hallRoomRes.status, 201);
    const hallRoomId = hallRoomRes.data.id;

    // Owner posts a confidential message & records presence in the management forum
    const ownerMsg = await apiJson(baseUrl, "/api/portal/chat/messages", {
      method: "POST",
      token: ownerToken,
      body: { roomId: "room_mok_team_forum", messageType: "TEXT", text: "پیام محرمانه مدیریت MOK" },
    });
    assert.equal(ownerMsg.status, 201);
    const secretMsgId = ownerMsg.data.id;
    assert.equal(
      (await apiJson(baseUrl, "/api/portal/presence/heartbeat", {
        method: "POST",
        token: ownerToken,
        body: { roomId: "room_mok_team_forum" },
      })).status,
      200
    );

    // Owner uploads a private media file to the forum
    const pngBase64 = Buffer.from("89504e470d0a1a0a0000000d49484452", "hex").toString("base64");
    const ownerUpload = await apiJson(baseUrl, "/api/portal/media/upload", {
      method: "POST",
      token: ownerToken,
      body: {
        roomId: "room_mok_team_forum",
        fileName: "agenda.png",
        mimeType: "image/png",
        base64Data: pngBase64,
      },
    });
    assert.equal(ownerUpload.status, 201, JSON.stringify(ownerUpload.data));
    const ownerMediaId = ownerUpload.data.id;

    // 3. Unauthorized ordinary user (Reza) blocked on EVERY endpoint & leaks zero data
    const rezaAccessBefore = await apiJson(baseUrl, "/api/portal/team-forum/access", { token: rezaToken });
    assert.equal(rezaAccessBefore.status, 200);
    assert.equal(rezaAccessBefore.data.canAccess, false);
    assert.equal(rezaAccessBefore.data.canManage, false);
    assert.equal(rezaAccessBefore.data.accessStatus, "NONE");
    assert.deepEqual(rezaAccessBefore.data.authorizedUserIds, []);
    assert.deepEqual(rezaAccessBefore.data.members, []);

    assert.equal((await apiJson(baseUrl, "/api/portal/chat/messages?roomId=room_mok_team_forum", { token: rezaToken })).status, 403);
    assert.equal((await apiJson(baseUrl, "/api/portal/chat/messages?roomId=room_mok_management", { token: rezaToken })).status, 403);
    assert.equal((await apiJson(baseUrl, "/api/portal/chat/messages", { method: "POST", token: rezaToken, body: { roomId: "room_mok_team_forum", text: "hack" } })).status, 403);
    assert.equal((await apiJson(baseUrl, `/api/portal/chat/messages/${secretMsgId}`, { method: "PATCH", token: rezaToken, body: { text: "edit" } })).status, 403);
    assert.equal((await apiJson(baseUrl, `/api/portal/chat/messages/${secretMsgId}`, { method: "DELETE", token: rezaToken })).status, 403);
    assert.equal((await apiJson(baseUrl, `/api/portal/chat/messages/${secretMsgId}/react`, { method: "POST", token: rezaToken, body: { reactionKey: "LIKE" } })).status, 403);
    assert.equal((await apiJson(baseUrl, "/api/portal/chat/messages/forward", { method: "POST", token: rezaToken, body: { sourceMessageIds: [secretMsgId], targetRoomId: hallRoomId } })).status, 403);
    assert.equal((await apiJson(baseUrl, "/api/portal/chat/messages/read", { method: "PATCH", token: rezaToken, body: { roomId: "room_mok_team_forum" } })).status, 403);
    assert.equal((await apiJson(baseUrl, "/api/portal/presence/heartbeat", { method: "POST", token: rezaToken, body: { roomId: "room_mok_team_forum" } })).status, 403);
    assert.equal((await apiJson(baseUrl, "/api/portal/presence?roomId=room_mok_team_forum", { token: rezaToken })).status, 403);
    const rezaAllPresence = await apiJson(baseUrl, "/api/portal/presence", { token: rezaToken });
    assert.equal(rezaAllPresence.status, 200);
    assert.ok(!(rezaAllPresence.data.onlineUsers || []).some((u) => u.roomId === "room_mok_team_forum"));
    assert.equal((await apiJson(baseUrl, "/api/portal/chat/reports", { method: "POST", token: rezaToken, body: { roomId: "room_mok_team_forum", messageId: secretMsgId, reason: "probe" } })).status, 403);
    assert.equal((await apiJson(baseUrl, "/api/portal/chat/rooms/room_mok_team_forum/members", { method: "PATCH", token: rezaToken, body: { addUserId: rezaId } })).status, 403);
    assert.equal((await apiJson(baseUrl, "/api/portal/chat/rooms", { method: "POST", token: rezaToken, body: { title: "fake", roomType: "TEAM_FORUM" } })).status, 403);
    assert.equal((await apiJson(baseUrl, "/api/portal/media/upload", { method: "POST", token: rezaToken, body: { roomId: "room_mok_team_forum", fileName: "x.png", mimeType: "image/png", base64Data: pngBase64 } })).status, 403);
    assert.equal((await apiJson(baseUrl, `/api/portal/media/${ownerMediaId}/meta`, { token: rezaToken })).status, 403);
    assert.equal((await apiJson(baseUrl, `/api/portal/media/${ownerMediaId}/download-url`, { method: "POST", token: rezaToken })).status, 403);
    assert.equal((await fetch(`${baseUrl}/api/portal/media/${ownerMediaId}`, { headers: { Authorization: `Bearer ${rezaToken}` } })).status, 403);
    assert.equal((await apiJson(baseUrl, `/api/portal/media/${ownerMediaId}`, { method: "DELETE", token: rezaToken })).status, 403);
    await assert.rejects(() => connectWs({ port, pathWithQuery: `/ws/chat?token=${encodeURIComponent(rezaToken)}&roomId=room_mok_team_forum` }), /403/);

    // 4. Plain Admin WITHOUT TEAM_FORUM permission cannot lookup, manage, overwrite config, or view member lists
    const plainAccess = await apiJson(baseUrl, "/api/portal/team-forum/access", { token: plainAdminToken });
    assert.equal(plainAccess.status, 200);
    assert.equal(plainAccess.data.canManage, false);
    assert.deepEqual(plainAccess.data.authorizedUserIds, []);
    assert.deepEqual(plainAccess.data.members, []);
    assert.equal((await apiJson(baseUrl, "/api/admin/team-forum/users/lookup?q=09123334455", { token: plainAdminToken })).status, 403);
    assert.equal((await apiJson(baseUrl, "/api/admin/team-forum/access", { method: "PUT", token: plainAdminToken, body: { userId: rezaId, action: "GRANT" } })).status, 403);
    assert.equal((await apiJson(baseUrl, "/api/portal/chat/rooms/room_mok_team_forum/members", { method: "PATCH", token: plainAdminToken, body: { addUserId: rezaId } })).status, 403);
    assert.equal((await apiJson(baseUrl, "/api/portal/chat/rooms", { method: "POST", token: plainAdminToken, body: { title: "fake", roomType: "TEAM_FORUM" } })).status, 403);
    const rawConfigSave = await apiJson(baseUrl, "/api/portal/config", {
      method: "POST",
      token: ownerToken,
      body: { key: "mok_team_forum_access", value: { authorizedUserIds: [rezaId] } },
    });
    assert.equal(rawConfigSave.status, 400);
    assert.equal(rawConfigSave.data.error, "USE_DEDICATED_ENDPOINT");

    const plainOversight = await apiJson(baseUrl, "/api/admin/chat/oversight", { token: plainAdminToken });
    assert.equal(plainOversight.status, 200);
    assert.equal(plainOversight.data.canManageTeamForum, false);
    assert.deepEqual(plainOversight.data.teamForumAuthorizedUserIds, []);
    assert.deepEqual(plainOversight.data.teamForumMembers, []);

    // 5. Delegated admin WITH TEAM_FORUM permission can lookup real users (Persian digits, +98, @username, User ID) with no secrets leaked
    const lookupPhone = await apiJson(baseUrl, "/api/admin/team-forum/users/lookup?q=" + encodeURIComponent("۰۹۱۲۳۳۳۴۴۵۵"), { token: delegatedToken });
    assert.equal(lookupPhone.status, 200);
    assert.equal(lookupPhone.data.users.length, 1);
    const found = lookupPhone.data.users[0];
    assert.equal(found.userId, rezaId);
    assert.equal(found.passwordHash, undefined);
    assert.equal(found.token, undefined);
    assert.equal(found.nationalId, undefined);
    assert.equal(found.nationalCode, undefined);

    const lookupIntl = await apiJson(baseUrl, "/api/admin/team-forum/users/lookup?q=" + encodeURIComponent("+989123334455"), { token: delegatedToken });
    assert.equal(lookupIntl.status, 200);
    assert.equal(lookupIntl.data.users[0]?.userId, rezaId);

    const lookupHandle = await apiJson(baseUrl, "/api/admin/team-forum/users/lookup?q=@reza_kamancheh", { token: delegatedToken });
    assert.equal(lookupHandle.status, 200);
    assert.equal(lookupHandle.data.users[0]?.userId, rezaId);

    const lookupId = await apiJson(baseUrl, `/api/admin/team-forum/users/lookup?q=${encodeURIComponent(rezaId)}`, { token: ownerToken });
    assert.equal(lookupId.status, 200);
    assert.equal(lookupId.data.users[0]?.userId, rezaId);

    // Reject non-existent user ID & direct room member mutation
    const grantBogus = await apiJson(baseUrl, "/api/admin/team-forum/access", {
      method: "PUT",
      token: ownerToken,
      body: { userId: "usr_does_not_exist_999", action: "GRANT" },
    });
    assert.equal(grantBogus.status, 404);
    assert.equal(grantBogus.data.error, "USER_NOT_FOUND");
    assert.equal(
      (await apiJson(baseUrl, "/api/portal/chat/rooms/room_mok_team_forum/members", {
        method: "PATCH",
        token: ownerToken,
        body: { addUserId: rezaId },
      })).status,
      400
    );

    // 6. Reza connects WS to general hall room; delegated admin grants access -> Reza receives TEAM_FORUM_ACCESS_UPDATED immediately without re-login!
    const wsRezaHall = await connectWs({
      port,
      pathWithQuery: `/ws/chat?token=${encodeURIComponent(rezaToken)}&roomId=${encodeURIComponent(hallRoomId)}`,
    });
    openSockets.push(wsRezaHall);
    await wsRezaHall.waitForEvent((e) => e.type === "CONNECTED" || e.type === "SUBSCRIBED" || e.type === "ROOM_SUBSCRIBED").catch(() => {});

    const grantRes = await apiJson(baseUrl, "/api/admin/team-forum/access", {
      method: "PUT",
      token: delegatedToken,
      body: { userId: rezaId, action: "GRANT", reason: "عضویت در تیم اجرایی" },
    });
    assert.equal(grantRes.status, 200, JSON.stringify(grantRes.data));
    assert.ok(grantRes.data.authorizedUserIds.includes(rezaId));
    assert.equal(grantRes.data.member.status, "ACTIVE");
    assert.ok(grantRes.data.member.grantedAtMs > 0);
    assert.equal(grantRes.data.member.grantedBy, "forum_mgr");

    const grantedEvt = await wsRezaHall.waitForEvent((e) => e.type === "TEAM_FORUM_ACCESS_UPDATED");
    assert.equal(grantedEvt.canAccess, true);
    assert.equal(grantedEvt.accessStatus, "GRANTED");

    // Same token immediately sees canAccess: true (no re-login)
    const rezaAccessAfter = await apiJson(baseUrl, "/api/portal/team-forum/access", { token: rezaToken });
    assert.equal(rezaAccessAfter.status, 200);
    assert.equal(rezaAccessAfter.data.canAccess, true);
    assert.equal(rezaAccessAfter.data.accessStatus, "GRANTED");
    assert.deepEqual(rezaAccessAfter.data.members, []);

    // Reza can read/send messages, connect WS to forum, and download signed media (canActorStillAccessSignedMedia ok:true fix!)
    const forumMsgs = await apiJson(baseUrl, "/api/portal/chat/messages?roomId=room_mok_team_forum", { token: rezaToken });
    assert.equal(forumMsgs.status, 200);
    assert.ok((forumMsgs.data.messages || []).some((m) => m.id === secretMsgId));

    const rezaPost = await apiJson(baseUrl, "/api/portal/chat/messages", {
      method: "POST",
      token: rezaToken,
      body: { roomId: "room_mok_team_forum", text: "سلام از رضا در تالار مدیریت" },
    });
    assert.equal(rezaPost.status, 201);

    const signedUrlRes = await apiJson(baseUrl, `/api/portal/media/${ownerMediaId}/download-url`, {
      method: "POST",
      token: rezaToken,
    });
    assert.equal(signedUrlRes.status, 200, JSON.stringify(signedUrlRes.data));
    const rezaSignedUrl = signedUrlRes.data.signedUrl || signedUrlRes.data.downloadUrl;
    assert.ok(rezaSignedUrl);
    const dlOk = await fetch(`${baseUrl}${rezaSignedUrl}`);
    assert.equal(dlOk.status, 200);

    // Reza uploads his own file and initializes a chunked upload (to test revocation mid-upload)
    const rezaUpload = await apiJson(baseUrl, "/api/portal/media/upload", {
      method: "POST",
      token: rezaToken,
      body: { roomId: "room_mok_team_forum", fileName: "note.png", mimeType: "image/png", base64Data: pngBase64 },
    });
    assert.equal(rezaUpload.status, 201);
    const rezaMediaId = rezaUpload.data.id;

    const chunkInit = await apiJson(baseUrl, "/api/portal/media/uploads/init", {
      method: "POST",
      token: rezaToken,
      body: { roomId: "room_mok_team_forum", fileName: "draft.png", mimeType: "image/png", totalBytes: 16 },
    });
    assert.equal(chunkInit.status, 201);
    const pendingUploadId = chunkInit.data.uploadId;

    const wsRezaForum = await connectWs({
      port,
      pathWithQuery: `/ws/chat?token=${encodeURIComponent(rezaToken)}&roomId=room_mok_team_forum`,
    });
    openSockets.push(wsRezaForum);

    // 7. DISABLE access -> immediate 403 on API, signed URL, chunk/complete, media delete & WS ACCESS_REVOKED (while hall socket stays alive!)
    fakeNow += 5000;
    const disableRes = await apiJson(baseUrl, "/api/admin/team-forum/access", {
      method: "PUT",
      token: ownerToken,
      body: { userId: rezaId, action: "DISABLE", reason: "توقف موقت" },
    });
    assert.equal(disableRes.status, 200);
    assert.equal(disableRes.data.member.status, "DISABLED");
    assert.ok(!disableRes.data.authorizedUserIds.includes(rezaId));

    const revokedForumEvt = await wsRezaForum.waitForEvent((e) => e.type === "ACCESS_REVOKED");
    assert.equal(revokedForumEvt.roomId, "room_mok_team_forum");
    const revokedHallEvt = await wsRezaHall.waitForEvent((e) => e.type === "ACCESS_REVOKED");
    assert.equal(revokedHallEvt.roomId, "room_mok_team_forum");

    assert.equal((await apiJson(baseUrl, "/api/portal/chat/messages?roomId=room_mok_team_forum", { token: rezaToken })).status, 403);
    assert.equal((await apiJson(baseUrl, "/api/portal/chat/messages", { method: "POST", token: rezaToken, body: { roomId: "room_mok_team_forum", text: "blocked" } })).status, 403);
    assert.equal((await fetch(`${baseUrl}${rezaSignedUrl}`)).status, 403);
    assert.equal((await apiJson(baseUrl, `/api/portal/media/uploads/${pendingUploadId}/chunk`, { method: "PUT", token: rezaToken, body: { offset: 0, base64Chunk: pngBase64 } })).status, 403);
    assert.equal((await apiJson(baseUrl, `/api/portal/media/uploads/${pendingUploadId}/complete`, { method: "POST", token: rezaToken, body: { roomId: "room_mok_team_forum" } })).status, 403);
    assert.equal((await apiJson(baseUrl, `/api/portal/media/${rezaMediaId}`, { method: "DELETE", token: rezaToken })).status, 403);
    const rezaDisabledCheck = await apiJson(baseUrl, "/api/portal/team-forum/access", { token: rezaToken });
    assert.equal(rezaDisabledCheck.data.canAccess, false);
    assert.equal(rezaDisabledCheck.data.accessStatus, "DISABLED");

    // 8. RE-ENABLE -> access restored without re-login; messages/history preserved
    fakeNow += 5000;
    const enableRes = await apiJson(baseUrl, "/api/admin/team-forum/access", {
      method: "PUT",
      token: delegatedToken,
      body: { userId: rezaId, action: "ENABLE" },
    });
    assert.equal(enableRes.status, 200);
    assert.equal(enableRes.data.member.status, "ACTIVE");
    assert.equal((await apiJson(baseUrl, "/api/portal/chat/messages?roomId=room_mok_team_forum", { token: rezaToken })).status, 200);

    // 9. REVOKE -> history preserved (not hard-deleted), messages preserved, immediate 403
    fakeNow += 5000;
    const revokeRes = await apiJson(baseUrl, "/api/admin/team-forum/access", {
      method: "PUT",
      token: ownerToken,
      body: { userId: rezaId, action: "REVOKE", reason: "پایان همکاری" },
    });
    assert.equal(revokeRes.status, 200);
    assert.equal(revokeRes.data.member.status, "REVOKED");
    assert.ok(revokeRes.data.members.some((m) => m.userId === rezaId && m.status === "REVOKED"));
    assert.equal((await apiJson(baseUrl, "/api/portal/chat/messages?roomId=room_mok_team_forum", { token: rezaToken })).status, 403);
    const ownerMsgsAfter = await apiJson(baseUrl, "/api/portal/chat/messages?roomId=room_mok_team_forum", { token: ownerToken });
    assert.ok((ownerMsgsAfter.data.messages || []).some((m) => m.id === rezaPost.data.id));

    // 10. Explicit DISABLE on plain_editor overrides implicit Admin role access; Primary Owner is protected
    const disableAdmin = await apiJson(baseUrl, "/api/admin/team-forum/access", {
      method: "PUT",
      token: ownerToken,
      body: { userId: "admin:plain_editor", action: "DISABLE" },
    });
    assert.equal(disableAdmin.status, 200);
    const plainAfterDisable = await apiJson(baseUrl, "/api/portal/team-forum/access", { token: plainAdminToken });
    assert.equal(plainAfterDisable.data.canAccess, false);
    assert.equal(plainAfterDisable.data.accessStatus, "DISABLED");
    assert.equal((await apiJson(baseUrl, "/api/portal/chat/messages?roomId=room_mok_team_forum", { token: plainAdminToken })).status, 403);
    const plainOversightBlocked = await apiJson(baseUrl, "/api/admin/chat/oversight", { token: plainAdminToken });
    assert.ok(!(plainOversightBlocked.data.rooms || []).some((r) => r.id === "room_mok_team_forum"));

    const disableOwner = await apiJson(baseUrl, "/api/admin/team-forum/access", {
      method: "PUT",
      token: delegatedToken,
      body: { userId: "admin:admin", action: "REVOKE" },
    });
    assert.equal(disableOwner.status, 403);
    assert.equal(disableOwner.data.error, "PRIMARY_OWNER_PROTECTED");

    // 11. Audit logs contain all 4 lifecycle actions and zero passwords/tokens
    const auditRes = await apiJson(baseUrl, "/api/admin/audit-logs", { token: ownerToken });
    assert.equal(auditRes.status, 200);
    const actions = (auditRes.data.logs || auditRes.data.auditLogs || []).map((l) => l.action);
    assert.ok(actions.includes("GRANT_TEAM_FORUM_ACCESS"), `Missing GRANT in ${JSON.stringify(actions)}`);
    assert.ok(actions.includes("DISABLE_TEAM_FORUM_ACCESS"), `Missing DISABLE in ${JSON.stringify(actions)}`);
    assert.ok(actions.includes("ENABLE_TEAM_FORUM_ACCESS"), `Missing ENABLE in ${JSON.stringify(actions)}`);
    assert.ok(actions.includes("REVOKE_TEAM_FORUM_ACCESS"), `Missing REVOKE in ${JSON.stringify(actions)}`);
    const auditBlob = JSON.stringify(auditRes.data);
    assert.ok(!auditBlob.includes("OwnerStrong!987"));
    assert.ok(!auditBlob.includes("UserPass!123"));
    assert.ok(!auditBlob.includes(ownerToken));
    assert.ok(!auditBlob.includes(rezaToken));
  } finally {
    for (const ws of openSockets) {
      try {
        ws.close();
      } catch {}
    }
    if (typeof server.closeAllConnections === "function") server.closeAllConnections();
    server.close();
    fs.rmSync(tmpDir, { recursive: true, force: true });
  }
});

test("Management Forum: safe migration script dry-run is byte-identical, apply backs up with 0o600 and preserves unresolved entries", async () => {
  const tmpDir = fs.mkdtempSync(path.join(os.tmpdir(), "mok-forum-mig-"));
  const storePath = path.join(tmpDir, "admin-auth-store.json");
  const backupDir = path.join(tmpDir, "backups");
  try {
    const svc = new BtmoAuthService({
      storePath,
      tokenSecret: "migration-test-secret-minimum-32-chars!!",
      nowFn: () => 1_760_100_000_000,
    });
    await svc.bootstrapOwnerIfNeeded({ username: "admin", initialPassword: "OwnerInit!123", phone: "09189282867" });
    const reg1 = await svc.registerUser({
      firstName: "نازنین",
      lastName: "کاظمی",
      phone: "09125551111",
      nationalId: "0010356878",
      password: "UserPass!123",
      confirmPassword: "UserPass!123",
      publicUsername: "nazanin_ney",
    });
    assert.equal(reg1.ok, true);
    const u1Id = reg1.data.userId || reg1.data.user?.userId;

    const reg2 = await svc.registerUser({
      firstName: "حسین",
      lastName: "نوری",
      phone: "09125552222",
      nationalId: "0023456787",
      password: "UserPass!123",
      confirmPassword: "UserPass!123",
      publicUsername: "hossein_daf",
    });
    assert.equal(reg2.ok, true);
    const u2Id = reg2.data.userId || reg2.data.user?.userId;

    // Seed legacy raw entries (phone with Persian digits, @username, duplicate, and unknown legacy ID)
    svc.state.portalConfig.mok_team_forum_access = {
      authorizedUserIds: ["۰۹۱۲۵۵۵۱۱۱۱", "@hossein_daf", u1Id, "legacy_unknown_xyz"],
    };
    svc._persist();
    const beforeBytes = fs.readFileSync(storePath);

    // Dry-run must NOT modify target store bytes or create backup
    const dryRes = runTeamForumAccessMigration({ storePath, apply: false });
    assert.equal(dryRes.ok, true, JSON.stringify(dryRes));
    assert.equal(dryRes.dryRun, true);
    assert.equal(dryRes.backupPath, null);
    assert.equal(Buffer.compare(beforeBytes, fs.readFileSync(storePath)), 0);

    // Apply must create 0o600 backup, remap & deduplicate canonical IDs, keep unresolvedLegacyIds, and record audit log
    process.env.ADMIN_TOKEN_SECRET = "migration-test-secret-minimum-32-chars!!";
    const applyRes = runTeamForumAccessMigration({ storePath, apply: true, backupDir });
    assert.equal(applyRes.ok, true, JSON.stringify(applyRes));
    assert.equal(applyRes.changed, true);
    assert.ok(applyRes.backupPath && fs.existsSync(applyRes.backupPath));
    assert.equal(Buffer.compare(beforeBytes, fs.readFileSync(applyRes.backupPath)), 0);
    const backupMode = fs.statSync(applyRes.backupPath).mode & 0o777;
    assert.equal(backupMode, 0o600);

    const reloaded = JSON.parse(fs.readFileSync(storePath, "utf8"));
    const cfg = reloaded.portalConfig.mok_team_forum_access;
    assert.deepEqual([...cfg.authorizedUserIds].sort(), [u1Id, u2Id].sort());
    assert.ok(cfg.members.some((m) => m.userId === u1Id && m.status === "ACTIVE"));
    assert.ok(cfg.members.some((m) => m.userId === u2Id && m.status === "ACTIVE"));
    assert.ok(cfg.unresolvedLegacyIds.some((e) => (typeof e === "string" ? e : e.rawId) === "legacy_unknown_xyz"));
    assert.ok((reloaded.auditLogs || []).some((l) => l.action === "MIGRATE_TEAM_FORUM_ACCESS"));
  } finally {
    delete process.env.ADMIN_TOKEN_SECRET;
    fs.rmSync(tmpDir, { recursive: true, force: true });
  }
});
