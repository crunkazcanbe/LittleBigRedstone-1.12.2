package com.dogpound.littlebigredstone;

import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

@Mod(modid = Tags.MOD_ID, name = Tags.MOD_NAME, version = Tags.VERSION)
public class LittleBigRedstoneMod {
    public static final Logger LOG = LogManager.getLogger(Tags.MOD_ID);

    @Mod.Instance(Tags.MOD_ID)
    public static LittleBigRedstoneMod INSTANCE;

    /** opens the editor on the client (no-op on a dedicated server) */
    public static void proxyOpenMicrochip(net.minecraft.util.math.BlockPos pos) {
        if (net.minecraftforge.fml.common.FMLCommonHandler.instance().getSide().isClient())
            com.dogpound.littlebigredstone.gui.ClientHooks.openMicrochip(pos);
    }

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent e) {
        com.dogpound.littlebigredstone.net.LBRNetwork.init();
        net.minecraftforge.fml.common.network.NetworkRegistry.INSTANCE.registerGuiHandler(this, new com.dogpound.littlebigredstone.gui.LBRGuiHandler());
        LOG.info("[{}] preInit", Tags.MOD_NAME);
    }

    @Mod.EventHandler
    public void serverStopped(net.minecraftforge.fml.common.event.FMLServerStoppedEvent e) {
        com.dogpound.littlebigredstone.logic.tag.TagSystem.clear();   // no stale emitters in the next world
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent e) {
        LOG.info("[{}] loaded OK", Tags.MOD_NAME);   // mctest looks for this line
    }
}
