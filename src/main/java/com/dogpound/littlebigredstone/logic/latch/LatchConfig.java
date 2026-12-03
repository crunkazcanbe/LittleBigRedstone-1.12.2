package com.dogpound.littlebigredstone.logic.latch;

import com.dogpound.littlebigredstone.chip.IntRange;
import com.dogpound.littlebigredstone.chip.LogicConfig;
import com.dogpound.littlebigredstone.chip.LogicType;
import net.minecraft.nbt.NBTTagCompound;

/**
 * Settings-free config of the latches: T flip-flop (1 input) and RS NOR latch (2 inputs: set, reset), one output.
 * Stands in for Little Big Redstone's TFlipFlopConfig / RSNORLatchConfig (Swedz, MIT), which are empty records.
 */
public final class LatchConfig implements LogicConfig {
    private static final IntRange ONE = new IntRange(1, 1), TWO = new IntRange(2, 2);

    private final LogicType type;
    private final int inputs;

    private LatchConfig(LogicType type, int inputs) {
        this.type = type;
        this.inputs = inputs;
    }

    public static LatchConfig tFlipFlop() { return new LatchConfig(TFlipFlop.TYPE, 1); }
    public static LatchConfig rsNorLatch() { return new LatchConfig(RSNORLatch.TYPE, 2); }

    @Override public LogicType type() { return type; }
    @Override public IntRange inputPortsAllowed() { return inputs == 1 ? ONE : TWO; }
    @Override public int inputPorts() { return inputs; }
    @Override public IntRange outputPortsAllowed() { return ONE; }
    @Override public int outputPorts() { return 1; }
    @Override public void writeToNBT(NBTTagCompound tag) {}

    @Override public boolean equals(Object o) { return o instanceof LatchConfig && ((LatchConfig) o).type.equals(type); }
    @Override public int hashCode() { return type.hashCode(); }
}
