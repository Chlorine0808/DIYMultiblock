function renderPattern(ed, p) {
  if (!p.mappings) p.mappings = {};
  ed.append(problemsCard());
  ed.append(h('section', { class: 'card', 'data-sec': 'basics' }, h('h2', null, t('basics')), h('div', { class: 'grid2' },
    h('label', null, 'name'), textField(p, 'name', { ph: t('patternIdPh') }),
    h('label', null, t('displayName')), textField(p, 'displayName'),
    ...patternUserLinks(p),
    h('label', null, t('anchor')), h('span', { class: 'row' }, textField(p, 'anchor', { w: 40, ph: 'Q' }), h('span', { class: 'mute small' }, t('anchorHint'))),
    h('label', null, t('shapeHow')), h('select', {
      onchange: e => {
        delete p.alternatives;
        if (e.target.value === 'alternatives') { delete p.layers; delete p.shape; delete p.anchor; p.mappings = {}; p.alternatives = {}; }
        else if (e.target.value === 'shape') { delete p.layers; p.shape = { type: 'sphere', radius: 4, symbol: Object.keys(p.mappings)[0] || 'S' }; }
        else { delete p.shape; p.layers = [['   ', ' Q ', '   ']]; }
        changed({ editor: true });
      }
    }, h('option', { value: 'layers', selected: !p.shape && !p.alternatives }, t('byLayers')), h('option', { value: 'shape', selected: !!p.shape }, t('bySphere')),
      h('option', { value: 'alternatives', selected: !!p.alternatives }, t('byAlternatives'))))));
  if (p.alternatives) {
    // A pattern that draws one of other patterns per place; it has no cells of its own.
    ed.append(h('section', { class: 'card', 'data-sec': 'shape' }, h('h2', null, t('alternatives'), h('span', { class: 'hint' }, 'alternatives')),
      h('textarea', {
        rows: Math.max(2, Object.keys(p.alternatives).length), value: weightsToText(p.alternatives), placeholder: t('alternativesPh'), style: 'width:100%',
        oninput: e => { p.alternatives = textToWeights(e.target.value); changed(); }
      })));
    return;
  }
  if (p.shape) {
    const sh = p.shape;
    ed.append(h('section', { class: 'card', 'data-sec': 'shape' }, h('h2', null, t('shape'), h('span', { class: 'hint' }, 'shape')), h('div', { class: 'grid2' },
      h('label', null, 'type'), selectField(sh, 'type', [['sphere']]),
      h('label', null, t('radius')), textField(sh, 'radius', { num: true, w: 60 }),
      h('label', null, t('fillSymbol')), textField(sh, 'symbol', { w: 40 }),
      h('label', null, t('offset')), h('input', {
        value: (sh.offset || []).join(' '), style: 'width:100px', placeholder: '0 0 0',
        oninput: e => { const v = (e.target.value.match(/-?\d+/g) || []).map(Number); if (v.length === 3) sh.offset = v; else delete sh.offset; changed(); }
      }))));
  } else {
    if (!p.layers) p.layers = [];
    const shapeCard = h('section', { class: 'card', 'data-sec': 'shape' });
    ed.append(shapeCard); renderShape(shapeCard, p);
  }
  ed.append(cellMappingsCard(p));
  ed.append(deleteRow('confirmDeletePattern'));
}
function cellMode(m) { return typeof m === 'string' ? 'single' : m && m.weights ? 'weights' : m && 'block' in m ? 'cell' : 'raw'; }
function weightsToText(w) { return Object.entries(w || {}).map(([id, n]) => n && typeof n === 'object' ? `${id} = ${n.weight ?? 1}${n.max !== undefined ? ' max ' + n.max : ''}` : `${id} = ${n}`).join('\n'); }
function textToWeights(text) {
  const o = {};
  const num = v => /^-?\d+(\.\d+)?$/.test(v) ? Number(v) : v;
  for (const line of text.split('\n')) {
    const m = /^\s*(.+?)\s*=\s*(.+?)\s*$/.exec(line); if (!m) continue;
    // "id = 3 max 2" is an entry that stops after 2 blocks.
    const capped = /^(.+?)\s+max\s+(.+)$/.exec(m[2]);
    o[m[1]] = capped ? { weight: num(capped[1]), max: num(capped[2]) } : num(m[2]);
  }
  return o;
}
function cellMappingsCard(p) {
  const card = h('section', { class: 'card', 'data-sec': 'mappings' }, h('h2', null, t('mappings'), h('span', { class: 'hint' }, t('cellsHint'))));
  for (const [c, m] of Object.entries(p.mappings)) {
    const mode = rawForm(p, c) ? 'raw' : cellMode(m), body = h('div');
    if (mode === 'single') { const holder = { v: m }; const f = idField(holder, 'v', 'block', 300); f.querySelector('input').addEventListener('input', () => { p.mappings[c] = holder.v ?? ''; }); body.append(f); }
    else if (mode === 'cell') body.append(h('div', { class: 'row' }, idField(m, 'block', 'block', 260), h('span', { class: 'mute small' }, 'chance'), exprField(m, 'chance', { w: 160, ph: '1.0', ctx: 'chance' }),
      h('span', { class: 'mute small', title: t('mapMaxTip') }, 'max'), exprField(m, 'max', { w: 80, ph: '∞', ctx: 'chance' })));
    else if (mode === 'weights') body.append(h('div', { class: 'row' }, h('span', { class: 'mute small' }, 'chance'), exprField(m, 'chance', { w: 160, ph: '1.0', ctx: 'chance' }),
      h('span', { class: 'mute small', title: t('mapMaxTip') }, 'max'), exprField(m, 'max', { w: 80, ph: '∞', ctx: 'chance' })),
      acceptIdLines(h('textarea', {
        rows: Math.max(2, Object.keys(m.weights).length), value: weightsToText(m.weights), placeholder: t('weightsPh'), onfocus: () => followKind('blocks'),
        oninput: e => { m.weights = textToWeights(e.target.value); changed(); }
      }), id => `${id} = 1`));
    else body.append(rawJsonField(() => m, v => { p.mappings[c] = v; }, 3));
    card.append(h('div', { class: 'map' },
      symSwatch(c, p),
      h('select', {
        onchange: e => {
          const v = e.target.value; rawForm(p, c, v === 'raw');
          const first = typeof m === 'string' ? m : (m && (m.block || Object.keys(m.weights || {})[0])) || '';
          p.mappings[c] = v === 'single' ? first : v === 'cell' ? { block: first, chance: 0.5 } : v === 'weights' ? { weights: first ? { [first]: 1 } : {} } : m;
          changed({ editor: true });
        }
      }, [['single', t('mSingle')], ['cell', t('mBlockChance')], ['weights', t('mWeights')], ['raw', 'JSON']].map(([v, l]) => h('option', { value: v, selected: v === mode }, l))),
      body,
      h('button', { class: 'mini del', onclick: () => { delete p.mappings[c]; rawForm(p, c, false); changed({ editor: true }); } }, '×')));
  }
  card.append(h('button', { class: 'mini', onclick: () => { p.mappings[nextSymbol(p)] = ''; changed({ editor: true }); } }, t('addSymbol')));
  return card;
}
function patternIsRandom(p) { return !!p.alternatives || Object.values(p.mappings || {}).some(m => m && typeof m === 'object' && ('chance' in m || 'weights' in m || 'max' in m)); }
function nextSymbol(st) {
  for (const c of 'ABCDEFGHIJKLMNOPRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789') if (!(c in st.mappings) && !(c in RESERVED)) return c;
  return '#';
}
function describeMapping(m) {
  if (m == null) return t('undefinedMap');
  const mode = mappingMode(m), ids = mappingIds(m);
  if (mode === 'single') return ids[0] || t('emptyMap');
  if (mode === 'tier') return t('tierComp', m.component || 'default');
  if (mode === 'cands') return t('candN', ids.length);
  return JSON.stringify(m);
}
// How a mapping is edited, following the forms the game reads: one block (a string, { block } or { id }),
// candidates (an array or { blocks }), tiers ({ component, tiers }), or JSON for anything else.
function mappingMode(m) {
  if (m == null || typeof m === 'string') return 'single';
  if (Array.isArray(m)) return 'cands';
  if (typeof m !== 'object') return 'raw';
  if (typeof (m.block ?? m.id) === 'string') return 'single';
  if (Array.isArray(m.blocks)) return 'cands';
  if (m.component != null || m.tiers) return 'tier';
  return 'raw';
}
// The mapping in another form, keeping its IDs, their tier numbers and the port index.
function convertMapping(m, mode) {
  const ids = mappingIds(m), index = m && typeof m === 'object' && !Array.isArray(m) ? m.index : undefined;
  const withIndex = o => (index === undefined ? o : { ...o, index });
  if (mode === 'single') return index === undefined ? ids[0] || '' : { block: ids[0] || '', index };
  if (mode === 'cands') return withIndex({ blocks: ids });
  if (mode === 'tier') {
    const old = (m && m.tiers) || {};
    return withIndex({ component: (m && m.component) || '', tiers: Object.fromEntries(ids.map((id, k) => [id, old[id] ?? k + 1])) });
  }
  return m;
}

// A mapping with its port index set or cleared. Only the object forms hold an index, so a string or an array
// becomes one; clearing the index gives such a mapping back its first form.
function withMappingIndex(m, index) {
  if (index === undefined && (m == null || typeof m !== 'object' || Array.isArray(m))) return m;
  const o = m == null || typeof m === 'string' ? { block: m ?? '' } : Array.isArray(m) ? { blocks: m } : { ...m };
  setKey(o, 'index', index);
  return o;
}
function mappingIndexField(st, c, m) {
  const cur = m && typeof m === 'object' && !Array.isArray(m) ? m.index ?? '' : '';
  return h('div', { class: 'row', title: t('portIndexTip') }, h('span', { class: 'mute small' }, t('portIndex')),
    h('input', {
      value: cur, placeholder: t('portIndexAny'), style: 'width:60px',
      onchange: e => { st.mappings[c] = withMappingIndex(st.mappings[c], numOrStr(e.target.value)); changed({ editor: true }); }
    }));
}
// Symbols whose mapping was switched to JSON, per structure or pattern. A mapping's form is read from its shape,
// so without this a mapping that fits another form would never show as JSON.
const rawForms = new WeakMap();
function rawForm(o, c, on) {
  const set = rawForms.get(o) || new Set(); rawForms.set(o, set);
  if (on === undefined) return set.has(c);
  if (on) set.add(c); else set.delete(c);
}
// Candidates dropped by switching a mapping to one block, per structure and symbol, so switching back restores them.
const droppedCands = new WeakMap();
function mappingsCard(st) {
  const card = h('section', { class: 'card', 'data-sec': 'mappings' }, h('h2', null, t('mappings'), h('span', { class: 'hint' }, t('mappingsHint'))));
  const used = new Set(); for (const l of st.layers) for (const r of getRows(l)) for (const c of r) used.add(c);
  for (const [c, m] of Object.entries(st.mappings)) {
    const mode = rawForm(st, c) ? 'raw' : mappingMode(m);
    const body = h('div');
    const kept = (droppedCands.get(st) || {})[c];
    if (mode === 'single' && m && typeof m === 'object') body.append(idField(m, 'block' in m ? 'block' : 'id', 'block', 320));
    else if (mode === 'single') { const holder = { v: m ?? '' }; const f = idField(holder, 'v', 'block', 320); f.querySelector('input').addEventListener('input', () => { st.mappings[c] = holder.v ?? ''; }); body.append(f); }
    else if (mode === 'cands') {
      const list = Array.isArray(m) ? m : m.blocks;
      const ids = list.map(b => (typeof b === 'string' ? b : (b && b.id) || t('noId')));
      body.append(acceptIdLines(h('textarea', {
        rows: Math.max(2, ids.length), value: ids.join('\n'), placeholder: t('onePerLine'), onfocus: () => followKind('blocks'),
        oninput: e => { const v = e.target.value.split('\n').map(s => s.trim()).filter(Boolean); if (Array.isArray(m)) st.mappings[c] = v; else m.blocks = v; changed(); }
      })),
        ...(list.some(b => typeof b === 'object' && !(b && b.id)) ? [h('div', { class: 'st err' }, t('candNoId'))] : []));
    } else if (mode === 'tier') {
      const tiers = m.tiers || (m.tiers = {});
      body.append(h('div', { class: 'row' }, h('span', { class: 'mute small' }, t('componentName')), textField(m, 'component', { w: 120 })),
        acceptIdLines(h('textarea', {
          rows: Math.max(2, Object.keys(tiers).length), value: Object.entries(tiers).map(([id, n]) => `${id} = ${n}`).join('\n'),
          placeholder: 'minecraft:stained_glass:1 = 1', onfocus: () => followKind('blocks'),
          oninput: e => {
            const o = {};
            for (const line of e.target.value.split('\n')) { const mm = /^\s*(\S+)\s*=\s*(\d+)\s*$/.exec(line); if (mm) o[mm[1]] = +mm[2]; }
            m.tiers = o; changed();
          }
        }), nextTierLine));
    } else body.append(rawJsonField(() => m, v => { st.mappings[c] = v; }, 3));
    if (mode !== 'raw') body.append(mappingIndexField(st, c, m));
    card.append(h('div', { class: 'map' },
      symSwatch(c, st, used.has(c) ? '' : t('unusedInShape')),
      h('select', {
        onchange: e => {
          const to = e.target.value, ids = mappingIds(m), stash = droppedCands.get(st) || {};
          rawForm(st, c, to === 'raw');
          let from = m;
          if (to === 'single' && ids.length > 1) { stash[c] = ids; droppedCands.set(st, stash); }
          else if (mode === 'single' && kept && kept[0] === ids[0]) { from = { blocks: kept, ...(m && typeof m === 'object' && m.index !== undefined ? { index: m.index } : {}) }; delete stash[c]; }
          st.mappings[c] = convertMapping(from, to);
          changed({ editor: true });
        }
      }, [['single', t('mSingle')], ['cands', t('mCands')], ['tier', t('mTier')], ['raw', 'JSON']].map(([v, l]) => h('option', { value: v, selected: v === mode }, l))),
      body,
      h('button', { class: 'mini del', title: t('delSymbolTip'), onclick: () => { delete st.mappings[c]; rawForm(st, c, false); changed({ editor: true }); } }, '×')));
  }
  return card;
}
function describeFirst(m) { return mappingIds(m)[0] || ''; }

// The block a symbol stands for when built with n blueprints, as the blueprint picks it:
// the nth lowest tier of a component (the highest when n is larger), the first of several candidates.
function blockForSymbol(m, n) {
  if (typeof m === 'string') return { id: m };
  if (m && m.component && m.tiers) {
    const byTier = Object.entries(m.tiers).sort((a, b) => a[1] - b[1]);
    if (!byTier.length) return { id: '' };
    const [id, tier] = byTier[Math.min(n, byTier.length) - 1];
    return { id, note: `${m.component} Tier ${tier}` };
  }
  const ids = mappingIds(m);
  return { id: ids[0] || '', note: ids.length > 1 ? t('matsFirstCand') : undefined };
}
