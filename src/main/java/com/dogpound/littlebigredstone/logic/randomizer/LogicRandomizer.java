package com.dogpound.littlebigredstone.logic.randomizer;

import com.dogpound.littlebigredstone.chip.LogicComponent;
import com.dogpound.littlebigredstone.chip.LogicContext;
import com.dogpound.littlebigredstone.chip.LogicType;
import net.minecraft.nbt.NBTTagCompound;

import java.util.Random;

/**
 * While the input is ON, each tick (with the set chance) one random output carries the input signal.
 * Same tick logic as Little Big Redstone's LogicRandomizer (Swedz, MIT).
 */
public final class LogicRandomizer extends LogicComponent {
    public static final LogicType TYPE = new LogicType("randomizer", "Randomizer", '?',
            LogicRandomizer::new, LogicRandomizerConfig::defaults, LogicRandomizerConfig::read);

    private static final Random RANDOM = new Random();

    private int outputIndex = -1, outputState;

    public LogicRandomizer() { super(TYPE); }

    @Override public LogicType type() { return TYPE; }

    public int outputIndex() { return outputIndex; }

    @Override
    protected void processTickInternal(LogicContext context, int[] inputs) {
        LogicRandomizerConfig c = (LogicRandomizerConfig) config;
        int originalOutputIndex = outputIndex;
        int input = inputs[0];
        if (input > 0 && RANDOM.nextFloat() <= c.chance) {
            outputIndex = RANDOM.nextInt(c.outputPorts());
            outputState = input;
        } else {
            outputIndex = -1;
            outputState = 0;
        }
        if (originalOutputIndex != outputIndex) context.markDirty(this);
    }

    @Override public int output(int index) { return index == outputIndex ? outputState : 0; }

    @Override protected void writeState(NBTTagCompound tag) {
        tag.setInteger("outputIndex", outputIndex);
        tag.setInteger("output", outputState);
    }

    @Override protected void readState(NBTTagCompound tag) {
        outputIndex = tag.hasKey("outputIndex") ? Math.max(-1, Math.min(9, tag.getInteger("outputIndex"))) : -1;
        outputState = tag.getInteger("output");
    }
}
