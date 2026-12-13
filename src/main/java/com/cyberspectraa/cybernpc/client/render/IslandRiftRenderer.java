package com.cyberspectraa.cybernpc.client.render;

import com.cyberspectraa.cybernpc.block.IslandRiftBlock;
import com.cyberspectraa.cybernpc.rift.RiftBlockEntity;
import com.cyberspectraa.cybernpc.rift.RiftGeometry;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/** Pixel-aligned animated void, with a narrow secondary plane for side-on depth. */
public final class IslandRiftRenderer implements BlockEntityRenderer<RiftBlockEntity> {
    private static final ResourceLocation TEXTURE =
            new ResourceLocation("cybernpc", "textures/block/rift_grand.png");
    private static final int FRAMES = 8;
    private static final ResourceLocation PIXEL =
            new ResourceLocation("cybernpc", "textures/block/rift_fragment.png");

    public IslandRiftRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public boolean shouldRenderOffScreen(RiftBlockEntity rift) { return true; }

    @Override
    public int getViewDistance() { return 80; }

    @Override
    public void render(RiftBlockEntity rift, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int light, int overlay) {
        if (rift.getLevel() == null || !RiftGeometry.intact(rift.getLevel(), rift.getBlockPos())) return;
        long tick = rift.getLevel().getGameTime();
        int frame = (int)Math.floorMod(tick / 5L, FRAMES);
        float v0 = (frame * 64 + 0.5F) / 512F;
        float v1 = (frame * 64 + 63.5F) / 512F;

        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        // Positive 90 degrees turns local X towards negative Z.
        float rotation = switch (rift.getBlockState().getValue(IslandRiftBlock.FACING)) {
            case EAST -> -90F;
            case SOUTH -> 180F;
            case WEST -> 90F;
            default -> 0F;
        };
        pose.mulPose(Axis.YP.rotationDegrees(rotation));
        VertexConsumer out = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));

        // The full-size face remains sharp, while a narrow crossed face
        // prevents the tear vanishing into a line from a side-on camera.
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(90F));
        quad(pose, out, 0.56F, v0, v1, 145, 135, 190);
        pose.popPose();
        quad(pose, out, RiftGeometry.WIDTH, v0, v1, 255, 255, 255);
        drawFragments(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(PIXEL)),
                (tick % 2400L) + partialTick);
        pose.popPose();
    }

    /** A fixed, small budget of drifting pixel fragments, all purely cosmetic. */
    private static void drawFragments(PoseStack pose, VertexConsumer out, float time) {
        for (int i = 0; i < 16; i++) {
            double phase = time * 0.031 + i * 2.399963;
            double lift = ((time * 0.009 + i * 0.618034) % 1.0);
            double y = 0.15 + lift * 3.7;
            double radius = 0.75 + 0.60 * Math.sin(Math.PI * lift);
            float size = (float)(0.035 + 0.045 * (0.5 + 0.5 * Math.sin(phase * 1.7)));
            int r = i % 3 == 0 ? 83 : (i % 3 == 1 ? 154 : 206);
            int g = i % 3 == 0 ? 214 : (i % 3 == 1 ? 72 : 106);
            int b = 255;
            pose.pushPose();
            pose.translate(Math.cos(phase) * radius, y, Math.sin(phase) * 0.48);
            pose.mulPose(Axis.YP.rotationDegrees((float)(phase * 57.2958)));
            pose.mulPose(Axis.ZP.rotationDegrees((float)(phase * 22)));
            vertex(pose,out,-size,-size,0,0,1,r,g,b);
            vertex(pose,out,size,-size,0,1,1,r,g,b);
            vertex(pose,out,size,size,0,1,0,r,g,b);
            vertex(pose,out,-size,size,0,0,0,r,g,b);
            pose.popPose();
        }
    }

    private static void quad(PoseStack pose, VertexConsumer out, float width,
                             float v0, float v1, int r, int g, int b) {
        float h = RiftGeometry.HEIGHT, half = width / 2F;
        vertex(pose, out, -half, 0, 0, 0, v1, r,g,b);
        vertex(pose, out, half, 0, 0, 1, v1, r,g,b);
        vertex(pose, out, half, h, 0, 1, v0, r,g,b);
        vertex(pose, out, -half, h, 0, 0, v0, r,g,b);
    }

    private static void vertex(PoseStack pose, VertexConsumer out, float x, float y, float z,
                               float u, float v, int r, int g, int b) {
        PoseStack.Pose matrix = pose.last();
        out.vertex(matrix.pose(), x,y,z).color(r,g,b,255).uv(u,v)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT)
                .normal(matrix.normal(),0,0,1).endVertex();
    }
}
