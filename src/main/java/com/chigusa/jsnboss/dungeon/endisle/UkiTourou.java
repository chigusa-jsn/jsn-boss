package com.chigusa.jsnboss.dungeon.endisle;

import com.chigusa.jsnboss.dungeon.DungeonMob;
import com.chigusa.jsnboss.dungeon.moon.MoonLoot;
import com.chigusa.jsnboss.entity.*;
import com.chigusa.jsnboss.mob.MobBoltEntity;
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

/** 浮き灯籠（弱い敵・HP110・飛ぶ）。宙に浮かぶ提灯のおばけ。遠くから魂火を撃つ、近づくと燃え上がる */
public class UkiTourou extends DungeonMob {
    static final Move BOLT = new Move("bolt", 16, 40, 2, 18, 4, true);
    static final Move FLARE = new Move("flare", 24, 90, 0, 3.5, 2, false);
    private static final List<Move> MOVES = List.of(BOLT, FLARE);

    public UkiTourou(EntityType<? extends Monster> type, Level level) {
        super(type, level, Tier.WEAK, BossEvent.BossBarColor.PURPLE);
        setNoGravity(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 110.0).add(Attributes.ARMOR, 2.0).add(Attributes.ATTACK_DAMAGE, 7.0)
                .add(Attributes.MOVEMENT_SPEED, 0.25).add(Attributes.FOLLOW_RANGE, 32.0).add(Attributes.FLYING_SPEED, 0.3);
    }

    @Override protected boolean flying() { return true; }
    @Override protected double hoverHeight() { return 2.5; }
    @Override protected double keepDistance() { return 7.0; }
    @Override protected List<Move> moves() { return MOVES; }

    @Override
    protected void tickMove(Move m, int t, LivingEntity target) {
        if (target != null) face(target, 30.0F);
        if (m == BOLT) {
            if (t == 8 && target != null) {
                MobBoltEntity.shoot(this, eyePos(), aim(target).scale(0.9), MobBoltEntity.SOUL, 7.0F);
                playSound(SoundEvents.BLAZE_SHOOT, 0.8F, 1.5F);
            }
        } else if (m == FLARE) {
            if (t == 14) {
                for (LivingEntity e : hitAround(3.5, 8.0F, 0.8)) e.igniteForSeconds(4);
                if (level() instanceof ServerLevel sl) sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, getX(), getY() + 0.8, getZ(), 40, 1.5, 0.8, 1.5, 0.05);
                playSound(SoundEvents.FIRECHARGE_USE, 1.2F, 0.7F);
            }
        }
    }

    @Override
    protected void clientTick() {
        if (random.nextInt(2) == 0) level().addParticle(ParticleTypes.SOUL_FIRE_FLAME, getX(), getY() + 1.3, getZ(), 0, 0.02, 0);
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        MoonLoot.drop(this, "utsuro_tear", 1, 1, 0.35F);
        MoonLoot.drop(this, "utsuro_shard", 1, 2, 0.4F);
    }
}
