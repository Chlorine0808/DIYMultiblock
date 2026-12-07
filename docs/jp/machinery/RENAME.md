# OK Modular からの改名

この mod は以前 **OK Modular**（modid `okmodular`）という名前でした。さらに前は OmoshiroiKamo
（modid `omoshiroikamo`）の machinery モジュールでした。今は **DIY Multiblock!**（modid `diymultiblock`）です。

## 変わったもの

| | 以前 | 今 |
|---|---|---|
| 名前 | OK Modular | DIY Multiblock! |
| modid・ID のドメイン | `okmodular:` | `diymultiblock:` |
| config のフォルダ | `config/okmodular/` | `config/diymultiblock/` |
| コマンド | `/okmodular` | `/diymultiblock`（短縮形 `/dmb`） |

ブロックとアイテムの名前も一部変わりました。

| 以前 | 今 |
|---|---|
| `modular_item_input`、`modular_fluid_output_me` など（ポートとコントローラー） | `item_input`、`fluid_output_me` など（`modular_` を外した） |
| `machineBlueprint` | `machine_blueprint` |
| `tile.gas.<素材>`、`tile.liquid.<素材>`（流体のブロック） | `fluid_<素材>` |

ケーシング（`casing_plain` など）、素材（`ingot`・`plate`・`gear`・`dust`）、レンチ、構造の杖は名前が変わりません。
流体そのもの（`helium`、`steam` など）の名前も変わりません。

## JSON に残った旧 ID

構造・レシピ・構造 IO のパターン・`tiers.json` に旧 ID が書かれていても、新しい ID として読みます。

- `okmodular:` の ID はすべて読みます。上の表で名前が変わったものは新しい名前にします
- `omoshiroikamo:` の ID は machinery のものだけを読みます。ポート、`modular_machine_controller`、`vis_bridge`、
  `machineBlueprint`、`structure_wand`、`wrench` です。`modular_machine_casing` は meta を保ったまま `casing_plain` として読みます。
  OmoshiroiKamo のほかのモジュールの ID は触りません。`omoshiroikamo:modular_redstone_output` も読み替えません。赤石出力ポートは OK Modular になってから足したブロックで、OmoshiroiKamo にはありませんでした（`okmodular:modular_redstone_output` は読み替えます）

設定フォルダのファイルは、初めて読んだときに新しい ID へ書き換えます。元のファイルは `<名前>.pre-rename` として横に残します（前のバックアップがあれば上書きしません）。
書き換えるのは ID だけで、並び・コメント・ほかの文字はそのままです。書き換えたファイルごとに 1 行ログに出します。
書き込めないファイルは新しい ID として読み、旧 ID ごとに 1 回警告します。`/diymultiblock reload` のたびにもう一度警告します。

## ワールドは引き継げない

modid を変えたので、ブロック・アイテム・TileEntity の ID がすべて変わりました。
既存のワールドにある機械・ポート・アイテムは戻りません。更新する前にワールドのバックアップを取り、機械を建て直してください。

config のフォルダは `config/okmodular/` から `config/diymultiblock/` へ移してください
（OmoshiroiKamo から移るときは `config/omoshiroikamo/modular/` から）。
NEI のハンドラ ID も変わったので、NEI のハンドラの並びと非表示の設定は元に戻ります。
