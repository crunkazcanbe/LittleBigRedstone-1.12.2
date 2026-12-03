@parent logic
@order 22
@icon item:littlebigredstone:selector

# Selector

{logic:selector}

{recipe:littlebigredstone:selector}

A selector has several outputs and exactly one of them is **selected** at any time. It starts with the top output. Its inputs decide which output is selected, and the choice stays until an input changes it.

## Settings

- **Mode** - Counter or Setter. Starts as Counter.
- **Outputs** - 2 to 10. Starts at 2.
- **Pass Signal** - On or Off. Starts On.

## Counter mode

There are two inputs. While the top input is on, the selection moves **up** one output each tick (from the top it wraps round to the bottom). While the bottom input is on, it moves **down** one (from the bottom back to the top). Because it moves every tick, feed it one-tick pulses from a [Pulse Throttler](pulse_throttler) to step exactly once per press.

## Setter mode

There is one input for every output. Turning an input on selects the output next to it. If several are on at once, the lowest one wins.

## Output strength

With **Pass Signal** on, the selected output carries the strength of the input that last moved or set it (in Counter mode the stronger of the two). With it off, the selected output sends its position instead: 1 for the top output, 2 for the next, and so on. That makes it easy to read the selection with a [Comparator](comparator).
