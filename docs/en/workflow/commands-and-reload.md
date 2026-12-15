# Commands, Auto-Reload, and Config Management

This guide covers the `/diymultiblock` commands used to author and debug machines and recipes, automatic file reloading, checking load errors, first-launch example files, and pack-specific translation files.

---

## 1. Command Reference

Every command works with either `/diymultiblock` or the short form `/dmb`.

| Command | Permission | Description |
|---|---|---|
| `/dmb reload` | OP (level 2); the world owner only in a singleplayer world opened to LAN | Reloads structures, recipes, tier config, structure IO patterns, and pack lang files |
| `/dmb errors` | OP (singleplayer host even without cheats); the world owner only in a singleplayer world opened to LAN | Displays the first 5 load errors from the latest load and the paths to `errors.txt` |
| `/dmb list` | OP (level 2) | Lists registered custom structures (structure name, display name, recipe group, and definition status) |
| `/dmb wand save <name>` | OP (level 2) | Scans the area selected with the Structure Wand and saves it as `structures/<name>.json` |
| `/dmb hand` | Everyone (level 0) | Prints the held item's ID, metadata, count, and NBT to chat |
| `/dmb nbt hand` | Everyone (level 0) | Prints the same information as `/dmb hand` |
| `/dmb nbt hand save` | OP (level 2) | Saves the held item's NBT to a file |
| `/dmb nbt look` | OP (level 2) | Prints the ID, metadata, coordinates, and TileEntity NBT of the block you are looking at (within 5 blocks) |
| `/dmb scan save` | OP (level 2) | Saves the latest Scanner reading to `config/diymultiblock/scans/` |
| `/dmb recipe ...` | OP (level 2) | Captures, edits, and saves recipe drafts from a formed machine's ports ([Recipe Capture](./recipe-capture.md)) |
| `/dmb dump` | OP (level 2) | Writes registry data and mob drop tables to `dump/` ([Registry Dump](./registry-dump.md)) |
| `/dmb dump icons` | OP (level 2, client required) | Renders an icon atlas for items, fluids, gases, aspects, and potion effects into `dump/` |

---

## 2. Automatic Reload

While a world or server is running, the game watches all folders under `config/diymultiblock/`. Whenever a `.json` file changes (whether edited manually or saved from the Machine Editor), the mod automatically runs the same reload as `/dmb reload` after 0.5 seconds of quiet.

- Saving multiple files at once triggers a single combined reload.
- Changes under `dump/` and non-`.json` files are ignored.
- The reload runs on the server thread and updates `dump/load_errors.json` at the same time.

In singleplayer, reload results apply directly to NEI. In multiplayer, the server does not send config files to clients; instead, online clients whose configs no longer match receive a chat warning (see [Multiplayer: Config Check](./multiplayer.md)).

### Auto-Reload Settings

Configure auto-reload behavior in `config/diymultiblock/general.cfg`.

| Setting | Default | Description |
|---|---|---|
| `autoReload` | `true` | Watches for JSON changes and reloads automatically. Set to `false` to reload manually with `/dmb reload` |
| `autoReloadAnnounce` | `true` | Announces the changed file name and remaining error count in chat |
| `autoReloadAnnounceToAll` | `false` | Sends reload announcements to all players instead of operators only |

---

## 3. Checking Load Errors

Structures, recipes, and structure IO patterns that fail to load are written to an `errors.txt` file inside each respective folder:

- `config/diymultiblock/structures/errors.txt`
- `config/diymultiblock/recipes/errors.txt`
- `config/diymultiblock/structure_io/errors.txt` (follows the `structureIoDirectory` setting)

The mod also overwrites `config/diymultiblock/dump/load_errors.json` on every reload so the Machine Editor can highlight errors (see [Registry Dump](./registry-dump.md#5-load-errors)).

### Chat Notifications and `/dmb errors`

When an operator logs in, or after `/dmb reload` (or auto-reload) finishes, the game notifies them in chat if any errors remain (for example, `DIY Multiblock!: 3 load error(s) [List]`). Nothing is shown if there are no errors.

Click `[List]` or run `/dmb errors` to print the first 5 errors (one per line), the remaining count, and the path to each `errors.txt` file with its error count.

- In singleplayer, click a file path in chat to open it directly.
- Receiving notifications and running `/dmb errors` require operator permission (a singleplayer host can use them even with cheats disabled).
- When a singleplayer world is opened to LAN with cheats allowed, guests get cheat permissions too, but only the world owner receives the notices and may run `/dmb errors` and `/dmb reload`. Where a world has an owner, senders that are not players, such as command blocks, are refused too; only the server itself passes. A dedicated server, including its console, RCON and command blocks, still judges by operator status.
- When the config folder lies outside the game folder, paths are shown from the config folder, for example `config/diymultiblock/recipes/errors.txt`.
- For full stack traces of syntax errors or load exceptions, check `logs/latest.log`.

---

## 4. First-Launch Example Machines

If the `config/diymultiblock/` folder does not exist when the game starts, the mod writes example machine and recipe files. These examples are active and work like any custom definition.

- You can also duplicate the same example machines as templates from the "+ New" menu in the Machine Editor ([Machine Editor](./editor.md#creating-new-files-and-sample-templates)).

---

## 5. Pack-Specific Translations (Advanced)

To localize custom display text for machine conditions or recipe conditions (such as `"description": "@mypack.cond.rain"`), place lang files for your pack in `config/diymultiblock/lang/`.

- Name each file after its language code (`en_US.lang`, `ja_JP.lang`, etc.) and save it in **UTF-8**.
- Use the standard Minecraft lang format: one `key=value` entry per line, with `#` for comments.

```properties
# config/diymultiblock/lang/en_US.lang
mypack.cond.rain=Must be raining
```

### Loading and Priority

- Translations placed in the client's `config/diymultiblock/lang/` take priority over all other translations, including this mod's built-in lang files.
- `en_US.lang` acts as a fallback for keys missing in the client's selected language.
- Pack lang files reload when you reload resources (`F3+T`) or run `/dmb reload`.
- Each client reads its own `config/diymultiblock/lang/`, so include these files when distributing a modpack (dedicated servers also load them for English output).
- For how to use translation keys in condition `description` fields, see [Conditions](../recipes/conditions.md#5-player-display-text-and-custom-descriptions-advanced).
