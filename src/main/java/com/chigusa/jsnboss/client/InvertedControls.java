package com.chigusa.jsnboss.client;

import com.chigusa.jsnboss.BossConstants;
import com.chigusa.jsnboss.registry.ModEffects;
import net.minecraft.client.player.Input;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;

/** 反転がついているあいだ、前後・左右の入力を逆にする */
@EventBusSubscriber(modid = BossConstants.MODID, value = Dist.CLIENT)
public final class InvertedControls {
    private InvertedControls() {}

    @SubscribeEvent
    public static void onInput(MovementInputUpdateEvent event) {
        if (!event.getEntity().hasEffect(ModEffects.INVERTED)) return;
        Input in = event.getInput();
        in.forwardImpulse = -in.forwardImpulse;
        in.leftImpulse = -in.leftImpulse;
        boolean up = in.up, left = in.left;
        in.up = in.down;
        in.down = up;
        in.left = in.right;
        in.right = left;
    }
}
