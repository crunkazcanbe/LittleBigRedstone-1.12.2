package com.dogpound.littlebigredstone;

import com.dogpound.littlebigredstone.chip.*;
import com.dogpound.littlebigredstone.logic.ComparisonMode;
import com.dogpound.littlebigredstone.logic.debug.LogicDebugger;
import com.dogpound.littlebigredstone.logic.reader.LogicReader;
import com.dogpound.littlebigredstone.logic.reader.LogicReaderConfig;
import com.dogpound.littlebigredstone.logic.tag.LogicTag;
import com.dogpound.littlebigredstone.logic.tag.LogicTagConfig;
import com.dogpound.littlebigredstone.logic.tag.TagSystem;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/** Reader / tag / debugger without a world: no crash, 0 output, plus the tag channel rules and config round trips. */
class WorldLogicTest {
    static final UUID ALICE = new UUID(1, 1), BOB = new UUID(2, 2);

    static final class NoWorld implements LogicContext {
        final Microchip chip = new Microchip();
        final UUID placer;
        NoWorld(UUID placer) { this.placer = placer; }
        @Override public int getInputPower(EnumFacing side) { return 0; }
        @Override public boolean setOutputPower(EnumFacing side, int power, boolean strong) { return false; }
        @Override public void markDirty(LogicComponent component) {}
        @Override public LogicComponents components() { return chip.components(); }
        @Override public UUID placedBy() { return placer; }
    }

    @BeforeEach
    void reset() { TagSystem.clear(); }

    static int tick(LogicComponent c, LogicContext ctx, int... inputs) {
        c.processTick(ctx, inputs);
        return c.outputPorts() > 0 ? c.output(0) : 0;
    }

    @Test
    void readerWithoutWorldOutputsZero() {
        NoWorld ctx = new NoWorld(null);
        for (LogicReaderConfig.Mode m : LogicReaderConfig.Mode.values()) {
            LogicReader r = new LogicReader();
            r.setConfig(((LogicReaderConfig) r.config()).withMode(m));
            assertEquals(0, tick(r, ctx), m.name());
        }
        LogicReader r = new LogicReader();
        assertEquals(0, r.inputPorts());
        assertEquals(1, r.outputPorts());
    }

    @Test
    void readerThresholdParsing() {
        LogicReaderConfig.Threshold t = LogicReaderConfig.Threshold.from("50%");
        assertTrue(t.isPercentage());
        assertEquals(0.5f, t.percentage, 1e-6);
        t = LogicReaderConfig.Threshold.from("150%");
        assertEquals(1f, t.percentage, 1e-6);
        assertEquals("100%", t.value);
        t = LogicReaderConfig.Threshold.from("12.5");
        assertFalse(t.isPercentage());
        assertEquals(12L, (long) t.number);
        assertEquals("0%", LogicReaderConfig.Threshold.from("%").value);
        assertEquals("0", LogicReaderConfig.Threshold.from("").value);
        assertNull(LogicReaderConfig.Threshold.from("abc"));
        assertNull(LogicReaderConfig.Threshold.from("1.234"));
        LogicReaderConfig d = LogicReaderConfig.defaults();
        assertSame(d, d.withFillThreshold("nope"), "invalid text keeps the config");
    }

    @Test
    void readerConfigRoundTrip() {
        assertEquals(LogicReaderConfig.defaults(), LogicReaderConfig.read(new NBTTagCompound()));
        LogicReaderConfig c = new LogicReaderConfig(LogicReaderConfig.Mode.FLUID, EnumFacing.UP,
                LogicReaderConfig.Threshold.from("4000"), 9, ComparisonMode.LESS_THAN_OR_EQUAL_TO);
        NBTTagCompound t = new NBTTagCompound();
        c.writeToNBT(t);
        assertEquals(c, LogicReaderConfig.read(t));
        assertEquals(5, c.fields().size());
        assertEquals(15, c.withSignalThreshold(99).signalThreshold);
        assertEquals(1, c.withSignalThreshold(0).signalThreshold);
    }

    @Test
    void tagChannels() {
        BlockPos a = new BlockPos(1, 2, 3), b = new BlockPos(4, 5, 6);
        TagSystem.preTick(0, a);
        TagSystem.emit(0, a, "door", 7);
        TagSystem.postTick(0, a, ALICE);

        assertEquals(7, TagSystem.sense(ALICE, "door", 1));
        assertEquals(0, TagSystem.sense(BOB, "door", 1), "not Bob's emitter");
        assertEquals(7, TagSystem.sense(TagSystem.GLOBAL, "door", 1));
        assertEquals(0, TagSystem.sense(ALICE, "door", 2), "threshold = emitters needed");
        assertEquals(0, TagSystem.sense(ALICE, "other", 1));

        // same position in another dimension is another emitter
        TagSystem.preTick(-1, a);
        TagSystem.emit(-1, a, "door", 3);
        TagSystem.postTick(-1, a, BOB);
        assertEquals(7, TagSystem.sense(TagSystem.GLOBAL, "door", 2), "strongest of the emitters");
        assertEquals(3, TagSystem.sense(BOB, "door", 1));

        // a tick without emitting stops the emit
        TagSystem.preTick(0, a);
        TagSystem.postTick(0, a, ALICE);
        assertEquals(0, TagSystem.sense(ALICE, "door", 1));
        assertEquals(3, TagSystem.sense(TagSystem.GLOBAL, "door", 1));

        // re-emitting every tick keeps it alive, changed signal is picked up
        for (int i = 0; i < 3; i++) {
            TagSystem.preTick(0, b);
            TagSystem.emit(0, b, "door", 2 + i);
            TagSystem.postTick(0, b, null);
        }
        assertEquals(4, TagSystem.sense(TagSystem.GLOBAL, "door", 2));
        TagSystem.removed(0, b, null);
        TagSystem.removed(-1, a, BOB);
        assertEquals(0, TagSystem.sense(TagSystem.GLOBAL, "door", 1));
    }

    @Test
    void tagComponent() {
        BlockPos p = new BlockPos(0, 64, 0);
        TagSystem.preTick(0, p);
        TagSystem.emit(0, p, "lamp", 9);
        TagSystem.postTick(0, p, ALICE);

        LogicTag sensor = new LogicTag();
        sensor.setConfig(((LogicTagConfig) sensor.config()).withLabel("lamp"));
        assertEquals(9, tick(sensor, new NoWorld(ALICE)));
        assertEquals(0, tick(sensor, new NoWorld(BOB)));
        sensor.setConfig(sensor.tagConfig().withGlobal(true));
        assertEquals(9, tick(sensor, new NoWorld(BOB)));
        sensor.setConfig(new LogicTagConfig(true, "lamp", 1, false));
        assertEquals(9, tick(sensor, new NoWorld(null)), "no placer = global");

        LogicTag emitter = new LogicTag();
        emitter.setConfig(new LogicTagConfig(false, "x", 1, false));
        assertEquals(1, emitter.inputPorts());
        assertEquals(0, emitter.outputPorts());
        emitter.processTick(new NoWorld(ALICE), new int[]{5});     // no world: nothing emitted, no crash
        assertEquals(0, TagSystem.sense(TagSystem.GLOBAL, "x", 1));
    }

    @Test
    void tagConfig() {
        assertEquals(LogicTagConfig.defaults(), LogicTagConfig.read(new NBTTagCompound()));
        LogicTagConfig c = new LogicTagConfig(false, "a b!c/d_9", 250, true);
        assertEquals("abc/d_9", c.label);
        assertEquals(100, c.threshold);
        NBTTagCompound t = new NBTTagCompound();
        c.writeToNBT(t);
        assertEquals(c, LogicTagConfig.read(t));
        assertEquals(24, c.withLabel("abcdefghijklmnopqrstuvwxyz0123").label.length());
    }

    @Test
    void oneDebuggerPerChip() {
        Microchip chip = new Microchip();
        assertFalse(LogicDebugger.isDebug(chip.components()));
        LogicDebugger d1 = new LogicDebugger(), d2 = new LogicDebugger();
        LogicEntry e1 = chip.addComponent(0, 0, d1);
        chip.addComponent(20, 0, d2);
        assertTrue(LogicDebugger.isDebug(chip.components()));
        assertTrue(d1.isConfigValid());
        assertFalse(d2.isConfigValid(), "second debugger is not allowed");
        assertEquals(0, d1.inputPorts() + d1.outputPorts());
        d1.processTick(new NoWorld(null), new int[0]);
        assertEquals(Arrays.asList(0), LogicDebugger.traversalIndexes(chip.components(), e1.slot));
        assertTrue(LogicDebugger.traversalIndexes(chip.components(), 99).isEmpty());
    }
}
