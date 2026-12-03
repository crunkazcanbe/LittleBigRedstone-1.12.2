package com.dogpound.littlebigredstone.stickynote;

import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import net.minecraftforge.oredict.OreDictionary;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Sticky note, 16 colours (metadata = dye colour). Right-click: read it (sneak: straight to editing); use on a block
 * face: stick it there, in the quarter of the face you clicked. Sealed notes can't be opened from the hand.
 * Same as Little Big Redstone's StickyNoteItem (Swedz, MIT); data in NBT instead of item components.
 */
public class ItemStickyNote extends Item {
    public static final String TEXT = "note", TEXT_COLOR = "text_color", EDITABLE = "editable", DISPLAY = "display_item";

    public ItemStickyNote() {
        setHasSubtypes(true);
        setMaxDamage(0);
    }

    // ------------------------------------------------------------------ stack data
    public static boolean is(ItemStack s) { return !s.isEmpty() && s.getItem() instanceof ItemStickyNote; }
    public static int color(ItemStack s) { return s.getMetadata() & 15; }

    public static String text(ItemStack s) {
        return s.hasTagCompound() ? s.getTagCompound().getString(TEXT) : "";
    }

    public static int textColor(ItemStack s) {
        return s.hasTagCompound() && s.getTagCompound().hasKey(TEXT_COLOR) ? s.getTagCompound().getByte(TEXT_COLOR) & 15
                : StickyNoteData.defaultTextColor(color(s));
    }

    public static boolean editable(ItemStack s) {
        return !s.hasTagCompound() || !s.getTagCompound().hasKey(EDITABLE) || s.getTagCompound().getBoolean(EDITABLE);
    }

    public static ItemStack displayItem(ItemStack s) {
        return s.hasTagCompound() && s.getTagCompound().hasKey(DISPLAY) ? new ItemStack(s.getTagCompound().getCompoundTag(DISPLAY)) : ItemStack.EMPTY;
    }

    private static NBTTagCompound tag(ItemStack s) {
        if (!s.hasTagCompound()) s.setTagCompound(new NBTTagCompound());
        return s.getTagCompound();
    }

    public static void setText(ItemStack s, String text) {
        if (text.isEmpty()) { if (s.hasTagCompound()) s.getTagCompound().removeTag(TEXT); }
        else tag(s).setString(TEXT, text);
        tidy(s);
    }

    /** default text colour / editable / no display item are not stored, so fresh notes still stack */
    public static void setTextColor(ItemStack s, int c) {
        if ((c & 15) == StickyNoteData.defaultTextColor(color(s))) { if (s.hasTagCompound()) s.getTagCompound().removeTag(TEXT_COLOR); }
        else tag(s).setByte(TEXT_COLOR, (byte) (c & 15));
        tidy(s);
    }

    public static void setEditable(ItemStack s, boolean editable) {
        if (editable) { if (s.hasTagCompound()) s.getTagCompound().removeTag(EDITABLE); }
        else tag(s).setBoolean(EDITABLE, false);
        tidy(s);
    }

    public static void setDisplayItem(ItemStack s, ItemStack display) {
        if (display.isEmpty()) { if (s.hasTagCompound()) s.getTagCompound().removeTag(DISPLAY); }
        else tag(s).setTag(DISPLAY, display.writeToNBT(new NBTTagCompound()));
        tidy(s);
    }

    private static void tidy(ItemStack s) {
        if (s.hasTagCompound() && s.getTagCompound().isEmpty()) s.setTagCompound(null);
    }

    public static ItemStack of(int color, String text, int textColor, boolean editable) {
        ItemStack s = new ItemStack(StickyNoteRegistry.STICKY_NOTE, 1, color & 15);
        setText(s, text);
        setTextColor(s, textColor);
        setEditable(s, editable);
        return s;
    }

    public static ItemStack of(StickyNoteEntry e) { return of(e.color, e.text, e.textColor, e.editable); }

    // ------------------------------------------------------------------ sealing / dye washing items (1.12 has no honeycomb)
    private static final String[] WAX = {"wax", "itemWax", "itemBeeswax", "beeswax", "materialWax", "materialPressedwax", "slimeball"};

    public static boolean isSealant(ItemStack s) {
        if (s.isEmpty()) return false;
        if (s.getItem() == Items.SLIME_BALL) return true;
        for (int id : OreDictionary.getOreIDs(s))
            for (String w : WAX) if (w.equals(OreDictionary.getOreName(id))) return true;
        return false;
    }

    /** water bucket (kept) or snowball (used up), like the original's dye_washer tag */
    public static boolean isDyeWasher(ItemStack s) { return s.getItem() == Items.WATER_BUCKET || s.getItem() == Items.SNOWBALL; }
    public static boolean isDyeWasherConsumed(ItemStack s) { return s.getItem() == Items.SNOWBALL; }

    // ------------------------------------------------------------------ item behaviour
    @Override
    public String getTranslationKey(ItemStack stack) {
        return super.getTranslationKey() + "." + EnumDyeColor.byMetadata(color(stack)).getTranslationKey();
    }

    @Override
    public void getSubItems(CreativeTabs tab, NonNullList<ItemStack> items) {
        if (isInCreativeTab(tab)) for (EnumDyeColor c : EnumDyeColor.values()) items.add(new ItemStack(this, 1, c.getMetadata()));
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
        ItemStack stack = player.getHeldItem(hand);
        if (!editable(stack)) return new ActionResult<>(EnumActionResult.PASS, stack);
        if (world.isRemote)
            com.dogpound.littlebigredstone.stickynote.client.StickyNoteClient.open(StickyNoteRef.heldItem(hand, stack), player.isSneaking());
        return new ActionResult<>(EnumActionResult.SUCCESS, stack);
    }

    @Override
    public EnumActionResult onItemUse(EntityPlayer player, World world, BlockPos pos, EnumHand hand, EnumFacing side, float hitX, float hitY, float hitZ) {
        ItemStack stack = player.getHeldItem(hand);
        BlockPos place = pos.offset(side);
        if (world.isOutsideBuildHeight(place) || !player.canPlayerEdit(place, side, stack)) return EnumActionResult.FAIL;

        EnumFacing facing = side.getAxis().isVertical() ? EnumFacing.fromAngle(player.rotationYaw).getOpposite() : EnumFacing.SOUTH;
        int quadrant = closestQuadrant(side, facing, hitX - 0.5, hitY - 0.5, hitZ - 0.5);
        EntityStickyNote note = new EntityStickyNote(world, place, side, facing, quadrant, color(stack), textColor(stack), editable(stack));
        note.setNote(text(stack));
        note.setDisplayItem(displayItem(stack));
        if (stack.hasDisplayName()) note.setItemName(stack.getDisplayName());

        if (!note.survives()) return EnumActionResult.SUCCESS;     // the original consumes the click without placing
        if (!world.isRemote) {
            note.playSound(SoundEvents.BLOCK_CLOTH_PLACE, 1F, 1F);
            world.spawnEntity(note);
        }
        if (!player.capabilities.isCreativeMode) stack.shrink(1);
        return EnumActionResult.SUCCESS;
    }

    /** which quarter of the clicked face is nearest the click (hit relative to the block centre) */
    static int closestQuadrant(EnumFacing side, EnumFacing facing, double hx, double hy, double hz) {
        Vec3i up = EntityStickyNote.up(side, facing).getDirectionVec(), right = EntityStickyNote.right(side, facing).getDirectionVec();
        double dx = hx * right.getX() + hy * right.getY() + hz * right.getZ();
        double dy = hx * up.getX() + hy * up.getY() + hz * up.getZ();
        return (dy >= 0 ? 0 : 2) + (dx > 0 ? 1 : 0);
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip, ITooltipFlag flag) {
        if (!text(stack).isEmpty()) com.dogpound.littlebigredstone.stickynote.client.StickyNoteClient.addTooltipPreview(tooltip);
        if (!editable(stack)) tooltip.add(net.minecraft.util.text.TextFormatting.GRAY + net.minecraft.client.resources.I18n.format("text.littlebigredstone.sealed"));
    }
}
