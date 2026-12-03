package com.dogpound.littlebigredstone.logic.randomizer;

import com.dogpound.littlebigredstone.chip.ConfigField;
import com.dogpound.littlebigredstone.chip.IntRange;
import com.dogpound.littlebigredstone.chip.LogicConfig;
import com.dogpound.littlebigredstone.chip.LogicType;
import net.minecraft.nbt.NBTTagCompound;

import java.util.Arrays;
import java.util.List;

/**
 * Randomizer settings: 1-10 outputs and the chance (0-1, edited as 1-100 %) that one random output is ON each tick
 * while the input is ON. Defaults as in Little Big Redstone (Swedz, MIT): 1 output, 100 %.
 */
public final class LogicRandomizerConfig implements LogicConfig {
    private static final IntRange ONE = new IntRange(1, 1), OUTPUTS = new IntRange(1, 10);

    public final int outputs;
    public final float chance;

    public LogicRandomizerConfig(int outputs, float chance) {
        this.outputs = OUTPUTS.clamp(outputs);
        this.chance = chance;
    }

    public static LogicRandomizerConfig defaults() { return new LogicRandomizerConfig(1, 1); }

    public static LogicRandomizerConfig read(NBTTagCompound t) {
        LogicRandomizerConfig d = defaults();
        return new LogicRandomizerConfig(
                t.hasKey("outputs") ? t.getInteger("outputs") : d.outputs,
                t.hasKey("chance") ? t.getFloat("chance") : d.chance);
    }

    @Override public void writeToNBT(NBTTagCompound t) {
        t.setInteger("outputs", outputs);
        t.setFloat("chance", chance);
    }

    @Override public LogicType type() { return LogicRandomizer.TYPE; }
    @Override public IntRange inputPortsAllowed() { return ONE; }
    @Override public int inputPorts() { return 1; }
    @Override public IntRange outputPortsAllowed() { return OUTPUTS; }
    @Override public int outputPorts() { return outputs; }

    @Override public List<ConfigField> fields() {
        return Arrays.asList(
                ConfigField.<LogicRandomizerConfig>integer("Outputs", OUTPUTS.min, OUTPUTS.max,
                        c -> c.outputs, (c, v) -> new LogicRandomizerConfig(v, c.chance)),
                ConfigField.<LogicRandomizerConfig>integer("Chance (%)", 1, 100,
                        c -> Math.round(c.chance * 100), (c, v) -> new LogicRandomizerConfig(c.outputs, v / 100f)));
    }

    @Override public boolean equals(Object o) {
        return o instanceof LogicRandomizerConfig && ((LogicRandomizerConfig) o).outputs == outputs
                && Float.compare(((LogicRandomizerConfig) o).chance, chance) == 0;
    }
    @Override public int hashCode() { return outputs * 31 + Float.floatToIntBits(chance); }
}
