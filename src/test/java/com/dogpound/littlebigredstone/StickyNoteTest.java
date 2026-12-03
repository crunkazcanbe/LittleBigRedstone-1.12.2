package com.dogpound.littlebigredstone;

import com.dogpound.littlebigredstone.chip.LogicTypes;
import com.dogpound.littlebigredstone.chip.Microchip;
import com.dogpound.littlebigredstone.logic.gate.LogicGate;
import com.dogpound.littlebigredstone.stickynote.MicrochipStickyNotes;
import com.dogpound.littlebigredstone.stickynote.NoteBoard;
import com.dogpound.littlebigredstone.stickynote.StickyNoteData;
import com.dogpound.littlebigredstone.stickynote.StickyNoteEntry;
import net.minecraft.nbt.NBTTagCompound;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.function.ToIntFunction;

import static org.junit.jupiter.api.Assertions.*;

/** Sticky notes: microchip NBT round trip + old saves, placement rules, text limits, wrapping, markdown, note board coords. */
class StickyNoteTest {
    static final ToIntFunction<String> SIX = s -> s.length() * 6;    // a fake font: every glyph 6 px

    @Test
    void microchipNotesRoundTrip() {
        Microchip chip = new Microchip();
        chip.addComponent(0, 0, LogicTypes.gate(LogicGate.Kind.AND).create());
        assertNotNull(chip.notes().add(chip, 64, 32, 4, "**Hi**\n- [x] done", 10, true));
        assertNotNull(chip.notes().add(chip, 100, 100, 15, "", StickyNoteData.defaultTextColor(15), false));
        NBTTagCompound tag = chip.writeToNBT();

        Microchip back = new Microchip();
        back.readFromNBT(tag);
        assertEquals(2, back.notes().size());
        StickyNoteEntry a = back.notes().get(0), b = back.notes().get(1);
        assertEquals(64, a.x); assertEquals(32, a.y); assertEquals(4, a.color);
        assertEquals("**Hi**\n- [x] done", a.text); assertEquals(10, a.textColor); assertTrue(a.editable);
        assertEquals(15, b.color); assertEquals(0, b.textColor); assertFalse(b.editable);
        assertEquals(tag, back.writeToNBT());
    }

    @Test
    void oldSavesHaveNoNotes() {
        Microchip chip = new Microchip();
        chip.addComponent(0, 0, LogicTypes.gate(LogicGate.Kind.OR).create());
        NBTTagCompound tag = chip.writeToNBT();
        assertFalse(tag.hasKey("notes"));                     // nothing extra written when there are no notes
        tag.removeTag("notes");
        Microchip back = new Microchip();
        back.notes().add(back, 0, 0, 0, "stale", 15, true);
        back.readFromNBT(tag);
        assertTrue(back.notes().isEmpty());
        assertEquals(1, back.components().size());
    }

    @Test
    void placementRules() {
        Microchip chip = new Microchip();
        chip.addComponent(0, 0, LogicTypes.gate(LogicGate.Kind.AND).create());   // 16x16 or bigger at 0,0
        assertFalse(MicrochipStickyNotes.canPlace(chip, 8, 8));                  // on the gate
        assertTrue(MicrochipStickyNotes.canPlace(chip, 160, 0));
        assertFalse(MicrochipStickyNotes.canPlace(chip, -1, 50));                // off the board
        assertFalse(MicrochipStickyNotes.canPlace(chip, MicrochipStickyNotes.GRID_W - 15, 50));
        assertTrue(MicrochipStickyNotes.canPlace(chip, MicrochipStickyNotes.GRID_W - 16, MicrochipStickyNotes.GRID_H - 16));
        StickyNoteEntry n = chip.notes().add(chip, 160, 0, 0, "a", 15, true);
        assertNotNull(n);
        assertNull(chip.notes().add(chip, 170, 10, 0, "b", 15, true));           // overlaps the first note
        assertNotNull(chip.notes().add(chip, 176, 0, 0, "c", 15, true));         // touching is fine
        assertTrue(chip.notes().overlaps(150, 0, 16, 16));                       // what PacketEdit.fits can ask
        assertSame(n, chip.notes().at(165, 5));
        chip.notes().remove(n.slot);
        assertEquals(n.slot, chip.notes().add(chip, 160, 0, 1, "", 15, true).slot);   // lowest free slot again
    }

    @Test
    void sanitizeLimits() {
        assertEquals("ab", StickyNoteData.sanitize("a\u00a7b"));
        assertEquals("a\nb", StickyNoteData.sanitize("a\r\nb"));
        StringBuilder many = new StringBuilder();
        for (int i = 0; i < 30; i++) many.append("x\n");
        String s = StickyNoteData.sanitize(many.toString());
        assertEquals(StickyNoteData.MAX_LINES, s.split("\n", -1).length);
        StringBuilder huge = new StringBuilder();
        for (int i = 0; i < 5000; i++) huge.append('i');
        assertEquals(StickyNoteData.MAX_CHARS, StickyNoteData.sanitize(huge.toString()).length());
        assertEquals("", StickyNoteData.sanitize(null));
    }

    @Test
    void layoutWrapsLikeTheEditor() {
        List<int[]> l = StickyNoteData.layout("", SIX, 170);
        assertEquals(1, l.size());
        l = StickyNoteData.layout("abc\n", SIX, 170);                             // trailing newline = empty last line
        assertEquals(2, l.size());
        assertArrayEquals(new int[]{4, 4}, l.get(1));
        l = StickyNoteData.layout("aaaa bbbb", SIX, 30);                          // 5 glyphs per line, breaks at the space
        assertEquals(2, l.size());
        assertArrayEquals(new int[]{0, 4}, l.get(0));
        assertArrayEquals(new int[]{5, 9}, l.get(1));
        l = StickyNoteData.layout("abcdefghij", SIX, 30);                         // one long word breaks anywhere
        assertEquals(2, l.size());
        assertArrayEquals(new int[]{0, 5}, l.get(0));
        l = StickyNoteData.layout("a\n\nb", SIX, 170);                            // empty line in between
        assertEquals(3, l.size());
    }

    @Test
    void fitsTheBox() {
        StringBuilder sb = new StringBuilder();
        for (int i = 1; i < StickyNoteData.MAX_LINES; i++) sb.append("line\n");
        sb.append("last");
        assertTrue(StickyNoteData.fits(sb.toString(), SIX));                    // exactly 14 lines
        assertFalse(StickyNoteData.fits(sb + "\n", SIX));                       // a 15th line
        StringBuilder wide = new StringBuilder();                               // 28 glyphs = 168 px per line
        for (int i = 0; i < 28 * StickyNoteData.MAX_LINES; i++) wide.append('w');
        assertTrue(StickyNoteData.fits(wide.toString(), SIX));
        assertFalse(StickyNoteData.fits(wide + "w", SIX));
    }

    @Test
    void markdown() {
        assertEquals("\u00a7lbold\u00a7r", StickyNoteData.format("**bold**"));
        assertEquals("\u00a7lbold \u00a7l\u00a7oit\u00a7r\u00a7l x\u00a7r", StickyNoteData.format("**bold *it* x**"));   // nested: back to bold after
        assertEquals("\u00a7l\u00a7oboth\u00a7r", StickyNoteData.format("***both***"));
        assertEquals("\u00a7nu\u00a7r \u00a7ms\u00a7r", StickyNoteData.format("__u__ ~~s~~"));
        assertEquals("*not italic*", StickyNoteData.format("\\*not italic\\*"));
        assertEquals("  " + StickyNoteData.BULLET + " item", StickyNoteData.format("  - item"));
        assertEquals(StickyNoteData.BOX_EMPTY + " todo\n" + StickyNoteData.BOX_CHECKED + " done", StickyNoteData.format("- [ ] todo\n- [x] done"));
        assertEquals(String.valueOf(LogicTypes.IO.symbol), StickyNoteData.format("<io>"));
        assertEquals(String.valueOf(LogicTypes.IO.symbol), StickyNoteData.format("<little_big_redstone:io>"));
        assertEquals("<nope>", StickyNoteData.format("<nope>"));
    }

    @Test
    void defaultTextColours() {
        assertEquals(0, StickyNoteData.defaultTextColor(15));     // black note -> white text
        assertEquals(0, StickyNoteData.defaultTextColor(7));      // gray note -> white text
        assertEquals(15, StickyNoteData.defaultTextColor(4));     // yellow note -> black text
    }

    @Test
    void noteBoardCoordinates() {
        for (int size = NoteBoard.MIN_SIZE; size <= NoteBoard.MAX_SIZE; size += NoteBoard.STEP_SIZE)
            for (int x = 0; x <= 480 - size; x += 7) {
                float f = NoteBoard.toPercent(x, 480, size);
                assertTrue(NoteBoard.validPos(f), "x=" + x + " size=" + size);
                assertEquals(x, NoteBoard.toPixel(f, 480, size), 1, "x=" + x + " size=" + size);
            }
        assertTrue(NoteBoard.validSize(90));
        assertFalse(NoteBoard.validSize(100));
        assertFalse(NoteBoard.validSize(225));
        assertFalse(NoteBoard.validPos(Float.NaN));
    }
}
