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
| `fluids.json` | `name`, `displayName`, `mod` (when the fluid has a block), `temperature`, `gaseous` |
| `oredict.json` | `name`, `entries` (list of `modid:name:meta`, `*` for any meta) |
| `biomes.json` | `name`, `id`, `temperature`, `rainfall`, `types` (BiomeDictionary tags) |
| `dimensions.json` | `id`, `name`, `provider` (`name` is null when the provider cannot be built) |
| `enchantments.json` | `id`, `name` (lang key), `displayName`, `maxLevel` |
| `gases.json` | `name`, `displayName`. Only with Mekanism |
| `aspects.json` | `tag`, `name`, `components` (list of tags). Only with Thaumcraft |

Every file has this shape:

```text
{ "generated": "2026-12-06T10:00:00", "entries": [ ... ] }
```

One broken entry does not stop the dump: it is skipped, a warning goes to the log, and the
failure is counted in the chat reply.
