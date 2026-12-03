package com.dogpound.littlebigredstone;

import com.dogpound.littlebigredstone.chip.LogicType;
import com.dogpound.littlebigredstone.chip.LogicTypes;
import com.dogpound.littlebigredstone.item.ItemLogic;
import com.dogpound.littlebigredstone.logic.gate.LogicGate;
import net.minecraft.item.Item;

import java.util.LinkedHashMap;
import java.util.Map;

/** Items: redstone bit (wires), circuit board (crafting), one item per logic component type. */
public final class LBRItems {
    public static Item REDSTONE_BIT, CIRCUIT_BOARD, FLOPPY_DISK, LOGIC_ARRAY;
    public static final Map<LogicType, ItemLogic> LOGIC = new LinkedHashMap<>();

    /** tooltip help per type (same meaning as the original's help lines) */
    static String help(LogicType t) {
        if (t == LogicTypes.IO) return "Reads or sends redstone on one side of the microchip";
        if (t == LogicTypes.gate(LogicGate.Kind.AND)) return "On when ALL inputs are on (passes the strongest)";
        if (t == LogicTypes.gate(LogicGate.Kind.OR)) return "On when ANY input is on (passes the strongest)";
        if (t == LogicTypes.gate(LogicGate.Kind.XOR)) return "On when an ODD number of inputs are on";
        if (t == LogicTypes.gate(LogicGate.Kind.NAND)) return "Off only when ALL inputs are on";
        if (t == LogicTypes.gate(LogicGate.Kind.NOR)) return "On only when NO input is on";
        if (t == LogicTypes.gate(LogicGate.Kind.NOT)) return "Flips its input: on <-> off";
        if (t == LogicTypes.DEBUGGER) return "Debug mode: the editor shows each piece's slot number and tick order";
        if (t == LogicTypes.READER) return "ON when the block it faces is filled past the set amount (items, fluid, energy or comparator signal)";
        if (t == LogicTypes.TAG) return "Wireless: sensors turn ON when enough emitters with the same label are ON, anywhere in the world";
        if (t == LogicTypes.BATTERY) return "Always outputs the set signal strength";
        if (t == LogicTypes.SEQUENCER) return "Delays the output signal by the set delay";
        if (t == LogicTypes.PULSE_THROTTLER) return "Turns an input into an output pulse of the set length (or ON while the input is ON)";
        if (t == LogicTypes.SELECTOR) return "One output is ON at a time; inputs step or pick which one";
        if (t == LogicTypes.RANDOMIZER) return "While the input is ON, a random output is ON the set percent of the time";
        if (t == LogicTypes.COMPARATOR) return "ON when any/all inputs pass the comparison; outputs the override or compared strength";
        if (t == LogicTypes.CALCULATOR) return "Adds or subtracts the input strengths";
        if (t == LogicTypes.T_FLIP_FLOP) return "Each time the input turns ON, the output flips";
        if (t == LogicTypes.RS_NOR_LATCH) return "S turns the output ON and keeps it ON until R is ON";
        return t.englishName;
    }

    static ItemLogic logicItem(LogicType t) {
        ItemLogic i = new ItemLogic(t, help(t));
        LOGIC.put(t, i);
        return i;
    }

    public static ItemLogic of(LogicType t) { return LOGIC.get(t); }

    private LBRItems() {}
}
