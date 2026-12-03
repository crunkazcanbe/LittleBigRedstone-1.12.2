package com.dogpound.littlebigredstone.guide;

import com.dogpound.littlebigredstone.LBRRegistry;
import com.dogpound.littlebigredstone.Tags;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.world.World;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.List;

/** Registers the guide book item (right-click = open the guide). Kept out of LBRRegistry on purpose. */
@Mod.EventBusSubscriber(modid = Tags.MOD_ID)
public final class GuideRegistry {
    public static Item GUIDE_BOOK;

    public static final class ItemGuideBook extends Item {
        ItemGuideBook() { setMaxStackSize(1); }

        @Override
        public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
            if (world.isRemote) GuiGuide.open(null);           // client only; the server never runs this branch
            return new ActionResult<>(EnumActionResult.SUCCESS, player.getHeldItem(hand));
        }

        @SuppressWarnings("deprecation")
        @Override
        public String getItemStackDisplayName(ItemStack stack) {   // readable even before the lang line is added
            String key = getTranslationKey(stack) + ".name";
            return net.minecraft.util.text.translation.I18n.canTranslate(key) ? super.getItemStackDisplayName(stack) : "Little Big Redstone Guide";
        }

        @SideOnly(Side.CLIENT)
        @Override
        public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip, ITooltipFlag flag) {
            tooltip.add("§7Everything about microchips, wires and logic");
            tooltip.add("§8Right-click to read");
        }
    }

    @SubscribeEvent
    public static void items(RegistryEvent.Register<Item> e) {
        GUIDE_BOOK = new ItemGuideBook().setRegistryName(Tags.MOD_ID, "guide_book").setTranslationKey(Tags.MOD_ID + ".guide_book").setCreativeTab(LBRRegistry.TAB);
        e.getRegistry().register(GUIDE_BOOK);
    }

    @SideOnly(Side.CLIENT)
    @SubscribeEvent
    public static void models(ModelRegistryEvent e) {
        ModelLoader.setCustomModelResourceLocation(GUIDE_BOOK, 0, new ModelResourceLocation(GUIDE_BOOK.getRegistryName(), "inventory"));
    }

    private GuideRegistry() {}
}
