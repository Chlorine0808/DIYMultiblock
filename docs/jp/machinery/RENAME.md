# OK Modular からの改名

この Mod は以前 OmoshiroiKamoの machinery モジュールでした。

## 変更した項目

| | 以前 | 現在 |
|---|---|---|
| 名称 | OK Modular | DIY Multiblock! |
| modid・ID ドメイン | `okmodular:` | `diymultiblock:` |
| 設定フォルダ | `config/okmodular/` | `config/diymultiblock/` |
| コマンド | `/okmodular` | `/diymultiblock`（短縮形 `/dmb`） |

一部のブロックとアイテムの ID も変更しました。

| 以前 | 現在 |
|---|---|
| `modular_item_input`、`modular_fluid_output_me` など（ポートとコントローラー） | `item_input`、`fluid_output_me` など（`modular_` を削除） |
| `machineBlueprint` | `machine_blueprint` |
| `tile.gas.<素材>`、`tile.liquid.<素材>`（流体ブロック） | `fluid_<素材>` |

## JSON に残った旧 ID

構造・レシピ・構造 IO のパターン・`tiers.json` に旧 ID が残っていても、新しい ID として読み込みます。

設定フォルダ内のファイルは、初回読み込み時に自動で新しい ID へ書き換えられます。元のファイルは `<ファイル名>.pre-rename` として同じ場所にバックアップされます。
書き換えられるのは ID のみで、並び順・コメント・その他の記述はそのまま保持します。

設定フォルダは `config/okmodular/` から `config/diymultiblock/` へ移動してください
（OmoshiroiKamo から移行する場合は `config/omoshiroikamo/modular/` から移動します）。
