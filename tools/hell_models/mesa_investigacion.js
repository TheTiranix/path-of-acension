/* La mesa de investigacion: escritorio de madera oscura con patas torneadas, un libro abierto, papeles, tintero con pluma y una lupa de bronce con brazo. Un bloque de lado, el norte es el frente. */
globalThis.mesaInvestigacion = async () => {
  const T = taller, hex = s => s.split(' ').map(c => [1, 3, 5].map(i => parseInt(c.slice(i, i + 2), 16)));
  Object.assign(T.paletas, {madera: hex('#2a170d #3f2414 #57331c #6f4526 #875833 #a06d43 #b98557'), clara: hex('#4d3018 #6b4524 #875b31 #a37341 #bb8a52 #d0a267 #e2ba80'), papel: hex('#8f7a55 #ad976d #c8b388 #dcc9a0 #ebdcb8 #f6ecd0 #fffaea'), cuero: hex('#1c0a10 #34121c #521c2a #702838 #8f3a4a #ab5563 #c67a84'), vidrio: hex('#0d3b44 #17606c #2a8d9a #4ab8c2 #7fdbe0 #b8f3f3 #effffe'), tinta: hex('#05070f #0a1022 #101a38 #1a2a55 #2a4078 #46629e #7f98c8')});
  const M = T.modelo('research_table'); M.hueso('mesa', null, [0, 0, 0]); const D = {densidad: 2};
  const renglones = (x, y, w, h, f) => f === 'up' && w > 6 && x > 0 && x < w - 1 && y > 1 && y < h - 2 && y % 2 === 0 && (x * 7 + y * 5) % 9 > 1 ? [...T.paletas.papel[0], 0] : undefined;
  const veta = (x, y, w, h, f) => f === 'up' && y % 8 === 7 ? [...T.paletas.madera[1], 0] : undefined;
  M.caja('tapa', 'mesa', 0, 10.5, 0, 16, 1.5, 16, 'madera', {...D, base: 3.6, dibujo: {todas: veta}});
  M.caja('faja', 'mesa', 0, 8.5, 0, 14, 2, 14, 'madera', {...D, base: 2.4});
  M.caja('cajon', 'mesa', 0, 8.8, -7.1, 7, 1.5, .4, 'clara', {...D, base: 3.4}); M.caja('tirador', 'mesa', 0, 9.2, -7.4, 1.5, .5, .4, 'oro', {...D, base: 3.6});
  for (const a of [1, -1]) for (const b of [1, -1]) { M.caja('pata' + a + b, 'mesa', a * 6, 0, b * 6, 2, 8.5, 2, 'madera', {...D, base: 2.8, llave: 'pata'}); M.caja('pie' + a + b, 'mesa', a * 6, 0, b * 6, 3, 1.5, 3, 'madera', {...D, base: 2.2, llave: 'pie'}); M.caja('nudo' + a + b, 'mesa', a * 6, 5, b * 6, 2.6, 1, 2.6, 'oro', {...D, base: 2.6, llave: 'nudo'}); }
  M.caja('estante', 'mesa', 0, 2.5, 0, 12, 1, 12, 'clara', {...D, base: 2.8});
  let x = -5; for (const [w, h, p] of [[1.5, 4, 'cuero'], [1, 4.5, 'tinta'], [2, 3.5, 'vidrio'], [1.5, 4.5, 'cuero'], [1, 4, 'oro']]) { M.caja('tomo' + x, 'mesa', x + w / 2, 3.5, .5, w, h, 5, p, {...D, base: 2.8}); x += w; }
  M.caja('rollo_a', 'mesa', 3, 3.5, -1, 1.5, 1.5, 7, 'papel', {...D, base: 3.6}); M.caja('rollo_b', 'mesa', 4.5, 3.5, 1, 1.5, 1.5, 7, 'papel', {...D, base: 3.2});
  M.caja('lomo', 'mesa', -1.5, 12, -1.5, 11, .5, 7.5, 'cuero', {...D, base: 3});
  M.caja('hoja_izq', 'mesa', -4.1, 12.4, -1.5, 5, .7, 6.5, 'papel', {...D, base: 4.4, dibujo: {todas: renglones}, rot: [0, 0, 0]});
  M.caja('hoja_der', 'mesa', 1.1, 12.4, -1.5, 5, .7, 6.5, 'papel', {...D, base: 4.4, dibujo: {todas: renglones}});
  M.caja('cinta', 'mesa', -1.5, 12.5, -4.9, .6, .7, 1.8, 'rojo', {...D, base: 4});
  M.caja('papel_a', 'mesa', 3.6, 12.02, 5, 5.5, .15, 4.5, 'papel', {...D, base: 3.8, dibujo: {todas: renglones}, rot: [0, 22.5, 0]});
  M.caja('papel_b', 'mesa', -4.4, 12.02, 5, 5, .1, 3.6, 'papel', {...D, base: 4.2, dibujo: {todas: renglones}, rot: [0, -22.5, 0]});
  M.caja('tintero', 'mesa', 6, 12, -5.6, 2, 1.6, 2, 'tinta', {...D, base: 3}); M.caja('boca', 'mesa', 6, 13.6, -5.6, 1.2, .4, 1.2, 'oro', {...D, base: 3.4});
  M.caja('pluma', 'mesa', 6, 13.6, -5.6, .4, 4.6, 1.2, 'papel', {...D, base: 4.6, rot: [0, 0, -22.5], piv: [6, 13.6, -5.6]});
  M.caja('base_lupa', 'mesa', 6, 12, 1.5, 2.6, .6, 2.6, 'oro', {...D, base: 3}); M.caja('brazo', 'mesa', 6, 12.6, 1.5, .7, 3.4, .7, 'oro', {...D, base: 3}); M.caja('codo', 'mesa', 4.6, 15.6, 1.5, 3.4, .6, .6, 'oro', {...D, base: 3.4});
  M.caja('aro', 'mesa', 1.8, 15.4, 1.5, 3.2, .8, 3.2, 'oro', {...D, base: 3.2}); M.caja('lente', 'mesa', 1.8, 15.5, 1.5, 2.2, .9, 2.2, 'vidrio', {...D, base: 4.4});
  return M;
};
