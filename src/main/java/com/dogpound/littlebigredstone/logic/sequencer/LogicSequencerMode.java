package com.dogpound.littlebigredstone.logic.sequencer;

import java.util.Locale;

/** Ported from Little Big Redstone (Swedz, MIT). Saved as the lowercase name, like the original codec. */
public enum LogicSequencerMode {
    /** after an ON input, wait X ticks then output ON (keeps counting while the input is OFF) */
    WEAK("Weak"),
    /** counts up while the input is ON, back down while it is OFF */
    STRONG("Strong"),
    /** counts up while the input is ON, holds while it is OFF */
    COUNTER("Counter");

    public final String label;

    LogicSequencerMode(String label) { this.label = label; }

    public static LogicSequencerMode byName(String name, LogicSequencerMode fallback) {
        for (LogicSequencerMode m : values()) if (m.name().toLowerCase(Locale.ROOT).equals(name)) return m;
        return fallback;
    }
}
