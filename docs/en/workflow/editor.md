# Machine Editor

`tools/machine-editor/index.html` is a standalone HTML file for editing machine, recipe, and structure pattern JSON files with forms and a 3D preview. It runs directly in your browser without a server.

For full JSON specifications, see [Machine JSON Reference](../structures/format.md), [Structure Pattern Reference](../structures/structure-io.md), and [Recipe JSON Reference](../recipes/format.md).

---

## 1. Opening and Game Sync

### Supported Browsers

- **Chrome / Edge (recommended)**: Click "Open folder" and select `config/diymultiblock` (or its parent `config`) to read and write JSON files directly in place.
- **Firefox**: "Open folder" is read-only. Use "Save changes as zip" to download all modified files in one archive, then extract it into `config/diymultiblock`. Because a zip archive cannot delete files, manually delete any files listed in the included `DELETE_THESE_FILES.txt`.

### Automatic Sync and Conflict Protection

- **Editor → Game**: After you save a file, the game detects the change and reloads automatically (enabled by default; if disabled, run `/dmb reload` in game — see [Commands, Auto-Reload, and Config Management](./commands-and-reload.md#2-automatic-reload)).
- **Game → Editor**: The editor rechecks the open folder every 2 seconds while the tab is visible and when the browser window regains focus. Files changed by the game (such as via `/dmb recipe save` or scans) appear immediately unless you have unsaved edits in them.
- **Conflict protection**: If a file changed on disk after loading and also has unsaved edits in the editor, the editor skips auto-reloading it, notifies you, and blocks saving. Discard your edits or reload the folder before redoing the change.

---

## 2. Non-Obvious Controls and Notes

### Shape Grid, Mappings, and 3D Preview

- **Shape grid**: Left-click paints, `Shift+drag` fills a rectangle, and right-click picks a symbol.
- **Mappings**: Click a symbol's color box to change its display color; right-click to reset it (stored in the browser only, not written to JSON). Drag a block onto the palette to add a new symbol.
- **3D preview**:
  - Left-drag: Orbit / Right-drag, middle-drag, or `Shift+left-drag`: Pan / Wheel: Zoom
  - `Ctrl+wheel`: Cut away one layer at a time from the side nearest the camera (choose "Top", "Side", or "Front" above the view; wheel inversion and per-structure view memory are in the top-right `⚙` settings)
  - Click a block: Paint directly with the active brush symbol / Double-click the background: Reset view and cut

### Creating New Files and Sample Templates

Click "+ New" on the Machines tab to start from an empty 3×3×3 structure or duplicate one of the first-launch example machines. To avoid colliding with bundled examples, duplication renames the machine to `My<Name>` and each `registryName` to `my_<original>`, updating `parent` and structure pattern references to match.

### Editing Notes

- **Direct JSON editing**: Click "Edit" to modify JSON directly; changes apply to the form once the JSON is valid. Pasting a whole-file recipe object (`{"recipes": [...]}`) or a recipe array into "Selected only" automatically switches to whole-file editing.
- **Energy `perTick`**: Because the mod treats omitted `perTick` on energy as per-tick, the editor displays "every tick" when omitted and writes `"perTick": false` when you choose once.
- **Moving recipes between files**: When moving a recipe via "Move to another file…" to a file with a different group, the editor automatically sets `group` on the recipe so it keeps running on the same machine.
- **Biome scatter chart**: In a biome condition, click "Pick by temperature × humidity" to drag a range (in game, temperature drops with altitude, so high elevations read slightly lower than plotted).
- **Temporary NBT memory**: Switching an NBT mode to "ignore" or similar temporarily keeps your entered lines in memory, but they are not saved to JSON and are cleared after saving and reopening.

---

## 3. Registry Autocomplete, Icons, and Load Errors

- **Registry autocomplete**: The editor automatically loads `config/diymultiblock/dump/` written on game launch ([Registry Dump](./registry-dump.md)) for ID completion, unknown-ID warnings, and entity drop tables. The top bar warns when the dump is more than 3 days old.
- **Icons**: Icon atlases are not generated automatically; run `/dmb dump icons` in game (and rerun whenever your mod list changes).
- **Load errors**: For 15 seconds after saving, the editor periodically rereads `dump/load_errors.json` and highlights errors reported by the game's auto-reload at the top and on the affected fields with red borders (the game reports only the first error per object).

---

## 4. Keyboard Shortcuts

Click `⌨` or press `?` to view this list inside the editor.

| Key | Action |
|---|---|
| `Ctrl+S` | Save all changes (with diff review) |
| `Ctrl+Z` / `Ctrl+Y` | Undo / redo (outside text fields; automatically reopens other edited items) |
| `Ctrl+Shift+F` | Search across all files (`Ctrl+F` remains browser search) |
| `Delete` / `Backspace` | Delete the selected machine, structure pattern, or recipe (outside text fields) |
| `F2` | Focus and select the name field of the selected item (outside text fields) |
| `Alt+↑` / `Alt+↓` | Move to the layer above or below |
| `Alt+←` / `Alt+→`, mouse back/forward | Navigate to the previously or next opened item (without leaving the page) |
| `1–9` | Select a palette symbol, left to right, counting `Q`, air, and any (outside text fields) |

---

## 5. Developer Notes

- Templates are synced from `src/main/resources/assets/diymultiblock/defaults`. If you edit those files, run `node tools/machine-editor/sync_templates.js`.
- `index.html` is built from `tools/machine-editor/src`. To modify the editor itself, edit the files in `src`, run `node tools/machine-editor/build.js`, and test with `node tools/machine-editor/test/run.js` (requires Node.js and Chrome).
