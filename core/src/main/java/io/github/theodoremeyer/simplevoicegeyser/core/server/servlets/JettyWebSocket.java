package io.github.theodoremeyer.simplevoicegeyser.core.server.servlets;

import de.maxhenkel.voicechat.api.Group;
import de.maxhenkel.voicechat.api.VoicechatConnection;
import io.github.theodoremeyer.simplevoicegeyser.core.SvgCore;
import io.github.theodoremeyer.simplevoicegeyser.core.api.chat.SvgColor;
import io.github.theodoremeyer.simplevoicegeyser.core.api.sender.SvgPlayer;
import io.github.theodoremeyer.simplevoicegeyser.core.audio.SvgAudioSender;
import io.github.theodoremeyer.simplevoicegeyser.core.data.PlayerVcPswd;
import io.github.theodoremeyer.simplevoicegeyser.core.geyser.GeyserHook;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.eclipse.jetty.websocket.api.Session;
import org.eclipse.jetty.websocket.api.annotations.*;
import org.json.JSONObject;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

/**
 * Websocket session Class.
 */
@WebSocket
public final class JettyWebSocket {
    /**
     * Standard code for fatal errors
     */
    private static final int FATAL_CLOSE_CODE = 4003;
    private static final int POLICY_VIOLATION_CLOSE_CODE = 1008;
    private static final int INVALID_PAYLOAD_CLOSE_CODE = 1007;
    private static final int MESSAGE_TOO_LARGE_CLOSE_CODE = 1009;
    private static final int AUDIO_FRAME_BYTES = 1920;
    private static final int MAX_TEXT_MESSAGE_CHARS = 4096;
    private static final int MAX_CHAT_MESSAGE_CHARS = 256;
    private static final String WAITING_FOR_PLAYER_MESSAGE =
            "Authenticated. Waiting for Minecraft client to join.";
    private static final String WAITING_FOR_PLAYER_WITH_CHAT_MESSAGE =
            "Authenticated. Minecraft client is offline; voice is waiting, web chat is available.";
    private static final String WAITING_FOR_VOICE_CONNECTION_MESSAGE =
            "Authenticated. Waiting for Simple Voice Chat connection.";
    private static final String PLAYER_LEFT_WAITING_MESSAGE =
            "Minecraft client left the game. Waiting for it to rejoin.";

    private static final ScheduledExecutorService ATTACH_RETRY_EXECUTOR =
            Executors.newSingleThreadScheduledExecutor(runnable -> {
                Thread thread = new Thread(runnable, "SVG-WebSocket-Attach-Retry");
                thread.setDaemon(true);
                return thread;
            });

    /**
     * Automatic reason, if it's not defined.
     */
    private static final String FATAL_CLOSE_REASON = "fatal";

    /**
     * AuthLimiter to limit login tries per user
     * Max 5 failed attempts per minute, with a lockout duration of 5 minutes after reaching the limit.
     * This helps protect against brute-force attacks while allowing legitimate users to retry after a short period.
     * If this is triggered, easy reset of /svg pswd
     */
    private static final AuthRateLimiter AUTH_RATE_LIMITER = new AuthRateLimiter();

    /**
     * The Session that is the audio client.
     */
    private Session session;

    /**
     * UUID associated with this websocket/user
     */
    private UUID uuid;
    /**
     * Player that this websocket does audio for
     */
    private SvgPlayer player;
    /**
     * Whether the voice bridge is active.
     */
    private boolean voiceAttached = false;
    private boolean loginAccepted = false;
    private boolean webChatAllowed = false;
    private boolean joinAllowed = false;
    private boolean webPresenceNotified = false;
    /**
     * AudioSender associated with this.
     */
    private SvgAudioSender audioSender;
    private boolean originAccepted = false;
    private ScheduledFuture<?> attachRetryTask;
    private long attachRetryDeadline;

    /**
     * Create a websocket connection with a client
     */
    public JettyWebSocket() {}

    /**
     * When the client connects.
     * @param session the websocket session associated with this class.
     */
    @OnWebSocketConnect
    public void onConnect(Session session) {
        this.session = session;
        session.setIdleTimeout(Duration.ofMinutes(SvgCore.getConfig().IDLE_TIMEOUT.get()));
        SvgCore.getLogger().info("[Websocket] WebSocket connected: " + session.getRemoteAddress());

        if (!isAllowedOrigin(session)) {
            SvgCore.getLogger().warning("[WebSocket] Rejected connection from origin: " + getOrigin(session));
            session.close(POLICY_VIOLATION_CLOSE_CODE, "Origin not allowed");
            return;
        }

        originAccepted = true;
    }

    /**
     * Handles all NON vc messages sent by client.
     * @param message message sent by client.
     */
    @OnWebSocketMessage
    public void onMessage(String message) {
        if (!originAccepted) return;

        //ignore empty messages
        if (message == null || message.trim().isEmpty()) { //make sure the message is not empty
            return;
        }

        if (message.length() > MAX_TEXT_MESSAGE_CHARS) {
            if (session != null && session.isOpen()) {
                session.close(MESSAGE_TOO_LARGE_CLOSE_CODE, "Message too large");
            }
            return;
        }

        message = message.trim();

        //reject non JSON messages early
        if (!message.startsWith("{")) {
            sendMessage("error", "Invalid input. Expected a JSON object.", false);
            return;
        }

        try {
            JSONObject json = new JSONObject(message);
            String type = json.getString("type");

            switch (type) {
                case "join": { //handle the join form
                    join(json);
                    return;
                }

                case "chat": { //handle chat inputs.
                    chat(json);
                    return;
                }

                case "ping": {
                    return;
                }

                //handle unknown types
                case null, default:
                    sendMessage("error", "unknown type: " + type, false);
            }

        } catch (Exception e) {
            SvgCore.getLogger().severe("[VCBridge] code: 1, Exception: " + e.getMessage());
            SvgCore.debug("VCBridge", "error reading client data", e);
        }

    }

    /**
     * this copy is to handle audio data from the client.
     * I Don't really know too much about how to get pcmData from sent byte, all I know is that this is how Simple Voice Chat, and research wants me to do it
     * @param buffer the byte to process
     * @param offset the offset of the byte
     * @param length the int.
     */
    @OnWebSocketMessage
    public void onMessage(byte[] buffer, int offset, int length) {
        if (!originAccepted) return;

        int maxBytes = Math.max(AUDIO_FRAME_BYTES, SvgCore.getConfig().MAX_BINARY_MESSAGE_BYTES.get());
        if (length <= 0 || length > maxBytes) {
            SvgCore.getLogger().warning("[WebSocket] Rejected oversized audio frame from "
                    + (uuid != null ? uuid : "unauthenticated client") + ": " + length);
            if (session != null && session.isOpen()) {
                session.close(INVALID_PAYLOAD_CLOSE_CODE, "Invalid audio frame size");
            }
            return;
        }

        if (!loginAccepted || !voiceAttached || uuid == null) return; //make sure they signed in

        if (length != AUDIO_FRAME_BYTES) {
            SvgCore.getLogger().warning("[WebSocket] Dropped invalid audio frame size from " + uuid + ": " + length);
            return;
        }

        if (audioSender != null) { //make sure the sender is not null
            audioSender.sendOpus(Arrays.copyOfRange(buffer, offset, offset + length));
        }
    }

    /**
     * What to do when the websocket closes
     * @param statusCode code of how it exited
     * @param reason why the websocket closed
     */
    @OnWebSocketClose
    public void onClose(int statusCode, String reason) {
        cancelAttachRetry();
        if (uuid != null) { //make sure the uuid for the session is not null, needed to close senders/listeners
            String username = SvgCore.getPasswordManager().getUsername(uuid);
            String displayName = (username != null) ? username : uuid.toString();
            SvgCore.getLogger().info("[WebSocket] WebSocket for " + displayName + " closed: " + statusCode + " - " + reason);

            if (SvgCore.getWsManager().isCurrentClient(uuid, session)) {
                setWebPresenceIndicator(false);
            }

            if (voiceAttached || audioSender != null) {
                detachVoiceBridge();
            }
        } else {
            SvgCore.getLogger().warning("[WebSocket] Disconnected: unknown client for " + reason + ".");
        }
        SvgCore.getWsManager().removeClient(uuid, session);
    }

    /**
     * What to do on a websocket error
     * @param error the error thrown
     */
    @OnWebSocketError
    public void onError(Throwable error) {
        SvgCore.debug("WebSocket", "websocket error", error);
        SvgCore.getLogger().info("Error: " + error.getMessage());
    }

    private void join(@NonNull JSONObject json) {
        PlayerVcPswd playerVcPswd = SvgCore.getPasswordManager();
        String username = json.optString("username", "").trim();
        String password = json.optString("password", "");
        String authKey = getAuthKey(username);

        if (username.isEmpty()) {
            closeOnError("Username required.", false);
            return;
        }

        if (!AUTH_RATE_LIMITER.allow(authKey)) {
            closeOnError("Too many failed login attempts. Reset your password in-game with /svg pswd [password].",
                    false
            );
            return;
        }

        UUID storedUuid = playerVcPswd.getUUID(username);

        // Generic auth failure message
        if (storedUuid == null ||
                !playerVcPswd.isPasswordSet(username) ||
                !playerVcPswd.validatePassword(username, password)) {

            AUTH_RATE_LIMITER.recordFailure(authKey);

            closeOnError("Access Denied: Invalid username or password.", false);
            return;
        }

        // Move uuid assignment until AFTER validation succeeds
        this.uuid = storedUuid;

        if (!SvgCore.getWsManager().addClient(uuid, this.session, this)) {
            AUTH_RATE_LIMITER.recordFailure(authKey);

            closeOnError("Access Denied: Failed to Join.", false);
            return;
        }

        loginAccepted = true;
        AUTH_RATE_LIMITER.reset(authKey);
        refreshOnlinePermissions();
        setWebPresenceIndicator(true);
        sendPresence();

        if (!tryAttachVoiceBridge()) {
            scheduleAttachRetry();
        }

        SvgCore.getLogger().info("[WebSocket] " + username + " authenticated with UUID: " + uuid);
    }

    /**
     * Attempts to attach the authenticated websocket to the player's active voice chat connection.
     * @return whether the voice bridge is active
     */
    public synchronized boolean tryAttachVoiceBridge() {
        return tryAttachVoiceBridge(true);
    }

    /**
     * Checks whether the authenticated web session is still connected.
     * @return true when this web tab is logged in and open
     */
    public boolean isWebSessionActive() {
        return loginAccepted && session != null && session.isOpen();
    }

    /**
     * Pauses audio forwarding while keeping the authenticated websocket alive.
     * @param message message sent to the web client
     */
    public synchronized void pauseVoiceBridge(String message) {
        if (uuid == null || !loginAccepted) {
            return;
        }

        if (player != null) {
            SvgCore.getGroupManager().rememberJoinedGroup(player);
        }

            if (voiceAttached || audioSender != null) {
                detachVoiceBridge();
            }

        player = null;
        sendMessage("waiting", message == null ? PLAYER_LEFT_WAITING_MESSAGE : message, false);
        sendPresence();
        scheduleAttachRetry();
    }

    private synchronized boolean tryAttachVoiceBridge(boolean notifyWaiting) {
        if (!loginAccepted || uuid == null || session == null || !session.isOpen()) {
            return false;
        }

        refreshOnlinePermissions();

        if (voiceAttached && audioSender != null) {
            return true;
        }

        this.player = SvgCore.getPlayerManager().getPlayer(uuid);

        if (player == null) {
            if (notifyWaiting) {
                sendMessage("waiting", waitingForPlayerMessage(), false);
                sendPresence();
            }
            return false;
        }

        setWebPresenceIndicator(true);

        if (!joinAllowed) {
            if (webChatAllowed) {
                if (notifyWaiting) {
                    sendMessage("waiting", waitingForPlayerMessage(), false);
                    sendPresence();
                }
                return false;
            }
            closeOnError("Access Denied: Missing permission svg.vc.join.", true);
            return false;
        }

        if (!webPresenceNotified) {
            player.sendMessage(SvgCore.getPrefix() + SvgColor.translateAltColorCodes('&',
                    "Web voice tab is online for this account."));
            webPresenceNotified = true;
        }

        if (!isBedrockAllowed()) {
            return false;
        }

        if (SvgCore.getBridge().getVcServerApi() == null) {
            if (notifyWaiting) {
                sendMessage("waiting", WAITING_FOR_VOICE_CONNECTION_MESSAGE, false);
                sendPresence();
            }
            return false;
        }

        VoicechatConnection connection =
                SvgCore.getBridge().getVcServerApi().getConnectionOf(uuid);

        if (connection == null) {
            if (notifyWaiting) {
                sendMessage("waiting", WAITING_FOR_VOICE_CONNECTION_MESSAGE, false);
                sendPresence();
            }
            return false;
        }

        if (connection.isInstalled()) {
            closeOnError("Access Denied: Can't Join server with mod installed or Connection is Null", false);
            return false;
        }

        boolean restoredGroup = SvgCore.getGroupManager().restoreRememberedGroup(player);

        if (!restoredGroup && SvgCore.getConfig().DEFAULT_GROUP_ENABLED.get()) {
            String gPswd = SvgCore.getConfig().DEFAULT_GROUP_PASSWORD.get();

            SvgCore.getGroupManager().createGroup(
                    player, "Svg", gPswd, Group.Type.OPEN, false, true
            );
        }

        SvgCore.getBridge().registerAudioListener(uuid, session);
        this.audioSender = SvgCore.getBridge().registerAudioSender(uuid);

        if (audioSender == null) {
            SvgCore.getBridge().unregisterAudioListener(uuid);
            if (notifyWaiting) {
                sendMessage("waiting", WAITING_FOR_VOICE_CONNECTION_MESSAGE, false);
                sendPresence();
            }
            return false;
        }

        voiceAttached = true;
        cancelAttachRetry();
        sendMessage("status", "Connected as " + player.getName() + ".", false);
        sendPresence();
        SvgCore.getLogger().info("[WebSocket] " + player.getName() + " attached voice bridge with UUID: " + uuid);
        return true;
    }

    private boolean isBedrockAllowed() {
        if (!SvgCore.getConfig().REQUIRE_BEDROCK.get()) {
            return true;
        }

        if (player != null && player.hasPermission("svg.vc.bypassbedrock")) {
            return true;
        }

        Boolean bedrock = GeyserHook.isBedrock(uuid);
        if (bedrock == null) {
            SvgCore.getLogger().warning(
                    "Unable to enforce: client.requireBedrock. Please install floodgate or geyser"
            );
            return true;
        }

        if (!bedrock) {
            closeOnError("Access Denied: You must be a Bedrock player to join!", false);
            return false;
        }

        return true;
    }

    private void detachVoiceBridge() {
        if (uuid == null) {
            return;
        }

        SvgCore.getBridge().unregisterAudioSender(uuid);
        SvgCore.getBridge().unregisterAudioListener(uuid);
        audioSender = null;
        voiceAttached = false;
    }

    private void setWebPresenceIndicator(boolean online) {
        if (uuid == null) {
            return;
        }

        String username = player != null ? player.getName() : SvgCore.getPasswordManager().getUsername(uuid);
        SvgCore.getPlatform().setWebPresenceIndicator(uuid, username, online);
    }

    private void scheduleAttachRetry() {
        if (attachRetryTask != null && !attachRetryTask.isDone()) {
            return;
        }

        attachRetryDeadline = System.currentTimeMillis()
                + Duration.ofSeconds(Math.max(5, SvgCore.getConfig().VC_TIMEOUT.get())).toMillis();

        attachRetryTask = ATTACH_RETRY_EXECUTOR.scheduleAtFixedRate(() -> {
            try {
                if (session == null || !session.isOpen() || !loginAccepted || voiceAttached) {
                    cancelAttachRetry();
                    return;
                }

                if (System.currentTimeMillis() > attachRetryDeadline) {
                    if (joinAllowed || webChatAllowed) {
                        attachRetryDeadline = System.currentTimeMillis()
                                + Duration.ofSeconds(Math.max(5, SvgCore.getConfig().VC_TIMEOUT.get())).toMillis();
                        sendMessage("waiting", waitingForPlayerMessage(), false);
                        sendPresence();
                        return;
                    }
                    closeOnError("Timeout: You didn’t join the server in time.", false);
                    cancelAttachRetry();
                    return;
                }

                tryAttachVoiceBridge(false);
            } catch (Exception e) {
                SvgCore.debug("WebSocket", "failed to attach waiting voice bridge", e);
            }
        }, 1L, 1L, TimeUnit.SECONDS);
    }

    private void cancelAttachRetry() {
        if (attachRetryTask != null) {
            attachRetryTask.cancel(false);
            attachRetryTask = null;
        }
    }

    private void chat(JSONObject json) {
        String chatMessage = json.optString("message", "").trim();
        if (!loginAccepted || uuid == null) {
            sendMessage("error", "Access Denied: You must be authenticated.", false);
            return;
        }

        if (!SvgCore.getConfig().WEB_CHAT_ENABLED.get()) {
            sendMessage("error", "Web chat is disabled on this server.", false);
            return;
        }

        refreshOnlinePermissions();

        if (!webChatAllowed) {
            sendMessage("error", "Access Denied: Missing permission svg.vc.webchat.", false);
            sendPresence();
            return;
        }

        if (!chatMessage.isEmpty()) {
            chatMessage = sanitizeChat(chatMessage);
            if (chatMessage.isEmpty()) {
                sendMessage("error", "Message contains no valid characters.", false);
                return;
            }

            String savedName = SvgCore.getPasswordManager().getUsername(uuid);
            String displayName = (player != null) ? player.getName() :
                    savedName != null ? savedName : uuid.toString();
            displayName = sanitizeChat(displayName);
            if (chatMessage.length() > MAX_CHAT_MESSAGE_CHARS) {
                chatMessage = chatMessage.substring(0, MAX_CHAT_MESSAGE_CHARS);
            }

            if (player != null) {
                broadcastWebChat(displayName, chatMessage, uuid);
            } else {
                broadcastWebChat(displayName, chatMessage, uuid);
            }
        }
    }

    private void refreshOnlinePermissions() {
        if (uuid == null) {
            return;
        }

        SvgPlayer onlinePlayer = SvgCore.getPlayerManager().getPlayer(uuid);
        if (onlinePlayer == null) {
            String savedName = SvgCore.getPasswordManager().getUsername(uuid);
            joinAllowed = joinAllowed || SvgCore.getPlatform()
                    .hasAccountPermission(uuid, savedName, "svg.vc.join");
            webChatAllowed = webChatAllowed || SvgCore.getPlatform()
                    .hasAccountPermission(uuid, savedName, "svg.vc.webchat");
            return;
        }

        player = onlinePlayer;
        joinAllowed = joinAllowed || onlinePlayer.hasPermission("svg.vc.join");
        webChatAllowed = webChatAllowed || onlinePlayer.hasPermission("svg.vc.webchat");
    }

    private String waitingForPlayerMessage() {
        return SvgCore.getConfig().WEB_CHAT_ENABLED.get() && webChatAllowed
                ? WAITING_FOR_PLAYER_WITH_CHAT_MESSAGE
                : WAITING_FOR_PLAYER_MESSAGE;
    }

    private void sendPresence() {
        if (session == null || !session.isOpen()) {
            return;
        }

        refreshOnlinePermissions();
        boolean minecraftOnline = uuid != null && SvgCore.getPlayerManager().isPlayerOnline(uuid);
        boolean webChatAvailable = loginAccepted && SvgCore.getConfig().WEB_CHAT_ENABLED.get() && webChatAllowed;

        JSONObject json = new JSONObject();
        json.put("type", "presence");
        json.put("message", presenceMessage(minecraftOnline, webChatAvailable));
        json.put("authenticated", loginAccepted);
        json.put("minecraftOnline", minecraftOnline);
        json.put("voiceConnected", voiceAttached);
        json.put("webChatAvailable", webChatAvailable);
        sendJson(json);
    }

    private String presenceMessage(boolean minecraftOnline, boolean webChatAvailable) {
        if (!loginAccepted) {
            return "Web session is offline.";
        }
        if (voiceAttached) {
            return "Web voice tab is connected to Simple Voice Chat.";
        }
        if (minecraftOnline) {
            return "Minecraft client is online; waiting for Simple Voice Chat connection.";
        }
        if (webChatAvailable) {
            return "Minecraft client is offline; web chat is available.";
        }
        return "Minecraft client is offline; voice is waiting.";
    }

    /**
     * Checks whether this authenticated web session may receive web chat.
     * @return true when chat relay is enabled and the account has permission
     */
    public boolean canReceiveWebChat() {
        refreshOnlinePermissions();
        return loginAccepted
                && session != null
                && session.isOpen()
                && SvgCore.getConfig().WEB_CHAT_ENABLED.get()
                && webChatAllowed;
    }

    /**
     * Sends an in-game chat line to this web session.
     * @param displayName sender display name
     * @param message chat message
     */
    public void receiveMinecraftChat(String displayName, String message) {
        if (!canReceiveWebChat()) {
            return;
        }
        sendMessage("chat", sanitizeChat(displayName) + ": " + sanitizeChat(message), false);
    }

    /**
     * Sends a non-fatal presence/status line to this web session.
     * @param message status message
     */
    public void receiveViewerPresence(String message) {
        if (!loginAccepted || session == null || !session.isOpen()) {
            return;
        }
        sendMessage("info", message, false);
    }

    private boolean isAllowedOrigin(Session session) {
        List<String> allowedOrigins = SvgCore.getConfig().ALLOWED_ORIGINS.get();
        String origin = normalizeOrigin(getOrigin(session));

        if (allowedOrigins.stream().anyMatch("*"::equals)) {
            return true;
        }

        if (allowedOrigins.isEmpty()) {
            return isSameHostOrigin(origin, session);
        }

        if (origin == null || origin.isBlank()) {
            return false;
        }

        return allowedOrigins.stream()
                .map(this::normalizeOrigin)
                .anyMatch(allowedOrigin -> allowedOrigin != null && origin.equalsIgnoreCase(allowedOrigin))
                || isSameHostOrigin(origin, session);
    }

    private String getOrigin(Session session) {
        try {
            return session.getUpgradeRequest().getHeader("Origin");
        } catch (Exception ignored) {
            return null;
        }
    }

    private String normalizeOrigin(String origin) {
        if (origin == null || origin.isBlank()) {
            return null;
        }

        try {
            URI uri = URI.create(origin.trim());
            if (uri.getScheme() == null || uri.getHost() == null) {
                return origin.trim();
            }

            String scheme = uri.getScheme().toLowerCase(Locale.ROOT);
            String host = uri.getHost().toLowerCase(Locale.ROOT);
            int port = uri.getPort();
            return scheme + "://" + formatHostPort(scheme, host, port);
        } catch (IllegalArgumentException ignored) {
            return origin.trim();
        }
    }

    private boolean isSameHostOrigin(String origin, Session session) {
        if (origin == null || session == null) {
            return false;
        }

        String originHost = originHostPort(origin);
        if (originHost == null) {
            return false;
        }

        return hostHeaderMatches(originHost, getHeader(session, "X-Forwarded-Host"))
                || hostHeaderMatches(originHost, getForwardedHeaderValue(session, "host"))
                || hostHeaderMatches(originHost, getHeader(session, "Host"));
    }

    private String originHostPort(String origin) {
        try {
            URI uri = URI.create(origin);
            if (uri.getScheme() == null || uri.getHost() == null) {
                return null;
            }
            return formatHostPort(uri.getScheme().toLowerCase(Locale.ROOT),
                    uri.getHost().toLowerCase(Locale.ROOT),
                    uri.getPort());
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    private String formatHostPort(String scheme, String host, int port) {
        String formattedHost = host.contains(":") && !host.startsWith("[") ? "[" + host + "]" : host;
        if (port < 0 || ("http".equals(scheme) && port == 80) || ("https".equals(scheme) && port == 443)) {
            return formattedHost;
        }
        return formattedHost + ":" + port;
    }

    private boolean hostHeaderMatches(String originHost, String headerValue) {
        if (originHost == null || headerValue == null || headerValue.isBlank()) {
            return false;
        }

        for (String part : headerValue.split(",")) {
            String normalized = normalizeHostHeader(part);
            if (originHost.equalsIgnoreCase(normalized)) {
                return true;
            }
        }
        return false;
    }

    private String normalizeHostHeader(String headerValue) {
        String value = headerValue.trim();
        if (value.isBlank()) {
            return null;
        }

        try {
            if (value.contains("://")) {
                URI uri = URI.create(value);
                if (uri.getHost() == null) {
                    return null;
                }
                return formatHostPort(uri.getScheme() == null ? "http" : uri.getScheme().toLowerCase(Locale.ROOT),
                        uri.getHost().toLowerCase(Locale.ROOT),
                        uri.getPort());
            }
        } catch (IllegalArgumentException ignored) {
            return null;
        }

        int slash = value.indexOf('/');
        if (slash >= 0) {
            value = value.substring(0, slash);
        }
        value = value.toLowerCase(Locale.ROOT);
        if (value.endsWith(":80")) {
            return value.substring(0, value.length() - 3);
        }
        if (value.endsWith(":443")) {
            return value.substring(0, value.length() - 4);
        }
        return value;
    }

    private String getHeader(Session session, String name) {
        try {
            return session.getUpgradeRequest().getHeader(name);
        } catch (Exception ignored) {
            return null;
        }
    }

    private String getForwardedHeaderValue(Session session, String key) {
        String forwarded = getHeader(session, "Forwarded");
        if (forwarded == null) {
            return null;
        }

        for (String section : forwarded.split(";")) {
            String[] pair = section.trim().split("=", 2);
            if (pair.length == 2 && key.equalsIgnoreCase(pair[0].trim())) {
                return pair[1].trim().replace("\"", "");
            }
        }
        return null;
    }

    private String getAuthKey(String username) {
        String remote = "unknown";
        if (session != null && session.getRemoteAddress() instanceof InetSocketAddress address) {
            if (address.getAddress() != null) {
                remote = address.getAddress().getHostAddress();
            } else {
                remote = address.getHostString();
            }
        }
        return username.toLowerCase(Locale.ROOT) + "@" + remote;
    }

    private String sanitizeChat(String message) {
        StringBuilder cleaned = new StringBuilder(message.length());
        for (int i = 0; i < message.length(); i++) {
            char c = message.charAt(i);
            if (c == '§' || Character.isISOControl(c)) {
                continue;
            }
            if (c == '&' && i + 1 < message.length() && isFormattingCode(message.charAt(i + 1))) {
                i++;
                continue;
            }
            cleaned.append(c);
        }
        return cleaned.toString().trim();
    }

    private boolean isFormattingCode(char c) {
        char lower = Character.toLowerCase(c);
        return (lower >= '0' && lower <= '9') ||
                (lower >= 'a' && lower <= 'f') ||
                (lower >= 'k' && lower <= 'o') ||
                lower == 'r' ||
                lower == 'x';
    }

    private void broadcastWebChat(String displayName, String chatMessage, UUID senderUuid) {
        String message = "[Web Chat] " + displayName + ": " + chatMessage;
        for (SvgPlayer p : SvgCore.getPlayerManager().getAllPlayers()) {
            p.sendMessage(message);
        }
        SvgCore.getWsManager().broadcastWebChat(displayName, chatMessage, senderUuid);
        SvgCore.getLogger().info(message);
    }

    private void sendMessage(String type, String message, boolean log) {
        sendMessage(type, message, log, false);
    }

    private void sendJson(JSONObject json) {
        try {
            if (session != null && session.isOpen()) {
                session.getRemote().sendString(json.toString());
            }
        } catch (IOException e) {
            SvgCore.getLogger().severe(e.toString());
        }
    }

    private void sendMessage(String type, String message, boolean log, boolean fatal) {
        JSONObject json = new JSONObject();
        json.put("type", type);
        json.put("message", message);
        json.put("fatal", fatal);
        sendJson(json);


        if (player != null) {
            player.sendMessage(SvgCore.getPrefix() + SvgColor.translateAltColorCodes('&', message));
        }
        if (log) {
            SvgCore.getLogger().info("[WebSocket] " + type + ": " + uuid + ": " + message);
        }
    }

    private void closeOnError(String message, boolean log) {
        sendMessage("error", message, log, true);
        if (session != null && session.isOpen()) {
            session.close(FATAL_CLOSE_CODE, FATAL_CLOSE_REASON);
        }
    }

    /**
     * Clear the user from the tracked failure list
     * @param username username to clear
     */
    public static void clearAuthFailures(String username) {
        AUTH_RATE_LIMITER.resetUser(username);
    }

    private static final class AuthRateLimiter {

        private final ConcurrentHashMap<String, Entry> entries =
                new ConcurrentHashMap<>();

        private boolean allow(String authKey) {
            long now = System.currentTimeMillis();
            long windowMillis = Duration.ofMinutes(1L).toMillis();

            cleanupStaleEntries(now);

            Entry entry = entries.computeIfAbsent(
                    authKey,
                    unused -> new Entry()
            );

            synchronized (entry) {

                entry.lastSeen = now;

                // Lock still active
                if (now < entry.lockUntil) {
                    return false;
                }

                // Reset rolling window
                if (now - entry.windowStart > windowMillis) {
                    entry.windowStart = now;
                    entry.failures = 0;
                    entry.lockUntil = 0;
                }

                return true;
            }
        }

        private void recordFailure(String authKey) {
            long now = System.currentTimeMillis();
            int maxFailures = Math.max(1, SvgCore.getConfig().MAX_AUTH_FAILURES_PER_MINUTE.get());
            long windowMillis = Duration.ofMinutes(1L).toMillis();
            long lockMillis = Duration.ofMinutes(Math.max(1, SvgCore.getConfig().AUTH_LOCKOUT_MINUTES.get())).toMillis();

            cleanupStaleEntries(now);

            Entry entry = entries.computeIfAbsent(
                    authKey,
                    unused -> new Entry()
            );

            synchronized (entry) {

                entry.lastSeen = now;

                // Reset expired window
                if (now - entry.windowStart > windowMillis) {
                    entry.windowStart = now;
                    entry.failures = 0;
                    entry.lockUntil = 0;
                }

                entry.failures++;

                if (entry.failures >= maxFailures) {

                    entry.lockUntil = now + lockMillis;

                    entry.failures = 0;
                    entry.windowStart = now;

                    SvgCore.getLogger().warning(
                            "[WebSocket] Account temporarily locked due to repeated failed logins: "
                                    + authKey
                    );
                }
            }
        }

        private void reset(String authKey) { entries.remove(authKey); }

        private void resetUser(String username) {
            if (username == null || username.isBlank()) {
                return;
            }
            String normalized = username.toLowerCase(Locale.ROOT);
            String prefix = normalized + "@";
            entries.keySet().removeIf(key -> key.equals(normalized) || key.startsWith(prefix));
        }

        private void cleanupStaleEntries(long now) {
            long windowMillis = Duration.ofMinutes(1L).toMillis();
            long lockMillis = Duration.ofMinutes(Math.max(1, SvgCore.getConfig().AUTH_LOCKOUT_MINUTES.get())).toMillis();
            long maxAge = windowMillis + lockMillis;

            entries.entrySet().removeIf(entry ->
                    now - entry.getValue().lastSeen > maxAge &&
                            now >= entry.getValue().lockUntil
            );
        }

        private static final class Entry {
            private long windowStart = System.currentTimeMillis();
            private int failures = 0;
            private long lockUntil = 0;
            private long lastSeen = System.currentTimeMillis();
        }
    }
}
