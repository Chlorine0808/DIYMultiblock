// ---------------------------------------------------------------- problems
function renderProblems() {
  renderGlobal(); markLoadErrors();
  const ul = $('#probs'); if (!ul) return;
  const f = curFile(), o = curObj(); const out = [];
  // The game rejects an object at its first error, in English. The editor's own errors say the same in the
  // chosen language, so the game's are shown only when the editor finds none.
  let loadErrs = loadErrorsHere();
  // io is the input or output the problem is about: its warning is also shown under that row, built again by mk when it has a button.
  const add = (lv, m, node, io, mk) => out.push([lv, m, node, io, mk]);
  if (f.kind === 'pattern') {
    if (!o.name) add('err', t('pPatNoName'));
    else if (S.files.filter(x => x.kind === 'pattern').flatMap(x => x.data).filter(x => x.name === o.name).length > 1) add('err', t('pPatDup', o.name));
    if (!o.layers && !o.shape && !o.alternatives) add('err', t('pPatNoShape'));
    if (o.alternatives) for (const n of Object.keys(o.alternatives)) if (!S.patterns.has(n)) add('err', t('pAltUnknown', n));
    if (o.layers && o.shape) add('err', t('pPatBoth'));
    const used = new Set();
    if (o.layers) {
      if (new Set(o.layers.map(l => getRows(l).length)).size > 1) add('warn', t('pRowCount'));
      for (const l of o.layers) for (const r of getRows(l)) for (const c of r) used.add(c);
    }
    if (o.shape && o.shape.symbol) { used.add(o.shape.symbol); if (!(o.shape.symbol in o.mappings)) add('err', t('pShapeSymbol', o.shape.symbol)); }
    const anchor = o.anchor || 'Q';
    for (const c of used) if (c !== ' ' && c !== '_' && c !== anchor && !(c in o.mappings)) add('err', t('pNoMapping', c));
    for (const [c, m] of Object.entries(o.mappings)) {
      if (m && typeof m === 'object' && 'block' in m && 'weights' in m) add('err', t('pBlockAndWeights', c));
      if (m && m.weights && Object.keys(m.weights).some(k => /:\*$/.test(k))) add('err', t('pWildcardWeight', c));
      if (o.layers && !used.has(c)) add('info', t('pUnusedSym', c));
    }
    if (patternIsRandom(o)) add('info', t('pPatternRandom'));
  } else if (f.kind === 'structure') {
    if (!o.name) add('err', t('pNoName'));
    const names = allStructures().filter(s => s.name === o.name);
    if (o.name && names.length > 1) add('err', t('pDupName', o.name));
    let q = 0; const used = new Set();
    (o.layers || []).forEach((l, li) => {
      const rows = getRows(l);
      if (new Set(rows.map(r => r.length)).size > 1) add('warn', t('pRowLen', li + 1));
      for (const r of rows) for (const c of r) { if (c === 'Q') q++; used.add(c); }
    });
    for (const [li, key, arg] of repeatProblems(o)) add('err', t(key, li + 1, arg));
    const notes = repeatNotes(o);
    for (const [key, a, b] of notes) add('warn', t(key, a, b));
    // The game writes the same notes in English; the editor's own line says it in the chosen language, so show only one.
    if (notes.length) loadErrs = loadErrs.filter(e => !/^The repeats (read the same shape|make \d+ combinations)/.test(e.message));
    if (o.name !== 'default') {
      if (q === 0 && !isSideStructure(o)) add('err', t('pNoQ'));
      if (q > 1) add('err', t('pManyQ', q));
    }
    const dm = defaultMappings();
    for (const c of used) if (!(c in RESERVED) && !(c in (o.mappings || {})) && !(c in dm)) add('err', t('pNoMapping', c));
    for (const [c, m] of Object.entries(o.mappings || {})) {
      if (!used.has(c) && o.name !== 'default') add('info', t('pUnusedSym', c));
      if (m === '') add('err', t('pEmptyBlock', c));
      if (m && m.tiers && !m.component) add('warn', t('pNoComponent', c));
    }
    if (isSideStructure(o)) add('info', t('pSideStructure'));
    if (isSideStructure(o) && slicesOf(o).length) add('warn', t('pSideRepeat', slicesOf(o)[0].li + 1, slicesOf(o)[0].min));
    for (const g of groupsOf(o)) if (!recipesOfGroups([g]).length) add('info', t('pNoRecipes', g));
    (o.tierStructures || []).forEach((ts, k) => {
      if (!ts.name) add('warn', t('pNoTsName', k + 1));
      else if (!allStructures().some(x => x.name === ts.name)) add('err', t('pTsUnknown', ts.name));
      const sub = allStructures().find(x => x.name === ts.name);
      (Array.isArray(ts.offsets) ? ts.offsets : []).forEach((off, j) => {
        if (!off || Array.isArray(off) || off.anchor == null) return;
        if (!(typeof off.anchor === 'string' && off.anchor.length === 1)) add('err', t('pTsAnchorOld', k + 1, j + 1));
        else if (sub && !sideShapeCells(sub).find(off.anchor)) add('warn', t('pTsAnchorMissing', k + 1, j + 1, off.anchor, ts.name));
      });
    });
  } else {
    const group = recipeGroupOf(f, o);
    if (!structuresForGroup(group).length) add('warn', t('pNoStructure', group));
    if (!o.abstract && !o.parent) {
      if (o.duration == null) add('warn', t('pNoDuration'));
      if (!(o.outputs || []).length && !(o.decorators || []).length) add('warn', t('pNoOutput'));
    }
    const syms = symbolsForGroup(group);
    const ios = [...(o.inputs || []).map(io => [io, 'in']), ...(o.outputs || []).map(io => [io, 'out'])];
    for (const [io, dir] of ios) {
      const ty = ioType(io);
      if ((ty === 'symbol' || ty === 'structure') && io.symbol != null && !syms.includes(io.symbol)) add('err', t('pSymMissing', io.symbol), null, io);
      if (['item', 'ore', 'fluid', 'gas'].includes(ty) && !io[ty]) add('err', t('pEmptyIo', tx(IO_LABEL[ty])), null, io);
      if (ty === 'item' && dir === 'in' && itemNbtAcceptsPlain(io)) add('warn', t('pNbtNoMatch'), null, io);
      if (ty === 'symbol' || ty === 'item') for (const p of minusProblems(io, dir)) {
        const line = minusFloorLine(p);
        const mk = () => [p.low != null ? t('pNbtMinusLow', p.key, p.v, p.low) : t('pNbtMinus', p.key, p.v), ' ',
          h('button', { class: 'mini', onclick: () => { addMinusFloor(io, p); changed({ editor: true }); } }, '+ ' + line)];
        add('warn', null, mk(), io, mk);
      }
      if (ty === 'symbol' && !isNbtObject(io) && nbtLines(io).some(line => (HAS_LINE.exec(line) || [])[3] === '')) add('err', t('pNbtNoKey'), null, io);
    }
    if (o.registryName) {
      const dup = S.files.filter(x => x.kind === 'recipe').flatMap(x => x.data.recipes).filter(x => x.registryName === o.registryName);
      if (dup.length > 1) add('err', t('pDupReg', o.registryName));
    }
    const vars = new Set(structuresForGroup(group).flatMap(s => Object.keys(s.variables || {})));
    const src = JSON.stringify([o.onStart, o.onComplete, o.inputs, o.outputs, o.conditions, o.duration, o.decorators]);
    for (const m of src.matchAll(/var\(\\?['"]([a-z0-9_]+)\\?['"]\)/g)) if (!vars.has(m[1])) add('warn', t('pUndeclaredVar', m[1]));
  }
  const errs = document.querySelectorAll('#editor .st.err').length;
  if (errs) add('err', t('pFieldErrors', errs));
  if (!out.some(([lv]) => lv === 'err')) {
    out.unshift(...loadErrs.map(e => ['err', (e.key ? e.key + ': ' : '') + e.message, loadErrNode(e.key ? e.key + ':' : '', e.message)]));
  }
  showRowProblems(out);
  const seen = new Set();
  ul.replaceChildren(...(out.length ? out.filter(([, m, node]) => { const k = m ?? node.map(x => x.textContent ?? x).join(''); return !seen.has(k) && seen.add(k); }).map(([lv, m, node]) => h('li', { class: lv }, node || m)) : [h('li', { class: 'info' }, t('pNone'))]));
}

// The warnings about one input or output, again right under its row (the list at the top stays). The cards are not redrawn
// when only a value changes, so the old ones are taken off first.
function showRowProblems(out) {
  document.querySelectorAll('#editor .ioprob').forEach(e => e.remove());
  const cards = [...document.querySelectorAll('#editor .ioc')];
  for (const [lv, m, node, io, mk] of out) {
    const card = io && cards.find(c => c._io === io);
    if (card) card.append(h('div', { class: 'ioprob ' + lv }, mk ? mk() : node || m));
  }
}
