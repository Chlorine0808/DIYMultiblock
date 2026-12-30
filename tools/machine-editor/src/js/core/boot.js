// ---------------------------------------------------------------- theme and language
// Stored choices win; otherwise follow the system and browser settings.
function applyTheme(th) { document.documentElement.dataset.theme = th; }
applyTheme(localStorage.getItem('dmb-editor-theme') || (matchMedia('(prefers-color-scheme: dark)').matches ? 'dark' : 'light'));
function showSettings() {
  const close = () => m.remove();
  const pick = (id, value, options, onpick) => { const s = h('select', { id, onchange: e => onpick(e.target.value) }, options.map(([v, l]) => h('option', { value: v }, l))); s.value = value; return s; };
  const check = (key, label, tip) => h('div', { class: 'row' }, h('label', { title: tip || null }, h('input', { type: 'checkbox', 'data-set': key, checked: setting(key), onchange: e => { setSetting(key, e.target.checked); if (key === 'keepView') saveView(); } }), ' ', label));
  const m = h('div', { class: 'modal', 'data-esc': '1', onclick: e => { if (e.target === m) close(); } }, h('div', { class: 'box', style: 'width:min(460px,92vw)' },
    h('h2', null, t('settings')),
    h('div', { class: 'body' },
      h('div', { class: 'row' }, h('label', { for: 's-lang' }, 'Language / 言語'), pick('s-lang', LANG, [['ja', '日本語'], ['en', 'English']], v => {
        LANG = v; localStorage.setItem('dmb-editor-lang', LANG); applyLang(); refreshLists(); renderAll();
        close(); showSettings(); $('#s-lang').focus();
      })),
      h('div', { class: 'row' }, h('label', { for: 's-theme' }, t('setTheme')), pick('s-theme', document.documentElement.dataset.theme, [['light', t('themeLight')], ['dark', t('themeDark')]], v => {
        localStorage.setItem('dmb-editor-theme', v); applyTheme(v); renderAll();
      })),
      check('keepView', t('setKeepView'), t('setKeepViewTip')), ['Y', 'X', 'Z'].map(a => check('flipCut' + a, t('setFlipCut' + a))), ['Y', 'X', 'Z'].map(a => check('flipFar' + a, t('setFlipFar' + a), t('setFlipFarTip')))),
    h('div', { class: 'foot' }, h('button', { onclick: close }, 'OK'))));
  document.body.append(m);
}
$('#b-settings').onclick = showSettings;
function showDirNote() { const el = $('#dir-note'); el.textContent = el.title = S.dirNote ? S.dirNote() : t('noFolder'); }
// Fills the static elements marked with data-t (text) and data-t-title (tooltip).
function applyLang() {
  document.documentElement.lang = LANG;
  document.title = t('appTitle');
  document.querySelectorAll('[data-t]').forEach(el => { el.textContent = t(el.dataset.t); });
  document.querySelectorAll('[data-t-title]').forEach(el => { el.title = t(el.dataset.tTitle); });
  if (!CAN_WRITE_FOLDER) { const fx = $('#fx-note'); fx.hidden = false; fx.textContent = t('fxBadge'); fx.title = t('fxNote'); fx.onclick = () => toast(t('fxNote')); }
  if (!CAN_WRITE_FOLDER) { $('#b-saveall').textContent = t('saveAllZip'); $('#b-open').title = t('openTipRO') + '\n' + t('fxNote'); }
  const ro = $('#b-reopen'); if (!ro.hidden) { ro.textContent = t('reopen', ro.dataset.name); ro.title = t('reopenTip'); }
  showDirNote();
}

// ---------------------------------------------------------------- wiring
$('#b-open').onclick = openFolder;
$('#b-undo').onclick = undo;
function showKeys() {
  const close = () => m.remove();
  const m = h('div', { class: 'modal', 'data-esc': '1', onclick: e => { if (e.target === m) close(); } }, h('div', { class: 'box', style: 'width:min(460px,92vw)' },
    h('h2', null, t('keysTitle')),
    h('div', { class: 'body' }, h('table', { class: 'mats' }, tx(MSG.keyList).map(([k, d]) => h('tr', null, h('td', null, h('code', null, k)), h('td', null, d))))),
    h('div', { class: 'foot' }, h('button', { onclick: close }, 'OK'))));
  document.body.append(m);
}
$('#b-keys').onclick = showKeys;
// Shortcuts that work everywhere (save, search) and ones that only work outside text fields (layers, palette, help).
window.addEventListener('keydown', e => {
  if (e.isComposing || e.keyCode === 229) return;
  const k = e.key.toLowerCase(), mod = e.ctrlKey || e.metaKey, inField = !!e.target.closest('input, textarea, select');
  if (mod && !e.shiftKey && k === 's') { e.preventDefault(); $('#b-saveall').click(); return; }
  if (mod && e.shiftKey && k === 'f') { e.preventDefault(); showTab('find'); $('#tab-find .search').focus(); $('#tab-find .search').select(); return; }
  if (e.key === 'Escape') { const m = document.querySelector('.modal[data-esc]'); if (m) m.remove(); return; }
  if (inField || mod) return;
  const st = curObj(), layered = st && Array.isArray(st.layers) && st.layers.length && $('#editor table.paint');
  if (e.altKey && (e.key === 'ArrowUp' || e.key === 'ArrowDown') && layered) {
    e.preventDefault(); S.layer = Math.max(0, Math.min(st.layers.length - 1, S.layer + (e.key === 'ArrowUp' ? -1 : 1))); renderAll(); return;
  }
  if (/^[1-9]$/.test(e.key) && layered) {
    const sws = document.querySelectorAll('#editor .palette .sw'); const sw = sws[+e.key - 1];
    if (sw) { e.preventDefault(); sw.click(); } return;
  }
  if (e.key === '?') { e.preventDefault(); showKeys(); return; }
  if (e.key === 'F2') { const inp = $('#editor [data-sec="basics"] input[data-key="name"]'); if (inp) { e.preventDefault(); inp.focus(); inp.select(); } return; }
  if ((e.key === 'Delete' || e.key === 'Backspace') && S.sel && !document.querySelector('.modal')) { e.preventDefault(); deleteSelected(); }
});
$('#b-redo').onclick = redo;
// Inside text fields the browser's own undo applies; elsewhere these undo the editor's steps.
window.addEventListener('keydown', e => {
  if (!(e.ctrlKey || e.metaKey) || e.target.closest('input, textarea, select')) return;
  const k = e.key.toLowerCase();
  if (k === 'z' && !e.shiftKey) { e.preventDefault(); undo(); }
  else if (k === 'y' || (k === 'z' && e.shiftKey)) { e.preventDefault(); redo(); }
});
$('#b-reload').onclick = () => readFolder();
$('#b-files').onclick = () => $('#f-json').click();
$('#b-items').onclick = () => $('#f-items').click();
$('#f-json').onchange = async e => {
  for (const file of e.target.files) {
    const kind = prompt(t('fileKind', file.name), /recipe/i.test(file.name) ? 'r' : 's');
    if (!kind) continue;
    const dir = { s: 'structures/', r: 'recipes/', c: 'recipes/captured/', p: 'structure_io/' }[kind.trim()[0]] || 'structures/';
    try { addFile(dir + file.name, JSON.parse(await file.text())); } catch (err) { toast(`${file.name}: ${err.message}`); }
  }
  e.target.value = ''; refreshLists(); renderAll();
};
$('#f-items').onchange = async e => {
  const file = e.target.files[0]; if (!file) return;
  const text = await file.text(); let ids;
  try { ids = [].concat(JSON.parse(text)).map(String); } catch { ids = text.split(/\r?\n/).map(s => s.trim()).filter(s => s && !s.startsWith('#')); }
  ids.forEach(i => S.items.add(i)); refreshLists(); toast(t('idsAdded', ids.length)); e.target.value = '';
};
$('#b-copy').onclick = async () => { await navigator.clipboard.writeText($('#pv').textContent); toast(t('copied')); };
$('#b-dl').onclick = () => { const f = curFile(); if (f) download(new Blob([fileText(f)], { type: 'application/json' }), f.path.split('/').pop()); };
$('#f-dir').onchange = async e => { await readFolderFiles([...e.target.files]); e.target.value = ''; };
document.querySelectorAll('.tabs button').forEach(b => (b.onclick = () => showTab(b.dataset.tab)));
$('#b-save').onclick = async () => {
  const f = curFile(); if (!f) return;
  if (!(await confirmSave([f], false))) return;
  const changed = await changedOnDisk([f]);
  if (changed.length) { toast(t('cannotSave', t('changedOnDisk', changed.join(', ')))); return; }
  const since = Date.now();
  try { if (await saveFile(f)) { renderTree(); toast(t('savedOne', f.path)); watchLoadErrors(since); } }
  catch (e) { toast(t('cannotSave', e.message)); }
};
$('#b-saveall').onclick = async () => {
  const dirty = S.files.filter(f => f.dirty), gone = pendingDeletes();
  if (!dirty.length && !gone.length) { toast(t('noChanges')); return; }
  if (!(await confirmSave(dirty, !S.root, gone))) return;
  if (!S.root) {
    const files = dirty.map(f => ({ name: f.path, text: fileText(f) }));
    if (gone.length) files.push({ name: 'DELETE_THESE_FILES.txt', text: t('zipDeleteNote') + '\n' + gone.join('\n') + '\n' });
    download(makeZip(files), 'diymultiblock_changes.zip');
    dirty.forEach(f => (f.dirty = false)); renderTree();
    toast(t('zipped', dirty.length) + (gone.length ? (LANG === 'ja' ? '　' : ' ') + t('zipDeleteNote') + ' ' + gone.join(', ') : ''));
    return;
  }
  const changed = await changedOnDisk(dirty);
  if (changed.length) { toast(t('cannotSave', t('changedOnDisk', changed.join(', ')))); return; }
  const since = Date.now();
  try {
    for (const f of dirty) await saveFile(f);
    for (const p of gone) await removeFromDisk(p);
    renderTree(); toast(t('savedN', dirty.length) + (gone.length ? (LANG === 'ja' ? '　' : ' ') + t('deletedN', gone.length) : '')); watchLoadErrors(since);
  }
  catch (e) { toast(t('cannotSave', e.message)); }
};
document.querySelectorAll('input[name=pvmode]').forEach(r => (r.onchange = renderPreview));
// Every 2 s while the page is shown, and when it comes back to the front.
setInterval(() => { if (!document.hidden) syncFromDisk(); }, 2000);
window.addEventListener('focus', () => syncFromDisk());
$('#b-edit').onclick = () => { S.pvEdit = !S.pvEdit; renderPreview(); if (S.pvEdit) $('#pv-ed').focus(); };
$('#pv-ed').oninput = () => { clearTimeout(S.pvTimer); S.pvTimer = setTimeout(applyPreviewEdit, 350); };
// A paste is one finished edit: apply it as soon as the text has landed instead of waiting for typing to stop.
$('#pv-ed').onpaste = () => { clearTimeout(S.pvTimer); S.pvTimer = setTimeout(applyPreviewEdit, 0); };
window.addEventListener('beforeunload', e => { if (S.files.some(f => f.dirty) && (S.root || S.readOnlyName)) { e.preventDefault(); e.returnValue = ''; } });

applyLang();
refreshLists();
loadSample();
restoreFolder();
