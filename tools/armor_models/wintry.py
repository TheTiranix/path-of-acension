"""La armadura wintry: la forma de una armadura comun, con placas oscuras y filos de hielo que brillan, hermana de la fiery de Twilight Forest.

Uso:  python tools/armor_models/wintry.py [vista.png]
Salida: textures/models/armor/wintry_layer_1.png y 2, y los iconos item/wintry_{helmet,chestplate,leggings,boots}.png.
"""
import os
import random
import sys

from PIL import Image

TEX = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..', 'src', 'main', 'resources', 'assets', 'testamentodelacarne', 'textures')
# w: filo blanco; o: hielo vivo; c: hielo apagado; #: placa oscura; +: placa con reflejo
COLORS = {'w': (240, 252, 255), 'o': (132, 220, 250), 'c': (72, 150, 205), '+': (44, 76, 116), '#': (25, 44, 74)}
HEAD_FRONT = ('owwwwwwo', 'w#+oo+#w', 'o##oo##o', 'oo.oo.oo', 'c......c', 'o......o', '........', '........')
HEAD_SIDE = ('owwwwwwo', 'o#+##+#o', 'o#o##o#o', 'o#o##o#o', 'c+#++#+c', 'oo####oo', '.oooooo.', '........')
HEAD_BACK = ('owwwwwwo', 'o#+##+#o', 'o#o##o#o', 'o#o##o#o', 'c+#oo#+c', 'o##oo##o', 'oooooooo', '........')
HEAD_TOP = ('oowwwwoo', 'o#+oo+#o', 'o##oo##o', 'w#+oo+#w', 'w#+oo+#w', 'o##oo##o', 'o#+oo+#o', 'oowwwwoo')
CHEST_FRONT = ('ww....ww', 'o#o..o#o', 'o+#oo#+o', 'o##ww##o', 'c#+##+#c', 'co#oo#oc', 'o#o##o#o', 'o##oo##o', 'co#++#oc', '.o#oo#o.', '.co##oc.', '..oooo..')
CHEST_BACK = ('wwooooww', 'o#+##+#o', 'o+#oo#+o', 'o##oo##o', 'c#+oo+#c', 'co#oo#oc', 'o##oo##o', 'o#+oo+#o', 'co#oo#oc', '.o####o.', '.oooooo.', '........')
CHEST_SIDE = ('....', '....', '.oo.', 'o##o', 'o++o', 'c##c', 'o##o', 'o++o', 'c##c', 'oooo', '....', '....')
PAD = ('wwww', 'o++o', 'o##o', 'c+#c', 'o##o', 'oooo', '.cc.', '....', '....', '....', '....', '....')
PAD_TOP = ('owwo', 'w##w', 'w##w', 'owwo')
BOOT = ('....', '....', '....', '....', '....', '....', 'wwww', 'o##o', 'c++c', 'o##o', 'o+#o', 'oooo')
SOLE = ('c##c', '####', '####', 'c##c')
BELT = ('........',) * 7 + ('oooooooo', 'o+#ww#+o', 'o##oo##o', 'oooooooo', '........')
BELT_SIDE = ('....',) * 7 + ('oooo', 'o++o', 'o##o', 'oooo', '....')
THIGH = ('oooo', 'o##o', 'c+#c', 'o##o', 'owwo', 'o++o', 'cooc'.replace(' ', 'o'), 'o##o', 'c+#c', 'oooo', '....', '....')


def put(image, art, x, y, rng):
    for dy, row in enumerate(art):
        for dx, mark in enumerate(row):
            if mark != '.':
                k = 1 + rng.uniform(-.07, .07) * (mark in '#+')
                image.putpixel((x + dx, y + dy), tuple(min(255, round(c * k)) for c in COLORS[mark]) + (255,))


def box(image, u, v, w, d, front, side, back, top=None, bottom=None, rng=None):
    """Una caja en el orden de siempre: arriba y abajo; derecha, frente, izquierda y espalda."""
    if top:
        put(image, top, u + d, v, rng)
    if bottom:
        put(image, bottom, u + d + w, v, rng)
    for art, x in ((side, 0), (front, d), (side, d + w), (back, 2 * d + w)):
        put(image, art, u + x, v + d, rng)


def icon(name, art):
    """El icono: el dibujo va por la mitad izquierda y se espeja."""
    image, rng = Image.new('RGBA', (16, 16)), random.Random(name)
    put(image, [row + row[::-1] for row in art], 0, 0, rng)
    image.save(os.path.join(TEX, f'item/wintry_{name}.png'))
    return image


def main():
    rng = random.Random(7)
    outer, inner = Image.new('RGBA', (64, 32)), Image.new('RGBA', (64, 32))
    box(outer, 0, 0, 8, 8, HEAD_FRONT, HEAD_SIDE, HEAD_BACK, HEAD_TOP, rng=rng)
    box(outer, 16, 16, 8, 4, CHEST_FRONT, CHEST_SIDE, CHEST_BACK, rng=rng)
    box(outer, 40, 16, 4, 4, PAD, PAD, PAD, PAD_TOP, rng=rng)
    box(outer, 0, 16, 4, 4, BOOT, BOOT, BOOT, bottom=SOLE, rng=rng)
    box(inner, 16, 16, 8, 4, BELT, BELT_SIDE, BELT, rng=rng)
    box(inner, 0, 16, 4, 4, THIGH, THIGH, THIGH, rng=rng)
    outer.save(os.path.join(TEX, 'models/armor/wintry_layer_1.png'))
    inner.save(os.path.join(TEX, 'models/armor/wintry_layer_2.png'))
    none = '........'
    icons = [
        icon('helmet', (none, none, none, '....owww', '...o#++#', '..o#+##o', '..o##+#o', '..o#+##o', '..o###oo', '..o##ooo', '..o#o...', '..o#o...', '..ooo...', none, none, none)),
        icon('chestplate', (none, '..owww..', '.o#++#w.', '.o###+#w', 'o##+###+', 'o#+##o##', 'oo##oo#+', '.oooo###', '...o#+#o', '...o##+o', '...o#+##', '...o##+#', '...o####', '...coooo', none, none)),
        icon('leggings', (none, '...owwww', '...o#+##', '...o##+#', '...o#+#o', '...o##oo', '...o#+o.', '...o##o.', '...o#+o.', '...o##o.', '...o#+o.', '...o##o.', '...o##o.', '...cooo.', none, none)),
        icon('boots', (none, none, none, '..owww..', '..o#+o..', '..o##o..', '..o#+o..', '..o##o..', '.o#+#o..', 'o#+##o..', 'o####o..', 'cooooo..', none, none, none, none)),
    ]
    if len(sys.argv) > 1:
        sheet = Image.new('RGBA', (1100, 560), (104, 110, 122, 255))
        for i, image in enumerate((outer, inner)):
            sheet.alpha_composite(image.resize((512, 256), 0), (10 + i * 540, 10))
        for i, image in enumerate(icons):
            sheet.alpha_composite(image.resize((192, 192), 0), (10 + i * 210, 300))
        sheet.save(sys.argv[1])


if __name__ == '__main__':
    main()
