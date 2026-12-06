# レジストリの書き出し

ブラウザのエディタが ID を補完できるように，ゲームのレジストリを JSON ファイルへ書き出す．
対象はアイテム，流体，鉱石辞書名，バイオームなどである．

## 実行されるとき

- すべての mod の読み込みが終わった時点で自動的に 1 回（`FMLLoadCompleteEvent`）．
- `/dmb dump` を打ったとき（権限レベル 2）．ファイルごとの件数と失敗数がチャットに返る．

## 出力先

`config/diymultiblock/dump/` である．実行のたびに上書きする．名前はゲームの現在の言語で書く．

| ファイル | 1 件の項目 |
|---|---|
| `items.json` | `id`，`meta`，`name`，`mod`．クリエイティブタブの種類ごとに 1 件 |
| `blocks.json` | `id`，`metas`（配列），`name`，`mod` |
| `fluids.json` | `name`，`displayName`，`mod`（登録した mod），`temperature`，`gaseous` |
| `oredict.json` | `name`，`entries`（`modid:name:meta` の配列．任意の meta は `*`） |
| `biomes.json` | `name`，`id`，`temperature`，`rainfall`，`types`（BiomeDictionary のタグ） |
| `dimensions.json` | `id`，`name`，`provider`（プロバイダを作れないとき `name` は null） |
| `enchantments.json` | `id`，`name`（lang キー），`displayName`，`mod`（[mod の割り出し](#mod-の割り出し)を見る），`maxLevel` |
| `entities.json` | `name`（EntityList の名前），`displayName`（lang にあるとき），`mod`，`id`（グローバル ID があるとき），`class`，`living`，`monster`，`egg`（スポーンエッグがあるか） |
| `gases.json` | `name`，`displayName`．Mekanism があるときだけ |
| `aspects.json` | `tag`，`name`，`components`（タグの配列）．Thaumcraft があるときだけ |
| `load_errors.json` | `file`，`kind`，`object`，`key`，`message`．[読み込みエラー](#読み込みエラー)を見る |

どのファイルも次の形をしている．

```text
{ "generated": "2026-12-06T10:00:00", "entries": [ ... ] }
```

壊れた項目が 1 つあっても書き出しは止まらない．その項目を飛ばし，ログに警告を残し，
失敗数をチャットの返答に数える．

### mod の割り出し

アイテム，ブロック，流体は登録名に登録した mod を含む．`registerModEntity` で登録したエンティティは FML が記録した mod を使う．
エンチャントと残りのエンティティには記録が無いので，クラスを読み込んだ jar から割り出す．
`net.minecraft.` の下のクラスは `minecraft` とする．1 つの jar に mod が複数あるときは，メインクラスのパッケージが最も長く一致する mod を選ぶ．
どれにも当たらなければ `mod` を書かない．別の mod のクラス（またはバニラのクラス）を流用した項目は，そのクラスの持ち主として出る．

## アイコン

`/dmb dump icons`（権限レベル 2）は，すべてのアイテムスタックのインベントリ用アイコンを 1 枚の画像へ描き出す．
描画にはゲームのクライアントが要る．専用サーバーで打ったとき，またはシングルプレイのワールドで送り主が自分でないときは，
その旨を返すだけである．自動では実行されず，同時に走らせられるのは 1 回だけである．

描くのは `items.json` と同じスタック（クリエイティブタブの種類ごとに 1 つ）で，画面外のバッファへ 1 ティックに 32 個ずつ描く．
そのためゲームは止まらない．進み具合は 10 % ごとと終了時にチャットへ出る．描画に失敗したスタックは飛ばして `failed` に載せ，
全体は止めない．

| ファイル | 内容 |
|---|---|
| `icons.png` | アトラス．1 マス 32 px，1 行 64 マス，行数は必要なだけ．背景は透明 |
| `icons.json` | 各アイコンのマスの位置 |

```text
{ "generated": "2026-12-06T10:00:00", "size": 32, "columns": 64,
  "entries": [ { "id": "minecraft:wool:14", "x": 0, "y": 32 }, ... ],
  "failed": [ "modid:thing:3", ... ] }
```

`id` は meta が 0 なら `modid:name`，それ以外は `modid:name:meta` である．`x` と `y` はマスの左上のピクセル位置である．
失敗したスタックにはマスを割り当てない．

## 読み込みエラー

`load_errors.json` はレジストリではない．読み込みのたびにゲームが書き直す．対象は起動時，`/dmb reload` のあと，自動の読み直しのあとである．
ローダーが読み捨てたものを並べるので，エディタはそのファイルとフィールドに印を付けられる．
`entries` が空なら直前の読み込みにエラーはなく，エディタは印を消す．

```text
{ "file": "recipes/captured/foo.json", "kind": "recipe", "object": 2, "key": "duration", "message": "..." }
```

| フィールド | 意味 |
|---|---|
| `file` | `config/diymultiblock` からの相対パス（区切りは `/`）．必ずある |
| `kind` | `structure`，`recipe`，`pattern` のどれか |
| `object` | 構造体かパターンの名前，またはレシピがそのファイルの `recipes` 配列の何番目か（0 始まりの数）．不明なら出さない |
| `key` | オブジェクトの中の JSON キー．`layers[1]`，`mappings.C`，`outputs[0]` など．不明なら出さない |
| `message` | エラーの文面 |

ローダーごとに分かる範囲は次のとおりである．

- 構造体: 検証エラーではファイルと構造体名．`key` は `layers` か `layers[n]` である．読めなかったファイルは `file` だけになる．
- パターン: ファイルとパターン名．パーサーが分かる範囲で `key` は `anchor`，`name`，`layers`，`shape`，`shape.type`，`shape.offset`，`mappings`，`mappings.X` のどれかである．
- レシピ: ファイルと位置は必ずある．`key` は例外が出たときに読んでいたトップレベルのキー，出力が不正なときは `outputs[n]` である．JSON として読めなかったファイルはログにだけ出て，項目は作らない．

ファイルを特定できないエラー（起動時の例外など）は，`errors.txt` とログにだけ残る．
書き出しに失敗しても読み込みは止まらず，ログに残すだけである．
