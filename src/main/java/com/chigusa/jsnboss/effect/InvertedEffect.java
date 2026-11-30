package com.chigusa.jsnboss.effect;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

/**
 * 反転：かかっているあいだは前後・左右の操作が逆になる（光の白狐の魔法陣）。
 * 入力の反転はクライアント側（{@code client.InvertedControls}）でやる。牛乳で治る。
 */
public class InvertedEffect extends MobEffect {
    public InvertedEffect() {
        super(MobEffectCategory.HARMFUL, 0xC86BFF, ParticleTypes.WITCH);
    }
}
