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

export class ChatSocketCoordinator {
  constructor(authService) {
    this.authService = authService;
    // Map<roomId, Set<clientCtx>>
    this.roomSubscribers = new Map();
    // Set<clientCtx>
    this.clients = new Set();
  }

  _canonicalRoomId(roomId) {
    if (typeof this.authService?._canonicalRoomId === "function") {
      return this.authService._canonicalRoomId(roomId);
    }
    const clean = String(roomId || "").trim();
    return clean === "room_mok_management" ? "room_mok_team_forum" : clean;
  }

  _send(ctx, payload) {
    if (ctx.closed) return;
    try {
      ctx.socket.write(encodeWsFrame(JSON.stringify(payload)));
    } catch {
      this._removeClient(ctx);
    }
  }

  _subscribeClientToRoom(ctx, roomId) {
    const cleanRoomId = this._canonicalRoomId(roomId);
    if (!cleanRoomId) return;
    if (!this.roomSubscribers.has(cleanRoomId)) {
      this.roomSubscribers.set(cleanRoomId, new Set());
    }
    this.roomSubscribers.get(cleanRoomId).add(ctx);
    ctx.rooms.add(cleanRoomId);
  }

  _unsubscribeClientFromRoom(ctx, roomId) {
    const cleanRoomId = this._canonicalRoomId(roomId);
    if (!cleanRoomId) return;
    ctx.rooms.delete(cleanRoomId);
    const set = this.roomSubscribers.get(cleanRoomId);
    if (set) {
      set.delete(ctx);
      if (set.size === 0) this.roomSubscribers.delete(cleanRoomId);
    }
  }

  _removeClient(ctx) {
    if (ctx.closed) return;
    ctx.closed = true;
    this.clients.delete(ctx);
    for (const rId of Array.from(ctx.rooms)) {
      const set = this.roomSubscribers.get(rId);
      if (set) {
        set.delete(ctx);
        if (set.size === 0) this.roomSubscribers.delete(rId);
      }
    }
    ctx.rooms.clear();
    try {
      ctx.socket.destroy();
    } catch {
      // ignore
    }
  }

  dispatchEvent(event) {
    if (!event || !event.type) return;
    const matchesTargetActor = (ctx, targetId) => {
      if (!targetId) return false;
      const tLower = targetId.toLowerCase();
      return (
        String(ctx.actorId || "").toLowerCase() === tLower ||
        String(ctx.rawUserId || "").toLowerCase() === tLower ||
        String(ctx.actorId || "").toLowerCase() === `admin:${tLower}`
      );
    };
    if (event.type === "ACCESS_REVOKED") {
      const targetId = String(event.targetActorId || "").trim();
      const targetRoomId = event.roomId ? this._canonicalRoomId(event.roomId) : "";
      for (const ctx of Array.from(this.clients)) {
        if (!matchesTargetActor(ctx, targetId)) continue;
        const isTeamForumEvent = targetRoomId === "room_mok_team_forum";
        const isSubscribed = !targetRoomId || ctx.rooms.has(targetRoomId);
        if (!isSubscribed && !isTeamForumEvent) continue;
        this._send(ctx, {
          type: "ACCESS_REVOKED",
          roomId: targetRoomId,
          status: event.status || "REVOKED",
          reason: event.reason || "دسترسی شما به این اتاق گفتگو لغو شد.",
        });
        if (!targetRoomId || (isTeamForumEvent && isSubscribed && ctx.rooms.size <= 1)) {
          this._removeClient(ctx);
        } else if (isSubscribed) {
          this._unsubscribeClientFromRoom(ctx, targetRoomId);
        }
      }
      return;
    }
    if (event.type === "TEAM_FORUM_ACCESS_UPDATED") {
      const targetId = String(event.targetActorId || "").trim();
      const targetRoomId = event.roomId ? this._canonicalRoomId(event.roomId) : "room_mok_team_forum";
      for (const ctx of Array.from(this.clients)) {
        if (!matchesTargetActor(ctx, targetId)) continue;
        this._send(ctx, {
          type: "TEAM_FORUM_ACCESS_UPDATED",
          roomId: targetRoomId,
          canAccess: Boolean(event.canAccess),
          accessStatus: event.accessStatus || (event.canAccess ? "GRANTED" : "NONE"),
          reason: event.reason || "",
        });
      }
      return;
    }

    const roomId = this._canonicalRoomId(event.roomId || "");
    if (!roomId) return;
    const subscribers = this.roomSubscribers.get(roomId);
    if (!subscribers || subscribers.size === 0) return;

    for (const ctx of Array.from(subscribers)) {
      if (ctx.closed) continue;
      if (typeof this.authService?.verifyToken === "function") {
        const tokenAuth = this.authService.verifyToken(ctx.token);
        if (!tokenAuth || !tokenAuth.ok) {
          this._send(ctx, {
            type: "ACCESS_REVOKED",
            roomId,
            reason: "نشست کاربری شما منقضی یا لغو شده است.",
          });
          this._removeClient(ctx);
          continue;
        }
      }
      if (typeof this.authService?.canAccessChatRoom === "function") {
        const roomCheck = this.authService.canAccessChatRoom({ token: ctx.token, roomId });
        if (!roomCheck || !roomCheck.ok) {
          this._send(ctx, {
            type: "ACCESS_REVOKED",
            roomId,
            reason: roomCheck?.message || "دسترسی شما به این اتاق گفتگو لغو شد.",
          });
          this._unsubscribeClientFromRoom(ctx, roomId);
          continue;
        }
      }
      if ((event.type === "MESSAGE_CREATED" || event.type === "MESSAGE_UPDATED") && event.rawMessage) {
        const formatted =
          typeof this.authService?._formatChatMessageForViewer === "function"
            ? this.authService._formatChatMessageForViewer(event.rawMessage, {
                viewerActorId: ctx.actorId,
                isMgmtViewer: ctx.isMgmtViewer,
              })
            : event.rawMessage;
        this._send(ctx, {
          type: event.type,
          roomId,
          message: formatted,
        });
      } else if (event.type === "ROOM_READ") {
        this._send(ctx, {
          type: "ROOM_READ",
          roomId,
          readerActorId: ctx.isMgmtViewer || ctx.actorId === event.readerActorId ? event.readerActorId : "",
          readerPublicUsername: event.readerPublicUsername || "",
          readMessageIds: Array.isArray(event.readMessageIds) ? event.readMessageIds : [],
          updatedCount: Number(event.updatedCount || 0),
        });
      } else {
        this._send(ctx, { ...event, roomId });
      }
    }
  }

  async handleUpgrade(req, socket) {
    const url = new URL(req.url || "/", "http://localhost");
    if (url.pathname !== "/ws/chat") {
      socket.write("HTTP/1.1 404 Not Found\r\n\r\n");
      socket.destroy();
      return;
    }

    const token =
      url.searchParams.get("token") ||
      (String(req.headers.authorization || "").startsWith("Bearer ")
        ? String(req.headers.authorization).slice(7).trim()
        : "");

    if (!token || typeof this.authService?.verifyToken !== "function") {
      socket.write("HTTP/1.1 401 Unauthorized\r\n\r\n");
      socket.destroy();
      return;
    }

    const auth = await this.authService.verifyToken(token);
    if (!auth.ok) {
      socket.write(`HTTP/1.1 ${auth.status || 401} Unauthorized\r\n\r\n`);
      socket.destroy();
      return;
    }

    const initialRoomId = this._canonicalRoomId(url.searchParams.get("roomId") || "");
    if (initialRoomId && typeof this.authService?.canAccessChatRoom === "function") {
      const roomCheck = await this.authService.canAccessChatRoom({ token, roomId: initialRoomId });
      if (!roomCheck.ok) {
        socket.write(`HTTP/1.1 ${roomCheck.status || 403} Forbidden\r\n\r\n`);
        socket.destroy();
        return;
      }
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

    const isMgmtViewer =
      auth.audience === "admin" ||
      (["Owner", "Admin"].includes(auth.user?.role) && Boolean(auth.user?.phoneVerified));
    const actorId =
      auth.audience === "user" ? auth.user.userId : `admin:${auth.admin.username}`;
    const rawUserId =
      auth.audience === "user" ? auth.user.userId : auth.admin.username;
    const senderInfo =
      typeof this.authService?._resolveSenderDisplayInfo === "function"
        ? this.authService._resolveSenderDisplayInfo(actorId)
        : { fullName: "", publicUsername: "" };

    const ctx = {
      socket,
      token,
      actorId,
      rawUserId,
      isMgmtViewer,
      displayName:
        senderInfo.fullName ||
        (auth.audience === "user" ? auth.user.fullName : auth.admin.username) ||
        "عضو MOK",
      publicUsername: senderInfo.publicUsername || "",
      rooms: new Set(),
      closed: false,
      buffer: Buffer.alloc(0),
    };

    this.clients.add(ctx);
    if (initialRoomId) {
      this._subscribeClientToRoom(ctx, initialRoomId);
      if (typeof this.authService?.recordPresenceHeartbeat === "function") {
        this.authService.recordPresenceHeartbeat({ token, roomId: initialRoomId });
      }
    }

    this._send(ctx, {
      type: "CONNECTED",
      roomId: initialRoomId,
      serverNowMs: typeof this.authService?.nowFn === "function" ? this.authService.nowFn() : Date.now(),
    });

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

        await this._handleClientMessage(ctx, parsed);
      }
    });

    socket.on("close", () => this._removeClient(ctx));
    socket.on("error", () => this._removeClient(ctx));
  }

  async _handleClientMessage(ctx, msg) {
    // Re-verify token on active client commands so revoked sessions fail immediately
    const auth = await this.authService.verifyToken(ctx.token);
    if (!auth.ok) {
      this._send(ctx, {
        type: "ACCESS_REVOKED",
        reason: auth.message || "نشست کاربری شما منقضی یا لغو شده است.",
      });
      this._removeClient(ctx);
      return;
    }

    const type = String(msg?.type || "").trim().toUpperCase();
    if (!type) return;

    if (type === "PING" || type === "HEARTBEAT") {
      const roomId = this._canonicalRoomId(msg.roomId || "");
      if (roomId && typeof this.authService?.recordPresenceHeartbeat === "function") {
        const presence = this.authService.recordPresenceHeartbeat({ token: ctx.token, roomId });
        if (presence.ok) {
          this.dispatchEvent({
            type: "PRESENCE_UPDATED",
            roomId,
            onlineCount: Array.isArray(presence.data?.users) ? presence.data.users.length : 1,
          });
        }
      }
      this._send(ctx, {
        type: "PONG",
        serverNowMs: typeof this.authService?.nowFn === "function" ? this.authService.nowFn() : Date.now(),
      });
      return;
    }

    if (type === "SUBSCRIBE_ROOM") {
      const roomId = this._canonicalRoomId(msg.roomId || "");
      if (!roomId) return;
      if (typeof this.authService?.canAccessChatRoom === "function") {
        const access = await this.authService.canAccessChatRoom({ token: ctx.token, roomId });
        if (!access.ok) {
          this._send(ctx, {
            type: "ROOM_ACCESS_DENIED",
            roomId,
            code: access.code || "FORBIDDEN",
            message: access.message || "دسترسی به این اتاق گفتگو مجاز نیست.",
          });
          return;
        }
      }
      this._subscribeClientToRoom(ctx, roomId);
      let onlineCount = 1;
      if (typeof this.authService?.recordPresenceHeartbeat === "function") {
        const presence = this.authService.recordPresenceHeartbeat({ token: ctx.token, roomId });
        if (presence.ok && Array.isArray(presence.data?.users)) {
          onlineCount = presence.data.users.length;
        }
      }
      this._send(ctx, {
        type: "SUBSCRIBED",
        roomId,
        onlineCount,
      });
      this.dispatchEvent({
        type: "PRESENCE_UPDATED",
        roomId,
        onlineCount,
      });
      return;
    }

    if (type === "UNSUBSCRIBE_ROOM") {
      const roomId = this._canonicalRoomId(msg.roomId || "");
      this._unsubscribeClientFromRoom(ctx, roomId);
      return;
    }

    if (type === "TYPING") {
      const roomId = this._canonicalRoomId(msg.roomId || "");
      if (!roomId || !ctx.rooms.has(roomId)) return;
      if ((roomId === "room_mok_team_forum" || roomId.startsWith("room_space_mgmt_")) && typeof this.authService?.canAccessChatRoom === "function") {
        const access = await this.authService.canAccessChatRoom({ token: ctx.token, roomId });
        if (!access.ok) {
          this._send(ctx, {
            type: "ACCESS_REVOKED",
            roomId,
            reason: access.message || "دسترسی شما به این اتاق گفتگو لغو شد.",
          });
          this._unsubscribeClientFromRoom(ctx, roomId);
          return;
        }
      }
      const subscribers = this.roomSubscribers.get(roomId);
      if (!subscribers) return;
      const payload = {
        type: "TYPING_UPDATE",
        roomId,
        displayName: ctx.displayName,
        publicUsername: ctx.publicUsername,
        isTyping: Boolean(msg.isTyping),
        atMs: typeof this.authService?.nowFn === "function" ? this.authService.nowFn() : Date.now(),
      };
      for (const peer of Array.from(subscribers)) {
        if (peer !== ctx && !peer.closed) {
          this._send(peer, payload);
        }
      }
      return;
    }

    if (type === "READ_ROOM") {
      const roomId = this._canonicalRoomId(msg.roomId || "");
      if (!roomId || typeof this.authService?.markChatMessagesRead !== "function") return;
      await this.authService.markChatMessagesRead({ token: ctx.token, roomId });
    }
  }
}
