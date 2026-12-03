@parent logic
@order 16
@icon item:littlebigredstone:nand_gate

# NAND Gate

{logic:nand_gate}

{recipe:littlebigredstone:nand_gate}

A NAND gate is off only when **every** input is on; in all other cases it is on. It is the opposite of an [AND Gate](and_gate).

Fun fact: you can build every other gate out of NAND gates alone.

## Settings

- **Inputs** - 2 to 10. Starts at 2. You can also hover the gate in the [editor](../microchip_editor) and press **+** / **-** or use the mouse wheel.

## Truth table

With two inputs (more inputs follow the same rule):

- A = 0, B = 0: Q = 1
- A = 1, B = 0: Q = 1
- A = 0, B = 1: Q = 1
- A = 1, B = 1: Q = 0

## Output strength

Boolean: only ever 1 when on.
