import {connect, disconnect, isConnected, sendChat} from "./websocket.js";
import {
    getAudioDevices,
    setMicIndicator,
    setOutputDevice,
    setPttActiveProvider,
    setTransmitModeProvider,
    startMic,
    stopMic,
    toggleMute
} from "./audio/audio.js";
import {log, setLogger} from "./utils/logger.js";
import {createPttController} from "./ptt.js";
import {
    applyTranslations,
    getLanguagePreference,
    onLanguageChange,
    setLanguagePreference,
    t
} from "./i18n.js";

export function initUI() {
    const form = document.getElementById("joinForm");
    const logEl = document.getElementById("log");
    const statusEl = document.getElementById("status");
    const inputEl = document.getElementById("msgInput");
    const speakerSelect = document.getElementById("speaker");
    const micSelect = document.getElementById("mic");
    const refreshDevicesBtn = document.getElementById("refreshDevicesBtn");
    const joinButton = document.getElementById("joinbtn");
    const muteBtn = document.getElementById("muteBtn");
    const micIndicator = document.getElementById("micIndicator");
    const sendBtn = document.getElementById("messageButton");
    const micCard = document.getElementById("micCard");
    const transmitModeSelect = document.getElementById("transmitModeSelect");
    const pttCard = document.getElementById("pttCard");
    const pttBindingControls = document.getElementById("pttBindingControls");
    const bindPttBtn = document.getElementById("bindPttBtn");
    const clearPttBtn = document.getElementById("clearPttBtn");
    const pttBindingLabel = document.getElementById("pttBindingLabel");
    const pttControls = document.getElementById("pttControls");
    const pushToTalkBtn = document.getElementById("pushToTalkBtn");
    const fullscreenPttBtn = document.getElementById("fullscreenPttBtn");
    const pttFullscreenOverlay = document.getElementById("pttFullscreenOverlay");
    const pushToTalkFullscreenBtn = document.getElementById("pushToTalkFullscreenBtn");
    const exitFullscreenPttBtn = document.getElementById("exitFullscreenPttBtn");
    const allowBackgroundPttCheckbox = document.getElementById("allowBackgroundPtt");
    const languageSelect = document.getElementById("languageSelect");

    const devToggle = document.getElementById("devToggle");
    const devContent = document.getElementById("devContent");

    let connectedUsername = null;
    let connecting = false;
    let muted = false;
    let connectionState = "idle";
    let micRunning = false;

    setLogger((msg) => {
        const time = new Date().toLocaleTimeString();
        logEl.textContent += `\n[${time}] ${msg}`;
        logEl.scrollTop = logEl.scrollHeight;
    });

    devContent.classList.add("dev-hidden");
    languageSelect.value = getLanguagePreference();

    devToggle.addEventListener("click", () => {
        const isHidden = devContent.classList.toggle("dev-hidden");
        updateDevToggleLabel(!isHidden);
    });

    languageSelect.addEventListener("change", () => {
        setLanguagePreference(languageSelect.value);
    });

    setMicIndicator(micIndicator);

    async function populateAudioDevices() {
        const savedMic = localStorage.getItem("preferredMic");
        const savedSpeaker = localStorage.getItem("preferredSpeaker");
        const {microphones, speakers} = await getAudioDevices();

        micSelect.innerHTML = "";
        speakerSelect.innerHTML = "";

        micSelect.appendChild(createDefaultOption(t("device.defaultMicrophone")));
        speakerSelect.appendChild(createDefaultOption(t("device.defaultSpeaker")));

        let micIndex = 1;
        for (const mic of microphones) {
            const option = document.createElement("option");
            option.value = mic.deviceId;
            option.textContent =
                mic.label || t("device.microphoneNumber", {number: micIndex});
            micSelect.appendChild(option);
            micIndex++;
        }

        let speakerIndex = 1;
        for (const speaker of speakers) {
            const option = document.createElement("option");
            option.value = speaker.deviceId;
            option.textContent =
                speaker.label || t("device.speakerNumber", {number: speakerIndex});
            speakerSelect.appendChild(option);
            speakerIndex++;
        }

        if (savedMic && microphones.some((device) => device.deviceId === savedMic)) {
            micSelect.value = savedMic;
        } else {
            micSelect.value = "";
            localStorage.removeItem("preferredMic");
        }

        if (savedSpeaker && speakers.some((device) => device.deviceId === savedSpeaker)) {
            speakerSelect.value = savedSpeaker;
            await setOutputDevice(savedSpeaker);
        } else {
            speakerSelect.value = "";
            localStorage.removeItem("preferredSpeaker");
            await setOutputDevice("");
        }
    }

    function createDefaultOption(label) {
        const option = document.createElement("option");
        option.value = "";
        option.textContent = label;
        return option;
    }

    function updateDefaultDeviceLabels() {
        const defaultMicOption = micSelect.querySelector('option[value=""]');
        const defaultSpeakerOption = speakerSelect.querySelector('option[value=""]');

        if (defaultMicOption) {
            defaultMicOption.textContent = t("device.defaultMicrophone");
        }
        if (defaultSpeakerOption) {
            defaultSpeakerOption.textContent = t("device.defaultSpeaker");
        }
    }

    function updateDevToggleLabel(expanded) {
        devToggle.textContent = t(expanded ? "controls.devToolsOpen" : "controls.devToolsClosed");
    }

    function updateMuteButton() {
        muteBtn.textContent = muted ? t("controls.unmute") : t("controls.mute");
        muteBtn.classList.toggle("muted", muted);
        muteBtn.classList.toggle("unmuted", !muted);
    }

    function updateConnectionUi(connected, username = null) {
        connecting = false;
        connectedUsername = connected ? username : null;
        connectionState = connected ? "connected" : "disconnected";

        if (connected) {
            statusEl.textContent = t("status.connectedAs", {username});
            statusEl.style.backgroundColor = "#005f00";
            joinButton.textContent = t("form.leave");
            micSelect.disabled = true;
            speakerSelect.disabled = true;
            return;
        }

        statusEl.textContent = t("status.disconnected");
        statusEl.style.backgroundColor = "#5f0000";
        joinButton.textContent = t("form.join");
        micSelect.disabled = false;
        speakerSelect.disabled = false;
    }

    function updateConnectingUi() {
        connecting = true;
        connectedUsername = null;
        connectionState = "connecting";
        statusEl.textContent = t("status.connecting");
        statusEl.style.backgroundColor = "#333";
        joinButton.textContent = t("form.leave");
        micSelect.disabled = true;
        speakerSelect.disabled = true;
    }

    function updateWaitingForGameUi(message = null) {
        connecting = false;
        connectedUsername = null;
        connectionState = "waiting";
        statusEl.textContent = message || t("status.waitingForGame");
        statusEl.style.backgroundColor = "#3f3f00";
        joinButton.textContent = t("form.leave");
        micSelect.disabled = false;
        speakerSelect.disabled = false;
    }

    async function ensureMicStarted() {
        if (micRunning) {
            return;
        }

        await startMic(micSelect.value);
        micRunning = true;
        await populateAudioDevices();
    }

    function stopMicIfRunning() {
        stopMic();
        micRunning = false;
    }

    async function requestAudioPermissionAndRefreshDevices() {
        let permissionStream = null;
        try {
            if (!micRunning) {
                permissionStream = await navigator.mediaDevices.getUserMedia({
                    audio: true
                });
            }

            await populateAudioDevices();
            log(t("log.audioPermissionGranted"));
        } catch (error) {
            console.error(error);
            log(t("log.audioPermissionFailed"));
            await populateAudioDevices();
        } finally {
            permissionStream?.getTracks().forEach((track) => track.stop());
        }
    }

    requestAudioPermissionAndRefreshDevices();

    navigator.mediaDevices?.addEventListener?.("devicechange", () => {
        populateAudioDevices()
            .then(() => {
                log(t("log.audioDeviceListRefreshed"));
            })
            .catch((error) => {
                console.error(error);
                log(t("log.audioDeviceRefreshFailed"));
            });
    });

    refreshDevicesBtn.addEventListener("click", () => {
        requestAudioPermissionAndRefreshDevices();
    });

    const pttController = createPttController({
        elements: {
            micCard,
            transmitModeSelect,
            pttCard,
            pttBindingControls,
            bindPttBtn,
            clearPttBtn,
            pttBindingLabel,
            pttControls,
            pushToTalkBtn,
            fullscreenPttBtn,
            pttFullscreenOverlay,
            pushToTalkFullscreenBtn,
            exitFullscreenPttBtn,
            allowBackgroundPttCheckbox
        },
        log
    });
    pttController.init();

    setTransmitModeProvider(() =>
        pttController.isPttMode() ? "ptt" : "voice"
    );

    setPttActiveProvider(() =>
        pttController.isPttActive()
    );

    form.addEventListener("submit", async (event) => {
        event.preventDefault();

        if (isConnected() || connecting) {
            disconnect();
            stopMicIfRunning();
            pttController.reset();
            updateConnectionUi(false);
            return;
        }

        updateConnectingUi();

        try {
            await ensureMicStarted();
        } catch (error) {
            console.error(error);
            log(t("log.microphoneStartFailed"));
            disconnect();
            stopMicIfRunning();
            updateConnectionUi(false);
            return;
        }

        connect(form.username.value, form.password.value, async (connected, username, state, message) => {
            if (connected) {
                updateConnectionUi(true, username);

                try {
                    await ensureMicStarted();
                } catch (error) {
                    console.error(error);
                    log(t("log.microphoneStartFailed"));
                    disconnect();
                    stopMicIfRunning();
                    updateConnectionUi(false);
                }
            } else if (state === "waiting") {
                pttController.reset();
                updateWaitingForGameUi(message);
            } else {
                stopMicIfRunning();
                pttController.reset();
                updateConnectionUi(false);
            }
        });
    });

    sendBtn.addEventListener("click", () => {
        const msg = inputEl.value.trim();
        if (!msg) return;

        sendChat(msg);
        log(t("chat.you", {message: msg}));
        inputEl.value = "";
    });

    muteBtn.addEventListener("click", () => {
        muted = toggleMute();
        pttController.setMuted(muted);
        updateMuteButton();
    });

    speakerSelect.addEventListener("change", async () => {
        localStorage.setItem("preferredSpeaker", speakerSelect.value);
        await setOutputDevice(speakerSelect.value);
    });

    micSelect.addEventListener("change", async () => {
        localStorage.setItem("preferredMic", micSelect.value);
        if (micRunning) {
            stopMicIfRunning();
            await ensureMicStarted();
        }
    });

    onLanguageChange(() => {
        applyTranslations();
        languageSelect.value = getLanguagePreference();
        updateDefaultDeviceLabels();
        updateDevToggleLabel(!devContent.classList.contains("dev-hidden"));
        updateMuteButton();
        pttController.refreshLabels();

        switch (connectionState) {
            case "connected":
                statusEl.textContent = t("status.connectedAs", {username: connectedUsername});
                break;
            case "connecting":
                statusEl.textContent = t("status.connecting");
                break;
            case "waiting":
                statusEl.textContent = t("status.waitingForGame");
                break;
            case "disconnected":
                statusEl.textContent = t("status.disconnected");
                break;
            case "idle":
            default:
                statusEl.textContent = t("status.waiting");
        }

        joinButton.textContent = connectedUsername || connecting || connectionState === "waiting"
            ? t("form.leave")
            : t("form.join");
    });

    updateDevToggleLabel(false);
    updateMuteButton();
}
