// ---------------------------------------------------------------- checks across all files
const PORT_OF = { item: 'item', ore: 'item', fluid: 'fluid', gas: 'gas', energy: 'energy', mana: 'mana', essentia: 'essentia', vis: 'vis', redstone: 'redstone' };
// Every block ID of a structure mapping, in the forms the game reads: a string, an array, { block } or { id },
// { blocks: [...] } and { component, tiers }. Array entries are strings or { id }.
function mappingIds(m) {
  if (typeof m === 'string') return [m];
  const one = b => (typeof b === 'string' ? b : b && b.id);
  if (Array.isArray(m)) return m.map(one).filter(Boolean);
  if (!m || typeof m !== 'object') return [];
  if (typeof (m.block ?? m.id) === 'string') return [m.block ?? m.id];
  return [...(Array.isArray(m.blocks) ? m.blocks : []).map(one), ...Object.keys(m.tiers || {})].filter(Boolean);
}
// What an outside block in a symbol of externalPorts can serve. The game asks the block's tile entity at run time,
// so this is the editor's guess: known blocks by ID; another mod's block might serve anything but vis
// (vis has no outside port); other vanilla blocks serve nothing.
const EXTERNAL_KINDS = {
  'minecraft:chest': ['item'], 'minecraft:trapped_chest': ['item'], 'minecraft:hopper': ['item'], 'minecraft:dispenser': ['item'], 'minecraft:dropper': ['item'],
  'minecraft:furnace': ['item'], 'minecraft:lit_furnace': ['item'],
  'ThermalExpansion:Tank': ['fluid'], 'ThermalExpansion:Cell': ['energy'], 'ThermalExpansion:Strongbox': ['item'], 'ThermalExpansion:Cache': ['item'],
  'EnderIO:blockTank': ['fluid'], 'EnderIO:blockReservoir': ['fluid'], 'EnderIO:blockCapBank': ['energy'], 'TConstruct:LavaTank': ['fluid'],
  'Botania:pool': ['mana'], 'Mekanism:GasTank': ['gas'], 'Mekanism:EnergyCube': ['energy'],
  'Thaumcraft:blockJar': ['essentia'], 'Thaumcraft:blockEssentiaReservoir': ['essentia'], 'Thaumcraft:blockTube': ['essentia'],
};
const EXTERNAL_ANY = ['item', 'fluid', 'gas', 'energy', 'mana', 'essentia'];
function externalKinds(id) {
  const base = idBase(id);
  if (base.startsWith('diymultiblock:')) return [];
  return EXTERNAL_KINDS[base] || (base.startsWith('minecraft:') ? [] : EXTERNAL_ANY);
}
function structureHasPort(st, kind, dir) {
  const maps = { ...defaultMappings(), ...(st.mappings || {}) };
  const ids = Object.values(maps).flatMap(mappingIds).map(idBase);
  const want = `diymultiblock:${kind}_${dir === 'in' ? 'input' : 'output'}`;
  // Multi ports are named <kind>_input_x<tanks> (fluid and gas).
  if (ids.some(x => x === want || x === want + '_me' || x.startsWith(want + '_x'))) return true;
  // inputOnly / outputOnly fix the direction of an outside port; otherwise the wrench sets it, so either works.
  // The game reads only the first character of each entry.
  const syms = k => (st[k] || []).map(s => String(s)[0]);
  const lock = c => (syms('inputOnly').includes(c) ? 'in' : syms('outputOnly').includes(c) ? 'out' : null);
  for (const c of syms('externalPorts')) if ((lock(c) || dir) === dir && mappingIds(maps[c]).some(id => externalKinds(id).includes(kind))) return true;
  const reqs = Array.isArray(st.requirements) ? st.requirements.map(r => r.type) : Object.keys(st.requirements || {});
  return reqs.includes(kind + (dir === 'in' ? 'Input' : 'Output'));
}
// Conditions nest through and / or / not; yields every leaf object.
function* condLeaves(c) {
  if (Array.isArray(c)) { for (const x of c) yield* condLeaves(x); return; }
  if (!c || typeof c !== 'object') return;
  const nested = ['and', 'or', 'not', 'nand', 'nor', 'xor'].filter(k => k in c);
  if (nested.length) { for (const k of nested) yield* condLeaves(c[k]); return; }
  yield c;
}
function globalIssues() {
  const out = [], r = S.reg, hasReg = r && r.items.size;
  const add = (lv, msg, fi, i) => out.push({ lv, msg, fi, i });
  const usedPatterns = new Set();
  let fe = false; // a forEach recipe builds names from {m}; those are checked by the expansion
  const checkName = (map, key, v, label, fi, i) => { if (hasReg && map.size && v != null && v !== '' && !(fe && FE_HAS.test(v)) && !map.has(v)) add('warn', t(key, label, v), fi, i); };
  S.files.forEach((f, fi) => {
    if (f.kind === 'structure') f.data.forEach((st, i) => {
      const label = st.name || t('noName');
      for (const m of Object.values(st.mappings || {})) for (const id of mappingIds(m)) if (!idKnown(id)) add('warn', t('gUnknownItem', label, id), fi, i);
      if (st.name === 'default' || isSideStructure(st)) return;
      if ((st.layers || []).length && !(st.layers || []).some(l => getRows(l).some(row => row.includes('Q')))) add('err', t('gNoController', label), fi, i);
      if (!recipesOfGroups(machineGroupsOf(st)).length) add('info', t('gNoRecipes', label), fi, i);
    });
    if (f.kind === 'pattern') f.data.forEach((p, i) => {
      for (const m of Object.values(p.mappings || {})) {
        const ids = typeof m === 'string' ? [m] : m && typeof m === 'object' ? [m.block, ...Object.keys(m.weights || {})] : [];
        for (const id of ids) if (id && id !== '_' && id !== ' ' && !idKnown(id)) add('warn', t('gUnknownItem', p.name || f.path, id), fi, i);
      }
    });
    if (f.kind !== 'recipe') return;
    const warned = new Set();
    f.data.recipes.forEach((rc, i) => {
      const group = recipeGroupOf(f, rc), sts = structuresForGroup(group);
      if (!sts.length && !warned.has(group)) { warned.add(group); add('warn', t('gNoStructure', f.path, group), fi, i); }
      const label = `${f.path} › ${rc.name || rc.registryName || '#' + (i + 1)}`;
      fe = !!mergedRecipe(rc).forEach;
      const ios = [...(rc.inputs || []).map(o => [o, 'in']), ...(rc.outputs || []).map(o => [o, 'out'])];
      for (const d of rc.decorators || []) for (const o of (d.bonus || d).outputs || []) ios.push([o, 'out']);
      const portsSeen = new Set();
      for (const [o, dir] of ios) {
        const ty = ioType(o);
        if (o.pattern) {
          usedPatterns.add(o.pattern);
          const pat = S.files.filter(x => x.kind === 'pattern').flatMap(x => x.data).find(x => x.name === o.pattern);
          if (pat && dir === 'in' && patternIsRandom(pat)) add('err', `${label}: ${o.pattern} — ${t('pPatternRandom')}`, fi, i);
        }
        if (ty === 'item' && !(fe && FE_HAS.test(o.item)) && !idKnown(o.item)) add('warn', t('gUnknownItem', label, o.item), fi, i);
        if (ty === 'symbol') for (const k of ['block', 'replace']) if (o[k] && !idKnown(o[k])) add('warn', t('gUnknownItem', label, o[k]), fi, i);
        if (hasReg) {
          if (ty === 'fluid') checkName(r.fluids, 'gUnknownFluid', o.fluid, label, fi, i);
          if (ty === 'gas') checkName(r.gases, 'gUnknownGas', o.gas, label, fi, i);
          if (ty === 'essentia' || ty === 'vis') checkName(r.aspects, 'gUnknownAspect', o[ty], label, fi, i);
          if (ty === 'ore') checkName(r.ores, 'gUnknownOre', o.ore, label, fi, i);
        }
        const port = PORT_OF[ty], key = port + dir;
        if (port && !portsSeen.has(key)) {
          portsSeen.add(key);
          for (const st of sts) if (!structureHasPort(st, port, dir)) add('warn', t('gNoPort', label, tx(IO_LABEL[port]), t(dir === 'in' ? 'dirIn' : 'dirOut'), st.name), fi, i);
        }
      }
      if (hasReg) for (const c of condLeaves(rc.conditions)) {
        if (c.block && !idKnown(c.block)) add('warn', t('gUnknownItem', label, c.block), fi, i);
        for (const b of [].concat(c.biome ?? [])) if (r.biomes.size && typeof b === 'string' && ![...r.biomes].some(x => x.toLowerCase() === b.toLowerCase())) add('warn', t('gUnknownBiome', label, b), fi, i);
        for (const dm of [].concat(c.dimension ?? [])) if (r.dims.size && typeof dm === 'number' && !r.dims.has(dm)) add('warn', t('gUnknownDim', label, dm), fi, i);
      }
    });
  });
  for (const p of S.patterns) if (!usedPatterns.has(p)) add('info', t('gUnusedPattern', p));
  const seen = new Set();
  return out.filter(x => !seen.has(x.msg) && seen.add(x.msg));
}
function renderGlobal() {
  const card = $('#global-card'); if (!card) return;
  const loadIssues = loadErrorIssues(), failed = new Set(loadIssues.filter(x => x.fi != null).map(x => x.fi + ':' + x.i));
  const issues = [...loadIssues, ...globalIssues().filter(x => !(x.lv === 'err' && failed.has(x.fi + ':' + x.i)))];
  if (!issues.length) { card.replaceChildren(h('div', { class: 'small mute' }, t('globalNone'))); return; }
  const rank = { err: 0, warn: 1, info: 2 };
  issues.sort((a, b) => rank[a.lv] - rank[b.lv]);
  card.replaceChildren(h('details', { open: S.globalOpen ?? issues.some(x => x.lv !== 'info'), ontoggle: e => { S.globalOpen = e.target.open; } },
    h('summary', null, t('global', issues.length)),
    h('ul', { class: 'probs' }, issues.map(x => h('li', {
      class: x.lv + (x.fi != null ? ' jump' : ''),
      onclick: x.fi != null ? () => { S.sel = { fi: x.fi, i: x.i }; S.layer = 0; renderAll(); } : null
    }, x.node || x.msg)))));
}

