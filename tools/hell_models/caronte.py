# Arma el modelo de Caronte sobre su barca y el de la Barca del jugador.
# Uso: python tools/hell_models/caronte.py
import math, os
from PIL import Image, ImageDraw
from taller import *


def hull(m, L, W, H, step, bow, stern, big):
    """Gondola de tablas: la proa mira al norte (-z). bow y stern: cuanto se levantan las puntas."""
    n = int(L / step)
    shape = lambda z: (W * (1 - abs(z / (L / 2)) ** 2.7) + 1.4, abs(z / (L / 2)) ** 3.2 * (bow if z < 0 else stern), H + 3 * abs(z / (L / 2)) ** 4)
    for i in range(n):
        z = -L / 2 + i * step; mid = z + step / 2; k = abs(mid / (L / 2))
        (h0, k0, _), (h1, k1, _), (half, keel, side) = shape(z), shape(z + step), shape(mid)
        pitch, yaw = math.degrees(math.atan2(k1 - k0, step)), math.degrees(math.atan2(h1 - h0, step)); long = math.hypot(step, max(abs(k1 - k0), abs(h1 - h0))) + 0.9
        m.cube(-half, keel, mid - long / 2, 2 * half, 2.4, long, 'wood', faces={'up': 'plank'}, rot=(pitch, 0, 0))
        for s in (-1, 1):                       # tablas inclinadas siguiendo la curva: sin escalones
            m.cube(s * half - 1.2, keel + 1, mid - long / 2, 2.4, side, long, 'wood', rot=(pitch, s * yaw, 0), pivot=(s * half, keel + 1, mid))
            m.cube(s * half - 1.9, keel + 1 + side, mid - long / 2, 3.8, 1.7, long, 'gold' if i % 5 == 0 else 'rim', rot=(pitch, s * yaw, 0), pivot=(s * half, keel + 1, mid))
        if i % 5 == 2 and k < (0.8 if big else 0.4):              # cuadernas
            for s in (-1, 1): m.cube(s * (half + 0.9) - 0.8, keel + 0.5, mid - 1, 1.6, side, 2, 'iron', rot=(pitch, s * yaw, 0))
            m.cube(-half + 2, keel + side * 0.55, z, 2 * half - 4, 1.6, 4 if big else 3, 'plank')
    for sign, rise, count in ((-1, bow, 8 if big else 3), (1, stern, 6)): # las puntas se enroscan hacia arriba (la del jugador, corta: no tiene que tapar la mira)
        y, z, a, size = rise + 3.0, sign * L / 2, 35.0, W * 0.34
        for j in range(count):
            seg = W * 0.36; dy, dz = seg * math.sin(math.radians(a)), sign * seg * math.cos(math.radians(a))
            m.cube(-size / 2, y + dy / 2 - size / 2, z + dz / 2 - seg * 0.62, size, size, seg * 1.24, 'wood' if j % 3 else 'gold', rot=(sign * a, 0, 0))
            y += dy; z += dz; a += (11 if big else 17) if sign < 0 else 21; size *= 0.93
        yield y, z


def eyes_on_bow(m, L, W, H, bow, s):
    k = 0.66; at = lambda k: (W * (1 - k ** 2.7) + 1.4, k ** 3.2 * bow)
    (half, keel), (h1, k1), run = at(k), at(k - 0.06), 0.06 * L / 2
    pitch, yaw = math.degrees(math.atan2(k1 - keel, run)), math.degrees(math.atan2(h1 - half, run))
    for side in (-1, 1):
        m.cube(side * (half + 1.5) - 0.6, keel + 2, -L / 2 * k - s / 2, 1.2, s, s, 'iron', faces={'west': 'eye', 'east': 'eye'}, rot=(pitch, side * yaw, 0))


def boss():
    m = Model(); m.bone('raiz')
    m.bone('barca', 'raiz', (0, 4, 0))
    ends = list(hull(m, 128, 17, 13, 5.12, 20, 13, True))
    eyes_on_bow(m, 128, 17, 13, 20, 12)
    y, z = ends[0]; skull(m, 0, y - 2.5, z - 1, 1.25, True)
    y, z = ends[1]; lantern(m, 0, y + 1, z - 5, 1.1)
    for i, (sx, sz) in enumerate([(-7, -34), (6, -27), (-6, -17), (7, -8), (-7, 0)]): # las almas que lleva
        h = 12 + i % 3 * 2
        m.cube(sx - 4, 3, sz - 3, 8, h, 6, 'soul', rot=(9, 0, 0)); m.cube(sx - 3, 2 + h, sz - 5.5, 6, 6, 6, 'soul', faces={'north': 'skull'}, rot=(16, 0, 0))
    for k, z in enumerate((-22, -2, 44)):
        for s in (-1, 1):
            half = 17 * (1 - abs(z / 64) ** 2.7) + 1.4; keel = abs(z / 64) ** 3.2 * (20 if z < 0 else 13)
            m.cube(s * (half + 1.6) - 0.6, keel + 8, z - 0.6, 1.2, 6, 1.2, 'iron'); m.cube(s * (half + 2.6) - 1.8, keel + 3, z - 2, 3.6, 4.6, 4, 'bone', faces={'west': 'skull', 'east': 'skull'})
    ferryman(m, 26)
    return m


def ferryman(m, c):
    """Caronte segun los clasicos: el viejo desnudo y revuelto de Dore, las piernas plantadas y las garras de Miguel Angel, los ojos de fuego y la capa
    atada al hombro de Virgilio, y la piel gris, la nariz, los colmillos, la serpiente y el mazo del Charun etrusco. c: donde esta parado."""
    def flesh(*a, **k):
        k.setdefault('faces', {}); k['faces'] = {'down': 'skin_d', 'south': 'skin_d', **k['faces']}; m.cube(*a, 'skin', **k)
    m.bone('caronte', 'raiz', (0, 4, c))
    for side, name in ((-1, 'der'), (1, 'izq')):         # piernas abiertas y plantadas
        x = side * 6; f = -3.5 * side
        m.bone('pierna_' + name, 'caronte', (x, 28, c), (-14 * side, 0, side * -13))
        flesh(x - 4.4, 15, c - 4.8, 8.8, 14, 9.6); flesh(x - 3.4, 17, c - 5.6, 6.8, 9, 2)
        m.bone('canilla_' + name, 'pierna_' + name, (x, 15.5, c), (14 * side + 7, 0, side * 8))
        flesh(x - 3.2, 4, c - 3.2, 6.4, 13, 6.8); m.cube(x - 3.6, 13.4, c - 4.8, 7.2, 4.4, 3, 'bone'); flesh(x - 2.6, 7, c + 2.4, 5.2, 8, 2.4)
        m.cube(x - 3.7, 5, c - 3.8, 7.4, 2.2, 8, 'iron')
        flesh(x - 3.8, 2.2, c - 8, 7.6, 3, 11.4)
        for t in (-1, 0, 1): m.cube(x + t * 2.6 - 0.8, 2, c - 11, 1.6, 1.8, 4, 'bone', rot=(-14, t * 9, 0))
    m.bone('cintura', 'caronte', (0, 28, c))
    m.cube(-8.4, 25, c - 5.6, 16.8, 6, 11.2, 'cloak'); m.cube(-8.9, 29.4, c - 6, 17.8, 2.2, 12, 'iron')
    for i in range(5): m.cube(-7.6 + i * 3.3, 26.4, c - 6.7, 2.9, 2.9, 0.7, 'coin', rot=(0, 0, 13 * (i - 2)))
    m.bone('faldon', 'cintura', (0, 27, c - 5))
    m.cube(-5.4, 7, c - 6.6, 10.8, 20, 0.5, 'cloak_rag', faces=THIN); m.cube(-7.8, 11, c - 6, 6, 16, 0.5, 'cloak_rag', faces=THIN, rot=(0, 14, 5)); m.cube(2, 10, c - 6.2, 6, 17, 0.5, 'cloak_rag', faces=THIN, rot=(0, -14, -5))
    m.cube(-7.6, 6, c + 5.8, 15.2, 21, 0.5, 'cloak_rag', faces=THIN)
    # torso: encorvado, puro hueso y tendon
    m.bone('torso', 'caronte', (0, 30, c), (17, 0, 0))
    flesh(-6.4, 30, c - 4.4, 12.8, 9, 8.8); flesh(-5.4, 31, c - 5.1, 4.8, 7, 1.4); flesh(0.6, 31, c - 5.1, 4.8, 7, 1.4)
    flesh(-10.5, 38, c - 6.2, 21, 14, 12.4); flesh(-13, 48, c - 5.4, 26, 6.4, 11)
    flesh(-10, 45, c - 7.6, 9.4, 6, 2.4, rot=(6, 0, 3))
    for k in range(5):                                   # costillas marcadas
        y = 37.6 + k * 2.3; w = 7.4 + k * 0.5
        m.cube(-10.9, y, c - 6.9 + 0.12 * k, w, 1.15, 1.6, 'bone' if k % 2 else 'skin', rot=(0, 0, -9)); m.cube(-11.2, y + 1.2, c - 5.4, 1.4, 1.15, 10.6, 'skin_d', rot=(12, 0, 0)); m.cube(9.8, y + 1.2, c - 5.4, 1.4, 1.15, 10.6, 'skin_d', rot=(12, 0, 0))
    m.cube(0.6, 38.4, c - 6.8, 10.2, 11.6, 1.6, 'wound')  # el pecho abierto donde le metieron el ojo de Deiros
    m.cube(1.6, 39.6, c - 8.3, 8.2, 8.6, 2.6, 'wound', faces={'north': 'eye'})
    for a, b in ((0.2, 49.2), (9.4, 48.4), (0.4, 37.4), (9.2, 38)): m.cube(a, b, c - 8.4, 1.5, 3.2, 2.2, 'bone', rot=(0, 0, 25 if a > 5 else -25))
    for k in range(7): m.cube(-1.5, 31.5 + k * 3.1, c + 4 + min(2.4, k * 0.7), 3, 2.1, 3.4, 'bone', rot=(-16, 0, 0)) # espinazo
    m.cube(-12.6, 52.6, c - 6.4, 11, 1.7, 2, 'bone', rot=(0, 0, 7)); m.cube(1.6, 52.6, c - 6.4, 11, 1.7, 2, 'bone', rot=(0, 0, -7))
    # collar de obolos
    for i in range(9):
        t = (i - 4) / 4; m.cube(t * 9.6 - 1.7, 47.6 + 4.6 * t * t - 1.7, c - 8.5 + 1.1 * t * t, 3.4, 3.4, 0.7, 'coin', rot=(-6, -t * 22, t * 34))
    # capa mugrienta atada en el hombro derecho
    m.cube(-15.6, 48.8, c - 7.2, 14, 7, 14.6, 'cloak', rot=(0, 0, 9)); m.cube(-15.2, 45, c - 7.8, 5, 6, 15.6, 'cloak', rot=(0, 0, 9)); m.cube(-10.4, 50.4, c - 9, 4.4, 4.4, 2, 'coin', rot=(8, 0, 12))
    m.cube(-9, 38, c - 7.6, 5.4, 14, 1, 'cloak_rag', rot=(4, 0, -30), faces=THIN)
    m.bone('capa', 'torso', (-2, 53, c + 8.4), (4, 0, 0))
    m.cube(-14, 32, c + 9.4, 25, 21.6, 1, 'cloak'); m.cube(-14.6, 34, c + 10.6, 13, 19, 1, 'cloak', rot=(0, 6, 3)); m.cube(-13, 49, c + 6, 23, 5, 4.6, 'cloak')
    m.bone('capa_baja', 'capa', (-2, 33, c + 10), (7, 0, 0))
    m.cube(-15.4, 4, c + 9.8, 14, 29.4, 0.6, 'cloak_rag', faces=THIN); m.cube(-2, 6, c + 10.2, 14, 27.4, 0.6, 'cloak_rag', faces=THIN); m.cube(-9, 1, c + 11, 14, 32, 0.6, 'cloak_rag', faces=THIN)
    # ---- cabeza
    m.bone('cabeza', 'torso', (0, 53, c - 3), (-15, 0, 0))
    z = c - 11
    flesh(-3.2, 50.6, c - 6.4, 6.4, 6, 6.6); flesh(-5.6, 56, z, 11.2, 11, 11.6); flesh(-4.6, 65.6, z + 1, 9.2, 2.6, 9.4)
    m.cube(-5, 58.4, z - 0.5, 4.3, 3.8, 1, 'black'); m.cube(0.7, 58.4, z - 0.5, 4.3, 3.8, 1, 'black') # cuencas
    for s in (-1, 1):
        m.cube(s * 2.85 - 1.2, 59.1, z - 1, 2.4, 2.4, 1, 'ember'); m.cube(s * 2.7 - 0.28, 59.2, z - 1.2, 0.56, 1.8, 0.5, 'black'); m.cube(s * 2.85 - 0.7, 61, z - 1.3, 1.4, 4.4, 0.3, 'ember', rot=(-12, 0, -s * 24), faces=THIN) # ojos de fuego
        flesh(s * 3.1 - 3.1, 61, z - 2.1, 6.2, 2.4, 3.2, rot=(0, 0, -s * 17)); flesh(s * 4.5 - 1.5, 55.6, z - 1, 3, 2.6, 4, rot=(0, 0, -s * 14))
        m.cube(s * 3.4 - 3, 63, z - 2.5, 6, 2.6, 0.6, 'mane', rot=(-20, 0, -s * 22), faces=THIN)
        flesh(s * 6.6 - 0.9, 58.6, z + 4.6, 1.8, 4.4, 3.4, rot=(0, s * 24, -s * 12)); flesh(s * 8 - 0.7, 61.6, z + 6, 1.4, 5, 2, rot=(18, 0, -s * 32)) # orejas en punta
    flesh(-1.3, 57, z - 2.4, 2.6, 5.4, 2.8, rot=(-10, 0, 0)); flesh(-1.6, 55.2, z - 3.6, 3.2, 3.2, 3.2, rot=(24, 0, 0)) # nariz ganchuda
    m.cube(-4, 53.4, z - 0.6, 8, 1.7, 1.4, 'bone')
    m.bone('mandibula', 'cabeza', (0, 55.4, z + 7), (9, 0, 0))
    flesh(-4.7, 50.8, z - 0.2, 9.4, 3, 8.6); m.cube(-3.8, 53, z - 0.3, 7.6, 1.4, 1, 'bone')
    for s in (-1, 1): m.cube(s * 3.7 - 0.7, 52.8, z - 1, 1.4, 4.2, 1.4, 'bone', rot=(-6, 0, -s * 9))                 # colmillos
    m.cube(-1.9, 52, z - 1.2, 3.8, 3.8, 0.6, 'coin', rot=(-14, 0, 8))                                              # el obolo entre los dientes
    m.bone('barba', 'mandibula', (0, 52, z + 1), (-6, 0, 0))
    m.cube(-5.4, 41, z - 1.4, 10.8, 12, 0.6, 'mane', faces=THIN); m.cube(-4.8, 44, z - 0.2, 9.6, 9, 3.4, 'mane', faces={'up': None, 'down': None}); m.cube(-6.6, 43, z + 0.8, 0.6, 11, 7, 'mane', faces={'up': None, 'down': None, 'north': None, 'south': None}, rot=(0, 0, -7)); m.cube(6, 43, z + 0.8, 0.6, 11, 7, 'mane', faces={'up': None, 'down': None, 'north': None, 'south': None}, rot=(0, 0, 7))
    m.bone('barba_punta', 'barba', (0, 43, z + 0.6), (-8, 0, 0))
    m.cube(-4.2, 27, z - 1, 8.4, 17, 0.6, 'mane', faces=THIN); m.cube(-3.2, 24, z + 0.6, 6.4, 20, 0.6, 'mane', faces=THIN, rot=(4, 14, 3)); m.cube(-3, 30, z + 1.4, 6, 14, 0.6, 'mane', faces=THIN, rot=(4, -20, -4))
    m.bone('melena', 'cabeza', (0, 65, z + 5))
    for i, (x, y, zz, w, h, rx, ry, rz) in enumerate(((-6.4, 52, z + 11.4, 12.8, 16, -16, 0, 0), (-7.4, 50, z + 10, 9, 18, -24, 22, 12), (-1.6, 50, z + 10, 9, 18, -24, -22, -12), (-5, 47, z + 13, 10, 20, -34, 0, 4))):
        m.cube(x, y, zz, w, h, 0.6, 'mane', faces=THIN, rot=(rx, ry, rz), pivot=(x + w / 2, y + h, zz))
    for s in (-1, 1):
        side = {'up': None, 'down': None, 'north': None, 'south': None}
        m.cube(s * 5.9 - 0.3, 52, z + 1.4, 0.6, 15, 9.6, 'mane', faces=side, rot=(0, 0, s * 13), pivot=(s * 5.9, 67, z + 6)); m.cube(s * 6.2 - 0.3, 50, z + 5, 0.6, 17, 8, 'mane', faces=side, rot=(0, s * 10, s * 30), pivot=(s * 6.2, 67, z + 9))
        m.cube(s * 4.4 - 3, 62, z + 0.4, 6, 7, 0.6, 'mane', faces=THIN, rot=(-8, s * 20, s * 38), pivot=(s * 3, 68.4, z + 1))
    m.cube(-5.2, 67.6, z + 0.8, 10.4, 1.6, 10.4, 'mane', faces={'up': 'hair', 'down': None}); m.cube(-4, 66, z + 3, 8, 6, 0.6, 'mane', faces=THIN, rot=(-150, 0, 0)); m.cube(-5, 66, z + 7, 9, 7, 0.6, 'mane', faces=THIN, rot=(-140, 0, 9))
    # ---- brazos largos; el derecho lleva el remo-mazo y el izquierdo el farol y la serpiente
    def arm(name, s, rest, bend):
        x = s * 15
        m.bone('brazo_' + name, 'torso', (s * 13, 51, c), rest)
        flesh(x - 4.4, 46, c - 4.8, 8.8, 9, 9.6); flesh(x - 3.4, 34, c - 3.8, 6.8, 14, 7.6); flesh(x - 2.6, 37, c - 4.8, 5.2, 8, 2)
        m.bone('antebrazo_' + name, 'brazo_' + name, (x, 34.4, c), bend)
        m.cube(x - 2.4, 32.4, c + 2, 4.8, 4.4, 2.8, 'bone'); flesh(x - 3.1, 20, c - 3.4, 6.2, 15, 6.8); m.cube(x - 3.6, 20.6, c - 3.9, 7.2, 3, 7.8, 'iron'); m.cube(x - 3.6, 29, c - 3.9, 7.2, 1.6, 7.8, 'iron')
        flesh(x - 3.3, 15, c - 3.6, 6.6, 5.6, 7.2)
        for t in range(4): m.cube(x - s * 4 - 0.9, 13.6, c - 3.4 + t * 1.85, 3, 3.4, 1.5, 'skin_d', rot=(0, 0, s * 18)); m.cube(x - s * 5.2 - 0.6, 12.4, c - 3.1 + t * 1.85, 1.3, 2.6, 1, 'bone', rot=(0, 0, s * 30))
        return x
    x = arm('der', -1, (-32, 0, 20), (-26, 0, -4))
    m.bone('remo', 'antebrazo_der', (x, 17.4, c), (42, 0, -14))
    m.cube(x - 1.5, -44, c - 1.5, 3, 112, 3, 'plank')
    for y in (10, 24, 40): m.cube(x - 2.1, y, c - 2.1, 4.2, 2.4, 4.2, 'iron')
    m.cube(x - 8.4, 63, c - 4.4, 16.8, 9, 8.8, 'iron'); m.cube(x - 10.4, 62, c - 5.2, 3, 11, 10.4, 'gold'); m.cube(x + 7.4, 62, c - 5.2, 3, 11, 10.4, 'gold'); m.cube(x - 3, 72, c - 3, 6, 2.4, 6, 'gold') # el mazo del Charun
    m.cube(x - 6.8, -62, c - 1, 13.6, 25, 2, 'wood'); m.cube(x - 5, -38, c - 1.2, 10, 4, 2.4, 'wood'); m.cube(x - 7.4, -64, c - 1.5, 14.8, 3, 3, 'iron'); m.cube(x - 7.6, -56, c - 1.5, 1.6, 18, 3, 'iron'); m.cube(x + 6, -56, c - 1.5, 1.6, 18, 3, 'iron')
    x = arm('izq', 1, (-46, 0, -16), (-38, 0, 6))
    for i in range(26):                                  # la serpiente enroscada
        a = i * 0.5; y = 19.5 + i * 0.86; r = 4.9 + (0.7 if y > 33 else 0); w = 1.8 + 1.5 * min(1, i / 8)
        m.cube(x + r * math.cos(a) - w / 2, y, c + r * math.sin(a) - 1.7, w, w * 0.9, 3.4, 'scale', rot=(-9, -math.degrees(a), 0))
    a = 13.2; hx, hz = x + 6.4 * math.cos(a), c + 6.4 * math.sin(a)
    m.cube(hx - 2.2, 42, hz - 5, 4.4, 2.6, 6, 'scale', rot=(-14, 0, 0)); m.cube(hx - 1.7, 40.8, hz - 4.6, 3.4, 1.2, 5, 'scale', rot=(10, 0, 0))
    for e in (-1, 1): m.cube(hx + e * 1.5 - 0.45, 43.6, hz - 4.6, 0.9, 1, 0.8, 'ember'); m.cube(hx + e * 1.2 - 0.25, 41, hz - 4.9, 0.5, 1.6, 0.5, 'bone')
    m.bone('farol', 'antebrazo_izq', (x, 15, c), (67, 0, 10)); lantern(m, x, 14.6, c, 1.35)


def boat():
    m = Model(); m.bone('barca', None, (0, 2, 0))
    ends = list(hull(m, 42, 10.5, 6, 3, 7, 4.5, False))
    eyes_on_bow(m, 42, 10.5, 6, 7, 5)
    y, z = ends[0]; skull(m, 0, y - 1.2, z - 0.5, 0.55, True)
    m.bone('farol', 'barca', (0, ends[1][0], ends[1][1] - 2)); lantern(m, 0, ends[1][0] + 0.5, ends[1][1] - 2, 0.6)
    for name, s in (('remo_izq', 1), ('remo_der', -1)):
        m.bone(name, 'barca', (s * 10.5, 8, 2)); m.cube(s * 10.5 - 0.7 if s > 0 else s * 10.5 - 15.3, 7.4, 1.3, 16, 1.4, 1.4, 'plank', rot=(0, 0, s * 28), pivot=(s * 10.5, 8, 2))
        m.cube(s * 24 - 4, 0.4, -0.5, 8, 0.9, 5, 'wood', rot=(0, 0, s * 28))
    return m


def animations():
    # los angulos se suman a la pose del modelo
    # todo dura lo mismo que la animacion (o la mitad) para que al repetirse no salte
    sway = lambda L, k=1.0: dict(faldon={'rotation': wave(L, x=5 * k, z=2, phase=.3)}, capa={'rotation': wave(L, x=4 * k, base=(3 * k, 0, 0))}, capa_baja={'rotation': wave(L, x=8 * k, z=2, phase=-.15, base=(5 * k, 0, 0))},
                                 barba={'rotation': wave(L, x=3, z=3)}, barba_punta={'rotation': wave(L, x=6, z=5, phase=-.15)}, melena={'rotation': wave(L, x=3, z=2, phase=.1)},
                                 farol={'rotation': wave(L, x=10, z=8, phase=.4)}, mandibula={'rotation': wave(L, x=2.5, base=(2.5, 0, 0))}, cabeza={'rotation': wave(L, x=2, y=4, phase=.2)})
    still = lambda x, y, z, t: {'rotation': keys((0, x, y, z), (t, x, y, z))}
    return {
        # empuja el remo como en el grabado de Dore: se vuelca entero sobre el palo
        'animation.caronte.navegar': anim(4, True, raiz={'rotation': wave(4, x=1.2, z=2, phase=.2), 'position': wave(4, y=1.2)}, torso={'rotation': wave(4, x=9, y=7, z=3, base=(5, 0, 0))},
                                          brazo_der={'rotation': wave(4, x=20, z=5, phase=.08)}, antebrazo_der={'rotation': wave(4, x=14, phase=-.1, base=(-6, 0, 0))}, remo={'rotation': wave(4, x=-16, z=-4, phase=.05)},
                                          pierna_der={'rotation': wave(4, x=3)}, pierna_izq={'rotation': wave(4, x=-3)}, **sway(4)),
        'animation.caronte.flotar': anim(3, True, raiz={'position': wave(3, y=2.5)}, torso={'rotation': wave(3, x=4, z=2, base=(4, 0, 0))}, brazo_der={'rotation': wave(3, x=6, z=4, base=(-10, 0, 8))}, brazo_izq={'rotation': wave(3, x=5, phase=.2, base=(-14, 0, -6))},
                                         pierna_der={'rotation': wave(3, x=5, base=(-22, 0, 0))}, pierna_izq={'rotation': wave(3, x=5, phase=.2, base=(-6, 0, 0))}, canilla_der={'rotation': wave(3, x=5, base=(26, 0, 0))}, canilla_izq={'rotation': wave(3, x=5, phase=.2, base=(18, 0, 0))}, **sway(3, 1.6)),
        # remo en alto sobre el hombro, como el de Miguel Angel
        'animation.caronte.embestir': anim(1, True, **{**sway(1, 3), **dict(raiz={'rotation': wave(1, x=1, z=1.8, base=(-4, 0, 0))}, torso=still(16, -14, 0, 1), brazo_der=still(-112, 0, -14, 1), antebrazo_der=still(-34, 0, 0, 1), remo=still(36, 0, 16, 1),
                                           brazo_izq=still(-30, 0, -20, 1), mandibula=still(26, 0, 0, 1), cabeza=still(-14, 10, 0, 1))}),
        'animation.caronte.varado': anim(2, True, **{**sway(2), **dict(raiz={'rotation': wave(2, x=0.6, z=1, base=(3, 0, 9))}, torso={'rotation': wave(2, x=5, y=9, base=(26, 0, -8))}, brazo_der=still(34, 0, 16, 2), antebrazo_der=still(-30, 0, 0, 2), remo=still(30, 0, 30, 2),
                                         brazo_izq={'rotation': wave(2, x=6, base=(44, 0, 6))}, cabeza={'rotation': wave(2, y=16, base=(20, 0, 0))}, canilla_der=still(24, 0, 0, 2), pierna_der=still(-26, 0, 0, 2))}),
        'animation.caronte.remazo': anim(1.3, False, torso={'rotation': keys((0, 0, 0, 0), (.45, -10, 58, 0), (.7, 22, -62, 0), (.85, 20, -66, 0), (1.3, 0, 0, 0))}, brazo_der={'rotation': keys((0, 0, 0, 0), (.45, -64, 0, 52), (.7, -58, 0, -24), (1.3, 0, 0, 0))},
                                         antebrazo_der={'rotation': keys((0, 0, 0, 0), (.45, -40, 0, 0), (.7, 18, 0, 0), (1.3, 0, 0, 0))}, remo={'rotation': keys((0, 0, 0, 0), (.45, 70, 0, 0), (.7, -34, 0, 0), (1.3, 0, 0, 0))}, mandibula={'rotation': keys((0, 0, 0, 0), (.45, 24, 0, 0), (.9, 24, 0, 0), (1.3, 0, 0, 0))}),
        'animation.caronte.almas': anim(1.5, False, torso={'rotation': keys((0, 0, 0, 0), (.6, -18, -20, 0), (1.1, -14, -20, 0), (1.5, 0, 0, 0))}, brazo_izq={'rotation': keys((0, 0, 0, 0), (.5, -88, 0, -10), (1.1, -88, 0, -10), (1.5, 0, 0, 0))},
                                        antebrazo_izq={'rotation': keys((0, 0, 0, 0), (.5, 26, 0, 0), (1.1, 26, 0, 0), (1.5, 0, 0, 0))}, farol={'rotation': keys((0, 0, 0, 0), (.5, 64, 0, 0), (1.1, 64, 0, 0), (1.5, 0, 0, 0))}, mandibula={'rotation': keys((0, 0, 0, 0), (.5, 30, 0, 0), (1.1, 30, 0, 0), (1.5, 0, 0, 0))}),
        'animation.caronte.marea': anim(1.6, False, torso={'rotation': keys((0, 0, 0, 0), (.7, -30, 0, 0), (.9, 34, 0, 0), (1.1, 34, 0, 0), (1.6, 0, 0, 0))}, brazo_der={'rotation': keys((0, 0, 0, 0), (.7, -150, 0, -10), (.9, -22, 0, -10), (1.6, 0, 0, 0))},
                                        antebrazo_der={'rotation': keys((0, 0, 0, 0), (.7, -20, 0, 0), (.9, 20, 0, 0), (1.6, 0, 0, 0))}, remo={'rotation': keys((0, 0, 0, 0), (.7, 10, 0, 0), (.9, -30, 0, 0), (1.6, 0, 0, 0))}, mandibula={'rotation': keys((0, 0, 0, 0), (.7, 32, 0, 0), (1.1, 32, 0, 0), (1.6, 0, 0, 0))}),
        'animation.caronte.muerte': anim(4, 'hold_on_last_frame', raiz={'position': keys((0, 0, 0, 0), (1, 0, 4, 0), (4, 0, -84, 0)), 'rotation': keys((0, 0, 0, 0), (1, -10, 0, 0), (4, 20, 0, 14))}, torso={'rotation': keys((0, 0, 0, 0), (1, -34, 0, 0), (4, -20, 0, 0))},
                                         brazo_izq={'rotation': keys((0, 0, 0, 0), (1.5, -120, 0, 0), (4, -128, 0, 0))}, antebrazo_izq={'rotation': keys((0, 0, 0, 0), (1.5, 24, 0, 0), (4, 30, 0, 0))}, farol={'rotation': keys((0, 0, 0, 0), (1.5, 90, 0, 0), (4, 90, 0, 0))},
                                         brazo_der={'rotation': keys((0, 0, 0, 0), (1.5, -60, 0, 40), (4, -90, 0, 50))}, mandibula={'rotation': keys((0, 0, 0, 0), (.8, 36, 0, 0), (4, 36, 0, 0))}),
        'animation.barca.flotar': anim(4, True, barca={'rotation': wave(4, x=1.2, z=1.8), 'position': wave(4, y=.4)}, farol={'rotation': wave(2.5, x=9, z=7)}),
        'animation.barca.remar': anim(1.2, True, barca={'rotation': wave(1.2, x=1.4, z=.8), 'position': wave(1.2, y=.3)}, farol={'rotation': wave(1.2, x=12, z=5)},
                                      remo_izq={'rotation': wave(1.2, y=30, z=12)}, remo_der={'rotation': wave(1.2, y=-30, z=-12)}),
    }


def icon():
    im = Image.new('RGBA', (32, 32)); d = ImageDraw.Draw(im)
    d.polygon([(3, 14), (6, 22), (11, 25), (22, 25), (27, 21), (29, 15), (24, 18), (9, 18)], fill=(58, 40, 38, 255), outline=(22, 14, 16, 255))
    d.line([(3, 14), (8, 18), (24, 18), (29, 14)], fill=(214, 164, 64, 255), width=1); d.line([(8, 21), (24, 21)], fill=(38, 26, 26, 255))
    d.line([(3, 14), (2, 9), (4, 6)], fill=(58, 40, 38, 255), width=2); d.rectangle([3, 3, 7, 7], fill=(214, 202, 170, 255), outline=(60, 50, 44, 255)); d.point([(4, 5), (6, 5)], fill=(120, 236, 232, 255))
    d.line([(29, 14), (29, 7), (25, 6)], fill=(70, 70, 78, 255)); d.rectangle([23, 7, 26, 11], fill=(120, 236, 232, 255), outline=(50, 50, 58, 255))
    d.ellipse([8, 19, 13, 23], fill=(226, 214, 196, 255), outline=(120, 18, 22, 255)); d.point([(10, 21), (11, 21)], fill=(220, 110, 10, 255))
    d.line([(17, 3), (13, 22)], fill=(110, 74, 54, 255)); d.line([(12, 22), (10, 29)], fill=(140, 100, 70, 255), width=2)
    for i in range(3, 30, 5): d.line([(i, 28), (i + 2, 28)], fill=(255, 122, 28, 255))
    return im


if __name__ == '__main__':
    tex = use('wood', 'rim', 'cloth', 'dark', 'bone', 'iron', 'gold', 'glow', 'eye', 'skull', 'rag', 'soul', 'hair', 'flesh', 'plank', 'black',
              'skin', 'skin_d', 'cloak', 'cloak_rag', 'coin', 'ember', 'scale', 'wound', 'mane')
    big, small = boss(), boat()
    save('caronte', big, tex, animations(), 40, 20); dump('geo/barca_de_caronte.geo.json', small.geo('barca_de_caronte', 5, 3))
    icon().save(os.path.join(A, 'textures/item/barca_de_caronte.png'))
