package com.dogpound.littlebigredstone;

import com.dogpound.littlebigredstone.chip.*;
import com.dogpound.littlebigredstone.logic.pulse.PulseThrottler;
import com.dogpound.littlebigredstone.logic.pulse.PulseThrottlerConfig;
import com.dogpound.littlebigredstone.logic.randomizer.LogicRandomizer;
import com.dogpound.littlebigredstone.logic.randomizer.LogicRandomizerConfig;
import com.dogpound.littlebigredstone.logic.selector.LogicSelector;
import com.dogpound.littlebigredstone.logic.selector.LogicSelectorConfig;
import com.dogpound.littlebigredstone.logic.selector.LogicSelectorMode;
import com.dogpound.littlebigredstone.logic.sequencer.LogicSequencer;
import com.dogpound.littlebigredstone.logic.sequencer.LogicSequencerConfig;
import com.dogpound.littlebigredstone.logic.sequencer.LogicSequencerMode;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** Sequencer, pulse throttler, randomizer and selector, tick by tick (expected values traced from the original). */
class TimingLogicTest {

    /** test-only registration (the real lines go in LogicTypes) so LogicComponent.fromNBT finds these types */
    @BeforeAll
    @SuppressWarnings("unchecked")
    static void register() throws Exception {
        Field f = LogicTypes.class.getDeclaredField("BY_ID");
        f.setAccessible(true);
        Map<String, LogicType> map = (Map<String, LogicType>) f.get(null);
        for (LogicType t : new LogicType[]{LogicSequencer.TYPE, PulseThrottler.TYPE, LogicRandomizer.TYPE, LogicSelector.TYPE})
            map.putIfAbsent(t.id, t);
    }

    static final MicrochipLogicTest.FakeWorld CTX = new MicrochipLogicTest.FakeWorld(new Microchip());

    /** ticks c once with these inputs, returns output 0 */
    static int tick(LogicComponent c, int... in) {
        c.processTick(CTX, in);
        return c.output(0);
    }

    static LogicSequencer seq(LogicSequencerMode mode, long delay, boolean autoReset, boolean resetPort) {
        LogicSequencer s = new LogicSequencer();
        s.setConfig(new LogicSequencerConfig(mode, delay, autoReset, resetPort));
        return s;
    }

    @Test
    void defaultsMatchOriginal() {
        LogicSequencerConfig s = LogicSequencerConfig.defaults();
        assertEquals(LogicSequencerMode.WEAK, s.mode);
        assertEquals(20, s.outputDelay);
        assertFalse(s.autoReset);
        assertFalse(s.resetPort);
        assertEquals(new LogicGridSize(2, 1), s.size());
        PulseThrottlerConfig p = PulseThrottlerConfig.defaults();
        assertEquals(1, p.outputDuration);
        assertEquals(0, p.signalStrength);
        LogicRandomizerConfig r = LogicRandomizerConfig.defaults();
        assertEquals(1, r.outputs);
        assertEquals(1f, r.chance);
        LogicSelectorConfig sel = LogicSelectorConfig.defaults();
        assertEquals(LogicSelectorMode.COUNTER, sel.mode);
        assertEquals(2, sel.outputs);
        assertTrue(sel.passSignal);
        assertEquals(2, sel.inputPorts());
        assertEquals(5, new LogicSelectorConfig(LogicSelectorMode.SETTER, 5, true).inputPorts());
        assertEquals(2, new LogicSequencerConfig(LogicSequencerMode.WEAK, 20, false, true).inputPorts());
        assertEquals(4, s.fields().size());
        assertEquals(2, p.fields().size());
        assertEquals(2, r.fields().size());
        assertEquals(3, sel.fields().size());
        // a ConfigField edit makes a new config
        LogicConfig edited = (LogicConfig) r.fields().get(1).set.apply(r, 25);
        assertEquals(0.25f, ((LogicRandomizerConfig) edited).chance, 1e-6);
        assertEquals(25, r.fields().get(1).get.apply(edited));
    }

    @Test
    void sequencerWeak() {
        LogicSequencer s = seq(LogicSequencerMode.WEAK, 3, false, false);
        assertEquals(0, tick(s, 5)); // progress 1
        assertEquals(0, tick(s, 0)); // weak keeps counting: 2
        assertEquals(0, tick(s, 0)); // 3
        assertEquals(5, tick(s, 0)); // reached: ON with the last input strength
        assertEquals(5, tick(s, 0)); // no auto reset: stays ON
        assertEquals(5, tick(s, 0));
    }

    @Test
    void sequencerWeakAutoReset() {
        LogicSequencer s = seq(LogicSequencerMode.WEAK, 2, true, false);
        assertEquals(0, tick(s, 9));
        assertEquals(0, tick(s, 0));
        assertEquals(9, tick(s, 0)); // one-tick ON then progress reset
        assertEquals(0, tick(s, 0));
        assertEquals(0, tick(s, 0)); // idle at 0 without input
    }

    @Test
    void sequencerStrongCountsDown() {
        LogicSequencer s = seq(LogicSequencerMode.STRONG, 3, false, false);
        tick(s, 4); tick(s, 4);       // 2
        assertEquals(1, tickAndProgress(s, 0));
        assertEquals(0, tickAndProgress(s, 0));
        assertEquals(0, tickAndProgress(s, 0)); // never below 0
        tick(s, 4); tick(s, 4); tick(s, 4);   // 3
        assertEquals(4, tick(s, 4));
    }

    @Test
    void sequencerCounterHolds() {
        LogicSequencer s = seq(LogicSequencerMode.COUNTER, 3, false, false);
        tick(s, 4);
        assertEquals(1, tickAndProgress(s, 0));
        assertEquals(1, tickAndProgress(s, 0));
        tick(s, 4); tick(s, 4);
        assertEquals(4, tick(s, 0));
    }

    @Test
    void sequencerResetPort() {
        LogicSequencer s = seq(LogicSequencerMode.WEAK, 3, false, true);
        tick(s, 5, 0); tick(s, 5, 0);
        assertEquals(2, s.processedTicks());
        assertEquals(0, tickAndProgress(s, 5, 9)); // reset wins over the input
        assertEquals(0, tickAndProgress(s, 0, 0));
    }

    static long tickAndProgress(LogicSequencer s, int... in) {
        s.processTick(CTX, in);
        return s.processedTicks();
    }

    @Test
    void pulseThrottlerFixedDuration() {
        PulseThrottler p = new PulseThrottler();
        p.setConfig(new PulseThrottlerConfig(3, 0));
        assertEquals(7, tick(p, 7)); // rising edge
        assertEquals(7, tick(p, 7));
        assertEquals(7, tick(p, 0)); // keeps going even if the input drops
        assertEquals(0, tick(p, 7)); // 3 ticks done
        assertEquals(0, tick(p, 7)); // held input is not a new edge
        assertEquals(0, tick(p, 0));
        assertEquals(4, tick(p, 4)); // new edge
    }

    @Test
    void pulseThrottlerIndefiniteFixedStrength() {
        PulseThrottler p = new PulseThrottler();
        p.setConfig(new PulseThrottlerConfig(0, 12));
        assertEquals(12, tick(p, 3));
        assertEquals(12, tick(p, 3));
        assertEquals(0, tick(p, 0));
    }

    @Test
    void pulseThrottlerDefaultIsOneTick() {
        PulseThrottler p = new PulseThrottler();
        assertEquals(6, tick(p, 6));
        assertEquals(0, tick(p, 6));
    }

    @Test
    void randomizer() {
        LogicRandomizer r = new LogicRandomizer();
        r.setConfig(new LogicRandomizerConfig(3, 1));
        boolean[] seen = new boolean[3];
        for (int t = 0; t < 300; t++) {
            r.processTick(CTX, new int[]{6});
            int on = 0;
            for (int i = 0; i < 3; i++) if (r.output(i) > 0) { on++; seen[i] = true; assertEquals(6, r.output(i)); }
            assertEquals(1, on, "exactly one output ON at 100 %");
        }
        assertTrue(seen[0] && seen[1] && seen[2]);
        r.processTick(CTX, new int[]{0});
        assertEquals(-1, r.outputIndex());
        r.setConfig(new LogicRandomizerConfig(3, 0));
        for (int t = 0; t < 100; t++) {
            r.processTick(CTX, new int[]{6});
            assertEquals(-1, r.outputIndex());
        }
    }

    @Test
    void selectorCounter() {
        LogicSelector s = new LogicSelector();
        s.setConfig(new LogicSelectorConfig(LogicSelectorMode.COUNTER, 3, true));
        assertEquals(0, s.selected());
        s.processTick(CTX, new int[]{0, 4}); assertEquals(1, s.selected()); assertEquals(4, s.output(1));
        s.processTick(CTX, new int[]{0, 4}); assertEquals(2, s.selected()); // moves every tick the input is ON
        s.processTick(CTX, new int[]{0, 4}); assertEquals(0, s.selected()); // wraps
        s.processTick(CTX, new int[]{7, 0}); assertEquals(2, s.selected()); // wraps backwards
        assertEquals(7, s.output(2));
        assertEquals(0, s.output(0));
        s.processTick(CTX, new int[]{0, 0}); assertEquals(2, s.selected()); assertEquals(7, s.output(2)); // holds
        s.setConfig(new LogicSelectorConfig(LogicSelectorMode.COUNTER, 3, false));
        assertEquals(3, s.output(2), "no pass signal: output = 1-based port number");
    }

    @Test
    void selectorSetter() {
        LogicSelector s = new LogicSelector();
        s.setConfig(new LogicSelectorConfig(LogicSelectorMode.SETTER, 3, true));
        s.processTick(CTX, new int[]{2, 0, 9}); assertEquals(2, s.selected()); assertEquals(9, s.output(2));
        s.processTick(CTX, new int[]{0, 0, 0}); assertEquals(2, s.selected());
        s.processTick(CTX, new int[]{5, 0, 0}); assertEquals(0, s.selected()); assertEquals(5, s.output(0));
    }

    @Test
    void sequencerThroughChipAndSaveLoad() {
        Microchip chip = new Microchip();
        int n = chip.addComponent(0, 0, MicrochipLogicTest.io(true, EnumFacing.NORTH)).slot;
        int q = chip.addComponent(48, 0, seq(LogicSequencerMode.STRONG, 2, false, false)).slot;
        int e = chip.addComponent(96, 0, MicrochipLogicTest.io(false, EnumFacing.EAST)).slot;
        assertTrue(chip.connect(n, 0, q, 0));
        assertTrue(chip.connect(q, 0, e, 0));
        MicrochipLogicTest.FakeWorld w = new MicrochipLogicTest.FakeWorld(chip);
        w.in.put(EnumFacing.NORTH, 15);
        chip.tickLogic(w);
        assertEquals(0, (int) w.out.getOrDefault(EnumFacing.EAST, 0));

        NBTTagCompound saved = chip.writeToNBT();
        Microchip loaded = new Microchip();
        loaded.readFromNBT(saved);
        LogicSequencer s = (LogicSequencer) loaded.components().get(q).component;
        assertEquals(1, s.processedTicks());
        assertEquals(LogicSequencerMode.STRONG, ((LogicSequencerConfig) s.config()).mode);
        MicrochipLogicTest.FakeWorld w2 = new MicrochipLogicTest.FakeWorld(loaded);
        w2.in.put(EnumFacing.NORTH, 15);
        loaded.tickLogic(w2); // progress 2
        loaded.tickLogic(w2); // reached: output ON
        assertTrue(w2.out.getOrDefault(EnumFacing.EAST, 0) > 0);
    }

    @Test
    void stateRoundTrips() {
        PulseThrottler p = new PulseThrottler();
        p.setConfig(new PulseThrottlerConfig(5, 3));
        tick(p, 8);
        PulseThrottler p2 = (PulseThrottler) p.copy();
        assertEquals(p.config(), p2.config());
        assertEquals(1, p2.processedTicks());
        assertEquals(3, p2.output(0));
        LogicSelector s = new LogicSelector();
        s.setConfig(new LogicSelectorConfig(LogicSelectorMode.SETTER, 4, false));
        s.processTick(CTX, new int[]{0, 0, 1, 0});
        LogicSelector s2 = (LogicSelector) s.copy();
        assertEquals(2, s2.selected());
        assertEquals(3, s2.output(2));
        LogicRandomizer r = new LogicRandomizer();
        r.setConfig(new LogicRandomizerConfig(7, 0.5f));
        assertEquals(r.config(), r.copy().config());
    }
}
