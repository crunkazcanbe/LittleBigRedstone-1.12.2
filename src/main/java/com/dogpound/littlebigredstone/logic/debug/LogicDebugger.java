package com.dogpound.littlebigredstone.logic.debug;

import com.dogpound.littlebigredstone.chip.*;
import net.minecraft.nbt.NBTTagCompound;

import java.util.ArrayList;
import java.util.List;

/**
 * Debugger: does nothing by itself; having one on a chip turns the chip's debug mode on, and the editor then draws
 * each component's slot number ("#3") and its place(s) in the tick order. Same as Little Big Redstone's LogicDebugger (Swedz, MIT).
 */
public final class LogicDebugger extends LogicComponent {
    public static final LogicType TYPE = new LogicType("debugger", "Debugger", 'D', LogicDebugger::new,
            LogicDebuggerConfig::defaults, LogicDebuggerConfig::read);

    public LogicDebugger() { super(TYPE); }

    @Override public LogicType type() { return TYPE; }

    @Override protected void processTickInternal(LogicContext context, int[] inputs) {}
    @Override public int output(int index) { return 0; }
    @Override protected void writeState(NBTTagCompound tag) {}
    @Override protected void readState(NBTTagCompound tag) {}

    /** the chip's debug mode (original: LogicComponents.isDebug) */
    public static boolean isDebug(LogicComponents components) {
        for (LogicEntry e : components) if (e.component instanceof LogicDebugger) return true;
        return false;
    }

    /** positions of this slot in the tick order, as the original's debug overlay draws them under "#slot" */
    public static List<Integer> traversalIndexes(LogicComponents components, int slot) {
        List<Integer> out = new ArrayList<>();
        List<LogicEntry> order = components.traversal();
        for (int i = 0; i < order.size(); i++) if (order.get(i).slot == slot) out.add(i);
        return out;
    }
}
