"""Las espadas de arcane steel, black steel y dracgium, dibujadas de cero a 32x32 sobre la diagonal, y el brillo animado que las recorre. Tambien le agrega el diamante de arriba del mango y el brillo a las demas armas de arcane y
black steel, y hace las de dracgium con esos mismos dibujos.
Coordenadas: a = a lo largo del arma (0 el pomo, 62 la punta); b = para los costados (negativo, arriba a la izquierda, de donde viene la luz).
Uso: python tools/gen_blades.py [vista.png]"""
import json
import os
import sys

from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
ASSETS = os.path.join(HERE, '..', 'src', 'main', 'resources', 'assets')
ITEMS = os.path.join(ASSETS, 'testamentodelacarne', 'textures', 'item')
N = 32


def rgb(h):
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))


def mix(a, b, t):
    return tuple(round(x + (y - x) * t) for x, y in zip(a, b))


class Look:
    """Los colores de un metal. blade y guard: contorno, sombra, medio, luz, filo; grip: sombra, medio, luz; gem: lo mismo, para el engarce; shine: el del brillo."""

    def __init__(self, blade, guard, grip, gem, shine, vein=None):
        self.blade, self.guard, self.grip, self.gem = ([rgb(c) for c in v.split()] for v in (blade, guard, grip, gem))
        self.shine, self.vein = rgb(shine), [rgb(c) for c in vein.split()] if vein else None


DIAMOND = '1f8fae 35c4dc 9df4fb'
LOOKS = {
    'arcane': Look('3b372a a89f86 d9cfb2 f4ecd2 fffaea', '2a271d 57523f 7d775f a8a186 cfc8ab', DIAMOND, DIAMOND, '7fe9ff'),
    'black_steel': Look('0e1118 2b3040 434a60 626b87 8d97b4', '0b0d13 20242f 343a4b 4d556c 6f7892', DIAMOND, DIAMOND, 'b36bff'),
    'dragonsteel_fire': Look('17171b 34343a 55555d 85858e b9b9c0', '141417 4a4a50 8a8a92 c2c2c9 ececf0', '101012 26262a 45454c', '7a1410 d23a22 ff9a5a', 'ff7a3c', '7c1c1a b83228 ef6a44'),
    'dragonsteel_ice': Look('1c2833 3d566a 6790ac a3cbe2 e2f3fc', '18222c 50606e 8fa0ae c6d3dd f0f7fb', '10151a 26303a 465563', '2c6f9e 6cc4ec d8f6ff', 'aef0ff', '4f86aa 8cc4e4 d2effc'),
    'dragonsteel_lightning': Look('120c1e 2d2150 4f3a92 7c60cf b49cf2', '2c170c 7a4a2a b8794c e0a878 f8d4ac', '131116 2a2630 4a4354', '3d1f96 8a5cff dcc8ff', 'c9a6ff', '5a34c0 8a62f0 d0b8ff'),
}


def blank():
    return Image.new('RGBA', (N, N))


def paint(shape):
    """shape(a, b) da el color de cada punto, o None. Lo que queda en el borde del dibujo toma el contorno de su parte (EDGES)."""
    im = blank()
    px = im.load()
    dots = {}
    for y in range(N):
        for x in range(N):
            c = shape(x + (N - 1 - y), x - (N - 1 - y))
            if c:
                dots[x, y] = c
    for (x, y), c in dots.items():
        rim = any((x + i, y + j) not in dots for i, j in ((1, 0), (-1, 0), (0, 1), (0, -1)))
        px[x, y] = (EDGES.get(c, c) if rim else c) + (255,)
    return im


EDGES = {}


def shade(tones, b, w):
    """El color de una hoja de media anchura w en ese punto: contorno, filo claro del lado de la luz, y mas oscuro hacia el otro."""
    t = (b + w) / (2.0 * w)
    return tones[4] if t < 0.24 else tones[3] if t < 0.46 else tones[2] if t < 0.72 else tones[1]


def grip(look, a, b, start, end, half=2):
    """El mango: tiras cruzadas."""
    if not (start <= a < end and abs(b) <= half):
        return None
    tone = 2 if b < 0 else 1 if b < 2 else 0
    return look.grip[max(0, tone - (1 if (a - start) % 5 == 4 else 0))]


def pommel(look, a, b):
    if not 0 <= a <= 6 or abs(b) > 3:
        return None
    return look.guard[4] if (a, b) == (3, -1) else look.guard[3 if b < 0 else 2 if b < 2 else 1]


def gem(look, a, b, at, r):
    """El diamante engarzado arriba del mango."""
    far = abs(a - at) + abs(b)
    if far > r + 1:
        return None
    return look.guard[0] if far > r else look.gem[2] if b < 0 and a >= at else look.gem[1] if b <= 1 else look.gem[0]


def cross(look, a, b, at, wide, thick, lift, hook=0.0):
    """La union: una barra para los costados, con las puntas mas gruesas. lift: cuanto se van las puntas hacia la hoja; hook: el gancho hacia la hoja de las del dracgium."""
    far = abs(b) / wide
    if far > 1.0:
        return None
    d = a - at - lift * far * far
    up, down = thick + (1.2 if far > 0.7 else 0.0) + (hook if far > 0.62 else 0.0), thick + (1.2 if far > 0.7 else 0.0)
    if d > up or d < -down:
        return None
    if d > up - 1.0 and abs(b) < 6: # la raya que la separa de la hoja
        return look.guard[0]
    return look.guard[4 if b < 0 and d > 0 else 3 if d > 0 else 2 if b < 0 else 1]


def blade(look, a, b, start, end, half, tip='plain', fuller=False):
    """Una hoja recta. tip: plain la cierra pareja; cut, en diagonal, como un alfanje."""
    if a < start:
        return None
    w = half(a) if callable(half) else half
    w = min(w, (end - a) if tip == 'plain' else (end - a) * 0.9 + b * 0.55 + 3)
    if w < 0 or abs(b) > w:
        return None
    c = shade(look.blade, b, max(1.0, w))
    if fuller and abs(b) <= 1 and start + 3 < a < end - 8:
        c = look.blade[1] if b < 1 else look.blade[2]
    if look.vein and abs(b) < w - 1 and start + 2 < a < end - 4: # la veta de dragon: escamas que cruzan la hoja
        k = (a - start + abs(b)) % 10
        if k < 2:
            c = look.vein[2 if b < 0 else 1]
    return c


def first(*options):
    for c in options:
        if c:
            return c
    return None


def sword(look, dragon=False):
    """La espada basica: la hoja y la union 10% mas grandes que la de antes, y el diamante arriba del mango. La de dracgium, del mismo largo y con la union mas angosta."""
    wide, lift = (9, 2.5) if dragon else (12, 1.5)
    return paint(lambda a, b: first(gem(look, a, b, 20, 3), cross(look, a, b, 19, wide, 2.4, lift, 2.4 if dragon else 0.0), pommel(look, a, b), grip(look, a, b, 5, 19),
                                    blade(look, a, b, 19, 62, 5.1 if dragon else 5.6)))


def greatsword(look, kind):
    if kind == 'black_steel': # la espada de black steel de siempre, ancha y con la punta cortada, tan larga como el mandoble
        half = lambda a: 5.0 + 3.0 * max(0.0, (a - 24) / 36.0)
        return paint(lambda a, b: first(gem(look, a, b, 17, 3), cross(look, a, b, 18, 11, 3.4, 0.0), pommel(look, a, b), grip(look, a, b, 5, 16),
                                        blade(look, a, b, 17, 62, half, 'cut')))
    dragon = kind.startswith('dragon')
    return paint(lambda a, b: first(gem(look, a, b, 16, 3), cross(look, a, b, 15, 12 if dragon else 13, 2.5, 2.5 if dragon else 1.0, 2.6 if dragon else 0.0), pommel(look, a, b), grip(look, a, b, 5, 15),
                                    blade(look, a, b, 15, 62, 6.9, 'plain', True)))


def dagger(look, dragon):
    return paint(lambda a, b: first(gem(look, a, b, 26, 2), cross(look, a, b, 25, 7, 2.0, 1.5 if dragon else 0.5, 2.0 if dragon else 0.0), pommel(look, a - 10, b), grip(look, a, b, 15, 25), blade(look, a, b, 25, 52, 4.6)))


def longsword(look, dragon): # en el juego se llama sable
    return paint(lambda a, b: first(gem(look, a, b, 18, 2), cross(look, a, b, 17, 7, 2.0, 1.5 if dragon else 0.5, 2.0 if dragon else 0.0), pommel(look, a, b), grip(look, a, b, 5, 17), blade(look, a, b, 17, 62, 3.4)))


def katana(look, dragon):
    bend = lambda a: -1 if a > 42 else 0 # la hoja se va un poco para el lado del lomo
    return paint(lambda a, b: first(gem(look, a, b, 21, 2), cross(look, a, b, 20, 6, 1.8, 0.0, 1.5 if dragon else 0.0), pommel(look, a, b) if a < 4 else None, grip(look, a, b, 3, 20), blade(look, a, b - bend(a), 20, 62, 3.2, 'cut')))


SWORDS = {'greatsword': greatsword, 'dagger': lambda l, k: dagger(l, k.startswith('dragon')), 'longsword': lambda l, k: longsword(l, k.startswith('dragon')), 'katana': lambda l, k: katana(l, k.startswith('dragon'))}


def is_diamond(c):
    r, g, b, a = c
    return a > 200 and b > 120 and g > 90 and b - r > 50


def along(im, x, y):
    return x + (im.height - 1 - y)


def more_diamond(im):
    """En las armas de asta: el diamante sube un poco mas, adentro de la cabeza."""
    px, step = im.load(), im.width // 16
    diamonds = [(x, y) for y in range(im.height) for x in range(im.width) if is_diamond(px[x, y])]
    low = [p for p in diamonds if abs(p[0] - (im.height - 1 - p[1])) <= 2 * step]
    if not low:
        return im
    top = max(along(im, *p) for p in low)
    tones = sorted({px[p][:3] for p in low}, key=sum)
    for y in range(im.height):
        for x in range(im.width):
            a, b = along(im, x, y), x - (im.height - 1 - y)
            if px[x, y][3] > 200 and top < a <= top + 3 * step and abs(b) <= step and not is_diamond(px[x, y]):
                px[x, y] = tones[-1 if b < 0 else len(tones) // 2 if b == 0 else 0] + (255,)
    return im


def recolor(im, look):
    """Las de asta del black steel, en los colores del dracgium: el mango de diamante pasa a ser oscuro, y la cabeza lleva sus escamas."""
    im = im.copy()
    px = im.load()
    step = im.width // 16
    for y in range(im.height):
        for x in range(im.width):
            c = px[x, y]
            if c[3] < 128:
                continue
            if is_diamond(c):
                px[x, y] = look.grip[2 if sum(c[:3]) > 560 else 1 if sum(c[:3]) > 380 else 0] + (255,)
                continue
            lum = sum(c[:3]) / 3
            tone = look.blade[0 if lum < 34 else 1 if lum < 62 else 2 if lum < 92 else 3 if lum < 122 else 4]
            k = (along(im, x, y) * 2 // step + abs(x - (im.height - 1 - y)) // step) % 9
            px[x, y] = (look.vein[2 if lum > 92 else 1 if lum > 62 else 0] if lum >= 34 and k < 1 else tone) + (255,)
    return im


FRAMES, EVERY = 12, 2


def shining(im, look, since=0.0):
    """El brillo de la espada de dark metal: una franja clara que sube por la hoja, aca con el color de cada metal. Al final descansa."""
    w, h = im.size
    out = Image.new('RGBA', (w, h * (FRAMES - 1)))
    src = im.load()
    solid = [(x, y) for y in range(h) for x in range(w) if src[x, y][3] > 200]
    low, high = max(since * im.width * 2, min(along(im, *p) for p in solid)), max(along(im, *p) for p in solid)
    solid = [p for p in solid if along(im, *p) >= low] # por el mango no pasa
    band = (high - low) * 0.16
    for f in range(FRAMES - 1):   # el ultimo es igual al primero, que se repite para descansar
        frame = im.copy()
        px = frame.load()
        at = low - band + (high - low + 2 * band) * f / (FRAMES - 1)
        for x, y in solid:
            near = 1.0 - abs(along(im, x, y) - at) / band
            c = src[x, y]
            if near <= 0.0 or f in (0, FRAMES - 1) or sum(c[:3]) < 110:
                continue
            light = mix(c[:3], look.shine, min(1.0, 0.62 * near))
            px[x, y] = mix(light, (255, 255, 255), 0.5 * max(0.0, near - 0.45)) + (255,)
        out.paste(frame, (0, h * f))
    return out


def save(name, im, look, since=0.0):
    path = os.path.join(ITEMS, name + '.png')
    if since is None: # quieta
        im.save(path)
        if os.path.exists(path + '.mcmeta'):
            os.remove(path + '.mcmeta')
        return im
    shining(im, look, since).save(path)
    with open(path + '.mcmeta', 'w', encoding='utf-8') as f:
        json.dump({'animation': {'frametime': EVERY, 'frames': list(range(FRAMES - 1)) + [{'index': 0, 'time': 34}]}}, f)
        f.write('\n')
    return im


def still(name):
    """El dibujo quieto de un arma que ya esta: si ya tiene el brillo, su primer cuadro."""
    im = Image.open(os.path.join(ITEMS, name + '.png')).convert('RGBA')
    return im.crop((0, 0, im.width, im.width)) if im.height > im.width else im


POLES = ('battleaxe', 'halberd', 'glaive', 'glaive_held', 'hammer', 'quarterstaff', 'quarterstaff_held', 'spear', 'spear_held')
DRAGON = ('dragonsteel_fire', 'dragonsteel_ice', 'dragonsteel_lightning')

if __name__ == '__main__':
    made = {}
    base = os.path.join(HERE, 'blades_base')   # los de asta antes de tocarlos: asi se puede correr todas las veces que haga falta
    os.makedirs(base, exist_ok=True)
    for metal in ('arcane', 'black_steel'):
        for kind in POLES + (('axe', 'pickaxe', 'shovel', 'hoe') if metal == 'arcane' else ()):
            keep = os.path.join(base, f'{metal}_{kind}.png')
            if not os.path.exists(keep):
                still(f'{metal}_{kind}').save(keep)
            made[f'{metal}_{kind}'] = save(f'{metal}_{kind}', more_diamond(Image.open(keep).convert('RGBA')), LOOKS[metal])
    for metal, look in LOOKS.items():
        dragon = metal in DRAGON
        EDGES.clear()
        EDGES.update({c: look.guard[0] for c in look.guard[1:]})
        EDGES.update({c: look.blade[0] for c in look.blade[1:] + (look.vein or [])})
        made[metal + '_sword'] = save(metal + '_sword', sword(look, dragon), look, None if dragon else 0.28)
        for kind, draw in SWORDS.items():
            made[f'{metal}_{kind}'] = save(f'{metal}_{kind}', draw(look, metal), look, None if dragon else 0.28)
        for kind in POLES if dragon else ():
            made[f'{metal}_{kind}'] = save(f'{metal}_{kind}', recolor(Image.open(os.path.join(base, f'black_steel_{kind}.png')).convert('RGBA'), look), look, None)
    if len(sys.argv) > 1:
        kinds = ('sword', 'dagger', 'longsword', 'katana', 'greatsword') + POLES
        cell = 128
        sheet = Image.new('RGB', (cell * len(kinds), cell * (len(LOOKS) + 2)), (96, 104, 112))
        for j, metal in enumerate(LOOKS):
            for i, kind in enumerate(kinds):
                im = made[f'{metal}_{kind}'].resize((cell - 8, cell - 8), Image.NEAREST)
                sheet.paste(im, (i * cell + 4, j * cell + 4), im)
        for j, metal in enumerate(('arcane', 'black_steel')):
            strip = shining(made[metal + '_sword'], LOOKS[metal], 0.28)
            for f in range(FRAMES):
                im = strip.crop((0, N * f, N, N * f + N)).resize((cell - 8, cell - 8), Image.NEAREST)
                sheet.paste(im, (f * cell + 4, (len(LOOKS) + j) * cell + 4), im)
        sheet.save(sys.argv[1])
        print(sheet.size, len(made))
