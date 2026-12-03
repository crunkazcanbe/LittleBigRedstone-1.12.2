@parent logic
@order 26
@icon item:littlebigredstone:t_flip_flop

# T Flip-Flop

{logic:t_flip_flop_off} {logic:t_flip_flop_on}

{recipe:littlebigredstone:t_flip_flop}

The T flip-flop remembers one bit. Each time its input **turns on**, the output flips: off becomes on, on becomes off. Holding the input on does nothing more; only the moment it switches on counts. This turns a button into an on/off switch. The icon lights up while the output is on.

## Settings

Nothing to set.

## Truth table

- input turns on, Q was off: Q turns on
- input turns on, Q was on: Q turns off
- anything else: Q stays the same

## Output strength

Analog: the strength of the signal that turned it on.
