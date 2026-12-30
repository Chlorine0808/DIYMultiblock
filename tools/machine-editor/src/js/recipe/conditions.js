const LOGIC = ['and', 'or', 'not', 'xor', 'nand', 'nor'];
const LEAF = ['expression', 'weather', 'dimension', 'biome', 'block'];
const BIOME_KEYS = ['biome', 'biomes', 'tag', 'tags', 'minTemp', 'maxTemp', 'minHumid', 'maxHumid'];
function condKind(c) {
  if (c && typeof c === 'object' && !Array.isArray(c)) {
    const ks = Object.keys(c).filter(k => k !== 'description');
    if (ks.length && ks.some(k => BIOME_KEYS.includes(k)) && ks.every(k => BIOME_KEYS.includes(k) || (k === 'type' && c.type === 'biome'))) return 'biome';
    if (ks.length === 1 && [...LEAF, ...LOGIC].includes(ks[0])) return ks[0];
  }
  return 'raw';
}
// Conditions shown as JSON because the author picked it; the data itself is not changed by that.
const RAW_CONDS = new WeakSet();
function condKindOptions() {
  return [['expression', t('cExpr')], ['weather', t('cWeather')], ['dimension', t('cDim')], ['biome', t('cBiome')], ['block', t('cBlock')],
  ['and', t('cAnd')], ['or', t('cOr')], ['not', t('cNot')], ['xor', t('cXor')], ['nand', t('cNand')], ['nor', t('cNor')], ['raw', 'JSON']];
}
// One condition row; logic kinds hold a nested list (not holds one condition, written as an object).
function condRow(c, set, remove) {
  const own = condKind(c);
  const kind = RAW_CONDS.has(c) ? 'raw' : own;
  const row = h('div', { class: 'ioc' }, h('select', {
    onchange: e => {
      const k = e.target.value;
      if (k === 'raw' || k === own) {
        if (k === 'raw') RAW_CONDS.add(c); else RAW_CONDS.delete(c);
        changed({ editor: true });
        return;
      }
      const inner = LOGIC.includes(own) ? [].concat(c[own]) : [c];
      const made = k === 'not' ? { not: inner[0] || { expression: '' } } : LOGIC.includes(k) ? { [k]: inner } : { [k]: k === 'dimension' ? 0 : k === 'weather' ? 'rain' : '' };
      if (c.description !== undefined) made.description = c.description;
      set(made);
      changed({ editor: true });
    }
  }, condKindOptions().map(([v, l]) => h('option', { value: v, selected: v === kind }, l))));
  if (kind === 'expression') row.append(exprField(c, 'expression', { raw: true, ph: 'day % 28 == 0', w: 340, ctx: 'cond' }));
  else if (kind === 'weather') row.append(selectField(c, 'weather', [['rain', t('rain')], ['thunder', t('thunder')], ['clear', t('clear')]]));
  else if (kind === 'dimension') row.append(textField(c, 'dimension', { num: true, w: 60, list: 'dl-dims' }), h('span', { class: 'mute small' }, t('dimHint')));
  else if (kind === 'biome') {
    const box = h('div', { class: 'scatter', hidden: !S.scatterOpen });
    row.append(textField(c, 'biome', { w: 160, ph: 'Plains', list: 'dl-biomes' }),
      h('span', { class: 'f' }, h('span', null, t('biomeTag')), textField(c, 'tag', { w: 90, ph: 'FOREST' })),
      h('button', { class: 'mini', onclick: () => { S.scatterOpen = box.hidden; box.hidden = !box.hidden; if (!box.hidden) renderScatter(box, c); } }, t('scatterBtn')), box);
    if (!box.hidden) renderScatter(box, c);
  }
  else if (kind === 'block') row.append(idField(c, 'block', 'block'), h('span', { class: 'mute small' }, t('placedAt')));
  else if (kind === 'not') row.append(h('div', { class: 'cgroup' }, condRow(c.not, v => { c.not = v; }, null)));
  else if (LOGIC.includes(kind)) {
    if (!Array.isArray(c[kind])) c[kind] = [].concat(c[kind] ?? []);
    row.append(h('div', { class: 'cgroup' }, condList(c[kind]), h('button', { class: 'mini', onclick: () => { c[kind].push({ expression: '' }); changed({ editor: true }); } }, t('addSubCond'))));
  } else row.append(h('div', { style: 'width:100%' }, rawJsonField(() => c, v => { if (v && typeof v === 'object') RAW_CONDS.add(v); set(v); }, 3)));
  if (kind !== 'raw') row.append(h('span', { class: 'f' }, h('span', null, t('cDesc')), textField(c, 'description', { w: 200, ph: t('cDescPh') })));
  if (remove) row.append(h('div', { class: 'tail' }, h('button', { class: 'mini del', onclick: () => { remove(); changed({ editor: true }); } }, '×')));
  return row;
}
function condList(arr, after = () => { }) {
  return h('div', null, arr.map((c, j) => sortable(condRow(c, v => { arr[j] = v; after(); }, () => { arr.splice(j, 1); after(); }), arr, j, () => { after(); changed({ editor: true }); })));
}
function conditionsCard(r, title = t('conds'), hint = t('condsHint'), policyLabel = t('whenBrokenOrShort')) {
  const arr = r.conditions == null ? [] : Array.isArray(r.conditions) ? r.conditions : [r.conditions];
  const sync = () => { if (arr.length) r.conditions = arr; else delete r.conditions; };
  const card = h('section', { class: 'card', 'data-sec': 'conditions' }, h('h2', null, title, h('span', { class: 'hint' }, hint)));
  card.append(condList(arr, sync));
  card.append(h('div', { class: 'row' },
    h('button', { class: 'mini', onclick: () => { arr.push({ expression: '' }); sync(); changed({ editor: true }); } }, t('addCond')),
    h('button', { class: 'mini', onclick: () => { arr.push({ or: [{ expression: '' }, { expression: '' }] }); sync(); changed({ editor: true }); } }, '+ ' + t('cOr')),
    h('span', { class: 'mute small' }, policyLabel), selectField(r, 'conditionPolicy', [['', t('pauseDefault')], ['abort', t('abortPolicy')]])));
  return card;
}

function decoKind(d) {
  if (d.type === 'weighted_random') return 'weighted_random';
  if (d.bonus || d.type === 'bonus') return 'bonus';
  if (Object.keys(d).length === 1 && 'chance' in d) return 'chance';
  return 'raw';
}
function decoratorsCard(r, group) {
  const arr = r.decorators || [];
  const sync = () => { if (arr.length) r.decorators = arr; else delete r.decorators; changed({ editor: true }); };
  const card = h('section', { class: 'card', 'data-sec': 'decorators' }, h('h2', null, t('decorators'), h('span', { class: 'hint' }, t('decoHint'))));
  arr.forEach((d, j) => {
    const kind = decoKind(d);
    const row = h('div', { class: 'ioc out' }, h('b', null, t({ chance: 'dChance', bonus: 'dBonus', weighted_random: 'dWeighted', raw: 'dRaw' }[kind])));
    if (kind === 'chance') row.append(exprField(d, 'chance', { ph: '0.5', w: 160, ctx: 'chance' }), h('span', { class: 'mute small' }, t('missNoOutput')));
    else if (kind === 'bonus') {
      const b = d.bonus || d;
      row.append(h('span', { class: 'f' }, h('span', null, t('chance')), exprField(b, 'chance', { ph: '0.1', w: 140, ctx: 'chance' })));
      if (!b.outputs) b.outputs = [];
      row.append(h('div', { style: 'width:100%' }, ioList(b, 'outputs', 'out', group)));
    } else if (kind === 'weighted_random') {
      row.append(h('span', { class: 'f' }, h('span', null, t('rolls')), textField(d, 'rolls', { num: true, w: 50, ph: '1' })));
      const outs = d.outputs || (d.outputs = []);
      const box = h('div', { style: 'width:100%' });
      const total = outs.reduce((s, o) => s + (Number(o.weight) || 1), 0);
      outs.forEach((o, k) => {
        if (o.weight === undefined) o.weight = 1;
        box.append(sortable(ioCard(o, outs, k, 'out', group, () => changed({ editor: true })), outs, k));
        box.lastChild.append(h('span', { class: 'mute small' }, `${((Number(o.weight) || 1) / total * 100).toFixed(1)} %`));
      });
      box.append(h('button', { class: 'mini', onclick: () => { outs.push({ weight: 1, item: '', amount: 1 }); changed({ editor: true }); } }, t('addCand')));
      row.append(box);
    } else row.append(h('div', { style: 'width:100%' }, rawJsonField(() => d, v => { arr[j] = v; }, 4)));
    row.append(h('div', { class: 'tail' }, h('button', { class: 'mini del', onclick: () => { arr.splice(j, 1); sync(); } }, '×')));
    card.append(sortable(row, arr, j, sync));
  });
  card.append(h('div', { class: 'row' },
    h('button', { class: 'mini', onclick: () => { arr.push({ chance: 0.5 }); sync(); } }, t('addChance')),
    h('button', { class: 'mini', onclick: () => { arr.push({ bonus: { chance: 0.1, outputs: [{ item: '', amount: 1 }] } }); sync(); } }, t('addBonus')),
    h('button', { class: 'mini', onclick: () => { arr.push({ type: 'weighted_random', outputs: [{ weight: 70, item: '', amount: 1 }, { weight: 30, item: '', amount: 1 }] }); sync(); } }, t('addWeighted')),
    h('button', { class: 'mini', onclick: () => { arr.push({ type: 'requirement', condition: '' }); sync(); } }, t('addOther'))));
  return card;
}

function tiersCard(r, group) {
  const tiers = r.tiers || {};
  const comps = componentsForGroup(group);
  const card = h('section', { class: 'card', 'data-sec': 'tiers' }, h('h2', null, t('reqTier'), h('span', { class: 'hint' }, t('reqTierHint'))));
  for (const [k, v] of Object.entries(tiers)) card.append(h('div', { class: 'row' },
    h('b', null, k), comps.includes(k) ? null : h('span', { class: 'st warn' }, t('compMissing')),
    h('input', { type: 'number', min: 0, value: v, style: 'width:60px', oninput: e => { r.tiers[k] = Number(e.target.value) || 0; changed(); } }),
    h('button', { class: 'mini del', onclick: () => { delete r.tiers[k]; if (!Object.keys(r.tiers).length) delete r.tiers; changed({ editor: true }); } }, '×')));
  const free = comps.filter(c => !(c in tiers));
  card.append(free.length ? h('div', { class: 'row' }, free.map(c => h('button', { class: 'mini', onclick: () => { (r.tiers = r.tiers || {})[c] = 1; changed({ editor: true }); } }, '+ ' + c)))
    : h('div', { class: 'mute small' }, comps.length ? '' : t('noComponents')));
  return card;
}
