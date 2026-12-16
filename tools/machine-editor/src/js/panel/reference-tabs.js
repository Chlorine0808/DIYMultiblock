// ---------------------------------------------------------------- dictionary and cookbook tabs
function showTab(name) {
  S.tab = name;
  document.querySelectorAll('.tabs button').forEach(b => b.classList.toggle('on', b.dataset.tab === name));
  for (const k of ['json', 'dict', 'cook', 'items', 'find']) $('#tab-' + k).hidden = k !== name;
  if (name === 'dict') renderDict();
  if (name === 'cook') renderCook();
  if (name === 'items') renderItems();
  if (name === 'find') renderFind();
}
// Puts text at the caret of the last focused expression field; replace = overwrite the whole field.
function insertExpr(text, replace) {
  const inp = S.lastExpr;
  if (!inp || !inp.isConnected) { navigator.clipboard.writeText(text); toast(t('noField')); return; }
  if (replace) inp.value = text;
  else {
    const a = inp.selectionStart ?? inp.value.length, b = inp.selectionEnd ?? a;
    inp.value = inp.value.slice(0, a) + text + inp.value.slice(b);
    inp.setSelectionRange(a + text.length, a + text.length);
  }
  inp.dispatchEvent(new Event('input')); inp.focus();
}
function renderDict() {
  const box = $('#tab-dict'), q = (S.dictQ || '').toLowerCase();
  const search = h('input', {
    class: 'search', placeholder: t('dictSearch'), value: S.dictQ || '',
    ...onSearch(v => { S.dictQ = v; renderDict(); const s = $('#tab-dict .search'); s.focus(); s.setSelectionRange(s.value.length, s.value.length); })
  });
  const info = FIELD_INFO[S.ctx];
  const ctx = info ? h('div', { class: 'ctxbox' },
    h('b', null, t('thisField', tx(info.t))), h('div', null, t('whenEval', tx(info.when))),
    h('ul', null, info.tips.map(tip => h('li', null, tx(tip)))),
    h('div', { class: 'exs' }, h('span', { class: 'mute' }, t('examplesReplace')), info.ex.map(x => h('code', { onmousedown: e => { e.preventDefault(); insertExpr(x, true); } }, x))))
    : h('div', { class: 'ctxbox' }, t('dictIntro'));
  const groups = DICT.map(g => {
    const items = g.items.filter(([n, d, ex]) => !q || (tx(n) + tx(d) + ex).toLowerCase().includes(q));
    if (!items.length) return null;
    return h('details', { open: true }, h('summary', null, tx(g.cat)),
      g.note ? h('div', { class: 'small mute' }, tx(g.note)) : null,
      items.map(([pn, d, ex, ins]) => {
        const n = tx(pn), text = ins ?? (/^[a-z_][\w.]*$/.test(n) ? n : ex);
        if (ins === false) return h('div', { class: 'ent', title: t('copyTip'), onmousedown: e => { e.preventDefault(); navigator.clipboard.writeText(ex); toast(t('copied')); } },
          h('code', null, n), h('span', null, tx(d)), h('span', { class: 'ex' }, t('example', ex)));
        return h('div', { class: 'ent', title: t('insertTip', text), onmousedown: e => { e.preventDefault(); insertExpr(text); } },
          h('code', null, n), h('span', null, tx(d)), ex ? h('span', { class: 'ex' }, t('example', ex)) : null);
      }));
  });
  if (info) ctx.append(h('div', { class: 'mute small', style: 'margin-top:4px' }, t('trialBelow')));
  box.replaceChildren(search, ctx, ...groups.filter(Boolean)); // a null argument would print as "null"
}
function renderCook() {
  const box = $('#tab-cook'), q = (S.cookQ || '').toLowerCase();
  const f = curFile(), kind = f && f.kind;
  const search = h('input', {
    class: 'search', placeholder: t('cookSearch'), value: S.cookQ || '',
    ...onSearch(v => { S.cookQ = v; renderCook(); const s = $('#tab-cook .search'); s.focus(); s.setSelectionRange(s.value.length, s.value.length); })
  });
  const hit = c => !q || (tx(c.cat) + tx(c.t) + tx(c.d) + c.json).toLowerCase().includes(q);
  const cats = [...new Set(COOKBOOK.map(c => c.cat))];
  const sections = ['recipe', 'structure'].map(k => {
    const list = COOKBOOK.filter(c => c.kind === k && hit(c));
    if (!list.length) return null;
    return h('div', null, h('h3', { style: 'margin:10px 0 4px;font-size:13px' }, k === 'recipe' ? t('inRecipe') : t('inStructure')),
      cats.map(cat => {
        const items = list.filter(c => c.cat === cat);
        if (!items.length) return null;
        return h('details', { open: true }, h('summary', null, tx(cat)), items.map(c => h('div', { class: 'cook' },
          h('h4', null, tx(c.t), c.apply
            ? h('button', {
              class: 'mini' + (kind === c.kind ? ' pri' : ''), disabled: kind !== c.kind, title: kind === c.kind ? '' : (c.kind === 'recipe' ? t('pickRecipe') : t('pickStructure')),
              onclick: () => {
                try { c.apply(curObj(), curFile()); changed({ editor: true }); toast(t('inserted')); }
                catch (e) { toast(e.message); }
              }
            }, t('insert'))
            : h('span', { class: 'badge' }, t('exampleOnly'))),
          h('p', null, tx(c.d)), h('pre', null, c.json))));
      }));
  });
  const no = CANNOT.filter(([a, b]) => !q || (tx(a) + tx(b)).toLowerCase().includes(q));
  box.replaceChildren(search, ...sections.filter(Boolean),
    no.length ? h('details', { open: !!q }, h('summary', null, t('cannot')),
      no.map(([a, b]) => h('div', { class: 'cook no' }, h('h4', null, '✕ ' + tx(a)), h('p', null, tx(b))))) : '');
}

