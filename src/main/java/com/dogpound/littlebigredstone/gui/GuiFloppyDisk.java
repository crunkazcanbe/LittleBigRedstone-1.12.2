package com.dogpound.littlebigredstone.gui;

import com.dogpound.littlebigredstone.LittleBigRedstoneMod;
import com.dogpound.littlebigredstone.Tags;
import com.dogpound.littlebigredstone.item.ItemFloppyDisk;
import com.dogpound.littlebigredstone.net.LBRNetwork;
import com.dogpound.littlebigredstone.net.PacketFloppy;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.JsonToNBT;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumHand;
import net.minecraft.util.text.TextComponentString;
import org.lwjgl.input.Keyboard;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Floppy disk program files, like the original's FloppyDiskScreen: type a name, Save writes the disk's circuit to
 * .minecraft/littlebigredstone/microchips/&lt;name&gt;.snbt (shareable text), Load puts a saved file onto the disk.
 * Names are letters, digits and _ (max 32). Matching file names are listed under the box; click one to fill it in.
 */
public class GuiFloppyDisk extends GuiScreen {
    private static final int W = 180, H = 150, C_BG = 0xF0101114, C_EDGE = 0xFF3E414C, C_TEXT = 0xFFE6E8EE, C_DIM = 0xFF8A8D99,
            C_HI = 0xFF3A3D48, SUGGEST = 4;
    private final EnumHand hand;
    private GuiTextField input;
    private GuiButton save, load;
    private List<String> files = Collections.emptyList();
    private int left, top;

    public GuiFloppyDisk(EnumHand hand) { this.hand = hand; }

    public static File folder() {
        return new File(new File(net.minecraft.client.Minecraft.getMinecraft().gameDir, Tags.MOD_ID), "microchips");
    }

    static File file(String name) { return new File(folder(), name + ".snbt"); }

    static List<String> existing() {
        File[] list = folder().listFiles((d, n) -> n.endsWith(".snbt"));
        List<String> out = new ArrayList<>();
        if (list != null) for (File f : list) out.add(f.getName().substring(0, f.getName().length() - 5));
        Collections.sort(out);
        return out;
    }

    private ItemStack disk() {
        ItemStack s = mc.player.getHeldItem(hand);
        return s.getItem() instanceof ItemFloppyDisk ? s : ItemStack.EMPTY;
    }

    @Override public boolean doesGuiPauseGame() { return false; }

    @Override
    public void initGui() {
        left = (width - W) / 2;
        top = (height - H) / 2;
        files = existing();
        Keyboard.enableRepeatEvents(true);
        String old = input == null ? (ItemFloppyDisk.name(disk()) == null ? "" : ItemFloppyDisk.name(disk())) : input.getText();
        input = new GuiTextField(0, fontRenderer, left + 8, top + 24, W - 16, 18);
        input.setMaxStringLength(ItemFloppyDisk.NAME_MAX);
        input.setValidator(s -> s != null && s.matches("[a-zA-Z0-9_]*"));
        input.setText(old);
        input.setFocused(true);
        buttonList.clear();
        save = addButton(new GuiButton(1, left + 8, top + H - 52, (W - 22) / 2, 20, "Save"));
        load = addButton(new GuiButton(2, left + 14 + (W - 22) / 2, top + H - 52, (W - 22) / 2, 20, "Load"));
        addButton(new GuiButton(3, left + 8, top + H - 28, W - 16, 20, "Close"));
        refresh();
    }

    private void refresh() {
        String n = input.getText();
        save.enabled = ItemFloppyDisk.program(disk()) != null && ItemFloppyDisk.validName(n);
        load.enabled = files.contains(n);
    }

    private List<String> suggestions() {
        String n = input.getText().toLowerCase(Locale.ROOT);
        List<String> out = new ArrayList<>();
        for (String f : files) if (f.toLowerCase(Locale.ROOT).startsWith(n) && !f.equals(input.getText()) && out.size() < SUGGEST) out.add(f);
        return out;
    }

    @Override public void onGuiClosed() { Keyboard.enableRepeatEvents(false); }

    @Override
    protected void actionPerformed(GuiButton b) {
        String name = input.getText();
        if (b.id == 1) doSave(name);
        else if (b.id == 2) doLoad(name);
        mc.displayGuiScreen(null);
    }

    private void say(String msg) { mc.player.sendMessage(new TextComponentString(msg)); }

    private void doSave(String name) {
        NBTTagCompound prog = ItemFloppyDisk.program(disk());
        if (prog == null || !ItemFloppyDisk.validName(name)) return;
        try {
            Files.createDirectories(folder().toPath());
            Files.write(file(name).toPath(), prog.toString().getBytes(StandardCharsets.UTF_8));
            LBRNetwork.CHANNEL.sendToServer(PacketFloppy.save(hand, name));
            say("§aSaved program " + name + " to littlebigredstone/microchips/" + name + ".snbt");
        } catch (IOException e) {
            LittleBigRedstoneMod.LOG.error("Failed to save microchip {} to file", name, e);
            say("§cCould not save the program file");
        }
    }

    private void doLoad(String name) {
        if (disk().isEmpty() || !ItemFloppyDisk.validName(name) || !file(name).isFile()) return;
        try {
            NBTTagCompound tag = JsonToNBT.getTagFromJson(new String(Files.readAllBytes(file(name).toPath()), StandardCharsets.UTF_8));
            LBRNetwork.CHANNEL.sendToServer(PacketFloppy.load(hand, name, tag));
        } catch (Exception e) {
            LittleBigRedstoneMod.LOG.error("Failed to read microchip {} from file", name, e);
            say("§cCould not read program file " + name);
        }
    }

    @Override
    protected void keyTyped(char c, int key) throws IOException {
        if (key == Keyboard.KEY_ESCAPE) { mc.displayGuiScreen(null); return; }
        if (key == Keyboard.KEY_TAB) { List<String> s = suggestions(); if (!s.isEmpty()) input.setText(s.get(0)); refresh(); return; }
        if (key == Keyboard.KEY_RETURN && load.enabled && ItemFloppyDisk.program(disk()) == null) { actionPerformed(load); return; }
        if (input.textboxKeyTyped(c, key)) refresh();
    }

    @Override
    protected void mouseClicked(int mx, int my, int button) throws IOException {
        super.mouseClicked(mx, my, button);
        input.mouseClicked(mx, my, button);
        List<String> s = suggestions();
        for (int i = 0; i < s.size(); i++) {
            int y = top + 44 + i * 11;
            if (mx >= left + 8 && mx < left + W - 8 && my >= y && my < y + 11) { input.setText(s.get(i)); refresh(); return; }
        }
    }

    @Override public void updateScreen() {
        input.updateCursorCounter();
        if (disk().isEmpty()) mc.displayGuiScreen(null);
    }

    @Override
    public void drawScreen(int mx, int my, float pt) {
        drawDefaultBackground();
        drawRect(left - 1, top - 1, left + W + 1, top + H + 1, C_EDGE);
        drawRect(left, top, left + W, top + H, C_BG);
        String title = disk().isEmpty() ? "Floppy Disk" : disk().getDisplayName();
        fontRenderer.drawString(title, left + (W - fontRenderer.getStringWidth(title)) / 2, top + 8, C_TEXT);
        input.drawTextBox();
        List<String> s = suggestions();
        for (int i = 0; i < s.size(); i++) {
            int y = top + 44 + i * 11;
            boolean hover = mx >= left + 8 && mx < left + W - 8 && my >= y && my < y + 11;
            if (hover) drawRect(left + 8, y, left + W - 8, y + 11, C_HI);
            fontRenderer.drawString(s.get(i), left + 11, y + 2, hover ? C_TEXT : C_DIM);
        }
        if (s.isEmpty()) {
            String hint = files.isEmpty() ? "No saved programs yet" : files.size() + " saved program" + (files.size() == 1 ? "" : "s") + " (Tab completes)";
            fontRenderer.drawString(hint, left + 10, top + 48, C_DIM);
        }
        super.drawScreen(mx, my, pt);
    }
}
