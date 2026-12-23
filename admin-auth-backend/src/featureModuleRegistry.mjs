/**
 * Centralized registry describing MOK backend feature modules, dependencies,
 * and owned API prefixes so optional modules can be safely audited or disabled
 * without leaving dangling references.
 */
export const MOK_BACKEND_MODULES = Object.freeze([
  Object.freeze({
    id: "core_auth",
    titleFa: "احراز هویت و نشست‌ها",
    optional: false,
    files: Object.freeze(["src/authCore.mjs"]),
    apiPrefixes: Object.freeze(["/api/auth/", "/api/time"]),
    dependencies: Object.freeze([]),
    enabledByDefault: true,
  }),
  Object.freeze({
    id: "admin_crm",
    titleFa: "پنل مدیریت و CRM",
    optional: false,
    files: Object.freeze(["src/adminCrmModule.mjs", "src/unifiedAdminModule.mjs"]),
    apiPrefixes: Object.freeze(["/api/admin/"]),
    dependencies: Object.freeze(["core_auth"]),
    enabledByDefault: true,
  }),
  Object.freeze({
    id: "support_tickets",
    titleFa: "تیکت‌های پشتیبانی",
    optional: true,
    files: Object.freeze(["src/adminCrmModule.mjs"]),
    apiPrefixes: Object.freeze(["/api/portal/tickets", "/api/admin/tickets"]),
    dependencies: Object.freeze(["core_auth"]),
    enabledByDefault: true,
  }),
  Object.freeze({
    id: "chat_realtime",
    titleFa: "گفتگوی لحظه‌ای",
    optional: true,
    files: Object.freeze(["src/chatSocketServer.mjs"]),
    apiPrefixes: Object.freeze(["/api/chat", "/ws/chat"]),
    dependencies: Object.freeze(["core_auth"]),
    enabledByDefault: true,
  }),
  Object.freeze({
    id: "live_audio_rooms",
    titleFa: "اتاق‌های صوتی زنده",
    optional: true,
    files: Object.freeze(["src/audioRoomModule.mjs", "src/audioSfuServer.mjs", "src/liveMediaCore.mjs"]),
    apiPrefixes: Object.freeze(["/api/audio-rooms", "/ws/audio"]),
    dependencies: Object.freeze(["core_auth"]),
    enabledByDefault: true,
  }),
  Object.freeze({
    id: "live_video_rooms",
    titleFa: "اتاق‌های لایو تصویری و صوتی",
    optional: true,
    files: Object.freeze(["src/videoRoomModule.mjs", "src/liveMediaCore.mjs"]),
    apiPrefixes: Object.freeze(["/api/live-rooms", "/ws/live-rooms"]),
    dependencies: Object.freeze(["core_auth"]),
    enabledByDefault: true,
  }),
  Object.freeze({
    id: "social_spaces",
    titleFa: "فضاهای اجتماعی",
    optional: true,
    files: Object.freeze(["src/socialSpaceModule.mjs", "src/socialSpaceHandlers.mjs"]),
    apiPrefixes: Object.freeze(["/api/social-spaces"]),
    dependencies: Object.freeze(["core_auth"]),
    enabledByDefault: true,
  }),
  Object.freeze({
    id: "social_events",
    titleFa: "تقویم و رویدادها",
    optional: true,
    files: Object.freeze(["src/socialEventModule.mjs"]),
    apiPrefixes: Object.freeze(["/api/social-events"]),
    dependencies: Object.freeze(["core_auth"]),
    enabledByDefault: true,
  }),
  Object.freeze({
    id: "barg_rizan_videos",
    titleFa: "ویدئوهای برگ‌ریزان",
    optional: true,
    files: Object.freeze(["src/bargRizanVideoModule.mjs"]),
    apiPrefixes: Object.freeze(["/api/barg-rizan/videos"]),
    dependencies: Object.freeze(["core_auth"]),
    enabledByDefault: true,
  }),
  Object.freeze({
    id: "btmo_network",
    titleFa: "شبکه تشکل‌ها",
    optional: true,
    files: Object.freeze(["src/btmoNetworkModule.mjs"]),
    apiPrefixes: Object.freeze(["/api/btmo-network"]),
    dependencies: Object.freeze(["core_auth"]),
    enabledByDefault: true,
  }),
  Object.freeze({
    id: "unified_membership",
    titleFa: "عضویت یکپارچه",
    optional: true,
    files: Object.freeze(["src/unifiedMembershipModule.mjs", "src/sectionMembershipModule.mjs"]),
    apiPrefixes: Object.freeze(["/api/membership"]),
    dependencies: Object.freeze(["core_auth"]),
    enabledByDefault: true,
  }),
  Object.freeze({
    id: "team_forum_access",
    titleFa: "دسترسی تالار تیم",
    optional: true,
    files: Object.freeze(["src/teamForumAccessModule.mjs"]),
    apiPrefixes: Object.freeze(["/api/team-forum"]),
    dependencies: Object.freeze(["core_auth"]),
    enabledByDefault: true,
  }),
  Object.freeze({
    id: "recovery_backup",
    titleFa: "پشتیبان‌گیری و بازیابی",
    optional: true,
    files: Object.freeze(["src/recoveryModule.mjs", "src/xlsxBuilder.mjs"]),
    apiPrefixes: Object.freeze(["/api/admin/backup", "/api/admin/export"]),
    dependencies: Object.freeze(["admin_crm"]),
    enabledByDefault: true,
  }),
]);

export function parseDisabledModuleIds(envValue = process.env.MOK_DISABLED_MODULES || "") {
  return new Set(
    String(envValue || "")
      .split(",")
      .map((item) => item.trim().toLowerCase())
      .filter(Boolean)
  );
}

export function hasBackendCircularDependencies(modules = MOK_BACKEND_MODULES) {
  const byId = new Map(modules.map((m) => [m.id, m]));
  const visiting = new Set();
  const visited = new Set();

  function dfs(id) {
    if (visited.has(id)) return false;
    if (visiting.has(id)) return true;
    visiting.add(id);
    const mod = byId.get(id);
    if (mod) {
      for (const dep of mod.dependencies || []) {
        if (dfs(dep)) return true;
      }
    }
    visiting.delete(id);
    visited.add(id);
    return false;
  }

  for (const mod of modules) {
    if (dfs(mod.id)) return true;
  }
  return false;
}

export function evaluateBackendModuleDisable(targetId, disabledSet = new Set(), modules = MOK_BACKEND_MODULES) {
  const byId = new Map(modules.map((m) => [m.id, m]));
  const target = byId.get(String(targetId || "").trim().toLowerCase());
  if (!target) {
    return { ok: false, canDisableSafely: false, reason: "MODULE_NOT_FOUND", blockingDependents: [] };
  }
  if (!target.optional) {
    return { ok: false, canDisableSafely: false, reason: "CORE_MODULE_PROTECTED", blockingDependents: [] };
  }
  const blockingDependents = modules
    .filter((m) => !disabledSet.has(m.id) && (m.dependencies || []).includes(target.id))
    .map((m) => m.id);
  return {
    ok: true,
    canDisableSafely: blockingDependents.length === 0,
    reason: blockingDependents.length === 0 ? "SAFE_TO_DISABLE" : "HAS_ACTIVE_DEPENDENTS",
    blockingDependents,
  };
}
