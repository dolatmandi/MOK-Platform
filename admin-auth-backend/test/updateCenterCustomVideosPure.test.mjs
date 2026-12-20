import assert from "node:assert/strict";
import test from "node:test";
import {
  listBuiltInUpdateVideoPresets,
  mergeCustomUpdateVideo,
  sanitizeCustomUpdateVideos,
  sanitizeDraftConfig,
  sanitizeUpdateVideoSettings,
} from "../src/appUpdateCenterModule.mjs";

test("listBuiltInUpdateVideoPresets keeps built-in piano and autumn defaults", () => {
  const presets = listBuiltInUpdateVideoPresets("/nonexistent-dir-for-test");
  const types = presets.map((p) => p.sourceType);
  assert.ok(types.includes("BUILTIN_PIANO"));
  assert.ok(types.includes("BUILTIN_AUTUMN"));
  assert.equal(presets.length, 2);
});

test("sanitizeCustomUpdateVideos deduplicates, rejects unsafe URLs, and caps at 24", () => {
  const input = [
    { label: "Bad JS", url: "javascript:alert(1)" },
    { label: "Bad File", url: "file:///etc/passwd" },
    { label: "Clip 1", url: "/api/portal/media/med_1.mp4", sizeBytes: 12345 },
    { label: "Clip 1 Dup", url: "/api/portal/media/med_1.mp4", sizeBytes: 999 },
    ...Array.from({ length: 30 }, (_, idx) => ({
      label: `Clip ${idx + 2}`,
      url: `https://cdn.example.com/mok/video-${idx + 2}.mp4`,
    })),
  ];

  const out = sanitizeCustomUpdateVideos(input);
  assert.equal(out.length, 24);
  assert.equal(out[0].url, "/api/portal/media/med_1.mp4");
  assert.equal(out[0].label, "Clip 1");
  assert.equal(out[0].sizeBytes, 12345);
  assert.ok(out.every((item) => !item.url.startsWith("javascript:") && !item.url.startsWith("file:")));
});

test("mergeCustomUpdateVideo appends newly uploaded video without losing existing ones", () => {
  const existing = [
    {
      sourceType: "UPLOADED_URL",
      label: "intro_old.mp4",
      url: "/api/portal/media/old.mp4",
      sizeBytes: 2048,
      mimeType: "video/mp4",
    },
  ];
  const nextVideo = sanitizeUpdateVideoSettings({
    sourceType: "UPLOADED_URL",
    url: "/api/portal/media/new.mp4",
    fileName: "stage_2026.mp4",
    sizeBytes: 4096,
    mimeType: "video/mp4",
  });
  const merged = mergeCustomUpdateVideo(existing, nextVideo);
  assert.equal(merged.length, 2);
  assert.equal(merged[0].url, "/api/portal/media/new.mp4");
  assert.equal(merged[0].label, "stage_2026.mp4");
  assert.equal(merged[1].url, "/api/portal/media/old.mp4");
});

test("sanitizeDraftConfig preserves customVideos when switching back to a built-in video", () => {
  const prevDraft = sanitizeDraftConfig({
    latestVersionCode: 12,
    latestVersionName: "1.2",
    video: {
      sourceType: "UPLOADED_URL",
      url: "/api/portal/media/custom_a.mp4",
      fileName: "custom_a.mp4",
    },
    customVideos: [
      {
        sourceType: "UPLOADED_URL",
        label: "custom_a.mp4",
        url: "/api/portal/media/custom_a.mp4",
        mimeType: "video/mp4",
      },
    ],
  });

  const switchedToBuiltIn = sanitizeDraftConfig(
    {
      video: {
        sourceType: "BUILTIN_AUTUMN",
        url: "",
        fileName: "ویدئوی طبیعت پاییزی MOK",
      },
    },
    prevDraft
  );

  assert.equal(switchedToBuiltIn.video.sourceType, "BUILTIN_AUTUMN");
  assert.equal(switchedToBuiltIn.video.url, "");
  assert.equal(switchedToBuiltIn.customVideos.length, 1);
  assert.equal(switchedToBuiltIn.customVideos[0].url, "/api/portal/media/custom_a.mp4");
});

test("sanitizeDraftConfig preserves version metadata and clamps scrim opacity", () => {
  const draft = sanitizeDraftConfig({
    latestVersionCode: 15,
    latestVersionName: "1.5.0",
    minSupportedVersionCode: 10,
    releaseDateText: "1405/09/29",
    releaseNotes: "بهبود پایداری ویدئو",
    video: {
      sourceType: "BUILTIN_PIANO",
      scrimOpacity: 2.5,
    },
  });
  assert.equal(draft.latestVersionCode, 15);
  assert.equal(draft.latestVersionName, "1.5.0");
  assert.equal(draft.minSupportedVersionCode, 10);
  assert.equal(draft.releaseDateText, "1405/09/29");
  assert.equal(draft.video.scrimOpacity, 0.92);
});
