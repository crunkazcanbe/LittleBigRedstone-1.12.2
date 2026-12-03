package com.dogpound.littlebigredstone.chip;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;

import java.util.*;

/** All logic components on a chip, by slot, plus the cached tick order. Ported from Little Big Redstone (Swedz, MIT). */
public final class LogicComponents implements Iterable<LogicEntry> {
    private final Microchip microchip;
    private final Map<Integer, LogicEntry> bySlot = new LinkedHashMap<>();
    private List<LogicEntry> traversal = Collections.emptyList();

    LogicComponents(Microchip microchip) {
        this.microchip = microchip;
    }

    public LogicEntry get(int slot) { return bySlot.get(slot); }
    public boolean has(int slot) { return bySlot.containsKey(slot); }
    public int size() { return bySlot.size(); }
    public List<LogicEntry> traversal() { return traversal; }

    @Override public Iterator<LogicEntry> iterator() { return bySlot.values().iterator(); }

    /** lowest free slot number */
    public int nextSlot() {
        int s = 0;
        while (bySlot.containsKey(s)) s++;
        return s;
    }

    public LogicEntry add(int x, int y, LogicComponent component) {
        LogicEntry e = new LogicEntry(nextSlot(), x, y, component);
        bySlot.put(e.slot, e);
        return e;
    }

    public LogicEntry remove(int slot) {
        return bySlot.remove(slot);
    }

    public void clear() { bySlot.clear(); }

    public void rebuildTraversal() {
        traversal = LogicTraversal.buildOrder(microchip);
        for (LogicEntry e : this) e.component.updateConfigValidState(this);
    }

    NBTTagList writeToNBT() {
        NBTTagList list = new NBTTagList();
        for (LogicEntry e : this) {
            NBTTagCompound t = e.component.writeToNBT();
            t.setInteger("slot", e.slot);
            t.setInteger("x", e.x);
            t.setInteger("y", e.y);
            list.appendTag(t);
        }
        return list;
    }

    void readFromNBT(NBTTagList list) {
        bySlot.clear();
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound t = list.getCompoundTagAt(i);
            LogicComponent c = LogicComponent.fromNBT(t);
            if (c == null) continue;                       // unknown type: dropped (its wires get cleaned up too)
            int slot = t.getInteger("slot");
            bySlot.put(slot, new LogicEntry(slot, t.getInteger("x"), t.getInteger("y"), c));
        }
    }
}
