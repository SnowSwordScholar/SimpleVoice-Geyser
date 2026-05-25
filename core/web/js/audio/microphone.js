class Microphone extends AudioWorkletProcessor {
    constructor() {
        super();

        // Hangover counter (measured in render quanta)
        this._hangover = 0;
        this.startThreshold = 0.00008;
        this.stopThreshold = 0.00004;
        this.vadEnabled = true;

        this.port.onmessage = (event) => {
            if (event.data?.type !== "vad-settings") {
                return;
            }

            this.vadEnabled = event.data.enabled !== false;
            const threshold = Number(event.data.threshold);
            if (Number.isFinite(threshold) && threshold >= 0) {
                this.startThreshold = threshold;
                this.stopThreshold = threshold * 0.5;
            }
        };
    }

    process(inputs) {
        const input = inputs[0]?.[0];
        if (!input) return true;

        // ---- 1) Compute energy (RMS²) ----
        let sum = 0;
        for (let i = 0; i < input.length; i++) {
            const s = input[i];
            sum += s * s;
        }

        const energy = sum / input.length;

        // ---- 2) VAD thresholds (hysteresis) ----
        const HANGOVER_FRAMES = 18;       // ~31.5 ms @ 128 frames

        // ---- 3) Hangover-based VAD ----
        if (!this.vadEnabled) {
            this._hangover = HANGOVER_FRAMES;
        } else if (energy > this.startThreshold) {
            // Strong speech → refresh hangover
            this._hangover = HANGOVER_FRAMES;
        } else if (energy < this.stopThreshold && this._hangover > 0) {
            // Quiet AND hangover active → decay
            this._hangover--;
        }

        const isSpeech = this._hangover > 0;

        // ---- 4) Send data to main thread ----
        this.port.postMessage({
            samples: new Float32Array(input), // COPY
            speech: isSpeech
        });

        return true;
    }
}

registerProcessor('mic-capture', Microphone);
