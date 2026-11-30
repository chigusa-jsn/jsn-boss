package com.chigusa.jsnboss.client;

import com.chigusa.jsnboss.BossConstants;
import com.chigusa.jsnboss.entity.GiantFrogEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/** 毒沼の大ガエル。第2形態は毒が回ったテクスチャ（目が赤く、体じゅうが光る） */
public class GiantFrogRenderer extends GeoEntityRenderer<GiantFrogEntity> {
    public GiantFrogRenderer(EntityRendererProvider.Context context) {
        super(context, new Model());
        addRenderLayer(new AutoGlowingGeoLayer<>(this));
        this.shadowRadius = 1.4F;
    }

    @Override
    protected float getDeathMaxRotation(GiantFrogEntity entity) {
        return 0.0F;
    }

    private static class Model extends DefaultedEntityGeoModel<GiantFrogEntity> {
        private static final ResourceLocation PHASE2 = BossConstants.id("textures/entity/giant_frog_phase2.png");

        Model() {
            super(BossConstants.id("giant_frog"), false);
        }

        @Override
        public ResourceLocation getTextureResource(GiantFrogEntity entity) {
            return entity.isPhase2() ? PHASE2 : super.getTextureResource(entity);
        }
    }
}
