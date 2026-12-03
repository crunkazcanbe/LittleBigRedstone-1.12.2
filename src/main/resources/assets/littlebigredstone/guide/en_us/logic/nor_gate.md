@parent logic
@order 18
@icon item:littlebigredstone:nor_gate

# NOR Gate

{logic:nor_gate}

{recipe:littlebigredstone:nor_gate}

A NOR gate is on only when **no** input is on. Any single on input turns it off. It is the opposite of an [OR Gate](or_gate).

## Settings

- **Inputs** - 2 to 10. Starts at 2. You can also hover the gate in the [editor](../microchip_editor) and press **+** / **-** or use the mouse wheel.

## Truth table

With two inputs (more inputs follow the same rule):

- A = 0, B = 0: Q = 1
- A = 1, B = 0: Q = 0
- A = 0, B = 1: Q = 0
- A = 1, B = 1: Q = 0

## Output strength

Boolean: only ever 1 when on.
