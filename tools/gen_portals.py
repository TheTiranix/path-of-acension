"""Cristal del crepusculo, idolo primigenio, marco y portal de Primal Caves, y la pantalla de 9x9 de la mesa celestial: texturas, modelos y botin.

Uso:  python tools/gen_portals.py [carpeta donde dejar una vista previa]
"""
import json
import math
import os
import random
import sys

from PIL import Image

RES = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), 'src/main/resources')
rnd = random.Random(53)


def write(path, data):
    path = os.path.join(RES, path)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf8', newline='\n') as out:
        json.dump(data, out, indent=2)
        out.write('\n')


def save(path, image):
    path = os.path.join(RES, path)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    image.save(path)


def shade(color, k):
    return tuple(max(0, min(255, int(v * k))) for v in color)


def mix(a, b, t):
    return tuple(int(x + (y - x) * t) for x, y in zip(a, b))


def sprite(rows, palette):
    image = Image.new('RGBA', (16, 16))
    for y, row in enumerate(rows):
        for x, c in enumerate(row):
            if c in palette:
                image.putpixel((x, y), palette[c] + (255,))
    return image


# ---- cristal del crepusculo: atardecer arriba, noche abajo, la luz partida al medio
CRYSTAL = ['................',
           '.......oo.......',
           '......oLLo......',
           '......oLlo......',
           '...o.oLLllo.....',
           '..oPooLLlloo.o..',
           '..oPpoLLlloPoPo.',
           '..oPpoLLlloPpPo.',
           '..oPpoLLlloPppo.',
           '...oPoLLlloPpo..',
           '...oPpoLlloPpo..',
           '....oPoLloPpo...',
           '.....ooLloooo...',
           '......oLlo......',
           '.......oo.......',
           '................']
SKY = [(255, 214, 120), (255, 158, 84), (232, 92, 120), (150, 66, 178), (72, 48, 150), (34, 30, 96)]
crystal = Image.new('RGBA', (16, 16))
for y, row in enumerate(CRYSTAL):
    t = max(0.0, min(0.999, (y - 1) / 13)) * (len(SKY) - 1)
    sky = mix(SKY[int(t)], SKY[int(t) + 1], t - int(t))
    for x, c in enumerate(row):
        if c == '.':
            continue
        color = {'o': shade(sky, 0.34), 'L': shade(sky, 1.16), 'l': shade(sky, 0.80), 'P': (184, 132, 236), 'p': (122, 74, 190)}[c]
        crystal.putpixel((x, y), color + (255,))
for x, y in ((7, 3), (6, 6), (7, 9), (3, 6), (12, 6)):
    crystal.putpixel((x, y), (255, 246, 226, 255))
save('assets/tcorigenes/textures/item/twilight_crystal.png', crystal)

# ---- idolo primigenio: figura tosca de piedra, con ojos de esmeralda y ocre en el vientre
IDOL = ['................',
        '....oo....oo....',
        '...oSo.oo.oSo...',
        '...oSSoSSoSSo...',
        '...oSSSSSSDDo...',
        '...oSGGSSGGDo...',
        '...oSGgSSGgDo...',
        '...oSSSkkSDDo...',
        '....okkkkkko....',
        '...oSSSSSSDDo...',
        '..oSSoRRRRoDDo..',
        '..oSooRrrRooDo..',
        '..oSSoRrRRoDDo..',
        '...ooSSSSDDoo...',
        '...oSSSooSDDo...',
        '...oooo..oooo...']
save('assets/tcorigenes/textures/item/idolo_primigenio.png', sprite(IDOL, {
    'o': (30, 28, 32), 'S': (132, 124, 116), 'D': (92, 86, 86), 'G': (70, 232, 130), 'g': (20, 140, 74), 'k': (44, 38, 40), 'R': (206, 112, 48), 'r': (150, 66, 30)}))

# ---- marco: roca oscura con una espiral pintada en ocre y vetas verdes
frame = Image.new('RGBA', (16, 16))
for y in range(16):
    for x in range(16):
        k = 0.82 + 0.3 * rnd.random()
        edge = x in (0, 15) or y in (0, 15)
        frame.putpixel((x, y), shade((62, 60, 68), k * (0.62 if edge else 1.0)) + (255,))
for i in range(70):
    a = i / 70 * math.pi * 4.6
    r = 0.6 + a * 0.40
    x, y = int(round(7.5 + r * math.cos(a))), int(round(7.5 + r * math.sin(a)))
    if 0 < x < 15 and 0 < y < 15:
        frame.putpixel((x, y), shade((214, 122, 52), 0.8 + 0.3 * rnd.random()) + (255,))
for x, y in ((2, 2), (3, 2), (2, 3), (13, 13), (12, 13), (13, 12), (2, 13), (13, 2)):
    frame.putpixel((x, y), (64, 214, 122, 255))
save('assets/tcorigenes/textures/block/primal_frame.png', frame)

# ---- portal: remolino verde y ambar, 16 cuadros
FRAMES = 16
portal = Image.new('RGBA', (16, 16 * FRAMES))
for f in range(FRAMES):
    phase = f / FRAMES * math.tau
    for y in range(16):
        for x in range(16):
            u, v = x / 16 * math.tau, y / 16 * math.tau
            w = math.sin(u + 1.4 * math.sin(v + phase)) + math.sin(v * 2 - phase + 1.2 * math.cos(u))
            t = (w + 2) / 4
            color = mix((14, 58, 44), (92, 226, 128), t) if t < 0.78 else mix((92, 226, 128), (255, 214, 116), (t - 0.78) / 0.22)
            portal.putpixel((x, y + f * 16), color + (int(150 + 70 * t),))
save('assets/tcorigenes/textures/block/primal_portal.png', portal)
write('assets/tcorigenes/textures/block/primal_portal.png.mcmeta', {'animation': {'frametime': 2, 'interpolate': True}})

for name in ('twilight_crystal', 'idolo_primigenio'):
    write(f'assets/tcorigenes/models/item/{name}.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'tcorigenes:item/{name}'}})
write('assets/tcorigenes/blockstates/primal_frame.json', {'variants': {'': {'model': 'tcorigenes:block/primal_frame'}}})
write('assets/tcorigenes/models/block/primal_frame.json', {'parent': 'minecraft:block/cube_all', 'textures': {'all': 'tcorigenes:block/primal_frame'}})
write('assets/tcorigenes/blockstates/primal_portal.json', {'variants': {'axis=x': {'model': 'tcorigenes:block/primal_portal_ns'}, 'axis=z': {'model': 'tcorigenes:block/primal_portal_ew'}}})
for side in ('ns', 'ew'):
    write(f'assets/tcorigenes/models/block/primal_portal_{side}.json', {'parent': f'minecraft:block/nether_portal_{side}', 'render_type': 'minecraft:translucent',
                                                                        'textures': {'particle': 'tcorigenes:block/primal_portal', 'portal': 'tcorigenes:block/primal_portal'}})
write('data/tcorigenes/loot_tables/blocks/primal_frame.json', {'type': 'minecraft:block', 'pools': []})   # se levanta con el idolo: no se junta

# ---- pantalla de 9x9: noche con filos de plata y oro, la grilla a la izquierda y el inventario a la derecha
W, H = 352, 190
gui = Image.new('RGBA', (512, 256))
for y in range(H):
    for x in range(W):
        d = min(x, y, W - 1 - x, H - 1 - y)
        if d == 0:
            color = (214, 176, 92)
        elif d == 1:
            color = (120, 92, 44)
        elif d == 2:
            color = (24, 20, 44)
        else:
            k = 0.5 + 0.5 * math.sin(x / 46.0) * math.cos(y / 38.0)
            color = mix((28, 26, 58), (54, 42, 96), k)
        gui.putpixel((x, y), color + (255,))
for _ in range(210):
    x, y = rnd.randrange(4, W - 4), rnd.randrange(4, H - 4)
    gui.putpixel((x, y), rnd.choice([(196, 206, 255, 255), (255, 232, 180, 255), (120, 122, 190, 255)]))


def slot(x, y, size=18):
    for j in range(size):
        for i in range(size):
            edge = i == 0 or j == 0
            back = i == size - 1 or j == size - 1
            gui.putpixel((x + i, y + j), ((12, 10, 26) if edge else (128, 122, 184) if back else (44, 40, 78)) + (255,))


for row in range(9):
    for col in range(9):
        slot(7 + col * 18, 19 + row * 18)
slot(249, 39, 26)
for row in range(3):
    for col in range(9):
        slot(181 + col * 18, 103 + row * 18)
for col in range(9):
    slot(181 + col * 18, 161)
for i in range(30):                 # la flecha hacia el resultado
    half = 2 if i < 20 else 30 - i - 1
    for j in range(-half, half + 1):
        gui.putpixel((200 + i, 52 + j), (214, 176, 92, 255))
save('assets/testamentodelacarne/textures/gui/celestial_crafting.png', gui)

if len(sys.argv) > 1:
    sheet = Image.new('RGBA', (720, 620), (90, 100, 96, 255))
    for i, image in enumerate((crystal, sprite(IDOL, {}), frame, portal.crop((0, 0, 16, 16)))):
        if i == 1:
            image = Image.open(os.path.join(RES, 'assets/tcorigenes/textures/item/idolo_primigenio.png'))
        big = image.resize((160, 160), 0)
        sheet.paste(big, (10 + i * 176, 10), big)
    big = gui.crop((0, 0, W, H)).resize((W * 2, H * 2), 0)
    sheet.paste(big, (8, 190), big)
    sheet.save(os.path.join(sys.argv[1], 'portales.png'))
