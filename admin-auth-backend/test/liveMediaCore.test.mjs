import test from "node:test";
import assert from "node:assert/strict";
import crypto from "node:crypto";
import {
  mapPublishSourcesToLiveKitCodes,
  resolvePublicLiveKitUrl,
  mintLiveKitAccessToken,
  syncLiveKitParticipantPermissions,
  buildActorInfo,
  canManageAudioRoom,
} from "../src/liveMediaCore.mjs";

function verifyJwtHs256(token, secret) {
  const parts = String(token || "").split(".");
  assert.equal(parts.length, 3, "JWT must have 3 dot-separated segments");
  const [headerB64, bodyB64, sigB64] = parts;
  const expected = crypto
    .createHmac("sha256", secret)
    .update(`${headerB64}.${bodyB64}`)
    .digest("base64url");
  assert.equal(sigB64, expected, "JWT signature must match HS256 secret");
  return JSON.parse(Buffer.from(bodyB64, "base64url").toString("utf8"));
}

test("mapPublishSourcesToLiveKitCodes maps LiveKit protobuf TrackSource enums accurately", () => {
  assert.deepEqual(mapPublishSourcesToLiveKitCodes(["camera"]), [1]);
  assert.deepEqual(mapPublishSourcesToLiveKitCodes(["microphone"]), [2]);
  assert.deepEqual(mapPublishSourcesToLiveKitCodes(["screen_share"]), [3]);
  assert.deepEqual(
    mapPublishSourcesToLiveKitCodes(["camera", "microphone", "screen_share", "screen_share_audio"]),
    [1, 2, 3, 4]
  );
  assert.deepEqual(mapPublishSourcesToLiveKitCodes(["CAMERA", "microphone", "camera", "unknown", "bogus"]), [1, 2]);
  assert.deepEqual(mapPublishSourcesToLiveKitCodes([]), []);
  assert.deepEqual(mapPublishSourcesToLiveKitCodes(null), []);
});

test("resolvePublicLiveKitUrl strictly blocks insecure and private hosts in production", () => {
  assert.equal(resolvePublicLiveKitUrl({ NODE_ENV: "production", LIVEKIT_PUBLIC_WSS_URL: "ws://live.example.com" }), "");
  assert.equal(resolvePublicLiveKitUrl({ NODE_ENV: "production", LIVEKIT_PUBLIC_WSS_URL: "wss://localhost:7880" }), "");
  assert.equal(resolvePublicLiveKitUrl({ NODE_ENV: "production", LIVEKIT_PUBLIC_WSS_URL: "wss://127.0.0.1:7880" }), "");
  assert.equal(resolvePublicLiveKitUrl({ NODE_ENV: "production", LIVEKIT_PUBLIC_WSS_URL: "wss://192.168.1.10:7880" }), "");
  assert.equal(resolvePublicLiveKitUrl({ NODE_ENV: "production", LIVEKIT_PUBLIC_WSS_URL: "wss://10.0.0.5:7880" }), "");
  assert.equal(resolvePublicLiveKitUrl({ NODE_ENV: "production", LIVEKIT_PUBLIC_WSS_URL: "wss://172.16.4.2:7880" }), "");
  assert.equal(resolvePublicLiveKitUrl({ NODE_ENV: "production", LIVEKIT_PUBLIC_WSS_URL: "wss://livekit.internal" }), "");
  assert.equal(
    resolvePublicLiveKitUrl({
      NODE_ENV: "production",
      LIVEKIT_PUBLIC_WSS_URL: "wss://live.mok-platform.example/",
    }),
    "wss://live.mok-platform.example"
  );
  assert.equal(
    resolvePublicLiveKitUrl({
      NODE_ENV: "development",
      LIVEKIT_URL: "ws://192.168.1.25:7880/",
    }),
    "ws://192.168.1.25:7880"
  );
});

test("mintLiveKitAccessToken encodes proper video grants and signs with HS256", () => {
  const secret = "test-livekit-secret-not-real";
  const token = mintLiveKitAccessToken({
    apiKey: "APIKEY123",
    apiSecret: secret,
    roomName: "mok-room-1",
    identity: "user-42",
    name: "Artist",
    canPublish: true,
    canSubscribe: true,
    canPublishData: true,
    canPublishSources: ["microphone"],
    ttlSeconds: 600,
    nowMs: 1_700_000_000_000,
  });
  const payload = verifyJwtHs256(token, secret);
  assert.equal(payload.iss, "APIKEY123");
  assert.equal(payload.sub, "user-42");
  assert.equal(payload.video.room, "mok-room-1");
  assert.equal(payload.video.roomJoin, true);
  assert.equal(payload.video.canPublish, true);
  assert.deepEqual(payload.video.canPublishSources, ["microphone"]);
  assert.equal(payload.exp - payload.nbf, 610);

  // Viewer token cannot publish
  const viewerToken = mintLiveKitAccessToken({
    apiKey: "APIKEY123",
    apiSecret: secret,
    roomName: "mok-room-1",
    identity: "viewer-9",
    canPublish: false,
  });
  const viewerPayload = verifyJwtHs256(viewerToken, secret);
  assert.equal(viewerPayload.video.canPublish, false);
  assert.deepEqual(viewerPayload.video.canPublishSources, []);
});

test("syncLiveKitParticipantPermissions sends exact protobuf TrackSource codes", async () => {
  const calls = [];
  const fakeFetch = async (url, init) => {
    calls.push({ url, body: JSON.parse(init.body) });
    return { ok: true, status: 200 };
  };

  const res = await syncLiveKitParticipantPermissions({
    livekitUrl: "wss://sfu.mok.example",
    apiKey: "APIKEY123",
    apiSecret: "secret-123",
    roomName: "room-abc",
    identity: "user-7",
    canPublish: true,
    canPublishSources: ["microphone", "camera"],
    fetchImpl: fakeFetch,
  });
  assert.equal(res.configured, true);
  assert.equal(res.ok, true);
  assert.equal(calls.length, 1);
  assert.equal(calls[0].url, "https://sfu.mok.example/twirp/livekit.RoomService/UpdateParticipant");
  assert.deepEqual(calls[0].body.permission.canPublishSources, [2, 1]);
  assert.equal(calls[0].body.permission.canPublish, true);

  // Empty publish sources must force canPublish=false
  calls.length = 0;
  await syncLiveKitParticipantPermissions({
    livekitUrl: "wss://sfu.mok.example",
    apiKey: "APIKEY123",
    apiSecret: "secret-123",
    roomName: "room-abc",
    identity: "user-7",
    canPublish: true,
    canPublishSources: [],
    fetchImpl: fakeFetch,
  });
  assert.equal(calls[0].body.permission.canPublish, false);
  assert.deepEqual(calls[0].body.permission.canPublishSources, []);
});

test("buildActorInfo and canManageAudioRoom enforce RBAC boundaries", () => {
  const owner = buildActorInfo({ ok: true, audience: "admin", admin: { username: "root", role: "Owner" } });
  const orgMgr = buildActorInfo({
    ok: true,
    audience: "user",
    user: { id: "u1", role: "ORG_MANAGER", managed_organization_id: "org-a" },
  });
  const viewer = buildActorInfo({ ok: true, audience: "user", user: { id: "u2", role: "USER" } });

  const roomA = { ownerUserId: "u9", sectionType: "ORGANIZATION", sectionId: "org-a" };
  const roomB = { ownerUserId: "u9", sectionType: "ORGANIZATION", sectionId: "org-b" };

  assert.equal(canManageAudioRoom(owner, roomA), true);
  assert.equal(canManageAudioRoom(orgMgr, roomA), true);
  assert.equal(canManageAudioRoom(orgMgr, roomB), false);
  assert.equal(canManageAudioRoom(viewer, roomA), false);
  assert.equal(canManageAudioRoom(viewer, { ...roomA, ownerUserId: "u2" }), true);
});
