package com.dogpound.littlebigredstone.logic.io;

import com.dogpound.littlebigredstone.chip.*;
import com.dogpound.littlebigredstone.logic.ComparisonMode;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;

/**
 * IO settings: input or output, which side of the block, signal strength, comparison (inputs) and weak/strong power
 * (outputs). Defaults as in Little Big Redstone (Swedz, MIT): input, north, strength 1, >=, weak.
 */
public final class LogicIOConfig implements LogicConfig {
    private static final IntRange NONE = new IntRange(0, 0), ONE = new IntRange(1, 1);

    public final boolean input;
    public final EnumFacing direction;
    public final int signalStrength;
    public final ComparisonMode comparison;
    public final boolean strongPower;

    public LogicIOConfig(boolean input, EnumFacing direction, int signalStrength, ComparisonMode comparison, boolean strongPower) {
        this.input = input;
        this.direction = direction;
        this.signalStrength = Math.max(0, Math.min(15, signalStrength));
        this.comparison = comparison;
        this.strongPower = strongPower;
    }

    public static LogicIOConfig defaults() {
        return new LogicIOConfig(true, EnumFacing.NORTH, 1, ComparisonMode.GREATER_THAN_OR_EQUAL_TO, false);
    }

    public static LogicIOConfig read(NBTTagCompound t) {
        LogicIOConfig d = defaults();
        return new LogicIOConfig(
                t.hasKey("input") ? t.getBoolean("input") : d.input,
                t.hasKey("dir") ? EnumFacing.byIndex(t.getByte("dir")) : d.direction,
                t.hasKey("strength") ? t.getByte("strength") : d.signalStrength,
                t.hasKey("cmp") ? ComparisonMode.byOrdinal(t.getByte("cmp")) : d.comparison,
                t.getBoolean("strong"));
    }

    @Override public void writeToNBT(NBTTagCompound t) {
        t.setBoolean("input", input);
        t.setByte("dir", (byte) direction.getIndex());
        t.setByte("strength", (byte) signalStrength);
        t.setByte("cmp", (byte) comparison.ordinal());
        t.setBoolean("strong", strongPower);
    }

    @Override public LogicType type() { return LogicTypes.IO; }

    /** same settings as the original's IO screen: mode, direction, signal strength (output 0 = pass), comparison, power type */
    @Override
    public java.util.List<com.dogpound.littlebigredstone.chip.ConfigField> fields() {
        return java.util.Arrays.asList(
                com.dogpound.littlebigredstone.chip.ConfigField.<LogicIOConfig>choice("Mode", java.util.Arrays.asList("Input", "Output"),
                        c -> c.input ? 0 : 1,
                        (c, v) -> new LogicIOConfig(v == 0, c.direction, v == 0 ? Math.max(1, c.signalStrength) : c.signalStrength, c.comparison, c.strongPower)),
                com.dogpound.littlebigredstone.chip.ConfigField.<LogicIOConfig>choice("Direction",
                        java.util.Arrays.asList("Down", "Up", "North", "South", "West", "East"),
                        c -> c.direction.getIndex(),
                        (c, v) -> new LogicIOConfig(c.input, EnumFacing.byIndex(v), c.signalStrength, c.comparison, c.strongPower)),
                com.dogpound.littlebigredstone.chip.ConfigField.<LogicIOConfig>integer("Signal strength", 0, 15,
                        c -> c.signalStrength,
                        (c, v) -> new LogicIOConfig(c.input, c.direction, c.input ? Math.max(1, v) : v, c.comparison, c.strongPower)),
                com.dogpound.littlebigredstone.chip.ConfigField.<LogicIOConfig>choice("Comparison (input)",
                        java.util.Arrays.asList("<= strength", "= strength", ">= strength"),
                        c -> c.comparison.ordinal(),
                        (c, v) -> new LogicIOConfig(c.input, c.direction, c.signalStrength, ComparisonMode.values()[v], c.strongPower)),
                com.dogpound.littlebigredstone.chip.ConfigField.<LogicIOConfig>choice("Power (output)", java.util.Arrays.asList("Weak", "Strong"),
                        c -> c.strongPower ? 1 : 0,
                        (c, v) -> new LogicIOConfig(c.input, c.direction, c.signalStrength, c.comparison, v == 1)));
    }

    /** an input and an output on the SAME side of the chip is not allowed (same rule as the original) */
    @Override public boolean checkValid(LogicComponents components) {
        for (LogicEntry e : components) {
            LogicConfig c = e.component.config();
            if (c != this && c instanceof LogicIOConfig) {
                LogicIOConfig o = (LogicIOConfig) c;
                if (o.input != input && o.direction == direction) return false;
            }
        }
        return true;
    }

    @Override public IntRange inputPortsAllowed() { return input ? NONE : ONE; }
    @Override public int inputPorts() { return input ? 0 : 1; }
    @Override public IntRange outputPortsAllowed() { return input ? ONE : NONE; }
    @Override public int outputPorts() { return input ? 1 : 0; }

    @Override public boolean equals(Object o) {
        if (!(o instanceof LogicIOConfig)) return false;
        LogicIOConfig c = (LogicIOConfig) o;
        return c.input == input && c.direction == direction && c.signalStrength == signalStrength
                && c.comparison == comparison && c.strongPower == strongPower;
    }
    @Override public int hashCode() {
        return ((((input ? 1 : 0) * 31 + direction.ordinal()) * 31 + signalStrength) * 31 + comparison.ordinal()) * 2 + (strongPower ? 1 : 0);
    }
}
