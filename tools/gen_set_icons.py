"""Los iconos de la pechera, los pantalones y las botas de arcane y black steel (el casco es el de siempre).

Uso:  python tools/gen_set_icons.py
"""
import os

from PIL import Image

OUT = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), 'src/main/resources/assets/testamentodelacarne/textures/item')
# K borde, D sombra, M medio, L luz, F brillo del metal; C, G y W: el diamante, de oscuro a claro
SETS = {
    'black_steel': dict(K='181b24', D='262a36', M='353b4b', L='4d556b', F='747d96', C='5fdcef', G='98f0fa', W='d3fcff'),
    'arcane': dict(K='938871', D='ab9f84', M='c6b695', L='e0d0ae', F='fff6e2', C='5fdcef', G='98f0fa', W='d3fcff'),
}
ICONS = {
    'chestplate': """
................
..KKK......KKK..
.KLFLK....KLFLK.
CKLMMWK..KWMMLKC
GKMFWCDKKDCWFMKG
CKDGWCMLLMCWGDKC
KDMCCLFGGFLCCMDK
KMDKDLGWWGLDKDMK
.KLKDMFGGFMDKLK.
.KGKKDMLLMDKKGK.
..K.KLDMMDLK.K..
....KFWDDWFK....
...KMWGKKGWMK...
...KLGCDDCGLK...
...KKCDMMDCKK...
....KKKKKKKK....""",
    'leggings': """
................
..KKKKKKKKKKKK..
..KFGWCLLCWGFK..
..KLMGWCCWGMLK..
..KMLDKGGKDLMK..
..KWFLDKKDLFWK..
..KGWMDKKDMWGK..
..KCLMK..KMLCK..
..KDFWK..KWFDK..
..KMLGK..KGLMK..
..KDMDK..KDMDK..
..KLFMK..KMFLK..
..KMLDK..KDLMK..
..KWGCK..KCGWK..
..GWWGC..CGWWG..
..KKKKK..KKKKK..""",
    'boots': """
................
................
................
................
................
...GWG....GWG...
...KFK....KFK...
...KLDK..KDLK...
...KWCK..KCWK...
...KMDK..KDMK...
..KLFMK..KMFLK..
.KWGLDK..KDLGWK.
.GWWGCK..KCGWWG.
.KKKKKK..KKKKKK.
................
................""",
}
for name, palette in SETS.items():
    colors = {k: tuple(int(v[i:i + 2], 16) for i in (0, 2, 4)) + (255,) for k, v in palette.items()}
    for piece, rows in ICONS.items():
        rows = rows.strip().splitlines()
        assert len(rows) == 16 and all(len(r) == 16 for r in rows), (piece, [len(r) for r in rows])
        icon = Image.new('RGBA', (16, 16))
        for y, row in enumerate(rows):
            for x, key in enumerate(row):
                if key != '.':
                    icon.putpixel((x, y), colors[key])
        icon.save(os.path.join(OUT, f'{name}_{piece}.png'))
print('listo')
