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
| `fluids.json` | `name`，`displayName`，`mod`（流体にブロックがあるとき），`temperature`，`gaseous` |
| `oredict.json` | `name`，`entries`（`modid:name:meta` の配列．任意の meta は `*`） |
| `biomes.json` | `name`，`id`，`temperature`，`rainfall`，`types`（BiomeDictionary のタグ） |
| `dimensions.json` | `id`，`name`，`provider`（プロバイダを作れないとき `name` は null） |
| `enchantments.json` | `id`，`name`（lang キー），`displayName`，`maxLevel` |
| `gases.json` | `name`，`displayName`．Mekanism があるときだけ |
| `aspects.json` | `tag`，`name`，`components`（タグの配列）．Thaumcraft があるときだけ |

どのファイルも次の形をしている．

```text
{ "generated": "2026-12-06T10:00:00", "entries": [ ... ] }
```

壊れた項目が 1 つあっても書き出しは止まらない．その項目を飛ばし，ログに警告を残し，
失敗数をチャットの返答に数える．
