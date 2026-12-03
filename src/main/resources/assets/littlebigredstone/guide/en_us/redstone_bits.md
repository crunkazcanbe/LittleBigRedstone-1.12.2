@icon item:littlebigredstone:redstone_bit
@order 3

# Redstone Bits and Wires

{recipe:littlebigredstone:redstone_bit} {recipe:littlebigredstone:redstone_circuit_board}

**Redstone bits** are tiny pieces of redstone dust. Four dust make eight bits. Every wire inside a [Microchip](microchips) costs one bit, and many [logic pieces](logic) are crafted from them.

The **Redstone Circuit Board** is the heart of every microchip recipe. It is made from stone, diamonds, redstone and nether quartz.

## Ports

The small square dots on the sides of a piece are its **ports**. Inputs are always on the left, outputs on the right. A lit output dot means that output is on.

## Making a wire

- Left-click an output dot. A white line follows your mouse.
- Left-click an input dot on another piece. The wire is made and one bit is used.
- Click anywhere else to cancel. No bit is used until the wire is finished.

A piece cannot be wired to itself. One output can feed as many wires as you like. Each input takes only one wire. To combine several signals, run them into an [OR Gate](logic/or_gate) first.

## Removing wires

Right-click an input dot to remove the wires going into it, or right-click an output dot to remove the wires coming out of it. You get the bits back.

## Signal strength

Wires carry a strength from 0 to 15, just like redstone dust. 0 is off, anything from 1 to 15 is on. Wires do not lose strength over distance. Lit wires are bright red, unlit ones dark red.
