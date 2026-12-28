"""Dibuja los numeros y los simbolos de los carteles de daño (client/DamagePops): cifras en Cinzel, la letra del menu, con borde de sangre seca. Van en grises: el color de cada elemento lo pone el juego.

Uso: python tools/gen_damage_font.py    Salida: textures/gui/damage.png. Imprime los anchos que van en DamagePops.WIDE.
"""
import math
import os

from PIL import Image, ImageChops, ImageDraw, ImageFilter, ImageFont

A = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources", "assets", "tcorigenes")
GLYPHS = "0123456789.k"
CW, CH, ICON, K = 40, 48, 42, 8  # celda de una cifra, de un simbolo, y cuanto mas grande se dibuja
EDGE = (24, 6, 8)


def finish(mask, w, h):
    """De una figura blanca y grande a la definitiva: luz arriba, borde oscuro y una sombra."""
    big = mask.size
    fat = mask.filter(ImageFilter.GaussianBlur(K * 0.9)).point(lambda v: 255 if v > 28 else 0).filter(ImageFilter.GaussianBlur(K * 0.35))
    shade = Image.new("L", (1, big[1]))
    for y in range(big[1]):
        shade.putpixel((0, y), int(255 - 60 * max(0.0, y / big[1] - 0.35)))
    shade = shade.resize(big)
    inner = ImageChops.subtract(mask, mask.filter(ImageFilter.GaussianBlur(K * 0.8)).point(lambda v: 255 if v > 200 else 0))  # un filo mas claro, como metal
    fill = ImageChops.lighter(shade, inner.point(lambda v: v and 255))
    out = Image.new("RGBA", big, EDGE + (0,))
    out.putalpha(ImageChops.lighter(fat, ImageChops.offset(fat.filter(ImageFilter.GaussianBlur(K * 1.4)), 0, K).point(lambda v: v * 6 // 10)))
    lit = Image.merge("RGBA", (fill, fill, fill, mask))
    return Image.alpha_composite(out, lit).resize((w, h), Image.LANCZOS)


def glyph(font, ch):
    mask = Image.new("L", (CW * K, CH * K), 0)
    ImageDraw.Draw(mask).text((4 * K, CH * K * 0.80), ch, font=font, fill=255, anchor="ls")
    return finish(mask, CW, CH), font.getlength(ch) / K


def icon(kind):
    n = ICON * K
    m = Image.new("L", (n, n), 0)
    d = ImageDraw.Draw(m)
    c, r = n / 2, n * 0.40
    P = lambda a, q: (c + q * r * math.sin(a), c - q * r * math.cos(a))
    U = lambda *xy: [(c + x * r, c + y * r) for x, y in xy]

    def stroke(points, w):
        d.line(points, fill=255, width=int(w * r), joint="curve")
        for x, y in (points[0], points[-1]):
            d.ellipse((x - w * r / 2, y - w * r / 2, x + w * r / 2, y + w * r / 2), fill=255)

    def drop(top, low, wide, lean=0.0):
        pts = []
        for i in range(61):
            t = i / 60 * 2 * math.pi
            y = math.cos(t)
            x = math.sin(t) * (1 - y) / 2 * 1.25 if y > 0 else math.sin(t) * (0.625 - 0.1 * y)
            pts.append((x * wide + lean * max(0.0, y) ** 2, low - (y + 1) / 2 * (low - top)))
        return U(*pts)
    if kind == "fire":
        d.polygon(drop(-1.05, 1.0, 1.15, 0.30), fill=255)
        d.polygon(drop(-0.45, 0.70, 0.75, -0.75), fill=255)
        d.polygon(drop(0.05, 0.92, 0.55), fill=0)
    elif kind == "ice":
        for i in range(6):
            a = i * math.pi / 3
            stroke([P(a, 0), P(a, 1.05)], 0.17)
            for s in (-1, 1):
                bx, by = P(a, 0.58)
                stroke([(bx, by), (bx + 0.36 * r * math.sin(a + s * 0.95), by - 0.36 * r * math.cos(a + s * 0.95))], 0.14)
    elif kind == "water":
        d.polygon(drop(-1.1, 1.0, 1.3), fill=255)
        d.arc((c - 0.42 * r, c - 0.15 * r, c + 0.42 * r, c + 0.68 * r), 95, 175, fill=0, width=int(0.15 * r))
    elif kind == "light":
        for i in range(8):
            a = i * math.pi / 4
            d.polygon([P(a - 0.20, 0.55), P(a, 1.12 if i % 2 == 0 else 0.90), P(a + 0.20, 0.55)], fill=255)
        d.ellipse((c - 0.42 * r, c - 0.42 * r, c + 0.42 * r, c + 0.42 * r), fill=255)
    elif kind == "ender":
        d.polygon(U(*[(x / 20, -0.72 * math.cos(x / 20 * math.pi / 2)) for x in range(-20, 21)], *[(-x / 20, 0.72 * math.cos(x / 20 * math.pi / 2)) for x in range(-20, 21)]), fill=255)
        d.polygon(U((0, -0.62), (0.20, 0), (0, 0.62), (-0.20, 0)), fill=0)
    elif kind == "lunar":
        d.ellipse((c - 0.95 * r, c - 0.95 * r, c + 0.95 * r, c + 0.95 * r), fill=255)
        d.ellipse((c - 0.35 * r, c - 1.10 * r, c + 1.40 * r, c + 0.65 * r), fill=0)
    elif kind == "earth":
        d.polygon(U((-1.0, 0.8), (-0.75, -0.05), (-0.2, -0.85), (0.35, -0.55), (0.6, 0.0), (1.0, 0.8)), fill=255)
        stroke(U((-0.2, -0.8), (-0.05, -0.05), (-0.35, 0.75)), 0.10)
        d.line(U((-0.18, -0.75), (-0.02, -0.05), (-0.3, 0.75)), fill=0, width=int(0.11 * r))
        d.line(U((-0.02, -0.05), (0.55, 0.15)), fill=0, width=int(0.11 * r))
    elif kind == "air":
        for y, long, q in ((-0.45, 0.55, 0.32), (0.05, 0.80, 0.30), (0.55, 0.35, 0.26)):
            line = [(-1.0 + i / 12 * (1.0 + long), y) for i in range(13)] + [(long + q * math.sin(t / 10 * math.pi * 1.35), y - q + q * math.cos(t / 10 * math.pi * 1.35)) for t in range(1, 11)]
            stroke(U(*line), 0.19)
    elif kind == "electric":
        d.polygon(U((0.30, -1.1), (-0.62, 0.18), (-0.08, 0.18), (-0.32, 1.1), (0.66, -0.26), (0.10, -0.26)), fill=255)
    elif kind == "natural":
        d.polygon(U(*[(-0.8 + 1.7 * t / 20 + 0.52 * math.sin(t / 20 * math.pi), 0.85 - 1.7 * t / 20 + 0.52 * math.sin(t / 20 * math.pi)) for t in range(21)],
                    *[(0.9 - 1.7 * t / 20 - 0.52 * math.sin(t / 20 * math.pi), -0.85 + 1.7 * t / 20 - 0.52 * math.sin(t / 20 * math.pi)) for t in range(21)]), fill=255)
        d.line(U((-0.95, 1.0), (0.62, -0.57)), fill=0, width=int(0.10 * r))
        stroke(U((-1.0, 1.05), (-0.7, 0.75)), 0.14)
    elif kind == "other":
        d.polygon([P(i * math.pi / 4, 1.1 if i % 2 == 0 else 0.34) for i in range(8)], fill=255)
    else:  # critico: dos tajos cruzados
        for s in (-1, 1):
            d.polygon(U((-1.05 * s, -1.05), (0.20 * s, -0.16), (1.05 * s, 1.05), (-0.20 * s, 0.16)), fill=255)
    return finish(m, ICON, ICON)


def slash():
    """La salpicadura que cruza por detras de un critico."""
    import random
    rnd = random.Random(5)
    n = 4
    m = Image.new("L", (160 * n, 32 * n), 0)
    d = ImageDraw.Draw(m)
    for i in range(9):
        y, x0, x1, w = (16 + rnd.uniform(-5, 5)) * n, rnd.uniform(0, 26) * n, rnd.uniform(118, 158) * n, rnd.uniform(1.4, 5.2) * n
        pts = [(x0 + (x1 - x0) * t / 24, y + math.sin(t / 24 * math.pi) * -3 * n) for t in range(25)]
        thick = [w * math.sin((t / 24) ** 0.7 * math.pi) for t in range(25)]
        d.polygon([(x, yy - h) for (x, yy), h in zip(pts, thick)] + [(x, yy + h) for (x, yy), h in reversed(list(zip(pts, thick)))], fill=rnd.randint(150, 255))
    for _ in range(26):
        x, y, q = rnd.uniform(4, 156) * n, rnd.gauss(16, 7) * n, rnd.uniform(0.4, 1.7) * n
        d.ellipse((x - q, y - q, x + q, y + q), fill=rnd.randint(140, 255))
    m = m.filter(ImageFilter.GaussianBlur(1.2)).resize((160, 32), Image.LANCZOS)
    return Image.merge("RGBA", (Image.new("L", m.size, 255),) * 3 + (m,))


def main():
    font = ImageFont.truetype(os.path.join(A, "font", "cinzel.ttf"), 38 * K)
    font.set_variation_by_axes([900])
    sheet = Image.new("RGBA", (512, 128), EDGE + (0,))
    wide = []
    for i, ch in enumerate(GLYPHS):
        im, w = glyph(font, ch)
        sheet.paste(im, (i * CW, 0))
        wide.append(round(w + 1, 1))
    for i, kind in enumerate(("fire", "ice", "water", "light", "ender", "lunar", "earth", "air", "electric", "natural", "other", "crit")):
        sheet.paste(icon(kind), (i * ICON, CH))
    sheet.paste(slash(), (0, CH + ICON))
    path = os.path.join(A, "textures", "gui", "damage.png")
    sheet.save(path, optimize=True)
    with open(path + ".mcmeta", "w", encoding="utf8", newline="\n") as f:
        f.write('{\n  "texture": {\n    "blur": true\n  }\n}\n')
    print("WIDE =", wide)


main()
