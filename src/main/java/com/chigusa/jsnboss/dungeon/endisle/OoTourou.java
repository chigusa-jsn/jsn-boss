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

/** 大灯籠（中ボス・HP850・飛ぶ）。天空の塔の3階の主。魂火を何発も撃つ、消えて別の場所へ、全方向に魂火、浮き灯籠を呼ぶ */
public class OoTourou extends DungeonMob {
    static final Move VOLLEY = new Move("volley", 28, 60, 2, 20, 4, true);
    static final Move VANISH = new Move("vanish", 28, 140, 0, 20, 2, false);
    static final Move RING = new Move("ring", 32, 120, 0, 12, 2, false);
    static final Move CALL = new Move("call", 28, 360, 0, 20, 1, false);
    private static final List<Move> MOVES = List.of(VOLLEY, VANISH, RING, CALL);

    public OoTourou(EntityType<? extends Monster> type, Level level) {
        super(type, level, Tier.MID, BossEvent.BossBarColor.PURPLE);
        setNoGravity(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 850.0).add(Attributes.ARMOR, 12.0).add(Attributes.ATTACK_DAMAGE, 12.0)
                .add(Attributes.MOVEMENT_SPEED, 0.22).add(Attributes.KNOCKBACK_RESISTANCE, 1.0).add(Attributes.FOLLOW_RANGE, 36.0)
                .add(Attributes.FLYING_SPEED, 0.25);
    }

    @Override protected boolean flying() { return true; }
    @Override protected double hoverHeight() { return 2.0; }
    @Override protected double keepDistance() { return 6.0; }
    @Override protected List<Move> moves() { return MOVES; }

    @Override
    protected void tickMove(Move m, int t, LivingEntity target) {
        if (target != null) face(target, 20.0F);
        if (m == VOLLEY) {
            if (target != null && t >= 8 && t <= 20 && t % 3 == 2) {
                Vec3 d = aim(target);
                Vec3 side = new Vec3(-d.z, 0, d.x).scale((random.nextDouble() - 0.5) * 0.3);
                MobBoltEntity.shoot(this, eyePos(), d.add(side).normalize().scale(0.9), MobBoltEntity.SOUL, 10.0F);
                playSound(SoundEvents.BLAZE_SHOOT, 1.0F, 1.2F);
            }
        } else if (m == VANISH) {
            if (t == 12 && target != null) {
                double a = random.nextDouble() * Math.PI * 2;
                blinkTo(target.getX() + Math.cos(a) * 7, target.getZ() + Math.sin(a) * 7, target.getY());
                playSound(SoundEvents.ENDERMAN_TELEPORT, 1.5F, 0.5F);
            }
        } else if (m == RING) {
            if (t == 14 || t == 22) {
                double off = t == 22 ? Math.PI / 12 : 0;
                for (int i = 0; i < 12; i++) {
                    double a = off + i * Math.PI * 2 / 12;
                    MobBoltEntity.shoot(this, position().add(0, 1.5, 0), new Vec3(Math.cos(a), -0.05, Math.sin(a)).scale(0.6), MobBoltEntity.SOUL, 9.0F);
                }
                playSound(SoundEvents.FIRECHARGE_USE, 1.5F, 0.6F);
            }
        } else if (m == CALL) {
            if (t == 12) { EndIsle.summon(this, "uki_tourou", 2, target, 4); playSound(SoundEvents.EVOKER_PREPARE_SUMMON, 1.5F, 1.0F); }
        }
    }

    @Override
    protected void clientTick() {
        if (random.nextInt(2) == 0) level().addParticle(ParticleTypes.SOUL_FIRE_FLAME, getRandomX(1.2), getY() + 1 + random.nextDouble() * 2, getRandomZ(1.2), 0, 0.02, 0);
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        MoonLoot.drop(this, "utsuro_silver_ingot", 2, 4, 1.0F);
        MoonLoot.drop(this, "utsuro_tear", 2, 3, 1.0F);
        MoonLoot.drop(this, "utsuro_silver_template", 1, 1, 0.5F);
        MoonLoot.drop(this, "tokoyo_feather", 1, 1, 0.5F);
    }
}
