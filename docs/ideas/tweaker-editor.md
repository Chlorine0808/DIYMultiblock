# MineTweaker 用のエディタ（案）

状態：案のみ．リリース後に検討する（2026-12-07）．

DMB のエディタ（`tools/machine-editor/index.html`）と同じ仕組みで，MineTweaker のスクリプト（`.zs`）を編集するエディタを作る案である．

## DMB の仕組みのうち流用できるもの

DMB のエディタは次の 4 つの部品からなる．

1. ゲームが `dump/` にレジストリを JSON で書き出す
2. HTML がそれを読み，補完と ID の検査をする
3. 差分を見せてから保存する
4. 自動リロードの後に `load_errors.json` を読み戻し，エラーの場所に印を付ける

1・2・4 は出力の形式によらない．3 の書き出しを `.zs` の生成に替えれば，MineTweaker 用になる．

## ExternalTweakerModified が解いていること

`../ExternalTweakerModified` は Bartz24 の ExternalTweaker（Forge 1.10.2，Swing の単体アプリ）の改変版である．

- **ハンドラごとの引数の形**：起動時に ASM データから `@ZenClass` を集め，`@ZenMethod` の引数の型と `@Optional` を一覧にする．フォームは型から組み立てるので，ハンドラごとの定義表を手で作らなくてよい
- **読み戻し**：`import` を解釈し，解釈できない行は `unparsedLines` に残す．行単位で，分かる行だけをフォームで扱う

一方で，データは Java のシリアライズ形式（`.etd`）なので HTML からは読めない．アイコンは NEI の itempanel_icons，鉱石辞書は csv から別々に読む．保存後のリロードやエラーの返しは無い．

## 組み合わせ方の案

1. ExternalTweakerModified のゲーム側で，`@ZenMethod` のシグネチャを `methods.json` に書き出す．アイテム・液体・鉱石辞書は DMB の dump と同じ形式にする
2. HTML のエディタを共通部品（補完・ID の検査・アイテムパネル・差分を見てからの保存）と，出力ごとの部分（DMB の JSON，Tweaker の ZS）に分ける
3. ZS の出力先は `scripts/generated/` に限る．手書きの行は残し，分かる行だけを扱う

MineTweaker の対応は DMB 本体に入れない．連携の口は dump の JSON 形式だけにする（他人が改変するライブラリに依存しない方針）．

## 判定（2026-12-08）

- エディタは共通部品を別ファイルにし，DMB 用と Tweaker 用の両方から読む．配布の形はまだ考えない
- ハンドラの引数の形は，ゲーム側で `methods.json` に書き出す
- 扱う `.zs` は，まず `scripts/generated/` だけにする．ETM は既存の `.zs` も行単位で読めるので，あとで広げられる
- ハンドラは引数の形から全部を扱う．ユーザー：今の ETM は使いにくい
- ユーザーによると `/mt reload` はしっかり動く．ETM のゲーム側で `scripts/generated/` の変更を見張り，自動で `/mt reload` を打つ

## 未確認のこと

- スクリプトのエラーを `minetweaker.log` からどう拾い，エラーの場所に印を付けるか
