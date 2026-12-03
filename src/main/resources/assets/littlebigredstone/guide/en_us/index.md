%% ============================================================================================
%% GUIDE PAGE SYNTAX (our own small markdown subset, parsed by guide/GuideParser.java)
%%   %% text              comment line, never shown
%%   @icon item:mod:name@meta   sidebar icon (an item; @meta optional)
%%   @icon logic:texture        sidebar icon (a texture from textures/logic/, e.g. and_gate, io_input)
%%   @parent page_id     list this page under another page in the sidebar (full id, e.g. logic)
%%   @order 10           sort position in the sidebar (low first)
%%   # Title             page title (the first one) / big heading
%%   ## Heading          small heading
%%   - text              bullet point
%%   ---                 divider line
%%   **bold**            bold text
%%   [text](page)        link to another page, relative to this page's folder like normal markdown:
%%                       [AND Gate](logic/and_gate) from index, [OR Gate](or_gate) or [Home](../index) from
%%                       logic/..., "/x" = from the top folder; ".md" optional
%%   {item:mod:name@meta} {logic:texture}   on a line of their own: a row of icons (click = open its page)
%%   {recipe:mod:name@meta}                 on a line of their own: the crafting grid for that item
%% A blank line ends a paragraph. Page ids are file paths under guide/<lang>/ without ".md".
%% Pages for other languages go in guide/<lang>/ (e.g. guide/de_de/); missing ones fall back to en_us.
%% ============================================================================================
@icon item:littlebigredstone:guide_book
@order 0

# Little Big Redstone

{item:littlebigredstone:microchip@14} {item:littlebigredstone:redstone_bit} {item:littlebigredstone:logic_array@14} {item:littlebigredstone:floppy_disk@14}

Big redstone builds take up a lot of room. This mod packs them into a single block: the [Microchip](microchips). You open the chip, drop small **logic pieces** onto its circuit board and join them with tiny wires. The chip then reads and sends real redstone on its six sides.

## Where to start

- [Microchips](microchips) - the block itself, its recipe and its six sides.
- [The Microchip Editor](microchip_editor) - every mouse button and key in the chip's screen.
- [Redstone Bits and Wires](redstone_bits) - how signals travel between pieces.
- [Logic](logic) - all nineteen pieces, each with its own page and settings.

## Handy tools

- [Logic Arrays](logic_arrays) carry your pieces and bits in one slot.
- [Floppy Disks](floppy_disks) copy a whole circuit from one chip to another.
- [Sticky Notes](sticky_notes) help you label things.
- [Colors and Dyeing](coloring) lets you tell your chips apart.

## Using this book

Click a page in the list on the left, or any red link. **<** and **>** at the top go back and forward, **Home** returns here. You can also use Backspace to go back, the mouse wheel or arrow keys to scroll, and your mouse's side buttons. Click an item icon to jump to its page. The book remembers the last page you read.
