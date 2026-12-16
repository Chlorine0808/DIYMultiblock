// ----- folder memory (as in the Pharmakeia map editor): the picked handle is kept in IndexedDB.
// The memory is a convenience; when it fails the user picks the folder again, so nothing here throws.
function folderStore(mode, action) {
  return new Promise((resolve, reject) => {
    const open = indexedDB.open('dmb-machine-editor', 1);
    open.onupgradeneeded = () => open.result.createObjectStore('folders');
    open.onerror = () => reject(open.error);
    open.onsuccess = () => {
      const db = open.result, tr = db.transaction('folders', mode), req = action(tr.objectStore('folders'));
      tr.oncomplete = () => { db.close(); resolve(req.result); };
      tr.onerror = () => { db.close(); reject(tr.error); };
    };
  });
}
async function recallFolder() { try { return window.indexedDB ? (await folderStore('readonly', st => st.get('config'))) ?? null : null; } catch { return null; } }
async function rememberFolder(handle) { try { if (window.indexedDB) await folderStore('readwrite', st => st.put(handle, 'config')); } catch { /* picked again next time */ } }
// At start, opens the remembered folder when the browser still allows it; otherwise offers a button, since asking needs a click.
async function restoreFolder() {
  if (!CAN_WRITE_FOLDER) return;
  const handle = await recallFolder();
  if (!handle) return;
  try { if ((await handle.queryPermission({ mode: 'readwrite' })) === 'granted') { await readFolder(handle); return; } }
  catch { return; }
  const b = $('#b-reopen');
  b.hidden = false; b.dataset.name = handle.name; b.textContent = t('reopen', handle.name); b.title = t('reopenTip');
  b.onclick = async () => {
    try { if ((await handle.requestPermission({ mode: 'readwrite' })) !== 'granted') return; } catch { return; }
    b.hidden = true; await readFolder(handle);
  };
}
// The paths whose file on disk no longer holds the text the editor read, e.g. a hand-added comment or a capture.
async function changedOnDisk(files) {
  const out = [];
  for (const f of files) {
    if (!f.handle || f.raw == null) continue;
    let now; try { now = await (await f.handle.getFile()).text(); } catch { continue; }
    if (now !== f.raw) out.push(f.path);
  }
  return out;
}
// Files the game writes (capture, /dmb recipe save) or another program changes reach the open folder.
// A file with edits here is left alone and named, since saving it would be refused anyway.
async function syncFromDisk() {
  if (!S.root || syncFromDisk.busy) return;
  syncFromDisk.busy = true;
  try {
    const seen = new Set(), changedPaths = [], kept = [];
    const walk = async (dir, prefix) => {
      for await (const [name, hd] of dir.entries()) {
        const p = prefix + name;
        if (hd.kind === 'directory') { if (prefix || ['structures', 'recipes', 'structure_io'].includes(name)) await walk(hd, p + '/'); continue; }
        if (!name.endsWith('.json') || !prefix) continue;
        seen.add(p);
        const f = S.files.find(x => x.path === p);
        if (!f && S.removed.has(p)) continue;
        let file; try { file = await hd.getFile(); } catch { continue; }
        if (f && S.mtimes.get(p) === file.lastModified) continue;
        const text = await file.text(); S.mtimes.set(p, file.lastModified);
        if (f && text === f.raw) continue;
        if (f && f.dirty) { kept.push(p); continue; }
        let json; try { json = JSON.parse(text); } catch { continue; }
        const open = S.sel && curFile() ? { path: curFile().path, i: S.sel.i } : null;
        addFile(p, json, hd, text); changedPaths.push(p);
        if (open) S.sel = { fi: S.files.findIndex(x => x.path === open.path), i: open.i };
      }
    };
    await walk(S.root, '');
    // Gone from disk and not edited here: drop it, as a reload would.
    const open = S.sel && curFile();
    const gone = S.files.filter(f => f.handle && !f.dirty && !seen.has(f.path)).map(f => f.path);
    if (gone.length) { S.files = S.files.filter(f => !gone.includes(f.path)); changedPaths.push(...gone); }
    if (changedPaths.length) {
      S.files.sort((a, b) => a.path.localeCompare(b.path));
      const sp = open && open.path, si = S.sel && S.sel.i;
      const fi = sp ? S.files.findIndex(x => x.path === sp) : -1;
      S.sel = fi >= 0 ? { fi, i: Math.min(si, Math.max(0, (S.files[fi].kind === 'recipe' ? S.files[fi].data.recipes : S.files[fi].data).length - 1)) } : null;
      clearTimeout(HIST.timer); HIST.current = takeSnapshot();
      // The form is rebuilt only when its own file changed, so typing elsewhere keeps its caret.
      refreshLists();
      if (!sp || changedPaths.includes(sp)) renderAll(); else { renderTree(); renderProblems(); renderPreview(); }
    }
    if (changedPaths.length || kept.length) toast([changedPaths.length ? t('diskReloaded', changedPaths.join(', ')) : '', kept.length ? t('diskKept', kept.join(', ')) : ''].filter(Boolean).join('　'));
  } finally { syncFromDisk.busy = false; }
}
async function saveFile(f) {
  if (!S.root) return false;
  if (!f.handle) {
    const parts = f.path.split('/'); let d = S.root;
    for (const p of parts.slice(0, -1)) d = await d.getDirectoryHandle(p, { create: true });
    f.handle = await d.getFileHandle(parts.at(-1), { create: true });
  }
  const text = fileText(f);
  const w = await f.handle.createWritable(); await w.write(text); await w.close();
  f.dirty = false; f.orig = f.raw = text; f.movedIn = false;
  try { S.mtimes.set(f.path, (await f.handle.getFile()).lastModified); } catch { /* read again on the next sync */ }
  return true;
}

// The example machines the game writes into an empty config, file by file. Written by sync_templates.js; edit
// assets/diymultiblock/defaults and run it again instead of editing this line.
