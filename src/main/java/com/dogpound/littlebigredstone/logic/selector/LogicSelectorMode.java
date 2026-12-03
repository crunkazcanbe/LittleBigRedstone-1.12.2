package com.dogpound.littlebigredstone.logic.selector;

import java.util.Locale;

/** Ported from Little Big Redstone (Swedz, MIT). Saved as the lowercase name, like the original codec. */
public enum LogicSelectorMode {
    /** input 1 ON = selection moves up (wraps), input 2 ON = moves down (wraps) */
    COUNTER("Counter"),
    /** one input per output: the lowest ON input selects its output */
    SETTER("Setter");

    public final String label;

    LogicSelectorMode(String label) { this.label = label; }

    public static LogicSelectorMode byName(String name, LogicSelectorMode fallback) {
        for (LogicSelectorMode m : values()) if (m.name().toLowerCase(Locale.ROOT).equals(name)) return m;
        return fallback;
    }
}
