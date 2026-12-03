package com.dogpound.littlebigredstone.guide;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** One parsed guide page (no Minecraft classes, so tests can parse pages without a game). Syntax: see guide/en_us/index.md. */
public final class GuidePage {
    public enum Kind { HEADING, PARAGRAPH, BULLET, ICONS, RECIPES, RULE }

    /** a run of text: plain, **bold** or a [link](page) */
    public static final class Span {
        public final String text;
        public final boolean bold;
        public final String link;
        Span(String text, boolean bold, String link) { this.text = text; this.bold = bold; this.link = link; }
    }

    public static final class Block {
        public final Kind kind;
        public final int level;            // heading level (1 = #, 2 = ##)
        public final List<Span> spans;     // text blocks
        public final List<String> refs;    // ICONS: "item:mod:name@meta" / "logic:texture"; RECIPES: "mod:name@meta"
        Block(Kind kind, int level, List<Span> spans, List<String> refs) {
            this.kind = kind;
            this.level = level;
            this.spans = spans;
            this.refs = refs;
        }
        static Block text(Kind k, int level, List<Span> spans) { return new Block(k, level, spans, Collections.<String>emptyList()); }
        static Block refs(Kind k, List<String> refs) { return new Block(k, 0, Collections.<Span>emptyList(), refs); }
    }

    public final String id;
    public String title = "";
    /** sidebar icon: "item:mod:name@meta" or "logic:texture", or null */
    public String icon;
    /** page this one is listed under in the sidebar, or null for top level */
    public String parent;
    public int order;
    public final List<Block> blocks = new ArrayList<>();
    /** every page id this page links to (links + parent) */
    public final List<String> links = new ArrayList<>();

    GuidePage(String id) { this.id = id; }
}
