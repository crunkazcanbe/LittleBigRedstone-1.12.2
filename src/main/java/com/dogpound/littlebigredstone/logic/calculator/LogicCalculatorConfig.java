package com.dogpound.littlebigredstone.logic.calculator;

import com.dogpound.littlebigredstone.chip.ConfigField;
import com.dogpound.littlebigredstone.chip.IntRange;
import com.dogpound.littlebigredstone.chip.LogicConfig;
import com.dogpound.littlebigredstone.chip.LogicType;
import net.minecraft.nbt.NBTTagCompound;

import java.util.Arrays;
import java.util.List;

/** Calculator settings: mode (default addition) and 2-10 inputs (default 2), one output. Ported from Little Big Redstone (Swedz, MIT). */
public final class LogicCalculatorConfig implements LogicConfig {
    private static final IntRange IN = new IntRange(2, 10), ONE = new IntRange(1, 1);

    public final CalculatorMode mode;
    public final int inputs;

    public LogicCalculatorConfig(CalculatorMode mode, int inputs) {
        this.mode = mode;
        this.inputs = IN.clamp(inputs);
    }

    public static LogicCalculatorConfig defaults() { return new LogicCalculatorConfig(CalculatorMode.ADDITION, 2); }

    public static LogicCalculatorConfig read(NBTTagCompound t) {
        LogicCalculatorConfig d = defaults();
        return new LogicCalculatorConfig(
                t.hasKey("mode") ? CalculatorMode.byOrdinal(t.getByte("mode")) : d.mode,
                t.hasKey("inputs") ? t.getByte("inputs") : d.inputs);
    }

    @Override public void writeToNBT(NBTTagCompound t) {
        t.setByte("mode", (byte) mode.ordinal());
        t.setByte("inputs", (byte) inputs);
    }

    public LogicCalculatorConfig withMode(CalculatorMode m) { return new LogicCalculatorConfig(m, inputs); }
    public LogicCalculatorConfig withInputs(int n) { return new LogicCalculatorConfig(mode, n); }

    @Override public LogicType type() { return LogicCalculator.TYPE; }
    @Override public IntRange inputPortsAllowed() { return IN; }
    @Override public int inputPorts() { return inputs; }
    @Override public IntRange outputPortsAllowed() { return ONE; }
    @Override public int outputPorts() { return 1; }

    @Override public List<ConfigField> fields() {
        return Arrays.asList(
                ConfigField.<LogicCalculatorConfig>choice("Mode", Arrays.asList(CalculatorMode.ADDITION.label, CalculatorMode.SUBTRACTION.label),
                        c -> c.mode.ordinal(), (c, v) -> c.withMode(CalculatorMode.byOrdinal(v))),
                ConfigField.<LogicCalculatorConfig>integer("Inputs", 2, 10, c -> c.inputs, LogicCalculatorConfig::withInputs));
    }

    @Override public boolean equals(Object o) {
        return o instanceof LogicCalculatorConfig && ((LogicCalculatorConfig) o).mode == mode && ((LogicCalculatorConfig) o).inputs == inputs;
    }
    @Override public int hashCode() { return mode.ordinal() * 31 + inputs; }
}
