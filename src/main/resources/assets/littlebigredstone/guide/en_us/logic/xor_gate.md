@parent logic
@order 19
@icon item:littlebigredstone:xor_gate

# XOR Gate

{logic:xor_gate}

{recipe:littlebigredstone:xor_gate}

An XOR gate is on when an **odd** number of inputs are on (1, 3, 5...). With two inputs that means "exactly one of them": on when they differ, off when they match.

Handy for two-way light switches: flipping either lever changes the result.

## Settings

- **Inputs** - 2 to 10. Starts at 2. You can also hover the gate in the [editor](../microchip_editor) and press **+** / **-** or use the mouse wheel.

## Truth table

With two inputs (more inputs follow the same rule):

- A = 0, B = 0: Q = 0
- A = 1, B = 0: Q = 1
- A = 0, B = 1: Q = 1
- A = 1, B = 1: Q = 0

## Output strength

Analog: the strongest of its inputs, when on.
