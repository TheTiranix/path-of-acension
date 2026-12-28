"""Los niños de los reinos: nene (k) y nena (n). No son adultos achicados: piernas y torso cortos, la cabeza casi del mismo tamaño y los ojos grandes. 24 de alto contra 32.
La cabeza y lo que lleva puesto se arman a la altura de un adulto (asi sirven los peinados de people.py) y al final se bajan (settle)."""
from people import *

DOWN = 8
HEAD = {'head', 'horns', 'ears', 'halo', 'lids'}


def kidface(girl):
    @look
    def f(k):
        s = k['skin']
        c = {'b': mul(k['hair'], .85), 'w': rgb(k['white']), 'i': rgb(k['eye']), 'p': mul(k['eye'], .35), 's': mul(s, .84), 'd': mul(s, .72), 'l': k['lip'], 'm': mul(k['lip'], .7),
             'r': mixc(s, '#e0685a', .34), 'k': mul(k['hair'], .5), 'f': mixc(s, '#a8603c', .4)}
        lash = '..kkkk....kkkk..' if girl else '..bbb......bbb..'
        art = ['................'] * 7 + [lash, '..wipw....wpiw..' if girl else '................', '..wipw....wpiw..', '..wiiw....wiiw..' if girl else '..wiiw....wiiw..', '...ss..dd..ss...',
                                         '.rrr........rrr.', '.rr..mllllm..rr.' if girl else '.rr...mmmm...rr.', '......ssss......', '................']
        ears = [stamp('right', -9, 8, ['.sds', 'shsd', 'sshd', '.ss.'], dict(c, h=mul(s, 1.08))), stamp('left', 4, 8, ['sds.', 'dshs', 'dhss', '.ss.'], dict(c, h=mul(s, 1.08)))]
        return skin(k) + [stamp('front', 0, 0, art, c)] + ears
    return f


@look
def kidlid(k):
    s = k['skin']
    return [cloth(mul(s, .93), 0, 0, 0), stamp('front', 0, 0, ['ssss', 'ssss', 'ssss', 'dkkd'], {'s': mul(s, .93), 'd': mul(s, .7), 'k': mixc(mul(s, .45), '#1d1512', .5)})]


@look
def kidhand(k):
    return [lambda v: v.put(v.Y >= v.H - 3, rgb(k['skin'])) if v.face in SIDES else v.put(True, mul(k['skin'], .85)) if v.face == 'bottom' else None]


def kid(name, girl, torso, sleeve, fore=None, thigh=None, shin=None, hair='plain'):
    m = Model(name)
    m.box('head', (-4, 24, -4), (8, 8, 8), kidface(girl), name='cabeza')
    m.sym('lids', (1, 26, -4), (2, 2, 1), kidlid, .03, name='parpado')
    m.box('torso', (-3, 8, -1.5), (6, 8, 3), torso, name='torso')
    m.sym('arm', (3, 12, -1.5), (3, 4, 3), sleeve, name='brazo')
    m.sym('fore', (3, 8, -1.5), (3, 4, 3), (list(fore) + [kidhand]) if fore else skin, -.02, name='antebrazo')
    m.sym('leg', (0, 4, -1.5), (3, 4, 3), thigh or skin, -.01, name='muslo')
    m.sym('shin', (0, 0, -1.5), (3, 4, 3), shin or skin, name='pierna')
    ear = look(lambda k: [cloth(k['skin'], 0, .1, .01), rect('front', mul(k['skin'], .76), .5, .5, -.5, -.5)])
    m.sym('horns', (2, 31, -2.5), (2, 2, 2), cloth('#3a2a2c', 0, -.5), -.2, (-8, 0, -14), name='cuerno')
    m.sym('ears', (4, 27.2, -1), (3, 2, 1), ear, -.05, (0, -28, 22), (4, 28, -.5), name='oreja')
    aura = [cloth('#ffe27a', 0, 0, .05), rows('#fff6cf', 0, .5)]
    for i in range(8):
        m.box('halo', (-1.4, 35, -3.7), (3, 1, 1), aura, -.15, (0, i * 45, 0), (0, 35.5, 0), name='halo%d' % i, uv=None if i == 0 else m.cubes[-i])
    for i, (ln, ang, y) in enumerate(((9, -58, 14), (8, -80, 13.4), (6, -106, 12.6))):
        m.sym('wing', (1, y - ln, 1.8 + i * .28), (3, ln, 1), [feathers('#fbf8ee', '#d9d3bf', 5), jag(4, 2)], -.2, (0, 0, -ang), (1.5, y, 2.2), name='ala%d' % i)
    t = cloth('#7a1f22', 0, 0)
    m.box('tail', (-.5, 6, 1.5), (1, 1, 4), t, .05, (28, 0, 0), (0, 8.2, 1.5), name='cola1')
    m.box('tail2', (-.5, 4.6, 4.6), (1, 1, 4), t, -.05, (14, 0, 0), (0, 6.6, 4.6), name='cola2')
    m.box('tail3', (-1.5, 4.4, 8), (3, 3, 1), [t, clear('front', 0, 0, .5, .5), clear('front', 2.5, 0, 3, .5)], -.1, (-22, 0, 45), (0, 5.6, 8), name='punta_cola')
    m.meta['girl'] = girl
    if hair:
        hair_style(m, hair)
    return m


def skirt(m, layers, n=5, inflate=.32):
    m.sym('robe', (-.2, 8 - n, -2), (3, n, 4), layers, inflate, name='falda')


def sash(m, layers, y=8, h=2, inflate=.34):
    m.box('torso', (-3, y, -1.5), (6, h, 3), layers, inflate, name='faja')


def shawl(m, layers, h=3):
    m.box('torso', (-4, 16 - h, -2), (8, h, 4), layers + [clear('top', 2, 0, 6, 3)], .22, name='esclavina')


def cloak(m, layers, w=7, ln=11):
    m.box('cape', (-w / 2, 16 - ln, 2), (w, ln, 1), layers, 0, name='capa')


def tails(m, ribbon, side=True):
    """Dos colitas, o una trenza atras."""
    if side:
        m.sym('head', (4, 23.5, .5), (2, 6, 2), hairj(3), .1, (0, 0, 14), (4.5, 29.5, 1.5), name='colita')
        m.sym('head', (4, 28.8, .5), (2, 1, 2), cloth(ribbon, 0), .3, (0, 0, 14), (4.5, 29.5, 1.5), name='moño')
    else:
        m.box('head', (-1, 21, 4.4), (2, 8, 2), [hairs, lambda v: v.light(np.where(v.Y % 4 == 0, .62, 1.05)) if v.face in SIDES else None], .1, (6, 0, 0), name='trenza')
        m.box('head', (-1, 21.4, 4.4), (2, 1, 2), cloth(ribbon, 0), .32, (6, 0, 0), (0, 25, 5.4), name='moño')


def settle(m):
    """La cabeza a su lugar, y las articulaciones de un chico."""
    for c in m.cubes:
        if c['bone'] in HEAD:
            c['frm'] = (c['frm'][0], c['frm'][1] - DOWN, c['frm'][2])
            c['origin'] = (c['origin'][0], c['origin'][1] - DOWN, c['origin'][2])
    for b in HEAD:
        p, o = m.bones[b]
        m.bones[b] = [p, (o[0], o[1] - DOWN, o[2])]
    for b, o in dict(torso=(0, 8, 0), arm=(4, 15, 0), fore=(4.5, 12, 0), hand=(4.5, 9, 0), leg=(1.5, 8, 0), shin=(1.5, 4, 0), robe=(1.5, 8, 0), cape=(0, 15.5, 2), wing=(1.2, 14, 1.9),
                     tail=(0, 8.4, 1.5), tail2=(0, 6.8, 4.4), tail3=(0, 5.4, 7.6)).items():
        for n, x in ((b, o[0]),) if b in m.bones else ((b + '_r', o[0]), (b + '_l', -o[0])):
            m.bones[n] = [m.bones[n][0], (x, o[1], o[2])]
    return m


# ---------------------------------------------------------------- la ropa de cada reino, en version chica

def pater_1():
    blue, red, cream = '#2f55a8', '#8d3528', '#e9e2d0'
    a = kid('pater_1_k', False, [cloth(blue), rect('front', cream, 2, 0, 4, 2)], [cloth(blue), rows(GOLD, -.5, 0)], [cloth(cream)], [cloth('#4a4038')], boots(LEATHER, '#8a6038'), 'short')
    sash(a, [cloth(LEATHER, 0), stamp('front', 0, 0, ['gg', 'gg'], {'g': GOLD}, True)], 8, 1), skirt(a, [cloth(blue), rows(GOLD, -1, -.5)], 3)
    shawl(a, [cloth(red), rows(GOLD, -.5, 0), jag(8, 1, kind='dag')], 2)
    a.box('torso', (-2, 13.5, 1.6), (4, 3, 2), cloth(red, .1), 0, (14, 0, 0), name='capucha_caida')
    b = kid('pater_1_n', True, [cloth(red), rect('front', cream, 2, 0, 4, 5)], [cloth(cream)], [cloth(cream), rows(red, 0, .5)], [cloth(cream)], boots('#4b3527'), 'braids')
    skirt(b, [cloth(red, .12), rows(GOLD, -1, -.5)], 6)
    b.sym('robe', (-.2, 3, -2.5), (2, 5, 1), [cloth(cream, .1), rows('#c9bda2', -.5, 0)], .1, name='delantal')
    cap(b, [cloth(cream, .08), opening(), clear('bottom')], 5, .55, 27.6)
    return a, b


def pater_2():
    iv, sky = '#f2eee2', '#6aa5dc'
    trim = [rows(GOLD, -1.5, 0), pat('#8a5f16', lambda x, y: x % 4 < 2, -1, -.5)]
    band = pat(sky, lambda x, y: np.abs(x * 1.2 - y * .8) < 3, 0, 99, 'front')
    a = kid('pater_2_k', False, [cloth(iv, .1), band, rows(GOLD, 0, .5)], [cloth(iv), rows(GOLD, -.5, 0)], None, [cloth(iv)], [skin, sandal()], 'short')
    sash(a, cloth(GOLD, 0), 8.5, 1), skirt(a, [cloth(iv, .14)] + trim, 4), laurel(a, '#5f9a42')
    b = kid('pater_2_n', True, [cloth(iv, .1), rows(sky, 0, 1)], [cloth(iv), rows(GOLD, -.5, 0)], None, [cloth(iv)], [skin, sandal()], None)
    sash(b, [cloth(sky, 0), rows(GOLD, 0, .5)], 9, 1), skirt(b, [cloth(iv, .16)] + trim, 6), hair_top(b, 5), tails(b, sky, False)
    b.box('head', (-4, 30, -4), (8, 1, 8), [metal(GOLD), clear('back')], .62, name='diadema')
    return a, b


def filis():
    ind, pink, cr = '#33456f', '#e59ab0', '#efe8d8'

    def collar(c):
        return [pat(cr, lambda x, y: np.abs(x - 5.5) < 4 - y * .6, 0, 4, 'front'), pat(c, lambda x, y: np.abs(np.abs(x - 5.5) - (4.4 - y * .6)) < .9, 0, 4, 'front')]

    def sleeves(m, layers):
        m.sym('fore', (3, 7.4, -1.5), (3, 5, 4), layers + [clear('bottom')], .24, name='manga_kimono')
    wave = pat('#6f86b8', lambda x, y: (np.hypot(x % 8 - 3.5, y % 5 - 5) // 1.3 % 2 == 0), -3, 0)
    a = kid('filis_k', False, [cloth(ind)] + collar('#1d2947'), [cloth(ind)], [cloth(cr)], [cloth('#4a4f5c')], [skin, rows('#8a6a3a', -.5, 0)], 'topknot')
    sash(a, [cloth('#7b2f2b', 0), rows(GOLD, .5, 1)]), skirt(a, [cloth('#4a4f5c', .16), pat('#373b46', lambda x, y: x % 4 == 0)], 5), sleeves(a, [cloth(ind, .12), wave])
    b = kid('filis_n', True, [cloth(pink)] + collar('#b8455f'), [cloth(pink)], [cloth(cr)], [cloth(pink)], [cloth(cr), rows('#8a3a2a', -.5, 0)], None)
    blossom = lambda v: [stamp(SIDES, int(x), int(y), ['.w.', 'wrw', '.w.'], {'w': '#fff4f2', 'r': '#c23b58'})(v) for x, y in zip(v.rng.integers(0, max(1, v.W - 2), 3), v.rng.integers(0, max(1, v.H - 2), 3))] and None
    sash(b, [cloth('#d9a93a', 0), rows('#b8455f', .7, 1.3)], 8.5, 2), skirt(b, [cloth(pink, .1), blossom, rows('#b8455f', -1, 0)], 7), sleeves(b, [cloth(pink, .12), blossom, rows('#b8455f', -.5, 0)])
    b.box('torso', (-2, 8.5, 1.8), (4, 3, 2), [cloth('#d9a93a', .1), rect('back', '#b8455f', 1.5, 0, 2.5, 5)], .1, name='moño_obi')
    hair_top(b, 5)
    b.sym('head', (1.6, 31.4, 0), (3, 3, 3), hairs, 0, name='rodete')
    b.sym('head', (1.6, 31.6, 0), (3, 1, 3), cloth('#b8455f', 0), .25, name='cinta')
    return a, b


def deiros_1():
    cot, ter, jade, sun = '#efe5cd', '#bf5328', '#2fae86', '#e8b13a'
    steps = lambda c, a, b: pat(c, lambda x, y: np.abs(x % 6 - 2.5) < 1 + y, a, b)

    def beads(m):
        shawl(m, [cloth(jade, 0), pat('#8fe3c4', lambda x, y: (x + y) % 3 == 0), pat(ter, lambda x, y: y == 2)], 1)
    a = kid('deiros_1_k', False, [cloth(cot), steps(ter, -3, -1)], [cloth(cot), rows(ter, -.5, 0)], [skin, rows(sun, 1, 2)], [skin, rows(cot, 0, 2)], [skin, sandal()], 'topknot')
    sash(a, [cloth(ter, 0), rows(sun, .5, 1)]), beads(a)
    a.box('torso', (-1.5, 3.5, -2.4), (3, 5, 1), [cloth(cot, .08), steps(ter, -2, -.5), rows(jade, -.5, 0)], .1, name='pano')
    a.box('torso', (-1.5, 3.5, 1.4), (3, 5, 1), [cloth(cot, .08), steps(ter, -2, -.5), rows(jade, -.5, 0)], .1, name='pano_atras')
    a.box('head', (-1, 32, -3.8), (2, 4, 1), [feathers('#1f9e5c', '#12613a', 5)], .02, (-14, 0, 12), (0, 32, -3.8), name='pluma')
    b = kid('deiros_1_n', True, [cloth(cot)], [cloth(cot), rows(ter, -1, -.5)], [skin, rows(jade, 1, 2)], [cloth(ter)], [skin, sandal()], 'braids')
    b.box('torso', (-4, 9, -2), (8, 6, 4), [cloth(cot, .1), steps(ter, -2, 0), rows(jade, -2.6, -2), rows(sun, 1, 1.5), clear('bottom')], -.1, name='huipil')
    skirt(b, [cloth(ter, .12), rows(sun, -1.5, -1)], 6), beads(b)
    b.box('head', (-3, 31.4, -5.2), (2, 2, 1), [cloth('#e04f7a', 0), stamp('front', 1, 1, ['yy', 'yy'], {'y': '#fff2b8'})], .12, name='flor')
    return a, b


def deiros_2():
    blk, crim, emb = '#28222a', '#7f1622', '#ff8a2a'
    a = kid('deiros_2_k', False, [cloth(blk), rect('front', crim, 2, 0, 4, 8)], [cloth(blk)], [cloth(crim), rows(emb, 0, .5)], [cloth(blk)], boots('#3a2620'))
    sash(a, [cloth('#5a3a24', 0)], 8.5, 1), skirt(a, [cloth(blk, .14), rows(emb, -1, -.5), jag(6, 2, kind='rag')], 5), shawl(a, [cloth(crim), rows(emb, -.5, 0), jag(6, 2)], 2)
    b = kid('deiros_2_n', True, [cloth(crim), rect('front', blk, 1.5, 3, 4.5, 8)], [cloth(blk), rows(emb, -.5, 0)], [cloth(blk)], [cloth(blk)], boots(blk), None)
    sash(b, [cloth(blk, 0), rows(emb, .5, 1)], 8.5, 1), skirt(b, [cloth(crim, .15), rows(blk, -1.5, 0), rows(emb, -1.8, -1.5), jag(6, 2)], 6), hair_top(b, 5), tails(b, emb)
    return a, b


def luna(name='luna', night='#2f2560', teal='#1f8a8c', sand='#e0cb98', pur='#6b3fa0'):
    star = lambda v: v.put(v.rng.random((v.H, v.W)) < .05, rgb('#e9e2ff')) if v.face in SIDES else None
    a = kid(name + '_k', False, [cloth(sand), rect('front', teal, 2.5, 0, 3.5, 8)], [cloth(sand)], [cloth(sand), rows(teal, 0, 1)], [cloth(pur, .14)], [cloth(pur, .14), rows('#7a4a26', -1.5, 0)])
    sash(a, [cloth(pur, 0), pat(GOLD, lambda x, y: (x + y * 2) % 8 == 0)]), skirt(a, [cloth(sand, .13), rows(teal, -1, 0)], 4)
    cap(a, [cloth(teal, 0), pat(GOLD, zig(3), -1.5, 0), clear('bottom')], 3, .62, 30)
    b = kid(name + '_n', True, [cloth(pur), star], [cloth(pur), star], [cloth(pur), rows(GOLD, 0, .5)], [cloth(night)], [cloth(night), rows(GOLD, -1, -.5)], None)
    sash(b, cloth(GOLD, 0), 9, 1), skirt(b, [cloth(pur, .14), star, rows(GOLD, -1, -.5)], 6), hair_top(b, 5), tails(b, teal, False)
    b.box('head', (-4, 30, -4), (8, 1, 8), metal(GOLD), .64, name='vincha')
    b.box('head', (-1, 30, -5.4), (2, 2, 1), [stamp(('front', 'back'), 0, 0, ['.gg.', 'gg..', 'gg..', '.gg.'], {'g': '#ffe9a6'})], .1, name='luna')
    return a, b


def tempo():
    return luna('tempo', '#3b2c1e', '#8a5a22', '#d8c8a0', '#6f6a5c')


def meidris_1():
    grn, brn, crm, rust = '#47713a', '#6d4a2c', '#e3d6b8', '#9a4a26'
    tartan = plaid(grn, '#25421f', '#e0b84a')
    a = kid('meidris_1_k', False, [cloth(rust)], [cloth(rust), rows(GOLD, -.5, 0)], None, [tartan], [tartan, rows(brn, -1.5, 0)])
    sash(a, [cloth(brn, 0), stamp('front', 0, 0, ['gg', 'gg'], {'g': BRONZE}, True)], 8, 1), skirt(a, [cloth(rust), rows(GOLD, -.7, -.2)], 3), shawl(a, [tartan, jag(6, 1, kind='rag')], 3)
    b = kid('meidris_1_n', True, [cloth(grn), rect('front', crm, 2, 0, 4, 2)], [cloth(crm)], [cloth(crm)], [cloth(crm)], boots(brn), 'braids')
    sash(b, cloth(brn, 0), 9, 1), skirt(b, [cloth(grn, .14), rows('#2b4a22', -1.5, 0), pat(GOLD, zig(3), -1.5, 0)], 6)
    b.box('head', (-4, 30, -4), (8, 2, 8), [cloth('#3f6b30', 0), pat('#7fb35a', lambda x, y: (x * 3 + y) % 5 < 2), pat('#f2e9f5', dots(6, 1)), pat('#e2607f', lambda x, y: (x % 6 == 4) & (y % 3 == 1)), jag(4, 1), clear('top')], .74, name='corona_flores')
    return a, b


def meidris_2():
    leaf, teal, ivo, deep = '#5da04c', '#2f8f86', '#edf0dc', '#2f5f3c'
    leaves = lambda c: [scales(c, .62, 6), jag(6, 2)]
    a = kid('meidris_2_k', False, [cloth(ivo), rect('front', deep, 2, 0, 4, 8)], [cloth(ivo)], [cloth(deep)], [cloth('#5b6a4a')], boots('#5a4630', GOLD), 'short')
    sash(a, cloth(deep, 0), 8.5, 1), skirt(a, [cloth(ivo, .14), rows(leaf, -1, 0), jag(6, 2)], 4), shawl(a, leaves(leaf), 3)
    b = kid('meidris_2_n', True, [cloth(teal), rect('front', ivo, 2, 0, 4, 3)], [cloth(ivo), rows(GOLD, -.5, 0)], [cloth(ivo)], [cloth(teal)], [cloth(ivo), rows(GOLD, -1, -.5)], None)
    sash(b, metal(GOLD), 9, 1), skirt(b, [cloth(teal, .16), rows(GOLD, -1, -.6), jag(8, 1, kind='dag')], 6), hair_top(b, 5), tails(b, leaf, False)
    b.box('head', (-4, 30.2, -4), (8, 2, 8), [cloth(leaf, 0), pat('#9bd07a', lambda x, y: (x + y) % 4 == 0), pat('#ffffff', dots(8, 1)), jag(4, 1), clear('top')], .72, name='corona_hojas')
    return a, b


def hereje():
    wool, blu, red, brn, crm = '#7a766c', '#3f5a78', '#8f2c23', '#4f3825', '#ddd2ba'
    a = kid('hereje_k', False, [cloth(blu), pat(red, zig(3), 0, 1.5)], [cloth(blu), rows(red, -.5, 0)], [cloth(blu)], [cloth(brn)], [cloth('#a1937a'), pat('#57493a', lambda x, y: (y + x // 3) % 4 == 0), rows(brn, -1, 0)])
    sash(a, cloth('#3a2718', 0), 8, 1), skirt(a, [cloth(blu), rows(red, -1, 0)], 3), shawl(a, [fur('#6b5136', '#b89c74', 2)], 2)
    cap(a, [cloth(wool, 0)], 2, .66, 31), a.box('head', (-4, 29.4, -4), (8, 2, 8), fur('#6b5136', '#b89c74', 1), .9, name='gorro_piel')
    b = kid('hereje_n', True, [cloth(crm)], [cloth(crm)], [cloth(crm), rows(red, 0, .5)], [cloth(crm)], boots(brn), None)
    b.box('torso', (-3, 8, -1.5), (6, 6, 3), [cloth(red), rows(GOLD, 0, .5), clear(('right', 'left'), 0, 0, 9, 2)], .3, name='delantal')
    skirt(b, [cloth(red, .14), rows('#5a1a14', -1.5, 0), pat(GOLD, zig(3), -1.5, 0)], 6), hair_top(b, 5), tails(b, red)
    return a, b


def nythros(name, robe_c, under, ice, ink, metal_c, iris):
    eye = {'k': ink, 'w': '#e6ecec', 'i': iris, 'p': '#0a0d12'}
    small = ('.kkkk.', 'kwiiwk', 'kippik', 'kwiiwk', '.kkkk.')
    a = kid(name + '_k', False, [cloth(robe_c), stamp('front', 0, 3, small, eye, True)], [cloth(robe_c), rows(ice, -.5, 0)], [cloth(under)], [cloth(under)], boots(ink), 'short')
    sash(a, cloth(ink, 0), 8, 1), skirt(a, [cloth(robe_c, .13), rows(ice, -1, -.5)], 5), shawl(a, [cloth(under), rows(ice, -.5, 0)], 2)
    b = kid(name + '_n', True, [cloth(under), rect('front', robe_c, 1.5, 2, 4.5, 8)], [cloth(under)], [cloth(robe_c), rows(ice, 0, .5)], [cloth(under)], boots(ink), None)
    sash(b, cloth(ice, 0), 9, 1), skirt(b, [cloth(robe_c, .14), rows(ice, -1, -.5)], 6), hair_top(b, 5), tails(b, ice)
    b.box('head', (-4, 30, -4), (8, 1, 8), metal(metal_c), .64, name='vincha')
    return a, b


def nythros_1():
    return nythros('nythros_1', '#1f3d4a', '#2a2f38', '#8fdbe6', '#12161d', SILVER, '#37b7c4')


def nythros_2():
    return nythros('nythros_2', '#2b2140', '#1c1926', '#b79af0', '#0f0c16', '#8d86a0', '#9a5cf0')


KIDS = dict(pater_1=pater_1, pater_2=pater_2, filis=filis, deiros_1=deiros_1, deiros_2=deiros_2, luna=luna, meidris_1=meidris_1, meidris_2=meidris_2, hereje=hereje, tempo=tempo,
            nythros_1=nythros_1, nythros_2=nythros_2)
