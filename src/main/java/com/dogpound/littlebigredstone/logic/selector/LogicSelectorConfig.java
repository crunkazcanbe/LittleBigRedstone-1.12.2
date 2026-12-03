package com.dogpound.littlebigredstone.logic.selector;

import com.dogpound.littlebigredstone.chip.ConfigField;
import com.dogpound.littlebigredstone.chip.IntRange;
import com.dogpound.littlebigredstone.chip.LogicConfig;
import com.dogpound.littlebigredstone.chip.LogicType;
import net.minecraft.nbt.NBTTagCompound;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * Selector settings: mode, 2-10 outputs, pass signal. Counter mode has 2 inputs, setter mode one input per output.
 * Defaults as in Little Big Redstone (Swedz, MIT): counter, 2 outputs, pass signal on.
 */
public final class LogicSelectorConfig implements LogicConfig {
    private static final IntRange PORTS = new IntRange(2, 10);

    public final LogicSelectorMode mode;
    public final int outputs;
    public final boolean passSignal;

    public LogicSelectorConfig(LogicSelectorMode mode, int outputs, boolean passSignal) {
        this.mode = mode;
        this.outputs = PORTS.clamp(outputs);
        this.passSignal = passSignal;
    }

    public static LogicSelectorConfig defaults() { return new LogicSelectorConfig(LogicSelectorMode.COUNTER, 2, true); }

    public static LogicSelectorConfig read(NBTTagCompound t) {
        LogicSelectorConfig d = defaults();
        return new LogicSelectorConfig(
                t.hasKey("mode") ? LogicSelectorMode.byName(t.getString("mode"), d.mode) : d.mode,
                t.hasKey("outputs") ? t.getInteger("outputs") : d.outputs,
                t.hasKey("pass_signal") ? t.getBoolean("pass_signal") : d.passSignal);
    }

    @Override public void writeToNBT(NBTTagCompound t) {
        t.setString("mode", mode.name().toLowerCase(Locale.ROOT));
        t.setInteger("outputs", outputs);
        t.setBoolean("pass_signal", passSignal);
    }

    @Override public LogicType type() { return LogicSelector.TYPE; }
    @Override public IntRange inputPortsAllowed() { return PORTS; }
    @Override public int inputPorts() { return mode == LogicSelectorMode.COUNTER ? 2 : outputs; }
    @Override public IntRange outputPortsAllowed() { return PORTS; }
    @Override public int outputPorts() { return outputs; }

    @Override public List<ConfigField> fields() {
        return Arrays.asList(
                ConfigField.<LogicSelectorConfig>choice("Mode", Arrays.asList("Counter", "Setter"),
                        c -> c.mode.ordinal(), (c, v) -> new LogicSelectorConfig(LogicSelectorMode.values()[v], c.outputs, c.passSignal)),
                ConfigField.<LogicSelectorConfig>integer("Outputs", PORTS.min, PORTS.max,
                        c -> c.outputs, (c, v) -> new LogicSelectorConfig(c.mode, v, c.passSignal)),
                ConfigField.<LogicSelectorConfig>bool("Pass Signal",
                        c -> c.passSignal, (c, v) -> new LogicSelectorConfig(c.mode, c.outputs, v)));
    }

    @Override public boolean equals(Object o) {
        if (!(o instanceof LogicSelectorConfig)) return false;
        LogicSelectorConfig c = (LogicSelectorConfig) o;
        return c.mode == mode && c.outputs == outputs && c.passSignal == passSignal;
    }
    @Override public int hashCode() { return (mode.ordinal() * 31 + outputs) * 2 + (passSignal ? 1 : 0); }
}
