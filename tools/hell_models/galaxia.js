/* La pintura de galaxia de Pater: nebulosa en tonos planos, hilos de luz dorada y estrellas. */
(() => {
  const T = globalThis.taller, hex = s => s.split(' ').map(h => [1, 3, 5].map(i => parseInt(h.slice(i, i + 2), 16)));
  globalThis.PAL_PATER = {
    cosmos: hex('#04051a #0a0e34 #171d5c #2c2f8c #4b48bc #7f78e4 #c4c0ff'), nebula: hex('#1c0a3a #3c1464 #6c2490 #a83cb0 #e066b8 #ff9cc4 #ffdcec'), brasa: hex('#5a2408 #96460c #d07818 #f4a834 #ffd060 #ffe9a0 #fffbe6'),
    piel: hex('#54342e #84543f #ae7c60 #cc9c7c #e2bb98 #f3d9bd #fff2e2'), cana: hex('#6a7294 #969fbc #bcc6da #dae2ee #eef3fa #fbfdff #ffffff'), marfil: hex('#686a92 #9698b6 #c0c1d0 #dfdedf #f2efe6 #fcf9f0 #ffffff'), oro: hex('#55291b #87491f #b87326 #dc9f36 #f2c557 #fce28a #fff5c6'), luz: hex('#f0a848 #ffc766 #ffdc8c #ffecb4 #fff6d6 #fffcf0 #ffffff')
  };
  const suave = (x, y, s) => { const n = (i, j) => T.azar(i, j, s), X = Math.floor(x), Y = Math.floor(y), u = x - X, v = y - Y, a = u * u * (3 - 2 * u), b = v * v * (3 - 2 * v); return (n(X, Y) * (1 - a) + n(X + 1, Y) * a) * (1 - b) + (n(X, Y + 1) * (1 - a) + n(X + 1, Y + 1) * a) * b; };
  /* n: semilla; o.hilos (cuanta luz), o.corte (funcion que devuelve true donde hay agujero), o.claro (sube los tonos), o.ribete: alto del borde dorado de abajo */
  globalThis.galaxia = (n, o = {}) => (x, y, w, h, f) => {
    if (o.corte && o.corte(x, y, w, h, f)) return null; const R = T.paletas, X = x + n * 13, Y = y + n * 7, a = suave(X / 9, Y / 12, 3) * .65 + suave(X / 4, Y / 5, 5) * .35, b = suave(X / 12, Y / 10, 11) * .7 + suave(X / 5, Y / 4, 13) * .3, e = T.azar(X, Y, 21);
    if (o.ribete && y >= h - o.ribete) return [...R.oro[y === h - 1 ? 2 : 4], y === h - 1 ? 0 : 1]; if (e > .991) return [255, 255, 255, 1]; if (e > .978) return [...R.cosmos[6], 1]; if (e > .97) return [...R.brasa[5], 1];
    const hilo = Math.abs(((X * .7 + Math.sin(Y * .11 + n) * 5 + Y * .28) % 19 + 19) % 19 - 9.5), t = (o.hilos === undefined ? .5 : o.hilos); if (hilo < .55 && a > 1 - t) return [...R.brasa[a > .7 ? 5 : 4], 1]; if (hilo < 1.4 && a > 1.12 - t) return [...R.brasa[2], 1];
    const k = Math.max(0, Math.min(5, Math.floor(a * 5.6 - .7 + (o.claro || 0) + (y < 1 ? 1 : 0)))); return b > .62 ? [...R.nebula[Math.min(5, k + (b > .74 ? 1 : 0))], b > .72 ? 1 : 0] : [...R.cosmos[k], k > 3 ? 1 : 0];
  };
  globalThis.conPaleta = async (pal, f) => { const R = T.paletas, antes = {...R}; Object.assign(R, pal); try { return await f(R); } finally { Object.keys(pal).forEach(k => { if (!(k in antes)) delete R[k]; }); Object.assign(R, antes); } };
})();
