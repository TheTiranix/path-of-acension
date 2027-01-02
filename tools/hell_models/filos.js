/* Mide por donde pasa cada arma en cada golpe y lo deja en data/tcorigenes/god_blades/<modelo>.json: con eso el servidor sabe cuando toca a alguien (boss/Blades).
   Se corre con el modelo abierto y animado: await taller.corre('filos'); await filos('pater'). armas: [hueso, mango, punta] medidos desde el pivote del hueso, en unidades del modelo. */
globalThis.FILOS = {
  pater: {armas: [['espada_der', [0, -12, 0], [0, -71, 0]], ['espada_izq', [0, -12, 0], [0, -71, 0]]], actos: ['combo', 'giro', 'aplastar']},
  deiros: {armas: [['espada', [0, -16, 0], [0, -118, 0]]], actos: ['tajo', 'golpe', 'pasada']}, deiros_garra: {modelo: 'deiros', armas: [['mano_izq', [0, 0, 0], [0, -24, 0]]], actos: ['garra']},
  deiros_final: {armas: [['espada', [0, -18, 0], [0, -117, 0]]], actos: ['espadazo']},
  nythros: {armas: [['espada', [0, -11, 0], [0, -76, -7]]], actos: ['tajo']},
  nythros_final: {armas: [['espada', [0, -20, 0], [0, -154, -16]], ['baston', [0, -95, 0], [0, 110, 0]]], actos: ['latigazo']},
  luna: {armas: [0, 1, 2, 3].map(i => ['media' + i, [-9, 0, 0], [9, 0, 0]]), actos: ['corte']}, luna_garras: {modelo: 'luna', armas: [['mano_der', [0, 0, 0], [0, -17, 0]], ['mano_izq', [0, 0, 0], [0, -17, 0]]], actos: ['garras']},
  luna_final: {armas: [['mano_der', [10, -2, -2], [56, -17, -14]], ['mano_izq', [-10, -2, -2], [-56, -17, -14]]], actos: ['zarpazo']},
  meidris: {armas: [['arco', [0, -46, 0], [0, 46, 0]]], actos: ['golpe']},
  filis: {armas: [['mano_der', [0, 0, 0], [0, -14, 0]]], actos: ['palma']},
  filis_final: {armas: [['mano_der', [0, 0, 14], [0, 0, -40]], ['mano_izq', [0, 0, 14], [0, 0, -40]]], actos: ['aplauso']},
  meidris_final: {armas: [['mano_der', [0, 0, 0], [34, 16, -42]], ['mano_izq', [0, 0, 0], [-34, 16, -42]]], actos: ['zarpazo']},
  pater_final: {armas: [['espada_der', [0, -21, 0], [0, -137, 0]], ['espada_izq', [0, -21, 0], [0, -137, 0]]], actos: ['tijera']}
};
globalThis.filos = async nombre => { const T = globalThis.taller, F = globalThis.FILOS[nombre], o = {}; for (const a of F.actos) o[a] = T.filo(a, F.armas).map(t => t.flat()); await T.post('god_blades/' + nombre + '.json', JSON.stringify(o)); return Object.entries(o).map(([k, v]) => k + ' ' + v.length); };
