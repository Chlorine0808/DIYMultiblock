# Fluid and Gas Ports

What the fluid and gas ports hold and how containers move in and out of them.

---

## 1. Container slots

Every fluid and gas port has two container slots on the left of its GUI: the **in slot** above and
the **out slot** below.

| Port | Put in the in slot | Comes out in the out slot |
|---|---|---|
| Input port | Full containers | The emptied containers |
| Output port | Empty containers | The filled containers |

- Both slots take a whole stack. The port handles one container every 5 ticks.
- A container moves its **whole contents or nothing**. An input port waits while its tank has no
  room for all of a container; an output port waits until its tank holds a full container's worth.
  A gas item's transfer rate does not matter: it is emptied or filled in one step.
- An output port only fills empty containers, and an input port only empties full ones. A full container in an output port's in slot, or an empty one in an input port's in slot, stays where it is.
- Clicking a tank in the GUI with a container on the cursor works on the same terms, for single and multi ports alike. A bucket moves a whole 1,000 mB or nothing: it pours only into a tank with room for all of it, and fills only from a tank that holds 1,000 mB or more. A container that holds more, such as a canister, moves as much as fits.
- When the out slot is full, or holds something else, the port waits. A filled bucket does not
  stack, so an output port fills the next bucket only after the last one is taken out.
- Hoppers and other item pipes put containers into the in slot and take them from the out slot.
  Nothing can be put into the out slot.
- Breaking the port drops what is in both slots.
- Fluid ports take buckets and other containers registered with Forge, and cells and tanks that
  hold fluid themselves (`IFluidContainerItem`). Gas ports take Mekanism gas items (`IGasItem`),
  such as the fluid canister and Mekanism's gas tanks.
- The ME fluid output port has no container slots; its fluid goes to the ME network.
- A gas port saved before the out slot existed keeps its single item in the in slot.

## 2. Multi fluid and gas ports

A multi fluid port holds several fluids in one block, one fluid to a tank; a multi gas port does the
same for gases. They are blocks of their own; the single ports still hold one fluid or one gas.

| Block | Tanks |
|---|---|
| `diymultiblock:fluid_input_x<N>` / `diymultiblock:fluid_output_x<N>` | N, one block for each count in the config |
| `diymultiblock:gas_input_x<N>` / `diymultiblock:gas_output_x<N>` | The same; only with Mekanism |

- The metadata is the tier, as for the other ports. Each tank holds what the single port of the same
  tier holds; a tier 3 port with 4 tanks holds 4 × 16,000 mB.
- A structure maps them like any port, for example `"F": { "blocks": ["diymultiblock:fluid_input_x4:*"] }`.
  They count as fluid or gas ports for the `fluidInput`, `fluidOutput`, `gasInput` and `gasOutput`
  requirements.
- Fluid or gas coming in first tops up the tanks that already hold it, then takes an empty tank. One
  kind may fill several tanks; two kinds never share a tank.
- A recipe draws a fluid or gas from every tank that holds it, and puts each output into tanks the
  same way. A gas input without a `gas` name takes whatever the first tank holding anything holds.
- In an output port's GUI, click a tank (with an empty hand, for a fluid tank) to pick the tank its
  containers fill from.
  The picked tank is framed in gold. With no tank picked, or the picked tank empty, containers fill
  from the first tank that holds anything. Mekanism tubes draw from the picked tank in the same way;
  fluid pipes drain the first tank holding anything. Gas tanks show as bars; hover one for its gas and amount.
- Crafting: a port of N tanks is the port of the next smaller count and the single ports (fluid or
  gas) that make up the difference, all of one tier, shapeless (with the default counts, 4 tanks = the 2-tank port +
  2 single ports). A step that would take more than nine items has no recipe.

### Config

`multiPortTankCounts` in `config/diymultiblock/modular.cfg` lists the tank counts, one input and one
output block each for fluid and for gas. The default is `1,2,4,6,8,16`; counts outside 1 to 16 are dropped and at most 8 are
kept. The game must restart for a change. **A count taken out of the list removes its blocks from
worlds**, along with what they hold.
