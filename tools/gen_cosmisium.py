# Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
"""La mena, la esquirla y la gema de cosmisium: un pedazo de cielo, azul y violeta, con estrellas que titilan y un brillo que lo cruza. Todo animado (.mcmeta)."""
import json
import math
import os
import random
from PIL import Image

TEX = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), 'src/main/resources/assets/tcorigenes/textures')
FRAMES = 16
VIOLET, BLUE, DEEP, PALE = (150, 62, 226), (46, 116, 240), (26, 16, 84), (206, 226, 255)


def mix(a, b, t):
    t = max(0.0, min(1.0, t))
    return tuple(a[i] + (b[i] - a[i]) * t for i in range(3))


def paint(x, y, frame, light, cool):
    """light: cuanta luz le da a esa cara, de 0 a 1; cool: 0 violeta, 1 azul."""
    turn = frame / FRAMES * 2 * math.pi
    cloud = 0.5 + 0.5 * math.sin(x * 0.7 - y * 0.45 + turn) * math.cos(x * 0.3 + y * 0.6 - turn)
    color = mix(DEEP, mix(VIOLET, BLUE, cool * 0.75 + 0.35 * cloud), 0.25 + 0.75 * light)
    return mix(color, PALE, max(0.0, light - 0.72) * 2.4)


def finish(frames, path, still=3):
    strip = Image.new('RGBA', (16, 16 * len(frames)))
    for i, frame in enumerate(frames):
        strip.paste(frame, (0, 16 * i))
    strip.save(path)
    with open(path + '.mcmeta', 'w', encoding='utf8') as out:
        json.dump({'animation': {'frametime': still, 'interpolate': True}}, out, indent=2)


# cada letra es una cara de la talla: cuanta luz recibe y de que color es; '#' el filo
FACES = {'t': (0.95, 0.9), 'a': (0.78, 0.75), 'b': (0.60, 0.25), 'c': (0.86, 0.15), 'd': (0.42, 0.9), 'e': (0.62, 0.6), 'f': (0.34, 0.1), 'g': (0.22, 0.5)}
GEM = ['................', '................', '....########....', '...#aattttcc#...', '..#aaattttccc#..', '.#aaaabttebccc#.', '.#ddddbbeeffff#.', '.##############.', '.#ddddeeeeffff#.',
       '..#dddbeeefff#..', '...#dddeeeff#...', '....#ddeegf#....', '.....#deeg#.....', '......#eg#......', '.......##.......', '................']
SHARD = ['................', '...........##...', '..........#ta#..', '.........#tac#..', '........#taac#..', '........#abcf#..', '.......#aabcf#..', '.......#abccf#..', '......#dabcf#...', '......#dbeff#...',
         '..##..#deefg#...', '.#ta#..#deg#....', '.#tac#.#deg#....', '.#dbf#..#g#.....', '..#dg#...#......', '...##...........']


def stone(rows, seed):
    rnd = random.Random(seed)
    inside = [(x, y) for y, row in enumerate(rows) for x, c in enumerate(row) if c not in '.#']
    stars = [(*rnd.choice(inside), rnd.randrange(FRAMES)) for _ in range(6)]
    frames = []
    for frame in range(FRAMES):
        im = Image.new('RGBA', (16, 16))
        sweep = frame / FRAMES * 46 - 8  # el brillo cruza en diagonal y despues descansa
        for y, row in enumerate(rows):
            for x, c in enumerate(row):
                if c == '.':
                    continue
                if c == '#':
                    up = y < 7 and x + y < 14
                    color = mix((70, 54, 176), (150, 178, 255), 0.75 if up else 0.05)
                else:
                    color = paint(x, y, frame, *FACES[c])
                shine = max(0.0, 1.0 - abs(x + y - sweep) / 1.8)
                im.putpixel((x, y), (*(int(v) for v in mix(color, (255, 255, 255), 0.85 * shine)), 255))
        for x, y, when in stars:
            glow = max(0.0, math.cos((frame - when) / FRAMES * 2 * math.pi)) ** 5
            if glow > 0.02:
                im.putpixel((x, y), (*(int(v) for v in mix(im.getpixel((x, y))[:3], (255, 255, 255), glow)), 255))
        frames.append(im)
    return frames


finish(stone(GEM, 5), os.path.join(TEX, 'item/cosmisium.png'))
finish(stone(SHARD, 9), os.path.join(TEX, 'item/cosmisium_shard.png'))

# la mena: cristales clavados en la roca; lo que brilla va aparte y cada uno late a su tiempo
rock, rnd = Image.new('RGBA', (16, 16)), random.Random(11)
for x in range(16):
    for y in range(16):
        v = 30 + int(12 * math.sin(x * 0.9 + 2 * math.sin(y * 0.7))) + rnd.randint(-6, 6)
        rock.putpixel((x, y), (v + 6, v, v + 8, 255))
CRYSTALS = ((4, 4, 2.6, 0.9, 0), (11, 5, 2.9, 0.1, 5), (5, 11, 2.7, 0.3, 9), (12, 12, 2.2, 1.0, 12), (8, 8, 1.2, 0.6, 3))
spots = {}
for cx, cy, r, cool, when in CRYSTALS:
    for x in range(16):
        for y in range(16):
            d = abs(x - cx) * 1.1 + abs(y - cy) * 0.85
            if d <= r:
                spots[(x, y)] = (1 - d / r, cool, when, x + y < cx + cy)
            elif d <= r + 1.1 and (x, y) not in spots:
                rock.putpixel((x, y), (12, 8, 26, 255))
frames = []
for frame in range(FRAMES):
    im = Image.new('RGBA', (16, 16))
    for (x, y), (core, cool, when, lit) in spots.items():
        beat = 0.5 + 0.5 * math.cos((frame - when) / FRAMES * 2 * math.pi)
        color = paint(x, y, frame, min(1.0, 0.35 + 0.35 * core + (0.18 if lit else 0.0) + 0.30 * beat * core), cool)
        im.putpixel((x, y), (*(int(v) for v in color), 255))
    frames.append(im)
for (x, y) in spots:
    rock.putpixel((x, y), frames[0].getpixel((x, y)))
rock.save(os.path.join(TEX, 'block/cosmisium_ore.png'))
finish(frames, os.path.join(TEX, 'block/cosmisium_ore_glow.png'), 4)
