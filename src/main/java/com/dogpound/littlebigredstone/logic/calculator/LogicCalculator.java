package com.dogpound.littlebigredstone.logic.calculator;

import com.dogpound.littlebigredstone.chip.LogicComponent;
import com.dogpound.littlebigredstone.chip.LogicContext;
import com.dogpound.littlebigredstone.chip.LogicType;
import net.minecraft.nbt.NBTTagCompound;

/**
 * Output = input 0 plus (or minus) every other input, clamped to 0-15.
 * Same behaviour as Little Big Redstone's LogicCalculator (Swedz, MIT).
 */
public final class LogicCalculator extends LogicComponent {
    public static final LogicType TYPE = new LogicType("calculator", "Calculator", '+', LogicCalculator::new,
            LogicCalculatorConfig::defaults, LogicCalculatorConfig::read);

    private int outputState;

    public LogicCalculator() { super(TYPE); }

    @Override public LogicType type() { return TYPE; }

    public LogicCalculatorConfig calculatorConfig() { return (LogicCalculatorConfig) config; }

    @Override
    protected void processTickInternal(LogicContext context, int[] inputs) {
        CalculatorMode mode = calculatorConfig().mode;
        int before = outputState;
        int total = inputs[0];
        for (int i = 1; i < inputs.length; i++) total += mode == CalculatorMode.ADDITION ? inputs[i] : -inputs[i];
        outputState = Math.max(0, Math.min(15, total));
        if (outputState != before) context.markDirty(this);
    }

    @Override public int output(int index) { return outputState; }

    @Override public String iconName() { return "calculator_" + calculatorConfig().mode.textureKey(); }

    @Override protected void writeState(NBTTagCompound tag) { tag.setByte("out", (byte) outputState); }
    @Override protected void readState(NBTTagCompound tag) { outputState = tag.getByte("out"); }
}
