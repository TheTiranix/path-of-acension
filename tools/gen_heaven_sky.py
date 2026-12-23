"""Pinta los cielos de las dos dimensiones, rotos y con una herida de luz: el de Heaven violeta y carmesi, el de Hell cian palido, cada uno con sus
tentaculos en grises y blancos. Dibujo propio; la referencia de clima es la azotea del final de Look Outside.

Uso:  python tools/gen_heaven_sky.py
Salida: textures/environment/{heaven,hell}_sky.png (las seis caras del cubo, 3 x 2) y {heaven,hell}_strands.png (los tentaculos, con transparencia,
en el mismo orden)
"""
import os

import numpy as np
from PIL import Image

N = 256                             # lado de cada cara: pixeles grandes, como el resto del juego
OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources", "assets", "tcorigenes", "textures", "environment")
# cara: (hacia donde mira, derecha, arriba). El mismo orden que RiftSky.FACES
FACES = [((0, 0, -1), (1, 0, 0), (0, 1, 0)), ((1, 0, 0), (0, 0, 1), (0, 1, 0)), ((0, 0, 1), (-1, 0, 0), (0, 1, 0)), ((-1, 0, 0), (0, 0, -1), (0, 1, 0)), ((0, 1, 0), (1, 0, 0), (0, 0, 1)), ((0, -1, 0), (1, 0, 0), (0, 0, -1))]
rng = np.random.default_rng(1310)
GRID = rng.uniform(-1, 1, (64, 64, 64))
# de la sombra a la luz
PALETTE = np.array([(9, 5, 14), (18, 9, 27), (31, 14, 43), (50, 20, 62), (76, 27, 78), (109, 34, 84), (146, 42, 78), (182, 56, 66), (212, 84, 56), (234, 126, 62), (247, 176, 92), (253, 224, 156)], float)
BAYER = np.array([[0, 8, 2, 10], [12, 4, 14, 6], [3, 11, 1, 9], [15, 7, 13, 5]]) / 16 - 0.47


def noise(p):
    """Ruido suave en tres dimensiones: en el cubo no se notan las costuras."""
    i = np.floor(p).astype(int)
    f = p - i
    f = f * f * (3 - 2 * f)
    out = 0
    for a in (0, 1):
        for b in (0, 1):
            for c in (0, 1):
                w = (f[..., 0] if a else 1 - f[..., 0]) * (f[..., 1] if b else 1 - f[..., 1]) * (f[..., 2] if c else 1 - f[..., 2])
                out = out + w * GRID[(i[..., 0] + a) & 63, (i[..., 1] + b) & 63, (i[..., 2] + c) & 63]
    return out


def fbm(p, octaves=5, gain=0.52):
    return sum(noise(p * 2 ** k + 17.3 * k) * gain ** k for k in range(octaves))


def smooth(a, b, x):
    t = np.clip((x - a) / (b - a), 0, 1)
    return t * t * (3 - 2 * t)


def unit(v):
    v = np.array(v, float)
    return v / np.linalg.norm(v)


HELL = np.array([(43, 68, 75), (54, 83, 90), (67, 99, 106), (82, 117, 123), (99, 136, 141), (117, 154, 158), (137, 172, 175), (158, 189, 191), (179, 205, 205),
                 (200, 220, 219), (221, 235, 233), (241, 248, 246)], float)


def paint(d, RIFT):
    """d: direcciones (h, w, 3). RIFT: por donde se rompio el cielo. Devuelve que tan claro es cada punto, de 0 a 1."""
    warp = np.stack([fbm(d * 2.1 + s, 4) for s in (3.1, 9.7, 21.4)], axis=-1)
    q = d + 0.34 * warp
    up = d[..., 1]
    # llamas de nube: vetas largas que salen de la herida
    near = np.clip((d * RIFT).sum(-1), -1, 1)
    angle = np.arccos(near)
    side = np.cross(np.broadcast_to(RIFT, d.shape), d)
    turn = np.arctan2(side[..., 1], side[..., 0] * 0.95 + side[..., 2] * 0.3)
    streak = noise(np.stack([np.cos(turn) * 3.4 + warp[..., 0] * 1.5, np.sin(turn) * 3.4 + warp[..., 1] * 1.5, angle * 1.3 + 5], -1))
    clouds = fbm(q * np.array([2.3, 3.6, 2.3]) + 40, 5)
    folds = 1 - np.abs(fbm(q * np.array([3.0, 4.6, 3.0]) + 80, 4)) * 1.7       # crestas finas, como tela desgarrada
    rift = np.exp(-((angle / 0.30) ** 2)) * (0.72 + 0.5 * clouds)
    glow = np.exp(-angle * 1.25)
    band = np.exp(-(((up - 0.10) / 0.30) ** 2))                                # brasa pegada al horizonte
    v = 0.17 + 0.17 * clouds + 0.12 * folds * (0.35 + glow) + 0.36 * glow * (0.55 + 0.5 * streak) + 0.62 * rift + 0.14 * band * (0.4 + 0.9 * np.clip(clouds + 0.3, 0, 1))
    v -= 0.26 * smooth(0.15, 0.95, up) * (1 - glow) + 0.34 * smooth(0.0, -0.55, up)
    crack = np.abs(fbm(d * 3.3 + 0.5 * warp + 130, 4))                         # grietas donde asoma la luz
    v += 0.17 * np.exp(-((crack / 0.022) ** 2)) * smooth(-0.1, 0.25, up) * (0.25 + glow)
    return np.clip(v, 0, 1)


def quantize(v, palette):
    h, w = v.shape
    x = v * (len(palette) - 1) + BAYER[np.arange(h)[:, None] % 4, np.arange(w)[None] % 4] * 0.85
    return palette[np.clip(np.rint(x), 0, len(palette) - 1).astype(int)]


def strands(dirs, seed):
    """Tentaculos: ramas torcidas que bajan de lo alto y se afinan hacia el horizonte. Cada uno va de gris a blanco, con el borde en sombra."""
    alpha = [np.zeros((N, N)) for _ in dirs]
    shade = [np.zeros((N, N)) for _ in dirs]
    r = np.random.default_rng(seed)

    def limb(a, e, width, length, depth, tone):
        p = np.array([np.cos(e) * np.cos(a), np.sin(e), np.cos(e) * np.sin(a)])
        lean = r.uniform(-0.5, 0.5)
        steps = int(length / 0.012)
        axis = [np.full((N, N), 9.0) for _ in dirs]
        color = [np.zeros((N, N)) for _ in dirs]
        young = []
        for k in range(steps):
            t = k / steps
            lean += r.normal(0, 0.13) - lean * 0.05
            a += lean * 0.012 / max(0.25, np.cos(e))
            e -= 0.012 * np.cos(lean * 0.8)
            if e < -0.16:
                break
            p = np.array([np.cos(e) * np.cos(a), np.sin(e), np.cos(e) * np.sin(a)])
            thick = width * (1 - t) ** 0.7 + 0.0035
            for i, d in enumerate(dirs):
                if (np.array(FACES[i][0]) * p).sum() < 0.30:
                    continue
                far = np.sqrt(((d - p) ** 2).sum(-1))
                near = far / thick
                hit = near < np.minimum(axis[i], 1)
                axis[i][hit] = near[hit]
                color[i][hit] = tone + 0.12 * np.sin(k * 0.17 + a * 9)
            if depth and r.random() < 0.045:
                young.append((a, e, thick * 0.62, length * (1 - t) * r.uniform(0.35, 0.8), depth - 1, np.clip(tone + r.uniform(-0.2, 0.2), 0.4, 1)))
        for i in range(len(dirs)):
            hit = axis[i] < 1
            alpha[i][hit] = 1
            shade[i][hit] = (np.clip(color[i], 0.36, 1) * np.where(axis[i] > 0.66, 0.6, np.where(axis[i] > 0.36, 0.84, 1)))[hit]
        for y in young:
            limb(*y)
    for k in range(17):
        a = 2 * np.pi * (k + r.uniform(-0.35, 0.35)) / 17
        limb(a, r.uniform(0.95, 1.35), r.uniform(0.016, 0.042), r.uniform(0.7, 1.5), 2, r.uniform(0.42, 1))
    return alpha, shade


def main():
    os.makedirs(OUT, exist_ok=True)
    s = (np.arange(N) + 0.5) / N * 2 - 1
    dirs = []
    for f, r, u in FACES:
        d = np.array(f, float) + s[None, :, None] * np.array(r, float) - s[:, None, None] * np.array(u, float)
        dirs.append(d / np.linalg.norm(d, axis=-1, keepdims=True))
    for name, palette, rift, seed, tint in (("heaven", PALETTE, (0.35, 0.34, -1), 77, (238, 236, 241)), ("hell", HELL, (-0.8, 0.42, 0.6), 41, (236, 247, 247))):
        sky, web = np.zeros((2 * N, 3 * N, 3)), np.zeros((2 * N, 3 * N, 4))
        alpha, shade = strands(dirs, seed)
        for i, d in enumerate(dirs):
            y, x = i // 3 * N, i % 3 * N
            sky[y:y + N, x:x + N] = quantize(paint(d, unit(rift)), palette)
            web[y:y + N, x:x + N, :3] = np.round(shade[i] * 12)[..., None] / 12 * np.array(tint)
            web[y:y + N, x:x + N, 3] = alpha[i] * 255
        Image.fromarray(sky.astype(np.uint8)).save(os.path.join(OUT, name + "_sky.png"))
        Image.fromarray(web.astype(np.uint8), "RGBA").save(os.path.join(OUT, name + "_strands.png"))
        low = np.concatenate([sky[N // 2 - 6:N // 2 + 6].reshape(-1, 3), sky[N + N // 2 - 6:N + N // 2 + 6, :N].reshape(-1, 3)]).mean(0)
        print(name, "color del horizonte (para la niebla): 0x%02X%02X%02X" % tuple(int(c) for c in low))


if __name__ == "__main__":
    main()
