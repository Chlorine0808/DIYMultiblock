# 条件 (Conditions)

条件は、レシピ（または機械全体）を稼働させてよいかを判定する仕組みです。レシピの `conditions` と、構造定義の `conditions`（[構造 JSON リファレンス](../structures/format.md#6-機械の稼働条件)）のどちらでも同じ書式を使用できます。

## 関連ドキュメント

- [レシピ JSON リファレンス](./format.md)
- [構造 JSON リファレンス: 機械の稼働条件](../structures/format.md#6-機械の稼働条件)
- [式リファレンス＆実用例集](./expressions.md)
- [コマンド・自動リロード・設定運用: パック独自の翻訳](../workflow/commands-and-reload.md#5-パック独自の翻訳高度な説明)

---

## 1. 判定タイミングと `conditionPolicy`

条件の判定は、レシピ開始時に 1 回行われ、稼働中も毎 tick 継続して行われます。

| タイミング | 条件を満たさない場合 |
|---|---|
| レシピ開始時 | 開始しません。材料は消費されません |
| 稼働中（毎 tick） | `conditionPolicy` に従います（既定は `pause`） |

`conditionPolicy` はレシピ（または構造）のトップレベルに記述します。

- `pause`（既定）: 条件が回復するまで一時停止し、回復後に続きから再開します。消費済みの材料は失われません。
- `abort`: レシピを破棄します。**消費済みの材料は返却されません。**

レシピの `conditionPolicy` は、`perTick` で消費する入力が稼働中に足りなくなったときにも適用されます（[レシピ JSON リファレンス](./format.md#稼働中に足りなくなったとき)）。構造の `conditionPolicy` は構造の `conditions` にだけ適用されます。

---

## 2. 書き方の 3 パターンと論理演算

### 3 通りの記述方法

すべての条件は次の 3 通りで記述でき、パーサーはこの優先順で解釈します。

| # | 書き方 | 例 |
|---|---|---|
| 1 | `type` を明示 | `{ "type": "comparison", "left": 10, "operator": ">", "right": 5 }` |
| 2 | キーで型を指定（値は 1 つのオブジェクト） | `{ "comparison": { "left": 10, "operator": ">", "right": 5 } }` |
| 3 | プロパティから推論 | `{ "biome": "Plains" }` |

### 論理演算

複数の条件を配列に並べた場合は AND で結合されます。演算子名をそのままキーにして組み合わせることもできます。

| キー | 書き方 |
|---|---|
| `and` | `{ "and": [ { 条件1 }, { 条件2 } ] }` |
| `or` | `{ "or": [ ... ] }` |
| `not` | `{ "not": { 条件 } }` |

`xor` / `nand` / `nor` も同じ形式で使用できます。

---

## 3. 条件タイプ一覧と詳細

`type` を省略した場合は、記述されているキーから型が推論されます。

| `type` | 判定対象 | ショートハンド |
|---|---|---|
| `block` | 機械の設置座標にあるブロック | `{ "block": "stone" }` |
| `block_below` | 機械の真下（Y-1）のブロック | — |
| `dimension` | 指定のディメンションに設置されているか | `{ "dimension": 0 }` |
| `biome` | バイオーム名 / タグ / 温度・湿度 | `{ "biome": "Plains" }` / `{ "tag": "FOREST" }` |
| `offset` | 相対座標 `(dx, dy, dz)` で任意の条件を判定 | — |
| `pattern` | クラフトレシピ形式で周囲のバイオーム配置を判定 | — |
| `weather` | 現在の天候（`rain` / `thunder` / `clear`） | `{ "weather": "rain" }` |
| `comparison` | 2 つの式を比較（`left`, `right`, `operator`） | — |
| `expression` | 文字列の式を直接記述 | `{ "expression": "day % 28 == 0" }` |

```json
"conditions": [
  {
    "pattern": [ "FFF", "F#F", "FFF" ],
    "keys": {
      "#": { "biome": "Plains" },
      "F": { "tag": "FOREST" }
    }
  },
  { "weather": "rain" },
  { "expression": "day % 28 == 0" }
]
```

### 各タイプの詳細プロパティ

- **`dimension`**: `ids`（数値の配列）で複数指定できます。NEI ではディメンションごとにアイコンが表示され、`config/diymultiblock/NEIdimensions.json` を配置するとアイコンをカスタマイズできます。アイコンの指定がないディメンションにはエンダーアイが表示されます。
  ```json
  { "dimensions": [ { "id": 7, "name": "Twilight", "catalystItem": "modid:item:0", "catalystMeta": 0 } ] }
  ```
- **`biome`**: `biomes`（バイオーム名配列）、`tags`（Forge BiomeDictionary タグ配列）、`minTemp`・`maxTemp`（温度範囲）、`minHumid`・`maxHumid`（湿度範囲）。名前は大文字・小文字を区別せず、文字列のバイオーム ID でも一致します。複数条件を指定した場合はすべて満たす必要があります。
- **`offset`**: `dx`・`dy`・`dz`（相対座標）と `condition`（判定する条件オブジェクト）。`condition` の代わりに `expression`（文字列の式）も指定できます。
- **`block_below`**: `block`（`name` と必要に応じて `data` を持つオブジェクト）。キーから型を推論できないため `"type": "block_below"` を明記してください。
- **`pattern`**: `pattern`（文字列配列）と `keys`（文字と条件オブジェクトの対応）。中央行・中央列（端数切り捨て）が機械自身の位置に重なります。列は X 方向、行は Z 方向に進み、機械の向きに合わせて回転しません。空白と `keys` 未定義文字は判定対象外です。
- **`comparison`**: `operator` は `==` / `!=` / `>` / `>=` / `<` / `<=` のいずれかを指定します（それ以外の値では成立しません）。

### ブロックのメタデータ（`data`）

`block` / `block_below` ではオブジェクト形式の `data` でメタデータを指定できます。

```json
{ "block": { "name": "minecraft:wool", "data": 14 } }
```

| `data` | 意味 |
|---|---|
| 省略 | `0` として扱われます（メタ値 0 のブロックのみ一致） |
| `-1` | メタ値を問いません（どの色の羊毛でも一致） |
| その他 | 指定したメタ値のみ一致 |

> [!WARNING]
> **省略は「任意」ではなく「メタ値 0」です。** `{ "block": "minecraft:wool" }` は白い羊毛のみに一致します。全色を対象にしたい場合は `"data": -1` を指定してください。

---

## 4. NBT 条件

NBT を条件にするには、`expression` 内で `nbt(...)` を使用します。

```json
{ "expression": "nbt('energy') >= 1000" }
{ "expression": "nbt('customData.heat') < 500" }
{ "expression": "nbt('S', 'stored_power') > 0" }
{ "expression": "nbt('mode') != 3" }
```

> [!IMPORTANT]
> キーの存在自体を確認したい場合は `has_nbt(...)` を併用してください（引数形式は `nbt()` と同じ）。
>
> ```json
> { "expression": "has_nbt('heat') && nbt('heat') <= 100" }
> ```

---

## 5. プレイヤーへの表示文とカスタム説明 （高度な説明）

機械やレシピを稼働させる条件は、コントローラー GUI と NEI に表示されます。

### 式の言語化

式の条件は通常そのまま表示されますが、ワールドプロパティ 1 つと数値の比較は自然言語に変換されます。

| 式 | 表示される文 |
|---|---|
| `is_night == 1`、`is_night != 0` | 夜 |
| `is_night == 0`、`is_night != 1` | 夜でない |
| `time > 13000` | 時刻 > 13000 |

- **真偽値プロパティ**: `is_day`・`is_night`・`is_raining`・`is_thundering`・`can_see_sky`・`can_see_void`（`==` / `!=` で 0 または 1 と比較した場合のみ）
- **数値プロパティ**: `day`・`total_days`・`time`・`tick`・`moon_phase`（`moon`）・`dimension`・`x`・`y`・`z`・`light`・`light_block`・`light_sky`・`temp`・`humidity`（プロパティ名のみ翻訳し、演算子と数値はそのまま表示）
- 複数の値・関数・機械状態（`tier`・`redstone_signal` など）を含む式は式のまま表示されます。
- `&&`・`||` で連結した式は部分ごとに適用されます（例: `is_night == 1 && can_see_sky == 1` → `(夜) かつ (空が見える)`）。

### カスタム表示文（`description`）

表示文を独自に指定したい場合は、条件オブジェクトに `"description"` を追加します。

```json
{ "weather": "rain", "description": "Needs rain on the roof" }
{ "weather": "rain", "description": "@mypack.cond.rain" }
{ "offset": { "dx": 0, "dy": -1, "dz": 0, "condition": { "block": "minecraft:lava" } }, "description": "@mypack.cond.lava_below" }
```

- 指定した文が自動生成の文の代わりに表示されます。
- `@` で始めると lang キーとして扱われ、`@` 以降のキーをクライアントの言語で翻訳します。文字としての `@` を先頭に出したい場合は `@@` で始めてください。
- lang キーにフォーマット引数は渡せないため、完成した文を lang ファイルに記述してください。
- 文字列短縮形（`"tier >= 2"`）には `description` を付けられないため、`{ "expression": "tier >= 2", "description": "..." }` の形式で記述してください。
- 文字列の短縮形は `requirement` デコレーターの `condition` だけで使えます。`conditions` には書けません（レシピは読み込みエラーになり、構造ではその条件だけが外れます）。
- パック独自 lang ファイルの配置方法と優先順位は [コマンド・自動リロード・設定運用](../workflow/commands-and-reload.md#5-パック独自の翻訳高度な説明) を参照してください。

---

## 6. エラー・キャッシュ・検索間隔の挙動 （高度な説明）

- **読み込みエラー**: 解釈できない条件が含まれるレシピは読み込まれず、`recipes/errors.txt` と機械エディターのエラー一覧に記録されます（構造側の `conditions` は該当条件のみ除外されて登録されるため注意してください）。
- **周囲走査のキャッシュ**: 条件判定は稼働中も毎 tick 実行されますが、周囲を走査する関数（`count_blocks`、`can_see_sky`、`can_see_void`）は結果を最大 20 tick キャッシュするため、周囲ブロックの変化が反映されるまで最大 1 秒の遅延があります。
- **待機時の検索間隔**: 待機中の機械は、実行可能なレシピが見つからない間、検索間隔を 1 tick から段階的に倍増させ最大 20 tick（1 秒）間隔にします。ポートや構造に変化があると即座に再検索しますが、状況によっては材料投入から開始まで最大 1 秒ほどかかる場合があります。
