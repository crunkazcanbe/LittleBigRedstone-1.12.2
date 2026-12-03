@parent logic
@order 17
@icon item:littlebigredstone:or_gate

# OR Gate

{logic:or_gate}

{recipe:littlebigredstone:or_gate}

An OR gate is on when **at least one** input is on. It is the opposite of a [NOR Gate](nor_gate).

This is the tidy way to merge several wires into one signal before it goes on to the next piece.

## Settings

- **Inputs** - 2 to 10. Starts at 2. You can also hover the gate in the [editor](../microchip_editor) and press **+** / **-** or use the mouse wheel.

## Truth table

With two inputs (more inputs follow the same rule):

- A = 0, B = 0: Q = 0
- A = 1, B = 0: Q = 1
- A = 0, B = 1: Q = 1
- A = 1, B = 1: Q = 1

## Output strength

Analog: the strongest of its inputs.
