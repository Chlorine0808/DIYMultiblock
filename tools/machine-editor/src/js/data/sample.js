// ---------------------------------------------------------------- sample
function loadSample() {
  S.files = []; S.dir = null; S.root = null; S.readOnlyName = null; S.patterns = new Set(['altar_core']);
  S.dirNote = () => t('sampleNote'); showDirNote();
  addFile('structures/pressurized_crusher.json', [{
    name: 'PressurizedCrusher', displayName: 'Pressurized Crusher', recipeGroup: ['PressurizedCrusher'], tintColor: '#8E5B3C',
    layers: [{ name: 'top', rows: ['CCC', 'CCC', 'CCC'] }, { name: 'middle', rows: ['PPP', 'P P', 'PQP'] }, { name: 'bottom', rows: ['CCC', 'CCC', 'CCC'] }],
    mappings: {
      C: { component: 'casing', tiers: { 'diymultiblock:casing_plain:0': 1, 'diymultiblock:casing_plain:1': 2, 'diymultiblock:casing_plain:2': 3 } },
      P: { blocks: ['diymultiblock:casing_plain:*', 'diymultiblock:item_input:*', 'diymultiblock:item_output:*', 'diymultiblock:energy_input:*'] },
    },
    requirements: [{ type: 'itemInput', min: 1 }, { type: 'itemOutput', min: 1 }, { type: 'energyInput', min: 1 }],
    speedMultiplier: 'tier',
  }]);
  addFile('structures/heated_smelter.json', {
    name: 'HeatedSmelter', displayName: 'Heated Smelter', recipeGroup: ['HeatedSmelter'], tintColor: '#C0532B',
    layers: [{ name: 'top', rows: ['BBB', 'BRB', 'BBB'] }, { name: 'middle', rows: ['BGB', 'G_G', 'BQB'] }, { name: 'bottom', rows: ['BPB', 'PPP', 'BPB'] }],
    mappings: {
      B: 'diymultiblock:casing_reinforced:0',
      G: { component: 'glass', tiers: { 'minecraft:glass': 1, 'minecraft:stained_glass:1': 2 } },
      P: { blocks: ['diymultiblock:casing_reinforced:0', 'diymultiblock:item_input:*', 'diymultiblock:item_output:*', 'diymultiblock:energy_input:*', 'diymultiblock:redstone_output:*'] },
      R: 'diymultiblock:redstone_output:*',
    },
    requirements: [{ type: 'itemInput', min: 1 }, { type: 'itemOutput', min: 1 }, { type: 'energyInput', min: 1 }],
    speedMultiplier: "1 + var('heat') / 100",
    variables: { heat: 0, runs: 0 },
    periodic: [{ interval: 20, actions: ["var('heat') = max(0, var('heat') - 1)"] }],
    redstoneOutputs: [{ signal: "var('heat') > 80 ? 15 : 0", color: 'red' }, { signal: 'is_running * 15' }],
    externalPorts: ['P'],
  });
  addFile('recipes/pressurized_crusher.json', {
    group: 'PressurizedCrusher', recipes: [
      {
        registryName: 'crusher_cobblestone', name: 'Cobblestone to Gravel', duration: 40,
        inputs: [{ item: 'minecraft:cobblestone', amount: 1 }, { energy: 16, perTick: true }], outputs: [{ item: 'minecraft:gravel', amount: 1 }]
      },
      {
        registryName: 'crusher_iron_ore', name: 'Iron Ore to Dust', duration: 80,
        inputs: [{ item: 'minecraft:iron_ore', amount: 1 }, { energy: 32, perTick: true }], outputs: [{ item: 'diymultiblock:dust:26', amount: 2 }],
        decorators: [{ bonus: { chance: 0.25, outputs: [{ item: 'diymultiblock:dust:26', amount: 1 }] } }], tiers: { casing: 2 }
      },
    ]
  });
  addFile('recipes/heated_smelter.json', {
    group: 'HeatedSmelter', recipes: [
      { registryName: 'smelter_base', abstract: true, duration: "200 - tier * 20", inputs: [{ energy: 64, perTick: true }] },
      {
        parent: 'smelter_base', name: 'Night Glass', duration: "200 / (1 + var('heat') / 50)",
        inputs: [{ item: 'minecraft:sand', amount: 4 }, { energy: '64 * energy_multi', perTick: true }],
        outputs: [{ item: 'minecraft:glass', amount: 'tier + 3' }],
        conditions: [{ expression: 'is_night == 1' }, { weather: 'clear' }],
        onStart: "var('heat') += 10", onComplete: ["var('runs') += 1"],
        decorators: [{ type: 'weighted_random', outputs: [{ weight: 70, item: 'minecraft:flint', amount: 1 }, { weight: 30, item: 'minecraft:gravel', amount: 1 }] }],
        tiers: { glass: 1 }
      },
    ]
  });
  addFile('recipes/captured/HeatedSmelter.json', {
    group: 'HeatedSmelter', recipes: [
      {
        registryName: 'captured_HeatedSmelter_1', duration: 100,
        inputs: [{ item: 'minecraft:netherrack', amount: 8 }, { item: 'minecraft:paper', nbtMatch: 'exact', nbt: ["nbt('display.Name') = 'Ticket'"], consume: false }, { energy: 20, perTick: true }],
        outputs: [{ item: 'minecraft:obsidian', amount: 1 }], decorators: [{ bonus: { chance: 0.1, outputs: [{ item: 'minecraft:diamond', amount: 1 }] } }]
      },
    ]
  });
  addFile('structure_io/altar_core.json', {
    patterns: [
      { name: 'altar_core', anchor: 'Q', mappings: { S: 'minecraft:stone', G: 'minecraft:gold_block:0' }, layers: [['SSS', 'SQS', 'SSS'], ['G G', '   ', 'G G']] },
      { name: 'ore_vein', shape: { type: 'sphere', radius: 3, symbol: 'X' }, mappings: { X: { chance: '1 - sqrt(cell_x^2 + cell_y^2 + cell_z^2) / 3', weights: { 'minecraft:iron_ore': 8, 'minecraft:gold_ore': 2 } } } }]
  });
  S.sel = { fi: 1, i: 0 }; S.layer = 1;
  resetHistory(); refreshLists(); renderAll();
}

