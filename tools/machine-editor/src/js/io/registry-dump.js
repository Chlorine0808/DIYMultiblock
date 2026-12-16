// ---------------------------------------------------------------- registry dump (config/diymultiblock/dump, written by the game)
// S.reg: { items: Map id -> { variants: [{ meta, name }] }, blocks: Map id -> { metas, name }, fluids/gases/aspects: Map name -> label,
//          ores: Map name -> [entries], biomes: Set, climate: Map name -> { temp, rain }, dims: Map id -> name,
//          entities: Map name -> { name, mod, monster }, drops: Map name -> { drops, rare: [{ id, meta, chance, min, max }] },
//          enchants: Map id -> { key, name, mod, maxLevel }, generated: [Date] }
const CAND_KIND = { fluid: 'fluids', gas: 'gases', aspect: 'aspects' };
function emptyReg() {
  return {
    items: new Map(), blocks: new Map(), fluids: new Map(), gases: new Map(), aspects: new Map(), ores: new Map(), biomes: new Set(), climate: new Map(), dims: new Map(),
    entities: new Map(), drops: new Map(), enchants: new Map(), potions: new Map(), generated: []
  };
}
function loadDump(name, json) {
  const r = S.reg || (S.reg = emptyReg());
  const rows = (json && json.entries) || [];
  if (json && json.generated && name !== 'load_errors.json' && name !== 'icons.json') r.generated.push(new Date(json.generated));
  const kind = name.replace(/\.json$/, '');
  if (kind === 'load_errors') { S.loadErrors = rows; S.loadErrorsAt = json.generated; return; }
  if (kind === 'icons') { r.iconSize = json.size || 32; r.iconCols = json.columns || 64; r.icons = new Map(rows.map(e => [e.id, [e.x, e.y]])); return; }
  for (const e of rows) {
    if (kind === 'items') { const it = r.items.get(e.id) || { variants: [] }; it.variants.push({ meta: e.meta || 0, name: shownName(e.name) }); r.items.set(e.id, it); }
    else if (kind === 'blocks') r.blocks.set(e.id, { metas: e.metas || [0], name: shownName(e.name) });
    else if (kind === 'fluids') r.fluids.set(e.name, e.displayName || '');
    else if (kind === 'gases') r.gases.set(e.name, e.displayName || '');
    else if (kind === 'aspects') r.aspects.set(e.tag, e.name || '');
    else if (kind === 'oredict') r.ores.set(e.name, e.entries || []);
    else if (kind === 'biomes') { r.biomes.add(e.name); if (typeof e.temperature === 'number') r.climate.set(e.name, { temp: e.temperature, rain: e.rainfall ?? 0 }); }
    else if (kind === 'dimensions') r.dims.set(e.id, e.name || '');
    else if (kind === 'entities') r.entities.set(e.name, { name: e.displayName || '', mod: e.mod || '', monster: !!e.monster });
    else if (kind === 'drops') r.drops.set(e.name, { drops: e.drops || [], rare: e.rare || [] });
    else if (kind === 'potions') r.potions.set(e.id, { key: e.name || '', name: e.displayName || '', mod: e.mod || '' });
    else if (kind === 'enchantments') r.enchants.set(e.id, { key: e.name || '', name: e.displayName || '', mod: e.mod || '', maxLevel: e.maxLevel || 1 });
  }
}
// A display name from the dump, or '' when the game had no translation and wrote its key (tile.null.name).
function shownName(n) { return typeof n === 'string' && !/^(tile|item)\.\S*\.name$/.test(n) ? n : ''; }
function regNote() {
  const r = S.reg;
  if (!r || !r.generated.length) return t('regNone');
  const at = new Date(Math.min(...r.generated));
  const text = at.toLocaleString(LANG === 'en' ? 'en-GB' : 'ja-JP');
  return Date.now() - at > 3 * 86400e3 ? t('regOld', text) : t('regLoaded', text);
}
// "modid:name:meta" or "modid:name:*" -> "modid:name"; a bare name means minecraft.
function idBase(id) {
  const p = String(id).trim().split(':');
  if (p.length >= 3 && /^(\d+|\*)$/.test(p.at(-1))) p.pop();
  if (p.length === 1) p.unshift('minecraft');
  return p.join(':');
}
function idName(id) {
  const r = S.reg; if (!r) return '';
  const base = idBase(id), meta = Number(String(id).split(':')[2]) || 0;
  const it = r.items.get(base);
  if (it) return (it.variants.find(v => v.meta === meta) || it.variants[0]).name;
  return (r.blocks.get(base) || {}).name || '';
}
// true when there is no registry to compare with, so nothing is flagged before the game has run
function idKnown(id) {
  const r = S.reg; if (!r || !r.items.size || !id) return true;
  // The game reads these two words itself; they are not registry IDs.
  if (/^(any|air)$/i.test(String(id).trim())) return true;
  if (/^ore:/.test(id)) return r.ores.has(id.slice(4));
  const base = idBase(id);
  return r.items.has(base) || r.blocks.has(base);
}
function idField(o, k, kind, w = 230) {
  const hint = h('span', { class: 'idhint' });
  const show = () => {
    const v = o[k]; const known = idKnown(v);
    hint.className = 'idhint' + (known ? '' : ' warn');
    hint.textContent = !v ? '' : known ? idName(v) : t('unknownId');
    hint.title = hint.textContent;
    const ic = known && iconEl(v); if (ic) hint.prepend(ic, ' ');
  };
  const inp = h('input', {
    value: o[k] ?? '', style: `width:${w}px`, placeholder: 'modid:name:meta', 'data-key': k,
    oninput: e => { setKey(o, k, e.target.value || undefined); show(); changed(); }
  });
  acceptIdDrop(inp);
  show();
  return h('span', { class: 'row' }, candidates(inp, kind === 'block' ? 'blocks' : 'items'), hint);
}
// The tooltip of an item panel entry: the ID and name, then what the dump knows about it.
function panelTip(kind, id, nm) {
  const lines = [id, nm];
  if (kind === 'ores') lines.push(oreTip(id));
  if (kind === 'entities') lines.push(dropsTip(id));
  return lines.filter(Boolean).join('\n');
}
// An entity's drops from drops.json: chance and count range per item, the rare drops after them.
function dropsTip(name) {
  const d = S.reg && S.reg.drops.get(name); if (!d) return '';
  const line = x => `  ${idLabel(x.meta ? `${x.id}:${x.meta}` : x.id)}  ${Math.round(x.chance * 1000) / 10}%  ×${x.min === x.max ? x.min : x.min + '–' + x.max}`;
  return [t('dropsHead', d.drops.length), ...d.drops.map(line), ...(d.rare.length ? [t('dropsRare'), ...d.rare.map(line)] : [])].join('\n');
}
// Every entry of an ore dictionary name with its display name, one per line.
function oreTip(name) { return ((S.reg && S.reg.ores.get(name)) || []).map(x => `${x}  ${idName(x)}`).join('\n'); }
function oreField(o, k) {
  const hint = h('span', { class: 'idhint' });
  const show = () => {
    const r = S.reg, v = o[k];
    if (!r || !r.ores.size || !v) { hint.textContent = ''; hint.title = ''; return; }
    const list = r.ores.get(v);
    hint.className = 'idhint' + (list ? '' : ' warn');
    hint.textContent = list ? t('oreEntries', list.length, list.slice(0, 4).map(x => idName(x) || x).join(', ')) : t('oreEmpty');
    hint.title = list ? oreTip(v) : '';
  };
  const inp = h('input', { value: o[k] ?? '', style: 'width:160px', oninput: e => { setKey(o, k, e.target.value || undefined); show(); changed(); } });
  acceptIdDrop(inp);
  show();
  return h('span', { class: 'row' }, candidates(inp, 'ores'), hint);
}
// A fluid, gas or aspect name, with candidates from the registry dump.
function nameField(o, k, kind) {
  const inp = textField(o, k, { w: 140 });
  acceptIdDrop(inp);
  return candidates(inp, CAND_KIND[kind]);
}
// A drop-down of registry entries matching the ID or the display name. An IME sends key and input events
// while it composes (isComposing, keyCode 229); those are left to the IME, and the list follows on compositionend.
function candidates(inp, kind) {
  let box = null, list = [], on = 0, composing = false;
  const close = () => { if (box) box.remove(); box = null; };
  const pick = id => { inp.value = id; close(); inp.dispatchEvent(new Event('input')); };
  const show = () => {
    close();
    const q = inp.value.trim().toLowerCase();
    if (!q) return;
    list = candidateHits(kind, q).slice(0, 40);
    if (!list.length || (list.length === 1 && list[0][0] === inp.value)) return;
    on = 0;
    box = h('div', { class: 'ac ids' }, list.map(([id, nm], j) => h('div', { class: j === 0 ? 'on' : '', title: id + (nm ? '\n' + nm : ''), onmousedown: e => { e.preventDefault(); pick(id); } },
      iconEl(id, 16, kind), id, nm ? h('span', null, nm) : null)));
    wrap.append(box);
  };
  inp.addEventListener('compositionstart', () => { composing = true; });
  inp.addEventListener('compositionend', () => { composing = false; show(); });
  inp.addEventListener('input', e => { if (e.isTrusted && !e.isComposing && !composing) show(); });
  inp.addEventListener('blur', close);
  inp.addEventListener('focus', () => { S.lastId = inp; followKind(kind); });
  inp.addEventListener('keydown', e => {
    if (e.isComposing || e.keyCode === 229 || composing || !box) return;
    if (e.key === 'ArrowDown' || e.key === 'ArrowUp') {
      e.preventDefault(); on = (on + (e.key === 'ArrowDown' ? 1 : list.length - 1)) % list.length;
      [...box.children].forEach((d, j) => d.classList.toggle('on', j === on));
      box.children[on].scrollIntoView({ block: 'nearest' });
    } else if (e.key === 'Enter') { e.preventDefault(); pick(list[on][0]); }
    else if (e.key === 'Escape') { e.stopPropagation(); close(); }
  });
  const wrap = h('span', { class: 'idwrap' }, inp);
  return wrap;
}
// Shows the kind of the field selected last in the item panel, so a block field lists blocks and a fluid field fluids.
function followKind(kind) {
  if (kind === 'items') kind = 'all'; // an item field takes a block's item form too
  if (S.itemKind === kind || !PANEL_KINDS.some(([k]) => k === kind)) return;
  S.itemKind = kind;
  if (S.tab === 'items') renderItems();
}
// Entries whose ID or name contains q; ones that start with it come first.
function candidateHits(kind, q) {
  const starts = [], rest = [];
  for (const e of (S.cands && S.cands[kind]) || []) {
    const id = e[0].toLowerCase(), nm = (e[1] || '').toLowerCase();
    if (id.startsWith(q) || id.includes(':' + q) || nm.startsWith(q)) starts.push(e);
    else if (id.includes(q) || nm.includes(q)) rest.push(e);
  }
  return starts.concat(rest);
}

