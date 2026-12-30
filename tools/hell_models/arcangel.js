/* El arcangel de las puertas del Cielo de Pater, armado adentro de Blockbench: el querubin con la espada de fuego (Genesis 3:24), las seis alas con ojos de los iconos y una rueda de Ezequiel. */
(() => {
  const T = globalThis.taller, M = T.modelo('arcangel'); globalThis.arc = M;
  const ojo = {filas: ['.ohhho.', 'ohwwwho', 'hwbcbwh', 'ohwwwho', '.ohhho.']}, ojito = ['.oho.', 'owbwo', '.oho.'];
  M.hueso('raiz', null, [0, 0, 0]); M.hueso('cuerpo', 'raiz', [0, 47, 0]); M.hueso('falda', 'cuerpo', [0, 46, 0]); M.hueso('falda_baja', 'falda', [0, 22, 0]);
  M.hueso('cabeza', 'cuerpo', [0, 72, 0]); M.hueso('halo', 'cabeza', [0, 82, 7]);

  /* torso: cintura fina, pecho ancho, coraza de marfil con filos de oro */
  M.caja('cintura', 'cuerpo', 0, 46, 0, 9, 7, 6, 'celeste', {base: 3});
  M.caja('cinto', 'cuerpo', 0, 45, 0, 11, 3, 8, 'oro', {base: 3.4, dibujo: {north: {filas: ['hLh', 'LLL', 'hLh']}}});
  M.caja('vientre', 'cuerpo', 0, 50, 0, 10, 6, 7, 'marfil', {base: 3.6, dibujo: {north: {filas: ['ssssssssss', '..........', 'ssssssssss', '..........']}}});
  M.caja('pecho', 'cuerpo', 0, 56, 0, 13, 6, 8, 'marfil', {base: 4}); M.caja('pecho_alto', 'cuerpo', 0, 61, 0, 16, 8, 9, 'marfil', {base: 4.3, ribete: {arriba: 2}});
  M.par('pectoral', 'cuerpo', 4, 57.5, -4.6, 7.5, 9, 2, 'marfil', {base: 4.8, rot: [-6, 9, -4], ribete: {arriba: 1, abajo: 1, lados: 1}});
  M.caja('broche', 'cuerpo', 0, 60, -6, 5, 5, 2, 'oro', {rot: [0, 0, 45], base: 4}); M.caja('gema', 'cuerpo', 0, 61, -7, 3, 3, 1.4, 'luz', {rot: [0, 0, 45], base: 5, brilla: 1});
  M.caja('gola', 'cuerpo', 0, 68, 0, 10, 3, 8, 'oro', {base: 3.6}); M.caja('cuello', 'cuerpo', 0, 70, 0, 5, 4, 5, 'celeste', {base: 2});

  /* hombreras: tres placas que abren hacia afuera y una cresta */
  M.par('hombro1', 'cuerpo', 11, 65, 0, 9, 4, 11, 'marfil', {base: 4.8, rot: [0, 0, -14], ribete: {abajo: 1}});
  M.par('hombro2', 'cuerpo', 13, 61.5, 0, 7, 4, 10, 'marfil', {base: 4.2, rot: [0, 0, -24], ribete: {abajo: 1}});
  M.par('hombro3', 'cuerpo', 14, 58, 0, 5, 4, 8, 'marfil', {base: 3.6, rot: [0, 0, -32], ribete: {abajo: 1}});
  M.par('cresta', 'cuerpo', 14.4, 67, 0, 2, 10, 4, 'oro', {rot: [0, 0, -28], piv: [14, 67, 0], base: 4}); M.par('cresta_punta', 'cuerpo', 18.4, 75, 0, 1.4, 6, 2, 'oro', {rot: [0, 0, -14], piv: [18, 75, 0], base: 4.6});

  /* pollera larga en tres vuelos y los paños de adelante, atras y los costados */
  M.caja('vuelo1', 'falda', 0, 33, 0, 12, 13, 9, 'tela', {base: 3.8}); M.caja('vuelo2', 'falda', 0, 20, 0, 15, 14, 12, 'tela', {base: 3.4}); M.caja('vuelo3', 'falda_baja', 0, 9, 0, 12, 12, 9, 'celeste', {base: 2.4});
  const punta = (n, tono) => (x, y, w, h, f) => { /* paño que termina en punta, con guarda de oro */
    const c = Math.abs(x - (w - 1) / 2), fin = h - 1 - Math.floor(c * n); if (y > fin) return null; if (y > fin - 2 || c > w / 2 - 1.2) return T.tono('oro', 3.8, f, x, y, w, h);
    if (y > h * .55 && (c + (y >> 1)) % 6 < 1 && y < fin - 4) return T.tono('oro', 3, f, x, y, w, h); return T.tono('tela', tono, f, x, y, w, h);
  };
  M.caja('estola', 'falda', 0, 12, -6.6, 7, 34, 1, 'tela', {rot: [5, 0, 0], piv: [0, 46, -6], dibujo: {north: punta(1.2, 4.6), south: punta(1.2, 3)}});
  M.par('pano_frente', 'falda', 6.4, 10, -6, 6, 35, 1, 'marfil', {rot: [6, -14, 5], piv: [5, 45, -5], dibujo: {north: punta(1, 4.2), south: punta(1, 2.6)}});
  M.par('pano_lado', 'falda', 8.4, 8, 1, 1, 37, 10, 'marfil', {rot: [0, 0, 7], piv: [6, 45, 0], dibujo: {east: punta(.9, 4), west: punta(.9, 3)}});
  M.caja('cola', 'falda', 0, 1, 6.6, 13, 45, 1, 'tela', {rot: [-9, 0, 0], piv: [0, 46, 6], dibujo: {south: punta(.9, 4), north: punta(.9, 2.6)}});
  M.par('cola_lado', 'falda', 7, 6, 6, 6, 40, 1, 'marfil', {rot: [-8, 18, 6], piv: [5, 46, 5], dibujo: {south: punta(1, 4), north: punta(1, 2.6)}});
  for (const [i, x, z, h] of [[0, 0, 0, 16], [1, 3.4, 1, 11], [2, -3.4, 1, 11], [3, 0, -3, 9], [4, 0, 3.4, 8]]) M.caja('luz' + i, 'falda_baja', x, 10 - h, z, 2, h, 2, 'luz', {rot: [0, 45, x * -1.6], piv: [x, 10, z], base: 4.6, brilla: 1});

  /* cabeza: casco liso, mascara sin cara partida por la luz, velo y corona de puntas */
  M.caja('casco', 'cabeza', 0, 73, 0.5, 9, 12, 9, 'marfil', {base: 4.2}); M.caja('nuca', 'cabeza', 0, 75, 4.4, 7, 9, 3, 'marfil', {base: 3.4});
  M.caja('mascara', 'cabeza', 0, 72, -4.8, 10, 14, 1.6, 'oro', {base: 4, dibujo: {north: {filas: ['gHHHHHHHHg', 'HhhgLLghhH', 'hhhgLLghhh', 'hhhgLLghhh', 'hggdLLdggh', 'gdLLLLLLdg', 'hggdLLdggh', 'hhhgLLghhh', 'hhhgLLghhh', 'hhhgLLghhh', '_hhgLLghh_', '_hhgLLghh_', '__hhLLhh__', '___hggh___']}, south: () => null}});
  M.par('carrillera', 'cabeza', 5, 73, -1.4, 1.4, 11, 7, 'oro', {base: 3.4, rot: [0, -6, 3]});
  M.par('velo_lado', 'cabeza', 5.6, 60, 2.6, 1, 25, 7, 'tela', {base: 4, rot: [-3, 0, 6], piv: [5, 84, 3], ribete: {abajo: 2}}); M.caja('velo', 'cabeza', 0, 56, 6.4, 11, 29, 1, 'tela', {base: 4, rot: [-6, 0, 0], piv: [0, 84, 6], ribete: {abajo: 2, lados: 1}});
  M.caja('diadema', 'cabeza', 0, 84, 0, 11, 2, 11, 'oro', {base: 4, dibujo: {north: {filas: ['L']}}});
  for (const [x, h, z] of [[0, 11, -4.6], [3, 8, -4.4], [-3, 8, -4.4], [5, 5, -2.6], [-5, 5, -2.6]]) { M.caja('punta' + x, 'cabeza', x, 86, z, 2, h - 3, 1.6, 'oro', {base: 4.2, rot: [6, 0, -x * 3], piv: [x, 86, z], llave: 'punta' + h}); M.caja('puntita' + x, 'cabeza', x, 86 + h - 3, z, 1, 3, 1, 'luz', {base: 5, brilla: 1, rot: [6, 0, -x * 3], piv: [x, 86, z], llave: 'puntita'}); }

  /* halo: un aro fino y rayos largos y cortos, todos iguales */
  for (let i = 0; i < 20; i++) { const a = i * 18; M.caja('aro' + i, 'halo', 0, 82 + 12.4, 7, 4.2, 1.6, 1.4, 'oro', {rot: [0, 0, a], piv: [0, 82, 7], base: 4.6, llave: 'aro'}); }
  for (let i = 0; i < 12; i++) { const a = i * 30 + 15, l = i % 2 ? 6 : 11; M.caja('rayo' + i, 'halo', 0, 82 + 14.4, 7, 1.6, l, 1, i % 2 ? 'oro' : 'luz', {rot: [0, 0, a], piv: [0, 82, 7], base: 4.8, llave: 'rayo' + i % 2, brilla: i % 2 ? 0 : 1}); }

  /* brazos: manga, guantelete que abre, mano de luz */
  M.hueso('brazo_der', 'cuerpo', [12, 63, 0], [20, 0, -6]); M.hueso('antebrazo_der', 'brazo_der', [12, 50, 0], [62, 0, -10]); M.hueso('brazo_izq', 'cuerpo', [-12, 63, 0], [4, 0, -9]); M.hueso('antebrazo_izq', 'brazo_izq', [-12, 50, 0], [16, 0, 0]);
  const br = ['brazo_der', 'brazo_izq'], an = ['antebrazo_der', 'antebrazo_izq'];
  M.par('manga', br, 12, 50, 0, 5, 14, 5, 'celeste', {base: 2.8}); M.par('brazal', br, 12, 53, 0, 6, 5, 6, 'marfil', {base: 4.2, ribete: {arriba: 1, abajo: 1}}); M.par('codera', an, 12, 48, .4, 6, 4, 6.4, 'oro', {base: 3.6});
  M.par('guantelete', an, 12, 38, 0, 5.4, 11, 5.4, 'marfil', {base: 4.2, ribete: {abajo: 1}}); M.par('vuelo_guante', an, 14.6, 43, .4, 1, 9, 5, 'oro', {base: 3.8, rot: [0, 0, -14], piv: [14.6, 43, 0]});
  const L = {base: 3.6, brilla: 1}; M.caja('palma_izq', 'antebrazo_izq', -12, 34, -.2, 4, 5, 3.4, 'luz', L); M.caja('pulgar_izq', 'antebrazo_izq', -9.6, 33, -1, 1, 4, 1.4, 'luz', {...L, rot: [14, 0, 26], piv: [-10, 36, 0]});
  for (let i = 0; i < 4; i++) M.caja('dedo_izq' + i, 'antebrazo_izq', -13.5 + i, 30.6 - (i === 1 || i === 2 ? .8 : 0), -.6, .9, 4.4, 1.4, 'luz', {...L, rot: [8, 0, (i - 1.5) * 4], piv: [-13.5 + i, 34.6, 0], llave: 'dedo'});
  /* la derecha es un puño: la empuñadura pasa de adelante a atras y los dedos la rodean por abajo */
  M.caja('puno_dorso', 'antebrazo_der', 12.6, 33.4, 0, 3.4, 4.8, 5, 'luz', L); M.caja('puno_palma', 'antebrazo_der', 10.6, 35.6, 0, 1.4, 2.6, 4.6, 'luz', {...L, base: 3});
  for (let i = 0; i < 4; i++) { const z = -1.9 + i * 1.27; M.caja('nudillo' + i, 'antebrazo_der', 12.2, 31.8, z, 4, 1.8, 1.1, 'luz', {...L, base: 4, llave: 'nudillo'}); M.caja('falange' + i, 'antebrazo_der', 10, 32, z, 1.2, 3.6, 1.1, 'luz', {...L, base: 3.4, llave: 'falange'}); }
  M.caja('pulgar_der', 'antebrazo_der', 9.8, 35, -2, 1.3, 1.5, 3.6, 'luz', {...L, base: 4.2, rot: [-16, 0, 0]});

  /* espada de fuego: hoja de luz y las llamas dibujadas en dos planos cruzados */
  M.hueso('espada', 'antebrazo_der', [11.4, 34.8, 0], [-82, 0, 0]); const ex = 11.4, ez = 0;
  M.caja('puno', 'espada', ex, 30, ez, 1.8, 11, 1.8, 'celeste', {base: 2.6}); M.caja('pomo', 'espada', ex, 40, ez, 3, 3, 3, 'oro', {rot: [0, 45, 0], base: 4}); M.caja('guarda', 'espada', ex, 28, ez, 13, 2, 2.4, 'oro', {base: 4}); M.caja('guarda_ojo', 'espada', ex, 27, ez, 5, 4, 3, 'oro', {base: 4, dibujo: {north: {filas: ojito}, south: {filas: ojito}}});
  for (const s of [1, -1]) M.caja('gavilan' + s, 'espada', ex + s * 6.8, 24.6, ez, 1.8, 5, 2, 'oro', {rot: [0, 0, s * 26], base: 4.2, llave: 'gavilan'});
  M.caja('hoja', 'espada', ex, -14, ez, 4, 42, 1.2, 'luz', {base: 4.6, brilla: 1, dibujo: {todas: (x, y, w, h) => w === 4 && y > h - 3 && (x < y - h + 3 - (y > h - 2 ? 0 : 1) || x > 3 - (y - h + 3)) ? null : undefined}});
  const llama = (x, y, w, h) => { const c = x - (w - 1) / 2, s = c < 0 ? 0 : 3.1, a = 2.2 + 3.4 * Math.abs(Math.sin(y * .42 + s)) * (1 - y / h * .45) + (y % 5 === 2 ? 1 : 0), d = Math.abs(c); return d > a || y > h - 2 ? null : [...T.paletas.fuego[d > a - 1 ? 2 : d > a - 2 ? 3 : d > 2 ? 4 : 5], 1]; };
  M.caja('llamas', 'espada', ex, -16, ez, 13, 43, .2, 'fuego', {dibujo: {todas: llama}, sin: ['east', 'west', 'up', 'down']}); M.caja('llamas2', 'espada', ex, -14, ez, .2, 41, 9, 'fuego', {dibujo: {todas: llama}, sin: ['north', 'south', 'up', 'down']});

  /* alas: hueso de marfil y tres filas de plumas parejas, mas claras arriba y con la punta de oro */
  const pluma = (fila, alt, mira) => (x, y, w, h, f) => {
    if (f !== 'north' && f !== 'south') return undefined; const c = Math.abs(x - (w - 1) / 2), corte = y - (h - 1 - Math.floor(w / 2)); if (corte > 0 && c > w / 2 - corte * .9) return null;
    if (mira && y >= h - 14 && y < h - 11) { const v = M.mapa({filas: ojito, y: h - 14}, x, y, w, h, f); if (v !== undefined) return v; }
    const punta = [2, 3, 5][fila], oro = y >= h - punta; let k = (oro ? 3.4 : 4.7) - alt * .7 - (f === 'south' ? .5 : 0); if (y < h * .35) k -= 1.6 * (1 - y / (h * .35));
    if (x === 0) k += .8; else if (x === w - 1) k -= 1.3; if (oro && y === h - punta) k += 1.2; return T.paletas[oro ? 'oro' : 'pluma'][Math.max(0, Math.min(6, Math.round(k)))];
  };
  const ala = (n, P, z, ang, largos, ojos) => {
    for (const s of [1, -1]) {
      const lado = s > 0 ? '_der' : '_izq'; let cuenta = 0;
      for (let j = 0; j < 2; j++) {
        const h = `ala_${n}${lado}${j + 1}`, a = P[j], b = P[j + 1], dx = b[0] - a[0], dy = b[1] - a[1], L = Math.hypot(dx, dy), g = Math.atan2(dy, dx) * 180 / Math.PI, gr = 5 - j * 1.4;
        M.hueso(h, j ? `ala_${n}${lado}1` : 'cuerpo', [s * a[0], a[1], z]);
        M.caja('hueso_' + n + j, h, s * (a[0] + L / 2), a[1] - gr / 2, z, L + 2, gr, gr, 'marfil', {rot: [0, 0, s > 0 ? g : -g], piv: [s * a[0], a[1], z], base: 4.6, ribete: {arriba: 1}, llave: 'h' + n + j, espejo: s < 0});
        M.caja('nudo_' + n + j, h, s * a[0], a[1] - gr / 2 - .8, z, gr + 1.6, gr + 1.6, gr + 1.6, 'oro', {rot: [0, 0, 45], base: 4, llave: 'n' + n + j});
        const N = Math.round(L / 4), extra = j ? 4 : 0;
        for (let i = 0; i < N + extra; i++) {
          const t = Math.min(1, (i + .5) / N), u = (j + t) / 2, px = a[0] + dx * t, py = a[1] + dy * t, abre = i >= N ? (i - N + 1) * 11 : 0, th = ang[0] + (ang[1] - ang[0]) * u + abre, l = (largos[0] + (largos[1] - largos[0]) * u) * (i >= N ? 1 - (i - N + 1) * .07 : 1);
          for (const [fila, k, w, dz] of [[2, 1, 6, 0], [1, .62, 6, -.9], [0, .34, 5, -1.7], [1, .5, 6, .9]]) {
            const len = Math.max(5, Math.round(l * k / 2) * 2), mira = ojos && fila === 2 && cuenta % 3 === 1, alt = i % 2;
            M.caja('pluma', h, s * px, py - len, z + dz + alt * .35, w, len, .6, 'pluma', {rot: [0, 0, s * th], piv: [s * px, py, z], dibujo: {todas: pluma(fila, alt, mira)}, llave: `p${fila}${alt}${mira ? 'o' : ''}`, espejo: s < 0, sin: ['up', 'down', 'east', 'west']});
          }
          cuenta++;
        }
      }
    }
  };
  ala('alta', [[4, 66, 0], [20, 86, 0], [15, 112, 0]], 8, [128, 70], [16, 26], 0); ala('media', [[5, 63, 0], [31, 80, 0], [66, 78, 0]], 10, [6, 62], [28, 42], 1); ala('baja', [[4, 56, 0], [19, 46, 0], [17, 22, 0]], 8, [14, 4], [18, 24], 0);

  /* la rueda de ojos, inclinada alrededor de la cadera */
  M.hueso('rueda_eje', 'cuerpo', [0, 50, 0], [14, 0, 10]); M.hueso('rueda', 'rueda_eje', [0, 50, 0]);
  for (let i = 0; i < 28; i++) { const o = {rot: [0, i * 360 / 28, 0], piv: [0, 50, 0]}, mira = i % 4 === 0; M.caja('rueda' + i, 'rueda', 0, 48.6, -27.5, 6.4, 3, 1.6, 'oro', {...o, base: 4, llave: 'rueda'}); if (mira) M.caja('ojo' + i, 'rueda', 0, 47.6, -27.7, 7, 5, 2.8, 'oro', {...o, base: 3.6, llave: 'ojo', dibujo: {north: ojo, south: ojo}}); }
  return M.pintar();
})();
