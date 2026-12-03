package com.dogpound.littlebigredstone.chip;

import net.minecraft.nbt.NBTTagCompound;

import java.util.function.Function;
import java.util.function.Supplier;

/** A kind of logic component (AND, IO...): how to make one and how to read its config. Ported from Little Big Redstone (Swedz, MIT). */
public final class LogicType {
    public final String id;
    public final String englishName;
    public final char symbol;
    private final Supplier<LogicComponent> factory;
    private final Supplier<LogicConfig> defaultConfig;
    private final Function<NBTTagCompound, LogicConfig> configReader;

    public LogicType(String id, String englishName, char symbol, Supplier<LogicComponent> factory,
                     Supplier<LogicConfig> defaultConfig, Function<NBTTagCompound, LogicConfig> configReader) {
        this.id = id;
        this.englishName = englishName;
        this.symbol = symbol;
        this.factory = factory;
        this.defaultConfig = defaultConfig;
        this.configReader = configReader;
    }

    public LogicComponent create() { return factory.get(); }
    public LogicConfig defaultConfig() { return defaultConfig.get(); }
    public LogicConfig readConfig(NBTTagCompound tag) { return configReader.apply(tag); }

    @Override public boolean equals(Object o) { return o instanceof LogicType && ((LogicType) o).id.equals(id); }
    @Override public int hashCode() { return id.hashCode(); }
    @Override public String toString() { return id; }
}
