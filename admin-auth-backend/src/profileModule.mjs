const NATIONAL_ID_KEYS = new Set([
  "nationalId",
  "national_id",
  "nationalCode",
  "national_code",
  "melliCode",
  "codeMelli",
]);

export function stripNationalIdKeys(obj) {
  if (!obj || typeof obj !== "object" || Array.isArray(obj)) return obj;
  const cleaned = {};
  for (const [k, v] of Object.entries(obj)) {
    if (NATIONAL_ID_KEYS.has(k)) continue;
    cleaned[k] = v;
  }
  return cleaned;
}

export function normalizeDigitsForProfile(raw) {
  const s = String(raw ?? "");
  let out = "";
  for (let i = 0; i < s.length; i++) {
    const code = s.charCodeAt(i);
    if (code >= 0x06f0 && code <= 0x06f9) {
      out += String.fromCharCode(48 + (code - 0x06f0));
    } else if (code >= 0x0660 && code <= 0x0669) {
      out += String.fromCharCode(48 + (code - 0x0660));
    } else {
      out += s[i];
    }
  }
  return out.trim();
}

export function normalizeProfilePhone(raw) {
  const cleaned = normalizeDigitsForProfile(raw).replace(/[\s\-()]/g, "");
  if (!cleaned) return "";
  if (cleaned.startsWith("+98")) return `0${cleaned.slice(3)}`;
  if (cleaned.startsWith("0098")) return `0${cleaned.slice(4)}`;
  if (/^9\d{9}$/.test(cleaned)) return `0${cleaned}`;
  return cleaned;
}

export function isValidIranianMobileLoose(raw) {
  const norm = normalizeProfilePhone(raw);
  return /^09\d{9}$/.test(norm) ? norm : "";
}

export function isValidIranianNationalId(raw) {
  const digits = normalizeDigitsForProfile(raw).replace(/[\s\-]/g, "");
  if (!digits) {
    return { valid: false, normalized: "", code: "NATIONAL_ID_REQUIRED", message: "کد ملی ۱۰ رقمی الزامی است." };
  }
  if (!/^\d{10}$/.test(digits)) {
    return { valid: false, normalized: "", code: "INVALID_NATIONAL_ID", message: "کد ملی باید دقیقاً ۱۰ رقم باشد." };
  }
  if (/^(\d)\1{9}$/.test(digits)) {
    return { valid: false, normalized: "", code: "INVALID_NATIONAL_ID", message: "کد ملی واردشده معتبر نیست." };
  }
  const check = Number(digits[9]);
  let sum = 0;
  for (let i = 0; i < 9; i++) {
    sum += Number(digits[i]) * (10 - i);
  }
  const rem = sum % 11;
  const expected = rem < 2 ? rem : 11 - rem;
  if (check !== expected) {
    return { valid: false, normalized: "", code: "INVALID_NATIONAL_ID", message: "رقم کنترلی کد ملی معتبر نیست." };
  }
  return { valid: true, normalized: digits };
}

export function maskNationalId(raw) {
  const digits = normalizeDigitsForProfile(raw).replace(/\D/g, "");
  if (digits.length < 4) return "";
  return `${"*".repeat(Math.max(4, digits.length - 4))}${digits.slice(-4)}`;
}

export function normalizeOptionalProfileFields(input = {}, existing = {}) {
  const src = input && typeof input === "object" ? input : {};
  const cur = existing && typeof existing === "object" ? existing : {};
  const rawMeta = src.profileMeta && typeof src.profileMeta === "object" && !Array.isArray(src.profileMeta)
    ? stripNationalIdKeys(src.profileMeta)
    : {};
  const existingMeta = cur.profileMeta && typeof cur.profileMeta === "object" && !Array.isArray(cur.profileMeta)
    ? stripNationalIdKeys(cur.profileMeta)
    : {};

  const pickStr = (key, maxLen, fallbackKeyMeta) => {
    if (src[key] !== undefined && src[key] !== null) {
      return String(src[key]).trim().slice(0, maxLen);
    }
    if (fallbackKeyMeta && rawMeta[fallbackKeyMeta] !== undefined && rawMeta[fallbackKeyMeta] !== null) {
      return String(rawMeta[fallbackKeyMeta]).trim().slice(0, maxLen);
    }
    if (cur[key] !== undefined && cur[key] !== null) {
      return String(cur[key]).trim().slice(0, maxLen);
    }
    if (fallbackKeyMeta && existingMeta[fallbackKeyMeta] !== undefined && existingMeta[fallbackKeyMeta] !== null) {
      return String(existingMeta[fallbackKeyMeta]).trim().slice(0, maxLen);
    }
    return "";
  };

  const firstName = pickStr("firstName", 80);
  const lastName = pickStr("lastName", 80);
  const explicitFull = src.fullName !== undefined && src.fullName !== null ? String(src.fullName).trim().slice(0, 160) : "";
  const combined = `${firstName} ${lastName}`.trim().slice(0, 160);
  const fullName = combined || explicitFull || String(cur.fullName || "").trim().slice(0, 160);

  const city = pickStr("city", 100, "city");
  const specialty = pickStr("specialty", 140, "specialty");
  const bio = pickStr("bio", 600, "bio");
  const ageGroup = pickStr("ageGroup", 60);
  const primaryInstrument = pickStr("primaryInstrument", 120);
  const goalSummary = pickStr("goalSummary", 500);
  const avatarUrl = pickStr("avatarUrl", 350000, "avatarUrl");

  const nextMeta = stripNationalIdKeys({
    ...existingMeta,
    ...rawMeta,
  });
  if (city) nextMeta.city = city;
  else if (src.city !== undefined || rawMeta.city !== undefined) delete nextMeta.city;
  if (specialty) nextMeta.specialty = specialty;
  else if (src.specialty !== undefined || rawMeta.specialty !== undefined) delete nextMeta.specialty;
  if (bio) nextMeta.bio = bio;
  else if (src.bio !== undefined || rawMeta.bio !== undefined) delete nextMeta.bio;
  if (avatarUrl) nextMeta.avatarUrl = avatarUrl;
  else if (src.avatarUrl !== undefined || rawMeta.avatarUrl !== undefined) delete nextMeta.avatarUrl;

  return {
    firstName,
    lastName,
    fullName,
    city,
    specialty,
    bio,
    ageGroup,
    primaryInstrument,
    goalSummary,
    avatarUrl,
    profileMeta: nextMeta,
  };
}

export function computeProfileState(record = {}) {
  const u = record && typeof record === "object" ? record : {};
  const meta = u.profileMeta && typeof u.profileMeta === "object" ? u.profileMeta : {};
  const firstName = String(u.firstName || "").trim();
  const lastName = String(u.lastName || "").trim();
  const fullName = String(u.fullName || `${firstName} ${lastName}`).trim();
  const city = String(u.city || meta.city || "").trim();
  const specialty = String(u.specialty || meta.specialty || "").trim();
  const bio = String(u.bio || meta.bio || "").trim();
  const primaryInstrument = String(u.primaryInstrument || "").trim();
  const ageGroup = String(u.ageGroup || "").trim();
  const goalSummary = String(u.goalSummary || "").trim();
  const avatarUrl = String(u.avatarUrl || meta.avatarUrl || "").trim();
  const hasPhoto = avatarUrl.length > 0 || (Array.isArray(u.profilePhotos) && u.profilePhotos.length > 0);

  const filledFields = [];
  if (firstName.length > 0) filledFields.push("firstName");
  if (lastName.length > 0) filledFields.push("lastName");
  if (city.length > 0) filledFields.push("city");
  if (specialty.length > 0) filledFields.push("specialty");
  if (primaryInstrument.length > 0) filledFields.push("primaryInstrument");
  if (ageGroup.length > 0) filledFields.push("ageGroup");
  if (goalSummary.length > 0) filledFields.push("goalSummary");
  if (bio.length > 0) filledFields.push("bio");
  if (hasPhoto) filledFields.push("avatarUrl");

  const coreFields = ["firstName", "lastName", "city", "primaryInstrument", "bio"];
  const missingFields = coreFields.filter((f) => !filledFields.includes(f));
  const missingIdentityFields = [];
  if (firstName.length < 2) missingIdentityFields.push("firstName");
  if (lastName.length < 2) missingIdentityFields.push("lastName");
  if (!isValidIranianMobileLoose(u.phone)) missingIdentityFields.push("phone");
  const hasAnyDetail = filledFields.length > 0 || fullName.length > 0;
  const isProfileCreated = Boolean(u.isProfileCreated) || hasAnyDetail;
  const isProfileComplete = missingIdentityFields.length === 0;
  const completionPercent = Math.min(100, Math.round((filledFields.length / 7) * 100));

  return {
    isProfileCreated,
    isProfileComplete,
    isPartial: isProfileCreated && !isProfileComplete,
    profileCompletedBy: isProfileCreated ? String(u.profileCompletedBy || "USER") : "",
    filledFields,
    missingFields,
    missingIdentityFields,
    completionPercent,
  };
}

function splitNameParts(rawFull) {
  const parts = String(rawFull || "").trim().split(/\s+/).filter(Boolean);
  if (parts.length === 0) return { firstName: "", lastName: "" };
  if (parts.length === 1) return { firstName: parts[0], lastName: "" };
  return { firstName: parts[0], lastName: parts.slice(1).join(" ") };
}

function normTextCmp(v) {
  return String(v || "").trim().replace(/\s+/g, " ");
}

/**
 * Synchronizes submitted form identity (firstName, lastName, phone) back into the user's
 * main profile (keyed strictly by userId) when the profile is incomplete, while NEVER
 * silently overwriting already-populated/verified differing fields unless confirmOverwrite=true.
 * National ID is strictly excluded from the general user profile.
 */
export function syncUserProfileFromSubmission(
  userRecord,
  submitted = {},
  { usersMap = null, nowIso = new Date().toISOString(), confirmOverwrite = false } = {}
) {
  if (!userRecord || typeof userRecord !== "object" || !userRecord.userId) {
    return {
      changed: false,
      updatedFields: [],
      hasConflict: false,
      conflicts: [],
      profileState: computeProfileState({}),
      userSnapshot: null,
    };
  }

  for (const k of NATIONAL_ID_KEYS) {
    if (Object.prototype.hasOwnProperty.call(userRecord, k)) {
      delete userRecord[k];
    }
  }

  const src = stripNationalIdKeys(submitted && typeof submitted === "object" ? submitted : {});
  const snapSrc = stripNationalIdKeys(
    src.applicantProfileSnapshot && typeof src.applicantProfileSnapshot === "object"
      ? src.applicantProfileSnapshot
      : {}
  );
  const fullParts = splitNameParts(src.userName ?? src.applicantName ?? src.fullName ?? snapSrc.fullName ?? "");
  const inFirst = normTextCmp(src.firstName ?? snapSrc.firstName ?? fullParts.firstName).slice(0, 80);
  const inLast = normTextCmp(src.lastName ?? snapSrc.lastName ?? fullParts.lastName).slice(0, 80);
  const rawPhone = src.phone ?? src.userPhone ?? src.contactPhone ?? snapSrc.phone ?? "";
  const inPhone = isValidIranianMobileLoose(rawPhone);

  const curFirst = normTextCmp(userRecord.firstName);
  const curLast = normTextCmp(userRecord.lastName);
  const curPhone = normalizeProfilePhone(userRecord.phone);

  const updatedFields = [];
  const conflicts = [];

  if (inFirst) {
    if (!curFirst) {
      userRecord.firstName = inFirst;
      updatedFields.push("firstName");
    } else if (curFirst !== inFirst) {
      if (confirmOverwrite) {
        userRecord.firstName = inFirst;
        updatedFields.push("firstName");
      } else {
        conflicts.push({ field: "firstName", profileValue: curFirst, submittedValue: inFirst });
      }
    }
  }

  if (inLast) {
    if (!curLast) {
      userRecord.lastName = inLast;
      updatedFields.push("lastName");
    } else if (curLast !== inLast) {
      if (confirmOverwrite) {
        userRecord.lastName = inLast;
        updatedFields.push("lastName");
      } else {
        conflicts.push({ field: "lastName", profileValue: curLast, submittedValue: inLast });
      }
    }
  }

  if (inPhone) {
    if (!curPhone) {
      const clash = usersMap && usersMap[inPhone] && usersMap[inPhone].userId !== userRecord.userId;
      if (!clash) {
        userRecord.phone = inPhone;
        if (usersMap) usersMap[inPhone] = userRecord;
        updatedFields.push("phone");
      } else {
        conflicts.push({ field: "phone", profileValue: curPhone, submittedValue: inPhone });
      }
    } else if (curPhone !== inPhone) {
      conflicts.push({ field: "phone", profileValue: curPhone, submittedValue: inPhone });
    }
  }

  const nextCombined = `${normTextCmp(userRecord.firstName)} ${normTextCmp(userRecord.lastName)}`.trim().slice(0, 160);
  if (nextCombined && normTextCmp(userRecord.fullName) !== nextCombined && (updatedFields.includes("firstName") || updatedFields.includes("lastName") || !userRecord.fullName)) {
    userRecord.fullName = nextCombined;
  }

  const changed = updatedFields.length > 0;
  if (changed) {
    userRecord.isProfileCreated = true;
    if (!userRecord.profileCreatedAt) userRecord.profileCreatedAt = nowIso;
    userRecord.profileUpdatedAt = nowIso;
    if (!userRecord.profileCompletedBy) userRecord.profileCompletedBy = "FORM_SYNC";
    userRecord.updatedAt = nowIso;
  }

  const profileState = computeProfileState(userRecord);
  return {
    changed,
    updatedFields,
    hasConflict: conflicts.length > 0,
    conflicts,
    profileState,
    userSnapshot: {
      userId: userRecord.userId,
      firstName: userRecord.firstName || "",
      lastName: userRecord.lastName || "",
      fullName: userRecord.fullName || "",
      phone: userRecord.phone || "",
      isProfileComplete: profileState.isProfileComplete,
      missingIdentityFields: profileState.missingIdentityFields,
    },
  };
}

export function resolveSubmittedContact(actor = {}, formInput = {}) {
  const src = formInput && typeof formInput === "object" ? formInput : {};
  const profile = actor && typeof actor === "object" ? actor : {};
  const firstName = String(src.firstName ?? "").trim() || String(profile.firstName || "").trim();
  const lastName = String(src.lastName ?? "").trim() || String(profile.lastName || "").trim();
  const combinedOverride = `${String(src.firstName ?? "").trim()} ${String(src.lastName ?? "").trim()}`.trim();
  const explicitName = String(src.userName ?? src.applicantName ?? src.fullName ?? "").trim();
  const profileFull = String(profile.fullName || `${profile.firstName || ""} ${profile.lastName || ""}`).trim();
  const fullName = (
    explicitName ||
    combinedOverride ||
    profileFull ||
    String(profile.displayTitle || "").trim() ||
    String(profile.publicUsername || "").trim() ||
    String(profile.username || "").trim()
  ).slice(0, 160);
  const phone = (
    normalizeProfilePhone(src.phone ?? src.userPhone ?? src.contactPhone ?? "") ||
    normalizeProfilePhone(profile.phone || "") ||
    String(profile.phone || "").trim()
  ).slice(0, 40);
  return {
    firstName: firstName.slice(0, 80),
    lastName: lastName.slice(0, 80),
    fullName,
    phone,
  };
}

export function buildApplicantProfileSnapshot(actor = {}, formOverrides = {}, nowIso = new Date().toISOString()) {
  const profile = actor && typeof actor === "object" ? stripNationalIdKeys(actor) : {};
  const meta = profile.profileMeta && typeof profile.profileMeta === "object"
    ? stripNationalIdKeys(profile.profileMeta)
    : {};
  const rawOverride = formOverrides && typeof formOverrides === "object"
    ? stripNationalIdKeys(formOverrides)
    : {};
  const clientSnapshot = rawOverride.applicantProfileSnapshot && typeof rawOverride.applicantProfileSnapshot === "object"
    ? stripNationalIdKeys(rawOverride.applicantProfileSnapshot)
    : (rawOverride.profileSnapshot && typeof rawOverride.profileSnapshot === "object"
      ? stripNationalIdKeys(rawOverride.profileSnapshot)
      : {});

  const contact = resolveSubmittedContact(profile, {
    firstName: rawOverride.firstName ?? clientSnapshot.firstName,
    lastName: rawOverride.lastName ?? clientSnapshot.lastName,
    userName: rawOverride.userName ?? rawOverride.applicantName ?? rawOverride.fullName ?? clientSnapshot.fullName,
    phone: rawOverride.phone ?? rawOverride.userPhone ?? clientSnapshot.phone,
  });

  const pickOptional = (key, maxLen, metaKey) => {
    const val = rawOverride[key] ?? clientSnapshot[key] ?? profile[key] ?? (metaKey ? meta[metaKey] : "");
    return String(val || "").trim().slice(0, maxLen);
  };

  const stateInfo = computeProfileState(profile);

  return {
    capturedAt: String(nowIso || new Date().toISOString()),
    sourceUserId: String(profile.userId || (profile.username ? `admin:${profile.username}` : "") || ""),
    profileCreated: stateInfo.isProfileCreated,
    profileCompletedBy: stateInfo.profileCompletedBy,
    firstName: contact.firstName,
    lastName: contact.lastName,
    fullName: contact.fullName,
    phone: contact.phone,
    publicUsername: String(clientSnapshot.publicUsername || profile.publicUsername || "").trim().slice(0, 64),
    city: pickOptional("city", 100, "city"),
    specialty: pickOptional("specialty", 140, "specialty"),
    primaryInstrument: pickOptional("primaryInstrument", 120) || pickOptional("instrument", 120),
    ageGroup: pickOptional("ageGroup", 60),
    goalSummary: pickOptional("goalSummary", 500),
    bio: pickOptional("bio", 600, "bio"),
    position: String(rawOverride.position || clientSnapshot.position || profile.position || "PUBLIC").trim().slice(0, 40),
    organizationId: String(rawOverride.organizationId || clientSnapshot.organizationId || profile.organizationId || "").trim().slice(0, 128),
    avatarUrl: String(clientSnapshot.avatarUrl || profile.avatarUrl || meta.avatarUrl || "").trim().slice(0, 1200),
  };
}

export function migrateLegacyProfilesAndSnapshots(state, nowIso = new Date().toISOString()) {
  if (!state || typeof state !== "object") return { changed: false, stats: {} };
  let changed = false;
  const stats = {
    usersMigrated: 0,
    requestsBackfilled: 0,
    ticketsBackfilled: 0,
    sectionMembershipsBackfilled: 0,
    chairRegistrationsBackfilled: 0,
    unifiedMembershipsBackfilled: 0,
    unifiedRequestKindNormalized: 0,
    nationalIdFieldsRemoved: 0,
  };

  const cleanNationalId = (obj) => {
    if (!obj || typeof obj !== "object") return;
    for (const k of NATIONAL_ID_KEYS) {
      if (Object.prototype.hasOwnProperty.call(obj, k)) {
        delete obj[k];
        stats.nationalIdFieldsRemoved++;
        changed = true;
      }
    }
    if (obj.profileMeta && typeof obj.profileMeta === "object") {
      for (const k of NATIONAL_ID_KEYS) {
        if (Object.prototype.hasOwnProperty.call(obj.profileMeta, k)) {
          delete obj.profileMeta[k];
          stats.nationalIdFieldsRemoved++;
          changed = true;
        }
      }
    }
  };

  const usersById = new Map();
  for (const user of Object.values(state.users || {})) {
    if (!user || typeof user !== "object") continue;
    cleanNationalId(user);
    if (user.userId) usersById.set(user.userId, user);
    const meta = user.profileMeta && typeof user.profileMeta === "object" ? user.profileMeta : {};
    if (user.city === undefined && meta.city) { user.city = String(meta.city).trim().slice(0, 100); changed = true; }
    if (user.specialty === undefined && meta.specialty) { user.specialty = String(meta.specialty).trim().slice(0, 140); changed = true; }
    if (user.bio === undefined && meta.bio) { user.bio = String(meta.bio).trim().slice(0, 600); changed = true; }
    if ((!user.firstName || !user.lastName) && user.fullName) {
      const split = splitNameParts(user.fullName);
      if (!user.firstName && split.firstName) { user.firstName = split.firstName; changed = true; }
      if (!user.lastName && split.lastName) { user.lastName = split.lastName; changed = true; }
    }
    const pState = computeProfileState(user);
    if (typeof user.isProfileCreated !== "boolean") {
      user.isProfileCreated = pState.isProfileCreated;
      changed = true;
      stats.usersMigrated++;
    }
    if (user.isProfileCreated && !user.profileCompletedBy) {
      user.profileCompletedBy = "USER";
      changed = true;
    }
    if (user.isProfileCreated && !user.profileCreatedAt) {
      user.profileCreatedAt = user.createdAt || nowIso;
      changed = true;
    }
    if (user.isProfileCreated && !user.profileUpdatedAt) {
      user.profileUpdatedAt = user.updatedAt || user.createdAt || nowIso;
      changed = true;
    }
  }

  for (const admin of Object.values(state.admins || {})) {
    if (admin && typeof admin === "object") cleanNationalId(admin);
  }

  const backfillSnapshot = (row, overridesBuilder, counterKey) => {
    if (!row || typeof row !== "object") return;
    cleanNationalId(row);
    if (row.applicantProfileSnapshot && typeof row.applicantProfileSnapshot === "object") {
      cleanNationalId(row.applicantProfileSnapshot);
      return;
    }
    const actor = usersById.get(row.userId) || {};
    row.applicantProfileSnapshot = {
      ...buildApplicantProfileSnapshot(actor, overridesBuilder(row), row.createdAt || nowIso),
      migratedFromLegacy: true,
    };
    changed = true;
    stats[counterKey]++;
  };

  for (const req of state.requests || []) {
    backfillSnapshot(req, (r) => ({
      userName: r.userName || "",
      phone: r.phone || "",
      instrument: r.instrument || "",
      organizationId: r.organizationId || "",
    }), "requestsBackfilled");
  }
  for (const tkt of state.tickets || []) {
    backfillSnapshot(tkt, (t) => ({
      userName: t.userName || "",
      phone: t.phone || "",
    }), "ticketsBackfilled");
  }
  for (const sm of state.sectionMemberships || []) {
    backfillSnapshot(sm, (m) => ({
      userName: m.userName || "",
      phone: m.userPhone || "",
    }), "sectionMembershipsBackfilled");
  }
  for (const ch of state.chairRegistrations || []) {
    backfillSnapshot(ch, (c) => ({
      userName: c.userName || "",
      phone: c.phone || "",
    }), "chairRegistrationsBackfilled");
  }
  for (const um of state.unifiedMembershipRequests || []) {
    backfillSnapshot(um, (m) => ({
      userName: m.userName || "",
      phone: m.userPhone || "",
    }), "unifiedMembershipsBackfilled");
    if (!um.requestKind) {
      um.requestKind = "MEMBERSHIP";
      stats.unifiedRequestKindNormalized++;
      changed = true;
    }
  }

  return { changed, stats };
}

