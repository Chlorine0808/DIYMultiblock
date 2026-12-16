// ---------------------------------------------------------------- folders without the File System Access API (Firefox)
const CAN_WRITE_FOLDER = !!window.showDirectoryPicker;
async function readFolderFiles(fileList) {
  if (!mayDiscard()) return;
  S.files = []; S.patterns = new Set(); S.root = null; S.dir = null; S.reg = null; S.loadErrors = [];
  let n = 0, top = ''; const bad = [];
  for (const file of fileList) {
    const segs = (file.webkitRelativePath || file.name).split('/');
    if (segs.at(-2) === 'dump' && file.name === 'icons.png') { setIconImage(file); continue; }
    if (segs.at(-2) === 'dump' && file.name.endsWith('.json')) { try { loadDump(file.name, JSON.parse(await file.text())); } catch { bad.push('dump/' + file.name); } continue; }
    const at = segs.findIndex(x => ['structures', 'recipes', 'structure_io'].includes(x));
    if (at < 0 || !file.name.endsWith('.json')) continue;
    top = segs.slice(0, at).join('/');
    try { const text = await file.text(); addFile(segs.slice(at).join('/'), JSON.parse(text), undefined, text); n++; } catch { bad.push(segs.slice(at).join('/')); }
  }
  S.files.sort((a, b) => a.path.localeCompare(b.path));
  S.readOnlyName = top || t('folderAnon');
  S.dirNote = () => t('readRO', S.readOnlyName, n) + '　' + regNote(); showDirNote();
  S.sel = null; resetHistory(); refreshLists(); renderAll();
  toast(bad.length ? t('unreadable', bad.join(', ')) : t('readN', n));
}
// A store-only zip, so the changed files can be unpacked over config/diymultiblock in one go.
function crc32(buf) {
  let crc = 0xFFFFFFFF;
  for (let n = 0; n < buf.length; n++) { let c = (crc ^ buf[n]) & 0xFF; for (let k = 0; k < 8; k++) c = c & 1 ? (c >>> 1) ^ 0xEDB88320 : c >>> 1; crc = (crc >>> 8) ^ c; }
  return (crc ^ 0xFFFFFFFF) >>> 0;
}
function makeZip(files) {
  const enc = new TextEncoder(), parts = [], central = []; let offset = 0;
  for (const f of files) {
    const name = enc.encode(f.name), data = enc.encode(f.text), crc = crc32(data);
    const lh = new DataView(new ArrayBuffer(30));
    lh.setUint32(0, 0x04034b50, true); lh.setUint16(4, 20, true); lh.setUint16(6, 0x0800, true); lh.setUint16(12, 0x21, true);
    lh.setUint32(14, crc, true); lh.setUint32(18, data.length, true); lh.setUint32(22, data.length, true); lh.setUint16(26, name.length, true);
    parts.push(lh, name, data);
    const ch = new DataView(new ArrayBuffer(46));
    ch.setUint32(0, 0x02014b50, true); ch.setUint16(4, 20, true); ch.setUint16(6, 20, true); ch.setUint16(8, 0x0800, true); ch.setUint16(14, 0x21, true);
    ch.setUint32(16, crc, true); ch.setUint32(20, data.length, true); ch.setUint32(24, data.length, true); ch.setUint16(28, name.length, true); ch.setUint32(42, offset, true);
    central.push(ch, name);
    offset += 30 + name.length + data.length;
  }
  const size = central.reduce((s, p) => s + p.byteLength, 0);
  const end = new DataView(new ArrayBuffer(22));
  end.setUint32(0, 0x06054b50, true); end.setUint16(8, files.length, true); end.setUint16(10, files.length, true); end.setUint32(12, size, true); end.setUint32(16, offset, true);
  return new Blob([...parts, ...central, end], { type: 'application/zip' });
}
function download(blob, name) { const a = h('a', { href: URL.createObjectURL(blob), download: name }); a.click(); setTimeout(() => URL.revokeObjectURL(a.href), 1000); }

