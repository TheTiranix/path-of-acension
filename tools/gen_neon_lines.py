"""Chapas del Synthetic Wasteland con una linea de neon que sigue de un bloque al otro: la chapa de siempre, un surco oscuro y el tubo adentro. Salen de nuestras texturas."""
import os
from PIL import Image

D = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), 'src/main/resources/assets/tcorigenes/textures/block/realm')
for name, base, dim, lit, hot in (('alloy_neon_cyan', 'alloy_plating', (20, 120, 140), (70, 235, 245), (225, 255, 255)),
                                  ('alloy_neon_magenta', 'alloy_plating', (130, 20, 110), (250, 80, 215), (255, 225, 250)),
                                  ('rusted_neon_amber', 'rusted_plating', (150, 70, 10), (255, 170, 45), (255, 240, 190))):
    im = Image.open(os.path.join(D, base + '.png')).convert('RGBA')
    w = im.width
    im = im.crop((0, 0, w, w))
    k = w // 16
    glow = Image.new('RGBA', im.size)
    for x in range(w):
        u = x // k
        for y in range(5 * k, 11 * k):
            v = y // k
            r, g, b, a = im.getpixel((x, y))
            if v in (5, 10):
                im.putpixel((x, y), (min(255, r + 26), min(255, g + 26), min(255, b + 26), 255) if v == 10 else (r // 2, g // 2, b // 2, 255))
            elif v in (6, 9):
                im.putpixel((x, y), (18, 16, 20, 255))
            else:
                color = dim if u in (0, 15) else hot if v == 7 and u % 5 != 2 else lit  # en las puntas, los sujetadores
                im.putpixel((x, y), (*color, 255))
                glow.putpixel((x, y), (*color, 255))
    im.save(os.path.join(D, name + '.png'))
    glow.save(os.path.join(D, name + '_glow.png'))
Image.new('RGBA', (16, 16)).save(os.path.join(D, 'vacio_glow.png'))
