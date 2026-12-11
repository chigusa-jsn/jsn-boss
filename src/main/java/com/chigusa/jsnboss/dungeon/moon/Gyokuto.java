package com.chigusa.jsnboss.dungeon.moon;

import com.chigusa.jsnboss.dungeon.DungeonMob;
import com.chigusa.jsnboss.entity.DroneShotEntity;
import com.chigusa.jsnboss.entity.ShockwaveEntity;
import com.chigusa.jsnboss.registry.ModDungeon;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * 玉兎（ボス・HP3000＝1000×3本）。月の都の餅つき広場の主。大きな杵を振るう。
 *  1本目：杵の叩きつけ（衝撃波）・跳びはねて押しつぶし・お餅投げ（当たると遅くなる）・杵の回転
 *  2本目から：うさぎ兵を呼ぶ
 *  3本目：押しつぶしが2回、半分を切ってからは3回続けて跳ぶ
 */
public class Gyokuto extends DungeonMob {
    static final Move POUND = new Move("pound", 28, 40, 0, 4.5, 4, false);
    static final Move STOMP = new Move("stomp", 40, 90, 3, 16, 3, true);
    static final Move MOCHI = new Move("mochi", 28, 60, 4, 20, 3, true);
    static final Move SPIN = new Move("spin", 32, 80, 0, 4.0, 2, false);
    static final Move CALL = new Move("call", 40, 400, 0, 24, 1, false);
    private static final List<Move> MOVES = List.of(POUND, STOMP, MOCHI, SPIN, CALL);
    private static final float BAR = 1000.0F;

    private int hopsLeft;

    public Gyokuto(EntityType<? extends Monster> type, Level level) {
        super(type, level, Tier.MID, BossEvent.BossBarColor.PINK);
        this.xpReward = 300;
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 3000.0).add(Attributes.ARMOR, 16.0).add(Attributes.ARMOR_TOUGHNESS, 6.0)
                .add(Attributes.ATTACK_DAMAGE, 18.0).add(Attributes.MOVEMENT_SPEED, 0.26)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0).add(Attributes.FOLLOW_RANGE, 40.0).add(Attributes.STEP_HEIGHT, 1.5);
    }

    @Override protected List<Move> moves() { return MOVES; }

    /** 何本目のバーか（1〜3） */
    private int bar() { return Mth.clamp(4 - (int) Math.ceil(getHealth() / BAR), 1, 3); }

    @Override
    protected float bossBarProgress() {
        float rest = getHealth() - (3 - bar()) * BAR;
        return Mth.clamp(rest / BAR, 0.0F, 1.0F);
    }

    @Override
    protected int bossBarsLeft() { return isAlive() ? 3 - bar() : 0; }

    @Override
    protected void startMove(Move m) {
        if (m == CALL && (bar() < 2 || soldiers() >= 4)) return;            // 1本目は呼ばない
        super.startMove(m);
        if (m == STOMP) hopsLeft = bar() >= 3 ? (enraged() ? 3 : 2) : 1;
    }

    private int soldiers() {
        return level().getEntitiesOfClass(RabbitSoldier.class, getBoundingBox().inflate(24)).size();
    }

    @Override
    protected void tickMove(Move m, int t, LivingEntity target) {
        if (m == POUND) {
            if (t == 14) {
                Vec3 at = position().add(forward().scale(3.0));
                for (LivingEntity e : inRadius(at, 2.8, 3)) if (damage(e, 20.0F, 0.4)) launch(e, 0.4);
                ShockwaveEntity.spawn(this, at.x, getY(), at.z, 9.0F, 0.45F, 12.0F);
                if (level() instanceof ServerLevel sl) sl.sendParticles(ParticleTypes.EXPLOSION, at.x, getY() + 0.3, at.z, 2, 0.6, 0.1, 0.6, 0);
                playSound(SoundEvents.ANVIL_LAND, 1.5F, 0.5F);
                shake(8);
            }
        } else if (m == STOMP) {
            if (t == 8 && target != null) leap(target);
            if (t > 14 && onGround() && getDeltaMovement().y <= 0.01) {
                land();
                if (--hopsLeft > 0 && target != null) {                       // もう一度跳ぶ
                    leap(target);
                    resetMoveTick(9);
                }
            }
        } else if (m == MOCHI) {
            if ((t == 9 || t == 17 || (enraged() && t == 23)) && target != null) {
                for (int i = -1; i <= 1; i++) {
                    Vec3 p = eyePos().add(forward().scale(1.5)).add(0, 0.5, 0);
                    DroneShotEntity.shoot(this, p.add(forward().yRot((float) Math.PI / 2).scale(i * 1.2)), target, 8.0F, false, 2);
                }
                playSound(SoundEvents.SLIME_JUMP, 1.5F, 0.7F);
            }
        } else if (m == SPIN) {
            if (t >= 8 && t <= 22 && t % 3 == 0) {
                for (LivingEntity e : inRadius(position(), 4.5, 3)) damage(e, 8.0F, 1.0);
                if (level() instanceof ServerLevel sl) sl.sendParticles(ParticleTypes.SWEEP_ATTACK, getX(), getY() + 1.5, getZ(), 3, 2, 0.3, 2, 0);
                if (t % 6 == 0) playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.2F, 0.6F);
            }
        } else if (m == CALL) {
            if (t == 10) playSound(SoundEvents.RABBIT_ATTACK, 2.0F, 0.5F);
            if (t == 20 && level() instanceof ServerLevel sl) {
                int n = bar() >= 3 ? 3 : 2;
                for (int i = 0; i < n && soldiers() < 4; i++) {
                    RabbitSoldier s = ModDungeon.RABBIT_SOLDIER.get().create(sl);
                    if (s == null) continue;
                    double a = random.nextDouble() * Math.PI * 2;
                    double x = getX() + Math.cos(a) * 4, z = getZ() + Math.sin(a) * 4;
                    s.moveTo(x, groundY(x, getY() + 2, z), z, random.nextFloat() * 360, 0);
                    s.addTag(NATURAL_TAG);
                    if (target != null) s.setTarget(target);
                    sl.addFreshEntity(s);
                    sl.sendParticles(ParticleTypes.POOF, s.getX(), s.getY() + 1, s.getZ(), 12, 0.4, 0.6, 0.4, 0.02);
                }
            }
        }
    }

    private void leap(LivingEntity target) {
        Vec3 d = target.position().subtract(position()).multiply(1, 0, 1);
        double len = Math.max(1, d.length());
        d = d.scale(1.0 / len);
        double sp = Math.min(1.3, len * 0.11);
        setDeltaMovement(d.x * sp, 1.15, d.z * sp);
        hurtMarked = true;
        playSound(SoundEvents.RABBIT_JUMP, 2.0F, 0.5F);
    }

    private void land() {
        for (LivingEntity e : inRadius(position(), 4.5, 3)) if (damage(e, 22.0F, 1.0)) launch(e, 0.6);
        ShockwaveEntity.spawn(this, getX(), getY(), getZ(), 7.0F, 0.4F, 10.0F);
        if (level() instanceof ServerLevel sl) sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, getX(), getY() + 0.3, getZ(), 1, 0, 0, 0, 0);
        playSound(SoundEvents.GENERIC_EXPLODE.value(), 1.2F, 0.7F);
        shake(12);
    }

    @Override
    protected void clientTick() {
        if (random.nextInt(4) == 0) level().addParticle(ParticleTypes.END_ROD, getRandomX(0.8), getY() + 3 + random.nextDouble(), getRandomZ(0.8), 0, 0.02, 0);
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        MoonLoot.drop(this, "moon_light_orb", 1, 1, 0.5F);
        MoonLoot.drop(this, "star_crystal", 2, 3, 1.0F);
        MoonLoot.drop(this, "moon_core", 1, 2, 1.0F);
        MoonLoot.drop(this, "eternal_dew", 1, 2, 1.0F);
        MoonLoot.drop(this, "moonlight_drop", 3, 5, 1.0F);
        MoonLoot.drop(this, "shiratama_flour", 4, 8, 1.0F);
        MoonLoot.drop(this, "moon_mortar_decor", 1, 1, 1.0F);
        MoonLoot.drop(this, "moon_rabbit_statue", 1, 2, 1.0F);
    }
}
