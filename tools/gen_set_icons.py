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

# La armadura de dark metal de Born in Chaos, como se ve puesta (tools/armor_models/dark_metal_plate.bbmodel): cresta, cejas de metal claro sobre la ranura de los ojos, carrilleras, hombreras caidas y flejes. Pisan los iconos del mod.
DARK = dict(K='121118', **{'0': '07070a', '1': '211e27', '2': '2c2935', '3': '3b3847', '4': '47434c', '5': '56535c', '6': '6e6c77', '9': '9d9ea7', 'E': '8a2f42'})
DARK_ICONS = {
    'tiemnyishliem': """
................
......K99K......
...KKKK96KKKK...
..K6665435666K..
..K5654334565K..
..K9999339999K..
..K5000330005K..
.KK60EE33EE06KK.
.K569009900965K.
.K543001100345K.
.K443001100344K.
.K999901109999K.
..KK69111196KK..
....KK1111KK....
......KKKK......
................""",
    'tiemnyinaghrudnik': """
................
.KKKK......KKKK.
K6565KK..KK5656K
K544364KK463445K
K33335544553333K
9999K564465K9999
K22KK453354KK22K
K11KK342243KK11K
K99KK999999KK99K
K44KK444444KK44K
K43KK122221KK34K
K99KK112211KK99K
.KK.K444444K.KK.
....K121121K....
.....KK11KK.....
................""",
    'tiemnyieponozhi': """
................
...KKKKKKKKKK...
...K99999999K...
...K44455444K...
...K33344333K...
...K54433445K...
...K999KK999K...
...K443KK344K...
...K332KK233K...
...K565KK565K...
...K999KK999K...
...K332KK233K...
...K221KK122K...
...K111KK111K...
...KKKKKKKKKK...
................""",
    'tiemnyiboty': """
................
................
................
..KKKKK..KKKKK..
..K999K..K999K..
..K454K..K454K..
..K443K..K344K..
..K332K..K233K..
..K343K..K343K..
.K6656K..K6566K.
K66555K..K55566K
K99999K..K99999K
K33222K..K22233K
KKKKKKK..KKKKKKK
................
................""",
}
there = os.path.join(OUT, '..', '..', '..', 'born_in_chaos_v1', 'textures', 'item')
os.makedirs(there, exist_ok=True)
for name, drawing in DARK_ICONS.items():
    im = Image.new('RGBA', (16, 16))
    for y, row in enumerate(drawing.strip('\n').split('\n')):
        assert len(row) == 16, (name, y, len(row))
        for x, c in enumerate(row):
            if c != '.':
                im.putpixel((x, y), tuple(int(DARK[c][i:i + 2], 16) for i in (0, 2, 4)) + (255,))
    im.save(os.path.join(there, name + '.png'))
