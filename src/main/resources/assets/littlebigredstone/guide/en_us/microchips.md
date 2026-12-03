@icon item:littlebigredstone:microchip@14
@order 1

# Microchips

{recipe:littlebigredstone:microchip@14}

The microchip is a block that holds a whole circuit. Place it like any other block, then right-click it to open the [editor](microchip_editor). Inside is a board where you put [logic pieces](logic/introduction) and connect them with [wires](redstone_bits).

The chip runs its circuit once every game tick (20 times a second), always in the same order, so it behaves the same every time.

## Crafting

A chip takes a [Redstone Circuit Board](redstone_bits), iron, redstone and a dye. The dye only picks the color; every color works the same. There is one recipe per dye color.

## The six sides

A chip talks to the world through its six sides: **north**, **south**, **east**, **west**, **up** and **down**. These are real world directions, not "front" and "back", so turning the chip does not change them. Press F3 to see which way you are facing.

The [I/O Port](logic/io) chooses which side a signal comes in from or goes out to, and the [Reader](logic/reader) chooses which neighbouring block it looks at. Each side can be used for input or for output, never both at once.

## Breaking a chip

When you break a chip, every piece on it drops as an item, plus one [Redstone Bit](redstone_bits) for each wire. Nothing is lost. To move a circuit without rebuilding it, save it on a [Floppy Disk](floppy_disks) first.

## Color

Hold sneak and right-click a placed chip with a dye to recolor it. See [Colors and Dyeing](coloring).
