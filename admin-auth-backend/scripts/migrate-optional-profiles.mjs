import fs from "node:fs";
import path from "node:path";
import { migrateLegacyProfilesAndSnapshots } from "../src/profileModule.mjs";

const args = process.argv.slice(2);
const dryRun = args.includes("--dry-run");
const storeArg = args.find((a) => !a.startsWith("-")) || process.env.MOK_STORE_PATH || "./data/auth-state.json";
const resolvedPath = path.resolve(storeArg);

if (!fs.existsSync(resolvedPath)) {
  console.error(`Store file not found: ${resolvedPath}`);
  process.exit(1);
}

const raw = fs.readFileSync(resolvedPath, "utf8");
const state = JSON.parse(raw);
const nowIso = new Date().toISOString();
const result = migrateLegacyProfilesAndSnapshots(state, nowIso);

console.log(JSON.stringify({
  storePath: resolvedPath,
  dryRun,
  changed: result.changed,
  stats: result.stats,
}, null, 2));

if (!dryRun && result.changed) {
  const backupPath = `${resolvedPath}.pre-optional-profile.${Date.now()}.bak`;
  fs.writeFileSync(backupPath, raw, "utf8");
  fs.writeFileSync(resolvedPath, JSON.stringify(state, null, 2), "utf8");
  console.log(`Backup written to ${backupPath} and state updated.`);
}
