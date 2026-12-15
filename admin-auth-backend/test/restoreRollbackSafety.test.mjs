import test from "node:test";
import assert from "node:assert/strict";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import { BtmoAuthService } from "../src/authCore.mjs";
import { createPortalMediaStore } from "../src/mediaStore.mjs";
import { createBtmoHttpServer } from "../src/server.mjs";

async function fixture(t) {
  const tmp = fs.mkdtempSync(path.join(os.tmpdir(), "mok-restore-test-"));
  const oldBackupDir = process.env.MOK_BACKUP_DIR;

  const storePath = path.join(tmp, "database.json");
  const mediaDir = path.join(tmp, "media");
  const backupDir = path.join(tmp, "backups");

  process.env.MOK_BACKUP_DIR = backupDir;

  const service = new BtmoAuthService({
    storePath,
    tokenSecret: "mok-restore-test-token-secret-at-least-32-chars",
  });

  const mediaStore = createPortalMediaStore(mediaDir);
  const server = createBtmoHttpServer(service, "local-json", mediaStore);

  await new Promise((resolve) => server.listen(0, "127.0.0.1", resolve));

  const baseUrl = `http://127.0.0.1:${server.address().port}`;

  service.bootstrapOwnerIfNeeded({
    username: "restore_owner",
    initialPassword: "OwnerInitPass99!",
  });

  const login = await fetch(`${baseUrl}/api/admin/login`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({
      username: "restore_owner",
      password: "OwnerInitPass99!",
    }),
  });

  assert.equal(login.status, 200);
  const loginData = await login.json();

  const rotation = await fetch(`${baseUrl}/api/admin/change-password`, {
    method: "POST",
    headers: {
      "Content-Type": "application/json",
      Authorization: `Bearer ${loginData.token}`,
    },
    body: JSON.stringify({
      newPassword: "OwnerStrongPass99!",
      confirmPassword: "OwnerStrongPass99!",
    }),
  });

  assert.equal(rotation.status, 200);
  const rotationData = await rotation.json();
  const token = rotationData.token;

  t.after(async () => {
    await new Promise((resolve) => {
      server.close(resolve);
      server.closeAllConnections?.();
    });

    if (oldBackupDir === undefined) {
      delete process.env.MOK_BACKUP_DIR;
    } else {
      process.env.MOK_BACKUP_DIR = oldBackupDir;
    }

    fs.rmSync(tmp, { recursive: true, force: true });
  });

  return {
    service,
    mediaStore,
    storePath,
    mediaDir,
    token,
  };
}

function createBackup(f) {
  const result = f.service.createSystemBackup({
    token: f.token,
    mediaStore: f.mediaStore,
    reason: "RESTORE_ROLLBACK_TEST",
  });

  assert.equal(result.ok, true, JSON.stringify(result));
  return result.data.backup.id;
}

test("Restore failure rolls back partial media writes and preserves hidden files", async (t) => {
  const f = await fixture(t);
  const backupId = createBackup(f);

  fs.mkdirSync(f.mediaDir, { recursive: true });

  const secretPath = path.join(f.mediaDir, ".signing-secret");
  const hiddenPath = path.join(f.mediaDir, ".uploads", "session.json");

  fs.mkdirSync(path.dirname(hiddenPath), { recursive: true });
  fs.writeFileSync(secretPath, "original-secret-bytes");
  fs.writeFileSync(hiddenPath, '{"session":"original"}');

  const originalRestore = f.mediaStore.restoreMediaBackupFromDir;

  f.mediaStore.restoreMediaBackupFromDir = (source, manifest) => {
    fs.writeFileSync(secretPath, "corrupted-secret");
    fs.writeFileSync(path.join(f.mediaDir, "partial-write.bin"), "partial");
    return {
      ok: false,
      message: "Injected media restore failure",
    };
  };

  const result = f.service.restoreSystemBackup({
    token: f.token,
    backupId,
    mediaStore: f.mediaStore,
  });

  f.mediaStore.restoreMediaBackupFromDir = originalRestore;

  assert.equal(result.ok, false);
  assert.equal(result.code, "RESTORE_FAILED_ROLLED_BACK");
  assert.equal(fs.readFileSync(secretPath, "utf8"), "original-secret-bytes");
  assert.equal(fs.readFileSync(hiddenPath, "utf8"), '{"session":"original"}');
  assert.equal(
    fs.existsSync(path.join(f.mediaDir, "partial-write.bin")),
    false,
  );
});

test("Restore failure after database persistence restores exact original database bytes", async (t) => {
  const f = await fixture(t);
  const backupId = createBackup(f);

  f.service.state.restoreRollbackTestMarker = "live-state";
  f.service._persist();

  const originalBytes = fs.readFileSync(f.storePath);
  const originalPersist = f.service._persist.bind(f.service);

  let injected = false;

  f.service._persist = function (...args) {
    originalPersist(...args);

    if (!injected) {
      injected = true;
      throw new Error("Injected database persistence failure");
    }
  };

  const result = f.service.restoreSystemBackup({
    token: f.token,
    backupId,
    mediaStore: f.mediaStore,
  });

  f.service._persist = originalPersist;

  assert.equal(injected, true);
  assert.equal(result.ok, false);
  assert.equal(result.code, "RESTORE_FAILED_ROLLED_BACK");

  const restoredBytes = fs.readFileSync(f.storePath);
  assert.ok(
    originalBytes.equals(restoredBytes),
    "Database must be restored byte-for-byte",
  );

  assert.equal(
    f.service.state.restoreRollbackTestMarker,
    "live-state",
  );
});

test("Successful additive media restore preserves unrelated existing files", async (t) => {
  const f = await fixture(t);
  const backupId = createBackup(f);

  fs.mkdirSync(f.mediaDir, { recursive: true });

  const extraPath = path.join(f.mediaDir, "unrelated-existing-file.bin");
  fs.writeFileSync(extraPath, "must-survive-restore");

  const result = f.service.restoreSystemBackup({
    token: f.token,
    backupId,
    mediaStore: f.mediaStore,
  });

  assert.equal(result.ok, true, JSON.stringify(result));
  assert.equal(
    fs.readFileSync(extraPath, "utf8"),
    "must-survive-restore",
  );
});
