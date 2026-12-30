"""Rubi y cobalto: el juego completo de armas, herramientas y armadura de rubi, los diez tipos de arma que le faltaban al cobalto de Valoria, y sus menas en la
piedra del vacio (las del mundo comun se sacan). Texturas, modelos, nombres, recetas y generacion.

Uso:  python tools/gen_valoria_gear.py <client-extra.jar> <Valoria.jar>
Las armas parten de las de black steel y las herramientas y la armadura de las de diamante, con los colores de la gema de rubi y del lingote de cobalto.
"""
import io
import json
import os
import re
import sys
import zipfile

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, 'src/main/resources')
MOD = 'testamentodelacarne'
TEX = os.path.join(RES, 'assets', MOD, 'textures')
MODELS = os.path.join(RES, 'assets', MOD, 'models/item')
RECIPES = os.path.join(RES, 'data', MOD, 'recipes')
TYPES = ('dagger', 'longsword', 'katana', 'greatsword', 'battleaxe', 'halberd', 'glaive', 'hammer', 'quarterstaff', 'spear')
TOOLS = ('sword', 'pickaxe', 'axe', 'shovel', 'hoe')
ARMOR = ('helmet', 'chestplate', 'leggings', 'boots')
METALS = {
    'ruby': dict(ramp=[(58, 6, 20), (104, 10, 28), (158, 18, 36), (214, 38, 52), (255, 108, 96), (255, 196, 176)], handle=[(40, 24, 18), (74, 46, 28), (150, 104, 44), (206, 158, 76)],
                 item='valoria:ruby_gem', name={'es': 'de rubí', 'en': 'Ruby'}),
    'cobalt': dict(ramp=[(14, 26, 74), (22, 48, 120), (34, 80, 172), (62, 124, 214), (124, 182, 240), (206, 232, 255)], handle=[(26, 22, 30), (52, 44, 54), (84, 72, 80), (124, 108, 112)],
                   item='valoria:cobalt_ingot', name={'es': 'de cobalto', 'en': 'Cobalt'})}


def light(p):
    return p[0] * 0.3 + p[1] * 0.59 + p[2] * 0.11


def repaint(image, metal, is_handle):
    """Cada tono pasa al que ocupa el mismo lugar en la escala nueva, por separado metal y mango."""
    image = image.convert('RGBA')
    pixels = {(x, y): image.getpixel((x, y)) for x in range(image.width) for y in range(image.height) if image.getpixel((x, y))[3]}
    out = Image.new('RGBA', image.size)
    for ramp, part in ((METALS[metal]['handle'], {k: v for k, v in pixels.items() if is_handle(v)}), (METALS[metal]['ramp'], {k: v for k, v in pixels.items() if not is_handle(v)})):
        tones = sorted({light(p) for p in part.values()})
        for at, p in part.items():
            place = tones.index(light(p)) / max(1, len(tones) - 1)
            out.putpixel(at, ramp[round(place * (len(ramp) - 1))] + (p[3],))
    return out


def write(path, data):
    path = os.path.join(RES, path)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf8', newline='\n') as f:
        json.dump(data, f, indent=2, ensure_ascii=False)
        f.write('\n')


vanilla, valoria = zipfile.ZipFile(sys.argv[1]), zipfile.ZipFile(sys.argv[2])
image = lambda jar, path: Image.open(io.BytesIO(jar.read(path))).convert('RGBA')
never, brown = (lambda p: False), (lambda p: p[0] > p[2])
cyan = lambda p: p[2] > 100 and p[2] - p[0] > 60

for metal in METALS:
    for name in sorted(os.listdir(os.path.join(TEX, 'item'))):
        if re.fullmatch(r'black_steel_(%s)(_held)?\.png' % '|'.join(TYPES), name):
            repaint(Image.open(os.path.join(TEX, 'item', name)), metal, cyan).save(os.path.join(TEX, 'item', name.replace('black_steel', metal)))
    for name in sorted(os.listdir(MODELS)):
        if re.fullmatch(r'black_steel_(%s)(_held|_gui)?\.json' % '|'.join(TYPES), name):
            text = open(os.path.join(MODELS, name), encoding='utf8').read()
            open(os.path.join(MODELS, name.replace('black_steel', metal)), 'w', encoding='utf8', newline='\n').write(text.replace('black_steel', metal))
    folder = os.path.join(RES, 'data', MOD, 'weapon_attributes')
    for name in sorted(os.listdir(folder)):
        if name.startswith('black_steel_'):
            open(os.path.join(folder, name.replace('black_steel', metal)), 'w', encoding='utf8', newline='\n').write(open(os.path.join(folder, name), encoding='utf8').read())
for piece in TOOLS + ARMOR:
    tool = piece in TOOLS
    repaint(image(vanilla, f'assets/minecraft/textures/item/diamond_{piece}.png'), 'ruby', brown if tool else never).save(os.path.join(TEX, f'item/ruby_{piece}.png'))
    write(f'assets/{MOD}/models/item/ruby_{piece}.json', {'parent': 'minecraft:item/' + ('handheld' if tool else 'generated'), 'textures': {'layer0': f'{MOD}:item/ruby_{piece}'}})
for layer in (1, 2):
    repaint(image(vanilla, f'assets/minecraft/textures/models/armor/diamond_layer_{layer}.png'), 'ruby', never).save(os.path.join(TEX, f'models/armor/ruby_layer_{layer}.png'))

folder = os.path.join(RES, 'assets', MOD, 'lang')
for name in sorted(os.listdir(folder)):
    path = os.path.join(folder, name)
    lang = json.load(open(path, encoding='utf8'))
    for metal, data in METALS.items():
        for kind in TYPES + (TOOLS + ARMOR if metal == 'ruby' else ()):
            base = lang[f'item.{MOD}.' + ('sapphire_' if kind in TOOLS + ARMOR else 'diascite_') + kind]
            if name == 'en_us.json':
                text = re.sub(r'Diascite|Sapphire', data['name']['en'], base)
            else:
                text = re.sub(r'(de )?(Diascit[ea]|diascit[ea]|Sapphire|Zafiro|zafiro)', data['name']['es'], base)
            assert text != base, (name, base)
            lang[f'item.{MOD}.{metal}_{kind}'] = text
    write(path, lang)

# recetas: las formas simetricas de siempre
CENTERED = {'battleaxe': ['M M', 'MSM', ' S '], 'greatsword': ['M M', 'M M', ' S '], 'halberd': ['MMM', ' M ', ' S '], 'glaive': ['M M', ' M ', ' S '], 'katana': [' M ', 'SMS'], 'spear': [' M ', 'S S']}
for metal, data in METALS.items():
    for kind in TYPES:
        recipe = json.load(open(os.path.join(RECIPES, f'diascite_{kind}.json'), encoding='utf8'))
        recipe['pattern'] = CENTERED.get(kind, recipe['pattern'])
        recipe['key'] = {'M': {'item': data['item']}, 'S': {'item': 'minecraft:stick'}}
        recipe['result'] = {'item': f'{MOD}:{metal}_{kind}'}
        write(f'data/{MOD}/recipes/{metal}_{kind}.json', recipe)
for piece in TOOLS + ARMOR:
    text = open(os.path.join(RECIPES, f'sapphire_{piece}.json'), encoding='utf8').read()
    write(f'data/{MOD}/recipes/ruby_{piece}.json', json.loads(text.replace('iceandfire:sapphire_gem', 'valoria:ruby_gem').replace('sapphire_', 'ruby_')))

# menas en la piedra del vacio: los brillos de la mena de siempre sobre la piedra de alla
stone, ground = image(vanilla, 'assets/minecraft/textures/block/stone.png').crop((0, 0, 16, 16)), image(valoria, 'assets/valoria/textures/block/void_stone.png').crop((0, 0, 16, 16))
SILK = {'condition': 'minecraft:match_tool', 'predicate': {'enchantments': [{'enchantment': 'minecraft:silk_touch', 'levels': {'min': 1}}]}}
for ore, drop, count, top in (('ruby', 'valoria:ruby_gem', 5, 20), ('cobalt', 'valoria:raw_cobalt', 8, 30)):
    name = f'void_{ore}_ore'
    source = image(valoria, f'assets/valoria/textures/block/{ore}_ore.png').crop((0, 0, 16, 16))
    picture = ground.copy()
    for x in range(16):
        for y in range(16):
            p = source.getpixel((x, y))
            if max(p[:3]) - min(p[:3]) > 26:
                picture.putpixel((x, y), p)
    picture.save(os.path.join(RES, f'assets/tcorigenes/textures/block/{name}.png'))
    write(f'assets/tcorigenes/blockstates/{name}.json', {'variants': {'': {'model': f'tcorigenes:block/{name}'}}})
    write(f'assets/tcorigenes/models/block/{name}.json', {'parent': 'minecraft:block/cube_all', 'textures': {'all': f'tcorigenes:block/{name}'}})
    write(f'assets/tcorigenes/models/item/{name}.json', {'parent': f'tcorigenes:block/{name}'})
    write(f'data/tcorigenes/loot_tables/blocks/{name}.json', {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'entries': [{'type': 'minecraft:alternatives', 'children': [
        {'type': 'minecraft:item', 'name': f'tcorigenes:{name}', 'conditions': [SILK]},
        {'type': 'minecraft:item', 'name': drop, 'functions': [{'function': 'minecraft:apply_bonus', 'enchantment': 'minecraft:fortune', 'formula': 'minecraft:ore_drops'},
                                                               {'function': 'minecraft:explosion_decay'}]}]}]}]})
    # con los nombres de Valoria: pisan los suyos, que las ponian en todo el mundo comun
    write(f'builtin/testamentodelacarne/data/valoria/worldgen/configured_feature/{ore}_ore.json', {'type': 'minecraft:ore', 'config': {'discard_chance_on_air_exposure': 0.0, 'size': 4, 'targets': [
        {'state': {'Name': f'tcorigenes:{name}'}, 'target': {'predicate_type': 'minecraft:blockstate_match', 'block_state': {'Name': 'valoria:void_stone'}}}]}})
    write(f'builtin/testamentodelacarne/data/valoria/worldgen/placed_feature/{ore}_ore_placed.json', {'feature': f'valoria:{ore}_ore', 'placement': [
        {'type': 'minecraft:count', 'count': count}, {'type': 'minecraft:in_square'},
        {'type': 'minecraft:height_range', 'height': {'type': 'minecraft:uniform', 'min_inclusive': {'absolute': -64}, 'max_inclusive': {'absolute': top}}}, {'type': 'minecraft:biome'}]})
    write(f'builtin/testamentodelacarne/data/valoria/forge/biome_modifier/add_{ore}_ore.json', {'type': 'forge:add_features', 'biomes': '#valoria:is_valoria', 'features': f'valoria:{ore}_ore_placed', 'step': 'underground_ores'})
ores = json.loads(valoria.read('data/valoria/forge/biome_modifier/dimension_overworld_ores.json'))
ores['features'].remove('valoria:ruby_geode')
write('builtin/testamentodelacarne/data/valoria/forge/biome_modifier/dimension_overworld_ores.json', ores)
for path in ('data/minecraft/tags/blocks/mineable/pickaxe.json', 'data/minecraft/tags/blocks/needs_iron_tool.json'):
    full = os.path.join(RES, path)
    tag = json.load(open(full, encoding='utf8')) if os.path.exists(full) else {'replace': False, 'values': []}
    tag['values'] += [v for v in ('tcorigenes:void_ruby_ore', 'tcorigenes:void_cobalt_ore') if v not in tag['values']]
    write(path, tag)
print('listo')
