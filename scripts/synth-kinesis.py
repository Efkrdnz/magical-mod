#!/usr/bin/env python
"""Synthesizes the Telekinesis hand: grab, throw, clench, clap, impact, a finisher's crunch, rip,
snap, flick, squish and click, the seven sounds of Rend, which is the air breaking like glass, the nine
of Reap, which have voices in them, and the eleven of Resound, which are bronze.

All are made of the same two things, a low body and moving air, so they read as one power:
no vanilla sample and no recording. Mono 32 kHz Vorbis into
src/main/resources/assets/magical/sounds/kinesis/. Deterministic: each file is seeded from its name.

    python scripts/synth-kinesis.py

Needs numpy and soundfile (libsndfile with Vorbis support).
"""

import os
import zlib

import numpy as np
import soundfile as sf

RATE = 32000
OUT = os.path.join(os.path.dirname(__file__), "..", "src", "main", "resources", "assets", "magical", "sounds", "kinesis")
PEAK = 0.7
FADE_MS = 6.0


def rng(name):
    return np.random.default_rng(zlib.crc32(name.encode()))


def seconds(n):
    return np.arange(int(RATE * n)) / RATE


def sweep(t, start, end, rate):
    """A sine falling (or rising) from start to end Hz, exponentially."""
    freq = end + (start - end) * np.exp(-t * rate)
    return np.sin(2.0 * np.pi * np.cumsum(freq) / RATE)


def air(name, t, low, high):
    """Noise kept between two frequencies, by FFT."""
    noise = rng(name).standard_normal(len(t) + RATE // 2)
    spectrum = np.fft.rfft(noise)
    freq = np.fft.rfftfreq(len(noise), 1.0 / RATE)
    band = 1.0 / (1.0 + (low / np.maximum(freq, 1.0)) ** 4) / (1.0 + (freq / high) ** 4)
    return np.fft.irfft(spectrum * band)[: len(t)]


def moving_air(name, t, low, high, curve):
    """Air whose brightness follows curve (0..1): two bands crossfaded."""
    dull = air(name + "/dull", t, low, low * 3.0)
    bright = air(name + "/bright", t, low * 2.0, high)
    return dull / np.abs(dull).max() * (1.0 - curve) + bright / np.abs(bright).max() * curve


def grab():
    t = seconds(0.55)
    swell = np.minimum(t / 0.14, 1.0) * np.exp(-np.maximum(t - 0.14, 0.0) * 9.0)
    body = sweep(t, 70.0, 150.0, 14.0) * swell
    breath = moving_air("grab", t, 300.0, 5200.0, np.clip(t / 0.2, 0.0, 1.0)) * swell
    ring = (np.sin(2 * np.pi * 392.0 * t) + 0.6 * np.sin(2 * np.pi * 588.4 * t)) * np.minimum(t / 0.1, 1.0) * np.exp(-t * 7.0)
    return body * 0.9 + breath * 0.45 + ring * 0.12


def throw():
    t = seconds(0.6)
    rush = np.exp(-((t - 0.12) / 0.11) ** 2)
    whoosh = moving_air("throw", t, 250.0, 7000.0, rush) * (rush + 0.25 * np.exp(-t * 6.0))
    body = sweep(t, 190.0, 55.0, 11.0) * np.exp(-t * 7.0)
    return whoosh * 0.8 + body * 0.8


def clench():
    """A second of pressure: a rising strain with knuckles in it, and a dead stop."""
    t = seconds(1.15)
    strain = np.clip(t / 1.0, 0.0, 1.0)
    shut = np.where(t < 1.0, 1.0, np.exp(-(t - 1.0) * 60.0))
    body = np.sin(2 * np.pi * np.cumsum(48.0 + 60.0 * strain ** 2) / RATE) * strain * shut
    grit = moving_air("clench", t, 180.0, 2600.0, strain) * (0.15 + 0.85 * strain ** 2) * shut
    out = body * 0.9 + grit * 0.35
    knuckles = rng("clench/knuckles")
    for k in range(9):
        at = 0.12 + 0.88 * (k + knuckles.uniform(0.0, 0.6)) / 9.0
        tail = np.maximum(t - at, 0.0)
        snap = air("clench/k%d" % k, t, 900.0, 5200.0)
        out += snap / np.abs(snap).max() * np.where(t >= at, np.exp(-tail * 120.0), 0.0) * (0.25 + 0.35 * strain)
    end = np.maximum(t - 1.0, 0.0)
    return out + sweep(end, 160.0, 42.0, 26.0) * np.where(t >= 1.0, np.exp(-end * 18.0), 0.0) * 1.2


def clap():
    t = seconds(1.1)
    crack = air("clap", t, 700.0, 9000.0)
    crack = crack / np.abs(crack).max() * np.exp(-t * 55.0)
    body = sweep(t, 150.0, 34.0, 18.0) * np.exp(-t * 5.0)
    wind = moving_air("clap/wind", t, 160.0, 2400.0, np.exp(-t * 6.0)) * np.exp(-t * 4.2)
    return crack * 0.9 + body * 1.1 + wind * 0.55


def impact():
    t = seconds(0.5)
    thud = sweep(t, 130.0, 46.0, 30.0) * np.exp(-t * 13.0)
    grit = air("impact", t, 250.0, 3800.0)
    grit = grit / np.abs(grit).max() * np.exp(-t * 24.0)
    return thud + grit * 0.6


def grains(name, t, count, low, high, sharp, swell):
    """Small breaks, each a lick of noise; swell(0..1) is how loud the k-th of them is."""
    when = rng(name + "/when")
    out = np.zeros(len(t))
    for k in range(count):
        at = t[-1] * 0.85 * (k + when.uniform(0.0, 0.8)) / count
        lick = air("%s/%d" % (name, k), t, low * when.uniform(0.7, 1.4), high)
        tail = np.maximum(t - at, 0.0)
        out += lick / np.abs(lick).max() * np.where(t >= at, np.exp(-tail * sharp), 0.0) * swell(k / max(1, count - 1))
    return out


def crunch():
    """A body giving a little."""
    t = seconds(0.32)
    body = sweep(t, 120.0, 62.0, 16.0) * np.exp(-t * 16.0)
    return body * 0.5 + grains("crunch", t, 5, 500.0, 4200.0, 90.0, lambda u: 1.0 - 0.5 * u)


def rip():
    """Cloth and wet together, coming faster and then parting."""
    t = seconds(0.7)
    rush = np.clip(t / 0.16, 0.0, 1.0) ** 2 * np.exp(-np.maximum(t - 0.2, 0.0) * 9.0)
    tear = moving_air("rip", t, 260.0, 5200.0, np.clip(t / 0.22, 0.0, 1.0)) * rush
    tear *= 0.55 + 0.45 * np.sign(np.sin(2 * np.pi * np.cumsum(38.0 + 120.0 * np.clip(t / 0.25, 0.0, 1.0)) / RATE))
    wet = sweep(np.maximum(t - 0.18, 0.0), 300.0, 70.0, 22.0) * np.where(t >= 0.18, np.exp(-(t - 0.18) * 12.0), 0.0)
    return tear + wet * 0.8 + 0.35 * grains("rip/drops", t, 7, 700.0, 3600.0, 60.0, lambda u: u)


def snap():
    t = seconds(0.45)
    crack = air("snap", t, 900.0, 8000.0)
    crack = crack / np.abs(crack).max() * np.exp(-t * 85.0)
    knock = sweep(t, 420.0, 90.0, 40.0) * np.exp(-t * 26.0)
    return crack + knock * 0.8 + 0.3 * grains("snap/bits", t, 6, 1200.0, 6000.0, 110.0, lambda u: 1.0 - u)


def flick():
    """A nail off a thumb, and what it sends away."""
    t = seconds(0.5)
    tick = air("flick", t, 1800.0, 9000.0)
    tick = tick / np.abs(tick).max() * np.exp(-t * 140.0)
    knock = sweep(t, 260.0, 60.0, 24.0) * np.exp(-t * 18.0)
    away = moving_air("flick/away", t, 300.0, 6000.0, np.exp(-t * 7.0)) * np.exp(-((t - 0.1) / 0.08) ** 2)
    return tick * 0.8 + knock + away * 0.45


def squish():
    """Soft, all at once, and then the pieces."""
    t = seconds(0.6)
    pop = sweep(t, 340.0, 48.0, 28.0) * np.exp(-t * 15.0)
    wet = air("squish", t, 180.0, 1900.0)
    wet = wet / np.abs(wet).max() * np.exp(-t * 17.0)
    return pop + wet * 0.8 + 0.5 * grains("squish/drops", t, 9, 350.0, 2400.0, 48.0, lambda u: 0.9 - 0.6 * u)


def click():
    """Two fingers off each other, and the hollow of the palm."""
    t = seconds(0.28)
    crack = air("click", t, 1400.0, 7000.0)
    crack = crack / np.abs(crack).max() * np.exp(-t * 150.0)
    hollow = sweep(t, 1150.0, 520.0, 60.0) * np.exp(-t * 52.0)
    ring = np.sin(2 * np.pi * 1960.0 * t) * np.exp(-t * 75.0)
    return crack + hollow * 0.8 + ring * 0.3


def shards(name, t, count, low, high, start, spread, ring):
    """Pieces of glass: each a few inharmonic partials that die at once, thrown over a spread of seconds."""
    r = rng(name)
    out = np.zeros(len(t))
    for _ in range(count):
        at = start + spread * r.random() ** 1.7
        u = np.maximum(t - at, 0.0)
        on = (t >= at).astype(float)
        base = low * (high / low) ** r.random()
        piece = sum(np.sin(2 * np.pi * base * k * u + r.random() * 6.28) / (n + 1) for n, k in enumerate((1.0, 2.76, 5.4)))
        out += on * piece * np.exp(-u * ring * (0.6 + base / high)) * (0.35 + 0.65 * r.random())
    return out / max(np.abs(out).max(), 1e-9)


def rend_crack():
    """Glass a foot thick, struck once: the hit, the line running out, and the low note of what is behind it."""
    t = seconds(1.1)
    hit = air("rend_crack", t, 900.0, 11000.0)
    hit = hit / np.abs(hit).max() * np.exp(-t * 55.0)
    body = sweep(t, 160.0, 38.0, 16.0) * np.exp(-t * 6.5)
    run = shards("rend_crack/run", t, 26, 1500.0, 6800.0, 0.02, 0.4, 30.0) * np.exp(-t * 2.5)
    hum = np.sin(2 * np.pi * 55.0 * t + 2.2 * np.sin(2 * np.pi * 7.0 * t)) * np.minimum(t / 0.05, 1.0) * np.exp(-t * 3.6)
    return hit + body * 0.95 + run * 0.6 + hum * 0.35


def rend_shatter():
    t = seconds(2.4)
    hit = air("rend_shatter", t, 500.0, 12000.0)
    hit = hit / np.abs(hit).max() * (np.exp(-t * 26.0) + 0.2 * np.exp(-t * 3.0))
    body = sweep(t, 210.0, 26.0, 7.0) * np.exp(-t * 2.6)
    fall = shards("rend_shatter/fall", t, 120, 1100.0, 7600.0, 0.03, 1.7, 16.0) * np.exp(-t * 1.2)
    suck = moving_air("rend_shatter/suck", t, 160.0, 3000.0, np.clip(t / 1.4, 0, 1)) * np.exp(-((t - 0.75) / 0.42) ** 2)
    return hit + body * 1.2 + fall * 0.75 + suck * 0.4


def rend_tear():
    """A long cloth being ripped, if the cloth were the sky."""
    t = seconds(1.5)
    r = rng("rend_tear/teeth")
    teeth = np.zeros(len(t))
    at = 0.04
    while at < 1.3:
        u = np.maximum(t - at, 0.0)
        teeth += (t >= at) * np.exp(-u * 190.0) * (0.4 + 0.6 * r.random())
        at += 0.009 + 0.02 * r.random() * (1.0 - 0.5 * at)
    rip_ = moving_air("rend_tear", t, 500.0, 9000.0, np.clip(t / 1.2, 0, 1))
    swell = np.minimum(t / 0.08, 1.0) * np.exp(-np.maximum(t - 1.05, 0.0) * 8.0)
    body = np.sin(2 * np.pi * np.cumsum(44.0 + 46.0 * t) / RATE) * swell
    choir = sum(np.sin(2 * np.pi * f * t * (1 + 0.02 * t)) for f in (220.0, 329.6, 466.2, 659.3)) * np.clip(t / 1.2, 0, 1) ** 2 * swell
    return rip_ * (0.25 * swell + teeth * 1.2) + body * 0.7 + choir * 0.07


def rend_strain():
    """What the edges of it say while they are pulled."""
    t = seconds(0.9)
    swell = np.sin(np.pi * np.clip(t / 0.9, 0, 1)) ** 1.4
    groan = np.sin(2 * np.pi * np.cumsum(62.0 + 26.0 * swell + 5.0 * np.sin(2 * np.pi * 11.0 * t)) / RATE)
    groan = np.tanh(groan * 2.5)
    glassy = shards("rend_strain", t, 14, 1800.0, 5200.0, 0.05, 0.7, 34.0)
    return (groan * 0.7 + 0.35 * moving_air("rend_strain/air", t, 200.0, 2600.0, swell)) * swell + glassy * 0.3


def rend_open():
    t = seconds(1.9)
    boom = sweep(t, 120.0, 30.0, 5.0) * np.exp(-t * 2.4)
    rush = moving_air("rend_open", t, 180.0, 7000.0, np.exp(-t * 2.2)) * np.minimum(t / 0.04, 1.0) * np.exp(-t * 2.3)
    bloom = np.minimum(t / 0.5, 1.0) * np.exp(-np.maximum(t - 0.5, 0.0) * 2.3)
    chord = sum(np.sin(2 * np.pi * f * t + 1.5 * np.sin(2 * np.pi * 0.9 * t + f)) for f in (110.0, 164.8, 246.9, 370.0, 554.4))
    bits = shards("rend_open/bits", t, 34, 1600.0, 6200.0, 0.0, 0.8, 22.0) * np.exp(-t * 2.0)
    return boom * 1.1 + rush * 0.6 + chord * bloom * 0.13 + bits * 0.35


def rend_pass():
    """In, and out of somewhere else."""
    t = seconds(0.7)
    bump = np.exp(-((t - 0.2) / 0.12) ** 2)
    gulp = np.sin(2 * np.pi * np.cumsum(420.0 - 330.0 * np.clip(t / 0.22, 0, 1) + 250.0 * np.clip((t - 0.22) / 0.3, 0, 1)) / RATE)
    wash = moving_air("rend_pass", t, 250.0, 6000.0, bump)
    return gulp * np.minimum(t / 0.03, 1.0) * np.exp(-t * 6.0) * 0.8 + wash * bump * 0.6


def rend_shut():
    t = seconds(1.4)
    suck = moving_air("rend_shut/in", t, 250.0, 6500.0, np.clip(t / 0.16, 0, 1)) * np.where(t < 0.17, (t / 0.17) ** 2, 0.0)
    u = np.maximum(t - 0.17, 0.0)
    on = (t >= 0.17).astype(float)
    slam = sweep(u, 180.0, 34.0, 13.0) * np.exp(-u * 5.0) * on
    slap = air("rend_shut", t, 600.0, 9000.0)
    slap = slap / np.abs(slap).max() * np.exp(-u * 34.0) * on
    bits = shards("rend_shut/bits", t, 30, 1700.0, 6600.0, 0.18, 0.5, 26.0) * np.exp(-u * 2.6)
    return suck * 0.5 + slam * 1.2 + slap * 0.9 + bits * 0.4


def voices(t, root, parts, shake=5.2, depth=0.008):
    """Something like a throat: a few soft partials, each a little off and each wavering by itself."""
    out = np.zeros(len(t))
    for i, (ratio, loud) in enumerate(parts):
        wobble = 1.0 + depth * np.sin(2 * np.pi * (shake + 0.37 * i) * t + i)
        out += loud * np.sin(2 * np.pi * np.cumsum(root * ratio * wobble) / RATE + i * 1.3)
    return out


def reap_reach():
    """Fingers into what is not quite solid: a soft rush inward and a low swallow."""
    t = seconds(0.75)
    rush = moving_air("reap_reach", t, 200.0, 3200.0, np.clip(1.0 - t / 0.5, 0, 1)) * np.minimum(t / 0.16, 1.0) * np.exp(-np.maximum(t - 0.18, 0) * 8.0)
    body = sweep(t, 150.0, 52.0, 8.0) * np.minimum(t / 0.12, 1.0) * np.exp(-t * 5.0)
    moan = voices(t, 146.8, [(1, 1), (1.5, 0.5), (2.01, 0.3)]) * np.minimum(t / 0.2, 1.0) * np.exp(-t * 5.5)
    return rush * 0.55 + body * 0.9 + moan * 0.28


def reap_pull():
    """It comes: a long drawn breath with a voice in it that rises as it comes free, and the tug before."""
    t = seconds(1.7)
    tug = sweep(t, 120.0, 60.0, 18.0) * np.exp(-t * 11.0)
    come = np.clip((t - 0.12) / 0.55, 0.0, 1.0)
    swell = np.sin(np.pi * np.clip(t / 1.6, 0, 1)) ** 0.8
    root = 196.0 * (1.0 + 0.5 * come ** 2)
    cry = voices(t, root, [(1, 1), (1.189, 0.55), (2.003, 0.45), (2.99, 0.2), (4.02, 0.1)], 6.1, 0.013) * swell * np.exp(-np.maximum(t - 0.8, 0) * 2.6)
    breath = moving_air("reap_pull", t, 500.0, 7200.0, come) * swell * np.exp(-np.maximum(t - 0.7, 0) * 3.2)
    return tug * 0.9 + cry * 0.5 + breath * 0.42


def reap_strain():
    """A cord with a load on it: one string bowed too hard."""
    t = seconds(0.55)
    grit = air("reap_strain", t, 400.0, 2600.0)
    grit = grit / np.abs(grit).max()
    bow = np.sign(np.sin(2 * np.pi * np.cumsum(174.6 * (1 + 0.14 * t + 0.01 * grit)) / RATE))
    tone = np.convolve(bow, np.ones(14) / 14.0, "same")
    env = np.minimum(t / 0.06, 1.0) * np.exp(-t * 6.5)
    return (tone * 0.7 + grit * 0.4 + voices(t, 349.2, [(1, 0.5), (1.06, 0.4)], 8.0, 0.02)) * env


def reap_snap():
    """It goes: the crack, the string's end lashing, and one note of something going out."""
    t = seconds(2.2)
    crack = air("reap_snap", t, 900.0, 11000.0)
    crack = crack / np.abs(crack).max() * np.exp(-t * 48.0)
    lash = sweep(t, 1900.0, 120.0, 10.0) * np.exp(-t * 14.0)
    thud = sweep(t, 130.0, 30.0, 10.0) * np.exp(-t * 4.0)
    out = voices(t, 440.0 * np.exp(-t * 0.55), [(1, 1), (1.189, 0.6), (1.498, 0.4), (2.01, 0.3)], 4.0, 0.02) * np.minimum(t / 0.08, 1.0) * np.exp(-t * 2.0)
    wind = moving_air("reap_snap/out", t, 250.0, 5200.0, np.clip(1 - t / 1.4, 0, 1)) * np.minimum(t / 0.1, 1) * np.exp(-t * 2.4)
    return crack + lash * 0.5 + thud * 0.9 + out * 0.4 + wind * 0.4


def reap_home():
    """Back in: the rush the other way, and it shuts."""
    t = seconds(0.95)
    u = np.maximum(t - 0.26, 0.0)
    on = (t >= 0.26).astype(float)
    suck = moving_air("reap_home", t, 250.0, 5600.0, np.clip(t / 0.26, 0, 1)) * np.where(t < 0.27, (t / 0.27) ** 2, np.exp(-u * 20.0))
    shut = sweep(u, 170.0, 58.0, 14.0) * np.exp(-u * 8.0) * on
    sigh = voices(t, 220.0 * (1.0 - 0.25 * np.clip(u / 0.5, 0, 1)), [(1, 1), (1.5, 0.5), (2.0, 0.3)]) * on * np.minimum(u / 0.05, 1.0) * np.exp(-u * 6.0)
    return suck * 0.6 + shut * 0.95 + sigh * 0.3


def reap_leave():
    """Out of one's own body: everything recedes, and what is left is wide and quiet."""
    t = seconds(2.6)
    go = np.clip(t / 0.5, 0, 1)
    rush = moving_air("reap_leave", t, 180.0, 6800.0, go) * np.sin(np.pi * np.clip(t / 1.1, 0, 1)) ** 1.5
    drop = sweep(t, 210.0, 41.0, 4.0) * np.minimum(t / 0.1, 1.0) * np.exp(-t * 2.2)
    choir = voices(t, 293.7, [(1, 1), (1.498, 0.7), (2.004, 0.5), (2.67, 0.3), (4.01, 0.14)], 4.4, 0.006)
    choir = choir * np.clip((t - 0.25) / 0.7, 0, 1) * np.exp(-np.maximum(t - 1.1, 0) * 1.9)
    return rush * 0.6 + drop * 0.85 + choir * 0.34


def reap_animate():
    """Stone with something in it: it grinds, knocks together, and breathes in once."""
    t = seconds(2.0)
    r = rng("reap_animate/knocks")
    out = np.zeros(len(t))
    grind = air("reap_animate", t, 60.0, 520.0)
    grind = grind / np.abs(grind).max() * (0.5 + 0.5 * np.sin(2 * np.pi * 9.0 * t) ** 2) * np.sin(np.pi * np.clip(t / 1.7, 0, 1))
    for k in range(13):
        at = 0.15 + 1.2 * (k / 12.0) ** 0.8 + r.uniform(-0.03, 0.03)
        u = np.maximum(t - at, 0.0)
        out += (t >= at) * np.exp(-u * r.uniform(26, 44)) * np.sin(2 * np.pi * r.uniform(90, 260) * u) * r.uniform(0.4, 0.9)
    u = np.maximum(t - 1.35, 0.0)
    stand = sweep(u, 120.0, 34.0, 9.0) * np.exp(-u * 4.5) * (t >= 1.35)
    soul = voices(t, 146.8 * (1 + 0.5 * np.clip(t / 1.4, 0, 1)), [(1, 1), (1.5, 0.5), (2.0, 0.4)]) * np.sin(np.pi * np.clip(t / 1.9, 0, 1))
    return grind * 0.6 + out * 0.75 + stand * 1.0 + soul * 0.2


def reap_exchange():
    """Two voices that cross: one falls where the other rises."""
    t = seconds(1.6)
    u = np.clip(t / 1.1, 0, 1)
    u = u * u * (3 - 2 * u)
    env = np.sin(np.pi * np.clip(t / 1.5, 0, 1)) ** 0.7
    up = voices(t, 196.0 * 2 ** (u * 7 / 12), [(1, 1), (2.0, 0.5), (3.01, 0.2)], 5.6, 0.012)
    down = voices(t, 293.7 * 2 ** (-u * 7 / 12), [(1, 1), (2.0, 0.5), (3.01, 0.2)], 4.9, 0.012)
    rush = moving_air("reap_exchange", t, 350.0, 6000.0, np.sin(np.pi * u)) * env
    return (up * 0.4 + down * 0.4) * env + rush * 0.45


def reap_spare():
    """A hand more: a small bell that is nearly a voice."""
    t = seconds(1.2)
    bell = voices(t, 587.3, [(1, 1), (1.498, 0.5), (2.76, 0.28), (4.07, 0.12)], 5.0, 0.004) * np.minimum(t / 0.012, 1.0) * np.exp(-t * 4.2)
    breath = moving_air("reap_spare", t, 500.0, 5200.0, np.clip(1 - t / 0.6, 0, 1)) * np.minimum(t / 0.1, 1) * np.exp(-t * 5.0)
    return bell * 0.6 + breath * 0.3 + sweep(t, 160.0, 70.0, 9.0) * np.exp(-t * 7.0) * 0.5


def rung(t, root, parts, decay):
    """Metal or glass: partials that are not a chord, the higher ones gone sooner."""
    out = np.zeros(len(t))
    for i, (ratio, loud) in enumerate(parts):
        out += loud * np.sin(2 * np.pi * root * ratio * t + 0.7 * i) * np.exp(-t * decay * (1.0 + 0.55 * i))
    return out


BELL = [(0.5, 0.6), (1.0, 1.0), (1.19, 0.65), (1.5, 0.45), (2.0, 0.6), (2.74, 0.35), (3.76, 0.22), (5.2, 0.14)]


def resound_snap():
    """Two bronze fingers: the click of it, and the ring it leaves."""
    t = seconds(0.5)
    click = air("resound_snap", t, 1800.0, 12000.0)
    click = click / np.abs(click).max() * np.exp(-t * 130.0)
    u = np.maximum(t - 0.011, 0.0)
    slap = sweep(u, 720.0, 240.0, 60.0) * np.exp(-u * 42.0) * (t >= 0.011)
    return click * 0.9 + slap * 0.8 + rung(t, 880.0, BELL, 9.0) * 0.24


def resound_burst():
    """Where it lands: a round knock of air with a skin on it."""
    t = seconds(0.8)
    knock = sweep(t, 260.0, 58.0, 20.0) * np.exp(-t * 9.0)
    skin = moving_air("resound_burst", t, 220.0, 6800.0, np.exp(-t * 12.0)) * np.exp(-t * 11.0)
    return knock + skin * 0.7 + rung(t, 330.0, BELL, 6.0) * 0.28


def resound_clap():
    """Two great hands of metal."""
    t = seconds(1.3)
    hit = air("resound_clap", t, 300.0, 9000.0)
    hit = hit / np.abs(hit).max() * np.exp(-t * 34.0)
    body = sweep(t, 190.0, 44.0, 16.0) * np.exp(-t * 5.5)
    return hit + body * 1.0 + rung(t, 196.0, BELL, 3.0) * 0.5


def resound_thunder():
    """The front of it: the crack, the weight behind, and the air that closes after."""
    t = seconds(4.2)
    crack = air("resound_thunder", t, 700.0, 13000.0)
    crack = crack / np.abs(crack).max() * (np.exp(-t * 30.0) + 0.5 * np.exp(-np.maximum(t - 0.05, 0) * 24.0) * (t >= 0.05))
    boom = sweep(t, 120.0, 22.0, 5.0) * np.exp(-t * 1.5)
    low = air("resound_thunder/low", t, 24.0, 170.0)
    roll = low / np.abs(low).max() * np.minimum(t / 0.05, 1.0) * np.exp(-t * 1.05) * (0.6 + 0.4 * np.sin(2 * np.pi * 5.1 * t + 2.0 * np.sin(2 * np.pi * 1.3 * t)))
    rush = moving_air("resound_thunder/rush", t, 140.0, 5200.0, np.exp(-t * 1.4)) * np.minimum(t / 0.08, 1.0) * np.exp(-t * 1.7)
    return crack * 1.3 + boom * 1.2 + roll * 1.2 + rush * 0.55 + rung(t, 98.0, BELL, 1.1) * 0.3


def resound_bounce():
    """It comes back off a palm: the same small note every time, which the pitch does the rest to."""
    t = seconds(0.42)
    u = np.sin(2 * np.pi * 392.0 * t + 2.6 * np.sin(2 * np.pi * 784.0 * t) * np.exp(-t * 14.0))
    tick = air("resound_bounce", t, 900.0, 7000.0)
    return u * np.exp(-t * 11.0) * 0.7 + tick / np.abs(tick).max() * np.exp(-t * 90.0) * 0.5 + sweep(t, 150.0, 70.0, 20.0) * np.exp(-t * 14.0) * 0.6


def resound_break():
    """It howls, and gives in the hands."""
    t = seconds(2.6)
    howl = np.sign(np.sin(2 * np.pi * np.cumsum(740.0 + 420.0 * np.minimum(t / 0.4, 1.0)) / RATE))
    howl = np.convolve(howl, np.ones(9) / 9.0, "same") * np.minimum(t / 0.04, 1.0) * (t < 0.42)
    u = np.maximum(t - 0.42, 0.0)
    on = (t >= 0.42).astype(float)
    crack = air("resound_break", t, 400.0, 12000.0)
    crack = crack / np.abs(crack).max() * np.exp(-u * 12.0) * on
    boom = sweep(u, 160.0, 26.0, 7.0) * np.exp(-u * 2.4) * on
    tinnitus = np.sin(2 * np.pi * 3140.0 * t) * np.exp(-u * 1.5) * on
    return howl * 0.45 + crack * 1.2 + boom * 1.1 + tinnitus * 0.16 + rung(u, 147.0, BELL, 2.0) * on * 0.4


def resound_parry():
    """A thing met in the middle of the note that stops it."""
    t = seconds(1.5)
    struck = air("resound_parry", t, 1200.0, 12000.0)
    struck = struck / np.abs(struck).max() * np.exp(-t * 60.0)
    return struck * 0.8 + rung(t, 659.3, BELL, 2.6) * 0.8 + rung(t, 987.8, BELL, 3.2) * 0.4 + sweep(t, 220.0, 90.0, 18.0) * np.exp(-t * 12.0) * 0.5


def resound_fork():
    """A thing flicked that rings for its whole kind."""
    t = seconds(3.0)
    tap = air("resound_fork", t, 1500.0, 9000.0)
    tone = np.sin(2 * np.pi * 440.0 * t) + 0.22 * np.sin(2 * np.pi * 2761.0 * t) * np.exp(-t * 5.0) + 0.5 * np.sin(2 * np.pi * 441.6 * t)
    return tap / np.abs(tap).max() * np.exp(-t * 80.0) * 0.8 + tone * np.exp(-t * 1.6) * 0.6 + sweep(t, 140.0, 60.0, 12.0) * np.exp(-t * 7.0) * 0.8


def resound_ring():
    """A thing that has begun to ring: recorded at F sharp, as vanilla's notes are, so their pitches fit it."""
    t = seconds(0.75)
    return (np.sin(2 * np.pi * 370.0 * t) + 0.35 * np.sin(2 * np.pi * 740.4 * t) + 0.16 * np.sin(2 * np.pi * 1111.0 * t) * np.exp(-t * 6.0)) * np.minimum(t / 0.02, 1.0) * np.exp(-t * 4.6)


def resound_beat():
    """Hummed at and not answering: the same note, dull, through the nose."""
    t = seconds(0.34)
    hum = sum(a * np.sin(2 * np.pi * 185.0 * k * t) for k, a in ((1, 1.0), (2, 0.7), (3, 0.28), (5, 0.1)))
    return hum * np.sin(np.pi * np.clip(t / 0.33, 0, 1)) ** 1.2


def resound_shatter():
    """It cannot stand the note: the note, cut off, and then everything it was made of."""
    t = seconds(2.2)
    r = rng("resound_shatter/shards")
    note = np.sin(2 * np.pi * np.cumsum(740.0 + 60.0 * t) / RATE) * np.minimum(t / 0.06, 1.0) * (t < 0.16)
    u = np.maximum(t - 0.16, 0.0)
    on = (t >= 0.16).astype(float)
    out = np.zeros(len(t))
    for _ in range(34):
        at = 0.16 + 1.2 * r.random() ** 2.4
        v = np.maximum(t - at, 0.0)
        out += (t >= at) * np.exp(-v * r.uniform(14, 34)) * np.sin(2 * np.pi * r.uniform(1400, 6800) * v) * r.uniform(0.15, 0.5) * np.exp(-(at - 0.16) * 1.6)
    crack = air("resound_shatter", t, 600.0, 12000.0)
    crack = crack / np.abs(crack).max() * np.exp(-u * 16.0) * on
    return note * 0.5 + crack * 1.1 + out * 0.7 + sweep(u, 180.0, 40.0, 10.0) * np.exp(-u * 5.0) * on


STEEL = [(1.0, 1.0), (2.32, 0.7), (3.11, 0.5), (4.23, 0.42), (5.87, 0.3), (7.4, 0.2)]


def swordhand_draw():
    """Out of a scabbard there is none of: a long scrape that climbs, and the ring when it is clear."""
    t = seconds(0.9)
    climb = np.clip(t / 0.22, 0, 1)
    scrape = moving_air("swordhand_draw", t, 1400.0, 12000.0, climb) * np.minimum(t / 0.03, 1.0) * np.where(t < 0.24, 1.0, np.exp(-(t - 0.24) * 30.0))
    grain = 0.7 + 0.3 * np.sin(2 * np.pi * np.cumsum(90.0 + 260.0 * climb) / RATE)
    u = np.maximum(t - 0.22, 0.0)
    return scrape * grain * 0.55 + rung(u, 1480.0, STEEL, 5.0) * (t >= 0.22) * 0.34


def blade_through(name, length, low, high, deep, at):
    """Air parted by an edge: it is loudest at the middle and brightest just after."""
    t = seconds(length)
    bell = np.exp(-((t - at) / (at * 0.42)) ** 2)
    rush = moving_air(name, t, low, high, np.clip(t / (at * 1.3), 0, 1)) * bell
    hum = np.sin(2 * np.pi * np.cumsum(deep * (1.0 + 0.6 * bell)) / RATE) * bell
    return t, rush, hum


def swordhand_light():
    """A sword as long as a room, swung."""
    t, rush, hum = blade_through("swordhand_light", 0.5, 420.0, 8200.0, 120.0, 0.11)
    return rush + hum * 0.5 + rung(t, 2093.0, STEEL, 9.0) * 0.07


def swordhand_heavy():
    """The same of something that weighs more."""
    t, rush, hum = blade_through("swordhand_heavy", 0.85, 190.0, 4600.0, 62.0, 0.19)
    return rush + hum * 0.9 + sweep(t, 90.0, 40.0, 6.0) * np.exp(-((t - 0.2) / 0.12) ** 2) * 0.5


def swordhand_thrust():
    """Straight through the air, and stopped."""
    t, rush, hum = blade_through("swordhand_thrust", 0.42, 700.0, 11000.0, 170.0, 0.07)
    return rush + hum * 0.35 + rung(np.maximum(t - 0.09, 0.0), 2637.0, STEEL, 11.0) * (t >= 0.09) * 0.12


def swordhand_part():
    """Something that was flying, cut in two."""
    t = seconds(1.2)
    tick = air("swordhand_part", t, 2600.0, 13000.0)
    tick = tick / np.abs(tick).max() * np.exp(-t * 90.0)
    return tick * 0.9 + rung(t, 1864.7, STEEL, 4.0) * 0.6 + rung(t, 2489.0, STEEL, 6.0) * 0.25 + sweep(t, 300.0, 120.0, 30.0) * np.exp(-t * 24.0) * 0.5


def swordhand_string():
    """A bow as tall as a house, drawn: the stave creaks."""
    t = seconds(1.1)
    r = rng("swordhand_string")
    out = np.zeros(len(t))
    for _ in range(26):
        at = 0.95 * r.random() ** 0.8
        u = np.maximum(t - at, 0.0)
        out += (t >= at) * np.exp(-u * r.uniform(60, 140)) * np.sin(2 * np.pi * r.uniform(160, 520) * (1.0 + at) * u) * r.uniform(0.3, 0.9) * (0.4 + at)
    strain = np.sin(2 * np.pi * np.cumsum(70.0 + 50.0 * t) / RATE) * np.minimum(t / 0.3, 1.0) * np.exp(-np.maximum(t - 0.9, 0.0) * 20.0)
    return out * 0.6 + strain * 0.35


def swordhand_loose():
    """And let go of."""
    t = seconds(0.9)
    twang = sum(a * np.sin(2 * np.pi * 98.0 * k * t * (1.0 + 0.02 * np.exp(-t * 20.0))) * np.exp(-t * (6.0 + 3.0 * k)) for k, a in ((1, 1.0), (2, 0.7), (3, 0.5), (5, 0.25)))
    rush = moving_air("swordhand_loose", t, 380.0, 9000.0, np.exp(-t * 6.0)) * np.exp(-t * 7.0)
    return twang * 0.8 + rush * 0.8 + sweep(t, 190.0, 50.0, 22.0) * np.exp(-t * 14.0)


def swordhand_catch():
    """Two palms on an edge, and the edge ringing between them until it is still."""
    t = seconds(1.3)
    slap = air("swordhand_catch", t, 240.0, 5200.0)
    slap = slap / np.abs(slap).max() * np.exp(-t * 42.0)
    held = np.exp(-t * 3.2) * np.where(t < 0.4, 1.0, np.exp(-np.maximum(t - 0.4, 0.0) * 14.0))
    shake = 1.0 + 0.5 * np.sin(2 * np.pi * np.cumsum(24.0 - 14.0 * np.clip(t / 0.4, 0, 1)) / RATE)
    u = np.maximum(t - 0.4, 0.0)
    return slap * 1.1 + rung(t, 1396.9, STEEL, 3.0) * held * shake * 0.55 + sweep(t, 150.0, 60.0, 24.0) * np.exp(-t * 18.0) * 0.9 + sweep(u, 120.0, 45.0, 12.0) * np.exp(-u * 9.0) * (t >= 0.4) * 0.7


def swordhand_host():
    """A dozen blades leave their places, one after another."""
    t = seconds(1.2)
    r = rng("swordhand_host")
    out = np.zeros(len(t))
    for i in range(9):
        at = 0.04 * i + 0.02 * r.random()
        u = np.maximum(t - at, 0.0)
        on = (t >= at).astype(float)
        scrape = moving_air("swordhand_host/%d" % i, t, 1800.0, 11000.0, np.clip(u / 0.12, 0, 1)) * np.minimum(u / 0.02, 1.0) * np.exp(-np.maximum(u - 0.09, 0.0) * 40.0) * on
        out += scrape * 0.4 + rung(np.maximum(u - 0.1, 0.0), 1500.0 * r.uniform(0.9, 1.35), STEEL, 7.0) * (u >= 0.1) * 0.13
    return out


def swordhand_unison():
    """All of them at once, from every side."""
    t = seconds(1.0)
    r = rng("swordhand_unison")
    out = np.zeros(len(t))
    for i in range(6):
        at = 0.06 + 0.012 * r.random()
        bell = np.exp(-((t - at) / 0.032) ** 2)
        out += moving_air("swordhand_unison/%d" % i, t, 500.0 + 120.0 * i, 9000.0, np.clip(t / 0.1, 0, 1)) * bell * 0.5
        u = np.maximum(t - at - 0.02, 0.0)
        out += rung(u, 1760.0 * r.uniform(0.85, 1.3), STEEL, 6.0) * (u > 0) * 0.16
    u = np.maximum(t - 0.07, 0.0)
    return out + sweep(u, 160.0, 48.0, 16.0) * np.exp(-u * 11.0) * (t >= 0.07) * 0.9


def swordhand_grow():
    """Blades laid on blades, and a steel string that is longer every time."""
    t = seconds(1.3)
    out = np.zeros(len(t))
    for i in range(5):
        at = 0.11 * i
        u = np.maximum(t - at, 0.0)
        on = (t >= at).astype(float)
        out += moving_air("swordhand_grow/%d" % i, t, 1500.0, 10500.0, np.clip(u / 0.1, 0, 1)) * np.minimum(u / 0.02, 1.0) * np.exp(-u * 16.0) * on * 0.3
        out += rung(u, 1320.0 * 0.82 ** i, STEEL, 4.0) * on * 0.16
    hum = np.sin(2 * np.pi * np.cumsum(110.0 - 40.0 * np.clip(t / 1.2, 0, 1)) / RATE) * np.minimum(t / 0.5, 1.0) * np.exp(-np.maximum(t - 0.9, 0.0) * 8.0)
    return out + hum * 0.4


def swordhand_fall():
    """A tower of steel coming down: the air under it, from low to all there is."""
    t = seconds(1.5)
    come = np.clip(t / 0.62, 0.0, 1.0)
    rush = moving_air("swordhand_fall", t, 90.0, 5200.0, come ** 1.5) * come ** 2.0 * np.where(t < 0.64, 1.0, np.exp(-(t - 0.64) * 9.0))
    hum = np.sin(2 * np.pi * np.cumsum(38.0 + 46.0 * come ** 2) / RATE) * come * np.where(t < 0.64, 1.0, np.exp(-(t - 0.64) * 7.0))
    return rush * 1.0 + hum * 0.8 + rung(t, 392.0, STEEL, 2.4) * np.minimum(t / 0.2, 1.0) * 0.12


def swordhand_sunder():
    """The land is cut: one crack, the weight of it, the rift running away, and the ring of the blade."""
    t = seconds(3.6)
    crack = air("swordhand_sunder", t, 900.0, 13000.0)
    crack = crack / np.abs(crack).max() * np.exp(-t * 34.0)
    boom = sweep(t, 105.0, 24.0, 6.0) * np.exp(-t * 1.9)
    run = moving_air("swordhand_sunder/run", t, 70.0, 2600.0, np.exp(-t * 2.2)) * np.minimum(t / 0.04, 1.0) * np.exp(-t * 2.0)
    stones = grains("swordhand_sunder/stones", t, 26, 240.0, 3600.0, 34.0, lambda u: (1.0 - u) ** 1.4)
    return crack * 1.4 + boom * 1.3 + run * 0.9 + stones * 0.5 + rung(t, 523.0, STEEL, 1.5) * 0.3


def swordhand_shut():
    """What was parted comes together: a breath drawn in, and one knock."""
    t = seconds(0.9)
    come = np.clip(t / 0.2, 0, 1)
    breath = moving_air("swordhand_shut", t, 300.0, 7000.0, come) * come ** 3 * (t < 0.2)
    u = np.maximum(t - 0.2, 0.0)
    on = (t >= 0.2).astype(float)
    knock = air("swordhand_shut/knock", t, 120.0, 3000.0)
    knock = knock / np.abs(knock).max() * np.exp(-u * 55.0) * on
    return breath * 0.8 + knock * 1.2 + sweep(u, 170.0, 40.0, 20.0) * np.exp(-u * 8.0) * on * 1.2 + rung(u, 784.0, STEEL, 6.0) * on * 0.1


def swordhand_pull():
    """Out of a body: it does not want to come, and then it does."""
    t = seconds(1.1)
    strain = np.clip(t / 0.5, 0, 1)
    wet = moving_air("swordhand_pull", t, 160.0, 2600.0, strain * 0.6) * np.minimum(t / 0.06, 1.0) * np.where(t < 0.52, 0.35 + 0.65 * strain, np.exp(-(t - 0.52) * 30.0))
    wet *= 0.6 + 0.4 * np.sign(np.sin(2 * np.pi * np.cumsum(22.0 + 50.0 * strain) / RATE))
    u = np.maximum(t - 0.5, 0.0)
    on = (t >= 0.5).astype(float)
    free = moving_air("swordhand_pull/free", t, 1600.0, 12000.0, np.clip(u / 0.1, 0, 1)) * np.exp(-u * 18.0) * on
    return wet * 0.8 + free * 0.7 + rung(u, 1174.7, STEEL, 4.0) * on * 0.36


def swordhand_make():
    """Ground pressed long: stones giving, and the last of them a stroke."""
    t = seconds(1.25)
    press = grains("swordhand_make", t, 16, 200.0, 3200.0, 42.0, lambda u: 0.35 + 0.65 * u)
    grind = moving_air("swordhand_make/grind", t, 90.0, 1500.0, np.clip(t / 0.9, 0, 1)) * np.minimum(t / 0.1, 1.0) * np.where(t < 0.95, 1.0, np.exp(-(t - 0.95) * 22.0))
    u = np.maximum(t - 0.93, 0.0)
    on = (t >= 0.93).astype(float)
    return press * 0.7 + grind * 0.5 + sweep(u, 190.0, 60.0, 18.0) * np.exp(-u * 10.0) * on + rung(u, 330.0, STEEL, 9.0) * on * 0.35


def blades_in(name, count, spread, low, high, length):
    t = seconds(length)
    r = rng(name)
    out = np.zeros(len(t))
    for i in range(count):
        at = 0.01 + spread * i / count + 0.008 * r.random()
        u = np.maximum(t - at, 0.0)
        on = (t >= at).astype(float)
        hit = air("%s/%d" % (name, i), t, low, high)
        out += hit / np.abs(hit).max() * np.exp(-u * 48.0) * on * 0.55
        out += sweep(u, 210.0 * r.uniform(0.8, 1.2), 70.0, 26.0) * np.exp(-u * 20.0) * on * 0.4
        out += rung(u, 1250.0 * r.uniform(0.85, 1.3), STEEL, 9.0) * on * 0.1
    return t, out


def swordhand_pin():
    """A dozen of them, all the way in, one after another and nearly at once."""
    t, out = blades_in("swordhand_pin", 9, 0.16, 300.0, 5200.0, 0.8)
    return out


def swordhand_unpin():
    """All of them out again."""
    t, out = blades_in("swordhand_unpin", 7, 0.1, 900.0, 11000.0, 0.8)
    return out * 0.6 + moving_air("swordhand_unpin/air", t, 1200.0, 11000.0, np.clip(t / 0.2, 0, 1)) * np.exp(-t * 7.0) * 0.5


def swordhand_sheathe():
    """Into a scabbard there is none of, and slowly: a scrape that comes down."""
    t = seconds(0.95)
    come = np.clip(t / 0.8, 0, 1)
    scrape = moving_air("swordhand_sheathe", t, 900.0, 10500.0, 1.0 - 0.75 * come) * np.minimum(t / 0.12, 1.0) * np.where(t < 0.82, 1.0, np.exp(-(t - 0.82) * 40.0))
    grain = 0.75 + 0.25 * np.sin(2 * np.pi * np.cumsum(210.0 - 130.0 * come) / RATE)
    return scrape * grain * 0.5 + rung(t, 1760.0, STEEL, 2.2) * 0.1 * (1.0 - come)


def swordhand_home():
    """The guard, against the mouth of it. Nothing else in the world makes a sound."""
    t = seconds(1.1)
    tick = air("swordhand_home", t, 1500.0, 9000.0)
    tick = tick / np.abs(tick).max() * np.exp(-t * 150.0)
    u = np.maximum(t - 0.028, 0.0)
    second = air("swordhand_home/second", t, 700.0, 5200.0)
    second = second / np.abs(second).max() * np.exp(-u * 130.0) * (t >= 0.028)
    return tick + second * 0.8 + sweep(t, 420.0, 190.0, 40.0) * np.exp(-t * 34.0) * 0.7 + rung(t, 2637.0, STEEL, 3.6) * 0.22


def swordhand_twist():
    """The blade turned in what is on it: steel grinding round inside something wet, and creaking as it goes."""
    t = seconds(0.6)
    turn = np.clip(t / 0.5, 0, 1)
    tail = np.where(t < 0.46, 1.0, np.exp(-(t - 0.46) * 26.0))
    creak = sweep(t, 190.0, 92.0, 4.0) * (0.55 + 0.45 * np.sin(2 * np.pi * np.cumsum(34.0 + 34.0 * turn) / RATE)) * np.minimum(t / 0.05, 1.0) * tail
    grind = moving_air("swordhand_twist", t, 450.0, 4200.0, 0.5 + 0.4 * turn) * np.minimum(t / 0.08, 1.0) * tail
    wet = moving_air("swordhand_twist/wet", t, 160.0, 1400.0, 0.3 * turn) * (0.5 + 0.5 * np.sin(2 * np.pi * np.cumsum(11.0 + 9.0 * turn) / RATE) ** 2) * tail
    return creak * 0.55 + grind * 0.3 + wet * 0.35 + rung(t, 1320.0, STEEL, 3.0) * 0.05


def puppet_flick():
    """A finger goes, and a line pays out behind what it threw."""
    t = seconds(0.55)
    click = air("puppet_flick", t, 1400.0, 9000.0)
    click = click / np.abs(click).max() * np.exp(-t * 120.0)
    knock = sweep(t, 620.0, 260.0, 60.0) * np.exp(-t * 46.0)
    whip = moving_air("puppet_flick/line", t, 900.0, 9000.0, np.exp(-t * 5.0)) * np.minimum(t / 0.03, 1.0) * np.exp(-t * 8.5)
    zing = sweep(t, 1500.0, 2900.0, 7.0) * np.minimum(t / 0.05, 1.0) * np.exp(-t * 11.0)
    return click * 0.7 + knock * 0.7 + whip * 0.75 + zing * 0.12


def puppet_hook():
    """It is in: a small dull bite, and the line comes tight after it."""
    t = seconds(0.8)
    bite = air("puppet_hook", t, 300.0, 4200.0)
    bite = bite / np.abs(bite).max() * np.exp(-t * 70.0)
    thud = sweep(t, 210.0, 80.0, 24.0) * np.exp(-t * 26.0)
    u = np.maximum(t - 0.07, 0.0)
    twang = sweep(u, 340.0, 392.0, 30.0) * np.exp(-u * 8.0) + 0.5 * sweep(u, 682.0, 784.0, 30.0) * np.exp(-u * 11.0)
    return bite * 0.9 + thud * 0.9 + twang * (t >= 0.07) * np.minimum(u / 0.01, 1.0) * 0.4


def puppet_reel():
    """Wood on wood, hand over hand: three knocks of a ratchet and the line dragged through."""
    t = seconds(0.6)
    out = np.zeros(len(t))
    for i, at in enumerate((0.0, 0.11, 0.21, 0.30)):
        u = np.maximum(t - at, 0.0)
        tick = air("puppet_reel/%d" % i, t, 700.0, 5200.0)
        out += tick / np.abs(tick).max() * np.exp(-u * 110.0) * (t >= at) * (0.8 - 0.1 * i)
        out += sweep(u, 420.0 + 40.0 * i, 300.0, 40.0) * np.exp(-u * 60.0) * (t >= at) * 0.6
    drag = moving_air("puppet_reel/drag", t, 600.0, 4200.0, 0.4 + 0.4 * np.sin(t * 60.0)) * np.sin(np.pi * np.clip(t / 0.5, 0, 1))
    return out + drag * 0.35


def puppet_strain():
    """One comes tight: a wound string, a little sharp, with the wood it is on creaking under it."""
    t = seconds(1.5)
    out = np.zeros(len(t))
    for k, loud in ((1, 1.0), (2, 0.55), (3, 0.4), (4.02, 0.22), (5.05, 0.14), (6.1, 0.09)):
        phase = 2 * np.pi * np.cumsum(196.0 * k * (1.0 + 0.012 * np.exp(-t * 14.0))) * (t[1] - t[0])
        out += loud * np.sin(phase) * np.exp(-t * (2.2 + 1.1 * k))
    creak = air("puppet_strain", t, 260.0, 1500.0)
    creak = creak / np.abs(creak).max() * (0.5 + 0.5 * np.sign(np.sin(2 * np.pi * (38.0 * t - 11.0 * t * t)))) * np.exp(-t * 7.0)
    pluck = air("puppet_strain/pluck", t, 1500.0, 8000.0)
    return out * 0.6 + creak * 0.35 + pluck / np.abs(pluck).max() * np.exp(-t * 130.0) * 0.4


def puppet_wire():
    """Something goes through a wire: a thin hiss, a wet or a dry part of nothing much, and the wire singing after."""
    t = seconds(1.5)
    hiss = air("puppet_wire", t, 3200.0, 14000.0)
    hiss = hiss / np.abs(hiss).max() * np.minimum(t / 0.012, 1.0) * np.exp(-t * 24.0)
    slip = moving_air("puppet_wire/slip", t, 500.0, 5200.0, np.exp(-t * 16.0)) * np.exp(-t * 15.0)
    sing = np.zeros(len(t))
    for k, loud in ((1, 1.0), (2.01, 0.6), (3.03, 0.5), (4.07, 0.3)):
        sing += loud * np.sin(2 * np.pi * 587.33 * k * t * (1.0 + 0.004 * np.exp(-t * 9.0))) * np.exp(-t * (3.0 + k))
    return hiss * 0.8 + slip * 0.6 + sing * np.minimum(t / 0.02, 1.0) * 0.28


def puppet_snap():
    """A string is cut: a crack, and both ends of it lashing back."""
    t = seconds(1.0)
    crack = air("puppet_snap", t, 1300.0, 12000.0)
    crack = crack / np.abs(crack).max() * np.exp(-t * 60.0)
    low = sweep(t, 520.0, 120.0, 20.0) * np.exp(-t * 20.0)
    out = crack + low * 0.7
    for i, at in enumerate((0.05, 0.13)):
        u = np.maximum(t - at, 0.0)
        lash = moving_air("puppet_snap/%d" % i, t, 700.0, 8000.0, np.exp(-u * 8.0)) * np.minimum(u / 0.03, 1.0) * np.exp(-u * 12.0) * (t >= at)
        out += lash * (0.6 - 0.2 * i) + sweep(u, 300.0, 90.0, 12.0) * np.exp(-u * 10.0) * (t >= at) * 0.16
    return out


def pair_found():
    """Two things that are one: a fifth, the upper note a moment late, and a hand's breath under them."""
    t = seconds(2.4)
    out = np.zeros(len(t))
    for at, pitch, loud in ((0.0, 293.66, 1.0), (0.24, 440.0, 0.9), (0.52, 587.33, 0.55)):
        u = np.maximum(t - at, 0.0)
        on = (t >= at).astype(float)
        out += loud * on * np.minimum(u / 0.01, 1.0) * sum(a * np.sin(2 * np.pi * pitch * k * u) * np.exp(-u * d)
                                                          for k, a, d in ((1.0, 1.0, 2.0), (2.0, 0.4, 3.0), (3.01, 0.2, 4.6), (5.4, 0.07, 8.0)))
    breath = air("pair_found", t, 260.0, 2400.0)
    return out * 0.6 + breath / np.abs(breath).max() * np.sin(np.pi * np.clip(t / 1.6, 0, 1)) ** 2 * 0.12


def write(name, wave):
    fade = int(RATE * FADE_MS / 1000.0)
    wave = wave.copy()
    wave[:64] *= np.linspace(0.0, 1.0, 64)
    wave[-fade:] *= np.linspace(1.0, 0.0, fade)
    wave = np.tanh(wave / np.abs(wave).max() * 1.4)
    wave = wave / np.abs(wave).max() * PEAK
    path = os.path.join(OUT, name + ".ogg")
    sf.write(path, wave.astype(np.float32), RATE, format="OGG", subtype="VORBIS")
    print("%-8s %.2fs %6d bytes" % (name, len(wave) / RATE, os.path.getsize(path)))


def main():
    os.makedirs(OUT, exist_ok=True)
    for make in (grab, throw, clench, clap, impact, crunch, rip, snap, flick, squish, click,
                 rend_crack, rend_shatter, rend_tear, rend_strain, rend_open, rend_pass, rend_shut,
                 reap_reach, reap_pull, reap_strain, reap_snap, reap_home, reap_leave, reap_animate, reap_exchange, reap_spare,
                 resound_snap, resound_burst, resound_clap, resound_thunder, resound_bounce, resound_break, resound_parry,
                 resound_fork, resound_ring, resound_beat, resound_shatter,
                 swordhand_draw, swordhand_light, swordhand_heavy, swordhand_thrust, swordhand_part, swordhand_string, swordhand_loose,
                 swordhand_catch, swordhand_host, swordhand_unison,
                 swordhand_grow, swordhand_fall, swordhand_sunder, swordhand_shut, swordhand_pull, swordhand_make, swordhand_pin, swordhand_unpin,
                 swordhand_sheathe, swordhand_home, swordhand_twist,
                 puppet_flick, puppet_hook, puppet_reel, puppet_strain, puppet_wire, puppet_snap, pair_found):
        write(make.__name__, make())


if __name__ == "__main__":
    main()
