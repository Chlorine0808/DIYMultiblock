# Registry Dump

Registry Dump writes the game's registry data and load errors to JSON files so the browser-based Machine Editor can provide ID autocomplete, icons, and error highlighting.

---

## 1. When It Runs

- **Automatic**: Runs once automatically after all mods finish loading (`FMLLoadCompleteEvent`). At this stage, `drops.json` and the icon atlas are not written.
- **Manual**: Run `/dmb dump` to write all registries and `drops.json`, printing the entry count and failure count for each file in chat.
- **Icons**: Run `/dmb dump icons` to render the icon atlas (`icons.png` and `icons.json`).

---

## 2. Output Location and Files

All files are written to `config/diymultiblock/dump/` and overwritten on each run. Display names use the game's current language setting, except on a dedicated server, which always writes English (`en_US`) names regardless of client language. To dump names in another language, run the command on a client (singleplayer). In any language, blocks and items without a translation for the current language are written as their lang keys (such as `tile.xxx.name`).

| File | Main Fields per Entry | Notes |
|---|---|---|
| `items.json` | `id`, `meta`, `name`, `mod` | One entry per creative-tab sub-item |
| `blocks.json` | `id`, `metas` (array), `name`, `mod` | |
| `fluids.json` | `name`, `displayName`, `mod` (registering mod), `temperature`, `gaseous` | |
| `oredict.json` | `name`, `entries` (array of `modid:name:meta`; wildcard meta is `*`) | |
| `biomes.json` | `name`, `id`, `temperature`, `rainfall`, `types` (BiomeDictionary tags) | |
| `dimensions.json` | `id`, `name`, `provider` | `name` and `provider` are left out if the provider cannot be instantiated |
| `enchantments.json` | `id`, `name` (lang key), `displayName`, `mod`, `maxLevel` | `mod` is inferred from the jar |
| `potions.json` | `id`, `name` (lang key), `displayName`, `mod` | Includes mod effects such as Thaumcraft warp |
| `entities.json` | `name` (EntityList name), `displayName` (if localized), `mod`, `id` (if global ID exists), `class`, `living`, `monster`, `egg` (whether a spawn egg exists) | |
| `drops.json` | `name`, `mod`, `drops`, `rare` | Written only by `/dmb dump` ([Drops](#3-drops)) |
| `gases.json` | `name`, `displayName` | Only when Mekanism is installed |
| `aspects.json` | `tag`, `name`, `components` (array of tags) | Only when Thaumcraft is installed |
| `load_errors.json` | `file`, `kind`, `object`, `key`, `message` | Load error records ([Load Errors](#5-load-errors)) |

Every file shares the same wrapper format:

```text
{ "generated": "2026-12-06T10:00:00", "entries": [ ... ] }
```

Broken entries do not abort the dump; they are skipped, logged as warnings, and counted in the failure total shown in chat.

> [!NOTE]
> **How `mod` is determined**: Items, blocks, and fluids include their owning mod in their registry names. Enchantments and some entities lack this metadata, so the mod is inferred from the jar that loaded their class.

---

## 3. Drops

`drops.json` records kill drops for every mob extending `EntityLiving`. It is not written on startup; it is created only when you run `/dmb dump` (previous files are kept).

```text
{ "name": "Zombie", "mod": "minecraft",
  "drops": [ { "id": "minecraft:rotten_flesh", "meta": 0, "chance": 0.68, "min": 1, "max": 2 } ],
  "rare":  [ { "id": "minecraft:iron_ingot", "meta": 0, "chance": 0.34, "min": 1, "max": 1 } ] }
```

| Field | Meaning |
|---|---|
| `drops` | Regular drops. `chance` is the drop rate across 200 trials; `min` and `max` are the dropped stack size range |
| `rare` | Result of sampling `dropRareDrop` 50 times. Because vanilla calls it with a 2.5% chance, the effective chance is `chance × 0.025` |

- Because rates are sampled, probabilities are approximate and drops rarer than 1% may be missed.
- Sampling uses default-spawned mobs, so drops reflect default equipment and variants (such as sheep color or slime size).
- `LivingDropsEvent` fires during sampling, so drops added by other mods' event handlers are included.
- Mobs that throw an exception are counted as failures; mobs that cannot be instantiated are left out without being counted.

---

## 4. Icons

Running `/dmb dump icons` renders inventory icons for all item stacks, plus icons for fluids, gases, aspects, and potion effects, into a single atlas image.

Rendering requires a game client. Running the command on a dedicated server, or from someone other than the client host in singleplayer, returns an error message.

| File | Contents |
|---|---|
| `icons.png` | Atlas image (32 px per cell, 64 cells per row, as many rows as needed, transparent background) |
| `icons.json` | Coordinates of each icon inside the atlas |

```text
{ "generated": "2026-12-06T10:00:00", "size": 32, "columns": 64,
  "entries": [ { "id": "minecraft:wool:14", "x": 0, "y": 32 }, ... ],
  "failed": [ "modid:thing:3", ... ] }
```

- Item `id` is `modid:name` when metadata is 0, or `modid:name:meta` otherwise.
- Non-item icons use a type prefix: `#fluid:water`, `#gas:hydrogen` (Mekanism), `#aspect:ignis` (Thaumcraft), and `#potion:1`.
- Potion effects render as they appear in the inventory screen. Fluids tint their still texture with the fluid color, and aspects tint their icon with the aspect color.
- `x` and `y` are the top-left pixel coordinates of the cell.

---

## 5. Load Errors

`load_errors.json` is not a registry dump; it is overwritten on startup, after `/dmb reload`, and after every auto-reload. Recording the errors skipped by the loaders allows the Machine Editor to highlight the offending files and fields. When `entries` is empty, the latest load had no errors and the editor clears its error indicators.

```text
{ "file": "recipes/captured/foo.json", "kind": "recipe", "object": 2, "key": "duration", "message": "..." }
```

| Field | Meaning |
|---|---|
| `file` | Path relative to `config/diymultiblock` (using `/` separators). Required |
| `kind` | One of `structure`, `recipe`, or `pattern` |
| `object` | Structure name, pattern name, or the recipe's index in the file's `recipes` array. Omitted if unknown |
| `key` | JSON key inside the object (such as `layers[1]`, `mappings.C`, `outputs[0]`). Omitted if unknown |
| `message` | Error message |

Each loader reports as much location detail as it can determine:

- **Structures**: Validation errors record the file and structure name, with `key` set to `layers` or `layers[n]`. If the file itself fails to load, only `file` is recorded.
- **Patterns (Structure IO)**: Records the file and pattern name. Where the parser can identify the field, `key` is one of `anchor`, `name`, `layers`, `shape`, `shape.type`, `shape.offset`, `mappings`, or `mappings.X`.
- **Recipes**: Always records the file and index. `key` is the top-level key being parsed when an exception occurred, or `outputs[n]` for invalid outputs. Files that fail JSON parsing are logged only and produce no entry.

Errors that cannot be tied to a specific file appear only in `errors.txt` and the game log.
