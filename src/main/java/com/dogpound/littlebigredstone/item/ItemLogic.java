package com.dogpound.littlebigredstone.item;

import com.dogpound.littlebigredstone.chip.ConfigField;
import com.dogpound.littlebigredstone.chip.LogicComponent;
import com.dogpound.littlebigredstone.chip.LogicConfig;
import com.dogpound.littlebigredstone.chip.LogicType;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.List;

/**
 * The item form of one logic component type (placed into a microchip from its editor screen). Like the original's
 * LOGIC_CONFIG / LOGIC_COLOR components, a piece taken off a chip keeps its settings and colour in the item, and
 * right-clicking the item in hand opens its settings so it can be set up before placing. Default, uncoloured pieces
 * carry no NBT so they still stack.
 */
public class ItemLogic extends Item {
    public static final String CONFIG = "config", COLOR = "color";
    public final LogicType type;
    private final String help;

    public ItemLogic(LogicType type, String help) {
        this.type = type;
        this.help = help;
        setMaxStackSize(64);
    }

    /** the settings stored in the item, or null = the type's defaults */
    @Nullable
    public static LogicConfig config(ItemStack s) {
        if (!(s.getItem() instanceof ItemLogic) || !s.hasTagCompound() || !s.getTagCompound().hasKey(CONFIG)) return null;
        return ((ItemLogic) s.getItem()).type.readConfig(s.getTagCompound().getCompoundTag(CONFIG));
    }

    /** dye metadata 0-15, or -1 for none */
    public static int color(ItemStack s) {
        return s.hasTagCompound() && s.getTagCompound().hasKey(COLOR) ? s.getTagCompound().getByte(COLOR) : -1;
    }

    public static void setConfig(ItemStack s, @Nullable LogicConfig c) {
        LogicType t = ((ItemLogic) s.getItem()).type;
        NBTTagCompound cfg = new NBTTagCompound(), def = new NBTTagCompound();
        if (c != null) c.writeToNBT(cfg);
        t.defaultConfig().writeToNBT(def);
        if (c == null || cfg.equals(def)) removeKey(s, CONFIG);
        else tag(s).setTag(CONFIG, cfg);
    }

    public static void setColor(ItemStack s, int color) {
        if (color < 0 || color > 15) removeKey(s, COLOR);
        else tag(s).setByte(COLOR, (byte) color);
    }

    private static NBTTagCompound tag(ItemStack s) {
        if (!s.hasTagCompound()) s.setTagCompound(new NBTTagCompound());
        return s.getTagCompound();
    }

    private static void removeKey(ItemStack s, String key) {
        if (!s.hasTagCompound()) return;
        s.getTagCompound().removeTag(key);
        if (s.getTagCompound().isEmpty()) s.setTagCompound(null);
    }

    /** the item a placed piece turns back into: same settings + colour */
    public static ItemStack stackOf(LogicComponent c) {
        Item i = com.dogpound.littlebigredstone.LBRItems.of(c.type());
        if (i == null) return ItemStack.EMPTY;
        ItemStack s = new ItemStack(i);
        setConfig(s, c.config());
        setColor(s, c.color());
        return s;
    }

    /** gives a freshly made piece the item's settings + colour */
    public static void applyTo(ItemStack s, LogicComponent c) {
        LogicConfig cfg = config(s);
        if (cfg != null) c.setConfig(cfg);
        c.setColor(color(s));
    }

    /** right-click in hand: settings screen (pieces with nothing to set, like NOT, do nothing - the original's fix #346) */
    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
        ItemStack stack = player.getHeldItem(hand);
        LogicConfig c = config(stack);
        if ((c == null ? type.defaultConfig() : c).fields().isEmpty()) return new ActionResult<>(EnumActionResult.FAIL, stack);
        if (world.isRemote) com.dogpound.littlebigredstone.gui.ClientHooks.openHeldConfig(hand);
        return new ActionResult<>(EnumActionResult.SUCCESS, stack);
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip, ITooltipFlag flag) {
        tooltip.add("§7" + help);
        int color = color(stack);
        if (color >= 0) tooltip.add("§7Colour: " + EnumDyeColor.byMetadata(color).getName().replace('_', ' '));
        LogicConfig c = config(stack);
        if (c != null) {
            tooltip.add("§eConfigured:");
            for (ConfigField f : c.fields()) tooltip.add("§7  " + f.label + ": " + valueText(f, c));
        }
        tooltip.add("§8Place it from a Microchip's screen");
        if (!(c == null ? type.defaultConfig() : c).fields().isEmpty()) tooltip.add("§8Right-click in hand: settings");
        if (c != null) tooltip.add("§8Craft it alone to reset its settings");
    }

    public static String valueText(ConfigField f, LogicConfig c) {
        Object v = f.get.apply(c);
        switch (f.kind) {
            case BOOL: return (Boolean) v ? "On" : "Off";
            case CHOICE: return f.choices.get(Math.max(0, Math.min(f.choices.size() - 1, (Integer) v)));
            default: return String.valueOf(v);
        }
    }
}
