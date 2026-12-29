function renderStructure(ed, st) {
  if (!st.layers) st.layers = [];
  if (!st.mappings) st.mappings = {};
  ed.append(h('div', { id: 'guide-slot' })); refreshGuide();
  ed.append(problemsCard());
  ed.append(h('section', { class: 'card', 'data-sec': 'basics' }, h('h2', null, t('basics')), h('div', { class: 'grid2' },
    h('label', null, 'name'), textField(st, 'name', { ph: t('idPh') }),
    h('label', null, t('displayName')), textField(st, 'displayName'),
    h('label', { title: t('stIconTip') }, t('stIcon')), idField(st, 'icon', 'item'),
    h('label', null, t('recipeGroup')), h('input', {
      value: groupsOf(st).join(', '), placeholder: t('commaSep'),
      oninput: e => { const g = e.target.value.split(',').map(s => s.trim()).filter(Boolean); setKey(st, 'recipeGroup', g.length ? g : undefined); changed(); }
    }),
    h('div', { class: 'reclinks', style: 'display:contents' }, ...recipeLinks(st)),
  ), advGroup('stBasics', t('advanced'), [['tintColor', t('colour')], ['tier', 'Tier'], ['defaultFacing', t('facing')], ['speedMultiplier', t('speedMul')], ['energyMultiplier', t('energyMul')], ['batchMax', t('batchMinMax')], ['durationPolicy', t('durationEval')]].filter(([k]) => has(st, k)).map(([, l]) => l),
    h('div', { class: 'grid2' },
      h('label', null, t('colour')), h('span', { class: 'row' }, h('input', { type: 'color', value: st.tintColor || '#888888', oninput: e => { st.tintColor = e.target.value.toUpperCase(); changed(); } }),
        h('button', { class: 'mini', onclick: () => { delete st.tintColor; changed({ editor: true }); } }, t('remove'))),
      h('label', null, 'Tier'), textField(st, 'tier', { num: true, w: 60 }),
      h('label', null, t('facing')), selectField(st, 'defaultFacing', [['', t('facingSide')], ['UP'], ['DOWN']]),
      h('label', null, t('speedMul')), exprField(st, 'speedMultiplier', { ph: t('speedPh'), ctx: 'speed' }),
      h('label', null, t('energyMul')), exprField(st, 'energyMultiplier', { ph: '1.0', ctx: 'energyMul' }),
      h('label', null, t('batchMinMax')), h('span', { class: 'row' }, exprField(st, 'batchMin', { ph: '1', w: 100, ctx: 'batch' }), exprField(st, 'batchMax', { ph: '1', w: 140, ctx: 'batch' })),
      h('label', null, t('durationEval')), selectField(st, 'durationPolicy', [['', t('onStartDefault')], ['perTick', t('perTickEvery')]]),
    ))));
  const shapeCard = h('section', { class: 'card', 'data-sec': 'shape' });
  ed.append(shapeCard); renderShape(shapeCard, st);
  ed.append(mappingsCard(st));
  ed.append(materialsCard(st));
  ed.append(requirementsCard(st));
  ed.append(portsCard(st));
  const advSet = [['tierStructures', t('tierStructs')], ['variables', tx(['変数', 'Variables'])], ['periodic', 'periodic'], ['redstoneOutputs', tx(['レッドストーン出力', 'Redstone outputs'])], ['conditions', t('machineConds')]].filter(([k]) => has(st, k)).map(([, l]) => l);
  ed.append(advGroup('stCards', t('advMachine'), advSet, tierStructuresCard(st), variablesCard(st), conditionsCard(st, t('machineConds'), t('machineCondsHint'), t('whenBroken'))));
  ed.append(deleteRow('confirmDeleteStructure'));
}
