"""Pinta los cielos de Tidal Ossuary, Synthetic Wasteland, la Luna y Ashen Realm. Dibujo propio, con las herramientas de gen_heaven_sky.py.

Uso:  python tools/gen_realm_sky.py [tidal_ossuary] [synthetic_wasteland] [luna] [ashen_realm]
Salida: textures/environment/<dimension>_sky.png (las seis caras del cubo; la de Ashen Realm es la de la noche, la del dia la pinta RealmSky) y
<dimension>_lights.png (dibujos sueltos de 128 en fila: el ojo; nada; la Tierra y el sol; el sol, la luna grande y la chica).
"""
import os
import sys

import numpy as np
from PIL import Image

import gen_heaven_sky as g

N = 256


def faces(paint):
    sheet = Image.new("RGB", (N * 3, N * 2))
    for i, (look, right, up) in enumerate(g.FACES):
        v, u = np.mgrid[0:N, 0:N]
        a, b = (u + 0.5) / N * 2 - 1, 1 - (v + 0.5) / N * 2
        d = np.array(look, float) + a[..., None] * np.array(right, float) + b[..., None] * np.array(up, float)
        d /= np.linalg.norm(d, axis=-1, keepdims=True)
        img = paint(d, i)
        dither = g.BAYER[v % 4, u % 4][..., None] * 5.0
        sheet.paste(Image.fromarray(np.clip(np.round((img + dither) / 4) * 4, 0, 255).astype(np.uint8)), (i % 3 * N, i // 3 * N))
    return sheet


def tidal(d, face):
    up = d[..., 1]
    warp = np.stack([g.fbm(d * 1.7 + s, 4) for s in (3.1, 9.7, 21.4)], axis=-1)
    clouds = g.fbm((d + 0.55 * warp) * np.array([2.0, 3.4, 2.0]) + 300, 5)
    folds = 1 - np.abs(g.fbm((d + 0.4 * warp) * np.array([2.6, 4.4, 2.6]) + 340, 4)) * 1.8
    tone = np.array([(1, 2, 5), (3, 5, 11), (5, 10, 19), (8, 17, 29), (12, 26, 41), (18, 38, 55), (27, 54, 72)], float)
    v = 0.24 + 0.30 * clouds + 0.20 * np.clip(folds, 0, 1) + 0.16 * np.exp(-((up - 0.05) / 0.22) ** 2) - 0.16 * g.smooth(0.2, 0.95, up)
    img = g.ramp(tone, v)
    veil = np.exp(-((g.fbm(d * np.array([1.5, 0.7, 1.5]) + 0.8 * warp + 380, 4) / 0.05) ** 2)) * g.smooth(0.12, 0.45, up)  # velos que alumbran apenas
    img = g.screen(img * 1.7, (22, 92, 96), veil * 0.55 * np.clip(0.4 + clouds, 0, 1))
    haze = g.smooth(0.24, 0.0, up)[..., None]  # contra el horizonte, el color de la niebla (fog_color de los biomas)
    return img * (1 - haze) + np.array([18, 38, 63.0]) * haze


def synthetic(d, face):
    """Un techo de humo: ocre y sucio contra el horizonte, marron arriba, con vetas de hollin y el sol apenas adivinado detras."""
    up = d[..., 1]
    warp = np.stack([g.fbm(d * 2.0 + s, 4) for s in (5.1, 11.7, 25.4)], axis=-1)
    smog = g.fbm((d + 0.4 * warp) * np.array([1.8, 5.5, 1.8]) + 420, 5)
    soot = g.fbm((d + 0.26 * warp) * np.array([1.9, 7.5, 1.9]) + 470, 5)
    tone = np.array([(30, 25, 22), (46, 37, 31), (66, 51, 41), (92, 68, 51), (122, 87, 60), (152, 108, 71), (178, 131, 87), (198, 154, 108)], float)
    img = g.ramp(tone, 0.80 - 0.80 * np.clip(up, 0, 1) ** 0.70 + 0.17 * smog)
    img = g.mix(img, (34, 29, 27), g.smooth(-0.15, 0.55, soot) * 0.62 * g.smooth(-0.05, 0.16, up))
    off = np.arccos(np.clip((d * (np.array([0.62, 0.30, -0.72]) / np.linalg.norm([0.62, 0.30, -0.72]))).sum(-1), -1, 1))
    img = g.screen(img, (190, 120, 62), (0.55 * np.exp(-(off / 0.10) ** 4) + 0.38 * np.exp(-(off / 0.42) ** 2)) * np.clip(0.75 - 0.9 * np.clip(soot, 0, 1), 0, 1))
    return img


def moon(d, face):
    warp = np.stack([g.fbm(d * 2.0 + s, 3) for s in (3.1, 9.7, 21.4)], axis=-1)
    pole = g.unit((0.55, 0.52, 0.65))
    lane = (d * pole).sum(-1) + 0.10 * warp[..., 0]
    way = np.exp(-((lane / 0.16) ** 2)) * np.clip(0.62 + 0.75 * g.fbm(d * 4 + 500, 5), 0, 1)
    dust = np.exp(-((lane / 0.045) ** 2)) * np.clip(0.4 + 1.2 * g.fbm(d * 5.5 + 540, 4), 0, 1)
    img = np.full(d.shape, 2.0)
    img = g.screen(img, (62, 64, 92), way * 0.55 * (1 - 0.75 * dust))
    img = g.screen(img, (96, 72, 70), way ** 3 * 0.32 * (1 - dust))
    for shift, tint, power in ((710, (74, 44, 150), 0.38), (745, (20, 104, 132), 0.32), (780, (150, 56, 92), 0.26), (815, (150, 92, 40), 0.22)):  # bruma de colores, apenas
        img = g.screen(img, tint, np.clip(g.fbm((d + 0.6 * warp) * 1.5 + shift, 5) - 0.10, 0, 1) ** 1.3 * power)
    g.stars(img, d, np.clip(0.42 - 0.42 * way, 0, 1), 70 + face, 0.030)
    return img


def night(d, face):
    up = d[..., 1]
    warp = np.stack([g.fbm(d * 2.0 + s, 4) for s in (4.1, 8.7, 31.4)], axis=-1)
    img = g.mix(np.broadcast_to(np.array((7, 9, 26), float), d.shape), (38, 30, 62), g.smooth(0.55, -0.05, up))
    for shift, tint, power in ((610, (120, 60, 170), 0.34), (640, (210, 110, 84), 0.26), (670, (40, 110, 160), 0.28)):
        img = g.screen(img, tint, np.clip(g.fbm((d + 0.5 * warp) * 1.4 + shift, 5) - 0.05, 0, 1) * power * 1.5)
    g.stars(img, d, np.clip(0.25 + g.smooth(0.15, -0.1, up), 0, 1), 90 + face, 0.022)
    return img


# ---------------------------------------------------------------- dibujos sueltos
Y, X = np.mgrid[0:128, 0:128]
R, A = np.hypot(X - 63.5, Y - 63.5) / 63.5, np.arctan2(Y - 63.5, X - 63.5)


def tile(rgb, alpha):
    return np.dstack([np.clip(rgb, 0, 255), np.clip(alpha, 0, 1) * 255]).astype(np.uint8)


def ball(radius, light, seed, low, mid, high, craters=0, rough=2.2):
    """Una esfera iluminada de costado: el color de cada punto y donde esta."""
    r = R / radius
    z = np.sqrt(np.clip(1 - r ** 2, 0, 1))
    p = np.stack([(X - 63.5) / 63.5 / radius, -(Y - 63.5) / 63.5 / radius, z], -1)
    n = g.fbm(p * rough + seed, 5)
    if craters:
        rng = np.random.default_rng(seed)
        for _ in range(craters):
            c = g.unit(rng.normal(size=3) + (0, 0, 0.8))
            w = 0.05 + 0.2 * rng.random() ** 3
            far = np.arccos(np.clip((p * c).sum(-1), -1, 1)) / w
            n = n + np.where(far < 1, -0.5 * (1 - far ** 4), np.clip(1.35 - far, 0, 0.35))
    col = g.ramp(np.array([low, mid, high], float), 0.5 + 0.55 * n)
    shade = np.clip((p * g.unit(light)).sum(-1) * 1.25 + 0.06, 0.02, 1)
    return col, shade, r


def eye():
    iris = np.clip(1 - np.abs(R - 0.34) / 0.22, 0, 1)
    veins = 0.5 + 0.5 * np.sin(A * 34 + 5 * g.noise(np.stack([X / 14, Y / 14, X * 0 + 3.0], -1)))
    lid = np.clip(1.15 - (np.abs(Y - 63.5) / 63.5) / np.maximum(0.02, 0.62 * (1 - (np.abs(X - 63.5) / 63.5) ** 1.8)), 0, 1)
    slit = np.clip(1 - np.abs(X - 63.5) / (7.5 * np.sqrt(np.clip(1 - (np.abs(Y - 63.5) / 38) ** 2, 0, 1)) + 0.01), 0, 1) > 0
    col = np.zeros((128, 128, 3)) + (10, 30, 34)
    col = g.screen(col, (40, 190, 170), iris * (0.45 + 0.55 * veins))
    col = g.screen(col, (190, 255, 210), np.exp(-((R - 0.20) / 0.05) ** 2) * 0.55)
    col = np.where((slit & (np.abs(Y - 63.5) < 38))[..., None], 1.0, col)
    return tile(col, g.smooth(0.02, 0.5, lid) * g.smooth(1.0, 0.7, R))


def earth():
    col, shade, r = ball(0.86, (-0.75, 0.35, 0.52), 811, (12, 44, 108), (24, 84, 160), (52, 126, 186), rough=1.6)
    p = np.stack([(X - 63.5) / 54, -(Y - 63.5) / 54, np.sqrt(np.clip(1 - r ** 2, 0, 1))], -1)
    land = g.fbm(p * 1.5 + 831, 5)
    col = np.where((land > 0.10)[..., None], g.ramp(np.array([(58, 96, 44), (120, 118, 62), (170, 146, 96)], float), 0.3 + 1.2 * (land - 0.10)), col)
    col = g.screen(col, (240, 246, 255), g.smooth(0.05, 0.4, g.fbm(p * np.array([1.8, 3.4, 1.8]) + 0.5 * g.fbm(p * 2 + 860, 3)[..., None] + 850, 5)) * 0.9)
    col = np.where((np.abs(p[..., 1]) + 0.1 * land > 0.86)[..., None], np.array((232, 242, 250), float), col) * shade[..., None]
    halo = np.exp(-np.clip(r - 1, 0, 9) * 16) * (r > 1) * np.clip(-(X - 63.5) * 0.75 + -(Y - 63.5) * 0.35, 0, 60) / 60
    return tile(np.where((r > 1)[..., None], np.array((90, 160, 255), float), col), np.where(r > 1, halo * 0.8, 1))


def sun(core, warm, rays):
    white = g.smooth(core + 0.10, core - 0.02, R)
    glow = np.maximum(white, np.exp(-np.clip(R - core, 0, 9) * 5.2) * (0.80 + 0.20 * np.abs(np.cos(A * rays)) ** 6))
    col = g.mix(np.broadcast_to(np.array(warm, float), (128, 128, 3)), (255, 255, 250), np.clip(white + 0.55 * glow, 0, 1))
    return tile(col, np.clip(glow, 0, 1) * g.smooth(1.0, 0.72, R))


def satellite(radius, light, seed, low, mid, high, craters):
    col, shade, r = ball(radius, light, seed, low, mid, high, craters)
    return tile(col * shade[..., None], g.smooth(1.02, 0.98, r))


SKIES = {"tidal_ossuary": tidal, "synthetic_wasteland": synthetic, "luna": moon, "ashen_realm": night}
LIGHTS = {"tidal_ossuary": lambda: [eye()], "luna": lambda: [earth(), sun(0.13, (255, 246, 224), 3)],
          "ashen_realm": lambda: [sun(0.36, (255, 206, 120), 6), satellite(0.92, (0.7, 0.4, 0.6), 873, (120, 112, 108), (196, 184, 172), (240, 232, 220), 34),
                                  satellite(0.90, (0.7, 0.4, 0.6), 893, (84, 32, 26), (160, 72, 50), (222, 132, 92), 16)]}
for name in sys.argv[1:] or SKIES:
    faces(SKIES[name]).save(os.path.join(g.OUT, name + "_sky.png"))
    if name in LIGHTS:
        Image.fromarray(np.concatenate(LIGHTS[name](), 1), "RGBA").save(os.path.join(g.OUT, name + "_lights.png"))
    print(name)
