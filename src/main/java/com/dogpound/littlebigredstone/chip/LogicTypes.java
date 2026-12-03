package com.dogpound.littlebigredstone.chip;

import com.dogpound.littlebigredstone.logic.gate.GateConfig;
import com.dogpound.littlebigredstone.logic.gate.LogicGate;
import com.dogpound.littlebigredstone.logic.io.LogicIO;
import com.dogpound.littlebigredstone.logic.io.LogicIOConfig;

import java.util.*;

/** Every logic component type, by id. Ported from Little Big Redstone's LBRLogicTypes (Swedz, MIT). */
public final class LogicTypes {
    private static final Map<String, LogicType> BY_ID = new LinkedHashMap<>();
    private static final EnumMap<LogicGate.Kind, LogicType> GATES = new EnumMap<>(LogicGate.Kind.class);

    // same order as the original's LBRLogicTypes (palette + creative tab follow it)
    public static final LogicType DEBUGGER = register(com.dogpound.littlebigredstone.logic.debug.LogicDebugger.TYPE);
    public static final LogicType IO = register(new LogicType("io", "I/O Port", 'I', LogicIO::new, LogicIOConfig::defaults, LogicIOConfig::read));
    public static final LogicType READER = register(com.dogpound.littlebigredstone.logic.reader.LogicReader.TYPE);
    public static final LogicType TAG = register(com.dogpound.littlebigredstone.logic.tag.LogicTag.TYPE);
    public static final LogicType BATTERY = register(com.dogpound.littlebigredstone.logic.battery.LogicBattery.TYPE);

    static {
        gateType(LogicGate.Kind.NOT, "NOT Gate", '!');
        gateType(LogicGate.Kind.AND, "AND Gate", '&');
        gateType(LogicGate.Kind.NAND, "NAND Gate", 'A');
        gateType(LogicGate.Kind.OR, "OR Gate", '|');
        gateType(LogicGate.Kind.NOR, "NOR Gate", 'O');
        gateType(LogicGate.Kind.XOR, "XOR Gate", '^');
    }

    public static final LogicType SEQUENCER = register(com.dogpound.littlebigredstone.logic.sequencer.LogicSequencer.TYPE);
    public static final LogicType PULSE_THROTTLER = register(com.dogpound.littlebigredstone.logic.pulse.PulseThrottler.TYPE);
    public static final LogicType SELECTOR = register(com.dogpound.littlebigredstone.logic.selector.LogicSelector.TYPE);
    public static final LogicType RANDOMIZER = register(com.dogpound.littlebigredstone.logic.randomizer.LogicRandomizer.TYPE);
    public static final LogicType COMPARATOR = register(com.dogpound.littlebigredstone.logic.comparator.LogicComparator.TYPE);
    public static final LogicType CALCULATOR = register(com.dogpound.littlebigredstone.logic.calculator.LogicCalculator.TYPE);
    public static final LogicType T_FLIP_FLOP = register(com.dogpound.littlebigredstone.logic.latch.TFlipFlop.TYPE);
    public static final LogicType RS_NOR_LATCH = register(com.dogpound.littlebigredstone.logic.latch.RSNORLatch.TYPE);

    private static void gateType(LogicGate.Kind kind, String name, char symbol) {
        String id = kind.name().toLowerCase(Locale.ROOT) + "_gate";
        boolean single = kind == LogicGate.Kind.NOT;
        LogicType[] self = new LogicType[1];
        self[0] = register(new LogicType(id, name, symbol, () -> new LogicGate(kind),
                () -> single ? GateConfig.single(self[0]) : GateConfig.multi(self[0]),
                tag -> single ? GateConfig.single(self[0]) : GateConfig.multi(self[0]).withInputs(tag.hasKey("inputs") ? tag.getByte("inputs") : 2)));
        GATES.put(kind, self[0]);
    }

    private static LogicType register(LogicType t) {
        BY_ID.put(t.id, t);
        return t;
    }

    public static LogicType gate(LogicGate.Kind kind) { return GATES.get(kind); }
    public static LogicType get(String id) { return BY_ID.get(id); }
    public static Collection<LogicType> all() { return Collections.unmodifiableCollection(BY_ID.values()); }

    private LogicTypes() {}
}
