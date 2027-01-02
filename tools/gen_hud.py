"""Las texturas de la interfaz del jugador (client.HudOverrides): una sola hoja, hud/hud.png, donde un pixel de la imagen es un pixel de interfaz. Nada se achica ni se estira, asi se ve nitido en cualquier escala.
Lo que va en blanco (la casilla elegida, las gemas y el resplandor del rombo, los numeros) lo tiñe el codigo. Ademas, low_health.png (el borde rojo con poca vida) y emblem/<raza>.png (los iconos de raza a 16x16).
Uso: python tools/gen_hud.py [vista previa.png]"""
import glob
import math
import os
import sys

from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
GUI = os.path.join(HERE, '..', 'src', 'main', 'resources', 'assets', 'tcorigenes', 'textures', 'gui')
OUT = os.path.join(GUI, 'hud')

EDGE, LIGHT, DARK, INNER, HOLE = (150, 24, 36, 255), (214, 82, 88, 255), (92, 12, 22, 255), (44, 8, 14, 255), (20, 7, 10, 235)
OUTLINE = (22, 8, 10, 255)
HALF, WIDE, TALL, STEP = 91, 182, 13, 15   # media consola, el ancho de la barra rapida, el alto de un marco y de un marco al otro
ROMB = 16                                  # media diagonal del rombo; su fila 0 va 2 pixeles arriba del primer marco


def reach(row):
    """Hasta donde llega un marco de la izquierda en esa fila, contada desde el de arriba: sigue el lado del rombo, a dos pixeles."""
    k = row + 2
    half = k + 1 if k < ROMB else 2 * ROMB - k
    return HALF - max(0, half) - 2


def erode(shape):
    return {(x, y) for x, y in shape if all((x + i, y + j) in shape for i in (-1, 0, 1) for j in (-1, 0, 1))}


def frame(row0, splits=()):
    """Un marco de la izquierda y sus huecos. splits: columnas donde se parte en dos."""
    shape = {(x, y) for y in range(TALL) for x in range(reach(row0 + y)) if x + min(y, TALL - 1 - y) >= 2}
    ring = erode(shape)
    hole = {(x, y) for x, y in ring if 2 <= y <= TALL - 3 and x >= 2 and x < reach(row0 + y) - 3}
    im = Image.new('RGBA', (HALF, TALL))
    px = im.load()
    for x, y in shape:
        px[x, y] = EDGE if (x, y) not in ring else INNER
    for x, y in shape - ring:
        if y == 0:
            px[x, y] = LIGHT
        elif y == TALL - 1:
            px[x, y] = DARK
    for x, y in hole:
        px[x, y] = HOLE
    for s in splits:
        for y in range(TALL):
            for x, c in ((s - 1, INNER), (s, EDGE), (s + 1, INNER)):
                if (x, y) in ring:
                    px[x, y] = c
    return im


def romb():
    im, gems, glow = (Image.new('RGBA', (2 * ROMB, 2 * ROMB)) for _ in range(3))
    px, gx, hx = im.load(), gems.load(), glow.load()
    for y in range(2 * ROMB):
        for x in range(2 * ROMB):
            far = abs(x + 0.5 - ROMB) + abs(y + 0.5 - ROMB)
            if far <= ROMB:
                top = y < ROMB and x < ROMB
                px[x, y] = (LIGHT if top else EDGE if y < ROMB or x < ROMB else DARK) if far > ROMB - 1 else INNER if far > ROMB - 2 else DARK if far > ROMB - 3 else (52, 16, 24, 255)
                hx[x, y] = (255, 255, 255, 255) if ROMB - 3 < far <= ROMB - 1 else (0, 0, 0, 0)
    for cx, cy in ((ROMB, 3), (ROMB, 2 * ROMB - 3), (3, ROMB), (2 * ROMB - 3, ROMB)):   # un engarce en cada punta
        for y in range(cy - 3, cy + 3):
            for x in range(cx - 3, cx + 3):
                far = abs(x + 0.5 - cx) + abs(y + 0.5 - cy)
                if far <= 3 and 0 <= x < 2 * ROMB and 0 <= y < 2 * ROMB:
                    px[x, y] = OUTLINE
                    hx[x, y] = (0, 0, 0, 0)
                    if far <= 2:
                        v = 255 if y < cy and x < cx else 205 if y < cy or x < cx else 150
                        gx[x, y] = (v, v, v, 255)
    return im, gems, glow


def box(w, h, cells=1):
    """Una placa con casillas de 18 cada 20 pixeles."""
    im = Image.new('RGBA', (w, h))
    px = im.load()
    for y in range(h):
        for x in range(w):
            cut = min(x, w - 1 - x) + min(y, h - 1 - y)
            if cut < 2:
                continue
            rim = x == 0 or y == 0 or x == w - 1 or y == h - 1 or cut == 2
            px[x, y] = (LIGHT if y == 0 else DARK if y == h - 1 else EDGE) if rim else INNER
    for i in range(cells):
        for y in range(2, h - 2):
            for x in range(2 + 20 * i, 20 + 20 * i):
                corner = (x - 2 - 20 * i in (0, 17)) and y in (2, h - 3)
                px[x, y] = INNER if corner else (12, 4, 6, 215) if y == 2 or x == 2 + 20 * i else (38, 16, 20, 205) if y == h - 3 or x == 19 + 20 * i else (26, 10, 13, 195)
    return im


def chosen():
    im = Image.new('RGBA', (24, 24))
    px = im.load()
    for y in range(24):
        for x in range(24):
            d, cut = min(x, y, 23 - x, 23 - y), min(x, 23 - x) + min(y, 23 - y)
            if cut >= 2 and d < 3:
                corner = min(x, 23 - x) < 8 and min(y, 23 - y) < 8
                px[x, y] = (40, 40, 40, 255) if d == 0 or d == 2 or cut == 2 else (255, 255, 255, 255) if corner else (205, 205, 205, 255)
    return im


def sketch(rows, colors):
    """Un dibujo con letras; lo que queda alrededor se contornea solo."""
    h, w = len(rows), max(map(len, rows))
    im = Image.new('RGBA', (w + 2, h + 2))
    px = im.load()
    solid = {(x + 1, y + 1): colors[c] for y, r in enumerate(rows) for x, c in enumerate(r) if c != '.'}
    for (x, y) in solid:
        for i, j in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            px[x + i, y + j] = OUTLINE
    for at, c in solid.items():
        px[at] = c + (255,)
    return im


ICONS = {
    'health': ((".##.##.", "#o####d", "#o####d", "######d", ".####d.", "..##d..", "...d..."), {'#': (226, 44, 62), 'o': (255, 168, 172), 'd': (150, 18, 38)}),
    'food': (("...###.", "..#oo##", "..#o###", "..####d", ".w##dd.", "ww.....", ".w....."), {'#': (206, 120, 52), 'o': (244, 184, 112), 'd': (140, 72, 30), 'w': (238, 226, 200)}),
    'thirst': (("...#...", "...#...", "..###..", ".#o###.", ".#o##d.", ".####d.", "..ddd.."), {'#': (70, 168, 240), 'o': (200, 238, 255), 'd': (30, 96, 180)}),
    'mana': (("...o...", "...o...", "..o##..", "oo###dd", "..##d..", "...d...", "...d..."), {'#': (158, 128, 255), 'o': (226, 214, 255), 'd': (92, 64, 208)}),
    'stamina': (("...oo..", "..oo...", ".oo#...", ".####d.", "...#d..", "..#d...", "..d...."), {'#': (88, 214, 150), 'o': (210, 255, 226), 'd': (36, 140, 96)}),
    'battery': (("..ww...", ".#####.", ".#oo#d.", ".#o##d.", ".#o##d.", ".####d.", ".ddddd."), {'#': (64, 214, 214), 'o': (206, 255, 250), 'd': (22, 126, 150), 'w': (200, 220, 224)}),
    'armor': (("#######", "#oo###d", "#o####d", "#o####d", ".####d.", "..##d..", "...d..."), {'#': (160, 172, 190), 'o': (226, 234, 244), 'd': (96, 106, 126)}),
    'toughness': (("...o...", "..oo#..", ".oo###.", "oo####d", ".###dd.", "..#dd..", "...d..."), {'#': (72, 204, 222), 'o': (212, 250, 255), 'd': (28, 128, 158)}),
    'air': (("..###..", ".#oo##.", "#oo####", "#o####d", "#####od", ".####d.", "..ddd.."), {'#': (104, 176, 232), 'o': (232, 248, 255), 'd': (52, 112, 184)}),
    'mount': (("...#.#.", "..####.", ".##o###", "######d", "##.###d", "..###d.", ".####d."), {'#': (158, 100, 60), 'o': (24, 12, 8), 'd': (102, 60, 34)}),
    'level': (("...o...", "..o#...", ".o###..", "oo###dd", "..##d..", "...d...", "...d..."), {'#': (244, 204, 84), 'o': (255, 246, 190), 'd': (176, 126, 36)}),
}

DIGITS = {
    '0': (".##.", "#..#", "#..#", "#..#", "#..#", "#..#", ".##."), '1': ("..#.", ".##.", "..#.", "..#.", "..#.", "..#.", ".###"),
    '2': (".##.", "#..#", "...#", "..#.", ".#..", "#...", "####"), '3': (".##.", "#..#", "...#", ".##.", "...#", "#..#", ".##."),
    '4': ("#..#", "#..#", "#..#", "####", "...#", "...#", "...#"), '5': ("####", "#...", "###.", "...#", "...#", "#..#", ".##."),
    '6': (".##.", "#...", "#...", "###.", "#..#", "#..#", ".##."), '7': ("####", "...#", "...#", "..#.", "..#.", ".#..", ".#.."),
    '8': (".##.", "#..#", "#..#", ".##.", "#..#", "#..#", ".##."), '9': (".##.", "#..#", "#..#", ".###", "...#", "...#", ".##."),
    '/': ("...#", "...#", "..#.", "..#.", ".#..", ".#..", "#..."), ':': ("....", ".#..", "....", "....", "....", ".#..", "...."),
    '.': ("....", "....", "....", "....", "....", "....", ".#.."), '%': ("#..#", "...#", "..#.", "..#.", ".#..", "#...", "#..#"),
    '-': ("....", "....", "....", "####", "....", "....", "...."), 'k': ("#...", "#...", "#..#", "#.#.", "##..", "#.#.", "#..#"),
}
GLYPHS = '0123456789/:.%-k'


def digits():
    im = Image.new('RGBA', (len(GLYPHS) * 6, 9))
    for i, c in enumerate(GLYPHS):
        im.paste(sketch(DIGITS[c], {'#': (255, 255, 255)}), (i * 6, 0))
    return im


def small(path):
    """El icono de raza a la mitad: cada 2x2 pasa a un pixel con el color que mas pesa, y el contorno se rehace."""
    big = Image.open(path).convert('RGBA')
    big = big.resize((32, 32), Image.NEAREST) if big.size != (32, 32) else big
    im = Image.new('RGBA', (16, 16))
    src, px = big.load(), im.load()
    for y in range(16):
        for x in range(16):
            four = [src[2 * x + i, 2 * y + j] for i in (0, 1) for j in (0, 1)]
            full = [c for c in four if c[3] > 127]
            if len(full) >= 2:
                lit = [c for c in full if sum(c[:3]) > 110] or full     # el contorno negro no se come los detalles
                lit = lit if len(lit) >= 2 else full
                px[x, y] = tuple(sum(c[k] for c in lit) // len(lit) for k in range(3)) + (255,)
    return im


SHEET = Image.new('RGBA', (256, 128))
PLACE = {}


def put(name, im, x, y):
    SHEET.paste(im, (x, y))
    PLACE[name] = (x, y, im.width, im.height)


FOOD = 38   # la columna que separa el hambre de la sed
high, low, both = frame(0), frame(STEP), frame(STEP, (FOOD,))
flip = Image.FLIP_LEFT_RIGHT
put('high_left', high, 0, 0), put('high_right', high.transpose(flip), 91, 0)
put('low_left', low, 0, 13), put('low_right', low.transpose(flip), 91, 13)
put('low_split', both, 0, 26)
e, g, h = romb()
put('romb', e, 0, 40), put('gems', g, 32, 40), put('glow', h, 64, 40)
put('chosen', chosen(), 96, 40), put('slot', box(22, 22), 120, 40)
put('hotbar', box(WIDE, 22, 9), 0, 72)
for n, name in enumerate(ICONS):
    put(name, sketch(*ICONS[name]), 9 * n, 95)
put('digits', digits(), 0, 105)

if __name__ == '__main__':
    os.makedirs(os.path.join(OUT, 'emblem'), exist_ok=True)
    SHEET.save(os.path.join(OUT, 'hud.png'))
    for path in glob.glob(os.path.join(GUI, 'origin', '*.png')):
        small(path).save(os.path.join(OUT, 'emblem', os.path.basename(path)))
    red = Image.new('RGBA', (128, 128))
    px = red.load()
    for y in range(128):
        for x in range(128):
            far = max(0.0, math.hypot((x - 63.5) / 64, (y - 63.5) / 64) - 0.62) / 0.79
            px[x, y] = (196, 22, 34, int(255 * min(1.0, far) ** 1.35))
    red.save(os.path.join(OUT, 'low_health.png'))
    with open(os.path.join(OUT, 'low_health.png.mcmeta'), 'w', encoding='utf-8') as f:
        f.write('{"texture": {"blur": true}}\n')
    print(PLACE)
