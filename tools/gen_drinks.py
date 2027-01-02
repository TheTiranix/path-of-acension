# Petacas, copas, vino blanco, hierba alucinogena y los iconos de sus efectos: dibujados aca, pixel por pixel. Tambien los modelos, recetas y datos que les tocan.
# Uso: python tools/gen_drinks.py
import json
import os
from PIL import Image

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources')
TEX = os.path.join(ROOT, 'assets', 'tcorigenes', 'textures')
ASSETS = os.path.join(ROOT, 'assets', 'tcorigenes')
DATA = os.path.join(ROOT, 'data', 'tcorigenes')
HERE = {'conditions': [{'type': 'forge:mod_loaded', 'modid': 'valoria'}]}


def hexa(c):
    return (int(c[0:2], 16), int(c[2:4], 16), int(c[4:6], 16), int(c[6:8], 16) if len(c) > 6 else 255)


def draw(rows, palette, size=16):
    image = Image.new('RGBA', (size, size), (0, 0, 0, 0))
    for y, row in enumerate(rows):
        for x, char in enumerate(row):
            if char not in ' .':
                image.putpixel((x, y), hexa(palette[char]))
    return image


def save(image, *path):
    file = os.path.join(TEX, *path)
    os.makedirs(os.path.dirname(file), exist_ok=True)
    image.save(file)


def write(data, *path):
    file = os.path.join(*path)
    os.makedirs(os.path.dirname(file), exist_ok=True)
    with open(file, 'w', encoding='utf-8', newline='\n') as out:
        json.dump(data, out, indent=2, ensure_ascii=False)
        out.write('\n')


# la petaca: metal curvo, tapa a rosca y una banda de cuero con el color de lo que tiene
FLASK = [
    '                ',
    '      kkkk      ',
    '     kWMMDk     ',
    '     kMMDDk     ',
    '    kkkkkkkk    ',
    '   kWWMMMMDDk   ',
    '  kWWMMMMMMDDk  ',
    '  kWMMMMMMMDDk  ',
    '  kabbbbbbbcck  ',
    '  kabbhhbbbcck  ',
    '  kabbhbbbbcck  ',
    '  kabbbbbbbcck  ',
    '  kWMMMMMMMDDk  ',
    '  kMMMMMMMDDDk  ',
    '   kMMMMDDDDk   ',
    '    kkkkkkkk    ',
]
METAL = {'k': '2b2830', 'W': 'dfe3ea', 'M': '9aa0ad', 'D': '5f6473'}
LABELS = {  # claro, medio, oscuro, brillo
    'akvavit': ('d9c48a', 'b5924f', '7a5a2c', 'f6ebc4'), 'cognac': ('b4532c', '8a3418', '55190c', 'e89a5e'), 'kvass': ('8a6238', '63431f', '3d2710', 'c29a62'),
    'liquor': ('8fa05a', '66763a', '3d4a20', 'c6d48e'), 'mead': ('f2a93a', 'd07f1c', '8c4a0e', 'ffdc86'), 'rum': ('c8343a', '931a26', '560c18', 'f08080'),
    'sake': ('e887a4', 'bf5279', '762b52', 'ffd0dc'), 'whiskey': ('a86a3a', '7a4220', '4a2210', 'dda06a'), 'red_wine': ('8c2448', '641432', '3a0a1e', 'c8607e'),
    'white_wine': ('e6dd92', 'c3b55c', '857a34', 'fbf7cc'), 'beer': ('f0c452', 'cf9326', '8a5c12', 'fff0b0'),
}
for kind, (a, b, c, h) in LABELS.items():
    save(draw(FLASK, {**METAL, 'a': a, 'b': b, 'c': c, 'h': h}), 'item', kind + '_flask.png')
save(draw(FLASK, {**METAL, 'a': '6a4a34', 'b': '523726', 'c': '36231a', 'h': '8a664a'}), 'item', 'flask.png')

GLASS = [
    '                ',
    '   g        g   ',
    '   gwwwwwwwwg   ',
    '   glvvvvvvdg   ',
    '   glvvvvvddg   ',
    '   glhvvvvddg   ',
    '    glvvvddg    ',
    '    glvvvddg    ',
    '     gvvddg     ',
    '      gggg      ',
    '       ge       ',
    '       ge       ',
    '       ge       ',
    '       ge       ',
    '     ggggee     ',
    '    geeeeeeg    ',
]
CLEAR = {'g': 'c9dbe6e6', 'e': '8fa9bae6'}
for color, wine in {'red': {'w': 'b8435f', 'l': '9a2746', 'v': '741833', 'd': '4a0c22', 'h': 'd9788f'}, 'white': {'w': 'fbf6c4', 'l': 'efe594', 'v': 'dccb6a', 'd': 'b39d44', 'h': 'fffde8'}}.items():
    save(draw(GLASS, {**CLEAR, **wine}), 'item', color + '_wine_glass.png')
save(draw(GLASS, {**CLEAR, 'w': 'dcebf250', 'l': 'f2fafd90', 'v': 'c6dbe650', 'd': '9fb9c850', 'h': 'ffffffc0'}), 'item', 'wine_glass.png')

BOTTLE = [
    '      kkkk      ',
    '      kCDk      ',
    '      kCDk      ',
    '      kCDk      ',
    '      kLvk      ',
    '      kLvk      ',
    '     kLvvdk     ',
    '    kLhvvvdk    ',
    '    kLhvvvdk    ',
    '    kLvvvvdk    ',
    '    kpppppqk    ',
    '    kpprrpqk    ',
    '    kpppppqk    ',
    '    kLvvvvdk    ',
    '    kvvvvddk    ',
    '     kkkkkk     ',
]
WHITE = {'k': '4a4a22', 'C': 'e8d48c', 'D': 'a8863c', 'L': 'dfe6a0', 'v': 'b9c46a', 'd': '808c3e', 'h': 'fbfde0', 'p': 'efe7d2', 'q': 'c4b694', 'r': '8c7a3c'}
save(draw(BOTTLE, WHITE), 'item', 'white_wine_bottle.png')
# el bloque usa el mismo molde de caras que las botellas de Valoria: cuerpo de 4x6, hombros y base de 4x4, cuello de 2x4
BLOCK = [
    'LvvdvLvdCD',
    'LhvdLhvvDC',
    'pppqvvvvCD',
    'prrqdvvdDC',
    'Lvvddddd  ',
    'vvddddvd  ',
    'CDCDdvvd  ',
    'CDCDdddd  ',
    'LvLv      ',
    'LvLv      ',
]
save(draw(BLOCK, WHITE), 'block', 'white_wine_bottle.png')

HERB = [
    '                ',
    '          gg    ',
    '    gg   gGLg   ',
    '   gLGg gGLGg   ',
    '   gGLGgGLGg    ',
    '    gGLGLGgpp   ',
    '  gggGLGLgpPQp  ',
    ' gLLGgGLgpPQPp  ',
    ' gGGLGGLGgppp   ',
    '  gggGLGGGgg    ',
    '    gGLGLLGGg   ',
    '     gsgGGGg    ',
    '     ss ggg     ',
    '    ss          ',
    '   ss           ',
    '                ',
]
PLANT = {'g': '24483a', 'G': '3f7d5c', 'L': '74b486', 'p': '5e2a7e', 'P': '9a4fc4', 'Q': 'd59af0', 's': '5d4a2e'}
save(draw(HERB, PLANT), 'item', 'hallucinogenic_herb.png')
CROSS = [
    '       pp       ',
    '      pQPp      ',
    '  pp  pPQp  pp  ',
    ' pQPp  pp  pQPp ',
    ' pPPp  gg  pPPp ',
    '  ppg  Lg  gpp  ',
    '    gg Gg gg    ',
    ' gg  gGGLGg  gg ',
    'gLGgg gLg ggGLg ',
    ' gGLGggGggGLGg  ',
    '  ggGLGGGLGgg   ',
    '    ggGLGgg     ',
    '  gGg gLg gGg   ',
    ' gLGGggGggGGLg  ',
    '  ggGLGLGLGgg   ',
    '    gggGggg     ',
]
save(draw(CROSS, PLANT), 'block', 'hallucinogenic_plant.png')

# iconos de los efectos, de 18x18
SERENITY = ['', '      bbbbbb', '    bbLLLLLLbb', '   bLLWWWWLLLLb', '  bLLWWWWWWLLLLb', '  bLWWWWWWWWLLLb', ' bLLWbbWWbbWLLLDb', ' bLLWWWWWWWWLLLDb', ' bLLWWWWWWWWLLLDb', ' bLLWWbWWbWWLLLDb', ' bLLLWWbbWWLLLDDb', '  bLLLWWWWLLLLDb', '  bLLLLLLLLLLDDb', '   bDLLLLLLLDDb', '    bbDDDDDDbb', '      bbbbbb']
save(draw(SERENITY, {'b': '35607a', 'L': 'a6d8f2', 'W': 'eefaff', 'D': '6ea6c6'}, 18), 'mob_effect', 'serenidad.png')
DRUNK = ['', '        kk', '       kCDk    o', '   o   kCDk   oOo', '  oOo  kLdk    o', '   o   kLdk', '      kLvvdk', '     kLhvvvdk', '     kLhvvvdk  s', '     kpppppqk s', '  s  kpprrpqk  s', ' s   kpppppqk s', '  s  kLvvvvdk', '     kvvvvddk', '      kkkkkk', ' ~~~~~~~~~~~~~~~', '~  ~~  ~~  ~~  ~']
save(draw(DRUNK, {'k': '3a1e10', 'C': 'd9b06a', 'D': '94682c', 'L': 'e6a24e', 'v': 'b56a22', 'd': '74400f', 'h': 'ffe0a8', 'p': 'efe2c4', 'q': 'bfa984', 'r': '8c4a1c', 'o': 'f2c85a', 'O': 'fff6cc', 's': 'e0a860', '~': 'a8621e'}, 18), 'mob_effect', 'alcoholizado.png')
SOBER = ['', '       kk', '      kWBk', '      kWBk', '     kWLBBk', '     kWLBBk', '    kWLLBBBk', '   kWLLLBBBDk', '   kWLLBBBBDk', '  kWLLBBBBBDDk', '  kWLLBBBBBDDk', '  kWLLBBBBBDDk', '  kLLLBBBBBDDk', '   kLLBBBBDDk', '   kkBBBBDDkk', '     kkDDkk', '       kk']
save(draw(SOBER, {'k': '1e3a3a', 'W': 'f0fffb', 'L': 'b0ded4', 'B': '6fb0a6', 'D': '3f7c78'}, 18), 'mob_effect', 'sobriedad.png')
SMOKE = ['', '       ssss', '     ssSSSSs', '    sSSWWSSs  ss', '    sSWWSSs  sSSs', '     sSSSs   sWSs', '   ss sSSSs sSSs', '  sSSs sSWSssSs', '  sWSSs sSSSSs', '   sSSs  sSSs', '    ss   sSs', '         ss', ' kkkkk   kk', ' kRRRk  kBBk', ' kBBBkkkBBbk', ' kBBBBBBBbk', '  kBBBbbbk', '   kkkkkk']
save(draw(SMOKE, {'s': '6c6c68', 'S': 'a4a49e', 'W': 'dcdcd6', 'k': '24160c', 'B': '8a5530', 'b': '5e3618', 'R': 'e8732a'}, 18), 'mob_effect', 'inhalacion_de_humo.png')

# modelos
flat = [kind + '_flask' for kind in LABELS] + ['flask', 'wine_glass', 'red_wine_glass', 'white_wine_glass', 'white_wine_bottle', 'hallucinogenic_herb']
for name in flat:
    write({'parent': 'minecraft:item/generated', 'textures': {'layer0': 'tcorigenes:item/' + name}}, ASSETS, 'models', 'item', name + '.json')
write({'parent': 'minecraft:item/generated', 'textures': {'layer0': 'tcorigenes:block/hallucinogenic_plant'}}, ASSETS, 'models', 'item', 'hallucinogenic_plant.json')
write({'parent': 'minecraft:block/cross', 'render_type': 'minecraft:cutout', 'textures': {'cross': 'tcorigenes:block/hallucinogenic_plant'}}, ASSETS, 'models', 'block', 'hallucinogenic_plant.json')
write({'variants': {'': {'model': 'tcorigenes:block/hallucinogenic_plant'}}}, ASSETS, 'blockstates', 'hallucinogenic_plant.json')
variants = {}
for n, suffix in enumerate(['', '_two', '_three', '_four'], 1):
    write({'parent': 'valoria:block/wine_bottle' + suffix, 'render_type': 'minecraft:cutout', 'textures': {'1': 'tcorigenes:block/white_wine_bottle', 'particle': 'tcorigenes:block/white_wine_bottle'}}, ASSETS, 'models', 'block', 'white_wine_bottle' + suffix + '.json')
    variants['bottles=%d' % n] = {'model': 'tcorigenes:block/white_wine_bottle' + suffix}
write({'variants': variants}, ASSETS, 'blockstates', 'white_wine_bottle.json')

# lo que sueltan
write({'type': 'minecraft:block', 'pools': [{'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': 'tcorigenes:white_wine_bottle', 'functions': [
    {'function': 'minecraft:set_count', 'count': n, 'add': False, 'conditions': [{'condition': 'minecraft:block_state_property', 'block': 'tcorigenes:white_wine_bottle', 'properties': {'bottles': str(n)}}]} for n in range(2, 5)]}]}]},
      DATA, 'loot_tables', 'blocks', 'white_wine_bottle.json')
write({'type': 'minecraft:block', 'pools': [{'rolls': 1, 'entries': [{'type': 'minecraft:alternatives', 'children': [
    {'type': 'minecraft:item', 'name': 'tcorigenes:hallucinogenic_plant', 'conditions': [{'condition': 'minecraft:match_tool', 'predicate': {'items': ['minecraft:shears']}}]},
    {'type': 'minecraft:item', 'name': 'tcorigenes:hallucinogenic_herb', 'functions': [{'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': 1, 'max': 2}, 'add': False}]}]}]}]},
      DATA, 'loot_tables', 'blocks', 'hallucinogenic_plant.json')

# recetas
def shapeless(result, count, *items):
    write({**HERE, 'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'ingredients': [{'item': i} for i in items], 'result': {'item': 'tcorigenes:' + result, 'count': count}}, DATA, 'recipes', result + '.json')


for kind in LABELS:
    full = 'tcorigenes:white_wine_bottle' if kind == 'white_wine' else 'valoria:wine_bottle' if kind == 'red_wine' else 'valoria:beer_cup' if kind == 'beer' else 'valoria:%s_bottle' % kind
    shapeless(kind + '_flask', 1, 'tcorigenes:flask', *([full] * (2 if kind == 'beer' else 1)))
glass = 'tcorigenes:wine_glass'
shapeless('red_wine_glass', 3, 'valoria:wine_bottle', glass, glass, glass)
shapeless('white_wine_glass', 3, 'tcorigenes:white_wine_bottle', glass, glass, glass)
write({'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': [' N ', 'ILI', ' I '], 'key': {'N': {'item': 'minecraft:iron_nugget'}, 'I': {'item': 'minecraft:iron_ingot'}, 'L': {'item': 'minecraft:leather'}}, 'result': {'item': 'tcorigenes:flask'}}, DATA, 'recipes', 'flask.json')
write({'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': ['P P', ' P ', ' P '], 'key': {'P': {'item': 'minecraft:glass_pane'}}, 'result': {'item': 'tcorigenes:wine_glass', 'count': 3}}, DATA, 'recipes', 'wine_glass.json')
write({**HERE, 'type': 'valoria:keg_brewery', 'time': 1200, 'ingredients': [{'item': 'minecraft:glow_berries'}, {'item': 'valoria:bottle'}], 'output': {'count': 1, 'item': 'tcorigenes:white_wine_bottle'}}, DATA, 'recipes', 'white_wine_bottle.json')

# la planta: una mata cada tantos pedazos de mapa, en lugares humedos y viejos
write({'type': 'minecraft:random_patch', 'config': {'tries': 10, 'xz_spread': 3, 'y_spread': 2, 'feature': {'feature': {'type': 'minecraft:simple_block', 'config': {'to_place': {'type': 'minecraft:simple_state_provider', 'state': {'Name': 'tcorigenes:hallucinogenic_plant'}}}},
      'placement': [{'type': 'minecraft:block_predicate_filter', 'predicate': {'type': 'minecraft:all_of', 'predicates': [{'type': 'minecraft:matching_blocks', 'blocks': 'minecraft:air'}, {'type': 'minecraft:would_survive', 'state': {'Name': 'tcorigenes:hallucinogenic_plant'}}]}}]}}},
      DATA, 'worldgen', 'configured_feature', 'hallucinogenic_plant.json')
write({'feature': 'tcorigenes:hallucinogenic_plant', 'placement': [{'type': 'minecraft:rarity_filter', 'chance': 70}, {'type': 'minecraft:in_square'}, {'type': 'minecraft:heightmap', 'heightmap': 'MOTION_BLOCKING'}, {'type': 'minecraft:biome'}]},
      DATA, 'worldgen', 'placed_feature', 'hallucinogenic_plant.json')
write({'type': 'forge:add_features', 'biomes': '#tcorigenes:has_hallucinogenic_plant', 'features': 'tcorigenes:hallucinogenic_plant', 'step': 'vegetal_decoration'}, DATA, 'forge', 'biome_modifier', 'hallucinogenic_plant.json')
write({'replace': False, 'values': ['#minecraft:is_jungle', 'minecraft:swamp', 'minecraft:mangrove_swamp', 'minecraft:dark_forest', 'minecraft:old_growth_birch_forest', 'minecraft:old_growth_pine_taiga', 'minecraft:old_growth_spruce_taiga',
      {'id': '#forge:is_swamp', 'required': False}, {'id': '#forge:is_mushroom', 'required': False}]}, DATA, 'tags', 'worldgen', 'biome', 'has_hallucinogenic_plant.json')
