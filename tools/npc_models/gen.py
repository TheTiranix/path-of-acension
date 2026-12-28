"""Genera los modelos y texturas de los habitantes de los reinos.

build/npc/spec.json es para armarlos en Blockbench (ver blockbench.js); al mod van assets/tcorigenes/npc/models.json
y textures/entity/npc/<reino>_<m|f|g|k|n>_<variante>.png (k y n: nene y nena, de kids.py) (ver NpcModels).
"""
import json
import os
from multiprocessing import Pool
from PIL import Image
import kids
import people

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..')
OUT = os.path.join(ROOT, 'build', 'npc')
ASSETS = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'tcorigenes')


def kingdom(i):
    fn, specs = people.ALL[i], []
    for m in (*fn(), *map(kids.settle, kids.KIDS[fn.__name__]())):
        if m.name.endswith('_f'):
            people.bust(m)
        m.pack()
        s = m.spec()
        s['looks'] = people.looks(fn.__name__)
        for k in s['looks']:
            im = Image.fromarray(m.texture(people.LOOKS[k]), 'RGBA')
            im.save('%s/tex/%s_%s.png' % (OUT, m.name, k))
            im.quantize(224, Image.Quantize.FASTOCTREE, dither=Image.Dither.NONE).save('%s/textures/entity/npc/%s_%s.png' % (ASSETS, m.name, k), optimize=True)
        specs.append(s)
    return specs


def under_armor(s, c):
    """Los guardias llevan armadura de verdad encima: de su figura no va al juego lo que la atravesaria (casco, hombreras, rodilleras...)."""
    if not s['name'].endswith('_g'):
        return True
    part = c['b'].split('_')[0]
    shell = dict(head=((-5, 23, -5), (5, 33, 5)), torso=((-5, 11, -3), (5, 25, 3)), arm=((3, 11, -3), (9, 25, 3)), fore=((3, 11, -3), (9, 25, 3)),
                 leg=((-1, -1, -3), (5, 13, 3)), shin=((-1, -1, -3), (5, 13, 3))).get(part)
    if shell is None:
        return True
    lo, hi = shell
    x = c['f'][0] if not c['b'].endswith('_l') else -c['f'][0] - c['s'][0]
    at = (x, c['f'][1], c['f'][2])
    return all(at[k] - c['i'] >= lo[k] and at[k] + c['s'][k] + c['i'] <= hi[k] for k in range(3))


if __name__ == '__main__':
    for d in (OUT + '/tex', ASSETS + '/npc', ASSETS + '/textures/entity/npc'):
        os.makedirs(d, exist_ok=True)
    with Pool(4) as p:
        specs = sum(p.map(kingdom, range(len(people.ALL)), 1), [])
    json.dump(specs, open(OUT + '/spec.json', 'w'))
    game = {s['name']: dict(w=s['W'], h=s['H'], looks=s['looks'], bones=s['bones'],
                            cubes=[dict(b=c['b'], f=c['f'], s=c['s'], i=c['i'], r=c['r'], o=c['o'], uv=c['uv'], m=c['m']) for c in s['cubes'] if under_armor(s, c)]) for s in specs}
    json.dump(game, open(ASSETS + '/npc/models.json', 'w', newline='\n'), separators=(',', ':'),
              default=float)
    print(len(specs), 'modelos,', sum(len(s['looks']) for s in specs), 'texturas, cubos', [len(s['cubes']) for s in specs])
