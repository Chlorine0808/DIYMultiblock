# 構造体システム: JSON フォーマットリファレンス

このリファレンスでは、マルチブロック構造体を定義するための JSON 形式について説明します。ファイルは `config/diymultiblock/structures/` に配置してください。

## 関連ドキュメント

- [構造 IO](./STRUCTURE_IO.md)：この文書と同じ `layers` / `mappings` の書き方で、
  ブロックの配置そのものをレシピの入出力にする仕組みです。ファイルは `config/diymultiblock/structure_io/` に置きます。
  予約記号の扱いは一部違います（`Q` は固定ではなくアンカーの既定値）。
- [式のリファレンス](../recipes/EXPRESSION_REFERENCE.md)：性能係数の式で使える名前
- [機械の稼働条件](../machinery/MACHINE_CONDITIONS.md)：`conditions` の書き方

---

## 1. ファイル構成
ファイルには、オブジェクトを 1 つ、またはオブジェクトの配列を書けます。
`//` と `/* */` のコメントも書けます。読み込みはコメントを読み飛ばします（VS Code などが出すエラーは無視して構いません）。
ただし機械のエディタはコメントのあるファイルを開けません。エディタでも残るメモは、お手本の機械と同じく構造体の `"_comment"` キーに書きます。読み込みはこのキーを無視します。
`default` という名前の特別なオブジェクトには、共通のマッピングを定義できます。同じファイルのすべての構造体がこれを使い、構造体が同じ記号を自分の `mappings` に書いていればそちらが優先されます。

## 2. 主要なプロパティ

| プロパティ | 型 | 説明 |
| :--- | :--- | :--- |
| `name` | 文字列 | 識別子（必須、一意になるように設定）。同じ名前の構造体が 2 つあると、同じファイルでも別のファイルでも、どちらも登録されず `errors.txt` に両方が出ます。`name` の無い構造体はそれだけが読み込まれずエラーになり、同じファイルの他の構造体は読み込まれます |
| `displayName` | 文字列 | 機械の表示名（任意） |
| `icon` | 文字列 | NEI でこの機械を表すアイテム。レシピグループのタブと、レシピ名の横の機械のボタンに使います。`modid:name` か `modid:name:meta` で書きます。無ければ機械のブループリントを使います（任意） |
| `recipeGroup` | 文字列/配列 | この構造体が対応するレシピグループ。無ければ `"default"` |
| `mappings` | オブジェクト | 文字記号とブロックの対応 |
| `layers` | 配列 | 構造体の垂直方向のスライス（上から下へ） |
| `requirements` | 配列 | 構造の認識に必要な要件（ポートなど） |
| `tintColor` | 文字列 | 機械の色（例: `#FF0000`） |
| `speedMultiplier` | Float / 式 | 処理速度（デフォルト: 1.0） |
| `energyMultiplier` | Float / 式 | エネルギー消費（デフォルト: 1.0） |
| `batchMin` | Integer / 式 | レシピの最小バッチサイズ（デフォルト: 1） |
| `batchMax` | Integer / 式 | レシピの最大バッチサイズ（デフォルト: 1） |
| `tier` | Integer | マシンのティア（デフォルト: 0） |
| `controllerOffset` | 配列 `[a, b, c]` | 使われません。コントローラは `Q` を書いた位置に立ちます。→ [§7](#controlleroffset--コントローラの立ち位置) |
| `externalPorts` | 配列（記号） | 外部と繋がってよいポート記号。→ [§7](#externalports--外から繋げるポート) |
| `inputOnly` / `outputOnly` / `bothOnly` | 配列（記号） | その記号の面 IO を固定する。→ [§7](#externalports--外から繋げるポート) |
| `tierStructures` | 配列 | 増設で Tier や個数が上がる副構造。→ [§7](#tierstructures--増設で-tier-が上がる) |
| `modVersion` | 文字列 | 書き出し時に自動で付く、移行用のバージョン。手では書かない |
| `defaultFacing` | 文字列 | 構造体のデフォルトの向き（`UP`, `DOWN`）。コントローラの向きを指定する。指定がない場合は横向き |
| `durationPolicy` | 文字列 | 式で書かれたレシピの `duration` をいつ評価するか（`onStart` / `perTick`、デフォルト: `onStart`） |
| `conditions` | 配列/オブジェクト | [機械の稼働条件](../machinery/MACHINE_CONDITIONS.md) |
| `conditionPolicy` | 文字列 | 稼働中に `conditions` が崩れたときの挙動（`pause` / `abort`、デフォルト: `pause`） |
| `variables` | オブジェクト | 機械の変数と初期値。→ [§9](#9-機械の変数とレッドストーン出力) |
| `periodic` | 配列 | 数 tick ごとに実行する変数の代入。→ [§9](#9-機械の変数とレッドストーン出力) |
| `redstoneOutputs` | 配列 | レッドストーン出力ポートが出す強度。→ [§9](#9-機械の変数とレッドストーン出力) |
| `dynamic` | 真偽値 | 稼働中のレシピが、報告するエネルギー・マナの毎 tick の合計を毎 tick 足し直すようにする。`speedMultiplier` / `energyMultiplier` / `batchMin` / `batchMax` のどれかを式で書くと自動でオンになる |

> [!NOTE]
> 構造体は次の検査を通ったときだけ登録されます。通らなかった構造体は登録されず、エラーは `structures/errors.txt`（と `dump/load_errors.json`）に出ます。
> - どの層も最初の層と同じ行数で、どの行も最初の行と同じ長さであること
> - 空白・`_`・`Q` 以外のすべての記号に、`mappings` か `default` オブジェクトでマッピングがあること
> - `Q` がちょうど 1 つ描かれていること（他の構造体の `tierStructures` に名前が出る構造体は不要）
>
> 読み込まれるのは `structures/` の直下にあるファイルだけで、サブフォルダの中のファイルは読まれません。

## 3. 性能係数

### 式で書く

`speedMultiplier` / `energyMultiplier` / `batchMin` / `batchMax` は、数値の代わりに式で書けます。
式からは機械自身の状態（`tier`、`energy`、`item("...")` など）を読めます。
使える名前は [式のリファレンス](../recipes/EXPRESSION_REFERENCE.md) にあります。

```json
"speedMultiplier": "1 + tier * 0.25",
"batchMax": "clamp(floor(energy / 10000), 1, 8)"
```

| フィールド | 評価タイミング |
|---|---|
| `speedMultiplier` | 稼働中は毎 tick |
| `batchMin` / `batchMax` | レシピ開始時（バッチサイズを決めるとき） |
| `energyMultiplier` | レシピ側が `energy_multi` を読んだとき |

> [!WARNING]
> **その係数自身を読むことはできません。** `speed_multi` は `speedMultiplier` の評価結果そのものなので、
> `"speedMultiplier": "speed_multi * 2"` は循環します。循環した係数は中立値（倍率 1.0 / バッチ 1）になり、
> `logs/latest.log` に 1 回だけエラーが出ます。
> 別の係数を読むのは問題ありません。たとえば `"speedMultiplier": "energy_multi"` は動きます。

### durationPolicy

レシピの `duration` が式で書かれている場合の評価タイミングを決めます。数値で書かれた `duration` には影響しません。

| 値 | 挙動 |
|----|------|
| `onStart`（デフォルト） | レシピ開始時に 1 回評価し、そのレシピ実行中は固定 |
| `perTick` | 毎 tick 評価し直す。天候や月齢など稼働中に変わるものを反映したいとき |

> [!CAUTION]
> `perTick` では進捗バーの分母が変わります。値が下がるとバーが急に進み、
> すでに進んだ作業量を値が下回った時点でレシピが完成します。

`durationPolicy` は `dynamic` フラグとは別のものです。`dynamic` は、稼働中のレシピが報告する毎 tick のエネルギー・マナの合計を
毎 tick 足し直すだけで、性能倍率をいつ評価するかは決めません（上の表のとおりです）。`durationPolicy` はレシピの作業量を対象とします。

### 進捗の表示

コントローラーの GUI と WAILA は、レシピの進捗を % と「経過秒 / 必要秒」で表示します（例: `45%（4.5 / 10.0 秒）`）。
秒は作業量を今の `speedMultiplier` で割った値です。倍率が変わると両方の秒が変わります。
倍率が 0 以下でレシピが進まないときは `- / -` と表示します。

## 4. マッピング (Mappings)
マッピングは、`layers` 内の文字とブロック ID を対応づけます。

### 文字列形式
`"F": "diymultiblock:casing_plain:*"`（メタデータにはワイルドカード `*` を使えます）

### オブジェクト形式
```json
"S": {
  "block": "diymultiblock:casing_plain:0",
  "index": 1
}
```

`block`（または `id`）がブロックを指定します。`index` はこの記号で組まれたポートに付ける番号で、レシピや `redstoneOutputs` の
`index` でポートを選べます。下の `blocks` 形式と Tier 形式にも書けますが、文字列と配列の形式には書けません。
`max` による個数制限はありません（読み込まれません）。

### 複数候補の指定
```json
"A": {
  "blocks": [
    "diymultiblock:casing_plain:0",
    "diymultiblock:casing_reinforced:0"
  ]
}
```

`blocks` の要素はオブジェクトでも書けます。ブロック ID は `id` に入れます。

```json
"A": {
  "blocks": [
    { "id": "diymultiblock:casing_plain:0" },
    { "id": "diymultiblock:casing_reinforced:0" }
  ]
}
```

> [!WARNING]
> オブジェクト形式で `id` を書き忘れると、**その候補だけがエラーにならずに消えます**。
> 残りの候補で構造は成立してしまうので、症状は「なぜかこのブロックだけ受け付けない」という形で現れます。

### 部品ごとの Tier

使用した材料（ブロック）に応じて、マシンの一部に Tier を割り当てられます。
この設定はトップレベルの項目ではなく、マッピングの中に書きます。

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

`component` が部品の名前、`tiers` が「そのブロックなら何 Tier か」の表です。
レシピ側で `"tier": { "glass": 2 }` と指定されていれば、
上の設定では `minecraft:stained_glass:1` を使って組んだ構造体でのみそのレシピが有効になります。

マシンの設計図を持って空中で右クリックすると、建てる形を選ぶ画面が開きます。スニーク中は開きません（コントローラへのシフト右クリックは建造です）。
部品ごとに Tier を ◀ ▶ で選び、ホロ表示と建造はその Tier で行います。何も選んでいなければ各部品の最も低い Tier です。
Tier の順番は Tier の数値で数えるため、上の例でガラスを 2 番目にすると `minecraft:stained_glass:1` で建造します。
設計図を重ねた枚数は Tier に関係しません。
選んだ値は設計図に記録され、ツールチップに出ます。画面を閉じても残り、構造体の違う設計図に書き換えると消えます。
画面には選んだ形の 3D（ドラッグで回転、ホイールで拡大縮小、下のボタンで上の層から隠す）と、持ち物と並べた材料の表も出ます。
建造しても設計図は減りません。サバイバルで建造するとき、別の Tier のブロックが既に置いてあればそのまま残します。どの Tier で組んだ構造体でもマシンは成立します。

> [!WARNING]
> この設定は以前、トップレベルの `tierMap` として説明されていました。しかし、そのような項目は存在せず、
> 読み込む処理もありません。書いても**エラーもログも出ずに無視される**ため、
> この誤りは「Tier を設定したのにレシピが通らない」という症状でしか現れませんでした。
> 正しくは、`mappings` の中に `component` と `tiers` を書きます。

## 5. 要件 (Requirements)
要件は、マシンが備えていなければならない内部コンポーネント（ポート）を定義します。

利用可能なタイプ: `itemInput`, `itemOutput`, `fluidInput`, `fluidOutput`, `energyInput`, `energyOutput`, `manaInput`, `manaOutput`, `gasInput`, `gasOutput`, `essentiaInput`, `essentiaOutput`, `visInput`, `visOutput`, `redstoneOutput`, `redstoneInput`

これ以外のタイプは無視され、`latest.log` に警告が出ます。

### 配列形式
```json
"requirements": [
    { "type": "energyInput", "min": 1 },
    { "type": "itemOutput", "min": 2 }
]
```

### オブジェクト形式
各タイプをキーにしたオブジェクト形式も使えます。
```json
"requirements": {
    "energyInput": { "min": 1 },
    "itemOutput": 1,
    "fluidInput": { "min": 1, "max": 4 }
}
```
※ 値が数値の場合は、`min` として扱われます。

## 6. 予約記号 (Reserved Symbols)

構造体システムでは、以下の記号が特殊な意味を持ちます。

### システム予約記号 (必須)
これらの記号は `mappings` で上書きできません。

| 記号 | 意味 | 説明 | レシピから指せるか |
| :--- | :--- | :--- | :--- |
| `Q` | コントローラ | 構造体に必ず1つ必要です | ✅ |
| `_` | 空気 (Air) | 強制的な空気ブロックとして扱われます | ✅ |
| (スペース) | 任意 (Any) | バリデーション対象外の空間です | ❌ ロードエラー |

### 「指せる」の意味

レシピが構造体のマスを扱う手段は `"symbol"` だけです
（`block` / `structure` の入出力、`per_position_probability`、`random_block_output`、
`harvest_block`、`nbt` 式）。そして `"symbol"` で指せるのは、位置が記録されている記号だけです。

スペースの位置は記録できません。スペースは判定の対象外なので、engine がそのマスを一度も訪れず、
記録しようがないからです。そのため、レシピでスペースを指すとロード時にエラーになります。
実行時に「対象 0 マスで正常終了」として何もしないまま終わるより、書いた時点で止まるほうがよいという判断です。

> [!WARNING]
> **`_` にブロックを置くと機械が解体されます。**
> `_` は「空気」という意味ではなく、「ここが空気でなければこの機械は成立しない」という意味です。
> そのため、`_` をブロック出力の対象にすると、次の構造判定で構造が崩れます。
> ただし、位置を取れること自体は正しい（パーティクルや判定には使える）ので、ロード時には止めません。
> 置いた結果は実機ですぐ分かります。

## 7. 配置と外部接続

### `controllerOffset` — コントローラの立ち位置

**使われません。** コントローラは `layers` で `Q` を書いた位置に立ちます。
形成の判定・ホログラム・自動建設・NEI はすべてその位置を使うので、このキーを書いても何も変わりません。省いてかまいません。
このキーを書いた古いファイルも、そのまま読み込めます。

```json
"controllerOffset": [2, 0, 2]
```

### `externalPorts` — 外から繋げるポート

既定では、構造体の中のポートは機械の内側だけを向きます。
外のパイプやケーブルを繋ぎたい記号は、ここに並べます。

```json
"externalPorts": ["E", "I"],
"inputOnly":  ["I"],
"outputOnly": ["O"]
```

| キー | 意味 |
|---|---|
| `externalPorts` | 外部接続を許す記号。面ごとの IO はプレイヤーがレンチで変えられる |
| `inputOnly` | その記号を搬入固定にする。レンチで変えられない |
| `outputOnly` | 同じく搬出固定 |
| `bothOnly` | 同じく双方向固定 |

値は文字列の配列で、先頭の 1 文字だけが記号として読まれます（`"EE"` は `E`）。
空文字は無視されます。

> [!NOTE]
> `inputOnly` などは `externalPorts` とは**別の一覧**です。
> 固定したい記号は両方に書いてください。

### `tierStructures` — 増設で Tier が上がる

`tierStructures` は、本体の周りに副構造を建てると部品の Tier や個数が上がる仕組みです。

```json
"tierStructures": [
  {
    "name": "coolant_tower",
    "tier": 2,
    "component": "cooling",
    "mode": "tier",
    "offsets": [
      [3, 0, 0],
      { "target": [-3, 0, 0], "anchor": [0, 1, 0] }
    ]
  }
]
```

| キー | 既定 | 意味 |
|---|---|---|
| `name` | 必須 | 副構造の名前。`name` の無い項目は、エラーにならずに読み飛ばされます。ここに名前の出る構造体はコントローラ `Q` が無くても読み込まれます |
| `tier` | `1` | 成立したときに与える Tier（`mode: "count"` なら数える単位） |
| `component` | `"structure"` | どの部品の Tier を上げるか |
| `mode` | `"tier"` | `"tier"` = Tier を上げる / `"count"` = 個数を数える |
| `offsets` | なし | 本体から見てどこに建てられるか。複数書けば複数箇所 |

`offsets` の要素は 2 通りの形で書けます。

- 配列 `[a, b, c]`：本体から見た副構造の位置
- オブジェクト `{ "target": [...], "anchor": [...] }`：副構造側のどの点を合わせるかまで指定

どちらの形でも、3 要素未満の項目はエラーにならずに、その項目だけが読み飛ばされます。

副構造の表示：

- 形成した機械の WAILA に、部品の Tier（例：`Tiers: booster 2, casing 3`）が出ます
- NEI では副構造に自分のページはありません（`Q` の無い副構造の場合）。本体のページに部品の名前のスライダーが出て、選んだ Tier を与える副構造を `offsets` のすべての位置に建てて見せます。`mode: "count"` では選んだ数だけ `offsets` を前から埋めます
- 本体のページの上とホログラムの説明に「Tier: booster 2 if … stands at 1 of 2 spots」の行が出ます。副構造のブロック（例：グロウストーン）の用途を引くと本体のページが出ます
- 設計図の画面にも部品の名前の行が出ます。選んだ Tier を与える副構造を、ホロ表示と建造で NEI と同じ位置に建てます（0 なら建てません）。サバイバルでは本体ができてから副構造を建てます

## 8. コマンド

どのコマンドも短縮形 `/dmb` で打てます（例：`/dmb reload`）。

- `/diymultiblock reload`: 構造体定義、レシピ定義、Tier定義をリロードします。
- `/diymultiblock errors`: 直前の読み込みのエラーを一覧します。[読み込みエラー](#読み込みエラー) を参照してください。
- `/diymultiblock recipe ...`: 完成した機械のポートからレシピを作ります。[レシピのキャプチャ](../recipes/RECIPE_CAPTURE.md) を参照してください。

### 読み込みエラー

読み込めなかったものは，フォルダごとに JSON の隣の `errors.txt` に書かれる．`structures/errors.txt`・
`recipes/errors.txt`・`structure_io/errors.txt`（`structureIoDirectory` で決めたフォルダ）の 3 つである．

オペレーターがログインしたときと `/dmb reload` の後に，件数がチャットに出る（例：`DIY Multiblock!: 3 件のエラー [一覧]`）．
`[一覧]` を押すと `/dmb errors` が走る．エラーが無ければ何も出ない．自動リロードの知らせにも，エラーが残っていれば同じ `[一覧]` が付く．

`/dmb errors` は先頭の 5 件を 1 行ずつ出し，残りの件数を出してから，エラーのある `errors.txt` を件数つきで出す．
場所はゲームのフォルダからの相対パス（`config/diymultiblock/recipes/errors.txt`）なので，サーバーのファイルの置き場所は出ない．
シングルプレイでは場所を押すとファイルが開く．

知らせを受け取り `/dmb errors` を打てるのはオペレーターだけである．シングルプレイの本人は，チートが無効でもどちらもできる．

### 初回起動のお手本

起動したときに `config/diymultiblock/` そのものが無ければ，お手本の機械をすべて（構造体 8 台とそのレシピ，Spatial Shifter の構造 IO のパターン）
`structures/`・`recipes/`・`structure_io/` に書き出す．お手本は有効のままで，ほかのファイルと同じように読み込まれて動く．

`config/diymultiblock/` があれば，`structures/` などのフォルダが欠けていても何も書き出さない．そのため消したお手本は戻らない．
お手本を戻すには `config/diymultiblock/` ごと消す（自分のファイルは先に写しておく）．

### 自動リロード

ワールドかサーバーが動いている間，ゲームは `config/diymultiblock` とその下のフォルダをすべて見張る．`.json` ファイルが変わると
（手で保存してもエディタで保存しても），ファイルの変更が半秒止まってから `/dmb reload` と同じ読み直しを行う．
いくつものファイルを一度に保存しても読み直しは 1 回である．`dump/` の下の変更と，`.json` 以外のファイルは無視する．
読み直しはサーバースレッドで動く．同じ読み直しなので，`dump/load_errors.json` も書かれる．

| 設定（`config/diymultiblock/modular.cfg`） | 既定 | 意味 |
|---|---|---|
| `autoReload` | `true` | JSON ファイルが変わると自動で読み直す．`false` なら `/dmb reload` を使う |
| `autoReloadAnnounce` | `true` | 拾ったファイルと残った読み込みエラーの件数をチャットで知らせる |
| `autoReloadAnnounceToAll` | `false` | その知らせをオペレーターだけでなく全員に送る（シングルプレイのワールドを開いた本人には常に届く．LAN の参加者には届かない） |

## 9. 機械の変数とレッドストーン出力

### `variables` — 機械の変数を宣言する

```json
"variables": { "heat": 0, "stage": 1 }
```

キーが名前、値が初期値（数値）です。宣言した名前だけが存在し、宣言していない名前を `var('name')` で読むと 0 を返して 1 回だけログに出ます。
読み書きのしかたは [式リファレンス](../recipes/EXPRESSION_REFERENCE.md#機械の変数) を参照してください。

| できごと | 変数はどうなるか |
|---|---|
| 構造が完成する | 初期値から始まる |
| ワールドを保存して読み込み直す | 残る |
| 構造が崩れる | 消える |
| `/diymultiblock reload` で `variables` を書き換える | 宣言に残った名前は値を保ち、増えた名前は初期値になり、消えた名前は捨てられる |

### `periodic` — 数 tick ごとに代入する

```json
"periodic": [
  { "interval": 20, "actions": ["var('heat') = max(0, var('heat') - 1)"] }
]
```

| キー | 既定値 | 意味 |
|---|---|---|
| `interval` | `20` | 実行する間隔（tick）。最小は `2` で、それより小さい値は警告を出して `2` に上げます |
| `actions` | 必須 | `var()` の代入 1 個、またはその配列。書いた順に実行します |

`periodic` は機械が完成している間、**赤石や[機械の稼働条件](../machinery/MACHINE_CONDITIONS.md)で止まっている間も**動きます。
止まっている間に動かないと、`var('heat') < 100` のような条件で止めた機械が二度と動かなくなるからです。

レシピの稼働中だけ加熱したいときは、機械の状態を読みます（`"var('heat') += is_running * 2"`）。
レシピごとに加熱量を変えたいときは、レシピの `onStart` で変数に入れ、`periodic` からその変数を読みます。

### `redstoneOutputs` — レッドストーン出力ポートが出す強度

```json
"redstoneOutputs": [
  { "signal": "var('heat') > 80 ? 15 : 0", "index": 1 },
  { "signal": "floor(energy_p * 15)", "color": "red", "strong": true },
  { "signal": "is_running * 15" }
]
```

| キー | 既定値 | 意味 |
|---|---|---|
| `signal` | 必須 | 強度を表す式。切り捨てて 0 - 15 に収めます |
| `index` | 指定なし | マッピングの `index` がこの値のポートだけに当てはまります |
| `color` | 指定なし | この色に塗ったポートだけに当てはまります（`red`、`light_blue` など） |
| `strong` | `false` | `true` なら強い信号も出し、ポートに接したブロック越しにも届きます |

レッドストーン出力ポート（`diymultiblock:redstone_output`）は、**当てはまる最初の要素**を使います。どの要素にも当てはまらないポートは 0 を出します。
`index` も `color` も無い要素はすべてのポートに当てはまるので、最後に置くと「その他」になります。

- 完成している間、2 tick ごとに `periodic` の直後で評価します。止まっている間も評価します
- ポートは 6 面すべてにバニラの弱い信号を出します。ProjectRed のワイヤーのように、バニラの信号を読む他 Mod の配線にも同じ強度が届きます
- 機械がポートに強度を渡さなくなる（壊れる、アンロードされる、ポートが構造から外れる）と、ポートは 10 tick 以内に 0 に落ちます
- 機械が出している最大の強度は `redstone` で読めます
- 要件の `redstoneOutput` で、ポートを必須にできます
- レシピの出力 `redstone` も同じポートに信号を出せます。両方が出しているときは強いほうが出ます（[レシピの赤石](../recipes/JSON_FORMAT.md)）

### レッドストーン入力ポート

レッドストーン入力ポート（`diymultiblock:redstone_input`）は全面で信号を受け、信号は出しません。
横に置いたレッドストーンダストは、ポートを向かずに通り過ぎたり曲がったりしていても、そのダストの強度で数えます。
`redstone_input` は、機械の入力ポートが受けている最も強い信号（0〜15）を返すので、`periodic`・`conditions`・レシピの条件・`redstoneOutputs` から使えます。
コントローラー自身に届く信号を返す `redstone_signal` と違い、構造のどこにあるポートでも読みます。要件の `redstoneInput` で、ポートを必須にできます。
レシピの入力 `redstone` も、このポートの信号を見ます。

## 10. 繰り返す層（`repeat`）

層に `repeat` を付けると、その層を `min` 回から `max` 回まで続けて並べた形のどれでも機械が形成されます。
煙突や炉の胴のように、伸ばすほど性能が上がる機械を 1 つの定義で書けます。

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
| `repeat.min` | Integer | 最も少ない回数（0 以上、省略すると 1）。0 にすると、この層の無い形でも形成します |
| `repeat.max` | Integer | 最も多い回数（`min` 以上かつ 1 以上、上限なし。省略すると `min` と同じ） |

- 層は `layers` の並びの向きに伸びます。横向きの機械では上下に、`defaultFacing` が `UP` / `DOWN` の機械では奥行きに伸びます
- 前後の層は回数に合わせてずれます。上の例で胴を 3 段建てたら、蓋は胴の 3 段目のすぐ上に置きます
- 建っている段数が `min`〜`max` に収まれば、最も長い回数で形成します。未形成の機械はすべての回数を調べるので、幅を広く取るほど読み込みと判定が重くなります
- 形成した回数は式の `slice_count` で読めます（[式のリファレンス](../recipes/EXPRESSION_REFERENCE.md)）。繰り返す層の無い構造では 0 です
- 次の場合はロードエラーになります
  - `repeat` を付けた層にコントローラ `Q` がある
  - `min` が 0 未満、`max` が `min` 未満、`max` が 1 未満

### 繰り返しを複数置く・数層をセットで繰り返す

`repeat` を付けた層は 1 つの構造にいくつでも置けます。
数層をまとめて繰り返すときは、`name`・`repeat`・`layers` を持つセットを `layers` の中に書きます。
セットは中の層を並びのまま `min`〜`max` 回続けて並べます。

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

- 繰り返す層とセットを、まとめて「繰り返し」と呼びます。繰り返しは名前で区別します。名前の無い繰り返しは `layer <番号>` と呼びます（番号は 0 から数えた層の位置）
- 層の `name` は省けます。名前が要るのは、繰り返し・セット・`slice_count('...')` で指す層だけです。構造の杖が書き出すスキャンには層の名前が付きません
- 式は `slice_count('body')` で繰り返しごとの回数を読みます。引数なしの `slice_count` はすべての繰り返しの回数の合計です
- 回数は前の繰り返しから長く取ります。前の繰り返しを `max` から試し、それぞれについて後ろの繰り返しを `max` から試して、最初に合った組で形成します
- 未形成の機械は回数の組をすべて調べます。組の数（各繰り返しの `max - min + 1` の積）が 1024 を超えると、読み込みが `errors.txt` に警告を書きます（構造は登録されます）
- 隣り合う繰り返しが同じ形に読めるときも警告を書きます。例えば `body` の直後に同じ行の繰り返しを置くと、`body` 2 回と後ろ 1 回、`body` 1 回と後ろ 2 回が同じ形になり、前の繰り返しが長く取られます。繰り返しの間に別の層を挟むと避けられます
- 次の場合はロードエラーになります
  - 同じ名前の繰り返しが 2 つある
  - セットに `repeat` が無い、セットの中が空、セットの中にセットがある
  - セットの中の層が `repeat` を持つ
  - セットの中にコントローラ `Q` がある
- エラーの位置の `layers[番号]` は、セットを展開した後の層の番号です

> [!NOTE]
> **ホログラムと自動建設は、設計図の画面で選んだ回数の形です（未設定は `min`）。**
> 設計図を持って空中で右クリックし、層の名前の行で回数を選びます。
> NEI の構造ページには繰り返しの名前（例：`Body`）のスライダーが繰り返しごとに出て、`min`〜`max` の回数を選んで見られます（未設定は `min`）。
> NEI の構造ページの上とホログラムの説明には「Repeats: body x1-8」の行が出ます（繰り返しが複数なら「Repeats: body x1-4, coil x0-3」）。形成した機械の WAILA には形成した段数が出ます。繰り返しが複数なら「body ×3, coil ×2」のように名前ごとに出ます。

> [!NOTE]
> **構造 IO などで座標を指すときは、繰り返す層より前のセルを指してください。**
> 形成した回数の形でセルの座標が決まるので、繰り返す層より後ろのセルは回数で座標がずれます。記号で指す場合は回数に関係なく正しく動きます。
> `tierStructures` の副構造に `repeat` を付けても、副構造は `min` 回の形で判定します。読み込みはこれを `errors.txt` に書き（構造は登録されます）、エディタは警告として出します。
