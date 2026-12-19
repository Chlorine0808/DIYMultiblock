# デコレーター (Decorators)

デコレーターは、レシピの実行中や完了時に追加の挙動（成功率・追加出力・重み付き抽選・ブロック採掘回収・触媒要件など）を付与する仕組みです。条件と同じ 3 通りの書き方（`type` 明示 / キーで型を指定 / プロパティから推論）が使用できます。

## 関連ドキュメント

- [レシピ JSON リファレンス](./format.md)
- [条件 (Conditions)](./conditions.md)
- [式リファレンス＆実用例集](./expressions.md)
- [構造 IO リファレンス](../structures/structure-io.md)

---

## 1. 種類一覧と基本書式

| `type` 名 | 動作 | 推論に使われるプロパティ |
|---|---|---|
| `chance` | レシピの成功率を設定（失敗時は出力なし） | `chance` |
| `bonus` | 確率で追加出力を生成 | `chance` + `outputs` |
| `weighted_random` | 重み付きリストから出力を抽選 | `outputs`（各要素に `weight`） / `rolls` |
| `requirement` | 実行中に追加条件や触媒を確認（[§5](#5-requirement-デコレーター)） | `condition` / `requirements` |
| `harvest_block` | 除去されるブロックを採掘してドロップ回収（[§4](#4-ブロックを採掘する-harvest_block)） | `fortune` / `silkTouch` / `shear` / `harvestLevel` |
| `per_position_probability` | 座標ごとに確率でブロック出力を差し替え | `chance` + `symbol` + `output` |
| `bonus_block_output` | 確率で追加のブロック出力を配置 | `chance` + `outputs`（先頭が `type: "block"`） |
| `random_block_output` | 記号のマスから `count` マスを選び、マスごとに重みでブロック配置（[§3](#3-ブロック系デコレーターと使い分け-高度な説明)） | `symbol` + `outputs`（`chance` なし） |

```json
"decorators": [
  {
    "chance": 0.5
  },
  {
    "bonus": {
      "chance": 0.1,
      "outputs": [{ "item": "minecraft:diamond", "amount": 1 }]
    }
  },
  {
    "type": "weighted_random",
    "outputs": [
      { "weight": 70, "item": "minecraft:flint",  "amount": 1 },
      { "weight": 30, "item": "minecraft:gravel", "amount": 1 }
    ]
  }
]
```

- `weighted_random` で `rolls` を省略すると 1 回抽選、`weight` を省略すると 1 として扱われます。
- 1 つの `outputs`（`weighted_random` および `random_block_output`）の重み合計の上限は `2147483647` です（0 以下の重みは除外）。
- `per_position_probability` の `output` と、`bonus_block_output` の `outputs` の各要素には、それぞれ自身の `symbol` 指定が必要です。後者の各要素には `"type": "block"` も必須であり、欠けているとレシピ全体が読み込まれません。
- `per_position_probability` と `bonus_block_output` には `chance` が必須です。欠けている・`null` のときは読み込みエラーになります。
- `chance` には数値だけでなく式も記述できます（例: `"chance": "0.1 + tier * 0.05"`）。式が参照する `tier` などの性能値はレシピ開始時の値で固定されるため、完了前に構造を組み替えても確率は変わりません（[式リファレンス](./expressions.md#6-記述可能フィールドと評価タイミング)）。

---

## 2. 抽選の仕組みとバッチ倍率 （高度な説明）

デコレーターは乱数オブジェクトを持ち回すのではなく、機械の評価シードから抽選します。そのため、次の性質が保証されます。

| 性質 | 内容 |
|---|---|
| 同一実行内では常に同じ結果 | 何度評価しても同じ結果になり、セーブ・ロードやチャンク再読み込みを跨いでも変わらない |
| 実行ごとに結果が変わる | 開始 tick と処理回数がシードに混ざるため次回実行時は別の結果になる |
| 機械ごとに結果が変わる | シードに設置座標が混ざるため |
| 位置ごとに結果が変わる | `per_position_probability` と `random_block_output` はブロック座標もシードに混ぜる |
| デコレーター同士は独立 | `decorators` 配列内のインデックスごとに別系統の乱数を使用（抽選しない `requirement` や `harvest_block` もインデックスに数えます）。`bonus` を 2 つ並べても個別に抽選される |

> [!NOTE]
> レシピの `chance` は 1 回の実行につき 1 回だけ抽選され、結果が記録されます。出力先が満杯で待機している間も、抽選をやり直しません。

### バッチとの関係

バッチサイズ `n` は「レシピを `n` 回実行する分を 1 回にまとめたもの」であるため、**抽選も `n` 回実行されます**。

- `bonus` / `bonus_block_output`: `n` 回判定し、当たった回数分だけ出力
- `weighted_random`: `rolls × n` 個を抽選
- `random_block_output`: `count × n` マスを選択（候補マス数を超えた場合は全候補を埋めてエラーなく終了）
- `per_position_probability`: **バッチで倍増しない**（マスごとに「置換するか」を判定する仕組みのため）

`chance` や `count` を式で記述した場合、式は `n` 回それぞれで再評価されます。`random()` を含む式はバッチ内でも 1 回ごとに値が変わるため、合計が単純な `n` 倍にならないことがあります。

> [!TIP]
> **`batch` を式に掛けないでください。** バッチ倍率は Mod 側が自動適用するため、`"count": "5 * batch"` のように書くと二重に掛かります。

---

## 3. ブロック系デコレーターと使い分け （高度な説明）

### `random_block_output`

指定記号のマスから `count` マスを選び、マスごとに重み付き抽選でブロックを 1 つずつ配置します。

```json
{
  "type": "random_block_output",
  "symbol": "O",
  "count": 2,
  "outputs": [
    { "weight": 3, "replace": "minecraft:glass", "block": "minecraft:stained_glass:14" },
    { "weight": 1, "replace": "minecraft:glass", "block": "minecraft:stained_glass:11" }
  ]
}
```

| キー | 既定値 | 意味 |
|---|---|---|
| `symbol` | 必須 | 抽選対象のマス記号 |
| `count` | すべての候補マス | 配置するマス数（式も記述可能） |
| `outputs` | 必須 | ブロック出力の配列（各要素の `weight` 既定値は 1） |

- **候補マス**は、`symbol` のマスのうち `outputs` のいずれか 1 つ以上を配置できるマスです（`replace` 指定時は該当ブロックのあるマスのみ）。
- 候補から `count` マスを選び、選んだマスごとに**そのマスに配置可能な出力のみ**を重み付きで独立抽選するため、1 回の加工で複数種が混在します。
- `count` を省略すると候補となる全マスに配置します（床全体を重みで塗り分ける用途など）。`count` が候補マス数を超えた場合は全候補を埋めて終了します。
- `outputs` の各要素に `symbol` を書いても構いませんが、デコレーターの `symbol` と異なる場合は読み込みエラーになります。
- 旧形式の `selections` も互換読み込みできますが警告が出ます（[レシピ JSON リファレンス](./format.md)）。

### 1 回の加工でブロックを 1 種類だけ選ぶ（`weighted_random` との使い分け）

マス単位ではなく**1 回の加工につき 1 種類のみ**抽選したい場合は、`weighted_random` の `outputs` にブロック出力を記述します。

```json
{
  "type": "weighted_random",
  "outputs": [
    { "weight": 3, "symbol": "O", "replace": "minecraft:glass", "block": "minecraft:stained_glass:14" },
    { "weight": 1, "symbol": "O", "replace": "minecraft:glass", "block": "minecraft:stained_glass:11" }
  ]
}
```

配置できない場合（`replace` に一致するマスがない場合など）は何も配置せずに終了し、再抽選は行いません。`structure` 出力も同様に `weighted_random` へ並べられます（配置箇所ごとに別パターンを抽選したい場合は構造 IO 側の `alternatives` を使用してください）。

---

## 4. ブロックを採掘する `harvest_block`

ブロック入出力によって除去・上書きされるブロックをそのまま消滅させず、採掘ドロップとして回収します。入力で消費されるブロックと出力で上書きされるブロックの両方が対象です。

```json
"decorators": [
  { "type": "harvest_block", "harvestLevel": 2, "fortune": 3 }
]
```

| キー | 既定値 | 意味 |
|---|---|---|
| `harvestLevel` | `0`（数値 / 式） | これより硬いブロックがあるとレシピを開始しません |
| `fortune` | `0` | 幸運レベル（ドロップ数に反映） |
| `silkTouch` | `false` | シルクタッチ（ブロック自体を回収） |
| `shear` | `false` | ハサミ（葉やツタなど `IShearable` ブロックをそのまま回収） |

### 処理が行われるタイミング

| 時点 | 処理内容 |
|---|---|
| レシピ開始前 | 入力・出力双方の対象マスを検査し、採掘レベルを超える硬いブロックがある場合は開始を拒否 |
| 入力除去の直前 | `consume: true` のブロック入力が除去するブロックを採掘（ドロップは完了時に他出力と一緒に渡されるため、ポート満杯時は待機） |
| 出力配置の直前 | ブロック出力が上書きするブロックを採掘（ポートに入りきらない分はその場へドロップ） |

> [!WARNING]
> **`harvestLevel` の既定値は 0（木のツルハシ相当）です。** 書き忘れると構造内に鉄鉱石（レベル 1）が 1 つあるだけでレシピが開始しなくなります（省略時は読み込み時に警告が出ます）。式も使えるため、`"harvestLevel": "tier"` とすると高 Tier ほど硬いブロックを採掘できます。

`silkTouch` と `shear` を両方指定した場合は `silkTouch` が優先されます。

---

## 5. `requirement` デコレーター

`condition`（追加条件）と `requirements`（触媒）の一方または両方を指定します。

```json
"decorators": [
  {
    "type": "requirement",
    "condition": "tier.glass >= 2",
    "requirements": [
      { "item": "minecraft:redstone", "amount": 10 },
      { "energy": 10000 }
    ]
  }
]
```

- `requirements` の各要素は入力と同じ書式で記述し、**消費されません**。開始時および稼働中の毎 tick に確認され、不足するとレシピが停止します。
- 同じ動作は `"inputs": [ { "item": "minecraft:redstone", "amount": 10, "consume": false } ]` でも記述できます。デコレーター側で書く利点は、`parent` によるレシピ継承で親レシピに触媒要件をまとめられる点です（ただし子レシピが独自の `decorators` を定義すると親の `decorators` を上書きする点に注意してください）。
- 構造 JSON 側の `requirements`（必要ポート個数の指定）とは別物です。

---

## 6. NEI での見え方

出力を追加するデコレーターはレシピの出力欄にスロットを並べ、左上に確率を表示し、説明行をツールチップに表示します。出力を追加しないデコレーターは、レシピ下部の情報欄に本アイコン付きで 1 行表示されます。

| `type` 名 | 見え方（例） | ツールチップに出る行 |
|---|---|---|
| `chance` | 確定出力すべてに `25%` | `成功率 25%（失敗時は出力なし）` |
| `bonus` | `outputs` のそれぞれに `10%` | （追加文なし。確率は角の `%` に表示） |
| `weighted_random` | `outputs` のそれぞれに重み割合（`70%` / `30%`） | `以下から重みに応じて 1 個出力（重み 70 / 30）:` |
| `requirement` | 触媒は入力欄に点線枠と「C」印付きで表示。条件は情報行「`追加条件: *条件*`」 | なし |
| `harvest_block` | 情報行「`ブロックを採掘して出力（幸運 3 / 採掘レベル 2 まで）`」 | なし |
| `per_position_probability` | `output` に `5%` | `記号 L の各マスを 5% の確率で以下に変換:` |
| `bonus_block_output` | `outputs` のそれぞれに `50%` | `50% の確率で以下のブロックを追加配置:` |
| `random_block_output` | `outputs` のそれぞれに重み割合 | `記号 O の 2 マスに重みに応じて 1 つ配置（重み 3 / 1）:` |

- 式で記述した `chance` は選択中の Tier で計算され、式そのものもツールチップに残ります（Tier だけでは計算できない場合は `?%`）。
- `harvest_block` は対象マスのブロックに依存するためドロップアイテムを表示しません。
- `consume: false` の入力も触媒として同様に表示されます。
- NEI でアイテム・ブロックのレシピを検索すると、デコレーター経由で出力・配置するレシピもヒットします。

