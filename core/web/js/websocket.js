import {onMicData, playAudio, resetAudioState} from "./audio/audio.js";
import {t, translateMessageType, translateServerMessage} from "./i18n.js";
import {log} from "./utils/logger.js";

let ws = null;
let reconnectTimeout = null;
let heartbeatInterval = null;
let lastCredentials = null;
let manualClose = false;

let reOpen = true; // flag to control auto-reopening

export function initWebSocket() {
    onMicData((packet) => {
        if (ws && ws.readyState === WebSocket.OPEN) {
            ws.send(packet);
        }
    });
}

export function connect(username, password, onStatusChange) {
    lastCredentials = { username, password };
    manualClose = false;
    reOpen = true; // Can reopen
    createSocket(onStatusChange);
}

function createSocket(onStatusChange) {
    const wsUrl = new URL("ws", new URL(".", location.href));
    wsUrl.protocol = location.protocol === "https:" ? "wss:" : "ws:";
    ws = new WebSocket(wsUrl.href);
    ws.binaryType = "arraybuffer";

    ws.onopen = () => {
        ws.send(JSON.stringify({ type: "join", ...lastCredentials }));
        startHeartbeat();
        log(t("ws.connected"));
    };

    ws.onmessage = (event) => {
        if (typeof event.data === "string") {
            try {

                const data = JSON.parse(event.data);
                if (data?.fatal === true) {
                    stopReconnection();
                }

                const message = typeof data.message === "string"
                    ? translateServerMessage(data.message)
                    : JSON.stringify(data);
                if (data.type !== "presence") {
                    log(`${translateMessageType(data.type || "info")}: ${message}`);
                }

                if (lastCredentials && data.type === "status" && isAuthenticatedStatus(data.message)) {
                    onStatusChange(true, lastCredentials.username);
                }

                if (data.type === "waiting") {
                    onStatusChange(false, null, "waiting", message);
                }

                if (data.type === "presence") {
                    onStatusChange(false, null, "presence", message, data);
                }

            } catch {
                log(t("ws.server", {message: event.data}));
            }
        } else {
            //    STRICT PCM decode
            const int16 = new Int16Array(event.data);
            const float32 = new Float32Array(int16.length);

            for (let i = 0; i < int16.length; i++) {
                float32[i] = int16[i] / 32768;
            }

            playAudio(float32);
        }
    };

    ws.onclose = (event) => {
        stopHeartbeat();
        log(t("ws.disconnected"));
        resetAudioState();

        const fatalClose = event?.code === 4003 || event?.reason === "fatal";
        if (fatalClose) {
            stopReconnection();
        }

        const shouldReconnect = !manualClose && lastCredentials && reOpen;
        onStatusChange(false, null, shouldReconnect ? "reconnecting" : "disconnected");

        if (shouldReconnect) {
            reconnectTimeout = setTimeout(() => {
                log(t("ws.reconnecting"));
                createSocket(onStatusChange);
            }, 3000);
        }
    };

    ws.onerror = () => {
        log(t("ws.error"));
    };
}

export function disconnect() {
    manualClose = true;
    lastCredentials = null;

    if (reconnectTimeout) {
        clearTimeout(reconnectTimeout);
        reconnectTimeout = null;
    }
    stopHeartbeat();

    if (ws) {
        ws.close();
        ws = null;
    }
}

export function sendChat(msg) {
    if (ws && ws.readyState === WebSocket.OPEN) {
        ws.send(JSON.stringify({ type: "chat", message: msg }));
    }
}

export function isConnected() {
    return ws && ws.readyState === WebSocket.OPEN;
}

function stopReconnection() {
    reOpen = false;
    clearTimeout(reconnectTimeout);
    reconnectTimeout = null; // prevent any pending reconnects
}

function isAuthenticatedStatus(message) {
    return typeof message === "string" && message.startsWith("Connected as ");
}

function startHeartbeat() {
    stopHeartbeat();
    heartbeatInterval = setInterval(() => {
        if (ws && ws.readyState === WebSocket.OPEN) {
            ws.send(JSON.stringify({ type: "ping" }));
        }
    }, 25000);
}

function stopHeartbeat() {
    if (heartbeatInterval) {
        clearInterval(heartbeatInterval);
        heartbeatInterval = null;
    }
}
