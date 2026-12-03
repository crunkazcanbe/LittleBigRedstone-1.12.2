@parent logic
@order 25
@icon item:littlebigredstone:calculator

# Calculator

{logic:calculator_addition} {logic:calculator_subtraction}

{recipe:littlebigredstone:calculator}

The calculator does sums with signal strengths. In **Addition** mode it adds all its inputs together. In **Subtraction** mode it starts with the top input, A, and takes away every input below it. The icon shows a plus or a minus.

The answer is kept between 0 and 15: 9 + 9 gives 15, and 4 - 10 gives 0 (off), because a signal can never go below zero. The order of the inputs only matters when subtracting.

## Settings

- **Mode** - Addition or Subtraction. Starts as Addition.
- **Inputs** - 2 to 10. Starts at 2.

Tip: with a [Battery](battery) on one input you can add or take away a fixed amount, for example to make a signal three steps weaker.

## Output strength

Analog: the result of the sum.
