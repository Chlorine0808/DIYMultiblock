// ----- recipe
function ioType(o) {
  if (o.type) return o.type === 'block' ? 'symbol' : o.type;
  if ('pattern' in o) return 'structure';
  return IO_TYPES.find(k => k in o) || 'item';
}
// [key, label message, kind]
const IO_FIELDS = {
  item: [['item', 'fId', 'item'], ['amount', 'fAmount', 'expr'], ['perTick', '', 'pertick']],
  ore: [['ore', 'fName', 'ore'], ['amount', 'fAmount', 'expr'], ['perTick', '', 'pertick']],
  fluid: [['fluid', 'fName', 'fluid'], ['amount', 'mB', 'expr'], ['perTick', '', 'pertick']],
  gas: [['gas', 'fName', 'gas'], ['amount', 'mB', 'expr'], ['perTick', '', 'pertick']],
  energy: [['energy', 'fAmount', 'expr'], ['perTick', '', 'pertick']],
  mana: [['mana', 'fAmount', 'expr'], ['perTick', '', 'pertick']],
  essentia: [['essentia', 'fAspect', 'aspect'], ['amount', 'fAmount', 'expr'], ['perTick', '', 'pertick']],
  vis: [['vis', 'fAspect', 'aspect'], ['amount', 'fAmount', 'expr'], ['perTick', '', 'pertick']],
  redstone: [['redstone', 'fStrength', 'expr'], ['perTick', '', 'pertick']],
  symbol: [['symbol', 'fSymbol', 'symbol'], ['replace', 'fReplace', 'block'], ['block', 'fBlock', 'block'], ['amount', 'fMaxCount', 'expr'], ['perTick', '', 'pertick']],
  structure: [['pattern', 'fPattern', 'pattern'], ['symbol', 'fAnchor', 'symbol'], ['amount', 'fAnchors', 'expr'], ['perTick', '', 'pertick']],
};
// Every input and output the game reads takes a port index, except vis input.
const IO_INDEXED = (ty, dir) => !(ty === 'vis' && dir === 'in');
const KNOWN_IO_KEYS = new Set(['index', 'type', 'item', 'ore', 'fluid', 'gas', 'energy', 'mana', 'essentia', 'vis', 'redstone', 'strong', 'symbol', 'pattern', 'replace', 'block',
  'amount', 'perTick', 'consume', 'optional', 'pick', 'nbtMatch', 'nbt', 'nbtList', 'weight', 'chance']);
// nbtList ops as lines of key=value; numbers stay numbers so 0 still means delete.
function opsToText(ops) { return (ops || []).map(op => Object.entries(op).map(([k, v]) => `${k}=${typeof v === 'string' ? v : JSON.stringify(v)}`).join(', ')).join('\n'); }
function textToOps(text) {
  return text.split('\n').map(line => line.trim()).filter(Boolean).map(line => {
    const op = {};
    for (const part of line.split(',')) {
      const m = /^\s*([^=]+?)\s*=\s*(.*?)\s*$/.exec(part); if (!m) continue;
      op[m[1]] = /^-?\d+(\.\d+)?$/.test(m[2]) ? Number(m[2]) : m[2];
    }
    return op;
  });
}
// Vanilla potion effects of 1.7.10 (the dump has no potion list).
const POTIONS = [[1, ['移動速度上昇', 'Speed']], [2, ['移動速度低下', 'Slowness']], [3, ['採掘速度上昇', 'Haste']], [4, ['採掘速度低下', 'Mining Fatigue']],
[5, ['攻撃力上昇', 'Strength']], [6, ['即時回復', 'Instant Health']], [7, ['即時ダメージ', 'Instant Damage']], [8, ['跳躍力上昇', 'Jump Boost']], [9, ['吐き気', 'Nausea']],
[10, ['再生能力', 'Regeneration']], [11, ['耐性', 'Resistance']], [12, ['火炎耐性', 'Fire Resistance']], [13, ['水中呼吸', 'Water Breathing']], [14, ['透明化', 'Invisibility']],
[15, ['盲目', 'Blindness']], [16, ['暗視', 'Night Vision']], [17, ['空腹', 'Hunger']], [18, ['弱体化', 'Weakness']], [19, ['毒', 'Poison']], [20, ['ウィザー', 'Wither']],
[21, ['体力増強', 'Health Boost']], [22, ['衝撃吸収', 'Absorption']], [23, ['満腹度回復', 'Saturation']]];
// What an enchantment or a potion from the panel becomes in nbtList: the list it lives in and one element.
const NBT_KIND = {
  enchants: { path: 'ench', paths: ['ench', 'StoredEnchantments'], op: id => ({ id: Number(id), lvl: 1 }) },
  potions: { path: 'CustomPotionEffects', paths: ['CustomPotionEffects'], op: id => ({ Id: Number(id), Amplifier: 0, Duration: potionTicks(Number(id)) }) },
};
const BLOCK_NBT_PATHS = [['Items', ['中のアイテム', 'items inside']]];
const NBT_PATH_EXAMPLES = [['ench', ['エンチャント', 'enchantments']], ['StoredEnchantments', ['エンチャントの本', 'enchanted book']],
['CustomPotionEffects', ['ポーション効果', 'potion effects']], ['Items', ['中のアイテム', 'items inside']]];
// nbtList operation lines, each with what it does and the list paths it fits.
const NBT_OP_EXAMPLES = [['id=16, lvl=>=5', ['条件: ダメージ増加が 5 以上', 'condition: Sharpness 5 or higher'], NBT_KIND.enchants.paths],
['id=34, lvl=+1', ['耐久力を 1 上げる', 'raise Unbreaking by 1'], NBT_KIND.enchants.paths], ['id=20, lvl=0', ['火属性を削除', 'remove Fire Aspect'], NBT_KIND.enchants.paths],
['Id=1, Amplifier=0, Duration=3600', ['移動速度上昇 I を 3 分', 'Speed I for 3 minutes'], NBT_KIND.potions.paths], ['Slot=0, Count=+1', ['スロット 0 の個数を 1 増やす', 'increase count in slot 0 by 1'], ['Items']]];
// The examples for a list path; a path none of them fits gets them all.
function nbtOpExamples(path) {
  const fit = NBT_OP_EXAMPLES.filter(([, , paths]) => paths.includes(path));
  return fit.length ? fit : NBT_OP_EXAMPLES;
}
const NBT_ASSIGN_EXAMPLES = ["nbt('display.Name') = 'Ticket'", "nbt('RepairCost') = 0", "nbt('Unbreakable') = 1", "nbt('display.color') = 16711680"];
const ITEM_NBT_IN_EXAMPLES = ["nbt('uses') < 3", "!has_nbt('owner')", ...NBT_ASSIGN_EXAMPLES];
const BLOCK_NBT_EXAMPLES = {
  in: ["nbt('energy') >= 1000", "has_nbt('Items')", "!has_nbt('owner')", "nbt('energy') -= 1000"],
  out: ["nbt('energy') = 1000", "nbt('energy') += 1000", "nbt('energy') = nbt('C', 'energy')"],
};
// Appends an element for an enchantment or potion; an empty list of another kind takes the path of this one.
// A new effect's length in ticks: 1 for the instant ones, a vanilla potion's for the brewed ones, else 3 minutes.
const POTION_TICKS = { 6: 1, 7: 1, 23: 1, 2: 1800, 10: 900, 18: 1800, 19: 900 };
function potionTicks(id) { return POTION_TICKS[id] ?? 3600; }
function addNbtOp(nl, kind, id) {
  const k = NBT_KIND[kind];
  if (!(nl.ops || []).length && !k.paths.includes(nl.path)) nl.path = k.path;
  (nl.ops = nl.ops || []).push(k.op(id));
}
function potionName(id) {
  const d = S.reg && S.reg.potions.get(id); if (d) return d.name || d.key;
  const p = POTIONS.find(([n]) => n === id); return p && tx(p[1]);
}
// Seconds for a tick count (20 ticks a second, one decimal at most), keeping a leading operator such as ">=" or "+".
function ticksToSeconds(v) {
  const m = /^([<>=!+*-]*)(\d+(?:\.\d+)?)$/.exec(String(v).trim()); if (!m) return null;
  return m[1] + String(Number((Number(m[2]) / 20).toFixed(1)));
}
// "id=16 → Sharpness" for each element whose id names an enchantment or a potion, by the list it is in.
// A potion effect also gives its Duration in seconds.
function nbtOpNames(nl) {
  const potion = NBT_KIND.potions.paths.includes(nl.path);
  return (nl.ops || []).map(op => {
    const id = Number(op.id ?? op.Id);
    const name = !Number.isInteger(id) ? null : potion ? potionName(id) : (e => e && (e.name || e.key))(S.reg && S.reg.enchants.get(id));
    const secs = potion && op.Duration != null ? ticksToSeconds(op.Duration) : null;
    const parts = [name ? `${'id' in op ? 'id' : 'Id'}=${id} → ${name}` : null, secs != null ? t('potionDuration', op.Duration, secs) : null].filter(Boolean);
    return parts.length ? parts.join(' · ') : null;
  }).filter(Boolean);
}
// nbtList holds one operation object or an array of them; the editor works on the array.
function nbtLists(o) { return o.nbtList == null ? [] : Array.isArray(o.nbtList) ? o.nbtList : [o.nbtList]; }
// One operation is written as an object and more as an array, so a file with one keeps its old form.
function setNbtLists(o, lists) {
  if (!lists.length) delete o.nbtList;
  else o.nbtList = lists.length === 1 ? lists[0] : lists;
}
// A new card takes the first example path no card uses yet.
function addNbtList(o, examples = NBT_PATH_EXAMPLES) {
  const lists = nbtLists(o), used = new Set(lists.map(nl => nl.path));
  const path = (examples.find(([p]) => !used.has(p)) || examples[0])[0];
  setNbtLists(o, [...lists, { path, ops: [] }]);
}
// The example buttons sit in a fold that starts closed. Which folds are open is kept per owner (an io or an nbtList), so a click
// on an example, which redraws the card, does not close the fold again.
const OPEN_EXAMPLES = new WeakMap();
function exampleFold(owner, kind, ...kids) {
  const open = OPEN_EXAMPLES.get(owner) || new Set(); OPEN_EXAMPLES.set(owner, open);
  return h('details', { class: 'exfold', open: open.has(kind), ontoggle: e => { if (e.target.open) open.add(kind); else open.delete(kind); } },
    h('summary', null, t('exFold')), ...kids);
}
function nbtListField(o, nl, onStructural, examples = NBT_PATH_EXAMPLES) {
  // The format, the value rules and the drag help sit in the tooltip so the card stays short.
  const tip = [t('nbtListOps'), t('nbtListHint'), NBT_KIND.potions.paths.includes(nl.path) ? t('nbtPotionHint') : null, t('nbtDragHint')].filter(Boolean).join('\n');
  const ta = h('textarea', {
    class: 'nbtops', rows: Math.max(2, (nl.ops || []).length), value: opsToText(nl.ops), placeholder: 'id=16, lvl=>=5\nid=34, lvl=+1', title: tip,
    oninput: e => { nl.ops = textToOps(e.target.value); changed(); names.textContent = nbtOpNames(nl).join('　'); },
    onfocus: () => { S.lastNbt = { ta, nl, redraw: onStructural }; },
    ondragover: e => e.preventDefault(),
    ondrop: e => {
      const raw = e.dataTransfer && e.dataTransfer.getData('application/x-dmb-nbt'); if (!raw) return;
      e.preventDefault(); const { kind, id } = JSON.parse(raw); addNbtOp(nl, kind, id); onStructural();
    }
  });
  if (S.lastNbt && S.lastNbt.nl === nl) S.lastNbt.ta = ta;
  const names = h('div', { class: 'small nbtnames' }, nbtOpNames(nl).join('　'));
  return h('div', { class: 'nbtlist' }, h('div', { class: 'row' }, h('span', { class: 'mute small' }, 'nbtList · ' + t('nbtListPath')),
    textField(nl, 'path', { w: 120, ph: 'Items' }),
    exampleFold(nl, 'path', h('span', { class: 'nbtex ctxbox exs', style: 'padding:0 4px;margin:0;border:0;background:none' }, examples.map(([p, l]) => h('code', {
      title: tx(l),
      onmousedown: e => { e.preventDefault(); nl.path = p; onStructural(); }
    }, p)))),
    h('button', { class: 'mini del', title: t('nbtListDelTip'), onclick: () => { setNbtLists(o, nbtLists(o).filter(x => x !== nl)); onStructural(); } }, t('nbtListDel'))),
    ta, names,
    exampleFold(nl, 'ops', h('div', { class: 'nbtasgex ctxbox exs', style: 'padding:0;margin:0;border:0;background:none' }, h('span', { class: 'mute small' }, t('nbtAssignEx')),
      nbtOpExamples(nl.path).map(([x, l]) => h('code', { title: tx(l), onmousedown: e => { e.preventDefault(); (nl.ops = nl.ops || []).push(...textToOps(x)); onStructural(); } }, x)))));
}

// ---- the NBT of a block: has and not has are the first nbt line that asks only whether a key is there
const HAS_LINE = /^\s*(!?)\s*has_nbt\(\s*(['"])([^'"]*)\2\s*\)\s*$/;
const nbtLines = o => (o.nbt == null ? [] : [].concat(o.nbt));
const isNbtObject = o => o.nbt != null && typeof o.nbt === 'object' && !Array.isArray(o.nbt);
function hasLine(o) {
  const lines = nbtLines(o), at = lines.findIndex(s => HAS_LINE.test(s)); if (at < 0) return null;
  const m = HAS_LINE.exec(lines[at]); return { at, not: !!m[1], key: m[3] };
}
function setHasLine(o, not, key) {
  const lines = nbtLines(o), cur = hasLine(o), line = `${not ? '!' : ''}has_nbt('${key.replace(/['"]/g, '')}')`;
  if (cur) lines[cur.at] = line; else lines.unshift(line);
  o.nbt = lines;
}
// What the game does with the card as written. Any line or list makes it match by them, whatever nbtMatch says.
function blockNbtMode(o, dir) {
  if (dir === 'out') return o.nbt != null || o.nbtList != null ? 'write' : '';
  const has = hasLine(o); if (has && !o._nbtAsLines) return has.not ? 'nothas' : 'has';
  // An empty nbt array is conditions only too, unless a written nbtMatch is what the game reads.
  if (nbtLines(o).length || o.nbtList != null || (Array.isArray(o.nbt) && !o.nbtMatch)) return 'expr';
  return o.nbtMatch === 'none' || o.nbtMatch === 'exact' ? o.nbtMatch : '';
}
// An item input has no has / not has choices; their lines are conditions like any other. exact stays exact, since its
// assignments say which tag to compare.
function itemNbtMode(o) {
  if (o.nbtMatch === 'exact') return 'exact';
  const mode = blockNbtMode(o, 'in');
  return mode === 'has' || mode === 'nothas' ? 'expr' : mode;
}
const nbtModeOf = (o, dir) => (ioType(o) === 'item' ? itemNbtMode(o) : blockNbtMode(o, dir));
function clearNbt(o) { delete o.nbtMatch; delete o.nbt; delete o.nbtList; delete o._nbtMemo; delete o._nbtAsLines; }
// Conditions only, chosen while a has line is there: the JSON is the same as has with more lines, so only this mark (not
// enumerable, like the memory) keeps the card showing the choice. It is gone once the file is opened again.
function setNbtAsLines(o, on) {
  if (on) Object.defineProperty(o, '_nbtAsLines', { value: true, writable: true, configurable: true, enumerable: false });
  else delete o._nbtAsLines;
}
// The nbt and nbtList that a switch to ignore / none took off, kept on the object (not enumerable, so it never reaches JSON)
// until the choice comes back. History carries it in the snapshot (see fileSnap).
function setNbtMemo(o, memo) { Object.defineProperty(o, '_nbtMemo', { value: memo, writable: true, configurable: true, enumerable: false }); }
const clone = v => JSON.parse(JSON.stringify(v));
const NBT_LINE_MODES = ['has', 'nothas', 'expr', 'write', 'exact'];
// A has line without a key says nothing, so it is not worth bringing back; null when nothing is left to remember.
function nbtToRemember(o) {
  let nbt = o.nbt;
  if (nbt != null && !isNbtObject(o)) {
    const kept = nbtLines(o).filter(s => (HAS_LINE.exec(s) || [])[3] !== '');
    if (kept.length !== nbtLines(o).length) nbt = kept.length ? kept : undefined;
  }
  return nbt == null && o.nbtList == null ? null : { nbt, nbtList: o.nbtList };
}
function setNbtMode(o, v) {
  setNbtAsLines(o, v === 'expr');
  if (NBT_LINE_MODES.includes(v)) {
    delete o.nbtMatch;
    const memo = o._nbtMemo; delete o._nbtMemo;
    // Lines the card already has are the newest; the memory only fills an empty card.
    if (o.nbt == null && o.nbtList == null && memo) { if (memo.nbt != null) o.nbt = clone(memo.nbt); if (memo.nbtList != null) o.nbtList = clone(memo.nbtList); }
    if (v === 'has' || v === 'nothas') setHasLine(o, v === 'nothas', (hasLine(o) || { key: '' }).key);
    else if (v === 'exact') o.nbtMatch = v;
    else if (o.nbt == null && o.nbtList == null) o.nbt = [];
    // A has line without a key asks nothing once it is a plain line.
    if (v === 'expr' && Array.isArray(o.nbt)) o.nbt = o.nbt.filter(s => (HAS_LINE.exec(s) || [])[3] !== '');
    return;
  }
  const memo = nbtToRemember(o); if (memo) setNbtMemo(o, memo);
  delete o.nbtMatch; delete o.nbt; delete o.nbtList;
  if (v === 'none') o.nbtMatch = v;
}
// History snapshots of a recipe file: the memory of each input and output, by position.
function collectNbtMemos(f) {
  if (f.kind !== 'recipe') return undefined;
  const m = {};
  (f.data.recipes || []).forEach((r, ri) => ['inputs', 'outputs'].forEach(k => (r[k] || []).forEach((io, j) => { if (io && io._nbtMemo) m[ri + '.' + k + '.' + j] = io._nbtMemo; })));
  return Object.keys(m).length ? m : undefined;
}
function restoreNbtMemos(f, memos) {
  if (!memos || f.kind !== 'recipe') return;
  for (const [pos, memo] of Object.entries(memos)) {
    const [ri, k, j] = pos.split('.'), io = ((f.data.recipes[ri] || {})[k] || [])[j];
    if (io) setNbtMemo(io, memo);
  }
}
// -= does not check there is enough, so the card should say so. A lower bound is a condition on the same key that
// cannot be false while the key is below the amount: >=, >, ==, or the same with the sides swapped, alone or joined by &&.
const MINUS_LINE = /^\s*nbt\(\s*(['"])([^'"]*)\1\s*\)\s*-=\s*(.+?)\s*$/;
const NUM = /^[+-]?\d+(?:\.\d+)?$/;
const reEsc = s => s.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
// Walks an expression and calls fn(i, depth) for each character outside a string.
function scanTop(text, fn) {
  let q = null, depth = 0;
  for (let i = 0; i < text.length; i++) {
    const c = text[i];
    if (q) { if (c === '\\') i++; else if (c === q) q = null; continue; }
    if (c === "'" || c === '"') { q = c; continue; }
    if (c === '(' || c === '[') { fn(i, depth); depth++; continue; }
    if (c === ')' || c === ']') depth--;
    fn(i, depth);
  }
}
// Takes off parentheses only while the first one closes at the very end.
function stripParens(text) {
  text = text.trim();
  while (text.startsWith('(') && text.endsWith(')')) {
    let paired = true, depth = 0, q = null;
    for (let i = 0; i < text.length; i++) {
      const c = text[i];
      if (q) { if (c === '\\') i++; else if (c === q) q = null; continue; }
      if (c === "'" || c === '"') q = c; else if (c === '(') depth++; else if (c === ')' && --depth === 0 && i < text.length - 1) { paired = false; break; }
    }
    if (!paired) break;
    text = text.slice(1, -1).trim();
  }
  return text;
}
// Indices of op at the top level of the expression (outside strings and brackets).
function topLevelAt(text, op) {
  const at = [];
  scanTop(text, (i, d) => { if (d === 0 && text.startsWith(op, i)) at.push(i); });
  return at;
}
const COMPARE_OPS = ['>=', '<=', '==', '!=', '>', '<'];
// The bounds a condition puts on key from below, as the text of the value.
function boundsOf(expr, key) {
  expr = stripParens(expr);
  if (topLevelAt(expr, '||').length) return [];
  const parts = [], cuts = topLevelAt(expr, '&&');
  if (cuts.length) { let from = 0; for (const c of cuts) { parts.push(expr.slice(from, c)); from = c + 2; } parts.push(expr.slice(from)); return parts.flatMap(p => boundsOf(p, key)); }
  let found = null;
  scanTop(expr, (i, d) => { if (!found && d === 0) { const op = COMPARE_OPS.find(o => expr.startsWith(o, i)); if (op) found = { i, op }; } });
  if (!found) return [];
  const lhs = stripParens(expr.slice(0, found.i)), rhs = stripParens(expr.slice(found.i + found.op.length));
  const isKey = s => { const m = /^nbt\(\s*(['"])([^'"]*)\1\s*\)$/.exec(s); return !!m && m[2] === key; };
  if (isKey(lhs) && ['>=', '>', '=='].includes(found.op)) return [rhs];
  if (isKey(rhs) && ['<=', '<', '=='].includes(found.op)) return [lhs];
  return [];
}
function lowerBounds(lines, key) { return lines.flatMap(line => typeof line === 'string' ? boundsOf(line, key).map(stripParens) : []); }
// For each -= line that lacks a lower bound: its position, key, quote, amount, and the biggest numeric bound it has (low).
function minusProblems(o, dir) {
  if (dir !== 'in' || isNbtObject(o)) return [];
  const lines = nbtLines(o), out = [];
  lines.forEach((line, at) => {
    const m = typeof line === 'string' && MINUS_LINE.exec(line); if (!m) return;
    const [, q, key, v0] = m, v = v0;
    const num = stripParens(v);
    if (NUM.test(num) && Number(num) <= 0) return;
    const bounds = lowerBounds(lines, key);
    if (bounds.some(x => !NUM.test(x) || !NUM.test(num) || Number(x) >= Number(num))) return;
    out.push({ at, key, q, v, low: bounds.length ? String(Math.max(...bounds.map(Number))) : null });
  });
  return out;
}
// An item input whose nbt lines are all assignments asks nothing of the item, so a plain item is accepted too;
// only exact with literal = lines compares the whole tag. An nbtList needs its list, so it never accepts a plain item.
const ASSIGN_LINE = /^\s*nbt\(.*\)\s*(=|\+=|-=|\*=|\/=)\s*[^=]/;
const LITERAL_SET = /^\s*nbt\([^)]*\)\s*=\s*(.+?)\s*$/;
const SCALAR_LITERAL = /^(-?\d+(\.\d+)?[bslfdBSLFD]?|'(?:[^'\\]|\\.)*'|"(?:[^"\\]|\\.)*"|true|false)$/;
// A number, a string, true or false, or an array of literals (the game reads the inside of an array too).
function isLiteralText(text) {
  text = text.trim();
  if (text.startsWith('[') && text.endsWith(']')) {
    const inner = text.slice(1, -1); if (!inner.trim()) return true;
    const cuts = topLevelAt(inner, ','); let from = 0; const parts = [];
    for (const c of cuts) { parts.push(inner.slice(from, c)); from = c + 1; } parts.push(inner.slice(from));
    return parts.every(isLiteralText);
  }
  return SCALAR_LITERAL.test(text);
}
const isLiteralSet = s => { const m = LITERAL_SET.exec(s); return !!m && isLiteralText(m[1]); };
function itemNbtAcceptsPlain(io) {
  const lines = nbtLines(io);
  if (io.nbtList != null || isNbtObject(io) || !lines.length || !lines.every(s => typeof s === 'string' && ASSIGN_LINE.test(s))) return false;
  return !(io.nbtMatch === 'exact' && lines.every(isLiteralSet));
}
// Adds nbt('K') >= V just above the -= line; an amount that is an expression goes in parentheses.
function minusFloorLine(p) { const simple = /^[\w.]+$|^\w+\([^()]*\)$/.test(p.v) || stripParens(p.v) !== p.v; return `nbt(${p.q}${p.key}${p.q}) >= ${simple ? p.v : `(${p.v})`}`; }
function addMinusFloor(o, p) { const lines = nbtLines(o); lines.splice(p.at, 0, minusFloorLine(p)); o.nbt = lines; }
// Words instead of a cross: the crosses in the frame below it each delete one line or one list.
function nbtClearButton(o, onStructural) {
  return h('button', { class: 'mini del nbtclear', title: t('nbtClear'), onclick: () => { clearNbt(o); onStructural(); } }, t('nbtClearShort'));
}
// The choice, and for has / not has its key. refill redraws the line list, which shows the same line.
function nbtField(o, dir, onStructural, refill) {
  const item = ioType(o) === 'item';
  const field = h('span', { class: 'f ' + (item ? 'itemnbt' : 'blocknbt'), title: t(item ? 'nbtItemInTip' : dir === 'out' ? 'nbtBlockOutTip' : 'nbtBlockInTip') });
  fillNbtField(field, o, dir, onStructural, refill);
  return field;
}
// Also redraws the choices when a line typed in the list changes what the card is.
function fillNbtField(field, o, dir, onStructural, refill) {
  const item = ioType(o) === 'item', mode = nbtModeOf(o, dir), key = mode === 'has' || mode === 'nothas' ? hasLine(o) : null;
  const opt = (v, l, rare) => h('option', { value: v, selected: v === mode, hidden: rare && v !== mode }, l);
  const choices = item ? [opt('', t('nbtIgnore')), opt('exact', t('nbtExact')), opt('none', t('nbtNone')), opt('expr', t('nbtByLines'))]
    : dir === 'out' ? [opt('', t('nbtNoWrite')), opt('write', t('nbtWrite'))]
    : [opt('', t('nbtIgnore')), opt('none', t('nbtNone')), opt('has', t('nbtHas')), opt('nothas', t('nbtHasNot')), opt('expr', t('nbtByLines')), ...(mode === 'exact' ? [opt('exact', t('nbtBlockExact'))] : [])];
  // A null argument to replaceChildren would print as "null", so the absent parts are filtered out.
  field.replaceChildren(...[h('span', null, 'NBT'),
    h('select', { onchange: e => { setNbtMode(o, e.target.value); onStructural(); } }, choices),
    key ? h('input', { class: 'nbtkey', style: 'width:110px', value: key.key, placeholder: 'energy', 'aria-label': t('nbtKeyLabel'), title: t('nbtKeyLabel'),
      oninput: e => { setHasLine(o, (hasLine(o) || key).not, e.target.value); changed(); refill(); } }) : null,
    mode ? nbtClearButton(o, onStructural) : null].filter(Boolean));
}

function ioCard(o, list, j, dir, group, onStructural) {
  const ty = ioType(o);
  const card = h('div', { class: 'ioc' + (dir === 'out' ? ' out' : '') });
  card._io = o; // renderProblems finds the card of an input or output by this, to show its warnings under it
  // Everything about the NBT of this input or output is drawn inside one frame.
  const nbtBox = h('div', { class: 'nbtbox' });
  card.append(h('select', {
    onchange: e => {
      const amount = o.amount;
      for (const k of Object.keys(o)) delete o[k];
      delete o._nbtMemo;
      setNbtAsLines(o, false);
      Object.assign(o, ioDefault(e.target.value, group, amount));
      onStructural();
    }
  }, [...IO_TYPES.map(k => h('option', { value: k, selected: k === ty }, tx(IO_LABEL[k]))),
  // A type the editor does not know keeps its name, so the card shows it instead of claiming another.
  ...(IO_FIELDS[ty] ? [] : [h('option', { value: ty, selected: true }, ty)])]));
  const D = dir === 'in' ? 'In' : 'Out';
  const amountCtx = ty === 'energy' || ty === 'mana' ? 'energy' : ty === 'redstone' ? 'redstone' + D : ty === 'symbol' ? 'block' + D : ty === 'structure' ? 'struct' + D : 'amount' + D;
  for (const [k, label0, kind] of IO_FIELDS[ty] || []) {
    const label = label0 && MSG[label0 + D] ? label0 + D : label0;
    let f;
    if (kind === 'expr') f = exprField(o, k, { w: 130, ctx: amountCtx });
    else if (kind === 'item' || kind === 'block') f = idField(o, k, kind);
    else if (kind === 'ore') f = oreField(o, k);
    else if (CAND_KIND[kind]) f = nameField(o, k, kind);
    else if (kind === 'pattern') f = h('span', { class: 'row' }, textField(o, k, { list: 'dl-patterns', w: 140 }),
      ...patternNames(o[k]).filter(findPattern).map(n => h('button', { class: 'mini gopattern', title: t('goPatternTip'), onclick: () => openObject(findPattern(n)) }, '→ ' + n)));
    else if (kind === 'symbol') f = selectField(o, k, symbolsForGroup(group).map(c => [c, c + (RESERVED[c] ? ' ' + tx(RESERVED[c]) : '')]).concat(o[k] && !symbolsForGroup(group).includes(o[k]) ? [[o[k], o[k] + t('notInStructure')]] : []));
    else if (kind === 'pertick') {
      // The Mod reads a missing perTick as every tick for energy only, so "once" there has to be written out.
      const tickByDefault = ty === 'energy';
      const mode = o.perTick === true || (tickByDefault && o.perTick === undefined) ? 'tick' : typeof o.perTick === 'number' ? 'n' : '';
      // A redstone strength is on or off for the run, so it offers no "every n ticks".
      const choices = ty === 'redstone' ? [['', t('rsOnce' + D)], ['tick', t('rsTick' + D)]] : [['', t(dir === 'out' ? 'ptOnceOut' : 'ptOnce')], ['tick', t('ptTick')], ['n', t('ptN')]];
      const tip = ty === 'redstone' ? t(dir === 'out' ? 'rsOnceOutTip' : 'rsTickInTip') : dir === 'out' ? t('ptOnceOutTip') : null;
      f = h('span', { class: 'row' }, h('select', { title: tip, onchange: e => { const v = e.target.value; setKey(o, 'perTick', v === 'tick' ? true : v === 'n' ? 5 : tickByDefault ? false : undefined); onStructural(); } },
        choices.map(([v, l]) => h('option', { value: v, selected: v === mode }, l))),
        mode === 'n' ? textField(o, 'perTick', { num: true, w: 50 }) : null);
    } else f = textField(o, k, { w: 140 });
    card.append(h('span', { class: 'f', title: label && MSG[label + 'Tip'] ? t(label + 'Tip') : null }, label ? h('span', null, t(label)) : '', f));
  }
  if (dir === 'in' && !['symbol', 'structure', 'energy', 'mana', 'redstone'].includes(ty)) card.append(boolField(o, 'consume', t('catalyst'), false));
  if (dir === 'out' && ty === 'redstone') card.append(boolField(o, 'strong', t('strong')));
  if (dir === 'in' && (ty === 'symbol' || ty === 'structure')) card.append(boolField(o, 'consume', t('consume'), true));
  if (ty === 'symbol' || ty === 'structure') card.append(boolField(o, 'optional', t('optional'), true));
  if (dir === 'out' && ty === 'structure') card.append(h('span', { class: 'f', title: t('fPickTip') }, h('span', null, t('fPick')),
    selectField(o, 'pick', [['', t('pickFirst')], ['random', t('pickRandom')]])));
  if (ty === 'item' && dir === 'out') nbtBox.append(h('span', { class: 'f' }, h('span', null, 'NBT'), selectField(o, 'nbtMatch',
    [['', t('nbtIgnore')], ['exact', t('nbtExact')]], { editor: true }),
    o.nbtMatch || o.nbt || o.nbtList ? nbtClearButton(o, onStructural) : null));
  const lineBox = h('div'), isBlock = ty === 'symbol', itemIn = ty === 'item' && dir === 'in', byMode = isBlock || itemIn, mode = byMode ? nbtModeOf(o, dir) : '';
  const nbtExamples = isBlock ? BLOCK_NBT_EXAMPLES[dir] : itemIn && mode === 'expr' ? ITEM_NBT_IN_EXAMPLES : NBT_ASSIGN_EXAMPLES;
  let field = null;
  // An input keeps an empty list as conditions only; a line typed or deleted in the list moves the choice and the key box.
  const fillLines = () => lineBox.replaceChildren(exprListField(o, 'nbt', byMode && dir === 'in' ? 'nbtLine' : 'action',
    nbtExamples[0], isBlock ? (dir === 'in' ? 'nbtBlockIn' : 'nbtBlockOut') : itemIn && mode === 'expr' ? 'nbtItemIn' : 'nbt',
    byMode ? { keepEmpty: dir === 'in' && mode !== 'exact', onSync: () => field && fillNbtField(field, o, dir, onStructural, fillLines) } : undefined));
  if (byMode) { field = nbtField(o, dir, onStructural, fillLines); nbtBox.append(field); }
  // Block and structure IO read an index only off cells that are ports, so the field shows only once one is written.
  const cellIo = ty === 'symbol' || ty === 'structure';
  if (IO_INDEXED(ty, dir) && (!cellIo || o.index !== undefined)) card.append(h('span', { class: 'f', title: t(cellIo ? 'portIndexCellTip' : 'portIndexTip') }, h('span', null, t('portIndex')), textField(o, 'index', { num: true, w: 50, ph: t(cellIo ? 'portIndexAnyCell' : 'portIndexAny') })));
  if (o.weight !== undefined) card.append(h('span', { class: 'f' }, h('span', null, t('weight')), textField(o, 'weight', { num: true, w: 50 })));
  card.append(h('div', { class: 'tail' },
    h('button', { class: 'mini', title: t('dup'), onclick: () => { list.splice(j + 1, 0, JSON.parse(JSON.stringify(o))); onStructural(); } }, '⧉'),
    h('button', { class: 'mini del', title: t('delIo'), onclick: () => { list.splice(j, 1); onStructural(); } }, '×')));
  const paths = isBlock ? BLOCK_NBT_PATHS : NBT_PATH_EXAMPLES;
  // none takes no lines, nor does exact on a block; on an item exact has the assignments that build the tag.
  const linesUsed = mode !== '' && mode !== 'none' && !(isBlock && mode === 'exact');
  if (ty === 'item' || isBlock) for (const nl of nbtLists(o)) nbtBox.append(nbtListField(o, nl, onStructural, paths));
  if ((ty === 'item' && dir === 'out' && (o.nbtMatch || o.nbtList)) || linesUsed) nbtBox.append(h('button', { class: 'mini addnbtlist', onclick: () => { addNbtList(o, paths); onStructural(); } }, t('addNbtList')));
  if (isBlock && isNbtObject(o)) nbtBox.append(h('div', { style: 'width:100%' }, h('span', { class: 'mute small' }, t('nbtOldObject')), rawJsonField(() => o.nbt, v => { o.nbt = v; }, 3)));
  else if ((ty === 'item' && dir === 'out' && (o.nbtMatch || o.nbt)) || linesUsed) {
    fillLines();
    nbtBox.append(h('div', { class: 'nbtlines', style: 'width:100%' }, h('span', { class: 'mute small' }, t(isBlock && dir === 'in' || itemIn && mode === 'expr' ? 'nbtLinesIn' : 'nbtAssign')), lineBox,
      exampleFold(o, 'lines', h('div', { class: 'nbtasgex ctxbox exs', style: 'padding:0;margin:0;border:0;background:none' }, h('span', { class: 'mute small' }, t('nbtAssignEx')),
        nbtExamples.map(x => h('code', { onmousedown: e => { e.preventDefault(); o.nbt = [...[].concat(o.nbt ?? []), x]; onStructural(); } }, x))))));
  }
  if (nbtBox.childNodes.length) card.append(nbtBox);
  const extra = Object.keys(o).filter(k => !KNOWN_IO_KEYS.has(k));
  if (extra.length) card.append(h('div', { class: 'extra' }, t('extraKeys', extra.join(', '))));
  return card;
}

// A new input or output of a type, keeping an amount carried over from the row it replaces.
function ioDefault(nt, group, amount) {
  if (nt === 'energy' || nt === 'mana') return { [nt]: 100, perTick: true };
  if (nt === 'redstone') return { redstone: 15 };
  if (nt === 'symbol') return { symbol: symbolsForGroup(group).find(c => c !== 'Q' && c !== '_') || 'A' };
  if (nt === 'structure') return { type: 'structure', pattern: '', symbol: 'Q' };
  return { [nt]: '', amount: amount ?? (nt === 'fluid' || nt === 'gas' ? 1000 : 1) };
}
function ioList(r, key, dir, group) {
  const list = r[key] || [];
  const box = h('div');
  const redraw = () => { if (list.length) r[key] = list; else delete r[key]; changed({ editor: true }); };
  box.append(...list.map((o, j) => sortable(ioCard(o, list, j, dir, group, redraw), list, j, redraw)));
  box.append(h('div', { class: 'row' },
    h('button', { class: 'mini', onclick: () => { list.push({ item: '', amount: 1 }); redraw(); } }, t('addItem')),
    h('button', { class: 'mini', onclick: () => { list.push({ fluid: '', amount: 1000 }); redraw(); } }, t('addFluid')),
    dir === 'in' ? h('button', { class: 'mini', onclick: () => { list.push({ energy: 100, perTick: true }); redraw(); } }, t('addEnergy')) : null,
    h('select', { class: 'addother', title: t('addOtherTip'), onchange: e => { const nt = e.target.value; e.target.value = ''; if (nt) { list.push(ioDefault(nt, group)); redraw(); } } },
      h('option', { value: '' }, t('addOther')),
      IO_TYPES.filter(k => k !== 'item' && k !== 'fluid' && !(k === 'energy' && dir === 'in')).map(k => h('option', { value: k }, tx(IO_LABEL[k]))))));
  return box;
}
