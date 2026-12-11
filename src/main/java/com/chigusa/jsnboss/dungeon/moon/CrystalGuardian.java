package com.chigusa.jsnboss.dungeon.moon;

import com.chigusa.jsnboss.entity.IceSpearEntity;
import com.chigusa.jsnboss.entity.IceSpikeEntity;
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

/** 水晶の番人（中ボス・HP850）。水晶の晶洞を守る巨人。殴り、水晶の棘の列、盾で守る、水晶の破片を全方向へ */
public class CrystalGuardian extends DungeonMob {
    static final Move PUNCH = new Move("punch", 24, 26, 0, 3.8, 4, false);
    static final Move SPIKES = new Move("spikes", 32, 90, 2, 16, 3, true);
    static final Move GUARD = new Move("guard", 60, 220, 0, 10, 1, false);
    static final Move BURST = new Move("burst", 36, 140, 0, 10, 2, false);
    private static final List<Move> MOVES = List.of(PUNCH, SPIKES, GUARD, BURST);

    public CrystalGuardian(EntityType<? extends Monster> type, Level level) {
        super(type, level, Tier.MID, BossEvent.BossBarColor.PURPLE);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 850.0).add(Attributes.ARMOR, 18.0).add(Attributes.ARMOR_TOUGHNESS, 4.0)
                .add(Attributes.ATTACK_DAMAGE, 15.0).add(Attributes.MOVEMENT_SPEED, 0.2)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0).add(Attributes.FOLLOW_RANGE, 32.0).add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override protected List<Move> moves() { return MOVES; }

    @Override
    protected void tickMove(Move m, int t, LivingEntity target) {
        if (m == PUNCH) {
            if (t == 12) { hitFront(4.0, 60, 15.0F, 1.2); playSound(SoundEvents.AMETHYST_BLOCK_BREAK, 1.5F, 0.5F); }
        } else if (m == SPIKES) {
            if (t == 15 && target != null) {
                Vec3 dir = target.position().subtract(position()).multiply(1, 0, 1).normalize();
                for (int i = 1; i <= 8; i++) {
                    double x = getX() + dir.x * i * 1.6, z = getZ() + dir.z * i * 1.6;
                    IceSpikeEntity.spawn(this, x, groundY(x, getY() + 1, z), z, 6 + i * 2, IceSpikeEntity.SPIKE, 12.0F);
                }
                playSound(SoundEvents.AMETHYST_CLUSTER_PLACE, 2.0F, 0.6F);
            }
        } else if (m == GUARD) {
            if (t == 4) { setGuarding(true, 0.2F); playSound(SoundEvents.AMETHYST_BLOCK_RESONATE, 1.5F, 0.6F); }
            if (t == 55) setGuarding(false, 1.0F);
        } else if (m == BURST) {
            if (t == 14) playSound(SoundEvents.AMETHYST_BLOCK_RESONATE, 2.0F, 1.2F);
            if (t == 16 || t == 24) {
                double off = t == 24 ? Math.PI / 12 : 0;
                for (int i = 0; i < 12; i++) {
                    double a = off + i * Math.PI * 2 / 12;
                    Vec3 dir = new Vec3(Math.cos(a), 0.05, Math.sin(a));
                    IceSpearEntity.shoot(this, new Vec3(getX(), getY() + 1.8, getZ()).add(dir.scale(1.5)), dir.scale(0.7), 9.0F, 0, true);
                }
                playSound(SoundEvents.AMETHYST_CLUSTER_BREAK, 2.0F, 0.8F);
            }
        }
    }

    @Override
    protected void clientTick() {
        if (random.nextInt(3) == 0) level().addParticle(ParticleTypes.END_ROD, getRandomX(0.8), getY() + 2 + random.nextDouble(), getRandomZ(0.8), 0, 0.02, 0);
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        MoonLoot.drop(this, "moon_crystal", 2, 4, 1.0F);
        MoonLoot.drop(this, "star_crystal", 1, 1, 0.3F);
        MoonLoot.drop(this, "moonlight_drop", 1, 2, 0.6F);
    }
}
