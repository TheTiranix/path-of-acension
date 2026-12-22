# Arma el modelo de Alecto: la furia de Bouguereau (el pelo de viboras, el brazo que acusa, los panos al viento, la antorcha en alto) con las alas altas de los vasos griegos,
# la sangre que llora segun los poetas y las plumas blancas que le arranco a Deiros cosidas sobre sus alas de murcielago.
# Uso: python tools/hell_models/alecto.py
import os
from PIL import Image, ImageDraw
from taller import *

MATERIALS = ('pale', 'fury', 'night', 'rag', 'drape', 'drape_rag', 'black', 'iron', 'gold', 'bone', 'eye', 'ember', 'scale_g', 'scale_r', 'membrane', 'web', 'feather', 'feather_d', 'wound', 'dark', 'flesh')
SIDES = {'up': None, 'down': None, 'north': None, 'south': None}


def plane(m, center, w, h, down, mat, z=0.0, tilt=0.0):
    """Un pano fino en el plano del ala, con el borde de abajo mirando hacia down=(x, y)."""
    a = math.degrees(math.atan2(down[0], -down[1])); m.cube(center[0] - w / 2, center[1] - h / 2, center[2] + z - 0.2, w, h, 0.4, mat, rot=(tilt, 0, -a), faces=THIN)


def wing(m, s, name):
    """Ala de murcielago (hueso, dedos y membrana rota) con las plumas robadas engrapadas encima."""
    P = lambda x, y, z: (s * x, y, z)
    shoulder, elbow, wrist = P(4, 48, 5), P(20, 60, 10), P(35, 87, 8); tips = [P(66, 112, 3), P(80, 86, 5), P(76, 56, 7), P(58, 32, 9)]; heel = P(26, 26, 11)
    m.bone(f'ala_{name}1', 'cuerpo', shoulder); bar(m, shoulder, elbow, 4.6, 5, 'dark', 2); bar(m, shoulder, elbow, 3, 5.6, 'bone', -5)
    m.bone(f'ala_{name}2', f'ala_{name}1', elbow); bar(m, elbow, wrist, 3.8, 4.2, 'dark', 2); bar(m, elbow, wrist, 2.4, 4.8, 'bone', -8); m.cube(elbow[0] - 2.8, elbow[1] - 2.8, elbow[2] - 2.8, 5.6, 5.6, 5.6, 'bone', rot=(0, 0, 40))
    web(m, elbow, heel, tips[3], 5, 21 + s); bar(m, elbow, heel, 1.4, 1.6, 'bone')
    m.bone(f'ala_{name}3', f'ala_{name}2', wrist); m.cube(wrist[0] - 2.6, wrist[1] - 2.6, wrist[2] - 2.6, 5.2, 5.2, 5.2, 'bone', rot=(0, 0, 20))
    bar(m, wrist, (wrist[0] - s * 3, wrist[1] + 11, wrist[2] - 5), 1.8, 2.2, 'black')                     # la una del ala
    for i, tip in enumerate(tips):
        knee = tuple(a + (b - a) * 0.52 + (0, 2.5 - i, 0)[k] for k, (a, b) in enumerate(zip(wrist, tip)))
        bar(m, wrist, knee, 2.4 - i * 0.2, 2.6 - i * 0.2, 'dark', 1); bar(m, knee, tip, 1.5, 1.7, 'bone', 0.6); m.cube(knee[0] - 1.6, knee[1] - 1.6, knee[2] - 1.6, 3.2, 3.2, 3.2, 'bone')
        if i: web(m, wrist, tips[i - 1], tip, 6, i * 7 + s)
    web(m, wrist, tips[3], elbow, 5, 43 + s, False)
    # las plumas de Deiros: cubren el borde de arriba y se abren hacia la punta
    def row(a, b, n, d0, d1, size, z, dark):
        for i in range(n):
            t = (i + 0.5) / n; root = [p + (q - p) * t for p, q in zip(a, b)]; ang = math.radians(d0 + (d1 - d0) * t); d = (s * math.sin(ang), -math.cos(ang)); L = size * (0.82 + 0.3 * rnd.random())
            c = (root[0] + d[0] * L * 0.42, root[1] + d[1] * L * 0.42, root[2]); plane(m, c, L * 0.30, L, d, 'feather_d' if i % dark == dark - 1 else 'feather', z - 0.25 * (i % 2), 4)
            if i % 2: m.cube(root[0] + d[0] * 2 - 0.9, root[1] + d[1] * 2 - 0.4, root[2] + z - 0.9, 1.8, 0.8, 0.9, 'iron', rot=(0, 0, 30 * s))
    m.to(f'ala_{name}1'); row(shoulder, elbow, 4, -4, 14, 19, -3, 4)
    m.to(f'ala_{name}2'); row(elbow, wrist, 6, 10, 48, 25, -2.8, 5); row(elbow, wrist, 5, 14, 52, 13, -3.6, 2)
    m.to(f'ala_{name}3'); row(wrist, tips[0], 8, 52, 112, 31, -2, 4); row(wrist, tips[0], 6, 56, 108, 15, -2.8, 3)


def web(m, o, a, b, n, seed, torn=True):
    """Membrana entre dos dedos que salen de o: tiras cada vez mas anchas, la ultima deshilachada."""
    for i in range(1 if n < 6 else 2, n + 1):
        t0, t1 = (i - 1) / n, i / n; t = (t0 + t1) / 2; p, q = [[u + (v - u) * t for u, v in zip(o, e)] for e in (a, b)]; mid = [(u + v) / 2 for u, v in zip(p, q)]; w = math.hypot(p[0] - q[0], p[1] - q[1]); out = (mid[0] - o[0], mid[1] - o[1])
        chord = (q[0] - p[0], q[1] - p[1]); d = (chord[1], -chord[0]); d = d if d[0] * out[0] + d[1] * out[1] > 0 else (-d[0], -d[1]); L = math.hypot(*d); d = (d[0] / L, d[1] / L)
        h = abs(out[0] * d[0] + out[1] * d[1]) / t / n * 1.12; last = i == n and torn
        if torn and i == n - 1 and seed % 3 == 0: continue                                            # una tira arrancada
        plane(m, (mid[0] + d[0] * (h * 0.4 if last else 0), mid[1] + d[1] * (h * 0.4 if last else 0), mid[2]), w * 0.98, h * (1.8 if last else 1), d, 'membrane' if last else 'web', 0.3 * (i % 2))


def boss():
    m = Model(); m.bone('raiz'); m.bone('cuerpo', 'raiz', (0, 36, 0), (13, 0, 0))
    def flesh(*a, **k): m.cube(*a, 'pale', **k)
    # ---- torso: tunica negra y coraza de hierro remendada
    m.cube(-5.2, 34, -3.6, 10.4, 8, 7.4, 'night'); m.cube(-7, 41, -4.4, 14, 10.4, 8.8, 'night'); m.cube(-6.2, 42, -5.6, 12.4, 6.6, 2, 'iron', rot=(-6, 0, 0)); m.cube(-4.8, 35.6, -4.6, 9.6, 6.4, 1.6, 'iron'); m.cube(-6.6, 48, -5.4, 13.2, 1.3, 2, 'gold')
    for k in range(3): m.cube(-5.2, 36 + k * 2.1, -5, 10.4, 0.8, 1, 'gold' if k == 1 else 'dark')
    flesh(-7.6, 49.6, -3.6, 15.2, 3, 7.2); flesh(-2.2, 51, -2.6, 4.4, 5.4, 4.8)
    for s in (-1, 1): m.cube(s * 4 - 3, 50.8, -4.2, 6, 1, 1.4, 'bone', rot=(0, 0, s * 9))
    for i in range(9):                                                                                # gorguera de plumas negras
        a = math.radians(-120 + i * 30); m.cube(6.8 * math.sin(a) - 2.4, 42.6, -5.4 * math.cos(a) - 0.2 + 0.4, 4.8, 11, 0.4, 'feather_d', faces=THIN, rot=(-26 * math.cos(a), -math.degrees(a), 0), pivot=(6.8 * math.sin(a), 53, -5.4 * math.cos(a)))
    # ---- cinturon: una vibora viva
    ring = [(7.4 * math.sin(math.radians(a)), 33.6 + a * 0.006, -5.6 * math.cos(math.radians(a))) for a in range(-20, 341, 45)]
    snake(m, [*ring, (-1.5, 34.4, -7.5), (2, 33, -10)], 20, 1.5, 'scale_g')
    # ---- pollera: capas de trapo que no tocan el piso
    m.bone('falda', 'cuerpo', (0, 34, 0)); m.cube(-6.4, 27, -4.6, 12.8, 7.4, 9.4, 'night'); m.cube(-7.6, 18, -5.2, 15.2, 15, 0.5, 'rag', faces=THIN, rot=(-7, 0, 0), pivot=(0, 33, -5)); m.cube(-8, 14, 5, 16, 19, 0.5, 'rag', faces=THIN, rot=(12, 0, 0), pivot=(0, 33, 5))
    for s in (-1, 1): m.cube(s * 7 - 0.25, 15, -5, 0.5, 18, 10.4, 'rag', faces=SIDES, rot=(0, 0, -s * 9), pivot=(s * 7, 33, 0)); m.cube(s * 4.6 - 4, 6, -5.4, 8, 27, 0.5, 'rag', faces=THIN, rot=(-3, -s * 24, -s * 5), pivot=(s * 5, 33, -5))
    m.bone('falda_baja', 'falda', (0, 24, 5)); m.cube(-9, -12, 6.4, 18, 42, 0.5, 'rag', faces=THIN, rot=(18, 0, 0), pivot=(0, 30, 6)); m.cube(-7, -4, 5.4, 14, 34, 0.5, 'drape_rag', faces=THIN, rot=(12, 0, 3), pivot=(0, 30, 6))
    for s in (-1, 1): m.cube(s * 8 - 3.6, -5, 3, 7.2, 36, 0.5, 'rag', faces=THIN, rot=(13, s * 38, -s * 8), pivot=(s * 7, 30, 3))
    # ---- piernas flacas con garras de ave de rapina
    for s, name in ((-1, 'der'), (1, 'izq')):
        x = s * 3.5; m.bone('pierna_' + name, 'cuerpo', (x, 30, 0), (10 - s * 12, 0, s * -4)); flesh(x - 2.6, 17, -2.8, 5.2, 14, 5.6)
        m.bone('canilla_' + name, 'pierna_' + name, (x, 17.6, 0), (26, 0, 0)); flesh(x - 2, 8, -2.2, 4, 10.4, 4.6); m.cube(x - 2.3, 14, -3.2, 4.6, 4.4, 2, 'iron'); m.cube(x - 1.7, 2, -1.9, 3.4, 8, 3.8, 'dark')
        m.bone('garra_' + name, 'canilla_' + name, (x, 3, 0), (-20, 0, 0))
        for t in (-1, 0, 1): bar(m, (x, 2.6, 0), (x + t * 4, 0.6, -6.4), 1.8, 2, 'dark', 0.6); bar(m, (x + t * 4, 0.9, -6), (x + t * 5.2, -3, -9.6), 1.2, 1.5, 'bone', 0.4)
        bar(m, (x, 2.4, 0), (x, 0.8, 4.4), 1.6, 1.8, 'dark'); bar(m, (x, 1, 4), (x, -2.8, 6), 1.1, 1.3, 'bone')
    # ---- panos de Bouguereau: cruzan el pecho y vuelan atras
    m.to('cuerpo'); m.cube(-8.6, 41, -6.4, 17.2, 5, 1.4, 'drape', rot=(0, 0, -36)); m.cube(3.2, 49.6, -5, 6, 3.4, 10.4, 'drape', rot=(0, 0, 16)); m.cube(-8, 31, -6, 10, 6, 11.6, 'drape', rot=(0, 0, -16))
    for s, name in ((-1, 'der'), (1, 'izq')):
        m.bone(f'velo_{name}1', 'cuerpo', (s * 6, 50, 5), (52, -s * 30, 0)); m.cube(s * 6 - 4.5, 31, 5, 9, 20, 0.5, 'drape', faces=THIN); m.bone(f'velo_{name}2', f'velo_{name}1', (s * 6, 32, 5), (20, 0, 0)); m.cube(s * 6 - 5, 5, 5, 10, 28, 0.5, 'drape_rag', faces=THIN)
    head(m)
    # ---- brazos: el derecho levanta la antorcha, el izquierdo acusa
    def arm(name, s, rest, bend):
        x = s * 9.4; m.bone('brazo_' + name, 'cuerpo', (s * 8, 50.4, 0), rest); flesh(x - 2.4, 37, -2.5, 4.8, 15, 5); m.cube(x - 3, 47, -3.1, 6, 5.6, 6.2, 'iron'); m.cube(x - 3.3, 46.4, -3.4, 6.6, 1.2, 6.8, 'gold')
        m.bone('antebrazo_' + name, 'brazo_' + name, (x, 37.6, 0), bend); flesh(x - 2, 24.6, -2.1, 4, 14, 4.2); m.cube(x - 2.5, 26, -2.6, 5, 1.4, 5.2, 'iron'); m.cube(x - 2.5, 34, -2.6, 5, 1.2, 5.2, 'iron'); flesh(x - 2.1, 21, -2.3, 4.2, 4, 4.6)
        m.cube(x - 2.6, 24, 1.9, 5.2, 13, 0.5, 'rag', faces=THIN, rot=(10, 0, 0)); return x
    x = arm('der', -1, (-10, 0, 136), (0, 0, 26))
    for t in range(3): m.cube(x + 0.6, 18.4, -2 + t * 1.5, 1.4, 3.6, 1.2, 'pale', rot=(0, 0, 24)); m.cube(x + 1.2, 17, -1.9 + t * 1.5, 0.9, 2.4, 0.9, 'black', rot=(0, 0, 40))
    torch(m, x)
    x = arm('izq', 1, (-92, 0, -14), (-4, 0, 0)); tip = (x, 21, -0.4)
    flesh(x - 0.8, 13.6, -2, 1.6, 8, 1.6); m.cube(x - 0.6, 9.4, -1.8, 1.2, 4.8, 1.2, 'black')                                                              # el dedo que senala
    for t in range(3): m.cube(x - 1.6 + t * 0.2, 17.8, -0.4 + t * 1.2, 3, 3.6, 1.1, 'pale', rot=(-46, 0, 0))
    coil = [(x + 3.1 * math.cos(i * 0.9), 36 - i * 1.5, 3.3 * math.sin(i * 0.9)) for i in range(9)]; snake(m, [*coil, (x + 4, 21, -4), (x + 3, 16, -6)], 16, 1.2, 'scale_r')
    wing(m, -1, 'der'); wing(m, 1, 'izq')
    return m


def head(m):
    z = -7
    m.bone('cabeza', 'cuerpo', (0, 54, -1), (-10, 0, 0))
    m.cube(-5, 54.4, z, 10, 12, 10.4, 'pale', faces={'north': 'fury'}); m.cube(-3.6, 52.6, z + 0.6, 7.2, 2.4, 6, 'pale'); m.cube(-0.8, 58.6, z - 1.2, 1.6, 3.8, 1.6, 'pale', rot=(-12, 0, 0))
    for s in (-1, 1):
        m.cube(s * 2.8 - 2.3, 62.6, z - 0.9, 4.6, 1.2, 1.4, 'pale', rot=(0, 0, -s * 20)); m.cube(s * 4.3 - 0.9, 57.6, z - 0.6, 1.8, 1.8, 2, 'pale', rot=(0, 0, -s * 24)); m.cube(s * 5.6 - 0.7, 59, z + 4.6, 1.4, 5.4, 2.4, 'pale', rot=(24, 0, -s * 20))
        m.cube(s * 5.3 - 0.8, 53, z + 2.6, 1.6, 13, 8, 'night'); m.cube(s * 5.7 - 0.25, 43, z + 2, 0.5, 22, 8, 'rag', faces=SIDES, rot=(0, 0, s * 9), pivot=(s * 5.6, 65, z + 6)); m.cube(s * 4.6 - 1, 60, z - 0.3, 2, 7, 3, 'night', rot=(0, 0, -s * 10))
    m.cube(-5.5, 64.8, z - 0.3, 11, 2.8, 11.4, 'night'); m.cube(-5.4, 54, z + 9.4, 10.8, 12, 2.4, 'night')
    m.bone('melena', 'cabeza', (0, 65, z + 11)); m.cube(-6.4, 38, z + 11.4, 12.8, 28, 0.5, 'rag', faces=THIN, rot=(-16, 0, 0), pivot=(0, 66, z + 11)); m.cube(-4.6, 32, z + 12.4, 9.2, 33, 0.5, 'rag', faces=THIN, rot=(-26, 0, 5), pivot=(0, 65, z + 11))
    # el pelo de viboras: abierto como corona
    hair = ((-3.4, -1, -62, 1), (3.4, -1, 62, 1), (0, 0.5, 0, 1.12), (-2, 2, -28, 1.2), (2, 2, 28, 1.2), (-4.6, 4, -92, 0.95), (4.6, 4, 92, 0.95), (-2.6, 7, -46, 1.15), (2.6, 7, 46, 1.15), (0, 9, 8, 1.25), (-4.6, 8.4, -118, 1), (4.6, 8.4, 118, 1))
    for i, (x, dz, lean, k) in enumerate(hair):
        a = math.radians(lean); u, v = math.sin(a), math.cos(a); p = (x, 66 + min(0, v * 3), z + 1 + dz); back = dz * 0.35
        snake(m, [p, (x + u * 5 * k, p[1] + (v * 5 + 1) * k, p[2] + back), (x + (u * 8 - v * 3) * k, p[1] + (v * 9 + u * 2) * k + 1, p[2] + back + 2), (x + (u * 13 + v * 1) * k, p[1] + (v * 13) * k + 2, p[2] + back - 1), (x + (u * 16) * k, p[1] + (v * 14) * k + 3, p[2] + back - 6)],
              7, 1.15, 'scale_g' if i % 3 else 'scale_r', (f'sierpe{i + 1}_', 'cabeza', 4), 26)


def torch(m, x):
    """La antorcha: el ojo de Deiros enjaulado que arde en la punta, con dos viboras subiendo por el palo. Esta dibujada para abajo porque el brazo va levantado."""
    m.bone('antorcha', 'antebrazo_der', (x, 21, 0), (0, 0, 12)); m.cube(x - 1.2, -14, -1.2, 2.4, 46, 2.4, 'dark'); m.cube(x - 1.8, 30.6, -1.8, 3.6, 3, 3.6, 'gold'); m.cube(x - 0.8, 33.4, -0.8, 1.6, 4.6, 1.6, 'iron')
    for y in (-1, 10): m.cube(x - 1.8, y, -1.8, 3.6, 1.4, 3.6, 'gold')
    for k in (0, math.pi):
        pts = [(x + 2.3 * math.cos(k + i * 0.95), 16 - i * 2.5, 2.3 * math.sin(k + i * 0.95)) for i in range(12)]; pts.append((x + 6 * math.cos(k), -15, 6 * math.sin(k) - 1)); snake(m, pts, 20, 1.0, 'scale_g' if k else 'scale_r')
    m.cube(x - 4, -17, -4, 8, 3.6, 8, 'iron'); m.cube(x - 5.4, -27.6, -5.4, 10.8, 10.8, 10.8, 'wound', faces={f: 'eye' for f in ('north', 'south', 'east', 'west')})
    for u in (-1, 1):
        for v in (-1, 1): m.cube(x + u * 5.8 - 0.8, -29, v * 5.8 - 0.8, 1.6, 14, 1.6, 'iron', rot=(-v * 5, 0, -u * 5)); m.cube(x + u * 5 - 0.7, -34.6, v * 5 - 0.7, 1.4, 6.6, 1.4, 'iron', rot=(v * 20, 0, u * 20))
    m.cube(x - 6.8, -23.4, -6.8, 13.6, 1.4, 13.6, 'iron', faces={'up': None, 'down': None})
    m.bone('llama', 'antorcha', (x, -26, 0))
    for i, (dx, dz, h) in enumerate(((-3.6, -3, 9), (3.4, -3.2, 11), (0, -0.4, 17), (-3.2, 3.2, 12), (3.4, 3, 8), (0.4, -4.6, 7))): m.cube(x + dx - 1.3, -27 - h, dz - 1.3, 2.6, h, 2.6, 'ember', rot=(dz * 3, 0, -dx * 3)); m.cube(x + dx * 0.7 - 0.7, -30 - h, dz * 0.7 - 0.7, 1.4, 4, 1.4, 'ember', rot=(dz * 3, 0, -dx * 3))


def animations():
    zero = (0, 0, 0)
    f = lambda *frames: {'rotation': keys((0, *zero), *frames)}
    p = lambda *frames: {'position': keys((0, *zero), *frames)}
    end = lambda t: (t, *zero)
    hold = lambda L, *r: {'rotation': keys((0, *r), (L, *r))}
    S = (('der', -1), ('izq', 1))
    def wings(*frames):            # (tiempo, cuanto suben, cuanto van adelante): las dos alas a la vez
        out = {}
        for name, s in S:
            out[f'ala_{name}1'] = f(*[(t, 0, s * fw, -s * up) for t, up, fw in frames]); out[f'ala_{name}2'] = f(*[(t, 0, s * fw * .5, -s * up * .4) for t, up, fw in frames]); out[f'ala_{name}3'] = f(*[(t, 0, s * fw * .6, -s * up * .5) for t, up, fw in frames])
        return out
    def flap(L, k, fw=0.0, low=0.0):   # aleteo continuo: la punta llega tarde
        out = {}
        for name, s in S:
            for j, (a, ph) in enumerate(((16, 0), (9, -.12), (13, -.22))): out[f'ala_{name}{j + 1}'] = {'rotation': wave(L, y=s * a * .6 * k, z=-s * a * k, phase=ph, base=(0, s * fw, s * low))}
        return out
    def cloth(L, k=1.0):
        out = {f'sierpe{i + 1}_{j}': {'rotation': wave(L, x=9 * k, y=5 * k, z=11 * k, phase=i * .19 - j * .2)} for i in range(12) for j in (1, 2)}
        out.update(falda={'rotation': wave(L, x=4 * k, z=2, base=(3 * k, 0, 0))}, falda_baja={'rotation': wave(L, x=8 * k, z=3, phase=-.15, base=(5 * k, 0, 0))}, melena={'rotation': wave(L, x=5 * k, z=3, phase=.1)}, cabeza={'rotation': wave(L, x=3, y=5, z=2, phase=.2)},
                   llama={'rotation': wave(L, x=6, z=7, phase=.3)}, **{f'velo_{n}{j}': {'rotation': wave(L, x=11 * k, z=6 * k, phase=.2 * j + .3 * (s > 0))} for n, s in S for j in (1, 2)})
        return out
    legs = lambda L, a, b: {'pierna_der': {'rotation': wave(L, x=4, base=(a, 0, 0))}, 'pierna_izq': {'rotation': wave(L, x=4, phase=.25, base=(a, 0, 0))}, 'canilla_der': {'rotation': wave(L, x=5, phase=.1, base=(b, 0, 0))}, 'canilla_izq': {'rotation': wave(L, x=5, phase=.35, base=(b, 0, 0))}}
    return {
        # dormida en el nido, envuelta en sus alas como un murcielago
        'animation.alecto.dormir': anim(5, True, **{**cloth(5, .25), **{f'ala_{n}{j}': {'rotation': wave(5, y=s * 1.5, base=(0, s * y, -s * z))} for n, s in S for j, y, z in ((1, 38, -6), (2, 26, 34), (3, 34, -92))}, 'llama': {'rotation': wave(5, x=4, z=5), 'scale': keys((0, .55, .45, .55), (2.5, .5, .36, .5), (5, .55, .45, .55))}, 'cuerpo': {'rotation': wave(5, x=1.5, base=(20, 0, 0)), 'position': keys((0, 0, -9, 0), (5, 0, -9, 0))},
                                         'cabeza': hold(5, 34, 0, 0), 'brazo_der': hold(5, -40, 0, -124), 'antebrazo_der': hold(5, -96, 0, -20), 'antorcha': hold(5, -20, 0, -10), 'brazo_izq': hold(5, 46, 0, -4), 'antebrazo_izq': hold(5, -84, 0, 30),
                                         'pierna_der': hold(5, -88, 0, 0), 'pierna_izq': hold(5, -76, 0, 0), 'canilla_der': hold(5, 92, 0, 0), 'canilla_izq': hold(5, 92, 0, 0), 'garra_der': hold(5, -20, 0, 0), 'garra_izq': hold(5, -20, 0, 0)}),
        'animation.alecto.flotar': anim(3, True, raiz={'position': wave(3, y=2.5, phase=.25)}, cuerpo={'rotation': wave(3, x=2, z=1.5)}, brazo_der={'rotation': wave(3, x=5, z=5)}, brazo_izq={'rotation': wave(3, x=4, y=5, phase=.3)}, **flap(3, 1), **legs(3, 4, 6), **cloth(3)),
        'animation.alecto.volar': anim(1, True, raiz={'position': wave(1, y=2.5, phase=.3)}, cuerpo={'rotation': wave(1, x=3, base=(38, 0, 0))}, brazo_der={'rotation': wave(1, x=5, base=(20, 0, -34))}, brazo_izq={'rotation': wave(1, x=4, base=(-26, 0, 0))}, **flap(1, 1.5, -8, 15), **{**legs(1, 26, 16), **cloth(1, 1.7), 'cabeza': {'rotation': wave(1, x=2, base=(-34, 0, 0))}}),
        # se cierra como un halcon y cae con las garras adelante
        'animation.alecto.picada': anim(1.4, False, cuerpo=f((.35, -34, 0, 0), (.6, 62, 0, 0), (1, 20, 0, 0), end(1.4)), cabeza=f((.35, 16, 0, 0), (.6, -48, 0, 0), (1, -20, 0, 0), end(1.4)), **wings((.35, 8, -14), (.6, -12, -46), (1, -4, 22), (1.4, 0, 0)),
                                        **{f'pierna_{n}': f((.35, 10, 0, 0), (.7, -20, 0, 0), (1, -84, 0, 0), end(1.4)) for n, _ in S}, **{f'canilla_{n}': f((.35, 20, 0, 0), (.7, 40, 0, 0), (1, -10, 0, 0), end(1.4)) for n, _ in S}, **{f'garra_{n}': f((.7, 30, 0, 0), (1, -40, 0, 0), end(1.4)) for n, _ in S}, brazo_der=f((.6, 34, 0, -30), end(1.4))),
        # barre con la antorcha y deja el arco de fuego
        'animation.alecto.antorchazo': anim(1.2, False, cuerpo=f((.4, -10, -42, 0), (.62, 18, 50, 0), (.8, 18, 54, 0), end(1.2)), cabeza=f((.4, 0, 30, 0), (.62, 0, -34, 0), end(1.2)), brazo_der=f((.4, 26, 0, 14), (.62, -56, 0, -74), (.8, -60, 0, -80), end(1.2)), antebrazo_der=f((.4, 0, 0, 20), (.62, 0, 0, -26), end(1.2)), antorcha=f((.4, 26, 0, 0), (.62, -34, 0, 0), end(1.2)), **wings((.4, 6, -20), (.62, -14, 18), (1.2, 0, 0))),
        # junta las alas adelante y las abre de golpe: salen volando las plumas
        'animation.alecto.plumas': anim(1.8, False, cuerpo=f((.7, 26, 0, 0), (.95, -26, 0, 0), (1.3, -22, 0, 0), end(1.8)), cabeza=f((.7, 18, 0, 0), (.95, -12, 0, 0), end(1.8)), **wings((.7, -10, 62), (.95, -8, -26), (1.3, -10, -22), (1.8, 0, 0)), brazo_izq=f((.7, 20, 0, 24), (.95, 40, 0, -50), end(1.8)), brazo_der=f((.7, -30, 0, -40), (.95, 10, 0, -20), end(1.8))),
        # el grito que marca a la presa
        'animation.alecto.grito': anim(2.2, False, raiz=p((.6, 0, 5, 0), (1.7, 0, 5, 0), end(2.2)), cuerpo=f((.4, 16, 0, 0), (.7, -22, 0, 0), (1.7, -22, 0, 0), end(2.2)), cabeza=f((.4, 20, 0, 0), (.7, -14, 0, 0), (.9, -14, 7, 0), (1.1, -14, -7, 0), (1.3, -14, 7, 0), (1.5, -14, -7, 0), (1.7, -14, 0, 0), end(2.2)), **wings((.4, -16, 34), (.7, -8, -12), (1.7, -10, -8), (2.2, 0, 0)),
                                       brazo_izq=f((.7, 14, 0, -8), (1.7, 14, 0, 8), end(2.2)), **{f'sierpe{i + 1}_1': f((.6, 0, 0, 0), (.8, -20, 0, 0), (1, 10, 0, 12), (1.2, -20, 0, -12), (1.4, 10, 0, 12), (1.7, -14, 0, 0), end(2.2)) for i in range(12)}),
        'animation.alecto.muerte': anim(3.6, 'hold_on_last_frame', raiz=p((.6, 0, 8, 0), (2.4, 0, -8, 0), (3.6, 0, -10, 0)), cuerpo=f((.6, -34, 0, 0), (1.6, -70, 24, 0), (2.4, -84, 20, 0), (3.6, -84, 20, 0)), cabeza=f((.6, -30, 0, 0), (2.4, -20, 26, 0), (3.6, -20, 26, 0)), **wings((.6, 8, -16), (1.6, 12, 46), (2.4, -8, -14), (3.6, -8, -14)),
                                        brazo_der=f((.6, 20, 0, 20), (2.4, 0, 0, -54), (3.6, 0, 0, -54)), brazo_izq=f((.6, 20, 0, -60), (2.4, 84, 0, -40), (3.6, 84, 0, -40)), pierna_der=f((.8, -30, 0, 0), (2.4, -10, 0, 0), (3.6, -10, 0, 0)), pierna_izq=f((.8, -50, 0, 0), (2.4, 6, 0, 0), (3.6, 6, 0, 0)), llama={'scale': keys((0, 1, 1, 1), (2, 1, 1, 1), (3, 0, 0, 0), (3.6, 0, 0, 0))}),
    }


def icon():
    """La Pluma: larga, negra con el borde de sangre, y la brasa de la antorcha en el canon."""
    im = Image.new('RGBA', (32, 32)); d = ImageDraw.Draw(im); edge = (18, 12, 18, 255)
    d.polygon([(29, 2), (30, 10), (25, 19), (16, 25), (9, 25), (8, 18), (14, 9), (22, 4)], fill=(52, 42, 54, 255), outline=edge)
    d.polygon([(29, 2), (30, 10), (25, 19), (16, 25), (20, 16)], fill=(128, 22, 30, 255)); d.line([(29, 4), (28, 11), (23, 18), (16, 23)], fill=(190, 44, 44, 255))
    for a, b in (((13, 12), (17, 14)), ((10, 17), (14, 18)), ((18, 7), (21, 10)), ((25, 17), (21, 15)), ((20, 22), (17, 19))): d.line([a, b], fill=edge)
    d.line([(4, 28), (10, 22), (20, 12), (28, 4)], fill=(222, 212, 192, 255), width=1); d.line([(4, 29), (10, 23)], fill=(222, 212, 192, 255), width=2)
    d.ellipse([1, 26, 6, 31], fill=(238, 118, 24, 255), outline=(120, 30, 16, 255)); d.point([(3, 28), (4, 28)], fill=(255, 232, 130, 255)); return im


if __name__ == '__main__':
    tex = use(*MATERIALS)
    save('alecto', boss(), tex, alive(animations(), 'animation.alecto.flotar'), 56, 30)
    icon().save(os.path.join(A, 'textures/item/pluma_de_alecto.png'))
