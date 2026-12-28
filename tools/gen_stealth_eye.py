"""El ojo del sigilo (client/StealthEye): una hoja con 8 aperturas (de cerrado a abierto de par en par) por 9 filas: tranquilo, buscando y detectado, cada uno mirando a la izquierda,
al medio y a la derecha. python tools/gen_stealth_eye.py [hoja_para_mirar.png]"""
import math, os, sys
import numpy as np
from PIL import Image

W, H, OPENS = 32, 24, 8
CX, CY, HALF = 15.5, 11.5, 13.5
OUT = os.path.join(os.path.dirname(__file__), '../src/main/resources/assets/tcorigenes/textures/gui/hud/stealth_eye.png')
INK = (14, 5, 7)
#          parpado claro    oscuro         blanco          sombra         iris claro      iris oscuro    pupila
STATES = {'tranquilo': ((132, 122, 114), (74, 64, 62), (206, 196, 180), (138, 124, 114), (112, 116, 120), (56, 58, 64), (12, 10, 12)),
          'buscando': ((206, 146, 52), (118, 72, 24), (230, 210, 158), (164, 128, 78), (232, 158, 40), (134, 72, 12), (20, 8, 4)),
          'detectado': ((196, 30, 30), (104, 10, 14), (240, 206, 190), (172, 88, 78), (255, 56, 30), (140, 8, 10), (16, 0, 2))}


def lids(x, wide, angry):
    """Hasta donde llega cada parpado en esa columna: arriba y abajo del medio."""
    u = (x - CX) / HALF
    if abs(u) >= 1:
        return None
    arch = (1 - u * u) ** 0.72
    up = wide * 8.2 * arch * (1 - 0.28 * angry * (1 - abs(u)) ** 2)  # detectado: el parpado de arriba se hunde en el medio, enojado
    return -up + (1 - wide) * 2.2 * arch, wide * 5.8 * arch + (1 - wide) * 2.2 * arch


def frame(state, gaze, step):
    light, dark, white, shade, iris, deep, pupil = STATES[state]
    angry = state == 'detectado'
    wide = (step / (OPENS - 1)) ** 0.9
    img = np.zeros((H, W, 4), np.uint8)

    def put(x, y, color):
        if 0 <= x < W and 0 <= y < H:
            img[y, x] = (*[int(max(0, min(255, c))) for c in color], 255)

    ix, r = CX + gaze * 4.6, 4.6 if angry else 5.2
    for x in range(W):
        lid = lids(x, wide, angry)
        if lid is None:
            continue
        top, low = lid
        for y in range(H):
            v = y - CY
            if v < top - 0.5 or v > low + 0.5 or low - top < 1.2:
                continue
            d = math.hypot(x - ix, v + 0.6)
            edge = min(1.0, max(abs(x - CX) / HALF, (top + 3.2 - v) / 3.2))
            color = [a + (b - a) * max(0, edge) ** 1.5 for a, b in zip(white, shade)]
            if angry and d > r and ((x * 7 + y * 3) % 11 == 0 or (abs(v - (x - CX) * 0.22) < 0.5 and abs(x - CX) > 7) or (abs(v + (x - CX) * 0.3) < 0.5 and abs(x - CX) > 8)):
                color = (176, 26, 26)  # venas
            if d <= r + 0.35:
                k = max(0.0, 1 - d / r)
                ray = 0.82 + 0.18 * math.cos(math.atan2(v + 0.6, x - ix) * 9)
                color = [(b + (a - b) * k ** 0.7) * ray for a, b in zip(iris, deep)]
                if d > r - 0.6:
                    color = INK
                hole = abs(x - ix) / 1.15 + abs(v + 0.6) / 4.4 < 1 if angry else d < (2.5 if state == 'tranquilo' else 1.8)
                if hole:
                    color = pupil
                if abs(x - ix + 2) < 0.8 and abs(v + 2.6) < 0.8:
                    color = (255, 246, 236)  # el brillo
            put(x, y, color)
        # los parpados: el borde claro, el de afuera oscuro y una linea de tinta que lo separa del fondo
        a, b = int(round(CY + top)), int(round(CY + low))
        for y, c in ((a - 2, INK), (a - 1, dark), (a, light), (b + 1, dark), (b + 2, INK)):
            put(x, y, c)
        if low - top < 1.2:
            put(x, b, light)
    for side in (-1, 1):  # las puntas
        x = int(round(CX + side * HALF))
        for y, c in ((-1, INK), (0, dark), (1, INK)):
            put(x, int(round(CY)) + y + (0 if wide > 0.5 else 1), c)
    for i, u in enumerate((-0.72, -0.4, 0.0, 0.4, 0.72)):  # las pestañas, como puas
        x = int(round(CX + u * HALF))
        lid = lids(x, wide, angry)
        down = wide < 0.2
        base = int(round(CY + (lid[1] + 2 if down else lid[0] - 2)))
        for k in range(2 if i in (0, 4) or down else 3):
            put(x + int(round(u * k)), base + (k if down else -k), light if k == 0 else dark)
    if angry and step >= 5:  # llora sangre
        for x, long in ((9, 3), (20, 5)):
            lid = lids(x, wide, angry)
            for k in range(long):
                put(x, int(round(CY + lid[1])) + 1 + k, (186, 14, 18) if k < long - 1 else (120, 6, 10))
    return img


sheet = np.concatenate([np.concatenate([frame(s, g, k) for k in range(OPENS)], 1) for s in STATES for g in (-1, 0, 1)], 0)
Image.fromarray(sheet).save(OUT)
if len(sys.argv) > 1:
    big = Image.fromarray(sheet).resize((W * OPENS * 5, H * 9 * 5), Image.NEAREST)
    back = Image.new('RGBA', big.size, (58, 70, 52, 255)); back.alpha_composite(big); back.convert('RGB').save(sys.argv[1])
print(sheet.shape)
