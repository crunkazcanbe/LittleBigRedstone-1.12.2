package com.dogpound.littlebigredstone.chip;

import net.minecraft.util.EnumFacing;

/** What a logic component may ask of the world while ticking. Ported from Little Big Redstone (Swedz, MIT). */
public interface LogicContext {
    /** redstone power coming INTO the microchip from that side */
    int getInputPower(EnumFacing side);

    /** set the power the microchip emits on that side; returns true if it changed */
    boolean setOutputPower(EnumFacing side, int power, boolean strong);

    void markDirty(LogicComponent component);

    /** the chip's own components (used to validate configs) */
    LogicComponents components();

    // ---- like the original's LogicContextAccess (null/defaults in unit tests) ----
    /** the world the microchip is in (server side) */
    default net.minecraft.world.World world() { return null; }
    /** the microchip block's position */
    default net.minecraft.util.math.BlockPos pos() { return null; }
    /** who placed the microchip (tags are per player) */
    default java.util.UUID placedBy() { return null; }
    /** debug mode: debuggers print what they see */
    default boolean isDebug() { return false; }
}
