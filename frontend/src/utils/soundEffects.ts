let audioCtx: AudioContext | null = null;

function getAudioContext(): AudioContext | null {
  if (typeof window === 'undefined') return null;
  if (!audioCtx) {
    const Ctx = window.AudioContext || (window as unknown as { webkitAudioContext: typeof AudioContext }).webkitAudioContext;
    if (!Ctx) return null;
    audioCtx = new Ctx();
  }
  if (audioCtx.state === 'suspended') {
    void audioCtx.resume();
  }
  return audioCtx;
}

/**
 * Plays a warm wooden-token tap sound for normal goat or lion moves.
 */
export function playNormalMoveSound(isLion: boolean): void {
  const ctx = getAudioContext();
  if (!ctx) return;

  const now = ctx.currentTime;
  const osc = ctx.createOscillator();
  const gain = ctx.createGain();

  osc.type = 'triangle';
  const startFreq = isLion ? 185 : 260;
  const endFreq = isLion ? 68 : 95;
  osc.frequency.setValueAtTime(startFreq, now);
  osc.frequency.exponentialRampToValueAtTime(endFreq, now + 0.075);

  gain.gain.setValueAtTime(0.28, now);
  gain.gain.exponentialRampToValueAtTime(0.001, now + 0.085);

  osc.connect(gain);
  gain.connect(ctx.destination);

  osc.start(now);
  osc.stop(now + 0.09);
}

/**
 * Plays a deep, guttural lion growl/roar when a lion captures a goat.
 */
export function playLionCaptureSound(): void {
  const ctx = getAudioContext();
  if (!ctx) return;

  const now = ctx.currentTime;
  const duration = 0.58;

  // 1. Breathy throat noise texture (filtered noise)
  const bufferSize = Math.floor(ctx.sampleRate * duration);
  const noiseBuffer = ctx.createBuffer(1, bufferSize, ctx.sampleRate);
  const data = noiseBuffer.getChannelData(0);
  let lastOut = 0;
  for (let i = 0; i < bufferSize; i++) {
    const white = Math.random() * 2 - 1;
    // Brown-ish noise for warm chest resonance
    lastOut = (lastOut + 0.06 * white) / 1.06;
    data[i] = lastOut * 3.2;
  }

  const noise = ctx.createBufferSource();
  noise.buffer = noiseBuffer;

  const noiseFilter = ctx.createBiquadFilter();
  noiseFilter.type = 'bandpass';
  noiseFilter.frequency.setValueAtTime(360, now);
  noiseFilter.frequency.exponentialRampToValueAtTime(140, now + duration);
  noiseFilter.Q.value = 1.8;

  const noiseGain = ctx.createGain();
  noiseGain.gain.setValueAtTime(0.001, now);
  noiseGain.gain.linearRampToValueAtTime(0.45, now + 0.06);
  noiseGain.gain.setValueAtTime(0.38, now + 0.25);
  noiseGain.gain.exponentialRampToValueAtTime(0.001, now + duration);

  noise.connect(noiseFilter);
  noiseFilter.connect(noiseGain);
  noiseGain.connect(ctx.destination);
  noise.start(now);
  noise.stop(now + duration);

  // 2. Dual detuned vocal-cord oscillators with guttural LFO rumble
  const vocalFilter = ctx.createBiquadFilter();
  vocalFilter.type = 'lowpass';
  vocalFilter.frequency.setValueAtTime(420, now);
  vocalFilter.frequency.exponentialRampToValueAtTime(135, now + duration);
  vocalFilter.Q.value = 2.5;

  const masterGain = ctx.createGain();
  masterGain.gain.setValueAtTime(0.001, now);
  masterGain.gain.linearRampToValueAtTime(0.36, now + 0.05);
  masterGain.gain.setValueAtTime(0.3, now + 0.26);
  masterGain.gain.exponentialRampToValueAtTime(0.001, now + duration);

  const lfo = ctx.createOscillator();
  const lfoGain = ctx.createGain();
  lfo.frequency.setValueAtTime(26, now);
  lfoGain.gain.setValueAtTime(14, now);
  lfo.connect(lfoGain);

  const osc1 = ctx.createOscillator();
  osc1.type = 'sawtooth';
  osc1.frequency.setValueAtTime(98, now);
  osc1.frequency.exponentialRampToValueAtTime(56, now + duration);
  lfoGain.connect(osc1.frequency);

  const osc2 = ctx.createOscillator();
  osc2.type = 'triangle';
  osc2.frequency.setValueAtTime(146, now);
  osc2.frequency.exponentialRampToValueAtTime(82, now + duration);

  osc1.connect(vocalFilter);
  osc2.connect(vocalFilter);
  vocalFilter.connect(masterGain);
  masterGain.connect(ctx.destination);

  lfo.start(now);
  osc1.start(now);
  osc2.start(now);
  lfo.stop(now + duration);
  osc1.stop(now + duration);
  osc2.stop(now + duration);
}

/**
 * Plays a short celebratory chime when a player wins.
 */
export function playVictorySound(): void {
  const ctx = getAudioContext();
  if (!ctx) return;

  const now = ctx.currentTime;
  const notes = [523.25, 659.25, 783.99]; // C5, E5, G5

  notes.forEach((freq, idx) => {
    const start = now + idx * 0.11;
    const osc = ctx.createOscillator();
    const gain = ctx.createGain();

    osc.type = 'sine';
    osc.frequency.setValueAtTime(freq, start);

    gain.gain.setValueAtTime(0.001, start);
    gain.gain.linearRampToValueAtTime(0.2, start + 0.02);
    gain.gain.exponentialRampToValueAtTime(0.001, start + 0.32);

    osc.connect(gain);
    gain.connect(ctx.destination);

    osc.start(start);
    osc.stop(start + 0.34);
  });
}
