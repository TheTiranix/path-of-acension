/* Las tres piezas de cada arma de Celestisynth. Se parte del modelo del arma (Celestisynth, de AquTheSeal, Meme Man y YeoXuHang, licencia MIT): cada pieza es un tercio de verdad,
   del mismo tamaño que en el arma armada, recien salido del molde: entero y limpio, pero mate, con los encastres a la vista y el lugar de la gema vacio. */
globalThis.arma = async n => {
  const T = globalThis.taller, g = (await (await T.get('celestisynth/geo/item/' + n + '.geo.json')).json())['minecraft:geometry'][0], V = a => [-a[0], a[1], a[2]], R = a => [-a[0], -a[1], a[2]];
  newProject(Formats.geckolib_model); await T.wait(60); Project.name = n; Project.texture_width = g.description.texture_width; Project.texture_height = g.description.texture_height;
  for (const b of g.bones) {
    const h = new Group({name: b.name, origin: V(b.pivot || [0, 0, 0]), rotation: R(b.rotation || [0, 0, 0])}).init();
    for (const c of b.cubes || []) {
      const from = [-c.origin[0] - c.size[0], c.origin[1], c.origin[2]], faces = {};
      for (const f of ['north', 'east', 'south', 'west', 'up', 'down']) { const q = (c.uv || {})[f]; faces[f] = q ? {uv: [q.uv[0], q.uv[1], q.uv[0] + q.uv_size[0], q.uv[1] + q.uv_size[1]]} : {texture: null}; }
      if (!Array.isArray(c.uv)) for (const f of ['up', 'down']) if (faces[f].uv) faces[f].uv = [faces[f].uv[2], faces[f].uv[3], faces[f].uv[0], faces[f].uv[1]];
      new Cube({name: 'c', from, to: from.map((v, i) => v + c.size[i]), inflate: c.inflate || 0, origin: V(c.pivot || b.pivot || [0, 0, 0]), rotation: R(c.rotation || [0, 0, 0]), faces, box_uv: false}).addTo(h).init();
    }
  }
  return T.textura('celestisynth/textures/item/' + n + '.png', n + '.png');
};
/* que cubos del arma (por su orden) van en cada pieza: un numero, o [cubo, desde, hasta] para llevarse solo esa franja de alto; quedan afuera las luces y la cuerda, que es lo que les falta.
   espiga: [alto, profundidad] de donde sale la espiga que se agarra (sin profundidad, la del filo en ese corte); boca: donde recibe la de la otra pieza; giro: dada vuelta, para que salga de la mano para arriba */
globalThis.PIEZAS = {
  aquaflora: {lower: {cubos: [0, 6], boca: [0, 0], ancho: 2}, middle: {cubos: [1, 2, 3, 7, 8, 9, 10, 11, 12, 13, 14, [4, 2, 9]], espiga: [0, 0], ancho: 2.4}, upper: {cubos: [[4, 9, 21]], espiga: [9]}},
  breezebreaker: {lower: {cubos: [0, 3], boca: [1, 0], ancho: 1.6}, middle: {cubos: [[2, 1, 12]], espiga: [1]}, upper: {cubos: [[2, 12, 24]], espiga: [12]}},
  crescentia: {lower: {cubos: [3], giro: 1, espiga: [3, 0], ancho: 3}, middle: {cubos: [0, 1, 2], agarre: [2, 0]}, upper: {cubos: [4], espiga: [7, 0], ancho: 3}},
  frostbound: {lower: {cubos: [0], boca: [1, 2], ancho: 1.8, agarre: [-12, 2]}, middle: {cubos: [[1, 1, 12], 3, 10, [9, 4, 12]], espiga: [1, 2], ancho: 1.8}, upper: {cubos: [[1, 12, 24], 2, 4, 5, 6, 7, 8, [9, 12, 22]], espiga: [12, 2], ancho: 2.6}},
  keres: {lower: {cubos: [2, 3, [0, -13, 1]], boca: [1, 0], ancho: 1.8, agarre: [-7, 0]}, middle: {cubos: [[0, 1, 15], 7, 1, 6, 8], espiga: [1, 0], ancho: 1.8}, upper: {cubos: [9, 4, 5], espiga: [29, 0], ancho: 3}},
  poltergeist: {lower: {cubos: [7, 9, 10], boca: [0, 0], ancho: 2}, middle: {cubos: [0, 5, [1, 2, 11]], espiga: [0, 0], ancho: 2.4}, upper: {cubos: [8, 3, 4, 2, 6, [1, 11, 21]], espiga: [7, 0], ancho: 2.4}},
  rainfall_serenity: {lower: {cubos: [6, 5, 10], giro: 1, espiga: [4, 0], ancho: 2.6}, middle: {cubos: [0, 9, 11], agarre: [0, 0]}, upper: {cubos: [1, 3, 4], espiga: [4, 0], ancho: 2.6}},
  solaris: {lower: {cubos: [0, 1, 7, 8], boca: [2, 0], ancho: 2}, middle: {cubos: [2, 5, 6, [3, 4, 9]], espiga: [2, 0], ancho: 2.4}, upper: {cubos: [[3, 9, 23]], espiga: [9]}}
};
/* arma una pieza: las laminas del arma se vuelven macizas, pixel por pixel, mas finas en el borde, como un filo sin afilar */
globalThis.pieza = async (n, parte) => {
  const T = globalThis.taller, D = PIEZAS[n][parte]; T.limpia(); await T.wait(60); await arma(n); const src = Cube.all.slice(), viejo = Texture.all[0], tw = Project.texture_width, th = Project.texture_height, N = tw > 48 ? 128 : 64;
  /* la textura: la del arma, mate y sin las luces, y al costado el metal crudo de las juntas */
  const cv = document.createElement('canvas'); cv.width = cv.height = N; const c = cv.getContext('2d', {willReadFrequently: true}); c.drawImage(viejo.img, 0, 0, tw, th, 0, 0, tw, th); const im = c.getImageData(0, 0, tw, th), p = im.data, suma = [0, 0, 0, 0];
  for (let i = 0; i < p.length; i += 4) { if (p[i + 3] < 40) { p[i + 3] = 0; continue; } const g = .3 * p[i] + .59 * p[i + 1] + .11 * p[i + 2]; for (let k = 0; k < 3; k++) { suma[k] += p[i + k]; p[i + k] = Math.min(236, (p[i + k] * .8 + g * .2) * .93 + 10); } p[i + 3] = 255; suma[3]++; } c.putImageData(im, 0, 0);
  const tono = [0, 1, 2].map(k => suma[k] / suma[3]), M = N - 16, azar = (x, y) => { const s = Math.sin(x * 12.9898 + y * 78.233) * 43758.5453; return s - Math.floor(s); };
  for (let x = 0; x < 16; x++) for (let y = 0; y < 16; y++) { const k = y < 2 ? 1.26 : y > 13 ? .74 : 1 + (azar(x >> 1, y) - .5) * .2, a = azar(x, y + 40) > .93 ? .82 : 1, q = [148, 150, 156].map((v, j) => Math.round(Math.min(240, (v * .72 + tono[j] * .28) * k * a))); c.fillStyle = `rgb(${q})`; c.fillRect(M + x, M + y, 1, 1); } c.fillStyle = 'rgb(26,24,32)'; c.fillRect(M, M - 2, 2, 2);
  const lee = c.getImageData(0, 0, N, N).data, opaco = (u, v) => u >= 0 && v >= 0 && u < tw && v < th && lee[(Math.floor(v) * N + Math.floor(u)) * 4 + 3] > 0;
  const raiz = new Group({name: 'pieza', origin: [0, 0, 0], rotation: [0, 0, D.giro ? 180 : 0]}).init(), nuevos = [], filos = []; Group.all.filter(g => g !== raiz && g.parent === 'root').forEach(g => g.addTo(raiz));
  const caja = (h, from, to, orig, rot, faces) => { const q = new Cube({name: 'p', from, to, origin: orig, rotation: rot, faces, box_uv: false}).addTo(h).init(); nuevos.push(q); return q; };
  const maciza = (k, y0, y1) => { /* una lamina parada, mirando al costado */
    const F = k.faces.east.texture !== null && k.faces.east.uv.some((v, i, a) => v !== a[0]) ? k.faces.east.uv : k.faces.west.uv, W = Math.round(Math.abs(F[2] - F[0])), H = Math.round(Math.abs(F[3] - F[1])), du = Math.sign(F[2] - F[0]), dv = Math.sign(F[3] - F[1]), U = i => F[0] + du * i, Y = j => F[1] + dv * j, px = (i, j) => [U(i) + (du < 0 ? -1 : 0), Y(j) + (dv < 0 ? -1 : 0)];
    const j0 = Math.round(k.to[1] - y1), j1 = Math.round(k.to[1] - y0), lleno = (i, j) => i >= 0 && j >= 0 && i < W && j < H && opaco(...px(i, j)), hondo = (i, j) => { for (let r = 1; r < 4; r++) for (let a = -r; a <= r; a++) for (let b = -r; b <= r; b++) if (Math.abs(a) + Math.abs(b) <= r && !lleno(i + a, j + b)) return r; return 4; };
    const clase = [...Array(H)].map((_, j) => [...Array(W)].map((_, i) => j < j0 || j >= j1 || !lleno(i, j) ? 0 : Math.min(3, hondo(i, j)))), usado = clase.map(f => f.map(v => !v)), cara = (i, j) => { const q = px(i, j); return {uv: [q[0], q[1], q[0] + 1, q[1] + 1]}; };
    for (let j = 0; j < H; j++) for (let i = 0; i < W; i++) { if (usado[j][i]) continue; const q = clase[j][i]; let a = 1, b = 1; while (i + a < W && !usado[j][i + a] && clase[j][i + a] === q) a++; const fila = jj => { for (let m = 0; m < a; m++) if (usado[jj][i + m] || clase[jj][i + m] !== q) return false; return true; }; while (j + b < H && fila(j + b)) b++; for (let jj = j; jj < j + b; jj++) for (let m = 0; m < a; m++) usado[jj][i + m] = true;
      const g = [0, .35, .55, .72][q], x = (k.from[0] + k.to[0]) / 2; nuevos.push(caja(k.parent, [x - g, k.to[1] - j - b, k.to[2] - i - a], [x + g, k.to[1] - j, k.to[2] - i], k.origin, k.rotation, {east: {uv: [U(i), Y(j), U(i + a), Y(j + b)]}, west: {uv: [U(i + a), Y(j), U(i), Y(j + b)]}, north: cara(i + a - 1, j), south: cara(i, j), up: cara(i + (a >> 1), j), down: cara(i + (a >> 1), j + b - 1)})); if (j + b === j1) filos.push([k.to[2] - i - a, k.to[2] - i]); } };
  for (const e of D.cubos) { const [i, y0, y1] = Array.isArray(e) ? e : [e], k = src[i], d = [0, 1, 2].map(a => k.to[a] - k.from[a]);
    if (d[0] === 0) maciza(k, y0 ?? k.from[1], y1 ?? k.to[1]);
    else if (d[1] === 0) { for (const f of ['north', 'south', 'east', 'west']) k.faces[f].texture = null; nuevos.push(k); } /* los petalos son hojas */
    else { if (y0 !== undefined) for (const f of ['north', 'south', 'east', 'west']) { const u = k.faces[f].uv, s = (u[3] - u[1]) / d[1]; k.faces[f].extend({uv: [u[0], u[1] + s * (k.to[1] - y1), u[2], u[1] + s * (k.to[1] - y0)]}); } if (y0 !== undefined) { k.from[1] = y0; k.to[1] = y1; } nuevos.push(k); } }
  /* la junta */
  const J = new Group({name: 'junta', origin: [0, 0, 0]}).init(), crudo = (x, w, h) => ({uv: [M + x, M, M + x + w, M + h]}), lados = (x, w, h) => ({north: crudo(x, w, h), east: crudo(x + 1, w, h), south: crudo(x + 2, w, h), west: crudo(x + 3, w, h), up: crudo(x, w, w), down: crudo(x + 4, w, w)}), hueco = {uv: [M, M - 2, M + 1, M - 1]};
  let agarre = D.agarre || [-3, 0]; const A = D.ancho || 2.2;
  if (D.espiga) { const y = D.espiga[0], z = D.espiga[1] ?? (Math.min(...filos.map(f => f[0])) + Math.max(...filos.map(f => f[1]))) / 2; caja(J, [-A / 2, y - .9, z - A / 2], [A / 2, y + .5, z + A / 2], [0, y, z], [0, 0, 0], lados(0, 3, 2)); caja(J, [-A / 2 + .4, y - 1.5, z - A / 2 + .4], [A / 2 - .4, y - .9, z + A / 2 - .4], [0, y, z], [0, 45, 0], lados(5, 2, 2)); caja(J, [-.7, y - 6.4, z - .7], [.7, y - .9, z + .7], [0, y, z], [0, 0, 0], lados(8, 2, 9)); for (const yy of [2.6, 4.9]) caja(J, [-.75, y - yy - .6, z - .25], [.75, y - yy, z + .25], [0, y, z], [0, 0, 0], {north: hueco, south: hueco, east: hueco, west: hueco, up: hueco, down: hueco}); agarre = [y - 3.7, z]; }
  if (D.boca) { const [y, z] = D.boca; caja(J, [-A / 2, y - .6, z - A / 2], [A / 2, y + .8, z + A / 2], [0, y, z], [0, 0, 0], lados(0, 3, 2)); caja(J, [-A / 2 + .45, y + .8, z - A / 2 + .45], [A / 2 - .45, y + .85, z + A / 2 - .45], [0, y, z], [0, 0, 0], {north: hueco, south: hueco, east: hueco, west: hueco, up: hueco, down: hueco}); }
  Cube.all.slice().forEach(k => { if (!nuevos.includes(k)) k.remove(); }); viejo.remove(true); Project.texture_width = Project.texture_height = N;
  const t = new Texture({name: n + '_part.png'}).fromDataURL(cv.toDataURL()).add(false); await T.wait(200); Cube.all.forEach(k => k.applyTexture(t, k.faces.north.texture === null ? ['up', 'down'] : true)); Canvas.updateAll(); await T.wait(80); Project.name = n + '_' + parte;
  return {agarre, cubos: Cube.all.length};
};
/* deja la pieza abierta en los recursos del mod: forma (.obj), textura y como se la tiene en la mano, igual que al arma entera */
globalThis.sacaPieza = async (n, parte, agarre) => {
  const T = globalThis.taller, name = n + '_' + parte, corre = [0, -3 - agarre[0], -agarre[1]], s = {breezebreaker: .85, keres: .85, rainfall_serenity: .75}[n] || .9, r2 = v => Math.round(v * 1000) / 1000, V = [];
  const obj = Codecs.obj.compile({mtl_name: 'celestial_part.mtl'}).split('\n').filter(l => !l.startsWith('#')).map((l, i) => { if (l.startsWith('o ')) return 'o c' + i; /* Forge se queda con una sola parte por nombre */ if (l.startsWith('usemtl')) return 'usemtl pieza'; if (!l.startsWith('v ')) return l; const q = l.split(' ').slice(1).map((v, i) => +v + [.5, .51, .5][i] + corre[i] / 16); V.push(q); return 'v ' + q.map(v => v.toFixed(5)).join(' '); }).join('\n');
  const gira = e => { const m = new THREE.Matrix4().makeRotationFromEuler(e), b = new THREE.Box3(); V.forEach(q => b.expandByPoint(new THREE.Vector3(q[0] - .5, q[1] - .5, q[2] - .5).applyMatrix4(m))); const z = b.getSize(new THREE.Vector3()), c = b.getCenter(new THREE.Vector3()); return esc => ({rotation: [e.x, e.y, e.z].map(v => r2(v * 180 / Math.PI)), translation: [-c.x, -c.y, -c.z].map(v => r2(v * esc * 16)), scale: [esc, esc, esc].map(r2), lado: Math.max(z.x, z.y)}); };
  const G = Math.PI / 180, frente = new THREE.Euler(90 * G, -135 * G, 90 * G, 'XYZ'), atras = new THREE.Euler().setFromQuaternion(new THREE.Quaternion().setFromEuler(new THREE.Euler(0, Math.PI, 0)).multiply(new THREE.Quaternion().setFromEuler(frente)), 'XYZ');
  const g = gira(frente), a = gira(atras), cabe = Math.min(.9, .94 / g(1).lado), limpia = o => { delete o.lado; return o; }, mano = {translation: [0, -.25, 1.75], scale: [s, s, s]}, ojo = {rotation: [15, 0, 0], scale: [.7, .7, .7]};
  const M = 'testamentodelacarne:', json = {loader: 'forge:obj', model: M + 'models/item/' + name + '.obj', flip_v: true, gui_light: 'front', textures: {skin: M + 'item/' + n + '_part', particle: M + 'item/' + n + '_part'}, display: {thirdperson_righthand: mano, thirdperson_lefthand: mano, firstperson_righthand: ojo, firstperson_lefthand: ojo, ground: {translation: [0, 1, 0], scale: [.4, .4, .4]}, gui: limpia(g(cabe)), fixed: limpia(a(cabe))}};
  await T.post('hell_models/celestial_' + name + '.bbmodel', Codecs.project.compile()); await T.post('tdlc/models/item/' + name + '.obj', obj + '\n'); await T.post('tdlc/models/item/' + name + '.json', JSON.stringify(json, null, 2) + '\n'); await T.post('tdlc/models/item/celestial_part.mtl', 'newmtl pieza\nmap_Kd #skin\n');
  await T.post('tdlc/textures/item/' + n + '_part.png', await new Promise(r => Texture.all[0].canvas.toBlob(r))); return [name, V.length, r2(cabe)].join(' ');
};
