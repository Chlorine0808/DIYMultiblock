# レシピの条件 (Conditions)

条件は、レシピを進めてよいかを判定します。判定はレシピの開始時に 1 回行い、そのあとも稼働中は毎 tick 行います。

| タイミング | 満たしていないとき |
|---|---|
| レシピ開始時 | 開始しません。材料は消費されません |
| 稼働中（毎 tick） | `conditionPolicy` に従う（既定は `pause`） |

`conditionPolicy` はレシピのトップレベルに書きます。`pause` なら条件が戻るまで止まり、戻ったら続きから再開します。
`abort` ならレシピを破棄します（**消費済みの材料は戻りません**）。書き方は
[JSON フォーマット](./JSON_FORMAT.md) の表を参照してください。

## 関連ドキュメント

- [JSON フォーマット](./JSON_FORMAT.md)
- [式パーサー 変数・関数リファレンス](./EXPRESSION_REFERENCE.md)
- [機械の稼働条件](../machinery/MACHINE_CONDITIONS.md)

---

## 1. 条件の種類

`type` を省略した場合は、書かれているキーから型が推論されます。

| type | 判定するもの | ショートハンド |
|---|---|---|
| `block` | マシンの設置座標にあるブロック | `{ "block": "stone" }` |
| `block_below` | マシンの下 Y-1 のブロック（古いパックのために残しています） | —（下記） |
| `dimension` | 特定の次元にいるか | `{ "dimension": 0 }` |
| `biome` | バイオーム名 / タグ / 気温・湿度 | `{ "biome": "Plains" }` / `{ "tag": "FOREST" }` |
| `offset` | 相対座標 `(dx, dy, dz)` で任意の条件を判定 | — |
| `pattern` | クラフトレシピのような形式で周囲のバイオーム配置を判定 | — |
| `weather` | 現在の天候（`rain` / `thunder` / `clear`） | `{ "weather": "rain" }` |
| `comparison` | 二つの式を比較（`left`, `right`, `operator`） | — |
| `expression` | 文字列の式を直接記述 | `{ "expression": "day % 28 == 0" }` |

型によっては、次のプロパティも書けます。

- `dimension`: `ids`（数値の配列）。NEI では次元ごとにアイコンが付きます。オーバーワールドは草、ネザーはネザーラック、
  エンドはエンドストーン、それ以外は地球儀です。変えたいときは `config/diymultiblock/` に `NEIdimensions.json` を
  OmoshiroiKamo と同じ形で置いてください：
  `{ "dimensions": [ { "id": 7, "name": "Twilight", "catalystItem": "modid:item[:meta]", "catalystMeta": 0 } ] }`。
  ファイルには、変える次元と足す次元だけを書けば足ります
- `biome`: `biomes`（名前の配列）/ `tags`（Forge BiomeDictionary タグの配列）/
  `minTemp` `maxTemp`（気温の範囲）/ `minHumid` `maxHumid`（湿度の範囲）。
  名前は大文字小文字を区別せず、文字列で書いたバイオーム ID も一致します。複数を書いたときは、**すべて**を満たす必要があります。
  存在しないタグ名は無視されるので、そうしたタグだけを書いた条件は決して成り立ちません
- `offset`: `dx` `dy` `dz`（相対座標）/ `condition`（実行する条件オブジェクト）。
  `condition` の代わりに `expression`（文字列の式）も書けます
- `block_below`: `block`（`name` と、必要なら `data` を持つオブジェクト）。キーから型を推論できないので、
  `"type": "block_below"` を書いてください。新しく書くレシピでは、`"dy": -1` の `offset` に `block` 条件を入れる形を勧めます
- `pattern`: `pattern`（文字列の配列）/ `keys`（パターン文字と条件オブジェクトのマッピング）。
  中央の行・中央の列（端数は切り捨て）が機械自身の位置に重なります。列は X 方向、行は Z 方向に進み、パターンは機械の向きに合わせて回転しません。
  空白と、`keys` にない文字は判定されません
- `comparison`: `operator` は `==` `!=` `>` `>=` `<` `<=` のいずれかです。それ以外の値は決して成り立ちません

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

### ブロックのメタデータ（data）

`block` / `block_below` ではメタデータも指定できます。オブジェクト形式にして `data` に書きます。

```json
{ "block": { "name": "minecraft:wool", "data": 14 } }
```

| `data` | 意味 |
|---|---|
| 省略 | `0` として扱われます。メタ 0 のブロックだけが一致します |
| `-1` | メタを問いません。どの色の羊毛でも一致します |
| その他 | その値のメタだけが一致します |

> [!WARNING]
> **省略は「どれでもいい」ではなく「メタ 0」です**。
> `{ "block": "minecraft:wool" }` は白い羊毛だけに一致します。
> どの色でもよければ `"data": -1` を書いてください。

## 2. 論理演算

演算子名をそのままキーとして使えます。

| キー | 書き方 |
|---|---|
| `and` | `{ "and": [ { 条件1 }, { 条件2 } ] }` |
| `or` | `{ "or": [ ... ] }` |
| `not` | `{ "not": { 条件 } }` |

`xor` / `nand` / `nor` も同じ形で使えます。

## 3. 条件の 3 つの書き方

どの条件も次の 3 通りで書けます。パーサはこの順に解釈します。

| # | 書き方 | 例 |
|---|--------|-----|
| 1 | `type` を明示 | `{ "type": "comparison", "left": 10, "operator": ">", "right": 5 }` |
| 2 | キーで型を名指し（値は 1 つのオブジェクト） | `{ "comparison": { "left": 10, "operator": ">", "right": 5 } }` |
| 3 | プロパティから推論 | `{ "biome": "Plains" }` |

## 4. NBT を条件にする

NBT を条件にするには、`expression` の中で `nbt(...)` を使います。

```json
{ "expression": "nbt('energy') >= 1000" }
{ "expression": "nbt('customData.heat') < 500" }
{ "expression": "nbt('S', 'stored_power') > 0" }
{ "expression": "nbt('mode') != 3" }
```

> [!IMPORTANT]
> キーの存在自体を条件にしたい場合は `has_nbt(...)` を併用してください。
> ```json
> { "expression": "has_nbt('heat') && nbt('heat') <= 100" }
> ```
> 引数の形は `nbt()` と同じです（`has_nbt('key')` / `has_nbt('S', 'key')`）。

## 5. プレイヤーに見える文

機械を止めている条件は、機械の GUI（「稼働条件を満たしていません: ...」）とレシピの NEI のページに、その条件の文で出ます。
サーバーはこの文を lang のキーとその値の形で送り、各クライアントが自分の言語に訳します。
文の中のブロック名は、クライアントが知っているブロックの表示名です。

式の条件は、ふつう式のまま出ます。ただし、世界の値 1 つと数の比較は言葉で出ます。

| 式 | 出る文 |
|---|---|
| `is_night == 1`、`is_night != 0` | 夜 |
| `is_night == 0`、`is_night != 1` | 夜でない |
| `time > 13000` | 時刻 > 13000 |

- 言葉になる真偽の値は `is_day`・`is_night`・`is_raining`・`is_thundering`・`can_see_sky`・`can_see_void` です。`==` か `!=` で 0 か 1 と比べたときだけ言葉になります
- 言葉になる数の値は `day`・`total_days`・`time`・`tick`・`moon_phase`（`moon`）・`dimension`・`x`・`y`・`z`・`light`・`light_block`・`light_sky`・`temp`・`humidity` です。値の名前だけが言葉になり、比べ方と数はそのまま出ます
- 値が 2 つある式、関数を使う式、機械の状態を読む式（`tier`・`redstone_signal` など）は式のまま出ます
- `&&`・`||` でつないだ式は、つないだ部分ごとにこの決まりで出ます（`is_night == 1 && can_see_sky == 1` は「(夜) かつ (空が見える)」）

条件の文を自分で書くときは、条件のほかのキーと並べて `"description"` を書きます。

```json
{ "weather": "rain", "description": "Needs rain on the roof" }
{ "weather": "rain", "description": "@mypack.cond.rain" }
{ "offset": { "dx": 0, "dy": -1, "dz": 0, "condition": { "block": "minecraft:lava" } }, "description": "@mypack.cond.lava_below" }
```

- 書いた文がそのまま出て、自動で作る文の代わりになります
- `@` で始めると lang のキーになり、`@` の後ろをクライアントの言語で引きます。`@` 1 文字をそのまま出したいときは `@@` で始めます
- lang のキーには値を渡せません。文全体を lang ファイルに書いてください
- 文字列の形（`"tier >= 2"`）には description を書く場所がありません。`{ "expression": "tier >= 2", "description": "..." }` と書いてください

### 自分の lang ファイル

lang ファイルは `config/diymultiblock/lang/` に、言語の名前で置きます（`en_US.lang`、`ja_JP.lang`）。
書式はゲームと同じで、1 行に `key=value` を 1 つ書き、`#` で始まる行はコメントです。

```properties
# config/diymultiblock/lang/ja_JP.lang
mypack.cond.rain=雨が降っていること
```

- クライアントの言語のファイルは、この Mod 自身の訳も含め、ほかのどの訳よりも優先されます
- `en_US.lang` は、クライアントの言語に訳の無いキーを埋めます
- ファイルは、クライアントがリソースを読み直したとき（F3+T）と `/dmb reload` の後に読み直されます
- 各クライアントは自分の `config/diymultiblock/lang/` を読むので、ファイルは Modpack に入れて配ってください。専用サーバーも、自分で書く英語の文のためにこのファイルを読みます

## 6. Tips

読めない条件があると、そのレシピは読み込まれません。`/diymultiblock reload` のチャットに件数が出て、`recipes/errors.txt` とエディタのエラー一覧に載ります。詳しい理由は `logs/latest.log` に出ます。

条件の判定は稼働中も毎 tick 行われます。
ただし、周囲を調べる関数（`count_blocks`、`can_see_sky`、`can_see_void`）は結果を最大 20 tick 使い回すので、重い走査は 20 tick に 1 回で済みます。
その代わり、周りのブロックの変化が判定に反映されるまで最大 20 tick（1 秒）遅れます。

待機中の機械は、始められるレシピが見つからない間、検索の間隔を 1 tick から倍にしていき、最大で 20 tick（1 秒）ごとにします。
ポートや構造が変わると、すぐに探し直します。そのため、材料を入れてからレシピが始まるまでに最大 1 秒かかることがあります。
