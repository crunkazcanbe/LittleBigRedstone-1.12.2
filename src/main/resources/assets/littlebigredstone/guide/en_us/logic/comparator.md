@parent logic
@order 24
@icon item:littlebigredstone:comparator

# Comparator

{logic:comparator}

{recipe:littlebigredstone:comparator}

The comparator checks signal strengths. It compares each of its inputs against one value and turns on when the test passes for **all** of them, or for **any** of them, depending on the mode.

## Settings

- **Mode** - Any or All. Starts as All.
- **Comparison** - less or equal, equal, or greater or equal. Starts as equal.
- **Signal Strength (0 = Pass)** - 0 to 15. Starts at 0. The value to compare against.
- **Output Override (0 = Pass)** - 0 to 15. Starts at 0. What strength to send when on.
- **Inputs** - 1 to 10. Starts at 1. How many signals to check.

## What is compared

With **Signal Strength** set to 1 to 15, the inputs are compared against that fixed number. With it at 0 the piece gets one extra input at the top, **A**, and the other inputs are compared against whatever A carries. So a comparator with Inputs 1 and Signal Strength 0 has two ports and asks "is B equal to A?".

Example: Mode All, greater or equal, Signal Strength 8, Inputs 3: on only while all three inputs are at least 8.

## Output strength

With **Output Override** set, that number. At 0 (pass) it sends the value it compared against: the fixed Signal Strength or the strength on A.
