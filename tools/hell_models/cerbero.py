# Arma el modelo de Cerbero: el cuerpo flaco y las tres cabezas distintas de Blake, las viboras en el lomo y los cuellos de los vasos griegos,
# las garras de leon y la cola de serpiente de Apolodoro, y los collares rotos con los que se lo llevo Heracles.
# Uso: python tools/hell_models/cerbero.py
import os
from PIL import Image, ImageDraw
from taller import *

MATERIALS = ('fur', 'fur_d', 'fur_l', 'fur_rag', 'bone', 'iron', 'gold', 'black', 'ember', 'maw', 'flesh', 'wound', 'eye', 'scale_g', 'scale_r')


def boss():
    m = Model(); m.bone('raiz')
    m.bone('cuerpo', 'raiz', (0, 38, 10))
    m.cube(-14, 27, -24, 28, 25, 27, 'fur', faces={'down': 'fur_l'}); m.cube(-11, 22, -22, 22, 7, 24, 'fur_l'); m.cube(-12, 49, -22, 24, 7, 24, 'fur', rot=(-6, 0, 0));
    m.cube(-10, 24, -27.4, 20, 21, 5, 'fur_l', rot=(-7, 0, 0)); m.cube(-8.4, 26, -29.2, 16.8, 16.8, 4, 'wound', faces={'north': 'eye'}, rot=(-7, 0, 0))  # el ojo de Deiros en el pecho abierto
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
    roar = {}
    for id in 'cdi':
        roar['cuello_' + id + '1'] = f((.5, 16, 0, 0), (.9, -26, 0, 0), (2.2, -26, 0, 0), end(2.8)); roar['cabeza_' + id] = f((.5, 12, 0, 0), (.9, -24, 0, 0), (1.5, -24, 8, 0), (2.2, -24, -8, 0), end(2.8)); roar['quijada_' + id] = f((.5, -20, 0, 0), (.9, 30, 0, 0), (2.2, 30, 0, 0), end(2.8))
    front = lambda *frames: {k: f(*frames) for k in ('del_der', 'del_izq')}
    back = lambda *frames: {k: f(*frames) for k in ('tra_der', 'tra_izq')}
    return {
        # dormido sobre las patas, como la esfinge de Blake; se levanta al empezar la pelea
        'animation.cerbero.dormir': anim(5, True, **mix(sway(5, 0.35), cuerpo={'position': wave(5, y=0.5)}, **{b: hold(5, *r) for b, r in {
            'del_der': (-80, 0, 8), 'del_izq': (-84, 0, -8), 'del_der_b': (-4, 0, 0), 'tra_der': (-78, 0, 10), 'tra_izq': (-78, 0, -10), 'tra_der_b': (96, 0, 0), 'tra_izq_b': (96, 0, 0), 'tra_der_pie': (-18, 0, 0), 'tra_izq_pie': (-18, 0, 0),
            'cuello_c1': (30, 0, 0), 'cabeza_c': (14, 0, 0), 'quijada_c': (-40, 0, 0), 'cuello_d1': (14, 0, 0), 'cuello_i1': (18, 0, 0), 'quijada_d': (-18, 0, 0), 'quijada_i': (-28, 0, 0)}.items()})),
        'animation.cerbero.quieto': anim(4, True, cuerpo={'rotation': wave(4, x=0.8), 'position': wave(4, y=0.6)}, **sway(4)),
        'animation.cerbero.caminar': anim(1.6, True, cuerpo={'rotation': wave(1.6, x=1.5, z=2.2), 'position': wave(0.8 * 2, y=0.9, phase=.1)}, **gait(1.6, 0.8), **sway(1.6)),
        'animation.cerbero.correr': anim(0.8, True, cuerpo={'rotation': wave(0.8, x=9), 'position': wave(0.8, y=4, phase=.2)}, **{n: {'rotation': wave(0.8, x=46, phase=ph)} for n, ph in (('del_der', 0), ('del_izq', .1), ('tra_der', .5), ('tra_izq', .6))},
                                         **{n + '_b': {'rotation': wave(0.8, x=26, phase=ph + .25, base=(16, 0, 0))} for n, ph in (('del_der', 0), ('del_izq', .1), ('tra_der', .5), ('tra_izq', .6))}, **sway(0.8, 1.5)),
        'animation.cerbero.mordida': anim(1.3, False, cuerpo=f((.35, -8, 0, 0), (.6, 9, 0, 0), end(1.3)) | p((.35, 0, 0, 5), (.6, 0, -2, -9), end(1.3)), **bites('cdi', .6)),
        'animation.cerbero.zarpazo': anim(1.2, False, cuerpo=f((.45, -16, 12, 0), (.65, 8, -8, 0), end(1.2)), del_der=f((.45, -96, 0, 30), (.65, -22, 0, -16), (.85, -22, 0, -16), end(1.2)), del_der_b=f((.45, 50, 0, 0), (.65, -10, 0, 0), end(1.2)), **bites('d', .7)),
        'animation.cerbero.salto': anim(1.8, False, raiz=p((.45, 0, -9, 4), (.8, 0, 16, 0), (1.2, 0, 10, 0), (1.35, 0, -8, 0), end(1.8)), cuerpo=f((.45, 10, 0, 0), (.8, -28, 0, 0), (1.2, 16, 0, 0), (1.35, 6, 0, 0), end(1.8)),
                                        **front((.45, -22, 0, 0), (.8, -62, 0, 0), (1.2, -40, 0, 0), (1.35, -8, 0, 0), end(1.8)), **back((.45, -20, 0, 0), (.8, 52, 0, 0), (1.2, -30, 0, 0), end(1.8)), **bites('cdi', 1.25)),
        'animation.cerbero.fuego': anim(3, False, cuerpo=f((.6, -8, 0, 0), (2.5, -6, 0, 0), end(3)), **{'cuello_' + i + '1': f((.6, -22, 0, 0), (.95, 14, s * 22, 0), (1.7, 16, -s * 22, 0), (2.4, 14, s * 18, 0), end(3)) for i, s in (('c', 1), ('d', 1), ('i', 1))},
                                        **{'quijada_' + i: f((.6, -14, 0, 0), (.95, 28, 0, 0), (2.4, 28, 0, 0), end(3)) for i in 'cdi'}, **{'cabeza_' + i: f((.6, -8, 0, 0), (.95, 10, 0, 0), (2.4, 10, 0, 0), end(3)) for i in 'cdi'}),
        'animation.cerbero.rugido': anim(2.8, False, cuerpo=f((.5, 8, 0, 0), (.9, -10, 0, 0), (2.2, -10, 0, 0), end(2.8)), **roar),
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
    save('cerbero', model, tex, grounded(model, alive(animations(), 'animation.cerbero.quieto'), 'dormir', 'quieto', 'caminar', 'correr', 'mordida', 'zarpazo', 'fuego', 'rugido', 'muerte', air=('salto',)), 48, 22)
    icon().save(os.path.join(A, 'textures/item/colmillo_de_cerbero.png'))
