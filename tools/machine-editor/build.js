// Joins src/ into index.html, the single file people open. Edit src/, then run: node tools/machine-editor/build.js
// With --check nothing is written; it fails when index.html is not what src/ gives.
const fs = require('fs'), path = require('path');
const src = path.join(__dirname, 'src'), page = path.join(__dirname, 'index.html');

// All scripts share one scope and run in this order, so a file that uses a const while loading must come after it.
const SCRIPTS = [
  'core/lang', 'data/reference', 'data/messages', 'core/state', 'expr/expressions', 'core/fields',
  'structure/model', 'structure/view3d', 'structure/side-structures', 'panel/tree',
  'structure/guide', 'structure/form', 'structure/shape-edits', 'structure/shape', 'structure/iso-box', 'structure/mappings', 'structure/cards',
  'recipe/io', 'recipe/conditions', 'recipe/nei', 'recipe/for-each', 'recipe/form',
  'check/problems', 'io/registry-dump', 'panel/search', 'panel/biomes', 'panel/items',
  'check/all-files', 'check/load-errors', 'core/history', 'io/preview', 'io/folder',
  'templates', 'io/new-file', 'panel/reference-tabs', 'io/folder-fallback', 'data/sample', 'core/boot',
];

const read = file => fs.readFileSync(path.join(src, file), 'utf8').replace(/\r\n/g, '\n');
// The example machines, written to templates.json by sync_templates.js.
const templates = () => `const TEMPLATES = ${JSON.stringify(JSON.parse(read('templates.json')))};\n`;
const script = name => (name === 'templates' ? templates() : read(`js/${name}.js`));
const indent = text => text.replace(/^(?=[^\n])/gm, '    ');

function build() {
  const files = fs.readdirSync(path.join(src, 'js'), { recursive: true }).filter(f => f.endsWith('.js')).map(f => f.slice(0, -3).replace(/\\/g, '/'));
  const unlisted = files.filter(f => !SCRIPTS.includes(f));
  if (unlisted.length) throw new Error('Not in SCRIPTS of build.js: ' + unlisted.join(', '));
  return read('page.html')
    .replace('@@STYLE@@\n', () => indent(read('style.css')))
    .replace('@@SCRIPT@@\n', () => indent(SCRIPTS.map(script).join('\n')));
}

const html = build();
if (process.argv.includes('--check')) {
  if (fs.readFileSync(page, 'utf8').replace(/\r\n/g, '\n') !== html) {
    console.error('index.html does not match src/. Edit src/, not index.html, then run: node tools/machine-editor/build.js');
    process.exit(1);
  }
  console.log('index.html matches src/');
} else {
  fs.writeFileSync(page, html);
  console.log(`Wrote index.html from ${SCRIPTS.length} scripts`);
}
