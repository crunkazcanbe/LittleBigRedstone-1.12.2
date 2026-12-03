package com.dogpound.littlebigredstone.stickynote;

import com.dogpound.littlebigredstone.Tags;
import net.minecraftforge.common.config.Config;

/** Client settings, same keys/defaults as the original's LBRClientConfig sticky note entries. Saved in config/littlebigredstone_sticky_notes.cfg. */
@Config(modid = Tags.MOD_ID, name = Tags.MOD_ID + "_sticky_notes")
public final class StickyNoteConfig {
    @Config.Comment("Width and height of the looked-at sticky note view on the screen (move/resize it on the note board).")
    @Config.RangeInt(min = NoteBoard.MIN_SIZE, max = NoteBoard.MAX_SIZE)
    public static int inWorldViewSize = NoteBoard.DEFAULT_SIZE;

    @Config.Comment("X position of the looked-at sticky note view, as a fraction of the screen width.")
    @Config.RangeDouble(min = 0, max = 1)
    public static double inWorldViewX = 0.01;

    @Config.Comment("Y position of the looked-at sticky note view, as a fraction of the screen height.")
    @Config.RangeDouble(min = 0, max = 1)
    public static double inWorldViewY = 0.01;

    @Config.Comment("Ticks a sticky note stays on the screen after you look away, fading out over the last 20.")
    @Config.RangeInt(min = 0)
    public static int inWorldViewLingerTime = 40;

    @Config.Comment("Scale of the sticky note shown in item tooltips (1 = 180x180).")
    @Config.RangeDouble(min = 0, max = 4)
    public static double tooltipViewScale = 0.5;

    public static void save() {
        net.minecraftforge.common.config.ConfigManager.sync(Tags.MOD_ID, Config.Type.INSTANCE);
    }

    private StickyNoteConfig() {}
}
