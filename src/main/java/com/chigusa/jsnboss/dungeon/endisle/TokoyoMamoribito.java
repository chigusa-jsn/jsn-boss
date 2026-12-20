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

/**
 * 常世の守り人（天空の塔のボス・HP1800・飛ぶ）。光輪と翼の守護神。
 * 光の羽根を扇形に飛ばす、光の柱を降らせる、翼の風で吹き飛ばす、頭上から光の剣、急降下。HPが半分を切ると技の間隔が短くなる
 */
public class TokoyoMamoribito extends DungeonMob {
    static final Move FEATHERS = new Move("feathers", 26, 50, 2, 20, 4, true);
    static final Move PILLARS = new Move("pillars", 34, 110, 0, 20, 3, false);
    static final Move GUST = new Move("gust", 26, 120, 0, 6, 2, false);
    static final Move SWORDS = new Move("swords", 30, 130, 0, 20, 2, true);
    static final Move DIVE = new Move("dive", 30, 150, 4, 16, 2, true);
    private static final List<Move> MOVES = List.of(FEATHERS, PILLARS, GUST, SWORDS, DIVE);

    public TokoyoMamoribito(EntityType<? extends Monster> type, Level level) {
        super(type, level, Tier.MID, BossEvent.BossBarColor.WHITE);
        setNoGravity(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 1800.0).add(Attributes.ARMOR, 14.0).add(Attributes.ARMOR_TOUGHNESS, 6.0)
                .add(Attributes.ATTACK_DAMAGE, 16.0).add(Attributes.MOVEMENT_SPEED, 0.25).add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.FOLLOW_RANGE, 48.0).add(Attributes.FLYING_SPEED, 0.3);
    }

    @Override protected boolean flying() { return true; }
    @Override protected double hoverHeight() { return 3.0; }
    @Override protected double keepDistance() { return 5.0; }
    @Override protected List<Move> moves() { return MOVES; }

    @Override
    protected void tickMove(Move m, int t, LivingEntity target) {
        if (target != null) face(target, 25.0F);
        boolean angry = enraged();
        if (m == FEATHERS) {
            if ((t == 10 || (angry && t == 18)) && target != null) {
                Vec3 d = aim(target);
                for (int i = -3; i <= 3; i++) {
                    double a = Math.toRadians(i * 10);
                    Vec3 v = new Vec3(d.x * Math.cos(a) - d.z * Math.sin(a), d.y, d.x * Math.sin(a) + d.z * Math.cos(a));
                    FeatherShotEntity.shoot(this, eyePos(), v.scale(1.0), 10.0F);
                }
                playSound(SoundEvents.PHANTOM_FLAP, 1.5F, 1.2F);
            }
        } else if (m == PILLARS) {
            if (t == 12) {
                for (LivingEntity e : inRadius(position(), 20, 12)) {
                    if (!(e instanceof net.minecraft.world.entity.player.Player)) continue;
                    LightPillarEntity.spawn(this, e.getX(), groundY(e.getX(), e.getY() + 1, e.getZ()), e.getZ(), 14.0F);
                }
                for (int i = 0; i < (angry ? 6 : 3); i++) {
                    double x = getX() + (random.nextDouble() - 0.5) * 16, z = getZ() + (random.nextDouble() - 0.5) * 16;
                    LightPillarEntity.spawn(this, x, groundY(x, getY(), z), z, 14.0F);
                }
                playSound(SoundEvents.BEACON_ACTIVATE, 2.0F, 1.4F);
            }
        } else if (m == GUST) {
            if (t == 14) {
                for (LivingEntity e : hitAround(6.0, 10.0F, 2.2)) launch(e, 0.6);
                if (level() instanceof ServerLevel sl) sl.sendParticles(ParticleTypes.CLOUD, getX(), getY() + 1, getZ(), 40, 3, 0.5, 3, 0.2);
                playSound(SoundEvents.ENDER_DRAGON_FLAP, 2.0F, 1.0F);
            }
        } else if (m == SWORDS) {
            if (t == 12) {
                for (LivingEntity e : inRadius(position(), 20, 12)) {
                    if (!(e instanceof net.minecraft.world.entity.player.Player)) continue;
                    for (int i = 0; i < (angry ? 3 : 2); i++)
                        LightSwordEntity.spawn(this, e.getX() + (random.nextDouble() - 0.5) * 3, e.getY() + 7, e.getZ() + (random.nextDouble() - 0.5) * 3, 16 + i * 6, 13.0F);
                }
                playSound(SoundEvents.ILLUSIONER_CAST_SPELL, 1.5F, 1.2F);
            }
        } else if (m == DIVE) {
            if (t == 10 && target != null) dash(target.position().subtract(position()).normalize(), 1.5);
            if (t >= 11 && t <= 18) for (LivingEntity e : hitAround(2.5, 15.0F, 1.2)) launch(e, 0.4);
        }
    }

    @Override
    protected void clientTick() {
        if (random.nextInt(2) == 0) level().addParticle(ParticleTypes.END_ROD, getRandomX(1.5), getY() + 1 + random.nextDouble() * 3, getRandomZ(1.5), 0, -0.02, 0);
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        MoonLoot.drop(this, "utsuro_silver_template", 1, 1, 1.0F);
        MoonLoot.drop(this, "tokoyo_feather", 2, 4, 1.0F);
        MoonLoot.drop(this, "utsuro_silver_ingot", 4, 8, 1.0F);
        MoonLoot.drop(this, "utsuro_tear", 2, 4, 1.0F);
    }
}
