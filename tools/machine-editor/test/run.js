// Injects tests.js into the built editor page, runs it in headless Chrome and prints the test lines.
// node tools/machine-editor/test/run.js [-v]   (build first: the tests read index.html, not src/)
const fs = require('fs'), path = require('path'), runInPage = require('./chrome.js');
const root = path.resolve(__dirname, '../../..');
const tests = fs.readFileSync(path.join(__dirname, 'tests.js'), 'utf8');
// The example machines the game writes into an empty config, for comparing with the editor's templates.
const defaults = path.join(root, 'src/main/resources/assets/diymultiblock/defaults');
const readDefault = (dir, file) => { const p = path.join(defaults, dir, file); return fs.existsSync(p) ? JSON.parse(fs.readFileSync(p, 'utf8')) : null; };
const gameDefaults = Object.fromEntries(fs.readdirSync(path.join(defaults, 'structures')).map(f => [f.replace(/\.json$/, ''),
  { structures: readDefault('structures', f), recipes: readDefault('recipes', f), patterns: readDefault('structure_io', f) }]));
// Expression variable names the Mod registers by a literal name (the resource families are generated, so they are left out).
const exprDir = path.join(root, 'src/main/java/chlorine/diymultiblock/api/recipe/expression');
const gameExprNames = [...new Set(['ExpressionRegistry.java', 'MachinePropertyExpression.java'].flatMap(f =>
  [...fs.readFileSync(path.join(exprDir, f), 'utf8').matchAll(/\b(?:registerWorldProperty|registerVariable|register|alias)\(\s*"([a-z_]+)"\s*[,)]/g)].map(m => m[1])))]
  .concat(['cell_x', 'cell_y', 'cell_z']);
// Sections 2 and 3 of the expression reference, where the variables are listed.
const docVars = lang => { const s = fs.readFileSync(path.join(root, `docs/${lang}/recipes/expressions.md`), 'utf8'); return s.slice(s.indexOf('\n## 2.'), s.indexOf('\n## 5.')); };
// The words the Mod's lang gives a world value in a condition (NR-13), by lang key.
const langDir = path.join(root, 'src/main/resources/assets/diymultiblock/lang');
const worldWords = file => Object.fromEntries(fs.readFileSync(path.join(langDir, file), 'utf8').split(/\r?\n/)
  .filter(l => l.startsWith('diymultiblock.condition.world.')).map(l => [l.slice(0, l.indexOf('=')), l.slice(l.indexOf('=') + 1)]));
const inject = `const GAME_DEFAULTS = ${JSON.stringify(gameDefaults)};\nconst GAME_EXPR_NAMES = ${JSON.stringify(gameExprNames)};\nconst DOC_EXPR_TEXT = ${JSON.stringify({ en: docVars('en'), jp: docVars('jp') })};\nconst GAME_WORLD_WORDS = ${JSON.stringify({ ja: worldWords('ja_JP.lang'), en: worldWords('en_US.lang') })};\n${tests}`;
const lines = runInPage(inject, { args: ['--disable-gpu', '--virtual-time-budget=10000'], timeout: 90000 }).filter(l => /CONSOLE|Uncaught/.test(l));
const only = process.argv[2];
let fail = 0, pass = 0, done = false;
for (const l of lines) {
  const m = /"((?:PASS|FAIL|DONE|ERR|INFO)[^"]*)"/.exec(l) || /(Uncaught[^"]*)/.exec(l);
  if (!m) continue;
  const s = m[1];
  if (s.startsWith('PASS')) pass++;
  if (s.startsWith('FAIL') || s.startsWith('ERR') || s.startsWith('Uncaught')) fail++;
  if (s.startsWith('DONE')) done = true;
  if (!s.startsWith('PASS') || process.argv.includes('-v')) console.log(s);
}
console.log(`pass ${pass}  fail ${fail}${done ? '' : '  (DONE not seen)'}`);
process.exit(fail || !done ? 1 : 0);
