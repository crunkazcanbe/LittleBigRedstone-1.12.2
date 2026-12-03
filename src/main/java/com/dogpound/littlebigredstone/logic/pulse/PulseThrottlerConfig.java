package com.dogpound.littlebigredstone.logic.pulse;

import com.dogpound.littlebigredstone.chip.ConfigField;
import com.dogpound.littlebigredstone.chip.IntRange;
import com.dogpound.littlebigredstone.chip.LogicConfig;
import com.dogpound.littlebigredstone.chip.LogicType;
import net.minecraft.nbt.NBTTagCompound;

import java.util.Arrays;
import java.util.List;

/**
 * Pulse throttler settings: output duration in ticks (0 = indefinite, up to 1200) and output signal strength
 * (0 = pass the input through, 1-15 = fixed). Defaults as in Little Big Redstone (Swedz, MIT): 1 tick, pass.
 */
public final class PulseThrottlerConfig implements LogicConfig {
    public static final int MAX_DURATION = 60 * 20;
    private static final IntRange ONE = new IntRange(1, 1);

    public final long outputDuration;
    public final int signalStrength;

    public PulseThrottlerConfig(long outputDuration, int signalStrength) {
        this.outputDuration = outputDuration;
        this.signalStrength = Math.max(0, Math.min(15, signalStrength));
    }

    public static PulseThrottlerConfig defaults() { return new PulseThrottlerConfig(1, 0); }

    public static PulseThrottlerConfig read(NBTTagCompound t) {
        PulseThrottlerConfig d = defaults();
        return new PulseThrottlerConfig(
                t.hasKey("duration") ? t.getLong("duration") : d.outputDuration,
                t.hasKey("signal_strength") ? t.getInteger("signal_strength") : d.signalStrength);
    }

    @Override public void writeToNBT(NBTTagCompound t) {
        t.setLong("duration", outputDuration);
        t.setInteger("signal_strength", signalStrength);
    }

    @Override public LogicType type() { return PulseThrottler.TYPE; }
    @Override public IntRange inputPortsAllowed() { return ONE; }
    @Override public int inputPorts() { return 1; }
    @Override public IntRange outputPortsAllowed() { return ONE; }
    @Override public int outputPorts() { return 1; }

    @Override public List<ConfigField> fields() {
        return Arrays.asList(
                ConfigField.<PulseThrottlerConfig>integer("Duration (ticks, 0 = Indefinite)", 0, MAX_DURATION,
                        c -> (int) c.outputDuration, (c, v) -> new PulseThrottlerConfig(v, c.signalStrength)),
                ConfigField.<PulseThrottlerConfig>integer("Signal Strength (0 = Pass)", 0, 15,
                        c -> c.signalStrength, (c, v) -> new PulseThrottlerConfig(c.outputDuration, v)));
    }

    @Override public boolean equals(Object o) {
        return o instanceof PulseThrottlerConfig && ((PulseThrottlerConfig) o).outputDuration == outputDuration
                && ((PulseThrottlerConfig) o).signalStrength == signalStrength;
    }
    @Override public int hashCode() { return Long.hashCode(outputDuration) * 31 + signalStrength; }
}
