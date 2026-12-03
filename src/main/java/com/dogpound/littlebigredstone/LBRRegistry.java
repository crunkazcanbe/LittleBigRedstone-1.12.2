package com.dogpound.littlebigredstone;

import com.dogpound.littlebigredstone.block.BlockMicrochip;
import com.dogpound.littlebigredstone.block.TileMicrochip;
import net.minecraft.block.Block;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.Item;
import net.minecraft.item.ItemCloth;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.GameRegistry;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@Mod.EventBusSubscriber(modid = Tags.MOD_ID)
public final class LBRRegistry {
    public static final CreativeTabs TAB = new CreativeTabs(Tags.MOD_ID) {
        @Override public ItemStack createIcon() { return new ItemStack(MICROCHIP, 1, EnumDyeColor.RED.getMetadata()); }
    };

    public static BlockMicrochip MICROCHIP;
    public static Item MICROCHIP_ITEM;

    @SubscribeEvent
    public static void blocks(RegistryEvent.Register<Block> e) {
        MICROCHIP = new BlockMicrochip();
        MICROCHIP.setRegistryName(Tags.MOD_ID, "microchip").setTranslationKey(Tags.MOD_ID + ".microchip").setCreativeTab(TAB);
        e.getRegistry().register(MICROCHIP);
        GameRegistry.registerTileEntity(TileMicrochip.class, new ResourceLocation(Tags.MOD_ID, "microchip"));
    }

    @SubscribeEvent
    public static void items(RegistryEvent.Register<Item> e) {
        MICROCHIP_ITEM = new ItemCloth(MICROCHIP).setRegistryName(MICROCHIP.getRegistryName());   // colour subtypes + "item.x.<colour>" names
        e.getRegistry().register(MICROCHIP_ITEM);
        LBRItems.REDSTONE_BIT = simple("redstone_bit");
        LBRItems.CIRCUIT_BOARD = simple("redstone_circuit_board");
        e.getRegistry().register(LBRItems.REDSTONE_BIT);
        e.getRegistry().register(LBRItems.CIRCUIT_BOARD);
        LBRItems.FLOPPY_DISK = new com.dogpound.littlebigredstone.item.ItemFloppyDisk().setRegistryName(Tags.MOD_ID, "floppy_disk").setTranslationKey(Tags.MOD_ID + ".floppy_disk").setCreativeTab(TAB);
        LBRItems.LOGIC_ARRAY = new com.dogpound.littlebigredstone.item.ItemLogicArray().setRegistryName(Tags.MOD_ID, "logic_array").setTranslationKey(Tags.MOD_ID + ".logic_array").setCreativeTab(TAB);
        e.getRegistry().register(LBRItems.FLOPPY_DISK);
        e.getRegistry().register(LBRItems.LOGIC_ARRAY);
        for (com.dogpound.littlebigredstone.chip.LogicType t : com.dogpound.littlebigredstone.chip.LogicTypes.all()) {
            Item i = LBRItems.logicItem(t).setRegistryName(Tags.MOD_ID, t.id).setTranslationKey(Tags.MOD_ID + "." + t.id).setCreativeTab(TAB);
            e.getRegistry().register(i);
        }
    }

    private static Item simple(String name) {
        return new Item().setRegistryName(Tags.MOD_ID, name).setTranslationKey(Tags.MOD_ID + "." + name).setCreativeTab(TAB);
    }

    @SideOnly(Side.CLIENT)
    @SubscribeEvent
    public static void models(ModelRegistryEvent e) {
        for (Item i : new Item[]{LBRItems.REDSTONE_BIT, LBRItems.CIRCUIT_BOARD})
            ModelLoader.setCustomModelResourceLocation(i, 0, new ModelResourceLocation(i.getRegistryName(), "inventory"));
        for (Item i : LBRItems.LOGIC.values())
            ModelLoader.setCustomModelResourceLocation(i, 0, new ModelResourceLocation(i.getRegistryName(), "inventory"));
        for (EnumDyeColor c : EnumDyeColor.values()) {
            ModelLoader.setCustomModelResourceLocation(LBRItems.FLOPPY_DISK, c.getMetadata(), new ModelResourceLocation(Tags.MOD_ID + ":floppy_disk_" + c.getName(), "inventory"));
            ModelLoader.setCustomModelResourceLocation(LBRItems.LOGIC_ARRAY, c.getMetadata(), new ModelResourceLocation(Tags.MOD_ID + ":logic_array_" + c.getName(), "inventory"));
        }
        for (EnumDyeColor c : EnumDyeColor.values())
            ModelLoader.setCustomModelResourceLocation(MICROCHIP_ITEM, c.getMetadata(),
                    new ModelResourceLocation(MICROCHIP.getRegistryName(), "color=" + c.getName()));
    }

    private LBRRegistry() {}
}
