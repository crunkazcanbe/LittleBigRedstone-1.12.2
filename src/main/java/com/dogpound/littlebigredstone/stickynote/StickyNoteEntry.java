package com.dogpound.littlebigredstone.stickynote;

import net.minecraft.nbt.NBTTagCompound;

/** A 16x16 sticky note stuck on a microchip's grid (StickyNoteEntry, Swedz, MIT). */
public final class StickyNoteEntry {
    public static final int SIZE = 16;

    public final int slot, x, y, color;
    public String text;
    public int textColor;
    public final boolean editable;

    public StickyNoteEntry(int slot, int x, int y, int color, String text, int textColor, boolean editable) {
        this.slot = slot;
        this.x = x;
        this.y = y;
        this.color = color & 15;
        this.text = text == null ? "" : text;
        this.textColor = textColor & 15;
        this.editable = editable;
    }

    public boolean overlaps(int ox, int oy, int w, int h) {
        return ox < x + SIZE && x < ox + w && oy < y + SIZE && y < oy + h;
    }

    public boolean contains(int px, int py) { return px >= x && py >= y && px < x + SIZE && py < y + SIZE; }

    public NBTTagCompound writeToNBT() {
        NBTTagCompound t = new NBTTagCompound();
        t.setInteger("slot", slot);
        t.setInteger("x", x);
        t.setInteger("y", y);
        t.setByte("color", (byte) color);
        t.setString("note", text);
        t.setByte("text_color", (byte) textColor);
        t.setBoolean("editable", editable);
        return t;
    }

    public static StickyNoteEntry readFromNBT(NBTTagCompound t) {
        int color = t.getByte("color");
        return new StickyNoteEntry(t.getInteger("slot"), t.getInteger("x"), t.getInteger("y"), color,
                StickyNoteData.sanitize(t.getString("note")),
                t.hasKey("text_color") ? t.getByte("text_color") : StickyNoteData.defaultTextColor(color),
                !t.hasKey("editable") || t.getBoolean("editable"));
    }
}
