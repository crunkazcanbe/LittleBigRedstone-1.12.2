package com.dogpound.littlebigredstone.logic.tag;

import com.dogpound.littlebigredstone.chip.ConfigField;
import com.dogpound.littlebigredstone.chip.IntRange;
import com.dogpound.littlebigredstone.chip.LogicConfig;
import com.dogpound.littlebigredstone.chip.LogicType;
import net.minecraft.nbt.NBTTagCompound;

import java.util.Arrays;
import java.util.List;

/**
 * Tag settings: sensor (input = true, 1 output) or emitter (1 input), the label (max 24 of a-z A-Z 0-9 _ /),
 * the sensor threshold (emitters needed, 1-100) and global (sense everyone's emitters, not just your own).
 * Defaults as in Little Big Redstone's LogicTagConfig (Swedz, MIT): sensor, "", 1, not global.
 */
public final class LogicTagConfig implements LogicConfig {
    private static final IntRange NONE = new IntRange(0, 0), ONE = new IntRange(1, 1);
    public static final int MAX_LABEL_LENGTH = 24;

    public final boolean input;
    public final String label;
    public final int threshold;
    public final boolean global;

    public LogicTagConfig(boolean input, String label, int threshold, boolean global) {
        this.input = input;
        this.label = cleanLabel(label);
        this.threshold = Math.max(1, Math.min(100, threshold));
        this.global = global;
    }

    /** keeps only the characters the original allows ([a-zA-Z0-9_/]), max 24 */
    public static String cleanLabel(String s) {
        if (s == null) return "";
        String clean = s.replaceAll("[^a-zA-Z0-9_/]", "");
        return clean.length() > MAX_LABEL_LENGTH ? clean.substring(0, MAX_LABEL_LENGTH) : clean;
    }

    public static LogicTagConfig defaults() {
        return new LogicTagConfig(true, "", 1, false);
    }

    public static LogicTagConfig read(NBTTagCompound t) {
        LogicTagConfig d = defaults();
        return new LogicTagConfig(
                t.hasKey("input") ? t.getBoolean("input") : d.input,
                t.hasKey("label") ? t.getString("label") : d.label,
                t.hasKey("threshold") ? t.getByte("threshold") : d.threshold,
                t.getBoolean("global"));
    }

    @Override public void writeToNBT(NBTTagCompound t) {
        t.setBoolean("input", input);
        t.setString("label", label);
        t.setByte("threshold", (byte) threshold);
        t.setBoolean("global", global);
    }

    public LogicTagConfig withInput(boolean i) { return new LogicTagConfig(i, label, threshold, global); }
    public LogicTagConfig withLabel(String l) { return new LogicTagConfig(input, l, threshold, global); }
    public LogicTagConfig withThreshold(int t) { return new LogicTagConfig(input, label, t, global); }
    public LogicTagConfig withGlobal(boolean g) { return new LogicTagConfig(input, label, threshold, g); }

    @Override public LogicType type() { return LogicTag.TYPE; }
    @Override public IntRange inputPortsAllowed() { return input ? NONE : ONE; }
    @Override public int inputPorts() { return input ? 0 : 1; }
    @Override public IntRange outputPortsAllowed() { return input ? ONE : NONE; }
    @Override public int outputPorts() { return input ? 1 : 0; }

    @Override public List<ConfigField> fields() {
        return Arrays.asList(
                ConfigField.<LogicTagConfig>choice("Mode", Arrays.asList("Sensor", "Emitter"),
                        c -> c.input ? 0 : 1, (c, v) -> c.withInput(v == 0)),
                ConfigField.<LogicTagConfig>text("Label", MAX_LABEL_LENGTH, c -> c.label, LogicTagConfig::withLabel),
                // the original shows these two for sensors only
                ConfigField.<LogicTagConfig>integer("Threshold (sensor)", 1, 100, c -> c.threshold, LogicTagConfig::withThreshold),
                ConfigField.<LogicTagConfig>bool("Global (sensor)", c -> c.global, LogicTagConfig::withGlobal));
    }

    @Override public boolean equals(Object o) {
        if (!(o instanceof LogicTagConfig)) return false;
        LogicTagConfig c = (LogicTagConfig) o;
        return c.input == input && c.label.equals(label) && c.threshold == threshold && c.global == global;
    }
    @Override public int hashCode() {
        return ((label.hashCode() * 31 + threshold) * 2 + (input ? 1 : 0)) * 2 + (global ? 1 : 0);
    }
}
