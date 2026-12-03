package com.dogpound.littlebigredstone.stickynote;

import com.dogpound.littlebigredstone.chip.LogicType;
import com.dogpound.littlebigredstone.chip.LogicTypes;

import java.util.ArrayList;
import java.util.List;
import java.util.function.ToIntFunction;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Sticky note text rules, shared by every place a note lives (item, wall entity, microchip, note board).
 * Ported from Little Big Redstone's StickyNote / StickyNoteEdit (Swedz, MIT): same 170 x 126 text box (14 lines of
 * the 9 px font), same markdown, same default text colours. The markdown becomes 1.12 formatting codes.
 */
public final class StickyNoteData {
    /** text box inside the 180 x 180 note, in GUI pixels (the original's contentLeft/Top, maxContentWidth/Height) */
    public static final int NOTE_SIZE = 180, TEXT_X = 5, TEXT_Y = 27, TEXT_WIDTH = 170, TEXT_HEIGHT = 126, LINE_HEIGHT = 9;
    public static final int MAX_LINES = TEXT_HEIGHT / LINE_HEIGHT;
    /** server-side cap (it has no font): 14 lines of the narrowest glyph is under this */
    public static final int MAX_CHARS = 1536;

    /** 1.12 has no DyeColor.getTextColor(): the 1.21 sign/text colours by dye metadata */
    private static final int[] TEXT_RGB = {
            0xFFFFFF, 0xFF681F, 0xFF00FF, 0x9AC0CD, 0xFFFF00, 0xBFFF00, 0xFF69B4, 0x808080,
            0xD3D3D3, 0x00FFFF, 0xA020F0, 0x0000FF, 0x8B4513, 0x00FF00, 0xFF0000, 0x000000};

    public static int textRgb(int dyeMeta) { return TEXT_RGB[dyeMeta & 15]; }

    /** gray and black notes get white text, the rest black (StickyNoteItem.getDefaultTextColor) */
    public static int defaultTextColor(int noteColor) {
        int c = noteColor & 15;
        return c == 7 || c == 15 ? 0 : 15;
    }

    // ------------------------------------------------------------------ text limits

    public static boolean allowedChar(char c) { return c == '\n' || (c >= ' ' && c != 127 && c != '\u00a7'); }

    /** what the server stores: allowed characters only, at most MAX_LINES lines and MAX_CHARS characters */
    public static String sanitize(String text) {
        if (text == null) return "";
        StringBuilder sb = new StringBuilder(Math.min(text.length(), MAX_CHARS));
        int lines = 1;
        for (int i = 0; i < text.length() && sb.length() < MAX_CHARS; i++) {
            char c = text.charAt(i);
            if (c == '\r' || !allowedChar(c)) continue;
            if (c == '\n' && ++lines > MAX_LINES) break;
            sb.append(c);
        }
        return sb.toString();
    }

    /**
     * Wraps the raw text into lines of at most {@code width} pixels: '\n' always breaks, long lines break at the last
     * space (which is then skipped), a single over-long word breaks anywhere. A trailing '\n' gives an empty last
     * line (the cursor sits there). Returns {start, end} character ranges.
     */
    public static List<int[]> layout(String text, ToIntFunction<String> widthOf, int width) {
        List<int[]> lines = new ArrayList<>();
        int i = 0, n = text.length();
        while (true) {
            int nl = text.indexOf('\n', i), end = nl < 0 ? n : nl, s = i;
            do {
                int e = fit(text, s, end, widthOf, width);
                lines.add(new int[]{s, e});
                s = e;
                if (s < end && text.charAt(s) == ' ') s++;
            } while (s < end);
            if (nl < 0) break;
            i = nl + 1;
        }
        return lines;
    }

    private static int fit(String text, int s, int end, ToIntFunction<String> widthOf, int width) {
        int e = s;
        while (e < end && widthOf.applyAsInt(text.substring(s, e + 1)) <= width) e++;
        if (e >= end) return end;
        int space = text.lastIndexOf(' ', e);
        if (space > s) return space;
        return Math.max(e, s + 1);
    }

    /** the editor's limit: the wrapped text must fit the 126 px tall box */
    public static boolean fits(String text, ToIntFunction<String> widthOf) {
        return text.length() <= MAX_CHARS && layout(text, widthOf, TEXT_WIDTH).size() <= MAX_LINES;
    }

    // ------------------------------------------------------------------ markdown -> formatting codes

    private static final Pattern MARKDOWN = Pattern.compile(
            "(\\\\(?<escaped>[\\\\*_~<>\\-\\[\\]]))"
                    + "|(?<checkbox>^(?<checkboxspaces>[ \\t]*)[-*]\\s\\[(?<checkboxfilled>[\\sxX])]\\s)"
                    + "|(?<bulletpoint>^(?<bulletpointspaces>[ \\t]*)[-*]\\s)"
                    + "|(?<!\\*)\\*\\*\\*(?<bolditalic>[\\s\\S]+?)\\*\\*\\*(?!\\*)"
                    + "|(?<!\\*)\\*\\*(?<bold>[\\s\\S]+?)\\*\\*(?!\\*)"
                    + "|(?<!\\*)\\*(?<italic>[\\s\\S]+?)\\*(?!\\*)"
                    + "|(?<!_)__(?<underline>[\\s\\S]+?)__(?!_)"
                    + "|(?<!~)~~(?<strikethrough>[\\s\\S]+?)~~(?!~)"
                    + "|(?<placeholder><(?<placeholderkey>[^>]+)>)",
            Pattern.MULTILINE);

    public static final String BULLET = "\u2022", BOX_EMPTY = "\u2610", BOX_CHECKED = "\u2612";

    /**
     * The original's markdown (***bold italic***, **bold**, *italic*, __underline__, ~~strike~~, "- " bullets,
     * "- [ ] " / "- [x] " checkboxes, &lt;logic_id&gt; symbols, \ escapes) as a 1.12 formatted string.
     */
    public static String format(String text) { return format(text, ""); }

    private static String format(String text, String style) {
        StringBuilder out = new StringBuilder();
        Matcher m = MARKDOWN.matcher(text);
        int last = 0;
        while (m.find()) {
            if (m.start() > last) out.append(text, last, m.start());
            String g;
            if ((g = m.group("escaped")) != null) out.append(g);
            else if (m.group("checkbox") != null)
                out.append(m.group("checkboxspaces")).append(m.group("checkboxfilled").trim().isEmpty() ? BOX_EMPTY : BOX_CHECKED).append(' ');
            else if (m.group("bulletpoint") != null) out.append(m.group("bulletpointspaces")).append(BULLET).append(' ');
            else if ((g = m.group("bolditalic")) != null) styled(out, g, style, "\u00a7l\u00a7o");
            else if ((g = m.group("bold")) != null) styled(out, g, style, "\u00a7l");
            else if ((g = m.group("italic")) != null) styled(out, g, style, "\u00a7o");
            else if ((g = m.group("underline")) != null) styled(out, g, style, "\u00a7n");
            else if ((g = m.group("strikethrough")) != null) styled(out, g, style, "\u00a7m");
            else if (m.group("placeholder") != null) {
                LogicType t = logicType(m.group("placeholderkey"));
                if (t != null) out.append(t.symbol);
                else out.append('<').append(format(m.group("placeholder").substring(1), style));
            }
            last = m.end();
        }
        if (last < text.length()) out.append(text.substring(last));
        return out.toString();
    }

    /** styled run, then back to the surrounding style (reset restores the text colour given to drawString) */
    private static void styled(StringBuilder out, String inner, String style, String code) {
        String s = style + code;
        out.append(s).append(format(inner, s)).append("\u00a7r").append(style);
    }

    private static LogicType logicType(String key) {
        int colon = key.indexOf(':');
        if (colon >= 0) {
            String ns = key.substring(0, colon);
            if (!ns.equals("littlebigredstone") && !ns.equals("little_big_redstone")) return null;
            key = key.substring(colon + 1);
        }
        return LogicTypes.get(key);
    }

    private StickyNoteData() {}
}
