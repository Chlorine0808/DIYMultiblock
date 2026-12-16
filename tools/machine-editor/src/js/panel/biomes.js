// ---------------------------------------------------------------- biome scatter
// Biomes whose climate falls inside the condition's range (missing bounds are open).
function biomesInRange(climate, c) {
  const inR = (v, lo, hi) => (lo == null || v >= lo) && (hi == null || v <= hi);
  return [...climate].filter(([, k]) => inR(k.temp, c.minTemp, c.maxTemp) && inR(k.rain, c.minHumid, c.maxHumid)).map(([n]) => n);
}
function renderScatter(box, c) {
  const climate = S.reg ? S.reg.climate : new Map(), pts = [...climate.values()];
  const T0 = Math.min(-0.5, ...pts.map(p => p.temp)) - 0.1, T1 = Math.max(2, ...pts.map(p => p.temp)) + 0.1;
  const H0 = 0, H1 = Math.max(1, ...pts.map(p => p.rain)) + 0.05;
  const cv = h('canvas', { width: 420, height: 220 }), W = 420, H = 220, M = 26;
  const X = v => M + (v - T0) / (T1 - T0) * (W - M - 6), Y = v => H - M - (v - H0) / (H1 - H0) * (H - M - 6);
  const iX = x => T0 + (x - M) / (W - M - 6) * (T1 - T0), iY = y => H0 + (H - M - y) / (H - M - 6) * (H1 - H0);
  const r2 = v => Math.round(v * 100) / 100;
  const names = h('div', { class: 'names' });
  const draw = drag => {
    const g = cv.getContext('2d'), css = getComputedStyle(document.documentElement);
    const ink = css.getPropertyValue('--ink').trim() || '#333', mute = css.getPropertyValue('--mute').trim() || '#999', teal = css.getPropertyValue('--teal').trim() || '#2a8';
    g.clearRect(0, 0, W, H); g.strokeStyle = mute; g.fillStyle = mute; g.font = '10px sans-serif'; g.lineWidth = 1;
    g.beginPath(); g.moveTo(M, 4); g.lineTo(M, H - M); g.lineTo(W - 4, H - M); g.stroke();
    for (let v = Math.ceil(T0 * 2) / 2; v <= T1; v += 0.5) { g.fillText(String(v), X(v) - 6, H - M + 12); }
    for (let v = 0; v <= H1; v += 0.5) g.fillText(String(v), 2, Y(v) + 3);
    const lo = drag || { t0: c.minTemp, t1: c.maxTemp, h0: c.minHumid, h1: c.maxHumid };
    if ([lo.t0, lo.t1, lo.h0, lo.h1].some(v => v != null)) {
      const x0 = X(lo.t0 ?? T0), x1 = X(lo.t1 ?? T1), y0 = Y(lo.h1 ?? H1), y1 = Y(lo.h0 ?? H0);
      g.globalAlpha = 0.15; g.fillStyle = teal; g.fillRect(x0, y0, x1 - x0, y1 - y0); g.globalAlpha = 1; g.strokeStyle = teal; g.strokeRect(x0, y0, x1 - x0, y1 - y0);
    }
    const inside = new Set(biomesInRange(climate, drag ? { minTemp: drag.t0, maxTemp: drag.t1, minHumid: drag.h0, maxHumid: drag.h1 } : c));
    for (const [n, k] of climate) { g.fillStyle = inside.has(n) ? teal : mute; g.beginPath(); g.arc(X(k.temp), Y(k.rain), 3, 0, 7); g.fill(); }
    g.fillStyle = ink;
    names.textContent = climate.size ? t('scatterIn', inside.size, [...inside].slice(0, 40).join(', ') + (inside.size > 40 ? ' …' : '')) : t('scatterNoReg');
  };
  let start = null;
  const rangeOf = (a, b) => ({ t0: r2(Math.min(iX(a.x), iX(b.x))), t1: r2(Math.max(iX(a.x), iX(b.x))), h0: r2(Math.max(0, Math.min(iY(a.y), iY(b.y)))), h1: r2(Math.max(iY(a.y), iY(b.y))) });
  const at = e => ({ x: e.offsetX * W / (cv.clientWidth || W), y: e.offsetY * H / (cv.clientHeight || H) });
  cv.addEventListener('mousedown', e => { start = at(e); });
  cv.addEventListener('mousemove', e => {
    if (start) { draw(rangeOf(start, at(e))); return; }
    const p = at(e); let best = null, bd = 64;
    for (const [n, k] of climate) { const d = (X(k.temp) - p.x) ** 2 + (Y(k.rain) - p.y) ** 2; if (d < bd) { bd = d; best = n; } }
    cv.title = best ? `${best} (${climate.get(best).temp}, ${climate.get(best).rain})` : '';
  });
  cv.addEventListener('mouseup', e => {
    if (!start) return;
    const r = rangeOf(start, at(e)); start = null;
    if (r.t0 === r.t1 && r.h0 === r.h1) { draw(); return; }
    Object.assign(c, { minTemp: r.t0, maxTemp: r.t1, minHumid: r.h0, maxHumid: r.h1 }); draw(); changed();
  });
  cv.addEventListener('mouseleave', () => { if (start) { start = null; draw(); } });
  box.replaceChildren(h('div', { class: 'small mute' }, t('scatterHint')), cv, names,
    h('button', { class: 'mini', onclick: () => { for (const k of ['minTemp', 'maxTemp', 'minHumid', 'maxHumid']) delete c[k]; draw(); changed(); } }, t('scatterClear')));
  draw();
}

