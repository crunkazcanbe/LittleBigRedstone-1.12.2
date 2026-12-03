package com.dogpound.littlebigredstone.logic.selector;

import com.dogpound.littlebigredstone.chip.LogicComponent;
import com.dogpound.littlebigredstone.chip.LogicContext;
import com.dogpound.littlebigredstone.chip.LogicType;
import net.minecraft.nbt.NBTTagCompound;

/**
 * One output is ON at a time; which one moves per the mode. Output = last input strength (pass signal) or the
 * 1-based port number. Same tick logic as Little Big Redstone's LogicSelector (Swedz, MIT).
 */
public final class LogicSelector extends LogicComponent {
    public static final LogicType TYPE = new LogicType("selector", "Selector", '>',
            LogicSelector::new, LogicSelectorConfig::defaults, LogicSelectorConfig::read);

    private int selected, outputState;

    public LogicSelector() { super(TYPE); }

    @Override public LogicType type() { return TYPE; }

    public int selected() { return selected; }

    @Override
    protected void processTickInternal(LogicContext context, int[] inputs) {
        LogicSelectorConfig c = (LogicSelectorConfig) config;
        int originalSelected = selected, originalOutputState = outputState;

        if (c.mode == LogicSelectorMode.COUNTER) {
            boolean decrement = inputs[0] > 0, increment = inputs[1] > 0;
            int newSelected = selected;
            if (decrement) {
                newSelected--;
                if (newSelected < 0) newSelected = c.outputPorts() - 1;
            }
            if (increment) {
                newSelected++;
                if (newSelected >= c.outputPorts()) newSelected = 0;
            }
            if (decrement || increment) {
                selected = newSelected;
                outputState = Math.max(inputs[0], inputs[1]);
            }
        } else if (c.mode == LogicSelectorMode.SETTER) {
            for (int index = inputs.length - 1; index >= 0; index--) {
                if (inputs[index] > 0) {
                    selected = index;
                    outputState = inputs[index];
                    break;
                }
            }
        }

        if (selected != originalSelected || outputState != originalOutputState) context.markDirty(this);
    }

    @Override public int output(int index) {
        return index == selected ? (((LogicSelectorConfig) config).passSignal ? outputState : index + 1) : 0;
    }

    @Override protected void writeState(NBTTagCompound tag) {
        tag.setInteger("selected", selected);
        tag.setInteger("output", outputState);
    }

    @Override protected void readState(NBTTagCompound tag) {
        selected = tag.getInteger("selected");
        outputState = tag.getInteger("output");
    }
}
