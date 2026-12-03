package com.dogpound.littlebigredstone.chip;

/** A logic component placed on the chip grid: slot number + position (GUI pixels). Ported from Little Big Redstone (Swedz, MIT). */
public final class LogicEntry {
    public final int slot;
    public int x, y;
    public final LogicComponent component;

    public LogicEntry(int slot, int x, int y, LogicComponent component) {
        this.slot = slot;
        this.x = x;
        this.y = y;
        this.component = component;
    }
}
