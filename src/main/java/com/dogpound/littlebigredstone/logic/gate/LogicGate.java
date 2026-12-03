package com.dogpound.littlebigredstone.logic.gate;

import com.dogpound.littlebigredstone.chip.LogicComponent;
import com.dogpound.littlebigredstone.chip.LogicContext;
import com.dogpound.littlebigredstone.chip.LogicType;
import com.dogpound.littlebigredstone.chip.LogicTypes;
import net.minecraft.nbt.NBTTagCompound;

/**
 * AND / OR / XOR / NAND / NOR / NOT. Same rules as Little Big Redstone (Swedz, MIT):
 * AND = strongest input if all are on, OR = strongest input, XOR = strongest if an odd number are on,
 * NAND / NOR / NOT = 1 or 0.
 */
public final class LogicGate extends LogicComponent {
    public enum Kind { AND, OR, XOR, NAND, NOR, NOT }

    private final Kind kind;
    private int outputState;

    public LogicGate(Kind kind) {
        super(LogicTypes.gate(kind));
        this.kind = kind;
    }

    @Override public LogicType type() { return LogicTypes.gate(kind); }

    public Kind kind() { return kind; }

    static int evaluate(Kind kind, int[] in) {
        int greatest = 0, on = 0;
        for (int v : in) {
            if (v > 0) on++;
            if (v > greatest) greatest = v;
        }
        switch (kind) {
            case AND:  return on == in.length ? greatest : 0;
            case OR:   return greatest;
            case XOR:  return on % 2 != 0 ? greatest : 0;
            case NAND: return on == in.length ? 0 : 1;
            case NOR:  return on > 0 ? 0 : 1;
            case NOT:  return in[0] == 0 ? 1 : 0;
            default:   return 0;
        }
    }

    @Override
    protected void processTickInternal(LogicContext context, int[] inputs) {
        int before = outputState;
        outputState = evaluate(kind, inputs);
        if (outputState != before) context.markDirty(this);
    }

    @Override public int output(int index) { return outputState; }

    @Override protected void writeState(NBTTagCompound tag) { tag.setByte("out", (byte) outputState); }
    @Override protected void readState(NBTTagCompound tag) { outputState = tag.getByte("out"); }
}
