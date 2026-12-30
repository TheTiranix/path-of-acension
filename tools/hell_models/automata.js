/* Los engranajes del Autómata: acero negro con aros de neon, uno por hombro y dos que engranan en la espalda, y el nucleo del pecho. El cero es la linea de los hombros, en el medio del cuerpo. */
globalThis.automata = async () => {
  const T = taller; T.paletas.neon = ['#053640', '#08687a', '#0fa6b8', '#1fe0ea', '#6cfcf6', '#bafffb', '#ffffff'].map(s => [1, 3, 5].map(i => parseInt(s.slice(i, i + 2), 16)));
  const M = T.modelo('automata_engranajes'), Z = (a) => [0, 0, a];
  const rueda = (h, c, R, dientes, grueso) => {
    const [x, y, z] = c, lado = R * Math.tan(Math.PI / 8) * 2;
    for (let i = 0; i < 4; i++) M.caja(h + '_disco' + i, h, x, y - lado / 2, z, R * 2, lado, grueso, 'negro', {rot: Z(i * 45), piv: c, base: 3.4, llave: h + '_disco', densidad: 5});
    for (let i = 0; i < dientes; i++) M.caja(h + '_diente' + i, h, x, y + R - .35, z, R * .42, R * .42, grueso * .86, 'acero', {rot: Z(i * 360 / dientes), piv: c, base: 2.6, llave: h + '_diente', densidad: 5});
    const r = R * .70, l = r * Math.tan(Math.PI / 8) * 2 + .12;
    for (let i = 0; i < 8; i++) M.caja(h + '_aro' + i, h, x, y + r - .22, z, l, .44, grueso + .36, 'neon', {rot: Z(i * 45), piv: c, base: 3.7, brilla: true, llave: h + '_aro', densidad: 4});
    for (let i = 0; i < 4; i++) M.caja(h + '_rayo' + i, h, x, y + R * .30, z, R * .16, R * .36, grueso + .2, 'neon', {rot: Z(i * 90 + 45), piv: c, base: 3.6, brilla: true, llave: h + '_rayo', densidad: 4});
    M.caja(h + '_buje', h, x, y - R * .27, z, R * .54, R * .54, grueso + .7, 'acero', {rot: Z(45), piv: c, base: 3, llave: h + '_buje', densidad: 5});
    M.caja(h + '_ojo', h, x, y - R * .13, z, R * .26, R * .26, grueso + 1, 'neon', {piv: c, base: 4.8, brilla: true, llave: h + '_ojo', densidad: 5});
  };
  M.hueso('hombro_der', null, [6.4, 2.1, -.2]); rueda('hombro_der', [6.4, 2.1, -.2], 2.9, 10, 1.5);
  M.hueso('hombro_izq', null, [-6.4, 2.1, -.2]); rueda('hombro_izq', [-6.4, 2.1, -.2], 2.9, 10, 1.5);
  M.hueso('espalda', null, [1.2, -3.4, 3.1]); rueda('espalda', [1.2, -3.4, 3.1], 3.3, 12, 1.2);
  M.hueso('espalda_chica', null, [-2.7, -7.6, 3.1]); rueda('espalda_chica', [-2.7, -7.6, 3.1], 1.9, 8, 1.2);
  M.hueso('nucleo', null, [0, -4, -2.4]);
  M.caja('marco', 'nucleo', 0, -6.2, -2.45, 4.4, 4.4, .9, 'negro', {rot: Z(45), piv: [0, -4, -2.45], base: 3.4, densidad: 4});
  M.caja('luz', 'nucleo', 0, -5.3, -2.7, 2.6, 2.6, 1, 'neon', {rot: Z(45), piv: [0, -4, -2.7], base: 4.2, brilla: true, densidad: 4});
  for (const s of [1, -1]) M.caja('cable' + s, 'nucleo', s * 2.9, -4.25, -2.3, 2.2, .5, .5, 'neon', {base: 3.4, brilla: true, llave: 'cable'});
  return M;
};
