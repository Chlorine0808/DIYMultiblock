function renderStructure(ed, st) {
  if (!st.layers) st.layers = [];
  if (!st.mappings) st.mappings = {};
  ed.append(h('div', { id: 'guide-slot' })); refreshGuide();
  ed.append(problemsCard());
  ed.append(h('section', { class: 'card', 'data-sec': 'basics' }, h('h2', null, t('basics')), h('div', { class: 'grid2' },
    h('label', null, 'name'), textField(st, 'name', { ph: t('idPh') }),
    h('label', null, t('displayName')), textField(st, 'displayName'),
    h('label', { title: t('stIconTip') }, t('stIcon')), idField(st, 'icon', 'item'),
    h('label', null, t('recipeGroup')), h('input', {
      value: groupsOf(st).join(', '), placeholder: t('commaSep'),
      oninput: e => { const g = e.target.value.split(',').map(s => s.trim()).filter(Boolean); setKey(st, 'recipeGroup', g.length ? g : undefined); changed(); }
    }),
    h('div', { class: 'reclinks', style: 'display:contents' }, ...recipeLinks(st)),
  ), advGroup('stBasics', t('advanced'), [['tintColor', t('colour')], ['tier', 'Tier'], ['defaultFacing', t('facing')], ['speedMultiplier', t('speedMul')], ['energyMultiplier', t('energyMul')], ['batchMax', t('batchMinMax')], ['durationPolicy', t('durationEval')]].filter(([k]) => has(st, k)).map(([, l]) => l),
    h('div', { class: 'grid2' },
      h('label', null, t('colour')), h('span', { class: 'row' }, h('input', { type: 'color', value: st.tintColor || '#888888', oninput: e => { st.tintColor = e.target.value.toUpperCase(); changed(); } }),
        h('button', { class: 'mini', onclick: () => { delete st.tintColor; changed({ editor: true }); } }, t('remove'))),
      h('label', null, 'Tier'), textField(st, 'tier', { num: true, w: 60 }),
      h('label', null, t('facing')), selectField(st, 'defaultFacing', [['', t('facingSide')], ['UP'], ['DOWN']]),
      h('label', null, t('speedMul')), exprField(st, 'speedMultiplier', { ph: t('speedPh'), ctx: 'speed' }),
      h('label', null, t('energyMul')), exprField(st, 'energyMultiplier', { ph: '1.0', ctx: 'energyMul' }),
      h('label', null, t('batchMinMax')), h('span', { class: 'row' }, exprField(st, 'batchMin', { ph: '1', w: 100, ctx: 'batch' }), exprField(st, 'batchMax', { ph: '1', w: 140, ctx: 'batch' })),
      h('label', null, t('durationEval')), selectField(st, 'durationPolicy', [['', t('onStartDefault')], ['perTick', t('perTickEvery')]]),
    ))));
  const shapeCard = h('section', { class: 'card', 'data-sec': 'shape' });
  ed.append(shapeCard); renderShape(shapeCard, st);
  ed.append(mappingsCard(st));
  ed.append(materialsCard(st));
  ed.append(requirementsCard(st));
  ed.append(portsCard(st));
  const advSet = [['tierStructures', t('tierStructs')], ['variables', tx(['変数', 'variables'])], ['periodic', 'periodic'], ['redstoneOutputs', tx(['レッドストーン出力', 'redstone outputs'])], ['conditions', t('machineConds')]].filter(([k]) => has(st, k)).map(([, l]) => l);
  ed.append(advGroup('stCards', t('advMachine'), advSet, tierStructuresCard(st), variablesCard(st), conditionsCard(st, t('machineConds'), t('machineCondsHint'))));
  ed.append(deleteRow('confirmDeleteStructure'));
}

// min and max of a layer's repeat; both empty removes repeat, so the layer stands once.
// The set a layer stands in, by name: layers next to each other with one set name repeat together.
function setInput(st, li, redraw) {
  const l = st.layers[li];
  return h('div', { title: t('layerSetTip') }, h('span', { class: 'small mute' }, t('layerSet')), h('br'),
    h('input', {
      value: l.set != null && !l.set.startsWith('\u0000') ? l.set : '', style: 'width:110px', onchange: e => {
        const v = e.target.value.trim();
        if (v) l.set = v; else { delete l.set; delete l.setNested; }
        redraw();
      }
    }));
}
function repeatInputs(layer, redraw, ofSet) {
  const r = layer.repeat || {};
  const set = (key, v) => {
    const next = { ...(layer.repeat || {}) };
    if (v === '') delete next[key]; else next[key] = Math.round(+v);
    if (Object.keys(next).length) layer.repeat = next; else delete layer.repeat;
    redraw();
  };
  const box = (key) => h('input', { type: 'number', min: 0, value: r[key] ?? '', placeholder: key, style: 'width:56px', onchange: e => set(key, e.target.value) });
  const bad = layer.repeat && !repeatRangeOk(r.min ?? 1, r.max ?? r.min ?? 1);
  return h('div', { title: t('repeatTip') }, h('span', { class: 'small mute' }, t(ofSet ? 'repeatSet' : 'repeatLayer')), h('br'), box('min'), '〜', box('max'),
    bad ? h('div', { class: 'small reperr', style: 'color:var(--err, #c0392b)' }, t('repeatBad')) : null);
}

function renderShape(card, st) {
  card.replaceChildren();
  const n = st.layers.length;
  if (S.layer >= n) S.layer = Math.max(0, n - 1);
  const [W, D] = dims(st);
  // In structure IO the anchor (anchor, else Q) is a mark rather than a block: named so in the palette and outlined in the cells.
  const anchor = curFile() && curFile().kind === 'pattern' && !st.shape ? (st.anchor || 'Q') : null;
  const symbols = [...new Set([...(anchor ? [anchor] : []), 'Q', '_', ' ', ...Object.keys(st.mappings || {}).filter(c => !(c in RESERVED))])];
  if (!symbols.includes(S.brush)) S.brush = symbols[3] || 'Q';
  const redraw = () => { renderShape(card, st); changed(); };

  const resize = (w, d) => {
    w = Math.max(1, w); d = Math.max(1, d);
    st.layers.forEach((l, li) => {
      const rows = getRows(l).map(r => r.padEnd(w, ' ').slice(0, w));
      while (rows.length < d) rows.push(' '.repeat(w));
      setRows(st, li, rows.slice(0, d));
    });
    redraw();
  };
  const addLayer = (at, copy) => {
    const rows = copy && n ? [...getRows(st.layers[S.layer])] : Array.from({ length: Math.max(D, 1) }, () => ' '.repeat(Math.max(W, 1)));
    const useObj = n === 0 || !Array.isArray(st.layers[0]);
    st.layers.splice(at, 0, useObj ? { name: '', rows } : rows);
    S.layer = at; redraw();
  };

  const layerList = h('div', { class: 'layers' },
    h('div', { class: 'small mute' }, t('layersTopDown')),
    st.layers.map((l, li) => h('div', { class: 'ly' + (li === S.layer ? ' sel' : ''), onclick: () => { S.layer = li; renderShape(card, st); } },
      h('span', null, (l && l.name) || t('layerN', li + 1)), h('span', { class: 'mute small' },
        l && !Array.isArray(l) && l.set != null ? '⊂' + setLabel(l.set, li) + ' ' : '',
        l && !Array.isArray(l) && l.repeat ? t('repeatMark', l.repeat.min ?? 1, l.repeat.max ?? l.repeat.min ?? 1) : li === 0 ? t('top') : li === n - 1 ? t('bottom') : ''))),
    h('div', { class: 'row' }, h('button', { class: 'mini', onclick: () => addLayer(S.layer, false), title: t('addAboveTip') }, t('addAbove')),
      h('button', { class: 'mini', onclick: () => addLayer(n ? S.layer + 1 : 0, false), title: t('addBelowTip') }, t('addBelow'))),
    h('div', { class: 'row' }, h('button', { class: 'mini', onclick: () => addLayer(S.layer + 1, true) }, t('dup')),
      h('button', { class: 'mini del', onclick: () => { if (n) { st.layers.splice(S.layer, 1); redraw(); } } }, t('del'))),
    n && !Array.isArray(st.layers[S.layer]) ? h('div', null, h('span', { class: 'small mute' }, t('layerName')), h('br'),
      h('input', { value: st.layers[S.layer].name || '', style: 'width:110px', oninput: e => { st.layers[S.layer].name = e.target.value; changed(); } })) : null,
    n && !Array.isArray(st.layers[S.layer]) && curFile() && curFile().kind === 'structure' ? setInput(st, S.layer, redraw) : null,
    n && !Array.isArray(st.layers[S.layer]) && curFile() && curFile().kind === 'structure'
      && !(S.layer > 0 && st.layers[S.layer].set != null && st.layers[S.layer - 1] && st.layers[S.layer - 1].set === st.layers[S.layer].set)
      ? repeatInputs(st.layers[S.layer], redraw, st.layers[S.layer].set != null) : null,
    h('div', { class: 'row', style: 'margin-top:6px' }, h('button', { class: 'mini', onclick: () => { if (n) { S.layerClip = [...getRows(st.layers[S.layer])]; toast(t('layerCopied')); } } }, t('copyLayer')),
      h('button', { class: 'mini', disabled: !S.layerClip || !n, onclick: () => { setRows(st, S.layer, S.layerClip.map(r => r.padEnd(W, ' ').slice(0, Math.max(W, r.length)))); redraw(); } }, t('pasteLayer'))),
    h('div', { class: 'row' }, h('button', { class: 'mini', onclick: () => flip(true) }, t('flipH')), h('button', { class: 'mini', onclick: () => flip(false) }, t('flipV'))),
    h('div', { class: 'row' }, h('button', { class: 'mini', 'data-act': 'rotcw', title: t('rotShapeTip'), onclick: () => rotateShape() }, t('rotShape'))),
    h('label', { class: 'small' }, h('input', { type: 'checkbox', checked: !!S.flipAll, onchange: e => { S.flipAll = e.target.checked; } }), t('allLayers')),
    h('div', { class: 'small mute', style: 'margin-top:8px' }, t('size')),
    h('div', { class: 'row' },
      h('input', { type: 'number', min: 1, value: W || 3, style: 'width:48px', onchange: e => resize(+e.target.value, D || 3) }), '×',
      h('input', { type: 'number', min: 1, value: D || 3, style: 'width:48px', onchange: e => resize(W || 3, +e.target.value) })),
  );

  const swIcon = c => { if (c in RESERVED || (c === anchor && !(c in st.mappings))) return null; const m = st.mappings[c]; return iconEl(typeof m === 'string' ? m : describeFirst(m)); };
  const swName = c => { const m = st.mappings[c]; if (c === anchor) return t('anchorMark'); if (c in RESERVED) return tx(RESERVED[c]); const id = typeof m === 'string' ? m : describeFirst(m); return (id && idName(id)) || (id || '').replace(/^minecraft:/, ''); };
  const palette = h('div', {
    class: 'palette', title: t('paletteDrop'),
    ondragover: e => { e.preventDefault(); e.currentTarget.classList.add('drop'); },
    ondragleave: e => e.currentTarget.classList.remove('drop'),
    ondrop: e => {
      e.preventDefault();
      const id = e.dataTransfer.getData('text/plain').trim(); if (!id) return;
      let c = Object.keys(st.mappings).find(k => st.mappings[k] === id);
      if (!c) { c = nextSymbol(st); st.mappings[c] = id; }
      S.brush = c; changed({ editor: true });
    }
  }, symbols.map(c => h('div', {
    class: 'sw' + (c === S.brush ? ' sel' : '') + (c === anchor ? ' anchor' : ''), style: `background:${symColor(c, st)}`, title: c === anchor ? t('anchorMarkTip') : tx(RESERVED[c]) || describeMapping(st.mappings[c]),
    onclick: () => { S.brush = c; renderShape(card, st); },
  }, swIcon(c), c === ' ' ? '·' : c, h('span', { class: 'nm' }, swName(c)))), h('button', { class: 'mini', onclick: () => { const c = nextSymbol(st); st.mappings[c] = ''; S.brush = c; changed({ editor: true }); } }, t('addSymbol')));

  const setCell = (li, x, z, c) => {
    const rows = [...getRows(st.layers[li])];
    while (rows.length <= z) rows.push('');
    const row = rows[z].padEnd(x + 1, ' ');
    rows[z] = row.slice(0, x) + c + row.slice(x + 1);
    setRows(st, li, rows);
  };
  const fillRect = (a, b) => {
    for (let z = Math.min(a.z, b.z); z <= Math.max(a.z, b.z); z++) for (let x = Math.min(a.x, b.x); x <= Math.max(a.x, b.x); x++) setCell(S.layer, x, z, S.brush);
    redraw();
  };
  const flip = across => {
    for (const li of S.flipAll ? st.layers.map((_, k) => k) : [S.layer]) {
      const rows = getRows(st.layers[li]).map(r => r.padEnd(W, ' '));
      setRows(st, li, across ? rows.map(r => [...r].reverse().join('')) : rows.reverse());
    }
    redraw();
  };
  // A quarter turn clockwise seen from above, on every layer (a turn of one layer alone would break the size).
  const rotateShape = () => {
    st.layers.forEach((l, li) => {
      const rows = getRows(l).map(r => r.padEnd(W, ' '));
      setRows(st, li, Array.from({ length: W }, (_, x) => rows.map(r => r[x]).reverse().join('').padStart(D, ' ')));
    });
    redraw();
  };
  const paint = (x, z, td) => {
    const rows = [...getRows(st.layers[S.layer])];
    const row = rows[z].padEnd(x + 1, ' ');
    if (row[x] === S.brush) return;
    rows[z] = row.slice(0, x) + S.brush + row.slice(x + 1);
    setRows(st, S.layer, rows);
    td.textContent = S.brush === ' ' ? '' : S.brush; td.style.background = symColor(S.brush, st); td.classList.toggle('anchor', S.brush === anchor);
    changed();
  };
  const rows = n ? getRows(st.layers[S.layer]) : [];
  const table = h('table', { class: 'paint', oncontextmenu: e => e.preventDefault() },
    rows.map((row, z) => h('tr', null, Array.from({ length: W }, (_, x) => {
      const c = row[x] ?? ' ';
      const td = h('td', { class: c === anchor ? 'anchor' : null, style: `background:${symColor(c, st)}` }, c === ' ' ? '' : c);
      td.addEventListener('mousedown', e => {
        if (e.button === 2) { S.brush = (getRows(st.layers[S.layer])[z][x] ?? ' '); renderShape(card, st); return; }
        if (e.shiftKey) { S.rect = { x, z }; td.classList.add('rect'); return; }
        S.painting = true; paint(x, z, td);
      });
      td.addEventListener('mouseenter', () => {
        if (S.painting) paint(x, z, td);
        if (S.rect) table.querySelectorAll('td').forEach(cell => {
          const cx = cell.cellIndex, cz = cell.parentElement.rowIndex;
          cell.classList.toggle('rect', cx >= Math.min(S.rect.x, x) && cx <= Math.max(S.rect.x, x) && cz >= Math.min(S.rect.z, z) && cz <= Math.max(S.rect.z, z));
        });
      });
      td.addEventListener('mouseup', () => { if (S.rect) { const a = S.rect; S.rect = null; fillRect(a, { x, z }); } });
      return td;
    }))));

  const iso = h('canvas', { class: 'iso', width: 340, height: 280, title: t('isoHint') });
  // Left drag turns, right or middle drag (or Shift + left) moves, the wheel zooms and Ctrl + wheel cuts
  // layers along the axis the buttons above pick. A click without a drag paints the block under it.
  const view = orbitView(), hiNow = () => (S.hi ? S.layer : -1);
  const at = e => { const r = iso.getBoundingClientRect(); return [(e.clientX - r.left) * iso.width / (r.width || iso.width), (e.clientY - r.top) * iso.height / (r.height || iso.height)]; };
  // The cut follows the camera: once it passes to the other end, the scene is cut again.
  const repaint = fast => {
    if (iso._scene && iso._scene.cutFrom && iso._scene.cutFrom !== cutSide(view.cutAxis, orbitBasis(view))) drawIso(iso, st, hiNow(), fast);
    else paintOrbit(iso, iso._scene, view, fast);
  };
  let frame = 0;
  const repaintSoon = () => { if (!frame) frame = requestAnimationFrame(() => { frame = 0; repaint(true); }); };
  const markAxis = () => axes.querySelectorAll('button').forEach(b => b.classList.toggle('on', b.dataset.axis === view.cutAxis));
  const home = () => { Object.assign(view, VIEW_HOME); saveView(view); markAxis(); drawIso(iso, st, hiNow()); };
  const axes = h('div', { class: 'row small cutaxes', title: t('cutAxesTip') }, t('cutAxes'), ' ', CUT_AXES.map(ax => h('button', {
    class: 'mini', 'data-axis': ax,
    onclick: () => { view.cutAxis = ax; view.cut = 0; saveView(view); markAxis(); drawIso(iso, st, hiNow()); }
  }, t(CUT_LABEL[ax]))), h('span', { class: 'mute' }, t('cutHint')));
  markAxis();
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
    const hit = isoHit(iso, at(e), hiNow());
    if (hit) { S.layer = hit.li; setCell(hit.li, hit.x, hit.z, S.brush); redraw(); }
  });
  iso.addEventListener('dblclick', e => { if (!isoHit(iso, at(e))) home(); });
  iso.addEventListener('wheel', e => {
    e.preventDefault();
    if (e.ctrlKey) {
      const sc = iso._scene, extent = { x: sc.W, y: sc.n, z: sc.D }[view.cutAxis] ?? sc.n;
      const ax = view.cutAxis.toUpperCase(), far = setting('flipFar' + ax) && cutSide(view.cutAxis, orbitBasis(view)) < 0;
      const flip = setting('flipCut' + ax) !== far;
      const cut = Math.min(Math.max(0, view.cut + (e.deltaY > 0 !== flip ? 1 : -1)), Math.max(0, extent - 1));
      if (cut !== view.cut) { view.cut = cut; saveView(view); drawIso(iso, st, hiNow()); }
      return;
    }
    const zoom = Math.min(12, Math.max(0.2, view.zoom * Math.exp(-e.deltaY * 0.0015))), f = zoom / view.zoom, [mx, my] = at(e);
    // The point under the cursor stays put.
    view.px = mx - iso.width / 2 - (mx - iso.width / 2 - view.px) * f; view.py = my - iso.height / 2 - (my - iso.height / 2 - view.py) * f;
    view.zoom = zoom; repaint(false); saveView(view);
  }, { passive: false });
  const reps = slicesOf(st);
  const isoBox = h('div', { class: 'isobox' }, axes, iso, h('div', { class: 'row' },
    h('button', { class: 'mini', title: t('resetViewTip'), onclick: home }, t('resetView')),
    h('label', { class: 'small' }, h('input', { type: 'checkbox', checked: !!S.hi, onchange: e => { S.hi = e.target.checked; drawIso(iso, st, hiNow()); } }), t('highlightLayer'))),
    reps.length ? h('div', { class: 'row small' }, t('repeatView'), ' ', reps.map(rep => h('span', null, reps.length > 1 ? rep.name + ' ' : '',
      h('input', {
        type: 'number', min: rep.min, max: rep.max, value: sliceViewCount(rep), style: 'width:48px',
        oninput: e => {
          if (e.target.value === '') return;
          S.sliceViews = { ...(S.sliceViews || {}), [rep.name]: +e.target.value }; drawIso(iso, st, hiNow());
          const mc = $('#editor [data-sec="materials"]'); if (mc) mc.replaceWith(materialsCard(st));
        }
      }), ' '))) : null,
    curFile() && curFile().kind === 'structure' ? sideBox(st, () => drawIso(iso, st, hiNow())) : null);
  // Edits outside the shape card (tierStructures, the other side structures) reach the view and the offsets list here.
  iso._redraw = () => {
    drawIso(iso, st, hiNow());
    const old = isoBox.querySelector('.sideview'), box = curFile() && curFile().kind === 'structure' ? sideBox(st, () => drawIso(iso, st, hiNow())) : null;
    if (old && box) old.replaceWith(box); else if (old) old.remove(); else if (box) isoBox.append(box);
  };

  card.append(h('h2', null, t('shape'), h('span', { class: 'hint' }, t('shapeHint2'))),
    h('div', { class: 'shape' }, layerList, h('div', null, palette,
      h('div', { style: 'display:flex;gap:16px;align-items:flex-start;flex-wrap:wrap' },
        n ? table : h('div', { class: 'mute' }, t('noLayers')), isoBox))));
  drawIso(iso, st, S.hi ? S.layer : -1);
}
