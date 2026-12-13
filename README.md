# DIY Multiblock!

**Build multiblock machines of your own, with their own shapes, recipes and behaviour!**

DIY Multiblock! is a multiblock mod for Minecraft 1.7.10 in which you define every machine yourself.

## What it does

- **Make shapes.** Design the shape of each multiblock yourself.
- **Make recipes.** Besides items, fluids, energy, mana, gas and more, blocks and whole multiblock structures can be inputs or outputs.
- **Set conditions and chances.** Stop a machine unless the sky is visible, add bonus outputs, require a catalyst, and so on.
- **Scan structures.** Scan a structure you have built in the world, touch it up, and it becomes the machine's shape.
- **Capture recipes.** Put the ingredients and the products in a machine's ports, run a command, and you get a draft of the recipe.
- **NEI support (WIP).** With BlockRenderer6343 installed, NEI also shows the machine's shape in 3D.
- **GUI editing (WIP).** A browser-based editor is in the works! It may ship with the mod some day.

### Six example machines

On first launch, DIY Multiblock! writes six example machines into `config/diymultiblock/`.
Machines run on RF, but DIY Multiblock! adds no generator. (You can, of course, build one yourself.)

### Integrations

- Waila
- BlockRenderer6343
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

| Mod | Minimum version | Where to get it |
|---|---|---|
| GTNHLib | 0.11.41 | [CurseForge](https://www.curseforge.com/minecraft/mc-mods/gtnhlib) / [Modrinth](https://modrinth.com/mod/gtnhlib) |
| StructureLib | 1.4.39 | [GitHub releases](https://github.com/GTNewHorizons/StructureLib/releases) |
| ModularUI2 | 2.3.79-1.7.10 | [CurseForge](https://www.curseforge.com/minecraft/mc-mods/modularui) / [Modrinth](https://modrinth.com/mod/modularui) — pick a file whose name ends in `-1.7.10` |
| NotEnoughItems (GTNH) | 2.8.102-GTNH | [GitHub releases](https://github.com/GTNewHorizons/NotEnoughItems/releases) — the GTNH fork, not the original NEI. It needs CodeChickenCore 1.4.12 or later |
| UniMixins | — | [GitHub releases](https://github.com/LegacyModdingMC/UniMixins/releases) — GTNHLib and ModularUI2 need it |

## Moving from OmoshiroiKamo's machinery

[Renamed from OmoshiroiKamo](https://github.com/Chlorine0808/DIYMultiblock/blob/main/docs/en/machinery/RENAME.md)

## Documentation

- [Structures](https://github.com/Chlorine0808/DIYMultiblock/tree/main/docs/en/structures)
- [Recipes](https://github.com/Chlorine0808/DIYMultiblock/tree/main/docs/en/recipes)
- [Machines](https://github.com/Chlorine0808/DIYMultiblock/tree/main/docs/en/machinery)
- Japanese: [docs/jp](https://github.com/Chlorine0808/DIYMultiblock/tree/main/docs/jp)

Bug reports go to the [issue tracker](https://github.com/Chlorine0808/DIYMultiblock/issues).

## Credits and license

- Based on the machinery module of OmoshiroiKamo. Many thanks to **Shigure Ruiseki**, my co-developer.
- Licensed under the [GNU LGPL v3](https://github.com/Chlorine0808/DIYMultiblock/blob/main/LICENSE).
- Includes code adapted from OKCore (LGPL-3.0, Shigure Ruiseki) and CyclopsCore (MIT, rubensworks). See [NOTICE](https://github.com/Chlorine0808/DIYMultiblock/blob/main/NOTICE).

---

# DIY Multiblock!

**形もレシピも挙動もオリジナルの、自分だけのマルチブロック機械を作ろう！**

DIY Multiblock! は、機械をすべて自分で定義する Minecraft 1.7.10 用のマルチブロック Mod である。

## できること

- **形を作る。** マルチブロックの形を自分で作れる。
- **レシピを作る。** アイテム、液体、エネルギー、マナ、ガスなどに加え、ブロックやマルチブロックの構造体を入力や出力にできる。
- **条件や確率を決める。** 空が見えないときは止める、ボーナスの出力を付ける、触媒を要求する、といった指定ができる。
- **構造をスキャンする。** 自分で実際に組み立てた構造をスキャンし、少し手直しして形を定義できる。
- **レシピを取り込む。** 機械のポートに材料と成果物を入れてコマンドを打つと、レシピの下書きができる。
- **NEI 対応 (WIP)** BlockRenderer6343 を入れると、機械の形も 3D 表示できる。
- **GUI での編集 (WIP)** ブラウザで編集できるツールを制作中！そのうちmodに同梱できるかも。

### 見本の機械 6 台

初回起動時に `config/diymultiblock/` へ見本の機械 6 台を作る。
機械は RF で動くが、DIY Multiblock! は発電機を追加しない。(もちろん自作できる)

### 連携 Mod

- Waila
- BlockRenderer6343
- Thaumcraft
- AE2
- Thaumic Energistics
- Mekanism
- EnderIO
- IC2
- CoFH
- Botania

今後も追加予定！

## 前提 Mod

| Mod | 最低バージョン | 入手先 |
|---|---|---|
| GTNHLib | 0.11.41 | [CurseForge](https://www.curseforge.com/minecraft/mc-mods/gtnhlib) / [Modrinth](https://modrinth.com/mod/gtnhlib) |
| StructureLib | 1.4.39 | [GitHub の Releases](https://github.com/GTNewHorizons/StructureLib/releases) |
| ModularUI2 | 2.3.79-1.7.10 | [CurseForge](https://www.curseforge.com/minecraft/mc-mods/modularui) / [Modrinth](https://modrinth.com/mod/modularui)。ファイル名が `-1.7.10` で終わるものを選ぶ |
| NotEnoughItems (GTNH) | 2.8.102-GTNH | [GitHub releases](https://github.com/GTNewHorizons/NotEnoughItems/releases)。元の NEI ではなく GTNH 版。CodeChickenCore 1.4.12 以上も要る |
| UniMixins | — | [GitHub releases](https://github.com/LegacyModdingMC/UniMixins/releases)。GTNHLib と ModularUI2 が使う |

## OmoshiroiKamo の machinery から移る

[OmoshiroiKamoからの改名](https://github.com/Chlorine0808/DIYMultiblock/blob/main/docs/jp/machinery/RENAME.md)

## ドキュメント

- [構造体](https://github.com/Chlorine0808/DIYMultiblock/tree/main/docs/jp/structures)
- [レシピ](https://github.com/Chlorine0808/DIYMultiblock/tree/main/docs/jp/recipes)
- [機械](https://github.com/Chlorine0808/DIYMultiblock/tree/main/docs/jp/machinery)
- 英語版：[docs/en](https://github.com/Chlorine0808/DIYMultiblock/tree/main/docs/en)

不具合は [Issues](https://github.com/Chlorine0808/DIYMultiblock/issues) へ報告してほしい。

## クレジットとライセンス

- OmoshiroiKamo の machinery モジュールを元にしている。共同開発者である **Shigure Ruiseki** さんに感謝する。
- ライセンスは [GNU LGPL v3](https://github.com/Chlorine0808/DIYMultiblock/blob/main/LICENSE) である。
- OKCore（LGPL-3.0、Shigure Ruiseki）と CyclopsCore（MIT、rubensworks）のコードを一部取り込んでいる。詳しくは [NOTICE](https://github.com/Chlorine0808/DIYMultiblock/blob/main/NOTICE) を参照。
