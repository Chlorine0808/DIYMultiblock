# Migrating from OmoshiroiKamo

This mod was previously the machinery module of **OmoshiroiKamo**.

---

## 1. What Changed

| Item | Current |
|---|---|
| Name | DIY Multiblock! |
| modid / ID domain | `diymultiblock:` |
| Config folder | `config/diymultiblock/` |
| Command | `/diymultiblock` (short form `/dmb`) |

Some block and item IDs also changed.

| Target | Current ID |
|---|---|
| Ports and controller | `item_input`, `fluid_output_me`, etc. |
| Blueprint | `machine_blueprint` |
| Fluid blocks | `fluid_<material>` |

Casings (`casing_plain`, etc.), materials (`ingot`, `plate`, `gear`, `dust`), the Wrench, and the Structure Wand keep their names. Fluid names (`helium`, `steam`, etc.) also stay unchanged.

---

## 2. Automatic Conversion of Old IDs in JSON

Even if old IDs remain in machines, recipes, structure patterns, or `tiers.json`, the mod reads them as the new IDs.

### Automatic File Rewriting and Backups

On first load, files in the config folder have old IDs rewritten automatically to the new IDs, with originals backed up in the same folder as `<filename>.pre-rename` (key order and comments remain intact).

---

## 3. World Migration and Precautions

> [!WARNING]
> **Blocks and items in existing worlds do not carry over.** Because changing the modid changes every block, item, and TileEntity ID, machines, ports, and held items in existing worlds disappear. Always back up your world before updating, then rebuild your machines after migrating.

Follow these steps to migrate:

1. Back up your existing world.
2. Move your config files into `config/diymultiblock/`.
3. Launch the game. Old IDs in JSON files convert automatically.
