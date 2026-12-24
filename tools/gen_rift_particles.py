"""Las particulas propias de Heaven y Hell (client/RiftMotes.java), en blanco: el color se lo pone el juego. Salida: textures/particle/rift_*.png"""
import os

from PIL import Image

OUT = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), 'src/main/resources/assets/tcorigenes/textures/particle')
# cada letra, un brillo; el punto, transparente
TONE = {'#': (255, 255), '+': (255, 170), '-': (255, 80), 'o': (205, 255), 'x': (150, 255)}
DRAWINGS = {
    'rift_star': ['...-...', '...+...', '..-#-..', '-+###+-', '..-#-..', '...+...', '...-...'],
    'rift_ember': ['.-+-.', '-+#+-', '+###+', '-+#+-', '.-+-.'],
    'rift_petal': ['..##.', '.###o', '###oo', '.ooox', '..xx.'],
    'rift_feather': ['.........##', '.......###o', '.....###ox.', '...####ox..', '..###oox...', '.###oxx....', '.##ox......', '.#x........', 'x..........'],
}
os.makedirs(OUT, exist_ok=True)
for name, rows in DRAWINGS.items():
    side = 8 if max(len(rows), len(rows[0])) <= 8 else 16
    im = Image.new('RGBA', (side, side))
    for y, row in enumerate(rows):
        for x, c in enumerate(row):
            if c in TONE:
                tone, alpha = TONE[c]
                im.putpixel((x + (side - len(row)) // 2, y + (side - len(rows)) // 2), (tone, tone, tone, alpha))
    im.save(os.path.join(OUT, name + '.png'))
print(len(DRAWINGS), 'particulas')
