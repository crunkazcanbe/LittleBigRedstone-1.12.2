package com.dogpound.littlebigredstone.gui;

import com.dogpound.littlebigredstone.block.TileMicrochip;
import com.dogpound.littlebigredstone.chip.ConfigField;
import com.dogpound.littlebigredstone.chip.LogicConfig;
import com.dogpound.littlebigredstone.chip.LogicEntry;
import com.dogpound.littlebigredstone.net.LBRNetwork;
import com.dogpound.littlebigredstone.net.PacketEdit;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Settings of one placed logic piece (right-click it in the editor), like the original's LogicConfigScreen:
 * sliders for numbers (shift = step 1 with the arrow keys / wheel), cycle buttons for choices and on/off,
 * text boxes for names. Every change is sent straight away; Esc / Done goes back to the chip.
 */
public class GuiLogicConfig extends GuiScreen {
    private static final int ROW = 24, C_BG = 0xF0101114, C_EDGE = 0xFF3E414C, C_TEXT = 0xFFE6E8EE, C_DIM = 0xFF8A8D99,
            C_TRACK = 0xFF1C1D22, C_FILL = 0xFFB02418, C_KNOB = 0xFFE6E8EE;

    private final GuiMicrochip parent;          // null when editing the item in hand
    private final BlockPos pos;
    private final int slot;
    private final net.minecraft.util.EnumHand hand;
    private LogicConfig config;
    private List<ConfigField> fields = new ArrayList<>();
    private final List<GuiTextField> texts = new ArrayList<>();
    private int left, top, h, W = 220, ctrlX, dragging = -1;

    public GuiLogicConfig(GuiMicrochip parent, BlockPos pos, int slot) {
        this.parent = parent;
        this.pos = pos;
        this.slot = slot;
        this.hand = null;
    }

    /** settings of the logic item held in {@code hand} (the original's HeldItemLogicConfigReference) */
    public GuiLogicConfig(net.minecraft.util.EnumHand hand) {
        this.parent = null;
        this.pos = BlockPos.ORIGIN;
        this.slot = -1;
        this.hand = hand;
    }

    private net.minecraft.item.ItemStack held() {
        net.minecraft.item.ItemStack s = mc.player.getHeldItem(hand);
        return s.getItem() instanceof com.dogpound.littlebigredstone.item.ItemLogic ? s : net.minecraft.item.ItemStack.EMPTY;
    }

    /** the config being edited right now (chip piece or held item), null = gone */
    private LogicConfig current() {
        if (hand == null) { LogicEntry e = entry(); return e == null ? null : e.component.config(); }
        net.minecraft.item.ItemStack s = held();
        if (s.isEmpty()) return null;
        LogicConfig c = com.dogpound.littlebigredstone.item.ItemLogic.config(s);
        return c != null ? c : ((com.dogpound.littlebigredstone.item.ItemLogic) s.getItem()).type.defaultConfig();
    }

    private String title() {
        if (hand == null) { LogicEntry e = entry(); return e == null ? "" : e.component.type().englishName + " settings"; }
        net.minecraft.item.ItemStack s = held();
        return s.isEmpty() ? "" : s.getDisplayName() + " settings";
    }

    private void back() { mc.displayGuiScreen(parent); }

    private LogicEntry entry() {
        TileEntity te = mc.world.getTileEntity(pos);
        return te instanceof TileMicrochip ? ((TileMicrochip) te).microchip().components().get(slot) : null;
    }

    @Override public boolean doesGuiPauseGame() { return false; }

    @Override
    public void initGui() {
        LogicConfig now = current();
        if (now == null) { back(); return; }
        if (config == null) config = now;
        fields = config.fields();
        h = 40 + Math.max(1, fields.size()) * ROW + 28;
        int labelW = 0;
        for (ConfigField f : fields) labelW = Math.max(labelW, fontRenderer.getStringWidth(f.label));
        W = Math.max(220, 10 + labelW + 28 + 100 + 10);     // label | value number | control
        ctrlX = 10 + labelW + 28;
        left = (width - W) / 2;
        top = (height - h) / 2;
        buttonList.clear();
        texts.clear();
        Keyboard.enableRepeatEvents(true);
        for (int i = 0; i < fields.size(); i++) {
            ConfigField f = fields.get(i);
            int y = top + 30 + i * ROW;
            if (f.kind == ConfigField.Kind.CHOICE || f.kind == ConfigField.Kind.BOOL)
                buttonList.add(new GuiButton(i, left + ctrlX, y, 100, 20, valueText(f)));
            else if (f.kind == ConfigField.Kind.TEXT) {
                GuiTextField t = new GuiTextField(100 + i, fontRenderer, left + ctrlX, y + 1, 100, 18);
                t.setMaxStringLength(Math.max(1, f.max));
                t.setText((String) f.get.apply(config));
                texts.add(t);
            }
        }
        buttonList.add(new GuiButton(999, left + W / 2 - 40, top + h - 26, 80, 20, "Done"));
    }

    @Override
    public void onGuiClosed() { Keyboard.enableRepeatEvents(false); }

    private String valueText(ConfigField f) {
        Object v = f.get.apply(config);
        switch (f.kind) {
            case BOOL: return (Boolean) v ? "On" : "Off";
            case CHOICE: return f.choices.get(Math.max(0, Math.min(f.choices.size() - 1, (Integer) v)));
            default: return String.valueOf(v);
        }
    }

    private void apply(LogicConfig next) {
        if (next == null) return;
        config = next;
        LBRNetwork.CHANNEL.sendToServer(hand == null ? PacketEdit.config(pos, slot, next) : PacketEdit.heldConfig(mc.player, hand, next));
        for (GuiButton b : buttonList) if (b.id < fields.size()) b.displayString = valueText(fields.get(b.id));
    }

    @Override
    protected void actionPerformed(GuiButton b) {
        if (b.id == 999) { back(); return; }
        ConfigField f = fields.get(b.id);
        if (f.kind == ConfigField.Kind.BOOL) apply(f.set.apply(config, !(Boolean) f.get.apply(config)));
        else if (f.kind == ConfigField.Kind.CHOICE) {
            int n = f.choices.size(), v = (Integer) f.get.apply(config);
            apply(f.set.apply(config, (v + (isShiftKeyDown() ? n - 1 : 1)) % n));     // shift = backwards
        }
    }

    // ---- sliders ----
    private int sliderX() { return left + ctrlX; }
    private int sliderY(int i) { return top + 30 + i * ROW; }

    private void setFromMouse(int i, int mx) {
        ConfigField f = fields.get(i);
        float t = Math.max(0F, Math.min(1F, (mx - sliderX() - 3) / 94F));
        int v = f.min + Math.round(t * (f.max - f.min));
        if (v != (Integer) f.get.apply(config)) apply(f.set.apply(config, v));
    }

    private void step(int i, int d) {
        ConfigField f = fields.get(i);
        int v = Math.max(f.min, Math.min(f.max, (Integer) f.get.apply(config) + d));
        if (v != (Integer) f.get.apply(config)) apply(f.set.apply(config, v));
    }

    @Override
    protected void mouseClicked(int mx, int my, int button) throws IOException {
        super.mouseClicked(mx, my, button);
        for (GuiTextField t : texts) t.mouseClicked(mx, my, button);
        for (int i = 0; i < fields.size(); i++) {
            if (fields.get(i).kind != ConfigField.Kind.INT) continue;
            if (mx >= sliderX() && mx < sliderX() + 100 && my >= sliderY(i) && my < sliderY(i) + 20) {
                dragging = i;
                setFromMouse(i, mx);
            }
        }
    }

    @Override
    protected void mouseClickMove(int mx, int my, int button, long time) {
        if (dragging >= 0) setFromMouse(dragging, mx);
    }

    @Override
    protected void mouseReleased(int mx, int my, int state) {
        super.mouseReleased(mx, my, state);
        dragging = -1;
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel == 0) return;
        int mx = Mouse.getEventX() * width / mc.displayWidth, my = height - Mouse.getEventY() * height / mc.displayHeight - 1;
        for (int i = 0; i < fields.size(); i++)
            if (fields.get(i).kind == ConfigField.Kind.INT && my >= sliderY(i) && my < sliderY(i) + 20) step(i, wheel > 0 ? 1 : -1);
    }

    @Override
    protected void keyTyped(char c, int key) throws IOException {
        if (key == Keyboard.KEY_ESCAPE || (parent == null && mc.gameSettings.keyBindInventory.isActiveAndMatches(key) && !anyTextFocused())) { back(); return; }
        int ti = 0;
        for (int i = 0; i < fields.size(); i++) {
            if (fields.get(i).kind != ConfigField.Kind.TEXT) continue;
            GuiTextField t = texts.get(ti++);
            if (t.isFocused() && t.textboxKeyTyped(c, key)) { apply(fields.get(i).set.apply(config, t.getText())); return; }
        }
    }

    private boolean anyTextFocused() {
        for (GuiTextField t : texts) if (t.isFocused()) return true;
        return false;
    }

    @Override
    public void updateScreen() {
        for (GuiTextField t : texts) t.updateCursorCounter();
        if (current() == null) back();      // piece removed / item dropped meanwhile
    }

    @Override
    public void drawScreen(int mx, int my, float pt) {
        drawDefaultBackground();
        drawRect(left - 1, top - 1, left + W + 1, top + h + 1, C_EDGE);
        drawRect(left, top, left + W, top + h, C_BG);
        String title = title();
        fontRenderer.drawString(title, left + (W - fontRenderer.getStringWidth(title)) / 2, top + 10, C_TEXT);
        if (fields.isEmpty()) fontRenderer.drawString("Nothing to set", left + 10, top + 36, C_DIM);
        int ti = 0;
        for (int i = 0; i < fields.size(); i++) {
            ConfigField f = fields.get(i);
            int y = sliderY(i);
            fontRenderer.drawString(f.label, left + 10, y + 6, C_TEXT);
            if (f.kind == ConfigField.Kind.INT) {
                int v = (Integer) f.get.apply(config), x = sliderX();
                float t = f.max == f.min ? 0F : (v - f.min) / (float) (f.max - f.min);
                drawRect(x, y + 8, x + 100, y + 12, C_TRACK);
                drawRect(x, y + 8, x + 3 + (int) (t * 94), y + 12, C_FILL);
                drawRect(x + (int) (t * 94), y + 3, x + 6 + (int) (t * 94), y + 17, C_KNOB);
                String s = String.valueOf(v);
                fontRenderer.drawString(s, x - 6 - fontRenderer.getStringWidth(s), y + 6, C_DIM);
            } else if (f.kind == ConfigField.Kind.TEXT) texts.get(ti++).drawTextBox();
        }
        GlStateManager.color(1F, 1F, 1F, 1F);
        super.drawScreen(mx, my, pt);
    }
}
