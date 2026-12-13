# DIY Multiblock! Documentation

Technical documentation for DIY Multiblock!.
It is split into structures, recipes and machines, with what each document covers and who it is for.
Write the JSON and lang files in `config/diymultiblock/` in UTF-8. The mod reads and writes them as UTF-8 whatever the system's charset is.

---

## 1. Structures

#### [JSON Format](../structures/JSON_FORMAT.md)
The JSON format for defining multiblock structures.

#### [Structure IO](../structures/STRUCTURE_IO.md)
Using a whole arrangement of blocks as one recipe input or output.

## 2. Recipes

#### [JSON Format](../recipes/JSON_FORMAT.md)
The JSON format for defining recipes.

#### [Conditions](../recipes/CONDITIONS.md)
What decides whether a recipe runs or stops.

#### [Decorators](../recipes/DECORATORS.md)
Chance, bonus output, catalysts.

#### [Recipe Capture](../recipes/RECIPE_CAPTURE.md)
Building a recipe from the ports of a formed machine with `/dmb recipe`.

#### [Expression Reference](../recipes/EXPRESSION_REFERENCE.md)
The list of variables and functions.

#### [Practical Examples](../recipes/EXPRESSION_EXAMPLES.md)
Usage by pattern.

### Expression system

The Dynamic Amount System (Expression System) is an expression system for varying recipe input and output amounts. It allows flexible recipe design that responds to machine state and world conditions.

**Main Features**:
- **Machine state**: energy, fluid, mana, gas, tier, progress and more
- **World conditions**: time, weather, moon phase, biome, elapsed days and more
- **Math functions**: trigonometry, logarithms, powers, random numbers
- **Branching**: the ternary operator and logical operators for more involved control

**Example**:
```json
{
  "name": "Coal by tier",
  "inputs": [
    { "item": "minecraft:coal", "amount": "tier * 10 + 5" }
  ],
  "outputs": [
    { "fluid": "steam", "amount": "energy_p * 1000" }
  ]
}
```

**Related Documentation**:
- [JSON Format: Dynamic amounts](../recipes/JSON_FORMAT.md#4-dynamic-amounts) - basic usage
- [Expression Reference](../recipes/EXPRESSION_REFERENCE.md) - the list of variables and functions
- [Practical Examples](../recipes/EXPRESSION_EXAMPLES.md) - usage by pattern

**Audience**: anyone building their own machine

## 3. Machines

#### [Machine Conditions](./MACHINE_CONDITIONS.md)
Conditions in a structure definition that stop the machine itself, whatever recipe it was going to run.

**Contents**:
- Writing them (array or single, asking about machine state with an expression)
- What happens when they break mid-recipe (`pause` / `abort`), and that `abort` gives nothing back

**Audience**: anyone building their own machine

#### [Machine Variables and Redstone Outputs](../structures/JSON_FORMAT.md#9-machine-variables-and-redstone-outputs)
Variables a machine keeps (`var('heat')`), assigned when a recipe starts or completes or every few
ticks, and a port that gives out a redstone signal decided by an expression.

**Audience**: anyone building their own machine

#### [Fluid and Gas Ports](./FLUID_GAS_PORTS.md)
The container slots of the fluid and gas ports, and the multi ports that hold several fluids or gases.

**Audience**: Players, Modpackers

#### [Port Colours](./PORT_COLORS.md)
Painting a machine's ports so that only ports of the same colour are treated as one group.

**Contents**:
- Painting
- How ports are grouped, and the order groups are checked
- How a recipe is chosen

**Audience**: Players, Modpackers

#### [Machine editor](./EDITOR.md)
A single HTML page for editing structures and recipes through forms.

#### [Registry dump](./REGISTRY_DUMP.md)
What `/dmb dump` writes to `config/diymultiblock/dump/` for the editor's ID completion.

**Audience**: editor users, Modpackers

#### [Multiplayer: the config check](./MULTIPLAYER.md)
Which files under `config/diymultiblock/` a client must share with the server, what a client sees when they
differ, and the `checkClientConfig` switch.

**Audience**: Modpackers, server admins

## 4. Renamed from OK Modular

#### [Renamed from OK Modular](./RENAME.md)
The old names and ids, how old ids in JSON files are read, and why worlds do not carry over.

**Audience**: anyone updating from OK Modular or OmoshiroiKamo's machinery
