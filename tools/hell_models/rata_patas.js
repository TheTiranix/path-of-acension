/* Las patas de la rata humana: cuatro huesos sueltos, cada uno con el cero en la muñeca o el tobillo. La mano cuelga para abajo con los dedos abiertos; el pie, largo y chato, apoya con los dedos adelante (-z). */
globalThis.rataPatas = async () => {
  const T = taller; T.paletas.rosa = ['#4a2226', '#7a3c3e', '#a85e5a', '#cf8a80', '#e6aca0', '#f4cdbf', '#fde6da'].map(s => [1, 3, 5].map(i => parseInt(s.slice(i, i + 2), 16)));
  const M = T.modelo('rata_patas'), D = 6;
  for (const s of [1, -1]) {
    const h = s > 0 ? 'mano_der' : 'mano_izq', p = s > 0 ? 'pie_der' : 'pie_izq'; M.hueso(h, null, [0, 0, 0]); M.hueso(p, null, [0, 0, 0]);
    /* mano: muñeca, palma y cuatro dedos finos con uña; el pulgar es un muñon */
    M.caja(h + '_muneca', h, 0, -.9, 0, 1.9, 1.3, 1.3, 'rosa', {base: 3.1, densidad: D, llave: 'muneca'});
    M.caja(h + '_palma', h, 0, -2.5, 0, 2.5, 1.8, 1.25, 'rosa', {base: 3.6, densidad: D, llave: 'palma'});
    for (let i = 0; i < 4; i++) {
      const x = (i - 1.5) * .68, giro = (i - 1.5) * 9, largo = [1.5, 1.95, 1.95, 1.45][i], piv = [x, -2.3, 0];
      M.caja(h + '_dedo' + i, h, x, -2.3 - largo, 0, .5, largo, .55, 'rosa', {rot: [-6, 0, giro], piv, base: 3.9, densidad: D, llave: 'dedo' + i});
      M.caja(h + '_nudo' + i, h, x, -2.3 - largo * .58, -.06, .6, .34, .62, 'rosa', {rot: [-6, 0, giro], piv, base: 4.6, densidad: D, llave: 'nudo'});
      M.caja(h + '_una' + i, h, x, -2.3 - largo - .62, -.05, .24, .74, .3, 'acero', {rot: [-16, 0, giro], piv: [x, -2.3 - largo, 0], base: 3.6, densidad: D, llave: 'una'});
    }
    M.caja(h + '_pulgar', h, s * -1.25, -2.0, -.25, .5, .9, .5, 'rosa', {rot: [-20, 0, s * -38], piv: [s * -1.2, -1.3, -.2], base: 3.8, densidad: D, llave: 'pulgar'});
    /* pie: talon, empeine largo que baja hacia adelante y cinco dedos */
    M.caja(p + '_tobillo', p, 0, -.7, .3, 1.8, 1.3, 1.8, 'rosa', {base: 3.1, densidad: D, llave: 'tobillo'});
    M.caja(p + '_talon', p, 0, -1.6, .9, 1.7, 1.15, 1.7, 'rosa', {base: 3.3, densidad: D, llave: 'talon'});
    M.caja(p + '_empeine', p, 0, -1.55, -1.5, 2.1, .95, 3.6, 'rosa', {rot: [5, 0, 0], piv: [0, -1.6, .2], base: 3.7, densidad: D, llave: 'empeine'});
    for (let i = 0; i < 5; i++) {
      const x = (i - 2) * .52, giro = (i - 2) * -8, largo = [1.2, 1.9, 2.1, 1.9, 1.2][s > 0 ? i : 4 - i], z = -3.1, piv = [x, -1.4, z];
      M.caja(p + '_dedo' + i, p, x, -1.6, z - largo / 2, .44, .5, largo, 'rosa', {rot: [0, giro, 0], piv, base: 3.9, densidad: D, llave: 'dedop' + largo});
      M.caja(p + '_una' + i, p, x, -1.58, z - largo - .3, .22, .28, .8, 'acero', {rot: [0, giro, 0], piv, base: 3.6, densidad: D, llave: 'unap'});
    }
  }
  return M;
};
