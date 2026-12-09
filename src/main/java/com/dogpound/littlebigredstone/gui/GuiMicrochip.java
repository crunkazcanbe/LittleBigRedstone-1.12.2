package com.dogpound.littlebigredstone.gui;

import com.dogpound.littlebigredstone.LBRItems;
import com.dogpound.littlebigredstone.block.TileMicrochip;
import com.dogpound.littlebigredstone.chip.*;
import com.dogpound.littlebigredstone.item.ItemLogic;
import com.dogpound.littlebigredstone.logic.gate.GateConfig;
import com.dogpound.littlebigredstone.logic.gate.LogicGate;
import com.dogpound.littlebigredstone.logic.io.LogicIO;
import com.dogpound.littlebigredstone.logic.io.LogicIOConfig;
import com.dogpound.littlebigredstone.logic.ComparisonMode;
import com.dogpound.littlebigredstone.net.LBRNetwork;
import com.dogpound.littlebigredstone.net.PacketEdit;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * The microchip editor: a palette of logic pieces on the left, the circuit board on the right.
 * Behaviour follows Little Big Redstone's MicrochipScreen (Swedz, MIT); drawn fresh for 1.12.
 * The board is 480x256 board units (30x16 pieces, like the original); the view zooms (scroll on empty space) and
 * pans (middle-drag, or left-drag on empty space) like the original's MicrochipViewPosition. Below the palette, a
 * thermometer shows how full / complex the circuit is (the original's MicrochipThermostatWidget).
 */
public class GuiMicrochip extends GuiScreen {
    private static final int PAL_W = 84, PAD = 8, HEADER = 18, VIEW_W = 360, VIEW_H = 192;
    private static final float ZOOM_MIN = VIEW_W / (float) PacketEdit.GRID_W, ZOOM_MAX = 2F, ZOOM_STEP = 0.25F;
    private static final int C_BG = 0xF0101114, C_PANEL = 0xFF1C1D22, C_EDGE = 0xFF3E414C, C_GRID = 0xFF16171B,
            C_DOT = 0xFF26272E, C_PIECE = 0xFF2A2C34, C_PIECE_HI = 0xFF3A3D48, C_TEXT = 0xFFE6E8EE, C_DIM = 0xFF8A8D99,
            C_WIRE_OFF = 0xFF5A1410, C_WIRE_ON = 0xFFFF3C28, C_PORT = 0xFF9A9DA8, C_BAD = 0xFFB03030;
    /** thermometer scale, as in the original: a full board of pieces, or 1000 wires */
    static final int MAX_OBJECTS = (PacketEdit.GRID_W / 16) * (PacketEdit.GRID_H / 16), LOTS_OF_WIRES = 1000;

    /** view per chip for this game session (the original keeps it per player on the server) */
    private static final java.util.Map<BlockPos, double[]> VIEWS = new java.util.HashMap<>();

    private final BlockPos pos;
    private int left, top, gridX, gridY;
    private double vx, vy;
    private float zoom = ZOOM_MIN;
    private LogicType selected;
    private int dragSlot = -1, dragOffX, dragOffY;
    private boolean dragMoved, panning;
    private int panX, panY;
    private int wireFromSlot = -1, wireFromPort;
    private int lastMx, lastMy, focusSlot = -1;

    private final StickyNoteBoardLayer notes;

    public GuiMicrochip(BlockPos pos) {
        this.pos = pos;
        this.notes = new StickyNoteBoardLayer(pos);
        double[] v = VIEWS.get(pos);
        if (v != null) { vx = v[0]; vy = v[1]; zoom = (float) v[2]; }
    }

    private TileMicrochip tile() {
        TileEntity te = Minecraft.getMinecraft().world.getTileEntity(pos);
        return te instanceof TileMicrochip ? (TileMicrochip) te : null;
    }

    @Override public boolean doesGuiPauseGame() { return false; }

    @Override
    public void onGuiClosed() { VIEWS.put(pos, new double[]{vx, vy, zoom}); }

    private int fullW() { return PAL_W + VIEW_W + PAD * 3; }
    private int fullH() { return VIEW_H + PAD * 2 + HEADER; }

    @Override
    public void initGui() {
        left = (width - fullW()) / 2;
        top = (height - fullH()) / 2;
        gridX = left + PAD * 2 + PAL_W;
        gridY = top + HEADER + PAD;
        clampView();
    }

    // ---------------------------------------------------------------- view (zoom / pan)
    private void clampView() {
        zoom = Math.max(ZOOM_MIN, Math.min(ZOOM_MAX, zoom));
        vx = Math.max(0, Math.min(PacketEdit.GRID_W - VIEW_W / zoom, vx));
        vy = Math.max(0, Math.min(PacketEdit.GRID_H - VIEW_H / zoom, vy));
    }

    /** screen -> board units */
    private int bx(int mx) { return (int) Math.floor((mx - gridX) / zoom + vx); }
    private int by(int my) { return (int) Math.floor((my - gridY) / zoom + vy); }

    /** mouse over the board view */
    private boolean inGrid(int mx, int my) {
        return mx >= gridX && my >= gridY && mx < gridX + VIEW_W && my < gridY + VIEW_H;
    }

    private void zoomAt(int mx, int my, float amount) {
        float nz = Math.max(ZOOM_MIN, Math.min(ZOOM_MAX, Math.round((zoom + amount) * 100) / 100F));
        if (nz == zoom) return;
        double bmx = (mx - gridX) / zoom + vx, bmy = (my - gridY) / zoom + vy;     // keep the point under the mouse still
        zoom = nz;
        vx = bmx - (mx - gridX) / zoom;
        vy = bmy - (my - gridY) / zoom;
        clampView();
    }

    // ---------------------------------------------------------------- drawing
    @Override
    public void drawScreen(int mx, int my, float pt) {
        TileMicrochip tile = tile();
        if (tile == null) { mc.displayGuiScreen(null); return; }
        Microchip chip = tile.microchip();
        lastMx = mx; lastMy = my;
        int bmx = bx(mx), bmy = by(my);
        boolean onBoard = inGrid(mx, my);
        drawDefaultBackground();
        int w = fullW(), h = fullH();
        drawRect(left - 1, top - 1, left + w + 1, top + h + 1, C_EDGE);
        drawRect(left, top, left + w, top + h, C_BG);
        fontRenderer.drawString("Microchip", left + PAD, top + 6, C_TEXT);
        boolean helpHover = mx >= left + w - 16 && mx < left + w - 2 && my >= top + 3 && my < top + 15;
        fontRenderer.drawString("[?]", left + w - 16, top + 6, helpHover ? 0xFFFF6A50 : C_DIM);   // opens the guide
        String zoomText = Math.round(zoom / ZOOM_MIN * 100) + "%";
        fontRenderer.drawString(zoomText, left + w - 22 - fontRenderer.getStringWidth(zoomText), top + 6, C_DIM);
        String hint = "right-click a piece = settings | drag it off the board = take back | output dot -> input dot = wire | scroll = zoom, drag empty = pan";
        int room = w - 66 - 30 - fontRenderer.getStringWidth(zoomText);
        String shown = "";                                            // whole tips only, never cut mid-word
        for (String part : hint.split(" \\| ")) {
            String next = shown.isEmpty() ? part : shown + " | " + part;
            if (fontRenderer.getStringWidth(next) > room) break;
            shown = next;
        }
        fontRenderer.drawString(shown, left + 66, top + 6, C_DIM);

        drawPalette(mx, my);
        drawThermometer(chip, tile);
        drawRect(gridX - 1, gridY - 1, gridX + VIEW_W + 1, gridY + VIEW_H + 1, C_EDGE);

        // ---- the board, in board units, zoomed + panned and clipped to the view
        ScaledClip.begin(mc, gridX, gridY, VIEW_W, VIEW_H);
        GlStateManager.pushMatrix();
        GlStateManager.translate(gridX, gridY, 0);
        GlStateManager.scale(zoom, zoom, 1F);
        GlStateManager.translate(-vx, -vy, 0);
        drawRect(0, 0, PacketEdit.GRID_W, PacketEdit.GRID_H, C_GRID);
        for (int x = 8; x < PacketEdit.GRID_W; x += 8)
            for (int y = 8; y < PacketEdit.GRID_H; y += 8) drawRect(x, y, x + 1, y + 1, C_DOT);
        drawWires(chip, bmx, bmy);
        for (LogicEntry e : chip.components()) drawPiece(e, e.slot == dragSlot && dragMoved ? snap(bmx - dragOffX) : e.x,
                e.slot == dragSlot && dragMoved ? snap(bmy - dragOffY) : e.y, onBoard ? bmx : -9999, bmy);
        if (com.dogpound.littlebigredstone.logic.debug.LogicDebugger.isDebug(chip.components())) {   // the original's debug view
            for (LogicEntry e : chip.components()) {
                fontRenderer.drawStringWithShadow("#" + e.slot, e.x, e.y - 9, 0xFFE070);
                List<Integer> idx = com.dogpound.littlebigredstone.logic.debug.LogicDebugger.traversalIndexes(chip.components(), e.slot);
                StringBuilder sb = new StringBuilder();
                for (Integer n : idx) sb.append(sb.length() > 0 ? "," : "").append(n);
                fontRenderer.drawStringWithShadow(sb.toString(), e.x, e.y + e.component.size().heightPixels() + 1, 0x9ADFFF);
            }
        }
        if (selected != null && onBoard && dragSlot < 0 && !panning) {        // ghost of the piece about to be placed
            int x = snap(bmx - 8), y = snap(bmy - 8);
            com.dogpound.littlebigredstone.chip.LogicGridSize sz = selected.defaultConfig().size();
            boolean ok = PacketEdit.fits(chip, x, y, sz, -1);
            drawRect(x, y, x + sz.widthPixels(), y + sz.heightPixels(), ok ? 0x60FFFFFF : 0x60FF3030);
        }
        notes.drawBoard(chip, bmx, bmy, onBoard);
        GlStateManager.popMatrix();
        ScaledClip.end();

        notes.drawSlot(palX(0), noteSlotY(), mx, my);
        super.drawScreen(mx, my, pt);
        drawHoverTooltip(chip, tile, mx, my);
        notes.drawTooltip(chip, palX(0), noteSlotY(), mx, my, bmx, bmy, onBoard);
    }

    private void drawPalette(int mx, int my) {
        int x = left + PAD, y = top + HEADER + PAD;
        drawRect(x - 1, y - 1, x + PAL_W + 1, y + VIEW_H + 1, C_EDGE);
        drawRect(x, y, x + PAL_W, y + VIEW_H, C_PANEL);
        int i = 0;
        for (ItemLogic item : LBRItems.LOGIC.values()) {           // item grid like the original's slots
            int ex = palX(i), ey = palY(i);
            boolean sel = item.type == selected, hover = mx >= ex && mx < ex + 18 && my >= ey && my < ey + 18;
            drawRect(ex, ey, ex + 18, ey + 18, sel ? 0xFF8A2018 : hover ? C_PIECE_HI : C_PIECE);
            renderItem(new ItemStack(item), ex + 1, ey + 1);
            String n = countShort(item);
            GlStateManager.pushMatrix();
            GlStateManager.translate(0, 0, 300);
            fontRenderer.drawStringWithShadow(n, ex + 18 - fontRenderer.getStringWidth(n), ey + 10, 0xFFFFFF);
            GlStateManager.popMatrix();
            i++;
        }
        int by = y + VIEW_H - 20;
        renderItem(new ItemStack(LBRItems.REDSTONE_BIT), x + 5, by + 1);
        fontRenderer.drawString("Bits " + countText(LBRItems.REDSTONE_BIT), x + 23, by + 5, C_TEXT);
    }

    // ---- thermometer (our own drawing of the original's MicrochipThermostatWidget)
    private int thermoX() { return left + PAD + 6; }
    private int thermoY() { return noteSlotY() + 24; }
    private static final int THERMO_H = 34;

    /** 0..1: average of how full the board is with pieces + notes and how many of 1000 wires are used */
    static float complexity(int objects, int wires) {
        float v = (objects / (float) MAX_OBJECTS + wires / (float) LOTS_OF_WIRES) / 2F;
        return Math.max(0F, Math.min(1F, v));
    }

    private float complexity(Microchip chip) { return complexity(chip.components().size() + chip.notes().size(), chip.wires().size()); }

    private void drawThermometer(Microchip chip, TileMicrochip tile) {
        int x = thermoX(), y = thermoY();
        float full = complexity(chip);
        int col = 0xFF000000 | chipColor(tile);
        drawRect(x - 1, y - 1, x + 7, y + THERMO_H + 1, C_EDGE);                 // tube
        drawRect(x, y, x + 6, y + THERMO_H, C_GRID);
        drawRect(x - 3, y + THERMO_H - 1, x + 9, y + THERMO_H + 11, C_EDGE);      // bulb
        drawRect(x - 2, y + THERMO_H, x + 8, y + THERMO_H + 10, col);
        int bar = Math.round((THERMO_H - 2) * full);
        drawRect(x + 1, y + THERMO_H - bar, x + 5, y + THERMO_H, col);
        for (int t = 1; t < 4; t++) drawRect(x + 6, y + t * THERMO_H / 4, x + 9, y + t * THERMO_H / 4 + 1, C_DIM);   // ticks
        fontRenderer.drawString("Complexity", x + 14, y + 8, C_DIM);
        fontRenderer.drawString(Math.round(full * 100) + "%", x + 14, y + 20, C_TEXT);
    }

    private int chipColor(TileMicrochip tile) {
        net.minecraft.block.state.IBlockState st = mc.world.getBlockState(pos);
        if (st.getPropertyKeys().contains(com.dogpound.littlebigredstone.block.BlockMicrochip.COLOR))
            return st.getValue(com.dogpound.littlebigredstone.block.BlockMicrochip.COLOR).getColorValue();
        return 0xB02418;
    }

    private boolean overThermometer(int mx, int my) {
        return mx >= thermoX() - 3 && mx < thermoX() + 70 && my >= thermoY() && my < thermoY() + THERMO_H + 11;
    }

    private List<String> thermometerTooltip(Microchip chip) {
        float full = complexity(chip);
        String level = full >= 0.9F ? "§cVery high" : full >= 0.6F ? "§6High" : full >= 0.3F ? "§eModerate" : "§aLow";
        List<String> lines = new ArrayList<>();
        lines.add("Circuit complexity");
        lines.add("§7Complexity: " + level + " §7(" + Math.round(full * 100) + "%)");
        lines.add("§7Logic: " + chip.components().size() + " / " + MAX_OBJECTS);
        lines.add("§7Wires: " + chip.wires().size());
        lines.add("§7Sticky notes: " + chip.notes().size());
        return lines;
    }

    private void renderItem(ItemStack s, int x, int y) {
        RenderHelper.enableGUIStandardItemLighting();
        itemRender.renderItemAndEffectIntoGUI(s, x, y);
        RenderHelper.disableStandardItemLighting();
        GlStateManager.disableDepth();
    }

    private int noteSlotY() { return palY((LBRItems.LOGIC.size() + 3) / 4 * 4); }

    private int palX(int i) { return left + PAD + 4 + (i % 4) * 19; }
    private int palY(int i) { return top + HEADER + PAD + 4 + (i / 4) * 19; }

    private String countShort(Item item) {
        if (mc.player.capabilities.isCreativeMode) return "";
        int n = com.dogpound.littlebigredstone.item.ProgramInstaller.count(mc.player, item);
        return n > 99 ? "99+" : String.valueOf(n);
    }

    private String countText(Item item) {
        if (mc.player.capabilities.isCreativeMode) return "creative";
        return "x" + com.dogpound.littlebigredstone.item.ProgramInstaller.count(mc.player, item);
    }

    static String shortName(LogicType t) {
        if (t == LogicTypes.IO) return "IO";
        return t.id.replace("_gate", "").toUpperCase(java.util.Locale.ROOT);
    }

    /** x/y, mx/my in board units */
    private void drawPiece(LogicEntry e, int px, int py, int mx, int my) {
        LogicComponent c = e.component;
        int w = c.size().widthPixels(), h = c.size().heightPixels();
        boolean hover = mx >= px && mx < px + w && my >= py && my < py + h;
        if (e.slot == focusSlot) drawRect(px - 2, py - 2, px + w + 2, py + h + 2, 0xFFFFFFFF);
        int edge = !c.isConfigValid() ? C_BAD : c.color() >= 0 ? 0xFF000000 | net.minecraft.item.EnumDyeColor.byMetadata(c.color()).getColorValue() : 0xFFB8BBC6;
        String shape = ROUND.contains(c.type().id) ? "circle" : "square";     // like the original: world pieces are round
        tile("background_" + shape, px, py, w, h, hover ? C_PIECE_HI : C_PIECE);
        tile("border_" + shape, px, py, w, h, edge);
        // icon like the original: white glyph on the tile (lit when the first output is on), warning when misconfigured
        int ix = px + (w - 16) / 2, iy = py + (h - 16) / 2;
        icon(c.isConfigValid() ? c.iconName() : "misconfigured", ix, iy, output0(c) > 0 ? 0xFFFF7A60 : 0xFFFFFFFF);
        if (c instanceof LogicIO) {                                  // which side, small in the corner
            GlStateManager.pushMatrix();
            GlStateManager.translate(px + w - 5, py + h - 5, 0);
            GlStateManager.scale(0.5F, 0.5F, 1F);
            String side = ((LogicIO) c).ioConfig().direction.getName().substring(0, 1).toUpperCase(java.util.Locale.ROOT);
            fontRenderer.drawString(side, 0, 0, C_DIM);
            GlStateManager.popMatrix();
        }
        for (int i = 0; i < c.inputPorts(); i++) port(px - 3, portY(py, h, i, c.inputPorts()), e.slot == wireFromSlot ? C_DIM : C_PORT);
        for (int i = 0; i < c.outputPorts(); i++)
            port(px + w - 1, portY(py, h, i, c.outputPorts()), e.slot == wireFromSlot && i == wireFromPort ? 0xFFFFFFFF : c.output(i) > 0 ? C_WIRE_ON : C_PORT);
    }

    private final java.util.Map<String, net.minecraft.util.ResourceLocation> icons = new java.util.HashMap<>();

    private static final java.util.Set<String> ROUND = new java.util.HashSet<>(java.util.Arrays.asList("io", "reader", "tag", "battery"));

    /** a 16x16 shape texture stretched over the piece, tinted */
    private void tile(String name, int x, int y, int w, int h, int argb) {
        net.minecraft.util.ResourceLocation rl = icons.computeIfAbsent(name,
                n -> new net.minecraft.util.ResourceLocation(com.dogpound.littlebigredstone.Tags.MOD_ID, "textures/logic/" + n + ".png"));
        mc.getTextureManager().bindTexture(rl);
        GlStateManager.enableBlend();
        GlStateManager.color((argb >> 16 & 255) / 255F, (argb >> 8 & 255) / 255F, (argb & 255) / 255F, (argb >>> 24) / 255F);
        drawScaledCustomSizeModalRect(x, y, 0, 0, 16, 16, w, h, 16, 16);
        GlStateManager.color(1F, 1F, 1F, 1F);
    }

    private void icon(String name, int x, int y, int argb) {
        net.minecraft.util.ResourceLocation rl = icons.computeIfAbsent(name,
                n -> new net.minecraft.util.ResourceLocation(com.dogpound.littlebigredstone.Tags.MOD_ID, "textures/logic/" + n + ".png"));
        mc.getTextureManager().bindTexture(rl);
        GlStateManager.enableBlend();
        GlStateManager.color((argb >> 16 & 255) / 255F, (argb >> 8 & 255) / 255F, (argb & 255) / 255F, 1F);
        drawModalRectWithCustomSizedTexture(x, y, 0, 0, 16, 16, 16, 16);
        GlStateManager.color(1F, 1F, 1F, 1F);
    }

    private static int output0(LogicComponent c) { return c.outputPorts() > 0 ? c.output(0) : 0; }

    private void port(int x, int cy, int color) { drawRect(x, cy - 2, x + 4, cy + 2, color); }

    static int portY(int py, int h, int i, int n) { return py + (int) ((i + 0.5f) * h / n); }

    static String label(LogicComponent c) {
        if (c instanceof LogicIO) {
            LogicIOConfig io = ((LogicIO) c).ioConfig();
            return (io.input ? "I" : "O") + Character.toUpperCase(io.direction.getName().charAt(0));
        }
        if (c instanceof LogicGate) {
            switch (((LogicGate) c).kind()) {
                case AND: return "&"; case OR: return ">1"; case XOR: return "=1"; case NAND: return "!&";
                case NOR: return "!1"; default: return "!";
            }
        }
        return String.valueOf(c.type().symbol);
    }

    /** board units; wires run port -> port in right-angled steps, like the original's routed wires */
    private void drawWires(Microchip chip, int mx, int my) {
        GlStateManager.disableTexture2D();
        GlStateManager.enableBlend();
        GL11.glLineWidth(Math.max(1F, 2F * zoom / ZOOM_MIN * 0.75F));
        Tessellator t = Tessellator.getInstance();
        BufferBuilder b = t.getBuffer();
        b.begin(GL11.GL_LINES, DefaultVertexFormats.POSITION_COLOR);
        for (Wire w : chip.wires()) {
            LogicEntry from = chip.components().get(w.outSlot), to = chip.components().get(w.inSlot);
            if (from == null || to == null) continue;
            int x1 = from.x + from.component.size().widthPixels() + 2, y1 = portY(from.y, from.component.size().heightPixels(), w.outIndex, Math.max(1, from.component.outputPorts()));
            int x2 = to.x - 2, y2 = portY(to.y, to.component.size().heightPixels(), w.inIndex, Math.max(1, to.component.inputPorts()));
            int col = from.component.output(w.outIndex) > 0 ? C_WIRE_ON : C_WIRE_OFF;
            elbow(b, x1, y1, x2, y2, col);
        }
        if (wireFromSlot >= 0) {
            LogicEntry from = chip.components().get(wireFromSlot);
            if (from != null)
                line(b, from.x + from.component.size().widthPixels() + 2,
                        portY(from.y, from.component.size().heightPixels(), wireFromPort, Math.max(1, from.component.outputPorts())), mx, my, 0xFFFFFFFF);
        }
        t.draw();
        GlStateManager.enableTexture2D();
    }

    /** right, down/up, right; a wire going backwards loops out 4 units past both ports */
    private static void elbow(BufferBuilder b, int x1, int y1, int x2, int y2, int col) {
        if (y1 == y2 && x2 >= x1) { line(b, x1, y1, x2, y2, col); return; }
        if (x2 - x1 >= 8) {
            int mid = x1 + (x2 - x1) / 2;
            line(b, x1, y1, mid, y1, col); line(b, mid, y1, mid, y2, col); line(b, mid, y2, x2, y2, col);
            return;
        }
        int a = x1 + 4, c = x2 - 4, midY = y1 + (y2 - y1) / 2;
        if (y1 == y2) midY = y1 + 10;
        line(b, x1, y1, a, y1, col); line(b, a, y1, a, midY, col); line(b, a, midY, c, midY, col);
        line(b, c, midY, c, y2, col); line(b, c, y2, x2, y2, col);
    }

    private static void line(BufferBuilder b, int x1, int y1, int x2, int y2, int argb) {
        float r = (argb >> 16 & 255) / 255f, g = (argb >> 8 & 255) / 255f, bl = (argb & 255) / 255f;
        b.pos(x1, y1, 0).color(r, g, bl, 1f).endVertex();
        b.pos(x2, y2, 0).color(r, g, bl, 1f).endVertex();
    }

    private void drawHoverTooltip(Microchip chip, TileMicrochip tile, int mx, int my) {
        if (overThermometer(mx, my)) { drawHoveringText(thermometerTooltip(chip), mx, my); return; }
        LogicEntry e = inGrid(mx, my) ? pieceAt(chip, bx(mx), by(my)) : null;
        if (e != null) {
            List<String> lines = new ArrayList<>();
            LogicComponent c = e.component;
            lines.add(c.type().englishName);
            if (c instanceof LogicIO) {
                LogicIOConfig io = ((LogicIO) c).ioConfig();
                lines.add("§7" + (io.input ? "Input" : "Output") + " - " + io.direction.getName() + " side");
                lines.add("§7" + (io.input ? "Passes power " + io.comparison.symbol + " " + io.signalStrength : io.signalStrength == 0 ? "Sends the input's strength" : "Sends strength " + io.signalStrength));
                lines.add("§7" + (io.strongPower ? "Strong" : "Weak") + " power");
                lines.add("§8Click to select, then S: side  I: in/out  +/-: strength");
                lines.add("§8P: strong/weak  M: compare mode");
            } else if (c.config() instanceof GateConfig && c.inputPorts() > 1) {
                lines.add("§7Inputs: " + c.inputPorts());
                lines.add("§8+/- or scroll: number of inputs");
            }
            if (!c.isConfigValid()) lines.add("§cAn input and an output can't share a side");
            if (c.color() >= 0) lines.add("§7Colour: " + net.minecraft.item.EnumDyeColor.byMetadata(c.color()).getName().replace('_', ' '));
            lines.add("§8D: dye it with the dye in your main hand (water bucket / snowball: wash)");
            lines.add("§8Right-click: settings   Drag off the board: take back");
            drawHoveringText(lines, mx, my);
            return;
        }
        int i = 0;
        for (ItemLogic item : LBRItems.LOGIC.values()) {
            int ex = palX(i), ey = palY(i);
            if (mx >= ex && mx < ex + 18 && my >= ey && my < ey + 18) {
                List<String> tip = getItemToolTip(new ItemStack(item));
                tip.add("§8" + countText(item));
                drawHoveringText(tip, mx, my);
                return;
            }
            i++;
        }
    }

    // ---------------------------------------------------------------- input (piece / port lookups in board units)
    private static int snap(int v) { return Math.max(0, Math.round(v / 8f) * 8); }

    private LogicEntry pieceAt(Microchip chip, int bmx, int bmy) {
        for (LogicEntry e : chip.components()) {
            if (bmx >= e.x && bmx < e.x + e.component.size().widthPixels() && bmy >= e.y && bmy < e.y + e.component.size().heightPixels()) return e;
        }
        return null;
    }

    /** {slot, port, isInput(1/0)} for the port under the mouse, or null */
    private int[] portAt(Microchip chip, int bmx, int bmy) {
        int tol = (int) Math.ceil(3 / Math.min(1F, zoom));
        for (LogicEntry e : chip.components()) {
            LogicComponent c = e.component;
            int px = e.x, py = e.y, w = c.size().widthPixels(), h = c.size().heightPixels();
            for (int i = 0; i < c.inputPorts(); i++) {
                int cy = portY(py, h, i, c.inputPorts());
                if (bmx >= px - 2 - tol && bmx <= px + 1 && Math.abs(bmy - cy) <= tol) return new int[]{e.slot, i, 1};
            }
            for (int i = 0; i < c.outputPorts(); i++) {
                int cy = portY(py, h, i, c.outputPorts());
                if (bmx >= px + w - 2 && bmx <= px + w + 1 + tol && Math.abs(bmy - cy) <= tol) return new int[]{e.slot, i, 0};
            }
        }
        return null;
    }

    private void send(PacketEdit p) { LBRNetwork.CHANNEL.sendToServer(p); }

    @Override
    protected void mouseClicked(int mx, int my, int button) throws IOException {
        super.mouseClicked(mx, my, button);
        TileMicrochip tile = tile();
        if (tile == null) return;
        Microchip chip = tile.microchip();
        if (button == 0 && mx >= left + fullW() - 16 && mx < left + fullW() - 2 && my >= top + 3 && my < top + 15) {
            com.dogpound.littlebigredstone.guide.GuiGuide.open("microchip_editor");
            return;
        }
        boolean onBoard = inGrid(mx, my);
        int bmx = bx(mx), bmy = by(my);
        if (button == 2 && onBoard) { panning = true; panX = mx; panY = my; return; }     // middle-drag = pan
        if (notes.mouseClicked(chip, palX(0), noteSlotY(), mx, my, bmx, bmy, onBoard, button)) { selected = null; wireFromSlot = -1; return; }

        // palette
        int i = 0;
        for (ItemLogic item : LBRItems.LOGIC.values()) {
            int ex = palX(i), ey = palY(i);
            if (mx >= ex && mx < ex + 18 && my >= ey && my < ey + 18) {
                selected = selected == item.type ? null : item.type;
                notes.disarm();
                wireFromSlot = -1;
                return;
            }
            i++;
        }
        if (!onBoard) { wireFromSlot = -1; return; }
        LogicEntry e = pieceAt(chip, bmx, bmy);
        int[] port = portAt(chip, bmx, bmy);
        if (button == 1 && e == null && port == null) {   // right-click empty space: deselect
            selected = null; wireFromSlot = -1; focusSlot = -1;
            return;
        }
        if (e == null) focusSlot = -1;

        if (button == 1) {                                   // right-click: unwire / settings
            if (port != null && port[2] == 1) {
                for (Wire w : chip.wires().getByInputSlot(port[0])) if (w.inIndex == port[1]) send(PacketEdit.wire(PacketEdit.Op.WIRE_REMOVE, pos, w));
                return;
            }
            if (port != null) {
                for (Wire w : chip.wires().getByOutputSlot(port[0])) if (w.outIndex == port[1]) send(PacketEdit.wire(PacketEdit.Op.WIRE_REMOVE, pos, w));
                return;
            }
            mc.displayGuiScreen(new GuiLogicConfig(this, pos, e.slot));   // like the original: right-click = settings
            wireFromSlot = -1;
            return;
        }
        if (button != 0) return;

        if (port != null) {                                  // wiring
            if (port[2] == 0) { wireFromSlot = port[0]; wireFromPort = port[1]; }
            else if (wireFromSlot >= 0) {
                send(PacketEdit.wire(PacketEdit.Op.WIRE_ADD, pos, new Wire(wireFromSlot, wireFromPort, port[0], port[1])));
                wireFromSlot = -1;
            }
            return;
        }
        if (e != null) {
            dragSlot = e.slot; dragOffX = bmx - e.x; dragOffY = bmy - e.y; dragMoved = false;
            wireFromSlot = -1;
            return;
        }
        if (wireFromSlot >= 0) { wireFromSlot = -1; return; }
        if (selected != null) send(PacketEdit.place(pos, selected, snap(bmx - 8), snap(bmy - 8)));
        else { panning = true; panX = mx; panY = my; }      // left-drag on empty space = pan, like the original
    }

    @Override
    protected void mouseClickMove(int mx, int my, int button, long time) {
        if (panning) {
            vx -= (mx - panX) / zoom;
            vy -= (my - panY) / zoom;
            panX = mx; panY = my;
            clampView();
            return;
        }
        if (dragSlot >= 0) dragMoved = true;
    }

    @Override
    protected void mouseReleased(int mx, int my, int state) {
        super.mouseReleased(mx, my, state);
        if (panning) { panning = false; return; }
        int bmx = bx(mx), bmy = by(my);
        if (dragSlot >= 0 && dragMoved && inGrid(mx, my))
            send(PacketEdit.move(pos, dragSlot, snap(bmx - dragOffX), snap(bmy - dragOffY)));
        else if (dragSlot >= 0 && dragMoved)                                   // dropped off the board: back to the inventory
            send(PacketEdit.slotOp(PacketEdit.Op.TAKE, pos, dragSlot));
        else if (dragSlot >= 0 && !dragMoved) focusSlot = dragSlot;   // plain click = select (keys then edit it)
        dragSlot = -1;
        dragMoved = false;
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel == 0) return;
        TileMicrochip tile = tile();
        if (tile == null) return;
        int mx = Mouse.getEventX() * width / mc.displayWidth, my = height - Mouse.getEventY() * height / mc.displayHeight - 1;
        if (!inGrid(mx, my)) return;
        LogicEntry e = pieceAt(tile.microchip(), bx(mx), by(my));
        if (e != null && !isCtrlKeyDown()) edit(e, wheel > 0 ? '+' : '-');      // over a piece: its +/- setting
        else zoomAt(mx, my, wheel > 0 ? ZOOM_STEP : -ZOOM_STEP);               // empty space (or Ctrl): zoom
    }

    /** one settings change on a placed piece (hover hotkeys, scroll, click) */
    private void edit(LogicEntry e, char key) {
        LogicConfig cfg = e.component.config();
        int dir = key == '-' ? -1 : 1;
        if (cfg instanceof GateConfig && cfg.inputPortsAllowed().max > 1 && (key == '+' || key == '-' || key == '=')) {
            GateConfig g = (GateConfig) cfg;
            int n = Math.max(2, Math.min(10, g.inputs() + dir));
            if (n != g.inputs()) send(PacketEdit.config(pos, e.slot, g.withInputs(n)));
        } else if (cfg instanceof LogicIOConfig) {
            LogicIOConfig c = (LogicIOConfig) cfg;
            LogicIOConfig n = null;
            switch (key) {
                case 's': n = new LogicIOConfig(c.input, EnumFacing.byIndex((c.direction.getIndex() + 1) % 6), c.signalStrength, c.comparison, c.strongPower); break;
                case 'i': n = new LogicIOConfig(!c.input, c.direction, c.input ? 0 : 1, c.comparison, c.strongPower); break;
                case 'p': n = new LogicIOConfig(c.input, c.direction, c.signalStrength, c.comparison, !c.strongPower); break;
                case 'm': n = new LogicIOConfig(c.input, c.direction, c.signalStrength,
                        ComparisonMode.values()[(c.comparison.ordinal() + 1) % ComparisonMode.values().length], c.strongPower); break;
                case '+': case '=': case '-':
                    n = new LogicIOConfig(c.input, c.direction, Math.max(0, Math.min(15, c.signalStrength + dir)), c.comparison, c.strongPower); break;
                default: break;
            }
            if (n != null) send(PacketEdit.config(pos, e.slot, n));
        }
    }

    @Override
    protected void keyTyped(char c, int key) throws IOException {
        if (key == Keyboard.KEY_ESCAPE && notes.isArmed()) { notes.disarm(); return; }
        if (key == Keyboard.KEY_ESCAPE && (selected != null || wireFromSlot >= 0)) { selected = null; wireFromSlot = -1; return; }
        TileMicrochip tile = tile();
        LogicEntry hovered = tile == null || !inGrid(lastMx, lastMy) ? null : pieceAt(tile.microchip(), bx(lastMx), by(lastMy));
        if (hovered == null && tile != null && focusSlot >= 0) hovered = tile.microchip().components().get(focusSlot);
        char k = Character.toLowerCase(c);
        if (hovered != null && "sipm+=-".indexOf(k) >= 0) { edit(hovered, k); return; }
        if (hovered == null && (k == '+' || k == '=' || k == '-')) {          // no piece: +/- zoom on the view centre
            zoomAt(gridX + VIEW_W / 2, gridY + VIEW_H / 2, k == '-' ? -ZOOM_STEP : ZOOM_STEP);
            return;
        }
        if (key == Keyboard.KEY_LEFT || key == Keyboard.KEY_RIGHT || key == Keyboard.KEY_UP || key == Keyboard.KEY_DOWN) {   // arrows pan
            double step = 32 / zoom;
            if (key == Keyboard.KEY_LEFT) vx -= step; else if (key == Keyboard.KEY_RIGHT) vx += step;
            else if (key == Keyboard.KEY_UP) vy -= step; else vy += step;
            clampView();
            return;
        }
        if (hovered != null && k == 'd') { send(PacketEdit.slotOp(PacketEdit.Op.DYE, pos, hovered.slot)); return; }   // dye in main hand
        if (mc.gameSettings.keyBindInventory.isActiveAndMatches(key)) { mc.displayGuiScreen(null); return; }
        super.keyTyped(c, key);
    }
}
