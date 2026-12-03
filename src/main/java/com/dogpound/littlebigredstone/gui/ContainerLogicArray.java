package com.dogpound.littlebigredstone.gui;

import com.dogpound.littlebigredstone.item.ItemLogicArray;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.ClickType;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.InventoryBasic;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumHand;
import net.minecraft.util.NonNullList;

/** 4x7 logic array slots above the player inventory; contents are written back to the held item on every change. */
public class ContainerLogicArray extends Container {
    public static final int TOP = 18, INV_TOP = TOP + ItemLogicArray.ROWS * 18 + 14, WIDTH = 176;
    private final EntityPlayer player;
    private final EnumHand hand;
    private final int lockedSlot;
    private final InventoryBasic inv = new InventoryBasic("logic_array", false, ItemLogicArray.SLOTS);

    public ContainerLogicArray(EntityPlayer player, EnumHand hand) {
        this.player = player;
        this.hand = hand;
        this.lockedSlot = hand == EnumHand.MAIN_HAND ? player.inventory.currentItem : -1;
        NonNullList<ItemStack> items = ItemLogicArray.load(array());
        for (int i = 0; i < items.size(); i++) inv.setInventorySlotContents(i, items.get(i));
        inv.addInventoryChangeListener(x -> { if (!player.world.isRemote) save(); });

        int x0 = (WIDTH - ItemLogicArray.COLUMNS * 18) / 2 + 1;
        for (int r = 0; r < ItemLogicArray.ROWS; r++)
            for (int c = 0; c < ItemLogicArray.COLUMNS; c++)
                addSlotToContainer(new Slot(inv, r * ItemLogicArray.COLUMNS + c, x0 + c * 18, TOP + r * 18) {
                    @Override public boolean isItemValid(ItemStack s) { return ItemLogicArray.allowed(s); }
                });
        InventoryPlayer pi = player.inventory;
        for (int r = 0; r < 3; r++)
            for (int c = 0; c < 9; c++) addSlotToContainer(new Slot(pi, 9 + r * 9 + c, 8 + c * 18, INV_TOP + r * 18));
        for (int c = 0; c < 9; c++) {
            final int idx = c;
            addSlotToContainer(new Slot(pi, c, 8 + c * 18, INV_TOP + 58) {
                @Override public boolean canTakeStack(EntityPlayer p) { return idx != lockedSlot; }   // the open array itself
            });
        }
    }

    private ItemStack array() { return player.getHeldItem(hand); }

    private void save() {
        ItemStack a = array();
        if (!(a.getItem() instanceof ItemLogicArray)) return;
        NonNullList<ItemStack> list = NonNullList.withSize(ItemLogicArray.SLOTS, ItemStack.EMPTY);
        for (int i = 0; i < list.size(); i++) list.set(i, inv.getStackInSlot(i));
        ItemLogicArray.save(a, list);
    }

    @Override public boolean canInteractWith(EntityPlayer p) { return array().getItem() instanceof ItemLogicArray; }

    @Override
    public ItemStack slotClick(int slotId, int dragType, ClickType type, EntityPlayer p) {
        if (type == ClickType.SWAP && dragType == lockedSlot) return ItemStack.EMPTY;     // number-key swap of the open array
        return super.slotClick(slotId, dragType, type, p);
    }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer p, int index) {
        Slot slot = inventorySlots.get(index);
        if (slot == null || !slot.getHasStack()) return ItemStack.EMPTY;
        ItemStack s = slot.getStack(), copy = s.copy();
        if (index < ItemLogicArray.SLOTS) {
            if (!mergeItemStack(s, ItemLogicArray.SLOTS, inventorySlots.size(), true)) return ItemStack.EMPTY;
        } else {
            if (!ItemLogicArray.allowed(s) || !mergeItemStack(s, 0, ItemLogicArray.SLOTS, false)) return ItemStack.EMPTY;
        }
        if (s.isEmpty()) slot.putStack(ItemStack.EMPTY); else slot.onSlotChanged();
        return copy;
    }

    @Override
    public void onContainerClosed(EntityPlayer p) {
        super.onContainerClosed(p);
        if (!p.world.isRemote) save();
    }
}
