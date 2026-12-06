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

## Remembering the folder and saving

- The browser remembers the folder you opened. Next time a "Reopen" button appears. When you press it, the browser asks again for permission to read and write.
- Before saving, the editor shows a diff for each file. New files, files that only get reformatted and files with recipes moved from a capture are marked. "Changes as zip" shows the same diff.
- ↶ and ↷, or Ctrl+Z and Ctrl+Y outside a text field, undo and redo. Edits made less than 0.6 seconds apart undo as one step. Inside a text field the browser's own undo applies.

## Load error marks

For 15 seconds after a save, the editor rereads `dump/load_errors.json`. Errors written by the game's auto-reload appear in the overall check list as "Load error".
If the structure or recipe you have open has an error, its card gets a red outline. When the error names a row, as in `inputs[2]`, the outline goes on that row.

## Fields the form can write

- Conditions (`conditions`) can nest and, or, not, xor, nand and nor.
- An output's `nbtList` is written as the list's path and one operation per line.
- A structure's `tierStructures` (tier from add-on structures) is written as name, tier, component, counting mode and offsets.
- Structure IO (patterns) open from "Structure IO" in the list on the left. Draw the shape in layers or make it a sphere. Write random mappings as weights.

## Trying an expression

When you select an expression field, "Try it" appears under the field notes in the dictionary on the right. Enter a value for each variable the expression uses and the result shows at once.
Random numbers (`random()` and the like) use the value you enter, 0.5 at first. For amount and time fields the value the game uses, such as a whole number of at least 0, is shown as well.
For an assignment, it shows the variable's value after the assignment.

## Item list and shape editing

- The "Items" tab on the right searches the registry's items and blocks by ID and display name. Drag one into a field or the palette. Click one to put it in the last ID field you selected.
- Dragging a block onto the palette adds a symbol for it. The swatches show display names.
- In the shape table, left click paints and right click picks a colour. Hold Shift and drag to fill a rectangle.
- You can copy and paste a layer and flip it across or back to front. With "all layers" ticked, a flip applies to every layer.
- Dragging the 3D view sideways turns it by 90°. Clicking a block paints that position with the current colour.
- Rows of inputs and outputs, conditions, decorators, periodic, redstone outputs and add-on structures, and recipes in the list on the left, can be reordered by dragging the ⠿ at their left.

## Search across files

The "Find" tab on the right (Ctrl+Shift+F) searches every field of every file. You can search for an ID, a variable name or part of an expression. Keys such as the variable names in `variables` are searched too.
With "Whole field" ticked, only fields whose whole content matches are listed. Clicking a result opens that structure or recipe and moves to the field.

## Biome scatter

When a condition is set to "Biome", "Pick by temperature × humidity" appears next to the name and tag fields. It plots the registry's biomes by temperature (across) and humidity (up).
Drag a box to put its range into `minTemp`, `maxTemp`, `minHumid` and `maxHumid`. The names of the biomes in the range appear under the plot.
The temperature the game checks drops with height, so for a machine placed high up it is a little lower than the plot shows.
