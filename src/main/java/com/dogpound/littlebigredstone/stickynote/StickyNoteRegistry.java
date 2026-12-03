package com.dogpound.littlebigredstone.stickynote;

import com.dogpound.littlebigredstone.LBRRegistry;
import com.dogpound.littlebigredstone.Tags;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.registry.EntityEntry;
import net.minecraftforge.fml.common.registry.EntityEntryBuilder;
import net.minecraftforge.registries.IForgeRegistryEntry;

/** Sticky note item, wall entity and the copy / seal crafting recipes; note board sync on login. */
@Mod.EventBusSubscriber(modid = Tags.MOD_ID)
public final class StickyNoteRegistry {
    public static Item STICKY_NOTE;

    @SubscribeEvent
    public static void items(RegistryEvent.Register<Item> e) {
        STICKY_NOTE = new ItemStickyNote().setRegistryName(Tags.MOD_ID, "sticky_note").setTranslationKey(Tags.MOD_ID + ".sticky_note").setCreativeTab(LBRRegistry.TAB);
        e.getRegistry().register(STICKY_NOTE);
    }

    @SubscribeEvent
    public static void entities(RegistryEvent.Register<EntityEntry> e) {
        e.getRegistry().register(EntityEntryBuilder.create().entity(EntityStickyNote.class)
                .id(new ResourceLocation(Tags.MOD_ID, "sticky_note"), 0).name(Tags.MOD_ID + ".sticky_note")
                .tracker(160, Integer.MAX_VALUE, false).build());
    }

    @SubscribeEvent
    public static void recipes(RegistryEvent.Register<IRecipe> e) {
        e.getRegistry().register(new CopyRecipe().setRegistryName(Tags.MOD_ID, "copy_sticky_note"));
        e.getRegistry().register(new SealRecipe().setRegistryName(Tags.MOD_ID, "seal_sticky_note"));
    }

    @SubscribeEvent
    public static void login(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.player instanceof EntityPlayerMP) StickyNotePackets.syncBoard((EntityPlayerMP) e.player);
    }

    /** a written note + a blank note of the same colours -> two copies of the written one, both editable again */
    public static final class CopyRecipe extends IForgeRegistryEntry.Impl<IRecipe> implements IRecipe {
        @Override public boolean matches(InventoryCrafting inv, World world) { return !getCraftingResult(inv).isEmpty(); }

        @Override
        public ItemStack getCraftingResult(InventoryCrafting inv) {
            ItemStack source = ItemStack.EMPTY, target = ItemStack.EMPTY;
            for (int i = 0; i < inv.getSizeInventory(); i++) {
                ItemStack s = inv.getStackInSlot(i);
                if (s.isEmpty()) continue;
                if (!ItemStickyNote.is(s)) return ItemStack.EMPTY;
                if (ItemStickyNote.text(s).isEmpty()) { if (!target.isEmpty()) return ItemStack.EMPTY; target = s; }
                else { if (!source.isEmpty()) return ItemStack.EMPTY; source = s; }
            }
            if (source.isEmpty() || target.isEmpty() || ItemStickyNote.color(source) != ItemStickyNote.color(target)
                    || ItemStickyNote.textColor(source) != ItemStickyNote.textColor(target)) return ItemStack.EMPTY;
            ItemStack out = source.copy();
            out.setCount(2);
            ItemStickyNote.setEditable(out, true);
            return out;
        }

        @Override public boolean canFit(int w, int h) { return w * h > 1; }
        @Override public ItemStack getRecipeOutput() { return ItemStack.EMPTY; }
        @Override public boolean isDynamic() { return true; }
    }

    /** an editable note + a sealant (slime ball / wax) -> the note, sealed: no more editing, dyeing or display items */
    public static final class SealRecipe extends IForgeRegistryEntry.Impl<IRecipe> implements IRecipe {
        @Override public boolean matches(InventoryCrafting inv, World world) { return !getCraftingResult(inv).isEmpty(); }

        @Override
        public ItemStack getCraftingResult(InventoryCrafting inv) {
            ItemStack note = ItemStack.EMPTY;
            boolean sealant = false;
            for (int i = 0; i < inv.getSizeInventory(); i++) {
                ItemStack s = inv.getStackInSlot(i);
                if (s.isEmpty()) continue;
                if (ItemStickyNote.is(s)) {
                    if (!note.isEmpty() || !ItemStickyNote.editable(s)) return ItemStack.EMPTY;
                    note = s;
                } else if (ItemStickyNote.isSealant(s) && !sealant) sealant = true;
                else return ItemStack.EMPTY;
            }
            if (note.isEmpty() || !sealant) return ItemStack.EMPTY;
            ItemStack out = note.copy();
            out.setCount(1);
            ItemStickyNote.setEditable(out, false);
            return out;
        }

        @Override public boolean canFit(int w, int h) { return w * h > 1; }
        @Override public ItemStack getRecipeOutput() { return ItemStack.EMPTY; }
        @Override public boolean isDynamic() { return true; }
    }

    private StickyNoteRegistry() {}
}
