package com.dogpound.littlebigredstone.guide;

import com.dogpound.littlebigredstone.Tags;
import com.dogpound.littlebigredstone.chip.LogicType;
import com.dogpound.littlebigredstone.chip.LogicTypes;
import com.dogpound.littlebigredstone.guide.GuidePage.Block;
import com.dogpound.littlebigredstone.guide.GuidePage.Span;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.resources.IResource;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.item.crafting.Ingredient;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.crafting.IShapedRecipe;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import net.minecraftforge.oredict.OreDictionary;
import org.apache.commons.io.IOUtils;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * The guide book screen: page list on the left, the page on the right, back / forward / home on top.
 * Pages are our own markdown files in assets/littlebigredstone/guide/&lt;lang&gt;/ (resource packs can replace them).
 */
@SideOnly(Side.CLIENT)
public class GuiGuide extends GuiScreen {
    private static final int C_BG = 0xF0101114, C_PANEL = 0xFF1C1D22, C_EDGE = 0xFF3E414C, C_TEXT = 0xFFE6E8EE,
            C_DIM = 0xFF8A8D99, C_ACCENT = 0xFFB02418, C_LINK = 0xFFFF6A55, C_HOVER = 0xFF2A2C34, C_SEL = 0xFF8A2018;
    private static final int TOP = 20, NAV_W = 112, PAD = 6, LINE = 10, CELL = 18;
    private static String lastPage = GuideParser.HOME;

    private final Map<String, GuidePage> pages;
    private final Map<String, String> itemPage = new HashMap<>();    // item registry name -> page with that @icon
    private final Deque<String> back = new ArrayDeque<>(), forward = new ArrayDeque<>();
    private final List<String> navOrder = new ArrayList<>();
    private final List<Integer> navDepth = new ArrayList<>();
    private final List<Elem> elems = new ArrayList<>();
    private final Map<String, ResourceLocation> textures = new HashMap<>();
    private String current;
    private int left, top, w, h, cx, cy, cw, ch, scroll, navScroll, contentH, laidW = -1;

    /** opens the guide at {@code page} (null = where the player left off) */
    public static void open(String page) {
        Minecraft.getMinecraft().displayGuiScreen(new GuiGuide(page));
    }

    public GuiGuide(String page) {
        pages = GuideParser.loadAll(GuiGuide::readPage);
        String start = page != null ? page : lastPage;
        current = pages.containsKey(start) ? start : GuideParser.HOME;
        buildNav();
        for (GuidePage p : pages.values())
            if (p.icon != null && p.icon.startsWith("item:")) itemPage.put(p.icon.substring(5).split("@")[0], p.id);
    }

    private static String readPage(String id) {
        String lang = Minecraft.getMinecraft().getLanguageManager().getCurrentLanguage().getLanguageCode();
        for (String l : new String[]{lang, "en_us"}) {
            try (IResource r = Minecraft.getMinecraft().getResourceManager().getResource(new ResourceLocation(Tags.MOD_ID, "guide/" + l + "/" + id + ".md"));
                 InputStream in = r.getInputStream()) {
                return IOUtils.toString(in, StandardCharsets.UTF_8);
            } catch (IOException ignored) {
                // not in this language
            }
        }
        return null;
    }

    private void buildNav() {
        Comparator<GuidePage> byOrder = Comparator.<GuidePage>comparingInt(p -> p.order).thenComparing(p -> p.title);
        List<GuidePage> roots = new ArrayList<>();
        for (GuidePage p : pages.values()) if (p.parent == null || !pages.containsKey(p.parent)) roots.add(p);
        roots.sort(byOrder);
        for (GuidePage r : roots) addNav(r, 0, byOrder);
    }

    private void addNav(GuidePage p, int depth, Comparator<GuidePage> byOrder) {
        navOrder.add(p.id);
        navDepth.add(depth);
        List<GuidePage> kids = new ArrayList<>();
        for (GuidePage k : pages.values()) if (p.id.equals(k.parent) && depth < 3) kids.add(k);
        kids.sort(byOrder);
        for (GuidePage k : kids) addNav(k, depth + 1, byOrder);
    }

    @Override public boolean doesGuiPauseGame() { return false; }

    @Override
    public void initGui() {
        w = Math.min(width - 16, 440);
        h = Math.min(height - 16, 280);
        left = (width - w) / 2;
        top = (height - h) / 2;
        cx = left + NAV_W + PAD * 2;
        cy = top + TOP + PAD;
        cw = w - NAV_W - PAD * 3 - 4;      // 4 = scroll bar
        ch = h - TOP - PAD * 2;
        laidW = -1;
    }

    private void go(String id) {
        if (id == null || id.equals(current) || !pages.containsKey(id)) return;
        back.push(current);
        forward.clear();
        show(id);
    }

    private void show(String id) {
        current = id;
        lastPage = id;
        scroll = 0;
        laidW = -1;
    }

    private void goBack() { if (!back.isEmpty()) { forward.push(current); show(back.pop()); } }
    private void goForward() { if (!forward.isEmpty()) { back.push(current); show(forward.pop()); } }

    // ------------------------------------------------------------------ layout
    /** one laid-out piece of the page, y relative to the top of the content */
    private static final class Elem {
        int x, y, w, h;
        String text;          // text run (already with formatting codes)
        int color;
        String link;
        String icon;          // "item:..." / "logic:..."
        String recipe;        // item spec
        boolean rule, bullet, underline;
    }

    private Elem add(int x, int y, int w, int h) {
        Elem e = new Elem();
        e.x = x; e.y = y; e.w = w; e.h = h;
        elems.add(e);
        return e;
    }

    private void layout() {
        elems.clear();
        GuidePage page = pages.get(current);
        int y = 0;
        if (page != null) for (Block b : page.blocks) {
            switch (b.kind) {
                case HEADING: {
                    if (y > 0) y += 4;
                    y = flow(b.spans, 0, y, b.level == 1 ? C_TEXT : C_LINK, true);
                    if (b.level == 1) { add(0, y, cw, 1).rule = true; y += 4; }
                    y += 3;
                    break;
                }
                case PARAGRAPH: y = flow(b.spans, 0, y, C_TEXT, false) + 5; break;
                case BULLET: {
                    add(2, y + 3, 3, 3).bullet = true;
                    y = flow(b.spans, 9, y, C_TEXT, false) + 2;
                    break;
                }
                case RULE: add(0, y + 2, cw, 1).rule = true; y += 7; break;
                case ICONS: {
                    int x = 0;
                    for (String ref : b.refs) {
                        if (x + CELL > cw) { x = 0; y += CELL + 1; }
                        add(x, y, CELL, CELL).icon = ref;
                        x += CELL + 1;
                    }
                    y += CELL + 5;
                    break;
                }
                case RECIPES: {
                    int x = 0, rw = CELL * 3 + 22 + CELL;
                    for (String ref : b.refs) {
                        if (x > 0 && x + rw > cw) { x = 0; y += CELL * 3 + 6; }
                        add(x, y, rw, CELL * 3).recipe = ref;
                        x += rw + 10;
                    }
                    y += CELL * 3 + 7;
                    break;
                }
                default: break;
            }
        }
        contentH = y;
        laidW = cw;
    }

    /** word-wraps spans into text runs starting at (indent, y); returns the y below the last line */
    private int flow(List<Span> spans, int indent, int y, int color, boolean bold) {
        int x = indent;
        boolean space = false;
        for (Span s : spans) {
            String fmt = bold || s.bold ? "§l" : "";
            for (String tok : s.text.split("(?<=\\s)|(?=\\s)")) {
                if (tok.trim().isEmpty()) { space = x > indent; continue; }
                int sw = space ? fontRenderer.getCharWidth(' ') : 0, tw = fontRenderer.getStringWidth(fmt + tok);
                if (x + sw + tw > cw && x > indent) { x = indent; y += LINE; sw = 0; }
                Elem e = add(x + sw, y, tw, LINE - 1);
                e.text = fmt + tok;
                e.link = s.link;
                e.color = s.link != null ? C_LINK : s.bold ? 0xFFFFFFFF : color;
                e.underline = s.link != null;
                x += sw + tw;
                space = false;
            }
        }
        return y + LINE;
    }

    // ------------------------------------------------------------------ drawing
    @Override
    public void drawScreen(int mx, int my, float pt) {
        if (laidW != cw) layout();
        scroll = Math.max(0, Math.min(scroll, Math.max(0, contentH - ch)));
        drawDefaultBackground();
        drawRect(left - 1, top - 1, left + w + 1, top + h + 1, C_EDGE);
        drawRect(left, top, left + w, top + h, C_BG);
        drawRect(left, top + TOP - 1, left + w, top + TOP, C_EDGE);
        fontRenderer.drawString("§lLittle Big Redstone", left + PAD, top + 6, C_TEXT);
        drawCrumbs();
        button(0, "<", !back.isEmpty(), mx, my);
        button(1, ">", !forward.isEmpty(), mx, my);
        button(2, "Home", !current.equals(GuideParser.HOME), mx, my);

        drawNav(mx, my);

        ItemStack hoverStack = ItemStack.EMPTY;
        String hoverText = null;
        scissor(cx, cy, cw + 4, ch);
        for (Elem e : elems) {
            int ex = cx + e.x, ey = cy + e.y - scroll;
            if (ey + e.h < cy || ey > cy + ch) continue;
            boolean hover = mx >= ex && mx < ex + e.w && my >= ey && my < ey + e.h && my >= cy && my < cy + ch;
            if (e.rule) drawRect(ex, ey, ex + e.w, ey + e.h, C_ACCENT);
            else if (e.bullet) drawRect(ex, ey, ex + e.w, ey + e.h, C_ACCENT);
            else if (e.text != null) {
                fontRenderer.drawString(e.text, ex, ey, hover && e.link != null ? 0xFFFFFFFF : e.color);
                if (e.underline) drawRect(ex, ey + 8, ex + e.w, ey + 9, hover ? 0xFFFFFFFF : 0x80FF6A55);
            } else if (e.icon != null) {
                drawRect(ex, ey, ex + CELL, ey + CELL, hover ? C_HOVER : C_PANEL);
                if (e.icon.startsWith("logic:")) {
                    logicIcon(e.icon.substring(6), ex + 1, ey + 1);
                    if (hover) hoverText = logicName(e.icon.substring(6));
                } else {
                    ItemStack s = stack(e.icon.substring(5));
                    renderItem(s, ex + 1, ey + 1);
                    if (hover) hoverStack = s;
                }
            } else if (e.recipe != null) {
                ItemStack s = drawRecipe(e.recipe, ex, ey, mx, my);
                if (!s.isEmpty()) hoverStack = s;
            }
        }
        GL11.glDisable(GL11.GL_SCISSOR_TEST);
        if (contentH > ch) {                                         // scroll bar
            int bar = Math.max(12, ch * ch / contentH), by = cy + (ch - bar) * scroll / (contentH - ch);
            drawRect(cx + cw + 2, cy, cx + cw + 4, cy + ch, C_PANEL);
            drawRect(cx + cw + 2, by, cx + cw + 4, by + bar, C_EDGE);
        }
        GlStateManager.color(1F, 1F, 1F, 1F);
        super.drawScreen(mx, my, pt);
        if (!hoverStack.isEmpty()) {
            List<String> tip = getItemToolTip(hoverStack);
            String target = pageFor(hoverStack);
            if (target != null && !target.equals(current)) tip.add("§8Click: open its page");
            drawHoveringText(tip, mx, my);
        } else if (hoverText != null) drawHoveringText(Collections.singletonList(hoverText), mx, my);
    }

    private void drawCrumbs() {
        GuidePage p = pages.get(current);
        if (p == null) return;
        String crumbs = p.title;
        GuidePage parent = p.parent == null ? null : pages.get(p.parent);
        if (parent != null) crumbs = parent.title + " > " + crumbs;
        int x = left + PAD + fontRenderer.getStringWidth("§lLittle Big Redstone") + 10, max = buttonX(0) - 6 - x;
        fontRenderer.drawString(fontRenderer.trimStringToWidth(crumbs, Math.max(0, max)), x, top + 6, C_DIM);
    }

    private int buttonX(int i) { return left + w - PAD - (i == 2 ? 30 : i == 1 ? 48 : 66); }
    private int buttonW(int i) { return i == 2 ? 30 : 16; }

    private void button(int i, String label, boolean active, int mx, int my) {
        int x = buttonX(i), y = top + 3, bw = buttonW(i);
        boolean hover = active && mx >= x && mx < x + bw && my >= y && my < y + 13;
        drawRect(x, y, x + bw, y + 13, C_EDGE);
        drawRect(x + 1, y + 1, x + bw - 1, y + 12, hover ? C_SEL : C_PANEL);
        fontRenderer.drawString(label, x + (bw - fontRenderer.getStringWidth(label)) / 2 + 1, y + 3, active ? C_TEXT : 0xFF4A4D58);
    }

    private int navTop() { return top + TOP + PAD; }
    private int navH() { return h - TOP - PAD * 2; }
    private int navRowY(int i) { return navTop() + 2 + i * 12 - navScroll; }

    private void drawNav(int mx, int my) {
        int x = left + PAD, y0 = navTop(), nh = navH();
        drawRect(x - 1, y0 - 1, x + NAV_W + 1, y0 + nh + 1, C_EDGE);
        drawRect(x, y0, x + NAV_W, y0 + nh, C_PANEL);
        navScroll = Math.max(0, Math.min(navScroll, Math.max(0, navOrder.size() * 12 + 4 - nh)));
        scissor(x, y0, NAV_W, nh);
        for (int i = 0; i < navOrder.size(); i++) {
            int y = navRowY(i);
            if (y + 12 < y0 || y > y0 + nh) continue;
            GuidePage p = pages.get(navOrder.get(i));
            int ix = x + 2 + navDepth.get(i) * 8;
            boolean sel = p.id.equals(current), hover = mx >= x && mx < x + NAV_W && my >= y && my < y + 12 && my >= y0 && my < y0 + nh;
            if (sel || hover) drawRect(x + 1, y, x + NAV_W - 1, y + 12, sel ? C_SEL : C_HOVER);
            if (p.icon != null) {
                GlStateManager.pushMatrix();
                GlStateManager.translate(ix, y + 1, 0);
                GlStateManager.scale(0.625F, 0.625F, 1F);              // 16px -> 10px
                if (p.icon.startsWith("logic:")) logicIcon(p.icon.substring(6), 0, 0);
                else renderItem(stack(p.icon.substring(5)), 0, 0);
                GlStateManager.popMatrix();
                ix += 12;
            }
            fontRenderer.drawString(fontRenderer.trimStringToWidth(p.title, x + NAV_W - 2 - ix), ix, y + 2, sel ? 0xFFFFFFFF : navDepth.get(i) == 0 ? C_TEXT : C_DIM);
        }
        GL11.glDisable(GL11.GL_SCISSOR_TEST);
    }

    private void scissor(int x, int y, int sw, int sh) {
        int f = new ScaledResolution(mc).getScaleFactor();
        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        GL11.glScissor(x * f, mc.displayHeight - (y + sh) * f, sw * f, sh * f);
    }

    // ------------------------------------------------------------------ icons and recipes
    /** "mod:name@meta" -> stack (EMPTY if the item does not exist) */
    static ItemStack stack(String spec) {
        String[] p = spec.split("@");
        Item item = Item.getByNameOrId(p[0]);
        if (item == null) return ItemStack.EMPTY;
        int meta = 0;
        if (p.length > 1) try { meta = Integer.parseInt(p[1]); } catch (NumberFormatException ignored) {}
        return new ItemStack(item, 1, meta);
    }

    private void renderItem(ItemStack s, int x, int y) {
        if (s.isEmpty()) { fontRenderer.drawString("?", x + 5, y + 4, C_DIM); return; }
        GlStateManager.enableDepth();
        RenderHelper.enableGUIStandardItemLighting();
        itemRender.renderItemAndEffectIntoGUI(s, x, y);
        itemRender.renderItemOverlayIntoGUI(fontRenderer, s, x, y, null);
        RenderHelper.disableStandardItemLighting();
        GlStateManager.disableDepth();
        GlStateManager.disableLighting();
    }

    private void texture(String name, int x, int y, int rgb) {
        ResourceLocation rl = textures.computeIfAbsent(name, n -> new ResourceLocation(Tags.MOD_ID, "textures/logic/" + n + ".png"));
        mc.getTextureManager().bindTexture(rl);
        GlStateManager.enableBlend();
        GlStateManager.color((rgb >> 16 & 255) / 255F, (rgb >> 8 & 255) / 255F, (rgb & 255) / 255F, 1F);
        drawModalRectWithCustomSizedTexture(x, y, 0, 0, 16, 16, 16, 16);
        GlStateManager.color(1F, 1F, 1F, 1F);
    }

    /** a logic piece as the microchip editor draws it: dark tile, light border, white glyph */
    private void logicIcon(String tex, int x, int y) {
        LogicType t = logicType(tex);
        String shape = t != null && Arrays.asList("io", "reader", "tag", "battery").contains(t.id) ? "circle" : "square";
        texture("background_" + shape, x, y, 0x2A2C34);
        texture("border_" + shape, x, y, 0xB8BBC6);
        texture(tex, x, y, 0xFFFFFF);
    }

    /** "io_input" -> io, "and_gate" -> and_gate */
    private static LogicType logicType(String tex) {
        LogicType best = null;
        for (LogicType t : LogicTypes.all())
            if ((tex.equals(t.id) || tex.startsWith(t.id + "_")) && (best == null || t.id.length() > best.id.length())) best = t;
        return best;
    }

    private static String logicName(String tex) {
        LogicType t = logicType(tex);
        return t == null ? tex : t.englishName;
    }

    private ItemStack drawRecipe(String spec, int x, int y, int mx, int my) {
        ItemStack want = stack(spec), hover = ItemStack.EMPTY;
        IRecipe r = want.isEmpty() ? null : findRecipe(want);
        for (int gy = 0; gy < 3; gy++)
            for (int gx = 0; gx < 3; gx++) slot(x + gx * CELL, y + gy * CELL);
        int ox = x + CELL * 3 + 22, oy = y + CELL;
        fontRenderer.drawString("§l→", x + CELL * 3 + 7, oy + 5, C_DIM);
        slot(ox, oy);
        if (r == null) {
            fontRenderer.drawString("no", x + 20, y + 15, C_DIM);
            fontRenderer.drawString("recipe", x + 12, y + 25, C_DIM);
            renderItem(want, ox + 1, oy + 1);
            return hoverAt(want, ox, oy, mx, my);
        }
        List<Ingredient> ings = r.getIngredients();
        int rw = r instanceof IShapedRecipe ? ((IShapedRecipe) r).getRecipeWidth() : 3;
        long tick = Minecraft.getSystemTime() / 1000;
        for (int i = 0; i < ings.size() && i < 9; i++) {
            ItemStack[] options = ings.get(i).getMatchingStacks();
            if (options.length == 0) continue;
            ItemStack s = options[(int) (tick % options.length)].copy();
            if (s.getMetadata() == OreDictionary.WILDCARD_VALUE) s.setItemDamage(0);
            int sx = x + (i % rw) * CELL, sy = y + (i / rw) * CELL;
            renderItem(s, sx + 1, sy + 1);
            if (hover.isEmpty()) hover = hoverAt(s, sx, sy, mx, my);
        }
        ItemStack out = r.getRecipeOutput();
        renderItem(out, ox + 1, oy + 1);
        return hover.isEmpty() ? hoverAt(out, ox, oy, mx, my) : hover;
    }

    private ItemStack hoverAt(ItemStack s, int x, int y, int mx, int my) {
        return mx >= x && mx < x + CELL && my >= y && my < y + CELL && my >= cy && my < cy + ch ? s : ItemStack.EMPTY;
    }

    private void slot(int x, int y) {
        drawRect(x, y, x + CELL, y + CELL, C_EDGE);
        drawRect(x + 1, y + 1, x + CELL - 1, y + CELL - 1, C_PANEL);
    }

    /** the first crafting recipe that makes this item (and metadata, for coloured items) */
    static IRecipe findRecipe(ItemStack want) {
        for (IRecipe r : ForgeRegistries.RECIPES) {
            ItemStack out = r.getRecipeOutput();
            if (!out.isEmpty() && out.getItem() == want.getItem() && (!want.getHasSubtypes() || out.getMetadata() == want.getMetadata())) return r;
        }
        return null;
    }

    /** the page to open when an item is clicked: logic pieces -> their page, else a page using it as @icon */
    private String pageFor(ItemStack s) {
        if (s.isEmpty() || s.getItem().getRegistryName() == null) return null;
        String name = s.getItem().getRegistryName().toString();
        if (s.getItem() instanceof com.dogpound.littlebigredstone.item.ItemLogic) {
            String id = "logic/" + ((com.dogpound.littlebigredstone.item.ItemLogic) s.getItem()).type.id;
            if (pages.containsKey(id)) return id;
        }
        return itemPage.get(name);
    }

    // ------------------------------------------------------------------ input
    @Override
    protected void mouseClicked(int mx, int my, int button) throws IOException {
        super.mouseClicked(mx, my, button);
        if (button == 3) { goBack(); return; }
        if (button == 4) { goForward(); return; }
        if (button != 0) return;
        for (int i = 0; i < 3; i++) {
            int x = buttonX(i);
            if (mx >= x && mx < x + buttonW(i) && my >= top + 3 && my < top + 16) {
                if (i == 0) goBack(); else if (i == 1) goForward(); else go(GuideParser.HOME);
                return;
            }
        }
        if (mx >= left + PAD && mx < left + PAD + NAV_W && my >= navTop() && my < navTop() + navH()) {
            for (int i = 0; i < navOrder.size(); i++) {
                int y = navRowY(i);
                if (my >= y && my < y + 12) { go(navOrder.get(i)); return; }
            }
            return;
        }
        if (mx < cx || mx >= cx + cw || my < cy || my >= cy + ch) return;
        for (Elem e : elems) {
            int ex = cx + e.x, ey = cy + e.y - scroll;
            if (mx < ex || mx >= ex + e.w || my < ey || my >= ey + e.h) continue;
            if (e.link != null) { go(e.link); return; }
            if (e.icon != null && e.icon.startsWith("logic:")) {
                LogicType t = logicType(e.icon.substring(6));
                if (t != null) go("logic/" + t.id);
                return;
            }
            if (e.icon != null) { go(pageFor(stack(e.icon.substring(5)))); return; }
        }
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel == 0) return;
        int mx = Mouse.getEventX() * width / mc.displayWidth;
        int step = wheel > 0 ? -24 : 24;
        if (mx < left + PAD + NAV_W + PAD) navScroll += step;
        else scroll += step;
    }

    @Override
    protected void keyTyped(char c, int key) throws IOException {
        if (key == Keyboard.KEY_BACK) { goBack(); return; }
        if (key == Keyboard.KEY_UP) { scroll -= LINE * 2; return; }
        if (key == Keyboard.KEY_DOWN) { scroll += LINE * 2; return; }
        if (key == Keyboard.KEY_PRIOR) { scroll -= ch - LINE; return; }
        if (key == Keyboard.KEY_NEXT) { scroll += ch - LINE; return; }
        if (key == Keyboard.KEY_HOME) { go(GuideParser.HOME); return; }
        if (mc.gameSettings.keyBindInventory.isActiveAndMatches(key)) { mc.displayGuiScreen(null); return; }
        super.keyTyped(c, key);
    }
}
