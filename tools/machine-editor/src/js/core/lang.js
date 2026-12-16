'use strict';
// ---------------------------------------------------------------- language
// Every text is a [ja, en] pair; tx picks the current one. Reference texts follow docs/jp and docs/en.
let LANG = localStorage.getItem('dmb-editor-lang') || 'en';
const tx = p => (Array.isArray(p) ? p[LANG === 'en' ? 1 : 0] : p ?? '');
function t(key, ...args) {
  let s = MSG[key] ? tx(MSG[key]) : key;
  args.forEach((a, i) => { s = s.split('{' + i + '}').join(a); });
  return s;
}

