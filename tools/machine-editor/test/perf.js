// Times the 3D view on big structures in headless Chrome. Real time, so no virtual time budget here.
// node tools/machine-editor/test/perf.js
const runInPage = require('./chrome.js');
const script = `
(() => {
  const cube = layers => ({ name: 'T', layers: layers.map(r => ({ rows: r })), mappings: { A: 'minecraft:stone' } });
  const full = Array.from({ length: 32 }, () => 'A'.repeat(32));
  const lattice = Array.from({ length: 32 }, (_, z) => [...Array(32)].map((_, x) => (x + z) % 2 ? 'A' : ' ').join(''));
  const frame = Array.from({ length: 32 }, (_, z) => [...Array(32)].map((_, x) => (x % 4 === 0 || z % 4 === 0) ? 'A' : ' ').join(''));
  const cv = document.createElement('canvas'); cv.width = 340; cv.height = 280;
  const cases = [['solid 32^3', Array.from({ length: 32 }, () => full)], ['checker 32^3', Array.from({ length: 32 }, (_, k) => k % 2 ? full : lattice)],
    ['grid 32^3', Array.from({ length: 32 }, (_, k) => k % 4 ? frame : full)], ['solid 64x16x64', Array.from({ length: 16 }, () => Array.from({ length: 64 }, () => 'A'.repeat(64)))]];
  for (const [name, layers] of cases) {
    const st = cube(layers);
    const med = f => { const ts = []; for (let k = 0; k < 9; k++) { const a = performance.now(); f(k); ts.push(performance.now() - a); } return ts.sort((p, q) => p - q)[4]; };
    let sc; const build = med(() => { sc = orbitScene(st, {}); });
    const fast = med(k => paintOrbit(cv, sc, { ...VIEW_HOME, yaw: k * 0.3, pitch: 0.2 + k * 0.1 }, true));
    const fullf = med(k => paintOrbit(cv, sc, { ...VIEW_HOME, yaw: k * 0.3, pitch: 0.2 + k * 0.1, zoom: 3 }, false));
    console.log('INFO perf ' + name + ': cells ' + sc.cells.length + ', scene ' + build.toFixed(1) + ' ms, drag frame ' + fast.toFixed(1) + ' ms, full frame (zoom 3, letters) ' + fullf.toFixed(1) + ' ms');
  }
  console.log('DONE');
})();`;
for (const l of runInPage(script, { timeout: 120000 })) { const m = /"((?:INFO|DONE)[^"]*)"/.exec(l) || /(Uncaught[^"]*)/.exec(l); if (m) console.log(m[1]); }
