"""Iconos de los arcanes, la moneda de los reinos: una moneda vista de tres cuartos, con el canto a la vista, y un sello distinto por metal.

La de cosmisium es un pedazo de cielo del espacio que gira despacio (animada).
"""
import math, os, random
from PIL import Image

OUT = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), 'src/main/resources/assets/tcorigenes/textures/item')
# borde oscuro, sombra, medio, claro, brillo
METALS = {
    'bronze': ((58, 26, 14), (122, 62, 30), (178, 102, 52), (218, 148, 84), (250, 208, 150)),
    'silver': ((38, 42, 56), (96, 104, 124), (152, 162, 180), (204, 212, 224), (250, 252, 255)),
    'gold': ((82, 44, 8), (168, 104, 18), (226, 162, 36), (250, 210, 84), (255, 246, 188)),
    'diamond': ((10, 54, 66), (28, 126, 140), (70, 194, 200), (150, 236, 232), (238, 255, 252)),
}
# el sello: # es lo que resalta, o lo hundido
SEALS = {
    'bronze': ('...#...', '..###..', '...#...', '...#...', '..###..'),              # espada
    'silver': ('..###..', '.##....', '.#.....', '.##....', '..###..'),              # luna
    'gold': ('#..#..#', '##.#.##', '#######', '#.#.#.#', '#######'),                # corona
    'diamond': ('..###..', '.#####.', '..###..', '...#...', '.......'),             # gema
    'cosmisium': ('...#...', '...#...', '.#####.', '...#...', '...#...'),           # estrella
}


def face():
    """Los pixeles de la cara y los del canto: un disco de 12 con 2 de espesor abajo."""
    disc = {(x, y) for x in range(16) for y in range(16) if (x - 7.5) ** 2 + ((y - 6.5) * 1.04) ** 2 <= 37.5}
    edge = {(x, y + d) for x, y in disc for d in (1, 2)} - disc
    return disc, edge


DISC, EDGE = face()


def near(x, y, group):
    return all((x + dx, y + dy) in group for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)))


def coin(name, colors, sky=None):
    dark, low, mid, high, shine = colors
    im = Image.new('RGBA', (16, 16))
    for x, y in EDGE:
        under = (x, y + 1) not in EDGE
        im.putpixel((x, y), (*(dark if under or (x, y + 1) not in EDGE | DISC else low if x % 2 else mid), 255))
    for x, y in DISC:
        rim = not near(x, y, DISC)
        light = (7.5 - x) * 0.55 + (6.5 - y) * 0.8  # la luz viene de arriba a la izquierda
        if rim:
            color = shine if light > 5.2 else high if light > 1.5 else mid if light > -2.5 else low
        else:
            groove = not all(near(x + dx, y + dy, DISC) for dx, dy in ((0, 0), (1, 0), (-1, 0), (0, 1), (0, -1)))
            color = (low if light > 0 else mid) if groove else mid if light > -2.2 else low
            if sky and not groove:
                color = sky(x, y)
        im.putpixel((x, y), (*color, 255))
    for j, row in enumerate(SEALS[name]):
        for i, c in enumerate(row):
            if c == '#':
                x, y = 4 + i, 4 + j
                im.putpixel((x, y), (*(shine if i + j < 5 else high), 255))
                if j + 1 >= len(SEALS[name]) or SEALS[name][j + 1][i] != '#':
                    if (x, y + 1) in DISC and near(x, y + 1, DISC) and not sky:
                        im.putpixel((x, y + 1), (*low, 255))
    return im


for metal, colors in METALS.items():
    coin(metal, colors).save(os.path.join(OUT, f'arcan_{metal}.png'))

FRAMES = 24
COSMOS = ((14, 6, 34), (52, 24, 98), (112, 62, 176), (190, 132, 238), (250, 232, 255))
rnd = random.Random(7)
STARS = [(rnd.uniform(0, 6.28), rnd.uniform(1.2, 5.2), rnd.random()) for _ in range(9)]
strip = Image.new('RGBA', (16, 16 * FRAMES))
for f in range(FRAMES):
    turn = f / FRAMES * math.tau

    def sky(x, y):
        dx, dy = x - 7.5, y - 6.5
        far, angle = math.hypot(dx, dy), math.atan2(dy, dx)
        arm = 0.5 + 0.5 * math.sin(angle * 2 + far * 0.85 - turn)  # dos brazos de galaxia
        cloud = arm * max(0.0, 1.0 - far / 7.0)
        base = (12 + 150 * cloud * (0.6 + 0.4 * math.sin(far)), 8 + 60 * cloud + 26 * arm, 40 + 170 * cloud)
        for a, r, phase in STARS:
            sx, sy = 7.5 + math.cos(a + turn) * r, 6.5 + math.sin(a + turn) * r
            if round(sx) == x and round(sy) == y:
                base = (180 + 70 * math.sin(turn * 2 + phase * 6), 220, 255)
        return tuple(max(0, min(255, int(v))) for v in base)

    strip.paste(coin('cosmisium', COSMOS, sky), (0, 16 * f))
strip.save(os.path.join(OUT, 'arcan_cosmisium.png'))
with open(os.path.join(OUT, 'arcan_cosmisium.png.mcmeta'), 'w', newline='\n') as out:
    out.write('{ "animation": { "frametime": 3, "interpolate": true } }\n')

