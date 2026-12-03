package com.dogpound.littlebigredstone.item;

import com.dogpound.littlebigredstone.block.TileMicrochip;
import com.dogpound.littlebigredstone.chip.Microchip;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Floppy disk (16 colours): sneak + right-click a microchip = save its circuit, right-click another = install it
 * (pieces paid from your inventory), sneak + right-click the air = wipe. Holding a programmed disk in the off hand
 * while placing a microchip installs it straight away. Same controls as the original.
 */
public class ItemFloppyDisk extends Item {
    public static final String KEY = "program", NAME = "program_name";
    /** like the original's FloppyDiskProgramName: letters, digits and _, at most 32 */
    public static final int NAME_MAX = 32;

    public static boolean validName(String n) { return n != null && !n.isEmpty() && n.length() <= NAME_MAX && n.matches("[a-zA-Z0-9_]*"); }

    public static String name(ItemStack s) {
        return s.hasTagCompound() && s.getTagCompound().hasKey(NAME) ? s.getTagCompound().getString(NAME) : null;
    }

    public static void setName(ItemStack s, String name) {
        if (!s.hasTagCompound()) s.setTagCompound(new NBTTagCompound());
        if (name == null) s.getTagCompound().removeTag(NAME);
        else s.getTagCompound().setString(NAME, name);
    }

    public static void setProgram(ItemStack s, NBTTagCompound program, String name) {
        if (!s.hasTagCompound()) s.setTagCompound(new NBTTagCompound());
        s.getTagCompound().setTag(KEY, program);
        setName(s, name);
    }

    public ItemFloppyDisk() {
        setMaxStackSize(1);
        setHasSubtypes(true);
        setMaxDamage(0);
    }

    @Override
    public String getTranslationKey(ItemStack stack) {
        return super.getTranslationKey() + "." + EnumDyeColor.byMetadata(stack.getMetadata()).getTranslationKey();
    }

    @Override
    public void getSubItems(CreativeTabs tab, net.minecraft.util.NonNullList<ItemStack> items) {
        if (isInCreativeTab(tab)) for (EnumDyeColor c : EnumDyeColor.values()) items.add(new ItemStack(this, 1, c.getMetadata()));
    }

    public static NBTTagCompound program(ItemStack s) {
        return s.hasTagCompound() && s.getTagCompound().hasKey(KEY) ? s.getTagCompound().getCompoundTag(KEY) : null;
    }

    @Override
    public EnumActionResult onItemUseFirst(EntityPlayer player, World world, BlockPos pos, EnumFacing side, float hx, float hy, float hz, EnumHand hand) {
        TileEntity te = world.getTileEntity(pos);
        if (!(te instanceof TileMicrochip)) return EnumActionResult.PASS;
        if (world.isRemote) return EnumActionResult.SUCCESS;
        ItemStack stack = player.getHeldItem(hand);
        TileMicrochip tile = (TileMicrochip) te;
        if (player.isSneaking()) {
            setProgram(stack, tile.microchip().writeToNBT(), null);
            say(player, "§aSaved the circuit to the disk");
        } else if (program(stack) != null && !player.getCooldownTracker().hasCooldown(this)) {
            apply(player, tile, stack);
            player.getCooldownTracker().setCooldown(this, 20);
        }
        return EnumActionResult.SUCCESS;
    }

    public static void apply(EntityPlayer player, TileMicrochip tile, ItemStack disk) {
        if (tile.placedBy() == null) tile.setPlacedBy(player.getUniqueID());
        String missing = ProgramInstaller.install(player, tile, program(disk));
        say(player, missing == null ? "§aInstalled the circuit" : "§cMissing items: " + missing);
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
        ItemStack stack = player.getHeldItem(hand);
        if (player.isSneaking() && program(stack) != null) {
            if (!world.isRemote) {
                stack.getTagCompound().removeTag(KEY);
                stack.getTagCompound().removeTag(NAME);
                say(player, "Wiped the disk");
            }
            return new ActionResult<>(EnumActionResult.SUCCESS, stack);
        }
        if (!player.isSneaking()) {               // right-click the air: save / load program files (the original's FloppyDiskScreen)
            if (world.isRemote) com.dogpound.littlebigredstone.gui.ClientHooks.openFloppyFiles(hand);
            return new ActionResult<>(EnumActionResult.SUCCESS, stack);
        }
        return new ActionResult<>(EnumActionResult.PASS, stack);
    }

    static void say(EntityPlayer p, String msg) { p.sendStatusMessage(new TextComponentString(msg), true); }

    @SideOnly(Side.CLIENT)
    @Override
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip, ITooltipFlag flag) {
        NBTTagCompound prog = program(stack);
        if (name(stack) != null) tooltip.add("§eProgram: " + name(stack));
        if (prog == null) tooltip.add("§7Empty");
        else {
            Microchip m = new Microchip();
            m.readFromNBT(prog);
            tooltip.add("§7Circuit: " + m.components().size() + " pieces, " + m.wires().size() + " wires");
        }
        tooltip.add("§8Sneak + right-click a microchip: save");
        tooltip.add("§8Right-click a microchip: install");
        tooltip.add("§8Sneak + right-click the air: wipe");
        tooltip.add("§8Right-click the air: save / load program files");
    }

    @Override public boolean hasEffect(ItemStack stack) { return false; }
}
