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

/** うさぎ兵（弱い敵・HP140）。月の都を守る槍のうさぎ。突き、跳び上がって突き下ろす、盾で守る */
public class RabbitSoldier extends DungeonMob {
    static final Move THRUST = new Move("thrust", 18, 20, 0, 3.6, 4, false);
    static final Move HOP = new Move("hop", 28, 80, 3, 9, 2, true);
    static final Move GUARD = new Move("guard", 32, 120, 0, 6, 1, false);
    private static final List<Move> MOVES = List.of(THRUST, HOP, GUARD);

    public RabbitSoldier(EntityType<? extends Monster> type, Level level) {
        super(type, level, Tier.WEAK, BossEvent.BossBarColor.RED);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 140.0).add(Attributes.ARMOR, 8.0).add(Attributes.ATTACK_DAMAGE, 8.0)
                .add(Attributes.MOVEMENT_SPEED, 0.3).add(Attributes.FOLLOW_RANGE, 28.0).add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override protected List<Move> moves() { return MOVES; }

    @Override
    protected void tickMove(Move m, int t, LivingEntity target) {
        if (m == THRUST) {
            if (t == 8) { hitFront(3.8, 30, 8.0F, 0.5); playSound(SoundEvents.TRIDENT_THROW.value(), 0.8F, 1.3F); }
        } else if (m == HOP) {
            if (t == 6 && target != null) {
                Vec3 d = target.position().subtract(position()).multiply(1, 0, 1);
                double len = Math.max(1, d.length());
                d = d.scale(1.0 / len);
                setDeltaMovement(d.x * Math.min(1.1, len * 0.14), 0.9, d.z * Math.min(1.1, len * 0.14));
                hurtMarked = true;
                playSound(SoundEvents.RABBIT_JUMP, 1.2F, 0.8F);
            }
            if (t > 12 && t < 26 && onGround()) {
                for (LivingEntity e : hitAround(2.4, 10.0F, 0.6)) launch(e, 0.3);
                if (level() instanceof ServerLevel sl) sl.sendParticles(ParticleTypes.POOF, getX(), getY() + 0.1, getZ(), 12, 1, 0.1, 1, 0.02);
            }
        } else if (m == GUARD) {
            if (t == 3) setGuarding(true, 0.2F);
            if (t == 28) setGuarding(false, 1.0F);
        }
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        MoonLoot.drop(this, "shiratama_rice", 1, 3, 0.6F);
        MoonLoot.drop(this, "moon_silver_grain", 1, 2, 0.5F);
    }
}
