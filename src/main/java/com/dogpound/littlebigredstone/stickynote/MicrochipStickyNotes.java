package com.dogpound.littlebigredstone.stickynote;

import com.dogpound.littlebigredstone.chip.LogicEntry;
import com.dogpound.littlebigredstone.chip.Microchip;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagList;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** The sticky notes on one microchip, by slot (MicrochipStickyNotes, Swedz, MIT). Saved under the chip's "notes" key. */
public final class MicrochipStickyNotes implements Iterable<StickyNoteEntry> {
    /** the 1.12 editor grid, same as PacketEdit.GRID_W/H */
    public static final int GRID_W = 480, GRID_H = 256;

    private final Map<Integer, StickyNoteEntry> bySlot = new TreeMap<>();

    @Override public Iterator<StickyNoteEntry> iterator() { return bySlot.values().iterator(); }
    public StickyNoteEntry get(int slot) { return bySlot.get(slot); }
    public int size() { return bySlot.size(); }
    public boolean isEmpty() { return bySlot.isEmpty(); }
    public void clear() { bySlot.clear(); }
    public StickyNoteEntry remove(int slot) { return bySlot.remove(slot); }

    private int nextSlot() {
        int s = 0;
        while (bySlot.containsKey(s)) s++;
        return s;
    }

    /** does a box overlap a note? (pieces may not be placed onto notes either) */
    public boolean overlaps(int x, int y, int w, int h) {
        for (StickyNoteEntry e : bySlot.values()) if (e.overlaps(x, y, w, h)) return true;
        return false;
    }

    public StickyNoteEntry at(int px, int py) {
        for (StickyNoteEntry e : bySlot.values()) if (e.contains(px, py)) return e;
        return null;
    }

    /** inside the grid and clear of every note and logic piece (Microchip.canFit) */
    public static boolean canPlace(Microchip chip, int x, int y) {
        int s = StickyNoteEntry.SIZE;
        if (x < 0 || y < 0 || x + s > GRID_W || y + s > GRID_H) return false;
        if (chip.notes().overlaps(x, y, s, s)) return false;
        for (LogicEntry e : chip.components()) {
            int w = e.component.size().widthPixels(), h = e.component.size().heightPixels();
            if (x < e.x + w && e.x < x + s && y < e.y + h && e.y < y + s) return false;
        }
        return true;
    }

    /** @return the new note, or null if it doesn't fit */
    public StickyNoteEntry add(Microchip chip, int x, int y, int color, String text, int textColor, boolean editable) {
        if (!canPlace(chip, x, y)) return null;
        StickyNoteEntry e = new StickyNoteEntry(nextSlot(), x, y, color, text, textColor, editable);
        bySlot.put(e.slot, e);
        return e;
    }

    public NBTTagList writeToNBT() {
        NBTTagList list = new NBTTagList();
        for (StickyNoteEntry e : bySlot.values()) list.appendTag(e.writeToNBT());
        return list;
    }

    public void readFromNBT(NBTTagList list) {
        bySlot.clear();
        for (int i = 0; i < list.tagCount(); i++) {
            StickyNoteEntry e = StickyNoteEntry.readFromNBT(list.getCompoundTagAt(i));
            bySlot.put(e.slot, e);
        }
    }

    /**
     * Floppy disk install, for ProgramInstaller (FloppyDiskInstaller, Swedz, MIT): each note in the program costs a
     * sticky note of the same colour. The chip's own notes are used first (blank ones first), then the inventory's
     * (blank ones first); the chip's notes that aren't needed come back with their text. Creative is free.
     * @return the missing item's name, or null when it can be (simulate) / was paid
     */
    public static String install(EntityPlayer p, Microchip program, Microchip current, boolean simulate) {
        if (p.capabilities.isCreativeMode) return null;
        for (int c = 0; c < 16; c++) {
            int need = 0;
            for (StickyNoteEntry e : program.notes()) if (e.color == c) need++;
            List<StickyNoteEntry> old = new ArrayList<>();
            for (StickyNoteEntry e : current.notes()) if (e.color == c) old.add(e);
            old.sort((a, b) -> Boolean.compare(!a.text.isEmpty(), !b.text.isEmpty()));
            int reuse = Math.min(need, old.size()), missing = need - reuse;
            if (simulate) {
                int have = 0;
                for (ItemStack s : p.inventory.mainInventory) if (ItemStickyNote.is(s) && ItemStickyNote.color(s) == c) have += s.getCount();
                if (have < missing) return new ItemStack(StickyNoteRegistry.STICKY_NOTE, 1, c).getDisplayName();
                continue;
            }
            for (int pass = 0; pass < 2 && missing > 0; pass++)          // blank notes first, then written ones
                for (ItemStack s : p.inventory.mainInventory) {
                    if (missing == 0) break;
                    if (!ItemStickyNote.is(s) || ItemStickyNote.color(s) != c || (pass == 0 && !ItemStickyNote.text(s).isEmpty())) continue;
                    int n = Math.min(missing, s.getCount());
                    s.shrink(n);
                    missing -= n;
                }
            for (StickyNoteEntry e : old.subList(reuse, old.size())) {
                ItemStack s = ItemStickyNote.of(e);
                if (!p.inventory.addItemStackToInventory(s)) p.dropItem(s, false);
            }
        }
        return null;
    }
}
