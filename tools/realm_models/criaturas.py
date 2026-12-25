# Las criaturas de las cuatro dimensiones sin fin, con el mismo taller que los jefes del Infierno.
# Referencias: el rape abisal (lamina de Melanocetus johnsonii de A. Brauer, 1906), el pez pelicano (Eurypharynx, grabados de Vaillant y de la expedicion del Valdivia),
# la medusa corona (Atolla), el traje A7L del Apolo con su mochila, y los ositos de agua al microscopio. El resto, inventado.
# Uso: python tools/realm_models/criaturas.py [nombre...]
import math, os, sys
sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'hell_models'))
import taller as t
from taller import Model, bar, curve, wave, anim, keys

T = t.T
t.GLOW += ('lumen', 'violet', 'spark', 'amber', 'sunny', 'visor_glow')
t.SOFT += ('fin', 'bellskirt', 'strand')
t.WHOLE += ('lens', 'visor', 'grill')
old = t.painters


def painters():
    P = old(); rnd = t.rnd
    grid = [[rnd.random() for _ in range(T + 1)] for _ in range(T + 1)]

    def n(x, y, s):
        x, y = x / s, y / s; a, b = int(x), int(y); u, v = x - a, y - b
        g = lambda i, j: grid[(b + j) % T][(a + i) % T]
        return (g(0, 0) * (1 - u) + g(1, 0) * u) * (1 - v) + (g(0, 1) * (1 - u) + g(1, 1) * u) * v
    q = lambda v, k: math.floor(v * k) / k

    def tone(base, scale=9, low=0.62, high=0.5, fleck=None, chance=0.8):
        def f(x, y):
            c = fleck if fleck and n(x + 31, y + 7, 5) > chance else base; k = low + high * q(n(x, y, scale), 5) + 0.10 * n(x, y, 2)
            return [v * k for v in c]
        return f
    # ---- el mar negro
    P['abyss'] = tone((30, 36, 62), 10, fleck=(52, 66, 104)); P['abyss_d'] = tone((17, 20, 36), 8); P['abyss_l'] = tone((66, 76, 108), 12)
    P['lumen'] = tone((150, 255, 240), 10, 0.8, 0.3); P['violet'] = tone((206, 150, 255), 10, 0.8, 0.3)
    P['tooth'] = lambda x, y: [v * (0.62 + 0.4 * (y / T) + 0.1 * n(x, y, 4)) for v in (206, 216, 214)]
    P['gum'] = tone((74, 30, 66), 7)

    def fin(x, y):                     # aleta: varillas y tela rota entre medio
        ray = x % 14; end = 84 + 42 * grid[7][x // 14] - 0.5 * (7 - abs(ray - 7)) ** 2
        if y > end: return (0, 0, 0, 0)
        return [v * (0.7 + 0.4 * n(x, y, 8)) for v in ((92, 116, 150) if ray < 3 else (34, 46, 78))]
    P['fin'] = fin
    P['bell'] = lambda x, y: [v * (0.7 + 0.4 * q(n(x, y, 10), 4)) for v in ((86, 64, 150) if x % 21 < 2 else (52, 34, 104))] + [215]
    P['bellskirt'] = lambda x, y: [v * (0.7 + 0.4 * n(x, y, 7)) for v in (74, 56, 140)] + [0 if y > 70 + 50 * abs(math.sin(x / T * math.pi * 4)) else 205]
    P['strand'] = lambda x, y: [v * (1 - 0.5 * y / T) for v in (120, 110, 210)] + [230]
    # ---- metal
    def plate(base, wear):
        def f(x, y):
            seam = x % 42 < 2 or y % 42 < 2; k = 0.66 + 0.42 * q(n(x, y, 12), 4) + (0.14 if x % 42 == 2 or y % 42 == 2 else 0)
            if n(x + 50, y + 20, 13) > wear: return [v * k for v in (132, 72, 40)]
            if (x % 42 - 6) ** 2 + (y % 42 - 6) ** 2 < 5: return [v * 1.25 for v in base]
            return [v * (0.45 if seam else k) for v in base]
        return f
    P['steel'] = plate((92, 104, 124), 0.70); P['steel_d'] = plate((46, 52, 66), 0.80); P['scrap'] = plate((120, 74, 46), 0.40)
    P['cable'] = lambda x, y: [v * (0.55 + 0.5 * (y % 9 > 2) + 0.1 * n(x, y, 4)) for v in (38, 40, 50)]
    P['copper'] = lambda x, y: [v * (0.45 if y % 8 < 2 else 0.8 + 0.3 * n(x, y, 6)) for v in (214, 126, 66)]
    P['stripe'] = lambda x, y: [v * (0.75 + 0.3 * n(x, y, 7)) for v in ((226, 170, 44) if (x + y) // 14 % 2 else (28, 28, 34))]
    P['spark'] = tone((120, 240, 255), 9, 0.8, 0.3); P['amber'] = tone((255, 160, 50), 9, 0.8, 0.3)

    def lens(x, y):
        u, v = (x - 63.5) / 63.5, (y - 63.5) / 63.5; r = math.hypot(u, v)
        if r > 0.98: return [w * 0.5 for w in (46, 52, 66)]
        if r > 0.78: return [w * (0.7 + 0.5 * (math.sin(math.atan2(v, u) * 12) > 0)) for w in (92, 104, 124)]
        if r > 0.62: return (14, 14, 20)
        if math.hypot(u + 0.2, v + 0.22) < 0.13: return (255, 246, 236)
        return [w * (1.1 - 0.75 * r) for w in ((255, 60, 170) if r > 0.24 else (255, 214, 240))]
    P['lens'] = lens

    def grill(x, y):                   # la trompa del chatarrero: una barra de luz y una parrilla
        if 26 < y < 46 and 8 < x < 120: return (255, 160, 50) if x % 12 > 2 else (60, 30, 16)
        if y > 62 and 10 < x < 118: return (16, 16, 20) if y % 14 < 8 else (92, 104, 124)
        return P['steel_d'](x, y)
    P['grill'] = grill
    # ---- el traje
    def suit(k0):
        def f(x, y):
            crease = abs(n(x, y * 2, 13) - 0.5) < 0.03; k = k0 * (0.80 + 0.22 * q(n(x, y, 15), 5) + 0.05 * n(x, y, 2)) * (0.78 if crease else 1)
            return [v * k for v in ((172, 160, 146) if n(x + 9, y + 60, 17) > 0.70 else (212, 212, 208))]
        return f
    P['suit'] = suit(1.0); P['suit_d'] = suit(0.66); P['red'] = tone((176, 46, 40), 8); P['strap'] = tone((58, 60, 66), 6)

    def visor(x, y):                   # el vidrio dorado, roto: adentro no hay nadie
        u, v = (x - 63.5) / 63.5, (y - 63.5) / 63.5; a = math.atan2(v - 0.1, u + 0.15); r = math.hypot(u + 0.15, v - 0.1); hole = 0.40 + 0.16 * math.sin(a * 5) + 0.10 * math.sin(a * 11 + 1)
        if max(abs(u), abs(v)) > 0.93: return (74, 76, 82)
        if r < hole: return (232, 244, 255) if grid[(y * 3) % T][(x * 5) % T] > 0.985 else (3, 3, 7)
        if r < hole + 0.05 or abs(math.sin(a * 4 + 0.6)) < 0.05: return (255, 236, 176)
        return [w * (0.62 + 0.5 * (0.5 - 0.5 * v) + 0.12 * n(x, y, 9)) for w in (206, 150, 52)]
    P['visor'] = visor
    P['cuticle'] = lambda x, y: [v * (0.55 if y % 17 < 2 else 0.80 + 0.26 * q(n(x, y, 11), 5) + 0.06 * n(x, y, 2)) for v in (186, 174, 164)]
    P['cuticle_d'] = tone((128, 112, 108), 9); P['claw'] = tone((54, 46, 52), 5)
    # ---- el desierto
    def chitin(base):
        def f(x, y):
            k = 0.66 + 0.4 * q(n(x, y, 13), 5); ridge = (y + 6 * math.sin(x / 9)) % 19
            return [v * k * (0.62 if ridge < 2 else 1.12 if ridge < 4 else 1) for v in base]
        return f
    P['chitin'] = chitin((226, 214, 192)); P['chitin_d'] = chitin((150, 128, 112)); P['rot'] = tone((94, 40, 52), 7, fleck=(168, 66, 58))
    P['sunny'] = lambda x, y: [min(255, v * (0.72 + 0.5 * abs((x * 0.8 + y * 1.3) % 34 / 34 - 0.5) * 2)) for v in (255, 190, 80)]
    P['sandskin'] = lambda x, y: [v * (0.8 + 0.25 * n(x, y, 9)) for v in ((150, 120, 104) if abs(n(x, y, 24) - 0.5) < 0.05 else (232, 220, 196) if n(x, y, 15) > 0.45 else (206, 186, 156))]
    P['sandbelly'] = tone((244, 236, 222), 12, 0.76, 0.26)
    return P


t.painters = painters


def blob(m, x, y, z, rx, ry, rz, mat, faces=None):
    """Un bulto redondeado: tres cajas cruzadas, cada una larga en un eje."""
    for a, b, c in ((1, 0.70, 0.74), (0.74, 1, 0.70), (0.80, 0.74, 1)):
        m.cube(x - rx * a, y - ry * b, z - rz * c, 2 * rx * a, 2 * ry * b, 2 * rz * c, mat, faces=faces)


def fan(m, x, y, z, w, h, rot, pivot, mat='fin'):
    """Una aleta de tela, sin grosor, que cuelga de su borde de arriba."""
    m.cube(x - w / 2, y - h, z, w, h, 0.1, mat, rot=rot, pivot=pivot, faces=t.THIN)


def save(name, m, mats, animations, w, h):
    t.save(name, m, mats, {f'animation.{name}.{k}': v for k, v in animations.items()}, w, h)


# ---------------------------------------------------------------- Tidal Ossuary

def rape_abisal():
    im = t.use('abyss', 'abyss_d', 'abyss_l', 'lumen', 'tooth', 'gum', 'fin'); m = Model(); m.bone('raiz'); m.bone('cuerpo', 'raiz', (0, 14, 4))
    blob(m, 0, 15, 4, 11.5, 11, 11, 'abyss'); m.cube(-8.5, 19, -8, 17, 7, 14, 'abyss', rot=(14, 0, 0)); m.cube(-7.4, 24.6, -5, 14.8, 2.2, 15, 'abyss'); m.cube(-5, 26.4, -2, 10, 1.4, 10, 'abyss_d'); m.cube(-10.8, 9, -4, 21.6, 12, 14, 'abyss')
    m.cube(-9, 12, -8.5, 18, 8, 3, 'gum'); m.cube(-6, 5, 6, 12, 9, 13, 'abyss', rot=(-8, 0, 0)); m.cube(-3.6, 9, 17, 7.2, 9, 8, 'abyss_d')
    for i in range(9):                 # los dientes de arriba, finos y torcidos para adentro
        x = -8 + 2 * i; long = (5, 8, 4.5, 9.5, 6)[i % 5]; m.cube(x - 0.45, 18 - long, -10.4 + 0.10 * x * x / 4, 0.9, long + 1, 0.9, 'tooth', rot=(-12, 0, -x * 1.2), pivot=(x, 18, -10))
    for s in (-1, 1):
        m.cube(s * 7.4 - 1.3, 21.5, -8.6, 2.6, 2.6, 2.6, 'abyss_d'); m.cube(s * 7.6 - 0.7, 22.1, -9.0, 1.4, 1.4, 1, 'lumen')       # ojitos
        for k in range(5): m.cube(s * 11.2 - 0.5, 9 + 2.6 * k, -2 + 3.2 * k, 1, 1.1, 1.1, 'lumen')                                  # puntos de luz al costado
        m.bone(f'aleta_{"i" if s < 0 else "d"}', 'cuerpo', (s * 10.5, 12, 7)); fan(m, s * 10.5, 12, 7, 9, 10, (0, 90 - s * 30, s * 58), (s * 10.5, 12, 7))
    m.bone('mandibula', 'cuerpo', (0, 11, 2)); m.cube(-10, 2.5, -13, 20, 6, 15, 'abyss', rot=(10, 0, 0), pivot=(0, 8, 2)); m.cube(-8, 1, -10.5, 16, 3, 13, 'abyss_l', rot=(10, 0, 0), pivot=(0, 8, 2))
    m.cube(-8.4, 8, -11, 16.8, 1, 12, 'gum', rot=(10, 0, 0), pivot=(0, 8, 2))
    for i in range(10):
        x = -8.6 + 1.92 * i; long = (8, 5, 10.5, 6, 9)[i % 5]; m.cube(x - 0.5, 5.5, -14.6 + 0.10 * x * x / 3, 1, long, 1, 'tooth', rot=(14, 0, x * 1.4), pivot=(x, 5.5, -13))
    P = curve([(0, 26, -5), (0, 34, -7), (0, 38, -14), (0, 34, -21)], 6)                                                          # la caña con su carnada
    for i in range(6):
        if i % 2 == 0: m.bone(f'cana{i // 2 + 1}', f'cana{i // 2}' if i else 'cuerpo', P[i])
        bar(m, P[i], P[i + 1], 1.3 - 0.12 * i, 1.3 - 0.12 * i, 'abyss_l', 0.4)
    x, y, z = P[-1]; blob(m, x, y - 1.5, z, 2.4, 2.8, 2.4, 'lumen')
    for a in (-1, 0, 1): m.cube(x + a * 1.4 - 0.25, y - 8, z - 0.2, 0.5, 5, 0.5, 'lumen', rot=(a * 9, 0, a * 14), pivot=(x, y - 3, z))
    m.bone('cola', 'cuerpo', (0, 13, 23))
    for a in (-34, -12, 12, 34): fan(m, 0, 13.5, 24, 6, 15, (90 + a, 0, 0), (0, 13.5, 24))
    m.cube(-0.05, 4, 24, 0.1, 19, 13, 'fin', faces={'north': None, 'south': None, 'up': None, 'down': None})
    m.bone('lomo', 'cuerpo', (0, 25, 12)); m.cube(-0.05, 24, 7, 0.1, 9, 12, 'fin', rot=(-18, 0, 0), pivot=(0, 24, 8), faces={'north': None, 'south': None, 'up': None, 'down': None})
    swim = dict(cuerpo={'rotation': wave(2.4, 2, 3, 0), 'position': wave(2.4, y=0.8, phase=0.2)}, cola={'rotation': wave(2.4, 0, 24, 0, cycles=2)}, mandibula={'rotation': wave(2.4, 5, base=(8, 0, 0))},
                aleta_i={'rotation': wave(2.4, 0, 0, 18, cycles=3)}, aleta_d={'rotation': wave(2.4, 0, 0, -18, cycles=3)}, cana1={'rotation': wave(2.4, 7, 0, 5, 0.1)}, cana2={'rotation': wave(2.4, 9, 0, 7, 0.25)}, cana3={'rotation': wave(2.4, 12, 0, 9, 0.4)})
    bite = anim(0.7, False, mandibula={'rotation': keys((0, 8, 0, 0), (0.25, 46, 0, 0), (0.4, -6, 0, 0), (0.7, 8, 0, 0))}, cuerpo={'rotation': keys((0, 0, 0, 0), (0.25, 16, 0, 0), (0.4, -8, 0, 0), (0.7, 0, 0, 0)), 'position': keys((0, 0, 0, 0), (0.25, 0, 0, 3), (0.4, 0, 0, -6), (0.7, 0, 0, 0))})
    save('rape_abisal', m, im, t.alive({'mover': anim(2.4, True, **swim), 'atacar': bite}, 'mover'), 4, 3)


def pez_pelicano():
    im = t.use('abyss', 'abyss_d', 'abyss_l', 'lumen', 'violet', 'tooth', 'gum', 'fin'); m = Model(); m.bone('raiz'); m.bone('cuerpo', 'raiz', (0, 12, 0))
    m.cube(-4.5, 11, -8, 9, 7, 12, 'abyss'); m.bone('craneo', 'cuerpo', (0, 13, -4)); m.cube(-4, 13, -36, 8, 4, 32, 'abyss'); m.cube(-3, 16.4, -30, 6, 1.6, 26, 'abyss_d'); m.cube(-3.6, 12, -35, 7.2, 1.2, 30, 'gum')
    for s in (-1, 1):
        m.cube(s * 3.4 - 0.8, 15, -35, 1.6, 1.8, 1.8, 'lumen')
        for k in range(12): m.cube(s * 3.7 - 0.25, 10.4, -34.5 + 2.5 * k, 0.5, 2, 0.5, 'tooth')
        m.cube(s * 4.05 - 0.05, 9, -33, 0.1, 8, 30, 'abyss_d', faces={'up': None, 'down': None, 'north': None, 'south': None})
    m.bone('mandibula', 'cuerpo', (0, 12, -4))                                                                                     # la bolsa: enorme, colgando de dos varillas
    for s in (-1, 1): bar(m, (s * 4, 11, -4), (s * 3, 9, -36), 1.6, 1.6, 'abyss_l')
    for i, (w, h, z, d) in enumerate(((8, 6, -36, 8), (10, 10, -28.5, 9), (11, 13, -20, 9), (10, 12, -11.5, 9))): m.cube(-w / 2, 10 - h, z, w, h, d, 'abyss' if i % 2 else 'abyss_d', faces={'up': 'gum'})
    for k in range(5): m.cube(-5.2 + 0.2 * k, 3 - 0.8 * (k % 2), -30 + 5 * k, 10.4 - 0.4 * k, 0.7, 0.7, 'violet')
    P = [(0, 14, 4), (0, 13.5, 20), (0, 13, 44), (0, 13, 72), (0, 13, 104)]
    Q = t.tube(m, P, 14, 4.4, 0.8, 'abyss', 1.2, bones=('cola', 'cuerpo', 2), under='abyss_l')
    for i in range(0, 13):
        m.to(f'cola{i // 2 + 1}'); x, y, z = Q[i]; r = 4.4 - 3.6 * i / 14; m.cube(-0.05, y + r, z, 0.1, 4.5 - 0.2 * i, 7.6, 'fin', faces={'north': None, 'south': None, 'up': None, 'down': None})
        if i % 2 == 0:
            for s in (-1, 1): m.cube(s * r - 0.4, y - 0.5, z + 2, 0.8, 1, 1.8, 'lumen')
    x, y, z = Q[-1]; m.to('cola7'); blob(m, x, y, z + 1, 1.8, 1.8, 3.2, 'violet')
    for a in (-1, 1): m.cube(-0.2, y - 0.2, z + 2, 0.4, 0.4, 8, 'violet', rot=(a * 14, a * 10, 0), pivot=(x, y, z + 2))
    swim = {f'cola{i}': {'rotation': wave(2.6, 0, 6 + 2.2 * i, 0, -0.11 * i)} for i in range(1, 8)}
    swim.update(cuerpo={'rotation': wave(2.6, 0, 5, 0, 0.1)}, mandibula={'rotation': wave(2.6, 4, base=(5, 0, 0))}, craneo={'rotation': wave(2.6, 2, base=(-2, 0, 0))})
    gulp = anim(1.0, False, mandibula={'rotation': keys((0, 0, 0, 0), (0.35, 52, 0, 0), (0.6, 40, 0, 0), (0.8, -6, 0, 0), (1.0, 0, 0, 0))}, craneo={'rotation': keys((0, 0, 0, 0), (0.35, -34, 0, 0), (0.8, 4, 0, 0), (1.0, 0, 0, 0))}, cuerpo={'position': keys((0, 0, 0, 0), (0.3, 0, 0, 5), (0.6, 0, 0, -9), (1.0, 0, 0, 0))})
    save('pez_pelicano', m, im, t.alive({'mover': anim(2.6, True, **swim), 'atacar': gulp}, 'mover'), 7, 3)


def medusa_corona():
    im = t.use('bell', 'bellskirt', 'strand', 'lumen', 'violet', 'gum'); m = Model(); m.bone('raiz'); m.bone('cuerpo', 'raiz', (0, 30, 0))
    for r, y, h in ((5, 40, 2.5), (8.5, 37, 3.4), (11, 33.4, 4), (12.4, 30, 3.8)):
        for a in (0, 45): m.cube(-r, y, -r * 0.62, 2 * r, h, r * 1.24, 'bell', rot=(0, a, 0), pivot=(0, y, 0)); m.cube(-r * 0.62, y, -r, r * 1.24, h, 2 * r, 'bell', rot=(0, a, 0), pivot=(0, y, 0))
    blob(m, 0, 35, 0, 5, 4, 5, 'gum'); m.bone('corona', 'cuerpo', (0, 30, 0))
    for i in range(16):
        a = i * 22.5; m.cube(-2.6, 22.5, -13.2, 5.2, 7.5, 0.1, 'bellskirt', rot=(-16, a, 0), pivot=(0, 30, 0), faces={'up': None, 'down': None, 'east': None, 'west': None})
        m.cube(-0.7, 29.3, -13.4, 1.4, 1.4, 1.4, 'lumen' if i % 2 else 'violet', rot=(0, a, 0), pivot=(0, 30, 0))
    names = []
    for i in range(12):
        a = math.radians(i * 30 + 10); x, z = 10.5 * math.sin(a), 10.5 * math.cos(a); long = 26 + 7 * (i % 3); names.append(f'hilo{i + 1}')
        m.bone(names[-1], 'cuerpo', (x, 29, z)); m.cube(x - 0.45, 29 - long * 0.5, z - 0.45, 0.9, long * 0.5, 0.9, 'strand'); m.bone(names[-1] + 'b', names[-1], (x, 29 - long * 0.5, z))
        m.cube(x - 0.3, 29 - long, z - 0.3, 0.6, long * 0.5, 0.6, 'strand'); m.cube(x - 0.6, 28 - long, z - 0.6, 1.2, 1.4, 1.2, 'lumen')
    for k in range(6): m.bone(f'largo{k + 1}', f'largo{k}' if k else 'cuerpo', (0, 29 - 9 * k, 0)); m.cube(-0.8 + 0.08 * k, 20 - 9 * k, -0.8 + 0.08 * k, 1.6 - 0.16 * k, 9, 1.6 - 0.16 * k, 'violet')
    drift = dict(cuerpo={'position': wave(3.2, y=3), 'rotation': wave(3.2, 3, 0, 3, 0.2), 'scale': wave(3.2, 0.05, -0.06, 0.05, 0.25, (1, 1, 1))}, corona={'rotation': wave(3.2, 0, 4, 0), 'scale': wave(3.2, 0.08, 0, 0.08, 0.3, (1, 1, 1))})
    for i, k in enumerate(names): drift[k] = {'rotation': wave(3.2, 9, 0, 9, i * 0.21)}; drift[k + 'b'] = {'rotation': wave(3.2, 14, 0, 12, i * 0.21 - 0.15)}
    for k in range(6): drift[f'largo{k + 1}'] = {'rotation': wave(3.2, 7, 0, 9, -0.13 * k)}
    save('medusa_corona', m, im, {'mover': anim(3.2, True, **drift)}, 3, 5)


# ---------------------------------------------------------------- Synthetic Wasteland

def centinela():
    im = t.use('steel', 'steel_d', 'cable', 'copper', 'stripe', 'spark', 'lens', 'scrap'); m = Model(); m.bone('raiz'); m.bone('cuerpo', 'raiz', (0, 18, 0))
    blob(m, 0, 18, 0, 8, 8, 8, 'steel'); m.cube(-3, 25, -3, 6, 2.5, 6, 'steel_d'); m.cube(-0.5, 27, -0.5, 1, 9, 1, 'cable'); m.cube(-1.1, 35.5, -1.1, 2.2, 2.2, 2.2, 'spark'); m.cube(-4.5, 13.5, 6.5, 9, 9, 4, 'steel_d')
    for s in (-1, 1): m.cube(s * 2.6 - 1.6, 14.5, 10, 3.2, 3.2, 1.2, 'spark'); m.cube(s * 2.6 - 1.6, 18.6, 10, 3.2, 3.2, 1.2, 'spark')
    m.bone('ojo', 'cuerpo', (0, 18, -6)); m.cube(-5.5, 12.5, -10.5, 11, 11, 4, 'steel_d', faces={'north': 'lens'}); m.cube(-6.2, 22.6, -12, 12.4, 1.6, 6, 'steel', rot=(-10, 0, 0))
    m.bone('aro1', 'cuerpo', (0, 18, 0)); m.bone('aro2', 'cuerpo', (0, 18, 0), (0, 0, 62))
    for name, r, mat in (('aro1', 15, 'steel_d'), ('aro2', 12.2, 'copper')):
        m.to(name)
        for i in range(16):
            a = i * 22.5; half = r * math.tan(math.radians(11.25)) + 0.2; m.cube(-half, 17, -r - 0.9, 2 * half, 2, 1.8, 'spark' if i % 4 == 0 else mat, rot=(0, a, 0), pivot=(0, 18, 0))
    for i in range(3):
        a = math.radians(120 * i + 60); x, z = 5 * math.sin(a), 5 * math.cos(a); P = curve([(x, 11, z), (x * 2, 5, z * 2), (x * 1.7, -3, z * 1.7), (x * 1.0, -8, z * 1.0)], 4)
        for k in range(4):
            if k % 2 == 0: m.bone(f'pata{i + 1}{"ab"[k // 2]}', f'pata{i + 1}a' if k else 'cuerpo', P[k])
            bar(m, P[k], P[k + 1], 1.5, 1.5, 'cable', 0.5)
        bar(m, P[4], (x * 0.5, -12, z * 0.5), 1.0, 1.0, 'spark')
    fly = dict(cuerpo={'position': wave(3.0, y=1.8), 'rotation': wave(3.0, 3, 0, 4, 0.3)}, ojo={'rotation': wave(3.0, 5, 14, 0, 0.1)}, aro1={'rotation': {'0.0': [0, 0, 0], '3.0': [0, 360, 0]}}, aro2={'rotation': {'0.0': [0, 0, 0], '3.0': [0, -360, 0]}})
    for i in (1, 2, 3): fly[f'pata{i}a'] = {'rotation': wave(3.0, 8, 0, 8, i / 3)}; fly[f'pata{i}b'] = {'rotation': wave(3.0, 12, 0, 12, i / 3 - 0.15)}
    zap = anim(0.6, False, ojo={'position': keys((0, 0, 0, 0), (0.2, 0, 0, 3), (0.32, 0, 0, -3), (0.6, 0, 0, 0))}, cuerpo={'rotation': keys((0, 0, 0, 0), (0.2, -14, 0, 0), (0.32, 10, 0, 0), (0.6, 0, 0, 0))})
    save('centinela', m, im, t.alive({'mover': anim(3.0, True, **fly), 'atacar': zap}, 'mover'), 3, 3)


def legs(names, period, lift, swing, order):
    """Pasos: cada pata va adelante y atras y dobla la de abajo cuando la levanta."""
    out = {}
    for name, phase in zip(names, order):
        out[name] = {'rotation': wave(period, swing, phase=phase)}; out[name + '_b'] = {'rotation': wave(period, lift, phase=phase + 0.25, base=(lift, 0, 0))}
    return out


def chatarrero():
    im = t.use('steel', 'steel_d', 'scrap', 'cable', 'copper', 'stripe', 'amber', 'spark', 'grill', 'tooth'); m = Model(); m.bone('raiz'); m.bone('cuerpo', 'raiz', (0, 19, 0))
    m.cube(-6, 16, -12, 12, 9, 13, 'scrap'); m.cube(-5, 15, 0, 10, 8, 13, 'steel_d'); m.cube(-6.8, 22, -11, 13.6, 4, 9, 'stripe', rot=(4, 0, 0)); m.cube(-3.5, 14, -10, 7, 3, 20, 'cable')
    for k in range(5): m.cube(-0.9, 25 - 0.5 * k, -9 + 4.6 * k, 1.8, 4.5 - 0.5 * k, 2.4, 'steel', rot=(-22, 0, 0))
    for s in (-1, 1): m.cube(s * 5.4 - 1.2, 23, 3, 2.4, 8, 2.4, 'copper', rot=(-24, 0, s * 10)); m.cube(s * 6 - 1, 30, 0, 2, 1.6, 2, 'amber', rot=(-24, 0, s * 10))
    m.bone('cuello', 'cuerpo', (0, 23, -11)); bar(m, (0, 22, -10), (0, 26, -17), 5, 5, 'cable', 1); bar(m, (3, 21, -10), (3, 25, -17), 1.2, 1.2, 'copper'); bar(m, (-3, 21, -10), (-3, 25, -17), 1.2, 1.2, 'copper')
    m.bone('cabeza', 'cuello', (0, 26, -17)); m.cube(-4.5, 23, -26, 9, 7, 10, 'steel', faces={'north': 'grill'}); m.cube(-3.6, 29.4, -24, 7.2, 2, 7, 'scrap')
    for s in (-1, 1): m.cube(s * 4.6 - 0.6, 29, -20, 1.2, 6, 3, 'steel_d', rot=(-26, 0, s * 12)); m.cube(s * 4.7 - 0.4, 25.5, -23, 0.8, 2, 2, 'spark')
    m.bone('mandibula', 'cabeza', (0, 23.5, -17)); m.cube(-4.2, 20.6, -26.5, 8.4, 2.6, 10, 'steel_d')
    for i in range(5): m.cube(-3.8 + 1.7 * i, 22.8, -26.6, 0.8, 2.2, 0.8, 'tooth'); m.cube(-3.8 + 1.7 * i, 22.4, -24.4 + 1.0 * (i % 2), 0.8, 1.8, 0.8, 'tooth')
    names = []
    for z, tag in ((-9, 'a'), (9, 'b')):
        for s, side in ((-1, 'i'), (1, 'd')):
            name = f'pata_{tag}{side}'; names.append(name); knee = z + (4 if tag == 'b' else 3); x = s * 6.6
            m.bone(name, 'cuerpo', (x, 19, z)); blob(m, x, 19, z, 2.6, 2.8, 2.8, 'steel_d'); bar(m, (x, 19, z), (x, 10.5, knee), 2.6, 3.2, 'steel', 1); bar(m, (x + s * 1.6, 18, z - 1), (x + s * 1.6, 11.5, knee - 1), 0.8, 0.8, 'copper')
            m.bone(name + '_b', name, (x, 10.5, knee)); bar(m, (x, 10.5, knee), (x, 1.6, knee - 5), 2, 2.2, 'scrap', 0.8); m.cube(x - 1.8, 0, knee - 8, 3.6, 1.8, 5, 'steel_d'); m.cube(x - 0.5, 0, knee - 9.4, 1, 1, 2, 'tooth')
    P = curve([(0, 21, 12), (0, 25, 19), (0, 24, 27), (0, 29, 33)], 6)
    for i in range(6):
        if i % 2 == 0: m.bone(f'cola{i // 2 + 1}', f'cola{i // 2}' if i else 'cuerpo', P[i])
        bar(m, P[i], P[i + 1], 1.8 - 0.16 * i, 1.8 - 0.16 * i, 'cable', 0.5)
    m.cube(-1.1, P[-1][1] - 1, P[-1][2] - 1, 2.2, 2.2, 2.2, 'spark')
    idle = dict(cuerpo={'position': wave(2.0, y=0.4)}, cabeza={'rotation': wave(4.0, 4, 16, 0)}, mandibula={'rotation': wave(2.0, 3, base=(4, 0, 0))}, **{f'cola{i}': {'rotation': wave(2.0, 5, 12, 0, -0.12 * i)} for i in (1, 2, 3)})
    run = dict(cuerpo={'position': wave(0.6, y=1.2, cycles=2), 'rotation': wave(0.6, 3, 0, 2)}, cuello={'rotation': wave(0.6, 5, phase=0.2)}, mandibula={'rotation': wave(0.6, 5, base=(10, 0, 0))}, **{f'cola{i}': {'rotation': wave(0.6, 4, 14, 0, -0.12 * i)} for i in (1, 2, 3)}, **legs(names, 0.6, 26, 30, (0, 0.5, 0.42, 0.92)))
    idle = {k: v for k, v in idle.items()}; idle['cabeza'] = {'rotation': wave(2.0, 4, 12, 0)}
    bite = anim(0.6, False, cuello={'rotation': keys((0, 0, 0, 0), (0.2, 24, 0, 0), (0.34, -18, 0, 0), (0.6, 0, 0, 0))}, mandibula={'rotation': keys((0, 0, 0, 0), (0.22, 40, 0, 0), (0.36, -6, 0, 0), (0.6, 0, 0, 0))}, cuerpo={'position': keys((0, 0, 0, 0), (0.2, 0, -2, 3), (0.34, 0, 0, -5), (0.6, 0, 0, 0))})
    save('chatarrero', m, im, t.alive({'quieto': anim(2.0, True, **idle), 'mover': anim(0.6, True, **run), 'atacar': bite}, 'quieto'), 4, 3)


# ---------------------------------------------------------------- la Luna

def traje_vacio():
    im = t.use('suit', 'suit_d', 'red', 'strap', 'visor', 'steel', 'black', 'cable'); m = Model(); m.bone('raiz'); m.bone('cuerpo', 'raiz', (0, 13, 0)); m.bone('torso', 'cuerpo', (0, 14, 0))
    m.cube(-5.2, 13, -3.2, 10.4, 12, 6.6, 'suit'); m.cube(-4.6, 11.4, -2.8, 9.2, 2.4, 5.8, 'suit_d'); m.cube(-5.4, 17, -4, 10.8, 1.2, 7.8, 'strap'); m.cube(-3.4, 18.4, -5, 6.8, 4.6, 2.2, 'steel'); m.cube(-2.8, 22, -5.2, 1.4, 0.8, 0.6, 'red'); m.cube(1.4, 22, -5.2, 1.4, 0.8, 0.6, 'black')
    m.cube(-5, 14, 3.2, 10, 13, 5.4, 'suit'); m.cube(-4, 26.6, 3.8, 8, 2, 4.2, 'suit_d'); m.cube(3.0, 28, 6, 0.5, 9, 0.5, 'cable', rot=(-14, 0, 12)); m.cube(-3.4, 15.4, 8.4, 6.8, 5, 0.8, 'strap')
    for s in (-1, 1):
        P = curve([(s * 2.4, 20, -4.6), (s * 5.4, 19, -6.4), (s * 6.8, 17, -2), (s * 5, 17, 4)], 5)
        for i in range(5): bar(m, P[i], P[i + 1], 1.1, 1.1, 'red' if s < 0 else 'cable', 0.4)
    m.bone('cabeza', 'torso', (0, 25, 0), (6, 0, 9)); blob(m, 0, 30, 0, 5.2, 5.2, 5.2, 'suit'); m.cube(-4.1, 26.2, -5.9, 8.2, 7.6, 3, 'suit_d', faces={'north': 'visor'}); m.cube(-4.6, 33.4, -6.4, 9.2, 1.1, 5, 'suit_d', rot=(-12, 0, 0)); m.cube(-4, 24.6, -3.6, 8, 1.4, 7.2, 'steel')
    for s, side in ((-1, 'i'), (1, 'd')):
        m.bone(f'brazo_{side}', 'torso', (s * 6.4, 23.4, 0), (0, 0, s * 7)); m.cube(s * 7.2 - 2.4, 17, -2.4, 4.8, 8, 4.8, 'suit'); m.cube(s * 7.2 - 2.6, 20.4, -2.6, 5.2, 1.2, 5.2, 'red' if side == 'd' else 'suit_d')
        m.bone(f'brazo_{side}_b', f'brazo_{side}', (s * 7.2, 17, 0)); m.cube(s * 7.2 - 2.1, 9.6, -2.1, 4.2, 8, 4.2, 'suit'); m.cube(s * 7.2 - 2.3, 10, -2.3, 4.6, 1.3, 4.6, 'steel'); m.cube(s * 7.2 - 1.9, 6.4, -2, 3.8, 3.6, 4, 'strap')
        for k in range(3): m.cube(s * 7.2 - 1.8 + 1.3 * k, 4.4, -1.7, 1.0, 2.4, 1.6, 'strap')
        m.bone(f'pata_{side}', 'cuerpo', (s * 2.8, 12.6, 0)); m.cube(s * 2.8 - 2.5, 6.6, -2.5, 5, 6.6, 5, 'suit'); m.bone(f'pata_{side}_b', f'pata_{side}', (s * 2.8, 6.8, 0))
        m.cube(s * 2.8 - 2.2, 1.6, -2.2, 4.4, 5.4, 4.4, 'suit'); m.cube(s * 2.8 - 2.5, 5.6, -2.7, 5, 1.2, 2, 'suit_d'); m.cube(s * 2.8 - 2.6, 0, -4, 5.2, 2.4, 7, 'suit_d', faces={'down': 'strap', 'north': 'strap'})
    idle = dict(torso={'rotation': wave(4.0, 2, 0, 2)}, cabeza={'rotation': wave(4.0, 3, 6, 5, 0.2)}, brazo_i={'rotation': wave(4.0, 5, 0, 2, 0.1)}, brazo_d={'rotation': wave(4.0, 5, 0, -2, 0.4)}, raiz={'position': wave(4.0, y=0.25, base=(0, 0.25, 0))})
    walk = dict(raiz={'position': wave(1.8, y=1.6, cycles=2, base=(0, 1.6, 0))}, cuerpo={'rotation': wave(1.8, 0, 0, 5)}, torso={'rotation': wave(1.8, 3, 7, 0, 0.25, (9, 0, 0))}, cabeza={'rotation': wave(1.8, 4, 0, 9, 0.1)}, brazo_i={'rotation': wave(1.8, 24, 0, 0, 0.5, (-12, 0, -8))}, brazo_d={'rotation': wave(1.8, 24, 0, 0, 0, (-12, 0, 8))},
                brazo_i_b={'rotation': wave(1.8, 10, base=(-22, 0, 0))}, brazo_d_b={'rotation': wave(1.8, 10, 0, 0, 0.5, (-22, 0, 0))}, **legs(('pata_i', 'pata_d'), 1.8, 20, 28, (0, 0.5)))
    grab = anim(0.8, False, brazo_i={'rotation': keys((0, 0, 0, 0), (0.3, -128, 0, -8), (0.45, -62, 0, 10), (0.8, 0, 0, 0))}, brazo_d={'rotation': keys((0, 0, 0, 0), (0.34, -120, 0, 8), (0.5, -56, 0, -10), (0.8, 0, 0, 0))}, torso={'rotation': keys((0, 0, 0, 0), (0.3, -12, 0, 0), (0.48, 22, 0, 0), (0.8, 0, 0, 0))})
    save('traje_vacio', m, im, t.alive({'quieto': anim(4.0, True, **idle), 'mover': anim(1.8, True, **walk), 'atacar': grab}, 'quieto'), 2, 3)


def tardigrado():
    im = t.use('cuticle', 'cuticle_d', 'claw', 'gum', 'black'); m = Model(); m.bone('raiz'); m.bone('cuerpo', 'raiz', (0, 14, 0)); names = []
    for i, (z, r) in enumerate(((-13, 8.2), (-4, 10.2), (5.5, 10.6), (14.5, 9))):
        m.bone(f'anillo{i + 1}', 'cuerpo', (0, 14, z)); blob(m, 0, 14.5, z, r, r * 0.92, 6.6, 'cuticle'); m.cube(-r * 0.7, 14.5 + r * 0.72, z - 4.6, r * 1.4, r * 0.3, 9.2, 'cuticle_d')
        for s, side in ((-1, 'i'), (1, 'd')):
            name = f'pata{i + 1}{side}'; names.append(name); x = s * r * 0.72; m.bone(name, f'anillo{i + 1}', (x, 9, z)); bar(m, (x, 10, z), (x + s * 3.6, 3.4, z + (3 if i == 3 else -1)), 5.4, 5.4, 'cuticle', 2)
            for k in range(4): m.cube(x + s * 3.6 - 2.4 + 1.5 * k, 0, z - (0 if i == 3 else 5) - 0.6 + (2 if i == 3 else 0), 0.7, 0.8, 4, 'claw', rot=(14, 0, 0))
    m.bone('cabeza', 'anillo1', (0, 14.5, -17)); blob(m, 0, 14, -20.5, 6.4, 6, 5.4, 'cuticle'); m.cube(-3, 11.5, -27.4, 6, 5.4, 4.4, 'cuticle_d'); m.cube(-2.1, 12.3, -28.2, 4.2, 3.8, 1.6, 'gum'); m.cube(-1.2, 13.1, -28.4, 2.4, 2.2, 1, 'black')
    for s in (-1, 1): m.cube(s * 5 - 0.7, 16, -23.6, 1.4, 1.5, 1.2, 'black'); m.cube(s * 3.2 - 0.3, 18, -26, 0.6, 0.6, 3.4, 'claw', rot=(20, s * 24, 0))
    def move(p, swing): return dict(cabeza={'rotation': wave(p, 5, 9, 0)}, **{f'anillo{i}': {'rotation': wave(p, 2, 4, 3, -0.16 * i)} for i in (1, 2, 3, 4)}, **{k: {'rotation': wave(p, swing, 0, 5, 0.5 * (i % 2) + 0.17 * (i // 2))} for i, k in enumerate(names)})
    save('tardigrado', m, im, {'quieto': anim(4.0, True, **move(4.0, 4)), 'mover': anim(1.6, True, **move(1.6, 24))}, 4, 3)


# ---------------------------------------------------------------- Ashen Realm

def escorpion_solar():
    im = t.use('chitin', 'chitin_d', 'rot', 'sunny', 'claw', 'black'); m = Model(); m.bone('raiz'); m.bone('cuerpo', 'raiz', (0, 9, 0))
    m.cube(-7, 6.5, -11, 14, 6.5, 11, 'chitin'); m.cube(-5.4, 12.2, -10, 10.8, 1.8, 9, 'chitin_d'); m.cube(-5.6, 5, -10, 11.2, 2, 20, 'rot')
    for i, (w, h) in enumerate(((13.4, 6.4), (12.6, 6), (11.2, 5.4), (9.4, 4.8))): m.cube(-w / 2, 6.8, 0.4 + 4.2 * i, w, h, 4.6, 'chitin' if i % 2 else 'chitin_d', rot=(3, 0, 0))
    for x, y, z, r, a, b in ((-3, 13, -4, 7, -16, 14), (2.4, 13, -1, 10, 12, -10), (0, 12.6, 5, 7.5, 26, 6), (-4, 12, 8, 5, 18, 26)): m.cube(x - 1.4, y, z - 1.4, 2.8, r, 2.8, 'sunny', rot=(a, 0, b), pivot=(x, y, z)); m.cube(x - 0.8, y + r, z - 0.8, 1.6, 2, 1.6, 'sunny', rot=(a, 0, b), pivot=(x, y, z))
    for s in (-1, 1):
        m.cube(s * 2 - 0.8, 12.6, -11.4, 1.6, 1.6, 1.2, 'sunny'); m.cube(s * 5 - 0.5, 11.2, -11.4, 1, 1, 1, 'sunny'); m.cube(s * 2.2 - 1.2, 6.4, -13.6, 2.4, 3, 3.4, 'chitin_d')
    legs_ = []
    for k in range(4):
        for s, side in ((-1, 'i'), (1, 'd')):
            z = -8 + 4.6 * k; out = -5 + 4.6 * k; name = f'pata{k + 1}{side}'; legs_.append(name); m.bone(name, 'cuerpo', (s * 6.4, 8.5, z)); bar(m, (s * 6, 8.5, z), (s * 14, 14, z + out * 0.4), 2, 2.4, 'chitin_d', 0.6)
            m.bone(name + '_b', name, (s * 14, 14, z + out * 0.4)); bar(m, (s * 14, 14, z + out * 0.4), (s * 20, 5, z + out * 0.8), 1.5, 1.8, 'chitin', 0.6); bar(m, (s * 20, 5, z + out * 0.8), (s * 22.5, 0, z + out), 1.0, 1.0, 'claw', 0.4)
    for s, side in ((-1, 'i'), (1, 'd')):
        m.bone(f'brazo_{side}', 'cuerpo', (s * 6, 9, -10)); bar(m, (s * 5.6, 9, -9), (s * 13, 11, -15), 3, 3.4, 'chitin_d', 1); m.bone(f'brazo_{side}_b', f'brazo_{side}', (s * 13, 11, -15)); bar(m, (s * 13, 11, -15), (s * 11, 10, -23), 3.4, 3.8, 'chitin', 1)
        blob(m, s * 10.4, 10, -26.4, 4, 3.6, 5, 'chitin'); bar(m, (s * 12.6, 10, -29), (s * 9.6, 10, -38), 2.4, 2.8, 'chitin'); m.cube(s * 9.2 - 0.9, 9, -31, 1.8, 2, 2, 'sunny')
        m.bone(f'pinza_{side}', f'brazo_{side}_b', (s * 7.8, 10, -29)); bar(m, (s * 7.8, 10, -28.6), (s * 7.6, 10, -37), 2, 2.4, 'chitin_d')
    P = curve([(0, 9.5, 17), (0, 15, 26), (0, 27, 31), (0, 38, 27), (0, 43, 14), (0, 41, 1)], 7)
    for i in range(7): m.bone(f'cola{i + 1}', f'cola{i}' if i else 'cuerpo', P[i]); r = 3.6 - 0.24 * i; bar(m, P[i], P[i + 1], 2 * r, 1.8 * r, 'chitin' if i % 2 else 'chitin_d', -0.6); bar(m, P[i], P[i + 1], r, 2.1 * r, 'rot', 0.6)
    x, y, z = P[-1]; blob(m, x, y - 1, z - 1.5, 3, 3, 3.6, 'chitin'); bar(m, (0, y - 2, z - 3), (0, y - 8, z - 9), 2.2, 2.2, 'sunny'); bar(m, (0, y - 8, z - 9), (0, y - 12, z - 10), 1.2, 1.2, 'sunny')
    tail = lambda p, k: {f'cola{i}': {'rotation': wave(p, k, k * 0.8, 0, -0.09 * i)} for i in range(1, 8)}
    idle = dict(cuerpo={'position': wave(2.8, y=0.3)}, brazo_i={'rotation': wave(2.8, 3, 5, 0)}, brazo_d={'rotation': wave(2.8, 3, -5, 0, 0.2)}, pinza_i={'rotation': wave(2.8, 0, 7, 0, base=(0, -7, 0))}, pinza_d={'rotation': wave(2.8, 0, -7, 0, 0.3, (0, 7, 0))}, **tail(2.8, 2.4))
    walk = dict(idle and {k: v for k, v in idle.items() if not k.startswith(('cola', 'cuerpo', 'brazo', 'pinza'))}, cuerpo={'position': wave(0.7, y=0.5, cycles=2)}, brazo_i={'rotation': wave(0.7, 3, 6, 0)}, brazo_d={'rotation': wave(0.7, 3, 6, 0)}, **tail(0.7, 2))
    for i, k in enumerate(legs_): walk[k] = {'rotation': wave(0.7, 0, 16, 7, 0.5 * (i % 2) + 0.25 * (i // 2))}; walk[k + '_b'] = {'rotation': wave(0.7, 0, 0, 10, 0.5 * (i % 2) + 0.25 * (i // 2) + 0.2)}
    sting = {f'cola{i}': {'rotation': keys((0, 0, 0, 0), (0.25, -7, 0, 0), (0.42, 24 if i < 4 else -17, 0, 0), (0.9, 0, 0, 0))} for i in range(1, 8)}
    sting.update(brazo_i={'rotation': keys((0, 0, 0, 0), (0.25, 0, -26, 0), (0.45, 0, 16, 0), (0.9, 0, 0, 0))}, brazo_d={'rotation': keys((0, 0, 0, 0), (0.25, 0, 26, 0), (0.45, 0, -16, 0), (0.9, 0, 0, 0))}, cuerpo={'position': keys((0, 0, 0, 0), (0.25, 0, -1, 4), (0.42, 0, 0, -5), (0.9, 0, 0, 0))})
    save('escorpion_solar', m, im, t.alive({'quieto': anim(2.8, True, **idle), 'mover': anim(0.7, True, **walk), 'atacar': anim(0.9, False, **sting)}, 'quieto'), 4, 4)


def manta_de_arena():
    im = t.use('sandskin', 'sandbelly', 'chitin_d', 'sunny', 'black', 'rot'); m = Model(); m.bone('raiz'); m.bone('cuerpo', 'raiz', (0, 10, 0)); under = {'down': 'sandbelly'}
    m.cube(-7, 7.5, -15, 14, 5.5, 28, 'sandskin', faces=under); m.cube(-5, 12.6, -11, 10, 2, 20, 'chitin_d'); m.cube(-8.5, 8.2, -11, 17, 4, 20, 'sandskin', faces=under); m.cube(-4.6, 8.4, -18.4, 9.2, 3.6, 4, 'sandskin', faces=under); m.cube(-3.4, 8.2, -18.9, 6.8, 1.4, 1, 'black')
    for k in range(5): m.cube(-0.8, 14.2 - 0.3 * abs(k - 1), -8 + 4 * k, 1.6, 3.4 - 0.4 * abs(k - 1), 2, 'sunny', rot=(-26, 0, 0))
    for s in (-1, 1): bar(m, (s * 4.6, 9.6, -17), (s * 5.4, 9, -25), 2.4, 1.6, 'chitin_d'); m.cube(s * 6 - 0.9, 11, -14.6, 1.8, 1.8, 2, 'sunny')
    for s, side in ((-1, 'i'), (1, 'd')):
        parent = 'cuerpo'
        for k, (x, w, z0, d, h) in enumerate(((8, 11, -11, 21, 3.2), (19, 10, -8, 16, 2.4), (29, 9, -4, 11, 1.7), (38, 8, 0.5, 6, 1.1))):      # el ala, en cuatro tramos
            m.bone(f'ala_{side}{k + 1}', parent, (s * x, 10, 0)); parent = f'ala_{side}{k + 1}'; m.cube(s * x if s > 0 else -x - w, 10 - h / 2, z0, w, h, d, 'sandskin', faces=under)
            m.cube((s * x if s > 0 else -x - w), 10.4, z0 - 0.9, w, 0.8, 1.6, 'chitin_d'); m.cube(s * (x + w / 2) - 0.9, 10 + h / 2 - 0.5, z0 + d * 0.45, 1.8, 0.9, 1.8, 'sunny')
    P = [(0, 10, 12), (0, 10, 26), (0, 10, 44), (0, 10, 66)]; Q = t.tube(m, P, 10, 2.2, 0.5, 'chitin_d', 0.9, bones=('cola', 'cuerpo', 2)); m.cube(-1, 9, 65, 2, 2, 5, 'sunny', rot=(0, 0, 45))
    def fly(p, k): return dict(cuerpo={'position': wave(p, y=1.6 * k, phase=0.5), 'rotation': wave(p, 3 * k, phase=0.2)}, **{f'ala_{side}{i}': {'rotation': wave(p, 0, 0, s * k * (9 + 3 * i), -0.10 * i)} for s, side in ((-1, 'i'), (1, 'd')) for i in (1, 2, 3, 4)}, **{f'cola{i}': {'rotation': wave(p, 5 * k, 5, 0, -0.12 * i)} for i in range(1, 6)})
    save('manta_de_arena', m, im, {'mover': anim(2.2, True, **fly(2.2, 1.0))}, 6, 2)


ALL = dict(rape_abisal=rape_abisal, pez_pelicano=pez_pelicano, medusa_corona=medusa_corona, centinela=centinela, chatarrero=chatarrero, traje_vacio=traje_vacio, tardigrado=tardigrado, escorpion_solar=escorpion_solar, manta_de_arena=manta_de_arena)
if __name__ == '__main__':
    for name in sys.argv[1:] or ALL: ALL[name]()
