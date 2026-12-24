import test from "node:test";
import assert from "node:assert/strict";
import crypto from "node:crypto";
import {
  mapPublishSourcesToLiveKitCodes,
  resolvePublicLiveKitUrl,
  resolveIceConfigFromEnv,
  generateTurnRestCredentials,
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

test("generateTurnRestCredentials follows TURN REST HMAC-SHA1/Base64 spec and clamps TTL to 12-24h", () => {
  const nowMs = 1_700_000_000_000;
  const secret = "unit-test-ephemeral-secret-value";
  const creds = generateTurnRestCredentials({
    secret,
    userId: "user:42 name",
    ttlSeconds: 600, // below 12h min -> clamped to 43200
    nowMs,
  });
  assert.ok(creds);
  assert.equal(creds.ttlSeconds, 12 * 3600);
  assert.equal(creds.expiresAt, Math.floor(nowMs / 1000) + 12 * 3600);
  assert.equal(creds.username, `${creds.expiresAt}:user_42_name`);
  const expectedCred = crypto.createHmac("sha1", secret).update(creds.username, "utf8").digest("base64");
  assert.equal(creds.credential, expectedCred);

  const clampedHigh = generateTurnRestCredentials({
    secret,
    userId: "alice",
    ttlSeconds: 999_999, // above 24h max -> clamped to 86400
    nowMs,
  });
  assert.equal(clampedHigh.ttlSeconds, 24 * 3600);
  assert.equal(generateTurnRestCredentials({ secret: "", userId: "alice", nowMs }), null);
});

test("resolveIceConfigFromEnv returns UDP+TCP TURN REST entries and avoids duplicate conflicts when LiveKit manages TURN", () => {
  const nowMs = 1_700_000_000_000;
  const turnRestCfg = resolveIceConfigFromEnv(
    {
      TURN_URL: "turn:5.160.203.192:3478",
      TURN_REALM: "5.160.203.192",
      TURN_SHARED_SECRET: "sample-secret-for-test-only",
      TURN_TTL_SECONDS: "43200",
    },
    { userId: "u123", nowMs, forLiveKitSfu: true }
  );
  assert.equal(turnRestCfg.iceTransportPolicy, "all");
  assert.equal(turnRestCfg.iceConfigSource, "BACKEND_TURN_REST");
  assert.equal(turnRestCfg.turnConfigured, true);
  assert.equal(turnRestCfg.turnExpiresAt, Math.floor(nowMs / 1000) + 43200);
  const turnEntry = turnRestCfg.iceServers.find((s) => s.username && s.credential);
  assert.ok(turnEntry);
  assert.deepEqual(turnEntry.urls, [
    "turn:5.160.203.192:3478?transport=udp",
    "turn:5.160.203.192:3478?transport=tcp",
  ]);
  const expected = crypto
    .createHmac("sha1", "sample-secret-for-test-only")
    .update(turnEntry.username, "utf8")
    .digest("base64");
  assert.equal(turnEntry.credential, expected);

  // When LiveKit Server itself serves TURN credentials, backend avoids sending duplicate client ICE servers.
  const lkManagedCfg = resolveIceConfigFromEnv(
    {
      LIVEKIT_TURN_MANAGED_BY_SERVER: "true",
      TURN_URL: "turn:5.160.203.192:3478",
      TURN_SHARED_SECRET: "sample-secret-for-test-only",
    },
    { userId: "u123", nowMs, forLiveKitSfu: true }
  );
  assert.equal(lkManagedCfg.iceConfigSource, "LIVEKIT_SERVER");
  assert.equal(lkManagedCfg.turnConfigured, true);
  assert.deepEqual(lkManagedCfg.iceServers, []);
});

test("resolvePublicLiveKitUrl allows direct public IPv4 ws:// only when explicitly opted in", () => {
  assert.equal(
    resolvePublicLiveKitUrl({
      NODE_ENV: "production",
      LIVEKIT_PUBLIC_WSS_URL: "ws://5.160.203.192:7880",
    }),
    ""
  );
  assert.equal(
    resolvePublicLiveKitUrl({
      NODE_ENV: "production",
      LIVEKIT_ALLOW_INSECURE_IP_WS: "true",
      LIVEKIT_PUBLIC_WSS_URL: "ws://5.160.203.192:7880/",
    }),
    "ws://5.160.203.192:7880"
  );
  // Still blocks domains, localhost, and private RFC1918 even with opt-in
  assert.equal(
    resolvePublicLiveKitUrl({
      NODE_ENV: "production",
      LIVEKIT_ALLOW_INSECURE_IP_WS: "true",
      LIVEKIT_PUBLIC_WSS_URL: "ws://live.example.com:7880",
    }),
    ""
  );
  assert.equal(
    resolvePublicLiveKitUrl({
      NODE_ENV: "production",
      LIVEKIT_ALLOW_INSECURE_IP_WS: "true",
      LIVEKIT_PUBLIC_WSS_URL: "ws://192.168.1.10:7880",
    }),
    ""
  );
  assert.equal(
    resolvePublicLiveKitUrl({
      NODE_ENV: "production",
      LIVEKIT_ALLOW_INSECURE_IP_WS: "true",
      LIVEKIT_PUBLIC_WSS_URL: "ws://127.0.0.1:7880",
    }),
    ""
  );
});

