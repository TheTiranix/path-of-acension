/* Las animaciones del arcangel. En Blockbench +x lleva el brazo hacia adelante y +z levanta lo que esta a la derecha (a la izquierda, al reves). */
(() => {
  const T = globalThis.taller, V = T.vaiven, LADO = [['_der', 1], ['_izq', -1]]; Animation.all.slice().forEach(a => a.remove(false));
  const gira = (L, eje, vueltas) => [[0, 0, 0, 0], [L, ...eje.map(v => v * 360 * vueltas)]];
  const vida = (L, k, inclina = 0, vueltas = 1) => {
    const o = {
      raiz: {position: V(L, [0, 1.8 * k, 0], .25, [0, 7, 0]), rotation: V(L, [.8, 0, 0], 0, [-inclina, 0, 0])}, cuerpo: {rotation: V(L, [1, 0, .8])}, cabeza: {rotation: V(L, [1.4, 2.4, 0], .2, [inclina * .6, 0, 0])},
      falda: {rotation: V(L, [2.4, 0, 1.2], .1, [-inclina * .5, 0, 0])}, falda_baja: {rotation: V(L, [4, 0, 1.6], -.1, [-inclina * .4, 0, 0])}, halo: {rotation: gira(L, [0, 0, 1], vueltas / 6)}, rueda: {rotation: gira(L, [0, 1, 0], vueltas)},
      brazo_der: {rotation: V(L, [1.6, 0, .8])}, brazo_izq: {rotation: V(L, [2.4, 0, 1.4], .4)}
    };
    for (const [l, s] of LADO) for (const [n, a, f] of [['alta', 3.4, .1], ['media', 7, 0], ['baja', 3, .3]]) {
      o[`ala_${n}${l}1`] = {rotation: V(L, [0, -s * a * .6 * k, s * a * k], f)}; o[`ala_${n}${l}2`] = {rotation: V(L, [0, -s * a * .4 * k, s * a * .8 * k], f - .13)};
    }
    return o;
  };
  const golpe = (L, cosas) => { const o = vida(L, .6, 0, L / 8); for (const [h, ks] of Object.entries(cosas)) o[h] = {...o[h], rotation: ks}; return o; }, q = (...ks) => [[0, 0, 0, 0], ...ks];
  /* las posturas del brazo de la espada, en angulos propios: la de reposo es la de guardia, con la espada plantada adelante */
  const REPOSO = {brazo_der: [20, 0, -6], antebrazo_der: [62, 0, -10], espada: [-82, 0, 0]}, POSE = {
    guardia: REPOSO, alto: {brazo_der: [84, 0, 16], antebrazo_der: [46, 0, -8], espada: [74, 0, 0]}, junta: {brazo_der: [36, 0, -14], antebrazo_der: [84, 0, -12], espada: [-40, 0, 0]},
    carga: {brazo_der: [160, 0, 24], antebrazo_der: [42, 0, 0], espada: [62, 0, 0]}, corte: {brazo_der: [66, 0, -26], antebrazo_der: [20, 0, -6], espada: [26, 0, 0]}, fin: {brazo_der: [28, 0, -38], antebrazo_der: [18, 0, -10], espada: [16, 0, 0]}
  };
  const suma = (h, p) => POSE[p][h].map((v, i) => v - REPOSO[h][i]), arma = (...ks) => Object.fromEntries(Object.keys(REPOSO).map(h => [h, ks.map(([t, p]) => [t, ...suma(h, p)])]));
  const enAlto = (L, o) => { for (const [h, v] of [['brazo_der', [2, 0, 1]], ['antebrazo_der', [1.4, 0, 0]], ['espada', [1.6, 0, 1.2]]]) o[h] = {rotation: V(L, v, .15, suma(h, 'alto'))}; return o; };
  const abre = (t0, t1, L, y, z) => Object.fromEntries(LADO.map(([l, s]) => [`ala_media${l}1`, q([t0, 0, -s * y, s * z], [t1, 0, -s * y, s * z], [L, 0, 0, 0])]));
  T.anima('animation.arcangel.vigilar', 8, true, vida(8, 1)); T.anima('animation.arcangel.volar', 1.6, true, enAlto(1.6, vida(1.6, 2.6, 24, 1))); T.anima('animation.arcangel.combate', 3.2, true, enAlto(3.2, vida(3.2, 1.6, 6, 1)));
  T.anima('animation.arcangel.advertir', 3, false, golpe(3, {brazo_izq: q([.5, 56, 0, 4], [2.4, 56, 0, 4], [3, 0, 0, 0]), antebrazo_izq: q([.5, 78, 0, 0], [2.4, 78, 0, 0], [3, 0, 0, 0]), cabeza: q([.5, -8, 0, 0], [2.4, -8, 0, 0], [3, 0, 0, 0]), ...abre(.6, 2.3, 3, 8, 16)}));
  T.anima('animation.arcangel.alzar', 1, false, golpe(1, {...arma([0, 'guardia'], [.22, 'junta'], [.6, 'alto'], [1, 'alto']), cuerpo: q([.22, -8, 14, 0], [.6, 8, -8, 0], [1, 0, 0, 0]), cabeza: q([.22, -10, 0, 0], [.6, 8, 0, 0], [1, 0, 0, 0]), ...abre(.6, .8, 1, -10, 30)}));
  T.anima('animation.arcangel.castigar', 1.1, false, golpe(1.1, {...arma([0, 'alto'], [.32, 'carga'], [.52, 'corte'], [.7, 'fin'], [1.1, 'alto']), cuerpo: q([.32, 10, -26, 0], [.52, -16, 26, 0], [.7, -14, 30, 0], [1.1, 0, 0, 0]), ...abre(.32, .5, 1.1, -14, 24)}));
  return Animation.all.map(a => a.name + ' ' + a.length);
})();
