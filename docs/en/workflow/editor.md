# Machine Editor

**[Open the Machine Editor](https://chlorine0808.github.io/DIYMultiblock/tools/machine-editor/index.html)**

The Machine Editor edits structure, recipe, and structure IO JSON files with forms and a 3D preview. It runs entirely in your browser, with nothing to install. The mod's jar does not contain it.

To use it offline, open [index.html on GitHub](https://github.com/Chlorine0808/DIYMultiblock/blob/main/tools/machine-editor/index.html), click "Download raw file" at the top right of the file, and open the downloaded file in your browser. The editor is this single file (`tools/machine-editor/index.html` in the repository).

---

## 1. Opening and Folder Integration

### Supported Browsers

- **Chrome / Edge (recommended)**: Click "Open folder" and pick `config/diymultiblock` (or its parent `config`) to read and write JSON files directly in place.
- **Firefox**: "Open folder" is read-only. Use "Save changes as zip" to download all modified files in one zip archive, then extract it into `config/diymultiblock`.

### Automatic Sync with the Game

- **Editor → Game**: After you save a file, the game detects the change and reloads automatically (enabled by default; see [Commands, Auto-Reload, and Config Management](./commands-and-reload.md#2-automatic-reload)). If auto-reload is off, run `/dmb reload` in game.
- **Game → Editor**: The editor rechecks the open folder every 2 seconds while the tab is visible, and when the browser window regains focus. Files created, updated, or deleted by the game (such as via `/dmb recipe save` or scans) appear immediately unless you are currently editing them in the editor.
- **Conflict protection**: If a file changed on disk after you opened it and also has unsaved edits in the editor, the editor skips auto-reloading it, shows the file name, and blocks saving. Discard your edits in the editor or reload the folder before redoing the change.

---

## 2. Layout and Display

### Sidebar Tree and Editor Area

- The tree on the left is split into "Structures", "Recipes", and "Structure IO" tabs, each showing its item count.
- At the top of a structure or recipe editor, a "Getting started" card lists any remaining steps needed before the machine or recipe can run. The card hides automatically once every step is complete.
  - **Structures**: Name, controller `Q` (exactly 1), block assignments for every symbol in the shape, a symbol that accepts input/output ports, and a matching recipe
  - **Recipes**: Target machine (group), inputs, outputs, work (duration), and required ports on the machine
- Less frequently used options are collapsed under "Advanced settings".

### Settings

Click the `⚙` button in the top-right corner to open the settings. They are saved in the browser.

- **Remember 3D view per structure** (default: off): Saves the 3D view separately for each structure.
- **Invert scroll wheel for top / side / front cuts in 3D view** (default: off): Inverts `Ctrl+wheel` separately for the "Top", "Side", and "Front" cuts.
- **Invert scroll wheel for top / side / front cuts when viewing from below / the opposite side** (default: off): Inverts `Ctrl+wheel` only when viewing from below ("Top") or from behind the default view ("Side" and "Front"), with one setting per axis. If the regular wheel inversion for the same axis is also enabled, they cancel out on the opposite side.

### JSON Tab (Syntax Highlighting and Direct Editing)

- Click "Edit" to edit the displayed JSON directly. As soon as the text becomes valid JSON, it applies to the form; if there is a syntax error, the editor shows the line and column number and holds off applying it.
- "Selected only" mode accepts only a `{ … }` object. However, if you paste a whole-file recipe object (`{"recipes": [...]}`) or a recipe array into "Selected only", the editor automatically switches to whole-file editing and loads it.

---

## 3. Editing Structures and Structure IO

### Creating New Files and Sample Templates

Click "+ New" on the Structures tab in the left tree to start from an empty 3×3×3 structure or duplicate one of the first-launch example machines. Each template includes a one-line summary and copies its structure, all recipes, and any structure IO patterns together.

To avoid colliding with the bundled examples, duplication renames the structure to `My<Name>` and each `registryName` to `my_<original>`, updating `parent` and structure IO references to match.

> [!NOTE]
> Templates are synced into the editor from `src/main/resources/assets/diymultiblock/defaults`. If you edit those source files, run `node tools/machine-editor/sync_templates.js`.
>
> `index.html` is built from `tools/machine-editor/src`. To change the editor itself, edit the files in `src`, run `node tools/machine-editor/build.js`, then run the tests with `node tools/machine-editor/test/run.js` (requires Node.js and Chrome).

### Mappings and Port Indexes

- Mappings can be edited as Single, Any of, Tier component, or raw JSON. Every format the game loads can be opened in the form.
- Set a port index (`index`) in the "Port index" field of a mapping or a recipe input/output (except vis input). Leaving it empty targets all ports regardless of index and displays "any".
- Click a mapping symbol's color box to change its display color; right-click to reset it to the default.
- Drag a block onto the palette to create a new symbol for that block.

### Shape Grid and 3D Preview

- **Shape grid**: Left-click paints, `Shift+drag` fills a rectangle, and right-click picks a symbol.
- **Layer actions**: Copy, paste, flip horizontally, and flip front-to-back.
- **Rotation**: "↻ Rotate 90°" rotates all layers 90° clockwise. Works for both structures and structure IO, updating the 3D view as well.
- **3D camera controls**:
  - Left-drag: Orbit around the center of the structure
  - Right-drag / middle-drag / `Shift+left-drag`: Pan
  - Mouse wheel: Zoom toward the cursor
  - `Ctrl+wheel`: Cut away one layer at a time to inspect the interior along the direction picked with "Top", "Side", or "Front" above the 3D view. Layers are cut from the side nearest the camera, so orbiting to the opposite side swaps which end is cut (when seen from below, "Top" hides the bottom layers first). All layers except the cut layer are drawn darker, and changing the direction resets the hidden layer count to 0.
  - Double-click the background (where there is no block): Reset rotation, zoom, pan, and layer slicing (the cut direction returns to "Top")
- **Remembered views**: By default, opening another structure resets the view. With "Remember 3D view per structure" enabled in the settings, the browser saves the view (rotation, zoom, pan, and cut) per structure name, restoring it when you return to that structure or reopen the editor. Renaming a structure carries the saved view over to the new name.
- **Direct 3D painting**: Click a block in the 3D view to paint it with the active brush symbol and select its layer.

### Repeating Layers (`repeat`) and Sets

When you select a layer in a structure, "Repeat (layers)" `min` and `max` fields appear below the layer name (see [Structure JSON Reference](../structures/format.md#9-repeating-layers-repeat) for full rules).

- Entering values sets `repeat` on that layer and shows `×min–max` in the layer list.
- Entering a name in a layer's "Set" field groups neighboring layers with the same set name into one repeating unit. Configure the count in "Set repeat (layers)" on the first layer of the set; subsequent layers in the set hide their repeat fields. The layer list marks set members with `⊂setName`.
- On save, set layers are written back as nested `{ "name", "repeat", "layers": [...] }` objects; on load, they are flattened into the layer list.
- The Checks card reports the same load errors and warnings as the game.
- By default, the 3D preview draws `min` layers. Use "Layers shown in 3D" for each repeat to preview any count between `min` and `max`. Painting any copy of a repeating layer edits the underlying single layer.

### Side Structures (`tierStructures`) and Overlay Preview

- Configure `tierStructures` by setting the side structure name, tier, component, mode, and spots (`offsets`). Each spot is one row with `right`, `up`, and `back` coordinates relative to facing the controller.
- Use "Anchor symbol" to choose which symbol of the side structure sits on the spot. When unset, the editor shows the cell the game uses as `(Q)` or `(corner)`.
- Clicking "+ Spot" adds a new spot mirrored left-to-right from the previous row (keeping up, back, and anchor symbol). Hovering over a row highlights that spot in red in the 3D view.
- For structures with `tierStructures`, "Show side structures" appears below the 3D view to overlay the side structures onto the main machine (drawn with an orange outline; overlapping cells are omitted and non-clickable).
- Click the "Spots" heading below it to collapse or expand the spot list. The collapsed state is saved per structure name.

### Materials Table

The "Materials" table on the structure editor totals every block needed to build the structure.

- For structures with tier components, adjust "Component tier" to count every component at its Nth lowest tier (a component with fewer tiers uses its highest). An in-game blueprint picks a tier per component; this field applies the same position to all of them. Candidate-list mappings count their first candidate.
- For structures with repeating layers, counts use "Layers shown in 3D" and recalculate immediately when you change it.

### Editing Structure IO

Open structure IO patterns from the "Structure IO" tab in the left tree. Define shapes by painting layers or generating a sphere, and use weights for randomized placement. In layer mode, the anchor (`anchor`, defaulting to `Q`) appears at the top of the palette labeled "anchor", and its cell on the shape grid is outlined in gold.

A structure IO's Basics section shows jump buttons to every machine and recipe that references it, and recipe structure IO inputs/outputs also link directly to the pattern.

---

## 4. Editing Recipes

### Creating Recipes, Managing Groups, and Moving Between Files

- Clicking "+ New" under Recipes lets you choose a target machine and a template.
- The "Group" dropdown lists every structure's `recipeGroup` and every group found in recipe files. Choose "+ New group…" at the bottom to create a new group.
  - Changing a recipe's "Group" updates only that recipe's `group`. Selecting the same value as the file header's `group` removes the per-recipe `group` key.
  - Change the whole file's group in "File group" (shown only for `{"recipes": [...]}` files).
  - A badge beside the Group field shows "default (file group)" when inherited, or "this recipe only" when overridden.
- Structures without `recipeGroup` and recipes without a group belong to `"default"`, matching the game.
- Use "Move to another file…" at the bottom of a recipe to move it to another existing file or a new file. If the destination file has a different group, the editor automatically sets `group` on the recipe so it keeps running on the same machine.

### Inputs, Outputs, Conditions, and NBT

- **Inputs and outputs**: Add any supported resource type.
  - Block and structure IO fields are labeled "Target (symbol)" / "Needed" for inputs and "Place at (symbol)" / "Count" for outputs. Hover over any label for a tooltip.
  - Every type supports `perTick`. Outputs default to "once at completion" (amounts decided at start). Because the mod treats omitted `perTick` on energy as per-tick, the editor displays "every tick" when omitted and writes `"perTick": false` when you choose once.
- **Conditions (`conditions`)**: Nest `and`, `or`, `not`, `xor`, `nand`, and `nor` groups freely.
  - Each condition row has a "Description" box for a custom display text (`description`). Leave it empty to fall back to the generated text. Text starting with `@` is read as a lang key; start with `@@` for a literal leading `@` (format: [Conditions](../recipes/conditions.md#custom-descriptions-description)). The recipe preview shows the text as typed.
  - Selecting a biome condition shows a "Pick by temperature × humidity" button. It plots biomes from the registry on a temperature (horizontal) × humidity (vertical) scatter chart; drag a box to fill in `minTemp`, `maxTemp`, `minHumid`, and `maxHumid` (in game, temperature drops with altitude, so high elevations read slightly lower than plotted).
- **Block NBT**:
  - An input's NBT field offers "ignore", "no NBT only", "key exists", "key does not exist", and "conditions only". "Key exists" and "key does not exist" take a key name, write a `has_nbt('key')` / `!has_nbt('key')` line, and open a list below for conditions such as `nbt('energy') >= 1000` and assignments. "Conditions only" accepts or rejects blocks based solely on the lines in the list below. Switching from "key exists" or "key does not exist" to "conditions only" removes the key box and keeps the `has_nbt` line as a plain condition. Both write the same JSON and the game behaves the same, so an input with a `has_nbt` line appears as "key exists" or "key does not exist" again when the file is reopened.
  - Switching to "ignore" or "no NBT only" temporarily hides the entered lines. The editor remembers them, and switching back to "key exists", "key does not exist", or "conditions only" restores them. An output's "do not write" and "write" work the same way. The remembered lines are not in the JSON, so they are gone after you save and reopen. The × button also clears the remembered lines.
  - The NBT fields of an input or output sit in one dashed frame inside its card. A warning about an input or output appears right below its row as well as in the problem list at the top, and a button such as "add `nbt('energy') >= 1000` just above" works from either place. The NBT example buttons open when you press "Examples". "Clear NBT" removes everything in the frame, "Delete list" removes that `nbtList` only, and the × beside a condition or assignment removes that line only.
  - A `-=` line such as `nbt('energy') -= 1000` on a block or item input gets a warning in the problems list when no matching lower bound (such as `nbt('energy') >= 1000`) exists. It also appears when a numeric lower bound is smaller than the amount subtracted. The warning's button inserts `nbt('energy') >= 1000` right above the `-=` line.
  - When an item input's `nbt` has only assignments (other than an `exact` match or `nbtList`), a warning notes that items without NBT are also accepted.
  - Choosing "write" in an output's NBT field opens the assignments written to the placed block.
  - Both can add list operations with "+ nbtList" (see [Recipe JSON Reference](../recipes/format.md#checking-block-nbt)).
- **Item input NBT**:
  - The NBT field offers "ignore", "exact", "no NBT only", and "conditions only". "Conditions only" accepts or rejects items based solely on the lines in the list below, such as `nbt('uses') < 3` and `!has_nbt('owner')` (see [Recipe JSON Reference](../recipes/format.md#checking-item-nbt)).
  - Switching to "ignore" or "no NBT only" temporarily hides the entered lines. As with blocks, the editor remembers them, and switching back to "conditions only" or "exact" restores them.
- **NBT assignments and `nbtList`**:
  - Below the NBT assignment field, clickable examples insert lines for display name, repair cost, unbreakable, and leather armor color.
  - Output `nbtList` entries take a list path and one element operation per line. Click the example paths (`ench`, `StoredEnchantments`, `CustomPotionEffects`, `Items`) or operation examples to insert them.
  - Click "+ nbtList" to add cards when editing multiple lists on one item (each new card picks the first unused example path; 1 card saves as an object and 2 or more save as an array; see [Recipe JSON Reference](../recipes/format.md#working-with-multiple-lists)). Additions from the "Items" tab go to the last selected card.
  - Drag or click enchantments and potion effects from the right-hand "Items" tab to add them to `nbtList` operations.
  - `Duration` is in ticks. Adding to an empty list automatically sets the list path to `ench` or `CustomPotionEffects`.
  - `CustomPotionEffects` works only on potions.

### `forEach` Expansion Preview

Under "Advanced settings" → "One recipe per material (forEach)", write variables and `overrides` as JSON and `except` as a comma-separated list.

- Below the fields, the editor lists the expanded recipes with the exact names and overridden keys the game generates.
- List variables expand immediately. Ore Dictionary patterns expand immediately once the registry is loaded.
- Children of an `abstract` recipe with `forEach` preview the expansion under the child's own name. Global checks do not flag Ore Dictionary names or item IDs built from `{m}` as unknown (see [Recipe JSON Reference](../recipes/format.md#expanding-recipes-per-material-foreach)).

### Expression Trial

Selecting any expression field opens the "Try it" panel directly underneath it.

- Enter values for the variables referenced by the expression to see the result immediately.
- Random functions (such as `random()`) use the fixed value you enter (default `0.5`).
- For amount and duration fields, the panel also shows the exact value the game uses. Assignment expressions show the updated variable value.

### NEI Preview and Icons

The recipe editor displays an approximate NEI preview card.

- Decorator and condition text follows in-game NEI ([Decorators](../recipes/decorators.md#6-how-decorators-appear-in-nei)), except that weather, dimension, block, and biome conditions show a short form such as `weather RAIN`. Chances and durations written as expressions display as written (in game, NEI evaluates them for the selected tier). Decorators without dedicated preview formatting show their type name only.
- The "Icon" field in a structure's Basics section sets `icon`, the item NEI displays for the machine. It autocompletes like other item fields; clearing it removes `icon` and falls back to the blueprint.

---

## 5. Autocomplete, Validation, and Search

### Registry Autocomplete and the "Items" Tab

On every launch, the game writes its registries to `config/diymultiblock/dump/` ([Registry Dump](./registry-dump.md)). Opening a folder loads `dump/` automatically and enables:

- Autocomplete suggestions in input and output fields.
- A preview of registered items beside Ore Dictionary fields.
- Warnings on IDs not found in the registry. The top bar displays when the dump was generated, and turns into a warning once it is more than 3 days old.
- Searching all categories by ID or display name in the right-hand "Items" tab. Drag entries into fields or the palette, or click to insert into the last selected ID field.
- In one-item-per-line fields (such as candidates, tiers, or weights), clicking inserts a new line after the cursor.
- Clicking a biome or dimension copies its name/ID.
- Hovering over an entity shows its drop table (`drops.json`).
- Under Ore Dictionary, registered items appear beneath each ore name; clicking the ore name inserts the ore name, and clicking an item inserts the item ID.

### Icons

Run `/dmb dump icons` in game to generate `dump/icons.png` and `dump/icons.json` so the editor displays icons. Icons are not generated automatically, so rerun the command whenever your mod list changes.

### Global Checks and Load Errors

The top of the editor area lists issues found across all files. Click any entry to jump to that structure or recipe. Single-item checks for the current selection appear in the "Checks" card below.

- Inputs or outputs missing from the registry
- Structures missing controller `Q`
- Structures whose recipe groups have no recipes, and recipe groups with no matching structure
- Structures missing ports required by their recipes
- Structure IO patterns not used by any recipe

For 15 seconds after saving, the editor periodically rereads `dump/load_errors.json` and displays any load errors reported by the game's auto-reload under "Checks across all files" as "Load error" entries (see [Registry Dump](./registry-dump.md#5-load-errors)).

- Structures and recipes with errors show red borders on the affected card or row (such as `inputs[2]`) and a red `!` on their tree item and tab.
- The game reports only the first error per object.

### Global Search

Use the right-hand "Find" tab (`Ctrl+Shift+F`) to search every field across all files. Search matches IDs, variable names, expression fragments, `variables` keys, and file names (partial match). Check "Whole field" to match only entire field values, and click any hit to jump straight to that field.

---

## 6. Saving, Deleting, and Shortcuts

### Saving and Diff Review

- Before writing files, the editor shows a per-file diff. Badges mark new files, format-only changes, and files containing recipes moved from `captured/`.
- Diffs compare semantic content only. Unchanged content is labeled "no change (edited back)" or "same content (only reformatted)". Files whose indentation or line breaks differ from disk carry the "also reformatted" badge. "Save changes as zip" shows the same review.
- Use `↶` / `↷` or `Ctrl+Z` / `Ctrl+Y` (outside text fields) to undo and redo. Edits within 0.6 seconds group into a single step, and undoing an edit on another structure or recipe automatically opens it.

### Deleting and Discarding Changes

- Delete the selected structure, structure IO, or recipe by pressing `Delete` / `Backspace` outside text fields or clicking "Delete" at the bottom of the editor.
- To delete an entire file, hover over its name in the left tree and click `×`. It is not removed from disk until you save, and `Ctrl+Z` restores it. When using "Save changes as zip" (such as in Firefox), a zip cannot delete files; manually delete the files listed in the included `DELETE_THESE_FILES.txt`.
- Files with unsaved edits display `↺` beside their name; click it to discard changes and revert to disk. `Ctrl+Z` restores the discarded edits.

### Keyboard Shortcuts

Click the `⌨` button or press `?` to open the shortcut list.

| Key | Action |
|---|---|
| `Ctrl+S` | Save all changes (with diff review) |
| `Ctrl+Z` / `Ctrl+Y` | Undo / redo (outside text fields) |
| `Ctrl+Shift+F` | Search across all files (`Ctrl+F` remains browser search) |
| `Delete` / `Backspace` | Delete the selected structure, structure IO, or recipe (outside text fields) |
| `F2` | Focus and select the name field of the selected structure, structure IO, or recipe (outside text fields) |
| `Alt+↑` / `Alt+↓` | Move to the layer above or below |
| `Alt+←` / `Alt+→`, mouse back/forward | Navigate to the previously or next opened structure, structure IO, or recipe (without leaving the page) |
| `1–9` | Select a palette symbol, left to right, counting `Q`, air, and any (outside text fields) |
