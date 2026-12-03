package com.dogpound.littlebigredstone.logic.reader;

import com.dogpound.littlebigredstone.chip.ConfigField;
import com.dogpound.littlebigredstone.chip.IntRange;
import com.dogpound.littlebigredstone.chip.LogicConfig;
import com.dogpound.littlebigredstone.chip.LogicType;
import com.dogpound.littlebigredstone.logic.ComparisonMode;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;

import java.util.Arrays;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reader settings: what to read (item / fluid / energy fill, or a comparator signal), which side, the fill threshold
 * ("50%" or an absolute amount), the signal threshold (1-15, comparator mode) and the comparison.
 * Defaults as in Little Big Redstone's LogicReaderConfig (Swedz, MIT): item, north, 50%, 1, >=.
 */
public final class LogicReaderConfig implements LogicConfig {
    private static final IntRange NONE = new IntRange(0, 0), ONE = new IntRange(1, 1);

    public enum Mode {
        ITEM("Item", false), FLUID("Fluid", false), ENERGY("Energy", false), COMPARATOR("Comparator", true);

        public final String label;
        public final boolean readsSignal;

        Mode(String label, boolean readsSignal) { this.label = label; this.readsSignal = readsSignal; }

        static Mode byOrdinal(int i) { return i >= 0 && i < values().length ? values()[i] : ITEM; }
    }

    /** "50%" = a fraction of the capacity, "1000" = an absolute amount (items / mB / FE). Same parsing as the original's LogicReaderThreshold. */
    public static final class Threshold {
        public static final int MAX_LENGTH = 19;
        private static final Pattern PATTERN = Pattern.compile("^(?<number>\\d*(\\.\\d{0,2})?)%?$");

        public final String value;
        public final Float percentage;   // 0..1, null when absolute
        public final Long number;        // null when a percentage

        private Threshold(String value, Float percentage, Long number) { this.value = value; this.percentage = percentage; this.number = number; }

        public static boolean isValid(String value) { return value != null && PATTERN.matcher(value).find(); }

        /** null if the text does not match the pattern */
        public static Threshold from(String value) {
            if (value == null) return null;
            Matcher m = PATTERN.matcher(value);
            if (!m.find()) return null;
            String matched = m.group("number");
            if (value.endsWith("%")) {
                float p = 0;
                try {
                    p = Float.parseFloat(matched) / 100f;
                    if (p > 1) { p = 1; value = "100%"; }
                } catch (NumberFormatException ignored) {
                    value = "0%";
                }
                return new Threshold(value, p, null);
            }
            long n = 0;
            try {
                n = Long.parseLong(matched.replaceAll("\\..*", ""));
            } catch (NumberFormatException ignored) {
                value = "0";
            }
            return new Threshold(value, null, n);
        }

        public boolean isPercentage() { return percentage != null; }

        @Override public boolean equals(Object o) { return o instanceof Threshold && ((Threshold) o).value.equals(value); }
        @Override public int hashCode() { return value.hashCode(); }
    }

    public static final Threshold DEFAULT_THRESHOLD = Threshold.from("50%");

    public final Mode mode;
    public final EnumFacing direction;
    public final Threshold fillThreshold;
    public final int signalThreshold;
    public final ComparisonMode comparison;

    public LogicReaderConfig(Mode mode, EnumFacing direction, Threshold fillThreshold, int signalThreshold, ComparisonMode comparison) {
        this.mode = mode;
        this.direction = direction;
        this.fillThreshold = fillThreshold == null ? DEFAULT_THRESHOLD : fillThreshold;
        this.signalThreshold = Math.max(1, Math.min(15, signalThreshold));
        this.comparison = comparison;
    }

    public static LogicReaderConfig defaults() {
        return new LogicReaderConfig(Mode.ITEM, EnumFacing.NORTH, DEFAULT_THRESHOLD, 1, ComparisonMode.GREATER_THAN_OR_EQUAL_TO);
    }

    public static LogicReaderConfig read(NBTTagCompound t) {
        LogicReaderConfig d = defaults();
        return new LogicReaderConfig(
                t.hasKey("mode") ? Mode.byOrdinal(t.getByte("mode")) : d.mode,
                t.hasKey("dir") ? EnumFacing.byIndex(t.getByte("dir")) : d.direction,
                t.hasKey("fill") ? Threshold.from(t.getString("fill")) : d.fillThreshold,
                t.hasKey("signal") ? t.getByte("signal") : d.signalThreshold,
                t.hasKey("cmp") ? ComparisonMode.byOrdinal(t.getByte("cmp")) : d.comparison);
    }

    @Override public void writeToNBT(NBTTagCompound t) {
        t.setByte("mode", (byte) mode.ordinal());
        t.setByte("dir", (byte) direction.getIndex());
        t.setString("fill", fillThreshold.value);
        t.setByte("signal", (byte) signalThreshold);
        t.setByte("cmp", (byte) comparison.ordinal());
    }

    public LogicReaderConfig withMode(Mode m) { return new LogicReaderConfig(m, direction, fillThreshold, signalThreshold, comparison); }
    public LogicReaderConfig withDirection(EnumFacing f) { return new LogicReaderConfig(mode, f, fillThreshold, signalThreshold, comparison); }
    /** invalid text keeps the current threshold (the original's text box refuses it) */
    public LogicReaderConfig withFillThreshold(String s) {
        Threshold th = Threshold.from(s);
        return th == null ? this : new LogicReaderConfig(mode, direction, th, signalThreshold, comparison);
    }
    public LogicReaderConfig withSignalThreshold(int s) { return new LogicReaderConfig(mode, direction, fillThreshold, s, comparison); }
    public LogicReaderConfig withComparison(ComparisonMode c) { return new LogicReaderConfig(mode, direction, fillThreshold, signalThreshold, c); }

    @Override public LogicType type() { return LogicReader.TYPE; }
    @Override public IntRange inputPortsAllowed() { return NONE; }
    @Override public int inputPorts() { return 0; }
    @Override public IntRange outputPortsAllowed() { return ONE; }
    @Override public int outputPorts() { return 1; }

    @Override public List<ConfigField> fields() {
        return Arrays.asList(
                ConfigField.<LogicReaderConfig>choice("Mode", Arrays.asList(Mode.ITEM.label, Mode.FLUID.label, Mode.ENERGY.label, Mode.COMPARATOR.label),
                        c -> c.mode.ordinal(), (c, v) -> c.withMode(Mode.byOrdinal(v))),
                ConfigField.<LogicReaderConfig>choice("Direction", Arrays.asList("Down", "Up", "North", "South", "West", "East"),
                        c -> c.direction.getIndex(), (c, v) -> c.withDirection(EnumFacing.byIndex(v))),
                ConfigField.<LogicReaderConfig>choice("Comparison", Arrays.asList(ComparisonMode.LESS_THAN_OR_EQUAL_TO.symbol, ComparisonMode.EQUAL_TO.symbol, ComparisonMode.GREATER_THAN_OR_EQUAL_TO.symbol),
                        c -> c.comparison.ordinal(), (c, v) -> c.withComparison(ComparisonMode.byOrdinal(v))),
                // the original shows only one of these two, depending on mode.readsSignal
                ConfigField.<LogicReaderConfig>text("Fill Threshold (item/fluid/energy)", Threshold.MAX_LENGTH, c -> c.fillThreshold.value, LogicReaderConfig::withFillThreshold),
                ConfigField.<LogicReaderConfig>integer("Signal Threshold (comparator)", 1, 15, c -> c.signalThreshold, LogicReaderConfig::withSignalThreshold));
    }

    @Override public boolean equals(Object o) {
        if (!(o instanceof LogicReaderConfig)) return false;
        LogicReaderConfig c = (LogicReaderConfig) o;
        return c.mode == mode && c.direction == direction && c.fillThreshold.equals(fillThreshold)
                && c.signalThreshold == signalThreshold && c.comparison == comparison;
    }
    @Override public int hashCode() {
        return (((mode.ordinal() * 31 + direction.ordinal()) * 31 + fillThreshold.hashCode()) * 31 + signalThreshold) * 31 + comparison.ordinal();
    }
}
