// ---------------------------------------------------------------- field builders
function textField(o, k, opt = {}) {
  return h('input', {
    value: o[k] ?? '', placeholder: opt.ph || '', list: opt.list, style: opt.w ? `width:${opt.w}px` : null, 'data-key': k,
    oninput: e => { setKey(o, k, opt.num ? numOrStr(e.target.value) : (e.target.value || undefined)); changed(); }
  });
}
function selectField(o, k, options, opt = {}) {
  const cur = o[k] === undefined ? '' : String(o[k]);
  return h('select', { onchange: e => { const v = e.target.value; setKey(o, k, opt.num ? numOrStr(v) : (v || undefined)); changed(opt); } },
    options.map(([v, l]) => h('option', { value: v, selected: String(v) === cur }, l ?? v)));
}
function boolField(o, k, label, onVal = true) {
  return h('label', { class: 'f' }, h('input', { type: 'checkbox', checked: o[k] === onVal, onchange: e => { setKey(o, k, e.target.checked ? onVal : undefined); changed(); } }), label);
}
// The variable names of the forEach in effect for the recipe being edited (its own or its parent's).
function feVarNames() {
  const f = curFile(), r = curObj();
  const spec = f && f.kind === 'recipe' && r ? mergedRecipe(r).forEach : null;
  return spec && typeof spec === 'object' && !Array.isArray(spec) ? new Set(Object.keys(spec)) : null;
}
function exprField(o, k, opt = {}) {
  const inp = h('input', { class: 'expr', value: o[k] ?? '', placeholder: opt.ph || '', style: opt.w ? `width:${opt.w}px` : null, 'data-mode': opt.mode || null });
  const st = h('span', { class: 'st' });
  const check = () => { const r = checkExpr(inp.value, opt.mode, feVarNames()); st.className = 'st ' + r.level; st.textContent = r.msg; st.title = r.detail || ''; };
  inp.addEventListener('input', () => { setKey(o, k, opt.raw ? (inp.value || undefined) : numOrStr(inp.value)); check(); changed(); const tb = inp.closest('.exprwrap') && inp.closest('.exprwrap').querySelector('.trial'); if (tb) renderTrial(tb); });
  inp.addEventListener('focus', () => {
    const moved = S.lastExpr !== inp; S.lastExpr = inp;
    if (opt.ctx !== S.ctx || moved) { S.ctx = opt.ctx; if (S.tab === 'dict') renderDict(); }
    if (moved || !inp.closest('.exprwrap').querySelector('.trial')) showTrialAt(inp);
  });
  attachComplete(inp); check();
  const q = h('button', {
    class: 'mini qbtn', title: t('exprHelpTip'), tabindex: -1,
    onclick: () => { S.lastExpr = inp; S.ctx = opt.ctx; showTab('dict'); }
  }, '?');
  return h('span', { class: 'exprwrap' }, inp, q, st);
}
// a key that holds one expression string or an array of them
// keepEmpty leaves [] when the last line goes; onSync runs after each change to the list.
function exprListField(o, k, mode, ph, ctx = mode === 'action' ? 'action' : undefined, { keepEmpty = false, onSync } = {}) {
  const wasString = typeof o[k] === 'string';
  const arr = o[k] == null ? [] : Array.isArray(o[k]) ? [...o[k]] : [o[k]];
  const box = h('div');
  const sync = () => { if (!arr.length && !keepEmpty) delete o[k]; else o[k] = arr.length === 1 && wasString ? arr[0] : [...arr]; changed(); if (onSync) onSync(); };
  const draw = () => {
    box.replaceChildren(...arr.map((_, j) => {
      const holder = { v: arr[j] };
      const f = exprField(holder, 'v', { mode, raw: true, ph, w: 330, ctx });
      f.querySelector('input').addEventListener('input', () => { arr[j] = holder.v ?? ''; sync(); });
      return h('div', { class: 'row' }, f, h('button', { class: 'mini del', title: t('delLine'), onclick: () => { arr.splice(j, 1); sync(); draw(); } }, '×'));
    }), h('button', { class: 'mini', onclick: () => { arr.push(''); draw(); } }, t('add')));
  };
  draw();
  return box;
}
function rawJsonField(get, set, rows = 4) {
  const ta = h('textarea', { rows, value: JSON.stringify(get(), null, 2) });
  const st = h('div', { class: 'st small' });
  ta.addEventListener('input', () => {
    try { set(JSON.parse(ta.value)); st.className = 'st ok small'; st.textContent = t('jsonOk'); changed(); }
    catch (e) { st.className = 'st err small'; st.textContent = '✕ ' + e.message; }
  });
  return h('div', null, ta, st);
}
