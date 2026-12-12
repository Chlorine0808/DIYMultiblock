# Machine editor

`tools/machine-editor/index.html` is a single HTML page for editing structure and recipe JSON through forms.
It needs no server; open it in a browser.

## Opening it

- In Chrome or Edge, press "Open folder" and pick `config/diymultiblock` (or the `config` folder above it). The editor reads and writes it directly.
- In Firefox, "Open folder" only reads. "Changes as zip" packs the changed files into one zip to unpack over `config/diymultiblock`. Firefox cannot remember the folder, so "Open last folder" is not shown. The header shows a "Chrome or Edge recommended" badge.
- Rereading a folder or a sample while there are unsaved changes asks first.
- After saving, the game reloads by itself a moment later (auto-reload, on by default; see [Reloading](../structures/JSON_FORMAT.md#automatic-reload)). If you turned it off, run `/dmb reload`.
- The files and fields that failed to load are written to `dump/load_errors.json` after every reload (see [Registry dump](./REGISTRY_DUMP.md#load-errors)).

## Display

- The language menu at the top right switches between Japanese and English, including the dictionary and the "How do I" tab.
- The dictionary group "One recipe per material (forEach)" and the "One recipe per material" entries under "How do I" explain how to write a recipe's `forEach` (variables, ore dictionary patterns, `except`, `overrides`, an `abstract` parent). It is written under Advanced settings > "One recipe per material (forEach)". Clicking an entry of the dictionary group copies its example; it does not go into an expression field.
- ◐ switches between the light and dark themes.
- The JSON tab on the right colours brackets in three colours by depth and draws a vertical line for each indent step. Keys, strings, and numbers and booleans have their own colours too. What gets copied stays the same.
- "Edit" on the JSON tab rewrites the shown JSON in place. It reaches the form as soon as it is valid JSON. Invalid JSON is not applied, and the line and column of the mistake are shown. "Selected only" takes an object in `{ … }` and nothing else. A pasted JSON is applied at once. In a recipe file, pasting the whole-file form (`{"recipes": [...]}`) or an array of recipes into "Selected only" switches to editing the whole file.
- Both choices are remembered by the browser. The first time, the editor follows the browser language and the system colour scheme.

## Completion and checks from the registry

Every time the game starts it writes its registries to `config/diymultiblock/dump/` (see [Registry dump](./REGISTRY_DUMP.md)).
When a folder is opened, the editor also reads `dump/` and uses it to:

- suggest IDs in item and block fields, matching both the ID and the display name, and show the display name of the ID typed (↑↓ picks a suggestion, Enter puts it in; the list ignores keys while an IME is composing);
- show the same suggestions in fluid, gas, aspect and ore dictionary fields, and the browser's completion in biome and dimension fields;
- treat untranslated display names (such as `tile.null.name`) as missing and show a name made from the ID;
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
- Structures without a port for an input or output kind their recipes use. Outside blocks mapped to a symbol in `externalPorts` (tanks, mana pools and the like) count as ports. The game finds out what an outside block handles from its tile entity at run time, so the editor guesses: well-known blocks (chests, ThermalExpansion tanks and cells, EnderIO tanks and capacitor banks, the Botania mana pool, the Mekanism gas tank, Thaumcraft jars and others) count for the kinds they handle, another mod's block counts for anything but vis, and other vanilla blocks do not count. A symbol in `inputOnly` or `outputOnly` counts only in that direction
- Structure IO patterns no recipe uses

Checks for the selected structure or recipe alone are listed below it under "Checks".

## Remembering the folder and saving

- The browser remembers the folder you opened. Next time a "Reopen" button appears. When you press it, the browser asks again for permission to read and write.
- Before saving, the editor shows a diff for each file. New files, files that only get reformatted and files with recipes moved from a capture are marked. The diff counts only changes in content. A file with the same content is marked "no change" or "same content (only reformatted)". A file laid out differently on disk (indents, line breaks) is marked "also reformatted". "Changes as zip" shows the same diff.
- The editor looks at the open folder every 2 seconds and when the browser comes back to the front. A file the game wrote with a capture or `/dmb recipe save`, a new file and a removed file show up at once, unless the file has edits in the editor.
- A file that changed on disk while it also has edits in the editor is not read again. The editor names it, and saving refuses it, since overwriting would drop the change on disk (a comment added by hand, a recipe a capture appended). Discard the edits or read the folder again, then redo the edit.
- ↶ and ↷, or Ctrl+Z and Ctrl+Y outside a text field, undo and redo. Edits made less than 0.6 seconds apart undo as one step. Inside a text field the browser's own undo applies. When the step undone or redone changes another structure or recipe, that one opens.

## Load error marks

For 15 seconds after a save, the editor rereads `dump/load_errors.json`. Errors written by the game's auto-reload appear in the overall check list as "Load error".
If the structure or recipe you have open has an error, its card gets a red outline. When the error names a row, as in `inputs[2]`, the outline goes on that row.
The list on the left puts a red ! before each item with an error and on the tab of its kind. Messages use a monospace font, so the `^` under a bad expression lines up.
The game reports only the first error of an object, in English, and skips the whole object. When the editor finds its own red checks for that object, it shows them in the chosen language instead of the game's message. The game's message appears only when the editor finds no error of its own.

## Fields the form can write

- Besides the "+ Item", "+ Fluid" and "+ Energy" buttons, the "+ Other type…" list adds an ore dictionary entry, gas, mana, essentia, vis, block in the structure or structure IO (and energy among outputs). Block and structure IO fields are named differently for inputs ("Look in", "Needed") and outputs ("Place in", "Count"), and hovering a field explains it. Every kind offers the perTick choice; an output's default is "once at completion" (its amount is settled at the start). Energy is the exception: the Mod reads a missing `perTick` as every tick, so the editor shows it as "every tick" and writes `"perTick": false` when "once" is chosen.
- Conditions (`conditions`) can nest and, or, not, xor, nand and nor.
- An output's `nbtList` is written as the list's path and one operation per line. The examples next to the path (`ench`, `StoredEnchantments`, `CustomPotionEffects`, `Items`) put that path in when pressed. The examples under the operations (a condition, raising by 1, removing, a potion, a slot count) add that operation as a line when pressed.
- To work on two or more lists in one item, add cards one at a time with "+ nbtList" (requiring `StoredEnchantments` on an enchanted book while rewriting `ench`, for example). A new card takes the first example path no card uses yet. Each card's × removes only that card. One card is saved as an object and two or more as an array (see "Several lists" in [JSON_FORMAT](../recipes/JSON_FORMAT.md)). The Items panel adds to the operations of the card selected last.
- Enchantments and potion effects (the 23 vanilla ones without `potions.json`) in the Items panel add a line when dragged onto the `nbtList` operations, or clicked after selecting that field. An enchantment becomes `id=16, lvl=1` and a potion `Id=1, Amplifier=0, Duration=3600`. Duration is in ticks: 1 for instant health, instant damage and saturation, and otherwise the length of the vanilla potion (mostly 3600, 3 minutes; 1800 for slowness and weakness, 900 for regeneration and poison). `CustomPotionEffects` means something only on a potion, as the note under the field says. Into an empty list, the path also changes to the one for that kind (`ench` or `CustomPotionEffects`). Under the operations, the names of the enchantments and effects their numbers stand for are shown, and for a potion effect its Duration in seconds as well (20 ticks a second, to one decimal place).
- Under the NBT assignments are examples for the name, repair cost, unbreakable and leather colour. Pressing one adds a line.
- A structure's `tierStructures` (tier from add-on structures) is written as name, tier, component, counting mode and spots (`offsets`). Each spot is one row with right, up and back: counted from the controller as seen standing in front of it. "Symbol on the spot" picks the side structure's symbol that stands there (`anchor`) from the symbols it draws; left empty it shows "(Q)" or "(corner)", the cell the game uses then. An old `[x, y, z]` anchor is flagged in the row and in the checks, with a button to remove it. "+ Spot" adds one mirrored left to right from the last (same up, back and symbol), × removes it, and with no spots the game reads one spot at the controller. Pointing at a row lights that spot red in the 3D view. A side structure that `tierStructures` names needs no Q and gets no recipe checks.
- On a structure with `tierStructures`, a "Side structures shown" row under the 3D view lays the side structures over it, as solid as the structure and outlined in orange. A side block where the structure already has a block is left out, and clicking a side block selects nothing. Its number is the tier of each component (the count with `mode: "count"`), chosen as the slider on the NEI structure page does: a tier component stands the highest-tier side structure up to the number at all its offsets, and a count component fills that many offsets from the top. It starts at the highest value; 0 hides them.
- Side structures stand where the game checks them: the min form of the side structure, with its anchor cell on the spot. Its `Q`, which only marks the anchor, is not drawn. Below that, the offsets are listed with the symbol on the spot, and those drawn in the view carry a ●. A name with no structure says so in the list.
- A mapping is written as one block, candidates, tiers or JSON. Every form the game reads (a string, `{ "block" }` or `{ "id" }`, an array, `{ "blocks" }`, `{ "component", "tiers" }`) opens in the form. Switching forms keeps the IDs, the tier numbers and `index`. Switching candidates to one block leaves only the first ID in the JSON, but while the page stays open, switching back to "Any of" brings the rest back.
- The port index (`index`) goes in the "Port index" field of a mapping and of a recipe input or output (all but vis input). Left empty, any port is used whatever its number, and the field shows "any". Giving an index to a string or array mapping turns it into `{ "block" }` or `{ "blocks" }`.
- The list on the left has tabs for structures, recipes and structure IO, each with a count. Opening an object of another kind from the search or a check list switches to its tab.
- The group of a recipe is picked from the groups in the structures' `recipeGroup` and in the recipe files. Each choice also names the machines of that group. For a new group, pick "+ New group…" at the end and type its name.
- A file may give a `group` on each recipe. A bare array of recipes, with no `group` at the top, and a file of one recipe object are saved back in the same form. The group picked in a recipe's "Group" box is written on that recipe, so only that recipe changes. Picking the file's own `group` removes the recipe's. The group of the whole file is changed in the "File group" box above it, which shows only for files that can hold a `group` at the top (the `{"recipes": [...]}` form). A machine's buttons to its recipes count each recipe by the group it runs under: its own, else the file's, else `"default"`. Beside the group, a recipe without its own `group` shows "default (<the file's group>)" in grey, and one with its own shows a "this recipe only" tag.
- A structure IO input or output of a recipe has a button that opens the structure IO. The basics of a structure IO show buttons for the machines and recipes that use it.
- "Move to another file…" under a recipe moves it to another recipe file or a new one. It still runs on the same machine: where the target file names another group, the recipe gets its own `group`.
- The basics of a recipe show a button for each machine that runs it, which opens that structure. The basics of a structure show a button for each recipe file of its groups, which opens the first recipe there. As in the game, a structure without `recipeGroup` and a recipe with no group anywhere are in the group `"default"`.
- Structure IO (patterns) open from the "Structure IO" tab in the list on the left. Draw the shape in layers or make it a sphere. Write random mappings as weights. In a shape drawn in layers, the anchor (`anchor`, or `Q` when unset) comes first in the palette as "anchor", and its cells in the shape table have a gold frame.
- "One recipe per material (forEach)" holds a recipe's `forEach` variables and `overrides` as JSON and `except` as a comma-separated list. Below them it lists the recipes the game will make, named as the game names them, with the keys each one overrides. A list expands here. An ore dictionary pattern expands here when the registry is loaded, and a combination whose `ore` name the registry lacks is shown in grey as not made. Without the registry the pattern stays one row marked as expanded in game. A child of an `abstract` recipe with `forEach` shows the list under its own name. The checks across all files do not report an ore name or item ID built from `{m}` as unknown ([forEach](../recipes/JSON_FORMAT.md#11-one-recipe-per-material-foreach))

## Trying an expression

When you select an expression field, "Try it" appears just under that field. Enter a value for each variable the expression uses and the result shows at once. Selecting another expression field moves it there, and × closes it. An expression with no variables shows no trial.
Random numbers (`random()` and the like) use the value you enter, 0.5 at first. For amount and time fields the value the game uses, such as a whole number of at least 0, is shown as well.
For an assignment, it shows the variable's value after the assignment.

## Item list and shape editing

- The "Items" tab on the right searches the registry's items, blocks, fluids, gases, aspects, ore dictionary names, entities, enchantments and potion effects by ID and display name, along with biomes and dimensions. Drag one into a field or the palette. Click one to put it in the last field you selected. A list of one ID per line, such as candidates, tiers or weights, takes it as a new line after the caret's line; a tier list numbers it one above its highest tier. Biomes and dimensions go in condition fields, so a click copies them.
- "blocks" lists only the registry's blocks and "items" only the items that are not blocks. "everything" lists both. Before there is a registry dump, the few IDs the editor carries are shown.
- Under "ore dictionary", each name lists the items it holds beneath it. Search finds a name by itself or by the ID or display name of an item in it. Clicking the name puts in the name; clicking an item puts in its ID.
- The kind follows the last field you selected (blocks for a mapping, everything for an item field, fluids for a fluid field). Hovering an entity shows its drops (`drops.json`).
- Clicking a mapping symbol's box picks that symbol's colour. Colours are kept per structure in the browser, never in the JSON. Right click resets one.
- Dragging a block onto the palette adds a symbol for it. The swatches show display names.
- In the shape table, left click paints and right click picks a colour. Hold Shift and drag to fill a rectangle.
- You can copy and paste a layer and flip it across or back to front. With "all layers" ticked, a flip applies to every layer.
- "↻ Turn 90°" turns the shape a quarter clockwise, seen from above. It always turns every layer. It works on structures and structure IO alike, and the 3D view follows.
- Dragging the 3D view with the left button turns it freely around the structure's centre. Sideways turns it, up and down tilts it (from straight above to a little below the horizon). A right drag, a middle drag or Shift + left drag moves the picture, and the wheel zooms around the cursor.
- Clicking a block in the 3D view paints that position with the current colour and selects its layer. Letting go after a drag paints nothing.
- "Reset view", or a double-click on an empty spot, brings back the starting angle, zoom and position. The angle and zoom stay when the picture is redrawn after an edit to the shape or the JSON; opening another structure starts from the beginning.
- Ctrl + wheel hides layers from the top to show a cut through the structure. The number of hidden layers shows at the top left; "Reset view" shows every layer again.
- Faces against a neighbouring block and faces turned away are not drawn. A face's shade comes from the way it faces (bright on top, dark underneath). While dragging, the symbol letters are left out, and on a big structure (4000 or more blocks seen from outside) the outlines too; letting go draws them all.
- Rows of inputs and outputs, conditions, decorators, periodic, redstone outputs and add-on structures, and recipes in the list on the left, can be reordered by dragging the ⠿ at their left.

## Search across files

The "Find" tab on the right (Ctrl+Shift+F) searches every field of every file. You can search for an ID, a variable name or part of an expression. Keys such as the variable names in `variables` are searched too. A file name (for example `check_e1_no_group.json`, or part of it) finds the file, and clicking the hit opens its first object.
With "Whole field" ticked, only fields whose whole content matches are listed. Clicking a result opens that structure or recipe and moves to the field.

## Biome scatter

When a condition is set to "Biome", "Pick by temperature × humidity" appears next to the name and tag fields. It plots the registry's biomes by temperature (across) and humidity (up).
Drag a box to put its range into `minTemp`, `maxTemp`, `minHumid` and `maxHumid`. The names of the biomes in the range appear under the plot.
The temperature the game checks drops with height, so for a machine placed high up it is a little lower than the plot shows.

## How NEI shows it

A recipe's editor shows a card with roughly what NEI will show. The wording of decorators and conditions is the same as the game's NEI ([Decorators §8](../recipes/DECORATORS.md#8-how-decorators-look-in-nei)).
Chances and durations written as expressions are shown as written; NEI works them out at a tier picked beside the name. A decorator the editor has no wording for shows only its type.
The "Icon" box in the basics of a structure sets `icon`, the item NEI shows for the machine ([Structure JSON format](../structures/JSON_FORMAT.md)). It suggests items as other item fields do. Emptying it removes `icon`, and NEI falls back to the blueprint.

## Materials

The "Materials" card of a structure counts the blocks needed to build it, by kind. Symbols that stand for the same block are merged. Above 64 the number of stacks is shown too.
For a structure with component tiers (`component` and `tiers`), you can pick "Blueprints stacked". Blocks are chosen as the game's blueprint chooses them: 1 gives the lowest tier, N the Nth lowest. A mapping with several candidates is counted by its first one.

## Templates for new files

"New" next to structures in the list on the left offers an empty 3×3×3 or a sample machine. The samples are the example machines the game writes into a new config: the eight machines from the Pressurized Crusher to the Dye Mixer, each with a line on what it shows. A sample copies the structure, all its recipes and its structure IO, as the game writes them, but without the `"_comment"` that explains the example.
The copy is renamed to `My<Name>`, and each `registryName` to `my_<original name>`, so it does not clash with the bundled machine. References in `parent` and to structure IO are renamed with it.
The samples are copied into the editor from `src/main/resources/assets/diymultiblock/defaults`. After changing those files, run `node tools/machine-editor/sync_templates.js`; the editor tests fail while the two differ.

## Keyboard shortcuts

⌨ or `?` shows the list.

| Key | Action |
|---|---|
| Ctrl+S | Save every change (after the diff) |
| Ctrl+Z / Ctrl+Y | Undo and redo (outside text fields) |
| Ctrl+Shift+F | Search across files (Ctrl+F stays the browser's find) |
| Delete / Backspace | Delete the selected structure, structure IO or recipe (outside text fields) |
| F2 | Move to the name field of the open structure, structure IO or recipe and select the name (outside text fields) |
| Alt+↑ / Alt+↓ | Layer above or below |
| Alt+← / Alt+→, the mouse's back and forward | The structure, structure IO or recipe open before or after (stays on the page) |
| 1–9 | Pick the mapping symbol to paint, in palette order (outside text fields) |

## Icons

Running `/dmb dump icons` in the game writes `icons.png` and `icons.json` with the icons of items, fluids, gases and aspects to `dump/` ([Registry dump](./REGISTRY_DUMP.md)).
The editor reads both when it opens the folder and shows icons in the item list, the palette swatches, next to ID fields and in the materials table.
Icons are never written automatically, so run it again after changing mods. Items without an icon show their name only. Suggestions in ID fields show icons too.
Hovering an icon shows it enlarged with its display name and ID.

## Deleting

- Press Delete or Backspace outside a text field, or the Delete button at the bottom of the editor (it asks first), to delete the structure, structure IO or recipe selected in the list on the left. Ctrl+Z brings it back.
- To delete a whole file, use the × that appears when you hover over its name in the list. The file is removed from disk when you save, and until then Ctrl+Z brings it back. The diff before saving lists it as "deleted".
- A zip cannot delete files. Delete the files listed in the `DELETE_THESE_FILES.txt` inside the zip by hand.
- A file with unsaved changes shows ↺ next to its name. Pressing it throws away that file's changes and goes back to the file on disk. A new file that was never saved is taken out. Ctrl+Z brings either back.

## Getting started and advanced settings

At the top of a structure or recipe, "Getting started" lists what it still needs in order to run. The card goes away once everything is in place.

- Structure: a name, exactly one controller Q, a block for every symbol in the shape, a symbol that takes the ports, and a recipe for the machine
- Recipe: the machine that runs it (group), inputs, outputs, duration, and the machine's ports

"New" for recipes asks for the machine and a template (empty, process with power, use a fluid, a tool that is not used up, sometimes a bonus).

Settings most machines and recipes do not need are folded under "Advanced settings". For a structure these are colour, tier, facing, speed and power multipliers, batch size and duration evaluation, plus add-ons, variables, redstone outputs and machine conditions. For a recipe they are registryName, priority, parent and abstract, plus conditions, decorators, required tiers and variable assignments.
The fold's title names what is already set, and the browser remembers whether it was open. Jumping there from the search or a load error opens it.

## Repeating layers

Select a layer in the structure's shape editor and a "Repeat (times)" min and max appear under the
layer name. Filling them gives the layer `repeat`, and the layer list shows ×min-max. Clearing both
removes `repeat`. See [§10 of the structure JSON](../structures/JSON_FORMAT.md#10-repeating-layers-repeat)
for how it works.

- Any number of layers may repeat. Write a name in a layer's "Set" box and neighbouring layers with
  that set name repeat together as one set. The set's count is the "Set repeat (times)" of its first
  layer; later layers of the set show no repeat boxes. The layer list shows ⊂ and the set name.
- Saving writes a set back as `{ "name", "repeat", "layers": [...] }`; loading opens it into layers.
- The check panel shows the same load errors as the game: a repeating layer or set that holds Q, a
  range outside 0 <= min <= max with 1 <= max, two repeats with one name, a set without repeat, a
  layer in a set repeating on its own, and a set inside a set. max has no upper bound. A range
  outside this also shows why under the repeat boxes.
- It also shows the game's warnings: more than 1024 count combinations, and two combinations that
  make the same shape. When the game writes the same note in English, the checks list shows only the
  editor's line in the editor language.
- The 3D view draws the min form. With repeats, a "Times shown in 3D" box per repeat changes the
  count within min to max. Painting any copy of a repeated layer in 3D changes the one layer it came from. With "Highlight the selected layer" on, only the blocks of the highlighted layer can be painted.
- The material list counts each repeat as many times as "Times shown in 3D" (min by default, the shape the blueprint builds), so it gives what a longer build needs. It counts again as soon as the number in a box changes.
