"""Pinta la ropa de los oficios: textures/entity/npc/oficio_medico.png, oficio_constructor.png y oficio_mago.png (en gris: JobLayer la tiñe con el color del reino). Las medidas de los cubos son las de JobLayer.java.

Uso:  python tools/gen_job_outfits.py
Referencias: cirujanos-barberos medievales (tabardo claro, bolso con frascos, cofia) y canteros (delantal de cuero, cinto con martillo, gorra); astrologos de corte
(tunica larga con guardas y sombrero de ala con punta caida).
"""
import os

import numpy as np
from PIL import Image

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources", "assets", "tcorigenes", "textures", "entity", "npc")
rng = np.random.default_rng(22)


class Sheet:
    def __init__(self):
        self.px = np.zeros((64, 64, 4))

    def rect(self, x, y, w, h, color, grain=7):
        n = rng.integers(-grain, grain + 1, (h, w, 1))
        self.px[y:y + h, x:x + w, :3] = np.clip(np.array(color) + n, 0, 255)
        self.px[y:y + h, x:x + w, 3] = 255

    def cube(self, u, v, w, h, d, color, grain=7):
        """Las seis caras, con la luz desde arriba. Devuelve la esquina de la cara del frente."""
        shade = lambda k: tuple(int(c * k) for c in color)
        self.rect(u + d, v, w, d, shade(1.08), grain)
        self.rect(u + d + w, v, w, d, shade(0.7), grain)
        self.rect(u, v + d, d, h, shade(0.86), grain)
        self.rect(u + d, v + d, w, h, color, grain)
        self.rect(u + d + w, v + d, d, h, shade(0.86), grain)
        self.rect(u + d + w + d, v + d, w, h, shade(0.94), grain)
        return u + d, v + d

    def cloth(self, x, y, w, h, hem):
        """Pliegues verticales, dobladillo y las puntas de abajo redondeadas."""
        for i in range(w):
            self.px[y:y + h, x + i, :3] *= (1.0, 0.95, 1.02, 0.97)[i % 4]
        self.rect(x, y + h - 1, w, 1, hem, 4)
        self.px[y + h - 1, [x, x + w - 1], 3] = 0

    def save(self, name):
        Image.fromarray(np.clip(self.px, 0, 255).astype(np.uint8), "RGBA").save(os.path.join(OUT, name))


LINEN, RED, LEATHER, DARK, IRON, WOOD, BRASS = (226, 221, 207), (168, 32, 36), (122, 78, 44), (70, 44, 27), (142, 146, 152), (134, 98, 58), (201, 161, 74)


def cross(s, x, y):
    s.rect(x + 2, y, 2, 6, RED, 5)
    s.rect(x, y + 2, 6, 2, RED, 5)


def healer():
    s = Sheet()
    for u in (0, 20):                                   # tabardo, adelante y atras
        x, y = s.cube(u, 0, 8, 16, 1, LINEN, 5)
        s.cloth(x, y, 8, 16, RED)
        cross(s, x + 1, y + 2)
        # la cara de atras de cada paño tambien se ve al caminar
        s.cloth(u + 1 + 8 + 1, y, 8, 16, RED)
        if u:
            cross(s, u + 1 + 8 + 1 + 1, y + 2)
    x, y = s.cube(0, 20, 9, 2, 7, DARK, 5)              # cinto con hebilla
    s.rect(x + 4, y, 2, 2, BRASS, 8)
    x, y = s.cube(34, 20, 2, 4, 4, LEATHER)             # bolso
    s.rect(34, y, 4, 2, DARK, 5)
    s.rect(34 + 4 + 2, y, 4, 2, DARK, 5)
    s.rect(34 + 4 + 2 + 1, y + 1, 1, 2, BRASS, 5)
    for u, color in ((48, (214, 44, 74)), (54, (70, 160, 96))):  # frascos
        x, y = s.cube(u, 20, 1, 3, 1, color, 9)
        s.rect(u, y, 4, 1, WOOD, 5)
    x, y = s.cube(0, 34, 9, 4, 9, LINEN, 5)             # cofia
    s.rect(0, y + 3, 36, 1, (196, 188, 170), 4)
    s.rect(x + 4, y, 1, 3, RED, 4)
    s.rect(x + 3, y + 1, 3, 1, RED, 4)
    s.save("oficio_medico.png")


def mage():
    s = Sheet()
    cloth, pale, dim = (214, 214, 220), (252, 250, 240), (150, 150, 160)
    for u in (0, 20):                                   # tunica hasta los tobillos, con guarda y una estrella al frente
        x, y = s.cube(u, 0, 9, 19, 1, cloth, 5)
        for px in (x, u + 1 + 9 + 1):
            s.cloth(px, y, 9, 19, pale)
            s.rect(px, y + 16, 9, 1, dim, 4)
            s.rect(px, y + 15, 9, 1, pale, 4)
            s.rect(px + 4, y, 1, 15, pale, 4)
            for dx, dy in ((0, 0), (-1, 1), (0, 1), (1, 1), (0, 2)):
                s.rect(px + 4 + dx, y + 4 + dy, 1, 1, (255, 255, 255), 0)
    x, y = s.cube(40, 0, 1, 9, 7, cloth, 5)             # los costados de la falda
    s.rect(40, y + 8, 16, 1, pale, 4)
    x, y = s.cube(0, 20, 9, 2, 7, dim, 5)               # faja
    s.rect(x + 3, y, 3, 2, pale, 4)
    s.cube(0, 30, 12, 1, 12, cloth, 5)                  # ala, copa y punta del sombrero
    x, y = s.cube(0, 44, 8, 4, 8, cloth, 5)
    s.rect(0, y + 2, 32, 2, dim, 4)
    s.rect(x + 3, y + 2, 2, 2, (255, 255, 255), 0)
    s.cube(32, 44, 5, 4, 5, cloth, 5)
    s.cube(52, 44, 2, 3, 2, pale, 5)
    s.save("oficio_mago.png")


def builder():
    s = Sheet()
    x, y = s.cube(0, 0, 8, 15, 1, LEATHER, 8)           # delantal
    s.cloth(x, y, 8, 15, DARK)
    s.rect(x + 1, y + 9, 6, 3, (104, 64, 35), 5)        # bolsillo
    s.rect(x + 1, y + 9, 6, 1, DARK, 4)
    s.rect(x + 3, y + 8, 1, 2, (222, 214, 190), 4)      # tiza
    s.px[y:y + 2, [x, x + 7], 3] = 0                    # pechera mas angosta
    x, y = s.cube(0, 20, 9, 2, 7, DARK, 5)
    s.rect(x + 3, y, 3, 2, IRON, 8)
    x, y = s.cube(34, 20, 2, 3, 3, LEATHER)             # morral de clavos
    s.rect(34, y, 10, 1, DARK, 4)
    s.cube(46, 20, 1, 6, 1, WOOD)                       # martillo
    s.cube(20, 0, 2, 2, 4, IRON, 9)
    x, y = s.cube(0, 34, 9, 3, 9, (150, 116, 62), 6)    # gorra con visera
    s.rect(0, y + 2, 36, 1, (96, 70, 38), 4)
    s.cube(0, 48, 8, 1, 3, (118, 88, 47), 5)
    s.save("oficio_constructor.png")


healer()
builder()
mage()
