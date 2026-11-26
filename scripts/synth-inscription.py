#!/usr/bin/env python
"""Synthesizes the Inscription Table and what is cut at it: a chisel, a scraper, the last tap of an
engraving, a slot leaving its battery, a caster firing, a word catching, charge being poured, a slot
coming full, a contact, a fizzle and a burst.

Everything is struck metal and a thin hum, so the table and the items it makes are one thing: no vanilla
sample and no recording. Mono 32 kHz Vorbis into src/main/resources/assets/magical/sounds/inscription/.
Deterministic: each file is seeded from its name.

    python scripts/synth-inscription.py

Needs numpy and soundfile (libsndfile with Vorbis support).
"""

import os
import zlib

import numpy as np
import soundfile as sf

RATE = 32000
OUT = os.path.join(os.path.dirname(__file__), "..", "src", "main", "resources", "assets", "magical", "sounds", "inscription")
PEAK = 0.7
FADE_MS = 6.0
# The partials of a small bar of metal, struck: not in tune with each other, which is what says metal.
BAR = (1.0, 2.76, 5.40, 8.93)


def rng(name):
    return np.random.default_rng(zlib.crc32(name.encode()))


def seconds(n):
    return np.arange(int(RATE * n)) / RATE


def air(name, t, low, high):
    """Noise kept between two frequencies, by FFT."""
    noise = rng(name).standard_normal(len(t) + RATE // 2)
    spectrum = np.fft.rfft(noise)
    freq = np.fft.rfftfreq(len(noise), 1.0 / RATE)
    band = 1.0 / (1.0 + (low / np.maximum(freq, 1.0)) ** 4) / (1.0 + (freq / high) ** 4)
    out = np.fft.irfft(spectrum * band)[: len(t)]
    return out / np.abs(out).max()


def bar(t, pitch, rings, at=0.0):
    """A bar of metal struck at a moment: the higher a partial, the sooner it is gone."""
    s = np.maximum(t - at, 0.0)
    out = np.zeros_like(t)
    for i, ratio in enumerate(BAR):
        if pitch * ratio < RATE * 0.45:
            out += np.sin(2.0 * np.pi * pitch * ratio * s) * np.exp(-s * rings * (1.0 + 1.4 * i)) / (1.0 + 1.2 * i)
    return out * (t >= at)


def glide(t, start, end, rate):
    freq = end + (start - end) * np.exp(-t * rate)
    return np.sin(2.0 * np.pi * np.cumsum(freq) / RATE)


def hum(t, pitch):
    """A thin glassy hum: a fundamental and its octave and twelfth, the faintest bit apart."""
    return (np.sin(2 * np.pi * pitch * t) + 0.5 * np.sin(2 * np.pi * pitch * 2.004 * t) + 0.25 * np.sin(2 * np.pi * pitch * 2.997 * t))


def cut():
    t = seconds(0.16)
    return bar(t, 1900.0, 34.0) * 0.5 + air("cut", t, 2500.0, 9000.0) * np.exp(-t * 60.0)


def scrape():
    t = seconds(0.34)
    shape = np.minimum(t / 0.04, 1.0) * np.exp(-np.maximum(t - 0.12, 0.0) * 14.0)
    grain = 0.6 + 0.4 * np.sign(np.sin(2 * np.pi * 46.0 * t))
    return air("scrape", t, 1500.0, 6500.0) * shape * grain


def engraved():
    t = seconds(1.3)
    out = bar(t, 620.0, 5.0) + 0.8 * bar(t, 930.0, 5.0, 0.11) + 0.7 * bar(t, 1240.0, 4.5, 0.22)
    return out + hum(t, 310.0) * 0.25 * np.minimum(t / 0.25, 1.0) * np.exp(-t * 3.0)


def slot():
    t = seconds(0.42)
    run = glide(t, 420.0, 1500.0, 9.0) * np.minimum(t / 0.02, 1.0) * np.exp(-t * 9.0)
    return run * 0.8 + bar(t, 760.0, 16.0) * 0.6 + air("slot", t, 1800.0, 7000.0) * np.exp(-t * 18.0) * 0.25


def cast():
    t = seconds(0.6)
    ring = bar(t, 880.0, 8.0) + 0.6 * bar(t, 1320.0, 9.0)
    push = air("cast", t, 350.0, 3600.0) * np.exp(-t * 11.0)
    return ring * 0.5 + push * 0.9 + glide(t, 300.0, 120.0, 12.0) * np.exp(-t * 9.0) * 0.6


def word():
    t = seconds(1.2)
    swell = np.minimum(t / 0.18, 1.0) * np.exp(-np.maximum(t - 0.18, 0.0) * 3.2)
    chord = hum(t, 294.0) + 0.8 * hum(t, 441.0) + 0.5 * hum(t, 588.0)
    return chord * swell * 0.5 + bar(t, 1176.0, 5.0) * 0.4


def pour():
    t = seconds(0.36)
    out = np.zeros_like(t)
    for i in range(5):
        start = 0.02 + 0.055 * i + 0.01 * rng("pour%d" % i).random()
        s = np.maximum(t - start, 0.0)
        out += np.sin(2 * np.pi * (700.0 + 130.0 * i + 900.0 * s) * s) * np.exp(-s * 42.0) * (t >= start)
    return out + air("pour", t, 900.0, 4200.0) * np.minimum(t / 0.08, 1.0) * np.exp(-t * 7.0) * 0.18


def full():
    t = seconds(0.8)
    return bar(t, 1046.0, 7.0) + 0.8 * bar(t, 1568.0, 6.5, 0.07)


def switch():
    t = seconds(0.14)
    return bar(t, 1250.0, 46.0) * 0.6 + 0.8 * bar(t, 940.0, 50.0, 0.03) + air("switch", t, 2000.0, 8000.0) * np.exp(-t * 90.0)


def fizzle():
    t = seconds(0.6)
    crackle = (rng("fizzle/c").random(len(t)) > 0.985) * rng("fizzle/d").standard_normal(len(t))
    return air("fizzle", t, 1200.0, 7500.0) * np.exp(-t * 7.0) * 0.6 + crackle * np.exp(-t * 6.0) + glide(t, 600.0, 140.0, 7.0) * np.exp(-t * 8.0) * 0.5


def burst():
    t = seconds(1.2)
    boom = glide(t, 190.0, 42.0, 10.0) * np.exp(-t * 5.0)
    blast = air("burst", t, 120.0, 5200.0) * np.exp(-t * 8.0)
    shards = sum(bar(t, p, 8.0, 0.02 + 0.05 * i) for i, p in enumerate((1710.0, 2280.0, 1390.0, 2050.0)))
    return boom * 1.3 + blast + shards * 0.22


def write(name, wave):
    fade = int(RATE * FADE_MS / 1000.0)
    wave = wave.copy()
    wave[:32] *= np.linspace(0.0, 1.0, 32)
    wave[-fade:] *= np.linspace(1.0, 0.0, fade)
    wave = np.tanh(wave / np.abs(wave).max() * 1.3)
    wave = wave / np.abs(wave).max() * PEAK
    path = os.path.join(OUT, name + ".ogg")
    sf.write(path, wave.astype(np.float32), RATE, format="OGG", subtype="VORBIS")
    print("%-9s %.2fs %6d bytes" % (name, len(wave) / RATE, os.path.getsize(path)))


def main():
    os.makedirs(OUT, exist_ok=True)
    for make in (cut, scrape, engraved, slot, cast, word, pour, full, switch, fizzle, burst):
        write(make.__name__, make())


if __name__ == "__main__":
    main()
