# レシピ JSON リファレンス

マルチブロック機械のレシピを定義する JSON のリファレンスです。レシピファイルは `config/diymultiblock/recipes/` 配下に UTF-8 で配置してください。

ゲーム内で組み上がった機械のポートからレシピを生成する場合は [レシピのキャプチャ](../workflow/recipe-capture.md)、フォームで編集する場合は [機械エディター](../workflow/editor.md) を利用できます。

## 関連ドキュメント

- [条件 (Conditions)](./conditions.md) — 稼働・停止条件の書き方
- [デコレーター (Decorators)](./decorators.md) — 確率・追加出力・重み付き抽選・採掘回収・触媒
- [式リファレンス＆実用例集](./expressions.md) — 動的数量・NBT・変数・関数一覧
- [構造 IO リファレンス](../structures/structure-io.md) — `structure` 入出力のパターン定義

---

## 1. ファイル構成とグループ

レシピファイルは、`group` と `recipes` を持つオブジェクト形式、レシピ配列のみの形式、または単体レシピオブジェクトのいずれでも記述できます。

```text
{
  "group": "マシン名",
  "recipes": [
    { ... レシピ定義 1 ... },
    { ... レシピ定義 2 ... }
  ]
}
```

- **グループ決定の優先順**: 各レシピの `group` → ファイル先頭の `group` → `"default"`（`recipeGroup` 未指定の構造で稼働）。レシピ配列のみ・単体レシピのファイルには先頭 `group` がないため、各レシピの `group` → `"default"` となります。
- **コメント**: `//` と `/* */` を書けます（読み込み時は無視）。ただし `captured/` 配下のファイルにコメントを書くと `/dmb recipe save` による上書き保存が拒否され、機械エディターもコメント付きファイルを開けません。エディター上でも残したいメモはファイル先頭の `"_comment"` キーに記述してください（読み込み時は無視）。

---

## 2. レシピのプロパティと優先順位

| キー | 型 | 意味 |
|---|---|---|
| `group` | 文字列 | 対象レシピグループ（機械の `recipeGroup` と紐付け）。指定時はファイルの `group` を個別上書き。NEI の見出しには、このグループを使う機械の表示名が出ます（複数の機械で共有し、同名の機械もなければグループ名のまま） |
| `duration` | 数値 / 式 | 作業量。**時間ではありません**（速度倍率で割られます） |
| `inputs` | 配列 | 入力一覧（[§3](#3-入出力の指定)） |
| `outputs` | 配列 | 出力一覧（[§3](#3-入出力の指定)） |
| `conditions` | 配列 / オブジェクト | レシピ固有の条件（[条件 (Conditions)](./conditions.md)） |
| `conditionPolicy` | 文字列 | 稼働中にこのレシピ自身の `conditions` を満たさなくなったとき、または `perTick` で消費する入力が足りなくなったときの挙動（`pause` / `abort`、既定: `pause`） |
| `onStart` | 文字列 / 配列 | レシピ開始後に実行する `var()` の代入（[式リファレンス](./expressions.md#機械の変数-var)） |
| `onComplete` | 文字列 / 配列 | 出力を渡し終えた後に実行する `var()` の代入 |
| `decorators` | 配列 | 確率・追加出力・採掘回収などの拡張（[デコレーター](./decorators.md)） |
| `tiers` | オブジェクト | 要求する部品ごとの Tier（例: `{"glass": 1, "casing": 3}`） |
| `priority` | 数値 | レシピ選択の優先度 |
| `name` | 文字列 | 表示名。`registryName` 未指定時はここから自動生成（小文字化・空白を `_` 変換・あらゆる言語の文字・数字・`_` 以外を除去）。両方ないか空になった場合は `<group>_<n>`（重複時は `_2`・`_3`…）。並び順で変わるため、継承元レシピには必ず `registryName` を明記してください |
| `registryName` | 文字列 | 継承やログで参照される識別名（[§7](#7-レシピの継承と-foreach)） |
| `parent` | 文字列 | 継承元の `registryName` |
| `abstract` | 真偽値 | 継承専用レシピにするフラグ |
| `forEach` / `except` / `overrides` | オブジェクト / 配列 | 素材・変数ごとの一括展開（[§7](#素材ごとにレシピを展開するforeach)） |

> [!NOTE]
> `speedMultiplier` / `energyMultiplier` / `batchMin` / `batchMax` / `durationPolicy` は**構造 JSON 側**のキーです（レシピ側に記述しても読み込まれません）。
>
> `conditionPolicy` は構造 JSON とレシピの双方にあり、構造側は機械全体の稼働条件、レシピ側はそのレシピ自身の `conditions` と、`perTick` で消費する入力の不足に対して個別に適用されます。

### 優先順位

一致するレシピが複数ある場合、次の優先順で選択・実行されます。

1. 要求される最大 Tier（より高い Tier を要求するレシピ）
2. 優先度（`priority` が大きいレシピ）
3. 入力の種類数（より多くの種類の入力を持つレシピ）
4. アイテム入力の総数（要求するアイテム合計数が多いレシピ）
5. `registryName`（ここまですべて同じ場合は名前の昇順）

---

## 3. 入出力の指定

入出力の種類はオブジェクト内のキーから自動判定されます（`type` で明示することも可能）。

| キー | 種別 | 補足 |
|---|---|---|
| `item` | アイテム | `meta` でメタデータ指定。入力で省略するとメタデータ 0 のアイテムのみに一致します（すべてを受け付けるには `32767`） |
| `ore` | アイテム | 鉱石辞書名。出力では最初に登録されたアイテムを生成 |
| `fluid` | 液体 | `amount` は mB |
| `gas` | ガス | `amount` は mB |
| `energy` | エネルギー | **既定で毎 tick**（`perTick` 省略時は `true` 扱い）。1 回きりの総量にするには `"perTick": false` を明示 |
| `mana` | マナ | `perTick` 指定がない限り 1 回のみ |
| `essentia` / `vis` | アスペクト | 値はアスペクト名。`essentia` の入力で `amount` を省略すると 8。`vis` の `amount` は centi-vis（100 で 1 vis）で、入力で省略すると毎 tick 10（`perTick` を書けばそちらに従う）。どちらの入力も 0 以下は読み込みエラー |
| `symbol` | ブロック | 構造内の記号位置を操作（[§5](#5-ブロックsymbol)） |
| `structure` | 構造 IO | ブロックの配置全体を操作（[§6](#6-構造-iostructure)）。`"type": "structure"` を明記（`symbol` のみではブロック扱い） |
| `redstone` | レッドストーン | レッドストーンポートの信号（[下記](#レッドストーン入出力)） |

```json
{ "item": "minecraft:coal", "amount": 64 }
{ "fluid": "water", "amount": 1000 }
{ "energy": 100, "perTick": true }
{ "essentia": "ignis", "amount": 10 }
```

- **触媒（消費しない入力）**: `"consume": false` を指定した入力は消費されません。その入力の `nbt` に書いた代入も適用されないため、使用回数を NBT で数える触媒は作れません。
- **同じポートを使う入出力**: 消費する入力は、同じアイテムを 2 つの入力で二重カウントしないよう、まとめて確認します（`cobblestone` を名前と鉱石辞書で 1 個ずつ求めるレシピには 2 個必要です）。書いた順で足りない場合は、条件が厳しい（一致する対象が少ない）入力から優先して割り当てます。出力も同様で、全部が入る空きがなければレシピを開始せず、完了時は全部入るまで待ちます。触媒と、開始時の分と `perTick` の分は互いに取り合いません。
- **ポート番号の絞り込み**: `index` を指定すると、構造マッピングで同じ `index` が割り当てられたポートのみ対象にします（ビス入力を除く）。
- **数値の上限**: 数値リテラルで指定できる数量・作業量の上限は `2147483647` です（超過すると読み込みエラー）。これを超える数量が必要な場合は `"amount": "3000 * 1000000"` のように式で記述してください（入力側は実行時に `long` で扱われます。アイテムと液体の出力も同様です。その他の出力は 1 回あたり `2147483647` が上限）。

### `perTick`（稼働中の継続消費・生成）

`perTick` を指定した資源は開始時の一括処理ではなく、稼働中に継続して消費・生成されます。真偽値のほか、数値で実行間隔（作業量単位）を指定できます。

```json
{ "energy": 100, "perTick": true }
{ "fluid": "water", "amount": 50, "perTick": 3 }
```

> [!IMPORTANT]
> **`perTick` の間隔は実 tick ではなく作業量基準です。** 速度倍率 1.5 の機械は 1 tick に 1.5 の作業を進めるため、`perTick` 資源も 1 tick あたり 1.5 回分消費します（間隔 1 の場合は 1 回と 2 回が交互に発生）。
>
> レシピ 1 回あたりの総消費回数は `ceil(duration / interval)` で速度にかかわらず一定になりますが、高速な機械ほど 1 tick あたりの瞬間消費量が増えるため、ポートのバッファ容量は瞬間消費に耐えられる大きさが必要です。

機械性能に応じて総消費量を変えたい場合は、数量を式で記述します。構造の `energyMultiplier` はレシピが `energy_multi` を参照した場合のみ適用されます。

| やりたいこと | 書き方 |
|---|---|
| 速いほど総量が増える | `"energy": "100 * speed_multi"` |
| 速いほど総量が減る | `"energy": "100 / speed_multi"` |
| 速度と無関係（既定） | `"energy": 100` |
| 構造の `energyMultiplier` に従う | `"energy": "100 * energy_multi"` |
| Tier の二乗で増える | `"energy": "100 * tier ^ 2"` |

#### 稼働中に足りなくなったとき

`perTick` で消費する入力（エネルギー・マナ・液体・アイテムなど、種類は問いません）が稼働中に足りなくなったときの挙動は、レシピの `conditionPolicy` で決まります。

| 値 | 挙動 |
|---|---|
| `pause`（既定） | 足りるようになるまで待ち、続きから再開します |
| `abort` | レシピを破棄します。**開始時と稼働中に消費した分は返却されません** |

- どちらの場合も、1 つでも足りない tick には、ほかの `perTick` の入力も消費しません。
- `abort` のレシピは、開始時に消費する分と、最初の 1 tick に消費する分がそろうまで開始しません。速度倍率が高い機械では、1 tick に数回分が必要です。
- `"consume": false` の入力や `perTick` のレッドストーン入力が足りないとき、出力の空きが無いときは、`abort` でも待ちます。

> [!WARNING]
> `abort` のレシピは、破棄された後も材料と資源がそろえば次の 1 回を開始します。供給が消費に追いつかない機械では、材料を失い続けます。

### レッドストーン入出力

`redstone` はレッドストーンポートの信号を入出力として扱います。値は信号強度（0〜15）で、式も使用できます。強度は数量ではないためバッチ倍率の影響を受けません。

```json
{ "redstone": 8 }
{ "redstone": 8, "perTick": true }
{ "redstone": 15 }
{ "redstone": 15, "perTick": true, "strong": true }
```

| 向き | `perTick` なし | `perTick: true` |
|---|---|---|
| `inputs` | 開始時にレッドストーン入力ポートの最大信号がこの強度以上なら開始（開始後は不問） | 稼働中も毎 tick 監視し、不足している間は待機 |
| `outputs` | 完了時にこの強度のパルスを出力（約 0.5 秒で消灯） | 稼働中ずっと出力し、停止後約 0.5 秒で消灯 |

- `index` で対象ポート番号を絞り込め、出力の `strong: true` で隣接ブロック越しにも伝わる強い信号になります。
- 構造の `redstoneOutputs` も同じポートへ出力している場合は強い方が優先されます。
- 対応するレッドストーンポートがない機械では、そのレシピは開始しません。

### 動的数量（式による数量指定）

`amount` には固定数値の代わりに[式](./expressions.md)を記述できます。

```json
{
  "name": "Iron to water",
  "inputs":  [ { "item": "minecraft:iron_ingot", "amount": "tier * 10 + 5" } ],
  "outputs": [ { "fluid": "water", "amount": "energy_p * 1000" } ]
}
```

- 評価結果は整数に切り捨てられ、負の値は 0 として扱われます。
- バッチサイズは数量に自動で掛かります（式の中で `batch` を掛けると二重に適用されます）。
- 文字列による式記述のほか、JSON オブジェクトによる[構造化形式](./expressions.md#7-構造化形式json-オブジェクト記法)も使用できます。

---

## 4. アイテムの NBT と `nbtList`

アイテム入出力では NBT の照合（入力）と書き換え（入出力両方）が可能です。

> [!TIP]
> ゲーム内で手に持ったアイテムの ID・メタ値・NBT を確認するには `/dmb nbt hand`（`/dmb hand`）、視線先ブロックの TileEntity NBT を確認するには `/dmb nbt look` を使います。`/dmb nbt hand save` を実行すると `config/diymultiblock/nbt/<item>_<n>.json` へ NBT を書き出せます。

### `nbtMatch` による照合モード

| 値 | 意味 |
|---|---|
| `ignore`（既定） | NBT を照合しません（`nbt` または `nbtList` を記述した場合を除く）。エンチャント本も通常の本と同様に扱います |
| `exact` | NBT が完全一致するアイテムのみ受け付けます |
| `none` | NBT を持たないアイテムのみ受け付けます |

```json
{
  "item": "minecraft:paper",
  "nbtMatch": "exact",
  "nbt": [ "nbt('display.Name') = 'Ticket'", "nbt('uses') = 3i" ]
}
```

- `exact` 指定時、`nbt` の代入式はタグ全体を表現します。空のタグへ代入式を適用した結果と入力アイテムのタグが型も含めて完全一致する必要があります（`3i` と `3s` は別扱い。数値には[型サフィックス](./expressions.md#型サフィックス)を付けてください）。`nbt` 未指定の `exact` は NBT なしのアイテムのみ受け付けます。
- リテラル値を `=` で代入する式のみから期待タグを構築するため、`+=` や `tier` 等の変数・条件式・`nbtList` を含む場合は式による照合になります。

> [!WARNING]
> **`nbt` または `nbtList` を記述すると、`nbtMatch` がなくても照合が有効になります。** いずれかが記述されている場合（上の `exact` を除く）は式で判定されます。既定の `ignore` が機能するのは両方とも省略した場合のみです。
>
> - NBT を持たないアイテムは、空の NBT として条件を調べます。`!has_nbt('owner')` や `nbt('uses') < 3` なら、NBT のない新品も受け付けます。
> - 代入だけの `nbt`（`exact` を除く）は条件にならないため、NBT のないアイテムも受け付けます。
> - `nbtList` を書くと、対象のリストがないアイテムは受け付けません。

### アイテムの NBT を調べる

入力の `nbt` に条件式を書くと、すべての行が成り立つアイテムだけを受け付けます。この行の中の `nbt('キー')` と `has_nbt('キー')` は、スロットのアイテムの NBT を読みます。

```json
"inputs": [{
  "item": "minecraft:paper",
  "amount": 1,
  "nbt": [
    "!has_nbt('owner')",
    "nbt('uses') < 3"
  ]
}]
```

- 上の例は、`owner` がなく `uses` が 3 未満の紙を受け付けます。`uses` のない新品も受け付けます。
- 文字列の NBT は `nbt('owner') == 'Steve'` のように比べられます。
- 代入の行（`=` `+=` `-=` `*=` `/=`）は条件ではありません。代入は、消費したあとにスロットへ残ったアイテムへ書き込みます。右辺の `nbt('キー')` も、書き込む前のアイテムの値を読みます。書き込む行がなければ、残ったアイテムに NBT は付きません。
- `nbt('C', 'キー')` は、構造の記号 `C` の TileEntity を読みます。同じ入力の `amount` や `meta` の式にある `nbt('キー')` は、機械本体を読みます。

### 設計図を作るレシピ

コントローラーは設計図がないと動作しないため、サバイバルモードで使う機械には設計図の入手手段が必要です。設計図の `customStructure` タグに構造の `name` を書き込むと、その機械の設計図になります。

```json
"outputs": [{
  "item": "diymultiblock:machine_blueprint",
  "amount": 1,
  "nbt": [ "nbt('customStructure') = 'MyMachine'" ]
}]
```

`group` を `BlueprintMaker` にすれば、サンプルの Blueprint Maker で作れます。同梱の `recipes/blueprint_maker.json` のレシピを複製し、`registryName`・`name`・目印のアイテム・構造の `name` を変更してください。目印が他のレシピと同じだと、一方のレシピは実行されません。

### `nbtList`（リスト型 NBT の照合・書き換え）

`ench`（エンチャント）や `Items`（インベントリ）のようなリスト型 NBT を操作します。

```json
"nbtList": {
  "path": "ench",
  "ops": [
    { "id": 16, "lvl": ">=5" },
    { "id": 20, "lvl": 0 },
    { "id": 34, "lvl": "+1" }
  ]
}
```

| キー | 既定値 | 意味 |
|---|---|---|
| `path` | `"Items"` | 対象リストのキー名（直下のみ。ドット区切りは不可） |
| `ops` | なし | リスト要素に対する条件・操作の配列 |

`ops` の各要素では、値の記法によって条件か書き換え操作かが決まります。

| 書き方 | 動作 |
|---|---|
| `">=5"` `"<=5"` `">5"` `"<5"` `"==5"` `"!=5"` | 条件 |
| `"+1"` `"-1"` | 現在値に加算 / 減算 |
| `5`（数値または通常の文字列） | 値を上書き |
| `0` | 要素を削除 |

> [!WARNING]
> **数値の `0` は「0 を代入」ではなく「削除」として解釈されます。** ただし同一 `ops` 要素内に相対変更（`"+1"` 等）が含まれる場合（例: `{"Slot": 0, "Count": "+1"}`）や、識別キー（`id`・`Id`・`Slot`・`Name`）以外に書き込む値が 1 つ以上含まれる場合（例: ポーション効果 `{"Id": 1, "Amplifier": 0, "Duration": 3600}`）は「0 を設定」として扱われます。明示的に削除したい場合は他の書き込みと混ぜないでください。

#### ポーション出力

`minecraft:potion` の出力では `CustomPotionEffects` から効果を読み取ります（1 要素に `Id`・`Amplifier`・`Duration`［tick］を記述）。

```json
{ "item": "minecraft:potion", "meta": 8194, "amount": 1, "nbtList": {
  "path": "CustomPotionEffects",
  "ops": [ { "Id": 1, "Amplifier": 0, "Duration": 3600 } ] } }
```

> [!WARNING]
> 飲んだ際の効果は `CustomPotionEffects` で決まり、メタ値は見た目と液体の色を決定します。**メタ値 0 では「水入り瓶」表示となりツールチップに効果が出ないため、0 以外かつ望む色のポーションのメタ値を指定してください。**

#### 複数のリストを扱う

1 つの入出力で 2 つ以上のリストを操作する場合は、`nbtList` を配列形式で記述します（単体オブジェクト形式も使用可）。

```json
"nbtList": [
  { "path": "StoredEnchantments", "ops": [ { "id": 16, "lvl": ">=1" } ] },
  { "path": "ench", "ops": [ { "id": 34, "lvl": "+1" } ] }
]
```

入力ではすべての操作が成り立つときだけ受け付け、書き換えは記述順に適用されます。

---

## 5. ブロック（`symbol`）

`symbol` は構造内の指定記号位置にあるブロックを検知・操作します。キー名は `replace`（操作前）と `block`（操作後）に統一されています。

| キー | 意味 |
|---|---|
| `symbol` | 対象記号（構造定義のマッピング） |
| `replace` | 条件 / 操作前ブロック ID |
| `block` | 結果 / 操作後ブロック ID |
| `consume` | `true` でブロックを消費（入力専用） |
| `optional` | `true` なら対象がなくてもレシピを開始・完了可能 |
| `amount` | 操作する最大個数（式が使用可能） |
| `nbt` | 出力では設置ブロックの TileEntity へ書き込む NBT、入力では対象ブロックの TileEntity が満たすべき条件（[詳細](#ブロックの-nbt-を調べる)）。`nbtList` も使用可 |
| `nbtMatch` | 入力専用。`none` なら NBT を持たないブロックのみ受け付けます |

ブロック ID は `modid:name`、`modid:name:meta`、`modid:name:*` の形で書きます（`minecraft:` も省略できません）。

出力の `block` のメタ値は 0 以上の整数に限ります。`modid:name:*` や負の数は読み込みエラーとなり、そのレシピはスキップされて理由が `errors.txt` に記録されます。`*` が使えるのは `replace` と入力だけです。

| # | ケース | 入出力 | 設定例 | 挙動 |
| :--- | :--- | :--- | :--- | :--- |
| 1 | 存在確認 | `inputs` | `"block": "minecraft:stone"` | 石の存在を確認 |
| 2 | 必須消費 | `inputs` | `"block": "minecraft:stone", "consume": true` | 開始時に石を除去 |
| 3 | 任意消費 | `inputs` | `"consume": true, "optional": true` | 開始時にブロックがあれば除去 |
| 4 | 入力置換 | `inputs` | `"replace": "A", "block": "B"` | 開始時に A を B に変換 |
| 5 | 新規設置 | `outputs` | `"block": "minecraft:gold_block"` | 完了時に金を設置 |
| 6 | 必須置換 | `outputs` | `"replace": "minecraft:stone", "block": "minecraft:gold_block"` | 完了時に石を金に置換 |
| 7 | 任意置換 | `outputs` | `"replace": "minecraft:stone", "block": "minecraft:gold_block", "optional": true` | 完了時に石があれば金に置換 |

> [!NOTE]
> 一部の TileEntity は設置時にクラッシュの原因になる場合があります（Angelica + Et Futurum 環境のビーコンで確認）。不具合を発見した場合は Issue で報告してください。

### ブロックの NBT を調べる

入力の `nbt` に条件式を書くと、すべての行が成り立つブロックだけを受け付けます。`nbt('キー')` と `has_nbt('キー')` は対象ブロックの NBT を読みます。

```json
"inputs": [{
  "symbol": "C",
  "block": "modid:battery",
  "nbt": [
    "has_nbt('energy')",
    "!has_nbt('owner')",
    "nbt('energy') >= 1000",
    "nbt('energy') -= 1000"
  ]
}]
```

- 代入の行（`=` `+=` `-=` など）は条件ではなく、レシピ開始時に対象ブロックの値を書き換えます。足りるかどうかは調べないため、上の例のように `>=` の行を添えてください。
- `nbt` または `nbtList` を書くと、TileEntity を持たないブロックは受け付けません（`!has_nbt(...)` だけの場合も同じです）。
- 文字列の NBT は `nbt('owner') == 'Steve'` のように比べられます。
- ブロックにはアイテムのような完全一致の照合がありません。`"nbtMatch": "exact"` は、単独では `none` と同じ動作になり、`nbt` や `nbtList` があれば無視されます。座標と `id` 以外の値を保存する TileEntity は NBT ありとみなされます。

### ブロックの NBT を書き換える

`nbt` に代入式を記述します。左辺は書き込み先（設置ブロックの NBT）、右辺は任意の式で、`nbt('C', ...)` のように構造内の別記号ブロックから値を読んで書き込めます。

```json
"outputs": [{
  "symbol": "D",
  "block": "modid:battery",
  "nbt": [
    "nbt('energy') = nbt('C', 'stored_power')",
    "nbt('tier') = tier.casing"
  ]
}]
```

`+=` `-=` `*=` `/=` は、出力先の位置にあったブロックの値を元に計算します。

```json
"outputs": [{
  "symbol": "D",
  "replace": "modid:battery",
  "block": "modid:battery",
  "nbt": [ "nbt('stored_energy') += 1000" ]
}]
```

- 完了時にブロックが残っていればその時点の値を、入力で消費されていればレシピ開始時の値を使います。キーがなければ 0 から計算します。
- 引き継ぐのは式に書いたキーだけです。ほかの NBT は設置したブロックの初期値になります（同じブロックで置き換えた場合は元のまま残ります）。
- 出力の `nbtList` は元のブロックのリストを引き継がず、空のリストから始まります。
- `per_position_probability` と `random_block_output` の出力では、入力で消費されたブロックの値は引き継がれません。

---

## 6. 構造 IO（`structure`）

`symbol` がブロックを個数単位で扱うのに対し、`structure` はブロックの配置全体を 1 単位として扱います。

```json
{ "type": "structure", "pattern": "altar_core", "symbol": "P", "consume": true }
```

| キー | 意味 |
|---|---|
| `pattern` | パターン名（`config/diymultiblock/structure_io/` で定義） |
| `symbol` | パターンの基準となるブロックの記号 |
| `amount` | 一致・配置を要求するアンカー数（既定: 1） |
| `pick` | 出力専用。有効候補から `"first"`（既定）または `"random"` で選択 |
| `consume` | 入力専用。一致した配置全体を除去 |
| `optional` | 一致しなくてもレシピを開始・完了可能 |

パターンの書き方・アンカー規則・確率や形状生成の詳細は [構造 IO リファレンス](../structures/structure-io.md) を参照してください。

---

## 7. レシピの継承と `forEach`

### レシピの継承（`abstract` / `parent`）

`abstract` レシピに共通プロパティをまとめ、子レシピから `parent` で継承できます。

```json
{
  "registryName": "base_miner",
  "abstract": true,
  "duration": 200,
  "inputs": [ ... ]
}
```

```json
{ "parent": "base_miner", "outputs": [ ... ] }
```

- `inputs`・`outputs`・`conditions` は親の要素が先、子の要素が後の順で連結されます。
- その他のキー（`duration`・`decorators`・`tiers` など）は子側に定義がない場合のみ親から引き継ぎます（子が独自の `decorators` を定義すると親の `decorators` は上書きされます）。
- `registryName`・`parent`・`abstract` は継承されず、`abstract` レシピ自体は稼働レシピとして登録されません。
- `parent` は全レシピファイルを横断して `registryName` で検索します。一致する親が見つからない場合は警告を出し、親なしで読み込みます。

### 素材ごとにレシピを展開する（`forEach`）

`forEach` を記述すると、1 つの定義から変数の組み合わせ数だけレシピを自動展開できます。

```json
{
  "registryName": "press_plate",
  "group": "press",
  "duration": 100,
  "forEach": { "m": { "material": "ingot*" } },
  "except": ["Iron"],
  "overrides": [ { "for": ["Gold", "Platinum"], "duration": 400 } ],
  "inputs": [ { "ore": "ingot{m}" } ],
  "outputs": [ { "ore": "plate{m}" } ]
}
```

鉱石辞書に `ingotIron`・`ingotGold`・`ingotCopper` と `plateGold`・`plateCopper` が登録されている場合、`press_plate_Copper`（作業量 100）と `press_plate_Gold`（作業量 400）へ展開されます（`Iron` は `except` で除外）。

`forEach` の各キーが変数名となり、値には 3 通りを指定できます。

| 値 | 展開対象 | `ingotIron` のときの `{m}` |
|---|---|---|
| `"ingot*"` | パターンに一致する全鉱石辞書名（`*` は任意文字列） | `ingotIron` |
| `{ "material": "ingot*" }` | 一致した名前の `*` 部分のみ（`*` はちょうど 1 つ） | `Iron` |
| `["Iron", "Gold"]`、`[1, 2, 3]` | 列挙した値を記述順に展開 | その値 |

- レシピ内の文字列に `{m}` と書くと変数値へ置換されます。文字列全体が `"{t}"` のみで値が数値の場合は数値型になるため、`"duration": "{t}"` のように記述できます。
- 変数を複数記述すると全組み合わせを生成します（例: 2 種 × 2 種 = 4 件）。
- 生成されるレシピ名は `<registryName>_<値>` です（大文字・小文字保持、空白は `_`、記号は除去、複数変数は記述順に `_` 連結）。
- 展開後の `ore` 名が鉱石辞書に存在しない組み合わせは生成をスキップしてログに記録します（エラーにはしません）。
- `except` で除外する値を列挙できます。組み合わせのいずれかの値が該当すると生成されません。
- `overrides` は値ごとにプロパティを上書きします。各要素の `for`（単体または配列）に一致したレシピを上書きし、複数一致時は後の要素が優先されます。1 要素 1 値の場合は `"overrides": { "Gold": { "duration": 400 } }` とも記述できます。
- `forEach`・`except`・`overrides` も継承されます。`abstract` レシピに書いた `forEach` は子レシピごとに子の名前で展開されます。
- 変数名に英数字と `_` 以外が含まれる場合、値の形式が不正な場合、未定義変数を `{x}` で参照している場合は `errors.txt` に記録され、1 件も生成されません（NBT テキストなど単純な変数名以外の `{...}` は置換されずそのまま残ります）。
- すべての変数が明示リストの場合、`for` に取り得ない値を書くと記述ミスとして `errors.txt` に報告されます（鉱石辞書パターンを含む場合はチェックしません）。
- 実例として、同梱の加圧粉砕機（Pressurized Crusher）のレシピ `crusher_ingot_to_dust` を参照してください。すべての `ingot*` を対象に展開し、各インゴットを同じ素材の `dust{m}` へ粉砕します。

---

## 8. NEI での見え方

- **作業量と時間**: 矢印の下に `作業量 200` と `（10 秒）` の 2 行で表示されます（秒数は速度 1 基準の値であり、機械の速度によって変動します）。
- **構造 IO**: パターンの小型 3D プレビューが回転表示され、クリックで詳細ページが開きます（BlockRenderer6343 が必要）。
- **式と論理条件**: 式で書かれた数量・作業量は選択中の Tier で計算されます（[式リファレンス](./expressions.md#nei-での見え方)）。論理条件は `(A) かつ (B)`・`(A) または (B)`・`否定 (A)`・`nand(A, B)` のように、バイオームの温度・湿度範囲は `temp[0.5, ]` のように表示されます。
