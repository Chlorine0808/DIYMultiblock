// Changes to the layers of a structure, without touching the page. x runs along a row, z over the rows of a layer.
function resizeLayers(st, w, d) {
  w = Math.max(1, w); d = Math.max(1, d);
  st.layers.forEach((l, li) => {
    const rows = getRows(l).map(r => r.padEnd(w, ' ').slice(0, w));
    while (rows.length < d) rows.push(' '.repeat(w));
    setRows(st, li, rows.slice(0, d));
  });
}
// Puts a layer in at an index: the given rows, or an empty layer of the structure's size. It is written the way the first layer is.
function insertLayer(st, at, rows) {
  const [W, D] = dims(st);
  rows = rows ? [...rows] : Array.from({ length: Math.max(D, 1) }, () => ' '.repeat(Math.max(W, 1)));
  const useObj = !st.layers.length || !Array.isArray(st.layers[0]);
  st.layers.splice(at, 0, useObj ? { name: '', rows } : rows);
}
function setCell(st, li, x, z, c) {
  const rows = [...getRows(st.layers[li])];
  while (rows.length <= z) rows.push('');
  const row = rows[z].padEnd(x + 1, ' ');
  rows[z] = row.slice(0, x) + c + row.slice(x + 1);
  setRows(st, li, rows);
}
// Fills the rectangle between two corners, given in any order.
function fillCells(st, li, a, b, c) {
  for (let z = Math.min(a.z, b.z); z <= Math.max(a.z, b.z); z++) for (let x = Math.min(a.x, b.x); x <= Math.max(a.x, b.x); x++) setCell(st, li, x, z, c);
}
function flipLayers(st, lis, across) {
  const [W] = dims(st);
  for (const li of lis) {
    const rows = getRows(st.layers[li]).map(r => r.padEnd(W, ' '));
    setRows(st, li, across ? rows.map(r => [...r].reverse().join('')) : rows.reverse());
  }
}
// A quarter turn clockwise seen from above, on every layer (a turn of one layer alone would break the size).
function rotateLayers(st) {
  const [W, D] = dims(st);
  st.layers.forEach((l, li) => {
    const rows = getRows(l).map(r => r.padEnd(W, ' '));
    setRows(st, li, Array.from({ length: W }, (_, x) => rows.map(r => r[x]).reverse().join('').padStart(D, ' ')));
  });
}
