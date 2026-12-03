package com.dogpound.littlebigredstone.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import org.lwjgl.opengl.GL11;

/** clip drawing to a GUI-space rectangle (glScissor works in real window pixels, bottom-up) */
final class ScaledClip {
    static void begin(Minecraft mc, int x, int y, int w, int h) {
        int f = new ScaledResolution(mc).getScaleFactor();
        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        GL11.glScissor(x * f, mc.displayHeight - (y + h) * f, w * f, h * f);
    }

    static void end() { GL11.glDisable(GL11.GL_SCISSOR_TEST); }

    private ScaledClip() {}
}
