"""Genera los modelos y texturas de los habitantes de los reinos.

build/npc/spec.json es para armarlos en Blockbench (ver blockbench.js); al mod van assets/tcorigenes/npc/models.json
y textures/entity/npc/<reino>_<m|f|g>_<variante>.png (ver NpcModels).
"""
import json
import os
from multiprocessing import Pool
from PIL import Image
import people

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..')
OUT = os.path.join(ROOT, 'build', 'npc')
ASSETS = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'tcorigenes')


def kingdom(i):
    fn, specs = people.ALL[i], []
    for m in fn():
        m.pack()
        s = m.spec()
        s['looks'] = people.looks(fn.__name__)
        for k in s['looks']:
            im = Image.fromarray(m.texture(people.LOOKS[k]), 'RGBA')
            im.save('%s/tex/%s_%s.png' % (OUT, m.name, k))
            im.quantize(224, Image.Quantize.FASTOCTREE, dither=Image.Dither.NONE).save('%s/textures/entity/npc/%s_%s.png' % (ASSETS, m.name, k), optimize=True)
        specs.append(s)
    return specs


if __name__ == '__main__':
    for d in (OUT + '/tex', ASSETS + '/npc', ASSETS + '/textures/entity/npc'):
        os.makedirs(d, exist_ok=True)
    with Pool(4) as p:
        specs = sum(p.map(kingdom, range(len(people.ALL)), 1), [])
    json.dump(specs, open(OUT + '/spec.json', 'w'))
    game = {s['name']: dict(w=s['W'], h=s['H'], looks=s['looks'], bones=s['bones'],
                            cubes=[dict(b=c['b'], f=c['f'], s=c['s'], i=c['i'], r=c['r'], o=c['o'], uv=c['uv'], m=c['m']) for c in s['cubes']]) for s in specs}
    json.dump(game, open(ASSETS + '/npc/models.json', 'w', newline='\n'), separators=(',', ':'),
              default=float)
    print(len(specs), 'modelos,', sum(len(s['looks']) for s in specs), 'texturas, cubos', [len(s['cubes']) for s in specs])
