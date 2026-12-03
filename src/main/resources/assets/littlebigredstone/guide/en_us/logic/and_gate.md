@parent logic
@order 15
@icon item:littlebigredstone:and_gate

# AND Gate

{logic:and_gate}

{recipe:littlebigredstone:and_gate}

An AND gate is on only when **every** input is on. One off input is enough to keep it off. It is the opposite of a [NAND Gate](nand_gate).

Use it when several things must all be true, like "door closed **and** button pressed".

## Settings

- **Inputs** - 2 to 10. Starts at 2. You can also hover the gate in the [editor](../microchip_editor) and press **+** / **-** or use the mouse wheel.

## Truth table

With two inputs (more inputs follow the same rule):

- A = 0, B = 0: Q = 0
- A = 1, B = 0: Q = 0
- A = 0, B = 1: Q = 0
- A = 1, B = 1: Q = 1

## Output strength

Analog: the strongest of its inputs.
