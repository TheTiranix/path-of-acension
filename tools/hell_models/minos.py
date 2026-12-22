# Arma el modelo de Minos: el gigante encorvado y coronado de Dore con la cola enroscada al cuerpo (una vuelta por cada circulo de la condena),
# las orejas de burro que le puso Miguel Angel, los cuernos del toro de Creta, la tabla de la ley y el mazo con el que dicta sentencia.
# Uso: python tools/hell_models/minos.py
import os
from PIL import Image, ImageDraw
from taller import *

MATERIALS = ('marble', 'marble_d', 'purple', 'purple_rag', 'gold', 'iron', 'bone', 'black', 'holy', 'ember', 'eye', 'wound', 'law', 'curls', 'tail', 'belly', 'dark', 'coin', 'skull')
HANDS = ('cadena', 'mazo', 'tabla')            # lo que lleva en las manos no cuenta para pisar
SIDES = {'up': None, 'down': None, 'north': None, 'south': None}


def boss():
    m = Model(); m.bone('raiz')
    def flesh(*a, **k):
        k['faces'] = {'down': 'marble_d', 'south': 'marble_d', **k.get('faces', {})}; m.cube(*a, 'marble', **k)
    m.bone('cuerpo', 'raiz', (0, 31, 0))
    # ---- piernas cortas y macizas: todo el peso esta arriba
    for s, name in ((-1, 'der'), (1, 'izq')):
        x = s * 9; z = -3 * s
        m.bone('pierna_' + name, 'cuerpo', (x, 31, 0), (0, 0, s * -5)); flesh(x - 6.4, 16, z - 6.6, 12.8, 17, 13.2); flesh(x - 5, 18, z - 7.8, 10, 11, 3)
        m.bone('canilla_' + name, 'pierna_' + name, (x, 17, z), (0, 0, s * 5)); flesh(x - 5, 3, z - 4.8, 10, 15, 10); flesh(x - 3.8, 6, z + 4, 7.6, 9, 3)
        m.cube(x - 5.6, 13, z - 6.8, 11.2, 6, 4, 'gold', rot=(8, 0, 0)); m.cube(x - 5.4, 5, z - 6, 10.8, 8.6, 2, 'gold', faces={'south': 'iron'}); m.cube(x - 1.4, 4.6, z - 6.9, 2.8, 12, 1.6, 'bone')   # grebas
        for y in (5.4, 11.4): m.cube(x - 5.5, y, z - 5.2, 11, 1.7, 10.8, 'iron')
        flesh(x - 5.8, 0, z - 10.5, 11.6, 4.4, 15)
        for t in range(4): flesh(x - 5.6 + t * 2.9, 0, z - 13.4 + abs(t - 1.5) * 0.5, 2.6, 3, 4)
    # ---- cintura: purpura de rey, cinturon con la cabeza del toro
    m.bone('cintura', 'cuerpo', (0, 31, 0)); m.cube(-14, 27, -9, 28, 9, 18, 'purple'); m.cube(-14.8, 33, -9.8, 29.6, 4, 19.6, 'gold'); m.cube(-3.6, 30, -12, 7.2, 8, 3.4, 'gold', rot=(8, 0, 0)); m.cube(-2.6, 28.4, -12.6, 5.2, 3.4, 3, 'gold', rot=(8, 0, 0))
    for s in (-1, 1): m.cube(s * 5.4 - 2.4, 36, -11.6, 4.8, 1.8, 1.8, 'bone', rot=(0, 0, -s * 20)); m.cube(s * 8 - 0.9, 37, -11.6, 1.8, 4.2, 1.8, 'bone', rot=(0, 0, s * 12)); m.cube(s * 1.8 - 0.6, 33.6, -12.6, 1.2, 1.2, 1, 'ember')
    m.bone('faldon', 'cintura', (0, 32, -9)); m.cube(-6.5, 6, -10.8, 13, 27, 0.6, 'purple_rag', faces=THIN)
    for s in (-1, 1): m.cube(s * 9.8 - 4.4, 12, -10, 8.8, 21, 0.6, 'purple_rag', faces=THIN, rot=(0, -s * 16, 0))
    m.bone('faldon_atras', 'cintura', (0, 32, 9)); m.cube(-13, 7, 9.6, 26, 26, 0.6, 'purple_rag', faces=THIN)
    for s in (-1, 1): m.cube(s * 14.2 - 0.3, 11, -8, 0.6, 22, 17, 'purple_rag', faces={**SIDES}, rot=(0, 0, -s * 5))
    # ---- torso: la espalda enorme de Dore
    m.bone('torso', 'cuerpo', (0, 35, 1), (20, 0, 0))
    flesh(-12, 34, -7.5, 24, 13, 15.5)
    for s in (-1, 1):
        for k in range(3): flesh(s * 3.7 - 3.3, 35.4 + k * 3.8, -8.7, 6.6, 3.3, 2)                    # abdominales
        flesh(s * 10.4 - 2.6, 36, -6.6, 5.2, 11, 13, rot=(0, 0, -s * 14))
        flesh(s * 8.2 - 8, 47.5, -12.6, 16, 10.5, 6, rot=(-6, s * 6, s * 3)); flesh(s * 9 - 8, 45, 2, 16, 18, 8, rot=(8, 0, s * 6), faces={'south': 'marble'})      # pecho y dorsales
        flesh(s * 9.5 - 7.5, 59, -6, 15, 8, 14, rot=(-8, 0, -s * 16))                                  # trapecios
    flesh(-16, 45, -9.5, 32, 17, 19); flesh(-11, 58, -5, 22, 9, 15, faces={'south': 'marble'})
    for k in range(7): m.cube(-1.6, 38 + k * 4, 8.6 + 1.2 * math.sin(k * 0.5 + 0.4), 3.2, 2.6, 3, 'marble_d')
    # ---- la cola: tres vueltas alrededor del cuerpo y la punta libre, armada con una hoja de oro
    coil = []
    for i in range(37):
        a = math.radians(90 - i * 30); r = 17.5 + (1.6 if i > 12 else 0) + 1.2 * math.sin(i); coil.append((r * math.cos(a), 31 + i * 0.62, 1 + r * 0.80 * math.sin(a)))
    m.bone('anillos', 'torso', (0, 40, 0), (-14, 0, 0)); tube(m, [(0, 26, 7), *coil[::3]], 34, 5.0, 4.3, 'tail', 0.86, under='belly')
    tip = [coil[-1], (-6, 55, 24), (-18, 62, 34), (-32, 78, 34), (-38, 98, 22), (-32, 112, 4), (-22, 112, -12)]
    P = tube(m, tip, 20, 4.3, 1.7, 'tail', 0.9, ('cola', 'torso', 3), 'belly')
    rot, _ = aim(P[-2], P[-1]); x, y, z = P[-1]
    def blade(w, h, d, ahead, mat): m.cube(x - w / 2, y - h / 2, z - ahead - d, w, h, d, mat, rot=rot, pivot=P[-1])
    blade(5.6, 5.6, 3, -1, 'gold'); blade(3, 3, 3, 1.5, 'gold')
    for k, w in enumerate((5, 9, 10.4, 8.6, 6, 3.2)): blade(w, 0.9, 3.4, 3.6 + k * 3, 'iron'); blade(0.9, w * 0.62, 3.4, 3.6 + k * 3, 'bone' if k > 3 else 'iron')
    # ---- manto sobre el hombro izquierdo y hombrera del toro en el derecho
    m.to('torso'); m.cube(6, 60, -8.6, 15, 6.4, 18, 'purple', rot=(0, 0, -14)); m.cube(17, 52, -8, 5, 13, 17, 'purple', rot=(0, 0, 8)); m.cube(-4, 50, -13.6, 24, 5, 1.6, 'purple', rot=(0, 0, 34)); m.cube(9, 60.5, -12, 5.6, 5.6, 2, 'gold', faces={'north': 'coin'}, rot=(-8, 0, -12))
    m.bone('manto', 'torso', (4, 65, 10), (-12, 0, 0)); m.cube(-12, 40, 11.4, 32, 26, 1, 'purple'); m.cube(-9, 60, 8, 28, 6, 4.4, 'purple')
    m.bone('manto_bajo', 'manto', (4, 41, 12), (-4, 0, 0)); m.cube(-13, 4, 11.8, 17, 38, 0.6, 'purple_rag', faces=THIN); m.cube(3, 7, 12.4, 18, 35, 0.6, 'purple_rag', faces=THIN)
    m.to('torso')
    for k, (px, py, w, d) in enumerate(((-24.5, 65.6, 16, 18), (-27.6, 60.6, 11, 19), (-28.6, 55.6, 7, 17))): m.cube(px, py, -d / 2 - 0.5, w, 5.4, d, 'gold', rot=(0, 0, 16 + k * 14)); m.cube(px - 0.4, py - 0.6, -d / 2 - 1, w + 0.8, 1.2, d + 1, 'iron', rot=(0, 0, 16 + k * 14))
    for d in (-1, 1):
        horn = curve([(-20, 68, d * 5), (-23, 75, d * 9), (-20, 82, d * 11), (-15, 86, d * 10)], 6)
        for k in range(6): r = 2.1 - k * 0.26; bar(m, horn[k], horn[k + 1], 2 * r, 2 * r, 'black' if k > 4 else 'bone', r * 0.7)
        m.cube(-22.6, 66, d * 5 - 2.6, 5.2, 3.4, 5.2, 'iron', rot=(0, 0, 16))
    head(m)
    # ---- brazos: mas largos que las piernas
    def arm(name, s, rest, bend):
        x = s * 20
        m.bone('brazo_' + name, 'torso', (s * 17, 59, 0), rest)
        flesh(x - 6.8, 51, -7, 13.6, 14, 14); flesh(x - 5.4, 36, -5.8, 10.8, 18, 11.6); flesh(x - 4.4, 39, -7.4, 8.8, 10, 3)
        m.bone('antebrazo_' + name, 'brazo_' + name, (x, 37, 0), bend); flesh(x - 5.2, 19, -5.6, 10.4, 19, 11.2); flesh(x - 6, 26, -6.2, 12, 9, 12.4)
        m.cube(x - 5.8, 19.6, -6.2, 11.6, 6, 12.4, 'gold'); m.cube(x - 6.2, 21.6, -6.6, 12.4, 1.8, 13.2, 'iron')
        flesh(x - 5.2, 12.6, -5.4, 10.4, 7.4, 10.8)
        for t in range(4): flesh(x - s * 4.4 - 2, 8.4, -5.3 + t * 2.7, 4, 5.6, 2.4, rot=(0, 0, s * 22))
        flesh(x + s * 0 - 1.6, 10, -8.6, 3.2, 6, 3.4, rot=(-20, 0, 0)); return x
    x = arm('der', -1, (-34, 0, 24), (-66, 0, -16))
    gavel(m, x)
    x = arm('izq', 1, (-20, 0, -26), (-74, 0, 12))
    m.bone('tabla', 'antebrazo_izq', (x, 13, -1), (68, -20, 14)); y = 0                                   # la sostiene del borde de arriba
    m.cube(x - 8, y - 10, -5, 16, 21, 2.8, 'iron', faces={'north': 'law', 'south': 'law'}); m.cube(x - 6.6, y + 11, -4.9, 13.2, 2, 2.6, 'iron'); m.cube(x - 4, y + 13, -4.8, 8, 1.4, 2.4, 'iron')
    for s in (-1, 1): m.cube(x + s * 8 - 0.9, y - 10.6, -5.5, 1.8, 22, 3.8, 'gold')
    m.bone('cadena_tabla', 'tabla', (x, y - 10, -3.6))
    for s in (-1, 1):
        for k in range(2): m.cube(x + s * 5 - (1.2 if k % 2 else 0.5), y - 13 - k * 2.4, -3.6 - (0.5 if k % 2 else 1.2), 2.4 if k % 2 else 1, 3.2, 1 if k % 2 else 2.4, 'iron')
        m.cube(x + s * 5 - 1.8, y - 19, -5.4, 3.6, 3.8, 3.6, 'bone', faces={'north': 'skull', 'south': 'skull'})
    return m


def head(m):
    def flesh(*a, **k): m.cube(*a, 'marble', **k)
    z = -17
    m.bone('cabeza', 'torso', (0, 62, -6), (-17, 0, 0))
    flesh(-5.4, 58, -9, 10.8, 9, 10); flesh(-6.8, 65, z, 13.6, 13, 13); flesh(-5.8, 77, z + 1, 11.6, 2, 11)
    m.cube(-5.8, 69.4, z - 0.4, 4.8, 3.2, 1, 'black'); m.cube(1, 69.4, z - 0.4, 4.8, 3.2, 1, 'black')
    for s in (-1, 1):
        m.cube(s * 3.3 - 1.8, 70, z - 0.9, 3.6, 1.7, 1, 'holy')                                        # ojos sin pupila: la justicia no mira a quien
        flesh(s * 3.6 - 3.7, 72, z - 2.4, 7.4, 2.8, 3.6, rot=(0, 0, -s * 13)); m.cube(s * 3.9 - 3.4, 74, z - 2.8, 6.8, 1.8, 2, 'curls', rot=(0, 0, -s * 17)); flesh(s * 5 - 2, 65.6, z - 1.2, 4, 3.6, 4, rot=(0, 0, -s * 10))
       
        ear = [(s * 6.5, 71.5, z + 4), (s * 11, 73, z + 3.4), (s * 17, 71.6, z + 4), (s * 21.5, 67.4, z + 5.4)]           # orejas de burro, caidas a los costados
        for k, h in enumerate((4, 5.6, 3.6)): bar(m, ear[k], ear[k + 1], 1.8, h, 'marble', 0.8); bar(m, [v - (0, 0, 1)[t] for t, v in enumerate(ear[k])], [v - (0, 0, 1)[t] for t, v in enumerate(ear[k + 1])], 0.8, h - 2, 'marble_d', -0.4)
        m.cube(s * 6.7 - 1, 56, z + 0.4, 2, 15, 8, 'curls', rot=(0, 0, s * 5)); m.cube(s * 5.4 - 2.2, 64, z + 8, 4.4, 14, 7, 'curls')
    flesh(-1.6, 67, z - 3, 3.2, 6.4, 3.6, rot=(-8, 0, 0)); flesh(-2.2, 65.8, z - 3.4, 4.4, 2.6, 3.8)
    m.cube(-6.4, 60, z + 8, 12.8, 17, 6.4, 'curls', faces={'down': 'curls'}); m.cube(-5, 54, z + 11, 10, 10, 4, 'curls', rot=(-12, 0, 0))
    m.cube(-5.4, 63.8, z - 2.2, 10.8, 2.2, 3, 'curls')                                                 # bigote
    m.bone('mandibula', 'cabeza', (0, 64.4, z + 7), None)
    m.cube(-3.4, 62.6, z - 0.4, 6.8, 1.8, 2, 'black'); m.cube(-3, 63.4, z - 0.7, 6, 0.9, 1, 'bone'); flesh(-6, 60, z + 0.4, 12, 3, 9); m.cube(-6.4, 55, z - 2, 12.8, 7.6, 8, 'curls')
    m.bone('barba', 'mandibula', (0, 56, z + 1), (-8, 0, 0)); m.cube(-6, 44, z - 1.8, 12, 12, 5.6, 'curls'); m.cube(-6.5, 52, z - 2.4, 13, 1.8, 6.8, 'gold'); m.cube(-6.4, 45.4, z - 2.3, 12.8, 1.8, 6.6, 'gold')
    for t in (-1, 0, 1): m.cube(t * 4 - 1.8, 38.6 - (1.6 if t == 0 else 0), z - 1.4, 3.6, 7, 4.4, 'curls'); m.cube(t * 4 - 2, 40, z - 1.8, 4, 1.4, 5, 'gold')
    # ---- la corona: puntas altas, los cuernos del toro y el ojo de Deiros de joya
    m.bone('corona', 'cabeza', (0, 77, z + 6), (5, 0, 0)); y = 77
    m.cube(-8, y, z - 1.6, 16, 4.6, 16, 'gold'); m.cube(-8.5, y - 0.8, z - 2.1, 17, 1.6, 17, 'iron'); m.cube(-8.5, y + 3.8, z - 2.1, 17, 1.4, 17, 'gold')
    for px, pz, h in ((-7, -1.2, 8), (7, -1.2, 8), (-7.2, 6, 10), (7.2, 6, 10), (-7, 13, 8), (7, 13, 8), (-2.6, 13.2, 11), (2.6, 13.2, 11)):
        m.cube(px - 1.5, y + 4, z + pz - 1.5, 3, h, 3, 'gold', rot=((pz - 6) * -1.3, 0, -px * 1.4), pivot=(px, y + 4, z + pz)); m.cube(px - 0.9, y + 4 + h, z + pz - 0.9, 1.8, 3.4, 1.8, 'gold', rot=((pz - 6) * -1.3, 0, -px * 1.4), pivot=(px, y + 4, z + pz))
    m.cube(-5.2, y - 0.4, z - 3.8, 10.4, 10.4, 3.4, 'gold', faces={'north': 'eye'}, rot=(-8, 0, 0)); m.cube(-6.2, y + 9, z - 4, 12.4, 2, 4, 'gold', rot=(-8, 0, 0)); m.cube(-1.6, y + 10.6, z - 4, 3.2, 7, 3, 'gold', rot=(-8, 0, 0)); m.cube(-0.9, y + 17, z - 4.6, 1.8, 3.6, 1.8, 'gold', rot=(-8, 0, 0))
    for s in (-1, 1):
        m.cube(s * 5.8 - 0.8, y - 0.6, z - 4.2, 1.6, 10.6, 4, 'gold', rot=(-8, 0, 0))
        horn = curve([(s * 7, y + 1.6, z + 6), (s * 15, y + 1, z + 5), (s * 21, y + 6, z + 1), (s * 21.5, y + 14, z - 4), (s * 18, y + 20, z - 7)], 9)
        for i in range(9): r = 3.0 * (1 - i / 9) + 0.7; bar(m, horn[i], horn[i + 1], 2 * r, 2 * r, 'black' if i > 6 else 'bone', r * 0.8)
        m.cube(s * 9.6 - 1.4, y - 2, z + 2.2, 2.8, 7.4, 7.4, 'gold')


def gavel(m, x):
    """El mazo: el martillo de un juez del tamano de una casa, de cabeza octogonal; cada golpe termina en un aro de oro y una punta escalonada."""
    m.bone('mazo', 'antebrazo_der', (x, 12, 0), (80, 0, -8)); drop = 18.6           # apoyado en el piso, con la mano arriba del palo
    m.cube(x - 2, 12 - drop, -2, 4, drop + 18, 4, 'iron'); m.cube(x - 2.7, 4, -2.7, 5.4, 17, 5.4, 'dark'); m.cube(x - 3.6, 28, -3.6, 7.2, 5, 7.2, 'gold'); m.cube(x - 2.2, 33, -2.2, 4.4, 4, 4.4, 'gold')
    for y in (2, 21.5): m.cube(x - 3.2, y, -3.2, 6.4, 2.4, 6.4, 'gold')
    y = 12 - drop
    for a in (0, 45): m.cube(x - 8.6, y - 8.6, -17, 17.2, 17.2, 34, 'marble_d', rot=(0, 0, a), pivot=(x, y, 0))
    for s in (-1, 1):
        for a in (0, 45): m.cube(x - 9.8, y - 9.8, s * 13.5 - 2.2, 19.6, 19.6, 4.4, 'gold', rot=(0, 0, a), pivot=(x, y, 0)); m.cube(x - 7.6, y - 7.6, s * 18.4 - 2.4, 15.2, 15.2, 4.8, 'iron', rot=(0, 0, a), pivot=(x, y, 0))
        for r, z, t, mat in ((5.6, 21.2, 1.4, 'gold'), (4.5, 21.6, 2.2, 'dark'), (3.2, 22.8, 2.2, 'iron'), (2.1, 24.4, 2.0, 'iron'), (1.1, 25.8, 1.8, 'gold')):
            for a in (0, 45): m.cube(x - r, y - r, s * z - t / 2, r * 2, r * 2, t, mat, rot=(0, 0, a), pivot=(x, y, 0))
        m.cube(x + s * 9.8 - 0.6, y - 5.4, -5.4, 1.2, 10.8, 10.8, 'gold', faces={'east': 'coin', 'west': 'coin'})
    m.cube(x - 4.4, y + 8, -4.4, 8.8, 4.4, 8.8, 'gold')


def animations():
    zero = (0, 0, 0)
    f = lambda *frames: {'rotation': keys((0, *zero), *frames)}
    end = lambda t: (t, *zero)
    hold = lambda L, *r: {'rotation': keys((0, *r), (L, *r))}
    def sway(L, k=1.0):
        out = {f'cola{i + 1}': {'rotation': wave(L, x=(3 + i) * k, y=(3 + i) * k, phase=-i * 0.12)} for i in range(7)}
        out.update(faldon={'rotation': wave(L, x=4 * k, phase=.2, base=(-2, 0, 0))}, faldon_atras={'rotation': wave(L, x=4 * k, phase=.4, base=(2, 0, 0))}, manto={'rotation': wave(L, x=2.5 * k, base=(1, 0, 0))}, manto_bajo={'rotation': wave(L, x=6 * k, z=2, phase=-.15, base=(3 * k, 0, 0))},
                   barba={'rotation': wave(L, x=3 * k, z=2, phase=.1)}, cabeza={'rotation': wave(L, x=2, y=5, phase=.2)}, mandibula={'rotation': wave(L, x=1.5, base=(1.5, 0, 0))}, cadena_tabla={'rotation': wave(L, x=8 * k, z=6, phase=.3)}, anillos={'rotation': wave(L, y=2.5 * k, z=1)})
        return out
    return {
        # de pie y quieto como estatua hasta que alguien entra a la ciudad
        'animation.minos.estatua': anim(4, True, **{b: hold(4, *r) for b, r in {'torso': (-12, 0, 0), 'cabeza': (10, 0, 0), 'brazo_der': (6, 0, -2), 'antebrazo_der': (10, 0, 0), 'mazo': (-10, 0, 0)}.items()}),
        'animation.minos.quieto': anim(4, True, torso={'rotation': wave(4, x=2.5, y=2)}, brazo_der={'rotation': wave(4, x=3, z=1.5, phase=.1)}, brazo_izq={'rotation': wave(4, x=3, z=-1.5, phase=.2)}, **sway(4)),
        'animation.minos.caminar': anim(1.8, True, cuerpo={'rotation': wave(1.8, y=6, z=3, phase=.25)}, torso={'rotation': wave(1.8, y=-9, z=-2, phase=.25, base=(4, 0, 0))}, pierna_der={'rotation': wave(1.8, x=26)}, pierna_izq={'rotation': wave(1.8, x=-26)},
                                        canilla_der={'rotation': wave(1.8, x=16, phase=.25, base=(16, 0, 0))}, canilla_izq={'rotation': wave(1.8, x=-16, phase=.25, base=(16, 0, 0))}, brazo_der={'rotation': wave(1.8, x=-10, base=(-9, 0, 0))}, brazo_izq={'rotation': wave(1.8, x=12, base=(-8, 0, 0))}, **sway(1.8, 1.3)),
        # el golpe de sentencia: el mazo sube con todo el cuerpo y cae al frente
        'animation.minos.mazazo': anim(1.8, False, torso=f((.7, -32, 22, 0), (.95, 34, -10, 0), (1.25, 34, -10, 0), end(1.8)), cabeza=f((.7, 14, -14, 0), (.95, -22, 6, 0), (1.25, -22, 6, 0), end(1.8)), brazo_der=f((.7, -172, 0, 10), (.95, -56, 0, -12), (1.25, -56, 0, -12), end(1.8)), brazo_izq=f((.7, 6, 0, 0), (.95, -30, 0, 0), (1.25, -30, 0, 0), end(1.8)),
                                       antebrazo_der=f((.7, -30, 0, 0), (.95, 16, 0, 0), (1.25, 16, 0, 0), end(1.8)), mazo=f((.7, 30, 0, 0), (.95, -58, 0, 0), (1.25, -58, 0, 0), end(1.8)), mandibula=f((.7, 20, 0, 0), (1.2, 26, 0, 0), end(1.8)),
                                       pierna_der=f((.7, 14, 0, 0), (.95, -20, 0, 0), (1.25, -20, 0, 0), end(1.8)), canilla_der=f((.95, 26, 0, 0), (1.25, 26, 0, 0), end(1.8)), pierna_izq=f((.95, 16, 0, 0), (1.25, 16, 0, 0), end(1.8))),
        'animation.minos.barrido': anim(1.5, False, torso=f((.55, 4, 70, 0), (.85, 16, -74, 0), (1, 16, -78, 0), end(1.5)), cabeza=f((.55, 0, -40, 0), (.85, 0, 40, 0), end(1.5)), brazo_der=f((.55, -40, 0, 58), (.85, -62, 0, 4), (1, -62, 0, 0), end(1.5)), brazo_izq=f((.55, 0, 0, 0), (.9, -22, 0, 0), end(1.5)), antebrazo_der=f((.55, 4, 0, 0), (1, 8, 0, 0), end(1.5)),
                                        mazo=f((.55, -52, 0, 0), (1, -40, 0, 0), end(1.5)), cuerpo=f((.55, 0, 14, 0), (.85, 0, -14, 0), end(1.5))),
        # levanta la tabla y lee: marca a quien va a condenar
        'animation.minos.sentencia': anim(2.6, False, torso=f((.6, -24, -10, 0), (2, -24, -10, 0), end(2.6)), brazo_izq=f((.6, -100, 0, 36), (2, -100, 0, 36), end(2.6)), antebrazo_izq=f((.6, 44, 0, 0), (2, 44, 0, 0), end(2.6)), tabla=f((.6, 86, 20, -34), (2, 86, 20, -34), end(2.6)),
                                          cabeza=f((.6, 10, 16, 0), (1.2, 4, 10, 0), (2, 10, 16, 0), end(2.6)), mandibula=f((.6, 4, 0, 0), (.9, 20, 0, 0), (1.1, 6, 0, 0), (1.4, 22, 0, 0), (1.6, 8, 0, 0), (1.9, 24, 0, 0), end(2.6))),
        # la cola lo enlaza: la punta de oro cae por encima de la cabeza
        'animation.minos.coletazo': anim(1.4, False, brazo_der=f((.45, 8, 0, 0), (.7, -34, 0, 0), (.95, -34, 0, 0), end(1.4)), brazo_izq=f((.45, 8, 0, 0), (.7, -34, 0, 0), (.95, -34, 0, 0), end(1.4)), torso=f((.45, -14, -24, 0), (.7, 26, 14, 0), (.95, 26, 14, 0), end(1.4)), cabeza=f((.45, 8, 10, 0), (.7, -20, -8, 0), end(1.4)), **{f'cola{i + 1}': f((.45, -9 - i, -4, 0), (.7, 17 - i * 1.5, 8, 0), (.95, 17 - i * 1.5, 8, 0), end(1.4)) for i in range(7)}),
        'animation.minos.pisoton': anim(1.6, False, brazo_der=f((.6, 6, 0, 0), (.85, -36, 0, 0), (1.1, -30, 0, 0), end(1.6)), cuerpo=f((.6, -8, 0, 7), (.85, 8, 0, -2), end(1.6)), pierna_izq=f((.6, -74, 0, -6), (.85, -8, 0, 0), end(1.6)), canilla_izq=f((.6, 52, 0, 0), (.85, 4, 0, 0), end(1.6)), torso=f((.6, -12, 0, 0), (.85, 22, 0, 0), end(1.6)), brazo_izq=f((.6, -20, 0, -30), (.85, -30, 0, -20), (1.1, -26, 0, -16), end(1.6))),
        'animation.minos.muerte': anim(4.4, 'hold_on_last_frame', torso=f((.8, -30, 0, 0), (1.6, 12, 0, 0), (3.2, 34, 0, 6), (4.4, 34, 0, 6)), cabeza=f((.8, -26, 0, 0), (1.8, 14, 0, 0), (3.4, 38, 0, 0), (4.4, 38, 0, 0)), pierna_der=f((1.6, -76, 0, 0), (4.4, -76, 0, 0)), canilla_der=f((1.6, 84, 0, 0), (4.4, 84, 0, 0)),
                                       pierna_izq=f((1.6, 22, 0, 0), (4.4, 22, 0, 0)), canilla_izq=f((1.6, 72, 0, 0), (4.4, 72, 0, 0)), brazo_der=f((.8, -40, 0, 30), (1.6, -30, 0, 10), (3.2, -58, 0, 10), (4.4, -58, 0, 10)), mazo=f((1.6, 0, 0, 0), (2.4, -34, 0, 0), (4.4, -34, 0, 0)), brazo_izq=f((.8, -50, 0, -40), (1.6, -30, 0, -10), (3.2, -58, 0, -10), (4.4, -58, 0, -10)),
                                       corona={'rotation': keys((0, *zero), (2.4, 0, 0, 0), (3.4, 62, 0, 18), (4.4, 62, 0, 18)), 'position': keys((0, *zero), (2.4, 0, 0, 0), (3.4, 0, -4, -12), (4.4, 0, -4, -12))}, **{f'cola{i + 1}': f((1, 6, 0, 0), (3, -12, 6, 0), (4.4, -12, 6, 0)) for i in range(7)}),
    }


def icon():
    """El Mazo: cabeza de piedra negra con aros de oro y puas, mango con la cola de serpiente enroscada."""
    im = Image.new('RGBA', (32, 32)); d = ImageDraw.Draw(im); edge = (24, 18, 22, 255); gold, light = (214, 158, 48, 255), (250, 212, 110, 255)
    d.line([(4, 28), (17, 15)], fill=edge, width=5); d.line([(4, 28), (17, 15)], fill=(92, 62, 48, 255), width=3)
    for i in range(3): d.line([(6 + i * 4, 23 - i * 4), (9 + i * 4, 26 - i * 4)], fill=(58, 96, 104, 255), width=2)
    d.polygon([(2, 27), (5, 30), (3, 31), (1, 29)], fill=gold, outline=edge)
    d.polygon([(11, 9), (18, 2), (30, 14), (23, 21)], fill=(70, 66, 74, 255), outline=edge); d.line([(13, 9), (18, 4)], fill=(126, 120, 130, 255), width=1)
    for a in ((11, 9, 18, 2), (23, 21, 30, 14)): d.line(a, fill=gold, width=3); d.line((a[0], a[1] - 1, a[2] - 1, a[3]), fill=light, width=1)
    for p in ([(9, 7), (12, 8), (11, 10)], [(16, 1), (20, 1), (18, 4)], [(22, 22), (25, 22), (24, 19)], [(30, 12), (31, 16), (28, 15)]): d.polygon(p, fill=light, outline=edge)
    d.polygon([(20, 7), (25, 11), (21, 16), (16, 12)], fill=(48, 42, 50, 255), outline=gold); d.rectangle([20, 11, 21, 12], fill=light); return im


def held(model, tex):
    """El mismo mazo del jefe como modelo 3D para la mano del jugador: assets/tcorigenes/models/item/mazo_de_minos_held.json y su textura. Va dado vuelta, con la cabeza arriba."""
    k, spots, x, y, shelf = 0.8, {}, 0, 0, 0; sheet = Image.new('RGBA', (128, 128)); elements = []
    bone = next(b for b in model.bones if b['name'] == 'mazo'); ax = bone['pivot'][0]
    flip = lambda p: [8 - (p[0] - ax) * k, 31.5 - (p[1] + 20.5) * k, 8 + p[2] * k]
    for c in bone['cubes']:
        a, b = flip(c['origin']), flip([o + q for o, q in zip(c['origin'], c['size'])]); faces = {}
        for face, uv in c['uv'].items():
            u, v = uv['uv']; w, h = (max(1, min(32, round(q / 2))) for q in uv['uv_size']); mat = (int(u) // 128, int(v) // 128); key = (mat, w, h)
            if key not in spots:                       # medio pixel por cada uno del jefe; las caras iguales comparten lugar
                if x + w > 128: x, y, shelf = 0, y + shelf, 0
                spots[key] = (x, y); sheet.paste(tex.crop((int(u), int(v), int(u) + w * 2, int(v) + h * 2)).resize((w, h), Image.NEAREST), (x, y)); x += w; shelf = max(shelf, h)
            sx, sy = spots[key]; assert sy + h <= 128, 'no entra en la textura'
            faces[{'up': 'down', 'down': 'up', 'east': 'west', 'west': 'east'}.get(face, face)] = {'uv': [q / 8 for q in (sx, sy, sx + w, sy + h)], 'texture': '#0'}
        e = {'from': [round(min(p, q), 3) for p, q in zip(a, b)], 'to': [round(max(p, q), 3) for p, q in zip(a, b)], 'faces': faces}
        if any(c.get('rotation', ())): e['rotation'] = {'origin': [round(q, 3) for q in flip(c['pivot'])], 'axis': 'z', 'angle': c['rotation'][2]}
        elements.append(e)
    sheet.save(os.path.join(A, 'textures/item/mazo_de_minos_held.png'))
    hand = lambda r, t, s: {'rotation': r, 'translation': t, 'scale': [s] * 3}
    dump('models/item/mazo_de_minos_held.json', {'credit': 'tools/hell_models/minos.py', 'textures': {'0': 'tcorigenes:item/mazo_de_minos_held', 'particle': 'tcorigenes:item/mazo_de_minos_held'}, 'elements': elements,
         'display': {'thirdperson_righthand': hand([0, 0, 0], [0, 8, 1], .62), 'thirdperson_lefthand': hand([0, 0, 0], [0, 8, 1], .62),
                     'firstperson_righthand': hand([-14, 0, -6], [2, 3, -2], .42), 'firstperson_lefthand': hand([-14, 0, 6], [2, 3, -2], .42)}})
    icon = {'parent': 'minecraft:item/generated', 'textures': {'layer0': 'tcorigenes:item/mazo_de_minos'}}
    dump('models/item/mazo_de_minos.json', {'loader': 'forge:separate_transforms', 'parent': 'minecraft:item/handheld', 'base': {'parent': 'tcorigenes:item/mazo_de_minos_held'}, 'perspectives': {p: icon for p in ('gui', 'ground', 'fixed')}})
    print('mazo en la mano:', len(elements), 'cubos')


if __name__ == '__main__':
    tex = use(*MATERIALS); model = boss()
    save('minos', model, tex, grounded(model, alive(animations(), 'animation.minos.quieto'), 'estatua', 'quieto', 'caminar', 'mazazo', 'barrido', 'sentencia', 'coletazo', 'pisoton', 'muerte', skip=HANDS), 48, 30)
    icon().save(os.path.join(A, 'textures/item/mazo_de_minos.png'))
    held(model, tex)
