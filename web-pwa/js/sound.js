// Tiny zero-asset Web Audio API synthesizer for instant sound effects on slow connections
class SoundManager {
  constructor() {
    this.ctx = null;
    this.enabled = true;
  }

  setEnabled(value) {
    this.enabled = Boolean(value);
  }

  ensureContext() {
    if (!this.enabled) return null;
    if (!this.ctx && (window.AudioContext || window.webkitAudioContext)) {
      const AudioCtx = window.AudioContext || window.webkitAudioContext;
      this.ctx = new AudioCtx();
    }
    if (this.ctx && this.ctx.state === 'suspended') {
      this.ctx.resume().catch(() => {});
    }
    return this.ctx;
  }

  tone(freq, duration = 0.1, type = 'sine', gainVal = 0.08, delay = 0) {
    const ctx = this.ensureContext();
    if (!ctx) return;
    const now = ctx.currentTime + delay;
    const osc = ctx.createOscillator();
    const gain = ctx.createGain();
    osc.type = type;
    osc.frequency.setValueAtTime(freq, now);
    gain.gain.setValueAtTime(gainVal, now);
    gain.gain.exponentialRampToValueAtTime(0.0001, now + duration);
    osc.connect(gain);
    gain.connect(ctx.destination);
    osc.start(now);
    osc.stop(now + duration + 0.02);
  }

  click() {
    this.tone(540, 0.05, 'triangle', 0.045);
  }

  correct() {
    this.tone(587.33, 0.09, 'sine', 0.07, 0);
    this.tone(880, 0.14, 'sine', 0.08, 0.07);
  }

  wrong() {
    this.tone(240, 0.12, 'sawtooth', 0.05, 0);
    this.tone(185, 0.16, 'sawtooth', 0.045, 0.08);
  }

  win() {
    this.tone(523.25, 0.12, 'triangle', 0.075, 0);
    this.tone(659.25, 0.12, 'triangle', 0.075, 0.09);
    this.tone(783.99, 0.14, 'triangle', 0.075, 0.18);
    this.tone(1046.5, 0.28, 'sine', 0.085, 0.28);
  }

  flash() {
    this.tone(980, 0.08, 'sine', 0.07);
  }
}

export const sound = new SoundManager();
