# Machine editor

`tools/machine-editor/index.html` is a single HTML page for editing structure and recipe JSON through forms.
It needs no server; open it in a browser. It is still a prototype.

## Opening it

- In Chrome or Edge, press "Open folder" and pick `config/diymultiblock` (or the `config` folder above it). The editor reads and writes it directly.
- In Firefox, "Open folder" only reads. "Changes as zip" packs the changed files into one zip to unpack over `config/diymultiblock`.
- After saving, the game reloads by itself a moment later (auto-reload, on by default; see [Reloading](../structures/JSON_FORMAT.md#automatic-reload)). If you turned it off, run `/dmb reload`.
- The files and fields that failed to load are written to `dump/load_errors.json` after every reload (see [Registry dump](./REGISTRY_DUMP.md#load-errors)).

## Display

- The language menu at the top right switches between Japanese and English, including the dictionary and the "How do I" tab.
- ◐ switches between the light and dark themes.
- Both choices are remembered by the browser. The first time, the editor follows the browser language and the system colour scheme.

## Completion and checks from the registry

Every time the game starts it writes its registries to `config/diymultiblock/dump/` (see [Registry dump](./REGISTRY_DUMP.md)).
When a folder is opened, the editor also reads `dump/` and uses it to:

- suggest IDs in item and block fields, matching both the ID and the display name, and show the display name of the ID typed;
- suggest names in fluid, gas, aspect, ore dictionary, biome and dimension fields;
- show what an ore dictionary name holds next to the field;
- warn about IDs that are not in the registry.

When the registry is more than three days old, the header shows its date. `/dmb dump` writes it again.
Without `dump/` there are fewer suggestions and no ID warnings.
"Read item list" is a fallback that adds IDs from a text file with one ID per line, or from a JSON array of IDs.

## Checks across all files

The top of the editing pane lists problems found across all files. Click one to open that structure or recipe.

- IDs, fluids, gases, aspects, ore names, biomes and dimensions missing from the registry
- Structures without a controller Q
- Structures whose recipe groups have no recipes
- Recipe groups with no structure to run them
- Structures without a port for an input or output kind their recipes use
- Structure IO patterns no recipe uses

Checks for the selected structure or recipe alone are listed below it under "Checks".
