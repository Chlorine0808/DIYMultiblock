// ---------------------------------------------------------------- reference data (texts live in src/lang/*.json as L.*)
const RESERVED = L.reserved;
const PORT_TYPES = ['itemInput', 'itemOutput', 'fluidInput', 'fluidOutput', 'energyInput', 'energyOutput',
  'manaInput', 'manaOutput', 'gasInput', 'gasOutput', 'essentiaInput', 'essentiaOutput', 'visInput', 'visOutput', 'redstoneInput', 'redstoneOutput'];
const IO_TYPES = ['item', 'ore', 'fluid', 'gas', 'energy', 'mana', 'essentia', 'vis', 'redstone', 'symbol', 'structure'];
const IO_LABEL = L.ioLabel;
const DYE = ['white', 'orange', 'magenta', 'light_blue', 'yellow', 'lime', 'pink', 'gray', 'silver', 'cyan', 'purple', 'blue', 'brown', 'green', 'red', 'black'];

const VAR_DESC = { ...L.varDesc };
const VARS = new Set(['day', 'total_days', 'time', 'tick', 'moon', 'moon_phase', 'x', 'y', 'z', 'cell_x', 'cell_y', 'cell_z', 'dimension',
  'is_day', 'is_night', 'is_raining', 'is_thundering', 'temp', 'humidity', 'light', 'light_block', 'light_sky', 'can_see_sky', 'can_see_void',
  'recipe_tick', 'progress_tick', 'redstone_signal', 'seed', 'random_seed', 'world_seed', 'facing', 'pi', 'e',
  'power', 'power_p', 'energy_per_tick', 'recipe_count', 'count_recipe', 'recipe_types_count', 'count_recipe_type', 'progress', 'progress_percent',
  'tier', 'is_running', 'is_waiting', 'redstone', 'redstone_input', 'timeplaced', 'timecontinue', 'batch', 'speed_multi', 'energy_multi', 'slice_count',
  // Aliases the Mod also reads (MachinePropertyExpression).
  'batch_size', 'current_batch', 'speed_multiplier', 'multiplier_speed', 'energy_multiplier', 'multiplier_energy',
  'recipeprocessed', 'recipeprocessedtype', 'count_recipe_types']);
const FUNCS = new Set(['abs', 'sqrt', 'cbrt', 'pow', 'min', 'max', 'sin', 'cos', 'tan', 'asin', 'acos', 'atan', 'atan2', 'rad', 'deg',
  'floor', 'ceil', 'ceiling', 'round', 'clamp', 'sign', 'exp', 'log', 'ln', 'log10', 'fact', 'tetrate', 'perm', 'npr', 'permu', 'permutation',
  'combi', 'ncr', 'combination', 'random', 'noise', 'chance', 'can_see_sky', 'can_see_void', 'count_blocks', 'var', 'nbt', 'has_nbt', 'slice_count',
  'item_slot', 'item_slot_in', 'item_slot_out', 'item_slot_empty', 'essentia', 'vis']);
for (const k of ['item', 'fluid', 'gas', 'energy', 'mana', 'essentia', 'vis']) {
  for (const s of ['', '_stored', '_total', '_max', '_capacity', '_f', '_free', '_space', '_p', '_percent']) VARS.add(k + s);
  VARS.add('total_' + k); VARS.add('total_' + k + '_max'); VARS.add('total_' + k + '_capacity');
  if (['item', 'fluid', 'gas'].includes(k)) for (const s of ['', '_in', '_out', '_f_in', '_f_out', '_f']) { VARS.add(k + s); if (s !== '_f' || k === 'item') FUNCS.add(k + s); }
}

// The dictionary tab structure; display names, category headers, notes, and descriptions come from L.dict.
const DICT_SPEC = [
  [
    ['+ - * / %', 'tier * 10 + 5'], ['^ **', '2 ^ (tier - 1)'], ['^^', '2 ^^ 3'],
    ['== != > < >= <=', '10 + (day > 100) * 5'], ['&& || !', 'is_night == 1 && !is_raining'],
    ['a ? b : c', 'tier >= 5 ? tier * 2 : tier'], ['( )  { }', '(tier + 1) * 2'],
  ],
  [
    ['day', 'day % 7 == 0'], ['time', 'time < 12000 ? 5 : 1'], ['tick', 'tick % 20'],
    ['moon_phase', '8 - moon_phase'], ['is_day', 'is_day == 1'], ['is_night', 'is_night == 1'],
  ],
  [
    ['is_raining', 'is_raining == 1'], ['is_thundering', 'is_thundering == 1'], ['temp', 'temp > 1.0'],
    ['humidity', 'humidity > 0.8'], ['dimension', 'dimension == -1'], ['y', 'y < 20 ? 2 : 1'],
    ['facing', 'facing == 1'], ['light', 'light < 7'], ['can_see_sky', 'can_see_sky == 1'],
    ['can_see_void', 'can_see_void == 1'], ['redstone_signal', 'redstone_signal > 0'],
  ],
  [
    ['tier', 'tier * 10'], [null, 'tier.casing >= 2', 'tier.casing'], ['is_running', 'is_running * 15'],
    ['is_waiting', 'is_waiting == 1'], ['progress', 'progress > 0.5'], ['recipe_tick', 'recipe_tick > 100'],
    ['progress_tick', 'progress_tick % 20 == 0'], ['recipe_count', 'min(100, floor(sqrt(recipe_count) * 5))'],
    ['recipe_types_count', 'recipe_types_count'], ['timeplaced', 'timeplaced > 24000'], ['timecontinue', 'timecontinue > 1200'],
    ['redstone', 'redstone'], ['redstone_input', 'redstone_input >= 8'], ['batch', 'batch > 1'],
    ['speed_multi', '100 * speed_multi'], ['energy_multi', '100 * energy_multi'],
    ['slice_count', '1 + 0.5 * (slice_count - 1)'], [null, "slice_count('coil') * 2", "slice_count('"],
  ],
  [
    ['K', 'energy', 'energy'], ['K_max', 'energy_max', 'energy_max'], ['K_f', 'fluid_f', 'fluid_f'],
    ['K_p', 'floor(1000 * (1.0 + energy_p * 0.5))', 'energy_p'], ['K_in / K_out', 'item_out', 'item_out'],
    [null, 'fluid("water") >= 1000', 'fluid("water")'], ['item("ID")', 'item("minecraft:coal")', 'item("minecraft:coal")'],
    ['energy_per_tick', 'energy_per_tick'], ['item_slot_empty()', 'item_slot_empty() > 0', 'item_slot_empty()'],
  ],
  [
    ['min(a, b, …)', 'min(64, tier * 8)', 'min('], ['max(a, b, …)', 'max(20, 200 - tier * 30)', 'max('],
    ['clamp(v, lo, hi)', 'clamp(floor(energy / 10000), 1, 8)', 'clamp('], ['floor(x) ceil(x) round(x)', 'floor(tier * 1.5)', 'floor('],
    ['abs sqrt cbrt pow', 'sqrt(recipe_count)', 'sqrt('], ['log(x) ln(x) log10(x)', 'log(8, 2)', 'log('],
    ['sin cos tan atan2 …', '1 + floor(sin(day * 0.1) * 3)', 'sin('], ['pi e', '2 * pi * tier', 'pi'],
    ['sign(x) exp(x)', "sign(var('heat'))", 'sign('], ['fact combi perm tetrate', 'combi(tier, 2)', 'combi('],
  ],
  [
    ['random()', '1 + floor(random() * 3)', 'random()'], ['noise(scale)', 'noise(8) > 0.6', 'noise('],
    ['chance(x)', 'chance(0.1 + tier * 0.05) ? 1 : 0', 'chance('], ['random_seed', 'random_seed % 2'], ['world_seed', 'world_seed % 3'],
  ],
  [
    [null, '1 + floor(count_blocks(2, "minecraft:water") / 4)', 'count_blocks('],
    ['can_see_sky(ID…)', 'can_see_sky("minecraft:glass")', 'can_see_sky('], ['can_see_void(ID…)', 'can_see_void()', 'can_see_void('],
  ],
  [
    [null, "var('heat') > 80", "var('"], [null, "var('heat') += 10"], [null, "nbt('customData.heat') < 500", "nbt('"],
    [null, "nbt('S', 'stored_power') > 0"], [null, "has_nbt('heat') && nbt('heat') <= 100", "has_nbt('"],
  ],
  [
    ['3b', "nbt('flag') = 1b"], ['3s', "nbt('lvl') = 3s"], ['3i', "nbt('uses') = 3i"],
    ['3L', "nbt('t') = 100L"], ['3.0f', "nbt('r') = 0.5f"], ['3.0d', "nbt('r') = 0.5d"],
  ],
  [
    ['cell_x cell_y cell_z', 'cell_y > 2', 'cell_y'],
  ],
  // forEach is not an expression: these are the recipe's forEach keys, so a click copies the example instead of inserting it (ins === false).
  [
    ['{m}', '"inputs": [ { "ore": "ingot{m}" } ]', false],
    ['"ingot*"', '"forEach": { "m": "ingot*" }', false],
    ['{ "material": "ingot*" }', '"forEach": { "m": { "material": "ingot*" } }', false],
    ['["Iron", "Gold"]', '"forEach": { "m": ["Iron", "Gold"], "t": [1, 2] }', false],
    ['except', '"except": ["Iron"]', false],
    ['overrides', '"overrides": [ { "for": ["Gold", "Platinum"], "duration": 400 } ]', false],
    [null, 'press_plate_Gold', false],
    ['abstract + parent', '{ "registryName": "base", "abstract": true, "forEach": { … } }', false],
  ],
];
const DICT = DICT_SPEC.map((rows, gi) => {
  const g = L.dict[gi];
  const entry = { cat: g.cat, items: rows.map(([n, ex, ins], ii) => { const it = g.items[ii]; return [n ?? it.name, it.desc, ex, ins]; }) };
  if (g.note) entry.note = g.note;
  return entry;
});
for (const g of DICT) for (const [n, d] of g.items) if (typeof n === 'string' && /^[a-z_]\w*$/.test(n)) VAR_DESC[n] = VAR_DESC[n] || d;

// What each expression field means, shown at the top of the dictionary while the field has focus.
const FIELD_EX = {
  duration: ['max(20, floor(200 / (1.0 + tier * 0.2)))', '200 - tier * 20'],
  amountIn: ['tier * 10 + 5', 'energy_p < 0.2 ? 2 : 1'],
  amountOut: ['tier + 1', 'chance(0.1 + tier * 0.05) ? 1 : 0', 'min(100, floor(sqrt(recipe_count) * 5))', 'moon_phase == 0 ? 2 : 1'],
  blockIn: ['1', 'tier'],
  blockOut: ['1', 'tier'],
  structIn: ['1', 'tier'],
  structOut: ['1', 'tier'],
  redstoneIn: ['8', 'tier * 3'],
  redstoneOut: ['15', 'tier * 4'],
  energy: ['100 * energy_multi', '100 * speed_multi', '100 / speed_multi', '100 * tier ^ 2'],
  chance: ['0.1 + tier * 0.05', 'is_raining ? 0.5 : 0.1'],
  cond: ['is_night == 1', 'day % 28 == 0', "has_nbt('heat') && nbt('heat') <= 100", "var('heat') < 100", 'energy > 1000'],
  speed: ['1 + tier * 0.25', "1 + var('heat') / 100", 'tier'],
  energyMul: ['1 + tier * 0.5'],
  batch: ['clamp(floor(energy / 10000), 1, 8)', 'tier'],
  signal: ['is_running * 15', 'floor(energy_p * 15)', "var('heat') > 80 ? 15 : 0", 'is_waiting * 15'],
  action: ["var('heat') += 10", "var('heat') = max(0, var('heat') - 1)", "var('stage') = (var('stage') % 4) + 1"],
  nbt: ["nbt('display.Name') = 'Ticket'", "nbt('uses') = 3i", "nbt('stage') += 1"],
  nbtItemIn: ["nbt('uses') < 3", "!has_nbt('owner')", "nbt('uses') += 1"],
  nbtBlockIn: ["nbt('energy') >= 1000", "!has_nbt('owner')", "nbt('energy') -= 1000"],
  nbtBlockOut: ["nbt('energy') = 1000", "nbt('energy') += 1000", "nbt('energy') = nbt('C', 'energy')"],
};
const FIELD_INFO = Object.fromEntries(Object.entries(FIELD_EX).map(([k, ex]) => [k, { ...L.fieldInfo[k], ex }]));

// The "how-to" tab. apply(obj, file) edits the selected recipe or structure; null = example only.
const firstOut = r => (r.outputs || []).find(o => ['item', 'fluid', 'gas', 'ore'].includes(ioType(o))) || ((r.outputs = r.outputs || []).push({ item: '', amount: 1 }), r.outputs.at(-1));
const baseNum = (v, d) => (typeof v === 'number' ? v : d);
const energyIn = r => (r.inputs || []).find(o => ioType(o) === 'energy') || ((r.inputs = r.inputs || []).push({ energy: 100, perTick: true }), r.inputs.at(-1));
const pushTo = (o, k, v) => { if (o[k] != null && !Array.isArray(o[k])) o[k] = [o[k]]; (o[k] = o[k] || []).push(v); };
const C = L.cookbookCats;
const { amount: C_AMOUNT, time: C_TIME, cond: C_COND, chance: C_CHANCE, input: C_INPUT, block: C_BLOCK, var: C_VAR, speed: C_SPEED, fe: C_FE, rs: C_RS, ext: C_EXT } = C;
const COOKBOOK_SPEC = [
  { cat: C.amount, kind: 'recipe', json: '"amount": "tier * 2"', apply: r => { const o = firstOut(r); o.amount = `tier * ${baseNum(o.amount, 1)}`; } },
  { cat: C.amount, kind: 'recipe', json: '"amount": "min(8, 1 + floor(sqrt(recipe_count) / 4))"', apply: r => { const o = firstOut(r); const n = baseNum(o.amount, 1); o.amount = `min(${n * 8}, ${n} + floor(sqrt(recipe_count) / 4))`; } },
  { cat: C.amount, kind: 'recipe', json: '"amount": "floor(1000 * (1.0 + energy_p * 0.5))"', apply: r => { const o = firstOut(r); o.amount = `floor(${baseNum(o.amount, 1)} * (1.0 + energy_p * 0.5))`; } },
  { cat: C.amount, kind: 'recipe', json: '"amount": "1 + floor(count_blocks(2, \\"minecraft:water\\") / 4)"', apply: r => { const o = firstOut(r); o.amount = `${baseNum(o.amount, 1)} + floor(count_blocks(2, "minecraft:water") / 4)`; } },
  { cat: C.amount, kind: 'recipe', json: '"amount": "moon_phase == 0 ? 2 : 1"', apply: r => { const o = firstOut(r); const n = baseNum(o.amount, 1); o.amount = `moon_phase == 0 ? ${n * 2} : ${n}`; } },
  { cat: C.time, kind: 'recipe', json: '"duration": "max(20, floor(200 / (1.0 + tier * 0.2)))"', apply: r => { r.duration = `max(20, floor(${baseNum(r.duration, 200)} / (1.0 + tier * 0.2)))`; } },
  { cat: C.time, kind: 'recipe', json: '{ "energy": "100 * speed_multi", "perTick": true }', apply: r => { const o = energyIn(r); o.energy = `${baseNum(o.energy, 100)} * speed_multi`; } },
  { cat: C.time, kind: 'recipe', json: '{ "energy": "100 * energy_multi", "perTick": true }', apply: r => { const o = energyIn(r); o.energy = `${baseNum(o.energy, 100)} * energy_multi`; } },
  { cat: C.cond, kind: 'recipe', json: '{ "expression": "is_night == 1" }', apply: r => pushTo(r, 'conditions', { expression: 'is_night == 1' }) },
  { cat: C.cond, kind: 'recipe', json: '{ "weather": "rain" }', apply: r => pushTo(r, 'conditions', { weather: 'rain' }) },
  { cat: C.cond, kind: 'recipe', json: '{ "dimension": -1 }', apply: r => pushTo(r, 'conditions', { dimension: -1 }) },
  { cat: C.cond, kind: 'recipe', json: '{ "expression": "can_see_sky == 1" }', apply: r => pushTo(r, 'conditions', { expression: 'can_see_sky == 1' }) },
  { cat: C.cond, kind: 'recipe', json: '{ "or": [ { "weather": "rain" }, { "weather": "thunder" } ] }', apply: r => pushTo(r, 'conditions', { or: [{ weather: 'rain' }, { weather: 'thunder' }] }) },
  { cat: C.cond, kind: 'recipe', json: '"tiers": { "casing": 2 }', apply: (r, f) => { const c = componentsForGroup(recipeGroupOf(f, r))[0]; if (!c) throw new Error(t('cookNoComponent')); (r.tiers = r.tiers || {})[c] = 2; } },
  { cat: C.chance, kind: 'recipe', json: '{ "bonus": { "chance": 0.1, "outputs": [ … ] } }', apply: r => pushTo(r, 'decorators', { bonus: { chance: 0.1, outputs: [{ item: '', amount: 1 }] } }) },
  { cat: C.chance, kind: 'recipe', json: '{ "chance": 0.8 }', apply: r => pushTo(r, 'decorators', { chance: 0.8 }) },
  { cat: C.chance, kind: 'recipe', json: '{ "type": "weighted_random", "outputs": [ { "weight": 70, … }, { "weight": 30, … } ] }', apply: r => pushTo(r, 'decorators', { type: 'weighted_random', outputs: [{ weight: 70, item: '', amount: 1 }, { weight: 30, item: '', amount: 1 }] }) },
  { cat: C.chance, kind: 'recipe', json: '"chance": "0.1 + tier * 0.05"', apply: r => pushTo(r, 'decorators', { bonus: { chance: '0.1 + tier * 0.05', outputs: [{ item: '', amount: 1 }] } }) },
  { cat: C.input, kind: 'recipe', json: '{ "item": "…", "consume": false }', apply: r => { const o = (r.inputs || []).find(x => ioType(x) === 'item'); if (!o) throw new Error(t('cookNoItemInput')); o.consume = false; } },
  { cat: C.input, kind: 'recipe', json: '{ "item": "minecraft:paper", "nbtMatch": "exact", "nbt": [ "nbt(\'display.Name\') = \'Ticket\'" ] }', apply: r => pushTo(r, 'inputs', { item: 'minecraft:paper', nbtMatch: 'exact', nbt: ["nbt('display.Name') = 'Ticket'"], consume: false }) },
  { cat: C.block, kind: 'recipe', json: '{ "symbol": "D", "block": "minecraft:stone" }', apply: (r, f) => { const c = symbolsForGroup(recipeGroupOf(f, r)).find(x => x !== 'Q' && x !== '_'); if (!c) throw new Error(t('cookNoSymbol')); pushTo(r, 'outputs', { symbol: c, block: 'minecraft:stone', optional: true }); } },
  { cat: C.var, kind: 'recipe', json: '"onStart": "var(\'heat\') += 10"', apply: r => pushTo(r, 'onStart', "var('heat') += 10") },
  { cat: C.fe, kind: 'recipe', json: '"forEach": { "m": { "material": "ingot*" } },\n"inputs": [ { "ore": "ingot{m}" } ],\n"outputs": [ { "ore": "plate{m}" } ]', apply: r => { if (mergedRecipe(r).forEach) throw new Error(t('feAlready')); r.forEach = { m: { material: 'ingot*' } }; } },
  { cat: C.fe, kind: 'recipe', json: '"forEach": { "m": ["Iron", "Gold"], "t": [1, 2] }', apply: r => { if (mergedRecipe(r).forEach) throw new Error(t('feAlready')); r.forEach = { m: ['Iron', 'Gold'] }; } },
  { cat: C.fe, kind: 'recipe', json: '"except": ["Iron"]', apply: r => { if (!mergedRecipe(r).forEach) throw new Error(t('feNeed')); r.except = [...(Array.isArray(r.except) ? r.except : []), 'Iron']; } },
  { cat: C.fe, kind: 'recipe', json: '"overrides": [ { "for": ["Gold", "Platinum"], "duration": 400 } ]', apply: r => { if (!mergedRecipe(r).forEach) throw new Error(t('feNeed')); pushTo(r, 'overrides', { for: ['Gold'], duration: 400 }); } },
  { cat: C.fe, kind: 'recipe', json: '{ "registryName": "base", "abstract": true, "forEach": { … } }', apply: null },
  { cat: C.speed, kind: 'structure', json: '"speedMultiplier": "1 + tier * 0.25"', apply: s => { s.speedMultiplier = '1 + tier * 0.25'; } },
  { cat: C.speed, kind: 'structure', json: '"batchMax": "clamp(floor(energy / 10000), 1, 8)"', apply: s => { s.batchMax = 'clamp(floor(energy / 10000), 1, 8)'; } },
  { cat: C.speed, kind: 'structure', json: '"G": { "component": "glass", "tiers": { "minecraft:glass": 1, "minecraft:stained_glass:1": 2 } }', apply: null },
  { cat: C.var, kind: 'structure', json: '"variables": { "heat": 0 },\n"periodic": [ { "interval": 20, "actions": [ "var(\'heat\') = max(0, var(\'heat\') - 1)" ] } ]', apply: s => { (s.variables = s.variables || {}).heat = s.variables.heat ?? 0; (s.periodic = s.periodic || []).push({ interval: 20, actions: ["var('heat') = max(0, var('heat') - 1)"] }); } },
  { cat: C.var, kind: 'structure', json: '"conditions": [ { "expression": "var(\'heat\') < 100" } ]', apply: s => pushTo(s, 'conditions', { expression: "var('heat') < 100" }) },
  { cat: C.rs, kind: 'structure', json: '"redstoneOutputs": [ { "signal": "is_running * 15" } ]', apply: s => (s.redstoneOutputs = s.redstoneOutputs || []).push({ signal: 'is_running * 15' }) },
  { cat: C.rs, kind: 'structure', json: '{ "signal": "var(\'heat\') > 80 ? 15 : 0", "color": "red" }', apply: s => (s.redstoneOutputs = s.redstoneOutputs || []).unshift({ signal: "var('heat') > 80 ? 15 : 0", color: 'red' }) },
  { cat: C.rs, kind: 'structure', json: '{ "signal": "floor(energy_p * 15)" }', apply: s => (s.redstoneOutputs = s.redstoneOutputs || []).push({ signal: 'floor(energy_p * 15)' }) },
  { cat: C.ext, kind: 'structure', json: '"externalPorts": ["I"], "inputOnly": ["I"]', apply: null },
];
const COOKBOOK = COOKBOOK_SPEC.map((c, i) => ({ ...c, ...L.cookbook[i] }));
const CANNOT = L.cannot.map(c => [c.t, c.d]);

const completions = () => [...[...VARS].map(w => ({ w, d: tx(VAR_DESC[w]) })), ...[...FUNCS].map(w => ({ w: w + '(', d: t('function') }))]
  .sort((a, b) => a.w.localeCompare(b.w));

const BUILTIN_ITEMS = ['minecraft:cobblestone', 'minecraft:stone', 'minecraft:gravel', 'minecraft:sand', 'minecraft:glass', 'minecraft:iron_ore',
  'minecraft:gold_ore', 'minecraft:coal', 'minecraft:iron_ingot', 'minecraft:gold_ingot', 'minecraft:diamond', 'minecraft:redstone',
  'minecraft:flint', 'minecraft:furnace', 'minecraft:obsidian', 'minecraft:netherrack', 'minecraft:paper', 'minecraft:lava', 'minecraft:water',
  ...[0, 1, 2, 3, 4, 5].map(m => 'diymultiblock:casing_plain:' + m), 'diymultiblock:casing_plain:*', 'diymultiblock:casing_reinforced:0', 'diymultiblock:casing_vented:0',
  'diymultiblock:casing_circuitry:0', 'diymultiblock:casing_heatproof:0', 'diymultiblock:casing_rune:0', 'diymultiblock:item_input:*', 'diymultiblock:item_output:*', 'diymultiblock:energy_input:*',
  'diymultiblock:fluid_input:*', 'diymultiblock:fluid_output:*', ...[1, 2, 4, 6, 8, 16].flatMap(n => ['fluid', 'gas'].flatMap(k => [`diymultiblock:${k}_input_x${n}:*`, `diymultiblock:${k}_output_x${n}:*`])),
  'diymultiblock:redstone_output:*', 'diymultiblock:dust:26', 'diymultiblock:plate', 'diymultiblock:gear', 'diymultiblock:ingot'];
