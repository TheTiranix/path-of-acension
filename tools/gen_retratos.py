# Los retratos de los dioses para la pantalla de perfil: las fotos de tools/hell_models/retratos.js (Blockbench, fondo transparente) con un cielo propio detras y un halo de su color.
# Uso: python tools/gen_retratos.py <carpeta con retrato_<dios>.png>
import math
import os
import random
import sys
from PIL import Image, ImageChops, ImageFilter

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources', 'assets', 'tcorigenes', 'textures', 'gui', 'god')
BIG, SIZE = 640, 256
# arriba, abajo, halo, motas
SKY = {
    'pater': ((70, 52, 24), (22, 14, 10), (255, 214, 120), (255, 236, 180)), 'deiros': ((62, 14, 8), (14, 4, 4), (255, 104, 30), (255, 160, 70)),
    'meidris': ((22, 54, 30), (6, 18, 12), (132, 230, 130), (200, 255, 190)), 'filis': ((20, 40, 84), (6, 10, 30), (90, 170, 255), (190, 225, 255)),
    'luna': ((40, 46, 96), (8, 8, 28), (190, 200, 255), (236, 240, 255)), 'nythros': ((48, 18, 74), (8, 4, 18), (170, 84, 236), (214, 170, 255)),
}
for god, (top, low, halo, mote) in SKY.items():
    dice = random.Random(god)
    shot = Image.open(os.path.join(sys.argv[1], 'retrato_%s.png' % god)).convert('RGBA').resize((BIG, BIG), Image.LANCZOS)
    if god == 'nythros':  # es casi negro: achicado no se ve nada
        r, g, b, a = shot.split()
        shot = Image.merge('RGBA', [c.point(lambda v: int(255 * (v / 255) ** 0.58)) for c in (r, g, b)] + [a])
    sky = Image.new('RGB', (BIG, BIG))
    pixels = sky.load()
    for y in range(BIG):
        for x in range(BIG):
            t = y / BIG
            far = math.hypot(x - BIG / 2, y - BIG * 0.42) / (BIG * 0.58)
            turn = math.atan2(y - BIG * 0.42, x - BIG / 2)
            ray = (0.5 + 0.5 * math.sin(turn * 14 + math.sin(turn * 5) * 2)) * 0.22
            glow = max(0.0, 1.0 - far) ** 1.5 * (0.78 + ray)
            edge = min(1.0, max(0.0, far - 0.75) * 1.5)
            pixels[x, y] = tuple(int(min(255, ((a + (b - a) * t) + h * glow * 0.75) * (1 - edge * 0.65))) for a, b, h in zip(top, low, halo))
    dust = Image.new('L', (BIG, BIG))
    for _ in range(70):
        r = dice.choice((2, 2, 3, 5))
        dust.paste(dice.randint(90, 230), (x0 := dice.randrange(BIG), y0 := dice.randrange(BIG), x0 + r, y0 + r))
    sky.paste(Image.new('RGB', (BIG, BIG), mote), (0, 0), dust.filter(ImageFilter.GaussianBlur(1.4)))
    alpha = shot.getchannel('A')
    rim = ImageChops.subtract(alpha.filter(ImageFilter.GaussianBlur(9)), alpha)  # se despega del fondo con un resplandor fino
    sky.paste(Image.new('RGB', (BIG, BIG), halo), (0, 0), rim.point(lambda v: int(v * 0.9)))
    sky.paste(shot.convert('RGB'), (0, 0), alpha)
    sky.resize((SIZE, SIZE), Image.LANCZOS).filter(ImageFilter.UnsharpMask(1.2, 60, 2)).save(os.path.join(OUT, god + '.png'))
