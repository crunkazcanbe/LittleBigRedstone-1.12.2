package com.dogpound.littlebigredstone.logic.comparator;

/** Whether ANY or ALL compared inputs must match. Ported from Little Big Redstone's LogicAccumulationMode (Swedz, MIT). */
public enum AccumulationMode {
    ANY("Any"), ALL("All");

    public final String label;

    AccumulationMode(String label) { this.label = label; }

    public static AccumulationMode byOrdinal(int i) {
        AccumulationMode[] v = values();
        return i >= 0 && i < v.length ? v[i] : ALL;
    }
}
