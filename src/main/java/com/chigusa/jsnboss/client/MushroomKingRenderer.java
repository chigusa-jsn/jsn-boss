package com.chigusa.jsnboss.client;

import com.chigusa.jsnboss.BossConstants;
import com.chigusa.jsnboss.entity.MushroomKingEntity;
import com.chigusa.jsnboss.entity.MushroomMinionEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/** キノコの王様（第2形態は赤紫のかさ）と、同じモデルを小さくした子分（冠なし） */
public class MushroomKingRenderer extends GeoEntityRenderer<MushroomKingEntity> {
    public MushroomKingRenderer(EntityRendererProvider.Context context) {
        super(context, new KingModel());
        addRenderLayer(new AutoGlowingGeoLayer<>(this));
        this.shadowRadius = 1.2F;
    }

    @Override
    protected float getDeathMaxRotation(MushroomKingEntity entity) {
        return 0.0F;
    }

    /** 冠を出すか隠すか（子分と同じモデルを使い回すので、毎回決める） */
    static void showCrown(software.bernie.geckolib.model.GeoModel<?> model, boolean show) {
        GeoBone crown = model.getAnimationProcessor().getBone("crown");
        if (crown != null) crown.setHidden(!show);
    }

    private static class KingModel extends DefaultedEntityGeoModel<MushroomKingEntity> {
        private static final ResourceLocation PHASE2 = BossConstants.id("textures/entity/mushroom_king_phase2.png");

        KingModel() {
            super(BossConstants.id("mushroom_king"), false);
        }

        @Override
        public ResourceLocation getTextureResource(MushroomKingEntity entity) {
            return entity.isPhase2() ? PHASE2 : super.getTextureResource(entity);
        }

        @Override
        public void setCustomAnimations(MushroomKingEntity animatable, long instanceId, AnimationState<MushroomKingEntity> state) {
            super.setCustomAnimations(animatable, instanceId, state);
            showCrown(this, true);
        }
    }

    /** 子分：王様の 0.35 倍、冠なし */
    public static class Minion extends GeoEntityRenderer<MushroomMinionEntity> {
        public Minion(EntityRendererProvider.Context context) {
            super(context, new MinionModel());
            addRenderLayer(new AutoGlowingGeoLayer<>(this));
            withScale(0.35F);
            this.shadowRadius = 0.4F;
        }
    }

    private static class MinionModel extends DefaultedEntityGeoModel<MushroomMinionEntity> {
        MinionModel() {
            super(BossConstants.id("mushroom_king"), false);
        }

        @Override
        public void setCustomAnimations(MushroomMinionEntity animatable, long instanceId, AnimationState<MushroomMinionEntity> state) {
            super.setCustomAnimations(animatable, instanceId, state);
            showCrown(this, false);
        }
    }
}
