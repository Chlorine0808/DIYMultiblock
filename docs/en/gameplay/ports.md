# Ports

This guide explains the container slots on fluid and gas ports, AE2 ME output ports, and how multi-fluid and multi-gas ports store multiple substances in one block.

## Related Documentation

- [Player Guide](./README.md)
- [Port Colors](./port-colors.md)
- [Machine JSON Reference](../structures/format.md)

---

## 1. Container Slots

On the left side of every fluid and gas port GUI, two container slots sit vertically: **Container Input** on top and **Container Output** on the bottom.

| Port | Place in Container Input | Comes out of Container Output |
|---|---|---|
| Input port | Filled containers | Emptied containers |
| Output port | Empty containers | Filled containers |

### Behavior Rules

- **All-or-nothing transfer**: A container transfers its entire contents or nothing. An input port waits until its tank has room for the whole container, and an output port waits until its tank holds enough to fill one container.
- **One-way handling**: Input ports only empty containers, and output ports only fill them. Placing a full container in an output port's Container Input slot, or an empty container in an input port's Container Input slot, leaves it untouched.
- **Direct clicks in the GUI**: Clicking a tank with a container on your cursor transfers directly on any single/multi or input/output port (buckets and similar all-or-nothing containers transfer a full unit; canisters and cells transfer as much as possible).

### Supported Containers

- **Fluid ports**: Buckets and other Forge-registered fluid containers, plus cells and tanks implementing `IFluidContainerItem`.
- **Gas ports**: Fluid Canisters, Mekanism gas tanks, and other `IGasItem` containers.

---

## 2. ME Output Ports (AE2 Integration)

- **ME Fluid Output Port**: Has no container slots; fluids output directly to the ME network. While the ME network is down (no power or disconnected cable), the fluid stays in the tank, and once the tank is full, the machine waits. Breaking the port loses any fluid the network could not accept.
- **ME Item Output Port**: A right-click opens the same GUI as the item output port, where you can see and take what is in its slots. While the ME network is down, the items stay in the slots, and once the slots are full, the machine waits. WAILA shows the ME link state and the slot contents (the first 8 entries).
- **How much an ME output port takes at once**: While linked to an ME network, the port takes an output of any size in one go, whatever its slots or tank hold, and sends it to the network. Whatever cannot be sent because the ME storage is full or the network is short of power waits inside the port (WAILA shows it, and it is saved with the world). Until that is gone, the port takes no further output and the machine waits for output space.
- **Breaking an ME item output port while items wait in it**: Up to 512 stacks drop on the spot, and the rest stays in the port's item. Placing that port again brings it back.

---

## 3. Multi-Fluid and Multi-Gas Ports

A multi port holds multiple independent tanks inside a single block (one substance per tank).

### Capacity, Block IDs, and Machine Definitions

- Block IDs depend on the tank count `<N>`: `diymultiblock:fluid_input_x<N>`, `diymultiblock:fluid_output_x<N>`, `diymultiblock:gas_input_x<N>`, and `diymultiblock:gas_output_x<N>` (gas variants exist only when Mekanism is installed).
- Metadata represents the tier, like other ports. Each tank has the same capacity as a single port of that tier (for example, Tier 3 with 4 tanks holds `4 × 16,000 mB`).
- Mapped and counted in machine JSON just like regular fluid or gas ports (see [Machine JSON Reference](../structures/format.md)).

### Filling and Draining Rules

- **Insertion and recipes**: Incoming fluid or gas tops up tanks that already hold the same substance first, then uses an empty tank. One substance may span multiple tanks. Recipe inputs draw from every tank holding that substance; a gas input without a `gas` name consumes from the first non-empty tank.
- **Selecting an output tank**: Click a tank in an output port's GUI to select which tank fills containers; the selected tank gets a gold border. If no tank is selected or the selected tank is empty, the port uses the first non-empty tank. Mekanism tubes and regular fluid pipes also extract from the selected tank (pipes requesting a specific fluid extract from that fluid's tank).

### Crafting

Multi ports are crafted shapelessly from single ports of the same tier. The smallest tank count in `multiPortTankCounts` takes that many single ports; each larger one takes the port of the next smaller count plus a single port for each extra tank (with the defaults, a 4-tank port is a 2-tank port and 2 single ports). A step that would need more than 9 ingredients has no recipe.

---

## 4. Configuration

Set `multiPortTankCounts` in `config/diymultiblock/general.cfg` to a comma-separated list of tank counts to generate.

- **Default**: `1,2,4,6,8,16`
- **Limits**: Numbers outside 1–16 are ignored, and at most 8 distinct counts are enabled.
- **Takes effect**: After restarting the game.

> [!CAUTION]
> **Removing a tank count from `multiPortTankCounts` deletes those port blocks from existing worlds along with their stored fluids or gases.** Be careful when changing this setting on existing worlds.
