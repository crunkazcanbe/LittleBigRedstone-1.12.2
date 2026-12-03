package com.dogpound.littlebigredstone.stickynote;

import com.dogpound.littlebigredstone.Tags;
import io.netty.buffer.ByteBuf;
import net.minecraft.block.BlockRedstoneDiode;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityHanging;
import net.minecraft.entity.MoverType;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Items;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.util.*;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.registry.IEntityAdditionalSpawnData;

/**
 * A sticky note stuck on a block face: 7/16 wide, one of the 4 quarters of the face, any of the 6 sides (floor and
 * ceiling notes face the player who placed them). Ported from Little Big Redstone's StickyNoteEntity (Swedz, MIT).
 * Controls (editable notes, server side): sneak + dye = text colour, sneak + water bucket/snowball = default text
 * colour, sneak + sealant = seal; any other item = show it on the note (not used up), sneak + empty hand = remove it;
 * otherwise right-click reads it. Hit it to take it down. Unlike the original the text is synced to clients (no
 * watcher packets), so the HUD view and pick-block work client side.
 */
public class EntityStickyNote extends Entity implements IEntityAdditionalSpawnData {
    public static final double DEPTH = 1D / 16D, WIDTH = 7D / 16D;

    private static final DataParameter<Byte> COLOR = EntityDataManager.createKey(EntityStickyNote.class, DataSerializers.BYTE);
    private static final DataParameter<Byte> TEXT_COLOR = EntityDataManager.createKey(EntityStickyNote.class, DataSerializers.BYTE);
    private static final DataParameter<Boolean> EDITABLE = EntityDataManager.createKey(EntityStickyNote.class, DataSerializers.BOOLEAN);
    private static final DataParameter<String> NOTE = EntityDataManager.createKey(EntityStickyNote.class, DataSerializers.STRING);
    private static final DataParameter<ItemStack> DISPLAY = EntityDataManager.createKey(EntityStickyNote.class, DataSerializers.ITEM_STACK);

    private BlockPos hangPos;
    private EnumFacing side = EnumFacing.SOUTH, facing = EnumFacing.SOUTH;
    private int quadrant;
    private String itemName;
    private int checkTimer;

    public EntityStickyNote(World world) {
        super(world);
        setSize((float) WIDTH, (float) WIDTH);
    }

    public EntityStickyNote(World world, BlockPos pos, EnumFacing side, EnumFacing facing, int quadrant, int color, int textColor, boolean editable) {
        this(world);
        this.hangPos = pos;
        this.side = side;
        this.facing = facing.getAxis().isHorizontal() ? facing : EnumFacing.SOUTH;
        this.quadrant = quadrant & 3;
        dataManager.set(COLOR, (byte) (color & 15));
        dataManager.set(TEXT_COLOR, (byte) (textColor & 15));
        dataManager.set(EDITABLE, editable);
        updateBox();
    }

    @Override
    protected void entityInit() {
        dataManager.register(COLOR, (byte) 0);
        dataManager.register(TEXT_COLOR, (byte) StickyNoteData.defaultTextColor(0));
        dataManager.register(EDITABLE, true);
        dataManager.register(NOTE, "");
        dataManager.register(DISPLAY, ItemStack.EMPTY);
    }

    // ------------------------------------------------------------------ data
    public int getColor() { return dataManager.get(COLOR) & 15; }
    public int getTextColor() { return dataManager.get(TEXT_COLOR) & 15; }
    public boolean isDefaultTextColor() { return getTextColor() == StickyNoteData.defaultTextColor(getColor()); }
    public void setTextColor(int c) { dataManager.set(TEXT_COLOR, (byte) (c & 15)); }
    public boolean isEditable() { return dataManager.get(EDITABLE); }
    public void setEditable(boolean e) { dataManager.set(EDITABLE, e); }
    public String getNote() { return dataManager.get(NOTE); }
    public void setNote(String text) { dataManager.set(NOTE, StickyNoteData.sanitize(text)); }
    public ItemStack getDisplayItem() { return dataManager.get(DISPLAY); }
    public void setDisplayItem(ItemStack s) { dataManager.set(DISPLAY, s.copy()); }
    public void setItemName(String name) { itemName = name; }
    public EnumFacing getSide() { return side; }
    public EnumFacing getFacing() { return facing; }
    public int getQuadrant() { return quadrant; }

    @SuppressWarnings("deprecation")
    @Override
    public String getName() {
        if (itemName != null) return itemName;
        return net.minecraft.util.text.translation.I18n.translateToLocal(
                "item." + Tags.MOD_ID + ".sticky_note." + EnumDyeColor.byMetadata(getColor()).getTranslationKey() + ".name");
    }

    public ItemStack asItem(boolean includeData) {
        if (!includeData) return new ItemStack(StickyNoteRegistry.STICKY_NOTE, 1, getColor());
        ItemStack s = ItemStickyNote.of(getColor(), getNote(), getTextColor(), isEditable());
        ItemStickyNote.setDisplayItem(s, getDisplayItem());
        if (itemName != null) s.setStackDisplayName(itemName);
        return s;
    }

    // ------------------------------------------------------------------ placement geometry
    /** "up" on the note: world up on walls; on floors/ceilings the top points away from / toward the placer */
    public static EnumFacing up(EnumFacing side, EnumFacing facing) {
        if (side.getAxis().isHorizontal()) return EnumFacing.UP;
        return side == EnumFacing.UP ? facing.getOpposite() : facing;
    }

    /** "right" as seen when looking at the note: up x normal */
    public static EnumFacing right(EnumFacing side, EnumFacing facing) {
        Vec3i u = up(side, facing).getDirectionVec(), n = side.getDirectionVec();
        return EnumFacing.getFacingFromVector(u.getY() * n.getZ() - u.getZ() * n.getY(),
                u.getZ() * n.getX() - u.getX() * n.getZ(), u.getX() * n.getY() - u.getY() * n.getX());
    }

    public EnumFacing up() { return up(side, facing); }
    public EnumFacing right() { return right(side, facing); }

    /** centre of the note: 1/32 off the wall, a quarter block toward its quadrant's corner (calculateBoundingBox) */
    private void updateBox() {
        if (hangPos == null) return;
        Vec3i n = side.getDirectionVec(), u = up().getDirectionVec(), r = right().getDirectionVec();
        double off = 0.5 - DEPTH / 2, q = WIDTH / 2 + 0.5 / 16;
        int sx = (quadrant & 1) == 1 ? 1 : -1, sy = quadrant < 2 ? 1 : -1;
        double cx = hangPos.getX() + 0.5 - n.getX() * off + (r.getX() * sx + u.getX() * sy) * q;
        double cy = hangPos.getY() + 0.5 - n.getY() * off + (r.getY() * sx + u.getY() * sy) * q;
        double cz = hangPos.getZ() + 0.5 - n.getZ() * off + (r.getZ() * sx + u.getZ() * sy) * q;
        posX = prevPosX = lastTickPosX = cx;
        posY = prevPosY = lastTickPosY = cy;
        posZ = prevPosZ = lastTickPosZ = cz;
        EnumFacing.Axis axis = side.getAxis();
        double hx = (axis == EnumFacing.Axis.X ? DEPTH : WIDTH) / 2, hy = (axis == EnumFacing.Axis.Y ? DEPTH : WIDTH) / 2,
                hz = (axis == EnumFacing.Axis.Z ? DEPTH : WIDTH) / 2;
        setEntityBoundingBox(new AxisAlignedBB(cx - hx, cy - hy, cz - hz, cx + hx, cy + hy, cz + hz));
    }

    @Override
    public void setPosition(double x, double y, double z) {
        if (hangPos == null) super.setPosition(x, y, z);
        else updateBox();
    }

    /** room, something solid behind it (or a repeater/comparator), and no painting/frame/same-quarter note in the way */
    public boolean survives() {
        if (hangPos == null || world.collidesWithAnyBlock(getEntityBoundingBox())) return false;
        BlockPos behind = hangPos.offset(side.getOpposite());
        IBlockState s = world.getBlockState(behind);
        if (s.getBlockFaceShape(world, behind, side) != BlockFaceShape.SOLID && !s.getMaterial().isSolid() && !BlockRedstoneDiode.isDiode(s))
            return false;
        return world.getEntitiesInAABBexcluding(this, getEntityBoundingBox(), e -> e instanceof EntityHanging
                || (e instanceof EntityStickyNote && ((EntityStickyNote) e).side == side && ((EntityStickyNote) e).facing == facing
                && ((EntityStickyNote) e).quadrant == quadrant)).isEmpty();
    }

    @Override
    public void onUpdate() {
        prevPosX = posX; prevPosY = posY; prevPosZ = posZ;
        if (!world.isRemote && checkTimer++ >= 100) {
            checkTimer = 0;
            if (!isDead && !survives()) { setDead(); onBroken(null); }
        }
    }

    // ------------------------------------------------------------------ breaking
    @Override public boolean canBeCollidedWith() { return true; }
    @Override public boolean canBePushed() { return false; }

    @Override
    public boolean hitByEntity(Entity e) {
        return e instanceof EntityPlayer && attackEntityFrom(DamageSource.causePlayerDamage((EntityPlayer) e), 0F);
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (isEntityInvulnerable(source)) return false;
        if (!isDead && !world.isRemote) {
            setDead();
            markVelocityChanged();
            onBroken(source.getTrueSource());
        }
        return true;
    }

    private void onBroken(Entity breaker) {
        if (!world.getGameRules().getBoolean("doEntityDrops")) return;
        playSound(SoundEvents.BLOCK_CLOTH_BREAK, 1F, 1F);
        if (breaker instanceof EntityPlayer && ((EntityPlayer) breaker).capabilities.isCreativeMode) return;
        entityDropItem(asItem(true), 0F);
    }

    @Override
    public void move(MoverType type, double x, double y, double z) {
        if (!world.isRemote && !isDead && x * x + y * y + z * z > 0) { setDead(); onBroken(null); }
    }

    @Override
    public void addVelocity(double x, double y, double z) {
        if (!world.isRemote && !isDead && x * x + y * y + z * z > 0) { setDead(); onBroken(null); }
    }

    @Override
    public ItemStack getPickedResult(RayTraceResult target) {
        // ctrl + pick block copies the text too (the original asks the server; here the text is already on the client)
        return asItem(world.isRemote && com.dogpound.littlebigredstone.stickynote.client.StickyNoteClient.ctrlDown());
    }

    @Override public boolean isInRangeToRenderDist(double distSq) { return distSq < 64 * 64 * getRenderDistanceWeight() * getRenderDistanceWeight(); }

    // ------------------------------------------------------------------ interaction
    @Override
    public boolean processInitialInteract(EntityPlayer player, EnumHand hand) {
        if (world.isRemote) return true;
        ItemStack stack = player.getHeldItem(hand);
        if (isEditable() && (dye(player, stack) || wash(player, stack) || seal(player, stack) || display(player, stack))) return true;
        StickyNotePackets.open((EntityPlayerMP) player, StickyNoteRef.entity(this), false);
        return true;
    }

    private boolean dye(EntityPlayer player, ItemStack stack) {
        if (!player.isSneaking() || stack.getItem() != Items.DYE) return false;
        int dye = EnumDyeColor.byDyeDamage(stack.getMetadata()).getMetadata();
        if (dye == getTextColor()) return false;
        playSound(SoundEvents.ENTITY_SLIME_SQUISH, 1F, 1F);
        setTextColor(dye);
        if (!player.capabilities.isCreativeMode) stack.shrink(1);
        return true;
    }

    private boolean wash(EntityPlayer player, ItemStack stack) {
        if (!player.isSneaking() || !ItemStickyNote.isDyeWasher(stack) || isDefaultTextColor()) return false;
        playSound(SoundEvents.ITEM_BUCKET_EMPTY, 1F, 1F);
        setTextColor(StickyNoteData.defaultTextColor(getColor()));
        if (ItemStickyNote.isDyeWasherConsumed(stack) && !player.capabilities.isCreativeMode) stack.shrink(1);
        return true;
    }

    private boolean seal(EntityPlayer player, ItemStack stack) {
        if (!player.isSneaking() || !ItemStickyNote.isSealant(stack)) return false;
        setEditable(false);
        world.playSound(null, posX, posY, posZ, SoundEvents.BLOCK_SLIME_PLACE, SoundCategory.BLOCKS, 1F, 1F);
        ((WorldServer) world).spawnParticle(EnumParticleTypes.VILLAGER_HAPPY, posX, posY, posZ, 6, 0.125, 0.125, 0.125, 0.0);
        if (!player.capabilities.isCreativeMode) stack.shrink(1);
        return true;
    }

    /** any item is shown on the note (a copy, nothing is used up); sneak + empty hand takes it off */
    private boolean display(EntityPlayer player, ItemStack stack) {
        ItemStack shown = getDisplayItem();
        boolean place = !stack.isEmpty() && !(ItemStack.areItemsEqual(stack, shown) && ItemStack.areItemStackTagsEqual(stack, shown));
        boolean remove = stack.isEmpty() && player.isSneaking() && !shown.isEmpty();
        if (!place && !remove) return false;
        ItemStack copy = stack.copy();
        if (!copy.isEmpty()) copy.setCount(1);
        setDisplayItem(copy);
        world.playSound(null, posX, posY, posZ, remove ? SoundEvents.ENTITY_ITEMFRAME_REMOVE_ITEM : SoundEvents.ENTITY_ITEMFRAME_ADD_ITEM, SoundCategory.BLOCKS, 1F, 1F);
        return true;
    }

    // ------------------------------------------------------------------ saving + spawn data
    @Override
    protected void writeEntityToNBT(NBTTagCompound t) {
        if (hangPos != null) { t.setInteger("TileX", hangPos.getX()); t.setInteger("TileY", hangPos.getY()); t.setInteger("TileZ", hangPos.getZ()); }
        t.setByte("AttachedFace", (byte) side.getIndex());
        t.setByte("Facing", (byte) facing.getHorizontalIndex());
        t.setByte("Quadrant", (byte) quadrant);
        t.setByte("Color", (byte) getColor());
        t.setByte("TextColor", (byte) getTextColor());
        if (itemName != null) t.setString("ItemName", itemName);
        t.setString("StickyNote", getNote());
        t.setBoolean("Editable", isEditable());
        if (!getDisplayItem().isEmpty()) t.setTag("DisplayItem", getDisplayItem().writeToNBT(new NBTTagCompound()));
    }

    @Override
    protected void readEntityFromNBT(NBTTagCompound t) {
        hangPos = new BlockPos(t.getInteger("TileX"), t.getInteger("TileY"), t.getInteger("TileZ"));
        side = EnumFacing.byIndex(t.getByte("AttachedFace"));
        facing = EnumFacing.byHorizontalIndex(t.getByte("Facing"));
        quadrant = t.getByte("Quadrant") & 3;
        dataManager.set(COLOR, (byte) (t.getByte("Color") & 15));
        setTextColor(t.getByte("TextColor"));
        itemName = t.hasKey("ItemName") ? t.getString("ItemName") : null;
        setNote(t.getString("StickyNote"));
        setEditable(t.getBoolean("Editable"));
        setDisplayItem(t.hasKey("DisplayItem") ? new ItemStack(t.getCompoundTag("DisplayItem")) : ItemStack.EMPTY);
        updateBox();
    }

    @Override
    public void writeSpawnData(ByteBuf buf) {
        buf.writeLong(hangPos == null ? 0 : hangPos.toLong());
        buf.writeByte(side.getIndex() | facing.getHorizontalIndex() << 3 | quadrant << 6);
        ByteBufUtils.writeUTF8String(buf, itemName == null ? "" : itemName);
    }

    @Override
    public void readSpawnData(ByteBuf buf) {
        hangPos = BlockPos.fromLong(buf.readLong());
        int b = buf.readUnsignedByte();
        side = EnumFacing.byIndex(b & 7);
        facing = EnumFacing.byHorizontalIndex(b >> 3 & 7);
        quadrant = b >> 6 & 3;
        String name = ByteBufUtils.readUTF8String(buf);
        itemName = name.isEmpty() ? null : name;
        updateBox();
    }
}
