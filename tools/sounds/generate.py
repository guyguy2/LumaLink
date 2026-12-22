#!/usr/bin/env python3
"""Generate synthesized 16-bit mono PCM WAV sound effects for Luma Link.

Pure Python stdlib only. Outputs 7 clean, warm luminous puzzle SFX at
44,100 Hz, 16-bit signed mono PCM, peak-normalized to -1.0 dBFS with
click-free envelopes into both Android res/raw and iOS Resources/Sounds.
"""

from __future__ import annotations

import argparse
import math
import struct
import wave
from pathlib import Path
from typing import Callable

SAMPLE_RATE = 44100
TARGET_PEAK_DBFS = -1.0
MAX_INT16 = 32767
TARGET_PEAK = int(round(MAX_INT16 * (10.0 ** (TARGET_PEAK_DBFS / 20.0))))

REPO_ROOT = Path(__file__).resolve().parents[2]
DEFAULT_OUTPUT_DIRS = (
    REPO_ROOT / "app" / "src" / "main" / "res" / "raw",
    REPO_ROOT / "iosApp" / "iosApp" / "Resources" / "Sounds",
)

TWO_PI = 2.0 * math.pi


def smooth_attack(t: float, attack_s: float) -> float:
    """Half-cosine smooth fade-in from 0 to 1 over attack_s seconds."""
    if attack_s <= 0.0 or t >= attack_s:
        return 1.0
    if t <= 0.0:
        return 0.0
    return 0.5 * (1.0 - math.cos(math.pi * (t / attack_s)))


def smooth_release(t: float, duration_s: float, release_s: float) -> float:
    """Half-cosine smooth fade-out to 0 over the final release_s seconds."""
    if release_s <= 0.0:
        return 1.0
    remaining = duration_s - t
    if remaining >= release_s:
        return 1.0
    if remaining <= 0.0:
        return 0.0
    return 0.5 * (1.0 - math.cos(math.pi * (remaining / release_s)))


def bell_voice(
    t: float,
    freq: float,
    decay_rate: float,
    harmonics: tuple[tuple[float, float, float], ...],
    attack_s: float = 0.003,
) -> float:
    """Synthesize a warm glassy bell/marimba partial stack at local time t."""
    if t < 0.0:
        return 0.0
    env_in = smooth_attack(t, attack_s)
    total = 0.0
    for ratio, amp, h_decay_mult in harmonics:
        env = math.exp(-decay_rate * h_decay_mult * t)
        total += amp * env * math.sin(TWO_PI * freq * ratio * t)
    return env_in * total


def soft_triangle(phase: float) -> float:
    """Band-limited-feeling soft triangle wave blended with fundamental."""
    return 0.72 * math.sin(phase) + 0.20 * math.sin(2.0 * phase) * 0.5 + 0.08 * math.sin(3.0 * phase)


def normalize_and_finalize(
    samples: list[float],
    fade_in_ms: float = 1.5,
    fade_out_ms: float = 4.0,
) -> tuple[list[int], float, float]:
    """Remove DC offset, apply endpoint cosine fades, normalize to -1.0 dBFS."""
    n = len(samples)
    if n == 0:
        return [], -120.0, -120.0

    mean = sum(samples) / n
    centered = [s - mean for s in samples]

    fade_in = min(n, int(SAMPLE_RATE * fade_in_ms / 1000.0))
    fade_out = min(n, int(SAMPLE_RATE * fade_out_ms / 1000.0))

    for i in range(fade_in):
        centered[i] *= 0.5 * (1.0 - math.cos(math.pi * i / max(fade_in, 1)))
    for i in range(fade_out):
        idx = n - 1 - i
        centered[idx] *= 0.5 * (1.0 - math.cos(math.pi * i / max(fade_out, 1)))

    # Guarantee exact zero endpoints for seamless triggering.
    centered[0] = 0.0
    centered[-1] = 0.0

    peak = max(abs(s) for s in centered)
    if peak < 1e-9:
        return [0] * n, -120.0, -120.0

    scale = TARGET_PEAK / peak
    pcm = [max(-MAX_INT16, min(MAX_INT16, int(round(s * scale)))) for s in centered]

    actual_peak = max(abs(v) for v in pcm) / MAX_INT16
    rms = math.sqrt(sum((v / MAX_INT16) ** 2 for v in pcm) / n)
    peak_db = 20.0 * math.log10(max(actual_peak, 1e-9))
    rms_db = 20.0 * math.log10(max(rms, 1e-9))
    return pcm, peak_db, rms_db


def write_wav(path: Path, pcm: list[int]) -> None:
    """Write 16-bit signed mono PCM WAV at 44,100 Hz."""
    path.parent.mkdir(parents=True, exist_ok=True)
    raw = struct.pack(f"<{len(pcm)}h", *pcm)
    with wave.open(str(path), "wb") as wf:
        wf.setnchannels(1)
        wf.setsampwidth(2)
        wf.setframerate(SAMPLE_RATE)
        wf.writeframes(raw)


def synth_sfx_step() -> list[float]:
    """~55 ms soft glassy marimba tick at C5 (clean under pitch climb)."""
    duration = 0.055
    n = int(SAMPLE_RATE * duration)
    f0 = 523.25  # C5
    harmonics = (
        (1.0, 1.00, 1.0),
        (2.0, 0.28, 1.9),
        (3.0, 0.11, 2.8),
        (3.92, 0.06, 5.5),  # brief woody/glassy marimba attack color
    )
    out = []
    for i in range(n):
        t = i / SAMPLE_RATE
        val = bell_voice(t, f0, decay_rate=52.0, harmonics=harmonics, attack_s=0.0022)
        val *= smooth_release(t, duration, 0.010)
        out.append(val)
    return out


def synth_sfx_connect() -> list[float]:
    """~220 ms luminous two-note harmonic bloom: E5 -> B5."""
    duration = 0.220
    n = int(SAMPLE_RATE * duration)
    notes = (
        (0.000, 659.25, 13.5, 0.85),   # E5
        (0.066, 987.77, 11.0, 1.00),   # B5
        (0.066, 989.20, 12.5, 0.28),   # delicate shimmer detune
    )
    out = []
    for i in range(n):
        t = i / SAMPLE_RATE
        val = 0.0
        for onset, freq, decay, gain in notes:
            lt = t - onset
            if lt >= 0.0:
                env = smooth_attack(lt, 0.004) * math.exp(-decay * lt)
                phase = TWO_PI * freq * lt
                tone = (
                    0.82 * math.sin(phase)
                    + 0.14 * math.sin(2.0 * phase) * math.exp(-10.0 * lt)
                    + 0.06 * math.sin(3.0 * phase) * math.exp(-18.0 * lt)
                )
                val += gain * env * tone
        # Subtle warm fifth undertone to glue the bloom.
        if t >= 0.0:
            sub_env = smooth_attack(t, 0.010) * math.exp(-9.5 * t)
            val += 0.16 * sub_env * math.sin(TWO_PI * 329.63 * t)
        val *= smooth_release(t, duration, 0.030)
        out.append(val)
    return out


def synth_sfx_cut() -> list[float]:
    """~95 ms soft dampened downward chirp/pluck when severing another pipe."""
    duration = 0.095
    n = int(SAMPLE_RATE * duration)
    f_start = 465.0
    f_end = 185.0
    k = math.log(f_start / f_end) / duration
    phase = 0.0
    out = []
    for i in range(n):
        t = i / SAMPLE_RATE
        freq = f_start * math.exp(-k * t)
        phase += TWO_PI * freq / SAMPLE_RATE
        env = smooth_attack(t, 0.0025) * math.exp(-26.0 * t)
        tone = (
            0.84 * math.sin(phase)
            + 0.22 * math.sin(2.0 * phase) * math.exp(-32.0 * t)
            + 0.08 * math.sin(3.0 * phase) * math.exp(-55.0 * t)
        )
        # Gentle dampened snap right at attack.
        snap = 0.18 * smooth_attack(t, 0.001) * math.exp(-180.0 * t) * math.sin(TWO_PI * 920.0 * t)
        val = (env * tone + snap) * smooth_release(t, duration, 0.014)
        out.append(val)
    return out


def synth_sfx_undo() -> list[float]:
    """~110 ms gentle descending woody/glass two-step blip: G4 -> D4."""
    duration = 0.110
    n = int(SAMPLE_RATE * duration)
    harmonics = (
        (1.0, 1.00, 1.0),
        (2.0, 0.20, 2.2),
        (3.0, 0.07, 3.6),
    )
    out = []
    for i in range(n):
        t = i / SAMPLE_RATE
        v1 = bell_voice(t, 392.00, decay_rate=36.0, harmonics=harmonics, attack_s=0.0028)
        v2 = bell_voice(t - 0.044, 293.66, decay_rate=28.0, harmonics=harmonics, attack_s=0.0028)
        val = (0.78 * v1 + 0.95 * v2) * smooth_release(t, duration, 0.016)
        out.append(val)
    return out


def synth_sfx_hint() -> list[float]:
    """~280 ms sparkling ascending triad bell chime: G5 - B5 - D6."""
    duration = 0.280
    n = int(SAMPLE_RATE * duration)
    notes = (
        (0.000, 783.99, 11.5, 0.85),   # G5
        (0.056, 987.77, 10.5, 0.92),   # B5
        (0.112, 1174.66, 9.0, 1.00),   # D6
        (0.112, 1176.80, 10.5, 0.26),  # crystalline shimmer pair
    )
    harmonics = (
        (1.0, 1.00, 1.0),
        (2.0, 0.22, 1.7),
        (3.0, 0.09, 2.6),
    )
    out = []
    for i in range(n):
        t = i / SAMPLE_RATE
        val = 0.0
        for onset, freq, decay, gain in notes:
            val += gain * bell_voice(t - onset, freq, decay_rate=decay, harmonics=harmonics, attack_s=0.003)
        # Subtle high sparkle overtone following the top chime.
        lt = t - 0.120
        if lt >= 0.0:
            sp_env = smooth_attack(lt, 0.006) * math.exp(-14.0 * lt)
            val += 0.14 * sp_env * math.sin(TWO_PI * 2349.32 * lt)  # D7 soft glint
        val *= smooth_release(t, duration, 0.036)
        out.append(val)
    return out


def synth_sfx_level_complete() -> list[float]:
    """~520 ms warm ascending major-9th arpeggio fanfare: C5-E5-G5-B5-D6."""
    duration = 0.520
    n = int(SAMPLE_RATE * duration)
    notes = (
        (0.000, 523.25, 6.2, 0.82),   # C5
        (0.066, 659.25, 5.8, 0.84),   # E5
        (0.132, 783.99, 5.4, 0.88),   # G5
        (0.198, 987.77, 5.0, 0.90),   # B5
        (0.264, 1174.66, 4.6, 1.00),  # D6
        (0.264, 1176.20, 5.2, 0.25),  # gentle shimmer chorus
    )
    harmonics = (
        (1.0, 1.00, 1.0),
        (2.0, 0.18, 1.6),
        (3.0, 0.06, 2.4),
    )
    out = []
    for i in range(n):
        t = i / SAMPLE_RATE
        val = 0.0
        for onset, freq, decay, gain in notes:
            val += gain * bell_voice(t - onset, freq, decay_rate=decay, harmonics=harmonics, attack_s=0.004)
        # Warm C4 + G4 halo pad underneath for fullness.
        pad_env = smooth_attack(t, 0.035) * math.exp(-3.4 * t)
        pad = 0.20 * math.sin(TWO_PI * 261.63 * t) + 0.14 * math.sin(TWO_PI * 392.00 * t)
        val += pad_env * pad
        val *= smooth_release(t, duration, 0.060)
        out.append(val)
    return out


def synth_sfx_perfect_star() -> list[float]:
    """~680 ms radiant crystalline celebration chord with shimmering overtones."""
    duration = 0.680
    n = int(SAMPLE_RATE * duration)
    chord = (
        (0.000, 523.25, 3.8, 0.72),   # C5
        (0.022, 659.25, 3.7, 0.68),   # E5
        (0.044, 783.99, 3.6, 0.70),   # G5
        (0.066, 987.77, 3.5, 0.66),   # B5
        (0.092, 1174.66, 3.3, 0.76),  # D6
        (0.120, 1567.98, 3.4, 0.56),  # G6
        (0.148, 2093.00, 3.9, 0.34),  # C7 crystalline top
    )
    harmonics = (
        (1.0, 1.00, 1.0),
        (2.0, 0.20, 1.5),
        (3.0, 0.07, 2.2),
    )
    out = []
    for i in range(n):
        t = i / SAMPLE_RATE
        val = 0.0
        for idx, (onset, freq, decay, gain) in enumerate(chord):
            lt = t - onset
            if lt >= 0.0:
                val += gain * bell_voice(lt, freq, decay_rate=decay, harmonics=harmonics, attack_s=0.005)
                # Subtle detuned shimmer companion on upper voices.
                if idx >= 2:
                    detune = 1.0 + 0.0014 * (1 if idx % 2 == 0 else -1)
                    sh_env = smooth_attack(lt, 0.012) * math.exp(-(decay + 0.8) * lt)
                    val += gain * 0.22 * sh_env * math.sin(TWO_PI * freq * detune * lt)
        # Warm octave foundation.
        bass_env = smooth_attack(t, 0.030) * math.exp(-2.8 * t)
        val += 0.24 * bass_env * soft_triangle(TWO_PI * 261.63 * t)
        # Delicate twinkling sparkle modulation.
        sparkle = 1.0 + 0.08 * math.sin(TWO_PI * 7.8 * t) * math.exp(-2.0 * t)
        val *= sparkle * smooth_release(t, duration, 0.095)
        out.append(val)
    return out


SOUND_SPECS: tuple[tuple[str, Callable[[], list[float]]], ...] = (
    ("sfx_step.wav", synth_sfx_step),
    ("sfx_connect.wav", synth_sfx_connect),
    ("sfx_cut.wav", synth_sfx_cut),
    ("sfx_undo.wav", synth_sfx_undo),
    ("sfx_hint.wav", synth_sfx_hint),
    ("sfx_level_complete.wav", synth_sfx_level_complete),
    ("sfx_perfect_star.wav", synth_sfx_perfect_star),
)


def parse_args() -> argparse.Namespace:
    parser = argparse.ArgumentParser(description="Synthesize Luma Link WAV sound effects.")
    parser.add_argument(
        "--output-dir",
        action="append",
        type=Path,
        help="Output directory (repeatable). Defaults to Android res/raw and iOS Resources/Sounds.",
    )
    return parser.parse_args()


def main() -> int:
    args = parse_args()
    output_dirs = tuple(args.output_dir) if args.output_dir else DEFAULT_OUTPUT_DIRS

    for filename, synth_fn in SOUND_SPECS:
        raw_samples = synth_fn()
        pcm, peak_db, rms_db = normalize_and_finalize(raw_samples)
        duration_ms = len(pcm) * 1000.0 / SAMPLE_RATE
        for out_dir in output_dirs:
            write_wav(out_dir / filename, pcm)
        print(
            f"{filename:24s}  {duration_ms:6.1f} ms  {len(pcm):5d} samples  "
            f"peak={peak_db:5.2f} dBFS  rms={rms_db:6.2f} dBFS"
        )

    print(f"Wrote {len(SOUND_SPECS)} WAV files to {len(output_dirs)} directories:")
    for out_dir in output_dirs:
        print(f"  - {out_dir}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
