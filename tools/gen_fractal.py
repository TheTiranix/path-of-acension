# La luz que recorre la hoja de Final Fractal: una capa animada nuestra, encima de la textura de Cataclysm (que no se toca ni se copia: de ella solo se mira que pixeles son la hoja).
# Uso: python tools/gen_fractal.py <final_fractal.png de Cataclysm>
import colorsys
import json
import math
import os
import random
import sys
from PIL import Image

ASSETS = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources', 'assets')
SIZE, FRAMES = 32, 24
source = Image.open(sys.argv[1]).convert('RGBA')
solid = {(x, y) for x in range(SIZE) for y in range(SIZE) if source.getpixel((x, y))[3] > 40}
# la hoja es lo turquesa de arriba a la derecha; lo demas es la guarda y el mango
blade = {(x, y) for x, y in solid if x - y > -6 and sum(source.getpixel((x, y))[:3]) > 220}
aura = {(x + dx, y + dy) for x, y in blade for dx in (-1, 0, 1) for dy in (-1, 0, 1)} - solid
aura = {p for p in aura if 0 <= p[0] < SIZE and 0 <= p[1] < SIZE}
low, high = min(x - y for x, y in blade), max(x - y for x, y in blade)
dice = random.Random(7)
spots = [(dice.randint(8, 30), dice.randint(1, 24), dice.randrange(FRAMES)) for _ in range(40)]
spots = [s for s in spots if (s[0], s[1]) not in solid and min(abs(s[0] - x) + abs(s[1] - y) for x, y in blade) in (2, 3, 4, 5)][:9]
strip = Image.new('RGBA', (SIZE, SIZE * FRAMES))


def color(phase, white):
    r, g, b = colorsys.hsv_to_rgb((0.52 + 0.42 * (0.5 + 0.5 * math.sin(phase))) % 1.0, 0.55 * (1 - white), 1.0)
    return int(r * 255), int(g * 255), int(b * 255)


for f in range(FRAMES):
    turn = f / FRAMES
    for x, y in blade:
        along = (x - y - low) / (high - low)
        glow = 0.0
        for wave, width in ((turn, 0.10), (turn + 0.5, 0.05)):  # un golpe de luz ancho y otro fino, que salen de la guarda y se van por la punta
            off = abs((along - wave * 1.3 + 0.15 + 0.65) % 1.3 - 0.65)
            glow = max(glow, math.exp(-(off / width) ** 2))
        base = 0.16 + 0.10 * math.sin(2 * math.pi * (turn + along))
        alpha = min(1.0, base + 0.85 * glow)
        strip.putpixel((x, y + f * SIZE), color(2 * math.pi * (turn + along * 0.8), glow * 0.8) + (int(alpha * 235),))
    for x, y in aura:
        along = (x - y - low) / (high - low)
        alpha = 0.26 + 0.20 * math.sin(2 * math.pi * (turn * 2 - along * 1.5))
        strip.putpixel((x, y + f * SIZE), color(2 * math.pi * (turn + along * 0.8) + 1.2, 0.15) + (int(max(0, alpha) * 255),))
    for x, y, start in spots:  # chispas: aparecen, abren en cruz y se apagan
        age = (f - start) % FRAMES
        for dx, dy, when, strength in ((0, 0, (0, 1, 2, 3, 4), 255), (1, 0, (1, 2, 3), 170), (-1, 0, (1, 2, 3), 170), (0, 1, (1, 2, 3), 170), (0, -1, (1, 2, 3), 170)):
            at = (x + dx, y + dy)
            if age in when and at not in solid and 0 <= at[0] < SIZE and 0 <= at[1] < SIZE:
                strip.putpixel((at[0], at[1] + f * SIZE), color(x * 0.7, 0.6) + (strength,))

folder = os.path.join(ASSETS, 'tcorigenes', 'textures', 'item')
strip.save(os.path.join(folder, 'final_fractal_light.png'))
with open(os.path.join(folder, 'final_fractal_light.png.mcmeta'), 'w', newline='\n') as out:
    json.dump({'animation': {'frametime': 2, 'interpolate': True}}, out)
