/* Los retratos de la pantalla de perfil: los modelos de verdad de los dioses, de medio cuerpo y con fondo transparente. El fondo y el marco los pone tools/gen_retratos.py. */
globalThis.retrato = async (dios, pos, mira, fov = 30, anim = null, t = 0, lado = 640) => {
  const T = taller; T.limpia(); await T.abrir('god_' + dios, 'geo/god_' + dios + '.geo.json', 'textures/entity/god/' + dios + '.png', anim ? 'animations/god_' + dios + '.animation.json' : null);
  const v = Preview.all.find(q => q.id === 'mcp_offscreen_taller'), rejas = []; scene.traverse(o => { if ((o.type === 'GridHelper' || o.type === 'AxesHelper' || o === Canvas.gizmos?.[0] || /grid|axis/i.test(o.name)) && o.visible) { rejas.push(o); o.visible = false; } }); if (globalThis.three_grid) { rejas.push(three_grid); three_grid.visible = false; }
  T.pose(anim, t); v.camPers.position.set(...pos); v.controls.target.set(...mira); v.camPers.lookAt(...mira); v.camPers.zoom = 1; v.camPers.fov = fov; v.camPers.aspect = 1; v.camPers.far = 20000; v.camPers.updateProjectionMatrix(); v.renderer.setSize(lado, lado); v.render();
  const c = document.createElement('canvas'); c.width = c.height = lado; c.getContext('2d').drawImage(v.canvas, 0, 0, lado, lado); rejas.forEach(o => { o.visible = true; });
  const caja = new THREE.Box3(); Cube.all.forEach(q => caja.expandByObject(q.mesh)); return [await T.post('foto/retrato_' + dios + '.png', await new Promise(r => c.toBlob(r))), caja.min.toArray().map(Math.round), caja.max.toArray().map(Math.round), Animation.all.map(a => a.name.split('.').pop()).slice(0, 8)];
};
