package com.dogpound.littlebigredstone;

import com.dogpound.littlebigredstone.chip.*;
import com.dogpound.littlebigredstone.logic.ComparisonMode;
import com.dogpound.littlebigredstone.logic.battery.LogicBattery;
import com.dogpound.littlebigredstone.logic.battery.LogicBatteryConfig;
import com.dogpound.littlebigredstone.logic.calculator.CalculatorMode;
import com.dogpound.littlebigredstone.logic.calculator.LogicCalculator;
import com.dogpound.littlebigredstone.logic.calculator.LogicCalculatorConfig;
import com.dogpound.littlebigredstone.logic.comparator.AccumulationMode;
import com.dogpound.littlebigredstone.logic.comparator.LogicComparator;
import com.dogpound.littlebigredstone.logic.comparator.LogicComparatorConfig;
import com.dogpound.littlebigredstone.logic.io.LogicIO;
import com.dogpound.littlebigredstone.logic.io.LogicIOConfig;
import com.dogpound.littlebigredstone.logic.latch.RSNORLatch;
import com.dogpound.littlebigredstone.logic.latch.TFlipFlop;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** Comparator, calculator, T flip-flop, RS NOR latch and battery, tick by tick. */
class MathMemoryLogicTest {

    /** test-only registration (the real lines go in LogicTypes) so fromNBT / copy can find the new types */
    @BeforeAll
    @SuppressWarnings("unchecked")
    static void register() throws Exception {
        Field f = LogicTypes.class.getDeclaredField("BY_ID");
        f.setAccessible(true);
        Map<String, LogicType> byId = (Map<String, LogicType>) f.get(null);
        for (LogicType t : new LogicType[]{LogicComparator.TYPE, LogicCalculator.TYPE, TFlipFlop.TYPE, RSNORLatch.TYPE, LogicBattery.TYPE})
            byId.put(t.id, t);
    }

    static int tick(LogicComponent c, int... in) {
        Microchip chip = new Microchip();
        chip.addComponent(0, 0, c);
        c.processTick(new MicrochipLogicTest.FakeWorld(chip), in);
        return c.output(0);
    }

    static LogicComparator comparator(LogicComparatorConfig cfg) {
        LogicComparator c = new LogicComparator();
        c.setConfig(cfg);
        return c;
    }

    @Test
    void comparatorDefaultsComparePassInputAgainstOthers() {
        LogicComparatorConfig d = LogicComparatorConfig.defaults();
        assertEquals(AccumulationMode.ALL, d.mode);
        assertEquals(ComparisonMode.EQUAL_TO, d.signalComparison);
        assertEquals(2, d.inputPorts(), "pass adds an 'against' input to the 1 compared input");
        assertEquals(1, d.withSignalStrength(5).inputPorts());
        assertEquals(11, d.withInputs(10).inputPorts());

        assertEquals(7, tick(comparator(d), 7, 7), "match -> output = value compared against");
        assertEquals(0, tick(comparator(d), 7, 6));
        assertEquals(0, tick(comparator(d), 0, 0), "against 0 still 'matches' but outputs 0");
        assertEquals(3, tick(comparator(d.withOutputOverride(3)), 7, 7), "override replaces the output");
    }

    @Test
    void comparatorAnyAllAndFixedStrength() {
        LogicComparatorConfig all = LogicComparatorConfig.defaults().withSignalStrength(5)
                .withComparison(ComparisonMode.GREATER_THAN_OR_EQUAL_TO).withInputs(3);
        assertEquals(5, tick(comparator(all), 5, 9, 15));
        assertEquals(0, tick(comparator(all), 5, 4, 15));
        LogicComparatorConfig any = all.withMode(AccumulationMode.ANY);
        assertEquals(5, tick(comparator(any), 0, 4, 6));
        assertEquals(0, tick(comparator(any), 0, 4, 1));
        assertEquals(15, tick(comparator(any.withOutputOverride(15)), 9, 0, 0));
        LogicComparatorConfig le = any.withComparison(ComparisonMode.LESS_THAN_OR_EQUAL_TO);
        assertEquals(5, tick(comparator(le), 9, 9, 0), "an OFF input is <= 5");
    }

    @Test
    void calculatorAddsSubtractsAndClamps() {
        LogicCalculator add = new LogicCalculator();
        assertEquals(2, add.inputPorts());
        assertEquals(9, tick(add, 4, 5));
        LogicCalculator big = new LogicCalculator();
        big.setConfig(new LogicCalculatorConfig(CalculatorMode.ADDITION, 3));
        assertEquals(15, tick(big, 10, 10, 10), "clamped to 15");
        LogicCalculator sub = new LogicCalculator();
        sub.setConfig(new LogicCalculatorConfig(CalculatorMode.SUBTRACTION, 3));
        assertEquals(6, tick(sub, 15, 4, 5));
        assertEquals(0, tick(sub, 3, 4, 5), "clamped to 0");
        assertEquals(10, new LogicCalculatorConfig(CalculatorMode.ADDITION, 99).inputs);
    }

    @Test
    void tFlipFlopTogglesOnRisingEdge() {
        TFlipFlop t = new TFlipFlop();
        Microchip chip = new Microchip();
        chip.addComponent(0, 0, t);
        MicrochipLogicTest.FakeWorld w = new MicrochipLogicTest.FakeWorld(chip);
        int[] in = {0, 6, 6, 0, 9, 9, 0, 0, 3};
        int[] expect = {0, 6, 6, 6, 0, 0, 0, 0, 3};
        for (int i = 0; i < in.length; i++) {
            t.processTick(w, new int[]{in[i]});
            assertEquals(expect[i], t.output(0), "tick " + i);
        }
        TFlipFlop loaded = (TFlipFlop) t.copy();
        assertEquals(3, loaded.output(0));
        assertTrue(loaded.lastInput());
        loaded.processTick(w, new int[]{3});
        assertEquals(3, loaded.output(0), "held input after load is not a new edge");
    }

    @Test
    void rsNorLatchSetsHoldsResets() {
        RSNORLatch l = new RSNORLatch();
        Microchip chip = new Microchip();
        chip.addComponent(0, 0, l);
        MicrochipLogicTest.FakeWorld w = new MicrochipLogicTest.FakeWorld(chip);
        int[][] in = {{0, 0}, {8, 0}, {0, 0}, {4, 0}, {0, 1}, {0, 0}, {12, 5}, {12, 0}};
        int[] expect = {0, 8, 8, 4, 0, 0, 0, 12};
        for (int i = 0; i < in.length; i++) {
            l.processTick(w, in[i]);
            assertEquals(expect[i], l.output(0), "tick " + i);
        }
        assertEquals(12, l.copy().output(0));
    }

    @Test
    void batteryDrivesAnOutputThroughTheChip() {
        Microchip chip = new Microchip();
        LogicBattery b = new LogicBattery();
        assertEquals(1, b.output(0), "default strength 1");
        int bs = chip.addComponent(0, 0, b).slot;
        LogicIO out = new LogicIO();
        out.setConfig(new LogicIOConfig(false, EnumFacing.EAST, 0, ComparisonMode.GREATER_THAN_OR_EQUAL_TO, false));
        int os = chip.addComponent(48, 0, out).slot;
        assertTrue(chip.connect(bs, 0, os, 0));
        MicrochipLogicTest.FakeWorld w = new MicrochipLogicTest.FakeWorld(chip);
        chip.tickLogic(w);
        assertEquals(1, (int) w.out.get(EnumFacing.EAST));
        b.setConfig(new LogicBatteryConfig(13));
        chip.tickLogic(w);
        assertEquals(13, (int) w.out.get(EnumFacing.EAST));

        Microchip loaded = new Microchip();
        loaded.readFromNBT(chip.writeToNBT());
        MicrochipLogicTest.FakeWorld w2 = new MicrochipLogicTest.FakeWorld(loaded);
        loaded.tickLogic(w2);
        assertEquals(13, (int) w2.out.get(EnumFacing.EAST));
    }

    @Test
    void configsRoundTripAndFieldsEdit() {
        LogicComparatorConfig c = LogicComparatorConfig.defaults().withMode(AccumulationMode.ANY).withSignalStrength(4)
                .withComparison(ComparisonMode.LESS_THAN_OR_EQUAL_TO).withOutputOverride(9).withInputs(6);
        NBTTagCompound t = new NBTTagCompound();
        c.writeToNBT(t);
        assertEquals(c, LogicComparatorConfig.read(t));
        assertEquals(LogicComparatorConfig.defaults(), LogicComparatorConfig.read(new NBTTagCompound()));
        assertEquals(LogicCalculatorConfig.defaults(), LogicCalculatorConfig.read(new NBTTagCompound()));
        assertEquals(1, LogicBatteryConfig.read(new NBTTagCompound()).signalStrength);

        assertEquals(5, c.fields().size());
        ConfigField inputs = c.fields().get(4);
        assertEquals(1, inputs.min);
        assertEquals(10, inputs.max);
        assertEquals(3, ((LogicComparatorConfig) inputs.set.apply(c, 3)).inputs);
        ConfigField mode = LogicCalculatorConfig.defaults().fields().get(0);
        assertEquals(CalculatorMode.SUBTRACTION, ((LogicCalculatorConfig) mode.set.apply(LogicCalculatorConfig.defaults(), 1)).mode);
        assertEquals(0, new TFlipFlop().config().fields().size());
        assertEquals(1, new LogicBatteryConfig(1).fields().size());
    }
}
