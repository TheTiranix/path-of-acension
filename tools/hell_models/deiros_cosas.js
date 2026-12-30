/* Lo que tira Deiros, armado adentro de Blockbench: el orbe de fuego que deja en el cielo, la brasa de hellbringsteno y la pluma encendida del ojo. Miran a -z (para adelante). */
(async () => {
  const T = globalThis.taller, R = T.paletas, V = T.vaiven, hex = s => s.split(' ').map(h => [1, 3, 5].map(i => parseInt(h.slice(i, i + 2), 16))), antes = {...R}, out = [];
  Object.assign(R, {lava: hex('#1a0230 #6a0f4e #c0142a #ff2416 #ff6418 #ffa336 #ffe2a0'), negro: hex('#000000 #050107 #0b020e #17041a #2a082c #461048 #7a2460')});
  const llama = (x, y, w, h) => { const d = Math.abs(x - (w - 1) / 2), a = w / 2 * Math.min(1, (y + 1) / (h * .75)) * (.7 + .32 * Math.sin(y * .7 + x * .4)); return d > a ? null : [...R.lava[d > a - 1.3 ? 2 : d > a - 2.6 ? 3 : y < h * .45 ? 4 : 5], 1]; };
  const cerrar = n => { const p = ModelProject.all.find(p => p.name === n && !p.save_path); if (p) p.close(true); };

  cerrar('god_orbe'); let M = T.modelo('god_orbe'); const C = 32;
  M.hueso('raiz', null, [0, 0, 0]); M.hueso('sol', 'raiz', [0, C, 0]); M.hueso('manto', 'raiz', [0, C, 0]); M.hueso('fuegos', 'raiz', [0, C, 0]);
  const granos = n => (x, y, w, h) => { const v = T.azar(x >> 1, y >> 1, n), borde = Math.max(Math.abs(x - (w - 1) / 2) / w, Math.abs(y - (h - 1) / 2) / h) * 2; return [...R.lava[borde > .82 ? 4 : v > .82 ? 6 : v > .3 ? 5 : 4], 1]; };
  [[0, 0, 0], [45, 45, 0], [0, 45, 45], [45, 0, 45]].forEach((rot, i) => M.caja('sol' + i, 'sol', 0, C - 12, 0, 24, 24, 24, 'lava', {brilla: 1, rot, dibujo: {todas: granos(i + 3)}}));
  for (let i = 0; i < 10; i++) { const a = i * 36, b = (i % 3 - 1) * 38; M.caja('costra' + i, 'manto', 0, C - 5, -21, 11, 10, 3, 'negro', {rot: [b, a, i * 27], piv: [0, C, 0], base: 3, llave: 'costra' + i % 3, dibujo: {todas: T.grietas(i % 3 + 11, 4, .9, 'lava')}}); }
  for (const [n, tilt, r] of [['a', 24, 34], ['b', -38, 40]]) { M.hueso('aro_' + n, 'raiz', [0, C, 0], [tilt, 0, tilt * .6]); for (let i = 0; i < 12; i++) M.caja('astilla_' + n + i, 'aro_' + n, 0, C - 1.5, -r, i % 3 ? 5 : 8, 3, i % 3 ? 3 : 7, 'negro', {rot: [0, i * 30, 0], piv: [0, C, 0], base: 3.6, llave: 'ast' + (i % 3 ? 0 : 1), ribete: {arriba: 1, con: 'lava'}}); }
  for (let i = 0; i < 12; i++) M.caja('fuego' + i, 'fuegos', 0, C + 13, 0, 12, i % 2 ? 14 : 20, .2, 'lava', {rot: [i * 30, i % 3 * 60, 0], piv: [0, C, 0], dibujo: {todas: llama}, sin: ['up', 'down', 'east', 'west'], llave: 'fg' + i % 2});
  M.pintar(); T.anima('animation.orbe.girar', 4, true, {sol: {rotation: [[0, 0, 0, 0], [4, 0, 180, 90]], scale: V(4, [.05, .05, .05], 0, [1, 1, 1], 4)}, manto: {rotation: [[0, 0, 0, 0], [4, 0, -90, 0]]}, aro_a: {rotation: [[0, 0, 0, 0], [4, 0, 360, 0]]}, aro_b: {rotation: [[0, 0, 0, 0], [4, 0, -360, 0]]}, fuegos: {rotation: [[0, 0, 0, 0], [4, 90, 0, 0]], scale: V(4, [.12, .12, .12], .2, [1, 1, 1], 6)}});
  out.push(await T.exportar('god_orbe', 'god', M.brillo), await T.foto('cosa1', [['girar', .5, [-70, 60, -90], [0, C, 0]]], 480, 480, 1));

  cerrar('god_brasa'); M = T.modelo('god_brasa'); M.hueso('raiz', null, [0, 0, 0]); M.hueso('piedra', 'raiz', [0, 5, 0]); M.hueso('estela', 'raiz', [0, 5, 0]);
  M.caja('punta', 'piedra', 0, 3, -8, 4, 4, 8, 'negro', {base: 3.4, rot: [0, 0, 45], piv: [0, 5, 0], dibujo: {todas: T.grietas(5, 4, 1, 'lava')}}); M.caja('cuerpo', 'piedra', 0, 1.5, 0, 7, 7, 9, 'negro', {base: 2.8, rot: [0, 0, 45], piv: [0, 5, 0], dibujo: {todas: T.grietas(7, 4, 1.2, 'lava')}}); M.caja('nucleo', 'piedra', 0, 2.5, 4, 5, 5, 5, 'lava', {base: 5, brilla: 1});
  for (const g of [0, 60, 120]) M.caja('llama' + g, 'estela', 0, 5, 3, 11, 24, .2, 'lava', {rot: [90, 0, g], piv: [0, 5, 3], dibujo: {todas: llama}, sin: ['up', 'down', 'east', 'west'], llave: 'llama_b'});
  M.pintar(); T.anima('animation.brasa.girar', 1, true, {piedra: {rotation: [[0, 0, 0, 0], [1, 0, 0, 360]]}, estela: {rotation: [[0, 0, 0, 0], [1, 0, 0, -180]], scale: V(1, [.1, .1, .22], 0, [1, 1, 1], 2)}});
  out.push(await T.exportar('god_brasa', 'god', M.brillo), await T.foto('cosa2', [['girar', .2, [-34, 26, -30], [0, 5, 6]]], 480, 480, 1));

  cerrar('god_pluma'); M = T.modelo('god_pluma'); M.hueso('raiz', null, [0, 0, 0]); M.hueso('pluma', 'raiz', [0, 5, 0]);
  const barba = (x, y, w, h) => { const d = Math.abs(x - (w - 1) / 2), a = y < 7 ? 1 + y * .8 : y > h - 9 ? 1.6 : w / 2, corte = (y + (x > w / 2 ? 2 : 0)) % 9 === 0 && d > 2.4; if (d > a || corte) return null; if (d < 1) return [...R.lava[y < 12 ? 5 : y % 6 < 4 ? 3 : 2], 1]; return y < 9 + T.azar(x, 1, 3) * 5 ? [...R.lava[y < 5 ? 5 : 3], 1] : R.negro[(x + y) % 5 === 0 ? 5 : d > a - 1.4 ? 5 : 3 + (y >> 2) % 2]; };
  for (const g of [0, 90]) M.caja('barba' + g, 'pluma', 0, 5, 14, 11, 34, .2, 'negro', {rot: [-90, 0, g], piv: [0, 5, 14], dibujo: {todas: barba}, sin: ['up', 'down', 'east', 'west'], llave: 'barba'});
  M.pintar(); T.anima('animation.pluma.girar', 1, true, {pluma: {rotation: [[0, 0, 0, 0], [1, 0, 0, 360]]}});
  out.push(await T.exportar('god_pluma', 'god', M.brillo), await T.foto('cosa3', [['girar', .1, [-34, 26, -34], [0, 5, 0]]], 480, 480, 1));
  Object.assign(R, antes); return out;
})();
