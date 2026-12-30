/* La forma final de Deiros, armada adentro de Blockbench: el ojo de ocho alas que ya teniamos (D:/DeirosBoss), recreado de cero. Un ojo enorme en un aro con dieciseis ojitos, dos alas
   para arriba, cuatro abiertas y dos cruzadas abajo, que todavia sostienen el espadon. Con su piel del final: negro, rojo al maximo, violeta y naranja; carne, sangre y fuego. */
(() => {
  const T = globalThis.taller, R = T.paletas, hex = s => s.split(' ').map(h => [1, 3, 5].map(i => parseInt(h.slice(i, i + 2), 16))), antes = {...R};
  Object.assign(R, Object.fromEntries(Object.entries({
    acero: '#000000 #050207 #0d030d #1c0616 #3c0c26 #741340 #c0244a', lava: '#1a0230 #6a0f4e #c0142a #ff2416 #ff6418 #ffa336 #ffe2a0', pelo: '#020003 #070109 #10030e #1e061c #38103a #5c1a62 #8c30a0', negro: '#000000 #010001 #050107 #0b020e #17041a #2a082c #461048',
    carne: '#1a0014 #3c0420 #6c0a26 #a0142a #d02a2c #f0602e #ffa85a', hueso: '#1a0a10 #3a1a1c #6a3a30 #93604a #b88a68 #d8b48c #f0dcb8', esclera: '#3a0a12 #6e1a1e #a8433a #d08a70 #e8bfa0 #f6e2ca #fff6e8'
  }).map(([k, v]) => [k, hex(v)])));
  const M = T.modelo('god_deiros_final'), G = T.grietas, J = T.jirones, C = 172; globalThis.ojo = M;
  const c = (n, h, x, y, ...r) => M.caja(n, h, x, C + y, ...r), pv = (x, y, z) => [x, C + y, z];
  M.hueso('raiz', null, [0, 0, 0]); M.hueso('cuerpo', 'raiz', pv(0, 0, 0)); M.hueso('nucleo', 'cuerpo', pv(0, 0, 0)); M.hueso('iris', 'nucleo', pv(0, 0, 0));
  /* disco de dieciseis lados: ocho barras cruzadas */
  const disco = (n, h, r, z, g, mat, o = {}) => { for (let i = 0; i < 8; i++) c(n + i, h, 0, -r * Math.sin(Math.PI / 16), z + i * .02, 2 * r * Math.cos(Math.PI / 16), 2 * r * Math.sin(Math.PI / 16), g, mat, {...o, rot: [0, 0, i * 22.5], piv: pv(0, 0, z), llave: n + i % 1}); };

  /* ---- el globo: capas que se achican hacia adelante, con venas; iris de lava y pupila de gato */
  const venas = {dibujo: {north: (x, y, w, h, f) => { const d = Math.abs(x - (w - 1) / 2) / (w / 2); return d > .42 ? G(7, 7, (d - .4) * 2.2, 'rojo')(x, y, w, h, f) : undefined; }}};
  disco('globo_a', 'nucleo', 27, -4, 14, 'esclera', {base: 1.6, ...venas}); disco('globo_b', 'nucleo', 25, -13, 6, 'esclera', {base: 2.8, ...venas}); disco('globo_c', 'nucleo', 21, -17.6, 5, 'esclera', {base: 3.8, ...venas}); disco('globo_d', 'nucleo', 16.4, -21, 4, 'esclera', {base: 4.4});
  disco('iris_borde', 'iris', 13.4, -22.6, 3, 'negro', {base: 2}); disco('iris', 'iris', 11.8, -23.8, 2.4, 'lava', {brilla: 1, dibujo: {north: (x, y, w, h) => { const d = Math.abs(x - (w - 1) / 2); return [...R.lava[d > 10 ? 2 : (x * 7 + y * 3) % 5 < 2 ? 3 : d > 6 ? 4 : 5], 1]; }}});
  c('pupila', 'iris', 0, -9, -25.4, 4, 18, 1.2, 'negro', {base: 0}); c('pupila_media', 'iris', 0, -5.6, -25.5, 6.4, 11.2, 1.2, 'negro', {base: 0}); c('pupila_brillo', 'iris', 3.4, 4, -26, 2.4, 2.4, .8, 'luz', {base: 6, brilla: 1});
  /* parpados: dos cuartos de cascara que giran sobre el eje del ojo; aca estan abiertos */
  M.hueso('parpado_alto', 'nucleo', pv(0, 0, 0), [80, 0, 0]); M.hueso('parpado_bajo', 'nucleo', pv(0, 0, 0), [-80, 0, 0]);
  for (const s of [1, -1]) for (const [i, a] of [[0, 9], [1, 28], [2, 47], [3, 66], [4, 85]]) { const r = 28.6, g = a * Math.PI / 180, w = 2 * Math.sqrt(Math.max(0, 29 * 29 - (r * Math.sin(g)) ** 2)) + 3; c('parpado' + s + i, s > 0 ? 'parpado_alto' : 'parpado_bajo', 0, s * r * Math.sin(g) - 5.4, -r * Math.cos(g), w, 10.8, 3, 'carne', {base: 1.8 - i * .2, rot: [s * a, 0, 0], llave: 'parpado' + i, dibujo: {todas: G(23, 7, .55)}}); }
  /* el borde de los parpados, en almendra: al cerrar se aplasta contra el medio (animacion) */
  M.hueso('borde_alto', 'nucleo', pv(0, 0, -20)); M.hueso('borde_bajo', 'nucleo', pv(0, 0, -20));
  M.tubo('borde_a', 'borde_alto', [[-31, -2, -13], [-21, 11, -21], [0, 19.5, -25], [21, 11, -21], [31, -2, -13]].map(p => pv(...p)), 12, 7, 7, 'carne', {base: 2.2, dibujo: {todas: G(25, 6, .6)}}); M.tubo('borde_b', 'borde_bajo', [[-31, -2, -13], [-20, -13, -20], [0, -19, -24], [20, -13, -20], [31, -2, -13]].map(p => pv(...p)), 12, 5.6, 5.6, 'carne', {base: 2, dibujo: {todas: G(27, 6, .6)}});
  for (const s of [1, -1]) M.caja('rabillo' + s, 'nucleo', s * 33, C - 5, -11, 8, 6, 6, 'carne', {base: 2.6, rot: [0, s * -20, s * 20], llave: 'rabillo'});
  for (let i = -4; i <= 4; i++) { const x = i * 6, y = 20 - (i / 4) ** 2 * 11, z = -26 + (i / 4) ** 2 * 5, l = 13 - Math.abs(i); M.barra('pest_a' + i, 'borde_alto', pv(x, y, z), pv(x * 1.32, y + l * .8, z - l * .55), 2.2, 2.2, 'acero', {base: 4, llave: 'pest' + Math.abs(i)}); if (i % 2 === 0) M.barra('pest_b' + i, 'borde_bajo', pv(x, -y + 1, z), pv(x * 1.2, -y - 6, z - 4), 1.7, 1.7, 'acero', {base: 3.6, llave: 'pestb' + Math.abs(i)}); }
  /* sangre que le cae del ojo */
  M.hueso('lagrimas', 'nucleo', pv(0, -20, -22)); for (const [x, l, n] of [[-13, 52, 1], [-5, 34, 2], [4, 64, 3], [12, 40, 4]]) c('lagrima' + n, 'lagrimas', x, -18 - l, -27 + Math.abs(x) * .3, 5, l, .4, 'rojo', {dibujo: {todas: (x2, y, w, h, f) => { const d = Math.abs(x2 - 2); return y > h - 5 ? d <= 1 + (y < h - 1 ? 1 : 0) ? [...R.rojo[4], 1] : null : d < (T.azar(y >> 2, n, 3) > .4 ? 1 : .5) ? [...R.rojo[3 + (y >> 2) % 2], 1] : null; }}, sin: ['up', 'down', 'east', 'west']});

  /* ---- el aro de acero negro con sus dieciseis ojitos, y la corona de fuego que le gira atras */
  M.hueso('aro', 'cuerpo', pv(0, 0, 0)); for (let i = 0; i < 32; i++) c('aro' + i, 'aro', 0, 31, -8, 8.6, 13, 12, 'acero', {base: 2.8, rot: [0, 0, i * 11.25], piv: pv(0, 0, -8), llave: 'aro' + i % 2, ribete: {arriba: 1, abajo: 1, con: 'lava'}});
  const ojito = {filas: ['..kkkkk..', '.kVVVVVk.', 'kVVkkkVVk', 'kVVkkkVVk', '.kVVVVVk.', '..kkkkk..']};
  for (let i = 0; i < 16; i++) { const a = i * 22.5 + 11.25, g = -a * Math.PI / 180, x = 37.6 * Math.sin(-g), y = 37.6 * Math.cos(g); M.hueso('ojito' + i, 'aro', pv(x, y, -14.6)); c('ojito' + i, 'ojito' + i, x, y - 3, -14.8, 9, 6, 1.4, 'acero', {rot: [0, 0, -a], piv: pv(x, y, -14.8), dibujo: {north: ojito}, llave: 'ojito', sin: ['south']}); }
  const llama = (x, y, w, h) => { const d = Math.abs(x - (w - 1) / 2), a = w / 2 * Math.min(1, (y + 1) / (h * .75)) * (.7 + .32 * Math.sin(y * .7 + x * .4)); return d > a ? null : [...R.lava[d > a - 1.3 ? 2 : d > a - 2.8 ? 3 : y < h * .45 ? 4 : 5], 1]; };
  M.hueso('corona', 'cuerpo', pv(0, 0, 0)); for (let i = 0; i < 16; i++) { const l = i % 2 ? 20 : 34; c('fuego' + i, 'corona', 0, 41, i % 2 ? -1 : 1, 15, l, .3, 'lava', {rot: [0, 0, i * 22.5], piv: pv(0, 0, 0), dibujo: {todas: llama}, sin: ['up', 'down', 'east', 'west'], llave: 'fuego' + i % 2}); if (i % 2 === 0) c('espina' + i, 'corona', 0, 40, 4, 4, 24, 4, 'acero', {rot: [0, 0, i * 22.5 + 11.25], piv: pv(0, 0, 4), base: 3, llave: 'espina'}); }

  /* ---- atras: la carne de la que salen las alas, con el corazon al aire */
  M.hueso('carne', 'cuerpo', pv(0, 0, 12)); disco('masa', 'carne', 30, 8, 14, 'carne', {base: 1.4, dibujo: {todas: G(41, 9, .7)}}); disco('masa_b', 'carne', 21, 18, 10, 'carne', {base: 1.8, dibujo: {todas: G(43, 8, .8)}});
  M.hueso('corazon', 'carne', pv(0, 0, 26)); c('cor_a', 'corazon', 0, -9, 27, 16, 16, 12, 'rojo', {base: 2.6, rot: [0, 0, 45], dibujo: {todas: G(47, 6, .9)}}); c('cor_b', 'corazon', -5, 0, 27, 10, 9, 11, 'rojo', {base: 3}); c('cor_c', 'corazon', 6, 1, 27, 9, 8, 10, 'rojo', {base: 3.2});
  for (const [i, P] of [[[2, 8, 28], [5, 20, 32], [18, 28, 22]], [[-3, 9, 28], [-9, 22, 33], [-22, 24, 20]], [[0, -10, 28], [-4, -22, 32], [-16, -28, 20]], [[8, -4, 28], [20, -8, 32], [30, -14, 16]]].entries()) M.tubo('arteria' + i, 'carne', P.map(p => pv(...p)), 5, 4.4, 2.6, 'rojo', {base: 3.2});

  /* ---- plumas: negras, con el raquis al rojo y la punta quemandose; algunas miran */
  const mirada = {filas: ['.kVVVk.', 'kVkkkVk', '.kVVVk.']}, pluma = (fila, alt, mira) => (x, y, w, h, f) => {
    if (f !== 'north' && f !== 'south') return undefined; const d = Math.abs(x - (w - 1) / 2), corte = y - (h - 1 - Math.floor(w * .55)); if (corte > 0 && d > w / 2 - corte * .85) return null;
    if (mira && y >= h - 20 && y < h - 17) { const v = M.mapa({...mirada, y: h - 20}, x, y, w, h, f); if (v !== undefined) return v; }
    const falta = h - 1 - y; if (falta < 2 + (T.azar(x, alt, 9) * 3 | 0) && fila === 2) return [...R.lava[falta < 2 ? 4 : 3], 1]; if (d < .6 && y > h * .2 && fila === 2) return [...R.lava[y % 9 < 6 ? 2 : 1], y % 9 < 6 ? 1 : 0];
    let k = [4.2, 3.6, 3][fila] - alt * .8 - (y < h * .3 ? 1.4 * (1 - y / (h * .3)) : 0); if (x === 0) k += 1.1; else if (x === w - 1) k -= 1.2; if (falta < 5 && fila < 2) k += 1; return R[fila === 1 ? 'pelo' : 'acero'][Math.max(0, Math.min(6, Math.round(k)))];
  };
  const ala = (n, P, z, angs, largos, o = {}) => {
    const tramos = P.length - 1, en = u => { const t = u * (angs.length - 1), j = Math.min(Math.floor(t), angs.length - 2); return angs[j] + (angs[j + 1] - angs[j]) * (t - j); };
    for (const s of [1, -1]) {
      const lado = s > 0 ? '_der' : '_izq', zz = z + (o.cruza ? s * -2.6 : 0); let cuenta = 0;
      for (let j = 0; j < tramos; j++) {
        const h = `ala_${n}${lado}${j + 1}`, a = P[j], b = P[j + 1], L = Math.hypot(b[0] - a[0], b[1] - a[1]), g0 = 12 - j * 2.6; M.hueso(h, j ? `ala_${n}${lado}${j}` : 'cuerpo', pv(s * a[0], a[1], zz));
        M.barra(`brazo_${n}${j}`, h, pv(s * a[0], a[1], zz), pv(s * b[0], b[1], zz), g0, g0 * .9, 'carne', {mas: g0 * .6, base: 1.6, llave: `br_${n}${j}`, espejo: s < 0, dibujo: {todas: G(61 + j, 8, .6)}}); M.barra(`placa_${n}${j}`, h, pv(s * (a[0] * .8 + b[0] * .2), a[1] * .8 + b[1] * .2 + g0 * .2, zz - g0 * .35), pv(s * (a[0] * .2 + b[0] * .8), a[1] * .2 + b[1] * .8 + g0 * .2, zz - g0 * .35), g0 * .9, g0 * .5, 'acero', {base: 3.6, llave: `pl_${n}${j}`, espejo: s < 0});
        const N = Math.max(3, Math.round(L / 8.4)), extra = j === tramos - 1 ? 4 : 0;
        for (let i = 0; i < N + extra; i++) {
          const t = Math.min(1, (i + .5) / N), u = (j + t) / tramos, px = a[0] + (b[0] - a[0]) * t, py = a[1] + (b[1] - a[1]) * t, th = en(u) + (i >= N ? (i - N + 1) * (o.abre || 9) : 0), l = (largos[0] + (largos[1] - largos[0]) * u) * (i >= N ? 1 - (i - N + 1) * .06 : 1);
          for (const [fila, k, w, dz] of [[2, 1, 12, 0], [1, .6, 12, -1.8], [0, .32, 10, -3.4], [1, .5, 12, 1.8]]) {
            const len = Math.max(9, Math.round(l * k / 3) * 3), alt = i % 2, mira = fila === 2 && cuenta % 4 === 2 && len > 30;
            M.caja('pluma', h, s * px, C + py - len, zz + dz + alt * .7, w, len, .8, 'acero', {rot: [0, 0, s * th], piv: pv(s * px, py, zz), dibujo: {todas: pluma(fila, alt, mira)}, llave: `p${fila}${alt}${mira ? 'o' : ''}`, espejo: s < 0, sin: ['up', 'down', 'east', 'west']});
          }
          cuenta++;
        }
      }
    }
  };
  ala('arriba', [[13, 30], [27, 56], [17, 92], [25, 132]], 8, [64, 92, 112, 150], [30, 62], {abre: 9});
  ala('alta', [[31, 18], [66, 26], [84, 58], [142, 86]], 12, [14, 26, 58, 78], [34, 66]);
  ala('baja', [[33, -3], [70, -16], [94, 6], [156, 12]], 4, [4, 14, 34, 56], [32, 62]);
  ala('cruz', [[16, -28], [46, -46], [78, -50], [84, -80]], -2, [6, -4, -22, -46], [28, 104], {cruza: 1, abre: -4});

  /* ---- el espadon, colgando del cruce: lo abrazan las dos alas de abajo */
  M.hueso('espada', 'cuerpo', pv(0, -52, -9)); const K = M.marco(pv(0, -52, -9), 1), filo = (x, y, w, h, f) => f === 'up' || f === 'down' ? undefined : Math.min(x, w - 1 - x) < 1 ? [...R.rojo[5], 1] : R.negro[3 + (y % 7 === 0 ? 1 : 0)], veta = (n, k) => (x, y, w, h, f) => w > 3 && Math.min(x, w - 1 - x) >= 1 && G(n, 8, k, 'rojo')(x, y, w, h, f) || filo(x, y, w, h, f);
  K.caja('esp_puno', 'espada', 0, -12, 0, 4, 28, 4, 'pelo', {base: 2.6, dibujo: {todas: (x, y) => y % 4 === 0 ? R.rojo[3] : undefined}}); K.caja('esp_pomo', 'espada', 0, 14, 0, 6.4, 6.4, 6.4, 'negro', {rot: [0, 45, 0], dibujo: {todas: filo}}); K.caja('esp_guarda', 'espada', 0, -18, 0, 34, 6, 6.4, 'negro', {dibujo: {todas: veta(83, .8)}}); K.caja('esp_ojo', 'espada', 0, -19.6, 0, 9, 9, 8, 'rojo', {base: 3.8, brilla: 1, rot: [0, 0, 45]});
  for (const s of [1, -1]) { K.caja('esp_gav' + s, 'espada', s * 17, -27, 0, 6, 13, 5.4, 'negro', {rot: [0, 0, s * 24], dibujo: {todas: filo}, llave: 'gav'}); K.caja('esp_gavb' + s, 'espada', s * 20.6, -35, 0, 3.6, 11, 3.6, 'rojo', {rot: [0, 0, s * 10], base: 4, brilla: 1, llave: 'gavb'}); }
  K.caja('esp_hoja1', 'espada', 0, -76, 0, 19, 60, 3.6, 'negro', {dibujo: {todas: veta(81, .7)}}); K.caja('esp_hoja2', 'espada', 0, -112, 0, 15, 38, 3, 'negro', {dibujo: {todas: veta(85, .7)}}); K.caja('esp_alma', 'espada', 0, -106, 0, 4, 88, 5, 'rojo', {base: 4, brilla: 1, dibujo: {todas: (x, y) => (y >> 2) % 5 === 4 ? R.negro[2] : undefined}}); K.caja('esp_punta', 'espada', 0, -117.4, 0, 10.6, 10.6, 2.8, 'negro', {rot: [0, 0, 45], dibujo: {todas: filo}});
  const r = M.pintar(); Object.assign(R, antes); return r;
})();
