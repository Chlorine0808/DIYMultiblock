// The shape card: the layer list, the palette and the grid. The 3D view beside them is in iso-box.js.
// The parts take a context g: { st, W, D, anchor, refresh, redraw }. refresh draws the card again; redraw also notes an edit.
function renderShape(card, st) {
  card.replaceChildren();
  const n = st.layers.length;
  if (S.layer >= n) S.layer = Math.max(0, n - 1);
  const [W, D] = dims(st);
  // In structure IO the anchor (anchor, else Q) is a mark rather than a block: named so in the palette and outlined in the cells.
  const anchor = curFile() && curFile().kind === 'pattern' && !st.shape ? (st.anchor || 'Q') : null;
  const refresh = () => renderShape(card, st);
  const g = { st, W, D, anchor, refresh, redraw: () => { refresh(); changed(); } };
  const view = isoBox(g);
  card.append(h('h2', null, t('shape'), h('span', { class: 'hint' }, t('shapeHint2'))),
    h('div', { class: 'shape' }, layerList(g), h('div', null, shapePalette(g),
      h('div', { style: 'display:flex;gap:16px;align-items:flex-start;flex-wrap:wrap' },
        n ? shapeGrid(g) : h('div', { class: 'mute' }, t('noLayers')), view.box))));
  view.draw();
}
const inStructureFile = () => !!curFile() && curFile().kind === 'structure';

function layerList(g) {
  const { st, W, D, redraw } = g, n = st.layers.length;
  // Looked up at each use: painting a layer written as a plain array puts a new array in its place.
  const cur = () => st.layers[S.layer];
  const addLayer = (at, rows) => { insertLayer(st, at, rows); S.layer = at; redraw(); };
  const flip = across => { flipLayers(st, S.flipAll ? st.layers.map((_, k) => k) : [S.layer], across); redraw(); };
  const resize = (w, d) => { resizeLayers(st, w, d); redraw(); };
  const button = (label, onclick, attrs = {}) => h('button', { class: 'mini', onclick, ...attrs }, t(label));
  return h('div', { class: 'layers' },
    h('div', { class: 'small mute' }, t('layersTopDown')),
    st.layers.map((l, li) => layerRow(g, l, li)),
    h('div', { class: 'row' }, button('addAbove', () => addLayer(S.layer), { title: t('addAboveTip') }),
      button('addBelow', () => addLayer(n ? S.layer + 1 : 0), { title: t('addBelowTip') })),
    h('div', { class: 'row' }, button('dup', () => addLayer(S.layer + 1, n ? getRows(cur()) : null)),
      button('del', () => { if (n) { st.layers.splice(S.layer, 1); redraw(); } }, { class: 'mini del' })),
    n && !Array.isArray(cur()) ? layerFields(g, cur()) : null,
    h('div', { class: 'row', style: 'margin-top:6px' }, button('copyLayer', () => { if (n) { S.layerClip = [...getRows(cur())]; toast(t('layerCopied')); } }),
      button('pasteLayer', () => { setRows(st, S.layer, S.layerClip.map(r => r.padEnd(W, ' ').slice(0, Math.max(W, r.length)))); redraw(); }, { disabled: !S.layerClip || !n })),
    h('div', { class: 'row' }, button('flipH', () => flip(true)), button('flipV', () => flip(false))),
    h('div', { class: 'row' }, button('rotShape', () => { rotateLayers(st); redraw(); }, { 'data-act': 'rotcw', title: t('rotShapeTip') })),
    h('label', { class: 'small' }, h('input', { type: 'checkbox', checked: !!S.flipAll, onchange: e => { S.flipAll = e.target.checked; } }), t('allLayers')),
    h('div', { class: 'small mute', style: 'margin-top:8px' }, t('size')),
    h('div', { class: 'row' },
      h('input', { type: 'number', min: 1, value: W || 3, style: 'width:48px', onchange: e => resize(+e.target.value, D || 3) }), '×',
      h('input', { type: 'number', min: 1, value: D || 3, style: 'width:48px', onchange: e => resize(W || 3, +e.target.value) })),
  );
}
function layerRow({ st, refresh }, l, li) {
  const obj = l && !Array.isArray(l);
  const mark = obj && l.repeat ? t('repeatMark', l.repeat.min ?? 1, l.repeat.max ?? l.repeat.min ?? 1) : li === 0 ? t('top') : li === st.layers.length - 1 ? t('bottom') : '';
  return h('div', { class: 'ly' + (li === S.layer ? ' sel' : ''), onclick: () => { S.layer = li; refresh(); } },
    h('span', null, (l && l.name) || t('layerN', li + 1)),
    h('span', { class: 'mute small' }, obj && l.set != null ? '⊂' + setLabel(l.set, li) + ' ' : '', mark));
}
// Name, set and repeat of the selected layer. The first layer of a set holds the set's repeat, so the others have no boxes for it.
function layerFields({ st, redraw }, l) {
  const prev = st.layers[S.layer - 1], inSet = l.set != null, setGoesOn = inSet && prev && prev.set === l.set;
  return [h('div', null, h('span', { class: 'small mute' }, t('layerName')), h('br'),
    h('input', { value: l.name || '', style: 'width:110px', oninput: e => { l.name = e.target.value; changed(); } })),
  inStructureFile() ? setInput(st, S.layer, redraw) : null,
  inStructureFile() && !setGoesOn ? repeatInputs(l, redraw, inSet) : null];
}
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
// min and max of a layer's repeat; both empty removes repeat, so the layer stands once.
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

// The symbols to paint with. An item dropped here gets a symbol of its own, unless one already stands for it.
function shapePalette({ st, anchor, refresh }) {
  const symbols = [...new Set([...(anchor ? [anchor] : []), 'Q', '_', ' ', ...Object.keys(st.mappings || {}).filter(c => !(c in RESERVED))])];
  if (!symbols.includes(S.brush)) S.brush = symbols[3] || 'Q';
  const addSymbol = id => { const c = nextSymbol(st); st.mappings[c] = id; return c; };
  const idOf = c => { const m = st.mappings[c]; return typeof m === 'string' ? m : describeFirst(m); };
  const icon = c => (c in RESERVED || (c === anchor && !(c in st.mappings)) ? null : iconEl(idOf(c)));
  const name = c => {
    if (c === anchor) return t('anchorMark');
    if (c in RESERVED) return tx(RESERVED[c]);
    const id = idOf(c); return (id && idName(id)) || (id || '').replace(/^minecraft:/, '');
  };
  return h('div', {
    class: 'palette', title: t('paletteDrop'),
    ondragover: e => { e.preventDefault(); e.currentTarget.classList.add('drop'); },
    ondragleave: e => e.currentTarget.classList.remove('drop'),
    ondrop: e => {
      e.preventDefault();
      const id = e.dataTransfer.getData('text/plain').trim(); if (!id) return;
      S.brush = Object.keys(st.mappings).find(k => st.mappings[k] === id) || addSymbol(id);
      changed({ editor: true });
    }
  }, symbols.map(c => h('div', {
    class: 'sw' + (c === S.brush ? ' sel' : '') + (c === anchor ? ' anchor' : ''), style: `background:${symColor(c, st)}`, title: c === anchor ? t('anchorMarkTip') : tx(RESERVED[c]) || describeMapping(st.mappings[c]),
    onclick: () => { S.brush = c; refresh(); },
  }, icon(c), c === ' ' ? '·' : c, h('span', { class: 'nm' }, name(c)))),
  h('button', { class: 'mini', onclick: () => { S.brush = addSymbol(''); changed({ editor: true }); } }, t('addSymbol')));
}

// The selected layer from above. Left drag paints, Shift + drag fills a rectangle and a right click picks the symbol.
function shapeGrid({ st, W, anchor, refresh, redraw }) {
  const rows = getRows(st.layers[S.layer]), symbolAt = (x, z) => getRows(st.layers[S.layer])[z][x] ?? ' ';
  // Only the one cell is drawn again, so a drag does not replace the grid under the pointer.
  const paint = (x, z, td) => {
    if (getRows(st.layers[S.layer])[z][x] === S.brush) return;
    setCell(st, S.layer, x, z, S.brush);
    td.textContent = S.brush === ' ' ? '' : S.brush; td.style.background = symColor(S.brush, st); td.classList.toggle('anchor', S.brush === anchor);
    changed();
  };
  const markRect = (a, b) => table.querySelectorAll('td').forEach(cell => {
    const cx = cell.cellIndex, cz = cell.parentElement.rowIndex;
    cell.classList.toggle('rect', cx >= Math.min(a.x, b.x) && cx <= Math.max(a.x, b.x) && cz >= Math.min(a.z, b.z) && cz <= Math.max(a.z, b.z));
  });
  const cellAt = (c, x, z) => {
    const td = h('td', { class: c === anchor ? 'anchor' : null, style: `background:${symColor(c, st)}` }, c === ' ' ? '' : c);
    td.addEventListener('mousedown', e => {
      if (e.button === 2) { S.brush = symbolAt(x, z); refresh(); return; }
      if (e.shiftKey) { S.rect = { x, z }; td.classList.add('rect'); return; }
      S.painting = true; paint(x, z, td);
    });
    td.addEventListener('mouseenter', () => { if (S.painting) paint(x, z, td); if (S.rect) markRect(S.rect, { x, z }); });
    td.addEventListener('mouseup', () => { if (S.rect) { const a = S.rect; S.rect = null; fillCells(st, S.layer, a, { x, z }, S.brush); redraw(); } });
    return td;
  };
  const table = h('table', { class: 'paint', oncontextmenu: e => e.preventDefault() },
    rows.map((row, z) => h('tr', null, Array.from({ length: W }, (_, x) => cellAt(row[x] ?? ' ', x, z)))));
  return table;
}
