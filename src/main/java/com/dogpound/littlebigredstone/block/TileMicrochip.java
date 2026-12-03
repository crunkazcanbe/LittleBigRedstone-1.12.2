package com.dogpound.littlebigredstone.block;

import com.dogpound.littlebigredstone.chip.*;
import com.dogpound.littlebigredstone.logic.io.LogicIO;
import com.dogpound.littlebigredstone.logic.io.LogicIOConfig;
import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ITickable;
import net.minecraft.util.math.BlockPos;

import java.util.UUID;

/**
 * Runs a microchip's circuit every tick and connects it to redstone on each side.
 * Redstone rules follow Little Big Redstone's RedstoneAwareness (Swedz, MIT): inputs are read each tick, several
 * outputs on one side -> the strongest wins, neighbours are only updated when a side's output really changes.
 */
public class TileMicrochip extends TileEntity implements ITickable, LogicContext {
    private final Microchip microchip = new Microchip();
    private UUID placedBy;
    private boolean syncWanted;
    private long lastSync;

    private final int[] inputPower = new int[6];
    private final int[] outputPower = new int[6];        // what the block currently emits
    private int[] outputEvaluated = new int[6];          // collected during this tick
    private final boolean[] outputStrong = new boolean[6];
    private final boolean[] outputSides = new boolean[6];
    private final boolean[] inputSides = new boolean[6];

    public Microchip microchip() { return microchip; }

    /** replace the whole circuit (floppy disk install) and push it to clients */
    public void loadProgram(NBTTagCompound program) {
        clearOutputs();
        microchip.readFromNBT(program);
        microchip.markDirty();
        markDirty();
        syncWanted = true;
    }
    public void setPlacedBy(UUID id) { placedBy = id; markDirty(); }
    public UUID placedBy() { return placedBy; }

    /** which sides have an input / output IO (first IO on a side wins, like the original) */
    private void loadSides() {
        java.util.Arrays.fill(inputSides, false);
        java.util.Arrays.fill(outputSides, false);
        java.util.Arrays.fill(outputStrong, false);
        for (LogicEntry e : microchip.components()) {
            if (!(e.component instanceof LogicIO)) continue;
            LogicIOConfig c = ((LogicIO) e.component).ioConfig();
            int i = c.direction.getIndex();
            if (inputSides[i] || outputSides[i]) continue;
            if (c.input) inputSides[i] = true;
            else { outputSides[i] = true; outputStrong[i] = c.strongPower; }
        }
    }

    @Override
    public void update() {
        if (world == null || world.isRemote) return;
        if (microchip.isDirty()) {
            loadSides();
            microchip.markClean();
            markDirty();
        }
        for (EnumFacing f : EnumFacing.VALUES) {
            int i = f.getIndex();
            inputPower[i] = inputSides[i] && !outputSides[i] ? world.getRedstonePower(pos.offset(f), f) : 0;
        }
        outputEvaluated = new int[6];
        int dim = world.provider.getDimension();
        com.dogpound.littlebigredstone.logic.tag.TagSystem.preTick(dim, pos);
        microchip.tickLogic(this);
        com.dogpound.littlebigredstone.logic.tag.TagSystem.postTick(dim, pos, placedBy);

        boolean changed = false;
        for (EnumFacing f : EnumFacing.VALUES) {
            int i = f.getIndex();
            int v = outputSides[i] ? outputEvaluated[i] : 0;
            if (v != outputPower[i]) {
                outputPower[i] = v;
                changed = true;
                notifyOutput(f);
            }
        }
        if (changed) { markDirty(); syncWanted = true; }
        // live signals for open editor screens: at most every 2 ticks, only when something changed
        if (syncWanted && world.getTotalWorldTime() - lastSync >= 2) {
            syncWanted = false;
            lastSync = world.getTotalWorldTime();
            IBlockState s = world.getBlockState(pos);
            world.notifyBlockUpdate(pos, s, s, 2);
        }
    }

    private void notifyOutput(EnumFacing f) {
        IBlockState state = world.getBlockState(pos);
        world.neighborChanged(pos.offset(f), state.getBlock(), pos);
        if (outputStrong[f.getIndex()]) world.notifyNeighborsOfStateExcept(pos.offset(f), state.getBlock(), f.getOpposite());
    }

    /** all outputs off + neighbours told (block broken / chip cleared) */
    public void clearOutputs() {
        for (EnumFacing f : EnumFacing.VALUES) {
            if (outputPower[f.getIndex()] > 0) {
                outputPower[f.getIndex()] = 0;
                if (world != null) notifyOutput(f);
            }
        }
    }

    /** power emitted toward {@code towards} (the side of this block that faces the neighbour) */
    public int getOutput(EnumFacing towards, boolean strongOnly) {
        int i = towards.getIndex();
        if (strongOnly && !outputStrong[i]) return 0;
        return outputPower[i];
    }

    // ---- LogicContext ----
    @Override public int getInputPower(EnumFacing side) { return inputPower[side.getIndex()]; }

    @Override public boolean setOutputPower(EnumFacing side, int power, boolean strong) {
        int i = side.getIndex();
        if (power > outputEvaluated[i]) {
            outputEvaluated[i] = power;
            return true;
        }
        return false;
    }

    @Override public void markDirty(LogicComponent component) { markDirty(); syncWanted = true; }
    @Override public LogicComponents components() { return microchip.components(); }
    @Override public boolean isDebug() { return com.dogpound.littlebigredstone.logic.debug.LogicDebugger.isDebug(microchip.components()); }

    // tags stop emitting when the chip is broken or unloaded (the original's setRemoved)
    @Override public void invalidate() { super.invalidate(); stopTags(); }
    @Override public void onChunkUnload() { super.onChunkUnload(); stopTags(); }
    private void stopTags() {
        if (world != null && !world.isRemote)
            com.dogpound.littlebigredstone.logic.tag.TagSystem.removed(world.provider.getDimension(), pos, placedBy);
    }
    @Override public net.minecraft.world.World world() { return world; }
    @Override public BlockPos pos() { return pos; }

    // ---- saving + client sync ----
    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setTag("microchip", microchip.writeToNBT());
        tag.setIntArray("out", outputPower);
        if (placedBy != null) tag.setUniqueId("placedBy", placedBy);
        return tag;
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        microchip.readFromNBT(tag.getCompoundTag("microchip"));
        int[] out = tag.getIntArray("out");
        if (out.length == 6) System.arraycopy(out, 0, outputPower, 0, 6);
        placedBy = tag.hasUniqueId("placedBy") ? tag.getUniqueId("placedBy") : null;
        loadSides();
    }

    @Override public NBTTagCompound getUpdateTag() { return writeToNBT(new NBTTagCompound()); }
    @Override public SPacketUpdateTileEntity getUpdatePacket() { return new SPacketUpdateTileEntity(pos, 0, getUpdateTag()); }
    @Override public void onDataPacket(NetworkManager net, SPacketUpdateTileEntity pkt) { readFromNBT(pkt.getNbtCompound()); }

    @Override
    public boolean shouldRefresh(net.minecraft.world.World w, BlockPos p, IBlockState oldState, IBlockState newState) {
        return oldState.getBlock() != newState.getBlock();      // dyeing the chip (meta change) keeps the circuit
    }
}
