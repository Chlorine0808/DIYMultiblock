# コマンド・自動リロード・設定運用

機械やレシピを制作・デバッグするときに使う `/diymultiblock` コマンド、ファイルの自動リロード、エラーの確認方法、初回起動サンプル、およびパック独自の翻訳ファイルの運用方法をまとめます。

---

## 1. コマンド一覧

すべてのコマンドは `/diymultiblock` と短縮形 `/dmb` のどちらでも実行できます。

| コマンド | 必要権限 | 内容 |
|---|---|---|
| `/dmb reload` | OP（レベル 2）※ | 機械定義・レシピ定義・Tier 設定・構造パターン・パック lang ファイルを再読み込みします |
| `/dmb errors` | OP（レベル 2）※ | 直前の読み込みエラーの先頭 5 件と `errors.txt` のパスを表示します |
| `/dmb list` | OP（レベル 2） | 登録済みのカスタム機械一覧（機械名・表示名・レシピグループ・定義有無）を表示します |
| `/dmb wand save <name>` | OP（レベル 2） | ストラクチャーワンドで選択した範囲をスキャンし、`structures/<name>.json` として保存します |
| `/dmb hand` / `/dmb nbt hand` | 全員（レベル 0） | 手に持っているアイテムの ID・メタ値・個数・NBT をチャットに表示します |
| `/dmb nbt hand save` | OP（レベル 2） | 手に持っているアイテムの NBT をファイルへ保存します |
| `/dmb nbt look` | OP（レベル 2） | 視線先（5 ブロック以内）のブロックの ID・メタ値・座標・タイルエンティティ NBT を表示します |
| `/dmb scan save` | OP（レベル 2） | スキャナーの直前の測定結果を `config/diymultiblock/scans/` へ保存します |
| `/dmb recipe ...` | OP（レベル 2） | 組み上がった機械のポートからレシピ下書きを作成・編集・保存します（[レシピのキャプチャ](./recipe-capture.md)） |
| `/dmb dump` | OP（レベル 2） | レジストリ情報と Mob ドロップ情報を `dump/` へ書き出します（[レジストリの書き出し](./registry-dump.md)） |
| `/dmb dump icons` | OP（レベル 2・クライアント必須） | アイテム・液体・ガス・アスペクト・ポーション効果のアイコンアトラスを `dump/` へ書き出します |

---

## 2. 自動リロード

ワールドまたはサーバーの稼働中、ゲームは `config/diymultiblock/` 配下のフォルダをすべて監視しています。`.json` ファイルが更新されると（手動保存・機械エディターからの保存を問わず）、変更が 0.5 秒落ち着いたタイミングで `/dmb reload` と同じ再読み込みを自動実行します。

- 複数ファイルを同時に保存しても再読み込みは 1 回にまとまります。
- `dump/` 配下の変更および `.json` 以外のファイルは無視されます。
- 再読み込みはサーバースレッド上で実行され、`dump/load_errors.json` も同時に更新されます。

シングルプレイでは再読み込みの結果が NEI にもそのまま反映されます。マルチプレイでの挙動は [マルチプレイ：設定チェック](./multiplayer.md) を参照してください。

### 自動リロードの設定

`config/diymultiblock/general.cfg` で動作を変更できます。

| 設定キー | 既定値 | 意味 |
|---|---|---|
| `autoReload` | `true` | JSON ファイルの変更を検知して自動で再読み込みします。`false` にした場合は `/dmb reload` で手動実行します |
| `autoReloadAnnounce` | `true` | 検知したファイル名と残存エラー件数をチャットに通知します |
| `autoReloadAnnounceToAll` | `false` | 通知をオペレーターだけでなく全プレイヤーへ送信します |

---

## 3. 読み込みエラーの確認

読み込みに失敗した機械・レシピ・構造パターンは、フォルダごとに JSON と同じ階層の `errors.txt` へ書き出されます。

- `config/diymultiblock/structures/errors.txt`
- `config/diymultiblock/recipes/errors.txt`
- `config/diymultiblock/structure_io/errors.txt`（`structureIoDirectory` 設定に従います）

また、機械エディターでのハイライト用に `config/diymultiblock/dump/load_errors.json` も毎回上書きされます（詳細は [レジストリの書き出し](./registry-dump.md#5-読み込みエラー)）。

### チャット通知と `/dmb errors`

オペレーターのログイン時および `/dmb reload`（または自動リロード）の実行後に、エラーが残っていればチャットに件数が通知されます（例: `DIY Multiblock!: 読み込みエラー 3 件 [一覧]`）。

`[一覧]` をクリックするか `/dmb errors` を実行すると、先頭 5 件が 1 行ずつ表示され、残件数とエラーが発生している `errors.txt` のパスが件数付きで表示されます。

- シングルプレイではパスをクリックするとファイルを開けます。
- シングルプレイ（LAN 公開時を含む）では、チート設定にかかわらずワールドのホストのみが通知の受信および `/dmb errors`・`/dmb reload` の実行を行えます。
- 構文エラーや読み込み時の例外など、より詳細なスタックトレースを確認したい場合は `logs/latest.log` を確認してください。

---

## 4. 初回起動のサンプル

ゲーム起動時に `config/diymultiblock/` フォルダ自体が存在しない場合、サンプルファイルが書き出されます。サンプルは有効な状態で他の定義ファイルと同様に動作します。

- 機械エディターの「+ 新規」メニューから、同じサンプル機械をテンプレートとして複製できます（[機械エディター](./editor.md#新規作成とサンプルテンプレート)）。

---

## 5. パック独自の翻訳（高度な説明）

機械の稼働条件やレシピ条件のカスタム表示文（`"description": "@mypack.cond.rain"` など）を多言語化したい場合、パック用の lang ファイルを `config/diymultiblock/lang/` に配置します。

- ファイル名は言語コード名にします（`en_US.lang`、`ja_JP.lang` など）。文字コードは **UTF-8** で保存してください。
- 書式は Minecraft 標準と同じで、1 行に `key=value` を記述し、`#` で始まる行はコメントになります。

```properties
# config/diymultiblock/lang/ja_JP.lang
mypack.cond.rain=雨が降っていること
```

### 読み込みと優先順位

- クライアントの `config/diymultiblock/lang/` に置かれた翻訳は、本 Mod 自身の翻訳を含め他のすべての翻訳より優先されます。
- `en_US.lang` はクライアントの選択言語に訳がないキーのフォールバックとして使用されます。
- リソース再読み込み（`F3+T`）および `/dmb reload` の際に再読み込みされます。
- 各クライアントは自身の `config/diymultiblock/lang/` を読み込むため、Modpack として配布する際は同梱してください（専用サーバーも英語出力用に読み込みます）。
- 条件の `description` での使い方は [条件 (Conditions)](../recipes/conditions.md#5-プレイヤーへの表示文とカスタム説明-高度な説明) を参照してください。
