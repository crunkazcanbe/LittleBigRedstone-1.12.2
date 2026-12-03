@icon item:minecraft:crafting_table
@order 2

# The Microchip Editor

Right-click a [Microchip](microchips) to open its editor. On the left is the **palette**: one slot for every [logic piece](logic/introduction), with how many you are carrying. Below it is your count of [Redstone Bits](redstone_bits). On the right is the **board**, the dotted area where your circuit lives. It has room for 30 by 16 pieces.

## Moving around the board

- **Scroll** over empty board space to zoom in and out (hold Ctrl to zoom while over a piece). The zoom level is shown at the top right.
- **Drag** empty board space with the left button (when you are not placing a piece), or drag anywhere with the middle button, to move the view.
- With no piece selected or under the mouse, **+** and **-** zoom too, and the **arrow keys** move the view.
- The editor remembers the view of each chip until you leave the game.

## Complexity

Under the palette is a thermometer. It fills up as the circuit gets bigger: half of it is how full the board is with pieces and notes, the other half is the number of wires (out of 1000). Hover it to see the counts.

Pieces inside [Logic Arrays](logic_arrays) in your inventory count too. In creative mode everything is free.

## Placing pieces

- Left-click a piece in the palette to pick it. Click it again to stop placing.
- Move over the board: a white box shows where it will go (red means there is no room).
- Left-click the board to place it. One item is used. Pieces always snap to the 8 pixel grid.
- Right-click empty board space, or press Esc, to stop placing.

## Moving and removing

- Drag a placed piece with the left button to move it.
- Drag a piece off the board and let go to take it back. You get the item back, plus the bits of any wires that were attached.

## Settings

- **Right-click** a piece to open its settings screen. Number settings are sliders: click or drag along them, or use the mouse wheel over them for steps of one. Choices are buttons: click to go forward, hold shift to go back. Text settings are boxes you type in. Changes apply right away; press **Done** or Esc to return.
- Each piece's page in this book lists every setting, its range and its default.

## Quick keys

Left-click a piece once (without dragging) to select it; it gets a white outline. Keys then act on the selected piece, or on whatever piece the mouse is over:

- **+** / **-** or the mouse wheel: more or fewer inputs on gates, or a stronger/weaker [I/O Port](logic/io).
- **S** (I/O Port): next side.
- **I** (I/O Port): switch between input and output.
- **P** (I/O Port): weak or strong power.
- **M** (I/O Port): next comparison mode.
- **D**: dye the piece with the dye in your main hand (water bucket or snowball: wash it). See [Colors](coloring).

Hover over a placed piece to see a short summary of its settings.

## Wires

Click an output dot (right side of a piece), then click an input dot (left side of another piece). Wires are drawn in right-angled steps. See [Redstone Bits and Wires](redstone_bits).

## Which side is which

Sneak and look at a microchip in the world: each face shows its side letter (N, S, E, W, U, D), plus IN or OUT when an [I/O Port](logic/io) on the chip uses that side.

## Warnings

A piece drawn with a red border and a warning sign is set up in a way that cannot work, for example an input and an output [I/O Port](logic/io) on the same side. It does nothing until you fix it.
