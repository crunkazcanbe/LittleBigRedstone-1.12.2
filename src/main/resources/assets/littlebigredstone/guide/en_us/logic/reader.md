@parent logic
@order 11
@icon item:littlebigredstone:reader

# Reader

{logic:reader}

{recipe:littlebigredstone:reader}

The reader looks at the block touching one side of the [Microchip](../microchips) and turns on when that block is full enough. It has no inputs; it is a sensor.

## Settings

- **Mode** - Item, Fluid, Energy or Comparator. Starts as Item.
- **Direction** - which side of the chip to look at. Starts as North.
- **Comparison** - less or equal, equal, or greater or equal. Starts as greater or equal.
- **Fill Threshold** - used by Item, Fluid and Energy. Starts at **50%**.
- **Signal Threshold** - 1 to 15, used by Comparator mode. Starts at 1.

## Item, Fluid and Energy

These read any block that stores items (chests, furnaces, hoppers, modded machines), fluids (tanks) or Forge Energy (batteries, machines). The **Fill Threshold** can be written two ways:

- **With a % sign**, like 50% or 12.5%: how full the block is. For items, each slot counts by how full its stack is.
- **Without**, like 64 or 8000: an exact amount. Items are counted one by one, fluids in millibuckets, energy in FE.

The reader is on when the amount passes the comparison against the threshold. Example: greater or equal 50% means "at least half full". Equal 0 means "completely empty".

## Comparator mode

Here the reader takes the same signal a vanilla comparator would read from that block (0 to 15) and checks it against **Signal Threshold**.

## Output strength

Item, Fluid and Energy: only ever 1 when on. Comparator mode: the comparator signal itself.
