# Player Guide

This guide covers the basic controls for building and running multiblock machines in game, along with how to use the included tools.

## Related Documentation

- [Fluid and Gas Ports](./ports.md)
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
| Right-click in the air | Opens the configuration screen (choose tiers, repeat layer counts, and side structures) |

### Configuration Screen (Tiers, Layer Counts, and Side Structures)

Right-click in the air with a Blueprint to open the screen for choosing the build configuration.
The selected configuration is saved on the Blueprint and displayed in its tooltip.

---

## 2. Tools

### Using the Wrench

1. `Shift + Right-click` a controller to link the Wrench.
2. Right-click a port that allows external connections (`externalPorts`) to cycle that side's IO mode (Input / Output / Both / None).
   - Ports pinned by the structure with `inputOnly`, `outputOnly`, or `bothOnly` cannot be changed.

### Using the Structure Wand

1. Right-click the start block to set Position 1.
2. `Shift + Right-click` the end block to set Position 2 and prepare the scan.
3. Run `/dmb wand save <name>` to save the scanned area as a structure definition.
