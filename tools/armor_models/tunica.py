"""La armadura holy: tunica blanca de seda con esclavina, estola azul noche de runas que brillan, mangas de campana, capucha abierta y un aro de luz.
Referencias: las capas de brocado de los angeles cantores del Politico de Gante, los angeles de Fra Angelico y la estola liturgica.

Uso:  python tools/armor_models/tunica.py
Salida: assets/testamentodelacarne/geo/holy.geo.json, textures/models/armor/holy.png + holy_glowmask.png y los iconos. Coordenadas de Blockbench: el frente es -z y la derecha +x.
"""
import json
import os
import sys

import numpy as np
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, '..', 'npc_models'))
from kit import Model, clear, jag, mixc, pat, rect, rgb, rows, stamp  # noqa: E402

A = os.path.join(HERE, '..', '..', 'src', 'main', 'resources', 'assets', 'testamentodelacarne')
WHITE, SHADE, BLUE, NIGHT = '#f4efe4', '#a9a5bf', '#24305f', '#131a3a'
GOLD, PALE, BRONZE = '#d8a23a', '#f6d983', '#8f611d'
RUNE, GEM, LIGHT, RAY = '#fff1b8', '#c4f3ff', '#ffdf86', '#fff7d6'     # estos cuatro brillan
SHINE = (RUNE, GEM, LIGHT, RAY)
# nombres que busca GeckoLib en una armadura
BONES = {'head': 'armorHead', 'body': 'armorBody', 'arm_r': 'armorRightArm', 'arm_l': 'armorLeftArm', 'leg_r': 'armorRightLeg', 'leg_l': 'armorLeftLeg', 'boot_r': 'armorRightBoot', 'boot_l': 'armorLeftBoot'}


def silk(light=WHITE, dark=SHADE, deep=1.0, phase=0):
    """Tela con pliegues verticales dibujados, sin ruido: caen derechos y se marcan mas hacia abajo."""
    fold = np.array([1, .92, .7, .42, .66, .9, 1, .96, .78, .55, .8, .97])

    def f(v):
        v.put(True, rgb(light))
        if v.face == 'top':
            t = np.full((v.H, v.W), .94)
        elif v.face == 'bottom':
            t = np.full((v.H, v.W), .12)
        else:
            y = v.Y / max(1, v.H - 1)
            t = 1 - (1 - fold[(v.X + phase + {'front': 0, 'right': 5, 'back': 3, 'left': 8}[v.face]) % 12]) * (.35 + .75 * y) * deep - .16 * y
        t = np.round(np.clip(t, 0, 1) * 7) / 7
        for k in np.unique(t):
            v.put(t == k, mixc(dark, light, k))
    return f


def gold(v):
    """Hilo de oro: claro arriba, oscuro abajo."""
    v.put(True, rgb(GOLD))
    v.put((v.Y == 0) | (v.X % 4 == 1) & (v.Y < v.H - 1), rgb(PALE))
    v.put((v.Y == v.H - 1) & (v.H > 1), rgb(BRONZE))


def band(y0, y1, faces='sides'):
    """Galon: dos hilos de oro y una greca azul en el medio."""
    return [rows(GOLD, y0, y1, faces, shade=False), pat(BLUE, lambda x, y: (y == 2) & (x % 4 < 2) | (y == 1) & (x % 4 == 2), y0, y1, faces), pat(PALE, lambda x, y: y == 0, y0, y1, faces)]


def shine(c):
    return lambda v: v.put(True, rgb(c))


RUNES = ['.r..', 'rrr.', '.r..', '.r.r', '.rr.', '....', 'r..r', '.rr.', '.rr.', 'r..r', '....', '.rr.', 'r...', '.rr.', '...r', '.rr.', '....', 'rrrr', '.r..', '..r.', 'rrrr', '....', '.r..', 'r.r.', '.r.r', '..r.', '....']
SUN = ['.....g.....', '.g...g...g.', '..g.ggg.g..', '...gpppg...', '..gpprppg..', 'gggprrrpggg', '..gpprppg..', '...gpppg...', '..g.ggg.g..', '.g...g...g.', '.....g.....']


def stole(first=0, fringe=False):
    def f(v):
        v.put(True, rgb(BLUE))
        if v.face not in ('front', 'back'):
            v.put(True, rgb(GOLD)); return
        v.put((v.X == 0) | (v.X == v.W - 1), rgb(GOLD))
        if v.face == 'front':
            stamp('front', 0, 1, [('.' + r)[:4] if v.W < 6 else r for r in RUNES[first:first + v.H - (7 if fringe else 1)]], {'r': RUNE}, True)(v)
        if fringe:
            v.put(v.Y >= v.H - 5, rgb(GOLD)); v.put(v.Y == v.H - 5, rgb(PALE))
            v.put((v.Y >= v.H - 3) & (v.X % 2 == 0), rgb(BRONZE)); v.a[(v.Y == v.H - 1) & (v.X % 2 == 0), 3] = 0
    return f


def build():
    m = Model('holy')
    m.bones = {b: [p, o] for b, p, o in (('head', None, (0, 24, 0)), ('aro', 'head', (0, 29.5, 5.6)), ('body', None, (0, 24, 0)),
                                         ('falda_frente', 'body', (0, 12, -2.4)), ('falda_atras', 'body', (0, 12, 2.4)), ('falda_r', 'body', (4.2, 12, 0)), ('falda_l', 'body', (-4.2, 12, 0)),
                                         ('arm_r', None, (5, 22, 0)), ('arm_l', None, (-5, 22, 0)), ('manga_r', 'arm_r', (6.5, 13.4, 1.6)), ('manga_l', 'arm_l', (-6.5, 13.4, 1.6)),
                                         ('leg_r', None, (2, 12, 0)), ('leg_l', None, (-2, 12, 0)), ('boot_r', None, (2, 12, 0)), ('boot_l', None, (-2, 12, 0)))}
    # capucha: abierta adelante, se ve toda la cara
    m.box('head', (-4, 24, -4), (8, 8, 8), [silk(deep=.7), rect(('right',), GOLD, -.5, 0, 0, 99), rect(('left',), GOLD, 0, 0, .5, 99), clear('front'), clear('bottom')], .8, name='capucha')
    m.sym('head', (4, 24, -5.6), (1, 8, 2), [silk(phase=2), rect(('front',), GOLD, 0, 0, 99, 99), pat(PALE, lambda x, y: y % 4 == 1, faces='front'), pat(BLUE, lambda x, y: (y % 4 == 3) & (x == 0), faces='front')], .12, name='borde')
    m.box('head', (-5, 32, -5.6), (10, 1, 2), [silk(), rect('front', GOLD, 0, 0, 99, 99), pat(PALE, lambda x, y: x % 4 == 1, faces='front'), pat(BLUE, lambda x, y: (x % 4 == 3) & (y == 1), faces='front')], .14, name='borde_arriba')
    m.box('head', (-3, 29.4, 3.8), (6, 4, 3), silk(deep=.6), .3, (24, 0, 0), name='punta')
    m.box('head', (-2, 28.3, 6.0), (4, 3, 2), silk(deep=.6, phase=4), .15, (46, 0, 0), name='punta_chica')
    m.box('head', (-1, 31.5, -6.3), (2, 2, 1), [shine(GEM), rect('front', '#ffffff', 0, 0, .5, .5)], -.2, (0, 0, 45), name='gema')
    # aro de luz, detras de la cabeza
    for i in range(16):
        m.box('aro', (-2, 36.9, 5.1), (4, 1, 1), shine(LIGHT), -.27, (0, 0, i * 22.5), (0, 29.5, 5.6), name='aro', uv=None if i == 0 else m.cubes[-i])
    for i in range(8):
        m.box('aro', (-.5, 37.8, 5.1), (1, 3 if i % 2 == 0 else 2, 1), shine(RAY), -.33, (0, 0, i * 45), (0, 29.5, 5.6), name='rayo%d' % (i % 2), uv=None if i < 2 else m.cubes[-2])
    # cuerpo
    m.box('body', (-4, 12, -2), (8, 12, 4), [silk(), rect('front', BLUE, 2.5, 0, 5.5, 4), rect('front', NIGHT, 3, 0, 5, 3), rect('front', GOLD, 3.5, 4, 4.5, 99), pat(PALE, lambda x, y: (y % 4 == 0) & (np.abs(x - 7.5) < 1), 4, 99, 'front'),
                                             stamp('back', 0, 9, SUN, {'g': GOLD, 'p': PALE, 'r': RUNE}, True)], .42, name='tunica')
    m.box('body', (-5, 20, -3), (10, 4, 6), [silk(phase=3), *band(-2, 0), clear('front', 4, 0, 6, 99), clear('top', 2.5, 0, 7.5, 5), jag(6, 1, kind='dag')], .36, name='esclavina')
    m.sym('body', (1.35, 12, -3.55), (2, 12, 1), stole(0), .04, name='estola')
    m.sym('body', (1.35, 23.7, -3.5), (2, 1, 7), [shine(BLUE), rect('top', GOLD, 0, 0, .5, 99), rect('top', GOLD, 1.5, 0, 2, 99)], .07, name='estola_hombro')
    m.box('body', (-4, 11.6, -2), (8, 1, 4), [gold, pat(BRONZE, lambda x, y: (x + y) % 4 == 0)], .68, name='cordon')
    # falda: cuatro panos que siguen a las piernas (ver HolyArmorRenderer)
    hem = [*band(-2, 0)]
    m.box('falda_frente', (-4, 1, -3), (8, 11, 1), [silk(), *hem, rect('front', GOLD, 3.5, 0, 4.5, -2), pat(PALE, lambda x, y: (y % 4 == 0) & (np.abs(x - 7.5) < 1), 0, -2, 'front')], .3, name='pano_frente')
    m.box('falda_atras', (-4, 1, 2), (8, 11, 1), [silk(phase=5), *hem], .3, name='pano_atras')
    m.sym('falda', (3.7, 1, -3), (1, 11, 6), [silk(phase=1), *hem], .28, (0, 0, 4), (4, 12, 0), name='pano_costado')
    for s in (1, -1):
        m.box('falda_frente', (1.35 if s > 0 else -3.35, 3, -4.05), (2, 9, 1), stole(12 if s > 0 else 5, True), .04, name='estola_abajo%d' % s)
        m.box('falda_frente', (-.15 if s > 0 else -.95, 5.6 if s > 0 else 6.6, -4.3), (1, 6, 1), gold, -.28, (0, 0, 3 * s), (0, 12, -4), name='borla_hilo%d' % s)
        m.box('falda_frente', (-.15 if s > 0 else -.95, 3.9 if s > 0 else 4.9, -4.3), (1, 2, 1), [shine(GOLD), rows(PALE, 0, .5, shade=False), pat(BRONZE, lambda x, y: (x == 0) & (y > 1))], -.08, (0, 0, 3 * s), (0, 12, -4), name='borla%d' % s)
    m.box('body', (-1, 11.2, -4.1), (2, 2, 1), [gold, stamp('front', 0, 0, ['gppg', 'prrp', 'prrp', 'gppg'], {'g': GOLD, 'p': PALE, 'r': RUNE}, True)], -.1, name='broche')
    # mangas de campana, con el forro azul a la vista y una punta que cuelga
    m.sym('arm', (4, 17, -2), (4, 7, 4), [silk(), rows(GOLD, .5, 1, shade=False)], .46, name='manga')
    m.sym('arm', (4, 13, -3), (5, 5, 6), [silk(phase=2), *band(-2, 0), clear('bottom')], .14, name='campana')
    m.sym('arm', (4, 13.2, -3), (5, 4, 6), [shine(NIGHT), pat(GOLD, lambda x, y: (x * 5 + y * 3) % 11 == 0), clear('bottom'), clear('top')], -.12, name='forro')
    m.sym('manga', (5, 8.6, .8), (3, 5, 2), [silk(phase=4), *band(-1.5, 0), jag(6, 2)], .1, name='caida')
    # pantalon y sandalias vendadas
    m.sym('leg', (0, 3, -2), (4, 9, 4), [silk('#dcd8e2', '#8683a3', .8), rect(('right', 'left'), GOLD, 1.5, 0, 2, 99)], .3, name='pantalon')
    m.sym('boot', (0, 0, -2), (4, 5, 4), [silk('#e9e2d2', '#9c93a0', .3), pat(GOLD, lambda x, y: (x + y) % 6 == 0), pat(BRONZE, lambda x, y: (x - y) % 6 == 0), rows(PALE, 0, .5, shade=False), rows(BRONZE, -1, 0, shade=False)], .46, name='venda')
    m.box('boot_r', (0, 0, -3), (4, 1, 5), [gold], .4, name='suela'), m.box('boot_l', (-4, 0, -3), (4, 1, 5), [gold], .4, name='suela', uv=m.cubes[-1], mirror=True)
    m.pack()
    return m


def geo(m):
    out = []
    for b, (parent, o) in m.bones.items():
        cubes = []
        for c in m.cubes:
            if c['bone'] != b:
                continue
            (x, y, z), (w, h, d) = c['frm'], c['size']
            q = dict(origin=[-(x + w), y, z], size=[w, h, d], uv=list(c['uv']))
            if c['inflate']:
                q['inflate'] = c['inflate']
            if any(c['rot']):
                r, p = c['rot'], c['origin']
                q['rotation'], q['pivot'] = [-r[0], -r[1], r[2]], [-p[0], p[1], p[2]]
            if c['mirror']:
                q['mirror'] = True
            cubes.append({k: [round(float(t), 3) for t in v] if isinstance(v, list) and k != 'uv' else v for k, v in q.items()})
        bone = dict(name=BONES.get(b, b), pivot=[-o[0], o[1], o[2]])
        if parent:
            bone['parent'] = BONES.get(parent, parent)
        out.append({**bone, 'cubes': cubes})
    return {'format_version': '1.12.0', 'minecraft:geometry': [{'description': dict(identifier='geometry.holy', texture_width=m.W, texture_height=m.H, visible_bounds_width=4, visible_bounds_height=4, visible_bounds_offset=[0, 1, 0]), 'bones': out}]}


ICONS = {
    'hood': ['................', '.....oooooo.....', '....owwwwwwo....', '...owwwwwwwso...', '..owwggggggwso..', '..owgpgcgpggso..', '..owgnnnnnngso..', '..owgnnnnnngso..', '..owgnnnnnngso..', '..oswgnnnngwso..', '..oswgnnnngsso..', '...osgnnnngso...', '...osswnnwsso...', '..ogpgpwwgpgpo..', '..oooooooooooo..', '................'],
    'robes': ['....ooo..ooo....', '..oowwbnnbwwoo..', '.owwwwbnnbwwwwo.', 'owwgpgbrrbgpgwwo', 'owwswwbggbwwswwo', 'owsowwbrrbwwosso', 'ogpowwbggbwsogpo', 'onnowwbrrbwsonno', '.oogpgpggpgpgoo.', '...owwbrrbwso...', '...owwbggbwso...', '..owwwbrrbwwso..', '..owswbggbwsso..', '..owswbppbwsso..', '..ogpgpgpgpgpo..', '...oooooooooo...'],
    'trousers': ['................', '...oooooooooo...', '...ogpgpgpgpo...', '...ollllllllo...', '..olglllllkglo..', '..olgllkllkglo..', '..olgllkolkglo..', '..olglkoolkglo..', '..olglko.okglo..', '..olglko.okglo..', '..olglko.okglo..', '..olglko.okglo..', '..olglko.okglo..', '..ogpgpo.opgpo..', '...oooo...ooo...', '................'],
    'footpads': ['................', '................', '................', '..ooo......ooo..', '.ogpgo....ogpgo.', '.owwso....owwso.', '.ogwgo....ogwgo.', '.owgso....owgso.', '.ogwgo....ogwgo.', '.owgsoo..oowgso.', 'owwgwwso.owwgwwo', 'ogwwgwso.ogwwgwo', 'ogpgpgpo.ogpgpgo', '.oooooo...ooooo.', '................', '................']}
INK = dict(o='#4a3a2a', w=WHITE, s='#c3bdcb', g=GOLD, p=PALE, n=NIGHT, b=BLUE, r=RUNE, c=GEM, l='#dcd8e2', k='#a29fb8')


def main():
    m = build()
    tex = m.texture({})
    im = Image.fromarray(tex, 'RGBA')
    folder = os.path.join(A, 'textures', 'models', 'armor')
    im.save(os.path.join(folder, 'holy.png'), optimize=True)
    on = np.zeros(tex.shape[:2], bool)
    for c in SHINE:
        on |= (tex[..., :3] == rgb(c)).all(-1) & (tex[..., 3] > 0)
    glow = tex.copy()
    glow[~on] = 0
    Image.fromarray(glow, 'RGBA').save(os.path.join(folder, 'holy_glowmask.png'), optimize=True)
    os.makedirs(os.path.join(A, 'geo'), exist_ok=True)
    with open(os.path.join(A, 'geo', 'holy.geo.json'), 'w', newline='\n') as f:
        json.dump(geo(m), f, separators=(',', ':'))
    for name, art in ICONS.items():
        assert len(art) == 16 and all(len(r) == 16 for r in art), (name, [len(r) for r in art])
        icon = np.zeros((16, 16, 4), np.uint8)
        for y, line in enumerate(art):
            for x, ch in enumerate(line):
                if ch != '.':
                    icon[y, x] = (*rgb(INK[ch]).astype(int), 255)
        Image.fromarray(icon, 'RGBA').save(os.path.join(A, 'textures', 'item', 'holy_%s.png' % name), optimize=True)
    print(len(m.cubes), 'cubos, textura', im.size)


if __name__ == '__main__':
    main()
