// Compares two selftest reports scenario by scenario: node tools/compare-selftest.js <base.html> <other.html> [--subset]
// Exit code 1 when a verdict differs or a scenario is in one report only (--subset allows ones missing from the second,
// for a run with -Pselftest.only). Scenarios that agree but measured other values are listed as well; chance and
// timing make some of those normal.
'use strict';
const fs = require('fs');

const args = process.argv.slice(2);
const subset = args.includes('--subset');
const files = args.filter(a => a !== '--subset');
if (files.length !== 2 || files.some(f => f.startsWith('--'))) {
  console.error('usage: node tools/compare-selftest.js <base.html> <other.html> [--subset]');
  process.exit(2);
}

/** The report's facts, notes and scenarios: id -> { verdict, checks: [text], error }. */
function readReport(file) {
  const html = fs.readFileSync(file, 'utf8');
  const starts = [...html.matchAll(/<(?:details|div) class="scenario (pass|fail|visual)" id="([^"]*)">/g)];
  if (!starts.length) throw new Error(file + ' holds no scenarios; is it a selftest report?');
  const scenarios = new Map();
  starts.forEach((m, i) => {
    const end = i + 1 < starts.length ? starts[i + 1].index : html.length;
    const body = html.slice(m.index, end);
    const checks = [...body.matchAll(/<tr(?: class="bad")?><td>([\s\S]*?)<\/td><td>([\s\S]*?)<\/td><td>([\s\S]*?)<\/td><td>(ok|NG)<\/td><\/tr>/g)]
      .map(c => ({ name: text(c[1]) + ': ' + text(c[2]), actual: text(c[3]), result: c[4] }));
    const error = body.match(/<p class="error">([\s\S]*?)<\/p>/);
    if (scenarios.has(m[2])) throw new Error(file + ' holds ' + m[2] + ' twice');
    scenarios.set(m[2], { verdict: m[1], checks, error: error ? text(error[1]) : null });
  });
  const head = html.slice(0, starts[0].index);
  const row = name => (head.match(new RegExp('<th>' + name + '</th><td>([^<]*)</td>')) || [])[1] || '?';
  const pace = (head.match(/<li>(pace=[^<]*)<\/li>/) || [])[1] || 'pace not recorded';
  return { scenarios, label: `${row('コミット')} (${row('開始')}), ${row('tick 数')} ticks, ${pace}` };
}

function text(html) {
  return html.replace(/<[^>]*>/g, '').replace(/&lt;/g, '<').replace(/&gt;/g, '>').replace(/&quot;/g, '"').replace(/&amp;/g, '&');
}

function count(report) {
  const n = { pass: 0, fail: 0, visual: 0 };
  for (const s of report.scenarios.values()) n[s.verdict]++;
  return `${report.scenarios.size} scenarios: pass=${n.pass} fail=${n.fail} visual=${n.visual}`;
}

const [base, other] = files.map(readReport);
console.log(`base:  ${base.label}\n       ${count(base)}`);
console.log(`other: ${other.label}\n       ${count(other)}`);

const verdicts = [];
const values = [];
for (const [id, a] of base.scenarios) {
  const b = other.scenarios.get(id);
  if (!b) continue;
  if (a.verdict !== b.verdict) {
    verdicts.push(`${id}: ${a.verdict} -> ${b.verdict}`);
    for (const [side, s] of [['base', a], ['other', b]]) {
      if (s.error) verdicts.push(`    ${side} error: ${s.error}`);
      for (const c of s.checks) if (c.result === 'NG') verdicts.push(`    ${side} NG ${c.name} | was ${c.actual}`);
    }
    continue;
  }
  const lines = [];
  for (let i = 0; i < Math.max(a.checks.length, b.checks.length); i++) {
    const x = a.checks[i], y = b.checks[i];
    if (!x || !y || x.name !== y.name) lines.push(`    check ${i + 1}: ${x ? x.name : '-'} -> ${y ? y.name : '-'}`);
    else if (x.actual !== y.actual) lines.push(`    ${x.name}: ${x.actual} -> ${y.actual}`);
  }
  if (lines.length) values.push(id, ...lines);
}
const missing = [...base.scenarios.keys()].filter(id => !other.scenarios.has(id));
const added = [...other.scenarios.keys()].filter(id => !base.scenarios.has(id));

function section(title, lines, n = lines.length) {
  console.log(`\n${title}: ${n}`);
  for (const line of lines) console.log('  ' + line);
}
section('Verdict differs', verdicts, verdicts.filter(l => !l.startsWith(' ')).length);
section('Only in base', subset ? [] : missing, missing.length);
section('Only in other', added);
section('Same verdict, other values', values, values.filter(l => !l.startsWith(' ')).length);
process.exitCode = verdicts.length || added.length || (missing.length && !subset) ? 1 : 0;
