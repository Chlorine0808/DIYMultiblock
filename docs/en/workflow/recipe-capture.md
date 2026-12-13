# Recipe Capture

Recipe Capture generates recipe JSON from the items, fluids, mana, gases, essentia, and vis sitting in the ports of a formed machine. Instead of typing IDs by hand, place ingredients and outputs in the ports, run a command, adjust the draft in chat, and save it directly.

---

## 1. Basic Workflow

1. Build the machine and make sure the **structure is formed**.
2. Place ingredients in the input ports and outputs in the output ports (fluids, gases, mana, essentia, and vis are supported).
3. Look at the controller (within 5 blocks) and run `/dmb recipe capture [duration] [energy] [group]`.
4. Run `/dmb recipe show` to inspect the draft, adjust amounts, duration, or energy, and remove unwanted entries. To add more entries, put them in the ports and capture again.
5. Run `/dmb recipe save` to append the recipe to its file and reload recipes.

Capturing only reads the ports; **their contents are not consumed**.

---

## 2. Command Reference

All commands are subcommands of `/diymultiblock recipe` (`/dmb recipe`) and require permission level 2.

| Command | Description |
|---|---|
| `capture [duration] [energy] [group]` | Reads the ports of the controller you are looking at and creates a draft. `duration` is in ticks (default 100); `energy` is RF per tick (default 0 = none). If `group` is omitted, uses the controller's recipe group (to specify `group`, you must also specify `energy`; pass `0` for none) |
| `show` | Displays the current draft with clickable edit buttons for each entry |
| `amount <number> <amount>` | Changes the amount of entry `<number>` (count for items, mB for fluids and gases) |
| `remove <number>` | Removes entry `<number>` |
| `chance <number> <chance>` | Sets a chance on output `<number>`. `0.25`, `25`, and `25%` all mean 25%. Pass `1` or `100` to remove the chance (outputs only) |
| `catalyst <number>` | Toggles catalyst mode (`"consume": false`) on input `<number>` (inputs only) |
| `ore <number> [name]` | Changes item input `<number>` to an Ore Dictionary name. Omit `[name]` to revert to the original item |
| `nbt <number> <exact\|ignore\|none>` | Sets the NBT matching mode for item `<number>` (`none` is inputs only) |
| `add <in\|out> mana <amount> [perTick]` | Adds mana manually |
| `add <in\|out> <gas\|essentia\|vis> <name> <amount> [perTick]` | Adds gas, essentia, or vis manually (`perTick` defaults to `false`) |
| `duration <ticks>` | Changes the recipe duration |
| `energy <amount> [perTick]` | Sets energy (`perTick` defaults to `true` = RF/t; `false` sets total RF; `0` removes energy) |
| `save` | Appends the draft to the group's file and reloads recipes only |
| `discard` | Discards the current draft |

### Entry Numbers and Clickable Buttons

- Entries are numbered with **inputs first, then outputs**.
- Clicking a button in `show` fills the corresponding command into your chat bar.
- Button commands start with `at <action> <version>` (for example, `at amount 4 2 `).

---

## 3. Capture Behavior

### Combining Entries and Supported Resource Types

- Items with the same ID, metadata, and NBT, fluids and gases with the same name, and essentia and vis with the same aspect are combined into one entry. If the total exceeds `2147483647`, it is written as a string expression such as `"amount": "4000000000"`.
- Item counts may exceed 64. Fluid and gas amounts are in mB.
- Mana, gas, essentia, and vis are also read from ports. If exact amounts are hard to stage in ports, adjust them with `amount` or add them with `add`.
- Energy is not read from ports; set it with the `energy` command.

### Chance, Catalysts, and Ore Dictionary

- Each output with a chance is saved as its own `bonus` decorator and rolled independently. If every output has a chance, `outputs` is empty (see [Decorators](../recipes/decorators.md)).
- Under each item input, `show` displays up to 6 Ore Dictionary names that the item belongs to. Click one to insert the command that switches the input to that Ore Dictionary name. You can specify any Ore Dictionary name that has at least one registered item, even if the captured item does not belong to it. Switching to an Ore Dictionary name removes the item's NBT.

---

## 4. Item NBT

Items with NBT are saved with `nbt` assignment expressions that recreate the tags, using `exact` matching:

```json
{
  "item": "minecraft:paper",
  "nbtMatch": "exact",
  "nbt": [ "nbt('display.Name') = 'Ticket'", "nbt('uses') = 3i" ]
}
```

| Mode | Meaning |
|---|---|
| `exact` (default for items with NBT) | Accepts only items whose tags match the captured NBT exactly. On outputs, attaches those tags so the item stacks only with identical tags |
| `ignore` (recipe JSON default; default for items without NBT) | Does not write or check NBT |
| `none` | Accepts only items with no NBT (inputs only) |

If an item contains NBT that assignment expressions cannot represent, it is captured **without** NBT and `show` marks it as `NBT (not writable)`. To match or apply enchantments and similar tags, add `nbtList` to the JSON after saving (see [Recipe JSON Reference](../recipes/format.md#4-item-nbt-and-nbtlist)).
Unsupported NBT structures include:

- Compound lists (`ench`, `StoredEnchantments`, `Items`)
- Int arrays and byte arrays
- Empty compounds
- Negative numbers other than doubles (doubles inside lists are also unsupported)
- Empty lists
- Lists of lists
- `NaN` and infinity
- Keys containing `.` or `'`
- Strings containing both `'` and `"`

---

## 5. Save Location and Constraints

Running `save` appends the recipe to `config/diymultiblock/recipes/captured/<file>.json`.

- If `group` is omitted, the controller's first recipe group is used (or `default` if none is set).
- Running `save` on a multiplayer server sends a config-mismatch warning in chat to online clients. Distribute the updated files before they log in again ([Multiplayer: Config Check](./multiplayer.md)).
- If the target file does not exist, it is created with a `"group"` header set to the original group name.
- If the capture file is corrupted, or its `"group"` header points to a different group, saving is refused to protect existing data.
- Because `save` rewrites the whole file, files containing comments or other non-standard JSON are also refused. Move recipes you want to edit by hand out of `captured/`.
- On success, chat prints the path relative to the game folder. If writing fails due to an I/O error, chat reports the failure and the server log records the full reason.
- Recipes without a `registryName` automatically receive `captured_<file>_<n>`.
- Saving clears the draft. Running `capture` again overwrites the current draft.
- Each player has one draft, which is cleared on logout or server shutdown.

---

## 6. What Is Not Captured

Add the following settings manually in JSON or in the Machine Editor after saving ([Recipe JSON Reference](../recipes/format.md)):

- NBT that cannot be written as assignments (such as `nbtList`)
- Port indexes (`index`)
- Block and structure IO inputs/outputs
- Conditions, required tiers, and `priority`
