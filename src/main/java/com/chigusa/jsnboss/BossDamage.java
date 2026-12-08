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

    // ================= ボスごとの「固定ダメージ技」 =================
    // 技の最中に当たったダメージは、防具・エンチャント・効果（耐性など）・盾を無視して、ボスの格で決まった量になる
    // （炎の騎士の蒼炎の火柱と同じ扱い。jsn-craft のダメージ軽減・吸収ハート・不死のトーテムは効く）

    private record Sig(java.util.Set<String> attacks, float amount) {}

    private static final java.util.Map<String, Sig> SIGNATURE = new java.util.HashMap<>();

    private static void sig(String cls, float amount, String... attacks) {
        SIGNATURE.put(cls, new Sig(java.util.Set.of(attacks), amount));
    }

    static {
        // 格1：10
        sig("MushroomKingEntity", 10, "SPORE_BURST");
        // 格2：15
        sig("IceWitchEntity", 15, "ABSOLUTE_ZERO");
        sig("DarkMageEntity", 15, "ABYSS");
        sig("SkeletonTwinEntity", 15, "WARP_SLAM");
        sig("SkeletonKnightEntity", 15, "PHANTOM");
        sig("GiantFrogEntity", 15, "LEAP");
        sig("KelpieEntity", 15, "BIG_WAVE");
        // 格3：25
        sig("ZombieKingEntity", 25, "HANDS");
        sig("BladeDragonEntity", 25, "DIVE");
        sig("WhiteFoxEntity", 25, "PILLAR");
        sig("WindCatEntity", 25, "AIR_JUMP");
        sig("EnderSentinelEntity", 25, "COLLAPSE");
        sig("CreeperMotherEntity", 25, "CHAIN");
        sig("NightBirdEntity", 25, "DIVE");
        // 格4：30
        sig("ThunderLionEntity", 30, "LIGHTNING");
        sig("RockGiantEntity", 30, "THROW");
        sig("FenrirEntity", 30, "POUNCE");
        sig("IronSpiderEntity", 30, "MAIN_CANNON");
        sig("MinotaurEntity", 30, "MAGIC_CIRCLE");
        sig("MinotaurSplitEntity", 30, "MAGIC_CIRCLE");
        // 格5：35
        sig("FallenValkyrieEntity", 35, "PRISON");
        // 格6（レイド）：50
        sig("YggdrasilEntity", 50, "PULSE", "LIGHT_PILLARS");
        sig("YggdrasilSpiritEntity", 50, "EIGHT");
    }

    private static final java.util.Map<Class<?>, java.lang.reflect.Field> ATTACK_FIELD = new java.util.HashMap<>();

    /** ボスが今している技の名前（なければ ""） */
    static String attackOf(AbstractBoss b) {
        java.lang.reflect.Field f = ATTACK_FIELD.computeIfAbsent(b.getClass(), c -> {
            for (Class<?> k = c; k != null && k != Object.class; k = k.getSuperclass()) {
                try {
                    java.lang.reflect.Field x = k.getDeclaredField("attack");
                    x.setAccessible(true);
                    return x;
                } catch (NoSuchFieldException ignored) {
                }
            }
            return null;
        });
        if (f == null) return "";
        try {
            Object v = f.get(b);
            return v instanceof Enum<?> en ? en.name() : "";
        } catch (Exception ex) {
            return "";
        }
    }

    /** この攻撃が固定ダメージ技なら、その量（ちがえば 0） */
    static float signatureAmount(AbstractBoss b) {
        Sig s = SIGNATURE.get(b.getClass().getSimpleName());
        if (s == null) return 0;
        return s.attacks().contains(attackOf(b)) ? s.amount() : 0;
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onSignature(LivingIncomingDamageEvent e) {
        if (!(e.getEntity() instanceof Player)) return;
        if (e.getSource().is(com.chigusa.jsnboss.registry.ModDamageTypes.BLUE_FIRE)) return;   // もともと固定
        AbstractBoss b = bossOf(e.getSource().getEntity(), e.getSource().getDirectEntity());
        if (b == null) return;
        float amount = signatureAmount(b);
        if (amount <= 0) return;
        e.setAmount(amount);
        // jsn-Craft の防御計算にも「この一撃は軽減しない」と知らせる
        e.getEntity().getPersistentData().putLong(TRUE_HIT_KEY, e.getEntity().level().getGameTime());
        e.addReductionModifier(DamageContainer.Reduction.ARMOR, (c, red) -> 0);
        e.addReductionModifier(DamageContainer.Reduction.ENCHANTMENTS, (c, red) -> 0);
        e.addReductionModifier(DamageContainer.Reduction.MOB_EFFECTS, (c, red) -> 0);
    }

    /** 固定ダメージ技は盾でも防げない */
    @SubscribeEvent
    public static void onShield(net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent e) {
        if (!(e.getEntity() instanceof Player)) return;
        AbstractBoss b = bossOf(e.getDamageSource().getEntity(), e.getDamageSource().getDirectEntity());
        if (b != null && signatureAmount(b) > 0) e.setBlocked(false);
    }

    @SubscribeEvent
    public static void onIncoming(LivingIncomingDamageEvent e) {
        if (!(e.getEntity() instanceof Player)) return;
        if (bossOf(e.getSource().getEntity(), e.getSource().getDirectEntity()) == null) return;
        e.addReductionModifier(DamageContainer.Reduction.ARMOR, (c, red) -> red * (1 - ARMOR_PIERCE));
        // jsn-Craft の防御計算にも「ボスの貫通つき」と知らせる（防具強度で減らせる）
        e.getEntity().getPersistentData().putLong(PIERCE_KEY, e.getEntity().level().getGameTime());
    }

    /** jsn-Craft と共有する目印（その tick の一撃に付く） */
    public static final String TRUE_HIT_KEY = "jsn_true_hit", PIERCE_KEY = "jsn_boss_pierce";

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
