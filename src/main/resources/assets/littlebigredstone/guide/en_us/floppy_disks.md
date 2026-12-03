@icon item:littlebigredstone:floppy_disk@14
@order 6

# Floppy Disks

{recipe:littlebigredstone:floppy_disk@14}

{item:littlebigredstone:floppy_disk@14} {item:littlebigredstone:floppy_disk@1} {item:littlebigredstone:floppy_disk@4} {item:littlebigredstone:floppy_disk@5} {item:littlebigredstone:floppy_disk@13} {item:littlebigredstone:floppy_disk@9} {item:littlebigredstone:floppy_disk@3} {item:littlebigredstone:floppy_disk@11} {item:littlebigredstone:floppy_disk@10} {item:littlebigredstone:floppy_disk@2} {item:littlebigredstone:floppy_disk@6} {item:littlebigredstone:floppy_disk@12} {item:littlebigredstone:floppy_disk@0} {item:littlebigredstone:floppy_disk@8} {item:littlebigredstone:floppy_disk@7} {item:littlebigredstone:floppy_disk@15}

A floppy disk stores a copy of a circuit so you can build it again on another [Microchip](microchips).

## Saving

Hold the disk, sneak and right-click a microchip. Its whole circuit (pieces, positions, settings and wires) is written to the disk. The chip itself is not changed. The disk's tooltip then shows how many pieces and wires it holds.

## Installing

Right-click another microchip with a saved disk (without sneaking). The circuit is built on that chip and replaces what was there. Each piece costs one of that item and each wire one [Redstone Bit](redstone_bits). Pieces and bits already on the target chip are reused, so you only pay for what is missing; it comes from your inventory and your [Logic Arrays](logic_arrays), and anything left over is given back to you. If you are short of something, nothing is built and a message names the missing item. Creative players pay nothing. After installing, the disk needs a second to cool down.

**Faster:** hold a saved disk in your off hand while you place a new microchip, and the circuit is installed the moment the chip is placed.

## Wiping

Sneak and right-click while pointing at the air (not at a chip) to clear the disk.

## Program files

Right-click the air with a disk (without sneaking) to open its file screen. Type a program name (letters, numbers and _, up to 32):

- **Save** writes the circuit on the disk to the file `littlebigredstone/microchips/<name>.snbt` in your Minecraft folder and gives the disk that name. The file is plain text, so you can share it with friends.
- **Load** reads a saved file back onto the disk in your hand. Names of saved files appear under the box as you type; click one or press Tab to fill it in.

Loading only changes what the disk holds. Installing it on a chip still costs the real items. The disk's tooltip shows the program name.

## Colors

Disks come in all sixteen colors so you can sort your programs.
