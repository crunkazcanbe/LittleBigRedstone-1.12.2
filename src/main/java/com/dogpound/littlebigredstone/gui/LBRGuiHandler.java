package com.dogpound.littlebigredstone.gui;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.EnumHand;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.network.IGuiHandler;

/** id 0/1 = logic array in the main/off hand */
public class LBRGuiHandler implements IGuiHandler {
    static EnumHand hand(int id) { return id == 1 ? EnumHand.OFF_HAND : EnumHand.MAIN_HAND; }
    @Override public Object getServerGuiElement(int id, EntityPlayer p, World w, int x, int y, int z) { return new ContainerLogicArray(p, hand(id)); }
    @Override public Object getClientGuiElement(int id, EntityPlayer p, World w, int x, int y, int z) { return new GuiLogicArray(p, hand(id)); }
}
