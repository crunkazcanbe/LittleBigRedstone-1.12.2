@icon logic:and_gate
@order 4

# Logic

Logic pieces are the parts you build circuits from. Start with the [Introduction to Logic](logic/introduction), then pick any piece below.

{logic:debugger} {logic:io_input} {logic:reader} {logic:tag} {logic:battery} {logic:not_gate} {logic:and_gate} {logic:nand_gate} {logic:or_gate} {logic:nor_gate} {logic:xor_gate} {logic:sequencer} {logic:pulse_throttler} {logic:selector} {logic:randomizer} {logic:comparator} {logic:calculator_addition} {logic:t_flip_flop_off} {logic:rs_nor_latch_off}

## Talking to the world

- [I/O Port](logic/io) - redstone in and out through the chip's sides.
- [Reader](logic/reader) - how full the block next to the chip is.
- [Tag](logic/tag) - wireless signals between chips.
- [Battery](logic/battery) - a constant signal.

## Gates

- [NOT Gate](logic/not_gate), [AND Gate](logic/and_gate), [NAND Gate](logic/nand_gate)
- [OR Gate](logic/or_gate), [NOR Gate](logic/nor_gate), [XOR Gate](logic/xor_gate)

## Timing

- [Sequencer](logic/sequencer) - delays and counting.
- [Pulse Throttler](logic/pulse_throttler) - turns any signal into a pulse of a set length.

## Choosing and math

- [Selector](logic/selector), [Randomizer](logic/randomizer), [Comparator](logic/comparator), [Calculator](logic/calculator)

## Memory

- [T Flip-Flop](logic/t_flip_flop), [RS NOR Latch](logic/rs_nor_latch)

## Tools

- [Debugger](logic/debugger) - shows the order pieces run in.
