# Multiplayer: the config check

The server does not send its config to the clients. Each client reads its own `config/diymultiblock/` and
builds NEI, the structure previews and the GUIs from it. If a client's files differ from the server's, NEI and
the previews show machines and recipes the server does not run, and a different `itemPortSlots` can crash the
client when it opens an item port. FML does not notice any of this at login.

So the server checks every client when it logs in, and the client leaves if its config differs.

## What is compared

| Compared | How |
|---|---|
| `tiers.json` | file contents |
| `structures/*.json` | file contents. Only files directly in the folder, as the loader reads them |
| `recipes/**/*.json` | file contents, every subfolder included (`recipes/captured/` too) |
| `structure_io/*.json` (or the folder `structureIoDirectory` names) | file contents. Only files directly in the folder |
| `general.cfg` | the values both sides use, not the file text: `itemPortSlots`, the `*PortCapacity` and `*PortTransfer` lists, `multiPortTankCounts`, `enabledTierCount`, `structureIoDirectory`, `painterDyeCapacity`, `painterDyePerPaint`, `painterDyePerDyeItem` |

Not compared: `dump/`, `nbt/`, `scans/`, `lang/`, `NEIdimensions.json`, `worldgen.cfg`, `errors.txt`, backups
(`*.bak`, `*.pre-rename`), and the `general.cfg` keys only one side uses (`autoReload*`, `ic2*`, `rftToEU`,
`checkClientConfig` on the server; `defaultTintColor`, `showAllCanisters` on the client).

File contents are compared byte for byte, except that a UTF-8 BOM at the start and CRLF line ends are ignored,
so a pack copied between Windows and Linux still matches. A file saved in another encoding does not match.

## When the config differs

At login the client leaves by itself and shows the reason in its own language: up to five entries, each marked
"only on the server", "only on your client" or "different", and how to fix it. The client log lists every entry.
`general.cfg` values show as `general.cfg#itemPortSlots` and so on.

To fix it, copy the server's `config/diymultiblock/` to the client's `config/diymultiblock/` and restart the
game. The client reads its files only at startup, so a copy made while the game runs is not seen until then.

A single player world and the player who opened a world to LAN always match, since the server and the client
read the same files. LAN guests are checked like any other client.

## After a reload on the server

`/dmb reload`, an automatic reload and saving a recipe capture send the new list to everyone online. A client
that no longer matches gets a warning in chat but stays connected, so editing the server's files does not drop
every player. Its next login is refused until its files match.

## Turning the check off

Set `checkClientConfig=false` in the server's `general.cfg`. Only the server's value counts: with it off the
server sends nothing and no client compares.
