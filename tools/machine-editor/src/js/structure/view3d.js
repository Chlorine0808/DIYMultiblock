// ---------------------------------------------------------------- 3D preview (orbit)
// x is the column, y the height (0 at the bottom layer), z the row. The camera turns around the
// structure's centre: yaw about y, pitch from the horizon (up to straight down).
// cut counts the hidden layers along cutAxis: y (top), x (side) and z (front), from the camera's end.
const VIEW_HOME = { yaw: Math.PI / 4, pitch: Math.atan(Math.SQRT1_2), zoom: 1, px: 0, py: 0, cut: 0, cutAxis: 'y' };
const CUT_AXES = ['y', 'x', 'z'];
const PITCH_MIN = -Math.PI / 2, PITCH_MAX = Math.PI / 2;
function clampPitch(p) { return Math.min(PITCH_MAX, Math.max(PITCH_MIN, p)); }
// Which end of the axis the cut starts from: 1 the high end, -1 the low end.
// It is the end the camera stands at, so turning the camera round or below swaps it.
function cutSide(axis, basis) {
  if (axis === 'x') return basis.toward[0] < 0 ? -1 : 1;
  if (axis === 'z') return basis.toward[2] < 0 ? -1 : 1;
  return basis.toward[1] < 0 ? -1 : 1;
}
// The coordinates kept along the axis (lo..hi) and the layer at the cut (null when nothing is cut),
// for n hidden layers out of extent, cut from the given end.
function cutKeep(from, n, extent) {
  if (!n) return { lo: -Infinity, hi: Infinity, face: null };
  return from < 0 ? { lo: n, hi: Infinity, face: n } : { lo: -Infinity, hi: extent - 1 - n, face: extent - 1 - n };
}
// Screen right, screen down and towards the camera, as world vectors.
function orbitBasis(view) {
  const sy = Math.sin(view.yaw), cy = Math.cos(view.yaw), sp = Math.sin(view.pitch), cp = Math.cos(view.pitch);
  return { right: [cy, 0, -sy], down: [sy * sp, -cp, cy * sp], toward: [sy * cp, sp, cy * cp] };
}
// The six faces of a unit block: normal, corners, and the shade the light gives it.
const ORBIT_FACES = [
  { n: [0, 1, 0], k: 1, q: [[0, 1, 0], [1, 1, 0], [1, 1, 1], [0, 1, 1]] },
  { n: [0, -1, 0], k: 0.5, q: [[0, 0, 0], [1, 0, 0], [1, 0, 1], [0, 0, 1]] },
  { n: [1, 0, 0], k: 0.82, q: [[1, 1, 0], [1, 1, 1], [1, 0, 1], [1, 0, 0]] },
  { n: [-1, 0, 0], k: 0.74, q: [[0, 1, 0], [0, 1, 1], [0, 0, 1], [0, 0, 0]] },
  { n: [0, 0, 1], k: 0.66, q: [[0, 1, 1], [1, 1, 1], [1, 0, 1], [0, 0, 1]] },
  { n: [0, 0, -1], k: 0.88, q: [[0, 1, 0], [1, 1, 0], [1, 0, 0], [0, 0, 0]] },
];
const orbitKey = (x, y, z) => ((x + 512) * 1024 + (y + 512)) * 1024 + (z + 512);
// The blocks to draw with the faces not against a neighbour. A neighbour hides a face only when it is
// at least as opaque, so a highlighted layer keeps its faces against the dimmed ones. Air (_) hides nothing.
function orbitScene(st, opt = {}) {
  const layers = expandedLayers(st), n = layers.length, [W, D] = dims(st);
  const hi = opt.hi ?? -1, axis = CUT_AXES.includes(opt.cutAxis) ? opt.cutAxis : 'y';
  // The cut counts the structure's own layers along the axis; side blocks are cut at the same planes.
  // Everything but the layer at the cut is dimmed so the cut stands out.
  const keep = cutKeep(opt.cutFrom ?? 1, opt.cut || 0, { x: W, y: n, z: D }[axis]);
  const kept = o => o[axis] >= keep.lo && o[axis] <= keep.hi;
  const dim = o => keep.face !== null && o[axis] !== keep.face;
  const all = [];
  layers.forEach(({ rows, li }, k) => {
    const y = n - 1 - k;
    rows.forEach((row, z) => {
      for (let x = 0; x < row.length; x++) {
        const c = row[x], o = { x, y, z, c, li, st, air: c === '_', alpha: hi >= 0 && li !== hi ? 0.18 : 1 };
        if (c !== ' ' && kept(o)) { o.dim = dim(o); all.push(o); }
      }
    });
  });
  // Side structures are drawn as solid as the structure (a faint overlay was hard to read) and told apart by their outline.
  // A side block where the structure already has one is left out, so the two never fight over a cell.
  const own = new Set(all.filter(o => !o.air).map(o => orbitKey(o.x, o.y, o.z)));
  for (const o of opt.side || []) if (kept(o) && !(o.c !== '_' && own.has(orbitKey(o.x, o.y, o.z)))) all.push({ ...o, air: o.c === '_', alpha: hi >= 0 ? 0.18 : 1, dim: dim(o) });
  const grid = new Map();
  for (const o of all) { const key = orbitKey(o.x, o.y, o.z), had = grid.get(key); if (!o.air && (!had || had.side)) grid.set(key, o); }
  const cells = [];
  for (const o of all) {
    o.exposed = [];
    if (!o.air) ORBIT_FACES.forEach((f, i) => {
      const b = grid.get(orbitKey(o.x + f.n[0], o.y + f.n[1], o.z + f.n[2]));
      if (!b || b.alpha < o.alpha) o.exposed.push(i);
    });
    if (o.air || o.exposed.length) cells.push(o);
  }
  return { cells, n, W, D, center: [W / 2, n / 2, D / 2], radius: Math.hypot(W, n, D) / 2, cutFrom: opt.cut ? opt.cutFrom ?? 1 : 0 };
}
// The cells in drawing order, farthest first, each with the faces turned to the camera.
function orbitOrder(scene, basis) {
  const t = basis.toward, out = [];
  for (const cell of scene.cells) {
    const faces = cell.air ? [] : cell.exposed.filter(i => { const m = ORBIT_FACES[i].n; return m[0] * t[0] + m[1] * t[1] + m[2] * t[2] > 1e-9; });
    if (!cell.air && !faces.length) continue;
    out.push({ cell, faces, d: (cell.x + 0.5) * t[0] + (cell.y + 0.5) * t[1] + (cell.z + 0.5) * t[2] });
  }
  return out.sort((a, b) => a.d - b.d);
}
// World point to canvas point for this view. The scale fits the structure at any angle, times the zoom.
function orbitProjector(cv, scene, view) {
  const { right: r, down: d } = orbitBasis(view), [cx, cy, cz] = scene.center;
  const s = Math.min(34, Math.min(cv.width, cv.height) / (2 * scene.radius + 1)) * view.zoom;
  const ox = cv.width / 2 + view.px, oy = cv.height / 2 + view.py;
  const P = (x, y, z) => { x -= cx; y -= cy; z -= cz; return [ox + s * (r[0] * x + r[1] * y + r[2] * z), oy + s * (d[0] * x + d[1] * y + d[2] * z)]; };
  P.scale = s;
  return P;
}
// Draws the scene and keeps the drawn faces in cv._hits for isoHit. While dragging (fast) the letters are left out.
function paintOrbit(cv, scene, view, fast) {
  const ctx = cv.getContext('2d'), basis = orbitBasis(view), P = orbitProjector(cv, scene, view), s = P.scale;
  ctx.clearRect(0, 0, cv.width, cv.height);
  const hits = []; cv._hits = hits;
  // A big structure drops the outlines while dragging; colours are worked out once per symbol and face.
  const outline = !fast || scene.cells.length < 4000, colours = new Map();
  ctx.lineWidth = 1;
  const poly = (pts, fill, alpha, stroke) => {
    ctx.beginPath(); ctx.moveTo(pts[0][0], pts[0][1]); for (let k = 1; k < pts.length; k++) ctx.lineTo(pts[k][0], pts[k][1]); ctx.closePath();
    ctx.globalAlpha = alpha; if (fill) { ctx.fillStyle = fill; ctx.fill(); }
    if (outline || !fill) { ctx.strokeStyle = stroke || '#0004'; ctx.lineWidth = stroke === SIDE_LIT ? 3 : stroke === SIDE_OUTLINE ? 2 : 1; ctx.stroke(); }
  };
  const colour = (o, i) => {
    const key = o.c + (o.side || '') + i + (o.dim ? 'd' : '');
    let v = colours.get(key);
    if (!v) { const col = symColor(o.c, o.st), k = ORBIT_FACES[i].k * (o.dim ? CUT_DIM : 1); v = k === 1 ? col : shade(col, k); colours.set(key, v); }
    return v;
  };
  const corners = (o, f) => f.q.map(([a, b, c]) => P(o.x + a, o.y + b, o.z + c));
  const litSpot = S.sideHi ? S.sideHi.j + ':' + S.sideHi.k : null;
  ctx.font = '600 62px Consolas'; ctx.textAlign = 'center'; ctx.textBaseline = 'middle';
  for (const { cell: o, faces } of orbitOrder(scene, basis)) {
    if (o.air) { poly(corners(o, ORBIT_FACES[0]), null, o.alpha * 0.7, '#7a9aa6'); continue; }
    const polys = faces.map(i => corners(o, ORBIT_FACES[i]));
    faces.forEach((i, k) => poly(polys[k], colour(o, i), o.alpha, o.side ? (o.at === litSpot ? SIDE_LIT : SIDE_OUTLINE) : null));
    hits.push(o.side ? { faces: polys, side: o.side } : { faces: polys, li: o.li, x: o.x, z: o.z });
    // The letter is painted on every face turned to the camera, as a texture would be, so it turns and leans with the block.
    if (!fast && !o.side && s >= 14 && o.alpha === 1) faces.forEach((i, k) => {
      const m = faceFrame(polys[k]);
      if (m[6] < s * s * 0.15) return;
      ctx.globalAlpha = 1; ctx.fillStyle = letterOn(colour(o, i));
      ctx.setTransform(m[0] / 100, m[1] / 100, m[2] / 100, m[3] / 100, m[4], m[5]); ctx.fillText(o.c, 50, 54);
      ctx.setTransform(1, 0, 0, 1, 0, 0);
    });
  }
  ctx.globalAlpha = 1;
  if (view.cut) { ctx.fillStyle = themeInk(); ctx.font = '12px sans-serif'; ctx.textAlign = 'left'; ctx.textBaseline = 'top'; ctx.fillText(t('cutNote', view.cut, t(CUT_LABEL[view.cutAxis] || 'cutTop')), 6, 6); }
}
// Canvas text follows the theme: the page's ink for text on the background, and black or white by the face for a letter on a block.
function themeInk() { return getComputedStyle(document.documentElement).getPropertyValue('--ink').trim() || '#2b2a27'; }
function letterOn(face) {
  let r, g, b, m;
  if ((m = /^#([0-9a-f]{6})$/i.exec(face))) { const v = parseInt(m[1], 16); r = v >> 16; g = (v >> 8) & 255; b = v & 255; }
  else if ((m = /rgb\((\d+),\s*(\d+),\s*(\d+)/.exec(face))) [r, g, b] = m.slice(1).map(Number);
  else if ((m = /hsl\((\d+) (\d+)% (\d+)%\)/.exec(face))) return +m[3] >= 55 ? '#000a' : '#fffd';
  else return '#000a';
  return 0.299 * r + 0.587 * g + 0.114 * b >= 140 ? '#000a' : '#fffd';
}
const SIDE_OUTLINE = '#e08a00', SIDE_LIT = '#ff2d55';
// The colour factor for the layers off the cut, and the button word of each cut axis.
const CUT_DIM = 0.5, CUT_LABEL = { y: 'cutTop', x: 'cutSide', z: 'cutFront' };
// The screen map of a face for its letter: a 100-unit square onto the face's parallelogram, as [a, b, c, d, e, f, area].
// Of the four turns, the one not mirrored whose down points most down on screen and whose right points most right.
function faceFrame(q) {
  let best = null, bestScore = -Infinity;
  for (let r = 0; r < 4; r++) {
    const a = q[r], b = q[(r + 1) % 4], d = q[(r + 3) % 4];
    let u = [b[0] - a[0], b[1] - a[1]], v = [d[0] - a[0], d[1] - a[1]];
    const det = u[0] * v[1] - u[1] * v[0];
    if (det < 0) [u, v] = [v, u];
    const score = v[1] / (Math.hypot(v[0], v[1]) || 1) + u[0] / (Math.hypot(u[0], u[1]) || 1);
    if (score > bestScore) { bestScore = score; best = [u[0], u[1], v[0], v[1], a[0], a[1], Math.abs(det)]; }
  }
  return best;
}
function dotN(i, v) { const m = ORBIT_FACES[i].n; return m[0] * v[0] + m[1] * v[1] + m[2] * v[2]; }
// Choices made in the settings dialog. A missing one is off.
const SETTINGS = (() => { try { const v = JSON.parse(localStorage.getItem('dmb-editor-settings') || '{}'); return v && typeof v === 'object' ? v : {}; } catch (_) { return {}; } })();
function setting(key) { return SETTINGS[key] === true; }
function setSetting(key, on) { SETTINGS[key] = on; try { localStorage.setItem('dmb-editor-settings', JSON.stringify(SETTINGS)); } catch (_) { /* storage full or off: the choice lasts until the page closes */ } }
// Views kept per structure in localStorage, by kind and name ("structure:Name"), oldest first.
// An entry holds the view fields and sideShut (the offsets list folded).
const VIEW_STORE_KEY = 'dmb-editor-views', VIEW_STORE_MAX = 200;
const VIEW_FIELDS = ['yaw', 'pitch', 'zoom', 'px', 'py', 'cut', 'cutAxis'];
function viewKeyOf(kind, o) { return o && typeof o.name === 'string' && o.name ? kind + ':' + o.name : ''; }
function viewPatch(view) { return Object.fromEntries(VIEW_FIELDS.map(k => [k, view[k]])); }
function viewFromStore(store, key) {
  const e = (key && store && store[key]) || {}, v = { ...VIEW_HOME };
  for (const k of ['yaw', 'px', 'py']) if (Number.isFinite(e[k])) v[k] = e[k];
  if (Number.isFinite(e.pitch)) v.pitch = clampPitch(e.pitch);
  if (Number.isFinite(e.zoom)) v.zoom = Math.min(12, Math.max(0.2, e.zoom));
  if (Number.isInteger(e.cut) && e.cut >= 0) v.cut = e.cut;
  if (CUT_AXES.includes(e.cutAxis)) v.cutAxis = e.cutAxis;
  return v;
}
// A new store with the patch merged into the key's entry, which moves to the newest place.
function viewStorePut(store, key, patch) {
  const out = { ...store }, prev = out[key];
  delete out[key];
  out[key] = { ...(prev && typeof prev === 'object' ? prev : {}), ...patch };
  const keys = Object.keys(out);
  for (let i = 0; i < keys.length - VIEW_STORE_MAX; i++) delete out[keys[i]];
  return out;
}
// A renamed structure takes its entry along; it replaces one already under the new name.
function viewStoreRename(store, from, to) {
  if (!from || !to || from === to || !(from in store)) return store;
  const out = { ...store }, e = out[from];
  delete out[from]; delete out[to]; out[to] = e;
  return out;
}
function viewStoreRead() {
  try { const v = JSON.parse(localStorage.getItem(VIEW_STORE_KEY) || '{}'); return v && typeof v === 'object' && !Array.isArray(v) ? v : {}; } catch (_) { return {}; }
}
function viewStoreWrite(store) { try { localStorage.setItem(VIEW_STORE_KEY, JSON.stringify(store)); } catch (_) { /* storage full or off: the view lives on in memory */ } }
function saveView(view = S.view) { if (setting('keepView') && view && view.key) viewStoreWrite(viewStorePut(viewStoreRead(), view.key, viewPatch(view))); }
function viewEntry() { const f = curFile(), key = f ? viewKeyOf(f.kind, curObj()) : ''; return key ? viewStoreRead()[key] || {} : {}; }
// The view of the structure being edited: its remembered one (when the setting keeps views), else home.
// A redraw keeps it, also when an undo or a reload rebuilt the object, and a
// rename of the same object carries it on. An emptied name keeps the last key until a new one is typed.
function orbitView() {
  const f = curFile(), o = curObj(), key = f ? viewKeyOf(f.kind, o) : '';
  const v = S.view;
  if (v && o && v.ref === o) {
    if (key && v.key !== key) {
      if (v.key) viewStoreWrite(viewStoreRename(viewStoreRead(), v.key, key));
      v.key = key; saveView(v);
    }
    return v;
  }
  if (v && key && v.key === key) { v.ref = o; return v; }
  S.view = { ...viewFromStore(key && setting('keepView') ? viewStoreRead() : {}, key), key, ref: o };
  return S.view;
}
function drawIso(cv, st, hi, fast = false) {
  const view = orbitView();
  cv._scene = orbitScene(st, { hi, cut: view.cut, cutAxis: view.cutAxis, cutFrom: cutSide(view.cutAxis, orbitBasis(view)), side: sideCells(st, S.sideViews || {}) });
  paintOrbit(cv, cv._scene, view, fast);
}

