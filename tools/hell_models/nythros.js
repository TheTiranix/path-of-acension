/* Nythros, armado adentro de Blockbench. Rasgos de la referencia (referencias_jefes/nythros.webp): encapuchado sin cara, tunica muy oscura, alas de murcielago rotas y una espada curva
   de plata. A pedido: es una sombra entera (sin armadura), con un baston en la otra mano y un par de cada ojo del End, cerrados hasta la segunda etapa (huesos ojo_N, ver GodGeoRenderer). */
(() => {
  const T = globalThis.taller, R = T.paletas, hex = s => s.split(' ').map(h => [1, 3, 5].map(i => parseInt(h.slice(i, i + 2), 16))), antes = {...R};
  Object.assign(R, Object.fromEntries(Object.entries({
    sombra: '#000000 #010103 #030308 #06060e #0b0a17 #13112a #221d3e', lona: '#010102 #030307 #06070d #0b0c16 #121322 #1e1f34 #30305a', pelo: '#000001 #02020a #05040c #0a0814 #120e22 #1e1838 #322858', acero: '#0a0f16 #1c2632 #384656 #617486 #94a9ba #cbdae3 #ffffff',
    negro: '#010002 #06040a #0d0914 #181024 #281b3a #40305c #6a5290', violeta: '#12002a #320a62 #6416aa #a02cea #d05cff #f0a4ff #ffeaff'
  }).map(([k, v]) => [k, hex(v)])));
  const M = T.modelo('god_nythros'), J = T.jirones; globalThis.nyt = M; const s2 = [1, -1];
  const lado = (n, padre, x, y, z, rot) => { M.hueso(n + '_der', padre, [x, y, z], rot); M.hueso(n + '_izq', padre.replace('_der', '_izq'), [-x, y, z], rot && [rot[0], -rot[1], -rot[2]]); return [n + '_der', n + '_izq']; };
  M.hueso('raiz', null, [0, 0, 0]); M.hueso('cadera', 'raiz', [0, 76, 0]); M.hueso('torso', 'cadera', [0, 82, 0]); M.hueso('pecho', 'torso', [0, 98, 0]); M.hueso('cabeza', 'pecho', [0, 119, 0]);
  /* paño que cae en pliegues y termina en jirones */
  const pano = (n, tono, roto = .3) => (x, y, w, h, f) => { const j = J(n, 5, roto, 'lona', tono)(x, y, w, h, f); if (!j) return j; const p = (x + (y >> 4)) % 7; return p === 0 ? R.lona[Math.max(0, Math.round(tono) - 2)] : p === 3 && y < h * .8 ? R.lona[Math.min(6, Math.round(tono) + 1)] : j; };

  /* ---- la tunica: un nucleo de sombra y dos capas de paños alrededor */
  M.caja('nucleo_a', 'cadera', 0, 40, 0, 22, 44, 16, 'sombra', {base: 1.4}); M.caja('nucleo_b', 'cadera', 0, 14, 0, 26, 30, 19, 'sombra', {base: 1});
  const falda = [['frente', 0, -1], ['atras', 0, 1], ['der', 1, 0], ['izq', -1, 0]]; for (const [n, x, z] of falda) { M.hueso('tunica_' + n, 'cadera', [x * 12, 80, z * 8]); M.hueso('tunica_' + n + '2', 'tunica_' + n, [x * 15, 40, z * 12]); }
  const N = 14; for (let i = 0; i < N; i++) {
    const a = i / N * 360 + 12.86, r = a * Math.PI / 180, sx = Math.sin(r), cz = -Math.cos(r), n = Math.abs(cz) > .62 ? cz < 0 ? 'frente' : 'atras' : sx > 0 ? 'der' : 'izq', x = sx * 13, z = cz * 9, y0 = 82;
    M.caja('pano' + i, 'tunica_' + n, x, y0 - 44, z, 9, 45, 2, 'lona', {base: 3, rot: [-6, -a + 180, 0], piv: [x, y0, z], dibujo: {todas: pano(i % 5, 3 + i % 2 * .5, 0)}, llave: 'pa' + i % 5}); M.caja('ruedo' + i, 'tunica_' + n + '2', sx * 17, 2 + i % 3 * 3, cz * 13.4, 12, 40 - i % 3 * 3, 1.4, 'lona', {rot: [-8, -a + 180, 0], piv: [sx * 17, 40, cz * 13.4], dibujo: {todas: pano(i % 5 + 7, 2.6 + i % 2 * .5, .42)}, sin: ['up', 'down', 'east', 'west'], llave: 'ru' + i % 5});
  }
  M.caja('faja', 'cadera', 0, 77, 0, 25, 9, 17, 'pelo', {base: 3, ribete: {arriba: 1, abajo: 1, con: 'lona'}}); M.caja('nudo', 'cadera', 3, 75, -9.6, 7, 8, 3, 'pelo', {base: 4, rot: [0, 0, 12]}); for (const [x, l, g] of [[1, 34, 4], [6, 27, -7]]) M.caja('punta_faja' + x, 'tunica_frente', x, 78 - l, -11.4, 5, l, .8, 'pelo', {rot: [4, 0, g], piv: [x, 78, -11], dibujo: {todas: J(x, 3, .3, 'pelo', 3.8)}, sin: ['up', 'down', 'east', 'west']});

  /* ---- torso delgado, el paño cruzado y la esclavina */
  M.caja('panza', 'torso', 0, 82, 0, 21, 18, 13, 'lona', {base: 2.6, dibujo: {north: pano(3, 2.8, 0)}}); M.caja('pecho', 'pecho', 0, 97, 0, 30, 21, 16, 'lona', {base: 2.8, dibujo: {north: pano(4, 3, 0)}}); M.caja('hueco_pecho', 'pecho', 0, 98, -8.6, 9, 18, 1.2, 'sombra', {base: .6, rot: [0, 0, 0]});
  M.par('solapa', 'pecho', 6.4, 96, -9, 8, 22, 2.4, 'lona', {base: 3.6, rot: [-4, 10, 16], dibujo: {north: pano(5, 3.6, 0)}});
  const hombro = lado('esclavina', 'pecho', 12, 119, 0); for (const [i, y, w, d, x, rz] of [[0, 108, 15, 20, 15.5, -20], [1, 101, 13, 22, 21, -10]]) M.par('manto' + i, hombro, x, y, 0, w, 12, d, 'lona', {base: 3.4 - i * .3, rot: [0, 0, rz], dibujo: {todas: pano(8 + i, 3.4 - i * .3, 0)}});
  for (const [i, a, l] of [[0, -46, 26], [1, -16, 31], [2, 18, 33], [3, 50, 27]]) M.par('manto_paño' + i, hombro, 25, 112 - l, a / 5, 11, l, 1, 'lona', {rot: [a > 0 ? 6 : -6, a > 0 ? 180 - a : -a * .4 - 60, 0], piv: [24, 112, a / 5], dibujo: {todas: pano(10 + i, 3, .4)}, sin: ['up', 'down', 'east', 'west']});
  M.hueso('capa', 'pecho', [0, 118, 9]); M.hueso('capa_baja', 'capa', [0, 66, 13]); M.caja('capa', 'capa', 0, 66, 10, 36, 53, 1.2, 'lona', {rot: [-3, 0, 0], piv: [0, 118, 10], dibujo: {todas: pano(21, 2.6, 0)}}); M.caja('capa_baja', 'capa_baja', 0, 2, 13, 42, 65, 1.2, 'lona', {rot: [-6, 0, 0], piv: [0, 66, 13], dibujo: {todas: pano(22, 2.2, .5)}});

  /* ---- la capucha: afuera, tela; adentro, nada */
  M.caja('vacio', 'cabeza', 0, 118, 1, 13, 18, 12, 'sombra', {base: 0, dibujo: {todas: () => R.sombra[0]}}); M.caja('cap_atras', 'cabeza', 0, 115, 8, 17, 21, 6, 'lona', {base: 2.8, rot: [8, 0, 0], dibujo: {south: pano(31, 2.8, 0)}}); M.par('cap_lado', 'cabeza', 8.2, 115, .4, 3.4, 19, 17, 'lona', {base: 3, rot: [0, 3, 7], piv: [8.2, 115, 0], dibujo: {east: pano(32, 3, 0)}});
  M.par('cap_techo', 'cabeza', 3.6, 132.6, .8, 9, 3.6, 17, 'lona', {base: 3.4, rot: [4, 0, -34], piv: [3.6, 133, 0]}); M.par('cap_techo_b', 'cabeza', 2, 137, 2.6, 5, 3, 15, 'lona', {base: 3.6, rot: [8, 0, -22]}); M.caja('cap_filo', 'cabeza', 0, 139, 3.4, 2.6, 2.6, 15, 'lona', {base: 4, rot: [12, 0, 0]}); M.caja('cap_cola', 'cabeza', 0, 131, 13, 7, 8, 7, 'lona', {base: 3, rot: [-26, 0, 0]}); M.caja('cap_cola_b', 'cabeza', 0, 126, 17, 4, 8, 5, 'lona', {base: 2.6, rot: [-14, 0, 0]});
  /* el borde de la boca: un arco en punta que se adelanta arriba y tapa la frente */
  for (const [k, a, b, r] of [['1', [9.6, 115, -7], [8.8, 125, -9.4], 3.4], ['2', [8.8, 125, -9.4], [5.6, 133, -11], 3.6], ['3', [5.6, 133, -11], [0, 138.4, -11.6], 3.8]]) for (const s of s2) M.barra('cap_borde' + k + s, 'cabeza', [s * a[0], a[1], a[2]], [s * b[0], b[1], b[2]], r, 4.4, 'lona', {mas: 1.6, base: 4.6, llave: 'cap_borde' + k, espejo: s < 0});
  M.par('cap_ceja', 'cabeza', 3.8, 131, -8.4, 8, 5, 3, 'lona', {base: 2, rot: [14, 6, -36]}); M.caja('cuello', 'pecho', 0, 112, -1, 21, 8, 18, 'lona', {base: 3.2, dibujo: {todas: pano(33, 3.2, 0)}}); M.caja('cuello_frente', 'pecho', 0, 108, -8, 14, 10, 4, 'lona', {base: 3.6, rot: [-16, 0, 0]});

  /* ---- brazos: mangas anchas que terminan rotas, y manos que son garras de sombra */
  const brazo = lado('brazo', 'pecho', 18, 114, 0, [0, 0, 8]), ante = lado('antebrazo', 'brazo_der', 20, 90, 0, [22, 0, -6]), mano = lado('mano', 'antebrazo_der', 20, 62, 0);
  M.par('manga_a', brazo, 20, 88, 0, 11, 28, 12, 'lona', {base: 3, dibujo: {todas: pano(41, 3, 0)}}); M.par('manga_b', ante, 20, 70, .6, 12, 22, 14, 'lona', {base: 3.2, dibujo: {todas: pano(42, 3.2, 0)}}); M.par('manga_boca', ante, 20, 63, 1.4, 15, 9, 18, 'lona', {base: 3.6, dibujo: {todas: pano(43, 3.6, 0), down: () => R.sombra[0]}});
  for (const [i, z, x, ry, l] of [[0, 9.6, 20, 180, 30], [1, 4, 27, -90, 22], [2, 4, 13, 90, 24]]) M.par('manga_jiron' + i, ante, x, 66 - l, z, i ? 14 : 13, l, .8, 'lona', {rot: [i ? 0 : -8, ry, 0], piv: [x, 66, z], dibujo: {todas: pano(44 + i, 2.8, .6)}, sin: ['up', 'down', 'east', 'west']});
  M.par('muneca', mano, 20, 57, 0, 5, 9, 6, 'sombra', {base: 3}); M.par('palma', mano, 20, 51, 0, 6, 8, 7.4, 'sombra', {base: 4}); for (let i = 0; i < 4; i++) { const z = -2.8 + i * 1.9; M.par('dedo' + i, mano, 21.6, 48.6, z, 3.4, 3, 1.6, 'sombra', {base: 5, llave: 'dedo'}); M.par('dedo_b' + i, mano, 17.6, 49, z, 2, 5.6, 1.6, 'sombra', {base: 4.4, llave: 'dedo_b'}); }

  /* ---- alas de murcielago: brazo, muñeca y cinco dedos con la membrana comida */
  const membrana = (n, tono) => (x, y, w, h, f) => {
    if (f !== 'north' && f !== 'south') return undefined; const u = x / w, fin = h * (.72 + .26 * Math.abs(u - .5) * 2) - T.azar(x >> 1, n, 3) * h * .16, agujero = (cx, cy, r) => Math.hypot((x - cx * w) * 1.1, (y - cy * h) * .7) < r + T.azar(x, y >> 1, n) * 2.2;
    if (y > fin) return null; if (agujero(.35 + n % 3 * .15, .62, w * .16) || agujero(.7 - n % 2 * .3, .42, w * .1) || agujero(.55, .8, w * .14)) return null;
    const vena = Math.abs(((x * 1.6 + y * .4 + n * 5) % 11) - 5) < .7; return vena ? R.pelo[3] : R.pelo[Math.max(0, Math.min(6, Math.round(3.4 - y / h * 1.6 + (x < 2 ? 1 : 0) + (y > fin - 3 ? 1.6 : 0))))];
  };
  /* cuña: angosta donde nace del nudillo. colgante: cuelga del hueso, que sube tanto (sube) hacia afuera */
  const cuna = n => (x, y, w, h, f) => Math.abs(x + .5 - w / 2) > w * (.1 + .5 * y / h) ? null : membrana(n)(x, y, w, h, f), colgante = (n, sube) => (x, y, w, h, f) => y < sube * (f === 'north' ? x / w : 1 - x / w) - 1 ? null : membrana(n)(x, y, w, h, f);
  for (const s of s2) {
    const l = s > 0 ? '_der' : '_izq', P = [[9, 112, 10], [40, 138, 17], [74, 160, 21]].map(p => [s * p[0], p[1], p[2]]); M.hueso('ala1' + l, 'pecho', P[0]); M.hueso('ala2' + l, 'ala1' + l, P[1]); M.hueso('ala3' + l, 'ala2' + l, P[2]);
    M.barra('hueso_a' + l, 'ala1' + l, P[0], P[1], 7, 7, 'sombra', {mas: 4, base: 4, llave: 'hueso_a', espejo: s < 0}); M.barra('hueso_b' + l, 'ala2' + l, P[1], P[2], 5.4, 5.4, 'sombra', {mas: 4, base: 4.2, llave: 'hueso_b', espejo: s < 0}); M.caja('codo' + l, 'ala2' + l, P[1][0], P[1][1] - 4, P[1][2], 9, 9, 8, 'sombra', {base: 4.6, rot: [0, 0, 45], llave: 'codo'}); M.barra('espolon' + l, 'ala3' + l, P[2], [s * 80, 178, 14], 3.4, 3.4, 'negro', {base: 4.6, llave: 'espolon'});
    M.caja('mem0' + l, 'ala1' + l, s * 24.5, 46, 14, 34, 92, .8, 'pelo', {rot: [4, 0, 0], piv: [s * 24.5, 138, 14], dibujo: {todas: colgante(1, 27)}, sin: ['up', 'down', 'east', 'west'], llave: 'mem0', espejo: s < 0}); M.caja('mem1' + l, 'ala2' + l, s * 57, 56, 18, 38, 104, .8, 'pelo', {rot: [4, 0, 0], piv: [s * 57, 160, 18], dibujo: {todas: colgante(2, 23)}, sin: ['up', 'down', 'east', 'west'], llave: 'mem1', espejo: s < 0});
    [[-4, 112], [16, 122], [38, 118], [62, 104], [88, 84]].forEach(([g, largo], i) => {
      const h = 'dedo_ala' + i + l; M.hueso(h, 'ala3' + l, P[2]); const r = g * Math.PI / 180, d = [s * Math.sin(r), -Math.cos(r)], punta = [P[2][0] + d[0] * largo, P[2][1] + d[1] * largo, P[2][2] + 3 + i]; M.barra('falange' + i + l, h, P[2], punta, 3.6 - i * .2, 3.6 - i * .2, 'sombra', {base: 4.4, llave: 'falange' + i, espejo: s < 0});
      if (i < 4) M.caja('mem' + (i + 2) + l, h, P[2][0] + s * largo * .06, P[2][1] - largo * .94, P[2][2] + 2 + i, largo * .46, largo * .94, .8, 'pelo', {rot: [2, 0, s * (g + 11)], piv: [P[2][0], P[2][1], P[2][2] + 2 + i], dibujo: {todas: cuna(i + 3)}, sin: ['up', 'down', 'east', 'west'], llave: 'mem' + (i + 2), espejo: s < 0});
    });
  }

  /* ---- el baston (mano derecha): madera negra retorcida, una garra que agarra una perla del End */
  M.hueso('baston', 'mano_der', [20, 51, 0], [-22, 0, 0]); const bx = 20; for (const [i, y, g, r] of [[0, 6, 4, 3], [1, 30, -5, -2], [2, 50, 4, 2], [3, 68, -3, -3]]) M.caja('vara' + i, 'baston', bx, y, 0, 3.8, 30, 3.8, 'negro', {base: 3.6, rot: [g * .5, i * 20, g * .6 + r * .2], llave: 'vara' + i, dibujo: {todas: (x, y2) => (x + y2) % 9 === 0 ? R.negro[5] : undefined}});
  M.caja('regaton', 'baston', bx, 0, 0, 2.6, 10, 2.6, 'acero', {base: 3.6}); for (const y of [30, 66]) M.caja('aro_vara' + y, 'baston', bx, y, 0, 6, 3, 6, 'acero', {base: 3.4, llave: 'aro_vara'}); M.hueso('perla', 'baston', [bx, 112, 0]);
  for (let i = 0; i < 4; i++) { const a = i * Math.PI / 2 + .4, c = Math.cos(a), z = Math.sin(a); M.tubo('garra_b' + i, 'baston', [[bx, 94, 0], [bx + c * 9, 101, z * 9], [bx + c * 11, 113, z * 11], [bx + c * 4, 126, z * 4]], 5, 4, 1.6, 'negro', {base: 4.2, llave: 'garra_b'}); }
  for (const [i, rot] of [[0, [0, 0, 0]], [1, [45, 45, 0]]]) M.caja('perla' + i, 'perla', bx, 106.6, 0, 10.6, 10.6, 10.6, 'violeta', {base: 3.6, brilla: 1, rot, dibujo: {todas: (x, y, w, h) => { const d = Math.hypot(x - (w - 1) / 2, y - (h - 1) / 2); return [...R.violeta[d < 1.6 ? 0 : d < 2.8 ? 6 : d < 4.4 ? 4 : 3], 1]; }}});

  /* ---- la espada curva de plata (mano izquierda) */
  M.hueso('espada', 'mano_izq', [-20, 52, 0], [-66, 0, 0]); const ex = -20, cortes = [[0, 40], [2.4, 26], [3, 12], [1.6, -2], [-2, -15], [-8, -26]]; M.caja('daga_puno', 'espada', ex, 45, 0, 3, 16, 3, 'negro', {base: 3.6, dibujo: {todas: (x, y) => y % 3 === 0 ? R.acero[3] : undefined}}); M.caja('daga_pomo', 'espada', ex, 60, 0, 4.4, 4.4, 4.4, 'acero', {base: 4, rot: [45, 0, 45]});
  M.caja('daga_guarda', 'espada', ex, 41, 0, 4, 4, 15, 'acero', {base: 4}); for (const s of s2) M.caja('daga_gav' + s, 'espada', ex, 38 + s * 1.5, s * 7.6, 3, 7, 3, 'acero', {base: 4.6, rot: [s * -30, 0, 0], llave: 'daga_gav'});
  for (let i = 0; i < cortes.length - 1; i++) { const [a, y] = cortes[i], [b, y2] = cortes[i + 1]; M.barra('daga_hoja' + i, 'espada', [ex, y, a], [ex, y2, b], 1.4, 7.6 - i * 1.1, 'acero', {mas: 1.6, base: 4.4, dibujo: {east: (x, y3, w, h) => y3 === h - 1 ? R.acero[6] : y3 === 0 ? R.acero[2] : (x + y3) % 5 === 0 ? R.acero[3] : undefined, west: (x, y3, w, h) => y3 === h - 1 ? R.acero[6] : y3 === 0 ? R.acero[2] : (x + y3) % 5 === 0 ? R.acero[3] : undefined}}); }

  /* ---- los ojos: dos en la cara y un par de cada uno por todo el cuerpo */
  let n = 0; const O = globalThis.ojoDibujo, ojo = (hueso, x, y, z, ry, w, rz = 0, k = n) => { const i = n++; M.hueso('ojo_' + i, hueso, [x, y, z]); M.caja('ojo' + i, 'ojo_' + i, x, y - w * .33, z, w, w * .66, .6, 'violeta', {rot: [0, ry, rz], piv: [x, y, z], dibujo: {north: O(k), south: O(k)}, sin: ['up', 'down', 'east', 'west'], llave: 'ojo' + k + '_' + w}); };
  ojo('cabeza', 3.4, 126.4, -5.6, 0, 6, 14, 14); ojo('cabeza', -3.4, 126.4, -5.6, 0, 6, -14, 14);
  const LUGARES = [['pecho', 7.4, 105, -11.4, 10, 9], ['pecho', 11.4, 113.6, -10.6, 14, 7], ['torso', 6, 91, -7.6, 0, 8], ['tunica_frente', 5, 68, -11.6, 0, 10], ['tunica_frente', 9.6, 55, -13, 16, 8], ['tunica_frente2', 5.4, 38, -16, 0, 11], ['tunica_frente2', 11.4, 24, -16.6, 20, 8], ['tunica_frente2', 3.6, 16, -19, 0, 7],
    ['brazo_der', 21, 103, -6.8, 0, 8], ['antebrazo_der', 20.4, 82, -7, 0, 9], ['antebrazo_der', 26.8, 72, -2, -90, 8], ['ala1_der', 25, 116, 12.6, 0, 13], ['ala2_der', 56, 126, 16.8, 0, 14], ['ala2_der', 48, 98, 16, 0, 10], ['dedo_ala1_der', 88, 118, 21, 0, 13], ['dedo_ala2_der', 104, 128, 22, 0, 10]];
  LUGARES.forEach(([h, x, y, z, ry, w], i) => { ojo(h, x, y, z, ry, w, 8, i); ojo(h.replace('_der', '_izq'), -x, y, z, -ry, w, -8, i); });
  const r = M.pintar(); globalThis.nytPaletas = {...R}; Object.assign(R, antes); return [r, n + ' ojos'];
})();
