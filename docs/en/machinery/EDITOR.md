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

The "Find" tab on the right (Ctrl+F) searches every field of every file. You can search for an ID, a variable name or part of an expression. Keys such as the variable names in `variables` are searched too.
With "Whole field" ticked, only fields whose whole content matches are listed. Clicking a result opens that structure or recipe and moves to the field.

## Biome scatter

When a condition is set to "Biome", "Pick by temperature × humidity" appears next to the name and tag fields. It plots the registry's biomes by temperature (across) and humidity (up).
Drag a box to put its range into `minTemp`, `maxTemp`, `minHumid` and `maxHumid`. The names of the biomes in the range appear under the plot.
The temperature the game checks drops with height, so for a machine placed high up it is a little lower than the plot shows.

## How NEI shows it

A recipe's editor shows a card with roughly what NEI will show. The wording of decorators and conditions is the same as the game's NEI ([Decorators §8](../recipes/DECORATORS.md#8-how-decorators-look-in-nei)).
Chances and durations written as expressions are shown as written, as in NEI. A decorator the editor has no wording for shows only its type.

## Materials

The "Materials" card of a structure counts the blocks needed to build it, by kind. Symbols that stand for the same block are merged. Above 64 the number of stacks is shown too.
For a structure with component tiers (`component` and `tiers`), you can pick "Blueprints stacked". Blocks are chosen as the game's blueprint chooses them: 1 gives the lowest tier, N the Nth lowest. A mapping with several candidates is counted by its first one.

## Templates for new files

"New" next to structures in the list on the left offers an empty 3×3×3 or a sample machine. The samples are the 5 bundled machines (the basic one input and one output, ore-dictionary ingredients, a parent recipe and a catalyst, changing a block in place, and structure IO). A template copies the structure and its first recipes.
The copy is renamed to `My<Name>`, and each `registryName` to `my_<original name>`, so it does not clash with the bundled machine. References in `parent` and to structure IO are renamed with it.

## Keyboard shortcuts

⌨ or `?` shows the list.

| Key | Action |
|---|---|
| Ctrl+S | Save every change (after the diff) |
| Ctrl+Z / Ctrl+Y | Undo and redo (outside text fields) |
| Ctrl+F | Search across files |
| Delete / Backspace | Delete the selected structure, structure IO or recipe (outside text fields) |
| Alt+↑ / Alt+↓ | Layer above or below |
| 1–9 | Pick a palette colour (outside text fields) |

## Icons

Running `/dmb dump icons` in the game writes `icons.png` and `icons.json` with the items' icons to `dump/` ([Registry dump](./REGISTRY_DUMP.md)).
The editor reads both when it opens the folder and shows icons in the item list, the palette swatches, next to ID fields and in the materials table.
Icons are never written automatically, so run it again after changing mods. Items without an icon show their name only. The browser's own completion list cannot show icons.

## Deleting

- Press Delete or Backspace outside a text field to delete the structure, structure IO or recipe selected in the list on the left. Ctrl+Z brings it back.
- To delete a whole file, use the × that appears when you hover over its name in the list. The file is removed from disk when you save, and until then Ctrl+Z brings it back. The diff before saving lists it as "deleted".
- A zip cannot delete files. Delete the files listed in the `DELETE_THESE_FILES.txt` inside the zip by hand.

## Getting started and advanced settings

At the top of a structure or recipe, "Getting started" lists what it still needs in order to run. The card goes away once everything is in place.

- Structure: a name, exactly one controller Q, a block for every symbol in the shape, a symbol that takes the ports, and a recipe for the machine
- Recipe: the machine that runs it (group), inputs, outputs, duration, and the machine's ports

"New" for recipes asks for the machine and a template (empty, process with power, use a fluid, a tool that is not used up, sometimes a bonus).

Settings most machines and recipes do not need are folded under "Advanced settings". For a structure these are colour, tier, facing, speed and power multipliers, batch size and duration evaluation, plus add-ons, variables, redstone outputs and machine conditions. For a recipe they are registryName, priority, parent and abstract, plus conditions, decorators, required tiers and variable assignments.
The fold's title names what is already set, and the browser remembers whether it was open. Jumping there from the search or a load error opens it.
