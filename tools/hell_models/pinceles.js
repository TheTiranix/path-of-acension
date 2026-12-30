/* Pinceles y piezas para modelar adentro de Blockbench. Un pixel por unidad, sombra pintada con paletas de siete tonos y nada de ruido. Se carga despues de blockbench.js. */
(() => {
  const T = globalThis.taller, hex = s => [1, 3, 5].map(i => parseInt(s.slice(i, i + 2), 16));
  const R = T.paletas = Object.fromEntries(Object.entries({
    marfil: '#615c80 #8f88a6 #bbb4c0 #dad5d3 #eeeae0 #faf7ee #ffffff', oro: '#55291b #87491f #b87326 #dc9f36 #f2c557 #fce28a #fff5c6', tela: '#565a88 #7f84ad #a9aecd #cbd0e3 #e3e7f1 #f4f6fb #ffffff',
    celeste: '#131842 #1d2a69 #2b4296 #4268c6 #6b97e4 #a0c8f5 #d8eeff', pluma: '#7d7690 #a49caa #c9c2c4 #e2ddd6 #f2efe6 #fbf9f2 #ffffff', luz: '#f0a848 #ffc766 #ffdc8c #ffecb4 #fff6d6 #fffcf0 #ffffff',
    fuego: '#8e1d12 #c93a12 #ee6a1a #fb9a2c #ffc64e #ffe88c #fffbe0', negro: '#020104 #07050b #0e0a14 #17111f #221a2c #30263c #44384f', acero: '#060508 #100e14 #1b1922 #2a2732 #403b49 #615b6b #928b9c', lava: '#3a0903 #861a05 #d23a08 #ff6a14 #ff9f30 #ffd564 #fff4bc', lona: '#141217 #1f1c23 #2d2932 #3d3843 #504a58 #676070 #847d8c', pelo: '#080506 #120c0e #1e1517 #2d2022 #3f2e2f #563f3e #735650',
    carne: '#2a0508 #4d0c10 #7a171a #a62a28 #c94b40 #e07f69 #f3b79c', violeta: '#0d0416 #1f0a36 #3a1260 #5f1f94 #8b3bc8 #b86cf0 #e3b8ff', hueso: '#4a3a30 #75604c #a08a6c #c4b08c #dfd0ae #f0e6cb #fffaea',
    rojo: '#1c0206 #40060c #720c14 #ab161a #e02a22 #ff5a3a #ffa27a'
  }).map(([k, v]) => [k, v.split(' ').map(hex)]));
  const BAYER = [[0, .5], [.75, .25]], CARA = {up: 1.1, north: 0, south: -0.2, east: -0.5, west: -0.5, down: -1.8};
  /* el tono de un pixel: luz de arriba, filo claro arriba y a los costados, canto oscuro abajo */
  T.tono = (ramp, base, face, x, y, w, h) => {
    let k = base + CARA[face] + (face === 'up' || face === 'down' ? 0 : (0.5 - (y + .5) / h) * 1.5);
    if (w > 2 && h > 2 && face !== 'down') { if (y === 0) k += .9; else if (y === h - 1) k -= .9; else if (x === 0) k += .45; else if (x === w - 1) k -= .45; }
    return R[ramp][Math.max(0, Math.min(6, Math.floor(k + .3 + BAYER[y & 1][x & 1] * .28)))];
  };
  T.modelo = name => {
    newProject(Formats.geckolib_model); Project.name = name; Project.geometry_name = name; Project.model_identifier = name;
    const B = {}, islas = new Map(), cajas = [];
    const M = {
      B, cajas,
      hueso(n, padre, piv, rot) { return B[n] = new Group({name: n, origin: piv, rotation: rot || [0, 0, 0]}).addTo(padre ? B[padre] : undefined).init(); },
      /* centro en x y z, base en y. o: rot, piv, base (tono), ribete {arriba, abajo, lados}, dibujo (por cara), llave (comparte pintura), espejo, sin [caras], brilla, densidad (pixeles por unidad) */
      caja(n, hueso, x, y, z, w, h, d, mat, o = {}) {
        const c = new Cube({name: n, from: [x - w / 2, y, z - d / 2], to: [x + w / 2, y + h, z + d / 2], origin: o.piv || [x, y + h / 2, z], rotation: o.rot || [0, 0, 0], box_uv: false, autouv: 0}).addTo(B[hueso]).init();
        const e = o.densidad || 1, q = {c, mat, o, W: Math.max(1, Math.round(w * e)), H: Math.max(1, Math.round(h * e)), D: Math.max(1, Math.round(d * e))}; cajas.push(q); return c;
      },
      /* de los dos lados: s = 1 derecha, -1 izquierda. Pinta una sola vez */
      par(n, huesos, x, y, z, w, h, d, mat, o = {}) {
        for (const s of [1, -1]) {
          const r = o.rot || [0, 0, 0], p = o.piv; M.caja(n + (s > 0 ? '_der' : '_izq'), Array.isArray(huesos) ? huesos[s > 0 ? 0 : 1] : huesos, s * x, y, z, w, h, d, mat, {...o, rot: [r[0], s * r[1], s * r[2]], piv: p && [s * p[0], p[1], p[2]], llave: o.llave || n, espejo: s < 0});
        }
      },
      /* un cubo largo que va de a hasta b, y una cadena de cubos sobre una curva suave que pasa por los puntos (r: grosor al principio y al final) */
      barra(n, hueso, a, b, w, h, mat, o = {}) {
        const d = b.map((v, i) => v - a[i]), L = Math.hypot(...d) || 1e-6, c = a.map((v, i) => (v + b[i]) / 2), l = L + (o.mas || 0);
        return M.caja(n, hueso, c[0], c[1] - h / 2, c[2], w, h, l, mat, {...o, rot: [-Math.asin(d[1] / L) * 180 / Math.PI, Math.atan2(d[0], d[2]) * 180 / Math.PI, o.giro || 0], piv: c});
      },
      curva(P, n) {
        const Q = [P[0], ...P, P[P.length - 1]], out = [];
        for (let i = 0; i <= n; i++) { let t = i / n * (P.length - 1), j = Math.min(Math.floor(t), P.length - 2); t -= j; const [a, b, c, d] = Q.slice(j, j + 4); out.push(a.map((_, k) => .5 * (2 * b[k] + (c[k] - a[k]) * t + (2 * a[k] - 5 * b[k] + 4 * c[k] - d[k]) * t * t + (3 * b[k] - a[k] - 3 * c[k] + d[k]) * t ** 3))); }
        return out;
      },
      /* o.huesos = [prefijo, padre, cada cuantos tramos]: la parte en huesos encadenados para animarla */
      tubo(n, hueso, P, tramos, r0, r1, mat, o = {}) {
        const C = M.curva(P, tramos); let h = hueso, k = 0;
        for (let i = 0; i < tramos; i++) {
          if (o.huesos && i % o.huesos[2] === 0) { const nuevo = o.huesos[0] + ++k; M.hueso(nuevo, k > 1 ? o.huesos[0] + (k - 1) : o.huesos[1], C[i]); h = nuevo; }
          const r = r0 + (r1 - r0) * (i + .5) / tramos; M.barra(n + i, h, C[i], C[i + 1], r, r * (o.chato || 1), mat, {mas: r * .45, ...o, llave: o.llave ? o.llave + i : undefined});
        }
        return C;
      },
      /* reparte las caras en la textura, las pinta y se las pone a los cubos */
      pintar() {
        let id = 0;
        for (const q of cajas) {
          q.llave = (q.o.llave || 'c' + id++) + '|' + [q.W, q.H, q.D, q.mat].join();
          for (const f of ['north', 'south', 'east', 'west', 'up', 'down']) {
            if ((q.o.sin || []).includes(f)) continue;
            const side = f === 'east' || f === 'west', w = side ? q.D : q.W, h = f === 'up' || f === 'down' ? q.D : q.H, k = q.llave + '|' + f; if (!islas.has(k)) islas.set(k, {w, h, f, q});
          }
        }
        const L = [...islas.values()].sort((a, b) => b.h - a.h || b.w - a.w); let S = 128;
        for (;; S *= 2) { let x = 0, y = 0, row = 0, ok = true; for (const i of L) { if (x + i.w > S) { x = 0; y += row; row = 0; } if (y + i.h > S) { ok = false; break; } i.x = x; i.y = y; x += i.w; row = Math.max(row, i.h); } if (ok) break; }
        M.islas = L; M.lado = S;
        const make = () => { const c = document.createElement('canvas'); c.width = c.height = S; return c; }, base = make(), glow = make();
        const A = base.getContext('2d'), G = glow.getContext('2d'), a = A.createImageData(S, S), g = G.createImageData(S, S);
        M.colorear(a, g, (i, x, y) => M.pixel(i.q, i.f, x, y, i.w, i.h)); A.putImageData(a, 0, 0); G.putImageData(g, 0, 0); Project.texture_width = Project.texture_height = S; M.brillo = glow;
        const t = new Texture({name: name + '.png'}).fromDataURL(base.toDataURL()).add(false); M.textura = t;
        for (const q of cajas) for (const f of ['north', 'south', 'east', 'west', 'up', 'down']) {
          const from = q.o.espejo && f === 'east' ? 'west' : q.o.espejo && f === 'west' ? 'east' : f, i = islas.get(q.llave + '|' + from), F = q.c.faces[f];
          if (!i) { F.texture = null; F.uv = [0, 0, 0, 0]; continue; }
          F.uv = q.o.espejo ? [i.x + i.w, i.y, i.x, i.y + i.h] : [i.x, i.y, i.x + i.w, i.y + i.h]; F.texture = t.uuid;
        }
        Canvas.updateAll(); return [cajas.length + ' cubos', S + ' px'];
      },
      colorear(a, g, color) {
        for (const i of M.islas) for (let y = 0; y < i.h; y++) for (let x = 0; x < i.w; x++) {
          const v = color(i, x, y), p = ((i.y + y) * M.lado + i.x + x) * 4; if (!v) continue; a.data.set([v[0], v[1], v[2], 255], p); if (v[3]) g.data.set([v[0], v[1], v[2], 255], p);
        }
      },
      /* la misma piel con otras paletas ({acero: '#... x7'}), por manchas que cubren una parte (0 a 1). Devuelve [textura, brillo] */
      variante(cambios, parte, semilla, ojos) {
        const nuevas = Object.fromEntries(Object.entries(cambios).map(([k, v]) => [k, v.split(' ').map(hex)])), viejas = Object.fromEntries(Object.keys(nuevas).map(k => [k, R[k]]));
        const suave = (x, y, s) => { const n = (i, j) => T.azar(i, j, s), X = Math.floor(x), Y = Math.floor(y), u = x - X, v = y - Y; return (n(X, Y) * (1 - u) + n(X + 1, Y) * u) * (1 - v) + (n(X, Y + 1) * (1 - u) + n(X + 1, Y + 1) * u) * v; };
        const c = [0, 1].map(() => { const q = document.createElement('canvas'); q.width = q.height = M.lado; return q; }), k = c.map(q => q.getContext('2d')), d = k.map(q => q.createImageData(M.lado, M.lado)); let n = 0;
        for (const i of M.islas) i.n = n++;
        M.colorear(d[0], d[1], (i, x, y) => {
          const cambia = parte >= 1 || suave((x + i.n * 13) / 5, (y + i.n * 7) / 5, semilla) < parte * .9 + .05; if (cambia) Object.assign(R, nuevas); const v = M.pixel(i.q, i.f, x, y, i.w, i.h); if (cambia) Object.assign(R, viejas);
          return i.q.o.ojo && ojos && v ? [...hex(ojos[Math.min(ojos.length - 1, y)]), 1] : v;
        });
        k.forEach((q, i) => q.putImageData(d[i], 0, 0)); return c;
      },
      /* lo mismo que caja, par y tubo pero alrededor de un punto y a otra escala: para repetir una pieza entera */
      marco(c, e = 1) {
        const p = v => v.map((n, i) => c[i] + e * n), o2 = o => ({...o, piv: o.piv && p(o.piv)}), K = {
          caja: (n, h, x, y, z, w, a, d, mat, o = {}) => M.caja(n, h, ...p([x, y, z]), w * e, a * e, d * e, mat, o2(o)),
          par: (n, h, x, y, z, w, a, d, mat, o = {}) => { for (const s of [1, -1]) { const r = o.rot || [0, 0, 0]; K.caja(n + s, h, s * x, y, z, w, a, d, mat, {...o, rot: [r[0], s * r[1], s * r[2]], piv: o.piv && [s * o.piv[0], o.piv[1], o.piv[2]], llave: o.llave || n, espejo: s < 0}); } },
          tubo: (n, h, P, t, r0, r1, mat, o = {}) => M.tubo(n, h, P.map(p), t, r0 * e, r1 * e, mat, o), p
        }; return K;
      },
      pixel(q, f, x, y, w, h) {
        const o = q.o, r = o.ribete, side = f !== 'up' && f !== 'down', d = o.dibujo && (o.dibujo[f] || o.dibujo.todas);
        if (d) { const v = typeof d === 'function' ? d(x, y, w, h, f) : M.mapa(d, x, y, w, h, f, q); if (v !== undefined) return v; }
        if (r && side) {
          const t = r.arriba && y < r.arriba ? [x, y, w, r.arriba] : r.abajo && y >= h - r.abajo ? [x, y - h + r.abajo, w, r.abajo] : r.lados && (x < r.lados || x >= w - r.lados) ? [0, y, 1, h] : null;
          if (t) return T.tono(r.con || 'oro', 3.6, f, ...t);
        }
        return [...T.tono(q.mat, o.base === undefined ? 4 : o.base, f, x, y, w, h), o.brilla ? 1 : 0];
      },
      /* dibujo a mano: filas de letras centradas en la cara. '.' deja lo de abajo, '_' es agujero; cada letra sale de T.letras */
      mapa(d, x, y, w, h, f, q) {
        const rows = d.filas, mw = rows[0].length, ox = d.x === undefined ? Math.floor((w - mw) / 2) : d.x, oy = d.y === undefined ? Math.floor((h - rows.length) / 2) : d.y, ch = (rows[y - oy] || '')[x - ox];
        if (!ch || ch === '.') return undefined; if (ch === '_') return null; const [ramp, k, on] = T.letras[ch]; return [...R[ramp][k], on ? 1 : 0];
      }
    };
    return M;
  };
  /* grietas de fuego: red de quiebres finos, mas abiertos donde donde() se acerca a 1. Siempre iguales para la misma semilla */
  const az = (i, j, s) => { let h = Math.imul(i + 374, 668265263) ^ Math.imul(j + 91, 374761393) ^ Math.imul(s + 7, 1274126177); h = Math.imul(h ^ h >>> 13, 1103515245); return ((h ^ h >>> 16) >>> 0) / 4294967296; };
  T.azar = az;
  T.grietas = (semilla, celda, donde, ramp = 'lava') => (x, y, w, h, f) => {
    const fuerza = typeof donde === 'function' ? donde(x / Math.max(1, w - 1), y / Math.max(1, h - 1), f) : donde; if (fuerza <= 0) return undefined;
    const cx = Math.floor(x / celda), cy = Math.floor(y / celda); let a = 1e9, b = 1e9;
    for (let i = cx - 1; i <= cx + 1; i++) for (let j = cy - 1; j <= cy + 1; j++) { const d = Math.hypot((i + az(i, j, semilla)) * celda - x - .5, (j + az(j, i, semilla + 31)) * celda - y - .5); if (d < a) { b = a; a = d; } else if (d < b) b = d; }
    const e = (b - a) / fuerza; return e < .55 ? [...R[ramp][fuerza > 1.1 ? 5 : 4], 1] : e < 1.05 ? [...R[ramp][3], 1] : e < 1.6 ? [...R[ramp][2], 1] : e < 2.1 ? [...R[ramp][0], 0] : undefined;
  };
  /* tela o pelo que se deshilacha abajo: tiras de largo desparejo */
  T.jirones = (semilla, ancho, largo, ramp, tono, borde) => (x, y, w, h, f) => {
    if (f === 'up' || f === 'down') return undefined; const i = Math.floor(x / ancho), u = (x % ancho + .5) / ancho, fin = h * (1 - largo * az(i, 3, semilla)) - Math.abs(u - .5) * ancho * 1.6; if (y > fin) return null;
    if (borde && y > fin - 1.5) return [...R[borde][3], borde === 'lava' ? 1 : 0]; return T.tono(ramp, tono - (u < .2 ? 1 : 0) + (az(i, 5, semilla) - .5) * 1.2, f, x, y, w, h);
  };
  T.cadena = (x, y, w) => { const k = y % 6, c = Math.abs(x - (w - 1) / 2); return k < 4 ? c > .6 || k === 0 || k === 3 ? c < 2 ? R.acero[k === 0 ? 6 : 4] : null : null : c < .6 ? R.acero[5] : null; };
  /* letra: paleta, tono, si brilla */
  T.letras = {o: ['oro', 0], d: ['oro', 1], g: ['oro', 3], h: ['oro', 5], H: ['oro', 6], L: ['luz', 5, 1], l: ['luz', 2, 1], w: ['marfil', 6], m: ['marfil', 3], s: ['marfil', 1], n: ['negro', 1], b: ['celeste', 2, 1], c: ['celeste', 4, 1], B: ['celeste', 0], f: ['fuego', 2, 1], F: ['fuego', 4, 1], r: ['rojo', 4, 1], R: ['rojo', 5, 1], k: ['acero', 0], K: ['acero', 2], a: ['acero', 5], V: ['lava', 4, 1], v: ['lava', 2, 1], y: ['hueso', 4], Y: ['hueso', 2]};
  /* animacion: {hueso: {rotation: [[t, x, y, z], ...], position: [...], scale: [...]}} */
  T.anima = (name, largo, bucle, huesos) => {
    const a = new Animation({name, length: largo, loop: bucle ? 'loop' : bucle === null ? 'hold' : 'once', snapping: 40}).add(false);
    for (const [h, canales] of Object.entries(huesos)) {
      const g = T.grupo(h); if (!g) throw new Error('no hay hueso ' + h); const b = a.getBoneAnimator(g);
      for (const [canal, ks] of Object.entries(canales)) for (const [t, x, y, z] of ks) b.addKeyframe({channel: canal, time: t, interpolation: bucle ? 'linear' : 'catmullrom', data_points: [{x, y, z}]});
    }
    return a;
  };
  /* vaiven parejo para los bucles */
  T.vaiven = (largo, eje, fase = 0, base = [0, 0, 0], vueltas = 1) => { const n = Math.max(12, Math.round(largo * 6)) * vueltas, out = []; for (let i = 0; i <= n; i++) { const s = Math.sin(Math.PI * 2 * (vueltas * i / n + fase)); out.push([+(largo * i / n).toFixed(3), ...eje.map((v, j) => +(base[j] + v * s).toFixed(2))]); } return out; };
  return 'pinceles listos';
})();
