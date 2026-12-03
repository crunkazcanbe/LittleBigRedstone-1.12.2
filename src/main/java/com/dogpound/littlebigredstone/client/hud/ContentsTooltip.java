package com.dogpound.littlebigredstone.client.hud;

import com.dogpound.littlebigredstone.Tags;
import com.dogpound.littlebigredstone.chip.Microchip;
import com.dogpound.littlebigredstone.item.ItemFloppyDisk;
import com.dogpound.littlebigredstone.item.ItemLogicArray;
import com.dogpound.littlebigredstone.item.ProgramInstaller;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.client.event.RenderTooltipEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Port of the original's ItemContainerContentsClientTooltip: a grid of slots right under the item name.
 * Floppy disk = the items its program is made of (9 wide, stacks of 64, biggest first); logic array = its slots
 * up to the last used one plus one empty (7 x 4 max).
 * 1.12 has no tooltip images, so blank placeholder lines reserve the room and the grid is drawn over them.
 */
@SideOnly(Side.CLIENT)
@Mod.EventBusSubscriber(modid = Tags.MOD_ID, value = Side.CLIENT)
public final class ContentsTooltip {
    private static final String MARK = "§l§r";

    private static final class Grid {
        final List<ItemStack> items; final int cols, rows;
        Grid(List<ItemStack> items, int maxCols, int maxRows, boolean extraSlot) {
            this.items = items;
            int slots = items.size() + (extraSlot ? 1 : 0);
            cols = Math.min(maxCols, slots);
            int r = items.isEmpty() ? 0 : (int) Math.ceil(slots / (double) cols);
            rows = maxRows > 0 ? Math.min(maxRows, r) : r;
        }
        int width() { return cols * 18 + 2; }
        int height() { return rows * 18 + 3; }
    }

    private static Grid grid(ItemStack stack) {
        if (stack.getItem() instanceof ItemFloppyDisk) {
            NBTTagCompound prog = ItemFloppyDisk.program(stack);
            if (prog == null) return null;
            Microchip chip = new Microchip();
            chip.readFromNBT(prog);
            List<ItemStack> list = new ArrayList<>();
            for (Map.Entry<Item, Integer> e : ProgramInstaller.cost(chip).entrySet())
                for (int left = e.getValue(); left > 0; left -= 64) list.add(new ItemStack(e.getKey(), Math.min(64, left)));
            list.sort(FloppyDiskItemsOverlay.ORDER);
            return list.isEmpty() ? null : new Grid(list, 9, 0, false);
        }
        if (stack.getItem() instanceof ItemLogicArray) {
            List<ItemStack> all = ItemLogicArray.load(stack);
            int last = all.size() - 1;
            while (last >= 0 && all.get(last).isEmpty()) last--;
            return last < 0 ? null : new Grid(new ArrayList<>(all.subList(0, last + 1)), ItemLogicArray.COLUMNS, ItemLogicArray.ROWS, true);
        }
        return null;
    }

    private static String placeholder(FontRenderer font, int width) {
        StringBuilder b = new StringBuilder(MARK);
        while (font.getStringWidth(b.toString()) < width) b.append(' ');
        return b.toString();
    }

    @SubscribeEvent
    public static void lines(ItemTooltipEvent e) {
        Grid g = grid(e.getItemStack());
        if (g == null || e.getToolTip().isEmpty()) return;
        String line = placeholder(Minecraft.getMinecraft().fontRenderer, g.width());
        int k = (g.height() + 2 + 9) / 10;
        for (int i = 0; i < k; i++) e.getToolTip().add(1, line);
    }

    @SubscribeEvent
    public static void draw(RenderTooltipEvent.PostText e) {
        Grid g = grid(e.getStack());
        if (g == null) return;
        List<String> lines = e.getLines();
        int idx = -1;
        for (int i = 0; i < lines.size(); i++) if (lines.get(i).startsWith(MARK)) { idx = i; break; }
        if (idx < 1) return;
        int x = e.getX(), y = e.getY() + 12 + (idx - 1) * 10;
        Minecraft mc = Minecraft.getMinecraft();

        GlStateManager.pushMatrix();
        GlStateManager.translate(0, 0, 400);      // above the tooltip background (z 300)
        Gui.drawRect(x, y, x + g.width(), y + g.height(), 0xFFC6C6C6);
        int i = 0;
        for (int gy = 0; gy < g.rows; gy++) {
            for (int gx = 0; gx < g.cols; gx++, i++) {
                int sx = x + gx * 18 + 1, sy = y + gy * 18 + 1;
                FloppyDiskItemsOverlay.blit(mc, sx, sy, 0, 0, 1f);
                if (i < g.items.size() && !g.items.get(i).isEmpty()) {
                    ItemStack s = g.items.get(i);
                    RenderHelper.enableGUIStandardItemLighting();
                    mc.getRenderItem().renderItemAndEffectIntoGUI(s, sx + 1, sy + 1);
                    mc.getRenderItem().renderItemOverlayIntoGUI(mc.fontRenderer, s, sx + 1, sy + 1, null);
                    RenderHelper.disableStandardItemLighting();
                    GlStateManager.disableDepth();
                }
            }
        }
        GlStateManager.popMatrix();
        GlStateManager.color(1, 1, 1, 1);
    }

    private ContentsTooltip() {}
}
