package com.chigusa.jsnboss.entity;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 三面六臂のミノタウロスと、その分身に共通する技（斧・弓・魔法・咆哮）。
 * 技の中身はここに書き、どの技をいつ使うかは本体／分身がそれぞれ決める。
 */
public abstract class MinotaurBase extends AbstractBoss {
    public enum Attack {
        NONE(0, 0, null),
        AXE_SLAM(36, 60, "axe_slam"),
        SPIN(40, 120, "spin"),
        CHARGE(46, 140, "charge"),
        STUNNED(50, 0, "stunned"),
        TRIPLE_ARROW(30, 60, "triple_arrow"),
        POWER_SHOT(34, 100, "power_shot"),
        MAGIC_CIRCLE(36, 140, "magic_circle"),
        HEAL(40, 200, "heal"),
        MAGIC_BURST(26, 90, "magic_burst"),
        ROAR(64, 260, "roar"),
        SPLIT(60, 0, "split");

        public final int length, cooldown;
        public final String anim;

        Attack(int length, int cooldown, String anim) {
            this.length = length;
            this.cooldown = cooldown;
            this.anim = anim;
        }
    }

    protected static final Vector3f PURPLE = new Vector3f(0.78F, 0.42F, 1.0F);

    protected Attack attack = Attack.NONE;
    protected Attack lastAttack = Attack.NONE;
    protected int attackTick;
    protected int globalCooldown = 40;
    protected final Map<Attack, Integer> cooldowns = new EnumMap<>(Attack.class);
    protected final Set<UUID> hitThisAttack = new HashSet<>();
    private Vec3 chargeDir = Vec3.ZERO;

    protected MinotaurBase(EntityType<? extends Monster> type, Level level, BossEvent.BossBarColor c1, BossEvent.BossBarColor c2) {
        super(type, level, c1, c2);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 16.0F));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    // ============================================================ 技の選び方（共通）
    protected void add(List<Attack> pool, Attack a, int weight) {
        if (cooldowns.getOrDefault(a, 0) > 0 || a == lastAttack) return;
        for (int i = 0; i < weight; i++) pool.add(a);
    }

    protected void startAttack(Attack a) {
        this.attack = a;
        this.attackTick = 0;
        this.hitThisAttack.clear();
        this.getNavigation().stop();
        this.triggerAnim("main", a.name());
    }

    protected void endAttack() {
        Attack done = this.attack;
        this.attack = Attack.NONE;
        this.lastAttack = done;
        this.cooldowns.put(done, done.cooldown);
        this.globalCooldown = nextGlobalCooldown();
    }

    protected int nextGlobalCooldown() { return 30; }

    /** 技の1tick。共通の技を進めて、終わったら endAttack */
    protected void tickAttack(LivingEntity target) {
        int t = ++this.attackTick;
        ServerLevel sl = (ServerLevel) level();
        switch (attack) {
            case AXE_SLAM -> {                      // 大斧の振り下ろし：前へ一直線の地割れ
                if (t < 12) face(target, 25);
                if (t == 16) {
                    hitArc(5.0, 45, 16, 1.2);
                    FissureEntity.spawn(this, position().add(forward().scale(2)), forward(), 12, false);
                    playSound(SoundEvents.ANVIL_LAND, 1.5F, 0.6F);
                    playSound(SoundEvents.GENERIC_EXPLODE.value(), 1.0F, 1.4F);
                    shake(10);
                }
            }
            case SPIN -> {                          // 回転斬り
                if (t >= 12 && t <= 32 && t % 5 == 2) {
                    hitRadius(position(), 5.0, 9, 1.2);
                    sl.sendParticles(ParticleTypes.SWEEP_ATTACK, getX(), getY() + 1.6, getZ(), 6, 2.5, 0.3, 2.5, 0);
                    playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.5F, 0.6F);
                }
            }
            case CHARGE -> {                        // 角の突進：壁に当たると少し気絶
                if (t < 12) face(target, 25);
                if (t == 12) {
                    chargeDir = target != null ? target.position().subtract(position()).multiply(1, 0, 1).normalize() : forward();
                    playSound(SoundEvents.RAVAGER_ROAR, 2.0F, 0.8F);
                }
                if (t >= 12 && t <= 40) {
                    this.setDeltaMovement(chargeDir.x * 1.15, this.getDeltaMovement().y, chargeDir.z * 1.15);
                    this.hasImpulse = true;
                    for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(0.8), this::canHit)) {
                        if (hitThisAttack.add(e.getUUID()) && damage(e, 16, 2.0)) launch(e, 0.5);
                    }
                    sl.sendParticles(ParticleTypes.CLOUD, getX(), getY() + 0.3, getZ(), 2, 0.6, 0.1, 0.6, 0.02);
                    if (t > 16 && this.horizontalCollision) {
                        playSound(SoundEvents.ZOMBIE_ATTACK_IRON_DOOR, 2.0F, 0.5F);
                        shake(12);
                        startAttack(Attack.STUNNED);
                        return;
                    }
                }
                if (t == 41) this.setDeltaMovement(getDeltaMovement().multiply(0.2, 1, 0.2));
            }
            case STUNNED -> {                       // 気絶中：受けるダメージが増える
                if (t % 5 == 0) sl.sendParticles(ParticleTypes.CRIT, getX(), getY() + getBbHeight() + 0.3, getZ(), 6, 0.6, 0.1, 0.6, 0.1);
            }
            case TRIPLE_ARROW -> {                  // 大きな矢を3本、扇形に
                if (target != null) face(target, 25);
                if (t == 16 && target != null) {
                    for (int i = -1; i <= 1; i++) {
                        Vec3 d = target.getEyePosition().subtract(getEyePosition()).yRot(i * 12 * Mth.DEG_TO_RAD);
                        shoot(d, 2.4F, 12, 0.5F);
                    }
                }
            }
            case POWER_SHOT -> {                    // 引きしぼった強い1本
                if (target != null) face(target, 20);
                if (t < 22 && t % 3 == 0) sl.sendParticles(ParticleTypes.ENCHANTED_HIT, getX() + forward().x, getY() + 2.4, getZ() + forward().z, 4, 0.2, 0.2, 0.2, 0.1);
                if (t == 22 && target != null) {
                    shoot(target.getEyePosition().subtract(getEyePosition()), 3.2F, 18, 0.1F);
                    playSound(SoundEvents.CROSSBOW_SHOOT, 2.0F, 0.5F);
                }
            }
            case MAGIC_CIRCLE -> {                  // 影の魔法陣：足もとに光が立ちのぼる
                if (t == 10 && target != null) {
                    LightPillarEntity.spawn(this, target.getX(), groundY(target.getX(), target.getY() + 2, target.getZ()), target.getZ(), 14);
                    for (int i = 0; i < magicCircleExtra(); i++) {
                        double a = random.nextDouble() * Mth.TWO_PI, r = 3 + random.nextDouble() * 3;
                        double x = target.getX() + Math.cos(a) * r, z = target.getZ() + Math.sin(a) * r;
                        LightPillarEntity.spawn(this, x, groundY(x, target.getY() + 2, z), z, 14);
                    }
                    playSound(SoundEvents.EVOKER_CAST_SPELL, 2.0F, 0.7F);
                }
            }
            case MAGIC_BURST -> {                   // 近づいた相手を魔法ではじく
                if (t == 12) {
                    hitRadius(position(), 5.5, 8, 2.2);
                    sl.sendParticles(new DustParticleOptions(PURPLE, 2.0F), getX(), getY() + 1.5, getZ(), 80, 2.5, 1, 2.5, 0);
                    playSound(SoundEvents.EVOKER_CAST_SPELL, 2.0F, 1.2F);
                }
            }
            case ROAR -> {                          // 三頭の咆哮：3つの頭が同時に吐く（赤：炎、金：雷、紫：闇）
                if (t < 16) face(target, 20);
                if (t == 16) playSound(SoundEvents.RAVAGER_ROAR, 3.0F, 0.6F);
                if (t >= 20 && t <= 48) {
                    Vec3 head = position().add(0, getBbHeight() * 0.85, 0);
                    breath(sl, head, 0, t, 0);       // 炎
                    breath(sl, head, -28, t, 1);     // 雷（右の頭）
                    breath(sl, head, 28, t, 2);      // 闇（左の頭）
                }
            }
            default -> tickSpecial(t, target);
        }
        if (attack != Attack.NONE && attackTick >= attack.length) endAttack();
    }

    /** 本体・分身だけの技 */
    protected void tickSpecial(int t, LivingEntity target) {}

    protected int magicCircleExtra() { return 2; }

    private void breath(ServerLevel sl, Vec3 head, float yaw, int t, int kind) {
        Vec3 dir = forward().yRot(yaw * Mth.DEG_TO_RAD);
        for (int i = 0; i < 6; i++) {
            double d = 1.5 + random.nextDouble() * 8;
            Vec3 at = head.add(dir.scale(d)).add((random.nextDouble() - 0.5) * d * 0.4, -d * 0.15, (random.nextDouble() - 0.5) * d * 0.4);
            switch (kind) {
                case 0 -> sl.sendParticles(ParticleTypes.FLAME, at.x, at.y, at.z, 1, 0.1, 0.1, 0.1, 0.02);
                case 1 -> sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, 2, 0.2, 0.2, 0.2, 0.1);
                default -> sl.sendParticles(new DustParticleOptions(PURPLE, 1.5F), at.x, at.y, at.z, 1, 0.2, 0.2, 0.2, 0);
            }
        }
        if (t % 4 != 0) return;
        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(10, 4, 10), this::canHit)) {
            Vec3 to = e.position().subtract(position()).multiply(1, 0, 1);
            if (to.length() > 9.5 || to.lengthSqr() < 1e-4) continue;
            if (Math.toDegrees(Math.acos(Mth.clamp(to.normalize().dot(dir), -1, 1))) > 20) continue;
            if (e.hurt(damageSources().mobAttack(this), 4)) {
                switch (kind) {
                    case 0 -> e.igniteForSeconds(3);
                    case 1 -> e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 2));
                    default -> e.addEffect(new MobEffectInstance(MobEffects.WITHER, 50, 0));
                }
            }
        }
    }

    protected Arrow shoot(Vec3 dir, float speed, float damage, float spread) {
        Vec3 from = getEyePosition().subtract(0, 0.8, 0).add(forward().scale(1.2));
        Arrow arrow = new Arrow(level(), this, new ItemStack(Items.ARROW), null);
        arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
        arrow.setBaseDamage(damage / speed);
        arrow.setPos(from.x, from.y, from.z);
        arrow.shoot(dir.x, dir.y + dir.horizontalDistance() * 0.08, dir.z, speed, spread);
        level().addFreshEntity(arrow);
        playSound(SoundEvents.SKELETON_SHOOT, 1.5F, 0.6F);
        return arrow;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (attack == Attack.STUNNED) amount *= 1.5F;
        return super.hurt(source, amount);
    }

    // ============================================================ 共通の見た目・音
    @Override
    protected void deathParticles() {
        level().addParticle(ParticleTypes.LARGE_SMOKE, getX() + (random.nextDouble() - 0.5) * 2, getY() + random.nextDouble() * 3, getZ() + (random.nextDouble() - 0.5) * 2, 0, 0.05, 0);
    }

    @Override
    protected SoundEvent getAmbientSound() { return SoundEvents.RAVAGER_AMBIENT; }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.RAVAGER_HURT; }

    @Override
    protected SoundEvent getDeathSound() { return null; }

    protected static List<Attack> pool() { return new ArrayList<>(); }
}
