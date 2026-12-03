package com.dogpound.littlebigredstone.recipe;

import com.dogpound.littlebigredstone.LBRItems;
import com.dogpound.littlebigredstone.LBRRegistry;
import com.dogpound.littlebigredstone.Tags;
import com.dogpound.littlebigredstone.item.ItemLogic;
import com.dogpound.littlebigredstone.stickynote.ItemStickyNote;
import net.minecraft.init.Items;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.world.World;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.oredict.OreDictionary;
import net.minecraftforge.registries.IForgeRegistryEntry;

/**
 * The original's two special crafting recipes (Swedz, MIT):
 * ClearConfigRecipe - a set-up logic piece alone in the grid = the same piece with default settings (colour kept);
 * DataRetainingDyeRecipe - one dye + a microchip / logic piece / logic array / floppy disk / sticky note = recoloured,
 * contents kept. A water bucket or snowball instead of the dye washes a logic piece's colour off.
 */
@Mod.EventBusSubscriber(modid = Tags.MOD_ID)
public final class LBRRecipes {

    @SubscribeEvent
    public static void recipes(RegistryEvent.Register<IRecipe> e) {
        e.getRegistry().register(new ClearConfig().setRegistryName(Tags.MOD_ID, "clear_logic_config"));
        e.getRegistry().register(new Dye().setRegistryName(Tags.MOD_ID, "data_retaining_dye"));
    }

    abstract static class Special extends IForgeRegistryEntry.Impl<IRecipe> implements IRecipe {
        @Override public boolean matches(InventoryCrafting inv, World world) { return !getCraftingResult(inv).isEmpty(); }
        @Override public ItemStack getRecipeOutput() { return ItemStack.EMPTY; }
        @Override public boolean isDynamic() { return true; }
    }

    public static final class ClearConfig extends Special {
        @Override
        public ItemStack getCraftingResult(InventoryCrafting inv) {
            ItemStack piece = ItemStack.EMPTY;
            for (int i = 0; i < inv.getSizeInventory(); i++) {
                ItemStack s = inv.getStackInSlot(i);
                if (s.isEmpty()) continue;
                if (!piece.isEmpty() || ItemLogic.config(s) == null) return ItemStack.EMPTY;
                piece = s;
            }
            if (piece.isEmpty()) return ItemStack.EMPTY;
            ItemStack out = piece.copy();
            out.setCount(1);
            ItemLogic.setConfig(out, null);
            return out;
        }

        @Override public boolean canFit(int w, int h) { return w * h > 0; }
    }

    /** ore dictionary dye names in dye-damage order (0 = black ... 15 = white) */
    private static final String[] DYES = {"dyeBlack", "dyeRed", "dyeGreen", "dyeBrown", "dyeBlue", "dyePurple", "dyeCyan",
            "dyeLightGray", "dyeGray", "dyePink", "dyeLime", "dyeYellow", "dyeLightBlue", "dyeMagenta", "dyeOrange", "dyeWhite"};

    /** wool/dye metadata 0-15 of a dye item, or -1 */
    public static int dyeColor(ItemStack s) {
        if (s.isEmpty()) return -1;
        for (int id : OreDictionary.getOreIDs(s)) {
            String name = OreDictionary.getOreName(id);
            for (int d = 0; d < DYES.length; d++) if (DYES[d].equals(name)) return EnumDyeColor.byDyeDamage(d).getMetadata();
        }
        return -1;
    }

    public static final class Dye extends Special {
        @Override
        public ItemStack getCraftingResult(InventoryCrafting inv) {
            ItemStack target = ItemStack.EMPTY;
            int color = -1;
            boolean hasDye = false;
            for (int i = 0; i < inv.getSizeInventory(); i++) {
                ItemStack s = inv.getStackInSlot(i);
                if (s.isEmpty()) continue;
                if (dyeable(s)) {
                    if (!target.isEmpty()) return ItemStack.EMPTY;
                    target = s;
                } else {
                    if (hasDye) return ItemStack.EMPTY;
                    int c = dyeColor(s);
                    if (c >= 0) color = c;
                    else if (!ItemStickyNote.isDyeWasher(s)) return ItemStack.EMPTY;
                    hasDye = true;
                }
            }
            if (target.isEmpty() || !hasDye) return ItemStack.EMPTY;
            return recolor(target, color);
        }

        @Override public boolean canFit(int w, int h) { return w * h >= 2; }
    }

    static boolean dyeable(ItemStack s) {
        Item i = s.getItem();
        return i == LBRRegistry.MICROCHIP_ITEM || i instanceof ItemLogic || i == LBRItems.LOGIC_ARRAY || i == LBRItems.FLOPPY_DISK
                || (ItemStickyNote.is(s) && ItemStickyNote.editable(s));
    }

    /** the recoloured copy, or EMPTY when nothing would change (like the original). color -1 = wash (logic pieces only) */
    public static ItemStack recolor(ItemStack s, int color) {
        ItemStack out = s.copy();
        out.setCount(1);
        if (s.getItem() instanceof ItemLogic) {
            if (ItemLogic.color(s) == color) return ItemStack.EMPTY;
            ItemLogic.setColor(out, color);
            return out;
        }
        if (color < 0 || (s.getMetadata() & 15) == color) return ItemStack.EMPTY;
        out.setItemDamage(color);
        return out;
    }

    private LBRRecipes() {}
}
