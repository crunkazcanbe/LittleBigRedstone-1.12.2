package com.dogpound.littlebigredstone.stickynote;

import com.dogpound.littlebigredstone.block.TileMicrochip;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.List;

/**
 * Which sticky note a screen is showing: one on a wall, in a hand, on a microchip or on the note board.
 * One class for the original's four StickyNoteReference implementations (Swedz, MIT); {@link #apply} is their save.
 */
public final class StickyNoteRef {
    public static final int ENTITY = 0, HELD_ITEM = 1, MICROCHIP = 2, NOTE_BOARD = 3;

    public final int type, data;          // data: entity id / hand ordinal / note slot / board index
    public final BlockPos pos;            // microchip position (else ORIGIN)
    public final int color, textColor;
    public final String text;
    public final boolean editable;

    public StickyNoteRef(int type, int data, BlockPos pos, int color, int textColor, String text, boolean editable) {
        this.type = type;
        this.data = data;
        this.pos = pos == null ? BlockPos.ORIGIN : pos;
        this.color = color & 15;
        this.textColor = textColor & 15;
        this.text = text == null ? "" : text;
        this.editable = editable;
    }

    public StickyNoteRef withText(String t) { return new StickyNoteRef(type, data, pos, color, textColor, t, editable); }

    public static StickyNoteRef entity(EntityStickyNote e) {
        return new StickyNoteRef(ENTITY, e.getEntityId(), null, e.getColor(), e.getTextColor(), e.getNote(), e.isEditable());
    }

    public static StickyNoteRef heldItem(EnumHand hand, ItemStack s) {
        return new StickyNoteRef(HELD_ITEM, hand.ordinal(), null, ItemStickyNote.color(s), ItemStickyNote.textColor(s), ItemStickyNote.text(s), ItemStickyNote.editable(s));
    }

    public static StickyNoteRef microchip(BlockPos pos, StickyNoteEntry e) {
        return new StickyNoteRef(MICROCHIP, e.slot, pos, e.color, e.textColor, e.text, e.editable);
    }

    public static StickyNoteRef noteBoard(int index, NoteBoard.Note n) {
        return new StickyNoteRef(NOTE_BOARD, index, null, ItemStickyNote.color(n.stack), ItemStickyNote.textColor(n.stack), ItemStickyNote.text(n.stack), ItemStickyNote.editable(n.stack));
    }

    /** the note as it is now in the player's world, or null if it's gone / out of reach */
    public static StickyNoteRef resolve(EntityPlayer p, int type, int data, BlockPos pos) {
        switch (type) {
            case ENTITY: {
                Entity e = p.world.getEntityByID(data);
                return e instanceof EntityStickyNote && e.getDistance(p) <= 16 ? entity((EntityStickyNote) e) : null;
            }
            case HELD_ITEM: {
                EnumHand hand = data == 1 ? EnumHand.OFF_HAND : EnumHand.MAIN_HAND;
                ItemStack s = p.getHeldItem(hand);
                return ItemStickyNote.is(s) ? heldItem(hand, s) : null;
            }
            case MICROCHIP: {
                TileMicrochip tile = chip(p, pos);
                StickyNoteEntry e = tile == null ? null : tile.microchip().notes().get(data);
                return e == null ? null : microchip(pos, e);
            }
            case NOTE_BOARD: {
                List<NoteBoard.Note> board = NoteBoard.get(p);
                return p.openContainer instanceof NoteBoard.Menu && data >= 0 && data < board.size() ? noteBoard(data, board.get(data)) : null;
            }
            default: return null;
        }
    }

    public boolean isStillValid(EntityPlayer p) { return resolve(p, type, data, pos) != null; }

    private static TileMicrochip chip(EntityPlayer p, BlockPos pos) {
        if (p.getDistanceSq(pos) > 64) return null;
        TileEntity te = p.world.getTileEntity(pos);
        return te instanceof TileMicrochip ? (TileMicrochip) te : null;
    }

    /** writes the (sanitized) text into the note if it still exists and isn't sealed; both sides (client = prediction) */
    public void apply(EntityPlayer p) {
        String t = StickyNoteData.sanitize(text);
        if (resolve(p, type, data, pos) == null) return;
        switch (type) {
            case ENTITY: {
                EntityStickyNote e = (EntityStickyNote) p.world.getEntityByID(data);
                if (e.isEditable()) e.setNote(t);
                break;
            }
            case HELD_ITEM: {
                ItemStack s = p.getHeldItem(data == 1 ? EnumHand.OFF_HAND : EnumHand.MAIN_HAND);
                if (ItemStickyNote.editable(s)) ItemStickyNote.setText(s, t);
                break;
            }
            case MICROCHIP: {
                TileMicrochip tile = chip(p, pos);
                StickyNoteEntry e = tile.microchip().notes().get(data);
                if (!e.editable) break;
                e.text = t;
                if (!p.world.isRemote) {
                    tile.markDirty();
                    IBlockState s = p.world.getBlockState(pos);
                    p.world.notifyBlockUpdate(pos, s, s, 3);
                }
                break;
            }
            case NOTE_BOARD: {
                List<NoteBoard.Note> board = new ArrayList<>(NoteBoard.get(p));
                NoteBoard.Note n = board.get(data);
                if (!ItemStickyNote.editable(n.stack)) break;
                board.set(data, n.withText(t));
                NoteBoard.set(p, board);
                break;
            }
            default: break;
        }
    }
}
