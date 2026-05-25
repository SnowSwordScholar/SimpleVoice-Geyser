import {initUI} from "./ui.js";
import {initWebSocket} from "./websocket.js";
import {initAudio} from "./audio/audio.js";
import {initI18n} from "./i18n.js";

export async function start() {
    initI18n();
    await initAudio();
    initWebSocket();
    initUI();
}

start();
