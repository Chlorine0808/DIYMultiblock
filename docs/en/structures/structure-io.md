# Structure IO Reference

Structure IO treats an entire arrangement of blocks as a single recipe input or output. Define each arrangement once as a **pattern**, then reference it by name from any number of recipes.

Place pattern files in `config/diymultiblock/structure_io/` (configurable via `structureIoDirectory` in `general.cfg`).

> [!NOTE]
> Block IO using `symbol` in recipes ([Recipe JSON Reference](../recipes/format.md#5-blocks-symbol)) deals with **counts** ("are there 3 of this block on that symbol?"). Structure IO deals with **spatial shapes** ("is this exact arrangement present in this orientation at this anchor block?").

## Related Documentation

- [Structure JSON Reference](./format.md)
- [Recipe JSON Reference](../recipes/format.md)
- [Expression Reference and Examples](../recipes/expressions.md)
- [Decorators](../recipes/decorators.md)

---

## 1. File Format and Properties

Each file can contain a single pattern object, an array of patterns, or an object with a `patterns` array.

```json
{
  "patterns": [
    {
      "name": "altar_core",
      "anchor": "Q",
      "mappings": {
        "S": "minecraft:stone",
        "G": "minecraft:gold_block:0"
      },
      "layers": [
        [ "SSS",
          "SQS",
          "SSS" ],
        [ "G G",
          "   ",
          "G G" ]
      ]
    }
  ]
}
```

### Top-Level Properties

| Property | Type | Description |
| :--- | :--- | :--- |
| `name` | String | Identifier referenced by recipes (required, unique). If two patterns share a `name`, neither loads and both are recorded in `errors.txt` |
| `displayName` | String | Name shown in NEI (optional; defaults to `name`) |
| `layers` | Array | Shape as arrays of row strings or `{ "rows": [...] }` objects (mutually exclusive with `shape`; one is required) |
| `shape` | Object | Generates a shape automatically instead of `layers` ([§3](#3-generating-shapes-automatically-shape)) |
| `mappings` | Object | Maps character symbols to block IDs or cell definition objects ([§2](#2-cell-definitions-chance-weights-caps-and-noise-advanced)). Multi-candidate lists from structure JSON are not supported |
| `anchor` | String | Single character marking the cell placed over the block specified by the recipe (default: `Q`) |
| `alternatives` | Object | Maps other pattern names to weights; picks one per placement spot ([below](#picking-one-of-several-patterns-alternatives)). Cannot be combined with `layers`, `shape`, `mappings`, or `anchor` |

> [!WARNING]
> **Give every layer the same number of rows.** Because row order is reversed per layer based on that layer's row count, a shorter layer shifts out of alignment. Pad shorter layers with blank rows instead of omitting them.

### Reserved Characters

| Symbol | Meaning |
| :--- | :--- |
| (space) | Excluded from the pattern; neither checked nor placed |
| `_` | Air: requires air on input, replaces with air on output |
| Anchor | If not defined in `mappings`, acts only as a positioning marker and leaves that cell untouched |

Every other symbol must have an entry in `mappings`. If a pattern uses an undefined symbol, that pattern fails to load (other patterns in the same file still load) and logs an error to `errors.txt` in the same folder.

### Picking One of Several Patterns (`alternatives`)

To randomize the shape itself, define each candidate pattern separately and group them with `alternatives`:

```json
{ "name": "meteor", "alternatives": { "meteor_iron": 6, "meteor_gold": 3, "meteor_diamond": "1 + tier" } }
```

- Recipes reference the wrapper name (`meteor`).
- A candidate is drawn independently for each placement spot (`amount: 3` draws separately for all 3 spots).
- Weights accept numbers or expressions evaluated against the machine (such as `tier`). If the total weight is `0` at a spot, nothing is placed there.
- Candidates may have different shapes. If the drawn candidate overlaps the machine itself at a spot, that spot is treated as unusable for that run.
- Missing candidate names or nested `alternatives` (only 1 level is allowed) cause load errors logged in `errors.txt`.
- Cannot be used as a `structure` input.

> [!TIP]
> If you only need one shape per run, you can also list `structure` outputs inside a `weighted_random` decorator ([Decorators](../recipes/decorators.md)). The difference is that `alternatives` draws independently per placement spot.

---

## 2. Cell Definitions (Chance, Weights, Caps, and Noise) (Advanced)

### Probability (`chance`) and Weights (`weights`)

A value in `mappings` can be either a block ID string or an object:

| Key | Purpose | Default |
| :--- | :--- | :--- |
| `block` | Block to place in this cell | — |
| `weights` | Candidate blocks and their weights (block ID → weight) | — |
| `chance` | Probability of placing in this cell (`0.0–1.0`) | `1.0` |
| `max` | Maximum number of blocks this mapping can place in one placement | — |

```json
"mappings": {
  "A": "minecraft:stone",
  "B": { "block": "minecraft:stone", "chance": 0.7 },
  "C": { "weights": { "minecraft:iron_ore": 8, "minecraft:gold_ore": 2 } },
  "D": { "chance": 0.7, "weights": { "minecraft:iron_ore": 8, "minecraft:gold_ore": 2 } }
}
```

- `B`: Places stone in 70% of cells and leaves the rest untouched.
- `C`: Places in every cell in an 8:2 ratio.
- `D`: Places in 70% of cells, with placed cells in an 8:2 ratio.

`chance` and `weights` are independent and can be combined. However, exactly one of `block` or `weights` is required (`chance` alone, or both `block` and `weights`, causes a load error).

> [!IMPORTANT]
> **Cells that miss `chance` stay as their existing block rather than becoming air.** To clear blocks, include `"_"` in `weights`.

> [!WARNING]
> **Patterns with `chance`, `weights`, or `max` cannot be used as `structure` inputs** (load error), because randomized definitions cannot be matched deterministically.

#### Valid Keys in `weights`

| Key | Meaning |
| :--- | :--- |
| Block ID | Block to place (`modid:name` or `modid:name:meta`) |
| `_` | Air (removes the existing block) |
| `" "` (space) | Leave untouched (keeps the existing block) |
| `modid:name:*` | ❌ Load error (wildcards are for matching only and cannot specify a block to place) |

### Placement Caps (`max`)

Limit how many blocks are placed per spot on either the whole mapping or individual `weights` entries:

```json
"D": {
  "chance": 0.3,
  "weights": {
    "minecraft:stone": 8,
    "minecraft:diamond_ore": { "weight": 1, "max": 2 }
  },
  "max": 10
}
```

- Mapping `max`: Caps the entire mapping (at most 10 blocks in the example above).
- Entry `{ "weight": w, "max": n }`: Once placed `n` times, that entry drops out of the draw and remaining cells draw from other entries (`weight` defaults to `1`).
- Caps apply per placement spot (with `amount: 3`, up to 3× as many blocks can be placed in total).
- Cells visited after hitting the cap (or after every entry hits its cap) are left untouched. Add `"_"` to `weights` if you want them cleared.
- Cells are chosen using coordinate-based shuffling so placement does not bias toward top layers.
- `max` accepts expressions (`<= 0` places nothing).

### Dynamic Control with Expressions and Cell Coordinates (`cell_*`)

`chance` and weights accept [expressions](../recipes/expressions.md) instead of numbers:

```json
"mappings": {
  "X": { "chance": "tier * 0.2", "weights": { "minecraft:iron_ore": "tier", "minecraft:gold_ore": 1 } }
}
```

Constant `chance` and weight values are evaluated once per placement, whereas expressions are evaluated per cell and can read each cell's position:

| Variable | Value | Coordinate System |
| :--- | :--- | :--- |
| `x` / `y` / `z` | World coordinates of the cell | Minecraft world coordinates |
| `cell_x` / `cell_y` / `cell_z` | Offset from the anchor to the cell | Pattern axes (`cell_y` is positive upward; rotates with the machine) |

- On horizontal machines, `y = anchor world y + cell_y`, but on vertical machines the pattern's "up" points sideways. Use `y` rather than `cell_y` when you want world-level height bands.
- `cell_*` variables work only inside pattern `mappings` (they return `0` in recipe `amount` or `duration`).
- Any expression in `chance` is treated as non-deterministic even if it always returns `1.0`. For `structure` inputs, omit `chance` or use the constant `1.0`.

```json
"mappings": {
  "X": { "block": "minecraft:iron_ore",
         "chance": "1 - sqrt(cell_x^2 + cell_y^2 + cell_z^2) / 8" }
}
```

| Desired Layout | Expression |
| :--- | :--- |
| Soften edges | `"chance": "1 - sqrt(cell_x^2 + cell_y^2 + cell_z^2) / 8"` |
| Thinner above the anchor | `"chance": "1 - cell_y * 0.2"` (`cell_y` increases upward) |
| Rarer ores near the center | Write `weights` values using distance |
| Generate only below an altitude | `"chance": "y < 40 ? 1 : 0"` |
| Stripes or checkerboard | `"chance": "cell_x % 2"` |

### Distribution and Seeds

Because draws mix in each cell's world coordinates:

- Adjacent cells roll independently.
- Placing at two anchors in the same recipe produces different layouts at each spot.
- Repeated evaluations during the same run give the same result, while the next run produces a new layout.

### Making Clumps with `noise(scale)`

Because `chance` rolls independently per cell, varying probability by distance still produces uniform speckles. `noise(scale)` returns a smooth noise field where nearby coordinates share similar values, creating natural clumps.

> [!IMPORTANT]
> **Threshold `noise()` instead of passing it directly as a probability:**
>
> ```text
> "chance": "noise(8)"        ← Does not clump (smoothly varying speckle)
> "chance": "noise(8) > 0.5"  ← Forms clumps (returns 1 or 0 so clumps appear cleanly)
> ```
>
> Higher thresholds make smaller clumps; lower thresholds make larger ones.

```json
"mappings": {
  "X": { "block": "minecraft:iron_ore",
         "chance": "noise(6) > 0.45 ? 1 - sqrt(cell_x^2 + cell_y^2 + cell_z^2) / 8 : 0" }
}
```

- `scale` controls clump size. Larger values make smoother, bigger clumps; `1` disables interpolation and behaves like `random()`. Literal values below `1` cause a load error; expression results below `1` are clamped to `1`.
- One continuous noise field is shared across a single run, so clumps connect smoothly across multiple anchors (a new field is used on the next run).
- `noise()` clusters around `0.5` rather than uniformly (`noise(8) < 0.2` passes only a few percent of cells, not 20%). It does not guarantee a single connected clump, so test and tune in game.

---

## 3. Generating Shapes Automatically (`shape`)

Use `shape` instead of `layers` to generate a shape without painting layers by hand:

```json
{
  "name": "vein",
  "shape": { "type": "sphere", "radius": 8, "symbol": "X" },
  "mappings": {
    "X": { "block": "minecraft:iron_ore",
           "chance": "1 - sqrt(cell_x^2 + cell_y^2 + cell_z^2) / 8" }
  }
}
```

| Key | Type | Description |
| :--- | :--- | :--- |
| `type` | String | Shape type (currently `sphere` only) |
| `radius` | Number | Sphere radius (expressions not allowed) |
| `symbol` | String | Single character assigned to every cell (must exist in `mappings`) |
| `offset` | `[x, y, z]` | Offset of the shape center from the anchor along `cell_*` axes. Defaults to `[0, 0, 0]` |

- Spheres include every integer offset with `dx² + dy² + dz² <= radius²` (radius 0: 1 cell, 1: 7, 2: 33, 4: 257, 8: 2,109, 16: 17,077).
- Each pattern is capped at 20,000 cells (radius 16 fits; 17 exceeds the limit).
- Combining `shape` with `layers` or `anchor` causes a load error.
- Generated spheres are solid. To make a hollow shell, filter the interior with `chance` (for example, `"chance": "sqrt(cell_x^2 + cell_y^2 + cell_z^2) > 7"`).

> [!IMPORTANT]
> **Output patterns need `offset`.** Without `offset`, the sphere centers on the machine block named by the recipe. Because outputs refuse to overwrite the machine itself, no valid anchor exists and the recipe never starts. Remember that `cell_*` is measured from the anchor, so subtract `offset` when computing distance from the sphere's center:
>
> ```json
> "shape": { "type": "sphere", "radius": 3, "symbol": "X", "offset": [0, 5, 0] },
> "mappings": { "X": { "block": "minecraft:iron_ore",
>                      "chance": "1 - sqrt(cell_x^2 + (cell_y - 5)^2 + cell_z^2) / 3" } }
> ```

> [!WARNING]
> **`radius` does not accept expressions.** To scale size by tier, generate at the maximum radius and cut it with `chance` (for example, `"chance": "sqrt(cell_x^2 + cell_y^2 + cell_z^2) <= tier"`).

---

## 4. Placement Rules (Anchor, Facing, and Bounds)

### Anchor

The recipe names a structure symbol on the machine. Each block recorded for that symbol is a candidate spot where the pattern's anchor cell aligns.

- Because the anchor can sit inside the pattern, you can center a 3×3×3 pattern on a pedestal.
- If neither `anchor` nor `Q` is present, the pattern aligns by its corner after rotating to the machine's facing (on horizontal machines, rows are read in reverse, so this is the first cell of the last row of the first layer).
- If `anchor` specifies a character absent from `layers`, loading fails instead of falling back to the corner.

### Facing and Bounds

- Patterns have no `defaultFacing` of their own; they rotate with the calling machine so their relative orientation stays constant. Because horizontal and vertical machines map axes differently, define patterns in the same orientation as the machine that uses them.
- Patterns are not restricted to the machine's bounding box; cells extending outside the machine are checked and placed normally.

---

## 5. Referencing from Recipes

```json
{
  "name": "Altar core",
  "inputs": [
    { "type": "structure", "pattern": "altar_core", "symbol": "P", "consume": true }
  ],
  "outputs": [
    { "type": "structure", "pattern": "altar_spent", "symbol": "P" }
  ]
}
```

### Basic Keys

| Key | Meaning |
| :--- | :--- |
| `pattern` | Pattern `name`. Unknown names still load and log a warning in `logs/latest.log` |
| `symbol` | Machine structure symbol used as the anchor spot |
| `consume` | Inputs only. Removes the entire matched arrangement when the recipe starts |
| `optional` | Allows the recipe to start and finish even if the entry cannot be satisfied |

### Advanced Keys

| Key | Meaning |
| :--- | :--- |
| `amount` | Number of anchor spots required to match or place (default: `1`; accepts expressions) |
| `index` | Targets only ports with this port index |
| `perTick` | Checks or places every tick while running |
| `pick` | Outputs only. How to choose spots when more valid spots exist than `amount`: `"first"` (default, in recorded symbol order) or `"random"` |

### Input and Output Behavior

- **Inputs**: An anchor spot counts as a match only when every cell matches completely (partial matches do not count). Enabling `consume` removes the entire matched arrangement.
- **Outputs**: Overwrites existing blocks on every cell, including air cells (add a `structure` input beforehand if you only want to run over specific existing blocks).
- **Machine protection**: Any anchor spot where even one cell overlaps a block belonging to the formed machine is excluded. If fewer than `amount` valid spots remain, the recipe does not start.

### Controlling Placement Spots (Positioning and `pick`)

A structure symbol often covers multiple blocks (such as an entire floor marked `F`). Output placement automatically picks from valid spots that do not collide with the machine (with the default `"pick": "first"`, in the order recorded during structure formation).

#### Limiting Placement to One Spot

The simplest approach is to give the single anchor block its own symbol in the structure (for example, `P` only at the center of a pedestal).

If the whole floor shares `F`, design the pattern at a **size that fits in only one spot without colliding with the machine's walls**:

```text
Example of a 3×3 floor (F) surrounded by walls (W):
  W W W W W
  W F F F W
  W F F F W   ← A 3×3 pattern anchored at its center collides with W on edge F cells,
  W F F F W     leaving only the center F as a valid spot
  W W W W W
```

With a smaller pattern, an input might match where the player built it (for example, bottom-right) while the output writes to the first valid spot (top-left). Sizing both input and output so only one spot fits guarantees in-place transformation.

#### Picking a Random Spot (`pick`)

To place randomly across a wide floor, set `"pick": "random"` on the output:

```json
{ "type": "structure", "pattern": "meteor", "symbol": "F", "amount": 1, "pick": "random" }
```

The machine collects all valid non-colliding spots and draws `amount` spots without replacement (if fewer than `amount` exist, the recipe does not start, matching `"first"`). Because selection uses the machine's run seed, repeated checks during one run (including `perTick` outputs) pick the same spot, and the next run picks a new one.

### How Structure IO Appears in NEI

- Looking up a block in NEI shows both `block` outputs and any `structure` output whose pattern can place that block (including `weights` candidates, excluding air; blocks without metadata match all metadata values).
- Recipe pages show `structure` inputs and outputs as small 3D previews. Clicking one opens the pattern detail page in the "Structure IO" tab (rotating 3D view, dimensions, and block list). Cells with multiple candidates render their first candidate.
