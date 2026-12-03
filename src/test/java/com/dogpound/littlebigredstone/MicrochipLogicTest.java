package com.dogpound.littlebigredstone;

import com.dogpound.littlebigredstone.chip.*;
import com.dogpound.littlebigredstone.logic.ComparisonMode;
import com.dogpound.littlebigredstone.logic.gate.GateConfig;
import com.dogpound.littlebigredstone.logic.gate.LogicGate;
import com.dogpound.littlebigredstone.logic.io.LogicIO;
import com.dogpound.littlebigredstone.logic.io.LogicIOConfig;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import org.junit.jupiter.api.Test;

import java.util.EnumMap;

import static org.junit.jupiter.api.Assertions.*;

/** North + south redstone -> AND gate -> east output, every input combination, plus a save/load round trip. */
class MicrochipLogicTest {

    static final class FakeWorld implements LogicContext {
        final EnumMap<EnumFacing, Integer> in = new EnumMap<>(EnumFacing.class), out = new EnumMap<>(EnumFacing.class);
        final Microchip chip;
        FakeWorld(Microchip chip) { this.chip = chip; }
        @Override public int getInputPower(EnumFacing side) { return in.getOrDefault(side, 0); }
        @Override public boolean setOutputPower(EnumFacing side, int p, boolean strong) {
            Integer old = out.put(side, p);
            return old == null || old != p;
        }
        @Override public void markDirty(LogicComponent c) {}
        @Override public LogicComponents components() { return chip.components(); }
    }

    static LogicIO io(boolean input, EnumFacing side) {
        LogicIO c = new LogicIO();
        c.setConfig(new LogicIOConfig(input, side, input ? 1 : 0, ComparisonMode.GREATER_THAN_OR_EQUAL_TO, false));
        return c;
    }

    static Microchip build() {
        Microchip chip = new Microchip();
        int n = chip.addComponent(0, 0, io(true, EnumFacing.NORTH)).slot;
        int s = chip.addComponent(0, 32, io(true, EnumFacing.SOUTH)).slot;
        LogicGate and = new LogicGate(LogicGate.Kind.AND);
        and.setConfig(((GateConfig) and.config()).withInputs(2));
        int a = chip.addComponent(48, 16, and).slot;
        int e = chip.addComponent(96, 16, io(false, EnumFacing.EAST)).slot;
        assertTrue(chip.connect(n, 0, a, 0));
        assertTrue(chip.connect(s, 0, a, 1));
        assertTrue(chip.connect(a, 0, e, 0));
        assertFalse(chip.connect(a, 0, a, 0), "no wire from a component to itself");
        return chip;
    }

    static int run(Microchip chip, int north, int south) {
        FakeWorld w = new FakeWorld(chip);
        w.in.put(EnumFacing.NORTH, north);
        w.in.put(EnumFacing.SOUTH, south);
        chip.tickLogic(w);       // order = inputs, gate, output: one tick is enough
        return w.out.getOrDefault(EnumFacing.EAST, 0);
    }

    @Test
    void andGateThroughTheChip() {
        Microchip chip = build();
        assertEquals(0, run(chip, 0, 0));
        assertEquals(0, run(chip, 15, 0));
        assertEquals(0, run(chip, 0, 9));
        assertEquals(12, run(chip, 12, 7), "AND passes the strongest input when all are on");
    }

    @Test
    void gateRules() {
        assertEquals(5, eval(LogicGate.Kind.OR, 0, 5, 2));
        assertEquals(5, eval(LogicGate.Kind.XOR, 5, 0, 0));
        assertEquals(0, eval(LogicGate.Kind.XOR, 5, 3, 0));
        assertEquals(1, eval(LogicGate.Kind.NAND, 5, 0));
        assertEquals(0, eval(LogicGate.Kind.NAND, 5, 3));
        assertEquals(1, eval(LogicGate.Kind.NOR, 0, 0));
        assertEquals(1, eval(LogicGate.Kind.NOT, 0));
        assertEquals(0, eval(LogicGate.Kind.NOT, 4));
    }

    static int eval(LogicGate.Kind k, int... in) {
        Microchip chip = new Microchip();
        LogicGate g = new LogicGate(k);
        if (k != LogicGate.Kind.NOT) g.setConfig(((GateConfig) g.config()).withInputs(in.length));
        chip.addComponent(0, 0, g);
        g.processTick(new FakeWorld(chip), in);
        return g.output(0);
    }

    @Test
    void saveAndLoad() {
        Microchip chip = build();
        NBTTagCompound saved = chip.writeToNBT();
        Microchip loaded = new Microchip();
        loaded.readFromNBT(saved);
        assertEquals(4, loaded.components().size());
        assertEquals(3, loaded.wires().size());
        assertEquals(12, run(loaded, 12, 7));
        assertEquals(0, run(loaded, 12, 0));
    }

    @Test
    void inputAndOutputOnTheSameSideIsInvalid() {
        Microchip chip = new Microchip();
        chip.addComponent(0, 0, io(true, EnumFacing.UP));
        LogicIO out = io(false, EnumFacing.UP);
        chip.addComponent(0, 32, out);
        assertFalse(out.isConfigValid());
    }
}
