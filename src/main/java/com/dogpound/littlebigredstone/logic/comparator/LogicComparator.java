package com.dogpound.littlebigredstone.logic.comparator;

import com.dogpound.littlebigredstone.chip.LogicComponent;
import com.dogpound.littlebigredstone.chip.LogicContext;
import com.dogpound.littlebigredstone.chip.LogicType;
import net.minecraft.nbt.NBTTagCompound;

/**
 * Compares its inputs against the set signal strength (or, when that is 0 = pass, against input 0).
 * ALL: every compared input must match; ANY: at least one. Output when matching = output override, or the
 * value compared against when the override is 0 (pass). Same behaviour as Little Big Redstone's LogicComparator (Swedz, MIT).
 */
public final class LogicComparator extends LogicComponent {
    public static final LogicType TYPE = new LogicType("comparator", "Comparator", '=', LogicComparator::new,
            LogicComparatorConfig::defaults, LogicComparatorConfig::read);

    private int outputState;

    public LogicComparator() { super(TYPE); }

    @Override public LogicType type() { return TYPE; }

    public LogicComparatorConfig comparatorConfig() { return (LogicComparatorConfig) config; }

    @Override
    protected void processTickInternal(LogicContext context, int[] inputs) {
        LogicComparatorConfig c = comparatorConfig();
        int before = outputState;
        boolean isPass = c.signalStrength == 0;
        int against = isPass ? inputs[0] : c.signalStrength;
        boolean matches = c.mode == AccumulationMode.ALL;
        for (int i = isPass ? 1 : 0; i < inputs.length; i++) {
            if (c.signalComparison.test(inputs[i], against)) {
                if (c.mode == AccumulationMode.ANY) { matches = true; break; }
            } else if (c.mode == AccumulationMode.ALL) { matches = false; break; }
        }
        outputState = matches ? (c.outputOverride > 0 ? c.outputOverride : against) : 0;
        if (outputState != before) context.markDirty(this);
    }

    @Override public int output(int index) { return outputState; }

    @Override protected void writeState(NBTTagCompound tag) { tag.setByte("out", (byte) outputState); }
    @Override protected void readState(NBTTagCompound tag) { outputState = tag.getByte("out"); }
}
