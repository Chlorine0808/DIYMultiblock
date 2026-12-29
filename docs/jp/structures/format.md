# 構造 JSON リファレンス

マルチブロック機械の構造・性能・稼働条件・副構造・繰り返し層を定義する JSON のリファレンスです。定義ファイルは `config/diymultiblock/structures/` 直下に配置してください。

## 関連ドキュメント

- [機械エディター](../workflow/editor.md) — フォームと 3D ビューで構造を編集
- [コマンド・自動リロード・設定運用](../workflow/commands-and-reload.md) — `/dmb reload`、自動リロード、`errors.txt`、初回サンプル
- [構造 IO リファレンス](./structure-io.md) — 同じ `layers` / `mappings` 記法でブロック配置を入出力にする仕組み
- [条件 (Conditions)](../recipes/conditions.md) — `conditions` に書ける条件タイプ一覧
- [式リファレンス＆実用例集](../recipes/expressions.md) — 性能係数や変数で使える変数・関数

---

## 1. ファイル構成と登録ルール

1 ファイルには、構造オブジェクト 1 つ、または構造オブジェクトの配列を記述できます。

- **コメント**: `"_comment"` キーに記述してください（読み込み時に無視されます）。JSON ローダー自体は `//` や `/* */` コメントも読み飛ばしますが、**機械エディターはそのようなコメントを含むファイルを開けない**ため `"_comment"` を使うことを推奨します。
- **共通マッピング（`default`）**: `"name": "default"` のオブジェクトを定義すると、同一ファイル内のすべての構造がその `mappings` を共通参照します。各構造自身の `mappings` に同じ記号がある場合は構造側が優先されます。

### 登録時の検証ルール

構造は次の検証をすべて通過した場合のみ登録されます。通過しなかった構造は登録されず、`structures/errors.txt` および `dump/load_errors.json` にエラーが記録されます。

- すべての層が先頭層と同じ行数であり、すべての行が先頭行と同じ長さであること
- 空白・`_`・`Q` 以外のすべての記号に、`mappings` または `default` でマッピングが定義されていること
- コントローラー `Q` がちょうど 1 つ含まれていること
- `requirements` の `min` が 0 以上で、`max` が `min` 以上であること
- `name` が必須かつ全ファイルを通じて一意であること（`name` が重複すると**両方とも登録されず**、`errors.txt` に両方記録されます。`name` 欠落時はその構造のみ除外されます）

---

## 2. トップレベルプロパティ一覧

### 基本プロパティ

| プロパティ | 型 | 説明 |
| :--- | :--- | :--- |
| `name` | 文字列 | 構造の識別子（必須・一意） |
| `displayName` | 文字列 | 機械の表示名（任意） |
| `icon` | 文字列 | NEI でこの機械を表すアイテム。レシピグループのタブおよびレシピ名横の機械ボタンに使用。既定は設計図 |
| `recipeGroup` | 文字列 / 配列 | 対応するレシピグループ。未指定時は `"default"` |
| `mappings` | オブジェクト | 文字記号とブロックの対応（[§3](#3-マッピングと予約記号)） |
| `layers` | 配列 | 構造の垂直方向の層（上から下へ）。各層は行文字列配列、`{ "rows": [...] }`、または繰り返しセット |
| `requirements` | 配列 / オブジェクト | 構造の形成に必要なポート個数要件（[§4](#4-要件と外部接続)） |
| `tintColor` | 文字列 | 機械の色（例: `#FF0000`） |
| `tier` | 整数 | 現在は使われません。機械の Tier は部品の Tier の最小値で、部品がなければ 1 です |
| `speedMultiplier` | 小数 / 式 | 処理速度倍率（既定: `1.0`。[§5](#5-性能係数と進捗表示-高度な説明)） |
| `energyMultiplier` | 小数 / 式 | エネルギー消費倍率（既定: `1.0`） |
| `batchMin` | 整数 / 式 | レシピの最小バッチサイズ（既定: `1`） |
| `batchMax` | 整数 / 式 | レシピの最大バッチサイズ（既定: `1`） |
| `modVersion` | 文字列 | 書き出し時に自動で付与される移行用バージョン。手動で記述しないでください |

### 高度なプロパティ

| プロパティ | 型 | 説明 |
| :--- | :--- | :--- |
| `durationPolicy` | 文字列 | 式で書かれたレシピ `duration` の評価タイミング（`onStart` / `perTick`、既定: `onStart`） |
| `dynamic` | 真偽値 | 稼働中のレシピが報告する毎 tick のエネルギー・マナ合計を毎 tick 再集計するフラグ。`speedMultiplier` / `energyMultiplier` / `batchMin` / `batchMax` のいずれかを式で書くと自動で有効になります |
| `defaultFacing` | 文字列 | 構造の既定の向き（`UP` / `DOWN`）。コントローラーの向きを指定。未指定時は横向き |
| `externalPorts` | 配列（記号） | 外部と接続可能なポート記号（[§4](#4-要件と外部接続)） |
| `inputOnly` / `outputOnly` / `bothOnly` | 配列（記号） | 該当記号の面 IO を固定します（[§4](#4-要件と外部接続)） |
| `conditions` | 配列 / オブジェクト | 機械全体の稼働条件（[§6](#6-機械の稼働条件)） |
| `conditionPolicy` | 文字列 | 稼働中に `conditions` を満たさなくなったときの挙動（`pause` / `abort`、既定: `pause`） |
| `variables` | オブジェクト | 機械の変数と初期値（[§7](#7-機械の変数定期実行レッドストーン入出力-高度な説明)） |
| `periodic` | 配列 | 一定 tick ごとに実行する変数の代入（[§7](#7-機械の変数定期実行レッドストーン入出力-高度な説明)） |
| `redstoneOutputs` | 配列 | レッドストーン出力ポートの出力強度（[§7](#7-機械の変数定期実行レッドストーン入出力-高度な説明)） |
| `tierStructures` | 配列 | 増設で Tier や個数が上がる副構造（[§8](#8-tierstructures-による-tier-強化-高度な説明)） |


---

## 3. マッピングと予約記号

`mappings` は、`layers` 内の文字記号とブロック ID を対応づけます。いずれの形式でも、ポートはそのブロックを指定した記号の位置でのみ受け入れられます（単種液体ポート `diymultiblock:fluid_output` は多種液体ポート `diymultiblock:fluid_output_x2` の代わりにならず、アイテムポートも液体ポートの位置には使えません）。

記号は大文字と小文字を区別します。`F` と `f` は別の記号です。

### 文字列形式

`"F": "diymultiblock:casing_plain:*"`（メタ値にはワイルドカード `*` を使用できます）

### オブジェクト形式（ポート番号 `index` 指定）

```json
"S": {
  "block": "diymultiblock:casing_plain:0",
  "index": 1
}
```

- `block`（または `id`）でブロックを指定します。
- `index` はこの記号で配置されたポートに割り当てる番号で、レシピや `redstoneOutputs` の `index` から対象ポートを絞り込めます。後述の `blocks` 形式や Tier 形式にも記述できます（文字列形式・配列形式には記述不可）。
- `max` による個数制限はありません（読み込まれません）。

### 複数候補の指定

```json
"A": {
  "blocks": [
    "diymultiblock:casing_plain:0",
    "diymultiblock:casing_reinforced:0"
  ]
}
```

`blocks` の各要素はオブジェクト形式でも記述できます（ブロック ID は `id` に指定）。

```json
"A": {
  "blocks": [
    { "id": "diymultiblock:casing_plain:0" },
    { "id": "diymultiblock:casing_reinforced:0" }
  ]
}
```

> [!WARNING]
> オブジェクト形式で `id` を書き忘れると、**その候補のみエラーにならず無視されます**。残りの候補で構造自体は成立してしまうため、「特定のブロックだけ認識されない」という症状として現れます。

### 部品ごとの Tier

使用したブロックに応じて、機械の部品ごとに Tier を割り当てられます。設定はトップレベルではなく `mappings` 内に記述します。

```json
"mappings": {
  "G": {
    "component": "glass",
    "tiers": {
      "minecraft:stained_glass:0": 1,
      "minecraft:stained_glass:1": 2
    }
  },
  "C": {
    "component": "casing",
    "tiers": {
      "diymultiblock:casing_reinforced:0": 1,
      "diymultiblock:casing_reinforced:1": 2,
      "diymultiblock:casing_reinforced:2": 3
    }
  }
}
```

- `component` が部品名、`tiers` が「各ブロックに対応する Tier 値」の対応表です。
- レシピ側で `"tier": { "glass": 2 }` と指定すると、上の例では `minecraft:stained_glass:1` で組んだ構造でのみそのレシピが有効になります。
- どの Tier で組んだ構造でも機械自体は成立します。設計図での Tier 選択やサバイバルモードでの入れ替え建造の挙動については [プレイヤー向け基本ガイド](../gameplay/README.md#1-機械の建造と設計図) を参照してください。


### 予約記号 (Reserved Symbols)

以下の 3 記号はシステム予約記号であり、`mappings` で上書きできません。

| 記号 | 意味 | 説明 | レシピの `"symbol"` から指せるか |
| :--- | :--- | :--- | :--- |
| `Q` | コントローラー | 構造に必ず 1 つ必要です（副構造を除く） | ✅ |
| `_` | 空気 (Air) | 空気ブロック | ✅ |
| （スペース） | 任意 (Any) | 検証の対象外の空間です | ❌ 読み込みエラー |

レシピが構造内のマスを参照する手段は `"symbol"` のみです（`block` / `structure` の入出力、`per_position_probability`、`random_block_output`、`harvest_block`、`nbt` 式）。スペースの座標は構造形成時に記録されないため、レシピでスペースを指定すると読み込み時にエラーになります。

> [!WARNING]
> **`_` にブロックを置くと機械が解体されます。** `_` は「ここが空気でなければ機械が成立しない」という制約のため、`_` をブロック出力の対象にすると次の構造判定で構造が崩れます（パーティクル表示や判定用の座標参照自体は有効なため読み込みエラーにはしていません）。

---

## 4. 要件と外部接続

### 要件 (`requirements`)

機械が備えていなければならないポートの個数条件を定義します。

配列形式またはタイプ名をキーにしたオブジェクト形式で記述できます（値が数値の場合は `min` 扱い）。

```json
"requirements": [
  { "type": "energyInput", "min": 1 },
  { "type": "itemOutput", "min": 2 }
]
```

```json
"requirements": {
  "energyInput": { "min": 1 },
  "itemOutput": 1,
  "fluidInput": { "min": 1, "max": 4 }
}
```

使用できるタイプは `itemInput` / `itemOutput`、`fluidInput` / `fluidOutput`、`energyInput` / `energyOutput`、`manaInput` / `manaOutput`、`gasInput` / `gasOutput`、`essentiaInput` / `essentiaOutput`、`visInput` / `visOutput`、`redstoneOutput` / `redstoneInput` です。これら以外のタイプ名は `logs/latest.log` に警告を出して無視されます。

### 外部接続 (`externalPorts` / `inputOnly` / `outputOnly` / `bothOnly`)

外部のパイプやケーブルを接続したい記号は `externalPorts` に列挙します。

```json
"externalPorts": ["E", "I"],
"inputOnly":  ["I"],
"outputOnly": ["O"]
```

| キー | 意味 |
|---|---|
| `externalPorts` | 外部接続を許可する記号。面ごとの IO はプレイヤーがレンチで変更可能 |
| `inputOnly` | 該当記号を搬入固定にします（レンチで変更不可） |
| `outputOnly` | 同じく搬出固定 |
| `bothOnly` | 同じく双方向固定 |

- `inputOnly` などは `externalPorts` とは**別のリスト**です。外部接続を許可しつつ方向を固定したい記号は両方に記述してください。

---

## 5. 性能係数と進捗表示 （高度な説明）

### 性能係数を式で書く

`speedMultiplier` / `energyMultiplier` / `batchMin` / `batchMax` は、数値の代わりに[式](../recipes/expressions.md)で記述できます。式からは機械自身の状態（`tier`、`energy`、`item("...")` など）を参照できます。

```json
"speedMultiplier": "1 + tier * 0.25",
"batchMax": "clamp(floor(energy / 10000), 1, 8)"
```

| フィールド | 評価タイミング |
|---|---|
| `speedMultiplier` | 稼働中の毎 tick |
| `batchMin` / `batchMax` | レシピ開始時（バッチサイズ決定時） |
| `energyMultiplier` | レシピ側が `energy_multi` を参照したとき |

> [!WARNING]
> **その係数自身を参照することはできません。** `speed_multi` は `speedMultiplier` の評価結果そのものであるため、`"speedMultiplier": "speed_multi * 2"` は循環参照になります。循環した係数は中立値（倍率 1.0 / バッチ 1）となり、`logs/latest.log` に 1 回だけエラーが出力されます。別の係数の参照（例: `"speedMultiplier": "energy_multi"`）は可能です。

### `durationPolicy`

レシピの `duration` が式で書かれている場合の評価タイミングを指定します（数値で書かれた `duration` には影響しません）。

| 値 | 挙動 |
|---|---|
| `onStart`（既定） | レシピ開始時に 1 回評価し、実行中は固定 |
| `perTick` | 毎 tick 再評価します。天候や月齢など稼働中に変化する要素を反映したい場合に使用 |

> [!CAUTION]
> `perTick` では進捗バーの分母が変動します。値が下がるとバーが急に進み、すでに進んだ作業量を下回った時点でレシピが完了します。

`durationPolicy` は `dynamic` フラグとは別の機能です。`dynamic` は稼働中レシピが報告する毎 tick のエネルギー・マナ合計を再集計するのみであり、性能倍率の評価タイミングは変えません。

### 進捗の表示

コントローラーの GUI と WAILA は、レシピの進捗を `%` と「経過秒 / 必要秒」で表示します（例: `45%（4.5 / 10.0 秒）`）。秒数は作業量を現在の `speedMultiplier` で割った値であり、倍率が変化すると両方の秒数が変動します。倍率が 0 以下で処理が進まない場合は `- / -` と表示されます。

---

## 6. 機械の稼働条件

構造定義のトップレベルに `conditions` を記述すると、レシピに関係なく機械全体の稼働を停止できます。条件が 1 つだけの場合は配列にせず単体オブジェクトで記述しても構いません。

```json
{
  "name": "rain_collector",
  "conditions": [
    { "weather": "RAIN" }
  ],
  "conditionPolicy": "abort",
  "layers": [ "..." ]
}
```

```json
"conditions": { "weather": "RAIN" }
```

- 記述できる条件はレシピの `conditions` と同じです（天候・バイオーム・ディメンション・ブロック・座標オフセット・式・論理演算子。詳細は [条件 (Conditions)](../recipes/conditions.md)）。
- 式を使うと機械自身の状態も判定できます（例: `{ "expression": "energy > 1000" }`）。
- 複数の条件は **AND で結合されます**。1 つでも満たさない場合は停止します。「どれか 1 つを満たせばよい」とする場合は `or` で囲んでください。

```json
"conditions": [ { "or": [ { "weather": "RAIN" }, { "weather": "THUNDER" } ] } ]
```

### 稼働中に条件を満たさなくなったとき (`conditionPolicy`)

| 値 | 挙動 |
|---|---|
| `pause`（既定） | 条件が再び満たされると続きから再開します。消費済みの材料は失われません |
| `abort` | レシピを破棄します。**消費済みの材料は返却されません** |

構造の `conditionPolicy` は、エネルギーなどの資源が稼働中に足りなくなったときには適用されません。そのときの挙動は[レシピの `conditionPolicy`](../recipes/format.md#稼働中に足りなくなったとき) で決まります。

`conditionPolicy` に未知の値を指定した場合は警告を出力して `pause` として扱われます。

> [!WARNING]
> **解釈できない条件は常に偽になるのではなく、除外されます。** `structures/errors.txt` やログの `"Dropping a machine condition"` を確認してください（構造自体は解釈できた条件のみで登録されます）。

GUI に表示される条件文はクライアントの言語設定で翻訳され、`"description"` によるカスタム翻訳にも対応しています。詳しくは [条件 (Conditions)](../recipes/conditions.md#5-プレイヤーへの表示文とカスタム説明-高度な説明) を参照してください。

---

## 7. 機械の変数・定期実行・レッドストーン入出力 （高度な説明）

### `variables` — 機械の変数を宣言する

```json
"variables": { "heat": 0, "stage": 1 }
```

キーが変数名、値が初期値（数値）です。宣言した名前のみ存在し、未宣言の名前を `var('name')` で参照すると 0 を返し、ログに 1 回だけ警告を出します。読み書きの詳細は [式リファレンス＆実用例集](../recipes/expressions.md#機械の変数-var) を参照してください。

| できごと | 変数の扱い |
|---|---|
| 構造が完成する | 初期値で初期化されます |
| ワールドを保存して再読み込みする | 値を保持します |
| 構造が崩れる | 消去されます |
| `/dmb reload` で `variables` を変更する | 宣言が残った変数は値を維持し、追加された変数は初期値となり、削除された変数は破棄されます |

### `periodic` — 数 tick ごとに代入する

```json
"periodic": [
  { "interval": 20, "actions": ["var('heat') = max(0, var('heat') - 1)"] }
]
```

| キー | 既定値 | 意味 |
|---|---|---|
| `interval` | `20` | 実行間隔（tick）。最小は `2` で、それ未満の値は警告を出して `2` に引き上げられます |
| `actions` | 必須 | `var()` の代入式 1 個またはその配列。記述順に実行されます |

`periodic` は機械が形成されている間、**レッドストーン信号や機械の稼働条件で停止している間も**実行されます（`var('heat') < 100` で停止した機械が冷却されず復帰不能になるのを防ぐなど）。

レシピ稼働中のみ加熱したい場合は `"var('heat') += is_running * 2"` のように状態を参照し、レシピごとに加熱量を変えたい場合はレシピの `onStart` で変数へ設定して `periodic` 側で参照してください。

### `redstoneOutputs` — レッドストーン出力ポート

```json
"redstoneOutputs": [
  { "signal": "var('heat') > 80 ? 15 : 0", "index": 1 },
  { "signal": "floor(energy_p * 15)", "color": "red", "strong": true },
  { "signal": "is_running * 15" }
]
```

| キー | 既定値 | 意味 |
|---|---|---|
| `signal` | 必須 | 出力強度を表す式。切り捨てて 0〜15 に収めます |
| `index` | 指定なし | マッピングの `index` がこの値のポートのみ対象 |
| `color` | 指定なし | この色に塗装されたポートのみ対象（`red`、`light_blue` など） |
| `strong` | `false` | `true` にすると強い信号も出力し、隣接ブロック越しにも伝わります |

- レッドストーン出力ポート（`diymultiblock:redstone_output`）は、条件に**一致した先頭の要素**を使用します。どの要素にも一致しないポートは 0 を出力します。`index` も `color` も指定しない要素は全ポートに一致するため、末尾に置くと既定動作になります。
- 機械が形成されている間、2 tick ごとに `periodic` の直後で評価されます（停止中も評価）。
- 6 面すべてにバニラの弱い信号を出力します。機械から供給されなくなると（破壊・アンロード・ポート離脱）10 tick 以内に 0 に戻ります。
- 機械が出力している最大強度は `redstone` で参照でき、要件の `redstoneOutput` で設置を必須にできます。
- レシピ出力の `redstone` も同じポートへ出力できます。両方が出力している場合は強い方が優先されます（[レシピ JSON リファレンス](../recipes/format.md#レッドストーン入出力)）。

### レッドストーン入力ポート

レッドストーン入力ポート（`diymultiblock:redstone_input`）は全面から信号を受信します。

- `redstone_input` は機械の全レッドストーン入力ポートが受けている最大強度（0〜15）を返し、`periodic`・`conditions`・レシピ条件・`redstoneOutputs` から参照できます（コントローラー本体への信号は `redstone_signal`）。
- 要件の `redstoneInput` で設置を必須にでき、レシピ入力の `redstone` もこのポートの信号を参照します。

---

## 8. `tierStructures` による Tier 強化 （高度な説明）

本体の周囲に副構造を建造すると、部品の Tier や個数が上昇する仕組みです。

```json
"tierStructures": [
  {
    "name": "coolant_tower",
    "tier": 2,
    "component": "cooling",
    "mode": "tier",
    "offsets": [
      [3, 0, 0],
      { "target": [-3, 0, 0], "anchor": "C" }
    ]
  }
]
```

| キー | 既定値 | 意味 |
|---|---|---|
| `name` | 必須 | 副構造名。`name` のない項目はエラーにならずスキップされます。参照される副構造はコントローラー `Q` がなくても読み込まれます。`Q` を置いた場合は基準マスの目印になります |
| `tier` | `1` | 成立時に付与する Tier（`mode: "count"` では使いません） |
| `component` | `"structure"` | Tier を上昇させる対象部品名 |
| `mode` | `"tier"` | `"tier"` は Tier を上げ、`"count"` は成立した配置位置の数を数えます（1 箇所につき 1。`tier` の値は足しません）。どちらも式の `component_tier('部品名')` で読めます。`"count"` の数を倍にしたい場合は、`component_tier('cooling') * 2` のように式で掛けてください |
| `offsets` | なし | 本体から見た配置位置（複数指定可） |

成立した副構造のブロックとポートは本体の一部として扱われ、同じ記号はレシピの `symbol` からも参照されます。成立しなかった副構造のブロックとポートは、途中まで一致していても本体に含まれません。

部品の Tier は、同じ部品名を持つマスのうち最も低い Tier です。同じ部品名の副構造が成立すると、部品の Tier はその副構造の値に置き換わります。機械の Tier（式の `tier`）はすべての部品の Tier の最小値であり、`mode: "count"` の個数もこの最小値の計算に入ります。

### `offsets` と基準マス（`anchor`）

`offsets` の要素は 2 通りの形式で記述できます。

- **配列 `[右, 上, 奥]`**: コントローラーの正面から見た向きでコントローラーを原点に数えた配置位置。機械の向きが変わると連動して回転します。
- **オブジェクト `{ "target": [右, 上, 奥], "anchor": "C" }`**: 配置位置に重ねる副構造側の記号も指定します。同じ記号が複数ある場合は先頭の 1 つ（上の層・手前の行・左の列の優先順）が使われます。

配置位置に合わせる副構造のマスは次の優先順で決まります。

1. `anchor` を指定した場合はその記号のマス
2. 未指定の場合は副構造内の `Q` のマス（この `Q` は目印のみであり、形成判定では検査されず、NEI や設計図でも何も設置されません）
3. `Q` もない場合は最下層・左列・手前行の角

例えば `coolant_tower` を上から `G`・`C`・`B`（1 層 1 マス）で定義した場合、`[3, 0, 0]` は `B` を `Q` の右 3 マスに合わせるため塔は `Q` と同じ高さから建ち、`{ "target": [-3, 0, 0], "anchor": "C" }` は `C` を `Q` の左 3 マスに合わせるため塔は 1 段下から建ちます。

- 座標要素が 3 つ未満の項目はエラーにならずスキップされます。
- `anchor` が記号 1 文字でない場合（旧記法の `[0, 1, 0]` など）は読み込みエラーとなり、その構造は読み込まれません。副構造に存在しない記号を指定した場合はエラー一覧に記録され、その配置位置は成立しません。

### `offsets` の数え方の例

配置位置は、コントローラー `Q` から正面を向いて右へ何マス、上へ何マス、奥へ何マス進んだ先かを数えます。進んだ先に副構造の基準マスが重なります。次の 2 例の副構造は `Q` のない 1 マスの柱 `B` なので、基準マスは `B` そのものです。本体は `Q` の前後左右 1 マスまでを占めるため、3 を指定すると本体との間に 1 マス空きます。

**L 字に置く**: 右 3 マスと奥 3 マスに柱を 1 本ずつ置く例です。図は上から見た配置で、下が正面側、列の見出しは右への距離です。

```text
右 -1  0  1  2  3
    .  B  .  .  .   奥 3  ← [0, 0, 3]
    .  .  .  .  .   奥 2
    C  C  C  .  .   奥 1
    C  Q  C  .  B   奥 0  ← [3, 0, 0]
    C  C  C  .  .   奥 -1
```

```json
[
  {
    "name": "l_shaped_demo",
    "mappings": { "C": "minecraft:iron_block" },
    "layers": [
      { "rows": ["CCC", "CQC", "CCC"] }
    ],
    "tierStructures": [
      {
        "name": "l_shaped_pillar",
        "component": "booster",
        "mode": "count",
        "offsets": [
          [3, 0, 0],
          [0, 0, 3]
        ]
      }
    ]
  },
  {
    "name": "l_shaped_pillar",
    "mappings": { "B": "minecraft:gold_block" },
    "layers": [
      { "rows": ["B"] }
    ]
  }
]
```

`mode` が `"count"` なので、2 箇所の両方に柱が立てば `component_tier('booster')` は 2、片方だけなら 1 です。

**左右の対に置く**: `Q` の左右 3 マスに柱を置く例です。右を正、左を負で数えるので、右の位置の 1 つ目の値の符号を反転すると左の位置になります（機械エディターの「+ 配置位置」も同じ反転で追加します）。

```text
右 -3  -2  -1   0   1   2   3
    B   .   C   Q   C   .   B   奥 0
```

```json
[
  {
    "name": "twin_demo",
    "mappings": { "C": "minecraft:iron_block" },
    "layers": [
      { "rows": ["CCC", "CQC", "CCC"] }
    ],
    "tierStructures": [
      {
        "name": "twin_pillar",
        "component": "booster",
        "mode": "count",
        "offsets": [
          [3, 0, 0],
          [-3, 0, 0]
        ]
      }
    ]
  },
  {
    "name": "twin_pillar",
    "mappings": { "B": "minecraft:gold_block" },
    "layers": [
      { "rows": ["B"] }
    ]
  }
]
```

どちらの例でも、機械の向きを変えると図全体が `Q` を中心に回ります。

### ゲーム内での表示

- **WAILA**: 形成した機械に部品ごとの Tier が表示されます（例: `Tier: booster 2, casing 3`）。
- **NEI**: `Q` を持たない副構造には個別ページが作られず、本体の構造ページに部品名のスライダーと「Tier: booster 2 if … stands at 1 of 2 spots」の案内が表示されます（`tier` モードでは条件を満たす副構造を全 `offsets` に、`count` モードでは先頭から指定個数分だけ配置）。副構造を構成するブロックの用途検索からも本体ページが開きます。
- **設計図**: 設定画面に部品名の行が表示され、選択した Tier の副構造がホログラム表示・建造されます。

---

## 9. 繰り返す層（`repeat`）

層に `repeat` を設定すると、その層を `min` 回から `max` 回まで連続して並べた任意の構成で機械が形成されます。煙突や高炉の胴体のように、高さや長さが可変の機械を 1 つの定義で記述できます。

```json
{
  "name": "tall_furnace",
  "layers": [
    { "rows": ["CCC", "CCC", "CCC"] },
    { "name": "body", "rows": ["CCC", "C_C", "CCC"], "repeat": { "min": 1, "max": 8 } },
    { "rows": ["CIC", "OQE", "CCC"] }
  ],
  "speedMultiplier": "1 + 0.5 * (slice_count - 1)"
}
```

| キー | 型 | 説明 |
| :--- | :--- | :--- |
| `repeat.min` | 整数 | 最小回数（0 以上、省略時は 1）。0 にするとこの層がない形でも形成可能 |
| `repeat.max` | 整数 | 最大回数（`min` 以上かつ 1 以上、上限なし。省略時は `min` と同じ） |

- 層は `layers` の並び方向に伸びます（横向き機械では上下、`defaultFacing` が `UP` / `DOWN` の機械では奥行き方向）。前後の層は回数に応じて移動します。
- 設置された段数が `min`〜`max` に収まる場合、最も長い段数で形成されます。機械は未形成の間は毎 tick、形成後も 5 tick ごとに、長い段数から順に検査するため、範囲が広いほど読み込みと判定の負荷が上がります。
- 形成された段数は式の `slice_count`（引数なしで合計、`slice_count('body')` で名前指定）で参照できます。繰り返し層がない構造では 0 です。構造自身の式にその構造にない名前を書くと、0 のまま `errors.txt` に警告が出ます。

### 複数配置とセット繰り返し

`repeat` を設定した層は 1 つの構造内に複数配置できます。複数層をまとめて繰り返す場合は、`name`・`repeat`・`layers` を持つセットを `layers` 内に記述します。

```json
"layers": [
  { "rows": ["CCC", "CCC", "CCC"] },
  { "name": "body", "rows": ["CCC", "C_C", "CCC"], "repeat": { "min": 1, "max": 4 } },
  { "name": "coil", "repeat": { "min": 0, "max": 3 }, "layers": [
    { "rows": ["GGG", "G_G", "GGG"] },
    { "rows": ["CCC", "C_C", "CCC"] }
  ] },
  { "rows": ["CIC", "OQE", "CCC"] }
]
```

- 繰り返し層とセットをまとめて「繰り返し」と呼び、名前で区別します。層の `name` は繰り返し・セット・`slice_count('...')` で参照する層のみ必要です。
- 段数は前方の繰り返しから長い方を優先して探索します。
- 組み合わせ総数（各繰り返しの `max - min + 1` の積）が 1,024 を超える場合は、繰り返しが 1 つでも、高負荷になる可能性があるという警告が読み込み時に `errors.txt` へ出ます（構造自体は登録されます）。形成後も 5 tick ごとに長い組から順に試すため、負荷は形成した後も続きます。
- 隣接する繰り返しが同一形状として解釈され得る場合も `errors.txt` へ警告が出ます（構造自体は登録されます。間に別形状の層を 1 層挟むことで回避できます）。
- 次の場合は読み込みエラーになります。
  - `repeat` を付けた層またはセットにコントローラー `Q` が含まれる
  - `min < 0`、`max < min`、または `max < 1`
  - 同じ名前の繰り返しが 2 つ以上ある
  - セットに `repeat` がない、セット内が空、セットの中にセットがある、またはセット内の層が個別に `repeat` を持つ

> [!NOTE]
> - ホログラム表示・自動建造は設計図画面で選んだ段数で行われます。NEI 構造ページには繰り返しごとのスライダーと `Repeats: body x1-8` などの案内が表示され、WAILA には形成された段数が表示されます。
> - 構造 IO などで座標を参照する場合は、繰り返し層より前のマスを基準にしてください（後ろのマスは段数に応じて座標がずれます。記号指定であれば段数に関係なく動作します）。
> - `tierStructures` の副構造に `repeat` を設定しても、副構造は常に `min` 段で判定されます。

