"""Pinta los cofres de los reinos: el privado, de laca bordo con herrajes dorados y un candado grande, y el secreto, de laca negra con una gema roja.
Mismo mapa UV que el cofre comun (64x64)."""
import os, random
from PIL import Image

DIR = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), 'src/main/resources/assets/tcorigenes/textures/entity/chest')
GOLD = [(139, 97, 28), (196, 146, 45), (236, 193, 84), (255, 226, 140)]
GEM = [(120, 8, 18), (190, 20, 34), (238, 60, 66), (255, 150, 140)]
DARK = (31, 9, 14)
LACQUER = {'private_chest': [(74, 18, 26), (88, 22, 31), (99, 27, 36), (64, 15, 23)], 'secret_chest': [(20, 17, 24), (27, 23, 32), (34, 29, 40), (15, 12, 18)]}

def face(u, v, w, h, trim=True, inner=False):
    """Una cara de tablas horizontales con marco dorado."""
    for y in range(h):
        for x in range(w):
            c = r.choice(WOOD)
            if y % 4 == 3:
                c = tuple(int(k * 0.66) for k in c)
            if inner:
                c = tuple(int(k * 0.5) for k in c)
            im.putpixel((u + x, v + y), c + (255,))
    if not trim or inner:
        return
    for x in range(w):
        for y in range(h):
            edge = min(x, w - 1 - x, y, h - 1 - y)
            corner = min(x, w - 1 - x) + min(y, h - 1 - y)
            if edge == 0:
                im.putpixel((u + x, v + y), DARK + (255,))
            if corner <= 3 and edge <= 1 or edge == 0 and (x + y) % 7 == 0:
                im.putpixel((u + x, v + y), GOLD[2 if edge == 0 else 1] + (255,))


for name, WOOD in LACQUER.items():
    r = random.Random(7)
    im = Image.new('RGBA', (64, 64))
    # tapa (alto 5) y cuerpo (alto 10): fila de arriba = cara de abajo y de arriba; despues los cuatro costados
    for v, h in ((0, 5), (19, 10)):
        face(14, v, 14, 14, inner=True)
        face(28, v, 14, 14, inner=v != 0)
        for u in (0, 14, 28, 42):
            face(u, v + 14, 14, h)
            # dos flejes dorados que bajan de la tapa al cuerpo
            for x in (3, 10):
                for y in range(h):
                    im.putpixel((u + x, v + 14 + y), GOLD[1 if y % 3 else 2] + (255,))
    # los mismos flejes y un rombo con una corona arriba de la tapa
    for y in range(14):
        for x in (3, 10):
            im.putpixel((28 + x, y), GOLD[1 if y % 3 else 2] + (255,))
    for dx, dy, c in [(6, 5, 3), (7, 5, 3), (5, 6, 2), (6, 6, 1), (7, 6, 1), (8, 6, 2), (5, 7, 2), (6, 7, 1), (7, 7, 1), (8, 7, 2), (6, 8, 3), (7, 8, 3)]:
        im.putpixel((28 + dx, dy), (GEM if name == 'secret_chest' else GOLD)[c] + (255,))
    # candado: 2 de ancho, 4 de alto, 1 de fondo, con el ojo de la cerradura
    for u in range(6):
        for v in range(5):
            if v or 1 <= u < 5:
                im.putpixel((u, v), GOLD[3 if v in (0, 4) else 2 if u % 2 else 1] + (255,))
    for u in (1, 4):
        im.putpixel((u, 2), DARK + (255,))
        im.putpixel((u, 3), DARK + (255,))
    if name == 'secret_chest':
        im.putpixel((1, 2), GEM[2] + (255,))
        im.putpixel((2, 2), GEM[3] + (255,))
    os.makedirs(DIR, exist_ok=True)
    im.save(os.path.join(DIR, name + '.png'))
