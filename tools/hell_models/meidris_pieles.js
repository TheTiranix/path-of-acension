/* A Meidris la piel y el pelo se le van volviendo corteza: tres pieles. */
globalThis.conPaleta(globalThis.PAL_MEIDRIS, async R => {
  const T = globalThis.taller, M = globalThis.mei, seca = {piel: '#2a2620 #454034 #67604f #8c846e #b3ab93 #d6cfb8 #f2edda', cobre: '#1c1914 #2f2b22 #4c4637 #6d6552 #918974 #b5ad97 #d8d2be', lino: '#3c4438 #59634f #7d876e #9ea78c #bcc3a8 #d6dac4 #eef0e2'}, out = [];
  for (const [i, parte] of [[0, 0], [1, .34], [2, .72]]) { const [t, b] = M.variante(seca, parte, 23), n = 'textures/entity/god/meidris' + (i ? '_' + i : ''); M['piel' + i] = t; out.push(await T.lienzo(n + '.png', t), await T.lienzo(n + '_glowmask.png', b)); } return out;
});
