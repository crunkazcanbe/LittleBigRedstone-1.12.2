package com.dogpound.littlebigredstone.item;

import com.dogpound.littlebigredstone.LBRItems;
import com.dogpound.littlebigredstone.LittleBigRedstoneMod;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.ItemStackHelper;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.NonNullList;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.List;

/** Logic array (16 colours): a 4x7 pouch for logic pieces, redstone bits and floppy disks. */
public class ItemLogicArray extends Item {
    public static final int ROWS = 4, COLUMNS = 7, SLOTS = ROWS * COLUMNS;

    public ItemLogicArray() {
        setMaxStackSize(1);
        setHasSubtypes(true);
        setMaxDamage(0);
    }

    @Override
    public String getTranslationKey(ItemStack stack) {
        return super.getTranslationKey() + "." + EnumDyeColor.byMetadata(stack.getMetadata()).getTranslationKey();
    }

    @Override
    public void getSubItems(CreativeTabs tab, NonNullList<ItemStack> items) {
        if (isInCreativeTab(tab)) for (EnumDyeColor c : EnumDyeColor.values()) items.add(new ItemStack(this, 1, c.getMetadata()));
    }

    /** what may go inside */
    public static boolean allowed(ItemStack s) {
        Item i = s.getItem();
        return s.isEmpty() || i instanceof ItemLogic || i == LBRItems.REDSTONE_BIT || i instanceof ItemFloppyDisk
                || com.dogpound.littlebigredstone.stickynote.ItemStickyNote.is(s);      // sticky notes too (upstream #326)
    }

    public static NonNullList<ItemStack> load(ItemStack array) {
        NonNullList<ItemStack> list = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
        if (array.hasTagCompound()) ItemStackHelper.loadAllItems(array.getTagCompound(), list);
        return list;
    }

    public static void save(ItemStack array, NonNullList<ItemStack> list) {
        if (!array.hasTagCompound()) array.setTagCompound(new NBTTagCompound());
        ItemStackHelper.saveAllItems(array.getTagCompound(), list, true);
    }

    /** sticky-note slot ids for the editor's note slot: inventory slot, or ARRAY_NOTE + invSlot * 100 + inner slot */
    public static final int ARRAY_NOTE = 1000;

    public static int noteSlot(int invSlot, int inner) { return ARRAY_NOTE + invSlot * 100 + inner; }

    /** the stack a note slot id points at (a live inventory stack, or a COPY from inside an array), or EMPTY */
    public static ItemStack noteAt(net.minecraft.entity.player.EntityPlayer p, int id) {
        if (id < 0) return ItemStack.EMPTY;
        if (id < ARRAY_NOTE) return id < p.inventory.getSizeInventory() ? p.inventory.getStackInSlot(id) : ItemStack.EMPTY;
        int inv = (id - ARRAY_NOTE) / 100, inner = (id - ARRAY_NOTE) % 100;
        if (inv >= p.inventory.mainInventory.size() || inner >= SLOTS) return ItemStack.EMPTY;
        ItemStack array = p.inventory.mainInventory.get(inv);
        return array.getItem() instanceof ItemLogicArray ? load(array).get(inner) : ItemStack.EMPTY;
    }

    /** removes one item from a note slot id */
    public static void shrinkNote(net.minecraft.entity.player.EntityPlayer p, int id) {
        if (id < ARRAY_NOTE) { noteAt(p, id).shrink(1); return; }
        int inv = (id - ARRAY_NOTE) / 100, inner = (id - ARRAY_NOTE) % 100;
        ItemStack array = p.inventory.mainInventory.get(inv);
        NonNullList<ItemStack> list = load(array);
        list.get(inner).shrink(1);
        save(array, list);
    }

    static int count(ItemStack array, Item item) {
        int n = 0;
        for (ItemStack s : load(array)) if (s.getItem() == item) n += s.getCount();
        return n;
    }

    /** @return how many were taken */
    static int take(ItemStack array, Item item, int amount) {
        NonNullList<ItemStack> list = load(array);
        int taken = 0;
        for (ItemStack s : list) {
            if (taken >= amount) break;
            if (s.getItem() == item) { int t = Math.min(amount - taken, s.getCount()); s.shrink(t); taken += t; }
        }
        if (taken > 0) save(array, list);
        return taken;
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
        ItemStack stack = player.getHeldItem(hand);
        if (!world.isRemote)
            player.openGui(LittleBigRedstoneMod.INSTANCE, hand == EnumHand.MAIN_HAND ? 0 : 1, world, 0, 0, 0);
        return new ActionResult<>(EnumActionResult.SUCCESS, stack);
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip, ITooltipFlag flag) {
        int used = 0;
        for (ItemStack s : load(stack)) if (!s.isEmpty()) used++;
        tooltip.add("§7" + used + " / " + SLOTS + " slots used");
        tooltip.add("§8Holds logic pieces, redstone bits and floppy disks");
        tooltip.add("§8Microchips use the pieces inside");
    }
}
