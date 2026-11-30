package com.chigusa.jsnboss.client;

import com.chigusa.jsnboss.BossConstants;
import com.chigusa.jsnboss.entity.AbstractBoss;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/** geo / animations / textures の entity/&lt;id&gt; をそのまま使うボスの見た目（_glowmask を光らせる） */
public class SimpleBossRenderer<T extends AbstractBoss> extends GeoEntityRenderer<T> {
    public SimpleBossRenderer(EntityRendererProvider.Context context, String id, float shadow) {
        super(context, new DefaultedEntityGeoModel<>(BossConstants.id(id), false));
        if (context.getResourceManager().getResource(BossConstants.id("textures/entity/" + id + "_glowmask.png")).isPresent())
            addRenderLayer(new AutoGlowingGeoLayer<>(this));
        this.shadowRadius = shadow;
    }

    @Override
    protected float getDeathMaxRotation(T entity) {
        return 0.0F;
    }
}
