package com.dogpound.littlebigredstone.chip;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.util.Constants;

/**
 * A microchip's circuit: components + wires, ticked in dependency order.
 * Ported from Little Big Redstone's Microchip (Swedz, MIT); codecs replaced by NBT.
 */
public final class Microchip {
    private final LogicComponents components = new LogicComponents(this);
    private final MicrochipWires wires = new MicrochipWires();
    private final com.dogpound.littlebigredstone.stickynote.MicrochipStickyNotes notes = new com.dogpound.littlebigredstone.stickynote.MicrochipStickyNotes();
    private boolean dirty;

    public Microchip() {
        components.rebuildTraversal();
    }

    public LogicComponents components() { return components; }
    public MicrochipWires wires() { return wires; }
    /** sticky notes stuck on the grid (labels only, no logic) */
    public com.dogpound.littlebigredstone.stickynote.MicrochipStickyNotes notes() { return notes; }

    public boolean isDirty() { return dirty; }
    public void markClean() { dirty = false; }

    /** call after any edit (component/wire added, moved or removed) */
    public void markDirty() {
        components.rebuildTraversal();
        dirty = true;
    }

    public LogicEntry addComponent(int x, int y, LogicComponent c) {
        LogicEntry e = components.add(x, y, c);
        markDirty();
        return e;
    }

    public void removeComponent(int slot) {
        if (components.remove(slot) != null) {
            wires.removeSlot(slot);
            markDirty();
        }
    }

    /** connect output port of one component to an input port of another; false if invalid */
    public boolean connect(int outSlot, int outIndex, int inSlot, int inIndex) {
        LogicEntry from = components.get(outSlot), to = components.get(inSlot);
        if (from == null || to == null || outSlot == inSlot) return false;
        if (outIndex < 0 || outIndex >= from.component.outputPorts() || inIndex < 0 || inIndex >= to.component.inputPorts()) return false;
        // like the original: an input port takes ONE wire (outputs may fan out to many)
        for (Wire w : wires.getByInputSlot(inSlot)) if (w.inIndex == inIndex) return false;
        boolean added = wires.add(new Wire(outSlot, outIndex, inSlot, inIndex));
        if (added) markDirty();
        return added;
    }

    public void clear() {
        components.clear();
        wires.clear();
        notes.clear();
        markDirty();
    }

    /** one logic tick: every component in order, each input = first non-zero wire feeding that port */
    public void tickLogic(LogicContext context) {
        for (LogicEntry entry : components.traversal()) {
            int total = entry.component.inputPorts();
            int[] inputs = new int[total];
            if (total > 0) {
                for (Wire w : wires.getByInputSlot(entry.slot)) {
                    if (w.inIndex < 0 || w.inIndex >= total || inputs[w.inIndex] > 0) continue;
                    LogicEntry src = components.get(w.outSlot);
                    if (src == null) continue;
                    int signal = src.component.output(w.outIndex);
                    if (signal > 0) inputs[w.inIndex] = signal;
                }
            }
            entry.component.processTick(context, inputs);
        }
    }

    public NBTTagCompound writeToNBT() {
        NBTTagCompound t = new NBTTagCompound();
        t.setTag("components", components.writeToNBT());
        t.setTag("wires", wires.writeToNBT());
        if (!notes.isEmpty()) t.setTag("notes", notes.writeToNBT());
        return t;
    }

    public void readFromNBT(NBTTagCompound t) {
        components.readFromNBT(t.getTagList("components", Constants.NBT.TAG_COMPOUND));
        wires.readFromNBT(t.getTagList("wires", Constants.NBT.TAG_COMPOUND));
        notes.readFromNBT(t.getTagList("notes", Constants.NBT.TAG_COMPOUND));   // old saves: no key -> no notes
        // tampered / outdated saves: drop wires whose ends no longer exist (same as the original)
        java.util.List<Wire> dangling = new java.util.ArrayList<>();
        for (Wire w : wires) if (!components.has(w.outSlot) || !components.has(w.inSlot)) dangling.add(w);
        for (Wire w : dangling) wires.remove(w);
        components.rebuildTraversal();
    }
}
