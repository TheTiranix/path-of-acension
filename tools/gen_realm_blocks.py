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


def pitted(picture, seed, pits, stones, deep):
    """Hoyitos con el borde iluminado y piedritas con su sombra, repartidos sin amontonarse: textura de cerca, sin manchas que se repitan de lejos."""
    rng, taken = np.random.default_rng(seed), []
    while len(taken) < pits + stones:
        x, y = rng.integers(0, 16, 2)
        if all(min(abs(x - i), 16 - abs(x - i)) + min(abs(y - j), 16 - abs(y - j)) > 3 for i, j in taken):
            taken.append((x, y))
    for n, (x, y) in enumerate(taken):
        sign = -1 if n < pits else 1
        wide = 1 + (n % 3 == 0)
        for k in range(wide):
            picture[y, (x + k) % 16] += sign * deep
            picture[(y + 1) % 16, (x + k + (sign > 0)) % 16] -= sign * deep * 0.6
    return picture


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
SKIN = hexes('7f8a9c 8f9bac 9fabba aeb9c6 bcc6d1')
skin = rock(SKIN, 71, 3, 6, 0.2)
skin[np.abs(noise(73, 4) - 0.5) < 0.035] = hexes('6d7ea6')[0]
save('pale_skin', skin)
barnacle = stone.copy()
for bx, by, br in ((3, 3, 2.6), (10, 2, 1.8), (13, 8, 2.7), (6, 9, 2.0), (2, 13, 1.7), (9, 13, 2.6)):
    away = np.hypot((XX - bx + 8) % 16 - 8, (YY - by + 8) % 16 - 8)
    barnacle[away < br] = hexes('6f8296')[0]
    barnacle[(away < br) & ((XX + YY) % 3 == 0)] = hexes('8fa2b4')[0]
    barnacle[away < br - 1.5] = hexes('10182a')[0]
save('barnacle_stone', barnacle)
veined = flesh.copy()
vein = np.abs(noise(75, 4) - 0.5)
veined[vein < 0.10] = hexes('4a1734')[0]
veined[vein < 0.045] = hexes('8a2a4c')[0]
save('veined_flesh', veined)
eye = np.array([list(row) for row in (
    '................', '................', '.....llllll.....', '...lldwwwwdll...', '..ldwwwiiwwwdl..', '.ldwwwiippiwwdl.', '.lwwwiipppiiwwl.', 'ldwwwiipppiiwwdl',
    'ldwwwiipppiiwwdl', '.lwwwiipppiiwwl.', '.ldwwwiippiwwdl.', '..ldwwwiiwwwdl..', '...lldwwwwdll...', '.....llllll.....', '................', '................')])
ball = flesh.copy()
for sign, colour in (('l', '5b2440'), ('d', '7d8798'), ('w', 'c3ccd6'), ('i', '2fb4c0'), ('p', '05060a')):
    ball[eye == sign] = hexes(colour)[0]
glow('abyssal_eye', ball, tones(hexes('2aa0b0 49e0dc a8fff0'), noise(77, 5)), eye == 'i')
drowned = skin.copy()
mask = np.array([list(row) for row in (
    '................', '.....ssssss.....', '....s......s....', '...s........s...', '...s.ss..ss.s...', '..s.sxxssxxs.s..', '..s.sxxssxxs.s..', '..s..ss..ss..s..',
    '..s....ss....s..', '...s...ss...s...', '...s..ssss..s...', '...s.sxxxxs.s...', '....ssxxxxss....', '....s.sxxs.s....', '.....s.ss.s.....', '......ssss......')])
drowned[mask == 's'] *= 0.72
drowned[mask == 'x'] = hexes('0b0f18')[0]
save('drowned_face', drowned)
for name, seed, dark, light in (('lumen_coral', 51, '08222f 0b3444 0f4b5c', '1fa6b8 49e0dc a8fff0'), ('gloom_coral', 61, '150d2c 21123f 2f1a57', '6a3fd0 9a6bff d8b8ff')):
    pores = noise(seed, 8) * 0.6 + 0.4 * noise(seed + 1, 4)
    glow(name, tones(hexes(dark), spread(noise(seed + 2, 6) + 0.4 * grain(seed))), tones(hexes(light), spread(pores)), spread(pores) > 0.62)
EARTH = hexes('5a4632 6b543c 7a6147 8a7053 9a8062')
save('dry_earth', cracks(rock(EARTH, 81, 3, 7, 0.35), 82, hexes('33271b')[0], hexes('a88f6e')[0]))
save('dust_soil', rock(EARTH[:4], 84, 4, 8, 0.7))
art('dry_stalk', '''
................
..........a.....
....a.....b..a..
....b....ab..b..
..a.b.a...b.ab..
..b.bab...bab...
..ab.b..a.bb....
...bbb..b.b..a..
.....bb.bbb.ab..
..a...b..bb.b...
..bb..bb.bbb....
...bb..bbb......
.....b..bc......
......bbcc......
.......bc.......
.......cc.......''', {'a': 'b79a6c', 'b': '8a6d48', 'c': '5d472f'})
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

# ------------------------------------------------------------------ Synthetic Wasteland: una fabrica muerta, de hierro remachado, bronce, oxido y hollin
def rivets(picture, light, dark, at=((2, 2), (13, 2), (2, 13), (13, 13))):
    for x, y in at:
        picture[y, x] = light
        picture[y + 1 if y < 15 else 0, x] = dark
    return picture


def cog(cx, cy, r, teeth, hub, turn=0.0):
    """Donde hay engranaje: el aro con dientes, cuatro rayos y el eje."""
    d, a = np.hypot(XX - cx, YY - cy), np.arctan2(YY - cy, XX - cx) + turn
    rim = r + np.where(np.sin(a * teeth) > 0, 1.3, 0)
    return ((d <= rim) & (d > r * 0.62)) | (d <= hub) | ((d <= r) & (np.minimum(np.abs(np.sin(a)), np.abs(np.cos(a))) * d < 0.75))


SCRAP = hexes('2c2622 3b332c 4b4138 5b4f43 6c5e4f')
scrap = rock(SCRAP, 71, 6, 8, 0.9)
scrap[grain(73) > 0.93] = hexes('a4592c')[0]
scrap[grain(74) > 0.965] = hexes('8d8b86')[0]
save('scrap_ground', scrap)
RUST = hexes('4f2614 6b3419 87451f a25a29 bb7136')
rust = rock(RUST, 81, 8, 8, 0.75, 1)  # sin marco ni manchas grandes: tapiza paredes enteras y no se tiene que notar que se repite
rust[grain(85) > 0.96] = hexes('d08a4c')[0]
rust[grain(86) > 0.97] = hexes('77716a')[0]
save('rusted_plating', rust)
IRON = hexes('4d4c4a 595856 656461 71706c')
alloy = panel(rock(IRON, 91, 4, 8, 0.25), hexes('8b8a85')[0], hexes('302f2e')[0], hexes('a5a39c')[0])
alloy[7], alloy[8] = hexes('3a3938')[0], hexes('85837d')[0]
alloy[(grain(92) > 0.95) & (YY > 8)] = hexes('8a5430')[0]
save('alloy_plating', rivets(alloy, hexes('b4b1a8')[0], hexes('343332')[0], ((2, 2), (13, 2), (2, 11), (13, 11))))
stripes = ((XX + YY) // 4) % 2 == 0
worn = np.where(stripes[..., None], tones(hexes('9c7426 b58a30 c79c3f'), spread(noise(95, 5) + 0.6 * grain(96))), tones(hexes('262320 302c28 3a3530'), noise(97, 5)))
save('hazard_plating', np.where((spread(noise(98, 6) + 0.5 * grain(99)) > 0.84)[..., None], tones(RUST, noise(100, 8)), worn))
grate = np.where((YY % 4 < 2)[..., None], hexes('15120f')[0], hexes('66615a')[0])
grate[YY % 4 == 2] = hexes('8b857b')[0]
save('vent_grate', panel(grate, hexes('7b756b')[0], hexes('28241f')[0]))
# chapa estriada: rombos chicos en relieve, para un lado y para el otro
tread = rock(hexes('3f3a35 49443e 534d46'), 101, 4, 8, 0.3)
for k in range(16):
    x, y, side = (k % 4) * 4 + (k // 4 % 2) * 2, (k // 4) * 4, 1 if (k + k // 4) % 2 else -1
    for t in range(3):
        tread[(y + t) % 16, (x + side * t) % 16] = hexes('7d756a')[0]
        tread[(y + t + 1) % 16, (x + side * t) % 16] = hexes('2b2723')[0]
save('circuit_board', tread)
BRASS = hexes('7a5522 936a2b ab8036 c49745')
save('brass_plating', rivets(panel(rock(BRASS, 104, 3, 8, 0.2), hexes('e0b765')[0], hexes('4c3314')[0], hexes('f3d68c')[0]), hexes('f6dd9a')[0], hexes('5c3f18')[0]))
wood = tones(hexes('4a3320 583d26 66482d'), spread(noise(106, 8, 4) + 0.3 * grain(107)))
wood[YY % 5 == 4] = hexes('33220f')[0]
wheel = cog(7.5, 7.5, 5.0, 8, 1.6)
gear = np.where(np.roll(wheel, 1, 0)[..., None], hexes('2a1c0e')[0], wood)
gear = np.where(wheel[..., None], tones(hexes('8a8072 a79c8a c2b7a2'), np.clip(1.05 - (XX + YY) / 30, 0, 0.99)), gear)
gear[7:9, 7:9] = hexes('5b3a18')[0]
save('gear_casing', panel(gear, hexes('9a7a44')[0], hexes('38270f')[0], hexes('c9a35e')[0]))
rows = YY // 4
seam = (YY % 4 == 3) | ((XX + 4 * (rows % 2)) % 8 == 7)
one = np.random.default_rng(108).uniform(0, 1, (4, 3))[rows, ((XX + 4 * (rows % 2)) // 8) % 2]
sooty = tones(hexes('4a2d22 5b382a 6d4432 7f513b'), np.clip(0.75 * one + 0.25 * noise(109, 8), 0, 0.99)) * (0.72 + 0.4 * noise(110, 3)[..., None])
save('sooty_bricks', np.where(seam[..., None], hexes('2c2420')[0], sooty))
# los tubos de luz: un marco de hierro con el vidrio en el medio
for name, seed, dark, mid, light in (('neon_cyan', 111, '2a2c2c', '3f9fae', 'a8dfe4'), ('neon_magenta', 113, '2c292b', 'a8457f', 'e6a9cc'), ('neon_amber', 115, '2e2a25', 'd8812a', 'ffd68a')):
    base = panel(np.broadcast_to(hexes(dark)[0], (16, 16, 3)) * (0.85 + 0.4 * noise(seed, 5)[..., None]), hexes('77716a')[0], hexes('1d1a17')[0], hexes('9a938a')[0])
    tube, core = (XX > 3) & (XX < 12) & (YY % 5 != 0) & (YY > 1) & (YY < 15), (XX > 5) & (XX < 10) & (YY % 5 > 1) & (YY % 5 < 4)
    glow(name, base, np.where(core[..., None], hexes(light)[0], hexes(mid)[0]), tube)
coil = np.where((YY % 3 == 0)[..., None], hexes('3a1c10')[0], tones(hexes('8a4a22 b8662e e08c46'), np.clip(1 - np.abs(XX - 6.5) / 8, 0, 0.99)))
coil[:, :2] = coil[:, 14:] = hexes('2b2724')[0]
save('tesla_coil', coil)
save('tesla_coil_top', panel(np.where((np.abs(np.hypot(XX - 7.5, YY - 7.5) - 4.5) < 1.2)[..., None], hexes('c8763a')[0], tones(IRON, noise(141, 4))), hexes('8b8a85')[0], hexes('28241f')[0]))
core = np.clip(1.15 - np.hypot(XX - 7.5, YY - 7.5) / 9 + 0.35 * noise(143, 5), 0, 0.99)
save('tesla_core', tones(hexes('8a3a10 cc641a f59a35 ffd384 fff6dc'), core))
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
.....rkkkr......''', {'a': 'd98a45', 'b': 'c9a35e', 'k': '3a332d', 'r': '6a3a24'})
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
save('moon_dust', pitted(smooth('939398', 151, 5.5, 4), 152, 5, 4, 19))
save('bright_moon_dust', pitted(smooth('b1b1b5', 157, 5.5, 4), 158, 4, 5, 19))
rocky = pitted(smooth('6d6d73', 161, 8, 5), 163, 6, 5, 17)
save('moon_rock', rocky)
save('moon_basalt', pitted(smooth('37373e', 171, 5, 5), 172, 7, 3, 14))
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
# los templos: violeta agrisado, gris y negro
OCCULT = hexes('2f2542 40325a 534172 67528a 7d67a4')
save('occult_bricks', bricks(rock(OCCULT, 461, 4, 8, 0.35), OCCULT[0] * 0.55, hexes('9a86c0')[0], OCCULT[0], [7, 7], [[3, 11], [7, 15]]))
rune = np.array([[c == 'X' for c in row] for row in ('................', '.......XX.......', '......X..X......', '...X.X....X.X...', '....X......X....', '...X...XX...X...', '..X...X..X...X..', '.X...X.XX.X...X.',
                                                     '.X...X.XX.X...X.', '..X...X..X...X..', '...X...XX...X...', '....X......X....', '...X.X....X.X...', '......X..X......', '.......XX.......', '................')])
glow('occult_glyph', panel(rock(hexes('0d0b12 14101c 1b1626 241d33'), 463, 4, 8, 0.3), OCCULT[4], hexes('07060a')[0]), tones(hexes('7a35c8 a45cf0 d9b0ff'), noise(464, 4)), rune)
tile = rock(hexes('0f0e13 15141b 1c1b23 24232d'), 465, 3, 8, 0.25)
tile[(XX % 8 == 0) | (YY % 8 == 0)] = hexes('08070b')[0]
tile[((XX % 8 == 1) | (YY % 8 == 1)) & (XX % 8 > 0) & (YY % 8 > 0)] += 9
tile[(np.abs(XX % 8 - 4.5) + np.abs(YY % 8 - 4.5)) == 2] = hexes('57407a')[0]
save('occult_tiles', tile)
flute = np.array([-16, 2, 12, 20, 10, -4, -22, -30, -16, 2, 12, 20, 10, -4, -22, -30])
column = np.clip(rock(hexes('46464f 52525c 5f5f6a 6d6d79'), 467, 4, 8, 0.4, 1) + flute[None, :, None], 0, 255)
column[:, [7, 15]] = tones(hexes('45296e 6b3fa8 8a5ad0'), noise(468, 5))[:, [7, 15]]
save('occult_pillar', column)
rings = np.maximum(np.abs(XX - 7.5), np.abs(YY - 7.5))
top = rock(hexes('42424b 4d4d57 595963'), 469, 4, 8, 0.4)
top[rings == 7.5] = hexes('17171d')[0]
top[rings == 4.5] = hexes('5d3a92')[0]
top[rings == 1.5] = hexes('17171d')[0]
save('occult_pillar_top', top)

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
    'barnacle_stone': (CUBE, 'Piedra con percebes', 'Barnacled Stone'), 'pale_skin': (CUBE, 'Piel pálida', 'Pale Skin'), 'veined_flesh': (CUBE, 'Carne venosa', 'Veined Flesh'),
    'abyssal_eye': (GLOWING, 'Ojo abisal', 'Abyssal Eye'), 'drowned_face': (CUBE, 'Rostro ahogado', 'Drowned Face'),
    'lumen_fan': (PLANT, 'Abanico lumínico', 'Lumen Fan'), 'abyss_kelp': (TALL, 'Alga abisal', 'Abyss Kelp'), 'lure_stalk': (PLANT, 'Tallo señuelo', 'Lure Stalk'),
    'tube_worms': (PLANT, 'Gusanos de tubo', 'Tube Worms'), 'salt_thorn': (PLANT, 'Espino de sal', 'Salt Thorn'),
    'dry_earth': (CUBE, 'Tierra reseca', 'Parched Earth'), 'dust_soil': (CUBE, 'Tierra polvorienta', 'Dusty Soil'), 'dry_stalk': (PLANT, 'Tallo seco', 'Dry Stalk'),
    'scrap_ground': (CUBE, 'Suelo de chatarra', 'Scrap Ground'), 'rusted_plating': (CUBE, 'Chapa oxidada', 'Rusted Plating'), 'alloy_plating': (CUBE, 'Chapa de hierro remachada', 'Riveted Iron Plating'),
    'hazard_plating': (CUBE, 'Chapa de peligro', 'Hazard Plating'), 'vent_grate': (CUBE, 'Rejilla de ventilación', 'Vent Grate'), 'circuit_board': (CUBE, 'Chapa estriada', 'Tread Plating'),
    'brass_plating': (CUBE, 'Chapa de bronce', 'Brass Plating'), 'gear_casing': (CUBE, 'Caja de engranajes', 'Gear Casing'), 'sooty_bricks': (CUBE, 'Ladrillos con hollín', 'Sooty Bricks'),
    'neon_cyan': (GLOWING, 'Tubo de neón cian', 'Cyan Neon Tube'), 'neon_magenta': (GLOWING, 'Tubo de neón magenta', 'Magenta Neon Tube'), 'neon_amber': (GLOWING, 'Tubo de luz ámbar', 'Amber Light Tube'),
    'tesla_coil': (PILLAR, 'Bobina de cobre', 'Copper Coil'), 'tesla_core': (CUBE, 'Núcleo incandescente', 'Glowing Core'),
    'wire_sprout': (PLANT, 'Brote de cables', 'Wire Sprout'), 'rebar': (PLANT, 'Hierros retorcidos', 'Twisted Rebar'),
    'moon_dust': (CUBE, 'Polvo lunar', 'Moon Dust'), 'bright_moon_dust': (CUBE, 'Polvo lunar claro', 'Bright Moon Dust'), 'moon_rock': (CUBE, 'Roca lunar', 'Moon Rock'), 'moon_basalt': (CUBE, 'Basalto lunar', 'Moon Basalt'),
    'black_steel_ore': (CUBE, 'Mineral de acero negro', 'Black Steel Ore'), 'impact_glass': (CUBE, 'Vidrio de impacto', 'Impact Glass'),
    'occult_bricks': (CUBE, 'Ladrillos ocultistas', 'Occult Bricks'), 'occult_glyph': (GLOWING, 'Glifo ocultista', 'Occult Glyph'), 'occult_tiles': (CUBE, 'Baldosas ocultistas', 'Occult Tiles'), 'occult_pillar': (PILLAR, 'Pilar ocultista', 'Occult Pillar'),
    'ashen_sand': (CUBE, 'Arena cenicienta', 'Ashen Sand'), 'ashen_sandstone': (PILLAR, 'Arenisca cenicienta', 'Ashen Sandstone'), 'ashen_bricks': (CUBE, 'Ladrillos cenicientos', 'Ashen Bricks'),
    'ashen_sun_carving': (GLOWING, 'Sol tallado', 'Ashen Sun Carving'), 'cracked_salt': (CUBE, 'Sal agrietada', 'Cracked Salt'),
    'sun_crystal': (CUBE, 'Cristal solar', 'Sun Crystal'), 'sky_crystal': (CUBE, 'Cristal celeste', 'Sky Crystal'),
    'sun_crystal_cluster': (PLANT, 'Racimo de cristal solar', 'Sun Crystal Cluster'), 'sky_crystal_cluster': (PLANT, 'Racimo de cristal celeste', 'Sky Crystal Cluster'),
    'ashen_cactus': (GLOWING, 'Cactus ceniciento', 'Ashen Cactus'), 'cactus_bloom': (PLANT, 'Flor de cactus ceniciento', 'Ashen Cactus Bloom'),
    'glass_reed': (PLANT, 'Junco de vidrio', 'Glass Reed'), 'eye_bulb': (PLANT, 'Bulbo ojo', 'Eye Bulb'), 'ember_brush': (PLANT, 'Zarza de brasa', 'Ember Brush'),
    'oasis_turf': (CUBE, 'Césped del oasis', 'Oasis Turf'), 'oasis_palm_log': (PILLAR, 'Tronco de palmera marfil', 'Ivory Palm Log'), 'oasis_palm_fronds': (CUBE, 'Hojas de palmera marfil', 'Ivory Palm Fronds'),
    'oasis_lily': (PLANT, 'Lirio del oasis', 'Oasis Lily'),
}
TURNED = {'dry_earth', 'dust_soil', 'barnacle_stone', 'pale_skin', 'veined_flesh', 'scrap_ground', 'rusted_plating', 'oasis_turf', 'moon_dust', 'bright_moon_dust', 'moon_rock', 'moon_basalt'}  # cada bloque sale girado al azar, para que no se note que el dibujo se repite
SHOVEL = {'dry_earth', 'dust_soil', 'oasis_turf', 'abyssal_silt', 'scrap_ground', 'moon_dust', 'bright_moon_dust', 'ashen_sand'}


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
