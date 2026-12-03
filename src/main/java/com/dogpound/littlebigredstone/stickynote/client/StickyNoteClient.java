package com.dogpound.littlebigredstone.stickynote.client;

import com.dogpound.littlebigredstone.Tags;
import com.dogpound.littlebigredstone.stickynote.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.Entity;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.RayTraceResult;
import net.minecraftforge.client.event.ColorHandlerEvent;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderTooltipEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.common.util.Constants;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.client.registry.RenderingRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.network.FMLNetworkEvent;
import net.minecraftforge.fml.relauncher.Side;
import org.lwjgl.input.Keyboard;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Client side of sticky notes: models, renderer, item tint, the "Open Note Board" key (unbound by default, like the
 * original), the HUD (note board notes + the looked-at wall note, fading out 40 ticks after you look away) and the
 * note preview in item tooltips. StickyNoteViewContentsGuiOverlay / NoteBoardGuiOverlay / StickyNoteClientTooltip (Swedz, MIT).
 */
@Mod.EventBusSubscriber(modid = Tags.MOD_ID, value = Side.CLIENT)
public final class StickyNoteClient {
    public static final KeyBinding OPEN_NOTE_BOARD = new KeyBinding("key." + Tags.MOD_ID + ".open_note_board",
            KeyConflictContext.IN_GAME, Keyboard.KEY_NONE, "key.categories." + Tags.MOD_ID);
    private static boolean keyRegistered;

    @SubscribeEvent
    public static void models(ModelRegistryEvent e) {
        for (EnumDyeColor c : EnumDyeColor.values())
            ModelLoader.setCustomModelResourceLocation(StickyNoteRegistry.STICKY_NOTE, c.getMetadata(),
                    new ModelResourceLocation(Tags.MOD_ID + ":sticky_note_" + c.getName(), "inventory"));
        // "has_text" switches the item model to the one with text lines (client only: the getter is @SideOnly)
        StickyNoteRegistry.STICKY_NOTE.addPropertyOverride(new net.minecraft.util.ResourceLocation(Tags.MOD_ID, "has_text"),
                (stack, world, entity) -> ItemStickyNote.text(stack).isEmpty() ? 0F : 1F);
        RenderingRegistry.registerEntityRenderingHandler(EntityStickyNote.class, RenderStickyNote::new);
        if (!keyRegistered) { keyRegistered = true; ClientRegistry.registerKeyBinding(OPEN_NOTE_BOARD); }
    }

    /** layer1 of the item model = the text lines, in the text colour */
    @SubscribeEvent
    public static void itemColors(ColorHandlerEvent.Item e) {
        e.getItemColors().registerItemColorHandler((stack, tint) -> tint == 1 ? StickyNoteData.textRgb(ItemStickyNote.textColor(stack)) : -1,
                StickyNoteRegistry.STICKY_NOTE);
    }

    public static boolean ctrlDown() { return GuiScreen.isCtrlKeyDown(); }

    /** edit = straight to the editor (only for unsealed notes), else the read-only view */
    public static void open(StickyNoteRef ref, boolean edit) {
        Minecraft.getMinecraft().displayGuiScreen(edit && ref.editable ? new GuiStickyNoteEdit(ref, false) : new GuiStickyNoteView(ref));
    }

    // ------------------------------------------------------------------ packets
    public static void handleOpen(StickyNotePackets.Note m) {
        Minecraft mc = Minecraft.getMinecraft();
        mc.addScheduledTask(() -> {
            StickyNoteRef ref = StickyNoteRef.resolve(mc.player, m.type, m.data, m.pos);
            if (ref != null) open(ref.withText(m.text), m.action == StickyNotePackets.Note.OPEN_EDIT);
        });
    }

    public static void handleBoardSync(StickyNotePackets.BoardSync m) {
        Minecraft.getMinecraft().addScheduledTask(() -> NoteBoard.client = NoteBoard.read(m.tag.getTagList("notes", Constants.NBT.TAG_COMPOUND)));
    }

    public static void handleBoardOpen(StickyNotePackets.BoardOpen m) {
        Minecraft mc = Minecraft.getMinecraft();
        mc.addScheduledTask(() -> {
            NoteBoard.Menu menu = new NoteBoard.Menu(mc.player.inventory);
            menu.windowId = m.windowId;
            mc.player.openContainer = menu;
            mc.displayGuiScreen(new GuiNoteBoard(menu));
        });
    }

    @SubscribeEvent
    public static void disconnect(FMLNetworkEvent.ClientDisconnectionFromServerEvent e) {
        NoteBoard.client = Collections.emptyList();
        shown = watched = null;
    }

    // ------------------------------------------------------------------ the looked-at note on the HUD
    private static final class View {
        final int color, textColor;
        final String text;
        View(EntityStickyNote n) { color = n.getColor(); textColor = n.getTextColor(); text = n.getNote(); }
    }

    private static View shown, watched;
    private static boolean fading;
    private static int displayTime;
    private static Integer lastTarget;
    private static String lastText;

    private static void update(View v) {
        if ((v == null || v.text.isEmpty()) && shown != null) fading = true;
        else if (v == null || !v.text.isEmpty()) {
            fading = false;
            shown = v;
            displayTime = StickyNoteConfig.inWorldViewLingerTime;
        }
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world == null || mc.player == null) return;
        while (OPEN_NOTE_BOARD.isPressed())
            StickyNotePackets.sendToServer(new StickyNotePackets.Board(StickyNotePackets.Board.OPEN, 0, 0, 0, 0, 0));

        RayTraceResult hit = mc.objectMouseOver;
        Entity target = hit != null && hit.typeOfHit == RayTraceResult.Type.ENTITY && mc.currentScreen == null ? hit.entityHit : null;
        Integer id = target == null ? null : target.getEntityId();
        String text = target instanceof EntityStickyNote ? ((EntityStickyNote) target).getNote() : null;
        if (!Objects.equals(id, lastTarget) || !Objects.equals(text, lastText)) {
            watched = target instanceof EntityStickyNote ? new View((EntityStickyNote) target) : null;
            update(null);
            if (watched != null) update(watched);
        }
        if (fading) {
            if (displayTime > 0) displayTime--;
            else { shown = null; fading = false; }
        }
        lastTarget = id;
        lastText = text;
    }

    @SubscribeEvent
    public static void hud(RenderGameOverlayEvent.Post e) {
        if (e.getType() != RenderGameOverlayEvent.ElementType.ALL) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.gameSettings.hideGUI) return;
        int w = e.getResolution().getScaledWidth(), h = e.getResolution().getScaledHeight();
        if (!(mc.currentScreen instanceof GuiNoteBoard))
            for (NoteBoard.Note n : NoteBoard.client)
                StickyNoteDraw.note(n.x(w), n.y(h), n.size, ItemStickyNote.color(n.stack), ItemStickyNote.textColor(n.stack), ItemStickyNote.text(n.stack), 1F);

        if (mc.currentScreen != null) {                                     // a screen stops the in-world view
            if (watched != null) { watched = null; update(null); }
            return;
        }
        if (shown == null) return;
        int alpha = Math.min((int) ((displayTime - e.getPartialTicks()) * (255F / 20F)), 255);
        if (alpha <= 8) return;
        int size = StickyNoteConfig.inWorldViewSize;
        StickyNoteDraw.note(NoteBoard.toPixel((float) StickyNoteConfig.inWorldViewX, w, size), NoteBoard.toPixel((float) StickyNoteConfig.inWorldViewY, h, size),
                size, shown.color, shown.textColor, shown.text, alpha / 255F);
    }

    // ------------------------------------------------------------------ tooltip preview (1.12 has no tooltip images)
    private static final String MARK = "\u00a7z";      // invalid formatting code: invisible, zero width

    private static int tooltipSize() { return (int) (StickyNoteConfig.tooltipViewScale * StickyNoteData.NOTE_SIZE); }

    /** reserves room in the tooltip (a line as wide as the note, then blank lines as tall) */
    public static void addTooltipPreview(List<String> tooltip) {
        int size = tooltipSize();
        if (size <= 0) return;
        StringBuilder wide = new StringBuilder(MARK);
        for (int i = 0; i < size / 4 + 1; i++) wide.append(' ');
        tooltip.add(wide.toString());
        for (int i = 10; i < size + 4; i += 10) tooltip.add("");
    }

    @SubscribeEvent
    public static void tooltip(RenderTooltipEvent.PostText e) {
        ItemStack s = e.getStack();
        if (!ItemStickyNote.is(s) || ItemStickyNote.text(s).isEmpty()) return;
        List<String> lines = e.getLines();
        for (int i = 0; i < lines.size(); i++) {
            if (!lines.get(i).contains(MARK)) continue;      // the screen prefixes a colour code
            int y = e.getY() + i * 10 + (i > 0 ? 2 : 0);
            StickyNoteDraw.note(e.getX(), y, tooltipSize(), ItemStickyNote.color(s), ItemStickyNote.textColor(s), ItemStickyNote.text(s), 1F);
            return;
        }
    }

    private StickyNoteClient() {}
}
