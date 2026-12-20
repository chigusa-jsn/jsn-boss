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

/** 虚ろの大将（中ボス・HP950）。虚ろの砦の主。大太刀で斬る・振り回す、手下の虚ろ武者を呼ぶ、地面を叩いて紫の棘、ワープ */
public class UtsuroTaisho extends DungeonMob {
    static final Move SLASH = new Move("slash", 20, 24, 0, 4.5, 4, false);
    static final Move SWEEP = new Move("sweep", 28, 90, 0, 5, 3, false);
    static final Move CALL = new Move("call", 32, 400, 0, 20, 1, false);
    static final Move SLAM = new Move("slam", 32, 120, 0, 12, 2, true);
    static final Move WARP = new Move("warp", 20, 140, 5, 18, 2, true);
    private static final List<Move> MOVES = List.of(SLASH, SWEEP, CALL, SLAM, WARP);

    public UtsuroTaisho(EntityType<? extends Monster> type, Level level) {
        super(type, level, Tier.MID, BossEvent.BossBarColor.PURPLE);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 950.0).add(Attributes.ARMOR, 14.0).add(Attributes.ARMOR_TOUGHNESS, 4.0)
                .add(Attributes.ATTACK_DAMAGE, 15.0).add(Attributes.MOVEMENT_SPEED, 0.28).add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.FOLLOW_RANGE, 36.0).add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override protected List<Move> moves() { return MOVES; }

    @Override
    protected void tickMove(Move m, int t, LivingEntity target) {
        if (m == SLASH) {
            if (t == 9) { hitFront(5.0, 60, 16.0F, 1.0); playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.5F, 0.5F); }
        } else if (m == SWEEP) {
            if (t == 14) {
                for (LivingEntity e : hitAround(5.0, 14.0F, 1.4)) launch(e, 0.3);
                if (level() instanceof ServerLevel sl) sl.sendParticles(ParticleTypes.SWEEP_ATTACK, getX(), getY() + 1.2, getZ(), 8, 2.5, 0.2, 2.5, 0);
                playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 2.0F, 0.4F);
            }
        } else if (m == CALL) {
            if (t == 14) { EndIsle.summon(this, "utsuro_musha", 2, target, 4); playSound(SoundEvents.EVOKER_PREPARE_SUMMON, 1.5F, 0.7F); }
        } else if (m == SLAM) {
            if (t == 16) {
                for (LivingEntity e : hitAround(4.0, 14.0F, 1.2)) launch(e, 0.5);
                for (int i = 0; i < 10; i++) {
                    double a = i * Math.PI * 2 / 10;
                    for (int r = 3; r <= 7; r += 2) {
                        double x = getX() + Math.cos(a) * r, z = getZ() + Math.sin(a) * r;
                        IceSpikeEntity.spawn(this, x, groundY(x, getY() + 1, z), z, 6 + r, IceSpikeEntity.SPIKE, 11.0F);
                    }
                }
                playSound(SoundEvents.GENERIC_EXPLODE.value(), 1.0F, 0.7F);
            }
        } else if (m == WARP) {
            if (t == 6 && target != null) {
                Vec3 back = target.getLookAngle().multiply(1, 0, 1).normalize().scale(-2.5);
                blinkTo(target.getX() + back.x, target.getZ() + back.z, target.getY());
                playSound(SoundEvents.ENDERMAN_TELEPORT, 1.5F, 0.6F);
                face(target, 180.0F);
            }
            if (t == 13) { hitFront(5.0, 70, 16.0F, 1.0); playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.5F, 0.5F); }
        }
    }

    @Override
    protected void clientTick() {
        if (random.nextInt(2) == 0) level().addParticle(ParticleTypes.REVERSE_PORTAL, getRandomX(0.8), getY() + random.nextDouble() * 3, getRandomZ(0.8), 0, 0.02, 0);
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        MoonLoot.drop(this, "utsuro_silver_ingot", 2, 4, 1.0F);
        MoonLoot.drop(this, "utsuro_shard", 4, 8, 1.0F);
        MoonLoot.drop(this, "utsuro_tear", 1, 2, 0.6F);
        MoonLoot.drop(this, "utsuro_silver_template", 1, 1, 0.5F);
        MoonLoot.drop(this, "tokoyo_feather", 1, 1, 0.5F);
    }
}
