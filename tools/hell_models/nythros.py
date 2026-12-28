# Arma el modelo de Nythros, el archivista caido: los serafines de los mosaicos bizantinos (una cara tapada entre tres pares de alas, con ojos en las plumas) y Penemue, el angel
# caido del Libro de Enoc que enseño a escribir con tinta y papel. Las plumas de arriba le tapan la cara, las de abajo los pies, y en vez de cara tiene un ojo solo.
# Uso: python tools/hell_models/nythros.py
import os
from PIL import Image
import taller
from taller import *

K = 2.35                           # el modelo se dibuja en 105 unidades y se guarda en grande: es un dios
MATERIALS = ('tunica', 'tunica_rag', 'capucha', 'vacio', 'hielo', 'azul', 'pagina', 'pagina_rag', 'pluma', 'pluma_d', 'ojo', 'ojito', 'cuero', 'plata', 'tinta', 'piel', 'escrito')
taller.WHOLE = taller.WHOLE + ('pluma', 'pluma_d', 'ojo', 'ojito')
taller.SOFT = taller.SOFT + ('tunica_rag', 'pagina_rag')
SIDES = {'up': None, 'down': None, 'north': None, 'south': None}


def paint():
    """Los materiales de Nythros, sumados a los del taller."""
    old = taller.painters

    def more():
        P = old(); g = [[rnd.random() for _ in range(T + 1)] for _ in range(T + 1)]

        def n(x, y, s):
            x, y = x / s, y / s; a, b = int(x), int(y); u, v = x - a, y - b; at = lambda i, j: g[(b + j) % T][(a + i) % T]
            return (at(0, 0) * (1 - u) + at(1, 0) * u) * (1 - v) + (at(0, 1) * (1 - u) + at(1, 1) * u) * v
        q = lambda v, k: math.floor(v * k) / k

        def cloth(base):
            def f(x, y):
                fold = 0.5 + 0.5 * math.sin(x / 6 + 2.4 * n(x, y, 26)); return [v * (0.5 + 0.6 * q(fold, 5) + 0.16 * n(x, y, 2)) for v in base]
            return f
        robe = cloth((30, 58, 72))
        P['tunica'] = robe; P['capucha'] = cloth((22, 40, 52)); P['cuero'] = lambda x, y: [v * (0.6 + 0.5 * q(n(x, y, 6), 4)) for v in (74, 50, 38)]
        P['vacio'] = lambda x, y: (4, 5, 9); P['tinta'] = lambda x, y: [v * (0.7 + 0.5 * n(x, y, 7)) for v in (16, 15, 26)]
        P['plata'] = lambda x, y: [v * (0.6 + 0.5 * q(n(x, y, 5), 4)) for v in (172, 188, 200)]
        P['piel'] = lambda x, y: [v * (0.78 + 0.24 * q(n(x, y, 11), 5)) * (0.7 if abs(n(x, y, 17) - 0.5) < 0.016 else 1) for v in (126, 150, 166)]

        def ice(base, light):      # hielo: caras lisas con quiebres claros
            def f(x, y):
                a = abs(n(x, y, 19) - 0.5); b = abs(n(y, x, 27) - 0.5); k = 0.74 + 0.28 * q(n(x, y, 23), 4)
                return light if min(a, b) < 0.012 else [v * k for v in base]
            return f
        P['hielo'] = ice((120, 196, 224), (226, 248, 255)); P['azul'] = ice((46, 104, 176), (142, 206, 250))

        def line(x, y, rows, u0, u1):          # renglones de escritura: palabras de largo desparejo
            r, w = y // rows, x // 3
            return y % rows in (2, 3) and u0 < x < u1 and g[r * 7 % T][(w // 3 + r * 13) % T] > 0.22 and w % 3 != 2 or y % rows == 1 and u0 < x < u1 and x % 7 == r % 7
        def page(x, y):
            k = 0.82 + 0.2 * q(n(x, y, 15), 4); return [v * k for v in ((46, 40, 58) if line(x, y, 8, 6, 121) else (206, 196, 170))]
        P['pagina'] = page
        P['pagina_rag'] = lambda x, y: page(x, y) + [0 if y > 88 + 34 * g[40][x // 5] else 255]
        P['escrito'] = lambda x, y: [v * (0.9 + 0.2 * n(x, y, 8)) for v in ((150, 232, 240) if line(x, y, 10, 2, 125) else (18, 32, 44))]

        def rag(x, y):             # el ruedo: renglones que brillan y tela que se deshace en tiras
            strip = x // 9; end = 78 + 48 * g[31][strip] - 5 * abs(x % 9 - 4); c = robe(x, y)
            if 44 < y < 70 and line(x, y - 44, 9, 1, 126): c = (128, 214, 226)
            return list(c) + [0 if y > end or x % 9 == 0 and y > 80 else 255]
        P['tunica_rag'] = rag

        def feather(base, tip, eye):
            def f(x, y):           # pluma entera: canon, barbas, la punta escarchada y a veces un ojo
                u, v = (x - 63.5) / 63.5, y / 127; half = 0.88 * min(1, (v + 0.10) * 5) * (1 - max(0, v - 0.55) ** 2 * 4.2)
                if abs(u) > half or abs(u) > 0.22 and (y + int(abs(u) * 34)) % 41 < 3 or v > 0.99: return (0, 0, 0, 0)
                if eye:
                    a, b = u / 0.62, (v - 0.70) / 0.10; r = math.hypot(a, b)
                    if abs(b) < 1 - a * a: return (8, 6, 16) if abs(a) < 0.12 else (92, 230, 236) if r < 0.52 else (222, 236, 236)
                    if abs(b) < 1.35 - a * a: return (10, 14, 24)
                k = 0.66 + 0.3 * q(((y + abs(u) * 60) % 12) / 12, 3) + 0.12 * (1 - v); c = tip if v > 0.88 - 0.1 * n(x, y, 9) else base
                return [i * (0.5 if abs(u) < 0.05 else k) for i in c]
            return f
        P['pluma'] = feather((52, 74, 92), (196, 232, 244), False); P['pluma_d'] = feather((30, 38, 58), (120, 190, 220), True)

        def eye(slit):
            def f(x, y):
                u, v = (x - 63.5) / 63.5, (y - 63.5) / 63.5; r = math.hypot(u, v); a = math.atan2(v, u)
                if r > 0.99: return (0, 0, 0, 0)
                if abs(u) < slit * (1 - (v / 0.62) ** 2) and abs(v) < 0.62: return (3, 2, 8)
                if r < 0.66: return [c * (0.72 + 0.4 * q(abs(math.sin(a * 11 + 4 * n(x, y, 9))), 3)) for c in ((176, 250, 250) if r < 0.34 else (54, 190, 206) if r < 0.58 else (92, 74, 190))]
                if r < 0.72: return (12, 14, 30)
                return (150, 120, 200) if abs(math.sin(a * 7 + 3 * n(x, y, 12))) < 0.10 else [c * (1.08 - 0.3 * r) for c in (226, 236, 240)]
            return f
        P['ojo'] = eye(0.13); P['ojito'] = eye(0.20)
        return P
    taller.painters = more


def feather(m, root, ang, size, wide, mat, z, tilt=0.0):
    """Una pluma que sale de root hacia el angulo ang (0 = para abajo, 90 = para la izquierda del que mira)."""
    a = math.radians(ang); d = (math.sin(a), -math.cos(a)); c = (root[0] + d[0] * size * 0.45, root[1] + d[1] * size * 0.45)
    m.cube(c[0] - wide / 2, c[1] - size / 2, root[2] + z - 0.2, wide, size, 0.4, mat, rot=(tilt, 0, -math.degrees(math.atan2(d[0], -d[1]))), faces=THIN)


def wing(m, s, name, joints, spread, sizes, eyes, depth):
    """Un ala de dos huesos. joints: hombro, codo y punta; spread: angulo de las plumas en el hombro y en la punta; sizes: largo de las plumas en cada tramo."""
    P = [(s * x, y, z) for x, y, z in joints]; cuts = ((P[0], P[1], 0, 0.42), (P[1], P[2], 0.42, 1))
    for j, (a, b, t0, t1) in enumerate(cuts):
        m.bone(f'ala_{name}{j + 1}', f'ala_{name}{j}' if j else 'cuerpo', a); thick = 3.6 - j * 1.1
        bar(m, a, b, thick, thick * 1.1, 'azul', 1.2); bar(m, a, b, thick * 0.6, thick * 1.35, 'plata', -4)
        count = max(3, round(math.dist(a, b) / 3.3))
        for layer, (k, w, mat) in enumerate(((1.0, 0.27, 'pluma'), (0.62, 0.34, 'pluma'), (0.34, 0.5, 'pluma'))):
            for i in range(count):
                t = (i + 0.5 * (layer % 2) + 0.3) / count; t = min(t, 0.98); g = t0 + (t1 - t0) * t; root = [p + (q - p) * t for p, q in zip(a, b)]
                size = (sizes[0] + (sizes[1] - sizes[0]) * g) * k * (0.88 + 0.2 * rnd.random()); ang = spread[0] + (spread[1] - spread[0]) * g
                watch = layer == 0 and (i + j) % eyes == 1
                feather(m, root, s * ang, size, size * w * (1.25 if watch else 1), 'pluma_d' if watch or layer == 0 and i % 3 == 0 else mat, depth * (0.4 + layer * 0.75) - 0.18 * (i % 2), 3)
    e = P[1]; m.to(f'ala_{name}1'); m.cube(e[0] - 2.6, e[1] - 2.6, e[2] - 2.6, 5.2, 5.2, 5.2, 'hielo', rot=(0, 0, 45))
    m.cube(e[0] - 2, e[1] - 2, e[2] + depth * 3.4 - 0.2, 4, 4, 0.4, 'ojito', faces=THIN)


def book(m, x, y, z, w, h, d, rot):
    m.cube(x - w / 2, y - h / 2, z - d / 2, w, h, d, 'cuero', rot=rot, pivot=(x, y, z)); m.cube(x - w / 2 + 0.5, y - h / 2 + 0.4, z - d / 2 + 0.4, w + 0.1, h - 0.8, d - 0.8, 'pagina', rot=rot, pivot=(x, y, z))


def boss():
    m = Model(); m.bone('raiz'); m.bone('cuerpo', 'raiz', (0, 58, 0))
    # ---- torso: tunica cerrada, estola escrita y el ojo de plata en el pecho
    m.cube(-7, 52, -4.6, 14, 16, 9.2, 'tunica'); m.cube(-8.4, 62, -5.2, 16.8, 6.4, 10.4, 'capucha'); m.cube(-2.6, 40, -5.6, 5.2, 28, 0.6, 'escrito', faces=THIN); m.cube(-7.4, 51, -5, 14.8, 2, 10, 'plata')
    for s in (-1, 1): m.cube(s * 5.4 - 1.6, 38, -5.4, 3.2, 28, 0.5, 'escrito', faces=THIN, rot=(-2, 0, s * 4), pivot=(s * 5, 66, -5)); m.cube(s * 9.4 - 3.4, 63, -4.6, 6.8, 5, 9.2, 'capucha', rot=(0, 0, -s * 16))
    m.cube(-3.2, 55.4, -6.4, 6.4, 6.4, 1.2, 'plata', rot=(0, 0, 45)); m.cube(-2.6, 56, -6.9, 5.2, 5.2, 0.4, 'ojito', faces=THIN)
    # ---- pollera larga: no tiene pies, termina en tiras
    m.bone('falda', 'cuerpo', (0, 52, 0)); m.cube(-7.6, 36, -5, 15.2, 16, 10, 'tunica'); m.cube(-8.8, 26, -6, 17.6, 12, 12, 'tunica')
    for s in (-1, 1): m.cube(s * 9.2 - 0.3, 6, -6.6, 0.6, 32, 13.2, 'tunica_rag', faces=SIDES, rot=(0, 0, -s * 5), pivot=(s * 9, 38, 0))
    for z, r in ((-6.4, -5), (6.4, 5)): m.cube(-9.6, 5, z - 0.3, 19.2, 33, 0.6, 'tunica_rag', faces=THIN, rot=(r, 0, 0), pivot=(0, 38, z))
    m.bone('falda_baja', 'falda', (0, 28, 0)); m.cube(-6, 12, -4.4, 12, 17, 8.8, 'capucha'); m.cube(-7, -4, -4.2, 14, 32, 0.6, 'tunica_rag', faces=THIN, rot=(-3, 0, 0), pivot=(0, 28, -4)); m.cube(-7, -8, 4, 14, 36, 0.6, 'tunica_rag', faces=THIN, rot=(7, 0, 0), pivot=(0, 28, 4))
    for i, (x, z, h, t) in enumerate(((0, 0, 20, 0), (-4, -2, 13, -9), (4, -1.4, 15, 8), (-2, 3, 11, -4), (2.6, 3, 9, 6))): m.cube(x - 1.6, 12 - h, z - 1.6, 3.2, h, 3.2, 'hielo' if i % 2 else 'azul', rot=(0, 45, t), pivot=(x, 12, z))      # carambanos
    head(m)
    # ---- brazos: la pluma que escribe y el libro que nadie tiene que leer
    for name, s, rest, bend in (('der', -1, (-34, 0, 20), (-46, 0, 0)), ('izq', 1, (-28, 0, -16), (-62, 0, 0))):
        x = s * 11; m.bone('brazo_' + name, 'cuerpo', (x, 65, 0), rest); m.cube(x - 2.8, 48, -3, 5.6, 18, 6, 'tunica'); m.cube(x - 3.2, 48.6, -3.4, 6.4, 1.4, 6.8, 'plata')
        m.bone('antebrazo_' + name, 'brazo_' + name, (x, 49, 0), bend); m.cube(x - 3.4, 36, -3.6, 6.8, 13.6, 7.4, 'tunica'); m.cube(x - 3.6, 22, 2.6, 7.2, 20, 0.5, 'tunica_rag', faces=THIN, rot=(10, 0, 0), pivot=(x, 42, 3))
        for k in (-1, 1): m.cube(x + k * 3.6 - 0.25, 24, -3.4, 0.5, 18, 7, 'tunica_rag', faces=SIDES)
        m.cube(x - 1.6, 30, -1.7, 3.2, 7, 3.4, 'piel')
        for f in range(4): m.cube(x - 1.7 + f * 0.95, 24.6 - (f in (1, 2)) * 0.9, -1.4, 0.75, 5.8, 1.1, 'piel', rot=(-14, 0, (f - 1.5) * 5)); m.cube(x - 1.62 + f * 0.95, 23 - (f in (1, 2)) * 0.9, -2.4, 0.6, 2, 0.8, 'tinta', rot=(-14, 0, (f - 1.5) * 5))
        m.cube(x - s * 2.2 - 0.5, 28, -2.4, 1, 4, 1.2, 'piel', rot=(-24, 0, -s * 18))
    x = -11; m.bone('pluma_larga', 'antebrazo_der', (x, 27, -2), (58, 0, 10))      # la pluma de escribir, larga como una lanza
    m.cube(x - 0.7, 2, -2.7, 1.4, 52, 1.4, 'plata'); m.cube(x - 0.45, -6, -2.45, 0.9, 9, 0.9, 'tinta'); m.cube(x - 1.2, 1, -3.2, 2.4, 2.4, 2.4, 'azul')
    for k in (-1, 1): m.cube(x + k * 2.6 - 3.2, 30, -2.2 + k * 0.2, 6.4, 34, 0.4, 'pluma', faces=THIN, rot=(180, 0, k * 7), pivot=(x, 42, -2))
    x = 11; m.bone('libro', 'antebrazo_izq', (x, 24, -2), (76, 0, 0))
    for k in (-1, 1):
        r = (0, k * 14, 0); m.cube(x + (k - 1) * 4.6, 18, -4, 9.2, 13, 1, 'cuero', rot=r, pivot=(x, 24, -3.4)); m.cube(x + (k - 1) * 4.3, 18.6, -5.2, 8.6, 11.8, 1.3, 'pagina', rot=r, pivot=(x, 24, -3.4))
    m.cube(x - 0.7, 17.8, -4, 1.4, 13.4, 1.4, 'plata')
    m.bone('hojas', 'libro', (x, 24, -6))
    for i, (dx, dy, dz, r) in enumerate(((-4, 3, -5, 20), (3, -3, -8, -28), (0, 5, -12, 44), (-5, -4, -15, -12), (5, 4, -18, 30))): m.cube(x + dx - 2.4, 24 + dy - 3, dz, 4.8, 6, 0.3, 'pagina', faces=THIN, rot=(r, r * 1.7, r * 0.6))
    # ---- rollos abiertos que le dan vueltas y libros encadenados a la cintura
    for name, r, y0, n, turnk, tall in (('rollo1', 21, 40, 15, 1.35, 6.4), ('rollo2', 25, 56, 11, -1.0, 5)):
        m.bone(name, 'cuerpo', (0, y0, 0)); prev = None
        for i in range(n + 1):
            a = i / n * math.tau * turnk + (2.2 if name == 'rollo2' else 0); p = (r * math.cos(a), y0 + 7 * math.sin(i * 0.55) + i * 0.7, r * math.sin(a))
            if prev: bar(m, prev, p, 0.4, tall, 'pagina', 0.3, faces={'up': None, 'down': None, 'north': None, 'south': None})
            else: m.cube(p[0] - 1, p[1] - tall / 2 - 0.8, p[2] - 1, 2, tall + 1.6, 2, 'plata')
            prev = p
        m.cube(prev[0] - 1, prev[1] - tall / 2 - 0.8, prev[2] - 1, 2, tall + 1.6, 2, 'plata')
    m.bone('cadenas', 'cuerpo', (0, 51, -4))
    for x, h, s in ((-6.4, 12, 1), (6.8, 8, 0.8), (0.6, 17, 0.9)):
        for i in range(h // 2): m.cube(x - 0.5, 50 - i * 2, -7.4, 1, 1.5, 0.5, 'plata', rot=(0, 45 * (i % 2), 0))
        book(m, x, 48 - h, -7.6, 5.4 * s, 7 * s, 2.6 * s, (0, 0, x * 1.5))
    # ---- las seis alas
    wing(m, -1, 'alta_der', ((5, 66, 6), (19, 86, 7), (6, 104, 1)), (120, 66), (17, 25), 4, -1); wing(m, 1, 'alta_izq', ((5, 66, 6), (19, 86, 7), (6, 104, 1)), (120, 66), (17, 25), 4, -1)
    wing(m, -1, 'media_der', ((6, 63, 7), (31, 80, 11), (66, 70, 8)), (4, 56), (24, 40), 4, -1); wing(m, 1, 'media_izq', ((6, 63, 7), (31, 80, 11), (66, 70, 8)), (4, 56), (24, 40), 4, -1)
    wing(m, -1, 'baja_der', ((5, 57, 6), (20, 44, 5), (13, 20, -1)), (2, -14), (18, 27), 4, -1); wing(m, 1, 'baja_izq', ((5, 57, 6), (20, 44, 5), (13, 20, -1)), (2, -14), (18, 27), 4, -1)
    return m


def head(m):
    m.bone('cabeza', 'cuerpo', (0, 68, 0)); m.cube(-3, 66, -3, 6, 4, 6, 'vacio')
    m.cube(-6, 69, -4, 12, 13, 9, 'capucha', faces={'north': 'vacio'}); m.cube(-6.8, 68, -6.4, 2, 14, 11, 'capucha', rot=(0, 0, -5)); m.cube(4.8, 68, -6.4, 2, 14, 11, 'capucha', rot=(0, 0, 5)); m.cube(-6.4, 81, -6.8, 12.8, 2.4, 11.6, 'capucha', rot=(-8, 0, 0))
    m.cube(-4.2, 82.4, -2.4, 8.4, 4, 7, 'capucha', rot=(-20, 0, 0)); m.cube(-2.4, 84.6, 1.6, 4.8, 4, 5, 'capucha', rot=(-38, 0, 0)); m.cube(-5.4, 66.6, -6, 10.8, 2, 10, 'tunica', rot=(10, 0, 0))
    for s in (-1, 1): m.cube(s * 5.4 - 0.5, 68, -7, 1, 14, 0.8, 'escrito', rot=(0, 0, s * 4))
    m.bone('ojo', 'cabeza', (0, 75.4, -4)); m.cube(-4.4, 71, -4.8, 8.8, 8.8, 0.5, 'ojo', faces=THIN)
    # el halo: un aro de hielo partido, con ojos, y las letras que le mandaron borrar
    m.bone('halo', 'cabeza', (0, 77, 7))
    for i in range(20):
        if i in (3, 4, 14): continue
        a = i * math.tau / 20; b = a + math.tau / 20; R = 15; bar(m, (R * math.sin(a), 77 + R * math.cos(a), 7), (R * math.sin(b), 77 + R * math.cos(b), 7), 1.8, 1.8, 'azul' if i % 4 else 'hielo', 0.4)
        if i % 2 == 0: k = R + 4.6; m.cube(k * math.sin(a) - 0.8, 77 + k * math.cos(a) - 3.4, 6.4, 1.6, 6.8, 1.2, 'hielo', rot=(0, 0, math.degrees(a)))
        if i % 5 == 1: m.cube(R * math.sin(a) - 2.4, 77 + R * math.cos(a) - 2.4, 5.4, 4.8, 4.8, 0.4, 'ojito', faces=THIN)


def animations():
    S = (('der', -1), ('izq', 1)); zero = (0, 0, 0); f = lambda *fr: {'rotation': keys((0, *zero), *fr)}; end = lambda t: (t, *zero)
    def flap(L, k):
        out = {}
        for name, s in S:
            for part, a, ph in (('alta', 5, .1), ('media', 13, 0), ('baja', 4, .3)):
                out[f'ala_{part}_{name}1'] = {'rotation': wave(L, y=s * a * .5 * k, z=-s * a * k, phase=ph)}; out[f'ala_{part}_{name}2'] = {'rotation': wave(L, y=s * a * .5 * k, z=-s * a * .8 * k, phase=ph - .13)}
        return out
    def life(L, k=1.0):
        return dict(raiz={'position': wave(L, y=4 * k, phase=.25)}, cuerpo={'rotation': wave(L, x=1.5, z=1)}, cabeza={'rotation': wave(L, x=2, y=4, z=1.5, phase=.2)}, falda={'rotation': wave(L, x=3, z=1.5, phase=.1)}, falda_baja={'rotation': wave(L, x=6, z=2, phase=-.05)},
                    halo={'rotation': {'0.0': [0, 0, 0], str(float(L)): [0, 0, 360]}}, rollo1={'rotation': {'0.0': [0, 0, 0], str(float(L)): [0, 360, 0]}}, rollo2={'rotation': {'0.0': [0, 0, 0], str(float(L)): [0, -360, 0]}}, ojo={'position': wave(L, x=.5, y=.3, cycles=2)},
                    hojas={'rotation': wave(L, x=5, y=8, z=6), 'position': wave(L, y=1.4, z=1, phase=.4)}, cadenas={'rotation': wave(L, x=4, z=2, phase=.3)}, brazo_der={'rotation': wave(L, x=3, z=2)}, brazo_izq={'rotation': wave(L, x=2, z=2, phase=.4)},
                    antebrazo_der={'rotation': wave(L, x=5, y=4, cycles=2)}, pluma_larga={'rotation': wave(L, x=4, z=4, cycles=2, phase=.2)}, **flap(L, k))
    base = {'animation.nythros.flotar': anim(8, True, **life(8))}
    hits = {
        # levanta la pluma y tacha: el golpe
        'animation.nythros.ataque': anim(1.5, False, cuerpo=f((.45, -10, -26, 0), (.7, 16, 34, 0), (.95, 14, 30, 0), end(1.5)), cabeza=f((.45, 4, 18, 0), (.7, -8, -22, 0), end(1.5)), brazo_der=f((.45, -78, 0, 40), (.7, -6, 0, -58), (.95, -4, 0, -54), end(1.5)),
                                         antebrazo_der=f((.45, 24, 0, 0), (.7, 30, 0, 0), end(1.5)), **{f'ala_media_{n}1': f((.45, 0, s * 26, -s * 14), (.7, 0, -s * 22, s * 6), end(1.5)) for n, s in S}),
        # abre todas las alas y el libro: lo que estaba tapado queda a la vista
        'animation.nythros.revelar': anim(2.4, False, cuerpo=f((.8, -12, 0, 0), (1.8, -12, 0, 0), end(2.4)), brazo_izq=f((.8, 14, 0, -58), (1.8, 14, 0, -58), end(2.4)), brazo_der=f((.8, 18, 0, 62), (1.8, 18, 0, 62), end(2.4)), antebrazo_izq=f((.8, 34, 0, 0), (1.8, 34, 0, 0), end(2.4)), antebrazo_der=f((.8, 30, 0, 0), (1.8, 30, 0, 0), end(2.4)), cabeza=f((.8, -8, 0, 0), (1.8, -8, 0, 0), end(2.4)),
                                          **{f'ala_{p}_{n}{j}': f((.8, 0, -s * y, -s * z), (1.8, 0, -s * y, -s * z), end(2.4)) for n, s in S for p, y, z in (('alta', 18, -46), ('media', 14, 16), ('baja', 16, 44)) for j in (1,)}),
    }
    base.update(hits); out = alive(base, 'animation.nythros.flotar')
    for a in out.values():         # los giros enteros no se pueden mezclar por tramos curvos: en los golpes siguen derecho
        for b in ('halo', 'rollo1', 'rollo2'):
            if a['loop'] is not True and b in a['bones']: L = a['animation_length']; g = 360 * L / 8 * (-1 if b == 'rollo2' else 1); a['bones'][b]['rotation'] = {'0.0': [0, 0, 0], str(float(L)): [0, 0, g] if b == 'halo' else [0, g, 0]}
    return out


def grow(m, k):
    r = lambda v: [round(i * k, 3) for i in v]
    for b in m.bones:
        b['pivot'] = r(b['pivot'])
        for c in b['cubes']:
            c['origin'], c['size'] = r(c['origin']), r(c['size'])
            if 'pivot' in c: c['pivot'] = r(c['pivot'])


if __name__ == '__main__':
    paint(); tex = use(*MATERIALS); m = boss(); a = animations(); grow(m, K)
    for x in a.values():
        for b in x['bones'].values():
            for key, v in b.get('position', {}).items(): b['position'][key] = [i * K for i in v] if isinstance(v, list) else {**v, 'post': {'vector': [i * K for i in v['post']['vector']]}}
    dump('geo/god_nythros.geo.json', m.geo('god_nythros', 24, 18)); dump('animations/god_nythros.animation.json', {'format_version': '1.8.0', 'animations': a})
    tex.save(os.path.join(A, 'textures/entity/god/nythros.png')); print(sum(len(b['cubes']) for b in m.bones), 'cubos', tex.size)
