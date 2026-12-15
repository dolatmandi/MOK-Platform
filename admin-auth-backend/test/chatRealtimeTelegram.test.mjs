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
    req.on("response", (res) => {
      reject(new Error(`Unexpected HTTP status ${res.statusCode}`));
    });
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

test("Real-time Telegram-style chat WS, dedup, edit/delete RBAC, forward, SSRF preview, revocation & account preferences", async () => {
  const tmpDir = fs.mkdtempSync(path.join(os.tmpdir(), "btmo-chat-rt-"));
  const storePath = path.join(tmpDir, "store.json");
  const fakeNow = 1_755_000_000_000;
  const authService = new BtmoAuthService({
    storePath,
    tokenSecret: "test-secret-key-minimum-32-chars-long",
    nowFn: () => fakeNow,
  });
  await authService.bootstrapOwnerIfNeeded({ username: "owner_admin", initialPassword: "OwnerPass!23" });
  const mediaStore = createPortalMediaStore(path.join(tmpDir, "media"));
  const server = createBtmoHttpServer(authService, "local-json", mediaStore);
  await new Promise((resolve) => server.listen(0, "127.0.0.1", resolve));
  const { port } = server.address();
  const baseUrl = `http://127.0.0.1:${port}`;

  try {
    // Login owner admin
    const ownerLogin = await apiJson(baseUrl, "/api/admin/login", {
      method: "POST",
      body: { username: "owner_admin", password: "OwnerPass!23" },
    });
    assert.equal(ownerLogin.status, 200);
    let ownerToken = ownerLogin.data.token;
    if (ownerLogin.data.mustChangePassword) {
      const chg = await apiJson(baseUrl, "/api/admin/change-password", {
        method: "POST",
        token: ownerToken,
        body: { newPassword: "OwnerPass!999", confirmPassword: "OwnerPass!999" },
      });
      assert.equal(chg.status, 200);
      ownerToken = chg.data.token || ownerToken;
    }

    // Register two users
    const regSara = await apiJson(baseUrl, "/api/auth/register", {
      method: "POST",
      body: {
        firstName: "سارا",
        lastName: "احمدی",
        phone: "09121110001",
        nationalId: "0010356878",
        password: "UserPass!123",
        confirmPassword: "UserPass!123",
        publicUsername: "sara_violin",
      },
    });
    assert.equal(regSara.status, 201);
    const saraToken = regSara.data.token;

    const regAli = await apiJson(baseUrl, "/api/auth/register", {
      method: "POST",
      body: {
        firstName: "علی",
        lastName: "کریمی",
        phone: "09121110002",
        nationalId: "0023456787",
        password: "UserPass!123",
        confirmPassword: "UserPass!123",
        publicUsername: "ali_tar",
      },
    });
    assert.equal(regAli.status, 201);
    const aliToken = regAli.data.token;
    const aliUserId = regAli.data.userId || regAli.data.user?.userId || authService.verifyToken(aliToken).user?.userId;

    // Accept rules for both users
    assert.equal((await apiJson(baseUrl, "/api/portal/chat/accept-rules", { method: "POST", token: saraToken })).status, 200);
    assert.equal((await apiJson(baseUrl, "/api/portal/chat/accept-rules", { method: "POST", token: aliToken })).status, 200);

    // Create a general hall/group room with both Sara and Ali
    const roomRes = await apiJson(baseUrl, "/api/portal/chat/rooms", {
      method: "POST",
      token: ownerToken,
      body: { title: "تالار گفتگوی ویولن", roomType: "HALL" },
    });
    assert.equal(roomRes.status, 201);
    const roomId = roomRes.data.id;

    // Verify WS rejects unauthenticated upgrade and team forum for ordinary users
    await assert.rejects(() => connectWs({ port, pathWithQuery: `/ws/chat?roomId=${roomId}` }), /401/);
    await assert.rejects(() => connectWs({ port, pathWithQuery: `/ws/chat?token=${encodeURIComponent(saraToken)}&roomId=room_mok_team_forum` }), /403/);

    // Connect WS for Sara and Ali
    let wsSara;
    let wsAli;
    try {
      wsSara = await connectWs({ port, pathWithQuery: `/ws/chat?token=${encodeURIComponent(saraToken)}&roomId=${roomId}` });
      wsAli = await connectWs({ port, pathWithQuery: `/ws/chat?token=${encodeURIComponent(aliToken)}&roomId=${roomId}` });

    await wsSara.waitForEvent((e) => e.type === "CONNECTED");
    await wsAli.waitForEvent((e) => e.type === "CONNECTED");

    // 1. Send message with clientMessageId + attachments + linkPreview -> WS broadcast + dedup
    const post1 = await apiJson(baseUrl, "/api/portal/chat/messages", {
      method: "POST",
      token: saraToken,
      body: {
        roomId,
        clientMessageId: "cid_sara_1",
        text: "سلام دوستان به تالار خوش آمدید",
        messageType: "IMAGE",
        attachmentUrl: "/api/portal/media/sample.jpg",
        attachments: [{ url: "/api/portal/media/sample.jpg", name: "a.jpg", mimeType: "image/jpeg", sizeBytes: 1200 }],
      },
    });
    assert.equal(post1.status, 201);
    const createdMsg = post1.data.message;
    assert.equal(createdMsg.clientMessageId, "cid_sara_1");
    assert.equal(createdMsg.attachments.length, 1);

    // Ali receives MESSAGE_CREATED in real time, and Sara's internal senderId is masked for ordinary viewer!
    const wsCreatedForAli = await wsAli.waitForEvent((e) => e.type === "MESSAGE_CREATED" && e.message?.id === createdMsg.id);
    assert.equal(wsCreatedForAli.message.senderUsername, "sara_violin");
    assert.equal(wsCreatedForAli.message.senderId, "");

    // Duplicate send with same clientMessageId does not create duplicate
    const dupRes = await apiJson(baseUrl, "/api/portal/chat/messages", {
      method: "POST",
      token: saraToken,
      body: { roomId, clientMessageId: "cid_sara_1", text: "سلام دوستان به تالار خوش آمدید" },
    });
    assert.equal(dupRes.status, 200);
    assert.equal(dupRes.data.deduplicated, true);
    assert.equal(dupRes.data.id, createdMsg.id);

    // 2. Edit message RBAC: Ali cannot edit Sara's message; Sara can edit & broadcasts MESSAGE_UPDATED
    const forbiddenEdit = await apiJson(baseUrl, `/api/portal/chat/messages/${createdMsg.id}`, {
      method: "PATCH",
      token: aliToken,
      body: { text: "تغییر غیرمجاز" },
    });
    assert.equal(forbiddenEdit.status, 403);

    const saraEdit = await apiJson(baseUrl, `/api/portal/chat/messages/${createdMsg.id}`, {
      method: "PATCH",
      token: saraToken,
      body: { text: "سلام دوستان ویرایش‌شده" },
    });
    assert.equal(saraEdit.status, 200);
    assert.equal(saraEdit.data.isEdited, true);
    const wsUpdated = await wsAli.waitForEvent((e) => e.type === "MESSAGE_UPDATED" && e.message?.id === createdMsg.id);
    assert.equal(wsUpdated.message.text, "سلام دوستان ویرایش‌شده");
    assert.equal(wsUpdated.message.isEdited, true);

    // 3. Reaction & read receipt broadcasts
    const reactRes = await apiJson(baseUrl, `/api/portal/chat/messages/${createdMsg.id}/react`, {
      method: "POST",
      token: aliToken,
      body: { reactionKey: "❤️" },
    });
    assert.equal(reactRes.status, 200);
    await wsSara.waitForEvent((e) => e.type === "REACTION_UPDATED" && e.messageId === createdMsg.id);

    wsAli.sendJson({ type: "READ_ROOM", roomId });
    await wsSara.waitForEvent((e) => e.type === "ROOM_READ" && e.roomId === roomId);

    // 4. Direct Room & Forward RBAC
    const dmRes = await apiJson(baseUrl, "/api/portal/chat/rooms", {
      method: "POST",
      token: saraToken,
      body: { title: "گفتگو با علی", roomType: "DIRECT", targetUsername: "ali_tar" },
    });
    assert.equal(dmRes.status, 201);
    const dmResAgain = await apiJson(baseUrl, "/api/portal/chat/rooms", {
      method: "POST",
      token: saraToken,
      body: { title: "گفتگو با علی", roomType: "DIRECT", targetUsername: "ali_tar" },
    });
    assert.equal(dmResAgain.status, 200);
    assert.equal(dmResAgain.data.id, dmRes.data.id);

    const fwdRes = await apiJson(baseUrl, "/api/portal/chat/messages/forward", {
      method: "POST",
      token: saraToken,
      body: { sourceMessageIds: [createdMsg.id], targetRoomId: dmRes.data.id },
    });
    assert.equal(fwdRes.status, 201);
    assert.equal(fwdRes.data.messages[0].forwardedFromName, "سارا احمدی");

    // 5. Delete RBAC: Ali cannot delete Sara's message; Owner can delete; Sara can delete own
    const forbiddenDel = await apiJson(baseUrl, `/api/portal/chat/messages/${createdMsg.id}`, {
      method: "DELETE",
      token: aliToken,
    });
    assert.equal(forbiddenDel.status, 403);

    const ownerDel = await apiJson(baseUrl, `/api/portal/chat/messages/${createdMsg.id}`, {
      method: "DELETE",
      token: ownerToken,
    });
    assert.equal(ownerDel.status, 200);
    await wsSara.waitForEvent((e) => e.type === "MESSAGE_DELETED" && e.messageId === createdMsg.id);

    // 6. SSRF-safe link preview blocks localhost and metadata IPs
    assert.equal((await apiJson(baseUrl, "/api/portal/chat/link-preview?url=http://127.0.0.1:8080/health", { token: saraToken })).status, 403);
    assert.equal((await apiJson(baseUrl, "/api/portal/chat/link-preview?url=http://169.254.169.254/latest/meta-data/", { token: saraToken })).status, 403);
    assert.equal((await apiJson(baseUrl, "/api/portal/chat/link-preview?url=http://localhost:3000", { token: saraToken })).status, 403);

    // 7. Chat config limits
    const cfgRes = await apiJson(baseUrl, "/api/portal/chat/config", { token: saraToken });
    assert.equal(cfgRes.status, 200);
    assert.ok(cfgRes.data.maxUploadBytesByCategory.image > 0);

    // 8. Account-level appearance preferences persist across re-login
    const savePref = await apiJson(baseUrl, "/api/users/me/chat-preferences", {
      method: "PUT",
      token: saraToken,
      body: {
        themeMode: "DARK",
        backgroundId: "ai_midnight_stars",
        dimAmount: 0.4,
        patternEnabled: false,
      },
    });
    assert.equal(savePref.status, 200);
    assert.equal(savePref.data.preferences.themeMode, "DARK");

    const saraRelogin = await apiJson(baseUrl, "/api/auth/login", {
      method: "POST",
      body: { phone: "09121110001", password: "UserPass!123" },
    });
    assert.equal(saraRelogin.status, 200);
    const getPrefAfterRelogin = await apiJson(baseUrl, "/api/users/me/chat-preferences", {
      token: saraRelogin.data.token,
    });
    assert.equal(getPrefAfterRelogin.status, 200);
    assert.equal(getPrefAfterRelogin.data.preferences.themeMode, "DARK");
    assert.equal(getPrefAfterRelogin.data.preferences.backgroundId, "ai_midnight_stars");
    assert.equal(getPrefAfterRelogin.data.preferences.dimAmount, 0.4);

    // Ali's preferences are independent
    const aliPref = await apiJson(baseUrl, "/api/users/me/chat-preferences", { token: aliToken });
    assert.equal(aliPref.data.preferences.themeMode, "AUTO");

    // 9. Banning Ali in room triggers immediate ACCESS_REVOKED over WebSocket
    const banRes = await apiJson(baseUrl, `/api/admin/chat/rooms/${roomId}/bans`, {
      method: "POST",
      token: ownerToken,
      body: { userId: aliUserId, banned: true, muted: false, reason: "تست مسدودسازی" },
    });
    assert.equal(banRes.status, 200);
    await wsAli.waitForEvent((e) => e.type === "ACCESS_REVOKED" && e.roomId === roomId);

    } finally {
      wsSara?.close();
      wsAli?.close();
    }
  } finally {
    if (typeof server.closeAllConnections === "function") server.closeAllConnections();
    server.close();
  }
});

test("Part 3 Security Verification: DM privacy, private media ACL, scoped admin permissions & immediate admin revocation", async () => {
  const tmpDir = fs.mkdtempSync(path.join(os.tmpdir(), "btmo-sec-p3-"));
  const storePath = path.join(tmpDir, "store.json");
  const authService = new BtmoAuthService({
    storePath,
    tokenSecret: "test-secret-key-minimum-32-chars-long",
    nowFn: () => 1_756_000_000_000,
  });
  await authService.bootstrapOwnerIfNeeded({ username: "owner_admin", initialPassword: "OwnerPass!23" });
  const mediaStore = createPortalMediaStore(path.join(tmpDir, "media"));
  const server = createBtmoHttpServer(authService, "local-json", mediaStore);
  await new Promise((resolve) => server.listen(0, "127.0.0.1", resolve));
  const { port } = server.address();
  const baseUrl = `http://127.0.0.1:${port}`;

  // Valid minimal JPEG bytes (FF D8 FF E0 ...)
  const validJpegBase64 = Buffer.from([0xff, 0xd8, 0xff, 0xe0, 0x00, 0x10, 0x4a, 0x46, 0x49, 0x46]).toString("base64");

  try {
    const ownerLogin = await apiJson(baseUrl, "/api/admin/login", {
      method: "POST",
      body: { username: "owner_admin", password: "OwnerPass!23" },
    });
    const chg = await apiJson(baseUrl, "/api/admin/change-password", {
      method: "POST",
      token: ownerLogin.data.token,
      body: { newPassword: "OwnerPass!999", confirmPassword: "OwnerPass!999" },
    });
    const ownerToken = chg.data.token;

    // Register 3 ordinary users: Sara, Ali, Reza (Reza is NOT in Sara<->Ali DM)
    const regUser = async (firstName, phone, nationalId, publicUsername) => {
      const r = await apiJson(baseUrl, "/api/auth/register", {
        method: "POST",
        body: {
          firstName,
          lastName: "تست",
          phone,
          nationalId,
          password: "UserPass!123",
          confirmPassword: "UserPass!123",
          publicUsername,
        },
      });
      assert.equal(r.status, 201);
      await apiJson(baseUrl, "/api/portal/chat/accept-rules", { method: "POST", token: r.data.token });
      return r.data.token;
    };

    const saraToken = await regUser("سارا", "09121110011", "0010356878", "sara_p3");
    const aliToken = await regUser("علی", "09121110012", "0023456787", "ali_p3");
    const rezaToken = await regUser("رضا", "09121110013", "0012345679", "reza_p3");

    // 1. Private DM between Sara and Ali + Private DM media ACL
    const dmRes = await apiJson(baseUrl, "/api/portal/chat/rooms", {
      method: "POST",
      token: saraToken,
      body: { title: "گفتگو با علی", roomType: "DIRECT", targetUsername: "ali_p3" },
    });
    assert.equal(dmRes.status, 201);
    const dmRoomId = dmRes.data.id;

    const dmMediaUpload = await apiJson(baseUrl, "/api/portal/media/upload", {
      method: "POST",
      token: saraToken,
      body: {
        fileName: "dm_secret.jpg",
        mimeType: "image/jpeg",
        base64Data: validJpegBase64,
        folder: "chat",
        roomId: dmRoomId,
      },
    });
    assert.equal(dmMediaUpload.status, 201);
    const dmMediaPath = new URL(dmMediaUpload.data.url, baseUrl).pathname;

    // Post message in DM
    const dmMsg = await apiJson(baseUrl, "/api/portal/chat/messages", {
      method: "POST",
      token: saraToken,
      body: { roomId: dmRoomId, text: "پیام محرمانه", messageType: "IMAGE", attachmentUrl: dmMediaPath },
    });
    assert.equal(dmMsg.status, 201);

    // Reza (unauthorized 3rd party) cannot list DM, post DM, WS-subscribe DM, or fetch DM media
    assert.equal((await apiJson(baseUrl, `/api/portal/chat/messages?roomId=${dmRoomId}`, { token: rezaToken })).status, 403);
    assert.equal((await apiJson(baseUrl, "/api/portal/chat/messages", { method: "POST", token: rezaToken, body: { roomId: dmRoomId, text: "نفوذ" } })).status, 403);
    await assert.rejects(() => connectWs({ port, pathWithQuery: `/ws/chat?token=${encodeURIComponent(rezaToken)}&roomId=${dmRoomId}` }), /403/);
    const rezaMediaResp = await fetch(`${baseUrl}${dmMediaPath}`, { headers: { Authorization: `Bearer ${rezaToken}` } });
    assert.equal(rezaMediaResp.status, 403);

    // Ali (authorized DM member) CAN fetch DM media
    const aliMediaResp = await fetch(`${baseUrl}${dmMediaPath}`, { headers: { Authorization: `Bearer ${aliToken}` } });
    assert.equal(aliMediaResp.status, 200);

    // 2. Private personal chat wallpaper ACL (private_owner)
    const wallUpload = await apiJson(baseUrl, "/api/portal/media/upload", {
      method: "POST",
      token: saraToken,
      body: {
        fileName: "sara_wall.jpg",
        mimeType: "image/jpeg",
        base64Data: validJpegBase64,
        folder: "chat-wallpapers",
      },
    });
    assert.equal(wallUpload.status, 201);
    const wallPath = new URL(wallUpload.data.url, baseUrl).pathname;
    assert.equal((await fetch(`${baseUrl}${wallPath}`, { headers: { Authorization: `Bearer ${aliToken}` } })).status, 403);
    assert.equal((await fetch(`${baseUrl}${wallPath}`, { headers: { Authorization: `Bearer ${saraToken}` } })).status, 200);

    // 3. Owner highest permission & scoped Admin permissions
    assert.equal(
      (await apiJson(baseUrl, "/api/admin/admins", {
        method: "POST",
        token: ownerToken,
        body: { username: "events_only_admin", password: "AdminPass!123", role: "Admin", permissions: ["EVENTS"] },
      })).status,
      201
    );
    const evLogin = await apiJson(baseUrl, "/api/admin/login", { method: "POST", body: { username: "events_only_admin", password: "AdminPass!123" } });
    const evRot = await apiJson(baseUrl, "/api/admin/change-password", {
      method: "POST",
      token: evLogin.data.token,
      body: { newPassword: "AdminPass!999", confirmPassword: "AdminPass!999" },
    });
    const eventsOnlyToken = evRot.data.token;

    // events_only_admin CANNOT delete someone else's chat message, ban chat user, or manage admins
    assert.equal((await apiJson(baseUrl, `/api/portal/chat/messages/${dmMsg.data.id}`, { method: "DELETE", token: eventsOnlyToken })).status, 403);
    assert.equal((await apiJson(baseUrl, `/api/admin/chat/rooms/${dmRoomId}/bans`, { method: "POST", token: eventsOnlyToken, body: { userId: "x", banned: true } })).status, 403);
    assert.equal((await apiJson(baseUrl, "/api/admin/admins", { token: eventsOnlyToken })).status, 403);

    // 4. Management Hall (room_mok_team_forum) media + WS access + Immediate Admin Revocation
    assert.equal(
      (await apiJson(baseUrl, "/api/admin/admins", {
        method: "POST",
        token: ownerToken,
        body: { username: "hall_admin", password: "AdminPass!123", role: "Admin", permissions: ["CHAT"] },
      })).status,
      201
    );
    const hallLogin = await apiJson(baseUrl, "/api/admin/login", { method: "POST", body: { username: "hall_admin", password: "AdminPass!123" } });
    const hallRot = await apiJson(baseUrl, "/api/admin/change-password", {
      method: "POST",
      token: hallLogin.data.token,
      body: { newPassword: "AdminPass!999", confirmPassword: "AdminPass!999" },
    });
    const hallAdminToken = hallRot.data.token;

    const hallMediaUpload = await apiJson(baseUrl, "/api/portal/media/upload", {
      method: "POST",
      token: ownerToken,
      body: {
        fileName: "hall_doc.jpg",
        mimeType: "image/jpeg",
        base64Data: validJpegBase64,
        folder: "chat",
        roomId: "room_mok_team_forum",
      },
    });
    assert.equal(hallMediaUpload.status, 201);
    const hallMediaPath = new URL(hallMediaUpload.data.url, baseUrl).pathname;

    // Ordinary user blocked from hall media; active hall_admin allowed & connects to hall WS
    assert.equal((await fetch(`${baseUrl}${hallMediaPath}`, { headers: { Authorization: `Bearer ${saraToken}` } })).status, 403);
    assert.equal((await fetch(`${baseUrl}${hallMediaPath}`, { headers: { Authorization: `Bearer ${hallAdminToken}` } })).status, 200);

    const wsHallAdmin = await connectWs({
      port,
      pathWithQuery: `/ws/chat?token=${encodeURIComponent(hallAdminToken)}&roomId=room_mok_team_forum`,
    });
    try {
      await wsHallAdmin.waitForEvent((e) => e.type === "CONNECTED");

      // Owner revokes hall_admin -> immediate WS ACCESS_REVOKED + HTTP hall & media immediately 401/403
      const revokeRes = await apiJson(baseUrl, "/api/admin/admins/hall_admin", {
        method: "PATCH",
        token: ownerToken,
        body: { isRevoked: true },
      });
      assert.equal(revokeRes.status, 200);

      await wsHallAdmin.waitForEvent((e) => e.type === "ACCESS_REVOKED" && e.roomId === "room_mok_team_forum");
      const afterRevokeMsgs = await apiJson(baseUrl, "/api/portal/chat/messages?roomId=room_mok_team_forum", { token: hallAdminToken });
      assert.ok(afterRevokeMsgs.status === 401 || afterRevokeMsgs.status === 403);
      const afterRevokeMedia = await fetch(`${baseUrl}${hallMediaPath}`, { headers: { Authorization: `Bearer ${hallAdminToken}` } });
      assert.equal(afterRevokeMedia.status, 403);

      // Existing messages remain intact for Owner!
      const ownerMessages = await apiJson(baseUrl, `/api/portal/chat/messages?roomId=${dmRoomId}`, { token: ownerToken });
      assert.equal(ownerMessages.status, 200);
      assert.ok(ownerMessages.data.messages.some((m) => m.id === dmMsg.data.id));
    } finally {
      wsHallAdmin.close();
    }
  } finally {
    if (typeof server.closeAllConnections === "function") server.closeAllConnections();
    server.close();
  }
});
