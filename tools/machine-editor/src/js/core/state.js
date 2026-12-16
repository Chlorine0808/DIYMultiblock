// ---------------------------------------------------------------- state
// file: { path, kind: 'structure'|'recipe', data, single?, handle?, dirty, captured }
const S = { files: [], sel: null, dir: null, root: null, items: new Set(BUILTIN_ITEMS), patterns: new Set(), layer: 0, brush: 'C', painting: false, removed: new Map(), mtimes: new Map() };
window.addEventListener('mouseup', () => { S.painting = false; if (S.rect) { S.rect = null; document.querySelectorAll('td.rect').forEach(td => td.classList.remove('rect')); } });

// ---------------------------------------------------------------- dom helpers
const $ = (s, r = document) => r.querySelector(s);
function h(tag, props, ...kids) {
  const el = document.createElement(tag);
  for (const [k, v] of Object.entries(props || {})) {
    if (v == null || v === false) continue;
    if (k === 'class') el.className = v;
    else if (k === 'style') el.style.cssText = v;
    else if (k.startsWith('on')) el.addEventListener(k.slice(2), v);
    else if (k === 'value') el.value = v;
    else if (k === 'checked') el.checked = v;
    else el.setAttribute(k, v === true ? '' : v);
  }
  for (const c of kids.flat(9)) if (c != null && c !== false) el.append(c instanceof Node ? c : document.createTextNode(String(c)));
  return el;
}
// Events for a search box that rebuilds its panel on each input. Rebuilding while an IME composes would
// cancel the composition, so composing input waits for compositionend.
function onSearch(fn) {
  return { oninput: e => { if (!e.isComposing) fn(e.target.value); }, oncompositionend: e => fn(e.target.value) };
}
function toast(msg) { const el = $('#toast'); el.textContent = msg; el.classList.add('on'); clearTimeout(toast.t); toast.t = setTimeout(() => el.classList.remove('on'), 1800); }
function setKey(o, k, v) { if (v === undefined || v === '' || v === null) delete o[k]; else o[k] = v; }
function numOrStr(v) { const s = String(v).trim(); if (s === '') return undefined; return /^-?\d+(\.\d+)?$/.test(s) ? Number(s) : s; }
// A symbol's colour: the one picked for it in this structure (kept in the browser, not in the JSON), else one from its letter.
const SYM_COLORS = JSON.parse(localStorage.getItem('dmb-editor-colors') || '{}');
function symColor(c, st) {
  if (c === 'Q') return '#d4a017';
  if (c === '_') return '#cfd8dc';
  if (c === ' ') return 'var(--field)';
  const own = st && st.name && (SYM_COLORS[st.name] || {})[c];
  if (own) return own;
  return hslHex((c.charCodeAt(0) * 47) % 360, 0.45, 0.62);
}
function hslHex(hue, s, l) {
  const f = n => { const k = (n + hue / 30) % 12, a = s * Math.min(l, 1 - l); return Math.round(255 * (l - a * Math.max(-1, Math.min(k - 3, 9 - k, 1)))).toString(16).padStart(2, '0'); };
  return '#' + f(0) + f(8) + f(4);
}
function setSymColor(st, c, col) {
  const m = SYM_COLORS[st.name] || (SYM_COLORS[st.name] = {});
  if (col) m[c] = col; else { delete m[c]; if (!Object.keys(m).length) delete SYM_COLORS[st.name]; }
  localStorage.setItem('dmb-editor-colors', JSON.stringify(SYM_COLORS));
}
// The symbol box of a mapping row: a click picks its colour, a right click goes back to the default.
function symSwatch(c, st, title) {
  const box = h('label', {
    class: 'sym', style: `background:${symColor(c, st)};position:relative;cursor:pointer`, title: [title, st.name ? t('symColorTip') : ''].filter(Boolean).join('\n'),
    oncontextmenu: e => { e.preventDefault(); if (st.name) { setSymColor(st, c, null); renderEditor(); } }
  }, c);
  if (st.name) box.append(h('input', {
    type: 'color', value: symColor(c, st), style: 'position:absolute;inset:0;opacity:0;cursor:pointer;width:100%;height:100%',
    onchange: e => { setSymColor(st, c, e.target.value); renderEditor(); }
  }));
  return box;
}
function curFile() { return S.sel ? S.files[S.sel.fi] : null; }
function curObj() {
  const f = curFile(); if (!f) return null;
  return f.kind === 'recipe' ? f.data.recipes[S.sel.i] : f.data[S.sel.i];
}
function changed(opt = {}) {
  const f = curFile(); if (f) f.dirty = true;
  scheduleStep();
  refreshGuide();
  const mc = $('#editor [data-sec="materials"]'); if (mc && f && f.kind === 'structure' && curObj()) mc.replaceWith(materialsCard(curObj()));
  // The links follow recipeGroup (or "default" when there is none) as it is typed.
  const rl = $('#editor .reclinks'); if (rl && f && f.kind === 'structure' && curObj()) rl.replaceChildren(...recipeLinks(curObj()));
  const fl = $('#editor .felist'); if (fl && f && f.kind === 'recipe' && curObj()) fl.replaceWith(forEachList(curObj()));
  renderTree(); renderPreview();
  if (opt.editor) renderEditor(); else { renderProblems(); const iso = $('#editor canvas.iso'); if (iso && iso._redraw) iso._redraw(); }
}

