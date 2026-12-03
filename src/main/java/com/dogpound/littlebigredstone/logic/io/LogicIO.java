package com.dogpound.littlebigredstone.logic.io;

import com.dogpound.littlebigredstone.chip.LogicComponent;
import com.dogpound.littlebigredstone.chip.LogicContext;
import com.dogpound.littlebigredstone.chip.LogicType;
import com.dogpound.littlebigredstone.chip.LogicTypes;
import net.minecraft.nbt.NBTTagCompound;

/**
 * Connects the circuit to the world on one side of the microchip block.
 * Input: outputs the incoming redstone power if it passes the comparison against the set strength, else 0.
 * Output: emits its input (or the set strength, if not 0) out of that side.
 * Same behaviour as Little Big Redstone's LogicIO (Swedz, MIT).
 */
public final class LogicIO extends LogicComponent {
    private int outputState;

    public LogicIO() {
        super(LogicTypes.IO);
    }

    @Override public LogicType type() { return LogicTypes.IO; }

    public LogicIOConfig ioConfig() { return (LogicIOConfig) config; }

    @Override public String iconName() { return ioConfig().input ? "io_input" : "io_output"; }

    @Override
    protected void processTickInternal(LogicContext context, int[] inputs) {
        LogicIOConfig c = ioConfig();
        int before = outputState;
        boolean powerChanged = false;
        if (c.input) {
            int signal = context.getInputPower(c.direction);
            outputState = c.comparison.test(signal, c.signalStrength) ? signal : 0;
        } else {
            outputState = inputs[0];
            int signal = outputState > 0 ? (c.signalStrength == 0 ? outputState : c.signalStrength) : 0;
            powerChanged = context.setOutputPower(c.direction, signal, c.strongPower);
        }
        if (powerChanged || outputState != before) context.markDirty(this);
    }

    @Override public int output(int index) { return outputState; }

    @Override protected void writeState(NBTTagCompound tag) { tag.setByte("out", (byte) outputState); }
    @Override protected void readState(NBTTagCompound tag) { outputState = tag.getByte("out"); }
}
