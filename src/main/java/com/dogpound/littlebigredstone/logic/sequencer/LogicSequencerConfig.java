package com.dogpound.littlebigredstone.logic.sequencer;

import com.dogpound.littlebigredstone.chip.*;
import net.minecraft.nbt.NBTTagCompound;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * Sequencer settings: mode, delay in ticks (1-1200), auto reset, optional reset port (2nd input).
 * Defaults as in Little Big Redstone (Swedz, MIT): weak, 20 ticks, no auto reset, no reset port. Size 2x1.
 */
public final class LogicSequencerConfig implements LogicConfig {
    public static final int MIN_DELAY = 1, MAX_DELAY = 60 * 20;
    private static final IntRange INPUTS = new IntRange(1, 2), ONE = new IntRange(1, 1);

    public final LogicSequencerMode mode;
    public final long outputDelay;
    public final boolean autoReset;
    public final boolean resetPort;

    public LogicSequencerConfig(LogicSequencerMode mode, long outputDelay, boolean autoReset, boolean resetPort) {
        this.mode = mode;
        this.outputDelay = outputDelay;
        this.autoReset = autoReset;
        this.resetPort = resetPort;
    }

    public static LogicSequencerConfig defaults() {
        return new LogicSequencerConfig(LogicSequencerMode.WEAK, 20, false, false);
    }

    public static LogicSequencerConfig read(NBTTagCompound t) {
        LogicSequencerConfig d = defaults();
        return new LogicSequencerConfig(
                t.hasKey("mode") ? LogicSequencerMode.byName(t.getString("mode"), d.mode) : d.mode,
                t.hasKey("delay") ? t.getLong("delay") : d.outputDelay,
                t.hasKey("auto_reset") ? t.getBoolean("auto_reset") : d.autoReset,
                t.hasKey("reset_port") ? t.getBoolean("reset_port") : d.resetPort);
    }

    @Override public void writeToNBT(NBTTagCompound t) {
        t.setString("mode", mode.name().toLowerCase(Locale.ROOT));
        t.setLong("delay", outputDelay);
        t.setBoolean("auto_reset", autoReset);
        t.setBoolean("reset_port", resetPort);
    }

    @Override public LogicType type() { return LogicSequencer.TYPE; }
    @Override public IntRange inputPortsAllowed() { return INPUTS; }
    @Override public int inputPorts() { return resetPort ? 2 : 1; }
    @Override public IntRange outputPortsAllowed() { return ONE; }
    @Override public int outputPorts() { return 1; }
    @Override public LogicGridSize size() { return new LogicGridSize(2, 1); }

    @Override public List<ConfigField> fields() {
        return Arrays.asList(
                ConfigField.<LogicSequencerConfig>choice("Mode", Arrays.asList("Weak", "Strong", "Counter"),
                        c -> c.mode.ordinal(), (c, v) -> new LogicSequencerConfig(LogicSequencerMode.values()[v], c.outputDelay, c.autoReset, c.resetPort)),
                ConfigField.<LogicSequencerConfig>integer("Delay (ticks)", MIN_DELAY, MAX_DELAY,
                        c -> (int) c.outputDelay, (c, v) -> new LogicSequencerConfig(c.mode, v, c.autoReset, c.resetPort)),
                ConfigField.<LogicSequencerConfig>bool("Auto Reset",
                        c -> c.autoReset, (c, v) -> new LogicSequencerConfig(c.mode, c.outputDelay, v, c.resetPort)),
                ConfigField.<LogicSequencerConfig>bool("Reset Port",
                        c -> c.resetPort, (c, v) -> new LogicSequencerConfig(c.mode, c.outputDelay, c.autoReset, v)));
    }

    @Override public boolean equals(Object o) {
        if (!(o instanceof LogicSequencerConfig)) return false;
        LogicSequencerConfig c = (LogicSequencerConfig) o;
        return c.mode == mode && c.outputDelay == outputDelay && c.autoReset == autoReset && c.resetPort == resetPort;
    }
    @Override public int hashCode() {
        return ((mode.ordinal() * 31 + Long.hashCode(outputDelay)) * 2 + (autoReset ? 1 : 0)) * 2 + (resetPort ? 1 : 0);
    }
}
