// ---------------------------------------------------------------- load errors (dump/load_errors.json, written by the game after each load)
// Entry: { file, kind, object?: structure name | recipe index | registryName, key?: "inputs[0].item", message }
function loadErrorTarget(e) {
  const fi = S.files.findIndex(f => f.path === e.file);
  if (fi < 0) return null;
  const f = S.files[fi], list = f.kind === 'recipe' ? f.data.recipes : f.data;
  let i = typeof e.object === 'number' ? e.object : list.findIndex(o => o && (o.name === e.object || o.registryName === e.object));
  if (!(i >= 0 && i < list.length)) i = 0;
  return { fi, i };
}
function loadErrorIssues() {
  return (S.loadErrors || []).map(e => {
    const at = loadErrorTarget(e);
    const where = e.file + (e.object != null ? ' › ' + (typeof e.object === 'number' ? '#' + (e.object + 1) : e.object) : '');
    return {
      lv: 'err', msg: t('loadErr', where, e.key ? ' ' + e.key : '', e.message), node: loadErrNode(t('loadErr', where, e.key ? ' ' + e.key : '', ''), e.message),
      fi: at ? at.fi : null, i: at ? at.i : 0
    };
  });
}
// The game's message in a monospace block: parse errors point at the column with ^ on the next line.
function loadErrNode(head, message) { return [head, h('pre', { class: 'lemsg' }, String(message ?? ''))]; }
function loadErrorsHere() {
  if (!S.sel) return [];
  return (S.loadErrors || []).filter(e => { const at = loadErrorTarget(e); return at && at.fi === S.sel.fi && at.i === S.sel.i; });
}
// Which card a key belongs to; inputs[2] and outputs[0] also pick the card's nth row.
const KEY_SECTION = {
  layers: 'shape', mappings: 'mappings', requirements: 'requirements', externalPorts: 'ports', inputOnly: 'ports', outputOnly: 'ports', bothOnly: 'ports',
  variables: 'variables', periodic: 'variables', redstoneOutputs: 'variables', conditions: 'conditions', inputs: 'inputs', outputs: 'outputs',
  decorators: 'decorators', tiers: 'tiers', tierStructures: 'tierStructures', onStart: 'varAssign', onComplete: 'varAssign'
};
function markLoadErrors() {
  document.querySelectorAll('#editor .loaderr').forEach(el => el.classList.remove('loaderr'));
  for (const e of loadErrorsHere()) {
    const m = /^([A-Za-z_]+)(?:\[(\d+)\])?/.exec(e.key || '');
    const sec = document.querySelector(`#editor [data-sec="${m ? KEY_SECTION[m[1]] || 'basics' : 'basics'}"]`);
    if (!sec) continue;
    const row = m && m[2] != null ? sec.querySelectorAll(':scope > div > .ioc')[+m[2]] : null;
    (row || sec).classList.add('loaderr'); openAdvAround(sec);
  }
}
// After a save the game reloads by itself (when auto-reload is on) and rewrites load_errors.json; pick it up for a while.
async function watchLoadErrors(since) {
  if (!S.root) return;
  clearTimeout(watchLoadErrors.t);
  const tries = (watchLoadErrors.n = 15);
  const step = async () => {
    try {
      const fh = await (await S.root.getDirectoryHandle('dump')).getFileHandle('load_errors.json');
      const file = await fh.getFile();
      if (file.lastModified > since) {
        loadDump('load_errors.json', JSON.parse(await file.text()));
        renderTree(); renderProblems(); toast(t('gameRead', S.loadErrors.length));
        return;
      }
    } catch { /* not there yet */ }
    if (--watchLoadErrors.n > 0) watchLoadErrors.t = setTimeout(step, 1000);
  };
  watchLoadErrors.n = tries; step();
}

