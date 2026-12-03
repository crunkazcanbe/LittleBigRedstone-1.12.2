package com.dogpound.littlebigredstone.logic.comparator;

import com.dogpound.littlebigredstone.chip.ConfigField;
import com.dogpound.littlebigredstone.chip.IntRange;
import com.dogpound.littlebigredstone.chip.LogicConfig;
import com.dogpound.littlebigredstone.chip.LogicType;
import com.dogpound.littlebigredstone.logic.ComparisonMode;
import net.minecraft.nbt.NBTTagCompound;

import java.util.Arrays;
import java.util.List;

/**
 * Comparator settings. Defaults as in Little Big Redstone (Swedz, MIT): mode ALL, signal strength 0 (= pass:
 * compare against input 0), comparison =, output override 0 (= pass), 1 compared input.
 * Ports: inputs + 1 extra "against" input when signal strength is pass; one output.
 */
public final class LogicComparatorConfig implements LogicConfig {
    private static final IntRange IN = new IntRange(1, 11), ONE = new IntRange(1, 1), SIGNAL = new IntRange(0, 15), INPUTS = new IntRange(1, 10);

    public final AccumulationMode mode;
    public final int signalStrength;
    public final ComparisonMode signalComparison;
    public final int outputOverride;
    public final int inputs;

    public LogicComparatorConfig(AccumulationMode mode, int signalStrength, ComparisonMode signalComparison, int outputOverride, int inputs) {
        this.mode = mode;
        this.signalStrength = SIGNAL.clamp(signalStrength);
        this.signalComparison = signalComparison;
        this.outputOverride = SIGNAL.clamp(outputOverride);
        this.inputs = INPUTS.clamp(inputs);
    }

    public static LogicComparatorConfig defaults() {
        return new LogicComparatorConfig(AccumulationMode.ALL, 0, ComparisonMode.EQUAL_TO, 0, 1);
    }

    public static LogicComparatorConfig read(NBTTagCompound t) {
        LogicComparatorConfig d = defaults();
        return new LogicComparatorConfig(
                t.hasKey("mode") ? AccumulationMode.byOrdinal(t.getByte("mode")) : d.mode,
                t.hasKey("signal_strength") ? t.getByte("signal_strength") : d.signalStrength,
                t.hasKey("signal_comparison") ? ComparisonMode.byOrdinal(t.getByte("signal_comparison")) : d.signalComparison,
                t.hasKey("output_override") ? t.getByte("output_override") : d.outputOverride,
                t.hasKey("inputs") ? t.getByte("inputs") : d.inputs);
    }

    @Override public void writeToNBT(NBTTagCompound t) {
        t.setByte("mode", (byte) mode.ordinal());
        t.setByte("signal_strength", (byte) signalStrength);
        t.setByte("signal_comparison", (byte) signalComparison.ordinal());
        t.setByte("output_override", (byte) outputOverride);
        t.setByte("inputs", (byte) inputs);
    }

    public LogicComparatorConfig withMode(AccumulationMode m) { return new LogicComparatorConfig(m, signalStrength, signalComparison, outputOverride, inputs); }
    public LogicComparatorConfig withSignalStrength(int s) { return new LogicComparatorConfig(mode, s, signalComparison, outputOverride, inputs); }
    public LogicComparatorConfig withComparison(ComparisonMode c) { return new LogicComparatorConfig(mode, signalStrength, c, outputOverride, inputs); }
    public LogicComparatorConfig withOutputOverride(int o) { return new LogicComparatorConfig(mode, signalStrength, signalComparison, o, inputs); }
    public LogicComparatorConfig withInputs(int n) { return new LogicComparatorConfig(mode, signalStrength, signalComparison, outputOverride, n); }

    @Override public LogicType type() { return LogicComparator.TYPE; }
    @Override public IntRange inputPortsAllowed() { return IN; }
    @Override public int inputPorts() { return inputs + (signalStrength == 0 ? 1 : 0); }
    @Override public IntRange outputPortsAllowed() { return ONE; }
    @Override public int outputPorts() { return 1; }

    @Override public List<ConfigField> fields() {
        return Arrays.asList(
                ConfigField.<LogicComparatorConfig>choice("Mode", Arrays.asList(AccumulationMode.ANY.label, AccumulationMode.ALL.label),
                        c -> c.mode.ordinal(), (c, v) -> c.withMode(AccumulationMode.byOrdinal(v))),
                ConfigField.<LogicComparatorConfig>choice("Comparison", Arrays.asList(ComparisonMode.LESS_THAN_OR_EQUAL_TO.symbol, ComparisonMode.EQUAL_TO.symbol, ComparisonMode.GREATER_THAN_OR_EQUAL_TO.symbol),
                        c -> c.signalComparison.ordinal(), (c, v) -> c.withComparison(ComparisonMode.byOrdinal(v))),
                ConfigField.<LogicComparatorConfig>integer("Signal Strength (0 = Pass)", 0, 15, c -> c.signalStrength, LogicComparatorConfig::withSignalStrength),
                ConfigField.<LogicComparatorConfig>integer("Output Override (0 = Pass)", 0, 15, c -> c.outputOverride, LogicComparatorConfig::withOutputOverride),
                ConfigField.<LogicComparatorConfig>integer("Inputs", 1, 10, c -> c.inputs, LogicComparatorConfig::withInputs));
    }

    @Override public boolean equals(Object o) {
        if (!(o instanceof LogicComparatorConfig)) return false;
        LogicComparatorConfig c = (LogicComparatorConfig) o;
        return c.mode == mode && c.signalStrength == signalStrength && c.signalComparison == signalComparison
                && c.outputOverride == outputOverride && c.inputs == inputs;
    }
    @Override public int hashCode() {
        return (((mode.ordinal() * 31 + signalStrength) * 31 + signalComparison.ordinal()) * 31 + outputOverride) * 31 + inputs;
    }
}
