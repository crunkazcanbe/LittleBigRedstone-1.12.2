package com.dogpound.littlebigredstone.guide;

import com.dogpound.littlebigredstone.guide.GuidePage.Block;
import com.dogpound.littlebigredstone.guide.GuidePage.Kind;
import com.dogpound.littlebigredstone.guide.GuidePage.Span;

import java.util.*;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Our small markdown subset for the guide book. The syntax is documented at the top of guide/en_us/index.md. */
public final class GuideParser {
    public static final String HOME = "index";
    private static final Pattern EMBED = Pattern.compile("\\{(item|logic|recipe):([^}\\s]+)}");
    private static final Pattern INLINE = Pattern.compile("\\*\\*(.+?)\\*\\*|\\[(.+?)]\\(([^)\\s]+)\\)");

    /** "logic/and_gate.md" -> "logic/and_gate" (an absolute page id) */
    public static String normalize(String target) {
        String t = target.trim();
        if (t.endsWith(".md")) t = t.substring(0, t.length() - 3);
        while (t.startsWith("/")) t = t.substring(1);
        return t;
    }

    /** a link as written on page {@code from}: relative to that page's folder ("../x", "./x", "x"), or "/x" from the top */
    public static String resolve(String from, String target) {
        String t = target.trim();
        if (t.startsWith("/")) return normalize(t);
        Deque<String> parts = new ArrayDeque<>();
        int slash = from.lastIndexOf('/');
        if (slash > 0) for (String p : from.substring(0, slash).split("/")) parts.addLast(p);
        for (String p : normalize(t).split("/")) {
            if (p.equals("..")) { if (!parts.isEmpty()) parts.removeLast(); }
            else if (!p.isEmpty() && !p.equals(".")) parts.addLast(p);
        }
        return String.join("/", parts);
    }

    public static GuidePage parse(String id, String text) {
        GuidePage page = new GuidePage(id);
        StringBuilder para = new StringBuilder();
        for (String raw : text.replace("\r", "").split("\n", -1)) {
            String line = raw.trim();
            if (line.startsWith("%%")) continue;                         // comment
            if (line.isEmpty()) { flush(page, para); continue; }
            if (line.startsWith("@")) {                                  // page settings
                flush(page, para);
                int sp = line.indexOf(' ');
                String key = sp < 0 ? line.substring(1) : line.substring(1, sp), val = sp < 0 ? "" : line.substring(sp + 1).trim();
                if (key.equals("icon")) page.icon = val;
                else if (key.equals("parent")) { page.parent = normalize(val); page.links.add(page.parent); }
                else if (key.equals("order")) { try { page.order = Integer.parseInt(val); } catch (NumberFormatException ignored) {} }
                continue;
            }
            if (line.startsWith("#")) {
                flush(page, para);
                int level = 0;
                while (level < line.length() && line.charAt(level) == '#') level++;
                String h = line.substring(level).trim();
                if (page.title.isEmpty()) page.title = stripInline(h);
                page.blocks.add(Block.text(Kind.HEADING, Math.min(level, 2), inline(page, h)));
                continue;
            }
            if (line.equals("---")) { flush(page, para); page.blocks.add(Block.refs(Kind.RULE, Collections.<String>emptyList())); continue; }
            if (line.startsWith("- ") || line.startsWith("* ")) {
                flush(page, para);
                page.blocks.add(Block.text(Kind.BULLET, 0, inline(page, line.substring(2).trim())));
                continue;
            }
            if (EMBED.matcher(line).replaceAll("").trim().isEmpty()) {     // a line of only {embeds}
                flush(page, para);
                List<String> icons = new ArrayList<>(), recipes = new ArrayList<>();
                Matcher m = EMBED.matcher(line);
                while (m.find()) {
                    if (m.group(1).equals("recipe")) recipes.add(m.group(2));
                    else icons.add(m.group(1) + ":" + m.group(2));
                }
                if (!icons.isEmpty()) page.blocks.add(Block.refs(Kind.ICONS, icons));
                if (!recipes.isEmpty()) page.blocks.add(Block.refs(Kind.RECIPES, recipes));
                continue;
            }
            if (para.length() > 0) para.append(' ');
            para.append(line);
        }
        flush(page, para);
        if (page.title.isEmpty()) page.title = id;
        return page;
    }

    private static void flush(GuidePage page, StringBuilder para) {
        if (para.length() == 0) return;
        page.blocks.add(Block.text(Kind.PARAGRAPH, 0, inline(page, para.toString())));
        para.setLength(0);
    }

    private static List<Span> inline(GuidePage page, String s) {
        List<Span> out = new ArrayList<>();
        Matcher m = INLINE.matcher(s);
        int at = 0;
        while (m.find()) {
            if (m.start() > at) out.add(new Span(s.substring(at, m.start()), false, null));
            if (m.group(1) != null) out.add(new Span(m.group(1), true, null));
            else {
                String target = resolve(page.id, m.group(3));
                page.links.add(target);
                out.add(new Span(m.group(2), false, target));
            }
            at = m.end();
        }
        if (at < s.length()) out.add(new Span(s.substring(at), false, null));
        return out;
    }

    private static String stripInline(String s) {
        StringBuilder b = new StringBuilder();
        for (Span sp : inline(new GuidePage(""), s)) b.append(sp.text);
        return b.toString();
    }

    /**
     * Every page reachable from the index through links and parents.
     * @param reader page id -> file text, or null when there is no such page
     */
    public static Map<String, GuidePage> loadAll(Function<String, String> reader) {
        Map<String, GuidePage> pages = new LinkedHashMap<>();
        Deque<String> todo = new ArrayDeque<>();
        todo.add(HOME);
        Set<String> seen = new HashSet<>(todo);
        while (!todo.isEmpty()) {
            String id = todo.poll();
            String text = reader.apply(id);
            if (text == null) continue;
            GuidePage p = parse(id, text);
            pages.put(id, p);
            for (String l : p.links) if (seen.add(l)) todo.add(l);
        }
        return pages;
    }

    private GuideParser() {}
}
