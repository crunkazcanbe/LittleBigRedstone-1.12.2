package com.dogpound.littlebigredstone.item;

import com.dogpound.littlebigredstone.LBRItems;
import com.dogpound.littlebigredstone.block.TileMicrochip;
import com.dogpound.littlebigredstone.chip.LogicEntry;
import com.dogpound.littlebigredstone.chip.Microchip;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

import java.util.HashMap;
import java.util.Map;

/**
 * Installs a floppy-disk program onto a microchip, like the original's FloppyDiskInstaller: the pieces + redstone
 * bits already on the chip are reused, anything missing comes out of the player's inventory (logic arrays included),
 * and leftovers go back to the player. Creative players install for free.
 */
public final class ProgramInstaller {

    /** item -> count a chip is made of (one item per piece, one redstone bit per wire) */
    public static Map<Item, Integer> cost(Microchip chip) {
        Map<Item, Integer> m = new HashMap<>();
        for (LogicEntry e : chip.components()) {
            Item i = LBRItems.of(e.component.type());
            if (i != null) m.merge(i, 1, Integer::sum);
        }
        if (chip.wires().size() > 0) m.merge(LBRItems.REDSTONE_BIT, chip.wires().size(), Integer::sum);
        return m;
    }

    /** @return null on success, else the first missing item's name */
    public static String install(EntityPlayer player, TileMicrochip tile, NBTTagCompound program) {
        Microchip src = new Microchip();
        src.readFromNBT(program);
        boolean free = player.capabilities.isCreativeMode;
        if (!free) {
            Map<Item, Integer> need = cost(src), have = cost(tile.microchip());
            for (Map.Entry<Item, Integer> e : need.entrySet()) {
                int missing = e.getValue() - have.getOrDefault(e.getKey(), 0);
                if (missing > 0 && count(player, e.getKey()) < missing) return new ItemStack(e.getKey()).getDisplayName();
            }
            String noteMissing = com.dogpound.littlebigredstone.stickynote.MicrochipStickyNotes.install(player, src, tile.microchip(), true);
            if (noteMissing != null) return noteMissing;
            for (Map.Entry<Item, Integer> e : need.entrySet()) {
                int missing = e.getValue() - have.getOrDefault(e.getKey(), 0);
                if (missing > 0) take(player, e.getKey(), missing);
            }
            for (Map.Entry<Item, Integer> e : have.entrySet()) {
                int spare = e.getValue() - need.getOrDefault(e.getKey(), 0);
                while (spare > 0) {
                    int n = Math.min(64, spare);
                    ItemStack s = new ItemStack(e.getKey(), n);
                    if (!player.inventory.addItemStackToInventory(s)) player.dropItem(s, false);
                    spare -= n;
                }
            }
        }
        if (!free) com.dogpound.littlebigredstone.stickynote.MicrochipStickyNotes.install(player, src, tile.microchip(), false);
        tile.loadProgram(program);
        return null;
    }

    /**
     * What installing {@code program} on {@code target} would use, without touching anything (the original's
     * consumeItems(simulate = true)): item -> {present, missing}. Pieces already on the chip count first, then the
     * inventory (logic arrays included). Empty for creative players, who install for free.
     */
    public static Map<Item, int[]> preview(EntityPlayer player, Microchip target, Microchip program) {
        if (player.capabilities.isCreativeMode) return new HashMap<>();
        return split(cost(program), cost(target), i -> count(player, i));
    }

    /** need -> {present, missing}, where present = min(need, on the chip + in the inventory) */
    public static <K> Map<K, int[]> split(Map<K, Integer> need, Map<K, Integer> onChip, java.util.function.ToIntFunction<K> inInventory) {
        Map<K, int[]> out = new HashMap<>();
        for (Map.Entry<K, Integer> e : need.entrySet()) {
            int n = e.getValue();
            int have = onChip.getOrDefault(e.getKey(), 0);
            if (have < n) have += inInventory.applyAsInt(e.getKey());
            int present = Math.min(n, have);
            out.put(e.getKey(), new int[] { present, n - present });
        }
        return out;
    }

    public static int count(EntityPlayer p, Item item) {
        int n = 0;
        for (ItemStack s : p.inventory.mainInventory) {
            if (s.getItem() == item) n += s.getCount();
            else if (s.getItem() instanceof ItemLogicArray) n += ItemLogicArray.count(s, item);
        }
        for (ItemStack s : p.inventory.offHandInventory) if (s.getItem() == item) n += s.getCount();
        return n;
    }

    public static void take(EntityPlayer p, Item item, int amount) {
        for (ItemStack s : p.inventory.mainInventory) {
            if (amount <= 0) return;
            if (s.getItem() == item) { int t = Math.min(amount, s.getCount()); s.shrink(t); amount -= t; }
        }
        for (ItemStack s : p.inventory.offHandInventory) {
            if (amount <= 0) return;
            if (s.getItem() == item) { int t = Math.min(amount, s.getCount()); s.shrink(t); amount -= t; }
        }
        for (ItemStack s : p.inventory.mainInventory) {
            if (amount <= 0) return;
            if (s.getItem() instanceof ItemLogicArray) amount -= ItemLogicArray.take(s, item, amount);
        }
    }

    private ProgramInstaller() {}
}
