package com.dogpound.littlebigredstone;

import com.dogpound.littlebigredstone.chip.LogicType;
import com.dogpound.littlebigredstone.chip.LogicTypes;
import com.dogpound.littlebigredstone.guide.GuidePage;
import com.dogpound.littlebigredstone.guide.GuideParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/** Parses every guide page and checks links, parents, icons and recipes point at things that exist. */
class GuideParseTest {
    static final Path ASSETS = Paths.get("src/main/resources/assets/littlebigredstone");
    static final Path GUIDE = ASSETS.resolve("guide/en_us");

    static Map<String, String> files() throws IOException {
        Map<String, String> out = new TreeMap<>();
        try (Stream<Path> s = Files.walk(GUIDE)) {
            for (Path p : s.filter(p -> p.toString().endsWith(".md") && !p.toString().contains("/.")).collect(Collectors.toList())) {
                String id = GUIDE.relativize(p).toString().replace('\\', '/');
                out.put(id.substring(0, id.length() - 3), new String(Files.readAllBytes(p), StandardCharsets.UTF_8));
            }
        }
        return out;
    }

    @Test
    void syntax() {
        GuidePage p = GuideParser.parse("logic/x", "%% hidden\n@parent logic\n@order 3\n# Title **B**\n\nSee [a](../index) and [b](or_gate.md) **bold**\nnext line\n\n- item\n{logic:and_gate} {item:minecraft:stone@1}\n{recipe:littlebigredstone:io}\n---\n");
        assertEquals("Title B", p.title);
        assertEquals("logic", p.parent);
        assertEquals(3, p.order);
        assertEquals(Arrays.asList("logic", "index", "logic/or_gate"), p.links);
        List<GuidePage.Kind> kinds = new ArrayList<>();
        for (GuidePage.Block b : p.blocks) kinds.add(b.kind);
        assertEquals(Arrays.asList(GuidePage.Kind.HEADING, GuidePage.Kind.PARAGRAPH, GuidePage.Kind.BULLET,
                GuidePage.Kind.ICONS, GuidePage.Kind.RECIPES, GuidePage.Kind.RULE), kinds);
        GuidePage.Block para = p.blocks.get(1);
        assertTrue(para.spans.stream().anyMatch(s -> s.bold && s.text.equals("bold")));
        assertTrue(para.spans.get(para.spans.size() - 1).text.endsWith("next line"));
        assertEquals(Arrays.asList("logic:and_gate", "item:minecraft:stone@1"), p.blocks.get(3).refs);
        assertEquals("index", GuideParser.resolve("logic/io", "/index"));
        assertEquals("redstone_bits", GuideParser.resolve("logic/io", "../redstone_bits.md"));
        assertEquals("logic/io", GuideParser.resolve("index", "logic/io"));
    }

    @Test
    void everyPageParsesAndEveryLinkExists() throws IOException {
        Map<String, String> files = files();
        assertTrue(files.containsKey(GuideParser.HOME), "index.md is missing");
        List<String> problems = new ArrayList<>(), noRecipe = new ArrayList<>();
        for (Map.Entry<String, String> f : files.entrySet()) {
            GuidePage page = GuideParser.parse(f.getKey(), f.getValue());
            if (page.title.equals(page.id)) problems.add(page.id + ": no # title");
            for (String l : page.links) if (!files.containsKey(l)) problems.add(page.id + ": link to missing page '" + l + "'");
            List<String> refs = new ArrayList<>();
            if (page.icon != null) refs.add(page.icon);
            for (GuidePage.Block b : page.blocks) {
                if (b.kind == GuidePage.Kind.ICONS) refs.addAll(b.refs);
                if (b.kind == GuidePage.Kind.RECIPES) for (String r : b.refs) {
                    refs.add("item:" + r);
                    if (!recipeJsonExists(r)) noRecipe.add(r);
                }
            }
            for (String r : refs) {
                String err = checkRef(r);
                if (err != null) problems.add(page.id + ": " + err);
            }
        }
        // every page must be reachable from the index (the game only loads pages it can reach)
        Map<String, GuidePage> loaded = GuideParser.loadAll(files::get);
        for (String id : files.keySet()) if (!loaded.containsKey(id)) problems.add(id + ": not reachable from index");
        // every logic piece has a page
        for (LogicType t : LogicTypes.all()) if (!files.containsKey("logic/" + t.id)) problems.add("no page logic/" + t.id + " for " + t.englishName);
        if (!noRecipe.isEmpty()) System.out.println("[GuideParseTest] no recipe JSON yet (the book shows 'no recipe'): " + noRecipe);
        assertTrue(problems.isEmpty(), String.join("\n", problems));
    }

    /** null if fine, else what is wrong */
    static String checkRef(String ref) {
        if (ref.startsWith("logic:")) {
            String tex = ref.substring(6);
            return Files.exists(ASSETS.resolve("textures/logic/" + tex + ".png")) ? null : "missing logic texture " + tex;
        }
        if (!ref.startsWith("item:")) return "unknown embed " + ref;
        String id = ref.substring(5).split("@")[0];
        String[] p = id.split(":");
        if (p.length != 2) return "bad item id " + id;
        if (!p[0].equals(Tags.MOD_ID)) return null;                  // vanilla / other mods: trust them
        String n = p[1];
        if (Files.exists(ASSETS.resolve("models/item/" + n + ".json")) || Files.exists(ASSETS.resolve("blockstates/" + n + ".json"))) return null;
        try (Stream<Path> s = Files.list(ASSETS.resolve("models/item"))) {
            if (s.anyMatch(f -> f.getFileName().toString().startsWith(n + "_"))) return null;
        } catch (IOException ignored) {
            // fall through
        }
        return "unknown item " + id;
    }

    static boolean recipeJsonExists(String spec) {
        String[] p = spec.split("@");
        String item = p[0];
        int meta = p.length > 1 ? Integer.parseInt(p[1]) : 0;
        try (Stream<Path> s = Files.list(ASSETS.resolve("recipes"))) {
            for (Path f : s.collect(Collectors.toList())) {
                String json = new String(Files.readAllBytes(f), StandardCharsets.UTF_8).replaceAll("\\s", "");
                int r = json.indexOf("\"result\":");
                if (r < 0) continue;
                String result = json.substring(r);
                boolean metaOk = meta == 0 ? !result.matches(".*\"data\":[1-9].*") : result.contains("\"data\":" + meta + ",") || result.contains("\"data\":" + meta + "}");
                if (result.contains("\"item\":\"" + item + "\"") && metaOk) return true;
            }
        } catch (IOException e) {
            return false;
        }
        return false;
    }
}
