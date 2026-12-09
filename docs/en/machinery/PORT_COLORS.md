# Port Colours

Paint a machine's ports and **only ports of the same colour are treated as one group**.
One machine can then hold several lines that take material independently.

## Related Documentation

- [DIY Multiblock! Documentation](./INDEX.md)
- [Recipe JSON Format](../recipes/JSON_FORMAT.md)

---

## 1. Overview

For managing several kinds of recipe through one machine.

- Material put in a red port comes out of a red port
- Material put in a blue port comes out of a blue port
- Red and blue never combine to satisfy one recipe
- Only one recipe runs at a time; this is not parallel processing.

## 2. Painting

| Action | Result |
|---|---|
| **Right-click a port with a dye** | Paints it that colour (consumes the dye) |
| **Right-click with a bucket of water** | Washes the colour off (the water is not used up) |
| **Shift + Right-click with AE2's Color Applicator** | Paints |
| **Right-click with IC2's Painter** | Paints |
| **Right-click with the Port Painter** | Paints with the painter's colour, spending its stored dye, or washes when the painter holds washing; sneak to wash |
| **Right-click the air with the Port Painter** | Opens a grid of the sixteen colours and washing; a click picks one |

The Port Painter is crafted from red, green and blue dye over an iron ingot and a stick.

The painter stores up to 25000 mB of dye for each of the sixteen colours and spends 25 mB of the colour per paint. When it runs short, it takes one dye of that colour from your inventory and adds 200 mB, so one dye paints eight times. It also takes dye fluid (sixteen fluids, `dye_white` to `dye_black`): fill it from a machine or tank that fills fluid containers, and the fluid goes into its colour's store. The example Dye Mixer makes 200 mB of a colour's dye fluid from one dye of that colour and 200 mB of water. Washing, painting a block that already has the colour, and creative mode spend nothing. The colour grid's tooltips show what each colour has left.

The three amounts are settings in `config/diymultiblock/modular.cfg`: `painterDyeCapacity` (mB per colour, default 25000), `painterDyePerPaint` (mB per paint, default 25; 0 paints for free) and `painterDyePerDyeItem` (mB a dye item adds, default 200). The Dye Mixer's recipes are JSON and do not follow `painterDyePerDyeItem`; change `recipes/dye_mixer.json` to match.

It also paints other mods' blocks that IC2's Painter or AE2's Color Applicator can paint, such as AE2 and IC2 cables. It cannot paint ProjectRed wires. Washing an IC2 cable makes it plain; IC2 counts black as plain, so painting one black does the same.
It also paints wool, carpet, stained glass, stained glass panes, stained hardened clay, and Et Futurum's concrete and concrete powder, and dyes plain glass, glass panes and hardened clay. Washing turns stained glass, panes and clay back to plain; carpet, wool and concrete have no plain form and keep their colour.

Holding neither a dye nor a water bucket, right-clicking opens the GUI as before.
Painting a port the colour it already is consumes no dye.

The colour also shows in the WAILA tooltip.

> [!NOTE]
> External block ports cannot be painted yet.
> They count as unpainted, so by the rules below every colour shares them.

## 3. How ports are grouped, and the order groups are checked

| # | Rule |
|---|---|
| 1 | A painted port belongs to its own colour's group |
| 2 | An unpainted port belongs to every colour's group |
| 3 | Groups are looked at in metadata order, that is white → orange → magenta → light blue → yellow → lime → pink → gray → light gray → cyan → purple → blue → brown → green → red → black |
| 4 | The group of unpainted ports only comes last |
| 5 | The controller itself belongs to every group, whatever its colour |

For example, this arrangement gives:

```
red ports:  item in, item out
blue ports: item in, item out
unpainted:  one energy input

-> red group  = red in, red out, the unpainted energy hatch
-> blue group = blue in, blue out, the unpainted energy hatch
```

Material in an unpainted input port is visible to every colour.

## 4. How a recipe is chosen

Groups are tried in order, and the first recipe that both matches and has room for its
output runs.

> [!NOTE]
> A group whose output is blocked is skipped.
> A full red output tank does not hold blue back.

When no group can run, the GUI shows the error from the first group, in the order above, that had a recipe it could not run (for example because its output is full).

## 5. Tips

Breaking a port does not lose its colour.

Colour is a separate axis from ordered port positions (the mapping key `index` in structure JSON).
The index is read within a colour's group, so both work at once.
