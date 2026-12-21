import crypto from "node:crypto";

const RECOVERY_STEP_UP_THRESHOLD = 3;
const RECOVERY_BLOCK_THRESHOLD = 5;
const RECOVERY_BLOCK_MS = 15 * 60 * 1000;

export function sha256Hex(value) {
  return crypto.createHash("sha256").update(String(value || ""), "utf8").digest("hex");
}

export function timingSafeEqualString(a, b) {
  const bufA = Buffer.from(sha256Hex(a), "hex");
  const bufB = Buffer.from(sha256Hex(b), "hex");
  if (bufA.length !== bufB.length) return false;
  return crypto.timingSafeEqual(bufA, bufB);
}

const STRIPPED_IDENTITY_KEYS = new Set([
  "nationalid",
  "national_id",
  "nationalcode",
  "national_code",
  "nationaliddigest",
  "iranian_national_id",
  "iraniannationalid",
  "mellicode",
  "codemelli",
  "code_melli",
  "kodmelli",
  "kod_melli",
  "shenasemelli",
  "shenase_melli",
  "maskednationalid",
  "restrictednationalid",
  "atlasrestrictedref",
]);

export function stripSensitiveIdentityFields(obj) {
  if (obj === null || obj === undefined) return obj;
  if (Array.isArray(obj)) {
    return obj.map((item) => stripSensitiveIdentityFields(item));
  }
  if (typeof obj !== "object") return obj;
  const copy = {};
  for (const [k, v] of Object.entries(obj)) {
    if (STRIPPED_IDENTITY_KEYS.has(k.toLowerCase())) {
      continue;
    }
    copy[k] = stripSensitiveIdentityFields(v);
  }
  return copy;
}

export function normalizeComparableName(value) {
  return String(value || "")
    .replace(/\u200c/g, " ")
    .replace(/ي/g, "ی")
    .replace(/ك/g, "ک")
    .replace(/\s+/g, " ")
    .trim()
    .toLowerCase();
}

export async function verifyIdentityRecoveryFlow({
  adapter,
  normalizePhoneFn,
  isStrictMobileFn,
  hashPasswordFn,
  phone,
  fullName = "",
  newPassword = "",
  confirmPassword = "",
  stepUpFullName = "",
  deviceHint = "",
  clientIp = "unknown",
  nowMs = Date.now(),
}) {
  const normalizedPhone = isStrictMobileFn(phone) || normalizePhoneFn(phone);
  if (!normalizedPhone) {
    return {
      ok: false,
      status: 400,
      code: "INVALID_PHONE",
      message: "شماره موبایل ثبت‌شده معتبر وارد کنید.",
    };
  }

  const submittedFullName = normalizeComparableName(fullName || stepUpFullName);
  if (submittedFullName.length < 3) {
    return {
      ok: false,
      status: 400,
      code: "MISSING_FULL_NAME",
      message: "نام و نام خانوادگی ثبت‌شده (حداقل ۳ کاراکتر) را وارد کنید.",
    };
  }

  const cleanNewPw = typeof newPassword === "string" ? newPassword : "";
  if (cleanNewPw.length > 0) {
    if (cleanNewPw.length < 8) {
      return {
        ok: false,
        status: 400,
        code: "WEAK_PASSWORD",
        message: "رمز عبور جدید باید حداقل ۸ کاراکتر داشته باشد.",
      };
    }
    if (cleanNewPw !== String(confirmPassword || "")) {
      return {
        ok: false,
        status: 400,
        code: "PASSWORD_MISMATCH",
        message: "رمز عبور جدید و تکرار آن مطابقت ندارند.",
      };
    }
  }

  const phoneHash = sha256Hex(normalizedPhone);
  const ipKey = `rec:ip:${clientIp}`;
  const phoneKey = `rec:phone:${phoneHash}`;

  const [ipState, phoneState] = await Promise.all([
    adapter.getAttemptState(ipKey),
    adapter.getAttemptState(phoneKey),
  ]);

  const maxLockedUntil = Math.max(ipState.lockedUntilMs || 0, phoneState.lockedUntilMs || 0);
  if (maxLockedUntil > nowMs) {
    const retryAfterSeconds = Math.max(1, Math.ceil((maxLockedUntil - nowMs) / 1000));
    await adapter.recordRecoveryAudit({
      userId: "",
      phone: normalizedPhone,
      eventType: "TEMP_BLOCKED",
      clientIp,
      deviceHint,
      details: { reason: "LOCKOUT_ACTIVE", retryAfterSeconds },
    });
    return {
      ok: false,
      status: 429,
      code: "RECOVERY_TEMP_BLOCKED",
      retryAfterSeconds,
      message: `تلاش‌های بازیابی به دلیل محدودیت امنیتی موقتاً مسدود شده است. لطفاً ${Math.ceil(retryAfterSeconds / 60)} دقیقه دیگر تلاش کنید.`,
    };
  }

  const combinedFailures = Math.max(ipState.failedCount || 0, phoneState.failedCount || 0);
  const requiresStepUp = combinedFailures >= RECOVERY_STEP_UP_THRESHOLD - 1;

  const user = await adapter.findUserByPhone(normalizedPhone);
  const registeredFull = user ? normalizeComparableName(adapter.getUserFullName(user)) : "";
  const registeredParts = user
    ? normalizeComparableName(`${adapter.getUserFirstName(user)} ${adapter.getUserLastName(user)}`)
    : "";
  const identityMatched = Boolean(
    user &&
      ((registeredFull && timingSafeEqualString(submittedFullName, registeredFull)) ||
        (registeredParts && timingSafeEqualString(submittedFullName, registeredParts)))
  );

  if (!identityMatched) {
    const nextIpCount = (ipState.failedCount || 0) + 1;
    const nextPhoneCount = (phoneState.failedCount || 0) + 1;
    const shouldBlock = nextIpCount >= RECOVERY_BLOCK_THRESHOLD || nextPhoneCount >= RECOVERY_BLOCK_THRESHOLD;
    const lockedUntilMs = shouldBlock ? nowMs + RECOVERY_BLOCK_MS : 0;

    await Promise.all([
      adapter.saveAttemptState(ipKey, {
        phoneHash,
        clientIp,
        failedCount: nextIpCount,
        suspiciousScore: nextIpCount,
        lockedUntilMs,
        lastAttemptMs: nowMs,
      }),
      adapter.saveAttemptState(phoneKey, {
        phoneHash,
        clientIp,
        failedCount: nextPhoneCount,
        suspiciousScore: nextPhoneCount,
        lockedUntilMs,
        lastAttemptMs: nowMs,
      }),
      adapter.recordRecoveryAudit({
        userId: user ? adapter.getUserId(user) : "",
        phone: normalizedPhone,
        eventType: shouldBlock ? "TEMP_BLOCKED" : "VERIFY_FAILED",
        clientIp,
        deviceHint,
        details: {
          failedCount: Math.max(nextIpCount, nextPhoneCount),
          blocked: shouldBlock,
        },
      }),
    ]);

    if (shouldBlock) {
      return {
        ok: false,
        status: 429,
        code: "RECOVERY_TEMP_BLOCKED",
        retryAfterSeconds: Math.ceil(RECOVERY_BLOCK_MS / 1000),
        message: "تعداد تلاش‌های ناموفق بازیابی بیش از حد مجاز بوده و این مسیر به مدت ۱۵ دقیقه مسدود شد.",
      };
    }

    const willRequireStepUp = Math.max(nextIpCount, nextPhoneCount) >= RECOVERY_STEP_UP_THRESHOLD - 1;
    return {
      ok: false,
      status: 401,
      code: "RECOVERY_IDENTITY_MISMATCH",
      requiresStepUp: willRequireStepUp,
      message: "اطلاعات هویتی واردشده با حساب ثبت‌شده مطابقت ندارد. لطفاً شماره موبایل و نام و نام خانوادگی ثبت‌شده را بررسی کنید.",
    };
  }

  if (adapter.isUserRevoked(user)) {
    await adapter.recordRecoveryAudit({
      userId: adapter.getUserId(user),
      phone: normalizedPhone,
      eventType: "VERIFY_FAILED",
      clientIp,
      deviceHint,
      details: { reason: "ACCOUNT_REVOKED" },
    });
    return {
      ok: false,
      status: 403,
      code: "ACCOUNT_REVOKED",
      message: "دسترسی این حساب کاربری لغو شده است. برای پیگیری با پشتیبانی تماس بگیرید.",
    };
  }

  if (requiresStepUp) {
    const submittedName = normalizeComparableName(stepUpFullName);
    const registeredFull = normalizeComparableName(adapter.getUserFullName(user));
    const registeredParts = normalizeComparableName(
      `${adapter.getUserFirstName(user)} ${adapter.getUserLastName(user)}`
    );
    const stepUpMatched = Boolean(
      submittedName.length >= 2 &&
        (submittedName === registeredFull || submittedName === registeredParts)
    );
    if (!submittedName) {
      await adapter.recordRecoveryAudit({
        userId: adapter.getUserId(user),
        phone: normalizedPhone,
        eventType: "STEP_UP_REQUIRED",
        clientIp,
        deviceHint,
        details: { combinedFailures },
      });
      return {
        ok: false,
        status: 403,
        code: "STEP_UP_REQUIRED",
        requiresStepUp: true,
        challengeType: "REGISTERED_FULL_NAME",
        message: "برای امنیت بیشتر پس از تلاش‌های قبلی، نام و نام خانوادگی ثبت‌شده در پروفایل خود را نیز وارد کنید.",
      };
    }
    if (!stepUpMatched) {
      const nextCount = combinedFailures + 1;
      const lockedUntilMs = nextCount >= RECOVERY_BLOCK_THRESHOLD ? nowMs + RECOVERY_BLOCK_MS : 0;
      await Promise.all([
        adapter.saveAttemptState(ipKey, {
          phoneHash,
          clientIp,
          failedCount: nextCount,
          suspiciousScore: nextCount + 1,
          lockedUntilMs,
          lastAttemptMs: nowMs,
        }),
        adapter.saveAttemptState(phoneKey, {
          phoneHash,
          clientIp,
          failedCount: nextCount,
          suspiciousScore: nextCount + 1,
          lockedUntilMs,
          lastAttemptMs: nowMs,
        }),
        adapter.recordRecoveryAudit({
          userId: adapter.getUserId(user),
          phone: normalizedPhone,
          eventType: lockedUntilMs > 0 ? "TEMP_BLOCKED" : "STEP_UP_FAILED",
          clientIp,
          deviceHint,
          details: { failedCount: nextCount, blocked: lockedUntilMs > 0 },
        }),
      ]);
      return {
        ok: false,
        status: lockedUntilMs > 0 ? 429 : 403,
        code: lockedUntilMs > 0 ? "RECOVERY_TEMP_BLOCKED" : "STEP_UP_FAILED",
        requiresStepUp: lockedUntilMs === 0,
        retryAfterSeconds: lockedUntilMs > 0 ? Math.ceil(RECOVERY_BLOCK_MS / 1000) : 0,
        message: lockedUntilMs > 0
          ? "بررسی تکمیلی ناموفق بود و بازیابی موقتاً مسدود شد."
          : "نام و نام خانوادگی واردشده با مشخصات حساب مطابقت ندارد.",
      };
    }
  }

  // Clear attempts on verified match
  await Promise.all([
    adapter.clearAttemptState(ipKey),
    adapter.clearAttemptState(phoneKey),
  ]);

  let updatedUser = user;
  if (cleanNewPw.length >= 8) {
    updatedUser = await adapter.updateRecoveredPassword(user, hashPasswordFn(cleanNewPw));
  }

  const restoredBundle = await adapter.buildRestoredSessionBundle(updatedUser);

  await adapter.recordRecoveryAudit({
    userId: adapter.getUserId(updatedUser),
    phone: normalizedPhone,
    eventType: "VERIFY_SUCCESS",
    clientIp,
    deviceHint,
    details: {
      passwordReset: cleanNewPw.length >= 8,
      stepUpUsed: requiresStepUp,
      restoredMembershipsCount: (restoredBundle.restoredMemberships || []).length,
      restoredSectionMembershipsCount: (restoredBundle.restoredSectionMemberships || []).length,
    },
  });

  const safePayload = stripSensitiveIdentityFields({
    ...restoredBundle,
    recovered: true,
    recoveryMethod: "IDENTITY_WITHOUT_OTP",
    passwordUpdated: cleanNewPw.length >= 8,
  });

  return {
    ok: true,
    status: 200,
    data: safePayload,
  };
}
