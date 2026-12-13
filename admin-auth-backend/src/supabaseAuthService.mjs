import crypto from "node:crypto";
import {
  ADMIN_ROLES,
  ANGELS_STATUSES,
  MEMBERSHIP_STATUSES,
  REQUEST_STATUSES,
  USER_POSITIONS,
  USER_ROLES,
  defaultPermissionsForAdminRole,
  generateSixDigitCode,
  hashPassword,
  isSafeHttpUrl,
  isSafeInternalOrHttpUrl,
  isSafePosterImageUrl,
  isSafeUpdateDownloadUrl,
  isStrictIranianMobile,
  isValidNationalId,
  normalizeNotificationCategory,
  normalizePhone,
  roleToPersianLabel,
  sanitizePublicProfileMeta,
  verifyPassword,
} from "./authCore.mjs";
import { extractMediaIdFromUrl } from "./mediaStore.mjs";
import { SupabaseAdminRest } from "./supabaseRest.mjs";
import {
  stripSensitiveIdentityFields,
  verifyIdentityRecoveryFlow,
} from "./recoveryModule.mjs";
import {
  buildSectionAuditEntry,
  canAdminManageSection,
  formatSectionMembershipRecord,
  mapActionToStatus,
  normalizeSectionStatus,
  normalizeSectionType,
  partitionSectionMemberships,
} from "./sectionMembershipModule.mjs";
import {
  AUDIO_MODERATION_ACTIONS,
  AUDIO_ROOM_ACCESS_LEVELS,
  buildActorInfo,
  buildSfuSessionCredentials,
  canManageAudioRoom,
  evaluateRoomJoinAuthorization,
  formatAudioParticipant,
  formatAudioRoom,
  resolveIceServersFromEnv,
  syncLiveKitParticipantPermissions,
} from "./audioRoomModule.mjs";

const MAX_FAILED_ATTEMPTS = 5;
const LOCKOUT_MS = 15 * 60 * 1000;
const SESSION_TTL_MS = 365 * 24 * 60 * 60 * 1000;

function hasEffectivePermission(perms, requiredPermission) {
  if (!requiredPermission) return true;
  if (perms.includes("ALL")) return true;
  if (perms.includes(requiredPermission)) return true;
  if (requiredPermission.startsWith("EVENTS_") && perms.includes("EVENTS")) return true;
  if (requiredPermission === "TIMERS" && perms.includes("EVENTS")) return true;
  return false;
}

const COLLECTION_TABLE_MAP = {
  categories: { table: "categories", perm: "PAGES" },
  pages: { table: "pages", perm: "PAGES" },
  organizations: { table: "organizations", perm: "PAGES" },
  floors: { table: "floors", perm: "PAGES" },
  positions_config: { table: "positions_config", perm: "PAGES" },
  social_links: { table: "social_links", perm: "CAMPAIGNS" },
  houses: { table: "houses", perm: "VENUES" },
  clubs: { table: "clubs", perm: "VENUES" },
  chat_rooms: { table: "chat_rooms", perm: "REQUESTS" },
  media: { table: "media_items", perm: "MEDIA" },
  events: { table: "events", perm: "EVENTS_VIEW" },
  event_categories: { table: "event_categories", perm: "EVENT_CATEGORIES" },
  workshops: { table: "workshops", perm: "EVENTS" },
  artists: { table: "artists", perm: "ARTISTS" },
  venues: { table: "venues", perm: "VENUES" },
  stores: { table: "stores", perm: "VENUES" },
  products: { table: "products", perm: "VENUES" },
  campaigns: { table: "campaigns", perm: "CAMPAIGNS" },
  external_links: { table: "external_links", perm: "CAMPAIGNS" },
  contact_settings: { table: "contact_settings", perm: "PAGES" },
  news_posts: { table: "news_posts", perm: "MEDIA" },
  internal_banners: { table: "internal_banners", perm: "PAGES" },
  barg_rizan_entries: { table: "barg_rizan_entries", perm: "MEDIA" },
  notable_members: { table: "notable_members", perm: "PAGES" },
  suggestions: { table: "suggestions", perm: "REQUESTS" },
  event_countdown_timers: { table: "event_countdown_timers", perm: "TIMERS" },
  free_thinking_chairs: { table: "free_thinking_chairs", perm: "CHAIRS" },
};

function signHs256Jwt(payload, secret) {
  const header = Buffer.from(JSON.stringify({ alg: "HS256", typ: "JWT" }), "utf8").toString("base64url");
  const body = Buffer.from(JSON.stringify(payload), "utf8").toString("base64url");
  const sig = crypto.createHmac("sha256", secret).update(`${header}.${body}`).digest("base64url");
  return `${header}.${body}.${sig}`;
}

function camelToSnakeCms(collection, item) {
  const now = new Date().toISOString();
  const baseId = item?.id || `${collection}_${crypto.randomBytes(4).toString("hex")}`;
  const cleanFk = (val) => (val && String(val).trim() ? String(val).trim() : null);

  switch (collection) {
    case "organizations":
      return {
        id: baseId,
        name: item.name || "",
        short_title: item.shortTitle ?? item.short_title ?? "",
        category_type: item.categoryType ?? item.category_type ?? "انجمن",
        description: item.description || "",
        services: item.services || "",
        activities: item.activities || "",
        contact_info: item.contactInfo ?? item.contact_info ?? "",
        membership_link: item.membershipLink ?? item.membership_link ?? "",
        image_url: item.imageUrl ?? item.image_url ?? "",
        sort_order: Number(item.sortOrder ?? item.sort_order ?? 0),
        active: item.active !== false,
        sector_key: item.sectorKey ?? item.sector_key ?? "",
        updated_at: now,
      };
    case "floors":
      return {
        id: baseId,
        floor_number: Number(item.floorNumber ?? item.floor_number ?? 1),
        title: item.title || "",
        section_name: item.sectionName ?? item.section_name ?? "",
        intro: item.intro || "",
        services: item.services || "",
        audience: item.audience || "",
        route_key: item.routeKey ?? item.route_key ?? "HOME",
        sort_order: Number(item.sortOrder ?? item.sort_order ?? 0),
        active: item.active !== false,
        updated_at: now,
      };
    case "positions_config":
      return {
        id: baseId,
        position_key: item.positionKey ?? item.position_key ?? "PUBLIC",
        title: item.title || "",
        subtitle: item.subtitle || "",
        intro: item.intro || "",
        conditions: item.conditions || "",
        services: item.services || "",
        image_url: item.imageUrl ?? item.image_url ?? "",
        sort_order: Number(item.sortOrder ?? item.sort_order ?? 0),
        active: item.active !== false,
        updated_at: now,
      };
    case "social_links":
      return {
        id: baseId,
        platform: item.platform || "",
        title: item.title || "",
        url: item.url || "",
        icon_key: item.iconKey ?? item.icon_key ?? "link",
        sort_order: Number(item.sortOrder ?? item.sort_order ?? 0),
        active: item.active !== false,
        updated_at: now,
      };
    case "houses":
      return {
        id: baseId,
        name: item.name || "",
        instrument_name: item.instrumentName ?? item.instrument_name ?? "",
        description: item.description || "",
        internal_space_note: item.internalSpaceNote ?? item.internal_space_note ?? "",
        coordinator_info: item.coordinatorInfo ?? item.coordinator_info ?? "",
        image_url: item.imageUrl ?? item.image_url ?? "",
        sort_order: Number(item.sortOrder ?? item.sort_order ?? 0),
        active: item.active !== false,
        updated_at: now,
      };
    case "clubs":
      return {
        id: baseId,
        name: item.name || "",
        genre_name: item.genreName ?? item.genre_name ?? "",
        description: item.description || "",
        internal_space_note: item.internalSpaceNote ?? item.internal_space_note ?? "",
        coordinator_info: item.coordinatorInfo ?? item.coordinator_info ?? "",
        image_url: item.imageUrl ?? item.image_url ?? "",
        sort_order: Number(item.sortOrder ?? item.sort_order ?? 0),
        active: item.active !== false,
        updated_at: now,
      };
    case "categories":
      return {
        id: baseId,
        parent_id: item.parentId ?? item.parent_id ?? "",
        section_type: item.sectionType ?? item.section_type ?? "CUSTOM",
        title: item.title || "",
        slug: item.slug || baseId,
        description: item.description || "",
        image_url: item.imageUrl ?? item.image_url ?? "",
        sort_order: Number(item.sortOrder ?? item.sort_order ?? 0),
        active: item.active !== false,
        updated_at: now,
      };
    case "pages":
      return {
        id: baseId,
        category_id: item.categoryId ?? item.category_id ?? "",
        title: item.title || "",
        content: item.content || "",
        cover_image: item.coverImage ?? item.cover_image ?? "",
        status: item.status || "PUBLISHED",
        sort_order: Number(item.sortOrder ?? item.sort_order ?? 0),
        updated_at: now,
      };
    case "media":
      return {
        id: baseId,
        title: item.title || "",
        description: item.description || "",
        media_type: item.mediaType ?? item.media_type ?? "APARAT",
        source_url: item.sourceUrl ?? item.source_url ?? "",
        embed_url: item.embedUrl ?? item.embed_url ?? "",
        thumbnail_url: item.thumbnailUrl ?? item.thumbnail_url ?? "",
        duration: item.duration || "",
        category_id: cleanFk(item.categoryId ?? item.category_id),
        source_section: item.sourceSection ?? item.source_section ?? "",
        instrument_tag: item.instrumentTag ?? item.instrument_tag ?? "",
        genre_tag: item.genreTag ?? item.genre_tag ?? "",
        view_count: Number(item.viewCount ?? item.view_count ?? 0),
        approved: item.approved !== false,
        featured: Boolean(item.featured),
        active: item.active !== false,
        sort_order: Number(item.sortOrder ?? item.sort_order ?? 0),
        updated_at: now,
      };
    case "external_links":
      return {
        id: baseId,
        title: item.title || "",
        url: item.url || "",
        link_type: item.linkType ?? item.link_type ?? "WEBSITE",
        description: item.description || "",
        category_id: cleanFk(item.categoryId ?? item.category_id),
        image_url: item.imageUrl ?? item.image_url ?? "",
        open_mode: item.openMode ?? item.open_mode ?? "IN_APP",
        publish_date: item.publishDate ?? item.publish_date ?? "",
        expires_at: item.expiresAt ?? item.expires_at ?? "",
        active: item.active !== false,
        updated_at: now,
      };
    case "events":
      return {
        id: baseId,
        title: String(item.title || "").slice(0, 160),
        subtitle: String(item.subtitle || "").slice(0, 200),
        short_description: String(item.shortDescription ?? item.short_description ?? "").slice(0, 600),
        description: String(item.description || "").slice(0, 4000),
        category_id: String(item.categoryId ?? item.category_id ?? "cat_music_nights").slice(0, 128),
        organizer_name: String(item.organizerName ?? item.organizer_name ?? "").slice(0, 160),
        organizing_group: String(item.organizingGroupName ?? item.organizing_group ?? "").slice(0, 180),
        location: String(item.location || "").slice(0, 300),
        date_text: String(item.dateText ?? item.date_text ?? "").slice(0, 80),
        time_text: String(item.timeText ?? item.time_text ?? "").slice(0, 40),
        start_date_text: String(item.startDateText ?? item.start_date_text ?? item.dateText ?? "").slice(0, 80),
        start_time_text: String(item.startTimeText ?? item.start_time_text ?? item.timeText ?? "").slice(0, 40),
        end_date_text: String(item.endDateText ?? item.end_date_text ?? "").slice(0, 80),
        end_time_text: String(item.endTimeText ?? item.end_time_text ?? "").slice(0, 40),
        start_epoch_ms: Math.max(0, Number(item.startEpochMs ?? item.start_epoch_ms ?? 0)),
        end_epoch_ms: Math.max(0, Number(item.endEpochMs ?? item.end_epoch_ms ?? 0)),
        timezone_id: String(item.timezoneId ?? item.timezone_id ?? "Asia/Tehran").slice(0, 64),
        publish_at_epoch_ms: Math.max(0, Number(item.publishAtEpochMs ?? item.publish_at_epoch_ms ?? 0)),
        venue_name: String(item.venueName ?? item.venue_name ?? "").slice(0, 200),
        city: String(item.city || "کرمانشاه").slice(0, 100),
        full_address: String(item.fullAddress ?? item.full_address ?? "").slice(0, 400),
        venue_notes: String(item.venueNotes ?? item.venue_notes ?? "").slice(0, 1000),
        map_url: String(item.mapUrl ?? item.map_url ?? "").slice(0, 800),
        organizer_phone: String(item.organizerPhone ?? item.organizer_phone ?? "").slice(0, 40),
        support_phone: String(item.supportPhone ?? item.support_phone ?? "").slice(0, 40),
        artists_summary: String(item.artistsSummary ?? item.artists_summary ?? "").slice(0, 500),
        image_url: String(item.imageUrl ?? item.image_url ?? "").slice(0, 800),
        gallery_images: Array.isArray(item.galleryImages ?? item.gallery_images) ? (item.galleryImages ?? item.gallery_images) : [],
        registration_link: String(item.registrationLink ?? item.registration_link ?? "").slice(0, 800),
        ticket_url: String(item.ticketUrl ?? item.ticket_url ?? "").slice(0, 800),
        website_url: String(item.websiteUrl ?? item.website_url ?? "").slice(0, 800),
        video_link: String(item.videoLink ?? item.video_link ?? "").slice(0, 800),
        capacity_text: String(item.capacityText ?? item.capacity_text ?? "").slice(0, 80),
        attendance_conditions: String(item.attendanceConditions ?? item.attendance_conditions ?? "").slice(0, 2000),
        registration_enabled: item.registrationEnabled !== false && item.registration_enabled !== false,
        participant_form_hint: String(item.participantFormHint ?? item.participant_form_hint ?? "").slice(0, 1000),
        spectator_form_hint: String(item.spectatorFormHint ?? item.spectator_form_hint ?? "").slice(0, 1000),
        organization_id: String(item.organizationId ?? item.organization_id ?? "").slice(0, 128),
        priority_order: Number(item.priorityOrder ?? item.priority_order ?? 0),
        featured_on_home: Boolean(item.featuredOnHome ?? item.featured_on_home),
        created_by: String(item.createdBy ?? item.created_by ?? "").slice(0, 120),
        updated_by: String(item.updatedBy ?? item.updated_by ?? "").slice(0, 120),
        status: String(item.status || "ACTIVE").toUpperCase(),
        updated_at: now,
      };
    case "event_categories":
      return {
        id: baseId,
        title: String(item.title || "").slice(0, 120),
        slug: String(item.slug || baseId).slice(0, 120),
        scope_key: ["ALL", "MUSIC_NIGHTS", "HALLS", "CLUBS", "BAND"].includes(
          String(item.scopeKey ?? item.scope_key ?? "ALL").toUpperCase()
        )
          ? String(item.scopeKey ?? item.scope_key ?? "ALL").toUpperCase()
          : "ALL",
        active: item.active !== false,
        sort_order: Number(item.sortOrder ?? item.sort_order ?? 0),
        created_by: String(item.createdBy ?? item.created_by ?? "").slice(0, 120),
        updated_at: now,
      };
    case "workshops":
      return {
        id: baseId,
        title: item.title || "",
        instructor: item.instructor || "",
        free: item.free !== false,
        price_text: item.priceText ?? item.price_text ?? "",
        date_text: item.dateText ?? item.date_text ?? "",
        time_text: item.timeText ?? item.time_text ?? "",
        location: item.location || "",
        conditions: item.conditions || "",
        description: item.description || "",
        image_url: item.imageUrl ?? item.image_url ?? "",
        registration_link: item.registrationLink ?? item.registration_link ?? "",
        linked_event_id: cleanFk(item.linkedEventId ?? item.linked_event_id),
        capacity: String(item.capacity || "").slice(0, 80),
        category_key: String(item.categoryKey ?? item.category_key ?? "general").slice(0, 60),
        active: item.active !== false,
        updated_at: now,
      };
    case "artists":
      return {
        id: baseId,
        category_id: item.categoryId ?? item.category_id ?? "",
        name: item.name || "",
        instrument: item.instrument || "",
        biography: item.biography || "",
        resume: item.resume || "",
        image_url: item.imageUrl ?? item.image_url ?? "",
        aparat_link: item.aparatLink ?? item.aparat_link ?? "",
        social_links: item.socialLinks ?? item.social_links ?? "",
        contact_info: item.contactInfo ?? item.contact_info ?? "",
        active: item.active !== false,
        updated_at: now,
      };
    case "venues":
      return {
        id: baseId,
        venue_type: item.venueType ?? item.venue_type ?? "HALL",
        genre_key: item.genreKey ?? item.genre_key ?? "intro",
        name: item.name || "",
        activity_type: item.activityType ?? item.activity_type ?? "",
        address: item.address || "",
        phone: item.phone || "",
        capacity: item.capacity || "",
        styles: item.styles || "",
        upcoming_programs: item.upcomingPrograms ?? item.upcoming_programs ?? "",
        description: item.description || "",
        image_url: item.imageUrl ?? item.image_url ?? "",
        registration_link: item.registrationLink ?? item.registration_link ?? "",
        reservation_link: item.reservationLink ?? item.reservation_link ?? "",
        active: item.active !== false,
        updated_at: now,
      };
    case "campaigns":
      return {
        id: baseId,
        title: item.title || "",
        color_category: item.colorCategory ?? item.color_category ?? "RED",
        oun_ba_man: Boolean(item.ounBaMan ?? item.oun_ba_man),
        summary: item.summary || "",
        description: item.description || "",
        goals: item.goals || "",
        conditions: item.conditions || "",
        image_url: item.imageUrl ?? item.image_url ?? "",
        start_date: item.startDate ?? item.start_date ?? "",
        end_date: item.endDate ?? item.end_date ?? "",
        registration_link: item.registrationLink ?? item.registration_link ?? "",
        participation_link: item.participationLink ?? item.participation_link ?? "",
        contact_info: item.contactInfo ?? item.contact_info ?? "",
        status: item.status || "ACTIVE",
        updated_at: now,
      };
    case "stores":
      return {
        id: baseId,
        name: item.name || "",
        description: item.description || "",
        logo_url: item.logoUrl ?? item.logo_url ?? "",
        image_url: item.imageUrl ?? item.image_url ?? "",
        address: item.address || "",
        phone: item.phone || "",
        products: item.products || "",
        services: item.services || "",
        website: item.website || "",
        social_links: item.socialLinks ?? item.social_links ?? "",
        active: item.active !== false,
        updated_at: now,
      };
    case "products":
      return {
        id: baseId,
        owner_type: String(item.ownerType ?? item.owner_type ?? "STORE").slice(0, 32),
        owner_id: String(item.ownerId ?? item.owner_id ?? "").slice(0, 128),
        owner_title: String(item.ownerTitle ?? item.owner_title ?? "").slice(0, 160),
        title: String(item.title || "").slice(0, 160),
        description: String(item.description || "").slice(0, 4000),
        product_type: String(item.productType ?? item.product_type ?? "PHYSICAL").slice(0, 40),
        category_title: String(item.categoryTitle ?? item.category_title ?? "").slice(0, 120),
        price_text: String(item.priceText ?? item.price_text ?? "").slice(0, 120),
        sale_status: String(item.saleStatus ?? item.sale_status ?? "AVAILABLE").slice(0, 40),
        purchase_link: String(item.purchaseLink ?? item.purchase_link ?? "").slice(0, 800),
        image_url: String(item.imageUrl ?? item.image_url ?? "").slice(0, 500),
        media_url: String(item.mediaUrl ?? item.media_url ?? "").slice(0, 500),
        related_event_id: cleanFk(item.relatedEventId ?? item.related_event_id),
        published: item.published !== false,
        featured_in_barg_rizan: Boolean(item.featuredInBargRizan ?? item.featured_in_barg_rizan),
        showcase_category: String(item.showcaseCategory ?? item.showcase_category ?? "").slice(0, 40),
        showcase_rank: Number(item.showcaseRank ?? item.showcase_rank ?? 0),
        sort_order: Number(item.sortOrder ?? item.sort_order ?? 0),
        active: item.active !== false,
        updated_at: now,
      };
    case "chat_rooms":
      return {
        id: baseId,
        title: item.title || "",
        room_type: item.roomType ?? item.room_type ?? "HOUSE",
        scope_key: item.scopeKey ?? item.scope_key ?? "",
        description: String(item.description || "").slice(0, 500),
        allow_media: item.allowMedia !== false && item.allow_media !== false,
        member_ids: Array.isArray(item.memberIds) ? item.memberIds : [],
        created_by: item.createdBy ?? item.created_by ?? "system",
        active: item.active !== false,
        updated_at: now,
      };
    case "contact_settings":
      return {
        id: "default",
        academy_name: item.academyName ?? item.academy_name ?? "MOK | تشکل‌های موسیقی کرمانشاه",
        teacher_name: item.teacherName ?? item.teacher_name ?? "",
        primary_phone: item.primaryPhone ?? item.primary_phone ?? "+989183596901",
        support_text: item.supportText ?? item.support_text ?? "",
        about_text: item.aboutText ?? item.about_text ?? "",
        working_hours: item.workingHours ?? item.working_hours ?? "",
        address: item.address || "کرمانشاه",
        social_links: item.socialLinks ?? item.social_links ?? "",
        updated_at: now,
      };
    case "news_posts":
      return {
        id: baseId,
        title: String(item.title || "").slice(0, 220),
        summary: String(item.summary || "").slice(0, 600),
        body: String(item.body || "").slice(0, 6000),
        category: String(item.category || "PROGRAMS").slice(0, 40),
        publisher_name: String(item.publisherName ?? item.publisher_name ?? "روابط عمومی MOK").slice(0, 120),
        published_at_text: String(item.publishedAtText ?? item.published_at_text ?? "").slice(0, 80),
        media_type: String(item.mediaType ?? item.media_type ?? "TEXT").toUpperCase().slice(0, 20),
        image_url: String(item.imageUrl ?? item.image_url ?? "").slice(0, 800),
        video_url: String(item.videoUrl ?? item.video_url ?? "").slice(0, 800),
        download_url: String(item.downloadUrl ?? item.download_url ?? "").slice(0, 800),
        external_link: String(item.externalLink ?? item.external_link ?? "").slice(0, 800),
        likes_count: Math.max(0, Number(item.likesCount ?? item.likes_count ?? 0)),
        comments_count: Math.max(0, Number(item.commentsCount ?? item.comments_count ?? 0)),
        published: item.published !== false,
        pinned: Boolean(item.pinned),
        sort_order: Number(item.sortOrder ?? item.sort_order ?? 0),
        updated_at: now,
      };
    case "internal_banners":
      return {
        id: baseId,
        title: String(item.title || "").slice(0, 180),
        subtitle: String(item.subtitle || "").slice(0, 500),
        cta_label: String(item.ctaLabel ?? item.cta_label ?? "مشاهده").slice(0, 60),
        placement: String(item.placement || "ALL").slice(0, 40),
        target_route_key: String(item.targetRouteKey ?? item.target_route_key ?? "PROGRAMS").slice(0, 80),
        accent_color_hex: Number(item.accentColorHex ?? item.accent_color_hex ?? 4287372580),
        active: item.active !== false,
        sort_order: Number(item.sortOrder ?? item.sort_order ?? 0),
        updated_at: now,
      };
    case "barg_rizan_entries":
      return {
        id: baseId,
        month_key: String(item.monthKey ?? item.month_key ?? "esfand_1404").slice(0, 60),
        month_title: String(item.monthTitle ?? item.month_title ?? "اسفند ۱۴۰۴").slice(0, 80),
        is_current_month: item.isCurrentMonth !== false && item.is_current_month !== false,
        performer_or_group_name: String(item.performerOrGroupName ?? item.performer_or_group_name ?? "").slice(0, 160),
        title: String(item.title || "").slice(0, 180),
        intro: String(item.intro || "").slice(0, 600),
        full_story: String(item.fullStory ?? item.full_story ?? "").slice(0, 2000),
        organization_title: String(item.organizationTitle ?? item.organization_title ?? "").slice(0, 160),
        genre_or_instrument: String(item.genreOrInstrument ?? item.genre_or_instrument ?? "").slice(0, 120),
        media_id: String(item.mediaId ?? item.media_id ?? "").slice(0, 128),
        video_url: String(item.videoUrl ?? item.video_url ?? "").slice(0, 500),
        likes_count: Math.max(0, Number(item.likesCount ?? item.likes_count ?? 0)),
        comments_count: Math.max(0, Number(item.commentsCount ?? item.comments_count ?? 0)),
        emoji_counts: item.emojiCounts ?? item.emoji_counts ?? {},
        status: String(item.status || "APPROVED").slice(0, 40),
        challenger_note: String(item.challengerNote ?? item.challenger_note ?? "").slice(0, 500),
        submitted_by: String(item.submittedBy ?? item.submitted_by ?? "").slice(0, 128),
        updated_at: now,
      };
    case "notable_members":
      return {
        id: baseId,
        full_name: String(item.fullName ?? item.full_name ?? "").slice(0, 160),
        title_or_role: String(item.titleOrRole ?? item.title_or_role ?? "").slice(0, 200),
        sector: String(item.sector || "GOLDEN_ANGELS").slice(0, 40),
        organization_or_group: String(item.organizationOrGroup ?? item.organization_or_group ?? "").slice(0, 180),
        instrument_or_specialty: String(item.instrumentOrSpecialty ?? item.instrument_or_specialty ?? "").slice(0, 160),
        achievement_quote: String(item.achievementQuote ?? item.achievement_quote ?? "").slice(0, 600),
        story: String(item.story || "").slice(0, 4000),
        photo_url: String(item.photoUrl ?? item.photo_url ?? "").slice(0, 800),
        edition_title: String(item.editionTitle ?? item.edition_title ?? "ویژه‌نامه افتخار MOK").slice(0, 140),
        featured: Boolean(item.featured),
        published: item.published !== false,
        sort_order: Number(item.sortOrder ?? item.sort_order ?? 0),
        created_at_text: String(item.createdAtText ?? item.created_at_text ?? "").slice(0, 120),
        updated_at: now,
      };
    case "suggestions":
      return {
        id: baseId,
        user_id: String(item.userId ?? item.user_id ?? "").slice(0, 128),
        author_name: String(item.authorName ?? item.author_name ?? "").slice(0, 120),
        author_phone: String(item.authorPhone ?? item.author_phone ?? "").slice(0, 40),
        title: String(item.title || "").slice(0, 200),
        category: String(item.category || "PLATFORM_UX").slice(0, 40),
        description: String(item.description || "").slice(0, 4000),
        status: String(item.status || "PENDING").slice(0, 40),
        admin_response: String(item.adminResponse ?? item.admin_response ?? "").slice(0, 2000),
        is_public_featured: Boolean(item.isPublicFeatured ?? item.is_public_featured),
        created_at_text: String(item.createdAtText ?? item.created_at_text ?? "").slice(0, 120),
        updated_at: now,
      };
    case "event_countdown_timers":
      return {
        id: baseId,
        event_id: String(item.eventId ?? item.event_id ?? "").slice(0, 128),
        title: String(item.title || "").slice(0, 180),
        display_title: String(item.displayTitle ?? item.display_title ?? "").slice(0, 180),
        sub_text: String(item.subText ?? item.sub_text ?? "").slice(0, 400),
        poster_url: String(item.posterUrl ?? item.poster_url ?? "").slice(0, 800),
        event_date_text: String(item.eventDateText ?? item.event_date_text ?? "").slice(0, 80),
        event_time_text: String(item.eventTimeText ?? item.event_time_text ?? "").slice(0, 60),
        display_start_epoch_ms: Math.max(0, Number(item.displayStartEpochMs ?? item.display_start_epoch_ms ?? 0)),
        target_epoch_ms: Math.max(1, Number(item.targetEpochMs ?? item.target_epoch_ms ?? (Date.now() + 86400000))),
        description: String(item.description || "").slice(0, 2000),
        location: String(item.location || "").slice(0, 300),
        contact_phone: String(item.contactPhone ?? item.contact_phone ?? "").slice(0, 40),
        ticket_url: String(item.ticketUrl ?? item.ticket_url ?? "").slice(0, 800),
        registration_url: String(item.registrationUrl ?? item.registration_url ?? "").slice(0, 800),
        category_scope: ["ALL", "MUSIC_NIGHTS", "HALLS", "CLUBS", "BAND", "CAMPAIGNS"].includes(
          String(item.categoryScope ?? item.category_scope ?? "ALL").toUpperCase()
        )
          ? String(item.categoryScope ?? item.category_scope ?? "ALL").toUpperCase()
          : "ALL",
        show_days: item.showDays !== false && item.show_days !== false,
        show_hours: item.showHours !== false && item.show_hours !== false,
        show_minutes: item.showMinutes !== false && item.show_minutes !== false,
        show_seconds: item.showSeconds !== false && item.show_seconds !== false,
        expired_message: String(item.expiredMessage ?? item.expired_message ?? "این رویداد به پایان رسید").slice(0, 200),
        cancelled_message: String(item.cancelledMessage ?? item.cancelled_message ?? "این رویداد لغو شده است").slice(0, 200),
        display_placement: ["HOME_AND_EVENT", "HOME_ONLY", "EVENT_ONLY"].includes(
          String(item.displayPlacement ?? item.display_placement ?? "HOME_AND_EVENT").toUpperCase()
        )
          ? String(item.displayPlacement ?? item.display_placement ?? "HOME_AND_EVENT").toUpperCase()
          : "HOME_AND_EVENT",
        organization_id: String(item.organizationId ?? item.organization_id ?? "").slice(0, 128),
        active: item.active !== false,
        sort_order: Number(item.sortOrder ?? item.sort_order ?? 0),
        updated_at: now,
      };
    case "free_thinking_chairs":
      return {
        id: baseId,
        title: String(item.title || "").slice(0, 180),
        topic: String(item.topic || "").slice(0, 300),
        description: String(item.description || "").slice(0, 4000),
        moderator_name: String(item.moderatorName ?? item.moderator_name ?? "").slice(0, 120),
        speakers: String(item.speakers || "").slice(0, 500),
        date_text: String(item.dateText ?? item.date_text ?? "").slice(0, 80),
        time_text: String(item.timeText ?? item.time_text ?? "").slice(0, 60),
        location: String(item.location || "").slice(0, 300),
        organization_id: String(item.organizationId ?? item.organization_id ?? "").slice(0, 128),
        organization_title: String(item.organizationTitle ?? item.organization_title ?? "").slice(0, 180),
        capacity: String(item.capacity || "").slice(0, 80),
        status: ["UPCOMING", "OPEN", "COMPLETED", "CANCELLED"].includes(
          String(item.status || "UPCOMING").toUpperCase()
        )
          ? String(item.status || "UPCOMING").toUpperCase()
          : "UPCOMING",
        active: item.active !== false,
        sort_order: Number(item.sortOrder ?? item.sort_order ?? 0),
        updated_at: now,
      };
    default:
      return { ...item, id: baseId, updated_at: now };
  }
}

export class SupabaseBtmoAuthService {
  constructor({
    supabaseUrl,
    secretKey,
    tokenSecret,
    supabaseJwtSecret = null,
    recoveryWebhookUrl = null,
    nowFn = () => Date.now(),
    fetchImpl = fetch,
  }) {
    this.db = new SupabaseAdminRest({ supabaseUrl, secretKey, fetchImpl });
    this.fetchImpl = fetchImpl;
    this.recoveryWebhookUrl = (recoveryWebhookUrl || process.env.RECOVERY_WEBHOOK_URL || "").trim() || null;
    this.tokenSecret = tokenSecret && tokenSecret.length >= 16
      ? tokenSecret
      : crypto.randomBytes(32).toString("hex");
    this.supabaseJwtSecret = supabaseJwtSecret && supabaseJwtSecret.length >= 16
      ? supabaseJwtSecret
      : null;
    this.nowFn = nowFn;
    this.attempts = new Map();
    this._audioRoomBroadcaster = null;
  }

  _issueToken({ subject, audience, role, tokenVersion, mustChangePassword = false, userId = null }) {
    const expMs = this.nowFn() + SESSION_TTL_MS;
    const payload = {
      sub: subject,
      aud: audience,
      role,
      tv: tokenVersion,
      mcp: Boolean(mustChangePassword),
      exp: expMs,
    };
    const encoded = Buffer.from(JSON.stringify(payload), "utf8").toString("base64url");
    const sig = crypto.createHmac("sha256", this.tokenSecret).update(encoded).digest("base64url");
    return `${encoded}.${sig}`;
  }

  _issueSupabaseRlsJwt({ actorId, btmoRole, managedOrgId = "" }) {
    if (!this.supabaseJwtSecret) return "";
    const nowSec = Math.floor(this.nowFn() / 1000);
    return signHs256Jwt(
      {
        aud: "authenticated",
        role: "authenticated",
        sub: actorId,
        btmo_user_id: actorId,
        btmo_role: btmoRole,
        managed_org_id: managedOrgId || "",
        iat: nowSec,
        exp: nowSec + Math.floor(SESSION_TTL_MS / 1000),
      },
      this.supabaseJwtSecret
    );
  }

  async _recordAuditLog({ actorUsername, actorRole = "", action, targetType = "", targetId = "", summary = "", metadata = {} }) {
    try {
      await this.db.insertOne("admin_audit_logs", {
        id: `audit_${crypto.randomBytes(6).toString("hex")}`,
        actor_username: String(actorUsername || "system").slice(0, 120),
        actor_role: String(actorRole || "").slice(0, 60),
        action: String(action || "ACTION").slice(0, 80),
        target_type: String(targetType || "").slice(0, 80),
        target_id: String(targetId || "").slice(0, 128),
        summary: String(summary || "").slice(0, 500),
        metadata: metadata && typeof metadata === "object" ? metadata : {},
      });
    } catch {
      // Do not fail business operation if audit table is unmigrated in older test doubles
    }
  }

  async verifyToken(token) {
    if (typeof token !== "string" || !token.includes(".")) {
      return { ok: false, status: 401, code: "INVALID_TOKEN", message: "نشست نامعتبر است." };
    }
    const parts = token.split(".");
    if (parts.length !== 2) {
      return { ok: false, status: 401, code: "INVALID_TOKEN", message: "توکن نامعتبر است." };
    }
    const [encoded, sig] = parts;
    const expectedSig = crypto.createHmac("sha256", this.tokenSecret).update(encoded).digest("base64url");
    const sigBuf = Buffer.from(sig);
    const expBuf = Buffer.from(expectedSig);
    if (sigBuf.length !== expBuf.length || !crypto.timingSafeEqual(sigBuf, expBuf)) {
      return { ok: false, status: 401, code: "INVALID_SIGNATURE", message: "توکن نامعتبر است." };
    }

    let payload;
    try {
      payload = JSON.parse(Buffer.from(encoded, "base64url").toString("utf8"));
    } catch {
      return { ok: false, status: 401, code: "MALFORMED_TOKEN", message: "توکن نامعتبر است." };
    }
    if (this.nowFn() > payload.exp) {
      return { ok: false, status: 401, code: "TOKEN_EXPIRED", message: "نشست شما منقضی شده است." };
    }

    if (payload.aud === "admin") {
      const admin = await this.db.selectOne("btmo_admins", { username: `eq.${payload.sub}` });
      if (!admin || admin.token_version !== payload.tv || admin.is_revoked) {
        return { ok: false, status: 401, code: "SESSION_REVOKED", message: "نشست قبلی لغو شده است. لطفاً مجدداً وارد شوید." };
      }
      return { ok: true, audience: "admin", admin, payload };
    }

    if (payload.aud === "user") {
      const user = await this.db.selectOne("btmo_users", { phone: `eq.${payload.sub}` });
      const creds = user
        ? await this.db.selectOne("btmo_user_credentials", { user_id: `eq.${user.id}` })
        : null;
      if (!user || !creds || creds.token_version !== payload.tv || user.is_revoked) {
        return { ok: false, status: 401, code: "SESSION_REVOKED", message: "نشست شما لغو شده است." };
      }
      const phoneVerified = Boolean(user.phone_verified ?? user.phoneVerified);
      const isVerifiedStaff = phoneVerified && ["Owner", "Admin"].includes(user.role);
      if (isVerifiedStaff) {
        const perms = Array.isArray(user.permissions) && user.permissions.length > 0
          ? user.permissions
          : defaultPermissionsForAdminRole(user.role);
        const projectedAdmin = {
          username: user.phone,
          role: user.role,
          permissions: perms,
          managed_organization_id: user.managed_organization_id || "",
          display_title: user.full_name || "",
          is_revoked: Boolean(user.is_revoked),
          must_change_password: false,
          token_version: creds.token_version || 1,
        };
        return { ok: true, audience: "admin", admin: projectedAdmin, user, creds, payload };
      }
      return { ok: true, audience: "user", user, creds, payload };
    }

    return { ok: false, status: 401, code: "INVALID_AUDIENCE", message: "نشست نامعتبر است." };
  }

  _checkRateLimit(key) {
    const now = this.nowFn();
    const record = this.attempts.get(key) || { count: 0, lockedUntil: 0 };
    if (record.lockedUntil > now) {
      const retryAfterSeconds = Math.ceil((record.lockedUntil - now) / 1000);
      return {
        blocked: true,
        status: 429,
        code: "RATE_LIMITED",
        retryAfterSeconds,
        message: `تلاش‌های ناموفق بیش از حد مجاز بوده است. لطفاً ${Math.ceil(retryAfterSeconds / 60)} دقیقه دیگر تلاش کنید.`,
      };
    }
    return { blocked: false, record, now };
  }

  _recordFailure(key, record, now) {
    const nextCount = record.count + 1;
    const lockedUntil = nextCount >= MAX_FAILED_ATTEMPTS ? now + LOCKOUT_MS : 0;
    this.attempts.set(key, { count: nextCount, lockedUntil });
    return {
      ok: false,
      status: lockedUntil > 0 ? 429 : 401,
      code: lockedUntil > 0 ? "RATE_LIMITED" : "INVALID_CREDENTIALS",
      retryAfterSeconds: lockedUntil > 0 ? Math.ceil(LOCKOUT_MS / 1000) : 0,
      message: lockedUntil > 0
        ? "حساب موقتاً به دلیل تلاش‌های ناموفق متعدد قفل شد."
        : "نام کاربری/شماره موبایل یا رمز عبور نادرست است.",
    };
  }

  async bootstrapOwnerIfNeeded({ username, initialPassword } = {}) {
    const state = await this.db.selectOne("btmo_system_state", { key: "eq.bootstrap" });
    if (state?.value?.completed) {
      return { created: false, reason: "BOOTSTRAP_ALREADY_COMPLETED" };
    }
    const existingOwners = await this.db.selectAll("btmo_admins", { role: "eq.Owner" }, "username");
    if (existingOwners.length > 0) {
      await this.db.upsertOne("btmo_system_state", { key: "bootstrap", value: { completed: true } }, "key");
      return { created: false, reason: "EXISTING_OWNER_PRESERVED" };
    }
    if (!username || !initialPassword) {
      return { created: false, reason: "BOOTSTRAP_ENV_NOT_CONFIGURED" };
    }
    const normalized = String(username).trim().toLowerCase();
    await this.db.insertOne("btmo_admins", {
      username: normalized,
      role: "Owner",
      permissions: ["ALL"],
      must_change_password: true,
      initial_password_invalidated: false,
      initial_password_digest: crypto.createHash("sha256").update(String(initialPassword)).digest("hex"),
      password_hash: hashPassword(String(initialPassword)),
      token_version: 1,
    });
    await this.db.upsertOne("btmo_system_state", { key: "bootstrap", value: { completed: true } }, "key");
    return { created: true, username: normalized };
  }

  async _findUserByNationalId(normalizedNationalId, excludeUserId = "") {
    if (!normalizedNationalId) return null;
    const direct = await this.db.selectOne("btmo_users", { national_id: `eq.${normalizedNationalId}` }).catch(() => null);
    if (direct && (!excludeUserId || direct.id !== excludeUserId)) {
      return direct;
    }
    const allUsers = await this.db.selectAll("btmo_users", {}).catch(() => []);
    return (Array.isArray(allUsers) ? allUsers : []).find((u) => {
      if (excludeUserId && u.id === excludeUserId) return false;
      const cand = String(u.national_id || u.profile_meta?.nationalId || u.profile_meta?.national_id || "").trim();
      return cand === normalizedNationalId;
    }) || null;
  }

  _mapDbProfilePhotoRow(row) {
    if (!row) return null;
    const imageUrl = String(row.image_url || row.imageUrl || "");
    const thumbnailUrl = String(row.thumbnail_url || row.thumbnailUrl || imageUrl);
    return {
      id: row.id,
      userId: row.user_id || row.userId || "",
      imageUrl,
      thumbnailUrl,
      mediaId: row.media_id || extractMediaIdFromUrl(imageUrl),
      thumbMediaId: row.thumb_media_id || (thumbnailUrl && thumbnailUrl !== imageUrl ? extractMediaIdFromUrl(thumbnailUrl) : ""),
      mimeType: row.mime_type || row.mimeType || "image/jpeg",
      width: Number(row.width || 0),
      height: Number(row.height || 0),
      sizeBytes: Number(row.size_bytes ?? row.sizeBytes ?? 0),
      thumbSizeBytes: Number(row.thumb_size_bytes ?? row.thumbSizeBytes ?? 0),
      sortOrder: Number(row.sort_order ?? row.sortOrder ?? 0),
      isPrimary: Boolean(row.is_primary ?? row.isPrimary),
      createdAt: row.created_at || row.createdAt || "",
      updatedAt: row.updated_at || row.updatedAt || "",
    };
  }

  async _loadUserProfilePhotos(userId) {
    if (!userId) return [];
    const rows = await this.db
      .selectAll("user_profile_photos", { user_id: `eq.${userId}` })
      .catch(() => []);
    return (Array.isArray(rows) ? rows : [])
      .map((r) => this._mapDbProfilePhotoRow(r))
      .filter(Boolean)
      .sort((a, b) => (a.sortOrder ?? 0) - (b.sortOrder ?? 0));
  }

  async _resolvePhotoOwner(auth, requestedUserId = "me") {
    const isAdmin = auth.audience === "admin";
    const actorId = isAdmin && !auth.user ? `admin:${auth.admin.username}` : auth.user.id;
    const cleanTarget = String(requestedUserId || "me").trim();
    if (!cleanTarget || cleanTarget === "me" || cleanTarget === actorId) {
      if (auth.user) return { ok: true, kind: "user", user: auth.user, ownerId: auth.user.id };
      return { ok: true, kind: "admin", admin: auth.admin, ownerId: `admin:${auth.admin.username}` };
    }
    if (cleanTarget.startsWith("admin:")) {
      const uname = cleanTarget.slice(6).toLowerCase();
      const adm = await this.db.selectOne("btmo_admins", { username: `eq.${uname}` });
      if (!adm) return { ok: false, status: 404, code: "USER_NOT_FOUND", message: "کاربر یافت نشد." };
      return { ok: true, kind: "admin", admin: adm, ownerId: `admin:${adm.username}` };
    }
    const targetUser = await this._findUser(cleanTarget);
    if (!targetUser) return { ok: false, status: 404, code: "USER_NOT_FOUND", message: "کاربر یافت نشد." };
    return { ok: true, kind: "user", user: targetUser, ownerId: targetUser.id };
  }

  async registerUser({
    firstName,
    lastName,
    phone,
    nationalId,
    password,
    confirmPassword,
    role = "USER",
    organizationId = "",
    position = "PUBLIC",
    ageGroup = "",
    primaryInstrument = "",
    goalSummary = "",
    profileMeta = {},
  }) {
    const fName = String(firstName || "").trim();
    const lName = String(lastName || "").trim();
    if (fName.length < 2 || lName.length < 2) {
      return { ok: false, status: 400, code: "INVALID_NAME", message: "نام و نام خانوادگی معتبر وارد کنید." };
    }
    const normalizedPhone = isStrictIranianMobile(phone);
    if (!normalizedPhone) {
      return { ok: false, status: 400, code: "INVALID_PHONE", message: "شماره موبایل معتبر وارد کنید (مثال: 09123456789)." };
    }
    const rawMeta = profileMeta && typeof profileMeta === "object" && !Array.isArray(profileMeta) ? profileMeta : {};
    const nidInput = nationalId !== undefined ? nationalId : (rawMeta.nationalId ?? rawMeta.national_id ?? "");
    const nidCheck = isValidNationalId(nidInput, { required: true });
    if (!nidCheck.valid) {
      return {
        ok: false,
        status: 400,
        code: nidCheck.reason === "REQUIRED" ? "MISSING_NATIONAL_ID" : "INVALID_NATIONAL_ID",
        message: nidCheck.reason === "REQUIRED" ? "وارد کردن کد ملی ۱۰ رقمی الزامی است." : "کد ملی باید ۱۰ رقم معتبر باشد.",
      };
    }
    if (typeof password !== "string" || password.length < 8) {
      return { ok: false, status: 400, code: "WEAK_PASSWORD", message: "رمز عبور باید حداقل ۸ کاراکتر باشد." };
    }
    if (password !== confirmPassword) {
      return { ok: false, status: 400, code: "PASSWORD_MISMATCH", message: "رمز عبور و تکرار آن مطابقت ندارند." };
    }

    const existing = await this.db.selectOne("btmo_users", { phone: `eq.${normalizedPhone}` }, "id");
    if (existing) {
      return { ok: false, status: 409, code: "DUPLICATE_PHONE", message: "این شماره موبایل قبلاً ثبت شده است." };
    }
    const dupNational = await this._findUserByNationalId(nidCheck.normalized);
    if (dupNational) {
      return { ok: false, status: 409, code: "DUPLICATE_NATIONAL_ID", message: "این کد ملی قبلاً در سامانه ثبت شده است." };
    }

    const safeRole = role === "STUDENT" ? "STUDENT" : "USER";
    const userId = `u_${crypto.randomBytes(8).toString("hex")}`;
    const orgIdClean = organizationId && String(organizationId).trim() ? String(organizationId).trim().slice(0, 128) : null;
    const validPosition = ["PUBLIC", "SPECIALIZED", "ATLAS", "ANGELS"].includes(position) ? position : "PUBLIC";
    const safeMeta = sanitizePublicProfileMeta(rawMeta);

    const insertedUser = await this.db.insertOne("btmo_users", {
      id: userId,
      first_name: fName.slice(0, 80),
      last_name: lName.slice(0, 80),
      full_name: `${fName} ${lName}`.trim().slice(0, 160),
      phone: normalizedPhone,
      national_id: nidCheck.normalized,
      avatar_url: "",
      role: safeRole,
      angels_status: "NONE",
      organization_id: orgIdClean,
      assigned_org_title: "",
      position: validPosition,
      chat_rules_accepted: false,
      age_group: String(ageGroup || "").trim().slice(0, 60),
      primary_instrument: String(primaryInstrument || "").trim().slice(0, 120),
      goal_summary: String(goalSummary || "").trim().slice(0, 500),
      profile_meta: safeMeta,
    });

    await this.db.insertOne("btmo_user_credentials", {
      user_id: userId,
      password_hash: hashPassword(password),
      token_version: 1,
    });

    const token = this._issueToken({
      subject: normalizedPhone,
      audience: "user",
      role: safeRole,
      tokenVersion: 1,
      userId,
    });
    const supabaseJwt = this._issueSupabaseRlsJwt({ actorId: userId, btmoRole: safeRole });
    return {
      ok: true,
      status: 201,
      data: this._formatUserSessionResponse(insertedUser, token, supabaseJwt, null, []),
    };
  }

  async updateOwnProfile({
    token,
    firstName,
    lastName,
    phone,
    nationalId,
    position,
    organizationId,
    role,
    angelsStatus,
    ageGroup,
    primaryInstrument,
    goalSummary,
    profileMeta,
  }) {
    const auth = await this.verifyToken(token);
    if (!auth.ok) return auth;

    const mergedMetaInput =
      profileMeta && typeof profileMeta === "object" && !Array.isArray(profileMeta)
        ? { ...profileMeta }
        : {};
    const rawNationalId =
      nationalId !== undefined
        ? nationalId
        : (mergedMetaInput.nationalId ?? mergedMetaInput.national_id);

    if (position !== undefined) {
      const cleanPos = String(position || "").trim().toUpperCase();
      if (!USER_POSITIONS.includes(cleanPos)) {
        return {
          ok: false,
          status: 400,
          code: "INVALID_POSITION",
          message: "دسته‌بندی عضویت انتخاب‌شده معتبر نیست.",
        };
      }
    }

    if (auth.audience === "admin" && !auth.user) {
      const admin = auth.admin;
      if (admin.must_change_password) {
        return {
          ok: false,
          status: 403,
          code: "PASSWORD_CHANGE_REQUIRED",
          message: "ابتدا باید رمز عبور اولیه را تغییر دهید.",
        };
      }
      if (rawNationalId !== undefined) {
        const adminNidCheck = isValidNationalId(rawNationalId, { required: false });
        if (!adminNidCheck.valid) {
          return { ok: false, status: 400, code: "INVALID_NATIONAL_ID", message: "کد ملی باید ۱۰ رقم معتبر باشد." };
        }
      }
      const fName = String(firstName ?? admin.display_title ?? admin.username).trim().slice(0, 80);
      const lName = String(lastName ?? "").trim().slice(0, 80);
      if (fName.length < 2) {
        return { ok: false, status: 400, code: "INVALID_NAME", message: "نام معتبر وارد کنید." };
      }
      let nextPhone = "";
      if (phone !== undefined && String(phone).trim()) {
        const normalizedPhone = isStrictIranianMobile(phone);
        if (!normalizedPhone) {
          return { ok: false, status: 400, code: "INVALID_PHONE", message: "شماره تماس معتبر وارد کنید." };
        }
        nextPhone = normalizedPhone;
      }
      const nextDisplayTitle = `${fName} ${lName}`.trim().slice(0, 120);
      const nextManagedOrgId = organizationId !== undefined
        ? String(organizationId || "").trim().slice(0, 128)
        : (admin.managed_organization_id || "");
      await this.db.updateWhere(
        "btmo_admins",
        { username: `eq.${admin.username}` },
        {
          display_title: nextDisplayTitle,
          managed_organization_id: nextManagedOrgId,
          updated_at: new Date(this.nowFn()).toISOString(),
        }
      );
      const stateKey = `admin_profile_${admin.username}`;
      const existingExtra = await this.db.selectOne("btmo_system_state", { key: `eq.${stateKey}` });
      if (role !== undefined && String(role).trim()) {
        const nextRole = String(role).trim();
        if (nextRole === "Owner" && admin.role !== "Owner") {
          return {
            ok: false,
            status: 403,
            code: "OWNER_ESCALATION_FORBIDDEN",
            message: "فقط مالک می‌تواند سطح کاربری مالک را تغییر دهد.",
          };
        }
        if (admin.role === "Owner" && (ADMIN_ROLES.includes(nextRole) || USER_ROLES.includes(nextRole))) {
          await this.db.updateWhere("btmo_admins", { username: `eq.${admin.username}` }, { role: nextRole });
          admin.role = nextRole;
        }
      }
      const mergedProfileMeta = sanitizePublicProfileMeta({
        ...(existingExtra?.value?.profileMeta || {}),
        ...mergedMetaInput,
      });
      if (profileMeta?.avatarUrl !== undefined) {
        const cleanAv = String(profileMeta.avatarUrl || "").trim().slice(0, 350000);
        if (cleanAv) mergedProfileMeta.avatarUrl = cleanAv;
        else delete mergedProfileMeta.avatarUrl;
      }
      const existingPhotos = Array.isArray(existingExtra?.value?.profilePhotos) ? existingExtra.value.profilePhotos : [];
      const primaryPhoto = existingPhotos.find((p) => p.isPrimary) || existingPhotos[0] || null;
      const resolvedAvatarUrl = primaryPhoto?.imageUrl || mergedProfileMeta.avatarUrl || existingExtra?.value?.avatarUrl || "";
      if (resolvedAvatarUrl) mergedProfileMeta.avatarUrl = resolvedAvatarUrl;
      const resolvedAdminNid = rawNationalId !== undefined
        ? isValidNationalId(rawNationalId, { required: false }).normalized
        : (existingExtra?.value?.nationalId || "");
      const nextAngels = (angelsStatus !== undefined && ANGELS_STATUSES.includes(String(angelsStatus).trim().toUpperCase()))
        ? String(angelsStatus).trim().toUpperCase()
        : (existingExtra?.value?.angelsStatus || "APPROVED");
      const extraVal = {
        ...(existingExtra?.value || {}),
        firstName: fName,
        lastName: lName,
        phone: phone !== undefined ? nextPhone : (existingExtra?.value?.phone || ""),
        nationalId: resolvedAdminNid,
        position: position !== undefined ? String(position).trim().toUpperCase() : (existingExtra?.value?.position || "SPECIALIZED"),
        angelsStatus: nextAngels,
        ageGroup: ageGroup !== undefined ? String(ageGroup || "").trim().slice(0, 60) : (existingExtra?.value?.ageGroup || ""),
        primaryInstrument: primaryInstrument !== undefined ? String(primaryInstrument || "").trim().slice(0, 120) : (existingExtra?.value?.primaryInstrument || ""),
        goalSummary: goalSummary !== undefined ? String(goalSummary || "").trim().slice(0, 500) : (existingExtra?.value?.goalSummary || ""),
        avatarUrl: resolvedAvatarUrl,
        profilePhotos: existingPhotos,
        profileMeta: mergedProfileMeta,
      };
      await this.db.upsertOne("btmo_system_state", { key: stateKey, value: extraVal }, "key");
      const supabaseJwt = this._issueSupabaseRlsJwt({
        actorId: `admin:${admin.username}`,
        btmoRole: admin.role,
        managedOrgId: nextManagedOrgId,
      });
      return {
        ok: true,
        status: 200,
        data: {
          token,
          supabaseJwt,
          authenticated: true,
          audience: "admin",
          userId: `admin:${admin.username}`,
          username: admin.username,
          firstName: extraVal.firstName,
          lastName: extraVal.lastName,
          fullName: nextDisplayTitle || admin.username,
          displayTitle: nextDisplayTitle || admin.username,
          phone: extraVal.phone || "",
          nationalId: resolvedAdminNid,
          identityComplete: true,
          missingIdentityFields: [],
          phoneVerified: true,
          role: admin.role,
          roleLabel: roleToPersianLabel(admin.role),
          permissions: admin.permissions || [],
          organizationId: nextManagedOrgId,
          managedOrganizationId: nextManagedOrgId,
          position: extraVal.position || "SPECIALIZED",
          isRevoked: Boolean(admin.is_revoked),
          mustChangePassword: Boolean(admin.must_change_password),
          tokenVersion: admin.token_version || 1,
          angelsStatus: extraVal.angelsStatus || "APPROVED",
          ageGroup: extraVal.ageGroup || "",
          primaryInstrument: extraVal.primaryInstrument || "",
          goalSummary: extraVal.goalSummary || "",
          avatarUrl: resolvedAvatarUrl,
          profilePhotos: existingPhotos,
          profileMeta: extraVal.profileMeta || {},
        },
      };
    }

    if (auth.audience !== "user" && !auth.user) {
      return { ok: false, status: 400, code: "USER_REQUIRED", message: "ویرایش پروفایل فقط برای حساب کاربری مجاز است." };
    }

    const isAdminActor = auth.audience === "admin";
    if (!isAdminActor) {
      if (role !== undefined && String(role).trim() && String(role).trim() !== String(auth.user.role || "USER")) {
        return {
          ok: false,
          status: 403,
          code: "ROLE_ESCALATION_FORBIDDEN",
          message: "تغییر سطح کاربری فقط توسط مدیر مجاز است.",
        };
      }
      if (angelsStatus !== undefined && String(angelsStatus).trim() && String(angelsStatus).trim().toUpperCase() !== String(auth.user.angels_status || "NONE").toUpperCase()) {
        return {
          ok: false,
          status: 403,
          code: "ANGELS_STATUS_FORBIDDEN",
          message: "تغییر وضعیت عضویت انجلز فقط توسط مدیر مجاز است.",
        };
      }
    }

    const fName = String(firstName ?? auth.user.first_name ?? "").trim().slice(0, 80);
    const lName = String(lastName ?? auth.user.last_name ?? "").trim().slice(0, 80);
    if (fName.length < 2 || lName.length < 2) {
      return { ok: false, status: 400, code: "INVALID_NAME", message: "نام و نام خانوادگی معتبر وارد کنید." };
    }

    const effectiveRawNid = rawNationalId !== undefined
      ? rawNationalId
      : (auth.user.national_id || auth.user.profile_meta?.nationalId || auth.user.profile_meta?.national_id || "");
    const userNidCheck = isValidNationalId(effectiveRawNid, { required: true });
    if (!userNidCheck.valid) {
      return {
        ok: false,
        status: 400,
        code: userNidCheck.reason === "REQUIRED" ? "MISSING_NATIONAL_ID" : "INVALID_NATIONAL_ID",
        message: userNidCheck.reason === "REQUIRED" ? "وارد کردن کد ملی ۱۰ رقمی الزامی است." : "کد ملی واردشده معتبر نیست.",
      };
    }
    const nidOwner = await this._findUserByNationalId(userNidCheck.normalized, auth.user.id);
    if (nidOwner) {
      return {
        ok: false,
        status: 409,
        code: "DUPLICATE_NATIONAL_ID",
        message: "این کد ملی قبلاً برای حساب دیگری ثبت شده است.",
      };
    }

    let nextPhone = auth.user.phone;
    let nextToken = token;
    const effectivePhoneInput = phone !== undefined ? phone : auth.user.phone;
    const normalizedPhone = isStrictIranianMobile(effectivePhoneInput);
    if (!normalizedPhone) {
      return { ok: false, status: 400, code: "INVALID_PHONE", message: "شماره موبایل معتبر وارد کنید (مثال: 09123456789)." };
    }
    if (normalizedPhone !== auth.user.phone) {
      const clash = await this.db.selectOne("btmo_users", { phone: `eq.${normalizedPhone}` });
      if (clash && clash.id !== auth.user.id) {
        return { ok: false, status: 409, code: "DUPLICATE_PHONE", message: "این شماره موبایل قبلاً برای حساب دیگری ثبت شده است." };
      }
      nextPhone = normalizedPhone;
      const phoneVerified = Boolean(auth.user.phone_verified ?? auth.user.phoneVerified);
      const effectiveRole = (["Owner", "Admin"].includes(auth.user.role) && !phoneVerified)
        ? "USER"
        : (auth.user.role || "USER");
      nextToken = this._issueToken({
        subject: nextPhone,
        audience: "user",
        role: effectiveRole,
        tokenVersion: auth.creds?.token_version || 1,
        userId: auth.user.id,
      });
    }

    const existingMeta = (auth.user.profile_meta && typeof auth.user.profile_meta === "object")
      ? auth.user.profile_meta
      : {};
    const nextMeta = sanitizePublicProfileMeta({ ...existingMeta, ...mergedMetaInput });
    const photos = await this._loadUserProfilePhotos(auth.user.id);
    const primaryPhoto = photos.find((p) => p.isPrimary) || photos[0] || null;
    const nextAvatarUrl = primaryPhoto?.imageUrl || nextMeta.avatarUrl || auth.user.avatar_url || "";
    if (nextAvatarUrl) nextMeta.avatarUrl = nextAvatarUrl;

    const patch = {
      first_name: fName,
      last_name: lName,
      full_name: `${fName} ${lName}`.trim().slice(0, 160),
      phone: nextPhone,
      national_id: userNidCheck.normalized,
      avatar_url: nextAvatarUrl,
      age_group: String(ageGroup ?? auth.user.age_group ?? "").trim().slice(0, 60),
      primary_instrument: String(primaryInstrument ?? auth.user.primary_instrument ?? "").trim().slice(0, 120),
      goal_summary: String(goalSummary ?? auth.user.goal_summary ?? "").trim().slice(0, 500),
      profile_meta: nextMeta,
      updated_at: new Date(this.nowFn()).toISOString(),
    };
    if (organizationId !== undefined) {
      patch.organization_id = String(organizationId || "").trim().slice(0, 128);
    }
    if (position !== undefined) {
      patch.position = String(position).trim().toUpperCase();
    }
    if (isAdminActor) {
      if (role !== undefined && USER_ROLES.includes(String(role).trim())) {
        patch.role = String(role).trim();
      }
      if (angelsStatus !== undefined && ANGELS_STATUSES.includes(String(angelsStatus).trim().toUpperCase())) {
        patch.angels_status = String(angelsStatus).trim().toUpperCase();
      }
    }
    const updatedRows = await this.db.updateWhere("btmo_users", { id: `eq.${auth.user.id}` }, patch);
    const updated = Array.isArray(updatedRows) ? updatedRows[0] : updatedRows;
    const supabaseJwt = this._issueSupabaseRlsJwt({
      actorId: auth.user.id,
      btmoRole: patch.role || auth.user.role || "USER",
      managedOrgId: auth.user.managed_organization_id || "",
    });
    return {
      ok: true,
      status: 200,
      data: this._formatUserSessionResponse(updated || { ...auth.user, ...patch }, nextToken, supabaseJwt, null, photos),
    };
  }

  async loginUser({ phone, password, clientIp = "unknown" }) {
    const normalizedPhone = normalizePhone(phone) || String(phone || "").trim();
    const attemptKey = `user:${normalizedPhone}:${clientIp}`;
    const limit = this._checkRateLimit(attemptKey);
    if (limit.blocked) return { ok: false, ...limit };

    const user = await this.db.selectOne("btmo_users", { phone: `eq.${normalizedPhone}` });
    const creds = user
      ? await this.db.selectOne("btmo_user_credentials", { user_id: `eq.${user.id}` })
      : null;

    const valid = Boolean(user && creds && verifyPassword(String(password || ""), creds.password_hash));
    if (!valid) {
      return this._recordFailure(attemptKey, limit.record, limit.now);
    }
    if (user.is_revoked) {
      return {
        ok: false,
        status: 403,
        code: "ACCOUNT_REVOKED",
        message: "دسترسی این حساب کاربری لغو شده است.",
      };
    }

    this.attempts.delete(attemptKey);
    const phoneVerified = Boolean(user.phone_verified ?? user.phoneVerified);
    const effectiveRole = (["Owner", "Admin"].includes(user.role) && !phoneVerified)
      ? "USER"
      : (user.role || "USER");
    const token = this._issueToken({
      subject: user.phone,
      audience: "user",
      role: effectiveRole,
      tokenVersion: creds.token_version || 1,
      userId: user.id,
    });
    const supabaseJwt = this._issueSupabaseRlsJwt({
      actorId: user.id,
      btmoRole: effectiveRole,
      managedOrgId: user.managed_organization_id || "",
    });
    const photos = await this._loadUserProfilePhotos(user.id);
    return {
      ok: true,
      status: 200,
      data: this._formatUserSessionResponse(user, token, supabaseJwt, null, photos),
    };
  }

  _formatUserSessionResponse(user, token, supabaseJwt = "", specializedApproved = null, photos = null) {
    const phoneVerified = Boolean(user.phone_verified ?? user.phoneVerified);
    const isVerifiedStaff = phoneVerified && ["Owner", "Admin"].includes(user.role) && !user.is_revoked;
    const effectiveRole = (["Owner", "Admin"].includes(user.role) && !phoneVerified)
      ? "USER"
      : (user.role || "USER");
    const permissions = isVerifiedStaff
      ? (Array.isArray(user.permissions) && user.permissions.length > 0 ? user.permissions : defaultPermissionsForAdminRole(effectiveRole))
      : [];
    const derivedSpecialized = typeof specializedApproved === "boolean"
      ? specializedApproved
      : (effectiveRole === "AMBASSADOR" || isVerifiedStaff || user.angels_status === "APPROVED" || ["SPECIALIZED", "ATLAS", "ANGELS"].includes(user.position));
    const resolvedNid = String(user.national_id || user.profile_meta?.nationalId || user.profile_meta?.national_id || "").trim();
    const missingIdentityFields = [];
    if (String(user.first_name || "").trim().length < 2) missingIdentityFields.push("firstName");
    if (String(user.last_name || "").trim().length < 2) missingIdentityFields.push("lastName");
    if (!isStrictIranianMobile(user.phone)) missingIdentityFields.push("phone");
    if (!isValidNationalId(resolvedNid, { required: true }).valid) missingIdentityFields.push("nationalId");
    const safePhotos = Array.isArray(photos) ? photos : [];
    const primaryPhoto = safePhotos.find((p) => p.isPrimary) || safePhotos[0] || null;
    const cleanMeta = sanitizePublicProfileMeta(user.profile_meta || {});
    const avatarUrl = primaryPhoto?.imageUrl || user.avatar_url || cleanMeta.avatarUrl || "";
    if (avatarUrl) cleanMeta.avatarUrl = avatarUrl;
    return {
      token,
      supabaseJwt,
      authenticated: true,
      audience: isVerifiedStaff ? "admin" : "user",
      userId: user.id,
      username: isVerifiedStaff ? user.phone : "",
      firstName: user.first_name,
      lastName: user.last_name,
      fullName: user.full_name,
      displayTitle: isVerifiedStaff ? (user.full_name || "") : "",
      phone: user.phone,
      nationalId: resolvedNid,
      identityComplete: missingIdentityFields.length === 0,
      missingIdentityFields,
      phoneVerified,
      role: effectiveRole,
      roleLabel: roleToPersianLabel(effectiveRole),
      permissions,
      isRevoked: Boolean(user.is_revoked),
      mustChangePassword: false,
      angelsStatus: user.angels_status || "NONE",
      organizationId: user.organization_id || "",
      managedOrganizationId: user.managed_organization_id || "",
      assignedOrgTitle: user.assigned_org_title || "",
      position: user.position || "PUBLIC",
      specializedApproved: derivedSpecialized,
      chatRulesAccepted: Boolean(user.chat_rules_accepted) || isVerifiedStaff,
      ageGroup: user.age_group || "",
      primaryInstrument: user.primary_instrument || "",
      goalSummary: user.goal_summary || "",
      avatarUrl,
      profilePhotos: safePhotos,
      profileMeta: cleanMeta,
    };
  }

  async getSession({ token }) {
    const auth = await this.verifyToken(token);
    if (!auth.ok) return auth;
    if (auth.user) {
      const effectiveRole = (["Owner", "Admin"].includes(auth.user.role) && !Boolean(auth.user.phone_verified ?? auth.user.phoneVerified))
        ? "USER"
        : (auth.user.role || "USER");
      const supabaseJwt = this._issueSupabaseRlsJwt({
        actorId: auth.user.id,
        btmoRole: effectiveRole,
        managedOrgId: auth.user.managed_organization_id || "",
      });
      const photos = await this._loadUserProfilePhotos(auth.user.id);
      return {
        ok: true,
        status: 200,
        data: {
          ...this._formatUserSessionResponse(auth.user, token, supabaseJwt, null, photos),
          serverNowMs: this.nowFn(),
        },
      };
    }
    const admin = auth.admin;
    const extraState = await this.db.selectOne("btmo_system_state", { key: `eq.admin_profile_${admin.username}` });
    const extra = extraState?.value || {};
    const photos = Array.isArray(extra.profilePhotos) ? extra.profilePhotos : [];
    const primaryPhoto = photos.find((p) => p.isPrimary) || photos[0] || null;
    const cleanMeta = sanitizePublicProfileMeta(extra.profileMeta || {});
    const avatarUrl = primaryPhoto?.imageUrl || extra.avatarUrl || cleanMeta.avatarUrl || "";
    if (avatarUrl) cleanMeta.avatarUrl = avatarUrl;
    return {
      ok: true,
      status: 200,
      data: {
        token,
        authenticated: true,
        audience: "admin",
        userId: `admin:${admin.username}`,
        username: admin.username,
        firstName: extra.firstName || "",
        lastName: extra.lastName || "",
        fullName: admin.display_title || admin.username,
        displayTitle: admin.display_title || admin.username,
        phone: extra.phone || "",
        nationalId: extra.nationalId || "",
        identityComplete: true,
        missingIdentityFields: [],
        phoneVerified: true,
        role: admin.role,
        roleLabel: roleToPersianLabel(admin.role),
        permissions: admin.permissions || [],
        organizationId: admin.managed_organization_id || "",
        managedOrganizationId: admin.managed_organization_id || "",
        position: extra.position || "SPECIALIZED",
        isRevoked: Boolean(admin.is_revoked),
        mustChangePassword: Boolean(admin.must_change_password),
        tokenVersion: admin.token_version || 1,
        angelsStatus: "APPROVED",
        ageGroup: extra.ageGroup || "",
        primaryInstrument: extra.primaryInstrument || "",
        goalSummary: extra.goalSummary || "",
        avatarUrl,
        profilePhotos: photos,
        profileMeta: cleanMeta,
        serverNowMs: this.nowFn(),
      },
    };
  }

  async loginAdmin({ username, password, clientIp = "unknown" }) {
    const normalized = String(username || "").trim().toLowerCase();
    const attemptKey = `admin:${normalized}:${clientIp}`;
    const limit = this._checkRateLimit(attemptKey);
    if (limit.blocked) return { ok: false, ...limit };

    const admin = await this.db.selectOne("btmo_admins", { username: `eq.${normalized}` });
    const valid = Boolean(admin && verifyPassword(String(password || ""), admin.password_hash));
    if (!valid) {
      return this._recordFailure(attemptKey, limit.record, limit.now);
    }
    if (admin.is_revoked) {
      return {
        ok: false,
        status: 403,
        code: "ADMIN_REVOKED",
        message: "دسترسی این حساب مدیریتی توسط مدیر کل لغو شده است.",
      };
    }

    this.attempts.delete(attemptKey);
    const token = this._issueToken({
      subject: admin.username,
      audience: "admin",
      role: admin.role,
      tokenVersion: admin.token_version,
      mustChangePassword: admin.must_change_password,
    });
    const supabaseJwt = admin.must_change_password
      ? ""
      : this._issueSupabaseRlsJwt({
          actorId: `admin:${admin.username}`,
          btmoRole: admin.role,
          managedOrgId: admin.managed_organization_id || "",
        });
    const extraState = await this.db.selectOne("btmo_system_state", { key: `eq.admin_profile_${admin.username}` });
    const extra = extraState?.value || {};
    const photos = Array.isArray(extra.profilePhotos) ? extra.profilePhotos : [];
    const primaryPhoto = photos.find((p) => p.isPrimary) || photos[0] || null;
    const cleanMeta = sanitizePublicProfileMeta(extra.profileMeta || {});
    const avatarUrl = primaryPhoto?.imageUrl || extra.avatarUrl || cleanMeta.avatarUrl || "";
    if (avatarUrl) cleanMeta.avatarUrl = avatarUrl;
    await this._recordAuditLog({
      actorUsername: admin.username,
      actorRole: admin.role,
      action: "ADMIN_LOGIN",
      targetType: "ADMIN",
      targetId: admin.username,
      summary: `ورود مدیر ${admin.username} (${admin.role})`,
    });

    return {
      ok: true,
      status: 200,
      data: {
        token,
        supabaseJwt,
        username: admin.username,
        firstName: extra.firstName || "",
        lastName: extra.lastName || "",
        phone: extra.phone || "",
        nationalId: extra.nationalId || "",
        identityComplete: true,
        missingIdentityFields: [],
        phoneVerified: true,
        role: admin.role,
        permissions: admin.permissions || [],
        organizationId: admin.managed_organization_id || "",
        managedOrganizationId: admin.managed_organization_id || "",
        position: extra.position || "SPECIALIZED",
        displayTitle: admin.display_title || "",
        isRevoked: Boolean(admin.is_revoked),
        mustChangePassword: Boolean(admin.must_change_password),
        tokenVersion: admin.token_version,
        angelsStatus: "APPROVED",
        ageGroup: extra.ageGroup || "",
        primaryInstrument: extra.primaryInstrument || "",
        goalSummary: extra.goalSummary || "",
        avatarUrl,
        profilePhotos: photos,
        profileMeta: cleanMeta,
      },
    };
  }

  async listProfilePhotos({ token, userId = "me" }) {
    const auth = await this.verifyToken(token);
    if (!auth.ok) return auth;
    const target = await this._resolvePhotoOwner(auth, userId);
    if (!target.ok) return target;
    if (target.kind === "user") {
      const photos = await this._loadUserProfilePhotos(target.ownerId);
      const primary = photos.find((p) => p.isPrimary) || photos[0] || null;
      return {
        ok: true,
        status: 200,
        data: {
          userId: target.ownerId,
          photos,
          maxPhotos: 5,
          avatarUrl: primary?.imageUrl || target.user.avatar_url || "",
        },
      };
    }
    const extraState = await this.db.selectOne("btmo_system_state", { key: `eq.admin_profile_${target.admin.username}` }).catch(() => null);
    const photos = Array.isArray(extraState?.value?.profilePhotos) ? extraState.value.profilePhotos : [];
    const primary = photos.find((p) => p.isPrimary) || photos[0] || null;
    return {
      ok: true,
      status: 200,
      data: {
        userId: target.ownerId,
        photos,
        maxPhotos: 5,
        avatarUrl: primary?.imageUrl || extraState?.value?.avatarUrl || "",
      },
    };
  }

  async addProfilePhoto({
    token,
    mediaStore,
    fileName = "avatar.jpg",
    mimeType = "image/jpeg",
    base64Data = "",
    thumbBase64Data = "",
    thumbMimeType = "",
    width = 0,
    height = 0,
    setAsPrimary = false,
  }) {
    const auth = await this.verifyToken(token);
    if (!auth.ok) return auth;
    if (!mediaStore) {
      return { ok: false, status: 500, code: "MEDIA_STORE_UNAVAILABLE", message: "سرویس ذخیره تصویر فعال نیست." };
    }
    const owner = await this._resolvePhotoOwner(auth, "me");
    if (!owner.ok) return owner;

    const currentPhotos = owner.kind === "user"
      ? await this._loadUserProfilePhotos(owner.ownerId)
      : (Array.isArray((await this.db.selectOne("btmo_system_state", { key: `eq.admin_profile_${owner.admin.username}` }).catch(() => null))?.value?.profilePhotos)
        ? (await this.db.selectOne("btmo_system_state", { key: `eq.admin_profile_${owner.admin.username}` })).value.profilePhotos
        : []);
    if (currentPhotos.length >= 5) {
      return { ok: false, status: 400, code: "MAX_PROFILE_PHOTOS_REACHED", message: "حداکثر ۵ تصویر پروفایل برای هر کاربر مجاز است." };
    }
    const cleanMime = String(mimeType || "image/jpeg").trim().toLowerCase();
    if (!cleanMime.startsWith("image/")) {
      return { ok: false, status: 400, code: "UNSUPPORTED_MEDIA_TYPE", message: "فقط فایل تصویری مجاز است." };
    }
    const savedFull = mediaStore.saveBase64Media({
      fileName: fileName || "profile_photo.jpg",
      mimeType: cleanMime,
      base64Data,
      folder: "profile_photos",
      visibility: "profile_photo",
      scopeId: owner.ownerId,
      ownerUserId: owner.ownerId,
    });
    if (!savedFull.ok) return savedFull;

    let savedThumbData = savedFull.data;
    if (String(thumbBase64Data || "").trim()) {
      const cleanThumbMime = String(thumbMimeType || cleanMime || "image/jpeg").trim().toLowerCase();
      if (!cleanThumbMime.startsWith("image/")) {
        mediaStore.deleteMediaById(savedFull.data.id);
        return { ok: false, status: 400, code: "UNSUPPORTED_MEDIA_TYPE", message: "تصویر بندانگشتی باید فرمت تصویری معتبر داشته باشد." };
      }
      const savedThumb = mediaStore.saveBase64Media({
        fileName: `thumb_${fileName || "profile_photo.jpg"}`,
        mimeType: cleanThumbMime,
        base64Data: thumbBase64Data,
        folder: "profile_thumbs",
        visibility: "profile_photo",
        scopeId: owner.ownerId,
        ownerUserId: owner.ownerId,
      });
      if (!savedThumb.ok) {
        mediaStore.deleteMediaById(savedFull.data.id);
        return savedThumb;
      }
      savedThumbData = savedThumb.data;
    }

    const nowIso = new Date(this.nowFn()).toISOString();
    const makePrimary = currentPhotos.length === 0 || Boolean(setAsPrimary);
    const photoId = `pimg_${crypto.randomBytes(6).toString("hex")}`;

    if (owner.kind === "user") {
      if (makePrimary && currentPhotos.length > 0) {
        await this.db.updateWhere("user_profile_photos", { user_id: `eq.${owner.ownerId}` }, { is_primary: false, updated_at: nowIso });
      }
      await this.db.insertOne("user_profile_photos", {
        id: photoId,
        user_id: owner.ownerId,
        image_url: savedFull.data.url,
        thumbnail_url: savedThumbData.url,
        mime_type: savedFull.data.mimeType,
        width: Math.max(0, Number(width) || 0),
        height: Math.max(0, Number(height) || 0),
        size_bytes: savedFull.data.sizeBytes,
        sort_order: currentPhotos.length,
        is_primary: makePrimary,
        created_at: nowIso,
        updated_at: nowIso,
      });
      const updatedPhotos = await this._loadUserProfilePhotos(owner.ownerId);
      const primary = updatedPhotos.find((p) => p.isPrimary) || updatedPhotos[0] || null;
      const avatarUrl = primary?.imageUrl || savedFull.data.url;
      const nextMeta = sanitizePublicProfileMeta(owner.user.profile_meta || {});
      nextMeta.avatarUrl = avatarUrl;
      await this.db.updateWhere("btmo_users", { id: `eq.${owner.ownerId}` }, {
        avatar_url: avatarUrl,
        profile_meta: nextMeta,
        updated_at: nowIso,
      });
      const created = updatedPhotos.find((p) => p.id === photoId) || updatedPhotos[updatedPhotos.length - 1];
      return { ok: true, status: 201, data: { photo: created, photos: updatedPhotos, avatarUrl } };
    }

    const stateKey = `admin_profile_${owner.admin.username}`;
    const existingExtra = await this.db.selectOne("btmo_system_state", { key: `eq.${stateKey}` }).catch(() => null);
    const updatedPhotos = currentPhotos.map((p, idx) => ({
      ...p,
      sortOrder: idx,
      isPrimary: makePrimary ? false : Boolean(p.isPrimary),
    }));
    const photoItem = {
      id: photoId,
      userId: owner.ownerId,
      imageUrl: savedFull.data.url,
      thumbnailUrl: savedThumbData.url,
      mediaId: savedFull.data.id,
      thumbMediaId: savedThumbData.id === savedFull.data.id ? "" : savedThumbData.id,
      mimeType: savedFull.data.mimeType,
      width: Math.max(0, Number(width) || 0),
      height: Math.max(0, Number(height) || 0),
      sizeBytes: savedFull.data.sizeBytes,
      thumbSizeBytes: savedThumbData.sizeBytes,
      sortOrder: updatedPhotos.length,
      isPrimary: makePrimary,
      createdAt: nowIso,
      updatedAt: nowIso,
    };
    updatedPhotos.push(photoItem);
    const primary = updatedPhotos.find((p) => p.isPrimary) || updatedPhotos[0];
    const avatarUrl = primary?.imageUrl || "";
    const nextMeta = sanitizePublicProfileMeta({ ...(existingExtra?.value?.profileMeta || {}), avatarUrl });
    await this.db.upsertOne("btmo_system_state", {
      key: stateKey,
      value: { ...(existingExtra?.value || {}), avatarUrl, profilePhotos: updatedPhotos, profileMeta: nextMeta },
    }, "key");
    return { ok: true, status: 201, data: { photo: photoItem, photos: updatedPhotos, avatarUrl } };
  }

  async replaceProfilePhoto({
    token,
    photoId,
    mediaStore,
    fileName = "avatar.jpg",
    mimeType = "image/jpeg",
    base64Data = "",
    thumbBase64Data = "",
    thumbMimeType = "",
    width = 0,
    height = 0,
  }) {
    const auth = await this.verifyToken(token);
    if (!auth.ok) return auth;
    if (!mediaStore) {
      return { ok: false, status: 500, code: "MEDIA_STORE_UNAVAILABLE", message: "سرویس ذخیره تصویر فعال نیست." };
    }
    const owner = await this._resolvePhotoOwner(auth, "me");
    if (!owner.ok) return owner;
    const isUser = owner.kind === "user";
    const stateKey = isUser ? "" : `admin_profile_${owner.admin.username}`;
    const existingExtra = isUser ? null : await this.db.selectOne("btmo_system_state", { key: `eq.${stateKey}` }).catch(() => null);
    const photos = isUser
      ? await this._loadUserProfilePhotos(owner.ownerId)
      : (Array.isArray(existingExtra?.value?.profilePhotos) ? [...existingExtra.value.profilePhotos] : []);
    const idx = photos.findIndex((p) => p.id === photoId);
    if (idx < 0) {
      return { ok: false, status: 404, code: "PHOTO_NOT_FOUND", message: "تصویر مورد نظر یافت نشد." };
    }
    const prev = photos[idx];
    const cleanMime = String(mimeType || "image/jpeg").trim().toLowerCase();
    if (!cleanMime.startsWith("image/")) {
      return { ok: false, status: 400, code: "UNSUPPORTED_MEDIA_TYPE", message: "فقط فایل تصویری مجاز است." };
    }
    const savedFull = mediaStore.saveBase64Media({
      fileName: fileName || "profile_photo.jpg",
      mimeType: cleanMime,
      base64Data,
      folder: "profile_photos",
      visibility: "profile_photo",
      scopeId: owner.ownerId,
      ownerUserId: owner.ownerId,
    });
    if (!savedFull.ok) return savedFull;

    let savedThumbData = savedFull.data;
    if (String(thumbBase64Data || "").trim()) {
      const cleanThumbMime = String(thumbMimeType || cleanMime || "image/jpeg").trim().toLowerCase();
      if (!cleanThumbMime.startsWith("image/")) {
        mediaStore.deleteMediaById(savedFull.data.id);
        return { ok: false, status: 400, code: "UNSUPPORTED_MEDIA_TYPE", message: "تصویر بندانگشتی نامعتبر است." };
      }
      const savedThumb = mediaStore.saveBase64Media({
        fileName: `thumb_${fileName || "profile_photo.jpg"}`,
        mimeType: cleanThumbMime,
        base64Data: thumbBase64Data,
        folder: "profile_thumbs",
        visibility: "profile_photo",
        scopeId: owner.ownerId,
        ownerUserId: owner.ownerId,
      });
      if (!savedThumb.ok) {
        mediaStore.deleteMediaById(savedFull.data.id);
        return savedThumb;
      }
      savedThumbData = savedThumb.data;
    }

    if (prev.mediaId) mediaStore.deleteMediaById(prev.mediaId);
    if (prev.thumbMediaId) mediaStore.deleteMediaById(prev.thumbMediaId);

    const nowIso = new Date(this.nowFn()).toISOString();
    if (isUser) {
      await this.db.updateWhere("user_profile_photos", { id: `eq.${photoId}`, user_id: `eq.${owner.ownerId}` }, {
        image_url: savedFull.data.url,
        thumbnail_url: savedThumbData.url,
        mime_type: savedFull.data.mimeType,
        width: Math.max(0, Number(width) || 0),
        height: Math.max(0, Number(height) || 0),
        size_bytes: savedFull.data.sizeBytes,
        updated_at: nowIso,
      });
      const updatedPhotos = await this._loadUserProfilePhotos(owner.ownerId);
      const primary = updatedPhotos.find((p) => p.isPrimary) || updatedPhotos[0] || null;
      const avatarUrl = primary?.imageUrl || "";
      const nextMeta = sanitizePublicProfileMeta(owner.user.profile_meta || {});
      if (avatarUrl) nextMeta.avatarUrl = avatarUrl;
      await this.db.updateWhere("btmo_users", { id: `eq.${owner.ownerId}` }, {
        avatar_url: avatarUrl,
        profile_meta: nextMeta,
        updated_at: nowIso,
      });
      return { ok: true, status: 200, data: { photo: updatedPhotos.find((p) => p.id === photoId), photos: updatedPhotos, avatarUrl } };
    }

    const updatedPhoto = {
      ...prev,
      imageUrl: savedFull.data.url,
      thumbnailUrl: savedThumbData.url,
      mediaId: savedFull.data.id,
      thumbMediaId: savedThumbData.id === savedFull.data.id ? "" : savedThumbData.id,
      mimeType: savedFull.data.mimeType,
      width: Math.max(0, Number(width) || 0),
      height: Math.max(0, Number(height) || 0),
      sizeBytes: savedFull.data.sizeBytes,
      thumbSizeBytes: savedThumbData.sizeBytes,
      updatedAt: nowIso,
    };
    photos[idx] = updatedPhoto;
    const primary = photos.find((p) => p.isPrimary) || photos[0];
    const avatarUrl = primary?.imageUrl || "";
    const nextMeta = sanitizePublicProfileMeta({ ...(existingExtra?.value?.profileMeta || {}), avatarUrl });
    await this.db.upsertOne("btmo_system_state", {
      key: stateKey,
      value: { ...(existingExtra?.value || {}), avatarUrl, profilePhotos: photos, profileMeta: nextMeta },
    }, "key");
    return { ok: true, status: 200, data: { photo: updatedPhoto, photos, avatarUrl } };
  }

  async setPrimaryProfilePhoto({ token, photoId }) {
    const auth = await this.verifyToken(token);
    if (!auth.ok) return auth;
    const owner = await this._resolvePhotoOwner(auth, "me");
    if (!owner.ok) return owner;
    const nowIso = new Date(this.nowFn()).toISOString();

    if (owner.kind === "user") {
      const photos = await this._loadUserProfilePhotos(owner.ownerId);
      const target = photos.find((p) => p.id === photoId);
      if (!target) {
        return { ok: false, status: 404, code: "PHOTO_NOT_FOUND", message: "تصویر مورد نظر یافت نشد." };
      }
      await this.db.updateWhere("user_profile_photos", { user_id: `eq.${owner.ownerId}` }, { is_primary: false, updated_at: nowIso });
      await this.db.updateWhere("user_profile_photos", { id: `eq.${photoId}`, user_id: `eq.${owner.ownerId}` }, { is_primary: true, updated_at: nowIso });
      const updatedPhotos = await this._loadUserProfilePhotos(owner.ownerId);
      const updatedTarget = updatedPhotos.find((p) => p.id === photoId) || target;
      const avatarUrl = updatedTarget.imageUrl;
      const nextMeta = sanitizePublicProfileMeta(owner.user.profile_meta || {});
      nextMeta.avatarUrl = avatarUrl;
      await this.db.updateWhere("btmo_users", { id: `eq.${owner.ownerId}` }, {
        avatar_url: avatarUrl,
        profile_meta: nextMeta,
        updated_at: nowIso,
      });
      return { ok: true, status: 200, data: { photo: updatedTarget, photos: updatedPhotos, avatarUrl } };
    }

    const stateKey = `admin_profile_${owner.admin.username}`;
    const existingExtra = await this.db.selectOne("btmo_system_state", { key: `eq.${stateKey}` }).catch(() => null);
    const photos = Array.isArray(existingExtra?.value?.profilePhotos) ? [...existingExtra.value.profilePhotos] : [];
    const target = photos.find((p) => p.id === photoId);
    if (!target) {
      return { ok: false, status: 404, code: "PHOTO_NOT_FOUND", message: "تصویر مورد نظر یافت نشد." };
    }
    const updatedPhotos = photos.map((p) => ({
      ...p,
      isPrimary: p.id === photoId,
      updatedAt: p.id === photoId ? nowIso : p.updatedAt,
    }));
    const updatedTarget = updatedPhotos.find((p) => p.id === photoId);
    const avatarUrl = updatedTarget.imageUrl;
    const nextMeta = sanitizePublicProfileMeta({ ...(existingExtra?.value?.profileMeta || {}), avatarUrl });
    await this.db.upsertOne("btmo_system_state", {
      key: stateKey,
      value: { ...(existingExtra?.value || {}), avatarUrl, profilePhotos: updatedPhotos, profileMeta: nextMeta },
    }, "key");
    return { ok: true, status: 200, data: { photo: updatedTarget, photos: updatedPhotos, avatarUrl } };
  }

  async deleteProfilePhoto({ token, photoId, mediaStore = null }) {
    const auth = await this.verifyToken(token);
    if (!auth.ok) return auth;
    const owner = await this._resolvePhotoOwner(auth, "me");
    if (!owner.ok) return owner;
    const nowIso = new Date(this.nowFn()).toISOString();

    if (owner.kind === "user") {
      const photos = await this._loadUserProfilePhotos(owner.ownerId);
      const target = photos.find((p) => p.id === photoId);
      if (!target) {
        return { ok: false, status: 404, code: "PHOTO_NOT_FOUND", message: "تصویر مورد نظر یافت نشد." };
      }
      if (mediaStore) {
        if (target.mediaId) mediaStore.deleteMediaById(target.mediaId);
        if (target.thumbMediaId) mediaStore.deleteMediaById(target.thumbMediaId);
      }
      await this.db.deleteWhere("user_profile_photos", { id: `eq.${photoId}`, user_id: `eq.${owner.ownerId}` });
      const remaining = photos.filter((p) => p.id !== photoId);
      if (target.isPrimary && remaining.length > 0 && !remaining.some((p) => p.isPrimary)) {
        await this.db.updateWhere("user_profile_photos", { id: `eq.${remaining[0].id}`, user_id: `eq.${owner.ownerId}` }, { is_primary: true, updated_at: nowIso });
        remaining[0].isPrimary = true;
      }
      for (let i = 0; i < remaining.length; i++) {
        if (remaining[i].sortOrder !== i) {
          remaining[i].sortOrder = i;
          await this.db.updateWhere("user_profile_photos", { id: `eq.${remaining[i].id}`, user_id: `eq.${owner.ownerId}` }, { sort_order: i });
        }
      }
      const primary = remaining.find((p) => p.isPrimary) || remaining[0] || null;
      const avatarUrl = primary?.imageUrl || "";
      const nextMeta = sanitizePublicProfileMeta(owner.user.profile_meta || {});
      if (avatarUrl) nextMeta.avatarUrl = avatarUrl;
      else delete nextMeta.avatarUrl;
      await this.db.updateWhere("btmo_users", { id: `eq.${owner.ownerId}` }, {
        avatar_url: avatarUrl,
        profile_meta: nextMeta,
        updated_at: nowIso,
      });
      return { ok: true, status: 200, data: { deletedId: photoId, photos: remaining, avatarUrl } };
    }

    const stateKey = `admin_profile_${owner.admin.username}`;
    const existingExtra = await this.db.selectOne("btmo_system_state", { key: `eq.${stateKey}` }).catch(() => null);
    const photos = Array.isArray(existingExtra?.value?.profilePhotos) ? [...existingExtra.value.profilePhotos] : [];
    const target = photos.find((p) => p.id === photoId);
    if (!target) {
      return { ok: false, status: 404, code: "PHOTO_NOT_FOUND", message: "تصویر مورد نظر یافت نشد." };
    }
    if (mediaStore) {
      if (target.mediaId) mediaStore.deleteMediaById(target.mediaId);
      if (target.thumbMediaId) mediaStore.deleteMediaById(target.thumbMediaId);
    }
    const remaining = photos.filter((p) => p.id !== photoId).map((p, idx) => ({ ...p, sortOrder: idx }));
    if (target.isPrimary && remaining.length > 0 && !remaining.some((p) => p.isPrimary)) {
      remaining[0].isPrimary = true;
    }
    const primary = remaining.find((p) => p.isPrimary) || remaining[0] || null;
    const avatarUrl = primary?.imageUrl || "";
    const nextMeta = sanitizePublicProfileMeta(existingExtra?.value?.profileMeta || {});
    if (avatarUrl) nextMeta.avatarUrl = avatarUrl;
    else delete nextMeta.avatarUrl;
    await this.db.upsertOne("btmo_system_state", {
      key: stateKey,
      value: { ...(existingExtra?.value || {}), avatarUrl, profilePhotos: remaining, profileMeta: nextMeta },
    }, "key");
    return { ok: true, status: 200, data: { deletedId: photoId, photos: remaining, avatarUrl } };
  }

  async requireActiveAdmin(token, { allowWhenPasswordChangeRequired = false, requiredRoles = ADMIN_ROLES, requiredPermission = null } = {}) {
    const check = await this.verifyToken(token);
    if (!check.ok) return check;
    if (check.audience !== "admin" || !ADMIN_ROLES.includes(check.admin.role)) {
      return {
        ok: false,
        status: 403,
        code: "FORBIDDEN_USER_ROUTE",
        message: "کاربران عادی و سفیران اجازه دسترسی به پنل مدیریت را ندارند.",
      };
    }
    if (check.admin.is_revoked) {
      return {
        ok: false,
        status: 403,
        code: "ADMIN_REVOKED",
        message: "دسترسی این حساب مدیریتی لغو شده است.",
      };
    }
    if (!allowWhenPasswordChangeRequired && check.admin.must_change_password) {
      return {
        ok: false,
        status: 403,
        code: "PASSWORD_CHANGE_REQUIRED",
        message: "ابتدا باید رمز عبور اولیه را تغییر دهید.",
      };
    }
    if (!requiredRoles.includes(check.admin.role)) {
      return {
        ok: false,
        status: 403,
        code: "INSUFFICIENT_ROLE",
        message: "نقش شما مجوز انجام این عملیات مدیریتی را ندارد.",
      };
    }
    if (requiredPermission && check.admin.role !== "Owner") {
      const perms = Array.isArray(check.admin.permissions) ? check.admin.permissions : [];
      if (!hasEffectivePermission(perms, requiredPermission)) {
        return {
          ok: false,
          status: 403,
          code: "INSUFFICIENT_PERMISSION",
          message: "دسترسی به این بخش برای حساب شما فعال نیست.",
        };
      }
    }
    return check;
  }

  async changePassword({ token, newPassword, confirmPassword }) {
    const auth = await this.requireActiveAdmin(token, { allowWhenPasswordChangeRequired: true });
    if (!auth.ok) return auth;

    if (typeof newPassword !== "string" || newPassword.length < 12) {
      return { ok: false, status: 400, code: "WEAK_PASSWORD", message: "رمز عبور جدید باید حداقل ۱۲ کاراکتر داشته باشد." };
    }
    if (newPassword !== confirmPassword) {
      return { ok: false, status: 400, code: "PASSWORD_MISMATCH", message: "رمز جدید و تکرار آن با یکدیگر مطابقت ندارند." };
    }

    const admin = auth.admin;
    const newDigest = crypto.createHash("sha256").update(newPassword).digest("hex");
    if (
      (admin.initial_password_digest && newDigest === admin.initial_password_digest) ||
      verifyPassword(newPassword, admin.password_hash)
    ) {
      return {
        ok: false,
        status: 400,
        code: "INITIAL_PASSWORD_FORBIDDEN",
        message: "امکان استفاده مجدد از رمز اولیه یا رمز فعلی وجود ندارد.",
      };
    }

    const nextVersion = (admin.token_version || 1) + 1;
    await this.db.updateWhere(
      "btmo_admins",
      { username: `eq.${admin.username}` },
      {
        password_hash: hashPassword(newPassword),
        must_change_password: false,
        initial_password_invalidated: true,
        token_version: nextVersion,
        updated_at: new Date(this.nowFn()).toISOString(),
      }
    );

    const freshToken = this._issueToken({
      subject: admin.username,
      audience: "admin",
      role: admin.role,
      tokenVersion: nextVersion,
      mustChangePassword: false,
    });
    const supabaseJwt = this._issueSupabaseRlsJwt({
      actorId: `admin:${admin.username}`,
      btmoRole: admin.role,
      managedOrgId: admin.managed_organization_id || "",
    });
    return {
      ok: true,
      status: 200,
      data: {
        token: freshToken,
        supabaseJwt,
        username: admin.username,
        phoneVerified: true,
        role: admin.role,
        permissions: admin.permissions || [],
        organizationId: admin.managed_organization_id || "",
        managedOrganizationId: admin.managed_organization_id || "",
        displayTitle: admin.display_title || "",
        isRevoked: Boolean(admin.is_revoked),
        mustChangePassword: false,
        tokenVersion: nextVersion,
        angelsStatus: "APPROVED",
      },
    };
  }

  async logoutAllSessions({ token }) {
    const auth = await this.requireActiveAdmin(token, { allowWhenPasswordChangeRequired: false });
    if (!auth.ok) return auth;
    const nextVersion = (auth.admin.token_version || 1) + 1;
    await this.db.updateWhere(
      "btmo_admins",
      { username: `eq.${auth.admin.username}` },
      { token_version: nextVersion, updated_at: new Date(this.nowFn()).toISOString() }
    );
    const freshToken = this._issueToken({
      subject: auth.admin.username,
      audience: "admin",
      role: auth.admin.role,
      tokenVersion: nextVersion,
      mustChangePassword: false,
    });
    return { ok: true, status: 200, data: { token: freshToken, tokenVersion: nextVersion } };
  }

  async _readSystemStateMap(key) {
    try {
      const row = await this.db.selectOne("btmo_system_state", { key: `eq.${key}` });
      return row && row.value && typeof row.value === "object" ? row.value : {};
    } catch {
      return {};
    }
  }

  async _writeSystemStateMap(key, value) {
    await this.db.upsertOne("btmo_system_state", { key, value: value || {} }, "key");
  }

  async listAdmins({ token }) {
    const auth = await this.requireActiveAdmin(token, { requiredRoles: ["Owner"] });
    if (!auth.ok) return auth;
    const [rows, userRows, profileMap] = await Promise.all([
      this.db.selectAll(
        "btmo_admins",
        {},
        "username,role,permissions,managed_organization_id,display_title,is_revoked,revoked_at,must_change_password,created_at"
      ),
      this.db.selectAll("btmo_users", {}),
      this._readSystemStateMap("mok_admin_profiles"),
    ]);
    const admins = rows.map((a) => {
      const meta = (profileMap && profileMap[a.username]) || {};
      return {
        username: a.username,
        role: a.role,
        roleLabel: roleToPersianLabel(a.role),
        permissions: a.permissions || [],
        managedOrganizationId: a.managed_organization_id || "",
        displayTitle: a.display_title || meta.displayTitle || "",
        firstName: meta.firstName || "",
        lastName: meta.lastName || "",
        phone: meta.phone || "",
        nationalCode: meta.nationalCode || "",
        membershipCategory: meta.membershipCategory || "",
        userLevel: meta.userLevel || a.role || "",
        membershipStatus: meta.membershipStatus || (a.is_revoked ? "INACTIVE" : "ACTIVE"),
        notes: meta.notes || "",
        linkedUserId: meta.linkedUserId || "",
        accountSource: "ADMIN_ACCOUNT",
        isRevoked: Boolean(a.is_revoked),
        revokedAt: a.revoked_at || "",
        mustChangePassword: Boolean(a.must_change_password),
        createdAt: a.created_at || "",
      };
    });
    const seen = new Set(admins.map((a) => a.username));
    for (const u of userRows) {
      const phoneVerified = Boolean(u.phone_verified ?? u.phoneVerified);
      if (["Owner", "Admin"].includes(u.role) && phoneVerified && !seen.has(u.phone)) {
        seen.add(u.phone);
        const meta = (profileMap && profileMap[u.phone]) || {};
        const nameParts = String(u.full_name || "").trim().split(/\s+/).filter(Boolean);
        admins.push({
          username: u.phone,
          role: u.role,
          roleLabel: roleToPersianLabel(u.role),
          permissions: Array.isArray(u.permissions) && u.permissions.length > 0
            ? u.permissions
            : defaultPermissionsForAdminRole(u.role),
          managedOrganizationId: u.managed_organization_id || "",
          displayTitle: meta.displayTitle || u.full_name || "",
          firstName: meta.firstName || nameParts[0] || "",
          lastName: meta.lastName || nameParts.slice(1).join(" ") || "",
          phone: u.phone || "",
          nationalCode: meta.nationalCode || u.national_id || "",
          membershipCategory: meta.membershipCategory || "",
          userLevel: meta.userLevel || u.role || "",
          membershipStatus: meta.membershipStatus || (u.is_revoked ? "INACTIVE" : "ACTIVE"),
          notes: meta.notes || "",
          linkedUserId: u.id || "",
          accountSource: "USER_ROLE",
          isRevoked: Boolean(u.is_revoked),
          revokedAt: u.revoked_at || "",
          mustChangePassword: false,
          createdAt: u.created_at || "",
        });
      }
    }
    return { ok: true, status: 200, data: { admins } };
  }

  async listAuditLogs({ token, limit = 100 }) {
    const auth = await this.requireActiveAdmin(token, { requiredRoles: ["Owner"] });
    if (!auth.ok) return auth;
    const rows = await this.db.selectAll("admin_audit_logs", { order: "created_at.desc", limit: String(Math.min(300, Math.max(1, Number(limit) || 100))) });
    return {
      ok: true,
      status: 200,
      data: {
        logs: rows.map((l) => ({
          id: l.id,
          actorUsername: l.actor_username || "",
          actorRole: l.actor_role || "",
          action: l.action || "",
          targetType: l.target_type || "",
          targetId: l.target_id || "",
          summary: l.summary || "",
          metadata: l.metadata || {},
          createdAt: l.created_at || "",
        })),
      },
    };
  }

  async createAdmin({
    token,
    username,
    password,
    role = "Content Manager",
    permissions = ["PAGES"],
    managedOrganizationId = "",
    displayTitle = "",
    firstName = "",
    lastName = "",
    phone = "",
    nationalCode = "",
    membershipCategory = "",
    userLevel = "",
    membershipStatus = "ACTIVE",
    notes = "",
  }) {
    const auth = await this.requireActiveAdmin(token, { requiredRoles: ["Owner"] });
    if (!auth.ok) return auth;

    const targetRole = ADMIN_ROLES.includes(role) ? role : "Content Manager";
    const normalized = String(username || "").trim().toLowerCase();
    if (!normalized || normalized.length < 3) {
      return { ok: false, status: 400, code: "INVALID_USERNAME", message: "نام کاربری معتبر وارد کنید." };
    }
    const existing = await this.db.selectOne("btmo_admins", { username: `eq.${normalized}` }, "username");
    if (existing) {
      return { ok: false, status: 409, code: "ADMIN_EXISTS", message: "این حساب مدیریت قبلاً ایجاد شده است." };
    }
    if (typeof password !== "string" || password.length < 12) {
      return { ok: false, status: 400, code: "WEAK_PASSWORD", message: "رمز مدیر جدید باید حداقل ۱۲ کاراکتر باشد." };
    }
    const perms = targetRole === "Owner"
      ? ["ALL"]
      : (Array.isArray(permissions) && permissions.length > 0
        ? permissions
        : defaultPermissionsForAdminRole(targetRole));
    const managedClean = String(managedOrganizationId || "").trim().slice(0, 128);
    const cleanFirst = String(firstName || "").trim().slice(0, 80);
    const cleanLast = String(lastName || "").trim().slice(0, 80);
    const titleClean = String(displayTitle || "").trim().slice(0, 120) || [cleanFirst, cleanLast].filter(Boolean).join(" ").trim();
    const metaEntry = {
      firstName: cleanFirst,
      lastName: cleanLast,
      phone: String(phone || "").trim().slice(0, 24),
      nationalCode: String(nationalCode || "").trim().slice(0, 20),
      membershipCategory: String(membershipCategory || "").trim().slice(0, 80),
      userLevel: String(userLevel || targetRole).trim().slice(0, 60),
      membershipStatus: String(membershipStatus || "ACTIVE").trim().slice(0, 40),
      notes: String(notes || "").trim().slice(0, 500),
      displayTitle: titleClean,
    };

    await this.db.insertOne("btmo_admins", {
      username: normalized,
      role: targetRole,
      permissions: perms,
      managed_organization_id: managedClean,
      display_title: titleClean,
      is_revoked: false,
      must_change_password: true,
      initial_password_invalidated: true,
      initial_password_digest: null,
      password_hash: hashPassword(password),
      token_version: 1,
    });
    const profiles = await this._readSystemStateMap("mok_admin_profiles");
    profiles[normalized] = metaEntry;
    await this._writeSystemStateMap("mok_admin_profiles", profiles);
    await this._recordAuditLog({
      actorUsername: auth.admin.username,
      actorRole: auth.admin.role,
      action: "ADMIN_CREATE",
      targetType: "ADMIN",
      targetId: normalized,
      summary: `ایجاد مدیر ${normalized} (${targetRole}) با دسترسی [${perms.join(", ")}]`,
    });
    return {
      ok: true,
      status: 201,
      data: {
        username: normalized,
        role: targetRole,
        roleLabel: roleToPersianLabel(targetRole),
        permissions: perms,
        managedOrganizationId: managedClean,
        displayTitle: titleClean,
        ...metaEntry,
        isRevoked: false,
        mustChangePassword: true,
      },
    };
  }

  async updateAdminRole({
    token,
    targetUsername,
    newRole,
    permissions,
    isRevoked,
    managedOrganizationId,
    displayTitle,
    firstName,
    lastName,
    phone,
    nationalCode,
    membershipCategory,
    userLevel,
    membershipStatus,
    notes,
  }) {
    const auth = await this.requireActiveAdmin(token, { requiredRoles: ["Owner"] });
    if (!auth.ok) return auth;
    const normalized = String(targetUsername || "").trim().toLowerCase();
    const target = await this.db.selectOne("btmo_admins", { username: `eq.${normalized}` });
    const phoneLookup = !target ? normalizePhone(targetUsername) : null;
    const staffUser = !target && phoneLookup
      ? await this.db.selectOne("btmo_users", { phone: `eq.${phoneLookup}` })
      : null;

    if (!target && (!staffUser || !["Owner", "Admin"].includes(staffUser.role))) {
      return { ok: false, status: 404, code: "NOT_FOUND", message: "مدیر مورد نظر یافت نشد." };
    }
    const currentRole = target ? target.role : staffUser.role;
    const resolvedRole = newRole || currentRole;
    if (!ADMIN_ROLES.includes(resolvedRole)) {
      return { ok: false, status: 400, code: "INVALID_ROLE", message: "نقش انتخاب‌شده معتبر نیست." };
    }
    if (currentRole === "Owner" && (resolvedRole !== "Owner" || isRevoked === true)) {
      return { ok: false, status: 403, code: "OWNER_PROTECTED", message: "امکان کاهش سطح یا لغو دسترسی مالک وجود ندارد." };
    }
    const nextPerms = Array.isArray(permissions)
      ? (resolvedRole === "Owner" ? ["ALL"] : permissions)
      : ((target ? target.permissions : staffUser.permissions) || []);

    const profiles = await this._readSystemStateMap("mok_admin_profiles");
    const profileKey = target ? normalized : staffUser.phone;
    const prevMeta = profiles[profileKey] || {};
    const nextMeta = {
      ...prevMeta,
      ...(typeof firstName === "string" ? { firstName: firstName.trim().slice(0, 80) } : {}),
      ...(typeof lastName === "string" ? { lastName: lastName.trim().slice(0, 80) } : {}),
      ...(typeof phone === "string" && target ? { phone: phone.trim().slice(0, 24) } : {}),
      ...(typeof nationalCode === "string" ? { nationalCode: nationalCode.trim().slice(0, 20) } : {}),
      ...(typeof membershipCategory === "string" ? { membershipCategory: membershipCategory.trim().slice(0, 80) } : {}),
      ...(typeof userLevel === "string" ? { userLevel: userLevel.trim().slice(0, 60) } : {}),
      ...(typeof membershipStatus === "string" ? { membershipStatus: membershipStatus.trim().slice(0, 40) } : {}),
      ...(typeof notes === "string" ? { notes: notes.trim().slice(0, 500) } : {}),
      ...(typeof displayTitle === "string" ? { displayTitle: displayTitle.trim().slice(0, 120) } : {}),
    };

    if (target) {
      const patch = {
        role: resolvedRole,
        permissions: nextPerms,
        updated_at: new Date(this.nowFn()).toISOString(),
      };
      if (typeof managedOrganizationId === "string") {
        patch.managed_organization_id = managedOrganizationId.trim().slice(0, 128);
      }
      if (typeof displayTitle === "string") {
        patch.display_title = displayTitle.trim().slice(0, 120);
      }
      if (typeof isRevoked === "boolean") {
        patch.is_revoked = isRevoked;
        patch.revoked_at = isRevoked ? new Date(this.nowFn()).toISOString() : null;
        if (isRevoked) {
          patch.token_version = (target.token_version || 1) + 1;
        }
      }
      await this.db.updateWhere("btmo_admins", { username: `eq.${normalized}` }, patch);
    } else {
      const userPatch = {
        role: resolvedRole === "Content Manager" || resolvedRole === "Org Manager" ? "Admin" : resolvedRole,
        permissions: nextPerms,
        updated_at: new Date(this.nowFn()).toISOString(),
      };
      if (typeof managedOrganizationId === "string") {
        userPatch.managed_organization_id = managedOrganizationId.trim().slice(0, 128);
      }
      const combinedName = [nextMeta.firstName, nextMeta.lastName].filter(Boolean).join(" ").trim();
      if (combinedName) userPatch.full_name = combinedName;
      if (typeof isRevoked === "boolean") {
        userPatch.is_revoked = isRevoked;
        userPatch.revoked_at = isRevoked ? new Date(this.nowFn()).toISOString() : null;
        if (isRevoked) {
          userPatch.token_version = (staffUser.token_version || 1) + 1;
        }
      }
      await this.db.updateWhere("btmo_users", { id: `eq.${staffUser.id}` }, userPatch);
    }

    profiles[profileKey] = nextMeta;
    await this._writeSystemStateMap("mok_admin_profiles", profiles);
    await this._recordAuditLog({
      actorUsername: auth.admin.username,
      actorRole: auth.admin.role,
      action: isRevoked === true ? "ADMIN_REVOKE" : (isRevoked === false ? "ADMIN_RESTORE" : "ADMIN_UPDATE"),
      targetType: "ADMIN",
      targetId: profileKey,
      summary: `به‌روزرسانی ${profileKey}: نقش=${resolvedRole}، لغو=${Boolean(isRevoked ?? (target ? target.is_revoked : staffUser.is_revoked))}`,
    });
    return {
      ok: true,
      status: 200,
      data: {
        username: profileKey,
        role: resolvedRole,
        roleLabel: roleToPersianLabel(resolvedRole),
        permissions: nextPerms,
        managedOrganizationId: typeof managedOrganizationId === "string"
          ? managedOrganizationId.trim()
          : ((target ? target.managed_organization_id : staffUser.managed_organization_id) || ""),
        displayTitle: nextMeta.displayTitle || (target ? target.display_title : staffUser.full_name) || "",
        firstName: nextMeta.firstName || "",
        lastName: nextMeta.lastName || "",
        phone: nextMeta.phone || (staffUser ? staffUser.phone : ""),
        nationalCode: nextMeta.nationalCode || "",
        membershipCategory: nextMeta.membershipCategory || "",
        userLevel: nextMeta.userLevel || resolvedRole,
        membershipStatus: nextMeta.membershipStatus || "ACTIVE",
        notes: nextMeta.notes || "",
        isRevoked: Boolean(isRevoked ?? (target ? target.is_revoked : staffUser.is_revoked)),
      },
    };
  }

  async updateOwnAdminProfile({
    token,
    displayTitle,
    firstName,
    lastName,
    phone,
    nationalCode,
    membershipCategory,
  }) {
    const auth = await this.requireActiveAdmin(token);
    if (!auth.ok) return auth;
    const username = auth.admin.username;
    const profiles = await this._readSystemStateMap("mok_admin_profiles");
    const prev = profiles[username] || {};
    const next = {
      ...prev,
      ...(typeof firstName === "string" ? { firstName: firstName.trim().slice(0, 80) } : {}),
      ...(typeof lastName === "string" ? { lastName: lastName.trim().slice(0, 80) } : {}),
      ...(typeof displayTitle === "string" ? { displayTitle: displayTitle.trim().slice(0, 120) } : {}),
      ...(typeof phone === "string" ? { phone: phone.trim().slice(0, 24) } : {}),
      ...(typeof nationalCode === "string" ? { nationalCode: nationalCode.trim().slice(0, 20) } : {}),
      ...(typeof membershipCategory === "string" ? { membershipCategory: membershipCategory.trim().slice(0, 80) } : {}),
    };
    profiles[username] = next;
    await this._writeSystemStateMap("mok_admin_profiles", profiles);
    const adminRow = await this.db.selectOne("btmo_admins", { username: `eq.${username}` }, "username");
    if (adminRow && typeof displayTitle === "string") {
      await this.db.updateWhere("btmo_admins", { username: `eq.${username}` }, {
        display_title: displayTitle.trim().slice(0, 120),
        updated_at: new Date(this.nowFn()).toISOString(),
      });
    }
    await this._recordAuditLog({
      actorUsername: username,
      actorRole: auth.admin.role,
      action: "ADMIN_SELF_PROFILE_UPDATE",
      targetType: "ADMIN",
      targetId: username,
      summary: `ویرایش اطلاعات پروفایل توسط مدیر ${username}`,
    });
    return {
      ok: true,
      status: 200,
      data: {
        username,
        role: auth.admin.role,
        displayTitle: next.displayTitle || "",
        firstName: next.firstName || "",
        lastName: next.lastName || "",
        phone: next.phone || "",
        nationalCode: next.nationalCode || "",
        membershipCategory: next.membershipCategory || "",
      },
    };
  }

  async removeAdmin({ token, targetUsername, preserveUserAccount = true }) {
    const auth = await this.requireActiveAdmin(token, { requiredRoles: ["Owner"] });
    if (!auth.ok) return auth;
    const normalized = String(targetUsername || "").trim().toLowerCase();
    if (!normalized) {
      return { ok: false, status: 400, code: "INVALID_USERNAME", message: "شناسه مدیر نامعتبر است." };
    }
    if (normalized === String(auth.admin.username || "").trim().toLowerCase()) {
      return { ok: false, status: 403, code: "CANNOT_REMOVE_SELF", message: "امکان برکناری یا حذف حساب مالک فعلی وجود ندارد." };
    }
    const adminRow = await this.db.selectOne("btmo_admins", { username: `eq.${normalized}` });
    const phoneLookup = normalizePhone(targetUsername);
    const userRow = phoneLookup
      ? await this.db.selectOne("btmo_users", { phone: `eq.${phoneLookup}` })
      : null;

    if (!adminRow && (!userRow || !["Owner", "Admin"].includes(userRow.role))) {
      return { ok: false, status: 404, code: "NOT_FOUND", message: "مدیر مورد نظر یافت نشد." };
    }
    if ((adminRow && adminRow.role === "Owner") || (userRow && userRow.role === "Owner")) {
      return { ok: false, status: 403, code: "OWNER_PROTECTED", message: "امکان حذف یا برکناری مالک سیستم وجود ندارد." };
    }

    let preservedUser = false;
    if (adminRow) {
      await this.db.updateWhere("btmo_admins", { username: `eq.${normalized}` }, {
        is_revoked: true,
        token_version: (adminRow.token_version || 1) + 1,
      });
      await this.db.deleteWhere("btmo_admins", { username: `eq.${normalized}` });
    }
    if (userRow && preserveUserAccount) {
      await this.db.updateWhere("btmo_users", { id: `eq.${userRow.id}` }, {
        role: "USER",
        permissions: [],
        managed_organization_id: "",
        token_version: (userRow.token_version || 1) + 1,
        updated_at: new Date(this.nowFn()).toISOString(),
      });
      preservedUser = true;
    }

    const profiles = await this._readSystemStateMap("mok_admin_profiles");
    if (profiles[normalized]) {
      delete profiles[normalized];
      await this._writeSystemStateMap("mok_admin_profiles", profiles);
    }

    const pushState = await this._readSystemStateMap("mok_push_tokens");
    const tokens = Array.isArray(pushState.tokens) ? pushState.tokens : [];
    const filteredTokens = tokens.filter((t) => t.actorId !== `admin:${normalized}`);
    if (filteredTokens.length !== tokens.length) {
      await this._writeSystemStateMap("mok_push_tokens", { tokens: filteredTokens });
    }

    await this._recordAuditLog({
      actorUsername: auth.admin.username,
      actorRole: auth.admin.role,
      action: "ADMIN_REMOVE",
      targetType: "ADMIN",
      targetId: normalized,
      summary: `برکناری و حذف دسترسی مدیر ${normalized}${preservedUser ? " (حساب کاربری عادی حفظ شد)" : ""}`,
    });
    return {
      ok: true,
      status: 200,
      data: {
        removed: true,
        username: normalized,
        preservedUserAccount: preservedUser,
        message: "مدیر با موفقیت برکنار و تمام نشست‌های مدیریتی او باطل شد.",
      },
    };
  }

  async listUsers({ token }) {
    const auth = await this.requireActiveAdmin(token, { requiredRoles: ["Owner"] });
    if (!auth.ok) return auth;
    const rows = await this.db.selectAll(
      "btmo_users",
      {},
      "id,first_name,last_name,full_name,phone,national_id,role,angels_status,organization_id,managed_organization_id,assigned_org_title,position,created_at"
    );
    return {
      ok: true,
      status: 200,
      data: {
        users: rows.map((u) => {
          const resolvedNid = u.national_id || u.profile_meta?.nationalId || u.profile_meta?.national_id || "";
          const missingIdentityFields = [];
          if (String(u.first_name || "").trim().length < 2) missingIdentityFields.push("firstName");
          if (String(u.last_name || "").trim().length < 2) missingIdentityFields.push("lastName");
          if (!isStrictIranianMobile(u.phone)) missingIdentityFields.push("phone");
          if (!isValidNationalId(resolvedNid, { required: true }).valid) missingIdentityFields.push("nationalId");
          return {
            id: u.id,
            userId: u.id,
            fullName: u.full_name,
            phone: u.phone,
            phoneVerified: Boolean(u.phone_verified ?? u.phoneVerified),
            identityComplete: missingIdentityFields.length === 0,
            missingIdentityFields,
            role: u.role || "USER",
            roleLabel: roleToPersianLabel(u.role || "USER"),
            angelsStatus: u.angels_status || "NONE",
            organizationId: u.organization_id || "",
            managedOrganizationId: u.managed_organization_id || "",
            assignedOrgTitle: u.assigned_org_title || "",
            position: u.position || "PUBLIC",
            isRevoked: Boolean(u.is_revoked),
            createdAt: u.created_at || "",
          };
        }),
      },
    };
  }

  async _findUser(phoneOrUserId) {
    const normalized = normalizePhone(phoneOrUserId);
    if (normalized) {
      const byPhone = await this.db.selectOne("btmo_users", { phone: `eq.${normalized}` });
      if (byPhone) return byPhone;
    }
    return this.db.selectOne("btmo_users", { id: `eq.${phoneOrUserId}` });
  }

  async setUserRole({
    token,
    phoneOrUserId,
    newRole,
    organizationId = "",
    assignedOrgTitle = "",
    managedOrganizationId = "",
    verifyPhone = false,
    permissions = null,
    isRevoked = null,
  }) {
    const auth = await this.requireActiveAdmin(token, { requiredRoles: ["Owner"] });
    if (!auth.ok) return auth;
    if (!USER_ROLES.includes(newRole)) {
      return { ok: false, status: 400, code: "INVALID_USER_ROLE", message: "نقش انتخاب‌شده معتبر نیست (USER, STUDENT, AMBASSADOR, ORG_MANAGER, Admin, Owner)." };
    }
    const target = await this._findUser(phoneOrUserId);
    if (!target) {
      return { ok: false, status: 404, code: "USER_NOT_FOUND", message: "کاربر مورد نظر یافت نشد." };
    }
    if (target.role === "Owner" && (newRole !== "Owner" || isRevoked === true)) {
      return { ok: false, status: 403, code: "OWNER_PROTECTED", message: "امکان حذف، کاهش نقش یا لغو دسترسی مالک وجود ندارد." };
    }
    const currentlyVerified = Boolean(target.phone_verified ?? target.phoneVerified);
    const verifiedAfter = verifyPhone === true || currentlyVerified;
    if (["Owner", "Admin"].includes(newRole) && !verifiedAfter) {
      return {
        ok: false,
        status: 403,
        code: "PHONE_VERIFICATION_REQUIRED",
        message: "تخصیص نقش مالک یا مدیر مستلزم احراز مالکیت شماره موبایل است.",
      };
    }
    const patch = {
      role: newRole,
      updated_at: new Date(this.nowFn()).toISOString(),
    };
    if (verifyPhone === true) {
      patch.phone_verified = true;
    }
    if (["Owner", "Admin"].includes(newRole)) {
      patch.permissions = newRole === "Owner"
        ? ["ALL"]
        : (Array.isArray(permissions) && permissions.length > 0
          ? permissions
          : defaultPermissionsForAdminRole("Admin"));
    } else if (Array.isArray(permissions)) {
      patch.permissions = permissions;
    }
    if (typeof isRevoked === "boolean" && target.role !== "Owner") {
      patch.is_revoked = isRevoked;
      if (isRevoked) {
        const creds = await this.db.selectOne("btmo_user_credentials", { user_id: `eq.${target.id}` });
        if (creds) {
          await this.db.updateWhere("btmo_user_credentials", { user_id: `eq.${target.id}` }, {
            token_version: (creds.token_version || 1) + 1,
          });
        }
      }
    }
    if (organizationId) patch.organization_id = String(organizationId).slice(0, 128);
    if (assignedOrgTitle) patch.assigned_org_title = String(assignedOrgTitle).slice(0, 160);
    if (newRole === "ORG_MANAGER") {
      const mOrg = String(managedOrganizationId || organizationId || target.organization_id || "").trim().slice(0, 128);
      patch.managed_organization_id = mOrg || null;
    } else if (managedOrganizationId !== undefined) {
      patch.managed_organization_id = managedOrganizationId ? String(managedOrganizationId).trim().slice(0, 128) : null;
    }
    await this.db.updateWhere("btmo_users", { id: `eq.${target.id}` }, patch);
    await this._recordAuditLog({
      actorUsername: auth.admin.username,
      actorRole: auth.admin.role,
      action: "USER_ROLE_CHANGE",
      targetType: "USER",
      targetId: target.id,
      summary: `تغییر نقش ${target.full_name} به ${newRole} (${roleToPersianLabel(newRole)})`,
    });
    return {
      ok: true,
      status: 200,
      data: {
        userId: target.id,
        phone: target.phone,
        phoneVerified: verifiedAfter,
        fullName: target.full_name,
        role: newRole,
        roleLabel: roleToPersianLabel(newRole),
        permissions: patch.permissions ?? target.permissions ?? [],
        isRevoked: Boolean(patch.is_revoked ?? target.is_revoked),
        organizationId: patch.organization_id ?? target.organization_id ?? "",
        managedOrganizationId: patch.managed_organization_id ?? target.managed_organization_id ?? "",
        assignedOrgTitle: patch.assigned_org_title ?? target.assigned_org_title ?? "",
      },
    };
  }

  async setUserAngelsStatus({ token, phoneOrUserId, angelsStatus }) {
    const auth = await this.requireActiveAdmin(token, { requiredRoles: ["Owner"] });
    if (!auth.ok) return auth;
    if (!ANGELS_STATUSES.includes(angelsStatus)) {
      return { ok: false, status: 400, code: "INVALID_ANGELS_STATUS", message: "وضعیت انجلز نامعتبر است." };
    }
    const target = await this._findUser(phoneOrUserId);
    if (!target) {
      return { ok: false, status: 404, code: "USER_NOT_FOUND", message: "کاربر مورد نظر یافت نشد." };
    }
    await this.db.updateWhere(
      "btmo_users",
      { id: `eq.${target.id}` },
      { angels_status: angelsStatus, updated_at: new Date(this.nowFn()).toISOString() }
    );
    return { ok: true, status: 200, data: { userId: target.id, phone: target.phone, angelsStatus } };
  }

  async adminUpdateUserProfile({
    token,
    phoneOrUserId,
    firstName,
    lastName,
    phone,
    nationalId,
    position,
    organizationId,
    role,
    angelsStatus,
    isRevoked,
    ageGroup,
    primaryInstrument,
    goalSummary,
    profileMeta,
  }) {
    const auth = await this.requireActiveAdmin(token, { requiredPermission: "USERS" });
    if (!auth.ok) return auth;
    const target = await this._findUser(phoneOrUserId);
    if (!target) {
      return { ok: false, status: 404, code: "USER_NOT_FOUND", message: "کاربر مورد نظر یافت نشد." };
    }
    if (target.role === "Owner" && auth.admin.role !== "Owner") {
      return { ok: false, status: 403, code: "OWNER_PROTECTED", message: "ویرایش حساب مالک فقط توسط مالک مجاز است." };
    }
    if (role !== undefined) {
      const cleanRole = String(role || "").trim();
      if (!USER_ROLES.includes(cleanRole)) {
        return { ok: false, status: 400, code: "INVALID_USER_ROLE", message: "سطح کاربری انتخاب‌شده معتبر نیست." };
      }
      if (target.role === "Owner" && cleanRole !== "Owner") {
        return { ok: false, status: 403, code: "OWNER_PROTECTED", message: "امکان کاهش سطح مالک وجود ندارد." };
      }
      if (["Owner", "Admin", "ORG_MANAGER"].includes(cleanRole) && auth.admin.role !== "Owner") {
        return { ok: false, status: 403, code: "INSUFFICIENT_ROLE", message: "تخصیص نقش‌های مدیریتی فقط توسط مالک انجام می‌شود." };
      }
    }
    if (angelsStatus !== undefined) {
      const cleanAngels = String(angelsStatus || "").trim().toUpperCase();
      if (!ANGELS_STATUSES.includes(cleanAngels)) {
        return { ok: false, status: 400, code: "INVALID_ANGELS_STATUS", message: "وضعیت عضویت انتخاب‌شده معتبر نیست." };
      }
    }
    if (position !== undefined) {
      const cleanPos = String(position || "").trim().toUpperCase();
      if (!USER_POSITIONS.includes(cleanPos)) {
        return { ok: false, status: 400, code: "INVALID_POSITION", message: "دسته‌بندی عضویت انتخاب‌شده معتبر نیست." };
      }
    }
    const existingMeta = (target.profile_meta && typeof target.profile_meta === "object")
      ? target.profile_meta
      : {};
    const mergedMeta = {
      ...existingMeta,
      ...(profileMeta && typeof profileMeta === "object" && !Array.isArray(profileMeta) ? profileMeta : {}),
    };
    const rawNationalId = nationalId !== undefined ? nationalId : (mergedMeta.nationalId ?? mergedMeta.national_id ?? target.national_id ?? "");
    const nidCheck = isValidNationalId(rawNationalId, { required: true });
    if (!nidCheck.valid) {
      return {
        ok: false,
        status: 400,
        code: nidCheck.reason === "REQUIRED" ? "MISSING_NATIONAL_ID" : "INVALID_NATIONAL_ID",
        message: nidCheck.reason === "REQUIRED" ? "وارد کردن کد ملی ۱۰ رقمی الزامی است." : "کد ملی باید ۱۰ رقم معتبر باشد.",
      };
    }
    const nidOwner = await this._findUserByNationalId(nidCheck.normalized, target.id);
    if (nidOwner) {
      return {
        ok: false,
        status: 409,
        code: "DUPLICATE_NATIONAL_ID",
        message: "این کد ملی قبلاً برای حساب دیگری ثبت شده است.",
      };
    }

    const fName = String(firstName ?? target.first_name ?? "").trim().slice(0, 80);
    const lName = String(lastName ?? target.last_name ?? "").trim().slice(0, 80);
    if (fName.length < 2 || lName.length < 2) {
      return { ok: false, status: 400, code: "INVALID_NAME", message: "نام و نام خانوادگی معتبر وارد کنید." };
    }
    const effectivePhoneInput = phone !== undefined ? phone : target.phone;
    const normalizedPhone = isStrictIranianMobile(effectivePhoneInput);
    if (!normalizedPhone) {
      return { ok: false, status: 400, code: "INVALID_PHONE", message: "شماره تماس معتبر وارد کنید." };
    }
    let nextPhone = target.phone;
    if (normalizedPhone !== target.phone) {
      const clash = await this.db.selectOne("btmo_users", { phone: `eq.${normalizedPhone}` });
      if (clash && clash.id !== target.id) {
        return { ok: false, status: 409, code: "DUPLICATE_PHONE", message: "این شماره موبایل قبلاً برای حساب دیگری ثبت شده است." };
      }
      nextPhone = normalizedPhone;
    }

    const cleanMeta = sanitizePublicProfileMeta(mergedMeta);
    const photos = await this._loadUserProfilePhotos(target.id);
    const primaryPhoto = photos.find((p) => p.isPrimary) || photos[0] || null;
    const nextAvatarUrl = primaryPhoto?.imageUrl || cleanMeta.avatarUrl || target.avatar_url || "";
    if (nextAvatarUrl) cleanMeta.avatarUrl = nextAvatarUrl;

    const patch = {
      first_name: fName,
      last_name: lName,
      full_name: `${fName} ${lName}`.trim().slice(0, 160),
      phone: nextPhone,
      national_id: nidCheck.normalized,
      avatar_url: nextAvatarUrl,
      profile_meta: cleanMeta,
      updated_at: new Date(this.nowFn()).toISOString(),
    };
    if (position !== undefined) patch.position = String(position).trim().toUpperCase();
    if (organizationId !== undefined) patch.organization_id = String(organizationId || "").trim().slice(0, 128);
    if (role !== undefined) patch.role = String(role).trim();
    if (angelsStatus !== undefined) patch.angels_status = String(angelsStatus).trim().toUpperCase();
    if (ageGroup !== undefined) patch.age_group = String(ageGroup || "").trim().slice(0, 60);
    if (primaryInstrument !== undefined) patch.primary_instrument = String(primaryInstrument || "").trim().slice(0, 120);
    if (goalSummary !== undefined) patch.goal_summary = String(goalSummary || "").trim().slice(0, 500);
    if (typeof isRevoked === "boolean" && target.role !== "Owner") {
      patch.is_revoked = isRevoked;
      if (isRevoked) {
        const creds = await this.db.selectOne("btmo_user_credentials", { user_id: `eq.${target.id}` });
        if (creds) {
          await this.db.updateWhere("btmo_user_credentials", { user_id: `eq.${target.id}` }, {
            token_version: (creds.token_version || 1) + 1,
          });
        }
      }
    }
    const updatedRows = await this.db.updateWhere("btmo_users", { id: `eq.${target.id}` }, patch);
    const updated = Array.isArray(updatedRows) ? updatedRows[0] : updatedRows;
    await this._recordAuditLog({
      actorUsername: auth.admin.username,
      actorRole: auth.admin.role,
      action: "USER_PROFILE_ADMIN_UPDATE",
      targetType: "USER",
      targetId: target.id,
      summary: `ویرایش مشخصات کاربر ${patch.full_name} (${nextPhone}) توسط ${auth.admin.username}`,
    });
    return {
      ok: true,
      status: 200,
      data: this._formatUserSessionResponse(updated || { ...target, ...patch }, "", "", null, photos),
    };
  }

  async submitUserRequest({
    token, userName, phone, requestType, targetTitle, description,
    organizationId = "", participantRole = "", instrument = "",
  }) {
    const auth = await this.verifyToken(token);
    if (!auth.ok) return auth;
    if (!auth.user) {
      return { ok: false, status: 400, code: "USER_REQUIRED", message: "ثبت درخواست باید از حساب کاربری انجام شود." };
    }
    const id = `req_${crypto.randomBytes(6).toString("hex")}`;
    const orgClean = organizationId && String(organizationId).trim() ? String(organizationId).trim().slice(0, 128) : null;
    const nowIso = new Date(this.nowFn()).toISOString();
    const saved = await this.db.insertOne("user_requests", {
      id,
      user_id: auth.user.id,
      user_name: String(userName || "").trim().slice(0, 120),
      phone: String(phone || "").trim().slice(0, 40),
      request_type: String(requestType || "CONTACT"),
      target_title: String(targetTitle || "").trim().slice(0, 160),
      description: String(description || "").trim().slice(0, 4000),
      organization_id: orgClean,
      participant_role: String(participantRole || "").trim().slice(0, 40),
      instrument: String(instrument || "").trim().slice(0, 120),
      status: "NEW",
      one_time_code: "",
      reviewed_by: "",
      status_history: [
        {
          fromStatus: "",
          toStatus: "NEW",
          adminId: auth.user.id,
          adminRole: auth.user.role || "USER",
          timestamp: nowIso,
          codeGenerated: false,
          note: "ثبت اولیه درخواست",
        },
      ],
    });
    if (requestType === "ANGELS") {
      await this.db.updateWhere(
        "btmo_users",
        { id: `eq.${auth.user.id}` },
        { angels_status: "PENDING", updated_at: nowIso }
      );
    }
    return { ok: true, status: 201, data: saved };
  }

  async submitAmbassadorRequest({
    token, candidateName, recruitName, candidatePhone, recruitPhone,
    organizationId, organizationTitle, positionType = "SPECIALIZED", instrument = "", notes = "",
  }) {
    const auth = await this.verifyToken(token);
    if (!auth.ok) return auth;
    const isAmbassador = auth.audience === "user" && auth.user.role === "AMBASSADOR";
    if (!isAmbassador) {
      return {
        ok: false,
        status: 403,
        code: "AMBASSADOR_REQUIRED",
        message: "فقط سفیران تأییدشده (Ambassador) مجاز به ثبت معرفی‌نامه سفیر هستند.",
      };
    }
    const rName = String(candidateName || recruitName || "").trim();
    const rPhone = String(candidatePhone || recruitPhone || "").trim();
    if (rName.length < 2 || rPhone.length < 5) {
      return { ok: false, status: 400, code: "INVALID_RECRUIT", message: "نام و شماره تماس متقاضی را به‌درستی وارد کنید." };
    }
    const id = `amb_${crypto.randomBytes(6).toString("hex")}`;
    const orgClean = organizationId && String(organizationId).trim() ? String(organizationId).trim().slice(0, 128) : null;
    const saved = await this.db.insertOne("user_requests", {
      id,
      user_id: auth.user.id,
      user_name: rName.slice(0, 120),
      phone: rPhone.slice(0, 40),
      request_type: "AMBASSADOR_REFERRAL",
      target_title: String(organizationTitle || organizationId || "تشکل موسیقی").trim().slice(0, 160),
      description: String(notes || `معرفی از طریق سفیر (${positionType})`).trim().slice(0, 4000),
      organization_id: orgClean,
      participant_role: String(positionType || "SPECIALIZED").slice(0, 40),
      instrument: String(instrument || "").trim().slice(0, 120),
      ambassador_id: auth.user.id,
      ambassador_name: auth.user.full_name,
      status: "NEW",
    });
    return { ok: true, status: 201, data: saved };
  }

  async listAmbassadorRequests({ token }) {
    const auth = await this.verifyToken(token);
    if (!auth.ok) return auth;
    const isAdmin = auth.audience === "admin" && !auth.admin.must_change_password;
    const isAmbassador = auth.audience === "user" && auth.user.role === "AMBASSADOR";
    if (!isAdmin && !isAmbassador) {
      return { ok: false, status: 403, code: "FORBIDDEN", message: "دسترسی غیرمجاز." };
    }
    const filters = isAdmin
      ? { request_type: "eq.AMBASSADOR_REFERRAL" }
      : { request_type: "eq.AMBASSADOR_REFERRAL", ambassador_id: `eq.${auth.user.id}` };
    const requests = await this.db.selectAll("user_requests", filters);
    return { ok: true, status: 200, data: { requests } };
  }

  async listRequests({ token }) {
    const auth = await this.requireActiveAdmin(token, { requiredPermission: "REQUESTS" });
    if (!auth.ok) return auth;
    const requests = await this.db.selectAll("user_requests", { order: "created_at.desc" });
    return { ok: true, status: 200, data: { requests } };
  }

  async updateUserRequestStatus({ token, requestId, status, reviewNotes = "", assignedTo = "" }) {
    const auth = await this.requireActiveAdmin(token, { requiredPermission: "REQUESTS" });
    if (!auth.ok) return auth;
    const normalizedStatus = String(status || "").trim().toUpperCase();
    if (!REQUEST_STATUSES.includes(normalizedStatus)) {
      return { ok: false, status: 400, code: "INVALID_STATUS", message: "وضعیت درخواست معتبر نیست." };
    }
    const existing = await this.db.selectOne("user_requests", { id: `eq.${String(requestId || "").trim()}` });
    if (!existing) {
      return { ok: false, status: 404, code: "NOT_FOUND", message: "درخواست مورد نظر یافت نشد." };
    }
    const prevStatus = existing.status || "NEW";
    const nowIso = new Date(this.nowFn()).toISOString();
    const cleanNotes = String(reviewNotes || "").trim().slice(0, 1500);
    const cleanAssigned = String(assignedTo || "").trim().slice(0, 120);
    const codeGenerated = normalizedStatus === "APPROVED";
    const history = Array.isArray(existing.status_history) ? [...existing.status_history] : [];
    history.push({
      fromStatus: prevStatus,
      toStatus: normalizedStatus,
      adminId: auth.admin.username,
      adminRole: auth.admin.role,
      timestamp: nowIso,
      codeGenerated,
      note: cleanNotes,
    });
    const patch = {
      status: normalizedStatus,
      reviewed_by: auth.admin.username,
      reviewed_at: nowIso,
      status_history: history,
      updated_at: nowIso,
    };
    if (cleanNotes) patch.review_notes = cleanNotes;
    if (cleanAssigned) patch.assigned_to = cleanAssigned;
    if (codeGenerated) {
      patch.one_time_code = generateSixDigitCode();
      patch.code_generated_at = nowIso;
      patch.code_used_at = null;
    } else if (["REJECTED", "SUSPENDED", "NEW"].includes(normalizedStatus)) {
      patch.one_time_code = "";
      patch.code_generated_at = null;
      patch.code_used_at = null;
    }
    const updatedRows = await this.db.updateWhere("user_requests", { id: `eq.${existing.id}` }, patch);
    const updated = updatedRows[0] || { ...existing, ...patch };
    await this._recordAuditLog({
      actorUsername: auth.admin.username,
      actorRole: auth.admin.role,
      action: "REQUEST_STATUS_CHANGE",
      targetType: "user_requests",
      targetId: existing.id,
      summary: `تغییر وضعیت درخواست ${existing.phone || existing.id} از ${prevStatus} به ${normalizedStatus}${codeGenerated ? " (کد یک‌بارمصرف ۶ رقمی صادر شد)" : ""}`,
    });
    return { ok: true, status: 200, data: updated };
  }

  async acceptChatRules({ token }) {
    const auth = await this.verifyToken(token);
    if (!auth.ok) return auth;
    if (auth.audience === "user") {
      await this.db.updateWhere(
        "btmo_users",
        { id: `eq.${auth.user.id}` },
        { chat_rules_accepted: true, updated_at: new Date(this.nowFn()).toISOString() }
      );
      await this.db.upsertOne("user_rule_consents", {
        user_id: auth.user.id,
        rules_version: 1,
        accepted: true,
        accepted_at: new Date(this.nowFn()).toISOString(),
      }, "user_id");
    }
    return { ok: true, status: 200, data: { chatRulesAccepted: true } };
  }

  async createChatRoom({ token, title, roomType = "GROUP", scopeKey = "", memberIds = [], description = "" }) {
    const auth = await this.verifyToken(token);
    if (!auth.ok) return auth;
    const cleanTitle = String(title || "").trim();
    if (!cleanTitle) {
      return { ok: false, status: 400, code: "TITLE_REQUIRED", message: "عنوان اتاق گفتگو الزامی است." };
    }
    const validType = ["MANAGEMENT", "TEAM_FORUM", "HALL", "HOUSE", "CLUB", "GROUP", "DIRECT"].includes(roomType) ? roomType : "GROUP";
    if ((validType === "MANAGEMENT" || validType === "TEAM_FORUM" || validType === "HALL" || validType === "HOUSE" || validType === "CLUB") && auth.audience !== "admin") {
      return { ok: false, status: 403, code: "ADMIN_REQUIRED", message: "ساخت اتاق رسمی مدیریت، تالار هم‌اندیشی، تالار، خانه یا کلوب فقط توسط مدیر مجاز است." };
    }
    const actorId = auth.audience === "user" ? auth.user.id : `admin:${auth.admin.username}`;
    const members = Array.from(new Set([actorId, ...(Array.isArray(memberIds) ? memberIds.map(String) : [])].filter(Boolean)));
    const saved = await this.db.insertOne("chat_rooms", {
      id: `room_${crypto.randomBytes(6).toString("hex")}`,
      title: cleanTitle.slice(0, 160),
      room_type: validType,
      scope_key: String(scopeKey || "").trim().slice(0, 128),
      description: String(description || "").trim().slice(0, 500),
      allow_media: true,
      member_ids: members,
      created_by: actorId,
      active: true,
    });
    return { ok: true, status: 201, data: saved };
  }

  async manageChatRoomMembers({ token, roomId, addUserId = "", removeUserId = "" }) {
    const auth = await this.verifyToken(token);
    if (!auth.ok) return auth;
    const room = await this.db.selectOne("chat_rooms", { id: `eq.${String(roomId || "").trim()}` });
    if (!room) {
      return { ok: false, status: 404, code: "ROOM_NOT_FOUND", message: "اتاق گفتگو یافت نشد." };
    }
    const actorId = auth.audience === "user" ? auth.user.id : `admin:${auth.admin.username}`;
    if (auth.audience !== "admin" && room.created_by !== actorId) {
      return { ok: false, status: 403, code: "FORBIDDEN", message: "فقط سازنده اتاق یا مدیر می‌تواند اعضا را تغییر دهد." };
    }
    const current = Array.isArray(room.member_ids) ? [...room.member_ids] : [];
    const addClean = String(addUserId || "").trim();
    const removeClean = String(removeUserId || "").trim();
    let next = current;
    if (addClean && !next.includes(addClean)) next.push(addClean);
    if (removeClean && removeClean !== room.created_by) next = next.filter((m) => m !== removeClean);
    const updated = await this.db.updateWhere("chat_rooms", { id: `eq.${room.id}` }, {
      member_ids: next,
      updated_at: new Date(this.nowFn()).toISOString(),
    });
    return { ok: true, status: 200, data: updated };
  }

  async postChatMessage({
    token,
    roomId,
    text = "",
    messageType = null,
    mediaType = null,
    attachmentUrl = null,
    mediaUrl = null,
    sharedWorkTitle = "",
    replyToId = "",
    replyPreview = "",
    attachmentName = "",
    attachmentSizeBytes = 0,
    attachmentMime = "",
  }) {
    const auth = await this.verifyToken(token);
    if (!auth.ok) return auth;
    const actorId = auth.audience === "user" ? auth.user.id : `admin:${auth.admin.username}`;
    const isMgmtActor = auth.audience === "admin" || ["Owner", "Admin"].includes(auth.user?.role);
    if (auth.audience === "user" && !auth.user.chat_rules_accepted && !isMgmtActor) {
      return { ok: false, status: 403, code: "RULES_NOT_ACCEPTED", message: "ابتدا باید قوانین ۷گانه تالار گفتگو را بپذیرید." };
    }
    const cleanRoomId = String(roomId || "").trim().slice(0, 128);
    const room = cleanRoomId ? await this.db.selectOne("chat_rooms", { id: `eq.${cleanRoomId}` }) : null;
    if ((cleanRoomId === "room_mok_management" || room?.room_type === "MANAGEMENT") && !isMgmtActor) {
      return {
        ok: false,
        status: 403,
        code: "MANAGEMENT_ONLY",
        message: "چت اختصاصی تیم مدیریت موک منحصراً ویژه مالک، ادمین‌ها و مدیران مجاز است.",
      };
    }
    if ((cleanRoomId === "room_mok_team_forum" || room?.room_type === "TEAM_FORUM") && !(await this._canAccessTeamForum(auth))) {
      return {
        ok: false,
        status: 403,
        code: "TEAM_FORUM_ONLY",
        message: "تالار هم‌اندیشی و مدیریت MOK منحصراً ویژه مالک، مدیران مجاز، سفیران تأییدشده و اعضای منتخب تیم اجرایی است.",
      };
    }
    const modRow = await this.db.selectOne("btmo_system_state", { key: "eq.mok_chat_moderation" });
    const modState = modRow?.value || {};
    const disabledRooms = Array.isArray(modState.disabledRoomIds) ? modState.disabledRoomIds : [];
    if (!isMgmtActor && (disabledRooms.includes(cleanRoomId) || (room && room.active === false))) {
      return { ok: false, status: 403, code: "ROOM_DISABLED", message: "این اتاق گفتگو در حال حاضر توسط مدیریت غیرفعال شده است." };
    }
    const bans = Array.isArray(modState.bans) ? modState.bans : [];
    const activeBan = !isMgmtActor
      ? bans.find((b) => b.roomId === cleanRoomId && b.userId === actorId && (b.banned || b.muted))
      : null;
    if (activeBan) {
      return {
        ok: false,
        status: 403,
        code: activeBan.banned ? "USER_BANNED" : "USER_MUTED",
        message: activeBan.banned
          ? "دسترسی شما به این اتاق گفتگو توسط مدیریت مسدود شده است."
          : "امکان ارسال پیام شما در این اتاق توسط مدیریت محدود شده است.",
      };
    }
    if (room && (room.room_type === "GROUP" || room.room_type === "DIRECT")) {
      const isMember = room.created_by === actorId || (Array.isArray(room.member_ids) && room.member_ids.includes(actorId));
      if (!isMember) {
        return { ok: false, status: 403, code: "ROOM_ACCESS_DENIED", message: "شما عضو این گفتگوی خصوصی نیستید." };
      }
    }
    if (room && (room.room_type === "HOUSE" || room.room_type === "CLUB") && auth.audience !== "admin") {
      const nowMs = this.nowFn();
      const stateRow = await this.db.selectOne("btmo_system_state", { key: "eq.mok_space_memberships" });
      const memberships = Array.isArray(stateRow?.value?.items) ? stateRow.value.items : [];
      const norm = (val) => String(val || "").trim().replace(/^(room_|venue_)+/, "");
      const candidates = new Set(
        [room.scope_key, norm(room.scope_key), `venue_${norm(room.scope_key)}`, norm(room.id), `venue_${norm(room.id)}`].filter(Boolean)
      );
      const hasActive = memberships.some((m) => {
        if (String(m?.targetType || "").toUpperCase() !== room.room_type) return false;
        const mTarget = String(m?.targetId || "").trim();
        if (!candidates.has(mTarget) && !candidates.has(norm(mTarget))) return false;
        const userMatch = m.userId === auth.user.id || (auth.user.phone && m.phone === auth.user.phone);
        if (!userMatch) return false;
        if (String(m?.status || "").toUpperCase() !== "ACTIVE") return false;
        const exp = Number(m?.expiresAtEpochMs || 0);
        return exp <= 0 || exp >= nowMs;
      });
      if (!hasActive) {
        return {
          ok: false,
          status: 403,
          code: "SUBSCRIPTION_REQUIRED",
          message: room.room_type === "HOUSE"
            ? "ورود به گفتگوی خانه ساز نیازمند اشتراک ماهانه فعال و تأییدشده است."
            : "ورود به گفتگوی کلوب نیازمند اشتراک ماهانه فعال و تأییدشده است.",
        };
      }
    }
    const sizeNum = Number(attachmentSizeBytes || 0);
    if (sizeNum > 52428800) {
      return { ok: false, status: 400, code: "FILE_TOO_LARGE", message: "حجم فایل پیوست نباید بیش از ۵۰ مگابایت باشد." };
    }
    const cleanText = String(text || "").trim();
    const resolvedUrl = String(attachmentUrl || mediaUrl || "").trim();
    const resolvedType = String(messageType || mediaType || "TEXT").slice(0, 20);
    if (!cleanText && !resolvedUrl) {
      return { ok: false, status: 400, code: "EMPTY_MESSAGE", message: "متن یا پیوست پیام نمی‌تواند خالی باشد." };
    }
    const senderId = auth.audience === "user" ? auth.user.id : `admin:${auth.admin.username}`;
    const saved = await this.db.insertOne("chat_messages", {
      id: `msg_${crypto.randomBytes(6).toString("hex")}`,
      room_id: cleanRoomId,
      sender_id: senderId,
      sender_name: auth.audience === "user" ? auth.user.full_name : auth.admin.username,
      sender_role: auth.audience === "user" ? auth.user.role : auth.admin.role,
      message_type: resolvedType,
      text: cleanText.slice(0, 2000),
      attachment_url: resolvedUrl.slice(0, 1000),
      shared_work_title: String(sharedWorkTitle || "").slice(0, 160),
      reply_to_id: String(replyToId || "").slice(0, 128),
      reply_preview: String(replyPreview || "").slice(0, 240),
      attachment_name: String(attachmentName || "").slice(0, 180),
      attachment_size_bytes: Math.max(0, sizeNum),
      attachment_mime: String(attachmentMime || "").slice(0, 120),
      read_by: [senderId],
    });
    return { ok: true, status: 201, data: saved };
  }

  async markChatMessagesRead({ token, roomId }) {
    const auth = await this.verifyToken(token);
    if (!auth.ok) return auth;
    const cleanRoomId = String(roomId || "").trim();
    if (!cleanRoomId) {
      return { ok: false, status: 400, code: "ROOM_REQUIRED", message: "شناسه اتاق مشخص نیست." };
    }
    const actorId = auth.audience === "user" ? auth.user.id : `admin:${auth.admin.username}`;
    const msgs = await this.db.selectAll("chat_messages", { room_id: `eq.${cleanRoomId}` }, "id,read_by");
    let updatedCount = 0;
    for (const m of msgs) {
      const readBy = Array.isArray(m.read_by) ? m.read_by : [];
      if (!readBy.includes(actorId)) {
        await this.db.updateWhere("chat_messages", { id: `eq.${m.id}` }, { read_by: [...readBy, actorId] });
        updatedCount += 1;
      }
    }
    return { ok: true, status: 200, data: { updatedCount } };
  }

  async reportChatViolation({ token, roomId, messageId = "", reportedUserId = "", reportedUserName = "", reason }) {
    const auth = await this.verifyToken(token);
    if (!auth.ok) return auth;
    if (!auth.user) {
      return { ok: false, status: 400, code: "USER_REQUIRED", message: "گزارش تخلف توسط کاربر ثبت می‌شود." };
    }
    const cleanReason = String(reason || "").trim();
    if (cleanReason.length < 3) {
      return { ok: false, status: 400, code: "REASON_REQUIRED", message: "علت گزارش تخلف را وارد کنید." };
    }
    const saved = await this.db.insertOne("chat_reports", {
      id: `rep_${crypto.randomBytes(6).toString("hex")}`,
      reporter_id: auth.user.id,
      reporter_name: auth.user.full_name,
      room_id: String(roomId || "").slice(0, 128),
      message_id: String(messageId || "").slice(0, 128),
      reported_user_id: String(reportedUserId || "").slice(0, 128),
      reported_user_name: String(reportedUserName || reportedUserId || "عضو").slice(0, 120),
      reason: cleanReason.slice(0, 1000),
      status: "NEW",
    });
    return { ok: true, status: 201, data: saved };
  }

  async _hasVerifiedSpecializedAccess(userId, user) {
    if (!user) return false;
    if (user.role === "AMBASSADOR" || user.angels_status === "APPROVED") return true;
    const rows = await this.db.selectAll(
      "user_organization_memberships",
      { user_id: `eq.${userId}` },
      "track_key,status"
    );
    return rows.some(
      (r) => r.status === "APPROVED" && ["SPECIALIZED", "ATLAS", "ANGELS"].includes(String(r.track_key || "").toUpperCase())
    );
  }

  async submitGroupProduction({
    token, title, membersSummary, organizationId, organizationTitle,
    activityType, genre, neededInstruments = "", projectDetails, rehearsalVenue = "",
  }) {
    const auth = await this.verifyToken(token);
    if (!auth.ok) return auth;
    if (!auth.user) {
      return { ok: false, status: 400, code: "USER_REQUIRED", message: "ثبت تولید اثر گروهی با حساب کاربری انجام می‌شود." };
    }
    const isSpecialized = await this._hasVerifiedSpecializedAccess(auth.user.id, auth.user);
    if (!isSpecialized) {
      return {
        ok: false,
        status: 403,
        code: "SPECIALIZED_APPROVAL_REQUIRED",
        message: "ثبت اثر گروهی نیازمند تأیید عضویت تخصصی یا انجلز توسط مدیریت است.",
      };
    }
    const saved = await this.db.insertOne("group_productions", {
      id: `prod_${crypto.randomBytes(6).toString("hex")}`,
      user_id: auth.user.id,
      title: String(title || "").trim().slice(0, 160),
      members_summary: String(membersSummary || "").trim().slice(0, 1000),
      organization_id: String(organizationId || "").trim().slice(0, 128),
      organization_title: String(organizationTitle || "").trim().slice(0, 160),
      activity_type: String(activityType || "").trim().slice(0, 120),
      genre: String(genre || "").trim().slice(0, 120),
      needed_instruments: String(neededInstruments || "").trim().slice(0, 500),
      project_details: String(projectDetails || "").trim().slice(0, 3000),
      rehearsal_venue: String(rehearsalVenue || "").trim().slice(0, 300),
      status: "PENDING",
      admin_note: "",
    });
    return { ok: true, status: 201, data: saved };
  }

  async upsertCmsItem({ token, collection, item }) {
    const meta = COLLECTION_TABLE_MAP[collection];
    if (!meta) {
      return { ok: false, status: 400, code: "INVALID_COLLECTION", message: "مجموعه نامعتبر است." };
    }
    const auth = await this.requireActiveAdmin(token, { requiredPermission: meta.perm });
    if (!auth.ok) return auth;

    if (collection === "event_categories" && auth.admin.role !== "Owner") {
      return { ok: false, status: 403, code: "OWNER_REQUIRED", message: "فقط مالک سامانه مجاز به مدیریت دسته‌بندی رویدادها است." };
    }

    if (collection === "events" || collection === "event_countdown_timers") {
      const webFields = [item?.ticketUrl, item?.ticket_url, item?.registrationLink, item?.registration_link, item?.registrationUrl, item?.registration_url, item?.websiteUrl, item?.website_url, item?.mapUrl, item?.map_url, item?.videoLink, item?.video_link];
      if (webFields.some((u) => !isSafeHttpUrl(u))) {
        return { ok: false, status: 400, code: "INVALID_URL", message: "لینک‌های ثبت‌نام، بلیت، نقشه یا وب‌سایت باید با http/https معتبر باشند." };
      }
      const posterFields = [item?.imageUrl, item?.image_url, item?.posterUrl, item?.poster_url];
      if (posterFields.some((p) => !isSafePosterImageUrl(p))) {
        return { ok: false, status: 400, code: "INVALID_POSTER", message: "فرمت یا نشانی پوستر مجاز نیست." };
      }
    }

    const managedOrg = String(auth.admin.managed_organization_id || "").trim();
    if (auth.admin.role === "Org Manager" && managedOrg) {
      const targetOrg = String(item?.organizationId ?? item?.organization_id ?? item?.ownerId ?? item?.owner_id ?? "").trim();
      if (targetOrg && targetOrg !== managedOrg) {
        return {
          ok: false,
          status: 403,
          code: "ORG_SCOPE_FORBIDDEN",
          message: "مدیر تشکل فقط مجاز به ویرایش داده‌های تشکل متبوع خود است.",
        };
      }
    }

    const existing = item?.id ? await this.db.selectOne(meta.table, { id: `eq.${item.id}` }) : null;
    if (collection === "events" && auth.admin.role !== "Owner") {
      const perms = Array.isArray(auth.admin.permissions) ? auth.admin.permissions : [];
      const needed = [];
      if (!existing) needed.push("EVENTS_CREATE");
      else {
        const nextStatus = String(item?.status || existing.status || "").toUpperCase();
        const prevStatus = String(existing.status || "").toUpperCase();
        if (nextStatus === "ARCHIVED") needed.push("EVENTS_DELETE");
        else if (nextStatus !== prevStatus) needed.push("EVENTS_PUBLISH");
        else needed.push("EVENTS_EDIT");
      }
      const missing = needed.find((p) => !hasEffectivePermission(perms, p));
      if (missing) {
        return { ok: false, status: 403, code: "INSUFFICIENT_PERMISSION", message: "مجوز کافی برای تغییر یا انتشار رویداد ندارید." };
      }
    }

    const normalizedItem = (auth.admin.role === "Org Manager" && managedOrg && !(item?.organizationId || item?.organization_id))
      ? { ...(item || {}), organizationId: managedOrg }
      : (item || {});
    normalizedItem.updatedBy = auth.admin.username;
    if (!existing) normalizedItem.createdBy = auth.admin.username;
    const row = camelToSnakeCms(collection, normalizedItem);
    const saved = await this.db.upsertOne(meta.table, row, "id");
    await this._recordAuditLog({
      actorUsername: auth.admin.username,
      actorRole: auth.admin.role,
      action: collection === "events" ? (existing ? "UPDATE_EVENT" : "CREATE_EVENT") : collection === "event_countdown_timers" ? "UPDATE_TIMER" : "CMS_UPSERT",
      targetType: collection,
      targetId: row.id,
      summary: `ثبت/ویرایش در ${collection}: ${row.title || row.name || row.id}`,
    });
    return { ok: true, status: 200, data: saved };
  }

  async deleteCmsItem({ token, collection, id }) {
    const meta = COLLECTION_TABLE_MAP[collection];
    if (!meta) {
      return { ok: false, status: 400, code: "INVALID_COLLECTION", message: "مجموعه نامعتبر است." };
    }
    const perm = collection === "events" ? "EVENTS_DELETE" : meta.perm;
    const auth = await this.requireActiveAdmin(token, { requiredPermission: perm });
    if (!auth.ok) return auth;
    if (collection === "event_categories" && auth.admin.role !== "Owner") {
      return { ok: false, status: 403, code: "OWNER_REQUIRED", message: "فقط مالک سامانه مجاز به حذف دسته‌بندی رویدادها است." };
    }
    const managedOrg = String(auth.admin.managed_organization_id || "").trim();
    if (auth.admin.role === "Org Manager" && managedOrg) {
      const existing = await this.db.selectOne(meta.table, { id: `eq.${id}` });
      const targetOrg = String(existing?.organization_id || existing?.owner_id || "").trim();
      if (targetOrg && targetOrg !== managedOrg) {
        return {
          ok: false,
          status: 403,
          code: "ORG_SCOPE_FORBIDDEN",
          message: "حذف خارج از محدوده تشکل مجاز نیست.",
        };
      }
    }
    await this.db.deleteWhere(meta.table, { id: `eq.${id}` });
    await this._recordAuditLog({
      actorUsername: auth.admin.username,
      actorRole: auth.admin.role,
      action: collection === "events" ? "DELETE_EVENT" : "CMS_DELETE",
      targetType: collection,
      targetId: id,
      summary: `حذف از ${collection}: ${id}`,
    });
    return { ok: true, status: 200, data: { deleted: true, id } };
  }

  async submitChairRegistration({ token, chairId = "", userName = "", phone = "", submissionKind = "ATTENDEE", proposedTopic = "", notes = "" }) {
    const auth = await this.verifyToken(token);
    if (!auth.ok) return auth;
    if (!auth.user) {
      return { ok: false, status: 400, code: "USER_REQUIRED", message: "ثبت درخواست کرسی از حساب کاربری انجام می‌شود." };
    }
    const validKind = ["ATTENDEE", "SPEAKER", "TOPIC_PROPOSAL"].includes(submissionKind) ? submissionKind : "ATTENDEE";
    const cleanName = String(userName || auth.user.full_name || "").trim();
    const cleanPhone = String(phone || auth.user.phone || "").trim();
    if (cleanName.length < 2 || cleanPhone.length < 5) {
      return { ok: false, status: 400, code: "INVALID_CONTACT", message: "نام و شماره تماس معتبر وارد کنید." };
    }
    if (validKind === "TOPIC_PROPOSAL" && String(proposedTopic || "").trim().length < 3) {
      return { ok: false, status: 400, code: "TOPIC_REQUIRED", message: "موضوع پیشنهادی را بنویسید." };
    }
    const saved = await this.db.insertOne("chair_registrations", {
      id: `chreg_${crypto.randomBytes(6).toString("hex")}`,
      chair_id: chairId && String(chairId).trim() ? String(chairId).trim().slice(0, 128) : null,
      user_id: auth.user.id,
      user_name: cleanName.slice(0, 120),
      phone: cleanPhone.slice(0, 40),
      submission_kind: validKind,
      proposed_topic: String(proposedTopic || "").trim().slice(0, 400),
      notes: String(notes || "").trim().slice(0, 2000),
      status: "PENDING",
      admin_note: "",
    });
    return { ok: true, status: 201, data: saved };
  }

  async listChairRegistrations({ token }) {
    const auth = await this.verifyToken(token);
    if (!auth.ok) return auth;
    if (auth.audience === "admin") {
      const check = await this.requireActiveAdmin(token, { requiredPermission: "CHAIRS" });
      if (!check.ok) {
        const reqCheck = await this.requireActiveAdmin(token, { requiredPermission: "REQUESTS" });
        if (!reqCheck.ok) return check;
      }
      const rows = await this.db.selectAll("chair_registrations", { order: "created_at.desc" });
      return { ok: true, status: 200, data: { registrations: rows } };
    }
    const rows = await this.db.selectAll("chair_registrations", { user_id: `eq.${auth.user.id}`, order: "created_at.desc" });
    return { ok: true, status: 200, data: { registrations: rows } };
  }

  async updateChairRegistrationStatus({ token, registrationId, status, adminNote = "" }) {
    const auth = await this.requireActiveAdmin(token, { requiredPermission: "CHAIRS" });
    if (!auth.ok) return auth;
    if (!["PENDING", "APPROVED", "REJECTED"].includes(status)) {
      return { ok: false, status: 400, code: "INVALID_STATUS", message: "وضعیت معتبر نیست." };
    }
    const updated = await this.db.updateWhere(
      "chair_registrations",
      { id: `eq.${registrationId}` },
      {
        status,
        admin_note: String(adminNote || "").trim().slice(0, 1000),
        updated_at: new Date(this.nowFn()).toISOString(),
      }
    );
    if (!updated) {
      return { ok: false, status: 404, code: "NOT_FOUND", message: "ثبت‌نام یا پیشنهاد کرسی یافت نشد." };
    }
    await this._recordAuditLog({
      actorUsername: auth.admin.username,
      actorRole: auth.admin.role,
      action: "CHAIR_REGISTRATION_REVIEW",
      targetType: "chair_registrations",
      targetId: registrationId,
      summary: `تغییر وضعیت درخواست کرسی ${registrationId} به ${status}`,
    });
    return { ok: true, status: 200, data: updated };
  }

  _normalizeOrganizationId(orgId) {
    const clean = String(orgId || "").trim().slice(0, 128);
    if (clean === "org_independent" || clean === "org_external_musicians") return "org_musicians";
    return clean;
  }

  _normalizeOrganizationSectorKey(sectorKey, orgId = "") {
    const upper = String(sectorKey || "").trim().toUpperCase();
    if (upper === "STUDENT_SCHOOL" || upper === "UNIVERSITY" || upper === "CIVIC" || upper === "MUSICIANS") {
      return upper;
    }
    if (upper === "INDEPENDENT") return "MUSICIANS";
    const id = String(orgId || "").trim();
    if (id === "org_student") return "STUDENT_SCHOOL";
    if (id === "org_university") return "UNIVERSITY";
    if (id === "org_citizens") return "CIVIC";
    return "MUSICIANS";
  }

  _normalizeOrganizationRecord(org) {
    if (!org || typeof org !== "object") return org;
    const id = this._normalizeOrganizationId(org.id);
    const sectorKey = this._normalizeOrganizationSectorKey(org.sector_key || org.sectorKey, id);
    const rawName = String(org.name || "").trim();
    const consolidatedName = id === "org_musicians" && (!rawName || rawName === "تشکل نوازندگان")
      ? "تشکل نوازندگان و موزیسین‌های خارج از مجموعه"
      : rawName;
    return {
      ...org,
      id,
      name: consolidatedName,
      sector_key: sectorKey,
      sectorKey,
    };
  }

  _deduplicateMemberships(list) {
    const statusPriority = { APPROVED: 3, PENDING: 2, REJECTED: 1 };
    const merged = new Map();
    for (const raw of list || []) {
      const normalizedOrgId = this._normalizeOrganizationId(raw.organization_id || raw.organizationId);
      const userId = String(raw.user_id || raw.userId || "").trim();
      const trackKey = String(raw.track_key || raw.trackKey || "PUBLIC").trim().toUpperCase();
      const subUnit = String(raw.sub_unit || raw.subUnit || "").trim();
      const dedupeKey = `${userId}|${normalizedOrgId}|${trackKey}|${subUnit}`;
      const candidate = { ...raw, organization_id: normalizedOrgId };
      const prev = merged.get(dedupeKey);
      if (!prev) {
        merged.set(dedupeKey, candidate);
      } else {
        const prevPrio = statusPriority[String(prev.status || "").toUpperCase()] || 0;
        const candPrio = statusPriority[String(candidate.status || "").toUpperCase()] || 0;
        if (candPrio > prevPrio) merged.set(dedupeKey, candidate);
      }
    }
    return Array.from(merged.values());
  }

  async listUserMemberships({ token }) {
    const auth = await this.verifyToken(token);
    if (!auth.ok) return auth;
    const filters = auth.audience === "admin"
      ? { order: "created_at.desc" }
      : { user_id: `eq.${auth.user.id}`, order: "created_at.desc" };
    const rows = await this.db.selectAll("user_organization_memberships", filters);
    let userMap = new Map();
    if (auth.audience === "admin" && rows.length > 0) {
      const users = await this.db.selectAll("btmo_users", {}, "id,full_name,phone");
      userMap = new Map((users || []).map((u) => [u.id, u]));
    } else if (auth.audience === "user" && auth.user) {
      userMap.set(auth.user.id, auth.user);
    }
    const enriched = this._deduplicateMemberships(rows).map((row) => {
      const u = userMap.get(row.user_id);
      return {
        ...row,
        user_name: row.user_name || u?.full_name || "",
        user_phone: row.user_phone || u?.phone || "",
      };
    });
    return { ok: true, status: 200, data: { memberships: enriched } };
  }

  async requestOrgMembership({ token, organizationId, trackKey = "PUBLIC", subUnit = "" }) {
    const auth = await this.verifyToken(token);
    if (!auth.ok) return auth;
    if (!auth.user) {
      return { ok: false, status: 400, code: "USER_REQUIRED", message: "ثبت عضویت تشکل از حساب کاربری انجام می‌شود." };
    }
    const cleanOrg = this._normalizeOrganizationId(organizationId);
    if (!cleanOrg) {
      return { ok: false, status: 400, code: "ORG_REQUIRED", message: "تشکل مورد نظر را انتخاب کنید." };
    }
    const validTrack = ["PUBLIC", "SPECIALIZED", "ATLAS", "ANGELS"].includes(trackKey) ? trackKey : "PUBLIC";
    const cleanSubUnit = String(subUnit || "").trim().slice(0, 160);
    const id = `mem_${crypto.randomBytes(6).toString("hex")}`;
    const nowIso = new Date(this.nowFn()).toISOString();
    const saved = await this.db.upsertOne(
      "user_organization_memberships",
      {
        id,
        user_id: auth.user.id,
        organization_id: cleanOrg,
        track_key: validTrack,
        sub_unit: cleanSubUnit,
        status: "PENDING",
        one_time_code: "",
        reviewed_by: "",
        review_notes: "",
        status_history: [
          {
            fromStatus: "",
            toStatus: "PENDING",
            adminId: auth.user.id,
            adminRole: auth.user.role || "USER",
            timestamp: nowIso,
            codeGenerated: false,
            note: "ثبت درخواست عضویت",
          },
        ],
        updated_at: nowIso,
      },
      "user_id,organization_id,track_key,sub_unit"
    );
    return {
      ok: true,
      status: 201,
      data: {
        ...saved,
        user_name: auth.user.full_name || "",
        user_phone: auth.user.phone || "",
      },
    };
  }

  async updateOrgMembershipStatus({ token, membershipId, status, reviewNotes = "" }) {
    const auth = await this.requireActiveAdmin(token, { requiredPermission: "REQUESTS" });
    if (!auth.ok) return auth;
    const normalizedStatus = String(status || "").trim().toUpperCase();
    if (!MEMBERSHIP_STATUSES.includes(normalizedStatus)) {
      return { ok: false, status: 400, code: "INVALID_STATUS", message: "وضعیت عضویت معتبر نیست." };
    }
    const existing = await this.db.selectOne("user_organization_memberships", { id: `eq.${String(membershipId || "").trim()}` });
    if (!existing) {
      return { ok: false, status: 404, code: "NOT_FOUND", message: "درخواست عضویت یافت نشد." };
    }
    const prevStatus = existing.status || "PENDING";
    const nowIso = new Date(this.nowFn()).toISOString();
    const cleanNotes = String(reviewNotes || "").trim().slice(0, 1500);
    const codeGenerated = normalizedStatus === "APPROVED";
    const history = Array.isArray(existing.status_history) ? [...existing.status_history] : [];
    history.push({
      fromStatus: prevStatus,
      toStatus: normalizedStatus,
      adminId: auth.admin.username,
      adminRole: auth.admin.role,
      timestamp: nowIso,
      codeGenerated,
      note: cleanNotes,
    });
    const patch = {
      status: normalizedStatus,
      reviewed_by: auth.admin.username,
      reviewed_at: nowIso,
      status_history: history,
      updated_at: nowIso,
    };
    if (cleanNotes) patch.review_notes = cleanNotes;
    if (codeGenerated) {
      patch.one_time_code = generateSixDigitCode();
      patch.code_generated_at = nowIso;
      patch.code_used_at = null;
    } else {
      patch.one_time_code = "";
      patch.code_generated_at = null;
      patch.code_used_at = null;
    }
    const updatedRows = await this.db.updateWhere(
      "user_organization_memberships",
      { id: `eq.${existing.id}` },
      patch
    );
    const updated = updatedRows[0];
    if (!updated) {
      return { ok: false, status: 404, code: "NOT_FOUND", message: "درخواست عضویت یافت نشد." };
    }
    const ownerUser = await this.db.selectOne("btmo_users", { id: `eq.${updated.user_id}` });
    await this._recordAuditLog({
      actorUsername: auth.admin.username,
      actorRole: auth.admin.role,
      action: "MEMBERSHIP_STATUS_CHANGE",
      targetType: "user_organization_memberships",
      targetId: membershipId,
      summary: `تغییر وضعیت عضویت ${ownerUser?.phone || updated.user_id} از ${prevStatus} به ${normalizedStatus}${codeGenerated ? " (کد یک‌بارمصرف ۶ رقمی صادر شد)" : ""}`,
    });
    return {
      ok: true,
      status: 200,
      data: {
        ...updated,
        user_name: ownerUser?.full_name || "",
        user_phone: ownerUser?.phone || "",
      },
    };
  }

  async verifyMembershipOneTimeCode({ token, code, membershipId = "", requestId = "" }) {
    const auth = await this.verifyToken(token);
    if (!auth.ok) return auth;
    const cleanCode = String(code || "").trim();
    if (!/^\d{6}$/.test(cleanCode)) {
      return { ok: false, status: 400, code: "INVALID_CODE_FORMAT", message: "کد یک‌بارمصرف باید ۶ رقم باشد." };
    }
    const nowIso = new Date(this.nowFn()).toISOString();
    const isAdmin = auth.audience === "admin";
    if (membershipId) {
      const target = await this.db.selectOne("user_organization_memberships", { id: `eq.${String(membershipId).trim()}` });
      if (!target) return { ok: false, status: 404, code: "NOT_FOUND", message: "درخواست عضویت یافت نشد." };
      if (!isAdmin && target.user_id !== auth.user.id) {
        return { ok: false, status: 403, code: "FORBIDDEN", message: "دسترسی غیرمجاز." };
      }
      if (target.status !== "APPROVED" || !target.one_time_code || target.one_time_code !== cleanCode) {
        return { ok: false, status: 400, code: "INVALID_CODE", message: "کد واردشده معتبر یا فعال نیست." };
      }
      if (target.code_used_at) {
        return { ok: false, status: 409, code: "CODE_ALREADY_USED", message: "این کد یک‌بارمصرف قبلاً استفاده شده است." };
      }
      const updatedRows = await this.db.updateWhere("user_organization_memberships", { id: `eq.${target.id}` }, {
        code_used_at: nowIso,
        updated_at: nowIso,
      });
      return { ok: true, status: 200, data: updatedRows[0] || { ...target, code_used_at: nowIso, updated_at: nowIso } };
    }
    if (requestId) {
      const target = await this.db.selectOne("user_requests", { id: `eq.${String(requestId).trim()}` });
      if (!target) return { ok: false, status: 404, code: "NOT_FOUND", message: "درخواست یافت نشد." };
      if (!isAdmin && target.user_id !== auth.user.id) {
        return { ok: false, status: 403, code: "FORBIDDEN", message: "دسترسی غیرمجاز." };
      }
      if (target.status !== "APPROVED" || !target.one_time_code || target.one_time_code !== cleanCode) {
        return { ok: false, status: 400, code: "INVALID_CODE", message: "کد واردشده معتبر یا فعال نیست." };
      }
      if (target.code_used_at) {
        return { ok: false, status: 409, code: "CODE_ALREADY_USED", message: "این کد یک‌بارمصرف قبلاً استفاده شده است." };
      }
      const updatedRows = await this.db.updateWhere("user_requests", { id: `eq.${target.id}` }, {
        code_used_at: nowIso,
        updated_at: nowIso,
      });
      return { ok: true, status: 200, data: updatedRows[0] || { ...target, code_used_at: nowIso, updated_at: nowIso } };
    }
    return { ok: false, status: 400, code: "TARGET_REQUIRED", message: "شناسه عضویت یا درخواست الزامی است." };
  }

  // --- SERVER TIME & PORTAL CONFIG ---
  async getServerTime() {
    const serverNowMs = this.nowFn();
    return { ok: true, status: 200, data: { serverNowMs, iso: new Date(serverNowMs).toISOString() } };
  }

  async getPortalConfig() {
    const rows = await this.db.selectAll(
      "btmo_system_state",
      { key: "in.(oun_ba_man_config,registration_form_config,mok_events_display_config,mok_event_categories,mok_notable_members,mok_suggestions_public,mok_club_public_programs,mok_clinic_problems,mok_house_subscriptions,mok_club_subscriptions,mok_space_memberships,mok_club_executive_requests,mok_managed_halls,mok_btmo_showcase,mok_barg_rizan_videos,mok_card_theme_config)" }
    );
    const out = {};
    for (const r of rows) out[r.key] = r.value;
    out.serverNowMs = this.nowFn();
    return { ok: true, status: 200, data: out };
  }

  async getPortalSync() {
    const configRes = await this.getPortalConfig();
    const portalConfig = { ...(configRes.data || {}) };
    delete portalConfig.serverNowMs;
    const publicCollections = [
      "categories", "pages", "organizations", "floors", "positions_config",
      "social_links", "houses", "clubs", "media", "events", "event_categories",
      "workshops", "artists", "venues", "stores", "products", "campaigns",
      "external_links", "contact_settings", "news_posts", "internal_banners",
      "barg_rizan_entries", "notable_members", "event_countdown_timers", "free_thinking_chairs",
    ];
    const entries = await Promise.all(
      publicCollections.map(async (colKey) => {
        const meta = COLLECTION_TABLE_MAP[colKey];
        if (!meta) return [colKey, []];
        try {
          const rows = await this.db.selectAll(meta.table, {});
          const safeRows = Array.isArray(rows) ? rows : [];
          return [
            colKey,
            colKey === "organizations"
              ? safeRows.map((org) => this._normalizeOrganizationRecord(org))
              : safeRows,
          ];
        } catch {
          return [colKey, []];
        }
      })
    );
    const collections = Object.fromEntries(entries);
    return {
      ok: true,
      status: 200,
      data: {
        serverNowMs: this.nowFn(),
        portalConfig,
        collections,
      },
    };
  }

  async savePortalConfig({ token, key, value }) {
    const isOwnerOnlyKey = ["mok_events_display_config", "mok_event_categories", "mok_team_forum_access"].includes(key);
    const perm = key === "mok_barg_rizan_videos" ? "MEDIA" : "PAGES";
    const auth = await this.requireActiveAdmin(
      token,
      isOwnerOnlyKey ? { requiredRoles: ["Owner"] } : { requiredPermission: perm }
    );
    if (!auth.ok) return auth;
    if (!["oun_ba_man_config", "registration_form_config", "mok_events_display_config", "mok_event_categories", "mok_notable_members", "mok_suggestions_public", "mok_club_public_programs", "mok_clinic_problems", "mok_house_subscriptions", "mok_club_subscriptions", "mok_space_memberships", "mok_club_executive_requests", "mok_managed_halls", "mok_btmo_showcase", "mok_barg_rizan_videos", "mok_card_theme_config", "mok_chat_moderation", "mok_hall_media_configs", "mok_admin_profiles", "mok_team_forum_access"].includes(key)) {
      return { ok: false, status: 400, code: "INVALID_CONFIG_KEY", message: "کلید تنظیمات معتبر نیست." };
    }
    const saved = await this.db.upsertOne("btmo_system_state", { key, value: value || {} }, "key");
    if (isOwnerOnlyKey) {
      await this._recordAuditLog({
        actorUsername: auth.admin.username,
        actorRole: auth.admin.role,
        action: key === "mok_events_display_config" ? "UPDATE_HOME_EVENT_DISPLAY" : key === "mok_team_forum_access" ? "UPDATE_TEAM_FORUM_ACCESS" : "UPDATE_EVENT_CATEGORIES",
        targetType: "portal_config",
        targetId: key,
        summary: key === "mok_events_display_config" ? "تغییر تنظیمات نمایش رویداد در صفحه اصلی" : key === "mok_team_forum_access" ? "به‌روزرسانی اعضای مجاز تالار هم‌اندیشی و مدیریت MOK" : "به‌روزرسانی دسته‌بندی رویدادها",
      });
    }
    return { ok: true, status: 200, data: saved };
  }

  _encodeTicketVoiceBody(caption, voiceMeta) {
    const payload = JSON.stringify({
      t: "VOICE",
      u: voiceMeta.audioUrl,
      n: voiceMeta.audioFileName || "voice_ticket.m4a",
      m: voiceMeta.audioMime || "audio/mp4",
      s: voiceMeta.audioSizeBytes || 0,
      d: voiceMeta.durationSec || 0,
      c: caption || "",
    });
    return `[[MOK_VOICE:${payload}]]`;
  }

  _hydrateTicketMessage(row) {
    if (!row) return row;
    const rawBody = String(row.body || "");
    if (rawBody.startsWith("[[MOK_VOICE:") && rawBody.endsWith("]]")) {
      try {
        const parsed = JSON.parse(rawBody.slice("[[MOK_VOICE:".length, -2));
        return {
          ...row,
          body: String(parsed.c || ""),
          message_type: "VOICE",
          messageType: "VOICE",
          audio_url: String(parsed.u || ""),
          audioUrl: String(parsed.u || ""),
          audio_file_name: String(parsed.n || "voice_ticket.m4a"),
          audioFileName: String(parsed.n || "voice_ticket.m4a"),
          audio_mime: String(parsed.m || "audio/mp4"),
          audioMime: String(parsed.m || "audio/mp4"),
          audio_size_bytes: Number(parsed.s || 0),
          audioSizeBytes: Number(parsed.s || 0),
          duration_sec: Number(parsed.d || 0),
          durationSec: Number(parsed.d || 0),
        };
      } catch {
        // Fallback to raw row
      }
    }
    return {
      ...row,
      messageType: row.message_type || row.messageType || "TEXT",
      audioUrl: row.audio_url || row.audioUrl || "",
      audioFileName: row.audio_file_name || row.audioFileName || "",
      audioMime: row.audio_mime || row.audioMime || "",
      audioSizeBytes: Number(row.audio_size_bytes ?? row.audioSizeBytes ?? 0),
      durationSec: Number(row.duration_sec ?? row.durationSec ?? 0),
    };
  }

  async canAccessSupportTicket({ token, ticketId }) {
    const auth = await this.verifyToken(token);
    if (!auth.ok) return auth;
    const ticket = await this.db.selectOne("support_tickets", { id: `eq.${String(ticketId || "").trim()}` });
    if (!ticket) return { ok: false, status: 404, code: "NOT_FOUND", message: "تیکت یافت نشد." };
    const isAdmin = auth.audience === "admin" && !auth.admin.must_change_password;
    if (!isAdmin && ticket.user_id !== auth.user.id) {
      return { ok: false, status: 403, code: "FORBIDDEN", message: "دسترسی به این تیکت مجاز نیست." };
    }
    return { ok: true, status: 200, data: { ticket, isAdmin, auth } };
  }

  // --- SUPPORT TICKETS ---
  async listSupportTickets({ token }) {
    const auth = await this.verifyToken(token);
    if (!auth.ok) return auth;
    const isAdmin = auth.audience === "admin" && !auth.admin.must_change_password;
    const tickets = await this.db.selectAll(
      "support_tickets",
      isAdmin ? { order: "updated_at.desc" } : { user_id: `eq.${auth.user.id}`, order: "updated_at.desc" }
    );
    const ticketIds = tickets.map((t) => t.id);
    const messages = ticketIds.length === 0
      ? []
      : await this.db.selectAll("support_ticket_messages", { order: "created_at.asc" });
    const filteredMessages = messages
      .filter((m) => ticketIds.includes(m.ticket_id))
      .map((m) => this._hydrateTicketMessage(m));
    return { ok: true, status: 200, data: { tickets, messages: filteredMessages } };
  }

  async createSupportTicket({
    token,
    subject,
    category = "GENERAL",
    priority = "NORMAL",
    initialMessage = "",
    messageType = "TEXT",
    audioUrl = "",
    audioFileName = "",
    audioMime = "",
    audioSizeBytes = 0,
    durationSec = 0,
  }) {
    const auth = await this.verifyToken(token);
    if (!auth.ok) return auth;
    if (!auth.user) {
      return { ok: false, status: 400, code: "USER_REQUIRED", message: "ایجاد تیکت توسط کاربر انجام می‌شود." };
    }
    const cleanSubject = String(subject || "").trim();
    const cleanBody = String(initialMessage || "").trim().slice(0, 4000);
    const cleanType = String(messageType || "TEXT").trim().toUpperCase() === "VOICE" ? "VOICE" : "TEXT";
    const cleanAudioUrl = String(audioUrl || "").trim();
    if (cleanSubject.length < 3) {
      return { ok: false, status: 400, code: "INVALID_TICKET", message: "موضوع تیکت باید حداقل ۳ کاراکتر باشد." };
    }
    if (cleanType === "VOICE") {
      if (!cleanAudioUrl || !isSafeInternalOrHttpUrl(cleanAudioUrl)) {
        return { ok: false, status: 400, code: "INVALID_AUDIO", message: "فایل صوتی معتبر نیست." };
      }
      if (Number(audioSizeBytes || 0) > 10 * 1024 * 1024) {
        return { ok: false, status: 400, code: "AUDIO_TOO_LARGE", message: "حجم پیام صوتی نباید بیشتر از ۱۰ مگابایت باشد." };
      }
    } else if (cleanBody.length < 1) {
      return { ok: false, status: 400, code: "INVALID_TICKET", message: "متن تیکت را وارد کنید." };
    }
    const id = `tkt_${crypto.randomBytes(6).toString("hex")}`;
    const validPriority = ["LOW", "NORMAL", "HIGH"].includes(priority) ? priority : "NORMAL";
    const ticket = await this.db.insertOne("support_tickets", {
      id,
      user_id: auth.user.id,
      user_name: auth.user.full_name,
      phone: auth.user.phone,
      subject: cleanSubject.slice(0, 180),
      category: String(category || "GENERAL").slice(0, 60),
      status: "OPEN",
      priority: validPriority,
    });
    const storedBody = cleanType === "VOICE"
      ? this._encodeTicketVoiceBody(cleanBody, {
          audioUrl: cleanAudioUrl,
          audioFileName: String(audioFileName || "voice_ticket.m4a").slice(0, 160),
          audioMime: String(audioMime || "audio/mp4").slice(0, 80),
          audioSizeBytes: Math.max(0, Number(audioSizeBytes) || 0),
          durationSec: Math.max(0, Math.min(600, Number(durationSec) || 0)),
        })
      : cleanBody;
    const firstMsg = await this.db.insertOne("support_ticket_messages", {
      id: `tmsg_${crypto.randomBytes(6).toString("hex")}`,
      ticket_id: id,
      sender_id: auth.user.id,
      sender_name: auth.user.full_name,
      is_admin: false,
      body: storedBody,
    });
    return { ok: true, status: 201, data: { ticket, message: this._hydrateTicketMessage(firstMsg) } };
  }

  async replySupportTicket({
    token,
    ticketId,
    body = "",
    messageType = "TEXT",
    audioUrl = "",
    audioFileName = "",
    audioMime = "",
    audioSizeBytes = 0,
    durationSec = 0,
  }) {
    const access = await this.canAccessSupportTicket({ token, ticketId });
    if (!access.ok) return access;
    const { ticket, isAdmin, auth } = access.data;
    const cleanBody = String(body || "").trim().slice(0, 4000);
    const cleanType = String(messageType || "TEXT").trim().toUpperCase() === "VOICE" ? "VOICE" : "TEXT";
    const cleanAudioUrl = String(audioUrl || "").trim();
    if (cleanType === "VOICE") {
      if (!cleanAudioUrl || !isSafeInternalOrHttpUrl(cleanAudioUrl)) {
        return { ok: false, status: 400, code: "INVALID_AUDIO", message: "فایل صوتی معتبر نیست." };
      }
      if (Number(audioSizeBytes || 0) > 10 * 1024 * 1024) {
        return { ok: false, status: 400, code: "AUDIO_TOO_LARGE", message: "حجم پیام صوتی نباید بیشتر از ۱۰ مگابایت باشد." };
      }
    } else if (!cleanBody) {
      return { ok: false, status: 400, code: "EMPTY_REPLY", message: "متن پاسخ نمی‌تواند خالی باشد." };
    }
    const storedBody = cleanType === "VOICE"
      ? this._encodeTicketVoiceBody(cleanBody, {
          audioUrl: cleanAudioUrl,
          audioFileName: String(audioFileName || "voice_reply.m4a").slice(0, 160),
          audioMime: String(audioMime || "audio/mp4").slice(0, 80),
          audioSizeBytes: Math.max(0, Number(audioSizeBytes) || 0),
          durationSec: Math.max(0, Math.min(600, Number(durationSec) || 0)),
        })
      : cleanBody;
    const msg = await this.db.insertOne("support_ticket_messages", {
      id: `tmsg_${crypto.randomBytes(6).toString("hex")}`,
      ticket_id: ticket.id,
      sender_id: isAdmin ? `admin:${auth.admin.username}` : auth.user.id,
      sender_name: isAdmin ? `پشتیبانی (${auth.admin.display_title || auth.admin.username})` : auth.user.full_name,
      is_admin: isAdmin,
      body: storedBody,
    });
    const nextStatus = isAdmin && ticket.status === "OPEN" ? "ANSWERED" : ticket.status;
    await this.db.updateWhere("support_tickets", { id: `eq.${ticket.id}` }, {
      status: nextStatus,
      updated_at: new Date(this.nowFn()).toISOString(),
    });
    return { ok: true, status: 201, data: this._hydrateTicketMessage(msg) };
  }

  async updateSupportTicketStatus({ token, ticketId, status }) {
    const auth = await this.requireActiveAdmin(token, { requiredPermission: "REQUESTS" });
    if (!auth.ok) return auth;
    if (!["OPEN", "IN_PROGRESS", "ANSWERED", "CLOSED"].includes(status)) {
      return { ok: false, status: 400, code: "INVALID_STATUS", message: "وضعیت تیکت نامعتبر است." };
    }
    const updated = await this.db.updateWhere("support_tickets", { id: `eq.${ticketId}` }, {
      status,
      updated_at: new Date(this.nowFn()).toISOString(),
    });
    if (!updated) return { ok: false, status: 404, code: "NOT_FOUND", message: "تیکت یافت نشد." };
    return { ok: true, status: 200, data: updated };
  }

  // --- PUSH TOKENS & NOTIFICATIONS ---
  async _userApprovedOrgIds(userId, userRow = null) {
    if (!userId) return [];
    const ids = new Set();
    if (userRow?.organization_id) ids.add(String(userRow.organization_id));
    if (userRow?.managed_organization_id) ids.add(String(userRow.managed_organization_id));
    try {
      const memberships = await this.db.selectAll(
        "user_organization_memberships",
        { user_id: `eq.${userId}`, status: "eq.APPROVED" },
        "organization_id"
      );
      for (const m of memberships) {
        if (m.organization_id) ids.add(String(m.organization_id));
      }
    } catch {
      // ignore optional query failures
    }
    return [...ids];
  }

  _mergeNotificationMeta(row, metaMap) {
    const meta = (metaMap && metaMap[row.id]) || {};
    return {
      ...row,
      targetOrganizationId: meta.targetOrganizationId || row.target_organization_id || "",
      imageUrl: meta.imageUrl || row.image_url || "",
      status: meta.status || row.status || "PUBLISHED",
      scheduledAt: meta.scheduledAt || row.scheduled_at || "",
      dedupKey: meta.dedupKey || "",
      deliveryStatus: meta.deliveryStatus || "DISPATCHED_PULL_READY",
      deliveredCount: Number(meta.deliveredCount || 0),
      failedCount: Number(meta.failedCount || 0),
      targetedTokensCount: Number(meta.targetedTokensCount || 0),
      dispatchedAt: meta.dispatchedAt || "",
      publishedAt: meta.publishedAt || meta.dispatchedAt || row.created_at || "",
      targetVersionCode: Math.max(0, Number(meta.targetVersionCode || 0) || 0),
      targetVersionName: meta.targetVersionName || "",
      downloadUrl: meta.downloadUrl || "",
      actionLabel: meta.actionLabel || "",
    };
  }

  _isNotificationVisibleToActor(n, { isAdmin, actorId, role, orgIds, nowMs }) {
    if (isAdmin) return true;
    const status = String(n.status || "PUBLISHED").toUpperCase();
    if (status === "DRAFT") return false;
    if (n.scheduledAt) {
      const scheduledMs = Date.parse(n.scheduledAt);
      if (!Number.isNaN(scheduledMs) && scheduledMs > nowMs) return false;
    }
    const targetUserId = n.target_user_id || n.targetUserId || "";
    const targetRole = n.target_role || n.targetRole || "";
    const targetOrgId = n.targetOrganizationId || n.target_organization_id || "";
    if (targetUserId && targetUserId !== actorId) return false;
    if (targetRole && targetRole !== role) return false;
    if (targetOrgId && !orgIds.includes(targetOrgId)) return false;
    return true;
  }

  async registerPushToken({ token, deviceToken, platform = "ANDROID", deviceId = "" }) {
    const auth = await this.verifyToken(token);
    if (!auth.ok) return auth;
    const cleanToken = String(deviceToken || "").trim();
    if (cleanToken.length < 8 || cleanToken.length > 512) {
      return { ok: false, status: 400, code: "INVALID_PUSH_TOKEN", message: "توکن اعلان دستگاه نامعتبر است." };
    }
    const isAdmin = auth.audience === "admin";
    const actorId = isAdmin ? `admin:${auth.admin.username}` : auth.user.id;
    const role = isAdmin ? auth.admin.role : (auth.user.role || "USER");
    const orgIds = isAdmin
      ? (auth.admin.managed_organization_id ? [auth.admin.managed_organization_id] : [])
      : await this._userApprovedOrgIds(actorId, auth.user);
    const cleanDeviceId = String(deviceId || "").trim().slice(0, 128);
    const nowIso = new Date(this.nowFn()).toISOString();
    const state = await this._readSystemStateMap("mok_push_tokens");
    const existing = Array.isArray(state.tokens) ? state.tokens : [];
    const filtered = existing.filter(
      (t) => t.deviceToken !== cleanToken && (!cleanDeviceId || t.deviceId !== cleanDeviceId || t.actorId !== actorId)
    );
    const entry = {
      id: `ptok_${crypto.randomBytes(6).toString("hex")}`,
      actorId,
      role,
      organizationIds: orgIds,
      deviceToken: cleanToken,
      deviceId: cleanDeviceId,
      platform: String(platform || "ANDROID").toUpperCase().slice(0, 24),
      valid: true,
      updatedAt: nowIso,
      createdAt: nowIso,
    };
    filtered.push(entry);
    await this._writeSystemStateMap("mok_push_tokens", { tokens: filtered.slice(-1000) });
    return { ok: true, status: 200, data: { registered: true, id: entry.id, updatedAt: nowIso } };
  }

  async unregisterPushToken({ token, deviceToken = "", deviceId = "" }) {
    const auth = await this.verifyToken(token);
    if (!auth.ok) return auth;
    const isAdmin = auth.audience === "admin";
    const actorId = isAdmin ? `admin:${auth.admin.username}` : auth.user.id;
    const cleanToken = String(deviceToken || "").trim();
    const cleanDeviceId = String(deviceId || "").trim();
    const state = await this._readSystemStateMap("mok_push_tokens");
    const existing = Array.isArray(state.tokens) ? state.tokens : [];
    const filtered = existing.filter((t) => {
      if (t.actorId !== actorId) return true;
      if (cleanToken && t.deviceToken === cleanToken) return false;
      if (cleanDeviceId && t.deviceId === cleanDeviceId) return false;
      if (!cleanToken && !cleanDeviceId) return false;
      return true;
    });
    await this._writeSystemStateMap("mok_push_tokens", { tokens: filtered });
    return { ok: true, status: 200, data: { unregistered: existing.length - filtered.length } };
  }

  async _dispatchMobilePushNotification(notif) {
    const state = await this._readSystemStateMap("mok_push_tokens");
    const allTokens = (Array.isArray(state.tokens) ? state.tokens : []).filter((t) => t.valid !== false && t.deviceToken);
    const targetUserId = notif.target_user_id || notif.targetUserId || "";
    const targetRole = notif.target_role || notif.targetRole || "";
    const targetOrgId = notif.targetOrganizationId || "";
    const matching = allTokens.filter((t) => {
      if (targetUserId && t.actorId !== targetUserId) return false;
      if (targetRole && t.role !== targetRole) return false;
      if (targetOrgId && !(t.organizationIds || []).includes(targetOrgId)) return false;
      return true;
    });
    const fcmServerKey = String(process.env.FCM_SERVER_KEY || "").trim();
    let delivered = 0;
    let failed = 0;
    const invalidTokens = new Set();
    let deliveryStatus = matching.length > 0 ? "DISPATCHED_PULL_READY" : "SAVED_NO_TOKENS";

    if (fcmServerKey && matching.length > 0 && typeof fetch === "function") {
      for (const entry of matching) {
        let sent = false;
        for (let attempt = 0; attempt < 2 && !sent; attempt++) {
          try {
            const resp = await fetch("https://fcm.googleapis.com/fcm/send", {
              method: "POST",
              headers: {
                "Content-Type": "application/json",
                Authorization: `key=${fcmServerKey}`,
              },
              body: JSON.stringify({
                to: entry.deviceToken,
                priority: "high",
                notification: {
                  title: notif.title,
                  body: notif.body,
                  image: notif.imageUrl || undefined,
                },
                data: {
                  notificationId: notif.id,
                  category: notif.category,
                  routeKey: notif.route_key || notif.routeKey || (notif.category === "APP_UPDATE" ? "APP_UPDATE" : "NOTIFICATIONS"),
                  imageUrl: notif.imageUrl || "",
                  targetVersionCode: String(notif.targetVersionCode || 0),
                  targetVersionName: notif.targetVersionName || "",
                  downloadUrl: notif.downloadUrl || "",
                  actionLabel: notif.actionLabel || "",
                  publishedAt: notif.publishedAt || notif.dispatchedAt || notif.created_at || "",
                },
              }),
            });
            const json = await resp.json().catch(() => ({}));
            if (resp.ok && Number(json.failure || 0) === 0) {
              delivered++;
              sent = true;
            } else {
              const errCode = json?.results?.[0]?.error || "";
              if (errCode === "NotRegistered" || errCode === "InvalidRegistration") {
                invalidTokens.add(entry.deviceToken);
                failed++;
                break;
              }
              if (attempt === 1) failed++;
            }
          } catch {
            if (attempt === 1) failed++;
          }
        }
      }
      if (invalidTokens.size > 0) {
        const remaining = allTokens.filter((t) => !invalidTokens.has(t.deviceToken));
        await this._writeSystemStateMap("mok_push_tokens", { tokens: remaining });
      }
      deliveryStatus = failed === 0 ? "SENT" : (delivered > 0 ? "PARTIAL" : "FAILED");
    } else if (matching.length > 0) {
      delivered = matching.length;
    }

    return {
      deliveryStatus,
      deliveredCount: delivered,
      failedCount: failed,
      targetedTokensCount: matching.length,
      dispatchedAt: new Date(this.nowFn()).toISOString(),
    };
  }

  async listNotifications({ token, limit = 50, offset = 0 }) {
    const auth = await this.verifyToken(token);
    if (!auth.ok) return auth;
    const [rows, metaMap] = await Promise.all([
      this.db.selectAll("notifications", { order: "created_at.desc" }),
      this._readSystemStateMap("mok_notification_meta"),
    ]);
    const isAdmin = auth.audience === "admin";
    const actorId = isAdmin ? `admin:${auth.admin.username}` : auth.user.id;
    const role = isAdmin ? auth.admin.role : (auth.user.role || "USER");
    const orgIds = isAdmin
      ? (auth.admin.managed_organization_id ? [auth.admin.managed_organization_id] : [])
      : await this._userApprovedOrgIds(actorId, auth.user);
    const nowMs = this.nowFn();
    const hydrated = rows.map((r) => this._mergeNotificationMeta(r, metaMap));
    const visible = hydrated.filter((n) =>
      this._isNotificationVisibleToActor(n, { isAdmin, actorId, role, orgIds, nowMs })
    );
    const safeLimit = Math.max(1, Math.min(200, Number(limit) || 50));
    const safeOffset = Math.max(0, Number(offset) || 0);
    const paged = visible.slice(safeOffset, safeOffset + safeLimit);
    const unreadCount = visible.filter((n) => {
      const readBy = Array.isArray(n.read_by) ? n.read_by : [];
      return !readBy.includes(actorId) && !(n.target_user_id === actorId && n.is_read);
    }).length;
    return {
      ok: true,
      status: 200,
      data: {
        notifications: paged,
        total: visible.length,
        hasMore: safeOffset + safeLimit < visible.length,
        unreadCount,
      },
    };
  }

  async sendNotification({
    token,
    title,
    body,
    category = "ANNOUNCEMENT",
    routeKey = "HOME",
    targetUserId = "",
    targetRole = "",
    targetOrganizationId = "",
    imageUrl = "",
    status = "PUBLISHED",
    scheduledAt = "",
    dedupKey = "",
    targetVersionCode = 0,
    targetVersionName = "",
    downloadUrl = "",
    actionLabel = "",
  }) {
    const auth = await this.requireActiveAdmin(token, { requiredPermission: "PAGES" });
    if (!auth.ok) return auth;
    const cleanTitle = String(title || "").trim().slice(0, 160);
    const cleanBody = String(body || "").trim().slice(0, 1500);
    if (!cleanTitle || !cleanBody) {
      return { ok: false, status: 400, code: "INVALID_NOTIFICATION", message: "عنوان و متن اعلان الزامی است." };
    }
    const cleanImage = String(imageUrl || "").trim();
    if (cleanImage && !isSafePosterImageUrl(cleanImage)) {
      return { ok: false, status: 400, code: "INVALID_IMAGE_URL", message: "نشانی تصویر اعلان معتبر نیست." };
    }
    const cleanDownloadUrl = String(downloadUrl || "").trim().slice(0, 500);
    if (cleanDownloadUrl && !isSafeUpdateDownloadUrl(cleanDownloadUrl)) {
      return {
        ok: false,
        status: 400,
        code: "INVALID_DOWNLOAD_URL",
        message: "نشانی دانلود نسخه جدید معتبر نیست (فقط HTTPS یا سرور رسمی موک مجاز است).",
      };
    }
    const metaMap = await this._readSystemStateMap("mok_notification_meta");
    const cleanDedup = String(dedupKey || "").trim().slice(0, 120);
    if (cleanDedup) {
      const dupId = Object.keys(metaMap).find((id) => metaMap[id]?.dedupKey === cleanDedup);
      if (dupId) {
        const dupRow = await this.db.selectOne("notifications", { id: `eq.${dupId}` });
        if (dupRow) return { ok: true, status: 200, data: this._mergeNotificationMeta(dupRow, metaMap) };
      }
    }
    const nowMs = this.nowFn();
    const nowIso = new Date(nowMs).toISOString();
    const cleanScheduled = String(scheduledAt || "").trim().slice(0, 64);
    const scheduledMs = cleanScheduled ? Date.parse(cleanScheduled) : NaN;
    let resolvedStatus = ["DRAFT", "SCHEDULED", "PUBLISHED"].includes(String(status || "").toUpperCase())
      ? String(status).toUpperCase()
      : "PUBLISHED";
    if (resolvedStatus === "PUBLISHED" && !Number.isNaN(scheduledMs) && scheduledMs > nowMs) {
      resolvedStatus = "SCHEDULED";
    }
    const resolvedCategory = normalizeNotificationCategory(category);
    const cleanRouteKey = String(routeKey || "").trim().slice(0, 120)
      || (resolvedCategory === "APP_UPDATE" ? "APP_UPDATE" : "HOME");
    const parsedVersionCode = Math.max(0, Number.parseInt(String(targetVersionCode ?? 0), 10) || 0);
    const cleanVersionName = String(targetVersionName || "").trim().slice(0, 40);
    const cleanActionLabel = String(actionLabel || "").trim().slice(0, 80);
    const id = `notif_${crypto.randomBytes(6).toString("hex")}`;
    const saved = await this.db.insertOne("notifications", {
      id,
      target_user_id: String(targetUserId || "").trim() || null,
      target_role: String(targetRole || "").trim(),
      title: cleanTitle,
      body: cleanBody,
      category: resolvedCategory,
      route_key: cleanRouteKey,
      read_by: [],
      is_read: false,
    });
    const baseMeta = {
      targetOrganizationId: String(targetOrganizationId || "").trim().slice(0, 128),
      imageUrl: cleanImage,
      status: resolvedStatus,
      scheduledAt: cleanScheduled,
      dedupKey: cleanDedup,
      deliveryStatus: resolvedStatus === "PUBLISHED" ? "PENDING" : resolvedStatus,
      deliveredCount: 0,
      failedCount: 0,
      targetedTokensCount: 0,
      targetVersionCode: parsedVersionCode,
      targetVersionName: cleanVersionName,
      downloadUrl: cleanDownloadUrl,
      actionLabel: cleanActionLabel,
      publishedAt: resolvedStatus === "PUBLISHED" ? nowIso : "",
    };
    const merged = { ...saved, ...baseMeta };
    if (resolvedStatus === "PUBLISHED") {
      const dispatch = await this._dispatchMobilePushNotification(merged);
      Object.assign(baseMeta, dispatch);
      Object.assign(merged, dispatch);
    }
    metaMap[id] = baseMeta;
    await this._writeSystemStateMap("mok_notification_meta", metaMap);
    await this._recordAuditLog({
      actorUsername: auth.admin.username,
      actorRole: auth.admin.role,
      action: "NOTIFICATION_CREATE",
      targetType: "NOTIFICATION",
      targetId: id,
      summary: `ثبت اعلان «${cleanTitle}» (${merged.category} / ${resolvedStatus})`,
    });
    return { ok: true, status: 201, data: merged };
  }

  async updateNotification({
    token,
    notificationId,
    title,
    body,
    category,
    routeKey,
    targetUserId,
    targetRole,
    targetOrganizationId,
    imageUrl,
    status,
    scheduledAt,
    targetVersionCode,
    targetVersionName,
    downloadUrl,
    actionLabel,
  }) {
    const auth = await this.requireActiveAdmin(token, { requiredPermission: "PAGES" });
    if (!auth.ok) return auth;
    const existing = await this.db.selectOne("notifications", { id: `eq.${notificationId}` });
    if (!existing) return { ok: false, status: 404, code: "NOT_FOUND", message: "اعلان یافت نشد." };
    const metaMap = await this._readSystemStateMap("mok_notification_meta");
    const prevMeta = metaMap[notificationId] || {};
    const prevStatus = prevMeta.status || "PUBLISHED";

    const patch = {};
    if (typeof title === "string" && title.trim()) patch.title = title.trim().slice(0, 160);
    if (typeof body === "string" && body.trim()) patch.body = body.trim().slice(0, 1500);
    if (typeof category === "string" && category.trim()) patch.category = normalizeNotificationCategory(category);
    if (typeof routeKey === "string" && routeKey.trim()) patch.route_key = routeKey.trim().slice(0, 120);
    if (typeof targetUserId === "string") patch.target_user_id = targetUserId.trim() || null;
    if (typeof targetRole === "string") patch.target_role = targetRole.trim().slice(0, 60);

    if (typeof imageUrl === "string") {
      const cleanImage = imageUrl.trim();
      if (cleanImage && !isSafePosterImageUrl(cleanImage)) {
        return { ok: false, status: 400, code: "INVALID_IMAGE_URL", message: "نشانی تصویر اعلان معتبر نیست." };
      }
      prevMeta.imageUrl = cleanImage;
    }
    if (typeof downloadUrl === "string") {
      const cleanDownloadUrl = downloadUrl.trim().slice(0, 500);
      if (cleanDownloadUrl && !isSafeUpdateDownloadUrl(cleanDownloadUrl)) {
        return {
          ok: false,
          status: 400,
          code: "INVALID_DOWNLOAD_URL",
          message: "نشانی دانلود نسخه جدید معتبر نیست (فقط HTTPS یا سرور رسمی موک مجاز است).",
        };
      }
      prevMeta.downloadUrl = cleanDownloadUrl;
    }
    if (targetVersionCode !== undefined && targetVersionCode !== null) {
      prevMeta.targetVersionCode = Math.max(0, Number.parseInt(String(targetVersionCode), 10) || 0);
    }
    if (typeof targetVersionName === "string") {
      prevMeta.targetVersionName = targetVersionName.trim().slice(0, 40);
    }
    if (typeof actionLabel === "string") {
      prevMeta.actionLabel = actionLabel.trim().slice(0, 80);
    }
    if (typeof targetOrganizationId === "string") prevMeta.targetOrganizationId = targetOrganizationId.trim().slice(0, 128);
    if (typeof scheduledAt === "string") prevMeta.scheduledAt = scheduledAt.trim().slice(0, 64);
    if (typeof status === "string" && ["DRAFT", "SCHEDULED", "PUBLISHED"].includes(status.toUpperCase())) {
      prevMeta.status = status.toUpperCase();
    }

    const updated = Object.keys(patch).length > 0
      ? await this.db.updateWhere("notifications", { id: `eq.${notificationId}` }, patch)
      : existing;
    const merged = { ...(updated || existing), ...prevMeta };
    if (prevStatus !== "PUBLISHED" && prevMeta.status === "PUBLISHED") {
      if (!prevMeta.publishedAt) {
        const nowIso = new Date(this.nowFn()).toISOString();
        prevMeta.publishedAt = nowIso;
        merged.publishedAt = nowIso;
      }
      const dispatch = await this._dispatchMobilePushNotification(merged);
      Object.assign(prevMeta, dispatch);
      Object.assign(merged, dispatch);
    }
    metaMap[notificationId] = prevMeta;
    await this._writeSystemStateMap("mok_notification_meta", metaMap);
    await this._recordAuditLog({
      actorUsername: auth.admin.username,
      actorRole: auth.admin.role,
      action: "NOTIFICATION_UPDATE",
      targetType: "NOTIFICATION",
      targetId: notificationId,
      summary: `ویرایش اعلان «${merged.title}» (${prevMeta.status || "PUBLISHED"})`,
    });
    return { ok: true, status: 200, data: merged };
  }

  async markNotificationRead({ token, notificationId }) {
    const auth = await this.verifyToken(token);
    if (!auth.ok) return auth;
    const isAdmin = auth.audience === "admin";
    const actorId = isAdmin ? `admin:${auth.admin.username}` : auth.user.id;
    const role = isAdmin ? auth.admin.role : (auth.user.role || "USER");
    const orgIds = isAdmin
      ? (auth.admin.managed_organization_id ? [auth.admin.managed_organization_id] : [])
      : await this._userApprovedOrgIds(actorId, auth.user);
    const [existing, metaMap] = await Promise.all([
      this.db.selectOne("notifications", { id: `eq.${notificationId}` }),
      this._readSystemStateMap("mok_notification_meta"),
    ]);
    if (!existing) return { ok: false, status: 404, code: "NOT_FOUND", message: "اعلان یافت نشد." };
    const hydrated = this._mergeNotificationMeta(existing, metaMap);
    if (!this._isNotificationVisibleToActor(hydrated, { isAdmin, actorId, role, orgIds, nowMs: this.nowFn() })) {
      return { ok: false, status: 403, code: "FORBIDDEN", message: "دسترسی به این اعلان مجاز نیست." };
    }
    const readBy = Array.isArray(existing.read_by) ? [...existing.read_by] : [];
    if (!readBy.includes(actorId)) readBy.push(actorId);
    const updated = await this.db.updateWhere("notifications", { id: `eq.${notificationId}` }, {
      read_by: readBy,
      is_read: existing.target_user_id === actorId ? true : Boolean(existing.is_read),
    });
    return { ok: true, status: 200, data: this._mergeNotificationMeta(updated || existing, metaMap) };
  }

  async markAllNotificationsRead({ token }) {
    const auth = await this.verifyToken(token);
    if (!auth.ok) return auth;
    const isAdmin = auth.audience === "admin";
    const actorId = isAdmin ? `admin:${auth.admin.username}` : auth.user.id;
    const role = isAdmin ? auth.admin.role : (auth.user.role || "USER");
    const orgIds = isAdmin
      ? (auth.admin.managed_organization_id ? [auth.admin.managed_organization_id] : [])
      : await this._userApprovedOrgIds(actorId, auth.user);
    const [rows, metaMap] = await Promise.all([
      this.db.selectAll("notifications", { order: "created_at.desc" }),
      this._readSystemStateMap("mok_notification_meta"),
    ]);
    const nowMs = this.nowFn();
    let markedCount = 0;
    for (const row of rows) {
      const hydrated = this._mergeNotificationMeta(row, metaMap);
      if (!this._isNotificationVisibleToActor(hydrated, { isAdmin, actorId, role, orgIds, nowMs })) continue;
      const readBy = Array.isArray(row.read_by) ? [...row.read_by] : [];
      if (!readBy.includes(actorId)) {
        readBy.push(actorId);
        await this.db.updateWhere("notifications", { id: `eq.${row.id}` }, {
          read_by: readBy,
          is_read: row.target_user_id === actorId ? true : Boolean(row.is_read),
        });
        markedCount++;
      }
    }
    return { ok: true, status: 200, data: { markedCount } };
  }

  // --- ADMIN OVERVIEW STATS ---
  async getAdminStats({ token }) {
    const auth = await this.requireActiveAdmin(token);
    if (!auth.ok) return auth;
    const [users, orgs, products, events, workshops, memberships, requests, rooms, tickets] = await Promise.all([
      this.db.selectAll("btmo_users", {}, "id"),
      this.db.selectAll("organizations", {}, "id"),
      this.db.selectAll("products", {}, "id"),
      this.db.selectAll("events", {}, "id"),
      this.db.selectAll("workshops", {}, "id"),
      this.db.selectAll("user_organization_memberships", {}, "id,status"),
      this.db.selectAll("user_requests", {}, "id,status"),
      this.db.selectAll("chat_rooms", {}, "id,room_type"),
      this.db.selectAll("support_tickets", {}, "id,status"),
    ]);
    return {
      ok: true,
      status: 200,
      data: {
        usersCount: users.length,
        organizationsCount: orgs.length,
        productsCount: products.length,
        eventsCount: events.length,
        workshopsCount: workshops.length,
        membershipsCount: memberships.length,
        pendingMembershipsCount: memberships.filter((m) => m.status === "PENDING").length,
        requestsCount: requests.length,
        newRequestsCount: requests.filter((r) => r.status === "NEW").length,
        chatRoomsCount: rooms.length,
        directOrGroupRoomsCount: rooms.filter((r) => r.room_type === "GROUP" || r.room_type === "DIRECT").length,
        ticketsCount: tickets.length,
        unansweredTicketsCount: tickets.filter((t) => t.status === "OPEN").length,
      },
    };
  }

  async requestPasswordRecovery({ phone }) {
    const normalizedPhone = normalizePhone(phone);
    if (!normalizedPhone) {
      return { ok: false, status: 400, code: "INVALID_PHONE", message: "شماره موبایل معتبر وارد کنید (مثال: 09123456789)." };
    }
    if (!this.recoveryWebhookUrl) {
      return {
        ok: false,
        status: 503,
        code: "RECOVERY_PROVIDER_NOT_CONFIGURED",
        message: "سرویس خودکار بازیابی رمز عبور هنوز به درگاه ارسال کد متصل نشده است. برای بازیابی حساب با پشتیبانی BTMO (+989183596901) یا گفتگوی آنلاین تماس بگیرید.",
      };
    }
    const id = `rec_${crypto.randomBytes(6).toString("hex")}`;
    const saved = await this.db.insertOne("password_recovery_requests", {
      id,
      phone: normalizedPhone,
      status: "QUEUED",
      provider_ref: "",
    });
    const webhookRes = await this.fetchImpl(this.recoveryWebhookUrl, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ requestId: id, phone: normalizedPhone }),
    });
    if (!webhookRes.ok) {
      await this.db.updateWhere("password_recovery_requests", { id: `eq.${id}` }, { status: "FAILED" });
      return {
        ok: false,
        status: 502,
        code: "RECOVERY_PROVIDER_ERROR",
        message: "ارسال به درگاه بازیابی با خطا مواجه شد. لطفاً با پشتیبانی BTMO (+989183596901) تماس بگیرید.",
      };
    }
    await this.db.updateWhere("password_recovery_requests", { id: `eq.${id}` }, { status: "DISPATCHED" });
    return {
      ok: true,
      status: 202,
      data: {
        requestId: saved.id,
        status: "DISPATCHED",
        message: "درخواست بازیابی رمز عبور به درگاه بازیابی ارسال شد.",
      },
    };
  }

  // --- REAL-TIME PRESENCE, REACTIONS & CENTRALIZED CHAT OVERSIGHT ---

  async recordPresenceHeartbeat({ token, roomId = "" }) {
    const auth = await this.verifyToken(token);
    if (!auth.ok) return auth;
    const now = this.nowFn();
    if (!this._presenceMap) this._presenceMap = new Map();
    const userId = auth.audience === "user" ? auth.user.id : `admin:${auth.admin.username}`;
    const displayName = auth.audience === "user"
      ? (auth.user.full_name || auth.user.phone || userId)
      : (auth.admin.display_title || auth.admin.username);
    const role = auth.audience === "user" ? (auth.user.role || "USER") : (auth.admin.role || "Admin");
    this._presenceMap.set(userId, {
      userId,
      displayName,
      role,
      roomId: String(roomId || "").trim().slice(0, 128),
      lastSeenMs: now,
    });
    return this.getOnlinePresence({ token, roomId });
  }

  async getOnlinePresence({ token, roomId = "" } = {}) {
    if (token) {
      const auth = await this.verifyToken(token);
      if (!auth.ok) return auth;
    }
    const now = this.nowFn();
    const ttlMs = 90_000;
    const cleanRoom = String(roomId || "").trim();
    const users = [];
    if (this._presenceMap) {
      for (const [k, entry] of this._presenceMap.entries()) {
        if (now - entry.lastSeenMs > ttlMs) {
          this._presenceMap.delete(k);
        } else if (!cleanRoom || entry.roomId === cleanRoom) {
          users.push(entry);
        }
      }
    }
    return { ok: true, status: 200, data: { serverNowMs: now, users } };
  }

  async toggleChatMessageReaction({ token, messageId, reactionKey }) {
    const auth = await this.verifyToken(token);
    if (!auth.ok) return auth;
    const cleanMsgId = String(messageId || "").trim().slice(0, 128);
    const cleanKey = String(reactionKey || "").trim().toUpperCase().slice(0, 40);
    if (!cleanMsgId || !cleanKey) {
      return { ok: false, status: 400, code: "INVALID_REACTION", message: "شناسه پیام یا واکنش نامعتبر است." };
    }
    const actorId = auth.audience === "user" ? auth.user.id : `admin:${auth.admin.username}`;
    const row = await this.db.selectOne("btmo_system_state", { key: "eq.mok_chat_moderation" });
    const mod = { disabledRoomIds: [], bans: [], deletedMessageIds: [], messageReactions: {}, ...(row?.value || {}) };
    mod.messageReactions = mod.messageReactions || {};
    const perMsg = mod.messageReactions[cleanMsgId] || {};
    const list = Array.isArray(perMsg[cleanKey]) ? [...perMsg[cleanKey]] : [];
    const idx = list.indexOf(actorId);
    if (idx >= 0) list.splice(idx, 1);
    else list.push(actorId);
    perMsg[cleanKey] = list;
    mod.messageReactions[cleanMsgId] = perMsg;
    await this.db.upsertOne("btmo_system_state", { key: "mok_chat_moderation", value: mod }, "key");
    return { ok: true, status: 200, data: { messageId: cleanMsgId, reactions: perMsg } };
  }

  async adminSetChatRoomStatus({ token, roomId, active }) {
    const auth = await this.requireActiveAdmin(token);
    if (!auth.ok) return auth;
    const cleanRoomId = String(roomId || "").trim().slice(0, 128);
    if (!cleanRoomId) return { ok: false, status: 400, code: "ROOM_REQUIRED", message: "شناسه اتاق الزامی است." };
    const row = await this.db.selectOne("btmo_system_state", { key: "eq.mok_chat_moderation" });
    const mod = { disabledRoomIds: [], bans: [], deletedMessageIds: [], messageReactions: {}, ...(row?.value || {}) };
    const set = new Set(Array.isArray(mod.disabledRoomIds) ? mod.disabledRoomIds : []);
    if (active) set.delete(cleanRoomId);
    else set.add(cleanRoomId);
    mod.disabledRoomIds = Array.from(set);
    await this.db.upsertOne("btmo_system_state", { key: "mok_chat_moderation", value: mod }, "key");
    try {
      await this.db.updateWhere("chat_rooms", { id: `eq.${cleanRoomId}` }, { active: Boolean(active) });
    } catch {}
    await this._recordAuditLog({
      actorUsername: auth.admin.username,
      actorRole: auth.admin.role,
      action: active ? "ENABLE_CHAT_ROOM" : "DISABLE_CHAT_ROOM",
      targetType: "chat_room",
      targetId: cleanRoomId,
      summary: `${active ? "فعال‌سازی" : "غیرفعال‌سازی"} اتاق گفتگو ${cleanRoomId}`,
    });
    return { ok: true, status: 200, data: { roomId: cleanRoomId, active: Boolean(active), moderation: mod } };
  }

  async adminDeleteChatMessage({ token, messageId }) {
    const auth = await this.requireActiveAdmin(token);
    if (!auth.ok) return auth;
    const cleanMsgId = String(messageId || "").trim().slice(0, 128);
    if (!cleanMsgId) return { ok: false, status: 400, code: "MESSAGE_REQUIRED", message: "شناسه پیام الزامی است." };
    try {
      await this.db.deleteWhere("chat_messages", { id: `eq.${cleanMsgId}` });
    } catch {}
    const row = await this.db.selectOne("btmo_system_state", { key: "eq.mok_chat_moderation" });
    const mod = { disabledRoomIds: [], bans: [], deletedMessageIds: [], messageReactions: {}, ...(row?.value || {}) };
    const delSet = new Set(Array.isArray(mod.deletedMessageIds) ? mod.deletedMessageIds : []);
    delSet.add(cleanMsgId);
    mod.deletedMessageIds = Array.from(delSet);
    await this.db.upsertOne("btmo_system_state", { key: "mok_chat_moderation", value: mod }, "key");
    await this._recordAuditLog({
      actorUsername: auth.admin.username,
      actorRole: auth.admin.role,
      action: "DELETE_CHAT_MESSAGE",
      targetType: "chat_message",
      targetId: cleanMsgId,
      summary: `حذف پیام گفتگو ${cleanMsgId}`,
    });
    return { ok: true, status: 200, data: { messageId: cleanMsgId, deleted: true } };
  }

  async adminUpsertChatBan({ token, roomId, userId, userName = "", banned = false, muted = false, reason = "" }) {
    const auth = await this.requireActiveAdmin(token);
    if (!auth.ok) return auth;
    const cleanRoomId = String(roomId || "").trim().slice(0, 128);
    const cleanUserId = String(userId || "").trim().slice(0, 128);
    if (!cleanRoomId || !cleanUserId) {
      return { ok: false, status: 400, code: "INVALID_BAN_TARGET", message: "شناسه اتاق و کاربر الزامی است." };
    }
    const row = await this.db.selectOne("btmo_system_state", { key: "eq.mok_chat_moderation" });
    const mod = { disabledRoomIds: [], bans: [], deletedMessageIds: [], messageReactions: {}, ...(row?.value || {}) };
    const nextBans = (Array.isArray(mod.bans) ? mod.bans : []).filter(
      (b) => !(b.roomId === cleanRoomId && b.userId === cleanUserId)
    );
    if (banned || muted) {
      nextBans.push({
        roomId: cleanRoomId,
        userId: cleanUserId,
        userName: String(userName || "").slice(0, 120),
        banned: Boolean(banned),
        muted: Boolean(muted),
        reason: String(reason || "").slice(0, 240),
        updatedBy: auth.admin.username,
        updatedAtMs: this.nowFn(),
      });
    }
    mod.bans = nextBans;
    await this.db.upsertOne("btmo_system_state", { key: "mok_chat_moderation", value: mod }, "key");
    await this._recordAuditLog({
      actorUsername: auth.admin.username,
      actorRole: auth.admin.role,
      action: banned ? "BAN_CHAT_USER" : muted ? "MUTE_CHAT_USER" : "UNBAN_CHAT_USER",
      targetType: "chat_room",
      targetId: `${cleanRoomId}:${cleanUserId}`,
      summary: `${banned ? "مسدودسازی" : muted ? "محدودسازی پیام" : "رفع محدودیت"} کاربر ${userName || cleanUserId} در اتاق ${cleanRoomId}`,
    });
    return { ok: true, status: 200, data: { moderation: mod } };
  }

  async _getTeamForumAuthorizedUserIds() {
    const row = await this.db.selectOne("btmo_system_state", { key: "eq.mok_team_forum_access" }).catch(() => null);
    const ids = row?.value?.authorizedUserIds;
    return Array.isArray(ids)
      ? Array.from(new Set(ids.map((x) => String(x || "").trim()).filter(Boolean)))
      : [];
  }

  async _canAccessTeamForum(auth) {
    if (!auth || !auth.ok) return false;
    if (auth.audience === "admin") return true;
    const roleUpper = String(auth.user?.role || "").trim().toUpperCase();
    if (["OWNER", "ADMIN", "ORG_MANAGER", "ORGMANAGER", "AMBASSADOR"].includes(roleUpper)) {
      return true;
    }
    const uid = String(auth.user?.id || auth.user?.userId || "").trim();
    if (!uid) return false;
    const authorized = await this._getTeamForumAuthorizedUserIds();
    return authorized.includes(uid);
  }

  async getTeamForumAccess({ token }) {
    const auth = await this.verifyToken(token);
    if (!auth.ok) return auth;
    const canAccess = await this._canAccessTeamForum(auth);
    const isAdmin = auth.audience === "admin" || ["OWNER", "ADMIN"].includes(String(auth.user?.role || "").toUpperCase());
    return {
      ok: true,
      status: 200,
      data: {
        canAccess,
        roomId: "room_mok_team_forum",
        authorizedUserIds: isAdmin ? await this._getTeamForumAuthorizedUserIds() : [],
      },
    };
  }

  async updateTeamForumAccess({ token, userId = "", grant = true, authorizedUserIds = null }) {
    const auth = await this.requireActiveAdmin(token, { requiredRoles: ["Owner"] });
    if (!auth.ok) return auth;
    let nextIds = await this._getTeamForumAuthorizedUserIds();
    if (Array.isArray(authorizedUserIds)) {
      nextIds = Array.from(new Set(authorizedUserIds.map((x) => String(x || "").trim()).filter(Boolean)));
    } else {
      const cleanUserId = String(userId || "").trim().slice(0, 128);
      if (!cleanUserId) {
        return { ok: false, status: 400, code: "USER_ID_REQUIRED", message: "شناسه کاربر الزامی است." };
      }
      if (grant) {
        if (!nextIds.includes(cleanUserId)) nextIds.push(cleanUserId);
      } else {
        nextIds = nextIds.filter((id) => id !== cleanUserId);
      }
    }
    await this.db.upsertOne(
      "btmo_system_state",
      {
        key: "mok_team_forum_access",
        value: {
          authorizedUserIds: nextIds,
          updatedBy: auth.admin.username,
          updatedAtMs: this.nowFn(),
        },
      },
      "key"
    );
    await this._recordAuditLog({
      actorUsername: auth.admin.username,
      actorRole: auth.admin.role,
      action: "UPDATE_TEAM_FORUM_ACCESS",
      targetType: "team_forum",
      targetId: "room_mok_team_forum",
      summary: userId
        ? `${grant ? "اعطای" : "لغو"} دسترسی تالار هم‌اندیشی و مدیریت MOK برای کاربر ${userId}`
        : `به‌روزرسانی فهرست اعضای مجاز تالار هم‌اندیشی (${nextIds.length} نفر)`,
    });
    return {
      ok: true,
      status: 200,
      data: {
        roomId: "room_mok_team_forum",
        authorizedUserIds: nextIds,
      },
    };
  }

  async canAccessChatRoom({ token, roomId }) {
    const auth = await this.verifyToken(token);
    if (!auth.ok) return auth;
    const cleanRoomId = String(roomId || "").trim().slice(0, 128);
    if (!cleanRoomId) {
      return { ok: false, status: 400, code: "ROOM_REQUIRED", message: "شناسه اتاق گفتگو الزامی است." };
    }
    const actorId = auth.audience === "user" ? auth.user.id : `admin:${auth.admin.username}`;
    const isMgmtActor = auth.audience === "admin" || ["Owner", "Admin"].includes(auth.user?.role);
    const room = await this.db.selectOne("chat_rooms", { id: `eq.${cleanRoomId}` }).catch(() => null);
    const roomType = String(room?.room_type || room?.roomType || "").toUpperCase();
    if (cleanRoomId === "room_mok_management" || roomType === "MANAGEMENT") {
      if (!isMgmtActor) {
        return { ok: false, status: 403, code: "MANAGEMENT_ONLY", message: "دسترسی به چت تیم مدیریت مجاز نیست." };
      }
      return { ok: true, status: 200, data: { roomId: cleanRoomId, isPrivate: true, actorId } };
    }
    if (cleanRoomId === "room_mok_team_forum" || roomType === "TEAM_FORUM") {
      if (!(await this._canAccessTeamForum(auth))) {
        return {
          ok: false,
          status: 403,
          code: "TEAM_FORUM_ONLY",
          message: "تالار هم‌اندیشی و مدیریت MOK منحصراً ویژه اعضای مجاز تیم اجرایی و سفیران است.",
        };
      }
      return { ok: true, status: 200, data: { roomId: cleanRoomId, isPrivate: true, actorId } };
    }
    if (room && (roomType === "GROUP" || roomType === "DIRECT")) {
      const isMember = isMgmtActor || room.created_by === actorId || (Array.isArray(room.member_ids) && room.member_ids.includes(actorId));
      if (!isMember) {
        return { ok: false, status: 403, code: "ROOM_ACCESS_DENIED", message: "شما عضو این گفتگوی خصوصی نیستید." };
      }
      return { ok: true, status: 200, data: { roomId: cleanRoomId, isPrivate: true, actorId } };
    }
    return { ok: true, status: 200, data: { roomId: cleanRoomId, isPrivate: false, actorId } };
  }

  async listChatMessages({ token, roomId, limit = 30, beforeId = "" }) {
    const auth = await this.verifyToken(token);
    if (!auth.ok) return auth;
    const cleanRoomId = String(roomId || "").trim().slice(0, 128);
    if (!cleanRoomId) {
      return { ok: false, status: 400, code: "ROOM_REQUIRED", message: "شناسه اتاق گفتگو الزامی است." };
    }
    const actorId = auth.audience === "user" ? auth.user.id : `admin:${auth.admin.username}`;
    const isMgmtActor = auth.audience === "admin" || ["Owner", "Admin"].includes(auth.user?.role);
    const room = await this.db.selectOne("chat_rooms", { id: `eq.${cleanRoomId}` }).catch(() => null);
    if ((cleanRoomId === "room_mok_management" || room?.room_type === "MANAGEMENT") && !isMgmtActor) {
      return { ok: false, status: 403, code: "MANAGEMENT_ONLY", message: "دسترسی به چت تیم مدیریت مجاز نیست." };
    }
    if ((cleanRoomId === "room_mok_team_forum" || room?.room_type === "TEAM_FORUM") && !(await this._canAccessTeamForum(auth))) {
      return {
        ok: false,
        status: 403,
        code: "TEAM_FORUM_ONLY",
        message: "تالار هم‌اندیشی و مدیریت MOK منحصراً ویژه اعضای مجاز تیم اجرایی و سفیران است.",
      };
    }
    if (room && (room.room_type === "GROUP" || room.room_type === "DIRECT") && !isMgmtActor) {
      const isMember = room.created_by === actorId || (Array.isArray(room.member_ids) && room.member_ids.includes(actorId));
      if (!isMember) {
        return { ok: false, status: 403, code: "ROOM_ACCESS_DENIED", message: "شما عضو این گفتگوی خصوصی نیستید." };
      }
    }
    const [rows, modRow] = await Promise.all([
      this.db.selectAll("chat_messages", { room_id: `eq.${cleanRoomId}`, order: "created_at.asc" }).catch(() => []),
      this.db.selectOne("btmo_system_state", { key: "eq.mok_chat_moderation" }).catch(() => null),
    ]);
    const deletedSet = new Set(Array.isArray(modRow?.value?.deletedMessageIds) ? modRow.value.deletedMessageIds : []);
    const allRoomMsgs = (Array.isArray(rows) ? rows : []).filter((m) => !deletedSet.has(m.id));
    const safeLimit = Math.max(1, Math.min(100, Number(limit) || 30));
    let endIdx = allRoomMsgs.length;
    const cleanBeforeId = String(beforeId || "").trim();
    if (cleanBeforeId) {
      const foundIdx = allRoomMsgs.findIndex((m) => m.id === cleanBeforeId);
      if (foundIdx >= 0) endIdx = foundIdx;
    }
    const startIdx = Math.max(0, endIdx - safeLimit);
    const page = allRoomMsgs.slice(startIdx, endIdx);
    return {
      ok: true,
      status: 200,
      data: {
        roomId: cleanRoomId,
        messages: page,
        hasMore: startIdx > 0,
        nextBeforeId: page.length > 0 ? page[0].id : "",
      },
    };
  }

  async getAdminChatOversight({ token }) {
    const auth = await this.requireActiveAdmin(token);
    if (!auth.ok) return auth;
    const [rooms, reports, modRow, presence, teamForumIds] = await Promise.all([
      this.db.selectAll("chat_rooms", {}).catch(() => []),
      this.db.selectAll("chat_reports", {}).catch(() => []),
      this.db.selectOne("btmo_system_state", { key: "eq.mok_chat_moderation" }).catch(() => null),
      this.getOnlinePresence({}),
      this._getTeamForumAuthorizedUserIds(),
    ]);
    return {
      ok: true,
      status: 200,
      data: {
        rooms: Array.isArray(rooms) ? rooms : [],
        reports: Array.isArray(reports) ? reports : [],
        moderation: modRow?.value || { disabledRoomIds: [], bans: [], deletedMessageIds: [], messageReactions: {} },
        onlineUsers: presence.data?.users || [],
        teamForumAuthorizedUserIds: teamForumIds,
      },
    };
  }

  // --- SECTION 2: PASSWORDLESS IDENTITY-BASED ACCOUNT RECOVERY ---

  async verifyIdentityRecovery({
    phone,
    nationalId,
    newPassword = "",
    confirmPassword = "",
    stepUpFullName = "",
    deviceHint = "",
    clientIp = "unknown",
  }) {
    const adapter = {
      getAttemptState: async (key) => {
        const row = await this.db.selectOne("recovery_attempts", { attempt_key: `eq.${key}` }).catch(() => null);
        if (row) {
          return {
            failedCount: Number(row.failed_count || 0),
            suspiciousScore: Number(row.suspicious_score || 0),
            lockedUntilMs: Number(row.locked_until_ms || 0),
            lastAttemptMs: Number(row.last_attempt_ms || 0),
          };
        }
        const mem = this.attempts.get(key);
        return mem || { failedCount: 0, suspiciousScore: 0, lockedUntilMs: 0, lastAttemptMs: 0 };
      },
      saveAttemptState: async (key, state) => {
        this.attempts.set(key, state);
        await this.db.upsertOne(
          "recovery_attempts",
          {
            id: `ra_${crypto.createHash("sha256").update(key).digest("hex").slice(0, 20)}`,
            attempt_key: key,
            phone_hash: String(state.phoneHash || ""),
            client_ip: String(state.clientIp || ""),
            failed_count: Number(state.failedCount || 0),
            suspicious_score: Number(state.suspiciousScore || 0),
            locked_until_ms: Number(state.lockedUntilMs || 0),
            last_attempt_ms: Number(state.lastAttemptMs || 0),
            updated_at: new Date(this.nowFn()).toISOString(),
          },
          "attempt_key"
        ).catch(() => null);
      },
      clearAttemptState: async (key) => {
        this.attempts.delete(key);
        await this.db.deleteWhere("recovery_attempts", { attempt_key: `eq.${key}` }).catch(() => null);
      },
      findUserByPhone: async (normalizedPhone) =>
        this.db.selectOne("btmo_users", { phone: `eq.${normalizedPhone}` }).catch(() => null),
      extractNationalId: (user) =>
        String(user.national_id || user.profile_meta?.nationalId || user.profile_meta?.national_id || "").trim(),
      isUserRevoked: (user) => Boolean(user.is_revoked),
      getUserId: (user) => user.id,
      getUserFullName: (user) => user.full_name || "",
      getUserFirstName: (user) => user.first_name || "",
      getUserLastName: (user) => user.last_name || "",
      updateRecoveredPassword: async (user, passwordHash) => {
        await this.db.updateWhere(
          "btmo_user_credentials",
          { user_id: `eq.${user.id}` },
          { password_hash: passwordHash, updated_at: new Date(this.nowFn()).toISOString() }
        ).catch(() => null);
        return user;
      },
      buildRestoredSessionBundle: async (user) => {
        const creds = await this.db.selectOne("btmo_user_credentials", { user_id: `eq.${user.id}` }).catch(() => null);
        const phoneVerified = Boolean(user.phone_verified ?? user.phoneVerified);
        const effectiveRole = (["Owner", "Admin"].includes(user.role) && !phoneVerified)
          ? "USER"
          : (user.role || "USER");
        const token = this._issueToken({
          subject: user.phone,
          audience: "user",
          role: effectiveRole,
          tokenVersion: creds?.token_version || 1,
          userId: user.id,
        });
        const supabaseJwt = this._issueSupabaseRlsJwt({
          actorId: user.id,
          btmoRole: effectiveRole,
          managedOrgId: user.managed_organization_id || "",
        });
        const photos = await this._loadUserProfilePhotos(user.id);
        const session = this._formatUserSessionResponse(user, token, supabaseJwt, null, photos);
        // Never leak national ID in recovery responses
        session.nationalId = "";

        const [orgMemberships, secMemberships, userRequests, spaceRow] = await Promise.all([
          this.db.selectAll("user_organization_memberships", { user_id: `eq.${user.id}` }).catch(() => []),
          this.db.selectAll("section_memberships", { user_id: `eq.${user.id}` }).catch(() => []),
          this.db.selectAll("user_requests", { user_id: `eq.${user.id}` }).catch(() => []),
          this.db.selectOne("btmo_system_state", { key: "eq.mok_space_memberships" }).catch(() => null),
        ]);

        const restoredSectionMemberships = (Array.isArray(secMemberships) ? secMemberships : [])
          .map((m) => formatSectionMembershipRecord(m));
        const spaceItems = Array.isArray(spaceRow?.value?.items) ? spaceRow.value.items : [];
        const restoredSpaceMemberships = spaceItems.filter(
          (m) => m.userId === user.id || (user.phone && m.phone === user.phone)
        );
        return {
          ...session,
          session,
          restoredMemberships: Array.isArray(orgMemberships) ? orgMemberships : [],
          restoredSectionMemberships,
          restoredSpaceMemberships,
          restoredRequests: Array.isArray(userRequests) ? userRequests : [],
        };
      },
      recordRecoveryAudit: async ({ userId, phone: p, eventType, clientIp: ip, deviceHint: dh, details }) => {
        const cleanDetails = stripSensitiveIdentityFields(details || {});
        await this.db.insertOne("recovery_audit_logs", {
          id: `recaudit_${crypto.randomBytes(6).toString("hex")}`,
          user_id: String(userId || ""),
          phone: String(p || ""),
          event_type: String(eventType || "VERIFY_FAILED"),
          client_ip: String(ip || ""),
          device_hint: String(dh || "").slice(0, 120),
          details: cleanDetails,
          created_at: new Date(this.nowFn()).toISOString(),
        }).catch(() => null);
        await this._recordAuditLog({
          actorUsername: p || userId || "anonymous",
          actorRole: "RECOVERY",
          action: `RECOVERY_${eventType}`,
          targetType: "btmo_users",
          targetId: userId || p || "",
          summary: `عملیات بازیابی حساب (${eventType}) برای ${p || userId || "کاربر"}`,
          metadata: cleanDetails,
        });
      },
    };

    return verifyIdentityRecoveryFlow({
      adapter,
      normalizePhoneFn: normalizePhone,
      isStrictMobileFn: isStrictIranianMobile,
      isValidNationalIdFn: isValidNationalId,
      hashPasswordFn: hashPassword,
      phone,
      nationalId,
      newPassword,
      confirmPassword,
      stepUpFullName,
      deviceHint,
      clientIp,
      nowMs: this.nowFn(),
    });
  }

  _formatIdentityChangeRow(row) {
    if (!row) return null;
    const full = String(row.claimed_full_name || row.claimedFullName || "").trim();
    const parts = full.split(/\s+/);
    return stripSensitiveIdentityFields({
      id: row.id,
      userId: row.resolved_user_id || row.resolvedUserId || row.userId || "",
      oldPhone: row.current_phone || row.oldPhone || "",
      newPhone: row.new_phone || row.newPhone || "",
      claimedFullName: full,
      requestedFirstName: parts[0] || "",
      requestedLastName: parts.slice(1).join(" ") || "",
      reason: row.reason || "",
      evidenceNote: row.evidence_note || row.evidenceNote || "",
      status: String(row.status || "PENDING").toUpperCase(),
      reviewedBy: row.reviewed_by || row.reviewedBy || "",
      adminNote: row.admin_note || row.adminNote || "",
      reviewedAt: row.reviewed_at || row.reviewedAt || "",
      createdAt: row.created_at || row.createdAt || "",
      updatedAt: row.updated_at || row.updatedAt || "",
    });
  }

  async submitIdentityChangeRequest({
    oldPhone = "",
    newPhone,
    firstName,
    lastName,
    nationalId,
    reason = "",
    note = "",
    clientIp = "unknown",
  }) {
    const cleanNewPhone = isStrictIranianMobile(newPhone);
    if (!cleanNewPhone) {
      return { ok: false, status: 400, code: "INVALID_NEW_PHONE", message: "شماره موبایل جدید معتبر وارد کنید." };
    }
    const cleanOldPhone = normalizePhone(oldPhone) || String(oldPhone || "").trim() || cleanNewPhone;
    const fName = String(firstName || "").trim();
    const lName = String(lastName || "").trim();
    if (fName.length < 2 || lName.length < 2) {
      return { ok: false, status: 400, code: "INVALID_NAME", message: "نام و نام خانوادگی معتبر وارد کنید." };
    }
    const nidCheck = isValidNationalId(nationalId, { required: true });
    if (!nidCheck.valid) {
      return { ok: false, status: 400, code: "INVALID_NATIONAL_ID", message: "کد ملی ۱۰ رقمی معتبر وارد کنید." };
    }

    const matchedByOld = await this.db.selectOne("btmo_users", { phone: `eq.${cleanOldPhone}` }).catch(() => null);
    const matchedByNid = matchedByOld ? null : await this._findUserByNationalId(nidCheck.normalized);
    const targetUser = matchedByOld || matchedByNid || null;
    const nowIso = new Date(this.nowFn()).toISOString();
    const cleanReason = String(reason || "تغییر شماره یا اطلاعات هویتی").trim();
    const paddedReason = cleanReason.length >= 5 ? cleanReason.slice(0, 2000) : "تغییر شماره موبایل یا مشخصات هویتی";

    const row = await this.db.insertOne("identity_change_requests", {
      id: `idchg_${crypto.randomBytes(6).toString("hex")}`,
      current_phone: (matchedByOld ? cleanOldPhone : targetUser?.phone) || cleanOldPhone,
      new_phone: cleanNewPhone,
      claimed_full_name: `${fName} ${lName}`.trim().slice(0, 160),
      reason: paddedReason,
      evidence_note: String(note || "").trim().slice(0, 1000),
      status: "PENDING",
      resolved_user_id: targetUser?.id || "",
      reviewed_by: "",
      reviewed_at: null,
      admin_note: "",
      created_at: nowIso,
      updated_at: nowIso,
    });

    await this.db.insertOne("recovery_audit_logs", {
      id: `recaudit_${crypto.randomBytes(6).toString("hex")}`,
      user_id: targetUser?.id || "",
      phone: cleanNewPhone,
      event_type: "IDENTITY_CHANGE_REQUESTED",
      client_ip: String(clientIp || ""),
      device_hint: "",
      details: { requestId: row.id, matchedExistingUser: Boolean(targetUser) },
      created_at: nowIso,
    }).catch(() => null);

    return {
      ok: true,
      status: 201,
      data: {
        ...this._formatIdentityChangeRow(row),
        message: "درخواست بازیابی با اطلاعات هویتی جدید ثبت شد و پس از بررسی مدیر تأیید خواهد شد.",
      },
    };
  }

  async listIdentityChangeRequests({ token, status = "" }) {
    const auth = await this.requireActiveAdmin(token, { requiredPermission: "USERS" });
    if (!auth.ok) return auth;
    const cleanStatus = String(status || "").trim().toUpperCase();
    const rows = await this.db.selectAll("identity_change_requests", { order: "created_at.desc" }).catch(() => []);
    const items = (Array.isArray(rows) ? rows : [])
      .filter((r) => !cleanStatus || String(r.status || "").toUpperCase() === cleanStatus)
      .map((r) => this._formatIdentityChangeRow(r));
    return { ok: true, status: 200, data: { requests: items } };
  }

  async reviewIdentityChangeRequest({ token, requestId, status, adminNote = "" }) {
    const auth = await this.requireActiveAdmin(token, { requiredPermission: "USERS" });
    if (!auth.ok) return auth;
    const rawStatus = String(status || "").trim().toUpperCase();
    const dbStatus = rawStatus === "REVIEWING" ? "NEEDS_VERIFICATION" : rawStatus;
    if (!["APPROVED", "REJECTED", "NEEDS_VERIFICATION"].includes(dbStatus)) {
      return { ok: false, status: 400, code: "INVALID_STATUS", message: "وضعیت بررسی معتبر نیست." };
    }
    const existing = await this.db.selectOne("identity_change_requests", { id: `eq.${String(requestId || "").trim()}` });
    if (!existing) {
      return { ok: false, status: 404, code: "NOT_FOUND", message: "درخواست تغییر هویت یافت نشد." };
    }

    const nowIso = new Date(this.nowFn()).toISOString();
    const cleanNote = String(adminNote || "").trim().slice(0, 1000);

    if (dbStatus === "APPROVED") {
      const targetUser =
        (existing.resolved_user_id && (await this._findUser(existing.resolved_user_id))) ||
        (existing.current_phone && (await this.db.selectOne("btmo_users", { phone: `eq.${existing.current_phone}` }).catch(() => null))) ||
        null;
      if (targetUser) {
        const clash = await this.db.selectOne("btmo_users", { phone: `eq.${existing.new_phone}` }).catch(() => null);
        if (clash && clash.id !== targetUser.id) {
          return { ok: false, status: 409, code: "DUPLICATE_PHONE", message: "شماره موبایل جدید به حساب دیگری تعلق دارد." };
        }
        const parts = String(existing.claimed_full_name || "").trim().split(/\s+/);
        const fName = parts[0] || targetUser.first_name;
        const lName = parts.slice(1).join(" ") || targetUser.last_name;
        await this.db.updateWhere(
          "btmo_users",
          { id: `eq.${targetUser.id}` },
          {
            phone: existing.new_phone,
            first_name: fName,
            last_name: lName,
            full_name: `${fName} ${lName}`.trim(),
            updated_at: nowIso,
          }
        );
      }
    }

    const updatedRows = await this.db.updateWhere(
      "identity_change_requests",
      { id: `eq.${existing.id}` },
      {
        status: dbStatus,
        reviewed_by: auth.admin.username,
        reviewed_at: nowIso,
        admin_note: cleanNote,
        updated_at: nowIso,
      }
    );
    const updated = (Array.isArray(updatedRows) && updatedRows[0]) || {
      ...existing,
      status: dbStatus,
      reviewed_by: auth.admin.username,
      reviewed_at: nowIso,
      admin_note: cleanNote,
      updated_at: nowIso,
    };

    if (dbStatus === "APPROVED" || dbStatus === "REJECTED") {
      await this.db.insertOne("recovery_audit_logs", {
        id: `recaudit_${crypto.randomBytes(6).toString("hex")}`,
        user_id: existing.resolved_user_id || "",
        phone: existing.new_phone,
        event_type: dbStatus === "APPROVED" ? "IDENTITY_CHANGE_APPROVED" : "IDENTITY_CHANGE_REJECTED",
        client_ip: "",
        device_hint: auth.admin.username,
        details: { requestId: existing.id },
        created_at: nowIso,
      }).catch(() => null);
    }

    await this._recordAuditLog({
      actorUsername: auth.admin.username,
      actorRole: auth.admin.role,
      action: `IDENTITY_CHANGE_${dbStatus}`,
      targetType: "identity_change_requests",
      targetId: existing.id,
      summary: `${dbStatus === "APPROVED" ? "تأیید" : "بررسی"} درخواست بازیابی هویت ${existing.new_phone}`,
    });
    return {
      ok: true,
      status: 200,
      data: this._formatIdentityChangeRow(updated),
    };
  }

  async listRecoveryAuditLogs({ token, limit = 100 }) {
    const auth = await this.requireActiveAdmin(token, { requiredPermission: "USERS" });
    if (!auth.ok) return auth;
    const safeLimit = Math.max(1, Math.min(300, Number(limit) || 100));
    const rows = await this.db.selectAll("recovery_audit_logs", { order: "created_at.desc", limit: String(safeLimit) }).catch(() => []);
    const logs = (Array.isArray(rows) ? rows : []).map((r) =>
      stripSensitiveIdentityFields({
        id: r.id,
        userId: r.user_id || r.userId || "",
        phone: r.phone || "",
        eventType: r.event_type || r.eventType || "",
        clientIp: r.client_ip || r.clientIp || "",
        deviceHint: r.device_hint || r.deviceHint || "",
        details: r.details || {},
        createdAt: r.created_at || r.createdAt || "",
      })
    );
    return { ok: true, status: 200, data: { logs } };
  }

  // --- SECTION 3: INDEPENDENT SECTION MEMBERSHIP APPROVAL SYSTEM ---

  async _syncSectionToLegacySpaces(record, actorUsername = "system") {
    const cleanType = normalizeSectionType(record.section_type ?? record.sectionType);
    const cleanStatus = normalizeSectionStatus(record.status);
    const sectionId = String(record.section_id ?? record.sectionId ?? "").trim();
    const userId = String(record.user_id ?? record.userId ?? "").trim();
    const nowMs = this.nowFn();
    const nowIso = new Date(nowMs).toISOString();
    const user = await this._findUser(userId);
    const userPhone = user?.phone || "";
    const userName = user?.full_name || "";

    if (cleanType === "HOUSE" || cleanType === "CLUB") {
      const existingRow = await this.db.selectOne("btmo_system_state", { key: "eq.mok_space_memberships" }).catch(() => null);
      const existingVal = existingRow?.value || { items: [] };
      const items = Array.isArray(existingVal.items) ? [...existingVal.items] : [];
      const idx = items.findIndex(
        (m) =>
          String(m?.targetType || "").toUpperCase() === cleanType &&
          String(m?.targetId || "").trim() === sectionId &&
          (m.userId === userId || (userPhone && m.phone === userPhone))
      );
      const legacyStatus =
        cleanStatus === "ACTIVE"
          ? "ACTIVE"
          : cleanStatus === "SUSPENDED"
            ? "SUSPENDED"
            : cleanStatus === "REJECTED"
              ? "REJECTED"
              : cleanStatus === "REVOKED"
                ? "REVOKED"
                : "PENDING";
      const nextEntry = {
        ...(idx >= 0 ? items[idx] : {}),
        id: idx >= 0 ? items[idx].id : `sm_sync_${record.id}`,
        userId,
        userName,
        phone: userPhone,
        targetType: cleanType,
        targetId: sectionId,
        targetTitle: record.section_title || record.sectionTitle || sectionId,
        status: legacyStatus,
        expiresAtEpochMs: cleanStatus === "ACTIVE" ? nowMs + 365 * 24 * 60 * 60 * 1000 : 0,
        updatedBy: actorUsername,
        updatedAtEpochMs: nowMs,
      };
      if (idx >= 0) items[idx] = nextEntry;
      else items.push(nextEntry);
      await this.db.upsertOne(
        "btmo_system_state",
        { key: "mok_space_memberships", value: { ...existingVal, items, updatedAtMs: nowMs } },
        "key"
      ).catch(() => null);
    } else if (cleanType === "ORGANIZATION") {
      const legacyOrgStatus =
        cleanStatus === "ACTIVE"
          ? "APPROVED"
          : cleanStatus === "SUSPENDED"
            ? "SUSPENDED"
            : cleanStatus === "REJECTED" || cleanStatus === "REVOKED"
              ? "REJECTED"
              : "PENDING";
      await this.db.updateWhere(
        "user_organization_memberships",
        { user_id: `eq.${userId}`, organization_id: `eq.${sectionId}` },
        {
          status: legacyOrgStatus,
          reviewed_by: actorUsername,
          reviewed_at: nowIso,
          updated_at: nowIso,
        }
      ).catch(() => null);
    }
  }

  async listSectionMemberships({ token, sectionType = "", sectionId = "", status = "" }) {
    const auth = await this.verifyToken(token);
    if (!auth.ok) return auth;
    const filterType = sectionType ? normalizeSectionType(sectionType) : "";
    const filterId = String(sectionId || "").trim();
    const filterStatus = status ? normalizeSectionStatus(status) : "";

    const isAdmin = auth.audience === "admin";
    if (isAdmin && filterType && filterId && !canAdminManageSection(auth, filterType, filterId)) {
      return { ok: false, status: 403, code: "SECTION_FORBIDDEN", message: "شما مجوز مدیریت این بخش را ندارید." };
    }

    const filters = { order: "updated_at.desc" };
    if (!isAdmin) filters.user_id = `eq.${auth.user.id}`;
    if (filterType) filters.section_type = `eq.${filterType}`;
    if (filterId) filters.section_id = `eq.${filterId}`;
    if (filterStatus) filters.status = `eq.${filterStatus}`;

    const [rows, users] = await Promise.all([
      this.db.selectAll("section_memberships", filters).catch(() => []),
      this.db.selectAll("btmo_users", {}, "id,full_name,phone").catch(() => []),
    ]);
    const userMap = new Map((Array.isArray(users) ? users : []).map((u) => [u.id, u]));
    let list = (Array.isArray(rows) ? rows : []).map((r) => formatSectionMembershipRecord(r, userMap));
    if (isAdmin && auth.admin?.role === "Org Manager") {
      list = list.filter((m) => canAdminManageSection(auth, m.sectionType, m.sectionId));
    }

    return {
      ok: true,
      status: 200,
      data: partitionSectionMemberships(list),
    };
  }

  async requestSectionMembership({
    token,
    sectionType,
    sectionId,
    sectionTitle = "",
    trackKey = "PUBLIC",
    subUnit = "",
    requestNote = "",
  }) {
    const auth = await this.verifyToken(token);
    if (!auth.ok) return auth;
    if (!auth.user) {
      return { ok: false, status: 403, code: "USER_ACCOUNT_REQUIRED", message: "ثبت درخواست عضویت تنها با حساب کاربری امکان‌پذیر است." };
    }
    const cleanType = normalizeSectionType(sectionType);
    if (!cleanType) {
      return { ok: false, status: 400, code: "INVALID_SECTION_TYPE", message: "نوع بخش معتبر نیست." };
    }
    const cleanId = String(sectionId || "").trim().slice(0, 128);
    if (!cleanId) {
      return { ok: false, status: 400, code: "SECTION_ID_REQUIRED", message: "شناسه بخش الزامی است." };
    }

    const uid = auth.user.id;
    const nowIso = new Date(this.nowFn()).toISOString();
    const cleanTitle = String(sectionTitle || cleanId).trim().slice(0, 200);
    const cleanNote = String(requestNote || "").trim().slice(0, 1000);
    const cleanTrack = String(trackKey || "PUBLIC").trim().toUpperCase().slice(0, 40);
    const cleanSubUnit = String(subUnit || "").trim().slice(0, 120);

    const existing = await this.db.selectOne("section_memberships", {
      user_id: `eq.${uid}`,
      section_type: `eq.${cleanType}`,
      section_id: `eq.${cleanId}`,
    }).catch(() => null);

    if (existing) {
      const curStatus = normalizeSectionStatus(existing.status);
      if (curStatus === "SUSPENDED" || curStatus === "REVOKED") {
        return {
          ok: false,
          status: 403,
          code: "MEMBERSHIP_RESTRICTED",
          message: "عضویت شما در این بخش معلق یا لغو شده است. برای رفع محدودیت با مدیر بخش تماس بگیرید.",
        };
      }
      if (curStatus === "ACTIVE") {
        return { ok: true, status: 200, data: formatSectionMembershipRecord(existing) };
      }
      const patch = {
        status: "PENDING",
        updated_at: nowIso,
      };
      if (cleanNote) patch.request_note = cleanNote;
      if (cleanTitle) patch.section_title = cleanTitle;
      const updatedRows = await this.db.updateWhere("section_memberships", { id: `eq.${existing.id}` }, patch);
      const updated = (Array.isArray(updatedRows) && updatedRows[0]) || { ...existing, ...patch };
      await this._syncSectionToLegacySpaces(updated, auth.user.phone);
      return {
        ok: true,
        status: 200,
        data: formatSectionMembershipRecord({
          ...updated,
          user_name: auth.user.full_name || "",
          user_phone: auth.user.phone || "",
        }),
      };
    }

    const inserted = await this.db.insertOne("section_memberships", {
      id: `sm_${crypto.randomBytes(6).toString("hex")}`,
      user_id: uid,
      section_type: cleanType,
      section_id: cleanId,
      section_title: cleanTitle,
      track_key: cleanTrack,
      sub_unit: cleanSubUnit,
      status: "PENDING",
      request_note: cleanNote,
      admin_note: "",
      reviewed_by: "",
      reviewed_at: null,
      created_at: nowIso,
      updated_at: nowIso,
    });

    await this.db.insertOne("section_membership_audit_logs", {
      id: `smaudit_${crypto.randomBytes(6).toString("hex")}`,
      membership_id: inserted.id,
      user_id: uid,
      section_type: cleanType,
      section_id: cleanId,
      actor_username: auth.user.phone || uid,
      actor_role: auth.user.role || "USER",
      action: "REQUEST",
      previous_status: "",
      new_status: "PENDING",
      note: cleanNote,
      created_at: nowIso,
    }).catch(() => null);

    await this._syncSectionToLegacySpaces(inserted, auth.user.phone);
    return {
      ok: true,
      status: 201,
      data: formatSectionMembershipRecord({
        ...inserted,
        user_name: auth.user.full_name || "",
        user_phone: auth.user.phone || "",
      }),
    };
  }

  async updateSectionMembershipAction({ token, membershipId, action, adminNote = "" }) {
    const auth = await this.requireActiveAdmin(token, { allowWhenPasswordChangeRequired: false });
    if (!auth.ok) return auth;
    const existing = await this.db.selectOne("section_memberships", { id: `eq.${String(membershipId || "").trim()}` });
    if (!existing) {
      return { ok: false, status: 404, code: "NOT_FOUND", message: "درخواست یا عضویت بخش یافت نشد." };
    }
    if (!canAdminManageSection(auth, existing.section_type, existing.section_id)) {
      return { ok: false, status: 403, code: "SECTION_FORBIDDEN", message: "شما مجوز مدیریت این بخش را ندارید." };
    }

    const prevStatus = normalizeSectionStatus(existing.status) || "PENDING";
    const transition = mapActionToStatus(action, prevStatus);
    if (!transition.ok) {
      return { ok: false, status: 400, code: "INVALID_ACTION", message: transition.message };
    }

    const nowIso = new Date(this.nowFn()).toISOString();
    const cleanNote = String(adminNote || "").trim().slice(0, 1000);
    const patch = {
      status: transition.status,
      reviewed_by: auth.admin.username,
      reviewed_at: nowIso,
      updated_at: nowIso,
    };
    if (cleanNote) patch.admin_note = cleanNote;

    const updatedRows = await this.db.updateWhere("section_memberships", { id: `eq.${existing.id}` }, patch);
    const updated = (Array.isArray(updatedRows) && updatedRows[0]) || { ...existing, ...patch };
    const ownerUser = await this._findUser(updated.user_id);

    const auditEntry = buildSectionAuditEntry({
      membershipId: updated.id,
      userId: updated.user_id,
      sectionType: updated.section_type,
      sectionId: updated.section_id,
      actorUsername: auth.admin.username,
      actorRole: auth.admin.role,
      action: transition.action,
      previousStatus: prevStatus,
      newStatus: transition.status,
      note: cleanNote,
      nowIso,
    });
    await this.db.insertOne("section_membership_audit_logs", {
      id: auditEntry.id,
      membership_id: auditEntry.membershipId,
      user_id: auditEntry.userId,
      section_type: auditEntry.sectionType,
      section_id: auditEntry.sectionId,
      actor_username: auditEntry.actorUsername,
      actor_role: auditEntry.actorRole,
      action: auditEntry.action,
      previous_status: auditEntry.previousStatus,
      new_status: auditEntry.newStatus,
      note: auditEntry.note,
      created_at: nowIso,
    }).catch(() => null);

    await this._syncSectionToLegacySpaces(updated, auth.admin.username);
    await this._recordAuditLog({
      actorUsername: auth.admin.username,
      actorRole: auth.admin.role,
      action: `SECTION_MEMBERSHIP_${transition.action}`,
      targetType: `section:${updated.section_type}`,
      targetId: updated.section_id,
      summary: `${transition.action} عضویت ${ownerUser?.full_name || updated.user_id} در ${updated.section_type}:${updated.section_title || updated.section_id}`,
    });

    return {
      ok: true,
      status: 200,
      data: {
        membership: formatSectionMembershipRecord({
          ...updated,
          user_name: ownerUser?.full_name || "",
          user_phone: ownerUser?.phone || "",
        }),
        auditEntry,
      },
    };
  }

  async listSectionMembershipAuditLogs({ token, sectionType = "", sectionId = "", limit = 100 }) {
    const auth = await this.requireActiveAdmin(token);
    if (!auth.ok) return auth;
    const filterType = sectionType ? normalizeSectionType(sectionType) : "";
    const filterId = String(sectionId || "").trim();
    if (filterType && filterId && !canAdminManageSection(auth, filterType, filterId)) {
      return { ok: false, status: 403, code: "SECTION_FORBIDDEN", message: "دسترسی به تاریخچه این بخش مجاز نیست." };
    }
    const safeLimit = Math.max(1, Math.min(300, Number(limit) || 100));
    const filters = { order: "created_at.desc", limit: String(safeLimit) };
    if (filterType) filters.section_type = `eq.${filterType}`;
    if (filterId) filters.section_id = `eq.${filterId}`;
    const rows = await this.db.selectAll("section_membership_audit_logs", filters).catch(() => []);
    let logs = (Array.isArray(rows) ? rows : []).map((l) => ({
      id: l.id,
      membershipId: l.membership_id || l.membershipId || "",
      userId: l.user_id || l.userId || "",
      sectionType: l.section_type || l.sectionType || "",
      sectionId: l.section_id || l.sectionId || "",
      actorUsername: l.actor_username || l.actorUsername || "",
      actorRole: l.actor_role || l.actorRole || "",
      action: l.action || "",
      previousStatus: l.previous_status || l.previousStatus || "",
      newStatus: l.new_status || l.newStatus || "",
      note: l.note || "",
      createdAt: l.created_at || l.createdAt || "",
    }));
    if (auth.admin?.role === "Org Manager") {
      logs = logs.filter((l) => canAdminManageSection(auth, l.sectionType, l.sectionId));
    }
    return { ok: true, status: 200, data: { logs } };
  }

  // --- SECTION 4: LIVE AUDIO CONFERENCE ROOMS (WEBRTC + SFU) ---

  setAudioRoomBroadcaster(fn) {
    this._audioRoomBroadcaster = typeof fn === "function" ? fn : null;
  }

  _emitAudioRoomEvent(roomId, event) {
    if (typeof this._audioRoomBroadcaster === "function") {
      try {
        this._audioRoomBroadcaster(roomId, event);
      } catch {
        // ignore
      }
    }
  }

  async getAudioRoomIceConfig({ token }) {
    const auth = await this.verifyToken(token);
    if (!auth.ok) return auth;
    return {
      ok: true,
      status: 200,
      data: {
        iceServers: resolveIceServersFromEnv(process.env),
      },
    };
  }

  async listAudioRooms({ token, sectionType = "", sectionId = "", includeEnded = false }) {
    const auth = await this.verifyToken(token);
    if (!auth.ok) return auth;
    const actor = buildActorInfo(auth);
    const filterType = sectionType ? normalizeSectionType(sectionType) : "";
    const filterId = String(sectionId || "").trim();
    const filters = { order: "created_at.desc" };
    if (filterType) filters.section_type = `eq.${filterType}`;
    if (filterId) filters.section_id = `eq.${filterId}`;
    const [rooms, allParticipants] = await Promise.all([
      this.db.selectAll("audio_rooms", filters).catch(() => []),
      this.db.selectAll("audio_room_participants", {}).catch(() => []),
    ]);
    const filtered = (Array.isArray(rooms) ? rooms : []).filter((r) => {
      if (!includeEnded && String(r.status || "ACTIVE").toUpperCase() === "ENDED") return false;
      const access = String(r.access_level || r.accessLevel || "PUBLIC").toUpperCase();
      if (access === "ADMINISTRATIVE" && !canManageAudioRoom(actor, formatAudioRoom(r, []))) {
        return false;
      }
      return true;
    });
    const partArr = Array.isArray(allParticipants) ? allParticipants : [];
    const formatted = filtered.map((r) =>
      formatAudioRoom(r, partArr.filter((p) => (p.room_id || p.roomId) === r.id))
    );
    return { ok: true, status: 200, data: { rooms: formatted } };
  }

  async getAudioRoomDetails({ token, roomId }) {
    const auth = await this.verifyToken(token);
    if (!auth.ok) return auth;
    const cleanRoomId = String(roomId || "").trim();
    const room = await this.db.selectOne("audio_rooms", { id: `eq.${cleanRoomId}` }).catch(() => null);
    if (!room) {
      return { ok: false, status: 404, code: "ROOM_NOT_FOUND", message: "اتاق کنفرانس صوتی یافت نشد." };
    }
    const actor = buildActorInfo(auth);
    const baseRoom = formatAudioRoom(room, []);
    if (baseRoom.status === "ACTIVE") {
      const [secMems, orgMems] = await Promise.all([
        this.db.selectAll("section_memberships", { user_id: `eq.${actor.userId}` }).catch(() => []),
        this.db.selectAll("user_organization_memberships", { user_id: `eq.${actor.userId}` }).catch(() => []),
      ]);
      const check = evaluateRoomJoinAuthorization({
        actor,
        room: baseRoom,
        sectionMemberships: secMems,
        legacyOrgMemberships: orgMems,
      });
      if (!check.ok) return check;
    }
    const participants = await this.db.selectAll("audio_room_participants", { room_id: `eq.${room.id}` }).catch(() => []);
    return {
      ok: true,
      status: 200,
      data: { room: formatAudioRoom(room, participants) },
    };
  }

  async createAudioRoom({
    token,
    title,
    description = "",
    sectionType = "HALL",
    sectionId = "",
    sectionTitle = "",
    accessLevel = "PUBLIC",
  }) {
    const auth = await this.verifyToken(token);
    if (!auth.ok) return auth;
    const actor = buildActorInfo(auth);
    if (!actor || !actor.isAdmin) {
      return {
        ok: false,
        status: 403,
        code: "FORBIDDEN",
        message: "فقط مالک یا مدیران مجاز امکان ایجاد اتاق کنفرانس صوتی زنده را دارند.",
      };
    }
    const cleanType = normalizeSectionType(sectionType) || "GENERAL";
    const cleanId = String(sectionId || "").trim().slice(0, 128);
    if (auth.audience === "admin" && cleanType && cleanId && !canAdminManageSection(auth, cleanType, cleanId)) {
      return { ok: false, status: 403, code: "SECTION_FORBIDDEN", message: "شما مدیر مجاز این بخش نیستید." };
    }
    const cleanTitle = String(title || "").trim().slice(0, 180);
    if (cleanTitle.length < 2) {
      return { ok: false, status: 400, code: "INVALID_TITLE", message: "عنوان اتاق کنفرانس صوتی معتبر وارد کنید." };
    }
    const cleanAccess = AUDIO_ROOM_ACCESS_LEVELS.includes(String(accessLevel || "").trim().toUpperCase())
      ? String(accessLevel || "").trim().toUpperCase()
      : "PUBLIC";
    const nowIso = new Date(this.nowFn()).toISOString();
    const roomId = `aroom_${crypto.randomBytes(6).toString("hex")}`;

    const room = await this.db.insertOne("audio_rooms", {
      id: roomId,
      title: cleanTitle,
      description: String(description || "").trim().slice(0, 1000),
      section_type: cleanType,
      section_id: cleanId,
      section_title: String(sectionTitle || cleanId).trim().slice(0, 200),
      access_level: cleanAccess,
      status: "ACTIVE",
      owner_user_id: actor.userId,
      owner_name: actor.displayName,
      sfu_room_name: roomId,
      created_at: nowIso,
      ended_at: null,
      updated_at: nowIso,
    });

    const ownerParticipant = await this.db.insertOne("audio_room_participants", {
      id: `ap_${crypto.randomBytes(6).toString("hex")}`,
      room_id: roomId,
      user_id: actor.userId,
      display_name: actor.displayName,
      user_role: actor.userRole,
      room_role: "OWNER",
      can_speak: true,
      is_mic_on: false,
      is_server_muted: false,
      hand_raised: false,
      hand_raised_at: null,
      is_kicked: false,
      connection_state: "CONNECTED",
      joined_at: nowIso,
      updated_at: nowIso,
    });

    await this._recordAuditLog({
      actorUsername: actor.userId,
      actorRole: actor.userRole,
      action: "CREATE_AUDIO_ROOM",
      targetType: `audio_room:${cleanType}`,
      targetId: roomId,
      summary: `ایجاد اتاق کنفرانس صوتی «${cleanTitle}» (${cleanAccess})`,
    });

    const formattedRoom = formatAudioRoom(room, [ownerParticipant]);
    const formattedParticipant = formatAudioParticipant(ownerParticipant);
    return {
      ok: true,
      status: 201,
      data: {
        room: formattedRoom,
        participant: formattedParticipant,
        sfu: buildSfuSessionCredentials({ room: formattedRoom, participant: formattedParticipant, tokenSecret: this.tokenSecret, nowMs: this.nowFn() }),
      },
    };
  }

  async joinAudioRoom({ token, roomId }) {
    const auth = await this.verifyToken(token);
    if (!auth.ok) return auth;
    const actor = buildActorInfo(auth);
    const cleanRoomId = String(roomId || "").trim();
    const room = await this.db.selectOne("audio_rooms", { id: `eq.${cleanRoomId}` }).catch(() => null);
    const baseRoom = formatAudioRoom(room, []);
    const [secMems, orgMems] = await Promise.all([
      this.db.selectAll("section_memberships", { user_id: `eq.${actor.userId}` }).catch(() => []),
      this.db.selectAll("user_organization_memberships", { user_id: `eq.${actor.userId}` }).catch(() => []),
    ]);
    const check = evaluateRoomJoinAuthorization({
      actor,
      room: baseRoom,
      sectionMemberships: secMems,
      legacyOrgMemberships: orgMems,
    });
    if (!check.ok) return check;

    let participant = await this.db.selectOne("audio_room_participants", {
      room_id: `eq.${room.id}`,
      user_id: `eq.${actor.userId}`,
    }).catch(() => null);
    if (participant && (participant.is_kicked || participant.isKicked)) {
      return { ok: false, status: 403, code: "ROOM_KICKED", message: "شما توسط مدیر از این اتاق صوتی خارج شده‌اید." };
    }
    const nowIso = new Date(this.nowFn()).toISOString();
    const isOwner = baseRoom.ownerUserId === actor.userId;
    const isMod = isOwner || check.isModerator;

    if (!participant) {
      participant = await this.db.upsertOne(
        "audio_room_participants",
        {
          id: `ap_${crypto.randomBytes(6).toString("hex")}`,
          room_id: room.id,
          user_id: actor.userId,
          display_name: actor.displayName,
          user_role: actor.userRole,
          room_role: isOwner ? "OWNER" : isMod ? "MODERATOR" : "LISTENER",
          can_speak: Boolean(isMod),
          is_mic_on: false,
          is_server_muted: false,
          hand_raised: false,
          hand_raised_at: null,
          is_kicked: false,
          connection_state: "CONNECTED",
          joined_at: nowIso,
          updated_at: nowIso,
        },
        "room_id,user_id"
      );
    } else {
      const updatedRows = await this.db.updateWhere(
        "audio_room_participants",
        { room_id: `eq.${room.id}`, user_id: `eq.${actor.userId}` },
        { connection_state: "CONNECTED", updated_at: nowIso }
      );
      if (Array.isArray(updatedRows) && updatedRows[0]) participant = updatedRows[0];
    }

    const participants = await this.db.selectAll("audio_room_participants", { room_id: `eq.${room.id}` }).catch(() => [participant]);
    const formattedRoom = formatAudioRoom(room, participants);
    const formattedParticipant = formatAudioParticipant(participant);
    this._emitAudioRoomEvent(room.id, { type: "PARTICIPANT_JOINED", room: formattedRoom, participant: formattedParticipant });
    return {
      ok: true,
      status: 200,
      data: {
        room: formattedRoom,
        participant: formattedParticipant,
        sfu: buildSfuSessionCredentials({ room: formattedRoom, participant: formattedParticipant, tokenSecret: this.tokenSecret, nowMs: this.nowFn() }),
      },
    };
  }

  async leaveAudioRoom({ token, roomId }) {
    const auth = await this.verifyToken(token);
    if (!auth.ok) return auth;
    const actor = buildActorInfo(auth);
    const cleanRoomId = String(roomId || "").trim();
    const room = await this.db.selectOne("audio_rooms", { id: `eq.${cleanRoomId}` }).catch(() => null);
    if (!room) {
      return { ok: false, status: 404, code: "ROOM_NOT_FOUND", message: "اتاق صوتی یافت نشد." };
    }
    const existing = await this.db.selectOne("audio_room_participants", {
      room_id: `eq.${room.id}`,
      user_id: `eq.${actor.userId}`,
    }).catch(() => null);
    if (existing && !existing.is_kicked) {
      await this.db.deleteWhere("audio_room_participants", {
        room_id: `eq.${room.id}`,
        user_id: `eq.${actor.userId}`,
      }).catch(() => null);
    }
    const participants = await this.db.selectAll("audio_room_participants", { room_id: `eq.${room.id}` }).catch(() => []);
    const formattedRoom = formatAudioRoom(room, participants);
    this._emitAudioRoomEvent(room.id, { type: "PARTICIPANT_LEFT", userId: actor.userId, room: formattedRoom });
    return { ok: true, status: 200, data: { left: true, room: formattedRoom } };
  }

  async requestToSpeakInAudioRoom({ token, roomId, raised = true }) {
    const auth = await this.verifyToken(token);
    if (!auth.ok) return auth;
    const actor = buildActorInfo(auth);
    const cleanRoomId = String(roomId || "").trim();
    const room = await this.db.selectOne("audio_rooms", { id: `eq.${cleanRoomId}` }).catch(() => null);
    if (!room || String(room.status || "ACTIVE").toUpperCase() === "ENDED") {
      return { ok: false, status: 404, code: "ROOM_NOT_ACTIVE", message: "این اتاق صوتی فعال نیست." };
    }
    const participant = await this.db.selectOne("audio_room_participants", {
      room_id: `eq.${room.id}`,
      user_id: `eq.${actor.userId}`,
    }).catch(() => null);
    if (!participant || participant.is_kicked) {
      return { ok: false, status: 403, code: "NOT_IN_ROOM", message: "ابتدا وارد اتاق صوتی شوید." };
    }
    const nowIso = new Date(this.nowFn()).toISOString();
    const updatedRows = await this.db.updateWhere(
      "audio_room_participants",
      { id: `eq.${participant.id}` },
      {
        hand_raised: Boolean(raised),
        hand_raised_at: raised ? nowIso : null,
        updated_at: nowIso,
      }
    );
    const updated = (Array.isArray(updatedRows) && updatedRows[0]) || { ...participant, hand_raised: Boolean(raised) };
    const participants = await this.db.selectAll("audio_room_participants", { room_id: `eq.${room.id}` }).catch(() => [updated]);
    const formattedRoom = formatAudioRoom(room, participants);
    this._emitAudioRoomEvent(room.id, {
      type: "HAND_RAISED_UPDATED",
      userId: actor.userId,
      handRaised: Boolean(raised),
      room: formattedRoom,
    });
    return { ok: true, status: 200, data: { room: formattedRoom, participant: formatAudioParticipant(updated) } };
  }

  async updateAudioRoomMicState({ token, roomId, micOn = false }) {
    const auth = await this.verifyToken(token);
    if (!auth.ok) return auth;
    const actor = buildActorInfo(auth);
    const cleanRoomId = String(roomId || "").trim();
    const room = await this.db.selectOne("audio_rooms", { id: `eq.${cleanRoomId}` }).catch(() => null);
    if (!room || String(room.status || "ACTIVE").toUpperCase() === "ENDED") {
      return { ok: false, status: 404, code: "ROOM_NOT_ACTIVE", message: "این اتاق صوتی فعال نیست." };
    }
    const participant = await this.db.selectOne("audio_room_participants", {
      room_id: `eq.${room.id}`,
      user_id: `eq.${actor.userId}`,
    }).catch(() => null);
    if (!participant || participant.is_kicked) {
      return { ok: false, status: 403, code: "NOT_IN_ROOM", message: "ابتدا وارد اتاق صوتی شوید." };
    }
    const canSpeak = Boolean(participant.can_speak ?? participant.canSpeak);
    const isServerMuted = Boolean(participant.is_server_muted ?? participant.isServerMuted);
    if (Boolean(micOn) && (!canSpeak || isServerMuted)) {
      return {
        ok: false,
        status: 403,
        code: "MIC_RESTRICTED",
        message: isServerMuted
          ? "میکروفون شما توسط مدیر اتاق بسته شده است."
          : "شما در حالت شنونده هستید و برای صحبت باید اجازه صحبت دریافت کنید.",
      };
    }
    const nextMicOn = Boolean(micOn) && canSpeak && !isServerMuted;
    const updatedRows = await this.db.updateWhere(
      "audio_room_participants",
      { id: `eq.${participant.id}` },
      { is_mic_on: nextMicOn, updated_at: new Date(this.nowFn()).toISOString() }
    );
    const updated = (Array.isArray(updatedRows) && updatedRows[0]) || { ...participant, is_mic_on: nextMicOn };
    const participants = await this.db.selectAll("audio_room_participants", { room_id: `eq.${room.id}` }).catch(() => [updated]);
    const formattedRoom = formatAudioRoom(room, participants);
    const formattedParticipant = formatAudioParticipant(updated);
    this._emitAudioRoomEvent(room.id, {
      type: "MIC_STATE_UPDATED",
      userId: actor.userId,
      isMicOn: formattedParticipant.isMicOn,
      room: formattedRoom,
    });
    return { ok: true, status: 200, data: { room: formattedRoom, participant: formattedParticipant } };
  }

  async moderateAudioRoomParticipant({ token, roomId, targetUserId = "", action }) {
    const auth = await this.verifyToken(token);
    if (!auth.ok) return auth;
    const actor = buildActorInfo(auth);
    const cleanRoomId = String(roomId || "").trim();
    const room = await this.db.selectOne("audio_rooms", { id: `eq.${cleanRoomId}` }).catch(() => null);
    if (!room) {
      return { ok: false, status: 404, code: "ROOM_NOT_FOUND", message: "اتاق صوتی یافت نشد." };
    }
    const baseRoom = formatAudioRoom(room, []);
    if (!canManageAudioRoom(actor, baseRoom)) {
      return { ok: false, status: 403, code: "MODERATOR_REQUIRED", message: "تنها مالک یا مدیر اتاق مجاز به مدیریت شرکت‌کنندگان است." };
    }
    const cleanAction = String(action || "").trim().toUpperCase();
    if (!AUDIO_MODERATION_ACTIONS.includes(cleanAction)) {
      return { ok: false, status: 400, code: "INVALID_ACTION", message: "عملیات مدیریتی اتاق صوتی معتبر نیست." };
    }
    const nowIso = new Date(this.nowFn()).toISOString();

    if (cleanAction === "END_ROOM") {
      await this.db.updateWhere(
        "audio_rooms",
        { id: `eq.${room.id}` },
        { status: "ENDED", ended_at: nowIso, updated_at: nowIso }
      );
      await this.db.updateWhere(
        "audio_room_participants",
        { room_id: `eq.${room.id}` },
        { is_mic_on: false, updated_at: nowIso }
      ).catch(() => null);
      await syncLiveKitParticipantPermissions({ roomName: baseRoom.sfuRoomName, endRoom: true });
      const participants = await this.db.selectAll("audio_room_participants", { room_id: `eq.${room.id}` }).catch(() => []);
      const formattedRoom = formatAudioRoom({ ...room, status: "ENDED", ended_at: nowIso }, participants);
      this._emitAudioRoomEvent(room.id, { type: "ROOM_ENDED", room: formattedRoom });
      return { ok: true, status: 200, data: { room: formattedRoom } };
    }

    const cleanTargetId = String(targetUserId || "").trim();
    const target = await this.db.selectOne("audio_room_participants", {
      room_id: `eq.${room.id}`,
      user_id: `eq.${cleanTargetId}`,
    }).catch(() => null);
    if (!target || target.is_kicked) {
      return { ok: false, status: 404, code: "PARTICIPANT_NOT_FOUND", message: "شرکت‌کننده در اتاق یافت نشد." };
    }

    const patch = { updated_at: nowIso };
    if (cleanAction === "APPROVE_SPEAK") {
      patch.can_speak = true;
      patch.is_server_muted = false;
      patch.hand_raised = false;
      patch.hand_raised_at = null;
      if (target.room_role === "LISTENER") patch.room_role = "SPEAKER";
      await syncLiveKitParticipantPermissions({ roomName: baseRoom.sfuRoomName, identity: cleanTargetId, canPublish: true });
    } else if (cleanAction === "DENY_SPEAK") {
      patch.hand_raised = false;
      patch.hand_raised_at = null;
      patch.can_speak = false;
      patch.is_mic_on = false;
      if (target.room_role === "SPEAKER") patch.room_role = "LISTENER";
      await syncLiveKitParticipantPermissions({ roomName: baseRoom.sfuRoomName, identity: cleanTargetId, canPublish: false });
    } else if (cleanAction === "MUTE") {
      patch.is_server_muted = true;
      patch.is_mic_on = false;
      await syncLiveKitParticipantPermissions({ roomName: baseRoom.sfuRoomName, identity: cleanTargetId, canPublish: false });
    } else if (cleanAction === "UNMUTE") {
      patch.is_server_muted = false;
      await syncLiveKitParticipantPermissions({ roomName: baseRoom.sfuRoomName, identity: cleanTargetId, canPublish: Boolean(target.can_speak) });
    } else if (cleanAction === "REVOKE_SPEAK") {
      patch.can_speak = false;
      patch.is_mic_on = false;
      patch.hand_raised = false;
      patch.hand_raised_at = null;
      if (target.room_role === "SPEAKER") patch.room_role = "LISTENER";
      await syncLiveKitParticipantPermissions({ roomName: baseRoom.sfuRoomName, identity: cleanTargetId, canPublish: false });
    } else if (cleanAction === "KICK") {
      patch.is_kicked = true;
      patch.can_speak = false;
      patch.is_mic_on = false;
      patch.hand_raised = false;
      await syncLiveKitParticipantPermissions({ roomName: baseRoom.sfuRoomName, identity: cleanTargetId, kick: true });
    }

    const updatedRows = await this.db.updateWhere("audio_room_participants", { id: `eq.${target.id}` }, patch);
    const updatedTarget = (Array.isArray(updatedRows) && updatedRows[0]) || { ...target, ...patch };
    const participants = await this.db.selectAll("audio_room_participants", { room_id: `eq.${room.id}` }).catch(() => [updatedTarget]);
    const formattedRoom = formatAudioRoom(room, participants);
    const formattedTarget = formatAudioParticipant(updatedTarget);
    this._emitAudioRoomEvent(room.id, {
      type: cleanAction === "KICK" ? "PARTICIPANT_KICKED" : "PARTICIPANT_UPDATED",
      action: cleanAction,
      targetUserId: cleanTargetId,
      participant: formattedTarget,
      room: formattedRoom,
    });
    return {
      ok: true,
      status: 200,
      data: {
        room: formattedRoom,
        participant: formattedTarget,
      },
    };
  }
}
