"""Ballesta pesada: texturas (16x16, se repiten: madera de la caja, metal, cuerda), una variante por material de la ciudad, y los modelos.

La forma se edita en Blockbench (tools/block_models/heavy_crossbow.bbmodel); heavy_crossbow.json son los cubos exportados por grupo: base fija, parte que
gira, y lo que se ve cargada o sin cargar. Referencias: el escorpion romano (canal, horquilla, torno) y las ballestas de torre con pala de acero.
"""
import json, os, random
from PIL import Image

OUT = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), 'src/main/resources/assets/tcorigenes/textures/block/heavy_crossbow')
os.makedirs(OUT, exist_ok=True)
STOCK = {'wood': [(122, 84, 46), (138, 97, 55), (106, 71, 38), (90, 59, 31)], 'iron': [(86, 58, 34), (98, 67, 40), (74, 49, 28), (60, 39, 22)],
         'black_steel': [(46, 33, 34), (55, 40, 40), (38, 27, 29), (28, 20, 22)], 'stone': [(104, 78, 50), (118, 90, 58), (90, 66, 42), (74, 53, 33)],
         'bronze': [(112, 62, 40), (127, 73, 47), (97, 52, 33), (79, 41, 27)], 'steel': [(64, 52, 44), (75, 62, 52), (54, 43, 36), (42, 33, 28)],
         'dark_metal': [(50, 38, 52), (60, 47, 62), (42, 31, 44), (31, 23, 34)], 'arcane': [(96, 92, 80), (112, 107, 93), (82, 78, 67), (60, 57, 48)],
         'netherite': [(58, 40, 34), (69, 48, 40), (48, 33, 29), (35, 24, 22)], 'gravitite': [(104, 78, 88), (119, 91, 101), (88, 65, 75), (66, 48, 57)]}
METAL = {'wood': [(150, 102, 48), (178, 126, 62), (208, 160, 88), (112, 74, 34)], 'iron': [(150, 153, 158), (178, 181, 186), (214, 217, 221), (108, 111, 117)],
         'black_steel': [(44, 44, 52), (60, 60, 70), (92, 92, 106), (28, 27, 33)], 'stone': [(112, 112, 112), (128, 128, 127), (156, 156, 154), (82, 82, 82)],
         'bronze': [(183, 114, 74), (212, 146, 90), (250, 196, 122), (120, 68, 44)], 'steel': [(94, 96, 100), (116, 118, 121), (160, 160, 158), (58, 59, 62)],
         'dark_metal': [(62, 53, 72), (80, 72, 92), (142, 143, 151), (36, 32, 42)], 'arcane': [(196, 184, 153), (225, 211, 177), (255, 247, 215), (124, 116, 97)],
         'netherite': [(68, 61, 64), (82, 74, 77), (118, 107, 108), (42, 37, 40)], 'gravitite': [(196, 92, 176), (218, 118, 198), (250, 178, 236), (124, 48, 112)]}
EDGE = {'black_steel': (150, 28, 36), 'dark_metal': (188, 188, 194), 'arcane': (107, 227, 240), 'netherite': (201, 142, 74), 'gravitite': (255, 224, 250)}


def shade(c, k):
    return tuple(max(0, min(255, int(v * k))) for v in c) + (255,)


def stock(name, seed):
    """Vetas a lo largo, con algun nudo y el borde gastado."""
    r = random.Random(seed)
    im = Image.new('RGBA', (16, 16))
    tone = STOCK[name]
    for y in range(16):
        base = tone[[0, 1, 0, 2, 0, 1, 1, 3, 0, 1, 2, 0, 1, 0, 2, 3][y]]
        run = 0
        for x in range(16):
            if run <= 0:
                run, k = r.randint(3, 7), r.choice((0.94, 1.0, 1.0, 1.07))
            run -= 1
            im.putpixel((x, y), shade(base, k))
    for x, y in ((4, 5), (11, 12)):
        im.putpixel((x, y), shade(tone[3], 0.85))
        im.putpixel((x + 1, y), shade(tone[3], 1.0))
    return im


def metal(name, seed):
    """Plancha martillada: luz arriba a la izquierda y remaches, rojos en el acero negro."""
    r = random.Random(seed)
    im = Image.new('RGBA', (16, 16))
    tone = METAL[name]
    for y in range(16):
        for x in range(16):
            c = tone[1] if (x + y) % 9 < 3 else tone[0]
            im.putpixel((x, y), shade(c, r.choice((0.95, 1.0, 1.0, 1.05))))
    for i in range(16):
        im.putpixel((i, 0), shade(tone[2], 1.0))
        im.putpixel((0, i), shade(tone[2], 0.95))
        im.putpixel((i, 15), shade(tone[3], 1.0))
        im.putpixel((15, i), shade(tone[3], 1.0))
    for x, y in ((3, 3), (12, 3), (3, 12), (12, 12)):
        im.putpixel((x, y), shade(EDGE.get(name) or tone[2], 1.05))
        im.putpixel((x + 1, y + 1), shade(tone[3], 0.9))
    return im


def cord():
    im = Image.new('RGBA', (16, 16))
    tone = [(196, 180, 142), (170, 153, 114), (218, 204, 168), (134, 117, 82)]
    for y in range(16):
        for x in range(16):
            im.putpixel((x, y), shade(tone[(x + y) % 4], 1.0))
    return im


for i, name in enumerate(STOCK):
    stock(name, 11 + i).save(os.path.join(OUT, name + '_stock.png'))
    metal(name, 21 + i).save(os.path.join(OUT, name + '_metal.png'))
cord().save(os.path.join(OUT, 'cord.png'))

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ASSETS = os.path.join(ROOT, 'src/main/resources/assets/tcorigenes')
DATA = os.path.join(ROOT, 'src/main/resources/data')
parts = json.load(open(os.path.join(ROOT, 'tools/block_models/heavy_crossbow.json'), encoding='utf8'))


def write(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf8', newline='\n') as f:
        json.dump(data, f, separators=(',', ':') if 'elements' in data else None, indent=None if 'elements' in data else 2)
        f.write('\n')


SHAPES = {'base': ['base'], 'loaded': ['top', 'loaded'], 'empty': ['top', 'empty'], 'full': ['base', 'top', 'empty']}
for shape, groups in SHAPES.items():
    model = {'ambientocclusion': False, 'textures': {'particle': '#stock'}, 'elements': [e for g in groups for e in parts[g]]}
    if shape == 'full':
        model['gui_light'] = 'side'
        model['display'] = {'gui': {'rotation': [28, 215, 0], 'translation': [0, -0.5, 0], 'scale': [0.42, 0.42, 0.42]},
                            'ground': {'translation': [0, 2, 0], 'scale': [0.3, 0.3, 0.3]}, 'fixed': {'rotation': [0, 180, 0], 'scale': [0.5, 0.5, 0.5]},
                            'thirdperson_righthand': {'rotation': [70, 45, 0], 'translation': [0, 2, 0], 'scale': [0.3, 0.3, 0.3]},
                            'firstperson_righthand': {'rotation': [0, 45, 0], 'scale': [0.34, 0.34, 0.34]}}
    write(os.path.join(ASSETS, 'models/block/heavy_crossbow', shape + '.json'), model)
for name in STOCK:
    skin = {'stock': f'tcorigenes:block/heavy_crossbow/{name}_stock', 'metal': f'tcorigenes:block/heavy_crossbow/{name}_metal', 'cord': 'tcorigenes:block/heavy_crossbow/cord'}
    for shape in SHAPES:
        write(os.path.join(ASSETS, 'models/block/heavy_crossbow', f'{name}_{shape}.json'), {'parent': f'tcorigenes:block/heavy_crossbow/{shape}', 'textures': skin})
    write(os.path.join(ASSETS, 'models/item', f'heavy_crossbow_{name}.json'), {'parent': f'tcorigenes:block/heavy_crossbow/{name}_full'})
    write(os.path.join(ASSETS, 'blockstates', f'heavy_crossbow_{name}.json'), {'variants': {'': {'model': f'tcorigenes:block/heavy_crossbow/{name}_base'}}})
    write(os.path.join(DATA, 'tcorigenes/loot_tables/blocks', f'heavy_crossbow_{name}.json'), {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'entries': [
        {'type': 'minecraft:item', 'name': f'tcorigenes:heavy_crossbow_{name}'}], 'conditions': [{'condition': 'minecraft:survives_explosion'}]}]})
axe = os.path.join(DATA, 'minecraft/tags/blocks/mineable/axe.json')
tag = json.load(open(axe, encoding='utf8'))
tag['values'] += [v for v in (f'tcorigenes:heavy_crossbow_{n}' for n in STOCK) if v not in tag['values']]
write(axe, tag)

# el virote, con la disposicion de las flechas de vanilla: costado arriba y plumas abajo
bolt = Image.new('RGBA', (32, 32))
for x in range(16):
    for y, c in ((1, (122, 84, 46)), (2, (158, 112, 64)), (3, (92, 62, 34))):
        bolt.putpixel((x, y), shade(c, 1.0))
for x, rows in ((11, (1, 2, 3)), (12, (0, 1, 2, 3, 4)), (13, (0, 1, 2, 3, 4)), (14, (1, 2, 3)), (15, (2,))):
    for y in rows:
        bolt.putpixel((x, y), shade((196, 200, 208) if y < 2 else (150, 154, 162) if y == 2 else (104, 108, 116), 1.0))
for x in range(0, 5):
    bolt.putpixel((x, 0), shade((176, 40, 46), 1.0))
    bolt.putpixel((x, 4), shade((140, 28, 36), 1.0))
for x in range(5):
    for y in range(5, 10):
        if x == 2 or y == 7:
            bolt.putpixel((x, y), shade((176, 40, 46), 0.9))
target = os.path.join(ASSETS, 'textures/entity/projectiles')
os.makedirs(target, exist_ok=True)
bolt.save(os.path.join(target, 'heavy_bolt.png'))
print('listo')
