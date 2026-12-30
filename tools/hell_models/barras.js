/* Las barras de vida de los dioses, armadas adentro de Blockbench: el marco es un modelo y los adornos son el propio dios, dibujados de frente y sin perspectiva.
   Cada textura (textures/gui/bars/X.png, 512 x 160) trae: el marco (0 a 112, con el hueco de la vida en 56..456 x 74..88) y tres tiras de 400 x 14: vida, vacio y golpe. La dibuja GodBars. */
globalThis.barras = (() => {
  const T = globalThis.taller, W = 512, H = 112, lienzo = (w, h) => { const c = document.createElement('canvas'); c.width = w; c.height = h; return c; };
  const B = {
    /* dibuja de frente lo que se ve del proyecto abierto: k pixeles por unidad, con el punto (x, y) del modelo en el medio */
    frente(w, h, k, x, y) {
      const v = Preview.all.find(q => q.id === 'mcp_offscreen_taller'), cam = new THREE.OrthographicCamera(-w / 2 / k, w / 2 / k, h / 2 / k, -h / 2 / k, 1, 4000), grilla = three_grid.visible;
      cam.position.set(x, y, -1000); cam.lookAt(x, y, 0); cam.updateProjectionMatrix(); cam.updateMatrixWorld(); three_grid.visible = false; Canvas.scene.updateMatrixWorld(true);
      v.renderer.setSize(w, h); v.renderer.setClearColor(0, 0); v.renderer.render(Canvas.scene, cam); const c = lienzo(w, h), g = c.getContext('2d'); g.drawImage(v.canvas, 0, 0, w, h); three_grid.visible = grilla;
      const d = g.getImageData(0, 0, w, h); for (let i = 3; i < d.data.length; i += 4) { const a = d.data[i]; if (a < 110) d.data[i] = 0; else { if (a < 255) for (let j = 1; j < 4; j++) d.data[i - j] = Math.min(255, d.data[i - j]); d.data[i] = 255; } } g.putImageData(d, 0, 0); return c;
    },
    /* solo esos huesos, con todo lo que cuelga de ellos, menos los que cumplan las expresiones */
    solo(...huesos) { const no = huesos.filter(h => h instanceof RegExp); huesos = huesos.filter(h => !(h instanceof RegExp)); const si = new Set(); const baja = g => { if (no.some(r => r.test(g.name))) return; si.add(g); (g.children || []).forEach(baja); }; huesos.forEach(h => baja(T.grupo(h))); Cube.all.forEach(c => { c.visibility = si.has(c); }); Canvas.updateVisibility(); },
    todo() { Cube.all.forEach(c => { c.visibility = true; }); Canvas.updateVisibility(); },
    abrir(nombre) { const p = ModelProject.all.find(p => p.name === nombre); if (!p) throw new Error('falta el proyecto ' + nombre); p.select(); return T.wait(500); },
    cerrar(nombre) { const p = ModelProject.all.find(p => p.name === nombre && !p.save_path); if (p) p.close(true); },
    /* armar(M) hace el marco: el centro es x = 0 y el hueco queda en x -200..200, y 24..38. tiras: [[material, dibujo], ...]. adornos: [[lienzo, x, y], ...] con su esquina en la textura */
    async barra(nombre, paletas, armar, tiras, adornos) {
      const R = T.paletas, antes = {...R}, hex = s => s.split(' ').map(h => [1, 3, 5].map(i => parseInt(h.slice(i, i + 2), 16))), out = lienzo(W, 160), g = out.getContext('2d'); g.imageSmoothingEnabled = false;
      B.cerrar('barra'); Object.assign(R, Object.fromEntries(Object.entries(paletas).map(([k, v]) => [k, hex(v)])));
      const M = T.modelo('barra'); M.hueso('marco', null, [0, 0, 0]); armar(M); tiras.forEach(([mat, o], i) => { M.hueso('tira' + i, null, [0, 0, 0]); for (const s of [1, -1]) M.caja('tira' + i + s, 'tira' + i, s * 100, -40 - i * 20, 0, 200, 14, 1, mat, o); }); /* de a mitades: el pintor no pasa de 256 de ancho */
      M.pintar(); await T.wait(500); Object.assign(R, antes); Canvas.updateAll(); B.solo('marco'); g.drawImage(B.frente(W, H, 1, 0, H / 2), 0, 0);
      for (let i = 0; i < tiras.length; i++) { B.solo('tira' + i); g.drawImage(B.frente(400, 14, 1, 0, -33 - i * 20), 0, 112 + i * 16); }
      for (const [c, x, y] of adornos) g.drawImage(c, x, y); return T.lienzo('textures/gui/bars/' + nombre + '.png', out);
    }
  };
  return B;
})();
