/* El ojo que larga Nythros: persigue y explota. Mira a -z (para adelante). Se arma con la paleta de nythros.js. */
(async () => {
  const T = globalThis.taller, R = T.paletas, antes = {...R}, V = T.vaiven; Object.assign(R, globalThis.nytPaletas); const p = ModelProject.all.find(p => p.name === 'god_ojo' && !p.save_path); if (p) p.close(true);
  const M = T.modelo('god_ojo'), O = globalThis.ojoDibujo(14, 1), c = [0, 5, 0]; M.hueso('raiz', null, [0, 0, 0]); M.hueso('bola', 'raiz', c); M.hueso('nervios', 'raiz', c);
  const blanco = (x, y, w, h) => { const vena = (x * 7 + y * 5) % 11 === 0; return [...(vena ? R.violeta[4] : R.violeta[y < h * .3 ? 6 : 5]), 1]; };
  M.caja('bola', 'bola', 0, -.5, 0, 11, 11, 11, 'violeta', {dibujo: {todas: blanco}}); M.caja('bola_a', 'bola', 0, .5, 0, 13, 9, 9, 'violeta', {dibujo: {todas: blanco}}); M.caja('bola_b', 'bola', 0, -1.5, 0, 9, 13, 9, 'violeta', {dibujo: {todas: blanco}}); M.caja('bola_c', 'bola', 0, .5, 0, 9, 9, 13, 'violeta', {dibujo: {todas: blanco}}); M.caja('iris', 'bola', 0, 0, -6.8, 10, 10, .6, 'violeta', {dibujo: {north: O}, sin: ['up', 'down', 'east', 'west', 'south']});
  for (let i = 0; i < 6; i++) { const a = i * Math.PI / 3, x = Math.cos(a), y = Math.sin(a); M.tubo('nervio' + i, 'nervios', [[x * 2, 5 + y * 2, 5], [x * 5, 5 + y * 5, 12], [x * 3, 5 + y * 3, 21], [x * 6, 5 + y * 6, 30]], 6, 3, 1, 'sombra', {base: 4, llave: 'nervio' + i % 2, huesos: ['nervio' + i + '_', 'nervios', 2]}); }
  M.pintar(); const o = {}; for (let i = 0; i < 6; i++) for (let j = 1; j <= 3; j++) o[`nervio${i}_${j}`] = {rotation: V(1, [14, 14, 0], i * .17 - j * .2)}; T.anima('animation.ojo.girar', 1, true, {...o, bola: {rotation: V(1, [6, 8, 10], .1), scale: V(1, [.06, .06, .06], 0, [1, 1, 1], 2)}});
  const out = [await T.exportar('god_ojo', 'god', M.brillo), await T.foto('cosa4', [['girar', .3, [-30, 22, -40], [0, 5, 4]]], 480, 480, 1)]; Object.assign(R, antes); return out;
})();
