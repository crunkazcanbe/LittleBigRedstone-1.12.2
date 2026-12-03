package com.dogpound.littlebigredstone.stickynote.client;

import com.dogpound.littlebigredstone.Tags;
import com.dogpound.littlebigredstone.stickynote.*;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.inventory.ClickType;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.input.Mouse;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * The note board (NoteBoardScreen, Swedz, MIT): your inventory at the bottom, the whole screen above it is a board.
 * Carry a note out of the inventory and left-click to pin it, left-click a pinned note to pick it up, right-click one
 * to read/edit it, scroll over a note (or while carrying one) to resize it 45..180 in steps of 45. The dashed square
 * is where looked-at wall notes appear: drag and scroll it the same way.
 */
@SideOnly(Side.CLIENT)
public class GuiNoteBoard extends GuiContainer {
    private static final ResourceLocation PANEL = new ResourceLocation(Tags.MOD_ID, "textures/gui/note_board.png");
    private static final ResourceLocation HUD = new ResourceLocation(Tags.MOD_ID, "textures/gui/note_board_hud.png");

    private int carriedSize = NoteBoard.DEFAULT_SIZE;
    private boolean holdingHud;
    private ItemStack floating = ItemStack.EMPTY;

    public GuiNoteBoard(NoteBoard.Menu menu) {
        super(menu);
        xSize = 176;
        ySize = 90;
    }

    private int windowId() { return inventorySlots.windowId; }
    private ItemStack carried() { return mc.player.inventory.getItemStack(); }
    private boolean outside(int mx, int my) { return hasClickedOutside(mx, my, guiLeft, guiTop); }

    @Override
    public void initGui() {
        super.initGui();
        guiTop = height - ySize - 24;
    }

    // ------------------------------------------------------------------ drawing
    @Override
    public void drawScreen(int mx, int my, float pt) {
        drawDefaultBackground();
        ItemStack held = carried();
        boolean hide = outside(mx, my) && ItemStickyNote.is(held);
        floating = hide ? held : ItemStack.EMPTY;
        if (hide) mc.player.inventory.setItemStack(ItemStack.EMPTY);       // drawn as a note instead of an item icon
        try {
            super.drawScreen(mx, my, pt);
        } finally {
            if (hide) mc.player.inventory.setItemStack(held);
        }
        renderHoveredToolTip(mx, my);
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float pt, int mx, int my) {
        for (NoteBoard.Note n : NoteBoard.client) note(n.x(width), n.y(height), n.size, n.stack);
        drawHudPlaceholder(mx, my);
        if (!floating.isEmpty()) {
            int x = NoteBoard.toPixel(NoteBoard.clamp01(NoteBoard.toPercent(mx - carriedSize / 2, width, carriedSize)), width, carriedSize);
            int y = NoteBoard.toPixel(NoteBoard.clamp01(NoteBoard.toPercent(my - carriedSize / 2, height, carriedSize)), height, carriedSize);
            note(x, y, carriedSize, floating);
        }
        GlStateManager.color(1F, 1F, 1F, 1F);
        mc.getTextureManager().bindTexture(PANEL);
        drawTexturedModalRect(guiLeft, guiTop, 0, 0, xSize, ySize);
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mx, int my) {}         // no "Inventory" label, like the original

    private static void note(int x, int y, int size, ItemStack s) {
        StickyNoteDraw.note(x, y, size, ItemStickyNote.color(s), ItemStickyNote.textColor(s), ItemStickyNote.text(s), 1F);
    }

    private void drawHudPlaceholder(int mx, int my) {
        int size = holdingHud ? carriedSize : StickyNoteConfig.inWorldViewSize;
        float fx = holdingHud ? NoteBoard.clamp01(NoteBoard.toPercent(mx - size / 2, width, size)) : (float) StickyNoteConfig.inWorldViewX;
        float fy = holdingHud ? NoteBoard.clamp01(NoteBoard.toPercent(my - size / 2, height, size)) : (float) StickyNoteConfig.inWorldViewY;
        GlStateManager.enableBlend();
        GlStateManager.color(1F, 1F, 1F, 0.5F);
        mc.getTextureManager().bindTexture(HUD);
        drawModalRectWithCustomSizedTexture(NoteBoard.toPixel(fx, width, size), NoteBoard.toPixel(fy, height, size), 0, 0, size, size, size, size);
        GlStateManager.color(1F, 1F, 1F, 1F);
    }

    private boolean hoveringHud(int mx, int my) {
        int size = StickyNoteConfig.inWorldViewSize;
        int x = NoteBoard.toPixel((float) StickyNoteConfig.inWorldViewX, width, size), y = NoteBoard.toPixel((float) StickyNoteConfig.inWorldViewY, height, size);
        return mx >= x && mx <= x + size && my >= y && my <= y + size;
    }

    // ------------------------------------------------------------------ clicks
    @Override
    protected void mouseClicked(int mx, int my, int button) throws IOException {
        if (outside(mx, my) && (place(mx, my, button) || take(mx, my, button) || edit(mx, my, button))) return;
        super.mouseClicked(mx, my, button);
    }

    private boolean place(int mx, int my, int button) {
        ItemStack held = carried();
        if (button != 0 || (!holdingHud && !ItemStickyNote.is(held))) return false;
        float px = NoteBoard.clamp01(NoteBoard.toPercent(mx - carriedSize / 2, width, carriedSize));
        float py = NoteBoard.clamp01(NoteBoard.toPercent(my - carriedSize / 2, height, carriedSize));
        if (holdingHud) {
            StickyNoteConfig.inWorldViewX = px;
            StickyNoteConfig.inWorldViewY = py;
            StickyNoteConfig.inWorldViewSize = carriedSize;
            StickyNoteConfig.save();
            holdingHud = false;
        } else {
            ItemStack one = held.copy();
            one.setCount(1);
            held.shrink(1);
            List<NoteBoard.Note> board = new ArrayList<>(NoteBoard.client);
            board.add(new NoteBoard.Note(px, py, carriedSize, one));
            NoteBoard.client = board;
            StickyNotePackets.sendToServer(new StickyNotePackets.Board(StickyNotePackets.Board.PLACE, windowId(), -1, px, py, carriedSize));
        }
        return true;
    }

    private boolean take(int mx, int my, int button) {
        if (button != 0) return false;
        if (hoveringHud(mx, my)) {
            carriedSize = StickyNoteConfig.inWorldViewSize;
            holdingHud = true;
            return true;
        }
        int i = NoteBoard.findAt(NoteBoard.client, mx, my, width, height);
        if (i < 0) return false;
        NoteBoard.Note n = NoteBoard.client.get(i);
        ItemStack held = carried();
        boolean same = ItemStack.areItemsEqual(held, n.stack) && ItemStack.areItemStackTagsEqual(held, n.stack) && held.getCount() < held.getMaxStackSize();
        if (!held.isEmpty() && !same) return false;
        carriedSize = n.size;
        if (held.isEmpty()) mc.player.inventory.setItemStack(n.stack.copy());
        else held.grow(1);
        List<NoteBoard.Note> board = new ArrayList<>(NoteBoard.client);
        board.remove(i);
        NoteBoard.client = board;
        StickyNotePackets.sendToServer(new StickyNotePackets.Board(StickyNotePackets.Board.TAKE, windowId(), i, 0, 0, 0));
        return true;
    }

    private boolean edit(int mx, int my, int button) {
        if (button != 1 || !carried().isEmpty()) return false;
        int i = NoteBoard.findAt(NoteBoard.client, mx, my, width, height);
        if (i < 0) return false;
        NoteBoard.Note n = NoteBoard.client.get(i);
        StickyNoteClient.open(StickyNoteRef.noteBoard(i, n), ItemStickyNote.editable(n.stack));
        return true;
    }

    @Override
    protected void mouseReleased(int mx, int my, int state) {
        if (outside(mx, my) && ItemStickyNote.is(carried())) return;
        super.mouseReleased(mx, my, state);
    }

    @Override
    protected void handleMouseClick(Slot slot, int slotId, int button, ClickType type) {
        carriedSize = NoteBoard.DEFAULT_SIZE;
        super.handleMouseClick(slot, slotId, button, type);
    }

    // ------------------------------------------------------------------ scrolling = resizing
    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel == 0) return;
        int mx = Mouse.getEventX() * width / mc.displayWidth, my = height - Mouse.getEventY() * height / mc.displayHeight - 1;
        if (!outside(mx, my)) return;
        if (holdingHud || ItemStickyNote.is(carried())) carriedSize = resize(carriedSize, wheel);
        else if (carried().isEmpty() && !scrollHud(mx, my, wheel)) scrollNote(mx, my, wheel);
    }

    private static int resize(int size, int wheel) {
        int step = wheel > 0 ? NoteBoard.STEP_SIZE : -NoteBoard.STEP_SIZE;
        return Math.max(NoteBoard.MIN_SIZE, Math.min(NoteBoard.MAX_SIZE, size + step));
    }

    private boolean scrollHud(int mx, int my, int wheel) {
        if (!hoveringHud(mx, my)) return false;
        int old = StickyNoteConfig.inWorldViewSize, size = resize(old, wheel), diff = old - size;
        int x = NoteBoard.toPixel((float) StickyNoteConfig.inWorldViewX, width, old) + diff / 2;
        int y = NoteBoard.toPixel((float) StickyNoteConfig.inWorldViewY, height, old) + diff / 2;
        StickyNoteConfig.inWorldViewX = NoteBoard.clamp01(NoteBoard.toPercent(x, width, size));
        StickyNoteConfig.inWorldViewY = NoteBoard.clamp01(NoteBoard.toPercent(y, height, size));
        StickyNoteConfig.inWorldViewSize = size;
        StickyNoteConfig.save();
        return true;
    }

    private void scrollNote(int mx, int my, int wheel) {
        int i = NoteBoard.findAt(NoteBoard.client, mx, my, width, height);
        if (i < 0) return;
        NoteBoard.Note n = NoteBoard.client.get(i);
        int size = resize(n.size, wheel), diff = n.size - size;
        float x = NoteBoard.clamp01(NoteBoard.toPercent(n.x(width) + diff / 2, width, size));
        float y = NoteBoard.clamp01(NoteBoard.toPercent(n.y(height) + diff / 2, height, size));
        List<NoteBoard.Note> board = new ArrayList<>(NoteBoard.client);
        board.set(i, n.moveTo(x, y, size));
        NoteBoard.client = board;
        StickyNotePackets.sendToServer(new StickyNotePackets.Board(StickyNotePackets.Board.MOVE, windowId(), i, x, y, size));
    }
}
