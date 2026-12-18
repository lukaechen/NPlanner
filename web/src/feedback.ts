// Haptics: navigator.vibrate does not exist on iOS Safari, so this only helps on Android browsers.
let audio: AudioContext | null = null;
export function tickFeedback(sound: boolean, kind: "done" | "undo" | "day") {
  navigator.vibrate?.(kind === "day" ? [20, 40, 30] : 12);
  if (!sound) return;
  try {
    // Created inside a tap handler: that is what unlocks audio on iOS.
    audio ??= new AudioContext();
    const o = audio.createOscillator(), g = audio.createGain();
    o.frequency.value = kind === "undo" ? 330 : kind === "day" ? 880 : 520;
    g.gain.setValueAtTime(0.08, audio.currentTime);
    g.gain.exponentialRampToValueAtTime(0.0001, audio.currentTime + (kind === "day" ? 0.35 : 0.09));
    o.connect(g).connect(audio.destination);
    o.start(); o.stop(audio.currentTime + (kind === "day" ? 0.36 : 0.1));
  } catch { /* no audio available */ }
}
