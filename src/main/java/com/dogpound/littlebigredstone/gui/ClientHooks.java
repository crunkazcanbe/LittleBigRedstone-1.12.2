package com.dogpound.littlebigredstone.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** client-only calls, kept out of common classes so a dedicated server never loads screen classes */
@SideOnly(Side.CLIENT)
public final class ClientHooks {
    public static void openMicrochip(BlockPos pos) {
        Minecraft.getMinecraft().displayGuiScreen(new GuiMicrochip(pos));
    }
    public static void openHeldConfig(net.minecraft.util.EnumHand hand) {
        Minecraft.getMinecraft().displayGuiScreen(new GuiLogicConfig(hand));
    }
    public static void openFloppyFiles(net.minecraft.util.EnumHand hand) {
        Minecraft.getMinecraft().displayGuiScreen(new GuiFloppyDisk(hand));
    }
    private ClientHooks() {}
}
