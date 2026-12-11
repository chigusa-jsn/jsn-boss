package com.chigusa.jsnboss.dungeon.moon;

import com.chigusa.jsnboss.entity.BoulderEntity;
import com.chigusa.jsnboss.dungeon.DungeonMob;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** 隕石ゴーレム（中ボス・HP900）。大きなクレーターの底で眠る隕石の巨人。叩きつけ、なぎ払い、岩投げ、隕石を降らせる */
public class MeteorGolem extends DungeonMob {
    static final Move SMASH = new Move("smash", 32, 50, 0, 4.5, 4, false);
    static final Move SWIPE = new Move("swipe", 24, 30, 0, 4.0, 4, false);
    static final Move THROW = new Move("throw", 30, 70, 5, 22, 3, true);
    static final Move METEOR = new Move("meteor", 40, 160, 0, 18, 2, false);
    private static final List<Move> MOVES = List.of(SMASH, SWIPE, THROW, METEOR);

    public MeteorGolem(EntityType<? extends Monster> type, Level level) {
        super(type, level, Tier.MID, BossEvent.BossBarColor.RED);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 900.0).add(Attributes.ARMOR, 16.0).add(Attributes.ARMOR_TOUGHNESS, 4.0)
                .add(Attributes.ATTACK_DAMAGE, 16.0).add(Attributes.MOVEMENT_SPEED, 0.2)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0).add(Attributes.FOLLOW_RANGE, 32.0).add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override protected List<Move> moves() { return MOVES; }

    @Override
    protected void tickMove(Move m, int t, LivingEntity target) {
        if (m == SMASH) {
            if (t == 17) {
                Vec3 at = position().add(forward().scale(2.5));
                for (LivingEntity e : inRadius(at, 3.5, 3)) if (damage(e, 18.0F, 0.6)) { launch(e, 0.5); e.igniteForSeconds(3); }
                if (level() instanceof ServerLevel sl) {
                    sl.sendParticles(ParticleTypes.EXPLOSION, at.x, getY() + 0.3, at.z, 3, 1, 0.1, 1, 0);
                    sl.sendParticles(ParticleTypes.FLAME, at.x, getY() + 0.3, at.z, 40, 2, 0.1, 2, 0.05);
                }
                playSound(SoundEvents.GENERIC_EXPLODE.value(), 1.2F, 0.6F);
            }
        } else if (m == SWIPE) {
            if (t == 12) { hitFront(4.2, 90, 14.0F, 1.4); playSound(SoundEvents.IRON_GOLEM_ATTACK, 1.2F, 0.5F); }
        } else if (m == THROW) {
            if (t == 16 && target != null) {
                BoulderEntity.throwAt(this, new Vec3(getX(), getY() + getBbHeight() + 0.5, getZ()), target.position(), 14.0F, enraged());
                playSound(SoundEvents.IRON_GOLEM_ATTACK, 1.2F, 0.5F);
            }
        } else if (m == METEOR) {
            if (t == 12) playSound(SoundEvents.BEACON_ACTIVATE, 2.0F, 0.5F);
            if (t >= 14 && t <= 34 && t % 4 == 2) {           // 相手の近くと、まわりに隕石を降らせる
                for (LivingEntity e : inRadius(position(), 18, 8)) {
                    double x = e.getX() + (random.nextDouble() - 0.5) * 4, z = e.getZ() + (random.nextDouble() - 0.5) * 4;
                    BoulderEntity.drop(this, x, z, 14, 12.0F);
                }
                double a = random.nextDouble() * Math.PI * 2, r = 3 + random.nextDouble() * 8;
                BoulderEntity.drop(this, getX() + Math.cos(a) * r, getZ() + Math.sin(a) * r, 14, 12.0F);
            }
        }
    }

    @Override
    protected void clientTick() {
        if (random.nextInt(3) == 0) level().addParticle(ParticleTypes.SMALL_FLAME, getRandomX(0.8), getY() + 1 + random.nextDouble() * 2, getRandomZ(0.8), 0, 0.02, 0);
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        MoonLoot.drop(this, "meteoric_iron", 2, 4, 1.0F);
        MoonLoot.drop(this, "star_fragment", 3, 5, 1.0F);
        MoonLoot.drop(this, "star_crystal", 1, 1, 0.5F);
    }
}
