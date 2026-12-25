"""Piezas y pinceles para los NPC de los reinos. Coordenadas de Blockbench: y para arriba, el frente es -z y la derecha del NPC es +x.
Las texturas van al doble de detalle que el UV (D = 2)."""
import numpy as np

D = 2
SIDES = ('right', 'front', 'left', 'back')


def rgb(c):
    if isinstance(c, str):
        c = c.lstrip('#')
        return np.array([int(c[i:i + 2], 16) for i in (0, 2, 4)], float)
    return np.array(c, float)


def mul(c, f):
    return np.clip(rgb(c) * f, 0, 255)


def mixc(a, b, t):
    return rgb(a) * (1 - t) + rgb(b) * t


class Cv:
    """Una cara de una caja mientras se pinta. X,Y en texels, desde arriba a la izquierda."""

    def __init__(self, face, w, h, seed):
        self.face, self.W, self.H = face, max(1, int(w * D)), max(1, int(h * D))
        self.a = np.zeros((self.H, self.W, 4))
        self.Y, self.X = np.mgrid[0:self.H, 0:self.W]
        self.rng = np.random.default_rng(sum(map(ord, str((seed, face, w, h)))) * 7919)

    def put(self, mask, c, alpha=1.0):
        mask = np.broadcast_to(mask, (self.H, self.W))
        c = np.asarray(c, float)
        if c.ndim == 1:
            c = np.broadcast_to(c, (self.H, self.W, 3))
        self.a[mask, :3] = self.a[mask, :3] * (1 - alpha) + c[mask] * alpha
        self.a[mask, 3] = np.maximum(self.a[mask, 3], 255)

    def light(self, f, mask=True):
        f = np.broadcast_to(np.asarray(f, float), (self.H, self.W))
        m = np.broadcast_to(mask, (self.H, self.W))
        self.a[m, :3] = np.clip(self.a[m, :3] * f[m][:, None], 0, 255)


def on(faces):
    if faces is None:
        return lambda c: True
    if faces == 'sides':
        faces = SIDES
    if isinstance(faces, str):
        faces = (faces,)
    return lambda c: c.face in faces


# ---------------------------------------------------------------- bases

def cloth(c, fold=.07, grad=.16, noise=.035, faces=None):
    ok = on(faces)

    def f(v):
        if not ok(v):
            return
        v.put(True, rgb(c))
        n = 1 + v.rng.normal(0, noise, (v.H, v.W))
        if v.face in SIDES:
            ph = v.rng.uniform(0, 6)
            wave = np.sin(v.X * 1.15 + ph) * .6 + np.sin(v.X * .55 + ph * 2) * .4
            n += fold * wave * (0.35 + .65 * v.Y / max(1, v.H - 1)) + grad * (.45 - v.Y / max(1, v.H - 1))
            n[:, 0] -= .07
            n[:, -1] -= .07
        elif v.face == 'bottom':
            n -= .3
        else:
            n += .07
        v.light(n)
    return f


def metal(c, rivets=False, faces=None):
    ok = on(faces)

    def f(v):
        if not ok(v):
            return
        v.put(True, rgb(c))
        x = v.X / max(1, v.W - 1)
        n = 1 + .38 * np.exp(-((x - .32) / .13) ** 2) - .22 * x + .12 * (.5 - v.Y / max(1, v.H - 1)) + v.rng.normal(0, .02, (v.H, v.W))
        n[0, :] += .16
        n[-1, :] -= .24
        n[:, -1] -= .12
        v.light(n)
        if rivets and v.face in SIDES:
            m = ((v.X % 5) == 2) & (v.Y == v.H - 2)
            v.light(1.5, m)
    return f


def mail(c, faces=None):
    ok = on(faces)

    def f(v):
        if not ok(v):
            return
        v.put(True, rgb(c))
        k = (v.X + (v.Y // 1) * 2) % 4
        n = np.where(k == 0, 1.18, np.where(k == 1, 1.02, np.where(k == 2, .74, .9)))
        n = n * (1.08 - .22 * v.Y / max(1, v.H - 1))
        v.light(n)
    return f


def fur(c, tip=None, jag=3, faces=None):
    ok = on(faces)

    def f(v):
        if not ok(v):
            return
        v.put(True, rgb(c))
        s = v.rng.uniform(.72, 1.2, (1, v.W)) * v.rng.uniform(.88, 1.12, (v.H, v.W))
        v.light(s)
        if v.face in SIDES:
            if tip is not None:
                v.put(v.rng.random((v.H, v.W)) < .13, rgb(tip), .7)
            if jag:
                cut = v.rng.integers(0, jag + 1, v.W)
                v.a[v.Y >= v.H - cut[None, :], 3] = 0
                v.light(.8, v.Y >= v.H - cut[None, :] - 2)
        elif jag and v.face == 'bottom':
            v.a[:] = 0
    return f


def hair(c, jag=0):
    def f(v):
        v.put(True, rgb(c))
        st = v.rng.uniform(.74, 1.18, v.W)
        st = (st + np.roll(st, 1)) / 2
        n = np.tile(st, (v.H, 1)) + v.rng.normal(0, .03, (v.H, v.W))
        if v.face in SIDES:
            n += .18 * np.exp(-((v.Y / max(1, v.H - 1) - .22) / .12) ** 2) - .18 * v.Y / max(1, v.H - 1)
        elif v.face == 'top':
            n = np.tile(v.rng.uniform(.86, 1.14, (1, v.W)), (v.H, 1))
        v.light(n)
        if jag and v.face in SIDES:
            cut = np.repeat(v.rng.integers(0, jag + 1, v.W // 2 + 1), 2)[:v.W]
            v.a[v.Y >= v.H - cut[None, :], 3] = 0
    return f


def leather(c):
    return lambda v: (cloth(c, .02, .2, .07)(v), v.light(.72, (v.Y == v.H - 1) | (v.Y == 0)) if v.face in SIDES else None)


def lamellar(c, lace, rows=4, cols=3):
    def f(v):
        v.put(True, rgb(c))
        y = v.Y % rows
        x = v.X % cols
        n = np.where(y == 0, 1.3, np.where(y == rows - 1, .52, 1.0)) * np.where(x == 0, .8, 1.06)
        v.light(n)
        v.put((y == 1) & (x == 1), rgb(lace))
    return f


def scales(c, dark=.55, size=4):
    def f(v):
        v.put(True, rgb(c))
        rh = size - 1
        r = v.Y // rh
        x = np.abs((v.X + (r % 2) * (size // 2)) % size - (size - 1) / 2)
        y = v.Y % rh
        v.light(1.2 - .3 * y / rh - .06 * x)
        v.light(dark, (x > size / 2 - 1) & (y == rh - 1))
        v.light(.82, y == rh - 1)
    return f


def quilt(c, stitch):
    def f(v):
        cloth(c, 0, .16)(v)
        a, b = (v.X + v.Y) % 6, (v.X - v.Y) % 6
        v.put((a == 0) | (b == 0), rgb(stitch), .8)
        v.light(1.12, (a == 3) & (b == 3))
    return f


def plaid(c, c2, c3):
    def f(v):
        cloth(c, .03, .14)(v)
        for k, w, col in ((8, 3, c2), (8, 1, c3)):
            o = 0 if w == 3 else 5
            v.put((v.X - o) % k < w, rgb(col), .45)
            v.put((v.Y - o) % k < w, rgb(col), .45)
    return f


def feathers(c, c2, row=5):
    def f(v):
        v.put(True, rgb(c))
        r = v.Y // row
        x = (v.X + (r % 2) * 2) % 4
        y = v.Y % row
        v.put(y >= row - 1, rgb(c2))
        v.light(np.where(x == 0, .66, np.where(x == 2, 1.2, 1.0)) * (1.08 - .05 * y))
    return f


def straw(c):
    def f(v):
        cloth(c, 0, .1)(v)
        v.light(np.where((v.X + v.Y) % 3 == 0, .8, np.where((v.X - v.Y) % 4 == 0, 1.12, 1)))
    return f


# ---------------------------------------------------------------- detalles (medidas en pixeles del modelo, y desde arriba; negativo = desde abajo)

def _span(a, b, n):
    a, b = int(round(a * D)), int(round(b * D))
    return (a + n if a < 0 else a), (b + n if b <= 0 and (a < 0 or b < 0) else b)


def rows(c, y0, y1, faces='sides', alpha=1.0, shade=True):
    ok = on(faces)

    def f(v):
        if ok(v):
            a, b = _span(y0, y1, v.H)
            m = (v.Y >= a) & (v.Y < b)
            v.put(m, rgb(c), alpha)
            if shade:
                v.light(1 + .1 * np.sin(v.X * 1.7), m)
                v.light(.8, m & (v.Y == b - 1))
    return f


def rect(face, c, x0, y0, x1, y1, alpha=1.0):
    ok = on(face)

    def f(v):
        if ok(v):
            a, b = _span(x0, x1, v.W)
            t, u = _span(y0, y1, v.H)
            v.put((v.X >= a) & (v.X < b) & (v.Y >= t) & (v.Y < u), rgb(c), alpha)
    return f


def clear(face, x0=0, y0=0, x1=99, y1=99):
    ok = on(face)

    def f(v):
        if ok(v):
            a, b = _span(x0, x1, v.W)
            t, u = _span(y0, y1, v.H)
            v.a[(v.X >= a) & (v.X < b) & (v.Y >= t) & (v.Y < u), 3] = 0
    return f


def pat(c, fn, y0=0, y1=99, faces='sides', alpha=1.0):
    """fn(x, y) -> mascara, en texels contados desde y0."""
    ok = on(faces)

    def f(v):
        if ok(v):
            a, b = _span(y0, y1, v.H)
            v.put((v.Y >= a) & (v.Y < b) & fn(v.X, v.Y - a), rgb(c), alpha)
    return f


def stamp(face, x, y, art, colors, center=False):
    """Dibujo chico en texels; cada letra es un color."""
    ok = on(face)

    def f(v):
        if not ok(v):
            return
        ox = (v.W - len(art[0])) // 2 if center else (x if x >= 0 else v.W + x)
        oy = y if y >= 0 else v.H + y
        for j, line in enumerate(art):
            for i, ch in enumerate(line):
                if ch in colors and 0 <= oy + j < v.H and 0 <= ox + i < v.W:
                    v.a[oy + j, ox + i] = (*rgb(colors[ch]), 255)
    return f


def jag(n=4, amp=3, faces='sides', kind='tri'):
    """Borde de abajo recortado: puntas (tri), ondas (dag) o jirones (rag)."""
    ok = on(faces)

    def f(v):
        if ok(v):
            if kind == 'rag':
                cut = np.repeat(v.rng.integers(0, amp + 1, v.W // 2 + 1), 2)[:v.W]
            else:
                p = np.arange(v.W) % n
                cut = np.abs(p - (n - 1) / 2) / ((n - 1) / 2) * amp
                cut = np.round(cut) if kind == 'tri' else np.where(cut > amp * .7, amp, 0)
            v.a[v.Y >= v.H - cut[None, :], 3] = 0
        elif v.face == 'bottom':
            v.a[:] = 0
    return f


def edge(f1=.78, faces='sides'):
    ok = on(faces)
    return lambda v: v.light(f1, (v.X == 0) | (v.X == v.W - 1) | (v.Y == v.H - 1)) if ok(v) else None


def glow(c, fn, faces='sides'):
    return pat(c, fn, faces=faces)


zig = lambda n: (lambda x, y: np.abs((x % (2 * n)) - n) == y)
key = lambda x, y: ((y == 0) | (y == 4) | ((x % 6 == 0)) | ((x % 6 == 2) & (y >= 2)) | ((y == 2) & (x % 6 >= 2) & (x % 6 <= 4))) & (y <= 4)
dots = lambda n, k=0: (lambda x, y: (x % n == k) & (y % n == k))
diam = lambda n: (lambda x, y: (np.abs(x % (2 * n) - n) + np.abs(y % (2 * n) - n)) == n - 1)
xhatch = lambda n: (lambda x, y: ((x + y) % n == 0) | ((x - y) % n == 0))


# ---------------------------------------------------------------- modelo

class Model:
    def __init__(self, name):
        self.name = name
        self.bones = {}
        self.cubes = []
        self.meta = {}
        for b, p, o in (('root', None, (0, 0, 0)), ('torso', 'root', (0, 12, 0)), ('head', 'torso', (0, 24, 0)),
                        ('arm_r', 'torso', (5, 22, 0)), ('arm_l', 'torso', (-5, 22, 0)), ('fore_r', 'arm_r', (6, 18, 0)), ('fore_l', 'arm_l', (-6, 18, 0)),
                        ('hand_r', 'fore_r', (6, 13, 0)), ('hand_l', 'fore_l', (-6, 13, 0)),
                        ('leg_r', 'root', (2, 12, 0)), ('leg_l', 'root', (-2, 12, 0)), ('shin_r', 'leg_r', (2, 6, 0)), ('shin_l', 'leg_l', (-2, 6, 0)),
                        ('robe_r', 'root', (2, 12, 0)), ('robe_l', 'root', (-2, 12, 0)), ('cape', 'torso', (0, 23.5, 2.5)),
                        ('horns', 'head', (0, 30, 0)), ('ears', 'head', (0, 28, 0)), ('lids', 'head', (0, 27, 0)), ('halo', 'head', (0, 36, 0)),
                        ('wing_r', 'torso', (1.5, 21, 2.5)), ('wing_l', 'torso', (-1.5, 21, 2.5)),
                        ('tail', 'torso', (0, 12.5, 2)), ('tail2', 'tail', (0, 10, 5)), ('tail3', 'tail2', (0, 8, 9))):
            self.bones[b] = [p, o]

    def box(self, bone, frm, size, paint, inflate=0.0, rot=None, origin=None, name=None, uv=None, mirror=False):
        if not isinstance(paint, (list, tuple)):
            paint = [paint]
        if rot and origin is None:
            origin = tuple(frm[i] + size[i] / 2 for i in range(3))
        c = dict(bone=bone, frm=tuple(frm), size=tuple(size), paint=list(paint), inflate=inflate, rot=rot or (0, 0, 0),
                 origin=origin or self.bones[bone][1], name=name or bone, uvof=uv, mirror=mirror)
        self.cubes.append(c)
        return c

    def sym(self, bone, frm, size, paint, inflate=0.0, rot=None, origin=None, name=None):
        """Pieza del lado derecho (+x) y su espejo del izquierdo; bone sin _r/_l si existe el par."""
        pair = bone + '_r' in self.bones
        a = self.box(bone + '_r' if pair else bone, frm, size, paint, inflate, rot, origin, name)
        o = a['origin']
        r = a['rot']
        b = self.box(bone + '_l' if pair else bone, (-frm[0] - size[0], frm[1], frm[2]), size, paint, inflate, (r[0], -r[1], -r[2]),
                     (-o[0], o[1], o[2]) if (rot or origin) else None, name, uv=a, mirror=True)
        return a, b

    def pack(self, W=128):
        todo = sorted((c for c in self.cubes if c['uvof'] is None), key=lambda c: -(c['size'][2] + c['size'][1]))
        shelves, H = [], 0
        for c in todo:
            w, h, d = c['size']
            bw, bh = 2 * (w + d), d + h
            for s in shelves:
                if s[2] + bw <= W and bh <= s[1]:
                    c['uv'] = (s[2], s[0])
                    s[2] += bw
                    break
            else:
                c['uv'] = (0, H)
                shelves.append([H, bh, bw])
                H += bh
        for c in self.cubes:
            if c['uvof'] is not None:
                u, t = c['uvof']['uv']
                c['uv'] = (u + c.get('shift', (0, 0))[0], t + c.get('shift', (0, 0))[1])
        self.W, self.H = W, next(k for k in (32, 64, 96, 128, 192, 256) if k >= H)

    def texture(self, look):
        """Pinta el atlas; las capas que son funciones de look se resuelven aca."""
        img = np.zeros((self.H * D, self.W * D, 4))
        for c in self.cubes:
            if c['uvof'] is not None:
                continue
            w, h, d = c['size']
            u, t = c['uv']
            for face, x, y, fw, fh in (('top', d, 0, w, d), ('bottom', d + w, 0, w, d), ('right', 0, d, d, h), ('front', d, d, w, h),
                                       ('left', d + w, d, d, h), ('back', 2 * d + w, d, w, h)):
                v = Cv(face, fw, fh, self.name + c['name'] + str(c['frm']))
                for p in c['paint']:
                    if getattr(p, 'look', False):
                        p = p(look)
                    for q in p if isinstance(p, (list, tuple)) else (p,):
                        q(v)
                Y, X = int((t + y) * D), int((u + x) * D)
                img[Y:Y + v.H, X:X + v.W] = v.a
        return np.clip(img, 0, 255).astype(np.uint8)

    def spec(self):
        return dict(name=self.name, W=self.W, H=self.H, bones=[[k, p, list(o)] for k, (p, o) in self.bones.items()],
                    cubes=[dict(n=c['name'], b=c['bone'], f=[float(x) for x in c['frm']], s=list(c['size']), i=c['inflate'], r=list(c['rot']),
                                o=[float(x) for x in c['origin']], uv=list(c['uv']), m=c['mirror']) for c in self.cubes])


def look(fn):
    """Marca una capa que depende de la piel/pelo/ojos de cada variante."""
    def f(L):
        return fn(L)
    f.look = True
    return f
