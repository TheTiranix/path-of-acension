"""Pinta los brazos de las armaduras arcane y black steel (textures/models/armor/<cual>_ignitium.png, zona 40,16 de 16x16).

El dibujo del ignitium solo trae el guantelete de afuera: del hombro a la mano se veia la manga de la skin. Aca va una manga de laminas con el mismo juego
de colores; lo que ya estaba pintado no se toca. Uso: python tools/armor_models/brazos.py
"""
import os
from PIL import Image

DIR = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..', 'src/main/resources/assets/testamentodelacarne/textures/models/armor')
# de mas claro a mas oscuro, y los dos tonos de diamante de los bordes
SETS = {'arcane': ('e1d3b1', 'c4b899', 'b4a78b', '9a9077'), 'black_steel': ('41495b', '2e3442', '232733', '1a1e28')}
SHINE, DIAMOND = 'd6fcff', '9ef2f9'
U, V = 40, 16
CUFF = 7  # fila de la manga donde empieza el guantelete, contada desde el hombro


def rgba(c):
    return tuple(int(c[i:i + 2], 16) for i in (0, 2, 4)) + (255,)


for name, tones in SETS.items():
    path = os.path.join(DIR, name + '_ignitium.png')
    img = Image.open(path).convert('RGBA')

    def put(x, y, color):
        if img.getpixel((U + x, V + y))[3] == 0:
            img.putpixel((U + x, V + y), rgba(color))

    for x in range(4):
        for y in range(4):
            put(4 + x, y, tones[1 if 0 < x < 3 and 0 < y < 3 else 2])   # tapa del hombro
            put(8 + x, y, tones[2 if 0 < x < 3 and 0 < y < 3 else 3])   # palma
    for y in range(12):
        for x in range(16):
            side, col = divmod(x, 4)
            tone = (0, 1, 3)[y % 3]                                     # laminas de tres filas: filo claro, cuerpo y sombra
            if col in (0, 3):
                tone = min(3, tone + 1)
            color = tones[tone]
            if y == CUFF:
                color = DIAMOND if col in (1, 2) else SHINE             # borde de diamante sobre el guantelete
            elif side == 0 and col in (1, 2) and y in (3, 4):
                color = DIAMOND if y == 4 else SHINE                    # engarce del lado de afuera
            put(x, 4 + y, color)
    img.save(path, optimize=True)
    print(name, 'listo')
