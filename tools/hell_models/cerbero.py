# Arma el modelo de Cerbero: el cuerpo flaco y las tres cabezas distintas de Blake, las viboras en el lomo y los cuellos de los vasos griegos,
# las garras de leon y la cola de serpiente de Apolodoro, y los collares rotos con los que se lo llevo Heracles.
# Uso: python tools/hell_models/cerbero.py
import math
import os
from PIL import Image, ImageDraw
from taller import *

MATERIALS = ('fur', 'fur_d', 'fur_l', 'fur_rag', 'bone', 'iron', 'gold', 'black', 'ember', 'maw', 'flesh', 'wound', 'eye', 'scale_g', 'scale_r')


def boss():
    m = Model(); m.bone('raiz')
    m.bone('cuerpo', 'raiz', (0, 38, 10))
    m.cube(-14, 27, -24, 28, 25, 27, 'fur', faces={'down': 'fur_l'}); m.cube(-11, 22, -22, 22, 7, 24, 'fur_l'); m.cube(-12, 49, -22, 24, 7, 24, 'fur', rot=(-6, 0, 0));
    m.cube(-10, 24, -27.4, 20, 21, 5, 'fur_l', rot=(-7, 0, 0)); m.cube(-8.4, 26, -29.2, 16.8, 16.8, 4, 'wound', faces={'north': 'eye'}, rot=(-7, 0, 0))  # el ojo de Deiros en el pecho abierto
    lid = dict(rot=(-7, 0, 0), pivot=(0, 34.4, -27.2))                                  # y sus parpados: cerrados hasta la mitad de la pelea, con pestañas de hueso
    m.bone('parpado_sup', 'cuerpo', (0, 43.6, -29)); m.cube(-9.4, 33.6, -31, 18.8, 10, 2.6, 'fur_d', faces={'down': 'flesh'}, **lid); m.cube(-8.8, 33.2, -31.7, 17.6, 1.5, 2, 'flesh', **lid)
    for t in range(6): m.cube(-7.9 + t * 2.9, 30.4 + abs(t - 2.5) * 0.5, -31.9, 1.1, 3.6, 1.1, 'bone', **lid)
    m.bone('parpado_inf', 'cuerpo', (0, 25.2, -29)); m.cube(-9.4, 25.2, -30.6, 18.8, 8.6, 2.4, 'fur_d', faces={'up': 'flesh'}, **lid); m.cube(-8.8, 32.4, -31.2, 17.6, 1.4, 2, 'wound', **lid)
    m.to('cuerpo')
    for s in (-1, 1):
        for k in range(4): m.cube(s * 9.4 - 2.6, 26.4 + k * 4.6, -31.4 + k * 0.3, 5.2, 1.7, 5, 'bone', rot=(-7, s * 30, s * (12 - k * 9)))
    m.cube(-9, 33, 1, 18, 18, 24, 'fur_d', faces={'down': 'fur_l'}, rot=(5, 0, 0)); m.cube(-7, 30, 2, 14, 5, 21, 'fur_l', rot=(9, 0, 0))
    m.cube(-12, 28, 22, 24, 22, 18, 'fur'); m.cube(-9, 46, 20, 18, 6, 18, 'fur', rot=(8, 0, 0))
    for s in (-1, 1):
        m.cube(s * 13.5 - 5, 30, -21, 10, 26, 17, 'fur', rot=(10, 0, -s * 8)); m.cube(s * 12 - 4, 29, 21, 8, 20, 16, 'fur', rot=(-14, 0, -s * 6))
        for k in range(6):                                                              # costillas marcadas
            z = -4 + k * 4.1; w = 14 - k * 1.1
            m.cube(s * w * 0.72 - 1, 31 + k * 0.8, z, 2, 18 - k, 1.9, 'bone' if k in (1, 2, 4) else 'fur_l', rot=(14, 0, s * 9))
        m.cube(s * 13.2 - 0.6, 26, -20, 1.2, 14, 20, 'fur_rag', faces={'up': None, 'down': None, 'north': None, 'south': None}, rot=(0, 0, s * 7))
    for k in range(11):                                                                 # espinazo a la vista
        z = -20 + k * 5.6; y = 55 - 0.35 * abs(k - 2) - (3 if 4 < k < 8 else 0); h = 7 - 0.35 * k
        m.cube(-1.4, y - 2, z, 2.8, h, 3, 'bone', rot=(-34, 0, 0)); m.cube(-3, y - 3, z - 0.4, 6, 3, 3.6, 'bone')
    for k, z in enumerate((-17, -6, 5, 16, 27)): m.cube(-10 + k * 0.6, 52 - k * 0.8, z, 20 - k * 1.2, 11, 0.6, 'fur_rag', faces=THIN, rot=(68, 0, 0), pivot=(0, 55, z))
    # ---- patas de leon: dedos separados y garras largas
    def paw(x, z, s):
        m.cube(x - 6, 0, z - 9, 12, 5.4, 13, 'fur_d', faces={'down': 'fur_l'})
        for t in range(4):
            a = (t - 1.5) * 9; tx = x + (t - 1.5) * 3.4
            m.cube(tx - 1.8, 0, z - 13.5, 3.6, 4.4, 6.5, 'fur', rot=(0, a, 0)); m.cube(tx - 0.8, 1.6, z - 17.4, 1.6, 2.2, 5.4, 'bone', rot=(20, a, 0), pivot=(tx, 3, z - 12))
        m.cube(x - s * 5.6 - 1, 5, z + 1, 2, 5, 2, 'bone', rot=(-24, 0, 0))
    for s, side in ((-1, 'der'), (1, 'izq')):
        x = s * 14.5; z = -14 - 5 * s                                                   # una adelante y otra atras: plantado para saltar
        m.bone('del_' + side, 'cuerpo', (x, 37, -13)); m.cube(x - 5.5, 17, -20, 11, 23, 13, 'fur', rot=(-6 * s, 0, 0), pivot=(x, 38, -13)); m.cube(x - 3, 20, -8.5, 6, 14, 1, 'fur_rag', faces=THIN)
        m.bone('del_' + side + '_b', 'del_' + side, (x, 19, z)); bar(m, (x, 21, z + 1), (x, 4, z - 1), 7.6, 8.4, 'fur'); m.cube(x - 3.2, 15, z - 5, 6.4, 6, 3, 'fur_l'); m.cube(x - 4.6, 8, z - 5.6, 9.2, 3, 9.8, 'iron')
        m.bone('del_' + side + '_pie', 'del_' + side + '_b', (x, 4, z)); paw(x, z, s)
        x = s * 11.5; z = 34 + 3 * s
        m.bone('tra_' + side, 'cuerpo', (x, 40, 30)); m.cube(x - 5.5, 20, 21, 11, 24, 17, 'fur', rot=(16, 0, 0)); m.cube(x - 4, 21, 37, 8, 16, 1, 'fur_rag', faces=THIN, rot=(16, 0, 0))
        m.bone('tra_' + side + '_b', 'tra_' + side, (x, 22, 26)); bar(m, (x, 24, 25), (x, 13, z + 6), 7, 8, 'fur_d')
        m.bone('tra_' + side + '_pie', 'tra_' + side + '_b', (x, 14, z + 5)); bar(m, (x, 16, z + 6), (x, 3, z + 1), 6, 6.4, 'fur'); m.cube(x - 1, 12, z + 7, 2, 6, 3, 'bone', rot=(-20, 0, 0)); paw(x, z, s)
    # ---- cola: una serpiente entera
    snake(m, [(0, 46, 37), (0, 50, 50), (-6, 40, 62), (-10, 40, 76), (0, 56, 84), (10, 74, 78), (6, 84, 66), (0, 84, 54)], 22, 4.2, 'scale_g', ('cola', 'cuerpo', 3), 34)
    # ---- viboras del lomo
    for i, (x, z, lean) in enumerate(((-7, -12, -1), (7, -8, 1), (-6, 2, -1), (6, 8, 1), (-7, 20, -1), (7, 27, 1))):
        snake(m, [(x, 50, z), (x + lean * 5, 58, z + 1), (x + lean * 3, 65, z - 3), (x + lean * 7, 70, z - 9)], 6, 1.7, 'scale_r', (f'lomo{i + 1}_', 'cuerpo', 3))
    neck(m, 'c', [(0, 45, -18), (0, 53, -29), (0, 62, -36)], 12.5, (-15, 0, 0), 42)
    neck(m, 'd', [(-9, 42, -17), (-19, 45, -28), (-27, 46, -37)], 10.5, (7, -26, 6), 20)
    neck(m, 'i', [(9, 42, -17), (19, 47, -28), (28, 51, -36)], 10.5, (4, 30, -8), 30)
    return m


def neck(m, id, path, r, turn, gape):
    """Cuello con su collar roto, su melena de viboras y su cabeza. c: ruge al cielo; d: media cara quemada hasta el hueso; i: babea fuego."""
    P = tube(m, path, 4, r * 0.62, r * 0.5, 'fur', 1.05, ('cuello_' + id, 'cuerpo', 2)); a, b, c = P[1], P[2], P[4]
    m.to('cuello_' + id + '1'); rot, _ = aim(a, b); mid = [(p + q) / 2 for p, q in zip(a, b)]; w = r * 1.4                          # collar de Heracles
    m.cube(mid[0] - w / 2, mid[1] - w / 2, mid[2] - 1.6, w, w, 3.2, 'gold' if id == 'c' else 'iron', rot=rot)
    for t in range(4):
        u, v = ((-1, .5), (1, .5), (-.5, 1), (.5, 1))[t]; m.cube(mid[0] + u * w * 0.5 - 0.9, mid[1] + v * w * 0.42 - 0.9, mid[2] - 0.9, 1.8, 3.6, 1.8, 'bone', rot=(rot[0], rot[1], -u * 50 * (v < 1)))
    m.bone('cadena_' + id, 'cuello_' + id + '1', (mid[0], mid[1] - w * 0.55, mid[2]))
    for k in range(3 if id == 'c' else 5): m.cube(mid[0] - (1.7 if k % 2 else 0.6), mid[1] - w * 0.55 - 3.4 - k * 3, mid[2] - (0.6 if k % 2 else 1.7), 3.4 if k % 2 else 1.2, 3.9, 1.2 if k % 2 else 3.4, 'iron')
    last = 'cuello_' + id + '2'; x, y, z = c
    m.bone('melena_' + id, last, b)
    for k, (dx, up, tz) in enumerate(((-1, .55, 6), (1, .55, 6), (-.62, 1, 9), (.62, 1, 9), (0, 1.15, 12))):                # la melena de viboras
        q = (x + dx * r * 0.5, y + up * r * 0.42, z + 5); snake(m, [q, (q[0] + dx * 4, q[1] + 4 * up, q[2] + tz * 0.5), (q[0] + dx * 8, q[1] + 7 * up + 1, q[2] + tz * 0.4 - 3), (q[0] + dx * 10, q[1] + 9 * up + 2, q[2] - 6)], 5, 1.35, 'scale_g' if k % 2 else 'scale_r', (f'vib_{id}{k + 1}_', 'melena_' + id, 3))
    m.to(last)
    for s in (-1, 1): m.cube(x + s * r * 0.52 - 0.3, y - 10, z + 0.5, 0.6, 15, 10, 'fur_rag', faces={'up': None, 'down': None, 'north': None, 'south': None}, rot=(0, 0, s * 16))
    # ---- la cabeza: craneo ancho, hocico corto de mastin y colmillos que no entran en la boca
    m.bone('cabeza_' + id, last, c, turn); burnt = id == 'd'
    m.cube(x - 7.5, y - 5, z - 10, 15, 11, 14, 'fur', faces={'south': 'fur_d', **({'west': 'bone'} if burnt else {})}); m.cube(x - 6, y + 5, z - 8, 12, 2.4, 11, 'fur')
    m.cube(x - 4.8, y - 3.4, z - 21, 9.6, 6.2, 12, 'fur', faces={'down': 'maw'}); m.cube(x - 3.4, y + 2.2, z - 20, 6.8, 1.8, 11, 'fur_d', rot=(6, 0, 0)); m.cube(x - 3, y + 0.4, z - 22.6, 6, 3.6, 2.6, 'black')
    for s in (-1, 1):
        bone = burnt and s < 0
        m.cube(x + s * 4 - 2, y - 5.4, z - 20.6, 4, 4, 11, 'bone' if bone else 'fur_l', rot=(0, 0, s * 8)); m.cube(x + s * 5.4 - 2.6, y - 5.4, z - 11, 5.2, 7, 7, 'bone' if bone else 'fur')
        m.cube(x + s * 4.6 - 2.4, y + 0.4, z - 10.7, 4.8, 3.4, 1.2, 'black'); m.cube(x + s * 4.6 - 1.5, y + 0.8, z - 11.2, 3, 2.2, 1.2, 'ember')
        m.cube(x + s * 4.4 - 3.6, y + 3, z - 12, 7.2, 2.4, 4.6, 'bone' if bone else 'fur_d', rot=(6, 0, -s * 20))                        # ceño
        m.cube(x + s * 6.4 - 2.2, y + 5, z - 3, 4.4, 9, 1.8, 'fur_d', faces={'north': 'maw'}, rot=(-34, s * 18, -s * 26), pivot=(x + s * 6.4, y + 5, z - 2))  # orejas rotas
        m.cube(x + s * 7.4 - 2.6, y - 6, z - 4, 5.2, 9, 0.6, 'fur_rag', faces=THIN, rot=(24, s * 34, s * 22))
        m.cube(x + s * 3.9 - 0.8, y - 9.4, z - 20.4, 1.6, 6.2, 1.8, 'bone', rot=(-8, 0, -s * 5))                                         # colmillos de arriba
        for t in range(4): m.cube(x + s * 4.2 - 0.55, y - 6.6, z - 17.6 + t * 2.4, 1.1, 2.8, 1.4, 'bone')
        for t in range(3): m.cube(x + s * (2.2 + t * 1.2) - 0.5, y + 2.4, z - 19.6 + t * 3, 1, 0.8, 2, 'maw', rot=(0, -s * 24, 0))         # hocico fruncido
    for t in range(4): m.cube(x - 2.6 + t * 1.45, y - 5, z - 21, 0.95, 2.2, 1, 'bone')
    m.bone('quijada_' + id, 'cabeza_' + id, (x, y - 4.4, z - 7), (gape, 0, 0))
    m.cube(x - 4.2, y - 8, z - 19.4, 8.4, 3.2, 14, 'fur_d', faces={'up': 'maw'}); m.cube(x - 5.8, y - 8.6, z - 9, 11.6, 5, 6, 'fur'); m.cube(x - 3, y - 5.6, z - 18.4 + (-3 if id == 'c' else 0), 6, 1.4, 13, 'ember' if id == 'i' else 'flesh', rot=(-7, 0, 0))
    m.cube(x - 3.6, y - 14, z - 14, 7.2, 7, 0.6, 'fur_rag', faces=THIN)
    for s in (-1, 1):
        m.cube(x + s * 3.5 - 0.75, y - 5.6, z - 19.2, 1.5, 5, 1.6, 'bone', rot=(8, 0, -s * 7))
        for t in range(4): m.cube(x + s * 3.7 - 0.5, y - 5.4, z - 16.6 + t * 2.4, 1, 2.2, 1.3, 'bone')
    if id == 'i':
        for t, (dx, h) in enumerate(((-2.6, 7), (0.4, 11), (2.8, 5))): m.cube(x + dx - 0.6, y - 7 - h, z - 18 + t, 1.2, h, 1.2, 'ember')


def front_step(R, t, side='der'):
    """La mano que se adelanta con la mordida."""
    return {'del_' + side: R((t - .2, -30, 0, 0), (t, -12, 0, 0), (t + .3, 0, 0, 0)), 'del_' + side + '_b': R((t - .2, 26, 0, 0), (t, 0, 0, 0))}


def animations():
    zero = (0, 0, 0)
    def sway(L, k=1.0):            # todo lo que cuelga: cola, viboras, cadenas y quijadas
        out = {f'cola{i + 1}': {'rotation': wave(L, x=2.2 * k, y=(3 + i * 0.9) * k, phase=-i * 0.11)} for i in range(8)}
        out.update({f'lomo{i + 1}_{j}': {'rotation': wave(L, x=7 * k, z=9 * k, phase=i * 0.27 - j * 0.15)} for i in range(6) for j in (1, 2)})
        for h, id in enumerate('cdi'):
            out.update({f'vib_{id}{i + 1}_{j}': {'rotation': wave(L, x=8 * k, y=9 * k, phase=i * 0.23 + h * 0.3 - j * 0.18)} for i in range(5) for j in (1, 2)})
            out['cadena_' + id] = {'rotation': wave(L, x=7 * k, z=9 * k, phase=h * 0.2)}
            out['cuello_' + id + '1'] = {'rotation': wave(L, x=3 * k, y=4 * k, phase=h * 0.31)}; out['cabeza_' + id] = {'rotation': wave(L, x=3 * k, y=5 * k, z=2 * k, phase=h * 0.31 + 0.15)}
            out['quijada_' + id] = {'rotation': wave(L, x=4, phase=h * 0.4, base=(-4, 0, 0))}
        return out
    def mix(base, **over): return {**base, **over}
    def gait(L, k):                # diagonales cruzadas
        out = {}
        for name, ph in (('del_der', 0), ('tra_izq', 0.08), ('del_izq', 0.5), ('tra_der', 0.58)):
            out[name] = {'rotation': wave(L, x=26 * k, phase=ph)}; out[name + '_b'] = {'rotation': wave(L, x=18 * k, phase=ph + 0.25, base=(10 * k, 0, 0))}; out[name + '_pie'] = {'rotation': wave(L, x=-16 * k, phase=ph + 0.2)}
        return out
    hold = lambda L, *r: {'rotation': keys((0, *r), (L, *r))}
    f = lambda *frames: {'rotation': keys((0, *zero), *frames)}
    p = lambda *frames: {'position': keys((0, *zero), *frames)}
    end = lambda t: (t, *zero)
    bite = {'c': (-20, 0, 0), 'd': (-8, 20, 0), 'i': (-8, -20, 0)}
    def bites(which, at):          # la cabeza se echa atras, se estira y cierra
        out = {}
        for id in which:
            bx, by, _ = bite[id]
            out['cuello_' + id + '1'] = f((at * .6, bx, by * .4, 0), (at, 34, -by, 0), (at + .2, 30, -by, 0), end(at + .7)); out['cabeza_' + id] = f((at * .6, -16, 0, 0), (at, -22, 0, 0), (at + .2, 6, 0, 14), end(at + .7))
            out['quijada_' + id] = f((at * .6, 28, 0, 0), (at - .05, 34, 0, 0), (at + .1, -18, 0, 0), end(at + .7))
        return out
    def merge(length, *parts):     # varias pistas del mismo golpe en una sola: empiezan y terminan en la pose base
        out = {}
        for part in parts:
            for bone, kinds in part.items():
                for kind, frames in kinds.items(): out.setdefault(bone, {}).setdefault(kind, []).extend(frames)
        def clean(frames):
            frames = sorted(q for q in frames if 0 < q[0] < length); keep = [(0, *zero)]
            for q in frames:
                if q[0] - keep[-1][0] < .035: keep[-1] = q if any(q[1:]) else keep[-1]
                else: keep.append(q)
            return keys(*keep, end(length))
        return {bone: {kind: clean(frames) for kind, frames in kinds.items()} for bone, kinds in out.items()}
    R = lambda *frames: {'rotation': list(frames)}
    P = lambda *frames: {'position': list(frames)}
    def snap(id, t, deep=1.0, back=.26, out=.34):     # la cabeza se echa atras con la boca abierta, latiguea hacia adelante, cierra y tironea
        bx, by, _ = bite[id]
        return {'cuello_' + id + '1': R((t - back, bx * 1.5, by * .6, 0), (t - .07, 4, -by * .3, 0), (t, 42 * deep, -by * 1.1, 0), (t + .1, 36 * deep, -by, 0), (t + out, 0, 0, 0)),
                'cuello_' + id + '2': R((t - back, bx * .6, 0, 0), (t, 14 * deep, -by * .4, 0), (t + out, 0, 0, 0)),
                'cabeza_' + id: R((t - back, -14, 0, 0), (t - .05, -34, 0, 0), (t + .07, 12, 0, 10), (t + .17, 6, 0, -14), (t + out, 0, 0, 0)),
                'quijada_' + id: R((t - back, 26, 0, 0), (t - .05, 38, 0, 0), (t + .06, -20, 0, 0), (t + out, 0, 0, 0)), 'melena_' + id: R((t - back, 14, 0, 0), (t + .05, -22, 0, 0), (t + out, 0, 0, 0))}
    def claw(side, t, back=.3, out=.34):              # el zarpazo sale del hombro y todo el cuerpo gira con el
        k = 1 if side == 'der' else -1
        return {'del_' + side: R((t - back, -108, 0, 36 * k), (t - back * .35, -92, 0, 30 * k), (t, -24, 0, -24 * k), (t + .1, -10, 0, -30 * k), (t + out, 0, 0, 0)),
                'del_' + side + '_b': R((t - back, 62, 0, 0), (t, -18, 0, 0), (t + out, 0, 0, 0)), 'del_' + side + '_pie': R((t - back, 34, 0, 0), (t, -30, 0, 0), (t + out, 0, 0, 0)),
                'cuerpo': R((t - back, -15, 16 * k, 7 * k), (t, 9, -16 * k, -8 * k), (t + out, 0, 0, 0)), 'cola1': R((t - back, 0, -26 * k, 0), (t + .05, 0, 34 * k, 0), (t + out, 0, 0, 0))}
    def step(t, far=9, low=3):                        # el cuerpo carga atras y se tira adelante
        return {'cuerpo': P((t - .28, 0, 2, 6), (t, 0, -low, -far), (t + .34, 0, 0, 0))}
    def gallop(t0, t1, cycle, k=1.0):
        out = {}; n = round((t1 - t0) / (cycle / 6))
        for name, ph in (('del_der', 0), ('del_izq', .12), ('tra_der', .5), ('tra_izq', .62)):
            T = [(t0 + (t1 - t0) * q / n, math.tau * (((t1 - t0) * q / n) / cycle + ph)) for q in range(n + 1)]
            out[name] = R(*[(t, 54 * k * math.sin(a), 0, 0) for t, a in T]); out[name + '_b'] = R(*[(t, 22 * k + 30 * k * math.sin(a + 1.6), 0, 0) for t, a in T])
        T = [t0 + (t1 - t0) * q / n for q in range(n + 1)]
        out['cuerpo'] = {**R(*[(t, 4 + 9 * k * math.sin(math.tau * (t - t0) / cycle), 0, 0) for t in T]), **P(*[(t, 0, 5 * k * abs(math.sin(math.pi * (t - t0) / cycle)), 0) for t in T])}
        return out
    def shiver(bones, t0, t1, much, gap=.07):         # tiembla entero
        n = round((t1 - t0) / gap); return {b: R(*[(t0 + gap * q, x + much * (1 if (q + h) % 2 else -1) * .5, y, z + much * (1 if (q + h * 2) % 3 else -1)) for q in range(n + 1)]) for h, (b, (x, y, z)) in enumerate(bones.items())}
    roar = {}
    for id in 'cdi':
        side = {'c': 0, 'd': 18, 'i': -18}[id]
        roar.update({'cuello_' + id + '1': f((.42, 24, -side * .5, 0), (.7, -30, side, 0), (1.1, -24, side * 1.3, 0), (1.7, -30, side, 0), end(2.3)), 'cabeza_' + id: f((.42, 18, 0, 0), (.7, -28, 0, 0), (1.0, -22, 12, 6), (1.3, -26, -12, -6), (1.6, -22, 10, 5), end(2.3)),
                     'quijada_' + id: f((.42, -20, 0, 0), (.7, 36, 0, 0), (1.1, 30, 0, 0), (1.7, 36, 0, 0), end(2.3))})
    front = lambda *frames: {k: f(*frames) for k in ('del_der', 'del_izq')}
    back = lambda *frames: {k: f(*frames) for k in ('tra_der', 'tra_izq')}
    legs = (('del_der', 0), ('del_izq', .1), ('tra_der', .5), ('tra_izq', .6))
    tail = lambda *frames: {f'cola{q + 1}': R(*[(t + q * .025, x * .4, y * .5, 0) for t, x, y in frames]) for q in range(5)}   # se suma en cada tramo
    def lids(open_):                                  # escala de los parpados: se recogen contra su borde
        return {str(t): [1, y, 1] for t, y in open_}
    return {
        # dormido sobre las patas, como la esfinge de Blake; se levanta al empezar la pelea
        'animation.cerbero.dormir': anim(5, True, **mix(sway(5, 0.35), cuerpo={'position': wave(5, y=0.5)}, **{b: hold(5, *r) for b, r in {
            'del_der': (-80, 0, 8), 'del_izq': (-84, 0, -8), 'del_der_b': (-4, 0, 0), 'tra_der': (-78, 0, 10), 'tra_izq': (-78, 0, -10), 'tra_der_b': (96, 0, 0), 'tra_izq_b': (96, 0, 0), 'tra_der_pie': (-18, 0, 0), 'tra_izq_pie': (-18, 0, 0),
            'cuello_c1': (30, 0, 0), 'cabeza_c': (14, 0, 0), 'quijada_c': (-40, 0, 0), 'cuello_d1': (14, 0, 0), 'cuello_i1': (18, 0, 0), 'quijada_d': (-18, 0, 0), 'quijada_i': (-28, 0, 0)}.items()})),
        # el ojo va aparte, con su propio controlador: cerrado se mueve abajo del parpado; abierto pestañea cada tanto
        'animation.cerbero.ojo_cerrado': anim(3, True, parpado_sup={'rotation': wave(3, x=1.6, cycles=2), 'scale': lids(((0, 1), (3, 1)))}, parpado_inf={'rotation': wave(3, x=1.2, phase=.3, cycles=2), 'scale': lids(((0, 1), (3, 1)))}),
        'animation.cerbero.ojo_abierto': anim(6, True, parpado_sup={'rotation': wave(6, x=2, cycles=5), 'scale': lids(((0, .16), (4.6, .16), (4.7, 1), (4.78, 1), (4.92, .10), (5.2, .16), (6, .16)))},
                                              parpado_inf={'rotation': wave(6, x=2, phase=.5, cycles=5), 'scale': lids(((0, .20), (4.6, .20), (4.7, 1), (4.78, 1), (4.92, .14), (5.2, .20), (6, .20)))}),
        'animation.cerbero.quieto': anim(2.6, True, cuerpo={'rotation': wave(2.6, x=1.2, y=1.4), 'position': wave(2.6, y=0.9)}, **sway(2.6, 1.15)),
        'animation.cerbero.quieto_loco': anim(1.2, True, cuerpo={'rotation': wave(1.2, x=2.4, z=1.4), 'position': wave(1.2, y=1.6, base=(0, -1.5, 0))}, **mix(sway(1.2, 1.7), **{'quijada_' + q: {'rotation': wave(1.2, x=9, phase=h * .3, base=(12, 0, 0), cycles=2)} for h, q in enumerate('cdi')},
                                                                                         **{'cabeza_' + q: {'rotation': wave(1.2, x=5, y=9, z=6, phase=h * .37, snap=.8)} for h, q in enumerate('cdi')})),
        'animation.cerbero.jadear': anim(0.9, True, cuerpo={'rotation': wave(0.9, x=1.6, base=(5, 0, 0)), 'position': wave(0.9, y=1.4, base=(0, -3.5, 0))}, **mix(sway(0.9, 0.6), **{'cuello_' + q + '1': {'rotation': wave(0.9, x=3, phase=h * .2, base=(24, 0, 0))} for h, q in enumerate('cdi')},
                                                                                    **{'quijada_' + q: {'rotation': wave(0.9, x=7, phase=h * .25, base=(16, 0, 0))} for h, q in enumerate('cdi')})),
        'animation.cerbero.caminar': anim(1.1, True, cuerpo={'rotation': wave(1.1, x=2, y=3, z=3), 'position': wave(1.1, y=1.2, phase=.1, cycles=2)}, **gait(1.1, 1.0), **sway(1.1, 1.1)),
        'animation.cerbero.correr': anim(0.6, True, cuerpo={'rotation': wave(0.6, x=11), 'position': wave(0.6, y=5, phase=.2)}, **{n: {'rotation': wave(0.6, x=52, phase=ph)} for n, ph in legs}, **{n + '_b': {'rotation': wave(0.6, x=30, phase=ph + .25, base=(18, 0, 0))} for n, ph in legs},
                                         **mix(sway(0.6, 1.5), **{'cuello_' + q + '1': {'rotation': wave(0.6, x=8, phase=.5 + h * .06, base=(8, 0, 0))} for h, q in enumerate('cdi')})),
        # la segunda fase corre estirado, como un galgo, con las bocas abiertas
        'animation.cerbero.correr_loco': anim(0.44, True, cuerpo={'rotation': wave(0.44, x=16, z=2), 'position': wave(0.44, y=8, phase=.2)}, **{n: {'rotation': wave(0.44, x=68, phase=ph)} for n, ph in legs}, **{n + '_b': {'rotation': wave(0.44, x=40, phase=ph + .25, base=(22, 0, 0))} for n, ph in legs},
                                              **mix(sway(0.44, 2.0), **{'cuello_' + q + '1': {'rotation': wave(0.44, x=13, phase=.5 + h * .08, base=(16, 0, 0))} for h, q in enumerate('cdi')}, **{'quijada_' + q: {'rotation': wave(0.44, x=8, phase=h * .3, base=(22, 0, 0))} for h, q in enumerate('cdi')})),
        'animation.cerbero.mordida': anim(1.0, False, **merge(1.0, snap('d', .40), snap('i', .44), snap('c', .52, 1.1), step(.5, 12), {'cuerpo': R((.22, -9, 0, 0), (.52, 11, 0, 0), (.86, 0, 0, 0))}, front_step(R, .5))),
        'animation.cerbero.triple': anim(1.8, False, **merge(1.8, snap('d', .42), snap('i', .82), snap('c', 1.24, 1.25, .34), step(.42, 7), step(.82, 9), step(1.24, 14, 5),
                                         {'cuerpo': R((.2, -6, 12, 0), (.42, 8, -12, -4), (.62, -6, -12, 0), (.82, 8, 12, 4), (.98, -14, 0, 0), (1.24, 14, 0, 0), (1.6, 0, 0, 0))}, front_step(R, .42), front_step(R, .82, 'izq'), front_step(R, 1.24))),
        'animation.cerbero.zarpazo': anim(0.95, False, **merge(0.95, claw('der', .5), snap('d', .56, .6))),
        'animation.cerbero.zarpazos': anim(1.75, False, **merge(1.75, claw('der', .44), claw('izq', .86, .28), {'del_der': R((1.12, -120, 0, 16), (1.38, -20, 0, 0), (1.62, 0, 0, 0)), 'del_izq': R((1.16, -120, 0, -16), (1.38, -20, 0, 0), (1.62, 0, 0, 0)),
                                           'del_der_b': R((1.12, 50, 0, 0), (1.38, -12, 0, 0)), 'del_izq_b': R((1.16, 50, 0, 0), (1.38, -12, 0, 0)), 'cuerpo': {**R((1.14, -30, 0, 0), (1.38, 13, 0, 0), (1.62, 0, 0, 0)), **P((1.14, 0, 4, 4), (1.38, 0, -5, -8), (1.62, 0, 0, 0))},
                                           'tra_der': R((1.14, 28, 0, 0), (1.38, -8, 0, 0)), 'tra_izq': R((1.14, 28, 0, 0), (1.38, -8, 0, 0))}, snap('c', 1.42, .9))),
        'animation.cerbero.salto': anim(1.5, False, raiz=p((.36, 0, -10, 5), (.62, 0, 15, 0), (.95, 0, 11, 0), (1.12, 0, -9, 0), end(1.5)), cuerpo=f((.36, 13, 0, 0), (.62, -32, 0, 0), (.95, 20, 0, 0), (1.12, 9, 0, 0), end(1.5)),
                                        **front((.36, -26, 0, 0), (.62, -74, 0, 0), (.95, -52, 0, 0), (1.12, -8, 0, 0), end(1.5)), **back((.36, -26, 0, 0), (.62, 62, 0, 0), (.95, -34, 0, 0), end(1.5)), **merge(1.5, *(snap(q, 1.06, 1.0) for q in 'cdi'), tail((.36, 20, 0), (.7, -26, 0), (1.12, 24, 0), (1.35, 0, 0)))),
        # agacha las tres cabezas, corre en linea recta y clava las patas para frenar
        'animation.cerbero.embestida': anim(2.0, False, **merge(2.0, gallop(.42, 1.42, .26), {'cuerpo': {**R((.3, 10, 0, 0), (1.52, -16, 0, 0), (1.72, 5, 0, 0)), **P((.3, 0, -7, 8), (1.52, 0, -4, 5), (1.72, 0, -2, 0))}, 'del_der': R((.3, -34, 0, 0), (1.52, -46, 0, 6), (1.75, 0, 0, 0)), 'del_izq': R((.3, -34, 0, 0), (1.52, -46, 0, -6), (1.75, 0, 0, 0)),
                                            'tra_der': R((.3, -26, 0, 0), (1.52, -30, 0, 0)), 'tra_izq': R((.3, -26, 0, 0), (1.52, -30, 0, 0))}, *({'cuello_' + q + '1': R((.3, -14, 0, 0), (.5, 30, 0, 0), (1.4, 34, 0, 0), (1.6, -14, 0, 0), (1.85, 0, 0, 0)), 'quijada_' + q: R((.3, -8, 0, 0), (.6, 26, 0, 0), (1.4, 32, 0, 0), (1.52, -16, 0, 0))} for q in 'cdi'),
                                            tail((.4, -12, 0), (1.4, -16, 0), (1.55, 30, 0), (1.8, 0, 0)))),
        # el latigazo de cola: la vuelta entera la da el servidor
        'animation.cerbero.giro': anim(1.3, False, **merge(1.3, {'cuerpo': {**R((.3, 4, 26, 10), (.45, 6, -8, -18), (.85, 4, -14, -16), (1.05, 0, 4, 4)), **P((.3, 0, -6, 3), (.6, 0, -4, 0), (1.05, 0, 0, 0))}}, tail((.3, 6, -34), (.45, -6, 26), (.85, -6, 24), (1.05, 0, -8), (1.2, 0, 0)),
                                       {n: R((.3, -14, 0, 14 * k), (.6, 22, 0, 26 * k), (.85, -20, 0, 20 * k), (1.05, 0, 0, 0)) for n, k in (('del_der', 1), ('del_izq', -1), ('tra_der', 1), ('tra_izq', -1))}, *({'cuello_' + q + '1': R((.3, 8, 30, 0), (.5, 4, -36, 0), (.85, 4, -30, 0), (1.05, 0, 0, 0))} for q in 'cdi'))),
        **{'animation.cerbero.esquiva_' + n: anim(0.65, False, raiz=p((.12, 0, -7, 0), (.28, 0, 11, 0), (.44, 0, -7, 0), end(.65)), **merge(0.65, {'cuerpo': R((.12, 4, -6 * k, 6 * k), (.28, -8, 10 * k, -22 * k), (.44, 5, 0, 7 * k)), 'del_der': R((.12, -14, 0, 0), (.28, -48, 0, 16 * k), (.44, -8, 0, 0)),
                                           'del_izq': R((.12, -14, 0, 0), (.28, -48, 0, 16 * k), (.44, -8, 0, 0)), 'tra_der': R((.12, -14, 0, 0), (.28, 30, 0, 16 * k)), 'tra_izq': R((.12, -14, 0, 0), (.28, 30, 0, 16 * k))}, *({'cuello_' + q + '1': R((.28, -14, -18 * k, 0), (.48, 6, 0, 0))} for q in 'cdi'),
                                           tail((.12, 0, 16 * k), (.32, -12, -30 * k), (.52, 0, 0)))) for n, k in (('der', 1), ('izq', -1))},
        'animation.cerbero.fuego': anim(2.6, False, cuerpo=f((.45, -13, 0, 0), (.75, 4, 8, 0), (1.4, 2, -8, 0), (2.1, 3, 6, 0), end(2.6)) | p((.45, 0, 2, 5), (.75, 0, -3, -4), (2.1, 0, -3, -4), end(2.6)),
                                        **{'cuello_' + q + '1': f((.45, -30, 0, 0), (.75, 18, 24, 0), (1.4, 20, -24, 0), (2.1, 18, 20, 0), end(2.6)) for q in 'cdi'}, **{'quijada_' + q: f((.45, -16, 0, 0), (.75, 34, 0, 0), (2.1, 34, 0, 0), end(2.6)) for q in 'cdi'},
                                        **{'cabeza_' + q: f((.45, -14, 0, 0), (.75, 12, 0, 0), (2.1, 12, 0, 0), end(2.6)) for q in 'cdi'}),
        'animation.cerbero.rugido': anim(2.3, False, cuerpo=f((.42, 12, 0, 0), (.7, -15, 0, 0), (1.7, -13, 0, 0), end(2.3)) | p((.42, 0, -6, 4), (.7, 0, 2, -4), end(2.3)), **roar),
        # las seis de la segunda fase: cabezas y garras sin parar, siempre avanzando
        'animation.cerbero.frenesi': anim(2.7, False, **merge(2.7, snap('d', .36, .9, .2, .24), claw('der', .72, .24, .24), snap('i', 1.02, .9, .2, .24), claw('izq', 1.36, .24, .24), snap('c', 1.7, 1.2, .24, .24), *(snap(q, 2.12, 1.25, .28) for q in 'cdi'), step(.36, 7), step(1.02, 7), step(1.7, 10), step(2.12, 15, 5),
                                          {'cuerpo': R((1.86, -20, 0, 0), (2.12, 16, 0, 0), (2.45, 0, 0, 0))})),
        # se para de manos, aparta las cabezas y mira con el ojo del pecho
        'animation.cerbero.mirada': anim(3.4, False, **merge(3.4, shiver({'cuerpo': (-27, 0, 0)}, .75, 2.75, 1.5), {'cuerpo': {**R((.4, 10, 0, 0), (.62, -24, 0, 0), (3.0, 0, 0, 0)), **P((.4, 0, -6, 4), (.7, 0, 3, 0), (2.75, 0, 3, 0), (3.0, 0, -3, 0))}, **{n: R((.4, -10, 0, 0), (.65, 27, 0, 0), (2.75, 27, 0, 0), (3.0, 0, 0, 0)) for n in ('tra_der', 'tra_izq')},
                                         'del_der': R((.4, -20, 0, 0), (.7, -44, 0, 26), (2.75, -40, 0, 24), (3.0, 0, 0, 0)), 'del_izq': R((.4, -20, 0, 0), (.7, -44, 0, -26), (2.75, -40, 0, -24), (3.0, 0, 0, 0)), 'del_der_b': R((.7, 46, 0, 0), (2.75, 42, 0, 0), (3.0, 0, 0, 0)), 'del_izq_b': R((.7, 46, 0, 0), (2.75, 42, 0, 0), (3.0, 0, 0, 0)),
                                         'cuello_c1': R((.7, -40, 0, 0), (2.75, -44, 0, 0), (3.05, 0, 0, 0)), 'cuello_d1': R((.7, -20, 40, 0), (2.75, -22, 44, 0), (3.05, 0, 0, 0)), 'cuello_i1': R((.7, -20, -40, 0), (2.75, -22, -44, 0), (3.05, 0, 0, 0)),
                                         **{'quijada_' + q: R((.7, 34, 0, 0), (2.75, 36, 0, 0), (3.05, 0, 0, 0)) for q in 'cdi'}}, tail((.4, 8, 0), (.66, 24, 0), (2.75, 24, 0), (3.05, 0, 0)))),
        # el cambio de fase: se le doblan las patas, el pecho le late, el ojo se abre y el poder lo levanta; cae, revienta el piso y ruge
        'animation.cerbero.poder': anim(5.2, False, **merge(5.2, shiver({'cuerpo': (4, 0, 0), 'cuello_c1': (36, 0, 0), 'cuello_d1': (30, 10, 0), 'cuello_i1': (30, -10, 0)}, .55, 1.6, 4), shiver({'cuerpo': (-38, 0, 0), 'cuello_c1': (-38, 0, 0), 'cuello_d1': (-30, 24, 0), 'cuello_i1': (-30, -24, 0)}, 1.95, 3.1, 3),
                                        shiver({'cuello_c1': (-20, 0, 0), 'cuello_d1': (-12, 26, 0), 'cuello_i1': (-12, -26, 0)}, 3.6, 4.7, 3.5),
                                        {'cuerpo': {**R((.4, 3, 0, 4), (1.75, -26, 0, 0), (3.2, -42, 0, 0), (3.36, 17, 0, 0), (3.6, -8, 0, 0), (4.7, -8, 0, 0)), **P((.4, 0, -7, 2), (1.5, 0, -10, 4), (1.95, 0, 6, 0), (3.2, 0, 9, 0), (3.36, 0, -9, -6), (3.6, 0, -2, 0), (4.7, 0, -2, 0))},
                                         'del_der': R((.4, -16, 0, 10), (1.6, -30, 0, 16), (1.95, -66, 0, 22), (3.2, -84, 0, 26), (3.36, -14, 0, 0), (3.8, 0, 0, 0)), 'del_izq': R((.4, -10, 0, -10), (1.6, -26, 0, -16), (1.95, -60, 0, -22), (3.2, -78, 0, -26), (3.36, -14, 0, 0), (3.8, 0, 0, 0)),
                                         'del_der_b': R((.4, 26, 0, 0), (1.6, 40, 0, 0), (1.95, 60, 0, 0), (3.2, 50, 0, 0), (3.36, -10, 0, 0)), 'del_izq_b': R((.4, 26, 0, 0), (1.6, 40, 0, 0), (1.95, 60, 0, 0), (3.2, 50, 0, 0), (3.36, -10, 0, 0)),
                                         **{n: R((.4, -14, 0, 0), (1.6, -20, 0, 0), (1.95, 38, 0, 0), (3.2, 42, 0, 0), (3.36, -14, 0, 0), (3.7, 0, 0, 0)) for n in ('tra_der', 'tra_izq')}, **{n: R((.4, 18, 0, 0), (1.6, 26, 0, 0), (1.95, 0, 0, 0), (3.36, 14, 0, 0), (3.7, 0, 0, 0)) for n in ('tra_der_b', 'tra_izq_b')},
                                         **{'cabeza_' + q: R((.5, 22, 0, 0), (1.6, 28, 0, 0), (1.95, -34, 0, 0), (3.15, -38, 0, 0), (3.36, 16, 0, 0), (3.6, -26, 14, 0), (4.0, -24, -14, 0), (4.4, -26, 12, 0), (4.9, 0, 0, 0)) for q in 'cdi'},
                                         **{'quijada_' + q: R((.5, -20, 0, 0), (1.6, -22, 0, 0), (1.9, 40, 0, 0), (3.15, 42, 0, 0), (3.36, -14, 0, 0), (3.6, 40, 0, 0), (4.6, 38, 0, 0), (4.95, 0, 0, 0)) for q in 'cdi'}},
                                        tail((.4, 10, 0), (1.6, 14, 0), (1.95, 30, 0), (3.15, 34, 0), (3.4, 14, 0), (3.8, 0, 0)))),
        'animation.cerbero.muerte': anim(3.6, 'hold_on_last_frame', cuerpo=f((.8, -18, 0, 0), (1.8, 8, 0, 10), (2.6, 4, 0, 16), (3.6, 4, 0, 16)),
                                         del_der=f((.8, -40, 0, 0), (1.8, 30, 0, 0), (2.6, 72, 0, 20), (3.6, 72, 0, 20)), del_izq=f((1.8, -50, 0, 0), (2.6, -80, 0, 0), (3.6, -80, 0, 0)), tra_der=f((1.8, -20, 0, 0), (2.6, -70, 0, 10), (3.6, -70, 0, 10)), tra_izq=f((1.8, 20, 0, 0), (2.6, 80, 0, -10), (3.6, 80, 0, -10)),
                                         **{'cuello_' + i + '1': f((.8, -30, 0, 0), (1.8, 6, 0, 0), (d, x, 0, z), (3.6, x, 0, z)) for i, d, x, z in (('c', 3.2, 48, 0), ('d', 2.6, 46, 16), ('i', 2.9, 2, -14))}, **{'quijada_' + i: f((.8, 24, 0, 0), (3.6, 4, 0, 0)) for i in 'cdi'},
                                         cola1=f((1.6, 10, 0, 0), (2.6, -26, 0, 62), (3.6, -26, 0, 62)), cola4=f((1.6, 14, 0, 0), (2.9, -30, 0, 0), (3.6, -30, 0, 0)),
                                         **{f'lomo{i + 1}_1': f((1.5, 0, 0, 0), (2.7 + i * .1, 30, 0, 84 if i % 2 else -84), (3.6, 30, 0, 84 if i % 2 else -84)) for i in range(6)},
                                         **{f'vib_{h}{i + 1}_1': f((1.5, 0, 0, 0), (2.8 + i * .1, 40, 0, (-50, 50, -34, 34, 0)[i]), (3.6, 40, 0, (-50, 50, -34, 34, 0)[i])) for h in 'cdi' for i in range(5)}),
    }


def icon():
    """El Colmillo: curvo, con la raiz ensangrentada, atado con cadena y con un ojo de Deiros en la base."""
    im = Image.new('RGBA', (32, 32)); d = ImageDraw.Draw(im); edge = (46, 34, 30, 255)
    outer = [(6, 7), (14, 3), (23, 8), (28, 17), (28, 29), (24, 24), (19, 19), (12, 17), (6, 13)]
    d.polygon(outer, fill=(226, 214, 184, 255), outline=edge)
    d.line([(14, 6), (21, 10), (25, 17), (26, 24)], fill=(250, 244, 226, 255), width=2); d.line([(11, 15), (18, 17), (23, 22)], fill=(168, 146, 112, 255), width=1)
    d.polygon([(6, 7), (14, 3), (15, 8), (11, 16), (6, 13)], fill=(150, 26, 28, 255), outline=edge); d.line([(8, 8), (12, 6)], fill=(214, 60, 50, 255))
    d.ellipse([6, 7, 13, 13], fill=(232, 222, 206, 255), outline=edge); d.ellipse([8, 8, 11, 12], fill=(240, 130, 20, 255)); d.line([(10, 8), (10, 12)], fill=(20, 10, 10, 255))
    for x, y in ((16, 4), (17, 8), (16, 12), (14, 15)): d.rectangle([x, y, x + 2, y + 2], outline=(96, 96, 106, 255))
    d.point([(27, 27), (28, 28)], fill=(196, 30, 30, 255)); return im


if __name__ == '__main__':
    tex = use(*MATERIALS)
    model = boss()
    save('cerbero', model, tex, grounded(model, alive(animations(), 'animation.cerbero.quieto'), 'dormir', 'quieto', 'quieto_loco', 'jadear', 'caminar', 'mordida', 'triple', 'zarpazo', 'zarpazos', 'giro', 'fuego', 'rugido', 'frenesi', 'mirada', 'poder', 'muerte',
                                        air=('salto', 'correr', 'correr_loco', 'embestida', 'esquiva_der', 'esquiva_izq')), 48, 22)
    icon().save(os.path.join(A, 'textures/item/colmillo_de_cerbero.png'))
