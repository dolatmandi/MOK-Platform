import test from "node:test";
import assert from "node:assert/strict";
import crypto from "node:crypto";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import { BtmoAuthService } from "../src/authCore.mjs";
import { createPortalMediaStore, parseByteRangeHeader } from "../src/mediaStore.mjs";
import { createBtmoHttpServer } from "../src/server.mjs";

function sha256Hex(buf) {
  return crypto.createHash("sha256").update(buf).digest("hex");
}

function makeFakePng(seedText = "png-payload") {
  const sig = Buffer.from([0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a]);
  const ihdr = Buffer.from("0000000d49484452", "hex");
  return Buffer.concat([sig, ihdr, Buffer.from(seedText, "utf8")]);
}

function makeFakeMp4Video(sizeBytes = 640 * 1024) {
  const header = Buffer.from([
    0x00, 0x00, 0x00, 0x18,
    0x66, 0x74, 0x79, 0x70, // ftyp
    0x6d, 0x70, 0x34, 0x32, // mp42
    0x00, 0x00, 0x00, 0x00,
    0x6d, 0x70, 0x34, 0x32,
    0x69, 0x73, 0x6f, 0x6d,
  ]);
  const body = crypto.randomBytes(Math.max(1024, sizeBytes - header.length));
  return Buffer.concat([header, body]);
}

function makeFakeM4aAudio() {
  const header = Buffer.from([
    0x00, 0x00, 0x00, 0x14,
    0x66, 0x74, 0x79, 0x70, // ftyp
    0x4d, 0x34, 0x41, 0x20, // M4A
    0x00, 0x00, 0x00, 0x00,
    0x4d, 0x34, 0x41, 0x20,
  ]);
  return Buffer.concat([header, crypto.randomBytes(2048)]);
}

function makeFakePdf() {
  return Buffer.from("%PDF-1.7\n1 0 obj\n<< /Type /Catalog >>\nendobj\n%%EOF\n", "utf8");
}

function makeFakeZipOfficeDoc(innerName = "xl/workbook.xml") {
  // Valid ZIP PK\x03\x04 local file header + content
  const header = Buffer.from([0x50, 0x4b, 0x03, 0x04, 0x14, 0x00, 0x00, 0x00]);
  return Buffer.concat([header, Buffer.from(innerName, "utf8"), crypto.randomBytes(256)]);
}

function makeFakeLegacyXls() {
  const ole2 = Buffer.from([0xd0, 0xcf, 0x11, 0xe0, 0xa1, 0xb1, 0x1a, 0xe1]);
  return Buffer.concat([ole2, crypto.randomBytes(256)]);
}

async function startHttpServer({ storePath, mediaDir, nowFn }) {
  const service = new BtmoAuthService({
    storePath,
    tokenSecret: "mok-media-test-token-secret-at-least-32-chars",
    nowFn,
  });
  const mediaStore = createPortalMediaStore(mediaDir);
  const server = createBtmoHttpServer(service, "local-json", mediaStore);
  await new Promise((resolve) => server.listen(0, "127.0.0.1", resolve));
  const addr = server.address();
  return {
    service,
    mediaStore,
    server,
    baseUrl: `http://127.0.0.1:${addr.port}`,
    close: () => new Promise((resolve) => server.close(resolve)),
  };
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

test("Permanent server-side media persistence across restarts, formats, chunked uploads, RBAC revocation, forwarding retention & coordinated backups", async () => {
  const tmpDir = fs.mkdtempSync(path.join(os.tmpdir(), "mok-media-persist-"));
  const storePath = path.join(tmpDir, "admin-auth-store.json");
  const mediaDir = path.join(tmpDir, "media");
  const backupDir = path.join(tmpDir, "backups");
  process.env.MOK_BACKUP_DIR = backupDir;
  let now = 1_725_000_000_000;

  let srv = await startHttpServer({ storePath, mediaDir, nowFn: () => now });
  try {
    // 1. Bootstrap Owner & create Content Manager Admin
    srv.service.bootstrapOwnerIfNeeded({ username: "mok_owner", initialPassword: "OwnerInitPass99!" });
    const ownerInitLogin = await apiJson(srv.baseUrl, "/api/admin/login", {
      method: "POST",
      body: { username: "mok_owner", password: "OwnerInitPass99!" },
    });
    assert.equal(ownerInitLogin.status, 200);
    const ownerRotated = await apiJson(srv.baseUrl, "/api/admin/change-password", {
      method: "POST",
      token: ownerInitLogin.data.token,
      body: { newPassword: "OwnerStrongPass99!", confirmPassword: "OwnerStrongPass99!" },
    });
    assert.equal(ownerRotated.status, 200);
    const ownerToken = ownerRotated.data.token;

    const adminCreate = await apiJson(srv.baseUrl, "/api/admin/admins", {
      method: "POST",
      token: ownerToken,
      body: {
        username: "media_mgr_1",
        password: "AdminInitPass99!",
        role: "Admin",
        permissions: ["MEDIA", "CHAT", "PAGES"],
        displayTitle: "مدیر رسانه",
      },
    });
    assert.equal(adminCreate.status, 201);
    const mgrLogin1 = await apiJson(srv.baseUrl, "/api/admin/login", {
      method: "POST",
      body: { username: "media_mgr_1", password: "AdminInitPass99!" },
    });
    const mgrRotated = await apiJson(srv.baseUrl, "/api/admin/change-password", {
      method: "POST",
      token: mgrLogin1.data.token,
      body: { newPassword: "AdminStrongPass99!", confirmPassword: "AdminStrongPass99!" },
    });
    assert.equal(mgrRotated.status, 200);
    let mgrToken = mgrRotated.data.token;

    // 2. Register 3 distinct users (Alice, Bob, Charlie) with verified phones
    const registerVerifiedUser = async ({ firstName, lastName, phone, publicUsername }) => {
      const reg = await apiJson(srv.baseUrl, "/api/auth/register", {
        method: "POST",
        body: {
          firstName,
          lastName,
          phone,
          publicUsername,
          password: "UserPass123!",
          confirmPassword: "UserPass123!",
        },
      });
      assert.equal(reg.status, 201, `register failed for ${phone}: ${JSON.stringify(reg.data)}`);
      // Mark phoneVerified + accept rules for messaging
      const userObj = srv.service.state.users[phone];
      assert.ok(userObj, `user record should exist for ${phone}`);
      userObj.phoneVerified = true;
      srv.service._persist();
      await apiJson(srv.baseUrl, "/api/portal/chat/accept-rules", {
        method: "POST",
        token: reg.data.token,
      });
      return { token: reg.data.token, user: reg.data };
    };

    const alice = await registerVerifiedUser({
      firstName: "آلیس",
      lastName: "رضایی",
      phone: "09121110001",
      publicUsername: "alice_tar",
    });
    const bob = await registerVerifiedUser({
      firstName: "بابک",
      lastName: "کلهر",
      phone: "09121110002",
      publicUsername: "babak_setar",
    });
    const charlie = await registerVerifiedUser({
      firstName: "سعید",
      lastName: "مرادی",
      phone: "09121110003",
      publicUsername: "saeed_ney",
    });

    // 3. Create two private rooms:
    //    Room 1: Private DM between Alice & Bob (Charlie excluded)
    //    Room 2: Private Group with Alice & Bob
    const dmRes = await apiJson(srv.baseUrl, "/api/portal/chat/rooms", {
      method: "POST",
      token: alice.token,
      body: { title: "گفتگوی خصوصی آلیس و بابک", roomType: "DIRECT", targetUsername: "babak_setar" },
    });
    assert.equal(dmRes.status, 201);
    const dmRoomId = dmRes.data.id;

    const grpRes = await apiJson(srv.baseUrl, "/api/portal/chat/rooms", {
      method: "POST",
      token: alice.token,
      body: { title: "گروه تمرین سه‌تار", roomType: "GROUP", memberIds: [bob.user.userId] },
    });
    assert.equal(grpRes.status, 201);
    const groupRoomId = grpRes.data.id;

    // 4. Spoofed executable disguised as PDF must be rejected (400 INVALID_FILE_SIGNATURE)
    const fakeMzExe = Buffer.concat([Buffer.from("MZ\x90\x00"), crypto.randomBytes(64)]);
    const spoofRes = await apiJson(srv.baseUrl, "/api/portal/media/upload", {
      method: "POST",
      token: alice.token,
      body: {
        fileName: "malware.pdf",
        mimeType: "application/pdf",
        folder: `chat/${dmRoomId}`,
        roomId: dmRoomId,
        base64Data: fakeMzExe.toString("base64"),
      },
    });
    assert.equal(spoofRes.status, 400);
    assert.equal(spoofRes.data.error, "INVALID_FILE_SIGNATURE");

    // 5. Ephemeral content:// and data: URLs must be rejected on postChatMessage
    for (const badUrl of [
      "content://media/external/images/media/42",
      "file:///storage/emulated/0/Download/voice.m4a",
      "data:image/png;base64,iVBORw0KGgoAAAANSUhEUg==",
    ]) {
      const ephRes = await apiJson(srv.baseUrl, "/api/portal/chat/messages", {
        method: "POST",
        token: alice.token,
        body: {
          roomId: dmRoomId,
          mediaType: "IMAGE",
          mediaUrl: badUrl,
          text: "تلاش ارسال آدرس موقت",
        },
      });
      assert.equal(ephRes.status, 400);
      assert.equal(ephRes.data.error, "EPHEMERAL_MEDIA_REJECTED");
    }

    // 6. Upload Image (PNG), Voice (M4A), PDF, Word (.docx), Excel (.xlsx & .xls) + Multi-Image batch
    const pngBuf = makeFakePng("image-1-kermanshah");
    const pngBuf2 = makeFakePng("image-2-mok");
    const voiceBuf = makeFakeM4aAudio();
    const pdfBuf = makeFakePdf();
    const docxBuf = makeFakeZipOfficeDoc("word/document.xml");
    const xlsxBuf = makeFakeZipOfficeDoc("xl/workbook.xml");
    const xlsBuf = makeFakeLegacyXls();

    const uploadSingle = async ({ token, fileName, mimeType, buf, roomId, expectedSha256, idempotencyKey }) =>
      apiJson(srv.baseUrl, "/api/portal/media/upload", {
        method: "POST",
        token,
        body: {
          fileName,
          mimeType,
          folder: `chat/${roomId}`,
          roomId,
          base64Data: buf.toString("base64"),
          expectedSha256: expectedSha256 ?? sha256Hex(buf),
          idempotencyKey: idempotencyKey || "",
        },
      });

    // SHA-256 mismatch check -> 422 CHECKSUM_MISMATCH
    const badHashRes = await uploadSingle({
      token: alice.token,
      fileName: "broken.png",
      mimeType: "image/png",
      buf: pngBuf,
      roomId: dmRoomId,
      expectedSha256: "0".repeat(64),
    });
    assert.equal(badHashRes.status, 422);
    assert.equal(badHashRes.data.error, "CHECKSUM_MISMATCH");

    // Idempotency deduplication check
    const idemKey = "idem-png-upload-001";
    const imgUp1 = await uploadSingle({
      token: alice.token,
      fileName: "concert_poster.png",
      mimeType: "image/png",
      buf: pngBuf,
      roomId: dmRoomId,
      idempotencyKey: idemKey,
    });
    assert.equal(imgUp1.status, 201);
    assert.equal(imgUp1.data.sha256, sha256Hex(pngBuf));

    const imgUp1Dup = await uploadSingle({
      token: alice.token,
      fileName: "concert_poster.png",
      mimeType: "image/png",
      buf: pngBuf,
      roomId: dmRoomId,
      idempotencyKey: idemKey,
    });
    assert.equal(imgUp1Dup.status, 200);
    assert.equal(imgUp1Dup.data.id, imgUp1.data.id);
    assert.equal(imgUp1Dup.data.deduplicated, true);

    const imgUp2 = await uploadSingle({
      token: alice.token,
      fileName: "stage_2.png",
      mimeType: "image/png",
      buf: pngBuf2,
      roomId: dmRoomId,
    });
    assert.equal(imgUp2.status, 201);

    const voiceUp = await uploadSingle({
      token: alice.token,
      fileName: "voice_note.m4a",
      mimeType: "audio/mp4",
      buf: voiceBuf,
      roomId: dmRoomId,
    });
    assert.equal(voiceUp.status, 201);

    const pdfUp = await uploadSingle({
      token: alice.token,
      fileName: "برنامه_فصل.pdf",
      mimeType: "application/pdf",
      buf: pdfBuf,
      roomId: dmRoomId,
    });
    assert.equal(pdfUp.status, 201);

    const docxUp = await uploadSingle({
      token: alice.token,
      fileName: "اساسنامه.docx",
      mimeType: "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
      buf: docxBuf,
      roomId: dmRoomId,
    });
    assert.equal(docxUp.status, 201);

    const xlsxUp = await uploadSingle({
      token: alice.token,
      fileName: "بودجه_مالی.xlsx",
      mimeType: "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
      buf: xlsxBuf,
      roomId: dmRoomId,
    });
    assert.equal(xlsxUp.status, 201);

    const xlsUp = await uploadSingle({
      token: mgrToken,
      fileName: "گزارش_قدیمی.xls",
      mimeType: "application/vnd.ms-excel",
      buf: xlsBuf,
      roomId: dmRoomId,
    });
    assert.equal(xlsUp.status, 201);

    // 7. Chunked/resumable binary upload for Video (MP4, 640 KB in 3 chunks + status inspection)
    const videoBuf = makeFakeMp4Video(640 * 1024);
    const videoSha = sha256Hex(videoBuf);
    const chunkInit = await apiJson(srv.baseUrl, "/api/portal/media/uploads/init", {
      method: "POST",
      token: alice.token,
      body: {
        fileName: "rehearsal_session.mp4",
        mimeType: "video/mp4",
        totalBytes: videoBuf.length,
        expectedSha256: videoSha,
        folder: `chat/${dmRoomId}`,
        roomId: dmRoomId,
        idempotencyKey: "chunk-video-001",
      },
    });
    assert.equal(chunkInit.status, 201);
    const uploadId = chunkInit.data.uploadId;
    assert.ok(uploadId);

    const chunkSize = 256 * 1024;
    let offset = 0;
    while (offset < videoBuf.length) {
      const end = Math.min(offset + chunkSize, videoBuf.length);
      const slice = videoBuf.subarray(offset, end);
      const putRes = await fetch(`${srv.baseUrl}/api/portal/media/uploads/${uploadId}/chunk`, {
        method: "PUT",
        headers: {
          Authorization: `Bearer ${alice.token}`,
          "Content-Type": "application/octet-stream",
          "X-Chunk-Offset": String(offset),
        },
        body: slice,
      });
      assert.equal(putRes.status, 200);
      offset = end;
      if (offset < videoBuf.length) {
        // Verify resumable /status reports exact receivedBytes
        const stRes = await apiJson(srv.baseUrl, `/api/portal/media/uploads/${uploadId}/status`, {
          token: alice.token,
        });
        assert.equal(stRes.status, 200);
        assert.equal(stRes.data.receivedBytes, offset);
      }
    }

    const chunkDone = await apiJson(srv.baseUrl, `/api/portal/media/uploads/${uploadId}/complete`, {
      method: "POST",
      token: alice.token,
      body: {
        expectedSha256: videoSha,
        roomId: dmRoomId,
        idempotencyKey: "chunk-video-001",
      },
    });
    assert.equal(chunkDone.status, 201);
    assert.equal(chunkDone.data.sha256, videoSha);
    assert.equal(chunkDone.data.sizeBytes, videoBuf.length);

    // 8. Post multi-image album, voice, video, PDF, Word, Excel messages in DM room
    const albumMsgRes = await apiJson(srv.baseUrl, "/api/portal/chat/messages", {
      method: "POST",
      token: alice.token,
      body: {
        roomId: dmRoomId,
        mediaType: "IMAGE",
        text: "آلبوم تصاویر و مستندات کنسرت",
        attachments: [
          {
            mediaType: "IMAGE",
            mediaUrl: imgUp1.data.url,
            fileName: "concert_poster.png",
            mimeType: "image/png",
            sizeBytes: pngBuf.length,
          },
          {
            mediaType: "IMAGE",
            mediaUrl: imgUp2.data.url,
            fileName: "stage_2.png",
            mimeType: "image/png",
            sizeBytes: pngBuf2.length,
          },
        ],
      },
    });
    assert.equal(albumMsgRes.status, 201);
    const albumMsgId = albumMsgRes.data.id;

    const voiceMsgRes = await apiJson(srv.baseUrl, "/api/portal/chat/messages", {
      method: "POST",
      token: alice.token,
      body: {
        roomId: dmRoomId,
        mediaType: "AUDIO",
        mediaUrl: voiceUp.data.url,
        attachmentName: "voice_note.m4a",
        attachmentMime: "audio/mp4",
        attachmentSizeBytes: voiceBuf.length,
        durationSec: 12,
      },
    });
    assert.equal(voiceMsgRes.status, 201);

    const videoMsgRes = await apiJson(srv.baseUrl, "/api/portal/chat/messages", {
      method: "POST",
      token: alice.token,
      body: {
        roomId: dmRoomId,
        mediaType: "VIDEO",
        mediaUrl: chunkDone.data.url,
        attachmentName: "rehearsal_session.mp4",
        attachmentMime: "video/mp4",
        attachmentSizeBytes: videoBuf.length,
      },
    });
    assert.equal(videoMsgRes.status, 201);

    for (const docItem of [
      { res: pdfUp, name: "برنامه_فصل.pdf", mime: "application/pdf", buf: pdfBuf },
      { res: docxUp, name: "اساسنامه.docx", mime: "application/vnd.openxmlformats-officedocument.wordprocessingml.document", buf: docxBuf },
      { res: xlsxUp, name: "بودجه_مالی.xlsx", mime: "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", buf: xlsxBuf },
      { res: xlsUp, name: "گزارش_قدیمی.xls", mime: "application/vnd.ms-excel", buf: xlsBuf },
    ]) {
      const mRes = await apiJson(srv.baseUrl, "/api/portal/chat/messages", {
        method: "POST",
        token: alice.token,
        body: {
          roomId: dmRoomId,
          mediaType: "FILE",
          mediaUrl: docItem.res.data.url,
          attachmentName: docItem.name,
          attachmentMime: docItem.mime,
          attachmentSizeBytes: docItem.buf.length,
        },
      });
      assert.equal(mRes.status, 201);
    }

    // 9. Access control + Metadata privacy + Immediate revocation checks
    // Charlie (not in DM) gets 403 on DM media binary & meta
    const charlieGetPdf = await fetch(`${srv.baseUrl}${pdfUp.data.url}`, {
      headers: { Authorization: `Bearer ${charlie.token}` },
    });
    assert.equal(charlieGetPdf.status, 403);

    const unauthGetPdf = await fetch(`${srv.baseUrl}${pdfUp.data.url}`);
    assert.equal(unauthGetPdf.status, 403);

    // Bob (member of DM) CAN read metadata, and internal uploaderUserId & storageKey MUST be hidden
    const bobMetaRes = await apiJson(srv.baseUrl, `/api/portal/media/${pdfUp.data.id}/meta`, {
      token: bob.token,
    });
    assert.equal(bobMetaRes.status, 200);
    assert.equal(bobMetaRes.data.media.sha256, sha256Hex(pdfBuf));
    assert.equal(bobMetaRes.data.media.uploadStatus, "COMPLETED");
    assert.equal(bobMetaRes.data.media.roomId, dmRoomId);
    assert.equal("uploaderUserId" in bobMetaRes.data.media, false, "uploaderUserId must stay hidden from ordinary users");
    assert.equal("storageKey" in bobMetaRes.data.media, false, "storageKey must stay hidden from ordinary users");

    // Admin (media_mgr_1) mints an actor-bound signed URL, downloads successfully, then is revoked -> immediate 403!
    const mgrSignedRes = await apiJson(srv.baseUrl, `/api/portal/media/${pdfUp.data.id}/download-url`, {
      method: "POST",
      token: mgrToken,
    });
    assert.equal(mgrSignedRes.status, 200);
    const mgrDownloadOk = await fetch(`${srv.baseUrl}${mgrSignedRes.data.signedUrl}`);
    assert.equal(mgrDownloadOk.status, 200);

    // Revoke admin immediately as Owner
    const revokeRes = await apiJson(srv.baseUrl, "/api/admin/admins/media_mgr_1", {
      method: "PATCH",
      token: ownerToken,
      body: { isRevoked: true },
    });
    assert.equal(revokeRes.status, 200);

    const mgrDownloadRevoked = await fetch(`${srv.baseUrl}${mgrSignedRes.data.signedUrl}`);
    assert.equal(mgrDownloadRevoked.status, 403, "Revoked admin signed URL must be immediately denied");
    const mgrBearerRevoked = await fetch(`${srv.baseUrl}${pdfUp.data.url}`, {
      headers: { Authorization: `Bearer ${mgrToken}` },
    });
    assert.equal(mgrBearerRevoked.status, 403);

    // Range streaming 206 test on video before restart
    const rangeRes = await fetch(`${srv.baseUrl}${chunkDone.data.url}`, {
      headers: {
        Authorization: `Bearer ${bob.token}`,
        Range: "bytes=0-1023",
      },
    });
    assert.equal(rangeRes.status, 206);
    const partialBytes = Buffer.from(await rangeRes.arrayBuffer());
    assert.equal(partialBytes.length, 1024);
    assert.deepEqual(partialBytes, videoBuf.subarray(0, 1024));

    // 10. Forward album message to groupRoomId, then delete original message in dmRoomId ->
    //     media MUST remain ACTIVE and downloadable because forwarded message still references it!
    const fwdRes = await apiJson(srv.baseUrl, "/api/portal/chat/messages/forward", {
      method: "POST",
      token: bob.token,
      body: { sourceMessageIds: [albumMsgId], targetRoomId: groupRoomId },
    });
    assert.equal(fwdRes.status, 201);

    const delAlbumRes = await apiJson(srv.baseUrl, `/api/portal/chat/messages/${albumMsgId}`, {
      method: "DELETE",
      token: alice.token,
    });
    assert.equal(delAlbumRes.status, 200);

    const imgAfterDeleteOriginal = await fetch(`${srv.baseUrl}${imgUp1.data.url}`, {
      headers: { Authorization: `Bearer ${bob.token}` },
    });
    assert.equal(imgAfterDeleteOriginal.status, 200, "Forwarded media must NOT be deleted when source message is deleted");
    assert.deepEqual(Buffer.from(await imgAfterDeleteOriginal.arrayBuffer()), pngBuf);

    // Deleting unreferenced voice message soft-deletes into .trash/ (404), then Owner restores it!
    const delVoiceRes = await apiJson(srv.baseUrl, `/api/portal/chat/messages/${voiceMsgRes.data.id}`, {
      method: "DELETE",
      token: alice.token,
    });
    assert.equal(delVoiceRes.status, 200);
    const voiceWhileTrashed = await fetch(`${srv.baseUrl}${voiceUp.data.url}`, {
      headers: { Authorization: `Bearer ${bob.token}` },
    });
    assert.equal(voiceWhileTrashed.status, 404);

    const restoreVoiceRes = await apiJson(srv.baseUrl, `/api/admin/media/${voiceUp.data.id}/restore`, {
      method: "POST",
      token: ownerToken,
    });
    assert.equal(restoreVoiceRes.status, 200);
    const voiceRestoredGet = await fetch(`${srv.baseUrl}${voiceUp.data.url}`, {
      headers: { Authorization: `Bearer ${bob.token}` },
    });
    assert.equal(voiceRestoredGet.status, 200);
    assert.deepEqual(Buffer.from(await voiceRestoredGet.arrayBuffer()), voiceBuf);

    // 11. Simulate FULL SERVER RESTART + User Logout & Re-login!
    await srv.close();
    srv = await startHttpServer({ storePath, mediaDir, nowFn: () => now });

    // Bob logs out / obtains fresh login session
    const bobRelogin = await apiJson(srv.baseUrl, "/api/auth/login", {
      method: "POST",
      body: { phone: "09121110002", password: "UserPass123!" },
    });
    assert.equal(bobRelogin.status, 200);
    const bobFreshToken = bobRelogin.data.token;

    // Verify ALL files (Image, Voice, Video, PDF, DOCX, XLSX, XLS) are still downloadable with exact SHA-256!
    const verifyDownloads = [
      { id: imgUp1.data.id, url: imgUp1.data.url, expected: pngBuf, mime: "image/png" },
      { id: voiceUp.data.id, url: voiceUp.data.url, expected: voiceBuf, mime: "audio/mp4" },
      { id: chunkDone.data.id, url: chunkDone.data.url, expected: videoBuf, mime: "video/mp4" },
      { id: pdfUp.data.id, url: pdfUp.data.url, expected: pdfBuf, mime: "application/pdf" },
      { id: docxUp.data.id, url: docxUp.data.url, expected: docxBuf, mime: "application/vnd.openxmlformats-officedocument.wordprocessingml.document" },
      { id: xlsxUp.data.id, url: xlsxUp.data.url, expected: xlsxBuf, mime: "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet" },
      { id: xlsUp.data.id, url: xlsUp.data.url, expected: xlsBuf, mime: "application/vnd.ms-excel" },
    ];
    for (const item of verifyDownloads) {
      const resp = await fetch(`${srv.baseUrl}${item.url}`, {
        headers: { Authorization: `Bearer ${bobFreshToken}` },
      });
      assert.equal(resp.status, 200, `Expected 200 after restart for ${item.id}`);
      const dlBuf = Buffer.from(await resp.arrayBuffer());
      assert.equal(sha256Hex(dlBuf), sha256Hex(item.expected), `SHA-256 mismatch after restart for ${item.id}`);
    }

    // 12. Coordinated DB + Media Backup, Simulated Data Wipe, and Full Checksum-Verified Recovery
    const healthRes = await apiJson(srv.baseUrl, "/api/admin/storage/health", {
      token: ownerToken,
    });
    assert.equal(healthRes.status, 200);
    assert.ok(healthRes.data.database.registeredMediaCount >= 7);
    assert.ok(healthRes.data.mediaStorage.activeFileCount >= 7);

    const backupCreate = await apiJson(srv.baseUrl, "/api/admin/backups", {
      method: "POST",
      token: ownerToken,
      body: { reason: "TEST_PRE_WIPE" },
    });
    assert.equal(backupCreate.status, 201);
    const backupId = backupCreate.data.backup.id;
    assert.ok(backupCreate.data.backup.mediaFileCount >= 7);

    // Wipe media binary on disk & delete DB record in memory to simulate corruption/accidental purge
    fs.rmSync(path.join(mediaDir, xlsxUp.data.id), { force: true });
    delete srv.service.state.mediaFiles[xlsxUp.data.id];

    const brokenXlsx = await fetch(`${srv.baseUrl}${xlsxUp.data.url}`, {
      headers: { Authorization: `Bearer ${bobFreshToken}` },
    });
    assert.equal(brokenXlsx.status, 404);

    // Restore coordinated backup
    const restoreRes = await apiJson(srv.baseUrl, `/api/admin/backups/${backupId}/restore`, {
      method: "POST",
      token: ownerToken,
    });
    assert.equal(restoreRes.status, 200);
    assert.equal(restoreRes.data.restored, true);

    // Confirm Excel file & DB record are 100% restored and downloadable with matching SHA-256!
    const restoredXlsx = await fetch(`${srv.baseUrl}${xlsxUp.data.url}`, {
      headers: { Authorization: `Bearer ${bobFreshToken}` },
    });
    assert.equal(restoredXlsx.status, 200);
    assert.equal(sha256Hex(Buffer.from(await restoredXlsx.arrayBuffer())), sha256Hex(xlsxBuf));
  } finally {
    delete process.env.MOK_BACKUP_DIR;
    await srv.close();
    fs.rmSync(tmpDir, { recursive: true, force: true });
  }
});

test("parseByteRangeHeader handles closed, open-ended, suffix, and invalid RFC 9110 ranges", () => {
  assert.deepEqual(parseByteRangeHeader("bytes=0-1023", 4096), { ok: true, start: 0, end: 1023 });
  assert.deepEqual(parseByteRangeHeader("bytes=500-", 4096), { ok: true, start: 500, end: 4095 });
  assert.deepEqual(parseByteRangeHeader("bytes=4000-99999", 4096), { ok: true, start: 4000, end: 4095 });
  assert.deepEqual(parseByteRangeHeader("bytes=-256", 4096), { ok: true, start: 3840, end: 4095 });
  assert.deepEqual(parseByteRangeHeader("bytes=-99999", 4096), { ok: true, start: 0, end: 4095 });

  assert.equal(parseByteRangeHeader("bytes=4096-5000", 4096).ok, false);
  assert.equal(parseByteRangeHeader("bytes=500-100", 4096).ok, false);
  assert.equal(parseByteRangeHeader("bytes=-0", 4096).ok, false);
  assert.equal(parseByteRangeHeader("bytes=-", 4096).ok, false);
  assert.equal(parseByteRangeHeader("items=0-10", 4096).ok, false);
  assert.equal(parseByteRangeHeader("bytes=0-10", 0).ok, false);
});

