// ---------------------------------------------------------------- preview / io
function fileText(f) {
  const data = f.kind === 'pattern' ? (f.form === 'wrapped' ? { ...f.wrapper, patterns: f.data } : f.form === 'single' && f.data.length === 1 ? f.data[0] : f.data)
    : f.kind === 'structure' && f.single && f.data.length === 1 ? nestSets(f.data[0])
      : f.kind === 'structure' ? f.data.map(nestSets)
        : f.kind === 'recipe' && !f.data.group && Object.keys(f.data).length === 2 && f.form === 'array' ? f.data.recipes
          : f.kind === 'recipe' && !f.data.group && Object.keys(f.data).length === 2 && f.form === 'single' && f.data.recipes.length === 1 ? f.data.recipes[0] : f.data;
  return JSON.stringify(data, null, 2) + '\n';
}
// JSON from JSON.stringify(x, null, 2) as HTML: brackets coloured by depth, keys and values by kind, a guide per indent step.
// The text stays the same, so copying the preview gives the JSON.
function jsonHtml(text) {
  const esc = s => s.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;');
  let depth = 0;
  return text.split('\n').map(line => {
    const m = /^( *)(.*)$/.exec(line), ind = m[1].length >> 1;
    let out = '<span class="ind">  </span>'.repeat(ind) + (m[1].length & 1 ? ' ' : '');
    out += m[2].replace(/("(?:[^"\\]|\\.)*")(\s*:)?|([[\]{}])|(-?\d[\d.eE+-]*|true|false|null)|([^"[\]{}\d\-tfn]+|.)/g, (all, str, colon, br, lit, other) => {
      if (str) return `<span class="${colon ? 'jk' : 'js'}">${esc(str)}</span>${colon || ''}`;
      if (br) { const open = br === '[' || br === '{'; const k = (open ? depth++ : --depth) % 3; return `<span class="br b${k}">${br}</span>`; }
      if (lit) return `<span class="jl">${lit}</span>`;
      return esc(other);
    });
    return out;
  }).join('\n');
}
function previewText() {
  const f = curFile(); if (!f) return '';
  return document.querySelector('input[name=pvmode]:checked').value === 'file' ? fileText(f)
    : JSON.stringify(f.kind === 'structure' ? nestSets(curObj()) : curObj(), null, 2);
}
function renderPreview() {
  const f = curFile(), ed = !!(S.pvEdit && f);
  $('#pv-title').textContent = f ? f.path : 'JSON';
  $('#pv').hidden = ed; $('#pv-ed').hidden = !ed; $('#pv-msg').hidden = !ed;
  $('#b-edit').textContent = t(ed ? 'pvEditDone' : 'pvEdit'); $('#b-edit').disabled = !f;
  // While typing, the text stays as typed; the form follows it, not the other way round.
  if (ed && document.activeElement !== $('#pv-ed')) { $('#pv-ed').value = previewText(); $('#pv-msg').textContent = ''; $('#pv-msg').className = 'small'; }
  if (!ed) $('#pv').innerHTML = jsonHtml(previewText());
  $('#b-save').disabled = !f || !S.root;
}
// Applies the edited JSON when it parses; otherwise says where it breaks and leaves the data alone.
function applyPreviewEdit() {
  const f = curFile(), msg = $('#pv-msg'); if (!f) return;
  const text = $('#pv-ed').value;
  const bad = m => { msg.textContent = m; msg.className = 'small bad'; };
  let v;
  try { v = JSON.parse(text); }
  catch (e) {
    const p = /position (\d+)/.exec(e.message);
    if (!p) return bad(t('pvBadJsonAt'));
    const before = text.slice(0, +p[1]).split('\n');
    return bad(t('pvBadJson', before.length, before[before.length - 1].length + 1));
  }
  // A whole recipe file (or its array of recipes) pasted into the one-recipe view is the file, not one recipe.
  const radio = document.querySelector('input[name=pvmode]:checked');
  if (radio.value === 'obj' && f.kind === 'recipe' && v && typeof v === 'object' && (Array.isArray(v) || Array.isArray(v.recipes))) {
    v = Array.isArray(v) ? { group: f.data.group, recipes: v } : v;
    document.querySelector('input[name=pvmode][value=file]').checked = true;
  }
  if (document.querySelector('input[name=pvmode]:checked').value === 'file') {
    if (v === null || typeof v !== 'object') return bad(t('pvNeedObj'));
    Object.assign(f, fileModel(f.path, v));
    const n = (f.kind === 'recipe' ? f.data.recipes : f.data).length;
    if (S.sel.i >= n) S.sel.i = Math.max(0, n - 1);
  } else {
    if (v === null || typeof v !== 'object' || Array.isArray(v) || !curObj()) return bad(t('pvNeedObj'));
    (f.kind === 'recipe' ? f.data.recipes : f.data)[S.sel.i] = f.kind === 'structure' ? flattenSets(v) : v;
    if (f.kind === 'pattern' && v.name) S.patterns.add(v.name);
  }
  msg.textContent = t('pvApplied'); msg.className = 'small good';
  f.dirty = true; scheduleStep(); renderTree(); renderEditor();
}
function renderAll() { scheduleStep(); trackNav(); renderTree(); renderEditor(); renderPreview(); if (S.tab === 'cook') renderCook(); if (S.tab === 'dict') renderDict(); }

// The browser's back and forward buttons (and the mouse's) step through the objects opened, not off the page.
const NAV = { list: [], at: -1, quiet: false };
function trackNav() {
  const o = S.sel && curObj();
  if (!o || NAV.quiet || NAV.list[NAV.at] === o) return;
  NAV.list.splice(NAV.at + 1, Infinity, o); NAV.at = NAV.list.length - 1;
  try { history.pushState({ dmbNav: NAV.at }, ''); } catch { /* some file: pages refuse it */ }
}
window.addEventListener('popstate', e => {
  const k = e.state && e.state.dmbNav;
  // Back from the first object would leave the page, so stay on it.
  if (k == null) { if (NAV.list.length) history.pushState({ dmbNav: NAV.at }, ''); return; }
  NAV.at = k;
  NAV.quiet = true;
  try { if (NAV.list[k]) openObject(NAV.list[k]); } finally { NAV.quiet = false; }
});

// raw is the text on disk; the diff compares with orig, the same data as the editor writes it.
// What a file's JSON becomes in the editor: kind, data and the form to write it back in.
function fileModel(path, json) {
  const captured = /(^|\/)captured\//.test(path);
  let f;
  if (/(^|\/)recipes\//.test(path) || (json && !Array.isArray(json) && Array.isArray(json.recipes))) {
    // The header form, a bare array of recipes, or one recipe object; the last two are saved back as they came.
    const form = Array.isArray(json) ? 'array' : json && Array.isArray(json.recipes) ? 'header' : 'single';
    if (form === 'array') json = { group: '', recipes: json };
    else if (form === 'single') json = { group: '', recipes: [json] };
    if (!json.group && json.machine) { json.group = json.machine; delete json.machine; }
    f = { kind: 'recipe', data: json, form, captured };
  } else if (/(^|\/)structure_io\//.test(path)) {
    // A file holds one pattern, an array of them, or an object with a patterns array.
    const form = Array.isArray(json) ? 'array' : json && Array.isArray(json.patterns) ? 'wrapped' : 'single';
    const data = form === 'array' ? json : form === 'wrapped' ? json.patterns : [json];
    const wrapper = form === 'wrapped' ? Object.fromEntries(Object.entries(json).filter(([k]) => k !== 'patterns')) : null;
    for (const p of data) if (p && p.name) S.patterns.add(p.name);
    f = { kind: 'pattern', data, form, wrapper };
  } else {
    f = { kind: 'structure', data: Array.isArray(json) ? json : [json], single: !Array.isArray(json) };
    f.data.forEach(flattenSets);
  }
  return f;
}
function addFile(path, json, handle, raw) {
  const f = { path, ...fileModel(path, json), handle, dirty: false };
  f.orig = fileText(f); f.raw = raw ?? f.orig;
  const old = S.files.findIndex(x => x.path === path);
  if (old >= 0) S.files[old] = f; else S.files.push(f);
}
function refreshLists() {
  const fill = (id, pairs) => $('#' + id).replaceChildren(...pairs.map(([v, l]) => h('option', { value: v, label: l || null })));
  const r = S.reg;
  const items = new Map([...S.items].map(v => [v, '']));
  if (r) for (const [id, e] of r.items) for (const v of e.variants) { items.set(v.meta ? `${id}:${v.meta}` : id, v.name); if (v.meta === 0 && e.variants.length > 1) items.set(id + ':0', v.name); }
  const sorted = m => [...m].sort((a, b) => a[0].localeCompare(b[0]));
  S.cands = { items: sorted(items) };
  const blocks = new Map(r && r.blocks.size ? [] : BUILTIN_ITEMS.map(v => [v, '']));
  if (r) for (const [id, e] of r.blocks) { blocks.set(id, e.name); if (e.metas.length > 1) { blocks.set(id + ':*', e.name); for (const m of e.metas) blocks.set(`${id}:${m}`, e.name); } }
  S.cands.blocks = sorted(blocks);
  S.cands.fluids = r ? sorted(r.fluids) : []; S.cands.gases = r ? sorted(r.gases) : []; S.cands.aspects = r ? sorted(r.aspects) : [];
  S.cands.ores = r ? sorted([...r.ores].map(([k, v]) => [k, t('oreCount', v.length)])) : [];
  S.cands.entities = r ? sorted([...r.entities].map(([k, v]) => [k, [v.name, v.mod].filter(Boolean).join(' · ')])) : [];
  // The dump has every mod's effects too (Thaumcraft's warp and so on); without it, the vanilla ones.
  S.cands.potions = r && r.potions.size ? [...r.potions].sort((a, b) => a[0] - b[0]).map(([id, v]) => [String(id), [v.name || v.key, v.mod].filter(Boolean).join(' · ')])
    : POTIONS.map(([id, n]) => [String(id), tx(n)]);
  S.cands.enchants = r ? [...r.enchants].sort((a, b) => a[0] - b[0]).map(([id, v]) => [String(id), `${v.name || v.key} (${t('enchMax', v.maxLevel)})${v.mod ? ' · ' + v.mod : ''}`]) : [];
  S.cands.biomes = r ? [...r.biomes].sort().map(b => { const k = r.climate.get(b); return [b, k ? t('climateOf', k.temp, k.rain) : '']; }) : [];
  S.cands.dims = r ? [...r.dims].sort((a, b) => a[0] - b[0]).map(([id, nm]) => [String(id), nm]) : [];
  fill('dl-biomes', r ? [...r.biomes].map(b => [b]) : []); fill('dl-dims', r ? [...r.dims].map(([id, nm]) => [String(id), nm]) : []);
  fill('dl-patterns', [...S.patterns].sort().map(v => [v]));
  fill('dl-structs', allStructures().filter(st => st.name).map(st => [st.name, st.displayName]));
}

async function openFolder() {
  if (!CAN_WRITE_FOLDER) { $('#f-dir').click(); return; }
  const remembered = await recallFolder();
  let dir;
  try { dir = await showDirectoryPicker({ mode: 'readwrite', id: 'diymultiblock-config', ...(remembered ? { startIn: remembered } : {}) }); }
  catch { return; }
  await rememberFolder(dir);
  await readFolder(dir);
}
// Asked after the folder is picked, since the picker needs the click that a dialog before it would use up.
async function readFolder(dir = S.dir) {
  if (!CAN_WRITE_FOLDER) { $('#f-dir').click(); return; }
  if (!dir) { toast(t('firstOpen')); return; }
  if (!mayDiscard()) return;
  S.dir = dir;
  let root = S.dir;
  try { root = await S.dir.getDirectoryHandle('diymultiblock'); } catch { /* the user picked diymultiblock itself */ }
  S.root = root; S.readOnlyName = null;
  const keepSel = S.sel && curFile() ? { path: curFile().path, i: S.sel.i } : null;
  S.files = []; S.patterns = new Set(); S.mtimes = new Map();
  let n = 0; const bad = [];
  const walk = async (dir, prefix) => {
    for await (const [name, hd] of dir.entries()) {
      const p = prefix + name;
      if (hd.kind === 'directory') { if (prefix || ['structures', 'recipes', 'structure_io'].includes(name)) await walk(hd, p + '/'); continue; }
      if (!name.endsWith('.json') || !prefix) continue;
      try { const file = await hd.getFile(), text = await file.text(); addFile(p, JSON.parse(text), hd, text); S.mtimes.set(p, file.lastModified); n++; }
      catch (e) { bad.push(p); }
    }
  };
  await walk(root, '');
  S.reg = null; S.loadErrors = [];
  try {
    const dd = await root.getDirectoryHandle('dump');
    for await (const [name, hd] of dd.entries()) {
      if (hd.kind !== 'file') continue;
      if (name === 'icons.png') setIconImage(await hd.getFile());
      else if (name.endsWith('.json')) { try { loadDump(name, JSON.parse(await (await hd.getFile()).text())); } catch { bad.push('dump/' + name); } }
    }
  }
  catch { /* no dump yet */ }
  S.files.sort((a, b) => a.path.localeCompare(b.path));
  S.dirNote = () => t('editing', root.name, n) + '　' + regNote(); showDirNote();
  if (keepSel) { const fi = S.files.findIndex(x => x.path === keepSel.path); S.sel = fi >= 0 ? { fi, i: Math.min(keepSel.i, (S.files[fi].kind === 'recipe' ? S.files[fi].data.recipes : S.files[fi].data).length - 1) } : null; }
  else S.sel = null;
  resetHistory(); refreshLists(); renderAll();
  toast(bad.length ? t('unreadable', bad.join(', ')) : t('readN', n));
}
