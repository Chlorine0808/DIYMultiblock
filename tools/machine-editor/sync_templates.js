// Copies the example machines the game writes into an empty config (assets/diymultiblock/defaults)
// into the TEMPLATES line of index.html. Run it after changing those files: node tools/machine-editor/sync_templates.js
const fs = require('fs'), path = require('path');
const page = path.join(__dirname, 'index.html');
const defaults = path.resolve(__dirname, '../../src/main/resources/assets/diymultiblock/defaults');
// Menu order: simple machines first. Machines not named here follow in file name order.
const ORDER = ['pressurized_crusher', 'phased_alloy_forge', 'assembler', 'metal_former', 'ore_transformer', 'tall_smelter', 'spatial_shifter', 'dye_mixer'];

const read = (dir, file) => { const p = path.join(defaults, dir, file); return fs.existsSync(p) ? JSON.parse(fs.readFileSync(p, 'utf8')) : null; };
const keys = fs.readdirSync(path.join(defaults, 'structures')).filter(f => f.endsWith('.json')).map(f => f.slice(0, -5))
  .sort((a, b) => ((ORDER.indexOf(a) + 1) || 1e9) - ((ORDER.indexOf(b) + 1) || 1e9) || a.localeCompare(b));
const templates = keys.map(key => ({ key, structures: read('structures', key + '.json'), recipes: read('recipes', key + '.json'), patterns: read('structure_io', key + '.json') }));

const html = fs.readFileSync(page, 'utf8');
const line = /^(\s*)const TEMPLATES = .*;$/m;
if (!line.test(html)) throw new Error('No TEMPLATES line in ' + page);
fs.writeFileSync(page, html.replace(line, (_, indent) => `${indent}const TEMPLATES = ${JSON.stringify(templates)};`));
console.log(`Wrote ${templates.length} templates: ${keys.join(', ')}`);
