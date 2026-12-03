package com.dogpound.littlebigredstone.logic.battery;

import com.dogpound.littlebigredstone.chip.ConfigField;
import com.dogpound.littlebigredstone.chip.IntRange;
import com.dogpound.littlebigredstone.chip.LogicConfig;
import com.dogpound.littlebigredstone.chip.LogicType;
import net.minecraft.nbt.NBTTagCompound;

import java.util.Collections;
import java.util.List;

/** Battery settings: signal strength 0-15 (default 1); no inputs, one output. Ported from Little Big Redstone (Swedz, MIT). */
public final class LogicBatteryConfig implements LogicConfig {
    private static final IntRange NONE = new IntRange(0, 0), ONE = new IntRange(1, 1);

    public final int signalStrength;

    public LogicBatteryConfig(int signalStrength) { this.signalStrength = Math.max(0, Math.min(15, signalStrength)); }

    public static LogicBatteryConfig defaults() { return new LogicBatteryConfig(1); }

    public static LogicBatteryConfig read(NBTTagCompound t) {
        return t.hasKey("signal_strength") ? new LogicBatteryConfig(t.getByte("signal_strength")) : defaults();
    }

    @Override public void writeToNBT(NBTTagCompound t) { t.setByte("signal_strength", (byte) signalStrength); }

    @Override public LogicType type() { return LogicBattery.TYPE; }
    @Override public IntRange inputPortsAllowed() { return NONE; }
    @Override public int inputPorts() { return 0; }
    @Override public IntRange outputPortsAllowed() { return ONE; }
    @Override public int outputPorts() { return 1; }

    @Override public List<ConfigField> fields() {
        return Collections.singletonList(ConfigField.<LogicBatteryConfig>integer("Signal Strength", 0, 15,
                c -> c.signalStrength, (c, v) -> new LogicBatteryConfig(v)));
    }

    @Override public boolean equals(Object o) { return o instanceof LogicBatteryConfig && ((LogicBatteryConfig) o).signalStrength == signalStrength; }
    @Override public int hashCode() { return signalStrength; }
}
