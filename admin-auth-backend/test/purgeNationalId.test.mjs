import assert from "node:assert/strict";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import test from "node:test";
import {
  collectNationalIdStats,
  purgeNationalIdFromState,
  runPurgeCli,
} from "../scripts/purge-national-id.mjs";
import {
  stripSensitiveIdentityFields,
  verifyIdentityRecoveryFlow,
} from "../src/recoveryModule.mjs";

function makeTempStore(initialState) {
  const dir = fs.mkdtempSync(path.join(os.tmpdir(), "mok-nid-purge-"));
  const storePath = path.join(dir, "admin-auth-store.json");
  fs.writeFileSync(storePath, JSON.stringify(initialState, null, 2), "utf8");
  return { dir, storePath };
}

test("purge-national-id dry-run reports counts without modifying store", () => {
  const initial = {
    users: {
      "09120000001": {
        userId: "u_1",
        firstName: "سارا",
        lastName: "احمدی",
        phone: "09120000001",
        nationalId: "0012345679",
        profileMeta: { nationalId: "0012345679", national_id: "0012345679", city: "تهران" },
      },
    },
    admins: {
      editor: {
        username: "editor",
        role: "Content Manager",
        nationalCode: "0012345679",
      },
    },
    identityChangeRequests: [
      { id: "idchg_1", oldPhone: "09120000001", newPhone: "09120000002", nationalIdDigest: "abc123" },
    ],
    tickets: [{ id: "t_1", title: "پشتیبانی" }],
  };
  const { dir, storePath } = makeTempStore(initial);
  try {
    const res = runPurgeCli(["--store", storePath]);
    assert.equal(res.ok, true);
    assert.equal(res.mode, "dry-run");
    assert.equal(res.counts.users, 1);
    assert.equal(res.counts.admins, 1);
    assert.equal(res.counts.identityChangeRequests, 1);
    assert.equal(res.counts.profileMeta, 2);
    assert.equal(res.counts.totalFields, 5);
    assert.equal(res.backupPath, "");
    const after = JSON.parse(fs.readFileSync(storePath, "utf8"));
    assert.equal(after.users["09120000001"].nationalId, "0012345679");
  } finally {
    fs.rmSync(dir, { recursive: true, force: true });
  }
});

test("purge-national-id apply backs up, deletes only national ID keys, and supports rollback", () => {
  const initial = {
    users: {
      "09120000001": {
        userId: "u_1",
        firstName: "سارا",
        lastName: "احمدی",
        phone: "09120000001",
        nationalId: "0012345679",
        national_id: "0012345679",
        profileMeta: { nationalId: "0012345679", city: "تهران" },
      },
    },
    admins: {
      editor: { username: "editor", role: "Content Manager", nationalCode: "0012345679" },
    },
    deletedAdmins: {
      old: { username: "old", nationalCode: "0099999999" },
    },
    identityChangeRequests: [
      { id: "idchg_1", newPhone: "09120000002", nationalIdDigest: "digest_xyz", reason: "تغییر شماره" },
    ],
    recoveryRequests: [
      { id: "rec_1", nationalId: "0012345679", status: "DONE" },
    ],
    tickets: [{ id: "t_1", title: "درخواست فعال" }],
  };
  const { dir, storePath } = makeTempStore(initial);
  try {
    const applied = runPurgeCli(["--store", storePath, "--apply"]);
    assert.equal(applied.ok, true);
    assert.equal(applied.mode, "apply");
    assert.ok(applied.backupPath && fs.existsSync(applied.backupPath));
    assert.equal(applied.removed.totalFields, 7);

    const cleaned = JSON.parse(fs.readFileSync(storePath, "utf8"));
    assert.equal(collectNationalIdStats(cleaned).totalFields, 0);
    assert.equal(cleaned.users["09120000001"].firstName, "سارا");
    assert.equal(cleaned.users["09120000001"].profileMeta.city, "تهران");
    assert.equal(cleaned.admins.editor.role, "Content Manager");
    assert.equal(cleaned.identityChangeRequests[0].reason, "تغییر شماره");
    assert.equal(cleaned.tickets[0].title, "درخواست فعال");

    const rolledBack = runPurgeCli(["--store", storePath, "--rollback", applied.backupPath]);
    assert.equal(rolledBack.ok, true);
    assert.equal(rolledBack.mode, "rollback");
    const restored = JSON.parse(fs.readFileSync(storePath, "utf8"));
    assert.equal(restored.users["09120000001"].nationalId, "0012345679");
  } finally {
    fs.rmSync(dir, { recursive: true, force: true });
  }
});

test("purgeNationalIdFromState and stripSensitiveIdentityFields remove keys completely", () => {
  const dirty = {
    userId: "u_1",
    nationalId: "0012345679",
    national_id: "0012345679",
    nationalCode: "0012345679",
    nationalIdDigest: "deadbeef",
    nested: { nationalId: "0012345679", keep: true },
  };
  const stripped = stripSensitiveIdentityFields(dirty);
  assert.equal("nationalId" in stripped, false);
  assert.equal("national_id" in stripped, false);
  assert.equal("nationalCode" in stripped, false);
  assert.equal("nationalIdDigest" in stripped, false);
  assert.equal("nationalId" in stripped.nested, false);
  assert.equal(stripped.nested.keep, true);

  const { cleanedState } = purgeNationalIdFromState({ users: { a: { userId: "a", nationalId: "123" } } });
  assert.equal("nationalId" in cleanedState.users.a, false);
});

test("verifyIdentityRecoveryFlow verifies using phone + fullName without national ID", async () => {
  const attempts = new Map();
  const audits = [];
  const user = {
    userId: "u_42",
    firstName: "علی",
    lastName: "رضایی",
    fullName: "علی رضایی",
    phone: "09121234567",
    isRevoked: false,
    passwordHash: "old_hash",
  };
  const adapter = {
    getAttemptState: async (k) => attempts.get(k) || { failedCount: 0, suspiciousScore: 0, lockedUntilMs: 0, lastAttemptMs: 0 },
    saveAttemptState: async (k, s) => { attempts.set(k, s); },
    clearAttemptState: async (k) => { attempts.delete(k); },
    findUserByPhone: async (p) => (p === user.phone ? user : null),
    isUserRevoked: (u) => Boolean(u.isRevoked),
    getUserId: (u) => u.userId,
    getUserFullName: (u) => u.fullName,
    getUserFirstName: (u) => u.firstName,
    getUserLastName: (u) => u.lastName,
    updateRecoveredPassword: async (u, pwHash) => { u.passwordHash = pwHash; return u; },
    buildRestoredSessionBundle: async (u) => ({
      session: { userId: u.userId, phone: u.phone, fullName: u.fullName },
      restoredMemberships: [{ id: "m_1" }],
      restoredSectionMemberships: [],
    }),
    recordRecoveryAudit: async (entry) => { audits.push(entry); },
  };
  const baseDeps = {
    adapter,
    normalizePhoneFn: (p) => String(p || "").replace(/\D/g, ""),
    isStrictMobileFn: (p) => (/^09\d{9}$/.test(String(p || "")) ? String(p) : null),
    hashPasswordFn: (pw) => `hashed:${pw}`,
    clientIp: "127.0.0.1",
  };

  const missingName = await verifyIdentityRecoveryFlow({ ...baseDeps, phone: "09121234567", fullName: "" });
  assert.equal(missingName.ok, false);
  assert.equal(missingName.code, "MISSING_FULL_NAME");

  const mismatch = await verifyIdentityRecoveryFlow({ ...baseDeps, phone: "09121234567", fullName: "حسین کریمی" });
  assert.equal(mismatch.ok, false);
  assert.equal(mismatch.code, "RECOVERY_IDENTITY_MISMATCH");

  const okRes = await verifyIdentityRecoveryFlow({
    ...baseDeps,
    phone: "09121234567",
    fullName: "علی رضایی",
    newPassword: "NewStrongPassword123",
    confirmPassword: "NewStrongPassword123",
  });
  assert.equal(okRes.ok, true);
  assert.equal(okRes.data.recovered, true);
  assert.equal(okRes.data.passwordUpdated, true);
  assert.equal(user.passwordHash, "hashed:NewStrongPassword123");
  assert.ok(audits.some((a) => a.eventType === "VERIFY_SUCCESS"));
});
