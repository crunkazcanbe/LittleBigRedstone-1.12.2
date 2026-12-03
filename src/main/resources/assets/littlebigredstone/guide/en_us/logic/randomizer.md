@parent logic
@order 23
@icon item:littlebigredstone:randomizer

# Randomizer

{logic:randomizer}

{recipe:littlebigredstone:randomizer}

A randomizer has one input and one or more outputs. Every tick its input is on, it rolls the dice: with the chance you set, one output picked at random turns on, and every output has the same chance of being picked. At most one output is on at a time. When the input is off, all outputs are off.

Because it rolls again every tick, a long input gives a flickering result. Feed it a one-tick pulse from a [Pulse Throttler](pulse_throttler) to get exactly one roll per press, and catch the result with a [T Flip-Flop](t_flip_flop) or [RS NOR Latch](rs_nor_latch) if you need it to stay.

## Settings

- **Outputs** - 1 to 10. Starts at 1.
- **Chance (%)** - 1 to 100. Starts at 100, which means an output is on every tick the input is on. With 1 output and 50%, it is a coin flip.

## Output strength

Analog: the strength of the input.
