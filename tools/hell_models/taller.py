# El taller de los jefes del Infierno: materiales pintados, cubos, animaciones y guardado en el formato de GeckoLib.
# Cada jefe tiene su archivo (caronte.py, cerbero.py...): se corre con python y escribe directo en los recursos del mod.
import json, math, os, random
from PIL import Image, ImageDraw

A = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..', 'src', 'main', 'resources', 'assets', 'tcorigenes')
T = 128                            # lado de cada material en la textura
D = 2                              # pixeles de textura por unidad de modelo
MATS, N = [], 0                    # materiales del jefe que se esta armando y cuantos entran por fila (ver use)
rnd = random.Random(7)
WHOLE = ('eye', 'skull', 'coin', 'fury', 'law', 'feather', 'feather_d')   # se dibujan enteros en la cara, sin recortar
SOFT = ('rag', 'hair', 'cloak_rag', 'mane', 'fur_rag', 'purple_rag', 'drape_rag', 'membrane')                       # se deshilachan abajo: usan todo el alto
GLOW = ('glow', 'ember', 'holy')           # brillan en la oscuridad (del ojo brilla solo el iris)
THIN = {'up': None, 'down': None, 'east': None, 'west': None}     # trapos y pelo: solo adelante y atras


def painters():
    P = {}

    def fill(name, f):
        P[name] = f

    grid = [[rnd.random() for _ in range(T + 1)] for _ in range(T + 1)]

    def n(x, y, s):                # ruido suave
        x, y = x / s, y / s; a, b = int(x), int(y); u, v = x - a, y - b
        g = lambda i, j: grid[(b + j) % T][(a + i) % T]
        return (g(0, 0) * (1 - u) + g(1, 0) * u) * (1 - v) + (g(0, 1) * (1 - u) + g(1, 1) * u) * v

    q = lambda v, k: math.floor(v * k) / k

    def boards(base, gap):
        def f(x, y):
            row = y // gap; seam = y % gap == 0 or (x + row * 37) % 61 == 0
            k = 0.72 + 0.4 * q(n(x / 6 + row * 9, y * 3, 3), 4) + 0.1 * (y % gap == 1)
            return [0.45 * v if seam else v * k for v in base]
        return f
    fill('wood', boards((52, 36, 34), 10)); fill('plank', boards((78, 50, 42), 12))
    fill('rim', lambda x, y: [v * (0.7 + 0.45 * q(n(x, y, 5), 4)) for v in (188, 176, 146)])

    def cloth(base):
        def f(x, y):
            fold = 0.5 + 0.5 * math.sin(x / 5.5 + 2.2 * n(x, y, 24))
            return [v * (0.55 + 0.55 * q(fold, 5) + 0.18 * n(x, y, 2)) for v in base]
        return f
    fill('cloth', cloth((50, 44, 58))); fill('dark', cloth((24, 21, 29))); fill('black', lambda x, y: (6, 5, 8))
    fill('bone', lambda x, y: [v * (0.35 if abs(n(x, y, 13) - 0.5) < 0.018 else 0.78 + 0.3 * q(n(x, y, 7), 4)) for v in (206, 194, 162)])
    fill('iron', lambda x, y: [v * (0.6 + 0.6 * q(n(x, y, 4), 4)) for v in (72, 72, 80)])
    fill('gold', lambda x, y: [v * (0.62 + 0.55 * q(n(x, y, 6), 4)) for v in (206, 156, 58)])
    fill('glow', lambda x, y: [v * (0.82 + 0.28 * q(n(x, y, 9), 4)) for v in (120, 236, 232)])
    fill('soul', lambda x, y: [v * (0.6 + 0.5 * q(n(x, y, 8), 5)) for v in (92, 108, 112)])
    fill('flesh', lambda x, y: [v * (0.6 + 0.6 * q(n(x, y, 6), 4)) for v in (134, 26, 28)])

    def skin(k0):                  # piel de muerto: gris azulada, con venas, arrugas y manchas
        def f(x, y):
            k = k0 * (0.72 + 0.30 * q(n(x, y, 11), 5) + 0.10 * n(x, y, 2)); c = (118, 136, 140)
            if abs(n(x, y, 17) - 0.5) < 0.016: return [v * k * 0.62 for v in (92, 96, 128)]
            if abs(n(y, x * 2, 9) - 0.5) < 0.02 and n(x, y, 30) > 0.45: return [v * k * 0.66 for v in c]
            return [v * k for v in ((112, 118, 132) if n(x + 40, y, 22) > 0.74 else c)]
        return f
    fill('skin', skin(1.12)); fill('skin_d', skin(0.72))
    fill('wound', lambda x, y: [v * (0.55 + 0.7 * q(n(x, y, 5), 4)) for v in ((120, 24, 26) if n(x, y, 12) > 0.35 else (70, 52, 60))])
    fill('cloak', cloth((92, 38, 32)))

    def cloak_rag(x, y):
        strip = x // 11; end = 74 + 52 * grid[9][strip] - 4 * abs(x % 11 - 5); c = cloth((86, 35, 30))(x, y)
        hole = n(x, y, 9) > 0.86 and y > 24
        return c + [0] if y > end or hole or (x % 11 == 0 and y > 52) else c
    fill('cloak_rag', cloak_rag)

    def coin(x, y):                # el obolo: un perfil gastado adentro de un aro
        u, v = (x - 63.5) / 63.5, (y - 63.5) / 63.5; r = math.hypot(u, v)
        if r > 0.98: return (0, 0, 0, 0)
        k = 0.7 + 0.4 * q(n(x, y, 8), 4) + (0.25 if u + v < -0.5 else 0); head = math.hypot((u + .05) / .42, (v + .12) / .5) < 1 or (abs(u) < .24 and .2 < v < .72)
        return [c * k * (0.55 if 0.76 < r < 0.86 else 1.18 if head else 0.86) for c in (212, 160, 62)]
    fill('coin', coin)
    fill('ember', lambda x, y: [min(255, v * (0.8 + 0.4 * q(n(x, y, 10), 4))) for v in ((255, 196, 60) if n(x, y, 16) > 0.5 else (255, 120, 24))])
    fill('scale', lambda x, y: [v * (0.55 if (x + (y // 6 % 2) * 4) % 8 == 0 or y % 6 == 0 else 0.85 + 0.35 * n(x, y, 9)) for v in (54, 72, 52)])

    def mane(x, y):                # melena y barba blancas
        lock = x // 7; end = 66 + 60 * grid[12][lock] - 5 * abs(x % 7 - 3); k = 0.56 + 0.34 * grid[13][x // 2 % T] + 0.22 * (1 - y / T)
        return [v * k for v in (214, 210, 200)] + [0 if y > end or x % 7 == 0 and y > 40 else 255]
    fill('mane', mane)

    def rag(x, y):
        strip = x // 9; end = 70 + 52 * grid[3][strip] - 5 * abs(x % 9 - 4)
        c = cloth((44, 38, 50))(x, y)
        return c + [0] if y > end or (x % 9 == 0 and y > 40) else c
    fill('rag', rag)

    def hair(x, y):
        end = 60 + 66 * grid[5][x // 4]
        return [v * (0.6 + 0.5 * grid[6][x // 2]) for v in (170, 168, 172)] + [0 if y > end or x % 4 == 0 and y > 24 else 255]
    fill('hair', hair)

    def eye(x, y):
        u, v = (x - 63.5) / 63.5, (y - 63.5) / 63.5; r = math.hypot(u, v); lid = abs(v) - 0.72 * (1 - u * u)
        if lid > 0: return [v2 * (0.6 + 0.5 * n(x, y, 6)) for v2 in (120, 18, 22)]
        if r < 0.40:
            if abs(u) < 0.09 * (1.1 - abs(v) * 2): return (8, 4, 4)
            return [c * (0.75 + 0.35 * q(abs(math.sin(math.atan2(v, u) * 9)), 3)) for c in ((255, 150, 24) if r < 0.3 else (190, 74, 12))]
        vein = abs(math.sin(math.atan2(v, u) * 6 + 3 * n(x, y, 12))) < 0.12
        return (188, 60, 52) if vein else (226, 214, 196)
    fill('eye', eye)

    def skull(x, y):               # la cara: cuencas, nariz y dientes
        u, v = (x - 63.5) / 63.5, y / 127
        base = [c * (0.74 + 0.32 * q(n(x, y, 7), 4)) for c in (214, 202, 170)]
        for s in (-1, 1):
            e = math.hypot((u - s * 0.42) / 0.30, (v - 0.40) / 0.17)
            if e < 1: return (10, 7, 10) if e < 0.86 else [c * 0.45 for c in base]
        if abs(u) < 0.13 * (v - 0.50) / 0.14 and 0.50 < v < 0.64: return (14, 10, 12)
        if 0.74 < v < 0.94: return (20, 14, 14) if x % 14 < 2 or abs(v - 0.84) < 0.012 else [c * 1.05 for c in base]
        if v < 0.25 and abs(u + 0.3 + 0.35 * v + 0.1 * n(x, y, 6)) < 0.03: return [c * 0.4 for c in base]
        return base
    fill('skull', skull)
    # ---- Cerbero
    def fur(base, burn):           # pelo corto quemado: mechones para abajo y grietas de brasa donde se quemo mas
        def f(x, y):
            tuft = grid[21][(x // 2 + (y // 9) * 5) % T]; k = 0.62 + 0.42 * q(tuft, 4) + 0.22 * q(n(x, y, 14), 4) - 0.18 * (y % 9 < 2)
            crack = abs(n(x, y, 19) - 0.5)
            if burn and crack < 0.022 and n(x + 60, y, 31) > 0.5: return (255, 150, 40) if crack < 0.010 else (196, 58, 18)
            return [v * k * (0.55 if burn and crack < 0.05 and n(x + 60, y, 31) > 0.5 else 1) for v in base]
        return f
    fill('fur', fur((62, 46, 44), True)); fill('fur_d', fur((36, 28, 30), False)); fill('fur_l', fur((116, 82, 70), False))

    def fringe(base, lock, long):  # flecos de pelo o de tela
        def f(x, y):
            i = x // lock; end = T * (1 - long) + T * long * grid[15][i] - 5 * abs(x % lock - lock // 2); k = 0.5 + 0.5 * grid[16][x // 2] + 0.2 * (1 - y / T)
            return [v * k for v in base] + [0 if y > end or x % lock == 0 and y > T * 0.3 else 255]
        return f
    fill('fur_rag', fringe((58, 44, 44), 8, 0.62))
    fill('maw', lambda x, y: [v * (0.5 + 0.7 * q(n(x, y, 7), 4)) for v in ((150, 34, 34) if n(x, y, 10) > 0.4 else (92, 16, 24))])
    def scales(a, b):              # escamas en rombo, con anillos de otro color
        def f(x, y):
            u, v = abs(x % 10 - 5), abs((y + x // 10 % 2 * 5) % 10 - 5); edge = u + v
            return [c * (0.5 if edge > 7 else 1.2 if edge < 2 else 0.85) * (0.8 + 0.35 * n(x, y, 9)) for c in (b if (y // 5) % 6 == 0 else a)]
        return f
    fill('scale_r', scales((138, 54, 36), (46, 30, 28))); fill('scale_g', scales((64, 88, 58), (28, 36, 30)))
    # ---- Minos
    def marble(k0):
        def f(x, y):
            k = k0 * (0.80 + 0.22 * q(n(x, y, 13), 5) + 0.06 * n(x, y, 2)); vein = abs(n(x, y, 21) - 0.5)
            return [v * k * (0.66 if vein < 0.014 else 0.86 if vein < 0.03 else 1) for v in (196, 178, 160)]
        return f
    fill('marble', marble(1.0)); fill('marble_d', marble(0.66))
    fill('purple', cloth((104, 34, 92))); fill('holy', lambda x, y: [v * (0.86 + 0.2 * q(n(x, y, 9), 3)) for v in (255, 232, 150)])

    def hem(x, y):                 # purpura de rey con guarda griega dorada
        c = fringe((108, 36, 94), 16, 0.22)(x, y); g = y - 74
        if 0 <= g < 20 and c[3]:
            u = x % 20; on = g < 3 or g > 16 or u < 3 or 6 <= g < 9 and u > 7 or u > 16 and g > 6 or 12 <= g < 15 and 7 < u < 17 or 7 <= u < 10 and g > 8
            return [v * (0.75 + 0.35 * n(x, y, 5)) for v in ((214, 164, 66) if on else (60, 18, 54))] + [255]
        return c
    fill('purple_rag', hem)
    fill('tail', scales((64, 86, 98), (150, 122, 66)))
    fill('belly', lambda x, y: [v * (0.6 if y % 7 == 0 else 0.86 + 0.25 * n(x, y, 8)) for v in (176, 160, 122)])

    def curls(x, y):               # barba de rizos en hileras, como los reyes antiguos
        u, v = x % 12 - 6 + (y // 12 % 2) * 0.1, y % 12 - 6; r = math.hypot(u, v); a = math.atan2(v, u)
        k = 0.5 if r > 5.8 else 0.62 + 0.5 * (0.5 + 0.5 * math.sin(r * 2.1 + a))
        return [c * k for c in (96, 84, 80)]
    fill('curls', curls)

    def law(x, y):                 # la tabla de la ley: renglones que arden
        if x < 8 or x > 119 or y < 8 or y > 119: return [v * (0.7 + 0.4 * n(x, y, 6)) for v in (92, 88, 96)]
        line, u = (y - 14) % 13, (x // 4 + (y - 14) // 13 * 17)
        if 0 <= line < 7 and 14 < x < 113 and y < 116 and grid[22][u % T] > 0.3 and (grid[23 + line // 3][u % T] > 0.42): return (255, 176, 60)
        return [v * (0.7 + 0.4 * q(n(x, y, 9), 4)) for v in (58, 54, 62)]
    fill('law', law)
    # ---- Alecto
    fill('pale', lambda x, y: [v * (0.80 + 0.2 * q(n(x, y, 12), 5) + 0.06 * n(x, y, 2)) * (0.7 if abs(n(x, y, 18) - 0.5) < 0.014 else 1) for v in (190, 176, 172)])
    fill('drape', cloth((92, 110, 104))); fill('drape_rag', fringe((86, 104, 98), 13, 0.45)); fill('night', cloth((44, 36, 46)))

    def membrane(x, y):            # ala de murcielago rota
        rib = x % 32; end = 92 + 36 * grid[17][x // 32] - 0.09 * (16 - abs(rib - 16)) ** 2 - 6 * grid[18][x // 3]; hole = n(x, y, 11) > 0.84 and y > 30
        if y > end or hole: return (0, 0, 0, 0)
        k = 0.6 + 0.4 * q(n(x, y, 9), 4) + 0.12 * (1 - y / T); vein = rib < 2 or abs(n(x, y, 15) - 0.5) < 0.02
        return [v * k for v in ((52, 18, 24) if vein else (112, 34, 38))]
    fill('membrane', membrane)
    fill('web', lambda x, y: [v * (0.6 + 0.4 * q(n(x, y, 9), 4)) for v in ((54, 18, 24) if abs(n(x, y, 15) - 0.5) < 0.025 else (112, 34, 38))])

    def feather(base):
        def f(x, y):               # pluma entera: canon, barbas y muescas
            u, v = (x - 63.5) / 63.5, y / 127; half = 0.86 * min(1, (v + 0.10) * 5) * (1 - max(0, v - 0.55) ** 2 * 4.2)
            if abs(u) > half or abs(u) > 0.2 and (y + int(abs(u) * 34)) % 37 < 3 or v > 0.99: return (0, 0, 0, 0)
            k = 0.7 + 0.3 * q(((y + abs(u) * 60) % 12) / 12, 3) + 0.1 * (1 - v); return [c * (0.55 if abs(u) < 0.05 else k) * (0.62 if v > 0.84 else 1) for c in base]
        return f
    fill('feather', feather((226, 218, 204))); fill('feather_d', feather((70, 58, 66)))

    def fury(x, y):                # la cara de Alecto: cuencas negras que lloran sangre y el grito
        x, y = x // 4 * 4 + 2, y // 4 * 4 + 2; u, v = (x - 64) / 64, y / 128; a = abs(u); k = 0.82 + 0.2 * q(n(x, y, 12), 4)
        eye = math.hypot((a - 0.44) / 0.27, (v - 0.40 - 0.10 * (a - 0.44)) / 0.095)
        if eye < 1: return (255, 236, 190) if math.hypot((a - 0.42) / 0.09, (v - 0.40) / 0.04) < 1 else (14, 6, 8)
        if 0.24 < v < 0.33 and a > 0.10 and abs(v - 0.325 + 0.12 * a) < 0.032: return (34, 24, 30)                       # cejas en punta
        drip = 0.36 < a < 0.44 and v < 0.94 or 0.52 < a < 0.58 and v < 0.74 or 0.24 < a < 0.29 and v < 0.62
        if v > 0.44 and drip: return [c * k for c in (150, 16, 22)]
        m = math.hypot(u / 0.36, (v - 0.79) / 0.155)
        if m < 1: return (228, 216, 190) if (v < 0.70 or v > 0.88) and int(x / 8) % 2 == 0 else (64, 8, 14)
        if m < 1.22: return [c * k for c in (108, 40, 48)]
        if a < 0.10 and 0.36 < v < 0.60: return [c * k * 1.08 for c in (190, 176, 172)] if u < 0.02 else [c * k * 0.7 for c in (190, 176, 172)]
        return [c * k * (0.68 if a > 0.62 and v > 0.52 or eye < 1.35 else 1) for c in (190, 176, 172)]
    fill('fury', fury)
    # ---- los demonios
    def hide(base):                # cuero quemado: venas de brasa, arrugas y cicatrices
        def f(x, y):
            k = 0.66 + 0.34 * q(n(x, y, 10), 5) + 0.12 * n(x, y, 2); crack = abs(n(x, y, 21) - 0.5)
            if crack < 0.008 and n(x + 30, y, 34) > 0.62: return (232, 110, 34)
            if abs(n(y, x * 2, 8) - 0.5) < 0.02 and n(x, y, 27) > 0.5: return [v * k * 0.55 for v in base]
            return [v * k for v in ((base[0] * 0.8, base[1] * 0.9, base[2]) if n(x, y + 50, 19) > 0.7 else base)]
        return f
    fill('hide', hide((150, 52, 40))); fill('hide_d', hide((84, 30, 28))); fill('horn', lambda x, y: [v * (0.55 + 0.35 * (y % 7 > 1) + 0.25 * n(x, y, 5)) for v in (74, 62, 56)])
    return P


def use(*names):
    """Elige los materiales del jefe y devuelve su textura."""
    global MATS, N
    rnd.seed(7); P = painters(); MATS = list(names); N = math.ceil(math.sqrt(len(MATS)))
    im = Image.new('RGBA', (T * N, T * N)); px = im.load()
    for i, name in enumerate(MATS):
        for y in range(T):
            for x in range(T):
                c = P[name](x, y); px[i % N * T + x, i // N * T + y] = tuple(max(0, min(255, int(v))) for v in c[:3]) + ((c[3] if len(c) > 3 else 255),)
    return im


def glowmask(im):                  # lo que brilla en la oscuridad
    out = Image.new('RGBA', im.size)
    for name in set(GLOW) & set(MATS):
        i = MATS.index(name); box = (i % N * T, i // N * T, i % N * T + T, i // N * T + T); out.paste(im.crop(box), box)
    if 'eye' not in MATS: return out
    i = MATS.index('eye'); src, dst = im.load(), out.load()
    for y in range(T):
        for x in range(T):
            p = src[i % N * T + x, i // N * T + y]
            if p[0] > 180 and p[1] < 160 and p[2] < 40: dst[i % N * T + x, i // N * T + y] = p
    return out


class Model:
    def __init__(self): self.bones = []

    def bone(self, name, parent=None, pivot=(0, 0, 0), rotation=None):
        b = {'name': name, 'pivot': list(pivot), 'cubes': []}
        if parent: b['parent'] = parent
        if rotation: b['rotation'] = list(rotation)
        self.bones.append(b); self.now = b; return b

    def to(self, name): self.now = next(b for b in self.bones if b['name'] == name)      # seguir agregando a un hueso ya hecho

    def cube(self, x, y, z, w, h, d, mat, rot=None, pivot=None, faces=None, whole=()):
        """x,y,z: esquina de menor valor. faces: material por cara; whole: caras que usan el dibujo entero (ojo, cara)."""
        uv = {}
        for face, (fw, fh) in {'north': (w, h), 'south': (w, h), 'east': (d, h), 'west': (d, h), 'up': (w, d), 'down': (w, d)}.items():
            m = (faces or {}).get(face, mat)
            if m is None: continue
            i = MATS.index(m); ox, oy = i % N * T, i // N * T
            if face in whole or m in WHOLE:
                uv[face] = {'uv': [ox, oy], 'uv_size': [T, T]}; continue
            uw, uh = min(T, fw * D), min(T, fh * D)
            u = rnd.randint(0, int(T - uw)); v = 0 if m in SOFT else rnd.randint(0, int(T - uh))
            uv[face] = {'uv': [ox + u, oy + v], 'uv_size': [round(uw, 2), round(uh if m not in SOFT else T, 2)]}
        c = {'origin': [round(v, 3) for v in (x, y, z)], 'size': [round(v, 3) for v in (w, h, d)], 'uv': uv}
        if rot: c['rotation'] = [round(v, 2) for v in rot]; c['pivot'] = [round(v, 3) for v in (pivot or (x + w / 2, y + h / 2, z + d / 2))]
        self.now['cubes'].append(c)

    def geo(self, name, w, h):
        return {'format_version': '1.12.0', 'minecraft:geometry': [{'description': {'identifier': 'geometry.' + name, 'texture_width': T * N, 'texture_height': T * N,
                'visible_bounds_width': w, 'visible_bounds_height': h, 'visible_bounds_offset': [0, h / 2, 0]}, 'bones': self.bones}]}


def aim(a, b):
    """Rotacion para que un cubo largo en z vaya de a hasta b, y la distancia."""
    d = [q - p for p, q in zip(a, b)]; long = math.sqrt(sum(v * v for v in d)) or 1e-6
    return (math.degrees(-math.asin(d[1] / long)), math.degrees(math.atan2(-d[0], -d[2])), 0), long


def bar(m, a, b, w, h, mat, extra=0.0, **k):
    """Un cubo que va de a hasta b."""
    rot, long = aim(a, b); c = [(p + q) / 2 for p, q in zip(a, b)]; long += extra
    m.cube(c[0] - w / 2, c[1] - h / 2, c[2] - long / 2, w, h, long, mat, rot=rot, **k)


def curve(points, n):
    """n+1 puntos repartidos sobre una curva suave que pasa por los dados."""
    P = [points[0], *points, points[-1]]; out = []
    for i in range(n + 1):
        t = i / n * (len(points) - 1); j = min(int(t), len(points) - 2); t -= j; a, b, c, d = P[j:j + 4]
        out.append(tuple(0.5 * (2 * q + (r - p) * t + (2 * p - 5 * q + 4 * r - s) * t * t + (3 * q - p - 3 * r + s) * t ** 3) for p, q, r, s in zip(a, b, c, d)))
    return out


def tube(m, points, n, r0, r1, mat, flat=0.9, bones=None, under=None):
    """Cuerpo de vibora, cuello o cola. bones=(nombre, padre, cada cuantos tramos): lo parte en huesos encadenados para animarlo."""
    P = curve(points, n)
    for i in range(n):
        if bones and i % bones[2] == 0: j = i // bones[2]; m.bone(f'{bones[0]}{j + 1}', f'{bones[0]}{j}' if j else bones[1], P[i])
        r = r0 + (r1 - r0) * (i + 0.5) / n; bar(m, P[i], P[i + 1], 2 * r, 2 * r * flat, mat, r * 0.9, faces={'down': under} if under else None)
    return P


def snake(m, points, n, r, mat, bones=None, open=22):
    """Vibora entera: cuerpo que engorda hacia el cuello y cabeza con mandibula, colmillos y ojos de brasa."""
    P = tube(m, points, n, r * 0.62, r, mat, bones=bones); a, b = P[-2], P[-1]; rot, long = aim(a, b)
    def part(x, y, z, w, h, d, what, tilt=0.0): m.cube(b[0] + x, b[1] + y, b[2] + z, w, h, d, what, rot=(rot[0] + tilt, rot[1], 0), pivot=b)
    part(-r * 1.5, -r * 0.2, -r * 3.6, r * 3, r * 1.4, r * 4.2, mat); part(-r * 1.25, -r * 1.1, -r * 3.2, r * 2.5, r * 0.8, r * 3.6, mat, open)
    for s in (-1, 1):
        part(s * r * 1.1 - r * 0.32, r * 0.75, -r * 2.5, r * 0.64, r * 0.7, r * 0.8, 'ember'); part(s * r * 0.9 - r * 0.18, -r * 1.3, -r * 3.4, r * 0.36, r * 1.3, r * 0.36, 'bone')


def lantern(m, x, y, z, s):
    m.cube(x - 0.4 * s, y - 5 * s, z - 0.4 * s, 0.8 * s, 5 * s, 0.8 * s, 'iron')
    m.cube(x - 3 * s, y - 6.4 * s, z - 3 * s, 6 * s, 1.5 * s, 6 * s, 'iron'); m.cube(x - 3 * s, y - 14 * s, z - 3 * s, 6 * s, 1.5 * s, 6 * s, 'iron')
    m.cube(x - 2 * s, y - 12.5 * s, z - 2 * s, 4 * s, 6.1 * s, 4 * s, 'glow')
    for a in (-1, 1):
        for b in (-1, 1): m.cube(x + a * 2.5 * s - 0.4 * s, y - 13 * s, z + b * 2.5 * s - 0.4 * s, 0.8 * s, 7 * s, 0.8 * s, 'iron')


def skull(m, x, y, z, s, horns=False):
    m.cube(x - 4.5 * s, y, z - 4.5 * s, 9 * s, 9 * s, 9 * s, 'bone', faces={'north': 'skull'})
    if horns:
        for a in (-1, 1):
            m.cube(x + a * 4.6 * s - 1.2 * s, y + 6 * s, z - 1.2 * s, 2.4 * s, 7 * s, 2.4 * s, 'black', rot=(0, 0, a * 38)); m.cube(x + a * 8.6 * s - 0.9 * s, y + 10.5 * s, z - 0.9 * s, 1.8 * s, 6 * s, 1.8 * s, 'black', rot=(0, 0, a * 4))


def keys(*frames):                 # (tiempo, x, y, z)...
    return {str(float(t)): {'post': {'vector': [x, y, z]}, 'lerp_mode': 'catmullrom'} for t, x, y, z in frames}


def wave(period, x=0, y=0, z=0, phase=0.0, base=(0, 0, 0), cycles=1, snap=0.0):
    """Vaiven que dura period (cycles: cuantas idas y vueltas adentro). snap: va rapido y vuelve lento, como una brazada.
    Muchos cuadros y rectos a proposito: el juego frena las curvas en el primero y en el ultimo, y se notaba un tiron en cada repeticion."""
    n = max(16 * cycles, round(period / 0.06)); swing = lambda a: math.sin(a + snap * math.sin(a))
    return {str(round(period * i / n, 3)): [round(b + v * swing(math.tau * (cycles * i / n + phase)), 2) for b, v in zip(base, (x, y, z))] for i in range(n + 1)}


def over(base, length, loop=False, **bones):
    """Un golpe de cuerpo entero: lo que ya venia haciendo (base, que se repite) mas el golpe. Asi no salta ni al empezar ni al terminar."""
    n = round(length / 0.1); out = {}
    for name in {**base['bones'], **bones}:
        for kind in ('rotation', 'position'):
            a, b = (d.get(name, {}).get(kind) for d in (base['bones'], bones))
            if a or b:
                points = ((length * i / n, at(a, length * i / n % base['animation_length']) if a else (0, 0, 0), at(b, length * i / n) if b else (0, 0, 0)) for i in range(n + 1))
                out.setdefault(name, {})[kind] = keys(*[(round(t, 3), *(round(p + q, 2) for p, q in zip(u, v))) for t, u, v in points])
    return anim(length, loop, **out)


def anim(length, loop, **bones):
    return {'loop': loop, 'animation_length': length, 'bones': bones}


def alive(animations, base):
    """Los golpes sueltos pasan a ser de cuerpo entero sobre la pose base: la cola, las viboras y las alas siguen vivas mientras pega."""
    return {k: over(animations[base], a['animation_length'], False, **a['bones']) if a['loop'] is False else a for k, a in animations.items()}


def turn(r):
    """Matriz de una rotacion del formato: Rz(-z) Ry(y) Rx(-x), porque el juego espeja el eje x."""
    a, b, c, d, e, f = (g(math.radians(v)) for v in (-r[0], r[1], -r[2]) for g in (math.cos, math.sin))
    return ((c * e, b * d * e - a * f, a * d * e + b * f), (c * f, b * d * f + a * e, a * d * f - b * e), (-d, b * c, a * c))


def at(track, t):                  # valor de una pista de animacion en el momento t (curva suave, como la dibuja el juego)
    straight = isinstance(next(iter(track.values())), list); F = sorted((float(k), v if straight else v['post']['vector']) for k, v in track.items())
    if t <= F[0][0]: return F[0][1]
    for i in range(len(F) - 1):
        if t <= F[i + 1][0]:
            u = (t - F[i][0]) / (F[i + 1][0] - F[i][0])
            if straight: return [p + (q - p) * u for p, q in zip(F[i][1], F[i + 1][1])]
            a, b, c, d = F[max(i - 1, 0)][1], F[i][1], F[i + 1][1], F[min(i + 2, len(F) - 1)][1]
            return [0.5 * (2 * q + (r - p) * u + (2 * p - 5 * q + 4 * r - s) * u * u + (3 * q - p - 3 * r + s) * u ** 3) for p, q, r, s in zip(a, b, c, d)]
    return F[-1][1]


def lowest(model, animation, t):
    """El punto mas bajo de cada hueso en el momento t."""
    world, out = {}, {}
    for b in model.bones:
        move = animation['bones'].get(b['name'], {}); r = [p + q for p, q in zip(b.get('rotation', (0, 0, 0)), at(move['rotation'], t) if 'rotation' in move else (0, 0, 0))]
        M, o = turn(r), b['pivot']; shift = at(move['position'], t) if 'position' in move else (0, 0, 0)
        L = [o[i] + shift[i] - sum(M[i][k] * o[k] for k in range(3)) for i in range(3)]
        if 'parent' in b:
            P, Q = world[b['parent']]; M, L = tuple(tuple(sum(P[i][k] * M[k][j] for k in range(3)) for j in range(3)) for i in range(3)), [Q[i] + sum(P[i][k] * L[k] for k in range(3)) for i in range(3)]
        world[b['name']] = (M, L)
        for c in b['cubes']:
            C, v = turn(c['rotation']) if 'rotation' in c else None, c.get('pivot')
            for i in range(8):
                p = [c['origin'][k] + (c['size'][k] if i >> k & 1 else 0) for k in range(3)]
                if C: p = [v[a] + sum(C[a][k] * (p[k] - v[k]) for k in range(3)) for a in range(3)]
                y = L[1] + sum(M[1][k] * p[k] for k in range(3)); out[b['name']] = min(out.get(b['name'], 1e9), y)
    return out


def grounded(model, animations, *names, air=(), skip=('cadena',)):
    """Sube o baja la raiz para que siempre haya algo apoyado en el piso. air: animaciones con salto, donde solo se corrige lo que se hunde. skip: huesos que pueden arrastrar."""
    for name, a in animations.items():
        short = name.split('.')[-1]
        if short not in names and short not in air: continue
        n = max(4, round(a['animation_length'] / 0.1)); old = a['bones'].setdefault('raiz', {}).get('position'); track = []
        for i in range(n + 1):
            t = a['animation_length'] * i / n; y = min(v for k, v in lowest(model, a, t).items() if not k.startswith(skip)); base = at(old, t) if old else (0, 0, 0)
            track.append((round(t, 3), base[0], round(base[1] - (min(0, y) if short in air else y), 2), base[2]))
        a['bones']['raiz']['position'] = keys(*track)
    return animations


def save(name, model, tex, animations, w, h):
    for a, d in animations.items():
        for bone, tracks in d['bones'].items():
            for t in tracks.values(): assert d['loop'] is not True or abs(max(map(float, t)) - d['animation_length']) < 1e-6, f'{a} {bone}: el ciclo no dura lo mismo que la animacion'
    for d in ('geo', 'animations', 'textures/entity/hell', 'textures/item'): os.makedirs(os.path.join(A, d), exist_ok=True)
    dump(f'geo/{name}.geo.json', model.geo(name, w, h)); dump(f'animations/{name}.animation.json', {'format_version': '1.8.0', 'animations': animations})
    tex.save(os.path.join(A, f'textures/entity/hell/{name}.png')); glowmask(tex).save(os.path.join(A, f'textures/entity/hell/{name}_glowmask.png'))
    print(name, sum(len(b['cubes']) for b in model.bones), 'cubos')


def dump(path, data):
    open(os.path.join(A, path), 'w', newline='\n').write(json.dumps(data, separators=(',', ':')))
