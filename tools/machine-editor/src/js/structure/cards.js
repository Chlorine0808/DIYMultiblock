// Counts every symbol in the layers and merges symbols that stand for the same block.
// Each repeat counts as many times as the 3D view shows it.
function materialList(st, n) {
  const count = new Map();
  for (const l of expandedLayers(st)) for (const row of l.rows) for (const c of row) if (c !== ' ' && c !== '_') count.set(c, (count.get(c) || 0) + 1);
  const out = new Map();
  for (const [c, k] of count) {
    const b = c === 'Q' ? { id: 'Q' } : blockForSymbol((st.mappings || {})[c], n);
    const key = b.id || '?' + c;
    const e = out.get(key) || { id: b.id, count: 0, syms: [], note: b.note };
    e.count += k; e.syms.push(c); out.set(key, e);
  }
  return [...out.values()].sort((a, b) => b.count - a.count);
}
function materialsCard(st) {
  const card = h('section', { class: 'card', 'data-sec': 'materials' });
  const maxN = Math.max(1, ...Object.values(st.mappings || {}).map(m => (m && m.tiers ? Object.keys(m.tiers).length : 1)));
  const n = Math.min(S.matsN || 1, maxN);
  const list = materialList(st, n), total = list.reduce((a, e) => a + e.count, 0);
  const stacks = k => (k >= 64 ? t('matsStacks', Math.floor(k / 64), k % 64) : '');
  const reps = slicesOf(st);
  card.append(h('h2', null, t('mats'), h('span', { class: 'hint' }, t('matsHint'))),
    reps.length ? h('div', { class: 'small mute' }, t('matsRepeat', reps.map(r => `${r.name} ×${sliceViewCount(r)}`).join(', '))) : '',
    maxN > 1 ? h('div', { class: 'row' }, h('span', { class: 'small mute' }, t('matsBlueprints')),
      h('input', { type: 'number', min: 1, max: maxN, value: n, style: 'width:50px', onchange: e => { S.matsN = Math.max(1, +e.target.value || 1); card.replaceWith(materialsCard(st)); } }),
      h('span', { class: 'small mute' }, t('matsTierNote'))) : '',
    h('table', { class: 'mats' }, list.map(e => h('tr', null,
      h('td', null, e.syms.map(c => h('span', { class: 'sym', style: `background:${symColor(c, st)}` }, c))),
      h('td', null, iconEl(e.id), ' ', e.id === 'Q' ? tx(RESERVED.Q) : e.id ? idLabel(e.id) : t('matsUnknown'), e.id && e.id !== 'Q' ? h('span', { class: 'small mute' }, ' ' + e.id) : null, e.note ? h('span', { class: 'small mute' }, `（${e.note}）`) : null),
      h('td', { class: 'n' }, e.count), h('td', { class: 'small mute' }, stacks(e.count))))),
    h('div', { class: 'small mute' }, t('matsTotal', total)));
  return card;
}

function requirementsCard(st) {
  // edit as array; the object form is converted on first edit
  const toArr = () => {
    const r = st.requirements;
    if (Array.isArray(r)) return r;
    if (r && typeof r === 'object') return Object.entries(r).map(([type, v]) => (typeof v === 'number' ? { type, min: v } : { type, ...v }));
    return [];
  };
  const arr = toArr();
  const sync = () => { if (arr.length) st.requirements = arr; else delete st.requirements; changed(); };
  return h('section', { class: 'card', 'data-sec': 'requirements' }, h('h2', null, t('ports'), h('span', { class: 'hint' }, 'requirements')),
    arr.map((r, j) => h('div', { class: 'row' },
      h('select', { onchange: e => { r.type = e.target.value; sync(); } }, PORT_TYPES.map(pt => h('option', { value: pt, selected: pt === r.type }, pt))),
      h('span', { class: 'mute small' }, t('min')), h('input', { type: 'number', min: 0, value: r.min ?? '', style: 'width:56px', oninput: e => { setKey(r, 'min', numOrStr(e.target.value)); sync(); } }),
      h('span', { class: 'mute small' }, t('max')), h('input', { type: 'number', min: 0, value: r.max ?? '', style: 'width:56px', oninput: e => { setKey(r, 'max', numOrStr(e.target.value)); sync(); } }),
      h('button', { class: 'mini del', onclick: () => { arr.splice(j, 1); sync(); renderEditor(); } }, '×'))),
    h('button', { class: 'mini', onclick: () => { arr.push({ type: 'itemInput', min: 1 }); sync(); renderEditor(); } }, t('add')));
}

function portsCard(st) {
  const syms = Object.keys(st.mappings).filter(c => !(c in RESERVED));
  const lists = [['externalPorts', t('extPorts')], ['inputOnly', t('inOnly')], ['outputOnly', t('outOnly')], ['bothOnly', t('bothOnly')]];
  return h('section', { class: 'card', 'data-sec': 'ports' }, h('h2', null, t('external'), h('span', { class: 'hint' }, t('externalHint'))),
    h('table', { class: 'small' }, h('tr', null, h('th'), lists.map(([, l]) => h('th', { style: 'padding:0 8px' }, l))),
      syms.map(c => h('tr', null, h('td', null, h('b', null, c)), lists.map(([k]) => h('td', { style: 'text-align:center' },
        h('input', {
          type: 'checkbox', checked: (st[k] || []).includes(c), onchange: e => {
            const a = new Set(st[k] || []); e.target.checked ? a.add(c) : a.delete(c);
            setKey(st, k, a.size ? [...a] : undefined); changed({ editor: true });
          }
        })))))),
    ['inputOnly', 'outputOnly', 'bothOnly'].some(k => (st[k] || []).some(c => !(st.externalPorts || []).includes(c)))
      ? h('div', { class: 'st warn' }, t('pinnedNotExternal')) : null);
}

// What a spot's anchor stands for: the symbol, or (Q) / (corner) when left out, as SideAnchor reads it.
function anchorText(name, symbol) {
  if (symbol != null) return symbol;
  const sub = allStructures().find(s => s.name === name);
  return '(' + (sub && sideShapeCells(sub).find('Q') ? 'Q' : t('tsCorner')) + ')';
}
// One row per spot: x y z of the target ([right, up, back]) and the side structure's symbol to stand on it.
// Pointing at a row lights that spot in the 3D view.
function offsetsEditor(ts, j) {
  const offs = Array.isArray(ts.offsets) ? ts.offsets : [];
  const light = k => { S.sideHi = k == null ? null : { j, k }; const iso = $('#editor canvas.iso'); if (iso && iso._redraw) iso._redraw(); };
  const xyzInputs = vec => [0, 1, 2].map(i => h('span', { class: 'f', title: t('tsAxisTip') }, h('span', null, t('tsAxis')[i]),
    h('input', { type: 'number', step: 1, value: vec[i] ?? 0, style: 'width:52px', oninput: e => { vec[i] = Math.trunc(+e.target.value) || 0; changed(); } })));
  const sub = allStructures().find(s => s.name === ts.name);
  const symbols = sub ? [...new Set(sideShapeCells(sub).cells.map(e => e.c))] : [];
  const anchorSelect = (o, k) => {
    const cur = Array.isArray(o) ? '' : typeof o.anchor === 'string' ? o.anchor : '';
    const opts = [['', anchorText(ts.name, null)], ...symbols.map(c => [c, c])];
    if (cur && !symbols.includes(cur)) opts.push([cur, cur + ' ' + t('tsAnchorMissing')]);
    return h('select', {
      class: 'tsanchor', title: t('tsAnchorTip'), onchange: e => {
        const target = Array.isArray(o) ? o : o.target;
        offs[k] = e.target.value ? { target, anchor: e.target.value } : target; syncOffsets(ts);
      }
    }, opts.map(([v, l]) => h('option', { value: v, selected: v === cur }, l)));
  };
  const rows = offs.map((o, k) => {
    const pair = Array.isArray(o) ? { target: o } : o && typeof o === 'object' && Array.isArray(o.target) ? o : null;
    if (!pair) return h('div', { class: 'row small reperr' }, t('tsOffBad', k + 1), ' ', h('code', null, JSON.stringify(o)),
      h('button', { class: 'mini del', onclick: () => { offs.splice(k, 1); syncOffsets(ts); } }, '×'));
    const bad = !Array.isArray(o) && o.anchor != null && !(typeof o.anchor === 'string' && o.anchor.length === 1);
    return h('div', { class: 'row tsoff', 'data-off': k, onmouseenter: () => light(k), onmouseleave: () => light(null), onfocusin: () => light(k) },
      h('b', { class: 'small' }, t('tsSpot', k + 1)), ...xyzInputs(pair.target),
      h('span', { class: 'small mute' }, t('tsAnchor')),
      bad ? h('span', { class: 'small reperr' }, t('tsAnchorOld', JSON.stringify(o.anchor)), ' ',
        h('button', { class: 'mini', onclick: () => { offs[k] = pair.target; syncOffsets(ts); } }, t('tsAnchorClear'))) : anchorSelect(o, k),
      h('button', { class: 'mini del', onclick: () => { offs.splice(k, 1); syncOffsets(ts); } }, '×'));
  });
  // A new spot mirrors the last one left to right, keeping its height, depth and anchor.
  const addSpot = () => {
    const last = offs.filter(o => Array.isArray(o) || (o && Array.isArray(o.target))).pop();
    const lt = last && (Array.isArray(last) ? last : last.target);
    const target = lt ? [-(lt[0] || 0), lt[1] || 0, lt[2] || 0] : [3, 0, 0];
    ts.offsets = [...offs, last && !Array.isArray(last) && last.anchor != null ? { target, anchor: last.anchor } : target];
    syncOffsets(ts);
  };
  return h('div', { style: 'width:100%' }, h('div', { class: 'mute small' }, t('tsOffsets')), rows,
    offs.length ? null : h('div', { class: 'small mute' }, t('tsNoOffsets')),
    h('button', { class: 'mini', onclick: addSpot }, t('tsAddSpot')));
}
function syncOffsets(ts) { if (Array.isArray(ts.offsets) && !ts.offsets.length) delete ts.offsets; S.sideHi = null; changed({ editor: true }); }
function tierStructuresCard(st) {
  const arr = st.tierStructures || [];
  const sync = () => { if (arr.length) st.tierStructures = arr; else delete st.tierStructures; changed({ editor: true }); };
  return h('section', { class: 'card', 'data-sec': 'tierStructures' }, h('h2', null, t('tierStructs'), h('span', { class: 'hint' }, t('tierStructsHint'))),
    arr.map((ts, j) => sortable(h('div', { class: 'ioc' },
      h('span', { class: 'f' }, h('span', null, t('tsName')), textField(ts, 'name', { w: 160, list: 'dl-structs' })),
      h('span', { class: 'f' }, h('span', null, 'Tier'), textField(ts, 'tier', { num: true, w: 50, ph: '1' })),
      h('span', { class: 'f' }, h('span', null, t('tsComponent')), textField(ts, 'component', { w: 110, ph: 'structure' })),
      h('span', { class: 'f' }, h('span', null, t('tsMode')), selectField(ts, 'mode', [['', t('tsModeTier')], ['count', t('tsModeCount')]])),
      h('div', { class: 'tail' }, h('button', { class: 'mini del', onclick: () => { arr.splice(j, 1); sync(); } }, '×')),
      offsetsEditor(ts, j)), arr, j, sync)),
    h('button', { class: 'mini', onclick: () => { arr.push({ name: '', tier: 2, component: 'structure', offsets: [[3, 0, 0]] }); sync(); } }, t('addTierStruct')));
}
function variablesCard(st) {
  const vars = st.variables || {};
  const card = h('section', { class: 'card', 'data-sec': 'variables' }, h('h2', null, t('varsAndRs'), h('span', { class: 'hint' }, t('varsHint'))));
  card.append(h('div', { class: 'small mute' }, t('varsList')));
  for (const [k, v] of Object.entries(vars)) card.append(h('div', { class: 'row' },
    h('input', {
      value: k, style: 'width:120px', onchange: e => {
        const nk = e.target.value.trim(); if (!/^[a-z][a-z0-9_]*$/.test(nk)) { toast(t('varNameRule')); e.target.value = k; return; }
        const o = {}; for (const [a, b] of Object.entries(st.variables)) o[a === k ? nk : a] = b; st.variables = o; changed({ editor: true });
      }
    }), '=', h('input', { type: 'number', value: v, style: 'width:80px', oninput: e => { st.variables[k] = Number(e.target.value) || 0; changed(); } }),
    h('button', { class: 'mini del', onclick: () => { delete st.variables[k]; if (!Object.keys(st.variables).length) delete st.variables; changed({ editor: true }); } }, '×')));
  card.append(h('button', { class: 'mini', onclick: () => { st.variables = st.variables || {}; let i = 1; while (('v' + i) in st.variables) i++; st.variables['v' + i] = 0; changed({ editor: true }); } }, t('addVar')));

  card.append(h('div', { class: 'small mute', style: 'margin-top:10px' }, t('periodicHint')));
  (st.periodic || []).forEach((p, j) => card.append(sortable(h('div', { class: 'ioc' },
    h('span', { class: 'f' }, h('span', null, t('interval')), h('input', { type: 'number', min: 2, value: p.interval ?? 20, style: 'width:60px', oninput: e => { p.interval = Number(e.target.value) || 20; changed(); } }), 'tick'),
    h('div', { style: 'width:100%' }, exprListField(p, 'actions', 'action', "var('heat') += 1")),
    h('div', { class: 'tail' }, h('button', { class: 'mini del', onclick: () => { st.periodic.splice(j, 1); if (!st.periodic.length) delete st.periodic; changed({ editor: true }); } }, '×'))), st.periodic, j)));
  card.append(h('button', { class: 'mini', onclick: () => { (st.periodic = st.periodic || []).push({ interval: 20, actions: [] }); changed({ editor: true }); } }, '+ periodic'));

  card.append(h('div', { class: 'small mute', style: 'margin-top:10px' }, t('rsHint')));
  (st.redstoneOutputs || []).forEach((r, j) => card.append(sortable(h('div', { class: 'ioc out' },
    h('span', { class: 'f' }, h('span', null, t('strength')), exprField(r, 'signal', { raw: true, ph: 'is_running * 15', w: 220, ctx: 'signal' })),
    h('span', { class: 'f' }, h('span', null, 'index'), textField(r, 'index', { num: true, w: 50, ph: t('portIndexAny') })),
    h('span', { class: 'f' }, h('span', null, t('colour')), selectField(r, 'color', [['', t('unset')], ...DYE.map(d => [d])])),
    boolField(r, 'strong', t('strong')),
    h('div', { class: 'tail' }, h('button', { class: 'mini del', onclick: () => { st.redstoneOutputs.splice(j, 1); if (!st.redstoneOutputs.length) delete st.redstoneOutputs; changed({ editor: true }); } }, '×'))), st.redstoneOutputs, j)));
  card.append(h('button', { class: 'mini', onclick: () => { (st.redstoneOutputs = st.redstoneOutputs || []).push({ signal: '' }); changed({ editor: true }); } }, t('addOutput')));
  return card;
}

