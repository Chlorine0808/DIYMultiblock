// ---------------------------------------------------------------- icons (dump/icons.png and icons.json from /dmb dump icons)
function setIconImage(blob) {
  const r = S.reg || (S.reg = emptyReg());
  if (r.iconUrl) URL.revokeObjectURL(r.iconUrl);
  r.iconUrl = URL.createObjectURL(blob);
}
// The atlas cell for an ID: exact, then without :0 or :*, then the item's first variant.
// Fluids, gases, aspects and potion effects have bare names or numbers, so their icons are keyed "#kind:name" (IconAtlas.kindId in the mod).
const FLAT_ICON = { fluids: 'fluid', gases: 'gas', aspects: 'aspect', potions: 'potion' };
function iconCell(id, kind) {
  const r = S.reg; if (!r || !r.icons || !id) return null;
  if (FLAT_ICON[kind]) return r.icons.get(`#${FLAT_ICON[kind]}:${id}`) || null;
  const s = String(id).trim(), m = /^([^:]+:[^:]+)(?::(.+))?$/.exec(s); if (!m) return null;
  const [, base, meta] = m;
  return r.icons.get(s) || (meta === '0' || meta === '*' || meta === undefined ? r.icons.get(base) : null)
    || (meta === '*' ? [...r.icons].find(([k]) => k.startsWith(base + ':'))?.[1] : null) || null;
}
// A 16 px icon for an ID, or null when there is no icon dump or no cell for it.
function iconEl(id, px = 16, kind) {
  const r = S.reg, c = iconCell(id, kind);
  if (!c || !r.iconUrl) return null;
  const k = px / r.iconSize;
  return h('span', { class: 'icon', 'data-id': id, 'data-kind': FLAT_ICON[kind] ? kind : null, style: `background-image:url(${r.iconUrl});background-size:${r.iconCols * r.iconSize * k}px auto;background-position:-${c[0] * k}px -${c[1] * k}px` });
}
// Hovering an icon shows it enlarged beside the pointer, with its ID and display name.
document.addEventListener('mouseover', e => {
  const zoom = $('#zoom'), ic = e.target.closest && e.target.closest('.icon[data-id]');
  if (!ic || ic.closest('#zoom')) { zoom.hidden = true; return; }
  const id = ic.dataset.id, kind = ic.dataset.kind, nm = kind ? (S.reg[kind] && S.reg[kind].get(id)) || '' : idName(id);
  zoom.replaceChildren(iconEl(id, 64, kind) || '', h('div', null, nm ? h('div', null, nm) : '', h('code', { class: 'mute' }, id)));
  zoom.hidden = false; placeZoom(e);
});
document.addEventListener('mousemove', e => { if (!$('#zoom').hidden) placeZoom(e); });
function placeZoom(e) {
  const zoom = $('#zoom'), w = zoom.offsetWidth, hh = zoom.offsetHeight;
  zoom.style.left = Math.min(e.clientX + 16, innerWidth - w - 4) + 'px';
  zoom.style.top = Math.min(e.clientY + 16, innerHeight - hh - 4) + 'px';
}

// ---------------------------------------------------------------- item panel
function panelEntries(kind) {
  const r = S.reg, out = new Map();
  // The built-in IDs stand in only before the game has written a dump; they are mostly items, so they stay out of a dumped block list.
  if (kind === 'blocks') { if (!(r && r.blocks.size)) for (const id of BUILTIN_ITEMS) out.set(id, ''); if (r) for (const [id, e] of r.blocks) { out.set(id, e.name); if (e.metas.length > 1) for (const m of e.metas) out.set(`${id}:${m}`, e.name); } }
  else if (kind === 'items' || kind === 'all') {
    // A block's item form belongs to the block list, except under "all".
    const isBlock = id => kind === 'items' && r && r.blocks.size && r.blocks.has(idBase(id));
    if (r) for (const [id, e] of r.items) if (!isBlock(id)) for (const v of e.variants) out.set(v.meta ? `${id}:${v.meta}` : id, v.name);
    for (const id of S.items) if (!out.has(id) && !isBlock(id)) out.set(id, '');
    if (kind === 'all') for (const [id, nm] of panelEntries('blocks')) if (!out.has(id) && !out.has(id.replace(/:0$/, ''))) out.set(id, nm);
  }
  else return (S.cands && S.cands[kind]) || [];
  return [...out];
}
const PANEL_KINDS = [['all', 'kAll'], ['items', 'kItems'], ['blocks', 'kBlocks'], ['fluids', 'kFluids'], ['gases', 'kGases'], ['aspects', 'kAspects'], ['ores', 'kOres'], ['entities', 'kEntities'], ['enchants', 'kEnchants'], ['potions', 'kPotions'], ['biomes', 'kBiomes'], ['dims', 'kDims']];
// Biomes and dimensions go in condition fields, not ID fields, so a click copies them.
const PANEL_COPY_ONLY = new Set(['biomes', 'dims']);
function renderItems() {
  const box = $('#tab-items'), q = (S.itemQ || '').toLowerCase(), kind = S.itemKind || 'items';
  const search = h('input', {
    class: 'search', placeholder: t('itemSearch'), value: S.itemQ || '',
    ...onSearch(v => { S.itemQ = v; renderItems(); const el = $('#tab-items .search'); el.focus(); el.setSelectionRange(el.value.length, el.value.length); })
  });
  const kindSel = h('select', { onchange: e => { S.itemKind = e.target.value; renderItems(); } },
    PANEL_KINDS.map(([v, l]) => h('option', { value: v, selected: v === kind }, t(l))));
  const ores = kind === 'ores' && S.reg ? S.reg.ores : null;
  const match = (id, nm) => !q || id.toLowerCase().includes(q) || (nm || '').toLowerCase().includes(q);
  // An ore dictionary name is found by its own name or by any item it holds.
  const hits = panelEntries(kind).filter(([id, nm]) => match(id, nm) || (ores && (ores.get(id) || []).some(x => match(x, idName(x)))));
  const LIMIT = ores ? 100 : 300;
  const row = (id, nm, sub) => h('div', {
    class: 'it' + (sub ? ' sub' : ''), draggable: 'true', title: sub ? '' : panelTip(kind, id, nm),
    ondragstart: e => { e.dataTransfer.setData('text/plain', id); if (!sub && NBT_KIND[kind]) e.dataTransfer.setData('application/x-dmb-nbt', JSON.stringify({ kind, id })); e.dataTransfer.effectAllowed = 'copy'; },
    onclick: () => { const n = S.lastNbt; if (!sub && NBT_KIND[kind] && n && n.ta.isConnected) { addNbtOp(n.nl, kind, id); n.redraw(); } else if (PANEL_COPY_ONLY.has(kind)) { navigator.clipboard.writeText(id); toast(t('copied')); } else putId(id); }
  },
    iconEl(id, 16, kind) || h('span', { class: 'icon' }), h('code', null, id), h('span', null, nm));
  // Ore names list the items they hold under them, rather than a count.
  const rows = ores ? hits.slice(0, LIMIT).flatMap(([id]) => [h('div', {
    class: 'it orehead', draggable: 'true', title: t('oreCount', (ores.get(id) || []).length),
    ondragstart: e => { e.dataTransfer.setData('text/plain', id); e.dataTransfer.effectAllowed = 'copy'; }, onclick: () => putId(id)
  },
    h('span', { class: 'icon' }), h('code', null, id), h('span', null, '')),
  ...(ores.get(id) || []).map(x => row(x, idName(x), true))])
    : hits.slice(0, LIMIT).map(([id, nm]) => row(id, nm, false));
  box.replaceChildren(search, h('div', { class: 'row' }, h('span', { class: 'mute small' }, t('itemsKind')), kindSel),
    h('div', { class: 'small mute' }, S.reg ? t('itemsHint') : t('itemsNoReg')),
    h('div', { class: 'ilist' }, rows),
    ...(hits.length > LIMIT ? [h('div', { class: 'small mute' }, t('itemsMore', hits.length - LIMIT))] : []));
}
// Puts an ID into the ID field selected last, or copies it.
function putId(id) {
  const inp = S.lastId;
  if (!inp || !inp.isConnected) { navigator.clipboard.writeText(id); toast(t('copied')); return; }
  if (inp.idLine) { addIdLine(inp, id); return; }
  inp.value = id; inp.dispatchEvent(new Event('input')); inp.focus();
}
// Lets a field take an ID dropped from the item panel, replacing what it held.
function acceptIdDrop(inp) {
  inp.addEventListener('dragover', e => { e.preventDefault(); inp.classList.add('drop'); });
  inp.addEventListener('dragleave', () => inp.classList.remove('drop'));
  inp.addEventListener('drop', e => { e.preventDefault(); inp.classList.remove('drop'); const id = e.dataTransfer.getData('text/plain').trim(); if (id) { inp.value = id; inp.dispatchEvent(new Event('input')); } });
  inp.addEventListener('focus', () => { S.lastId = inp; S.lastNbt = null; });
}
// Lets a list of one ID per line take IDs from the item panel: a click or a drop adds a line after the caret's line
// instead of splicing the ID into the text. line(id, text) makes the line, such as "id = 2" in a tier list.
function acceptIdLines(ta, line = id => id) {
  ta.idLine = line;
  ta.addEventListener('dragover', e => { e.preventDefault(); ta.classList.add('drop'); });
  ta.addEventListener('dragleave', () => ta.classList.remove('drop'));
  ta.addEventListener('drop', e => { e.preventDefault(); ta.classList.remove('drop'); const id = e.dataTransfer.getData('text/plain').trim(); if (id) addIdLine(ta, id); });
  ta.addEventListener('focus', () => { S.lastId = ta; S.lastNbt = null; });
  return ta;
}
// A blank caret line takes the new line itself.
function addIdLine(ta, id) {
  const v = ta.value, nl = v.indexOf('\n', ta.selectionEnd ?? v.length), end = nl < 0 ? v.length : nl;
  const start = v.lastIndexOf('\n', end - 1) + 1, line = ta.idLine(id, v);
  const before = v.slice(start, end).trim() ? v.slice(0, end) + '\n' : v.slice(0, start);
  ta.value = before + line + v.slice(end);
  ta.setSelectionRange(before.length + line.length, before.length + line.length);
  ta.dispatchEvent(new Event('input')); ta.focus();
}
// The line for an ID added to a tier list: one tier above the highest already there.
function nextTierLine(id, text) { return `${id} = ${Math.max(0, ...[...text.matchAll(/=\s*(\d+)/g)].map(m => +m[1])) + 1}`; }

