package com.dogpound.littlebigredstone.stickynote.client;

import com.dogpound.littlebigredstone.Tags;
import com.dogpound.littlebigredstone.stickynote.StickyNoteData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Draws the 180x180 paper note: nine-sliced background, pin, and the wrapped text (StickyNoteViewRenderer, Swedz, MIT). */
@SideOnly(Side.CLIENT)
public final class StickyNoteDraw {
    private static final ResourceLocation[] BG = new ResourceLocation[16], PIN = new ResourceLocation[16];
    static {
        for (EnumDyeColor c : EnumDyeColor.values()) {
            BG[c.getMetadata()] = new ResourceLocation(Tags.MOD_ID, "textures/gui/sticky_note/background_" + c.getName() + ".png");
            PIN[c.getMetadata()] = new ResourceLocation(Tags.MOD_ID, "textures/gui/sticky_note/pin_" + c.getName() + ".png");
        }
    }

    private static final Map<String, String> FORMATTED = new HashMap<>();

    /** markdown -> formatting codes, cached (notes are drawn every frame) */
    public static String formatted(String raw) {
        if (FORMATTED.size() > 256) FORMATTED.clear();
        return FORMATTED.computeIfAbsent(raw, StickyNoteData::format);
    }

    public static int argb(int dyeMeta, float alpha) {
        return Math.max(0, Math.min(255, (int) (alpha * 255))) << 24 | StickyNoteData.textRgb(dyeMeta);
    }

    /** background at 0,0 in the current matrix: 64x64 texture nine-sliced to 180x180 (21 px corners), pin on top */
    public static void background(int color, float alpha) {
        Minecraft mc = Minecraft.getMinecraft();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
                GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
        GlStateManager.color(1F, 1F, 1F, alpha);
        mc.getTextureManager().bindTexture(BG[color & 15]);
        int s = StickyNoteData.NOTE_SIZE, t = 64, b = 21, mid = t - 2 * b, inner = s - 2 * b;
        int[] src = {0, b, t - b}, srcLen = {b, mid, b}, dst = {0, b, s - b}, dstLen = {b, inner, b};
        for (int i = 0; i < 3; i++)
            for (int j = 0; j < 3; j++)
                Gui.drawScaledCustomSizeModalRect(dst[i], dst[j], src[i], src[j], srcLen[i], srcLen[j], dstLen[i], dstLen[j], t, t);
        mc.getTextureManager().bindTexture(PIN[color & 15]);
        Gui.drawModalRectWithCustomSizedTexture(s / 2 - 9, 4, 0, 0, 32, 32, 32, 32);
        GlStateManager.color(1F, 1F, 1F, 1F);
    }

    /** the formatted text in the 170 px wide box at 5,27, at most 14 lines, no shadow */
    public static void text(String formatted, int textColor, float alpha) {
        FontRenderer fr = Minecraft.getMinecraft().fontRenderer;
        GlStateManager.enableBlend();
        List<String> lines = fr.listFormattedStringToWidth(formatted, StickyNoteData.TEXT_WIDTH);
        int c = argb(textColor, alpha);
        for (int i = 0; i < lines.size() && i < StickyNoteData.MAX_LINES; i++)
            fr.drawString(lines.get(i), StickyNoteData.TEXT_X, StickyNoteData.TEXT_Y + i * StickyNoteData.LINE_HEIGHT, c);
        GlStateManager.color(1F, 1F, 1F, 1F);
    }

    /** a whole note at x,y scaled to size x size */
    public static void note(int x, int y, int size, int color, int textColor, String rawText, float alpha) {
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, 0);
        float scale = size / (float) StickyNoteData.NOTE_SIZE;
        GlStateManager.scale(scale, scale, 1F);
        background(color, alpha);
        text(formatted(rawText), textColor, alpha);
        GlStateManager.popMatrix();
    }

    private StickyNoteDraw() {}
}
