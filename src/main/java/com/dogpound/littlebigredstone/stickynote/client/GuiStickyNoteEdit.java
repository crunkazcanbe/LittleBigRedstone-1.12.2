package com.dogpound.littlebigredstone.stickynote.client;

import com.dogpound.littlebigredstone.gui.GuiMicrochip;
import com.dogpound.littlebigredstone.stickynote.NoteBoard;
import com.dogpound.littlebigredstone.stickynote.StickyNoteData;
import com.dogpound.littlebigredstone.stickynote.StickyNotePackets;
import com.dogpound.littlebigredstone.stickynote.StickyNoteRef;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.resources.I18n;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.GL11;

import java.io.IOException;
import java.util.List;

/**
 * Editing a note: the raw markdown on the left note (multi-line editor with cursor, selection, word jumps, clipboard),
 * the formatted result on the right, Done below. Text that would not fit the 170x126 box is refused.
 * Port of StickyNoteEditScreen / StickyNoteEditWidget / StickyNoteEdit (Swedz, MIT). Esc leaves without saving.
 */
@SideOnly(Side.CLIENT)
public class GuiStickyNoteEdit extends GuiStickyNoteView {
    private final boolean returnToView;
    private String text;
    private int cursor, anchor, ticks;
    private boolean modified, started;
    private List<int[]> lines;

    public GuiStickyNoteEdit(StickyNoteRef ref, boolean returnToView) {
        super(ref);
        this.returnToView = returnToView;
        this.text = ref.text;
    }

    @Override
    public void initGui() {
        left = width / 2 - UI_W / 2 - (UI_W / 2 + 10);
        top = height / 2 - UI_H / 2;
        buttonList.clear();
        buttonList.add(new GuiButton(0, left + UI_W / 2 + 10, top + UI_H - 20, UI_W, 20, I18n.format("gui.done")));
        Keyboard.enableRepeatEvents(true);
        if (!started) { started = true; cursor = anchor = text.length(); }
        relayout();
    }

    @Override public void onGuiClosed() { Keyboard.enableRepeatEvents(false); }

    private FontRenderer font() { return fontRenderer != null ? fontRenderer : mc.fontRenderer; }
    private void relayout() { lines = StickyNoteData.layout(text, font()::getStringWidth, StickyNoteData.TEXT_WIDTH); }

    // ------------------------------------------------------------------ closing / saving
    @Override
    protected void actionPerformed(GuiButton b) { done(); }

    private void done() {
        StickyNoteRef saved = ref.withText(text);
        close(saved);
        if (modified) {
            saved.apply(mc.player);                                       // client prediction, the server re-checks
            StickyNotePackets.sendToServer(new StickyNotePackets.Note(saved, StickyNotePackets.Note.DONE_EDIT));
        }
    }

    private void close(StickyNoteRef saved) {
        if (returnToView) mc.displayGuiScreen(new GuiStickyNoteView(saved));
        else if (ref.type == StickyNoteRef.MICROCHIP) mc.displayGuiScreen(new GuiMicrochip(ref.pos));
        else if (ref.type == StickyNoteRef.NOTE_BOARD && mc.player.openContainer instanceof NoteBoard.Menu)
            mc.displayGuiScreen(new GuiNoteBoard((NoteBoard.Menu) mc.player.openContainer));
        else closeToWorld(mc);
    }

    @Override
    public void updateScreen() {
        ticks++;
        if (!ref.isStillValid(mc.player)) closeToWorld(mc);
    }

    // ------------------------------------------------------------------ editing
    private int selStart() { return Math.min(cursor, anchor); }
    private int selEnd() { return Math.max(cursor, anchor); }

    private void insert(String s) {
        StringBuilder sb = new StringBuilder();
        for (char c : s.toCharArray()) if (StickyNoteData.allowedChar(c)) sb.append(c);
        if (sb.length() == 0 && cursor == anchor) return;
        String nt = text.substring(0, selStart()) + sb + text.substring(selEnd());
        if (!StickyNoteData.fits(nt, font()::getStringWidth)) return;
        int at = selStart() + sb.length();
        setText(nt);
        cursor = anchor = at;
    }

    private void setText(String t) {
        text = t;
        modified = true;
        relayout();
    }

    private void removeTo(int target) {
        if (cursor != anchor) { insert(""); return; }
        int a = Math.max(0, Math.min(cursor, target)), b = Math.min(text.length(), Math.max(cursor, target));
        if (a == b) return;
        setText(text.substring(0, a) + text.substring(b));
        cursor = anchor = a;
    }

    /** like GuiTextField word jumps: forward skips the word then the spaces, backward the spaces then the word */
    private int wordFrom(int pos, int dir) {
        int i = pos;
        if (dir > 0) {
            while (i < text.length() && !Character.isWhitespace(text.charAt(i))) i++;
            while (i < text.length() && Character.isWhitespace(text.charAt(i))) i++;
        } else {
            while (i > 0 && Character.isWhitespace(text.charAt(i - 1))) i--;
            while (i > 0 && !Character.isWhitespace(text.charAt(i - 1))) i--;
        }
        return i;
    }

    private void moveTo(int pos, boolean select) {
        cursor = Math.max(0, Math.min(text.length(), pos));
        if (!select) anchor = cursor;
    }

    /** {line, column} of a text index (the last line containing it wins, like the original) */
    private int[] lineOf(int index) {
        int[] best = {0, 0};
        for (int i = 0; i < lines.size(); i++) {
            int[] l = lines.get(i);
            if (index >= l[0] && index <= l[1]) best = new int[]{i, index - l[0]};
        }
        return best;
    }

    private String lineText(int i) { return text.substring(lines.get(i)[0], lines.get(i)[1]); }

    /** character index on a line nearest to a pixel x (StickyNoteEdit.DisplayLine.findIndex) */
    private int findIndex(String line, int px) {
        FontRenderer fr = font();
        if (px <= 0) return 0;
        if (fr.getStringWidth(line) <= px) return line.length();
        int last = 0, w = 0;
        for (int i = 0; i < line.length(); i++) {
            w += fr.getCharWidth(line.charAt(i));
            if (px == w) return i + 1;
            if (px < w && px > last) return Math.abs(w - px) <= Math.abs(last - px) ? i + 1 : i;
            last = w;
        }
        return 0;
    }

    private int indexAt(int line, int px, int fallbackCol) {
        if (line < 0) return 0;
        if (line >= lines.size()) return text.length();
        return lines.get(line)[0] + (px < 0 ? fallbackCol : findIndex(lineText(line), px));
    }

    private void moveVertically(int dir, boolean select) {
        int[] lc = lineOf(cursor);
        int px = font().getStringWidth(lineText(lc[0]).substring(0, lc[1]));
        moveTo(indexAt(lc[0] + dir, px, lc[1]), select);
    }

    @Override
    protected void keyTyped(char c, int key) throws IOException {
        boolean ctrl = isCtrlKeyDown(), shift = isShiftKeyDown();
        if (key == Keyboard.KEY_ESCAPE) { closeToWorld(mc); return; }
        if (isKeyComboCtrlA(key)) { anchor = 0; cursor = text.length(); return; }
        if (isKeyComboCtrlC(key)) { setClipboardString(text.substring(selStart(), selEnd())); return; }
        if (isKeyComboCtrlV(key)) { insert(getClipboardString()); return; }
        if (isKeyComboCtrlX(key)) { setClipboardString(text.substring(selStart(), selEnd())); insert(""); return; }
        switch (key) {
            case Keyboard.KEY_RETURN: case Keyboard.KEY_NUMPADENTER: insert("\n"); return;
            case Keyboard.KEY_BACK: removeTo(ctrl ? wordFrom(cursor, -1) : cursor - 1); return;
            case Keyboard.KEY_DELETE: removeTo(ctrl ? wordFrom(cursor, 1) : cursor + 1); return;
            case Keyboard.KEY_LEFT: moveTo(ctrl ? wordFrom(cursor, -1) : cursor - 1, shift); return;
            case Keyboard.KEY_RIGHT: moveTo(ctrl ? wordFrom(cursor, 1) : cursor + 1, shift); return;
            case Keyboard.KEY_UP: moveVertically(-1, shift); return;
            case Keyboard.KEY_DOWN: moveVertically(1, shift); return;
            case Keyboard.KEY_HOME: moveTo(lines.get(lineOf(cursor)[0])[0], shift); return;
            case Keyboard.KEY_END: moveTo(lines.get(lineOf(cursor)[0])[1], shift); return;
            default: break;
        }
        if (c != 0 && StickyNoteData.allowedChar(c) && c != '\n') insert(String.valueOf(c));
    }

    private boolean inBox(int mx, int my) {
        int x = left + StickyNoteData.TEXT_X, y = top + StickyNoteData.TEXT_Y;
        return mx >= x && my >= y && mx < x + StickyNoteData.TEXT_WIDTH && my < y + StickyNoteData.TEXT_HEIGHT;
    }

    private void jumpTo(int mx, int my, boolean select) {
        int lx = mx - left - StickyNoteData.TEXT_X, ly = my - top - StickyNoteData.TEXT_Y;
        int line = ly / StickyNoteData.LINE_HEIGHT;
        moveTo(line >= lines.size() ? text.length() : indexAt(line, lx, 0), select);
    }

    @Override
    protected void mouseClicked(int mx, int my, int button) throws IOException {
        super.mouseClicked(mx, my, button);
        if (button == 0 && inBox(mx, my)) jumpTo(mx, my, isShiftKeyDown());
    }

    @Override
    protected void mouseClickMove(int mx, int my, int button, long time) {
        if (button == 0 && inBox(mx, my)) jumpTo(mx, my, true);
    }

    // ------------------------------------------------------------------ drawing
    @Override
    public void drawScreen(int mx, int my, float pt) {
        drawDefaultBackground();
        FontRenderer fr = font();
        int color = StickyNoteDraw.argb(ref.textColor, 1F);
        GlStateManager.pushMatrix();
        GlStateManager.translate(left, top, 0);
        StickyNoteDraw.background(ref.color, 1F);
        GlStateManager.translate(StickyNoteData.TEXT_X, StickyNoteData.TEXT_Y, 0);
        for (int i = 0; i < lines.size(); i++) fr.drawString(lineText(i), 0, i * StickyNoteData.LINE_HEIGHT, color);
        drawSelection(fr);
        if ((ticks / 6) % 2 == 0) {
            int[] lc = lineOf(cursor);
            int cx = fr.getStringWidth(lineText(lc[0]).substring(0, lc[1])), cy = lc[0] * StickyNoteData.LINE_HEIGHT;
            if (lc[1] == lineText(lc[0]).length()) fr.drawString("_", cx, cy, color);
            else drawRect(cx - 1, cy - 1, cx, cy + StickyNoteData.LINE_HEIGHT, color);
        }
        GlStateManager.popMatrix();

        GlStateManager.pushMatrix();                                        // live preview on the right
        GlStateManager.translate(left + UI_W + 20, top, 0);
        StickyNoteDraw.background(ref.color, 1F);
        StickyNoteDraw.text(StickyNoteDraw.formatted(text), ref.textColor, 1F);
        GlStateManager.popMatrix();
        for (GuiButton b : buttonList) b.drawButton(mc, mx, my, pt);
    }

    /** blue inverted boxes over the selected part of each line (like GuiTextField) */
    private void drawSelection(FontRenderer fr) {
        if (cursor == anchor) return;
        int s = selStart(), e = selEnd();
        Tessellator t = Tessellator.getInstance();
        BufferBuilder b = t.getBuffer();
        GlStateManager.color(0F, 0F, 1F, 1F);
        GlStateManager.disableTexture2D();
        GlStateManager.enableColorLogic();
        GlStateManager.colorLogicOp(GlStateManager.LogicOp.OR_REVERSE);
        b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION);
        for (int i = 0; i < lines.size(); i++) {
            int[] l = lines.get(i);
            if (s > l[1] || e < l[0]) continue;
            String lt = lineText(i);
            int x0 = s >= l[0] ? fr.getStringWidth(lt.substring(0, s - l[0])) : 0;
            int x1 = e <= l[1] ? fr.getStringWidth(lt.substring(0, e - l[0])) : fr.getStringWidth(lt);
            if (x0 == x1) continue;
            int y0 = i * StickyNoteData.LINE_HEIGHT, y1 = y0 + StickyNoteData.LINE_HEIGHT;
            b.pos(x0, y1, 0).endVertex();
            b.pos(x1, y1, 0).endVertex();
            b.pos(x1, y0, 0).endVertex();
            b.pos(x0, y0, 0).endVertex();
        }
        t.draw();
        GlStateManager.disableColorLogic();
        GlStateManager.enableTexture2D();
        GlStateManager.color(1F, 1F, 1F, 1F);
    }
}
