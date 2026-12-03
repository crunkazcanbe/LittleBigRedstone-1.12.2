@parent logic
@order 21
@icon item:littlebigredstone:pulse_throttler

# Pulse Throttler

{logic:pulse_throttler}

{recipe:littlebigredstone:pulse_throttler}

The pulse throttler turns any signal into a pulse of exactly the length you want. When its input turns on, the output turns on for **Duration** ticks and then off, no matter how long or short the input was. A new pulse only starts after the input has turned off and on again.

With the starting settings it turns every signal into a one-tick pulse, which is what many other pieces want: a [Selector](selector) steps once, a [Sequencer](sequencer) in Counter mode counts once.

## Settings

- **Duration (ticks, 0 = Indefinite)** - 0 to 1200. Starts at 1. With 0 there is no time limit: the output simply follows the input.
- **Signal Strength (0 = Pass)** - 0 to 15. Starts at 0, which keeps the strength the pulse started with. 1 to 15 always sends that strength.

## Output strength

Analog: the strength the input had when the pulse began, or the set strength.
