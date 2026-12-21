# DIY Multiblock! 日本語ドキュメント

> 日本語版が正本です。英語版は日本語版の翻訳です。

DIY Multiblock! は、マルチブロック機械の構造・レシピ・挙動を JSON と専用エディターで自由に定義できる Minecraft 1.7.10 用の Mod です。

このトップページでは、目的に応じたドキュメントへの入口を案内します。

---

## 目的別ガイド

### プレイヤー向け

- **[プレイヤー向け基本ガイド](./gameplay/README.md)** — 設計図を使った建造・Tier や段数の選択、レンチやストラクチャーワンドの基本操作
- **[液体ポートとガスポート](./gameplay/ports.md)** — 容器搬入出口スロットの仕組み、複数種を保持できる多種ポートの仕様とクラフト
- **[ポートの色分け](./gameplay/port-colors.md)** — ポート塗装具による系統分け、色グループの評価順とレシピ選択ルール

### 制作者向け

初めて機械やレシピを作る場合は、付属のブラウザ用**機械エディター**またはゲーム内コマンドから始めると効率的です。

- **[機械エディター](./workflow/editor.md)** — 構造・レシピ・構造 IO をフォームと 3D ビューで編集する専用 HTML エディターの使い方
- **[コマンド・自動リロード・設定運用](./workflow/commands-and-reload.md)** — `/dmb` コマンド一覧、自動リロード、読み込みエラー確認、初回サンプル、パック独自 lang ファイル
- **[マルチプレイ：設定チェック](./workflow/multiplayer.md)** — サーバー・クライアント間の設定照合、対象ファイル、不一致時の挙動と無効化設定
- **[レシピのキャプチャ](./workflow/recipe-capture.md)** — 組み上がった機械のポートから `/dmb recipe` でレシピ JSON を自動生成する手順
- **[レジストリの書き出し](./workflow/registry-dump.md)** — `/dmb dump` / `/dmb dump icons` による補完用データ・ドロップ情報・アイコン書き出し

### JSON 仕様リファレンス（詳細確認向け）

- **構造**
  - **[構造 JSON リファレンス](./structures/format.md)** — マルチブロック構造定義、マッピング・Tier、外部接続、副構造、稼働条件、機械変数・レッドストーン出力、繰り返し層
  - **[構造 IO リファレンス](./structures/structure-io.md)** — ブロック配置全体を入出力として扱うパターン定義、確率・重み・ノイズ、`shape` による球体生成
- **レシピと式**
  - **[レシピ JSON リファレンス](./recipes/format.md)** — 入出力種別、`perTick`、レッドストーン、アイテム・ブロック NBT、継承、`forEach` 展開、NEI 表示、旧キー互換
  - **[条件 (Conditions)](./recipes/conditions.md)** — ブロック・バイオーム・ディメンション・天候・座標オフセット・NBT・論理演算・カスタム表示文
  - **[デコレーター (Decorators)](./recipes/decorators.md)** — 成功率・追加出力・重み付き抽選・ブロック採掘回収・触媒要件と抽選シード仕様
  - **[式リファレンス＆実用例集](./recipes/expressions.md)** — 演算子・組み込み変数・機械プロパティ・関数・評価タイミング・構造化形式・代表的な実用例

### 旧版から移行する方

- **[OmoshiroiKamo からの移行](./migration.md)** — 改名に伴う ID 変更、旧 ID の自動変換仕様、ワールド非互換の理由

---

## ファイル配置と基本前提

設定・定義ファイルはすべて `config/diymultiblock/` 配下に配置します。

```text
config/diymultiblock/
├── general.cfg          # 一般設定（自動リロード・多種ポート・塗装具など）
├── worldgen.cfg         # ワールド生成設定
├── tiers.json           # Tier 設定
├── lang/                # パック独自の翻訳ファイル（en_US.lang / ja_JP.lang）
├── structures/          # マルチブロック構造 JSON（直下のみ読み込み）
├── recipes/             # レシピ JSON（captured/ はキャプチャ出力先）
├── structure_io/        # 構造 IO パターン JSON
└── dump/                # /dmb dump が出力するエディター補完用ファイル
```

> [!IMPORTANT]
> `config/diymultiblock/` 配下の JSON および lang ファイルは **UTF-8** で保存してください。Mod は OS の既定文字コードにかかわらず、常に UTF-8 で読み書きします。
