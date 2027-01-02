# El portal a Tidal Ossuary y el Ojo del Abismo: texturas, modelos y receta. Uso: python tools/gen_tidal_portal.py
import json
import math
import os
from PIL import Image

RES = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), 'src/main/resources')
A = RES + '/assets/tcorigenes'


def write(path, data):
    with open(path, 'w', encoding='utf8', newline='\n') as out:
        json.dump(data, out, indent=2)
        out.write('\n')


# agua negra que gira despacio, con vetas de sculk encendidas
FRAMES, SIZE = 32, 16
strip = Image.new('RGBA', (SIZE, SIZE * FRAMES))
for f in range(FRAMES):
    t = 2 * math.pi * f / FRAMES
    for y in range(SIZE):
        for x in range(SIZE):
            u, v = 2 * math.pi * x / SIZE, 2 * math.pi * y / SIZE  # se repite sin costura en los dos sentidos
            wave = math.sin(u + 1.6 * math.sin(v + t) + t) + math.sin(v * 2 - 1.2 * math.sin(u - t))
            vein = max(0.0, 1 - abs(wave) * 2.6)
            deep = 0.5 + 0.25 * wave
            r, g, b = 4 + 10 * deep, 22 + 34 * deep, 34 + 44 * deep
            r, g, b = r + (60 - r) * vein, g + (226 - g) * vein, b + (222 - b) * vein
            strip.putpixel((x, y + f * SIZE), (int(r), int(g), int(b), int(176 + 60 * vein)))
strip.save(A + '/textures/block/tidal_portal.png')
write(A + '/textures/block/tidal_portal.png.mcmeta', {'animation': {'frametime': 3, 'interpolate': True}})

EYE = ['................',
       '.....kkkkkk.....',
       '...kkTTTTTTkk...',
       '..kTTtttttttTk..',
       '.kTtttDDDDtttTk.',
       '.kTttDccccDttTk.',
       'kTttDcCWWCcDttTk',
       'kTttDcWkkCcDttTk',
       'kTttDcCkkCcDttTk',
       'kTttDccCCccDttTk',
       '.kTttDccccDttTk.',
       '.ktTttDDDDttTtk.',
       '..ktTtttttttTk..',
       '.s.kkTTTTTTkk.s.',
       's...skkkkkks...s',
       '...s........s...']
COLORS = {'k': (6, 14, 20), 'T': (24, 62, 74), 't': (12, 36, 46), 'D': (88, 60, 120), 'c': (30, 150, 156), 'C': (66, 226, 214), 'W': (226, 255, 248), 's': (20, 92, 100)}
eye = Image.new('RGBA', (16, 16))
for y, row in enumerate(EYE):
    for x, c in enumerate(row):
        if c != '.':
            eye.putpixel((x, y), COLORS[c] + (255,))
eye.save(A + '/textures/item/eye_of_the_abyss.png')

write(A + '/blockstates/tidal_portal.json', {'variants': {'axis=x': {'model': 'tcorigenes:block/tidal_portal_ns'}, 'axis=z': {'model': 'tcorigenes:block/tidal_portal_ew'}}})
for side in ('ns', 'ew'):
    write(A + '/models/block/tidal_portal_%s.json' % side, {'parent': 'minecraft:block/nether_portal_' + side, 'render_type': 'minecraft:translucent', 'textures': {'particle': 'tcorigenes:block/tidal_portal', 'portal': 'tcorigenes:block/tidal_portal'}})
write(A + '/models/item/eye_of_the_abyss.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': 'tcorigenes:item/eye_of_the_abyss'}})
write(RES + '/data/tcorigenes/recipes/eye_of_the_abyss.json', {'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': ['SES', 'CNC', 'EDE'], 'key': {
    'S': {'item': 'minecraft:shulker_shell'}, 'E': {'item': 'minecraft:echo_shard'}, 'C': {'item': 'minecraft:sculk_catalyst'}, 'N': {'item': 'minecraft:nether_star'}, 'D': {'item': 'minecraft:dragon_breath'}}, 'result': {'item': 'tcorigenes:eye_of_the_abyss'}})
