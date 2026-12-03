package com.dogpound.littlebigredstone.logic.latch;

import com.dogpound.littlebigredstone.chip.LogicComponent;
import com.dogpound.littlebigredstone.chip.LogicContext;
import com.dogpound.littlebigredstone.chip.LogicType;
import net.minecraft.nbt.NBTTagCompound;

/**
 * On each OFF -> ON edge of the input the output toggles: ON (= the input's strength) or OFF.
 * Same behaviour as Little Big Redstone's TFlipFlop (Swedz, MIT). Board texture: on/off by output(0) > 0.
 */
public final class TFlipFlop extends LogicComponent {
    public static final LogicType TYPE = new LogicType("t_flip_flop", "T Flip-Flop", 'T', TFlipFlop::new,
            LatchConfig::tFlipFlop, tag -> LatchConfig.tFlipFlop());

    private boolean lastInputState;
    private int outputState;

    public TFlipFlop() { super(TYPE); }

    @Override public LogicType type() { return TYPE; }

    @Override
    protected void processTickInternal(LogicContext context, int[] inputs) {
        int input = inputs[0];
        if (!lastInputState && input > 0) {
            outputState = outputState > 0 ? 0 : input;
            context.markDirty(this);
        }
        lastInputState = input > 0;
    }

    public boolean lastInput() { return lastInputState; }

    @Override public int output(int index) { return outputState; }

    /** like the original's OnOffLogicRenderer */
    @Override public String iconName() { return type().id + (outputState > 0 ? "_on" : "_off"); }

    @Override protected void writeState(NBTTagCompound tag) {
        tag.setBoolean("last_input", lastInputState);
        tag.setByte("out", (byte) outputState);
    }
    @Override protected void readState(NBTTagCompound tag) {
        lastInputState = tag.getBoolean("last_input");
        outputState = tag.getByte("out");
    }
}
