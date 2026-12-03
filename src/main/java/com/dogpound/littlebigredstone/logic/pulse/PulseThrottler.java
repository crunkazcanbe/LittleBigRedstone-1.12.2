package com.dogpound.littlebigredstone.logic.pulse;

import com.dogpound.littlebigredstone.chip.LogicComponent;
import com.dogpound.littlebigredstone.chip.LogicContext;
import com.dogpound.littlebigredstone.chip.LogicType;
import net.minecraft.nbt.NBTTagCompound;

/**
 * Turns a rising edge into a pulse of the set duration (or, at duration 0, follows the input).
 * Same tick logic as Little Big Redstone's PulseThrottler (Swedz, MIT).
 */
public final class PulseThrottler extends LogicComponent {
    public static final LogicType TYPE = new LogicType("pulse_throttler", "Pulse Throttler", 'P',
            PulseThrottler::new, PulseThrottlerConfig::defaults, PulseThrottlerConfig::read);

    private boolean lastInputState;
    private long processedTicks;
    private int storedSignal;
    private int outputState;

    public PulseThrottler() { super(TYPE); }

    @Override public LogicType type() { return TYPE; }

    public long processedTicks() { return processedTicks; }

    @Override
    protected void processTickInternal(LogicContext context, int[] inputs) {
        PulseThrottlerConfig c = (PulseThrottlerConfig) config;
        int originalOutputState = outputState;
        int input = inputs[0];
        boolean output = false;
        boolean changed = false;

        if (c.outputDuration > 0) {
            if (processedTicks >= c.outputDuration) {
                processedTicks = 0;
                changed = true;
            } else if (processedTicks > 0) {
                processedTicks++;
                output = true;
                changed = true;
            } else if (!lastInputState && input > 0) {
                storedSignal = input;
                processedTicks++;
                output = true;
                changed = true;
            }
        } else {
            output = input > 0;
            storedSignal = input;
        }

        outputState = output ? (c.signalStrength == 0 ? storedSignal : c.signalStrength) : 0;
        if (outputState == 0) storedSignal = 0;
        if (changed || originalOutputState != outputState) context.markDirty(this);
        lastInputState = input > 0;
    }

    @Override public int output(int index) { return outputState; }

    @Override protected void writeState(NBTTagCompound tag) {
        tag.setBoolean("last_input", lastInputState);
        tag.setLong("processed_ticks", processedTicks);
        tag.setInteger("stored_signal", storedSignal);
        tag.setInteger("output", outputState);
    }

    @Override protected void readState(NBTTagCompound tag) {
        lastInputState = tag.getBoolean("last_input");
        processedTicks = tag.getLong("processed_ticks");
        storedSignal = tag.getInteger("stored_signal");
        outputState = tag.getInteger("output");
    }
}
