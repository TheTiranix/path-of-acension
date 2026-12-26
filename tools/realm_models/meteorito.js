// El meteorito de la Luna. Se corre dentro de Blockbench: (globalThis.fsRef = require('fs'), eval(fsRef.readFileSync('.../meteorito.js', 'utf8')))
// Referencia: condritas con costra de fusion (Allende, Murchison): negras, picadas, con la cara que va adelante al rojo vivo. Abajo es adelante.
// Escribe meteorito.bbmodel, geo/meteorito.geo.json y textures/entity/meteorito.png con su _glowmask.
(() => {
  const fs = fsRef, R = 'D:/Minecraft/CaidaDeLosDioses-infierno/', A = R + 'src/main/resources/assets/tcorigenes/', W = 64;
  let seed = 7;
  const rnd = () => ((seed = (seed * 1103515245 + 12345) & 0x7fffffff) / 0x7fffffff);
  // ---- textura: a la izquierda la costra negra con grietas encendidas; a la derecha, lo que se esta fundiendo
  const grid = [...Array(33)].map(() => [...Array(33)].map(rnd));
  const n = (x, y, s) => { x /= s; y /= s; const i = Math.floor(x), j = Math.floor(y), u = x - i, v = y - j, g = (a, b) => grid[(j + b) & 31][(i + a) & 31]; return (g(0, 0) * (1 - u) + g(1, 0) * u) * (1 - v) + (g(0, 1) * (1 - u) + g(1, 1) * u) * v; };
  const paint = glow => {
    const c = document.createElement('canvas'); c.width = c.height = W;
    const x = c.getContext('2d'), img = x.createImageData(W, W);
    for (let j = 0; j < W; j++) for (let i = 0; i < W; i++) {
      const a = n(i, j, 6) + 0.5 * n(i + 40, j + 9, 3), crack = Math.abs(n(i + 13, j + 71, 8) - 0.5), hot = i >= 32;
      let p, lit = false;
      if (hot) { const k = Math.min(1, Math.max(0, a / 1.5 * 1.25 - 0.1)); lit = k > 0.3; p = k > 0.78 ? [255, 246, 196] : k > 0.6 ? [255, 206, 92] : k > 0.44 ? [255, 142, 40] : k > 0.3 ? [214, 74, 22] : [86, 34, 26]; }
      else if (crack < 0.035) { lit = true; p = crack < 0.014 ? [255, 196, 90] : [232, 96, 30]; }
      else { const k = Math.floor(a / 1.5 * 5) / 5; p = [44 + 52 * k, 38 + 46 * k, 40 + 46 * k]; if (n(i + 5, j + 33, 2.2) > 0.8) p = [24, 20, 23]; }
      img.data.set([...p, glow && !lit ? 0 : 255], (j * W + i) * 4);
    }
    x.putImageData(img, 0, 0);
    return c.toDataURL('image/png');
  };
  newProject(Formats.geckolib_model);
  Project.name = 'meteorito'; Project.geometry_name = 'meteorito'; Project.texture_width = Project.texture_height = W; Project.box_uv = false;
  const skin = paint(false), t = new Texture({name: 'meteorito'}).fromDataURL(skin).add(false), g = new Group({name: 'roca', origin: [0, 8, 0]}).init();
  const cubes = [];
  const rock = (cx, cy, cz, w, h, d, rx, ry, rz, hot) => {
    const faces = {};
    for (const [f, a, b] of [['north', w, h], ['south', w, h], ['east', d, h], ['west', d, h], ['up', w, d], ['down', w, d]]) {
      const molten = hot || f === 'down' && cy < 6, U = Math.min(a, 26), V = Math.min(b, 30), u = (molten ? 32 : 0) + Math.floor(rnd() * (31 - U)), v = Math.floor(rnd() * (63 - V));
      faces[f] = {uv: [u, v, u + U, v + V], texture: t.uuid};
    }
    const from = [cx - w / 2, cy - h / 2, cz - d / 2];
    cubes.push(new Cube({name: hot ? 'fundido' : 'costra', from, to: [from[0] + w, from[1] + h, from[2] + d], origin: [cx, cy, cz], rotation: [rx, ry, rz], box_uv: false, faces}).addTo(g).init());
  };
  rock(0, 8, 0, 21, 22, 21, 0, 12, 0); rock(0, 7, 0, 18, 24, 19, 28, 40, 12); rock(0, 9, 0, 24, 15, 17, -18, 20, 36); rock(0, 9, 0, 16, 20, 24, 34, -15, -20);
  rock(1, 21, -1, 13, 9, 12, 12, 30, 9); rock(-3, 25, 2, 7, 8, 7, -16, 10, 22);                                  // atras se afina
  for (let i = 0; i < 9; i++) { const a = i * 2.4, r = 10 + 2 * rnd(), s = 5 + 4 * rnd(); rock(r * Math.cos(a), 5 + 14 * rnd(), r * Math.sin(a), s, s * (0.8 + 0.5 * rnd()), s, 60 * rnd() - 30, 90 * rnd(), 60 * rnd() - 30); } // bultos
  rock(0, -4, 0, 15, 5, 15, 6, 30, -5, true); rock(1, -1, 1, 19, 5, 18, -8, 10, 7, true); rock(-1, -6.5, 0, 8, 4, 8, 0, 50, 0, true);   // la cara que se funde
  Canvas.updateAll();
  const round = v => v.map(k => Math.round(k * 1000) / 1000);
  const geo = {format_version: '1.12.0', 'minecraft:geometry': [{description: {identifier: 'geometry.meteorito', texture_width: W, texture_height: W, visible_bounds_width: 4, visible_bounds_height: 4, visible_bounds_offset: [0, 0.5, 0]},
    bones: [{name: 'roca', pivot: [0, 8, 0], cubes: cubes.map(c => ({origin: round([-c.to[0], c.from[1], c.from[2]]), size: round([0, 1, 2].map(i => c.to[i] - c.from[i])), pivot: round([-c.origin[0], c.origin[1], c.origin[2]]), rotation: round([-c.rotation[0], -c.rotation[1], c.rotation[2]]),
      uv: Object.fromEntries(Object.entries(c.faces).map(([f, q]) => { const [a, b, e, h] = q.uv, flat = f === 'up' || f === 'down'; return [f, {uv: flat ? [e, h] : [a, b], uv_size: flat ? [a - e, b - h] : [e - a, h - b]}]; }))}))}]}]};
  fs.writeFileSync(A + 'geo/meteorito.geo.json', JSON.stringify(geo));
  const png = (name, url) => fs.writeFileSync(A + 'textures/entity/' + name + '.png', Buffer.from(url.split(',')[1], 'base64'));
  png('meteorito', skin); png('meteorito_glowmask', paint(true));
  fs.writeFileSync(R + 'tools/realm_models/meteorito.bbmodel', Codecs.project.compile());
  return cubes.length;
})();
