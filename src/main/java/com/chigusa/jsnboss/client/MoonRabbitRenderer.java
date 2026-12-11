package com.chigusa.jsnboss.client;

import com.chigusa.jsnboss.BossConstants;
import com.chigusa.jsnboss.dungeon.moon.MoonRabbit;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/** 月うさぎの見た目 */
public class MoonRabbitRenderer extends GeoEntityRenderer<MoonRabbit> {
    public MoonRabbitRenderer(EntityRendererProvider.Context context) {
        super(context, new DefaultedEntityGeoModel<>(BossConstants.id("moon_rabbit"), false));
        this.shadowRadius = 0.3F;
    }
}
