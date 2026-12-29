# DIY Multiblock!

![DIY Multiblock!](https://raw.githubusercontent.com/Chlorine0808/DIYMultiblock/main/docs/images/banner.png)

**Build your own multiblock machines — custom shapes, recipes, and behavior!**

A Minecraft 1.7.10 multiblock mod where you define every machine yourself.

## What it does

- **Design structures**: Design custom multiblock shapes freely.
- **Create recipes**: Use items, fluids, energy, mana, gas, and more — as well as blocks and entire multiblock structures — as inputs or outputs.
- **Set conditions and chances**: Stop a machine unless the sky is visible, add bonus outputs, require catalysts, and more.
- **Scan structures**: Scan a structure built in the world and fine-tune it into a machine shape.
- **Capture recipes**: Place ingredients and outputs in a machine's ports and run a command to generate a recipe draft automatically.
- **NEI support**: With BlockRenderer6343 installed, NEI also displays machine shapes in 3D.
- **Edit with a GUI**: Use the [Machine Editor](https://chlorine0808.github.io/DIYMultiblock/tools/machine-editor/index.html) right in your browser ([how to use it](https://github.com/Chlorine0808/DIYMultiblock/blob/main/docs/en/workflow/editor.md)).

![The machine editor, showing the layers and 3D view of the Dye Mixer](https://raw.githubusercontent.com/Chlorine0808/DIYMultiblock/main/docs/images/editor_structure.png)

### Example machines

![The Dye Mixer, one of the example machines](https://raw.githubusercontent.com/Chlorine0808/DIYMultiblock/main/docs/images/dye_mixer.png)

On first launch, DIY Multiblock! generates example machines in `config/diymultiblock/`.
Most machines run on RF. The examples include a coal-burning Generator, so you can start without another power mod.

### Integrations

- WAILA
- BlockRenderer6343 (1.4.25 or later)
- Thaumcraft
- AE2
- Thaumic Energistics
- Mekanism
- EnderIO
- IC2
- CoFH
- Botania

More to come!

## Required mods

| Mod | Tested version | Where to get it |
|---|---|---|
| GTNHLib | 0.11.60 | [CurseForge](https://www.curseforge.com/minecraft/mc-mods/gtnhlib) / [Modrinth](https://modrinth.com/mod/gtnhlib) |
| StructureLib | 1.4.47 | [GitHub Releases](https://github.com/GTNewHorizons/StructureLib/releases) |
| ModularUI2 | 2.3.99-1.7.10 | [CurseForge](https://www.curseforge.com/minecraft/mc-mods/modularui) / [Modrinth](https://modrinth.com/mod/modularui) — pick a file ending in `-1.7.10` |
| NotEnoughItems (GTNH) | 2.8.178-GTNH | [GitHub Releases](https://github.com/GTNewHorizons/NotEnoughItems/releases) — the GTNH fork, not the original NEI (also requires CodeChickenCore 1.4.24 or later) |
| UniMixins | — | [GitHub Releases](https://github.com/LegacyModdingMC/UniMixins/releases) — required by GTNHLib and ModularUI2 |

## Moving from OmoshiroiKamo's machinery

[Migrating from OmoshiroiKamo](https://github.com/Chlorine0808/DIYMultiblock/blob/main/docs/en/migration.md)

## Documentation

- [Documentation Home](https://github.com/Chlorine0808/DIYMultiblock/blob/main/docs/en/README.md)
- [Player Guides](https://github.com/Chlorine0808/DIYMultiblock/tree/main/docs/en/gameplay)
- [Authoring & Workflow Guides (Editor / Commands / Capture / Dump)](https://github.com/Chlorine0808/DIYMultiblock/tree/main/docs/en/workflow)
- [Machine & Structure Pattern Reference](https://github.com/Chlorine0808/DIYMultiblock/tree/main/docs/en/structures)
- [Recipe & Expression Reference](https://github.com/Chlorine0808/DIYMultiblock/tree/main/docs/en/recipes)

Report bugs on the [issue tracker](https://github.com/Chlorine0808/DIYMultiblock/issues).

## Credits and license

- Based on the machinery module of OmoshiroiKamo. Many thanks to **Shigure Ruiseki**, my co-developer.
- Most of the code was written with AI assistance, though all design and implementation ideas are the author's own. All textures were hand-made by the author and refined with AI assistance. The Japanese documentation, translations, and editor text were drafted with AI and reviewed in full by the author, and the English versions were translated from them with AI assistance.
- Licensed under the [GNU LGPL v3](https://github.com/Chlorine0808/DIYMultiblock/blob/main/LICENSE).
- Includes code adapted from OKCore (LGPL-3.0, Shigure Ruiseki) and CyclopsCore (MIT, rubensworks). See [NOTICE](https://github.com/Chlorine0808/DIYMultiblock/blob/main/NOTICE).

---

# DIY Multiblock!

![DIY Multiblock!](https://raw.githubusercontent.com/Chlorine0808/DIYMultiblock/main/docs/images/banner.png)

**形もレシピも挙動も思いのまま。自分だけのマルチブロック機械を作ろう！**

あらゆる機械を自分で定義できる Minecraft 1.7.10 用のマルチブロック Mod

## できること

- **構造を作る**: マルチブロックの形状を自由に設計できます。
- **レシピを作る**: アイテム・液体・エネルギー・マナ・ガスなどに加え、ブロックやマルチブロック構造そのものも入出力にできます。
- **条件や確率を決める**: 「空が見えないと停止する」「確率で追加出力を出す」「触媒を要求する」といった細かい条件を設定できます。
- **構造をスキャンする**: ワールド上で実際に組み上げた構造をスキャンし、微調整するだけで機械の形状として定義できます。
- **レシピをキャプチャする**: 機械のポートに材料と成果物を入れてコマンドを実行するだけで、レシピの下書きを自動生成できます。
- **NEI 対応**: BlockRenderer6343 を導入すると、機械の形状も 3D で表示されます。
- **GUI で編集する**: 専用の[機械エディター](https://chlorine0808.github.io/DIYMultiblock/tools/machine-editor/index.html)をブラウザで開いて使えます（[使い方](https://github.com/Chlorine0808/DIYMultiblock/blob/main/docs/jp/workflow/editor.md)）。

![機械エディターで Dye Mixer の層と 3D 表示を開いた画面](https://raw.githubusercontent.com/Chlorine0808/DIYMultiblock/main/docs/images/editor_structure.png)

### サンプルの機械

![サンプルの機械の 1 つ、Dye Mixer](https://raw.githubusercontent.com/Chlorine0808/DIYMultiblock/main/docs/images/dye_mixer.png)

初回起動時に `config/diymultiblock/` へサンプルの機械が生成されます。
多くの機械は RF で動作します。サンプルに石炭を燃やす発電機（Generator）があるため、他の発電 Mod がなくても始められます。

### 連携 Mod

- WAILA
- BlockRenderer6343（1.4.25 以上）
- Thaumcraft
- AE2
- Thaumic Energistics
- Mekanism
- EnderIO
- IC2
- CoFH
- Botania

今後も追加予定です！

## 前提 Mod

| Mod | 動作確認済みバージョン | 入手先 |
|---|---|---|
| GTNHLib | 0.11.60 | [CurseForge](https://www.curseforge.com/minecraft/mc-mods/gtnhlib) / [Modrinth](https://modrinth.com/mod/gtnhlib) |
| StructureLib | 1.4.47 | [GitHub Releases](https://github.com/GTNewHorizons/StructureLib/releases) |
| ModularUI2 | 2.3.99-1.7.10 | [CurseForge](https://www.curseforge.com/minecraft/mc-mods/modularui) / [Modrinth](https://modrinth.com/mod/modularui)（ファイル名が `-1.7.10` で終わるものを選択） |
| NotEnoughItems (GTNH) | 2.8.178-GTNH | [GitHub Releases](https://github.com/GTNewHorizons/NotEnoughItems/releases)（本家 NEI ではなく GTNH 版。CodeChickenCore 1.4.24 以上も必要） |
| UniMixins | — | [GitHub Releases](https://github.com/LegacyModdingMC/UniMixins/releases)（GTNHLib と ModularUI2 の前提） |

## OmoshiroiKamo の machinery からの移行

[OmoshiroiKamo からの移行](https://github.com/Chlorine0808/DIYMultiblock/blob/main/docs/jp/migration.md)

## ドキュメント

- [ドキュメント一覧（トップ）](https://github.com/Chlorine0808/DIYMultiblock/blob/main/docs/jp/README.md)
- [プレイヤー向けガイド](https://github.com/Chlorine0808/DIYMultiblock/tree/main/docs/jp/gameplay)
- [制作・運用ガイド（エディター / コマンド / キャプチャ / ダンプ）](https://github.com/Chlorine0808/DIYMultiblock/tree/main/docs/jp/workflow)
- [機械・構造パターン リファレンス](https://github.com/Chlorine0808/DIYMultiblock/tree/main/docs/jp/structures)
- [レシピ・式リファレンス](https://github.com/Chlorine0808/DIYMultiblock/tree/main/docs/jp/recipes)

不具合の報告は [Issues](https://github.com/Chlorine0808/DIYMultiblock/issues) までお願いします。

## クレジットとライセンス

- OmoshiroiKamo の machinery モジュールをベースにしています。共同開発者の **Shigure Ruiseki** さんに深く感謝します。
- コードの大半は AI の支援を受けて作成していますが、実装のアイデアはすべて作者によるものです。テクスチャはすべて自作したものを AI とともに改良しました。日本語のドキュメント・翻訳・エディターの文言は AI で下書きしたあとすべて作者が推敲しており、英語版はそれをもとに AI で翻訳しています。
- ライセンスは [GNU LGPL v3](https://github.com/Chlorine0808/DIYMultiblock/blob/main/LICENSE) です。
- OKCore（LGPL-3.0、Shigure Ruiseki）および CyclopsCore（MIT、rubensworks）のコードを一部取り込んでいます。詳しくは [NOTICE](https://github.com/Chlorine0808/DIYMultiblock/blob/main/NOTICE) を参照してください。
