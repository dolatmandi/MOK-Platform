import test from "node:test";
import assert from "node:assert/strict";
import fs from "node:fs";
import path from "node:path";
import os from "node:os";
import { BtmoAuthService, hashPassword, PRIMARY_OWNER_IDENTITY } from "../src/authCore.mjs";
import { createBtmoHttpServer } from "../src/server.mjs";
import { runSecondaryOwnerMigration } from "../scripts/remove-secondary-owners.mjs";

function setupPrimaryOwnerService() {
  const tmpDir = fs.mkdtempSync(path.join(os.tmpdir(), "mok-rbac-mgmt-"));
  const storePath = path.join(tmpDir, "store.json");
  const service = new BtmoAuthService({
    storePath,
    tokenSecret: "mok_test_rbac_hierarchy_secret_key_2026_64chars",
  });
  service.bootstrapOwnerIfNeeded({
    username: "admin",
    initialPassword: "BootstrapTempPass#2026!",
  });
  const initLogin = service.loginAdmin({
    username: "admin",
    password: "BootstrapTempPass#2026!",
  });
  assert.equal(initLogin.ok, true);
  const rotated = service.changePassword({
    token: initLogin.data.token,
    newPassword: "PrimaryOwnerStrongPass#2026!",
    confirmPassword: "PrimaryOwnerStrongPass#2026!",
  });
  assert.equal(rotated.ok, true);
  assert.equal(rotated.data.isPrimaryOwner, true);
  return { service, storePath, primaryToken: rotated.data.token };
}

test("Sole Primary Owner identification & protection + Secondary Owner subordination", () => {
  const { service, storePath, primaryToken } = setupPrimaryOwnerService();

  // Inject a legacy Secondary Owner in persisted state and reload to simulate pre-existing duplicate Owner records
  const raw = JSON.parse(fs.readFileSync(storePath, "utf8"));
  raw.admins.extra_owner = {
    username: "extra_owner",
    role: "Owner",
    permissions: ["ALL"],
    displayTitle: "مالک فرعی سابق",
    isRevoked: false,
    mustChangePassword: false,
    passwordHash: hashPassword("SecondaryOwnerPass#2026!"),
    tokenVersion: 1,
    createdAt: new Date().toISOString(),
    updatedAt: new Date().toISOString(),
  };
  fs.writeFileSync(storePath, JSON.stringify(raw, null, 2));

  const reloaded = new BtmoAuthService({
    storePath,
    tokenSecret: "mok_test_rbac_hierarchy_secret_key_2026_64chars",
  });

  // Primary Owner login works cleanly and identifies canonical fields
  const primarySession = reloaded.getSession({ token: primaryToken });
  assert.equal(primarySession.ok, true);
  assert.equal(primarySession.data.isPrimaryOwner, true);
  assert.equal(primarySession.data.adminTier, 100);
  assert.equal(primarySession.data.phone, PRIMARY_OWNER_IDENTITY.phone);

  // Secondary Owner login works, but does NOT get primary owner privileges
  const secLogin = reloaded.loginAdmin({
    username: "extra_owner",
    password: "SecondaryOwnerPass#2026!",
  });
  assert.equal(secLogin.ok, true);
  assert.equal(secLogin.data.isPrimaryOwner, false);
  assert.equal(secLogin.data.adminTier, 85);
  const secToken = secLogin.data.token;

  // Secondary Owner CANNOT list audit logs, CANNOT view or modify Primary Owner, CANNOT create another Owner
  assert.equal(reloaded.listAuditLogs({ token: secToken }).status, 403);
  assert.equal(reloaded.getAdminDetails({ token: secToken, targetUsername: "admin" }).status, 403);
  assert.equal(
    reloaded.updateAdminRole({ token: secToken, targetUsername: "admin", newRole: "Admin" }).status,
    403
  );
  assert.equal(
    reloaded.setAdminAccountStatus({ token: secToken, targetUsername: "admin", action: "SUSPEND" }).status,
    403
  );
  assert.equal(
    reloaded.resetAdminPassword({
      token: secToken,
      targetUsername: "admin",
      newPassword: "HackerPassword#2026!",
      confirmPassword: "HackerPassword#2026!",
    }).status,
    403
  );
  assert.equal(
    reloaded.removeAdmin({ token: secToken, targetUsername: "admin" }).status,
    403
  );
  assert.equal(
    reloaded.createAdmin({
      token: secToken,
      username: "another_owner",
      password: "StrongPassword#2026!",
      role: "Owner",
    }).status,
    403
  );
  // Secondary Owner listing must NEVER include Primary Owner
  const secList = reloaded.listAdmins({ token: secToken });
  assert.equal(secList.ok, true);
  assert.equal(secList.data.admins.some((a) => a.username === "admin" || a.isPrimaryOwner), false);

  // Primary Owner CAN see both accounts, CAN demote Secondary Owner, suspend, reset password, and delete
  const priList = reloaded.listAdmins({ token: primaryToken });
  assert.equal(priList.ok, true);
  const priEntry = priList.data.admins.find((a) => a.username === "admin");
  const secEntry = priList.data.admins.find((a) => a.username === "extra_owner");
  assert.equal(priEntry?.isPrimaryOwner, true);
  assert.equal(priEntry?.canManage, false);
  assert.equal(secEntry?.isPrimaryOwner, false);
  assert.equal(secEntry?.canManage, true);

  const demoted = reloaded.updateAdminRole({
    token: primaryToken,
    targetUsername: "extra_owner",
    newRole: "Org Manager",
    permissions: ["PAGES", "REQUESTS"],
  });
  assert.equal(demoted.ok, true);
  assert.equal(demoted.data.role, "Org Manager");

  // Primary Owner CAN delete subordinate Secondary Owner cleanly
  const removedSec = reloaded.removeAdmin({ token: primaryToken, targetUsername: "extra_owner" });
  assert.equal(removedSec.ok, true);
});

test("Hierarchical RBAC: Tier-1 Admin manages lower managers only & cannot self-escalate", () => {
  const { service, primaryToken } = setupPrimaryOwnerService();

  // Primary Owner creates Tier-1 Admin, Org Manager, Content Manager, and another peer Tier-1 Admin
  assert.equal(
    service.createAdmin({
      token: primaryToken,
      username: "tier1_sara",
      password: "Tier1AdminPass#2026!",
      role: "Admin",
      permissions: ["PAGES", "NEWS", "TICKETS", "USERS"],
    }).status,
    201
  );
  assert.equal(
    service.createAdmin({
      token: primaryToken,
      username: "tier1_peer",
      password: "PeerAdminPass#2026!",
      role: "Admin",
      permissions: ["PAGES"],
    }).status,
    201
  );
  assert.equal(
    service.createAdmin({
      token: primaryToken,
      username: "org_reza",
      password: "OrgManagerPass#2026!",
      role: "Org Manager",
      permissions: ["PAGES", "REQUESTS"],
    }).status,
    201
  );

  // Tier-1 Sara completes first login & password rotation
  const saraBoot = service.loginAdmin({ username: "tier1_sara", password: "Tier1AdminPass#2026!" });
  const saraToken = service.changePassword({
    token: saraBoot.data.token,
    newPassword: "SaraFinalPass#2026!",
    confirmPassword: "SaraFinalPass#2026!",
  }).data.token;

  // Sara lists admins -> sees ONLY org_reza (never admin or tier1_peer or self)
  const saraList = service.listAdmins({ token: saraToken });
  assert.equal(saraList.ok, true);
  assert.deepEqual(
    saraList.data.admins.map((a) => a.username),
    ["org_reza"]
  );

  // Sara CANNOT manage Primary Owner or peer Admin
  assert.equal(service.getAdminDetails({ token: saraToken, targetUsername: "admin" }).status, 403);
  assert.equal(service.updateAdminRole({ token: saraToken, targetUsername: "tier1_peer", newRole: "Content Manager" }).status, 403);
  assert.equal(service.removeAdmin({ token: saraToken, targetUsername: "tier1_peer" }).status, 403);

  // Sara CANNOT escalate herself or create Admin/Owner
  assert.equal(service.updateAdminRole({ token: saraToken, targetUsername: "tier1_sara", newRole: "Owner" }).status, 403);
  assert.equal(service.updateOwnProfile({ token: saraToken, role: "Owner" }).status, 403);
  assert.equal(
    service.createAdmin({
      token: saraToken,
      username: "new_admin",
      password: "SomePassword#2026!",
      role: "Admin",
    }).status,
    403
  );

  // Sara CAN create & manage a Content Manager (lower tier)
  const createCm = service.createAdmin({
    token: saraToken,
    username: "cm_mina",
    password: "ContentMgrPass#2026!",
    role: "Content Manager",
    permissions: ["PAGES", "NEWS"],
  });
  assert.equal(createCm.status, 201);
  assert.equal(createCm.data.role, "Content Manager");

  // Cannot escalate cm_mina to Admin (same tier as Sara)
  assert.equal(
    service.updateAdminRole({ token: saraToken, targetUsername: "cm_mina", newRole: "Admin" }).status,
    403
  );

  // Content Manager gets 403 on all admin management APIs
  const minaBoot = service.loginAdmin({ username: "cm_mina", password: "ContentMgrPass#2026!" });
  const minaToken = service.changePassword({
    token: minaBoot.data.token,
    newPassword: "MinaFinalPass#2026!",
    confirmPassword: "MinaFinalPass#2026!",
  }).data.token;
  assert.equal(service.listAdmins({ token: minaToken }).status, 403);
  assert.equal(service.getAdminDetails({ token: minaToken, targetUsername: "org_reza" }).status, 403);
});

test("Password reset, username rename, suspend/restore/deactivate, session invalidation, and redacted audit logs", () => {
  const { service, storePath, primaryToken } = setupPrimaryOwnerService();

  service.createAdmin({
    token: primaryToken,
    username: "mgr_old",
    password: "InitialMgrPass#2026!",
    role: "Org Manager",
    permissions: ["PAGES", "TICKETS"],
    firstName: "علی",
    lastName: "رضایی",
  });
  const mgrInit = service.loginAdmin({ username: "mgr_old", password: "InitialMgrPass#2026!" });
  const mgrToken1 = service.changePassword({
    token: mgrInit.data.token,
    newPassword: "MgrActivePass1#2026!",
    confirmPassword: "MgrActivePass1#2026!",
  }).data.token;
  assert.equal(service.requireActiveAdmin(mgrToken1).ok, true);

  // 1. Primary Owner resets mgr_old password -> hashes cleanly, old session invalidated, secret never in DB or logs
  const newResetPass = "ResetSuperSecret#9876";
  const resetRes = service.resetAdminPassword({
    token: primaryToken,
    targetUsername: "mgr_old",
    newPassword: newResetPass,
    confirmPassword: newResetPass,
    requirePasswordChange: false,
  });
  assert.equal(resetRes.ok, true);
  assert.equal(resetRes.data.sessionsInvalidated, true);
  assert.equal(service.requireActiveAdmin(mgrToken1).status, 401);

  const mgrLoginAfterReset = service.loginAdmin({ username: "mgr_old", password: newResetPass });
  assert.equal(mgrLoginAfterReset.ok, true);
  const mgrToken2 = mgrLoginAfterReset.data.token;

  // Verify raw store and audit logs NEVER contain plaintext reset password
  const storeText = fs.readFileSync(storePath, "utf8");
  assert.equal(storeText.includes(newResetPass), false);
  assert.equal(storeText.includes("PrimaryOwnerStrongPass#2026!"), false);

  // 2. Rename username mgr_old -> mgr_new invalidates mgrToken2 & preserves account
  const renameRes = service.updateAdminRole({
    token: primaryToken,
    targetUsername: "mgr_old",
    newUsername: "mgr_new",
    displayTitle: "مدیر renamed",
  });
  assert.equal(renameRes.ok, true);
  assert.equal(renameRes.data.username, "mgr_new");
  assert.equal(service.requireActiveAdmin(mgrToken2).status, 401);
  const mgrLoginRenamed = service.loginAdmin({ username: "mgr_new", password: newResetPass });
  assert.equal(mgrLoginRenamed.ok, true);
  const mgrToken3 = mgrLoginRenamed.data.token;

  // 3. Suspend blocks login & existing token; Restore re-enables login
  const suspendRes = service.setAdminAccountStatus({
    token: primaryToken,
    targetUsername: "mgr_new",
    action: "SUSPEND",
    reason: "بررسی دوره‌ای",
  });
  assert.equal(suspendRes.ok, true);
  assert.equal(suspendRes.data.accountStatus, "SUSPENDED");
  assert.equal(service.requireActiveAdmin(mgrToken3).status, 401);
  const suspendedLogin = service.loginAdmin({ username: "mgr_new", password: newResetPass });
  assert.equal(suspendedLogin.ok, false);
  assert.equal(suspendedLogin.status, 403);
  assert.equal(suspendedLogin.code, "ADMIN_SUSPENDED");

  const restoreRes = service.setAdminAccountStatus({
    token: primaryToken,
    targetUsername: "mgr_new",
    action: "RESTORE",
  });
  assert.equal(restoreRes.ok, true);
  assert.equal(restoreRes.data.accountStatus, "ACTIVE");
  assert.equal(service.loginAdmin({ username: "mgr_new", password: newResetPass }).ok, true);

  // Audit logs exist & have result + actorId
  const logs = service.listAuditLogs({ token: primaryToken }).data.logs;
  const resetAudit = logs.find((l) => l.action === "ADMIN_PASSWORD_RESET" && l.targetId === "mgr_old");
  assert.ok(resetAudit);
  assert.equal(resetAudit.result, "SUCCESS");
  assert.ok(resetAudit.actorId);
});

test("Account deletion checks dependencies (soft-delete preserves audit logs & tickets) & HTTP API endpoints work", async () => {
  const { service, primaryToken } = setupPrimaryOwnerService();
  const server = createBtmoHttpServer(service);
  await new Promise((resolve) => server.listen(0, "127.0.0.1", resolve));
  const addr = server.address();
  const baseUrl = `http://127.0.0.1:${addr.port}`;

  try {
    // Register & verify a user promoted to Admin with a ticket dependency
    const reg = service.registerUser({
      firstName: "حسین",
      lastName: "احمدی",
      phone: "09123334455",
      nationalId: "0012345679",
      password: "UserStrongPass#2026!",
      confirmPassword: "UserStrongPass#2026!",
    });
    assert.equal(reg.ok, true);
    service.setUserRole({
      token: primaryToken,
      phoneOrUserId: "09123334455",
      newRole: "Admin",
      verifyPhone: true,
    });
    service.submitUserRequest({
      token: reg.data.token,
      userName: "حسین احمدی",
      phone: "09123334455",
      requestType: "SUPPORT",
      targetTitle: "تیکت تست",
      description: "نیازمند بررسی",
    });

    // HTTP GET details
    const detailResp = await fetch(`${baseUrl}/api/admin/admins/${encodeURIComponent("09123334455")}`, {
      headers: { Authorization: `Bearer ${primaryToken}` },
    });
    assert.equal(detailResp.status, 200);
    const detailJson = await detailResp.json();
    assert.equal(detailJson.admin.username, "09123334455");
    assert.ok(detailJson.dependencies.total > 0);

    // HTTP POST password reset
    const passResp = await fetch(`${baseUrl}/api/admin/admins/${encodeURIComponent("09123334455")}/password`, {
      method: "POST",
      headers: {
        Authorization: `Bearer ${primaryToken}`,
        "Content-Type": "application/json",
      },
      body: JSON.stringify({
        newPassword: "NewAdminPassFromHttp#2026!",
        confirmPassword: "NewAdminPassFromHttp#2026!",
      }),
    });
    assert.equal(passResp.status, 200);

    // HTTP POST status suspend
    const statusResp = await fetch(`${baseUrl}/api/admin/admins/${encodeURIComponent("09123334455")}/status`, {
      method: "POST",
      headers: {
        Authorization: `Bearer ${primaryToken}`,
        "Content-Type": "application/json",
      },
      body: JSON.stringify({ action: "SUSPEND", reason: "تست تعلیق HTTP" }),
    });
    assert.equal(statusResp.status, 200);
    const statusJson = await statusResp.json();
    assert.equal(statusJson.accountStatus, "SUSPENDED");

    // HTTP DELETE mode=DELETE_ACCOUNT -> soft deletes due to historical request/audit dependencies
    const delResp = await fetch(`${baseUrl}/api/admin/admins/${encodeURIComponent("09123334455")}?mode=DELETE_ACCOUNT`, {
      method: "DELETE",
      headers: { Authorization: `Bearer ${primaryToken}` },
    });
    assert.equal(delResp.status, 200);
    const delJson = await delResp.json();
    assert.equal(delJson.softDeleted, true);
    assert.ok(delJson.dependencyCount > 0);

    // Soft-deleted user can no longer log in, while audit logs remain preserved
    const loginDeleted = service.loginUser({ phone: "09123334455", password: "NewAdminPassFromHttp#2026!" });
    assert.equal(loginDeleted.ok, false);
    const logs = service.listAuditLogs({ token: primaryToken }).data.logs;
    assert.ok(logs.some((l) => l.action === "ADMIN_DELETE_SOFT" && l.targetId === "09123334455"));

    // Repeat GET or DELETE on already soft-deleted admin returns standardized 404 ADMIN_NOT_FOUND
    const repeatGet = await fetch(`${baseUrl}/api/admin/admins/${encodeURIComponent("09123334455")}`, {
      headers: { Authorization: `Bearer ${primaryToken}` },
    });
    assert.equal(repeatGet.status, 404);
    const repeatGetJson = await repeatGet.json();
    assert.equal(repeatGetJson.error, "ADMIN_NOT_FOUND");

    const repeatDel = await fetch(`${baseUrl}/api/admin/admins/${encodeURIComponent("09123334455")}?mode=DELETE_ACCOUNT`, {
      method: "DELETE",
      headers: { Authorization: `Bearer ${primaryToken}` },
    });
    assert.equal(repeatDel.status, 404);
    const repeatDelJson = await repeatDel.json();
    assert.equal(repeatDelJson.error, "ADMIN_NOT_FOUND");
  } finally {
    await new Promise((resolve) => server.close(resolve));
  }
});

test("Stable ID, @username, +98 phone, key-mismatched legacy records, and post-rename deletion work consistently without Admin Not Found", async () => {
  const { service, storePath, primaryToken } = setupPrimaryOwnerService();
  const server = createBtmoHttpServer(service);
  await new Promise((resolve) => server.listen(0, "127.0.0.1", resolve));
  const addr = server.address();
  const baseUrl = `http://127.0.0.1:${addr.port}`;

  try {
    // 1. Create ADMIN_ACCOUNT, rename username, and verify operations using original stable ID + trailing slash
    const created = service.createAdmin({
      token: primaryToken,
      username: "mgr_stable_orig",
      password: "StableAdminPass#2026!",
      role: "Content Manager",
      permissions: ["PAGES"],
      phone: "09125556677",
    });
    assert.equal(created.ok, true);
    const stableId = created.data.id;
    assert.ok(stableId);

    const renamed = service.updateAdminRole({
      token: primaryToken,
      targetUsername: stableId,
      newUsername: "mgr_stable_renamed",
      newRole: "Org Manager",
      permissions: ["PAGES", "EVENTS"],
    });
    assert.equal(renamed.ok, true);
    assert.equal(renamed.data.id, stableId);
    assert.equal(renamed.data.username, "mgr_stable_renamed");

    // Lookup details by stableId via HTTP even with @ prefix or +98 phone
    const detailById = await fetch(`${baseUrl}/api/admin/admins/${encodeURIComponent(stableId)}`, {
      headers: { Authorization: `Bearer ${primaryToken}` },
    });
    assert.equal(detailById.status, 200);
    const detailByPhone = await fetch(`${baseUrl}/api/admin/admins/${encodeURIComponent("+989125556677")}`, {
      headers: { Authorization: `Bearer ${primaryToken}` },
    });
    assert.equal(detailByPhone.status, 200);

    // Clean hard delete of renamed ADMIN_ACCOUNT by stableId (passed via path and query)
    const delById = await fetch(
      `${baseUrl}/api/admin/admins/${encodeURIComponent(stableId)}?mode=DELETE_ACCOUNT&targetId=${encodeURIComponent(stableId)}`,
      {
        method: "DELETE",
        headers: { Authorization: `Bearer ${primaryToken}` },
      }
    );
    assert.equal(delById.status, 200);
    const delByIdJson = await delById.json();
    assert.equal(delByIdJson.removed, true);
    assert.equal(delByIdJson.mode, "DELETE_ACCOUNT");

    // Must be gone from listAdmins (both memory and persisted state)
    const afterDeleteList = service.listAdmins({ token: primaryToken }).data.admins;
    assert.equal(afterDeleteList.some((a) => a.id === stableId || a.username === "mgr_stable_renamed"), false);

    // 2. Inject legacy key-mismatched admin record (storage key != username != id)
    const raw = JSON.parse(fs.readFileSync(storePath, "utf8"));
    raw.admins["legacy_mismatched_key_99"] = {
      id: "adm_legacy_99",
      username: "LegacyAdmin99",
      publicUsername: "legacy_pub_99",
      phone: "09127778899",
      role: "Content Manager",
      permissions: ["PAGES"],
      isRevoked: false,
      mustChangePassword: false,
      passwordHash: hashPassword("LegacyStrongPass#2026!"),
      tokenVersion: 1,
      createdAt: new Date().toISOString(),
      updatedAt: new Date().toISOString(),
    };
    fs.writeFileSync(storePath, JSON.stringify(raw, null, 2));

    const reloaded = new BtmoAuthService({
      storePath,
      tokenSecret: "mok_test_rbac_hierarchy_secret_key_2026_64chars",
    });

    const listWithLegacy = reloaded.listAdmins({ token: primaryToken }).data.admins;
    assert.equal(listWithLegacy.some((a) => a.id === "adm_legacy_99"), true);

    const removeLegacy = reloaded.removeAdmin({
      token: primaryToken,
      targetUsername: "adm_legacy_99",
      targetId: "adm_legacy_99",
      mode: "REMOVE",
    });
    assert.equal(removeLegacy.ok, true);
    assert.equal(
      reloaded.listAdmins({ token: primaryToken }).data.admins.some((a) => a.id === "adm_legacy_99"),
      false
    );

    // 3. Soft-deleted standalone ADMIN_ACCOUNT (with dependency) must stay hidden from listAdmins and return 404 thereafter
    const softAdmin = reloaded.createAdmin({
      token: primaryToken,
      username: "mgr_with_dep",
      password: "DepAdminPass#2026!",
      role: "Content Manager",
      permissions: ["PAGES"],
    });
    assert.equal(softAdmin.ok, true);
    reloaded.updateAdminRole({
      token: primaryToken,
      targetUsername: softAdmin.data.id,
      newRole: "Org Manager",
    }); // creates audit log dependency referencing mgr_with_dep

    const softDel = reloaded.removeAdmin({
      token: primaryToken,
      targetId: softAdmin.data.id,
      mode: "DELETE_ACCOUNT",
    });
    assert.equal(softDel.ok, true);
    assert.equal(softDel.data.softDeleted, true);
    assert.equal(
      reloaded.listAdmins({ token: primaryToken }).data.admins.some((a) => a.id === softAdmin.data.id),
      false
    );
    const lookupSoftDeleted = reloaded.getAdminDetails({
      token: primaryToken,
      targetUsername: softAdmin.data.id,
    });
    assert.equal(lookupSoftDeleted.ok, false);
    assert.equal(lookupSoftDeleted.status, 404);
    assert.equal(lookupSoftDeleted.code, "ADMIN_NOT_FOUND");

    // 4. Regular USER promoted to Admin without phone can still be found & removed by stable userId
    const raw2 = JSON.parse(fs.readFileSync(storePath, "utf8"));
    raw2.users["usr_nophone_admin"] = {
      userId: "usr_nophone_admin",
      firstName: "کاربر",
      lastName: "بدون تلفن",
      phone: "",
      phoneVerified: true,
      role: "Admin",
      permissions: ["PAGES"],
      tokenVersion: 1,
      isRevoked: false,
      createdAt: new Date().toISOString(),
      updatedAt: new Date().toISOString(),
    };
    fs.writeFileSync(storePath, JSON.stringify(raw2, null, 2));
    const reloaded2 = new BtmoAuthService({
      storePath,
      tokenSecret: "mok_test_rbac_hierarchy_secret_key_2026_64chars",
    });
    const noPhoneCard = reloaded2
      .listAdmins({ token: primaryToken })
      .data.admins.find((a) => a.id === "usr_nophone_admin");
    assert.ok(noPhoneCard);
    assert.ok(noPhoneCard.username);

    const removeNoPhone = reloaded2.removeAdmin({
      token: primaryToken,
      targetUsername: noPhoneCard.id,
      targetId: noPhoneCard.id,
      mode: "REMOVE",
    });
    assert.equal(removeNoPhone.ok, true);
    assert.equal(removeNoPhone.data.preservedUserAccount, true);
    assert.equal(reloaded2.state.users["usr_nophone_admin"].role, "USER");
    assert.equal(
      reloaded2.listAdmins({ token: primaryToken }).data.admins.some((a) => a.id === "usr_nophone_admin"),
      false
    );

    // Primary Owner cannot remove self, and Secondary Owner cannot delete Primary Owner
    const primarySelfDeleteAttempt = reloaded2.removeAdmin({
      token: primaryToken,
      targetUsername: "owner_primary_admin",
      targetId: "owner_primary_admin",
      mode: "DELETE_ACCOUNT",
    });
    assert.equal(primarySelfDeleteAttempt.ok, false);
    assert.equal(primarySelfDeleteAttempt.status, 403);
    assert.equal(primarySelfDeleteAttempt.code, "CANNOT_REMOVE_SELF");

    const tierAdminCreate = reloaded2.createAdmin({
      token: primaryToken,
      username: "tier_admin_check",
      password: "TierAdminPass#2026!",
      role: "Admin",
      permissions: ["USERS", "PAGES"],
    });
    assert.equal(tierAdminCreate.ok, true);
    const tierLoginTemp = reloaded2.loginAdmin({
      username: "tier_admin_check",
      password: "TierAdminPass#2026!",
    });
    assert.equal(tierLoginTemp.ok, true);
    reloaded2.changePassword({
      token: tierLoginTemp.data.token,
      newPassword: "NewTierAdminPass#2026!",
      confirmPassword: "NewTierAdminPass#2026!",
    });
    const tierAdminLogin = reloaded2.loginAdmin({
      username: "tier_admin_check",
      password: "NewTierAdminPass#2026!",
    });
    assert.equal(tierAdminLogin.ok, true);
    const primaryDeleteBySub = reloaded2.removeAdmin({
      token: tierAdminLogin.data.token,
      targetUsername: "owner_primary_admin",
      targetId: "owner_primary_admin",
      mode: "DELETE_ACCOUNT",
    });
    assert.equal(primaryDeleteBySub.ok, false);
    assert.equal(primaryDeleteBySub.status, 403);
    assert.equal(primaryDeleteBySub.code, "PRIMARY_OWNER_PROTECTED");
  } finally {
    await new Promise((resolve) => server.close(resolve));
  }
});

test("CRITICAL: two colliding Secondary Owners are subordinate, deletable via DELETE_ACCOUNT (with soft-delete scrubbing & token revocation), isolated from Primary Owner, and handled by read-only dry-run/apply migration", async () => {
  const { storePath, primaryToken } = setupPrimaryOwnerService();
  const secret = "mok_test_rbac_hierarchy_secret_key_2026_64chars";

  // Seed persisted store with:
  // 1) Primary Owner phone-linked user (09189282867)
  // 2) sec_owner_1 (ADMIN_ACCOUNT with stale isPrimaryOwner=true, colliding id="owner_primary_admin", colliding phone="09189282867", plus a ticket dependency)
  // 3) sec_owner_2 (USER_ROLE with role="Owner", phoneVerified=true, phone="09123334455", stale isPrimaryOwner=true, plus request/pushToken/forum auth)
  // 4) tier1_admin (Admin with USERS permission) & normal_user (USER)
  const raw = JSON.parse(fs.readFileSync(storePath, "utf8"));
  raw.users["09189282867"] = {
    userId: "u_soheil_primary",
    firstName: "soheildolatmandi",
    lastName: "",
    phone: "09189282867",
    phoneVerified: true,
    role: "Owner",
    permissions: ["ALL"],
    passwordHash: hashPassword("SoheilPhonePass#2026!"),
    tokenVersion: 1,
    isRevoked: false,
    createdAt: new Date().toISOString(),
    updatedAt: new Date().toISOString(),
  };
  raw.admins["sec_owner_1"] = {
    id: "owner_primary_admin",
    username: "sec_owner_1",
    publicUsername: "sec_owner_1_pub",
    firstName: "مالک فرعی",
    lastName: "اول",
    phone: "09189282867",
    linkedUserId: "u_soheil_primary",
    role: "Owner",
    isPrimaryOwner: true,
    permissions: ["ALL"],
    isRevoked: false,
    mustChangePassword: false,
    passwordHash: hashPassword("SecOwnerOnePass#2026!"),
    tokenVersion: 1,
    createdAt: new Date().toISOString(),
    updatedAt: new Date().toISOString(),
  };
  raw.users["09123334455"] = {
    userId: "u_sec_owner_2",
    firstName: "مالک فرعی",
    lastName: "دوم",
    phone: "09123334455",
    phoneVerified: true,
    nationalId: "0012345679",
    publicUsername: "sec_owner_2_pub",
    role: "Owner",
    isPrimaryOwner: true,
    permissions: ["ALL"],
    passwordHash: hashPassword("SecOwnerTwoPass#2026!"),
    tokenVersion: 1,
    isRevoked: false,
    createdAt: new Date().toISOString(),
    updatedAt: new Date().toISOString(),
  };
  raw.users["09129990011"] = {
    userId: "u_normal_member",
    firstName: "کاربر",
    lastName: "عادی",
    phone: "09129990011",
    phoneVerified: true,
    role: "USER",
    permissions: [],
    passwordHash: hashPassword("NormalUserPass#2026!"),
    tokenVersion: 1,
    isRevoked: false,
    createdAt: new Date().toISOString(),
    updatedAt: new Date().toISOString(),
  };
  raw.tickets = [
    ...(raw.tickets || []),
    {
      id: "tkt_sec1_dep",
      userId: "admin:sec_owner_1",
      userName: "sec_owner_1",
      subject: "سابقه تیکت مالک فرعی اول",
      status: "OPEN",
      createdAt: new Date().toISOString(),
    },
    {
      id: "tkt_sec2_dep",
      userId: "u_sec_owner_2",
      userName: "مالک فرعی دوم",
      subject: "سابقه تیکت مالک فرعی دوم",
      status: "OPEN",
      createdAt: new Date().toISOString(),
    },
  ];
  raw.pushTokens = [
    ...(raw.pushTokens || []),
    { actorId: "admin:admin", deviceToken: "fcm_primary_admin", platform: "ANDROID", valid: true },
    { actorId: "u_soheil_primary", deviceToken: "fcm_primary_phone", platform: "ANDROID", valid: true },
    { actorId: "admin:sec_owner_1", deviceToken: "fcm_sec1_device", platform: "ANDROID", valid: true },
    { actorId: "u_sec_owner_2", deviceToken: "fcm_sec2_device", platform: "ANDROID", valid: true },
  ];
  raw.portalConfig = {
    ...(raw.portalConfig || {}),
    mok_team_forum_access: {
      authorizedUserIds: ["admin:admin", "u_soheil_primary", "admin:sec_owner_1", "u_sec_owner_2"],
    },
  };
  fs.writeFileSync(storePath, JSON.stringify(raw, null, 2));

  // First test dry-run migration on a separate clone to confirm 0 byte mutations on --dry-run, then --apply
  const migDir = fs.mkdtempSync(path.join(os.tmpdir(), "mok-mig-verify-"));
  const migStore = path.join(migDir, "admin-auth-store.json");
  fs.copyFileSync(storePath, migStore);
  const originalBytes = fs.readFileSync(migStore);
  const dryRunRes = runSecondaryOwnerMigration({ storePath: migStore, apply: false, mode: "DELETE_ACCOUNT" });
  assert.equal(dryRunRes.ok, true);
  assert.equal(dryRunRes.dryRun, true);
  assert.equal(dryRunRes.secondaryOwnersFound.length, 2);
  assert.equal(dryRunRes.primaryOwner?.id, "owner_primary_admin");
  assert.equal(dryRunRes.backupPath, null);
  assert.deepEqual(fs.readFileSync(migStore), originalBytes, "dry-run must never mutate the target store file");

  const applyRes = runSecondaryOwnerMigration({ storePath: migStore, apply: true, mode: "DELETE_ACCOUNT" });
  assert.equal(applyRes.ok, true);
  assert.equal(applyRes.dryRun, false);
  assert.ok(applyRes.backupPath && fs.existsSync(applyRes.backupPath));
  assert.equal(applyRes.removed.length, 2);
  assert.equal(applyRes.remainingOwnersCount, 1);
  assert.equal(applyRes.remainingPrimaryOwner?.id, "owner_primary_admin");
  const invalidModeRes = runSecondaryOwnerMigration({ storePath: migStore, apply: false, mode: "NUKE" });
  assert.equal(invalidModeRes.ok, false);
  assert.equal(invalidModeRes.error, "INVALID_MODE");
  fs.rmSync(migDir, { recursive: true, force: true });

  // Now reload main store and verify _migrateState normalized IDs & protection
  const service = new BtmoAuthService({ storePath, tokenSecret: secret });
  assert.equal(service.state.admins.admin.id, "owner_primary_admin");
  assert.equal(service.state.admins.admin.isPrimaryOwner, true);
  assert.notEqual(service.state.admins.sec_owner_1.id, "owner_primary_admin");
  assert.equal(service.state.admins.sec_owner_1.isPrimaryOwner, false);
  const sec1Id = service.state.admins.sec_owner_1.id;

  // Verify phone-logged-in Primary Owner gets tier 100 and sec_owner_2 gets tier 85 (not legacy 0/1)
  const primaryPhoneLogin = service.loginUser({ phone: "09189282867", password: "SoheilPhonePass#2026!" });
  assert.equal(primaryPhoneLogin.ok, true);
  assert.equal(primaryPhoneLogin.data.isPrimaryOwner, true);
  assert.equal(primaryPhoneLogin.data.adminTier, 100);
  const primaryPhoneToken = primaryPhoneLogin.data.token;

  const sec1Login = service.loginAdmin({ username: "sec_owner_1", password: "SecOwnerOnePass#2026!" });
  assert.equal(sec1Login.ok, true);
  assert.equal(sec1Login.data.isPrimaryOwner, false);
  assert.equal(sec1Login.data.adminTier, 85);
  const sec1Token = sec1Login.data.token;

  const sec2Login = service.loginUser({ phone: "09123334455", password: "SecOwnerTwoPass#2026!" });
  assert.equal(sec2Login.ok, true);
  assert.equal(sec2Login.data.isPrimaryOwner, false);
  assert.equal(sec2Login.data.adminTier, 85);
  const sec2Token = sec2Login.data.token;

  // Primary Owner updateOwnProfile preserves id, isPrimaryOwner, and adminTier
  const ownProfileRes = service.updateOwnProfile({
    token: primaryToken,
    firstName: "soheildolatmandi",
    lastName: "",
  });
  assert.equal(ownProfileRes.ok, true);
  assert.equal(ownProfileRes.data.id, "owner_primary_admin");
  assert.equal(ownProfileRes.data.isPrimaryOwner, true);
  assert.equal(ownProfileRes.data.adminTier, 100);

  // Create Tier-1 Admin to verify non-primary admins cannot touch any Owner
  const tier1Create = service.createAdmin({
    token: primaryToken,
    username: "tier1_guard",
    password: "TierOneGuardPass#2026!",
    role: "Admin",
    permissions: ["USERS", "PAGES"],
  });
  assert.equal(tier1Create.ok, true);
  const tier1Temp = service.loginAdmin({ username: "tier1_guard", password: "TierOneGuardPass#2026!" });
  const tier1Rot = service.changePassword({
    token: tier1Temp.data.token,
    newPassword: "TierOneGuardNewPass#2026!",
    confirmPassword: "TierOneGuardNewPass#2026!",
  });
  const tier1Token = tier1Rot.data.token;

  // Neither Secondary Owner nor Tier-1 Admin can modify/delete Primary Owner or each other
  assert.equal(service.removeAdmin({ token: sec1Token, targetId: "owner_primary_admin", mode: "DELETE_ACCOUNT" }).status, 403);
  assert.equal(service.removeAdmin({ token: sec1Token, targetId: "u_sec_owner_2", mode: "DELETE_ACCOUNT" }).status, 403);
  assert.equal(service.removeAdmin({ token: sec2Token, targetId: sec1Id, mode: "DELETE_ACCOUNT" }).status, 403);
  assert.equal(service.updateAdminRole({ token: sec2Token, targetUsername: sec1Id, newRole: "Admin" }).status, 403);
  assert.equal(service.removeAdmin({ token: tier1Token, targetId: sec1Id, mode: "DELETE_ACCOUNT" }).status, 403);
  assert.equal(service.removeAdmin({ token: tier1Token, targetId: "u_sec_owner_2", mode: "DELETE_ACCOUNT" }).status, 403);

  // Non-primary cannot claim Primary Owner's reserved phone 09189282867 or promote a third user to Owner
  assert.equal(
    service.createAdmin({
      token: primaryToken,
      username: "hijack_phone_adm",
      password: "HijackPhonePass#2026!",
      role: "Admin",
      permissions: ["PAGES"],
      phone: "09189282867",
    }).status,
    403
  );
  assert.equal(
    service.updateAdminRole({ token: primaryToken, targetUsername: tier1Create.data.id, phone: "09189282867" }).status,
    403
  );
  const tier1OwnAttempt = service.updateOwnAdminProfile({
    token: tier1Token,
    firstName: "ShouldNotPersist",
    phone: "09189282867",
  });
  assert.equal(tier1OwnAttempt.status, 403);
  assert.notEqual(service.state.admins.tier1_guard.firstName, "ShouldNotPersist");
  assert.equal(
    service.updateOwnProfile({ token: sec1Token, phone: "09189282867" }).status,
    403
  );
  assert.equal(
    service.setUserRole({ token: primaryToken, phoneOrUserId: "u_normal_member", newRole: "Owner", verifyPhone: true }).status,
    403
  );

  // Primary Owner can list all 3 owners without colliding rows collapsing; only 1 is Primary Owner
  const beforeList = service.listAdmins({ token: primaryToken }).data.admins;
  assert.equal(beforeList.filter((a) => a.isPrimaryOwner).length, 1);
  assert.equal(beforeList.find((a) => a.id === "owner_primary_admin")?.isPrimaryOwner, true);
  assert.equal(beforeList.find((a) => a.id === sec1Id)?.isPrimaryOwner, false);
  assert.equal(beforeList.find((a) => a.id === "u_sec_owner_2")?.isPrimaryOwner, false);

  // Primary Owner can revoke/edit sec_owner_2 via adminUpdateUserProfile (previously blocked by role !== "Owner")
  const revokeSec2 = service.adminUpdateUserProfile({
    token: primaryToken,
    phoneOrUserId: "u_sec_owner_2",
    isRevoked: true,
  });
  assert.equal(revokeSec2.ok, true);
  assert.equal(service.requireActiveAdmin(sec2Token).status, 401);

  const server = createBtmoHttpServer(service);
  await new Promise((resolve) => server.listen(0, "127.0.0.1", resolve));
  const baseUrl = `http://127.0.0.1:${server.address().port}`;
  try {
    // Delete sec_owner_1 using phone-logged-in Primary Owner token + JSON body { mode: "DELETE_ACCOUNT" }
    const delSec1Resp = await fetch(`${baseUrl}/api/admin/admins/${encodeURIComponent(sec1Id)}`, {
      method: "DELETE",
      headers: {
        Authorization: `Bearer ${primaryPhoneToken}`,
        "Content-Type": "application/json",
      },
      body: JSON.stringify({ mode: "DELETE_ACCOUNT", preserveUserAccount: false }),
    });
    assert.equal(delSec1Resp.status, 200);
    const delSec1Json = await delSec1Resp.json();
    assert.equal(delSec1Json.removed, true);
    assert.equal(delSec1Json.mode, "DELETE_ACCOUNT");
    assert.equal(delSec1Json.softDeleted, true);

    // Primary Owner account, linked user, tokens, push tokens, and forum access must remain completely intact!
    assert.ok(service.state.admins.admin);
    assert.equal(Boolean(service.state.admins.admin.isDeleted), false);
    assert.ok(service.state.users["09189282867"] && !service.state.users["09189282867"].isDeleted);
    assert.equal(service.requireActiveAdmin(primaryToken).ok, true);
    assert.equal(service.requireActiveAdmin(primaryPhoneToken).ok, true);
    assert.ok(service.state.pushTokens.some((p) => p.deviceToken === "fcm_primary_admin"));
    assert.ok(service.state.pushTokens.some((p) => p.deviceToken === "fcm_primary_phone"));

    // sec_owner_1 is archived in deletedAdmins with scrubbed credentials/role & revoked session
    const archivedSec1 = Object.values(service.state.deletedAdmins || {}).find((d) => d.id === sec1Id || d.username === "sec_owner_1");
    assert.ok(archivedSec1, "sec_owner_1 with dependencies must be archived in deletedAdmins");
    assert.equal(archivedSec1.passwordHash, "");
    assert.equal(archivedSec1.role, "USER");
    assert.equal(archivedSec1.isPrimaryOwner, false);
    assert.equal(archivedSec1.isDeleted, true);
    assert.equal(service.requireActiveAdmin(sec1Token).status, 401);
    assert.equal(service.loginAdmin({ username: "sec_owner_1", password: "SecOwnerOnePass#2026!" }).status, 401);

    // Delete sec_owner_2 via HTTP query param mode=DELETE_ACCOUNT
    const delSec2Resp = await fetch(
      `${baseUrl}/api/admin/admins/${encodeURIComponent("u_sec_owner_2")}?mode=DELETE_ACCOUNT&preserveUser=false`,
      {
        method: "DELETE",
        headers: { Authorization: `Bearer ${primaryToken}` },
      }
    );
    assert.equal(delSec2Resp.status, 200);
    const delSec2Json = await delSec2Resp.json();
    assert.equal(delSec2Json.removed, true);
    assert.equal(delSec2Json.mode, "DELETE_ACCOUNT");
    assert.equal(delSec2Json.softDeleted, true);

    // Verify sec_owner_2 is scrubbed, cannot log in, hidden from all read paths, pushTokens & forum access removed
    const softSec2 = service.state.users["09123334455"];
    assert.equal(softSec2.isDeleted, true);
    assert.equal(softSec2.role, "USER");
    assert.equal(softSec2.isPrimaryOwner, false);
    assert.equal(softSec2.passwordHash, "");
    assert.equal(softSec2.phoneVerified, false);
    assert.equal(service.requireActiveAdmin(sec2Token).status, 401);
    assert.equal(service.loginUser({ phone: "09123334455", password: "SecOwnerTwoPass#2026!" }).ok, false);
    assert.equal(service.state.pushTokens.some((p) => p.deviceToken === "fcm_sec1_device"), false);
    assert.equal(service.state.pushTokens.some((p) => p.deviceToken === "fcm_sec2_device"), false);
    assert.equal(service.state.portalConfig.mok_team_forum_access.authorizedUserIds.includes("u_sec_owner_2"), false);
    assert.equal(service.state.portalConfig.mok_team_forum_access.authorizedUserIds.includes("admin:sec_owner_1"), false);
    assert.equal(service.state.portalConfig.mok_team_forum_access.authorizedUserIds.includes("admin:admin"), true);

    // Malformed JSON body on DELETE returns 400 INVALID_JSON
    const badJsonResp = await fetch(`${baseUrl}/api/admin/admins/${encodeURIComponent(sec1Id)}`, {
      method: "DELETE",
      headers: { Authorization: `Bearer ${primaryToken}`, "Content-Type": "application/json" },
      body: "{bad-json",
    });
    assert.equal(badJsonResp.status, 400);

    // Reload from disk and verify neither deleted Secondary Owner reappears anywhere; tickets & audit logs remain intact
    const afterReload = new BtmoAuthService({ storePath, tokenSecret: secret });
    const afterAdmins = afterReload.listAdmins({ token: primaryToken }).data.admins;
    assert.equal(afterAdmins.filter((a) => a.role === "Owner").length, 1);
    assert.equal(afterAdmins.find((a) => a.role === "Owner")?.id, "owner_primary_admin");
    assert.equal(afterAdmins.some((a) => a.id === sec1Id || a.username === "sec_owner_1" || a.id === "u_sec_owner_2"), false);
    const afterUsers = afterReload.listUsers({ token: primaryToken }).data.users;
    assert.equal(afterUsers.some((u) => u.userId === "u_sec_owner_2" || u.phone === "09123334455"), false);
    const afterCrm = afterReload.listCrmMembers({ token: primaryToken }).data.members;
    assert.equal(afterCrm.some((m) => m.userId === "u_sec_owner_2" || m.phone === "09123334455"), false);
    assert.equal(afterReload.getAdminDetails({ token: primaryToken, targetUsername: sec1Id }).status, 404);
    assert.equal(afterReload.getAdminDetails({ token: primaryToken, targetUsername: "u_sec_owner_2" }).status, 404);
    assert.equal(afterReload.getPublicUserProfile({ token: primaryToken, identifier: "u_sec_owner_2" }).status, 404);
    assert.ok(afterReload.state.tickets.some((t) => t.id === "tkt_sec1_dep"));
    assert.ok(afterReload.state.tickets.some((t) => t.id === "tkt_sec2_dep"));
    assert.ok(afterReload.listAuditLogs({ token: primaryToken }).data.logs.length > 0);
    // Primary Owner still cannot be deleted, demoted, or suspended
    assert.equal(afterReload.removeAdmin({ token: primaryToken, targetId: "owner_primary_admin", mode: "DELETE_ACCOUNT" }).status, 403);
    assert.equal(afterReload.updateAdminRole({ token: primaryToken, targetUsername: "owner_primary_admin", newRole: "Admin" }).status, 403);
    assert.equal(afterReload.setAdminAccountStatus({ token: primaryToken, targetUsername: "owner_primary_admin", action: "SUSPEND" }).status, 403);
  } finally {
    await new Promise((resolve) => server.close(resolve));
  }

  // Missing canonical admins["admin"] and empty primaryOwnerSubject must NOT auto-promote a stray Owner admin
  const strayDir = fs.mkdtempSync(path.join(os.tmpdir(), "mok-stray-owner-"));
  const strayStore = path.join(strayDir, "store.json");
  fs.writeFileSync(
    strayStore,
    JSON.stringify({
      bootstrapCompleted: true,
      admins: {
        stray_owner: {
          id: "adm_stray_1",
          username: "stray_owner",
          role: "Owner",
          isPrimaryOwner: true,
          permissions: ["ALL"],
          isRevoked: false,
          mustChangePassword: false,
          passwordHash: hashPassword("StrayOwnerPass#2026!"),
          tokenVersion: 1,
          createdAt: new Date().toISOString(),
          updatedAt: new Date().toISOString(),
        },
      },
      users: {},
      auditLogs: [],
    })
  );
  const straySvc = new BtmoAuthService({ storePath: strayStore, tokenSecret: secret });
  const strayLogin = straySvc.loginAdmin({ username: "stray_owner", password: "StrayOwnerPass#2026!" });
  assert.equal(strayLogin.ok, true);
  assert.equal(strayLogin.data.isPrimaryOwner, false);
  assert.equal(strayLogin.data.adminTier, 85);
  fs.rmSync(strayDir, { recursive: true, force: true });
});


