"""Lo que le falta al kimono inquietante de Alex's Mobs: capucha con antifaz, hakama y getas. La paleta es la de la pechera original (rojos y rosas viejos, ruedo violeta, faja negra); el dibujo es propio.

Uso:  python tools/armor_models/kimono.py
Salida: textures/models/armor/unsettling{,_feet}.png, los iconos, los .geo.json para Blockbench y client/KimonoLayers.java.
"""
import json
import random

from PIL import Image

from placas import HERE, ROOT, TEX, box, faces, geo, java

ITEM = ROOT + '/src/main/resources/assets/testamentodelacarne/textures/item'
H = lambda c: tuple(int(c[i:i + 2], 16) for i in (0, 2, 4))
CLOTH = [H(c) for c in ('36181d', '592026', '753535', '804448', '8f4a58', '9c516a', 'b0657c')]
HEM = [H(c) for c in ('2e1626', '47212e', '52263d', '683452')]
SASH = [H(c) for c in ('100709', '1c0d12', '2b151b')]
WOOD = [H(c) for c in ('2a1810', '4a2c1c', '6b4329', '8a5a38', 'a87448')]
CORD = [H(c) for c in ('7a1f2a', 'b0344a', 'd8566a')]


def hood():
    out = [box('head', 'capucha', (-4, -8, -4), (8, 8, 8), (0, 0), 0.75, paint='capucha'),
           box('head', 'visera', (-4.5, -8.7, -5.3), (9, 2, 1), (32, 0), rot=(-0.16, 0, 0), pivot=(0, -8, -5), paint='ruedo'),
           box('head', 'velo', (-4.5, -2.6, 3.7), (9, 6, 1), (32, 4), rot=(0.2, 0, 0), pivot=(0, -2.6, 4), paint='velo'),
           box('head', 'nudo', (-1.5, -4.8, 4.7), (3, 2, 1), (32, 12), 0.1, paint='faja')]
    for s, side in ((-1, 'der'), (1, 'izq')):
        out.append(box('head', 'caida_' + side, (-5.5 if s < 0 else 4.5, -2.4, -2.6), (1, 5, 6), (0, 16), rot=(0, 0, -s * 0.1), pivot=(s * 5, -2.4, 0), paint='velo', mirror=s > 0))
        out.append(box('head', 'cinta_' + side, (-1.6 if s < 0 else 0.6, -3.6, 5.2), (1, 7, 1), (42, 12), rot=(0.22, 0, -s * 0.16), pivot=(s, -3.6, 5.4), paint='cinta', mirror=s > 0))
    return out


def hakama():
    out = [box('body', 'faja', (-4, 8.6, -2), (8, 4, 4), (0, 28), 0.55, paint='faja'), box('body', 'moño', (-1.5, 8.9, -3.6), (3, 3, 1), (24, 28), 0.05, paint='moño')]
    for s, side in ((-1, 'right'), (1, 'left')):
        out.append(box(side + '_leg', 'pierna', (-2, 0, -2), (4, 10, 4), (0, 36), 0.45, paint='pierna', mirror=s > 0))
        out.append(box(side + '_leg', 'vuelo', (-3.05 if s < 0 else -1.95, 3.6, -2.5), (5, 7, 5), (16, 36), 0.3, paint='vuelo', mirror=s > 0))
    return out


def geta():
    out = []
    for s, side in ((-1, 'right'), (1, 'left')):
        out.append(box(side + '_leg', 'tabi', (-2, 6, -2), (4, 6, 4), (0, 50), 0.32, paint='tabi', mirror=s > 0))
        out.append(box(side + '_leg', 'suela', (-2.75 if s < 0 else -2.25, 11, -3.4), (5, 1, 7), (16, 50), paint='suela', mirror=s > 0))
        out.append(box(side + '_leg', 'tira', (-2, 10, -3), (4, 1, 2), (40, 50), 0.12, paint='tira', mirror=s > 0))
    return out


def shade(kind, face, x, y, w, h, rnd, fold):
    mid = abs(x - (w - 1) / 2); pick = lambda t, v: t[max(0, min(len(t) - 1, round(v)))]
    cloth = lambda v=0.0: pick(CLOTH, 3.6 - y * 1.6 / max(1, h) + fold[(x * 3 + (7 if face in ('left', 'back') else 0)) % 16] + rnd.uniform(-0.5, 0.5) + v - (0.8 if face in ('left', 'right') else 0))
    hem = lambda: pick(HEM, 1.5 + rnd.uniform(-1, 1))
    if kind == 'capucha':
        if face == 'down': return None
        if face == 'front':
            if y >= 5: return pick(SASH, 1 + rnd.uniform(-1, 1) + (y == 5)) if mid < 3 else hem() if mid < 4 and y == 5 else cloth(-0.6)   # el antifaz
            if 2 <= y <= 4 and mid < 3: return None                                                                                       # los ojos
            return hem() if y == 1 and mid < 4 or mid == 3.5 and y >= 2 else cloth(0.6)
        return hem() if y == h - 1 and face != 'up' else cloth(0.8 if face == 'up' else 0)
    if kind == 'ruedo': return hem() if y == h - 1 and face != 'up' else cloth(1.2)
    if kind == 'velo': return hem() if y >= h - 1 and face not in ('up', 'down') else cloth(-0.2)
    if kind == 'faja': return CORD[1 if x % 3 else 2] if h >= 4 and y == 2 and face not in ('up', 'down') else None if h >= 4 and face in ('up', 'down') else pick(SASH, 1 + rnd.uniform(-1, 1))
    if kind == 'moño': return CORD[2 if x == y else 1] if face == 'front' and (x == y or x + y == 2) else pick(SASH, 1.5 + rnd.uniform(-1, 1))
    if kind == 'cinta': return CORD[(x + y) % 2] if y >= h - 2 else pick(SASH, 1 + rnd.uniform(-1, 1))
    if kind == 'pierna': return None if face in ('down', 'up') or y >= 6 else cloth(-0.4)
    if kind == 'vuelo':                                                                  # los pliegues de la hakama
        if face == 'up': return cloth(-0.8)
        if face == 'down': return pick(HEM, 0)
        return hem() if y == h - 1 else pick(CLOTH, 0.8 + rnd.uniform(-0.4, 0.4)) if x % 2 == 1 and y >= 1 else cloth(0.7)
    if kind == 'tabi':
        if face == 'up' or y < 2 and face != 'down': return None
        if y == 2: return hem()
        return pick(SASH, 0) if face == 'front' and x == 1 and y >= 4 else pick(HEM, 0.4 + rnd.uniform(-0.6, 0.8))
    if kind == 'suela': return pick(WOOD, (3 if face == 'up' else 1.4) + (x % 3 == 0) * 0.6 + rnd.uniform(-0.6, 0.6))
    return CORD[(x + y) % 2 + (face == 'up')]


def texture(boxes):
    im = Image.new('RGBA', (64, 64)); px = im.load(); used = {}
    for b in boxes:
        rnd = random.Random(b['paint'] + b['part'].split('_')[-1]); fold = [rnd.choice((-0.9, -0.3, 0, 0.5, 1.0)) for _ in range(16)]
        for face, (x0, y0, w, h) in faces(b).items():
            for y in range(h):
                for x in range(w):
                    assert used.setdefault((x0 + x, y0 + y), b['uv']) == b['uv'], (b['name'], 'pisa', used[x0 + x, y0 + y]); c = shade(b['paint'], face, x, y, w, h, rnd, fold); px[x0 + x, y0 + y] = (0, 0, 0, 0) if c is None else (*c, 255)
    return im


KEYS = dict(K=CLOTH[0], D=CLOTH[1], M=CLOTH[2], L=CLOTH[4], P=CLOTH[5], F=CLOTH[6], V=HEM[2], v=HEM[1], S=SASH[1], s=SASH[2], R=CORD[1], r=CORD[2], W=WOOD[3], w=WOOD[2], B=WOOD[0], b=WOOD[4])
ICONS = {
    'unsettling_helmet': """
................
.....KKKKKK.....
...KKLPPPPLKK...
..KMPFFPPPPLMK..
..KLPPPPLPPPLK..
.KMLVVVVVVVVLMK.
.KMVv......vVMK.
.KDV........VDK.
.KMV........VMK.
.KDVSSsSSsSSVDK.
.KMMSsSSsSSsMMK.
.KDLKSSSSSSKLDK.
.KMLDKKKKKKDLMK.
.KVVK......KVVK.
..KK........KK..
................""",
    'unsettling_leggings': """
................
...SSSSSSSSSS...
..SsSRrRrRRSsS..
..SSSSRrrRSSSS..
..KLPMKRRKMPLK..
..KPLMKrrKMLPK..
..KPLDMKKMDLPK..
.KLPMDLKKLDMPLK.
.KPLMDPKKPDMLPK.
.KPMLDPKKPDLMPK.
.KLMLDLKKLDLMLK.
KLPMLDPKKPDLMPLK
KPLMPDLKKLDPMLPK
KVVvVvVKKVvVvVVK
.KKKKKKKKKKKKKK.
................""",
    'unsettling_boots': """
................
................
................
................
..KKKK....KKKK..
..KVVK....KVVK..
..KvVK....KVvK..
..KVvK....KvVK..
..KVVVK..KVVVK..
..KRrRVKKVRrRK..
.BRWWWRBBRWWWRB.
.BbWbWWBBWWbWbB.
.BwwwwwBBwwwwwB.
..BB.BB..BB.BB..
..BB.BB..BB.BB..
................""",
}


if __name__ == '__main__':
    head, feet = hood() + hakama(), geta()
    for name, boxes in (('unsettling', head), ('unsettling_feet', feet)):
        texture(boxes).save(f'{TEX}/{name}.png'); json.dump(geo(name, boxes), open(f'{HERE}/{name}.geo.json', 'w', newline='\n'), indent=1)
    for name, art in ICONS.items():
        rows = art.strip('\n').split('\n'); assert len(rows) == 16 and all(len(r) == 16 for r in rows), (name, [len(r) for r in rows])
        im = Image.new('RGBA', (16, 16)); [im.putpixel((x, y), (*KEYS[c], 255)) for y, r in enumerate(rows) for x, c in enumerate(r) if c != '.']; im.save(f'{ITEM}/{name}.png')
    code = java({'cloth': head, 'feet': feet}).replace('PlateArmorLayers', 'KimonoLayers')
    code = '\n'.join('/** GENERADO por tools/armor_models/kimono.py: las cajas de la capucha, la hakama y las getas del kimono inquietante. */' if l.startswith('/** GENERADO') else l for l in code.split('\n'))
    open(ROOT + '/src/main/java/com/tcorigenes/tcorigenes/client/KimonoLayers.java', 'w', encoding='utf8', newline='\n').write(code); print('listo')
