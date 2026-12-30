// Numbers as NEI prints them: a constant without a trailing .0, otherwise the expression as written.
function neiPlain(v) { const r = Math.round(v * 1000) / 1000; return String(r); }
function neiPercent(v) { return typeof v === 'number' ? neiPlain(v * 100) + '%' : String(v); }
function neiNumber(v) { return typeof v === 'number' ? neiPlain(v) : String(v ?? 1); }
// World values the Mod puts into words when compared with a number (NR-13); the same words as its lang.
const WORLD_TRUTHS = new Map(Object.entries(L.worldTruths));
const WORLD_NUMBERS = new Map(Object.entries(L.worldNumbers));
const MIRROR_OP = { '<': '>', '>': '<', '<=': '>=', '>=': '<=' };
// The words for "<world value> <op> <number>" (either way round), or null for any other expression.
function worldCondWords(expr) {
  const NUM = '(\\d+(?:\\.\\d+)?)', NAME = '([a-z_]+)', OP = '(==|!=|>=|<=|>|<)';
  let m = new RegExp(`^\\s*${NAME}\\s*${OP}\\s*${NUM}\\s*$`).exec(String(expr));
  let name, op, num;
  if (m) [, name, op, num] = m;
  else {
    m = new RegExp(`^\\s*${NUM}\\s*${OP}\\s*${NAME}\\s*$`).exec(String(expr));
    if (!m) return null;
    [, num, op, name] = m; op = MIRROR_OP[op] || op;
  }
  if (name === 'moon') name = 'moon_phase';
  num = String(Number(num));
  if (WORLD_TRUTHS.has(name)) {
    if ((op !== '==' && op !== '!=') || (num !== '0' && num !== '1')) return null;
    const [yes, no] = tx(WORLD_TRUTHS.get(name));
    return (op === '==') === (num === '1') ? yes : no;
  }
  if (WORLD_NUMBERS.has(name)) return `${tx(WORLD_NUMBERS.get(name))} ${op} ${num}`;
  return null;
}
// An expression condition as the game words it: || and && join parts worded one by one. Brackets and ! stay as written.
function exprCondText(expr) {
  const s = String(expr);
  if (/[()]|!(?!=)/.test(s)) return worldCondWords(s) ?? s;
  for (const [op, join] of [['||', 'cOrJoin'], ['&&', 'cAndJoin']]) {
    const parts = s.split(op);
    if (parts.length > 1) return parts.map(p => '(' + exprCondText(p) + ')').join(t(join));
  }
  return worldCondWords(s) ?? s.trim();
}
function condText(c) {
  const k = condKind(c);
  // A custom description replaces the generated text; @key (a lang key) stays as typed, @@ is one literal @.
  if (k !== 'raw' && typeof c.description === 'string' && c.description) return c.description.startsWith('@@') ? c.description.slice(1) : c.description;
  if (k === 'expression') return exprCondText(c.expression);
  if (k === 'weather') return 'weather ' + c.weather;
  if (k === 'dimension') return 'dimension ' + c.dimension;
  if (k === 'block') return 'block ' + idLabel(String(c.block));
  if (k === 'biome') {
    const parts = [].concat(c.biome ?? [], c.biomes ?? [], c.tag ?? [], c.tags ?? []).map(String);
    if (c.minTemp != null || c.maxTemp != null) parts.push(`temp[${c.minTemp ?? ''}, ${c.maxTemp ?? ''}]`);
    if (c.minHumid != null || c.maxHumid != null) parts.push(`humid[${c.minHumid ?? ''}, ${c.maxHumid ?? ''}]`);
    return 'biome ' + parts.join(' ');
  }
  if (k === 'not') return t('cNotPre') + '(' + condText(c.not) + ')';
  if (k === 'and' || k === 'or') return [].concat(c[k]).map(x => '(' + condText(x) + ')').join(t(k === 'and' ? 'cAndJoin' : 'cOrJoin'));
  if (LOGIC.includes(k)) return k + '(' + [].concat(c[k]).map(condText).join(', ') + ')';
  return JSON.stringify(c);
}
function idLabel(id) { return (id && idName(id)) || String(id || '?').replace(/^minecraft:/, ''); }
function neiCard(r) {
  const label = (o, dir) => {
    const ty = ioType(o);
    const amt = o.amount != null ? ` ×${o.amount}` : '';
    const pt = o.perTick === true ? '/t' : typeof o.perTick === 'number' ? `/${o.perTick}t` : '';
    const opt = o.optional ? t('neiOptional') : '';
    if (ty === 'energy') return `⚡ ${o.energy}${pt}`;
    if (ty === 'mana') return `✦ ${o.mana}${pt}`;
    if (ty === 'symbol') return `▣ ${t('neiCell', o.symbol)} ${dir === 'in' ? t(o.consume === false ? 'neiKept' : 'neiConsumed') : o.block ? t('neiBecomes', idLabel(o.block)) : ''}${opt}`;
    if (ty === 'structure') return '▦ ' + t(dir === 'in' ? 'neiStructIn' : 'neiStructOut', o.pattern || '?', o.symbol || 'Q') + opt;
    const v = String(o[ty] ?? '');
    const name = ty === 'item' || ty === 'block' ? idLabel(v) : ty === 'ore' ? 'ore:' + v : v.replace(/^minecraft:/, '') || '?';
    return `${name}${amt}${pt}${o.consume === false ? t('neiCatalyst') : ''}${opt}`;
  };
  const slots = (list, dir = 'out') => (list || []).map(o => h('span', { class: 'slot', title: JSON.stringify(o) }, label(o, dir)));
  const extras = [];
  for (const d of r.decorators || []) {
    const k = decoKind(d);
    if (k === 'chance') extras.push(h('div', { class: 'line' }, t('neiDChance', neiPercent(d.chance))));
    else if (k === 'bonus') { const b = d.bonus || d; extras.push(h('div', { class: 'line' }, t('neiDBonus', neiPercent(b.chance))), h('div', { class: 'under' }, slots(b.outputs))); }
    else if (k === 'weighted_random') {
      const outs = d.outputs || [];
      extras.push(h('div', { class: 'line' }, t('neiDWeighted', neiNumber(d.rolls ?? 1), outs.map(o => neiNumber(o.weight ?? 1)).join(' / '))), h('div', { class: 'under' }, slots(outs)));
    } else extras.push(h('div', { class: 'line' }, t('neiDOther', d.type || Object.keys(d)[0] || '?')));
  }
  const conds = r.conditions == null ? [] : [].concat(r.conditions);
  const dur = r.duration;
  return h('section', { class: 'card' }, h('h2', null, t('neiTitle')),
    h('div', { class: 'nei' }, slots(r.inputs, 'in'), h('span', { class: 'arrow' }, '➜'), slots(r.outputs),
      h('div', { class: 'line' }, typeof dur === 'string' && !/^\d+$/.test(dur) ? t('neiWorkExpr', dur) : t('neiWork', dur ?? '?')),
      r.tiers ? h('div', null, h('div', { class: 'head' }, t('neiTiers')), Object.entries(r.tiers).map(([c, v]) => h('div', { class: 'line under' }, `${c}: Tier ${typeof v === 'object' ? JSON.stringify(v) : v}`))) : null,
      conds.length ? h('div', null, h('div', { class: 'head' }, t('neiConds')), conds.map(c => h('div', { class: 'line under' }, condText(c)))) : null,
      extras.length ? h('div', null, h('div', { class: 'head' }, t('neiExtras')), extras) : null));
}
