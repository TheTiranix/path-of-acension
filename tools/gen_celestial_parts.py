"""Las tres piezas sin pulir de cada arma de Celestisynth: el perfil del modelo del arma, cortado en tercios y puesto en diagonal, para que en la mesa (abajo a la
izquierda, medio, arriba a la derecha) se vea el arma armada. Apagadas, con el filo mellado y los huecos de lo que les falta.

Uso:  python tools/gen_celestial_parts.py <celestisynth.jar> [hoja de vista previa]
"""
import io
import json
import math
import os
import random
import sys
import zipfile

from PIL import Image

RES = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), 'src/main/resources')
MOD = 'testamentodelacarne'
WEAPONS = ('aquaflora', 'breezebreaker', 'crescentia', 'frostbound', 'keres', 'poltergeist', 'rainfall_serenity', 'solaris')
# como van en la mesa: en diagonal las largas, en escuadra las curvas, y sueltas (cada tercio llena su casilla) las anchas
LAYOUT = {'crescentia': 'corner', 'rainfall_serenity': 'corner', 'frostbound': 'loose', 'poltergeist': 'loose', 'solaris': 'loose'}
PARTS = ('lower', 'middle', 'upper')
SIZE, FINE = 32, 10                         # lado de la textura, y cuantas muestras por punto al dibujar el perfil


def profile(jar, weapon):
    """El arma vista de costado: {(z, y): color} en puntos de 1/FINE de unidad."""
    geometry = json.loads(jar.read(f'assets/celestisynth/geo/item/{weapon}.geo.json'))['minecraft:geometry'][0]
    texture = Image.open(io.BytesIO(jar.read(f'assets/celestisynth/textures/item/{weapon}.png'))).convert('RGBA')
    best = {}
    for bone in geometry['bones']:
        for cube in bone.get('cubes', []):
            x0, y0, z0 = cube['origin']
            sx, sy, sz = cube['size']
            turns = [(math.radians(-part.get('rotation', [0, 0, 0])[0]), part.get('pivot', [0, 0, 0])) for part in (cube, bone)]
            for face, near in (('west', -x0), ('east', x0 + sx)):
                if face not in cube['uv'] or not sy or not sz:
                    continue
                (u, v), (w, h) = cube['uv'][face]['uv'], cube['uv'][face]['uv_size']
                for i in range(int(math.ceil(sz * FINE * 1.5))):
                    for j in range(int(math.ceil(sy * FINE * 1.5))):
                        a, b = (i + 0.5) / math.ceil(sz * FINE * 1.5), (j + 0.5) / math.ceil(sy * FINE * 1.5)
                        s = a if face == 'west' else 1 - a
                        tx, ty = int(u + w * s) if w > 0 else int(math.ceil(u + w * s)) - 1, int(v + h * (1 - b)) if h > 0 else int(math.ceil(v + h * (1 - b))) - 1
                        if not (0 <= tx < texture.width and 0 <= ty < texture.height):
                            continue
                        p = texture.getpixel((tx, ty))
                        if p[3] < 40:
                            continue
                        z, y = z0 + a * sz, y0 + b * sy
                        for turn, (_, py, pz) in turns:
                            z, y = z - pz, y - py
                            z, y = z * math.cos(turn) + y * math.sin(turn) + pz, -z * math.sin(turn) + y * math.cos(turn) + py
                        at = (int(math.floor(z * FINE)), int(math.floor(y * FINE)))
                        if at not in best or best[at][0] < near:
                            best[at] = (near, p[:3])
    return {at: color for at, (_, color) in best.items()}


def rough(color, rnd):
    grey = 0.3 * color[0] + 0.59 * color[1] + 0.11 * color[2]
    grey = 46 + grey * 0.52
    k = 0.86 + 0.26 * rnd.random()
    return tuple(int(max(0, min(255, (c * 0.22 + (grey + tone) * 0.78) * k))) for c, tone in zip(color, (4, 2, 10)))


jar = zipfile.ZipFile(sys.argv[1])
sheet = Image.new('RGBA', (len(WEAPONS) * 104 + 8, 2 * 104 + 8), (96, 100, 104, 255))
for column, weapon in enumerate(WEAPONS):
    rnd = random.Random(weapon)
    shape = profile(jar, weapon)
    z0, z1, y0, y1 = min(z for z, _ in shape), max(z for z, _ in shape), min(y for _, y in shape), max(y for _, y in shape)
    cy, cz = (y0 + y1) / 2, (z0 + z1) / 2
    # cada muestra ya girada a la diagonal, y a que tercio del largo pertenece
    dots = [((z - cz + y - cy) / math.sqrt(2), (z - cz - y + cy) / math.sqrt(2), min(2, int((y - y0) * 3 / (y1 - y0 + 1))), color) for (z, y), color in shape.items()]
    kind = LAYOUT.get(weapon, 'diagonal')
    side_cells = 3 if kind == 'diagonal' else 2
    boxes = {}                              # el recuadro que tiene que entrar: el arma entera, o cada tercio por separado
    for x, y, third, _ in dots:
        b = boxes.setdefault(third if kind == 'loose' else 0, [x, y, x, y])
        b[0], b[1], b[2], b[3] = min(b[0], x), min(b[1], y), max(b[2], x), max(b[3], y)
    room = SIZE - 1 if kind == 'loose' else SIZE * side_cells - 1
    scale = min(room / max(b[2] - b[0], b[3] - b[1], 1) for b in boxes.values())
    samples = [{} for _ in PARTS]
    for x, y, third, color in dots:
        b = boxes[third if kind == 'loose' else 0]
        px, py = (x - (b[0] + b[2]) / 2) * scale, (y - (b[1] + b[3]) / 2) * scale
        if kind == 'loose':
            at = (int(math.floor(px + SIZE / 2)), int(math.floor(py + SIZE / 2)))
        else:
            px, py = px + SIZE * side_cells / 2, py + SIZE * side_cells / 2
            cell = (int(px // SIZE), int(py // SIZE))
            if kind == 'diagonal':          # lo que sobresale de su casilla no entra
                third = cell[0]
                if cell[0] + cell[1] != 2:
                    continue
            else:                           # tres casillas en escuadra: abajo, esquina y derecha
                if cell == (1, 1):
                    continue
                third = {(0, 1): 0, (0, 0): 1, (1, 0): 2}.get(cell, 0)
            at = (int(math.floor(px)) % SIZE, int(math.floor(py)) % SIZE)
        samples[third].setdefault(at, []).append(color)
    canvas = Image.new('RGBA', (SIZE * 3, SIZE * 3))
    whole = Image.new('RGBA', (SIZE * 3, SIZE * 3))
    fit = (SIZE * 3 - 2) / max(max(x for x, *_ in dots) - min(x for x, *_ in dots), max(y for _, y, *_ in dots) - min(y for _, y, *_ in dots))
    for x, y, _, color in dots:
        px, py = int(x * fit + SIZE * 1.5), int(y * fit + SIZE * 1.5)
        if 0 <= px < SIZE * 3 and 0 <= py < SIZE * 3:
            whole.putpixel((px, py), color + (255,))
    pieces = [Image.new('RGBA', (SIZE, SIZE)) for _ in PARTS]
    for piece, found in zip(pieces, samples):
        for at, colors in found.items():
            piece.putpixel(at, rough(tuple(sum(c[i] for c in colors) // len(colors) for i in range(3)), rnd) + (255,))
    for third, piece in enumerate(pieces):
        full = {(x, y) for x in range(SIZE) for y in range(SIZE) if piece.getpixel((x, y))[3]}
        side = lambda p: [(p[0] + 1, p[1]), (p[0] - 1, p[1]), (p[0], p[1] + 1), (p[0], p[1] - 1)]
        edge = {p for p in full if any(q not in full for q in side(p))}
        for p in edge:                      # el filo mellado
            if rnd.random() < 0.16 and len(full) > 60:
                piece.putpixel(p, (0, 0, 0, 0))
            else:
                piece.putpixel(p, tuple(int(c * 0.50) for c in piece.getpixel(p)[:3]) + (255,))
        inside = sorted(p for p in full - edge if all(q in full - edge for q in side(p)))
        for p in rnd.sample(inside, min(len(inside), 2 + len(inside) // 45)):   # los engarces vacios: lo que le falta
            piece.putpixel(p, (22, 20, 30, 255))
            for q in side(p)[:2]:
                piece.putpixel(q, tuple(min(255, int(c * 1.35) + 14) for c in piece.getpixel(q)[:3]) + (255,))
        name = f'{weapon}_{PARTS[third]}'
        piece.save(os.path.join(RES, f'assets/{MOD}/textures/item/{name}.png'))
        with open(os.path.join(RES, f'assets/{MOD}/models/item/{name}.json'), 'w', encoding='utf8', newline='\n') as out:
            json.dump({'parent': 'minecraft:item/generated', 'textures': {'layer0': f'{MOD}:item/{name}'}}, out, indent=2)
            out.write('\n')
        canvas.paste(piece, (SIZE * third, SIZE * (2 - third)) if kind != 'corner' else [(0, SIZE), (0, 0), (SIZE, 0)][third], piece)
    sheet.paste(whole, (8 + column * 104, 8), whole)
    sheet.paste(canvas, (8 + column * 104, 112), canvas)
if len(sys.argv) > 2:
    sheet.resize((sheet.width * 2, sheet.height * 2), 0).save(sys.argv[2])
