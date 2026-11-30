package com.chigusa.jsnboss.client;

import com.chigusa.jsnboss.BossConstants;
import com.chigusa.jsnboss.entity.BubbleEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** 泡：いつもこちらを向いた半透明の丸。相手を閉じ込めているときは大きくなり、ぷるぷる揺れる */
public class BubbleRenderer extends EntityRenderer<BubbleEntity> {
    private static final ResourceLocation TEX = BossConstants.id("textures/entity/bubble.png");
    private static final RenderType TYPE = RenderType.entityTranslucent(TEX);

    public BubbleRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.0F;
    }

    @Override
    public void render(BubbleEntity entity, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        float t = entity.tickCount + partialTick;
        float s = (entity.holding() ? 2.6F : 1.5F) * (1.0F + Mth.sin(t * 0.4F) * 0.04F);
        pose.pushPose();
        pose.translate(0, 0.85, 0);
        pose.mulPose(this.entityRenderDispatcher.cameraOrientation());
        pose.scale(s, s, s);
        PoseStack.Pose last = pose.last();
        VertexConsumer vc = buffers.getBuffer(TYPE);
        vertex(vc, last, light, -0.5F, -0.5F, 0, 1);
        vertex(vc, last, light, 0.5F, -0.5F, 1, 1);
        vertex(vc, last, light, 0.5F, 0.5F, 1, 0);
        vertex(vc, last, light, -0.5F, 0.5F, 0, 0);
        pose.popPose();
        super.render(entity, yaw, partialTick, pose, buffers, light);
    }

    private static void vertex(VertexConsumer vc, PoseStack.Pose pose, int light, float x, float y, int u, int v) {
        vc.addVertex(pose, x, y, 0.0F).setColor(-1).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light).setNormal(pose, 0.0F, 1.0F, 0.0F);
    }

    @Override
    public ResourceLocation getTextureLocation(BubbleEntity entity) {
        return TEX;
    }
}
