import crypto from "node:crypto";

export const APP_STRUCTURE_CONFIG_KEY = "mok_app_structure";
export const APP_STRUCTURE_HISTORY_KEY = "mok_app_structure_history";

export const ALLOWED_PLACEMENTS = new Set([
  "HOME_FEATURED",
  "HOME_GRID",
  "HOME_EXTRA",
  "PROGRAMS",
  "SUBMENU",
  "DRAWER",
]);

export const ALLOWED_TARGET_TYPES = new Set([
  "INTERNAL_ROUTE",
  "DYNAMIC_PAGE",
  "SUBMENU",
  "EXTERNAL_URL",
  "SECTION",
]);

export const ALLOWED_ROLES = new Set([
  "ALL",
  "AUTHENTICATED",
  "MEMBER",
  "ADMIN",
  "OWNER",
]);

export const ALLOWED_ICON_KEYS = new Set([
  "library_music",
  "video_library",
  "storefront",
  "groups",
  "verified_user",
  "event",
  "school",
  "healing",
  "graphic_eq",
  "support_agent",
  "hub",
  "music_note",
  "stadium",
  "article",
  "campaign",
  "star",
  "folder",
  "dashboard",
  "info",
  "explore",
  "schedule",
  "auto_awesome",
  "workspace_premium",
  "mic",
  "newspaper",
  "headphones",
]);

const MAX_NODES = 250;
const MAX_HISTORY_REVISIONS = 15;
const ROLE_RANK = {
  ALL: 0,
  AUTHENTICATED: 1,
  MEMBER: 2,
  ADMIN: 3,
  OWNER: 4,
};

export function createDefaultAppStructureNodes(nowMs = Date.now()) {
  const mk = (overrides) => ({
    id: overrides.id,
    parentId: overrides.parentId || "",
    title: overrides.title,
    subtitle: overrides.subtitle || "",
    description: overrides.description || "",
    iconKey: overrides.iconKey || "folder",
    imageUrl: overrides.imageUrl || "",
    bannerUrl: overrides.bannerUrl || "",
    placement: overrides.placement || "HOME_GRID",
    targetType: overrides.targetType || "INTERNAL_ROUTE",
    targetRoute: overrides.targetRoute || "",
    accentHex: overrides.accentHex || "",
    sortOrder: overrides.sortOrder ?? 0,
    enabled: overrides.enabled !== false,
    visibleToRoles: overrides.visibleToRoles || ["ALL"],
    isSystem: Boolean(overrides.isSystem),
    updatedAtEpochMs: nowMs,
    updatedBy: "system_default",
  });

  return [
    mk({
      id: "home_clubs_featured",
      title: "باشگاه‌ها",
      subtitle: "به تولیدات موسیقی کرمانشاه گوش بسپارید.",
      iconKey: "video_library",
      placement: "HOME_FEATURED",
      targetType: "INTERNAL_ROUTE",
      targetRoute: "clubs",
      sortOrder: 0,
      isSystem: true,
    }),
    mk({
      id: "home_active_ensembles_featured",
      title: "گروه‌نوازی‌های فعال",
      subtitle: "دسترسی سریع به گروه‌نوازی‌ها و ارکسترهای فعال MOK",
      iconKey: "library_music",
      placement: "HOME_FEATURED",
      targetType: "INTERNAL_ROUTE",
      targetRoute: "active-ensembles",
      sortOrder: 1,
      isSystem: true,
    }),
    mk({
      id: "grid_band",
      title: "گروه‌نوازی",
      iconKey: "library_music",
      placement: "HOME_GRID",
      targetRoute: "band",
      sortOrder: 0,
      isSystem: true,
    }),
    mk({
      id: "grid_stores",
      title: "نمایشگاه موسیقی",
      iconKey: "storefront",
      placement: "HOME_GRID",
      targetRoute: "stores",
      sortOrder: 1,
      isSystem: true,
    }),
    mk({
      id: "grid_community",
      title: "تشکل‌ها",
      iconKey: "groups",
      placement: "HOME_GRID",
      targetRoute: "community",
      sortOrder: 2,
      isSystem: true,
    }),
    mk({
      id: "grid_paykarha",
      title: "پای‌کارها",
      iconKey: "verified_user",
      placement: "HOME_GRID",
      targetRoute: "paykarha",
      sortOrder: 3,
      isSystem: true,
    }),
    mk({
      id: "grid_programs",
      title: "برنامه‌ها",
      iconKey: "event",
      placement: "HOME_GRID",
      targetRoute: "programs",
      sortOrder: 4,
      isSystem: true,
    }),
    mk({
      id: "sub_workshops",
      parentId: "grid_programs",
      title: "کارگاه‌ها",
      subtitle: "کارگاه‌های آموزشی و مهارتی فعال",
      iconKey: "school",
      placement: "PROGRAMS",
      targetRoute: "programs:workshops",
      sortOrder: 0,
      isSystem: true,
    }),
    mk({
      id: "grid_clinic_music",
      title: "CLINIC MUSIC",
      iconKey: "healing",
      placement: "HOME_GRID",
      targetRoute: "clinic-music",
      sortOrder: 5,
      isSystem: true,
    }),
    mk({
      id: "grid_arc_music",
      title: "ARC MUSIC",
      iconKey: "graphic_eq",
      placement: "HOME_GRID",
      targetRoute: "arc-music",
      sortOrder: 6,
      isSystem: true,
    }),
    mk({
      id: "grid_suggestions",
      title: "انتقادات، پیشنهادات و پشتیبانی",
      iconKey: "support_agent",
      placement: "HOME_GRID",
      targetRoute: "suggestions",
      sortOrder: 7,
      isSystem: true,
    }),
    mk({
      id: "extra_btmo",
      title: "BTMO",
      subtitle: "آشنایی با بتمو",
      iconKey: "hub",
      placement: "HOME_EXTRA",
      targetRoute: "about-btmo",
      sortOrder: 0,
      isSystem: true,
    }),
    mk({
      id: "extra_club",
      title: "کلوب",
      subtitle: "ارتباط هنرمندان",
      iconKey: "groups",
      placement: "HOME_EXTRA",
      targetRoute: "performances:CLUB",
      sortOrder: 1,
      isSystem: true,
    }),
    mk({
      id: "extra_saraye",
      title: "سرای نوازنده‌ها",
      subtitle: "خانه‌های تخصصی سازها",
      iconKey: "music_note",
      placement: "HOME_EXTRA",
      targetRoute: "performances:HOUSE",
      sortOrder: 2,
      isSystem: true,
    }),
    mk({
      id: "extra_hall",
      title: "تالار",
      subtitle: "مکان‌های اجرای موسیقی",
      iconKey: "stadium",
      placement: "HOME_EXTRA",
      targetRoute: "performances:HALL",
      sortOrder: 3,
      isSystem: true,
    }),
  ];
}

function isSafeDynamicUrl(raw) {
  const s = String(raw || "").trim();
  if (!s) return true;
  if (/^(javascript|vbscript|data|file|content|blob|intent):/i.test(s)) return false;
  if (/^\/api\/portal\/media\/[a-zA-Z0-9._%+-]+(\?.*)?$/i.test(s)) return true;
  try {
    const parsed = new URL(s);
    return parsed.protocol === "https:" || parsed.protocol === "http:";
  } catch {
    return false;
  }
}

function isSafeRouteKey(raw) {
  const s = String(raw || "").trim();
  if (!s) return true;
  if (/^(javascript|vbscript|data|file|content|blob|intent):/i.test(s)) return false;
  return /^[a-zA-Z0-9:_./?=&%-]{1,300}$/.test(s);
}

function isSafeHexColor(raw) {
  const s = String(raw || "").trim();
  if (!s) return true;
  return /^#([0-9a-fA-F]{6}|[0-9a-fA-F]{8})$/.test(s);
}

function sanitizeNodeId(raw, fallback) {
  const clean = String(raw || "")
    .trim()
    .toLowerCase()
    .replace(/[^a-z0-9_-]/g, "_")
    .replace(/_+/g, "_")
    .replace(/^_|_$/g, "")
    .slice(0, 64);
  return clean || fallback;
}

export function sanitizeAppStructureNode(entry, fallbackIndex, actor, nowMs) {
  if (!entry || typeof entry !== "object") return null;
  const id = sanitizeNodeId(entry.id, `node_${nowMs}_${fallbackIndex}`);
  const title = String(entry.title || "").trim().slice(0, 120);
  if (!title) return null;

  const rawParent = String(entry.parentId || "").trim();
  const parentId = rawParent ? sanitizeNodeId(rawParent, "") : "";
  const safeParent = parentId === id ? "" : parentId;

  const rawPlacement = String(entry.placement || "HOME_GRID").trim().toUpperCase();
  const placement = ALLOWED_PLACEMENTS.has(rawPlacement) ? rawPlacement : "HOME_GRID";

  const rawTargetType = String(entry.targetType || "INTERNAL_ROUTE").trim().toUpperCase();
  const targetType = ALLOWED_TARGET_TYPES.has(rawTargetType) ? rawTargetType : "INTERNAL_ROUTE";

  const rawRoute = String(entry.targetRoute || "").trim().slice(0, 300);
  const targetRoute = targetType === "EXTERNAL_URL"
    ? (isSafeDynamicUrl(rawRoute) ? rawRoute : "")
    : (isSafeRouteKey(rawRoute) ? rawRoute : "");

  const rawIcon = String(entry.iconKey || "folder").trim().toLowerCase();
  const iconKey = ALLOWED_ICON_KEYS.has(rawIcon) ? rawIcon : "folder";

  const imageUrl = isSafeDynamicUrl(entry.imageUrl) ? String(entry.imageUrl || "").trim().slice(0, 500) : "";
  const bannerUrl = isSafeDynamicUrl(entry.bannerUrl) ? String(entry.bannerUrl || "").trim().slice(0, 500) : "";
  const accentHex = isSafeHexColor(entry.accentHex) ? String(entry.accentHex || "").trim() : "";

  const rawRoles = Array.isArray(entry.visibleToRoles) ? entry.visibleToRoles : ["ALL"];
  const visibleToRoles = [...new Set(
    rawRoles
      .map((r) => String(r || "").trim().toUpperCase())
      .filter((r) => ALLOWED_ROLES.has(r))
  )];
  if (visibleToRoles.length === 0) visibleToRoles.push("ALL");

  const parsedSort = Number.parseInt(String(entry.sortOrder ?? fallbackIndex), 10);
  const sortOrder = Number.isFinite(parsedSort) ? Math.max(0, Math.min(9999, parsedSort)) : fallbackIndex;

  return {
    id,
    parentId: safeParent,
    title,
    subtitle: String(entry.subtitle || "").trim().slice(0, 200),
    description: String(entry.description || "").trim().slice(0, 2000),
    iconKey,
    imageUrl,
    bannerUrl,
    placement,
    targetType,
    targetRoute,
    accentHex,
    sortOrder,
    enabled: entry.enabled !== false,
    visibleToRoles,
    isSystem: Boolean(entry.isSystem),
    updatedAtEpochMs: Number.isFinite(Number(entry.updatedAtEpochMs)) && Number(entry.updatedAtEpochMs) > 0
      ? Math.trunc(Number(entry.updatedAtEpochMs))
      : nowMs,
    updatedBy: String(entry.updatedBy || actor || "").trim().slice(0, 120),
  };
}

export function detectCycleOrBrokenParents(nodes) {
  const byId = new Map(nodes.map((n) => [n.id, n]));
  const normalized = nodes.map((n) => ({
    ...n,
    parentId: n.parentId && byId.has(n.parentId) && n.parentId !== n.id ? n.parentId : "",
  }));
  const normById = new Map(normalized.map((n) => [n.id, n]));

  for (const node of normalized) {
    const visited = new Set([node.id]);
    let cursor = node.parentId;
    while (cursor) {
      if (visited.has(cursor)) {
        return { ok: false, cycleNodeId: node.id };
      }
      visited.add(cursor);
      cursor = normById.get(cursor)?.parentId || "";
    }
  }
  return { ok: true, nodes: normalized };
}

export function sanitizeAppStructureNodes(rawNodes, actor = "", nowMs = Date.now()) {
  const list = Array.isArray(rawNodes) ? rawNodes : [];
  const seen = new Set();
  const out = [];
  for (let i = 0; i < list.length && out.length < MAX_NODES; i++) {
    const node = sanitizeAppStructureNode(list[i], i, actor, nowMs);
    if (!node || seen.has(node.id)) continue;
    seen.add(node.id);
    out.push(node);
  }
  const checked = detectCycleOrBrokenParents(out);
  if (!checked.ok) {
    return { ok: false, code: "CYCLE_DETECTED", message: "ساختار والد و فرزند دارای حلقه است." };
  }
  const sorted = [...checked.nodes].sort((a, b) => a.sortOrder - b.sortOrder || a.id.localeCompare(b.id));
  return { ok: true, nodes: sorted };
}

export function computeStructureEtag(version, nodes) {
  const payload = JSON.stringify({ version, nodes });
  const hash = crypto.createHash("sha256").update(payload).digest("hex").slice(0, 24);
  return `"mok-struct-v${version}-${hash}"`;
}

export function ensureAppStructureState(state, nowMs = Date.now()) {
  if (!state.portalConfig || typeof state.portalConfig !== "object") {
    state.portalConfig = {};
  }
  if (!Array.isArray(state.portalConfig[APP_STRUCTURE_HISTORY_KEY])) {
    state.portalConfig[APP_STRUCTURE_HISTORY_KEY] = [];
  }
  const existing = state.portalConfig[APP_STRUCTURE_CONFIG_KEY];
  if (!existing || typeof existing !== "object" || !Array.isArray(existing.publishedNodes)) {
    const defaults = createDefaultAppStructureNodes(nowMs);
    const etag = computeStructureEtag(1, defaults);
    state.portalConfig[APP_STRUCTURE_CONFIG_KEY] = {
      schemaVersion: 1,
      publishedVersion: 1,
      publishedAtEpochMs: nowMs,
      publishedBy: "system_default",
      etag,
      publishedNodes: defaults,
      draftNodes: defaults.map((n) => ({ ...n, visibleToRoles: [...n.visibleToRoles] })),
      draftUpdatedAtEpochMs: nowMs,
      draftUpdatedBy: "system_default",
      hasUnpublishedChanges: false,
      featureFlags: {
        dynamicMenusEnabled: true,
        workshopsEnabled: true,
        offlineCacheEnabled: true,
      },
    };
  }
  return state.portalConfig[APP_STRUCTURE_CONFIG_KEY];
}

export function resolveCallerAccessRank(callerRole = "") {
  const norm = String(callerRole || "").trim().toUpperCase();
  if (norm === "OWNER") return ROLE_RANK.OWNER;
  if (norm === "ADMIN" || norm === "SUPER_ADMIN") return ROLE_RANK.ADMIN;
  if (norm === "MEMBER") return ROLE_RANK.MEMBER;
  if (norm === "USER" || norm === "AUTHENTICATED") return ROLE_RANK.AUTHENTICATED;
  return ROLE_RANK.ALL;
}

export function filterNodesForCaller(nodes, callerRole = "", includeDisabled = false) {
  const rank = resolveCallerAccessRank(callerRole);
  const allowedIds = new Set();
  const visible = [];

  for (const node of nodes) {
    if (!includeDisabled && node.enabled === false) continue;
    const roles = Array.isArray(node.visibleToRoles) && node.visibleToRoles.length > 0
      ? node.visibleToRoles
      : ["ALL"];
    const canSee = roles.some((r) => {
      const needed = ROLE_RANK[String(r || "").toUpperCase()] ?? ROLE_RANK.OWNER;
      return rank >= needed;
    });
    if (!canSee) continue;
    allowedIds.add(node.id);
    visible.push(node);
  }

  // Drop orphaned children whose parent was disabled/restricted unless root.
  return visible.filter((node) => !node.parentId || allowedIds.has(node.parentId));
}

export function buildPublicStructurePayload(state, callerRole = "", nowMs = Date.now()) {
  const cfg = ensureAppStructureState(state, nowMs);
  const filteredNodes = filterNodesForCaller(cfg.publishedNodes, callerRole, false);
  const roleTag = String(callerRole || "PUBLIC").trim().toUpperCase() || "PUBLIC";
  const etagPayload = JSON.stringify({
    version: cfg.publishedVersion,
    role: roleTag,
    flags: cfg.featureFlags || {},
    nodes: filteredNodes,
  });
  const roleHash = crypto.createHash("sha256").update(etagPayload).digest("hex").slice(0, 20);
  const etag = `"mok-sdui-v${cfg.publishedVersion}-${roleHash}"`;

  return {
    schemaVersion: cfg.schemaVersion || 1,
    version: cfg.publishedVersion,
    etag,
    publishedAtEpochMs: cfg.publishedAtEpochMs || nowMs,
    publishedBy: cfg.publishedBy || "",
    featureFlags: {
      dynamicMenusEnabled: cfg.featureFlags?.dynamicMenusEnabled !== false,
      workshopsEnabled: cfg.featureFlags?.workshopsEnabled !== false,
      offlineCacheEnabled: cfg.featureFlags?.offlineCacheEnabled !== false,
    },
    nodes: filteredNodes,
    serverNowMs: nowMs,
  };
}

export function getAdminStructurePayload(state, nowMs = Date.now()) {
  const cfg = ensureAppStructureState(state, nowMs);
  const history = (state.portalConfig[APP_STRUCTURE_HISTORY_KEY] || []).map((rev) => ({
    version: rev.version,
    publishedAtEpochMs: rev.publishedAtEpochMs,
    publishedBy: rev.publishedBy,
    note: rev.note || "",
    nodeCount: Array.isArray(rev.nodes) ? rev.nodes.length : 0,
  }));
  return {
    schemaVersion: cfg.schemaVersion || 1,
    publishedVersion: cfg.publishedVersion,
    publishedAtEpochMs: cfg.publishedAtEpochMs,
    publishedBy: cfg.publishedBy,
    etag: cfg.etag,
    hasUnpublishedChanges: Boolean(cfg.hasUnpublishedChanges),
    draftUpdatedAtEpochMs: cfg.draftUpdatedAtEpochMs,
    draftUpdatedBy: cfg.draftUpdatedBy,
    featureFlags: cfg.featureFlags || {
      dynamicMenusEnabled: true,
      workshopsEnabled: true,
      offlineCacheEnabled: true,
    },
    publishedNodes: cfg.publishedNodes,
    draftNodes: cfg.draftNodes,
    history,
    allowedIcons: [...ALLOWED_ICON_KEYS],
    allowedPlacements: [...ALLOWED_PLACEMENTS],
    allowedTargetTypes: [...ALLOWED_TARGET_TYPES],
    allowedRoles: [...ALLOWED_ROLES],
  };
}

export function saveDraftStructure(state, rawNodes, rawFeatureFlags, actor, nowMs = Date.now()) {
  const cfg = ensureAppStructureState(state, nowMs);
  const res = sanitizeAppStructureNodes(rawNodes, actor, nowMs);
  if (!res.ok) return res;

  cfg.draftNodes = res.nodes;
  cfg.draftUpdatedAtEpochMs = nowMs;
  cfg.draftUpdatedBy = actor;
  if (rawFeatureFlags && typeof rawFeatureFlags === "object") {
    cfg.featureFlags = {
      dynamicMenusEnabled: rawFeatureFlags.dynamicMenusEnabled !== false,
      workshopsEnabled: rawFeatureFlags.workshopsEnabled !== false,
      offlineCacheEnabled: rawFeatureFlags.offlineCacheEnabled !== false,
    };
  }
  cfg.hasUnpublishedChanges = JSON.stringify(cfg.draftNodes) !== JSON.stringify(cfg.publishedNodes);
  return { ok: true, config: cfg };
}

export function upsertDraftNode(state, rawNode, actor, nowMs = Date.now()) {
  const cfg = ensureAppStructureState(state, nowMs);
  const existing = Array.isArray(cfg.draftNodes) ? [...cfg.draftNodes] : [];
  const candidate = sanitizeAppStructureNode(rawNode, existing.length, actor, nowMs);
  if (!candidate) {
    return { ok: false, code: "INVALID_NODE", message: "اطلاعات بخش نامعتبر است (عنوان الزامی است)." };
  }
  const idx = existing.findIndex((n) => n.id === candidate.id);
  if (idx >= 0) {
    candidate.isSystem = Boolean(existing[idx].isSystem);
    existing[idx] = { ...candidate, updatedAtEpochMs: nowMs, updatedBy: actor };
  } else {
    existing.push({ ...candidate, updatedAtEpochMs: nowMs, updatedBy: actor });
  }
  return saveDraftStructure(state, existing, null, actor, nowMs);
}

export function deleteDraftNode(state, nodeId, actor, nowMs = Date.now()) {
  const cfg = ensureAppStructureState(state, nowMs);
  const cleanId = String(nodeId || "").trim();
  const target = cfg.draftNodes.find((n) => n.id === cleanId);
  if (!target) {
    return { ok: false, code: "NOT_FOUND", message: "بخش مورد نظر یافت نشد." };
  }
  // Reparent children to deleted node's parent or disable them cleanly; here promote to target.parentId so no child breaks.
  const next = cfg.draftNodes
    .filter((n) => n.id !== cleanId)
    .map((n) => (n.parentId === cleanId ? { ...n, parentId: target.parentId || "" } : n));
  return saveDraftStructure(state, next, null, actor, nowMs);
}

export function publishAppStructure(state, note = "", actor = "", nowMs = Date.now()) {
  const cfg = ensureAppStructureState(state, nowMs);
  const checked = sanitizeAppStructureNodes(cfg.draftNodes, actor, nowMs);
  if (!checked.ok) return checked;

  const history = Array.isArray(state.portalConfig[APP_STRUCTURE_HISTORY_KEY])
    ? state.portalConfig[APP_STRUCTURE_HISTORY_KEY]
    : [];

  // Save current published state before replacing
  history.unshift({
    version: cfg.publishedVersion,
    publishedAtEpochMs: cfg.publishedAtEpochMs,
    publishedBy: cfg.publishedBy || "",
    note: String(note || "").trim().slice(0, 240) || `نسخه ${cfg.publishedVersion}`,
    nodes: cfg.publishedNodes.map((n) => ({ ...n, visibleToRoles: [...n.visibleToRoles] })),
    featureFlags: { ...(cfg.featureFlags || {}) },
  });
  state.portalConfig[APP_STRUCTURE_HISTORY_KEY] = history.slice(0, MAX_HISTORY_REVISIONS);

  const nextVersion = Math.max(1, Number(cfg.publishedVersion || 1)) + 1;
  cfg.publishedVersion = nextVersion;
  cfg.publishedAtEpochMs = nowMs;
  cfg.publishedBy = actor;
  cfg.publishedNodes = checked.nodes.map((n) => ({ ...n, visibleToRoles: [...n.visibleToRoles] }));
  cfg.draftNodes = checked.nodes.map((n) => ({ ...n, visibleToRoles: [...n.visibleToRoles] }));
  cfg.etag = computeStructureEtag(nextVersion, cfg.publishedNodes);
  cfg.hasUnpublishedChanges = false;
  cfg.draftUpdatedAtEpochMs = nowMs;
  cfg.draftUpdatedBy = actor;

  return { ok: true, config: cfg };
}

export function rollbackAppStructure(state, targetVersion, actor = "", nowMs = Date.now()) {
  const cfg = ensureAppStructureState(state, nowMs);
  const ver = Number.parseInt(String(targetVersion || 0), 10);
  const history = Array.isArray(state.portalConfig[APP_STRUCTURE_HISTORY_KEY])
    ? state.portalConfig[APP_STRUCTURE_HISTORY_KEY]
    : [];
  const found = history.find((h) => Number(h.version) === ver);
  if (!found || !Array.isArray(found.nodes)) {
    return { ok: false, code: "VERSION_NOT_FOUND", message: "نسخه مورد نظر در تاریخچه یافت نشد." };
  }
  cfg.draftNodes = found.nodes.map((n) => ({ ...n, visibleToRoles: [...n.visibleToRoles] }));
  if (found.featureFlags && typeof found.featureFlags === "object") {
    cfg.featureFlags = { ...found.featureFlags };
  }
  return publishAppStructure(state, `بازگشت به نسخه ${ver}`, actor, nowMs);
}
