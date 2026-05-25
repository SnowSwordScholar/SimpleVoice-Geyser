const STORAGE_KEY = "svgLanguage";

export const LANGUAGE_CHANGE_EVENT = "svg:languagechange";

const dictionaries = {
    en: {
        "app.title": "SimpleVoice-Geyser",
        "app.heading": "SimpleVoice-Geyser",
        "app.kicker": "Bedrock voice bridge",
        "section.connection": "Connection",
        "section.session": "Session",
        "section.controls": "Controls",
        "form.username": "Username",
        "form.password": "Password",
        "form.showPassword": "Show",
        "form.hidePassword": "Hide",
        "form.rememberCredentials": "Remember credentials on this device",
        "form.microphone": "Microphone",
        "form.speaker": "Speaker",
        "form.loadingMics": "Loading microphones",
        "form.loadingSpeakers": "Loading speakers",
        "form.refreshDevices": "Allow / Refresh Devices",
        "form.join": "Join",
        "form.leave": "Leave",
        "noscript.error": "Error:",
        "noscript.required": "JavaScript is required to use this application.",
        "status.waiting": "Waiting to join...",
        "status.connecting": "Connecting...",
        "status.connectedAs": "Connected as {username}",
        "status.waitingForGame": "Waiting for Minecraft client to join...",
        "status.disconnected": "Disconnected",
        "chat.message": "Message",
        "chat.placeholder": "Type a message...",
        "chat.send": "Send",
        "chat.you": "[You] {message}",
        "session.clearLog": "Clear log",
        "presence.webTab": "Web tab",
        "presence.minecraft": "Minecraft",
        "presence.voice": "Voice",
        "presence.webChat": "Web Chat",
        "presence.online": "Online",
        "presence.offline": "Offline",
        "presence.connected": "Connected",
        "presence.waiting": "Waiting",
        "presence.available": "Available",
        "presence.unavailable": "Unavailable",
        "controls.microphone": "Microphone",
        "controls.mute": "Mute",
        "controls.unmute": "Unmute",
        "controls.micActivity": "Mic activity",
        "controls.transmitMode": "Transmit Mode",
        "controls.voiceActivity": "Voice Activity",
        "controls.pushToTalk": "Push-To-Talk",
        "controls.voiceThreshold": "Voice threshold",
        "controls.disableVoiceThreshold": "Always transmit in voice activity mode",
        "controls.thresholdOff": "Off",
        "controls.pttBinding": "PTT Binding",
        "controls.bindPtt": "Bind Push-to-Talk",
        "controls.clearBinding": "Clear Binding",
        "controls.allowBackgroundPtt": "Allow background controller PTT",
        "controls.holdToTalk": "Hold to Talk",
        "controls.fullscreenPtt": "Fullscreen PTT",
        "controls.exitFullscreen": "Exit Fullscreen",
        "controls.devToolsOpen": "Developer Tools ▲",
        "controls.devToolsClosed": "Developer Tools ▼",
        "controls.debugAudio": "Debug Audio",
        "controls.testSound": "Test Sound",
        "language.label": "Language",
        "language.auto": "Browser default",
        "language.english": "English",
        "language.chinese": "简体中文",
        "device.defaultMicrophone": "Default microphone",
        "device.defaultSpeaker": "Default speaker",
        "device.microphoneNumber": "Microphone {number}",
        "device.speakerNumber": "Speaker {number}",
        "log.audioDevicesLoaded": "Audio devices loaded successfully.",
        "log.audioDevicesFailed": "Failed to load audio devices.",
        "log.audioDeviceListRefreshed": "Audio device list refreshed.",
        "log.audioDeviceRefreshFailed": "Failed to refresh audio devices.",
        "log.audioPermissionGranted": "Audio permission granted. Device list refreshed.",
        "log.audioPermissionFailed": "Failed to get audio permission. Check browser permissions.",
        "log.microphoneStartFailed": "Failed to start microphone. Check permissions/device and try again.",
        "audio.enumerateUnsupported": "Media device enumeration is not supported by this browser/context.",
        "audio.enumerateFailed": "Failed to enumerate audio devices:",
        "audio.outputDefault": "Using default audio output device.",
        "audio.outputSetAudioContext": "AudioContext output set to device {deviceId}",
        "audio.outputSetAudioElement": "AudioElement output set to device {deviceId}",
        "audio.outputContextFallback": "Failed to set audio context sink ID, falling back to audio element",
        "audio.outputContextUnsupported": "AudioContext does not support setSinkId, falling back to audio element",
        "audio.outputElementFailed": "Failed to set audio element sink ID",
        "audio.outputElementUnsupported": "Audio element does not support setSinkId, cannot set output device",
        "audio.outputUnavailable": "No method available to set audio output device",
        "ws.connected": "Connected.",
        "ws.disconnected": "Disconnected.",
        "ws.reconnecting": "Reconnecting...",
        "ws.error": "WebSocket error occurred.",
        "ws.server": "Server: {message}",
        "server.connectedAs": "Connected as {username}.",
        "messageType.error": "error",
        "messageType.status": "status",
        "messageType.chat": "chat",
        "messageType.waiting": "waiting",
        "messageType.info": "info",
        "common.enabled": "enabled",
        "common.disabled": "disabled",
        "ptt.noBinding": "No binding set. Use the hold button or add a binding.",
        "ptt.talking": "Talking...",
        "ptt.capturePrompt": "Press a key, mouse button, or controller button...",
        "ptt.waitingInput": "Waiting for input... press Escape to cancel.",
        "ptt.backgroundState": "Background PTT {state}.",
        "ptt.bindingSaved": "Push-to-talk binding saved: {binding}",
        "ptt.bindingCleared": "Push-to-talk binding cleared.",
        "ptt.boundTo": "Bound to {binding}",
        "ptt.boundToController": "Bound to Controller {button}",
        "ptt.controllerConnected": "Controller connected: {id}",
        "ptt.controllerDisconnected": "Controller disconnected: {id}",
        "mouse.left": "Mouse Left Button",
        "mouse.middle": "Mouse Middle Button",
        "mouse.right": "Mouse Right Button",
        "mouse.back": "Mouse Back Button",
        "mouse.forward": "Mouse Forward Button",
        "mouse.button": "Mouse Button {button}",
        "keyboard.Space": "Space",
        "keyboard.Escape": "Escape",
        "keyboard.ShiftLeft": "Left Shift",
        "keyboard.ShiftRight": "Right Shift",
        "keyboard.ControlLeft": "Left Ctrl",
        "keyboard.ControlRight": "Right Ctrl",
        "keyboard.AltLeft": "Left Alt",
        "keyboard.AltRight": "Right Alt",
        "keyboard.MetaLeft": "Left Meta",
        "keyboard.MetaRight": "Right Meta",
        "footer.githubAlt": "GitHub",
        "footer.fork": "THMC fork",
        serverMessages: {}
    },
    zh: {
        "app.title": "SimpleVoice-Geyser",
        "app.heading": "SimpleVoice-Geyser",
        "app.kicker": "基岩版语音桥接",
        "section.connection": "连接",
        "section.session": "会话",
        "section.controls": "控制",
        "form.username": "用户名",
        "form.password": "密码",
        "form.showPassword": "显示",
        "form.hidePassword": "隐藏",
        "form.rememberCredentials": "在此设备上保存登录凭据",
        "form.microphone": "麦克风",
        "form.speaker": "扬声器",
        "form.loadingMics": "正在加载麦克风",
        "form.loadingSpeakers": "正在加载扬声器",
        "form.refreshDevices": "授权/刷新设备",
        "form.join": "加入",
        "form.leave": "断开",
        "noscript.error": "错误：",
        "noscript.required": "此页面需要启用 JavaScript。",
        "status.waiting": "等待加入...",
        "status.connecting": "正在连接...",
        "status.connectedAs": "已连接为 {username}",
        "status.waitingForGame": "正在等待 Minecraft 客户端加入...",
        "status.disconnected": "已断开连接",
        "chat.message": "消息",
        "chat.placeholder": "输入消息...",
        "chat.send": "发送",
        "chat.you": "[你] {message}",
        "session.clearLog": "清空日志",
        "presence.webTab": "网页标签页",
        "presence.minecraft": "Minecraft",
        "presence.voice": "语音",
        "presence.webChat": "网页聊天",
        "presence.online": "在线",
        "presence.offline": "离线",
        "presence.connected": "已连接",
        "presence.waiting": "等待中",
        "presence.available": "可用",
        "presence.unavailable": "不可用",
        "controls.microphone": "麦克风",
        "controls.mute": "静音",
        "controls.unmute": "取消静音",
        "controls.micActivity": "麦克风活动",
        "controls.transmitMode": "发言模式",
        "controls.voiceActivity": "语音触发",
        "controls.pushToTalk": "按键说话",
        "controls.voiceThreshold": "语音触发阈值",
        "controls.disableVoiceThreshold": "语音触发模式下始终传输",
        "controls.thresholdOff": "关闭",
        "controls.pttBinding": "按键说话绑定",
        "controls.bindPtt": "绑定按键说话",
        "controls.clearBinding": "清除绑定",
        "controls.allowBackgroundPtt": "允许后台手柄按键说话",
        "controls.holdToTalk": "按住说话",
        "controls.fullscreenPtt": "全屏按键说话",
        "controls.exitFullscreen": "退出全屏",
        "controls.devToolsOpen": "开发者工具 ▲",
        "controls.devToolsClosed": "开发者工具 ▼",
        "controls.debugAudio": "调试音频",
        "controls.testSound": "测试声音",
        "language.label": "语言",
        "language.auto": "跟随浏览器",
        "language.english": "English",
        "language.chinese": "简体中文",
        "device.defaultMicrophone": "默认麦克风",
        "device.defaultSpeaker": "默认扬声器",
        "device.microphoneNumber": "麦克风 {number}",
        "device.speakerNumber": "扬声器 {number}",
        "log.audioDevicesLoaded": "音频设备加载成功。",
        "log.audioDevicesFailed": "音频设备加载失败。",
        "log.audioDeviceListRefreshed": "音频设备列表已刷新。",
        "log.audioDeviceRefreshFailed": "音频设备刷新失败。",
        "log.audioPermissionGranted": "已获得音频权限，设备列表已刷新。",
        "log.audioPermissionFailed": "无法获取音频权限，请检查浏览器权限。",
        "log.microphoneStartFailed": "麦克风启动失败，请检查浏览器权限或设备后重试。",
        "audio.enumerateUnsupported": "当前浏览器或上下文不支持枚举媒体设备。",
        "audio.enumerateFailed": "枚举音频设备失败：",
        "audio.outputDefault": "正在使用默认音频输出设备。",
        "audio.outputSetAudioContext": "AudioContext 输出已设置到设备 {deviceId}",
        "audio.outputSetAudioElement": "AudioElement 输出已设置到设备 {deviceId}",
        "audio.outputContextFallback": "设置 AudioContext 输出设备失败，正在回退到 audio 元素",
        "audio.outputContextUnsupported": "AudioContext 不支持 setSinkId，正在回退到 audio 元素",
        "audio.outputElementFailed": "设置 audio 元素输出设备失败",
        "audio.outputElementUnsupported": "audio 元素不支持 setSinkId，无法设置输出设备",
        "audio.outputUnavailable": "当前浏览器没有可用的方法来设置音频输出设备",
        "ws.connected": "已连接。",
        "ws.disconnected": "已断开连接。",
        "ws.reconnecting": "正在重连...",
        "ws.error": "WebSocket 发生错误。",
        "ws.server": "服务器：{message}",
        "server.connectedAs": "已连接为 {username}。",
        "messageType.error": "错误",
        "messageType.status": "状态",
        "messageType.chat": "聊天",
        "messageType.waiting": "等待",
        "messageType.info": "信息",
        "common.enabled": "已启用",
        "common.disabled": "已禁用",
        "ptt.noBinding": "未设置绑定。可使用按住说话按钮，或添加一个绑定。",
        "ptt.talking": "正在说话...",
        "ptt.capturePrompt": "按下键盘、鼠标或手柄按钮...",
        "ptt.waitingInput": "等待输入... 按 Esc 取消。",
        "ptt.backgroundState": "后台按键说话{state}。",
        "ptt.bindingSaved": "按键说话绑定已保存：{binding}",
        "ptt.bindingCleared": "按键说话绑定已清除。",
        "ptt.boundTo": "已绑定到 {binding}",
        "ptt.boundToController": "已绑定到手柄 {button}",
        "ptt.controllerConnected": "手柄已连接：{id}",
        "ptt.controllerDisconnected": "手柄已断开：{id}",
        "mouse.left": "鼠标左键",
        "mouse.middle": "鼠标中键",
        "mouse.right": "鼠标右键",
        "mouse.back": "鼠标后退键",
        "mouse.forward": "鼠标前进键",
        "mouse.button": "鼠标按钮 {button}",
        "keyboard.Space": "空格",
        "keyboard.Escape": "Esc",
        "keyboard.ShiftLeft": "左 Shift",
        "keyboard.ShiftRight": "右 Shift",
        "keyboard.ControlLeft": "左 Ctrl",
        "keyboard.ControlRight": "右 Ctrl",
        "keyboard.AltLeft": "左 Alt",
        "keyboard.AltRight": "右 Alt",
        "keyboard.MetaLeft": "左 Meta",
        "keyboard.MetaRight": "右 Meta",
        "footer.githubAlt": "GitHub",
        "footer.fork": "THMC 分支",
        serverMessages: {
            "Invalid input. Expected a JSON object.": "输入无效，应为 JSON 对象。",
            "Access Denied: Invalid username or password.": "拒绝访问：用户名或密码无效。",
            "Access Denied: Can't Join server with mod installed or Connection is Null": "拒绝访问：已安装 Java 语音模组或语音连接为空，无法加入。",
            "Access Denied: Missing permission svg.vc.join.": "拒绝访问：缺少 svg.vc.join 权限。",
            "Access Denied. You may have been banned from vc.": "拒绝访问：你可能已被禁止使用语音聊天。",
            "Access Denied: You must be a Bedrock player to join!": "拒绝访问：必须是基岩版玩家才能加入。",
            "Access Denied: Failed to Join.": "拒绝访问：加入失败。",
            "Access Denied: You must be authenticated.": "拒绝访问：你必须先完成认证。",
            "Access Denied: Missing permission svg.vc.webchat.": "拒绝访问：缺少 svg.vc.webchat 权限。",
            "Authenticated. Waiting for Minecraft client to join.": "认证成功，正在等待 Minecraft 客户端加入。",
            "Authenticated. Minecraft client is offline; voice is waiting, web chat is available.": "认证成功。Minecraft 客户端离线，语音等待中，网页聊天可用。",
            "Authenticated. Waiting for Simple Voice Chat connection.": "认证成功，正在等待 Simple Voice Chat 连接。",
            "Minecraft client is offline; web chat is available.": "Minecraft 客户端离线，网页聊天可用。",
            "Minecraft client is offline; voice is waiting.": "Minecraft 客户端离线，语音等待中。",
            "Minecraft client is online; waiting for Simple Voice Chat connection.": "Minecraft 客户端在线，正在等待 Simple Voice Chat 连接。",
            "Web session is offline.": "网页会话离线。",
            "Web voice tab is connected to Simple Voice Chat.": "网页语音标签页已连接到 Simple Voice Chat。",
            "Minecraft client left the game. Waiting for it to rejoin.": "Minecraft 客户端已离开游戏，正在等待重新加入。",
            "Timeout: You didn’t join the server in time.": "超时：你没有及时进入服务器。",
            "Timeout: You didn't join the server in time.": "超时：你没有及时进入服务器。",
            "Too many failed login attempts. Reset your password in-game with /svg pswd [password].": "登录失败次数过多。请在游戏内使用 /svg pswd [password] 重置密码。",
            "Web chat is disabled on this server.": "此服务器已禁用网页聊天。",
            "Message contains no valid characters.": "消息不包含有效字符。",
            "You are Not in Game. Sent message": "你不在游戏内，但消息已发送。"
        }
    }
};

let currentLanguage = detectLanguage();

export function initI18n() {
    currentLanguage = detectLanguage();
    applyTranslations();
    return currentLanguage;
}

export function getLanguage() {
    return currentLanguage;
}

export function getLanguagePreference() {
    return readStoredLanguage() || "auto";
}

export function setLanguagePreference(language) {
    if (!language || language === "auto") {
        try {
            localStorage.removeItem(STORAGE_KEY);
        } catch {
            // Ignore storage failures.
        }
    } else {
        try {
            localStorage.setItem(STORAGE_KEY, normalizeLanguage(language));
        } catch {
            // Ignore storage failures.
        }
    }

    currentLanguage = detectLanguage();
    applyTranslations();
    document.dispatchEvent(new CustomEvent(LANGUAGE_CHANGE_EVENT, {
        detail: { language: currentLanguage }
    }));
}

export function onLanguageChange(listener) {
    document.addEventListener(LANGUAGE_CHANGE_EVENT, listener);
    return () => document.removeEventListener(LANGUAGE_CHANGE_EVENT, listener);
}

export function t(key, params = {}) {
    const value = lookup(dictionaries[currentLanguage], key)
        ?? lookup(dictionaries.en, key)
        ?? key;

    if (typeof value !== "string") {
        return key;
    }

    return value.replace(/\{(\w+)}/g, (_, name) =>
        Object.prototype.hasOwnProperty.call(params, name) ? String(params[name]) : `{${name}}`
    );
}

export function translateMessageType(type) {
    const normalizedType = type || "info";
    const key = `messageType.${normalizedType}`;
    const translated = t(key);
    return translated === key ? normalizedType : translated;
}

export function translateServerMessage(message) {
    if (typeof message !== "string") {
        return message;
    }

    const connectedMatch = message.match(/^Connected as (.+)\.$/);
    if (connectedMatch) {
        return t("server.connectedAs", { username: connectedMatch[1] });
    }

    return dictionaries[currentLanguage]?.serverMessages?.[message]
        ?? dictionaries.en.serverMessages?.[message]
        ?? message;
}

export function applyTranslations(root = document) {
    document.documentElement.lang = currentLanguage === "zh" ? "zh-CN" : "en";

    root.querySelectorAll("[data-i18n]").forEach((element) => {
        element.textContent = t(element.getAttribute("data-i18n"));
    });

    translateAttribute(root, "placeholder");
    translateAttribute(root, "title");
    translateAttribute(root, "aria-label");
    translateAttribute(root, "alt");
}

function translateAttribute(root, attribute) {
    const dataAttribute = `data-i18n-${attribute}`;
    root.querySelectorAll(`[${dataAttribute}]`).forEach((element) => {
        element.setAttribute(attribute, t(element.getAttribute(dataAttribute)));
    });
}

function lookup(dictionary, key) {
    if (!dictionary) {
        return undefined;
    }
    return dictionary[key];
}

function detectLanguage() {
    const stored = readStoredLanguage();
    if (stored) {
        return normalizeLanguage(stored);
    }

    const browserLanguages = navigator.languages?.length
        ? navigator.languages
        : [navigator.language || "en"];

    for (const language of browserLanguages) {
        const normalized = String(language || "").toLowerCase();
        if (normalized.startsWith("zh")) {
            return "zh";
        }
        if (normalized.startsWith("en")) {
            return "en";
        }
    }

    return "en";
}

function readStoredLanguage() {
    try {
        const stored = localStorage.getItem(STORAGE_KEY);
        return stored && stored !== "auto" ? stored : null;
    } catch {
        return null;
    }
}

function normalizeLanguage(language) {
    const normalized = String(language || "").toLowerCase();
    if (normalized.startsWith("zh")) {
        return "zh";
    }
    return "en";
}
