# DIY Multiblock! Documentation

DIY Multiblock! is a Minecraft 1.7.10 mod that lets you freely define the shapes, recipes, and behavior of multiblock machines with JSON files and a dedicated editor.

Use this page as an entry point to the documentation for your task.

---

## Guides by Role

### For Players

- **[Player Guide](./gameplay/README.md)** — Building with blueprints, choosing tiers and layer counts, and using the Wrench and Structure Wand
- **[Ports](./gameplay/ports.md)** — Container input/output slots, ME output ports, and multi-fluid / multi-gas ports
- **[Port Colors](./gameplay/port-colors.md)** — Separating lines with the Port Painter, group evaluation order, and recipe selection rules

### For Modpack Authors

When creating your first machines and recipes, start with the browser-based **Machine Editor** or in-game commands.

- **[Machine Editor](./workflow/editor.md)** — Using the standalone HTML editor to edit machines, recipes, and structure patterns with forms and a 3D view
- **[Commands, Auto-Reload, and Config Management](./workflow/commands-and-reload.md)** — `/dmb` command reference, auto-reload, checking load errors, default examples, and pack-specific lang files
- **[Multiplayer: Config Check](./workflow/multiplayer.md)** — Server-client config verification, checked files, mismatch behavior, and how to disable the check
- **[Recipe Capture](./workflow/recipe-capture.md)** — Generating recipe JSON automatically from a formed machine's ports with `/dmb recipe`
- **[Registry Dump](./workflow/registry-dump.md)** — Exporting autocomplete data, drop info, and icons with `/dmb dump` and `/dmb dump icons`

### JSON Specification Reference

- **Structures**
  - **[Machine JSON Reference](./structures/format.md)** — Multiblock machine definitions, mappings and tiers, external connections, modules, machine conditions, machine variables, redstone outputs, and repeating layers
  - **[Structure Pattern Reference](./structures/structure-io.md)** — Pattern definitions that treat an entire block arrangement as an input or output, probabilities, weights, noise, and sphere generation with `shape`
- **Recipes and Expressions**
  - **[Recipe JSON Reference](./recipes/format.md)** — Input/output types, `perTick`, redstone, item/block NBT, inheritance, `forEach` expansion, NEI display, and legacy key compatibility
  - **[Conditions](./recipes/conditions.md)** — Block, biome, dimension, weather, coordinate offsets, NBT, logical operators, and custom display text
  - **[Decorators](./recipes/decorators.md)** — Success chance, bonus outputs, weighted draws, block harvesting, catalyst requirements, and random seed behavior
  - **[Expression Reference and Examples](./recipes/expressions.md)** — Operators, built-in variables, machine properties, functions, evaluation timing, structured form, and practical examples

### Migrating from Older Versions

- **[Migrating from OmoshiroiKamo](./migration.md)** — ID changes from the rename, automatic conversion of old IDs, and why existing worlds do not carry over

---

## Known Bugs

### A recipe can start without enough inputs

When two or more external ports are blocks of one storage that shares its contents, the contents are counted once per port. For example, with two blocks of a connected battery holding 500 RF in total set as external ports, the machine sees 1000 RF, and a recipe that uses 1000 RF starts on only 500 RF. Items, fluids, and other resources behave the same way.

Until fixed, connect each storage through only one external port.

---

## File Layout and Encoding

Place all configuration and definition files under `config/diymultiblock/`.

```text
config/diymultiblock/
├── general.cfg          # General settings (auto-reload, multi ports, Port Painter, etc.)
├── worldgen.cfg         # World generation settings
├── tiers.json           # Tier settings
├── lang/                # Pack-specific translation files (en_US.lang / ja_JP.lang)
├── structures/          # Multiblock machine JSON (top-level files only)
├── recipes/             # Recipe JSON (captured/ stores captured recipes)
├── structure_io/        # Structure pattern JSON
└── dump/                # Autocomplete data written by /dmb dump for the editor
```

> [!IMPORTANT]
> Save all JSON and lang files under `config/diymultiblock/` in **UTF-8**. The mod always reads and writes them as UTF-8 regardless of the OS default character encoding.
