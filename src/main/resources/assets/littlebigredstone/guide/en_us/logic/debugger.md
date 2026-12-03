@parent logic
@order 1
@icon item:littlebigredstone:debugger

# Debugger

{logic:debugger}

{recipe:littlebigredstone:debugger}

The debugger does no logic of its own and has no ports. Placing one anywhere on a [Microchip](../microchips) board turns on the editor's debug view:

- a yellow **#number** above each piece: its slot number on the chip;
- blue numbers below each piece: where it comes in the order the chip runs its pieces every tick (0 runs first). A piece can show more than one number.

This helps when a circuit reacts a tick later than you expect: a piece that runs before the piece feeding it only sees the new value on the next tick. Take the debugger off the board again to hide the numbers; one is enough.

## Settings

Nothing to set.

## Output strength

None; it has no outputs.
