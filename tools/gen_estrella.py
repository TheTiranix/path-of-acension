# Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
"""La estrella que orbita a la forma final de Pater (client/boss/Stars): blanca, la luz va en el alfa y el color lo pone el juego."""
import math
import os
from PIL import Image

N = 128
OUT = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), 'src/main/resources/assets/tcorigenes/textures/entity/god/estrella.png')
im = Image.new('RGBA', (N, N))
for px in range(N):
    for py in range(N):
        x, y = (px + .5) / N * 2 - 1, (py + .5) / N * 2 - 1
        r, ax, ay = math.hypot(x, y), abs(x), abs(y)
        fade = max(0.0, 1 - r) ** 1.5
        core = math.exp(-(r / .075) ** 2) * 1.4 + .42 * math.exp(-(r / .2) ** 1.3)
        long = (math.exp(-(ax / (.014 + .02 * (1 - ay))) ** 1.4) * max(0.0, 1 - ay) ** 2.2 + math.exp(-(ay / (.014 + .02 * (1 - ax))) ** 1.4) * max(0.0, 1 - ax) ** 2.2)
        u, v = abs(x + y) / math.sqrt(2), abs(x - y) / math.sqrt(2)
        short = (math.exp(-(u / .016) ** 1.4) * max(0.0, 1 - v / .5) ** 2.4 + math.exp(-(v / .016) ** 1.4) * max(0.0, 1 - u / .5) ** 2.4) * .6
        ring = .07 * math.exp(-((r - .44) / .03) ** 2)
        im.putpixel((px, py), (255, 255, 255, int(255 * min(1.0, (core + long + short) * min(1.0, fade * 3) + ring * fade * 2))))
im.save(OUT)
