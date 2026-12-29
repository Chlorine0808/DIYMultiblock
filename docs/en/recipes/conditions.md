# Conditions

Conditions determine whether a recipe (or an entire machine) is allowed to run. Both recipe `conditions` and structure `conditions` ([Structure JSON Reference](../structures/format.md#6-machine-conditions)) use the same format.

## Related Documentation

- [Recipe JSON Reference](./format.md)
- [Structure JSON Reference: Machine Conditions](../structures/format.md#6-machine-conditions)
- [Expression Reference and Examples](./expressions.md)
- [Commands, Auto-Reload, and Config Management: Pack-Specific Translations](../workflow/commands-and-reload.md#5-pack-specific-translations-advanced)

---

## 1. Evaluation Timing and `conditionPolicy`

Conditions are checked once when a recipe starts, and then every tick while it runs.

| Timing | If a Condition Fails |
|---|---|
| On recipe start | Does not start; inputs are not consumed |
| While running (every tick) | Follows `conditionPolicy` (default: `pause`) |

Set `conditionPolicy` at the top level of the recipe (or structure):

- `pause` (default): Pauses until conditions pass again, then resumes where it left off. Consumed inputs are not lost.
- `abort`: Cancels the recipe. **Consumed inputs are not refunded.**

A recipe's `conditionPolicy` also applies when an input it consumes with `perTick` runs out mid-run ([Recipe JSON Reference](./format.md#running-out-mid-run)). A structure's `conditionPolicy` applies only to the structure's `conditions`.

---

## 2. Three Writing Forms and Logical Operators

### Three Forms

Every condition can be written in three ways, parsed in this order of priority:

| # | Form | Example |
|---|---|---|
| 1 | Explicit `type` | `{ "type": "comparison", "left": 10, "operator": ">", "right": 5 }` |
| 2 | Type as key (single object value) | `{ "comparison": { "left": 10, "operator": ">", "right": 5 } }` |
| 3 | Inferred from properties | `{ "biome": "Plains" }` |

### Logical Operators

Multiple conditions in an array are combined with AND. You can also combine conditions using logical operator keys directly:

| Key | Syntax |
|---|---|
| `and` | `{ "and": [ { cond1 }, { cond2 } ] }` |
| `or` | `{ "or": [ ... ] }` |
| `not` | `{ "not": { cond } }` |

`xor`, `nand`, and `nor` work the same way.

---

## 3. Condition Types and Details

When `type` is omitted, the parser infers it from the keys present.

| `type` | What It Checks | Shorthand |
|---|---|---|
| `block` | Block at the machine's position | `{ "block": "stone" }` |
| `block_below` | Block directly below the machine (`Y-1`) | — |
| `dimension` | Whether the machine is in a listed dimension | `{ "dimension": 0 }` |
| `biome` | Biome name, tags, temperature, or humidity | `{ "biome": "Plains" }` / `{ "tag": "FOREST" }` |
| `offset` | Evaluates any condition at relative coordinates `(dx, dy, dz)` | — |
| `pattern` | Checks surrounding biome layout in a crafting-grid pattern | — |
| `weather` | Current weather (`rain`, `thunder`, or `clear`) | `{ "weather": "rain" }` |
| `comparison` | Compares two expressions (`left`, `right`, `operator`) | — |
| `expression` | Evaluates an expression string directly | `{ "expression": "day % 28 == 0" }` |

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

### Type-Specific Properties

- **`dimension`**: Use `ids` (array of integers) to allow multiple dimensions. NEI shows an icon per dimension; place `config/diymultiblock/NEIdimensions.json` to customize dimension icons (a dimension without an icon shows an Eye of Ender):
  ```json
  { "dimensions": [ { "id": 7, "name": "Twilight", "catalystItem": "modid:item:0", "catalystMeta": 0 } ] }
  ```
- **`biome`**: Supports `biomes` (array of biome names), `tags` (array of Forge BiomeDictionary tags), `minTemp` / `maxTemp` (temperature range), and `minHumid` / `maxHumid` (humidity range). Names are case-insensitive and also match string biome IDs. When multiple criteria are set, all must pass.
- **`offset`**: Takes `dx`, `dy`, `dz` (relative coordinates) and `condition` (inner condition object). You can use `expression` (expression string) instead of `condition`.
- **`block_below`**: Takes `block` (an object with `name` and optional `data`). Because its type cannot be inferred from keys, write `"type": "block_below"` explicitly.
- **`pattern`**: Takes `pattern` (array of strings) and `keys` (map from characters to condition objects). The center row and center column (rounded down) align with the machine's position. Columns run along X and rows run along Z; the pattern does not rotate with the machine's facing. Spaces and characters missing from `keys` are ignored.
- **`comparison`**: `operator` must be one of `==`, `!=`, `>`, `>=`, `<`, or `<=` (any other value never matches).

### Block Metadata (`data`)

In `block` and `block_below`, specify metadata with `data` in object form:

```json
{ "block": { "name": "minecraft:wool", "data": 14 } }
```

| `data` | Meaning |
|---|---|
| Omitted | Treated as `0` (matches metadata 0 only) |
| `-1` | Any metadata (matches any wool color) |
| Other | Matches only that metadata value |

> [!WARNING]
> **Omitting `data` means metadata `0`, not any metadata.** `{ "block": "minecraft:wool" }` matches white wool only. Set `"data": -1` to match all colors.

---

## 4. NBT Conditions

Use `nbt(...)` inside an `expression` condition to check NBT:

```json
{ "expression": "nbt('energy') >= 1000" }
{ "expression": "nbt('customData.heat') < 500" }
{ "expression": "nbt('S', 'stored_power') > 0" }
{ "expression": "nbt('mode') != 3" }
```

> [!IMPORTANT]
> Combine with `has_nbt(...)` (same arguments as `nbt()`) if you want to verify that the key exists:
>
> ```json
> { "expression": "has_nbt('heat') && nbt('heat') <= 100" }
> ```

---

## 5. Player Display Text and Custom Descriptions (Advanced)

Conditions required to run a machine or recipe appear in the controller GUI and NEI.

### Human-Readable Expression Formatting

Expression conditions usually display as written, except that comparisons between a single world property and a number convert to natural language:

| Expression | Displayed Text |
|---|---|
| `is_night == 1`, `is_night != 0` | Night |
| `is_night == 0`, `is_night != 1` | Not night |
| `time > 13000` | Time of day > 13000 |

- **Boolean properties**: `is_day`, `is_night`, `is_raining`, `is_thundering`, `can_see_sky`, and `can_see_void` (only when compared to `0` or `1` with `==` or `!=`).
- **Numeric properties**: `day`, `total_days`, `time`, `tick`, `moon_phase` (`moon`), `dimension`, `x`, `y`, `z`, `light`, `light_block`, `light_sky`, `temp`, and `humidity` (only the property name is translated; the operator and number stay as written).
- Expressions containing multiple values, functions, or machine state (`tier`, `redstone_signal`, etc.) display as written.
- Expressions joined by `&&` or `||` format each part separately (for example, `is_night == 1 && can_see_sky == 1` → `(Night) and (Sky visible)`).

### Custom Descriptions (`description`)

Add `"description"` to any condition object to provide custom display text:

```json
{ "weather": "rain", "description": "Needs rain on the roof" }
{ "weather": "rain", "description": "@mypack.cond.rain" }
{ "offset": { "dx": 0, "dy": -1, "dz": 0, "condition": { "block": "minecraft:lava" } }, "description": "@mypack.cond.lava_below" }
```

- The specified text replaces the auto-generated text.
- Starting with `@` treats the rest of the string as a lang key and translates it into the client's language. To start a literal string with `@`, write `@@`.
- Lang keys do not take format arguments; write the complete sentence in your lang file.
- String shorthand (`"tier >= 2"`) cannot carry `description`; use `{ "expression": "tier >= 2", "description": "..." }` instead.
- String shorthand works only in the `condition` of a `requirement` decorator. It cannot be written in `conditions` (a recipe fails to load, and a structure drops only that condition).
- For where to place pack lang files and how priority works, see [Commands, Auto-Reload, and Config Management](../workflow/commands-and-reload.md#5-pack-specific-translations-advanced).

---

## 6. Errors, Caching, and Search Intervals (Advanced)

- **Load errors**: A recipe with an unparseable condition fails to load and is recorded in `recipes/errors.txt` and the Machine Editor's error list. (By contrast, structure `conditions` drop only the unparseable condition and still register the structure.)
- **World-scan caching**: Conditions are checked every tick while running, but world-scanning functions (`count_blocks`, `can_see_sky`, `can_see_void`) cache results for up to 20 ticks, so surrounding block changes can take up to 1 second to register.
- **Idle search backoff**: While an idle machine finds no runnable recipe, it doubles its search interval from 1 tick up to 20 ticks (1 second). Changes to ports or the structure trigger an immediate recheck, though in some cases starting after inserting items can take up to 1 second.
