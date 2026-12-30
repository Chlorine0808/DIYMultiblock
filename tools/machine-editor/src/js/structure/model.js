// ---------------------------------------------------------------- structure helpers
function getRows(layer) { return Array.isArray(layer) ? layer : (layer && layer.rows) || []; }
// A set ({ name, repeat, layers }) is flattened on load: each member gets set: <name> and the first one holds the
// set's repeat. Saving nests the run of members again, so the file reads as the Mod expects.
let SET_SEQ = 0;
function flattenSets(st) {
  if (!st || !Array.isArray(st.layers) || !st.layers.some(l => l && !Array.isArray(l) && Array.isArray(l.layers))) return st;
  const out = [];
  const take = (l, key, outer) => {
    const members = l.layers.filter(m => m && typeof m === 'object');
    const start = out.length;
    for (const m of members) {
      if (!Array.isArray(m) && Array.isArray(m.layers)) { take(m, key, true); continue; }
      out.push({ ...(Array.isArray(m) ? { rows: m } : m), set: key });
    }
    if (out.length === start) out.push({ rows: [], set: key });
    if (outer) out[start].setNested = true;
    return start;
  };
  for (const l of st.layers) {
    if (!l || Array.isArray(l) || !Array.isArray(l.layers)) { out.push(l); continue; }
    const key = l.name || '\u0000' + (++SET_SEQ);
    const start = take(l, key, false);
    if (l.repeat) out[start].repeat = l.repeat; else delete out[start].repeat;
  }
  st.layers = out;
  return st;
}
function nestSets(st) {
  if (!st || !Array.isArray(st.layers) || !st.layers.some(l => l && !Array.isArray(l) && l.set != null)) return st;
  const layers = []; let open = null, key = null;
  for (const l of st.layers) {
    if (!l || Array.isArray(l) || l.set == null) { open = null; key = null; layers.push(l); continue; }
    const { set, repeat, setNested, ...member } = l;
    if (!open || set !== key) {
      open = { ...(set.startsWith('\u0000') ? {} : { name: set }), ...(repeat ? { repeat } : {}), layers: [] };
      key = set; layers.push(open);
    } else if (repeat) member.repeat = repeat;
    if (getRows(member).length || member.name) open.layers.push(member);
  }
  return { ...st, layers };
}
function setLabel(set, li) { return set && !set.startsWith('\u0000') ? set : 'layer ' + li; }
// The repeats as the game reads them, in layer order: a layer with repeat, or a set whose first layer holds the repeat.
function slicesOf(st) {
  const L = st.layers || [], out = [];
  for (let i = 0; i < L.length; i++) {
    const l = L[i];
    if (!l || Array.isArray(l)) continue;
    if (l.set != null) {
      let end = i + 1;
      while (end < L.length && L[end] && L[end].set === l.set) end++;
      if (l.repeat) { const min = l.repeat.min ?? 1; out.push({ name: setLabel(l.set, i), li: i, to: end, min, max: l.repeat.max ?? min, set: true }); }
      i = end - 1;
    } else if (l.repeat) {
      const min = l.repeat.min ?? 1;
      out.push({ name: l.name || 'layer ' + i, li: i, to: i + 1, min, max: l.repeat.max ?? min });
    }
  }
  return out;
}
// How many times the 3D view and the materials stand a repeat: "Times shown in 3D", kept within min to max.
function sliceViewCount(rep) { const v = (S.sliceViews || {})[rep.name]; return Math.min(Math.max(v ?? rep.min, rep.min), rep.max); }
// The layers with each repeat standing its view count (or the given counts); each entry keeps the index of the layer it came from.
function expandedLayers(st, counts) {
  const L = st.layers || [], reps = slicesOf(st), out = [];
  for (let i = 0; i < L.length;) {
    const k = reps.findIndex(r => r.li === i);
    if (k < 0) { out.push({ rows: getRows(L[i]), li: i }); i++; continue; }
    const r = reps[k], times = Math.max(0, counts ? counts[k] ?? r.min : sliceViewCount(r));
    for (let t = 0; t < times; t++) for (let j = r.li; j < r.to; j++) out.push({ rows: getRows(L[j]), li: j });
    i = r.to;
  }
  return out;
}
// What the game refuses about the repeats, as [layer index, message key, argument].
function repeatRangeOk(min, max) { return min >= 0 && max >= min && max >= 1; }
function repeatProblems(st) {
  const out = [], names = new Set(), L = st.layers || [];
  const range = (li, r) => { const min = r.min ?? 1, max = r.max ?? min; if (!repeatRangeOk(min, max)) out.push([li, 'pRepeatRange']); };
  const named = (li, name) => { if (names.has(name)) out.push([li, 'pRepeatName', name]); names.add(name); };
  for (let i = 0; i < L.length; i++) {
    const l = L[i];
    if (!l || Array.isArray(l)) continue;
    if (l.set != null) {
      let end = i + 1;
      while (end < L.length && L[end] && L[end].set === l.set) end++;
      const name = setLabel(l.set, i);
      if (l.setNested) out.push([i, 'pSetNested', name]);
      if (!l.repeat) out.push([i, 'pSetNoRepeat', name]); else { range(i, l.repeat); named(i, name); }
      for (let j = i; j < end; j++) {
        if (j > i && L[j].repeat) out.push([j, 'pSetInnerRepeat', name]);
        if (getRows(L[j]).some(r => r.includes('Q'))) out.push([j, 'pSetQ', name]);
      }
      i = end - 1;
    } else if (l.repeat) {
      range(i, l.repeat);
      if (getRows(l).some(r => r.includes('Q'))) out.push([i, 'pRepeatQ']);
      named(i, l.name || 'layer ' + i);
    }
  }
  return out;
}
// Warnings the game writes for repeats that load: too many combinations, or two combinations with one shape.
function repeatNotes(st) {
  const reps = slicesOf(st);
  if (!reps.length || repeatProblems(st).length) return [];
  const n = reps.reduce((a, r) => a * (r.max - r.min + 1), 1);
  if (n > 1024) return [['pRepeatMany', n]];
  // One repeat gives each count a height of its own, so only two or more can read alike.
  if (reps.length < 2) return [];
  const seen = new Map(), counts = reps.map(r => r.max);
  for (; ;) {
    const key = JSON.stringify(expandedLayers(st, counts).map(l => l.rows));
    const label = reps.map((r, k) => `${r.name} ×${counts[k]}`).join(', ');
    if (seen.has(key)) return [['pRepeatSame', seen.get(key), label]];
    seen.set(key, label);
    let k = reps.length - 1;
    while (k >= 0 && counts[k] === reps[k].min) { counts[k] = reps[k].max; k--; }
    if (k < 0) return [];
    counts[k]--;
  }
}
function setRows(st, li, rows) { const l = st.layers[li]; if (Array.isArray(l)) st.layers[li] = rows; else l.rows = rows; }
function dims(st) {
  let W = 0, D = 0;
  for (const l of st.layers || []) { const r = getRows(l); D = Math.max(D, r.length); for (const row of r) W = Math.max(W, row.length); }
  return [W, D];
}
function allStructures() { return S.files.filter(f => f.kind === 'structure').flatMap(f => f.data); }
function defaultMappings() { const d = allStructures().find(s => s.name === 'default'); return (d && d.mappings) || {}; }
// A structure another one names in tierStructures. It is matched around that machine's controller,
// so it needs no Q of its own and runs no recipes.
function isSideStructure(st) { return !!st.name && allStructures().some(x => (x.tierStructures || []).some(ts => ts.name === st.name)); }
function groupsOf(st) { const g = st.recipeGroup; return g == null ? [] : Array.isArray(g) ? g : [g]; }
// The game's controller and recipe loader both fall back to "default" when no group is written.
const DEFAULT_GROUP = 'default';
function machineGroupsOf(st) { return groupsOf(st).length ? groupsOf(st) : [DEFAULT_GROUP]; }
// A recipe's own group wins over its file's header group, as the Mod reads it.
function recipeGroupOf(f, r) { return (r && (r.group ?? r.machine)) ?? fileGroupOf(f); }
function fileGroupOf(f) { return f.data.group || DEFAULT_GROUP; }
function recipesOfGroups(groups) { return S.files.filter(f => f.kind === 'recipe').flatMap(f => f.data.recipes.filter(r => groups.includes(recipeGroupOf(f, r))).map(r => [f, r])); }
function structuresForGroup(group) { return allStructures().filter(s => s.name !== 'default' && !isSideStructure(s) && machineGroupsOf(s).includes(group)); }
function symbolsForGroup(group) {
  const set = new Set(['Q', '_']);
  for (const st of structuresForGroup(group)) { for (const l of st.layers || []) for (const r of getRows(l)) for (const c of r) if (c !== ' ') set.add(c); }
  return [...set];
}
function componentsForGroup(group) {
  const set = new Set();
  for (const st of structuresForGroup(group)) {
    for (const m of Object.values(st.mappings || {})) if (m && m.component) set.add(m.component);
    for (const ts of st.tierStructures || []) set.add(ts.component || 'structure');
  }
  return [...set];
}
