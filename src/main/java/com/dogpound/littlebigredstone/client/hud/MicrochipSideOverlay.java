package com.dogpound.littlebigredstone.client.hud;

import com.dogpound.littlebigredstone.Tags;
import com.dogpound.littlebigredstone.block.BlockMicrochip;
import com.dogpound.littlebigredstone.block.TileMicrochip;
import com.dogpound.littlebigredstone.chip.LogicEntry;
import com.dogpound.littlebigredstone.logic.io.LogicIO;
import com.dogpound.littlebigredstone.logic.io.LogicIOConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;

import java.util.Locale;

/**
 * Sneak while looking at a microchip: every face shows its side name (N/S/E/W/U/D), as in the original's
 * MicrochipOverlayRenderer, so you know which side an I/O Port talks to. Ours also says IN / OUT when an I/O Port on
 * the chip uses that side. Text only, no textures.
 */
@Mod.EventBusSubscriber(modid = Tags.MOD_ID, value = Side.CLIENT)
public final class MicrochipSideOverlay {

    @SubscribeEvent
    public static void onRenderLast(RenderWorldLastEvent e) {
        Minecraft mc = Minecraft.getMinecraft();
        EntityPlayer player = mc.player;
        RayTraceResult hit = mc.objectMouseOver;
        if (player == null || mc.gameSettings.hideGUI) return;
        if (!player.isSneaking() || hit == null || hit.typeOfHit != RayTraceResult.Type.BLOCK) return;
        BlockPos pos = hit.getBlockPos();
        if (!(player.world.getBlockState(pos).getBlock() instanceof BlockMicrochip)) return;
        TileEntity te = player.world.getTileEntity(pos);
        float pt = e.getPartialTicks();
        double cx = player.lastTickPosX + (player.posX - player.lastTickPosX) * pt;
        double cy = player.lastTickPosY + (player.posY - player.lastTickPosY) * pt;
        double cz = player.lastTickPosZ + (player.posZ - player.lastTickPosZ) * pt;
        FontRenderer font = Minecraft.getMinecraft().fontRenderer;
        GlStateManager.pushMatrix();
        GlStateManager.translate(pos.getX() + 0.5 - cx, pos.getY() + 0.5 - cy, pos.getZ() + 0.5 - cz);
        GlStateManager.disableLighting();
        GlStateManager.enableTexture2D();          // the vanilla outline pass leaves textures off: text would be invisible
        GlStateManager.enableAlpha();
        GlStateManager.disableCull();              // the glyph quads face the other way after the flip
        GlStateManager.color(1F, 1F, 1F, 1F);
        net.minecraft.client.renderer.OpenGlHelper.setLightmapTextureCoords(net.minecraft.client.renderer.OpenGlHelper.lightmapTexUnit, 240F, 240F);   // full bright
        GlStateManager.enableBlend();
        GlStateManager.depthMask(false);
        for (EnumFacing f : EnumFacing.values()) {
            GlStateManager.pushMatrix();
            face(f);
            GlStateManager.translate(0, 0, -0.505);
            GlStateManager.scale(-0.04F, -0.04F, 0.04F);
            boolean looked = f == hit.sideHit;
            String letter = f.getName().substring(0, 1).toUpperCase(Locale.ROOT);
            font.drawString(letter, -font.getStringWidth(letter) / 2, -6, looked ? 0xFFFF55 : 0xFFFFFF);
            String io = te instanceof TileMicrochip ? use((TileMicrochip) te, f) : null;
            if (io != null) {
                GlStateManager.scale(0.5F, 0.5F, 1F);
                font.drawString(io, -font.getStringWidth(io) / 2, 6, io.equals("IN") ? 0x7FD0FF : 0xFF6A50);
            }
            GlStateManager.popMatrix();
        }
        GlStateManager.depthMask(true);
        GlStateManager.enableCull();
        GlStateManager.enableLighting();
        GlStateManager.popMatrix();
    }

    /** rotate so +Z points into the block from face f, text upright */
    private static void face(EnumFacing f) {
        switch (f) {
            case SOUTH: GlStateManager.rotate(180, 0, 1, 0); break;
            case WEST: GlStateManager.rotate(90, 0, 1, 0); break;
            case EAST: GlStateManager.rotate(-90, 0, 1, 0); break;
            case UP: GlStateManager.rotate(90, 1, 0, 0); break;
            case DOWN: GlStateManager.rotate(-90, 1, 0, 0); break;
            default: break;                                        // NORTH: text faces -Z already
        }
    }

    private static String use(TileMicrochip chip, EnumFacing side) {
        boolean in = false, out = false;
        for (LogicEntry e : chip.microchip().components()) {
            if (!(e.component instanceof LogicIO)) continue;
            LogicIOConfig c = ((LogicIO) e.component).ioConfig();
            if (c.direction != side) continue;
            if (c.input) in = true; else out = true;
        }
        return in && out ? "IN+OUT" : in ? "IN" : out ? "OUT" : null;
    }

    private MicrochipSideOverlay() {}
}
