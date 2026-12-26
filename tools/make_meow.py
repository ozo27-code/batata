#!/usr/bin/env python3
"""Synthesises the short meow in res/raw/meow.wav. No samples, no third-party audio."""
import math
import os
import struct
import wave

RATE = 22050
DUR = 0.42
OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..",
                   "app", "src", "main", "res", "raw", "meow.wav")


def env(t):
    if t < 0.03:
        return t / 0.03
    if t < 0.12:
        return 1.0
    return max(0.0, 1.0 - (t - 0.12) / (DUR - 0.12)) ** 1.4


def f0(t):
    # quick rise, fall, small rise at the end: "mi-aow"
    if t < 0.08:
        return 640 + 160 * (t / 0.08)
    if t < 0.26:
        return 800 - 340 * ((t - 0.08) / 0.18)
    return 460 + 120 * ((t - 0.26) / (DUR - 0.26))


def main():
    frames = []
    phase = 0.0
    for i in range(int(RATE * DUR)):
        t = i / RATE
        f = f0(t) * (1.0 + 0.02 * math.sin(2 * math.pi * 6.5 * t))
        phase += 2 * math.pi * f / RATE
        # a couple of harmonics give it a voice-like timbre
        s = (0.62 * math.sin(phase)
             + 0.24 * math.sin(2 * phase + 0.3)
             + 0.10 * math.sin(3 * phase + 0.7)
             + 0.04 * math.sin(5 * phase))
        s *= env(t) * 0.55
        frames.append(struct.pack("<h", max(-32767, min(32767, int(s * 32767)))))
    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    with wave.open(OUT, "wb") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(RATE)
        w.writeframes(b"".join(frames))
    print("wrote", os.path.abspath(OUT), os.path.getsize(OUT), "bytes")


if __name__ == "__main__":
    main()
