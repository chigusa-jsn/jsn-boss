package com.chigusa.jsnboss;

import com.chigusa.jsnboss.entity.AbstractBoss;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * オリジナルボスの攻撃は、守りを固めたプレイヤーにも通るようにする。
 *  ・防具無視：防具で減る分の {@value #ARMOR_PIERCE} を無視（直接攻撃・飛び道具・魔法すべて）
 *  ・固定ダメージ：どんな守り（防具・軽減・吸収ハート）も関係なく、最後に足すダメージ。ボスの強さ（最大HP）で 1〜6
 *  盾で完全に防いだときは、固定ダメージも入らない。
 */
@EventBusSubscriber(modid = BossConstants.MODID)
public final class BossDamage {
    public static final float ARMOR_PIERCE = 0.4F;

    /** この攻撃をしたボス（飛び道具なら撃ったボス） */
    static AbstractBoss bossOf(Entity src, Entity direct) {
        if (src instanceof AbstractBoss b) return b;
        if (direct instanceof AbstractBoss b) return b;
        if (direct instanceof Projectile pr && pr.getOwner() instanceof AbstractBoss b) return b;
        return null;
    }

    /** ボスの強さに合わせた固定ダメージ（1 = ハート半分） */
    public static float fixedFor(AbstractBoss b) {
        float hp = b.getMaxHealth();
        if (hp < 200) return 1;
        return Math.max(2, Math.min(6, Math.round(hp / 500F)));
    }

    @SubscribeEvent
    public static void onIncoming(LivingIncomingDamageEvent e) {
        if (!(e.getEntity() instanceof Player)) return;
        if (bossOf(e.getSource().getEntity(), e.getSource().getDirectEntity()) == null) return;
        e.addReductionModifier(DamageContainer.Reduction.ARMOR, (c, red) -> red * (1 - ARMOR_PIERCE));
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDamage(LivingDamageEvent.Pre e) {
        if (!(e.getEntity() instanceof Player)) return;
        AbstractBoss b = bossOf(e.getSource().getEntity(), e.getSource().getDirectEntity());
        if (b == null) return;
        DamageContainer c = e.getContainer();
        if (c.getOriginalDamage() <= 0 || c.getBlockedDamage() >= c.getOriginalDamage()) return;   // 盾で防いだ
        e.setNewDamage(e.getNewDamage() + fixedFor(b));
    }

    private BossDamage() {}
}
