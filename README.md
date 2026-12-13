# DIY Multiblock!

Modular multiblock machines for Minecraft 1.7.10.
Structures and recipes are defined in JSON.

Split out of [OmoshiroiKamo](https://github.com/Shigure-Ruiseki/OmoshiroiKamo). 
**DIY Multiblock! is a standalone mod — it does not require OmoshiroiKamo.**

> [!CAUTION]
> **Not a drop-in replacement for OmoshiroiKamo's machinery module.**
> Block IDs moved from `omoshiroikamo:` to `diymultiblock:`, so machines in an existing world do not come back.
> Back up your world before updating.

## Required mods

| Mod | Minimum version |
|---|---|
| [GTNHLib](https://github.com/GTNewHorizons/GTNHLib) | 0.11.41 |
| [StructureLib](https://github.com/GTNewHorizons/StructureLib) | 1.4.39 |
| [ModularUI2](https://github.com/GTNewHorizons/ModularUI2) | 2.3.79-1.7.10 |
| [NotEnoughItems (GTNH)](https://github.com/GTNewHorizons/NotEnoughItems) | 2.8.102-GTNH |

Waila, BlockRenderer6343, Thaumcraft, AE2, ThaumicEnergistics, Mekanism, EnderIO, IC2, CoFH and Botania are integrated when present.

## Configuration

```
config/diymultiblock/
  general.cfg      worldgen.cfg      tiers.json
  recipes/         structures/       ← each folder gets an errors.txt
  structure_io/
```

### Example machines

On first launch, when `config/diymultiblock/` does not exist at all, `structures/`, `recipes/` and `structure_io/` are filled with eight example machines: Assembler, Metal Former, Pressurized Crusher, Ore Transformer, Phased Alloy Forge, Spatial Shifter, Tall Smelter and Dye Mixer.
They are working machines, there to be read, changed or deleted. Each file starts with a `"_comment"` in English on what the machine shows; loading ignores it.

- When `config/diymultiblock/` exists, nothing is written, even if one of the folders is missing, so a deleted example stays deleted. Delete the whole `config/diymultiblock/` to get the examples back.
- The Assembler's own blocks (controller, plain casing, item ports, energy port) and the wrench are made at a crafting table. Every other casing and port is made in the Assembler.
- The machines run on RF from another mod; DIY Multiblock! adds no generator.

## Documentation

| Topic | English |
|---|---|
| Structures | [docs/en/structures/](docs/en/structures/) |
| Recipes | [docs/en/recipes/](docs/en/recipes/) |
| Machines | [docs/en/machinery/](docs/en/machinery/) |

## Migration

- **From OmoshiroiKamo's machinery**: move `config/omoshiroikamo/modular/{structures,recipes}/` and `tiers.json` into `config/diymultiblock/`.
- Old `omoshiroikamo:` machinery ids in those files are read as `diymultiblock:` ids, with a warning per id. Replace them to silence the warnings.
- NBT is now reached only through `nbt(...)` / `has_nbt(...)` — dot notation and the `tile_nbt` condition were removed.
- The world property `redstone` was renamed to `redstone_signal`. A recipe that still uses `redstone` fails to load with `Unknown variable`.
- See [EXPRESSION_REFERENCE](docs/en/recipes/EXPRESSION_REFERENCE.md).

## Development setup

```
./gradlew build
```

Dependencies are resolved from JitPack and the GTNH Maven, so no local publishing step is needed. Gradle wants a modern JDK
(`.java-version` asks for 25; 21 works too); the mod itself ships as Java 8 bytecode.

### In-game selftest

```
./gradlew runServer -Pselftest
```

This starts a dev server on a fresh flat world, runs every scenario in `selftest/scenarios/` one at a time, writes a report, and stops by itself. Nothing runs without `-Pselftest` (`-Pselftest=false` also leaves it off), and it only runs in a deobfuscated dev environment, never from a release jar.

- `-Pselftest.only=<prefix>[,<prefix>...]` runs only the scenarios whose id or section starts with one of the prefixes. It is a prefix match, so `3.5` also picks up `3.55`. A scenario file that fails to parse as a whole has no section, so it is always kept and shows up as a failure.
- `-Pselftest.port=<n>` sets the server port (default 25571).
- The report is `run/selftest/report/index.html`. It is a local file; do not publish it.
- Scenarios and fixtures live in `selftest/` (not in the jar). Expected values come from `docs/` and the developer's local `run/TESTING.md` (gitignored, so it is not in the repository), and every expectation carries a `source` naming the file and section. Never edit an expectation to match the current behaviour.

## License

LGPL-3.0. Some code is adapted from [OKCore](https://github.com/Shigure-Ruiseki/OKCore) (LGPL-3.0) and CyclopsCore (MIT); see [NOTICE](NOTICE).

---

# DIY Multiblock!（日本語）

Minecraft 1.7.10 用のモジュラーマルチブロック機械 mod である。
機械の構造とレシピを JSON で定義して、新しいマルチブロック機械を追加できる。

[OmoshiroiKamo](https://github.com/Shigure-Ruiseki/OmoshiroiKamo) の machinery モジュールを分離したものである。
**DIY Multiblock! は単体で動き、OmoshiroiKamo を必要としない。**

> [!CAUTION]
> **OmoshiroiKamo の machinery モジュールとそのまま入れ替えることはできない。**
> ブロック ID が `omoshiroikamo:` から `diymultiblock:` に変わったので、既存のワールドにある機械は戻らない。
> 更新する前に、ワールドのバックアップを取ること。

## 前提 mod

| Mod | 最低バージョン |
|---|---|
| [GTNHLib](https://github.com/GTNewHorizons/GTNHLib) | 0.11.41 |
| [StructureLib](https://github.com/GTNewHorizons/StructureLib) | 1.4.39 |
| [ModularUI2](https://github.com/GTNewHorizons/ModularUI2) | 2.3.79-1.7.10 |
| [NotEnoughItems (GTNH)](https://github.com/GTNewHorizons/NotEnoughItems) | 2.8.102-GTNH |

Waila、BlockRenderer6343、Thaumcraft、AE2、ThaumicEnergistics、Mekanism、EnderIO、IC2、CoFH、Botania が入っていれば、それぞれと連携する。

## 設定ファイル

```
config/diymultiblock/
  general.cfg      worldgen.cfg      tiers.json
  recipes/         structures/       ← 各フォルダに errors.txt が出力される
  structure_io/
```

### お手本の機械

DIY Multiblock! は初回起動時に、`config/diymultiblock/` そのものが無ければ、`structures/`、`recipes/`、`structure_io/` にお手本の機械 8 台（Assembler、Metal Former、Pressurized Crusher、Ore Transformer、Phased Alloy Forge、Spatial Shifter、Tall Smelter、Dye Mixer）を書き出す。
お手本はそのまま動く機械で、読んでも書き換えても消してもよい。各ファイルの先頭には、その機械で何を見せているかを英語で書いた `"_comment"` がある。読み込みはこのキーを無視する。

- `config/diymultiblock/` があれば、フォルダが 1 つ欠けていても何も書き出さないので、消したお手本は戻らない。戻すには `config/diymultiblock/` ごと消す
- クラフト台で作れるのは、Assembler 自身の部品（コントローラ、Plain ケーシング、アイテムポート、エネルギーポート）と Wrench だけである。ほかのケーシングとポートは Assembler で作る
- 機械は他 mod の RF で動く。DIY Multiblock! は発電機を追加しない

## ドキュメント

| 対象 | 日本語 |
|---|---|
| 構造体 | [docs/jp/structures/](docs/jp/structures/) |
| レシピ | [docs/jp/recipes/](docs/jp/recipes/) |
| 機械 | [docs/jp/machinery/](docs/jp/machinery/) |

## 移行

- OmoshiroiKamo の machinery から移るときは、`config/omoshiroikamo/modular/{structures,recipes}/` と `tiers.json` を `config/diymultiblock/` へ移す。
- ファイルに残った `omoshiroikamo:` の machinery の ID は、`diymultiblock:` の ID として読む。旧 ID ごとに警告が出るので、書き換えて消す。
- NBT には `nbt(...)` / `has_nbt(...)` でしかアクセスできなくなった。ドット記法と `tile_nbt` 条件は削除した。
- 世界プロパティの `redstone` は `redstone_signal` に改名した。`redstone` を書いたままのレシピは、`Unknown variable` で読み込みに失敗する。
- 詳しくは [EXPRESSION_REFERENCE](docs/jp/recipes/EXPRESSION_REFERENCE.md) を参照。

## 開発環境

```
./gradlew build
```

依存は JitPack と GTNH の Maven から取得するので、ローカルへの publish は要らない。Gradle の実行には新しい JDK が要る
（`.java-version` は 25 を指定しているが、21 でも動く）。mod 自体は Java 8 のバイトコードとして出力される。

### ゲーム内 selftest

```
./gradlew runServer -Pselftest
```

新しい平坦ワールドで開発サーバーを起動し，`selftest/scenarios/` のシナリオを 1 件ずつ回して報告を書き，自分で停止する．`-Pselftest` が無ければ何も動かない（`-Pselftest=false` でも動かない）．難読化を解いた開発環境でだけ動き，配布用の jar では動かない．

- `-Pselftest.only=<接頭辞>[,<接頭辞>...]` は，id または節がいずれかの接頭辞で始まるシナリオだけを回す．前方一致なので，`3.5` は `3.55` も拾う．ファイル全体の読み込みに失敗したシナリオは節を持たないので，常に残して失敗として報告する．
- `-Pselftest.port=<n>` でサーバーのポートを指定する（既定は 25571）．
- 報告は `run/selftest/report/index.html` である．ローカルのファイルであり，公開しない．
- シナリオと fixture は `selftest/` に置く（jar には入れない）．期待値は `docs/` と開発者の手元にある `run/TESTING.md`（gitignore 対象でリポジトリには無い）から書き，すべての期待値に出典（ファイルと節）を `source` として付ける．現在の挙動に合わせて期待値を書き換えてはならない．

## ライセンス

LGPL-3.0 である．一部のコードは [OKCore](https://github.com/Shigure-Ruiseki/OKCore)（LGPL-3.0）と CyclopsCore（MIT）から取り込んだ．詳しくは [NOTICE](NOTICE) を参照．
