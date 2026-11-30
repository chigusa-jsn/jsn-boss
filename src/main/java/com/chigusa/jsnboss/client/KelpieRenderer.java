package com.chigusa.jsnboss.client;

import com.chigusa.jsnboss.entity.KelpieEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/** たてがみ・尻尾・脚の波が半透明の水なので、いつも半透明で描く */
public class KelpieRenderer extends GeoEntityRenderer<KelpieEntity> {
    public KelpieRenderer(EntityRendererProvider.Context context) {
        super(context, new KelpieModel());
        addRenderLayer(new AutoGlowingGeoLayer<>(this));
        this.shadowRadius = 1.3F;
    }

    @Override
    public RenderType getRenderType(KelpieEntity animatable, ResourceLocation texture, MultiBufferSource bufferSource, float partialTick) {
        return RenderType.entityTranslucent(texture);
    }

    @Override
    protected float getDeathMaxRotation(KelpieEntity entity) {
        return 0.0F;
    }
}
