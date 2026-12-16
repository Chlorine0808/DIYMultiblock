// A template's own title, or its machine's name when the language table has none.
const templateTitle = tp => MSG['tpl_' + tp.key] ? tx(MSG['tpl_' + tp.key]) : tp.structures[0].displayName || tp.key;
function openNewMenu() {
  const close = () => m.remove();
  const choice = (title, desc, run) => h('div', { class: 'fh', onclick: () => { close(); run(); } }, h('b', null, title), h('div', { class: 'small mute' }, desc));
  const m = h('div', { class: 'modal', 'data-esc': '1', onclick: e => { if (e.target === m) close(); } }, h('div', { class: 'box', style: 'width:min(520px,92vw)' },
    h('h2', null, t('newMenuTitle')),
    h('div', { class: 'body flist' }, choice(t('newEmpty'), t('newEmptyDesc'), newStructure),
      h('div', { class: 'small mute', style: 'margin-top:8px' }, t('newFromSample')),
      TEMPLATES.map(tp => choice(templateTitle(tp), `${tp.structures[0].displayName}: ${tx(MSG['tpl_' + tp.key + 'D'])}`, () => newFromTemplate(tp)))),
    h('div', { class: 'foot' }, h('button', { onclick: close }, t('newCancel')))));
  document.body.append(m);
}
// Renames every string under key k that is one of the given names.
function renameRefs(o, k, names, pre) {
  if (Array.isArray(o)) o.forEach(x => renameRefs(x, k, names, pre));
  else if (o && typeof o === 'object') for (const [key, v] of Object.entries(o)) {
    if (key === k && typeof v === 'string' && names.has(v)) o[key] = pre + v; else renameRefs(v, k, names, pre);
  }
}
// Copies a template under fresh names (My<Name>, my_<registryName>) so it cannot clash with the sample it came from.
function newFromTemplate(tp) {
  const src = tp.structures[0];
  const taken = n => allStructures().some(x => x.name === 'My' + src.name + n) || S.files.some(f => f.path === `structures/${safeName('my' + n + '_' + tp.key)}.json`);
  let n = ''; for (let k = 2; taken(n); k++) n = String(k);
  const name = 'My' + src.name + n, pre = 'my' + n + '_';
  // The game's note on what the example shows does not fit a copy under a new name.
  const st = JSON.parse(JSON.stringify(src)); delete st._comment;
  Object.assign(st, { name, displayName: 'My ' + st.displayName + (n ? ' ' + n : ''), recipeGroup: [name] });
  const recipes = JSON.parse(JSON.stringify(tp.recipes.recipes));
  const regs = new Set(recipes.map(r => r.registryName).filter(Boolean));
  const pats = new Set(((tp.patterns && tp.patterns.patterns) || []).map(p => p.name));
  renameRefs(recipes, 'parent', regs, pre); renameRefs(recipes, 'pattern', pats, pre);
  for (const r of recipes) if (r.registryName) r.registryName = pre + r.registryName;
  const base = safeName(pre + tp.key);
  const sf = { path: `structures/${base}.json`, kind: 'structure', data: [st], dirty: true, orig: null };
  const rd = JSON.parse(JSON.stringify(tp.recipes)); delete rd._comment;
  S.files.push(sf, { path: `recipes/${base}.json`, kind: 'recipe', data: { ...rd, group: name, recipes }, dirty: true, orig: null });
  if (tp.patterns) {
    const ps = JSON.parse(JSON.stringify(tp.patterns.patterns)).map(p => ({ ...p, name: pre + p.name }));
    S.files.push({ path: `structure_io/${base}.json`, kind: 'pattern', data: ps, form: 'wrapped', wrapper: {}, dirty: true, orig: null });
    for (const p of ps) S.patterns.add(p.name);
  }
  S.sel = { fi: S.files.indexOf(sf), i: 0 }; S.layer = 0; refreshLists(); renderAll();
}
function newStructure() {
  let f = S.files.find(x => x.kind === 'structure' && x.path === 'structures/new_machines.json');
  if (!f) { f = { path: 'structures/new_machines.json', kind: 'structure', data: [], dirty: true, orig: null }; S.files.push(f); }
  let i = 1; while (allStructures().some(s => s.name === 'NewMachine' + i)) i++;
  f.data.push({
    name: 'NewMachine' + i, displayName: 'New Machine ' + i, recipeGroup: ['NewMachine' + i],
    layers: [{ name: 'top', rows: ['CCC', 'CCC', 'CCC'] }, { name: 'middle', rows: ['CCC', 'C C', 'CQC'] }, { name: 'bottom', rows: ['CCC', 'CCC', 'CCC'] }],
    mappings: { C: { blocks: ['diymultiblock:casing_plain:*', 'diymultiblock:item_input:*', 'diymultiblock:item_output:*', 'diymultiblock:energy_input:*'] } },
    requirements: [{ type: 'itemInput', min: 1 }, { type: 'itemOutput', min: 1 }]
  });
  f.dirty = true; S.sel = { fi: S.files.indexOf(f), i: f.data.length - 1 }; S.layer = 0; renderAll();
}
function newPattern() {
  let f = S.files.find(x => x.kind === 'pattern' && x.path === 'structure_io/new_patterns.json');
  if (!f) { f = { path: 'structure_io/new_patterns.json', kind: 'pattern', data: [], form: 'wrapped', wrapper: {}, dirty: true, orig: null }; S.files.push(f); }
  let i = 1; while (S.patterns.has('pattern' + i)) i++;
  f.data.push({ name: 'pattern' + i, anchor: 'Q', mappings: { S: 'minecraft:stone' }, layers: [['SSS', 'SQS', 'SSS']] });
  S.patterns.add('pattern' + i);
  f.dirty = true; S.sel = { fi: S.files.indexOf(f), i: f.data.length - 1 }; S.layer = 0; refreshLists(); renderAll();
}
const RECIPE_TEMPLATES = [
  ['rtEmpty', () => ({ duration: 100, inputs: [{ item: '', amount: 1 }], outputs: [{ item: '', amount: 1 }] })],
  ['rtPower', () => ({ duration: 100, inputs: [{ item: '', amount: 1 }, { energy: 32, perTick: true }], outputs: [{ item: '', amount: 1 }] })],
  ['rtFluid', () => ({ duration: 100, inputs: [{ item: '', amount: 1 }, { fluid: 'water', amount: 1000 }, { energy: 32, perTick: true }], outputs: [{ item: '', amount: 1 }] })],
  ['rtCatalyst', () => ({ duration: 100, inputs: [{ item: '', amount: 1, consume: false }, { item: '', amount: 1 }], outputs: [{ item: '', amount: 1 }] })],
  ['rtBonus', () => ({ duration: 100, inputs: [{ item: '', amount: 1 }], outputs: [{ item: '', amount: 1 }], decorators: [{ bonus: { chance: 0.1, outputs: [{ item: '', amount: 1 }] } }] })],
];
function openRecipeMenu(machine) {
  const sts = allStructures().filter(x => x.name !== 'default');
  const cur = machine || (curFile() && curFile().kind === 'structure' ? curObj() : curFile() && curFile().kind === 'recipe' ? structuresForGroup(recipeGroupOf(curFile(), curObj()))[0] : null) || sts[0];
  const close = () => m.remove();
  const sel = h('select', null, sts.length ? sts.map(x => h('option', { value: x.name, selected: x === cur }, `${x.displayName || x.name}（${machineGroupsOf(x)[0]}）`)) : h('option', { value: '' }, t('rMenuNone')));
  const choice = ([key, make]) => h('div', {
    class: 'fh', onclick: () => {
      close();
      const st = sts.find(x => x.name === sel.value);
      newRecipe(st ? machineGroupsOf(st)[0] : undefined, { name: tx(MSG[key]), ...make() });
    }
  }, h('b', null, t(key)), h('div', { class: 'small mute' }, t(key + 'D')));
  const m = h('div', { class: 'modal', 'data-esc': '1', onclick: e => { if (e.target === m) close(); } }, h('div', { class: 'box', style: 'width:min(520px,92vw)' },
    h('h2', null, t('rMenuTitle')),
    h('div', { class: 'body flist' }, h('div', { class: 'row' }, h('span', { class: 'small mute' }, t('rMenuMachine')), sel), RECIPE_TEMPLATES.map(choice)),
    h('div', { class: 'foot' }, h('button', { onclick: close }, t('newCancel')))));
  document.body.append(m);
}
function newRecipe(groupArg, body) {
  if (groupArg !== undefined) {
    let f = S.files.find(x => x.kind === 'recipe' && !x.captured && x.data.group === groupArg);
    if (!f) { f = { path: `recipes/${safeName(groupArg)}.json`, kind: 'recipe', data: { group: groupArg, recipes: [] }, dirty: true, orig: null }; S.files.push(f); }
    f.data.recipes.push(body); f.dirty = true; S.sel = { fi: S.files.indexOf(f), i: f.data.recipes.length - 1 }; renderAll(); return;
  }
  let f = curFile();
  if (!f || f.kind !== 'recipe') {
    const st = f && f.kind === 'structure' ? curObj() : allStructures()[0];
    const group = st ? machineGroupsOf(st)[0] : DEFAULT_GROUP;
    f = S.files.find(x => x.kind === 'recipe' && !x.captured && x.data.group === group);
    if (!f) { f = { path: `recipes/${safeName(group)}.json`, kind: 'recipe', data: { group, recipes: [] }, dirty: true, orig: null }; S.files.push(f); }
  }
  f.data.recipes.push({ name: 'New Recipe', duration: 100, inputs: [{ item: '', amount: 1 }], outputs: [{ item: '', amount: 1 }] });
  f.dirty = true; S.sel = { fi: S.files.indexOf(f), i: f.data.recipes.length - 1 }; renderAll();
}

