# マルチプレイ：設定チェック

マルチプレイでは、サーバーは `config/diymultiblock/` の中身をクライアントへ送信しません。各クライアントは自分の `config/diymultiblock/` を読み込んで NEI・構造プレビュー・GUI を構築します。クライアントとサーバーのファイルが異なると、NEI やプレビューにサーバーで動かない機械やレシピが表示されたり、`itemPortSlots` の不一致によってアイテムポートを開いた際にクライアントがクラッシュしたりします。FML はログイン時にこれらを検知しません。

そのため、サーバーはログイン時に各クライアントの設定を照合し、差異がある場合はクライアント側で切断します。

---

## 1. 比較対象

| 比較対象 | 比較方法 |
| :--- | :--- |
| `tiers.json` | ファイル内容 |
| `structures/*.json` | ファイル内容（ローダーと同様、フォルダ直下のみ） |
| `recipes/**/*.json` | ファイル内容（`recipes/captured/` を含む全サブフォルダ） |
| `structure_io/*.json`（または `structureIoDirectory` で指定したフォルダ） | ファイル内容（フォルダ直下のみ） |
| `general.cfg` | ファイル本文ではなく、両側で使用する以下の値のみ：<br>`itemPortSlots`、`*PortCapacity` 系、`*PortTransfer` 系、`multiPortTankCounts`、`enabledTierCount`、`structureIoDirectory`、`painterDyeCapacity`、`painterDyePerPaint`、`painterDyePerDyeItem` |

### 比較対象外

以下は比較されません。

- `dump/`、`nbt/`、`scans/`、`lang/`、`NEIdimensions.json`、`worldgen.cfg`、`errors.txt`
- バックアップファイル（`*.bak`、`*.pre-rename`）
- 片側のみで使用する `general.cfg` キー（サーバー専用: `autoReload*`、`ic2*`、`rftToEU`、`checkClientConfig` / クライアント専用: `defaultTintColor`、`showAllCanisters`）

ファイル内容はバイト単位で比較されますが、先頭の UTF-8 BOM と改行コード（CRLF）の差は無視されるため、Windows と Linux 間でパックをコピーしても一致します。UTF-8 以外の文字コードで保存されたファイルは不一致になります。

---

## 2. 設定が異なる場合の挙動

ログイン時に不一致が見つかると、クライアントは自動的に切断し、理由を表示します。

- 画面には最大 5 件まで「サーバーのみに存在」「クライアントのみに存在」「内容が異なる」の区別と対処法が表示されます（全件はクライアントログに出力されます）。
- `general.cfg` の値は `general.cfg#itemPortSlots` のように表示されます。
- 解消するには、サーバーの `config/diymultiblock/` をクライアントの `config/diymultiblock/` へコピーし、**ゲームを再起動**してください。クライアントは起動時にのみファイルを読み込むため、起動中のコピーは再起動まで反映されません。
- シングルプレイおよび LAN 公開ホストはサーバーとクライアントが同じファイルを読むため常に一致します。LAN 参加ゲストは通常のクライアントと同様にチェックされます。

---

## 3. サーバー側でリロードした後の挙動

`/dmb reload`、自動リロード、およびレシピキャプチャの保存（`/dmb recipe save`）を行うと、新しい比較リストがオンライン中の全クライアントへ送信されます。

- 設定が一致しなくなったクライアントにはチャットで警告が表示されますが、**接続自体は維持されます**（サーバー側の編集で全プレイヤーが即座に切断されないようにするため）。
- ただし、次回ログイン時はファイルが一致するまで接続が拒否されます。

---

## 4. チェックを無効にする

サーバー側の `config/diymultiblock/general.cfg` で `checkClientConfig=false` を設定してください。参照されるのはサーバー側の設定値のみであり、無効時はサーバーが何も送信せず、クライアント側も比較を行いません。
