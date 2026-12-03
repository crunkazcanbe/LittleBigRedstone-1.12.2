@parent logic
@order 0
@icon item:minecraft:book

# Introduction to Logic

A logic piece takes signals in on its left side, works something out, and sends signals out on its right side. You place pieces in the [Microchip Editor](../microchip_editor) and join them with [wires](../redstone_bits). Each piece is an item: craft it, carry it, and place it from the editor's palette.

## Signals

Every signal is a number from **0 to 15**, like redstone dust. 0 means off; 1 to 15 means on. Some pieces keep the strength of the signal that turned them on (an [OR Gate](or_gate) fed 9 puts out 9). Others only ever give **1** when on (a [NOT Gate](not_gate)). Each page says which kind the piece is, under **Output strength**.

## Inputs and outputs

Inputs are named in order from the top: **A**, **B**, **C** and so on. Pieces with more ports grow taller on the board so that every port has room.

## Truth tables

For gates, the pages list a small **truth table**: every on/off combination of the inputs and what the output does. 0 = off, 1 = on, Q = the output.

## Settings

Right-click a placed piece to change its settings. Every page below lists the settings with their range and starting value. Pieces with nothing to set say so.

You can also set a piece up **before** placing it: hold the item and right-click (pieces with nothing to set, like the NOT Gate, do nothing). The settings are stored in the item and its tooltip lists them. When you place that type from the editor while holding the set-up item, that item is used, settings and all.

A piece you take back off a board, or that drops when its chip is broken, keeps its settings and color too. To reset an item to the default settings, put it alone in a crafting grid. Its color stays.

## Order of work

Every game tick, the chip runs each piece once, in a fixed order worked out from the wires, so a piece normally sees fresh values from the pieces that feed it. A [Debugger](debugger) on the board shows that order.

## All pieces

{logic:debugger} {logic:io_input} {logic:reader} {logic:tag} {logic:battery} {logic:not_gate} {logic:and_gate} {logic:nand_gate} {logic:or_gate} {logic:nor_gate} {logic:xor_gate} {logic:sequencer} {logic:pulse_throttler} {logic:selector} {logic:randomizer} {logic:comparator} {logic:calculator_addition} {logic:t_flip_flop_off} {logic:rs_nor_latch_off}
