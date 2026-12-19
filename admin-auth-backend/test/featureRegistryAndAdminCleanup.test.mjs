import test from "node:test";
import assert from "node:assert/strict";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import {
  MOK_BACKEND_MODULES,
  evaluateBackendModuleDisable,
  hasBackendCircularDependencies,
  parseDisabledModuleIds,
} from "../src/featureModuleRegistry.mjs";
import { inspectAndRemoveAdmins } from "../scripts/inspect-and-remove-admins.mjs";

test("backend feature module registry has no circular dependencies", () => {
  assert.equal(hasBackendCircularDependencies(MOK_BACKEND_MODULES), false);
});

test("core backend modules are protected from disabling", () => {
  const coreCheck = evaluateBackendModuleDisable("core_auth");
  assert.equal(coreCheck.canDisableSafely, false);
  assert.equal(coreCheck.reason, "CORE_MODULE_PROTECTED");

  const adminCheck = evaluateBackendModuleDisable("admin_crm");
  assert.equal(adminCheck.canDisableSafely, false);
  assert.equal(adminCheck.reason, "CORE_MODULE_PROTECTED");
});

test("optional backend module with no dependents can be safely disabled", () => {
  const check = evaluateBackendModuleDisable("live_audio_rooms");
  assert.equal(check.ok, true);
  assert.equal(check.canDisableSafely, true);
  assert.deepEqual(check.blockingDependents, []);
});

test("parseDisabledModuleIds normalizes comma-separated env flags", () => {
  const set = parseDisabledModuleIds(" Live_Audio_Rooms , social_spaces , ");
  assert.equal(set.has("live_audio_rooms"), true);
  assert.equal(set.has("social_spaces"), true);
  assert.equal(set.size, 2);
});

test("inspectAndRemoveAdmins dry-run inspects without modifying store", () => {
  const tmpDir = fs.mkdtempSync(path.join(os.tmpdir(), "mok-admin-cleanup-test-"));
  const storePath = path.join(tmpDir, "admin-auth-store.json");
  try {
    const initial = {
      admins: {
        owner_soheil: {
          id: "adm_owner",
          username: "soheil",
          phone: "09189282867",
          isPrimaryOwner: true,
          role: "Owner",
        },
        "@zahra_aram": {
          id: "adm_z1",
          username: "@zahra_aram",
          phone: "09120000001",
          role: "Admin",
        },
        "zahra_aram@": {
          id: "adm_z2",
          username: "zahra_aram@",
          phone: "09120000002",
          role: "Admin",
        },
      },
      sessions: {
        s1: { username: "@zahra_aram", adminId: "adm_z1" },
        s2: { username: "soheil", adminId: "adm_owner" },
      },
      tickets: [
        { id: "t1", assignedAdminUsername: "zahra_aram@", assignedAdminTitle: "Zahra" },
        { id: "t2", assignedAdminUsername: "soheil", assignedAdminTitle: "Soheil" },
      ],
    };
    fs.writeFileSync(storePath, JSON.stringify(initial, null, 2), "utf8");

    const dry = inspectAndRemoveAdmins({
      storePath,
      targets: ["@zahra_aram", "zahra_aram@", "soheil"],
      apply: false,
    });
    assert.equal(dry.ok, true);
    assert.equal(dry.mode, "DRY_RUN");
    assert.equal(dry.matchedCount, 2);
    assert.equal(dry.removedCount, 0);
    assert.equal(dry.protectedHits.length, 1);
    assert.equal(dry.duplicateViewDetected, false);
    assert.equal(dry.backupPath, null);

    // Store untouched on dry-run
    const afterDry = JSON.parse(fs.readFileSync(storePath, "utf8"));
    assert.equal(Object.keys(afterDry.admins).length, 3);

    const applied = inspectAndRemoveAdmins({
      storePath,
      targets: ["@zahra_aram", "zahra_aram@", "soheil"],
      apply: true,
    });
    assert.equal(applied.ok, true);
    assert.equal(applied.mode, "APPLIED");
    assert.equal(applied.removedCount, 2);
    assert.equal(applied.sessionsRevoked, 1);
    assert.equal(applied.ticketsUnassigned, 1);
    assert.ok(applied.backupPath && fs.existsSync(applied.backupPath));

    const afterApply = JSON.parse(fs.readFileSync(storePath, "utf8"));
    assert.deepEqual(Object.keys(afterApply.admins), ["owner_soheil"]);
    assert.deepEqual(Object.keys(afterApply.sessions), ["s2"]);
    assert.equal(afterApply.tickets[0].assignedAdminUsername, "");
    assert.equal(afterApply.tickets[1].assignedAdminUsername, "soheil");
  } finally {
    fs.rmSync(tmpDir, { recursive: true, force: true });
  }
});
