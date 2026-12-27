// Editor tests run by run.js inside the page. Each test starts from the sample.
const TESTS = [];
const test = (name, fn) => TESTS.push([name, fn]);
const eq = (a, b, what = '') => { const x = JSON.stringify(a), y = JSON.stringify(b); if (x !== y) throw new Error(`${what} expected ${y} got ${x}`); };
const ok = (c, what = 'assertion') => { if (!c) throw new Error(what); };
const tick = (ms = 0) => new Promise(r => setTimeout(r, ms));
const fileAt = p => S.files.find(f => f.path === p);
const sel = (path, i = 0) => { S.sel = { fi: S.files.indexOf(fileAt(path)), i }; renderAll(); };

// ---- 1. expression names match the Mod
test('expr: redstone_input and aliases are known', () => {
  for (const n of ['redstone_input', 'batch_size', 'speed_multiplier', 'energy_multiplier', 'current_batch', 'seed', 'moon'])
    eq(checkExpr(n).level, 'ok', n);
});
// The Mod's literal names (GAME_EXPR_NAMES, read from the Java source by run.js) against the editor's tables and the docs.
const RESOURCE_FAMILY = /^(total_)?(item|fluid|gas|energy|mana|essentia|vis)(_(?!multi)|$)/;
const exprNames = () => GAME_EXPR_NAMES.filter(n => !RESOURCE_FAMILY.test(n));
const mentions = (text, n) => new RegExp(`(^|[^a-z_])${n}([^a-z_(]|$)`).test(text);
test('expr names: the known variables are exactly the Mod\'s names', () => {
  const ours = [...VARS].filter(n => !RESOURCE_FAMILY.test(n)).sort();
  eq(ours, [...exprNames()].sort());
});
test('expr names: every Mod name is in the dictionary', () => {
  const text = DICT.flatMap(g => g.items.map(([n, d]) => JSON.stringify([n, d]))).join('\n');
  eq(exprNames().filter(n => !mentions(text, n)), []);
});
test('expr names: every Mod name is in the expression reference (en and jp)', () => {
  for (const lang of ['en', 'jp']) eq(exprNames().filter(n => !mentions(DOC_EXPR_TEXT[lang], n)), [], lang);
});
test('expr: only item_f is a function, fluid_f and gas_f are not', () => {
  eq(checkExpr("item_f('minecraft:stone')").level, 'ok', 'item_f');
  eq(checkExpr("fluid_f('water')").level, 'warn', 'fluid_f()');
  eq(checkExpr("gas_f('oxygen')").level, 'warn', 'gas_f()');
  eq(checkExpr('fluid_f').level, 'ok', 'fluid_f variable');
});

// ---- 2. links follow a group change
test('links: typing a structure recipeGroup shows the recipe links of that group', async () => {
  sel('structures/pressurized_crusher.json');
  const inp = [...document.querySelectorAll('#editor input')].find(i => i.placeholder === t('commaSep'));
  inp.value = 'HeatedSmelter'; inp.dispatchEvent(new Event('input')); await tick();
  const txt = [...document.querySelectorAll('#editor .reclinks button')].map(b => b.textContent).join('|');
  ok(/HeatedSmelter/.test(txt), 'reclinks: ' + txt);
});
test('links: choosing a recipe group shows the machines that run it', async () => {
  sel('recipes/pressurized_crusher.json');
  const s = document.querySelector('#editor .groupsel:not(.filegroup)');
  s.value = 'HeatedSmelter'; s.dispatchEvent(new Event('change')); await tick();
  const txt = [...document.querySelectorAll('#editor .gomachine')].map(b => b.textContent).join('|');
  ok(/Heated Smelter/.test(txt), 'gomachine: ' + txt);
});

// ---- 3. a group written on each recipe (PK6)
const PK6 = [{ registryName: 'pk_a', group: 'HeatedSmelter', duration: 20, inputs: [{ item: 'minecraft:sand', amount: 1 }], outputs: [{ item: 'minecraft:glass', amount: 1 }] },
  { registryName: 'pk_b', group: 'PressurizedCrusher', duration: 20, inputs: [{ item: 'minecraft:stone', amount: 1 }], outputs: [{ item: 'minecraft:gravel', amount: 1 }] }];
test('pk6: an array file keeps each recipe group and saves as an array', () => {
  addFile('recipes/pk6.json', JSON.parse(JSON.stringify(PK6)));
  const f = fileAt('recipes/pk6.json');
  eq(f.data.recipes.map(r => recipeGroupOf(f, r)), ['HeatedSmelter', 'PressurizedCrusher']);
  eq(JSON.parse(fileText(f)), PK6, 'saved');
});
test('pk6: a file of one recipe object is read and saved as that object', () => {
  addFile('recipes/one.json', JSON.parse(JSON.stringify(PK6[0])));
  const f = fileAt('recipes/one.json');
  eq(f.data.recipes.length, 1, 'recipes');
  eq(recipeGroupOf(f, f.data.recipes[0]), 'HeatedSmelter');
  eq(JSON.parse(fileText(f)), PK6[0], 'saved');
});
test('pk6: the recipe form links to the machine of its own group', async () => {
  addFile('recipes/pk6.json', JSON.parse(JSON.stringify(PK6)));
  sel('recipes/pk6.json', 1);
  const txt = [...document.querySelectorAll('#editor .gomachine')].map(b => b.textContent).join('|');
  ok(/Pressurized Crusher/.test(txt), 'gomachine: ' + txt);
  eq(document.querySelector('#editor .groupsel:not(.filegroup)').value, 'PressurizedCrusher', 'select');
});
test('pk6: choosing a group sets the recipe own group, not the file', async () => {
  addFile('recipes/pk6.json', JSON.parse(JSON.stringify(PK6)));
  sel('recipes/pk6.json', 1);
  const s = document.querySelector('#editor .groupsel:not(.filegroup)');
  s.value = 'HeatedSmelter'; s.dispatchEvent(new Event('change')); await tick();
  const f = fileAt('recipes/pk6.json');
  eq(f.data.recipes.map(r => r.group), ['HeatedSmelter', 'HeatedSmelter']);
  ok(!f.data.group, 'file group stays empty');
});
test('pk6: a machine links to recipes that name its group one by one', () => {
  S.files = S.files.filter(f => f.kind !== 'recipe');
  addFile('recipes/pk6.json', JSON.parse(JSON.stringify(PK6)));
  sel('structures/heated_smelter.json');
  const txt = [...document.querySelectorAll('#editor .reclinks button')].map(b => b.textContent).join('|');
  ok(/HeatedSmelter/.test(txt), 'reclinks: ' + txt);
  ok(!globalIssues().some(x => x.msg === t('gNoRecipes', 'HeatedSmelter')), 'no gNoRecipes');
});

// ---- 4. repeat range (D1, S12)
const repeatProbs = rep => { const st = { name: 'x', layers: [{ rows: ['A'], repeat: rep }, { rows: ['Q'] }] }; return repeatProblems(st).map(([, k]) => k); };
test('repeat: min 0 and a max past 256 are fine', () => { eq(repeatProbs({ min: 0, max: 1000 }), []); eq(repeatProbs({ min: 300 }), []); });
test('repeat: min over max and a negative min are refused', () => { eq(repeatProbs({ min: 3, max: 2 }), ['pRepeatRange']); eq(repeatProbs({ min: -1, max: 2 }), ['pRepeatRange']); });
test('repeat: a single repeat past 1,024 counts warns, and never as the same shape', () => {
  const notes = max => repeatNotes({ name: 'x', layers: [{ rows: ['A'], repeat: { min: 1, max } }, { rows: ['Q'] }] });
  eq(notes(1024), []); eq(notes(1025), [['pRepeatMany', 1025]]);
});
test('repeat: the boxes have no upper bound and say what is wrong in the editor language', async () => {
  sel('structures/heated_smelter.json'); S.layer = 0; renderAll();
  const boxes = [...document.querySelectorAll('#editor input[placeholder=min], #editor input[placeholder=max]')];
  eq(boxes.length, 2, 'boxes'); ok(boxes.every(b => !b.hasAttribute('max')), 'no max attribute');
  boxes[0].value = '5'; boxes[0].dispatchEvent(new Event('change')); await tick();
  const b2 = document.querySelector('#editor input[placeholder=max]'); b2.value = '2'; b2.dispatchEvent(new Event('change')); await tick();
  const msg = document.querySelector('#editor .reperr');
  ok(msg && msg.textContent === t('repeatBad'), 'inline message: ' + (msg && msg.textContent));
  LANG = 'ja'; renderAll(); const ja = document.querySelector('#editor .reperr').textContent; LANG = 'en';
  ok(/[ぁ-ん]/.test(ja), 'japanese: ' + ja);
});

// ---- 5. the JSON tab edits in place
const pvType = async text => { const ta = document.querySelector('#pv-ed'); ta.value = text; ta.dispatchEvent(new Event('input')); await tick(450); };
test('pv edit: a valid object replaces the selected one', async () => {
  sel('structures/heated_smelter.json');
  document.querySelector('#b-edit').click(); await tick();
  const ta = document.querySelector('#pv-ed'); ok(ta && !ta.hidden, 'textarea shown');
  const o = JSON.parse(ta.value); o.displayName = 'Edited Smelter';
  await pvType(JSON.stringify(o, null, 2));
  eq(curObj().displayName, 'Edited Smelter', 'applied'); ok(curFile().dirty, 'dirty');
  ok(/Edited Smelter/.test(document.querySelector('#tree').textContent), 'tree');
  S.pvEdit = false;
});
test('pv edit: invalid JSON is not applied and says where', async () => {
  sel('structures/heated_smelter.json');
  document.querySelector('#b-edit').click(); await tick();
  const before = JSON.stringify(curObj());
  await pvType('{ "name": "X", }');
  eq(JSON.stringify(curObj()), before, 'unchanged');
  const m = document.querySelector('#pv-msg'); ok(m && m.classList.contains('bad') && /\d/.test(m.textContent), 'msg: ' + (m && m.textContent));
  await pvType('[1, 2]');
  eq(JSON.stringify(curObj()), before, 'array refused');
  S.pvEdit = false;
});
test('pv edit: the whole file can be edited too', async () => {
  sel('recipes/pressurized_crusher.json');
  document.querySelector('input[name=pvmode][value=file]').click(); await tick();
  document.querySelector('#b-edit').click(); await tick();
  const j = JSON.parse(document.querySelector('#pv-ed').value); j.group = 'HeatedSmelter';
  await pvType(JSON.stringify(j));
  eq(fileAt('recipes/pressurized_crusher.json').data.group, 'HeatedSmelter');
  document.querySelector('input[name=pvmode][value=obj]').click(); S.pvEdit = false;
});

// ---- 6. files the game writes reach the open editor
// A fake folder handle: { 'recipes/a.json': text, ... } with the calls readFolder and syncFromDisk use.
function fakeDir(files, prefix = '') {
  const kids = () => { const m = new Map(); for (const p of Object.keys(files)) if (p.startsWith(prefix)) { const rest = p.slice(prefix.length), k = rest.indexOf('/'); m.set(k < 0 ? rest : rest.slice(0, k), k < 0 ? 'file' : 'directory'); } return m; };
  const fileH = p => ({ kind: 'file', name: p.split('/').pop(), getFile: async () => { if (!(p in files)) throw new Error('gone'); return { text: async () => files[p], lastModified: (fakeDir.mt[p] || 1) }; } });
  return { kind: 'directory', name: prefix.split('/').at(-2) || 'diymultiblock',
    async *entries() { for (const [n, k] of kids()) yield [n, k === 'file' ? fileH(prefix + n) : fakeDir(files, prefix + n + '/')]; },
    async getDirectoryHandle(n) { if (kids().get(n) !== 'directory') throw new Error('none'); return fakeDir(files, prefix + n + '/'); },
    async getFileHandle(n) { if (kids().get(n) !== 'file') throw new Error('none'); return fileH(prefix + n); } };
}
fakeDir.mt = {};
const DISK = () => ({ 'recipes/a.json': JSON.stringify({ group: 'HeatedSmelter', recipes: [{ registryName: 'a1', duration: 10 }] }, null, 2) + '\n',
  'structures/m.json': JSON.stringify({ name: 'HeatedSmelter', displayName: 'Disk Smelter', recipeGroup: ['HeatedSmelter'], layers: [['Q']], mappings: {} }, null, 2) + '\n' });
async function openFake(files) { S.files.forEach(f => (f.dirty = false)); await readFolder(fakeDir(files)); }
test('sync: a file the game rewrites is read again while it has no edits', async () => {
  const disk = DISK(); await openFake(disk);
  sel('recipes/a.json');
  disk['recipes/a.json'] = JSON.stringify({ group: 'HeatedSmelter', recipes: [{ registryName: 'a1', duration: 99 }] }); fakeDir.mt['recipes/a.json'] = 5;
  await syncFromDisk();
  eq(curObj().duration, 99, 'reloaded'); ok(!curFile().dirty, 'clean');
});
test('sync: a captured file that appears is added', async () => {
  const disk = DISK(); await openFake(disk);
  disk['recipes/captured/HeatedSmelter.json'] = JSON.stringify({ group: 'HeatedSmelter', recipes: [{ registryName: 'cap1', duration: 5 }] });
  await syncFromDisk();
  ok(fileAt('recipes/captured/HeatedSmelter.json'), 'added'); ok(fileAt('recipes/captured/HeatedSmelter.json').captured, 'captured');
});
test('sync: a file with edits is left alone and named', async () => {
  const disk = DISK(); await openFake(disk);
  sel('recipes/a.json'); curObj().duration = 42; curFile().dirty = true;
  disk['recipes/a.json'] = JSON.stringify({ group: 'HeatedSmelter', recipes: [{ registryName: 'a1', duration: 7 }] }); fakeDir.mt['recipes/a.json'] = 9;
  await syncFromDisk();
  eq(curObj().duration, 42, 'kept');
  ok(/recipes\/a\.json/.test(document.querySelector('#toast').textContent), 'toast: ' + document.querySelector('#toast').textContent);
});

test('sync: a change in another file keeps the open form', async () => {
  const disk = DISK(); await openFake(disk);
  sel('structures/m.json'); const form = document.querySelector('#editor section');
  disk['recipes/a.json'] = JSON.stringify({ group: 'HeatedSmelter', recipes: [{ registryName: 'a1', duration: 3 }] }); fakeDir.mt['recipes/a.json'] = 11;
  await syncFromDisk();
  ok(document.querySelector('#editor section') === form, 'form kept'); eq(curObj().displayName, 'Disk Smelter');
});

// ---- 7. move a recipe to another file
test('move: a recipe keeps the group it ran on in a file of another group', () => {
  const src = fileAt('recipes/pressurized_crusher.json'), dst = fileAt('recipes/heated_smelter.json');
  const r = src.data.recipes[0];
  moveRecipe(src, r, dst);
  ok(!src.data.recipes.includes(r) && dst.data.recipes.includes(r), 'moved');
  eq(r.group, 'PressurizedCrusher', 'own group'); ok(src.dirty && dst.dirty, 'dirty'); ok(curObj() === r, 'opened');
});
test('move: into a file of the same group no own group is written', () => {
  addFile('recipes/more_crusher.json', { group: 'PressurizedCrusher', recipes: [] });
  const src = fileAt('recipes/pressurized_crusher.json'), r = src.data.recipes[0];
  moveRecipe(src, r, fileAt('recipes/more_crusher.json'));
  ok(!('group' in r), 'no group');
});
test('move: a new file takes the recipe group as its header', () => {
  const src = fileAt('recipes/pressurized_crusher.json'), r = src.data.recipes[1];
  moveRecipe(src, r, 'recipes/sub/new_one.json');
  const f = fileAt('recipes/sub/new_one.json');
  ok(f && f.data.group === 'PressurizedCrusher' && f.data.recipes[0] === r && !('group' in r), 'new file');
});
test('move: the recipe form offers the move', () => {
  sel('recipes/pressurized_crusher.json');
  const s = document.querySelector('#editor select.moverecipe'); ok(s, 'select');
  ok([...s.options].some(o => o.value === 'recipes/heated_smelter.json'), 'target listed');
  ok(![...s.options].some(o => o.value === 'recipes/pressurized_crusher.json'), 'own file not listed');
});

// ---- 8. structure IO and the machines that use it
const useAltar = () => { const f = fileAt('recipes/heated_smelter.json'); f.data.recipes[1].inputs.push({ type: 'structure', pattern: 'altar_core', symbol: 'Q' }); return f; };
test('pattern jump: the structure IO card of a recipe opens its pattern', async () => {
  useAltar(); sel('recipes/heated_smelter.json', 1);
  const b = document.querySelector('#editor .gopattern'); ok(b, 'button');
  b.click(); await tick();
  eq(curObj().name, 'altar_core');
});
test('pattern jump: a pattern lists the machines and recipes that use it', async () => {
  useAltar(); sel('structure_io/altar_core.json', 0);
  const txt = [...document.querySelectorAll('#editor .gomachine')].map(b => b.textContent).join('|');
  ok(/Heated Smelter/.test(txt), 'machine: ' + txt);
  document.querySelector('#editor .gomachine').click(); await tick();
  eq(curObj().name, 'HeatedSmelter');
});

// ---- 9. an empty port index reads "any"
test('index: an empty port index shows the any placeholder in Japanese', async () => {
  LANG = 'ja'; sel('structures/heated_smelter.json');
  const phs = [...document.querySelectorAll('#editor input')].filter(i => /index|ポート|番号/.test((i.closest('[title]') || {}).title || '') || i.placeholder === '指定なし').map(i => i.placeholder);
  sel('recipes/heated_smelter.json', 1);
  const rph = [...document.querySelectorAll('#editor .ioc input')].map(i => i.placeholder).filter(p => p === '指定なし');
  LANG = 'en';
  ok(phs.length && phs.every(p => p === '指定なし'), 'structure: ' + phs.join(','));
  ok(rph.length && rph.every(p => p === '指定なし'), 'recipe: ' + rph.join(','));
});

// ---- 10. materials follow the 3D repeat count
test('mats: the materials count the layer as many times as 3D shows it, as it is typed', async () => {
  sel('structures/heated_smelter.json'); const st = curObj();
  st.layers[1].repeat = { min: 1, max: 5 }; S.sliceView = undefined; renderAll();
  const total = () => { const sum = materialList(st, 1).reduce((a, e) => a + e.count, 0); ok(document.querySelector('#editor [data-sec="materials"]').textContent.includes(t('matsTotal', sum)), 'card shows ' + sum); return sum; };
  const t1 = total();
  const box = [...document.querySelectorAll('#editor input[type=number]')].find(i => i.max === '5' && i.min === '1');
  box.value = '3'; box.dispatchEvent(new Event('input')); await tick();
  eq(total(), t1 + 2 * 8, 'two more middle layers of 8 blocks');
});

// ---- 11. potion effect defaults
test('potion: an instant effect gets 1 tick and a brewed one its vanilla length', () => {
  const op = id => NBT_KIND.potions.op(id);
  eq(op('6'), { Id: 6, Amplifier: 0, Duration: 1 }, 'instant health');
  eq(op(23).Duration, 1, 'saturation');
  eq(op(19).Duration, 900, 'poison'); eq(op(2).Duration, 1800, 'slowness'); eq(op(1).Duration, 3600, 'speed');
  eq(op(3).Duration, 3600, 'haste, not brewable');
});

// ---- 2026-12-09 E1: a structure without recipeGroup runs the "default" group, as the game reads it
const NOGROUP = [{ registryName: 'ng_a', duration: 20, inputs: [{ item: 'minecraft:sand', amount: 1 }], outputs: [{ item: 'minecraft:glass', amount: 1 }] }];
const dropGroup = path => { const st = fileAt(path).data[0]; delete st.recipeGroup; return st; };
test('e1: a recipe with no group anywhere is in the default group', () => {
  addFile('recipes/nogroup.json', JSON.parse(JSON.stringify(NOGROUP)));
  const f = fileAt('recipes/nogroup.json');
  eq(recipeGroupOf(f, f.data.recipes[0]), 'default');
});
test('e1: a structure without recipeGroup links to the default recipes, not to its name', () => {
  const st = dropGroup('structures/pressurized_crusher.json');
  addFile('recipes/nogroup.json', JSON.parse(JSON.stringify(NOGROUP)));
  sel('structures/pressurized_crusher.json');
  const txt = [...document.querySelectorAll('#editor .reclinks button')].map(b => b.textContent).join('|');
  ok(/default/.test(txt), 'reclinks: ' + txt);
  ok(!/PressurizedCrusher/.test(txt), 'reclinks by name: ' + txt);
  ok(structureSteps(st).find(x => x.title === t('gRecipe')).ok, 'gRecipe done');
});
test('e1: a default recipe runs on the machine without recipeGroup', () => {
  const st = dropGroup('structures/pressurized_crusher.json');
  ok(structuresForGroup('default').includes(st), 'structuresForGroup');
  ok(!structuresForGroup('PressurizedCrusher').includes(st), 'not by name');
});

// ---- 2026-12-09 E5: the group box says where the group comes from
test('e5: a recipe without its own group shows the file group as the default', () => {
  sel('recipes/pressurized_crusher.json');
  eq(document.querySelector('#editor .groupsrc').textContent, t('groupFromFile', 'PressurizedCrusher'));
});
test('e5: a file without a group shows default as the default', () => {
  addFile('recipes/nogroup.json', JSON.parse(JSON.stringify(NOGROUP)));
  sel('recipes/nogroup.json');
  eq(document.querySelector('#editor .groupsrc').textContent, t('groupFromFile', 'default'));
});
test('e5: a recipe with its own group is marked as this recipe only', () => {
  addFile('recipes/pk6.json', JSON.parse(JSON.stringify(PK6)));
  sel('recipes/pk6.json', 1);
  eq(document.querySelector('#editor .groupsrc').textContent, t('groupOwn'));
  ok(document.querySelector('#editor .groupsrc').classList.contains('badge'), 'badge');
});

// ---- 2026-12-09 E6: potion durations in seconds too
test('e6: ticks read as seconds to one decimal place', () => {
  eq(ticksToSeconds(3600), '180'); eq(ticksToSeconds(30), '1.5'); eq(ticksToSeconds(25), '1.3'); eq(ticksToSeconds(1), '0.1');
  eq(ticksToSeconds('>=600'), '>=30'); eq(ticksToSeconds('+20'), '+1');
  eq(ticksToSeconds('x'), null);
});
test('e6: a potion effect line names the duration in seconds', () => {
  const names = nbtOpNames({ path: 'CustomPotionEffects', ops: [{ Id: 1, Amplifier: 0, Duration: 30 }] }).join(' ');
  ok(names.includes(t('potionDuration', 30, '1.5')), names);
});

// ---- 2026-12-09 c: a structure's icon
const iconBox = () => document.querySelector('#editor [data-sec="basics"] input[data-key="icon"]');
test('icon: a structure icon read from the file shows in the basics', () => {
  sel('structures/pressurized_crusher.json'); curObj().icon = 'minecraft:furnace'; renderAll();
  eq(iconBox().value, 'minecraft:furnace');
});
test('icon: typing an item sets the icon and it is saved', async () => {
  sel('structures/pressurized_crusher.json');
  const b = iconBox(); b.value = 'minecraft:piston:0'; b.dispatchEvent(new Event('input')); await tick();
  eq(JSON.parse(fileText(fileAt('structures/pressurized_crusher.json')))[0].icon, 'minecraft:piston:0');
});
test('icon: emptying the box removes the key', async () => {
  sel('structures/pressurized_crusher.json'); curObj().icon = 'minecraft:furnace'; renderAll();
  const b = iconBox(); b.value = ''; b.dispatchEvent(new Event('input')); await tick();
  ok(!('icon' in JSON.parse(fileText(fileAt('structures/pressurized_crusher.json')))[0]), 'icon removed');
});
test('icon: the box names the item as the other item boxes do', () => {
  sel('structures/pressurized_crusher.json');
  ok(iconBox().closest('.row').querySelector('.idhint'), 'idhint beside the box');
});

// ---- 2026-12-09 b: "New" from the bundled example machines
const sortKeys = v => Array.isArray(v) ? v.map(sortKeys) : v && typeof v === 'object' ? Object.fromEntries(Object.keys(v).sort().map(k => [k, sortKeys(v[k])])) : v;
const tpl = key => TEMPLATES.find(x => x.key === key);
const newFiles = before => S.files.filter(f => !before.includes(f));
test('templates: the samples are the files the game writes, every one of them', () => {
  const ours = Object.fromEntries(TEMPLATES.map(x => [x.key, { structures: x.structures, recipes: x.recipes, patterns: x.patterns }]));
  eq(sortKeys(ours), sortKeys(GAME_DEFAULTS));
});
test('templates: a sample copies the structure and all its recipes under fresh names', () => {
  const before = [...S.files]; newFromTemplate(tpl('dye_mixer'));
  const [sf, rf] = newFiles(before);
  eq(sf.data[0].name, 'MyDyeMixer', 'name'); eq(sf.data[0].recipeGroup, ['MyDyeMixer'], 'group');
  eq(rf.data.group, 'MyDyeMixer', 'recipe file group');
  eq(rf.data.recipes.length, tpl('dye_mixer').recipes.recipes.length, 'all recipes');
  ok(rf.data.recipes.every(r => r.registryName.startsWith('my_')), 'fresh registry names');
});
test('templates: the _comment on an example is not copied', () => {
  ok(tpl('dye_mixer').structures[0]._comment && tpl('dye_mixer').recipes._comment, 'the sample carries the note');
  const before = [...S.files]; newFromTemplate(tpl('dye_mixer'));
  const [sf, rf] = newFiles(before);
  ok(!('_comment' in sf.data[0]), 'structure'); ok(!('_comment' in rf.data), 'recipe file');
});
test('templates: a second copy of a sample gets another name', () => {
  newFromTemplate(tpl('dye_mixer')); const before = [...S.files]; newFromTemplate(tpl('dye_mixer'));
  eq(newFiles(before)[0].data[0].name, 'MyDyeMixer2');
});
test('templates: parents follow the fresh registry names', () => {
  const before = [...S.files]; newFromTemplate(tpl('assembler'));
  const rs = newFiles(before)[1].data.recipes, regs = new Set(rs.map(r => r.registryName));
  const parents = rs.filter(r => r.parent).map(r => r.parent);
  ok(parents.length, 'the assembler has children'); ok(parents.every(p => regs.has(p)), 'parents: ' + parents);
});
test('templates: structure IO names follow the fresh pattern names, inline patterns stay', () => {
  const before = [...S.files]; newFromTemplate(tpl('spatial_shifter'));
  const [, rf, pf] = newFiles(before);
  const names = new Set(pf.data.map(p => p.name)), used = [];
  const walk = o => { if (Array.isArray(o)) o.forEach(walk); else if (o && typeof o === 'object') for (const [k, v] of Object.entries(o)) { if (k === 'pattern' && typeof v === 'string') used.push(v); walk(v); } };
  walk(rf.data.recipes);
  ok(used.length && used.every(n => names.has(n) && S.patterns.has(n)), 'patterns: ' + used);
  const before2 = [...S.files]; newFromTemplate(tpl('pressurized_crusher'));
  eq(JSON.stringify(newFiles(before2)[1].data.recipes).includes('"pattern":['), JSON.stringify(tpl('pressurized_crusher').recipes).includes('"pattern":['), 'inline pattern kept');
});
test('templates: the new menu offers the empty machine and every sample', () => {
  openNewMenu(); const m = document.querySelector('.modal');
  try { eq(m.querySelectorAll('.fh').length, TEMPLATES.length + 1); ok(!/tpl_/.test(m.textContent), 'no raw keys'); } finally { m.remove(); }
});

// ---- forEach: the page expands lists and, with a registry, ore patterns; the game does the rest
const feNames = p => p.rows.filter(x => !x.skipped.length).map(x => x.name);
test('forEach: two lists make every combination named in the order written', () => {
  const p = forEachPreview({ forEach: { m: ['Iron', 'Gold'], t: [1, 2] }, except: ['Gold'] }, 'r', null);
  eq(feNames(p), ['r_Iron_1', 'r_Iron_2']); eq(p.errors, []);
});
test('forEach: an ore pattern waits for the game without a registry and expands with one', () => {
  const r = { forEach: { m: { material: 'ingot*' } }, inputs: [{ ore: 'plate{m}' }] };
  const p = forEachPreview(r, 'press', null);
  eq(p.inGame, ['m']); eq(p.rows.length, 1); ok(p.rows[0].pending, 'pending');
  const q = forEachPreview(r, 'press', new Set(['ingotIron', 'ingotGold', 'plateGold']));
  eq(feNames(q), ['press_Gold']); eq(q.rows.find(x => x.name === 'press_Iron').skipped, ['plateIron']);
});
test('forEach: overrides name the keys they replace and an unknown for value is an error', () => {
  const p = forEachPreview({ forEach: { m: ['A', 'B'] }, overrides: [{ for: ['B', 'C'], duration: 400 }] }, 'r', null);
  eq(p.rows.map(x => x.over), [[], ['duration']]); eq(p.errors.map(([k]) => k), ['overrides[0].for']);
});
test('forEach: an override for a material the registry lacks is no error', () => {
  const p = forEachPreview({ forEach: { m: { material: 'ingot*' } }, overrides: [{ for: ['Platinum'], x: 1 }] }, 'r', new Set(['ingotIron']));
  eq(p.errors, []); eq(feNames(p), ['r_Iron']);
});
test('forEach: a reference to no variable is an error at its key; NBT braces are not', () => {
  const p = forEachPreview({ forEach: { m: ['A'] }, inputs: [{ ore: 'x{n}', nbt: '{a:1}' }] }, 'r', null);
  eq(p.errors.map(([k]) => k), ['inputs[0].ore']); eq(p.rows, []);
});
test('forEach: a child expands with the forEach of its abstract parent under its own name', async () => {
  sel('recipes/pressurized_crusher.json');
  const rs = curFile().data.recipes;
  rs.push({ registryName: 'fe_base', abstract: true, forEach: { m: ['Iron', 'Gold'] } }, { registryName: 'fe_child', parent: 'fe_base', duration: 10 });
  sel('recipes/pressurized_crusher.json', rs.length - 1);
  const txt = $('#editor .felist').textContent;
  ok(/fe_child_Iron/.test(txt) && /fe_child_Gold/.test(txt), txt);
});
test('forEach: editing the variables updates the list below', async () => {
  sel('recipes/pressurized_crusher.json');
  const ta = [...document.querySelectorAll('#editor [data-sec="forEach"] textarea')][0];
  ta.value = '{ "m": ["Tin"] }'; ta.dispatchEvent(new Event('input')); await tick();
  ok(curObj().forEach, 'saved'); ok(/_Tin/.test($('#editor .felist').textContent), $('#editor .felist').textContent);
  ta.value = ''; ta.dispatchEvent(new Event('input')); await tick();
  ok(!('forEach' in curObj()), 'empty removes the key');
});

// ---- F10: an expression field takes the variables forEach defines, as {m}
test('forEach expr: a variable of the forEach is no unknown name, one it does not define is', () => {
  const vars = new Set(['t']);
  eq(checkExpr('{t} * 20', undefined, vars).level, 'ok', 'defined');
  const bad = checkExpr('{n} * 20', undefined, vars);
  eq(bad.level, 'warn', 'undefined'); ok(/\bn\b/.test(bad.msg), bad.msg);
  eq(checkExpr('{t} * 20').level, 'warn', 'no forEach');
});
test('forEach expr: the duration field of a forEach recipe warns on neither its own variable nor, outside forEach, on {t} only', () => {
  sel('recipes/pressurized_crusher.json');
  const rs = curFile().data.recipes;
  rs.push({ registryName: 'fe_in', forEach: { t: [1, 2] }, duration: '{t} * 20' }, { registryName: 'fe_out', duration: '{t} * 20' }, { registryName: 'fe_other', forEach: { t: [1] }, duration: '{n} * 20' });
  const level = i => { sel('recipes/pressurized_crusher.json', i); return $('#editor .exprwrap .st').className; };
  const n = rs.length;
  ok(/\bok\b/.test(level(n - 3)), 'inside forEach');
  ok(/\bwarn\b/.test(level(n - 2)), 'outside forEach');
  ok(/\bwarn\b/.test(level(n - 1)), 'a name forEach does not define');
});

// ---- orbit: the 3D view turns freely (prompt_editor_orbit_2026-12-09)
const cube = rows3 => ({ name: 'T', layers: rows3.map(r => ({ rows: r })), mappings: { A: 'minecraft:stone' } });
const near = (a, b, what = '') => { if (Math.abs(a - b) > 1e-6) throw new Error(`${what} expected ${b} got ${a}`); };
const dot3 = (a, b) => a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
const cellAt = (scene, x, y, z) => scene.cells.find(c => c.x === x && c.y === y && c.z === z && !c.side);
test('orbit: the home view is the old isometric one (x right-down, z left-down)', () => {
  const b = orbitBasis(VIEW_HOME);
  for (const v of [b.right, b.down, b.toward]) near(dot3(v, v), 1, 'unit');
  near(dot3(b.right, b.down), 0, 'r.d'); near(dot3(b.right, b.toward), 0, 'r.t'); near(dot3(b.down, b.toward), 0, 'd.t');
  ok(b.right[0] > 0 && b.right[2] < 0, 'x goes right, z goes left');
  near(b.down[0] / b.right[0], 1 / Math.sqrt(3), 'slope');
  ok(b.toward[1] > 0, 'seen from above');
});
test('orbit: pitch goes from straight up to straight down', () => {
  eq(clampPitch(5), Math.PI / 2); eq(clampPitch(-5), -Math.PI / 2); eq(clampPitch(-1), -1); eq(clampPitch(0.4), 0.4);
});
test('orbit: a face against another block is not drawn', () => {
  const sc = orbitScene(cube([['AA']]), {});
  eq(sc.cells.map(c => c.exposed.length), [5, 5]);
  const top = orbitScene(cube([['A'], ['A']]), {});
  const upper = cellAt(top, 0, 1, 0), lower = cellAt(top, 0, 0, 0);
  ok(!upper.exposed.includes(1), 'upper bottom'); ok(!lower.exposed.includes(0), 'lower top');
});
test('orbit: a block shut in on all six sides is dropped', () => {
  const full = ['AAA', 'AAA', 'AAA'];
  const sc = orbitScene(cube([full, full, full]), {});
  ok(!cellAt(sc, 1, 1, 1), 'centre kept'); eq(sc.cells.length, 26);
});
test('orbit: only the faces turned to the camera are drawn', () => {
  const sc = orbitScene(cube([['A']]), {});
  eq(orbitOrder(sc, orbitBasis(VIEW_HOME))[0].faces.slice().sort(), [0, 2, 4]);
  eq(orbitOrder(sc, orbitBasis({ ...VIEW_HOME, pitch: -0.2 }))[0].faces.slice().sort(), [1, 2, 4]);
  eq(orbitOrder(sc, orbitBasis({ ...VIEW_HOME, yaw: VIEW_HOME.yaw + Math.PI }))[0].faces.slice().sort(), [0, 3, 5]);
});
test('orbit: a nearer block is drawn after one it covers, at any angle', () => {
  // A high block far away and a low block near: sorting layer by layer gets this wrong.
  const st = { name: 'T', layers: [{ rows: ['A    '] }, { rows: ['     ', '     ', '     ', '    A'] }], mappings: { A: 'minecraft:stone' } };
  const sc = orbitScene(st, {});
  for (let yaw = 0; yaw < 6.3; yaw += 0.35) for (const pitch of [-0.2, 0.2, 0.6, 1.2, 1.57]) {
    const b = orbitBasis({ yaw, pitch }), order = orbitOrder(sc, b).map(o => o.cell);
    const d = c => dot3([c.x + 0.5, c.y + 0.5, c.z + 0.5], b.toward);
    for (let k = 1; k < order.length; k++) ok(d(order[k - 1]) <= d(order[k]) + 1e-9, `order at ${yaw.toFixed(2)},${pitch}`);
  }
});
test('orbit: the highlighted layer keeps the faces against a dimmed one', () => {
  const sc = orbitScene({ name: 'T', layers: [{ rows: ['A'] }, { rows: ['A'] }], mappings: { A: 'x' } }, { hi: 1 });
  const lower = cellAt(sc, 0, 0, 0), upper = cellAt(sc, 0, 1, 0);
  ok(lower.exposed.includes(0), 'bright top against a dim block'); ok(!upper.exposed.includes(1), 'dim bottom against a bright block');
  eq([lower.alpha, upper.alpha], [1, 0.18]);
});
test('orbit: air (_) is drawn but hides nothing and is not clicked', () => {
  const sc = orbitScene({ name: 'T', layers: [{ rows: ['_'] }, { rows: ['A'] }], mappings: { A: 'x' } }, {});
  ok(cellAt(sc, 0, 1, 0).air, 'air cell'); ok(cellAt(sc, 0, 0, 0).exposed.includes(0), 'top shown under air');
});
test('orbit: the cut hides the layers above it', () => {
  const sc = orbitScene(cube([['A'], ['A'], ['A']]), { cut: 2 });
  eq(sc.cells.map(c => c.y), [0]); ok(sc.cells[0].exposed.includes(0), 'top opens');
});
test('orbit: a click finds the block under it at any angle, the nearest first', () => {
  const st = cube([['AA', 'AA'], ['AA', 'AA']]);
  const cv = document.createElement('canvas'); cv.width = 340; cv.height = 280;
  for (const view of [VIEW_HOME, { ...VIEW_HOME, yaw: 2.1, pitch: 0.9 }, { ...VIEW_HOME, pitch: 1.5707963, zoom: 2, px: 30, py: -10 }]) {
    const sc = orbitScene(st, {}); paintOrbit(cv, sc, view, false);
    const P = orbitProjector(cv, sc, view), b = orbitBasis(view);
    // The top of the top layer cell nearest the camera.
    const tops = sc.cells.filter(c => c.y === 1).sort((p, q) => dot3([q.x, 0, q.z], b.toward) - dot3([p.x, 0, p.z], b.toward));
    const c = tops[0], hit = isoHit(cv, P(c.x + 0.5, 2, c.z + 0.5));
    ok(hit, 'hit'); eq([hit.li, hit.x, hit.z], [0, c.x, c.z], 'cell');
  }
});
test('orbit: dragging turns the view and does not paint; a click still paints', async () => {
  sel('structures/pressurized_crusher.json');
  const before = JSON.stringify(curObj().layers), yaw = orbitView().yaw;
  const cv = $('#editor canvas.iso'), r = cv.getBoundingClientRect();
  const fire = (type, x, y, o = {}) => cv.dispatchEvent(new PointerEvent(type, { clientX: r.left + x, clientY: r.top + y, bubbles: true, button: 0, buttons: type === 'pointerup' ? 0 : 1, pointerId: 1, ...o }));
  fire('pointerdown', 170, 140); fire('pointermove', 230, 160); fire('pointerup', 230, 160);
  eq(JSON.stringify(curObj().layers), before, 'not painted'); ok(orbitView().yaw !== yaw, 'turned');
  const sc = cv._scene, P = orbitProjector(cv, sc, orbitView());
  const c = sc.cells.find(x => x.y === sc.n - 1);
  const [px, py] = P(c.x + 0.5, sc.n, c.z + 0.5), k = cv.clientWidth / cv.width;
  S.brush = 'P';
  const cv2 = $('#editor canvas.iso'), r2 = cv2.getBoundingClientRect();
  const fire2 = (type, o = {}) => cv2.dispatchEvent(new PointerEvent(type, { clientX: r2.left + px * k, clientY: r2.top + py * k, bubbles: true, button: 0, buttons: 1, pointerId: 2, ...o }));
  fire2('pointerdown'); fire2('pointerup', { buttons: 0 });
  ok(JSON.stringify(curObj().layers) !== before, 'painted');
});
test('orbit: right drag moves and the wheel zooms', () => {
  sel('structures/pressurized_crusher.json');
  const cv = $('#editor canvas.iso'), r = cv.getBoundingClientRect(), v = orbitView();
  const fire = (type, x, y) => cv.dispatchEvent(new PointerEvent(type, { clientX: r.left + x, clientY: r.top + y, bubbles: true, button: 2, buttons: type === 'pointerup' ? 0 : 2, pointerId: 3 }));
  fire('pointerdown', 100, 100); fire('pointermove', 140, 120); fire('pointerup', 140, 120);
  ok(v.px > 0 && v.py > 0, 'moved ' + v.px + ',' + v.py); eq(v.yaw, VIEW_HOME.yaw, 'not turned');
  cv.dispatchEvent(new WheelEvent('wheel', { deltaY: -200, clientX: r.left + 170, clientY: r.top + 140, bubbles: true, cancelable: true }));
  ok(v.zoom > 1, 'zoomed in');
});
test('orbit: editing keeps the view, another structure starts from home', async () => {
  sel('structures/pressurized_crusher.json');
  const v = orbitView(); v.yaw = 1.234; v.zoom = 2;
  changed({ editor: true }); renderAll();
  eq([orbitView().yaw, orbitView().zoom], [1.234, 2], 'kept');
  sel('structures/heated_smelter.json');
  eq([orbitView().yaw, orbitView().zoom], [VIEW_HOME.yaw, 1], 'home');
});
test('orbit: the quarter-turn button is gone and Reset view brings the view home', () => {
  sel('structures/pressurized_crusher.json');
  const btns = [...document.querySelectorAll('#editor button')].map(b => b.textContent);
  ok(!btns.includes(t('rotate')), 'rotate button');
  orbitView().yaw = 2;
  [...document.querySelectorAll('#editor button')].find(b => b.textContent === t('resetView')).click();
  eq(orbitView().yaw, VIEW_HOME.yaw);
});

// ---- side structures (tierStructures) laid over the 3D view
const SAMPLE9 = () => [{ name: 'TierStructureDemo', layers: [{ name: 'top', rows: ['CCC', 'CCC', 'CCC'] }, { name: 'middle', rows: ['PPP', 'P P', 'PQP'] }, { name: 'bottom', rows: ['CCC', 'CCC', 'CCC'] }],
  mappings: { C: 'diymultiblock:casing_plain:*', P: 'diymultiblock:casing_plain:*' },
  tierStructures: [{ name: 'TierStructureDemoBooster', tier: 2, component: 'booster', offsets: [[2, 0, 0], [-2, 0, 0]] }] },
  { name: 'TierStructureDemoBooster', layers: [{ name: 'only', rows: ['G'] }], mappings: { G: 'minecraft:glowstone' } }];
test('side: sample 9 stands glowstone two to each side of the controller', () => {
  addFile('structures/s9.json', SAMPLE9());
  const st = fileAt('structures/s9.json').data[0];
  const cells = sideCells(st, {});
  eq(cells.map(c => [c.x, c.y, c.z, c.c]).sort(), [[-1, 1, 2, 'G'], [3, 1, 2, 'G']]);
});
test('side: O10 offsets count [right, up, back] and stand the anchor symbol on the spot, else the bottom-left-front corner', () => {
  const main = { name: 'M', layers: [{ rows: ['CCC', 'CCC', 'CCC'] }, { rows: ['CCC', 'C C', 'CQC'] }, { rows: ['CCC', 'CCC', 'CCC'] }], mappings: { C: 'x' },
    tierStructures: [{ name: 'T', offsets: [{ target: [3, 0, 0], anchor: 'M' }, [0, -1, 1]] }] };
  addFile('structures/m.json', [main, { name: 'T', layers: [{ rows: ['G'] }, { rows: ['M'] }, { rows: ['B'] }], mappings: { G: 'y', M: 'y', B: 'y' } }]);
  const cells = sideCells(fileAt('structures/m.json').data[0], {});
  // Q is at x 1, y 1, z 2 (z grows to the front). M right 3 of Q; then B one below and one back of Q.
  eq(cells.filter(c => c.at === '0:0').map(c => [c.x, c.y, c.z, c.c]), [[4, 2, 2, 'G'], [4, 1, 2, 'M'], [4, 0, 2, 'B']]);
  eq(cells.filter(c => c.at === '0:1').map(c => [c.x, c.y, c.z, c.c]), [[1, 2, 1, 'G'], [1, 1, 1, 'M'], [1, 0, 1, 'B']]);
});
test('side: O10 without an anchor the side structure Q stands on the spot and is not drawn', () => {
  const main = { name: 'M', layers: [{ rows: ['Q'] }], tierStructures: [{ name: 'K', offsets: [[0, 0, 2]] }] };
  addFile('structures/k.json', [main, { name: 'K', layers: [{ rows: ['GG'] }, { rows: ['BQ'] }], mappings: { G: 'y', B: 'y' } }]);
  const cells = sideCells(fileAt('structures/k.json').data[0], {});
  eq(cells.map(c => [c.x, c.y, c.z, c.c]), [[-1, 1, -2, 'G'], [0, 1, -2, 'G'], [-1, 0, -2, 'B']]);
});
test('side: a tier component shows the best tier up to its value, a count one fills spots in order', () => {
  const refs = tierRefs({ tierStructures: [{ name: 'a', tier: 2, component: 'k', offsets: [[1, 0, 0]] }, { name: 'b', tier: 3, component: 'k', offsets: [[2, 0, 0], [3, 0, 0]] },
    { name: 'c', mode: 'count', component: 'n', offsets: [[1, 0, 0], [2, 0, 0], [3, 0, 0]] }, { tier: 9, offsets: [[0, 0, 0]] }] });
  eq(refs.map(r => r.name), ['a', 'b', 'c'], 'nameless skipped');
  eq(sideMaxima(refs), { k: 3, n: 3 });
  eq(sidePlacements(refs, { k: 2, n: 2 }).map(p => [p.structure, p.pair.target]), [['a', [1, 0, 0]], ['c', [1, 0, 0]], ['c', [2, 0, 0]]]);
  eq(sidePlacements(refs, {}).map(p => p.structure), ['b', 'b', 'c', 'c', 'c'], 'max by default');
  eq(sidePlacements(refs, { k: 0, n: 0 }), [], 'zero shows none');
});
test('side: toProcessed and toAuthored undo each other in every facing', () => {
  const shape = [['abc', 'def'], ['ghi', 'jkl'], ['mno', 'pqr']];
  for (const f of [undefined, 'UP', 'DOWN']) for (let l = 0; l < 3; l++) for (let r = 0; r < 2; r++) {
    const p = shapeToProcessed(shape, f, 1, l, r);
    eq(shapeToAuthored(shape, f, ...p), [1, l, r], f + ' ' + l + ',' + r);
  }
});
test('side: the 3D card lists the offsets and a value box per component', () => {
  addFile('structures/s9.json', SAMPLE9());
  sel('structures/s9.json');
  const txt = $('#editor .sidelist').textContent;
  ok(/TierStructureDemoBooster/.test(txt) && /2 0 0/.test(txt) && /-2 0 0/.test(txt), txt);
  ok($('#editor .sideview input'), 'value box');
  ok($('#editor canvas.iso')._scene.cells.some(c => c.side), 'drawn');
});

test('side: editing the offsets moves the overlay at once', async () => {
  addFile('structures/s9.json', SAMPLE9());
  sel('structures/s9.json');
  const x = $('#editor .tsoff[data-off="0"] input[type=number]');
  x.value = '4'; x.dispatchEvent(new Event('input')); await tick();
  eq($('#editor canvas.iso')._scene.cells.filter(c => c.side).map(c => [c.x, c.y, c.z]).sort(), [[-1, 1, 2], [5, 1, 2]], 'right 4 of Q');
  ok(/4 0 0/.test($('#editor .sidelist').textContent), 'list');
});

// ---- fix-release 2026-12-10 DC9-9 / DC9-11: a group per recipe, in the three file shapes
const MIXED = () => ({ group: 'HeatedSmelter', recipes: [{ registryName: 'mx_a', duration: 20, inputs: [], outputs: [] },
  { registryName: 'mx_b', group: 'PressurizedCrusher', duration: 20, inputs: [], outputs: [] }] });
test('group: a header file shows the file group on one recipe and "this recipe only" on the other', () => {
  addFile('recipes/mixed.json', MIXED());
  sel('recipes/mixed.json', 0);
  ok(!$('#editor .groupsrc').classList.contains('badge'), 'from file');
  sel('recipes/mixed.json', 1);
  ok($('#editor .groupsrc').classList.contains('badge'), 'own');
  eq($('#editor .groupsel:not(.filegroup)').value, 'PressurizedCrusher');
});
test('group: in an array file a recipe without a group gets its own, and the file stays an array', async () => {
  addFile('recipes/arr.json', [{ registryName: 'ar_a', duration: 20, inputs: [], outputs: [] }, JSON.parse(JSON.stringify(PK6[1]))]);
  sel('recipes/arr.json', 0);
  ok(/default/.test($('#editor .groupsrc').textContent), 'shows the default');
  const s = $('#editor .groupsel:not(.filegroup)'); s.value = 'HeatedSmelter'; s.dispatchEvent(new Event('change')); await tick();
  const saved = JSON.parse(fileText(fileAt('recipes/arr.json')));
  ok(Array.isArray(saved), 'still an array');
  eq(saved.map(r => r.group), ['HeatedSmelter', 'PressurizedCrusher']);
});
test('group: a machine button names the group its recipes run under, not the file header', () => {
  S.files = S.files.filter(f => f.kind !== 'recipe');
  addFile('recipes/mixed.json', MIXED());
  sel('structures/pressurized_crusher.json');
  const txt = [...document.querySelectorAll('#editor .reclinks button')].map(b => b.textContent).join('|');
  ok(/PressurizedCrusher/.test(txt) && !/HeatedSmelter/.test(txt), txt);
});

// FX7: in a file with a header group, the recipe's group box writes that recipe only; the file box writes the header.
const pickIn = async (q, g) => { const s = $(q); s.value = g; s.dispatchEvent(new Event('change')); await tick(); };
test('group: in a header file a recipe without its own group gets its own, and the header stays', async () => {
  addFile('recipes/mixed.json', MIXED());
  sel('recipes/mixed.json', 0);
  await pickIn('#editor .groupsel:not(.filegroup)', 'PressurizedCrusher');
  const want = MIXED(); want.recipes[0].group = 'PressurizedCrusher';
  eq(JSON.parse(fileText(fileAt('recipes/mixed.json'))), want);
});
test('group: picking the header group again drops the recipe own group', async () => {
  addFile('recipes/mixed.json', MIXED());
  sel('recipes/mixed.json', 1);
  await pickIn('#editor .groupsel:not(.filegroup)', 'HeatedSmelter');
  const want = MIXED(); delete want.recipes[1].group;
  eq(JSON.parse(fileText(fileAt('recipes/mixed.json'))), want);
});
test('group: the file group box changes the header only', async () => {
  addFile('recipes/mixed.json', MIXED());
  sel('recipes/mixed.json', 0);
  eq($('#editor .groupsel.filegroup').value, 'HeatedSmelter', 'shows the header');
  await pickIn('#editor .groupsel.filegroup', 'PressurizedCrusher');
  const want = MIXED(); want.group = 'PressurizedCrusher';
  eq(JSON.parse(fileText(fileAt('recipes/mixed.json'))), want);
});
test('group: a {recipes} file without a header group keeps it absent when one recipe picks a group', async () => {
  addFile('recipes/nohead.json', { recipes: [{ registryName: 'nh_a', duration: 20, inputs: [], outputs: [] }, { registryName: 'nh_b', duration: 20, inputs: [], outputs: [] }] });
  sel('recipes/nohead.json', 1);
  await pickIn('#editor .groupsel:not(.filegroup)', 'HeatedSmelter');
  const saved = JSON.parse(fileText(fileAt('recipes/nohead.json')));
  ok(!('group' in saved), 'no header group');
  eq(saved.recipes.map(r => r.group), [undefined, 'HeatedSmelter']);
});
test('group: array and one-recipe files have no file group box', () => {
  addFile('recipes/arr.json', [{ registryName: 'ar_a', duration: 20, inputs: [], outputs: [] }]);
  sel('recipes/arr.json', 0);
  ok(!$('#editor .groupsel.filegroup'), 'no file box');
});

// ---- fix-release 2026-12-10 EO6: offsets as one row per spot
const $$ = q => document.querySelectorAll(q);
const tsOf = () => fileAt('structures/s9.json').data[0].tierStructures[0];
test('offsets: one row per spot; + mirrors left-right, the symbol box switches the form, x removes, none drops the key', async () => {
  addFile('structures/s9.json', SAMPLE9()); sel('structures/s9.json');
  eq($$('#editor .tsoff').length, 2);
  [...$$('#editor button')].find(b => b.textContent === t('tsAddSpot')).click(); await tick();
  eq(tsOf().offsets, [[2, 0, 0], [-2, 0, 0], [2, 0, 0]], 'the new spot mirrors the last');
  const box = $('#editor .tsoff[data-off="0"] select.tsanchor');
  eq([...box.options].map(o => o.value), ['', 'G'], 'empty and the symbols of the side structure');
  ok(box.options[0].textContent.includes(t('tsCorner')), 'no Q, so the corner');
  box.value = 'G'; box.dispatchEvent(new Event('change')); await tick();
  eq(tsOf().offsets[0], { target: [2, 0, 0], anchor: 'G' });
  eq($$('#editor .tsoff[data-off="0"] input[type=number]').length, 3, 'target fields only');
  for (let k = 0; k < 3; k++) { $('#editor .tsoff .del').click(); await tick(); }
  ok(!('offsets' in tsOf()), 'no offsets key');
  ok($('#editor [data-sec="tierStructures"]').textContent.includes(t('tsNoOffsets')), 'read as one spot at the controller');
});
test('offsets: + keeps the height, depth and anchor of the last spot', async () => {
  const data = SAMPLE9(); data[0].tierStructures[0].offsets = [{ target: [2, 1, 3], anchor: 'G' }];
  addFile('structures/s9.json', data); sel('structures/s9.json');
  [...$$('#editor button')].find(b => b.textContent === t('tsAddSpot')).click(); await tick();
  eq(tsOf().offsets[1], { target: [-2, 1, 3], anchor: 'G' });
});
test('offsets: an old [x, y, z] anchor is flagged in the row and the checks, and Remove drops it', async () => {
  const data = SAMPLE9(); data[0].tierStructures[0].offsets = [{ target: [2, 0, 0], anchor: [0, 1, 0] }, { target: [-2, 0, 0], anchor: 'X' }];
  addFile('structures/s9.json', data); sel('structures/s9.json');
  const probs = $('#probs').textContent;
  ok(probs.includes(t('pTsAnchorOld', 1, 1)), probs);
  ok(probs.includes(t('pTsAnchorMissing', 1, 2, 'X', 'TierStructureDemoBooster')), probs);
  eq($('#editor canvas.iso')._scene.cells.filter(c => c.side).length, 0, 'neither spot stands');
  [...$$('#editor .tsoff[data-off="0"] button')].find(b => b.textContent === t('tsAnchorClear')).click(); await tick();
  eq(tsOf().offsets[0], [2, 0, 0]);
});
test('offsets: pointing at a row lights that spot in the 3D view', async () => {
  addFile('structures/s9.json', SAMPLE9()); sel('structures/s9.json');
  $('#editor .tsoff[data-off="1"]').dispatchEvent(new Event('mouseenter')); await tick();
  eq(S.sideHi, { j: 0, k: 1 });
  eq($('#editor canvas.iso')._scene.cells.filter(c => c.at === '0:1').map(c => c.x), [-1], 'left 2 of Q');
  $('#editor .tsoff[data-off="1"]').dispatchEvent(new Event('mouseleave')); await tick();
  eq(S.sideHi, null);
});

// ---- fix-release 2026-12-10 EO7: side structures are drawn solid
test('side: side blocks are as solid as the structure and dimmed with it by a highlighted layer', () => {
  const st = { name: 'M', layers: [{ rows: ['C'] }], mappings: { C: 'x' } };
  const side = [{ x: 1, y: 0, z: 0, c: 'G', li: -1, st, side: 'S' }];
  eq(orbitScene(st, { side }).cells.filter(c => c.side).map(c => c.alpha), [1]);
  eq(orbitScene(st, { side, hi: 0 }).cells.filter(c => c.side).map(c => c.alpha), [0.18]);
});
test('side: a side block hides the face it touches and gives way where the structure has a block', () => {
  const st = { name: 'M', layers: [{ rows: ['CC'] }], mappings: { C: 'x' } };
  const side = [{ x: 2, y: 0, z: 0, c: 'G', li: -1, st, side: 'S' }, { x: 1, y: 0, z: 0, c: 'G', li: -1, st, side: 'S' }];
  const sc = orbitScene(st, { side });
  eq(sc.cells.filter(c => c.side).map(c => c.x), [2], 'the side block on top of the structure is left out');
  const east = ORBIT_FACES.findIndex(f => f.n[0] === 1);
  ok(!cellAt(sc, 1, 0, 0).exposed.includes(east), 'face against the side block is hidden');
});
test('side: a click on a side block in front selects nothing', () => {
  const cv = { _hits: [{ faces: [[[0, 0], [10, 0], [10, 10], [0, 10]]], li: 0, x: 0, z: 0 }, { faces: [[[0, 0], [10, 0], [10, 10], [0, 10]]], side: 'S' }] };
  eq(isoHit(cv, [5, 5]), null);
  cv._hits.reverse();
  eq(isoHit(cv, [5, 5]).li, 0);
});

// ---- block NBT: the same fields as an item's
const BN_RECIPE = (io, dir) => ({ group: 'PressurizedCrusher', recipes: [{ registryName: 'bn', duration: 20,
  inputs: dir === 'in' ? [io] : [{ item: 'minecraft:book', amount: 1 }], outputs: dir === 'out' ? [io] : [{ item: 'minecraft:book', amount: 1 }] }] });
const bnOpen = (io, dir) => { addFile('recipes/bn.json', BN_RECIPE(io, dir)); sel('recipes/bn.json'); return fileAt('recipes/bn.json'); };
const bnIo = (f, dir) => JSON.parse(fileText(f)).recipes[0][dir === 'in' ? 'inputs' : 'outputs'][0];
const bnPick = v => { const s = $('#editor .blocknbt select'); s.value = v; s.dispatchEvent(new Event('change')); };
const bnKey = v => { const i = $('#editor .blocknbt .nbtkey'); i.value = v; i.dispatchEvent(new Event('input')); };
const bnChoices = () => [...$('#editor .blocknbt select').options].filter(o => !o.hidden).map(o => o.value);
test('block nbt: an input offers ignore, none, has, not has and conditions only', () => {
  bnOpen({ symbol: 'C', block: 'minecraft:chest' }, 'in');
  eq(bnChoices(), ['', 'none', 'has', 'nothas', 'expr']);
  eq($('#editor .blocknbt select').value, '', 'chosen');
});
// replaceChildren(null) writes the word "null", which showed as "nullnull" beside the NBT choice (BN1, BN6-2).
test('nbt field: no "null" text beside the choice, for a block and an item input in every mode', () => {
  for (const io of [{ symbol: 'C', block: 'minecraft:chest' }, { item: 'minecraft:book', amount: 1 }]) {
    bnOpen(io, 'in');
    const field = () => $('#editor .blocknbt') || $('#editor .itemnbt');
    for (const v of ['', 'none', '', 'expr']) {
      const s = field().querySelector('select'); s.value = v; s.dispatchEvent(new Event('change'));
      ok(!/null/.test(field().textContent), `mode "${v}" of ${Object.keys(io)[0]}: ${field().textContent}`);
    }
  }
});
test('block nbt: has and not has write the key as a line, and switching keeps it', () => {
  const f = bnOpen({ symbol: 'C', block: 'minecraft:chest' }, 'in');
  bnPick('has'); bnKey('Items');
  eq(bnIo(f, 'in').nbt, ["has_nbt('Items')"], 'has');
  bnPick('nothas');
  eq(bnIo(f, 'in').nbt, ["!has_nbt('Items')"], 'not has');
  eq($('#editor .blocknbt .nbtkey').value, 'Items', 'key');
});
test('block nbt: typing the key keeps the other lines and shows in the line list', () => {
  const f = bnOpen({ symbol: 'C', nbt: ["has_nbt('a')", "nbt('a') >= 5"] }, 'in');
  bnKey('b');
  eq(bnIo(f, 'in').nbt, ["has_nbt('b')", "nbt('a') >= 5"]);
  eq($('#editor .nbtlines input.expr').value, "has_nbt('b')", 'line');
  const line = $('#editor .nbtlines input.expr'); line.value = "has_nbt('c')"; line.dispatchEvent(new Event('input', { bubbles: true }));
  eq($('#editor .blocknbt .nbtkey').value, 'c', 'key follows the line');
});
test('block nbt: none and ignore drop the lines the game would still read', () => {
  const f = bnOpen({ symbol: 'C', nbt: ["has_nbt('a')"], nbtList: { path: 'Items', ops: [] } }, 'in');
  bnPick('none');
  eq(bnIo(f, 'in'), { symbol: 'C', nbtMatch: 'none' }, 'none');
  bnPick('');
  eq(bnIo(f, 'in'), { symbol: 'C' }, 'ignore');
});
test('block nbt: lines without has, and a written exact, are shown as what they are', () => {
  const f = bnOpen({ symbol: 'C', nbt: ["nbt('a') >= 5"] }, 'in');
  eq($('#editor .blocknbt select').value, 'expr', 'expr');
  bnPick('has'); bnKey('a');
  eq(bnIo(f, 'in').nbt, ["has_nbt('a')", "nbt('a') >= 5"], 'has goes first');
  const g = bnOpen({ symbol: 'C', nbtMatch: 'exact' }, 'in');
  eq($('#editor .blocknbt select').value, 'exact', 'exact');
  eq(bnIo(g, 'in').nbtMatch, 'exact', 'saved');
});
test('block nbt: an output can start writing NBT, and nbtList starts with Items', () => {
  const f = bnOpen({ symbol: 'C', block: 'minecraft:chest' }, 'out');
  eq(bnChoices(), ['', 'write']);
  ok(!$('#editor .nbtlines'), 'no lines yet');
  bnPick('write');
  ok($('#editor .nbtlines'), 'lines');
  $('#editor .addnbtlist').click();
  eq(bnIo(f, 'out').nbtList.path, 'Items', 'path');
  bnPick('');
  eq(bnIo(f, 'out'), { symbol: 'C', block: 'minecraft:chest' }, 'cleared');
});
test('block nbt: the old object form of an output stays an object', () => {
  const f = bnOpen({ symbol: 'C', block: 'minecraft:chest', nbt: { energy: 5 } }, 'out');
  ok(!$('#editor .nbtlines input.expr'), 'no expression rows');
  eq(bnIo(f, 'out').nbt, { energy: 5 }, 'saved');
});
test('nbt lines: a block input line may be a condition or an assignment, an output line only an assignment', () => {
  for (const s of ["nbt('a') >= 5", "!has_nbt('a')", "nbt('a') -= 5", "nbt('a') == 0"]) eq(checkExpr(s, 'nbtLine').level, 'ok', s);
  eq(checkExpr("var(", 'nbtLine').level, 'err', 'broken');
  eq(checkExpr("nbt('a') >= 5", 'action').level, 'err', 'output');
});
test('block nbt problems: an empty key is an error', () => {
  bnOpen({ symbol: 'C', nbt: ["has_nbt('')"] }, 'in'); renderProblems();
  ok($('#probs').textContent.includes(t('pNbtNoKey')));
});

// ---- block NBT: "conditions only", remembered lines, the -= warning
const bnReopen = () => fileAt('recipes/bn.json');
test('block nbt: conditions only is offered, and an empty nbt array shows as that', () => {
  bnOpen({ symbol: 'C', block: 'minecraft:chest' }, 'in');
  eq(bnChoices(), ['', 'none', 'has', 'nothas', 'expr']);
  eq([...$('#editor .blocknbt select').options].find(o => o.value === 'expr').textContent, t('nbtByLines'));
  const f = bnOpen({ symbol: 'C', nbt: [] }, 'in');
  eq($('#editor .blocknbt select').value, 'expr', 'empty array');
  ok($('#editor .nbtlines'), 'lines box to start writing');
  bnPick(''); bnPick('expr');
  eq(bnIo(f, 'in').nbt, [], 'picked from nothing');
  ok($('#editor .nbtlines'), 'lines box');
});
test('block nbt: a has line shows as has, conditions only stays offered, and a string nbt counts', () => {
  bnOpen({ symbol: 'C', nbt: "nbt('a') >= 1" }, 'in');
  eq($('#editor .blocknbt select').value, 'expr', 'string');
  bnOpen({ symbol: 'C', nbt: "has_nbt('a')" }, 'in');
  eq($('#editor .blocknbt select').value, 'has');
  ok(bnChoices().includes('expr'), 'conditions only still offered');
  bnOpen({ symbol: 'C', nbt: [], nbtMatch: 'none' }, 'in');
  eq($('#editor .blocknbt select').value, 'none', 'none with an empty array');
});
test('block nbt: lines switched away are remembered and come back', () => {
  const L = { nbt: ["nbt('a') >= 5", "nbt('a') -= 5"], nbtList: { path: 'Items', ops: [{ Slot: 0 }] } };
  const f = bnOpen({ symbol: 'C', ...JSON.parse(JSON.stringify(L)) }, 'in');
  bnPick('none'); eq(bnIo(f, 'in'), { symbol: 'C', nbtMatch: 'none' }, 'none');
  bnPick('expr'); eq(bnIo(f, 'in'), { symbol: 'C', ...L }, 'back in conditions only');
  bnPick(''); eq(bnIo(f, 'in'), { symbol: 'C' }, 'ignore');
  bnPick('nothas'); eq(bnIo(f, 'in').nbt, ["!has_nbt('')", ...L.nbt], 'not has restores and adds its line once');
  eq(bnIo(f, 'in').nbtList, L.nbtList, 'list');
  bnPick('none'); bnPick('none'); bnPick('has');
  eq(bnIo(f, 'in').nbt.filter(x => /has_nbt/.test(x)).length, 1, 'no second has line');
  eq(bnIo(f, 'in').nbt.length, 3, 'no doubled lines');
});
test('block nbt: the x button also forgets what was remembered', () => {
  const f = bnOpen({ symbol: 'C', nbt: ["nbt('a') >= 5"] }, 'in');
  bnPick('none'); $('#editor .blocknbt .del').click();
  eq(bnIo(f, 'in'), { symbol: 'C' }, 'cleared');
  bnPick('expr'); eq(bnIo(f, 'in').nbt, [], 'nothing comes back');
});
test('block nbt: an output remembers its lines between do not write and write', () => {
  const f = bnOpen({ symbol: 'C', nbt: ["nbt('a') = 1"], nbtList: { path: 'Items', ops: [] } }, 'out');
  bnPick(''); eq(bnIo(f, 'out'), { symbol: 'C' }, 'dropped');
  bnPick('write'); eq(bnIo(f, 'out'), { symbol: 'C', nbt: ["nbt('a') = 1"], nbtList: { path: 'Items', ops: [] } }, 'back');
});
test('block nbt: what is remembered stays out of the JSON and copies', () => {
  const f = bnOpen({ symbol: 'C', nbt: ["nbt('a') >= 5"] }, 'in');
  bnPick('none');
  ok(!fileText(f).includes('_nbtMemo') && !fileText(f).includes("nbt('a')"), 'file text');
  const io = f.data.recipes[0].inputs[0];
  eq(Object.keys(io), ['symbol', 'nbtMatch'], 'keys');
  eq(JSON.parse(JSON.stringify(io)), { symbol: 'C', nbtMatch: 'none' }, 'a copy');
});
test('block nbt: undo and redo keep the lines once and the memory', () => {
  bnOpen({ symbol: 'C', nbt: ["nbt('a') >= 5"] }, 'in'); flushStep();
  bnPick('none'); flushStep();
  undo(); eq(bnIo(bnReopen(), 'in'), { symbol: 'C', nbt: ["nbt('a') >= 5"] }, 'undo');
  eq($('#editor .blocknbt select').value, 'expr', 'shown');
  redo(); eq(bnIo(bnReopen(), 'in'), { symbol: 'C', nbtMatch: 'none' }, 'redo');
  bnPick('expr'); eq(bnIo(bnReopen(), 'in'), { symbol: 'C', nbt: ["nbt('a') >= 5"] }, 'memory survived the redo');
  flushStep(); bnPick('');
  flushStep(); undo(); bnPick(''); bnPick('expr');
  eq(bnIo(bnReopen(), 'in').nbt, ["nbt('a') >= 5"], 'not doubled');
});
test('block nbt: changing the type of the row drops the memory', () => {
  const f = bnOpen({ symbol: 'C', nbt: ["nbt('a') >= 5"] }, 'in');
  bnPick('none');
  ok(f.data.recipes[0].inputs[0]._nbtMemo, 'memory');
  const typeSel = $('#editor .ioc select'); typeSel.value = 'item'; typeSel.dispatchEvent(new Event('change'));
  ok(!f.data.recipes[0].inputs[0]._nbtMemo, 'gone');
});
const MN = (...lines) => ({ symbol: 'C', nbt: lines });
const minus = (io, dir = 'in') => minusProblems(io, dir).length;
test('nbt minus: a -= line asks for a lower bound, and any of the usual forms is one', () => {
  const sub = "nbt('energy') -= 1000";
  eq(minus(MN(sub)), 1, 'none');
  for (const c of ["nbt('energy') >= 1000", "nbt('energy') > 1000", "1000 <= nbt('energy')", "1000 < nbt('energy')", "nbt('energy') == 1000", 'nbt("energy") >= 1000',
    "nbt('energy') >= 2000", "has_nbt('energy') && nbt('energy') >= 1000", "(nbt('energy') >= 1000) && var('x') > 1"]) eq(minus(MN(sub, c)), 0, c);
});
test('nbt minus: lines that are not a lower bound still warn', () => {
  const sub = "nbt('energy') -= 1000";
  for (const c of ["nbt('energy') >= 1000 || var('x') > 1", "nbt('energy') <= 1000", "nbt('other') >= 1000", "nbt('C', 'energy') >= 1000", "nbt('energy') >= 500",
    "nbt('energy') > 999", "has_nbt('energy')", "nbt('energy.sub') >= 1000"]) eq(minus(MN(sub, c)), 1, c);
});
test('nbt minus: += , zero, negative and nested keys', () => {
  eq(minus(MN("nbt('energy') += 1000")), 0, '+=');
  eq(minus(MN("nbt('energy') -= 0")), 0, 'zero');
  eq(minus(MN("nbt('energy') -= -5")), 0, 'negative');
  eq(minus(MN("nbt('a.b') -= 3", "nbt('a.b') >= 3")), 0, 'nested key');
  eq(minus(MN("nbt('a.b') -= 3", "nbt('a') >= 3")), 1, 'parent key is another key');
  eq(minus(MN("nbt('C', 'energy') -= 1000")), 0, 'two arguments is another thing');
  eq(minus(MN("nbt('uses') -= var('n')")), 1, 'expression value');
  eq(minus(MN("nbt('uses') -= var('n')", "nbt('uses') >= var('n')")), 0, 'expression bound');
});
// BN5: the warning is also under its row, the NBT parts sit in one frame, and the examples start folded.
test('row problems: the warning shows under its own row and its button works from there', () => {
  const f = bnOpen(MN("nbt('a') >= 1", "nbt('energy') -= 1000"), 'in'); renderProblems();
  const row = $('#editor .ioc .ioprob'); ok(row, 'under the row');
  ok(row.textContent.includes(t('pNbtMinus', 'energy', '1000')), 'text');
  ok($('#probs').textContent.includes(t('pNbtMinus', 'energy', '1000')), 'the list at the top stays');
  row.querySelector('button').click();
  eq(bnIo(f, 'in').nbt, ["nbt('a') >= 1", "nbt('energy') >= 1000", "nbt('energy') -= 1000"], 'added above');
  ok(!$('#editor .ioprob'), 'gone');
});
test('row problems: only the row with the problem gets one, and a redraw does not double it', () => {
  addFile('recipes/bn.json', { group: 'PressurizedCrusher', recipes: [{ registryName: 'bn', duration: 20,
    inputs: [{ item: 'minecraft:book', amount: 1 }, { item: '', amount: 1 }], outputs: [{ item: 'minecraft:book', amount: 1 }] }] });
  sel('recipes/bn.json'); renderProblems(); renderProblems();
  const cards = [...document.querySelectorAll('#editor .ioc')];
  eq(cards.map(c => c.querySelectorAll('.ioprob').length), [0, 1, 0]);
});
test('nbt frame and examples: the NBT parts are in one frame and the examples start folded', () => {
  bnOpen({ symbol: 'C', nbt: ["nbt('a') >= 1"] }, 'in');
  const box = $('#editor .ioc .nbtbox'); ok(box, 'frame');
  ok(box.querySelector('.blocknbt') && box.querySelector('.nbtlines') && box.querySelector('.addnbtlist'), 'parts inside');
  const fold = box.querySelector('details.exfold'); ok(fold && !fold.open, 'folded');
  fold.open = true; fold.dispatchEvent(new Event('toggle'));
  box.querySelector('details.exfold code').dispatchEvent(new MouseEvent('mousedown', { bubbles: true, cancelable: true }));
  ok($('#editor .ioc .nbtbox details.exfold').open, 'stays open after an example redraws the card');
});
test('nbt frame: every delete button says what it deletes, and only that goes', () => {
  const f = bnOpen({ symbol: 'C', nbt: ["nbt('a') >= 1", "nbt('b') >= 1"], nbtList: { path: 'Items', ops: [] } }, 'in');
  const dels = [...document.querySelectorAll('#editor .ioc .nbtbox .del')];
  eq(dels.map(b => b.title).filter(x => !x).length, 0, 'titles');
  eq($('#editor .nbtclear').textContent, t('nbtClearShort'), 'clear is in words');
  eq($('#editor .nbtlist .del').textContent, t('nbtListDel'), 'list is in words');
  $('#editor .nbtlines .row button.del').click();
  eq(bnIo(f, 'in').nbt, ["nbt('b') >= 1"], 'one line');
  $('#editor .nbtlist .del').click();
  eq(bnIo(f, 'in'), { symbol: 'C', nbt: ["nbt('b') >= 1"] }, 'the list');
  $('#editor .nbtclear').click();
  eq(bnIo(f, 'in'), { symbol: 'C' }, 'everything');
});
test('nbt minus: a string nbt, items and outputs', () => {
  eq(minus({ symbol: 'C', nbt: "nbt('energy') -= 1000" }), 1, 'string');
  eq(minus({ item: 'minecraft:paper', nbt: ["nbt('uses') -= 1"] }), 1, 'item input');
  eq(minus({ item: 'minecraft:paper', nbt: ["nbt('uses') -= 1"] }, 'out'), 0, 'output');
  eq(minus({ symbol: 'C', nbt: { energy: 5 } }), 0, 'old object form');
});
test('nbt minus: the warning has a button that adds the bound above the line', () => {
  const f = bnOpen(MN("nbt('a') >= 1", "nbt('energy') -= 1000"), 'in'); renderProblems();
  ok($('#probs').textContent.includes(t('pNbtMinus', 'energy', '1000')), 'warning');
  const b = $('#probs button'); ok(b, 'button'); b.click();
  eq(bnIo(f, 'in').nbt, ["nbt('a') >= 1", "nbt('energy') >= 1000", "nbt('energy') -= 1000"], 'added above');
  ok(!$('#probs').textContent.includes(t('pNbtMinus', 'energy', '1000')), 'gone');
  const g = bnOpen(MN("nbt(\"x\") -= nbt('C', 'y') * 2"), 'in'); renderProblems(); $('#probs button').click();
  eq(bnIo(g, 'in').nbt[0], "nbt(\"x\") >= (nbt('C', 'y') * 2)", 'expression in parentheses, same quote');
  const h2 = bnOpen({ item: 'minecraft:paper', nbt: ["nbt('uses') -= 1"] }, 'in'); renderProblems(); $('#probs button').click();
  eq(bnIo(h2, 'in').nbt, ["nbt('uses') >= 1", "nbt('uses') -= 1"], 'item');
});
test('nbt minus: a bound that is too small is told apart', () => {
  bnOpen(MN("nbt('energy') -= 1000", "nbt('energy') >= 500"), 'in'); renderProblems();
  ok($('#probs').textContent.includes(t('pNbtMinusLow', 'energy', '1000', '500')), 'low');
});
const noMatch = (io, dir = 'in') => { bnOpen(io, dir); renderProblems(); return $('#probs').textContent.includes(t('pNbtNoMatch')); };
test('nbt problems: only an item input of assignments without exact says plain items pass', () => {
  eq(noMatch({ item: 'minecraft:paper', nbt: ["nbt('display.Name') = 'Ticket'"] }), true, 'assignment');
  eq(noMatch({ item: 'minecraft:paper', nbtMatch: 'none', nbt: ["nbt('uses') += 1"] }), true, 'none and +=');
  eq(noMatch({ item: 'minecraft:paper', nbtMatch: 'exact', nbt: ["nbt('display.Name') = 'Ticket'"] }), false, 'exact');
  eq(noMatch({ item: 'minecraft:paper', nbtMatch: 'exact', nbt: ["nbt('uses') += 1"] }), true, 'exact with +=');
  eq(noMatch({ item: 'minecraft:paper', nbt: ["nbt('uses') < 3"] }), false, 'condition');
  eq(noMatch({ item: 'minecraft:paper', nbt: ["!has_nbt('owner')", "nbt('uses') = 0"] }), false, 'a condition among them');
  eq(noMatch({ item: 'minecraft:paper', nbt: ["nbt('uses') = 0"], nbtList: { path: 'ench', ops: [] } }), false, 'nbtList');
  eq(noMatch({ item: 'minecraft:paper', nbt: ["nbt('uses') = 0"] }, 'out'), false, 'output');
  eq(noMatch({ item: 'minecraft:paper', nbtMatch: 'exact' }), false, 'no lines');
});
test('nbt messages: conditions only, and accept in place of match', () => {
  eq(MSG.nbtByLines, ['条件の行だけ', 'conditions only']);
  ok(!/一致し|match/i.test(MSG.nbtBlockInTip.join('')), 'tooltip says accept');
  ok(/受け付け/.test(MSG.nbtBlockInTip[0]) && /accept/.test(MSG.nbtBlockInTip[1]), 'tooltip');
  ok(/受け付け/.test(MSG.pNbtNoMatch[0]) && /accept/.test(MSG.pNbtNoMatch[1]), 'warning');
});

// ---- block NBT, second pass: parentheses, keeping an empty list, following line edits, empty has keys
test('nbt minus: parentheses around a bound, a comparison or a whole line are read as written', () => {
  const sub = "nbt('k') -= 5";
  for (const c of ["(nbt('k') >= 5 && nbt('k') < 9)", "(var('y') * 2) <= nbt('k')", "(nbt('k')) >= (5)", "((nbt('k') >= 5))", "nbt('k') >= (5)", "nbt('k') >= 5 && (var('a') || var('b'))",
    "nbt('s') == 'a && (b' && nbt('k') >= 5", "nbt('s') == 'x || y' && nbt('k') >= 5", "(nbt('k') >= 5) && (nbt('s') == 'q')"]) eq(minus(MN(sub, c)), 0, c);
  for (const c of ["!(nbt('k') >= 5)", "(nbt('k') >= 5) || (nbt('k') >= 5)", "(nbt('k') >= 5 || var('a'))", "nbt('s') == 'a && nbt(\\'k\\') >= 5'", "(nbt('k') >= 5", "nbt('k') != 5"]) eq(minus(MN(sub, c)), 1, c);
  eq(minus(MN("nbt('k') -= 9", "(nbt('k')) >= (5)")), 1, 'low bound in parentheses');
  eq(minus(MN("nbt('k') -= (5)", "nbt('k') >= 5")), 0, 'amount in parentheses');
});
test('nbt minus: the button shows the line it adds', () => {
  for (const [line, shown] of [["nbt('a') -= 3", "nbt('a') >= 3"], ["nbt(\"x\") -= nbt('C', 'y') * 2", "nbt(\"x\") >= (nbt('C', 'y') * 2)"], ["nbt('a') -= var('n')", "nbt('a') >= var('n')"]]) {
    const f = bnOpen(MN(line), 'in'); renderProblems();
    const b = $('#probs button'); eq(b.textContent, '+ ' + shown, line); b.click();
    eq(bnIo(f, 'in').nbt[0], shown, 'added');
  }
});
const bnLineDel = () => $('#editor .nbtlines .row button.del').click();
test('block nbt: deleting the last condition line of an input keeps conditions only', () => {
  const f = bnOpen({ symbol: 'C', nbt: ["nbt('a') >= 5"] }, 'in');
  bnLineDel();
  eq(bnIo(f, 'in').nbt, [], 'empty array stays');
  eq($('#editor .blocknbt select').value, 'expr', 'select');
  ok($('#editor .nbtlines'), 'box stays');
  const g = bnOpen({ symbol: 'C', nbt: "has_nbt('a')" }, 'in'); bnLineDel();
  eq(bnIo(g, 'in').nbt, [], 'string form');
  eq($('#editor .blocknbt select').value, 'expr', 'has line gone');
  ok(!$('#editor .blocknbt .nbtkey'), 'no key box');
  const h2 = bnOpen({ symbol: 'C', nbt: ["nbt('a') = 1"] }, 'out'); bnLineDel();
  eq(bnIo(h2, 'out'), { symbol: 'C' }, 'output as before');
  eq($('#editor .blocknbt select').value, '', 'output select');
  const i2 = bnOpen({ item: 'minecraft:paper', nbtMatch: 'exact', nbt: ["nbt('a') = 1"] }, 'in'); bnLineDel();
  eq('nbt' in bnIo(i2, 'in'), false, 'item as before');
});
const bnLine = v => { const i = $('#editor .nbtlines input.expr'); i.focus(); i.value = v; i.dispatchEvent(new Event('input', { bubbles: true })); return i; };
test('block nbt: editing a line moves the choice and the key box, and the line keeps focus', () => {
  const f = bnOpen({ symbol: 'C', nbt: ["has_nbt('a')"] }, 'in');
  let i = bnLine("nbt('a') >= 1");
  eq($('#editor .blocknbt select').value, 'expr', 'to conditions only');
  ok(!$('#editor .blocknbt .nbtkey'), 'key box gone');
  ok(bnChoices().includes('expr'), 'choice listed');
  ok(i.isConnected && document.activeElement === i, 'focus');
  i = bnLine("!has_nbt('z')");
  eq($('#editor .blocknbt select').value, 'nothas', 'to not has');
  eq($('#editor .blocknbt .nbtkey').value, 'z', 'key box');
  ok(bnChoices().includes('expr'), 'still listed while a has line is there');
  ok(i.isConnected && document.activeElement === i, 'focus kept');
  i = bnLine("has_nbt('zz')");
  eq($('#editor .blocknbt .nbtkey').value, 'zz', 'key follows');
  eq(bnIo(f, 'in').nbt, ["has_nbt('zz')"], 'json');
});
// Conditions only stays on the list while a has line is there; choosing it keeps the has line as a plain condition.
test('block nbt: conditions only can be chosen from has, and the has line stays a plain line', () => {
  const f = bnOpen({ symbol: 'C', nbt: ["has_nbt('a')", "nbt('a') >= 5"] }, 'in');
  ok(bnChoices().includes('expr'), 'listed while a has line is there');
  bnPick('expr');
  eq($('#editor .blocknbt select').value, 'expr', 'chosen');
  ok(!$('#editor .blocknbt .nbtkey'), 'key box gone');
  eq(bnIo(f, 'in').nbt, ["has_nbt('a')", "nbt('a') >= 5"], 'json unchanged');
  bnLine("has_nbt('b')");
  eq($('#editor .blocknbt select').value, 'expr', 'a typed has line does not take the choice back');
  bnPick('nothas');
  eq($('#editor .blocknbt select').value, 'nothas', 'has can be chosen again');
  eq(bnIo(f, 'in').nbt, ["!has_nbt('b')", "nbt('a') >= 5"], 'the first has line becomes the key again');
  const g = bnOpen({ symbol: 'C' }, 'in');
  bnPick('has'); bnPick('expr');
  eq(bnIo(g, 'in').nbt, [], 'a has line without a key is dropped');
});
test('block nbt: a has key that was never typed is not remembered', () => {
  const f = bnOpen({ symbol: 'C' }, 'in');
  bnPick('has'); bnPick(''); bnPick('expr');
  eq(bnIo(f, 'in').nbt, [], 'nothing comes back');
  const g = bnOpen({ symbol: 'C', nbt: ["has_nbt('')", "nbt('a') >= 5"] }, 'in');
  bnPick('none'); bnPick('expr');
  eq(bnIo(g, 'in').nbt, ["nbt('a') >= 5"], 'only the empty has line is dropped');
  const k = bnOpen({ symbol: 'C', nbt: ["has_nbt('a')"] }, 'in');
  bnPick(''); bnPick('has');
  eq(bnIo(k, 'in').nbt, ["has_nbt('a')"], 'a has line with a key comes back');
});
// ---- item input NBT: conditions only, as on a block
const inPick = v => { const s = $('#editor .itemnbt select'); s.value = v; s.dispatchEvent(new Event('change')); };
const inMode = () => $('#editor .itemnbt select').value;
test('item nbt: an input offers conditions only, and picking it opens the lines', () => {
  const f = bnOpen({ item: 'minecraft:paper' }, 'in');
  eq([...$('#editor .itemnbt select').options].map(o => o.value), ['', 'exact', 'none', 'expr']);
  eq(inMode(), '', 'chosen'); ok(!$('#editor .nbtlines'), 'no lines yet');
  inPick('expr');
  eq(bnIo(f, 'in'), { item: 'minecraft:paper', nbt: [] }, 'json'); eq(inMode(), 'expr'); ok($('#editor .nbtlines'), 'lines');
});
test('item nbt: what is written shows as what the game does', () => {
  for (const [io, mode] of [[{ nbt: ["nbt('uses') < 3"] }, 'expr'], [{ nbt: "has_nbt('a')" }, 'expr'], [{ nbtList: { path: 'ench', ops: [] } }, 'expr'], [{ nbtMatch: 'none', nbt: ["nbt('uses') < 3"] }, 'expr'],
    [{ nbtMatch: 'none' }, 'none'], [{ nbtMatch: 'exact' }, 'exact'], [{ nbtMatch: 'exact', nbt: ["nbt('a') = 1"] }, 'exact']]) {
    const f = bnOpen({ item: 'minecraft:paper', ...io }, 'in');
    eq(inMode(), mode, JSON.stringify(io)); eq(bnIo(f, 'in'), { item: 'minecraft:paper', ...io }, 'opening changes nothing');
  }
});
test('item nbt: lines switched away are remembered, through exact and undo too', () => {
  const L = { nbt: ["nbt('uses') < 3"], nbtList: { path: 'ench', ops: [{ id: 1 }] } };
  const f = bnOpen({ item: 'minecraft:paper', ...L }, 'in'); flushStep();
  inPick('none'); eq(bnIo(f, 'in'), { item: 'minecraft:paper', nbtMatch: 'none' }, 'none');
  inPick(''); eq(bnIo(f, 'in'), { item: 'minecraft:paper' }, 'ignore');
  inPick('expr'); eq(bnIo(f, 'in'), { item: 'minecraft:paper', ...L }, 'back');
  inPick(''); inPick('exact'); eq(bnIo(f, 'in'), { item: 'minecraft:paper', ...L, nbtMatch: 'exact' }, 'exact takes the lines');
  inPick('expr'); eq(bnIo(f, 'in'), { item: 'minecraft:paper', ...L }, 'exact to conditions only');
  inPick('none'); $('#editor .itemnbt .del').click(); inPick('expr'); eq(bnIo(f, 'in').nbt, [], 'the x button forgets');
});
test('item nbt: a condition line is no error, and deleting the last one keeps conditions only', () => {
  const f = bnOpen({ item: 'minecraft:paper', nbt: ["nbt('uses') < 3"] }, 'in');
  ok(!$('#editor .nbtlines .err'), 'no error under the line');
  bnLineDel(); eq(bnIo(f, 'in').nbt, []); eq(inMode(), 'expr');
});
test('item nbt: an output keeps its two choices', () => {
  bnOpen({ item: 'minecraft:paper', nbt: ["nbt('a') = 1"] }, 'out');
  ok(!$('#editor .ioc.out .itemnbt'), 'old field'); ok($('#editor .nbtlines'), 'lines');
});
test('item nbt: exact with an array literal compares the whole tag', () => {
  const ex = line => itemNbtAcceptsPlain({ item: 'x', nbtMatch: 'exact', nbt: [line] });
  eq(ex("nbt('a') = [1, 2]"), false, 'numbers');
  eq(ex("nbt('a') = []"), false, 'empty');
  eq(ex("nbt('a') = [[1], [2]]"), false, 'nested');
  eq(ex("nbt('a') = ['x,y', \"z\"]"), false, 'strings with a comma');
  eq(ex("nbt('a') = [1, var('x')]"), true, 'an element that is not a literal');
  eq(ex("nbt('a') = [1, 2"), true, 'broken');
});
test('block nbt: undo after reordering gives each row its own memory', () => {
  const rec = { group: 'PressurizedCrusher', recipes: [{ registryName: 'bn', duration: 20, inputs: [{ symbol: 'C', nbt: ["nbt('a') >= 1"] }, { symbol: 'D', nbt: ["nbt('b') >= 2"] }], outputs: [{ item: 'minecraft:book', amount: 1 }] }] };
  addFile('recipes/bn.json', rec); sel('recipes/bn.json'); flushStep();
  const selects = () => [...document.querySelectorAll('#editor .blocknbt select')];
  const pickAt = (n, v) => { const s = selects()[n]; s.value = v; s.dispatchEvent(new Event('change')); };
  pickAt(0, 'none'); pickAt(1, 'none'); flushStep();
  const ins = fileAt('recipes/bn.json').data.recipes[0].inputs; ins.reverse(); changed({ editor: true }); flushStep();
  undo();
  eq(bnReopen().data.recipes[0].inputs.map(x => x.symbol), ['C', 'D'], 'order back');
  const memoOf = n => (bnReopen().data.recipes[0].inputs[n]._nbtMemo || {}).nbt;
  eq([memoOf(0), memoOf(1)], [["nbt('a') >= 1"], ["nbt('b') >= 2"]], 'memory after undo');
  redo();
  eq(bnReopen().data.recipes[0].inputs.map(x => x.symbol), ['D', 'C'], 'order again');
  eq([memoOf(0), memoOf(1)], [["nbt('b') >= 2"], ["nbt('a') >= 1"]], 'memory follows its row after redo');
  pickAt(1, 'expr'); eq(bnReopen().data.recipes[0].inputs[1].nbt, ["nbt('a') >= 1"], 'row C comes back');
});

// ---- nbtList: one object or an array of them
const NL_ENCH = { path: 'ench', ops: [{ id: 34, lvl: 3 }] };
const NL_POT = { path: 'CustomPotionEffects', ops: [{ Id: 1, Amplifier: 0, Duration: 3600 }] };
const NL_RECIPE = nbtList => ({ group: 'PressurizedCrusher', recipes: [{ registryName: 'nl', duration: 20, inputs: [{ item: 'minecraft:book', amount: 1 }],
  outputs: [{ item: 'minecraft:enchanted_book', amount: 1, nbtMatch: 'exact', ...(nbtList ? { nbtList } : {}) }] }] });
const nlOpen = nbtList => { addFile('recipes/nl.json', JSON.parse(JSON.stringify(NL_RECIPE(nbtList)))); sel('recipes/nl.json'); return fileAt('recipes/nl.json'); };
const nlSaved = f => JSON.parse(fileText(f)).recipes[0].outputs[0].nbtList;
test('nbtList: an array shows a card per operation and saves unchanged', () => {
  const f = nlOpen([NL_ENCH, NL_POT]);
  eq(document.querySelectorAll('#editor .nbtlist').length, 2, 'cards');
  eq(nlSaved(f), [NL_ENCH, NL_POT]);
});
test('nbtList: one object shows one card and saves as an object', () => {
  const f = nlOpen(NL_ENCH);
  eq(document.querySelectorAll('#editor .nbtlist').length, 1, 'cards');
  eq(nlSaved(f), NL_ENCH);
});
test('nbtList: + nbtList on an object makes an array with a new path', () => {
  const f = nlOpen(NL_ENCH);
  $('#editor .addnbtlist').click();
  eq(document.querySelectorAll('#editor .nbtlist').length, 2, 'cards');
  eq(nlSaved(f), [NL_ENCH, { path: 'StoredEnchantments', ops: [] }]);
});
test('nbtList: + nbtList with none starts with ench', () => {
  const f = nlOpen(null);
  $('#editor .addnbtlist').click();
  eq(nlSaved(f), { path: 'ench', ops: [] });
});
test('nbtList: removing one of two saves the other as an object', () => {
  const f = nlOpen([NL_ENCH, NL_POT]);
  document.querySelectorAll('#editor .nbtlist')[0].querySelector('.del').click();
  eq(nlSaved(f), NL_POT);
});
test('nbtList: removing the last card drops the key', () => {
  const f = nlOpen(NL_ENCH);
  $('#editor .nbtlist .del').click();
  eq(nlSaved(f), undefined);
});
test('nbtList: the panel adds to the card focused last', () => {
  const f = nlOpen([NL_ENCH, NL_POT]);
  document.querySelectorAll('#editor .nbtlist textarea')[1].dispatchEvent(new Event('focus'));
  const n = S.lastNbt; addNbtOp(n.nl, 'potions', '2'); n.redraw();
  eq(nlSaved(f)[1].ops.map(op => op.Id), [1, 2]);
  eq(nlSaved(f)[0], NL_ENCH, 'other card untouched');
});

// ---- fix-release 2026-12-10 DC9-8: the search finds file names too
test('find: a file name finds the file and opens its first object', async () => {
  const f = S.files.find(x => x.kind === 'recipe' && x.data.recipes.length);
  const part = f.path.split('/').pop().replace(/\.json$/, '').slice(1).toUpperCase();
  const hits = findAll(S.files, part, false).filter(x => x.file);
  ok(hits.some(x => S.files[x.fi] === f), 'hit for ' + f.path);
  eq(hits.filter(x => S.files[x.fi] === f).length, 1, 'one hit per file');
  jumpTo(hits.find(x => S.files[x.fi] === f));
  ok(curFile() === f && S.sel.i === 0, 'opened ' + f.path);
});
test('find: a file name with its extension finds the file', () => {
  const f = S.files.find(x => x.kind === 'structure');
  const name = f.path.split('/').pop();
  ok(findAll(S.files, name, false).some(x => x.file && S.files[x.fi] === f), name);
  ok(findAll(S.files, name, true).some(x => x.file && S.files[x.fi] === f), name + ' exact');
});

// ---- fix-release 2026-12-10 EO8: canvas text follows the theme
test('3D text: the cut note uses the theme ink, which differs in the dark theme', () => {
  const was = document.documentElement.dataset.theme;
  try {
    applyTheme('light'); const light = themeInk();
    applyTheme('dark'); const dark = themeInk();
    ok(light !== dark, `${light} vs ${dark}`);
    eq(dark, getComputedStyle(document.documentElement).getPropertyValue('--ink').trim());
  } finally { applyTheme(was); }
});
test('3D text: a letter is dark on a light face and light on a dark face, in every colour form', () => {
  for (const c of ['#cfd8dc', '#d4a017', 'rgb(220,220,200)', 'hsl(40 45% 70%)']) eq(letterOn(c), '#000a', c);
  for (const c of ['#203040', 'rgb(30,40,50)', 'hsl(200 45% 30%)']) eq(letterOn(c), '#fffd', c);
});

// ---- fix4 FX1-2: a search that hides a whole group must not print "null" (replaceChildren stringifies a null argument)
test("search tabs: the dictionary and cookbook searches show no null while typing, deleting or composing", () => {
  const typed = (tab, word) => {
    showTab(tab);
    const inp = () => document.querySelector("#tab-" + tab + " .search");
    // A stringified null is a text node of its own; the entries may use the words "null" and "undefined" in a sentence.
    const stray = () => { const w = document.createTreeWalker(document.querySelector("#tab-" + tab), NodeFilter.SHOW_TEXT); while (w.nextNode()) if (/^(null|undefined)$/.test(w.currentNode.data.trim())) return true; return false; };
    for (const step of [...Array.from(word, (_, i) => word.slice(0, i + 1)), ...Array.from(word, (_, i) => word.slice(0, word.length - i - 1))]) {
      inp().value = step; inp().dispatchEvent(new Event("input"));
      ok(!stray(), tab + " search " + JSON.stringify(step) + " shows null");
    }
    inp().dispatchEvent(new Event("compositionstart")); inp().value = word + "あ"; inp().dispatchEvent(new Event("compositionend"));
    ok(!stray(), tab + " search after IME shows null");
  };
  typed("dict", "var(");
  typed("dict", "clamp");
  typed("cook", "tier");
  typed("cook", "zzzz");
});

// ---- fix4 PD10: a pasted JSON reaches the card
const pvPaste = async text => { const ta = document.querySelector("#pv-ed"); ta.focus(); ta.select(); ta.value = text; ta.dispatchEvent(new Event("paste", { bubbles: true })); await tick(40); };
test("pv edit: a paste is applied at once, without waiting for typing to stop", async () => {
  sel("structures/heated_smelter.json");
  document.querySelector("#b-edit").click(); await tick();
  const o = JSON.parse(document.querySelector("#pv-ed").value); o.displayName = "Pasted Smelter";
  await pvPaste(JSON.stringify(o, null, 2));
  eq(curObj().displayName, "Pasted Smelter", "applied by paste");
  S.pvEdit = false;
});
test("pv edit: a whole recipe file pasted while one recipe is shown replaces the file, not the recipe", async () => {
  sel("recipes/pressurized_crusher.json");
  document.querySelector("#b-edit").click(); await tick();
  const f = fileAt("recipes/pressurized_crusher.json"), group = f.data.group;
  const pasted = { recipes: [{ group, registryName: "check_pd10", duration: 20, inputs: [{ fluid: "water", amount: 1000 }], outputs: [{ item: "minecraft:stone", amount: 1 }] }] };
  await pvType(JSON.stringify(pasted, null, 2));
  eq(f.data.recipes.length, 1, "one recipe");
  eq(f.data.recipes[0].registryName, "check_pd10", "the recipe itself, not a wrapper");
  ok(!("recipes" in f.data.recipes[0]), "no nested recipes key");
  eq(document.querySelector("input[name=pvmode]:checked").value, "file", "switched to the file view");
  document.querySelector("input[name=pvmode][value=obj]").click(); S.pvEdit = false;
});
test("pv edit: an array of recipes pasted in the recipe view is read as the recipes of the file", async () => {
  sel("recipes/pressurized_crusher.json");
  document.querySelector("#b-edit").click(); await tick();
  const f = fileAt("recipes/pressurized_crusher.json"), group = f.data.group;
  await pvType(JSON.stringify([{ registryName: "a1", duration: 5 }, { registryName: "a2", duration: 6 }]));
  eq(f.data.recipes.map(r => r.registryName), ["a1", "a2"]);
  eq(f.data.group, group, "group kept");
  document.querySelector("input[name=pvmode][value=obj]").click(); S.pvEdit = false;
});

// ---- fix4 EN10: with a layer highlighted, a click paints only that layer
test("3D paint: isoHit with a highlighted layer skips the faces of other layers", () => {
  const sq = (x, y) => [[x, y], [x + 10, y], [x + 10, y + 10], [x, y + 10]];
  const cv = { _hits: [{ faces: [sq(0, 0)], li: 0, x: 0, z: 0 }, { faces: [sq(0, 0)], li: 1, x: 0, z: 0 }, { faces: [sq(20, 0)], li: 0, x: 1, z: 0 }] };
  eq(isoHit(cv, [5, 5]).li, 1, "topmost without a filter");
  eq(isoHit(cv, [5, 5], 0).li, 0, "only layer 0 when it is highlighted");
  eq(isoHit(cv, [25, 5], 1), null, "nothing of layer 1 there");
  eq(isoHit(cv, [5, 5], -1).li, 1, "-1 means no highlight");
});

// ---- fix4 MR10: a structure (and a structure IO) can be deleted from the bottom of its editor
test("delete button: the structure and structure IO editors end with a delete button", () => {
  const ask = window.confirm; window.confirm = () => true;
  try {
    for (const kind of ["structure", "pattern"]) {
      const f = S.files.find(x => x.kind === kind && x.data.length > 1) || S.files.find(x => x.kind === kind);
      ok(f, "a " + kind + " file in the sample");
      S.sel = { fi: S.files.indexOf(f), i: 0 }; renderAll();
      const btn = [...document.querySelectorAll("#editor > .row > button.del")].at(-1);
      ok(btn && btn.textContent === t("del"), kind + " delete button");
      ok(document.querySelector("#editor").lastElementChild.contains(btn), kind + " the button is the last row");
      const n = f.data.length; btn.click();
      eq(S.files.includes(f) ? f.data.length : 0, n - 1, kind + " one fewer");
    }
  } finally { window.confirm = ask; }
});

// ---- fix4 MR11: the "same shape" warning shows once, in the editor language
test("checks: the same-shape repeat warning is not doubled by the game's own message", () => {
  const f = S.files.find(x => x.kind === "structure");
  const st = f.data[0];
  st.layers = [{ name: "a", rows: ["AA"], repeat: { min: 1, max: 2 } }, { name: "b", rows: ["AA"], repeat: { min: 1, max: 2 } }, { rows: ["QA"] }];
  st.mappings = { A: "minecraft:stone" };
  S.loadErrors = [{ file: f.path, object: st.name, key: "layers",
    message: "The repeats read the same shape as a x2, b x1 and as a x1, b x2; the first is formed. Put a different layer between the repeats" }];
  S.sel = { fi: S.files.indexOf(f), i: 0 }; renderAll();
  const lis = [...document.querySelectorAll("#probs li")].map(li => li.textContent);
  eq(lis.filter(x => /same shape/.test(x)).length, 1, "one same-shape line: " + JSON.stringify(lis));
  LANG = "ja"; renderAll();
  const ja = [...document.querySelectorAll("#probs li")].map(li => li.textContent).filter(x => /同一の形状/.test(x));
  LANG = "en"; S.loadErrors = [];
  eq(ja.length, 1, "japanese line");
});
test("checks: the game's same-shape message still shows when the editor finds no such note", () => {
  const f = S.files.find(x => x.kind === "structure");
  S.loadErrors = [{ file: f.path, object: f.data[0].name, key: "layers", message: "The repeats read the same shape as p and as q; the first is formed." }];
  S.sel = { fi: S.files.indexOf(f), i: 0 }; renderAll();
  const hit = [...document.querySelectorAll("#probs li")].filter(li => /same shape/.test(li.textContent)).length;
  S.loadErrors = [];
  eq(hit, 1);
});

// ---- 2026-12-16: the file list follows the open object
const manyFiles = () => { for (let k = 0; k < 60; k++) addFile(`structures/many_${k}.json`, [{ name: `Many${k}`, layers: [["Q"]], mappings: {} }]); };
const selShown = () => { const a = document.querySelector("aside").getBoundingClientRect(), tabs = document.querySelector(".treetabs").getBoundingClientRect(), s = document.querySelector("#tree .item.sel").getBoundingClientRect(); return s.top >= tabs.bottom && s.bottom <= a.bottom; };
test("tree: opening an object from elsewhere scrolls the file list to it", () => {
  manyFiles();
  sel("structures/many_55.json"); ok(selShown(), "down");
  sel("structures/many_2.json"); ok(selShown(), "up");
  sel("recipes/heated_smelter.json"); sel("structures/many_50.json"); ok(selShown(), "another kind");
});
test("tree: editing the open object leaves the file list where it was scrolled", () => {
  manyFiles();
  const aside = document.querySelector("aside");
  sel("structures/many_55.json"); aside.scrollTop = 0;
  curObj().displayName = "Edited"; changed({ editor: true });
  eq(aside.scrollTop, 0, "stays");
});
test("tree: clicking a row that is in view does not move the list", () => {
  manyFiles();
  const aside = document.querySelector("aside");
  sel("structures/many_30.json"); const at = aside.scrollTop;
  const row = document.querySelector("#tree .item.sel").nextElementSibling.nextElementSibling; row.click();
  eq(curObj().name, "Many31"); eq(aside.scrollTop, at, "stays");
});

// ---- 2026-12-13 NR-13: a world value compared with a number reads as the Mod's words
test('nr13: a true-or-false world value against 0 or 1 reads as words', () => {
  const W = GAME_WORLD_WORDS.en;
  eq(condText({ expression: 'is_night == 1' }), W['diymultiblock.condition.world.is_night']);
  eq(condText({ expression: 'is_night != 0' }), W['diymultiblock.condition.world.is_night']);
  eq(condText({ expression: 'is_raining == 0' }), W['diymultiblock.condition.world.is_raining.not']);
  eq(condText({ expression: '1 == is_day' }), W['diymultiblock.condition.world.is_day']);
});
test('nr13: a number world value keeps the comparison, the number on the right', () => {
  const W = GAME_WORLD_WORDS.en;
  eq(condText({ expression: 'time > 13000' }), W['diymultiblock.condition.world.time'] + ' > 13000');
  eq(condText({ expression: '13000 < time' }), W['diymultiblock.condition.world.time'] + ' > 13000');
  eq(condText({ expression: 'moon == 0' }), W['diymultiblock.condition.world.moon_phase'] + ' == 0');
});
test('nr13: each part joined by && or || is worded on its own, as the game does', () => {
  const W = GAME_WORLD_WORDS.en, k = n => W['diymultiblock.condition.world.' + n];
  eq(condText({ expression: 'is_night == 1 && can_see_sky == 1' }), `(${k('is_night')}) and (${k('can_see_sky')})`);
  eq(condText({ expression: 'is_day == 1 || is_raining == 1 && tier >= 2' }), `(${k('is_day')}) or ((${k('is_raining')}) and (tier >= 2))`);
  eq(condText({ expression: '(is_night == 1) && can_see_sky == 1' }), '(is_night == 1) && can_see_sky == 1', 'brackets stay as written');
});
test('nr13: anything else stays as written', () => {
  for (const e of ['is_night == 2', 'is_night > 0', 'time > day', 'abs(time) > 3', 'tier >= 2', 'redstone_signal > 0', "var('heat') < 100"])
    eq(condText({ expression: e }), e, e);
});
test('nr13: the editor words are the Mod lang words in both languages', () => {
  const bad = [];
  for (const [lang, words] of [['ja', GAME_WORLD_WORDS.ja], ['en', GAME_WORLD_WORDS.en]]) {
    LANG = lang;
    for (const [key, want] of Object.entries(words)) {
      const name = key.replace('diymultiblock.condition.world.', '').replace(/\.not$/, '');
      const expr = key.endsWith('.not') ? `${name} == 0` : WORLD_TRUTHS.has(name) ? `${name} == 1` : `${name} > 1`;
      const got = condText({ expression: expr });
      if (got !== (WORLD_TRUTHS.has(name) ? want : want + ' > 1')) bad.push(`${lang} ${expr}: ${got} / ${want}`);
    }
  }
  LANG = 'en';
  ok(Object.keys(GAME_WORLD_WORDS.en).length > 20, 'lang words were not read');
  eq(bad, []);
});

// ---- 2026-12-16 settings: gear dialog, kept views off by default, flipped wheel, steady 3D box
const openSettings = () => { $('#b-settings').click(); return document.querySelector('.modal'); };
test('settings: without kept views a structure opens from home, but a redraw and an undo leave the view alone', () => {
  sel('structures/pressurized_crusher.json');
  const v = orbitView(); v.yaw = 2.5; saveView(v);
  renderAll(); eq(orbitView().yaw, 2.5, 'redraw');
  const f = curFile(); f.data[S.sel.i] = JSON.parse(JSON.stringify(curObj())); renderAll();
  eq(orbitView().yaw, 2.5, 'the same structure rebuilt');
  sel('structures/heated_smelter.json'); sel('structures/pressurized_crusher.json');
  eq(orbitView().yaw, VIEW_HOME.yaw, 'back from another');
});
test('settings: each cut direction has its own reversed wheel', () => {
  const wheel = d => $('#editor canvas.iso').dispatchEvent(new WheelEvent('wheel', { deltaY: d, ctrlKey: true, bubbles: true, cancelable: true }));
  for (const on of ['y', 'x', 'z']) {
    sel('structures/pressurized_crusher.json');
    for (const k of ['y', 'x', 'z']) setSetting('flipCut' + k.toUpperCase(), k === on);
    for (const k of ['y', 'x', 'z']) {
      document.querySelector('#editor .cutaxes button[data-axis=' + k + ']').click();
      const go = k === on ? -100 : 100;
      wheel(-go); eq(orbitView().cut, 0, on + ' reversed, ' + k + ' back'); wheel(go); eq(orbitView().cut, 1, on + ' reversed, ' + k + ' on');
    }
  }
});
test('o12: seen from below, the top cut takes the bottom layer first, and swaps as the camera passes the horizon', () => {
  eq(cutSide('y', orbitBasis({ ...VIEW_HOME, pitch: -0.3 })), -1);
  sel('structures/pressurized_crusher.json');
  const v = orbitView(); v.cut = 1; renderAll();
  const ys = () => [...new Set($('#editor canvas.iso')._scene.cells.filter(c => !c.side).map(c => c.y))].sort(), n = $('#editor canvas.iso')._scene.n;
  ok(ys().includes(0) && !ys().includes(n - 1), 'from above: ' + ys());
  const cv = $('#editor canvas.iso'), r = cv.getBoundingClientRect();
  const fire = (type, y) => cv.dispatchEvent(new PointerEvent(type, { clientX: r.left + 170, clientY: r.top + y, bubbles: true, button: 0, buttons: type === 'pointerup' ? 0 : 1, pointerId: 7 }));
  fire('pointerdown', 250); fire('pointermove', 130); fire('pointerup', 130);
  ok(orbitView().pitch < 0, 'below'); ok(!ys().includes(0) && ys().includes(n - 1), 'from below: ' + ys());
});
test('settings: the wheel can reverse only while the camera is on the opposite side, on top of the per-direction choice', () => {
  const wheel = d => $('#editor canvas.iso').dispatchEvent(new WheelEvent('wheel', { deltaY: d, ctrlKey: true, bubbles: true, cancelable: true }));
  for (const [far, own] of [[false, false], [true, false], [true, true]]) for (const k of ['y', 'x', 'z']) for (const opposite of [false, true]) {
    sel('structures/pressurized_crusher.json');
    // The other two directions are set the other way round, so a mix-up between them shows.
    for (const a of ['y', 'x', 'z']) setSetting('flipFar' + a.toUpperCase(), a === k ? far : !far);
    setSetting('flipCut' + k.toUpperCase(), own);
    const v = orbitView(); Object.assign(v, VIEW_HOME, { cutAxis: k }, !opposite ? {} : k === 'y' ? { pitch: -0.5 } : { yaw: VIEW_HOME.yaw + Math.PI }); renderAll();
    const go = (far && opposite) !== own ? -100 : 100, what = [k, far, own, opposite].join(' ');
    wheel(-go); eq(orbitView().cut, 0, what + ' back'); wheel(go); eq(orbitView().cut, 1, what + ' on');
    setSetting('flipCut' + k.toUpperCase(), false);
  }
});
test('settings: the gear dialog holds language, theme and the 3D options, and follows the language', () => {
  const was = document.documentElement.dataset.theme;
  try {
    let m = openSettings();
    const box = k => document.querySelector('.modal input[data-set=' + k + ']');
    eq(['keepView', 'flipCutY', 'flipCutX', 'flipCutZ', 'flipFarY', 'flipFarX', 'flipFarZ'].map(k => box(k).checked), [false, false, false, false, false, false, false]);
    box('keepView').click(); eq(setting('keepView'), true); eq(JSON.parse(localStorage.getItem('dmb-editor-settings')).keepView, true, 'stored');
    const th = $('#s-theme'); th.value = was === 'dark' ? 'light' : 'dark'; th.dispatchEvent(new Event('change'));
    ok(document.documentElement.dataset.theme !== was, 'theme');
    const l = $('#s-lang'); l.value = 'ja'; l.dispatchEvent(new Event('change'));
    eq(document.querySelectorAll('.modal').length, 1, 'one dialog'); ok(/設定/.test(document.querySelector('.modal').textContent), 'in Japanese');
    ok(!document.querySelector('header select, #b-theme'), 'nothing left in the header');
  } finally { LANG = 'en'; localStorage.setItem('dmb-editor-lang', 'en'); applyLang(); applyTheme(was); localStorage.setItem('dmb-editor-theme', was); document.querySelectorAll('.modal').forEach(x => x.remove()); }
});
test('side: opening the list of spots leaves the 3D view where it is', () => {
  // Headless Chrome is 800px wide, where the 3D view is below the grid anyway.
  let beside = 0;
  try {
  for (let w = 1000; w <= 1900; w += 100) {
  document.body.style.width = w + 'px';
  for (const l of ['ja', 'en']) {
    LANG = l; sel('structures/pressurized_crusher.json');
    curObj().tierStructures = [{ name: 'HeatedSmelter', tier: 1, offsets: [[5, 0, 0], [-5, 0, 0]] }]; renderAll();
    const fold = $('#editor .sidefold'), at = () => { const r = $('#editor canvas.iso').getBoundingClientRect(); return [r.left, r.top]; };
    fold.open = false; $('#editor canvas.iso').scrollIntoView({ block: 'center' }); const a = at(); fold.open = true; eq(at(), a, l + ' at ' + w + 'px');
    ok($('#editor .cutaxes').getBoundingClientRect().width <= $('#editor canvas.iso').getBoundingClientRect().width + 1, 'the cut row is no wider');
    ok(/Ctrl/.test($('#editor .cutaxes').textContent), 'the wheel hint');
    if ($('#editor canvas.iso').getBoundingClientRect().left > $('#editor table.paint').getBoundingClientRect().right) beside++;
  }
  }
  ok(beside, 'never beside the grid');
  } finally { LANG = 'en'; document.body.style.width = ''; }
});

(async () => {
  await tick(50);
  for (const [name, fn] of TESTS) {
    try { localStorage.removeItem('dmb-editor-views'); setSetting('keepView', false); for (const k of ['flipCutY', 'flipCutX', 'flipCutZ', 'flipFarY', 'flipFarX', 'flipFarZ']) setSetting(k, false); S.view = null; S.root = null; loadSample(); await fn(); console.log('PASS ' + name); }
    catch (e) { console.log('FAIL ' + name + ': ' + (e && e.message).replace(/"/g, "'") + ' ' + String(e && e.stack || '').split('\n').slice(1, 3).join(' | ')); }
  }
  console.log('DONE');
})();

// ---- OF2: forEach in the dictionary and the cookbook, and FE6: no top-bar sample button
test('of2: the dictionary and the cookbook explain forEach', () => {
  const dict = DICT.flatMap(g => g.items.map(([n, d, ex]) => tx(n) + tx(d) + ex)).join('\n');
  for (const w of ['forEach', 'except', 'overrides', 'abstract', 'material', '{m}']) ok(dict.includes(w), 'dict ' + w);
  ok(COOKBOOK.some(c => c.cat === C_FE && c.kind === 'recipe' && c.apply), 'cookbook entry with an insert button');
});
test('of2: the cookbook inserts forEach, except and overrides, and refuses a second forEach', () => {
  const find = k => COOKBOOK.find(c => c.cat === C_FE && c.json.includes(k));
  const r = { registryName: 'p', inputs: [], outputs: [] };
  let threw = false; try { find('"except"').apply(r); } catch { threw = true; }
  ok(threw, 'except needs a forEach');
  find('"forEach": { "m": { "material"').apply(r);
  eq(r.forEach, { m: { material: 'ingot*' } });
  find('"except"').apply(r); eq(r.except, ['Iron']);
  find('"overrides"').apply(r); eq(r.overrides, [{ for: ['Gold'], duration: 400 }]);
  threw = false; try { find('"forEach": { "m": { "material"').apply(r); } catch { threw = true; }
  ok(threw, 'second forEach');
});
test('fe6: the top bar has no sample button, the empty screen still offers one', () => {
  ok(!document.getElementById('b-sample'), 'b-sample');
  ok(typeof loadSample === 'function');
});

// ---- T3 2026-12-16: O3 view per structure name, O11 folding offsets list, O12 three cut axes
// O3 keeps each structure's view in localStorage under its kind and name, so it survives a reload and
// another structure; a rename carries it on. The runner clears the store before every test.
test('o3 store: a saved view comes back, an unknown or broken one starts from home', () => {
  let s = viewStorePut({}, 'structure:A', viewPatch({ ...VIEW_HOME, yaw: 1.5, pitch: 0.3, zoom: 2, px: 10, py: -4, cut: 2, cutAxis: 'x' }));
  const v = viewFromStore(s, 'structure:A');
  eq([v.yaw, v.pitch, v.zoom, v.px, v.py, v.cut, v.cutAxis], [1.5, 0.3, 2, 10, -4, 2, 'x']);
  eq(viewFromStore(s, 'structure:B'), { ...VIEW_HOME }, 'unknown');
  const bad = viewFromStore({ 'structure:A': { yaw: 'x', pitch: 9, zoom: 1e9, cut: -1, cutAxis: 'w' } }, 'structure:A');
  eq([bad.yaw, bad.pitch, bad.zoom, bad.cut, bad.cutAxis], [VIEW_HOME.yaw, PITCH_MAX, 12, 0, 'y'], 'broken');
  s = viewStorePut(s, 'structure:A', { sideShut: true });
  eq(s['structure:A'].sideShut, true, 'a patch keeps the rest'); eq(s['structure:A'].yaw, 1.5);
});
test('o3 store: the oldest entries go first past the limit', () => {
  let s = {};
  for (let i = 0; i < VIEW_STORE_MAX + 3; i++) s = viewStorePut(s, 'structure:N' + i, { yaw: i });
  s = viewStorePut(s, 'structure:N0', { yaw: 0 });
  eq(Object.keys(s).length, VIEW_STORE_MAX); ok(!('structure:N1' in s) && !('structure:N3' in s), 'oldest dropped'); ok('structure:N0' in s && 'structure:N4' in s, 'kept');
});
test('o3 store: a rename moves the entry and wins over one already under the new name', () => {
  const s = { 'structure:A': { yaw: 1 }, 'structure:B': { yaw: 2 }, 'structure:C': { yaw: 3 } };
  eq(viewStoreRename(s, 'structure:A', 'structure:Z'), { 'structure:B': { yaw: 2 }, 'structure:C': { yaw: 3 }, 'structure:Z': { yaw: 1 } });
  eq(viewStoreRename(s, 'structure:A', 'structure:B'), { 'structure:C': { yaw: 3 }, 'structure:B': { yaw: 1 } });
  eq(viewStoreRename(s, 'structure:Q', 'structure:Z'), s, 'nothing to move');
  eq(viewKeyOf('structure', { name: 'A' }), 'structure:A'); eq(viewKeyOf('pattern', { name: 'A' }), 'pattern:A'); eq(viewKeyOf('structure', {}), '');
});
test('o3: a structure gets its own view back after another one, and after a reload', () => {
  setSetting('keepView', true);
  sel('structures/pressurized_crusher.json');
  const cv = $('#editor canvas.iso'), r = cv.getBoundingClientRect();
  const fire = (type, x, y) => cv.dispatchEvent(new PointerEvent(type, { clientX: r.left + x, clientY: r.top + y, bubbles: true, button: 0, buttons: type === 'pointerup' ? 0 : 1, pointerId: 7 }));
  fire('pointerdown', 170, 140); fire('pointermove', 230, 170); fire('pointerup', 230, 170);
  const yaw = orbitView().yaw, pitch = orbitView().pitch;
  ok(yaw !== VIEW_HOME.yaw, 'turned');
  sel('structures/heated_smelter.json');
  eq(orbitView().yaw, VIEW_HOME.yaw, 'the other starts from home');
  sel('structures/pressurized_crusher.json');
  eq([orbitView().yaw, orbitView().pitch], [yaw, pitch], 'back');
  S.view = null; S.root = null; loadSample(); sel('structures/pressurized_crusher.json');
  eq([orbitView().yaw, orbitView().pitch], [yaw, pitch], 'after a reload');
});
test('o3: renaming a structure carries its view to the new name', async () => {
  setSetting('keepView', true);
  sel('structures/pressurized_crusher.json');
  const v = orbitView(); v.yaw = 2.5; saveView(v);
  const inp = $('#editor input[data-key=name]');
  inp.value = 'Crusher2'; inp.dispatchEvent(new Event('input')); await tick();
  eq(orbitView().yaw, 2.5, 'kept');
  const s = viewStoreRead();
  ok(!('structure:PressurizedCrusher' in s), 'old name gone'); eq(s['structure:Crusher2'].yaw, 2.5, 'stored under the new name');
});
test('o12: Ctrl + wheel cuts from the camera side, top from above', () => {
  eq(cutSide('y', orbitBasis(VIEW_HOME)), 1);
  eq(cutSide('y', orbitBasis({ ...VIEW_HOME, yaw: VIEW_HOME.yaw + Math.PI })), 1);
  // The home camera stands at +x and +z (the front row is nearest), so side and front cut the high end.
  eq([cutSide('x', orbitBasis(VIEW_HOME)), cutSide('z', orbitBasis(VIEW_HOME))], [1, 1]);
  const back = orbitBasis({ ...VIEW_HOME, yaw: VIEW_HOME.yaw + Math.PI });
  eq([cutSide('x', back), cutSide('z', back)], [-1, -1], 'turned half round');
  const q = orbitBasis({ ...VIEW_HOME, yaw: VIEW_HOME.yaw + Math.PI / 2 });
  eq([cutSide('x', q), cutSide('z', q)], [1, -1], 'a quarter turn swaps one of them');
});
test('o12: the cut keeps the far layers and marks the layer at the cut', () => {
  eq(cutKeep(1, 0, 5), { lo: -Infinity, hi: Infinity, face: null }, 'no cut');
  eq(cutKeep(1, 2, 5), { lo: -Infinity, hi: 2, face: 2 });
  eq(cutKeep(-1, 2, 5), { lo: 2, hi: Infinity, face: 2 });
  const st = cube([['AAA', 'AAA'], ['AAA', 'AAA']]);
  const xs = (opt) => [...new Set(orbitScene(st, opt).cells.map(c => c.x))].sort();
  eq(xs({ cut: 1, cutAxis: 'x', cutFrom: 1 }), [0, 1], 'from +x');
  eq(xs({ cut: 1, cutAxis: 'x', cutFrom: -1 }), [1, 2], 'from -x');
  const zs = [...new Set(orbitScene(st, { cut: 1, cutAxis: 'z', cutFrom: -1 }).cells.map(c => c.z))];
  eq(zs, [1], 'from the back');
  const sc = orbitScene(st, { cut: 1, cutAxis: 'x', cutFrom: 1 });
  eq(sc.cells.filter(c => !c.dim).map(c => c.x).filter((v, i, a) => a.indexOf(v) === i), [1], 'only the cut layer is lit');
  ok(sc.cells.find(c => c.x === 1).exposed.includes(2), 'the cut face opens');
  ok(orbitScene(st, {}).cells.every(c => !c.dim), 'nothing dim without a cut');
});
test('o12: side blocks above the structure are drawn when nothing is cut', () => {
  const st = cube([['A']]);
  const side = [{ x: 0, y: 3, z: 0, c: 'A', li: -1, st, side: 'S', spot: 0, at: '0:0' }];
  eq(orbitScene(st, { side }).cells.filter(c => c.side).length, 1, 'no cut');
  eq(orbitScene(st, { side, cut: 1 }).cells.filter(c => c.side).length, 0, 'cut at the same height');
});
test('o12: the axis buttons pick the cut and set it back to 0; Ctrl + wheel steps it', () => {
  setSetting('keepView', true);
  sel('structures/pressurized_crusher.json');
  const btn = k => [...document.querySelectorAll('#editor .cutaxes button')].find(b => b.dataset.axis === k);
  ok(btn('y') && btn('x') && btn('z'), 'three buttons'); ok(btn('y').classList.contains('on'), 'top by default');
  const wheel = () => { const cv = $('#editor canvas.iso'); cv.dispatchEvent(new WheelEvent('wheel', { deltaY: 100, ctrlKey: true, bubbles: true, cancelable: true })); };
  wheel(); wheel(); eq(orbitView().cut, 2, 'two layers');
  wheel(); eq(orbitView().cut, 2, 'stops before the last layer');
  btn('x').click();
  eq([orbitView().cutAxis, orbitView().cut], ['x', 0], 'side, back to 0'); ok(btn('x').classList.contains('on'), 'marked');
  wheel(); eq(orbitView().cut, 1);
  ok($('#editor canvas.iso')._scene.cells.some(c => c.dim), 'dimmed');
  eq(viewStoreRead()['structure:PressurizedCrusher'].cutAxis, 'x', 'remembered');
});
test('o12: turning the camera past the side swaps which end is cut', () => {
  sel('structures/pressurized_crusher.json');
  const v = orbitView(); v.cutAxis = 'z'; v.cut = 1; renderAll();
  const zsNow = () => [...new Set($('#editor canvas.iso')._scene.cells.map(c => c.z))].sort();
  eq(zsNow(), [0, 1], 'front row cut');
  const cv = $('#editor canvas.iso'), r = cv.getBoundingClientRect();
  const fire = (type, x) => cv.dispatchEvent(new PointerEvent(type, { clientX: r.left + x, clientY: r.top + 140, bubbles: true, button: 0, buttons: type === 'pointerup' ? 0 : 1, pointerId: 8 }));
  // 0.01 rad a pixel: 314 px is half a turn.
  fire('pointerdown', 10); fire('pointermove', 324); fire('pointerup', 324);
  eq(zsNow(), [1, 2], 'back row cut');
});
test('o11: the offsets list folds under its heading and stays folded', () => {
  addFile('structures/s9.json', SAMPLE9()); sel('structures/s9.json');
  const fold = () => $('#editor details.sidefold');
  ok(fold() && fold().open, 'open by default'); ok(fold().querySelector('.sidelist'), 'list inside');
  ok(!fold().contains($('#editor .sideview input')), 'the value boxes stay outside');
  fold().open = false; fold().dispatchEvent(new Event('toggle'));
  eq(viewStoreRead()['structure:TierStructureDemo'].sideShut, true, 'stored');
  sel('structures/pressurized_crusher.json'); sel('structures/s9.json');
  ok(!fold().open, 'still folded');
});

// ---- the shape card: grid, layer buttons, palette (written before renderShape was split up)
const CRUSHER = 'structures/pressurized_crusher.json';
const shapeRows = () => curObj().layers.map(l => getRows(l).join('/'));
const gridCell = (x, z) => $('#editor table.paint').rows[z].cells[x];
const gridMouse = (x, z, type, o = {}) => gridCell(x, z).dispatchEvent(new MouseEvent(type, { bubbles: type !== 'mouseenter', button: 0, ...o }));
const shapeButton = label => [...document.querySelectorAll('#editor .layers button')].find(b => b.textContent === t(label));
const openShape = (layer, brush) => { S.flipAll = false; S.layerClip = null; S.layer = layer; S.brush = brush; sel(CRUSHER); };
test('shape: dragging paints each cell passed, and stops when the button is up', () => {
  openShape(0, 'P');
  gridMouse(0, 0, 'mousedown'); gridMouse(1, 0, 'mouseenter'); gridMouse(1, 0, 'mouseup'); gridMouse(2, 0, 'mouseenter');
  eq(shapeRows()[0], 'PPC/CCC/CCC'); eq(gridCell(1, 0).textContent, 'P', 'the cell shows it at once');
});
test('shape: Shift + drag fills the rectangle, from any corner', () => {
  openShape(0, 'P');
  gridMouse(2, 2, 'mousedown', { shiftKey: true }); gridMouse(1, 1, 'mouseenter');
  eq(document.querySelectorAll('#editor table.paint td.rect').length, 4, 'marked');
  gridMouse(1, 1, 'mouseup');
  eq(shapeRows()[0], 'CCC/CPP/CPP');
});
test('shape: a right click picks the symbol under it', () => {
  openShape(1, 'C');
  gridMouse(1, 2, 'mousedown', { button: 2 });
  eq(S.brush, 'Q'); eq(shapeRows()[1], 'PPP/P P/PQP', 'not painted');
});
test('shape: layers are added, doubled and removed at the selected one', () => {
  openShape(1, 'P');
  shapeButton('dup').click(); eq([S.layer, shapeRows()[2]], [2, 'PPP/P P/PQP'], 'doubled');
  shapeButton('del').click(); eq(shapeRows(), ['CCC/CCC/CCC', 'PPP/P P/PQP', 'CCC/CCC/CCC'], 'removed');
  S.layer = 1; renderAll();
  shapeButton('addAbove').click(); eq([S.layer, shapeRows()[1]], [1, '   /   /   '], 'above');
  shapeButton('addBelow').click(); eq([S.layer, shapeRows().length], [2, 5], 'below');
});
test('shape: a copied layer is pasted over another', () => {
  openShape(1, 'P');
  shapeButton('copyLayer').click(); S.layer = 0; renderAll(); shapeButton('pasteLayer').click();
  eq(shapeRows()[0], 'PPP/P P/PQP');
});
test('shape: flips turn the selected layer, or every layer when asked', () => {
  openShape(1, 'P'); curObj().layers[0].rows = ['CPP', 'CCC', 'CCC']; curObj().layers[1].rows = ['P', 'PPQ', 'CCC']; renderAll();
  shapeButton('flipH').click(); eq(shapeRows().slice(0, 2), ['CPP/CCC/CCC', '  P/QPP/CCC'], 'across, one layer');
  S.flipAll = true; shapeButton('flipV').click(); eq(shapeRows().slice(0, 2), ['CCC/CCC/CPP', 'CCC/QPP/  P'], 'back to front, all');
  S.flipAll = false;
});
test('shape: a quarter turn swaps width and depth', () => {
  openShape(0, 'P'); curObj().layers = [{ rows: ['CPQ', 'PPC'] }, { rows: ['C'] }]; renderAll();
  shapeButton('rotShape').click();
  eq(shapeRows(), ['PC/PP/CQ', ' C/  /  ']);
});
test('shape: the size boxes cut and pad every layer', () => {
  openShape(0, 'P');
  const set = (k, v) => { const i = document.querySelectorAll('#editor .layers input[type=number][min="1"]')[k]; i.value = v; i.dispatchEvent(new Event('change')); };
  set(0, 4); set(1, 2);
  eq(shapeRows(), ['CCC /CCC ', 'PPP /P P ', 'CCC /CCC ']);
});
test('shape: the palette picks a brush, adds a symbol and takes a dropped item', () => {
  openShape(0, 'C');
  const sw = c => [...document.querySelectorAll('#editor .palette .sw')].find(x => x.title === describeMapping(curObj().mappings[c]));
  sw('P').click(); eq(S.brush, 'P'); ok(sw('P').classList.contains('sel'), 'marked');
  const drop = id => { const d = new DataTransfer(); d.setData('text/plain', id); $('#editor .palette').dispatchEvent(new DragEvent('drop', { dataTransfer: d, bubbles: true, cancelable: true })); };
  drop('minecraft:sponge'); const c = S.brush; eq(curObj().mappings[c], 'minecraft:sponge', 'a new symbol');
  S.brush = 'P'; drop('minecraft:sponge'); eq(S.brush, c, 'the same item again reuses it');
  $('#editor .palette > button').click(); eq(curObj().mappings[S.brush], '', 'an empty symbol');
});
test('shape: copy and double take what was just painted, also where a layer is a plain array', () => {
  const f = S.files.find(x => x.kind === 'pattern'); S.sel = { fi: S.files.indexOf(f), i: 0 }; S.layer = 0; S.brush = 'G'; renderAll();
  ok(Array.isArray(curObj().layers[0]), 'a plain array');
  gridMouse(0, 0, 'mousedown'); gridMouse(0, 0, 'mouseup');
  shapeButton('copyLayer').click(); eq(S.layerClip[0], 'GSS', 'copied');
  shapeButton('dup').click(); eq(shapeRows().slice(0, 2), ['GSS/SQS/SSS', 'GSS/SQS/SSS'], 'doubled');
});
// ---- docs audit 2026-12-17 DA4: the sphere's offset box read /-?d+/ and dropped every number
test('shape: a sphere keeps the centre offset typed into its box', () => {
  const f = S.files.find(x => x.kind === 'pattern'); S.sel = { fi: S.files.indexOf(f), i: 0 };
  const p = curObj(); delete p.layers; p.shape = { type: 'sphere', radius: 4, symbol: 'S' }; renderAll();
  const box = () => $('#editor input[placeholder="0 0 0"]');
  box().value = '1 -2 3'; box().dispatchEvent(new Event('input'));
  eq(curObj().shape.offset, [1, -2, 3], 'stored');
  renderAll(); eq(box().value, '1 -2 3', 'shown again');
});
// ---- L9: a condition can carry a description (docs/jp/recipes/conditions.md, "カスタム表示文")
test('description: a condition with one still reads as its own kind', () => {
  eq(condKind({ weather: 'rain', description: 'Needs rain' }), 'weather');
  eq(condKind({ not: { weather: 'rain' }, description: 'No rain' }), 'not');
  eq(condKind({ or: [{ expression: 'a' }], description: 'x' }), 'or');
  eq(condKind({ biome: 'Plains', description: 'x' }), 'biome');
  eq(condKind({ description: 'x' }), 'raw');
});
test('description: the box on a condition row writes and clears the key', () => {
  const f = S.files.find(x => x.kind === 'recipe'); const c = { weather: 'rain' };
  const row = condRow(c, () => { }, null);
  const box = row.querySelector('input[data-key="description"]');
  ok(box, 'a description box');
  box.value = '@mypack.cond.rain'; box.dispatchEvent(new Event('input'));
  eq(c, { weather: 'rain', description: '@mypack.cond.rain' }, 'written');
  box.value = ''; box.dispatchEvent(new Event('input'));
  eq(c, { weather: 'rain' }, 'cleared');
});
test('description: a raw condition gets no box (its JSON already holds the key)', () => {
  ok(!condRow({ foo: 1 }, () => { }, null).querySelector('input[data-key="description"]'), 'no box');
});
test('description: changing the kind keeps the description', () => {
  const c = { weather: 'rain', description: 'Needs rain' }; let out;
  const row = condRow(c, v => { out = v; }, null);
  const sel = row.querySelector('select'); sel.value = 'dimension'; sel.dispatchEvent(new Event('change'));
  eq(out.description, 'Needs rain', 'kept'); eq(condKind(out), 'dimension', 'new kind');
});
test('description: the recipe preview shows it in place of the generated text, and @@ shows one @', () => {
  eq(condText({ weather: 'rain', description: 'Needs rain on the roof' }), 'Needs rain on the roof');
  eq(condText({ weather: 'rain', description: '@@home' }), '@home');
});
// Picking JSON wrapped the condition in { and: [...] } each time, so the nesting grew (LD1, 2026-12-26).
test('conditions: picking JSON shows the condition as it is, and leaving JSON keeps it', () => {
  const c = { weather: 'rain', description: 'Needs rain' }; let cur = c;
  const pick = v => { const s = condRow(cur, x => { cur = x; }, null).querySelector('select'); s.value = v; s.dispatchEvent(new Event('change')); };
  const shown = () => condRow(cur, () => { }, null).querySelector('select').value;
  pick('raw'); eq(cur, c, 'unchanged'); eq(shown(), 'raw', 'shown as JSON');
  pick('raw'); eq(cur, c, 'still unchanged');
  pick('weather'); eq(cur, c, 'back to its own kind'); eq(shown(), 'weather');
  pick('raw'); pick('or'); eq(cur, { or: [c], description: 'Needs rain' }, 'JSON to or'); eq(shown(), 'or');
});
