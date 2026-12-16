function renderRecipe(ed, f, r) {
  const group = recipeGroupOf(f, r);
  if (f.captured) ed.append(h('section', { class: 'card capcard' },
    h('h2', null, t('capturedTitle')),
    h('div', { class: 'small' }, t('capturedBody')),
    h('div', { class: 'row' }, h('button', { class: 'pri', onclick: () => moveToHandFile(f, r) }, t('moveTo', `recipes/${safeName(group)}.json`)))));
  ed.append(h('div', { id: 'guide-slot' })); refreshGuide();
  ed.append(problemsCard());
  ed.append(neiCard(r));
  const parents = f.data.recipes.filter(x => x.abstract && x !== r && x.registryName).map(x => [x.registryName]);
  if (r.parent && !parents.some(([p]) => p === r.parent)) parents.push([r.parent, t('otherFile', r.parent)]);
  ed.append(h('section', { class: 'card', 'data-sec': 'basics' }, h('h2', null, t('basics')), h('div', { class: 'grid2' },
    ...(f.form === 'array' || f.form === 'single' ? [] : [h('label', null, t('fileGroup')), h('span', { class: 'groupcell' }, groupSelect(f, r, true), h('span', { class: 'mute small' }, t('fileGroupNote', f.data.recipes.length)))]),
    h('label', null, t('group')), h('span', { class: 'groupcell' }, groupSelect(f, r), groupSource(f, r),
      structuresForGroup(group).length ? h('div', { class: 'mute small', style: 'margin-top:4px' }, t('runsOnBtn') + ' ', ...structuresForGroup(group).map(s => h('button', { class: 'mini gomachine', title: t('goMachineTip'), onclick: () => openObject(s) }, '→ ' + (s.displayName || s.name)))) : null),
    h('label', null, t('displayName')), textField(r, 'name'),
    h('label', null, t('durationLabel')), exprField(r, 'duration', { ph: t('durationPh'), ctx: 'duration' }),
  ), advGroup('rcBasics', t('advanced'), [['registryName', 'registryName'], ['priority', t('priority')], ['parent', t('parent')], ['abstract', t('abstractLabel')]].filter(([k]) => has(r, k)).map(([, l]) => l),
    h('div', { class: 'grid2' },
      h('label', null, 'registryName'), textField(r, 'registryName', { ph: t('regNamePh') }),
      h('label', null, t('priority')), textField(r, 'priority', { num: true, w: 60 }),
      h('label', null, t('parent')), selectField(r, 'parent', [['', t('none')], ...parents], { editor: true }),
      h('label', null, ''), boolField(r, 'abstract', t('abstractLabel')),
    ))));
  ed.append(h('div', { class: 'cols' },
    h('section', { class: 'card', 'data-sec': 'inputs' }, h('h2', null, t('inputs')), ioList(r, 'inputs', 'in', group)),
    h('section', { class: 'card', 'data-sec': 'outputs' }, h('h2', null, t('outputs')), ioList(r, 'outputs', 'out', group))));
  const fe = advGroup('rcForEach', t('feTitle'), ['forEach', 'except', 'overrides'].filter(k => has(r, k)), forEachCard(r));
  if (mergedRecipe(r).forEach) fe.open = true;
  ed.append(fe);
  const advSet = [['conditions', t('conds')], ['decorators', t('decorators')], ['tiers', t('reqTier')], ['onStart', t('varAssign')], ['onComplete', t('varAssign')]].filter(([k]) => has(r, k)).map(([, l]) => l);
  ed.append(advGroup('rcCards', t('advRecipe'), [...new Set(advSet)], conditionsCard(r), decoratorsCard(r, group), tiersCard(r, group),
    h('section', { class: 'card', 'data-sec': 'varAssign' }, h('h2', null, t('varAssign'), h('span', { class: 'hint' }, t('varAssignHint'))),
      h('div', { class: 'cols' }, h('div', null, h('div', { class: 'mute small' }, t('onStartLabel')), exprListField(r, 'onStart', 'action', "var('heat') += 10")),
        h('div', null, h('div', { class: 'mute small' }, t('onCompleteLabel')), exprListField(r, 'onComplete', 'action', "var('runs') += 1"))))));
  ed.append(h('div', { class: 'row' },
    h('button', { onclick: () => { f.data.recipes.splice(S.sel.i + 1, 0, cloneRecipe(r, f)); S.sel.i++; changed({ editor: true }); } }, t('dupRecipe')),
    moveRecipeSelect(f, r),
    h('button', { class: 'del', onclick: () => { if (!confirm(t('confirmDelete'))) return; f.data.recipes.splice(S.sel.i, 1); S.sel = f.data.recipes.length ? { fi: S.sel.fi, i: Math.max(0, S.sel.i - 1) } : null; changed({ editor: true }); } }, t('del'))));
}
// The delete button at the bottom of a structure or structure IO editor (the recipe editor has its own row).
function deleteRow(askKey) {
  return h('div', { class: 'row' }, h('button', { class: 'del', onclick: () => { if (confirm(t(askKey))) deleteSelected(); } }, t('del')));
}
// Removes the open structure, structure IO or recipe from its file; undo brings it back.
function deleteSelected() {
  const f = curFile(), o = curObj(); if (!f || !o) return;
  const list = f.kind === 'recipe' ? f.data.recipes : f.data;
  const label = o.displayName || o.name || o.registryName || '#' + (S.sel.i + 1);
  list.splice(S.sel.i, 1); f.dirty = true;
  if (f.kind === 'pattern') S.patterns = new Set(S.files.filter(x => x.kind === 'pattern').flatMap(x => x.data.map(p => p.name)));
  S.sel = list.length ? { fi: S.sel.fi, i: Math.min(S.sel.i, list.length - 1) } : null;
  refreshLists(); renderAll(); toast(t('deletedObj', label));
}
// Takes a file out of the editor. A file that exists on disk is remembered and removed when saving.
function deleteFile(fi) {
  const f = S.files[fi];
  if (f.orig != null) S.removed.set(f.path, { orig: f.orig, handle: f.handle });
  S.files.splice(fi, 1);
  if (S.sel) S.sel = S.sel.fi === fi ? null : S.sel.fi > fi ? { ...S.sel, fi: S.sel.fi - 1 } : S.sel;
  S.patterns = new Set(S.files.filter(x => x.kind === 'pattern').flatMap(x => x.data.map(p => p.name)));
  refreshLists(); renderAll(); toast(t('deletedFile', f.path));
}
// Puts a file back as it is on disk, or takes out a new file that was never saved; undo brings the changes back.
function discardFile(fi) {
  const f = S.files[fi];
  if (!confirm(t(f.orig == null ? 'discardNewAsk' : 'discardAsk1', f.path))) return;
  if (f.orig == null) S.files.splice(fi, 1);
  else addFile(f.path, JSON.parse(f.orig), f.handle, f.raw);
  if (S.sel && S.sel.fi === fi) {
    const nf = f.orig == null ? null : S.files[fi], n = nf ? (nf.kind === 'recipe' ? nf.data.recipes : nf.data).length : 0;
    S.sel = n ? { fi, i: Math.min(S.sel.i, n - 1) } : null;
  } else if (S.sel && f.orig == null && S.sel.fi > fi) S.sel = { ...S.sel, fi: S.sel.fi - 1 };
  S.patterns = new Set(S.files.filter(x => x.kind === 'pattern').flatMap(x => x.data.map(p => p.name)));
  refreshLists(); renderAll(); toast(t('discarded', f.path));
}
// Files removed in the editor that still exist on disk.
// True when nothing unsaved would be lost by reading files again, or when the user agrees to lose it.
function mayDiscard() { return !(S.files.some(f => f.dirty) || pendingDeletes().length) || confirm(t('discardAsk')); }
function pendingDeletes() { const live = new Set(S.files.map(f => f.path)); return [...S.removed.keys()].filter(p => !live.has(p)); }
async function removeFromDisk(path) {
  const parts = path.split('/'); let d = S.root;
  for (const p of parts.slice(0, -1)) d = await d.getDirectoryHandle(p);
  await d.removeEntry(parts.at(-1));
  S.removed.delete(path);
}
function cloneRecipe(r, f) {
  const c = JSON.parse(JSON.stringify(r));
  if (c.registryName) { let n = 2; while (f.data.recipes.some(x => x.registryName === `${r.registryName}_${n}`)) n++; c.registryName = `${r.registryName}_${n}`; }
  return c;
}
function safeName(g) { const s = String(g).replace(/[^A-Za-z0-9_.-]/g, '_'); return /^(con|nul|prn|aux|com\d|lpt\d|\.|\.\.)$/i.test(s) ? '_' + s : s; }

// Moves a recipe to another recipe file, or to a new one at a path. The recipe keeps the group it ran on:
// where the target's header names another group, the recipe gets its own group.
function patternNames(v) { return (Array.isArray(v) ? v : [v]).filter(n => typeof n === 'string' && n); }
function findPattern(name) { return S.files.filter(x => x.kind === 'pattern').flatMap(x => x.data).find(p => p.name === name); }
// The recipes naming a structure IO, as [file, recipe], decorator outputs included.
function patternUsers(name) {
  const uses = o => o && patternNames(o.pattern).includes(name);
  return S.files.filter(f => f.kind === 'recipe').flatMap(f => f.data.recipes.filter(r => [...(r.inputs || []), ...(r.outputs || []),
  ...(r.decorators || []).flatMap(d => (d.bonus || d).outputs || [])].some(uses)).map(r => [f, r]));
}
function patternUserLinks(p) {
  const users = p.name ? patternUsers(p.name) : [];
  if (!users.length) return [h('label', null, t('patUsedBy')), h('span', { class: 'mute small' }, t('patUnused'))];
  const machines = [...new Set(users.flatMap(([f, r]) => structuresForGroup(recipeGroupOf(f, r))))];
  return [h('label', null, t('patUsedBy')), h('span', { class: 'row' },
    machines.map(s => h('button', { class: 'mini gomachine', title: t('goMachineTip'), onclick: () => openObject(s) }, '→ ' + (s.displayName || s.name))),
    users.map(([, r], k) => h('button', { class: 'mini gorecipe', onclick: () => openObject(r) }, '→ ' + (r.name || r.registryName || '#' + (k + 1)))))];
}
function moveRecipe(f, r, to) {
  const group = recipeGroupOf(f, r);
  let target = typeof to === 'string' ? S.files.find(x => x.path === to) : to;
  if (!target) { target = { path: to, kind: 'recipe', data: { group, recipes: [] }, form: 'header', dirty: true, orig: null }; S.files.push(target); S.files.sort((a, b) => a.path.localeCompare(b.path)); }
  if (target === f) return;
  f.data.recipes.splice(f.data.recipes.indexOf(r), 1); f.dirty = true;
  delete r.machine;
  if (fileGroupOf(target) === group) delete r.group; else r.group = group;
  target.data.recipes.push(r); target.dirty = true;
  S.sel = { fi: S.files.indexOf(target), i: target.data.recipes.length - 1 };
  toast(t('movedTo', target.path));
  renderAll();
}
function moveRecipeSelect(f, r) {
  const others = S.files.filter(x => x.kind === 'recipe' && x !== f && !x.captured);
  return h('select', {
    class: 'moverecipe', title: t('moveRecipeTip'), onchange: e => {
      let to = e.target.value; e.target.value = '';
      if (to === '\u0000new') {
        const name = (prompt(t('moveRecipeAsk'), `recipes/${safeName(recipeGroupOf(f, r))}_2.json`) || '').trim();
        if (!name) return;
        to = (/^recipes\//.test(name) ? name : 'recipes/' + name).replace(/(\.json)?$/, '.json');
      }
      if (to) moveRecipe(f, r, to);
    }
  }, h('option', { value: '' }, t('moveRecipe')), others.map(x => h('option', { value: x.path }, x.path + (x.data.group ? `（${x.data.group}）` : ''))),
    h('option', { value: '\u0000new' }, t('moveRecipeNew')));
}
function moveToHandFile(f, r) {
  const group = recipeGroupOf(f, r);
  const path = `recipes/${safeName(group)}.json`;
  let target = S.files.find(x => x.kind === 'recipe' && !x.captured && x.data.group === group);
  if (!target) { target = { path, kind: 'recipe', data: { group, recipes: [] }, dirty: true, orig: null }; S.files.push(target); }
  f.data.recipes.splice(f.data.recipes.indexOf(r), 1); f.dirty = true;
  target.data.recipes.push(r); target.dirty = true; target.movedIn = true;
  S.sel = { fi: S.files.indexOf(target), i: target.data.recipes.length - 1 };
  toast(t('movedTo', target.path));
  renderAll();
}

