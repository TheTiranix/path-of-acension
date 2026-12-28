"""El juego completo de armas y herramientas de dark metal, y las mejoras a netherite y gravitite que salen de el: texturas, modelos, nombres y recetas.

Uso:  python tools/gen_dark_metal.py [client-extra.jar]
Los colores son los del pico de dark metal que ya estaba. Las armas parten de las de black steel (mango celeste, metal gris); hacha, pala y azada, de las de
diamante, que salen del jar del juego: sin el jar deja las que ya estan.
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
TEX = os.path.join(RES, 'assets', MOD, 'textures/item')
MODELS = os.path.join(RES, 'assets', MOD, 'models/item')
RECIPES = os.path.join(RES, 'data', MOD, 'recipes')

METAL = [(18, 27, 48), (26, 38, 65), (38, 54, 90), (55, 78, 126), (77, 107, 171)]
HANDLE = [(18, 27, 48), (38, 53, 89), (96, 52, 50), (115, 69, 67)]


def light(p):
    return p[0] * 0.3 + p[1] * 0.59 + p[2] * 0.11


def repaint(image, is_handle):
    """Cada tono pasa al que ocupa el mismo lugar en la escala de colores nueva, por separado metal y mango."""
    image = image.convert('RGBA')
    pixels = {(x, y): image.getpixel((x, y)) for x in range(image.width) for y in range(image.height) if image.getpixel((x, y))[3]}
    out = Image.new('RGBA', image.size)
    for ramp, part in ((HANDLE, {k: v for k, v in pixels.items() if is_handle(v)}), (METAL, {k: v for k, v in pixels.items() if not is_handle(v)})):
        tones = sorted({light(p) for p in part.values()})
        for at, p in part.items():
            place = tones.index(light(p)) / max(1, len(tones) - 1)
            out.putpixel(at, ramp[round(place * (len(ramp) - 1))] + (p[3],))
    return out


def write(path, data):
    with open(path, 'w', encoding='utf8', newline='\n') as f:
        json.dump(data, f, indent=2, ensure_ascii=False)
        f.write('\n')


TYPES = ('dagger', 'longsword', 'katana', 'greatsword', 'battleaxe', 'halberd', 'glaive', 'hammer', 'quarterstaff', 'spear')
TOOLS = ('axe', 'shovel', 'hoe')

for name in sorted(os.listdir(TEX)):
    kind = re.fullmatch(r'black_steel_(%s)(_held)?\.png' % '|'.join(TYPES), name)
    if kind:
        cyan = lambda p: p[2] > 100 and p[2] - p[0] > 60
        repaint(Image.open(os.path.join(TEX, name)), cyan).save(os.path.join(TEX, name.replace('black_steel', 'dark_metal')))
if len(sys.argv) > 1:
    with zipfile.ZipFile(sys.argv[1]) as jar:
        for tool in TOOLS:
            brown = lambda p: p[0] > p[2]
            repaint(Image.open(io.BytesIO(jar.read(f'assets/minecraft/textures/item/diamond_{tool}.png'))), brown).save(os.path.join(TEX, f'dark_metal_{tool}.png'))

for name in sorted(os.listdir(MODELS)):
    if re.fullmatch(r'black_steel_(%s)(_held|_gui)?\.json' % '|'.join(TYPES), name):
        text = open(os.path.join(MODELS, name), encoding='utf8').read()
        with open(os.path.join(MODELS, name.replace('black_steel', 'dark_metal')), 'w', encoding='utf8', newline='\n') as f:
            f.write(text.replace('black_steel', 'dark_metal'))
for tool in TOOLS:
    write(os.path.join(MODELS, f'dark_metal_{tool}.json'), {'parent': 'minecraft:item/handheld', 'textures': {'layer0': f'{MOD}:item/dark_metal_{tool}'}})
attributes = os.path.join(RES, 'data', MOD, 'weapon_attributes')
for name in sorted(os.listdir(attributes)):
    if name.startswith('black_steel_'):
        text = open(os.path.join(attributes, name), encoding='utf8').read()
        with open(os.path.join(attributes, name.replace('black_steel', 'dark_metal')), 'w', encoding='utf8', newline='\n') as f:
            f.write(text)

# los nombres: el tipo, como lo llama ya cada idioma en las armas de diascite y las herramientas de zafiro
folder = os.path.join(RES, 'assets', MOD, 'lang')
for name in sorted(os.listdir(folder)):
    path = os.path.join(folder, name)
    lang = json.load(open(path, encoding='utf8'))
    for kind in TYPES + TOOLS:
        base = lang[f'item.{MOD}.' + ('sapphire_' if kind in TOOLS else 'diascite_') + kind]
        lang[f'item.{MOD}.dark_metal_{kind}'] = re.sub(r'Diascit[ea]|Diascite|Sapphire|Zafiro', 'Dark Metal', base)
        assert 'Dark Metal' in lang[f'item.{MOD}.dark_metal_{kind}'], (name, base)
    write(path, lang)

INGOT, HANDLE_ITEM = 'born_in_chaos_v1:dark_metal_ingot', 'born_in_chaos_v1:bone_handle'
# en las mesas de nivel 2 y 3 todas las formas son simetricas
CENTERED = {'battleaxe': ['M M', 'MSM', ' S '], 'greatsword': ['M M', 'M M', ' S '], 'halberd': ['MMM', ' M ', ' S '], 'glaive': ['M M', ' M ', ' S '], 'katana': [' M ', 'SMS'], 'spear': [' M ', 'S S']}
for kind in TYPES:
    data = json.load(open(os.path.join(RECIPES, f'diascite_{kind}.json'), encoding='utf8'))
    data['pattern'] = CENTERED.get(kind, data['pattern'])
    data['key'] = {'M': {'item': INGOT}, 'S': {'item': HANDLE_ITEM}}
    data['result'] = {'item': f'{MOD}:dark_metal_{kind}'}
    write(os.path.join(RECIPES, f'dark_metal_{kind}.json'), data)
for tool, pattern in (('axe', [' M ', 'MSM', ' S ']), ('shovel', ['M', 'S', 'S']), ('hoe', ['MSM', ' S '])):
    write(os.path.join(RECIPES, f'dark_metal_{tool}.json'), {'type': 'minecraft:crafting_shaped', 'category': 'equipment', 'pattern': pattern,
                                                            'key': {'M': {'item': INGOT}, 'S': {'item': HANDLE_ITEM}}, 'result': {'item': f'{MOD}:dark_metal_{tool}'}})

# netherite y gravitite: el mismo item de dark metal con un lingote a cada lado (la armadura, con cuatro alrededor, ya estaba)
VANILLA = ('sword', 'pickaxe', 'axe', 'shovel', 'hoe')
OF = {'netherite': ('minecraft:netherite_ingot', lambda k: ('minecraft' if k in VANILLA else 'vtaw_mw' if k in TYPES[:6] else 'basicweapons') + ':netherite_' + k),
      'gravitite': (f'{MOD}:gravitite_ingot', lambda k: ('aether' if k in VANILLA else MOD) + ':gravitite_' + k)}
for metal, (ingot, item) in OF.items():
    for kind in VANILLA + TYPES:
        base = 'born_in_chaos_v1:sharpened_dark_metal_sword' if kind == 'sword' else f'{MOD}:dark_metal_{kind}'
        write(os.path.join(RECIPES, f'{metal}_{kind}_upgrade.json'), {'type': 'minecraft:crafting_shaped', 'category': 'equipment', 'pattern': ['NXN'],
                                                                      'key': {'N': {'item': ingot}, 'X': {'item': base}}, 'result': {'item': item(kind)}})
        old = os.path.join(RECIPES, f'{metal}_{kind}.json')
        if os.path.exists(old):
            os.remove(old)
# y de ahi a fiery y wintry, en la mesa de nivel 3
for kind in VANILLA + TYPES:
    for metal, ingot, source in (('fiery', 'twilightforest:fiery_ingot', 'netherite'), ('wintry', f'{MOD}:wintry_ingot', 'gravitite')):
        path = os.path.join(RECIPES, f'{metal}_{kind}_upgrade.json')
        if os.path.exists(path):
            data = json.load(open(path, encoding='utf8'))
            assert data['type'] == f'{MOD}:tier3_shaped' and data['pattern'] == ['NXN'] and data['key'] == {'N': {'item': ingot}, 'X': {'item': OF[source][1](kind)}}, path
        else:
            print('sin mejora:', metal, kind)
print('listo')
