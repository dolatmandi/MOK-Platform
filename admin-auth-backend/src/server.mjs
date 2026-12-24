import fs from "node:fs";
import http from "node:http";
import path from "node:path";
import { BtmoAuthService } from "./authCore.mjs";
import { ATTACHED_VIDEO_ROUTE, resolveAttachedUpdateVideoPath } from "./appUpdateCenterModule.mjs";
import { RELEASE_CHUNK_MAX_BYTES, createReleaseRepository } from "./releaseRepositoryModule.mjs";
import { createPortalMediaStore, parseByteRangeHeader } from "./mediaStore.mjs";
import { AudioRoomSfuCoordinator } from "./audioSfuServer.mjs";
import { ChatSocketCoordinator } from "./chatSocketServer.mjs";
import { PgStoreError, createPgStore, mapPgError, sanitizePgMessage, shouldUsePostgres } from "./pgStore.mjs";
import {
  listCatalogMedia,
  createCatalogMediaItem,
  moderateCatalogMediaItem,
  getMediaAuditHistory,
} from "./mediaCatalogModule.mjs";
import {
  patchCmsElement,
  listCmsElements,
  getCmsAuditHistory,
  getPublicCmsTexts,
  getPublicCmsTextByKey,
  listAdminCmsTexts,
  upsertCmsTexts,
  rollbackCmsText,
} from "./cmsElementModule.mjs";
import { HallLiveWsCoordinator } from "./hallLiveWsServer.mjs";
import {
  evaluateMusicHallSchedules,
  registerOrResolveHallGuest,
  listMusicHalls,
  getMusicHallDetail,
  upsertMusicHall,
  setHallStatus,
  deleteMusicHallSoft,
  upsertHallEvent,
  deleteHallEventSoft,
  upsertHallVideo,
  trackHallMediaMetric,
  toggleHallLike,
  toggleHallFollow,
  setHallFollowNotifications,
  listHallComments,
  postHallComment,
  deleteHallCommentSoft,
  reportHallComment,
  blockUserInHall,
  startHallLive,
  controlHallLive,
  joinHallLive,
  upsertHallSchedule,
  getHallAnalytics,
  transitionHallLifecycle,
  getLiveHallsTheme,
  saveLiveHallsTheme,
  getHallLiveMonitoring,
  listLiveMusicHalls,
} from "./musicHallsModule.mjs";
import {
  getContentEngagementSummary,
  listContentComments,
  listContentLikers,
  postContentComment,
  deleteContentComment,
  reportContentComment,
  toggleContentLike,
  toggleContentReaction,
  saveContentAlbum,
  getContentAlbum,
} from "./socialInteractionsModule.mjs";
import {
  createVideoRoom,
  listVideoRooms,
  getVideoRoomDetail,
  joinVideoRoom,
  leaveVideoRoom,
  updateVideoMediaState,
  requestSpeakInVideoRoom,
  moderateVideoParticipant,
  endVideoRoom,
  VideoRoomWsCoordinator,
} from "./videoRoomModule.mjs";

const PORT = Number(process.env.PORT || 8080);

export function createConfiguredAuthService() {
  if (shouldUsePostgres(process.env)) {
    const databaseUrl = String(process.env.DATABASE_URL || "").trim();
    if (!databaseUrl) {
      throw new PgStoreError(
        "DATABASE_URL_MISSING",
        "حالت PostgreSQL فعال است اما متغیر محیطی DATABASE_URL تنظیم نشده است. بازگشت خودکار به JSON غیرمجاز است.",
        { status: 500 }
      );
    }
    const pgStore = createPgStore({ databaseUrl });
    return {
      mode: "postgresql",
      pgStore,
      service: new BtmoAuthService({
        storePath: null,
        pgStore,
        requirePostgres: true,
        tokenSecret: process.env.ADMIN_TOKEN_SECRET,
      }),
    };
  }
  const defaultStorePath = process.env.ADMIN_STORE_PATH ||
    (process.env.MOK_STORAGE_DIR
      ? path.join(process.env.MOK_STORAGE_DIR, "admin-auth-store.json")
      : "./data/admin-auth-store.json");
  return {
    mode: "local-json",
    pgStore: null,
    service: new BtmoAuthService({
      storePath: defaultStorePath,
      tokenSecret: process.env.ADMIN_TOKEN_SECRET,
    }),
  };
}

const { mode: defaultMode, pgStore: defaultPgStore, service: defaultService } = createConfiguredAuthService();
const defaultMediaDir = process.env.PORTAL_MEDIA_DIR ||
  (process.env.MOK_STORAGE_DIR ? path.join(process.env.MOK_STORAGE_DIR, "media") : "./data/media");
const defaultMediaStore = createPortalMediaStore(defaultMediaDir);
const defaultReleasesDir = process.env.MOK_RELEASES_DIR ||
  (process.env.MOK_STORAGE_DIR ? path.join(process.env.MOK_STORAGE_DIR, "release-repo") : "./data/release-repo");
const defaultReleaseRepo = createReleaseRepository(defaultReleasesDir, {
  nowFn: () => (typeof defaultService?.nowFn === "function" ? defaultService.nowFn() : Date.now()),
});

function readRawBody(req, maxBytes = 12 * 1024 * 1024) {
  return new Promise((resolve, reject) => {
    const chunks = [];
    let total = 0;
    req.on("data", (chunk) => {
      total += chunk.length;
      if (total > maxBytes) {
        reject(new Error("Payload too large"));
        req.destroy();
        return;
      }
      chunks.push(chunk);
    });
    req.on("end", () => resolve(Buffer.concat(chunks)));
    req.on("error", reject);
  });
}

function readJsonBody(req, maxBytes = 512 * 1024) {
  return new Promise((resolve, reject) => {
    let raw = "";
    req.on("data", (chunk) => {
      raw += chunk;
      if (raw.length > maxBytes) {
        reject(new Error("Payload too large"));
        req.destroy();
      }
    });
    req.on("end", () => {
      try {
        resolve(raw ? JSON.parse(raw) : {});
      } catch {
        reject(new Error("Invalid JSON"));
      }
    });
    req.on("error", reject);
  });
}

function writeJsonImmediate(res, status, body, nowMs = Date.now(), extraHeaders = null) {
  if (res.headersSent || res.writableEnded) return;
  res.writeHead(status, {
    "Content-Type": "application/json; charset=utf-8",
    "Cache-Control": "no-store",
    "X-Content-Type-Options": "nosniff",
    "X-Server-Epoch-Ms": String(nowMs),
    ...(extraHeaders || {}),
  });
  res.end(JSON.stringify(body));
}

function sendJson(res, status, body, nowMs = Date.now(), extraHeaders = null) {
  const flushHook = res?.__mokFlushBeforeSend;
  if (typeof flushHook === "function" && status >= 200 && status < 400) {
    flushHook()
      .then(() => {
        writeJsonImmediate(res, status, body, nowMs, extraHeaders);
      })
      .catch((err) => {
        const mapped = mapPgError(err, "persist");
        writeJsonImmediate(
          res,
          mapped.status || 503,
          { error: mapped.code, message: mapped.message, retryable: Boolean(mapped.retryable) },
          nowMs
        );
      });
    return;
  }
  return writeJsonImmediate(res, status, body, nowMs, extraHeaders);
}

function sendJsonWithEtag(req, res, status, body, etag, cacheControl, nowMs = Date.now()) {
  if (status === 200 && etag) {
    const incoming = String(req.headers["if-none-match"] || "").trim();
    if (incoming && (incoming === etag || incoming === `W/${etag}` || incoming.split(",").map((x) => x.trim()).includes(etag))) {
      res.writeHead(304, {
        ETag: etag,
        "Cache-Control": cacheControl,
        "X-Content-Type-Options": "nosniff",
        "X-Server-Epoch-Ms": String(nowMs),
      });
      res.end();
      return;
    }
  }
  return sendJson(res, status, body, nowMs, {
    ...(etag ? { ETag: etag } : {}),
    "Cache-Control": cacheControl,
  });
}

function extractBearer(req) {
  const header = req.headers.authorization || "";
  return header.startsWith("Bearer ") ? header.slice(7).trim() : "";
}

export function createBetmoHttpServer(
  authService = defaultService,
  storageMode = defaultMode,
  mediaStore = defaultMediaStore,
  releaseRepo = defaultReleaseRepo
) {
  const nowMs = () => (typeof authService?.nowFn === "function" ? authService.nowFn() : Date.now());
  const sfuCoordinator = new AudioRoomSfuCoordinator(authService);
  if (typeof authService?.setAudioRoomBroadcaster === "function") {
    authService.setAudioRoomBroadcaster((roomId, event) => sfuCoordinator.broadcastRoomEvent(roomId, event));
  }
  const chatCoordinator = new ChatSocketCoordinator(authService);
  if (typeof authService?.setChatBroadcaster === "function") {
    authService.setChatBroadcaster((event) => chatCoordinator.dispatchEvent(event));
  }
  const hallLiveWs = new HallLiveWsCoordinator(authService);
  const hallLiveBroadcaster = (liveId, event) => hallLiveWs.broadcast(liveId, event);
  const hallDiscoveryBroadcaster = (event) => hallLiveWs.broadcastDiscovery(event);
  const resolveLiveAuth = (token) => {
    const clean = String(token || "").trim();
    if (!clean) return null;
    if (typeof authService?.verifyToken === "function") {
      const verified = authService.verifyToken(clean);
      if (verified?.ok) return verified;
    }
    if (typeof authService?.requireActiveAdmin === "function") {
      const adminAuth = authService.requireActiveAdmin(clean);
      if (adminAuth?.ok) return { ...adminAuth, audience: "admin" };
    }
    return null;
  };
  const videoRoomWs = new VideoRoomWsCoordinator(authService, resolveLiveAuth);
  const videoRoomBroadcaster = (roomId, event) => videoRoomWs.broadcast(roomId, event);
  const server = http.createServer(async (req, res) => {
    const overrideHeader = String(req.headers["x-http-method-override"] || "").trim().toUpperCase();
    if (req.method === "POST" && (overrideHeader === "PATCH" || overrideHeader === "DELETE")) {
      req.method = overrideHeader;
    }
    const url = new URL(req.url || "/", "http://localhost");
    const clientIp =
      req.headers["x-forwarded-for"]?.toString().split(",")[0].trim() ||
      req.socket.remoteAddress ||
      "unknown";

    const activePgStore = authService?.pgStore || null;
    if (
      activePgStore &&
      (req.method === "POST" || req.method === "PUT" || req.method === "PATCH" || req.method === "DELETE")
    ) {
      res.__mokFlushBeforeSend = () => authService.flushPersistence();
    }

    if (req.method === "GET" && url.pathname === "/health") {
      if (activePgStore) {
        try {
          const pgHealth = await activePgStore.ping();
          return sendJson(
            res,
            pgHealth.ok ? 200 : 503,
            {
              ok: pgHealth.ok,
              platform: "BTMO",
              storageMode: "postgresql",
              postgresOk: pgHealth.ok,
              databaseName: pgHealth.databaseName,
              pgLatencyMs: pgHealth.latencyMs,
              pendingPersistCount: authService?._pendingPersistCount || 0,
              serverNowMs: nowMs(),
            },
            nowMs()
          );
        } catch (err) {
          const mapped = mapPgError(err, "health-check");
          return sendJson(
            res,
            503,
            {
              ok: false,
              error: mapped.code,
              message: mapped.message,
              platform: "BTMO",
              storageMode: "postgresql",
              postgresOk: false,
              serverNowMs: nowMs(),
            },
            nowMs()
          );
        }
      }
      return sendJson(res, 200, { ok: true, platform: "BTMO", storageMode, serverNowMs: nowMs() }, nowMs());
    }

    if (req.method === "GET" && url.pathname === "/api/time") {
      const result = typeof authService.getServerTime === "function"
        ? await authService.getServerTime()
        : { ok: true, status: 200, data: { serverNowMs: nowMs(), iso: new Date(nowMs()).toISOString() } };
      return sendJson(res, result.status, result.data, result.data?.serverNowMs ?? nowMs());
    }

    try {
      if (req.method === "GET" && url.pathname === "/api/admin/system/db-status") {
        const auth = authService.requireActiveAdmin(extractBearer(req));
        if (!auth.ok) {
          return sendJson(res, auth.status, { error: auth.code, message: auth.message }, nowMs());
        }
        if (!activePgStore) {
          return sendJson(
            res,
            200,
            {
              storageMode,
              postgresActive: false,
              message: "این نمونه سرور در حالت PostgreSQL اجرا نشده است.",
            },
            nowMs()
          );
        }
        const [pingInfo, tableStatus, schemaInfo, consistency] = await Promise.all([
          activePgStore.ping(),
          activePgStore.listCoreTablesStatus(),
          activePgStore.inspectSchema(),
          typeof activePgStore.getConsistencyStatus === "function"
            ? activePgStore.getConsistencyStatus()
            : Promise.resolve(null),
        ]);
        return sendJson(
          res,
          200,
          {
            storageMode: "postgresql",
            postgresActive: true,
            ping: pingInfo,
            coreTables: tableStatus.tables,
            schema: schemaInfo,
            consistency,
            pendingPersistCount: authService?._pendingPersistCount || 0,
            lastPersistMeta: authService?._lastPersistMeta || null,
          },
          nowMs()
        );
      }

      // --- NORMAL USER & AMBASSADOR ROUTES (MOBILE + PASSWORD, NO GMAIL, NO OTP) ---
      if (req.method === "POST" && url.pathname === "/api/auth/register") {
        const body = await readJsonBody(req);
        const result = await authService.registerUser({
          firstName: body.firstName,
          lastName: body.lastName,
          phone: body.phone,
          password: body.password,
          confirmPassword: body.confirmPassword,
          publicUsername: body.publicUsername,
          role: body.role,
          organizationId: body.organizationId,
          position: body.position,
          ageGroup: body.ageGroup,
          primaryInstrument: body.primaryInstrument,
          goalSummary: body.goalSummary,
          city: body.city,
          specialty: body.specialty,
          bio: body.bio,
          profileMeta: body.profileMeta,
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "POST" && url.pathname === "/api/auth/login") {
        const body = await readJsonBody(req);
        const result = await authService.loginUser({
          phone: body.phone,
          password: body.password,
          clientIp,
        });
        return sendJson(
          res,
          result.status,
          result.ok
            ? result.data
            : { error: result.code, message: result.message, retryAfterSeconds: result.retryAfterSeconds || 0 }
        );
      }

      if (req.method === "POST" && url.pathname === "/api/auth/password-recovery/request") {
        const body = await readJsonBody(req);
        const result = await authService.requestPasswordRecovery({ phone: body.phone });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "GET" && url.pathname === "/api/auth/session") {
        const result = typeof authService.getSession === "function"
          ? await authService.getSession({ token: extractBearer(req) })
          : { ok: false, status: 501, code: "NOT_IMPLEMENTED", message: "این مسیر فعال نیست." };
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message },
          nowMs()
        );
      }

      if ((req.method === "POST" || req.method === "PATCH") && url.pathname === "/api/users/me/role") {
        return sendJson(res, 403, {
          error: "ROLE_ESCALATION_FORBIDDEN",
          message: "کاربران عادی و سفیران مجاز به ارتقای نقش نیستند.",
        });
      }

      if (req.method === "PATCH" && url.pathname === "/api/users/me/profile") {
        const body = await readJsonBody(req);
        const result = await authService.updateOwnProfile({
          token: extractBearer(req),
          ...body,
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "GET" && url.pathname === "/api/portal/profile/me") {
        const result = authService.getOwnProfileIdentity({ token: extractBearer(req) });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "POST" && url.pathname === "/api/portal/profile/sync") {
        const body = await readJsonBody(req);
        const result = authService.syncOwnProfileIdentity({
          token: extractBearer(req),
          firstName: body.firstName || "",
          lastName: body.lastName || "",
          phone: body.phone || "",
          confirmOverwrite: Boolean(body.confirmOverwrite),
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "GET" && url.pathname === "/api/users/me/pin") {
        const result = authService.getOwnPinStatus({ token: extractBearer(req) });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "POST" && url.pathname === "/api/users/me/pin/verify") {
        const body = await readJsonBody(req);
        const result = authService.verifyOwnPin({
          token: extractBearer(req),
          pin: body.pin ?? "",
          clientIp,
        });
        return sendJson(
          res,
          result.status,
          result.ok
            ? result.data
            : {
                error: result.code,
                message: result.message,
                ...(result.attemptsRemaining !== undefined ? { attemptsRemaining: result.attemptsRemaining } : {}),
                ...(result.retryAfterSeconds !== undefined ? { retryAfterSeconds: result.retryAfterSeconds } : {}),
              }
        );
      }

      if ((req.method === "PUT" || req.method === "POST") && url.pathname === "/api/users/me/pin") {
        const body = await readJsonBody(req);
        const result = authService.setOrChangeOwnPin({
          token: extractBearer(req),
          pin: body.pin ?? body.newPin ?? "",
          currentPin: body.currentPin ?? "",
          currentPassword: body.currentPassword ?? "",
          clientIp,
        });
        return sendJson(
          res,
          result.status,
          result.ok
            ? result.data
            : {
                error: result.code,
                message: result.message,
                ...(result.attemptsRemaining !== undefined ? { attemptsRemaining: result.attemptsRemaining } : {}),
                ...(result.retryAfterSeconds !== undefined ? { retryAfterSeconds: result.retryAfterSeconds } : {}),
              }
        );
      }

      if (
        (req.method === "DELETE" && url.pathname === "/api/users/me/pin") ||
        (req.method === "POST" && url.pathname === "/api/users/me/pin/disable")
      ) {
        const body = await readJsonBody(req).catch(() => ({}));
        const result = authService.disableOwnPin({
          token: extractBearer(req),
          currentPin: body.currentPin ?? "",
          currentPassword: body.currentPassword ?? "",
          clientIp,
        });
        return sendJson(
          res,
          result.status,
          result.ok
            ? result.data
            : {
                error: result.code,
                message: result.message,
                ...(result.attemptsRemaining !== undefined ? { attemptsRemaining: result.attemptsRemaining } : {}),
                ...(result.retryAfterSeconds !== undefined ? { retryAfterSeconds: result.retryAfterSeconds } : {}),
              }
        );
      }

      if (req.method === "GET" && url.pathname === "/api/users/check-username") {
        const result = typeof authService.checkPublicUsername === "function"
          ? await authService.checkPublicUsername({
              token: extractBearer(req) || null,
              username: url.searchParams.get("username") || "",
            })
          : { ok: false, status: 501, code: "NOT_IMPLEMENTED", message: "این مسیر فعال نیست." };
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if ((req.method === "PATCH" || req.method === "PUT" || req.method === "POST") && url.pathname === "/api/users/me/username") {
        const body = await readJsonBody(req);
        const result = typeof authService.updateOwnPublicUsername === "function"
          ? await authService.updateOwnPublicUsername({
              token: extractBearer(req),
              publicUsername: body.publicUsername ?? body.username ?? "",
            })
          : { ok: false, status: 501, code: "NOT_IMPLEMENTED", message: "این مسیر فعال نیست." };
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "GET" && url.pathname.startsWith("/api/users/public/")) {
        const identifier = decodeURIComponent(url.pathname.replace("/api/users/public/", ""));
        const result = typeof authService.getPublicUserProfile === "function"
          ? await authService.getPublicUserProfile({
              token: extractBearer(req),
              identifier,
            })
          : { ok: false, status: 501, code: "NOT_IMPLEMENTED", message: "این مسیر فعال نیست." };
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if ((req.method === "PUT" || req.method === "POST") && url.pathname === "/api/users/me/avatar") {
        const body = await readJsonBody(req, 18 * 1024 * 1024);
        const result = typeof authService.setSingleProfilePhoto === "function"
          ? await authService.setSingleProfilePhoto({
              token: extractBearer(req),
              mediaStore,
              fileName: body.fileName,
              mimeType: body.mimeType,
              base64Data: body.base64Data,
              thumbBase64Data: body.thumbBase64Data || body.thumbnailBase64Data,
              thumbMimeType: body.thumbMimeType,
              width: body.width,
              height: body.height,
            })
          : { ok: false, status: 501, code: "NOT_IMPLEMENTED", message: "آپلود تصویر پروفایل فعال نیست." };
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "DELETE" && url.pathname === "/api/users/me/avatar") {
        const result = typeof authService.deleteSingleProfilePhoto === "function"
          ? await authService.deleteSingleProfilePhoto({
              token: extractBearer(req),
              mediaStore,
            })
          : { ok: false, status: 501, code: "NOT_IMPLEMENTED", message: "حذف تصویر پروفایل فعال نیست." };
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "GET" && url.pathname === "/api/users/me/profile-photos") {
        const result = typeof authService.listProfilePhotos === "function"
          ? await authService.listProfilePhotos({ token: extractBearer(req), userId: "me" })
          : { ok: false, status: 501, code: "NOT_IMPLEMENTED", message: "گالری تصاویر پروفایل فعال نیست." };
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "GET" && url.pathname.startsWith("/api/users/") && url.pathname.endsWith("/profile-photos")) {
        const userId = decodeURIComponent(
          url.pathname.replace("/api/users/", "").replace(/\/profile-photos$/, "")
        );
        const result = typeof authService.listProfilePhotos === "function"
          ? await authService.listProfilePhotos({ token: extractBearer(req), userId })
          : { ok: false, status: 501, code: "NOT_IMPLEMENTED", message: "گالری تصاویر پروفایل فعال نیست." };
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "POST" && url.pathname === "/api/users/me/profile-photos") {
        const body = await readJsonBody(req, 18 * 1024 * 1024);
        const result = typeof authService.addProfilePhoto === "function"
          ? await authService.addProfilePhoto({
              token: extractBearer(req),
              mediaStore,
              fileName: body.fileName,
              mimeType: body.mimeType,
              base64Data: body.base64Data,
              thumbBase64Data: body.thumbBase64Data || body.thumbnailBase64Data,
              thumbMimeType: body.thumbMimeType,
              width: body.width,
              height: body.height,
              setAsPrimary: body.setAsPrimary,
            })
          : { ok: false, status: 501, code: "NOT_IMPLEMENTED", message: "آپلود تصویر پروفایل فعال نیست." };
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if ((req.method === "PUT" || req.method === "POST" || req.method === "PATCH") && url.pathname.startsWith("/api/users/me/profile-photos/") && url.pathname.endsWith("/replace")) {
        const photoId = decodeURIComponent(
          url.pathname.replace("/api/users/me/profile-photos/", "").replace(/\/replace$/, "")
        );
        const body = await readJsonBody(req, 18 * 1024 * 1024);
        const result = typeof authService.replaceProfilePhoto === "function"
          ? await authService.replaceProfilePhoto({
              token: extractBearer(req),
              photoId,
              mediaStore,
              fileName: body.fileName,
              mimeType: body.mimeType,
              base64Data: body.base64Data,
              thumbBase64Data: body.thumbBase64Data || body.thumbnailBase64Data,
              thumbMimeType: body.thumbMimeType,
              width: body.width,
              height: body.height,
            })
          : { ok: false, status: 501, code: "NOT_IMPLEMENTED", message: "جایگزینی تصویر پروفایل فعال نیست." };
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if ((req.method === "PATCH" || req.method === "POST") && url.pathname.startsWith("/api/users/me/profile-photos/") && url.pathname.endsWith("/primary")) {
        const photoId = decodeURIComponent(
          url.pathname.replace("/api/users/me/profile-photos/", "").replace(/\/primary$/, "")
        );
        const result = typeof authService.setPrimaryProfilePhoto === "function"
          ? await authService.setPrimaryProfilePhoto({
              token: extractBearer(req),
              photoId,
            })
          : { ok: false, status: 501, code: "NOT_IMPLEMENTED", message: "انتخاب تصویر اصلی پروفایل فعال نیست." };
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "DELETE" && url.pathname.startsWith("/api/users/me/profile-photos/")) {
        const photoId = decodeURIComponent(
          url.pathname.replace("/api/users/me/profile-photos/", "")
        );
        const result = typeof authService.deleteProfilePhoto === "function"
          ? await authService.deleteProfilePhoto({
              token: extractBearer(req),
              photoId,
              mediaStore,
            })
          : { ok: false, status: 501, code: "NOT_IMPLEMENTED", message: "حذف تصویر پروفایل فعال نیست." };
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "GET" && url.pathname === "/api/users/me/chat-preferences") {
        const result = typeof authService.getChatAppearancePreferences === "function"
          ? await authService.getChatAppearancePreferences({ token: extractBearer(req) })
          : { ok: false, status: 501, code: "NOT_IMPLEMENTED", message: "تنظیمات گفتگو فعال نیست." };
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if ((req.method === "PUT" || req.method === "PATCH") && url.pathname === "/api/users/me/chat-preferences") {
        const body = await readJsonBody(req);
        const result = typeof authService.saveChatAppearancePreferences === "function"
          ? await authService.saveChatAppearancePreferences({
              token: extractBearer(req),
              preferences: body.preferences || body,
            })
          : { ok: false, status: 501, code: "NOT_IMPLEMENTED", message: "ذخیره تنظیمات گفتگو فعال نیست." };
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      // --- ADMIN / OWNER ROUTES (SEPARATED USERNAME + PASSWORD) ---
      if (req.method === "POST" && url.pathname === "/api/admin/login") {
        const body = await readJsonBody(req);
        const result = await authService.loginAdmin({
          username: body.username,
          password: body.password,
          clientIp,
        });
        return sendJson(
          res,
          result.status,
          result.ok
            ? result.data
            : { error: result.code, message: result.message, retryAfterSeconds: result.retryAfterSeconds || 0 }
        );
      }

      if (req.method === "POST" && url.pathname === "/api/admin/change-password") {
        const body = await readJsonBody(req);
        const result = await authService.changePassword({
          token: extractBearer(req),
          newPassword: body.newPassword,
          confirmPassword: body.confirmPassword,
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "POST" && url.pathname === "/api/admin/logout-all") {
        const result = await authService.logoutAllSessions({ token: extractBearer(req) });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "GET" && url.pathname === "/api/admin/admins") {
        const result = await authService.listAdmins({ token: extractBearer(req) });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "GET" && url.pathname.startsWith("/api/admin/admins/") && url.pathname !== "/api/admin/admins/") {
        const targetUsername = decodeURIComponent(url.pathname.replace(/^\/api\/admin\/admins\//, "").replace(/\/+$/, ""));
        const result = await authService.getAdminDetails({
          token: extractBearer(req),
          targetUsername,
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "POST" && url.pathname === "/api/admin/admins") {
        const body = await readJsonBody(req);
        const result = await authService.createAdmin({
          token: extractBearer(req),
          username: body.username,
          password: body.password,
          role: body.role,
          permissions: body.permissions,
          managedOrganizationId: body.managedOrganizationId,
          displayTitle: body.displayTitle,
          firstName: body.firstName,
          lastName: body.lastName,
          phone: body.phone,
          membershipCategory: body.membershipCategory,
          userLevel: body.userLevel,
          membershipStatus: body.membershipStatus,
          accountStatus: body.accountStatus,
          notes: body.notes,
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "PATCH" && url.pathname === "/api/admin/me/profile") {
        const body = await readJsonBody(req);
        const result = await authService.updateOwnAdminProfile({
          token: extractBearer(req),
          displayTitle: body.displayTitle,
          firstName: body.firstName,
          lastName: body.lastName,
          phone: body.phone,
          membershipCategory: body.membershipCategory,
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (
        (req.method === "POST" || req.method === "PATCH") &&
        url.pathname.startsWith("/api/admin/admins/") &&
        url.pathname.endsWith("/password")
      ) {
        const targetUsername = decodeURIComponent(
          url.pathname.replace(/^\/api\/admin\/admins\//, "").replace(/\/password$/, "").replace(/\/+$/, "")
        );
        const body = await readJsonBody(req);
        const result = await authService.resetAdminPassword({
          token: extractBearer(req),
          targetUsername,
          newPassword: body.newPassword ?? body.password,
          confirmPassword: body.confirmPassword,
          requirePasswordChange: body.requirePasswordChange !== false,
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (
        (req.method === "POST" || req.method === "PATCH") &&
        url.pathname.startsWith("/api/admin/admins/") &&
        url.pathname.endsWith("/status")
      ) {
        const targetUsername = decodeURIComponent(
          url.pathname.replace(/^\/api\/admin\/admins\//, "").replace(/\/status$/, "").replace(/\/+$/, "")
        );
        const body = await readJsonBody(req);
        const result = await authService.setAdminAccountStatus({
          token: extractBearer(req),
          targetUsername,
          action: body.action || body.status,
          reason: body.reason || body.suspendedReason || "",
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "PATCH" && url.pathname.startsWith("/api/admin/admins/")) {
        const targetUsername = decodeURIComponent(url.pathname.replace(/^\/api\/admin\/admins\//, "").replace(/\/+$/, ""));
        const body = await readJsonBody(req);
        const result = await authService.updateAdminRole({
          token: extractBearer(req),
          targetUsername,
          newUsername: body.newUsername,
          newRole: body.role,
          permissions: body.permissions,
          isRevoked: body.isRevoked,
          accountStatus: body.accountStatus,
          suspendedReason: body.suspendedReason,
          password: body.password ?? body.newPassword,
          confirmPassword: body.confirmPassword,
          requirePasswordChange: body.requirePasswordChange !== false,
          managedOrganizationId: body.managedOrganizationId,
          displayTitle: body.displayTitle,
          firstName: body.firstName,
          lastName: body.lastName,
          phone: body.phone,
          membershipCategory: body.membershipCategory,
          userLevel: body.userLevel,
          membershipStatus: body.membershipStatus,
          notes: body.notes,
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "DELETE" && url.pathname.startsWith("/api/admin/admins/")) {
        const targetUsername = decodeURIComponent(url.pathname.replace(/^\/api\/admin\/admins\//, "").replace(/\/+$/, ""));
        let body = {};
        try {
          body = await readJsonBody(req);
        } catch {
          return sendJson(res, 400, { error: "INVALID_JSON", message: "بدنه درخواست نامعتبر است." });
        }
        const targetId = url.searchParams.get("targetId") || String(body?.targetId || body?.id || "").trim();
        const mode = url.searchParams.get("mode") || String(body?.mode || body?.action || "REMOVE").trim();
        const preserveParam = url.searchParams.get("preserveUser");
        const preserveUser =
          mode.toUpperCase() === "DELETE_ACCOUNT"
            ? false
            : (preserveParam !== null
              ? preserveParam !== "false"
              : body?.preserveUserAccount !== false && body?.preserveUser !== false);
        const result = await authService.removeAdmin({
          token: extractBearer(req),
          targetUsername,
          targetId,
          preserveUserAccount: preserveUser,
          mode,
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (url.pathname === "/api/admin/audit-logs" && req.method !== "GET") {
        return sendJson(res, 403, {
          error: "IMMUTABLE_AUDIT_LOG",
          message: "گزارش‌های ممیزی امنیتی غیرقابل ویرایش و غیرقابل حذف هستند.",
        });
      }

      if (req.method === "GET" && url.pathname === "/api/admin/audit-logs") {
        const limit = Number(url.searchParams.get("limit") || 100);
        const result = await authService.listAuditLogs({ token: extractBearer(req), limit });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "GET" && url.pathname === "/api/admin/users") {
        const result = await authService.listUsers({ token: extractBearer(req) });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "POST" && (url.pathname === "/api/admin/users" || url.pathname === "/api/admin/crm/users")) {
        const body = await readJsonBody(req);
        const result = typeof authService.adminCreateUserProfile === "function"
          ? await authService.adminCreateUserProfile({
              token: extractBearer(req),
              ...body,
            })
          : { ok: false, status: 501, code: "NOT_IMPLEMENTED", message: "این مسیر فعال نیست." };
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "PATCH" && url.pathname.startsWith("/api/admin/users/") && url.pathname.endsWith("/role")) {
        const target = decodeURIComponent(
          url.pathname.replace("/api/admin/users/", "").replace(/\/role$/, "")
        );
        const body = await readJsonBody(req);
        const result = await authService.setUserRole({
          token: extractBearer(req),
          phoneOrUserId: target,
          newRole: body.role,
          organizationId: body.organizationId,
          assignedOrgTitle: body.assignedOrgTitle,
          managedOrganizationId: body.managedOrganizationId,
          verifyPhone: body.verifyPhone,
          permissions: body.permissions,
          isRevoked: body.isRevoked,
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if ((req.method === "PATCH" || req.method === "POST") && url.pathname.startsWith("/api/admin/users/") && url.pathname.endsWith("/profile")) {
        const target = decodeURIComponent(
          url.pathname.replace("/api/admin/users/", "").replace(/\/profile$/, "")
        );
        const body = await readJsonBody(req);
        const result = typeof authService.adminUpdateUserProfile === "function"
          ? await authService.adminUpdateUserProfile({
              token: extractBearer(req),
              phoneOrUserId: target,
              ...body,
            })
          : { ok: false, status: 501, code: "NOT_IMPLEMENTED", message: "این مسیر فعال نیست." };
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "PATCH" && url.pathname.startsWith("/api/admin/users/") && url.pathname.endsWith("/angels")) {
        const target = decodeURIComponent(
          url.pathname.replace("/api/admin/users/", "").replace(/\/angels$/, "")
        );
        const body = await readJsonBody(req);
        const result = await authService.setUserAngelsStatus({
          token: extractBearer(req),
          phoneOrUserId: target,
          angelsStatus: body.angelsStatus,
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "GET" && url.pathname.startsWith("/api/admin/users/") && url.pathname.endsWith("/pin")) {
        const target = decodeURIComponent(
          url.pathname.replace("/api/admin/users/", "").replace(/\/pin$/, "")
        );
        const result = authService.getAdminUserPinStatus({
          token: extractBearer(req),
          phoneOrUserId: target,
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if ((req.method === "POST" || req.method === "PATCH") && url.pathname.startsWith("/api/admin/users/") && url.pathname.endsWith("/pin")) {
        const target = decodeURIComponent(
          url.pathname.replace("/api/admin/users/", "").replace(/\/pin$/, "")
        );
        const body = await readJsonBody(req);
        const action = String(body.action || "").trim().toUpperCase();
        const result = action === "DISABLE"
          ? authService.adminDisableUserPin({
              token: extractBearer(req),
              phoneOrUserId: target,
            })
          : authService.adminSetOrResetUserPin({
              token: extractBearer(req),
              phoneOrUserId: target,
              pin: body.pin ?? body.newPin ?? "",
            });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "DELETE" && url.pathname.startsWith("/api/admin/users/") && url.pathname.endsWith("/pin")) {
        const target = decodeURIComponent(
          url.pathname.replace("/api/admin/users/", "").replace(/\/pin$/, "")
        );
        const result = authService.adminDisableUserPin({
          token: extractBearer(req),
          phoneOrUserId: target,
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "GET" && url.pathname === "/api/admin/session") {
        const check = await authService.requireActiveAdmin(extractBearer(req), {
          allowWhenPasswordChangeRequired: false,
        });
        if (!check.ok) {
          return sendJson(res, check.status, { error: check.code, message: check.message });
        }
        return sendJson(res, 200, {
          username: check.admin.username,
          firstName: check.admin.firstName || "",
          lastName: check.admin.lastName || "",
          phone: check.admin.phone || "",
          city: check.admin.city || check.admin.profileMeta?.city || "",
          specialty: check.admin.specialty || check.admin.profileMeta?.specialty || "",
          bio: check.admin.bio || check.admin.profileMeta?.bio || "",
          phoneVerified: true,
          role: check.admin.role,
          permissions: check.admin.permissions,
          organizationId: check.admin.managed_organization_id ?? check.admin.managedOrganizationId ?? "",
          managedOrganizationId: check.admin.managed_organization_id ?? check.admin.managedOrganizationId ?? "",
          displayTitle: check.admin.display_title ?? check.admin.displayTitle ?? "",
          isRevoked: Boolean(check.admin.is_revoked ?? check.admin.isRevoked),
          mustChangePassword: Boolean(check.admin.must_change_password ?? check.admin.mustChangePassword),
          tokenVersion: check.admin.token_version ?? check.admin.tokenVersion,
          angelsStatus: "APPROVED",
        });
      }

      // --- AMBASSADOR & PORTAL REQUESTS ---
      if (req.method === "POST" && url.pathname === "/api/ambassador/requests") {
        const body = await readJsonBody(req);
        const result = await authService.submitAmbassadorRequest({
          token: extractBearer(req),
          ...body,
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "GET" && url.pathname === "/api/ambassador/requests") {
        const result = await authService.listAmbassadorRequests({ token: extractBearer(req) });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "POST" && url.pathname === "/api/portal/requests/attachments") {
        const nowMs = Date.now();
        if (!globalThis.__mokReqAttachRate) globalThis.__mokReqAttachRate = new Map();
        const ipKey = String(clientIp || "unknown").slice(0, 64);
        const recent = (globalThis.__mokReqAttachRate.get(ipKey) || []).filter((ts) => nowMs - ts < 10 * 60 * 1000);
        if (recent.length >= 10) {
          return sendJson(res, 429, {
            error: "RATE_LIMITED",
            message: "تعداد فایل‌های بارگذاری‌شده در دقایق اخیر بیش از حد مجاز است. لطفاً کمی بعد دوباره تلاش کنید.",
          });
        }
        const body = await readJsonBody(req, 8 * 1024 * 1024);
        const allowedMimes = new Set([
          "application/pdf",
          "application/msword",
          "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
          "image/jpeg",
          "image/jpg",
          "image/png",
          "image/webp",
        ]);
        const mimeType = String(body.mimeType || "").trim().toLowerCase();
        if (!allowedMimes.has(mimeType)) {
          return sendJson(res, 400, {
            error: "INVALID_MIME",
            message: "فرمت فایل مجاز نیست. فقط PDF، Word و تصاویر JPG/PNG/WEBP پشتیبانی می‌شوند.",
          });
        }
        const rawBase64 = String(body.base64Data || "").trim();
        if (!rawBase64 || rawBase64.length > 7 * 1024 * 1024) {
          return sendJson(res, 400, {
            error: "INVALID_SIZE",
            message: "حجم فایل پیوست باید بین ۱ بایت تا ۵ مگابایت باشد.",
          });
        }
        const decodedSize = Math.floor((rawBase64.replace(/^data:[^;]+;base64,/, "").replace(/\s+/g, "").length * 3) / 4);
        if (decodedSize <= 0 || decodedSize > 5 * 1024 * 1024) {
          return sendJson(res, 400, {
            error: "FILE_TOO_LARGE",
            message: "حداکثر حجم مجاز برای هر فایل پیوست ۵ مگابایت است.",
          });
        }
        const safeName = String(body.fileName || "attachment").replace(/[\\/:*?"<>|\r\n]/g, "_").trim().slice(0, 120) || "attachment";
        const token = extractBearer(req);
        const auth = token ? await authService.verifyToken(token) : { ok: false };
        const ownerActorId = auth.ok
          ? (auth.audience === "user" ? (auth.user?.userId || auth.user?.id || "") : `admin:${auth.admin?.username || ""}`)
          : `guest_upload:${ipKey}`;
        const saved = mediaStore.saveBase64Media({
          fileName: safeName,
          mimeType,
          base64Data: rawBase64,
          folder: "request-attachments",
          visibility: "request_attachment",
          scopeId: "portal_requests",
          ownerUserId: ownerActorId,
        });
        if (!saved.ok) {
          return sendJson(res, saved.status, { error: saved.code, message: saved.message });
        }
        recent.push(nowMs);
        globalThis.__mokReqAttachRate.set(ipKey, recent);
        registerSavedMediaInDb(saved.data, {
          visibility: "request_attachment",
          scopeId: "portal_requests",
          actorId: ownerActorId,
          roomId: "",
          ticketId: "",
        });
        return sendJson(res, 201, {
          id: saved.data.id,
          mediaId: saved.data.id,
          name: safeName,
          mimeType: saved.data.mimeType || mimeType,
          sizeBytes: saved.data.sizeBytes || decodedSize,
          kind: String(body.kind || "DOCUMENT").trim().toUpperCase().slice(0, 32),
          url: saved.data.url,
        });
      }

      if (req.method === "POST" && url.pathname === "/api/portal/requests") {
        const body = await readJsonBody(req);
        const result = await authService.submitUserRequest({
          token: extractBearer(req),
          clientIp,
          ...body,
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "GET" && url.pathname === "/api/portal/requests") {
        const result = await authService.listRequests({
          token: extractBearer(req),
          categoryId: url.searchParams.get("categoryId") || "",
          categoryGroup: url.searchParams.get("categoryGroup") || "",
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "GET" && url.pathname === "/api/portal/my-requests") {
        const result = await authService.listMyRequests({
          token: extractBearer(req),
          status: url.searchParams.get("status") || "",
          requestType: url.searchParams.get("requestType") || "",
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "PATCH" && url.pathname.startsWith("/api/portal/my-requests/")) {
        const requestId = decodeURIComponent(url.pathname.replace("/api/portal/my-requests/", ""));
        const body = await readJsonBody(req);
        const result = await authService.updateMyRequest({
          token: extractBearer(req),
          requestId,
          action: body.action || "UPDATE",
          description: body.description,
          specialty: body.specialty,
          resumeText: body.resumeText,
          attachments: body.attachments,
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "POST" && url.pathname === "/api/portal/requests/track") {
        const body = await readJsonBody(req);
        const result = await authService.trackRequestByCode({
          trackingCode: body.trackingCode || body.code || "",
          phone: body.phone || "",
          clientIp,
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "GET" && /^\/api\/portal\/requests\/[^/]+\/attachments\/[^/]+$/.test(url.pathname)) {
        const parts = url.pathname.split("/").filter(Boolean);
        const requestId = decodeURIComponent(parts[3] || "");
        const mediaId = decodeURIComponent(parts[5] || "");
        const result = await authService.authorizeRequestAttachmentAccess({
          token: extractBearer(req),
          requestId,
          mediaId,
        });
        if (!result.ok) {
          return sendJson(res, result.status, { error: result.code, message: result.message });
        }
        return sendJson(res, 200, { attachment: result.data.attachment });
      }

      if (req.method === "POST" && url.pathname === "/api/portal/no-winner/register") {
        const body = await readJsonBody(req);
        const result = await authService.submitUserRequest({
          token: "",
          clientIp,
          firstName: body.firstName || "",
          lastName: body.lastName || "",
          phone: body.phone || "",
          idempotencyKey: body.idempotencyKey || "",
          requestType: "NO_WINNER_CONTEST",
          sourceModule: "NO_WINNER_CONTEST",
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "POST" && url.pathname === "/api/portal/campaigns/register") {
        const body = await readJsonBody(req);
        const result = await authService.submitUserRequest({
          token: extractBearer(req),
          clientIp,
          ...body,
          requestType: body.requestType || "CAMPAIGN",
          sourceModule: "CAMPAIGNS",
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "PATCH" && url.pathname.startsWith("/api/admin/requests/")) {
        const requestId = decodeURIComponent(url.pathname.replace("/api/admin/requests/", ""));
        const body = await readJsonBody(req);
        const result = await authService.updateUserRequestStatus({
          token: extractBearer(req),
          requestId,
          status: body.status,
          reviewNotes: body.reviewNotes,
          publicResponse: body.publicResponse,
          internalNote: body.internalNote,
          assignedTo: body.assignedTo,
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (
        req.method === "DELETE" &&
        (url.pathname.startsWith("/api/admin/requests") || url.pathname.startsWith("/api/portal/requests"))
      ) {
        return sendJson(res, 403, {
          error: "REQUEST_DELETION_FORBIDDEN",
          message: "هیچ درخواستی قابل حذف نیست.",
        });
      }

      if (req.method === "POST" && (url.pathname === "/api/portal/chairs/registrations" || url.pathname === "/api/portal/chairs/register")) {
        const body = await readJsonBody(req);
        const result = await authService.submitChairRegistration({
          token: extractBearer(req),
          chairId: body.chairId,
          userName: body.userName,
          phone: body.phone,
          firstName: body.firstName,
          lastName: body.lastName,
          submissionKind: body.submissionKind,
          proposedTopic: body.proposedTopic,
          notes: body.notes,
          applicantProfileSnapshot: body.applicantProfileSnapshot,
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "GET" && url.pathname === "/api/portal/chairs/registrations") {
        const result = await authService.listChairRegistrations({ token: extractBearer(req) });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "PATCH" && url.pathname.startsWith("/api/admin/chairs/registrations/")) {
        const registrationId = decodeURIComponent(
          url.pathname.replace("/api/admin/chairs/registrations/", "")
        );
        const body = await readJsonBody(req);
        const result = await authService.updateChairRegistrationStatus({
          token: extractBearer(req),
          registrationId,
          status: body.status,
          adminNote: body.adminNote,
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "GET" && url.pathname === "/api/portal/memberships") {
        const result = await authService.listUserMemberships({ token: extractBearer(req) });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "POST" && url.pathname === "/api/portal/memberships") {
        const body = await readJsonBody(req);
        const result = await authService.requestOrgMembership({
          token: extractBearer(req),
          organizationId: body.organizationId,
          trackKey: body.trackKey,
          subUnit: body.subUnit,
          firstName: body.firstName || "",
          lastName: body.lastName || "",
          userName: body.userName || "",
          phone: body.phone || "",
          applicantProfileSnapshot: body.applicantProfileSnapshot || null,
          confirmProfileOverwrite: Boolean(body.confirmProfileOverwrite),
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "PATCH" && url.pathname.startsWith("/api/admin/memberships/")) {
        const membershipId = decodeURIComponent(url.pathname.replace("/api/admin/memberships/", ""));
        const body = await readJsonBody(req);
        const result = await authService.updateOrgMembershipStatus({
          token: extractBearer(req),
          membershipId,
          status: body.status,
          reviewNotes: body.reviewNotes,
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "POST" && url.pathname === "/api/portal/memberships/verify-code") {
        const body = await readJsonBody(req);
        const result = await authService.verifyMembershipOneTimeCode({
          token: extractBearer(req),
          code: body.code,
          membershipId: body.membershipId,
          requestId: body.requestId,
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (
        req.method === "DELETE" &&
        (url.pathname.startsWith("/api/admin/memberships") || url.pathname.startsWith("/api/portal/memberships"))
      ) {
        return sendJson(res, 403, {
          error: "REQUEST_DELETION_FORBIDDEN",
          message: "هیچ درخواست عضویتی قابل حذف نیست.",
        });
      }

      // --- CHAT RULES, ROOMS, MESSAGES, REPORTS, GROUP PRODUCTIONS ---
      if (req.method === "POST" && url.pathname === "/api/portal/chat/accept-rules") {
        const result = await authService.acceptChatRules({ token: extractBearer(req) });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "POST" && url.pathname === "/api/portal/chat/rooms") {
        const body = await readJsonBody(req);
        const result = await authService.createChatRoom({ token: extractBearer(req), ...body });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "PATCH" && url.pathname.startsWith("/api/portal/chat/rooms/") && url.pathname.endsWith("/members")) {
        const roomId = decodeURIComponent(
          url.pathname.replace("/api/portal/chat/rooms/", "").replace(/\/members$/, "")
        );
        const body = await readJsonBody(req);
        const result = await authService.manageChatRoomMembers({
          token: extractBearer(req),
          roomId,
          addUserId: body.addUserId,
          removeUserId: body.removeUserId,
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "GET" && url.pathname === "/api/portal/chat/messages") {
        const result = await authService.listChatMessages({
          token: extractBearer(req),
          roomId: url.searchParams.get("roomId") || "",
          limit: Number(url.searchParams.get("limit") || 30),
          beforeId: url.searchParams.get("beforeId") || "",
          query: url.searchParams.get("q") || url.searchParams.get("query") || "",
          messageType: url.searchParams.get("messageType") || "",
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message },
          nowMs()
        );
      }

      if (req.method === "POST" && url.pathname === "/api/portal/chat/messages") {
        const body = await readJsonBody(req);
        const result = await authService.postChatMessage({ token: extractBearer(req), ...body });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "GET" && url.pathname === "/api/portal/team-forum/public-info") {
        const result = typeof authService.getTeamForumPublicInfo === "function"
          ? await authService.getTeamForumPublicInfo()
          : {
              ok: true,
              status: 200,
              data: {
                roomId: "room_mok_team_forum",
                title: "تالار هم‌اندیشی و مدیریت MOK",
                description: "فضای اختصاصی تعامل، هم‌اندیشی و هماهنگی مالک و اعضای مجاز مدیریت MOK",
                isPrivate: true,
              },
            };
        return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
      }

      if (req.method === "GET" && url.pathname === "/api/portal/team-forum/access") {
        const result = await authService.getTeamForumAccess({ token: extractBearer(req) });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "GET" && url.pathname === "/api/admin/team-forum/users/lookup") {
        const result = await authService.lookupTeamForumUsers({
          token: extractBearer(req),
          query: url.searchParams.get("q") || url.searchParams.get("query") || "",
          limit: Number(url.searchParams.get("limit") || 15),
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "PUT" && url.pathname === "/api/admin/team-forum/access") {
        const body = await readJsonBody(req);
        const result = await authService.updateTeamForumAccess({
          token: extractBearer(req),
          userId: body.userId || "",
          identifier: body.identifier || "",
          action: body.action || "",
          grant: body.grant !== false,
          reason: body.reason || "",
          authorizedUserIds: Array.isArray(body.authorizedUserIds) ? body.authorizedUserIds : null,
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "PATCH" && url.pathname === "/api/portal/chat/messages/read") {
        const body = await readJsonBody(req);
        const result = await authService.markChatMessagesRead({
          token: extractBearer(req),
          roomId: body.roomId,
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "POST" && url.pathname === "/api/portal/chat/reports") {
        const body = await readJsonBody(req);
        const result = await authService.reportChatViolation({ token: extractBearer(req), ...body });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "POST" && url.pathname.startsWith("/api/portal/chat/messages/") && url.pathname.endsWith("/react")) {
        const messageId = decodeURIComponent(
          url.pathname.replace("/api/portal/chat/messages/", "").replace(/\/react$/, "")
        );
        const body = await readJsonBody(req);
        const result = await authService.toggleChatMessageReaction({
          token: extractBearer(req),
          messageId,
          reactionKey: body.reactionKey,
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "POST" && url.pathname.startsWith("/api/portal/chat/messages/") && url.pathname.endsWith("/pin")) {
        const messageId = decodeURIComponent(
          url.pathname.replace("/api/portal/chat/messages/", "").replace(/\/pin$/, "")
        );
        const body = await readJsonBody(req).catch(() => ({}));
        const result = await authService.togglePinChatMessage({
          token: extractBearer(req),
          messageId,
          roomId: body.roomId || "",
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "POST" && url.pathname === "/api/portal/chat/messages/forward") {
        const body = await readJsonBody(req);
        const result = await authService.forwardChatMessages({
          token: extractBearer(req),
          sourceMessageIds: body.sourceMessageIds,
          targetRoomId: body.targetRoomId,
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "PATCH" && url.pathname.startsWith("/api/portal/chat/messages/") && !url.pathname.endsWith("/read")) {
        const messageId = decodeURIComponent(url.pathname.replace("/api/portal/chat/messages/", ""));
        const body = await readJsonBody(req);
        const result = await authService.editChatMessage({
          token: extractBearer(req),
          messageId,
          text: body.text,
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "DELETE" && url.pathname.startsWith("/api/portal/chat/messages/")) {
        const messageId = decodeURIComponent(url.pathname.replace("/api/portal/chat/messages/", ""));
        const result = await authService.deleteChatMessage({
          token: extractBearer(req),
          messageId,
          mediaStore,
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "GET" && url.pathname === "/api/portal/chat/config") {
        const result = await authService.getChatConfig();
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "GET" && url.pathname === "/api/portal/chat/link-preview") {
        const result = await authService.fetchLinkPreview({
          token: extractBearer(req),
          rawUrl: url.searchParams.get("url") || "",
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "POST" && url.pathname === "/api/portal/presence/heartbeat") {
        const body = await readJsonBody(req);
        const result = await authService.recordPresenceHeartbeat({
          token: extractBearer(req),
          roomId: body.roomId || "",
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message },
          nowMs()
        );
      }

      if (req.method === "GET" && url.pathname === "/api/portal/presence") {
        const result = await authService.getOnlinePresence({
          token: extractBearer(req) || undefined,
          roomId: url.searchParams.get("roomId") || "",
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message },
          nowMs()
        );
      }

      const resolveMediaUploadScope = async ({ token, auth, body = {} }) => {
        const actorId = auth.audience === "user"
          ? (auth.user?.userId || auth.user?.id || "")
          : `admin:${auth.admin?.username || ""}`;
        const uploaderPublicUsername = auth.audience === "user"
          ? (auth.user?.publicUsername || "")
          : (auth.admin?.publicUsername || auth.admin?.username || "");
        let visibility = "public";
        let scopeId = "";
        let resolvedRoomId = String(body.roomId || "").trim();
        const ticketId = String(body.ticketId || "").trim();
        const folderClean = String(body.folder || "cms-media").trim().toLowerCase();
        if (!resolvedRoomId && folderClean.startsWith("chat/")) {
          const folderRoom = String(body.folder || "").trim().slice(5).trim();
          if (folderRoom && folderRoom.toLowerCase() !== "general") {
            resolvedRoomId = folderRoom;
          }
        }
        if (ticketId && typeof authService.canAccessSupportTicket === "function") {
          const ticketAccess = await authService.canAccessSupportTicket({ token, ticketId });
          if (!ticketAccess.ok) {
            return { ok: false, status: ticketAccess.status, code: ticketAccess.code, message: ticketAccess.message };
          }
          visibility = "ticket";
          scopeId = ticketId;
        } else if (resolvedRoomId && typeof authService.canAccessChatRoom === "function") {
          const roomAccess = await authService.canAccessChatRoom({ token, roomId: resolvedRoomId });
          if (!roomAccess.ok) {
            return { ok: false, status: roomAccess.status, code: roomAccess.code, message: roomAccess.message };
          }
          resolvedRoomId = roomAccess.data?.roomId || resolvedRoomId;
          if (roomAccess.data?.isPrivate) {
            visibility = "room";
            scopeId = resolvedRoomId;
          }
        } else if (folderClean === "chat-wallpapers" || folderClean === "chat-backgrounds") {
          visibility = "private_owner";
          scopeId = actorId;
        }
        const scopeRaw = String(body.scope || "").trim().toUpperCase();
        const isUserSelfServiceUpload =
          Boolean(ticketId) ||
          Boolean(resolvedRoomId) ||
          folderClean === "chat" ||
          folderClean.startsWith("chat/") ||
          folderClean === "chat-wallpapers" ||
          folderClean === "chat-backgrounds" ||
          folderClean === "avatars" ||
          folderClean === "profile-photos" ||
          folderClean === "profile_photos" ||
          folderClean === "support_voice" ||
          folderClean === "support-voice" ||
          scopeRaw === "PROFILE_PHOTO";

        let isAuthorizedSocialSpaceUpload = false;
        if (folderClean.startsWith("social-space/")) {
          const folderParts = folderClean.split("/").filter(Boolean);
          if (folderParts.length < 3 || typeof authService.canManageSocialSpaceMedia !== "function") {
            return { ok: false, status: 400, code: "INVALID_SPACE_FOLDER", message: "مسیر بارگذاری مجموعه معتبر نیست." };
          }
          const spaceMediaCheck = await authService.canManageSocialSpaceMedia({
            token,
            sectionType: folderParts[1],
            sectionId: folderParts[2],
          });
          if (!spaceMediaCheck.ok) {
            return { ok: false, status: spaceMediaCheck.status, code: spaceMediaCheck.code, message: spaceMediaCheck.message };
          }
          isAuthorizedSocialSpaceUpload = true;
        }

        if (!isUserSelfServiceUpload && !isAuthorizedSocialSpaceUpload) {
          const adminAuth = authService.requireActiveAdmin(token);
          if (!adminAuth.ok) {
            return { ok: false, status: adminAuth.status, code: adminAuth.code, message: adminAuth.message };
          }
          const isNotableMemberFolder =
            folderClean === "notable-members" ||
            folderClean === "notable_members" ||
            folderClean === "org-atlas-angels" ||
            folderClean === "atlas" ||
            folderClean === "angels";
          if (isNotableMemberFolder && adminAuth.admin?.role !== "Owner") {
            const perms = Array.isArray(adminAuth.admin?.permissions) ? adminAuth.admin.permissions : [];
            const hasAccess = perms.includes("ALL") || perms.includes("PAGES") || perms.includes("ARTISTS");
            if (!hasAccess) {
              return {
                ok: false,
                status: 403,
                code: "INSUFFICIENT_PERMISSION",
                message: "دسترسی به بارگذاری تصویر کارت‌های اتلس و انجلز برای حساب شما فعال نیست.",
              };
            }
          }
          const isEventOrArchiveVideoFolder =
            folderClean === "panjereh_videos" ||
            folderClean === "panjereh_thumbs" ||
            folderClean === "free_thinking_chairs_videos" ||
            folderClean === "free_thinking_chairs_thumbs" ||
            folderClean === "no_winner_contest_videos" ||
            folderClean === "no_winner_contest_thumbs" ||
            folderClean === "music_nights_videos" ||
            folderClean === "music_nights_thumbs" ||
            folderClean === "barg-rizan" ||
            folderClean === "barg_rizan" ||
            folderClean.endsWith("_videos") ||
            folderClean.endsWith("_thumbs");
          if (isEventOrArchiveVideoFolder && adminAuth.admin?.role !== "Owner") {
            const perms = Array.isArray(adminAuth.admin?.permissions) ? adminAuth.admin.permissions : [];
            const hasMediaAccess = perms.includes("ALL") || perms.includes("MEDIA");
            if (!hasMediaAccess) {
              return {
                ok: false,
                status: 403,
                code: "INSUFFICIENT_PERMISSION",
                message: "فقط اعضای تیم مدیریت دارای دسترسی رسانه مجاز به بارگذاری ویدیو هستند.",
              };
            }
          }
        }
        return { ok: true, actorId, uploaderPublicUsername, visibility, scopeId, roomId: resolvedRoomId, ticketId };
      };

      const registerSavedMediaInDb = (savedData, scope, extra = {}) => {
        if (savedData && typeof authService.registerMediaRecord === "function") {
          authService.registerMediaRecord({
            mediaData: savedData,
            uploaderUserId: scope.actorId,
            uploaderPublicUsername: scope.uploaderPublicUsername,
            visibility: scope.visibility,
            scopeId: scope.scopeId,
            roomId: scope.roomId,
            ticketId: scope.ticketId,
            messageId: extra.messageId || "",
            idempotencyKey: extra.idempotencyKey || "",
          });
        }
      };

      if (req.method === "POST" && url.pathname === "/api/portal/media/uploads/init") {
        const token = extractBearer(req);
        const auth = await authService.verifyToken(token);
        if (!auth.ok) {
          return sendJson(res, auth.status, { error: auth.code, message: auth.message });
        }
        const body = await readJsonBody(req);
        const scope = await resolveMediaUploadScope({ token, auth, body });
        if (!scope.ok) {
          return sendJson(res, scope.status, { error: scope.code, message: scope.message });
        }
        const initRes = mediaStore.initUploadSession({
          fileName: body.fileName,
          mimeType: body.mimeType,
          totalBytes: body.totalBytes,
          expectedSha256: body.expectedSha256 || body.sha256 || "",
          folder: body.folder || "chat",
          visibility: scope.visibility,
          scopeId: scope.scopeId,
          ownerUserId: scope.actorId,
          idempotencyKey: body.idempotencyKey || "",
          roomId: scope.roomId,
          ticketId: scope.ticketId,
        });
        if (initRes.ok && initRes.data?.deduplicated && initRes.data?.media) {
          registerSavedMediaInDb(initRes.data.media, scope, { idempotencyKey: body.idempotencyKey || "" });
        }
        return sendJson(
          res,
          initRes.status,
          initRes.ok
            ? (scope.visibility === "ticket" && initRes.data?.media
                ? { ...initRes.data, media: { ...initRes.data.media, rawUrl: initRes.data.media.url, url: initRes.data.media.signedUrl } }
                : initRes.data)
            : { error: initRes.code, message: initRes.message }
        );
      }

      if ((req.method === "PUT" || req.method === "POST") && url.pathname.startsWith("/api/portal/media/uploads/") && url.pathname.endsWith("/chunk")) {
        const token = extractBearer(req);
        const auth = await authService.verifyToken(token);
        if (!auth.ok) {
          return sendJson(res, auth.status, { error: auth.code, message: auth.message });
        }
        const uploadId = decodeURIComponent(
          url.pathname.replace("/api/portal/media/uploads/", "").replace(/\/chunk$/, "")
        );
        const actorId = auth.audience === "user"
          ? (auth.user?.userId || auth.user?.id || "")
          : `admin:${auth.admin?.username || ""}`;
        const contentType = String(req.headers["content-type"] || "").toLowerCase();
        const offsetHeader = req.headers["x-chunk-offset"] ?? url.searchParams.get("offset");
        let chunkBuf;
        let offset = offsetHeader;
        if (contentType.includes("application/json")) {
          const body = await readJsonBody(req, 12 * 1024 * 1024);
          chunkBuf = Buffer.from(String(body.base64Chunk || body.chunkBase64 || ""), "base64");
          if (body.offset !== undefined && body.offset !== null) offset = body.offset;
        } else {
          chunkBuf = await readRawBody(req, 10 * 1024 * 1024);
        }
        const chunkStatus = mediaStore.getUploadSessionStatus({ uploadId, ownerUserId: actorId });
        const chunkScopeId = String(chunkStatus.data?.scopeId || "").trim();
        if (chunkStatus.ok && (chunkScopeId === "room_mok_team_forum" || chunkScopeId === "room_mok_management")) {
          const roomCheck = await authService.canAccessChatRoom({ token, roomId: "room_mok_team_forum" });
          if (!roomCheck.ok) {
            return sendJson(res, roomCheck.status, { error: roomCheck.code, message: roomCheck.message });
          }
        } else if (chunkStatus.ok && chunkScopeId.startsWith("room_space_mgmt_")) {
          const roomCheck = await authService.canAccessChatRoom({ token, roomId: chunkScopeId });
          if (!roomCheck.ok) {
            return sendJson(res, roomCheck.status, { error: roomCheck.code, message: roomCheck.message });
          }
        }
        const chunkRes = mediaStore.appendUploadChunk({
          uploadId,
          offset,
          chunkBuffer: chunkBuf,
          ownerUserId: actorId,
        });
        return sendJson(
          res,
          chunkRes.status,
          chunkRes.ok ? chunkRes.data : { error: chunkRes.code, message: chunkRes.message }
        );
      }

      if (req.method === "POST" && url.pathname.startsWith("/api/portal/media/uploads/") && url.pathname.endsWith("/complete")) {
        const token = extractBearer(req);
        const auth = await authService.verifyToken(token);
        if (!auth.ok) {
          return sendJson(res, auth.status, { error: auth.code, message: auth.message });
        }
        const uploadId = decodeURIComponent(
          url.pathname.replace("/api/portal/media/uploads/", "").replace(/\/complete$/, "")
        );
        const actorId = auth.audience === "user"
          ? (auth.user?.userId || auth.user?.id || "")
          : `admin:${auth.admin?.username || ""}`;
        const uploaderPublicUsername = auth.audience === "user"
          ? (auth.user?.publicUsername || "")
          : (auth.admin?.publicUsername || auth.admin?.username || "");
        const body = await readJsonBody(req).catch(() => ({}));
        const statusBefore = mediaStore.getUploadSessionStatus({ uploadId, ownerUserId: actorId });
        const requestedRoomId = String(body.roomId || "").trim();
        const sessionScopeId = String(statusBefore.data?.scopeId || "").trim();
        if (
          sessionScopeId === "room_mok_team_forum" ||
          sessionScopeId === "room_mok_management" ||
          requestedRoomId === "room_mok_team_forum" ||
          requestedRoomId === "room_mok_management"
        ) {
          const roomCheck = await authService.canAccessChatRoom({ token, roomId: "room_mok_team_forum" });
          if (!roomCheck.ok) {
            return sendJson(res, roomCheck.status, { error: roomCheck.code, message: roomCheck.message });
          }
        } else if (sessionScopeId.startsWith("room_space_mgmt_") || requestedRoomId.startsWith("room_space_mgmt_")) {
          const targetMgmtRoom = sessionScopeId.startsWith("room_space_mgmt_") ? sessionScopeId : requestedRoomId;
          const roomCheck = await authService.canAccessChatRoom({ token, roomId: targetMgmtRoom });
          if (!roomCheck.ok) {
            return sendJson(res, roomCheck.status, { error: roomCheck.code, message: roomCheck.message });
          }
        }
        const finRes = mediaStore.finalizeUploadSession({
          uploadId,
          expectedSha256: body.expectedSha256 || body.sha256 || "",
          ownerUserId: actorId,
        });
        if (finRes.ok && finRes.data) {
          const savedData = finRes.data;
          if (typeof authService.registerMediaRecord === "function") {
            authService.registerMediaRecord({
              mediaData: savedData,
              uploaderUserId: actorId,
              uploaderPublicUsername,
              visibility: savedData.visibility || "public",
              scopeId: savedData.scopeId || "",
              roomId: body.roomId || "",
              ticketId: body.ticketId || "",
              idempotencyKey: body.idempotencyKey || "",
            });
          }
          const finalPayload = savedData.visibility === "ticket"
            ? { ...savedData, rawUrl: savedData.url, url: savedData.signedUrl, sessionBeforeComplete: statusBefore.data || null }
            : savedData;
          return sendJson(res, finRes.status, finalPayload);
        }
        return sendJson(res, finRes.status, { error: finRes.code, message: finRes.message });
      }

      if (req.method === "GET" && url.pathname.startsWith("/api/portal/media/uploads/") && url.pathname.endsWith("/status")) {
        const token = extractBearer(req);
        const auth = await authService.verifyToken(token);
        if (!auth.ok) {
          return sendJson(res, auth.status, { error: auth.code, message: auth.message });
        }
        const uploadId = decodeURIComponent(
          url.pathname.replace("/api/portal/media/uploads/", "").replace(/\/status$/, "")
        );
        const actorId = auth.audience === "user"
          ? (auth.user?.userId || auth.user?.id || "")
          : `admin:${auth.admin?.username || ""}`;
        const st = mediaStore.getUploadSessionStatus({ uploadId, ownerUserId: actorId });
        return sendJson(res, st.status, st.ok ? st.data : { error: st.code, message: st.message });
      }

      if (req.method === "DELETE" && url.pathname.startsWith("/api/portal/media/uploads/")) {
        const token = extractBearer(req);
        const auth = await authService.verifyToken(token);
        if (!auth.ok) {
          return sendJson(res, auth.status, { error: auth.code, message: auth.message });
        }
        const uploadId = decodeURIComponent(url.pathname.replace("/api/portal/media/uploads/", ""));
        const actorId = auth.audience === "user"
          ? (auth.user?.userId || auth.user?.id || "")
          : `admin:${auth.admin?.username || ""}`;
        const ab = mediaStore.abortUploadSession({ uploadId, ownerUserId: actorId });
        return sendJson(res, ab.status, ab.ok ? ab.data : { error: ab.code, message: ab.message });
      }

      if (req.method === "POST" && url.pathname === "/api/portal/media/upload") {
        const token = extractBearer(req);
        const auth = await authService.verifyToken(token);
        if (!auth.ok) {
          return sendJson(res, auth.status, { error: auth.code, message: auth.message });
        }
        const body = await readJsonBody(req, 72 * 1024 * 1024);
        const scope = await resolveMediaUploadScope({ token, auth, body });
        if (!scope.ok) {
          return sendJson(res, scope.status, { error: scope.code, message: scope.message });
        }

        const saved = mediaStore.saveBase64Media({
          fileName: body.fileName,
          mimeType: body.mimeType,
          base64Data: body.base64Data,
          folder: body.folder || "cms-media",
          visibility: scope.visibility,
          scopeId: scope.scopeId,
          ownerUserId: scope.actorId,
          expectedSha256: body.expectedSha256 || body.sha256 || "",
          idempotencyKey: body.idempotencyKey || "",
          messageId: body.messageId || "",
          roomId: scope.roomId,
          ticketId: scope.ticketId,
        });
        if (saved.ok && saved.data) {
          registerSavedMediaInDb(saved.data, scope, {
            messageId: body.messageId || "",
            idempotencyKey: body.idempotencyKey || "",
          });
        }
        return sendJson(
          res,
          saved.status,
          saved.ok
            ? (scope.visibility === "ticket"
                ? { ...saved.data, rawUrl: saved.data.url, url: saved.data.signedUrl }
                : saved.data)
            : { error: saved.code, message: saved.message }
        );
      }

      if (req.method === "POST" && url.pathname.startsWith("/api/portal/media/") && url.pathname.endsWith("/download-url")) {
        const rawIdPart = url.pathname.replace("/api/portal/media/", "").replace(/\/download-url$/, "");
        const mediaId = decodeURIComponent(rawIdPart);
        const result = typeof authService.issueAuthorizedMediaDownloadUrl === "function"
          ? await authService.issueAuthorizedMediaDownloadUrl({
              token: extractBearer(req),
              mediaId,
              mediaStore,
            })
          : { ok: false, status: 500, code: "UNSUPPORTED", message: "قابلیت لینک امن دانلود فعال نیست." };
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "GET" && url.pathname.startsWith("/api/portal/media/") && url.pathname.endsWith("/meta")) {
        const rawIdPart = url.pathname.replace("/api/portal/media/", "").replace(/\/meta$/, "");
        const mediaId = decodeURIComponent(rawIdPart);
        const result = typeof authService.getMediaMetadata === "function"
          ? await authService.getMediaMetadata({
              token: extractBearer(req),
              mediaId,
              mediaStore,
            })
          : { ok: false, status: 500, code: "UNSUPPORTED", message: "متادیتا در دسترس نیست." };
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "DELETE" && url.pathname.startsWith("/api/portal/media/")) {
        const auth = await authService.verifyToken(extractBearer(req));
        if (!auth.ok) {
          return sendJson(res, auth.status, { error: auth.code, message: auth.message });
        }
        const mediaId = decodeURIComponent(url.pathname.replace("/api/portal/media/", ""));
        const existingMedia = mediaStore.getMediaStreamInfo(mediaId);
        const actorId = auth.audience === "user"
          ? (auth.user?.userId || auth.user?.id || "")
          : `admin:${auth.admin?.username || ""}`;
        const actorRole = String(auth.admin?.role || auth.user?.role || "").toUpperCase();
        const isManagement =
          actorRole === "OWNER" ||
          actorRole === "ADMIN" ||
          actorRole === "CONTENT MANAGER" ||
          actorRole === "EDITOR" ||
          actorRole === "ORG MANAGER" ||
          actorRole === "ORG_MANAGER";
        const isOwner = Boolean(actorId && existingMedia?.meta?.ownerUserId && existingMedia.meta.ownerUserId === actorId);
        const dbRec = authService.state?.mediaFiles?.[mediaId] || null;
        const targetRoomId = String(dbRec?.roomId || dbRec?.scopeId || existingMedia?.meta?.roomId || existingMedia?.meta?.scopeId || "").trim();
        if (targetRoomId === "room_mok_team_forum" || targetRoomId === "room_mok_management") {
          const canAccessForum = typeof authService._canAccessTeamForum === "function" && authService._canAccessTeamForum(auth);
          const canManageForum = typeof authService._canManageTeamForum === "function" && authService._canManageTeamForum(auth);
          if (!canAccessForum && !canManageForum) {
            return sendJson(res, 403, { error: "TEAM_FORUM_ONLY", message: "شما مجوز حذف فایل‌های تالار هم‌اندیشی و مدیریت MOK را ندارید." });
          }
          if (!canManageForum && !isOwner) {
            return sendJson(res, 403, { error: "FORBIDDEN", message: "تنها فرستنده فایل یا مدیران مجاز تالار می‌توانند این فایل را حذف کنند." });
          }
        } else if (targetRoomId.startsWith("room_space_mgmt_")) {
          const roomCheck = await authService.canAccessChatRoom({ token: extractBearer(req), roomId: targetRoomId });
          if (!roomCheck.ok) {
            return sendJson(res, 403, { error: "MANAGER_CHAT_ONLY", message: "شما مجوز حذف فایل‌های گفتگوی مدیران این مجموعه را ندارید." });
          }
          if (!isOwner && actorRole !== "OWNER" && !roomCheck.data?.permissions?.canManageAnnouncements) {
            return sendJson(res, 403, { error: "FORBIDDEN", message: "تنها فرستنده فایل یا مدیر مجموعه می‌تواند این فایل را حذف کند." });
          }
        } else if (!isManagement && !isOwner) {
          return sendJson(res, 403, { error: "FORBIDDEN", message: "تنها مالک فایل یا مدیران مجاز می‌توانند فایل‌های رسانه‌ای را حذف کنند." });
        }
        const permanent = url.searchParams.get("permanent") === "true" && actorRole === "OWNER";
        const removed = mediaStore.deleteMediaById(mediaId, {
          permanent,
          reason: "DIRECT_MEDIA_DELETE",
          deletedBy: actorId,
        });
        if (removed.ok && authService.state?.mediaFiles?.[mediaId]) {
          authService.state.mediaFiles[mediaId].uploadStatus = permanent ? "PURGED" : "SOFT_DELETED";
          authService.state.mediaFiles[mediaId].deletedAt = new Date(nowMs()).toISOString();
          authService.state.mediaFiles[mediaId].purgeAfterIso = removed.data?.recoverableUntil || "";
          authService.state.mediaFiles[mediaId].deletedBy = actorId;
          if (typeof authService._persist === "function") authService._persist();
        }
        return sendJson(
          res,
          removed.status,
          removed.ok ? removed.data : { error: removed.code, message: removed.message }
        );
      }

      if ((req.method === "GET" || req.method === "HEAD") && url.pathname.startsWith("/api/portal/media/")) {
        const mediaId = decodeURIComponent(url.pathname.replace("/api/portal/media/", ""));
        const dbRec = authService.state?.mediaFiles?.[mediaId] || null;
        if (dbRec?.deletedAt) {
          return sendJson(res, 404, { error: "MEDIA_NOT_FOUND", message: "فایل یافت نشد." });
        }
        const media = mediaStore.getMediaStreamInfo(mediaId);
        if (!media) {
          return sendJson(res, 404, { error: "MEDIA_NOT_FOUND", message: "فایل یافت نشد." });
        }
        const meta = media.meta || { visibility: "public", scopeId: "" };
        const effectiveMeta = {
          visibility: dbRec?.visibility || meta.visibility || "public",
          scopeId: dbRec?.scopeId || meta.scopeId || "",
          ownerUserId: dbRec?.uploaderUserId || meta.ownerUserId || "",
          roomId: dbRec?.roomId || meta.roomId || "",
          ticketId: dbRec?.ticketId || meta.ticketId || "",
        };
        const isRestricted =
          effectiveMeta.visibility === "ticket" ||
          effectiveMeta.visibility === "room" ||
          effectiveMeta.visibility === "private_owner" ||
          effectiveMeta.visibility === "request_attachment";
        if (isRestricted) {
          const accessSig = url.searchParams.get("access") || "";
          const expParam = url.searchParams.get("exp") || "";
          const actorParam = url.searchParams.get("actor") || "";
          const validSignedSig = mediaStore.verifyMediaQuery(mediaId, accessSig, expParam, actorParam);
          const signedAccessAllowed =
            validSignedSig &&
            ((effectiveMeta.visibility === "ticket" && !actorParam) ||
              (actorParam &&
                typeof authService.canActorStillAccessSignedMedia === "function" &&
                authService.canActorStillAccessSignedMedia({ actorScope: actorParam, meta: effectiveMeta })));

          if (!signedAccessAllowed) {
            const token = extractBearer(req);
            if (!token) {
              return sendJson(res, 403, { error: "MEDIA_ACCESS_DENIED", message: "دسترسی به این فایل خصوصی مجاز نیست." });
            }
            if (typeof authService.canAccessMediaRecord === "function") {
              const accessCheck = await authService.canAccessMediaRecord({ token, meta: effectiveMeta });
              if (!accessCheck.ok) {
                return sendJson(res, 403, { error: "MEDIA_ACCESS_DENIED", message: accessCheck.message || "دسترسی به این فایل مجاز نیست." });
              }
            }
          }
        }
        const cacheControl = isRestricted ? "private, no-store" : "public, max-age=86400";
        const total = media.sizeBytes;
        const safeDispositionName = encodeURIComponent(String(media.meta?.originalName || media.id));
        const inlineSafeMime = /^(image|audio|video)\//i.test(media.mimeType) || media.mimeType === "application/pdf";
        const dispositionHeader = `${inlineSafeMime ? "inline" : "attachment"}; filename*=UTF-8''${safeDispositionName}`;
        const etag = media.sha256 ? `"${media.sha256}"` : `"${total.toString(16)}-${Math.floor(media.mtimeMs || 0).toString(16)}"`;
        const commonHeaders = {
          "Content-Type": media.mimeType,
          "Accept-Ranges": "bytes",
          "Content-Disposition": dispositionHeader,
          "Cache-Control": cacheControl,
          "Connection": "keep-alive",
          "Vary": "Range",
          ETag: etag,
          "X-Content-Type-Options": "nosniff",
          "X-Accel-Buffering": "no",
        };

        const ifNoneMatch = req.headers["if-none-match"];
        if (!isRestricted && ifNoneMatch && String(ifNoneMatch).trim() === etag) {
          res.writeHead(304, { ETag: etag, "Cache-Control": cacheControl, "Accept-Ranges": "bytes" });
          return res.end();
        }

        const rangeHeader = req.headers.range;
        const ifRangeHeader = req.headers["if-range"];
        const ifRangeAllowsPartial = !ifRangeHeader || String(ifRangeHeader).trim() === etag;
        if (rangeHeader && ifRangeAllowsPartial) {
          const parsed = parseByteRangeHeader(rangeHeader, total);
          if (!parsed.ok) {
            res.writeHead(416, { "Content-Range": `bytes */${total}`, "Accept-Ranges": "bytes" });
            return res.end();
          }
          const { start, end } = parsed;
          res.writeHead(206, {
            ...commonHeaders,
            "Content-Range": `bytes ${start}-${end}/${total}`,
            "Content-Length": String(end - start + 1),
          });
          if (req.method === "HEAD") return res.end();
          const stream = fs.createReadStream(media.filePath, { start, end, highWaterMark: 256 * 1024 });
          req.on("close", () => {
            if (!stream.destroyed) stream.destroy();
          });
          stream.on("error", () => {
            if (!res.headersSent) {
              res.writeHead(500);
            }
            res.end();
          });
          return stream.pipe(res);
        }

        res.writeHead(200, {
          ...commonHeaders,
          "Content-Length": String(total),
        });
        if (req.method === "HEAD") return res.end();
        const stream = fs.createReadStream(media.filePath, { highWaterMark: 256 * 1024 });
        req.on("close", () => {
          if (!stream.destroyed) stream.destroy();
        });
        stream.on("error", () => {
          if (!res.headersSent) {
            res.writeHead(500);
          }
          res.end();
        });
        return stream.pipe(res);
      }

      if (req.method === "GET" && url.pathname === "/api/admin/chat/oversight") {
        const result = await authService.getAdminChatOversight({ token: extractBearer(req) });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "PATCH" && url.pathname.startsWith("/api/admin/chat/rooms/") && !url.pathname.endsWith("/bans")) {
        const roomId = decodeURIComponent(url.pathname.replace("/api/admin/chat/rooms/", ""));
        const body = await readJsonBody(req);
        const result = await authService.adminSetChatRoomStatus({
          token: extractBearer(req),
          roomId,
          active: Boolean(body.active),
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "POST" && url.pathname.startsWith("/api/admin/chat/rooms/") && url.pathname.endsWith("/bans")) {
        const roomId = decodeURIComponent(
          url.pathname.replace("/api/admin/chat/rooms/", "").replace(/\/bans$/, "")
        );
        const body = await readJsonBody(req);
        const result = await authService.adminUpsertChatBan({
          token: extractBearer(req),
          roomId,
          userId: body.userId,
          userName: body.userName || "",
          banned: Boolean(body.banned),
          muted: Boolean(body.muted),
          reason: body.reason || "",
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "DELETE" && url.pathname.startsWith("/api/admin/chat/messages/")) {
        const messageId = decodeURIComponent(url.pathname.replace("/api/admin/chat/messages/", ""));
        const result = await authService.adminDeleteChatMessage({
          token: extractBearer(req),
          messageId,
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "POST" && url.pathname === "/api/portal/group-productions") {
        const body = await readJsonBody(req);
        const result = await authService.submitGroupProduction({ token: extractBearer(req), ...body });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      // --- BARG-RIZAN & CLUB VIDEOS: SEARCH, SORTING, VIEWS, LIKES & COMMENTS ---
      // --- CENTRALIZED ISOLATED MEDIA MANAGEMENT & GALLERY APIs ---
      if (req.method === "GET" && url.pathname === "/api/portal/media/gallery") {
        const result = listCatalogMedia(authService, {
          auth: null,
          isAdminMode: false,
          moduleId: url.searchParams.get("module_id") || url.searchParams.get("moduleId") || "",
          sectionId: url.searchParams.get("section_id") || url.searchParams.get("sectionId") || "",
          subsectionId: url.searchParams.get("subsection_id") || url.searchParams.get("subsectionId") || "",
          mediaType: url.searchParams.get("media_type") || url.searchParams.get("mediaType") || "",
          q: url.searchParams.get("q") || "",
          sort: url.searchParams.get("sort") || "newest",
          page: Number(url.searchParams.get("page") || 1),
          pageSize: Number(url.searchParams.get("pageSize") || 30),
        });
        return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message });
      }
      if (req.method === "POST" && url.pathname === "/api/portal/media/catalog") {
        const auth = authService.verifyToken(extractBearer(req));
        if (!auth.ok) return sendJson(res, auth.status, { error: auth.code, message: auth.message });
        const body = await readJsonBody(req);
        const result = createCatalogMediaItem(authService, { auth, payload: body });
        return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message });
      }
      if (req.method === "GET" && url.pathname === "/api/admin/media/catalog/audit-logs") {
        const auth = authService.requireActiveAdmin(extractBearer(req), { allowWhenPasswordChangeRequired: false });
        if (!auth.ok) return sendJson(res, auth.status, { error: auth.code, message: auth.message });
        const result = getMediaAuditHistory(authService, {
          auth,
          mediaId: url.searchParams.get("media_id") || url.searchParams.get("mediaId") || "",
          sectionId: url.searchParams.get("section_id") || url.searchParams.get("sectionId") || "",
          limit: Number(url.searchParams.get("limit") || 100),
        });
        return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message });
      }
      if (req.method === "GET" && url.pathname === "/api/admin/media/catalog") {
        const auth = authService.requireActiveAdmin(extractBearer(req), { allowWhenPasswordChangeRequired: false });
        if (!auth.ok) return sendJson(res, auth.status, { error: auth.code, message: auth.message });
        const result = listCatalogMedia(authService, {
          auth,
          isAdminMode: true,
          moduleId: url.searchParams.get("module_id") || url.searchParams.get("moduleId") || "",
          sectionId: url.searchParams.get("section_id") || url.searchParams.get("sectionId") || "",
          subsectionId: url.searchParams.get("subsection_id") || url.searchParams.get("subsectionId") || "",
          status: url.searchParams.get("status") || "ALL",
          mediaType: url.searchParams.get("media_type") || url.searchParams.get("mediaType") || "",
          q: url.searchParams.get("q") || "",
          sort: url.searchParams.get("sort") || "newest",
          page: Number(url.searchParams.get("page") || 1),
          pageSize: Number(url.searchParams.get("pageSize") || 50),
        });
        return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message });
      }
      if (req.method === "POST" && url.pathname.startsWith("/api/admin/media/catalog/") && url.pathname.endsWith("/action")) {
        const auth = authService.requireActiveAdmin(extractBearer(req), { allowWhenPasswordChangeRequired: false });
        if (!auth.ok) return sendJson(res, auth.status, { error: auth.code, message: auth.message });
        const mediaId = decodeURIComponent(
          url.pathname.slice("/api/admin/media/catalog/".length).replace(/\/action$/, "")
        );
        const body = await readJsonBody(req);
        const result = moderateCatalogMediaItem(authService, {
          auth,
          mediaId,
          action: body.action,
          payload: body,
        });
        return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message });
      }

      // Server-side authoritative policy: Public Club (باشگاه عمومی) is always OPEN_FREE
      if (req.method === "GET" && url.pathname === "/api/portal/clubs/general-access") {
        return sendJson(res, 200, {
          clubId: "general",
          entitlementKey: "GENERAL_CLUB",
          tier: "OPEN_FREE",
          allowed: true,
          requiresRegistration: false,
          requiresApproval: false,
          requiresMembershipForm: false,
        });
      }

      if (req.method === "GET" && url.pathname === "/api/portal/barg-rizan/videos") {
        const guestId = String(req.headers["x-guest-id"] || url.searchParams.get("guestId") || "").trim();
        const result = await authService.listBargRizanVideos({
          token: extractBearer(req),
          guestId,
          sort: url.searchParams.get("sort") || "newest",
          page: Number(url.searchParams.get("page") || 1),
          pageSize: Number(url.searchParams.get("pageSize") || 20),
          videoType: url.searchParams.get("videoType") || "",
          q: url.searchParams.get("q") || "",
          scope: url.searchParams.get("scope") || "ALL",
          clubId: url.searchParams.get("clubId") || "",
          eventKey: url.searchParams.get("eventKey") || "",
          genreTag: url.searchParams.get("genreTag") || "",
          mediaType: url.searchParams.get("mediaType") || "",
          includeUnpublished: url.searchParams.get("includeUnpublished") === "true",
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message },
          nowMs()
        );
      }

      if (url.pathname.startsWith("/api/portal/barg-rizan/videos/")) {
        const segments = url.pathname
          .slice("/api/portal/barg-rizan/videos/".length)
          .split("/")
          .filter(Boolean)
          .map((s) => decodeURIComponent(s));
        const videoId = segments[0] || "";
        const sub = segments[1] || "";
        const commentId = segments[2] || "";
        const token = extractBearer(req);
        const headerGuestId = String(req.headers["x-guest-id"] || url.searchParams.get("guestId") || "").trim();
        const respond = (result) => sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message },
          nowMs()
        );

        if (req.method === "POST" && sub === "view" && segments.length === 2) {
          const body = await readJsonBody(req);
          return respond(await authService.recordBargRizanVideoView({
            token,
            guestId: String(body.guestId || headerGuestId || "").trim(),
            videoId,
            videoType: body.videoType || url.searchParams.get("videoType") || "",
            watchedMs: body.watchedMs,
            durationMs: body.durationMs,
            percentWatched: body.percentWatched,
          }));
        }

        if (req.method === "POST" && sub === "like" && segments.length === 2) {
          const body = await readJsonBody(req);
          return respond(await authService.toggleBargRizanVideoLike({
            token,
            guestId: String(body.guestId || headerGuestId || "").trim(),
            videoId,
            videoType: body.videoType || url.searchParams.get("videoType") || "",
            action: body.action || "toggle",
          }));
        }

        if (req.method === "POST" && sub === "save" && segments.length === 2) {
          const body = await readJsonBody(req);
          return respond(await authService.toggleBargRizanVideoSave({
            token,
            guestId: String(body.guestId || headerGuestId || "").trim(),
            videoId,
            videoType: body.videoType || url.searchParams.get("videoType") || "",
            action: body.action || "toggle",
          }));
        }

        if (req.method === "POST" && sub === "share" && segments.length === 2) {
          const body = await readJsonBody(req).catch(() => ({}));
          return respond(await authService.recordBargRizanVideoShare({
            videoId,
            videoType: body?.videoType || url.searchParams.get("videoType") || "",
          }));
        }

        if (req.method === "GET" && sub === "comments" && segments.length === 2) {
          return respond(await authService.listBargRizanVideoComments({
            token,
            guestId: headerGuestId,
            videoId,
            videoType: url.searchParams.get("videoType") || "",
          }));
        }

        if (req.method === "POST" && sub === "comments" && segments.length === 2) {
          const body = await readJsonBody(req);
          return respond(await authService.addBargRizanVideoComment({
            token,
            videoId,
            videoType: body.videoType || url.searchParams.get("videoType") || "",
            body: body.body || "",
            parentCommentId: body.parentCommentId || "",
          }));
        }

        if (req.method === "DELETE" && sub === "comments" && commentId && segments.length === 3) {
          return respond(await authService.deleteBargRizanVideoComment({
            token,
            videoId,
            videoType: url.searchParams.get("videoType") || "",
            commentId,
          }));
        }
      }

      // --- PORTAL CONFIG, SYNC, TICKETS, NOTIFICATIONS, STATS ---
      if (req.method === "GET" && url.pathname === "/api/portal/sync") {
        const bearer = extractBearer(req);
        const result = typeof authService.getPortalSync === "function"
          ? await authService.getPortalSync({ token: bearer })
          : { ok: false, status: 501, code: "NOT_IMPLEMENTED", message: "همگام‌سازی فعال نیست." };
        const cacheControl = bearer ? "private, no-cache, must-revalidate" : "public, max-age=15, must-revalidate";
        return sendJsonWithEtag(
          req,
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message },
          result.ok ? result.etag : "",
          cacheControl,
          nowMs()
        );
      }

      // --- SERVER-DRIVEN APP STRUCTURE (SDUI) ---
      if (req.method === "GET" && url.pathname === "/api/app/structure") {
        const bearer = extractBearer(req);
        const result = typeof authService.getPublicAppStructure === "function"
          ? await authService.getPublicAppStructure({ token: bearer })
          : { ok: false, status: 501, code: "NOT_IMPLEMENTED", message: "سرویس ساختار برنامه فعال نیست." };
        const cacheControl = bearer ? "private, no-cache, must-revalidate" : "public, max-age=30, must-revalidate";
        return sendJsonWithEtag(
          req,
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message },
          result.ok ? result.etag : "",
          cacheControl,
          nowMs()
        );
      }

      if (req.method === "GET" && url.pathname === "/api/admin/app-structure") {
        const result = typeof authService.getAdminAppStructure === "function"
          ? await authService.getAdminAppStructure({ token: extractBearer(req) })
          : { ok: false, status: 501, code: "NOT_IMPLEMENTED", message: "سرویس ساختار برنامه فعال نیست." };
        return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
      }

      if (req.method === "PUT" && url.pathname === "/api/admin/app-structure/draft") {
        const body = await readJsonBody(req);
        const result = await authService.saveAppStructureDraft({
          token: extractBearer(req),
          nodes: body?.nodes,
          featureFlags: body?.featureFlags || null,
        });
        return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
      }

      if (req.method === "POST" && url.pathname === "/api/admin/app-structure/nodes") {
        const body = await readJsonBody(req);
        const result = await authService.upsertAppStructureNode({
          token: extractBearer(req),
          node: body?.node && typeof body.node === "object" ? body.node : body,
        });
        return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
      }

      if (req.method === "DELETE" && url.pathname.startsWith("/api/admin/app-structure/nodes/")) {
        const nodeId = decodeURIComponent(url.pathname.replace("/api/admin/app-structure/nodes/", ""));
        const result = await authService.deleteAppStructureNode({
          token: extractBearer(req),
          nodeId,
        });
        return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
      }

      if (req.method === "POST" && url.pathname === "/api/admin/app-structure/publish") {
        const body = await readJsonBody(req);
        const result = await authService.publishAppStructure({
          token: extractBearer(req),
          note: body?.note || "",
        });
        return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
      }

      if (req.method === "POST" && url.pathname === "/api/admin/app-structure/rollback") {
        const body = await readJsonBody(req);
        const result = await authService.rollbackAppStructure({
          token: extractBearer(req),
          version: body?.version,
        });
        return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
      }

      // --- OUN BA MAN CAMPAIGN: COMMENTS, NEEDS, VIDEOS & ATOMIC PARTICIPATIONS ---
      if (req.method === "GET" && url.pathname === "/api/portal/oun-ba-man/state") {
        const result = await authService.getOunBaManState({ token: extractBearer(req) });
        return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
      }
      if (req.method === "GET" && url.pathname === "/api/portal/oun-ba-man/needs") {
        const query = Object.fromEntries(url.searchParams.entries());
        const result = await authService.listOunBaManNeeds({ token: extractBearer(req), query });
        return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
      }
      if (req.method === "GET" && url.pathname.startsWith("/api/portal/oun-ba-man/needs/")) {
        const needId = decodeURIComponent(url.pathname.slice("/api/portal/oun-ba-man/needs/".length));
        const incrementView = url.searchParams.get("trackView") !== "false";
        const result = await authService.getOunBaManNeedDetail({ token: extractBearer(req), needId, incrementView });
        return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
      }
      if (req.method === "POST" && url.pathname === "/api/portal/oun-ba-man/comments") {
        const body = await readJsonBody(req);
        const result = await authService.submitOunBaManComment({ token: extractBearer(req), payload: body });
        return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
      }
      if (req.method === "POST" && url.pathname === "/api/portal/oun-ba-man/participations") {
        const body = await readJsonBody(req);
        const result = await authService.submitOunBaManParticipation({ token: extractBearer(req), payload: body });
        return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
      }
      if (url.pathname.startsWith("/api/admin/oun-ba-man/comments/")) {
        const commentId = decodeURIComponent(url.pathname.slice("/api/admin/oun-ba-man/comments/".length));
        if (req.method === "PATCH") {
          const body = await readJsonBody(req);
          const result = await authService.moderateOunBaManComment({ token: extractBearer(req), commentId, payload: body });
          return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
        }
        if (req.method === "DELETE") {
          const result = await authService.deleteOunBaManComment({ token: extractBearer(req), commentId });
          return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
        }
      }
      if (req.method === "POST" && url.pathname === "/api/admin/oun-ba-man/needs") {
        const body = await readJsonBody(req);
        const result = await authService.upsertOunBaManNeed({ token: extractBearer(req), payload: body });
        return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
      }
      if (url.pathname.startsWith("/api/admin/oun-ba-man/needs/")) {
        const needId = decodeURIComponent(url.pathname.slice("/api/admin/oun-ba-man/needs/".length));
        if (req.method === "PATCH") {
          const body = await readJsonBody(req);
          const result = await authService.patchOunBaManNeed({ token: extractBearer(req), needId, payload: body });
          return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
        }
        if (req.method === "DELETE") {
          const archiveOnly = url.searchParams.get("archive") === "true";
          const result = await authService.deleteOunBaManNeed({ token: extractBearer(req), needId, archiveOnly });
          return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
        }
      }
      if (req.method === "POST" && url.pathname === "/api/admin/oun-ba-man/videos") {
        const body = await readJsonBody(req);
        const result = await authService.upsertOunBaManVideo({ token: extractBearer(req), payload: body });
        return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
      }
      if (url.pathname.startsWith("/api/admin/oun-ba-man/videos/")) {
        const videoId = decodeURIComponent(url.pathname.slice("/api/admin/oun-ba-man/videos/".length));
        if (req.method === "PATCH") {
          const body = await readJsonBody(req);
          const result = await authService.patchOunBaManVideo({ token: extractBearer(req), videoId, payload: body });
          return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
        }
        if (req.method === "DELETE") {
          const result = await authService.deleteOunBaManVideo({ token: extractBearer(req), videoId });
          return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
        }
      }
      if (req.method === "GET" && url.pathname === "/api/admin/oun-ba-man/participations") {
        const query = Object.fromEntries(url.searchParams.entries());
        const result = await authService.listOunBaManParticipations({
          token: extractBearer(req),
          needId: query.needId || "",
          videoId: query.videoId || "",
          status: query.status || "",
          query,
        });
        return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
      }
      if (url.pathname.startsWith("/api/admin/oun-ba-man/participations/")) {
        const participationId = decodeURIComponent(url.pathname.slice("/api/admin/oun-ba-man/participations/".length));
        if (req.method === "PATCH") {
          const body = await readJsonBody(req);
          const result = await authService.updateOunBaManParticipation({ token: extractBearer(req), participationId, payload: body });
          return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
        }
        if (req.method === "DELETE") {
          const result = await authService.deleteOunBaManParticipation({ token: extractBearer(req), participationId });
          return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
        }
      }
      if (req.method === "POST" && (url.pathname === "/api/portal/oun-ba-man/city-needs" || url.pathname === "/api/portal/city-needs")) {
        const body = await readJsonBody(req);
        const result = await authService.submitOunBaManCityNeed({
          token: extractBearer(req),
          payload: body,
          clientIp,
        });
        return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
      }
      if (req.method === "GET" && url.pathname === "/api/admin/oun-ba-man/city-needs") {
        const result = await authService.listOunBaManCityNeeds({
          token: extractBearer(req),
          status: url.searchParams.get("status") || "",
          sort: url.searchParams.get("sort") || "desc",
        });
        return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
      }
      if (url.pathname.startsWith("/api/admin/oun-ba-man/city-needs/")) {
        const needId = decodeURIComponent(url.pathname.slice("/api/admin/oun-ba-man/city-needs/".length));
        if (req.method === "PATCH") {
          const body = await readJsonBody(req);
          const result = await authService.updateOunBaManCityNeed({
            token: extractBearer(req),
            needId,
            payload: body,
          });
          return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
        }
      }

      // --- UNIFIED USER DATA AT A GLANCE HUB (STRICT OWNER / ADMIN ONLY, ZERO FINANCIAL DATA) ---
      if (req.method === "GET" && url.pathname === "/api/admin/user-data-hub/dashboard") {
        const result = await authService.getUserDataHubDashboard({
          token: extractBearer(req),
          timeframe: url.searchParams.get("timeframe") || "30d",
        });
        return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
      }
      if (req.method === "GET" && url.pathname === "/api/admin/user-data-hub/counters") {
        const result = await authService.getUserDataHubCounters({ token: extractBearer(req) });
        return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
      }
      if (req.method === "GET" && url.pathname === "/api/admin/user-data-hub/users") {
        const query = Object.fromEntries(url.searchParams.entries());
        const result = await authService.listUserDataHubUsers({ token: extractBearer(req), query });
        return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
      }
      if (req.method === "GET" && url.pathname.startsWith("/api/admin/user-data-hub/users/") && url.pathname.endsWith("/dossier/export/xlsx")) {
        const userId = decodeURIComponent(url.pathname.slice("/api/admin/user-data-hub/users/".length, -"/dossier/export/xlsx".length));
        const result = await authService.exportUserDataHubXlsx({
          token: extractBearer(req),
          scope: "DOSSIER",
          userId,
        });
        if (!result.ok) {
          return sendJson(res, result.status, { error: result.code, message: result.message }, nowMs());
        }
        res.writeHead(200, {
          "Content-Type": "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
          "Content-Disposition": `attachment; filename="${result.data.filename}"`,
          "Content-Length": String(result.data.buffer.length),
          "Cache-Control": "no-store",
        });
        res.end(result.data.buffer);
        return;
      }
      if (req.method === "GET" && url.pathname.startsWith("/api/admin/user-data-hub/users/") && url.pathname.endsWith("/dossier/export/pdf-data")) {
        const userId = decodeURIComponent(url.pathname.slice("/api/admin/user-data-hub/users/".length, -"/dossier/export/pdf-data".length));
        const result = await authService.getUserDataHubPdfData({
          token: extractBearer(req),
          scope: "DOSSIER",
          userId,
        });
        return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
      }
      if (req.method === "GET" && url.pathname.startsWith("/api/admin/user-data-hub/users/") && url.pathname.endsWith("/dossier")) {
        const userId = decodeURIComponent(url.pathname.slice("/api/admin/user-data-hub/users/".length, -"/dossier".length));
        const result = await authService.getUserDataHubDossier({ token: extractBearer(req), userId });
        return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
      }
      if (req.method === "GET" && url.pathname.startsWith("/api/admin/user-data-hub/sections/")) {
        const sectionKey = decodeURIComponent(url.pathname.slice("/api/admin/user-data-hub/sections/".length));
        const query = Object.fromEntries(url.searchParams.entries());
        const result = await authService.listUserDataHubSection({ token: extractBearer(req), sectionKey, query });
        return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
      }
      if (req.method === "GET" && url.pathname === "/api/admin/user-data-hub/export/xlsx") {
        const query = Object.fromEntries(url.searchParams.entries());
        const scope = query.scope || (query.sectionKey ? "SECTION" : "USERS");
        const result = await authService.exportUserDataHubXlsx({
          token: extractBearer(req),
          scope,
          sectionKey: query.sectionKey || "",
          userId: query.userId || "",
          query,
        });
        if (!result.ok) {
          return sendJson(res, result.status, { error: result.code, message: result.message }, nowMs());
        }
        if (query.format === "json") {
          return sendJson(res, 200, {
            filename: result.data.filename,
            sheetName: result.data.sheetName,
            count: result.data.count,
            base64: result.data.buffer.toString("base64"),
          }, nowMs());
        }
        res.writeHead(200, {
          "Content-Type": "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
          "Content-Disposition": `attachment; filename="${result.data.filename}"`,
          "Content-Length": String(result.data.buffer.length),
          "Cache-Control": "no-store",
        });
        res.end(result.data.buffer);
        return;
      }
      if (req.method === "GET" && url.pathname === "/api/admin/user-data-hub/export/pdf-data") {
        const query = Object.fromEntries(url.searchParams.entries());
        const scope = query.scope || (query.sectionKey ? "SECTION" : "USERS");
        const result = await authService.getUserDataHubPdfData({
          token: extractBearer(req),
          scope,
          sectionKey: query.sectionKey || "",
          userId: query.userId || "",
          query,
        });
        return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
      }
      if (req.method === "GET" && url.pathname === "/api/admin/user-data-hub/audit-logs") {
        const result = await authService.listUserDataHubAuditLogs({
          token: extractBearer(req),
          limit: url.searchParams.get("limit") || 100,
        });
        return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
      }

      if (req.method === "GET" && url.pathname === "/api/portal/config") {
        const result = await authService.getPortalConfig({ token: extractBearer(req) });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message },
          nowMs()
        );
      }

      if (req.method === "POST" && url.pathname === "/api/portal/config") {
        const body = await readJsonBody(req);
        const result = await authService.savePortalConfig({
          token: extractBearer(req),
          key: body.key,
          value: body.value,
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "GET" && url.pathname === "/api/app/update-status") {
        const installedVersionCode = url.searchParams.get("versionCode") || "0";
        const installedVersionName = url.searchParams.get("versionName") || "";
        const result = typeof authService.getAppUpdateStatus === "function"
          ? await authService.getAppUpdateStatus({ installedVersionCode, installedVersionName })
          : { ok: false, status: 501, code: "NOT_IMPLEMENTED", message: "سرویس بررسی نسخه فعال نیست." };
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message },
          nowMs()
        );
      }

      if (req.method === "POST" && url.pathname === "/api/admin/app-update") {
        const body = await readJsonBody(req);
        const result = typeof authService.saveAppUpdateConfig === "function"
          ? await authService.saveAppUpdateConfig({
              token: extractBearer(req),
              config: body?.config && typeof body.config === "object" ? body.config : body,
              confirmRollback: Boolean(body?.confirmRollback),
            })
          : { ok: false, status: 501, code: "NOT_IMPLEMENTED", message: "سرویس مدیریت به‌روزرسانی فعال نیست." };
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message },
          nowMs()
        );
      }

      if ((req.method === "GET" || req.method === "HEAD") && url.pathname === ATTACHED_VIDEO_ROUTE) {
        const videoPath = resolveAttachedUpdateVideoPath();
        if (!videoPath) {
          return sendJson(res, 404, { error: "NOT_FOUND", message: "ویدئوی پیوست یافت نشد." }, nowMs());
        }
        const stat = fs.statSync(videoPath);
        const fileSize = stat.size;
        const commonHeaders = {
          "Accept-Ranges": "bytes",
          "Content-Type": "video/mp4",
          "Cache-Control": "public, max-age=3600",
          "X-Accel-Buffering": "no",
        };
        const range = req.headers.range;
        if (range) {
          const parsed = parseByteRangeHeader(range, fileSize);
          if (!parsed.ok) {
            res.writeHead(416, { "Content-Range": `bytes */${fileSize}`, "Accept-Ranges": "bytes" });
            return res.end();
          }
          const { start, end } = parsed;
          res.writeHead(206, {
            ...commonHeaders,
            "Content-Range": `bytes ${start}-${end}/${fileSize}`,
            "Content-Length": String(end - start + 1),
          });
          if (req.method === "HEAD") return res.end();
          const stream = fs.createReadStream(videoPath, { start, end, highWaterMark: 256 * 1024 });
          req.on("close", () => {
            if (!stream.destroyed) stream.destroy();
          });
          return stream.pipe(res);
        }
        res.writeHead(200, {
          ...commonHeaders,
          "Content-Length": String(fileSize),
        });
        if (req.method === "HEAD") return res.end();
        const stream = fs.createReadStream(videoPath, { highWaterMark: 256 * 1024 });
        req.on("close", () => {
          if (!stream.destroyed) stream.destroy();
        });
        return stream.pipe(res);
      }

      if (req.method === "POST" && url.pathname === "/api/app/update-telemetry") {
        const body = await readJsonBody(req);
        const result = typeof authService.recordAppUpdateTelemetry === "function"
          ? await authService.recordAppUpdateTelemetry(body || {})
          : { ok: false, status: 501, code: "NOT_IMPLEMENTED", message: "سرویس گزارش به‌روزرسانی فعال نیست." };
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message },
          nowMs()
        );
      }

      if (req.method === "GET" && url.pathname === "/api/admin/app-update/center") {
        const result = typeof authService.getAppUpdateCenterState === "function"
          ? await authService.getAppUpdateCenterState({ token: extractBearer(req) })
          : { ok: false, status: 501, code: "NOT_IMPLEMENTED", message: "سرویس مرکز به‌روزرسانی فعال نیست." };
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message },
          nowMs()
        );
      }

      if (req.method === "POST" && url.pathname === "/api/admin/app-update/draft") {
        const body = await readJsonBody(req);
        const result = typeof authService.saveAppUpdateDraft === "function"
          ? await authService.saveAppUpdateDraft({
              token: extractBearer(req),
              draft: body?.draft && typeof body.draft === "object" ? body.draft : body,
            })
          : { ok: false, status: 501, code: "NOT_IMPLEMENTED", message: "سرویس پیش‌نویس به‌روزرسانی فعال نیست." };
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message },
          nowMs()
        );
      }

      if (req.method === "POST" && url.pathname === "/api/admin/app-update/publish") {
        const body = await readJsonBody(req);
        const result = typeof authService.publishAppUpdateConfig === "function"
          ? await authService.publishAppUpdateConfig({
              token: extractBearer(req),
              config: body?.config && typeof body.config === "object" ? body.config : undefined,
              confirmRollback: Boolean(body?.confirmRollback),
            })
          : { ok: false, status: 501, code: "NOT_IMPLEMENTED", message: "سرویس انتشار تنظیمات فعال نیست." };
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message },
          nowMs()
        );
      }

      if (req.method === "POST" && url.pathname === "/api/admin/app-update/start") {
        const body = await readJsonBody(req);
        const result = typeof authService.startAppUpdateRollout === "function"
          ? await authService.startAppUpdateRollout({
              token: extractBearer(req),
              confirmStart: Boolean(body?.confirmStart),
              confirmRollback: Boolean(body?.confirmRollback),
              scheduleMode: body?.scheduleMode || "",
              scheduledAtEpochMs: Number(body?.scheduledAtEpochMs || 0) || 0,
              fromDraft: body?.fromDraft !== false,
            })
          : { ok: false, status: 501, code: "NOT_IMPLEMENTED", message: "سرویس شروع به‌روزرسانی فعال نیست." };
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message },
          nowMs()
        );
      }

      if (req.method === "POST" && url.pathname === "/api/admin/app-update/pause") {
        const result = typeof authService.pauseAppUpdateRollout === "function"
          ? await authService.pauseAppUpdateRollout({ token: extractBearer(req) })
          : { ok: false, status: 501, code: "NOT_IMPLEMENTED", message: "سرویس توقف موقت فعال نیست." };
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message },
          nowMs()
        );
      }

      if (req.method === "POST" && url.pathname === "/api/admin/app-update/cancel") {
        const body = await readJsonBody(req).catch(() => ({}));
        const result = typeof authService.cancelAppUpdateRollout === "function"
          ? await authService.cancelAppUpdateRollout({
              token: extractBearer(req),
              restoreNormal: body?.restoreNormal !== false,
            })
          : { ok: false, status: 501, code: "NOT_IMPLEMENTED", message: "سرویس لغو به‌روزرسانی فعال نیست." };
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message },
          nowMs()
        );
      }

      if (req.method === "POST" && url.pathname === "/api/admin/app-update/rollback") {
        const body = await readJsonBody(req);
        const result = typeof authService.rollbackAppUpdateVersion === "function"
          ? await authService.rollbackAppUpdateVersion({
              token: extractBearer(req),
              versionCode: body?.versionCode || 0,
              versionName: body?.versionName || "",
              confirmRollback: Boolean(body?.confirmRollback),
            })
          : { ok: false, status: 501, code: "NOT_IMPLEMENTED", message: "سرویس بازگشت نسخه فعال نیست." };
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message },
          nowMs()
        );
      }

      // === Central MOK Release Repository APIs (Public Client + RBAC Admin) ===
      if (req.method === "GET" && url.pathname === "/api/app/releases/latest") {
        const installedVersionCode = url.searchParams.get("versionCode") || "0";
        const installedVersionName = url.searchParams.get("versionName") || "";
        const statusRes = authService.getAppUpdateStatus({ installedVersionCode, installedVersionName });
        const snap = releaseRepo.getRepositorySnapshot();
        const activeManifest = snap.activeRelease ? releaseRepo.toPublicManifest(snap.activeRelease) : null;
        return sendJson(
          res,
          200,
          {
            ...statusRes.data,
            manifest: activeManifest,
          },
          nowMs()
        );
      }

      const publicManifestMatch = req.method === "GET" && /^\/api\/app\/releases\/([A-Za-z0-9._-]+)\/manifest$/.exec(url.pathname);
      if (publicManifestMatch) {
        const m = releaseRepo.readManifest(decodeURIComponent(publicManifestMatch[1]));
        if (!m || m.storageArea !== "releases") {
          return sendJson(res, 404, { error: "RELEASE_NOT_FOUND", message: "نسخه منتشرشده یافت نشد." }, nowMs());
        }
        return sendJson(res, 200, { manifest: releaseRepo.toPublicManifest(m), serverNowMs: nowMs() }, nowMs());
      }

      const publicDownloadMatch = (req.method === "GET" || req.method === "HEAD") && /^\/api\/app\/releases\/([A-Za-z0-9._-]+)\/download$/.exec(url.pathname);
      if (publicDownloadMatch) {
        const art = releaseRepo.getPublishedArtifactForDownload(decodeURIComponent(publicDownloadMatch[1]));
        if (!art.ok) {
          return sendJson(res, art.status, { error: art.code, message: art.message }, nowMs());
        }
        const stat = fs.statSync(art.filePath);
        const fileSize = stat.size;
        const safeDlName = String(art.manifest.originalFileName || art.manifest.storedFileName).replace(/[^A-Za-z0-9._-]/g, "_");
        const commonHeaders = {
          "Content-Type": art.contentType,
          "Content-Disposition": `attachment; filename="${safeDlName}"`,
          "Accept-Ranges": "bytes",
          "X-Content-SHA256": String(art.manifest.sha256 || ""),
          "X-Content-Type-Options": "nosniff",
          "Cache-Control": "private, max-age=300",
          "X-Accel-Buffering": "no",
        };
        const range = req.headers.range;
        if (range) {
          const parsed = parseByteRangeHeader(range, fileSize);
          if (!parsed.ok) {
            res.writeHead(416, { "Content-Range": `bytes */${fileSize}`, "Accept-Ranges": "bytes" });
            return res.end();
          }
          const { start, end } = parsed;
          res.writeHead(206, {
            ...commonHeaders,
            "Content-Range": `bytes ${start}-${end}/${fileSize}`,
            "Content-Length": String(end - start + 1),
          });
          if (req.method === "HEAD") return res.end();
          const stream = fs.createReadStream(art.filePath, { start, end, highWaterMark: 256 * 1024 });
          req.on("close", () => {
            if (!stream.destroyed) stream.destroy();
          });
          return stream.pipe(res);
        }
        res.writeHead(200, { ...commonHeaders, "Content-Length": String(fileSize) });
        if (req.method === "HEAD") return res.end();
        const stream = fs.createReadStream(art.filePath, { highWaterMark: 256 * 1024 });
        req.on("close", () => {
          if (!stream.destroyed) stream.destroy();
        });
        return stream.pipe(res);
      }

      if (req.method === "GET" && url.pathname === "/api/admin/app-update/releases") {
        const auth = authService._requireAppUpdateAdmin(extractBearer(req));
        if (!auth.ok) return sendJson(res, auth.status, { error: auth.code, message: auth.message }, nowMs());
        return sendJson(res, 200, { repository: releaseRepo.getRepositorySnapshot(), serverNowMs: nowMs() }, nowMs());
      }

      if (req.method === "POST" && url.pathname === "/api/admin/app-update/releases/upload/init") {
        const auth = authService._requireAppUpdateAdmin(extractBearer(req));
        if (!auth.ok) return sendJson(res, auth.status, { error: auth.code, message: auth.message }, nowMs());
        const body = await readJsonBody(req);
        const actor = auth.admin.displayName || auth.admin.username || auth.admin.phone || "";
        const initRes = releaseRepo.initChunkedUpload({ ...body, uploadedBy: actor });
        return sendJson(res, initRes.status, initRes.ok ? initRes.data : { error: initRes.code, message: initRes.message }, nowMs());
      }

      const relChunkMatch = req.method === "POST" && /^\/api\/admin\/app-update\/releases\/upload\/([A-Za-z0-9._-]+)\/chunk$/.exec(url.pathname);
      if (relChunkMatch) {
        const auth = authService._requireAppUpdateAdmin(extractBearer(req));
        if (!auth.ok) return sendJson(res, auth.status, { error: auth.code, message: auth.message }, nowMs());
        const chunkBuf = await readRawBody(req, RELEASE_CHUNK_MAX_BYTES);
        const cRes = releaseRepo.appendUploadChunk(decodeURIComponent(relChunkMatch[1]), chunkBuf);
        return sendJson(res, cRes.status, cRes.ok ? cRes.data : { error: cRes.code, message: cRes.message }, nowMs());
      }

      const relCompleteMatch = req.method === "POST" && /^\/api\/admin\/app-update\/releases\/upload\/([A-Za-z0-9._-]+)\/complete$/.exec(url.pathname);
      if (relCompleteMatch) {
        const auth = authService._requireAppUpdateAdmin(extractBearer(req));
        if (!auth.ok) return sendJson(res, auth.status, { error: auth.code, message: auth.message }, nowMs());
        const body = await readJsonBody(req).catch(() => ({}));
        const actor = auth.admin.displayName || auth.admin.username || auth.admin.phone || "";
        const compRes = releaseRepo.completeChunkedUpload(decodeURIComponent(relCompleteMatch[1]), {
          expectedSha256: body?.expectedSha256 || "",
          uploadedBy: actor,
        });
        if (compRes.ok) {
          authService._recordAuditLog({
            actorUsername: auth.admin.username,
            actorRole: auth.admin.role,
            action: "STAGE_APP_RELEASE",
            targetType: "release_repo",
            targetId: compRes.data.manifest.releaseId,
            summary: `بارگذاری نسخه ${compRes.data.manifest.versionName || compRes.data.manifest.versionCode} در فضای انتظار (staging) بدون فعال‌سازی برای کاربران`,
          });
          authService._persist();
        }
        return sendJson(res, compRes.status, compRes.ok ? { ...compRes.data, repository: releaseRepo.getRepositorySnapshot() } : { error: compRes.code, message: compRes.message }, nowMs());
      }

      if (req.method === "POST" && url.pathname === "/api/admin/app-update/releases/upload") {
        const auth = authService._requireAppUpdateAdmin(extractBearer(req));
        if (!auth.ok) return sendJson(res, auth.status, { error: auth.code, message: auth.message }, nowMs());
        const body = await readRawBody(req, 50 * 1024 * 1024);
        const actor = auth.admin.displayName || auth.admin.username || auth.admin.phone || "";
        const stageRes = releaseRepo.stageReleaseBuffer({
          buffer: body,
          fileName: req.headers["x-release-filename"] || url.searchParams.get("fileName") || "mok-release.apk",
          versionCode: req.headers["x-release-version-code"] || url.searchParams.get("versionCode") || "0",
          versionName: decodeURIComponent(String(req.headers["x-release-version-name"] || url.searchParams.get("versionName") || "")),
          minSupportedVersionCode: req.headers["x-release-min-code"] || url.searchParams.get("minSupportedVersionCode") || "0",
          updateMode: req.headers["x-release-mode"] || url.searchParams.get("updateMode") || "OPTIONAL",
          expectedSha256: req.headers["x-release-sha256"] || url.searchParams.get("expectedSha256") || "",
          releaseNotes: decodeURIComponent(String(req.headers["x-release-notes"] || url.searchParams.get("releaseNotes") || "")),
          uploadedBy: actor,
        });
        if (stageRes.ok) {
          authService._recordAuditLog({
            actorUsername: auth.admin.username,
            actorRole: auth.admin.role,
            action: "STAGE_APP_RELEASE",
            targetType: "release_repo",
            targetId: stageRes.data.manifest.releaseId,
            summary: `بارگذاری نسخه ${stageRes.data.manifest.versionName || stageRes.data.manifest.versionCode} در فضای انتظار (staging)`,
          });
          authService._persist();
        }
        return sendJson(res, stageRes.status, stageRes.ok ? { ...stageRes.data, repository: releaseRepo.getRepositorySnapshot() } : { error: stageRes.code, message: stageRes.message }, nowMs());
      }

      const relVerifyMatch = req.method === "POST" && /^\/api\/admin\/app-update\/releases\/([A-Za-z0-9._-]+)\/verify$/.exec(url.pathname);
      if (relVerifyMatch) {
        const auth = authService._requireAppUpdateAdmin(extractBearer(req));
        if (!auth.ok) return sendJson(res, auth.status, { error: auth.code, message: auth.message }, nowMs());
        const vRes = releaseRepo.verifyRelease(decodeURIComponent(relVerifyMatch[1]));
        return sendJson(res, vRes.status, vRes.ok ? { ...vRes.data, repository: releaseRepo.getRepositorySnapshot() } : { error: vRes.code, message: vRes.message }, nowMs());
      }

      const relPromoteMatch = req.method === "POST" && /^\/api\/admin\/app-update\/releases\/([A-Za-z0-9._-]+)\/promote$/.exec(url.pathname);
      if (relPromoteMatch) {
        const token = extractBearer(req);
        const auth = authService._requireAppUpdateAdmin(token);
        if (!auth.ok) return sendJson(res, auth.status, { error: auth.code, message: auth.message }, nowMs());
        const body = await readJsonBody(req).catch(() => ({}));
        if (body?.confirmPublish !== true) {
          return sendJson(res, 409, { error: "PUBLISH_CONFIRMATION_REQUIRED", message: "برای انتشار رسمی نسخه جدید، تأیید نهایی مدیر الزامی است." }, nowMs());
        }
        const prevCfg = authService._buildNormalizedAppUpdateConfig();
        const actor = auth.admin.displayName || auth.admin.username || auth.admin.phone || "";
        const prevActive = releaseRepo.getRepositorySnapshot().activeRelease;
        const pRes = releaseRepo.promoteRelease(decodeURIComponent(relPromoteMatch[1]), {
          actor,
          previousConfig: prevCfg,
          previousReleaseId: prevActive?.releaseId || "",
        });
        if (!pRes.ok) return sendJson(res, pRes.status, { error: pRes.code, message: pRes.message }, nowMs());
        const m = pRes.data.manifest;
        // Connect promoted release directly to Update Center draft + publish/start
        const draftPayload = {
          ...(prevCfg.draft || {}),
          latestVersionCode: m.versionCode,
          latestVersionName: m.versionName,
          minSupportedVersionCode: body?.minSupportedVersionCode ?? m.minSupportedVersionCode ?? 0,
          minSupportedVersionName: body?.minSupportedVersionName ?? m.minSupportedVersionName ?? "",
          updateMode: body?.updateMode || m.updateMode || "OPTIONAL",
          releaseNotes: body?.releaseNotes ?? m.releaseNotes ?? "",
          downloadUrl: m.downloadPath,
          scheduleMode: body?.scheduleMode || "IMMEDIATE",
          scheduledAtEpochMs: Number(body?.scheduledAtEpochMs || 0) || 0,
        };
        authService.saveAppUpdateDraft({ token, draft: draftPayload });
        const startRes = authService.startAppUpdateRollout({
          token,
          confirmStart: true,
          confirmRollback: Boolean(body?.confirmRollback),
          scheduleMode: draftPayload.scheduleMode,
          scheduledAtEpochMs: draftPayload.scheduledAtEpochMs,
          fromDraft: true,
        });
        if (!startRes.ok) {
          return sendJson(res, startRes.status, { error: startRes.code, message: startRes.message, manifest: m }, nowMs());
        }
        authService._recordAuditLog({
          actorUsername: auth.admin.username,
          actorRole: auth.admin.role,
          action: "PROMOTE_APP_RELEASE",
          targetType: "release_repo",
          targetId: m.releaseId,
          summary: `انتشار رسمی نسخه ${m.versionName || m.versionCode} از مخزن مرکزی سرور (پشتیبان: ${pRes.data.backup.backupId})`,
        });
        authService._persist();
        return sendJson(res, 200, { manifest: m, backup: pRes.data.backup, center: startRes.data, repository: releaseRepo.getRepositorySnapshot() }, nowMs());
      }

      const relRollbackMatch = req.method === "POST" && /^\/api\/admin\/app-update\/releases\/([A-Za-z0-9._-]+)\/rollback$/.exec(url.pathname);
      if (relRollbackMatch) {
        const token = extractBearer(req);
        const auth = authService._requireAppUpdateAdmin(token);
        if (!auth.ok) return sendJson(res, auth.status, { error: auth.code, message: auth.message }, nowMs());
        const body = await readJsonBody(req).catch(() => ({}));
        if (body?.confirmRollback !== true) {
          return sendJson(res, 409, { error: "ROLLBACK_CONFIRMATION_REQUIRED", message: "برای بازگشت به نسخه سالم قبلی، تأیید صریح مدیر الزامی است." }, nowMs());
        }
        const prevCfg = authService._buildNormalizedAppUpdateConfig();
        const actor = auth.admin.displayName || auth.admin.username || auth.admin.phone || "";
        const prevActive = releaseRepo.getRepositorySnapshot().activeRelease;
        const pRes = releaseRepo.promoteRelease(decodeURIComponent(relRollbackMatch[1]), {
          actor,
          previousConfig: prevCfg,
          previousReleaseId: prevActive?.releaseId || "",
        });
        if (!pRes.ok) return sendJson(res, pRes.status, { error: pRes.code, message: pRes.message }, nowMs());
        const m = pRes.data.manifest;
        authService.saveAppUpdateDraft({
          token,
          draft: {
            ...(prevCfg.draft || {}),
            latestVersionCode: m.versionCode,
            latestVersionName: m.versionName,
            minSupportedVersionCode: m.minSupportedVersionCode,
            updateMode: m.updateMode,
            releaseNotes: m.releaseNotes,
            downloadUrl: m.downloadPath,
          },
        });
        const startRes = authService.startAppUpdateRollout({
          token,
          confirmStart: true,
          confirmRollback: true,
          scheduleMode: "IMMEDIATE",
          fromDraft: true,
        });
        authService._recordAuditLog({
          actorUsername: auth.admin.username,
          actorRole: auth.admin.role,
          action: "ROLLBACK_CENTRAL_RELEASE",
          targetType: "release_repo",
          targetId: m.releaseId,
          summary: `بازگشت اضطراری مخزن مرکزی به نسخه سالم ${m.versionName || m.versionCode}`,
        });
        authService._persist();
        return sendJson(res, 200, { manifest: m, backup: pRes.data.backup, center: startRes.ok ? startRes.data : null, repository: releaseRepo.getRepositorySnapshot() }, nowMs());
      }

      const relDeleteMatch = req.method === "DELETE" && /^\/api\/admin\/app-update\/releases\/([A-Za-z0-9._-]+)$/.exec(url.pathname);
      if (relDeleteMatch) {
        const auth = authService._requireAppUpdateAdmin(extractBearer(req));
        if (!auth.ok) return sendJson(res, auth.status, { error: auth.code, message: auth.message }, nowMs());
        const dRes = releaseRepo.deleteStagedRelease(decodeURIComponent(relDeleteMatch[1]));
        if (dRes.ok) {
          authService._recordAuditLog({
            actorUsername: auth.admin.username,
            actorRole: auth.admin.role,
            action: "DELETE_STAGED_RELEASE",
            targetType: "release_repo",
            targetId: dRes.data.deletedReleaseId,
            summary: "حذف فایل نسخه در انتظار تأیید از مخزن سرور",
          });
          authService._persist();
        }
        return sendJson(res, dRes.status, dRes.ok ? { ...dRes.data, repository: releaseRepo.getRepositorySnapshot() } : { error: dRes.code, message: dRes.message }, nowMs());
      }

      if (req.method === "GET" && url.pathname === "/api/portal/tickets") {
        const result = await authService.listSupportTickets({ token: extractBearer(req) });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "POST" && url.pathname === "/api/portal/tickets") {
        const body = await readJsonBody(req);
        const result = await authService.createSupportTicket({ token: extractBearer(req), ...body });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "POST" && url.pathname.startsWith("/api/portal/tickets/") && url.pathname.endsWith("/voice")) {
        const ticketId = decodeURIComponent(
          url.pathname.replace("/api/portal/tickets/", "").replace(/\/voice$/, "")
        );
        const access = await authService.canAccessSupportTicket({
          token: extractBearer(req),
          ticketId,
        });
        if (!access.ok) {
          return sendJson(res, access.status, { error: access.code, message: access.message });
        }
        const actorId = access.data?.auth?.audience === "user"
          ? (access.data?.auth?.user?.userId || access.data?.auth?.user?.id || "")
          : `admin:${access.data?.auth?.admin?.username || ""}`;
        const body = await readJsonBody(req, 15 * 1024 * 1024);
        const mime = String(body.mimeType || "audio/mp4").trim().toLowerCase();
        if (!mime.startsWith("audio/")) {
          return sendJson(res, 400, { error: "INVALID_AUDIO_MIME", message: "تنها فایل صوتی مجاز است." });
        }
        const saved = mediaStore.saveBase64Media({
          fileName: body.fileName || "support_voice.m4a",
          mimeType: mime,
          base64Data: body.base64Data,
          folder: "support_voice",
          visibility: "ticket",
          scopeId: ticketId,
          ownerUserId: actorId,
        });
        if (saved.ok && saved.data && typeof authService.registerMediaRecord === "function") {
          authService.registerMediaRecord({
            mediaData: saved.data,
            uploaderUserId: actorId,
            visibility: "ticket",
            scopeId: ticketId,
            ticketId,
          });
        }
        return sendJson(
          res,
          saved.status,
          saved.ok
            ? { ...saved.data, rawUrl: saved.data.url, url: saved.data.signedUrl }
            : { error: saved.code, message: saved.message }
        );
      }

      if (req.method === "POST" && url.pathname.startsWith("/api/portal/tickets/") && url.pathname.endsWith("/messages")) {
        const ticketId = decodeURIComponent(
          url.pathname.replace("/api/portal/tickets/", "").replace(/\/messages$/, "")
        );
        const body = await readJsonBody(req);
        const result = await authService.replySupportTicket({
          token: extractBearer(req),
          ticketId,
          body: body.body,
          messageType: body.messageType,
          audioUrl: body.audioUrl,
          audioFileName: body.audioFileName,
          audioMime: body.audioMime,
          audioSizeBytes: body.audioSizeBytes,
          durationSec: body.durationSec,
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "GET" && url.pathname === "/api/admin/tickets") {
        const query = Object.fromEntries(url.searchParams.entries());
        const result = await authService.listAdminTickets({
          token: extractBearer(req),
          query,
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "GET" && url.pathname.startsWith("/api/admin/tickets/")) {
        const ticketId = decodeURIComponent(url.pathname.replace("/api/admin/tickets/", ""));
        const result = await authService.getAdminTicketDetail({
          token: extractBearer(req),
          ticketId,
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "POST" && url.pathname.startsWith("/api/admin/tickets/") && url.pathname.endsWith("/internal-notes")) {
        const ticketId = decodeURIComponent(
          url.pathname.replace("/api/admin/tickets/", "").replace(/\/internal-notes$/, "")
        );
        const body = await readJsonBody(req);
        const result = await authService.addTicketInternalNote({
          token: extractBearer(req),
          ticketId,
          note: body.note,
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "PATCH" && url.pathname.startsWith("/api/admin/tickets/") && url.pathname.endsWith("/status")) {
        const ticketId = decodeURIComponent(
          url.pathname.replace("/api/admin/tickets/", "").replace(/\/status$/, "")
        );
        const body = await readJsonBody(req);
        const result = await authService.updateSupportTicketStatus({
          token: extractBearer(req),
          ticketId,
          status: body.status,
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "PATCH" && url.pathname.startsWith("/api/admin/tickets/")) {
        const ticketId = decodeURIComponent(url.pathname.replace("/api/admin/tickets/", ""));
        const body = await readJsonBody(req);
        const result = await authService.updateAdminTicket({
          token: extractBearer(req),
          ticketId,
          status: body.status,
          priority: body.priority,
          assignedAdminUsername: body.assignedAdminUsername,
          subject: body.subject,
          category: body.category,
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "DELETE" && url.pathname.startsWith("/api/admin/tickets/")) {
        const rawSegment = url.pathname.slice("/api/admin/tickets/".length);
        if (!rawSegment || rawSegment.includes("/")) {
          return sendJson(res, 400, { error: "INVALID_TICKET_ID", message: "شناسه تیکت معتبر نیست." });
        }
        let ticketId;
        try {
          ticketId = decodeURIComponent(rawSegment);
        } catch {
          return sendJson(res, 400, { error: "INVALID_TICKET_ID", message: "شناسه تیکت معتبر نیست." });
        }
        const result = await authService.deleteAdminTicket({
          token: extractBearer(req),
          ticketId,
          mediaStore,
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "POST" && url.pathname === "/api/portal/push-tokens") {
        const body = await readJsonBody(req);
        const result = await authService.registerPushToken({
          token: extractBearer(req),
          deviceToken: body.deviceToken,
          platform: body.platform,
          deviceId: body.deviceId,
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "DELETE" && url.pathname === "/api/portal/push-tokens") {
        const body = await readJsonBody(req).catch(() => ({}));
        const result = await authService.unregisterPushToken({
          token: extractBearer(req),
          deviceToken: body.deviceToken || url.searchParams.get("deviceToken") || "",
          deviceId: body.deviceId || url.searchParams.get("deviceId") || "",
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "GET" && url.pathname === "/api/portal/notifications") {
        const limit = Number(url.searchParams.get("limit") || 50);
        const offset = Number(url.searchParams.get("offset") || 0);
        const result = await authService.listNotifications({
          token: extractBearer(req),
          limit,
          offset,
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "POST" && url.pathname === "/api/admin/notifications/preview-audience") {
        const body = await readJsonBody(req);
        const result = await authService.previewNotificationAudience({
          token: extractBearer(req),
          ...body,
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "GET" && url.pathname === "/api/admin/notifications/history") {
        const limit = Number(url.searchParams.get("limit") || 50);
        const result = await authService.listNotificationDeliveryHistory({
          token: extractBearer(req),
          limit,
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "POST" && url.pathname === "/api/admin/notifications") {
        const body = await readJsonBody(req);
        const result = await authService.sendNotification({ token: extractBearer(req), ...body });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "PATCH" && url.pathname.startsWith("/api/admin/notifications/")) {
        const notificationId = decodeURIComponent(url.pathname.replace("/api/admin/notifications/", ""));
        const body = await readJsonBody(req);
        const result = await authService.updateNotification({
          token: extractBearer(req),
          notificationId,
          ...body,
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "DELETE" && url.pathname.startsWith("/api/admin/notifications/")) {
        const rawSegment = url.pathname.slice("/api/admin/notifications/".length);
        if (!rawSegment || rawSegment.includes("/")) {
          return sendJson(res, 400, { error: "INVALID_NOTIFICATION_ID", message: "شناسه اعلان معتبر نیست." });
        }
        let notificationId;
        try {
          notificationId = decodeURIComponent(rawSegment);
        } catch {
          return sendJson(res, 400, { error: "INVALID_NOTIFICATION_ID", message: "شناسه اعلان معتبر نیست." });
        }
        const result = await authService.deleteNotification({
          token: extractBearer(req),
          notificationId,
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "POST" && url.pathname === "/api/portal/notifications/read-all") {
        const result = await authService.markAllNotificationsRead({
          token: extractBearer(req),
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "PATCH" && url.pathname.startsWith("/api/portal/notifications/") && url.pathname.endsWith("/read")) {
        const notificationId = decodeURIComponent(
          url.pathname.replace("/api/portal/notifications/", "").replace(/\/read$/, "")
        );
        const result = await authService.markNotificationRead({
          token: extractBearer(req),
          notificationId,
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "GET" && url.pathname === "/api/admin/stats") {
        const result = await authService.getAdminStats({ token: extractBearer(req) });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "POST" && url.pathname.startsWith("/api/portal/cms/")) {
        const collection = url.pathname.replace("/api/portal/cms/", "");
        const body = await readJsonBody(req);
        const result = await authService.upsertCmsItem({
          token: extractBearer(req),
          collection,
          item: body,
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "DELETE" && url.pathname.startsWith("/api/portal/cms/")) {
        const rest = url.pathname.replace("/api/portal/cms/", "").split("/");
        const collection = rest[0] || "";
        const id = decodeURIComponent(rest[1] || "");
        if (typeof authService.deleteCmsItem !== "function") {
          return sendJson(res, 501, { error: "NOT_IMPLEMENTED" });
        }
        const result = await authService.deleteCmsItem({
          token: extractBearer(req),
          collection,
          id,
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      // --- SECTION 2: PASSWORDLESS IDENTITY-BASED ACCOUNT RECOVERY ROUTES ---
      if (req.method === "POST" && url.pathname === "/api/auth/recovery/verify-identity") {
        const body = await readJsonBody(req);
        const result = await authService.verifyIdentityRecovery({
          phone: body.phone,
          fullName: body.fullName,
          newPassword: body.newPassword,
          confirmPassword: body.confirmPassword,
          stepUpFullName: body.stepUpFullName,
          deviceHint: body.deviceHint || req.headers["user-agent"] || "",
          clientIp,
        });
        return sendJson(
          res,
          result.status,
          result.ok
            ? result.data
            : {
                error: result.code,
                message: result.message,
                requiresStepUp: Boolean(result.requiresStepUp),
                challengeType: result.challengeType || "",
                retryAfterSeconds: result.retryAfterSeconds || 0,
              }
        );
      }

      if (req.method === "POST" && url.pathname === "/api/auth/recovery/identity-change-request") {
        const body = await readJsonBody(req);
        const result = await authService.submitIdentityChangeRequest({
          oldPhone: body.oldPhone,
          newPhone: body.newPhone,
          firstName: body.firstName,
          lastName: body.lastName,
          reason: body.reason,
          note: body.note,
          clientIp,
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "GET" && url.pathname === "/api/admin/recovery/identity-change-requests") {
        const status = url.searchParams.get("status") || "";
        const result = await authService.listIdentityChangeRequests({
          token: extractBearer(req),
          status,
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "PATCH" && url.pathname.startsWith("/api/admin/recovery/identity-change-requests/")) {
        const requestId = decodeURIComponent(
          url.pathname.replace("/api/admin/recovery/identity-change-requests/", "")
        );
        const body = await readJsonBody(req);
        const result = await authService.reviewIdentityChangeRequest({
          token: extractBearer(req),
          requestId,
          status: body.status,
          adminNote: body.adminNote,
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "GET" && url.pathname === "/api/admin/recovery/audit-logs") {
        const limit = Number(url.searchParams.get("limit") || 100);
        const result = await authService.listRecoveryAuditLogs({
          token: extractBearer(req),
          limit,
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      // --- SECTION 3: INDEPENDENT SECTION MEMBERSHIP APPROVAL ROUTES ---
      if (req.method === "GET" && url.pathname === "/api/portal/section-memberships") {
        const result = await authService.listSectionMemberships({
          token: extractBearer(req),
          sectionType: url.searchParams.get("sectionType") || "",
          sectionId: url.searchParams.get("sectionId") || "",
          status: url.searchParams.get("status") || "",
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "POST" && url.pathname === "/api/portal/section-memberships") {
        const body = await readJsonBody(req);
        const result = await authService.requestSectionMembership({
          token: extractBearer(req),
          sectionType: body.sectionType,
          sectionId: body.sectionId,
          sectionTitle: body.sectionTitle,
          trackKey: body.trackKey,
          subUnit: body.subUnit,
          requestNote: body.requestNote,
          firstName: body.firstName,
          lastName: body.lastName,
          userName: body.userName,
          phone: body.phone,
          applicantProfileSnapshot: body.applicantProfileSnapshot,
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "GET" && url.pathname === "/api/admin/section-memberships/audit-logs") {
        const result = await authService.listSectionMembershipAuditLogs({
          token: extractBearer(req),
          sectionType: url.searchParams.get("sectionType") || "",
          sectionId: url.searchParams.get("sectionId") || "",
          limit: Number(url.searchParams.get("limit") || 100),
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "POST" && url.pathname === "/api/admin/section-memberships/bulk-action") {
        const body = await readJsonBody(req);
        const result = await authService.bulkCrmMemberAction({
          token: extractBearer(req),
          membershipIds: body.membershipIds,
          items: body.items,
          userIds: body.userIds,
          action: body.action,
          adminNote: body.adminNote,
          reason: body.reason,
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if ((req.method === "POST" || req.method === "PATCH") && url.pathname.startsWith("/api/admin/section-memberships/") && url.pathname.endsWith("/renew")) {
        const membershipId = decodeURIComponent(
          url.pathname.replace("/api/admin/section-memberships/", "").replace(/\/renew$/, "")
        );
        const body = await readJsonBody(req).catch(() => ({}));
        const result = await authService.updateSectionMembershipAction({
          token: extractBearer(req),
          membershipId,
          action: "RENEW",
          adminNote: body.adminNote || body.reason || "",
          reason: body.reason || body.adminNote || "",
          expectedStatus: body.expectedStatus || "",
          expectedVersion: body.expectedVersion,
          durationDays: body.durationDays || 30,
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "GET" && url.pathname.startsWith("/api/admin/section-memberships/") && url.pathname.endsWith("/detail")) {
        const membershipId = decodeURIComponent(
          url.pathname.replace("/api/admin/section-memberships/", "").replace(/\/detail$/, "")
        );
        const result = await authService.getUnifiedMembershipDossier({
          token: extractBearer(req),
          source: url.searchParams.get("source") || "SECTION",
          membershipId,
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "PATCH" && url.pathname.startsWith("/api/admin/section-memberships/")) {
        const membershipId = decodeURIComponent(
          url.pathname.replace("/api/admin/section-memberships/", "")
        );
        const body = await readJsonBody(req);
        const result = await authService.updateSectionMembershipAction({
          token: extractBearer(req),
          membershipId,
          action: body.action || body.status,
          adminNote: body.adminNote,
          reason: body.reason,
          allowResubmit: body.allowResubmit,
          expectedStatus: body.expectedStatus || "",
          expectedVersion: body.expectedVersion,
          durationDays: body.durationDays || 30,
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      // --- UNIFIED ADMINISTRATION CENTER ROUTES ---
      if (req.method === "GET" && url.pathname === "/api/admin/unified/structures") {
        const result = await authService.getUnifiedStructureCatalog({
          token: extractBearer(req),
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "GET" && url.pathname.startsWith("/api/admin/unified/structures/")) {
        const parts = url.pathname.replace("/api/admin/unified/structures/", "").split("/");
        const sectionType = decodeURIComponent(parts[0] || "");
        const sectionId = decodeURIComponent(parts.slice(1).join("/") || "");
        const result = await authService.getUnifiedStructureDetail({
          token: extractBearer(req),
          sectionType,
          sectionId,
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "PATCH" && url.pathname.startsWith("/api/admin/unified/structures/")) {
        const parts = url.pathname.replace("/api/admin/unified/structures/", "").split("/");
        const sectionType = decodeURIComponent(parts[0] || "");
        const sectionId = decodeURIComponent(parts.slice(1).join("/") || "");
        const body = await readJsonBody(req);
        const result = await authService.updateUnifiedStructureSettings({
          token: extractBearer(req),
          sectionType,
          sectionId,
          settings: body,
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "GET" && url.pathname === "/api/admin/unified/memberships") {
        const query = Object.fromEntries(url.searchParams.entries());
        const result = await authService.listUnifiedMemberships({
          token: extractBearer(req),
          query,
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "GET" && (url.pathname === "/api/admin/unified/reports" || url.pathname === "/api/admin/unified/overview")) {
        const result = await authService.getUnifiedAnalyticsReport({
          token: extractBearer(req),
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "GET" && url.pathname === "/api/admin/unified/export.csv") {
        const query = Object.fromEntries(url.searchParams.entries());
        const result = await authService.exportUnifiedMembershipsCsv({
          token: extractBearer(req),
          query,
        });
        if (!result.ok) {
          return sendJson(res, result.status, { error: result.code, message: result.message });
        }
        if (url.searchParams.get("format") === "json") {
          return sendJson(res, 200, result.data);
        }
        res.writeHead(200, {
          "Content-Type": "text/csv; charset=utf-8",
          "Content-Disposition": `attachment; filename="${result.data.filename}"`,
          "Cache-Control": "no-store",
        });
        res.end(result.data.csv);
        return;
      }

      if (req.method === "GET" && url.pathname === "/api/admin/unified/export.xlsx") {
        const query = Object.fromEntries(url.searchParams.entries());
        const dataset = query.dataset || "APPLICATIONS";
        const result = await authService.exportUnifiedXlsx({
          token: extractBearer(req),
          dataset,
          query,
        });
        if (!result.ok) {
          return sendJson(res, result.status, { error: result.code, message: result.message });
        }
        if (url.searchParams.get("format") === "json") {
          return sendJson(res, 200, {
            dataset: result.data.dataset,
            sheetName: result.data.sheetName,
            filename: result.data.filename,
            count: result.data.count,
            base64: result.data.buffer.toString("base64"),
          });
        }
        res.writeHead(200, {
          "Content-Type": "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
          "Content-Disposition": `attachment; filename="${result.data.filename}"`,
          "Content-Length": String(result.data.buffer.length),
          "Cache-Control": "no-store",
        });
        res.end(result.data.buffer);
        return;
      }

      // --- ADMIN CRM MEMBERS & MEMBERSHIPS ROUTES ---
      if (req.method === "GET" && url.pathname === "/api/admin/crm/members") {
        const query = Object.fromEntries(url.searchParams.entries());
        const result = await authService.listCrmMembers({
          token: extractBearer(req),
          query,
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "GET" && url.pathname === "/api/admin/crm/duplicate-phones") {
        const result = await authService.getCrmDuplicatePhones({
          token: extractBearer(req),
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "POST" && url.pathname === "/api/admin/crm/users/merge") {
        const body = await readJsonBody(req);
        const result = await authService.mergeCrmDuplicateUsers({
          token: extractBearer(req),
          primaryUserId: body.primaryUserId,
          secondaryUserId: body.secondaryUserId,
          resolvedPhone: body.resolvedPhone || "",
          confirmMerge: Boolean(body.confirmMerge),
          reason: body.reason || "",
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "POST" && url.pathname === "/api/admin/crm/members/bulk-action") {
        const body = await readJsonBody(req);
        const result = await authService.bulkCrmMemberAction({
          token: extractBearer(req),
          userIds: body.userIds,
          membershipIds: body.membershipIds,
          items: body.items,
          action: body.action,
          adminNote: body.adminNote,
          reason: body.reason,
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "GET" && url.pathname.startsWith("/api/admin/crm/members/")) {
        const userId = decodeURIComponent(url.pathname.replace("/api/admin/crm/members/", ""));
        const result = await authService.getCrmMemberDetail({
          token: extractBearer(req),
          userId,
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if ((req.method === "POST" || req.method === "PATCH") && url.pathname.startsWith("/api/admin/crm/memberships/") && url.pathname.endsWith("/renew")) {
        const trimmed = url.pathname.replace("/api/admin/crm/memberships/", "").replace(/\/renew$/, "");
        const rest = trimmed.split("/");
        const source = decodeURIComponent(rest[0] || "");
        const membershipId = decodeURIComponent(rest.slice(1).join("/") || "");
        const body = await readJsonBody(req).catch(() => ({}));
        const result = await authService.reviewCrmMembership({
          token: extractBearer(req),
          source,
          membershipId,
          action: "RENEW",
          adminNote: body.adminNote || body.reason || "",
          reason: body.reason || body.adminNote || "",
          durationDays: body.durationDays || 30,
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "PATCH" && url.pathname.startsWith("/api/admin/crm/memberships/")) {
        const rest = url.pathname.replace("/api/admin/crm/memberships/", "").split("/");
        const source = decodeURIComponent(rest[0] || "");
        const membershipId = decodeURIComponent(rest.slice(1).join("/") || "");
        const body = await readJsonBody(req);
        const result = await authService.reviewCrmMembership({
          token: extractBearer(req),
          source,
          membershipId,
          action: body.action || body.status,
          adminNote: body.adminNote,
          reason: body.reason,
          allowResubmit: body.allowResubmit,
          durationDays: body.durationDays || 30,
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      // --- ADMIN PERSISTENT STORAGE HEALTH & COORDINATED BACKUP ROUTES ---
      if (req.method === "GET" && url.pathname === "/api/admin/storage/health") {
        const result = await authService.getStorageHealth({
          token: extractBearer(req),
          mediaStore,
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "GET" && url.pathname === "/api/admin/backups") {
        const result = await authService.listSystemBackups({
          token: extractBearer(req),
          mediaStore,
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "POST" && url.pathname === "/api/admin/backups") {
        const body = await readJsonBody(req).catch(() => ({}));
        const result = await authService.createSystemBackup({
          token: extractBearer(req),
          mediaStore,
          reason: body.reason || "MANUAL",
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "POST" && url.pathname.startsWith("/api/admin/backups/") && url.pathname.endsWith("/restore")) {
        const backupId = decodeURIComponent(
          url.pathname.replace("/api/admin/backups/", "").replace(/\/restore$/, "")
        );
        const result = await authService.restoreSystemBackup({
          token: extractBearer(req),
          backupId,
          mediaStore,
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "POST" && url.pathname.startsWith("/api/admin/media/") && url.pathname.endsWith("/restore")) {
        const mediaId = decodeURIComponent(
          url.pathname.replace("/api/admin/media/", "").replace(/\/restore$/, "")
        );
        const result = await authService.restoreSoftDeletedMedia({
          token: extractBearer(req),
          mediaId,
          mediaStore,
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      // --- SECTION 4: LIVE AUDIO CONFERENCE ROOM ROUTES ---
      if (req.method === "GET" && url.pathname === "/api/audio-rooms") {
        const result = await authService.listAudioRooms({
          token: extractBearer(req),
          sectionType: url.searchParams.get("sectionType") || "",
          sectionId: url.searchParams.get("sectionId") || "",
          includeEnded: url.searchParams.get("includeEnded") === "true",
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "POST" && url.pathname === "/api/audio-rooms") {
        const body = await readJsonBody(req);
        const result = await authService.createAudioRoom({
          token: extractBearer(req),
          title: body.title,
          description: body.description,
          sectionType: body.sectionType,
          sectionId: body.sectionId,
          sectionTitle: body.sectionTitle,
          accessLevel: body.accessLevel,
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "GET" && url.pathname === "/api/audio-rooms/ice-config") {
        const result = await authService.getAudioRoomIceConfig({
          token: extractBearer(req),
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (url.pathname.startsWith("/api/audio-rooms/")) {
        const segments = url.pathname.replace("/api/audio-rooms/", "").split("/");
        const roomId = decodeURIComponent(segments[0] || "");
        const actionSegment = segments[1] || "";

        if (req.method === "GET" && !actionSegment) {
          const result = await authService.getAudioRoomDetails({
            token: extractBearer(req),
            roomId,
          });
          return sendJson(
            res,
            result.status,
            result.ok ? result.data : { error: result.code, message: result.message }
          );
        }

        if (req.method === "POST" && actionSegment === "join") {
          const result = await authService.joinAudioRoom({
            token: extractBearer(req),
            roomId,
          });
          return sendJson(
            res,
            result.status,
            result.ok ? result.data : { error: result.code, message: result.message }
          );
        }

        if (req.method === "POST" && actionSegment === "leave") {
          const result = await authService.leaveAudioRoom({
            token: extractBearer(req),
            roomId,
          });
          return sendJson(
            res,
            result.status,
            result.ok ? result.data : { error: result.code, message: result.message }
          );
        }

        if (req.method === "POST" && actionSegment === "hand-raise") {
          const body = await readJsonBody(req).catch(() => ({}));
          const result = await authService.requestToSpeakInAudioRoom({
            token: extractBearer(req),
            roomId,
            raised: body.raised !== undefined ? Boolean(body.raised) : true,
          });
          return sendJson(
            res,
            result.status,
            result.ok ? result.data : { error: result.code, message: result.message }
          );
        }

        if (req.method === "POST" && actionSegment === "mic-state") {
          const body = await readJsonBody(req).catch(() => ({}));
          const result = await authService.updateAudioRoomMicState({
            token: extractBearer(req),
            roomId,
            micOn: Boolean(body.micOn),
          });
          return sendJson(
            res,
            result.status,
            result.ok ? result.data : { error: result.code, message: result.message }
          );
        }

        if (req.method === "POST" && actionSegment === "moderate") {
          const body = await readJsonBody(req);
          const result = await authService.moderateAudioRoomParticipant({
            token: extractBearer(req),
            roomId,
            targetUserId: body.targetUserId,
            action: body.action,
          });
          return sendJson(
            res,
            result.status,
            result.ok ? result.data : { error: result.code, message: result.message }
          );
        }
      }

      // --- LIVE VIDEO & AUDIO ROOMS (`/api/live-rooms`, v1.14) ---
      if (req.method === "GET" && url.pathname === "/api/live-rooms") {
        const result = listVideoRooms(authService, {
          auth: resolveLiveAuth(extractBearer(req)),
          hallId: url.searchParams.get("hallId") || "",
          roomType: url.searchParams.get("roomType") || "",
          includeEnded: url.searchParams.get("includeEnded") === "true",
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message },
          nowMs()
        );
      }

      if (req.method === "POST" && url.pathname === "/api/live-rooms") {
        const body = await readJsonBody(req);
        const result = createVideoRoom(authService, {
          auth: resolveLiveAuth(extractBearer(req)),
          payload: body || {},
          nowMs: nowMs(),
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message },
          nowMs()
        );
      }

      if (url.pathname.startsWith("/api/live-rooms/")) {
        const rawSegments = url.pathname.slice("/api/live-rooms/".length).split("/").filter(Boolean);
        let roomId = "";
        let actionSegment = "";
        try {
          roomId = decodeURIComponent(rawSegments[0] || "");
          actionSegment = decodeURIComponent(rawSegments[1] || "");
        } catch {
          return sendJson(res, 400, { error: "INVALID_PATH", message: "نشانی اتاق زنده معتبر نیست." }, nowMs());
        }
        const liveAuth = resolveLiveAuth(extractBearer(req));
        const sendLive = (result) =>
          sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());

        if (req.method === "GET" && !actionSegment) {
          return sendLive(getVideoRoomDetail(authService, { auth: liveAuth, roomId }));
        }
        if (req.method === "POST" && actionSegment === "join") {
          return sendLive(
            joinVideoRoom(authService, {
              auth: liveAuth,
              roomId,
              nowMs: nowMs(),
              wsBroadcaster: videoRoomBroadcaster,
            })
          );
        }
        if (req.method === "POST" && actionSegment === "leave") {
          return sendLive(
            leaveVideoRoom(authService, {
              auth: liveAuth,
              roomId,
              nowMs: nowMs(),
              wsBroadcaster: videoRoomBroadcaster,
            })
          );
        }
        if (req.method === "POST" && actionSegment === "media-state") {
          const body = await readJsonBody(req).catch(() => ({}));
          return sendLive(
            updateVideoMediaState(authService, {
              auth: liveAuth,
              roomId,
              payload: body || {},
              wsBroadcaster: videoRoomBroadcaster,
            })
          );
        }
        if (req.method === "POST" && actionSegment === "speak-request") {
          const body = await readJsonBody(req).catch(() => ({}));
          return sendLive(
            requestSpeakInVideoRoom(authService, {
              auth: liveAuth,
              roomId,
              raised: body?.raised !== undefined ? Boolean(body.raised) : true,
              nowMs: nowMs(),
              wsBroadcaster: videoRoomBroadcaster,
            })
          );
        }
        if (req.method === "POST" && actionSegment === "moderate") {
          const body = await readJsonBody(req).catch(() => ({}));
          return sendLive(
            await moderateVideoParticipant(authService, {
              auth: liveAuth,
              roomId,
              targetUserId: body?.targetUserId,
              action: body?.action,
              nowMs: nowMs(),
              wsBroadcaster: videoRoomBroadcaster,
            })
          );
        }
        if (req.method === "POST" && actionSegment === "end") {
          return sendLive(
            await endVideoRoom(authService, {
              auth: liveAuth,
              roomId,
              nowMs: nowMs(),
              wsBroadcaster: videoRoomBroadcaster,
            })
          );
        }
      }

      if (url.pathname.startsWith("/api/social-spaces/")) {
        const rawSegments = url.pathname.slice("/api/social-spaces/".length).split("/").filter(Boolean);
        let segments;
        try {
          segments = rawSegments.map((s) => decodeURIComponent(s));
        } catch {
          return sendJson(res, 400, { error: "INVALID_PATH", message: "نشانی درخواست معتبر نیست." });
        }
        if (segments.length >= 2) {
          const [sectionType, sectionId, resource = "", subId = "", subAction = ""] = segments;
          const token = extractBearer(req);
          const reply = (result) =>
            sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());

          if (req.method === "GET" && (!resource || resource === "overview")) {
            return reply(await authService.getSocialSpaceOverview({ token, sectionType, sectionId }));
          }
          if ((req.method === "PATCH" || req.method === "PUT") && resource === "info" && !subId) {
            const body = await readJsonBody(req);
            return reply(await authService.updateSocialSpaceInfo({ token, sectionType, sectionId, patch: body }));
          }
          if (req.method === "POST" && resource === "join" && !subId) {
            const body = await readJsonBody(req).catch(() => ({}));
            return reply(await authService.joinOrRequestSocialSpace({
              token,
              sectionType,
              sectionId,
              note: body.note || body.requestNote || "",
              sectionTitle: body.sectionTitle || "",
            }));
          }
          if (req.method === "POST" && resource === "leave" && !subId) {
            const body = await readJsonBody(req).catch(() => ({}));
            return reply(await authService.leaveSocialSpace({ token, sectionType, sectionId, reason: body.reason || "" }));
          }
          if (req.method === "GET" && resource === "members" && !subId) {
            return reply(await authService.listSocialSpaceMembers({
              token,
              sectionType,
              sectionId,
              query: url.searchParams.get("q") || url.searchParams.get("query") || "",
              filter: url.searchParams.get("filter") || "ALL",
            }));
          }
          if ((req.method === "PATCH" || req.method === "PUT" || req.method === "POST") && resource === "members" && subId && subAction === "role") {
            const body = await readJsonBody(req);
            return reply(await authService.updateSocialSpaceMemberRole({
              token,
              sectionType,
              sectionId,
              targetUserId: subId,
              role: body.role,
              customTitle: body.customTitle || "",
            }));
          }
          if ((req.method === "DELETE" && resource === "members" && subId && !subAction) ||
              (req.method === "POST" && resource === "members" && subId && subAction === "remove")) {
            const body = req.method === "POST" ? await readJsonBody(req).catch(() => ({})) : {};
            return reply(await authService.removeSocialSpaceMember({
              token,
              sectionType,
              sectionId,
              targetUserId: subId,
              reason: body.reason || url.searchParams.get("reason") || "",
            }));
          }
          if (req.method === "POST" && resource === "members" && subId && subAction === "block") {
            const body = await readJsonBody(req).catch(() => ({}));
            return reply(await authService.setSocialSpaceMemberBlock({
              token,
              sectionType,
              sectionId,
              targetUserId: subId,
              blocked: body.blocked !== false,
              reason: body.reason || "",
            }));
          }
          if (req.method === "POST" && resource === "memberships" && subId && subAction === "review") {
            const body = await readJsonBody(req);
            return reply(await authService.reviewSocialSpaceMembershipRequest({
              token,
              sectionType,
              sectionId,
              membershipId: subId,
              action: body.action,
              note: body.note || body.adminNote || body.reason || "",
              allowResubmit: typeof body.allowResubmit === "boolean" ? body.allowResubmit : undefined,
            }));
          }
          if (req.method === "GET" && resource === "announcements" && !subId) {
            return reply(await authService.listSocialSpaceAnnouncements({ token, sectionType, sectionId }));
          }
          if (req.method === "POST" && resource === "announcements" && !subId) {
            const body = await readJsonBody(req);
            return reply(await authService.createSocialSpaceAnnouncement({
              token,
              sectionType,
              sectionId,
              title: body.title,
              body: body.body,
              attachmentUrl: body.attachmentUrl || "",
              attachmentName: body.attachmentName || "",
              attachmentMime: body.attachmentMime || "",
              isPinned: Boolean(body.isPinned),
              alsoPostToChat: body.alsoPostToChat !== false,
            }));
          }
          if ((req.method === "PATCH" || req.method === "PUT") && resource === "announcements" && subId && !subAction) {
            const body = await readJsonBody(req);
            return reply(await authService.updateSocialSpaceAnnouncement({
              token,
              sectionType,
              sectionId,
              announcementId: subId,
              patch: body,
            }));
          }
          if (req.method === "DELETE" && resource === "announcements" && subId && !subAction) {
            return reply(await authService.deleteSocialSpaceAnnouncement({
              token,
              sectionType,
              sectionId,
              announcementId: subId,
            }));
          }
          if (req.method === "GET" && resource === "content" && !subId) {
            return reply(await authService.listSocialSpaceContent({ token, sectionType, sectionId }));
          }
          if (req.method === "POST" && resource === "content" && !subId) {
            const body = await readJsonBody(req);
            return reply(await authService.createSocialSpaceContent({
              token,
              sectionType,
              sectionId,
              title: body.title,
              body: body.body || "",
              contentType: body.contentType || "POST",
              mediaUrl: body.mediaUrl || "",
              fileName: body.fileName || "",
              fileMime: body.fileMime || "",
              membersOnly: body.membersOnly !== false,
            }));
          }
          if (req.method === "DELETE" && resource === "content" && subId && !subAction) {
            return reply(await authService.deleteSocialSpaceContent({
              token,
              sectionType,
              sectionId,
              contentId: subId,
            }));
          }
          if (req.method === "GET" && resource === "media" && !subId) {
            return reply(await authService.listSocialSpaceMediaAndFiles({
              token,
              sectionType,
              sectionId,
              kind: url.searchParams.get("kind") || "ALL",
            }));
          }
          if (req.method === "GET" && resource === "events" && !subId) {
            return reply(await authService.listSocialSpaceEvents({ token, sectionType, sectionId }));
          }
          if (req.method === "POST" && resource === "events" && !subId) {
            const body = await readJsonBody(req);
            return reply(await authService.createSocialEvent({ token, sectionType, sectionId, payload: body }));
          }
        }
      }

      // Social Events & Calendar endpoints
      if (url.pathname.startsWith("/api/social-events")) {
        const rest = url.pathname.slice("/api/social-events".length).replace(/^\/+|\/+$/g, "");
        const segments = rest ? rest.split("/").map((s) => decodeURIComponent(s)) : [];
        const token = extractBearer(req);
        const reply = (result) =>
          sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());

        if (req.method === "GET" && segments.length === 0) {
          return reply(authService.listSocialEvents({
            token,
            sectionType: url.searchParams.get("sectionType") || "",
            sectionId: url.searchParams.get("sectionId") || "",
            bucket: url.searchParams.get("bucket") || "ALL",
            year: url.searchParams.get("year") || 0,
            month: url.searchParams.get("month") || 0,
            includeDraft: url.searchParams.get("includeDraft") === "1" || url.searchParams.get("includeDraft") === "true",
          }));
        }
        if (segments.length >= 1) {
          const [eventId, action = "", subId = ""] = segments;
          if (req.method === "GET" && !action) {
            return reply(authService.getSocialEventDetail({ token, eventId }));
          }
          if ((req.method === "PATCH" || req.method === "PUT") && !action) {
            const body = await readJsonBody(req);
            return reply(await authService.updateSocialEvent({ token, eventId, patch: body }));
          }
          if (req.method === "POST" && action === "cancel" && !subId) {
            const body = await readJsonBody(req).catch(() => ({}));
            return reply(await authService.cancelSocialEvent({
              token,
              eventId,
              reason: body.reason || "",
              notifyRegistrants: body.notifyRegistrants !== false,
            }));
          }
          if (req.method === "POST" && action === "rsvp" && !subId) {
            const body = await readJsonBody(req);
            return reply(authService.rsvpSocialEvent({
              token,
              eventId,
              status: body.status || body.rsvpStatus || "",
              note: body.note || "",
            }));
          }
          if (req.method === "GET" && action === "attendees" && !subId) {
            return reply(authService.listSocialEventAttendees({
              token,
              eventId,
              statusFilter: url.searchParams.get("status") || "ALL",
            }));
          }
          if ((req.method === "PATCH" || req.method === "PUT" || req.method === "POST") && action === "attendees" && subId) {
            const body = await readJsonBody(req);
            return reply(await authService.manageSocialEventAttendee({
              token,
              eventId,
              targetUserId: subId,
              action: body.action || "",
              note: body.note || "",
            }));
          }
        }
      }

      // --- UNIFIED MEMBERSHIP, 30-DAY SUBSCRIPTION, EXPERT APPROVAL & DAILY RENEWAL REMINDERS ---
      if (req.method === "GET" && url.pathname === "/api/portal/membership/catalog") {
        const result = authService.getUnifiedMembershipCatalog({ token: extractBearer(req) });
        return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message });
      }
      if (req.method === "GET" && url.pathname === "/api/portal/membership/me") {
        const result = authService.getMyUnifiedMemberships({ token: extractBearer(req) });
        return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message });
      }
      if (req.method === "POST" && url.pathname === "/api/portal/membership/requests") {
        const body = await readJsonBody(req);
        const result = authService.submitUnifiedMembershipRequest({
          token: extractBearer(req),
          entitlementKey: body.entitlementKey || body.key || "",
          source: body.source || "APP",
          note: body.note || "",
          targetRef: body.targetRef || body.ensemblePathId || "",
          ensemblePathId: body.ensemblePathId || body.pathId || "",
          ensemblePath: body.ensemblePath || null,
          requestKind: body.requestKind || "MEMBERSHIP",
          confirmProfileOverwrite: Boolean(body.confirmProfileOverwrite),
          firstName: body.firstName || "",
          lastName: body.lastName || "",
          userName: body.userName || "",
          phone: body.phone || "",
          applicantProfileSnapshot: body.applicantProfileSnapshot || null,
        });
        return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message });
      }
      if (req.method === "POST" && url.pathname === "/api/portal/membership/renew") {
        const body = await readJsonBody(req);
        const result = authService.submitUnifiedMembershipRequest({
          token: extractBearer(req),
          entitlementKey: body.entitlementKey || body.key || "",
          source: body.source || "APP",
          note: body.note || "",
          targetRef: body.targetRef || body.ensemblePathId || "",
          ensemblePathId: body.ensemblePathId || body.pathId || "",
          ensemblePath: body.ensemblePath || null,
          requestKind: "RENEWAL",
          confirmProfileOverwrite: Boolean(body.confirmProfileOverwrite),
          firstName: body.firstName || "",
          lastName: body.lastName || "",
          userName: body.userName || "",
          phone: body.phone || "",
          applicantProfileSnapshot: body.applicantProfileSnapshot || null,
        });
        return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message });
      }
      if (req.method === "GET" && url.pathname === "/api/portal/membership/access") {
        const result = authService.checkUnifiedMembershipAccess({
          token: extractBearer(req),
          key: url.searchParams.get("key") || "",
        });
        return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message });
      }
      if (req.method === "GET" && (url.pathname === "/api/portal/events/role-access" || url.pathname === "/api/portal/events/roles/feature-check")) {
        const result = authService.checkEventRoleFeatureAccess({
          token: extractBearer(req),
          entitlementKey: url.searchParams.get("key") || url.searchParams.get("entitlementKey") || "",
          eventKey: url.searchParams.get("eventKey") || "",
          roleKey: url.searchParams.get("roleKey") || url.searchParams.get("role") || "",
          subRole: url.searchParams.get("subRole") || "",
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message, access: result.data }
        );
      }
      if (req.method === "POST" && url.pathname === "/api/portal/events/role-requests") {
        const body = await readJsonBody(req);
        const result = authService.submitUnifiedMembershipRequest({
          token: extractBearer(req),
          entitlementKey: body.entitlementKey || body.key || "",
          source: body.source || "EVENT_HUB",
          note: body.note || "",
          targetRef: body.targetRef || body.eventKey || "",
          firstName: body.firstName || "",
          lastName: body.lastName || "",
          userName: body.userName || "",
          phone: body.phone || "",
          applicantProfileSnapshot: body.applicantProfileSnapshot || null,
        });
        return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message });
      }
      if (req.method === "GET" && url.pathname === "/api/admin/unified-memberships") {
        const result = authService.listAdminUnifiedMemberships({
          token: extractBearer(req),
          category: url.searchParams.get("category") || "ALL",
          status: url.searchParams.get("status") || "ALL",
          q: url.searchParams.get("q") || "",
          pillarId: url.searchParams.get("pillarId") || "",
          categoryId: url.searchParams.get("categoryId") || "",
          subCategoryId: url.searchParams.get("subCategoryId") || "",
          ageGroupKey: url.searchParams.get("ageGroupKey") || "",
          requestKind: url.searchParams.get("requestKind") || "",
          entitlementKey: url.searchParams.get("entitlementKey") || "",
          pathId: url.searchParams.get("pathId") || "",
          sortBy: url.searchParams.get("sortBy") || "newest",
        });
        return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message });
      }
      if (req.method === "POST" && url.pathname === "/api/admin/unified-memberships/action") {
        const body = await readJsonBody(req);
        const result = authService.performAdminUnifiedMembershipAction({
          token: extractBearer(req),
          recordId: body.recordId || body.id || "",
          action: body.action || "",
          note: body.note || "",
          durationDays: body.durationDays || 30,
        });
        return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message });
      }
      if (req.method === "POST" && url.pathname === "/api/admin/unified-memberships/sweep") {
        const result = authService.triggerUnifiedMembershipLifecycleSweep({ token: extractBearer(req) });
        return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message });
      }

      // --- FULL ADMIN CONTROL: 8-CATEGORY CATALOG, FULL-OPTION PAGE CMS & CENTRAL ALL REQUESTS ---
      if (req.method === "GET" && url.pathname === "/api/admin/full-control/catalog") {
        const result = authService.getFullAdminCatalog({ token: extractBearer(req) });
        return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
      }
      if (req.method === "GET" && url.pathname === "/api/admin/full-control/page-cms") {
        const result = authService.getFullAdminPageCms({
          token: extractBearer(req),
          pageKey: url.searchParams.get("pageKey") || "",
        });
        return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
      }
      if ((req.method === "PUT" || req.method === "POST") && url.pathname === "/api/admin/full-control/page-cms") {
        const body = await readJsonBody(req);
        const result = authService.saveFullAdminPageCms({
          token: extractBearer(req),
          pageKey: body.pageKey || url.searchParams.get("pageKey") || "",
          config: body.config && typeof body.config === "object" ? body.config : body,
        });
        return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
      }
      if (req.method === "GET" && url.pathname === "/api/public/page-cms") {
        const result = authService.getPublicPageCms({
          pageKey: url.searchParams.get("pageKey") || "",
        });
        return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
      }
      // --- UNIFIED DIRECT IN-APP CMS ELEMENT MANAGEMENT & AUDIT APIs ---
      if (req.method === "GET" && url.pathname === "/api/admin/cms/elements") {
        const auth = authService.requireActiveAdmin(extractBearer(req), { allowWhenPasswordChangeRequired: false });
        if (!auth.ok) return sendJson(res, auth.status, { error: auth.code, message: auth.message }, nowMs());
        const result = listCmsElements(authService, {
          auth,
          filters: {
            module_id: url.searchParams.get("module_id") || url.searchParams.get("moduleId") || "",
            section_id: url.searchParams.get("section_id") || url.searchParams.get("sectionId") || "",
            subsection_id: url.searchParams.get("subsection_id") || url.searchParams.get("subsectionId") || "",
            screen_id: url.searchParams.get("screen_id") || url.searchParams.get("screenId") || "",
            visibility_status: url.searchParams.get("visibility_status") || url.searchParams.get("visibilityStatus") || "",
            q: url.searchParams.get("q") || "",
            only_editable: url.searchParams.get("only_editable") || "",
          },
        });
        return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
      }
      if ((req.method === "PATCH" || req.method === "POST") && url.pathname === "/api/admin/cms/element") {
        const auth = authService.requireActiveAdmin(extractBearer(req), { allowWhenPasswordChangeRequired: false });
        if (!auth.ok) return sendJson(res, auth.status, { error: auth.code, message: auth.message }, nowMs());
        const body = await readJsonBody(req);
        const result = patchCmsElement(authService, { auth, payload: body, nowMs: nowMs() });
        return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
      }
      if (req.method === "GET" && url.pathname === "/api/admin/cms/audit-logs") {
        const auth = authService.requireActiveAdmin(extractBearer(req), { allowWhenPasswordChangeRequired: false });
        if (!auth.ok) return sendJson(res, auth.status, { error: auth.code, message: auth.message }, nowMs());
        const result = getCmsAuditHistory(authService, {
          auth,
          elementId: url.searchParams.get("element_id") || url.searchParams.get("elementId") || "",
          sectionId: url.searchParams.get("section_id") || url.searchParams.get("sectionId") || "",
          limit: Number(url.searchParams.get("limit") || 100),
        });
        return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
      }
      if (req.method === "GET" && url.pathname === "/api/public/cms/texts") {
        const keysParam = url.searchParams.get("keys") || "";
        const keys = keysParam ? keysParam.split(",").map((s) => s.trim()).filter(Boolean) : [];
        const result = getPublicCmsTexts(authService, {
          locale: url.searchParams.get("locale") || "fa",
          keys,
        });
        return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
      }
      {
        const mPubTxt = url.pathname.match(/^\/api\/public\/cms\/texts\/([^/]+)$/);
        if (req.method === "GET" && mPubTxt) {
          const result = getPublicCmsTextByKey(authService, {
            contentKey: decodeURIComponent(mPubTxt[1]),
            locale: url.searchParams.get("locale") || "fa",
          });
          return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
        }
      }
      if (req.method === "GET" && url.pathname === "/api/admin/cms/texts") {
        const auth = authService.requireActiveAdmin(extractBearer(req), { allowWhenPasswordChangeRequired: false });
        if (!auth.ok) return sendJson(res, auth.status, { error: auth.code, message: auth.message }, nowMs());
        const result = listAdminCmsTexts(authService, {
          auth,
          locale: url.searchParams.get("locale") || "fa",
          screenId: url.searchParams.get("screen_id") || url.searchParams.get("screenId") || "",
          sectionId: url.searchParams.get("section_id") || url.searchParams.get("sectionId") || "",
          q: url.searchParams.get("q") || "",
        });
        return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
      }
      if ((req.method === "POST" || req.method === "PUT" || req.method === "PATCH") && url.pathname === "/api/admin/cms/texts") {
        const auth = authService.requireActiveAdmin(extractBearer(req), { allowWhenPasswordChangeRequired: false });
        if (!auth.ok) return sendJson(res, auth.status, { error: auth.code, message: auth.message }, nowMs());
        const body = await readJsonBody(req);
        const result = upsertCmsTexts(authService, { auth, payload: body, nowMs: nowMs() });
        return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
      }
      {
        const mTxtRollback = url.pathname.match(/^\/api\/admin\/cms\/texts\/([^/]+)\/rollback$/);
        if (req.method === "POST" && mTxtRollback) {
          const auth = authService.requireActiveAdmin(extractBearer(req), { allowWhenPasswordChangeRequired: false });
          if (!auth.ok) return sendJson(res, auth.status, { error: auth.code, message: auth.message }, nowMs());
          const body = await readJsonBody(req);
          const result = rollbackCmsText(authService, {
            auth,
            contentKey: decodeURIComponent(mTxtRollback[1]),
            locale: body.locale || url.searchParams.get("locale") || "fa",
            nowMs: nowMs(),
          });
          return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
        }
      }
      // --- MUSIC HALLS & LIVE EXPERIENCE APIs ---
      const extractHallGuestToken = () => String(req.headers["x-mok-guest-token"] || url.searchParams.get("guestToken") || "").trim();
      const tryUserAuth = () => {
        const bearer = extractBearer(req);
        if (!bearer) return null;
        const adm = authService.requireActiveAdmin(bearer, { allowWhenPasswordChangeRequired: true });
        if (adm.ok) return adm;
        if (typeof authService.verifyToken === "function") {
          const usr = authService.verifyToken(bearer);
          if (usr.ok) return usr;
        }
        return null;
      };
      if (req.method === "POST" && url.pathname === "/api/portal/halls/guest-identity") {
        const body = await readJsonBody(req);
        const result = registerOrResolveHallGuest(authService, { payload: body, nowMs: nowMs() });
        return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
      }
      if (req.method === "GET" && url.pathname === "/api/portal/halls") {
        const result = listMusicHalls(authService, {
          isAdmin: false,
          userAuth: tryUserAuth(),
          guestToken: extractHallGuestToken(),
          status: url.searchParams.get("status") || "ALL",
          q: url.searchParams.get("q") || "",
          nowMs: nowMs(),
        });
        return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
      }
      if (req.method === "GET" && url.pathname === "/api/portal/halls/live") {
        const result = listLiveMusicHalls(authService, {
          userAuth: tryUserAuth(),
          guestToken: extractHallGuestToken(),
          nowMs: nowMs(),
        });
        return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
      }
      if (req.method === "GET" && url.pathname === "/api/admin/halls") {
        const auth = authService.requireActiveAdmin(extractBearer(req), { allowWhenPasswordChangeRequired: false });
        if (!auth.ok) return sendJson(res, auth.status, { error: auth.code, message: auth.message }, nowMs());
        const result = listMusicHalls(authService, {
          isAdmin: true,
          auth,
          status: url.searchParams.get("status") || "ALL",
          q: url.searchParams.get("q") || "",
          nowMs: nowMs(),
        });
        return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
      }
      if (req.method === "GET" && url.pathname === "/api/portal/halls/theme") {
        const result = getLiveHallsTheme(authService, { hallId: url.searchParams.get("hall_id") || url.searchParams.get("hallId") || "" });
        return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
      }
      if (req.method === "GET" && url.pathname === "/api/admin/halls/theme") {
        const auth = authService.requireActiveAdmin(extractBearer(req), { allowWhenPasswordChangeRequired: false });
        if (!auth.ok) return sendJson(res, auth.status, { error: auth.code, message: auth.message }, nowMs());
        const result = getLiveHallsTheme(authService, { hallId: url.searchParams.get("hall_id") || url.searchParams.get("hallId") || "" });
        return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
      }
      if (req.method === "POST" && url.pathname === "/api/admin/halls/theme") {
        const auth = authService.requireActiveAdmin(extractBearer(req), { allowWhenPasswordChangeRequired: false });
        if (!auth.ok) return sendJson(res, auth.status, { error: auth.code, message: auth.message }, nowMs());
        const body = await readJsonBody(req);
        const result = saveLiveHallsTheme(authService, { auth, payload: body, nowMs: nowMs(), discoveryBroadcaster: hallDiscoveryBroadcaster });
        return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
      }
      if (req.method === "POST" && url.pathname === "/api/admin/halls") {
        const auth = authService.requireActiveAdmin(extractBearer(req), { allowWhenPasswordChangeRequired: false });
        if (!auth.ok) return sendJson(res, auth.status, { error: auth.code, message: auth.message }, nowMs());
        const body = await readJsonBody(req);
        const result = upsertMusicHall(authService, { auth, payload: body, nowMs: nowMs(), discoveryBroadcaster: hallDiscoveryBroadcaster });
        return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
      }
      {
        const mHallDetail = url.pathname.match(/^\/api\/portal\/halls\/([^/]+)$/);
        if (req.method === "GET" && mHallDetail) {
          const hallId = decodeURIComponent(mHallDetail[1]);
          const result = getMusicHallDetail(authService, {
            hallId,
            auth: tryUserAuth(),
            userAuth: tryUserAuth(),
            guestToken: extractHallGuestToken(),
            incrementView: url.searchParams.get("trackView") !== "0",
            nowMs: nowMs(),
          });
          return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
        }
        const mHallStatus = url.pathname.match(/^\/api\/admin\/halls\/([^/]+)\/status$/);
        if (req.method === "POST" && mHallStatus) {
          const auth = authService.requireActiveAdmin(extractBearer(req), { allowWhenPasswordChangeRequired: false });
          if (!auth.ok) return sendJson(res, auth.status, { error: auth.code, message: auth.message }, nowMs());
          const body = await readJsonBody(req);
          const result = setHallStatus(authService, {
            auth,
            hallId: decodeURIComponent(mHallStatus[1]),
            status: body.status,
            closedMessage: body.closed_message ?? body.closedMessage ?? "",
            nowMs: nowMs(),
            liveBroadcaster: hallLiveBroadcaster,
            discoveryBroadcaster: hallDiscoveryBroadcaster,
          });
          return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
        }
        const mHallLifecycle = url.pathname.match(/^\/api\/admin\/halls\/([^/]+)\/lifecycle$/);
        if (req.method === "POST" && mHallLifecycle) {
          const auth = authService.requireActiveAdmin(extractBearer(req), { allowWhenPasswordChangeRequired: false });
          if (!auth.ok) return sendJson(res, auth.status, { error: auth.code, message: auth.message }, nowMs());
          const body = await readJsonBody(req);
          const result = transitionHallLifecycle(authService, {
            auth,
            hallId: decodeURIComponent(mHallLifecycle[1]),
            action: body.action || "",
            payload: body,
            nowMs: nowMs(),
            liveBroadcaster: hallLiveBroadcaster,
            discoveryBroadcaster: hallDiscoveryBroadcaster,
          });
          return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
        }
        const mHallMonitoring = url.pathname.match(/^\/api\/admin\/halls\/([^/]+)\/monitoring$/);
        if (req.method === "GET" && mHallMonitoring) {
          const auth = authService.requireActiveAdmin(extractBearer(req), { allowWhenPasswordChangeRequired: false });
          if (!auth.ok) return sendJson(res, auth.status, { error: auth.code, message: auth.message }, nowMs());
          const result = getHallLiveMonitoring(authService, {
            auth,
            hallId: decodeURIComponent(mHallMonitoring[1]),
            wsCoordinator: hallLiveWs,
            nowMs: nowMs(),
          });
          return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
        }
        const mHallDel = url.pathname.match(/^\/api\/admin\/halls\/([^/]+)$/);
        if (req.method === "DELETE" && mHallDel) {
          const auth = authService.requireActiveAdmin(extractBearer(req), { allowWhenPasswordChangeRequired: false });
          if (!auth.ok) return sendJson(res, auth.status, { error: auth.code, message: auth.message }, nowMs());
          const result = deleteMusicHallSoft(authService, { auth, hallId: decodeURIComponent(mHallDel[1]), nowMs: nowMs() });
          return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
        }
        const mHallEvent = url.pathname.match(/^\/api\/admin\/halls\/([^/]+)\/events$/);
        if (req.method === "POST" && mHallEvent) {
          const auth = authService.requireActiveAdmin(extractBearer(req), { allowWhenPasswordChangeRequired: false });
          if (!auth.ok) return sendJson(res, auth.status, { error: auth.code, message: auth.message }, nowMs());
          const body = await readJsonBody(req);
          const result = upsertHallEvent(authService, { auth, hallId: decodeURIComponent(mHallEvent[1]), payload: body, nowMs: nowMs() });
          return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
        }
        const mHallEventDel = url.pathname.match(/^\/api\/admin\/halls\/([^/]+)\/events\/([^/]+)$/);
        if (req.method === "DELETE" && mHallEventDel) {
          const auth = authService.requireActiveAdmin(extractBearer(req), { allowWhenPasswordChangeRequired: false });
          if (!auth.ok) return sendJson(res, auth.status, { error: auth.code, message: auth.message }, nowMs());
          const result = deleteHallEventSoft(authService, { auth, hallId: decodeURIComponent(mHallEventDel[1]), eventId: decodeURIComponent(mHallEventDel[2]), nowMs: nowMs() });
          return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
        }
        const mHallVid = url.pathname.match(/^\/api\/admin\/halls\/([^/]+)\/videos$/);
        if (req.method === "POST" && mHallVid) {
          const auth = authService.requireActiveAdmin(extractBearer(req), { allowWhenPasswordChangeRequired: false });
          if (!auth.ok) return sendJson(res, auth.status, { error: auth.code, message: auth.message }, nowMs());
          const body = await readJsonBody(req);
          const result = upsertHallVideo(authService, { auth, hallId: decodeURIComponent(mHallVid[1]), payload: body, nowMs: nowMs() });
          return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
        }
        const mHallVidMetric = url.pathname.match(/^\/api\/portal\/halls\/([^/]+)\/videos\/([^/]+)\/metric$/);
        if (req.method === "POST" && mHallVidMetric) {
          const body = await readJsonBody(req);
          const result = trackHallMediaMetric(authService, { hallId: decodeURIComponent(mHallVidMetric[1]), mediaId: decodeURIComponent(mHallVidMetric[2]), metric: body.metric || "VIEW" });
          return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
        }
        const mHallLike = url.pathname.match(/^\/api\/portal\/halls\/([^/]+)\/like$/);
        if (req.method === "POST" && mHallLike) {
          const body = await readJsonBody(req);
          const result = toggleHallLike(authService, {
            hallId: decodeURIComponent(mHallLike[1]),
            targetType: body.target_type || body.targetType || "VIDEO",
            targetId: body.target_id || body.targetId || "",
            userAuth: tryUserAuth(),
            guestToken: body.guestToken || extractHallGuestToken(),
            guestPayload: body.guest || null,
            nowMs: nowMs(),
          });
          return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
        }
        const mHallFollow = url.pathname.match(/^\/api\/portal\/halls\/([^/]+)\/follow$/);
        if (req.method === "POST" && mHallFollow) {
          const body = await readJsonBody(req);
          const result = toggleHallFollow(authService, {
            hallId: decodeURIComponent(mHallFollow[1]),
            userAuth: tryUserAuth(),
            guestToken: body.guestToken || extractHallGuestToken(),
            guestPayload: body.guest || null,
            nowMs: nowMs(),
          });
          return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
        }
        const mHallFollowNotify = url.pathname.match(/^\/api\/portal\/halls\/([^/]+)\/follow\/notifications$/);
        if (req.method === "POST" && mHallFollowNotify) {
          const body = await readJsonBody(req);
          const result = setHallFollowNotifications(authService, {
            hallId: decodeURIComponent(mHallFollowNotify[1]),
            enabled: body.enabled,
            userAuth: tryUserAuth(),
            guestToken: body.guestToken || extractHallGuestToken(),
            guestPayload: body.guest || null,
            nowMs: nowMs(),
          });
          return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
        }
        const mHallComments = url.pathname.match(/^\/api\/portal\/halls\/([^/]+)\/comments$/);
        if (req.method === "GET" && mHallComments) {
          const result = listHallComments(authService, {
            hallId: decodeURIComponent(mHallComments[1]),
            targetType: url.searchParams.get("target_type") || url.searchParams.get("targetType") || "VIDEO",
            targetId: url.searchParams.get("target_id") || url.searchParams.get("targetId") || "",
            userAuth: tryUserAuth(),
            guestToken: extractHallGuestToken(),
            q: url.searchParams.get("q") || "",
            limit: Number(url.searchParams.get("limit")) || 100,
            offset: Number(url.searchParams.get("offset")) || 0,
          });
          return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
        }
        if (req.method === "POST" && mHallComments) {
          const body = await readJsonBody(req);
          const result = postHallComment(authService, {
            hallId: decodeURIComponent(mHallComments[1]),
            targetType: body.target_type || body.targetType || "VIDEO",
            targetId: body.target_id || body.targetId || "",
            parentCommentId: body.parent_comment_id || body.parentCommentId || "",
            body: body.body || "",
            userAuth: tryUserAuth(),
            guestToken: body.guestToken || extractHallGuestToken(),
            guestPayload: body.guest || null,
            nowMs: nowMs(),
            liveBroadcaster: hallLiveBroadcaster,
          });
          return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
        }
        const mHallPortalCmtDel = url.pathname.match(/^\/api\/portal\/halls\/([^/]+)\/comments\/([^/]+)$/);
        if (req.method === "DELETE" && mHallPortalCmtDel) {
          const adminCheck = authService.requireActiveAdmin(extractBearer(req), { allowWhenPasswordChangeRequired: false });
          const result = deleteHallCommentSoft(authService, {
            auth: adminCheck?.ok ? adminCheck : null,
            userAuth: tryUserAuth(),
            guestToken: extractHallGuestToken(),
            hallId: decodeURIComponent(mHallPortalCmtDel[1]),
            commentId: decodeURIComponent(mHallPortalCmtDel[2]),
            nowMs: nowMs(),
            liveBroadcaster: hallLiveBroadcaster,
          });
          return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
        }
        const mHallCmtDel = url.pathname.match(/^\/api\/admin\/halls\/([^/]+)\/comments\/([^/]+)$/);
        if (req.method === "DELETE" && mHallCmtDel) {
          const auth = authService.requireActiveAdmin(extractBearer(req), { allowWhenPasswordChangeRequired: false });
          if (!auth.ok) return sendJson(res, auth.status, { error: auth.code, message: auth.message }, nowMs());
          const result = deleteHallCommentSoft(authService, { auth, hallId: decodeURIComponent(mHallCmtDel[1]), commentId: decodeURIComponent(mHallCmtDel[2]), nowMs: nowMs(), liveBroadcaster: hallLiveBroadcaster });
          return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
        }
        const mHallCmtRpt = url.pathname.match(/^\/api\/portal\/halls\/([^/]+)\/comments\/([^/]+)\/report$/);
        if (req.method === "POST" && mHallCmtRpt) {
          const body = await readJsonBody(req);
          const result = reportHallComment(authService, { hallId: decodeURIComponent(mHallCmtRpt[1]), commentId: decodeURIComponent(mHallCmtRpt[2]), reason: body.reason || "", userAuth: tryUserAuth(), guestToken: body.guestToken || extractHallGuestToken(), nowMs: nowMs() });
          return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
        }

        // --- Unified Social Interactions (Comments, Replies, Likes, Quick Reactions, Albums) ---
        if (url.pathname.startsWith("/api/portal/social/")) {
          const resolveSocialAuth = async () => {
            const b = extractBearer(req);
            if (!b) return null;
            const adm = authService.requireActiveAdmin(b, { allowWhenPasswordChangeRequired: false });
            if (adm?.ok) return adm;
            if (typeof authService.verifyToken === "function") {
              const usr = await authService.verifyToken(b);
              if (usr?.ok) return usr;
            }
            return null;
          };
          if (req.method === "GET" && url.pathname === "/api/portal/social/engagement") {
            const userAuth = await resolveSocialAuth();
            const result = getContentEngagementSummary(authService, {
              contentType: url.searchParams.get("content_type") || url.searchParams.get("contentType") || "",
              contentId: url.searchParams.get("content_id") || url.searchParams.get("contentId") || "",
              userAuth,
            });
            return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
          }
          if (req.method === "GET" && url.pathname === "/api/portal/social/comments") {
            const userAuth = await resolveSocialAuth();
            const result = listContentComments(authService, {
              contentType: url.searchParams.get("content_type") || url.searchParams.get("contentType") || "",
              contentId: url.searchParams.get("content_id") || url.searchParams.get("contentId") || "",
              parentCommentId: url.searchParams.get("parent_comment_id") || url.searchParams.get("parentCommentId") || "",
              limit: Number(url.searchParams.get("limit")) || 30,
              offset: Number(url.searchParams.get("offset")) || 0,
              userAuth,
            });
            return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
          }
          if (req.method === "GET" && url.pathname === "/api/portal/social/likes") {
            const result = listContentLikers(authService, {
              contentType: url.searchParams.get("content_type") || url.searchParams.get("contentType") || "",
              contentId: url.searchParams.get("content_id") || url.searchParams.get("contentId") || "",
              limit: Number(url.searchParams.get("limit")) || 40,
              offset: Number(url.searchParams.get("offset")) || 0,
            });
            return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
          }
          if (req.method === "POST" && url.pathname === "/api/portal/social/comments") {
            const userAuth = await resolveSocialAuth();
            const body = await readJsonBody(req);
            const result = postContentComment(authService, {
              contentType: body.content_type || body.contentType || "",
              contentId: body.content_id || body.contentId || "",
              parentCommentId: body.parent_comment_id || body.parentCommentId || "",
              body: body.body || "",
              authorActorKey: body.author_actor_key || body.authorActorKey || "",
              authorUserId: body.author_user_id || body.authorUserId || "",
              userAuth,
              onSocialEvent: hallDiscoveryBroadcaster,
              nowMs: nowMs(),
            });
            return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
          }
          const mSocialCmtReport = url.pathname.match(/^\/api\/portal\/social\/comments\/([^/]+)\/report$/);
          if (req.method === "POST" && mSocialCmtReport) {
            const userAuth = await resolveSocialAuth();
            const body = await readJsonBody(req);
            const result = reportContentComment(authService, {
              contentType: body.content_type || body.contentType || "",
              contentId: body.content_id || body.contentId || "",
              commentId: decodeURIComponent(mSocialCmtReport[1]),
              reason: body.reason || "INAPPROPRIATE",
              userAuth,
              nowMs: nowMs(),
            });
            return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
          }
          const mSocialCmtDel = url.pathname.match(/^\/api\/portal\/social\/comments\/([^/]+)$/);
          if (req.method === "DELETE" && mSocialCmtDel) {
            const userAuth = await resolveSocialAuth();
            const result = deleteContentComment(authService, {
              contentType: url.searchParams.get("content_type") || url.searchParams.get("contentType") || "",
              contentId: url.searchParams.get("content_id") || url.searchParams.get("contentId") || "",
              commentId: decodeURIComponent(mSocialCmtDel[1]),
              userAuth,
              onSocialEvent: hallDiscoveryBroadcaster,
              nowMs: nowMs(),
            });
            return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
          }
          if (req.method === "POST" && url.pathname === "/api/portal/social/likes") {
            const userAuth = await resolveSocialAuth();
            const body = await readJsonBody(req);
            const result = toggleContentLike(authService, {
              contentType: body.content_type || body.contentType || "",
              contentId: body.content_id || body.contentId || "",
              action: body.action || "toggle",
              userAuth,
              onSocialEvent: hallDiscoveryBroadcaster,
              nowMs: nowMs(),
            });
            return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
          }
          if (req.method === "POST" && url.pathname === "/api/portal/social/reactions") {
            const userAuth = await resolveSocialAuth();
            const body = await readJsonBody(req);
            const result = toggleContentReaction(authService, {
              contentType: body.content_type || body.contentType || "",
              contentId: body.content_id || body.contentId || "",
              emoji: body.emoji || "",
              userAuth,
              onSocialEvent: hallDiscoveryBroadcaster,
              nowMs: nowMs(),
            });
            return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
          }
          if (req.method === "GET" && url.pathname === "/api/portal/social/albums") {
            const result = getContentAlbum(authService, {
              contentType: url.searchParams.get("content_type") || url.searchParams.get("contentType") || "",
              contentId: url.searchParams.get("content_id") || url.searchParams.get("contentId") || "",
            });
            return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
          }
          if (req.method === "POST" && url.pathname === "/api/portal/social/albums") {
            const userAuth = await resolveSocialAuth();
            const body = await readJsonBody(req);
            const result = saveContentAlbum(authService, {
              contentType: body.content_type || body.contentType || "",
              contentId: body.content_id || body.contentId || "",
              items: body.items || [],
              userAuth,
              nowMs: nowMs(),
            });
            return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
          }
        }
        const mHallBlock = url.pathname.match(/^\/api\/admin\/halls\/([^/]+)\/blocks$/);
        if (req.method === "POST" && mHallBlock) {
          const auth = authService.requireActiveAdmin(extractBearer(req), { allowWhenPasswordChangeRequired: false });
          if (!auth.ok) return sendJson(res, auth.status, { error: auth.code, message: auth.message }, nowMs());
          const body = await readJsonBody(req);
          const result = blockUserInHall(authService, { auth, hallId: decodeURIComponent(mHallBlock[1]), actorKey: body.actor_key || body.actorKey || "", commentId: body.comment_id || body.commentId || "", reason: body.reason || "", active: body.active !== false, nowMs: nowMs(), liveBroadcaster: hallLiveBroadcaster });
          return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
        }
        const mHallLiveStart = url.pathname.match(/^\/api\/admin\/halls\/([^/]+)\/live\/start$/);
        if (req.method === "POST" && mHallLiveStart) {
          const auth = authService.requireActiveAdmin(extractBearer(req), { allowWhenPasswordChangeRequired: false });
          if (!auth.ok) return sendJson(res, auth.status, { error: auth.code, message: auth.message }, nowMs());
          const body = await readJsonBody(req);
          const result = startHallLive(authService, {
            auth,
            hallId: decodeURIComponent(mHallLiveStart[1]),
            payload: body,
            nowMs: nowMs(),
            liveBroadcaster: hallLiveBroadcaster,
            discoveryBroadcaster: hallDiscoveryBroadcaster,
          });
          return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
        }
        const mHallLiveCtrl = url.pathname.match(/^\/api\/admin\/halls\/([^/]+)\/live\/([^/]+)\/control$/);
        if (req.method === "POST" && mHallLiveCtrl) {
          const auth = authService.requireActiveAdmin(extractBearer(req), { allowWhenPasswordChangeRequired: false });
          if (!auth.ok) return sendJson(res, auth.status, { error: auth.code, message: auth.message }, nowMs());
          const body = await readJsonBody(req);
          const result = controlHallLive(authService, {
            auth,
            hallId: decodeURIComponent(mHallLiveCtrl[1]),
            liveId: decodeURIComponent(mHallLiveCtrl[2]),
            action: body.action || "",
            payload: body,
            nowMs: nowMs(),
            liveBroadcaster: hallLiveBroadcaster,
            discoveryBroadcaster: hallDiscoveryBroadcaster,
          });
          return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
        }
        const mHallLiveJoin = url.pathname.match(/^\/api\/portal\/halls\/([^/]+)\/live\/([^/]+)\/join$/);
        if (req.method === "POST" && mHallLiveJoin) {
          const result = joinHallLive(authService, { hallId: decodeURIComponent(mHallLiveJoin[1]), liveId: decodeURIComponent(mHallLiveJoin[2]), userAuth: tryUserAuth(), guestToken: extractHallGuestToken(), nowMs: nowMs() });
          return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
        }
        const mHallSchedule = url.pathname.match(/^\/api\/admin\/halls\/([^/]+)\/schedule$/);
        if (req.method === "POST" && mHallSchedule) {
          const auth = authService.requireActiveAdmin(extractBearer(req), { allowWhenPasswordChangeRequired: false });
          if (!auth.ok) return sendJson(res, auth.status, { error: auth.code, message: auth.message }, nowMs());
          const body = await readJsonBody(req);
          const result = upsertHallSchedule(authService, { auth, hallId: decodeURIComponent(mHallSchedule[1]), payload: body, nowMs: nowMs() });
          return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
        }
        const mHallAnalytics = url.pathname.match(/^\/api\/admin\/halls\/([^/]+)\/analytics$/);
        if (req.method === "GET" && mHallAnalytics) {
          const auth = authService.requireActiveAdmin(extractBearer(req), { allowWhenPasswordChangeRequired: false });
          if (!auth.ok) return sendJson(res, auth.status, { error: auth.code, message: auth.message }, nowMs());
          const result = getHallAnalytics(authService, { auth, hallId: decodeURIComponent(mHallAnalytics[1]) });
          return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
        }
      }
      if (req.method === "GET" && url.pathname === "/api/admin/full-control/all-requests") {
        const result = authService.listCentralAllRequests({
          token: extractBearer(req),
          sectionKey: url.searchParams.get("sectionKey") || "ALL",
          subBranchKey: url.searchParams.get("subBranchKey") || "",
          requestKind: url.searchParams.get("requestKind") || "ALL",
          status: url.searchParams.get("status") || "ALL",
          search: url.searchParams.get("search") || url.searchParams.get("q") || "",
          sortBy: url.searchParams.get("sortBy") || "newest",
        });
        return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
      }
      if (req.method === "POST" && url.pathname === "/api/admin/full-control/all-requests/action") {
        const body = await readJsonBody(req);
        const result = authService.actOnCentralRequest({
          token: extractBearer(req),
          sourceType: body.sourceType || "",
          sourceId: body.sourceId || "",
          action: body.action || "",
          status: body.status || "",
          note: body.note || "",
          assignedTo: body.assignedTo !== undefined ? body.assignedTo : undefined,
        });
        return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
      }

      // --- BTMO NETWORK (TRACKS, CENTERS, INDIVIDUALS, REQUESTS, SUBSCRIPTIONS, DISPLAY CONFIG) ---
      if (req.method === "GET" && url.pathname === "/api/btmo/overview") {
        const result = authService.getBtmoPublicOverview();
        return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
      }
      if (req.method === "GET" && url.pathname === "/api/btmo/my-status") {
        const result = authService.getMyBtmoStatus({ token: extractBearer(req) });
        return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
      }
      if (req.method === "POST" && url.pathname === "/api/btmo/requests") {
        const body = await readJsonBody(req);
        const result = authService.submitBtmoRequest({
          token: extractBearer(req),
          trackType: body.trackType || "ACADEMY",
          serviceType: body.serviceType || "JOIN",
          body,
        });
        return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
      }
      if (req.method === "POST" && url.pathname === "/api/btmo/individual/request-delete") {
        const body = await readJsonBody(req);
        const result = authService.requestBtmoIndividualDeletion({
          token: extractBearer(req),
          individualId: body.individualId || "",
          reason: body.reason || "",
        });
        return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
      }
      if (req.method === "GET" && url.pathname === "/api/admin/btmo/workspace") {
        const result = authService.getAdminBtmoWorkspace({ token: extractBearer(req) });
        return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
      }
      if (req.method === "POST" && url.pathname === "/api/admin/btmo/centers") {
        const body = await readJsonBody(req);
        const result = authService.saveBtmoCenter({
          token: extractBearer(req),
          center: body?.center && typeof body.center === "object" ? body.center : body,
        });
        return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
      }
      if (req.method === "POST" && url.pathname === "/api/admin/btmo/centers/reorder") {
        const body = await readJsonBody(req);
        const result = authService.reorderBtmoCenters({
          token: extractBearer(req),
          orderedIds: Array.isArray(body.orderedIds) ? body.orderedIds : [],
        });
        return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
      }
      if ((req.method === "DELETE" || req.method === "POST") && url.pathname.startsWith("/api/admin/btmo/centers/")) {
        const trimmed = url.pathname.replace("/api/admin/btmo/centers/", "").replace(/\/delete$/, "");
        const centerId = decodeURIComponent(trimmed);
        const body = await readJsonBody(req).catch(() => ({}));
        const confirmParam = url.searchParams.get("confirm") === "true" || Boolean(body.confirmDelete);
        const result = authService.deleteBtmoCenter({
          token: extractBearer(req),
          centerId,
          confirmDelete: confirmParam,
          reason: body.reason || url.searchParams.get("reason") || "",
        });
        return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
      }
      if (req.method === "POST" && url.pathname === "/api/admin/btmo/individuals") {
        const body = await readJsonBody(req);
        const result = authService.saveBtmoIndividual({
          token: extractBearer(req),
          member: body?.member && typeof body.member === "object" ? body.member : body,
        });
        return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
      }
      if ((req.method === "DELETE" || req.method === "POST") && url.pathname.startsWith("/api/admin/btmo/individuals/")) {
        const trimmed = url.pathname.replace("/api/admin/btmo/individuals/", "").replace(/\/delete$/, "");
        const individualId = decodeURIComponent(trimmed);
        const body = await readJsonBody(req).catch(() => ({}));
        const confirmParam = url.searchParams.get("confirm") === "true" || Boolean(body.confirmDelete);
        const result = authService.deleteBtmoIndividual({
          token: extractBearer(req),
          individualId,
          confirmDelete: confirmParam,
          reason: body.reason || url.searchParams.get("reason") || "",
        });
        return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
      }
      if (req.method === "POST" && url.pathname.startsWith("/api/admin/btmo/requests/") && url.pathname.endsWith("/review")) {
        const requestId = decodeURIComponent(
          url.pathname.replace("/api/admin/btmo/requests/", "").replace(/\/review$/, "")
        );
        const body = await readJsonBody(req);
        const result = authService.reviewBtmoRequest({
          token: extractBearer(req),
          requestId,
          status: body.status || "",
          note: body.note || "",
        });
        return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
      }
      if (req.method === "POST" && url.pathname.startsWith("/api/admin/btmo/subscriptions/") && url.pathname.endsWith("/action")) {
        const subscriptionId = decodeURIComponent(
          url.pathname.replace("/api/admin/btmo/subscriptions/", "").replace(/\/action$/, "")
        );
        const body = await readJsonBody(req);
        const result = authService.manageBtmoSubscription({
          token: extractBearer(req),
          subscriptionId,
          action: body.action || "",
          reason: body.reason || "",
          status: body.status || "",
          startAtMs: body.startAtMs || 0,
          endAtMs: body.endAtMs || 0,
          days: body.days || 30,
        });
        return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
      }
      if ((req.method === "PUT" || req.method === "POST") && url.pathname === "/api/admin/btmo/display-config") {
        const body = await readJsonBody(req);
        const result = authService.saveBtmoDisplayConfig({
          token: extractBearer(req),
          displayConfig: body?.displayConfig && typeof body.displayConfig === "object" ? body.displayConfig : body,
        });
        return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
      }
      if ((req.method === "DELETE" || req.method === "POST") && url.pathname.startsWith("/api/admin/btmo/display-config/")) {
        const trimmed = url.pathname.replace("/api/admin/btmo/display-config/", "").replace(/\/delete$/, "");
        const itemId = decodeURIComponent(trimmed);
        const body = await readJsonBody(req).catch(() => ({}));
        const confirmParam = url.searchParams.get("confirm") === "true" || Boolean(body.confirmDelete);
        const result = authService.deleteBtmoDisplayItem({
          token: extractBearer(req),
          itemId,
          confirmDelete: confirmParam,
        });
        return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
      }

      // --- BTMO <-> MOK MEMBERSHIP GATE & PERFORMER APPLICATIONS ---
      if (req.method === "GET" && url.pathname === "/api/portal/btmo/membership-status") {
        const result = authService.getMyBtmoMembershipStatus({
          token: extractBearer(req),
        });
        return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
      }
      if (req.method === "GET" && url.pathname === "/api/portal/events/performer-applications/my") {
        const result = authService.listMyPerformerApplications({
          token: extractBearer(req),
          eventKey: url.searchParams.get("eventKey") || "",
        });
        return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
      }
      if (req.method === "POST" && url.pathname === "/api/portal/events/performer-applications") {
        const body = await readJsonBody(req);
        const result = authService.submitEventPerformerApplication({
          token: extractBearer(req),
          eventKey: body?.eventKey || "",
          formData: body?.formData && typeof body.formData === "object" ? body.formData : body,
        });
        return sendJson(
          res,
          result.status,
          result.ok
            ? result.data
            : {
                error: result.code,
                gateStatus: result.gateStatus || "",
                rejectionReason: result.rejectionReason || "",
                existingApplicationId: result.existingApplicationId || "",
                message: result.message,
              },
          nowMs()
        );
      }
      if (req.method === "GET" && url.pathname === "/api/admin/events/performer-applications") {
        const result = authService.listAdminPerformerApplications({
          token: extractBearer(req),
          eventKey: url.searchParams.get("eventKey") || "",
          status: url.searchParams.get("status") || "",
        });
        return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
      }
      if ((req.method === "POST" || req.method === "PATCH") && url.pathname.startsWith("/api/admin/events/performer-applications/")) {
        const applicationId = decodeURIComponent(
          url.pathname.replace("/api/admin/events/performer-applications/", "").replace(/\/review$/, "")
        );
        const body = await readJsonBody(req);
        const result = authService.reviewEventPerformerApplication({
          token: extractBearer(req),
          applicationId,
          status: body?.status || "",
          reviewerNotes: body?.reviewerNotes || body?.notes || "",
          rejectionReason: body?.rejectionReason || "",
        });
        return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
      }
      if (req.method === "GET" && url.pathname === "/api/admin/btmo/sync-logs") {
        const result = authService.listBtmoSyncLogs({
          token: extractBearer(req),
          userId: url.searchParams.get("userId") || "",
          status: url.searchParams.get("status") || "",
          limit: Number(url.searchParams.get("limit") || 100),
        });
        return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
      }
      if (req.method === "POST" && url.pathname.startsWith("/api/admin/btmo/sync-logs/") && url.pathname.endsWith("/retry")) {
        const syncLogId = decodeURIComponent(
          url.pathname.replace("/api/admin/btmo/sync-logs/", "").replace(/\/retry$/, "")
        );
        const result = authService.retryBtmoMembershipSyncLog({
          token: extractBearer(req),
          syncLogId,
        });
        return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
      }
      if (req.method === "GET" && url.pathname === "/api/admin/btmo/members-directory") {
        const result = authService.getAdminMembersDirectory({ token: extractBearer(req) });
        return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
      }
      if (req.method === "GET" && url.pathname.startsWith("/api/admin/btmo/members-directory/")) {
        const userId = decodeURIComponent(
          url.pathname.replace("/api/admin/btmo/members-directory/", "").trim()
        );
        const result = authService.getAdminMemberDossier({ token: extractBearer(req), userId });
        return sendJson(res, result.status, result.ok ? result.data : { error: result.code, message: result.message }, nowMs());
      }

      return sendJson(res, 404, { error: "NOT_FOUND", message: "مسیر یا منبع مورد نظر در سرور یافت نشد." });
    } catch (err) {
      res.__mokFlushBeforeSend = null;
      if (err instanceof PgStoreError) {
        return sendJson(
          res,
          err.status || 503,
          { error: err.code, message: err.message, retryable: Boolean(err.retryable) },
          nowMs()
        );
      }
      const errMsg = String(err?.message || "");
      if (errMsg === "Invalid JSON") {
        return sendJson(res, 400, { error: "INVALID_JSON", message: "بدنه درخواست JSON معتبر نیست." }, nowMs());
      }
      if (errMsg === "Payload too large") {
        return sendJson(res, 413, { error: "PAYLOAD_TOO_LARGE", message: "حجم درخواست بیش از حد مجاز است." }, nowMs());
      }
      const errCode = String(err?.code || "");
      if (
        errCode.startsWith("08") ||
        errCode.startsWith("22") ||
        errCode.startsWith("23") ||
        errCode.startsWith("28") ||
        errCode.startsWith("42") ||
        errCode.startsWith("53") ||
        errCode.startsWith("57") ||
        errCode === "ECONNREFUSED" ||
        errCode === "ETIMEDOUT"
      ) {
        const mapped = mapPgError(err, "request");
        return sendJson(
          res,
          mapped.status || 503,
          { error: mapped.code, message: mapped.message, retryable: Boolean(mapped.retryable) },
          nowMs()
        );
      }
      return sendJson(
        res,
        500,
        { error: "INTERNAL_ERROR", message: sanitizePgMessage(errMsg || "خطای داخلی سرور رخ داد.") },
        nowMs()
      );
    }
  });

  server.on("upgrade", (req, socket) => {
    const upgradeUrl = new URL(req.url || "/", "http://localhost");
    if (upgradeUrl.pathname === "/ws/chat") {
      chatCoordinator.handleUpgrade(req, socket);
    } else if (upgradeUrl.pathname === "/ws/hall-live") {
      hallLiveWs.handleUpgrade(req, socket);
    } else if (upgradeUrl.pathname === "/ws/live-rooms") {
      videoRoomWs.handleUpgrade(req, socket);
    } else {
      sfuCoordinator.handleUpgrade(req, socket);
    }
  });

  return server;
}

export { createBetmoHttpServer as createBtmoHttpServer };

if (import.meta.url === `file://${process.argv[1]}`) {
  (async () => {
    if (defaultMode === "postgresql") {
      if (!defaultPgStore) {
        throw new PgStoreError(
          "PG_STORE_REQUIRED",
          "راه‌اندازی در حالت PostgreSQL بدون pgStore مجاز نیست.",
          { status: 500 }
        );
      }
      const pingInfo = await defaultPgStore.ping();
      console.log(
        `[BTMO PG] Connected to database "${pingInfo.databaseName}" (PostgreSQL ${pingInfo.serverVersion}, ${pingInfo.latencyMs}ms)`
      );
      const initInfo = await defaultService.initFromPostgres();
      console.log(
        `[BTMO PG] Snapshot initialized: existed=${initInfo.snapshotExisted}`
      );
    }
    const bootResult = await defaultService.bootstrapOwnerIfNeeded({
      username: process.env.BOOTSTRAP_ADMIN_USERNAME,
      initialPassword: process.env.BOOTSTRAP_ADMIN_INITIAL_PASSWORD,
    });
    if (defaultMode === "postgresql" && typeof defaultService.flushPersistence === "function") {
      await defaultService.flushPersistence();
    }
    console.log(`[BTMO Auth] Storage mode: ${defaultMode}`);
    console.log("[BTMO Auth] Bootstrap check:", bootResult.created ? "Owner created" : bootResult.reason);
    const server = createBetmoHttpServer(defaultService, defaultMode);
    server.listen(PORT, () => {
      console.log(`[BTMO Auth] Listening on port ${PORT}`);
      const reminderInterval = setInterval(() => {
        defaultService.dispatchDueEventReminders()
          .then(() => (defaultMode === "postgresql" ? defaultService.flushPersistence() : null))
          .catch((err) => {
            console.error("[BTMO Events] Reminder dispatch error:", sanitizePgMessage(err?.message || err));
          });
      }, 5 * 60 * 1000);
      reminderInterval.unref?.();
      const updateScheduleInterval = setInterval(() => {
        try {
          if (typeof defaultService.evaluateScheduledAppUpdate === "function") {
            defaultService.evaluateScheduledAppUpdate();
            if (defaultMode === "postgresql" && typeof defaultService.flushPersistence === "function") {
              defaultService.flushPersistence().catch((err) => {
                console.error("[MOK Update] Persist error:", sanitizePgMessage(err?.message || err));
              });
            }
          }
        } catch (err) {
          console.error("[MOK Update] Scheduler error:", sanitizePgMessage(err?.message || err));
        }
      }, 30 * 1000);
      updateScheduleInterval.unref?.();
      const hallScheduleInterval = setInterval(() => {
        try {
          const res = evaluateMusicHallSchedules(defaultService, Date.now());
          if (res.mutated > 0 && defaultMode === "postgresql" && typeof defaultService.flushPersistence === "function") {
            defaultService.flushPersistence().catch((err) => {
              console.error("[MOK Halls] Schedule persist error:", sanitizePgMessage(err?.message || err));
            });
          }
        } catch (err) {
          console.error("[MOK Halls] Scheduler error:", sanitizePgMessage(err?.message || err));
        }
      }, 15 * 1000);
      hallScheduleInterval.unref?.();
    });

    const shutdown = async (signal) => {
      console.log(`[BTMO Auth] Received ${signal}, shutting down gracefully...`);
      server.close(async () => {
        try {
          if (defaultMode === "postgresql" && typeof defaultService.flushPersistence === "function") {
            await defaultService.flushPersistence();
          }
          if (defaultPgStore) {
            await defaultPgStore.close();
          }
        } catch (err) {
          console.error("[BTMO PG] Shutdown error:", sanitizePgMessage(err?.message || err));
        } finally {
          process.exit(0);
        }
      });
    };
    process.once("SIGTERM", () => { void shutdown("SIGTERM"); });
    process.once("SIGINT", () => { void shutdown("SIGINT"); });
  })().catch((err) => {
    console.error("[BTMO Auth] Startup error:", sanitizePgMessage(err?.message || err));
    process.exit(1);
  });
}
