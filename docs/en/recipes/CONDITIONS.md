# Recipe Conditions

What decides whether a recipe runs or stops. **Checked once when it starts, then every tick
while it runs.**

| When | If they do not hold |
|---|---|
| Starting a recipe | **It does not start.** Nothing is consumed |
| Every tick while running | Whatever `conditionPolicy` says (default `pause`) |

`conditionPolicy` goes at the recipe's top level. `pause` waits for the conditions to hold
again and **carries on from where it stopped**; `abort` throws the recipe away and **does not
give back what it already consumed**. See the key table in
[JSON Format](./JSON_FORMAT.md).

## Related Documentation

- [JSON Format](./JSON_FORMAT.md)
- [Expression Reference](./EXPRESSION_REFERENCE.md)
- [Machine Conditions](../machinery/MACHINE_CONDITIONS.md)

---

## 1. Kinds of condition

With `type` omitted, the type is inferred from which keys are present.

| type | What it checks | Shorthand |
|---|---|---|
| `block` | The block at the machine's position | `{ "block": "stone" }` |
| `block_below` | The block under the machine at Y-1 (kept for old packs) | — (see below) |
| `dimension` | Being in a particular dimension | `{ "dimension": 0 }` |
| `biome` | Biome name / tag / temperature and humidity | `{ "biome": "Plains" }` / `{ "tag": "FOREST" }` |
| `offset` | Any condition, evaluated at a relative position `(dx, dy, dz)` | — |
| `pattern` | Surrounding biome layout, written like a crafting recipe | — |
| `weather` | The current weather (`rain` / `thunder` / `clear`) | `{ "weather": "rain" }` |
| `comparison` | Compares two expressions (`left`, `right`, `operator`) | — |
| `expression` | A string expression written directly | `{ "expression": "day % 28 == 0" }` |

Additional properties:

- `dimension` — `ids`: an array of numbers. NEI shows each dimension with an icon: grass for the
  Overworld, netherrack for the Nether, end stone for the End and a globe for any other. To change
  them, put `NEIdimensions.json` in `config/diymultiblock/` in the shape OmoshiroiKamo uses:
  `{ "dimensions": [ { "id": 7, "name": "Twilight", "catalystItem": "modid:item[:meta]", "catalystMeta": 0 } ] }`.
  The file only needs the dimensions it changes or adds
- `biome` — `biomes`: an array of names / `tags`: an array of Forge BiomeDictionary tags /
  `minTemp` `maxTemp`: temperature range / `minHumid` `maxHumid`: humidity range.
  A name matches regardless of case, and a biome ID written as a string also matches. When several of these are written, **all** of them must hold.
  A tag name that does not exist is ignored, so a condition holding only such tags never holds
- `offset` — `dx` `dy` `dz`: relative position / `condition`: the condition object to evaluate,
  or `expression`: a string expression to evaluate instead
- `block_below` — `block`: an object with `name` (and optionally `data`). It cannot be inferred
  from its keys, so write `"type": "block_below"`. For new recipes, prefer `offset` with
  `"dy": -1` and a `block` condition
- `pattern` — `pattern`: an array of strings / `keys`: a mapping from pattern character to condition object.
  The middle row and middle column (rounded down) sit over the machine itself. Columns run along X and rows along Z, and the pattern does not turn with the machine.
  A space, or a character missing from `keys`, is not checked
- `comparison` — `operator` is one of `==` `!=` `>` `>=` `<` `<=`. Any other value never holds

```json
"conditions": [
  {
    "pattern": [ "FFF", "F#F", "FFF" ],
    "keys": {
      "#": { "biome": "Plains" },
      "F": { "tag": "FOREST" }
    }
  },
  { "weather": "rain" },
  { "expression": "day % 28 == 0" }
]
```

### Block metadata (data)

`block` and `block_below` can pin the metadata too, by writing the object form with `data`.

```json
{ "block": { "name": "minecraft:wool", "data": 14 } }
```

| `data` | Meaning |
|---|---|
| omitted | **Treated as `0`** - only metadata 0 matches |
| `-1` | **Any metadata** - any colour of wool matches |
| anything else | Only that metadata matches |

> [!WARNING]
> **Omitting it means metadata 0, not "any".**
> `{ "block": "minecraft:wool" }` matches white wool and nothing else. Write `"data": -1`
> when any variant will do.

## 2. Logical operations

The operator name is used directly as the key.

| Key | Form |
|---|---|
| `and` | `{ "and": [ { condition 1 }, { condition 2 } ] }` |
| `or` | `{ "or": [ ... ] }` |
| `not` | `{ "not": { condition } }` |

`xor` / `nand` / `nor` work the same way.

## 3. The three ways to write a condition

Every condition can be written in these three forms. The parser tries them in this order.

| # | Form | Example |
|---|--------|-----|
| 1 | `type` stated | `{ "type": "comparison", "left": 10, "operator": ">", "right": 5 }` |
| 2 | The key names the type (with a single object as its value) | `{ "comparison": { "left": 10, "operator": ">", "right": 5 } }` |
| 3 | Inferred from the properties | `{ "biome": "Plains" }` |

## 4. Conditions on NBT

Use `nbt(...)` inside an `expression`.

```json
{ "expression": "nbt('energy') >= 1000" }
{ "expression": "nbt('customData.heat') < 500" }
{ "expression": "nbt('S', 'stored_power') > 0" }
{ "expression": "nbt('mode') != 3" }
```

> [!IMPORTANT]
> To make the key's existence itself the condition, pair it with `has_nbt(...)`.
> ```json
> { "expression": "has_nbt('heat') && nbt('heat') <= 100" }
> ```
> The arguments take the same shape as `nbt()` (`has_nbt('key')` / `has_nbt('S', 'key')`).

## 5. The text a player sees

A condition that stops a machine names itself in the machine's GUI ("Conditions not met: ...") and on the recipe's NEI page.
The server sends this text as lang keys and their values, and each client translates it into its own language.
Block names in it are the blocks' display names, as the client knows them.

An expression condition usually shows as written. A comparison of one world value with a number shows in words instead.

| Expression | Text shown |
|---|---|
| `is_night == 1`, `is_night != 0` | Night |
| `is_night == 0`, `is_night != 1` | Not night |
| `time > 13000` | Time of day > 13000 |

- The true-or-false values put into words are `is_day`, `is_night`, `is_raining`, `is_thundering`, `can_see_sky` and `can_see_void`, and only when `==` or `!=` compares them with 0 or 1.
- The number values put into words are `day`, `total_days`, `time`, `tick`, `moon_phase` (`moon`), `dimension`, `x`, `y`, `z`, `light`, `light_block`, `light_sky`, `temp` and `humidity`. Only the value's name becomes words; the comparison and the number stay as written.
- An expression with two values, a function, or a reading of the machine (`tier`, `redstone_signal` and so on) shows as written.
- An expression joined by `&&` or `||` follows these rules part by part (`is_night == 1 && can_see_sky == 1` shows "(Night) and (Sky visible)").

To word a condition yourself, give it a `"description"` beside its other keys:

```json
{ "weather": "rain", "description": "Needs rain on the roof" }
{ "weather": "rain", "description": "@mypack.cond.rain" }
{ "offset": { "dx": 0, "dy": -1, "dz": 0, "condition": { "block": "minecraft:lava" } }, "description": "@mypack.cond.lava_below" }
```

- The text is shown as written and replaces the generated one.
- Text that starts with `@` is a lang key: the rest of it is looked up in the client's language. Start with `@@` to show a single `@` literally.
- A lang key takes no values. Write the whole sentence in the lang file.
- The string form (`"tier >= 2"`) has no room for a description. Write it as `{ "expression": "tier >= 2", "description": "..." }`.

### Your own lang files

Put lang files in `config/diymultiblock/lang/`, named after the language: `en_US.lang`, `ja_JP.lang`.
They use the game's format, one `key=value` per line, and `#` starts a comment.

```properties
# config/diymultiblock/lang/en_US.lang
mypack.cond.rain=Needs rain on the roof
```

- The file for the client's language wins over every other translation, this mod's own included.
- `en_US.lang` fills in keys that have no translation in the client's language.
- The files are read again when the client reloads its resources (F3+T) and after `/dmb reload`.
- Each client reads its own `config/diymultiblock/lang/`, so ship the files with the modpack. A dedicated server reads them too, for the English text it writes itself.

## 6. Tips

A recipe with a condition that cannot be read is not loaded. `/diymultiblock reload` counts it in the chat, and `recipes/errors.txt` and the editor's error list name it. The detailed reason is in `logs/latest.log`.

The same checks run every tick while the machine is working.
The functions that inspect the surroundings (`count_blocks`, `can_see_sky`, `can_see_void`) reuse their
results for up to 20 ticks, so a heavy scan runs at most once every 20 ticks.
In exchange, a change to the blocks nearby can take up to 20 ticks (one second) to show in a check.

An idle machine that finds no recipe to start searches less often, doubling the interval from 1 tick up to 20 ticks (one second).
A change to its ports or structure makes it search again at once. A recipe may therefore start up to one second after its inputs arrive.
