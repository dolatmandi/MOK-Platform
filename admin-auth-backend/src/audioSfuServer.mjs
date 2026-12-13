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
      for (let i = 0; i < rawPayload.length; i++) {
        rawPayload[i] ^= maskKey[i % 4];
      }
    }
    messages.push({ opcode, payload: rawPayload });
    offset = cursor + payloadLen;
  }
  return { messages, remaining: buffer.subarray(offset) };
}

export class AudioRoomSfuCoordinator {
  constructor(authService) {
    this.authService = authService;
    // Map<roomId, Set<clientCtx>>
    this.rooms = new Map();
  }

  broadcastRoomEvent(roomId, event) {
    const clients = this.rooms.get(String(roomId || ""));
    if (!clients || clients.size === 0) return;
    const frame = encodeWsFrame(JSON.stringify(event));
    for (const ctx of clients) {
      if (!ctx.closed) {
        try {
          ctx.socket.write(frame);
        } catch {
          this._removeClient(ctx);
        }
      }
    }
  }

  sendToUser(roomId, targetUserId, event) {
    const clients = this.rooms.get(String(roomId || ""));
    if (!clients) return;
    const frame = encodeWsFrame(JSON.stringify(event));
    for (const ctx of clients) {
      if (ctx.userId === targetUserId && !ctx.closed) {
        try {
          ctx.socket.write(frame);
        } catch {
          this._removeClient(ctx);
        }
      }
    }
  }

  _removeClient(ctx) {
    if (ctx.closed) return;
    ctx.closed = true;
    const clients = this.rooms.get(ctx.roomId);
    if (clients) {
      clients.delete(ctx);
      if (clients.size === 0) this.rooms.delete(ctx.roomId);
    }
    try {
      ctx.socket.destroy();
    } catch {
      // ignore
    }
  }

  async handleUpgrade(req, socket) {
    const url = new URL(req.url || "/", "http://localhost");
    if (url.pathname !== "/ws/audio-rooms") {
      socket.write("HTTP/1.1 404 Not Found\r\n\r\n");
      socket.destroy();
      return;
    }

    const token =
      url.searchParams.get("token") ||
      (String(req.headers.authorization || "").startsWith("Bearer ")
        ? String(req.headers.authorization).slice(7).trim()
        : "");
    const roomId = String(url.searchParams.get("roomId") || "").trim();

    if (!token || !roomId || typeof this.authService?.joinAudioRoom !== "function") {
      socket.write("HTTP/1.1 401 Unauthorized\r\n\r\n");
      socket.destroy();
      return;
    }

    const joinCheck = await this.authService.joinAudioRoom({ token, roomId });
    if (!joinCheck.ok) {
      socket.write(`HTTP/1.1 ${joinCheck.status || 403} Forbidden\r\n\r\n`);
      socket.destroy();
      return;
    }

    const key = req.headers["sec-websocket-key"];
    if (!key) {
      socket.write("HTTP/1.1 400 Bad Request\r\n\r\n");
      socket.destroy();
      return;
    }

    const acceptKey = crypto
      .createHash("sha1")
      .update(`${key}${WS_MAGIC_GUID}`)
      .digest("base64");

    socket.write(
      [
        "HTTP/1.1 101 Switching Protocols",
        "Upgrade: websocket",
        "Connection: Upgrade",
        `Sec-WebSocket-Accept: ${acceptKey}`,
        "\r\n",
      ].join("\r\n")
    );

    const participant = joinCheck.data.participant;
    const ctx = {
      socket,
      roomId,
      userId: participant.userId,
      token,
      closed: false,
      buffer: Buffer.alloc(0),
    };

    if (!this.rooms.has(roomId)) {
      this.rooms.set(roomId, new Set());
    }
    this.rooms.get(roomId).add(ctx);

    // Send initial authoritative room snapshot
    socket.write(
      encodeWsFrame(
        JSON.stringify({
          type: "ROOM_SNAPSHOT",
          room: joinCheck.data.room,
          participant: joinCheck.data.participant,
          sfu: joinCheck.data.sfu,
        })
      )
    );

    socket.on("data", async (chunk) => {
      ctx.buffer = Buffer.concat([ctx.buffer, chunk]);
      const { messages, remaining } = decodeWsFrames(ctx.buffer);
      ctx.buffer = remaining;

      for (const msg of messages) {
        if (msg.opcode === 0x8) {
          this._removeClient(ctx);
          return;
        }
        if (msg.opcode === 0x9) {
          try {
            socket.write(encodeWsFrame(msg.payload.toString("utf8"), 0xA));
          } catch {}
          continue;
        }
        if (msg.opcode !== 0x1) continue;

        let parsed;
        try {
          parsed = JSON.parse(msg.payload.toString("utf8"));
        } catch {
          continue;
        }

        await this._handleClientSignal(ctx, parsed);
      }
    });

    socket.on("close", () => this._removeClient(ctx));
    socket.on("error", () => this._removeClient(ctx));
  }

  async _handleClientSignal(ctx, msg) {
    const type = String(msg?.type || "").trim();
    if (!type) return;

    // Server-enforced publish/mic gate on SDP offers and mic toggles
    if (type === "SFU_OFFER" || type === "PUBLISH_AUDIO") {
      const authState = await this.authService.getAudioRoomDetails({
        token: ctx.token,
        roomId: ctx.roomId,
      });
      const currentParticipant = authState?.data?.room?.participants?.find(
        (p) => p.userId === ctx.userId
      );
      if (!authState?.ok || !currentParticipant || !currentParticipant.canSpeak || currentParticipant.isServerMuted) {
        this.sendToUser(ctx.roomId, ctx.userId, {
          type: "MIC_RESTRICTED",
          code: "MIC_RESTRICTED",
          message: "ارسال صدا تنها برای سخنرانان مجاز و غیرمعلق فعال است.",
        });
        return;
      }
      // Forward authorized SFU signaling frame to room coordinator/peers
      this.broadcastRoomEvent(ctx.roomId, {
        type: "SFU_SPEAKER_SIGNAL",
        fromUserId: ctx.userId,
        targetUserId: String(msg.targetUserId || ""),
        sdp: msg.sdp || "",
        candidate: msg.candidate || null,
      });
      return;
    }

    if (type === "SFU_ICE" || type === "SFU_ANSWER") {
      const targetUserId = String(msg.targetUserId || "");
      const payload = {
        type,
        fromUserId: ctx.userId,
        targetUserId,
        sdp: msg.sdp || "",
        candidate: msg.candidate || null,
      };
      if (targetUserId) {
        this.sendToUser(ctx.roomId, targetUserId, payload);
      } else {
        this.broadcastRoomEvent(ctx.roomId, payload);
      }
      return;
    }

    if (type === "MIC_STATE") {
      const res = await this.authService.updateAudioRoomMicState({
        token: ctx.token,
        roomId: ctx.roomId,
        micOn: Boolean(msg.micOn),
      });
      if (!res.ok) {
        this.sendToUser(ctx.roomId, ctx.userId, {
          type: "MIC_RESTRICTED",
          code: res.code,
          message: res.message,
        });
      }
    }
  }
}
