package com.chigusa.jsnboss.client;

import com.chigusa.jsnboss.BossConstants;
import com.chigusa.jsnboss.entity.KelpieEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;

/** 第2形態は体がもっと透き通ったテクスチャ */
public class KelpieModel extends DefaultedEntityGeoModel<KelpieEntity> {
    private static final ResourceLocation PHASE2 = BossConstants.id("textures/entity/kelpie_phase2.png");

    public KelpieModel() {
        super(BossConstants.id("kelpie"), false);
    }

    @Override
    public ResourceLocation getTextureResource(KelpieEntity entity) {
        return entity.isPhase2() ? PHASE2 : super.getTextureResource(entity);
    }
}
