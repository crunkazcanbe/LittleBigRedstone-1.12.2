# Little Big Redstone (Unofficial 1.12.2 port) — PREVIEW

**Little Big Redstone** by Swedz on **Minecraft 1.12.2** (Forge or Cleanroom). Big redstone builds take a lot of
room — this mod packs them into a single block: the **Microchip**. Open the chip, drop small **logic pieces** onto
its circuit board, join them with tiny wires, and the chip reads and sends real redstone on its six sides.

> **PREVIEW / beta.** Play-tested in survival, but there will be bugs. Please
> **[report them here](../../issues/new?template=bug_report.md)** — not to the original author.

![All 19 logic pieces on one board](docs/images/00_all_19_pieces.png)

## Features
- **Microchips** in 16 colours — one block, a whole circuit inside, redstone in / out on every side.
- **19 logic pieces:** AND, OR, XOR, NAND, NOR, NOT, I/O Port, Reader, Debugger, Tag (wireless sensor / emitter
  channels), Battery, Sequencer, Pulse Throttler, Selector, Randomizer, Comparator, Calculator, T Flip-Flop,
  RS NOR Latch.
- **Microchip editor:** drag pieces from the palette, wire them up, right click a piece for its settings, drag it off
  the board to take it back. **480×256 board** (30×16 like the original) with **zoom and pan**, a **complexity
  thermometer**, and **dye pieces** in the editor (D).
- **Pieces keep their settings and colour** as items; right click a piece in your hand to set it up before placing it.
- **Floppy disks:** save a chip's program to a file (`.minecraft/littlebigredstone/microchips/*.snbt`) and load it on
  another chip — share designs with friends.
- **Sticky notes** on walls and inside logic arrays; **Logic Arrays** in 16 colours.
- Sneak while looking at a chip to see its side letters; a full in-game **guide book** with a page per piece.
- Recipes to clear a piece's config and to dye pieces while keeping their data.

## Screenshots
| | |
|---|---|
| ![Guide book](docs/images/08_guide_book.png) | ![Wireless tag lighting a lamp](docs/images/07_wireless_tag_lamp_lit.png) |
| ![Sequencer settings from the hand](docs/images/13-held-sequencer-settings.png) | ![Dyed pieces in the editor](docs/images/15-editor-dyed-pieces.png) |
| ![Floppy disk program files](docs/images/16-floppy-file-screen.png) | ![Side letters while sneaking](docs/images/14-sneak-side-overlay.png) |
| ![A light-show chip](docs/images/09_lbr_light_show_frames.png) | |

## Requirements
- Minecraft **1.12.2** with **Forge 14.23.5.2860+** or **[Cleanroom](https://github.com/CleanroomMC/Cleanroom)**
- Optional: [JEI](https://www.curseforge.com/minecraft/mc-mods/jei) for recipes

Updating from 1.0.0: replace the old jar. Old chips and disks load fine (they just get the bigger board).

## Building
`./gradlew build` (Gradle 9 + RetroFuturaGradle, needs Java 25 to run Gradle; the mod itself targets Java 8).

## Known issues
- Not tested on a dedicated multiplayer server yet.
- The original's art is All Rights Reserved, so every texture here is new — it looks a little different from the
  modern mod.

## Please report bugs!
Found something broken? **[Open an issue](../../issues/new?template=bug_report.md)** with your log
(`logs/latest.log`) and mod list. Every report helps.

## Credits & license
- **[Little Big Redstone](https://github.com/Swedz/Little-Big-Redstone)** by **Swedz** — code MIT. The original's
  textures, models and sounds are All Rights Reserved and are **not** included: all art in this port was drawn new.
- This port's code is **MIT** (see `LICENSE`). Not affiliated with or endorsed by the original author.
- Made with AI (Claude Opus 5.5), directed by Josie. Built with Claude Code and Blockbench.
