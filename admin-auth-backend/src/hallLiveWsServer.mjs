import crypto from "node:crypto";

const WS_MAGIC_GUID = "258EAFA5-E914-47DA-95CA-C5AB0DC85B11";

function encodeWsFrame(textPayload, opcode = 0x1) {
  const payload = Buffer.from(String(textPayload), "utf8");
  const len = payload.length;
  let header;
  if (len < 126) {
    header = Buffer.alloc(2);
    header[0] = 0x80 | opcode;
    header[1] = len;
  } else if (len < 65536) {
    header = Buffer.alloc(4);
    header[0] = 0x80 | opcode;
    header[1] = 126;
    header.writeUInt16BE(len, 2);
  } else {
    header = Buffer.alloc(10);
    header[0] = 0x80 | opcode;
    header[1] = 127;
    header.writeBigUInt64BE(BigInt(len), 2);
  }
  return Buffer.concat([header, payload]);
}

function decodeWsFrames(buffer) {
  const messages = [];
  let offset = 0;
  while (offset + 2 <= buffer.length) {
    const byte1 = buffer[offset];
    const byte2 = buffer[offset + 1];
    const opcode = byte1 & 0x0f;
    const masked = (byte2 & 0x80) !== 0;
    let payloadLen = byte2 & 0x7f;
    let cursor = offset + 2;
    if (payloadLen === 126) {
      if (cursor + 2 > buffer.length) break;
      payloadLen = buffer.readUInt16BE(cursor);
      cursor += 2;
    } else if (payloadLen === 127) {
      if (cursor + 8 > buffer.length) break;
      payloadLen = Number(buffer.readBigUInt64BE(cursor));
      cursor += 8;
    }
    const maskSize = masked ? 4 : 0;
    if (cursor + maskSize + payloadLen > buffer.length) break;
    const maskKey = masked ? buffer.subarray(cursor, cursor + 4) : null;
    cursor += maskSize;
    const rawPayload = Buffer.from(buffer.subarray(cursor, cursor + payloadLen));
    if (masked && maskKey) {
      for (let i = 0; i < rawPayload.length; i += 1) {
        rawPayload[i] ^= maskKey[i % 4];
      }
    }
    messages.push({ opcode, payload: rawPayload });
    offset = cursor + payloadLen;
  }
  return { messages, remaining: buffer.subarray(offset) };
}

export const HALL_DISCOVERY_CHANNEL = "__discovery__";

/**
 * Lightweight WebSocket coordinator for MOK Music Hall Live Video (`/ws/hall-live`).
 * Handles:
 * - Global discovery channel (`channel=discovery` or `liveId=__discovery__`) for real-time hall/theme/live status updates
 * - WebRTC SDP offer/answer & ICE candidate relay (fallback signaling) between host & viewers
 * - Deduplicated real-time viewer counts & peak tracking
 * - Floating live heart bursts (throttled per connection, blocked-user aware)
 * - Live comment & moderation broadcasts (new comment, delete, pause, end, block)
 */
export class HallLiveWsCoordinator {
  constructor(authService) {
    this.authService = authService;
    /** @type {Map<string, Set<object>>} */
    this.streams = new Map();
  }

  getViewerCount(liveId) {
    const clients = this.streams.get(String(liveId || ""));
    if (!clients) return 0;
    const uniqueViewers = new Set();
    for (const c of clients) {
      if (!c.closed && c.role === "viewer") {
        uniqueViewers.add(c.viewerKey || c.clientId);
      }
    }
    return uniqueViewers.size;
  }

  getRoomDiagnostics(liveId) {
    const clients = this.streams.get(String(liveId || ""));
    if (!clients) {
      return { connectedViewers: 0, hostConnected: false, activeSockets: 0 };
    }
    let hostConnected = false;
    let activeSockets = 0;
    const uniqueViewers = new Set();
    for (const c of clients) {
      if (c.closed) continue;
      activeSockets += 1;
      if (c.role === "host") hostConnected = true;
      else if (c.role === "viewer") uniqueViewers.add(c.viewerKey || c.clientId);
    }
    return {
      connectedViewers: uniqueViewers.size,
      hostConnected,
      activeSockets,
    };
  }

  broadcast(liveId, event) {
    const clients = this.streams.get(String(liveId || ""));
    if (!clients || clients.size === 0) return;
    const frame = encodeWsFrame(JSON.stringify(event));
    for (const ctx of clients) {
      if (ctx.closed) continue;
      try {
        ctx.socket.write(frame);
      } catch {
        this._removeClient(ctx);
      }
    }
  }

  broadcastDiscovery(event) {
    this.broadcast(HALL_DISCOVERY_CHANNEL, event);
  }

  _sendToId(liveId, targetClientId, event) {
    const clients = this.streams.get(String(liveId || ""));
    if (!clients) return;
    const frame = encodeWsFrame(JSON.stringify(event));
    for (const ctx of clients) {
      if (ctx.clientId === targetClientId && !ctx.closed) {
        try {
          ctx.socket.write(frame);
        } catch {
          this._removeClient(ctx);
        }
      }
    }
  }

  _sendToHosts(liveId, event) {
    const clients = this.streams.get(String(liveId || ""));
    if (!clients) return;
    const frame = encodeWsFrame(JSON.stringify(event));
    for (const ctx of clients) {
      if (ctx.role === "host" && !ctx.closed) {
        try {
          ctx.socket.write(frame);
        } catch {
          this._removeClient(ctx);
        }
      }
    }
  }

  _isBlocked(hallId, actorKey) {
    if (!hallId || !actorKey) return false;
    const blocks = this.authService?.state?.musicHallBlocks;
    if (!Array.isArray(blocks)) return false;
    return blocks.some((b) => b.active !== false && b.hall_id === hallId && b.actor_key === actorKey);
  }

  _syncViewerMetrics(liveId) {
    if (liveId === HALL_DISCOVERY_CHANNEL) return;
    const viewers = this.getViewerCount(liveId);
    const live = (this.authService?.state?.musicHallLivestreams || []).find((l) => l.live_id === liveId);
    if (live) {
      live.viewer_count = viewers;
      if (viewers > Number(live.peak_viewer_count || 0)) {
        live.peak_viewer_count = viewers;
      }
      this.broadcastDiscovery({
        type: "LIVE_VIEWERS_SUMMARY",
        hall_id: live.hall_id,
        live_id: liveId,
        viewer_count: viewers,
      });
    }
    this.broadcast(liveId, { type: "LIVE_VIEWERS", live_id: liveId, viewer_count: viewers });
  }

  _removeClient(ctx) {
    if (ctx.closed) return;
    ctx.closed = true;
    const set = this.streams.get(ctx.liveId);
    if (set) {
      set.delete(ctx);
      if (set.size === 0) this.streams.delete(ctx.liveId);
    }
    try {
      ctx.socket.destroy();
    } catch {
      // ignore
    }
    this._syncViewerMetrics(ctx.liveId);
  }

  handleUpgrade(req, socket) {
    const url = new URL(req.url || "/", "http://localhost");
    if (url.pathname !== "/ws/hall-live") {
      socket.write("HTTP/1.1 404 Not Found\r\n\r\n");
      socket.destroy();
      return;
    }

    const wsKey = req.headers["sec-websocket-key"];
    if (!wsKey) {
      socket.write("HTTP/1.1 400 Bad Request\r\n\r\n");
      socket.destroy();
      return;
    }

    const channel = String(url.searchParams.get("channel") || "").trim().toLowerCase();
    const rawLiveId = String(url.searchParams.get("liveId") || "").trim();
    const liveId = channel === "discovery" ? HALL_DISCOVERY_CHANNEL : rawLiveId;
    const isDiscovery = liveId === HALL_DISCOVERY_CHANNEL;
    const role = !isDiscovery && String(url.searchParams.get("role") || "viewer").toLowerCase() === "host" ? "host" : "viewer";
    const token = String(url.searchParams.get("token") || "").trim();
    const clientId = String(url.searchParams.get("clientId") || `c_${crypto.randomBytes(4).toString("hex")}`);
    const actorKeyParam = String(url.searchParams.get("actorKey") || "").trim();

    if (!liveId) {
      socket.write("HTTP/1.1 400 Bad Request\r\n\r\n");
      socket.destroy();
      return;
    }

    // Strict host authorization: only active admins may broadcast
    if (role === "host") {
      const auth = this.authService.requireActiveAdmin(token, { allowWhenPasswordChangeRequired: false });
      if (!auth.ok) {
        socket.write("HTTP/1.1 403 Forbidden\r\n\r\n");
        socket.destroy();
        return;
      }
    }

    const liveRecord = !isDiscovery
      ? (this.authService?.state?.musicHallLivestreams || []).find((l) => l.live_id === liveId)
      : null;
    const hallId = String(url.searchParams.get("hallId") || liveRecord?.hall_id || "").trim();

    // Resolve stable viewer identity for deduplication
    let viewerKey = clientId;
    if (token && typeof this.authService.verifyToken === "function") {
      const usr = this.authService.verifyToken(token);
      if (usr?.ok && usr.user) {
        viewerKey = `user:${usr.user.id || usr.user.userId || usr.user.username}`;
      }
    } else if (actorKeyParam && (actorKeyParam.startsWith("user:") || actorKeyParam.startsWith("guest:") || actorKeyParam.startsWith("session:"))) {
      viewerKey = actorKeyParam.slice(0, 120);
    }

    const accept = crypto.createHash("sha1").update(wsKey + WS_MAGIC_GUID).digest("base64");
    socket.write(
      "HTTP/1.1 101 Switching Protocols\r\n" +
      "Upgrade: websocket\r\n" +
      "Connection: Upgrade\r\n" +
      `Sec-WebSocket-Accept: ${accept}\r\n\r\n`
    );

    const ctx = {
      liveId,
      hallId,
      role,
      clientId,
      viewerKey,
      actorKey: actorKeyParam || (viewerKey.startsWith("user:") ? viewerKey : ""),
      socket,
      closed: false,
      lastHeartAt: 0,
      buffer: Buffer.alloc(0),
    };

    if (!this.streams.has(liveId)) this.streams.set(liveId, new Set());
    this.streams.get(liveId).add(ctx);

    socket.write(
      encodeWsFrame(
        JSON.stringify({
          type: "WELCOME",
          clientId,
          role,
          channel: isDiscovery ? "discovery" : "live",
          live_id: liveId,
          server_now_epoch_ms: Date.now(),
        })
      )
    );
    if (!isDiscovery) {
      if (role === "viewer") {
        this._sendToHosts(liveId, { type: "VIEWER_JOINED", clientId, live_id: liveId });
      }
      this._syncViewerMetrics(liveId);
    }

    socket.on("data", (chunk) => {
      if (ctx.closed) return;
      ctx.buffer = Buffer.concat([ctx.buffer, chunk]);
      const { messages, remaining } = decodeWsFrames(ctx.buffer);
      ctx.buffer = remaining;
      for (const msg of messages) {
        if (msg.opcode === 0x8) {
          this._removeClient(ctx);
          return;
        }
        if (msg.opcode === 0x9) {
          try { socket.write(encodeWsFrame("", 0xa)); } catch { this._removeClient(ctx); }
          continue;
        }
        if (msg.opcode !== 0x1) continue;
        let data;
        try { data = JSON.parse(msg.payload.toString("utf8")); } catch { continue; }
        if (!data || typeof data !== "object") continue;

        const msgType = String(data.type || "").toUpperCase();
        if (msgType === "PING") {
          try {
            socket.write(encodeWsFrame(JSON.stringify({ type: "PONG", server_now_epoch_ms: Date.now() })));
          } catch {
            this._removeClient(ctx);
          }
          continue;
        }
        if (isDiscovery) continue;

        if (msgType === "WEBRTC_OFFER" && ctx.role === "host" && data.targetClientId) {
          this._sendToId(liveId, data.targetClientId, { type: "WEBRTC_OFFER", fromClientId: ctx.clientId, sdp: data.sdp });
        } else if (msgType === "WEBRTC_ANSWER" && data.targetClientId) {
          this._sendToId(liveId, data.targetClientId, { type: "WEBRTC_ANSWER", fromClientId: ctx.clientId, sdp: data.sdp });
        } else if (msgType === "WEBRTC_ICE" && data.targetClientId) {
          this._sendToId(liveId, data.targetClientId, { type: "WEBRTC_ICE", fromClientId: ctx.clientId, candidate: data.candidate });
        } else if (msgType === "REQUEST_OFFER" && ctx.role === "viewer") {
          this._sendToHosts(liveId, { type: "VIEWER_JOINED", clientId: ctx.clientId, live_id: liveId });
        } else if (msgType === "LIVE_HEART") {
          if (this._isBlocked(ctx.hallId, ctx.actorKey)) continue;
          const now = Date.now();
          if (now - ctx.lastHeartAt >= 180) {
            ctx.lastHeartAt = now;
            this.broadcast(liveId, {
              type: "LIVE_HEART",
              fromClientId: ctx.clientId,
              colorIndex: Math.abs(Number(data.colorIndex || 0)) % 5,
            });
          }
        }
      }
    });

    socket.on("close", () => this._removeClient(ctx));
    socket.on("error", () => this._removeClient(ctx));
  }
}
