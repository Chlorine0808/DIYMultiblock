# Port Colors

Painting a machine's ports groups them by color so that **only ports of the same color act as one group**.
This lets you run multiple independent material lines through a single machine.

## Related Documentation

- [Player Guide](./README.md)
- [Fluid and Gas Ports](./ports.md)
- [Recipe JSON Reference](../recipes/format.md)

---

## 1. Overview

Use port colors when you want to keep multiple recipes or material lines separate in the same machine.

- Materials placed in a red port output to a red port.
- Materials placed in a blue port output to a blue port.
- Materials in red and blue ports never mix to satisfy a recipe.

Only one recipe runs at a time; this is not parallel processing.

---

## 2. Painting and Washing Ports

| Action | Result |
|---|---|
| **Right-click a port with a dye** | Consumes 1 dye and paints the port |
| **Right-click a port with a water bucket** | Washes the color off |
| **`Shift + Right-click` with AE2's Color Applicator** | Paints the port |
| **Right-click with IC2's Painter** | Paints the port |
| **Right-click with the Port Painter** | Paints with the selected color; washes off when "Wash off" is selected or on `Shift + Right-click` |
| **Right-click in the air with the Port Painter** | Opens the color selection screen |

- Right-clicking without a dye or water bucket opens the port GUI as usual.
- Painting a port the color it already has consumes no dye.
- The painted color appears in WAILA tooltips and is preserved when you break and replace the port.

> [!NOTE]
> External block ports (such as vanilla chests) cannot be colored. They count as unpainted, so by the rules below every color group shares them.

### Port Painter Details

- **Storing and consuming dye**: The Port Painter stores dye internally and draws from its tanks. When a tank runs low, it automatically consumes 1 matching dye from your inventory to refill.
- **Liquid dye refilling**: The Port Painter accepts liquid dyes (`dye_white` to `dye_black`) and can be refilled by any machine or tank that fills fluid containers. The example Dye Mixer makes 200 mB of liquid dye from 1 dye and 200 mB of water.
- **No-cost actions**: Washing off, painting a block the same color, and painting in Creative mode consume no stored dye. However, if the internal tank holds less than the amount needed for one paint action, 1 matching dye from your inventory is consumed to refill it first, even if the block is already that color. Check remaining amounts in the tooltips of the color selection screen.
- **Config settings (`config/diymultiblock/general.cfg`)**:
  - `painterDyeCapacity`: Capacity per color (default `25000` mB)
  - `painterDyePerPaint`: Dye consumed per paint action (default `25` mB; `0` disables consumption)
  - `painterDyePerDyeItem`: Dye added per dye item (default `200` mB)

The Dye Mixer recipes are defined in JSON and do not automatically follow config changes. Edit `recipes/dye_mixer.json` if you want them to match.

### Painting Other Blocks

The Port Painter can also color the following blocks:

- **Other mods' cables**: Blocks paintable by IC2's Painter or AE2's Color Applicator (ProjectRed wires are not supported). Washing an IC2 cable resets it to plain (in IC2, black also counts as plain).
- **Vanilla and decorative blocks**: Wool, carpet, stained glass, stained glass panes, and similar blocks.

---

## 3. Group Rules and Evaluation Order

A set of ports grouped by color is called a **group**.

| # | Rule |
|---|---|
| 1 | A painted port belongs only to its own color group |
| 2 | An unpainted port belongs to every color group (shared) |
| 3 | Groups are evaluated in metadata order: White → Orange → Magenta → Light Blue → Yellow → Lime → Pink → Gray → Light Gray → Cyan → Purple → Blue → Brown → Green → Red → Black |
| 4 | The group of unpainted ports only is evaluated last |
| 5 | The controller itself belongs to every group regardless of color |

Example setup:

```text
Red ports:  Item Input, Item Output
Blue ports: Item Input, Item Output
Unpainted:  1 Energy Input

→ Red group  = Red Input, Red Output, Unpainted Energy
→ Blue group = Blue Input, Blue Output, Unpainted Energy
```

Materials and energy in unpainted input ports are available to every color group.

---

## 4. Recipe Selection and Port Indexing

- Groups are checked in evaluation order, and the first recipe whose conditions pass and whose outputs have room runs.
- A group whose output is full is skipped (for example, if the blue output tank is full, the red group still runs).
- If no group can run, the GUI displays the error from the first group in evaluation order that matched a recipe but could not run (such as output full).
- Port colors and port indexing (the `index` key in structure JSON mappings) are independent and work together; port indexes are evaluated within each color group.
