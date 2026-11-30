package com.chigusa.jsnboss.client;

import net.minecraft.client.Minecraft;
import net.minecraft.world.effect.MobEffects;

/** エンティティ側から使う、クライアントだけの確認 */
public final class ClientChecks {
    private ClientChecks() {}

    /** 自分（画面のプレイヤー）に暗視がついているか */
    public static boolean localHasNightVision() {
        var p = Minecraft.getInstance().player;
        return p != null && p.hasEffect(MobEffects.NIGHT_VISION);
    }
}
