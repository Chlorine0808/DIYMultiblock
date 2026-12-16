// ---------------------------------------------------------------- tree
function fileRow(f, fi) {
  return h('div', { class: 'file' }, f.dirty ? h('span', { class: 'dirty' }, '●') : null, h('span', { class: 'fname' }, f.path),
    f.captured ? h('span', { class: 'badge cap', title: t('capturedTip') }, 'capture') : null,
    f.dirty ? h('button', { class: 'mini fdiscard', title: t(f.orig == null ? 'discardNewTip' : 'discardTip'), onclick: e => { e.stopPropagation(); discardFile(fi); } }, '↺') : null,
    h('button', { class: 'mini del fdel', title: t('delFileTip'), onclick: e => { e.stopPropagation(); deleteFile(fi); } }, '×'));
}
function renderTree() {
  const tr = $('#tree'); tr.replaceChildren();
  const isSel = (fi, i) => S.sel && S.sel.fi === fi && S.sel.i === i;
  const pick = (fi, i) => () => { S.sel = { fi, i }; S.layer = 0; renderAll(); };
  const failed = new Map();
  for (const e of S.loadErrors || []) { const at = loadErrorTarget(e); if (at) failed.set(at.fi + ':' + at.i, [...(failed.get(at.fi + ':' + at.i) || []), e.message]); }
  const mark = (fi, i) => failed.has(fi + ':' + i) ? h('span', { class: 'lemark', title: failed.get(fi + ':' + i).join('\n') }, '!') : null;
  // One tab per kind. A newly opened object (from the search or a check) brings its tab forward; otherwise the chosen tab stays.
  const open = curObj();
  if (open && open !== S.treeFollow) S.treeTab = curFile().kind;
  S.treeFollow = open;
  const tab = S.treeTab || 'structure';
  const count = kind => S.files.filter(f => f.kind === kind).reduce((n, f) => n + (kind === 'recipe' ? f.data.recipes : f.data).length, 0);
  const anyErr = kind => [...failed.keys()].some(k => (S.files[+k.split(':')[0]] || {}).kind === kind);
  tr.append(h('div', { class: 'tabs treetabs' }, [['structure', 'structures'], ['recipe', 'recipes'], ['pattern', 'patterns']].map(([k, l]) =>
    h('button', { class: k === tab ? 'on' : '', 'data-tree-tab': k, onclick: () => { S.treeTab = k; renderTree(); } },
      anyErr(k) ? h('span', { class: 'lemark' }, '!') : null, t(l), ' ', h('span', { class: 'badge' }, count(k))))));
  if (tab === 'structure') tr.append(h('h3', null, t('structures'), h('button', { class: 'mini', onclick: openNewMenu }, t('newBtn'))));
  S.files.forEach((f, fi) => {
    if (f.kind !== 'structure' || tab !== 'structure') return;
    tr.append(fileRow(f, fi));
    f.data.forEach((st, i) => tr.append(h('div', { class: 'item' + (isSel(fi, i) ? ' sel' : ''), onclick: pick(fi, i) }, mark(fi, i), st.displayName || st.name || t('noName'))));
  });
  if (tab === 'pattern') tr.append(h('h3', null, t('patterns'), h('button', { class: 'mini', onclick: newPattern }, t('newBtn'))));
  S.files.forEach((f, fi) => {
    if (f.kind !== 'pattern' || tab !== 'pattern') return;
    tr.append(fileRow(f, fi));
    f.data.forEach((p, i) => tr.append(h('div', { class: 'item' + (isSel(fi, i) ? ' sel' : ''), onclick: pick(fi, i) }, mark(fi, i), p.name || t('noName'))));
  });
  if (tab !== 'recipe') return followTree();
  tr.append(h('h3', null, t('recipes'), h('button', { class: 'mini', onclick: () => openRecipeMenu() }, t('newBtn'))));
  S.files.forEach((f, fi) => {
    if (f.kind !== 'recipe') return;
    tr.append(fileRow(f, fi));
    const rs = f.data.recipes;
    // The open recipe is taken before the move: after it, its old index holds another recipe.
    const open = S.sel && S.sel.fi === fi ? rs[S.sel.i] : null;
    rs.forEach((r, i) => tr.append(sortable(h('div', { class: 'item' + (isSel(fi, i) ? ' sel' : ''), onclick: pick(fi, i) },
      mark(fi, i), r.abstract ? h('span', { class: 'badge' }, t('abstractBadge')) : null, ' ', r.name || r.registryName || `#${i + 1}`), rs, i, () => {
        if (open) S.sel = { fi, i: rs.indexOf(open) };
        f.dirty = true; renderAll();
      })));
  });
  tr.append(h('div', { class: 'help' },
    h('b', null, t('captureHelp')), h('br'),
    t('captureStep1'), h('br'), t('captureStep2'), h('br'), t('captureStep3'), h('br'), t('captureStep4')));
  followTree();
}
// Scrolls the list to the open object when another one was opened, so an edit leaves the list where the user scrolled it.
function followTree() {
  const key = S.sel && curFile() ? curFile().path + ':' + S.sel.i : null;
  if (key === S.treeAt) return;
  const row = $('#tree .item.sel');
  if (key && !row) return;
  S.treeAt = key;
  if (!row) return;
  const list = $('aside'), box = list.getBoundingClientRect(), r = row.getBoundingClientRect();
  if (r.top >= $('#tree .treetabs').getBoundingClientRect().bottom && r.bottom <= box.bottom) return;
  list.scrollTop += (r.top + r.bottom) / 2 - (box.top + box.bottom) / 2;
}

// ---------------------------------------------------------------- editor
// Rebuilds the editor, then fills its checks again: the rebuild leaves the global and problem cards empty,
// and an empty card above the edited one would scroll the page.
function renderEditor() {
  const ed = $('#editor'); ed.replaceChildren(globalCard());
  const f = curFile();
  if (!f) {
    ed.append(h('section', { class: 'card' }, h('h2', null, t('startTitle')),
      h('p', null, t('start1')), h('p', null, t('start2')), CAN_WRITE_FOLDER ? null : h('p', { class: 'st warn', style: 'white-space:normal' }, t('fxNote')),
      h('p', null, h('button', { class: 'pri', onclick: () => { if (mayDiscard()) loadSample(); } }, t('trySample')))));
    renderGlobal();
    return;
  }
  if (f.kind === 'structure') renderStructure(ed, f.data[S.sel.i]);
  else if (f.kind === 'pattern') renderPattern(ed, f.data[S.sel.i]);
  else renderRecipe(ed, f, f.data.recipes[S.sel.i]);
  renderProblems();
}

function globalCard() { return h('section', { class: 'card', id: 'global-card' }); }
function problemsCard() { return h('section', { class: 'card', id: 'probs-card' }, h('h2', null, t('checks')), h('ul', { class: 'probs', id: 'probs' })); }

