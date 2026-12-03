package com.dogpound.littlebigredstone.client.hud;

import com.dogpound.littlebigredstone.Tags;
import com.dogpound.littlebigredstone.block.TileMicrochip;
import com.dogpound.littlebigredstone.chip.Microchip;
import com.dogpound.littlebigredstone.item.ItemFloppyDisk;
import com.dogpound.littlebigredstone.item.ProgramInstaller;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.RayTraceResult;
import net.minecraftforge.client.GuiIngameForge;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Port of the original's FloppyDiskConsumeItemsGuiOverlay: aiming at a microchip while holding a programmed floppy
 * disk shows, above the hotbar, the items installing it would use. Missing ones first with a red cross, then the ones
 * you have with a green tick; max 9 slots, the last becomes "+N". Lingers 40 ticks, fading over the last 20.
 *
 * The original asks the server for the chip (watcher packets) because a 1.21 client only has its model data; our
 * TileMicrochip syncs the whole circuit to clients and the inventory (logic arrays' NBT included) is synced too, so
 * the same numbers are computed here, client side, every tick (also covers inventory / game-mode changes).
 */
@SideOnly(Side.CLIENT)
@Mod.EventBusSubscriber(modid = Tags.MOD_ID, value = Side.CLIENT)
public final class FloppyDiskItemsOverlay {
    static final ResourceLocation SLOTS = new ResourceLocation(Tags.MOD_ID, "textures/gui/hud_slots.png");
    /** the original's floppyDiskViewLingerTime default */
    static final int LINGER_TICKS = 40;
    static final int MAX_ITEMS = 9;

    /** count high to low, then registry name high to low (the original's comparator, reversed) */
    static final Comparator<ItemStack> ORDER = Comparator.<ItemStack>comparingInt(ItemStack::getCount)
            .thenComparing(s -> String.valueOf(s.getItem().getRegistryName())).reversed();

    private static List<ItemStack> missing, present;
    private static int displayTime;
    private static boolean fading;

    /** main hand if it is a disk, else the off hand (FloppyDiskItem.getHeldStack) */
    static ItemStack heldDisk(EntityPlayerSP p) {
        ItemStack main = p.getHeldItem(EnumHand.MAIN_HAND);
        if (main.getItem() instanceof ItemFloppyDisk) return main;
        ItemStack off = p.getHeldItem(EnumHand.OFF_HAND);
        return off.getItem() instanceof ItemFloppyDisk ? off : ItemStack.EMPTY;
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world == null || mc.player == null) { missing = present = null; return; }

        if (update(mc)) {
            fading = false;
            displayTime = LINGER_TICKS;
        } else fading = true;

        if (fading) {
            if (displayTime > 0) displayTime--;
            else { missing = present = null; fading = false; }
        }
    }

    // ponytail: re-reads the disk's program every tick while aimed at a chip; cache by NBT if it ever shows in a profile
    private static boolean update(Minecraft mc) {
        RayTraceResult hit = mc.objectMouseOver;
        if (hit == null || hit.typeOfHit != RayTraceResult.Type.BLOCK) return false;
        TileEntity te = mc.world.getTileEntity(hit.getBlockPos());
        if (!(te instanceof TileMicrochip)) return false;
        NBTTagCompound prog = ItemFloppyDisk.program(heldDisk(mc.player));
        if (prog == null) return false;
        Microchip program = new Microchip();
        program.readFromNBT(prog);

        List<ItemStack> miss = new ArrayList<>(), have = new ArrayList<>();
        for (Map.Entry<Item, int[]> en : ProgramInstaller.preview(mc.player, ((TileMicrochip) te).microchip(), program).entrySet()) {
            int[] pm = en.getValue();
            if (pm[0] > 0) have.add(new ItemStack(en.getKey(), pm[0]));
            if (pm[1] > 0) miss.add(new ItemStack(en.getKey(), pm[1]));
        }
        miss.sort(ORDER);
        have.sort(ORDER);
        missing = miss;
        present = have;
        return true;
    }

    @SubscribeEvent
    public static void render(RenderGameOverlayEvent.Post e) {
        if (e.getType() != RenderGameOverlayEvent.ElementType.ALL) return;   // after health/food so left/right_height are final
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.gameSettings.hideGUI || missing == null || displayTime <= 0) return;
        int size = missing.size() + present.size();
        if (size == 0) return;
        int alpha = Math.min((int) ((displayTime - e.getPartialTicks()) * (255f / 20f)), 255);
        if (alpha <= 8) return;
        float a = alpha / 255f;

        ScaledResolution res = e.getResolution();
        int yShift = Math.max(GuiIngameForge.left_height, GuiIngameForge.right_height) + (68 - 59);
        int top = res.getScaledHeight() - Math.max(yShift, 68) - 4 - 24;
        int n = Math.min(size, MAX_ITEMS);
        int x = res.getScaledWidth() / 2 - (n * 18) / 2;

        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
                GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
        Gui.drawRect(x - 2, top - 2, x + n * 18, top + 18, (alpha << 24) | 0xC6C6C6);

        int index = 0;
        index = renderRow(mc, missing, false, x, top, index, size, a);
        renderRow(mc, present, true, x, top, index, size, a);
        GlStateManager.color(1, 1, 1, 1);
    }

    private static int renderRow(Minecraft mc, List<ItemStack> items, boolean have, int x0, int top, int index, int size, float a) {
        for (ItemStack stack : items) {
            if (index >= MAX_ITEMS) break;
            int x = x0 + index * 18;
            if (index == MAX_ITEMS - 1 && index != size - 1) {
                blit(mc, x - 1, top - 1, 0, 18, a);
                GlStateManager.enableBlend();
                String more = "+" + (size - index);
                mc.fontRenderer.drawString(more, x + 19 - 2 - mc.fontRenderer.getStringWidth(more), top + 9,
                        ((int) (a * 255) << 24) | 0xFFFFFF, false);
                index++;
                continue;
            }
            blit(mc, x - 1, top - 1, 0, 0, a);
            // ponytail: 1.12 item rendering ignores GL colour alpha, so items do not fade (the panel, slots and marks do)
            RenderHelper.enableGUIStandardItemLighting();
            mc.getRenderItem().renderItemAndEffectIntoGUI(stack, x, top);
            mc.getRenderItem().renderItemOverlayIntoGUI(mc.fontRenderer, stack, x, top, null);
            RenderHelper.disableStandardItemLighting();
            GlStateManager.disableDepth();
            blit(mc, x - 1, top - 1, 18, have ? 0 : 18, a);
            GlStateManager.enableDepth();
            index++;
        }
        return index;
    }

    static void blit(Minecraft mc, int x, int y, int u, int v, float a) {
        mc.getTextureManager().bindTexture(SLOTS);
        GlStateManager.enableBlend();
        GlStateManager.color(1, 1, 1, a);
        Gui.drawModalRectWithCustomSizedTexture(x, y, u, v, 18, 18, 64, 64);
    }

    private FloppyDiskItemsOverlay() {}
}
