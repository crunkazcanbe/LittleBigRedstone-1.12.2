package com.dogpound.littlebigredstone.logic.sequencer;

import com.dogpound.littlebigredstone.chip.LogicComponent;
import com.dogpound.littlebigredstone.chip.LogicContext;
import com.dogpound.littlebigredstone.chip.LogicType;
import net.minecraft.nbt.NBTTagCompound;

/**
 * Delays a signal by the set number of ticks. Same tick logic as Little Big Redstone's LogicSequencer (Swedz, MIT):
 * the output is ON (passing the last ON input strength) on the tick after progress reaches the delay.
 */
public final class LogicSequencer extends LogicComponent {
    public static final LogicType TYPE = new LogicType("sequencer", "Sequencer", 'S',
            LogicSequencer::new, LogicSequencerConfig::defaults, LogicSequencerConfig::read);

    private long processedTicks;
    private int lastInput;
    private boolean outputState;

    public LogicSequencer() { super(TYPE); }

    @Override public LogicType type() { return TYPE; }

    private LogicSequencerConfig cfg() { return (LogicSequencerConfig) config; }

    public long processedTicks() { return processedTicks; }

    /** 0..1 progress (for the renderer's bar) */
    public float processedPercentage() { return Math.min((float) processedTicks / (float) cfg().outputDelay, 1); }

    @Override
    protected void processTickInternal(LogicContext context, int[] inputs) {
        LogicSequencerConfig c = cfg();
        long originalProcessedTicks = processedTicks;
        boolean originalOutputState = outputState;
        boolean input = inputs[0] > 0;
        boolean output = false;

        if (processedTicks >= c.outputDelay) {
            processedTicks = c.autoReset ? 0 : c.outputDelay;
            output = true;
        }
        outputState = output;

        if (c.resetPort && inputs[1] > 0) {
            processedTicks = 0;
        } else if (input) {
            lastInput = inputs[0];
            processedTicks++;
        } else if (processedTicks > 0) {
            if (c.mode == LogicSequencerMode.WEAK) processedTicks++;
            else if (c.mode == LogicSequencerMode.STRONG) processedTicks--;
        }

        if (originalProcessedTicks != processedTicks || output != originalOutputState) context.markDirty(this);
    }

    @Override public int output(int index) { return outputState ? lastInput : 0; }

    @Override protected void writeState(NBTTagCompound tag) {
        tag.setLong("processed_ticks", processedTicks);
        tag.setInteger("last_input", lastInput);
        tag.setBoolean("output", outputState);
    }

    @Override protected void readState(NBTTagCompound tag) {
        processedTicks = tag.hasKey("processed_ticks") ? tag.getLong("processed_ticks") : 1L; // original codec default
        lastInput = tag.getInteger("last_input");
        outputState = tag.getBoolean("output");
    }
}
