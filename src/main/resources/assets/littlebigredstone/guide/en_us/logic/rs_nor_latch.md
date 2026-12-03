@parent logic
@order 27
@icon item:littlebigredstone:rs_nor_latch

# RS NOR Latch

{logic:rs_nor_latch_off} {logic:rs_nor_latch_on}

{recipe:littlebigredstone:rs_nor_latch}

The RS NOR latch remembers one bit using two inputs. The top input, **S** (set), turns the output on, and it stays on after S goes off. The bottom input, **R** (reset), turns the output off, and it stays off after R goes off. Think of it as a separate "on" button and "off" button. The icon lights up while the output is on.

## Settings

Nothing to set.

## Truth table

- S = 0, R = 0: Q keeps its last state
- S = 1, R = 0: Q = 1
- S = 0, R = 1: Q = 0
- S = 1, R = 1: Q = 0 (reset wins)

## Output strength

Analog: the strength on S while it was setting the latch.
