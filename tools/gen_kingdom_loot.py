"""Botin de los cofres de los reinos: libres (chests/kingdom/<reino>), prohibidos (chests/kingdom_private) y secretos, con alarma (chests/kingdom_secret).

Reglas de alejandr0: la comida escasea y la buena casi no se ve, nada que se pueda plantar, el prohibido es bueno pero sin locura y el secreto es lejos el
mejor. Lo de los barriles esta en faction/kingdom/Pantry.java.
"""
import json, os

OUT = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), 'src/main/resources/data/tcorigenes/loot_tables/chests')
PLANTABLE = ('sapling', 'seeds', 'cocoa', 'bamboo', 'berries', 'petals', 'carrot', 'melon', 'spore', 'moss', 'kelp', 'cane', 'cactus', 'propagule', 'wart', 'mushroom', 'azalea', 'vine')
FOOD = {'bread', 'cod', 'cooked_salmon', 'cooked_mutton', 'golden_apple', 'enchanted_golden_apple', 'apple', 'cookie', 'cooked_beef', 'dried_kelp'}


def item(name, weight, low=1, high=1, levels=None):
    entry = {'type': 'minecraft:item', 'name': name if ':' in name else 'minecraft:' + name, 'weight': weight}
    functions = []
    if high > 1:
        functions.append({'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': low, 'max': high}})
    if levels:
        functions.append({'function': 'minecraft:enchant_with_levels', 'levels': {'type': 'minecraft:uniform', 'min': levels[0], 'max': levels[1]}, 'treasure': levels[0] >= 25})
    if functions:
        entry['functions'] = functions
    return entry


def pool(low, high, *entries):
    return {'rolls': low if low == high else {'type': 'minecraft:uniform', 'min': low, 'max': high}, 'entries': list(entries)}


COMMON = [item('bread', 1, 1, 2), item('emerald', 6, 1, 3), item('iron_ingot', 9, 1, 4), item('gold_ingot', 4, 1, 3), item('coal', 9, 2, 6), item('arrow', 7, 3, 10),
          item('experience_bottle', 2, 1, 2), item('book', 5, 1, 2), item('string', 7, 1, 4), item('candle', 5, 1, 3)]
OWN = {
    'pater_1': [item('iron_sword', 4), item('shield', 4), item('chainmail_chestplate', 3), item('lapis_lazuli', 7, 2, 6), item('candle', 6, 1, 4), item('golden_apple', 1)],
    'pater_2': [item('feather', 8, 2, 6), item('quartz', 8, 2, 6), item('glowstone_dust', 7, 2, 6), item('golden_sword', 4), item('phantom_membrane', 3, 1, 2)],
    'filis': [item('cod', 2, 1, 2), item('paper', 8, 2, 6), item('pink_dye', 6, 1, 4), item('nautilus_shell', 2), item('prismarine_shard', 6, 1, 4), item('flower_pot', 5)],
    'deiros_1': [item('gold_nugget', 9, 4, 12), item('emerald', 6, 1, 3), item('obsidian', 4, 1, 3), item('stone_axe', 4), item('honeycomb', 6, 1, 3), item('clay_ball', 6, 2, 8)],
    'deiros_2': [item('blaze_powder', 7, 1, 3), item('magma_cream', 6, 1, 3), item('gold_ingot', 5, 1, 3), item('fire_charge', 6, 1, 4), item('ghast_tear', 2)],
    'luna': [item('lapis_lazuli', 8, 2, 7), item('amethyst_shard', 7, 1, 4), item('ender_pearl', 3), item('book', 6, 1, 2), item('spyglass', 2), item('phantom_membrane', 4, 1, 2)],
    'meidris_1': [item('honeycomb', 6, 1, 3), item('leather', 8, 1, 4), item('bow', 4), item('rabbit_hide', 6, 1, 4), item('bone', 6, 1, 4), item('cooked_mutton', 1, 1, 2)],
    'meidris_2': [item('bow', 4), item('slime_ball', 6, 1, 3), item('glow_ink_sac', 5, 1, 3), item('arrow', 7, 4, 12), item('copper_ingot', 7, 2, 6)],
    'hereje': [item('iron_axe', 5), item('rabbit_hide', 6, 1, 4), item('raw_iron', 8, 2, 6), item('packed_ice', 5, 1, 4), item('goat_horn', 2), item('cooked_salmon', 1, 1, 2)],
}
TABLES = {'kingdom/' + name: [pool(2, 4, *COMMON), pool(1, 2, *own)] for name, own in OWN.items()}
TABLES['kingdom_private'] = [
    pool(3, 5, item('iron_ingot', 8, 3, 8), item('gold_ingot', 7, 2, 6), item('emerald', 6, 2, 6), item('lapis_lazuli', 4, 4, 10), item('redstone', 4, 4, 10), item('amethyst_shard', 3, 2, 5)),
    pool(1, 2, item('experience_bottle', 5, 2, 6), item('ender_pearl', 4, 1, 3), item('enchanted_book', 4, levels=(12, 22)), item('iron_sword', 2, levels=(10, 18)),
         item('iron_chestplate', 2, levels=(10, 18)), item('bow', 2, levels=(10, 18)), item('diamond', 3, 1, 2), item('aether:gravitite_ore', 1, 1, 2), item('netherite_scrap', 1),
         item('golden_apple', 1)),
    pool(0, 2, item('book', 5, 1, 3), item('clock', 3), item('compass', 3), item('spyglass', 2), item('saddle', 3), item('name_tag', 2), item('candle', 4, 1, 4)),
]
TABLES['kingdom_secret'] = [
    pool(3, 5, item('diamond', 7, 4, 9), item('netherite_ingot', 3, 1, 2), item('diamond_block', 2), item('emerald_block', 5, 1, 3), item('cataclysm:black_steel_ingot', 5, 4, 8),
         item('aether:enchanted_gravitite', 4, 1, 3), item('testamentodelacarne:gravitite_ingot', 3, 1, 2)),
    pool(1, 2, *(item(gear, 2, levels=(28, 39)) for gear in ('diamond_sword', 'diamond_axe', 'diamond_helmet', 'diamond_chestplate', 'diamond_leggings', 'diamond_boots', 'bow', 'crossbow')),
         item('netherite_sword', 1, levels=(25, 32))),
    pool(1, 1, item('enchanted_golden_apple', 3), item('totem_of_undying', 2), item('enchanted_book', 5, levels=(32, 39)), item('golden_apple', 3, 2, 4)),
    pool(2, 3, item('gold_block', 4, 1, 3), item('experience_bottle', 5, 8, 18), item('ender_pearl', 4, 4, 8), item('enchanted_book', 3, levels=(25, 32))),
]

for name, pools in TABLES.items():
    for entry in (e for p in pools for e in p['entries']):
        what = entry['name'].split(':')[1]
        assert not any(word in what for word in PLANTABLE), (name, what)
        assert name == 'kingdom_secret' or what not in FOOD or entry['weight'] <= 2, (name, what)
    path = os.path.join(OUT, name + '.json')
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf8', newline='\n') as f:
        json.dump({'type': 'minecraft:chest', 'pools': pools}, f, indent=2)
        f.write('\n')
print(len(TABLES), 'tablas')
