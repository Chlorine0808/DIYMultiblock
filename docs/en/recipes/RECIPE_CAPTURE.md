# Recipe Capture

Recipe capture builds a recipe JSON from what already sits in a machine's ports (items,
fluids, mana, gas, essentia and vis), so you do not have to type ids by hand. You fill the ports, run a command, tweak the
draft in chat, and save.

## Flow

1. Build the machine and make sure it is **formed**.
2. Put the inputs in the input ports and the outputs in the output ports. A port may also hold
   fluids.
3. Look at the controller (within 5 blocks) and run
   `/diymultiblock recipe capture [duration] [energy] [group]`.
4. Read the draft with `/diymultiblock recipe show`. Fix amounts and the duration, remove
   entries you do not want, and set the energy. To add an entry, put it in a port and capture
   again.
5. Run `/diymultiblock recipe save`. The recipe is appended to a file and recipes are reloaded.

Ports are **not consumed**. Capture only reads them.

## Commands

All commands live under `/diymultiblock recipe` and need permission level 2.

| Command | What it does |
|---|---|
| `capture [duration] [energy] [group]` | Reads the ports of the controller you look at and starts a draft. `duration` is in ticks (default 100). `energy` is RF per tick (default 0, no energy). `group` defaults to the controller's recipe group; to give it, write the energy too, as 0 if none |
| `show` | Prints the draft. Each entry has buttons for the edits below |
| `amount <number> <amount>` | Sets the amount of entry `<number>` (items: count, fluids: mB) |
| `remove <number>` | Removes entry `<number>` |
| `chance <number> <chance>` | Gives output `<number>` a chance: `0.25`, `25` and `25%` all mean 25% (a number above 1 is read as a percentage). `1` or `100` makes it certain again. Outputs only |
| `catalyst <number>` | Makes input `<number>` a catalyst (`"consume": false`): it must be present but is not used up. Run it again to undo. Inputs only |
| `ore <number> [name]` | Replaces item input `<number>` with an ore dictionary name. Without a name, goes back to the captured item |
| `nbt <number> <exact\|ignore\|none>` | Sets how item `<number>` matches NBT. `none` is for inputs only |
| `add <in\|out> mana <amount> [perTick]` | Adds mana by hand |
| `add <in\|out> <gas\|essentia\|vis> <name> <amount> [perTick]` | Adds gas, essentia or vis by hand. `perTick` defaults to `false` |
| `duration <ticks>` | Sets the recipe duration |
| `energy <amount> [perTick]` | Sets the energy. `perTick` defaults to `true` (RF per tick); `false` means a total. `0` removes the energy |
| `save` | Appends the draft to the group's file and reloads recipes only (structures and tiers are not reloaded) |
| `discard` | Throws the draft away |

Entries are numbered **inputs first, then outputs**. Energy has no number. Clicking a button
in `show` only puts the command in the chat box. You press Enter yourself.
The button's command starts with `at <edit> <revision>`, as in `at amount 4 2 `. After a `remove`, an `add` or a new `capture`
the numbers may change, so a button from an older list is refused and the current list is printed.

## Chance, catalysts and ore names

- An output with a chance is saved as a `bonus` decorator of its own, so each chanced output
  is drawn independently. If every output has a chance, `outputs` is empty. See
  [Decorators](./DECORATORS.md).
- Under each item input, `show` lists the ore names the item belongs to (up to 6). Click one
  to replace the item with it. Any ore name with at least one item is accepted, even one the
  captured item is not in. An ore name drops the item's NBT, since it stands for any item
  under that name.

## What is captured

- Items merge by id, meta and NBT. Fluids and gases merge by name, essentia and vis by aspect. A sum past 2147483647 is written as an expression (a string), such as `"amount": "4000000000"`.
- Item amounts may exceed 64. Fluid and gas amounts are in mB.
- Mana, gas, essentia and vis are read from their ports. Filling a port to an exact amount is
  often hard, so fix the amount with `amount` or type the entry in with `add`.
- Energy is not read from ports; set it with `energy`.

## Item NBT

An item with NBT is saved with `nbt` assignments that rebuild its tag, and matched exactly:

```json
{
  "item": "minecraft:paper",
  "nbtMatch": "exact",
  "nbt": [ "nbt('display.Name') = 'Ticket'", "nbt('uses') = 3i" ]
}
```

| Mode | Meaning |
|---|---|
| `exact` (the default for an item captured with NBT) | Only the captured tag is accepted. On an output, the item gets that tag and stacks only with the same tag |
| `ignore` (the default in recipe JSON, and for an item captured without NBT) | NBT is not written or looked at |
| `none` | Only items with no NBT are accepted (inputs only) |

Some NBT cannot be written as assignments: lists of compounds (enchantments in `ench` or
`StoredEnchantments`, inventories in `Items`), int and byte arrays, empty compounds, negative
numbers other than doubles (inside a list, doubles too), empty lists, lists of lists, NaN and infinite floats, keys with `.` or `'`, and strings with both `'` and `"`. An item
with any of these is captured **without** NBT and marked "NBT (not writable)" in `show`.
To match enchantments, add `nbtList` to the JSON by hand after saving.

## Where it is saved

`save` appends to `config/diymultiblock/recipes/captured/<file>.json`.

- `group` defaults to the controller's first recipe group, or `default` if it has none.
- `<file>` is the group with every character outside `[A-Za-z0-9_.-]` turned into `_`. Names
  Windows reserves (`con`, `nul`, `com1` and so on) and `.`/`..` get a `_` in front. For example,
  `Ore Crusher` is saved to `Ore_Crusher.json`.
- If the file does not exist it is created with a `"group"` header that holds the group as it is,
  so the recipe still belongs to the machine.
- Files you wrote by hand are never touched.
- A captured file that is malformed is refused and left as it is.
- A captured file whose `"group"` header names another group is refused too. Two groups can
  share one file name (`Ore Crusher` and `Ore_Crusher`), and appending would move the recipe to
  the other group.
- `save` rewrites the whole captured file, so a captured file with comments or other lenient
  JSON is refused instead of losing them. Keep hand edits in a file outside `captured/`.
- Chat names the saved file from the game folder (`config/diymultiblock/recipes/captured/...`). A
  refusal above says why in chat. When the write itself fails (a full disk, no permission), chat only
  says it failed; the reason is in the server log, since it can hold the server's absolute path.
- A recipe without a `registryName` is named `captured_<file>_<n>`, where `n` is the number of
  recipes in the file plus one (names already in the file are skipped). To rename it, edit the JSON.
- On a server, the saved file is part of the [config check](../machinery/MULTIPLAYER.md): players online
  get a chat warning, and each client needs a copy of the file before its next login.
- `save` clears the draft. Running `capture` again overwrites the existing draft.
- One draft exists per player. It is lost on logout and on server stop.

## What is not captured

Add these by hand in the JSON after saving. See [Recipe JSON Format](./JSON_FORMAT.md).

- NBT that cannot be written as assignments (see above)
- Port index
- Blocks and structures
- Conditions, tiers and priority
