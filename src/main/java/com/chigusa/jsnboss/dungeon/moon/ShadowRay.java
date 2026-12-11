package com.chigusa.jsnboss.dungeon.moon;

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

/** 影鱏（強い敵・HP300）。静かの海の上を音もなく泳ぐ。急降下、尾の毒針、影で目をくらませる */
public class ShadowRay extends DungeonMob {
    static final Move DIVE = new Move("dive", 32, 70, 2, 14, 3, true);
    static final Move STING = new Move("sting", 20, 30, 0, 3.5, 3, false);
    static final Move SHADOW = new Move("shadow", 30, 200, 0, 8, 1, false);
    private static final List<Move> MOVES = List.of(DIVE, STING, SHADOW);

    public ShadowRay(EntityType<? extends Monster> type, Level level) {
        super(type, level, Tier.STRONG, BossEvent.BossBarColor.PURPLE);
        setNoGravity(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 300.0).add(Attributes.ARMOR, 6.0).add(Attributes.ATTACK_DAMAGE, 10.0)
                .add(Attributes.MOVEMENT_SPEED, 0.32).add(Attributes.FOLLOW_RANGE, 32.0).add(Attributes.FLYING_SPEED, 0.32);
    }

    @Override protected boolean flying() { return true; }
    @Override protected double hoverHeight() { return 4.0; }
    @Override protected double keepDistance() { return 5.0; }
    @Override protected List<Move> moves() { return MOVES; }

    @Override
    protected void tickMove(Move m, int t, LivingEntity target) {
        if (m == DIVE) {
            if (t == 10 && target != null) {
                setDeltaMovement(target.position().add(0, 0.8, 0).subtract(position()).normalize().scale(1.2));
                hurtMarked = true;
                playSound(SoundEvents.PHANTOM_SWOOP, 1.2F, 0.7F);
            }
            if (t > 10 && t < 24) hitAround(2.2, 12.0F, 0.9);
        } else if (m == STING) {
            if (t == 9) {
                for (LivingEntity e : hitFront(4.0, 70, 8.0F, 0.2)) e.addEffect(new MobEffectInstance(MobEffects.POISON, 80, 1));
                playSound(SoundEvents.BEE_STING, 1.0F, 0.6F);
            }
        } else if (m == SHADOW) {
            if (t == 12) {
                for (LivingEntity e : inRadius(position().subtract(0, 3, 0), 7, 8)) e.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 120, 0));
                if (level() instanceof ServerLevel sl) sl.sendParticles(ParticleTypes.SQUID_INK, getX(), getY(), getZ(), 60, 3, 1.5, 3, 0.02);
                playSound(SoundEvents.SCULK_SHRIEKER_SHRIEK, 0.8F, 1.4F);
            }
        }
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        MoonLoot.drop(this, "silence_crystal", 1, 1, 0.5F);
        MoonLoot.drop(this, "moonlight_drop", 1, 2, 0.6F);
    }
}
