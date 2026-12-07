# Renamed from OK Modular

This mod used to be called **OK Modular** (modid `okmodular`). Before that it was the machinery module
of OmoshiroiKamo (modid `omoshiroikamo`). It is now **DIY Multiblock!** (modid `diymultiblock`).

## What changed

| | Before | Now |
|---|---|---|
| Name | OK Modular | DIY Multiblock! |
| modid / id domain | `okmodular:` | `diymultiblock:` |
| Config folder | `config/okmodular/` | `config/diymultiblock/` |
| Command | `/okmodular` | `/diymultiblock`, or the short form `/dmb` |

Some block and item names changed as well:

| Before | Now |
|---|---|
| `modular_item_input`, `modular_fluid_output_me`, ... (ports and controller) | `item_input`, `fluid_output_me`, ... (the `modular_` prefix is gone) |
| `machineBlueprint` | `machine_blueprint` |
| `tile.gas.<material>`, `tile.liquid.<material>` (fluid blocks) | `fluid_<material>` |

Casings (`casing_plain`, ...), materials (`ingot`, `plate`, `gear`, `dust`), the wrench and the
structure wand keep their names. Fluids themselves (`helium`, `steam`, ...) keep their names too.

## Old ids in your JSON files

Structures, recipes, structure IO patterns and `tiers.json` may still name blocks and items by their
old ids. They are read as the new ids:

- every `okmodular:` id, with the renamed names above mapped to the new ones;
- `omoshiroikamo:` ids of the machinery only: the ports, `modular_machine_controller`, `vis_bridge`,
  `machineBlueprint`, `structure_wand` and `wrench`. `modular_machine_casing` is read as
  `casing_plain`, keeping its meta. Ids of OmoshiroiKamo's other modules are left as they are.
  `omoshiroikamo:modular_redstone_output` is not read either: OmoshiroiKamo never had that block,
  since the redstone output port came after the move to OK Modular (`okmodular:modular_redstone_output`
  is read).

Files in the config folder are rewritten with the new ids the first time they are read, and the
original is kept beside each as `<name>.pre-rename` (an earlier backup is not overwritten). Only the
ids change; layout, comments and other text stay as they were. One line in the log names each file
rewritten. A file that cannot be written is still read with the new ids, and each old id in it logs
one warning, again on every `/diymultiblock reload`.

## Worlds are not carried over

Changing the modid changes every block, item and TileEntity id, so machines, ports and items in an
existing world do not come back. Back up your world before updating, and rebuild the machines.

Move your config folder from `config/okmodular/` to `config/diymultiblock/` (or from
`config/omoshiroikamo/modular/` when coming from OmoshiroiKamo). NEI's handler order and hidden
handlers reset, since the handler ids changed.
