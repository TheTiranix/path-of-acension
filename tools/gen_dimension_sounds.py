"""Genera los sonidos del Infierno, del Cielo y de las cuatro dimensiones sin fin. Todo se sintetiza por codigo (voces por formantes, ruido filtrado, campanas), sin muestras de nadie.

Requiere `pip install soundfile scipy`. Uso:  python tools/gen_dimension_sounds.py [nombre...]
Salida: src/main/resources/assets/tcorigenes/sounds/dim/*.ogg
"""
import os
import sys

import numpy as np
import soundfile as sf
from scipy.signal import butter, fftconvolve, sosfilt

FS = 32000
OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources", "assets", "tcorigenes", "sounds", "dim")
VOWELS = {"a": (730, 1090, 2440, 3400), "o": (570, 840, 2410, 3300), "u": (310, 870, 2240, 3200), "e": (530, 1840, 2480, 3500), "i": (280, 2200, 2900, 3600), "m": (250, 900, 2100, 3100)}
rng = np.random.default_rng(666)


def t_of(seconds):
    return np.arange(int(seconds * FS)) / FS


def curve(points, n):
    """points: [(0..1, valor)...] con pasos suaves."""
    xs, ys = zip(*points)
    u = np.linspace(0, 1, n)
    i = np.clip(np.searchsorted(xs, u, side="right") - 1, 0, len(xs) - 2)
    xs, ys = np.array(xs, float), np.array(ys, float)
    k = (u - xs[i]) / (xs[i + 1] - xs[i])
    k = k * k * (3 - 2 * k)
    return ys[i] + (ys[i + 1] - ys[i]) * k


def slow(n, hz):
    """Ruido lento entre -1 y 1."""
    m = max(4, int(n / FS * hz) + 3)
    return np.interp(np.linspace(0, m - 1, n), np.arange(m), rng.uniform(-1, 1, m))


def band(x, lo, hi, order=2):
    return sosfilt(butter(order, [lo, hi], btype="bandpass", fs=FS, output="sos"), x)


def low(x, hz, order=2):
    return sosfilt(butter(order, hz, btype="lowpass", fs=FS, output="sos"), x)


def voice(seconds, f0, vowels, env, breath=0.05, rough=0.0, vibrato=0.02, tilt=1.1, throat=1.0):
    """Una garganta: armonicos de f0 que pasan por los formantes. f0 y env son curvas; vowels es [(0..1, letra)...]; throat < 1 es un cuerpo mas grande."""
    n = int(seconds * FS)
    t = np.arange(n) / FS
    pitch = curve(f0, n) * (1 + vibrato * np.sin(2 * np.pi * (5.2 + 0.6 * slow(n, 1)) * t) + 0.012 * slow(n, 14) + rough * 0.05 * slow(n, 60))
    phase = 2 * np.pi * np.cumsum(pitch) / FS
    m = n // 128 + 2  # el filtro cambia despacio: alcanza con calcularlo cada tanto
    grid, slowly = np.linspace(0, n - 1, m), np.arange(n)
    formants = [curve([(u, VOWELS[v][k] * throat) for u, v in vowels], m) for k in range(4)]
    coarse = np.interp(grid, slowly, pitch)
    widths, gains = (90, 110, 160, 240), (1.0, 0.62, 0.30, 0.14)
    turn = np.exp(1j * phase)
    spin, out = np.ones(n, complex), np.zeros(n)
    for k in range(1, int(min(60, 5200 / pitch.min())) + 1):
        spin *= turn
        f = coarse * k
        gain = sum(g / (1 + ((f - c) / (w * 1.4)) ** 2) for c, w, g in zip(formants, widths, gains)) + 0.015
        out += (spin * np.exp(0.7j * k * k)).imag * np.interp(slowly, grid, np.where(f < 6500, gain, 0)) / k ** (tilt - 0.4)
    air = rng.normal(0, 1, n)
    out = out / (np.abs(out).max() + 1e-9) + breath * (band(air, 500, 1300) * 2 + band(air, 1900, 4200))
    if rough:
        out *= 1 - rough * 0.5 * (1 + np.sign(np.sin(phase / 2 + slow(n, 20)))) * 0.6
        out = np.tanh(out * (1 + 3 * rough))
    return out * curve(env, n)


def room(seconds, dark, seed):
    """Respuesta de un lugar enorme, en estereo."""
    r = np.random.default_rng(seed)
    n = int(seconds * FS)
    decay = np.exp(-np.linspace(0, 6.5, n))[:, None] * np.minimum(1, np.linspace(0, 40, n))[:, None]
    h = r.normal(0, 1, (n, 2)) * decay
    h = np.stack([low(h[:, 0], dark), low(h[:, 1], dark)], axis=1)
    return h / np.sqrt((h ** 2).sum(axis=0))


def far(x, seconds=4.0, dark=1800, wet=1.0, dry=0.0, pan=0.0, seed=1):
    """La voz perdida en el lugar: casi todo eco."""
    x = np.concatenate([x, np.zeros(int(seconds * FS))])
    h = room(seconds, dark, seed)
    side = np.array([1 - max(0, pan), 1 + min(0, pan)])
    y = np.stack([fftconvolve(x, h[:, i])[:len(x)] for i in range(2)], axis=1) * wet * side
    return y + dry * x[:, None] * side


def fit(x, peak=0.8):
    return x / (np.abs(x).max() + 1e-9) * peak


def level(x, rms_db):
    """Volumen parejo de los fondos, con un techo suave."""
    x = x / np.sqrt((x ** 2).mean()) * 10 ** (rms_db / 20)
    return np.tanh(x * 1.1) / 1.1


def loop(x, fade=4.0):
    f = int(fade * FS)
    ramp = np.sin(np.linspace(0, np.pi / 2, f))[:, None]
    y = x[:-f].copy()
    y[:f] = y[:f] * ramp + x[-f:] * ramp[::-1]
    return y


def place(bed, sound, at, gain):
    i = int(at * FS)
    m = min(len(sound), len(bed) - i)
    if m > 0:
        bed[i:i + m] += sound[:m] * gain


# ------------------------------------------------------------------ gargantas

def moan(kind=0):
    s = 2.4 + 1.6 * rng.random()
    b = rng.uniform(105, 175) * (1.75 if kind % 2 else 1)
    return voice(s, [(0, b), (0.25, b * 1.18), (0.6, b * 1.05), (1, b * 0.72)], [(0, "m"), (0.2, "o"), (0.55, "a"), (1, "u")], [(0, 0), (0.18, 0.8), (0.5, 1), (1, 0)], breath=0.10, vibrato=0.025)


def wail(kind=0):
    s = 3.2 + 1.8 * rng.random()
    b = rng.uniform(260, 330) * (1.4 if kind % 2 else 1)
    return voice(s, [(0, b), (0.22, b * 1.55), (0.5, b * 1.42), (0.8, b * 1.05), (1, b * 0.7)], [(0, "u"), (0.25, "a"), (0.7, "o"), (1, "u")], [(0, 0), (0.2, 1), (0.6, 0.8), (1, 0)], breath=0.07, vibrato=0.035)


def scream(kind=0):
    s = 1.5 + 0.9 * rng.random()
    b = rng.uniform(420, 560) * (1.4 if kind % 2 else 1)
    return voice(s, [(0, b * 0.8), (0.12, b * 1.45), (0.6, b * 1.35), (1, b * 0.7)], [(0, "e"), (0.15, "a"), (1, "a")], [(0, 0), (0.06, 1), (0.7, 0.85), (1, 0)], breath=0.22, rough=0.55, vibrato=0.015, tilt=0.8)


def sob():
    parts = []
    b = rng.uniform(210, 300)
    for i in range(4):
        d = rng.uniform(0.22, 0.42)
        parts += [voice(d, [(0, b * 1.25), (1, b * (0.92 - 0.05 * i))], [(0, "a"), (1, "u")], [(0, 0), (0.12, 1), (1, 0)], breath=0.35, vibrato=0.05), np.zeros(int(FS * rng.uniform(0.07, 0.2)))]
    air = band(rng.normal(0, 1, int(FS * 0.55)), 900, 3800) * curve([(0, 0), (0.6, 0.5), (1, 0)], int(FS * 0.55))
    return np.concatenate(parts + [air])


def beast(seconds, base, shape=((0, 0), (0.1, 1), (0.6, 0.8), (1, 0)), vowels=((0, "o"), (0.4, "a"), (1, "u"))):
    a = voice(seconds, [(0, base), (0.3, base * 1.3), (1, base * 0.75)], list(vowels), list(shape), breath=0.07, rough=0.9, vibrato=0.0, tilt=0.7, throat=0.68)
    b = voice(seconds, [(0, base * 0.5), (0.3, base * 0.66), (1, base * 0.4)], list(vowels), list(shape), breath=0.04, rough=0.8, vibrato=0.0, tilt=0.7, throat=0.6)
    return low(a + 0.9 * b, 5200)


def laugh(base, count):
    out = []
    for i in range(count):
        d = 0.17 + 0.03 * rng.random()
        out += [voice(d, [(0, base * (1.25 - 0.05 * i)), (1, base * (0.9 - 0.05 * i))], [(0, "a"), (1, "o")], [(0, 0), (0.15, 1), (1, 0)], breath=0.3, rough=0.5, tilt=0.8, throat=0.78), np.zeros(int(FS * 0.07))]
    return np.concatenate(out)


# ------------------------------------------------------------------ cosas

def clank(pitch=1.0, seconds=0.5):
    t = t_of(seconds)
    y = sum(np.sin(2 * np.pi * f * pitch * rng.uniform(0.98, 1.02) * t + rng.uniform(0, 6)) * np.exp(-t * d) for f, d in ((1130, 16), (1870, 20), (2690, 26), (3510, 34), (4730, 44)))
    y[:200] += rng.normal(0, 1.5, 200)
    return y


def chain(links=11):
    y = np.zeros(int(FS * 2.6))
    at = 0.0
    for _ in range(links):
        place(y, clank(rng.uniform(0.8, 1.25), 0.4), at, rng.uniform(0.3, 1))
        at += rng.uniform(0.05, 0.28)
    return y


def boom(seconds=5):
    t = t_of(seconds)
    y = np.sin(2 * np.pi * np.cumsum(34 + 30 * np.exp(-t * 6)) / FS) * np.exp(-t * 1.1) + 0.5 * low(rng.normal(0, 1, len(t)), 90) * np.exp(-t * 1.3) * 5
    return y * np.minimum(1, t * 30)


def bell(f, seconds=7):
    t = t_of(seconds)
    return sum(a * np.sin(2 * np.pi * f * r * t) * np.exp(-t * d) for r, a, d in ((0.5, 0.7, 0.5), (1, 1, 0.7), (1.19, 0.55, 0.9), (1.5, 0.4, 1.1), (2.0, 0.6, 1.3), (2.52, 0.25, 2), (3.0, 0.2, 2.6), (4.1, 0.12, 4))) * np.minimum(1, t * 400)


def wind(n, lo, hi, gusts=0.25, seed=0):
    out = []
    for _ in range(2):
        x = rng.normal(0, 1, n)
        a, b = band(x, lo, (lo + hi) / 2), band(x, (lo + hi) / 2, hi)
        g = slow(n, gusts)
        out.append(a * (0.75 + 0.35 * g) + b * (0.35 + 0.35 * slow(n, gusts)) * np.clip(0.6 + 0.6 * g, 0.05, 2))
    return np.stack(out, axis=1)


def drone(n, freqs, wobble=0.004):
    t = np.arange(n) / FS
    out = np.zeros((n, 2))
    for f, a in freqs:
        for side in range(2):
            for k in range(1, 5):
                out[:, side] += a / k ** 1.5 * np.sin(2 * np.pi * np.cumsum(f * k * (1 + wobble * slow(n, 0.3))) / FS + rng.uniform(0, 6)) * (0.75 + 0.25 * slow(n, 0.2))
    return out


def crackle(n, rate, lo, hi):
    y = np.zeros(n + FS)
    for _ in range(int(n / FS * rate)):
        i, ln = rng.integers(0, n), int(rng.integers(60, 700))
        y[i:i + ln] += rng.normal(0, 1, ln) * np.exp(-np.linspace(0, 6, ln)) * rng.uniform(0.2, 1) ** 2
    return band(y[:n], lo, hi)


def unison(x):
    return x / (np.sqrt((x ** 2).mean()) + 1e-9)


# ------------------------------------------------------------------ fondos

def hell_loop():
    s = 48
    n = (s + 4) * FS
    bed = unison(drone(n, ((36.7, 1), (55.0, 0.7), (58.3, 0.45), (87.3, 0.4), (110.0, 0.35), (116.5, 0.2)))) * 0.42 + unison(wind(n, 130, 760, 0.3)) * 0.55
    crowd = np.zeros((n, 2))
    for i in range(34):  # la multitud, muy lejos
        v = (moan, wail, moan, moan)[i % 4](i)
        place(crowd, far(fit(v, 1), 5, 1300, pan=rng.uniform(-0.8, 0.8), seed=i), rng.uniform(0, s - 1), rng.uniform(0.35, 1))
    bed += unison(crowd) * 0.9
    for at in (9, 27, 41):
        place(bed, far(boom(), 5, 260, seed=90 + at), at, 1.5)
    return level(loop(bed), -19)


def flesh_loop():
    s = 32
    n = (s + 4) * FS
    bed = unison(drone(n, ((41.2, 1), (61.7, 0.6)))) * 0.5 + unison(wind(n, 60, 260, 0.4)) * 0.3
    beat = np.zeros(n)
    t = t_of(0.5)
    thump = np.sin(2 * np.pi * np.cumsum(46 + 46 * np.exp(-t * 22)) / FS) * np.exp(-t * 9) * np.minimum(1, t * 90)
    for k in range(int((s + 4) / 1.6)):  # un corazon enorme y lento
        place(beat, thump, k * 1.6, 1.0)
        place(beat, thump, k * 1.6 + 0.36, 0.62)
    bed += far(beat, 1.6, 420, wet=0.6, dry=0.9)[:n] * 2.6
    wet = np.stack([band(rng.normal(0, 1, n), 180, 900) * np.clip(slow(n, 5), 0, 1) ** 3 for _ in range(2)], axis=1)
    return level(loop(bed + unison(wet) * 0.2), -19)


def frost_loop():
    s = 40
    n = (s + 4) * FS
    bed = unison(wind(n, 300, 1500, 0.35)) * 0.8 + unison(wind(n, 90, 320, 0.2)) * 0.5
    t = np.arange(n) / FS
    whistle = np.stack([band(rng.normal(0, 1, n), 860 + 60 * i, 940 + 60 * i) * np.clip(slow(n, 0.4), 0, 1) ** 2 for i in range(2)], axis=1)
    bed += unison(whistle) * 0.35
    for i in range(9):  # crujidos del hielo
        crack = band(rng.normal(0, 1, FS), 200, 2600) * np.exp(-t[:FS] * 14) + np.sin(2 * np.pi * np.cumsum(1500 * np.exp(-t[:FS] * 9) + 160) / FS) * np.exp(-t[:FS] * 7)
        place(bed, far(fit(crack, 1), 3, 2600, seed=200 + i, pan=rng.uniform(-0.7, 0.7)), rng.uniform(0, s), 0.9)
    for i in range(7):
        place(bed, far(fit(moan(i), 1), 5, 1100, seed=220 + i, pan=rng.uniform(-0.7, 0.7)), rng.uniform(0, s), 0.8)
    return level(loop(bed), -21)


def fire_loop():
    s = 32
    n = (s + 4) * FS
    bed = unison(wind(n, 50, 380, 1.2)) * 0.8 + unison(wind(n, 400, 1800, 1.6)) * 0.22 + unison(drone(n, ((32.7, 1), (49, 0.6)))) * 0.4
    bed += np.stack([unison(crackle(n, 28, 700, 6000)) * 0.24 for _ in range(2)], axis=1)
    for _ in range(46):  # burbujas de lava
        d = rng.uniform(0.09, 0.24)
        t = t_of(d)
        b = np.sin(2 * np.pi * np.cumsum(rng.uniform(70, 160) * (1 + 1.6 * t / d)) / FS) * np.sin(np.pi * t / d)
        place(bed, np.outer(b, [rng.uniform(0.4, 1), rng.uniform(0.4, 1)]), rng.uniform(0, s + 3), 1.3)
    return level(loop(bed), -19)


def choir(n, chords, vowel, seconds, detune=0.006):
    """Coro: cada nota la cantan varias gargantas."""
    out = np.zeros((n, 2))
    for k in range(int(np.ceil(n / FS / seconds)) + 1):
        for i, f in enumerate(chords[k % len(chords)]):
            for side in range(2):
                d = seconds + 3.5
                g = f * (1 + detune * rng.uniform(-1, 1))
                v = voice(d, [(0, g), (0.5, g * 1.002), (1, g)], [(0, "u"), (0.35, vowel), (1, "u")], [(0, 0), (0.33, 1), (0.66, 1), (1, 0)], breath=0.035, vibrato=0.009, tilt=1.35)
                at = k * seconds - 1.7 + rng.uniform(-0.3, 0.3)
                w = np.outer(v, [1, 0.35] if side else [0.35, 1]) * (0.9 if i else 1.1)
                if at < 0:
                    w = w[int(-at * FS):]
                    at = 0
                place(out, w, at, 1)
    return out


NOTE = {"D2": 73.4, "A2": 110.0, "B2": 123.5, "D3": 146.8, "E3": 164.8, "F3": 174.6, "F#3": 185.0, "G3": 196.0, "A3": 220.0, "Bb3": 233.1, "B3": 246.9, "C#4": 277.2, "D4": 293.7, "E4": 329.6, "F4": 349.2, "F#4": 370.0, "A4": 440.0, "B4": 493.9, "C#5": 554.4, "D5": 587.3, "G2": 98.0, "Bb2": 116.5}


def chord(*names):
    return [NOTE[k] for k in names]


def heaven_loop():
    s = 48
    n = (s + 4) * FS
    song = choir(n, [chord("D3", "A3", "D4", "F#4", "A4"), chord("A2", "E3", "C#4", "E4", "A4"), chord("B2", "F#3", "B3", "D4", "F#4"), chord("G2", "D3", "B3", "D4", "G3")], "a", 12)
    wet = np.stack([fftconvolve(song[:, i], room(6, 3200, 7 + i)[:, i])[:n] for i in range(2)], axis=1)
    bed = unison(wet) * 0.9 + unison(wind(n, 260, 1100, 0.25)) * 0.16
    for i in range(11):  # campanitas
        place(bed, far(bell(rng.choice([587.3, 740.0, 880.0, 1174.7, 1480.0]), 4), 5, 5200, seed=300 + i, pan=rng.uniform(-0.8, 0.8)), rng.uniform(0, s), 0.30)
    return level(loop(bed), -21)


def ruins_loop():
    s = 48
    n = (s + 4) * FS
    song = choir(n, [chord("D3", "A3", "D4", "F4"), chord("Bb2", "F3", "Bb3", "D4"), chord("G2", "D3", "Bb3", "D4"), chord("A2", "E3", "A3", "E4")], "o", 12)
    wet = np.stack([fftconvolve(song[:, i], room(7, 1300, 17 + i)[:, i])[:n] for i in range(2)], axis=1)
    bed = unison(wet) * 0.5 + unison(wind(n, 160, 760, 0.3)) * 0.55
    for at, f in ((11, 146.8), (34, 110.0)):
        place(bed, far(bell(f, 8), 7, 1200, seed=int(400 + at), pan=0.4), at, 0.9)
    return level(loop(bed), -21)


def mono(x, peak=0.8):
    return fit(x if x.ndim == 1 else x.mean(axis=1), peak)


def close(x, wet=0.16):
    """Al lado de uno: mono, con apenas un poco de lugar."""
    return mono(far(x, 0.9, 2600, wet=wet, dry=1.0, seed=55))


SOUNDS = {
    "hell_loop": hell_loop, "hell_flesh_loop": flesh_loop, "hell_frost_loop": frost_loop, "hell_fire_loop": fire_loop, "heaven_loop": heaven_loop, "heaven_ruins_loop": ruins_loop,
}
for i in range(4):
    SOUNDS[f"far_wail{i + 1}"] = lambda i=i: fit(far(wail(i), 4.5, 2000, dry=0.12, pan=(-0.6, 0.6, -0.2, 0.3)[i], seed=20 + i), 0.75)
for i in range(3):
    SOUNDS[f"far_scream{i + 1}"] = lambda i=i: fit(far(scream(i), 4.5, 2300, dry=0.1, pan=(0.6, -0.6, 0.1)[i], seed=30 + i), 0.7)
    SOUNDS[f"soul_moan{i + 1}"] = lambda i=i: close(moan(i))
    SOUNDS[f"demon_idle{i + 1}"] = lambda i=i: close(beast(1.5 + 0.4 * i, 62 + 9 * i))
for i in range(2):
    SOUNDS[f"far_chain{i + 1}"] = lambda i=i: fit(far(chain(14), 3.5, 3200, dry=0.1, pan=(0.5, -0.5)[i], seed=40 + i), 0.6)
    SOUNDS[f"far_laugh{i + 1}"] = lambda i=i: fit(far(laugh(105 + 20 * i, 6 + i), 4.5, 1700, dry=0.1, pan=(-0.5, 0.5)[i], seed=45 + i), 0.65)
    SOUNDS[f"soul_sob{i + 1}"] = lambda i=i: close(sob())
    SOUNDS[f"soul_hurt{i + 1}"] = lambda i=i: close(scream(i))
    SOUNDS[f"demon_hurt{i + 1}"] = lambda i=i: close(beast(0.55, 105 + 20 * i, ((0, 0), (0.06, 1), (1, 0)), ((0, "a"), (1, "o"))))
    SOUNDS[f"imp_laugh{i + 1}"] = lambda i=i: close(laugh(390 + 60 * i, 6 + i))
    SOUNDS[f"far_bell{i + 1}"] = lambda i=i: fit(far(bell((196.0, 293.7)[i], 8), 7, 2600, dry=0.12, pan=(-0.4, 0.4)[i], seed=60 + i), 0.55)
    SOUNDS[f"far_choir{i + 1}"] = lambda i=i: fit(far(choir(int(9 * FS), [(chord("D3", "A3", "D4", "F#4", "A4"), chord("G3", "B3", "D4", "F#4", "B4"))[i]], "a", 7).mean(axis=1) * curve([(0, 0), (0.4, 1), (1, 0)], 9 * FS), 6, 3400, seed=70 + i), 0.5)
SOUNDS["demon_death"] = lambda: close(beast(2.4, 96, ((0, 0), (0.05, 1), (0.5, 0.8), (1, 0)), ((0, "a"), (0.5, "a"), (1, "u"))))
SOUNDS["demon_whip"] = lambda: mono(np.concatenate([band(rng.normal(0, 1, int(FS * 0.22)), 500, 3000) * np.linspace(0, 1, int(FS * 0.22)) ** 3 * 0.4, rng.normal(0, 1, int(FS * 0.35)) * np.exp(-np.linspace(0, 26, int(FS * 0.35)))]))
SOUNDS["soul_free"] = lambda: mono(far(voice(2.2, [(0, 330), (0.5, 440), (1, 494)], [(0, "u"), (0.4, "a"), (1, "a")], [(0, 0), (0.3, 1), (1, 0)], breath=0.12), 2.5, 5000, dry=0.4) + 0.25 * far(bell(987.8, 2.2), 2.5, 6000), 0.7)


# ------------------------------------------------------------------ las cuatro dimensiones sin fin

def whale(low_note, seconds=6.0):
    """Un canto de algo muy grande, muy abajo."""
    n = int(seconds * FS)
    f = curve([(0, low_note), (0.25, low_note * 1.5), (0.45, low_note * 1.1), (0.7, low_note * 1.9), (1, low_note * 0.7)], n) * (1 + 0.012 * np.sin(2 * np.pi * 4.3 * np.arange(n) / FS))
    phase = 2 * np.pi * np.cumsum(f) / FS
    return sum(np.sin(phase * k) / k ** 1.4 for k in (1, 2, 3, 5)) * curve([(0, 0), (0.15, 1), (0.7, 0.8), (1, 0)], n)


def arc(seconds=0.5):
    """Un chispazo: zumbido de linea cortado a los saltos."""
    n = int(seconds * FS)
    t = np.arange(n) / FS
    hum = np.sign(np.sin(2 * np.pi * 100 * t)) * 0.5 + np.sin(2 * np.pi * 200 * t) * 0.4
    return band(hum * 0.4 + rng.normal(0, 1, n), 700, 8000) * (np.repeat(rng.random(n // 160 + 1), 160)[:n] > 0.42) * np.exp(-t * 5)


def tidal_loop():
    s = 48
    n = (s + 4) * FS
    bed = unison(drone(n, ((27.5, 1), (41.2, 0.6), (43.7, 0.4), (65.4, 0.25)), 0.008)) * 0.6 + unison(wind(n, 40, 210, 0.15)) * 0.7
    for i in range(5):
        place(bed, far(fit(whale((58, 44, 73, 49, 65)[i], 7), 1), 7, 700, seed=300 + i, pan=rng.uniform(-0.8, 0.8)), 3 + 9 * i + rng.uniform(0, 4), 2.2)
    for _ in range(60):  # burbujas que suben
        d = rng.uniform(0.05, 0.13)
        t = t_of(d)
        place(bed, np.outer(np.sin(2 * np.pi * np.cumsum(rng.uniform(260, 620) * (1 + 1.2 * t / d)) / FS) * np.sin(np.pi * t / d), [rng.uniform(0.2, 1), rng.uniform(0.2, 1)]), rng.uniform(0, s + 3), 0.30)
    return level(loop(bed), -21)


def synthetic_loop():
    s = 40
    n = (s + 4) * FS
    t = np.arange(n) / FS
    hum = np.stack([sum(np.sin(2 * np.pi * 50 * k * t + p * k) / k for k in (1, 2, 3, 4, 6, 9)) * (0.8 + 0.2 * slow(n, 0.5)) for p in (0.0, 0.7)], axis=1)
    bed = unison(hum) * 0.42 + unison(wind(n, 80, 420, 0.3)) * 0.5 + unison(drone(n, ((36.7, 1), (73.4, 0.5), (77.8, 0.3)))) * 0.45
    for i in range(16):
        place(bed, far(fit(arc(rng.uniform(0.2, 0.7)), 1), 2.5, 5200, dry=0.2, seed=320 + i, pan=rng.uniform(-0.9, 0.9)), rng.uniform(0, s), rng.uniform(0.3, 1.0))
    for i in range(10):  # martillazos de una fabrica que sigue
        place(bed, far(clank(0.42, 0.8) + 1.4 * boom(0.8), 5, 1500, seed=340 + i % 2, pan=0.4), i * 4.4, 0.75)
    beeps = np.zeros(n)
    for i in range(22):
        f = (880, 1174.7, 1318.5, 1760)[rng.integers(4)]
        place(beeps, np.sin(2 * np.pi * f * t_of(0.07)) * 0.5, rng.uniform(0, s), rng.uniform(0.2, 0.7))
    bed += far(beeps, 3, 4200, seed=350)[:n] * 0.5
    return level(loop(bed), -21)


def moon_loop():
    s = 48
    n = (s + 4) * FS
    bed = unison(drone(n, ((32.7, 1), (49.0, 0.5), (98.0, 0.12), (123.5, 0.07)), 0.002)) * 0.8 + unison(wind(n, 30, 120, 0.08)) * 0.25
    for i, f in enumerate((523.3, 392.0, 587.3, 440.0)):  # algo que titila, lejisimo
        m = int(8 * FS)
        place(bed, far(np.sin(2 * np.pi * f * np.arange(m) / FS) * curve([(0, 0), (0.5, 1), (1, 0)], m) * 0.5, 8, 3000, seed=360 + i, pan=rng.uniform(-0.6, 0.6)), 2 + 11 * i, 0.30)
    return level(loop(bed), -29)


def ashen_loop():
    s = 40
    n = (s + 4) * FS
    bed = unison(wind(n, 160, 900, 0.3)) * 0.8 + unison(wind(n, 1200, 5200, 0.5)) * 0.30 + unison(drone(n, ((55.0, 1), (82.4, 0.6), (110.0, 0.2)))) * 0.22
    t = np.arange(n) / FS
    sing = sum(np.sin(2 * np.pi * f * t + 3 * slow(n, 0.5)) for f in (92.0, 93.1, 138.4)) * np.clip(slow(n, 0.09), 0, 1) ** 2  # las dunas que cantan
    bed += unison(np.stack([sing, np.roll(sing, 400)], axis=1)) * 0.38
    return level(loop(bed), -21)


SOUNDS.update({"tidal_loop": tidal_loop, "synthetic_loop": synthetic_loop, "moon_loop": moon_loop, "ashen_loop": ashen_loop})
for i in range(3):
    SOUNDS[f"tidal_far{i + 1}"] = lambda i=i: fit(far(whale((36, 52, 82)[i], 8), 8, 900, dry=0.05, pan=(-0.5, 0.5, 0)[i], seed=380 + i), 0.7)
    SOUNDS[f"synthetic_far{i + 1}"] = lambda i=i: fit(far(np.concatenate([arc(0.7), arc(0.5)]) if i < 2 else clank(0.3, 1.4) + 2 * boom(1.4), 4.5, (6000, 3500, 1400)[i], dry=0.15, pan=(-0.6, 0.6, 0.1)[i], seed=390 + i), 0.6)
    SOUNDS[f"ashen_far{i + 1}"] = lambda i=i: fit(far(beast(2.6, 34 + 8 * i) if i < 2 else boom(3), 6, 800, dry=0.05, pan=(0.6, -0.6, 0)[i], seed=400 + i), 0.55)


def rat_eat():
    """Dientes chicos que roen rapido, con algo de saliva y a veces un chillido."""
    n = int(0.34 * FS)
    out = np.zeros(n)
    at = 0.0
    while at < 0.27:
        m = int(rng.uniform(0.012, 0.022) * FS)
        bite = band(rng.normal(0, 1, m), 2200, 7600) * np.exp(-np.arange(m) / FS * 260) + 0.7 * band(rng.normal(0, 1, m), 700, 1900) * np.exp(-np.arange(m) / FS * 150)
        k = int(at * FS)
        out[k:k + m] += bite[:n - k] * rng.uniform(0.6, 1.0)
        at += rng.uniform(0.038, 0.058)
    out += 0.10 * band(rng.normal(0, 1, n), 1500, 4200) * np.clip(slow(n, 24), 0, 1)
    if rng.random() < 0.6:
        m = int(0.07 * FS)
        t = np.arange(m) / FS
        out[-m - 900:-900] += 0.16 * np.sin(2 * np.pi * (rng.uniform(3300, 3900) * t + 5200 * t * t)) * np.sin(np.pi * t / t[-1])
    return fit(out, 0.55)


for i in range(4):
    SOUNDS[f"rat_eat{i + 1}"] = rat_eat



# ------------------------------------------------------------------ el Hombre Alargado

def murmur(syllables=7):
    """Alguien que susurra algo al oido: aire por los formantes, sin garganta. No dice nada."""
    parts = []
    for _ in range(syllables):
        n = int(rng.uniform(0.09, 0.26) * FS)
        air = rng.normal(0, 1, n)
        a, b = rng.choice(list("aoeiu"), 2)
        shape = np.linspace(0, 1, n)
        out = sum(band(air, max(200, VOWELS[a][k] * 0.86), VOWELS[a][k] * 1.14) * g * (1 - shape) + band(air, max(200, VOWELS[b][k] * 0.86), VOWELS[b][k] * 1.14) * g * shape for k, g in ((0, 0.6), (1, 1.0), (2, 0.8), (3, 0.5)))
        if rng.random() < 0.6:  # una ese o una te adelante
            m = int(0.07 * FS)
            out[:m] += band(rng.normal(0, 1, m), 4200, 9000) * np.hanning(m) * 0.5
        parts += [out * np.hanning(n) ** 0.6, np.zeros(int(rng.uniform(0.01, 0.09) * FS))]
    return np.concatenate(parts)


def gasp():
    """Un aliento largo y humedo, muy cerca, con la garganta que cruje."""
    n = int(1.7 * FS)
    air = band(rng.normal(0, 1, n), 260, 1900) + 0.4 * band(rng.normal(0, 1, n), 2400, 5200)
    flutter = 0.6 + 0.4 * np.sin(2 * np.pi * np.cumsum(17 + 6 * slow(n, 4)) / FS)
    creak = np.maximum(0, np.sin(2 * np.pi * np.cumsum(31 + 9 * slow(n, 5)) / FS)) ** 14
    return (air * flutter + 1.6 * band(creak, 180, 1500)) * curve([(0, 0), (0.3, 1), (0.52, 0.12), (0.7, 0.8), (1, 0)], n)


def shriek(k):
    """Tres gargantas que gritan lo mismo a destiempo."""
    n = int(2.6 * FS)
    out = np.zeros(n)
    for i, (gain, late) in enumerate(((1, 0), (0.7, 0.05), (0.8, 0.02))):
        b = (520, 710, 176)[i] * (1 + 0.09 * k)
        x = voice(2.3, [(0, b * 0.6), (0.10, b * 1.5), (0.45, b * 1.7), (0.7, b * 1.3), (1, b * 0.5)], [(0, "u"), (0.12, "a"), (0.6, "e"), (1, "a")], [(0, 0), (0.05, 1), (0.75, 0.9), (1, 0)], breath=0.3, rough=0.75, vibrato=0.05, tilt=0.75, throat=(1, 1.1, 0.72)[i])
        place(out, x, late, gain)
    return out


for i in range(3):
    SOUNDS[f"alargado_whisper{i + 1}"] = lambda i=i: close(murmur(6 + i))
for i in range(2):
    SOUNDS[f"alargado_breath{i + 1}"] = lambda: close(gasp())
    SOUNDS[f"alargado_scream{i + 1}"] = lambda i=i: mono(far(shriek(i), 2.6, 2600, dry=0.8, seed=700 + i), 0.85)
    SOUNDS[f"alargado_hurt{i + 1}"] = lambda i=i: close(shriek(i)[int(0.1 * FS):int(0.75 * FS)] * curve([(0, 0.4), (0.2, 1), (1, 0)], int(0.75 * FS) - int(0.1 * FS)))


def main():
    global rng
    os.makedirs(OUT, exist_ok=True)
    total = 0
    for i, (name, make) in enumerate(SOUNDS.items()):
        rng = np.random.default_rng(9000 + i)  # cada sonido sale igual aunque se genere solo
        if len(sys.argv) > 1 and not any(name.startswith(a) for a in sys.argv[1:]):
            continue
        x = make().astype(np.float32)
        path = os.path.join(OUT, name + ".ogg")
        with sf.SoundFile(path, "w", FS, 1 if x.ndim == 1 else 2, format="OGG", subtype="VORBIS") as f:
            for k in range(0, len(x), FS):  # de a pedazos: libsndfile se cae con bloques Vorbis enormes
                f.write(x[k:k + FS])
        size = os.path.getsize(path)
        total += size
        seam = np.abs(x[0] - x[-1]).max() if name.endswith("loop") else 0
        print(f"{name:20s} {len(x) / FS:5.1f}s {'estereo' if x.ndim > 1 else 'mono   '} rms {20 * np.log10(np.sqrt((x ** 2).mean()) + 1e-9):6.1f} dB pico {np.abs(x).max():.2f} costura {seam:.3f} {size // 1000} KB", flush=True)
    print("total", total // 1000, "KB")


if __name__ == "__main__":
    main()
