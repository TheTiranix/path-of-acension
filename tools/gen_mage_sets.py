"""Las armaduras de mago y las que se le parecen (pedido de alejandr0): recetas nuevas, la Gravitite Battlemage, la runa lunar y la placa runica.

Uso:  python tools/gen_mage_sets.py [jar de Iron's Spellbooks y jar de Born in Chaos]
De los jars solo salen las listas de colores; sin ellos deja las que ya estan. Las recetas viejas de esos sets las saca core/DataEdits.java.
"""
import io
import json
import os
import sys
import zipfile

from PIL import Image

RES = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), 'src/main/resources')
MOD, IRON = 'testamentodelacarne', 'irons_spellbooks'
RECIPES = os.path.join(RES, 'data', MOD, 'recipes')
TEX = os.path.join(RES, 'assets', MOD, 'textures')
PIECES = ('helmet', 'chestplate', 'leggings', 'boots')


def write(path, data):
    with open(path, 'w', encoding='utf8', newline='\n') as f:
        json.dump(data, f, indent=2, ensure_ascii=False)
        f.write('\n')


def shaped(name, result, pattern, tier3=False, **key):
    write(os.path.join(RECIPES, name + '.json'), {
        'type': f'{MOD}:tier3_shaped' if tier3 else 'minecraft:crafting_shaped', 'category': 'equipment', 'pattern': pattern,
        'key': {k: ([{'item': i} for i in v] if isinstance(v, tuple) else {'tag': v[1:]} if v.startswith('#') else {'item': v}) for k, v in key.items()}, 'result': {'item': result}})


def drop(name):
    path = os.path.join(RECIPES, name + '.json')
    if os.path.exists(path):
        os.remove(path)


METAL, SKIN, SILVER = 'born_in_chaos_v1:dark_metal_ingot', 'born_in_chaos_v1:monster_skin', '#forge:ingots/silver'
ARS = {'helmet': 'hood', 'chestplate': 'robes', 'leggings': 'leggings', 'boots': 'boots'}
CLOTH, RUNE = f'{IRON}:magic_cloth', f'{IRON}:blood_rune'
for piece in PIECES:
    # Ars Nouveau en la mesa comun: lo mismo que pedia el aparato, y la Battlemage con piezas de zafiro
    for mage, base in (('sorcerer', 'minecraft:golden_'), ('arcanist', 'minecraft:iron_'), ('battlemage', f'{MOD}:sapphire_')):
        shaped(f'{mage}_{piece}', f'ars_nouveau:{mage}_{ARS[piece]}', [' F ', 'FXF', ' F '], F='ars_nouveau:magebloom_fiber' if mage == 'battlemage' else 'testamentodelacarne:fragmento_de_memoria', X=base + piece)
    shaped(f'wandering_magician_{piece}', f'{IRON}:wandering_magician_{piece}', [' E ', 'GXG', ' S '], E=f'{IRON}:arcane_essence', G='minecraft:gold_ingot', S=SILVER, X=f'minecraft:leather_{piece}')
    # la Battlemage de gravitite, igual que la de netherite; de una sale la Cryomancer y de la otra la Shadow-Walker, en la mesa de nivel 3
    shaped(f'gravitite_mage_{piece}', f'{MOD}:gravitite_mage_{piece}', [' N ', 'NXN', ' N '], N=f'{MOD}:gravitite_ingot',
           X=(f'{MOD}:dark_chainmail_{piece}', f'born_in_chaos_v1:nightmare_mantleofthe_night_{piece}'))
    shaped(f'cryomancer_{piece}', f'{IRON}:cryomancer_{piece}', [' R ', 'NXN', ' N '], True, R=f'{IRON}:ice_rune', N=f'{MOD}:wintry_ingot', X=f'{MOD}:gravitite_mage_{piece}')
    shaped(f'shadowwalker_{piece}', f'{IRON}:shadowwalker_{piece}', [' R ', 'NXN', ' N '], True, R=f'{MOD}:lunar_rune', N='twilightforest:fiery_ingot', X=f'{IRON}:netherite_mage_{piece}')
    # la pieza en el centro, su runa arriba y cuatro lingotes en las esquinas
    shaped(f'archevoker_{piece}', f'{IRON}:archevoker_{piece}', ['NRN', ' X ', 'N N'], True, R=f'{IRON}:evocation_rune', N=f'{MOD}:wintry_ingot', X=f'{MOD}:gravitite_mage_{piece}')
    shaped(f'electromancer_{piece}', f'{IRON}:electromancer_{piece}', ['NRN', ' X ', 'N N'], True, R=f'{IRON}:lightning_rune', N='twilightforest:fiery_ingot', X=f'{IRON}:netherite_mage_{piece}')
    for old in ('electromancer_to_archevoker', 'netherite_mage_to_archevoker', 'pyromancer_to_electromancer'):
        drop(f'is_{old}_{piece}')
    drop(f'cryomancer_upgrade_{piece}')
    drop(f'is_cryomancer_to_shadowwalker_{piece}')
# con un poco de dark metal; por eso piden la mesa de nivel 2
for piece, pattern in (('helmet', ['CCC', 'DRD']), ('chestplate', ['CRC', 'DCD', 'CCC']), ('leggings', ['CCC', 'DRD', 'C C']), ('boots', ['C C', 'DRD'])):
    shaped(f'cultist_{piece}', f'{IRON}:cultist_{piece}', pattern, C=CLOTH, R=RUNE, D=METAL)
HAY, LEATHER = 'minecraft:hay_block', 'minecraft:leather'
straw = dict(C=CLOTH, I='minecraft:iron_ingot', Z='minecraft:lapis_lazuli')
shaped('scarecrow_helmet', f'{IRON}:pumpkin_helmet', [' C ', 'CHC', 'IPZ'], H='minecraft:leather_helmet', P='minecraft:carved_pumpkin', **straw)
shaped('scarecrow_chestplate', f'{IRON}:pumpkin_chestplate', ['HZH', 'CLC', 'CIC'], H=HAY, L=LEATHER, **straw)
shaped('scarecrow_leggings', f'{IRON}:pumpkin_leggings', ['HLH', 'CZC', 'LIL'], H=HAY, L=LEATHER, **straw)
shaped('scarecrow_boots', f'{IRON}:pumpkin_boots', ['HZH', 'CIC'], H=HAY, **straw)
night = 'born_in_chaos_v1:nightmare_mantleofthe_night_'
shaped('nightmare_helmet', night + 'helmet', ['SMS', 'SKS', 'M M'], S=SKIN, M=METAL, K='born_in_chaos_v1:nightmare_stalker_skull')
shaped('nightmare_chestplate', night + 'chestplate', ['M M', 'SMS', 'SMS'], S=SKIN, M=METAL)
shaped('nightmare_leggings', night + 'leggings', ['SMS', 'M M', 'S S'], S=SKIN, M=METAL)
shaped('nightmare_boots', night + 'boots', ['M M', 'S S'], S=SKIN, M=METAL)
for piece in PIECES: # como las divinas de Celestisynth: su material alrededor de la pieza de la que salen
    shaped(f'divine_winter_{piece}', f'{MOD}:divine_winter_{piece}', ['SSS', 'SXS', 'SSS'], S='celestisynth:wintereis_shard', X=f'{MOD}:wintry_{piece}')
    shaped(f'divine_primal_{piece}', f'{MOD}:divine_primal_{piece}', ['GSG', 'SXS', 'GSG'], S='celestisynth:supernal_netherite_ingot', G='minecraft:gold_block', X=f'born_in_chaos_v1:dark_metal_armor_{piece}')
shaped('lunar_rune', f'{MOD}:lunar_rune', ['AEA', 'ERE', 'AEA'], A='minecraft:amethyst_shard', E='minecraft:echo_shard', R=f'{IRON}:blank_rune')

# ------------------------------------------------------------------ texturas
# Las armaduras que son la de otro mod en otros colores no llevan su dibujo: aca va solo la lista de colores que cambian. El juego pinta los iconos con
# assets/minecraft/atlases/blocks.json y la pieza puesta con client/Recolored.java.
PALETTES = os.path.join(TEX, 'palettes')
os.makedirs(PALETTES, exist_ok=True)


def palette(name, colors):
    out = Image.new('RGBA', (len(colors), 1))
    for x, c in enumerate(colors):
        out.putpixel((x, 0), tuple(c) + (255,))
    out.save(os.path.join(PALETTES, name + '.png'))


def colors_of(jar, names):
    """Los colores de esos dibujos, del mas oscuro al mas claro."""
    seen = set()
    for name in names:
        seen |= {c[:3] for c in Image.open(io.BytesIO(jar.read(name))).convert('RGBA').get_flattened_data() if c[3]}
    return sorted(seen, key=lambda c: (sum(c), c))


def pink(c):
    """La tela roja pasa a los colores de la gravitite; el metal queda como esta."""
    r, g, b = c
    if not (r > g * 1.6 and r > b * 1.6):
        return c
    t = min(1.0, max(0.0, (r - 60) / 85))
    return tuple(round(a + (z - a) * t) for a, z in zip((72, 8, 60), (222, 66, 184)))


def primal(c):
    """El metal oscuro pasa a gris y sus filos claros, a un dorado anaranjado."""
    light = sum(c) / 3
    stops = ((0, (22, 21, 22)), (34, (62, 61, 64)), (72, (104, 102, 105)), (92, (132, 129, 130)), (93, (168, 92, 24)), (112, (206, 122, 32)), (132, (238, 160, 48)), (175, (255, 214, 116)))
    for (a, low), (b, high) in zip(stops, stops[1:]):
        if light <= b:
            t = (light - a) / (b - a)
            return tuple(round(x + (y - x) * t) for x, y in zip(low, high))
    return stops[-1][1]


def moon_rune():
    """Una piedra con una luna creciente tallada que brilla."""
    art = ('................', '.....dddddd.....', '....dmmmmmmd....', '...dmmllllmmd...', '..dmmlwwwlmmmd..', '..dmlwwlmmmmmd..', '..dmlwwmmmmlmd..', '..dmlwwmmmlwld..',
           '..dmlwwlmmmlmd..', '..dmmlwwwlwlmd..', '..dmmmlwwwlmmd..', '..dmmmmlllmmmd..', '...dmmmmmmmmd...', '....dssssssd....', '.....dddddd.....', '................')
    shades = {'d': (34, 31, 46), 'm': (78, 74, 98), 's': (54, 50, 70), 'l': (150, 118, 232), 'w': (240, 232, 255)}
    out = Image.new('RGBA', (16, 16))
    for y, row in enumerate(art):
        for x, mark in enumerate(row):
            if mark != '.':
                r, g, b = shades[mark]
                k = 1 + ((x * 7 + y * 13) % 5 - 2) * .03 if mark in 'ms' else 1
                out.putpixel((x, y), (min(255, round(r * k)), min(255, round(g * k)), min(255, round(b * k)), 255))
    return out


def plate():
    """Una placa de metal gris con el centro violeta y tres renglones de una escritura que ya nadie lee."""
    grays, violet = ((58, 56, 66), (96, 94, 106), (142, 140, 154), (184, 182, 196)), ((52, 28, 84), (82, 46, 128), (104, 62, 158))
    glyph = (226, 196, 255)
    out = Image.new('RGBA', (16, 16))
    for y in range(1, 15):
        for x in range(3, 13):
            if (x, y) in ((3, 1), (12, 1), (3, 14), (12, 14)):
                continue
            if x in (3, 12) or y in (1, 14):
                c = grays[0]
            elif x in (4, 11) or y in (2, 13):
                c = grays[3] if x == 4 and y < 12 or y == 2 else grays[1] if x == 11 or y == 13 else grays[2]
            else:
                c = violet[2] if (x * 5 + y * 3) % 11 == 0 else violet[0] if (x + y * 7) % 9 == 0 else violet[1]
            out.putpixel((x, y), c + (255,))
    for row, line in ((4, ('#.#.##', '##..#.')), (7, ('.##.#.', '#.#.##')), (10, ('##.#.#', '.#.##.'))):
        for dy, text in enumerate(line):
            for dx, mark in enumerate(text):
                if mark == '#':
                    out.putpixel((5 + dx, row + dy), glyph + (255,) if dy == 0 or dx % 2 else (168, 124, 214, 255))
    return out


plate().save(os.path.join(TEX, 'item/runic_plate.png'))
moon_rune().save(os.path.join(TEX, 'item/lunar_rune.png'))
BORN = 'born_in_chaos_v1'
ICONS = {'gravitite_mage': {p: f'{IRON}:item/netherite_mage_{p}' for p in PIECES},
         'divine_primal': dict(zip(PIECES, (f'{BORN}:item/{n}' for n in ('tiemnyishliem', 'tiemnyinaghrudnik', 'tiemnyieponozhi', 'tiemnyiboty'))))}
WORN = {'gravitite_mage': [f'{IRON}:models/armor/netherite'], 'divine_primal': [f'{BORN}:entities/{n}' for n in ('dhead', 'darmorb', 'armord2', 'dboot')]}
if len(sys.argv) > 2:
    for (name, icons), path, change in zip(ICONS.items(), sys.argv[1:3], (pink, primal)):
        with zipfile.ZipFile(path) as jar:
            old = colors_of(jar, ['assets/{}/textures/{}.png'.format(*t.split(':')) for t in [*icons.values(), *WORN[name]]])
            palette(name + '_from', old)
            palette(name, [change(c) for c in old])
            print(name, len(old), 'colores')
ATLAS = os.path.join(RES, 'assets/minecraft/atlases')
os.makedirs(ATLAS, exist_ok=True)
write(os.path.join(ATLAS, 'blocks.json'), {'sources': [
    {'type': 'minecraft:paletted_permutations', 'textures': list(icons.values()), 'palette_key': f'{MOD}:palettes/{name}_from', 'permutations': {name: f'{MOD}:palettes/{name}'}}
    for name, icons in ICONS.items()]})
for name in ('runic_plate', 'lunar_rune'):
    write(os.path.join(RES, 'assets', MOD, 'models/item', name + '.json'), {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'{MOD}:item/{name}'}})
for name, icons in ICONS.items():
    for piece, icon in icons.items():
        write(os.path.join(RES, 'assets', MOD, 'models/item', f'{name}_{piece}.json'), {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'{icon}_{name}'}})
NAMES = {'en': (('Gravitite Battlemage', ('%s Hat', '%s Robes', '%s Leggings', '%s Boots')), ('Divine Primal', ('%s Helmet', '%s Chestplate', '%s Leggings', '%s Boots')),
                ('Divine Winter', ('%s Helmet', '%s Chestplate', '%s Leggings', '%s Boots')), 'Lunar Rune', 'Runic Plate'),
         'es': (('Mago de Batalla de Gravitite', ('Sombrero de %s', 'Túnica de %s', 'Pantalones de %s', 'Botas de %s')),
                ('Primigenio Divino', ('Casco %s', 'Peto %s', 'Pantalones Primigenios Divinos', 'Botas Primigenias Divinas')),
                ('Invernal Divino', ('Casco %s', 'Peto %s', 'Pantalones Invernales Divinos', 'Botas Invernales Divinas')), 'Runa Lunar', 'Placa Rúnica')}
folder = os.path.join(RES, 'assets', MOD, 'lang')
for name in sorted(os.listdir(folder)):
    lang = json.load(open(os.path.join(folder, name), encoding='utf8'))
    *sets, rune, runic = NAMES[name[:2]]
    for key, (title, pieces) in zip(('gravitite_mage', 'divine_primal', 'divine_winter'), sets):
        for piece, text in zip(PIECES, pieces):
            lang[f'item.{MOD}.{key}_{piece}'] = text % title if '%' in text else text
    lang[f'item.{MOD}.lunar_rune'], lang[f'item.{MOD}.runic_plate'] = rune, runic
    write(os.path.join(folder, name), lang)
print('listo')
