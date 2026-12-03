package com.dogpound.littlebigredstone.gui;

import com.dogpound.littlebigredstone.item.ItemLogicArray;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Slot;
import net.minecraft.util.EnumHand;

/** Drawn with plain rectangles in the same dark style as the microchip screen. */
public class GuiLogicArray extends GuiContainer {
    private final String title;

    public GuiLogicArray(EntityPlayer player, EnumHand hand) {
        super(new ContainerLogicArray(player, hand));
        this.title = player.getHeldItem(hand).getDisplayName();
        xSize = ContainerLogicArray.WIDTH;
        ySize = ContainerLogicArray.INV_TOP + 58 + 18 + 7;
    }

    @Override
    public void drawScreen(int mx, int my, float pt) {
        drawDefaultBackground();
        super.drawScreen(mx, my, pt);
        renderHoveredToolTip(mx, my);
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float pt, int mx, int my) {
        drawRect(guiLeft - 1, guiTop - 1, guiLeft + xSize + 1, guiTop + ySize + 1, 0xFF3E414C);
        drawRect(guiLeft, guiTop, guiLeft + xSize, guiTop + ySize, 0xF0101114);
        for (Slot s : inventorySlots.inventorySlots) {
            int x = guiLeft + s.xPos, y = guiTop + s.yPos;
            drawRect(x - 1, y - 1, x + 17, y + 17, 0xFF3E414C);
            drawRect(x, y, x + 16, y + 16, 0xFF1C1D22);
        }
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mx, int my) {
        fontRenderer.drawString(title, 8, 6, 0xE6E8EE);
        fontRenderer.drawString("Inventory", 8, ContainerLogicArray.INV_TOP - 11, 0x8A8D99);
    }
}
