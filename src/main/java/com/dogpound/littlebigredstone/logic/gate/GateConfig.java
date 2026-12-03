package com.dogpound.littlebigredstone.logic.gate;

import com.dogpound.littlebigredstone.chip.IntRange;
import com.dogpound.littlebigredstone.chip.LogicConfig;
import com.dogpound.littlebigredstone.chip.LogicType;
import net.minecraft.nbt.NBTTagCompound;

/**
 * Gate settings: number of inputs (2-10 for AND/OR/XOR/NAND/NOR, always 1 for NOT), one output.
 * Ported from Little Big Redstone's Multi/SingleLogicGateConfig (Swedz, MIT).
 */
public final class GateConfig implements LogicConfig {
    private static final IntRange MULTI = new IntRange(2, 10), SINGLE = new IntRange(1, 1), ONE = new IntRange(1, 1);

    private final LogicType type;
    private final boolean single;
    private final int inputs;

    public GateConfig(LogicType type, boolean single, int inputs) {
        this.type = type;
        this.single = single;
        this.inputs = inputPortsAllowed().clamp(inputs);
    }

    public static GateConfig multi(LogicType type) { return new GateConfig(type, false, MULTI.min); }
    public static GateConfig single(LogicType type) { return new GateConfig(type, true, 1); }

    public GateConfig withInputs(int n) { return new GateConfig(type, single, n); }
    public int inputs() { return inputs; }

    @Override public LogicType type() { return type; }
    @Override public IntRange inputPortsAllowed() { return single ? SINGLE : MULTI; }
    @Override public int inputPorts() { return inputs; }
    @Override public IntRange outputPortsAllowed() { return ONE; }
    @Override public int outputPorts() { return 1; }

    @Override
    public java.util.List<com.dogpound.littlebigredstone.chip.ConfigField> fields() {
        if (single) return java.util.Collections.emptyList();
        return java.util.Collections.singletonList(com.dogpound.littlebigredstone.chip.ConfigField.<GateConfig>integer(
                "Inputs", MULTI.min, MULTI.max, GateConfig::inputs, GateConfig::withInputs));
    }

    @Override public void writeToNBT(NBTTagCompound tag) {
        if (!single) tag.setByte("inputs", (byte) inputs);
    }

    @Override public boolean equals(Object o) {
        return o instanceof GateConfig && ((GateConfig) o).type.equals(type) && ((GateConfig) o).inputs == inputs;
    }
    @Override public int hashCode() { return type.hashCode() * 31 + inputs; }
}
