package com.dogpound.littlebigredstone.logic.tag;

import com.dogpound.littlebigredstone.chip.LogicComponent;
import com.dogpound.littlebigredstone.chip.LogicContext;
import com.dogpound.littlebigredstone.chip.LogicType;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

import java.util.UUID;

/**
 * Wireless signal between microchips, by label, across the whole server (all dimensions).
 * Emitter: while its input is on, emits that signal on its label. Sensor: outputs the strongest signal of the
 * emitters with its label (your own chips, or everyone's if global) when at least {@code threshold} of them are on.
 * Same behaviour as Little Big Redstone's LogicTag (Swedz, MIT).
 */
public final class LogicTag extends LogicComponent {
    public static final LogicType TYPE = new LogicType("tag", "Tag", '#', LogicTag::new,
            LogicTagConfig::defaults, LogicTagConfig::read);

    private int outputState;

    public LogicTag() { super(TYPE); }

    @Override public LogicType type() { return TYPE; }

    public LogicTagConfig tagConfig() { return (LogicTagConfig) config; }

    @Override
    protected void processTickInternal(LogicContext context, int[] inputs) {
        LogicTagConfig c = tagConfig();
        int before = outputState;
        if (c.input) {
            UUID placedBy = context.placedBy();
            outputState = TagSystem.sense(placedBy == null || c.global ? TagSystem.GLOBAL : placedBy, c.label, c.threshold);
        } else {
            outputState = inputs[0];
            World world = context.world();
            if (outputState > 0 && world != null && context.pos() != null)
                TagSystem.emit(world.provider.getDimension(), context.pos(), c.label, outputState);
        }
        if (outputState != before) context.markDirty(this);
    }

    @Override public int output(int index) { return outputState; }

    @Override protected void writeState(NBTTagCompound tag) { tag.setByte("out", (byte) outputState); }
    @Override protected void readState(NBTTagCompound tag) { outputState = tag.getByte("out"); }
}
