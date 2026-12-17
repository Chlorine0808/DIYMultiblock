// ---------------------------------------------------------------- undo and redo
// History from the Pharmakeia map editor: undo and redo over snapshots, keeping the newest limit steps.
class History {
  constructor(limit = 500) { this.limit = limit; this.past = []; this.future = []; }
  record(snapshot) { this.past.push(snapshot); if (this.past.length > this.limit) this.past.shift(); this.future = []; }
  undo(current) { if (this.past.length === 0) return null; this.future.push(current); return this.past.pop(); }
  redo(current) { if (this.future.length === 0) return null; this.past.push(current); return this.future.pop(); }
}
// A snapshot is { path -> file JSON } for every file. Edits within a quiet gap of 600 ms make one step,
// so typing a word is undone at once. Unchanged files share their string with the previous snapshot.
const HIST = { history: new History(200), current: new Map(), timer: 0 };
function fileSnap(f) { return JSON.stringify({ kind: f.kind, data: f.data, single: f.single, form: f.form, wrapper: f.wrapper, captured: f.captured, memos: collectNbtMemos(f) }); }
function takeSnapshot() {
  const m = new Map();
  for (const f of S.files) { const snap = fileSnap(f); const old = HIST.current.get(f.path); m.set(f.path, old === snap ? old : snap); }
  return m;
}
function sameSnapshot(a, b) { if (a.size !== b.size) return false; for (const [k, v] of a) if (b.get(k) !== v) return false; return true; }
function resetHistory() { S.removed = new Map(); clearTimeout(HIST.timer); HIST.history = new History(200); HIST.current = takeSnapshot(); }
function flushStep() {
  clearTimeout(HIST.timer); HIST.timer = 0;
  const now = takeSnapshot();
  if (!sameSnapshot(now, HIST.current)) { HIST.history.record(HIST.current); HIST.current = now; }
}
function scheduleStep() { clearTimeout(HIST.timer); HIST.timer = setTimeout(flushStep, 600); }
// The objects of a file snapshot, as JSON strings, to find the one a step changed.
function snapObjects(snap) { if (!snap) return []; const v = JSON.parse(snap); return (v.kind === 'recipe' ? v.data.recipes : v.data).map(o => JSON.stringify(o)); }
// Where undo or redo should look: the open object when the step changed it, else the first object the step changed.
function stepTarget(before, after, keepPath, keepI) {
  const firstDiff = path => { const a = snapObjects(before.get(path)), b = snapObjects(after.get(path)); for (let k = 0; k < Math.max(a.length, b.length); k++) if (a[k] !== b[k]) return Math.min(k, b.length - 1); return -1; };
  const changed = [...after.keys()].filter(p => after.get(p) !== before.get(p));
  if (keepPath && changed.includes(keepPath)) {
    const a = snapObjects(before.get(keepPath)), b = snapObjects(after.get(keepPath));
    if (a[keepI] !== b[keepI] || a.length !== b.length) return { path: keepPath, i: keepI };
    const k = firstDiff(keepPath);
    return { path: keepPath, i: k >= 0 ? k : keepI };
  }
  const path = changed.find(p => snapObjects(after.get(p)).length);
  return path ? { path, i: Math.max(0, firstDiff(path)) } : { path: keepPath, i: keepI };
}
function applySnapshot(m) {
  const target = stepTarget(HIST.current, m, curFile() && curFile().path, S.sel && S.sel.i);
  const keepPath = target.path, keepI = target.i;
  if (keepPath !== (curFile() && curFile().path) || keepI !== (S.sel && S.sel.i)) S.layer = 0;
  const old = new Map(S.files.map(f => [f.path, f]));
  S.files = [...m].map(([path, snap]) => {
    const gone = !old.has(path) && S.removed.get(path);
    const v = JSON.parse(snap), f = old.get(path) || { path, orig: gone ? gone.orig : null, handle: gone ? gone.handle : undefined };
    Object.assign(f, { kind: v.kind, data: v.data, single: v.single, form: v.form, wrapper: v.wrapper, captured: v.captured });
    restoreNbtMemos(f, v.memos);
    f.dirty = fileText(f) !== f.orig;
    return f;
  });
  const fi = S.files.findIndex(f => f.path === keepPath);
  S.sel = fi >= 0 ? { fi, i: Math.max(0, Math.min(keepI, (S.files[fi].kind === 'recipe' ? S.files[fi].data.recipes : S.files[fi].data).length - 1)) } : null;
  if (S.sel && !curObj()) S.sel = null;
  HIST.current = m;
  renderAll();
}
function undo() { flushStep(); const m = HIST.history.undo(HIST.current); if (m) applySnapshot(m); else toast(t('nothingToUndo')); }
function redo() { flushStep(); const m = HIST.history.redo(HIST.current); if (m) applySnapshot(m); else toast(t('nothingToRedo')); }

// ---------------------------------------------------------------- diff before saving
// Line diff by longest common subsequence after trimming the common head and tail. [{ op: ' ' | '+' | '-', text }]
function lineDiff(a, b) {
  const A = a.split('\n'), B = b.split('\n');
  let p = 0; while (p < A.length && p < B.length && A[p] === B[p]) p++;
  let q = 0; while (q < A.length - p && q < B.length - p && A[A.length - 1 - q] === B[B.length - 1 - q]) q++;
  const a2 = A.slice(p, A.length - q), b2 = B.slice(p, B.length - q), n = a2.length, m = b2.length;
  const L = Array.from({ length: n + 1 }, () => new Uint32Array(m + 1));
  for (let i = n - 1; i >= 0; i--) for (let j = m - 1; j >= 0; j--) L[i][j] = a2[i] === b2[j] ? L[i + 1][j + 1] + 1 : Math.max(L[i + 1][j], L[i][j + 1]);
  const out = A.slice(0, p).map(text => ({ op: ' ', text }));
  let i = 0, j = 0;
  while (i < n || j < m) {
    if (i < n && j < m && a2[i] === b2[j]) { out.push({ op: ' ', text: a2[i] }); i++; j++; }
    else if (i < n && (j === m || L[i + 1][j] >= L[i][j + 1])) out.push({ op: '-', text: a2[i++] });
    else out.push({ op: '+', text: b2[j++] });
  }
  return out.concat(A.slice(A.length - q).map(text => ({ op: ' ', text })));
}
// Keeps ctx unchanged lines around each change; null marks skipped lines.
function diffHunks(ops, ctx = 2) {
  const keep = ops.map(o => o.op !== ' ');
  const near = ops.map((_, k) => keep.slice(Math.max(0, k - ctx), k + ctx + 1).some(Boolean));
  const out = [];
  ops.forEach((o, k) => { if (near[k]) out.push(o); else if (out.length && out.at(-1) !== null) out.push(null); });
  if (out.at(-1) === null) out.pop();
  return out;
}
// Shows what each file will become and resolves true when the user goes ahead.
function confirmSave(files, zip, gone = []) {
  return new Promise(resolve => {
    const close = ok => { modal.remove(); resolve(ok); };
    const rows = files.map(f => {
      const text = fileText(f), isNew = f.orig == null;
      const ops = isNew ? text.split('\n').map(l => ({ op: '+', text: l })) : lineDiff(f.orig, text);
      const add = ops.filter(o => o.op === '+').length, del = ops.filter(o => o.op === '-').length;
      const moved = f.movedIn;
      return h('details', { open: files.length <= 3 },
        h('summary', null, h('b', null, f.path), ' ', h('span', { class: 'badge' }, isNew ? t('diffNew') : t('diffChanged')),
          ' ', h('span', { class: 'st ok' }, '+' + add), ' ', h('span', { class: 'st err' }, '−' + del),
          !isNew && !add && !del ? h('span', { class: 'badge cap', style: 'margin-left:6px' }, t(f.raw !== text ? 'diffSame' : 'diffNoChange')) : null,
          !isNew && (add || del) && f.raw != null && f.raw !== f.orig ? h('span', { class: 'badge', style: 'margin-left:6px', title: t('diffFormatTip') }, t('diffFormat')) : null,
          moved ? h('span', { class: 'badge cap', style: 'margin-left:6px' }, t('diffMoved')) : null),
        h('div', { class: 'diff' }, (isNew ? ops.slice(0, 60) : diffHunks(ops)).map(o => o === null ? h('div', { class: 'gap' }, '…')
          : h('div', { class: o.op === '+' ? 'add' : o.op === '-' ? 'del' : '' }, o.op + ' ' + o.text))));
    });
    const modal = h('div', { class: 'modal', onclick: e => { if (e.target === modal) close(false); } },
      h('div', { class: 'box' }, h('h2', null, t(zip ? 'diffZipTitle' : 'diffTitle', files.length + gone.length)),
        h('div', { class: 'body' }, rows, gone.map(p => h('div', null, h('b', null, p), ' ', h('span', { class: 'badge', style: 'background:var(--err);color:#fff' }, t('diffDeleted'))))),
        h('div', { class: 'foot' }, h('button', { onclick: () => close(false) }, t('cancel')),
          h('button', { class: 'pri', onclick: () => close(true) }, t(zip ? 'doZip' : 'doSave')))));
    document.body.append(modal);
    modal.querySelector('.foot .pri').focus();
  });
}
