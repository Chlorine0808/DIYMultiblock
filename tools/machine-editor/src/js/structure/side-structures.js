// ---------------------------------------------------------------- side structures (tierStructures)
// tierStructures as the game reads them (StructureJsonReader): no name skips the entry, an offset with
// fewer than three numbers skips that offset, and no offsets means one spot at the controller. target
// counts [right, up, back] from the controller's front; anchor is a symbol of the side structure
// (null: Q, else the bottom-left-front corner). Any other anchor is kept as bad, which the game refuses.
function tierRefs(st) {
  const xyz = a => (Array.isArray(a) && a.length >= 3 ? a.slice(0, 3).map(v => Math.trunc(+v) || 0) : null);
  const sym = o => (o.anchor == null ? null : typeof o.anchor === 'string' && o.anchor.length === 1 ? o.anchor : undefined);
  // j and k keep the entry's and the offset's index in the JSON, for lighting a spot from its row.
  return (st.tierStructures || []).map((ts, j) => [ts, j]).filter(([ts]) => ts && typeof ts.name === 'string').map(([ts, j]) => {
    const pairs = !Array.isArray(ts.offsets) ? [{ target: [0, 0, 0], anchor: null, k: -1 }]
      : ts.offsets.map((o, k) => Array.isArray(o) ? (xyz(o) && { target: xyz(o), anchor: null, k })
        : o && typeof o === 'object' && xyz(o.target) ? { target: xyz(o.target), anchor: sym(o), bad: sym(o) === undefined, k } : null).filter(Boolean);
    return { j, name: ts.name, tier: ts.tier ?? 1, component: ts.component || 'structure', count: String(ts.mode).toLowerCase() === 'count', pairs };
  });
}
function refsByComponent(refs) { const m = new Map(); for (const r of refs) { if (!m.has(r.component)) m.set(r.component, []); m.get(r.component).push(r); } return m; }
// StructurePreviewPlan.sideMaxima: the highest value each component can take.
function sideMaxima(refs) {
  const out = {};
  for (const [comp, rs] of refsByComponent(refs)) {
    const count = rs.every(r => r.count);
    const max = rs.reduce((m, r) => count ? m + r.pairs.length : r.count ? m : Math.max(m, r.tier), 0);
    if (max > 0) out[comp] = max;
  }
  return out;
}
// StructurePreviewPlan.sidePlacements: a tier component stands its best ref up to the value at all its
// spots, a count component fills that many spots in order. A missing value means the maximum.
function sidePlacements(refs, values) {
  const out = [], maxima = sideMaxima(refs);
  for (const [comp, rs] of refsByComponent(refs)) {
    const v = values[comp] ?? maxima[comp] ?? 0;
    if (v <= 0) continue;
    if (rs.every(r => r.count)) {
      let left = v;
      for (const r of rs) for (const p of r.pairs) { if (left-- <= 0) break; out.push({ structure: r.name, ref: r, pair: p }); }
    } else {
      const best = rs.filter(r => !r.count && r.tier <= v && r.pairs.length).reduce((b, r) => (!b || r.tier > b.tier ? r : b), null);
      if (best) for (const p of best.pairs) out.push({ structure: best.name, ref: best, pair: p });
    }
  }
  return out;
}
// StructureShape.toProcessed / toAuthored: a drawn (col, layer, row) and StructureLib's (A, B, C).
function shapeRowsIn(shape, layer) { return !shape.length ? 0 : layer >= 0 && layer < shape.length ? shape[layer].length : shape[0].length; }
function isVerticalFacing(f) { return /^(up|down)$/i.test(f || ''); }
function shapeToProcessed(shape, facing, col, layer, row) {
  if (isVerticalFacing(facing)) return [col, row, /^down$/i.test(facing) ? shape.length - 1 - layer : layer];
  return [col, layer, shapeRowsIn(shape, layer) - 1 - row];
}
function shapeToAuthored(shape, facing, a, b, c) {
  if (isVerticalFacing(facing)) return [a, /^down$/i.test(facing) ? shape.length - 1 - c : c, b];
  return [a, b, shapeRowsIn(shape, b) - 1 - c];
}
// SideAnchor: the side structure's min form as processed (A, B, C) cells, Q left out (it only marks the
// anchor), and the cell standing on the spot: the first anchor symbol in StructureLib's scan order (B,
// then C, then A), else Q, else the bottom-left-front corner (A 0, lowest B, C 0). Null: symbol not drawn.
function sideShapeCells(sub) {
  const shape = expandedLayers(sub, slicesOf(sub).map(r => r.min)).map(l => l.rows), out = [];
  shape.forEach((rows, layer) => rows.forEach((row, rz) => {
    for (let x = 0; x < row.length; x++) {
      if (row[x] !== ' ') out.push({ c: row[x], p: shapeToProcessed(shape, sub.defaultFacing, x, layer, rz) });
    }
  }));
  const order = (u, v) => u.p[1] - v.p[1] || u.p[2] - v.p[2] || u.p[0] - v.p[0];
  out.sort(order);
  const bCount = isVerticalFacing(sub.defaultFacing) ? (shape[0] || []).length : shape.length;
  return { cells: out, find: c => (out.find(e => e.c === c) || {}).p || null, corner: [0, Math.max(bCount - 1, 0), 0] };
}
function sideAnchorCell(sub, symbol) {
  const sc = sideShapeCells(sub);
  if (symbol != null) return sc.find(symbol);
  return sc.find('Q') || sc.corner;
}
// The base StructureLib is given so the anchor cell stands on target = [right, up, back] (SideAnchor.baseOffset).
function sideBase(target, cell) { return [cell[0] - target[0], cell[1] + target[1], cell[2] - target[2]]; }
// The side structures standing for these component values, as cells of the machine's 3D view. Each is
// checked with the machine's controller and facing at the base that stands its anchor cell on the
// target (StructureAgent); a cell at (A, B, C) of it stands at (A, B, C) - base from the controller.
function sideCells(st, values) {
  const refs = tierRefs(st);
  if (!refs.length) return [];
  const shape = expandedLayers(st).map(l => l.rows), n = shape.length;
  let q = [0, 0, 0];
  shape.some((rows, k) => rows.some((row, z) => { const x = row.indexOf('Q'); if (x >= 0) q = shapeToProcessed(shape, st.defaultFacing, x, k, z); return x >= 0; }));
  const out = [];
  sidePlacements(refs, values).forEach((p, k) => {
    const sub = allStructures().find(s => s.name === p.structure);
    if (!sub || p.pair.bad) return;
    const cell = sideAnchorCell(sub, p.pair.anchor);
    if (!cell) return;
    const base = sideBase(p.pair.target, cell);
    for (const { c, p: [a, b, cc] } of sideShapeCells(sub).cells) {
      if (c === 'Q') continue;
      const [col, ml, mr] = shapeToAuthored(shape, st.defaultFacing, a - base[0] + q[0], b - base[1] + q[1], cc - base[2] + q[2]);
      out.push({ x: col, y: n - 1 - ml, z: mr, c, li: -1, st: sub, side: p.structure, spot: k, at: p.ref.j + ':' + p.pair.k });
    }
  });
  return out;
}
// Under the 3D view: a value box per component, as NEI's slider, and every offset with a mark when it is drawn.
function sideBox(st, redraw3d) {
  const refs = tierRefs(st);
  if (!refs.length) return null;
  const maxima = sideMaxima(refs), names = new Set(allStructures().map(s => s.name));
  const xyz = a => a.join(' ');
  const rows = [];
  const list = h('ul', { class: 'sidelist small' }, refs.map(r => h('li', null,
    h('b', null, r.name), ' · ', r.component, ' · ', r.count ? t('sideCount') : 'Tier ' + r.tier,
    names.has(r.name) ? null : h('span', { class: 'reperr' }, ' ', t('sideMissing')),
    h('ul', null, r.pairs.map(p => { const li = h('li', null, 'target ', xyz(p.target), ' · anchor ', anchorText(r.name, p.anchor)); rows.push([p, li]); return li; })))));
  const mark = () => { const on = new Set(sidePlacements(refs, S.sideViews || {}).map(p => p.pair)); for (const [p, li] of rows) li.classList.toggle('on', on.has(p)); };
  mark();
  // The list folds under its heading; the fold is kept with the structure's view (O3).
  const fold = h('details', { class: 'sidefold', open: !viewEntry().sideShut },
    h('summary', { class: 'small' }, t('sideList', rows.length)),
    isVerticalFacing(st.defaultFacing) ? null : h('div', { class: 'small mute', title: t('sideDirTip') }, t('sideDir')), list);
  fold.addEventListener('toggle', () => { const v = orbitView(); if (v.key) viewStoreWrite(viewStorePut(viewStoreRead(), v.key, { sideShut: !fold.open })); });
  return h('div', { class: 'sideview' },
    h('div', { class: 'row small', title: t('sideViewTip') }, t('sideView'), ' ', Object.entries(maxima).map(([comp, max]) => h('span', null, comp + ' ',
      h('input', {
        type: 'number', min: 0, max, value: (S.sideViews || {})[comp] ?? max, style: 'width:48px',
        oninput: e => { if (e.target.value === '') return; S.sideViews = { ...(S.sideViews || {}), [comp]: Math.min(max, Math.max(0, +e.target.value)) }; redraw3d(); mark(); }
      }), ' '))),
    fold);
}
function insidePoly([px, py], pts) {
  let inside = false;
  for (let a = 0, b = pts.length - 1; a < pts.length; b = a++) {
    const [xa, ya] = pts[a], [xb, yb] = pts[b];
    if ((ya > py) !== (yb > py) && px < (xb - xa) * (py - ya) / (yb - ya) + xa) inside = !inside;
  }
  return inside;
}
// The front-most drawn block under a canvas point, or null.
// A side block in front answers nothing: it covers the structure's block behind it.
// only >= 0: skip the faces of other layers (a highlighted layer is the only one that can be painted).
function isoHit(cv, pt, only = -1) {
  const hs = cv._hits || [];
  for (let k = hs.length - 1; k >= 0; k--) {
    if (only >= 0 && !hs[k].side && hs[k].li !== only) continue;
    if (hs[k].faces.some(f => insidePoly(pt, f))) return hs[k].side ? null : hs[k];
  }
  return null;
}
function shade(col, k) {
  const m = /hsl\((\d+) (\d+)% (\d+)%\)/.exec(col);
  if (m) return `hsl(${m[1]} ${m[2]}% ${Math.round(m[3] * k)}%)`;
  const v = parseInt(col.slice(1), 16); const r = (v >> 16) & 255, g = (v >> 8) & 255, b = v & 255;
  return `rgb(${r * k | 0},${g * k | 0},${b * k | 0})`;
}

