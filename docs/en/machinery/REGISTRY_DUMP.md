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
| `load_errors.json` | `file`, `kind`, `object`, `key`, `message`. See [Load errors](#load-errors) |

Every file has this shape:

```text
{ "generated": "2026-12-06T10:00:00", "entries": [ ... ] }
```

One broken entry does not stop the dump: it is skipped, a warning goes to the log, and the
failure is counted in the chat reply.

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
| `object` | A structure or pattern name, or the position of a recipe in the file's `recipes` array (a number, counted from 0). Left out when unknown |
| `key` | The JSON key inside the object, such as `layers[1]`, `mappings.C` or `outputs[0]`. Left out when unknown |
| `message` | The error text |

How much each loader knows:

- Structures: file and structure name for validation errors; `key` is `layers` or `layers[n]`. A file that cannot be read has only `file`.
- Patterns: file and pattern name; `key` is `anchor`, `name`, `layers`, `shape`, `shape.type`, `shape.offset`, `mappings` or `mappings.X` where the parser knows it.
- Recipes: file and position always; `key` is the top-level key being read when the error was thrown, or `outputs[n]` for an invalid output. A recipe whose JSON could not be parsed at all is only logged and has no entry.

Errors that name no file (for example an exception during startup) stay in `errors.txt` and the log only.
Writing the file never stops a load: a failure is logged.
