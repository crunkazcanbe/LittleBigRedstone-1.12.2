@parent logic
@order 10
@icon item:littlebigredstone:io

# I/O Port

{logic:io_input} {logic:io_output}

{recipe:littlebigredstone:io}

The I/O port is the door between your circuit and the world. In **Input** mode it reads the redstone power arriving at one side of the [Microchip](../microchips). In **Output** mode it sends power out of one side. A small letter in the corner of the piece shows its side.

## Settings

- **Mode** - Input or Output. Starts as Input.
- **Direction** - Down, Up, North, South, West or East. Starts as North.
- **Signal strength** - 0 to 15. Starts at 1. In Input mode it is at least 1.
- **Comparison (input)** - less or equal, equal, or greater or equal. Starts as greater or equal.
- **Power (output)** - Weak or Strong. Starts as Weak.

## Input mode

The port measures the power coming into its side and compares it with **Signal strength** using **Comparison**. If the test passes, its output carries the measured power; if not, it is off. With the defaults (1 and greater or equal) it simply passes on any power at all. Set it to greater or equal 10 to react only to strong signals, or equal 15 to react to exactly 15.

## Output mode

When its input is on, the port powers its side. With **Signal strength** 0 it sends whatever strength it receives; with 1 to 15 it always sends that strength. **Weak** power works like a lever's side: it powers dust, lamps and pistons next to the chip. **Strong** power also powers the block in front of that side, the way a repeater does, so redstone on the far side of that block reacts too.

## One side, one job

A side can be read or written, not both. If one port reads a side and another writes the same side, both turn red with a warning sign and stop working until you change one. Several ports may read the same side, and several may write the same side.

## Quick keys

Hover over the port (or select it) in the [editor](../microchip_editor): **S** next side, **I** input/output, **+**/**-** strength, **P** weak/strong, **M** next comparison. Switching to Output with **I** sets the strength to 0 so the port passes signals through unchanged.

## Output strength

Analog: in Input mode the measured power; in Output mode the received signal or the set strength.
