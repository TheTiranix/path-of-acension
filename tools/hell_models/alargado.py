# El Hombre Alargado, el de la paralisis del sueño. Referencia: el boceto que mando alejandr0 (una sombra garabateada, encorvada, con los hombros en punta mas altos que la cabeza,
# brazos que casi llegan al piso, dedos largos, y el cuerpo que abajo se deshace en rayones).
# Uso: python tools/hell_models/alargado.py
import math, os
import taller as t
from taller import Model, bar, curve, anim, keys, grounded, save

t.SOFT += ('rayon', 'mancha')
t.WHOLE += ('mancha', 'mancha_b')
t.GLOW += ('mancha', 'mancha_b')      # apenas: es lo unico que se le ve de noche
old = t.painters
T = t.T


def painters():
    P = old(); rnd = t.rnd
    # el garabato: miles de trazos de lapicera, uno arriba del otro
    ink = [[0.0] * T for _ in range(T)]
    for _ in range(520):
        x, y, a = rnd.uniform(0, T), rnd.uniform(0, T), rnd.gauss(math.pi / 2, 0.42); v = rnd.uniform(0.25, 1.0); turn = rnd.uniform(-0.05, 0.05)
        for _ in range(rnd.randint(24, 90)):
            ink[int(y) % T][int(x) % T] = max(ink[int(y) % T][int(x) % T], v); x += math.cos(a); y += math.sin(a); a += turn + rnd.gauss(0, 0.05)
    P['tinta'] = lambda x, y: [v + 30 * ink[y][x] ** 2 for v in (7, 6, 8)]

    lock = [rnd.random() for _ in range(T)]

    def loose(x, y):                   # trazos sueltos: se ve a traves
        i = int(x + 5 * math.sin(y / 23 + x // 16) + 2 * math.sin(y / 7)) // 2; end = 34 + 94 * lock[i % T] ** 1.4
        return (9, 8, 10, 255 if y < end and (lock[(i * 7 + 3) % T] > 0.12 + 0.75 * y / T) else 0)
    P['rayon'] = loose

    def smear(seed):                   # las manchas: borrones grises que podrian ser un ojo, una boca o nada
        blots = []
        r2 = __import__('random').Random(seed)
        for _ in range(7): blots.append((r2.uniform(28, 100), r2.uniform(28, 100), r2.uniform(9, 30), r2.uniform(7, 24), r2.uniform(0, 3.1)))
        def f(x, y):
            v = 0
            for cx, cy, a, b, r in blots:
                u, w = (x - cx) * math.cos(r) + (y - cy) * math.sin(r), (y - cy) * math.cos(r) - (x - cx) * math.sin(r); v = max(v, 1.25 - math.hypot(u / a, w / b))
            v = min(1, max(0, v)) * (0.55 + 0.45 * (1 - ink[y][x])) - 0.35 * (ink[(y * 3) % T][(x * 2) % T] > 0.8); k = 112 + 96 * v
            return (k, k * 0.98, k * 0.96, 255 if v > 0.30 + 0.25 * r2.random() * 0 + 0.22 * (((x * 7 + y * 13) % 11) / 11) else 0)
        return f
    P['mancha'] = smear(4); P['mancha_b'] = smear(23)
    return P


t.painters = painters


def scratch(m, points, n, spread, mat='tinta', w=0.27):
    """Un pelo de tinta que sigue de cerca una forma sin tocarla del todo."""
    r = t.rnd; P = curve([tuple(v + r.uniform(-spread, spread) for v in p) for p in points], n)
    for a, b in zip(P, P[1:]): bar(m, a, b, w, w, mat, 0.25)


def limb(m, a, b, r0, r1, n=3, hairs=3):
    """Un tramo de brazo o de pierna: varios pedazos torcidos y los trazos sueltos alrededor."""
    r = t.rnd; P = [tuple(p + (q - p) * i / n + (r.uniform(-0.35, 0.35) if 0 < i < n else 0) for p, q in zip(a, b)) for i in range(n + 1)]
    for i in range(n):
        w = r0 + (r1 - r0) * (i + 0.5) / n; bar(m, P[i], P[i + 1], w, w * 0.92, 'tinta', w * 0.45)
    for _ in range(hairs): scratch(m, [a, P[n // 2], b], 3, max(r0, r1) * 0.62)


def smudge(m, name, parent, at, size, side, mat):
    """Una mancha en su propio hueso, para prenderla y apagarla de a una (ver AlargadoRenderer). side: hacia donde mira."""
    m.bone(name, parent, at); s = size
    if side in ('n', 's'): m.cube(at[0] - s / 2, at[1] - s / 2, at[2] - 0.03, s, s, 0.06, mat, faces={'north': mat if side == 'n' else None, 'south': mat if side == 's' else None, 'up': None, 'down': None, 'east': None, 'west': None})
    else: m.cube(at[0] - 0.03, at[1] - s / 2, at[2] - s / 2, 0.06, s, s, mat, faces={'east': mat if side == 'e' else None, 'west': mat if side == 'w' else None, 'up': None, 'down': None, 'north': None, 'south': None})


def model():
    m = Model(); m.bone('raiz'); m.bone('cuerpo', 'raiz', (0, 31, 0)); m.bone('torso', 'cuerpo', (0, 31, 0))
    # el tronco: angosto en la cintura, ancho arriba, encorvado
    spine = [(0, 29, 0), (0, 36, 0.6), (0, 43, 0.4), (0, 49, -2.4), (0, 54, -5.6)]
    for (a, b), w, d in zip(zip(spine, spine[1:]), (7.4, 6.0, 7.6, 8.8), (5.2, 4.6, 5.4, 5.6)): bar(m, a, b, w, d, 'tinta', 2.2)
    for s in (-1, 1):
        for k in range(4): scratch(m, [(s * (3.6 + 0.3 * k), 30, 0), (s * 3.2, 38, -1), (s * (4 + 0.4 * k), 47, -2), (s * 3, 54, -5)], 4, 1.1)
        for k in range(3): scratch(m, [(s * k, 30, -3), (s * k, 40, -2.9), (s * (k + 1), 50, -5.4)], 3, 0.8)
    for z, w in ((-2.6, 9), (0.2, 10), (2.8, 9)): m.cube(-w / 2, 17, z, w, 14, 0.05, 'rayon', faces=t.THIN)      # abajo se deshace en rayones
    smudge(m, 'mancha_p1', 'torso', (1.2, 47, -5.6), 5.5, 'n', 'mancha_b'); smudge(m, 'mancha_p2', 'torso', (-1.4, 40, -2.6), 5, 'n', 'mancha'); smudge(m, 'mancha_p3', 'torso', (0.6, 48, 1.6), 6, 's', 'mancha_b')
    # la cabeza, colgada hacia adelante y mas abajo que los hombros
    m.bone('cuello', 'torso', (0, 53, -5)); bar(m, (0, 52, -4.4), (0, 56.5, -8.6), 3.2, 3.2, 'tinta', 1)
    m.bone('cabeza', 'cuello', (0, 56, -8.4))
    for low, high, w, d in ((-5.4, -4.2, 4.0, 4.4), (-4.4, -2.0, 6.4, 6.6), (-2.2, 2.6, 7.8, 8.4), (2.4, 4.2, 6.6, 7.2), (4.0, 5.2, 4.2, 4.8)): m.cube(-w / 2, 58 + low, -10 - d / 2, w, high - low, d, 'tinta')   # un ovalo
    r = t.rnd
    for k in range(11):
        q = r.uniform(0, math.tau); up = r.uniform(-1, 1); p = lambda e: (4.6 * math.cos(q + e) * math.cos(up * 0.8), 58 + 5.4 * math.sin(up + e * 0.7), -10 + 4.8 * math.sin(q + e) * math.cos(up * 0.8))
        scratch(m, [p(0), p(0.6), p(1.3), p(2.0)], 4, 0.5, w=0.28)
    for i, (at, size, side, mat) in enumerate((((-1.6, 59.4, -14.35), 4.6, 'n', 'mancha'), ((1.8, 57.6, -14.35), 5.0, 'n', 'mancha_b'), ((0.2, 55.0, -13.45), 4.0, 'n', 'mancha'), ((4.0, 58.4, -10.4), 5.2, 'e', 'mancha_b'), ((-4.0, 57.8, -9.6), 5.4, 'w', 'mancha'),
                                               ((0.4, 58.4, -5.75), 5.2, 's', 'mancha_b'), ((0.3, 61.2, -13.75), 4.0, 'n', 'mancha_b'), ((-1.9, 56.8, -14.3), 3.6, 'n', 'mancha_b'))): smudge(m, f'mancha_c{i + 1}', 'cabeza', at, size, side, mat)
    for s, side in ((-1, 'i'), (1, 'd')):
        # el hombro sube en punta por arriba de la cabeza, y de ahi cuelga todo
        m.bone(f'hombro_{side}', 'torso', (s * 3.6, 51, -3.4)); limb(m, (s * 3, 50, -3.4), (s * 11.6, 62.5, -2.2), 5.0, 3.2, 3, 4); scratch(m, [(s * 11, 61, -2), (s * 12.8, 65, -1.8), (s * 14, 63, -2)], 3, 0.4)
        smudge(m, f'mancha_h{side}', f'hombro_{side}', (s * 9.4, 59.6, -4.4), 4.6, 'n', 'mancha')
        m.bone(f'brazo_{side}', f'hombro_{side}', (s * 11.8, 62.4, -2.2)); limb(m, (s * 11.8, 63, -2.2), (s * 14.6, 38, -2.6), 3.4, 2.5, 5, 5)
        m.bone(f'brazo_{side}_b', f'brazo_{side}', (s * 14.6, 38, -2.6)); limb(m, (s * 14.6, 38.4, -2.6), (s * 13.8, 14.6, -4.6), 2.7, 1.9, 5, 5)
        m.bone(f'mano_{side}', f'brazo_{side}_b', (s * 13.8, 14.6, -4.6)); m.cube(s * 13.8 - 1.7, 11.4, -6, 3.4, 3.8, 2.6, 'tinta', rot=(8, 0, 0)); smudge(m, f'mancha_m{side}', f'mano_{side}', (s * 13.8, 13.2, -6.3), 3, 'n', 'mancha_b')
        for k in range(5):
            x = s * 13.8 + (k - 2) * 0.95; out = (k - 2) * 0.55; thumb = k == (4 if s < 0 else 0); base = 12.6 if thumb else 11.6
            m.bone(f'dedo_{side}{k + 1}', f'mano_{side}', (x, base, -4.8)); mid, tip = (x + out * 1.6, base - (3 if thumb else 4.4), -6.4), (x + out * 1.9, base - (5.2 if thumb else 8.6), -5.4)
            bar(m, (x, base, -4.8), mid, 0.85, 0.85, 'tinta', 0.3); bar(m, mid, tip, 0.6, 0.6, 'tinta', 0.2)
        # la pierna: muslo, pantorrilla y pie, para que corra doblando la rodilla
        m.bone(f'pata_{side}', 'cuerpo', (s * 2.5, 30.5, 0)); limb(m, (s * 2.5, 31, 0), (s * 3.4, 16, -0.9), 4.0, 2.7, 3, 4)
        m.bone(f'pata_{side}_b', f'pata_{side}', (s * 3.4, 16, -0.9)); limb(m, (s * 3.4, 16.4, -0.9), (s * 3.6, 1.6, 0.6), 2.8, 1.7, 3, 5); m.cube(s * 3.6 - 2.6, 1, -0.4, 5.2, 11, 0.05, 'rayon', faces=t.THIN)
        m.bone(f'pie_{side}', f'pata_{side}_b', (s * 3.6, 1.8, 0.6)); bar(m, (s * 3.6, 1.0, 1.4), (s * 3.9, 0.7, -5), 2.0, 1.2, 'tinta', 0.4)
        for k in (-1, 0, 1): bar(m, (s * 3.9 + k * 0.6, 0.5, -4.6), (s * 3.9 + k * 1.3, 0.4, -7.4), 0.5, 0.5, 'tinta')
    return m


def loop(length, f, step=0.05):
    n = round(length / step); return {str(round(length * i / n, 3)): [round(v, 2) for v in f(i / n)] for i in range(n + 1)}


S = lambda p, k=1, o=0.0: math.sin(math.tau * (k * p + o))
bump = lambda p, at, wide: math.exp(-(((p - at + 0.5) % 1 - 0.5) / wide) ** 2)


def gait(length, reach, back, knee, lean=0.0):
    """Un paso humano: el muslo va y viene, y la rodilla se dobla mucho cuando la pierna pasa por abajo del cuerpo y un poco al apoyar."""
    out = {}
    for side, o in (('i', 0.0), ('d', 0.5)):
        out[f'pata_{side}'] = {'rotation': loop(length, lambda p, o=o: (-(reach - back) / 2 - (reach + back) / 2 * math.cos(math.tau * (p + o)) + lean, 0, 0))}
        out[f'pata_{side}_b'] = {'rotation': loop(length, lambda p, o=o: (8 + knee * bump(p + o, 0.70, 0.15) + knee * 0.16 * bump(p + o, 0.13, 0.08), 0, 0))}
        out[f'pie_{side}'] = {'rotation': loop(length, lambda p, o=o: (-6 + 34 * bump(p + o, 0.52, 0.12) - 14 * bump(p + o, 0.95, 0.12), 0, 0))}
    return out


def fingers(length, f):
    return {f'dedo_{side}{k + 1}': {'rotation': loop(length, lambda p, k=k, s=s: f(p, k, s))} for side, s in (('i', -1), ('d', 1)) for k in range(5)}


def animations():
    N = 'animation.hombre_alargado.'; A = {}
    # quieto, a lo lejos: casi no se mueve. La cabeza se va ladeando
    A['quieto'] = anim(5.0, True, torso={'rotation': loop(5, lambda p: (1.2 * S(p), 0, 0.8 * S(p, 1, .2)))}, cabeza={'rotation': loop(5, lambda p: (5 + 2 * S(p, 2), 0, 26 * math.tanh(2.6 * S(p, 1, .1))))},
        brazo_i={'rotation': loop(5, lambda p: (1.5 * S(p, 1, .3), 0, 1 + S(p)))}, brazo_d={'rotation': loop(5, lambda p: (1.5 * S(p, 1, .6), 0, -1 - S(p, 1, .4)))}, **fingers(5, lambda p, k, s: (-6 - 16 * bump(p, .15 + .06 * k + (.4 if s > 0 else 0), .05), 0, 0)))
    # acecha: pasos larguisimos y lentos, agachado
    A['mover'] = anim(2.2, True, cuerpo={'rotation': loop(2.2, lambda p: (0, 5 * S(p), 2.5 * S(p, 1, .25)))}, torso={'rotation': loop(2.2, lambda p: (13 + 3 * S(p, 2), -8 * S(p), 0))}, cabeza={'rotation': loop(2.2, lambda p: (-14 + 3 * S(p, 2, .2), 0, 14 * S(p)))},
        brazo_i={'rotation': loop(2.2, lambda p: (-10 - 15 * S(p, 1, .25), 0, 4))}, brazo_d={'rotation': loop(2.2, lambda p: (-10 + 15 * S(p, 1, .25), 0, -4))}, brazo_i_b={'rotation': loop(2.2, lambda p: (-16 - 8 * S(p, 1, .1), 0, 0))}, brazo_d_b={'rotation': loop(2.2, lambda p: (-16 + 8 * S(p, 1, .1), 0, 0))},
        mano_i={'rotation': loop(2.2, lambda p: (14 + 8 * S(p), 0, 0))}, mano_d={'rotation': loop(2.2, lambda p: (14 - 8 * S(p), 0, 0))}, **fingers(2.2, lambda p, k, s: (-14 - 10 * S(p, 1, .1 * k), 0, 0)), **gait(2.2, 40, 24, 62))
    # corre: desesperado. Las piernas como las de una persona; los brazos sueltos, cada uno con su ritmo, doblandose para donde no se puede
    L = 1.2                                                                       # dos zancadas, para que los sacudones no se repitan iguales
    legs = gait(L / 2, 62, 34, 104, 6)
    twice = {b: {'rotation': {**{k: v for k, v in tr['rotation'].items()}, **{str(round(float(k) + L / 2, 3)): v for k, v in tr['rotation'].items() if float(k) > 0}}} for b, tr in legs.items()}
    A['correr'] = anim(L, True, cuerpo={'rotation': loop(L, lambda p: (0, 9 * S(p, 2), 5 * S(p, 2, .25)))}, torso={'rotation': loop(L, lambda p: (31 + 7 * S(p, 4), -16 * S(p, 2) + 6 * S(p, 3), 8 * S(p, 3, .2)))}, cuello={'rotation': loop(L, lambda p: (-14 + 9 * S(p, 4, .3), 0, 10 * S(p, 3)))},
        cabeza={'rotation': loop(L, lambda p: (-14 + 12 * S(p, 5), 22 * S(p, 3, .1), 34 * S(p, 4, .4)))}, hombro_i={'rotation': loop(L, lambda p: (16 * S(p, 3), 10 * S(p, 2), 13 * S(p, 4)))}, hombro_d={'rotation': loop(L, lambda p: (16 * S(p, 2, .3), -10 * S(p, 3), 13 * S(p, 5, .2)))},
        brazo_i={'rotation': loop(L, lambda p: (-58 + 62 * S(p, 2, .5) + 24 * S(p, 5), 26 * S(p, 3), 22 + 30 * S(p, 3, .3)))}, brazo_d={'rotation': loop(L, lambda p: (-66 + 58 * S(p, 2) + 26 * S(p, 4, .2), 26 * S(p, 3, .4), -22 + 32 * S(p, 4, .1)))},
        brazo_i_b={'rotation': loop(L, lambda p: (-42 + 58 * S(p, 3, .1), 0, 34 * S(p, 4)))}, brazo_d_b={'rotation': loop(L, lambda p: (-38 + 60 * S(p, 4, .35), 0, 34 * S(p, 3, .2)))}, mano_i={'rotation': loop(L, lambda p: (46 * S(p, 5), 0, 36 * S(p, 4, .2)))},
        mano_d={'rotation': loop(L, lambda p: (46 * S(p, 4, .4), 0, 36 * S(p, 5, .1)))}, raiz={'position': loop(L, lambda p: (0, 1.9 * abs(S(p, 2, .06)) - 1.2, 0))}, **fingers(L, lambda p, k, s: (-22 + 30 * S(p, 5, .13 * k), 0, 12 * S(p, 4, .2 * k))), **twice)
    # se endereza: es mas alto de lo que parecia. Abre los brazos y se le va la cabeza para atras
    A['erguirse'] = anim(1.7, False, torso={'rotation': keys((0, 0, 0, 0), (0.7, -26, 0, 0), (1.35, -30, 0, 3), (1.7, 8, 0, 0))}, cuello={'rotation': keys((0, 0, 0, 0), (0.8, -26, 0, 0), (1.4, -34, 0, 0), (1.7, 0, 0, 0))}, cabeza={'rotation': {**loop(1.7, lambda p: (-10 * min(1, p * 2) * (p < .82), 20 * S(p, 9) * bump(p, .62, .2), 30 * S(p, 11) * bump(p, .62, .2)))}},
        brazo_i={'rotation': keys((0, 0, 0, 0), (0.8, -20, 0, 62), (1.35, -34, 0, 84), (1.7, -40, 0, 10))}, brazo_d={'rotation': keys((0, 0, 0, 0), (0.8, -20, 0, -62), (1.35, -34, 0, -84), (1.7, -40, 0, -10))}, brazo_i_b={'rotation': keys((0, 0, 0, 0), (0.9, -30, 0, 20), (1.35, -58, 0, 30), (1.7, -30, 0, 0))},
        brazo_d_b={'rotation': keys((0, 0, 0, 0), (0.9, -30, 0, -20), (1.35, -58, 0, -30), (1.7, -30, 0, 0))}, **{f'dedo_{s}{k}': {'rotation': keys((0, 0, 0, 0), (1.0, 34, 0, 0), (1.7, -20, 0, 0))} for s in 'id' for k in range(1, 6)})
    # los zarpazos: los dos brazos desde arriba, uno atras del otro
    A['atacar'] = anim(0.7, False, torso={'rotation': keys((0, 20, 0, 0), (0.2, -6, 10, 0), (0.36, 40, -8, 0), (0.7, 26, 0, 0))}, cabeza={'rotation': keys((0, -14, 0, 0), (0.2, -30, 0, 30), (0.4, 6, 0, -26), (0.7, -14, 0, 0))},
        brazo_i={'rotation': keys((0, -50, 0, 0), (0.17, -176, 0, -14), (0.33, -48, 0, 22), (0.7, -40, 0, 0))}, brazo_d={'rotation': keys((0, -50, 0, 0), (0.24, -170, 0, 16), (0.42, -44, 0, -24), (0.7, -40, 0, 0))}, brazo_i_b={'rotation': keys((0, -20, 0, 0), (0.17, -64, 0, 0), (0.33, -6, 0, 0), (0.7, -20, 0, 0))},
        brazo_d_b={'rotation': keys((0, -20, 0, 0), (0.24, -60, 0, 0), (0.42, -4, 0, 0), (0.7, -20, 0, 0))})
    # muere: se dobla sobre si mismo y se hunde en el piso como una sombra
    A['muerte'] = anim(1.3, 'hold_on_last_frame', raiz={'position': keys((0, 0, 0, 0), (0.5, 0, -6, 0), (1.3, 0, -58, 0)), 'scale': keys((0, 1, 1, 1), (0.6, 1.1, 0.8, 1.1), (1.3, 1.7, 0.16, 1.7))}, torso={'rotation': keys((0, 0, 0, 0), (0.4, -20, 0, 14), (1.3, 88, 0, -20))}, cabeza={'rotation': keys((0, 0, 0, 0), (0.5, -40, 0, 50), (1.3, 40, 0, 0))},
        brazo_i={'rotation': keys((0, 0, 0, 0), (0.4, -120, 0, 30), (1.3, -60, 0, 70))}, brazo_d={'rotation': keys((0, 0, 0, 0), (0.5, -140, 0, -30), (1.3, -60, 0, -70))}, pata_i={'rotation': keys((0, 0, 0, 0), (1.3, -70, 0, 0))}, pata_d={'rotation': keys((0, 0, 0, 0), (1.3, -60, 0, 0))}, pata_i_b={'rotation': keys((0, 0, 0, 0), (1.3, 120, 0, 0))}, pata_d_b={'rotation': keys((0, 0, 0, 0), (1.3, 110, 0, 0))})
    return {N + k: v for k, v in A.items()}


if __name__ == '__main__':
    im = t.use('tinta', 'rayon', 'mancha', 'mancha_b'); m = model(); A = animations(); hang = ('mano', 'dedo', 'brazo', 'mancha')
    save('hombre_alargado', m, im, grounded(m, A, 'quieto', 'mover', air=('correr',), skip=hang), 4, 5)
    p = os.path.join(t.A, 'textures/entity/hell/hombre_alargado_glowmask.png'); g = t.Image.open(p).convert('RGBA'); g.putalpha(g.getchannel('A').point(lambda v: v * 0.3)); g.save(p)
