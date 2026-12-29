# 式リファレンス＆実用例集

DIY Multiblock! の式パーサー（`ExpressionParser`）で使用できる演算子・変数・関数・評価タイミングと、代表的な実用例をまとめたリファレンスです。式はレシピの `amount`・`duration`・条件・デコレーター・NBT、構造の性能係数・稼働条件・変数・レッドストーン出力、構造 IO の `chance` / `weights` など幅広く使用できます。

## 関連ドキュメント

- [レシピ JSON リファレンス](./format.md)
- [条件 (Conditions)](./conditions.md)
- [デコレーター (Decorators)](./decorators.md)
- [構造 JSON リファレンス](../structures/format.md)

---

## 1. 代表的な実用例

まずは、よく使われるパターンから式の書き方を紹介します。

### Tier や充填率で数量をスケールさせる

```json
{
  "name": "Diamonds by tier",
  "inputs":  [ { "item": "minecraft:iron_ingot", "amount": "tier * 8" } ],
  "outputs": [ { "item": "minecraft:diamond", "amount": "tier" } ],
  "duration": 200
}
```

指数関数的に増やすなら `pow(2, tier - 1)`、特定 Tier 以上で分岐するなら `tier >= 5 ? tier * 2 : tier` のように記述します。

```json
{
  "name": "Night smelting",
  "inputs":  [ { "energy": 10000, "perTick": true },
               { "item": "minecraft:coal", "amount": 1 } ],
  "outputs": [ { "fluid": "steam", "amount": "floor(1000 * (1.0 + energy_p * 0.5))" } ],
  "duration": 100
}
```

エネルギー充填率 0% で 1,000 mB、100% で 1,500 mB 出力されます。入力側に `"amount": "energy_p < 0.2 ? 2 : 1"` と書けば残量低下時のペナルティも表現できます。

### 稼働回数で出力を増やす・上下限を保証する

```json
{
  "outputs": [ { "item": "reward", "amount": "min(100, floor(sqrt(recipe_count) * 5))" } ]
}
```

> [!NOTE]
> **上限と下限は式の中で明示的に保証してください。** `min(...)` で上限を、`max(1, ...)` で下限を設けると、極端な状態でも 0 や巨大な値になる事故を防げます。

### ワールド環境・月齢・確率・作業量

```json
{
  "name": "Moonstone",
  "inputs":  [ { "essentia": "Praecantatio", "amount": "8 - moon_phase" } ],
  "outputs": [ { "item": "moonstone", "amount": "moon_phase + 1" } ]
}
```

- 昼夜切替: `time >= 0 && time < 12000 ? 5 : 1`
- 周期変化: `1 + floor(sin(day * 0.1) * 3)`（天候自体の判定は[条件](./conditions.md)の方が簡潔）
- 確率出力: `{ "item": "rare_drop", "amount": "chance(0.1 + tier * 0.05) ? 1 : 0" }`（レシピ全体の成否や追加出力は[デコレーター](./decorators.md)を推奨）
- 動的作業量: `{ "duration": "max(20, floor(200 / (1.0 + tier * 0.2)))" }`（既定は開始時 1 回評価、毎 tick 再評価は構造側で `"durationPolicy": "perTick"`）

### ブロック NBT を段階的に進める

```json
{
  "outputs": [
    { "symbol": "C", "block": "modid:altar", "nbt": [ "nbt('stage') += 1" ] },
    { "item": "stage_reward", "amount": "min(10, nbt('C', 'stage'))" }
  ]
}
```

読み取り側は `nbt('C', 'stage')` のように記号を指定し、書き込み側（出力自身の NBT）には記号を指定しません。

### 状態を持ち、外へレッドストーン信号を出す機械

稼働中に加熱し、停止中は自然冷却され、100 以上で停止し、80 を超えるとレッドストーン信号を出力する構造側の例です。

```json
"variables": { "heat": 0 },
"periodic": [
  { "interval": 20, "actions": ["var('heat') = max(0, var('heat') + (is_running ? 4 : -2))"] }
],
"conditions": [ { "expression": "var('heat') < 100" } ],
"redstoneOutputs": [ { "signal": "var('heat') > 80 ? 15 : 0" } ]
```

完了回数を数え、10 回に 1 回出力を増やすレシピ側の例です（`runs` も構造の `variables` で事前に宣言します）。

```json
"onComplete": "var('runs') += 1",
"outputs": [ { "item": "minecraft:diamond", "amount": "1 + (var('runs') % 10 == 9)" } ]
```

---

## 2. 基本演算子と優先順位

- **算術演算**: `+`, `-`, `*`, `/`, `%`（剰余）
- **累乗**: `^` / `**`（同一。`pow(a, b)` と同じ）
- **指数タワー**: `^^`（`a ^^ 3 = a ^ (a ^ a)`、`tetrate(a, n)` と同じ）
- **比較演算**: `==`, `!=`, `>`, `<`, `>=`, `<=`
- **論理演算**: `&&`（AND）, `||`（OR）, `!`（NOT）
- **条件分岐**: `条件 ? 真の値 : 偽の値`（三項演算子）
- **グループ化**: `()`, `{}`

条件式（例: `day > 100`）は数値計算の中で `1`（真）または `0`（偽）として扱われます（例: `10 + (day > 100) * 5`）。

### 累乗・指数タワーの結合規則

`^`（`**`）と `^^` は**右結合**で、優先順位は `*` `/` や単項マイナスより高くなっています。

| 式 | 解釈 | 値 |
| :--- | :--- | :--- |
| `2 * 3 ^ 2` | `2 * (3 ^ 2)` | `18` |
| `2 ^ 3 ^ 2` | `2 ^ (3 ^ 2)` | `512` |
| `-2 ^ 2` | `-(2 ^ 2)` | `-4` |
| `2 ^ -1` | 指数に符号を記述可能 | `0.5` |

> [!WARNING]
> **`^^` を実用できる範囲は極めて限られます。** `double` に収まるのは底が 2 なら 4 段までであり、`2 ^^ 5` や `3 ^^ 4`、`10 ^^ 3` は `Infinity` になります。また収束する無限ループ（底が `e^(1/e) ≒ 1.4447` 以下）を防ぐため、段数は 64 段で打ち切られます。

---

## 3. 組み込み変数（ワールド・定数）

> [!TIP]
> ゲーム内で**スキャナー**を持って空中を右クリックすると、現在位置でのワールド変数がチャットに表示され、バイオーム名と ID も確認できます。チャット末尾の **[ファイルに保存]** または `/dmb scan save`（OP 専用）で `config/diymultiblock/scans/environment_<n>.txt` へ書き出せます。

### 時間・暦

- `day` / `total_days`: 累積経過日数
- `time`: 現在の時刻（0〜23999）
- `tick`: ワールド総経過 tick（Total World Time の生値）
- `moon` / `moon_phase`: 現在の月齢（0〜7、0 = 満月、4 = 新月）

### 座標・ディメンション

- `x` / `y` / `z`: 式を評価している位置の座標（通常はコントローラー位置。`offset` 条件内ではオフセット先、構造 IO の `mappings` 内では該当セル）
- `cell_x` / `cell_y` / `cell_z`: アンカーからそのセルまでのオフセット（構造 IO の `mappings` 内でのみ有効、それ以外は 0）
- `dimension`: 現在のディメンション ID（オーバーワールド = 0、ネザー = -1、エンド = 1）

### 天候・環境・光・空間

- `is_day` / `is_night`: 昼 / 夜であるか（1 または 0。エンド・ネザーなど空のないディメンションでは常に 0）
- `is_raining` / `is_thundering`: 雨 / 雷雨であるか（1 または 0）
- `temp` / `humidity`: バイオーム温度（0.0〜2.0）/ 湿度（0.0〜1.0）
- `light` / `light_block` / `light_sky`: 合成明るさ / ブロック光 / 空の光（0〜15）
- `can_see_sky` / `can_see_void`: コントローラーの 1 マス上から空が見えるか / 1 マス下から Y=0 まで空洞か（1 または 0、岩盤は空洞扱い）

### レシピ進行・その他・定数

- `recipe_tick`: 現在のレシピ開始からの経過 tick
- `progress_tick`: 現在のレシピ進捗の生 tick 値
- `redstone_signal`: コントローラー本体が受けているレッドストーン信号強度（0〜15）
- `seed` / `random_seed`: レシピ評価セッションの評価シード
- `world_seed`: ワールドシード
- `facing`: 機械の向き（0: 下、1: 上、2: 北、3: 南、4: 西、5: 東）
- `pi`: 円周率（約 3.14159）、`e`: ネイピア数（約 2.71828）

---

## 4. 機械・資源・構造プロパティ

### 資源プロパティ（全 7 種で共通形式）

`K` を `item` / `fluid` / `gas` / `energy` / `mana` / `essentia` / `vis` に読み替えて使用します。

| 書き方 | 意味 |
|---|---|
| `K` / `K_stored` / `K_total` / `total_K` | 現在の保有量 |
| `K_max` / `K_capacity` / `total_K_max` / `total_K_capacity` | 容量 |
| `K_f` / `K_free` / `K_space` | 空き容量 |
| `K_p` / `K_percent` | 充填率（0.0〜1.0） |

エッセンシアとビスのポートは、アスペクトごとに Tier の容量まで入ります。そのため `essentia_max` と `vis_max` は、ポートごとの「1 種類分の容量 × 入っているアスペクトの数」の合計です。空のポートは 1 種類として数えます。

搬入側と搬出側が分かれる資源種（`item` / `fluid` / `gas`）では方向付きも使えます（`energy` / `mana` / `essentia` / `vis` は単一プールのため方向なし）。

| 書き方 | 意味 |
|---|---|
| `K_in` / `K_out` | 搬入側 / 搬出側の保有量 |
| `K_f_in` / `K_f_out` | 搬入側 / 搬出側の空き容量（搬入・搬出タンク独立。方向なしの `fluid_f` は「総容量 - 総保有量」） |

特定のアイテム・液体・ガス・アスペクトの量を取得する場合は引数を 1 つ渡します（引数の過不足はエラー）。

```text
fluid("water")        item("minecraft:stone")     essentia("ignis")
fluid_in("water")     item_out("minecraft:iron_ingot")
fluid_f_out("lava")   item_f_in("minecraft:coal")
```

| 資源種 | 引数を取れる形式 |
|---|---|
| `item` | `item` / `item_in` / `item_out` / `item_f` / `item_f_in` / `item_f_out` |
| `fluid` / `gas` | `K` / `K_in` / `K_out` / `K_f_in` / `K_f_out` |
| `essentia` / `vis` | `K` のみ |
| `energy` / `mana` | なし |

- **エネルギー補足**: `power` / `power_p` は `energy` / `energy_p` の別名。`energy_per_tick` は稼働中の `perTick` エネルギー入力の合計です。
- **アイテム補足**: 容量は「スロット数 × 64」ですが、`item_f` はスタック上限を考慮した実際の格納可能個数を返します。スロット数は `item_slot()`、`item_slot_in()`、`item_slot_out()`、`item_slot_empty()` で取得できます。

### 統計・状態・構造プロパティ

- `recipe_count` / `count_recipe` / `recipeprocessed`: 累計処理回数
- `recipe_types_count` / `count_recipe_type` / `count_recipe_types` / `recipeprocessedtype`: 処理したレシピの種類数
- `progress` / `progress_percent`: 現在のレシピ進行度（0.0〜1.0）
- `tier` / `tier.<部品>`: 機械（または指定部品）の Tier
- `is_running`: レシピ稼働中か（1 または 0。レッドストーン信号や機械条件で停止中は 0）
- `is_waiting`: 出力先満杯で待機中か（1 または 0）
- `redstone`: レッドストーン出力ポートが出力している最大強度（0〜15）
- `redstone_input`: レッドストーン入力ポートが受信している最大強度（0〜15。直前の tick の値を返すため、`redstoneOutputs` の式から参照しても循環しません）
- `timeplaced` / `timecontinue`: 設置からの累積時間 / 連続稼働時間（tick）
- `batch` / `batch_size` / `current_batch`: 現在のバッチサイズ（数量には自動適用されるため、式の中で掛けないでください）
- `speed_multi` / `speed_multiplier` / `multiplier_speed`: 速度倍率
- `energy_multi` / `energy_multiplier` / `multiplier_energy`: エネルギー倍率
- `slice_count` / `slice_count('名前')`: 構造の繰り返し層の形成段数（合計 / 名前指定。未定義や繰り返しなしは 0）。グループを使うどの構造にもない名前を書くと、0 のまま `errors.txt` に警告が出ます（レシピは登録されます）

---

## 5. 関数リファレンス

### 数学関数

- `abs(x)`, `sqrt(x)`, `cbrt(x)`, `pow(base, exp)`
- `min(a, b...)`, `max(a, b...)`, `clamp(val, min, max)`, `sign(x)`（-1 / 0 / 1）
- `sin(x)`, `cos(x)`, `tan(x)`, `asin(x)`, `acos(x)`, `atan(x)`, `atan2(y, x)`（ラジアン）、`rad(deg)`, `deg(rad)`
- `floor(x)`, `ceil(x)` / `ceiling(x)`, `round(x)`
- `exp(x)`, `log(x)` / `ln(x)`（自然対数）, `log10(x)`（常用対数）, `log(x, base)`（任意の底）
- `fact(n)`（階乗）, `fact(n, k)`（k 重階乗、`fact(10, 2) = 3840`）, `tetrate(a, n)`（指数タワー）
- `perm(n, r)` / `npr(n, r)` / `permu(n, r)` / `permutation(n, r)`（順列）
- `combi(n, r)` / `ncr(n, r)` / `combination(n, r)`（組み合わせ）

定義域外（`sqrt` の負数、`asin`・`acos` の `|x| > 1`、`log` 系で `x <= 0`・`base <= 0`・`base == 1`）では例外を投げず **0** を返します。

### 乱数・ノイズ

- `random()`: 0 以上 1 未満の乱数
- `noise(scale)`: 0 以上 1 未満のノイズ場（近接座標ほど近い値。0.5 付近に偏ります。詳細は [構造 IO](../structures/structure-io.md#noisescale-で塊を作る)）
- `chance(x)`: 確率 `x`（0.0〜1.0）で 1、それ以外で 0

> [!IMPORTANT]
> **`random()` と `chance()` は評価のたびに値が変わる乱数ではありません。** 機械の評価シード（`random_seed`）から算出されるため、1 回の実行中は何度評価しても同じ値になり、次回実行時に変化します。tick ごとに変えたい場合は `progress_tick` や `tick` を混ぜてください。例外として、バッチ処理の完了時出力（バッチ回数分だけ個別に抽選して合計）と位置ごとの抽選デコレーターではシードをずらして個別抽選します。

### 周囲を調べる関数

- `can_see_sky(filter...)` / `can_see_void(filter...)`: 透過扱いとするブロック ID を渡せます。特別なキーワード `"strict"`（指定 ID のみ透過、既定の光透過ブロックを無効化）と `"transparent"`（既定動作の明示）も使用できます。いずれもコントローラーの 1 マス上 / 1 マス下から探索します。
- `count_blocks(distance, filter...)`: コントローラー周囲の立方体範囲内にある指定ブロック数（コントローラー自身は除外、フィルター省略時は空気以外の全ブロック、`distance` 上限 16、未ロードチャンクは対象外）。

> [!IMPORTANT]
> **これらの関数の結果は最大 20 tick（1 秒）キャッシュされます**。周囲ブロックの変化が反映されるまで最大 1 秒遅延します。

### 機械の変数 (`var`)

- `var('name')`: 機械が構造の `variables`（[構造 JSON リファレンス](../structures/format.md#7-機械の変数定期実行レッドストーン入出力-高度な説明)）で宣言した変数の値を取得します。
- `var('name') = 値`（`+=` `-=` `*=` `/=` も可）: 変数へ代入します。代入できるのはレシピの `onStart`・`onComplete` と構造の `periodic` の 3 箇所のみです（参照は式が書ける全箇所から可能）。書き込みはサーバー側でのみ実行されます。

- 変数名は文字列リテラル 1 個（英小文字・数字・`_`、先頭は英字）。
- 構造で未宣言の名前は 0 を返し、代入も無視されます。
- 値は数値のみで、`NaN`・無限大になる代入や `/=` の 0 除算は無視されます。
- 変数はワールド保存・再読み込みをまたいで保持されますが、**構造が崩れると消去され、再形成時は初期値に戻ります**。

### NBT へのアクセス

- `nbt('key')` / `nbt('symbol', 'key')`: 機械本体（または構造内の指定記号位置の TileEntity）の NBT を取得します（階層パスはドット区切り、例: `nbt('S', 'a.b.c')`）。ただし、アイテム入力の `nbt` の行の中では、記号なしの `nbt('key')` と `has_nbt('key')` はスロットのアイテムの NBT を読みます（[アイテムの NBT を調べる](./format.md#アイテムの-nbt-を調べる)）。ブロック入力の `nbt` の行の中では、対象ブロックの NBT を読みます（[ブロックの NBT を調べる](./format.md#ブロックの-nbt-を調べる)）。記号付きは、どちらの行の中でも構造内の記号位置を読みます。
- `has_nbt('key')` / `has_nbt('symbol', 'key')`: キーの存在を判定します。
- **書き込み（代入）**: `nbt('customData.level') = 7` や `nbt('display.Name') = 'Excalibur'` のように左辺に記述します（演算子は `=` `+=` `-=` `*=` `/=`、途中の compound は自動生成）。`nbt('a') -= nbt('b')` のように右辺が `nbt(...)` だけでも数として計算します。右辺の値が文字列や compound の場合、`=` 以外は何も書き込みません。記号経由の代入（`nbt('S', 'x') = 1`）は不可で、書き込み先は式を記述した入出力自身のみです。

#### 型サフィックス

数値に型サフィックスを付けると NBT タグ型を明示できます（省略時は `double`）。`long` は数字の `1` との混同を避けるため大文字 `L` のみです。型サフィックスが効くのは `=` だけです。`+=` `-=` `*=` `/=` は、元の値や右辺の型によらず、常に `double` として書き込みます。

| サフィックス | 型 | 例 |
|---|---|---|
| `b` / `B` | byte | `127b` |
| `s` / `S` | short | `32767s` |
| `i` / `I` | int | `2147483647i` |
| `L` | long | `9223372036854775807L` |
| `f` / `F` | float | `3.14159f` |
| `d` / `D` | double | `2.718281828d` |

---

## 6. 記述可能フィールドと評価タイミング

| フィールド | 評価タイミング |
|---|---|
| `duration` | レシピ開始時（構造で `"durationPolicy": "perTick"` 時は毎 tick） |
| 入力の `amount` | 消費時（`perTick` なら毎 tick、それ以外はレシピ開始時） |
| 完了時出力の `amount` | **レシピ開始時**（下の NOTE を参照） |
| `perTick` 出力の `amount` | 毎 tick |
| `energy` / `mana` などの資源量 | 上と同じ（入力か出力か、`perTick` かで決定） |
| 出力アイテムの `nbt` 式 | 出力時（性能値は開始時の値を使用） |
| レシピの `chance` / 出力デコレーターの `chance` | 判定時（レシピの `chance` は完了時に 1 回。性能値は開始時の値を使用） |
| `condition` / `conditions` | レシピ開始時および稼働中の毎 tick |
| 構造の `speedMultiplier` | 稼働中の毎 tick |
| 構造の `batchMin` / `batchMax` | レシピ開始時 |
| 構造の `energyMultiplier` | レシピ側が `energy_multi` を参照したとき |
| レシピの `onStart` | レシピ開始後、バッチ 1 個ごとに 1 回（条件・バッチ数・数量は更新前の値を参照） |
| レシピの `onComplete` | 出力を渡し終えた後、バッチ 1 個ごとに 1 回。性能値は開始時の値（`chance` 失敗時も実行、`abort` 時は実行しない） |
| 構造の `periodic` | 機械が形成されている間、`interval` tick ごと（停止中も実行） |
| 構造の `redstoneOutputs` | 機械が形成されている間、2 tick ごと（`periodic` の直後） |

> [!NOTE]
> **完了時の出力は、レシピ開始時点の機械性能で計算されます。** ワールド保存・再読み込みをまたいで保持されます。稼働中に構造を組み替えて Tier を上げても、進行中レシピの出力やデコレーター判定は開始時の値で固定されます（毎 tick 評価される `perTick` 資源・`condition`・構造の `speedMultiplier` はこの固定の対象外です）。
>
> 一方、資源残量（`energy`・`energy_p` 等）と機械変数（`var('...')`）は評価時点の現在値を使用します。ただし出力数量は開始時かつ `onStart` 実行前に確定するため、そこに書いた `var()` は `onStart` 更新前の値を参照します。
>
> なお、構造の性能係数（`speedMultiplier` 等）は他の機械プロパティを参照できますが、**自分自身は参照できません**。

---

## 7. 構造化形式（JSON オブジェクト記法）

式は文字列のほかにオブジェクト形式でも記述できます。通常は文字列形式を推奨しますが、プログラムからの自動生成や、`map_range` のように文字列で直接書けない指定を行う場合に使用します。

```json
"amount": { "type": "arithmetic", "operation": "*",
            "left":  { "type": "machine_property", "property": "tier" },
            "right": { "type": "constant", "value": 2 } }
```

| `type` | 必須キー | 意味 |
|---|---|---|
| `constant` | `value`（数値） | 定数。有限の数に限り、`NaN`・`Infinity` や `double` に収まらない数（`1e400` など）は読み込みエラー |
| `string_literal` | `value`（文字列） | 文字列（関数引数用） |
| `machine_property` | `property` | 機械プロパティ 1 つ（`tier` / `energy` など） |
| `world_property` | `property` | ワールドプロパティ 1 つ（`tick` / `moon_phase` など） |
| `component_tier` | `component` | 部品の Tier（`"glass"` など） |
| `arithmetic` | `operation`（`+` `-` `*` `/` `%`）`left` `right` | 算術演算 |
| `map_range` | `input` `minIn` `maxIn` `minOut` `maxOut`（任意で `clamp`） | 値の範囲を別範囲へ線形変換 |
| `nbt` | `key`（任意で `default` `symbol`） | NBT の値（`default` は未取得時の既定値） |
| `nbt_assignment` | `key` `value`（任意で `op`、既定 `"="`） | NBT への書き込み |

```json
{ "type": "map_range", "input": { "type": "machine_property", "property": "energy_p" },
  "minIn": 0, "maxIn": 1, "minOut": 100, "maxOut": 20, "clamp": true }
```

```json
{ "type": "nbt_assignment", "key": "stored_power", "op": "+=",
  "value": { "type": "constant", "value": 1000 } }
```

`map_range` は `minOut > maxOut` の逆向き指定もでき、`"clamp": true` で出力を範囲内に収めます。

---

## 8. よくある間違い・NEI 表示・パフォーマンス

### よくある間違い

- **文字列の引用符**: JSON 内で式は `"amount": "tier * 2"` のように文字列で記述します。
- **大文字・小文字と全角文字**: 変数名はすべて小文字（`Tier` ではなく `tier`）、演算子・変数名には半角文字を使用してください。
- **ゼロ除算**: `/` と `%` の右辺が 0 のとき、結果はエラーにならず 0 になります。充填率や残量で割る式は空のときにゼロ除算になるため、`energy_p > 0 ? floor(1000 / energy_p) : 0` のように分母を確認してください。
- **`duration` に `speed_multi` を書く**: 速度倍率はエンジンが毎 tick 適用するため、**式に書くと二重に掛かります**（エネルギーは逆で、`energy` に `energy_multi` を記述するのが正しい使い方です）。

式のパースエラーは `logs/latest.log` に出力されます。

### NEI での見え方

- レシピの数量・`duration`・条件が `tier` を参照する場合、レシピ名横に `<` `>` ボタンが表示され、**選択した Tier で**計算結果が表示されます（元の式はツールチップに残ります）。Tier のみで判定できる条件は成立時が緑、不成立時が赤になります。
- 計算対象は `tier`・`tier.<部品>`・数値・純粋な数学関数のみで構成された式です（`speed_multi` と `energy_multi` は 1 扱い）。変数・周囲・残量など機械状態を参照する式は `?` と表示されます。定数のみの式（`floor(200 / 2)` 等）は読み込み時に畳み込まれ数値が表示されます。

### パフォーマンス

式は毎 tick 評価される場合があるため、極端に複雑な式は避けてください。周囲走査関数は結果を最大 20 tick キャッシュしますが、引数の異なる呼び出しは個別に評価されるため、広範囲の `count_blocks` を引数を変えて多数並べるほど負荷が高くなります。
