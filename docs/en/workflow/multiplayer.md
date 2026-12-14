# Multiplayer: Config Check

In multiplayer, the server does not send the contents of `config/diymultiblock/` to clients. Each client reads its own `config/diymultiblock/` to build NEI pages, structure previews, and GUIs. If a client's files differ from the server's, NEI and previews may show machines or recipes that do not work on the server, and an `itemPortSlots` mismatch can crash the client when opening an item port. FML does not detect these mismatches on login.

To prevent this, the server verifies each client's configuration on login and disconnects clients whose files differ.

---

## 1. What Is Checked

| Target | How It Is Checked |
| :--- | :--- |
| `tiers.json` | File contents |
| `structures/*.json` | File contents (top-level folder only, matching the loader) |
| `recipes/**/*.json` | File contents (all subfolders, including `recipes/captured/`) |
| `structure_io/*.json` (or the folder set by `structureIoDirectory`) | File contents (top-level folder only) |
| `general.cfg` | Not the raw file, only the values used on both sides:<br>`itemPortSlots`, `*PortCapacity` settings, `*PortTransfer` settings, `multiPortTankCounts`, `enabledTierCount`, `structureIoDirectory`, `painterDyeCapacity`, `painterDyePerPaint`, `painterDyePerDyeItem` |

### Excluded Files and Settings

The following are not checked:

- `dump/`, `nbt/`, `scans/`, `lang/`, `NEIdimensions.json`, `worldgen.cfg`, and `errors.txt`
- Backup files (`*.bak`, `*.pre-rename`)
- `general.cfg` keys used on only one side (server-only: `autoReload*`, `ic2*`, `rftToEU`, `checkClientConfig`; client-only: `defaultTintColor`, `showAllCanisters`)

File contents are compared byte for byte, except that a leading UTF-8 BOM and line-ending differences (CRLF vs. LF) are ignored, so copying a pack between Windows and Linux still matches. Files saved in an encoding other than UTF-8 will mismatch.

---

## 2. When Configurations Differ

If a mismatch is detected on login, the client disconnects automatically and displays the reason.

- The disconnect screen lists up to 5 differences categorized as "Only on the server", "Only on your client", or "Different", along with instructions to fix them. The full list is written to the client log.
- Mismatched `general.cfg` values appear as `general.cfg#itemPortSlots` and similar.
- To fix a mismatch, copy the server's `config/diymultiblock/` folder to the client's `config/diymultiblock/` folder and **restart the game**. Clients read these files only at startup, so copying them while the game is running does not take effect until you restart.
- Singleplayer and LAN hosts always match because server and client read the same files. LAN guests are checked like normal multiplayer clients.

---

## 3. After a Server Reload

When the server runs `/dmb reload`, auto-reload, or `/dmb recipe save`, it sends the updated file list to all online clients.

- Clients whose files no longer match receive a warning in chat, but **stay connected** so server-side edits do not immediately kick everyone.
- However, on their next login, the server will reject the connection until their files match.

---

## 4. Disabling the Check

Set `checkClientConfig=false` in the server's `config/diymultiblock/general.cfg`. Only the server's setting is checked; when disabled, the server sends nothing and clients perform no comparison.
