package com.dogpound.littlebigredstone.chip;

/** Inclusive int range (port counts etc.). Ported from Little Big Redstone (Swedz, MIT). */
public final class IntRange {
    public final int min, max;

    public IntRange(int min, int max) {
        this.min = min;
        this.max = max;
    }

    public int clamp(int v) {
        return Math.max(min, Math.min(max, v));
    }

    public boolean contains(int v) {
        return v >= min && v <= max;
    }
}
