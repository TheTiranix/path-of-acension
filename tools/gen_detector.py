"""Icono del detector de alarmas: un diapason de bronce con mango de madera y una campanita entre las puntas, que es lo que busca."""
import os
from PIL import Image

OUT = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), 'src/main/resources/assets/tcorigenes/textures/item/alarm_detector.png')
COLORS = {'o': (58, 30, 14), 'b': (150, 88, 34), 'B': (206, 140, 58), 'L': (248, 208, 118), 'w': (74, 46, 28), 'W': (122, 80, 46), 'r': (150, 20, 26), 'R': (236, 58, 48), 'y': (255, 190, 170)}
ART = """
........oo......
.......oLBo..oo.
......oLBo..oLBo
......oBbo.oLBo.
.....oLBo.rr.Bbo
.....oBbo rRy oB
.....oBbo.RRrobB
.....oLBo.rroBbo
......oLBoooBbo.
......ooLBBBbo..
.....oWooooo....
....oWwo........
...oWwo.........
..oWwo..........
.oWwo...........
.oooo...........
""".strip('\n').split('\n')
im = Image.new('RGBA', (16, 16))
for y, row in enumerate(ART):
    for x, c in enumerate(row[:16]):
        if c in COLORS:
            im.putpixel((x, y), (*COLORS[c], 255))
im.save(OUT)
