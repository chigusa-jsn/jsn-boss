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

/** 月の亡霊（強い敵・HP280）。月の都をさまよう姫君の幻。嘆きの声（遅く・弱く）、生気を吸う、扇で風の刃 */
public class MoonGhost extends DungeonMob {
    static final Move WAIL = new Move("wail", 32, 160, 0, 8, 1, false);
    static final Move DRAIN = new Move("drain", 28, 80, 0, 7, 2, true);
    static final Move FAN = new Move("fan", 20, 40, 0, 4.0, 3, false);
    private static final List<Move> MOVES = List.of(WAIL, DRAIN, FAN);

    public MoonGhost(EntityType<? extends Monster> type, Level level) {
        super(type, level, Tier.STRONG, BossEvent.BossBarColor.BLUE);
        setNoGravity(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 280.0).add(Attributes.ARMOR, 4.0).add(Attributes.ATTACK_DAMAGE, 10.0)
                .add(Attributes.MOVEMENT_SPEED, 0.25).add(Attributes.FOLLOW_RANGE, 28.0).add(Attributes.FLYING_SPEED, 0.25);
    }

    @Override protected boolean flying() { return true; }
    @Override protected double hoverHeight() { return 0.8; }
    @Override protected List<Move> moves() { return MOVES; }

    @Override
    protected void tickMove(Move m, int t, LivingEntity target) {
        if (target != null) face(target, 20.0F);
        if (m == WAIL) {
            if (t == 10) {
                for (LivingEntity e : inRadius(position().subtract(0, 1, 0), 8, 5)) {
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 1));
                    e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 0));
                }
                if (level() instanceof ServerLevel sl) sl.sendParticles(ParticleTypes.SCULK_SOUL, getX(), getY() + 1.5, getZ(), 30, 2, 1, 2, 0.02);
                playSound(SoundEvents.GHAST_SCREAM, 1.0F, 1.6F);
            }
        } else if (m == DRAIN) {
            if (t >= 8 && t <= 24 && t % 4 == 0 && target != null && distanceTo(target) < 8 && hasLineOfSight(target)) {
                if (damage(target, 3.0F, 0)) heal(6.0F);
                sparkLine(position().add(0, 1.2, 0), target.position().add(0, 1, 0));
                if (t == 8) playSound(SoundEvents.VEX_CHARGE, 1.5F, 0.6F);
            }
        } else if (m == FAN) {
            if (t == 9) { hitFront(4.2, 70, 10.0F, 1.2); playSound(SoundEvents.PHANTOM_FLAP, 1.2F, 1.3F); }
        }
    }

    @Override
    protected void clientTick() {
        if (random.nextInt(3) == 0) level().addParticle(ParticleTypes.SOUL_FIRE_FLAME, getRandomX(0.5), getY() + random.nextDouble() * 1.5, getRandomZ(0.5), 0, 0.01, 0);
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        MoonLoot.drop(this, "moonlight_drop", 1, 2, 0.7F);
        MoonLoot.drop(this, "silence_crystal", 1, 1, 0.5F);
        MoonLoot.drop(this, "eternal_dew", 1, 1, 0.1F);
    }
}
