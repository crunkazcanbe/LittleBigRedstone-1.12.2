package com.dogpound.littlebigredstone.net;

import com.dogpound.littlebigredstone.chip.Microchip;
import com.dogpound.littlebigredstone.item.ItemFloppyDisk;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.NBTSizeTracker;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumHand;
import net.minecraft.util.text.TextComponentString;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

/**
 * The floppy disk file screen (the original's FloppyDiskSavePacket / FloppyDiskLoadPacket): SAVE only names the disk
 * in hand (the file itself is written on the client), LOAD puts a program read from a file onto it. The program is
 * sent gzipped (client -> server packets max out at 32 KB) and rebuilt through Microchip on the server, so only
 * valid pieces and wires survive; installing it still costs the real items.
 */
public class PacketFloppy implements IMessage {
    boolean load;
    EnumHand hand;
    String name;
    NBTTagCompound program;

    public PacketFloppy() {}

    public static PacketFloppy save(EnumHand hand, String name) {
        PacketFloppy p = new PacketFloppy(); p.load = false; p.hand = hand; p.name = name; return p;
    }

    public static PacketFloppy load(EnumHand hand, String name, NBTTagCompound program) {
        PacketFloppy p = new PacketFloppy(); p.load = true; p.hand = hand; p.name = name; p.program = program; return p;
    }

    @Override public void toBytes(ByteBuf buf) {
        buf.writeBoolean(load);
        buf.writeByte(hand.ordinal());
        ByteBufUtils.writeUTF8String(buf, name);
        if (load) {
            try {
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                CompressedStreamTools.writeCompressed(program, out);
                byte[] b = out.toByteArray();
                buf.writeInt(b.length);
                buf.writeBytes(b);
            } catch (IOException e) { throw new RuntimeException(e); }
        }
    }

    @Override public void fromBytes(ByteBuf buf) {
        load = buf.readBoolean();
        hand = EnumHand.values()[buf.readByte() & 1];
        name = ByteBufUtils.readUTF8String(buf);
        if (load) {
            int n = buf.readInt();
            if (n < 0 || n > 1 << 20) throw new IllegalArgumentException("floppy program too big");
            byte[] b = new byte[n];
            buf.readBytes(b);
            try {
                program = CompressedStreamTools.readCompressed(new ByteArrayInputStream(b));   // 2 MB NBT cap inside
            } catch (IOException e) { throw new RuntimeException(e); }
        }
    }

    public static class Handler implements IMessageHandler<PacketFloppy, IMessage> {
        @Override
        public IMessage onMessage(PacketFloppy m, MessageContext ctx) {
            EntityPlayerMP player = ctx.getServerHandler().player;
            player.getServerWorld().addScheduledTask(() -> {
                ItemStack disk = player.getHeldItem(m.hand);
                if (!(disk.getItem() instanceof ItemFloppyDisk) || !ItemFloppyDisk.validName(m.name)) return;
                if (m.load) {
                    Microchip chip = new Microchip();
                    chip.readFromNBT(m.program);
                    ItemFloppyDisk.setProgram(disk, chip.writeToNBT(), m.name);
                    player.sendMessage(new TextComponentString("§aLoaded program " + m.name + " onto the disk"));
                } else if (ItemFloppyDisk.program(disk) != null) ItemFloppyDisk.setName(disk, m.name);
            });
            return null;
        }
    }
}
