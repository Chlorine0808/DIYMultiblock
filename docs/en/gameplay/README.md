# Player Guide

This guide covers the basic controls for building and running multiblock machines in game, along with how to use the included tools.

## Related Documentation

- [Ports](./ports.md)
- [Port Colors](./port-colors.md)
- [Documentation Home](../README.md)

---

## 1. Building Machines and Blueprints

A multiblock machine runs once you build its structure around a Machine Controller. Use a **Blueprint** to preview the structure or build it automatically.

### Basic Blueprint Controls

| Action | Result |
|---|---|
| Right-click a controller | Shows the structure hologram |
| `Shift + Right-click` a controller | Builds the structure automatically using blocks in your inventory |
| Right-click in the air | Opens the configuration screen (choose tiers, repeat layer counts, and modules, saved on the Blueprint) |

If the structure contains water or lava, the automatic build uses filled buckets and gives the empty ones back. Any missing blocks are reported in chat.

### Getting Blueprints (Example Machines)

A machine runs only with its Blueprint in the slot of the controller's GUI. In Survival mode, craft Blueprints using the Blueprint Maker, one of the example machines.

1. In a crafting table, place a feather, blue dye (such as lapis lazuli), and paper in the middle column, from top to bottom. This crafts a Blueprint Maker Blueprint.
2. Build the Blueprint Maker, then insert one each of paper, blue dye, a feather, and a marker item. The marker decides which Blueprint you get. No power is needed, and the marker is not used up.

| Blueprint | Marker |
|---|---|
| Generator | Furnace |
| Assembler | Crafting Table |
| Pressurized Crusher | Piston |
| Metal Former | Block of Iron |
| Ore Transformer | Iron Pickaxe |
| Phased Alloy Forge | Bricks (block) |
| Tall Smelter | Glass |
| Dye Mixer | Cauldron |
| Spatial Shifter | Ender Pearl |

### First Power (Generator)

The Generator burns coal, charcoal, or blocks of coal. The material of its walls and chimney sets the output. If you mix materials, the lowest one counts.

| Material | Output |
|---|---|
| Sandstone | 32 RF/t |
| Stone Bricks | 50 RF/t |
| Bricks | 80 RF/t |
| Nether Brick | 160 RF/t |

- Place an Energy Output Port next to another machine's Energy Input Port to send power without cables.
- A port opens only on the side facing you when placed. If the touching sides are not both open, open them with the Wrench.
- Burning pauses while the output ports are full, so no fuel is wasted.

---

## 2. Tools

### Using the Wrench

1. `Shift + Right-click` a controller to link the Wrench.
2. Right-click in the air to choose a port type (item, fluid, energy, and so on). `Shift + Right-click` in the air cycles backward.
3. `Shift + Right-click` a position that allows external connections to cycle that type's IO mode (Input / Output / Both / None). The setting is per type at that position, not per side.
   - Ports whose IO direction is pinned by the structure cannot be changed.
4. A normal right-click cycles the clicked side of this mod's own ports (left-click cycles backward). Clicking the center of a face targets that side, clicking near an edge targets the adjacent side, and clicking near a corner targets the opposite side.

### Using the Structure Wand

1. Right-click the start block to set Position 1.
2. `Shift + Right-click` the end block to set Position 2 and prepare the scan. The area can hold up to 1,000,000 blocks.
3. Run `/dmb wand save <name>` to save the scanned area as a machine definition.
