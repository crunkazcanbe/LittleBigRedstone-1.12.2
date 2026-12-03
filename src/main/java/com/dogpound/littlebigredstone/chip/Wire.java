package com.dogpound.littlebigredstone.chip;

import net.minecraft.nbt.NBTTagCompound;

/** A redstone-bit wire from one component's output port to another's input port. Ported from Little Big Redstone (Swedz, MIT). */
public final class Wire {
    public final int outSlot, outIndex, inSlot, inIndex;

    public Wire(int outSlot, int outIndex, int inSlot, int inIndex) {
        this.outSlot = outSlot;
        this.outIndex = outIndex;
        this.inSlot = inSlot;
        this.inIndex = inIndex;
    }

    public NBTTagCompound writeToNBT() {
        NBTTagCompound t = new NBTTagCompound();
        t.setInteger("os", outSlot); t.setInteger("oi", outIndex);
        t.setInteger("is", inSlot); t.setInteger("ii", inIndex);
        return t;
    }

    public static Wire fromNBT(NBTTagCompound t) {
        return new Wire(t.getInteger("os"), t.getInteger("oi"), t.getInteger("is"), t.getInteger("ii"));
    }

    @Override public boolean equals(Object o) {
        if (!(o instanceof Wire)) return false;
        Wire w = (Wire) o;
        return w.outSlot == outSlot && w.outIndex == outIndex && w.inSlot == inSlot && w.inIndex == inIndex;
    }
    @Override public int hashCode() { return ((outSlot * 31 + outIndex) * 31 + inSlot) * 31 + inIndex; }
}
