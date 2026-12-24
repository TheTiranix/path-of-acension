"""Botin de los cofres de los reinos: libres (chests/kingdom/<reino>), prohibidos (chests/kingdom_private) y secretos, con alarma (chests/kingdom_secret).

Reglas de alejandr0: la comida escasea y la buena casi no se ve, nada que se pueda plantar, el prohibido es bueno pero sin locura y el secreto es lejos el
mejor. Lo de los barriles esta en faction/kingdom/Pantry.java.
Lo que hay en prohibidos y secretos depende de la distancia al spawn (faction/kingdom/Riches.java): nunca algo mejor que lo que lleva el guardia mejor equipado
de ese lugar (GuardGear.java), asi que black steel, arcane, fiery, wintry, netherite y gravitite recien desde 15000 bloques; los encantamientos tambien suben.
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


def book(weight, low, high):
    """Un libro comun que se encanta: a un enchanted_book esta funcion no le pone nada y queda vacio."""
    return item('book', weight, levels=(low, high))


def gear(material, weight, low, high):
    return [item(material + '_' + piece, weight, levels=(low, high)) for piece in ('sword', 'axe', 'helmet', 'chestplate', 'leggings', 'boots')]


def at(low, high, *pools):
    """Esos pools solo valen en los reinos de esos escalones de Riches."""
    return [dict(p, conditions=[{'condition': 'tcorigenes:riches', 'min': low, 'max': high}]) for p in pools]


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
    pool(0, 2, item('book', 5, 1, 3), item('clock', 3), item('compass', 3), item('spyglass', 2), item('saddle', 3), item('name_tag', 2), item('candle', 4, 1, 4)),
    *at(0, 0, pool(1, 2, item('experience_bottle', 5, 2, 5), item('ender_pearl', 4, 1, 2), book(4, 6, 14), item('iron_sword', 2, levels=(6, 14)),
                   item('iron_chestplate', 2, levels=(6, 14)), item('bow', 2, levels=(6, 14)), item('golden_apple', 1))),
    *at(1, 2, pool(1, 2, item('experience_bottle', 5, 2, 6), item('ender_pearl', 4, 1, 3), book(4, 14, 24), item('iron_sword', 2, levels=(14, 22)),
                   item('iron_chestplate', 2, levels=(14, 22)), item('bow', 2, levels=(14, 22)), item('diamond', 3, 1, 2), item('golden_apple', 1))),
    *at(3, 3, pool(1, 2, item('experience_bottle', 4, 4, 9), item('ender_pearl', 3, 2, 4), book(4, 28, 40), *gear('diamond', 1, 24, 34), item('bow', 2, levels=(24, 34)),
                   item('diamond', 4, 1, 3), item('aether:gravitite_ore', 1, 1, 2), item('netherite_scrap', 2), item('golden_apple', 1))),
]
TABLES['kingdom_secret'] = [
    *at(0, 0,
        pool(3, 5, item('iron_block', 5, 1, 3), item('gold_ingot', 6, 5, 12), item('emerald', 6, 5, 12), item('lapis_block', 3, 1, 3), item('amethyst_shard', 3, 4, 9)),
        pool(1, 2, *gear('iron', 2, 14, 22), item('bow', 2, levels=(14, 22)), item('crossbow', 2, levels=(14, 22))),
        pool(1, 1, book(5, 16, 24), item('golden_apple', 3, 1, 2)),
        pool(2, 3, item('gold_block', 3), item('experience_bottle', 5, 5, 10), item('ender_pearl', 4, 2, 5), book(3, 12, 20))),
    *at(1, 1,
        pool(3, 5, item('diamond', 6, 2, 5), item('emerald_block', 5, 1, 2), item('gold_block', 4, 1, 2), item('iron_block', 4, 2, 4)),
        pool(1, 2, *gear('diamond', 2, 22, 30), item('bow', 2, levels=(22, 30)), item('crossbow', 2, levels=(22, 30))),
        pool(1, 1, book(5, 26, 34), item('golden_apple', 3, 1, 3)),
        pool(2, 3, item('experience_bottle', 5, 7, 14), item('ender_pearl', 4, 3, 7), book(3, 20, 28))),
    *at(2, 2,
        pool(3, 5, item('diamond', 7, 4, 9), item('diamond_block', 2), item('emerald_block', 5, 1, 3), item('gold_block', 4, 1, 3)),
        pool(1, 2, *gear('diamond', 2, 32, 42), item('bow', 2, levels=(32, 42)), item('crossbow', 2, levels=(32, 42))),
        pool(1, 1, book(5, 38, 50), item('totem_of_undying', 2), item('enchanted_golden_apple', 1), item('golden_apple', 3, 2, 4)),
        pool(2, 3, item('experience_bottle', 5, 8, 18), item('ender_pearl', 4, 4, 8), book(4, 30, 40))),
    *at(3, 3,
        pool(3, 5, item('diamond', 6, 5, 10), item('diamond_block', 3, 1, 2), item('emerald_block', 4, 2, 4), item('netherite_ingot', 3, 1, 2), item('cataclysm:black_steel_ingot', 3, 2, 4),
             item('irons_spellbooks:arcane_salvage', 3, 1, 3), item('aether:enchanted_gravitite', 2, 1, 3), item('testamentodelacarne:gravitite_ingot', 2, 1, 2)),
        pool(1, 2, *gear('diamond', 2, 48, 60), item('bow', 2, levels=(48, 60)), item('crossbow', 2, levels=(48, 60)), item('netherite_sword', 1, levels=(40, 55)),
             item('cataclysm:black_steel_sword', 1, levels=(40, 55)), item('testamentodelacarne:arcane_sword', 1, levels=(40, 55)),
             item('twilightforest:fiery_sword', 1, levels=(40, 55)), item('testamentodelacarne:wintry_sword', 1, levels=(40, 55))),
        pool(1, 1, book(5, 60, 80), item('totem_of_undying', 2), item('enchanted_golden_apple', 3)),
        pool(2, 3, item('experience_bottle', 5, 12, 24), item('ender_pearl', 4, 6, 12), book(5, 45, 60))),
]
BEST = ('netherite', 'black_steel', 'arcane', 'gravitite', 'fiery', 'wintry')

for name, pools in TABLES.items():
    for step, entry in ((p.get('conditions', [{'min': 0}])[0]['min'], e) for p in pools for e in p['entries']):
        what = entry['name'].split(':')[1]
        assert what != 'enchanted_book', name
        assert step == 3 or not any(word in what for word in BEST), (name, what)
        assert step >= 1 or 'diamond' not in what, (name, what)
        assert not any(word in what.replace('arcane', '') for word in PLANTABLE), (name, what)
        assert name == 'kingdom_secret' or what not in FOOD or entry['weight'] <= 2, (name, what)
    path = os.path.join(OUT, name + '.json')
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf8', newline='\n') as f:
        json.dump({'type': 'minecraft:chest', 'pools': pools}, f, indent=2)
        f.write('\n')
print(len(TABLES), 'tablas')
