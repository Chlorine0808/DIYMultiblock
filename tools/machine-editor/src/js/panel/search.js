// ---------------------------------------------------------------- reordering by drag
// Moves arr[from] so that it ends up just before the item that was at index to (to = length means the end).
function moveItem(arr, from, to) {
  if (from === to || from + 1 === to) return false;
  const [x] = arr.splice(from, 1);
  arr.splice(to > from ? to - 1 : to, 0, x);
  return true;
}
// Gives row a grip and lets rows of the same array drop onto it; the upper half drops before, the lower after.
function sortable(row, arr, j, after = () => changed({ editor: true })) {
  const grip = h('span', { class: 'grip', draggable: 'true', title: t('dragToMove') }, '⠿');
  grip.addEventListener('dragstart', e => { S.drag = { arr, j }; e.dataTransfer.setData('application/x-dmb-row', ''); e.dataTransfer.effectAllowed = 'move'; e.stopPropagation(); });
  grip.addEventListener('dragend', () => { S.drag = null; });
  const below = e => { const r = row.getBoundingClientRect(); return e.clientY > r.top + r.height / 2; };
  const clear = () => row.classList.remove('dropbefore', 'dropafter');
  row.addEventListener('dragover', e => {
    if (!S.drag || S.drag.arr !== arr) return;
    e.preventDefault(); e.stopPropagation();
    const b = below(e); row.classList.toggle('dropafter', b); row.classList.toggle('dropbefore', !b);
  });
  row.addEventListener('dragleave', clear);
  row.addEventListener('drop', e => {
    if (!S.drag || S.drag.arr !== arr) return;
    e.preventDefault(); e.stopPropagation(); clear();
    const from = S.drag.j; S.drag = null;
    if (moveItem(arr, from, below(e) ? j + 1 : j)) after(from);
  });
  row.prepend(grip);
  return row;
}

// ---------------------------------------------------------------- search across all files
// Every string or number leaf whose text contains q (or equals it, when exact), with its key path.
function findAll(files, q, exact) {
  const out = [], needle = q.toLowerCase();
  const hit = v => { const s = String(v).toLowerCase(); return exact ? s === needle : s.includes(needle); };
  const walk = (v, path, at) => {
    if (v == null) return;
    if (typeof v === 'object') {
      for (const [k, x] of Object.entries(v)) {
        const p = Array.isArray(v) ? `${path}[${k}]` : path ? `${path}.${k}` : k;
        // keys hold names too: variables { heat: 0 }, mappings { A: ... }
        if (!Array.isArray(v) && path && k.length > 1 && hit(k)) out.push({ ...at, path: p, value: k });
        walk(x, p, at);
      }
      return;
    }
    if (hit(v)) out.push({ ...at, path, value: String(v) });
  };
  files.forEach((f, fi) => {
    const objs = f.kind === 'recipe' ? f.data.recipes : f.data;
    // The file name (with or without the folder) finds the file; the hit opens its first object.
    const name = String(f.path || '').split('/').pop();
    if (objs.length && (hit(f.path) || hit(name) || hit(name.replace(/\.json$/i, ''))))
      out.push({ fi, i: 0, path: '', value: f.path, file: true });
    objs.forEach((o, i) => walk(o, '', { fi, i }));
  });
  return out;
}
function objLabel(fi, i) {
  const f = S.files[fi], o = (f.kind === 'recipe' ? f.data.recipes : f.data)[i] || {};
  return o.displayName || o.name || o.registryName || '#' + (i + 1);
}
function renderFind() {
  const box = $('#tab-find'), q = (S.findQ || '').trim();
  const search = h('input', {
    class: 'search', placeholder: t('findPh'), value: S.findQ || '',
    ...onSearch(v => { S.findQ = v; renderFind(); const el = $('#tab-find .search'); el.focus(); el.setSelectionRange(el.value.length, el.value.length); })
  });
  const exact = h('label', { class: 'small' }, h('input', { type: 'checkbox', checked: !!S.findExact, onchange: e => { S.findExact = e.target.checked; renderFind(); } }), t('findExact'));
  if (q.length < 2) { box.replaceChildren(search, exact); return; }
  const hits = findAll(S.files, q, S.findExact), LIMIT = 300;
  const mark = v => { const k = v.toLowerCase().indexOf(q.toLowerCase()); return k < 0 ? [v] : [v.slice(0, k), h('mark', null, v.slice(k, k + q.length)), v.slice(k + q.length)]; };
  box.replaceChildren(search, exact, h('div', { class: 'small mute' }, hits.length ? t('findCount', hits.length) + tx(['。', '. ']) + t('findHint') : t('findNone')),
    h('div', { class: 'flist' }, hits.slice(0, LIMIT).map(x => h('div', { class: 'fh', onclick: () => jumpTo(x) },
      h('div', { class: 'where' }, x.file ? t('findFile') : `${S.files[x.fi].path} › ${objLabel(x.fi, x.i)} › ${x.path}`), h('code', null, ...mark(x.value))))),
    ...(hits.length > LIMIT ? [h('div', { class: 'small mute' }, t('itemsMore', hits.length - LIMIT))] : []));
}
// Opens the object, scrolls to the card the key belongs to and focuses the field that shows the value, if any.
function jumpTo(x) {
  S.sel = { fi: x.fi, i: x.i }; S.layer = 0; renderAll();
  const top = /^[A-Za-z_]+/.exec(x.path), sec = $(`#editor [data-sec="${(top && KEY_SECTION[top[0]]) || 'basics'}"]`) || $('#editor');
  const field = [...sec.querySelectorAll('input, textarea')].find(el => el.value === x.value) || [...sec.querySelectorAll('input, textarea')].find(el => el.value.includes(x.value));
  const target = field || sec;
  openAdvAround(target);
  if (target.scrollIntoView) target.scrollIntoView({ block: 'center' });
  if (field) field.focus();
  target.classList.remove('flash'); void target.offsetWidth; target.classList.add('flash');
}

