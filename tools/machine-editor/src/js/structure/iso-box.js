// The 3D view in the shape card: the canvas, the cut buttons and the counts it shows. The drawing itself is in view3d.js.
// Left drag turns, right or middle drag (or Shift + left) moves, the wheel zooms and Ctrl + wheel cuts
// layers along the axis the buttons above pick. A click without a drag paints the block under it.
function isoBox({ st, redraw }) {
  const iso = h('canvas', { class: 'iso', width: 340, height: 280, title: t('isoHint') }), view = orbitView();
  const highlighted = () => (S.hi ? S.layer : -1), draw = () => drawIso(iso, st, highlighted());
  const v = {
    iso, view, draw,
    at: e => { const r = iso.getBoundingClientRect(); return [(e.clientX - r.left) * iso.width / (r.width || iso.width), (e.clientY - r.top) * iso.height / (r.height || iso.height)]; },
    // The cut follows the camera: once it passes to the other end, the scene is cut again.
    repaint: fast => {
      if (iso._scene && iso._scene.cutFrom && iso._scene.cutFrom !== cutSide(view.cutAxis, orbitBasis(view))) drawIso(iso, st, highlighted(), fast);
      else paintOrbit(iso, iso._scene, view, fast);
    },
    hit: e => isoHit(iso, v.at(e), highlighted()),
    paintAt: hit => { S.layer = hit.li; setCell(st, hit.li, hit.x, hit.z, S.brush); redraw(); },
  };
  const axes = cutAxisButtons(v);
  const home = () => { Object.assign(view, VIEW_HOME); saveView(view); axes.mark(); draw(); };
  isoDrag(v);
  iso.addEventListener('dblclick', e => { if (!isoHit(iso, v.at(e))) home(); });
  iso.addEventListener('wheel', e => { e.preventDefault(); if (e.ctrlKey) wheelCut(v, e); else wheelZoom(v, e); }, { passive: false });
  const side = () => (inStructureFile() ? sideBox(st, draw) : null);
  const box = h('div', { class: 'isobox' }, axes.row, iso, h('div', { class: 'row' },
    h('button', { class: 'mini', title: t('resetViewTip'), onclick: home }, t('resetView')),
    h('label', { class: 'small' }, h('input', { type: 'checkbox', checked: !!S.hi, onchange: e => { S.hi = e.target.checked; draw(); } }), t('highlightLayer'))),
  repeatCounts(st, draw), side());
  // Edits outside the shape card (tierStructures, the other side structures) reach the view and the offsets list here.
  iso._redraw = () => {
    draw();
    const old = box.querySelector('.sideview'), next = side();
    if (old && next) old.replaceWith(next); else if (old) old.remove(); else if (next) box.append(next);
  };
  return { box, draw };
}

function cutAxisButtons({ view, draw }) {
  const mark = () => row.querySelectorAll('button').forEach(b => b.classList.toggle('on', b.dataset.axis === view.cutAxis));
  const row = h('div', { class: 'row small cutaxes', title: t('cutAxesTip') }, t('cutAxes'), ' ', CUT_AXES.map(ax => h('button', {
    class: 'mini', 'data-axis': ax,
    onclick: () => { view.cutAxis = ax; view.cut = 0; saveView(view); mark(); draw(); }
  }, t(CUT_LABEL[ax]))), h('span', { class: 'mute' }, t('cutHint')));
  mark();
  return { row, mark };
}

// How many times each repeat stands in the view. The material counts follow it.
function repeatCounts(st, draw) {
  const reps = slicesOf(st);
  if (!reps.length) return null;
  return h('div', { class: 'row small' }, t('repeatView'), ' ', reps.map(rep => h('span', null, reps.length > 1 ? rep.name + ' ' : '',
    h('input', {
      type: 'number', min: rep.min, max: rep.max, value: sliceViewCount(rep), style: 'width:48px',
      oninput: e => {
        if (e.target.value === '') return;
        S.sliceViews = { ...(S.sliceViews || {}), [rep.name]: +e.target.value }; draw();
        const mc = $('#editor [data-sec="materials"]'); if (mc) mc.replaceWith(materialsCard(st));
      }
    }), ' ')));
}

function isoDrag({ iso, view, at, repaint, hit, paintAt }) {
  let frame = 0;
  const repaintSoon = () => { if (!frame) frame = requestAnimationFrame(() => { frame = 0; repaint(true); }); };
  iso.addEventListener('contextmenu', e => e.preventDefault());
  iso.addEventListener('mousedown', e => { if (e.button === 1) e.preventDefault(); });
  iso.addEventListener('pointerdown', e => {
    if (e.button > 2) return;
    if (e.button === 1) e.preventDefault();
    S.isoDrag = { p: at(e), pan: e.button !== 0 || e.shiftKey, button: e.button, moved: false };
    try { iso.setPointerCapture(e.pointerId); } catch (_) { /* a synthetic pointer has nothing to capture */ }
  });
  iso.addEventListener('pointermove', e => {
    const d = S.isoDrag; if (!d || !e.buttons) return;
    const p = at(e), dx = p[0] - d.p[0], dy = p[1] - d.p[1];
    if (!d.moved && Math.hypot(dx, dy) < 4) return;
    d.moved = true; d.p = p;
    if (d.pan) { view.px += dx; view.py += dy; } else { view.yaw -= dx * 0.01; view.pitch = clampPitch(view.pitch + dy * 0.01); }
    repaintSoon();
  });
  iso.addEventListener('pointerup', e => {
    const d = S.isoDrag; S.isoDrag = null;
    if (!d) return;
    if (d.moved) { if (frame) { cancelAnimationFrame(frame); frame = 0; } repaint(false); saveView(view); return; }
    if (d.button !== 0 || d.pan) return;
    const block = hit(e);
    if (block) paintAt(block);
  });
}
function wheelCut({ iso, view, draw }, e) {
  const sc = iso._scene, extent = { x: sc.W, y: sc.n, z: sc.D }[view.cutAxis] ?? sc.n;
  const ax = view.cutAxis.toUpperCase(), far = setting('flipFar' + ax) && cutSide(view.cutAxis, orbitBasis(view)) < 0;
  const flip = setting('flipCut' + ax) !== far;
  const cut = Math.min(Math.max(0, view.cut + (e.deltaY > 0 !== flip ? 1 : -1)), Math.max(0, extent - 1));
  if (cut !== view.cut) { view.cut = cut; saveView(view); draw(); }
}
function wheelZoom({ iso, view, at, repaint }, e) {
  const zoom = Math.min(12, Math.max(0.2, view.zoom * Math.exp(-e.deltaY * 0.0015))), f = zoom / view.zoom, [mx, my] = at(e);
  // The point under the cursor stays put.
  view.px = mx - iso.width / 2 - (mx - iso.width / 2 - view.px) * f; view.py = my - iso.height / 2 - (my - iso.height / 2 - view.py) * f;
  view.zoom = zoom; repaint(false); saveView(view);
}
