package com.dogpound.littlebigredstone.chip;

import net.minecraft.nbt.NBTTagCompound;

/**
 * Settings of one logic component (input count, IO side...). Immutable: changing a setting makes a new config.
 * Ported from Little Big Redstone (Swedz, MIT); 1.21 codecs replaced by NBT.
 */
public interface LogicConfig {
    LogicType type();

    IntRange inputPortsAllowed();
    int inputPorts();
    IntRange outputPortsAllowed();
    int outputPorts();

    default LogicGridSize size() {
        int ports = Math.max(inputPorts(), outputPorts());
        return new LogicGridSize(1, Math.max(1, ports / 2));
    }

    /** false = this config clashes with another component on the chip (e.g. an input and output on the same side) */
    default boolean checkValid(LogicComponents components) {
        return true;
    }

    void writeToNBT(NBTTagCompound tag);

    /** settings shown on the settings screen (empty = nothing to set) */
    default java.util.List<ConfigField> fields() { return java.util.Collections.emptyList(); }
}
