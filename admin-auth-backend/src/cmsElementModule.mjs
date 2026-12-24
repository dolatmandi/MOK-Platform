import crypto from "node:crypto";
import { PROTECTED_CMS_COMPONENT_IDS, sanitizeMokCmsConfig } from "./authCore.mjs";

export const MAX_CMS_AUDIT_LOGS = 5000;

export const VALID_ELEMENT_TYPES = Object.freeze([
  "TITLE",
  "SUBTITLE",
  "DESCRIPTION",
  "GUIDE_TEXT",
  "CARD_TEXT",
  "BUTTON_LABEL",
  "MENU_LABEL",
  "BADGE",
  "BANNER_TEXT",
  "FORM_LABEL",
  "FORM_PLACEHOLDER",
  "EMPTY_MESSAGE",
  "STATUS_MESSAGE",
  "EVENT_INTRO",
  "COMPONENT",
]);

function cleanSegment(raw, fallback = "general") {
  const s = String(raw || "")
    .trim()
    .toLowerCase()
    .replace(/[^a-z0-9_.-]/g, "-")
    .replace(/-+/g, "-")
    .replace(/^-+|-+$/g, "")
    .slice(0, 64);
  if (!s || s === "." || s === "..") return fallback;
  return s;
}

function cleanCmsId(raw) {
  const clean = String(raw || "").trim().slice(0, 120);
  if (!clean) return "";
  return /^[a-zA-Z0-9_.\-:]+$/.test(clean) ? clean : "";
}

function hasEffectivePermLocal(perms = [], needed = "") {
  const list = Array.isArray(perms) ? perms.map((p) => String(p || "").trim().toUpperCase()) : [];
  if (list.includes("ALL") || list.includes("*")) return true;
  const target = String(needed || "").trim().toUpperCase();
  if (!target) return false;
  return list.includes(target);
}

/**
 * Deterministically maps any MOK/BTMO CMS componentId or textKey
 * into the canonical hierarchical scope:
 *   module_id / section_id / subsection_id / screen_id / element_id / element_type
 */
export function resolveCmsElementScope({
  componentId = "",
  textKey = "",
  moduleId = "",
  sectionId = "",
  subsectionId = "",
  screenId = "",
  elementType = "",
} = {}) {
  const cid = cleanCmsId(componentId);
  const tk = cleanCmsId(textKey);
  const probe = `${cid} ${tk}`.toLowerCase();

  let derivedModule = "mok";
  let derivedSection = "general";
  let derivedSubsection = "general";
  let derivedScreen = cid || "global";
  let derivedType = "COMPONENT";

  if (probe.includes("btmo")) {
    derivedModule = "btmo";
    derivedSection = "btmo";
    derivedSubsection = probe.includes("about")
      ? "about"
      : probe.includes("club")
        ? "clubs"
        : probe.includes("network")
          ? "network"
          : "general";
    derivedScreen = probe.includes("about") ? "btmo_about" : "btmo_hub";
  } else if (probe.includes("chair") || probe.includes("debate") || probe.includes("free_thinking") || probe.includes("free-thinking")) {
    derivedModule = "mok";
    derivedSection = "events";
    derivedSubsection = "free-thinking-chairs";
    derivedScreen = "free_thinking_chairs";
  } else if (probe.includes("oun_ba_man") || probe.includes("oun-ba-man") || probe.includes("ounbaman")) {
    derivedModule = "mok";
    derivedSection = "events";
    derivedSubsection = "oun-ba-man";
    derivedScreen = "oun_ba_man";
  } else if (probe.includes("no_winner") || probe.includes("no-winner")) {
    derivedModule = "mok";
    derivedSection = "events";
    derivedSubsection = "no-winner-contest";
    derivedScreen = "no_winner_contest";
  } else if (probe.includes("panjereh")) {
    derivedModule = "mok";
    derivedSection = "events";
    derivedSubsection = "panjereh";
    derivedScreen = "panjereh";
  } else if (probe.includes("music_night") || probe.includes("music-night")) {
    derivedModule = "mok";
    derivedSection = "events";
    derivedSubsection = "music-nights";
    derivedScreen = "music_nights";
  } else if (probe.includes("clinic")) {
    derivedModule = "mok";
    derivedSection = "events";
    derivedSubsection = "music-clinic";
    derivedScreen = "music_clinic";
  } else if (probe.includes("event")) {
    derivedModule = "mok";
    derivedSection = "events";
    derivedSubsection = "general";
    derivedScreen = "events_hub";
  } else if (probe.startsWith("org_card_") || probe.includes("org_")) {
    derivedModule = "mok";
    derivedSection = "orgs";
    const orgMatch = cid.toLowerCase().match(/^org_card_(org_[a-z0-9_]+)$/);
    derivedSubsection = orgMatch ? orgMatch[1] : "general";
    derivedScreen = "organizations";
  } else if (probe.includes("saraye") || probe.includes("house")) {
    derivedModule = "mok";
    derivedSection = "spaces";
    derivedSubsection = "musicians-house";
    derivedScreen = "saraye_musicians";
  } else if (probe.includes("hall") || probe.includes("venue_hall")) {
    derivedModule = "mok";
    derivedSection = "spaces";
    derivedSubsection = "halls";
    derivedScreen = "performance_halls";
  } else if (probe.includes("club") || probe.includes("venue_club")) {
    derivedModule = "mok";
    derivedSection = "spaces";
    derivedSubsection = "clubs";
    derivedScreen = "performance_clubs";
  } else if (probe.includes("arc_music") || probe.includes("ark_music")) {
    derivedModule = "mok";
    derivedSection = "spaces";
    derivedSubsection = "arc-music";
    derivedScreen = "arc_music";
  } else if (probe.includes("barg")) {
    derivedModule = "mok";
    derivedSection = "barg-rizan";
    derivedSubsection = "videos";
    derivedScreen = "barg_rizan";
  } else if (probe.includes("news")) {
    derivedModule = "mok";
    derivedSection = "news";
    derivedSubsection = "general";
    derivedScreen = "news";
  } else if (probe.includes("store") || probe.includes("exhibition")) {
    derivedModule = "mok";
    derivedSection = "stores";
    derivedSubsection = "exhibitions";
    derivedScreen = "stores";
  } else if (probe.includes("home_")) {
    derivedModule = "mok";
    derivedSection = "home";
    derivedSubsection = "lobby";
    derivedScreen = "home";
  } else if (probe.includes("chrome_") || probe.includes("drawer_")) {
    derivedModule = "mok";
    derivedSection = "chrome";
    derivedSubsection = probe.includes("drawer") ? "drawer" : "topbar";
    derivedScreen = "app_chrome";
  } else if (probe.includes("welcome") || probe.includes("auth") || probe.includes("login") || probe.includes("splash")) {
    derivedModule = "mok";
    derivedSection = "auth";
    derivedSubsection = probe.includes("splash") ? "splash" : "welcome";
    derivedScreen = "welcome_auth";
  } else if (probe.includes("user_data_hub") || probe.includes("user-data-hub")) {
    derivedModule = "mok";
    derivedSection = "profile";
    derivedSubsection = "user-data-hub";
    derivedScreen = "user_data_hub";
  } else if (probe.includes("profile") || probe.includes("smart_wizard") || probe.includes("membership")) {
    derivedModule = "mok";
    derivedSection = "profile";
    derivedSubsection = "membership";
    derivedScreen = "profile";
  } else if (probe.includes("support") || probe.includes("notif")) {
    derivedModule = "mok";
    derivedSection = "support";
    derivedSubsection = "notifications";
    derivedScreen = "support";
  } else if (probe.includes("admin_")) {
    derivedModule = "mok";
    derivedSection = "admin";
    derivedSubsection = "panel";
    derivedScreen = "admin_dashboard";
  }

  if (tk.includes(".title") || tk.includes("heading")) derivedType = "TITLE";
  else if (tk.includes(".subtitle")) derivedType = "SUBTITLE";
  else if (tk.includes(".desc") || tk.includes(".intro")) derivedType = "DESCRIPTION";
  else if (tk.includes(".btn") || tk.includes("button")) derivedType = "BUTTON_LABEL";
  else if (tk.includes(".menu") || tk.includes("drawer")) derivedType = "MENU_LABEL";
  else if (tk.includes(".empty")) derivedType = "EMPTY_MESSAGE";
  else if (tk.includes(".banner")) derivedType = "BANNER_TEXT";
  else if (tk.includes(".badge")) derivedType = "BADGE";
  else if (tk.includes(".hint") || tk.includes(".placeholder")) derivedType = "FORM_PLACEHOLDER";
  else if (tk.includes(".label")) derivedType = "FORM_LABEL";
  else if (tk.includes(".error") || tk.includes(".success") || tk.includes(".status")) derivedType = "STATUS_MESSAGE";
  else if (tk.includes(".guide")) derivedType = "GUIDE_TEXT";

  const cleanType = String(elementType || "").trim().toUpperCase();

  return {
    module_id: moduleId ? cleanSegment(moduleId, derivedModule) : derivedModule,
    section_id: sectionId ? cleanSegment(sectionId, derivedSection) : derivedSection,
    subsection_id: subsectionId ? cleanSegment(subsectionId, derivedSubsection) : derivedSubsection,
    screen_id: screenId ? cleanSegment(screenId, derivedScreen) : derivedScreen,
    element_id: cid || tk || "unknown_element",
    element_type: VALID_ELEMENT_TYPES.includes(cleanType) ? cleanType : derivedType,
  };
}

/**
 * Strict server-side RBAC check for CMS editing & visibility toggles.
 * - Owner / Admin (non-org-locked) / effective PAGES or ALL permission => full access.
 * - Section-scoped admins (e.g. CHAIRS, EVENTS, NEWS, BTMO, STORES, SPACES, MEDIA) => only inside their scope.
 * - ORG_MANAGER => only inside their managedOrganizationId scope.
 * - Regular users / inactive admins => always denied.
 */
export function canAdminEditCmsScope(admin, scope) {
  if (!admin || typeof admin !== "object") return false;
  const role = String(admin.role || "").trim();
  const roleUpper = role.toUpperCase();
  const perms = Array.isArray(admin.permissions) ? admin.permissions : [];
  const managedOrgId = String(admin.managedOrganizationId || admin.organizationId || "").trim().toLowerCase();
  const managedSections = Array.isArray(admin.managedSections)
    ? admin.managedSections.map((s) => String(s || "").trim().toLowerCase()).filter(Boolean)
    : [];

  if (role === "Owner" || roleUpper === "OWNER") return true;
  if ((role === "Admin" || roleUpper === "ADMIN") && !managedOrgId) return true;
  if (hasEffectivePermLocal(perms, "ALL") && !managedOrgId) return true;
  if (hasEffectivePermLocal(perms, "PAGES") && !managedOrgId) return true;

  if (!scope || typeof scope !== "object") return false;

  const moduleId = String(scope.module_id || "").toLowerCase();
  const sectionId = String(scope.section_id || "").toLowerCase();
  const subsectionId = String(scope.subsection_id || "").toLowerCase();
  const elementId = String(scope.element_id || "").toLowerCase();

  // Check explicit managedSections list if present on admin record
  if (managedSections.length > 0) {
    const match = managedSections.some((ms) => {
      if (ms === "*" || ms === "all") return true;
      if (ms === `${moduleId}/${sectionId}/${subsectionId}`) return true;
      if (ms === `${moduleId}/${sectionId}` || ms === `${sectionId}/${subsectionId}`) return true;
      if (ms === sectionId || ms === subsectionId || ms === moduleId) return true;
      return false;
    });
    if (match) return true;
  }

  // ORG_MANAGER strictly scoped to their own organization
  if (roleUpper === "ORG_MANAGER" || managedOrgId) {
    if (!managedOrgId) return false;
    if (sectionId === "orgs" && (subsectionId === managedOrgId || elementId === `org_card_${managedOrgId}` || elementId.includes(managedOrgId))) {
      return true;
    }
    if (subsectionId === managedOrgId) return true;
    return false;
  }

  // Section-scoped permissions for non-PAGES admins
  if (sectionId === "events") {
    if (hasEffectivePermLocal(perms, "EVENTS")) return true;
    if (subsectionId === "free-thinking-chairs" && hasEffectivePermLocal(perms, "CHAIRS")) return true;
    if (subsectionId === "oun-ba-man" && hasEffectivePermLocal(perms, "OUN_BA_MAN")) return true;
    if (subsectionId === "music-clinic" && hasEffectivePermLocal(perms, "CLINIC")) return true;
    return false;
  }
  if (moduleId === "btmo" || sectionId === "btmo") {
    return hasEffectivePermLocal(perms, "BTMO");
  }
  if (sectionId === "news") {
    return hasEffectivePermLocal(perms, "NEWS");
  }
  if (sectionId === "stores") {
    return hasEffectivePermLocal(perms, "STORES") || hasEffectivePermLocal(perms, "EXHIBITIONS");
  }
  if (sectionId === "barg-rizan") {
    return hasEffectivePermLocal(perms, "MEDIA") || hasEffectivePermLocal(perms, "BARG_RIZAN");
  }
  if (sectionId === "spaces") {
    if (hasEffectivePermLocal(perms, "SPACES")) return true;
    if (subsectionId === "clubs" && hasEffectivePermLocal(perms, "CLUBS")) return true;
    if (subsectionId === "halls" && hasEffectivePermLocal(perms, "HALLS")) return true;
    if (subsectionId === "musicians-house" && hasEffectivePermLocal(perms, "SARAYE")) return true;
    if (subsectionId === "arc-music" && hasEffectivePermLocal(perms, "ARC_MUSIC")) return true;
    return false;
  }
  if (sectionId === "orgs") {
    return hasEffectivePermLocal(perms, "ORGS");
  }
  if (sectionId === "support") {
    return hasEffectivePermLocal(perms, "SUPPORT");
  }

  return false;
}

function ensureCmsAuditLogs(state) {
  if (!Array.isArray(state.cmsAuditLogs)) {
    state.cmsAuditLogs = [];
  }
  return state.cmsAuditLogs;
}

function ensureCmsConfigObject(state, fallbackActor = "") {
  if (!state.portalConfig || typeof state.portalConfig !== "object") {
    state.portalConfig = {};
  }
  const existing = state.portalConfig.mok_cms_config;
  const sanitized = sanitizeMokCmsConfig(existing, fallbackActor);
  // Preserve elementRegistryMeta if present
  const existingMeta = existing && typeof existing.elementRegistryMeta === "object" && !Array.isArray(existing.elementRegistryMeta)
    ? existing.elementRegistryMeta
    : {};
  sanitized.elementRegistryMeta = { ...existingMeta };
  state.portalConfig.mok_cms_config = sanitized;
  return sanitized;
}

function appendAuditEntry(authService, admin, entry) {
  const logs = ensureCmsAuditLogs(authService.state);
  const nowIso = new Date(entry.createdAtMs || Date.now()).toISOString();
  const record = {
    id: `cms_audit_${crypto.randomBytes(6).toString("hex")}`,
    actor_username: String(admin?.username || "").trim(),
    actor_role: String(admin?.role || "").trim(),
    actor_display_name: String(admin?.displayName || admin?.username || admin?.phone || "").trim(),
    action: String(entry.action || "EDIT_TEXT").trim().toUpperCase(),
    module_id: String(entry.module_id || "mok"),
    section_id: String(entry.section_id || "general"),
    subsection_id: String(entry.subsection_id || "general"),
    screen_id: String(entry.screen_id || "global"),
    element_id: String(entry.element_id || ""),
    text_key: String(entry.text_key || ""),
    previous_value: entry.previous_value === undefined ? null : entry.previous_value,
    new_value: entry.new_value === undefined ? null : entry.new_value,
    previous_visibility: entry.previous_visibility || null,
    new_visibility: entry.new_visibility || null,
    created_at: nowIso,
    created_at_epoch_ms: Number(entry.createdAtMs || Date.now()),
  };
  logs.push(record);
  if (logs.length > MAX_CMS_AUDIT_LOGS) {
    logs.splice(0, logs.length - MAX_CMS_AUDIT_LOGS);
  }
  if (typeof authService._recordAuditLog === "function") {
    authService._recordAuditLog({
      actorUsername: record.actor_username || "admin",
      actorRole: record.actor_role || "Admin",
      action: `CMS_${record.action}`,
      targetType: "cms_element",
      targetId: record.text_key || record.element_id || "mok_cms_config",
      summary: `${record.action} روی ${record.element_id}${record.text_key ? ` (${record.text_key})` : ""} [${record.module_id}/${record.section_id}/${record.subsection_id}]`,
    });
  }
  return record;
}

/**
 * Records field-level audit diff when full mok_cms_config is saved from the central admin panel.
 */
export function recordBulkCmsConfigAuditDiff(authService, { admin, prevConfig = {}, nextConfig = {}, nowMs = Date.now() }) {
  const prevTexts = (prevConfig && typeof prevConfig.textOverrides === "object") ? prevConfig.textOverrides : {};
  const nextTexts = (nextConfig && typeof nextConfig.textOverrides === "object") ? nextConfig.textOverrides : {};
  const prevVis = (prevConfig && typeof prevConfig.visibilityOverrides === "object") ? prevConfig.visibilityOverrides : {};
  const nextVis = (nextConfig && typeof nextConfig.visibilityOverrides === "object") ? nextConfig.visibilityOverrides : {};
  const entries = [];

  const allTextKeys = new Set([...Object.keys(prevTexts), ...Object.keys(nextTexts)]);
  for (const key of allTextKeys) {
    const before = prevTexts[key] ?? null;
    const after = nextTexts[key] ?? null;
    if (before === after) continue;
    const scope = resolveCmsElementScope({ textKey: key });
    entries.push(
      appendAuditEntry(authService, admin, {
        ...scope,
        action: after === null ? "RESTORE_TEXT" : "EDIT_TEXT",
        text_key: key,
        previous_value: before,
        new_value: after,
        createdAtMs: nowMs,
      })
    );
  }

  const allVisIds = new Set([...Object.keys(prevVis), ...Object.keys(nextVis)]);
  for (const cid of allVisIds) {
    const beforeHidden = Boolean(prevVis[cid]?.isHidden || prevVis[cid]?.visibilityStatus === "HIDDEN");
    const afterHidden = Boolean(nextVis[cid]?.isHidden || nextVis[cid]?.visibilityStatus === "HIDDEN");
    if (beforeHidden === afterHidden) continue;
    const scope = resolveCmsElementScope({ componentId: cid });
    entries.push(
      appendAuditEntry(authService, admin, {
        ...scope,
        action: afterHidden ? "HIDE_ELEMENT" : "SHOW_ELEMENT",
        element_id: cid,
        previous_visibility: beforeHidden ? "HIDDEN" : "VISIBLE",
        new_visibility: afterHidden ? "HIDDEN" : "VISIBLE",
        createdAtMs: nowMs,
      })
    );
  }

  return entries;
}

/**
 * Validates that a bulk save (from central admin panel) only mutates keys
 * inside the caller's authorized RBAC scope.
 */
export function validateBulkCmsSaveScope(admin, prevConfig = {}, nextConfig = {}) {
  const prevTexts = (prevConfig && typeof prevConfig.textOverrides === "object") ? prevConfig.textOverrides : {};
  const nextTexts = (nextConfig && typeof nextConfig.textOverrides === "object") ? nextConfig.textOverrides : {};
  const prevVis = (prevConfig && typeof prevConfig.visibilityOverrides === "object") ? prevConfig.visibilityOverrides : {};
  const nextVis = (nextConfig && typeof nextConfig.visibilityOverrides === "object") ? nextConfig.visibilityOverrides : {};

  for (const key of new Set([...Object.keys(prevTexts), ...Object.keys(nextTexts)])) {
    if ((prevTexts[key] ?? null) === (nextTexts[key] ?? null)) continue;
    const scope = resolveCmsElementScope({ textKey: key });
    if (!canAdminEditCmsScope(admin, scope)) {
      return { ok: false, forbiddenScope: scope, key };
    }
  }
  for (const cid of new Set([...Object.keys(prevVis), ...Object.keys(nextVis)])) {
    const beforeHidden = Boolean(prevVis[cid]?.isHidden || prevVis[cid]?.visibilityStatus === "HIDDEN");
    const afterHidden = Boolean(nextVis[cid]?.isHidden || nextVis[cid]?.visibilityStatus === "HIDDEN");
    if (beforeHidden === afterHidden) continue;
    const scope = resolveCmsElementScope({ componentId: cid });
    if (!canAdminEditCmsScope(admin, scope)) {
      return { ok: false, forbiddenScope: scope, key: cid };
    }
  }
  return { ok: true };
}

/**
 * Atomic single-element (or single-component multi-field) update endpoint handler.
 * Updates the SINGLE source of truth: state.portalConfig.mok_cms_config.
 */
export function patchCmsElement(authService, { auth, payload = {}, nowMs = Date.now() }) {
  if (!auth || !auth.ok || !auth.admin) {
    return {
      ok: false,
      status: 401,
      code: "UNAUTHORIZED",
      message: "برای ویرایش محتوای رابط کاربری باید با حساب مدیر وارد شوید.",
    };
  }
  const admin = auth.admin;
  const actorLabel = String(admin.displayName || admin.username || admin.phone || "admin").trim().slice(0, 120);

  const rawComponentId = payload.componentId || payload.component_id || payload.element_id || payload.elementId || "";
  const rawTextKey = payload.textKey || payload.text_key || "";
  const componentId = cleanCmsId(rawComponentId);
  const singleTextKey = cleanCmsId(rawTextKey);

  if (!componentId && !singleTextKey) {
    return {
      ok: false,
      status: 400,
      code: "ELEMENT_ID_REQUIRED",
      message: "شناسه جزء یا کلید متن (element_id / text_key) الزامی است.",
    };
  }

  const resolvedElementId = componentId || singleTextKey;
  const scope = resolveCmsElementScope({
    componentId: resolvedElementId,
    textKey: singleTextKey,
    moduleId: payload.module_id || payload.moduleId || "",
    sectionId: payload.section_id || payload.sectionId || "",
    subsectionId: payload.subsection_id || payload.subsectionId || "",
    screenId: payload.screen_id || payload.screenId || "",
    elementType: payload.element_type || payload.elementType || "",
  });

  if (!canAdminEditCmsScope(admin, scope)) {
    return {
      ok: false,
      status: 403,
      code: "FORBIDDEN_CMS_SCOPE",
      message: `حساب شما مجوز ویرایش محتوای بخش «${scope.module_id}/${scope.section_id}/${scope.subsection_id}» را ندارد.`,
    };
  }

  const isProtected = PROTECTED_CMS_COMPONENT_IDS.has(resolvedElementId);
  const cms = ensureCmsConfigObject(authService.state, actorLabel);
  const prevVisRecord = cms.visibilityOverrides[resolvedElementId];
  const prevHidden = Boolean(prevVisRecord?.isHidden || prevVisRecord?.visibilityStatus === "HIDDEN");

  // Validate requested visibility change
  const hasExplicitVisibility =
    payload.isHidden !== undefined ||
    payload.is_hidden !== undefined ||
    payload.visibility_status !== undefined ||
    payload.visibilityStatus !== undefined ||
    payload.visible !== undefined;

  let desiredHidden = prevHidden;
  if (hasExplicitVisibility) {
    if (payload.isHidden !== undefined) {
      desiredHidden = Boolean(payload.isHidden);
    } else if (payload.is_hidden !== undefined) {
      desiredHidden = Boolean(payload.is_hidden);
    } else if (payload.visible !== undefined) {
      desiredHidden = !Boolean(payload.visible);
    } else {
      const vs = String(payload.visibility_status ?? payload.visibilityStatus ?? "").trim().toUpperCase();
      if (!["VISIBLE", "HIDDEN", "ACTIVE", "DISABLED"].includes(vs)) {
        return {
          ok: false,
          status: 400,
          code: "INVALID_VISIBILITY_STATUS",
          message: "وضعیت نمایش معتبر نیست (فقط VISIBLE یا HIDDEN مجاز است).",
        };
      }
      desiredHidden = vs === "HIDDEN" || vs === "DISABLED";
    }
    if (desiredHidden && isProtected) {
      return {
        ok: false,
        status: 400,
        code: "PROTECTED_COMPONENT",
        message: "این جزء جزو اجزای سیستمی محافظت‌شده است و قابل مخفی‌سازی نیست.",
      };
    }
  }

  // Normalize field edits (supports single field OR fields[] batch for multi-field dialogs)
  const rawFields = Array.isArray(payload.fields) ? payload.fields : [];
  const fieldOps = rawFields.length > 0
    ? rawFields
    : (singleTextKey ? [{
        textKey: singleTextKey,
        value: payload.customized_value ?? payload.newValue ?? payload.value,
        defaultValue: payload.default_value ?? payload.defaultValue,
        restoreDefault: Boolean(payload.restoreDefault ?? payload.restore_default),
        elementType: payload.element_type ?? payload.elementType,
      }] : []);

  const auditEntries = [];
  const prevMetaEntry = cms.elementRegistryMeta[resolvedElementId] || {};

  // Apply full restore for component if requested
  if (payload.restoreAllForComponent === true || payload.restore_all_for_component === true) {
    const keysToClear = Array.isArray(payload.textKeys)
      ? payload.textKeys.map(cleanCmsId).filter(Boolean)
      : Object.keys(cms.textOverrides).filter((k) => {
          const meta = cms.elementRegistryMeta[k];
          return meta?.element_id === resolvedElementId;
        });
    for (const k of keysToClear) {
      const prevVal = cms.textOverrides[k] ?? null;
      if (prevVal !== null) {
        delete cms.textOverrides[k];
        cms.textMetadata[k] = { visible: true, updatedAtEpochMs: nowMs, updatedBy: actorLabel };
        auditEntries.push(appendAuditEntry(authService, admin, {
          ...scope,
          action: "RESTORE_TEXT",
          text_key: k,
          previous_value: prevVal,
          new_value: null,
          createdAtMs: nowMs,
        }));
      }
    }
    if (!isProtected && prevHidden) {
      delete cms.visibilityOverrides[resolvedElementId];
      desiredHidden = false;
      auditEntries.push(appendAuditEntry(authService, admin, {
        ...scope,
        action: "SHOW_ELEMENT",
        element_id: resolvedElementId,
        previous_visibility: "HIDDEN",
        new_visibility: "VISIBLE",
        createdAtMs: nowMs,
      }));
    }
  } else {
    // Apply each field operation
    for (const op of fieldOps) {
      const key = cleanCmsId(op.textKey || op.text_key);
      if (!key) continue;
      // Double-check per-key scope
      const fieldScope = resolveCmsElementScope({
        componentId: resolvedElementId,
        textKey: key,
        moduleId: scope.module_id,
        sectionId: scope.section_id,
        subsectionId: scope.subsection_id,
        screenId: scope.screen_id,
        elementType: op.elementType || op.element_type || scope.element_type,
      });
      if (!canAdminEditCmsScope(admin, fieldScope)) {
        return {
          ok: false,
          status: 403,
          code: "FORBIDDEN_CMS_SCOPE",
          message: `حساب شما مجوز ویرایش کلید «${key}» را ندارد.`,
        };
      }

      const prevVal = cms.textOverrides[key] ?? null;
      const defaultVal = typeof (op.defaultValue ?? op.default_value) === "string"
        ? String(op.defaultValue ?? op.default_value).slice(0, 4000)
        : (prevMetaEntry.default_value ?? null);
      const shouldRestore = Boolean(op.restoreDefault ?? op.restore_default);
      const rawVal = op.value !== undefined ? op.value : (op.customized_value !== undefined ? op.customized_value : undefined);
      const cleanVal = typeof rawVal === "string" ? rawVal.replace(/\s+$/g, "").slice(0, 4000) : "";

      if (shouldRestore || (rawVal !== undefined && cleanVal.trim().length === 0) || (defaultVal !== null && cleanVal === defaultVal.replace(/\s+$/g, ""))) {
        if (prevVal !== null) {
          delete cms.textOverrides[key];
          auditEntries.push(appendAuditEntry(authService, admin, {
            ...fieldScope,
            action: "RESTORE_TEXT",
            text_key: key,
            previous_value: prevVal,
            new_value: null,
            createdAtMs: nowMs,
          }));
        }
        cms.textMetadata[key] = {
          visible: !desiredHidden,
          updatedAtEpochMs: nowMs,
          updatedBy: actorLabel,
        };
      } else if (rawVal !== undefined) {
        if (prevVal !== cleanVal) {
          cms.textOverrides[key] = cleanVal;
          auditEntries.push(appendAuditEntry(authService, admin, {
            ...fieldScope,
            action: "EDIT_TEXT",
            text_key: key,
            previous_value: prevVal,
            new_value: cleanVal,
            createdAtMs: nowMs,
          }));
        }
        cms.textMetadata[key] = {
          visible: !desiredHidden,
          updatedAtEpochMs: nowMs,
          updatedBy: actorLabel,
        };
      }

      cms.elementRegistryMeta[key] = {
        module_id: fieldScope.module_id,
        section_id: fieldScope.section_id,
        subsection_id: fieldScope.subsection_id,
        screen_id: fieldScope.screen_id,
        element_id: resolvedElementId,
        text_key: key,
        element_type: fieldScope.element_type,
        ...(defaultVal !== null ? { default_value: defaultVal } : {}),
        visibility_status: desiredHidden ? "HIDDEN" : "VISIBLE",
        updated_by: actorLabel,
        updated_at: new Date(nowMs).toISOString(),
        updated_at_epoch_ms: nowMs,
      };
    }

    // Apply visibility change
    if (hasExplicitVisibility && !isProtected && desiredHidden !== prevHidden) {
      if (desiredHidden) {
        cms.visibilityOverrides[resolvedElementId] = {
          isHidden: true,
          visibilityStatus: "HIDDEN",
          updatedAtEpochMs: nowMs,
          updatedBy: actorLabel,
        };
      } else {
        delete cms.visibilityOverrides[resolvedElementId];
      }
      auditEntries.push(appendAuditEntry(authService, admin, {
        ...scope,
        action: desiredHidden ? "HIDE_ELEMENT" : "SHOW_ELEMENT",
        element_id: resolvedElementId,
        previous_visibility: prevHidden ? "HIDDEN" : "VISIBLE",
        new_visibility: desiredHidden ? "HIDDEN" : "VISIBLE",
        createdAtMs: nowMs,
      }));
    }
  }

  cms.elementRegistryMeta[resolvedElementId] = {
    ...(cms.elementRegistryMeta[resolvedElementId] || {}),
    module_id: scope.module_id,
    section_id: scope.section_id,
    subsection_id: scope.subsection_id,
    screen_id: scope.screen_id,
    element_id: resolvedElementId,
    element_type: scope.element_type,
    visibility_status: desiredHidden ? "HIDDEN" : "VISIBLE",
    updated_by: actorLabel,
    updated_at: new Date(nowMs).toISOString(),
    updated_at_epoch_ms: nowMs,
  };
  cms.updatedAtEpochMs = nowMs;
  cms.updatedBy = actorLabel;

  authService.state.portalConfig.mok_cms_config = cms;
  if (typeof authService._persist === "function") {
    authService._persist();
  }

  return {
    ok: true,
    status: 200,
    data: {
      saved: true,
      element: {
        module_id: scope.module_id,
        section_id: scope.section_id,
        subsection_id: scope.subsection_id,
        screen_id: scope.screen_id,
        element_id: resolvedElementId,
        element_type: scope.element_type,
        visibility_status: desiredHidden ? "HIDDEN" : "VISIBLE",
        is_protected: isProtected,
        updated_by: actorLabel,
        updated_at: new Date(nowMs).toISOString(),
        updated_at_epoch_ms: nowMs,
      },
      auditEntries,
      cmsConfig: cms,
    },
  };
}

/**
 * Lists managed CMS elements with full canonical schema metadata & per-caller editability.
 */
export function listCmsElements(authService, { auth, filters = {} } = {}) {
  if (!auth || !auth.ok || !auth.admin) {
    return { ok: false, status: 401, code: "UNAUTHORIZED", message: "احراز هویت مدیر الزامی است." };
  }
  const admin = auth.admin;
  const cms = ensureCmsConfigObject(authService.state);
  const metaMap = cms.elementRegistryMeta || {};

  const keys = new Set([
    ...Object.keys(cms.textOverrides || {}),
    ...Object.keys(cms.textMetadata || {}),
    ...Object.keys(cms.visibilityOverrides || {}),
    ...Object.keys(metaMap),
  ]);

  const modFilter = String(filters.module_id || filters.moduleId || "").trim().toLowerCase();
  const secFilter = String(filters.section_id || filters.sectionId || "").trim().toLowerCase();
  const subFilter = String(filters.subsection_id || filters.subsectionId || "").trim().toLowerCase();
  const scrFilter = String(filters.screen_id || filters.screenId || "").trim().toLowerCase();
  const visFilter = String(filters.visibility_status || filters.visibilityStatus || "").trim().toUpperCase();
  const q = String(filters.q || "").trim().toLowerCase();
  const onlyEditable = String(filters.only_editable || "").toLowerCase() === "true";

  const items = [];
  for (const key of keys) {
    const meta = metaMap[key] || {};
    const elementId = cleanCmsId(meta.element_id || key) || key;
    const isTextKey = key in (cms.textOverrides || {}) || key in (cms.textMetadata || {}) || Boolean(meta.text_key);
    const scope = resolveCmsElementScope({
      componentId: elementId,
      textKey: isTextKey ? key : "",
      moduleId: meta.module_id || "",
      sectionId: meta.section_id || "",
      subsectionId: meta.subsection_id || "",
      screenId: meta.screen_id || "",
      elementType: meta.element_type || "",
    });
    const isHidden = Boolean(
      cms.visibilityOverrides?.[elementId]?.isHidden ||
      cms.visibilityOverrides?.[elementId]?.visibilityStatus === "HIDDEN" ||
      cms.visibilityOverrides?.[key]?.isHidden
    );
    const visibilityStatus = isHidden ? "HIDDEN" : "VISIBLE";
    const customizedValue = isTextKey ? (cms.textOverrides?.[key] ?? null) : null;
    const canEdit = canAdminEditCmsScope(admin, scope);

    if (modFilter && scope.module_id !== modFilter) continue;
    if (secFilter && scope.section_id !== secFilter) continue;
    if (subFilter && scope.subsection_id !== subFilter) continue;
    if (scrFilter && scope.screen_id !== scrFilter) continue;
    if (visFilter && visFilter !== "ALL" && visibilityStatus !== visFilter) continue;
    if (onlyEditable && !canEdit) continue;
    if (q) {
      const hay = `${key} ${elementId} ${scope.module_id} ${scope.section_id} ${scope.subsection_id} ${scope.screen_id} ${customizedValue || ""} ${meta.default_value || ""}`.toLowerCase();
      if (!hay.includes(q)) continue;
    }

    const updatedAtMs = Number(
      meta.updated_at_epoch_ms ||
      cms.textMetadata?.[key]?.updatedAtEpochMs ||
      cms.visibilityOverrides?.[elementId]?.updatedAtEpochMs ||
      cms.updatedAtEpochMs ||
      0
    );
    const updatedBy = String(
      meta.updated_by ||
      cms.textMetadata?.[key]?.updatedBy ||
      cms.visibilityOverrides?.[elementId]?.updatedBy ||
      cms.updatedBy ||
      ""
    );

    items.push({
      module_id: scope.module_id,
      section_id: scope.section_id,
      subsection_id: scope.subsection_id,
      screen_id: scope.screen_id,
      element_id: elementId,
      text_key: isTextKey ? key : "",
      element_type: scope.element_type,
      default_value: meta.default_value ?? null,
      customized_value: customizedValue,
      is_customized: customizedValue !== null,
      visibility_status: visibilityStatus,
      is_protected: PROTECTED_CMS_COMPONENT_IDS.has(elementId),
      can_edit: canEdit,
      updated_by: updatedBy,
      updated_at: updatedAtMs > 0 ? new Date(updatedAtMs).toISOString() : "",
      updated_at_epoch_ms: updatedAtMs,
    });
  }

  items.sort((a, b) => (b.updated_at_epoch_ms || 0) - (a.updated_at_epoch_ms || 0));

  return {
    ok: true,
    status: 200,
    data: {
      total: items.length,
      items,
      cmsConfig: cms,
    },
  };
}

/**
 * Returns CMS audit history filtered by element/section and scoped to caller RBAC.
 */
export function getCmsAuditHistory(authService, { auth, elementId = "", sectionId = "", limit = 100 } = {}) {
  if (!auth || !auth.ok || !auth.admin) {
    return { ok: false, status: 401, code: "UNAUTHORIZED", message: "احراز هویت مدیر الزامی است." };
  }
  const admin = auth.admin;
  const logs = ensureCmsAuditLogs(authService.state);
  const elFilter = String(elementId || "").trim().toLowerCase();
  const secFilter = String(sectionId || "").trim().toLowerCase();
  const maxItems = Math.max(1, Math.min(500, Number(limit) || 100));

  const filtered = [];
  for (let i = logs.length - 1; i >= 0; i -= 1) {
    const row = logs[i];
    if (!canAdminEditCmsScope(admin, {
      module_id: row.module_id,
      section_id: row.section_id,
      subsection_id: row.subsection_id,
      element_id: row.element_id,
    })) {
      continue;
    }
    if (elFilter && row.element_id.toLowerCase() !== elFilter && String(row.text_key || "").toLowerCase() !== elFilter) {
      continue;
    }
    if (secFilter && String(row.section_id || "").toLowerCase() !== secFilter) {
      continue;
    }
    filtered.push(row);
    if (filtered.length >= maxItems) break;
  }

  return {
    ok: true,
    status: 200,
    data: {
      total: filtered.length,
      logs: filtered,
    },
  };
}

function normalizeLocale(raw) {
  const loc = String(raw || "fa").trim().toLowerCase().replace(/[^a-z-]/g, "").slice(0, 12);
  return loc || "fa";
}

function ensureLocaleStore(state) {
  if (!state.cmsTextsByLocale || typeof state.cmsTextsByLocale !== "object") {
    state.cmsTextsByLocale = {};
  }
  if (!Array.isArray(state.cmsTextVersions)) {
    state.cmsTextVersions = [];
  }
  return {
    byLocale: state.cmsTextsByLocale,
    versions: state.cmsTextVersions,
  };
}

/**
 * Public read of all published edited texts (optionally filtered by keys list & locale).
 * Defaults locale='fa' mirror state.portalConfig.mok_cms_config.textOverrides as single source of truth.
 */
export function getPublicCmsTexts(authService, { locale = "fa", keys = [] } = {}) {
  const loc = normalizeLocale(locale);
  const cms = ensureCmsConfigObject(authService.state);
  const { byLocale } = ensureLocaleStore(authService.state);
  const localeMap = (loc === "fa")
    ? { ...(byLocale.fa || {}), ...(cms.textOverrides || {}) }
    : { ...(byLocale[loc] || {}) };

  const requestedKeys = Array.isArray(keys)
    ? keys.map(cleanCmsId).filter(Boolean)
    : [];

  const texts = {};
  if (requestedKeys.length > 0) {
    for (const k of requestedKeys) {
      if (Object.prototype.hasOwnProperty.call(localeMap, k) && localeMap[k] !== null && localeMap[k] !== undefined) {
        texts[k] = String(localeMap[k]);
      }
    }
  } else {
    for (const [k, v] of Object.entries(localeMap)) {
      if (typeof v === "string" && v.length > 0) {
        texts[k] = v;
      }
    }
  }

  return {
    ok: true,
    status: 200,
    data: {
      locale: loc,
      total: Object.keys(texts).length,
      texts,
      updatedAtEpochMs: Number(cms.updatedAtEpochMs || 0),
      updatedBy: String(cms.updatedBy || ""),
    },
  };
}

/**
 * Public lookup for a single text override by stable content_key.
 */
export function getPublicCmsTextByKey(authService, { contentKey, locale = "fa" } = {}) {
  const key = cleanCmsId(contentKey);
  if (!key) {
    return { ok: false, status: 400, code: "INVALID_CONTENT_KEY", message: "شناسه متن نامعتبر است." };
  }
  const loc = normalizeLocale(locale);
  const cms = ensureCmsConfigObject(authService.state);
  const { byLocale } = ensureLocaleStore(authService.state);
  const value = loc === "fa"
    ? (cms.textOverrides?.[key] ?? byLocale.fa?.[key] ?? null)
    : (byLocale[loc]?.[key] ?? null);
  const meta = cms.elementRegistryMeta?.[key] || cms.textMetadata?.[key] || {};

  if (value === null || value === undefined) {
    return {
      ok: true,
      status: 200,
      data: {
        content_key: key,
        locale: loc,
        found: false,
        content_value: null,
        default_value: meta.default_value ?? null,
        updated_at: meta.updated_at || "",
        updated_by: meta.updated_by || "",
      },
    };
  }

  return {
    ok: true,
    status: 200,
    data: {
      content_key: key,
      locale: loc,
      found: true,
      content_value: String(value),
      default_value: meta.default_value ?? null,
      updated_at: meta.updated_at || "",
      updated_by: meta.updated_by || meta.updatedBy || "",
    },
  };
}

/**
 * Admin listing of all edited texts with metadata, scope, locale, version count, and rollback availability.
 */
export function listAdminCmsTexts(authService, { auth, locale = "fa", screenId = "", sectionId = "", q = "" } = {}) {
  if (!auth || !auth.ok || !auth.admin) {
    return { ok: false, status: 401, code: "UNAUTHORIZED", message: "احراز هویت مدیر الزامی است." };
  }
  const admin = auth.admin;
  const loc = normalizeLocale(locale);
  const cms = ensureCmsConfigObject(authService.state);
  const { byLocale, versions } = ensureLocaleStore(authService.state);
  const localeMap = loc === "fa"
    ? { ...(byLocale.fa || {}), ...(cms.textOverrides || {}) }
    : { ...(byLocale[loc] || {}) };
  const metaMap = cms.elementRegistryMeta || {};
  const scrFilter = String(screenId || "").trim().toLowerCase();
  const secFilter = String(sectionId || "").trim().toLowerCase();
  const search = String(q || "").trim().toLowerCase();

  const keySet = new Set([...Object.keys(localeMap), ...Object.keys(metaMap).filter((k) => Boolean(metaMap[k]?.text_key))]);
  const items = [];
  for (const key of keySet) {
    const meta = metaMap[key] || {};
    const scope = resolveCmsElementScope({
      componentId: meta.element_id || key,
      textKey: key,
      moduleId: meta.module_id || "",
      sectionId: meta.section_id || "",
      subsectionId: meta.subsection_id || "",
      screenId: meta.screen_id || "",
      elementType: meta.element_type || "",
    });
    if (scrFilter && scope.screen_id !== scrFilter) continue;
    if (secFilter && scope.section_id !== secFilter) continue;
    const val = localeMap[key] ?? null;
    if (search) {
      const hay = `${key} ${val || ""} ${meta.default_value || ""} ${scope.screen_id} ${scope.section_id}`.toLowerCase();
      if (!hay.includes(search)) continue;
    }
    const keyVersions = versions.filter((v) => v.content_key === key && v.locale === loc);
    const updatedAtMs = Number(meta.updated_at_epoch_ms || cms.textMetadata?.[key]?.updatedAtEpochMs || 0);
    items.push({
      content_key: key,
      content_value: val,
      default_value: meta.default_value ?? null,
      locale: loc,
      module_id: scope.module_id,
      section_id: scope.section_id,
      screen_id: scope.screen_id,
      element_id: scope.element_id,
      element_type: scope.element_type,
      can_edit: canAdminEditCmsScope(admin, scope),
      can_rollback: keyVersions.length > 0,
      version_count: keyVersions.length,
      updated_by: String(meta.updated_by || cms.textMetadata?.[key]?.updatedBy || ""),
      updated_at: updatedAtMs > 0 ? new Date(updatedAtMs).toISOString() : "",
      updated_at_epoch_ms: updatedAtMs,
    });
  }
  items.sort((a, b) => (b.updated_at_epoch_ms || 0) - (a.updated_at_epoch_ms || 0));

  return {
    ok: true,
    status: 200,
    data: {
      locale: loc,
      total: items.length,
      items,
    },
  };
}

/**
 * Single or batch upsert of global editable texts.
 * Strictly requires authenticated admin authorized for every key's scope.
 */
export function upsertCmsTexts(authService, { auth, payload = {}, nowMs = Date.now() } = {}) {
  if (!auth || !auth.ok || !auth.admin) {
    return { ok: false, status: 401, code: "UNAUTHORIZED", message: "برای ویرایش متون باید با حساب مدیر وارد شوید." };
  }
  const admin = auth.admin;
  const actorLabel = String(admin.displayName || admin.username || admin.phone || "admin").trim().slice(0, 120);
  const actorAdminId = String(admin.id || admin.username || "").trim().slice(0, 120);
  const loc = normalizeLocale(payload.locale || "fa");

  const rawEntries = Array.isArray(payload.items)
    ? payload.items
    : (payload.content_key || payload.contentKey || payload.textKey)
      ? [payload]
      : [];

  if (rawEntries.length === 0) {
    return { ok: false, status: 400, code: "EMPTY_TEXTS_PAYLOAD", message: "حداقل یک کلید متن برای ذخیره الزامی است." };
  }
  if (rawEntries.length > 200) {
    return { ok: false, status: 400, code: "BATCH_TOO_LARGE", message: "حداکثر ۲۰۰ متن در هر درخواست قابل ذخیره است." };
  }

  const cms = ensureCmsConfigObject(authService.state, actorLabel);
  const { byLocale, versions } = ensureLocaleStore(authService.state);
  if (!byLocale[loc]) byLocale[loc] = {};

  // Validate RBAC for ALL keys atomically before writing any change
  const normalizedOps = [];
  for (const raw of rawEntries) {
    const key = cleanCmsId(raw.content_key || raw.contentKey || raw.textKey || raw.text_key);
    if (!key) {
      return { ok: false, status: 400, code: "INVALID_CONTENT_KEY", message: "یکی از شناسه‌های متن نامعتبر است." };
    }
    const scope = resolveCmsElementScope({
      componentId: raw.element_id || raw.elementId || key,
      textKey: key,
      moduleId: raw.module_id || raw.moduleId || "",
      sectionId: raw.section_id || raw.sectionId || "",
      subsectionId: raw.subsection_id || raw.subsectionId || "",
      screenId: raw.screen_id || raw.screenId || "",
      elementType: raw.element_type || raw.elementType || "",
    });
    if (!canAdminEditCmsScope(admin, scope)) {
      return {
        ok: false,
        status: 403,
        code: "FORBIDDEN_CMS_SCOPE",
        message: `حساب شما مجوز ویرایش متن «${key}» در بخش «${scope.section_id}» را ندارد.`,
      };
    }
    normalizedOps.push({
      key,
      scope,
      restoreDefault: Boolean(raw.restoreDefault ?? raw.restore_default),
      value: raw.content_value ?? raw.contentValue ?? raw.value,
      defaultValue: raw.default_value ?? raw.defaultValue,
    });
  }

  const nowIso = new Date(nowMs).toISOString();
  const savedItems = [];
  for (const op of normalizedOps) {
    const prevVal = loc === "fa"
      ? (cms.textOverrides[op.key] ?? byLocale.fa[op.key] ?? null)
      : (byLocale[loc][op.key] ?? null);
    const defaultVal = typeof op.defaultValue === "string"
      ? op.defaultValue.slice(0, 4000)
      : (cms.elementRegistryMeta[op.key]?.default_value ?? null);
    const cleanVal = typeof op.value === "string" ? op.value.replace(/\s+$/g, "").slice(0, 4000) : "";
    const shouldRestore = op.restoreDefault || cleanVal.trim().length === 0 || (defaultVal !== null && cleanVal === defaultVal.replace(/\s+$/g, ""));

    if (shouldRestore) {
      delete byLocale[loc][op.key];
      if (loc === "fa") delete cms.textOverrides[op.key];
      if (prevVal !== null) {
        versions.push({
          version_id: `cmsv_${crypto.randomBytes(6).toString("hex")}`,
          content_key: op.key,
          locale: loc,
          previous_value: prevVal,
          new_value: null,
          action: "RESTORE_TEXT",
          actor_admin_id: actorAdminId,
          actor_username: String(admin.username || ""),
          created_at: nowIso,
          created_at_epoch_ms: nowMs,
        });
        appendAuditEntry(authService, admin, {
          ...op.scope,
          action: "RESTORE_TEXT",
          text_key: op.key,
          previous_value: prevVal,
          new_value: null,
          createdAtMs: nowMs,
        });
      }
      savedItems.push({
        content_key: op.key,
        locale: loc,
        content_value: null,
        restored_default: true,
        updated_by: actorLabel,
        updated_at: nowIso,
      });
    } else {
      byLocale[loc][op.key] = cleanVal;
      if (loc === "fa") {
        cms.textOverrides[op.key] = cleanVal;
        cms.textMetadata[op.key] = { visible: true, updatedAtEpochMs: nowMs, updatedBy: actorLabel };
      }
      if (prevVal !== cleanVal) {
        versions.push({
          version_id: `cmsv_${crypto.randomBytes(6).toString("hex")}`,
          content_key: op.key,
          locale: loc,
          previous_value: prevVal,
          new_value: cleanVal,
          action: "EDIT_TEXT",
          actor_admin_id: actorAdminId,
          actor_username: String(admin.username || ""),
          created_at: nowIso,
          created_at_epoch_ms: nowMs,
        });
        appendAuditEntry(authService, admin, {
          ...op.scope,
          action: "EDIT_TEXT",
          text_key: op.key,
          previous_value: prevVal,
          new_value: cleanVal,
          createdAtMs: nowMs,
        });
      }
      savedItems.push({
        content_key: op.key,
        locale: loc,
        content_value: cleanVal,
        restored_default: false,
        updated_by: actorLabel,
        updated_at: nowIso,
      });
    }

    cms.elementRegistryMeta[op.key] = {
      ...(cms.elementRegistryMeta[op.key] || {}),
      module_id: op.scope.module_id,
      section_id: op.scope.section_id,
      subsection_id: op.scope.subsection_id,
      screen_id: op.scope.screen_id,
      element_id: op.scope.element_id,
      text_key: op.key,
      element_type: op.scope.element_type,
      locale: loc,
      ...(defaultVal !== null ? { default_value: defaultVal } : {}),
      updated_by: actorLabel,
      updated_at: nowIso,
      updated_at_epoch_ms: nowMs,
    };
  }

  if (versions.length > MAX_CMS_AUDIT_LOGS) {
    versions.splice(0, versions.length - MAX_CMS_AUDIT_LOGS);
  }
  cms.updatedAtEpochMs = nowMs;
  cms.updatedBy = actorLabel;
  authService.state.portalConfig.mok_cms_config = cms;
  if (typeof authService._persist === "function") authService._persist();

  return {
    ok: true,
    status: 200,
    data: {
      saved: true,
      locale: loc,
      count: savedItems.length,
      items: savedItems,
      cmsConfig: cms,
    },
  };
}

/**
 * Rolls back a content_key to its previous recorded version from version/audit history.
 */
export function rollbackCmsText(authService, { auth, contentKey, locale = "fa", nowMs = Date.now() } = {}) {
  if (!auth || !auth.ok || !auth.admin) {
    return { ok: false, status: 401, code: "UNAUTHORIZED", message: "احراز هویت مدیر الزامی است." };
  }
  const key = cleanCmsId(contentKey);
  if (!key) {
    return { ok: false, status: 400, code: "INVALID_CONTENT_KEY", message: "شناسه متن نامعتبر است." };
  }
  const loc = normalizeLocale(locale);
  const admin = auth.admin;
  const actorLabel = String(admin.displayName || admin.username || admin.phone || "admin").trim().slice(0, 120);
  const cms = ensureCmsConfigObject(authService.state, actorLabel);
  const meta = cms.elementRegistryMeta[key] || {};
  const scope = resolveCmsElementScope({
    componentId: meta.element_id || key,
    textKey: key,
    moduleId: meta.module_id || "",
    sectionId: meta.section_id || "",
    subsectionId: meta.subsection_id || "",
    screenId: meta.screen_id || "",
  });
  if (!canAdminEditCmsScope(admin, scope)) {
    return { ok: false, status: 403, code: "FORBIDDEN_CMS_SCOPE", message: "مجوز بازگردانی این متن را ندارید." };
  }

  const { byLocale, versions } = ensureLocaleStore(authService.state);
  if (!byLocale[loc]) byLocale[loc] = {};

  // Find most recent version record (fallback to audit logs for entries created via patchCmsElement)
  let targetPrevious = undefined;
  for (let i = versions.length - 1; i >= 0; i -= 1) {
    if (versions[i].content_key === key && versions[i].locale === loc) {
      targetPrevious = versions[i].previous_value ?? null;
      break;
    }
  }
  if (targetPrevious === undefined) {
    const logs = ensureCmsAuditLogs(authService.state);
    for (let i = logs.length - 1; i >= 0; i -= 1) {
      if (logs[i].text_key === key && (logs[i].action === "EDIT_TEXT" || logs[i].action === "RESTORE_TEXT")) {
        targetPrevious = logs[i].previous_value ?? null;
        break;
      }
    }
  }
  if (targetPrevious === undefined) {
    return { ok: false, status: 404, code: "NO_PREVIOUS_VERSION", message: "نسخه قبلی برای این متن یافت نشد." };
  }

  const currentVal = loc === "fa"
    ? (cms.textOverrides[key] ?? byLocale.fa[key] ?? null)
    : (byLocale[loc][key] ?? null);

  if (targetPrevious === null || String(targetPrevious).trim() === "") {
    delete byLocale[loc][key];
    if (loc === "fa") {
      delete cms.textOverrides[key];
      cms.textMetadata[key] = { visible: true, updatedAtEpochMs: nowMs, updatedBy: actorLabel };
    }
  } else {
    const restored = String(targetPrevious).slice(0, 4000);
    byLocale[loc][key] = restored;
    if (loc === "fa") {
      cms.textOverrides[key] = restored;
      cms.textMetadata[key] = { visible: true, updatedAtEpochMs: nowMs, updatedBy: actorLabel };
    }
  }

  const nowIso = new Date(nowMs).toISOString();
  appendAuditEntry(authService, admin, {
    ...scope,
    action: "ROLLBACK_TEXT",
    text_key: key,
    previous_value: currentVal,
    new_value: targetPrevious,
    createdAtMs: nowMs,
  });
  cms.elementRegistryMeta[key] = {
    ...meta,
    updated_by: actorLabel,
    updated_at: nowIso,
    updated_at_epoch_ms: nowMs,
  };
  cms.updatedAtEpochMs = nowMs;
  cms.updatedBy = actorLabel;
  authService.state.portalConfig.mok_cms_config = cms;
  if (typeof authService._persist === "function") authService._persist();

  return {
    ok: true,
    status: 200,
    data: {
      rolled_back: true,
      content_key: key,
      locale: loc,
      previous_value: currentVal,
      restored_value: targetPrevious,
      updated_by: actorLabel,
      updated_at: nowIso,
      cmsConfig: cms,
    },
  };
}

