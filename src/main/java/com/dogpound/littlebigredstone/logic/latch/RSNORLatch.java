package com.dogpound.littlebigredstone.logic.latch;

import com.dogpound.littlebigredstone.chip.LogicComponent;
import com.dogpound.littlebigredstone.chip.LogicContext;
import com.dogpound.littlebigredstone.chip.LogicType;
import net.minecraft.nbt.NBTTagCompound;

/**
 * Input 0 = set (S), input 1 = reset (R). Reset ON -> output OFF; else set ON -> output = set's strength;
 * else the output holds. Same behaviour as Little Big Redstone's RSNORLatch (Swedz, MIT). Board texture: on/off by output(0) > 0.
 */
public final class RSNORLatch extends LogicComponent {
    public static final LogicType TYPE = new LogicType("rs_nor_latch", "RS NOR Latch", 'L', RSNORLatch::new,
            LatchConfig::rsNorLatch, tag -> LatchConfig.rsNorLatch());

    private int outputState;

    public RSNORLatch() { super(TYPE); }

    @Override public LogicType type() { return TYPE; }

    @Override
    protected void processTickInternal(LogicContext context, int[] inputs) {
        int before = outputState;
        int set = inputs[0], reset = inputs[1];
        if (reset > 0) outputState = 0;
        else if (set > 0) outputState = set;
        if (outputState != before) context.markDirty(this);
    }

    @Override public int output(int index) { return outputState; }

    /** like the original's OnOffLogicRenderer */
    @Override public String iconName() { return type().id + (outputState > 0 ? "_on" : "_off"); }

    @Override protected void writeState(NBTTagCompound tag) { tag.setByte("out", (byte) outputState); }
    @Override protected void readState(NBTTagCompound tag) { outputState = tag.getByte("out"); }
}
