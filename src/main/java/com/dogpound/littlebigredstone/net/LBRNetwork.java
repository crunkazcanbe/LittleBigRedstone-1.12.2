package com.dogpound.littlebigredstone.net;

import com.dogpound.littlebigredstone.Tags;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.relauncher.Side;

public final class LBRNetwork {
    public static final SimpleNetworkWrapper CHANNEL = NetworkRegistry.INSTANCE.newSimpleChannel(Tags.MOD_ID);

    public static void init() {
        CHANNEL.registerMessage(PacketEdit.Handler.class, PacketEdit.class, 0, Side.SERVER);
        CHANNEL.registerMessage(PacketFloppy.Handler.class, PacketFloppy.class, 1, Side.SERVER);
        com.dogpound.littlebigredstone.stickynote.StickyNotePackets.register(CHANNEL, 10);
    }

    private LBRNetwork() {}
}
