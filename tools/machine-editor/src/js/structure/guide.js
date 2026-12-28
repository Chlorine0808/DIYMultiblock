// ----- structure
// A folded group for settings most machines do not need. Its open state is remembered per key;
// the summary names what is already set, so nothing hides unnoticed.
const ADV_OPEN = JSON.parse(localStorage.getItem('dmb-editor-adv') || '{}');
function advGroup(key, title, setNames, ...children) {
  const d = h('details', { class: 'adv', 'data-adv': key, open: !!ADV_OPEN[key] },
    h('summary', null, title, setNames.length ? h('span', { class: 'mute' }, ' ' + t('advSet', setNames.join(LANG === 'ja' ? '・' : ', '))) : null), ...children);
  d.addEventListener('toggle', () => { ADV_OPEN[key] = d.open; localStorage.setItem('dmb-editor-adv', JSON.stringify(ADV_OPEN)); });
  return d;
}
function openAdvAround(el) { for (let d = el && el.closest('details.adv'); d; d = d.parentElement.closest('details.adv')) d.open = true; }
const has = (o, ...ks) => ks.some(k => o[k] != null && !(Array.isArray(o[k]) && !o[k].length) && !(typeof o[k] === 'object' && !Array.isArray(o[k]) && !Object.keys(o[k]).length));
// Steps a new machine needs, each with whether it is done and where to do it.
function structureSteps(st) {
  const cells = (st.layers || []).flatMap(getRows).join('');
  const nQ = [...cells].filter(c => c === 'Q').length;
  const used = [...new Set(cells)].filter(c => c !== ' ' && c !== '_' && c !== 'Q');
  const missing = used.filter(c => !mappingIds((st.mappings || {})[c]).length && !mappingIds(defaultMappings()[c]).length);
  const groups = machineGroupsOf(st);
  const recipes = recipesOfGroups(groups).map(([, r]) => r);
  const need = new Set();
  for (const r of recipes) for (const [list, dir] of [[r.inputs, 'in'], [r.outputs, 'out']]) for (const o of list || []) { const k = PORT_OF[ioType(o)]; if (k && !structureHasPort(st, k, dir)) need.add(k + (dir === 'in' ? 'Input' : 'Output')); }
  const anyPort = Object.values({ ...defaultMappings(), ...(st.mappings || {}) }).flatMap(mappingIds).some(id => /^diymultiblock:\w+_(input|output)/.test(id));
  return [
    { ok: !!st.name, title: t('gName'), how: t('gNameHow') },
    { ok: nQ === 1, title: t('gQ'), how: t('gQHow', nQ) },
    { ok: !missing.length, title: t('gMap'), how: t('gMapHow', missing.join(' ')) },
    { ok: recipes.length ? !need.size : anyPort, title: t('gPorts'), how: recipes.length ? t('gPortsHow', [...need].join(', ')) : t('gPortsAny') },
    { ok: recipes.length > 0, title: t('gRecipe'), how: t('gRecipeHow', groups.join(', ')), btn: [t('gRecipeBtn'), () => openRecipeMenu(st)] },
  ];
}
function recipeSteps(f, r) {
  const group = recipeGroupOf(f, r), sts = structuresForGroup(group);
  const filled = o => { const ty = ioType(o); return ty === 'energy' || ty === 'mana' || ty === 'symbol' || ty === 'structure' ? true : !!String(o[ty] ?? '').trim() && o.amount !== ''; };
  const need = new Set();
  for (const [list, dir] of [[r.inputs, 'in'], [r.outputs, 'out']]) for (const o of list || []) { const k = PORT_OF[ioType(o)]; if (k && sts.length && !sts.some(st => structureHasPort(st, k, dir))) need.add(k + (dir === 'in' ? 'Input' : 'Output')); }
  const outs = [...(r.outputs || []), ...(r.decorators || []).flatMap(d => (d.bonus || d).outputs || [])];
  return [
    { ok: sts.length > 0, title: t('gMachine'), how: t('gMachineHow') },
    { ok: (r.inputs || []).length > 0 && (r.inputs || []).every(filled), title: t('gIn'), how: t('gInHow') },
    { ok: outs.length > 0 && outs.every(filled), title: t('gOut'), how: t('gOutHow') },
    { ok: r.duration != null || !!r.parent, title: t('gDur'), how: t('gDurHow') },
    { ok: !need.size, title: t('gRPorts'), how: t('gRPortsHow', [...need].join(', ')) },
  ];
}
// Shown only while a step is missing, so finished machines stay quiet.
function guideCard(title, steps) {
  if (steps.every(x => x.ok)) return null;
  return h('section', { class: 'card guide' }, h('h2', null, title, h('span', { class: 'hint' }, t('guideHint'))),
    h('ol', null, steps.map(x => h('li', { class: x.ok ? 'done' : 'todo' }, x.ok ? '✓ ' : '', h('b', null, x.title),
      x.ok ? null : h('div', { class: 'how' }, x.how), !x.ok && x.btn ? h('button', { class: 'mini pri', onclick: x.btn[1] }, x.btn[0]) : null))));
}
function refreshGuide() {
  const slot = $('#guide-slot'), f = curFile(), o = curObj(); if (!slot || !f || !o) return;
  const g = f.kind === 'structure' && o.name !== 'default' && !isSideStructure(o) ? guideCard(t('guideTitle'), structureSteps(o)) : f.kind === 'recipe' && !o.abstract ? guideCard(t('guideRecipeTitle'), recipeSteps(f, o)) : null;
  slot.replaceChildren(...(g ? [g] : []));
}
// The recipe group as a choice among the groups machines and recipe files name, with a last entry to type a new one.
// With whole, the box is the file's header group; otherwise it is the recipe's own group.
function groupSelect(f, r, whole) {
  const names = new Map();
  for (const st of allStructures()) if (st.name !== 'default') for (const g of (machineGroupsOf(st)).filter(g => typeof g === 'string')) names.set(g, [...(names.get(g) || []), st.displayName || st.name]);
  for (const x of S.files) if (x.kind === 'recipe') for (const g of [fileGroupOf(x), ...x.data.recipes.map(y => recipeGroupOf(x, y))]) if (!names.has(g)) names.set(g, []);
  const cur = whole ? fileGroupOf(f) : recipeGroupOf(f, r);
  if (!names.has(cur)) names.set(cur, []);
  return h('select', {
    class: 'groupsel' + (whole ? ' filegroup' : ''), title: whole ? t('fileGroupTip') : null, onchange: e => {
      let g = e.target.value;
      if (g === '\u0000new') { g = (prompt(t('newGroupAsk')) || '').trim(); if (!g) { e.target.value = cur; return; } }
      // A group on the recipe overrides the header for that recipe only; picking the header's group again drops it.
      if (whole) f.data.group = g;
      else { delete r.machine; if (f.data.group && g === f.data.group) delete r.group; else r.group = g; }
      changed({ editor: true });
    }
  }, [...names].sort((a, b) => a[0].localeCompare(b[0])).map(([g, m]) => h('option', { value: g, selected: g === cur, title: m.join(', ') },
    (g || t('noGroup')) + (m.length ? (LANG === 'ja' ? `（${m.slice(0, 2).join(', ')}${m.length > 2 ? ' ' + t('andMore', m.length - 2) : ''}）` : ` (${m.slice(0, 2).join(', ')}${m.length > 2 ? ' ' + t('andMore', m.length - 2) : ''})`) : ''))),
    h('option', { value: '\u0000new' }, t('newGroupOpt')));
}
// Says whether the group comes from the file's header (the default) or from the recipe itself.
function groupSource(f, r) {
  return r && (r.group != null || r.machine != null)
    ? h('span', { class: 'badge groupsrc', title: t('groupOwnTip', fileGroupOf(f)) }, t('groupOwn'))
    : h('span', { class: 'mute groupsrc', title: t('groupFromFileTip') }, t('groupFromFile', fileGroupOf(f)));
}
// Opens a structure, structure IO or recipe object, wherever it is.
function openObject(o) {
  for (const [fi, f] of S.files.entries()) { const i = (f.kind === 'recipe' ? f.data.recipes : f.data).indexOf(o); if (i >= 0) { S.sel = { fi, i }; S.layer = 0; renderAll(); return; } }
}
// A row of buttons to the recipe files of a machine's groups, each opening its first recipe.
function recipeLinks(st) {
  const groups = machineGroupsOf(st);
  const byFile = new Map();
  for (const [f, r] of recipesOfGroups(groups)) byFile.set(f, [...(byFile.get(f) || []), r]);
  if (!byFile.size) return [];
  return [h('label', null, t('recipesOfMachine')), h('span', { class: 'row' }, [...byFile].map(([f, rs]) => h('button', {
    class: 'mini gorecipe', title: t('goRecipeTip', f.path),
    onclick: () => openObject(rs[0])
  }, `→ ${recipeGroupOf(f, rs[0])}${f.captured ? ' (capture)' : ''}${LANG === 'ja' ? '　' : ' '}${t('nRecipes', rs.length)}`)))];
}
