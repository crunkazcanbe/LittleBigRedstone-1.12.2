package com.dogpound.littlebigredstone.net;

import com.dogpound.littlebigredstone.LBRItems;
import com.dogpound.littlebigredstone.block.TileMicrochip;
import com.dogpound.littlebigredstone.chip.*;
import com.dogpound.littlebigredstone.item.ItemLogic;
import io.netty.buffer.ByteBuf;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/**
 * Every edit made in the microchip screen. The server re-checks all of it (distance, items, valid ports), like the
 * original's PlaceTake* packets: placing a piece uses one of that item, taking it back returns it; a wire costs one
 * redstone bit, removing it returns the bit; creative players use nothing.
 */
public class PacketEdit implements IMessage {
    public enum Op { PLACE, TAKE, MOVE, WIRE_ADD, WIRE_REMOVE, CONFIG, HELD_CONFIG, DYE }

    Op op;
    BlockPos pos;
    NBTTagCompound data;

    public PacketEdit() {}

    public PacketEdit(Op op, BlockPos pos, NBTTagCompound data) {
        this.op = op;
        this.pos = pos;
        this.data = data;
    }

    @Override public void fromBytes(ByteBuf buf) {
        op = Op.values()[buf.readByte()];
        pos = BlockPos.fromLong(buf.readLong());
        data = ByteBufUtils.readTag(buf);
        if (data == null) data = new NBTTagCompound();
    }

    @Override public void toBytes(ByteBuf buf) {
        buf.writeByte(op.ordinal());
        buf.writeLong(pos.toLong());
        ByteBufUtils.writeTag(buf, data);
    }

    // ---- helpers for the screen ----
    public static PacketEdit place(BlockPos p, LogicType t, int x, int y) {
        NBTTagCompound d = new NBTTagCompound(); d.setString("type", t.id); d.setInteger("x", x); d.setInteger("y", y);
        return new PacketEdit(Op.PLACE, p, d);
    }
    public static PacketEdit slotOp(Op op, BlockPos p, int slot) {
        NBTTagCompound d = new NBTTagCompound(); d.setInteger("slot", slot); return new PacketEdit(op, p, d);
    }
    public static PacketEdit move(BlockPos p, int slot, int x, int y) {
        NBTTagCompound d = new NBTTagCompound(); d.setInteger("slot", slot); d.setInteger("x", x); d.setInteger("y", y);
        return new PacketEdit(Op.MOVE, p, d);
    }
    public static PacketEdit wire(Op op, BlockPos p, Wire w) { return new PacketEdit(op, p, w.writeToNBT()); }
    public static PacketEdit config(BlockPos p, int slot, LogicConfig c) {
        NBTTagCompound d = new NBTTagCompound(); d.setInteger("slot", slot);
        NBTTagCompound cfg = new NBTTagCompound(); c.writeToNBT(cfg); d.setTag("config", cfg);
        return new PacketEdit(Op.CONFIG, p, d);
    }

    /** settings for the logic item in the player's hand (no chip involved) */
    public static PacketEdit heldConfig(EntityPlayer p, net.minecraft.util.EnumHand hand, LogicConfig c) {
        NBTTagCompound d = new NBTTagCompound(); d.setByte("hand", (byte) hand.ordinal());
        NBTTagCompound cfg = new NBTTagCompound(); c.writeToNBT(cfg); d.setTag("config", cfg);
        return new PacketEdit(Op.HELD_CONFIG, p.getPosition(), d);
    }

    public static class Handler implements IMessageHandler<PacketEdit, IMessage> {
        @Override
        public IMessage onMessage(PacketEdit m, MessageContext ctx) {
            EntityPlayerMP player = ctx.getServerHandler().player;
            player.getServerWorld().addScheduledTask(() -> apply(m, player));
            return null;
        }
    }

    /** board size in board units (16 per piece), same capacity as the original's 240x128 @ 0.5 board: 30 x 16 pieces */
    public static final int GRID_W = 480, GRID_H = 256;

    static void apply(PacketEdit m, EntityPlayerMP player) {
        if (m.op == Op.HELD_CONFIG) {
            ItemStack held = player.getHeldItem(net.minecraft.util.EnumHand.values()[m.data.getByte("hand") & 1]);
            if (held.getItem() instanceof ItemLogic)
                ItemLogic.setConfig(held, ((ItemLogic) held.getItem()).type.readConfig(m.data.getCompoundTag("config")));
            return;
        }
        if (player.getDistanceSq(m.pos) > 64) return;
        TileEntity te = player.world.getTileEntity(m.pos);
        if (!(te instanceof TileMicrochip)) return;
        TileMicrochip tile = (TileMicrochip) te;
        Microchip chip = tile.microchip();
        boolean free = player.capabilities.isCreativeMode;
        NBTTagCompound d = m.data;
        boolean changed = false;
        switch (m.op) {
            case PLACE: {
                LogicType t = LogicTypes.get(d.getString("type"));
                ItemLogic item = t == null ? null : LBRItems.of(t);
                int x = d.getInteger("x"), y = d.getInteger("y");
                if (item == null || !fits(chip, x, y, t.defaultConfig().size(), -1)) break;
                // a set-up piece in hand (right-click settings / taken off a chip) is used first, with its settings
                ItemStack src = heldPiece(player, item);
                if (!src.isEmpty()) { src = free ? src.copy() : src.splitStack(1); }
                else if (!free && !consume(player, item)) break;
                LogicComponent made = t.create();
                if (!src.isEmpty()) ItemLogic.applyTo(src, made);
                if (!fits(chip, x, y, made.size(), -1)) {            // set-up piece is bigger than the default: refund
                    if (!free) give(player, src.isEmpty() ? new ItemStack(item) : src);
                    break;
                }
                chip.addComponent(x, y, made);
                changed = true;
                break;
            }
            case TAKE: {
                LogicEntry e = chip.components().get(d.getInteger("slot"));
                if (e == null) break;
                int wires = chip.wires().getByInputSlot(e.slot).size() + chip.wires().getByOutputSlot(e.slot).size();
                chip.removeComponent(e.slot);
                if (!free) {
                    give(player, ItemLogic.stackOf(e.component));
                    if (wires > 0) give(player, new ItemStack(LBRItems.REDSTONE_BIT, wires));
                }
                changed = true;
                break;
            }
            case MOVE: {
                LogicEntry e = chip.components().get(d.getInteger("slot"));
                int x = d.getInteger("x"), y = d.getInteger("y");
                if (e == null || !fits(chip, x, y, e.component.size(), e.slot)) break;
                e.x = x; e.y = y;
                chip.markDirty();
                changed = true;
                break;
            }
            case WIRE_ADD: {
                Wire w = Wire.fromNBT(d);
                if (!free && !consume(player, LBRItems.REDSTONE_BIT)) break;
                if (chip.connect(w.outSlot, w.outIndex, w.inSlot, w.inIndex)) changed = true;
                else if (!free) give(player, new ItemStack(LBRItems.REDSTONE_BIT));   // invalid / duplicate: refund
                break;
            }
            case WIRE_REMOVE: {
                Wire w = Wire.fromNBT(d);
                if (chip.wires().remove(w)) {
                    chip.markDirty();
                    if (!free) give(player, new ItemStack(LBRItems.REDSTONE_BIT));
                    changed = true;
                }
                break;
            }
            case DYE: {                  // dye in the main hand recolours the piece, water bucket / snowball washes it (DyeMicrochipObjectPacket)
                LogicEntry e = chip.components().get(d.getInteger("slot"));
                ItemStack dye = player.getHeldItemMainhand();
                int color = com.dogpound.littlebigredstone.recipe.LBRRecipes.dyeColor(dye);
                boolean wash = color < 0 && com.dogpound.littlebigredstone.stickynote.ItemStickyNote.isDyeWasher(dye);
                if (e == null || (color < 0 && !wash) || e.component.color() == color) break;
                e.component.setColor(color);
                if (!free && (color >= 0 || com.dogpound.littlebigredstone.stickynote.ItemStickyNote.isDyeWasherConsumed(dye))) dye.shrink(1);
                chip.markDirty();
                changed = true;
                break;
            }
            case CONFIG: {
                LogicEntry e = chip.components().get(d.getInteger("slot"));
                if (e == null) break;
                LogicConfig c = e.component.type().readConfig(d.getCompoundTag("config"));
                e.component.setConfig(c);
                // ports may have shrunk: drop wires that no longer fit, refunding their bits
                int dropped = 0;
                for (Wire w : new java.util.ArrayList<>(chip.wires().getByInputSlot(e.slot)))
                    if (w.inIndex >= c.inputPorts()) { chip.wires().remove(w); dropped++; }
                for (Wire w : new java.util.ArrayList<>(chip.wires().getByOutputSlot(e.slot)))
                    if (w.outIndex >= c.outputPorts()) { chip.wires().remove(w); dropped++; }
                if (dropped > 0 && !free) give(player, new ItemStack(LBRItems.REDSTONE_BIT, dropped));
                chip.markDirty();
                changed = true;
                break;
            }
        }
        if (changed) {
            tile.markDirty();
            IBlockState s = player.world.getBlockState(m.pos);
            player.world.notifyBlockUpdate(m.pos, s, s, 3);      // sends the new chip to the client (screen updates)
        }
    }

    /** inside the grid and not overlapping another piece (the original refuses overlaps too) */
    public static boolean fits(Microchip chip, int x, int y, com.dogpound.littlebigredstone.chip.LogicGridSize size, int ignoreSlot) {
        int w = size.widthPixels(), h = size.heightPixels();
        if (x < 0 || y < 0 || x + w > GRID_W || y + h > GRID_H) return false;
        if (chip.notes().overlaps(x, y, w, h)) return false;
        for (LogicEntry e : chip.components()) {
            if (e.slot == ignoreSlot) continue;
            int ew = e.component.size().widthPixels(), eh = e.component.size().heightPixels();
            if (x < e.x + ew && e.x < x + w && y < e.y + eh && e.y < y + h) return false;
        }
        return true;
    }

    static boolean inGrid(int x, int y) { return x >= 0 && y >= 0 && x <= GRID_W - 16 && y <= GRID_H - 16; }

    /** the held stack of {@code item} that carries settings or a colour (main hand first), or EMPTY */
    static ItemStack heldPiece(EntityPlayer p, Item item) {
        for (net.minecraft.util.EnumHand h : net.minecraft.util.EnumHand.values()) {
            ItemStack s = p.getHeldItem(h);
            if (s.getItem() == item && s.hasTagCompound()) return s;
        }
        return ItemStack.EMPTY;
    }

    /** one item from the inventory or a logic array in it */
    static boolean consume(EntityPlayer p, Item item) {
        if (com.dogpound.littlebigredstone.item.ProgramInstaller.count(p, item) < 1) return false;
        com.dogpound.littlebigredstone.item.ProgramInstaller.take(p, item, 1);
        return true;
    }

    static void give(EntityPlayer p, ItemStack s) {
        if (!p.inventory.addItemStackToInventory(s)) p.dropItem(s, false);
    }
}
