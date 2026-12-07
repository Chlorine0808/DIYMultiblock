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
- When the out slot is full, or holds something else, the port waits.
- Hoppers and other item pipes put containers into the in slot and take them from the out slot.
  Nothing can be put into the out slot.
- Breaking the port drops what is in both slots.
- Fluid ports take buckets and other containers registered with Forge, and cells and tanks that
  hold fluid themselves (`IFluidContainerItem`). Gas ports take Mekanism gas items (`IGasItem`),
  such as the fluid canister and Mekanism's gas tanks.
- The ME fluid output port has no container slots; its fluid goes to the ME network.
- A gas port saved before the out slot existed keeps its single item in the in slot.
