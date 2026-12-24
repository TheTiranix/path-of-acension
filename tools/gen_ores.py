"""Los dos minerales propios: zafiro (Ice and Fire) en pizarra profunda y dark metal (Born in Chaos) en piedra del End. Escribe textura, modelos, botin,
etiquetas y generacion.

Uso:  python tools/gen_ores.py <carpeta con deepslate.png, end_stone.png, stone.png, sa.png (sapphire_ore) y dm.png (dark_metal_deposit)>
Las texturas de partida salen de los jars; sin la carpeta deja las que ya estan.
"""
import json
import os
import sys

import numpy as np
from PIL import Image

RES = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), 'src/main/resources')


def write(path, data):
    path = os.path.join(RES, path)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf8', newline='\n') as out:
        json.dump(data, out, indent=2)
        out.write('\n')


def tag(path, *values):
    full = os.path.join(RES, path)
    data = json.load(open(full, encoding='utf8')) if os.path.exists(full) else {'replace': False, 'values': []}
    data['values'] += [v for v in values if v not in data['values']]
    write(path, data)


if len(sys.argv) > 1:
    def load(name):
        return np.array(Image.open(os.path.join(sys.argv[1], name + '.png')).convert('RGB').crop((0, 0, 16, 16))).astype(int)

    def save(name, picture):
        target = os.path.join(RES, 'assets/tcorigenes/textures/block', name + '.png')
        Image.fromarray(np.clip(picture, 0, 255).astype(np.uint8)).save(target)
    gem = load('sa')
    blue = gem[..., 2] - gem[..., 0] > 18
    save('deepslate_sapphire_ore', np.where(blue[..., None], gem, load('deepslate')))
    # el metal son los brillos del deposito; alrededor, una sombra para que se despegue de la piedra clara
    metal = load('dm')
    shine = metal.sum(-1) > 165
    around = np.zeros_like(shine)
    for dy, dx in ((0, 1), (1, 0), (0, -1), (-1, 0)):
        around |= np.roll(shine, (dy, dx), (0, 1))
    ground = load('end_stone')
    save('end_dark_metal_ore', np.where(shine[..., None], metal * 0.95, np.where(around[..., None], ground * 0.45 + np.array((18, 14, 26)), ground)))

SILK = {'condition': 'minecraft:match_tool', 'predicate': {'enchantments': [{'enchantment': 'minecraft:silk_touch', 'levels': {'min': 1}}]}}
for name, drop, mod in (('deepslate_sapphire_ore', 'iceandfire:sapphire_gem', 'iceandfire'), ('end_dark_metal_ore', 'born_in_chaos_v1:pieceofdarkmetal', 'born_in_chaos_v1')):
    own = 'tcorigenes:' + name
    write(f'assets/tcorigenes/blockstates/{name}.json', {'variants': {'': {'model': f'tcorigenes:block/{name}'}}})
    write(f'assets/tcorigenes/models/block/{name}.json', {'parent': 'minecraft:block/cube_all', 'textures': {'all': f'tcorigenes:block/{name}'}})
    write(f'assets/tcorigenes/models/item/{name}.json', {'parent': f'tcorigenes:block/{name}'})
    write(f'data/tcorigenes/loot_tables/blocks/{name}.json', {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'entries': [{'type': 'minecraft:alternatives', 'children': [
        {'type': 'minecraft:item', 'name': own, 'conditions': [SILK]},
        {'type': 'minecraft:item', 'name': drop, 'functions': [{'function': 'minecraft:apply_bonus', 'enchantment': 'minecraft:fortune', 'formula': 'minecraft:ore_drops'},
                                                               {'function': 'minecraft:explosion_decay'}]}]}]}], })
    tag('data/minecraft/tags/blocks/mineable/pickaxe.json', own)
    tag('data/minecraft/tags/blocks/needs_iron_tool.json', own)
    for kind in ('blocks', 'items'):
        tag(f'data/forge/tags/{kind}/ores.json', own)
# el zafiro ya salia en las capas del diamante (trapecio de 80 desde el fondo): en la pizarra profunda ahora sale este
write('data/iceandfire/worldgen/configured_feature/sapphire_ore.json', {'type': 'minecraft:ore', 'config': {'discard_chance_on_air_exposure': 0.5, 'size': 4, 'targets': [
    {'state': {'Name': 'iceandfire:sapphire_ore'}, 'target': {'predicate_type': 'minecraft:tag_match', 'tag': 'minecraft:stone_ore_replaceables'}},
    {'state': {'Name': 'tcorigenes:deepslate_sapphire_ore'}, 'target': {'predicate_type': 'minecraft:tag_match', 'tag': 'minecraft:deepslate_ore_replaceables'}}]}})
# el dark metal del End: vetas del tamaño y la cantidad de las de diamante, en la altura que ocupan las islas
write('data/tcorigenes/worldgen/configured_feature/end_dark_metal_ore.json', {'type': 'minecraft:ore', 'config': {'discard_chance_on_air_exposure': 0.5, 'size': 4, 'targets': [
    {'state': {'Name': 'tcorigenes:end_dark_metal_ore'}, 'target': {'predicate_type': 'minecraft:block_match', 'block': 'minecraft:end_stone'}}]}})
write('data/tcorigenes/worldgen/placed_feature/end_dark_metal_ore.json', {'feature': 'tcorigenes:end_dark_metal_ore', 'placement': [
    {'type': 'minecraft:count', 'count': 5}, {'type': 'minecraft:in_square'},
    {'type': 'minecraft:height_range', 'height': {'type': 'minecraft:uniform', 'min_inclusive': {'absolute': 0}, 'max_inclusive': {'absolute': 72}}}, {'type': 'minecraft:biome'}]})
write('data/tcorigenes/forge/biome_modifier/end_dark_metal_ore.json', {'type': 'forge:add_features', 'biomes': '#minecraft:is_end', 'features': 'tcorigenes:end_dark_metal_ore',
                                                                       'step': 'underground_ores'})
print('listo')
