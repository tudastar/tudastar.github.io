"""Az app hangeffektjeinek előállítása (szintézis, külső hangfájl nélkül).

Futtatás a projekt gyökeréből:
    python tools/build_sounds.py

Kimenet: app/src/main/res/raw/sfx_*.wav (44,1 kHz, 16 bit, mono)
  sfx_click   – puha "pop" koppintásra
  sfx_success – kétlépéses, harangszerű dallam (jó válasz)
  sfx_error   – lágy, ereszkedő "bú-bú" (rossz válasz), nem bántó
  sfx_fanfare – csillogó, felfelé futó dúr hármashangzat (győzelem, jutalom)
A hangok enyhe térhatást (visszhangot) kapnak, és -3 dB-re vannak normalizálva.
"""

import math
import random
import struct
import wave
from pathlib import Path

RATE = 44100
OUT = Path(__file__).resolve().parent.parent / "app" / "src" / "main" / "res" / "raw"


def silence(seconds):
    return [0.0] * int(RATE * seconds)


def mix(base, other, offset_s=0.0, gain=1.0):
    start = int(offset_s * RATE)
    need = start + len(other)
    if len(base) < need:
        base.extend([0.0] * (need - len(base)))
    for i, v in enumerate(other):
        base[start + i] += v * gain
    return base


def bell(freq, duration, decay=6.0, attack=0.004, harmonics=((1, 1.0), (2, 0.35), (3, 0.12), (4.2, 0.06))):
    """Harang/marimba jellegű hang: néhány felharmonikus, gyors felfutás, exponenciális lecsengés."""
    n = int(duration * RATE)
    out = []
    for i in range(n):
        t = i / RATE
        env = min(1.0, t / attack) * math.exp(-decay * t)
        s = sum(a * math.sin(2 * math.pi * freq * h * t) * math.exp(-decay * (h - 1) * 0.6 * t) for h, a in harmonics)
        out.append(s * env)
    return out


def soft_tone(freq, duration, decay=5.0, attack=0.01):
    """Lágy, kerek hang (szinusz + kevés második felharmonikus), a hibajelzéshez."""
    n = int(duration * RATE)
    return [
        (math.sin(2 * math.pi * freq * (i / RATE)) + 0.15 * math.sin(4 * math.pi * freq * (i / RATE)))
        * min(1.0, (i / RATE) / attack) * math.exp(-decay * (i / RATE))
        for i in range(n)
    ]


def pop(duration=0.05):
    """Puha koppintás: gyorsan ereszkedő hangmagasság, nagyon rövid lecsengés."""
    n = int(duration * RATE)
    out, phase = [], 0.0
    for i in range(n):
        t = i / RATE
        freq = 900 * math.exp(-t * 18) + 380
        phase += 2 * math.pi * freq / RATE
        out.append(math.sin(phase) * math.exp(-t * 70) * min(1.0, t / 0.002))
    return out


def reverb(signal, delays=(0.031, 0.047, 0.071, 0.113), feedback=0.28, wet=0.22):
    """Egyszerű, több késleltetéses visszhang a térérzetért."""
    out = signal + [0.0] * int(0.6 * RATE)
    for d in delays:
        k = int(d * RATE)
        buf = [0.0] * len(out)
        for i in range(len(out)):
            x = out[i] if i < len(signal) else 0.0
            buf[i] = x + (buf[i - k] * feedback if i >= k else 0.0)
        for i in range(len(out)):
            out[i] += buf[i] * wet / len(delays)
    # a végéről levágjuk a teljesen csendes részt
    last = max((i for i, v in enumerate(out) if abs(v) > 1e-4), default=0)
    return out[: last + 1]


def save(name, signal, peak_db=-3.0):
    peak = max(abs(v) for v in signal) or 1.0
    gain = (10 ** (peak_db / 20)) / peak
    fade = int(0.01 * RATE)
    data = bytearray()
    for i, v in enumerate(signal):
        if i >= len(signal) - fade:
            v *= (len(signal) - i) / fade
        data += struct.pack("<h", int(max(-1.0, min(1.0, v * gain)) * 32767))
    OUT.mkdir(parents=True, exist_ok=True)
    with wave.open(str(OUT / f"{name}.wav"), "wb") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(RATE)
        w.writeframes(bytes(data))
    print(f"{name}.wav  {len(signal) / RATE:.2f} s  {len(data) // 1024} KB")


def note(midi):
    return 440.0 * 2 ** ((midi - 69) / 12)


def main():
    random.seed(3)

    # Koppintás: halk, rövid pop (szándékosan visszafogott, mert gyakran szól)
    save("sfx_click", pop(), peak_db=-9.0)

    # Jó válasz: C6 -> E6, harangszerűen, egymásba csengve
    s = []
    mix(s, bell(note(84), 0.45, decay=7.0), 0.0, 0.8)
    mix(s, bell(note(88), 0.6, decay=5.5), 0.09, 1.0)
    save("sfx_success", reverb(s))

    # Rossz válasz: lágy, ereszkedő G4 -> Eb4 (nem csipogás, nem berregés)
    s = []
    mix(s, soft_tone(note(67), 0.22, decay=9.0), 0.0, 0.9)
    mix(s, soft_tone(note(63), 0.35, decay=6.0), 0.13, 1.0)
    save("sfx_error", reverb(s, wet=0.15), peak_db=-5.0)

    # Győzelem: C5-E5-G5-C6 felfutás + csillogás a végén
    s = []
    for i, m in enumerate((72, 76, 79, 84)):
        mix(s, bell(note(m), 0.9 if i == 3 else 0.4, decay=3.0 if i == 3 else 6.0), i * 0.085, 0.85 if i < 3 else 1.0)
    for k in range(9):
        mix(s, bell(note(96 + random.choice((0, 4, 7, 12))), 0.25, decay=14.0, harmonics=((1, 1.0), (2, 0.2))),
            0.3 + k * 0.045, 0.18)
    save("sfx_fanfare", reverb(s, wet=0.3))


if __name__ == "__main__":
    main()
