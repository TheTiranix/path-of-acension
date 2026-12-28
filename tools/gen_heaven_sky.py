"""Pinta los cielos de las dos dimensiones, rotos y con una herida de luz.

Heaven: noche repleta de estrellas con una via lactea que sale de la herida, y nebulosas naranjas, rosadas y violetas hasta lo mas alto; aparte, para que
RiftSky las mueva, unas pocas nubes y una lamina de galaxias, cumulos y estrellas sueltas. Hell: tormenta roja y negra con brasa en el horizonte, manchada con el cian palido que tenia; los rayos van aparte, para que destellen.
Cada uno con sus tentaculos negros, en Heaven apenas cuatro. Dibujo propio; las referencias de clima son la azotea del final de Look Outside y los
dos bocetos del 23-dic-2026.

Uso:  python tools/gen_heaven_sky.py [heaven] [hell]
Salida: textures/environment/{heaven,hell}_sky.png (las seis caras del cubo, 3 x 2), {heaven,hell}_strands.png (los tentaculos, con transparencia),
heaven_clouds.png (las nubes) y hell_bolts.png (los rayos), en el mismo orden; heaven_lights.png (la lamina de dibujos sueltos, ver LIGHTS)
"""
import os
import sys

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
CYAN = np.array([(6, 14, 17), (14, 28, 33), (24, 45, 51), (38, 64, 71), (54, 83, 90), (76, 109, 116), (99, 136, 141), (127, 163, 167), (158, 189, 191), (190, 213, 212), (221, 235, 233), (241, 248, 246)], float)
STORM = np.array([(5, 2, 4), (11, 3, 5), (20, 4, 6), (34, 6, 8), (54, 8, 9), (82, 12, 10), (116, 18, 11), (154, 30, 13), (194, 55, 17), (230, 98, 27), (251, 156, 60), (255, 220, 142)], float)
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


def ramp(palette, v):
    x = np.clip(v, 0, 1) * (len(palette) - 1)
    i = np.minimum(x.astype(int), len(palette) - 2)
    return palette[i] + (palette[i + 1] - palette[i]) * (x - i)[..., None]


def mix(a, b, t):
    return a + (np.asarray(b, float) - a) * np.clip(t, 0, 1)[..., None]


def screen(a, b, t):
    """Suma luz sin quemarse."""
    return 255 - (255 - a) * (1 - np.asarray(b, float) / 255 * np.clip(t, 0, 1)[..., None])


def flames(d, RIFT):
    """d: direcciones (h, w, 3). RIFT: por donde se rompio el cielo. Que tan clara es cada nube de la herida, de 0 a 1, y a cuanto queda de ella."""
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
    return np.clip(v, 0, 1), angle, streak, warp


def puffs(d, warp, top, seed):
    """Cumulos contra el horizonte: que tan adentro de una nube esta cada punto (0 afuera) y cuanta luz le da de arriba. top: hasta donde suben."""
    up = d[..., 1]
    flat = d / np.maximum(1e-3, np.hypot(d[..., 0], d[..., 2]))[..., None]
    p = np.stack([flat[..., 0] * 5.0, up * 8.0, flat[..., 2] * 5.0], -1) + 0.10 * warp + seed

    def lumps(q):
        # el valor absoluto del ruido da bultos redondos con el pliegue marcado
        return np.abs(noise(q)) * 1.5 + np.abs(noise(q * 2.03 + 9)) * 0.75 + np.abs(noise(q * 4.1 + 5)) * 0.36 + np.abs(noise(q * 8.3 + 2)) * 0.16
    thick = lumps(p)
    body = 0.34 + 0.62 * thick - 1.05 * np.clip(up / np.maximum(top, 0.02), 0, 3) + 0.30 * noise(p * 0.45 + 60)
    lit = np.clip(0.42 + (thick - lumps(p + np.array([0, 0.20, 0]))) * 1.15 + 0.35 * np.clip(up / np.maximum(top, 0.02), 0, 1), 0, 1)
    return smooth(0.0, 0.10, body) * smooth(-0.14, -0.02, up), lit


def stars(img, d, veil, seed, amount, bright=1.0):
    """Puntos de un pixel, unos pocos con brillo en cruz. veil: donde no se ven. bright: cuantas de las que brillan hay, contra el resto."""
    r = np.random.default_rng(seed)
    h, w = veil.shape
    for _ in range(int(h * w * amount)):
        y, x = r.integers(0, h), r.integers(0, w)
        if r.random() < veil[y, x]:
            continue
        glow = r.random() ** (3.2 / bright)
        tint = np.array([(255, 255, 255), (186, 214, 255), (255, 226, 196), (222, 196, 255)][r.choice(4, p=(0.5, 0.3, 0.1, 0.1))], float)
        img[y, x] = np.maximum(img[y, x], tint * (0.30 + 0.70 * glow))
        if glow > 0.93 and r.random() < 1 / bright:
            for reach, k in ((1, 0.62), (2, 0.34), (3, 0.15)):
                for dy, dx in ((0, reach), (0, -reach), (reach, 0), (-reach, 0)):
                    if 0 <= y + dy < h and 0 <= x + dx < w:
                        img[y + dy, x + dx] = np.maximum(img[y + dy, x + dx], tint * k)


def heaven(d, RIFT, seed):
    v, angle, streak, warp = flames(d, RIFT)
    up = d[..., 1]
    old = ramp(PALETTE, v)
    # la noche: azul muy profundo
    col = mix(np.broadcast_to(np.array((6, 7, 26), float), d.shape), (20, 14, 52), smooth(0.75, 0.0, up))
    above = smooth(-0.12, 0.12, up)
    # nebulosas: velos naranjas, rosados y violetas por todo el cielo, con huecos negros en el medio
    fold = 1 - np.abs(fbm(d * np.array([2.0, 2.6, 2.0]) + 0.75 * warp + 210, 5)) * 1.55
    for shift, scale, tint, power in ((230, 1.15, (96, 38, 214), 0.52), (250, 1.35, (214, 50, 168), 0.44), (270, 1.25, (255, 108, 44), 0.52), (290, 1.7, (24, 92, 190), 0.36)):
        veil = smooth(0.16, 0.70, fbm(d * scale + 0.55 * warp + shift, 4))
        col = screen(col, tint, power * veil * (0.30 + 0.85 * np.clip(fold, 0, 1) ** 1.6) * above)
    # la via lactea: un arco que sale de la herida, pasa arriba y se pierde del otro lado
    foot, crown = unit((RIFT[0], 0.02, RIFT[2])), unit((-0.30, 1.0, -0.12))
    axis = unit(np.cross(foot, crown))
    across = (d * axis).sum(-1) + 0.17 * fbm(d * 2.2 + 300, 4)
    along = np.arctan2((d * np.cross(axis, foot)).sum(-1), (d * foot).sum(-1))    # 0 en el horizonte, pi/2 cerca del cenit
    strong = smooth(-0.12, 0.10, along) * smooth(3.1, 1.6, along)
    arms = np.exp(-((across / 0.33) ** 2)) * strong
    core = np.exp(-((across / 0.135) ** 2)) * strong
    grain = fbm(d * 5.2 + 0.6 * warp + 400, 5)
    dust = smooth(0.05, 0.50, fbm(d * np.array([4.2, 3.0, 4.2]) + 0.9 * warp + 500, 5)) * np.exp(-((across / 0.15) ** 2))
    hue = fbm(d * 1.9 + 600, 3) + 0.35 * np.sin(along * 3.1)
    tint = mix(mix(np.broadcast_to(np.array((64, 88, 255), float), d.shape), (190, 72, 246), smooth(-0.35, 0.15, hue)), (255, 128, 150), smooth(0.15, 0.6, hue))
    tint = mix(tint, (58, 214, 255), smooth(0.25, 0.65, -grain) * 0.6)
    col = screen(col, tint, 0.85 * arms * (0.70 + 0.50 * grain))
    col = screen(col, mix(tint, (255, 236, 236), smooth(0.0, 0.7, grain + 0.45)), 0.90 * core * (0.75 + 0.55 * grain))
    col = mix(col, (12, 7, 30), 0.72 * dust * strong)
    # el violeta y el carmesi de siempre: cerca de la herida y subiendo desde el horizonte
    keep = np.clip(smooth(0.20, 0.60, v) * (0.35 + 0.75 * np.exp(-angle * 0.8)) + 0.42 * np.exp(-(((up - 0.02) / 0.34) ** 2)), 0, 1) * (1 - 0.55 * core)
    col = screen(mix(col, old, 0.55 * keep), old, 0.45 * keep)
    col = screen(col, (255, 196, 150), 0.85 * np.exp(-((angle / 0.20) ** 2)) + 0.30 * np.exp(-((up - 0.01) / 0.05) ** 2) * np.exp(-angle * 1.6))
    # abajo, el vacio entre las islas
    col = mix(col, (6, 6, 20), smooth(-0.03, -0.42, up))
    return col, np.clip(0.30 * keep + 0.5 * smooth(-0.05, -0.6, up), 0, 1), arms


def heaven_clouds(d, RIFT):
    """Muy pocas: unos bancos chicos contra el horizonte. Color y opacidad."""
    _, angle, _, warp = flames(d, RIFT)
    turn = np.arctan2(d[..., 2], d[..., 0])
    top = 0.02 + sum(high * np.exp(-((np.angle(np.exp(1j * (turn - at))) / wide) ** 2)) for at, wide, high in ((0.55, 0.24, 0.12), (-2.2, 0.28, 0.11)))
    body, lit = puffs(d, warp, top, 31.7)
    body = body * smooth(0.035, 0.07, top) * smooth(-0.10, -0.03, d[..., 1])
    warm = np.exp(-angle * 1.15)
    dark = mix(np.broadcast_to(np.array((58, 26, 84), float), d.shape), (150, 44, 76), warm * 1.6)
    light = mix(mix(np.broadcast_to(np.array((186, 84, 152), float), d.shape), (255, 122, 108), smooth(0.10, 0.45, warm)), (255, 214, 130), smooth(0.42, 0.85, warm))
    return mix(dark, light, lit ** 1.3), 0.85 * body


LIGHTS = 64                         # lado de cada dibujo de la lamina; 4 x 3. El mismo orden que RiftSky: 7 cuerpos, y en el resto las estrellas, la fugaz y el cometa


def lights():
    """Galaxias, cumulos y nebulosas vistos de frente (RiftSky los inclina y los hace girar), estrellas con destello en cruz, la cola de la fugaz y el cometa."""
    r = np.random.default_rng(404)
    s = (np.arange(LIGHTS) + 0.5) / LIGHTS * 2 - 1
    x, y = np.meshgrid(s, s)
    far, turn = np.hypot(x, y), np.arctan2(y, x)
    rough = fbm(np.stack([x * 3.1, y * 3.1, np.full_like(x, 7.7)], -1), 4)
    edge = smooth(1.0, 0.72, far)

    def sheet(*glows):
        out = np.zeros((LIGHTS, LIGHTS, 3))
        for tint, power in glows:
            out = screen(out, tint, power)
        return out * edge[..., None]

    def speckle(out, count, spread, tints, low=0.45):
        for _ in range(count):
            a, q = r.uniform(0, 2 * np.pi), min(0.9, abs(r.normal(0, spread)))
            i, j = int((np.sin(a) * q + 1) / 2 * LIGHTS), int((np.cos(a) * q + 1) / 2 * LIGHTS)
            out[i, j] = np.maximum(out[i, j], np.array(tints[r.integers(len(tints))], float) * r.uniform(low, 1))
        return out

    def spiral(count, twist, disk, arm, heart, bar=0.0):
        wave = 0.5 + 0.5 * np.cos(count * (turn - twist * np.log(far + 0.10)) + 0.9 * rough)
        body = np.exp(-far * 2.7)
        out = sheet((disk, 0.55 * body), (arm, 1.25 * wave ** 2.2 * np.exp(-far * 1.9) * smooth(0.04, 0.20, far)), (heart, 1.1 * np.exp(-((far / 0.13) ** 2)) + 0.45 * np.exp(-far * 7)))
        if bar:
            out = screen(out, heart, 0.8 * np.exp(-((y / 0.055) ** 2)) * smooth(bar, bar * 0.6, np.abs(x)))
        return speckle(out, 90, 0.42, (arm, (255, 255, 255)))
    ring = np.exp(-(((far - 0.62 + 0.04 * rough) / 0.085) ** 2))
    cells = [
        spiral(2, 2.6, (92, 60, 220), (120, 178, 255), (255, 240, 206)),
        spiral(2, 2.0, (170, 50, 150), (255, 134, 200), (255, 226, 170), 0.34),
        spiral(4, 1.5, (190, 84, 40), (255, 178, 96), (255, 246, 220)),
        speckle(sheet(((120, 90, 220), 0.35 * np.exp(-far * 4)), ((120, 200, 255), 1.0 * ring * (0.7 + 0.5 * rough)), ((255, 214, 150), 1.1 * np.exp(-((far / 0.12) ** 2)))), 60, 0.6, ((150, 210, 255),)),
        speckle(sheet(((255, 214, 160), 0.55 * np.exp(-far * 5.5)), ((255, 250, 235), 0.8 * np.exp(-((far / 0.10) ** 2)))), 520, 0.24, ((255, 255, 255), (255, 224, 176), (190, 214, 255))),      # cumulo globular
        speckle(sheet(((70, 120, 255), 0.75 * smooth(0.0, 0.7, rough + 0.35) * np.exp(-far * 2.4))), 70, 0.36, ((214, 232, 255), (255, 255, 255)), 0.7),                                       # cumulo abierto, con su bruma
        speckle(sheet(((255, 74, 132), 0.95 * smooth(-0.1, 0.55, rough) * np.exp(-far * 1.9)), ((255, 170, 84), 0.7 * smooth(0.1, 0.6, -rough) * np.exp(-far * 2.6)),
                      ((90, 220, 255), 0.6 * np.exp(-(((far - 0.42 + 0.22 * rough) / 0.07) ** 2)))), 50, 0.4, ((255, 255, 255),)),                                                             # nebulosa
    ]
    out = np.zeros((3 * LIGHTS, 4 * LIGHTS, 3))
    for k, cell in enumerate(cells):
        cell = np.clip(np.rint(cell / 13) * 13, 0, 255)
        out[k // 4 * LIGHTS:(k // 4 + 1) * LIGHTS, k % 4 * LIGHTS:(k % 4 + 1) * LIGHTS] = cell
    # las estrellas, en blanco (el color se lo da RiftSky), en cuadros de 16: punto, cruz y cruz grande con halo
    c = np.abs(np.arange(15) - 7)
    cx, cy = np.meshgrid(c, c)
    for k, (rays, halo) in enumerate(((1.0, 1.0), (4.0, 1.6), (7.5, 2.6))):
        cross = np.where((cx == 0) | (cy == 0), np.clip(1 - np.maximum(cx, cy) / rays, 0, 1) ** 1.1, 0)
        star = np.maximum(cross, 0.80 * np.exp(-(np.hypot(cx, cy) / halo) ** 2))
        out[2 * LIGHTS:2 * LIGHTS + 15, k * 16:k * 16 + 15] = np.rint(np.clip(star, 0, 1) * 16)[..., None] / 16 * 255
    # la fugaz: la cabeza a la derecha y la cola que se apaga
    tail = np.linspace(0, 1, 64)[None] ** 2 * np.clip(1 - np.abs(np.arange(5) - 2)[:, None] / (0.6 + 1.9 * np.linspace(0, 1, 64)[None]), 0, 1)
    out[2 * LIGHTS + 32:2 * LIGHTS + 37, :64] = np.rint(tail * 16)[..., None] / 16 * np.array((226, 238, 255))
    # el cometa, al lado: la cabeza verdosa a la derecha, la cola de gas derecha y azul, y la de polvo, ancha, dorada y torcida
    cy, cx = np.mgrid[0:32, 0:192]
    back = np.clip((176 - cx) / 176, 0, 1)                  # 0 en la cabeza, 1 en la punta de la cola
    behind = smooth(182, 172, cx)
    comet = np.zeros((32, 192, 3))
    grit = 0.82 + 0.35 * fbm(np.stack([cx / 9.0, cy / 2.6, np.full(cx.shape, 3.3)], -1), 3)
    dust = np.exp(-(((cy - 16.5 - 9 * back ** 1.6) / (1.8 + 6.5 * back ** 0.8)) ** 2)) * (1 - back) ** 1.5 * behind * grit
    gas = np.exp(-(((cy - 15.5 + 5 * back) / (1.0 + 1.6 * back)) ** 2)) * (1 - back) ** 0.9 * behind * grit
    comet = screen(comet, (255, 214, 150), 0.62 * dust)
    comet = screen(comet, (110, 170, 255), 0.85 * gas)
    head = np.hypot(cx - 176, cy - 15.5)
    comet = screen(comet, (120, 255, 214), 0.75 * np.exp(-((head / 6.0) ** 2)))
    comet = screen(comet, (255, 255, 255), 1.0 * np.exp(-((head / 2.4) ** 2)))
    out[2 * LIGHTS + 32:, 64:] = np.clip(np.rint(comet / 11) * 11, 0, 255)
    return out


def hell(d, RIFT, seed):
    v, angle, _, warp = flames(d, RIFT)
    up = d[..., 1]
    # techo de tormenta: masas negras con el borde de abajo encendido
    q = d + 0.16 * warp
    size = np.array([2.6, 5.6, 2.6])
    mass = fbm(q * size + 800, 6, 0.56)
    under = fbm((q + np.array([0, 0.085, 0])) * size + 800, 6, 0.56)
    ember = np.exp(-angle * 1.25)
    low = np.exp(-(((up - 0.05) / 0.22) ** 2))
    lit = np.clip((under - mass) * 1.1, -0.3, 0.55)                            # la panza de cada nube, encendida desde abajo
    open_ = smooth(0.10, -0.55, mass)                                          # los claros entre nube y nube
    fire = 0.17 + 0.11 * open_ + 0.44 * lit * (0.45 + 0.7 * low + 0.6 * ember) + 0.40 * ember * open_ + 0.20 * low * (0.35 + 0.65 * open_) * (0.45 + np.exp(-angle * 0.8))
    fire += 0.30 * np.exp(-((angle / 0.30) ** 2)) * (0.35 + 0.65 * open_) - 0.10 * smooth(0.25, 0.95, up) * (1 - ember)
    # la brasa: una franja fina y muy clara al ras del horizonte
    fire += 0.62 * np.exp(-(((up - 0.014 - 0.02 * warp[..., 1]) / 0.032) ** 2)) * (0.30 + 0.90 * np.exp(-angle * 1.3)) * (0.72 + 0.28 * open_)
    col = ramp(STORM, fire)
    # el cian de antes: vetas y claros entre las nubes, mas fuerte lejos de la brasa
    cold = smooth(0.16, 0.40, fbm(d * 1.5 + 0.5 * warp + 900, 5) + 0.42 * smooth(0.6, 2.3, angle) - 0.16)
    pale = ramp(CYAN, np.clip(0.07 + 0.42 * v + 0.55 * lit + 0.20 * open_, 0, 0.86))
    col = mix(col, pale, 0.90 * cold * (1 - 0.85 * np.exp(-((angle / 0.55) ** 2))) * (1 - 0.75 * np.exp(-(((up - 0.015) / 0.05) ** 2))))
    col = mix(col, (13, 5, 8), smooth(-0.02, -0.26, up))
    return col, None, None


def window(i, p, reach):
    """El pedazo de esa cara donde puede haber algo a menos de reach de p; None si queda para otro lado."""
    f, right, top = (np.array(v, float) for v in FACES[i])
    front = (f * p).sum()
    if front < 0.30:
        return None
    x, y = ((right * p).sum() / front + 1) / 2 * N, (1 - (top * p).sum() / front) / 2 * N
    r = reach * 2.0 * N + 2
    x0, x1, y0, y1 = int(max(0, x - r)), int(min(N, x + r + 1)), int(max(0, y - r)), int(min(N, y + r + 1))
    return None if x0 >= x1 or y0 >= y1 else (slice(y0, y1), slice(x0, x1))


def bolts(dirs, seed):
    """Rayos ramificados: nucleo casi blanco y halo cian con algo de rojo. Devuelve color y opacidad por cara."""
    r = np.random.default_rng(seed)
    heat = [np.zeros((N, N)) for _ in dirs]
    halo = [np.zeros((N, N)) for _ in dirs]

    def point(a, e):
        return np.array([np.cos(e) * np.cos(a), np.sin(e), np.cos(e) * np.sin(a)])

    def line(p, q, power):
        way = q - p
        for i in range(len(dirs)):
            w = window(i, p, 0.20)
            if w is None:
                continue
            d = dirs[i][w]
            t = np.clip(((d - p) @ way) / (way @ way), 0, 1)
            far = np.sqrt(((d - p - t[..., None] * way) ** 2).sum(-1))
            heat[i][w] = np.maximum(heat[i][w], power * smooth(0.0118 * (0.45 + 0.55 * power), 0.002, far))
            halo[i][w] = np.maximum(halo[i][w], power * np.exp(-far / 0.045) * smooth(0.20, 0.10, far))

    def run(a, e, drift, fall, steps, power, depth):
        """Quebrado: tramos rectos cortos, cada uno torcido hacia un lado o el otro."""
        for k in range(steps):
            long = r.uniform(0.035, 0.075)
            kink = r.normal(0, 0.75)
            na = a + (drift + kink) * long / max(0.3, np.cos(e))
            ne = e - (fall + r.normal(0, 0.45)) * long
            if ne < 0.02:
                return
            left = power * (1 - 0.65 * k / steps)
            line(point(a, e), point(na, ne), left)
            a, e = na, ne
            if depth and r.random() < 0.34:
                run(a, e, drift + r.choice((-1, 1)) * r.uniform(0.8, 1.7), fall * r.uniform(0.2, 0.9), int(steps * r.uniform(0.25, 0.55)), left * 0.66, depth - 1)
    for k in range(7):
        a = 2 * np.pi * (k + r.uniform(-0.3, 0.3)) / 7
        run(a, r.uniform(0.55, 0.95), r.choice((-1, 1)) * r.uniform(0.5, 1.4), r.uniform(0.35, 0.95), int(r.integers(11, 17)), 1.0, 2)
    out = []
    for core, glow in zip(heat, halo):
        color = np.broadcast_to(np.array((214, 74, 66), float), core.shape + (3,))
        color = mix(mix(color, (96, 214, 226), smooth(0.10, 0.42, glow)), (236, 255, 255), smooth(0.25, 0.75, core))
        out.append((color, np.clip(np.maximum(core * 1.25, 0.62 * glow ** 1.3), 0, 1)))
    return out


def dither(col, levels):
    h, w = col.shape[:2]
    step = 255 / levels
    return np.clip(np.rint(col / step + (BAYER[np.arange(h)[:, None] % 4, np.arange(w)[None] % 4] * 0.85)[..., None]) * step, 0, 255)


def strands(dirs, seed, count, joined=False):
    """Tentaculos: ramas torcidas que bajan de lo alto y se afinan hacia el horizonte. Cada uno con su luz y el borde en sombra. count: cuantos troncos; joined: salen todos del mismo punto, arriba de todo."""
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
            for i in range(len(dirs)):
                w = window(i, p, thick)
                if w is None:
                    continue
                near = np.sqrt(((dirs[i][w] - p) ** 2).sum(-1)) / thick
                hit = near < np.minimum(axis[i][w], 1)
                axis[i][w][hit] = near[hit]
                color[i][w][hit] = tone + 0.12 * np.sin(k * 0.17 + a * 9)
            if depth and r.random() < 0.045:
                young.append((a, e, thick * 0.62, length * (1 - t) * r.uniform(0.35, 0.8), depth - 1, np.clip(tone + r.uniform(-0.2, 0.2), 0.4, 1)))
        for i in range(len(dirs)):
            hit = axis[i] < 1
            alpha[i][hit] = 1
            shade[i][hit] = (np.clip(color[i], 0.36, 1) * np.where(axis[i] > 0.66, 0.6, np.where(axis[i] > 0.36, 0.84, 1)))[hit]
        for y in young:
            limb(*y)
    for k in range(count):
        a = 2 * np.pi * (k + r.uniform(-0.35, 0.35)) / count
        if joined:
            limb(a, np.pi / 2 - 0.004, 0.7 * r.uniform(0.040, 0.052), 0.7 * r.uniform(1.35, 1.75), 2, r.uniform(0.42, 1))  # los de Heaven, un 30% mas chicos
        else:
            limb(a, r.uniform(0.95, 1.35), r.uniform(0.016, 0.042), r.uniform(0.7, 1.5), 2, r.uniform(0.42, 1))
    return alpha, shade


def paste(name, faces):
    """Guarda una capa con transparencia: color y opacidad de cada cara."""
    out = np.zeros((2 * N, 3 * N, 4))
    for i, (color, power) in enumerate(faces):
        y, x = i // 3 * N, i % 3 * N
        out[y:y + N, x:x + N, :3] = color
        out[y:y + N, x:x + N, 3] = np.round(np.clip(power, 0, 1) * 20) / 20 * 255
    Image.fromarray(out.astype(np.uint8), "RGBA").save(os.path.join(OUT, name + ".png"))


def main():
    os.makedirs(OUT, exist_ok=True)
    s = (np.arange(N) + 0.5) / N * 2 - 1
    dirs = []
    for f, r, u in FACES:
        d = np.array(f, float) + s[None, :, None] * np.array(r, float) - s[:, None, None] * np.array(u, float)
        dirs.append(d / np.linalg.norm(d, axis=-1, keepdims=True))
    # tint: el color del tentaculo en la sombra y en la luz
    only = sys.argv[1:] or ["heaven", "hell"]
    for name, scene, rift, seed, count, tint in (("heaven", heaven, (0.35, 0.16, -1), 77, 4, ((1, 0, 2), (13, 10, 17))), ("hell", hell, (-0.8, 0.20, 0.6), 41, 17, ((1, 0, 1), (9, 7, 10)))):
        if name not in only:
            continue
        sky, web = np.zeros((2 * N, 3 * N, 3)), np.zeros((2 * N, 3 * N, 4))
        alpha, shade = strands(dirs, seed, count, name == "heaven")
        for i, d in enumerate(dirs):
            y, x = i // 3 * N, i % 3 * N
            col, veil, arms = scene(d, unit(rift), 5)
            col = dither(col, 22)
            if veil is not None:
                stars(col, d, veil, 900 + i, 0.040, 1.8)
                stars(col, d, 1 - arms * 0.9, 950 + i, 0.045, 1.4)
            sky[y:y + N, x:x + N] = col
            light = (np.round(shade[i] * 12) / 12)[..., None]
            web[y:y + N, x:x + N, :3] = np.array(tint[0]) * (1 - light) + light * np.array(tint[1])
            web[y:y + N, x:x + N, 3] = alpha[i] * 255
        Image.fromarray(sky.astype(np.uint8)).save(os.path.join(OUT, name + "_sky.png"))
        Image.fromarray(web.astype(np.uint8), "RGBA").save(os.path.join(OUT, name + "_strands.png"))
        low = np.concatenate([sky[N // 2 - 6:N // 2 + 6].reshape(-1, 3), sky[N + N // 2 - 6:N + N // 2 + 6, :N].reshape(-1, 3)]).mean(0)
        print(name, "color del horizonte (para la niebla): 0x%02X%02X%02X" % tuple(int(c) for c in low), int(low[0]) * 65536 + int(low[1]) * 256 + int(low[2]))
    if "heaven" in only:
        paste("heaven_clouds", [heaven_clouds(d, unit((0.35, 0.16, -1))) for d in dirs])
        Image.fromarray(lights().astype(np.uint8)).save(os.path.join(OUT, "heaven_lights.png"))
    if "hell" in only:
        paste("hell_bolts", bolts(dirs, 12))


if __name__ == "__main__":
    main()
