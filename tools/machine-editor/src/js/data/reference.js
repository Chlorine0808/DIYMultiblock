// ---------------------------------------------------------------- reference data (docs/jp, docs/en)
const RESERVED = { Q: ['コントローラー', 'controller'], _: ['空気（必須）', 'air (required)'], ' ': ['任意（判定しない）', 'any (not checked)'] };
const PORT_TYPES = ['itemInput', 'itemOutput', 'fluidInput', 'fluidOutput', 'energyInput', 'energyOutput',
  'manaInput', 'manaOutput', 'gasInput', 'gasOutput', 'essentiaInput', 'essentiaOutput', 'visInput', 'visOutput', 'redstoneInput', 'redstoneOutput'];
const IO_TYPES = ['item', 'ore', 'fluid', 'gas', 'energy', 'mana', 'essentia', 'vis', 'redstone', 'symbol', 'structure'];
const IO_LABEL = {
  item: ['アイテム', 'Item'], ore: ['鉱石辞書', 'Ore dict'], fluid: ['液体', 'Fluid'], gas: ['ガス', 'Gas'], energy: ['エネルギー（RF）', 'Energy (RF)'],
  mana: ['マナ', 'Mana'], essentia: ['エッセンシア', 'Essentia'], vis: ['ビス', 'Vis'], redstone: ['レッドストーン', 'Redstone'], symbol: ['ブロック（構造内）', 'Block (in structure)'], structure: ['構造 IO', 'Structure IO']
};
const DYE = ['white', 'orange', 'magenta', 'light_blue', 'yellow', 'lime', 'pink', 'gray', 'silver', 'cyan', 'purple', 'blue', 'brown', 'green', 'red', 'black'];

const VAR_DESC = {
  day: ['経過日数', 'days elapsed'], time: ['時刻 0-23999', 'time of day 0-23999'], tick: ['ワールド総 tick', 'total world ticks'],
  moon_phase: ['月齢 0-7', 'moon phase 0-7'], x: ['X 座標', 'X coordinate'], y: ['Y 座標', 'Y coordinate'], z: ['Z 座標', 'Z coordinate'],
  cell_x: ['パターン内のオフセット', 'offset in the pattern'], cell_y: ['パターン内のオフセット', 'offset in the pattern'], cell_z: ['パターン内のオフセット', 'offset in the pattern'],
  dimension: ['ディメンション ID', 'dimension ID'], is_day: ['昼なら 1', '1 by day'], is_night: ['夜なら 1', '1 at night'], is_raining: ['雨なら 1', '1 when raining'],
  is_thundering: ['雷雨なら 1', '1 in a thunderstorm'], temp: ['バイオーム温度', 'biome temperature'], humidity: ['バイオーム湿度', 'biome humidity'],
  light: ['明るさ 0-15', 'light level 0-15'], light_block: ['ブロック光', 'block light'], light_sky: ['空の光', 'sky light'],
  can_see_sky: ['空が見えるか', 'whether the sky is visible'], can_see_void: ['真下が奈落か', 'whether the void is below'],
  recipe_tick: ['レシピ開始からの tick', 'ticks since the recipe started'], progress_tick: ['進捗の生 tick', 'raw progress ticks'],
  redstone_signal: ['受信中のレッドストーン強度', 'redstone signal received'], seed: ['random_seed の別名', 'alias of random_seed'], random_seed: ['評価シード', 'evaluation seed'], world_seed: ['ワールドシード', 'world seed'],
  facing: ['向き 0-5', 'facing 0-5'], pi: ['π', 'π'], e: ['ネイピア数', "Euler's number"],
  tier: ['機械の Tier', 'machine tier'], is_running: ['稼働中なら 1', '1 while running'], is_waiting: ['出力待ちなら 1', '1 while waiting for output space'],
  redstone: ['出力中のレッドストーン最大強度', 'highest redstone signal emitted'], redstone_input: ['レッドストーン入力ポートの最大強度', 'highest signal the redstone input ports receive'], timeplaced: ['設置からの tick', 'ticks since placed'],
  timecontinue: ['連続稼働 tick', 'ticks running continuously'], batch: ['バッチサイズ', 'batch size'], speed_multi: ['速度倍率', 'speed multiplier'],
  energy_multi: ['エネルギー倍率', 'energy multiplier'], slice_count: ['繰り返しの段数（複数なら合計）', 'repeat layer count (total if multiple)'], progress: ['進行度 0-1', 'progress 0-1'], recipe_count: ['処理したレシピ数', 'recipes processed'],
  recipe_types_count: ['処理したレシピの種類数', 'recipe types processed'], energy_per_tick: ['1 tick あたりの消費', 'energy consumed per tick'],
  energy_p: ['エネルギー充填率', 'energy fill ratio'], fluid_p: ['液体充填率', 'fluid fill ratio'], mana_p: ['マナ充填率', 'mana fill ratio'],
  power: ['energy の別名', 'alias of energy'], power_p: ['energy_p の別名', 'alias of energy_p'],
};
const VARS = new Set(['day', 'total_days', 'time', 'tick', 'moon', 'moon_phase', 'x', 'y', 'z', 'cell_x', 'cell_y', 'cell_z', 'dimension',
  'is_day', 'is_night', 'is_raining', 'is_thundering', 'temp', 'humidity', 'light', 'light_block', 'light_sky', 'can_see_sky', 'can_see_void',
  'recipe_tick', 'progress_tick', 'redstone_signal', 'seed', 'random_seed', 'world_seed', 'facing', 'pi', 'e',
  'power', 'power_p', 'energy_per_tick', 'recipe_count', 'count_recipe', 'recipe_types_count', 'count_recipe_type', 'progress', 'progress_percent',
  'tier', 'is_running', 'is_waiting', 'redstone', 'redstone_input', 'timeplaced', 'timecontinue', 'batch', 'speed_multi', 'energy_multi', 'slice_count',
  // Aliases the Mod also reads (MachinePropertyExpression).
  'batch_size', 'current_batch', 'speed_multiplier', 'multiplier_speed', 'energy_multiplier', 'multiplier_energy',
  'recipeprocessed', 'recipeprocessedtype', 'count_recipe_types']);
const FUNCS = new Set(['abs', 'sqrt', 'cbrt', 'pow', 'min', 'max', 'sin', 'cos', 'tan', 'asin', 'acos', 'atan', 'atan2', 'rad', 'deg',
  'floor', 'ceil', 'ceiling', 'round', 'clamp', 'sign', 'exp', 'log', 'ln', 'log10', 'fact', 'tetrate', 'perm', 'npr', 'permu', 'permutation',
  'combi', 'ncr', 'combination', 'random', 'noise', 'chance', 'can_see_sky', 'can_see_void', 'count_blocks', 'var', 'nbt', 'has_nbt', 'slice_count',
  'item_slot', 'item_slot_in', 'item_slot_out', 'item_slot_empty', 'essentia', 'vis']);
for (const k of ['item', 'fluid', 'gas', 'energy', 'mana', 'essentia', 'vis']) {
  for (const s of ['', '_stored', '_total', '_max', '_capacity', '_f', '_free', '_space', '_p', '_percent']) VARS.add(k + s);
  VARS.add('total_' + k); VARS.add('total_' + k + '_max'); VARS.add('total_' + k + '_capacity');
  if (['item', 'fluid', 'gas'].includes(k)) for (const s of ['', '_in', '_out', '_f_in', '_f_out', '_f']) { VARS.add(k + s); if (s !== '_f' || k === 'item') FUNCS.add(k + s); }
}
// The dictionary tab. Entry: [shown name, meaning, example, text to insert (default: the name when it is one token)]
const DICT = [
  {
    cat: ['演算子', 'Operators'], items: [
      ['+ - * / %', ['四則演算と剰余', 'Arithmetic and remainder'], 'tier * 10 + 5'],
      ['^ **', ['累乗（右結合）。-2 ^ 2 は -4', 'Power (right-associative). -2 ^ 2 is -4'], '2 ^ (tier - 1)'],
      ['^^', ['指数タワー。2 ^^ 5 で Infinity になる', 'Power tower. 2 ^^ 5 already overflows to Infinity'], '2 ^^ 3'],
      ['== != > < >= <=', ['比較。真は 1、偽は 0 として計算に使える', 'Comparison. True is 1 and false is 0, usable in arithmetic'], '10 + (day > 100) * 5'],
      ['&& || !', ['論理積（かつ）・論理和（または）・否定（でない）', 'Logical AND, OR, and NOT'], 'is_night == 1 && !is_raining'],
      ['a ? b : c', ['a が真なら b、偽なら c', 'b if a is true, otherwise c'], 'tier >= 5 ? tier * 2 : tier'],
      ['( )  { }', ['優先順位のグループ化（どちらも同じ意味）', 'Grouping for precedence (both work the same)'], '(tier + 1) * 2'],
    ]
  },
  {
    cat: ['時間・暦', 'Time and calendar'], items: [
      ['day', ['累積の経過日数（total_days も同じ）', 'Total days elapsed (total_days is the same)'], 'day % 7 == 0'],
      ['time', ['時刻 0〜23999（0 が朝）', 'Time of day 0–23999 (0 is morning)'], 'time < 12000 ? 5 : 1'],
      ['tick', ['ワールド総 tick。tick ごとに値を変えたい場合に式へ組み込む', 'Total world ticks. Include it to vary a value every tick'], 'tick % 20'],
      ['moon_phase', ['月齢 0〜7（0 = 満月、4 = 新月）。moon も同じ', 'Moon phase 0–7 (0 = full moon, 4 = new moon). moon is the same'], '8 - moon_phase'],
      ['is_day', ['昼なら 1。空のないディメンションでは常に 0', '1 by day. Always 0 in dimensions without a sky'], 'is_day == 1'],
      ['is_night', ['夜なら 1。空のないディメンションでは常に 0', '1 at night. Always 0 in dimensions without a sky'], 'is_night == 1'],
    ]
  },
  {
    cat: ['天候・場所', 'Weather and place'], items: [
      ['is_raining', ['雨なら 1', '1 when raining'], 'is_raining == 1'],
      ['is_thundering', ['雷雨なら 1', '1 in a thunderstorm'], 'is_thundering == 1'],
      ['temp', ['コントローラー位置のバイオーム温度 0.0〜2.0', 'Biome temperature at the controller (0.0–2.0)'], 'temp > 1.0'],
      ['humidity', ['バイオーム湿度 0.0〜1.0', 'Biome humidity (0.0–1.0)'], 'humidity > 0.8'],
      ['dimension', ['ディメンション ID（オーバーワールド 0、ネザー -1、エンド 1）', 'Dimension ID (Overworld 0, Nether -1, End 1)'], 'dimension == -1'],
      ['y', ['Y 座標（x、z もある）', 'Y coordinate (x and z are also available)'], 'y < 20 ? 2 : 1'],
      ['facing', ['機械の向き（0 下、1 上、2 北、3 南、4 西、5 東）', 'Machine facing (0 down, 1 up, 2 north, 3 south, 4 west, 5 east)'], 'facing == 1'],
      ['light', ['明るさ 0〜15（light_block、light_sky もある）', 'Light level 0–15 (light_block and light_sky are also available)'], 'light < 7'],
      ['can_see_sky', ['空が見えるなら 1（コントローラーの 1 つ上から判定）', '1 if the sky is visible (checked from the block above the controller)'], 'can_see_sky == 1'],
      ['can_see_void', ['真下が Y=0 まで空洞なら 1', '1 if empty straight down to Y=0'], 'can_see_void == 1'],
      ['redstone_signal', ['コントローラーが受けているレッドストーン信号強度 0〜15', 'Redstone signal received by the controller (0–15)'], 'redstone_signal > 0'],
    ]
  },
  {
    cat: ['機械の状態', 'Machine state'], items: [
      ['tier', ['機械の Tier。完了時の出力では開始時の値を使用', 'Machine tier. Outputs on completion use the value from the start'], 'tier * 10'],
      [['tier.<部品>', 'tier.<component>'], ['部品ごとの Tier（マッピングの component）', 'Tier per component (the mapping\'s component)'], 'tier.casing >= 2', 'tier.casing'],
      ['is_running', ['稼働中なら 1', '1 while running'], 'is_running * 15'],
      ['is_waiting', ['出力先が満杯で待機中なら 1', '1 while waiting because outputs are full'], 'is_waiting == 1'],
      ['progress', ['現在のレシピの進行度 0.0〜1.0（progress_percent も同じ）', 'Progress of the current recipe, 0.0–1.0 (progress_percent is the same)'], 'progress > 0.5'],
      ['recipe_tick', ['現在のレシピを開始してからの tick', 'Ticks since the current recipe started'], 'recipe_tick > 100'],
      ['progress_tick', ['現在のレシピの進捗の生 tick 値', 'Raw tick progress of the current recipe'], 'progress_tick % 20 == 0'],
      ['recipe_count', ['処理したレシピの累計（count_recipe、recipeprocessed も同じ）', 'Total recipes processed (count_recipe and recipeprocessed are the same)'], 'min(100, floor(sqrt(recipe_count) * 5))'],
      ['recipe_types_count', ['処理したレシピの種類数（count_recipe_type、count_recipe_types、recipeprocessedtype も同じ）', 'Recipe types processed (count_recipe_type, count_recipe_types, and recipeprocessedtype are the same)'], 'recipe_types_count'],
      ['timeplaced', ['設置してからの tick', 'Ticks since placed'], 'timeplaced > 24000'],
      ['timecontinue', ['連続稼働している tick', 'Ticks running continuously'], 'timecontinue > 1200'],
      ['redstone', ['機械が出力しているレッドストーン信号の最大強度', 'Highest redstone signal emitted by the machine'], 'redstone'],
      ['redstone_input', ['レッドストーン入力ポートが受けている信号の最大強度 0〜15', 'Highest signal received by redstone input ports (0–15)'], 'redstone_input >= 8'],
      ['batch', ['現在のバッチサイズ。数量には自動で掛かるため掛けないこと（batch_size、current_batch も同じ）', 'Current batch size. Applied to amounts automatically; do not multiply again (batch_size and current_batch are the same)'], 'batch > 1'],
      ['speed_multi', ['速度倍率。duration に書くと二重に掛かる（speed_multiplier、multiplier_speed も同じ）', 'Speed multiplier. Writing it in duration applies it twice (speed_multiplier and multiplier_speed are the same)'], '100 * speed_multi'],
      ['energy_multi', ['エネルギー倍率。レシピの energy に書くと適用される（energy_multiplier、multiplier_energy も同じ）', 'Energy multiplier. Takes effect when written in a recipe\'s energy (energy_multiplier and multiplier_energy are the same)'], '100 * energy_multi'],
      ['slice_count', ['構造の繰り返し層（repeat）の形成段数。複数ある場合は合計、ない場合は 0。完了時の出力では開始時の段数を使用', 'Formed count of repeating layers (repeat). Summed if multiple; 0 if none. Outputs on completion use the count from the start'], '1 + 0.5 * (slice_count - 1)'],
      [["slice_count('名前')", "slice_count('name')"], ['名前で指定した繰り返し（層またはセット）の段数。未定義の名前は 0', 'Count of the named repeat (layer or set). 0 for an undefined name'], "slice_count('coil') * 2", "slice_count('"],
    ]
  },
  {
    cat: ['資源', 'Resources'], note: ['名前は 7 種類（item / fluid / gas / energy / mana / essentia / vis）で共通。K は種類名に読み替える', 'Shared across all 7 resource types (item, fluid, gas, energy, mana, essentia, vis). Replace K with the type'],
    items: [
      ['K', ['現在の保有量（K_stored も同じ）', 'Current stored amount (K_stored is the same)'], 'energy', 'energy'],
      ['K_max', ['容量（K_capacity も同じ）', 'Capacity (K_capacity is the same)'], 'energy_max', 'energy_max'],
      ['K_f', ['空き容量（K_free、K_space も同じ）', 'Free capacity (K_free and K_space are the same)'], 'fluid_f', 'fluid_f'],
      ['K_p', ['充填率 0.0〜1.0（K_percent も同じ）。energy と energy_p は power、power_p とも書ける', 'Fill ratio 0.0–1.0 (K_percent is the same). energy and energy_p also accept power and power_p'], 'floor(1000 * (1.0 + energy_p * 0.5))', 'energy_p'],
      ['K_in / K_out', ['搬入側・搬出側の量（item / fluid / gas のみ）', 'Amount on the input / output side (item, fluid, and gas only)'], 'item_out', 'item_out'],
      [['fluid("名前")', 'fluid("name")'], ['指定した液体の量。gas、essentia、vis も同じ', 'Amount of the named fluid. gas, essentia, and vis work the same'], 'fluid("water") >= 1000', 'fluid("water")'],
      ['item("ID")', ['指定したアイテムの個数。item_in、item_f_out なども利用可能', 'Count of the specified item. item_in, item_f_out, and similar variants are also available'], 'item("minecraft:coal")', 'item("minecraft:coal")'],
      ['energy_per_tick', ['稼働中の perTick エネルギー入力の合計', 'Sum of active perTick energy inputs'], 'energy_per_tick'],
      ['item_slot_empty()', ['空きスロット数（item_slot() は合計スロット数）', 'Empty slot count (item_slot() returns total slots)'], 'item_slot_empty() > 0', 'item_slot_empty()'],
    ]
  },
  {
    cat: ['数学', 'Math'], items: [
      ['min(a, b, …)', ['最小値。上限を設けたいときに使う', 'Minimum value. Use it to set an upper limit'], 'min(64, tier * 8)', 'min('],
      ['max(a, b, …)', ['最大値。下限を設けたいときに使う', 'Maximum value. Use it to set a lower limit'], 'max(20, 200 - tier * 30)', 'max('],
      ['clamp(v, lo, hi)', ['v を lo〜hi の範囲に収める', 'Clamps v between lo and hi'], 'clamp(floor(energy / 10000), 1, 8)', 'clamp('],
      ['floor(x) ceil(x) round(x)', ['切り捨て・切り上げ・四捨五入', 'Round down, up, and to nearest'], 'floor(tier * 1.5)', 'floor('],
      ['abs sqrt cbrt pow', ['絶対値・平方根・立方根・累乗', 'Absolute value, square root, cube root, power'], 'sqrt(recipe_count)', 'sqrt('],
      ['log(x) ln(x) log10(x)', ['自然対数・常用対数。log(x, b) は底 b。x <= 0 なら 0', 'Natural and base-10 logarithm. log(x, b) uses base b. Returns 0 when x <= 0'], 'log(8, 2)', 'log('],
      ['sin cos tan atan2 …', ['三角関数（ラジアン）。rad()、deg() で変換', 'Trigonometric functions (radians). Convert with rad() and deg()'], '1 + floor(sin(day * 0.1) * 3)', 'sin('],
      ['pi e', ['円周率とネイピア数', 'π and Euler\'s number'], '2 * pi * tier', 'pi'],
      ['sign(x) exp(x)', ['符号（-1、0、1）・e の x 乗', 'Sign (-1, 0, 1) and e to the power of x'], 'sign(var(\'heat\'))', 'sign('],
      ['fact combi perm tetrate', ['階乗・組み合わせ・順列・指数タワー', 'Factorial, combinations, permutations, power tower'], 'combi(tier, 2)', 'combi('],
    ]
  },
  {
    cat: ['乱数', 'Randomness'], note: ['random() と chance() は 1 回の実行中は同じ値を返す。tick ごとに変える場合は tick を式に混ぜる', 'random() and chance() return the same value throughout one run. Include tick in the expression to vary per tick'],
    items: [
      ['random()', ['0 以上 1 未満。隣接座標とも独立', '0 (inclusive) to 1 (exclusive). Independent of neighboring coordinates'], '1 + floor(random() * 3)', 'random()'],
      ['noise(scale)', ['近い座標ほど近い値を返す。塊で生成したいときに使う', 'Returns similar values for nearby coordinates. Use for clustered generation'], 'noise(8) > 0.6', 'noise('],
      ['chance(x)', ['確率 x で 1、それ以外は 0', '1 with probability x, otherwise 0'], 'chance(0.1 + tier * 0.05) ? 1 : 0', 'chance('],
      ['random_seed', ['random() と chance() の評価シード（seed も同じ）', 'Evaluation seed for random() and chance() (seed is the same)'], 'random_seed % 2'],
      ['world_seed', ['ワールドシード', 'World seed'], 'world_seed % 3'],
    ]
  },
  {
    cat: ['周囲の判定', 'Surrounding checks'], note: ['結果は最大 20 tick（1 秒）キャッシュされる', 'Results are cached for up to 20 ticks (1 second)'],
    items: [
      [['count_blocks(距離, ID…)', 'count_blocks(distance, ID…)'], ['周囲の指定ブロックを数える。距離は最大 16', 'Counts matching blocks nearby (max distance 16)'], '1 + floor(count_blocks(2, "minecraft:water") / 4)', 'count_blocks('],
      ['can_see_sky(ID…)', ['空が見えるか判定。指定した ID（ガラスなど）は透過扱い', 'Checks sky visibility. Specified IDs (such as glass) count as transparent'], 'can_see_sky("minecraft:glass")', 'can_see_sky('],
      ['can_see_void(ID…)', ['真下が奈落か判定', 'Checks whether the void is straight below'], 'can_see_void()', 'can_see_void('],
    ]
  },
  {
    cat: ['変数と NBT', 'Variables and NBT'], items: [
      [["var('名前')", "var('name')"], ['機械の変数を読む。構造の variables で宣言した変数のみ対象', 'Reads a machine variable (only variables declared in the structure\'s variables)'], "var('heat') > 80", "var('"],
      [["var('名前') = 値", "var('name') = value"], ['変数へ代入（+= -= *= /= も可）。onStart、onComplete、periodic のみ', 'Assigns a value (+= -= *= /= supported). Only in onStart, onComplete, and periodic'], "var('heat') += 10"],
      [["nbt('キー')", "nbt('key')"], ['機械本体の NBT を読む。ドットで階層を指定', 'Reads the machine\'s own NBT. Use dots for nested keys'], "nbt('customData.heat') < 500", "nbt('"],
      [["nbt('記号', 'キー')", "nbt('symbol', 'key')"], ['構造内の記号の位置にあるブロックの NBT', 'Reads NBT of the block at a structure symbol'], "nbt('S', 'stored_power') > 0"],
      [["has_nbt('キー')", "has_nbt('key')"], ['指定キーが存在するか判定', 'Checks whether the key exists'], "has_nbt('heat') && nbt('heat') <= 100", "has_nbt('"],
    ]
  },
  {
    cat: ['型サフィックス（NBT に書く数値）', 'Type suffixes (numbers written to NBT)'], items: [
      ['3b', 'byte', "nbt('flag') = 1b"], ['3s', 'short', "nbt('lvl') = 3s"], ['3i', 'int', "nbt('uses') = 3i"],
      ['3L', ['long（大文字のみ）', 'long (uppercase only)'], "nbt('t') = 100L"], ['3.0f', 'float', "nbt('r') = 0.5f"], ['3.0d', 'double', "nbt('r') = 0.5d"],
    ]
  },
  {
    cat: ['構造 IO のパターン内専用', 'Structure IO patterns only'], items: [
      ['cell_x cell_y cell_z', ['アンカーからそのセルまでのオフセット。それ以外では 0', 'Offset from the anchor to the cell (0 elsewhere)'], 'cell_y > 2', 'cell_y'],
    ]
  },
  // forEach is not an expression: these are the recipe's forEach keys, so a click copies the example instead of inserting it (ins === false).
  {
    cat: ['素材ごとに展開（forEach）', 'One recipe per material (forEach)'], note: ['レシピの forEach キー。式の欄ではなく、高度な設定の「素材ごとに展開（forEach）」に記述する。項目をクリックすると例をコピーする', 'Recipe forEach keys. Enter these under Advanced settings > "One recipe per material (forEach)", not in an expression field. Click an item to copy its example'],
    items: [
      ['{m}', ['変数。forEach のキーが変数名となり、レシピ文字列中の {m} が値に置換される。"{t}" 単体の文字列で値が数値なら数値型になる（"duration": "{t}"）', 'A variable whose name is a forEach key. {m} inside recipe strings is replaced with the value. A standalone string like "{t}" with a numeric value becomes a number ("duration": "{t}")'], '"inputs": [ { "ore": "ingot{m}" } ]', false],
      ['"ingot*"', ['鉱石辞書パターン。一致したすべての名前で展開する。{m} には ingotIron のような名前そのものが入る', 'An Ore Dictionary pattern. Expands over every matching name; {m} receives the full name, such as ingotIron'], '"forEach": { "m": "ingot*" }', false],
      ['{ "material": "ingot*" }', ['一致した名前の * 部分のみを抽出する（* はちょうど 1 つ）。{m} には Iron などが入る', 'Extracts only the part matched by * (must contain exactly one *). {m} receives Iron, for example'], '"forEach": { "m": { "material": "ingot*" } }', false],
      ['["Iron", "Gold"]', ['値のリスト。記述順に展開する（数値も可）。変数を複数書くとすべての組み合わせを生成する', 'A list of values, expanded in order (numbers work too). Multiple variables generate every combination'], '"forEach": { "m": ["Iron", "Gold"], "t": [1, 2] }', false],
      ['except', ['除外する値のリスト。組み合わせのいずれかの値が該当すると、そのレシピは生成されない', 'List of values to exclude. A combination is skipped if any of its values matches'], '"except": ["Iron"]', false],
      ['overrides', ['値ごとの上書き設定。for に値（単体またはリスト）を指定し、他のキーでレシピを上書きする。複数一致した場合は後の要素が優先される', 'Per-value overrides. Set for to a value (or list) and add keys to override the recipe. If multiple entries match, the later one wins'], '"overrides": [ { "for": ["Gold", "Platinum"], "duration": 400 } ]', false],
      [['名前 <registryName>_<値>', 'Name <registryName>_<value>'], ['生成されるレシピ名。値の大文字小文字は維持し、空白は _ に変換、記号は除去する。複数変数は記述順に _ で連結する（press_plate_Gold、r_Iron_2）', 'Generated recipe name. Values keep their case, spaces become _, and symbols are removed. Multiple variables join with _ in order (press_plate_Gold, r_Iron_2)'], 'press_plate_Gold', false],
      ['abstract + parent', ['abstract な親に forEach を書き、子が parent で継承すると、子ごとに子の名前で展開される。forEach・except・overrides も継承される。abstract なレシピ自体は読み込まれない', 'Write forEach on an abstract parent and inherit it with parent: each child expands under its own name. forEach, except, and overrides are inherited. The abstract recipe itself is not loaded'], '{ "registryName": "base", "abstract": true, "forEach": { … } }', false],
    ]
  },
];
for (const g of DICT) for (const [n, d] of g.items) if (typeof n === 'string' && /^[a-z_]\w*$/.test(n)) VAR_DESC[n] = VAR_DESC[n] || d;

// What each expression field means, shown at the top of the dictionary while the field has focus.
const FIELD_INFO = {
  duration: {
    t: ['duration（作業量）', 'duration (amount of work)'], when: ['レシピ開始時に 1 回。構造が durationPolicy: perTick なら毎 tick', 'Once when the recipe starts. Every tick if the structure sets durationPolicy: perTick'],
    tips: [['時間ではなく作業量。機械の速度倍率で割られる', 'Work, not time. Divided by the machine\'s speed multiplier'], ['speed_multi を書くと二重に掛かる', 'Writing speed_multi applies it twice'], ['NEI は機械に依存する式をそのまま表示する', 'NEI shows machine-dependent expressions as written']],
    ex: ['max(20, floor(200 / (1.0 + tier * 0.2)))', '200 - tier * 20']
  },
  amountIn: {
    t: ['入力数量', 'Input amount'], when: ['消費時（perTick なら毎 tick、それ以外はレシピ開始時）', 'When consumed (every tick for perTick, otherwise at the start)'],
    tips: [['バッチは自動で掛かるため batch を掛けないこと', 'Batch size is applied automatically. Do not multiply by batch'], ['小数は切り捨て、負の値は 0', 'Decimals are truncated; negative values become 0']],
    ex: ['tier * 10 + 5', 'energy_p < 0.2 ? 2 : 1']
  },
  amountOut: {
    t: ['出力数量', 'Output amount'], when: ['レシピ開始時に決定し、完了時に出力（perTick なら毎 tick）。Tier などの性能は開始時の値で固定', 'Decided when the recipe starts and output on completion (every tick for perTick). Tier and other stats are fixed at the start'],
    tips: [['処理途中で Tier を上げても、出力は開始時の Tier で計算される', 'Raising the tier midway does not change the output'], ['random() はバッチ回数ぶん抽選して合計する', 'random() is rolled once per batch item and summed'], ['小数は切り捨て、負の値は 0', 'Decimals are truncated; negative values become 0']],
    ex: ['tier + 1', 'chance(0.1 + tier * 0.05) ? 1 : 0', 'min(100, floor(sqrt(recipe_count) * 5))', 'moon_phase == 0 ? 2 : 1']
  },
  blockIn: {
    t: ['ブロック入力の必要数', 'Blocks needed'], when: ['レシピ開始時（perTick なら毎 tick）', 'When the recipe starts (every tick for perTick)'],
    tips: [['指定記号のセルから対象ブロックを見つけた順にこの数だけ使用する', 'Uses this many matching cells of the symbol, in the order found'], ['バッチは自動で掛かる', 'Batch size is applied automatically'], ['小数は切り捨て、負の値は 0', 'Decimals are truncated; negative values become 0']],
    ex: ['1', 'tier']
  },
  blockOut: {
    t: ['ブロック出力の配置数', 'Blocks placed'], when: ['レシピ開始時に決定し、完了時に配置（perTick なら毎 tick）', 'Decided when the recipe starts and placed on completion (every tick for perTick)'],
    tips: [['配置できるセルが足りない場合は開始しない。「任意」設定時は置ける分だけ配置する', 'With too few cells, the recipe does not start. With Optional enabled, it places as many as fit'], ['バッチは自動で掛かる', 'Batch size is applied automatically']],
    ex: ['1', 'tier']
  },
  structIn: {
    t: ['構造 IO 入力の一致箇所数', 'Structure IO matches needed'], when: ['レシピ開始時（perTick なら毎 tick）', 'When the recipe starts (every tick for perTick)'],
    tips: [['アンカー記号の各ブロックに構造 IO を重ね、全セルが一致する箇所を数える', 'Places the structure IO over each block of the anchor symbol and counts spots where every cell matches'], ['バッチは自動で掛かる', 'Batch size is applied automatically']],
    ex: ['1', 'tier']
  },
  structOut: {
    t: ['構造 IO 出力の生成箇所数', 'Structure IO placements'], when: ['レシピ開始時に決定し、完了時に生成（perTick なら毎 tick）', 'Decided when the recipe starts and generated on completion (every tick for perTick)'],
    tips: [['機械を破壊する箇所は除外される。不足する場合は開始しない', 'Spots that would break the machine are skipped. With too few spots, the recipe does not start'], ['バッチは自動で掛かる', 'Batch size is applied automatically']],
    ex: ['1', 'tier']
  },
  redstoneIn: {
    t: ['レッドストーン入力強度', 'Redstone input strength'], when: ['レシピ開始時（稼働中ずっとの場合は毎 tick）', 'When the recipe starts (every tick when set to while running)'],
    tips: [['レッドストーン入力ポートの最大信号強度と比較する（0〜15 に収める）', 'Compared against the strongest signal on redstone input ports (clamped to 0–15)'], ['バッチは掛からない', 'Batch size does not apply'], ['ポート番号を指定すると、その番号のポートのみ参照する', 'Specifying a port index checks only ports with that index']],
    ex: ['8', 'tier * 3']
  },
  redstoneOut: {
    t: ['レッドストーン出力強度', 'Redstone output strength'], when: ['レシピ開始時に決定', 'Decided when the recipe starts'],
    tips: [['0〜15 の範囲に収める', 'Clamped to 0–15'], ['バッチは掛からない', 'Batch size does not apply'], ['構造のレッドストーン出力と重なった場合は強い方が優先される', 'If a structure redstone output also targets the port, the stronger signal wins']],
    ex: ['15', 'tier * 4']
  },
  energy: {
    t: ['エネルギー・マナの量', 'Energy or mana amount'], when: ['入出力の種別と perTick 設定で決まる', 'Depends on input/output type and perTick setting'],
    tips: [['単位は実 tick ではなく作業量。速い機械ほど 1 tick あたりに多く消費する', 'Counted per unit of work, not real ticks. Faster machines consume more per tick'], ['構造の energyMultiplier は、ここに energy_multi を書いた場合のみ有効', 'The structure\'s energyMultiplier takes effect only if you write energy_multi here']],
    ex: ['100 * energy_multi', '100 * speed_multi', '100 / speed_multi', '100 * tier ^ 2']
  },
  chance: { t: ['確率', 'Chance'], when: ['判定時。性能は開始時の値を使用', 'When rolled (uses machine stats from the start)'], tips: [['0〜1 の小数で指定（0.25 で 25%）', 'Write a decimal from 0 to 1 (0.25 is 25%)']], ex: ['0.1 + tier * 0.05', 'is_raining ? 0.5 : 0.1'] },
  cond: {
    t: ['条件式', 'Condition expression'], when: ['レシピ開始時および稼働中の毎 tick', 'When the recipe starts, and every tick while running'],
    tips: [['0 以外なら条件を満たす', 'Any nonzero value passes'], ['比較は ==（= は代入）', 'Compare with == (= assigns)'], ['count_blocks などは最大 20 tick 遅延する', 'count_blocks and similar functions lag up to 20 ticks']],
    ex: ['is_night == 1', 'day % 28 == 0', "has_nbt('heat') && nbt('heat') <= 100", "var('heat') < 100", 'energy > 1000']
  },
  speed: { t: ['速度倍率', 'Speed multiplier'], when: ['稼働中の毎 tick', 'Every tick while running'], tips: [['speed_multi 自身は参照不可（循環して 1.0 になる）', 'Cannot reference speed_multi itself (loops and returns 1.0)']], ex: ['1 + tier * 0.25', "1 + var('heat') / 100", 'tier'] },
  energyMul: { t: ['エネルギー倍率', 'Energy multiplier'], when: ['レシピが energy_multi を参照したとき', 'When a recipe references energy_multi'], tips: [['レシピ側の energy に energy_multi を書かないと効果がない', 'Has no effect unless the recipe\'s energy uses energy_multi']], ex: ['1 + tier * 0.5'] },
  batch: { t: ['バッチサイズ', 'Batch size'], when: ['レシピ開始時', 'When a recipe starts'], tips: [['入出力量は自動でバッチ倍になる', 'Input and output amounts are multiplied by batch automatically'], ['自分自身は参照不可', 'Cannot reference itself']], ex: ['clamp(floor(energy / 10000), 1, 8)', 'tier'] },
  signal: {
    t: ['レッドストーン信号強度', 'Redstone signal'], when: ['2 tick ごと（停止中も評価）', 'Every 2 ticks (evaluated even while stopped)'], tips: [['切り捨てて 0〜15 の範囲に収める', 'Truncated and clamped to 0–15'], ['redstone を参照しても循環しない', 'Referencing redstone does not loop']],
    ex: ['is_running * 15', 'floor(energy_p * 15)', "var('heat') > 80 ? 15 : 0", 'is_waiting * 15']
  },
  action: {
    t: ['変数の代入', 'Variable assignment'], when: ['onStart: 開始後 / onComplete: 出力後 / periodic: interval ごと（停止中も実行）', 'onStart: after start / onComplete: after outputs / periodic: every interval (runs even while stopped)'],
    tips: [["左辺は var('名前')", "Left side must be var('name')"], ['構造の variables で宣言した名前のみ有効。未宣言の名前は無視される', 'Only names declared in the structure\'s variables are valid. Undeclared names are ignored'], ['値は数値のみ', 'Values must be numbers']],
    ex: ["var('heat') += 10", "var('heat') = max(0, var('heat') - 1)", "var('stage') = (var('stage') % 4) + 1"]
  },
  nbt: {
    t: ['NBT の代入', 'NBT assignment'], when: ['出力時（性能は開始時の値を使用）', 'On output (uses machine stats from the start)'],
    tips: [['数値には型サフィックスを付ける（3i、3s など）', 'Add a type suffix to numbers (such as 3i, 3s)'], ['照合が「完全一致」のときは、= で数値・文字列を代入する式のみでタグを生成する', 'With exact matching, only = assignments with numbers or strings build the tag']],
    ex: ["nbt('display.Name') = 'Ticket'", "nbt('uses') = 3i", "nbt('stage') += 1"]
  },
  nbtItemIn: {
    t: ['アイテムの NBT の条件と代入', 'Item NBT conditions and assignments'], when: ['条件: 開始前の照合 / 代入: 消費したあと', 'Conditions: checked before the start / assignments: after consuming'],
    tips: [["nbt('キー') はスロットのアイテムの NBT を読む", "nbt('key') reads the item in the slot"], ['条件の行がすべて成り立つと受け付ける。NBT のないアイテムは空の NBT として調べる', 'The item is accepted when every condition line holds. Items without NBT are treated as having empty NBT'], ['代入の行は条件にならない。スロットに残ったアイテムへ書き込む', 'Assignments are not conditions. They write to the remaining items in the slot']],
    ex: ["nbt('uses') < 3", "!has_nbt('owner')", "nbt('uses') += 1"]
  },
  nbtBlockIn: {
    t: ['ブロックの NBT の条件と代入', 'Block NBT conditions and assignments'], when: ['条件: 開始前の照合 / 代入: レシピ開始時', 'Conditions: matched before the start / assignments: when the recipe starts'],
    tips: [["nbt('キー') は対象ブロックの NBT を読む", "nbt('key') reads the target block's NBT"], ['条件の行がすべて成り立つと一致する', 'The block matches when every condition line holds'], ['代入の行は値の大小を調べない。足りるかどうかは >= の行で調べる', 'Assignments do not check the amount. Check whether there is enough with a >= line']],
    ex: ["nbt('energy') >= 1000", "!has_nbt('owner')", "nbt('energy') -= 1000"]
  },
  nbtBlockOut: {
    t: ['設置するブロックの NBT', 'NBT of the placed block'], when: ['出力時（性能は開始時の値を使用）', 'On output (uses machine stats from the start)'],
    tips: [['+= などは、その位置にあったブロックの値に足す。入力で消費したブロックは開始時の値を使う', '+= and similar operators add to the value of the block that was in the cell. A block consumed by an input uses its value from when the recipe started'], ["nbt('記号', 'キー') で別の位置のブロックを読める", "nbt('symbol', 'key') reads a block elsewhere in the structure"]],
    ex: ["nbt('energy') = 1000", "nbt('energy') += 1000", "nbt('energy') = nbt('C', 'energy')"]
  },
};

// The "what do you want to do" tab. apply(obj, file) edits the selected recipe or structure; null = example only.
const firstOut = r => (r.outputs || []).find(o => ['item', 'fluid', 'gas', 'ore'].includes(ioType(o))) || ((r.outputs = r.outputs || []).push({ item: '', amount: 1 }), r.outputs.at(-1));
const baseNum = (v, d) => (typeof v === 'number' ? v : d);
const energyIn = r => (r.inputs || []).find(o => ioType(o) === 'energy') || ((r.inputs = r.inputs || []).push({ energy: 100, perTick: true }), r.inputs.at(-1));
const pushTo = (o, k, v) => { if (o[k] != null && !Array.isArray(o[k])) o[k] = [o[k]]; (o[k] = o[k] || []).push(v); };
const C_AMOUNT = ['数量の変更', 'Changing amounts'], C_TIME = ['時間とエネルギー', 'Time and energy'], C_COND = ['稼働条件', 'Operating conditions'],
  C_CHANCE = ['確率と追加出力', 'Chance and bonuses'], C_INPUT = ['材料', 'Ingredients'], C_BLOCK = ['ブロック', 'Blocks'], C_VAR = ['機械の変数', 'Machine variables'],
  C_SPEED = ['速度と性能', 'Speed and performance'], C_FE = ['素材ごとに展開', 'One recipe per material'], C_RS = ['レッドストーン', 'Redstone'], C_EXT = ['外部接続', 'External connections'];
const COOKBOOK = [
  {
    cat: C_AMOUNT, kind: 'recipe', t: ['Tier が高いほど出力を増やす', 'More output at higher tiers'], d: ['最初の出力数量を Tier に比例させる。', 'Makes the first output proportional to the tier.'], json: '"amount": "tier * 2"',
    apply: r => { const o = firstOut(r); o.amount = `tier * ${baseNum(o.amount, 1)}`; }
  },
  {
    cat: C_AMOUNT, kind: 'recipe', t: ['使うほど出力を増やす（上限つき）', 'Output grows with use (with a cap)'], d: ['初めは伸びが速く、徐々に緩やかになる。min で上限を設ける。', 'Grows fast at first, then slows. min sets the cap.'], json: '"amount": "min(8, 1 + floor(sqrt(recipe_count) / 4))"',
    apply: r => { const o = firstOut(r); const n = baseNum(o.amount, 1); o.amount = `min(${n * 8}, ${n} + floor(sqrt(recipe_count) / 4))`; }
  },
  {
    cat: C_AMOUNT, kind: 'recipe', t: ['エネルギーが満タンに近いほどボーナス', 'Bonus when the energy buffer is nearly full'], d: ['充填率 0% で 1 倍、100% で 1.5 倍。', '1x at 0% full, 1.5x at 100%.'], json: '"amount": "floor(1000 * (1.0 + energy_p * 0.5))"',
    apply: r => { const o = firstOut(r); o.amount = `floor(${baseNum(o.amount, 1)} * (1.0 + energy_p * 0.5))`; }
  },
  {
    cat: C_AMOUNT, kind: 'recipe', t: ['周囲の水が多いほど増やす', 'More output with more water nearby'], d: ['半径 2 の水を数える。カウント系関数は最大 1 秒遅延する。', 'Counts water within 2 blocks. Counting functions lag up to a second.'], json: '"amount": "1 + floor(count_blocks(2, \\"minecraft:water\\") / 4)"',
    apply: r => { const o = firstOut(r); o.amount = `${baseNum(o.amount, 1)} + floor(count_blocks(2, "minecraft:water") / 4)`; }
  },
  {
    cat: C_AMOUNT, kind: 'recipe', t: ['満月の夜は 2 倍', 'Double on full-moon nights'], d: ['moon_phase は 0 が満月。', 'moon_phase 0 is the full moon.'], json: '"amount": "moon_phase == 0 ? 2 : 1"',
    apply: r => { const o = firstOut(r); const n = baseNum(o.amount, 1); o.amount = `moon_phase == 0 ? ${n * 2} : ${n}`; }
  },
  {
    cat: C_TIME, kind: 'recipe', t: ['Tier が高いほど速く終わらせる', 'Finish sooner at higher tiers'], d: ['作業量を Tier で減らし、下限を 20 にする。speed_multi は書かない。', 'Reduces work by tier, with a minimum of 20. Do not write speed_multi.'], json: '"duration": "max(20, floor(200 / (1.0 + tier * 0.2)))"',
    apply: r => { r.duration = `max(20, floor(${baseNum(r.duration, 200)} / (1.0 + tier * 0.2)))`; }
  },
  {
    cat: C_TIME, kind: 'recipe', t: ['速い機械ほど消費エネルギーを増やす', 'Faster machines consume more energy'], d: ['1 回あたりの総消費量が速度倍率に比例する。', 'Total energy per run scales with the speed multiplier.'], json: '{ "energy": "100 * speed_multi", "perTick": true }',
    apply: r => { const o = energyIn(r); o.energy = `${baseNum(o.energy, 100)} * speed_multi`; }
  },
  {
    cat: C_TIME, kind: 'recipe', t: ['構造ごとにエネルギー倍率を変える', 'Set an energy multiplier per structure'], d: ['構造の energyMultiplier を有効にするには、レシピに energy_multi を書く。', 'Write energy_multi in the recipe to enable the structure\'s energyMultiplier.'], json: '{ "energy": "100 * energy_multi", "perTick": true }',
    apply: r => { const o = energyIn(r); o.energy = `${baseNum(o.energy, 100)} * energy_multi`; }
  },
  {
    cat: C_COND, kind: 'recipe', t: ['夜のみ稼働させる', 'Run only at night'], d: ['条件は開始時と稼働中の毎 tick に判定する。満たさなくなると既定では一時停止する。', 'Conditions are checked at the start and every tick while running. By default the recipe pauses when one fails.'], json: '{ "expression": "is_night == 1" }',
    apply: r => pushTo(r, 'conditions', { expression: 'is_night == 1' })
  },
  { cat: C_COND, kind: 'recipe', t: ['雨の日のみ稼働させる', 'Run only in rain'], d: ['rain / thunder / clear から指定する。', 'rain / thunder / clear.'], json: '{ "weather": "rain" }', apply: r => pushTo(r, 'conditions', { weather: 'rain' }) },
  { cat: C_COND, kind: 'recipe', t: ['ネザーのみで稼働させる', 'Run only in the Nether'], d: ['ディメンション ID で指定する。', 'Given by dimension ID.'], json: '{ "dimension": -1 }', apply: r => pushTo(r, 'conditions', { dimension: -1 }) },
  {
    cat: C_COND, kind: 'recipe', t: ['空が見えるときのみ稼働させる', 'Run only under open sky'], d: ['ガラスを透過させる場合は can_see_sky("minecraft:glass") を使う。', 'To see through glass, use can_see_sky("minecraft:glass").'], json: '{ "expression": "can_see_sky == 1" }',
    apply: r => pushTo(r, 'conditions', { expression: 'can_see_sky == 1' })
  },
  {
    cat: C_COND, kind: 'recipe', t: ['雨または雷雨で稼働させる（OR 条件）', 'Run in rain or thunderstorm (OR)'], d: ['条件を並べると「かつ」になる。「または」は or で囲む。', 'Listed conditions mean "and". Wrap them in or for "or".'], json: '{ "or": [ { "weather": "rain" }, { "weather": "thunder" } ] }',
    apply: r => pushTo(r, 'conditions', { or: [{ weather: 'rain' }, { weather: 'thunder' }] })
  },
  {
    cat: C_COND, kind: 'recipe', t: ['高 Tier 部品でのみ稼働させる', 'Run only with high-tier components'], d: ['部品ごとの Tier を要求する。部品名は構造のマッピングで定義する。', 'Requires a tier per component. Components come from the structure\'s mappings.'], json: '"tiers": { "casing": 2 }',
    apply: (r, f) => { const c = componentsForGroup(recipeGroupOf(f, r))[0]; if (!c) throw new Error(t('cookNoComponent')); (r.tiers = r.tiers || {})[c] = 2; }
  },
  {
    cat: C_CHANCE, kind: 'recipe', t: ['10% の確率で追加出力する', '10% chance for a bonus output'], d: ['bonus ごとに 1 回抽選し、当たると outputs をすべて出す。', 'Each bonus decorator rolls once; a hit gives all of its outputs.'], json: '{ "bonus": { "chance": 0.1, "outputs": [ … ] } }',
    apply: r => pushTo(r, 'decorators', { bonus: { chance: 0.1, outputs: [{ item: '', amount: 1 }] } })
  },
  { cat: C_CHANCE, kind: 'recipe', t: ['一定確率で失敗させる', 'Fail with a set chance'], d: ['失敗すると何も出力されない（材料は消費済み）。', 'Produces nothing on failure (ingredients are already consumed).'], json: '{ "chance": 0.8 }', apply: r => pushTo(r, 'decorators', { chance: 0.8 }) },
  {
    cat: C_CHANCE, kind: 'recipe', t: ['候補から 1 つ抽選する', 'Pick one output from candidates'], d: ['設定した重みの比で抽選する。', 'Picked according to the ratio of weights.'], json: '{ "type": "weighted_random", "outputs": [ { "weight": 70, … }, { "weight": 30, … } ] }',
    apply: r => pushTo(r, 'decorators', { type: 'weighted_random', outputs: [{ weight: 70, item: '', amount: 1 }, { weight: 30, item: '', amount: 1 }] })
  },
  {
    cat: C_CHANCE, kind: 'recipe', t: ['Tier が高いほど確率を上げる', 'Higher chance at higher tiers'], d: ['確率にも式を使用できる。', 'Chances accept expressions too.'], json: '"chance": "0.1 + tier * 0.05"',
    apply: r => pushTo(r, 'decorators', { bonus: { chance: '0.1 + tier * 0.05', outputs: [{ item: '', amount: 1 }] } })
  },
  {
    cat: C_INPUT, kind: 'recipe', t: ['消費しない材料にする（触媒）', 'Use a non-consumed ingredient (catalyst)'], d: ['最初のアイテム入力を触媒（消費しない）に設定する。', 'Marks the first item input as a catalyst (not consumed).'], json: '{ "item": "…", "consume": false }',
    apply: r => { const o = (r.inputs || []).find(x => ioType(x) === 'item'); if (!o) throw new Error(t('cookNoItemInput')); o.consume = false; }
  },
  {
    cat: C_INPUT, kind: 'recipe', t: ['名前付きの紙のみ受け付ける', 'Accept only named paper'], d: ['NBT 照合を「完全一致」にし、タグを代入式で書く。', 'Set NBT matching to exact and write the tag as assignments.'], json: '{ "item": "minecraft:paper", "nbtMatch": "exact", "nbt": [ "nbt(\'display.Name\') = \'Ticket\'" ] }',
    apply: r => pushTo(r, 'inputs', { item: 'minecraft:paper', nbtMatch: 'exact', nbt: ["nbt('display.Name') = 'Ticket'"], consume: false })
  },
  {
    cat: C_BLOCK, kind: 'recipe', t: ['完了時に記号の位置へブロックを配置する', 'Place a block at a symbol on completion'], d: ['_（空気）に配置すると機械が崩れるため注意。', 'Placing on _ (air) breaks the machine.'], json: '{ "symbol": "D", "block": "minecraft:stone" }',
    apply: (r, f) => { const c = symbolsForGroup(recipeGroupOf(f, r)).find(x => x !== 'Q' && x !== '_'); if (!c) throw new Error(t('cookNoSymbol')); pushTo(r, 'outputs', { symbol: c, block: 'minecraft:stone', optional: true }); }
  },
  {
    cat: C_VAR, kind: 'recipe', t: ['稼働のたびに熱を蓄積する', 'Build up heat on every run'], d: ['構造側で heat を宣言しておく（構造側の「熱を持つ機械」を参照）。', 'Declare heat in the structure first (see "A machine that holds heat").'], json: '"onStart": "var(\'heat\') += 10"',
    apply: r => pushTo(r, 'onStart', "var('heat') += 10")
  },
  {
    cat: C_FE, kind: 'recipe', t: ['素材ごとに同じ形式のレシピを展開する', 'Make the same recipe for every material'], d: ['鉱石辞書の ingot* をすべて走査し、{m} に素材名（Iron など）を入れる。レシピ名は <registryName>_<値>（例: press_plate_Iron）。設定場所は「高度な設定」の「素材ごとに展開（forEach）」。', 'Runs over every ingot* in the ore dictionary and puts the material name (such as Iron) in {m}. Each recipe is named <registryName>_<value> (press_plate_Iron). Written under Advanced settings > "One recipe per material (forEach)".'],
    json: '"forEach": { "m": { "material": "ingot*" } },\n"inputs": [ { "ore": "ingot{m}" } ],\n"outputs": [ { "ore": "plate{m}" } ]',
    apply: r => { if (mergedRecipe(r).forEach) throw new Error(t('feAlready')); r.forEach = { m: { material: 'ingot*' } }; }
  },
  {
    cat: C_FE, kind: 'recipe', t: ['指定した素材リストで展開する', 'Expand over a custom value list'], d: ['値をリストで指定する。数値も使用でき、変数を複数にすると全組み合わせを生成する。', 'Specify values as a list. Numbers work too, and multiple variables generate every combination.'],
    json: '"forEach": { "m": ["Iron", "Gold"], "t": [1, 2] }',
    apply: r => { if (mergedRecipe(r).forEach) throw new Error(t('feAlready')); r.forEach = { m: ['Iron', 'Gold'] }; }
  },
  {
    cat: C_FE, kind: 'recipe', t: ['一部の素材を展開から除外する', 'Exclude specific materials'], d: ['except に除外する値を並べる。先に forEach の設定が必要。', 'List the values to skip in except. Requires forEach to be set first.'], json: '"except": ["Iron"]',
    apply: r => { if (!mergedRecipe(r).forEach) throw new Error(t('feNeed')); r.except = [...(Array.isArray(r.except) ? r.except : []), 'Iron']; }
  },
  {
    cat: C_FE, kind: 'recipe', t: ['素材ごとに作業量などを上書きする', 'Override duration or other fields per material'], d: ['overrides の for に値を書き、上書きするキーを添える。複数一致時は後の要素が優先。先に forEach の設定が必要。', 'Put the values in the for field of an overrides entry and add the keys to replace. Later entries win. Requires forEach to be set first.'],
    json: '"overrides": [ { "for": ["Gold", "Platinum"], "duration": 400 } ]',
    apply: r => { if (!mergedRecipe(r).forEach) throw new Error(t('feNeed')); pushTo(r, 'overrides', { for: ['Gold'], duration: 400 }); }
  },
  {
    cat: C_FE, kind: 'recipe', t: ['親レシピに forEach を書き、子ごとに展開する', 'Put forEach on a parent and expand per child'], d: ['親に "abstract": true と forEach を書き、子に "parent" を指定する。子ごとに子の名前で展開され、abstract な親自体は読み込まれない。', 'Give the parent "abstract": true and a forEach, and give each child a "parent". Each child expands under its own name. The abstract parent is not loaded.'],
    json: '{ "registryName": "base", "abstract": true, "forEach": { … } }', apply: null
  },
  { cat: C_SPEED, kind: 'structure', t: ['Tier が高いほど高速にする', 'Faster at higher tiers'], d: ['速度倍率は稼働中の毎 tick 計算される。', 'The speed multiplier is evaluated every tick while running.'], json: '"speedMultiplier": "1 + tier * 0.25"', apply: s => { s.speedMultiplier = '1 + tier * 0.25'; } },
  { cat: C_SPEED, kind: 'structure', t: ['エネルギー残量に応じてバッチ数を増やす', 'Larger batches with more energy'], d: ['10,000 ごとに 1 バッチ、最大 8。', '1 batch per 10,000 RF, up to 8.'], json: '"batchMax": "clamp(floor(energy / 10000), 1, 8)"', apply: s => { s.batchMax = 'clamp(floor(energy / 10000), 1, 8)'; } },
  { cat: C_SPEED, kind: 'structure', t: ['部品のブロックで Tier を決める', 'Tier from the component\'s material'], d: ['マッピングを「Tier 部品」にし、ブロックごとの Tier を設定する。', 'Make the mapping a tier component and give each block a tier.'], json: '"G": { "component": "glass", "tiers": { "minecraft:glass": 1, "minecraft:stained_glass:1": 2 } }', apply: null },
  {
    cat: C_VAR, kind: 'structure', t: ['熱を持つ機械（自然冷却あり）', 'A machine that holds heat (and cools down)'], d: ['heat を宣言し、1 秒ごとに 1 下げる。加熱はレシピの onStart で行う。', 'Declares heat and lowers it by 1 every second. Heat it in the recipe\'s onStart.'], json: '"variables": { "heat": 0 },\n"periodic": [ { "interval": 20, "actions": [ "var(\'heat\') = max(0, var(\'heat\') - 1)" ] } ]',
    apply: s => { (s.variables = s.variables || {}).heat = s.variables.heat ?? 0; (s.periodic = s.periodic || []).push({ interval: 20, actions: ["var('heat') = max(0, var('heat') - 1)"] }); }
  },
  {
    cat: C_VAR, kind: 'structure', t: ['過熱したら停止させる', 'Stop when too hot'], d: ['機械の稼働条件はレシピに関係なく機械全体を停止させる。', 'Machine conditions stop the whole machine, whatever the recipe.'], json: '"conditions": [ { "expression": "var(\'heat\') < 100" } ]',
    apply: s => pushTo(s, 'conditions', { expression: "var('heat') < 100" })
  },
  {
    cat: C_RS, kind: 'structure', t: ['稼働中のみレッドストーン信号を出力する', 'Emit redstone only while running'], d: ['レッドストーン出力ポート（redstone_output）を構造に配置しておく。', 'Put a redstone output port (redstone_output) in the structure.'], json: '"redstoneOutputs": [ { "signal": "is_running * 15" } ]',
    apply: s => (s.redstoneOutputs = s.redstoneOutputs || []).push({ signal: 'is_running * 15' })
  },
  {
    cat: C_RS, kind: 'structure', t: ['高温時のみ赤いポートから出力する', 'Emit from the red port only when hot'], d: ['上から順に評価し、最初に一致した 1 つを適用する。', 'The first matching entry from the top is used.'], json: '{ "signal": "var(\'heat\') > 80 ? 15 : 0", "color": "red" }',
    apply: s => (s.redstoneOutputs = s.redstoneOutputs || []).unshift({ signal: "var('heat') > 80 ? 15 : 0", color: 'red' })
  },
  { cat: C_RS, kind: 'structure', t: ['エネルギー残量を信号強度で出力する', 'Show stored energy as signal strength'], d: ['満タンで 15 を出力する。', 'Outputs 15 when full.'], json: '{ "signal": "floor(energy_p * 15)" }', apply: s => (s.redstoneOutputs = s.redstoneOutputs || []).push({ signal: 'floor(energy_p * 15)' }) },
  { cat: C_EXT, kind: 'structure', t: ['外部からパイプで搬入する', 'Feed in from outside with pipes'], d: ['既定ではポートは内側のみを向く。固定したい記号は両方のリストに入れる。', 'Ports face inward by default. Add any pinned symbol to both lists.'], json: '"externalPorts": ["I"], "inputOnly": ["I"]', apply: null },
];
// Things people try that the format does not do, with what to do instead.
const CANNOT = [
  [['機械間で変数を共有する', 'Share variables between machines'], ["var('net', 'x') 形式は予約済みのためエラーになる。現在は機械ごとに独立している。", "var('net', 'x') is reserved and causes an error. Variables are currently per-machine."]],
  [['tick ごとに変わる乱数を使う', 'Random numbers that change every tick'], ['random() と chance() は 1 回の実行中ずっと同じ値を返す。tick を式に混ぜる。', 'random() and chance() keep one value per run. Include tick in the expression.']],
  [['完了時の Tier で出力数量を決める', 'Set amounts by the tier at completion'], ['出力数量は開始時の性能で確定する。途中で組み替えても変化しない。', 'Output amounts are fixed using machine stats at the start. Rebuilding midway changes nothing.']],
  [['duration を速度倍率で調整する', 'Adjust duration by the speed multiplier'], ['speed_multi は自動で適用される。式に書くと二重に掛かる。', 'speed_multi applies automatically. Writing it applies it twice.']],
  [['未宣言の変数へ代入する', 'Assign to an undeclared variable'], ['何も起きず、読むと 0 になる。構造の variables で宣言する。', 'Nothing happens and reading returns 0. Declare it in the structure\'s variables.']],
  [['構造の係数が自分自身を参照する', 'A structure multiplier that references itself'], ['speedMultiplier に speed_multi を書くと循環して 1.0 になる。別の係数なら参照できる。', 'Writing speed_multi in speedMultiplier loops and returns 1.0. You can reference other factors.']],
  [['エンチャントを capture で取り込む', 'Capture enchantments'], ['compound のリストは代入式では書けない。nbtList で直接指定する。', 'Lists of compounds cannot be written as assignments. Specify them directly with nbtList.']],
  [['任意（スペース）のマスをレシピで指定する', 'Reference an "any" (space) cell in a recipe'], ['読み込みエラーになる。指定したいマスには記号を割り当てる。', 'Causes a load error. Assign a symbol to the cell instead.']],
  [['_（空気）のマスにブロックを配置する', 'Place a block on _ (air)'], ['配置自体はできるが、次の判定で構造が崩れる。', 'It places the block, but the next structure check breaks the machine.']],
  [['perTick の意味を機械ごとに切り替える', 'Change how perTick scales per machine'], ['切り替えスイッチはない。数量の式に speed_multi や energy_multi を書く。', 'There is no switch. Write speed_multi or energy_multi in the amount expression.']],
];

const completions = () => [...[...VARS].map(w => ({ w, d: tx(VAR_DESC[w]) })), ...[...FUNCS].map(w => ({ w: w + '(', d: t('function') }))]
  .sort((a, b) => a.w.localeCompare(b.w));

const BUILTIN_ITEMS = ['minecraft:cobblestone', 'minecraft:stone', 'minecraft:gravel', 'minecraft:sand', 'minecraft:glass', 'minecraft:iron_ore',
  'minecraft:gold_ore', 'minecraft:coal', 'minecraft:iron_ingot', 'minecraft:gold_ingot', 'minecraft:diamond', 'minecraft:redstone',
  'minecraft:flint', 'minecraft:furnace', 'minecraft:obsidian', 'minecraft:netherrack', 'minecraft:paper', 'minecraft:lava', 'minecraft:water',
  ...[0, 1, 2, 3, 4, 5].map(m => 'diymultiblock:casing_plain:' + m), 'diymultiblock:casing_plain:*', 'diymultiblock:casing_reinforced:0', 'diymultiblock:casing_vented:0',
  'diymultiblock:casing_circuitry:0', 'diymultiblock:casing_heatproof:0', 'diymultiblock:casing_rune:0', 'diymultiblock:item_input:*', 'diymultiblock:item_output:*', 'diymultiblock:energy_input:*',
  'diymultiblock:fluid_input:*', 'diymultiblock:fluid_output:*', ...[1, 2, 4, 6, 8, 16].flatMap(n => ['fluid', 'gas'].flatMap(k => [`diymultiblock:${k}_input_x${n}:*`, `diymultiblock:${k}_output_x${n}:*`])),
  'diymultiblock:redstone_output:*', 'diymultiblock:dust:26', 'diymultiblock:plate', 'diymultiblock:gear', 'diymultiblock:ingot'];
