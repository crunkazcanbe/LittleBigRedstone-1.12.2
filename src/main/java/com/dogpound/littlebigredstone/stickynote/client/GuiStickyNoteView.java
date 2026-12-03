package com.dogpound.littlebigredstone.stickynote.client;

import com.dogpound.littlebigredstone.stickynote.StickyNoteData;
import com.dogpound.littlebigredstone.stickynote.StickyNoteRef;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.I18n;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.input.Keyboard;

import java.io.IOException;

/** Reading a note: the 180x180 note centred, Done (+ Edit if it isn't sealed) below (StickyNoteViewScreen, Swedz, MIT). */
@SideOnly(Side.CLIENT)
public class GuiStickyNoteView extends GuiScreen {
    static final int UI_W = StickyNoteData.NOTE_SIZE, UI_H = 214;

    protected final StickyNoteRef ref;
    protected int left, top;
    private String formatted;

    public GuiStickyNoteView(StickyNoteRef ref) { this.ref = ref; }

    @Override
    public void initGui() {
        left = width / 2 - UI_W / 2;
        top = height / 2 - UI_H / 2;
        buttonList.clear();
        if (ref.editable) {
            buttonList.add(new GuiButton(0, left, top + UI_H - 20, 87, 20, I18n.format("gui.done")));
            buttonList.add(new GuiButton(1, left + 87 + 6, top + UI_H - 20, 87, 20, I18n.format("text.littlebigredstone.sticky_note_edit")));
        } else buttonList.add(new GuiButton(0, left, top + UI_H - 20, UI_W, 20, I18n.format("gui.done")));
        formatted = StickyNoteData.format(ref.text);
    }

    @Override
    protected void actionPerformed(GuiButton b) {
        if (b.id == 0) closeToWorld(mc);
        else mc.displayGuiScreen(new GuiStickyNoteEdit(ref, true));
    }

    @Override
    protected void keyTyped(char c, int key) throws IOException {
        if (key == Keyboard.KEY_ESCAPE) closeToWorld(mc);
        else super.keyTyped(c, key);
    }

    @Override
    public void drawScreen(int mx, int my, float pt) {
        drawDefaultBackground();
        GlStateManager.pushMatrix();
        GlStateManager.translate(left, top, 0);
        StickyNoteDraw.background(ref.color, 1F);
        StickyNoteDraw.text(formatted, ref.textColor, 1F);
        GlStateManager.popMatrix();
        super.drawScreen(mx, my, pt);
    }

    /** back to the game; tells the server when a container (note board) was open */
    static void closeToWorld(Minecraft mc) {
        if (mc.player != null && mc.player.openContainer != mc.player.inventoryContainer) mc.player.closeScreen();
        else mc.displayGuiScreen(null);
    }
}
