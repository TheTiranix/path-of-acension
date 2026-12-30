/* Los ojos de Nythros: dieciseis clases, cada una con los colores de un ojo de End Remastered (dibujados a mano, no son sus texturas). [borde, blanco, blanco claro, iris, brillo, pupila] y forma de la pupila. */
globalThis.OJOS = [
  ['negro', '#01050c #04142a #0a2c4c #2f6f9c #8fd0ee #000000', 'rendija'], ['frio', '#003a42 #1b8c96 #45c2ce #b1ecf2 #ffffff #00343a', 'cruz'], ['corrupto', '#141c18 #37453f #575f5b #94a49c #d8e4dc #0a0f0c', 'punto'], ['criptico', '#1c1200 #513c03 #68b042 #d0e45a #f5ff8f #241800', 'rendija'],
  ['maldito', '#080010 #1a0231 #2d0355 #8a2ee0 #d29cff #05000a', 'doble'], ['malvado', '#0c0070 #1900e3 #6256e9 #f08a19 #edfb74 #12006a', 'rendija'], ['exotico', '#0a3050 #2973af #7bcfeb #c62a37 #ff9a8a #2a0408', 'acostada'], ['guardian', '#4a1c1c #9d4747 #e9a1a1 #fff0ee #ffffff #5c1010', 'punto'],
  ['perdido', '#2a0008 #7d0b21 #a60828 #fe1242 #ff9ab0 #1a0004', 'rendija'], ['magico', '#002024 #00555c #008f9b #66d5b7 #dcfff2 #00282c', 'cruz'], ['nether', '#120004 #2f1015 #522d34 #ff6a00 #ffd32e #1a0400', 'rendija'], ['viejo', '#2a1c04 #6a490f #ad800a #e1a713 #ffe890 #1e1402', 'acostada'],
  ['bribon', '#002812 #005527 #049d35 #13bf4a #b0ffc8 #00200e', 'doble'], ['muerto', '#4a544c #a4bbaa #c9edd1 #7c8a80 #ffffff #20281f', 'punto'], ['bruja', '#30003c #6b0380 #c28dcc #890ea2 #f4d3fb #24002c', 'rendija'], ['wither', '#3a4152 #95a0ba #e2e6ee #20242e #ffffff #050608', 'punto']
].map(([n, c, p]) => ({n, c: c.split(' ').map(h => [1, 3, 5].map(i => parseInt(h.slice(i, i + 2), 16))), p}));
/* dibuja un ojo del tamaño que sea en la cara de adelante: almendra, iris redondo y pupila. Lo de afuera de la almendra es agujero */
globalThis.ojoDibujo = (k, redondo = 0) => (x, y, w, h, f) => {
  const O = globalThis.OJOS[k % 16], u = (x + .5 - w / 2) / (w / 2), v = (y + .5 - h / 2) / (h / 2), borde = redondo ? Math.hypot(u, v) : Math.abs(v) / Math.max(.02, 1 - u * u * .96), r = Math.hypot((x + .5 - w / 2), (y + .5 - h / 2)) / (h / 2), px = Math.max(1, h / 9);
  if (borde > 1) return null; const on = c => [...c, 1]; if (borde > 1 - 2.2 / h && !redondo || redondo && borde > .88) return [...O.c[0], 0];
  const dx = Math.abs(x + .5 - w / 2), dy = Math.abs(y + .5 - h / 2), pup = {rendija: dx < px * .8 && dy < h * .3, acostada: dy < px * .8 && dx < h * .3, punto: Math.hypot(dx, dy) < h * .15, cruz: dx < px * .7 && dy < h * .26 || dy < px * .7 && dx < h * .26, doble: Math.abs(dx - h * .13) < px * .7 && dy < h * .17}[O.p];
  if (r < .66 && pup) return [...O.c[5], 0]; if (r < .66) return on(r > .52 ? O.c[1] : y < h * .4 && x < w / 2 && r < .5 && r > .3 ? O.c[4] : O.c[3]); return on(Math.abs(u) > .72 ? O.c[1] : O.c[2]);
};
