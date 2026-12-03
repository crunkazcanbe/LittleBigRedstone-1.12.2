package com.dogpound.littlebigredstone.stickynote;

import com.dogpound.littlebigredstone.Tags;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraftforge.common.util.Constants;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Each player's note board: sticky notes pinned anywhere on the HUD, positions stored as screen percentages so they
 * survive resizing (NoteBoardContents / NoteBoardStickyNote, Swedz, MIT). Saved in the player's persisted NBT, so it
 * is kept through death like the original's copyOnDeath attachment.
 */
public final class NoteBoard {
    public static final int DEFAULT_SIZE = 90, MIN_SIZE = 45, MAX_SIZE = 180, FULL_SIZE = 180, STEP_SIZE = 45;
    private static final String KEY = Tags.MOD_ID + ":note_board";

    public static final class Note {
        public final float x, y;
        public final int size;
        public final ItemStack stack;

        public Note(float x, float y, int size, ItemStack stack) {
            this.x = x;
            this.y = y;
            this.size = size;
            this.stack = stack;
        }

        public int x(int width) { return toPixel(x, width, size); }
        public int y(int height) { return toPixel(y, height, size); }
        public Note moveTo(float nx, float ny, int nsize) { return new Note(nx, ny, nsize, stack); }

        public Note withText(String text) {
            ItemStack s = stack.copy();
            ItemStickyNote.setText(s, text);
            return new Note(x, y, size, s);
        }

        NBTTagCompound write() {
            NBTTagCompound t = new NBTTagCompound();
            t.setFloat("x", x);
            t.setFloat("y", y);
            t.setInteger("size", size);
            t.setTag("stack", stack.writeToNBT(new NBTTagCompound()));
            return t;
        }

        static Note read(NBTTagCompound t) {
            return new Note(t.getFloat("x"), t.getFloat("y"), t.getInteger("size"), new ItemStack(t.getCompoundTag("stack")));
        }
    }

    public static boolean validSize(int size) { return size >= MIN_SIZE && size <= MAX_SIZE && size % STEP_SIZE == 0; }
    public static boolean validPos(float v) { return v >= 0 && v <= 1; }      // NaN fails too

    /** percentage -> top-left pixel: notes in the right/bottom 40 % hang from their far edge, the middle from the centre */
    public static int toPixel(float coord, int dimension, int size) {
        int raw = Math.round(coord * dimension);
        int offset = coord >= 0.6 ? -size : coord >= 0.4 ? -(size / 2) : 0;
        return raw + offset;
    }

    public static float toPercent(int coord, int dimension, int size) {
        int end = Math.round(dimension * 0.6f), middle = Math.round(dimension * 0.4f);
        int center = coord + size / 2;
        int offset = center >= end ? -size : center >= middle ? -(size / 2) : 0;
        return (float) (coord - offset) / dimension;
    }

    public static float clamp01(float v) { return v < 0 ? 0 : v > 1 ? 1 : v; }

    /** topmost note under the point, or -1 */
    public static int findAt(List<Note> notes, int x, int y, int width, int height) {
        for (int i = notes.size() - 1; i >= 0; i--) {
            Note n = notes.get(i);
            int nx = n.x(width), ny = n.y(height);
            if (x >= nx && y >= ny && x <= nx + n.size && y <= ny + n.size) return i;
        }
        return -1;
    }

    // ------------------------------------------------------------------ storage
    /** the client's copy, kept up to date by NoteBoardSync packets (and the note board screen's predictions) */
    public static List<Note> client = Collections.emptyList();

    public static List<Note> get(EntityPlayer p) {
        if (p.world.isRemote) return client;
        return read(p.getEntityData().getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG).getTagList(KEY, Constants.NBT.TAG_COMPOUND));
    }

    public static void set(EntityPlayer p, List<Note> notes) {
        if (p.world.isRemote) { client = new ArrayList<>(notes); return; }
        NBTTagCompound data = p.getEntityData();
        NBTTagCompound persisted = data.getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG);
        persisted.setTag(KEY, write(notes));
        data.setTag(EntityPlayer.PERSISTED_NBT_TAG, persisted);
        StickyNotePackets.syncBoard((EntityPlayerMP) p);
    }

    public static NBTTagList write(List<Note> notes) {
        NBTTagList l = new NBTTagList();
        for (Note n : notes) l.appendTag(n.write());
        return l;
    }

    public static List<Note> read(NBTTagList l) {
        List<Note> out = new ArrayList<>();
        for (int i = 0; i < l.tagCount(); i++) {
            Note n = Note.read(l.getCompoundTagAt(i));
            if (ItemStickyNote.is(n.stack) && n.size > 0) out.add(n);
        }
        return out;
    }

    // ------------------------------------------------------------------ the screen's container: just the player inventory
    public static final class Menu extends Container {
        public Menu(InventoryPlayer inv) {
            for (int r = 0; r < 3; r++)
                for (int c = 0; c < 9; c++) addSlotToContainer(new Slot(inv, c + r * 9 + 9, 8 + c * 18, 8 + r * 18));
            for (int c = 0; c < 9; c++) addSlotToContainer(new Slot(inv, c, 8 + c * 18, 66));
        }

        @Override public boolean canInteractWith(EntityPlayer player) { return true; }
        @Override public ItemStack transferStackInSlot(EntityPlayer player, int index) { return ItemStack.EMPTY; }
    }

    /** server: open the note board container for the player (what FML's openGui does, without a gui handler id) */
    public static void open(EntityPlayerMP p) {
        p.getNextWindowId();
        p.closeContainer();
        Menu menu = new Menu(p.inventory);
        menu.windowId = p.currentWindowId;
        StickyNotePackets.openBoard(p, menu.windowId);
        p.openContainer = menu;
        menu.addListener(p);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(new net.minecraftforge.event.entity.player.PlayerContainerEvent.Open(p, menu));
    }

    private NoteBoard() {}
}
