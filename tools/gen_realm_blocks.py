"""Los bloques propios de las cuatro dimensiones (Tidal Ossuary, Synthetic Wasteland, la Luna y Ashen Realm): texturas, modelos, botin, etiquetas y nombres.
Dibujo propio, hecho con ruido que se repite sin costura y paletas de pocos tonos.

Uso:  python tools/gen_realm_blocks.py [muestra.png]
"""
import json
import os
import sys

import numpy as np
from PIL import Image

RES = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), 'src/main/resources')
TEX = os.path.join(RES, 'assets/tcorigenes/textures/block/realm')
YY, XX = np.mgrid[0:16, 0:16]
done = {}


def hexes(text):
    return np.array([[int(h[i:i + 2], 16) for i in (0, 2, 4)] for h in text.split()], float)


def noise(seed, cells, wx=1):
    """Ruido suave que se repite cada 16 pixeles, de 0 a 1. wx: estirado a lo ancho."""
    rng = np.random.default_rng(seed)
    cx = max(1, cells // wx)
    g = rng.uniform(0, 1, (cells, cx))
    y, x = YY * cells / 16, XX * cx / 16
    iy, ix = y.astype(int), x.astype(int)
    fy, fx = y - iy, x - ix
    fy, fx = fy * fy * (3 - 2 * fy), fx * fx * (3 - 2 * fx)
    a, b = g[iy % cells, ix % cx], g[iy % cells, (ix + 1) % cx]
    c, d = g[(iy + 1) % cells, ix % cx], g[(iy + 1) % cells, (ix + 1) % cx]
    return (a + (b - a) * fx) * (1 - fy) + (c + (d - c) * fx) * fy


def grain(seed):
    return np.random.default_rng(seed).uniform(0, 1, (16, 16))


def spread(v):
    """El mismo dibujo con todos los tonos usados por igual."""
    return v.ravel().argsort().argsort().reshape(v.shape) / (v.size - 1)


def tones(palette, v):
    return palette[np.clip((v * len(palette)).astype(int), 0, len(palette) - 1)]


def rock(palette, seed, coarse=4, fine=8, speck=0.35, wx=1):
    return tones(palette, spread(noise(seed, coarse, wx) + 0.6 * noise(seed + 1, fine, wx) + speck * grain(seed + 2)) ** 1.15)


def smooth(color, seed, swing, widest):
    """Casi liso: un solo color con un vaiven chico. Sin manchas mas anchas que widest pixeles, que son las que al repetirse arman una cuadricula."""
    waves, f = np.fft.fft2(grain(seed)), np.fft.fftfreq(16)
    waves[np.hypot(f[:, None], f[None]) < 1 / widest] = 0
    v = np.fft.ifft2(waves).real
    return hexes(color)[0] + swing * np.clip(v / v.std(), -2, 2)[..., None]


def cracks(picture, seed, dark, light=None, count=3, length=11):
    """Grietas que caminan; con luz del lado de abajo."""
    rng = np.random.default_rng(seed)
    for _ in range(count):
        x, y, a = rng.uniform(0, 16), rng.uniform(0, 16), rng.uniform(0, 6.28)
        for _ in range(length):
            i, j = int(y) % 16, int(x) % 16
            picture[i, j] = dark
            if light is not None:
                picture[(i + 1) % 16, j] = light
            a += rng.uniform(-0.8, 0.8)
            x, y = x + np.cos(a), y + np.sin(a)
    return picture


def bricks(base, mortar, high, low, rows, offset):
    """rows: alto de cada hilada. offset: cada cuanto hay una junta vertical en cada una."""
    out, y = base.copy(), 0
    for h, joints in zip(rows, offset):
        out[y + h - 1] = mortar
        for x in joints:
            out[y:y + h, x % 16] = mortar
            out[y:y + h - 1, (x + 1) % 16] = out[y:y + h - 1, (x + 1) % 16] * 0.5 + high * 0.5
            out[y:y + h - 1, (x - 1) % 16] = out[y:y + h - 1, (x - 1) % 16] * 0.6 + low * 0.4
        for x in range(16):
            if x not in [j % 16 for j in joints]:
                out[y, x] = out[y, x] * 0.45 + high * 0.55
                out[y + h - 2, x] = out[y + h - 2, x] * 0.6 + low * 0.4
        y += h
    return out


def panel(base, high, low, rivet=None, inset=0):
    out = base.copy()
    a, b = inset, 15 - inset
    out[a, a:b + 1] = high
    out[a:b + 1, a] = high
    out[b, a:b + 1] = low
    out[a:b + 1, b] = low
    if rivet is not None:
        for y in (a + 2, b - 2):
            for x in (a + 2, b - 2):
                out[y, x] = rivet
                out[y + 1, x] = low
    return out


def save(name, picture, alpha=None):
    picture = np.clip(picture, 0, 255).astype(np.uint8)
    if alpha is None:
        alpha = np.full(picture.shape[:2], 255)
    image = Image.fromarray(np.dstack([picture, np.asarray(alpha, np.uint8)]), 'RGBA')
    image.save(os.path.join(TEX, name + '.png'))
    done[name] = image


def art(name, rows, colors):
    """Un dibujo de 16x16 escrito letra por letra; el punto es transparente."""
    rows = [r.ljust(16, '.')[:16] for r in rows.strip('\n').split('\n')]
    rows = ['.' * 16] * (16 - len(rows)) + rows
    picture, alpha = np.zeros((16, 16, 3)), np.zeros((16, 16))
    for y, row in enumerate(rows):
        for x, c in enumerate(row):
            if c != '.':
                picture[y, x] = hexes(colors[c])[0]
                alpha[y, x] = 255
    save(name, picture, alpha)


def glow(name, base, light, mask):
    """Deja aparte la capa que brilla sola en lo oscuro."""
    save(name, np.where(mask[..., None], light, base))
    save(name + '_glow', light, np.where(mask, 255, 0))


os.makedirs(TEX, exist_ok=True)

# ------------------------------------------------------------------ Tidal Ossuary: azul, azul oscuro y negro
ABYSS = hexes('070a14 0a1020 0e162b 131d38 192647 213157')
SILT = hexes('05070d 080b14 0b101c 0f1625 141d30')
stone = cracks(rock(ABYSS, 11), 12, ABYSS[0], ABYSS[4])
save('abyssal_stone', stone)
silt = rock(SILT, 21, 3, 8, 0.9)
silt[grain(23) > 0.975] = hexes('2b4266')[0]
save('abyssal_silt', silt)
CITY = hexes('0a121b 0e1a26 132433 183041 1f3d50')
wall = bricks(rock(CITY, 31, 4, 8, 0.3), CITY[0] * 0.6, hexes('2d5568')[0], CITY[0], [9, 7], [[5], [13]])
save('cyclopean_bricks', wall)
rune = np.zeros((16, 16), bool)
for y, row in enumerate(('................', '....XXXXXXX.....', '...X.......X....', '..X..XXXX...X...', '..X.X....X..X...', '..X.X.XX.X..X...', '..X.X.X..X..X...', '..X.X..XX...X...',
                         '..X..X......X...', '...X..XXXXXX....', '....X...........', '.....XXX..X..X..', '........X.X.X...', '...X.X...XXX....', '....X.....X.....', '................')):
    rune[y] = [c == 'X' for c in row]
glow('cyclopean_glyph', panel(rock(CITY, 33, 4, 8, 0.3), CITY[4], CITY[0]), tones(hexes('1f8f9e 35c4c4 7ff5e0'), noise(34, 4)), rune)
flesh = rock(hexes('0c1028 131a3c 1b2550 263468 36478a'), 45, 4, 8, 0.25)
flesh[spread(noise(47, 5)) > 0.86] = hexes('5168b4')[0]
save('abyssal_flesh', flesh)
BONE = hexes('4a5a70 5f7189 7789a0 91a3b6 adbccb')
bone = rock(BONE, 41, 8, 8, 0.35, 4)
bone = np.where((grain(42)[0] > 0.72)[None, :, None], bone * 0.78, bone)
save('leviathan_bone', cracks(bone, 43, BONE[0] * 0.8, None, 2, 6))
rings = np.hypot(XX - 7.5, YY - 7.5) + 1.5 * noise(44, 4)
save('leviathan_bone_top', tones(BONE[::-1], np.clip(np.abs(np.sin(rings * 1.15)) * 0.55 + rings / 22, 0, 0.99)))
for name, seed, dark, light in (('lumen_coral', 51, '08222f 0b3444 0f4b5c', '1fa6b8 49e0dc a8fff0'), ('gloom_coral', 61, '150d2c 21123f 2f1a57', '6a3fd0 9a6bff d8b8ff')):
    pores = noise(seed, 8) * 0.6 + 0.4 * noise(seed + 1, 4)
    glow(name, tones(hexes(dark), spread(noise(seed + 2, 6) + 0.4 * grain(seed))), tones(hexes(light), spread(pores)), spread(pores) > 0.62)
art('lumen_fan', '''
...a....a....a..
...b.a..b..a.b..
.a.b.b.ab..b.b.a
.b.bab.bb.ab.b.b
.bbdbb.dbbbd.bbb
..bdb.bdbb.dbbd.
..bdbbbdb.bdb.d.
...ddb.d.bbd.dd.
...bdd.dbbddbd..
....bddd.dd.dd..
.....bdddd.dd...
......ddddd.....
.......ddd......
.......dd.......
.......dd.......
......dddd......''', {'a': 'b8fff2', 'b': '36c9cf', 'd': '125062'})
art('abyss_kelp', '''
.......b........
......bc........
.....bcc..b.....
.....bcd.bc.....
......cdbcc.....
......dcccd.....
..b...ddcd......
..cb..dd........
..dcb.dd..b.....
...dcbdd.bc.....
....ccddbcc.....
.....ddccd......
......dcd.......
......dd........
......dd........
.....ddd........''', {'b': '2a5a8c', 'c': '1b3b66', 'd': '0f2140'})
art('abyss_kelp_top', '''
................
................
........a.......
.......aba......
........a.......
.......b........
......bc..b.....
......cb.bc.....
..b...ccbcc.....
..cb..dccd......
...cb.dd........
...dcbdd.b......
....ccddbc......
.....ddcc.......
......dd........
......dd........''', {'a': '9fe8ff', 'b': '2a5a8c', 'c': '1b3b66', 'd': '0f2140'})
art('lure_stalk', '''
...aa...........
..abba....aa....
..abba...abba...
...aa.d..abba...
.....dd...aa....
....d.....d.....
....d....d......
.d..dd..d...a...
abd..d..d..aba..
.a.d.dd.d..da...
...dd.dd..d.....
....dd.d.d......
.....dddd.......
......ddd.......
......dd........
.....dddd.......''', {'a': '58d8ff', 'b': 'e8ffff', 'd': '1a2c55'})
art('tube_worms', '''
................
..rr............
.rRRr.....rr....
.rRRr....rRRr...
..rr..rr.rRRr...
..ww.rRRr.rr....
..ww.rRRr.ww....
..wv..rr..wv.rr.
..wv..ww..wvrRRr
..wv..wv..wvrRRr
..wv..wv..wv.rr.
..wv..wv..wv.wv.
..wv..wv..wv.wv.
..wv..wv..wv.wv.
..wv..wv..wv.wv.
.wwv.wwv.wwvwwv.''', {'r': '5a2a8f', 'R': 'c07bff', 'w': '7f93ac', 'v': '4a5a74'})
art('salt_thorn', '''
................
.......a........
...a...b....a...
...b..ab....b...
....b..b.a.b....
.a...b.bb.b.....
..b..bb.b..a....
...bb.b.b.b.....
....b.bbbb......
.....bbb........
......bb........
......bb........
.....cbb........
......bb.c......
......bbc.......
......bb........''', {'a': '9fb2c6', 'b': '3b4a60', 'c': '26324a'})

# ------------------------------------------------------------------ Synthetic Wasteland: metal muerto y luz
SCRAP = hexes('15151b 1d1d25 262730 31323d 40404c')
scrap = rock(SCRAP, 71, 5, 8, 0.8)
scrap[grain(73) > 0.965] = hexes('7a4a2a')[0]
scrap[grain(74) > 0.975] = hexes('8a93a6')[0]
save('scrap_ground', scrap)
RUST = hexes('2a1612 41211a 5c3021 7a4229 98583a')
rust = panel(rock(RUST, 81, 4, 8, 0.45), RUST[4], RUST[0], hexes('b07a50')[0])
patch = spread(noise(83, 4)) > 0.68
rust = np.where(patch[..., None], tones(hexes('2b2f3a 39404d 4a5362'), noise(84, 8)), rust)
save('rusted_plating', rust)
ALLOY = hexes('1c212b 232a36 2b3442 344050')
alloy = panel(rock(ALLOY, 91, 4, 8, 0.25), hexes('52627a')[0], hexes('10131a')[0], hexes('6e819c')[0])
alloy[8] = hexes('141821')[0]
alloy[9] = hexes('45536a')[0]
save('alloy_plating', alloy)
stripes = ((XX + YY) // 4) % 2 == 0
save('hazard_plating', np.where(stripes[..., None], tones(hexes('b8851a d9a326 f0bf3e'), spread(noise(95, 5) + 0.6 * grain(96))), tones(hexes('15161b 1c1d24 26272f'), noise(97, 5))))
grate = np.where((YY % 4 < 2)[..., None], hexes('0c0e13')[0], hexes('4a5668')[0])
grate[YY % 4 == 2] = hexes('6d7d95')[0]
save('vent_grate', panel(grate, hexes('5d6d85')[0], hexes('1a1f29')[0]))
board = rock(hexes('06131a 081a22 0a212a 0d2932'), 101, 4, 8, 0.4)
way = np.zeros((16, 16), bool)
for line in (((0, 3), (6, 3), (9, 6), (9, 10), (15, 10)), ((3, 15), (3, 9), (5, 7)), ((12, 0), (12, 4), (15, 4)), ((0, 12), (2, 12)), ((7, 15), (7, 12), (11, 12), (13, 14), (13, 15))):
    for (x0, y0), (x1, y1) in zip(line, line[1:]):
        for t in range(17):
            way[round(y0 + (y1 - y0) * t / 16), round(x0 + (x1 - x0) * t / 16)] = True
circuit = np.where(way[..., None], hexes('1f6a63')[0], board)
for x, y in ((5, 7), (12, 4), (2, 12), (9, 10), (11, 12)):
    circuit[y, x] = hexes('e0b060')[0]
save('circuit_board', circuit)
for name, seed, dark, mid, light in (('neon_cyan', 111, '0a1a22', '12c8e6', 'c8fbff'), ('neon_magenta', 113, '1e0a1e', 'e81fb0', 'ffd0f4'), ('neon_amber', 115, '22150a', 'ff8a1a', 'ffe9b0')):
    base = np.broadcast_to(hexes(dark)[0], (16, 16, 3)) * (0.8 + 0.5 * noise(seed, 5)[..., None])
    line = np.zeros((16, 16))
    for k in (3, 12):
        line[k] = line[:, k] = 1
    line[7:9, 7:9] = 1
    halo = np.maximum.reduce([np.roll(line, s, a) for s in (-1, 1) for a in (0, 1)])
    light_map = np.where((line > 0)[..., None], hexes(light)[0], hexes(mid)[0])
    glow(name, base, light_map, (line > 0) | (halo > 0))
# un armario de servidores: tres cuadros con otras lucecitas prendidas
rack = np.zeros((48, 16, 3))
lamps = np.zeros((48, 16), bool)
for f in range(3):
    one = panel(np.where((YY % 4 == 3)[..., None], hexes('0a0c11')[0], tones(hexes('171b24 1c212c 222835'), noise(121, 6))), hexes('3b475a')[0], hexes('0a0c11')[0])
    rng = np.random.default_rng(130 + f)
    for y in range(1, 15, 4):
        for x in range(3, 13):
            if rng.random() < 0.42:
                one[y, x] = hexes(['27e6c3', '27e6c3', '3aa8ff', 'ff5a3a'][rng.integers(4)])[0]
                lamps[f * 16 + y, x] = True
    rack[f * 16:f * 16 + 16] = one
glow('server_rack', rack, rack, lamps)
coil = np.where((YY % 3 == 0)[..., None], hexes('3a1c10')[0], tones(hexes('8a4a22 b8662e e08c46'), np.clip(1 - np.abs(XX - 6.5) / 8, 0, 0.99)))
coil[:, :2] = coil[:, 14:] = hexes('1b1f29')[0]
save('tesla_coil', coil)
save('tesla_coil_top', panel(np.where((np.abs(np.hypot(XX - 7.5, YY - 7.5) - 4.5) < 1.2)[..., None], hexes('c8763a')[0], tones(ALLOY, noise(141, 4))), hexes('52627a')[0], hexes('10131a')[0]))
core = np.clip(1.15 - np.hypot(XX - 7.5, YY - 7.5) / 9 + 0.35 * noise(143, 5), 0, 0.99)
save('tesla_core', tones(hexes('2a3cc0 3f7bff 6fc4ff b8f0ff ffffff'), core))
art('wire_sprout', '''
................
...........a....
....b......k....
....k......k....
....kk....kk....
.....k....k..a..
.a...k...kk..k..
.k...kk..k..kk..
.kk...k.kk.kk...
..kk..k.k..k....
...kk.kkk.kk....
....kk.kkkk.....
.....kkkkk......
......kkk.......
......rkk.......
.....rkkkr......''', {'a': '39ffe0', 'b': 'ff4fd0', 'k': '2a2f3c', 'r': '6a3a24'})
art('rebar', '''
................
..r.............
..r......s......
..rr.....s......
...r....ss......
...r....s....r..
...r....s...rr..
...rr...s...r...
....r..ss..rr...
....r..s...r....
....r..s..rr....
....rr.s..r.....
.....r.s.rr.....
....crcscrc.....
...ccccccccc....
..ccdcccdcccc...''', {'r': '8a4a2c', 's': '5a3422', 'c': '4a4c58', 'd': '33343e'})

# ------------------------------------------------------------------ la Luna: gris sobre gris
save('moon_dust', smooth('939398', 151, 3.2, 4))
save('bright_moon_dust', smooth('b1b1b5', 157, 3.2, 4))
rocky = smooth('6d6d73', 161, 4, 6)
save('moon_rock', rocky)
save('moon_basalt', smooth('37373e', 171, 3.2, 6))
ore = rocky.copy()
rng = np.random.default_rng(183)
for x, y, r in ((4, 4, 2.0), (11, 3, 1.5), (8, 9, 2.1), (13, 12, 1.7), (3, 12, 1.6)):
    d = np.hypot(XX - x, (YY - y) * 1.15) + 0.7 * grain(int(x * 31 + y))
    ore[d < r + 1.1] = hexes('404045')[0]
    lump = d < r
    ore[lump] = tones(hexes('14161c 1e222b 2c323f'), grain(184))[lump]
    ore[(np.abs(XX - x + 1) < 1) & (np.abs(YY - y + 1) < 1)] = hexes('6f86a8')[0]
save('black_steel_ore', ore)
facet = spread(noise(191, 3) + 0.5 * np.abs((XX - YY) % 7 / 7 - 0.5))
save('impact_glass', panel(tones(hexes('0b1a16 12302a 1b4a40 2f7562 6fc0a4'), facet ** 1.4), hexes('5fae94')[0], hexes('081310')[0]))

# ------------------------------------------------------------------ Ashen Realm: arena blanca, sol y cristales
SAND = hexes('d6c4a0 e1d2b2 eaddc4 f1e8d5 f9f3e6')
save('ashen_sand', rock(SAND, 201, 2, 8, 0.9, 1))
STONE = hexes('bfa980 cdb994 d9c8a7 e4d6ba ede3cd')
layers = rock(STONE, 211, 8, 8, 0.3, 4)
for y in (0, 5, 11):
    layers[y] = STONE[0] * 0.92
    layers[(y + 1) % 16] = layers[(y + 1) % 16] * 0.5 + STONE[4] * 0.5
save('ashen_sandstone', layers)
save('ashen_sandstone_top', rock(STONE, 215, 4, 8, 0.35))
save('ashen_bricks', bricks(rock(STONE, 221, 4, 8, 0.3), STONE[0] * 0.78, hexes('f3ede2')[0], STONE[0], [8, 8], [[7], [15]]))
sign = np.zeros((16, 16), bool)
d = np.hypot(XX - 7.5, YY - 7.5)
sign |= np.abs(d - 3.1) < 0.6
sign |= (d > 4.4) & (d < 6.9) & (np.abs(np.sin(np.arctan2(YY - 7.5, XX - 7.5) * 4)) < 0.22)
sign |= d < 1.2
carved = panel(rock(STONE, 225, 4, 8, 0.25), hexes('f3ede2')[0], STONE[0] * 0.8)
glow('ashen_sun_carving', carved, tones(hexes('e08a1e ffb63a ffe08a'), 1 - d / 8), sign)
salt = rock(hexes('d8dcde e4e7e8 eef0f0 f8f9f8'), 231, 3, 8, 0.5)
near = np.full((16, 16, 2), 99.0)
for px, py in ((3, 3), (11, 2), (7, 8), (14, 10), (2, 12), (9, 14)):
    q = np.hypot((XX - px + 8) % 16 - 8, (YY - py + 8) % 16 - 8)
    near = np.sort(np.dstack([near, q]), -1)[..., :2]
save('cracked_salt', np.where((near[..., 1] - near[..., 0] < 0.9)[..., None], hexes('b9b3a6')[0], salt))
for name, seed, colors, edge in (('sun_crystal', 241, 'c25a12 e8861e ffb03c ffd878 fff6d0', 'fff2b8'), ('sky_crystal', 251, '2f86a8 4fb3cc 7fd8e2 b8f2f2 f4ffff', 'f0ffff')):
    facet = spread(np.abs((XX * 0.8 + YY * 1.3 + 5 * noise(seed, 3)) % 9 / 9 - 0.5) + 0.25 * noise(seed + 1, 4))
    save(name, panel(tones(hexes(colors), facet), hexes(edge)[0], hexes(colors)[0] * 0.8))
CRYSTAL = '''
................
.......a........
......abc.......
......abc...a...
......abc..abc..
.a....abc..abc..
abc..aabc..abc..
abc..abbcc.abc..
abc..abbcc.abc..
abcc.abbccabbc..
abbc.abbccabbc..
.abbcabbccabc...
.abbcabbcabbc...
..abbabbcabc....
..aabbbbcbbc....
...abbbccbc.....'''
art('sun_crystal_cluster', CRYSTAL, {'a': 'fff3c0', 'b': 'ffb640', 'c': 'cc6414'})
art('sky_crystal_cluster', CRYSTAL, {'a': 'f6ffff', 'b': '8fe3ea', 'c': '3a93b2'})
CACT = hexes('2c4a58 356070 3f7786 4d8f9b')
ribs = tones(CACT, np.clip(np.abs(((XX % 4) - 1.5) / 2) + 0.25 * noise(261, 8), 0, 0.99)[..., ::-1])
spines = ((YY + (XX // 4) * 3) % 6 == 0) & (XX % 4 == 1)
glow('ashen_cactus', ribs, np.broadcast_to(hexes('ffd27a')[0], (16, 16, 3)), spines)
star = tones(CACT, np.clip(0.9 - np.hypot(XX - 7.5, YY - 7.5) / 11 + 0.18 * np.cos(np.arctan2(YY - 7.5, XX - 7.5) * 8), 0, 0.99))
star[7:9, 7:9] = hexes('ffd27a')[0]
save('ashen_cactus_top', star)
art('cactus_bloom', '''
................
................
................
................
................
.....a...a......
....aba.aba.....
..a.abbabba.a...
.aba.bbbbb.aba..
.abbabcccbabba..
..abbccdccbba...
...abcdddcba....
..aabbcdcbbaa...
.....bcccb......
......bbb.......
.......g........''', {'a': 'ffd9ec', 'b': 'ff6fb0', 'c': 'c2307a', 'd': 'ffe27a', 'g': '3f7786'})
art('glass_reed', '''
....a......a....
....b.a....b....
.a..b.b..a.b.a..
.b..b.b..b.b.b..
.b.cb.b..b.b.b..
.b..b.bc.b.bcb..
.bc.b.b..bcb.b..
.b..bcb..b.b.b..
.b..b.b.cb.b.b..
.cb.b.b..b.bb...
..b.bb...bbb....
..bb.b..bb.b....
...b.bb.b.bb....
...bb.bbb.b.....
....bbbbbb......
.....bbbb.......''', {'a': 'ffffff', 'b': '9fd8d2', 'c': '5fa8a6'})
art('eye_bulb', '''
................
.....pppp.......
....pwwwwp......
...pwwiiwwp.....
...pwikkiwp.....
...pwikkiwp.....
...pwwiiwwp.....
....pwwwwp......
.....pppp.......
......ss........
.s....ss...s....
.ss...s...ss....
..ss..ss.ss.....
...sssssss......
.....sss........
....sssss.......''', {'p': 'b05a8c', 'w': 'f6e6d8', 'i': 'ffa326', 'k': '2a1020', 's': '6a5a86'})
art('ember_brush', '''
................
.......e........
..e....t..e.....
..t.e..t..t..e..
..t.t..tt.t..t..
..tt.t..t.tt.t..
...t.tt.t..tt...
.e..t.t.tt.t..e.
.tt.tt.tt.tt.tt.
..tt.tt.t.t.tt..
...tt.tttttt....
....ttttttt.....
.....ttttt......
......ttt.......
......ttt.......
.....ttttt......''', {'e': 'ff8a2a', 't': '8a7458'})

# el oasis: verde agua, palmeras rosadas de tronco marfil
turf = smooth('2f8f86', 401, 8, 5)
turf[grain(403) > 0.965] = hexes('f7c873')[0]
turf[grain(404) > 0.975] = hexes('e88ab8')[0]
save('oasis_turf', turf)
bark = smooth('d9cbb4', 411, 6, 5)
for y in range(0, 16, 4):  # los anillos que dejan las hojas viejas
    bark[y] = hexes('a8937c')[0] + 5 * (grain(412)[y] - 0.5)[:, None]
    bark[y + 1] = hexes('ece2d0')[0]
save('oasis_palm_log', bark)
ring = np.hypot(XX - 7.5, YY - 7.5)
save('oasis_palm_log_top', np.where((ring > 6.6)[..., None], hexes('a8937c')[0], tones(hexes('e8dcc6 d6c5a9 c6b295'), 0.5 + 0.49 * np.sin(ring * 1.9))))
leaf = tones(hexes('8f2f63 b8447a d8608f f084a0 ffb0a8'), spread(noise(421, 4) + 0.5 * np.abs(np.sin((XX + YY) * 0.785)) + 0.3 * grain(422)))
save('oasis_palm_fronds', leaf, np.where((grain(423) < 0.20) & (np.abs(np.sin((XX + YY) * 0.785)) < 0.8), 0, 255))
art('oasis_lily', '''
................
.....a...a......
....aba.aba.....
..a.abbabba.a...
.aba.abgba.aba..
.abbaggyggabba..
..abbgyyygbba...
...aaggyggaa....
.....abgba......
......asa.......
.......s........
..t....s....t...
..tt...s...tt...
...tt..s..tt....
....tttstttt....
......tst.......''', {'a': 'b79bff', 'b': 'e6dcff', 'g': 'ffc85a', 'y': 'fff3b8', 's': '2f8f86', 't': '46b09c'})

# ------------------------------------------------------------------ fichas: como se arma cada bloque, con que se saca y como se llama
CUBE, GLOWING, PILLAR, PLANT, TALL = range(5)
BLOCKS = {
    'abyssal_stone': (CUBE, 'Piedra abisal', 'Abyssal Stone'), 'abyssal_silt': (CUBE, 'Limo abisal', 'Abyssal Silt'),
    'cyclopean_bricks': (CUBE, 'Ladrillos ciclópeos', 'Cyclopean Bricks'), 'cyclopean_glyph': (GLOWING, 'Glifo ciclópeo', 'Cyclopean Glyph'),
    'abyssal_flesh': (CUBE, 'Carne abisal', 'Abyssal Flesh'), 'leviathan_bone': (PILLAR, 'Hueso de leviatán', 'Leviathan Bone'), 'lumen_coral': (GLOWING, 'Coral lumínico', 'Lumen Coral'), 'gloom_coral': (GLOWING, 'Coral sombrío', 'Gloom Coral'),
    'lumen_fan': (PLANT, 'Abanico lumínico', 'Lumen Fan'), 'abyss_kelp': (TALL, 'Alga abisal', 'Abyss Kelp'), 'lure_stalk': (PLANT, 'Tallo señuelo', 'Lure Stalk'),
    'tube_worms': (PLANT, 'Gusanos de tubo', 'Tube Worms'), 'salt_thorn': (PLANT, 'Espino de sal', 'Salt Thorn'),
    'scrap_ground': (CUBE, 'Suelo de chatarra', 'Scrap Ground'), 'rusted_plating': (CUBE, 'Chapa oxidada', 'Rusted Plating'), 'alloy_plating': (CUBE, 'Chapa de aleación', 'Alloy Plating'),
    'hazard_plating': (CUBE, 'Chapa de peligro', 'Hazard Plating'), 'vent_grate': (CUBE, 'Rejilla de ventilación', 'Vent Grate'), 'circuit_board': (CUBE, 'Placa de circuitos', 'Circuit Board'),
    'neon_cyan': (GLOWING, 'Neón cian', 'Cyan Neon'), 'neon_magenta': (GLOWING, 'Neón magenta', 'Magenta Neon'), 'neon_amber': (GLOWING, 'Neón ámbar', 'Amber Neon'),
    'server_rack': (GLOWING, 'Armario de servidores', 'Server Rack'), 'tesla_coil': (PILLAR, 'Bobina de Tesla', 'Tesla Coil'), 'tesla_core': (CUBE, 'Núcleo de Tesla', 'Tesla Core'),
    'wire_sprout': (PLANT, 'Brote de cables', 'Wire Sprout'), 'rebar': (PLANT, 'Hierros retorcidos', 'Twisted Rebar'),
    'moon_dust': (CUBE, 'Polvo lunar', 'Moon Dust'), 'bright_moon_dust': (CUBE, 'Polvo lunar claro', 'Bright Moon Dust'), 'moon_rock': (CUBE, 'Roca lunar', 'Moon Rock'), 'moon_basalt': (CUBE, 'Basalto lunar', 'Moon Basalt'),
    'black_steel_ore': (CUBE, 'Mineral de acero negro', 'Black Steel Ore'), 'impact_glass': (CUBE, 'Vidrio de impacto', 'Impact Glass'),
    'ashen_sand': (CUBE, 'Arena cenicienta', 'Ashen Sand'), 'ashen_sandstone': (PILLAR, 'Arenisca cenicienta', 'Ashen Sandstone'), 'ashen_bricks': (CUBE, 'Ladrillos cenicientos', 'Ashen Bricks'),
    'ashen_sun_carving': (GLOWING, 'Sol tallado', 'Ashen Sun Carving'), 'cracked_salt': (CUBE, 'Sal agrietada', 'Cracked Salt'),
    'sun_crystal': (CUBE, 'Cristal solar', 'Sun Crystal'), 'sky_crystal': (CUBE, 'Cristal celeste', 'Sky Crystal'),
    'sun_crystal_cluster': (PLANT, 'Racimo de cristal solar', 'Sun Crystal Cluster'), 'sky_crystal_cluster': (PLANT, 'Racimo de cristal celeste', 'Sky Crystal Cluster'),
    'ashen_cactus': (GLOWING, 'Cactus ceniciento', 'Ashen Cactus'), 'cactus_bloom': (PLANT, 'Flor de cactus ceniciento', 'Ashen Cactus Bloom'),
    'glass_reed': (PLANT, 'Junco de vidrio', 'Glass Reed'), 'eye_bulb': (PLANT, 'Bulbo ojo', 'Eye Bulb'), 'ember_brush': (PLANT, 'Zarza de brasa', 'Ember Brush'),
    'oasis_turf': (CUBE, 'Césped del oasis', 'Oasis Turf'), 'oasis_palm_log': (PILLAR, 'Tronco de palmera marfil', 'Ivory Palm Log'), 'oasis_palm_fronds': (CUBE, 'Hojas de palmera marfil', 'Ivory Palm Fronds'),
    'oasis_lily': (PLANT, 'Lirio del oasis', 'Oasis Lily'),
}
TURNED = {'oasis_turf', 'moon_dust', 'bright_moon_dust', 'moon_rock', 'moon_basalt'}  # cada bloque sale girado al azar, para que no se note que el dibujo se repite
SHOVEL = {'oasis_turf', 'abyssal_silt', 'scrap_ground', 'moon_dust', 'bright_moon_dust', 'ashen_sand'}


def write(path, data):
    path = os.path.join(RES, path)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf8', newline='\n') as out:
        json.dump(data, out, indent=2, ensure_ascii=False)
        out.write('\n')


def tag(path, *values):
    full = os.path.join(RES, path)
    data = json.load(open(full, encoding='utf8')) if os.path.exists(full) else {'replace': False, 'values': []}
    data['values'] += [v for v in values if v not in data['values']]
    write(path, data)


def cube(low, high, end, side, **more):
    # shade va aca y no en la capa que brilla: esa no se oscurece de ningun lado
    return {'from': low, 'to': high, 'faces': {f: {'texture': end if f in ('up', 'down') else side, 'cullface': f, 'uv': [0, 0, 16, 16], **more} for f in ('down', 'up', 'north', 'south', 'west', 'east')}}


LIT = {'forge_data': {'block_light': 15, 'sky_light': 15}}
write('assets/tcorigenes/models/block/realm/glow_cube.json', {'parent': 'minecraft:block/block', 'render_type': 'minecraft:cutout', 'textures': {'particle': '#side'}, 'elements': [
    cube([0, 0, 0], [16, 16, 16], '#end', '#side'), {**cube([0, 0, 0], [16, 16, 16], '#glow_end', '#glow', **LIT), 'shade': False}]})
for name, (kind, es, en) in BLOCKS.items():
    own, picture, model = 'tcorigenes:' + name, 'tcorigenes:block/realm/' + name, 'tcorigenes:block/' + name
    states, item = {'': {'model': model}}, {'parent': model}
    if kind == CUBE:
        write(f'assets/tcorigenes/models/block/{name}.json', {'parent': 'minecraft:block/cube_all', **({'render_type': 'minecraft:cutout_mipped'} if name == 'oasis_palm_fronds' else {}), 'textures': {'all': picture}})
        if name in TURNED:
            states = {'': [{'model': model, 'x': x, 'y': y} for x in (0, 90) for y in (0, 90, 180, 270)]}
    elif kind == GLOWING:
        end = picture + '_top' if name + '_top' in done else picture
        write(f'assets/tcorigenes/models/block/{name}.json', {'parent': 'tcorigenes:block/realm/glow_cube', 'textures': {
            'side': picture, 'end': end, 'glow': picture + '_glow', 'glow_end': picture + '_glow' if end == picture else 'tcorigenes:block/realm/nothing'}})
    elif kind == PILLAR:
        write(f'assets/tcorigenes/models/block/{name}.json', {'parent': 'minecraft:block/cube_column', 'textures': {'side': picture, 'end': picture + '_top'}})
        states = {'axis=y': {'model': model}, 'axis=x': {'model': model, 'x': 90, 'y': 90}, 'axis=z': {'model': model, 'x': 90}}
    else:
        write(f'assets/tcorigenes/models/block/{name}.json', {'parent': 'minecraft:block/cross', 'render_type': 'minecraft:cutout', 'textures': {'cross': picture}})
        item = {'parent': 'minecraft:item/generated', 'textures': {'layer0': picture}}
        if kind == TALL:
            write(f'assets/tcorigenes/models/block/{name}_top.json', {'parent': 'minecraft:block/cross', 'render_type': 'minecraft:cutout', 'textures': {'cross': picture + '_top'}})
            states = {'tip=false': {'model': model}, 'tip=true': {'model': model + '_top'}}
    write(f'assets/tcorigenes/blockstates/{name}.json', {'variants': states})
    write(f'assets/tcorigenes/models/item/{name}.json', item)
    drop = {'type': 'minecraft:item', 'name': own}
    if name == 'black_steel_ore':
        drop = {'type': 'minecraft:alternatives', 'children': [
            {**drop, 'conditions': [{'condition': 'minecraft:match_tool', 'predicate': {'enchantments': [{'enchantment': 'minecraft:silk_touch', 'levels': {'min': 1}}]}}]},
            {'type': 'minecraft:item', 'name': 'tcorigenes:raw_black_steel', 'functions': [{'function': 'minecraft:apply_bonus', 'enchantment': 'minecraft:fortune', 'formula': 'minecraft:ore_drops'},
                                                                                           {'function': 'minecraft:explosion_decay'}]}]}
    write(f'data/tcorigenes/loot_tables/blocks/{name}.json', {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'entries': [drop]}]})
    if kind not in (PLANT, TALL):
        tag(f"data/minecraft/tags/blocks/mineable/{'shovel' if name in SHOVEL else 'axe' if name in ('ashen_cactus', 'oasis_palm_log') else 'hoe' if name == 'oasis_palm_fronds' else 'pickaxe'}.json", own)
save('nothing', np.zeros((16, 16, 3)), np.zeros((16, 16)))
with open(os.path.join(TEX, 'server_rack.png.mcmeta'), 'w', newline='\n') as out:
    out.write('{"animation": {"frametime": 9}}\n')
with open(os.path.join(TEX, 'server_rack_glow.png.mcmeta'), 'w', newline='\n') as out:
    out.write('{"animation": {"frametime": 9}}\n')
tag('data/minecraft/tags/blocks/needs_diamond_tool.json', 'tcorigenes:black_steel_ore')
tag('data/minecraft/tags/blocks/sand.json', 'tcorigenes:ashen_sand')
tag('data/minecraft/tags/blocks/leaves.json', 'tcorigenes:oasis_palm_fronds')
for kind in ('blocks', 'items'):
    tag(f'data/forge/tags/{kind}/ores.json', 'tcorigenes:black_steel_ore')
lump = np.clip(1.25 - np.hypot(XX - 7.5, (YY - 8) * 1.1) / 7 + 0.5 * noise(301, 5) - 0.25 * noise(302, 8), 0, 1.6)
raw = tones(hexes('0e1015 171a21 242833 363d4d 5d6d88'), np.clip(lump * 0.75 - (XX + YY) / 60, 0, 0.99))
raw[(grain(303) > 0.9) & (lump > 0.9)] = hexes('8fa6c8')[0]
Image.fromarray(np.dstack([raw, np.where(lump > 0.5, 255, 0)]).astype(np.uint8), 'RGBA').save(os.path.join(RES, 'assets/tcorigenes/textures/item/raw_black_steel.png'))
write('assets/tcorigenes/models/item/raw_black_steel.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': 'tcorigenes:item/raw_black_steel'}})
for kind, ticks in (('smelting', 200), ('blasting', 100)):
    write(f'data/tcorigenes/recipes/black_steel_ingot_from_raw_{kind}.json', {'type': 'minecraft:' + kind, 'category': 'misc', 'experience': 2.0, 'cookingtime': ticks,
          'ingredient': [{'item': 'tcorigenes:raw_black_steel'}, {'item': 'tcorigenes:black_steel_ore'}], 'result': 'cataclysm:black_steel_ingot'})
for language in ('en_us', 'es_ar', 'es_cl', 'es_ec', 'es_es', 'es_mx', 'es_uy', 'es_ve'):
    path = f'assets/tcorigenes/lang/{language}.json'
    words = json.load(open(os.path.join(RES, path), encoding='utf8'))
    words.update({f'block.tcorigenes.{n}': (en if language == 'en_us' else es) for n, (_, es, en) in BLOCKS.items()})
    words['item.tcorigenes.raw_black_steel'] = 'Raw Black Steel' if language == 'en_us' else 'Acero negro en bruto'
    write(path, words)

if len(sys.argv) > 1:
    names = sorted(n for n in done if not n.endswith('_glow'))
    sheet = Image.new('RGB', (10 * 104, (len(names) + 9) // 10 * 104), (58, 58, 62))
    for i, n in enumerate(names):
        tile = done[n].crop((0, 0, 16, 16))
        if tile.getextrema()[3][0] == 255:
            two = Image.new('RGBA', (32, 32))
            for q in range(4):
                two.paste(tile, (q % 2 * 16, q // 2 * 16))
            tile = two
        tile = tile.resize((96, 96), 0)
        sheet.paste(tile, (i % 10 * 104 + 4, i // 10 * 104 + 4), tile)
    sheet.save(sys.argv[1])
    print('\n'.join(' '.join(names[i:i + 10]) for i in range(0, len(names), 10)))
