package com.dogpound.littlebigredstone.client;

import com.dogpound.littlebigredstone.LBRItems;
import com.dogpound.littlebigredstone.Tags;
import com.dogpound.littlebigredstone.item.ItemLogic;
import net.minecraft.item.EnumDyeColor;
import net.minecraftforge.client.event.ColorHandlerEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;

/** a dyed logic piece item shows its colour on the border (model layer1 = white border, tinted), like the original's LogicItemRenderer */
@Mod.EventBusSubscriber(modid = Tags.MOD_ID, value = Side.CLIENT)
public final class LogicItemColors {
    @SubscribeEvent
    public static void colors(ColorHandlerEvent.Item e) {
        e.getItemColors().registerItemColorHandler((stack, tint) -> {
            if (tint != 1) return 0xFFFFFF;
            int c = ItemLogic.color(stack);
            return c < 0 ? 0xFFFFFF : EnumDyeColor.byMetadata(c).getColorValue();
        }, LBRItems.LOGIC.values().toArray(new ItemLogic[0]));
    }

    private LogicItemColors() {}
}
