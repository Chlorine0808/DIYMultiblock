// ---------------------------------------------------------------- forEach: the game's expansion (RecipeForEach.java) as far as the page can follow it
const FE_REF = /\{([A-Za-z_][A-Za-z0-9_]*)\}/g, FE_HAS = /\{[A-Za-z_][A-Za-z0-9_]*\}/;
const feSafe = s => String(s).replace(/\s+/g, '_').replace(/[^\p{L}\p{N}_]/gu, '');
const feTexts = v => (Array.isArray(v) ? v : v == null ? [] : [v]).filter(x => x !== null && typeof x !== 'object').map(String);
function recipeByRegistryName(name) {
  for (const f of S.files) if (f.kind === 'recipe') { const r = f.data.recipes.find(x => x.registryName === name); if (r) return r; }
  return null;
}
// The recipe with its parents merged in as the loader does: inputs, outputs and conditions joined, other keys from the parent when missing.
function mergedRecipe(r, seen = new Set()) {
  const p = r.parent && !seen.has(r.parent) ? recipeByRegistryName(r.parent) : null;
  if (!p) return r;
  seen.add(r.parent);
  const base = mergedRecipe(p, seen), out = { ...r };
  for (const [k, v] of Object.entries(base)) {
    if (['abstract', 'parent', 'registryName'].includes(k)) continue;
    if (!(k in out)) out[k] = v;
    else if (['inputs', 'outputs', 'conditions'].includes(k) && Array.isArray(v) && Array.isArray(out[k])) out[k] = [...v, ...out[k]];
  }
  return out;
}
function* feStrings(v, path) {
  if (typeof v === 'string') yield [path, v];
  else if (Array.isArray(v)) for (let i = 0; i < v.length; i++) yield* feStrings(v[i], `${path}[${i}]`);
  else if (v && typeof v === 'object') for (const [k, x] of Object.entries(v)) yield* feStrings(x, path ? `${path}.${k}` : k);
}
function feOverrides(spec) {
  if (spec && typeof spec === 'object' && !Array.isArray(spec)) return Object.entries(spec).map(([v, keys], i) => ({ key: `overrides.${v}.for`, values: [v], keys: keys || {} }));
  return (Array.isArray(spec) ? spec : []).map((o, i) => { const { for: fr, ...keys } = o || {}; return { key: `overrides[${i}].for`, values: feTexts(fr), keys }; });
}
// Expands what the page can: lists always, ore patterns when ores (the registry's ore names) is given, else one "in game" placeholder row.
// Returns { rows: [{ name, values, over, skipped, pending }], errors: [[key, message]], inGame: [variable] }.
function forEachPreview(r, base, ores) {
  const out = { rows: [], errors: [], inGame: [] }, spec = r.forEach;
  if (!spec || typeof spec !== 'object' || Array.isArray(spec) || !Object.keys(spec).length) { out.errors.push(['forEach', t('feNotObject')]); return out; }
  const vars = [];
  let fromOres = false;
  for (const [name, v] of Object.entries(spec)) {
    const key = 'forEach.' + name;
    if (!/^[A-Za-z_][A-Za-z0-9_]*$/.test(name)) { out.errors.push([key, t('feBadName')]); continue; }
    if (Array.isArray(v) && v.every(x => x !== null && typeof x !== 'object')) { vars.push([name, v.map(x => ({ text: String(x), raw: x }))]); continue; }
    const material = v && typeof v === 'object' && !Array.isArray(v) && typeof v.material === 'string' ? v.material : null;
    const pat = typeof v === 'string' ? v : material;
    if (pat == null) { out.errors.push([key, t('feBadValue')]); continue; }
    if (material != null && pat.split('*').length !== 2) { out.errors.push([key, t('feOneStar')]); continue; }
    fromOres = true;
    if (!ores) { out.inGame.push(name); vars.push([name, [{ text: `‹${pat}›`, pending: true }]]); continue; }
    const [head, tail] = pat.split('*'), re = new RegExp('^' + pat.split('*').map(x => x.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')).join('.*') + '$');
    const names = [...ores].filter(n => material != null ? n.length > head.length + tail.length && n.startsWith(head) && n.endsWith(tail) : re.test(n)).sort();
    vars.push([name, names.map(n => ({ text: material != null ? n.slice(head.length, n.length - tail.length) : n, raw: n }))]);
  }
  if (out.errors.length) return out;
  const names = new Set(vars.map(([n]) => n)), body = { ...r };
  delete body.forEach; delete body.except; delete body.overrides;
  const overrides = feOverrides(r.overrides);
  const strings = [...feStrings(body, '')];
  overrides.forEach(o => strings.push(...feStrings(o.keys, o.key.replace(/\.for$/, ''))));
  for (const [path, s] of strings) for (const m of s.matchAll(FE_REF)) if (!names.has(m[1])) out.errors.push([path, t('feUnknownRef', m[0])]);
  if (out.errors.length) return out;
  // A value the ore dictionary lacks is the pack's gap, not a typo: only written lists are checked
  if (!fromOres) {
    const known = new Set(vars.flatMap(([, vs]) => vs.map(x => x.text)));
    for (const o of overrides) for (const v of o.values) if (!known.has(v)) out.errors.push([o.key, t('feUnknownFor', v)]);
  }
  const except = new Set(feTexts(r.except));
  let combos = [[]];
  for (const [name, vs] of vars) combos = combos.flatMap(c => vs.map(v => [...c, [name, v]]));
  const fill = (s, c) => s.replace(FE_REF, (_, n) => c.find(([x]) => x === n)[1].text);
  for (const c of combos) {
    if (c.some(([, v]) => !v.pending && except.has(v.text))) continue;
    const hit = overrides.filter(o => c.some(([, v]) => o.values.includes(v.text)));
    const recipe = { ...body }; for (const o of hit) Object.assign(recipe, o.keys);
    const missing = ores && !c.some(([, v]) => v.pending)
      ? [...feStrings(recipe, '')].filter(([p, s]) => /(^|\.)ore$/.test(p) && FE_HAS.test(s) && !fill(s, c).split('|').some(n => ores.has(n))).map(([, s]) => fill(s, c))
      : [];
    out.rows.push({
      name: `${base}_${c.map(([, v]) => v.pending ? v.text : feSafe(v.text)).join('_')}`, values: Object.fromEntries(c.map(([n, v]) => [n, v.text])),
      over: [...new Set(hit.flatMap(o => Object.keys(o.keys)))], skipped: missing, pending: c.some(([, v]) => v.pending)
    });
  }
  return out;
}
// The name the loader gives a recipe without a registryName is its name made safe.
const feBaseName = r => r.registryName || feSafe(r.name || '') || '…';
function forEachList(r) {
  const m = mergedRecipe(r), box = h('div', { class: 'felist' });
  if (!m.forEach) return box;
  if (r.abstract) { box.append(h('div', { class: 'mute small' }, t('feAbstract'))); return box; }
  if (!r.forEach) box.append(h('div', { class: 'mute small' }, t('feInherited', r.parent)));
  const ores = S.reg && S.reg.ores.size ? new Set(S.reg.ores.keys()) : null;
  const p = forEachPreview(m, feBaseName(r), ores);
  for (const [k, msg] of p.errors) box.append(h('div', { class: 'st err small' }, `✕ ${k}: ${msg}`));
  if (p.inGame.length) box.append(h('div', { class: 'st warn small' }, t('feInGame', p.inGame.join(', '))));
  if (p.errors.some(([k]) => !k.endsWith('.for'))) return box;
  box.append(h('div', { class: 'mute small' }, t('feList', p.rows.filter(x => !x.skipped.length).length)));
  box.append(h('ul', { class: 'small', style: 'margin:4px 0;padding-left:18px' }, p.rows.map(x => h('li', { class: x.skipped.length ? 'mute' : null },
    h('code', null, x.name), ' ', Object.entries(x.values).map(([k, v]) => `${k}=${v}`).join(' '),
    x.over.length ? h('span', { class: 'mute' }, ' · ' + t('feOver', x.over.join(', '))) : null,
    x.skipped.length ? h('span', { class: 'st warn' }, ' · ' + t('feSkipped', x.skipped.join(', '))) : null))));
  return box;
}
// A JSON textarea for one key; empty text removes the key.
function jsonKeyField(o, k, ph, rows = 3) {
  const ta = h('textarea', { rows, placeholder: ph, value: o[k] == null ? '' : JSON.stringify(o[k]) });
  const st = h('div', { class: 'st small' });
  ta.addEventListener('input', () => {
    if (!ta.value.trim()) { setKey(o, k, undefined); st.textContent = ''; changed(); return; }
    try { setKey(o, k, JSON.parse(ta.value)); st.className = 'st ok small'; st.textContent = t('jsonOk'); changed(); }
    catch (e) { st.className = 'st err small'; st.textContent = '✕ ' + e.message; }
  });
  return h('div', null, ta, st);
}
function forEachCard(r) {
  const exceptText = h('input', {
    value: feTexts(r.except).join(', '), placeholder: t('feExceptPh'), style: 'width:100%',
    oninput: e => { const v = e.target.value.split(',').map(x => x.trim()).filter(Boolean); setKey(r, 'except', v.length ? v : undefined); changed(); }
  });
  return h('section', { class: 'card', 'data-sec': 'forEach' }, h('h2', null, t('feTitle'), h('span', { class: 'hint' }, t('feHint'))),
    h('div', { class: 'grid2' },
      h('label', null, t('feVars')), jsonKeyField(r, 'forEach', '{ "m": { "material": "ingot*" } }', 2),
      h('label', null, t('feExcept')), exceptText,
      h('label', null, t('feOverrides')), jsonKeyField(r, 'overrides', '[ { "for": ["Gold"], "duration": 400 } ]', 2)),
    forEachList(r));
}

