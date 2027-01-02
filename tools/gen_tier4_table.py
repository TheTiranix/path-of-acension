"""Las texturas de la mesa de nivel 4 (modelo: tools/block_models/tier4_crafting_table.bbmodel, hecho en Blockbench): metal oscuro con remaches, oro, la tapa con su grilla y la energia, que late."""
import math
import os
import random

from PIL import Image

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources', 'assets', 'testamentodelacarne', 'textures', 'block')
FRAMES = 12


def mix(a, b, t):
    return tuple(round(x + (y - x) * t) for x, y in zip(a, b))


def metal():
    random.seed(4)
    im = Image.new('RGBA', (16, 16))
    px = im.load()
    for y in range(16):
        for x in range(16):
            v = random.random() * 0.25 + (0.35 if y in (0, 8) else 0.0) - (0.35 if y in (7, 15) else 0.0) + (0.2 if x == 0 else 0.0) - (0.2 if x == 15 else 0.0)
            px[x, y] = mix((44, 36, 58), (88, 76, 108), min(1.0, max(0.0, 0.3 + v))) + (255,)
    for x, y in ((2, 2), (13, 2), (2, 10), (13, 10)):
        px[x, y], px[x, y + 1] = (150, 138, 172, 255), (26, 20, 36, 255)
    return im


def gold():
    im = Image.new('RGBA', (16, 16))
    px = im.load()
    for y in range(16):
        for x in range(16):
            t = (x + y) % 8
            px[x, y] = ((255, 231, 140) if t < 1 else (240, 198, 78) if t < 3 else (216, 168, 50) if t < 6 else (170, 122, 30)) + (255,)
    return im


def top(glow):
    """La tapa: cinco por cinco casillas grabadas entre canales de energia, y un sello en el medio. glow: solo los canales."""
    im = Image.new('RGBA', (16, 16))
    px = im.load()
    for y in range(16):
        for x in range(16):
            edge = min(x, y, 15 - x, 15 - y)
            line = edge >= 2 and ((x - 2) % 3 == 2 and x < 13 or (y - 2) % 3 == 2 and y < 13) or edge == 1
            seal = abs(abs(x - 7.5) + abs(y - 7.5) - 3) < 0.6
            if edge == 0:
                c = (216, 168, 50) if (x + y) % 5 else (255, 231, 140)
            elif line or seal:
                c = glow
            else:
                c = (52, 42, 70) if (x % 3, y % 3) != (2, 2) else (78, 64, 102)
            px[x, y] = c + (255,)
    return im


def energy(t):
    """El cristal: facetas claras y oscuras que se corren con el tiempo."""
    im = Image.new('RGBA', (16, 16))
    px = im.load()
    for y in range(16):
        for x in range(16):
            v = 0.5 + 0.5 * math.sin((x * 0.7 + y * 0.45) - t * 2 * math.pi) * 0.6 + 0.2 * math.sin(x * 1.9 - y * 0.8)
            c = mix((96, 44, 210), (92, 226, 255), min(1.0, max(0.0, v)))
            px[x, y] = (mix(c, (255, 255, 255), 0.55) if (x + 2 * y) % 11 == 0 else c) + (255,)
    return im


def strip(frame):
    im = Image.new('RGBA', (16, 16 * FRAMES))
    for f in range(FRAMES):
        im.paste(frame(f / FRAMES), (0, 16 * f))
    return im


if __name__ == '__main__':
    metal().save(os.path.join(OUT, 'tier4_table_metal.png'))
    gold().save(os.path.join(OUT, 'tier4_table_gold.png'))
    animated = {'tier4_table_top': lambda t: top(mix((70, 120, 230), (130, 244, 255), 0.5 + 0.5 * math.sin(t * 2 * math.pi))), 'tier4_table_energy': energy}
    for name, frame in animated.items():
        strip(frame).save(os.path.join(OUT, name + '.png'))
        with open(os.path.join(OUT, name + '.png.mcmeta'), 'w', encoding='utf-8') as f:
            f.write('{"animation": {"frametime": 3, "interpolate": true}}\n')
