/* La barra de Deiros: un riel de acero negro partido por la lava, con la punta de su cola en cada extremo. Arriba, su yelmo; despues sus dos cabezas; al final, el ojo. */
(async () => {
  const T = globalThis.taller, B = globalThis.barras, G = T.grietas, out = [];
  const acero = {acero: '#050507 #0c0b10 #17161d #25232c #393642 #57525f #857f8c', lava: '#3a0604 #7a1206 #c02c08 #f0560e #ff8a1e #ffc04a #fff0b0', negro: '#000000 #040205 #0a0509 #12090f #1e0e17 #321622 #4c2432', rojo: '#1a0003 #3c0206 #6e060c #a80c12 #e01a18 #ff4a36 #ff9a80'};
  const amalgama = {acero: '#000000 #050207 #0d030d #1c0616 #3c0c26 #741340 #c0244a', lava: '#1a0230 #6a0f4e #c0142a #ff2416 #ff6418 #ffa336 #ffe2a0', negro: '#000000 #010001 #050107 #0b020e #17041a #2a082c #461048', rojo: '#1a0014 #4a0420 #8c0a26 #c8142a #ff2a2c #ff6a3a #ffb87a'};
  const filo = R => (x, y, w, h, f) => f === 'up' || f === 'down' ? undefined : Math.min(x, w - 1 - x) < 1 ? [...R.rojo[5], 1] : undefined;
  const marco = M => {
    const R = T.paletas;
    for (let i = 0; i < 5; i++) { M.par('riel' + i, 'marco', 20 + i * 40, 38, i % 2, 41, 9, 8, 'acero', {base: 3.2 - i % 2 * .4, llave: 'riel' + i, ribete: {arriba: 1, con: 'pelo'}, dibujo: {north: G(11 + i, 11, (u, v) => .62 - Math.abs(u - .5) * .7)}}); M.par('piso' + i, 'marco', 20 + i * 40, 16, i % 2, 41, 8, 8, 'acero', {base: 2.8 - i % 2 * .4, llave: 'piso' + i, dibujo: {north: G(31 + i, 11, (u, v) => .55 - Math.abs(u - .5) * .7)}}); }
    for (const [x, l, a] of [[64, 15, 10], [92, 19, 16], [122, 14, 20], [150, 17, 24], [178, 11, 28]]) M.par('pua' + x, 'marco', x, 45, 1, 5, l, 4, 'acero', {base: 3.8, rot: [0, 0, -a], piv: [x, 45, 0], llave: 'pua' + l});
    for (const [x, l] of [[30, 7], [70, 10], [110, 8], [150, 11], [186, 7]]) M.par('colmillo' + x, 'marco', x, 17 - l, 1, 5, l, 4, 'acero', {base: 3.4, rot: [0, 0, x * .06], piv: [x, 17, 0], llave: 'colm' + l});
    M.par('tapa', 'marco', 206, 14, -3, 13, 34, 12, 'acero', {base: 3.4, dibujo: {north: G(51, 9, .5)}}); M.par('nudo', 'marco', 206, 22, -8, 18, 18, 6, 'acero', {base: 3.8, rot: [0, 0, 45]}); M.par('nudo_brasa', 'marco', 206, 26, -12, 10, 10, 4, 'rojo', {base: 4, brilla: 1, rot: [0, 0, 45]});
    for (const [a, l, w] of [[0, 40, 7], [26, 30, 6], [-26, 30, 6]]) M.par('diente' + a, 'marco', 214, 31 - w / 2, -2, w, l, 5, 'negro', {base: 3.4, rot: [0, 0, -90 + a], piv: [214, 31, 0], llave: 'dte' + l, dibujo: {todas: filo(R)}});
    M.caja('placa', 'marco', 0, 34, 2, 70, 18, 6, 'acero', {base: 3, dibujo: {north: G(61, 11, .6)}}); M.caja('placa_baja', 'marco', 0, 6, 1, 26, 26, 5, 'acero', {base: 3.4, rot: [0, 0, 45], piv: [0, 19, 0], dibujo: {north: G(63, 9, .6)}});
    M.caja('hueco', 'marco', 0, 24, 0, 1, 1, 1, 'acero', {});
  };
  const tiras = [['lava', {base: 3, brilla: 1, dibujo: {north: (x, y, w, h) => { const c = G(71, 9, 1, 'negro')(x, y, w, h, 'north'); const R = T.paletas; return c && y > 2 && y < h - 2 ? R.lava[1] : R.lava[y < 2 ? 5 : y < 5 ? 4 : y < 9 ? 3 : 2]; }}}], ['negro', {base: 2, dibujo: {north: G(73, 8, .5, 'acero')}}], ['lava', {base: 5, dibujo: {north: (x, y) => T.paletas.lava[y < 3 ? 6 : 5]}}]];
  const adorno = async (proyecto, huesos, k, x, y, w, h, piel) => { await B.abrir(proyecto); if (piel) { Texture.all[0].fromDataURL(piel.toDataURL()); await T.wait(350); } T.pose(null); Canvas.updateAll(); B.solo(...huesos); const c = B.frente(w, h, k, x, y); B.todo(); return c; };
  const yelmo = await adorno('god_deiros', ['cabeza'], 2, 0, 138, 128, 84, globalThis.dei.piel0), dos = await adorno('god_deiros', ['munon', 'cuello_a1', 'cuello_b1'], 1.45, 0, 150, 160, 100, globalThis.dei.piel3), ojo = await adorno('god_deiros_final', ['nucleo', 'aro', 'corona', 'ala_alta_der1', 'ala_alta_izq1'], .6, 0, 196, 300, 124);
  out.push(await B.barra('deiros', acero, marco, tiras, [[yelmo, 192, 0]])); out.push(await B.barra('deiros_1', amalgama, marco, tiras, [[dos, 176, -14]])); out.push(await B.barra('deiros_2', amalgama, marco, tiras, [[ojo, 106, -4]])); B.cerrar('barra'); return out;
})();
