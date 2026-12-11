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

/** 隕石虫（弱い敵・HP100）。クレーターにすむ、燃える岩を背負った虫。体当たりと、殻を割って火の粉を散らす */
public class MeteorBeetle extends DungeonMob {
    static final Move RAM = new Move("ram", 20, 30, 0, 2.6, 3, false);
    static final Move BURST = new Move("burst", 28, 100, 0, 4, 1, false);
    private static final List<Move> MOVES = List.of(RAM, BURST);

    public MeteorBeetle(EntityType<? extends Monster> type, Level level) {
        super(type, level, Tier.WEAK, BossEvent.BossBarColor.RED);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 100.0).add(Attributes.ARMOR, 10.0).add(Attributes.ATTACK_DAMAGE, 7.0)
                .add(Attributes.MOVEMENT_SPEED, 0.22).add(Attributes.FOLLOW_RANGE, 20.0);
    }

    @Override protected List<Move> moves() { return MOVES; }

    @Override
    protected void tickMove(Move m, int t, LivingEntity target) {
        if (m == RAM) {
            if (t == 8) dash(forward(), 0.7);
            if (t >= 8 && t <= 12) hitFront(2.2, 50, 7.0F, 0.9);
            if (t == 8) playSound(SoundEvents.RAVAGER_STEP, 1.0F, 1.4F);
        } else if (m == BURST) {
            if (t == 20) {
                for (LivingEntity e : hitAround(3.5, 8.0F, 0.7)) e.igniteForSeconds(4);
                if (level() instanceof ServerLevel sl) {
                    sl.sendParticles(ParticleTypes.FLAME, getX(), getY() + 0.6, getZ(), 40, 1.5, 0.4, 1.5, 0.08);
                    sl.sendParticles(ParticleTypes.LAVA, getX(), getY() + 0.6, getZ(), 8, 1, 0.3, 1, 0);
                }
                playSound(SoundEvents.GENERIC_EXPLODE.value(), 0.7F, 1.4F);
            }
        }
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        MoonLoot.drop(this, "star_fragment", 1, 2, 0.6F);
        MoonLoot.drop(this, "meteoric_iron", 1, 1, 0.3F);
    }
}
