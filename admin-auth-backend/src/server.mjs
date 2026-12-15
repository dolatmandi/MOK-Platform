import http from "node:http";
import { BtmoAuthService } from "./authCore.mjs";
import { createPortalMediaStore } from "./mediaStore.mjs";
import { AudioRoomSfuCoordinator } from "./audioSfuServer.mjs";
import { ChatSocketCoordinator } from "./chatSocketServer.mjs";

const PORT = Number(process.env.PORT || 8080);

export function createConfiguredAuthService() {
  return {
    mode: "local-json",
    service: new BtmoAuthService({
      storePath: process.env.ADMIN_STORE_PATH || "./data/admin-auth-store.json",
      tokenSecret: process.env.ADMIN_TOKEN_SECRET,
    }),
  };
}

const { mode: defaultMode, service: defaultService } = createConfiguredAuthService();
const defaultMediaStore = createPortalMediaStore(process.env.PORTAL_MEDIA_DIR || "./data/media");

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

function sendJson(res, status, body, nowMs = Date.now()) {
  res.writeHead(status, {
    "Content-Type": "application/json; charset=utf-8",
    "Cache-Control": "no-store",
    "X-Content-Type-Options": "nosniff",
    "X-Server-Epoch-Ms": String(nowMs),
  });
  res.end(JSON.stringify(body));
}

function extractBearer(req) {
  const header = req.headers.authorization || "";
  return header.startsWith("Bearer ") ? header.slice(7).trim() : "";
}

export function createBetmoHttpServer(authService = defaultService, storageMode = defaultMode, mediaStore = defaultMediaStore) {
  const nowMs = () => (typeof authService?.nowFn === "function" ? authService.nowFn() : Date.now());
  const sfuCoordinator = new AudioRoomSfuCoordinator(authService);
  if (typeof authService?.setAudioRoomBroadcaster === "function") {
    authService.setAudioRoomBroadcaster((roomId, event) => sfuCoordinator.broadcastRoomEvent(roomId, event));
  }
  const chatCoordinator = new ChatSocketCoordinator(authService);
  if (typeof authService?.setChatBroadcaster === "function") {
    authService.setChatBroadcaster((event) => chatCoordinator.dispatchEvent(event));
  }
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

    if (req.method === "GET" && url.pathname === "/health") {
      return sendJson(res, 200, { ok: true, platform: "BTMO", storageMode, serverNowMs: nowMs() }, nowMs());
    }

    if (req.method === "GET" && url.pathname === "/api/time") {
      const result = typeof authService.getServerTime === "function"
        ? await authService.getServerTime()
        : { ok: true, status: 200, data: { serverNowMs: nowMs(), iso: new Date(nowMs()).toISOString() } };
      return sendJson(res, result.status, result.data, result.data?.serverNowMs ?? nowMs());
    }

    try {
      // --- NORMAL USER & AMBASSADOR ROUTES (MOBILE + PASSWORD, NO GMAIL, NO OTP) ---
      if (req.method === "POST" && url.pathname === "/api/auth/register") {
        const body = await readJsonBody(req);
        const result = await authService.registerUser({
          firstName: body.firstName,
          lastName: body.lastName,
          phone: body.phone,
          nationalId: body.nationalId,
          password: body.password,
          confirmPassword: body.confirmPassword,
          publicUsername: body.publicUsername,
          role: body.role,
          organizationId: body.organizationId,
          position: body.position,
          ageGroup: body.ageGroup,
          primaryInstrument: body.primaryInstrument,
          goalSummary: body.goalSummary,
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
          nationalCode: body.nationalCode,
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

      if (req.method === "PATCH" && url.pathname === "/api/admin/me/profile") {
        const body = await readJsonBody(req);
        const result = await authService.updateOwnAdminProfile({
          token: extractBearer(req),
          displayTitle: body.displayTitle,
          firstName: body.firstName,
          lastName: body.lastName,
          phone: body.phone,
          nationalCode: body.nationalCode,
          membershipCategory: body.membershipCategory,
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "PATCH" && url.pathname.startsWith("/api/admin/admins/")) {
        const targetUsername = decodeURIComponent(url.pathname.replace("/api/admin/admins/", ""));
        const body = await readJsonBody(req);
        const result = await authService.updateAdminRole({
          token: extractBearer(req),
          targetUsername,
          newRole: body.role,
          permissions: body.permissions,
          isRevoked: body.isRevoked,
          managedOrganizationId: body.managedOrganizationId,
          displayTitle: body.displayTitle,
          firstName: body.firstName,
          lastName: body.lastName,
          phone: body.phone,
          nationalCode: body.nationalCode,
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
        const targetUsername = decodeURIComponent(url.pathname.replace("/api/admin/admins/", ""));
        const preserveUser = url.searchParams.get("preserveUser") !== "false";
        const result = await authService.removeAdmin({
          token: extractBearer(req),
          targetUsername,
          preserveUserAccount: preserveUser,
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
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

      if (req.method === "PATCH" && url.pathname.startsWith("/api/admin/users/") && url.pathname.endsWith("/profile")) {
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

      if (req.method === "GET" && url.pathname === "/api/admin/session") {
        const check = await authService.requireActiveAdmin(extractBearer(req), {
          allowWhenPasswordChangeRequired: false,
        });
        if (!check.ok) {
          return sendJson(res, check.status, { error: check.code, message: check.message });
        }
        return sendJson(res, 200, {
          username: check.admin.username,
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

      if (req.method === "POST" && url.pathname === "/api/portal/requests") {
        const body = await readJsonBody(req);
        const result = await authService.submitUserRequest({
          token: extractBearer(req),
          ...body,
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
      }

      if (req.method === "GET" && url.pathname === "/api/portal/requests") {
        const result = await authService.listRequests({ token: extractBearer(req) });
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
          submissionKind: body.submissionKind,
          proposedTopic: body.proposedTopic,
          notes: body.notes,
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

      if (req.method === "GET" && url.pathname === "/api/portal/team-forum/access") {
        const result = await authService.getTeamForumAccess({ token: extractBearer(req) });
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
          grant: body.grant !== false,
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

      if (req.method === "POST" && url.pathname === "/api/portal/media/upload") {
        const token = extractBearer(req);
        const auth = await authService.verifyToken(token);
        if (!auth.ok) {
          return sendJson(res, auth.status, { error: auth.code, message: auth.message });
        }
        const body = await readJsonBody(req, 72 * 1024 * 1024);
        const actorId = auth.audience === "user"
          ? (auth.user?.userId || auth.user?.id || "")
          : `admin:${auth.admin?.username || ""}`;
        let visibility = "public";
        let scopeId = "";
        let isPrivateMedia = false;

        const folderClean = String(body.folder || "cms-media").trim().toLowerCase();
        if (body.ticketId && typeof authService.canAccessSupportTicket === "function") {
          const ticketAccess = await authService.canAccessSupportTicket({ token, ticketId: body.ticketId });
          if (!ticketAccess.ok) {
            return sendJson(res, ticketAccess.status, { error: ticketAccess.code, message: ticketAccess.message });
          }
          visibility = "ticket";
          scopeId = String(body.ticketId).trim();
          isPrivateMedia = true;
        } else if (body.roomId && typeof authService.canAccessChatRoom === "function") {
          const roomAccess = await authService.canAccessChatRoom({ token, roomId: body.roomId });
          if (!roomAccess.ok) {
            return sendJson(res, roomAccess.status, { error: roomAccess.code, message: roomAccess.message });
          }
          if (roomAccess.data?.isPrivate) {
            visibility = "room";
            scopeId = roomAccess.data.roomId || String(body.roomId).trim();
            isPrivateMedia = true;
          }
        } else if (folderClean === "chat-wallpapers" || folderClean === "chat-backgrounds") {
          visibility = "private_owner";
          scopeId = actorId;
          isPrivateMedia = true;
        }

        const saved = mediaStore.saveBase64Media({
          fileName: body.fileName,
          mimeType: body.mimeType,
          base64Data: body.base64Data,
          folder: body.folder || "cms-media",
          visibility,
          scopeId,
          ownerUserId: actorId,
        });
        return sendJson(
          res,
          saved.status,
          saved.ok
            ? (visibility === "ticket"
                ? { ...saved.data, rawUrl: saved.data.url, url: saved.data.signedUrl }
                : saved.data)
            : { error: saved.code, message: saved.message }
        );
      }

      if (req.method === "DELETE" && url.pathname.startsWith("/api/portal/media/")) {
        const auth = await authService.verifyToken(extractBearer(req));
        if (!auth.ok) {
          return sendJson(res, auth.status, { error: auth.code, message: auth.message });
        }
        const mediaId = decodeURIComponent(url.pathname.replace("/api/portal/media/", ""));
        const existingMedia = mediaStore.readMediaById(mediaId);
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
        if (!isManagement && !isOwner) {
          return sendJson(res, 403, { error: "FORBIDDEN", message: "تنها مالک فایل یا مدیران مجاز می‌توانند فایل‌های رسانه‌ای را حذف کنند." });
        }
        const removed = mediaStore.deleteMediaById(mediaId);
        return sendJson(
          res,
          removed.status,
          removed.ok ? removed.data : { error: removed.code, message: removed.message }
        );
      }

      if (req.method === "GET" && url.pathname.startsWith("/api/portal/media/")) {
        const mediaId = decodeURIComponent(url.pathname.replace("/api/portal/media/", ""));
        const media = mediaStore.readMediaById(mediaId);
        if (!media) {
          return sendJson(res, 404, { error: "MEDIA_NOT_FOUND", message: "فایل یافت نشد." });
        }
        const meta = media.meta || { visibility: "public", scopeId: "" };
        const isRestricted = meta.visibility === "ticket" || meta.visibility === "room" || meta.visibility === "private_owner";
        if (isRestricted) {
          const accessSig = url.searchParams.get("access") || "";
          const expParam = url.searchParams.get("exp") || "";
          const validSignedQuery = meta.visibility === "ticket" && mediaStore.verifyMediaQuery(mediaId, accessSig, expParam);
          if (!validSignedQuery) {
            const token = extractBearer(req);
            if (!token) {
              return sendJson(res, 403, { error: "MEDIA_ACCESS_DENIED", message: "دسترسی به این فایل خصوصی مجاز نیست." });
            }
            if (meta.visibility === "ticket") {
              const ticketAccess = typeof authService.canAccessSupportTicket === "function"
                ? await authService.canAccessSupportTicket({ token, ticketId: meta.scopeId })
                : { ok: false };
              if (!ticketAccess.ok) {
                return sendJson(res, 403, { error: "MEDIA_ACCESS_DENIED", message: "فقط صاحب تیکت یا تیم پشتیبانی به فایل تیکت دسترسی دارد." });
              }
            } else if (meta.visibility === "room") {
              const roomAccess = typeof authService.canAccessChatRoom === "function"
                ? await authService.canAccessChatRoom({ token, roomId: meta.scopeId })
                : { ok: false };
              if (!roomAccess.ok) {
                return sendJson(res, 403, { error: "MEDIA_ACCESS_DENIED", message: "دسترسی به فایل اتاق گفتگو مجاز نیست." });
              }
            } else if (meta.visibility === "private_owner") {
              const ownerAuth = await authService.verifyToken(token);
              if (!ownerAuth.ok) {
                return sendJson(res, 403, { error: "MEDIA_ACCESS_DENIED", message: "احراز هویت برای دریافت این فایل الزامی است." });
              }
              const viewerActorId = ownerAuth.audience === "user"
                ? (ownerAuth.user?.userId || ownerAuth.user?.id || "")
                : `admin:${ownerAuth.admin?.username || ""}`;
              const isOwnerViewer = Boolean(viewerActorId && meta.ownerUserId && viewerActorId === meta.ownerUserId);
              const isHighAdmin = ownerAuth.audience === "admin" && ownerAuth.admin?.role === "Owner";
              if (!isOwnerViewer && !isHighAdmin) {
                return sendJson(res, 403, { error: "MEDIA_ACCESS_DENIED", message: "این فایل خصوصی متعلق به کاربر دیگری است." });
              }
            }
          }
        }
        const cacheControl = isRestricted ? "private, no-store" : "public, max-age=86400";
        const total = media.buffer.length;
        const rangeHeader = req.headers.range;
        if (rangeHeader && /^bytes=\d*-\d*$/i.test(rangeHeader)) {
          const [startStr, endStr] = rangeHeader.replace(/bytes=/i, "").split("-");
          const start = startStr ? parseInt(startStr, 10) : 0;
          const end = endStr ? Math.min(parseInt(endStr, 10), total - 1) : total - 1;
          if (Number.isNaN(start) || Number.isNaN(end) || start > end || start >= total) {
            res.writeHead(416, { "Content-Range": `bytes */${total}` });
            return res.end();
          }
          const chunk = media.buffer.subarray(start, end + 1);
          res.writeHead(206, {
            "Content-Type": media.mimeType,
            "Content-Range": `bytes ${start}-${end}/${total}`,
            "Accept-Ranges": "bytes",
            "Content-Length": String(chunk.length),
            "Cache-Control": cacheControl,
            "X-Content-Type-Options": "nosniff",
          });
          return res.end(chunk);
        }
        res.writeHead(200, {
          "Content-Type": media.mimeType,
          "Content-Length": String(total),
          "Accept-Ranges": "bytes",
          "Cache-Control": cacheControl,
          "X-Content-Type-Options": "nosniff",
        });
        return res.end(media.buffer);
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

      // --- PORTAL CONFIG, SYNC, TICKETS, NOTIFICATIONS, STATS ---
      if (req.method === "GET" && url.pathname === "/api/portal/sync") {
        const result = typeof authService.getPortalSync === "function"
          ? await authService.getPortalSync()
          : { ok: false, status: 501, code: "NOT_IMPLEMENTED", message: "همگام‌سازی فعال نیست." };
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message },
          nowMs()
        );
      }

      if (req.method === "GET" && url.pathname === "/api/portal/config") {
        const result = await authService.getPortalConfig();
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

      if (req.method === "PATCH" && url.pathname.startsWith("/api/admin/tickets/")) {
        const ticketId = decodeURIComponent(url.pathname.replace("/api/admin/tickets/", ""));
        const body = await readJsonBody(req);
        const result = await authService.updateAdminTicket({
          token: extractBearer(req),
          ticketId,
          status: body.status,
          priority: body.priority,
          assignedAdminUsername: body.assignedAdminUsername,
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
          nationalId: body.nationalId,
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
          nationalId: body.nationalId,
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
          allowResubmit: body.allowResubmit,
        });
        return sendJson(
          res,
          result.status,
          result.ok ? result.data : { error: result.code, message: result.message }
        );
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

      if (req.method === "POST" && url.pathname === "/api/admin/crm/members/bulk-action") {
        const body = await readJsonBody(req);
        const result = await authService.bulkCrmMemberAction({
          token: extractBearer(req),
          userIds: body.userIds,
          action: body.action,
          adminNote: body.adminNote,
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
          allowResubmit: body.allowResubmit,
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

      return sendJson(res, 404, { error: "NOT_FOUND" });
    } catch (err) {
      return sendJson(res, 400, { error: "BAD_REQUEST", message: err.message });
    }
  });

  server.on("upgrade", (req, socket) => {
    const upgradeUrl = new URL(req.url || "/", "http://localhost");
    if (upgradeUrl.pathname === "/ws/chat") {
      chatCoordinator.handleUpgrade(req, socket);
    } else {
      sfuCoordinator.handleUpgrade(req, socket);
    }
  });

  return server;
}

export { createBetmoHttpServer as createBtmoHttpServer };

if (import.meta.url === `file://${process.argv[1]}`) {
  (async () => {
    const bootResult = await defaultService.bootstrapOwnerIfNeeded({
      username: process.env.BOOTSTRAP_ADMIN_USERNAME,
      initialPassword: process.env.BOOTSTRAP_ADMIN_INITIAL_PASSWORD,
    });
    console.log(`[BTMO Auth] Storage mode: ${defaultMode}`);
    console.log("[BTMO Auth] Bootstrap check:", bootResult.created ? "Owner created" : bootResult.reason);
    const server = createBetmoHttpServer(defaultService, defaultMode);
    server.listen(PORT, () => {
      console.log(`[BTMO Auth] Listening on port ${PORT}`);
    });
  })().catch((err) => {
    console.error("[BTMO Auth] Startup error:", err);
    process.exit(1);
  });
}
