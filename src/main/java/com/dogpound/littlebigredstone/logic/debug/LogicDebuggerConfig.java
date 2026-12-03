package com.dogpound.littlebigredstone.logic.debug;

import com.dogpound.littlebigredstone.chip.*;
import net.minecraft.nbt.NBTTagCompound;

/** Debugger has no settings and no ports. Only ONE debugger per chip (the original refuses a second). Ported from Little Big Redstone (Swedz, MIT). */
public final class LogicDebuggerConfig implements LogicConfig {
    private static final IntRange NONE = new IntRange(0, 0);

    /** a new instance each time: checkValid tells debuggers apart by config identity */
    public static LogicDebuggerConfig defaults() { return new LogicDebuggerConfig(); }
    public static LogicDebuggerConfig read(NBTTagCompound t) { return defaults(); }

    @Override public void writeToNBT(NBTTagCompound t) {}

    @Override public LogicType type() { return LogicDebugger.TYPE; }
    @Override public IntRange inputPortsAllowed() { return NONE; }
    @Override public int inputPorts() { return 0; }
    @Override public IntRange outputPortsAllowed() { return NONE; }
    @Override public int outputPorts() { return 0; }

    /** only the first debugger on the chip is valid */
    @Override public boolean checkValid(LogicComponents components) {
        for (LogicEntry e : components)
            if (e.component instanceof LogicDebugger) return e.component.config() == this;
        return true;
    }
}
