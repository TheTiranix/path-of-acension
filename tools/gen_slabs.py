# Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
"""Las losas del suelo de cada dimension (world.SurfaceSlabs): estados, modelos, botin, etiquetas y la lista que lee el juego. No copia texturas: usa las del bloque que pisan.

Uso:  python tools/gen_slabs.py <client.jar de Minecraft> <carpeta mods>
"""
import glob
import json
import os
import sys
import zipfile

RES = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), 'src/main/resources')
MOD = 'tcorigenes'
# bloque: (de que es, que queda abajo de la losa, losa que ya existe)
GROUNDS = json.load(open(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'slabs.json'), encoding='utf8'))

jars = {}
for path in [sys.argv[1]] + glob.glob(os.path.join(sys.argv[2], '*.jar')):
    jar = zipfile.ZipFile(path)
    for name in jar.namelist():
        if name.startswith('assets/') and name.count('/') > 2 and '/blockstates/' in name:
            jars.setdefault(name.split('/')[1], jar)


def asset(kind, where):
    space, path = where.split(':') if ':' in where else ('minecraft', where)
    name = f'assets/{space}/{kind}/{path}.json'
    if space == MOD:
        return json.load(open(os.path.join(RES, name), encoding='utf8'))
    return json.loads(jars[space].read(name))


def look(base):
    """El modelo entero de un bloque y sus texturas de arriba, costado y abajo."""
    state = asset('blockstates', base)
    if 'variants' in state:
        options = state['variants']
        pick = options.get('') or options.get('snowy=false') or options.get('axis=y') or next(iter(options.values()))
    else:
        pick = state['multipart'][0]['apply']
    model = (pick[0] if isinstance(pick, list) else pick)['model']
    textures, at = {}, model
    while at and not at.startswith('builtin'):
        found = asset('models', at)
        for key, value in found.get('textures', {}).items():
            textures.setdefault(key, value)
        at = found.get('parent')

    def real(*keys):
        for key in keys:
            value = textures.get(key)
            while value and value.startswith('#'):
                value = textures.get(value[1:])
            if value:
                return value if ':' in value else 'minecraft:' + value
        raise SystemExit(f'{base}: sin textura entre {keys} ({textures})')
    return model, real('top', 'up', 'end', 'all', 'particle'), real('side', 'north', 'all', 'particle'), real('bottom', 'down', 'end', 'all', 'particle'), real('overlay', 'side_overlay') if 'overlay' in textures or 'side_overlay' in textures else None


def write(path, data):
    path = os.path.join(RES, path)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf8', newline='\n') as out:
        json.dump(data, out, indent=2)
        out.write('\n')


def ground_model(low):
    """Como la losa comun, pero el costado muestra la parte de arriba de la textura: ahi esta el borde del pasto."""
    y0, y1 = (0, 8) if low else (8, 16)
    side = {'uv': [0, 0, 16, 8], 'texture': '#side'}
    faces = {face: dict(side, cullface=face) for face in ('north', 'south', 'east', 'west')}
    faces['up'] = {'texture': '#top', 'tintindex': 0, **({} if low else {'cullface': 'up'})}
    faces['down'] = {'texture': '#bottom', **({'cullface': 'down'} if low else {})}
    return {'parent': 'minecraft:block/block', 'textures': {'particle': '#side'}, 'elements': [{'from': [0, y0, 0], 'to': [16, y1, 16], 'faces': faces}]}


for low in (True, False):
    name = 'ground_slab' + ('' if low else '_top')
    write(f'assets/{MOD}/models/block/{name}.json', ground_model(low))
    tinted = ground_model(low)
    sides = {face: {'uv': [0, 0, 16, 8], 'texture': '#overlay', 'tintindex': 0, 'cullface': face} for face in ('north', 'south', 'east', 'west')}
    tinted['elements'].append({**tinted['elements'][0], 'faces': sides})
    tinted['render_type'] = 'minecraft:cutout_mipped'
    write(f'assets/{MOD}/models/block/grass_{name}.json', tinted)

listed, tools, slabs = {}, {'shovel': [], 'pickaxe': []}, []
for base, (kind, under, known) in GROUNDS.items():
    space, path = base.split(':')
    name = ('' if space in ('minecraft', MOD) else space + '_') + path.removesuffix('_block') + '_slab'
    listed[base] = {'kind': kind, 'slab': known or f'{MOD}:{name}', **({'under': under} if under else {})}
    if known:
        continue
    whole, top, side, bottom, overlay = look(base)
    textures = {'top': top, 'side': side, 'bottom': bottom, **({'overlay': overlay} if overlay else {})}
    for suffix in ('', '_top'):
        parent = f'{MOD}:block/grass_ground_slab{suffix}' if overlay else f'{MOD}:block/ground_slab{suffix}' if top != side else f'minecraft:block/slab{suffix}'
        write(f'assets/{MOD}/models/block/{name}{suffix}.json', {'parent': parent, 'textures': textures})
    write(f'assets/{MOD}/models/item/{name}.json', {'parent': f'{MOD}:block/{name}'})
    write(f'assets/{MOD}/blockstates/{name}.json', {'variants': {'type=bottom': {'model': f'{MOD}:block/{name}'}, 'type=double': {'model': whole}, 'type=top': {'model': f'{MOD}:block/{name}_top'}}})
    write(f'data/{MOD}/loot_tables/blocks/{name}.json', {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': f'{MOD}:{name}', 'functions': [
        {'function': 'minecraft:set_count', 'count': 2, 'conditions': [{'condition': 'minecraft:block_state_property', 'block': f'{MOD}:{name}', 'properties': {'type': 'double'}}]},
        {'function': 'minecraft:explosion_decay'}]}]}]})
    entry = f'{MOD}:{name}' if space in ('minecraft', MOD) else {'id': f'{MOD}:{name}', 'required': False}  # sin ese mod, la losa no existe
    tools['pickaxe' if kind == 'stone' else 'shovel'].append(entry)
    slabs.append(entry)
write(f'data/{MOD}/surface_slabs.json', listed)
for tag, values in (('mineable/shovel', tools['shovel']), ('mineable/pickaxe', tools['pickaxe']), ('slabs', slabs)):
    path = f'data/minecraft/tags/blocks/{tag}.json'
    old = json.load(open(os.path.join(RES, path), encoding='utf8')) if os.path.exists(os.path.join(RES, path)) else {'replace': False, 'values': []}
    old['values'] = [v for v in old['values'] if v not in slabs and (v if isinstance(v, str) else v['id']) not in slabs] + values
    write(path, old)
write('data/minecraft/tags/items/slabs.json', {'replace': False, 'values': slabs})
print(len(listed), 'suelos,', len(slabs), 'losas nuevas')
