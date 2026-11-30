package com.chigusa.jsnboss.effect;

import com.chigusa.jsnboss.BossConstants;
import com.chigusa.jsnboss.registry.ModEffects;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;

/**
 * 断食：かかっているあいだは食べ物を食べられない（夜翼の大怪鳥の爆撃で8秒）。
 * ポーションや牛乳は飲める（牛乳で治る）。
 */
@EventBusSubscriber(modid = BossConstants.MODID)
public class FastingEffect extends MobEffect {
    public FastingEffect() {
        super(MobEffectCategory.HARMFUL, 0x8A5A2A, ParticleTypes.SMOKE);
    }

    @SubscribeEvent
    public static void onUse(LivingEntityUseItemEvent.Start event) {
        if (!event.getItem().has(DataComponents.FOOD)) return;
        if (!event.getEntity().hasEffect(ModEffects.FASTING)) return;
        event.setCanceled(true);
        if (event.getEntity() instanceof Player p && p.level().isClientSide)
            p.displayClientMessage(Component.translatable("message.jsnboss.fasting").withStyle(ChatFormatting.GOLD), true);
    }
}
