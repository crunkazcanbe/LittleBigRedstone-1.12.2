package com.dogpound.littlebigredstone.stickynote.client;

import com.dogpound.littlebigredstone.Tags;
import com.dogpound.littlebigredstone.stickynote.EntityStickyNote;
import com.dogpound.littlebigredstone.stickynote.StickyNoteData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GLAllocation;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.Vec3i;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.opengl.GL11;

import java.nio.FloatBuffer;

/**
 * A flat 7/16 square on the wall: the paper (front of the 16x16 texture at 0,7), two text lines tinted with the text
 * colour while it has text and no display item, and the display item flattened onto it at quarter size
 * (StickyNoteEntityRenderer, Swedz, MIT). Drawn in a basis where x = note right, y = note up, z = out of the wall.
 */
@SideOnly(Side.CLIENT)
public class RenderStickyNote extends Render<EntityStickyNote> {
    private static final ResourceLocation[] TEX = new ResourceLocation[16];
    private static final ResourceLocation TEXT = new ResourceLocation(Tags.MOD_ID, "textures/entity/sticky_note_text.png");
    static {
        for (EnumDyeColor c : EnumDyeColor.values())
            TEX[c.getMetadata()] = new ResourceLocation(Tags.MOD_ID, "textures/entity/sticky_note_" + c.getName() + ".png");
    }
    private static final FloatBuffer MATRIX = GLAllocation.createDirectFloatBuffer(16);
    private static final float HALF = 7F / 32F, U0 = 0F, U1 = 7F / 16F, V0 = 7F / 16F, V1 = 14F / 16F;

    public RenderStickyNote(RenderManager manager) { super(manager); }

    @Override protected ResourceLocation getEntityTexture(EntityStickyNote e) { return TEX[e.getColor()]; }

    @Override
    public void doRender(EntityStickyNote e, double x, double y, double z, float yaw, float partialTicks) {
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, z);
        Vec3i r = e.right().getDirectionVec(), u = e.up().getDirectionVec(), n = e.getSide().getDirectionVec();
        MATRIX.clear();
        MATRIX.put(new float[]{r.getX(), r.getY(), r.getZ(), 0, u.getX(), u.getY(), u.getZ(), 0, n.getX(), n.getY(), n.getZ(), 0, 0, 0, 0, 1});
        MATRIX.flip();
        GlStateManager.multMatrix(MATRIX);

        bindEntityTexture(e);
        quad(-0.02F, 0xFFFFFFFF);
        ItemStack shown = e.getDisplayItem();
        if (!e.getNote().isEmpty() && shown.isEmpty()) {
            bindTexture(TEXT);
            GlStateManager.enableBlend();
            quad(-0.019F, 0xFF000000 | StickyNoteData.textRgb(e.getTextColor()));
            GlStateManager.disableBlend();
        }
        if (!shown.isEmpty()) {
            GlStateManager.pushMatrix();
            GlStateManager.translate(0F, -1F / 32F, -0.0185F);
            GlStateManager.scale(0.25F, 0.25F, 0.01F);
            GlStateManager.enableRescaleNormal();
            Minecraft.getMinecraft().getRenderItem().renderItem(shown, ItemCameraTransforms.TransformType.GUI);
            GlStateManager.disableRescaleNormal();
            GlStateManager.popMatrix();
        }
        GlStateManager.popMatrix();
        super.doRender(e, x, y, z, yaw, partialTicks);
    }

    /** the 7x7 front of the texture, counter-clockwise as seen from the front */
    private static void quad(float depth, int argb) {
        float a = (argb >>> 24) / 255F, rr = (argb >> 16 & 255) / 255F, g = (argb >> 8 & 255) / 255F, b = (argb & 255) / 255F;
        Tessellator t = Tessellator.getInstance();
        BufferBuilder buf = t.getBuffer();
        buf.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR_NORMAL);
        buf.pos(-HALF, HALF, depth).tex(U0, V0).color(rr, g, b, a).normal(0F, 0F, 1F).endVertex();
        buf.pos(-HALF, -HALF, depth).tex(U0, V1).color(rr, g, b, a).normal(0F, 0F, 1F).endVertex();
        buf.pos(HALF, -HALF, depth).tex(U1, V1).color(rr, g, b, a).normal(0F, 0F, 1F).endVertex();
        buf.pos(HALF, HALF, depth).tex(U1, V0).color(rr, g, b, a).normal(0F, 0F, 1F).endVertex();
        t.draw();
    }
}
