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

function makeNationalId(nineDigits) {
  const digits = String(nineDigits).padStart(9, "0").slice(0, 9).split("").map(Number);
  const sum = digits.reduce((acc, d, i) => acc + d * (10 - i), 0);
  const rem = sum % 11;
  const check = rem < 2 ? rem : 11 - rem;
  return digits.join("") + String(check);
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
    req.on("upgrade", (_res, socket, head) => {
      const events = [];
      let rawBuf = head && head.length ? Buffer.from(head) : Buffer.alloc(0);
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
      resolve({
        socket,
        events,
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

async function registerUser(baseUrl, authService, { firstName, lastName, phone, nidPrefix, publicUsername, acceptRules = true }) {
  const nationalId = makeNationalId(nidPrefix);
  const reg = await apiJson(baseUrl, "/api/auth/register", {
    method: "POST",
    body: {
      firstName,
      lastName,
      phone,
      nationalId,
      password: "UserPass!123",
      confirmPassword: "UserPass!123",
      publicUsername,
    },
  });
  assert.equal(reg.status, 201, `Register failed for ${publicUsername}: ${JSON.stringify(reg.data)}`);
  const token = reg.data.token;
  const userId = reg.data.userId || reg.data.user?.userId || authService.verifyToken(token).user?.userId;
  assert.ok(userId);
  if (acceptRules) {
    const rules = await apiJson(baseUrl, "/api/portal/chat/accept-rules", { method: "POST", token });
    assert.equal(rules.status, 200, `Accept rules failed: ${JSON.stringify(rules.data)}`);
  }
  return { token, userId, phone, nationalId, publicUsername };
}

async function startFixture() {
  const tmpDir = fs.mkdtempSync(path.join(os.tmpdir(), "mok-phase4-"));
  const storePath = path.join(tmpDir, "store.json");
  let fakeNow = 1_760_500_000_000;
  const authService = new BtmoAuthService({
    storePath,
    tokenSecret: "phase4-test-secret-key-minimum-32-chars-!!",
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
  return {
    tmpDir,
    authService,
    mediaStore,
    server,
    port,
    baseUrl,
    advanceNow: (ms) => {
      fakeNow += ms;
    },
  };
}

test("Phase 4 Social Spaces: overview, preservation, membership lifecycle, blocking, RBAC, isolation, privacy, validation & events", async () => {
  const fx = await startFixture();
  const { authService, server, port, baseUrl } = fx;
  const openSockets = [];
  const pngBase64 = Buffer.from("89504e470d0a1a0a0000000d49484452", "hex").toString("base64");

  try {
    const ownerToken = await loginAdmin(baseUrl, "admin", "OwnerInit!123", "OwnerStrong!987");

    // Seed pre-existing records to prove additive-only preservation
    authService.state.cmsItems = authService.state.cmsItems || {};
    authService.state.cmsItems.clubs = [
      { id: "club_pop", name: "کلوب پاپ کرمانشاه", description: "توضیح اولیه پاپ", active: true },
      { id: "club_rock", name: "کلوب راک کرمانشاه", description: "توضیح اولیه راک", active: true },
    ];
    authService.state.cmsItems.houses = [
      { id: "house_violin", name: "خانه ویولن", description: "توضیح خانه ویولن", active: true },
    ];
    authService.state.cmsItems.events = [
      { id: "ev_pop_1", title: "شب موسیقی پاپ", clubId: "club_pop", active: true },
      { id: "ev_rock_1", title: "شب موسیقی راک", clubId: "club_rock", active: true },
    ];
    authService.state.portalConfig = authService.state.portalConfig || {};
    authService.state.portalConfig.mok_club_public_programs = {
      items: [
        { id: "prog_pop", title: "برنامه اختصاصی پاپ", clubId: "club_pop" },
        { id: "prog_rock", title: "برنامه اختصاصی راک", clubId: "club_rock" },
        { id: "prog_all_clubs", title: "برنامه عمومی کلوب‌ها" },
      ],
    };
    authService.state.portalConfig.mok_space_memberships = {
      items: [
        {
          id: "legacy_sp_1",
          targetType: "CLUB",
          targetId: "club_pop",
          userId: "usr_legacy_keep",
          userName: "عضو قدیمی",
          phone: "09120001122",
          status: "ACTIVE",
        },
      ],
    };
    authService.state.chatMessages = [
      {
        id: "msg_legacy_pop_1",
        roomId: "room_club_pop",
        senderId: "usr_legacy_keep",
        senderName: "عضو قدیمی",
        messageType: "TEXT",
        text: "پیام قدیمی تاریخچه کلوب",
        createdAtEpochMs: 1_760_000_001_000,
      },
    ];
    authService._persist();

    // Register actors (Note: managerUser intentionally does NOT accept chat rules!)
    const managerUser = await registerUser(baseUrl, authService, {
      firstName: "سارا",
      lastName: "احمدی",
      phone: "09123330001",
      nidPrefix: "001035687",
      publicUsername: "sara_mgr",
      acceptRules: false,
    });
    const modUser = await registerUser(baseUrl, authService, {
      firstName: "امیر",
      lastName: "کریمی",
      phone: "09123330002",
      nidPrefix: "002345678",
      publicUsername: "amir_mod",
      acceptRules: true,
    });
    const memberUser = await registerUser(baseUrl, authService, {
      firstName: "نرگس",
      lastName: "مرادی",
      phone: "09123330003",
      nidPrefix: "003456789",
      publicUsername: "narges_mem",
      acceptRules: true,
    });
    const outsiderUser = await registerUser(baseUrl, authService, {
      firstName: "کاوه",
      lastName: "نادری",
      phone: "09123330004",
      nidPrefix: "004567890",
      publicUsername: "kaveh_out",
      acceptRules: true,
    });
    const pendingUser = await registerUser(baseUrl, authService, {
      firstName: "لیلا",
      lastName: "حسینی",
      phone: "09123330005",
      nidPrefix: "005678901",
      publicUsername: "leila_pend",
      acceptRules: true,
    });

    // Unscoped Org Manager (not assigned to club_pop)
    const createOrgMgr = await apiJson(baseUrl, "/api/admin/admins", {
      method: "POST",
      token: ownerToken,
      body: {
        username: "unscoped_org_mgr",
        password: "AdminPass!123",
        role: "Org Manager",
        permissions: ["PAGES"],
        displayTitle: "مسئول تشکل دیگر",
        phone: "09181112233",
      },
    });
    assert.equal(createOrgMgr.status, 201, JSON.stringify(createOrgMgr.data));
    const unscopedOrgMgrToken = await loginAdmin(baseUrl, "unscoped_org_mgr", "AdminPass!123", "AdminPass!999");

    // 1. Overview & PATCH info + preservation of existing records
    const guestOverviewBefore = await apiJson(baseUrl, "/api/social-spaces/CLUB/club_pop/overview");
    assert.equal(guestOverviewBefore.status, 200);
    assert.equal(guestOverviewBefore.data.name, "کلوب پاپ");
    assert.equal(guestOverviewBefore.data.publicRoomId, "room_club_pop");
    assert.equal(guestOverviewBefore.data.managerRoomId, "");
    assert.equal(guestOverviewBefore.data.permissions.canAccessManagerChat, false);

    // Non-manager cannot edit info
    assert.equal(
      (await apiJson(baseUrl, "/api/social-spaces/CLUB/club_pop/info", {
        method: "PATCH",
        token: memberUser.token,
        body: { name: "هک" },
      })).status,
      403
    );

    const patchInfo = await apiJson(baseUrl, "/api/social-spaces/CLUB/club_pop/info", {
      method: "PATCH",
      token: ownerToken,
      body: {
        name: "کلوب پاپ مدرن کرمانشاه",
        description: "توضیح به‌روزرسانی‌شده کلوب",
        activityStatus: "ACTIVE",
        accentColorHex: "#1d4ed8",
        rulesText: "احترام متقابل الزامی است.",
      },
    });
    assert.equal(patchInfo.status, 200, JSON.stringify(patchInfo.data));
    assert.equal(patchInfo.data.name, "کلوب پاپ مدرن کرمانشاه");
    assert.equal(patchInfo.data.accentColorHex, "#1D4ED8");

    // Pre-existing CMS, chat, and legacy membership records MUST remain untouched
    assert.equal(authService.state.cmsItems.clubs[0].name, "کلوب پاپ کرمانشاه");
    assert.ok(authService.state.chatMessages.some((m) => m.id === "msg_legacy_pop_1"));
    assert.ok(authService.state.portalConfig.mok_space_memberships.items.some((s) => s.id === "legacy_sp_1"));

    // 2. Join -> Approve -> Voluntary Leave (no hard delete!) -> Re-join
    const joinRes = await apiJson(baseUrl, "/api/social-spaces/CLUB/club_pop/join", {
      method: "POST",
      token: memberUser.token,
      body: { note: "علاقه‌مند به همکاری در کلوب پاپ" },
    });
    assert.ok([200, 201].includes(joinRes.status), JSON.stringify(joinRes.data));
    const memberReqId = joinRes.data.id || joinRes.data.membership?.id;
    assert.ok(memberReqId, JSON.stringify(joinRes.data));

    const approveRes = await apiJson(baseUrl, `/api/social-spaces/CLUB/club_pop/memberships/${memberReqId}/review`, {
      method: "POST",
      token: ownerToken,
      body: { action: "APPROVE", note: "خوش آمدید" },
    });
    assert.equal(approveRes.status, 200, JSON.stringify(approveRes.data));

    const membershipsCountBeforeLeave = authService.state.sectionMemberships.length;
    const leaveRes = await apiJson(baseUrl, "/api/social-spaces/CLUB/club_pop/leave", {
      method: "POST",
      token: memberUser.token,
      body: { reason: "مرخصی موقت" },
    });
    assert.equal(leaveRes.status, 200, JSON.stringify(leaveRes.data));
    assert.equal(leaveRes.data.left, true);
    assert.equal(leaveRes.data.allowResubmit, true);

    // Record preserved (NOT hard-deleted)
    assert.equal(authService.state.sectionMemberships.length, membershipsCountBeforeLeave);
    const leftRecord = authService.state.sectionMemberships.find((m) => m.id === memberReqId);
    assert.equal(leftRecord.status, "REVOKED");
    assert.equal(leftRecord.allowResubmit, true);

    // Re-join succeeds & approve again
    const rejoinRes = await apiJson(baseUrl, "/api/social-spaces/CLUB/club_pop/join", {
      method: "POST",
      token: memberUser.token,
      body: { note: "بازگشت به کلوب" },
    });
    assert.ok([200, 201].includes(rejoinRes.status), JSON.stringify(rejoinRes.data));
    const rejoinId = rejoinRes.data.id || rejoinRes.data.membership?.id;
    assert.equal(
      (await apiJson(baseUrl, `/api/social-spaces/CLUB/club_pop/memberships/${rejoinId}/review`, {
        method: "POST",
        token: ownerToken,
        body: { action: "APPROVE" },
      })).status,
      200
    );

    // Pending user joins club_pop and stays pending; outsider stays out
    const pendingJoin = await apiJson(baseUrl, "/api/social-spaces/CLUB/club_pop/join", {
      method: "POST",
      token: pendingUser.token,
      body: { note: "درخواست عضویت" },
    });
    assert.ok([200, 201].includes(pendingJoin.status));
    const pendingReqId = pendingJoin.data.id || pendingJoin.data.membership?.id;

    // 3. Role hierarchy & assignment
    // Member cannot assign roles
    assert.equal(
      (await apiJson(baseUrl, `/api/social-spaces/CLUB/club_pop/members/${modUser.userId}/role`, {
        method: "PATCH",
        token: memberUser.token,
        body: { role: "CHAT_MODERATOR" },
      })).status,
      403
    );

    // Nobody can assign MAIN_ADMIN via community endpoint
    assert.equal(
      (await apiJson(baseUrl, `/api/social-spaces/CLUB/club_pop/members/${managerUser.userId}/role`, {
        method: "PATCH",
        token: ownerToken,
        body: { role: "MAIN_ADMIN" },
      })).status,
      400
    );

    // Owner (MAIN_ADMIN) assigns managerUser as COMMUNITY_MANAGER
    const assignMgr = await apiJson(baseUrl, `/api/social-spaces/CLUB/club_pop/members/${managerUser.userId}/role`, {
      method: "PATCH",
      token: ownerToken,
      body: { role: "COMMUNITY_MANAGER", customTitle: "دبیر کلوب پاپ" },
    });
    assert.equal(assignMgr.status, 200, JSON.stringify(assignMgr.data));
    assert.equal(assignMgr.data.role, "COMMUNITY_MANAGER");

    // COMMUNITY_MANAGER CANNOT assign another COMMUNITY_MANAGER or touch MAIN_ADMIN
    assert.equal(
      (await apiJson(baseUrl, `/api/social-spaces/CLUB/club_pop/members/${modUser.userId}/role`, {
        method: "PATCH",
        token: managerUser.token,
        body: { role: "COMMUNITY_MANAGER" },
      })).status,
      403
    );
    assert.equal(
      (await apiJson(baseUrl, `/api/social-spaces/CLUB/club_pop/members/${encodeURIComponent("admin:admin")}/role`, {
        method: "PATCH",
        token: managerUser.token,
        body: { role: "MEMBER" },
      })).status,
      403
    );
    assert.equal(
      (await apiJson(baseUrl, `/api/social-spaces/CLUB/club_pop/members/${encodeURIComponent("admin:admin")}`, {
        method: "DELETE",
        token: managerUser.token,
      })).status,
      403
    );
    assert.equal(
      (await apiJson(baseUrl, `/api/social-spaces/CLUB/club_pop/members/${encodeURIComponent("admin:admin")}/block`, {
        method: "POST",
        token: managerUser.token,
        body: { blocked: true },
      })).status,
      403
    );

    // COMMUNITY_MANAGER assigns modUser as CHAT_MODERATOR
    const assignMod = await apiJson(baseUrl, `/api/social-spaces/CLUB/club_pop/members/${modUser.userId}/role`, {
      method: "PATCH",
      token: managerUser.token,
      body: { role: "CHAT_MODERATOR" },
    });
    assert.equal(assignMod.status, 200, JSON.stringify(assignMod.data));
    assert.equal(assignMod.data.role, "CHAT_MODERATOR");

    // CHAT_MODERATOR cannot assign roles or demote anyone
    assert.equal(
      (await apiJson(baseUrl, `/api/social-spaces/CLUB/club_pop/members/${memberUser.userId}/role`, {
        method: "PATCH",
        token: modUser.token,
        body: { role: "CHAT_MODERATOR" },
      })).status,
      403
    );

    // 4. Manager-only chat isolation (HTTP + WS + media + malformed room)
    const mgmtRoomId = "room_space_mgmt_club_club_pop";
    // Unauthenticated -> 401
    assert.equal((await apiJson(baseUrl, `/api/portal/chat/messages?roomId=${mgmtRoomId}`)).status, 401);
    assert.equal(
      (await apiJson(baseUrl, "/api/portal/chat/messages", {
        method: "POST",
        body: { roomId: mgmtRoomId, text: "anon" },
      })).status,
      401
    );

    // Member, outsider, pending, unscoped Org Manager -> 403
    for (const [label, tok] of [
      ["member", memberUser.token],
      ["outsider", outsiderUser.token],
      ["pending", pendingUser.token],
      ["unscopedOrgMgr", unscopedOrgMgrToken],
    ]) {
      assert.equal(
        (await apiJson(baseUrl, `/api/portal/chat/messages?roomId=${mgmtRoomId}`, { token: tok })).status,
        403,
        `${label} should not read manager room`
      );
      assert.equal(
        (await apiJson(baseUrl, "/api/portal/chat/messages", {
          method: "POST",
          token: tok,
          body: { roomId: mgmtRoomId, text: "intrude" },
        })).status,
        403,
        `${label} should not post in manager room`
      );
    }

    // Malformed manager room -> 403 even for member & manager
    assert.equal(
      (await apiJson(baseUrl, "/api/portal/chat/messages?roomId=room_space_mgmt_invalid", { token: managerUser.token })).status,
      403
    );
    assert.equal(
      (await apiJson(baseUrl, "/api/portal/chat/messages?roomId=room_space_mgmt_invalid", { token: ownerToken })).status,
      403
    );

    // User-assigned COMMUNITY_MANAGER WITHOUT chat rules accepted can still read & post in manager room!
    const mgrPost = await apiJson(baseUrl, "/api/portal/chat/messages", {
      method: "POST",
      token: managerUser.token,
      body: { roomId: mgmtRoomId, text: "هماهنگی محرمانه مدیران کلوب پاپ" },
    });
    assert.equal(mgrPost.status, 201, JSON.stringify(mgrPost.data));
    const mgrMsgId = mgrPost.data.id || mgrPost.data.message?.id;
    assert.ok(mgrMsgId);

    // CHAT_MODERATOR and MAIN_ADMIN can read & post in manager room
    assert.equal((await apiJson(baseUrl, `/api/portal/chat/messages?roomId=${mgmtRoomId}`, { token: modUser.token })).status, 200);
    assert.equal(
      (await apiJson(baseUrl, "/api/portal/chat/messages", {
        method: "POST",
        token: modUser.token,
        body: { roomId: mgmtRoomId, text: "تایید مدیر گفتگو" },
      })).status,
      201
    );
    assert.equal((await apiJson(baseUrl, `/api/portal/chat/messages?roomId=${mgmtRoomId}`, { token: ownerToken })).status, 200);

    // Unauthorized DELETE of manager-room message -> 403
    assert.equal(
      (await apiJson(baseUrl, `/api/portal/chat/messages/${mgrMsgId}`, {
        method: "DELETE",
        token: memberUser.token,
      })).status,
      403
    );

    // WS isolation for manager room
    await assert.rejects(
      () => connectWs({ port, pathWithQuery: `/ws/chat?token=${encodeURIComponent(memberUser.token)}&roomId=${mgmtRoomId}` }),
      /403/
    );
    const wsMgr = await connectWs({
      port,
      pathWithQuery: `/ws/chat?token=${encodeURIComponent(managerUser.token)}&roomId=${mgmtRoomId}`,
    });
    openSockets.push(wsMgr);

    // Upload private attachment in manager room + verify member cannot access it and media tab hides it
    const mgmtUpload = await apiJson(baseUrl, "/api/portal/media/upload", {
      method: "POST",
      token: managerUser.token,
      body: { roomId: mgmtRoomId, fileName: "secret_plan.png", mimeType: "image/png", base64Data: pngBase64 },
    });
    assert.equal(mgmtUpload.status, 201, JSON.stringify(mgmtUpload.data));
    const mgmtMediaId = mgmtUpload.data.id;
    assert.equal(
      (await fetch(`${baseUrl}/api/portal/media/${mgmtMediaId}`, {
        headers: { Authorization: `Bearer ${memberUser.token}` },
      })).status,
      403
    );
    await apiJson(baseUrl, "/api/portal/chat/messages", {
      method: "POST",
      token: managerUser.token,
      body: {
        roomId: mgmtRoomId,
        messageType: "IMAGE",
        text: "فایل محرمانه",
        attachmentUrl: `/api/portal/media/${mgmtMediaId}`,
        attachmentName: "secret_plan.png",
        attachmentMime: "image/png",
      },
    });

    // 5. Announcements & spoofing prevention (including managerUser without accepted chat rules)
    assert.equal(
      (await apiJson(baseUrl, "/api/social-spaces/CLUB/club_pop/announcements", {
        method: "POST",
        token: memberUser.token,
        body: { title: "جعلی", body: "متن جعلی" },
      })).status,
      403
    );
    assert.equal(
      (await apiJson(baseUrl, "/api/social-spaces/CLUB/club_pop/announcements", {
        method: "POST",
        token: modUser.token,
        body: { title: "جعلی مدیر گفتگو", body: "متن جعلی" },
      })).status,
      403
    );

    // Spoofing ANNOUNCEMENT via direct chat post -> 403 for MEMBER and CHAT_MODERATOR
    assert.equal(
      (await apiJson(baseUrl, "/api/portal/chat/messages", {
        method: "POST",
        token: memberUser.token,
        body: { roomId: "room_club_pop", messageType: "ANNOUNCEMENT", text: "اطلاعیه جعلی" },
      })).status,
      403
    );
    assert.equal(
      (await apiJson(baseUrl, "/api/portal/chat/messages", {
        method: "POST",
        token: modUser.token,
        body: { roomId: "room_club_pop", messageType: "ANNOUNCEMENT", text: "اطلاعیه جعلی ناظر" },
      })).status,
      403
    );

    const createAnn = await apiJson(baseUrl, "/api/social-spaces/CLUB/club_pop/announcements", {
      method: "POST",
      token: managerUser.token,
      body: {
        title: "فراخوان تمرین گروهی پاپ",
        body: "جلسه روز پنج‌شنبه ساعت ۱۷ برگزار می‌شود.",
        isPinned: true,
        alsoPostToChat: true,
      },
    });
    assert.equal(createAnn.status, 201, JSON.stringify(createAnn.data));
    const annId = createAnn.data.announcement.id;
    const annMsgId = createAnn.data.announcement.linkedMessageId;
    assert.ok(annMsgId, "Announcement posted to public chat even without chatRulesAccepted");

    // Update announcement
    const updateAnn = await apiJson(baseUrl, `/api/social-spaces/CLUB/club_pop/announcements/${annId}`, {
      method: "PATCH",
      token: ownerToken,
      body: { title: "فراخوان تمرین گروهی پاپ (ویرایش‌شده)", isPinned: false },
    });
    assert.equal(updateAnn.status, 200);
    assert.equal(updateAnn.data.announcement.isPinned, false);

    // Direct messageType=ANNOUNCEMENT filter & conversation search
    const annFilter = await apiJson(baseUrl, "/api/portal/chat/messages?roomId=room_club_pop&messageType=ANNOUNCEMENT", {
      token: memberUser.token,
    });
    assert.equal(annFilter.status, 200);
    assert.ok((annFilter.data.messages || []).some((m) => m.id === annMsgId));
    assert.ok(!(annFilter.data.messages || []).some((m) => m.id === "msg_legacy_pop_1"));

    const searchRes = await apiJson(
      baseUrl,
      `/api/portal/chat/messages?roomId=room_club_pop&query=${encodeURIComponent("پنج‌شنبه")}`,
      { token: memberUser.token }
    );
    assert.equal(searchRes.status, 200);
    assert.ok((searchRes.data.messages || []).some((m) => m.id === annMsgId));

    // Delete announcement record (owner/manager)
    const delAnn = await apiJson(baseUrl, `/api/social-spaces/CLUB/club_pop/announcements/${annId}`, {
      method: "DELETE",
      token: managerUser.token,
    });
    assert.equal(delAnn.status, 200);

    // 6. Message moderation & pinning + rank guard + pin cleanup on delete
    const memPost = await apiJson(baseUrl, "/api/portal/chat/messages", {
      method: "POST",
      token: memberUser.token,
      body: { roomId: "room_club_pop", text: "سلام به همه اعضای کلوب پاپ" },
    });
    assert.equal(memPost.status, 201, JSON.stringify(memPost.data));
    const memMsgId = memPost.data.id || memPost.data.message?.id;

    const ownerPublicPost = await apiJson(baseUrl, "/api/portal/chat/messages", {
      method: "POST",
      token: ownerToken,
      body: { roomId: "room_club_pop", text: "پیام رسمی مدیر اصلی" },
    });
    assert.equal(ownerPublicPost.status, 201);
    const ownerPublicMsgId = ownerPublicPost.data.id || ownerPublicPost.data.message?.id;

    const mgrPublicPost = await apiJson(baseUrl, "/api/portal/chat/messages", {
      method: "POST",
      token: managerUser.token,
      body: { roomId: "room_club_pop", text: "پیام مدیر مجموعه" },
    });
    // Note: if managerUser hasn't accepted chat rules, regular public TEXT may require rules (403) or succeed via staff flag
    const mgrPublicMsgId = mgrPublicPost.status === 201 ? (mgrPublicPost.data.id || mgrPublicPost.data.message?.id) : null;

    // Member cannot pin
    assert.equal(
      (await apiJson(baseUrl, `/api/portal/chat/messages/${memMsgId}/pin`, {
        method: "POST",
        token: memberUser.token,
        body: { roomId: "room_club_pop" },
      })).status,
      403
    );

    // CHAT_MODERATOR pins member message
    const pinRes = await apiJson(baseUrl, `/api/portal/chat/messages/${memMsgId}/pin`, {
      method: "POST",
      token: modUser.token,
      body: { roomId: "room_club_pop" },
    });
    assert.equal(pinRes.status, 200, JSON.stringify(pinRes.data));
    assert.equal(pinRes.data.pinned, true);
    assert.ok(pinRes.data.pinnedMessageIds.includes(memMsgId));

    // CHAT_MODERATOR CANNOT delete MAIN_ADMIN (admin:) message, ANNOUNCEMENT, or COMMUNITY_MANAGER message
    assert.equal(
      (await apiJson(baseUrl, `/api/portal/chat/messages/${ownerPublicMsgId}`, {
        method: "DELETE",
        token: modUser.token,
      })).status,
      403
    );
    assert.equal(
      (await apiJson(baseUrl, `/api/portal/chat/messages/${annMsgId}`, {
        method: "DELETE",
        token: modUser.token,
      })).status,
      403
    );
    if (mgrPublicMsgId) {
      assert.equal(
        (await apiJson(baseUrl, `/api/portal/chat/messages/${mgrPublicMsgId}`, {
          method: "DELETE",
          token: modUser.token,
        })).status,
        403
      );
    }

    // CHAT_MODERATOR deletes member's pinned message -> cleared from pinnedPublicMessageIds
    const delMemMsg = await apiJson(baseUrl, `/api/portal/chat/messages/${memMsgId}`, {
      method: "DELETE",
      token: modUser.token,
    });
    assert.equal(delMemMsg.status, 200, JSON.stringify(delMemMsg.data));
    const ovAfterDel = await apiJson(baseUrl, "/api/social-spaces/CLUB/club_pop/overview", { token: ownerToken });
    assert.ok(!ovAfterDel.data.pinnedPublicMessageIds.includes(memMsgId));
    // Re-pinning deleted message -> 404
    assert.equal(
      (await apiJson(baseUrl, `/api/portal/chat/messages/${memMsgId}/pin`, {
        method: "POST",
        token: modUser.token,
        body: { roomId: "room_club_pop" },
      })).status,
      404
    );

    // 7. Block member -> blocks /join, direct requestSectionMembership, chat read/post, media download, promotion, approval; unblock restores
    const pubUpload = await apiJson(baseUrl, "/api/portal/media/upload", {
      method: "POST",
      token: memberUser.token,
      body: { roomId: "room_club_pop", fileName: "public_photo.png", mimeType: "image/png", base64Data: pngBase64 },
    });
    assert.equal(pubUpload.status, 201, JSON.stringify(pubUpload.data));
    const pubMediaId = pubUpload.data.id;
    await apiJson(baseUrl, "/api/portal/chat/messages", {
      method: "POST",
      token: memberUser.token,
      body: {
        roomId: "room_club_pop",
        messageType: "IMAGE",
        text: "عکس تمرین",
        attachmentUrl: `/api/portal/media/${pubMediaId}`,
        attachmentName: "public_photo.png",
        attachmentMime: "image/png",
      },
    });
    const signedPubRes = await apiJson(baseUrl, `/api/portal/media/${pubMediaId}/download-url`, {
      method: "POST",
      token: memberUser.token,
    });
    assert.equal(signedPubRes.status, 200, JSON.stringify(signedPubRes.data));
    const signedPubUrl = signedPubRes.data.signedUrl || signedPubRes.data.downloadUrl;
    assert.equal((await fetch(`${baseUrl}${signedPubUrl}`)).status, 200);

    // Block memberUser
    const blockRes = await apiJson(baseUrl, `/api/social-spaces/CLUB/club_pop/members/${memberUser.userId}/block`, {
      method: "POST",
      token: managerUser.token,
      body: { blocked: true, reason: "نقض قوانین گفتگو" },
    });
    assert.equal(blockRes.status, 200);
    assert.equal(blockRes.data.blocked, true);

    assert.equal(
      (await apiJson(baseUrl, "/api/social-spaces/CLUB/club_pop/join", { method: "POST", token: memberUser.token })).status,
      403
    );
    const directBypass = await authService.requestSectionMembership({
      token: memberUser.token,
      sectionType: "CLUB",
      sectionId: "club_pop",
      sectionTitle: "کلوب پاپ",
      requestNote: "دور زدن",
    });
    assert.equal(directBypass.status, 403);
    assert.equal(
      (await apiJson(baseUrl, "/api/portal/chat/messages?roomId=room_club_pop", { token: memberUser.token })).status,
      403
    );
    assert.equal(
      (await apiJson(baseUrl, "/api/portal/chat/messages", {
        method: "POST",
        token: memberUser.token,
        body: { roomId: "room_club_pop", text: "نباید ارسال شود" },
      })).status,
      403
    );
    assert.equal(
      (await fetch(`${baseUrl}/api/portal/media/${pubMediaId}`, {
        headers: { Authorization: `Bearer ${memberUser.token}` },
      })).status,
      403
    );
    assert.equal((await fetch(`${baseUrl}${signedPubUrl}`)).status, 403);
    // Cannot promote blocked user
    assert.equal(
      (await apiJson(baseUrl, `/api/social-spaces/CLUB/club_pop/members/${memberUser.userId}/role`, {
        method: "PATCH",
        token: ownerToken,
        body: { role: "CHAT_MODERATOR" },
      })).status,
      409
    );

    // Block pendingUser -> even admin cannot approve pending request while blocked
    assert.equal(
      (await apiJson(baseUrl, `/api/social-spaces/CLUB/club_pop/members/${pendingUser.userId}/block`, {
        method: "POST",
        token: ownerToken,
        body: { blocked: true, reason: "مسدودسازی موقت" },
      })).status,
      200
    );
    assert.equal(
      (await apiJson(baseUrl, `/api/social-spaces/CLUB/club_pop/memberships/${pendingReqId}/review`, {
        method: "POST",
        token: ownerToken,
        body: { action: "APPROVE" },
      })).status,
      409
    );

    // Unblock memberUser -> chat access restored
    assert.equal(
      (await apiJson(baseUrl, `/api/social-spaces/CLUB/club_pop/members/${memberUser.userId}/block`, {
        method: "POST",
        token: managerUser.token,
        body: { blocked: false },
      })).status,
      200
    );
    assert.equal(
      (await apiJson(baseUrl, "/api/portal/chat/messages?roomId=room_club_pop", { token: memberUser.token })).status,
      200
    );

    // 8. Cross-community isolation (managerUser of club_pop has NO access on club_rock / house_violin)
    const rockJoin = await apiJson(baseUrl, "/api/social-spaces/CLUB/club_rock/join", {
      method: "POST",
      token: outsiderUser.token,
      body: { note: "عضویت راک" },
    });
    assert.ok([200, 201].includes(rockJoin.status));
    const rockReqId = rockJoin.data.id || rockJoin.data.membership?.id;

    assert.equal(
      (await apiJson(baseUrl, "/api/social-spaces/CLUB/club_rock/info", {
        method: "PATCH",
        token: managerUser.token,
        body: { name: "تغییر غیرمجاز" },
      })).status,
      403
    );
    assert.equal(
      (await apiJson(baseUrl, "/api/social-spaces/HOUSE/house_violin/info", {
        method: "PATCH",
        token: managerUser.token,
        body: { name: "تغییر غیرمجاز" },
      })).status,
      403
    );
    assert.equal(
      (await apiJson(baseUrl, "/api/portal/chat/messages?roomId=room_space_mgmt_club_club_rock", {
        token: managerUser.token,
      })).status,
      403
    );
    assert.equal(
      (await apiJson(baseUrl, `/api/social-spaces/CLUB/club_rock/memberships/${rockReqId}/review`, {
        method: "POST",
        token: managerUser.token,
        body: { action: "APPROVE" },
      })).status,
      403
    );
    // Even passing club_rock's membershipId under club_pop URL must be rejected!
    assert.equal(
      (await apiJson(baseUrl, `/api/social-spaces/CLUB/club_pop/memberships/${rockReqId}/review`, {
        method: "POST",
        token: managerUser.token,
        body: { action: "APPROVE" },
      })).status,
      403
    );

    // 9. Exclusive content + PII masking + media tab isolation
    const excPrivate = await apiJson(baseUrl, "/api/social-spaces/CLUB/club_pop/content", {
      method: "POST",
      token: ownerToken,
      body: { title: "نت آموزشی ویژه اعضا", body: "محتوای اختصاصی", contentType: "POST", membersOnly: true },
    });
    assert.equal(excPrivate.status, 201);
    const excPublic = await apiJson(baseUrl, "/api/social-spaces/CLUB/club_pop/content", {
      method: "POST",
      token: ownerToken,
      body: { title: "معرفی عمومی کلوب", body: "برای همه", contentType: "POST", membersOnly: false },
    });
    assert.equal(excPublic.status, 201);
    assert.equal(
      (await apiJson(baseUrl, "/api/social-spaces/CLUB/club_pop/content", {
        method: "POST",
        token: modUser.token,
        body: { title: "غیرمجاز", body: "x" },
      })).status,
      403
    );

    const guestContent = await apiJson(baseUrl, "/api/social-spaces/CLUB/club_pop/content");
    assert.equal(guestContent.status, 200);
    assert.equal(guestContent.data.items.length, 1);
    assert.equal(guestContent.data.lockedCount, 1);
    const memberContent = await apiJson(baseUrl, "/api/social-spaces/CLUB/club_pop/content", { token: memberUser.token });
    assert.equal(memberContent.status, 200);
    assert.equal(memberContent.data.items.length, 2);

    // Re-create one public announcement by owner so PII check covers admin author masking
    await apiJson(baseUrl, "/api/social-spaces/CLUB/club_pop/announcements", {
      method: "POST",
      token: ownerToken,
      body: { title: "اطلاعیه عمومی", body: "متن عمومی", alsoPostToChat: false },
    });

    const sensitiveStrings = [
      "09189282867",
      managerUser.phone,
      managerUser.nationalId,
      memberUser.phone,
      memberUser.nationalId,
      modUser.phone,
      modUser.nationalId,
      "admin:",
    ];
    for (const [label, tok] of [
      ["guest", ""],
      ["member", memberUser.token],
    ]) {
      const ov = await apiJson(baseUrl, "/api/social-spaces/CLUB/club_pop/overview", { token: tok });
      const mems = await apiJson(baseUrl, "/api/social-spaces/CLUB/club_pop/members", { token: tok });
      const anns = await apiJson(baseUrl, "/api/social-spaces/CLUB/club_pop/announcements", { token: tok });
      const cnt = await apiJson(baseUrl, "/api/social-spaces/CLUB/club_pop/content", { token: tok });
      assert.deepEqual(mems.data.pendingRequests, [], `${label} must not see pendingRequests`);
      assert.deepEqual(mems.data.blockedMembers, [], `${label} must not see blockedMembers`);
      const blob = JSON.stringify({ ov: ov.data, mems: mems.data, anns: anns.data, cnt: cnt.data });
      for (const secret of sensitiveStrings) {
        assert.ok(!blob.includes(secret), `${label} response leaked sensitive value: ${secret}`);
      }
    }

    // Media tab: hides CHAT attachments from non-members, NEVER includes manager-room attachments
    const guestMedia = await apiJson(baseUrl, "/api/social-spaces/CLUB/club_pop/media");
    assert.equal(guestMedia.status, 200);
    const guestMediaBlob = JSON.stringify(guestMedia.data);
    assert.ok(!guestMediaBlob.includes("public_photo.png"), "Non-member must not see chat attachments");
    assert.ok(!guestMediaBlob.includes("secret_plan.png"), "Manager-room attachment must never leak");

    const ownerMedia = await apiJson(baseUrl, "/api/social-spaces/CLUB/club_pop/media", { token: ownerToken });
    assert.equal(ownerMedia.status, 200);
    const ownerMediaBlob = JSON.stringify(ownerMedia.data);
    assert.ok(ownerMediaBlob.includes("public_photo.png"), "Member/owner should see public chat media");
    assert.ok(!ownerMediaBlob.includes("secret_plan.png"), "Manager-room attachment must never appear in shared media tab");

    // 10. Input validation: unsafe URLs & prototype pollution rejected with 400
    for (const badUrl of ["javascript:alert(1)", "data:text/html,<script>", "file:///etc/passwd", "//evil.com/x.png"]) {
      assert.equal(
        (await apiJson(baseUrl, "/api/social-spaces/CLUB/club_pop/info", {
          method: "PATCH",
          token: ownerToken,
          body: { logoUrl: badUrl },
        })).status,
        400,
        `Expected 400 for info logoUrl=${badUrl}`
      );
      assert.equal(
        (await apiJson(baseUrl, "/api/social-spaces/CLUB/club_pop/announcements", {
          method: "POST",
          token: ownerToken,
          body: { title: "تست", body: "متن", attachmentUrl: badUrl, alsoPostToChat: false },
        })).status,
        400,
        `Expected 400 for announcement attachmentUrl=${badUrl}`
      );
      assert.equal(
        (await apiJson(baseUrl, "/api/social-spaces/CLUB/club_pop/content", {
          method: "POST",
          token: ownerToken,
          body: { title: "تست", body: "متن", mediaUrl: badUrl },
        })).status,
        400,
        `Expected 400 for content mediaUrl=${badUrl}`
      );
    }
    assert.equal((await apiJson(baseUrl, "/api/social-spaces/CLUB/__proto__/overview")).status, 400);
    assert.equal((await apiJson(baseUrl, "/api/social-spaces/CLUB/constructor/overview")).status, 400);
    assert.equal((await apiJson(baseUrl, "/api/social-spaces/CLUB/prototype/overview")).status, 400);

    // 11. Cross-club program filter in /events
    const popEvents = await apiJson(baseUrl, "/api/social-spaces/CLUB/club_pop/events");
    assert.equal(popEvents.status, 200);
    const popProgIds = (popEvents.data.programs || []).map((p) => p.id);
    assert.ok(popProgIds.includes("prog_pop"));
    assert.ok(popProgIds.includes("prog_all_clubs"));
    assert.ok(!popProgIds.includes("prog_rock"), "club_rock program must not leak into club_pop");

    const houseEvents = await apiJson(baseUrl, "/api/social-spaces/HOUSE/house_violin/events");
    assert.equal(houseEvents.status, 200);
    const houseProgIds = (houseEvents.data.programs || []).map((p) => p.id);
    assert.ok(!houseProgIds.includes("prog_all_clubs"), "Unscoped club program must not leak into HOUSE");
    assert.ok(!houseProgIds.includes("prog_pop"));
  } finally {
    for (const ws of openSockets) {
      try {
        ws.close();
      } catch {}
    }
    if (typeof server.closeAllConnections === "function") server.closeAllConnections();
    server.close();
    fs.rmSync(fx.tmpDir, { recursive: true, force: true });
  }
});
