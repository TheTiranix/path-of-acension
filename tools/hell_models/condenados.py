# Los que llenan el Infierno: el alma condenada (cuerpos flacos y desnudos de los grabados de Dore, con su cadena), el malebranche del canto XXI
# (cuerpo de hombre musculoso, alas de murcielago, cuernos, cola y un gancho largo) y el diablillo.
# Uso: python tools/hell_models/condenados.py
from taller import *

SOUL = ('skin', 'skin_d', 'rag', 'hair', 'iron', 'black', 'wound', 'bone', 'eye', 'glow')
DEMON = ('hide', 'hide_d', 'horn', 'membrane', 'iron', 'black', 'bone', 'ember', 'eye', 'rag', 'maw', 'fur', 'fur_d', 'fur_rag')
S = (('der', -1), ('izq', 1))


def soul():
    m = Model(); m.bone('raiz')
    def flesh(*a, **k): k['faces'] = {'down': 'skin_d', **k.get('faces', {})}; m.cube(*a, 'skin', **k)
    m.bone('cuerpo', 'raiz', (0, 14, 0))
    for n, s in S:
        x = s * 1.9
        m.bone('pierna_' + n, 'cuerpo', (x, 14, 0)); flesh(x - 1.5, 7, -1.5, 3, 7.4, 3)
        m.bone('canilla_' + n, 'pierna_' + n, (x, 7.4, 0)); flesh(x - 1.2, 1, -1.1, 2.4, 6.6, 2.4); flesh(x - 1.5, 6.4, -1.6, 3, 1.8, 2.6); flesh(x - 1.3, 0, -3, 2.6, 1.3, 4.4)
    m.to('canilla_der'); m.cube(-3.5, 1.4, -1.6, 3.2, 1.4, 3.2, 'iron')                                  # grillete
    m.bone('cadena1', 'canilla_der', (-1.9, 1.6, 1.4))
    for k in range(4): m.cube(-2.3 if k % 2 else -2.6, 0.2, 1.8 + k * 1.7, 0.8 if k % 2 else 1.4, 1.4 if k % 2 else 0.8, 1.9, 'iron')
    m.bone('cadena2', 'cadena1', (-1.9, 0.6, 8.4))
    for k in range(4): m.cube(-2.3 if k % 2 else -2.6, 0.1, 8.4 + k * 1.7, 0.8 if k % 2 else 1.4, 1.4 if k % 2 else 0.8, 1.9, 'iron')
    m.to('cuerpo'); flesh(-3.2, 12.6, -1.7, 6.4, 3, 3.4)
    m.bone('trapo', 'cuerpo', (0, 14.6, 0)); m.cube(-3.6, 13.4, -2.1, 7.2, 2, 4.2, 'rag'); m.cube(-3.1, 7.2, -2.3, 6.2, 7.2, 0.3, 'rag', faces=THIN); m.cube(-3.1, 6.6, 2, 6.2, 7.8, 0.3, 'rag', faces=THIN)
    m.bone('torso', 'cuerpo', (0, 15, 0)); flesh(-2.4, 15, -1.3, 4.8, 4, 2.8); flesh(-3.7, 18.4, -1.8, 7.4, 6, 3.8)
    for s in (-1, 1):
        for k in range(4): m.cube(s * 2.1 - 1.5, 18.7 + k * 1.3, -2.05, 3, 0.55, 0.5, 'bone' if k == 1 and s > 0 else 'skin')              # costillas marcadas
        flesh(s * 3.4 - 1, 23, -1.5, 2, 1.8, 3)
    for k in range(6): m.cube(-0.5, 15.4 + k * 1.5, 1.7 if k > 1 else 1.3, 1, 0.9, 0.8, 'skin_d')
    m.cube(0.4, 19.2, 1.9, 2.8, 4.4, 0.3, 'wound', rot=(0, 0, 18)); m.cube(-3, 20, 1.9, 2, 3.2, 0.3, 'wound', rot=(0, 0, -24))       # latigazos
    m.bone('cabeza', 'torso', (0, 24.4, 0)); flesh(-1.1, 24, -1, 2.2, 2, 2.2); flesh(-2.5, 26.4, -2.9, 5, 4.8, 5.2); flesh(-2, 25.4, -2.8, 4, 1.6, 3.4)
    for s in (-1, 1): m.cube(s * 1.2 - 0.8, 28, -3.05, 1.6, 1.3, 0.5, 'black'); m.cube(s * 1.2 - 0.3, 28.4, -3.15, 0.6, 0.6, 0.4, 'glow'); m.cube(s * 1.3 - 0.9, 29.2, -3.3, 1.8, 0.6, 0.8, 'skin', rot=(0, 0, -s * 14))
    m.cube(-0.45, 27, -3.5, 0.9, 1.8, 0.9, 'skin'); m.cube(-1.1, 25.7, -3, 2.2, 1.2, 0.5, 'black')
    m.bone('mandibula', 'cabeza', (0, 26, -0.6)); flesh(-1.7, 24.4, -2.9, 3.4, 1.3, 2.8)
    m.bone('pelo', 'cabeza', (0, 31, 0)); m.cube(-2.8, 24.6, 0.4, 5.6, 7, 2.4, 'hair', faces={'up': 'hair'})
    for s in (-1, 1): m.cube(s * 2.75 - 0.2, 25, -1.6, 0.4, 6.4, 3.4, 'hair')
    for n, s in S:
        x = s * 4.6
        m.bone('brazo_' + n, 'torso', (s * 3.9, 24, 0), (0, 0, s * -6)); flesh(x - 1.05, 17.4, -1.1, 2.1, 7, 2.2)
        m.bone('antebrazo_' + n, 'brazo_' + n, (x, 17.8, 0), (-10, 0, 0)); flesh(x - 0.9, 11.4, -0.95, 1.8, 6.8, 1.9); flesh(x - 1, 9.6, -1.2, 2, 2.2, 2.4)
        for k in range(3): flesh(x - 0.9 + k * 0.7, 7.6, -1.1 + 0.2 * k, 0.55, 2.4, 0.6)
    return m


FLAT = {'up': None, 'down': None, 'east': None, 'west': None}


def bat(m, s, n, x, y, z, k):
    """Ala de murcielago: el hueso sube, y de la muneca salen los dedos que estiran el cuero. El cuero va cortado en tiras que siguen a los dedos."""
    wrist = (s * (x + 10 * k), y + 11 * k, z + 4 * k)
    def strip(cx, w, top, low, cz): m.cube(cx - w / 2 if s > 0 else -cx - w / 2, y + low * k, cz, w, (top - low) * k, 0.3, 'membrane', faces=FLAT)
    m.bone(f'ala_{n}1', 'torso', (s * x, y, z)); bar(m, (s * x, y, z), wrist, 2.4 * k, 2.4 * k, 'hide_d', 1.4); m.cube(s * (x + 5 * k) - 1.1 * k, y + 4.4 * k, z + 1 * k, 2.2 * k, 2.4 * k, 2 * k, 'hide_d', rot=(0, 0, -s * 45))
    for i, (top, low) in enumerate(((2.4, -13), (5.6, -15.4), (8.6, -14.6), (11, -13))): strip(x + (1.25 + 2.5 * i) * k, 2.6 * k, top, low, z + (1.2 + 0.9 * i) * k)
    m.bone(f'ala_{n}2', f'ala_{n}1', wrist); a, b, c = wrist
    bar(m, wrist, (a - s * 1.4 * k, b + 4.6 * k, c - 2.6 * k), 1.3 * k, 1.3 * k, 'horn'); m.cube(a - 1.5 * k, b - 1.5 * k, c - 1.2 * k, 3 * k, 3 * k, 2.8 * k, 'hide_d')             # la una del pulgar y la muneca
    for mid, tip in (((10, 5), (19, 1)), ((9, -5), (15.5, -13)), ((4, -9), (7, -21))):
        M, Z = (a + s * mid[0] * k, b + mid[1] * k, c + 0.4 * k), (a + s * tip[0] * k, b + tip[1] * k, c + 2.2 * k)
        bar(m, wrist, M, 1.2 * k, 1.2 * k, 'hide_d', 0.5); bar(m, M, Z, 0.9 * k, 0.9 * k, 'hide_d', 0.4); bar(m, Z, (Z[0] + s * 1.2 * k, Z[1] - 1.8 * k, Z[2]), 0.6 * k, 0.6 * k, 'horn')
    for i, (top, low) in enumerate(((1.2, -17), (2.6, -21.5), (3.9, -19), (5, -14.6), (4.6, -14.2), (3.2, -9), (1.6, -3.4))): strip(x + (10 + 1.3 + 2.55 * i) * k, 2.7 * k, 11 + top, 11 + low, z + (4.6 + 0.35 * i) * k)


def horned(m, y, z, r, long, curl):
    for s in (-1, 1):
        P = curve([(s * r * 0.7, y, z), (s * (r + long * 0.35), y + long * 0.35, z + 0.6), (s * (r + long * curl), y + long * 0.85, z - 0.6), (s * (r + long * (curl - 0.35)), y + long * 1.25, z - 2.4)], 6)
        for i in range(6): t = 1.35 * (1 - i / 6.6) * (0.6 + r / 7); bar(m, P[i], P[i + 1], 2 * t, 2 * t, 'horn', t * 0.8)


def spade(m, tip, rot, k):
    for w, d, a in ((1.2, 1.4, 0), (4.4, 1.4, 1), (3.2, 1.4, 2.2), (1.6, 1.6, 3.4)): m.cube(tip[0] - w * k / 2, tip[1] - 0.4 * k, tip[2] - (a + d) * k, w * k, 0.8 * k, d * k, 'horn', rot=rot, pivot=tip)


def malebranche():
    m = Model(); m.bone('raiz')
    def flesh(*a, **k): k['faces'] = {'down': 'hide_d', 'south': 'hide_d', **k.get('faces', {})}; m.cube(*a, 'hide', **k)
    m.bone('cuerpo', 'raiz', (0, 18, 0))
    for n, s in S:                 # patas de cabra
        x = s * 3.4
        m.bone('pierna_' + n, 'cuerpo', (x, 18, 0), (-22, 0, s * -4)); m.cube(x - 2.4, 12.6, -2.8, 4.8, 6.6, 5.6, 'fur'); m.cube(x - 2, 9.6, -2.6, 4, 4.4, 4.8, 'fur'); m.cube(x - 2.7, 10.4, -3.1, 5.4, 5.6, 6.2, 'fur_rag', faces={'up': None, 'down': None})
        m.bone('canilla_' + n, 'pierna_' + n, (x, 10, 0.4), (52, 0, 0)); m.cube(x - 1.6, 3.4, -1.4, 3.2, 7.6, 3.2, 'fur'); m.cube(x - 2, 1.8, -1.8, 4, 5.4, 4, 'fur_rag', faces={'up': None, 'down': None}); m.cube(x - 0.6, 8.8, 1.4, 1.2, 1.6, 2.6, 'horn', rot=(24, 0, 0))
        m.bone('pata_' + n, 'canilla_' + n, (x, 4, 0.4), (-34, 0, 0)); m.cube(x - 1.1, -2.6, -0.9, 2.2, 7, 2.2, 'fur_d')
        for t in (-1, 1): m.cube(x + t * 0.95 - 0.8, -4.4, -2.8, 1.6, 2.4, 4.2, 'black', rot=(0, -t * 7, 0))
    m.to('cuerpo'); flesh(-4.6, 16, -2.8, 9.2, 5, 5.8); m.cube(-5, 18.6, -3.2, 10, 1.6, 6.6, 'iron')
    m.bone('trapo', 'cuerpo', (0, 19, -3)); m.cube(-2.8, 8.6, -3.6, 5.6, 10.4, 0.3, 'rag', faces=THIN); m.cube(-1.4, 17.8, -4, 2.8, 2.8, 1, 'bone', faces={'north': 'eye'})
    P = curve([(0, 18, 3), (0, 14, 8), (2, 9, 13), (5, 9, 19), (8, 14, 22)], 9)
    for i in range(9):
        if i % 3 == 0: m.bone(f'cola{i // 3 + 1}', f'cola{i // 3}' if i else 'cuerpo', P[i])
        t = 1.4 - 0.11 * i; bar(m, P[i], P[i + 1], 2 * t, 2 * t, 'hide_d', t)
    spade(m, P[-1], aim(P[-2], P[-1])[0], 1.3)
    m.bone('torso', 'cuerpo', (0, 20.5, 0), (10, 0, 0)); flesh(-4, 20, -2.6, 8, 6, 5.4); flesh(-6.4, 25, -3.4, 12.8, 9, 7); flesh(-4.6, 32.4, -2.4, 9.2, 3, 5.6)
    for s in (-1, 1):
        flesh(s * 3.1 - 2.9, 28.4, -4.6, 5.8, 4.4, 2.2, rot=(0, 0, s * 4))
        for k in range(3): flesh(s * 1.8 - 1.6, 20.8 + k * 2.3, -3.3, 3.2, 2, 1.2)
        flesh(s * 6.8 - 2.3, 30.6, -2.8, 4.6, 4.6, 5.6, rot=(0, 0, -s * 12)); m.cube(s * 7.4 - 0.7, 34.4, -0.8, 1.4, 3, 1.4, 'horn', rot=(0, 0, -s * 22))
    for k in range(5): m.cube(-0.6, 23 + k * 2.6, 3.2, 1.2, 1.6, 1.8, 'horn', rot=(-24, 0, 0))
    for n, s in S: bat(m, s, n, 2.6, 31, 3.4, 1.25)
    m.bone('cabeza', 'torso', (0, 34.6, -1.4), (-8, 0, 0)); flesh(-2, 33.6, -3, 4, 3.4, 4); flesh(-3.4, 36, -5.4, 6.8, 6.4, 6.8); flesh(-2.5, 35.6, -8, 5, 3.4, 3.4); m.cube(-1.6, 37.8, -8.5, 3.2, 1.4, 1.2, 'hide_d')
    for s in (-1, 1): m.cube(s * 0.9 - 0.4, 38, -8.7, 0.8, 0.7, 0.4, 'black'); m.cube(s * 2.3 - 0.5, 36.2, -7.6, 1, 1.6, 2.6, 'hide_d', rot=(0, 0, s * 14)); m.cube(s * 3.3 - 0.4, 36.4, -4.4, 0.8, 4, 3.4, 'fur_rag', faces={'up': None, 'down': None})
    for s in (-1, 1):
        flesh(s * 1.9 - 1.8, 40.1, -6.3, 3.6, 1.5, 1.9, rot=(0, 0, -s * 20)); m.cube(s * 1.9 - 0.9, 39, -5.7, 1.8, 1, 0.6, 'ember', rot=(0, 0, -s * 16))
        bar(m, (s * 3.2, 39, -2), (s * 8, 40.6, -0.4), 0.8, 2.6, 'hide'); m.cube(s * 1.7 - 0.35, 34.2, -8.2, 0.7, 1.9, 0.7, 'bone')
    horned(m, 41.4, -3, 2.8, 9, 0.62)
    m.bone('mandibula', 'cabeza', (0, 36, -3)); m.cube(-2.2, 34, -7.4, 4.4, 1.5, 5, 'hide_d', faces={'up': 'maw'}); m.cube(-1.4, 30.6, -7, 2.8, 3.8, 1.2, 'horn')
    for s in (-1, 1): m.cube(s * 1.5 - 0.3, 35.2, -7.3, 0.6, 1.5, 0.6, 'bone')
    for n, s in S:
        x = s * 9
        m.bone('brazo_' + n, 'torso', (s * 7.4, 32.6, 0), (0, 0, s * -10)); flesh(x - 2.2, 23, -2.4, 4.4, 10, 4.8)
        m.bone('antebrazo_' + n, 'brazo_' + n, (x, 23.6, 0), (-26, 0, 0)); flesh(x - 1.9, 14, -2, 3.8, 10, 4); m.cube(x - 2.2, 15.4, -2.3, 4.4, 2.6, 4.6, 'iron'); flesh(x - 2, 11, -2.1, 4, 3.4, 4.2)
        for k in range(3): m.cube(x - 1.9 + k * 1.4, 8.4, -2 + k * 0.3, 0.9, 3, 0.9, 'horn', rot=(-10, 0, 0))
    m.bone('gancho', 'antebrazo_der', (-9, 12.6, 0), (64, 0, 0)); m.cube(-9.6, -12, -0.6, 1.2, 46, 1.2, 'horn')
    m.cube(-10, 33, -1, 2, 2.4, 2, 'iron'); m.cube(-12.6, 35, -0.6, 7.2, 1.2, 1.2, 'iron')
    for a, h in ((-12.6, 7), (-9.5, 9.4), (-6.4, 7)): m.cube(a, 36, -0.5, 1, h, 1, 'iron'); m.cube(a - 0.3, 35.6 + h - 1.6, -1.9, 1.6, 1, 1.6, 'iron')
    return m


def diablillo():
    m = Model(); m.bone('raiz')
    def flesh(*a, **k): k['faces'] = {'down': 'hide_d', **k.get('faces', {})}; m.cube(*a, 'hide', **k)
    m.bone('cuerpo', 'raiz', (0, 9, 0))
    for n, s in S:
        x = s * 1.5
        m.bone('pierna_' + n, 'cuerpo', (x, 8.4, 0), (-24, 0, 0)); flesh(x - 1, 4.4, -1, 2, 4.4, 2)
        m.bone('canilla_' + n, 'pierna_' + n, (x, 4.8, 0), (40, 0, 0)); m.cube(x - 0.7, 1, -0.7, 1.4, 4, 1.4, 'hide_d'); m.cube(x - 0.9, 0, -2, 1.8, 1.2, 2.8, 'black')
    P = curve([(0, 9, 1.6), (0, 7, 5), (1, 5, 9), (2, 8, 12)], 6)
    for i in range(6):
        if i % 2 == 0: m.bone(f'cola{i // 2 + 1}', f'cola{i // 2}' if i else 'cuerpo', P[i])
        bar(m, P[i], P[i + 1], 1.0, 1.0, 'hide_d', 0.4)
    spade(m, P[-1], aim(P[-2], P[-1])[0], 0.7)
    m.bone('torso', 'cuerpo', (0, 9, 0), (14, 0, 0)); flesh(-2.2, 8, -1.6, 4.4, 4, 3.4); flesh(-2.9, 11, -1.9, 5.8, 4, 3.8); flesh(-1.8, 8.6, -2.4, 3.6, 3, 1.2)
    for n, s in S: bat(m, s, n, 1.4, 13.6, 1.8, 0.72)
    m.bone('cabeza', 'torso', (0, 15, -0.6), (-10, 0, 0)); flesh(-3.4, 15, -4, 6.8, 6, 6.2); flesh(-1, 16.6, -5.8, 2, 1.7, 2.4)
    for s in (-1, 1):
        m.cube(s * 1.7 - 1, 18, -4.3, 2, 1.4, 0.6, 'ember', rot=(0, 0, -s * 18)); flesh(s * 1.8 - 1.5, 19.2, -4.7, 3, 1, 1.1, rot=(0, 0, -s * 24)); bar(m, (s * 3.2, 18, -1), (s * 8.6, 20.4, 0.4), 0.7, 2.6, 'hide', 0.4)
    m.cube(-2.6, 15.6, -4.25, 5.2, 1, 0.5, 'black')
    for k in range(5): m.cube(-2.3 + k, 15.5 + 0.5 * (k % 2), -4.45, 0.5, 0.7, 0.4, 'bone')
    horned(m, 20.4, -1.6, 2, 4.4, 0.5)
    for n, s in S:
        x = s * 3.8
        m.bone('brazo_' + n, 'torso', (s * 3, 14.2, 0), (0, 0, s * -14)); flesh(x - 0.8, 9.6, -0.8, 1.6, 5, 1.6)
        m.bone('antebrazo_' + n, 'brazo_' + n, (x, 10, 0), (-34, 0, 0)); flesh(x - 0.7, 5.6, -0.7, 1.4, 4.8, 1.4)
        for k in range(3): m.cube(x - 0.9 + k * 0.65, 3.8, -0.4, 0.4, 2, 0.4, 'horn')
    return m


def f(*frames): return {'rotation': keys((0, 0, 0, 0), *frames)}
def end(t): return (t, 0, 0, 0)
def hold(length, x, y=0, z=0, **k): return {'rotation': wave(length, x=k.get('sx', 1.5), y=k.get('sy', 0), z=k.get('sz', 0), phase=k.get('phase', 0), base=(x, y, z), cycles=k.get('cycles', 1))}


def soul_moves(m):
    def chain(L, k=1.0): return {f'cadena{i}': {'rotation': wave(L, y=7 * k, phase=-0.2 * i)} for i in (1, 2)}
    both = lambda name, make: {f'{name}_{n}': make(n, s) for n, s in S}
    A = {
        # encorvado, se hamaca con la mirada perdida
        'quieto': anim(4, True, cuerpo=hold(4, 8, sz=2), torso=hold(4, 16, sy=3, phase=.2), cabeza=hold(4, 16, sy=9, sx=4, phase=.35), mandibula=hold(4, 10, sx=6), pelo=hold(4, 0, sx=3),
                       **both('brazo', lambda n, s: hold(4, -14, 0, s * 4, sx=5, phase=.25 * (s > 0))), **both('antebrazo', lambda n, s: hold(4, -22, sx=5, phase=.1)), trapo=hold(4, 0, sx=4)),
        # de rodillas, con la cara en las manos
        'llorar': anim(3, True, cuerpo=hold(3, 6, sx=2), torso=hold(3, 32, sx=4, cycles=3), cabeza=hold(3, 30, sx=5, cycles=3, phase=.1), mandibula=hold(3, 12, sx=7, cycles=3), **both('pierna', lambda n, s: hold(3, -6, 0, s * 5, sx=0)),
                       **both('canilla', lambda n, s: hold(3, 98, sx=0)), **both('brazo', lambda n, s: hold(3, -92, s * 14, s * -16, sx=3, cycles=3)), **both('antebrazo', lambda n, s: hold(3, -104, 0, s * -12, sx=4, cycles=3, phase=.15)), pelo=hold(3, -12, sx=3, cycles=3), cadena1=hold(3, -96, 40, 0, sx=0)),
        # de rodillas, estira los brazos para arriba y no le contesta nadie
        'suplicar': anim(4, True, cuerpo=hold(4, -4, sz=3), torso=hold(4, -14, sx=6, sz=3, phase=.1), cabeza=hold(4, -34, sx=6, sy=8, phase=.2), mandibula=hold(4, 26, sx=8, cycles=2), **both('pierna', lambda n, s: hold(4, 4, 0, s * 6, sx=0)),
                         **both('canilla', lambda n, s: hold(4, 94, sx=0)), **both('brazo', lambda n, s: hold(4, -156, 0, s * -8, sx=16, sz=6, phase=.3 * (s > 0))), **both('antebrazo', lambda n, s: hold(4, -14, sx=14, phase=.2 + .3 * (s > 0))), pelo=hold(4, 14, sx=4), cadena1=hold(4, -94, 40, 0, sx=0)),
        # arrastra los pies y la cadena
        'caminar': anim(2, True, cuerpo=hold(2, 6, sx=0, sz=3), torso=hold(2, 24, sx=2, sy=5, cycles=1), cabeza=hold(2, 20, sx=3, sz=4, phase=.2), mandibula=hold(2, 10, sx=4), **both('pierna', lambda n, s: hold(2, -6, sx=20, phase=.5 * (s > 0))),
                        **both('canilla', lambda n, s: hold(2, 20, sx=16, phase=.5 * (s > 0) - .25)), **both('brazo', lambda n, s: hold(2, -22, 0, s * 3, sx=9, phase=.5 * (s < 0))), **both('antebrazo', lambda n, s: hold(2, -20, sx=6, phase=.2)), trapo=hold(2, 4, sx=7), pelo=hold(2, 0, sx=4), **chain(2)),
        # se arrastra boca abajo tirando con los brazos
        'arrastrarse': anim(2.4, True, cuerpo=hold(2.4, 78, sx=3, sz=5), torso=hold(2.4, 2, sx=4, sy=7), cabeza=hold(2.4, -58, sx=6, phase=.2), mandibula=hold(2.4, 18, sx=8), **both('pierna', lambda n, s: hold(2.4, 6, 0, s * 8, sx=11, phase=.5 * (s > 0))),
                            **both('canilla', lambda n, s: hold(2.4, 16, sx=12, phase=.5 * (s > 0) + .2)), **both('brazo', lambda n, s: hold(2.4, -138, 0, s * -10, sx=34, phase=.5 * (s > 0))), **both('antebrazo', lambda n, s: hold(2.4, -34, sx=26, phase=.5 * (s > 0) + .25)), pelo=hold(2.4, 16, sx=4), cadena1=hold(2.4, -100, sx=0, sy=6)),
        # en el piso, retorciendose
        'retorcerse': anim(3, True, cuerpo=hold(3, -84, sx=5, sy=0, sz=11, cycles=2), torso=hold(3, 10, sx=17, sy=9, cycles=2, phase=.2), cabeza=hold(3, -10, sx=16, sy=22, cycles=2, phase=.4), mandibula=hold(3, 28, sx=10, cycles=3),
                           **both('pierna', lambda n, s: hold(3, -46, 0, s * 6, sx=30, cycles=2, phase=.45 * (s > 0))), **both('canilla', lambda n, s: hold(3, 66, sx=34, cycles=2, phase=.45 * (s > 0) + .15)),
                           **both('brazo', lambda n, s: hold(3, -58, 0, s * -26, sx=34, sz=16, cycles=2, phase=.5 * (s > 0) + .1)), **both('antebrazo', lambda n, s: hold(3, -62, sx=34, cycles=2, phase=.3)), cadena1=hold(3, 64, sx=14, cycles=2)),
        # el latigazo: se arquea y grita
        'golpe': anim(0.9, False, torso=f((.12, -34, 8, 0), (.4, 20, -4, 0), end(.9)), cabeza=f((.12, -40, 0, 0), (.45, 12, 0, 0), end(.9)), mandibula=f((.12, 34, 0, 0), (.5, 26, 0, 0), end(.9)), **both('brazo', lambda n, s: f((.14, 26, 0, s * -40), (.5, -20, 0, 0), end(.9)))),
        # la sueltan: se endereza, abre los brazos y sube
        'muerte': anim(1.8, 'hold_on_last_frame', raiz={'position': keys((0, 0, 0, 0), (.5, 0, 2, 0), (1.8, 0, 16, 0))}, cuerpo=f((.6, -6, 0, 0), (1.8, -10, 0, 0)), torso=f((.6, -16, 0, 0), (1.8, -20, 0, 0)), cabeza=f((.6, -30, 0, 0), (1.8, -38, 0, 0)),
                       **both('brazo', lambda n, s: f((.7, -20, 0, s * -74), (1.8, -26, 0, s * -96))), **both('pierna', lambda n, s: f((1.8, 12, 0, 0))), **both('canilla', lambda n, s: f((1.8, 20, 0, 0)))),
    }
    A = {'animation.alma.' + k: v for k, v in A.items()}; A = {k: over(A['animation.alma.quieto'], a['animation_length'], False, **a['bones']) if a['loop'] is False else a for k, a in A.items()}
    return grounded(m, A, 'quieto', 'llorar', 'suplicar', 'caminar', 'arrastrarse', 'retorcerse')


def demon_moves(m, name, small):
    k = 1.5 if small else 1.0
    def wings(L, a, up=0.0, cycles=1): return {f'ala_{n}{j}': {'rotation': wave(L, y=s * a * .3, z=-s * a * (1 if j == 1 else .7), phase=-.12 * j, base=(0, s * (24 if up else -6), -s * up), cycles=cycles)} for n, s in S for j in (1, 2)}
    def tail(L, a=1.0, cycles=1): return {f'cola{i}': {'rotation': wave(L, x=4 * a, y=11 * a, phase=-.16 * i, cycles=cycles)} for i in (1, 2, 3)}
    both = lambda bone, make: {f'{bone}_{n}': make(n, s) for n, s in S}
    A = {
        'quieto': anim(3, True, cuerpo=hold(3, 0, sz=1.5), torso=hold(3, 3, sx=3, phase=.1), cabeza=hold(3, 0, sx=4, sy=9, phase=.3), mandibula=hold(3, 6, sx=5), **both('brazo', lambda n, s: hold(3, -4, sx=5, phase=.3 * (s > 0))), trapo=hold(3, 0, sx=5), **wings(3, 7), **tail(3)),
        'caminar': anim(1.2, True, cuerpo=hold(1.2, 6, sx=0, sz=3), torso=hold(1.2, 6, sx=3, sy=7), cabeza=hold(1.2, -8, sx=3, phase=.2), mandibula=hold(1.2, 8, sx=4), **both('pierna', lambda n, s: hold(1.2, 0, sx=30, phase=.5 * (s > 0))),
                        **both('canilla', lambda n, s: hold(1.2, 6, sx=20, phase=.5 * (s > 0) - .25)), **({} if small else both('pata', lambda n, s: hold(1.2, -2, sx=14, phase=.5 * (s > 0) + .3))),
                        brazo_der=hold(1.2, -8, sx=7), brazo_izq=hold(1.2, 0, sx=22), trapo=hold(1.2, 4, sx=12), **wings(1.2, 6), **tail(1.2)),
        'volar': anim(0.8, True, raiz={'position': wave(.8, y=1.6, phase=.3)}, cuerpo=hold(.8, 18, sx=3), torso=hold(.8, 4, sx=3), cabeza=hold(.8, -16, sx=3), **both('pierna', lambda n, s: hold(.8, 14, sx=6, phase=.2 * (s > 0))), **both('canilla', lambda n, s: hold(.8, 26, sx=6)),
                      **both('brazo', lambda n, s: hold(.8, -20, 0, 0, sx=6, phase=.3 * (s > 0))), **wings(.8, 34, 14), **tail(.8, .8)),
        # levanta el gancho y lo baja como un latigo
        'azotar': anim(1.1, False, cuerpo=f((.35, -8, -14, 0), (.55, 12, 12, 0), end(1.1)), torso=f((.35, -20, -26, 0), (.55, 34, 24, 0), (.75, 34, 26, 0), end(1.1)), cabeza=f((.35, 10, 14, 0), (.55, -20, -14, 0), end(1.1)), mandibula=f((.45, 30, 0, 0), (.8, 24, 0, 0), end(1.1)),
                       brazo_der=f((.35, -168, 0, -14), (.55, -56, 0, 16), (.75, -40, 0, 18), end(1.1)), antebrazo_der=f((.35, -40, 0, 0), (.55, 14, 0, 0), end(1.1)), brazo_izq=f((.35, -50, 0, -20), (.55, 34, 0, -30), end(1.1)), **{f'ala_{n}1': f((.35, 0, s * 20, -s * 20), (.55, 0, -s * 26, s * 16), end(1.1)) for n, s in S}),
        # estocada con los tres dientes
        'pinchar': anim(0.9, False, cuerpo=f((.3, -4, 24, 0), (.45, 10, -16, 0), end(.9)), torso=f((.3, -6, 34, 0), (.45, 22, -26, 0), (.6, 22, -26, 0), end(.9)), cabeza=f((.3, 6, -34, 0), (.45, -14, 24, 0), end(.9)), mandibula=f((.4, 26, 0, 0), end(.9)),
                        brazo_der=f((.3, 40, 0, -10), (.45, -86, 0, 10), (.6, -84, 0, 10), end(.9)), antebrazo_der=f((.3, -70, 0, 0), (.45, 20, 0, 0), (.6, 20, 0, 0), end(.9)), brazo_izq=f((.3, -60, 0, 0), (.45, 30, 0, -20), end(.9))),
        # se rie mirando para arriba
        'reir': anim(1.8, False, torso=f((.3, -20, 0, 0), (.5, -12, 0, 0), (.7, -22, 0, 0), (.9, -12, 0, 0), (1.1, -22, 0, 0), (1.3, -12, 0, 0), end(1.8)), cabeza=f((.3, -30, 0, 0), (1.3, -26, 0, 0), end(1.8)), mandibula=f((.3, 34, 0, 0), (.5, 12, 0, 0), (.7, 34, 0, 0), (.9, 12, 0, 0), (1.1, 34, 0, 0), (1.3, 12, 0, 0), end(1.8)),
                     brazo_izq=f((.4, -30, 0, -50), (1.3, -30, 0, -50), end(1.8))),
        'muerte': anim(1.4, 'hold_on_last_frame', cuerpo=f((.4, -30, 0, 0), (1, -84, 10, 0), (1.4, -84, 10, 0)), torso=f((.3, -20, 0, 0), (1, 8, 0, 0), (1.4, 8, 0, 0)), cabeza=f((.4, -30, 0, 0), (1.4, 10, 30, 0)), mandibula=f((.3, 36, 0, 0), (1.4, 24, 0, 0)),
                       **both('brazo', lambda n, s: f((.4, -60, 0, s * -30), (1.4, -20, 0, s * -78))), **both('pierna', lambda n, s: f((.4, -30, 0, 0), (1.4, -10 - 20 * (s > 0), 0, 0))), **{f'ala_{n}1': f((.4, 0, 0, -s * 40), (1.4, 0, s * 26, s * 18)) for n, s in S}),
    }
    A = {f'animation.{name}.' + a: v for a, v in A.items()}; A = {a: over(A[f'animation.{name}.' + ('volar' if small else 'quieto')], v['animation_length'], False, **v['bones']) if v['loop'] is False else v for a, v in A.items()}
    if small: A[f'animation.{name}.azotar']['bones'].pop('gancho', None)
    return grounded(m, A, 'quieto', 'caminar', 'azotar', 'pinchar', 'reir', 'muerte', skip=('cadena', 'cola', 'gancho', 'ala', 'trapo')) if not small else grounded(m, A, 'muerte', skip=('cola', 'ala'))


MODELS = {'alma': (soul, SOUL, soul_moves), 'malebranche': (malebranche, DEMON, lambda m: demon_moves(m, 'malebranche', False)), 'diablillo': (diablillo, DEMON, lambda m: demon_moves(m, 'diablillo', True))}


if __name__ == '__main__':
    for name, (make, materials, moves) in MODELS.items():
        tex = use(*materials); model = make(); save(name, model, tex, moves(model), 5, 4)
