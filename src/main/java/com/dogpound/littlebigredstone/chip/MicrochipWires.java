package com.dogpound.littlebigredstone.chip;

import net.minecraft.nbt.NBTTagList;

import java.util.*;

/** The wires of a chip, indexed both ways. Ported from Little Big Redstone (Swedz, MIT). */
public final class MicrochipWires implements Iterable<Wire> {
    private final Set<Wire> wires = new LinkedHashSet<>();

    public boolean add(Wire w) { return wires.add(w); }
    public boolean remove(Wire w) { return wires.remove(w); }
    public void clear() { wires.clear(); }
    public int size() { return wires.size(); }

    @Override public Iterator<Wire> iterator() { return wires.iterator(); }

    public List<Wire> getByInputSlot(int slot) {
        List<Wire> out = new ArrayList<>();
        for (Wire w : wires) if (w.inSlot == slot) out.add(w);
        return out;
    }

    public List<Wire> getByOutputSlot(int slot) {
        List<Wire> out = new ArrayList<>();
        for (Wire w : wires) if (w.outSlot == slot) out.add(w);
        return out;
    }

    /** drop every wire touching a slot (the component was removed) */
    public void removeSlot(int slot) {
        wires.removeIf(w -> w.inSlot == slot || w.outSlot == slot);
    }

    NBTTagList writeToNBT() {
        NBTTagList l = new NBTTagList();
        for (Wire w : wires) l.appendTag(w.writeToNBT());
        return l;
    }

    void readFromNBT(NBTTagList l) {
        wires.clear();
        for (int i = 0; i < l.tagCount(); i++) wires.add(Wire.fromNBT(l.getCompoundTagAt(i)));
    }
}
