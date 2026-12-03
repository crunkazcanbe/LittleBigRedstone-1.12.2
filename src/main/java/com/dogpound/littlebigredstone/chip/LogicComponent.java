package com.dogpound.littlebigredstone.chip;

import net.minecraft.nbt.NBTTagCompound;

/**
 * One logic piece on a microchip (gate, IO, latch...). Signals are redstone strengths 0-15.
 * Ported from Little Big Redstone (Swedz, MIT); colour = dye metadata 0-15 or -1 for none.
 */
public abstract class LogicComponent {
    protected LogicConfig config;
    private Boolean configValid;
    protected int color = -1;

    /** the type is passed in (not read via type()) because subclass fields are not set yet during this constructor */
    protected LogicComponent(LogicType type) {
        this.config = type.defaultConfig();
    }

    public abstract LogicType type();

    public final LogicConfig config() { return config; }

    public final void setConfig(LogicConfig config) {
        this.config = config;
        configValid = null;
    }

    public final boolean isConfigValid() { return configValid == null || configValid; }

    public final void updateConfigValidState(LogicComponents components) {
        configValid = config.checkValid(components);
    }

    public final int color() { return color; }
    public final void setColor(int color) { this.color = color < 0 || color > 15 ? -1 : color; }

    public final int inputPorts() { return config.inputPorts(); }
    public final int outputPorts() { return config.outputPorts(); }
    public final LogicGridSize size() { return config.size(); }

    protected abstract void processTickInternal(LogicContext context, int[] inputs);

    public final void processTick(LogicContext context, int[] inputs) {
        if (inputs.length != inputPorts())
            throw new IllegalStateException("Mismatching logic component input sizes: expected " + inputPorts() + " but got " + inputs.length);
        if (configValid == null) configValid = config.checkValid(context.components());
        if (isConfigValid()) processTickInternal(context, inputs);
    }

    public abstract int output(int index);

    /** icon file in textures/logic/ (states/modes may pick another, e.g. latch on/off) */
    public String iconName() { return type().id; }

    /** runtime state (outputs, latch memory...) - the config + colour are saved by the caller */
    protected abstract void writeState(NBTTagCompound tag);
    protected abstract void readState(NBTTagCompound tag);

    public final NBTTagCompound writeToNBT() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("type", type().id);
        NBTTagCompound c = new NBTTagCompound();
        config.writeToNBT(c);
        tag.setTag("config", c);
        if (color >= 0) tag.setByte("color", (byte) color);
        writeState(tag);
        return tag;
    }

    /** a fresh component from saved NBT, or null if the type is unknown (removed / newer version) */
    public static LogicComponent fromNBT(NBTTagCompound tag) {
        LogicType type = LogicTypes.get(tag.getString("type"));
        if (type == null) return null;
        LogicComponent c = type.create();
        c.setConfig(type.readConfig(tag.getCompoundTag("config")));
        c.setColor(tag.hasKey("color") ? tag.getByte("color") : -1);
        c.readState(tag);
        return c;
    }

    public final LogicComponent copy() {
        return fromNBT(writeToNBT());
    }
}
