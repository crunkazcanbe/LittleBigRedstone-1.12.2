package com.dogpound.littlebigredstone.gui;

import com.dogpound.littlebigredstone.chip.Microchip;
import com.dogpound.littlebigredstone.stickynote.*;
import com.dogpound.littlebigredstone.stickynote.client.StickyNoteClient;
import com.dogpound.littlebigredstone.stickynote.client.StickyNoteDraw;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.resources.I18n;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.client.config.GuiUtils;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.util.ArrayList;
import java.util.List;

/**
 * Sticky notes on the microchip editor's grid, self-contained so GuiMicrochip only forwards draw/click calls.
 * The 1.12 editor has no cursor item, so a "note slot" (shown below the palette) stands in for carrying a note:
 * click it to pick up the shown inventory note, right-click it for the next one. With a note picked up, left-click the
 * grid to stick it (right-click: same, but creative players keep the item), Ctrl snaps to the 16 px grid.
 * Left-click a stuck note to take it back, right-click to read it (or edit it if it isn't sealed); hover it to preview.
 * Same rules as Little Big Redstone's MicrochipWidget (Swedz, MIT): 16x16, inside the board, no overlap with notes or pieces.
 */
@SideOnly(Side.CLIENT)
public final class StickyNoteBoardLayer {
    private static final int SLOT = 18;
    private final BlockPos pos;
    private final Minecraft mc = Minecraft.getMinecraft();
    private boolean armed;
    private int pick;

    public StickyNoteBoardLayer(BlockPos pos) { this.pos = pos; }

    public boolean isArmed() { return armed; }
    public void disarm() { armed = false; }

    /** inventory slot of the note in the slot, or -1 */
    private int currentSlot() {
        List<Integer> slots = new ArrayList<>();
        for (int i = 0; i < mc.player.inventory.mainInventory.size(); i++)
            if (ItemStickyNote.is(mc.player.inventory.mainInventory.get(i))) slots.add(i);
        for (int i = 0; i < mc.player.inventory.mainInventory.size(); i++) {           // then notes inside logic arrays
            ItemStack a = mc.player.inventory.mainInventory.get(i);
            if (!(a.getItem() instanceof com.dogpound.littlebigredstone.item.ItemLogicArray)) continue;
            List<ItemStack> in = com.dogpound.littlebigredstone.item.ItemLogicArray.load(a);
            for (int j = 0; j < in.size(); j++) if (ItemStickyNote.is(in.get(j))) slots.add(com.dogpound.littlebigredstone.item.ItemLogicArray.noteSlot(i, j));
        }
        if (slots.isEmpty()) return -1;
        pick = Math.floorMod(pick, slots.size());
        return slots.get(pick);
    }

    private static boolean inSlot(int slotX, int slotY, int mx, int my) { return mx >= slotX && my >= slotY && mx < slotX + SLOT && my < slotY + SLOT; }

    /** top-left of a note placed at the mouse: centred on it, or snapped to the 16 px grid with Ctrl */
    private static int place(int boardCoord) { return GuiScreen.isCtrlKeyDown() ? (boardCoord / 16) * 16 : boardCoord - 8; }

    private void item(ItemStack s, int x, int y) {
        RenderHelper.enableGUIStandardItemLighting();
        mc.getRenderItem().renderItemAndEffectIntoGUI(s, x, y);
        RenderHelper.disableStandardItemLighting();
        GlStateManager.disableDepth();
    }

    private ItemStack held() {
        int s = currentSlot();
        if (s < 0) { armed = false; return ItemStack.EMPTY; }
        return com.dogpound.littlebigredstone.item.ItemLogicArray.noteAt(mc.player, s);
    }

    /**
     * The notes on the board and the note about to be placed. Called inside GuiMicrochip's zoomed board transform:
     * everything here is in board units, bmx/bmy = mouse on the board, onBoard = the mouse is over the board view.
     */
    public void drawBoard(Microchip chip, int bmx, int bmy, boolean onBoard) {
        for (StickyNoteEntry e : chip.notes()) item(ItemStickyNote.of(e), e.x, e.y);
        ItemStack note = held();
        if (armed && onBoard && !note.isEmpty()) {
            int x = place(bmx), y = place(bmy);
            item(note, x, y);
            boolean ok = MicrochipStickyNotes.canPlace(chip, x, y);
            Gui.drawRect(x, y, x + 16, y + 16, ok ? 0x40FFFFFF : 0x60FF3030);
        }
    }

    /** the note slot below the palette (screen coordinates) */
    public void drawSlot(int slotX, int slotY, int mx, int my) {
        Gui.drawRect(slotX, slotY, slotX + SLOT, slotY + SLOT, armed ? 0xFF8A2018 : inSlot(slotX, slotY, mx, my) ? 0xFF3A3D48 : 0xFF2A2C34);
        ItemStack note = held();
        if (note.isEmpty()) return;
        item(note, slotX + 1, slotY + 1);
        mc.getRenderItem().renderItemOverlayIntoGUI(mc.fontRenderer, note, slotX + 1, slotY + 1, null);
        GlStateManager.disableDepth();
    }

    /** hover help for the slot, or a preview of the hovered note's text */
    public void drawTooltip(Microchip chip, int slotX, int slotY, int mx, int my, int bmx, int bmy, boolean onBoard) {
        GuiScreen screen = mc.currentScreen;
        if (screen == null) return;
        if (inSlot(slotX, slotY, mx, my)) {
            List<String> lines = new ArrayList<>();
            lines.add(I18n.format("text.littlebigredstone.sticky_note"));
            lines.add("\u00a78" + I18n.format("text.littlebigredstone.sticky_note_slot.pick"));
            lines.add("\u00a78" + I18n.format("text.littlebigredstone.sticky_note_slot.next"));
            lines.add("\u00a78" + I18n.format("text.littlebigredstone.sticky_note_slot.grid"));
            GuiUtils.drawHoveringText(lines, mx, my, screen.width, screen.height, -1, mc.fontRenderer);
            return;
        }
        if (armed || !onBoard) return;
        StickyNoteEntry e = chip.notes().at(bmx, bmy);
        if (e == null || e.text.isEmpty()) return;
        int size = NoteBoard.DEFAULT_SIZE;
        int x = Math.min(mx + 12, screen.width - size - 4), y = Math.max(4, Math.min(my - 12, screen.height - size - 4));
        GlStateManager.pushMatrix();
        GlStateManager.translate(0, 0, 400);
        StickyNoteDraw.note(x, y, size, e.color, e.textColor, e.text, 1F);
        GlStateManager.popMatrix();
    }

    /** @return true if the click was a sticky note action (GuiMicrochip should then stop handling it) */
    public boolean mouseClicked(Microchip chip, int slotX, int slotY, int mx, int my, int bmx, int bmy, boolean onBoard, int button) {
        if (inSlot(slotX, slotY, mx, my)) {
            if (button == 0) armed = !armed && currentSlot() >= 0;
            else if (button == 1) pick++;
            return true;
        }
        if (!onBoard) return false;
        if (armed && (button == 0 || button == 1)) {
            int s = currentSlot(), x = place(bmx), y = place(bmy);
            if (s < 0) armed = false;
            else if (MicrochipStickyNotes.canPlace(chip, x, y))
                StickyNotePackets.sendToServer(new StickyNotePackets.ChipNote(StickyNotePackets.ChipNote.PLACE, pos, s, x, y, button == 0));
            return true;
        }
        StickyNoteEntry e = chip.notes().at(bmx, bmy);
        if (e == null) return false;
        if (button == 0) StickyNotePackets.sendToServer(new StickyNotePackets.ChipNote(StickyNotePackets.ChipNote.TAKE, pos, e.slot, 0, 0, false));
        else if (button == 1) StickyNoteClient.open(StickyNoteRef.microchip(pos, e), e.editable);
        else return false;
        return true;
    }
}
