"""Los cascos de black steel y arcane steel y la armadura de dark metal: placas grandes, una cresta y una ranura para los ojos.

Uso:  python tools/armor_models/placas.py
Salida: textures/models/armor/{black_steel_helm,arcane_helm,dark_metal_plate}.png (64x64), los .geo.json para abrir en Blockbench y client/PlateArmorLayers.java con las cajas.
Las cajas van en las coordenadas del juego: y para abajo, cada parte desde su articulacion.
"""
import json
import os
import random

from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__)); ROOT = os.path.join(HERE, '..', '..'); TEX = ROOT + '/src/main/resources/assets/testamentodelacarne/textures/models/armor'
# del mas oscuro al mas claro, el filo y la luz de adentro de la ranura. Los de dark metal son los mismos tonos exactos que ya tenia.
PALETTES = {
    'black_steel': dict(t=[(16, 20, 30), (24, 30, 44), (34, 42, 60), (46, 56, 78), (64, 76, 102), (92, 106, 136)], edge=(118, 222, 246), soft=(58, 132, 168), eye=(176, 246, 255)),
    'arcane': dict(t=[(112, 92, 62), (146, 122, 84), (176, 150, 108), (202, 178, 134), (224, 204, 164), (244, 232, 200)], edge=(140, 236, 250), soft=(92, 168, 196), eye=(214, 250, 255)),
    'dark_metal': dict(t=[(19, 19, 24), (33, 30, 39), (44, 41, 53), (59, 56, 71), (80, 77, 85), (102, 100, 110)], edge=(152, 153, 161), soft=(71, 67, 76), eye=(65, 34, 44)),
}
OFFSET = {'head': (0, 0, 0), 'body': (0, 0, 0), 'right_arm': (-5, 2, 0), 'left_arm': (5, 2, 0), 'right_leg': (-1.9, 12, 0), 'left_leg': (1.9, 12, 0)}
DARK = (7, 7, 10)


def box(part, name, at, size, uv, inflate=0.0, rot=None, pivot=None, paint='placa', mirror=False):
    return dict(part=part, name=name, at=at, size=size, uv=uv, inflate=inflate, rot=rot, pivot=pivot, paint=paint, mirror=mirror)


def helm(wings):
    """Un yelmo cerrado: casquete, frente, pomulos, nuca y la cresta de una sola pieza que baja por la nariz."""
    out = [box('head', 'casquete', (-4, -8, -4), (8, 8, 8), (0, 0), 0.8, paint='casquete'),
           box('head', 'cresta', (-0.5, -9.8, -5), (1, 2, 10), (32, 0), paint='cresta'),
           box('head', 'nariz', (-0.5, -8.2, -5.75), (1, 6, 1), (54, 0), 0.15, paint='nariz'),
           box('head', 'frente', (-4.5, -7.4, -5.5), (9, 3, 1), (0, 16), rot=(-0.12, 0, 0), pivot=(0, -6, -5), paint='frente'),
           box('head', 'nuca', (-4.5, -1.4, 3.6), (9, 3, 1), (20, 16), rot=(0.35, 0, 0), pivot=(0, -1.4, 4), paint='frente')]
    for s, side in ((-1, 'der'), (1, 'izq')):
        out.append(box('head', 'pomulo_' + side, (-5.3 if s < 0 else 3.3, -3.6, -5.4), (2, 4, 4), (0, 20) if s < 0 else (12, 20), rot=(0, s * 0.1, 0), pivot=(s * 4.3, -2, -4), mirror=s > 0))
        if wings:
            out.append(box('head', 'aleta_' + side, (-5.7 if s < 0 else 4.7, -7, -2), (1, 3, 7), (24, 20), rot=(0.3, s * 0.12, 0), pivot=(s * 5.2, -5, -2), paint='aleta', mirror=s > 0))
    return out


def plate():
    """Lo demas del dark metal: el cuerpo comun con un peto, dos hombreras de una placa y una puntera."""
    out = [box('body', 'peto', (-4, 0, -2), (8, 12, 4), (0, 28), 0.9, paint='peto'), box('body', 'pecho', (-3.5, 1, -3.7), (7, 5, 1), (24, 30), rot=(-0.06, 0, 0), pivot=(0, 1, -3.2), paint='pecho')]
    for s, side in ((-1, 'right'), (1, 'left')):
        x = -3 if s < 0 else -1
        out.append(box(side + '_arm', 'manga', (x, -2, -2), (4, 12, 4), (0, 44), 0.8, paint='manga', mirror=s > 0))
        out.append(box(side + '_arm', 'hombrera', (x - 0.8 if s < 0 else x - 0.2, -3.6, -3), (5, 4, 6), (40, 28), rot=(0, 0, s * 0.14), pivot=(0, -2, 0), paint='hombrera', mirror=s > 0))
        out.append(box(side + '_leg', 'bota', (-2, 0, -2), (4, 12, 4), (16, 44), 0.9, paint='bota', mirror=s > 0))
        out.append(box(side + '_leg', 'puntera', (-2, 9.6, -3.9), (4, 2, 2), (40, 40), 0.35, paint='placa', mirror=s > 0))
    return out


def shade(kind, face, x, y, w, h, P, rnd):
    """El color de un pixel de una cara de w por h, o None si va vacio."""
    t, edge, soft, eye = P['t'], P['edge'], P['soft'], P['eye']; rim = x in (0, w - 1) or y in (0, h - 1); mid = abs(x - (w - 1) / 2)
    light = 4 - y * 3 / max(1, h) + (0.6 if face == 'up' else 0) - (0.7 if face in ('left', 'right') else 0) + rnd.choice((-0.4, 0, 0, 0.4)); tone = lambda v: t[max(0, min(5, round(v)))]
    if kind == 'casquete':
        if face == 'down': return None
        if face == 'front':
            if y in (3, 4) and 1 <= x <= 6: return eye if y == 4 and x in (2, 5) else DARK                    # la ranura
            if y >= 5 and x in (3, 4): return tone(1.4)                                                       # la junta de abajo
            if y >= 5 and (y + (x > 3) * 0) % 2 == 0 and x in (1, 2, 5, 6): return DARK if y == 6 else tone(light)   # respiraderos
            return edge if y == 7 or y == 5 and x in (1, 6) else tone(light + (rim and y < 3))
        if face in ('left', 'right'):
            if y == 7: return edge
            if y == 3 and x not in (0, w - 1): return soft
            return tone(light + (y == 0) - (x + y) % 5 * 0.12)
        if face == 'back': return edge if y == 7 else soft if y == 3 else tone(light - 0.5)
        return edge if mid > 3 and y in (0, h - 1) else tone(4.2 - mid * 0.5)
    if kind == 'cresta': return edge if face == 'front' else tone(5 if face == 'up' else light)
    if kind == 'nariz': return edge if y == h - 1 or face == 'down' else tone(light + 1)
    if kind == 'frente': return edge if y == h - 1 and face != 'up' else soft if face == 'front' and y == 1 and mid in (2, 3) else tone(light + 1 - mid * 0.12)
    if kind == 'aleta': return edge if face == 'back' or y == h - 1 and face != 'up' else soft if face in ('left', 'right') and y == 1 and x not in (0, w - 1) else tone(light + 1)
    if kind == 'peto':
        if face == 'down': return None
        if y >= 10 and face in ('front', 'back') and mid > 2.6: return None
        if y in (6, 9): return soft
        return edge if y == 0 and face != 'up' and mid > 1.6 else tone(light - (y > 6) * 0.4 + (mid < 1) * 0.5)
    if kind == 'pecho': return edge if y == h - 1 and face == 'front' or rim and face == 'up' else soft if face == 'front' and mid == 0 else tone(light + 1.2 - mid * 0.2)
    if kind == 'manga':
        if face == 'down' or face == 'up': return None if face == 'down' else tone(3)
        if y < 5 or y > 10: return None if y > 10 else tone(1.6 + (x + y) % 2 * 0.6)                          # malla debajo de la hombrera
        return edge if y in (5, 10) else tone(light + 1.6 - (y == 8))
    if kind == 'hombrera': return edge if face != 'up' and y == h - 1 else soft if face != 'up' and y == 1 else tone(light + 0.8 + (rim and face == 'up') * 0.8)
    if kind == 'bota':
        if face == 'up' or y < 6 and face != 'down': return None
        return tone(0.6) if face == 'down' else edge if y == 6 else soft if y == 9 else tone(light + 2)
    return edge if y == h - 1 and face not in ('up', 'down') else tone(light + 0.8 + rim * 0.3)


def faces(b):
    (w, h, d), (u, v) = b['size'], b['uv']
    return {'up': (u + d, v, w, d), 'down': (u + d + w, v, w, d), 'right': (u, v + d, d, h), 'front': (u + d, v + d, w, h), 'left': (u + d + w, v + d, d, h), 'back': (u + 2 * d + w, v + d, w, h)}


def texture(boxes, P, seed):
    im = Image.new('RGBA', (64, 64)); px = im.load(); used = {}
    for b in boxes:
        rnd = random.Random(b['paint'] + str(seed))
        for face, (x0, y0, w, h) in faces(b).items():
            for y in range(h):
                for x in range(w):
                    assert used.setdefault((x0 + x, y0 + y), b['uv']) == b['uv'], (b['name'], 'pisa', used[x0 + x, y0 + y]); c = shade(b['paint'], face, x, y, w, h, P, rnd); px[x0 + x, y0 + y] = (0, 0, 0, 0) if c is None else (*c, 255)
    return im


def geo(name, boxes):
    """Para mirarlo en Blockbench: y para arriba."""
    bones = [dict(name=p, pivot=[-o[0], 24 - o[1], o[2]], cubes=[]) for p, o in OFFSET.items()]
    for b in boxes:
        o = OFFSET[b['part']]; (x, y, z), (w, h, d) = b['at'], b['size']; c = dict(origin=[-(x + o[0]) - w, 24 - (y + o[1]) - h, z + o[2]], size=[w, h, d], uv=list(b['uv']), inflate=b['inflate'])
        if b['mirror']: c['mirror'] = True
        if b['rot']: q = b['pivot'] or b['at']; r = [57.29578 * a for a in b['rot']]; c['rotation'] = [r[0], -r[1], -r[2]]; c['pivot'] = [-(q[0] + o[0]), 24 - (q[1] + o[1]), q[2] + o[2]]
        next(k for k in bones if k['name'] == b['part'])['cubes'].append(c)
    return {'format_version': '1.12.0', 'minecraft:geometry': [{'description': {'identifier': 'geometry.' + name, 'texture_width': 64, 'texture_height': 64, 'visible_bounds_width': 3, 'visible_bounds_height': 3, 'visible_bounds_offset': [0, 1, 0]}, 'bones': bones}]}


def java(layers):
    f = lambda v: f'{v:g}F' if '.' in f'{v:g}' or 'e' in f'{v:g}' else f'{v:g}.0F'
    out = ['// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.', 'package com.tcorigenes.tcorigenes.client;', '',
           *(f'import net.minecraft.client.model.{c};' for c in ('HumanoidModel', 'geom.PartPose', 'geom.builders.CubeDeformation', 'geom.builders.CubeListBuilder', 'geom.builders.LayerDefinition', 'geom.builders.MeshDefinition', 'geom.builders.PartDefinition')), '',
           '/** GENERADO por tools/armor_models/placas.py: las cajas de los cascos de black steel y arcane steel y de la armadura de dark metal. */', 'final class PlateArmorLayers {', '    private PlateArmorLayers() {', '    }']
    for name, boxes in layers.items():
        out += ['', f'    static LayerDefinition {name}() {{', '        MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F);', '        PartDefinition root = mesh.getRoot();']
        for part, o in OFFSET.items():
            mine = [b for b in boxes if b['part'] == part]; pose = 'PartPose.ZERO' if o == (0, 0, 0) else f'PartPose.offset({f(o[0])}, {f(o[1])}, {f(o[2])})'
            out.append(f'        PartDefinition {part} = root.addOrReplaceChild("{part}", CubeListBuilder.create(), {pose});' if mine else f'        root.addOrReplaceChild("{part}", CubeListBuilder.create(), {pose});')
            for b in mine:
                q = b['pivot'] or ((0, 0, 0) if not b['rot'] else b['at']); at = [a - c for a, c in zip(b['at'], q)] if b['rot'] else b['at']; r = b['rot']
                pose = f'PartPose.offsetAndRotation({", ".join(f(round(v, 3)) for v in (*q, *r))})' if r else 'PartPose.ZERO'; inflate = f', new CubeDeformation({f(b["inflate"])})' if b['inflate'] else ''
                out.append(f'        {part}.addOrReplaceChild("{b["name"]}", CubeListBuilder.create().texOffs({b["uv"][0]}, {b["uv"][1]}){".mirror()" if b["mirror"] else ""}.addBox({", ".join(f(round(v, 3)) for v in at)}, {", ".join(f(v) for v in b["size"])}{inflate}), {pose});')
        out += ['        root.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);', '        return LayerDefinition.create(mesh, 64, 64);', '    }']
    return '\n'.join(out + ['}', ''])


if __name__ == '__main__':
    H, D = helm(True), helm(False) + plate()
    for name, boxes, pal in (('black_steel_helm', H, 'black_steel'), ('arcane_helm', H, 'arcane'), ('dark_metal_plate', D, 'dark_metal')):
        texture(boxes, PALETTES[pal], 3).save(f'{TEX}/{name}.png'); json.dump(geo(name, boxes), open(f'{HERE}/{name}.geo.json', 'w', newline='\n'), indent=1)
    open(ROOT + '/src/main/java/com/tcorigenes/tcorigenes/client/PlateArmorLayers.java', 'w', encoding='utf8', newline='\n').write(java({'helm': H, 'darkMetal': D})); print('listo')
