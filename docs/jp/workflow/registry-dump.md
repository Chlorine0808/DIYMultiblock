# レジストリの書き出し

ブラウザ上の機械エディターが ID 補完・アイコン表示・エラーハイライトを行えるよう、ゲームのレジストリ情報や読み込みエラーを JSON ファイルへ書き出す仕組みです。

---

## 1. 実行されるタイミング

- **自動実行**: すべての Mod の読み込みが完了した時点で自動的に 1 回実行されます（`FMLLoadCompleteEvent`）。この時点では `drops.json` とアイコンアトラスは書き出されません。
- **手動実行**: `/dmb dump` を実行すると全レジストリと `drops.json` を書き出し、ファイルごとの件数と失敗数をチャットに表示します。
- **アイコン書き出し**: `/dmb dump icons` を実行すると、アイコンアトラス（`icons.png` / `icons.json`）を書き出します。

---

## 2. 出力先とファイル一覧

すべて `config/diymultiblock/dump/` に出力され、実行のたびに上書きされます。表示名はゲームの現在の言語設定で書き出されますが、専用サーバーでは常に英語（`en_US`）で出力されます。日本語などの表示名を取得したい場合は、クライアント（シングルプレイ）で書き出してください。なお、選択中の言語に翻訳がない Mod のブロックやアイテムは、`tile.xxx.name` のような lang キーのまま出力されます。

| ファイル | 1 件の主なフィールド | 備考 |
|---|---|---|
| `items.json` | `id`、`meta`、`name`、`mod` | クリエイティブタブのサブアイテムごとに 1 件 |
| `blocks.json` | `id`、`metas`（配列）、`name`、`mod` | |
| `fluids.json` | `name`、`displayName`、`mod`（登録元 Mod）、`temperature`、`gaseous` | |
| `oredict.json` | `name`、`entries`（`modid:name:meta` の配列。任意のメタ値は `*`） | |
| `biomes.json` | `name`、`id`、`temperature`、`rainfall`、`types`（BiomeDictionary のタグ） | |
| `dimensions.json` | `id`、`name`、`provider` | プロバイダーを生成できない場合、`name` と `provider` は出力されません |
| `enchantments.json` | `id`、`name`（lang キー）、`displayName`、`mod`、`maxLevel` | `mod` は jar から推定 |
| `potions.json` | `id`、`name`（lang キー）、`displayName`、`mod` | Thaumcraft の歪みなど Mod 追加効果も収録 |
| `entities.json` | `name`（EntityList 名）、`displayName`（lang 存在時）、`mod`、`id`（グローバル ID 存在時）、`class`、`living`、`monster`、`egg`（スポーンエッグ有無） | |
| `drops.json` | `name`、`mod`、`drops`、`rare` | `/dmb dump` 実行時のみ（[ドロップ](#3-ドロップ)） |
| `gases.json` | `name`、`displayName` | Mekanism 導入時のみ |
| `aspects.json` | `tag`、`name`、`components`（タグ配列） | Thaumcraft 導入時のみ |
| `load_errors.json` | `file`、`kind`、`object`、`key`、`message` | 読み込みエラー記録（[読み込みエラー](#5-読み込みエラー)） |

いずれのファイルも共通で次の形式をとります。

```text
{ "generated": "2026-12-06T10:00:00", "entries": [ ... ] }
```

破損した項目があっても書き出し全体は中断されず、該当項目をスキップしてログに警告を記録し、失敗件数をチャット応答へ集計します。

> [!NOTE]
> **mod の割り出しについて**: アイテム・ブロック・液体には登録名に登録元 Mod が含まれます。エンチャントや一部のエンティティには登録元情報がないため、クラスを読み込んだ jar から推定しています。

---

## 3. ドロップ

`drops.json` には、`EntityLiving` を継承するすべての Mob について討伐時のドロップ情報が記録されます。起動時には書き出されず、`/dmb dump` 実行時のみ出力されます（前回のファイルは残ります）。

```text
{ "name": "Zombie", "mod": "minecraft",
  "drops": [ { "id": "minecraft:rotten_flesh", "meta": 0, "chance": 0.68, "min": 1, "max": 2 } ],
  "rare":  [ { "id": "minecraft:iron_ingot", "meta": 0, "chance": 0.34, "min": 1, "max": 1 } ] }
```

| フィールド | 意味 |
|---|---|
| `drops` | 通常ドロップ。`chance` は 200 回中のドロップ率、`min` と `max` はドロップ時の個数範囲 |
| `rare` | `dropRareDrop` のドロップを 50 回集計した結果。バニラは 2.5% の確率でしか呼び出さないため、実確率は `chance × 0.025` |

- 試行回数に基づく集計のため確率は目安であり、1% 未満のドロップは漏れる場合があります。
- 初期生成状態の Mob で集計するため、装備や個体種別（羊の色、スライムのサイズなど）は初期値時のドロップになります。
- 計測時は `LivingDropsEvent` を発火させるため他 Mod のイベント追加ドロップも含まれます。
- 例外が出た Mob は失敗件数に入り、生成できない Mob は件数に入らず省かれます。

---

## 4. アイコン

`/dmb dump icons` を実行すると、すべてのアイテムスタックのインベントリアイコンおよび液体・ガス・アスペクト・ポーション効果のアイコンを 1 枚のアトラス画像へ書き出します。

描画にはゲームクライアントが必要です。専用サーバーで実行した場合や、シングルプレイで実行者がクライアント本人でない場合はエラーメッセージを返します。

| ファイル | 内容 |
|---|---|
| `icons.png` | アトラス画像（1 マス 32 px、1 行 64 マス、必要行数分、背景透明） |
| `icons.json` | 各アイコンのアトラス内座標 |

```text
{ "generated": "2026-12-06T10:00:00", "size": 32, "columns": 64,
  "entries": [ { "id": "minecraft:wool:14", "x": 0, "y": 32 }, ... ],
  "failed": [ "modid:thing:3", ... ] }
```

- `id` はメタ値が 0 なら `modid:name`、それ以外は `modid:name:meta` です。
- 液体は `#fluid:water`、ガス（Mekanism）は `#gas:hydrogen`、アスペクト（Thaumcraft）は `#aspect:ignis`、ポーション効果は `#potion:1` のように種別プレフィックスが付きます。
- ポーション効果はインベントリ画面と同じ方式で描画され、液体は静止テクスチャに液体色を、アスペクトはアイコン画像にアスペクト色を乗算して描画します。
- `x` と `y` はマスの左上ピクセル座標です。

---

## 5. 読み込みエラー

`load_errors.json` はレジストリではなく、起動時・`/dmb reload` 実行後・自動リロード後に毎回上書きされるファイルです。ローダーが読み込みをスキップしたエラーを記録することで、機械エディターが該当ファイルやフィールドをハイライトできるようにします。`entries` が空であれば直前の読み込みにエラーはなく、エディター側のエラー表示も消えます。

```text
{ "file": "recipes/captured/foo.json", "kind": "recipe", "object": 2, "key": "duration", "message": "..." }
```

| フィールド | 意味 |
|---|---|
| `file` | `config/diymultiblock` からの相対パス（区切りは `/`）。必須 |
| `kind` | `structure`、`recipe`、`pattern` のいずれか |
| `object` | 構造名またはパターン名、あるいはレシピがそのファイルの `recipes` 配列の何番目か。不明な場合は省略 |
| `key` | オブジェクト内の JSON キー（`layers[1]`、`mappings.C`、`outputs[0]` など）。不明な場合は省略 |
| `message` | エラーメッセージ |

ローダーごとに特定できる範囲は次のとおりです。

- **構造**: 検証エラーではファイルと構造名を記録し、`key` は `layers` または `layers[n]` になります。ファイル自体を読み込めなかった場合は `file` のみになります。
- **パターン（構造 IO）**: ファイルとパターン名を記録します。パーサーが特定できる範囲で `key` は `anchor`、`name`、`layers`、`shape`、`shape.type`、`shape.offset`、`mappings`、`mappings.X` のいずれかになります。
- **レシピ**: ファイルと位置を必ず記録します。`key` は例外発生時に処理していたトップレベルキー、出力不正時は `outputs[n]` になります。JSON として解析できなかったファイルはログにのみ記録され、エントリは作成されません。

ファイルを特定できないエラーは `errors.txt` とログにのみ残ります。
