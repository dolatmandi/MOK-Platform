import http from "node:http";
import { BtmoAuthService } from "./authCore.mjs";
import { SupabaseBtmoAuthService } from "./supabaseAuthService.mjs";

const PORT = Number(process.env.PORT || 8080);

export function createConfiguredAuthService() {
  const supabaseUrl = (process.env.SUPABASE_URL || "").trim();
  const secretKey = (process.env.SUPABASE_SECRET_KEY || "").trim();
  if (supabaseUrl && secretKey && !supabaseUrl.includes("YOUR_PROJECT_REF")) {
    return {
      mode: "supabase",
      service: new SupabaseBtmoAuthService({
        supabaseUrl,
        secretKey,
        tokenSecret: process.env.ADMIN_TOKEN_SECRET,
        supabaseJwtSecret: process.env.SUPABASE_JWT_SECRET,
      }),
    };
  }
  return {
    mode: "local-json",
    service: new BtmoAuthService({
      storePath: process.env.ADMIN_STORE_PATH || "./data/admin-auth-store.json",
      tokenSecret: process.env.ADMIN_TOKEN_SECRET,
    }),
  };
}

const { mode: defaultMode, service: defaultService } = createConfiguredAuthService();

function readJsonBody(req) {
  return new Promise((resolve, reject) => {
    let raw = "";
    req.on("data", (chunk) => {
      raw += chunk;
      if (raw.length > 64 * 1024) {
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

export function createBetmoHttpServer(authService = defaultService, storageMode = defaultMode) {
  const nowMs = () => (typeof authService?.nowFn === "function" ? authService.nowFn() : Date.now());
  return http.createServer(async (req, res) => {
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
          password: body.password,
          confirmPassword: body.confirmPassword,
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

      if (req.method === "POST" && url.pathname === "/api/portal/chat/messages") {
        const body = await readJsonBody(req);
        const result = await authService.postChatMessage({ token: extractBearer(req), ...body });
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

      if (req.method === "POST" && url.pathname.startsWith("/api/portal/tickets/") && url.pathname.endsWith("/messages")) {
        const ticketId = decodeURIComponent(
          url.pathname.replace("/api/portal/tickets/", "").replace(/\/messages$/, "")
        );
        const body = await readJsonBody(req);
        const result = await authService.replySupportTicket({
          token: extractBearer(req),
          ticketId,
          body: body.body,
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

      if (req.method === "GET" && url.pathname === "/api/portal/notifications") {
        const result = await authService.listNotifications({ token: extractBearer(req) });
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

      return sendJson(res, 404, { error: "NOT_FOUND" });
    } catch (err) {
      return sendJson(res, 400, { error: "BAD_REQUEST", message: err.message });
    }
  });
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
