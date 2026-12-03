package com.dogpound.littlebigredstone.logic.reader;

import com.dogpound.littlebigredstone.chip.LogicComponent;
import com.dogpound.littlebigredstone.chip.LogicContext;
import com.dogpound.littlebigredstone.chip.LogicType;
import net.minecraft.block.state.IBlockState;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.energy.CapabilityEnergy;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidTankProperties;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;

/**
 * Reads the block next to the microchip on one side.
 * Item / fluid / energy: ON (1) if the fill (absolute amount, or fraction of capacity for "N%") passes the comparison.
 * Comparator: the block's comparator signal if it passes the comparison against the signal threshold, else 0.
 * Same behaviour as Little Big Redstone's LogicReader (Swedz, MIT).
 */
public final class LogicReader extends LogicComponent {
    public static final LogicType TYPE = new LogicType("reader", "Reader", 'R', LogicReader::new,
            LogicReaderConfig::defaults, LogicReaderConfig::read);

    private int outputState;

    public LogicReader() { super(TYPE); }

    @Override public LogicType type() { return TYPE; }

    public LogicReaderConfig readerConfig() { return (LogicReaderConfig) config; }

    @Override
    protected void processTickInternal(LogicContext context, int[] inputs) {
        LogicReaderConfig c = readerConfig();
        int before = outputState;
        boolean pct = c.fillThreshold.isPercentage();
        double fill = 0;
        double against = pct ? c.fillThreshold.percentage.doubleValue() : c.fillThreshold.number.doubleValue();
        int signal = 0;

        World world = context.world();
        BlockPos pos = context.pos();
        if (world != null && pos != null && !world.isRemote) {
            BlockPos at = pos.offset(c.direction);
            EnumFacing face = c.direction.getOpposite();
            if (world.isBlockLoaded(at)) {
                switch (c.mode) {
                    case ITEM: {
                        IItemHandler h = cap(world, at, CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, face);
                        if (h != null) {
                            long total = 0;
                            float filledSlots = 0;
                            int slots = h.getSlots();
                            for (int s = 0; s < slots; s++) {
                                ItemStack stack = h.getStackInSlot(s);
                                if (!stack.isEmpty()) {
                                    int amount = stack.getCount();
                                    int max = Math.max(stack.getMaxStackSize(), h.getSlotLimit(s));
                                    total += amount;
                                    filledSlots += amount / (float) max;
                                }
                            }
                            fill = pct ? (double) filledSlots / slots : total;
                        }
                        break;
                    }
                    case FLUID: {
                        IFluidHandler h = cap(world, at, CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, face);
                        if (h != null) {
                            long total = 0;
                            float filledTanks = 0;
                            IFluidTankProperties[] tanks = h.getTankProperties();
                            int count = tanks == null ? 0 : tanks.length;
                            for (int t = 0; t < count; t++) {
                                FluidStack fs = tanks[t].getContents();
                                if (fs != null && fs.amount > 0) {
                                    total += fs.amount;
                                    filledTanks += fs.amount / (float) tanks[t].getCapacity();
                                }
                            }
                            fill = pct ? (double) filledTanks / count : total;
                        }
                        break;
                    }
                    case ENERGY: {
                        IEnergyStorage h = cap(world, at, CapabilityEnergy.ENERGY, face);
                        if (h != null) {
                            long total = h.getEnergyStored(), max = h.getMaxEnergyStored();
                            fill = pct ? (double) total / max : total;
                        }
                        break;
                    }
                    default: {
                        IBlockState state = world.getBlockState(at);
                        if (state.hasComparatorInputOverride()) signal = state.getComparatorInputOverride(world, at);
                    }
                }
            }
        }

        outputState = c.mode.readsSignal
                ? (c.comparison.test(signal, c.signalThreshold) ? signal : 0)
                : (c.comparison.test(fill, against) ? 1 : 0);
        if (outputState != before) context.markDirty(this);
    }

    private static <T> T cap(World world, BlockPos at, Capability<T> cap, EnumFacing face) {
        TileEntity te = world.getTileEntity(at);
        return te != null && te.hasCapability(cap, face) ? te.getCapability(cap, face) : null;
    }

    @Override public int output(int index) { return outputState; }

    @Override protected void writeState(NBTTagCompound tag) { tag.setByte("out", (byte) outputState); }
    @Override protected void readState(NBTTagCompound tag) { outputState = tag.getByte("out"); }
}
