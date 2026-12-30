/* El taller adentro de Blockbench. Se carga con: eval(await (await fetch('http://127.0.0.1:8793/tools/hell_models/blockbench.js')).text())
   Todo modelo se arma, se anima, se revisa y se exporta aca: el juego usa lo que sale de taller.exportar. */
globalThis.taller = (() => {
  const B = 'http://127.0.0.1:8793/', wait = ms => new Promise(r => setTimeout(r, ms));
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
