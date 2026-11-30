package com.chigusa.jsnboss.client;

import com.chigusa.jsnboss.BossConstants;
import com.chigusa.jsnboss.dragon.AscendedDragon;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EnderDragonRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.phys.Vec3;

/**
 * エンダードラゴンの見た目。五つ首の終焉竜のときだけ、形態に合わせて首を足して描く。
 * 第2形態：炎（赤）・氷（水色）の2本、第3形態：さらに雷（金）・星（白金）の2本。
 * 首の位置は AscendedDragon.headPos と同じ計算（技もこの位置から出る）。
 */
public class AscendedDragonRenderer extends EnderDragonRenderer {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(BossConstants.id("ascended_head"), "main");
    private static final ResourceLocation TEX = BossConstants.id("textures/entity/ascended_head.png");
    private static final ResourceLocation EYES = BossConstants.id("textures/entity/ascended_head_eyes.png");
    /** 首ごとの色（1:炎、2:氷、3:雷、4:星） */
    private static final int[] TINT = {0xFFFFFFFF, 0xFFFF7040, 0xFF8FE8FF, 0xFFFFE060, 0xFFFFF4D8};

    private final ModelPart head, neck;

    public AscendedDragonRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        ModelPart root = ctx.bakeLayer(LAYER);
        this.head = root.getChild("head");
        this.neck = root.getChild("neck");
    }

    /** 頭（前は +Z）と首の1節 */
    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition h = root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-8, -8, -8, 16, 16, 16)
                .texOffs(0, 32).addBox(-6, -2, 8, 12, 5, 14)
                .texOffs(0, 52).addBox(-6, 3, 8, 12, 4, 12), PartPose.ZERO);
        h.addOrReplaceChild("horn_l", CubeListBuilder.create().texOffs(52, 32).addBox(-1, -1, -8, 2, 2, 8),
                PartPose.offsetAndRotation(5, -7, -4, 0.5F, 0.3F, 0));
        h.addOrReplaceChild("horn_r", CubeListBuilder.create().texOffs(52, 32).addBox(-1, -1, -8, 2, 2, 8),
                PartPose.offsetAndRotation(-5, -7, -4, 0.5F, -0.3F, 0));
        // 首の1節：長さ1ブロック（+Z 方向）。節ごとに向きと長さを合わせて、すき間なくつなげる
        root.addOrReplaceChild("neck", CubeListBuilder.create().texOffs(64, 0).addBox(-5, -5, 0, 10, 10, 16), PartPose.ZERO);
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    public void render(EnderDragon d, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        if (!AscendedDragon.isClient(d)) {
            super.render(d, yaw, partial, pose, buffers, light);
            return;
        }
        // 終焉竜は体ごと大きく（長さ1.26倍 ≒ 体積2倍）
        pose.pushPose();
        pose.scale(AscendedDragon.SIZE, AscendedDragon.SIZE, AscendedDragon.SIZE);
        super.render(d, yaw, partial, pose, buffers, light);
        if (d.deathTime <= 120) renderHeads(d, partial, pose, buffers, light);
        pose.popPose();
    }

    private void renderHeads(EnderDragon d, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        int stage = AscendedDragon.stageOf(d);
        int extra = stage >= 3 ? 4 : stage == 2 ? 2 : 0;
        if (extra == 0) return;

        Vec3 me = new Vec3(Mth.lerp(partial, d.xo, d.getX()), Mth.lerp(partial, d.yo, d.getY()), Mth.lerp(partial, d.zo, d.getZ()));
        Vec3 fwd = AscendedDragon.forwardOf(d, partial);
        Vec3 side = new Vec3(-fwd.z, 0, fwd.x);
        Vec3 base = AscendedDragon.neckBase(d, partial);
        float facing = (float) Math.atan2(fwd.x, fwd.z);
        float time = d.tickCount + partial;
        int hurt = OverlayTexture.pack(0.0F, d.hurtTime > 0);

        for (int i = 1; i <= extra; i++) {
            Vec3 hp = AscendedDragon.headPos(d, i, partial).add(0, Math.sin(time * 0.08 + i) * 0.3, 0);
            double s = (i == 1 || i == 3) ? -1 : 1;
            Vec3 shoulder = base.add(side.scale(s * (i <= 2 ? 0.8 : 1.6))).subtract(fwd.scale(0.8));
            // 首：肩から頭までをなめらかな曲線にして、8つの節をすき間なくつなぐ
            int seg = 8;
            Vec3[] pts = new Vec3[seg + 1];
            for (int k = 0; k <= seg; k++) {
                double f = k / (double) seg;
                pts[k] = shoulder.lerp(hp, f).add(0, Math.sin(f * Math.PI) * 0.8, 0);
            }
            for (int k = 0; k < seg; k++) {
                Vec3 a = pts[k], b = pts[k + 1];
                Vec3 dv = b.subtract(a);
                double len = dv.length();
                if (len < 1e-3) continue;
                Vec3 at = a.subtract(me);
                float yawN = (float) Math.atan2(dv.x, dv.z);
                float pitchN = (float) -Math.asin(Mth.clamp(dv.y / len, -1, 1));
                float sc = (float) (1.2 - (k / (double) seg) * 0.35);
                pose.pushPose();
                pose.translate(at.x, at.y, at.z);
                pose.mulPose(Axis.YP.rotation(yawN));
                pose.mulPose(Axis.XP.rotation(pitchN));
                pose.scale(sc, sc, (float) (len * 1.2));     // 少し重ねてつなぎ目を消す
                neck.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(TEX)), light, hurt, TINT[i]);
                pose.popPose();
            }
            // 頭
            Vec3 at = hp.subtract(me);
            pose.pushPose();
            pose.translate(at.x, at.y, at.z);
            pose.mulPose(Axis.YP.rotation(facing + (float) (s * (i <= 2 ? 0.08 : 0.18))));
            pose.mulPose(Axis.XP.rotation((float) Math.sin(time * 0.1 + i * 1.3) * 0.12F));
            pose.scale(-1, -1, 1);     // モデルの決まり（Y が下向き）に合わせる
            head.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(TEX)), light, hurt, TINT[i]);
            head.render(pose, buffers.getBuffer(RenderType.eyes(EYES)), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, TINT[i]);
            pose.popPose();
        }
    }
}
