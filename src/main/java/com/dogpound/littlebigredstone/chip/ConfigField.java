package com.dogpound.littlebigredstone.chip;

import java.util.Collections;
import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Function;

/**
 * One editable setting of a logic component, shown by the generic settings screen (the 1.21 original has a
 * hand-made screen per type; on 1.12 every type describes its settings with these and one screen draws them).
 * Configs are immutable: {@code set} returns a NEW config, which the screen sends to the server.
 */
public final class ConfigField {
    public enum Kind { INT, CHOICE, BOOL, TEXT }

    public final String label;
    public final Kind kind;
    public final int min, max;                     // INT range; TEXT max length
    public final List<String> choices;             // CHOICE labels (value = index)
    public final Function<LogicConfig, Object> get;          // Integer / Boolean / String
    public final BiFunction<LogicConfig, Object, LogicConfig> set;

    private ConfigField(String label, Kind kind, int min, int max, List<String> choices,
                        Function<LogicConfig, Object> get, BiFunction<LogicConfig, Object, LogicConfig> set) {
        this.label = label; this.kind = kind; this.min = min; this.max = max; this.choices = choices; this.get = get; this.set = set;
    }

    @SuppressWarnings("unchecked")
    public static <C extends LogicConfig> ConfigField integer(String label, int min, int max, Function<C, Integer> get, BiFunction<C, Integer, C> set) {
        return new ConfigField(label, Kind.INT, min, max, Collections.<String>emptyList(),
                c -> get.apply((C) c), (c, v) -> set.apply((C) c, (Integer) v));
    }

    @SuppressWarnings("unchecked")
    public static <C extends LogicConfig> ConfigField choice(String label, List<String> choices, Function<C, Integer> get, BiFunction<C, Integer, C> set) {
        return new ConfigField(label, Kind.CHOICE, 0, choices.size() - 1, choices,
                c -> get.apply((C) c), (c, v) -> set.apply((C) c, (Integer) v));
    }

    @SuppressWarnings("unchecked")
    public static <C extends LogicConfig> ConfigField bool(String label, Function<C, Boolean> get, BiFunction<C, Boolean, C> set) {
        return new ConfigField(label, Kind.BOOL, 0, 1, Collections.<String>emptyList(),
                c -> get.apply((C) c), (c, v) -> set.apply((C) c, (Boolean) v));
    }

    @SuppressWarnings("unchecked")
    public static <C extends LogicConfig> ConfigField text(String label, int maxLength, Function<C, String> get, BiFunction<C, String, C> set) {
        return new ConfigField(label, Kind.TEXT, 0, maxLength, Collections.<String>emptyList(),
                c -> get.apply((C) c), (c, v) -> set.apply((C) c, (String) v));
    }
}
