import crypto from "node:crypto";

export const ALLOWED_QUICK_REACTIONS = ["😂", "😮", "😍", "😢", "👏", "🔥", "🙌", "❤️"];
export const DEFAULT_MAX_ALBUM_ITEMS = 4;
export const HARD_MAX_ALBUM_ITEMS = 20;
export const COMMENT_MAX_LENGTH = 1500;
const RATE_LIMIT_WINDOW_MS = 60_000;
const RATE_LIMIT_MAX_COMMENTS = 20;
const RATE_LIMIT_MAX_TOGGLES = 60;
const RATE_LIMIT_MAX_REPORTS = 15;

const _rateBuckets = new Map();

function genId(prefix) {
  return `${prefix}_${crypto.randomBytes(8).toString("hex")}`;
}

function cleanText(raw, maxLen = 1000) {
  return String(raw ?? "")
    .replace(/\u0000/g, "")
    .trim()
    .slice(0, maxLen);
}

function normalizeContentType(raw) {
  return String(raw || "")
    .trim()
    .toUpperCase()
    .replace(/[^A-Z0-9_]/g, "_")
    .slice(0, 40);
}

function normalizeContentId(raw) {
  return String(raw || "").trim().slice(0, 120);
}

function isSafeMediaUrl(raw) {
  const s = String(raw || "").trim();
  if (!s || s.length > 2048) return false;
  if (/^(javascript|data|vbscript|content|file):/i.test(s)) return false;
  if (s.startsWith("/api/portal/media/")) return true;
  if (s.startsWith("/")) return !s.startsWith("//");
  try {
    const parsed = new URL(s);
    return parsed.protocol === "https:" || parsed.protocol === "http:";
  } catch {
    return false;
  }
}

export function ensureSocialStore(state) {
  if (!Array.isArray(state.contentComments)) state.contentComments = [];
  if (!Array.isArray(state.contentLikes)) state.contentLikes = [];
  if (!Array.isArray(state.contentReactions)) state.contentReactions = [];
  if (!Array.isArray(state.contentCommentReports)) state.contentCommentReports = [];
  if (!Array.isArray(state.mediaAlbums)) state.mediaAlbums = [];
  if (!state.contentSettings || typeof state.contentSettings !== "object") state.contentSettings = {};
  return state;
}

function emitSocialEvent(onSocialEvent, event) {
  if (typeof onSocialEvent !== "function") return;
  try {
    onSocialEvent(event);
  } catch {
    // WebSocket broadcast errors must never break REST persistence
  }
}

function resolveActorProfileFallback(state, likeRow) {
  const actorKey = String(likeRow?.actor_key || "");
  if (likeRow?.display_name) {
    return {
      user_id: String(likeRow.user_id || ""),
      display_name: String(likeRow.display_name),
      avatar_url: String(likeRow.avatar_url || ""),
      is_verified: Boolean(likeRow.is_verified),
      is_admin: actorKey.startsWith("admin:"),
    };
  }
  if (actorKey.startsWith("admin:")) {
    const uname = actorKey.slice("admin:".length);
    const admins = Array.isArray(state.admins) ? state.admins : [];
    const found = admins.find((a) => String(a?.username || a?.id || "").trim() === uname);
    if (found) {
      return {
        user_id: String(found.id || uname),
        display_name: String(found.displayName || found.fullName || uname),
        avatar_url: String(found.avatarUrl || found.profilePhotoUrl || ""),
        is_verified: true,
        is_admin: true,
      };
    }
    return { user_id: uname, display_name: uname || "مدیریت MOK", avatar_url: "", is_verified: true, is_admin: true };
  }
  if (actorKey.startsWith("user:")) {
    const uid = actorKey.slice("user:".length);
    const users = Array.isArray(state.users) ? state.users : [];
    const found = users.find((u) => String(u?.id || u?.userId || "").trim() === uid);
    if (found) {
      const fullName = String(
        found.displayName ||
        found.fullName ||
        `${found.firstName || ""} ${found.lastName || ""}`.trim() ||
        found.username ||
        "کاربر MOK"
      );
      return {
        user_id: uid,
        display_name: fullName,
        avatar_url: String(found.avatarUrl || found.profilePhotoUrl || ""),
        is_verified: Boolean(found.isVerified || found.verified),
        is_admin: false,
      };
    }
    return { user_id: uid, display_name: "کاربر MOK", avatar_url: "", is_verified: false, is_admin: false };
  }
  return { user_id: "", display_name: "کاربر MOK", avatar_url: "", is_verified: false, is_admin: false };
}

export function resolveSocialActor(authResult) {
  if (!authResult || !authResult.ok) return { ok: false, actorKey: "", userId: "", displayName: "", avatarUrl: "", isAdmin: false, isVerified: false };
  if (authResult.admin) {
    const uname = String(authResult.admin.username || authResult.admin.id || "admin").trim();
    return {
      ok: true,
      actorKey: `admin:${uname}`,
      userId: String(authResult.admin.id || uname),
      displayName: String(authResult.admin.displayName || authResult.admin.fullName || uname),
      avatarUrl: String(authResult.admin.avatarUrl || authResult.admin.profilePhotoUrl || ""),
      isAdmin: true,
      isVerified: true,
      role: String(authResult.admin.role || "ADMIN").toUpperCase(),
      permissions: Array.isArray(authResult.admin.permissions) ? authResult.admin.permissions : [],
      isPrimaryOwner: Boolean(authResult.admin.isPrimaryOwner),
    };
  }
  if (authResult.user) {
    const uid = String(authResult.user.id || authResult.user.userId || "").trim();
    if (!uid) return { ok: false, actorKey: "", userId: "", displayName: "", avatarUrl: "", isAdmin: false, isVerified: false };
    const fullName = String(
      authResult.user.displayName ||
      authResult.user.fullName ||
      `${authResult.user.firstName || ""} ${authResult.user.lastName || ""}`.trim() ||
      authResult.user.username ||
      "کاربر MOK"
    );
    return {
      ok: true,
      actorKey: `user:${uid}`,
      userId: uid,
      displayName: fullName,
      avatarUrl: String(authResult.user.avatarUrl || authResult.user.profilePhotoUrl || ""),
      isAdmin: false,
      isVerified: Boolean(authResult.user.isVerified || authResult.user.verified),
      role: String(authResult.user.role || "USER").toUpperCase(),
      permissions: [],
      isPrimaryOwner: false,
    };
  }
  return { ok: false, actorKey: "", userId: "", displayName: "", avatarUrl: "", isAdmin: false, isVerified: false };
}

export function canModerateSocialContent(actor) {
  if (!actor || !actor.ok) return false;
  if (!actor.isAdmin) return false;
  if (actor.isPrimaryOwner) return true;
  if (["OWNER", "SUPER_ADMIN", "ORG_MANAGER"].includes(actor.role)) return true;
  return actor.permissions.some((p) =>
    ["ALL", "CMS", "NEWS", "HALLS", "MODERATION", "SOCIAL", "EVENTS"].includes(String(p || "").toUpperCase())
  );
}

function checkRateLimit(bucketKey, maxHits, nowMs = Date.now()) {
  const key = String(bucketKey || "");
  if (!key) return true;
  const entry = _rateBuckets.get(key) || [];
  const fresh = entry.filter((t) => nowMs - t < RATE_LIMIT_WINDOW_MS);
  if (fresh.length >= maxHits) {
    _rateBuckets.set(key, fresh);
    return false;
  }
  fresh.push(nowMs);
  _rateBuckets.set(key, fresh);
  if (_rateBuckets.size > 5000) {
    for (const [k, v] of _rateBuckets) {
      if (v.every((t) => nowMs - t >= RATE_LIMIT_WINDOW_MS)) _rateBuckets.delete(k);
    }
  }
  return true;
}

export function pushSocialReplyNotification(state, { targetUserId, replyAuthorName, contentType, contentId, commentId, excerpt, nowMs = Date.now() }) {
  const uid = String(targetUserId || "").trim();
  if (!uid) return;
  if (!Array.isArray(state.notifications)) state.notifications = [];
  const dedupKey = `social_reply:${contentType}:${contentId}:${commentId}:${uid}`;
  if (state.notifications.some((n) => n && !n.isDeleted && n.dedupKey === dedupKey)) return;
  const nowIso = new Date(nowMs).toISOString();
  state.notifications.unshift({
    id: genId("ntf"),
    audienceMode: "USER",
    targetUserId: uid,
    targetUserIds: [uid],
    targetRole: "",
    targetSummary: `پاسخ به دیدگاه شما`,
    category: "SOCIAL_REPLY",
    type: "SOCIAL_REPLY",
    routeKey: contentType === "HALL_VIDEO" || contentType === "HALL_LIVE" ? "MUSIC_HALLS" : "NEWS",
    title: `پاسخ جدید از ${replyAuthorName}`,
    body: cleanText(excerpt, 180),
    contentType,
    contentId,
    commentId,
    status: "PUBLISHED",
    deliveryStatus: "PUBLISHED",
    publishedAt: nowIso,
    dedupKey,
    readBy: [],
    isRead: false,
    isDeleted: false,
    createdBy: "system_social_replies",
    createdAt: nowIso,
    createdAtEpochMs: nowMs,
  });
  if (state.notifications.length > 1000) state.notifications.length = 1000;
}

function buildReactionSummary(s, contentType, contentId, viewerActorKey) {
  const rows = s.contentReactions.filter(
    (r) => r.content_type === contentType && r.content_id === contentId
  );
  const countByEmoji = new Map();
  let myReaction = "";
  for (const r of rows) {
    countByEmoji.set(r.emoji, (countByEmoji.get(r.emoji) || 0) + 1);
    if (viewerActorKey && r.actor_key === viewerActorKey) {
      myReaction = r.emoji;
    }
  }
  const reactions = ALLOWED_QUICK_REACTIONS.map((emoji) => ({
    emoji,
    count: countByEmoji.get(emoji) || 0,
    selected: myReaction === emoji,
  }));
  return {
    my_reaction: myReaction,
    total_reactions: rows.length,
    reactions,
  };
}

function isCommentsEnabledForTarget(s, contentType, contentId) {
  const key = `${contentType}:${contentId}`;
  if (Object.prototype.hasOwnProperty.call(s.contentSettings, key)) {
    return s.contentSettings[key]?.comments_enabled !== false;
  }
  return true;
}

export function getContentEngagementSummary(authService, { contentType, contentId, userAuth = null }) {
  const cType = normalizeContentType(contentType);
  const cId = normalizeContentId(contentId);
  if (!cType || !cId) {
    return { ok: false, status: 400, code: "INVALID_TARGET", message: "شناسه محتوا نامعتبر است." };
  }
  const s = ensureSocialStore(authService.state);
  const actor = resolveSocialActor(userAuth);
  const viewerKey = actor.ok ? actor.actorKey : "";

  const likesRows = s.contentLikes.filter((l) => l.content_type === cType && l.content_id === cId);
  const likesCount = likesRows.length;
  const isLiked = Boolean(viewerKey && likesRows.some((l) => l.actor_key === viewerKey));
  const commentsCount = s.contentComments.filter(
    (c) => !c.deleted_at && c.content_type === cType && c.content_id === cId
  ).length;
  const reactionSummary = buildReactionSummary(s, cType, cId, viewerKey);

  return {
    ok: true,
    status: 200,
    data: {
      content_type: cType,
      content_id: cId,
      likes_count: likesCount,
      is_liked: isLiked,
      comments_count: commentsCount,
      comments_enabled: isCommentsEnabledForTarget(s, cType, cId),
      ...reactionSummary,
    },
  };
}

export function listContentComments(authService, {
  contentType,
  contentId,
  parentCommentId = "",
  limit = 30,
  offset = 0,
  userAuth = null,
  authorActorKey = "",
  authorUserId = "",
}) {
  const cType = normalizeContentType(contentType);
  const cId = normalizeContentId(contentId);
  if (!cType || !cId) {
    return { ok: false, status: 400, code: "INVALID_TARGET", message: "شناسه محتوا نامعتبر است." };
  }
  const s = ensureSocialStore(authService.state);
  const actor = resolveSocialActor(userAuth);
  const viewerKey = actor.ok ? actor.actorKey : "";
  const safeLimit = Math.max(1, Math.min(100, Number(limit) || 30));
  const safeOffset = Math.max(0, Number(offset) || 0);
  const parentFilter = String(parentCommentId || "").trim();
  const postAuthorKey = String(authorActorKey || "").trim();
  const postAuthorUid = String(authorUserId || "").trim();

  const allActive = s.contentComments.filter(
    (c) => !c.deleted_at && c.content_type === cType && c.content_id === cId
  );

  const enrich = (c) => {
    const commentLikes = s.contentLikes.filter((l) => l.content_type === "COMMENT" && l.content_id === c.comment_id);
    const replyCount = allActive.filter((x) => x.parent_comment_id === c.comment_id).length;
    const isPostAuthor = Boolean(
      c.is_post_author ||
      (postAuthorKey && c.actor_key === postAuthorKey) ||
      (postAuthorUid && c.user_id && c.user_id === postAuthorUid)
    );
    return {
      comment_id: c.comment_id,
      content_type: c.content_type,
      content_id: c.content_id,
      parent_comment_id: c.parent_comment_id || "",
      reply_to_user_id: c.reply_to_user_id || "",
      reply_to_name: c.reply_to_name || "",
      author_name: c.author_name,
      author_avatar_url: c.author_avatar_url || "",
      is_registered_user: Boolean(c.is_registered_user),
      is_verified: Boolean(c.is_verified),
      is_admin_reply: Boolean(c.is_admin_reply),
      is_post_author: isPostAuthor,
      is_own_comment: Boolean(viewerKey && c.actor_key === viewerKey),
      body: c.body,
      likes_count: commentLikes.length,
      is_liked: Boolean(viewerKey && commentLikes.some((l) => l.actor_key === viewerKey)),
      reply_count: replyCount,
      created_at: c.created_at,
      created_at_epoch_ms: c.created_at_epoch_ms,
    };
  };

  let filtered;
  if (parentFilter) {
    filtered = allActive
      .filter((c) => c.parent_comment_id === parentFilter)
      .sort((a, b) => (a.created_at_epoch_ms || 0) - (b.created_at_epoch_ms || 0));
  } else {
    filtered = allActive
      .filter((c) => !c.parent_comment_id)
      .sort((a, b) => (b.created_at_epoch_ms || 0) - (a.created_at_epoch_ms || 0));
  }

  const pageItems = filtered.slice(safeOffset, safeOffset + safeLimit).map((c) => {
    const base = enrich(c);
    if (!parentFilter) {
      const replies = allActive
        .filter((x) => x.parent_comment_id === c.comment_id)
        .sort((a, b) => (a.created_at_epoch_ms || 0) - (b.created_at_epoch_ms || 0))
        .map(enrich);
      return { ...base, replies };
    }
    return base;
  });

  const hasMore = safeOffset + safeLimit < filtered.length;
  const reactionSummary = buildReactionSummary(s, cType, cId, viewerKey);

  return {
    ok: true,
    status: 200,
    data: {
      total: allActive.length,
      top_level_total: filtered.length,
      has_more: hasMore,
      next_offset: hasMore ? safeOffset + safeLimit : null,
      comments_enabled: isCommentsEnabledForTarget(s, cType, cId),
      comments: pageItems,
      ...reactionSummary,
    },
  };
}

export function postContentComment(authService, {
  contentType,
  contentId,
  parentCommentId = "",
  body,
  userAuth = null,
  authorActorKey = "",
  authorUserId = "",
  onSocialEvent = null,
  nowMs = Date.now(),
}) {
  const actor = resolveSocialActor(userAuth);
  if (!actor.ok) {
    return { ok: false, status: 401, code: "UNAUTHORIZED", message: "برای ثبت دیدگاه ابتدا وارد حساب کاربری خود شوید." };
  }
  const cType = normalizeContentType(contentType);
  const cId = normalizeContentId(contentId);
  if (!cType || !cId) {
    return { ok: false, status: 400, code: "INVALID_TARGET", message: "شناسه محتوا نامعتبر است." };
  }
  if (!checkRateLimit(`cmt:${actor.actorKey}`, RATE_LIMIT_MAX_COMMENTS, nowMs)) {
    return { ok: false, status: 429, code: "RATE_LIMITED", message: "تعداد درخواست‌های شما زیاد است. لطفاً کمی صبر کنید." };
  }
  const s = ensureSocialStore(authService.state);
  if (!isCommentsEnabledForTarget(s, cType, cId)) {
    return { ok: false, status: 403, code: "COMMENTS_DISABLED", message: "ثبت دیدگاه برای این محتوا غیرفعال شده است." };
  }
  const cleanBody = cleanText(body, COMMENT_MAX_LENGTH);
  if (!cleanBody) {
    return { ok: false, status: 400, code: "COMMENT_EMPTY", message: "متن دیدگاه نمی‌تواند خالی باشد." };
  }

  let resolvedParentId = "";
  let replyToUserId = "";
  let replyToName = "";
  const requestedParent = String(parentCommentId || "").trim();
  if (requestedParent) {
    const parent = s.contentComments.find(
      (x) => !x.deleted_at && x.comment_id === requestedParent && x.content_type === cType && x.content_id === cId
    );
    if (!parent) {
      return { ok: false, status: 404, code: "PARENT_COMMENT_NOT_FOUND", message: "دیدگاه اصلی برای پاسخ یافت نشد." };
    }
    // Flatten deeper reply chains onto root thread while preserving exact @reply_to_name.
    resolvedParentId = parent.parent_comment_id || parent.comment_id;
    replyToUserId = parent.user_id || "";
    replyToName = parent.author_name || "";
  }

  const isPostAuthor = Boolean(
    (authorActorKey && String(authorActorKey).trim() === actor.actorKey) ||
    (authorUserId && String(authorUserId).trim() === actor.userId)
  );
  const nowIso = new Date(nowMs).toISOString();
  const comment = {
    comment_id: genId("cmt"),
    content_type: cType,
    content_id: cId,
    parent_comment_id: resolvedParentId,
    reply_to_user_id: replyToUserId,
    reply_to_name: replyToName,
    actor_key: actor.actorKey,
    user_id: actor.userId,
    author_name: actor.displayName,
    author_avatar_url: actor.avatarUrl,
    is_registered_user: !actor.isAdmin,
    is_verified: actor.isVerified,
    is_admin_reply: actor.isAdmin,
    is_post_author: isPostAuthor,
    body: cleanBody,
    likes_count: 0,
    deleted_at: null,
    deleted_by: null,
    created_at: nowIso,
    updated_at: nowIso,
    created_at_epoch_ms: nowMs,
  };
  s.contentComments.push(comment);

  if (replyToUserId && replyToUserId !== actor.userId) {
    pushSocialReplyNotification(s, {
      targetUserId: replyToUserId,
      replyAuthorName: actor.displayName,
      contentType: cType,
      contentId: cId,
      commentId: comment.comment_id,
      excerpt: cleanBody,
      nowMs,
    });
  }

  if (typeof authService._persist === "function") authService._persist();

  const totalCount = s.contentComments.filter(
    (c) => !c.deleted_at && c.content_type === cType && c.content_id === cId
  ).length;

  const publicComment = {
    comment_id: comment.comment_id,
    content_type: comment.content_type,
    content_id: comment.content_id,
    parent_comment_id: comment.parent_comment_id,
    reply_to_user_id: comment.reply_to_user_id,
    reply_to_name: comment.reply_to_name,
    author_name: comment.author_name,
    author_avatar_url: comment.author_avatar_url,
    is_registered_user: comment.is_registered_user,
    is_verified: comment.is_verified,
    is_admin_reply: comment.is_admin_reply,
    is_post_author: Boolean(comment.is_post_author),
    is_own_comment: true,
    body: comment.body,
    likes_count: 0,
    is_liked: false,
    reply_count: 0,
    created_at: comment.created_at,
    created_at_epoch_ms: comment.created_at_epoch_ms,
  };

  emitSocialEvent(onSocialEvent, {
    type: "SOCIAL_COMMENT_CREATED",
    content_type: cType,
    content_id: cId,
    comments_count: totalCount,
    comment: { ...publicComment, is_own_comment: false },
  });

  return {
    ok: true,
    status: 201,
    data: {
      comments_count: totalCount,
      comment: publicComment,
    },
  };
}

export function deleteContentComment(authService, { contentType = "", contentId = "", commentId, userAuth = null, onSocialEvent = null, nowMs = Date.now() }) {
  const actor = resolveSocialActor(userAuth);
  if (!actor.ok) {
    return { ok: false, status: 401, code: "UNAUTHORIZED", message: "احراز هویت الزامی است." };
  }
  const s = ensureSocialStore(authService.state);
  const c = s.contentComments.find(
    (x) => !x.deleted_at &&
      x.comment_id === String(commentId || "").trim() &&
      (!contentType || x.content_type === normalizeContentType(contentType)) &&
      (!contentId || x.content_id === normalizeContentId(contentId))
  );
  if (!c) {
    return { ok: false, status: 404, code: "COMMENT_NOT_FOUND", message: "دیدگاه یافت نشد." };
  }
  const isOwner = c.actor_key === actor.actorKey;
  if (!isOwner && !canModerateSocialContent(actor)) {
    return { ok: false, status: 403, code: "FORBIDDEN", message: "مجوز حذف این دیدگاه را ندارید." };
  }
  c.deleted_at = new Date(nowMs).toISOString();
  c.deleted_by = actor.actorKey;
  if (typeof authService._persist === "function") authService._persist();
  const totalCount = s.contentComments.filter(
    (x) => !x.deleted_at && x.content_type === c.content_type && x.content_id === c.content_id
  ).length;
  emitSocialEvent(onSocialEvent, {
    type: "SOCIAL_COMMENT_DELETED",
    content_type: c.content_type,
    content_id: c.content_id,
    comment_id: c.comment_id,
    comments_count: totalCount,
  });
  return { ok: true, status: 200, data: { deleted: true, comment_id: c.comment_id, comments_count: totalCount } };
}

export function reportContentComment(authService, {
  contentType = "",
  contentId = "",
  commentId,
  reason = "INAPPROPRIATE",
  userAuth = null,
  nowMs = Date.now(),
}) {
  const actor = resolveSocialActor(userAuth);
  if (!actor.ok) {
    return { ok: false, status: 401, code: "UNAUTHORIZED", message: "برای گزارش دیدگاه ابتدا وارد حساب کاربری خود شوید." };
  }
  if (!checkRateLimit(`rpt:${actor.actorKey}`, RATE_LIMIT_MAX_REPORTS, nowMs)) {
    return { ok: false, status: 429, code: "RATE_LIMITED", message: "تعداد گزارش‌های شما زیاد است. کمی صبر کنید." };
  }
  const s = ensureSocialStore(authService.state);
  const c = s.contentComments.find(
    (x) => !x.deleted_at &&
      x.comment_id === String(commentId || "").trim() &&
      (!contentType || x.content_type === normalizeContentType(contentType)) &&
      (!contentId || x.content_id === normalizeContentId(contentId))
  );
  if (!c) {
    return { ok: false, status: 404, code: "COMMENT_NOT_FOUND", message: "دیدگاه یافت نشد." };
  }
  const cleanReason = cleanText(reason || "INAPPROPRIATE", 240) || "INAPPROPRIATE";
  const nowIso = new Date(nowMs).toISOString();
  const existing = s.contentCommentReports.find(
    (r) => r.comment_id === c.comment_id && r.reporter_actor_key === actor.actorKey
  );
  if (existing) {
    existing.reason = cleanReason;
    existing.updated_at = nowIso;
    if (typeof authService._persist === "function") authService._persist();
    return {
      ok: true,
      status: 200,
      data: { reported: true, duplicate: true, report_id: existing.report_id, comment_id: c.comment_id },
    };
  }
  const report = {
    report_id: genId("rpt"),
    content_type: c.content_type,
    content_id: c.content_id,
    comment_id: c.comment_id,
    reporter_actor_key: actor.actorKey,
    reporter_user_id: actor.userId,
    reporter_name: actor.displayName,
    reason: cleanReason,
    status: "OPEN",
    created_at: nowIso,
    updated_at: nowIso,
  };
  s.contentCommentReports.push(report);
  if (typeof authService._persist === "function") authService._persist();
  return {
    ok: true,
    status: 201,
    data: { reported: true, duplicate: false, report_id: report.report_id, comment_id: c.comment_id },
  };
}

export function listContentLikers(authService, {
  contentType,
  contentId,
  limit = 40,
  offset = 0,
}) {
  const cType = normalizeContentType(contentType);
  const cId = normalizeContentId(contentId);
  if (!cType || !cId) {
    return { ok: false, status: 400, code: "INVALID_TARGET", message: "شناسه محتوا نامعتبر است." };
  }
  const s = ensureSocialStore(authService.state);
  const safeLimit = Math.max(1, Math.min(100, Number(limit) || 40));
  const safeOffset = Math.max(0, Number(offset) || 0);

  const matching = s.contentLikes
    .filter((l) => l.content_type === cType && l.content_id === cId)
    .sort((a, b) => String(b.created_at || "").localeCompare(String(a.created_at || "")));

  const page = matching.slice(safeOffset, safeOffset + safeLimit).map((l) => {
    const profile = resolveActorProfileFallback(s, l);
    return {
      id: l.id,
      actor_key: l.actor_key,
      user_id: profile.user_id,
      display_name: profile.display_name,
      avatar_url: profile.avatar_url,
      is_verified: profile.is_verified,
      is_admin: profile.is_admin,
      created_at: l.created_at || "",
    };
  });
  const hasMore = safeOffset + safeLimit < matching.length;
  return {
    ok: true,
    status: 200,
    data: {
      content_type: cType,
      content_id: cId,
      total: matching.length,
      has_more: hasMore,
      next_offset: hasMore ? safeOffset + safeLimit : null,
      likers: page,
    },
  };
}

export function toggleContentLike(authService, { contentType, contentId, action = "toggle", userAuth = null, onSocialEvent = null, nowMs = Date.now() }) {
  const actor = resolveSocialActor(userAuth);
  if (!actor.ok) {
    return { ok: false, status: 401, code: "UNAUTHORIZED", message: "برای پسندیدن ابتدا وارد حساب کاربری خود شوید." };
  }
  const cType = normalizeContentType(contentType);
  const cId = normalizeContentId(contentId);
  if (!cType || !cId) {
    return { ok: false, status: 400, code: "INVALID_TARGET", message: "شناسه محتوا نامعتبر است." };
  }
  if (!checkRateLimit(`like:${actor.actorKey}`, RATE_LIMIT_MAX_TOGGLES, nowMs)) {
    return { ok: false, status: 429, code: "RATE_LIMITED", message: "تعداد درخواست‌ها زیاد است. لحظاتی بعد تلاش کنید." };
  }
  const s = ensureSocialStore(authService.state);
  const idx = s.contentLikes.findIndex(
    (l) => l.content_type === cType && l.content_id === cId && l.actor_key === actor.actorKey
  );
  const makeLikeRow = () => ({
    id: genId("lk"),
    content_type: cType,
    content_id: cId,
    actor_key: actor.actorKey,
    user_id: actor.userId,
    display_name: actor.displayName,
    avatar_url: actor.avatarUrl,
    is_verified: Boolean(actor.isVerified),
    created_at: new Date(nowMs).toISOString(),
  });
  const mode = String(action || "toggle").toLowerCase();
  let liked;
  if (mode === "like") {
    if (idx < 0) {
      s.contentLikes.push(makeLikeRow());
    }
    liked = true;
  } else if (mode === "unlike") {
    if (idx >= 0) s.contentLikes.splice(idx, 1);
    liked = false;
  } else {
    if (idx >= 0) {
      s.contentLikes.splice(idx, 1);
      liked = false;
    } else {
      s.contentLikes.push(makeLikeRow());
      liked = true;
    }
  }

  const likesCount = s.contentLikes.filter((l) => l.content_type === cType && l.content_id === cId).length;
  if (cType === "COMMENT") {
    const cmt = s.contentComments.find((x) => x.comment_id === cId);
    if (cmt) cmt.likes_count = likesCount;
  }
  if (typeof authService._persist === "function") authService._persist();
  emitSocialEvent(onSocialEvent, {
    type: "SOCIAL_LIKE_UPDATED",
    content_type: cType,
    content_id: cId,
    likes_count: likesCount,
  });
  return { ok: true, status: 200, data: { content_type: cType, content_id: cId, liked, likes_count: likesCount } };
}

export function toggleContentReaction(authService, { contentType, contentId, emoji, userAuth = null, onSocialEvent = null, nowMs = Date.now() }) {
  const actor = resolveSocialActor(userAuth);
  if (!actor.ok) {
    return { ok: false, status: 401, code: "UNAUTHORIZED", message: "برای ثبت واکنش ابتدا وارد حساب کاربری خود شوید." };
  }
  const cType = normalizeContentType(contentType);
  const cId = normalizeContentId(contentId);
  const cleanEmoji = String(emoji || "").trim();
  if (!cType || !cId) {
    return { ok: false, status: 400, code: "INVALID_TARGET", message: "شناسه محتوا نامعتبر است." };
  }
  if (!ALLOWED_QUICK_REACTIONS.includes(cleanEmoji)) {
    return { ok: false, status: 400, code: "INVALID_REACTION", message: "واکنش انتخاب‌شده معتبر نیست." };
  }
  if (!checkRateLimit(`rct:${actor.actorKey}`, RATE_LIMIT_MAX_TOGGLES, nowMs)) {
    return { ok: false, status: 429, code: "RATE_LIMITED", message: "تعداد درخواست‌ها زیاد است." };
  }

  const s = ensureSocialStore(authService.state);
  const nowIso = new Date(nowMs).toISOString();
  const idx = s.contentReactions.findIndex(
    (r) => r.content_type === cType && r.content_id === cId && r.actor_key === actor.actorKey
  );
  if (idx >= 0) {
    if (s.contentReactions[idx].emoji === cleanEmoji) {
      // Toggle off same emoji.
      s.contentReactions.splice(idx, 1);
    } else {
      // Replace with new emoji (one quick reaction per actor per content).
      s.contentReactions[idx].emoji = cleanEmoji;
      s.contentReactions[idx].updated_at = nowIso;
    }
  } else {
    s.contentReactions.push({
      id: genId("rct"),
      content_type: cType,
      content_id: cId,
      actor_key: actor.actorKey,
      emoji: cleanEmoji,
      created_at: nowIso,
      updated_at: nowIso,
    });
  }

  if (typeof authService._persist === "function") authService._persist();
  const reactionSummary = buildReactionSummary(s, cType, cId, actor.actorKey);
  emitSocialEvent(onSocialEvent, {
    type: "SOCIAL_REACTION_UPDATED",
    content_type: cType,
    content_id: cId,
    total_reactions: reactionSummary.total_reactions,
    reactions: reactionSummary.reactions.map((r) => ({ emoji: r.emoji, count: r.count })),
  });
  return {
    ok: true,
    status: 200,
    data: {
      content_type: cType,
      content_id: cId,
      ...reactionSummary,
    },
  };
}

export function saveContentAlbum(authService, {
  contentType,
  contentId,
  items = [],
  userAuth = null,
  maxItems = DEFAULT_MAX_ALBUM_ITEMS,
  nowMs = Date.now(),
}) {
  const actor = resolveSocialActor(userAuth);
  if (!actor.ok) {
    return { ok: false, status: 401, code: "UNAUTHORIZED", message: "برای ذخیره آلبوم ابتدا وارد حساب کاربری خود شوید." };
  }
  const cType = normalizeContentType(contentType);
  const cId = normalizeContentId(contentId);
  if (!cType || !cId) {
    return { ok: false, status: 400, code: "INVALID_TARGET", message: "شناسه محتوا نامعتبر است." };
  }
  if (!Array.isArray(items)) {
    return { ok: false, status: 400, code: "INVALID_ALBUM", message: "لیست تصاویر آلبوم نامعتبر است." };
  }
  const effectiveMax = Math.max(1, Math.min(HARD_MAX_ALBUM_ITEMS, Number(maxItems) || DEFAULT_MAX_ALBUM_ITEMS));
  if (items.length > effectiveMax) {
    return { ok: false, status: 400, code: "ALBUM_LIMIT_EXCEEDED", message: `حداکثر ${effectiveMax} تصویر در هر آلبوم مجاز است.` };
  }

  const s = ensureSocialStore(authService.state);
  const existingActive = s.mediaAlbums.filter(
    (m) => !m.deleted_at && m.content_type === cType && m.content_id === cId
  );
  if (existingActive.length > 0) {
    const ownerIds = new Set(existingActive.map((m) => m.owner_id));
    if (!ownerIds.has(actor.userId) && !canModerateSocialContent(actor)) {
      return { ok: false, status: 403, code: "FORBIDDEN", message: "مجوز ویرایش آلبوم این محتوا را ندارید." };
    }
  }

  const normalized = [];
  const seenUrls = new Set();
  const nowIso = new Date(nowMs).toISOString();
  for (let i = 0; i < items.length; i += 1) {
    const raw = typeof items[i] === "string" ? { media_url: items[i] } : (items[i] || {});
    const url = String(raw.media_url || raw.mediaUrl || raw.url || "").trim();
    if (!isSafeMediaUrl(url)) {
      return { ok: false, status: 400, code: "INVALID_MEDIA_URL", message: "یکی از نشانی‌های تصویر معتبر یا امن نیست." };
    }
    if (seenUrls.has(url)) continue;
    seenUrls.add(url);
    const mime = cleanText(raw.mime_type || raw.mimeType || "image/jpeg", 80).toLowerCase();
    if (!mime.startsWith("image/")) {
      return { ok: false, status: 400, code: "INVALID_MIME_TYPE", message: "فقط فایل‌های تصویری در آلبوم مجاز هستند." };
    }
    normalized.push({
      media_id: cleanText(raw.media_id || raw.mediaId, 80) || genId("alb"),
      owner_id: actor.userId,
      content_type: cType,
      content_id: cId,
      media_url: url,
      sort_order: normalized.length,
      is_cover: normalized.length === 0,
      media_type: "IMAGE",
      mime_type: mime,
      size_bytes: Math.max(0, Number(raw.size_bytes || raw.sizeBytes) || 0),
      created_at: nowIso,
      updated_at: nowIso,
      deleted_at: null,
    });
  }

  // Soft-delete previous items for this content before inserting ordered replacement.
  for (const prev of existingActive) {
    prev.deleted_at = nowIso;
    prev.updated_at = nowIso;
  }
  s.mediaAlbums.push(...normalized);
  if (typeof authService._persist === "function") authService._persist();

  return {
    ok: true,
    status: 200,
    data: {
      content_type: cType,
      content_id: cId,
      cover_url: normalized[0]?.media_url || "",
      max_items: effectiveMax,
      items: normalized,
    },
  };
}

export function getContentAlbum(authService, { contentType, contentId }) {
  const cType = normalizeContentType(contentType);
  const cId = normalizeContentId(contentId);
  if (!cType || !cId) {
    return { ok: false, status: 400, code: "INVALID_TARGET", message: "شناسه محتوا نامعتبر است." };
  }
  const s = ensureSocialStore(authService.state);
  const items = s.mediaAlbums
    .filter((m) => !m.deleted_at && m.content_type === cType && m.content_id === cId)
    .sort((a, b) => (a.sort_order || 0) - (b.sort_order || 0));
  return {
    ok: true,
    status: 200,
    data: {
      content_type: cType,
      content_id: cId,
      cover_url: items[0]?.media_url || "",
      count: items.length,
      items,
    },
  };
}

export function resetSocialRateLimitsForTest() {
  _rateBuckets.clear();
}
