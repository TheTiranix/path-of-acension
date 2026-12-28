"""Los atuendos: civil hombre (m), civil mujer (f) y guardia (g) de cada reino. El guardia lleva solo la ropa: la armadura es de verdad y va encima (GuardGear.java)."""
from kit import *

GOLD, IRON, BRONZE, SILVER, LEATHER = '#d9a93a', '#59616b', '#b5793a', '#c8d4da', '#6b452a'

# ---------------------------------------------------------------- piel, cara y pelo de cada variante
TONES = ('#f0c6a4', '#d9a27c', '#b47a52', '#7d4f34')


def L(skin, hr, eye, lip=None, race='human', white='#f6f2ea'):
    return dict(skin=skin, hair=hr, eye=eye, lip=lip or mixc(skin, '#a8483f', .45), race=race, white=white)


LOOKS = {
    'h0': L(TONES[0], '#5b3a22', '#4d7fb0'), 'h1': L(TONES[1], '#2a1c15', '#5a3c22'),
    'h2': L(TONES[2], '#17110f', '#3d2817'), 'h3': L('#f3d2b5', '#b5522a', '#4f8a5a'),
    'a0': L('#f7dcc4', '#e8c668', '#d9a21e', race='angel'),
    'e0': L('#f5e0cc', '#efe6c4', '#3fae6a', race='elf'), 'e1': L('#eccfb0', '#b8743a', '#4a9fd0', race='elf'),
    'd0': L('#a8362c', '#1b1214', '#ffc62e', '#5a1512', 'demon', '#2a0d0c'), 'd1': L('#7c4a66', '#e6dfe2', '#ff6a2a', '#3e1f33', 'demon', '#1f0d18'),
    'g0': L('#8c8a84', '#5f7a48', '#ffd86b', '#5c5a55', 'giant', '#3b3a37'),
}


def rock(v):
    """Grietas y musgo sobre la piel de los gigantes."""
    n = v.rng.normal(0, .09, (v.H, v.W))
    v.light(1 + n + np.where((v.X // 3 + v.Y // 3) % 2, .05, -.05))
    for _ in range(max(1, v.W * v.H // 110)):
        x, y = v.rng.integers(0, v.W), v.rng.integers(0, v.H)
        for _ in range(7):
            if 0 <= x < v.W and 0 <= y < v.H:
                v.light(.6, (v.X == x) & (v.Y == y))
            x += v.rng.integers(-1, 2)
            y += 1
    v.put(v.rng.random((v.H, v.W)) < .05, rgb('#6f8a4e'), .8)


@look
def skin(k):
    return [cloth(k['skin'], 0, .1, .012)] + ([rock] if k['race'] == 'giant' else [])


def face(woman=False, paint=None):
    @look
    def f(k):
        s = k['skin']
        c = {'b': mul(k['hair'], .8), 'w': rgb(k['white']), 'i': rgb(k['eye']), 'p': mul(k['eye'], .35), 's': mul(s, .8), 'd': mul(s, .66),
             'l': k['lip'], 'm': mul(k['lip'], .68), 'h': mul(s, 1.08), 'r': mixc(s, '#d8604f', .28), 'k': rgb('#1d1512')}
        man = ['................', '................', '................', '................', '................',
               '..bbbb....bbbb..', '.bbssss..ssssbb.', '..dddds..sdddd..', '..wwip.ss.piww..', '..wwip.hh.piww..',
               '...sss.hh.sss...', '......dssd......', '................', '....smmmmmms....', '.....sllllss....', '.s....ssss....s.']
        lady = ['................', '................', '................', '................', '................',
                '..bbb......bbb..', '................', '.kkkkk....kkkkk.', '..wwip....piww..', '..wwip.hh.piww..',
                '...ss..hh..ss...', '..rr..dssd..rr..', '..rr........rr..', '.....mllllm.....', '......lmml......', '......ssss......']
        out = skin(k) + [stamp('front', 0, 0, lady if woman else man, c)]
        out += [stamp('right', -9, 7, ['.sdds', 'shhsd', 'shssd', 'sshsd', '.ssd.'], c), stamp('left', 4, 7, ['sdds.', 'dshhs', 'dsshs', 'dshss', '.dss.'], c)]
        return out + (paint or [])
    return f


@look
def hairs(k):
    return [hair(k['hair'])] + ([rock] if k['race'] == 'giant' else [])


def hairj(n):
    @look
    def f(k):
        return [hair(k['hair'], n)]
    return f


@look
def nose(k):
    return [cloth(mul(k['skin'], 1.04), 0, .3, 0)]


@look
def lid(k):
    """Los parpados, que el juego muestra solo cuando duerme: tapan el ojo y terminan en la linea de las pestañas."""
    s = k['skin']
    return [cloth(mul(s, .93), 0, 0, 0), stamp('front', 0, 0, ['ssss', 'dkkd'], {'s': mul(s, .93), 'd': mul(s, .7), 'k': mixc(mul(s, .45), '#1d1512', .5)})]


def person(name, woman=False, torso=None, sleeve=None, fore=None, thigh=None, shin=None, hands=True, facepaint=None):
    """Cuerpo base ya vestido: cada parte lleva sus capas de pintura; lo que no se pasa queda en piel."""
    m = Model(name)
    m.box('head', (-4, 24, -4), (8, 8, 8), face(woman, facepaint), name='cabeza')
    m.box('head', (-1, 26.2, -4.8), (2, 2, 1), nose, -.18, name='nariz')
    m.sym('lids', (1, 27, -4), (2, 1, 1), lid, .03, name='parpado')
    m.box('torso', (-4, 12, -2), (8, 12, 4), torso or skin, name='torso')
    m.sym('arm', (4, 18, -2), (4, 6, 4), sleeve or skin, name='brazo')
    glove = [skin if hands else (fore or skin)[-1]]
    m.sym('fore', (4, 12, -2), (4, 6, 4), (list(fore) + ([hand] if hands else [])) if fore else skin, -.02, name='antebrazo')
    side = lambda v: v.light(.78, (v.X == 0) | (v.X == v.W - 1)) if v.face in ('front', 'back') else None
    m.sym('leg', (0, 6, -2), (4, 6, 4), list(thigh or [skin]) + [side], -.01, name='muslo')
    m.sym('shin', (0, 0, -2), (4, 6, 4), list(shin or [skin]) + [side], name='pierna')
    races(m)
    return m


@look
def hand(k):
    s = rgb(k['skin'])

    def f(v):
        if v.face in SIDES:
            v.put(v.Y >= v.H - 4, s)
            v.light(np.where(v.X % 2 == 0, .9, 1.04), v.Y >= v.H - 2)
        elif v.face == 'bottom':
            v.put(True, s * .85)
    return [f]


def bust(m):
    """Tres medidas de busto; el juego muestra una o ninguna segun quien sea. Usa el pedazo de tela que ya tiene la prenda de arriba."""
    over = {'pater_2_f': 'peplo', 'deiros_1_f': 'huipil', 'hereje_f': 'delantal'}.get(m.name, 'torso')
    g = next(c for c in m.cubes if c['name'] == over)
    (x, y, z), (w, h, d) = g['frm'], g['size']
    for i, deep in enumerate((.45, .85, 1.25)):
        bone = 'bust%d' % (i + 1)
        m.bones[bone] = ['torso', (0, 20, z)]
        c = m.box(bone, (-4, 18, z - g['inflate'] - deep), (8, 4, 2), [], g['inflate'] * .5 - .04, (-9 - 3 * i, 0, 0), (0, 18, z), name='busto', uv=g)
        c['shift'] = (d - 2 + (w - 8) // 2, d - 2 + y + h - 22)


def races(m):
    """Rasgos de raza que van en todos los modelos y el juego muestra segun quien sea."""
    bone = lambda v: (cloth('#3a2a2c', 0, -.5)(v), v.light(np.where(v.Y % 3 == 0, .7, 1.1)))
    for s, (y, x, z, rx, rz, h) in enumerate(((30.2, 3.0, -2, -10, -28, 3), (32.4, 4.6, -1.8, 8, -8, 3), (34.8, 4.9, -1.2, 30, 14, 3))):
        w = 3 - s
        m.sym('horns', (x - w / 2, y, z - w / 2), (w, h, w), bone, 0 if w > 1 else .1, (rx, 0, rz), name='cuerno%d' % s)
    ear = look(lambda k: [cloth(k['skin'], 0, .1, .01), rect('front', mul(k['skin'], .76), .5, .5, -.5, -.5)])
    m.sym('ears', (4, 27.2, -1), (3, 2, 1), ear, -.05, (0, -28, 22), (4, 28, -.5), name='oreja')
    m.sym('ears', (6.2, 28.6, -.95), (2, 1, 1), ear, -.12, (0, -28, 22), (4, 28, -.5), name='punta_oreja')
    aura = [cloth('#ffe27a', 0, 0, .05), rows('#fff6cf', 0, .5)]
    for i in range(8):
        m.box('halo', (-1.9, 35.6, -4.9), (4, 1, 1), aura, -.12, (0, i * 45, 0), (0, 36, 0), name='halo%d' % i, uv=None if i == 0 else m.cubes[-i])
    for i, (ln, ang, w, y) in enumerate(((17, -58, 4, 21.5), (16, -76, 4, 20.5), (13, -96, 4, 19.5), (9, -118, 3, 18.8))):
        m.sym('wing', (1.5, y - ln, 2.6 + i * .28), (w, ln, 1), [feathers('#fbf8ee', '#d9d3bf', 6), jag(4, 2)], -.2, (0, 0, -ang),
              (1.5 + w / 2 - 1, y, 3), name='ala%d' % i)
    m.sym('wing', (1.2, 19.6, 2.3), (9, 3, 2), [feathers('#ffffff', '#e8e2d0', 3)], -.1, (0, -8, 24), (1.5, 21, 3), name='ala_hueso')
    t = cloth('#7a1f22', 0, 0)
    m.box('tail', (-.5, 9.5, 2), (1, 1, 5), t, .1, (28, 0, 0), (0, 12.2, 2), name='cola1')
    m.box('tail2', (-.5, 7.4, 6), (1, 1, 5), t, 0, (14, 0, 0), (0, 9.8, 6), name='cola2')
    m.box('tail3', (-.5, 6.2, 10), (1, 1, 4), t, -.1, (-22, 0, 0), (0, 6.6, 10), name='cola3')
    m.box('tail3', (-1.5, 7.2, 13.2), (3, 3, 1), [t, clear('front', 0, 0, .5, .5), clear('front', 2.5, 0, 3, .5)], 0, (-22, 0, 45), (0, 8.4, 13.7), name='punta_cola')


# ---------------------------------------------------------------- pelo y barba

def hair_top(m, back=5):
    m.box('head', (-4, 29, -4), (8, 3, 8), [hairs, clear('front', 1.5, 1.8, 6.5, 3)], .42, name='pelo_arriba')
    m.box('head', (-4, 29 - back + .4, 1), (8, back, 3), hairj(2), .4, name='pelo_nuca')
    m.sym('head', (3, 27, -2.6), (1, 2, 3), hairj(2), .41, name='patilla')


def hair_style(m, kind):
    if kind == 'plain':
        hair_top(m)
    elif kind == 'short':
        hair_top(m)
        m.box('head', (-4, 31.3, -4.8), (6, 2, 4), hairs, -.1, (10, 0, 0), name='jopo')
    elif kind == 'long':
        hair_top(m, 6)
        m.box('head', (-4, 18, 2.6), (8, 9, 2), hairj(4), .35, name='melena')
        m.sym('head', (3.3, 21.5, -2.6), (1, 8, 4), hairj(3), .3, name='mechon')
    elif kind == 'bun':
        hair_top(m, 4)
        m.box('head', (-2, 29, 4), (4, 4, 3), hairs, .1, name='rodete')
    elif kind == 'topknot':
        hair_top(m, 4)
        m.box('head', (-1, 32, -.5), (2, 2, 4), hairs, .2, name='mono')
    elif kind == 'braids':
        hair_top(m, 5)
        tw = [hairs, lambda v: v.light(np.where((v.Y + (v.X // 2 % 2) * 2) % 4 == 0, .6, 1.05)) if v.face in SIDES else None]
        m.sym('head', (3.2, 17.5, -3.6), (2, 9, 2), tw, 0, (-4, 0, 3), name='trenza')
        m.sym('head', (3.2, 16.6, -3.6), (2, 1, 2), cloth(GOLD, 0), .12, (-4, 0, 3), (4.2, 22, -2.6), name='anillo')
    elif kind == 'under':  # lo que asoma debajo de un casco o un tocado
        m.box('head', (-4, 23.4, 1), (8, 4, 3), hairj(3), .25, name='pelo_nuca')


def beard(m, kind):
    if kind == 'short':
        m.box('head', (-4, 23.4, -4.2), (8, 4, 3), [hairs, clear('front', 1.8, 0, 6.2, 1.9), clear('top')], .16, name='barba')
    elif kind == 'long':
        m.box('head', (-4, 23.4, -4.2), (8, 4, 3), [hairs, clear('front', 1.8, 0, 6.2, 1.9), clear('top')], .16, name='barba')
        m.box('head', (-3, 19.4, -4.6), (6, 5, 2), hairj(3), 0, (6, 0, 0), name='barba_larga')
    elif kind == 'mustache':
        m.box('head', (-2.5, 25.2, -4.8), (5, 1, 1), hairs, -.05, name='bigote')
        m.sym('head', (2, 24, -4.7), (1, 2, 1), hairs, -.12, name='bigote_punta')


# ---------------------------------------------------------------- prendas comunes

def belt(m, c=LEATHER, buckle=GOLD, y=12, h=2):
    m.box('torso', (-4, y, -2), (8, h, 4), [cloth(c, 0, .2), rows(mul(c, .7), -.5, 0), stamp('front', 0, h - 1, ['gggg', 'g..g', 'gggg'][:h * D], {'g': buckle}, True)], .38, name='cinto')


def robe(m, layers, length=11, wide=True):
    """Falda en dos mitades que acompanan a las piernas; la de abajo es mas ancha para que tenga caida."""
    up = min(length, 5)
    m.sym('robe', (-.2, 12 - up, -2.5), (4, up, 5), [q for q in layers if not getattr(q, 'low', False)], .45, name='falda_arriba')
    if length > up:
        n = length - up
        m.sym('robe', (-.45, 12 - length, -3 if wide else -2.5), (5 if wide else 4, n, 6 if wide else 5), layers, .08 if wide else .4, name='falda_abajo')


def low(f):
    g = lambda v: f(v)
    g.low = True
    return g


def cape(m, layers, w=10, ln=19):
    m.box('cape', (-w / 2, 24 - ln, 2.6), (w, ln, 1), layers, 0, name='capa')


def cowl(m, layers, drop=3):
    m.box('torso', (-5, 24 - drop, -3), (10, drop, 6), layers, .25, name='esclavina')


def cap(m, layers, h=4, inflate=.62, y=None):
    return m.box('head', (-4, (32 - h) if y is None else y, -4), (8, h, 8), layers, inflate, name='gorro')


def opening(depth=99, x0=1, x1=7, y0=3):
    return clear('front', x0, y0, x1, depth)


def boots(c, top=None):
    return [leather(c), rows(mul(c, .5), -.5, 0)] + ([rows(top, 0, 1)] if top else [])


# ================================================================ 1 Pater: gotico

def pater_1():
    blue, red, cream, och = '#2f55a8', '#8d3528', '#e9e2d0', '#b98a45'
    a = person('pater_1_m', torso=[cloth(red), rect('front', cream, 3, 0, 5, 2.5)], sleeve=[cloth(red), rows(GOLD, -1, 0)], fore=[cloth(cream, .1), rows(red, 0, 1)],
               thigh=[cloth('#4a4038')], shin=boots(LEATHER, '#8a6038'))
    hair_style(a, 'short'), beard(a, 'short'), belt(a)
    robe(a, [cloth(red), low(rows(GOLD, -1, -.5)), low(jag(8, 2, kind='dag'))], 6, False)
    cowl(a, [cloth(blue), rows(GOLD, -1.5, -1), jag(8, 2, kind='dag'), clear('top', 3, 0, 7, 4)], 4)
    a.box('torso', (-3, 21, 2.2), (6, 4, 3), cloth(blue, .1), 0, (14, 0, 0), name='capucha_caida')
    a.box('torso', (2.6, 9.4, -3), (3, 3, 2), leather('#84552f'), 0, name='bolsa')

    b = person('pater_1_f', True, torso=[cloth(blue), rect('front', cream, 2.5, 0, 5.5, 6), stamp('front', 0, 3, ['x..x', '.xx.', 'x..x', '.xx.', 'x..x', '.xx.', 'x..x'], {'x': '#6b3a2a'}, True)],
               sleeve=[cloth(blue)], fore=[cloth(cream), rows(GOLD, 0, .5)], thigh=[cloth('#39465f')], shin=boots('#4b3527'))
    hair_style(b, 'under'), belt(b, '#c9a24a', '#8c5f1c', 12, 1)
    robe(b, [cloth(blue, .12), low(rows(GOLD, -1.5, -1))], 11)
    b.sym('robe', (-.2, 2.6, -3.2), (3, 9, 1), [cloth(cream, .1), rows('#c9bda2', -1, -.5)], .15, name='delantal')
    b.sym('fore', (4, 12.8, -2.4), (4, 4, 5), [cloth(blue, .12), rows(GOLD, -1, 0), clear('bottom')], .35, name='manga_ancha')
    cap(b, [cloth(cream, .09), opening(), clear('bottom')], 8, .5, 24)
    b.box('head', (-4, 20.4, -1), (8, 5, 5), [cloth(cream, .12), jag(6, 2, kind='rag')], .62, name='velo')
    b.box('head', (-4, 30, -4), (8, 1, 8), [cloth(GOLD, 0), pat(blue, dots(4, 1))], .7, name='vincha')

    white = '#ece8df'
    cross = ['...gg...', '...gg...', '...gg...', 'gggggggg', 'gggggggg', '...gg...', '...gg...', '...gg...', '...gg...', '...gg...']
    c = person('pater_1_g', torso=[quilt(cream, '#c9bda2')], sleeve=[quilt(cream, '#c9bda2')], fore=[cloth(cream, .1), rows(red, 0, 1)], thigh=[cloth('#39465f')], shin=boots('#4b3527', '#8a6038'))
    c.box('torso', (-4, 12, -2), (8, 12, 4), [cloth(blue), rect(('front', 'back'), white, 0, 0, 4, 6), rect(('front', 'back'), white, 4, 6, 8, 12),
                                              stamp('front', 0, 4, cross, {'g': GOLD}, True), edge()], .42, name='tabardo')
    belt(c, '#4b3020', GOLD, 12, 2)
    robe(c, [cloth(blue, .1), rect('front', white, 0, 0, 2, 99), low(rows(GOLD, -1, 0))], 8, False)
    hair_style(c, 'short'), beard(c, 'short')
    cape(c, [cloth(blue, .13), rows(GOLD, -1.5, -1), rows(white, 0, 1)])
    return a, b, c


# ================================================================ 2 Pater: griego celestial

def pater_2():
    iv, sky = '#f2eee2', '#6aa5dc'
    trim = [low(rows(GOLD, -2.5, 0)), low(pat('#8a5f16', key, -2.5, 0))]
    sash = pat(sky, lambda x, y: np.abs(x * 1.2 - y * .72 - 1) < 3.6, 0, 99, 'front')
    sash2 = pat(sky, lambda x, y: np.abs((15 - x) * 1.2 - y * .72 - 1) < 3.6, 0, 99, 'back')
    a = person('pater_2_m', torso=[cloth(iv, .1), sash, sash2, rows(GOLD, 0, .5)], thigh=[cloth(iv)], shin=[skin, sandal()])
    a.box('torso', (1, 22, -2.6), (4, 3, 5), [cloth(sky, .12), rows(GOLD, -.5, 0)], .1, (0, 0, -14), name='manto_hombro')
    a.box('arm_r', (3.8, 17.4, -2.4), (5, 5, 5), [cloth(sky, .14), rows(GOLD, -1, 0), clear('bottom')], .1, name='manto_brazo')
    a.box('arm_l', (-8, 19.5, -2), (4, 4, 4), [cloth(iv, .1), rows(GOLD, -1, 0), clear('bottom')], .3, name='manga')
    belt(a, GOLD, '#fff0b0', 13, 1), robe(a, [cloth(iv, .14)] + trim, 9)
    a.sym('fore', (4, 13.8, -2), (4, 1, 4), metal(GOLD), .22, name='brazalete')
    hair_style(a, 'short'), beard(a, 'short'), laurel(a, '#5f9a42')
    cape(a, [cloth(sky, .15), rows(GOLD, -1, 0)], 8, 15)

    b = person('pater_2_f', True, torso=[cloth(iv, .1), rows(GOLD, 5, 6), pat(sky, zig(3), 0, 2, 'sides')],
               fore=[skin, rows(GOLD, 1, 2)], thigh=[cloth(iv)], shin=[skin, sandal()])
    b.box('torso', (-4, 18, -2), (8, 6, 4), [cloth(iv, .14), rows(GOLD, 0, .5), jag(6, 2, kind='rag')], .4, name='peplo')
    b.sym('arm', (3.6, 22.6, -1.5), (3, 2, 3), metal(GOLD), 0, name='broche')
    robe(b, [cloth(iv, .16)] + trim, 11)
    hair_style(b, 'long')
    b.box('head', (-4, 30, -4), (8, 1, 8), [metal(GOLD), clear('back')], .62, name='diadema')
    b.box('head', (-1, 30.6, -5.2), (2, 2, 1), [metal(GOLD), stamp('front', 1, 1, ['bb', 'bb'], {'b': sky})], .05, name='gema')
    cape(b, [cloth('#cfe3f5', .16), rows(GOLD, -1, 0), jag(6, 1)], 10, 20)

    c = person('pater_2_g', torso=[cloth(sky, .1), rows(GOLD, 0, .5), rows(iv, .5, 2), pat('#8a5f16', key, .5, 2)], sleeve=[cloth(sky, .1), rows(GOLD, -1, 0)], fore=[skin, rows('#8a5a30', 2.6, 4)], thigh=[cloth(iv)], shin=[skin, sandal()])
    robe(c, [cloth(sky, .14)] + trim, 7, False)
    belt(c, '#8c2f2a', GOLD, 12, 2), hair_style(c, 'short')
    cape(c, [cloth(iv, .14), rows(GOLD, -2.5, 0), pat('#8a5f16', key, -2.5, 0)])
    return a, b, c


def sandal():
    def f(v):
        if v.face in SIDES:
            v.put(v.Y >= v.H - 2, rgb('#7a4a26'))
            v.put((((v.X + v.Y) % 5 == 0) | ((v.X - v.Y) % 5 == 0)) & (v.Y >= v.H - 7), rgb('#8a5a30'))
        elif v.face == 'bottom':
            v.put(True, rgb('#5a3519'))
    return f


def laurel(m, c):
    m.box('head', (-4, 29.6, -4), (8, 2, 8), [cloth(c, 0), pat(mul(c, 1.35), lambda x, y: (x + y) % 4 == 0), pat(mul(c, .6), lambda x, y: (x + y) % 4 == 2),
                                              jag(4, 1), clear(SIDES, 99), clear('top'), clear('bottom'), clear('front', 3.5, 0, 4.5, 9)], .75, name='laurel')


# ================================================================ Filis: japones

def filis():
    ind, pink, green, red, cr = '#33456f', '#e59ab0', '#2f7565', '#a92c26', '#efe8d8'

    def collar(c, inner):
        return [pat(inner, lambda x, y: np.abs(x - 7.5) < 5 - y * .55, 0, 5, 'front'), pat(c, lambda x, y: (np.abs(np.abs(x - 7.5) - (5.6 - y * .55)) < 1.1), 0, 6, 'front'),
                rows(c, 0, 1, 'back')]

    def sleeve(m, layers):
        m.sym('fore', (4, 9.6, -2), (4, 7, 6), layers + [clear('bottom')], .28, (0, 0, 0), name='manga_kimono')
    a = person('filis_m', torso=[cloth(ind)] + collar('#1d2947', cr), sleeve=[cloth(ind)], fore=[cloth(cr)], thigh=[cloth('#2b2f3a')], shin=[cloth('#2b2f3a'), rows('#efe8d8', -2, -.5), rows('#8a6a3a', -.5, 0)])
    wave = pat('#6f86b8', lambda x, y: (np.hypot(x % 8 - 3.5, y % 5 - 5) // 1.3 % 2 == 0), -5, 0)
    robe(a, [cloth('#4a4f5c', .16), pat('#373b46', lambda x, y: x % 4 == 0)], 11)
    a.box('torso', (-4, 12, -2), (8, 3, 4), [cloth('#7b2f2b', 0), rows(GOLD, 1, 1.5)], .4, name='obi')
    sleeve(a, [cloth(ind, .12), wave])
    hair_style(a, 'plain'), beard(a, 'mustache')
    for i, (r, y) in enumerate(((16, 31), (12, 32), (8, 33), (4, 34))):
        a.box('head', (-r / 2, y, -r / 2), (r, 1, r), [straw('#d3ae63'), edge(.7)], .02, name='kasa%d' % i)
    a.sym('head', (3.9, 23.5, -1), (1, 8, 1), cloth(red, 0), -.32, (0, 0, -8), name='cordon')

    b = person('filis_f', True, torso=[cloth(pink)] + collar('#b8455f', cr), sleeve=[cloth(pink)], fore=[cloth(cr)], thigh=[cloth(pink)], shin=[cloth(cr), rows('#8a3a2a', -.5, 0)])
    blossom = lambda v: [stamp(SIDES, int(x), int(y), ['.w.', 'wrw', '.w.'], {'w': '#fff4f2', 'r': '#c23b58'})(v) for x, y in zip(v.rng.integers(0, max(1, v.W - 2), 5), v.rng.integers(0, max(1, v.H - 2), 5))] and None
    robe(b, [cloth(pink, .1), blossom, low(rows('#b8455f', -1.5, 0))], 11, False)
    b.box('torso', (-4, 13, -2), (8, 5, 4), [cloth(green, 0), pat(GOLD, diam(4)), rows(red, 2, 3)], .42, name='obi')
    b.box('torso', (-4, 14, 2.6), (8, 6, 2), [cloth(green, .1), pat(GOLD, diam(4)), rect('back', red, 3, 0, 5, 9)], 0, name='mono_obi')
    sleeve(b, [cloth(pink, .12), blossom, rows('#b8455f', -1, 0)])
    hair_style(b, 'bun')
    b.box('head', (-5, 30.6, 5), (10, 1, 1), cloth(red, 0), -.25, (0, 0, 14), name='kanzashi')
    b.box('head', (3, 30, 1), (2, 3, 3), [cloth('#fbd3dc', 0), stamp(SIDES, 1, 1, ['r.r', '.y.', 'r.r'], {'r': '#d9566f', 'y': GOLD})], 0, (0, 0, 10), name='flor')

    c = person('filis_g', torso=[cloth(red)] + collar('#22242e', cr), sleeve=[cloth(red)], fore=[cloth('#22242e'), rows(red, 0, 1)], thigh=[cloth('#22242e')], shin=[cloth('#22242e'), rows(cr, -2, -.5), rows('#8a6a3a', -.5, 0)])
    robe(c, [cloth('#22242e', .16), pat('#33364a', lambda x, y: x % 4 == 0)], 10)
    c.box('torso', (-4, 12, -2), (8, 3, 4), [cloth(cr, 0), rows(GOLD, 1, 1.5)], .4, name='obi')
    hair_style(c, 'topknot'), beard(c, 'mustache')
    return a, b, c


# ================================================================ 1 Deiros: maya

def deiros_1():
    cot, ter, jade, quet, sun = '#efe5cd', '#bf5328', '#2fae86', '#1f9e5c', '#e8b13a'
    steps = lambda c, a, b: pat(c, lambda x, y: np.abs(x % 8 - 3.5) < 1 + y, a, b)

    def beads(m):
        m.box('torso', (-5, 22, -3), (10, 2, 6), [cloth(jade, 0), pat('#8fe3c4', lambda x, y: (x + y) % 3 == 0), pat(ter, lambda x, y: y == 2), clear('top', 3, 1, 7, 5)], .05, name='collar')

    def plumes(m, n, h, y, z, spread, bone='head', cols=(quet, '#2bbf7a', ter, sun)):
        for i in range(n):
            t = i - (n - 1) / 2
            k = cols[abs(int(t * 2)) % len(cols)]
            m.box(bone, (-1, y, z), (2, h - int(abs(t) * .9), 1), [feathers(k, mul(k, .6), 6), stamp(('front', 'back'), 0, 0, ['.ee.', 'ebbe', '.ee.'], {'e': sun, 'b': '#1b4f8f'})], .02, (-14, 0, t * spread), (0, y, z), name='pluma%d' % i)
    a = person('deiros_1_m', torso=[skin, stamp('front', 0, 5, ['..tt..', '.t..t.', 't.tt.t', '.t..t.', '..tt..'], {'t': ter}, True)], sleeve=[skin, rows(jade, 3, 4)], fore=[skin, rows(sun, 2, 3)],
               thigh=[skin, rows(cot, 0, 3)], shin=[skin, rows(jade, 0, 1), sandal()])
    beads(a)
    a.box('torso', (-4, 12, -2), (8, 3, 4), [cloth(cot, 0), steps(ter, 0, 3), rows(sun, -.5, 0)], .4, name='faja')
    a.box('torso', (-2, 4.5, -3), (4, 8, 1), [cloth(cot, .08), steps(ter, -3, -.5), rows(jade, -.5, 0), rows(sun, 3, 3.5)], .1, name='pano')
    a.box('torso', (-2, 4.5, 2.2), (4, 8, 1), [cloth(cot, .08), steps(ter, -3, -.5), rows(jade, -.5, 0)], .1, name='pano_atras')
    hair_style(a, 'topknot')
    cap(a, [cloth(ter, 0), pat(sun, diam(4)), clear('top')], 2, .6, 29.4)
    plumes(a, 3, 6, 31, -3.6, 26)
    cape(a, [cloth(cot, .12), steps(ter, -4, -1), rows(jade, -1, 0), rows(ter, 0, 1)], 8, 13)

    b = person('deiros_1_f', True, torso=[cloth(cot)], sleeve=[cloth(cot), rows(ter, -1.5, -.5)], fore=[skin, rows(jade, 2, 3)], thigh=[cloth(ter)], shin=[skin, sandal()])
    b.box('torso', (-5, 14, -3), (10, 9, 6), [cloth(cot, .1), steps(ter, -3, 0), rows(jade, -4, -3), pat(ter, diam(4), 1, 5), rows(sun, 5, 5.5), clear('bottom')], -.1, name='huipil')
    robe(b, [cloth(ter, .12), low(rows(sun, -2, -1.5)), low(steps(cot, -4.5, -2))], 11)
    beads(b), hair_style(b, 'braids')
    b.box('head', (-4, 30, -4), (8, 3, 8), [cloth(jade, .08), pat(sun, lambda x, y: (x + y) % 6 < 2)], .65, name='tocado')
    for x, k in ((-3, ter), (0, '#e04f7a'), (3, sun)):
        b.box('head', (x - 1, 31.5, -5.4), (2, 2, 1), [cloth(k, 0), stamp('front', 1, 1, ['yy', 'yy'], {'y': '#fff2b8'})], .12, name='flor')

    jag_, spot = '#d99a3a', '#3c2412'
    pelt = [fur(jag_, None, 0), lambda v: v.put(((v.X + (v.Y // 4 % 2) * 3) % 6 < 2) & (v.Y % 4 < 2), rgb(spot))]
    c = person('deiros_1_g', torso=[cloth(cot), rows(ter, 0, 1), stamp('front', 0, 8, ['..jjjj..', '.jssssj.', 'js.jj.sj', 'jsjjjjsj', 'js.jj.sj', '.jssssj.', '..jjjj..'], {'j': jade, 's': sun}, True)], sleeve=[cloth(cot), rows(ter, -1, 0)], fore=[skin, rows(jade, 1, 3), rows(sun, 3, 3.5)],
               thigh=[skin, rows(cot, 0, 3)], shin=[skin, rows(ter, 0, 3), rows(sun, 1, 1.5), sandal()], facepaint=[rect('front', ter, 0, 4.5, 8, 5), rect('front', '#1b1512', 1, 5.5, 2, 7), rect('front', '#1b1512', 6, 5.5, 7, 7)])
    c.box('torso', (-4, 12, -2), (8, 3, 4), [cloth(cot, 0), steps(ter, 0, 3), rows(sun, -.5, 0)], .4, name='faja')
    beads(c), hair_style(c, 'topknot')
    robe(c, pelt + [low(jag(6, 2, kind='rag'))], 5, True)
    cape(c, pelt + [jag(6, 3, kind='rag')], 9, 16)
    return a, b, c


# ================================================================ 2 Deiros: infernal

def deiros_2():
    blk, crim, emb, bone = '#28222a', '#7f1622', '#ff8a2a', '#d8ccb2'

    def crack(v):
        for _ in range(max(1, v.W * v.H // 70)):
            x, y = v.rng.integers(0, v.W), v.rng.integers(0, v.H)
            for _ in range(5):
                v.put((v.X == x) & (v.Y == y), rgb(emb))
                x += v.rng.integers(-1, 2)
                y += v.rng.integers(0, 2)
    a = person('deiros_2_m', torso=[cloth(blk), rect('front', crim, 3, 0, 5, 12)], sleeve=[cloth(blk)], fore=[cloth(crim), rows(emb, -2.5, -2)], thigh=[cloth(blk)], shin=boots('#3a2620'))
    robe(a, [cloth(blk, .14), low(rows(emb, -1.5, -1)), low(jag(6, 3, kind='rag'))], 11)
    a.sym('fore', (4, 12.4, -2.4), (4, 5, 5), [cloth(blk, .14), rows(emb, -1, -.5), clear('bottom')], .35, name='manga')
    a.box('torso', (-1, 1.5, -3.6), (2, 12, 1), [cloth(crim, 0), stamp('front', 0, 4, ['.oo.', 'o..o', '.oo.', '.oo.', 'o..o', '....', 'oooo', '.oo.', 'o..o', '.oo.'], {'o': emb}, True), jag(4, 2)], .05, name='estola')
    belt(a, '#5a3a24', bone, 13, 1), beard(a, 'long')
    cap(a, [cloth(blk, .08), opening(99, 1, 7, 2.2), rows(emb, 2, 2.3, 'front'), clear('bottom')], 8, .7, 24)
    a.box('head', (-3, 27, 4), (6, 5, 2), cloth(blk, .1), .2, (-18, 0, 0), name='capucha')
    cowl(a, [cloth(crim), rows(emb, -.5, 0), jag(6, 3), clear('top', 3, 0, 7, 4)], 4)

    b = person('deiros_2_f', True, torso=[cloth(crim), rect('front', blk, 2, 4, 6, 12), stamp('front', 0, 9, ['o..o', '.oo.', 'o..o', '.oo.', 'o..o', '.oo.', 'o..o'], {'o': bone}, True)],
               sleeve=[cloth(blk), rows(emb, -.5, 0)], fore=[cloth(blk), rows(crim, -3, -2)], thigh=[cloth(blk)], shin=boots(blk))
    robe(b, [cloth(crim, .15), low(rows(blk, -3, 0)), low(rows(emb, -3.3, -3)), low(jag(8, 3))], 11)
    b.box('torso', (-4, 12, -2), (8, 5, 4), [leather(blk), stamp('front', 0, 1, ['o..o', '.oo.', 'o..o', '.oo.', 'o..o', '.oo.', 'o..o', '.oo.'], {'o': bone}, True)], .4, name='corset')
    b.sym('torso', (2.6, 22.6, .2), (2, 5, 3), [cloth(crim, .08), rows(emb, 0, .5), jag(4, 1)], 0, (-6, 0, -24), name='cuello_alto')
    b.sym('arm', (4, 22.4, -2), (4, 2, 4), [metal(blk), rows(emb, -.5, 0)], .45, (0, 0, -8), name='hombro')
    b.sym('arm', (6.6, 23.6, -.5), (1, 3, 1), cloth(bone, 0, .4), 0, (0, 0, -30), name='pua')
    hair_style(b, 'long')
    b.box('head', (-1, 30, -5), (2, 2, 1), [metal(blk), stamp('front', 1, 1, ['oo', 'oo'], {'o': emb})], .1, name='gema')
    b.box('head', (-4, 30.4, -4), (8, 1, 8), metal(blk), .6, name='tiara')

    c = person('deiros_2_g', torso=[cloth(blk), stamp('front', 0, 5, ['r......r', 'rr....rr', '.rr..rr.', '.rrrrrr.', '..roor..', '..rrrr..', '...rr...'], {'r': crim, 'o': emb}, True)], sleeve=[cloth(blk), rows(crim, -1, 0)], fore=[cloth(crim), rows(emb, -2.5, -2)],
               thigh=[cloth(blk)], shin=boots('#3a2620', '#5a3a24'))
    robe(c, [cloth(blk, .14), low(rows(crim, -2, -.5)), low(rows(emb, -.5, 0)), low(jag(8, 3))], 8, False)
    belt(c, crim, bone, 12, 2), hair_style(c, 'plain'), beard(c, 'short')
    cape(c, [cloth(crim, .15), low(rows(blk, 0, 1)), jag(8, 5, kind='rag')])
    return a, b, c


# ================================================================ Luna: timurido

def luna(name='luna', night='#2f2560', teal='#1f8a8c', sand='#e0cb98', pur='#6b3fa0', moon=('..ggg.', '.gg...', 'gg....', 'gg....', '.gg...', '..ggg.')):
    wh = '#ece6da'
    star = lambda v: v.put(v.rng.random((v.H, v.W)) < .045, rgb('#e9e2ff')) if v.face in SIDES else None
    a = person(name + '_m', torso=[cloth(sand), rect('front', wh, 3, 0, 5, 12), rect('front', teal, 2.5, 0, 3, 12), rect('front', teal, 5, 0, 5.5, 12)], sleeve=[cloth(sand)], fore=[cloth(sand), rows(teal, -3, -2)],
               thigh=[cloth(pur, .14)], shin=[cloth(pur, .14), rows('#7a4a26', -2, 0), rows(GOLD, -2, -1.7)])
    robe(a, [cloth(sand, .13), rect('front', teal, 0, 0, .7, 99), low(rows(teal, -1.5, 0)), low(pat(GOLD, zig(3), -1.5, 0))], 9)
    a.box('torso', (-4, 12, -2), (8, 3, 4), [cloth(pur, 0), pat(GOLD, lambda x, y: (x + y * 2) % 8 == 0), rows(GOLD, -.5, 0)], .42, name='faja')
    a.box('torso', (2, 6.5, -3), (2, 6, 1), [cloth(pur, .1), rows(GOLD, -1, -.5), jag(2, 1)], 0, name='punta_faja')
    a.box('head', (-4, 29, -4), (8, 2, 8), [cloth(wh, 0), pat('#cfc5b2', lambda x, y: (x + y * 2) % 7 < 2)], .75, name='turbante1')
    a.box('head', (-5, 31, -5), (10, 3, 10), [cloth(wh, 0), pat('#cfc5b2', lambda x, y: (x - y * 2) % 8 < 2)], .05, name='turbante2')
    a.box('head', (-3, 34, -3), (6, 2, 6), [cloth(teal, 0), pat(GOLD, dots(4, 1))], 0, name='turbante3')
    a.box('head', (-1, 31.4, -5.8), (2, 3, 1), [metal(GOLD), stamp('front', 1, 2, ['tt', 'tt'], {'t': teal})], .05, name='joya')
    hair_style(a, 'under'), beard(a, 'short')
    a.sym('shin', (1, .2, -4), (2, 1, 2), leather('#7a4a26'), .1, (-18, 0, 0), name='punta_zapato')

    b = person(name + '_f', True, torso=[cloth(pur), star, rect('front', wh, 3, 0, 5, 3)], sleeve=[cloth(pur), star], fore=[cloth(pur), rows(GOLD, -3, -2)], thigh=[cloth(night)], shin=[cloth(night), rows(GOLD, -1.5, 0)])
    robe(b, [cloth(pur, .14), star, low(rows(GOLD, -1.5, -1)), low(rows(night, -1, 0))], 11)
    belt(b, GOLD, '#bff0ee', 13, 1)
    b.sym('fore', (4, 11.6, -2.4), (4, 6, 5), [cloth(pur, .14), star, rows(GOLD, -1, 0), clear('bottom')], .35, name='manga')
    cap(b, [cloth(night, .08), star, opening(99, 1, 7, 2.5), clear('bottom')], 8, .55, 24)
    b.box('head', (-5, 18.6, -1.5), (10, 7, 6), [cloth(night, .14), star, rows(GOLD, -.5, 0), clear('top'), clear('bottom')], .1, name='velo')
    b.box('head', (-4, 30, -4), (8, 1, 8), metal(GOLD), .68, name='vincha')
    b.box('head', (-1.5, 30.2, -5.6), (3, 3, 1), [stamp(('front', 'back'), 0, 0, moon, {'g': '#ffe9a6'})], .1, name='luna')
    cape(b, [cloth(night, .14), star, rows(GOLD, -1, -.5)], 10, 20)

    c = person(name + '_g', torso=[cloth(teal), rows(GOLD, 0, 1), rect('front', night, 1.5, 2, 6.5, 9), stamp('front', 0, 7, moon, {'g': '#ffe9a6'}, True)], sleeve=[cloth(teal), rows(GOLD, -.5, 0)], fore=[cloth(night), rows(GOLD, 0, .7), rows(GOLD, -3, -2.5)],
               thigh=[cloth(night, .12)], shin=[cloth(night, .12), rows('#4a3020', -2.5, 0), rows(GOLD, -2.8, -2.5)])
    robe(c, [cloth(teal, .13), rect('front', night, 0, 0, 1, 99), low(rows(GOLD, -1.5, -.8)), low(rows(night, -.8, 0))], 8, False)
    c.box('torso', (-4, 12, -2), (8, 2, 4), [cloth(pur, 0), rows(GOLD, .7, 1.2)], .5, name='faja')
    hair_style(c, 'short'), beard(c, 'short')
    cape(c, [cloth(night, .13), star, stamp('back', 0, 10, [r.replace('g', 'gg').replace('.', '..') for r in moon for _ in (0, 1)], {'g': '#ffe9a6'}, True), rows(GOLD, -1, 0)])
    return a, b, c


def tempo():
    """Tempo no tiene ciudad: su gente que anda suelta lleva la ropa de Luna en oro viejo y con un reloj de arena."""
    return luna('tempo', '#3b2c1e', '#8a5a22', '#d8c8a0', '#6f6a5c', ('gggggg', '.gggg.', '..gg..', '..gg..', '.g..g.', 'gggggg'))


# ================================================================ 1 Meidris: celta

def meidris_1():
    grn, brn, crm, rust, woad = '#47713a', '#6d4a2c', '#e3d6b8', '#9a4a26', '#2f62b0'
    tartan = plaid(grn, '#25421f', '#e0b84a')
    knot = ['.gg..gg.', 'g..gg..g', 'g.g..g.g', '.g.gg.g.', 'g.g..g.g', 'g..gg..g', '.gg..gg.']
    spiral = [stamp('front', 1, 9, ['ww', 'w.', 'ww', '.w', 'ww'], {'w': woad}), rect('front', woad, 1, 3, 7, 3.4)]

    def torque(m):
        m.box('torso', (-3, 23.4, -3), (6, 1, 5), [metal(GOLD), clear('top', 1, 1, 5, 9)], .2, name='torque')
    a = person('meidris_1_m', torso=[cloth(rust)], sleeve=[cloth(rust), rows(GOLD, -1, 0)], fore=[skin, rows(BRONZE, 0, 2)], thigh=[tartan], shin=[tartan, pat(brn, xhatch(6)), rows(brn, -2.5, 0)])
    robe(a, [cloth(rust), low(rows(GOLD, -1, -.5)), low(pat('#5a2612', zig(3), -2.5, -1))], 6, False)
    belt(a, brn, BRONZE), torque(a), hair_style(a, 'braids'), beard(a, 'mustache')
    a.box('torso', (-5, 20, -3), (10, 4, 6), [tartan, jag(6, 2, kind='rag'), clear('top', 3, 0, 7, 4)], .25, name='manto')
    a.box('torso', (2, 20.4, -4), (3, 3, 1), [metal(BRONZE), stamp('front', 1, 1, ['g..g', '.gg.', '.gg.', 'g..g'], {'g': GOLD})], .05, name='broche')
    cape(a, [tartan, jag(6, 2, kind='rag')], 10, 17)

    b = person('meidris_1_f', True, torso=[cloth(grn), rect('front', crm, 3, 0, 5, 3), rows(GOLD, 3, 3.5, 'front')], sleeve=[cloth(crm), rows(grn, 0, 1.5)], fore=[cloth(crm), rows(GOLD, -2.6, -2)], thigh=[cloth(crm)], shin=boots(brn))
    robe(b, [cloth(grn, .14), low(rows('#2b4a22', -2.5, 0)), low(pat(GOLD, zig(3), -2.5, -.5))], 11)
    b.sym('robe', (-.2, 3, -3.2), (2, 9, 1), [cloth(crm, .1), pat(rust, diam(4))], .1, name='pano')
    belt(b, brn, GOLD, 13, 1), hair_style(b, 'braids')
    b.box('torso', (-5, 19, -3), (10, 5, 6), [plaid('#8a3b28', '#4a1c12', '#e0b84a'), jag(4, 2, kind='rag'), clear('top', 3, 0, 7, 4), clear('front', 4, 2.5, 6, 9)], .25, name='chal')
    b.box('head', (-4, 30, -4), (8, 2, 8), [cloth('#3f6b30', 0), pat('#7fb35a', lambda x, y: (x * 3 + y) % 5 < 2), pat('#f2e9f5', dots(6, 1)), pat('#e2607f', lambda x, y: ((x % 6 == 4) & (y % 3 == 1))), jag(4, 1), clear('top')], .78, name='corona_flores')

    c = person('meidris_1_g', torso=[cloth(grn), rows(GOLD, 0, .5), stamp('front', 0, 6, knot, {'g': GOLD}, True)], sleeve=[cloth(grn), rows(GOLD, -1, -.5)], fore=[skin, rows(woad, 1, 1.5), rows(woad, 2, 2.5)], thigh=[tartan],
               shin=[fur('#7a5a3a', '#b59a72', 0), pat('#3c2716', xhatch(8)), rows('#3c2716', -1, 0)], facepaint=spiral)
    robe(c, [cloth(grn, .13), low(rows('#2b4a22', -2.5, 0)), low(pat(GOLD, zig(3), -2.5, -.5))], 7, False)
    belt(c, brn, GOLD, 12, 2), torque(c), hair_style(c, 'long'), beard(c, 'long')
    c.box('torso', (-6, 20.5, -3), (12, 4, 7), [fur('#5b432c', '#a88a62', 3), clear('top', 4, 0, 8, 4)], .25, name='pieles')
    cape(c, [fur('#4c3824', '#8d6f4a', 4)], 10, 18)
    return a, b, c


# ================================================================ 2 Meidris: elfico

def meidris_2():
    ivy, leaf, teal, ivo, deep = '#a9cf8f', '#5da04c', '#2f8f86', '#edf0dc', '#2f5f3c'
    vein = pat('#86c06c', lambda x, y: (np.abs(x % 8 - 3.5) < .6) | ((x + y) % 8 == 0) & (y % 2 == 0))
    leaves = lambda c: [scales(c, .62, 6), jag(6, 3)]
    a = person('meidris_2_m', torso=[cloth(ivo), rect('front', deep, 3, 0, 5, 12), rect('front', GOLD, 3.7, 0, 4.3, 12)], sleeve=[cloth(ivo)], fore=[cloth(deep), rows(GOLD, 0, .6), rows(GOLD, -2.6, -2)], thigh=[cloth('#5b6a4a')], shin=boots('#5a4630', GOLD))
    robe(a, [cloth(ivo, .14), rect('front', deep, 0, 0, 1, 99), rect('front', GOLD, 1, 0, 1.4, 99), low(rows(leaf, -2, 0)), low(jag(6, 3))], 10)
    belt(a, deep, SILVER, 13, 1), hair_style(a, 'long')
    cowl(a, leaves(leaf) + [clear('top', 3, 0, 7, 4)], 4)
    a.sym('arm', (3.8, 21.4, -2.5), (5, 3, 5), leaves(deep), .2, (0, 0, -12), name='hoja_hombro')
    a.box('head', (-4, 30, -4), (8, 1, 8), [metal(SILVER)], .66, name='vincha')
    a.box('head', (-1, 30, -5.4), (2, 3, 1), [metal(SILVER), stamp('front', 1, 2, ['tt', 'tt'], {'t': '#5fe0a8'})], 0, name='gema')

    b = person('meidris_2_f', True, torso=[cloth(teal), rect('front', ivo, 2.5, 0, 5.5, 5), stamp('front', 0, 10, ['g......g', '.g.gg.g.', '..gggg..', '.g.gg.g.', 'g......g'], {'g': GOLD}, True)], sleeve=[cloth(ivo), rows(GOLD, -.5, 0)], fore=[cloth(ivo)], thigh=[cloth(teal)], shin=[cloth(ivo), rows(GOLD, -1.5, 0)])
    robe(b, [cloth(teal, .16), rect('front', ivo, 0, 0, 1.4, 99), rect('front', GOLD, 1.4, 0, 1.8, 99), low(rows(GOLD, -1.4, -1)), low(jag(8, 2, kind='dag'))], 11)
    b.box('torso', (-4, 12, -2), (8, 2, 4), [metal(GOLD), pat(deep, dots(4, 1))], .4, name='cinto')
    b.sym('fore', (4, 9.2, -2.4), (4, 8, 6), [cloth(ivy, .14), rows(GOLD, -1, -.5), jag(6, 3), clear('bottom')], .3, name='manga')
    hair_style(b, 'long')
    b.box('head', (-4, 30.2, -4), (8, 2, 8), [cloth(leaf, 0), pat('#9bd07a', lambda x, y: (x + y) % 4 == 0), pat('#ffffff', dots(8, 1)), jag(4, 1), clear('top')], .76, name='corona_hojas')
    for x, rz, h in ((1.4, -14, 4), (3, -32, 3)):
        b.sym('head', (x - .5, 31.8, -4.8), (1, h, 1), [cloth(GOLD, 0, .2)], -.1, (0, 0, rz), (x, 31.8, -4.3), name='tiara%d' % h)
    cape(b, [cloth(ivy, .16), vein, rows(GOLD, 0, .6), jag(8, 3)], 10, 21)

    c = person('meidris_2_g', torso=[cloth(deep), rows(GOLD, 0, .5), stamp('front', 0, 6, ['...gg...', '..gllg..', '.gllllg.', 'gllgglllg'[:8], '.gllllg.', '..gllg..', '...gg...'], {'g': GOLD, 'l': leaf}, True)], sleeve=[cloth(deep), rows(GOLD, -.5, 0)],
               fore=[cloth(ivo), rows(leaf, 0, .6), rows(GOLD, -2.6, -2)], thigh=[cloth('#5b6a4a')], shin=boots('#5a4630', GOLD))
    robe(c, [cloth(deep, .14), rect('front', ivo, 0, 0, 1, 99), rect('front', GOLD, 1, 0, 1.4, 99), low(rows(leaf, -2, 0)), low(jag(8, 4))], 8, False)
    belt(c, '#5a4630', GOLD, 12, 2), hair_style(c, 'long')
    cape(c, [cloth(deep, .14), vein, rows(GOLD, 0, .6), jag(8, 4)])
    return a, b, c


# ================================================================ Hereje: vikingo

def hereje():
    wool, blu, red, brn, crm = '#7a766c', '#3f5a78', '#8f2c23', '#4f3825', '#ddd2ba'
    wraps = pat('#57493a', lambda x, y: (y + x // 3) % 4 == 0)
    a = person('hereje_m', torso=[cloth(blu), pat(red, zig(3), 0, 2), rect('front', crm, 3.4, 0, 4.6, 3)], sleeve=[cloth(blu), rows(red, -1, 0)], fore=[cloth(blu), rows(red, -3, -2)], thigh=[cloth(brn)], shin=[cloth('#a1937a'), wraps, rows(brn, -2, 0)])
    robe(a, [cloth(blu), low(rows(red, -1.5, 0)), low(pat(crm, zig(3), -1.5, 0))], 7, False)
    belt(a, '#3a2718', BRONZE), hair_style(a, 'plain'), beard(a, 'long')
    a.box('torso', (-5, 21, -3), (10, 3, 6), [fur('#6b5136', '#b89c74', 3), clear('top', 3, 0, 7, 4)], .35, name='cuello_piel')
    a.box('torso', (3, 8, -1.4), (1, 5, 2), [leather('#5a3a22'), rows(IRON, 0, 1)], .1, (0, 0, -6), name='cuchillo')
    cap(a, [cloth(wool, 0), rows('#5a4630', -1.5, 0)], 3, .66, 30)
    a.box('head', (-4, 29.4, -4), (8, 2, 8), fur('#6b5136', '#b89c74', 1), .95, name='gorro_piel')

    b = person('hereje_f', True, torso=[cloth(crm)], sleeve=[cloth(crm)], fore=[cloth(crm), rows(red, -2.8, -2)], thigh=[cloth(crm)], shin=boots(brn))
    b.box('torso', (-4, 12, -2), (8, 10, 4), [cloth(red), rows(GOLD, 0, 1), pat(brn, dots(3, 1), 0, 1), clear(('right', 'left'), 0, 0, 9, 2)], .36, name='delantal')
    b.sym('torso', (1.4, 21.4, -3), (2, 2, 1), [metal(BRONZE)], .12, name='fibula')
    b.box('torso', (-2, 19.8, -2.8), (4, 2, 1), [stamp('front', 0, 0, ['a......b', 'b......a', '.a.ba.b.', '..b..a..'], {'a': '#58b7c9', 'b': '#e0a63a'})], .12, name='collar')
    robe(b, [cloth(red, .14), low(rows('#5a1a14', -2, 0)), low(pat(GOLD, zig(3), -2, 0))], 11)
    b.box('torso', (-5, 19.5, -3), (10, 5, 6), [cloth(wool, .1), pat('#5d5a52', xhatch(5)), jag(4, 2, kind='rag'), clear('top', 3, 0, 7, 4), clear('front', 2.5, 1.5, 7.5, 9)], .3, name='chal')
    hair_style(b, 'braids')
    cap(b, [cloth(crm, .06), rows(red, -1, -.4)], 3, .6, 29.6)

    c = person('hereje_g', torso=[cloth(wool), pat(red, zig(3), 0, 2), rect('front', crm, 3.4, 0, 4.6, 3)], sleeve=[cloth(wool), rows(red, -1, 0)], fore=[cloth(crm), pat('#57493a', lambda x, y: (y + x // 3) % 4 == 0)], thigh=[cloth(brn)],
               shin=[fur('#5b4630', '#8f7650', 0), wraps, rows('#2f2116', -1, 0)])
    robe(c, [cloth(wool, .13), low(rows(red, -1.5, 0)), low(pat(crm, zig(3), -1.5, 0))], 7, False)
    belt(c, '#3a2718', BRONZE, 12, 2), hair_style(c, 'plain'), beard(c, 'long')
    c.box('torso', (-6, 20.6, -3), (12, 4, 7), [fur('#6f6a63', '#c9c3b8', 3), clear('top', 4, 0, 8, 4)], .3, name='lobo')
    cape(c, [fur('#5f5a54', '#a9a398', 5)], 10, 17)
    return a, b, c


# ================================================================ Nythros: los que guardan lo prohibido

EYE = ('..kkkk..', '.kwwwwk.', 'kwwiiwwk', 'kwippiwk', 'kwwiiwwk', '.kwwwwk.', '..kkkk..')


def nythros(name, robe_c, under, ice, ink, metal_c, iris):
    """Archivistas: tunica larga con renglones de escritura, venda sobre los ojos en ellas y el ojo abierto en el pecho."""
    # renglones escritos: rayitas de largo desparejo, una fila si y una no
    script = lambda c, lo, hi: (lambda v: v.put((v.Y % 2 == 0) & (v.Y >= lo) & (v.Y < hi) & (((v.X * 7 + v.Y * 5) % 11) > 3), rgb(c)) if v.face in SIDES else None)
    eye = {'k': ink, 'w': '#e6ecec', 'i': iris, 'p': '#0a0d12'}
    a = person(name + '_m', torso=[cloth(robe_c), stamp('front', 0, 3, EYE, eye, True)], sleeve=[cloth(robe_c), rows(ice, -.5, 0)], fore=[cloth(under), rows(ice, -3, -2.5)], thigh=[cloth(under)], shin=boots(ink))
    robe(a, [cloth(robe_c, .13), rect('front', under, 0, 0, 1.4, 99), low(rows(ice, -1, -.5)), low(script(ice, 1, 99))], 11)
    belt(a, ink, metal_c, 13, 1)
    a.box('torso', (2.6, 7.4, -3.4), (2, 4, 1), [leather('#4a3324'), rows(metal_c, 0, .5), rows('#d8ccb0', -.5, 0)], .1, (0, 0, -5), name='librito')
    cap(a, [cloth(robe_c, .08), opening(99, 1, 7, 2.2), rows(ice, 2, 2.3, 'front'), clear('bottom')], 8, .7, 24)
    cowl(a, [cloth(robe_c), rows(ice, -.5, 0), clear('top', 3, 0, 7, 4)], 4)
    beard(a, 'short')

    b = person(name + '_f', True, torso=[cloth(under), rect('front', robe_c, 2, 3, 6, 12)], sleeve=[cloth(under)], fore=[cloth(robe_c), rows(ice, -3, -2.5)], thigh=[cloth(under)], shin=boots(ink))
    robe(b, [cloth(robe_c, .14), low(script(ice, 2, 99)), low(rows(ice, -1, -.5))], 11)
    belt(b, ice, ink, 13, 1), hair_style(b, 'long')
    b.sym('fore', (4, 11.6, -2.4), (4, 6, 5), [cloth(robe_c, .14), rows(ice, -1, -.5), clear('bottom')], .35, name='manga')
    b.box('torso', (-5, 20, -3), (10, 4, 6), [cloth(robe_c, .1), rows(ice, -.5, 0), clear('top', 3, 0, 7, 4)], .22, name='esclavina')
    b.box('head', (-4, 30, -4), (8, 1, 8), metal(metal_c), .66, name='vincha')
    b.box('head', (-1.5, 30.2, -5.5), (3, 3, 1), [stamp(('front', 'back'), 0, 0, ('.kkkk.', 'kwiiwk', 'kippik', 'kippik', 'kwiiwk', '.kkkk.'), eye)], .05, name='tercer_ojo')
    cape(b, [cloth(robe_c, .14), script(ice, 4, 30), rows(ice, -1, -.5)], 10, 20)

    c = person(name + '_g', torso=[cloth(under), stamp('front', 0, 3, EYE, eye, True)], sleeve=[cloth(under), rows(ice, -.5, 0)], fore=[cloth(robe_c), rows(ice, -2.8, -2.3)], thigh=[cloth(ink, .1)], shin=boots(ink, metal_c))
    robe(c, [cloth(robe_c, .13), low(rows(ice, -1, -.5)), low(jag(8, 2))], 8, False)
    belt(c, ink, metal_c, 12, 2), hair_style(c, 'short'), beard(c, 'short')
    big = [''.join(ch * 2 for ch in r) for r in EYE for _ in (0, 1)]
    cape(c, [cloth(robe_c, .14), stamp('back', 0, 8, big, eye, True), rows(ice, -1, 0)])
    return a, b, c


def nythros_1():
    return nythros('nythros_1', '#1f3d4a', '#2a2f38', '#8fdbe6', '#12161d', SILVER, '#37b7c4')


def nythros_2():
    return nythros('nythros_2', '#2b2140', '#1c1926', '#b79af0', '#0f0c16', '#8d86a0', '#9a5cf0')


RACES = dict(pater_1='hhhh a e g', pater_2='hh a', filis='hhhh a e g', deiros_1='hhhh d g', deiros_2='hh dd g', luna='hhhh d g', meidris_1='hhhh a e g', meidris_2='hh a ee g', hereje='hhhh a e dd g', tempo='hhhh', nythros_1='hhhh d g', nythros_2='hh dd g')
ALL = [pater_1, pater_2, filis, deiros_1, deiros_2, luna, meidris_1, meidris_2, hereje, tempo, nythros_1, nythros_2]


def looks(kingdom):
    out, seen = [], {}
    for ch in RACES[kingdom].replace(' ', ''):
        k = seen[ch] = seen.get(ch, -1) + 1
        out.append(ch + str(k))
    return out
