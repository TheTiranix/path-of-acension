"""La armadura wintry: placas de hielo templado con filos de oro. Hombreras de tres laminas, peto con quilla y un copo que brilla, escarcelas, rodilleras,
guanteletes de campana, casco abierto con crin de oro y corona de hielo.
Referencias: arneses goticos de Kunz Lochner y Lorenz Helmschmied (hombreras de laminas, peto con quilla, escarcelas), y cristales de hielo.

Uso:  python tools/armor_models/wintry.py [vista.png]
Salida: assets/testamentodelacarne/geo/wintry.geo.json y textures/models/armor/wintry.png + wintry_glowmask.png. Coordenadas de Blockbench: el frente es -z y la derecha +x.
"""
import json
import os
import sys

import numpy as np
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, '..', 'npc_models'))
from kit import D, Model, clear, mixc, pat, rect, rgb, rows, stamp  # noqa: E402

A = os.path.join(HERE, '..', '..', 'src', 'main', 'resources', 'assets', 'testamentodelacarne')
SNOW, ICE, STEEL, SEAM = '#f3fbff', '#c3e4f3', '#6fa3c9', '#2a4f7c'
GOLD, PALE, BRONZE = '#dda532', '#ffe08a', '#94641c'
CORE, GLOW, CYAN = '#ecfdff', '#8cf0ff', '#49cdf0'                      # estos tres brillan
SHINE = (CORE, GLOW, CYAN)
BONES = {'head': 'armorHead', 'body': 'armorBody', 'arm_r': 'armorRightArm', 'arm_l': 'armorLeftArm', 'leg_r': 'armorRightLeg', 'leg_l': 'armorLeftLeg', 'boot_r': 'armorRightBoot', 'boot_l': 'armorLeftBoot'}


def plate(light=ICE, dark=STEEL, lames=0):
    """Placa pulida: reflejo vertical a un tercio, sombra abajo y una junta oscura en el borde. lames: cada cuantos texels empieza otra lamina."""
    def f(v):
        x, y = v.X / max(1, v.W - 1), v.Y / max(1, v.H - 1)
        if v.face == 'top':
            t = .95 - .25 * np.abs(x - .5)
        elif v.face == 'bottom':
            t = np.full((v.H, v.W), .05)
        else:
            if lames:
                y = (v.Y % lames) / max(1, lames - 1)
            t = .62 - .42 * y + .42 * np.exp(-((x - .32) / .13) ** 2) + .14 * np.exp(-((x - .8) / .07) ** 2)
        t = np.round(np.clip(t, 0, 1) * 6) / 6
        for k in np.unique(t):
            v.put(t == k, mixc(dark, light, k))
        if v.face not in ('top', 'bottom'):
            first = v.Y % lames == 0 if lames else v.Y == 0
            last = v.Y % lames == lames - 1 if lames else v.Y == v.H - 1
            v.put(first, mixc(SNOW, ICE, .45 if lames else 0)); v.put(last, mixc(SEAM, STEEL, .4 if lames else 0))
            v.put((v.X == v.W - 1) & ~first, mixc(SEAM, STEEL, .5))
    return f


def gold(v):
    v.put(True, rgb(GOLD))
    v.put((v.Y == 0) | (v.X % 5 == 1) & (v.Y < v.H - 1), rgb(PALE))
    v.put((v.Y == v.H - 1) & (v.H > 1), rgb(BRONZE))


def hem(y0=-1, y1=0, faces='sides'):
    """Filo de oro."""
    return [rows(GOLD, y0, y1, faces, shade=False), pat(PALE, lambda x, y: y == 0, y0, y1, faces), pat(BRONZE, lambda x, y: (y > 0) & (x % 6 == 5), y0, y1, faces)]


def ice(v):
    """Cristal: claro en la punta y en las aristas, celeste vivo adentro."""
    v.put(True, rgb(CYAN))
    v.put((v.X + v.Y * 2) % 7 < 2, rgb(GLOW))
    v.put((v.X == 0) | (v.Y < v.H * .3), rgb(GLOW))
    v.put((v.Y == 0) | (v.X == v.W - 1) & (v.Y < v.H * .6), rgb(CORE))


def rivets(n=6, y=1, faces='sides'):
    return pat(PALE, lambda a, b: (a % n == n // 2) & (b == y), faces=faces)


FLAKE = ['.....c.....', '....gcg....', '..c..c..c..', '...c.c.c...', '.g..ccc..g.', 'cccccgccccc', '.g..ccc..g.', '...c.c.c...', '..c..c..c..', '....gcg....', '.....c.....']


def spike(m, bone, x, y, z, w, h, rot, name, both=True):
    """Una punta de hielo: dos cajas, la de arriba mas fina."""
    put = m.sym if both else m.box
    put(bone, (x - w / 2, y, z - w / 2), (w, h, w), ice, -.08, rot, (x, y, z), name=name)
    put(bone, (x - w / 4, y + h - .1, z - w / 4), (w / 2, h * .6, w / 2), ice, -.04, rot, (x, y, z), name=name + '_punta')


def build():
    m = Model('wintry')
    m.bones = {b: [p, o] for b, p, o in (('head', None, (0, 24, 0)), ('body', None, (0, 24, 0)), ('arm_r', None, (5, 22, 0)), ('arm_l', None, (-5, 22, 0)),
                                         ('leg_r', None, (2, 12, 0)), ('leg_l', None, (-2, 12, 0)), ('boot_r', None, (2, 12, 0)), ('boot_l', None, (-2, 12, 0)))}
    # ---- casco abierto: frente con visera levantada, carrilleras y crin de oro
    m.box('head', (-4, 24, -4), (8, 8, 8), [plate(), *hem(-1, 0), rows(GOLD, 2, 2.5, ('right', 'left', 'back'), shade=False), clear('front', .5, 3, 7.5, 99), clear('bottom')], .82, name='casco')
    m.box('head', (-4.5, 29.4, -5.6), (9, 2, 2), [plate(), *hem(-1, 0), rivets(6, 1, 'front')], .1, (-10, 0, 0), name='visera')
    m.box('head', (-1, 29.2, -6.1), (2, 3, 1), [gold, stamp('front', 0, 1, ['.gc.', 'gccg', 'gccg', '.gg.'], {'g': GLOW, 'c': CORE}, True)], .05, (-10, 0, 0), name='gema')
    m.sym('head', (3.9, 23.4, -4.9), (1, 6, 4), [plate(), rect(('front', 'right'), GOLD, 0, 0, .5, 99), *hem(-1, 0), rivets(4, 3, 'right')], .12, (0, 0, -3), name='carrillera')
    m.box('head', (-.5, 32.3, -4.6), (1, 2, 9.4), [gold], .12, name='crin')
    m.box('head', (-.5, 27.2, 4.6), (1, 6, 1), [gold], .12, name='crin_atras')
    m.box('head', (-4.5, 23.6, 3.6), (9, 3, 2), [plate(lames=3), *hem(-1, 0)], .2, (16, 0, 0), name='cubrenuca')
    spike(m, 'head', 0, 33.4, -4.6, 1.6, 3.4, (-14, 0, 0), 'corona', False)
    spike(m, 'head', 2.7, 32.0, -4.8, 1.4, 2.8, (-12, 0, -16), 'corona_media')
    spike(m, 'head', 4.7, 30.8, -3.4, 1.2, 2.4, (0, 0, -34), 'corona_lado')
    # ---- torso
    m.box('body', (-4, 12, -2), (8, 12, 4), [plate(lames=6), clear('bottom')], .5, name='coraza')
    m.box('body', (-4, 16.4, -3.6), (8, 6, 2), [plate(), *hem(-.5, 0), rect('front', GOLD, 0, 0, .5, 99), rect('front', GOLD, 7.5, 0, 8, 99), rect('front', GOLD, 0, 0, 8, .5),
                                                stamp('front', 0, 1, FLAKE, {'g': GLOW, 'c': CORE}, True)], .22, (4, 0, 0), name='peto')
    m.box('body', (-3, 13.6, -3.2), (6, 3, 1), [plate(lames=3), rect('front', GOLD, 2.5, 0, 3.5, 99), pat(PALE, lambda x, y: (y % 3 == 0) & (np.abs(x - 5.5) < 1), faces='front')], .22, name='abdomen')
    m.box('body', (-3.6, 15.4, 1.9), (7.2, 7, 1.4), [plate(lames=5), rect('back', GOLD, 3.1, 0, 4.1, 99), *hem(-.5, 0)], .2, name='espaldar')
    m.box('body', (-4.4, 22.8, -3), (8.8, 2, 6), [plate(), *hem(0, .5), rivets(6, 2), clear('top', 1.2, 1, 7.6, 5)], .16, name='gorguera')
    m.box('body', (-4, 11.6, -2), (8, 1.5, 4), [gold, pat(BRONZE, lambda x, y: (x % 4 == 0) & (y == 1))], .74, name='cinto')
    m.box('body', (-1.2, 11.1, -3.7), (2.4, 2.4, 1), [gold, stamp('front', 0, 1, ['.gg.', 'gccg', '.gg.'], {'g': GLOW, 'c': CORE}, True)], .06, (0, 0, 45), name='hebilla')
    # ---- brazos: hombrera de tres laminas con filo, codera y guantelete
    m.sym('arm', (4, 12, -2), (4, 12, 4), [plate(lames=6), clear('bottom')], .34, name='brazal')
    m.sym('arm', (3.6, 21.6, -3.2), (5.8, 3, 6.4), [plate(), *hem(-1, 0), rivets(6, 2), rect('top', GOLD, 0, 0, 99, .5), rect('top', GOLD, 0, 5.9, 99, 6.4)], .22, (0, 0, 10), (5, 22, 0), name='hombrera')
    m.sym('arm', (4.6, 19.6, -2.9), (4.6, 3, 5.8), [plate(), *hem(-1, 0)], .16, (0, 0, 5), (5, 22, 0), name='hombrera_media')
    m.sym('arm', (4.8, 17.8, -2.6), (3.9, 2.6, 5.2), [plate(), *hem(-.5, 0)], .12, (0, 0, 2), (5, 22, 0), name='hombrera_baja')
    m.sym('arm', (3.4, 23.2, -3.4), (1, 3, 6.8), [plate(), rows(GOLD, 0, .5, shade=False)], .1, (0, 0, 16), (4, 23, 0), name='guardacuello')
    spike(m, 'arm', 7.4, 24.2, -1.7, 1.5, 2.8, (-10, 0, -20), 'cristal_a')
    spike(m, 'arm', 8.6, 23.4, .9, 1.7, 3.6, (8, 0, -34), 'cristal_b')
    spike(m, 'arm', 6.2, 24.5, 1.4, 1.1, 2.0, (14, 0, -8), 'cristal_c')
    m.sym('arm', (7.6, 15.9, -1.4), (1, 2.6, 2.8), [gold, stamp('right', 0, 1, ['.gg.', 'gccg', '.gg.'], {'g': GLOW, 'c': CORE}, True)], .12, name='codera')
    m.sym('arm', (3.7, 12.6, -2.4), (4.6, 3, 4.8), [plate(), rows(GOLD, 0, .6, shade=False), pat(PALE, lambda x, y: y == 0), *hem(-.5, 0)], .34, name='guantelete')
    m.sym('arm', (4.2, 11.7, -2.5), (3.6, 1.6, 1), [plate(lames=2)], .2, name='nudillos')
    # ---- piernas: escarcelas colgadas del cinto, quijotes y rodillera con cresta
    m.sym('leg', (0, 3, -2), (4, 9, 4), [plate(lames=9), rect(('right', 'left'), GOLD, 1.7, 0, 2.2, 99)], .36, name='quijote')
    m.sym('leg', (.1, 8, -3.2), (3.8, 4.4, 1), [plate(lames=4), *hem(-1, 0), rect('front', GOLD, 0, 0, .4, 99), rect('front', GOLD, 3.4, 0, 3.8, 99)], .2, (-7, 0, 0), (2, 12, -2.4), name='escarcela')
    m.sym('leg', (3.9, 7.6, -2.4), (1, 4.8, 4.8), [plate(lames=4), *hem(-1, 0)], .18, (0, 0, 7), (4, 12, 0), name='escarcela_lado')
    m.sym('leg', (.1, 7.8, 2.1), (3.8, 4.4, 1), [plate(lames=4), *hem(-1, 0)], .16, (6, 0, 0), (2, 12, 2.4), name='culera')
    m.sym('leg', (.4, 4.3, -3.2), (3.2, 2.8, 1.4), [plate(), *hem(0, .5), *hem(-.5, 0), stamp('front', 0, 2, ['gc', 'gc'], {'g': GLOW, 'c': CORE}, True)], .14, name='rodillera')
    # ---- botas: greba con filo, escarpe de laminas y alas de hielo en el tobillo
    m.sym('boot', (0, 0, -2), (4, 6, 4), [plate(), rows(GOLD, 0, .6, shade=False), pat(PALE, lambda x, y: y == 0), rect('front', GOLD, 1.6, 0, 2.4, 99), rect('back', GOLD, 1.6, 0, 2.4, 99)], .56, name='greba')
    m.sym('boot', (0, 0, -4), (4, 2, 3), [plate(lames=2), rect('top', GOLD, 1.6, 0, 2.4, 99), *hem(-.5, 0)], .4, name='escarpe')
    spike(m, 'boot', 4.5, 3.6, .9, 1.1, 1.8, (18, 0, -26), 'ala')
    for c in m.cubes: # la textura va de a medio pixel; la pieza mide lo que diga
        c['real'], c['size'] = c['size'], tuple(max(.5, np.ceil(k * D - .01) / D) for k in c['size'])
    m.pack()
    return m


def geo(m):
    out = []
    for b, (parent, o) in m.bones.items():
        cubes = []
        for c in m.cubes:
            if c['bone'] != b:
                continue
            (x, y, z), (w, h, d) = c['frm'], c['real']
            q = dict(origin=[-(x + w), y, z], size=[w, h, d], uv=faces(c))
            if c['inflate']:
                q['inflate'] = c['inflate']
            if any(c['rot']):
                r, p = c['rot'], c['origin']
                q['rotation'], q['pivot'] = [-r[0], -r[1], r[2]], [-p[0], p[1], p[2]]
            cubes.append({k: [round(float(t), 3) for t in v] if isinstance(v, list) else v for k, v in q.items()})
        out.append(dict(name=BONES[b], pivot=[-o[0], o[1], o[2]], cubes=cubes))
    return {'format_version': '1.12.0', 'minecraft:geometry': [{'description': dict(identifier='geometry.wintry', texture_width=m.W, texture_height=m.H, visible_bounds_width=4, visible_bounds_height=4, visible_bounds_offset=[0, 1, 0]), 'bones': out}]}


def faces(c):
    """UV por cara: hay medidas con decimales, y el UV de caja del juego las redondea."""
    w, h, d = c['size']
    u, t = c['uv']
    out = {'up': (d, 0, w, d), 'down': (d + w, 0, w, d), 'east': (0, d, d, h), 'north': (d, d, w, h), 'west': (d + w, d, d, h), 'south': (2 * d + w, d, w, h)}
    if c['mirror']:
        out['east'], out['west'] = out['west'], out['east']
    done = {}
    for k, (x, y, a, b) in out.items():
        x, y = u + x, t + y
        if k == 'down':
            y, b = y + b, -b
        if c['mirror']:
            x, a = x + a, -a
        done[k] = {'uv': [round(x, 3), round(y, 3)], 'uv_size': [round(a, 3), round(b, 3)]}
    return done


def turn(r):
    a, b, c = np.radians(r)
    X = np.array([[1, 0, 0], [0, np.cos(a), -np.sin(a)], [0, np.sin(a), np.cos(a)]])
    Y = np.array([[np.cos(b), 0, np.sin(b)], [0, 1, 0], [-np.sin(b), 0, np.cos(b)]])
    Z = np.array([[np.cos(c), -np.sin(c), 0], [np.sin(c), np.cos(c), 0], [0, 0, 1]])
    return Z @ Y @ X


def view(m, tex, path, angles=((25, 8), (-150, 8), (90, 4))):
    """Vista rapida sin abrir nada: cada cara, texel por texel, con profundidad."""
    S = 14
    sheet = Image.new('RGB', (len(angles) * 34 * S, 44 * S), (104, 110, 122))
    body = [((-4, 24, -4), (8, 8, 8)), ((-4, 12, -2), (8, 12, 4)), ((4, 12, -2), (4, 12, 4)), ((-8, 12, -2), (4, 12, 4)), ((0, 0, -2), (4, 12, 4)), ((-4, 0, -2), (4, 12, 4))]
    cubes = m.cubes + [dict(frm=f, real=s, inflate=0, rot=(0, 0, 0), origin=(0, 0, 0), skin=True) for f, s in body]
    for i, (yaw, pitch) in enumerate(angles):
        V = turn((pitch, 0, 0)) @ turn((0, yaw, 0))
        W, H = 34 * S, 44 * S
        depth, img = np.full((H, W), 1e9), np.full((H, W, 3), (104, 110, 122), float)
        for c in cubes:
            (x, y, z), (w, h, d), g = c['frm'], c['real'], c['inflate']
            R, o = turn(c['rot']), np.array(c['origin'], float)
            lo, hi = np.array((x - g, y - g, z - g)), np.array((x + w + g, y + h + g, z + d + g))
            for face, n in (('up', (0, 1, 0)), ('down', (0, -1, 0)), ('east', (1, 0, 0)), ('west', (-1, 0, 0)), ('north', (0, 0, -1)), ('south', (0, 0, 1))):
                N = V @ R @ np.array(n, float)
                a = np.linspace(0, 1, int(max(w, d) * S * 1.6) + 2); b = np.linspace(0, 1, int(max(h, d) * S * 1.6) + 2)
                a, b = [q.ravel() for q in np.meshgrid(a, b)]
                if face in ('north', 'south'):
                    p = np.stack([hi[0] + (lo[0] - hi[0]) * a if face == 'north' else lo[0] + (hi[0] - lo[0]) * a, hi[1] + (lo[1] - hi[1]) * b, np.full_like(a, lo[2] if face == 'north' else hi[2])], 1)
                elif face in ('east', 'west'):
                    p = np.stack([np.full_like(a, hi[0] if face == 'east' else lo[0]), hi[1] + (lo[1] - hi[1]) * b, (hi[2] + (lo[2] - hi[2]) * a) if face == 'east' else (lo[2] + (hi[2] - lo[2]) * a)], 1)
                else:
                    p = np.stack([hi[0] + (lo[0] - hi[0]) * a, np.full_like(a, hi[1] if face == 'up' else lo[1]), hi[2] + (lo[2] - hi[2]) * b], 1)
                if c.get('skin'):
                    col = np.tile((196., 150., 120.), (len(a), 1)); keep = np.ones(len(a), bool)
                else:
                    f = faces(c)[face]
                    tu = np.clip(((f['uv'][0] + f['uv_size'][0] * np.clip(a, .001, .999)) * D).astype(int), 0, tex.shape[1] - 1); tv = np.clip(((f['uv'][1] + f['uv_size'][1] * np.clip(b, .001, .999)) * D).astype(int), 0, tex.shape[0] - 1)
                    t = tex[tv, tu].astype(float); keep = t[:, 3] > 10; col = t[:, :3]
                q = (V @ ((R @ (p - o).T) + o[:, None] - np.array([[0], [18.5], [0]]))).T
                sx, sy = (W / 2 - q[:, 0] * S).astype(int), (H / 2 - q[:, 1] * S).astype(int)
                ok = keep & (sx >= 0) & (sx < W) & (sy >= 0) & (sy < H)
                order = np.argsort(-q[ok, 2]); sx, sy, z_, col = sx[ok][order], sy[ok][order], q[ok, 2][order], col[ok][order]
                near = z_ < depth[sy, sx]
                lit = .72 + .28 * max(0, -N[2]) + .12 * N[1]
                depth[sy[near], sx[near]] = z_[near]; img[sy[near], sx[near]] = np.clip(col[near] * lit, 0, 255)
        sheet.paste(Image.fromarray(img.astype(np.uint8)), (i * W, 0))
    sheet.save(path)


def main():
    m = build()
    tex = m.texture({})
    folder = os.path.join(A, 'textures', 'models', 'armor')
    Image.fromarray(tex, 'RGBA').save(os.path.join(folder, 'wintry.png'), optimize=True)
    on = np.zeros(tex.shape[:2], bool)
    for c in SHINE:
        on |= (tex[..., :3] == rgb(c)).all(-1) & (tex[..., 3] > 0)
    glow = tex.copy()
    glow[~on] = 0
    Image.fromarray(glow, 'RGBA').save(os.path.join(folder, 'wintry_glowmask.png'), optimize=True)
    with open(os.path.join(A, 'geo', 'wintry.geo.json'), 'w', newline='\n') as f:
        json.dump(geo(m), f, separators=(',', ':'))
    if len(sys.argv) > 1:
        view(m, tex, sys.argv[1])
    print(len(m.cubes), 'cubos, textura', tex.shape[1], tex.shape[0])


if __name__ == '__main__':
    main()
