# Machine Conditions

Conditions in a structure definition that stop the machine itself, whatever recipe it was going to run.
This document covers how to write them and what happens when they stop holding mid-recipe.

## Related Documentation

- [DIY Multiblock! Documentation](./INDEX.md)
- [Structure JSON Format](../structures/JSON_FORMAT.md)
- [Expression Reference](../recipes/EXPRESSION_REFERENCE.md)

---

## 1. Writing them

At the top level of a structure definition.

```json
{
  "name": "rain_collector",
  "conditions": [
    { "weather": "RAIN" }
  ],
  "layers": [ "..." ]
}
```

A single condition needs no array.

```json
"conditions": { "weather": "RAIN" }
```

The conditions available are the same ones a recipe's `conditions` accepts (weather, biome,
dimension, block, expressions, logical operators).
See [Recipe Conditions](../recipes/CONDITIONS.md) for details.

### The machine's own state counts too

An expression can ask about the machine itself.

```json
"conditions": [
  { "expression": "energy > 1000" }
]
```

For the names available see the [Expression Reference](../recipes/EXPRESSION_REFERENCE.md).

> [!IMPORTANT]
> **Conditions are joined with "AND".** One failure stops the machine.
> For "any one of these", wrap them in `or` explicitly.
>
> ```json
> "conditions": [ { "or": [ { "weather": "RAIN" }, { "weather": "THUNDER" } ] } ]
> ```

## 2. When they break mid-recipe — `conditionPolicy`

You can choose what happens when the conditions stop holding while a recipe is running.

| Value | Behaviour |
|---|---|
| `pause` (default) | Continues from where it stopped once the conditions hold again. Nothing already consumed is lost |
| `abort` | Throws the recipe away. **Inputs already consumed do not come back** |

```json
{
  "conditions": [ { "weather": "RAIN" } ],
  "conditionPolicy": "abort"
}
```

## 3. Tips

A condition that cannot be read is counted in the chat on `/diymultiblock reload` and listed, with the structure's name, in `structures/errors.txt` and the editor's error list. Only that condition is dropped: the structure still registers and runs on the conditions that could be read.

**A condition the loader cannot read is dropped, not kept as always-false.** A misspelled condition therefore loosens the gate: the machine runs with fewer conditions than you wrote. Check the log for "Dropping a machine condition". An unknown `conditionPolicy` value falls back to `pause` with a warning.

### The condition text is worded by each client

The server sends the condition shown in the GUI as lang keys and values, and each client
translates it into its own language. A condition can carry its own `"description"`, and one
that starts with `@` is a lang key from your own `config/diymultiblock/lang/` files. See
[The text a player sees](../recipes/CONDITIONS.md#5-the-text-a-player-sees).
