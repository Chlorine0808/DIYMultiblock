# Registry dump

The mod writes the game's registries to JSON files so the browser editor can complete IDs
(items, fluids, oredict names, biomes and so on).

## When it runs

- Automatically once every mod has finished loading (`FMLLoadCompleteEvent`).
- On demand with `/dmb dump` (permission level 2). It replies with the entry count and failure count per file.

## Where the files go

`config/diymultiblock/dump/`. Each run overwrites the files. Names are written in the game's current language.

| File | Entry fields |
|---|---|
| `items.json` | `id`, `meta`, `name`, `mod`. One entry per creative-tab variant |
| `blocks.json` | `id`, `metas` (list), `name`, `mod` |
| `fluids.json` | `name`, `displayName`, `mod` (the mod that registered it), `temperature`, `gaseous` |
| `oredict.json` | `name`, `entries` (list of `modid:name:meta`, `*` for any meta) |
| `biomes.json` | `name`, `id`, `temperature`, `rainfall`, `types` (BiomeDictionary tags) |
| `dimensions.json` | `id`, `name`, `provider` (`name` is null when the provider cannot be built) |
| `enchantments.json` | `id`, `name` (lang key), `displayName`, `mod` (see [Which mod](#which-mod)), `maxLevel` |
| `potions.json` | `id`, `name` (lang key), `displayName` and `mod` for each potion effect, mods' ones such as Thaumcraft's warp included |
| `entities.json` | `name` (EntityList name), `displayName` (when the lang has one), `mod`, `id` (global id, when it has one), `class`, `living`, `monster`, `egg` (has a spawn egg) |
| `drops.json` | `name`, `mod`, `drops`, `rare`. Only from `/dmb dump`. See [Drops](#drops) |
| `gases.json` | `name`, `displayName`. Only with Mekanism |
| `aspects.json` | `tag`, `name`, `components` (list of tags). Only with Thaumcraft |
| `load_errors.json` | `file`, `kind`, `object`, `key`, `message`. See [Load errors](#load-errors) |

Every file has this shape:

```text
{ "generated": "2026-12-06T10:00:00", "entries": [ ... ] }
```

One broken entry does not stop the dump: it is skipped, a warning goes to the log, and the
failure is counted in the chat reply.

### Which mod

Items, blocks and fluids carry the registering mod in their registry name. Entities registered with
`registerModEntity` take the mod FML recorded. Enchantments and the other entities record nothing, so the dump looks
at the jar their class loaded from. Classes under `net.minecraft.` are `minecraft`. When one jar holds several mods, the mod
whose main class shares the longest package wins. When nothing matches, `mod` is left out. A mod that reuses another
mod's class (or a vanilla one) is reported as that class's owner.

## Drops

`drops.json` lists what every `EntityLiving` mob drops when killed. Building a mob needs a world, so the file is not
written at startup, only by `/dmb dump` (the previous file stays until then).

The dump builds one mob, keeps it out of the world, and calls its loot methods in the order a player kill does.
`LivingDropsEvent` is posted on the result of `dropFewItems` and `dropEquipment`, so drops other mods add through the
event are included. This repeats 200 times with Looting 0.

```text
{ "name": "Zombie", "mod": "minecraft",
  "drops": [ { "id": "minecraft:rotten_flesh", "meta": 0, "chance": 0.68, "min": 1, "max": 2 } ],
  "rare":  [ { "id": "minecraft:iron_ingot", "meta": 0, "chance": 0.34, "min": 1, "max": 1 } ] }
```

| Field | Meaning |
|---|---|
| `drops` | Ordinary drops. `chance` is the share of the 200 kills that dropped it; `min` and `max` are the count range when it dropped |
| `rare` | `dropRareDrop` counted 50 times. Vanilla calls it only 2.5 % of the time, so the real chance is `chance` × 0.025 |

- The chances come from counting, so treat them as estimates. Drops under 1 % can be missed.
- The mob is fresh, so equipment and variants (sheep colour, slime size and so on) are the defaults.
- A mod that spawns items straight into the world from the event is not counted, and those items land near the world origin.
- A mob that cannot be built, or that throws while dropping, is skipped and counted as a failure.

## Icons

`/dmb dump icons` (permission level 2) renders every item stack's inventory icon, and the icons of fluids, gases and aspects, into one atlas. It needs the game
client: on a dedicated server, or when the sender is not the local player of a single-player world, it only says so.
It never runs automatically, and only one run can be active at a time.

It draws the same stacks as `items.json` (one per creative-tab variant) off-screen, spending 15 ms per client tick (32 stacks at most),
and writes `icons.png` on a separate thread, so the game keeps running. About ten thousand stacks take just under a
minute. A tick that draws a slow item for the first time can still hitch for about 0.3 seconds. Progress goes to the chat every 10 % and at the end. A stack that fails to render, or that draws nothing, is skipped
and listed in `failed`; it does not stop the run.

| File | Content |
|---|---|
| `icons.png` | The atlas: 32 px cells, 64 per row, as many rows as needed, transparent background |
| `icons.json` | The cell of each icon |

```text
{ "generated": "2026-12-06T10:00:00", "size": 32, "columns": 64,
  "entries": [ { "id": "minecraft:wool:14", "x": 0, "y": 32 }, ... ],
  "failed": [ "modid:thing:3", ... ] }
```

`id` is `modid:name` for meta 0 and `modid:name:meta` otherwise. Fluids, gases (Mekanism), aspects (Thaumcraft) and potion effects put their kind first, as in `#fluid:water`, `#gas:hydrogen`, `#aspect:ignis` and `#potion:1`. An effect is drawn the way the inventory screen draws it: its status icon, then Forge's `renderInventoryEffect`. A fluid is drawn as its still texture in the fluid's colour, an aspect as its image in the aspect's colour. `x` and `y` are the pixel offset of the cell's
top-left corner. Failed stacks take no cell.

## Load errors

`load_errors.json` is not a registry. The game rewrites it after every load: at startup, after `/dmb reload`
and after an automatic reload. It lists what the loaders dropped, so the editor can mark those files and fields.
An empty `entries` list means the last load was clean, and the editor clears its marks.

```text
{ "file": "recipes/captured/foo.json", "kind": "recipe", "object": 2, "key": "duration", "message": "..." }
```

| Field | Meaning |
|---|---|
| `file` | The file relative to `config/diymultiblock`, with `/`. Always present |
| `kind` | `structure`, `recipe` or `pattern` |
| `object` | A structure or pattern name, or the position of a recipe in the file's `recipes` array (a number, counted from 0; the recipe's `registryName` when the position is unknown). Left out when unknown |
| `key` | The JSON key inside the object, such as `layers[1]`, `mappings.C` or `outputs[0]`. Left out when unknown |
| `message` | The error text |

How much each loader knows:

- Structures: file and structure name for validation errors; `key` is `layers` or `layers[n]`. A file that cannot be read has only `file`.
- Patterns: file and pattern name; `key` is `anchor`, `name`, `layers`, `shape`, `shape.type`, `shape.offset`, `mappings` or `mappings.X` where the parser knows it.
- Recipes: file and position always; `key` is the top-level key being read when the error was thrown, or `outputs[n]` for an invalid output. A recipe whose JSON could not be parsed at all is only logged and has no entry.

Errors that name no file (for example an exception during startup) stay in `errors.txt` and the log only.
Writing the file never stops a load: a failure is logged.
