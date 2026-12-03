package com.dogpound.littlebigredstone.logic.battery;

import com.dogpound.littlebigredstone.chip.LogicComponent;
import com.dogpound.littlebigredstone.chip.LogicContext;
import com.dogpound.littlebigredstone.chip.LogicType;
import net.minecraft.nbt.NBTTagCompound;

/** Constant source: output is always the configured signal strength. Same as Little Big Redstone's LogicBattery (Swedz, MIT). */
public final class LogicBattery extends LogicComponent {
    public static final LogicType TYPE = new LogicType("battery", "Battery", 'B', LogicBattery::new,
            LogicBatteryConfig::defaults, LogicBatteryConfig::read);

    public LogicBattery() { super(TYPE); }

    @Override public LogicType type() { return TYPE; }

    @Override protected void processTickInternal(LogicContext context, int[] inputs) {}

    @Override public int output(int index) { return ((LogicBatteryConfig) config).signalStrength; }

    @Override protected void writeState(NBTTagCompound tag) {}
    @Override protected void readState(NBTTagCompound tag) {}
}
