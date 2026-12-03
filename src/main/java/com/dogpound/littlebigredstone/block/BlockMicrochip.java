package com.dogpound.littlebigredstone.block;

import net.minecraft.block.Block;
import net.minecraft.block.ITileEntityProvider;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.NonNullList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

/** The Microchip block, in all 16 dye colours (metadata = colour, like wool). */
public class BlockMicrochip extends Block implements ITileEntityProvider {
    public static final PropertyEnum<EnumDyeColor> COLOR = PropertyEnum.create("color", EnumDyeColor.class);

    public BlockMicrochip() {
        super(Material.IRON);
        setHardness(1.5F);
        setResistance(6.0F);
        setSoundType(SoundType.METAL);
        setDefaultState(blockState.getBaseState().withProperty(COLOR, EnumDyeColor.WHITE));
    }

    @Override protected BlockStateContainer createBlockState() { return new BlockStateContainer(this, COLOR); }
    @Override public IBlockState getStateFromMeta(int meta) { return getDefaultState().withProperty(COLOR, EnumDyeColor.byMetadata(meta)); }
    @Override public int getMetaFromState(IBlockState state) { return state.getValue(COLOR).getMetadata(); }
    @Override public int damageDropped(IBlockState state) { return getMetaFromState(state); }

    @Override
    public void getSubBlocks(CreativeTabs tab, NonNullList<ItemStack> items) {
        for (EnumDyeColor c : EnumDyeColor.values()) items.add(new ItemStack(this, 1, c.getMetadata()));
    }

    @Override public TileEntity createNewTileEntity(World world, int meta) { return new TileMicrochip(); }

    @Override
    public void onBlockPlacedBy(World world, BlockPos pos, IBlockState state, EntityLivingBase placer, ItemStack stack) {
        TileEntity te = world.getTileEntity(pos);
        if (te instanceof TileMicrochip && placer != null) ((TileMicrochip) te).setPlacedBy(placer.getUniqueID());
        // a programmed floppy disk in the off hand installs itself on the new chip (like the original)
        if (!world.isRemote && te instanceof TileMicrochip && placer instanceof net.minecraft.entity.player.EntityPlayer) {
            ItemStack off = placer.getHeldItemOffhand();
            if (off.getItem() instanceof com.dogpound.littlebigredstone.item.ItemFloppyDisk
                    && com.dogpound.littlebigredstone.item.ItemFloppyDisk.program(off) != null)
                com.dogpound.littlebigredstone.item.ItemFloppyDisk.apply((net.minecraft.entity.player.EntityPlayer) placer, (TileMicrochip) te, off);
        }
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, net.minecraft.entity.player.EntityPlayer player,
                                    net.minecraft.util.EnumHand hand, EnumFacing facing, float hx, float hy, float hz) {
        ItemStack held = player.getHeldItem(hand);
        if (player.isSneaking() && held.getItem() == net.minecraft.init.Items.DYE) {      // sneak + dye = recolour the chip
            EnumDyeColor dye = EnumDyeColor.byDyeDamage(held.getMetadata());
            if (state.getValue(COLOR) != dye) {
                if (!world.isRemote) {
                    world.setBlockState(pos, state.withProperty(COLOR, dye), 3);
                    if (!player.capabilities.isCreativeMode) held.shrink(1);
                }
                return true;
            }
        }
        if (world.isRemote) com.dogpound.littlebigredstone.LittleBigRedstoneMod.proxyOpenMicrochip(pos);
        return true;
    }

    /** dropping the chip also drops every piece on it and one redstone bit per wire (same as the original) */
    @Override
    public void breakBlock(World world, BlockPos pos, IBlockState state) {
        TileEntity te = world.getTileEntity(pos);
        if (te instanceof TileMicrochip) {
            TileMicrochip chip = (TileMicrochip) te;
            chip.clearOutputs();
            for (com.dogpound.littlebigredstone.chip.LogicEntry e : chip.microchip().components()) {
                ItemStack piece = com.dogpound.littlebigredstone.item.ItemLogic.stackOf(e.component);   // keeps settings + colour
                if (!piece.isEmpty()) spawnAsEntity(world, pos, piece);
            }
            int wires = chip.microchip().wires().size();
            if (wires > 0) spawnAsEntity(world, pos, new ItemStack(com.dogpound.littlebigredstone.LBRItems.REDSTONE_BIT, wires));
            for (com.dogpound.littlebigredstone.stickynote.StickyNoteEntry n : chip.microchip().notes())   // sticky notes, text kept
                spawnAsEntity(world, pos, com.dogpound.littlebigredstone.stickynote.ItemStickyNote.of(n));
        }
        super.breakBlock(world, pos, state);
    }

    // ---- redstone ----
    @Override public boolean canProvidePower(IBlockState state) { return true; }

    @Override
    public boolean canConnectRedstone(IBlockState state, IBlockAccess world, BlockPos pos, EnumFacing side) {
        return side != null;
    }

    /** {@code side} = direction from the asking neighbour to this block, so the emitting face is its opposite */
    @Override
    public int getWeakPower(IBlockState state, IBlockAccess world, BlockPos pos, EnumFacing side) {
        TileEntity te = world.getTileEntity(pos);
        return te instanceof TileMicrochip ? ((TileMicrochip) te).getOutput(side.getOpposite(), false) : 0;
    }

    @Override
    public int getStrongPower(IBlockState state, IBlockAccess world, BlockPos pos, EnumFacing side) {
        TileEntity te = world.getTileEntity(pos);
        return te instanceof TileMicrochip ? ((TileMicrochip) te).getOutput(side.getOpposite(), true) : 0;
    }
}
