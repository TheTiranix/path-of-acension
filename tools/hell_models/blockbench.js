/* El taller adentro de Blockbench. Se carga con: eval(await (await fetch('http://127.0.0.1:8794/tools/hell_models/blockbench.js')).text())
   Todo modelo se arma, se anima, se revisa y se exporta aca: el juego usa lo que sale de taller.exportar. */
globalThis.carga = async () => { const b = "http:/" + "/127.0.0.1:8794/tools/hell_models/", una = async f => (0, eval)(await (await fetch(b + f + ".js?" + Date.now())).text()); for (const f of ["blockbench", "pinceles", "galaxia", "cara"]) await una(f); globalThis.taller.corre = una; globalThis.taller.limpia = () => ModelProject.all.slice().forEach(p => p.close(true)); return "cargado"; };
globalThis.taller = (() => {
  const B = 'http:/' + '/127.0.0.1:8794/', wait = ms => new Promise(r => { const t = performance.now(), c = new MessageChannel(); c.port1.onmessage = () => performance.now() - t >= ms ? r() : c.port2.postMessage(0); c.port2.postMessage(0); }); /* con la ventana tapada, setTimeout se congela */
 
  const get = async p => fetch(B + p + '?' + Date.now()).then(r => { if (!r.ok) throw new Error(p + ' ' + r.status); return r; });
  const post = async (p, body) => { const r = await fetch(B + p, {method: 'POST', body}); if (!r.ok) throw new Error(p + ' ' + r.status); return p; };
  const url = async p => { const a = new Uint8Array(await (await get(p)).arrayBuffer()); let s = ''; for (let i = 0; i < a.length; i += 8192) s += String.fromCharCode(...a.subarray(i, i + 8192)); return 'data:image/png;base64,' + btoa(s); };
  const T = {
    B, get, post, wait,
    async textura(p, name) {
      const t = new Texture({name}).fromDataURL(await url(p)).add(false); await wait(500);
      Cube.all.forEach(c => c.applyTexture(t, true)); Canvas.updateAll(); return t;
    },
    /* nuevo proyecto de GeckoLib a partir de lo que ya hay en el mod */
    async abrir(name, geo, tex, anim) {
      newProject(Formats.geckolib_model); Project.name = name;
      try { Codecs.bedrock.parse(await (await get(geo)).json(), name + '.geo.json'); } catch (e) { if (!Cube.all.length) throw e; }
      if (Format.id !== 'geckolib_model') Formats.geckolib_model.convertTo(); /* el lector de Bedrock cambia el formato del proyecto */
      Project.geometry_name = name; Project.model_identifier = name; await T.textura(tex, name + '.png');
      if (anim) { const n = name + '.animation.json'; Animator.loadFile({path: n, name: n, content: await (await get(anim)).text()}); }
      return [Cube.all.length + ' cubos', Group.all.length + ' huesos', Animation.all.length + ' animaciones', Project.texture_width];
    },
    grupo(name) { return Group.all.find(g => g.name === name); },
    pose(anim, t) {
      if (!anim) { if (Modes.selected.id !== 'edit') Modes.options.edit.select(); return; }
      if (Modes.selected.id !== 'animate') Modes.options.animate.select();
      const a = Animation.all.find(x => x.name.endsWith('.' + anim)); if (Animation.selected !== a) a.select(); Timeline.time = t; Animator.preview();
    },
    /* tomas: [[animacion|null, tiempo, [camara], [mira], fov], ...] */
    async foto(file, tomas, W = 560, H = 640, cols = 4) {
      const v = Preview.all.find(q => q.id === 'mcp_offscreen_taller'), out = document.createElement('canvas'), n = Math.min(cols, tomas.length);
      out.width = W * n; out.height = H * Math.ceil(tomas.length / n); const c = out.getContext('2d'); c.fillStyle = '#4a5064'; c.fillRect(0, 0, out.width, out.height);
      tomas.forEach(([a, t, pos, look, fov], i) => {
        T.pose(a, t); v.camPers.position.set(...pos); v.controls.target.set(...look); v.camPers.lookAt(...look); v.camPers.zoom = 1; v.camPers.fov = fov || 42; v.camPers.aspect = W / H; v.camPers.far = 20000; v.camPers.updateProjectionMatrix();
        v.renderer.setSize(W, H); v.render(); c.drawImage(v.canvas, i % n * W, Math.floor(i / n) * H, W, H);
      });
      return post('foto/' + file + '.png', await new Promise(r => out.toBlob(r)));
    },
    /* cambia los pixeles de un rectangulo de la textura: f(r, g, b, a, x, y) => [r, g, b, a] */
    pintar(x0, y0, w, h, f, tex = Texture.all[0]) {
      tex.edit(canvas => {
        const c = canvas.getContext('2d'), d = c.getImageData(x0, y0, w, h), p = d.data;
        for (let i = 0; i < p.length; i += 4) { const q = i / 4, o = f(p[i], p[i + 1], p[i + 2], p[i + 3], q % w, Math.floor(q / w)); p[i] = o[0]; p[i + 1] = o[1]; p[i + 2] = o[2]; p[i + 3] = o[3]; }
        c.putImageData(d, x0, y0);
      }, {no_undo: true});
    },
    /* un bloque o un objeto comun: pasa el proyecto a java_block y deja models/<clase>/ y textures/<clase>/. El centro del modelo es el medio del bloque */
    async bloque(name, clase = 'block', padre = 'block/block') {
      T.pose(null); const tex = Texture.all[0], out = [await post('hell_models/' + name + '.bbmodel', Codecs.project.compile())];
      if (Format.id !== 'java_block') { Formats.java_block.convertTo(); await wait(200); }
      tex.namespace = 'tcorigenes'; tex.folder = clase; tex.name = name + '.png'; tex.particle = true; Project.parent = padre;
      const o = JSON.parse(Codecs.java_block.compile()); o.textures = {0: 'tcorigenes:' + clase + '/' + name, particle: 'tcorigenes:' + clase + '/' + name}; delete o.credit; delete o.groups;
      for (const e of o.elements) for (const f of Object.values(e.faces)) f.texture = '#0';
      out.push(await post('models/' + clase + '/' + name + '.json', JSON.stringify(o))); out.push(await post('textures/' + clase + '/' + name + '.png', await new Promise(r => tex.canvas.toBlob(r))));
      const q = o.elements.flatMap(e => [...e.from, ...e.to]); return [...out, 'de ' + Math.min(...q) + ' a ' + Math.max(...q), o.elements.length + ' cubos', o.parent, o.texture_size];
    },
    async lienzo(p, c) { return post(p, await new Promise(r => c.toBlob(r))); },
    async exportar(name, dir, brillo, tex = Texture.all[0]) {
      T.pose(null); const out = [];
      out.push(await post('hell_models/' + name + '.bbmodel', Codecs.project.compile()));
      const geo = JSON.parse(Codecs.bedrock.compile()); geo['minecraft:geometry'][0].description.identifier = 'geometry.' + name;
      out.push(await post('geo/' + name + '.geo.json', JSON.stringify(geo)));
      if (Animation.all.length) out.push(await post('animations/' + name + '.animation.json', JSON.stringify(Animator.buildFile(null, Animation.all.map(x => x.name)) /* el plugin de GeckoLib exige la lista */)));
      if (brillo) out.push(await post('textures/entity/' + dir + '/' + name.replace(/^god_/, '') + '_glowmask.png', await new Promise(r => brillo.toBlob(r))));
      out.push(await post('textures/entity/' + dir + '/' + name.replace(/^god_/, '') + '.png', await new Promise(r => tex.canvas.toBlob(r))));
      return out;
    }
  };
  return T;
})();
/* por donde pasa un arma: la punta y el mango de cada uno, tick por tick, en bloques del modelo (izquierda, arriba, adelante). armas: [[hueso, mango, punta], ...], medidos desde el pivote del hueso */
globalThis.taller.filo = (anim, armas, paso = 1) => {
  const T = globalThis.taller, a = Animation.all.find(x => x.name.endsWith('.' + anim)), out = [], r = v => Math.round(v * 100) / 100;
  for (let t = 0; t <= Math.ceil(a.length * 20); t += paso) {
    T.pose(anim, Math.min(a.length, t / 20)); scene.updateMatrixWorld(true);
    out.push(armas.map(([h, p, q]) => { const g = T.grupo(h); return [p, q].flatMap(v => { const w = g.mesh.localToWorld(new THREE.Vector3(...v)); return [r(-w.x / 16), r(w.y / 16), r(-w.z / 16)]; }); }));
  }
  return out;
};
/* a cuanto pasa cada arma, tick por tick, de alguien parado en el piso a 'lejos' bloques (del modelo) adelante: [tick, distancia] de lo que se acerca a menos de 'hasta' */
globalThis.taller.toca = (anim, armas, lejos, alto = 1.8, hasta = 2.5, costado = 0) => {
  const F = globalThis.taller.filo(anim, armas), dist = (s, p) => { const a = s.slice(0, 3), b = s.slice(3), d = b.map((v, i) => v - a[i]), L = d.reduce((m, v) => m + v * v, 0) || 1e-9, t = Math.max(0, Math.min(1, d.reduce((m, v, i) => m + v * (p[i] - a[i]), 0) / L)); return Math.hypot(...a.map((v, i) => v + d[i] * t - p[i])); };
  const out = []; F.forEach((f, t) => { let m = 1e9; for (let y = 0; y <= 4; y++) for (const s of f) m = Math.min(m, dist(s, [costado, alto * y / 4, lejos])); if (m < hasta) out.push([t, +m.toFixed(2)]); }); return out;
};
/* busca la pose en la que un arma pasa por donde se le pide. pose: {hueso: {rotation: [x, y, z], position: [...]}} (como en T.anima, relativa al reposo); libres: [[hueso, canal, eje, min, max], ...];
   metas: [[arma, parte de su largo (0 mango, 1 punta), [izquierda, arriba, adelante], peso], ...]. Devuelve la pose con lo que mejor quedo y a cuanto paso de cada meta. */
globalThis.taller.busca = (pose, libres, armas, metas, o = {}) => {
  const T = globalThis.taller, P = JSON.parse(JSON.stringify(pose)); for (const [h, c] of libres) { P[h] = P[h] || {}; P[h][c] = P[h][c] || (c === 'scale' ? [1, 1, 1] : [0, 0, 0]); }
  const an = T.anima('animation.taller.busca', 1, null, Object.fromEntries(Object.entries(P).map(([h, c]) => [h, Object.fromEntries(Object.entries(c).map(([k, v]) => [k, [[0, ...v]]]))]))), teclas = {}; for (const b of Object.values(an.animators)) for (const k of b.keyframes) teclas[b.name + '|' + k.channel] = k;
  if (Modes.selected.id !== 'animate') Modes.options.animate.select(); an.select(); Timeline.time = 0; const E = ['x', 'y', 'z'], v0 = libres.map(([h, c, e]) => P[h][c][e]);
  const puntos = () => armas.map(([h, p, q]) => { const g = T.grupo(h); return [p, q].map(v => { const w = g.mesh.localToWorld(new THREE.Vector3(...v)); return [-w.x / 16, w.y / 16, -w.z / 16]; }); });
  const medir = v => { libres.forEach(([h, c, e], i) => teclas[h + '|' + c].set(E[e], v[i])); Animator.preview(); scene.updateMatrixWorld(true); const A = puntos(); let s = 0; for (const [i, u, m, w = 1] of metas) { const [a, b] = A[i]; s += w * a.reduce((q, x, k) => q + (m[k] === null ? 0 : (x + (b[k] - x) * u - m[k]) ** 2), 0); } return s + v.reduce((q, x, i) => q + ((x - v0[i]) / (o.libre || 90)) ** 2 * .05, 0); };
  let v = v0.slice(), m = medir(v); for (let paso = o.paso || 24; paso > .6; paso *= .6) for (let n = 0; n < (o.vueltas || 3); n++) { let mejora = false; for (let i = 0; i < v.length; i++) for (const s of [1, -1]) { const q = v.slice(); q[i] = Math.max(libres[i][3], Math.min(libres[i][4], q[i] + s * paso * (libres[i][1] === 'position' ? .5 : 1))); const k = medir(q); if (k < m - 1e-6) { m = k; v = q; mejora = true; break; } } if (!mejora) break; }
  medir(v); const A = puntos(); libres.forEach(([h, c, e], i) => { P[h][c][e] = Math.round(v[i]); }); const lejos = metas.map(([i, u, t]) => +Math.hypot(...A[i][0].map((x, k) => t[k] === null ? 0 : x + (A[i][1][k] - x) * u - t[k])).toFixed(2)); an.remove(false); return {pose: P, lejos};
};
