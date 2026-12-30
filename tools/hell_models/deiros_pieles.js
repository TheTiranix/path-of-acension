/* Las cuatro pieles de Deiros: de acero negro a la amalgama negra, roja, violeta y naranja, con los ojos cada vez mas rojos. */
(async () => {
  const T = globalThis.taller, M = globalThis.dei, amalgama = {
    acero: '#000000 #040106 #0a020a #180512 #360a22 #6a1038 #b81f44', lava: '#1a0230 #56108a #b0102c #ff1e14 #ff5418 #ff9430 #ffd890', pelo: '#020003 #070109 #10030e #1e061c #38103a #5c1a62 #8c30a0', lona: '#030104 #08020b #110416 #1f0828 #34103e #501a5e #7a2c8c',
    negro: '#000000 #000000 #040006 #0a010c #160418 #260828 #3e1040', hueso: '#1a0a10 #3a1a1c #6a3a30 #93604a #b88a68 #d8b48c #f0dcb8', carne: '#1a0014 #3c0420 #6c0a26 #a0142a #d02a2c #f0602e #ffa85a'
  }, out = [];
  for (const [i, parte, ojos] of [[0, 0, null], [1, .32, ['#ffb060', '#ff7a30', '#ff5a1e']], [2, .66, ['#ff6a40', '#ff3414', '#f01c08']], [3, 1, ['#ff4a30', '#ff1206', '#e00000']]]) {
    const [t, b] = M.variante(amalgama, parte, 17, ojos), n = 'textures/entity/god/deiros' + (i ? '_' + i : ''); M['piel' + i] = t; out.push(await T.lienzo(n + '.png', t), await T.lienzo(n + '_glowmask.png', b));
  }
  return out;
})();
