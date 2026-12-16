// ---------------------------------------------------------------- expression check
const OPS = ['^^', '**', '==', '!=', '<=', '>=', '&&', '||', '+=', '-=', '*=', '/=', '+', '-', '*', '/', '%', '^', '<', '>', '!', '?', ':', '=', '(', ')', '{', '}', ','];
class ExprError extends Error { constructor(m, p) { super(m); this.pos = p; } }
function tokenize(s) {
  const out = []; let i = 0, m;
  while (i < s.length) {
    const c = s[i], rest = s.slice(i);
    if (/\s/.test(c)) { i++; continue; }
    if ((m = /^(\d+\.?\d*|\.\d+)([eE][+-]?\d+)?[isbLlfFdD]?/.exec(rest))) { out.push({ k: 'num', v: m[0], p: i }); i += m[0].length; continue; }
    if ((m = /^[A-Za-z_][A-Za-z0-9_]*(\.[A-Za-z_][A-Za-z0-9_]*)*/.exec(rest))) { out.push({ k: 'id', v: m[0], p: i }); i += m[0].length; continue; }
    if (c === "'" || c === '"') { const j = s.indexOf(c, i + 1); if (j < 0) throw new ExprError(t('exUnclosed'), i); out.push({ k: 'str', v: s.slice(i + 1, j), p: i }); i = j + 1; continue; }
    const op = OPS.find(o => s.startsWith(o, i));
    if (op) { out.push({ k: 'op', v: op, p: i }); i += op.length; continue; }
    throw new ExprError(t('exBadChar', c), i);
  }
  return out;
}
// A block input's nbt line is a condition or an assignment; whichever it is, it is read as that.
const ASSIGN_OPS = ['=', '+=', '-=', '*=', '/='];
const lineMode = (mode, toks) => (mode !== 'nbtLine' ? mode : toks.some(k => k.k === 'op' && ASSIGN_OPS.includes(k.v)) ? 'action' : undefined);
// feVars: the names forEach defines for this recipe. The game puts the value in before it reads the expression, so {m} is no unknown name there.
function parseExpr(src, mode, feVars) {
  const toks = tokenize(src); let i = 0; const unknown = new Set(); mode = lineMode(mode, toks);
  const is = v => toks[i] && toks[i].k === 'op' && toks[i].v === v;
  const pos = () => (toks[i] ? toks[i].p : src.length);
  const expect = v => { if (!is(v)) throw new ExprError(t('exNeed', v), pos()); i++; };
  function primary() {
    const tk = toks[i++];
    if (!tk) throw new ExprError(t('exEnded'), src.length);
    if (tk.k === 'num' || tk.k === 'str') return { k: tk.k };
    if (tk.k === 'id') {
      if (is('(')) {
        i++;
        if (!is(')')) { do { ternary(); } while (is(',') && ++i); }
        expect(')');
        if (!FUNCS.has(tk.v)) unknown.add(tk.v + '()');
        return { k: 'call', name: tk.v };
      }
      if (!VARS.has(tk.v) && !/^tier\.\w+$/.test(tk.v) && tk.v !== 'true' && tk.v !== 'false') unknown.add(tk.v);
      return { k: 'var' };
    }
    if (tk.k === 'op' && tk.v === '{' && feVars && toks[i] && toks[i].k === 'id' && feVars.has(toks[i].v) && toks[i + 1] && toks[i + 1].k === 'op' && toks[i + 1].v === '}') { i += 2; return { k: 'var' }; }
    if (tk.k === 'op' && (tk.v === '(' || tk.v === '{')) { ternary(); expect(tk.v === '(' ? ')' : '}'); return { k: 'group' }; }
    throw new ExprError(t('exNotHere', tk.v), tk.p);
  }
  function unary() { if (is('-') || is('+') || is('!')) { i++; return unary(); } return power(); }
  function power() { primary(); if (is('^') || is('**') || is('^^')) { i++; unary(); } }
  function bin(sub, ops) { return () => { sub(); while (toks[i] && toks[i].k === 'op' && ops.includes(toks[i].v)) { i++; sub(); } }; }
  const mul = bin(unary, ['*', '/', '%']);
  const add = bin(mul, ['+', '-']);
  const cmp = bin(add, ['<', '>', '<=', '>=', '==', '!=']);
  const and = bin(cmp, ['&&']);
  const or = bin(and, ['||']);
  function ternary() { or(); if (is('?')) { i++; ternary(); expect(':'); ternary(); } }
  if (mode === 'action') {
    const lhs = primary();
    if (lhs.k !== 'call' || !['var', 'nbt'].includes(lhs.name)) throw new ExprError(t('exLhs'), 0);
    if (!ASSIGN_OPS.some(is)) throw new ExprError(t('exAssign'), pos());
    i++;
  }
  ternary();
  if (i < toks.length) {
    if (is('=')) throw new ExprError(t('exCompare'), pos());
    throw new ExprError(t('exExtra', toks[i].v), pos());
  }
  return { unknown: [...unknown] };
}
function checkExpr(src, mode, feVars) {
  const s = String(src ?? '').trim();
  if (s === '') return { level: '', msg: '' };
  if (mode !== 'action' && /^-?\d+(\.\d+)?$/.test(s)) return { level: '', msg: '' };
  try {
    const r = parseExpr(s, mode, feVars);
    if (r.unknown.length) return { level: 'warn', msg: t('exUnknown', r.unknown.join(', ')), detail: t('exUnknownTip') };
    return { level: 'ok', msg: t('exOk') };
  } catch (e) {
    if (e instanceof ExprError) return { level: 'err', msg: t('exAt', e.message, e.pos + 1) };
    throw e;
  }
}

// ---------------------------------------------------------------- expression evaluation for the trial
// Follows docs/<lang>/recipes/expressions.md: numbers are doubles, true is 1, ^ binds from the right and
// above unary minus. Machine and world state come from env.get(name), which also records what was asked.
const fact = n => { n = Math.floor(n); let r = 1; for (let k = 2; k <= n; k++) r *= k; return n < 0 ? 0 : r; };
const MATH = {
  abs: Math.abs, sqrt: Math.sqrt, cbrt: Math.cbrt, pow: Math.pow, min: Math.min, max: Math.max, sin: Math.sin, cos: Math.cos, tan: Math.tan,
  asin: Math.asin, acos: Math.acos, atan: Math.atan, atan2: Math.atan2, rad: x => x * Math.PI / 180, deg: x => x * 180 / Math.PI,
  floor: Math.floor, ceil: Math.ceil, ceiling: Math.ceil, round: Math.round, clamp: (v, lo, hi) => Math.min(hi, Math.max(lo, v)), sign: Math.sign, exp: Math.exp,
  log: (x, b) => (x <= 0 ? 0 : b === undefined ? Math.log(x) : Math.log(x) / Math.log(b)), ln: x => (x <= 0 ? 0 : Math.log(x)), log10: x => (x <= 0 ? 0 : Math.log10(x)),
  fact, combi: (n, k) => fact(n) / (fact(k) * fact(n - k)), perm: (n, k) => fact(n) / fact(n - k),
  tetrate: (a, n) => { let r = 1; for (let k = 0; k < Math.floor(n); k++) r = Math.pow(a, r); return r; },
};
MATH.ncr = MATH.combination = MATH.combi; MATH.npr = MATH.permu = MATH.permutation = MATH.perm;
function evalExpr(src, mode, env) {
  const toks = tokenize(String(src)); let i = 0; mode = lineMode(mode, toks);
  const is = v => toks[i] && toks[i].k === 'op' && toks[i].v === v;
  const expect = v => { if (!is(v)) throw new ExprError(t('exNeed', v), toks[i] ? toks[i].p : src.length); i++; };
  const num = v => (typeof v === 'number' ? v : Number(v) || 0);
  function call(name, args) {
    if (name in MATH) return MATH[name](...args.map(num));
    if (name === 'random' || name === 'noise') return env.get('random()');
    if (name === 'chance') return env.get('random()') < num(args[0]) ? 1 : 0;
    if (name === 'has_nbt') return env.get(`has_nbt('${args[0]}')`);
    if (name === 'var' || name === 'nbt' || name === 'count_blocks' || name === 'slice_count' || /^(item|fluid|gas|essentia|vis)/.test(name) || name.startsWith('can_see'))
      return env.get(`${name}(${args.map(a => (typeof a === 'string' ? `'${a}'` : a)).join(', ')})`);
    return env.get(name + '()');
  }
  function primary() {
    const tk = toks[i++];
    if (!tk) throw new ExprError(t('exEnded'), src.length);
    if (tk.k === 'num') return parseFloat(tk.v);
    if (tk.k === 'str') return tk.v;
    if (tk.k === 'id') {
      if (is('(')) { i++; const args = []; if (!is(')')) { do { args.push(ternary()); } while (is(',') && ++i); } expect(')'); return call(tk.v, args); }
      if (tk.v === 'true') return 1; if (tk.v === 'false') return 0;
      if (tk.v === 'pi') return Math.PI; if (tk.v === 'e') return Math.E;
      return env.get(tk.v);
    }
    if (tk.v === '(' || tk.v === '{') { const v = ternary(); expect(tk.v === '(' ? ')' : '}'); return v; }
    throw new ExprError(t('exNotHere', tk.v), tk.p);
  }
  function unary() { if (is('-')) { i++; return -num(unary()); } if (is('+')) { i++; return num(unary()); } if (is('!')) { i++; return num(unary()) ? 0 : 1; } return power(); }
  function power() {
    const b = primary();
    if (is('^') || is('**')) { i++; return Math.pow(num(b), num(unary())); }
    if (is('^^')) { i++; return MATH.tetrate(num(b), num(unary())); }
    return b;
  }
  const OPF = {
    '*': (a, b) => a * b, '/': (a, b) => a / b, '%': (a, b) => a % b, '+': (a, b) => a + b, '-': (a, b) => a - b,
    '<': (a, b) => +(a < b), '>': (a, b) => +(a > b), '<=': (a, b) => +(a <= b), '>=': (a, b) => +(a >= b), '==': (a, b) => +(a === b), '!=': (a, b) => +(a !== b),
    '&&': (a, b) => +(!!a && !!b), '||': (a, b) => +(!!a || !!b)
  };
  function bin(sub, ops) { return () => { let v = sub(); while (toks[i] && toks[i].k === 'op' && ops.includes(toks[i].v)) { const op = toks[i++].v; v = OPF[op](num(v), num(sub())); } return v; }; }
  const mul = bin(unary, ['*', '/', '%']), add = bin(mul, ['+', '-']), cmp = bin(add, ['<', '>', '<=', '>=', '==', '!=']), and = bin(cmp, ['&&']), or = bin(and, ['||']);
  function ternary() { const c = or(); if (is('?')) { i++; const a = ternary(); expect(':'); const b = ternary(); return num(c) ? a : b; } return c; }
  if (mode === 'action') {
    const start = i; const nameTok = toks[i]; primary();
    const lhs = src.slice(nameTok.p, toks[i] ? toks[i].p : src.length).trim();
    const op = toks[i++].v, rhs = num(ternary()), cur = num(env.get(lhs.replace(/"/g, "'")));
    void start;
    return { assign: lhs, value: { '=': rhs, '+=': cur + rhs, '-=': cur - rhs, '*=': cur * rhs, '/=': cur / rhs }[op] };
  }
  return { value: num(ternary()) };
}
// Starting values for the trial: something plausible, so a fresh expression shows a sensible result.
function trialDefault(name) {
  if (name === 'random()') return 0.5;
  if (/^tier(\.|$)/.test(name)) return 1;
  if (/^has_nbt|^can_see|^slice_count\(/.test(name)) return 1;
  if (/^var\('(\w+)'\)$/.test(name)) { const v = /^var\('(\w+)'\)$/.exec(name)[1]; for (const st of allStructures()) if (st.variables && v in st.variables) return st.variables[v]; return 0; }
  return {
    day: 1, total_days: 1, time: 6000, temp: 0.8, humidity: 0.4, light: 15, light_sky: 15, batch: 1, speed_multi: 1, energy_multi: 1, slice_count: 1, progress: 0.5,
    facing: 2, y: 64, moon_phase: 0
  }[name] ?? (/_p$|_percent$/.test(name) ? 0.5 : 0);
}
// How a field turns the raw result into what the game uses.
function trialUsed(ctx, v) {
  if (['amountIn', 'amountOut', 'energy', 'duration', 'batch'].includes(ctx)) return Math.max(0, Math.floor(v));
  if (ctx === 'signal') return Math.min(15, Math.max(0, Math.floor(v)));
  if (ctx === 'cond') return v ? 'true' : 'false';
  return null;
}
// One trial at a time, under the expression field picked last; it stays while its own value fields are used.
function showTrialAt(inp) {
  document.querySelectorAll('#editor .trial').forEach(x => x.remove());
  const wrap = inp.closest('.exprwrap'); if (!wrap) return;
  const box = h('div', { class: 'trial' }); wrap.append(box); renderTrial(box);
}
function renderTrial(box) {
  const inp = S.lastExpr;
  box.replaceChildren();
  box.hidden = true;
  if (!inp || !inp.isConnected) return;
  const src = inp.value.trim(), mode = inp.dataset.mode || '';
  box.append(h('div', { class: 'row', style: 'margin:0' }, h('b', null, t('trial')), h('span', { class: 'mute small' }, t('trialHint')),
    h('button', { class: 'mini', style: 'margin-left:auto', title: t('trialClose'), onclick: () => box.remove() }, '×')));
  if (!src) return;
  S.trial = S.trial || {};
  const asked = [];
  const env = { get: name => { if (!asked.includes(name)) asked.push(name); return name in S.trial ? S.trial[name] : trialDefault(name); } };
  const res = h('div', { class: 'res' });
  const vars = h('div', { class: 'vars' });
  const run = () => {
    try {
      const r = evalExpr(src, mode, env);
      const shown = x => (Number.isInteger(x) ? String(x) : Number(x).toPrecision(6).replace(/\.?0+$/, ''));
      if (r.assign) res.textContent = t('trialAssign', r.assign, shown(r.value));
      else {
        const used = trialUsed(S.ctx, r.value);
        res.textContent = t('trialResult', shown(r.value)) + (used != null && String(used) !== shown(r.value) ? '　' + t('trialUsed', used) : '');
      }
      res.className = 'res st ok';
    } catch (e) { res.textContent = e instanceof ExprError ? '✕ ' + e.message : '✕ ' + e; res.className = 'res st err'; }
  };
  run();
  vars.replaceChildren(...asked.flatMap(name => [h('code', { title: tx(VAR_DESC[name]) }, name),
  h('input', { type: 'number', step: 'any', value: name in S.trial ? S.trial[name] : trialDefault(name), oninput: e => { S.trial[name] = Number(e.target.value) || 0; run(); } })]));
  // Without variables the result is the expression itself, so there is nothing to try.
  box.hidden = !asked.length;
  box.append(vars, res);
}

// ---------------------------------------------------------------- autocomplete for expression inputs
function attachComplete(inp) {
  let box = null, list = [], on = 0;
  const close = () => { if (box) box.remove(); box = null; };
  const word = () => { const m = /[A-Za-z_][\w.]*$/.exec(inp.value.slice(0, inp.selectionStart)); return m ? m[0] : ''; };
  const apply = c => {
    const w = word(), p = inp.selectionStart;
    inp.value = inp.value.slice(0, p - w.length) + c.w + inp.value.slice(p);
    const np = p - w.length + c.w.length; inp.setSelectionRange(np, np);
    close(); inp.dispatchEvent(new Event('input'));
  };
  const show = () => {
    const w = word(); close();
    if (w.length < 1) return;
    list = completions().filter(c => c.w.startsWith(w) && c.w !== w).slice(0, 10);
    if (!list.length) return;
    on = 0;
    box = h('div', { class: 'ac' }, list.map((c, k) => h('div', { class: k === 0 ? 'on' : '', onmousedown: e => { e.preventDefault(); apply(c); } }, c.w, h('span', null, c.d))));
    inp.parentElement.append(box);
  };
  inp.addEventListener('input', e => { if (e.isTrusted) show(); });
  inp.addEventListener('blur', close);
  inp.addEventListener('keydown', e => {
    if (!box) return;
    if (e.key === 'ArrowDown' || e.key === 'ArrowUp') {
      e.preventDefault(); on = (on + (e.key === 'ArrowDown' ? 1 : list.length - 1)) % list.length;
      [...box.children].forEach((d, k) => d.classList.toggle('on', k === on));
    } else if (e.key === 'Enter' || e.key === 'Tab') { e.preventDefault(); apply(list[on]); }
    else if (e.key === 'Escape') close();
  });
}
