package com.dogpound.littlebigredstone.stickynote;

import com.dogpound.littlebigredstone.block.TileMicrochip;
import com.dogpound.littlebigredstone.chip.Microchip;
import io.netty.buffer.ByteBuf;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.relauncher.Side;

import java.util.ArrayList;
import java.util.List;

/**
 * Sticky note packets (StickyNotePacket, *NoteBoard*Packet, PlaceTakeMicrochipObjectPacket for notes; Swedz, MIT).
 * The server re-checks everything: reach, the item really held, sealed notes, sizes and positions in range.
 */
public final class StickyNotePackets {
    private static SimpleNetworkWrapper ch;

    /** uses discriminators firstId .. firstId + 4 */
    public static void register(SimpleNetworkWrapper channel, int firstId) {
        ch = channel;
        channel.registerMessage(Note.Handler.class, Note.class, firstId, Side.SERVER);
        channel.registerMessage(Note.Handler.class, Note.class, firstId, Side.CLIENT);
        channel.registerMessage(Board.Handler.class, Board.class, firstId + 1, Side.SERVER);
        channel.registerMessage(BoardSync.Handler.class, BoardSync.class, firstId + 2, Side.CLIENT);
        channel.registerMessage(BoardOpen.Handler.class, BoardOpen.class, firstId + 3, Side.CLIENT);
        channel.registerMessage(ChipNote.Handler.class, ChipNote.class, firstId + 4, Side.SERVER);
    }

    public static void sendToServer(IMessage m) { ch.sendToServer(m); }

    /** server -> client: open the view (or edit) screen for a note */
    public static void open(EntityPlayerMP p, StickyNoteRef ref, boolean edit) {
        ch.sendTo(new Note(ref, edit ? Note.OPEN_EDIT : Note.OPEN_VIEW), p);
    }

    static void syncBoard(EntityPlayerMP p) { ch.sendTo(new BoardSync(NoteBoard.get(p)), p); }
    static void openBoard(EntityPlayerMP p, int windowId) { ch.sendTo(new BoardOpen(windowId), p); }

    private static void server(MessageContext ctx, java.util.function.Consumer<EntityPlayerMP> task) {
        EntityPlayerMP p = ctx.getServerHandler().player;
        p.getServerWorld().addScheduledTask(() -> task.accept(p));
    }

    // ------------------------------------------------------------------ open / done editing
    public static final class Note implements IMessage {
        public static final int OPEN_VIEW = 0, OPEN_EDIT = 1, DONE_EDIT = 2;
        public int type, data, action;
        public BlockPos pos = BlockPos.ORIGIN;
        public String text = "";

        public Note() {}
        public Note(StickyNoteRef ref, int action) {
            type = ref.type; data = ref.data; pos = ref.pos; text = ref.text; this.action = action;
        }

        @Override public void fromBytes(ByteBuf b) {
            type = b.readByte(); data = b.readInt(); pos = BlockPos.fromLong(b.readLong()); action = b.readByte();
            text = ByteBufUtils.readUTF8String(b);
        }
        @Override public void toBytes(ByteBuf b) {
            b.writeByte(type); b.writeInt(data); b.writeLong(pos.toLong()); b.writeByte(action);
            ByteBufUtils.writeUTF8String(b, text);
        }

        public static final class Handler implements IMessageHandler<Note, IMessage> {
            @Override public IMessage onMessage(Note m, MessageContext ctx) {
                if (ctx.side.isClient()) {
                    if (m.action != DONE_EDIT) com.dogpound.littlebigredstone.stickynote.client.StickyNoteClient.handleOpen(m);
                } else if (m.action == DONE_EDIT) {
                    server(ctx, p -> {
                        StickyNoteRef ref = StickyNoteRef.resolve(p, m.type, m.data, m.pos);
                        if (ref != null) ref.withText(m.text).apply(p);
                    });
                }
                return null;
            }
        }
    }

    // ------------------------------------------------------------------ note board: open / place / take / move
    public static final class Board implements IMessage {
        public static final int OPEN = 0, PLACE = 1, TAKE = 2, MOVE = 3;
        public int op, windowId, index, size;
        public float x, y;

        public Board() {}
        public Board(int op, int windowId, int index, float x, float y, int size) {
            this.op = op; this.windowId = windowId; this.index = index; this.x = x; this.y = y; this.size = size;
        }

        @Override public void fromBytes(ByteBuf b) { op = b.readByte(); windowId = b.readInt(); index = b.readInt(); x = b.readFloat(); y = b.readFloat(); size = b.readInt(); }
        @Override public void toBytes(ByteBuf b) { b.writeByte(op); b.writeInt(windowId); b.writeInt(index); b.writeFloat(x); b.writeFloat(y); b.writeInt(size); }

        public static final class Handler implements IMessageHandler<Board, IMessage> {
            @Override public IMessage onMessage(Board m, MessageContext ctx) {
                server(ctx, p -> handle(m, p));
                return null;
            }
        }

        static void handle(Board m, EntityPlayerMP p) {
            if (m.op == OPEN) { NoteBoard.open(p); return; }
            if (!(p.openContainer instanceof NoteBoard.Menu) || p.openContainer.windowId != m.windowId) return;
            List<NoteBoard.Note> board = new ArrayList<>(NoteBoard.get(p));
            ItemStack carried = p.inventory.getItemStack();
            switch (m.op) {
                case PLACE:
                    if (!ItemStickyNote.is(carried) || !NoteBoard.validPos(m.x) || !NoteBoard.validPos(m.y) || !NoteBoard.validSize(m.size)) return;
                    ItemStack one = carried.copy();
                    one.setCount(1);
                    carried.shrink(1);
                    board.add(new NoteBoard.Note(m.x, m.y, m.size, one));
                    break;
                case TAKE: {
                    if (m.index < 0 || m.index >= board.size()) return;
                    ItemStack note = board.get(m.index).stack;
                    if (carried.isEmpty()) p.inventory.setItemStack(note.copy());
                    else if (ItemStack.areItemsEqual(carried, note) && ItemStack.areItemStackTagsEqual(carried, note)
                            && carried.getCount() + note.getCount() <= carried.getMaxStackSize()) carried.grow(note.getCount());
                    else return;
                    board.remove(m.index);
                    break;
                }
                case MOVE:
                    if (!carried.isEmpty() || m.index < 0 || m.index >= board.size()
                            || !NoteBoard.validPos(m.x) || !NoteBoard.validPos(m.y) || !NoteBoard.validSize(m.size)) return;
                    board.set(m.index, board.get(m.index).moveTo(m.x, m.y, m.size));
                    break;
                default: return;
            }
            p.updateHeldItem();
            NoteBoard.set(p, board);
        }
    }

    public static final class BoardSync implements IMessage {
        public NBTTagCompound tag;

        public BoardSync() {}
        BoardSync(List<NoteBoard.Note> notes) { tag = new NBTTagCompound(); tag.setTag("notes", NoteBoard.write(notes)); }

        @Override public void fromBytes(ByteBuf b) { tag = ByteBufUtils.readTag(b); }
        @Override public void toBytes(ByteBuf b) { ByteBufUtils.writeTag(b, tag); }

        public static final class Handler implements IMessageHandler<BoardSync, IMessage> {
            @Override public IMessage onMessage(BoardSync m, MessageContext ctx) {
                com.dogpound.littlebigredstone.stickynote.client.StickyNoteClient.handleBoardSync(m);
                return null;
            }
        }
    }

    public static final class BoardOpen implements IMessage {
        public int windowId;

        public BoardOpen() {}
        BoardOpen(int windowId) { this.windowId = windowId; }

        @Override public void fromBytes(ByteBuf b) { windowId = b.readInt(); }
        @Override public void toBytes(ByteBuf b) { b.writeInt(windowId); }

        public static final class Handler implements IMessageHandler<BoardOpen, IMessage> {
            @Override public IMessage onMessage(BoardOpen m, MessageContext ctx) {
                com.dogpound.littlebigredstone.stickynote.client.StickyNoteClient.handleBoardOpen(m);
                return null;
            }
        }
    }

    // ------------------------------------------------------------------ microchip grid: stick a note on / take it off
    public static final class ChipNote implements IMessage {
        public static final int PLACE = 0, TAKE = 1;
        public int op, slot, x, y;          // PLACE: slot = inventory slot of the note; TAKE: slot = note slot
        public boolean consume;             // left click (creative players keep their note on a right click)
        public BlockPos pos = BlockPos.ORIGIN;

        public ChipNote() {}
        public ChipNote(int op, BlockPos pos, int slot, int x, int y, boolean consume) {
            this.op = op; this.pos = pos; this.slot = slot; this.x = x; this.y = y; this.consume = consume;
        }

        @Override public void fromBytes(ByteBuf b) { op = b.readByte(); pos = BlockPos.fromLong(b.readLong()); slot = b.readInt(); x = b.readInt(); y = b.readInt(); consume = b.readBoolean(); }
        @Override public void toBytes(ByteBuf b) { b.writeByte(op); b.writeLong(pos.toLong()); b.writeInt(slot); b.writeInt(x); b.writeInt(y); b.writeBoolean(consume); }

        public static final class Handler implements IMessageHandler<ChipNote, IMessage> {
            @Override public IMessage onMessage(ChipNote m, MessageContext ctx) {
                server(ctx, p -> handle(m, p));
                return null;
            }
        }

        static void handle(ChipNote m, EntityPlayerMP p) {
            if (p.getDistanceSq(m.pos) > 64) return;
            TileEntity te = p.world.getTileEntity(m.pos);
            if (!(te instanceof TileMicrochip)) return;
            Microchip chip = ((TileMicrochip) te).microchip();
            if (m.op == PLACE) {
                ItemStack s = com.dogpound.littlebigredstone.item.ItemLogicArray.noteAt(p, m.slot);   // inventory or a logic array in it
                if (!ItemStickyNote.is(s)) return;
                if (chip.notes().add(chip, m.x, m.y, ItemStickyNote.color(s), ItemStickyNote.text(s), ItemStickyNote.textColor(s), ItemStickyNote.editable(s)) == null) return;
                if (!p.capabilities.isCreativeMode || m.consume) com.dogpound.littlebigredstone.item.ItemLogicArray.shrinkNote(p, m.slot);
            } else if (m.op == TAKE) {
                StickyNoteEntry e = chip.notes().remove(m.slot);
                if (e == null) return;
                ItemStack s = ItemStickyNote.of(e);
                if (!p.inventory.addItemStackToInventory(s)) p.dropItem(s, false);
            } else return;
            te.markDirty();
            IBlockState st = p.world.getBlockState(m.pos);
            p.world.notifyBlockUpdate(m.pos, st, st, 3);
        }
    }

    private StickyNotePackets() {}
}
