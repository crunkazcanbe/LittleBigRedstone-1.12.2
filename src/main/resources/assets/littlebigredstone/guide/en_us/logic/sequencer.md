@parent logic
@order 20
@icon item:littlebigredstone:sequencer

# Sequencer

{logic:sequencer}

{recipe:littlebigredstone:sequencer}

The sequencer is a timer, a bit like a repeater with a huge, exact delay. It is two grid squares wide. Inside it keeps a counter that goes from 0 up to the **Delay**. While the counter is full, the output is on.

There are 20 game ticks in one second, so a delay of 100 is 5 seconds.

## Settings

- **Mode** - Weak, Strong or Counter. Starts as Weak.
- **Delay (ticks)** - 1 to 1200 (one minute). Starts at 20.
- **Auto Reset** - Off or On. Starts Off.
- **Reset Port** - Off or On. Starts Off. Adds a second input below the first.

## Weak mode

Any on signal, even one tick long, starts the count. It keeps counting up on its own until it is full. Use this to delay a short pulse.

## Strong mode

The count goes up only while the input stays on, and goes back down while it is off. The output turns on only if the input was held on for the whole delay, and turns off as soon as the count drops. Use it to ignore short flickers.

## Counter mode

The count goes up each tick the input is on and never goes down by itself. Feed it single-tick pulses (from a [Pulse Throttler](pulse_throttler)) and it counts events: with Delay 5 it turns on at the fifth pulse.

## Resetting

Without **Auto Reset**, a full sequencer stays on until something resets it. With **Auto Reset**, it gives a single one-tick pulse when full and starts again from 0. A **Reset Port** input that is on sets the count back to 0 straight away, in any mode.

## Output strength

Analog: the strength of the last on signal that came into its first input.
