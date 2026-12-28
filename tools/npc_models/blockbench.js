// Se corre dentro de Blockbench: eval(require('fs').readFileSync('.../blockbench.js','utf8')); despues npc.sheet([...]) o npc.save()
globalThis.npc = (() => {
  const fs = require('fs'), ROOT = globalThis.npcRoot || 'D:/Minecraft/CaidaDeLosDioses/', DIR = ROOT + 'build/npc/';
  const RACE = {horns: 'd', tail: 'd', ears: 'e', halo: 'a', wing_r: 'a', wing_l: 'a'};
  const specs = () => JSON.parse(fs.readFileSync(DIR + 'spec.json', 'utf8'));
  const tex = (n, l) => new Texture({name: n + '_' + l}).fromDataURL('data:image/png;base64,' + fs.readFileSync(DIR + 'tex/' + n + '_' + l + '.png', 'base64')).add(false);
  // race: letra de la variante; null deja todos los rasgos
  function build(s, race, texture, dx = 0, dz = 0, pose = {}) {
    const g = {};
    for (const [name, parent, o] of s.bones) {
      const top = parent && parent !== 'root' ? parent : name;
      if (race && ((RACE[name] && RACE[name] !== race) || (name.startsWith('tail') && race !== 'd'))) continue;
      g[name] = new Group({name, origin: [o[0] + dx, o[1], o[2] + dz], rotation: pose[name] || [0, 0, 0]}).addTo(parent ? g[parent] : undefined).init();
    }
    for (const c of s.cubes) {
      if (!g[c.b]) continue;
      const f = [c.f[0] + dx, c.f[1], c.f[2] + dz];
      const q = new Cube({name: c.n, from: f, to: [f[0] + c.s[0], f[1] + c.s[1], f[2] + c.s[2]], inflate: c.i, rotation: c.r,
        origin: [c.o[0] + dx, c.o[1], c.o[2] + dz], box_uv: true, uv_offset: c.uv, mirror_uv: c.m}).addTo(g[c.b]).init();
      if (texture) q.applyTexture(texture, true);
    }
    return g;
  }
  function project(format, name, w, h) {
    newProject(Formats[format]);
    Project.name = name; Project.texture_width = w; Project.texture_height = h; Project.box_uv = true;
  }
  const POSE = {arm_r: [0, 0, 6], arm_l: [0, 0, -6], fore_r: [8, 0, 0], fore_l: [8, 0, 0]};
  return {
    specs,
    // list: [[modelo, variante, x, z], ...] en un solo proyecto, para mirar varios juntos
    sheet(list, pose = POSE) {
      while (ModelProject.all.length) ModelProject.all[0].close(true);
      project('free', 'hoja', 128, 64);
      const all = Object.fromEntries(specs().map(s => [s.name, s]));
      for (const [n, l, x, z] of list) build(all[n], l[0], tex(n, l), x, z || 0, pose);
      Canvas.updateAll();
      return Cube.all.length;
    },
    save(only = '') {
      const out = [];
      fs.mkdirSync(ROOT + 'tools/npc_models/bbmodel', {recursive: true});
      for (const s of specs()) {
        if (!s.name.endsWith(only)) continue;
        project('geckolib_model', s.name, s.W, s.H);
        const ts = s.looks.map(l => tex(s.name, l));
        build(s, null, ts[0]);
        fs.writeFileSync(ROOT + 'tools/npc_models/bbmodel/' + s.name + '.bbmodel', Codecs.project.compile());
        out.push(s.name);
        Project.close(true);
      }
      return out;
    }
  };
})();
'ok'
