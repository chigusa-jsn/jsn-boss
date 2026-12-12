package com.chigusa.jsnboss.entity;

import net.minecraft.world.entity.Entity;
import net.minecraft.server.level.ServerPlayer;
import com.chigusa.jsnboss.registry.ModEntities;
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
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * キノコの王様（HP 1000・いちばん倒しやすいボス）。のんびり歩く大きなキノコ。
 * 胞子（鈍化）・子分を呼ぶ・ぴょんと跳んでつぶす・くるくる回転で戦う。動きはゆっくりで、どの技も予告が長め。
 * 第2形態（HP半分）：かさが赤紫になって胞子が光り、子分が3匹に、「胞子の大爆発」を使う。
 * ギミック 眠りの胞子：その場で眠りの胞子をまきちらす（だんだん広がる）。胞子の中に2秒いると眠ってしまう。
 *   だれも眠らなければ、王様が自分の胞子を吸いこんで眠ってしまう。
 */
public class MushroomKingEntity extends AbstractBoss {
    private static final String A = "animation.mushroom_king.";
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop(A + "idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop(A + "walk");
    private static final RawAnimation DEATH = RawAnimation.begin().thenPlayAndHold(A + "death");

    private static final Vector3f SPORE = new Vector3f(0.56F, 0.94F, 0.88F);
    private static final Vector3f SPORE2 = new Vector3f(0.95F, 0.45F, 0.8F);
    private static final int MAX_MINIONS = 6;

    public enum Attack {
        NONE(0, 0, null),
        SPORE(32, 90, "spore"),
        SUMMON(36, 300, "summon"),
        HOP(32, 100, "hop"),
        SPIN(36, 90, "spin"),
        SPORE_BURST(60, 260, "spore_burst"),
        PHASE_CHANGE(60, 0, "phase_change");

        public final int length, cooldown;
        public final String anim;

        Attack(int length, int cooldown, String anim) {
            this.length = length;
            this.cooldown = cooldown;
            this.anim = anim;
        }
    }

    private Attack attack = Attack.NONE;
    private Attack lastAttack = Attack.NONE;
    private int attackTick;
    private int globalCooldown = 50;
    private final Map<Attack, Integer> cooldowns = new EnumMap<>(Attack.class);
    private final Set<UUID> hitThisAttack = new HashSet<>();
    private boolean airborne;
    private Vec3 jumpVel = Vec3.ZERO;

    public MushroomKingEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, BossEvent.BossBarColor.YELLOW, BossEvent.BossBarColor.PINK);
        this.xpReward = 100;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 1000.0)
                .add(Attributes.ARMOR, 4.0)
                .add(Attributes.ATTACK_DAMAGE, 6.0)
                .add(Attributes.MOVEMENT_SPEED, 0.2)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.6)
                .add(Attributes.FOLLOW_RANGE, 32.0)
                .add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 16.0F));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) { return false; }

    @Override
    protected boolean isInvulnerableNow() { return attack == Attack.PHASE_CHANGE; }

    // ============================================================ AI

    // ============================================================ ギミック：眠りの胞子
    private int sleepTimer, sleepCd = 200;
    private boolean anyoneSlept;
    private final java.util.Map<UUID, Integer> drowsy = new java.util.HashMap<>();
    private static final int SLEEP_TIME = 160, SLEEP_AT = 40;
    private static final org.joml.Vector3f SLEEP_SPORE = new org.joml.Vector3f(0.95F, 0.7F, 0.95F);

    private boolean tickGimmick(ServerLevel sl) {
        if (attack == Attack.PHASE_CHANGE) return false;
        if (sleepTimer > 0) {
            sleepTimer--;
            getNavigation().stop();
            int t = SLEEP_TIME - sleepTimer;
            double r = 3.0 + 5.0 * t / SLEEP_TIME;
            if (tickCount % 2 == 0) {
                for (int i = 0; i < 12; i++) {
                    double a = random.nextDouble() * Math.PI * 2, rr = Math.sqrt(random.nextDouble()) * r;
                    sl.sendParticles(i % 3 == 0 ? ParticleTypes.SPORE_BLOSSOM_AIR : new DustParticleOptions(SLEEP_SPORE, 1.5F),
                            getX() + Math.cos(a) * rr, getY() + 0.3 + random.nextDouble() * 1.5, getZ() + Math.sin(a) * rr, 1, 0, 0, 0, 0);
                }
                Gimmicks.ring(sl, position().add(0, 0.2, 0), r, new DustParticleOptions(SLEEP_SPORE, 1.0F), 24);
            }
            for (ServerPlayer p : Gimmicks.fighters(this, 30)) {
                int n = drowsy.getOrDefault(p.getUUID(), 0);
                if (n < 0) { drowsy.put(p.getUUID(), n + 1); continue; }           // 眠っている
                if (Gimmicks.inside(p, position(), r)) n++; else n = Math.max(0, n - 1);
                drowsy.put(p.getUUID(), n);
                if (n == 15) p.displayClientMessage(net.minecraft.network.chat.Component.literal("§dねむくなってきた… 胞子から出て！"), true);
                if (n >= SLEEP_AT) {
                    anyoneSlept = true;
                    drowsy.put(p.getUUID(), -60);
                    p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 9, false, false));
                    p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60, 0, false, false));
                    heal(40.0F);
                    p.displayClientMessage(net.minecraft.network.chat.Component.literal("§dぐう… 眠ってしまった"), true);
                }
            }
            if (sleepTimer == 0) {
                sleepCd = 800;
                if (!anyoneSlept && !Gimmicks.fighters(this, 30).isEmpty()) {
                    stagger(140);
                    Gimmicks.title(this, "§aだれも眠らなかった！", "§f王様が自分の胞子で眠った。今がチャンス");
                }
            }
            return sleepTimer > 0;                                  // 胞子をまいている間は動かない
        } else if (attack == Attack.NONE && getHealth() <= getMaxHealth() * 0.9F && --sleepCd <= 0) {
            sleepTimer = SLEEP_TIME;
            anyoneSlept = false;
            drowsy.clear();
            playSound(SoundEvents.SNIFFER_SCENTING, 2.0F, 0.6F);
            Gimmicks.title(this, "§d眠りの胞子", "§f胞子が広がる！ 胞子の外へ逃げろ！");
        }
        return false;
    }

    @Override
    protected void onStagger() {
        attack = Attack.NONE;
    }

    @Override
    protected void bossAiStep() {
        LivingEntity target = this.getTarget();
        if (level() instanceof ServerLevel gsl && tickGimmick(gsl)) return;
        if (attack != Attack.NONE) {
            tickAttack(target);
            return;
        }
        if (!isPhase2() && getHealth() <= getMaxHealth() * 0.5F) {
            startAttack(Attack.PHASE_CHANGE);
            return;
        }
        if (globalCooldown > 0) globalCooldown--;
        cooldowns.replaceAll((k, v) -> Math.max(0, v - 1));
        if (target == null || !target.isAlive()) return;

        this.getLookControl().setLookAt(target, 30.0F, 30.0F);
        if (this.tickCount % 10 == 0 || this.getNavigation().isDone()) this.getNavigation().moveTo(target, 1.0);
        if (globalCooldown <= 0) {
            Attack next = chooseAttack(target);
            if (next != null) startAttack(next);
        }
    }

    private Attack chooseAttack(LivingEntity target) {
        double dist = Math.sqrt(this.distanceToSqr(target.getX(), this.getY(), target.getZ()))
                - (this.getBbWidth() + target.getBbWidth()) / 2.0;
        List<Attack> pool = new ArrayList<>();
        if (countMinions() < MAX_MINIONS - 1) add(pool, Attack.SUMMON, 2);
        if (isPhase2()) add(pool, Attack.SPORE_BURST, 2);
        if (dist < 3.5) {
            add(pool, Attack.SPIN, 3);
            add(pool, Attack.SPORE, 3);
        } else if (dist < 10) {
            add(pool, Attack.HOP, 3);
            add(pool, Attack.SPORE, 1);
        } else {
            add(pool, Attack.HOP, 2);
        }
        if (pool.isEmpty()) return null;
        return pool.get(this.random.nextInt(pool.size()));
    }

    private void add(List<Attack> pool, Attack a, int weight) {
        if (cooldowns.getOrDefault(a, 0) > 0 || a == lastAttack) return;
        for (int i = 0; i < weight; i++) pool.add(a);
    }

    private void startAttack(Attack a) {
        this.attack = a;
        this.attackTick = 0;
        this.hitThisAttack.clear();
        this.airborne = false;
        this.getNavigation().stop();
        this.triggerAnim("main", a.name());
    }

    private void endAttack() {
        Attack done = this.attack;
        this.attack = Attack.NONE;
        this.lastAttack = done;
        this.cooldowns.put(done, done.cooldown);
        this.globalCooldown = done == Attack.PHASE_CHANGE ? 10 : (isPhase2() ? 34 : 50);
    }

    private int countMinions() {
        return level().getEntitiesOfClass(MushroomMinionEntity.class, getBoundingBox().inflate(32)).size();
    }

    // ============================================================ attacks
    private void tickAttack(LivingEntity target) {
        int t = ++this.attackTick;
        ServerLevel sl = (ServerLevel) level();
        Vector3f col = isPhase2() ? SPORE2 : SPORE;
        switch (attack) {
            case SPORE -> {                         // 胞子  0.8 秒かさを震わせてから、周りに胞子をぽふっ（鈍化）
                double r = isPhase2() ? 6.0 : 5.0;
                if (t < 16 && t % 3 == 0) ring(sl, position(), r, col);
                if (t == 16) {
                    sl.sendParticles(new DustParticleOptions(col, 2.0F), getX(), getY() + 2.5, getZ(), 120, r * 0.5, 1.2, r * 0.5, 0);
                    sl.sendParticles(ParticleTypes.SPORE_BLOSSOM_AIR, getX(), getY() + 2, getZ(), 60, r * 0.5, 1.0, r * 0.5, 0);
                    for (LivingEntity e : inRadius(position(), r, 3.0)) {
                        if (damage(e, dmg(4, 5), 0.6))
                            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, isPhase2() ? 1 : 0), this);
                    }
                    playSound(SoundEvents.PUFFER_FISH_BLOW_UP, 2.0F, 0.6F);
                }
            }
            case SUMMON -> {                        // 子分を呼ぶ  両手を上げて、周りから小さなキノコが生える
                if (t == 20) {
                    int n = Math.min(isPhase2() ? 3 : 2, MAX_MINIONS - countMinions());
                    for (int i = 0; i < n; i++) {
                        double a = random.nextDouble() * Mth.TWO_PI, r = 2.5 + random.nextDouble() * 2;
                        double x = getX() + Math.cos(a) * r, z = getZ() + Math.sin(a) * r;
                        MushroomMinionEntity m = ModEntities.MUSHROOM_MINION.get().create(sl);
                        if (m == null) continue;
                        m.moveTo(x, groundY(x, getY() + 2, z), z, random.nextFloat() * 360, 0);
                        m.finalizeSpawn(sl, sl.getCurrentDifficultyAt(m.blockPosition()), MobSpawnType.MOB_SUMMONED, null);
                        if (target != null) m.setTarget(target);
                        sl.addFreshEntity(m);
                        sl.sendParticles(new DustParticleOptions(col, 1.5F), x, m.getY() + 0.3, z, 20, 0.4, 0.3, 0.4, 0);
                    }
                    playSound(SoundEvents.ROOTED_DIRT_PLACE, 2.0F, 0.6F);
                    playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 2.0F, 1.4F);
                }
            }
            case HOP -> {                           // ぴょんと跳んでつぶす  0.45 秒で跳び、着地で半径3.5
                if (t < 9) face(target, 30);
                if (t == 9) jumpAt(target, 8.0);
                if (t > 11) landCheck(sl);
            }
            case SPIN -> {                          // くるくる回転  腕を広げて回り、近くを3回たたく
                if (t == 6 || t == 14 || t == 22) {
                    for (LivingEntity e : inRadius(position(), 3.0, 2.5)) damage(e, dmg(5, 6), 1.0);
                    playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.5F, 1.4F);
                    sl.sendParticles(ParticleTypes.SWEEP_ATTACK, getX(), getY() + 1.4, getZ(), 3, 1.2, 0.2, 1.2, 0);
                }
            }
            case SPORE_BURST -> {                   // 胞子の大爆発（第2形態）  2 秒ためて半径 9。輪の外へ逃げればかわせる
                double r = 9.0;
                if (t < 40 && t % 2 == 0) ring(sl, position(), r * Math.min(1.0, t / 30.0), col);
                if (t < 40 && t % 8 == 0) playSound(SoundEvents.PUFFER_FISH_BLOW_UP, 2.0F, 0.5F + t * 0.02F);
                if (t == 42) {
                    sl.sendParticles(new DustParticleOptions(col, 2.5F), getX(), getY() + 2, getZ(), 300, r * 0.5, 1.5, r * 0.5, 0);
                    sl.sendParticles(ParticleTypes.SPORE_BLOSSOM_AIR, getX(), getY() + 2, getZ(), 120, r * 0.5, 1.5, r * 0.5, 0);
                    for (LivingEntity e : inRadius(position(), r, 4.0)) {
                        if (damage(e, 7.0F, 1.2)) {
                            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 1), this);
                            e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 0), this);
                        }
                    }
                    playSound(SoundEvents.GENERIC_EXPLODE.value(), 1.0F, 1.6F);
                    shake(10);
                }
            }
            case PHASE_CHANGE -> {                  // 第2形態へ  冠がくるっと回って、かさが赤紫に
                if (t == 30) {
                    setPhase(2);
                    shake(10);
                    playSound(SoundEvents.AMETHYST_BLOCK_RESONATE, 2.5F, 0.6F);
                    playSound(SoundEvents.PUFFER_FISH_BLOW_UP, 2.5F, 0.4F);
                    sl.sendParticles(new DustParticleOptions(SPORE2, 2.0F), getX(), getY() + 2.5, getZ(), 120, 2, 1.5, 2, 0);
                    for (LivingEntity e : inRadius(position(), 5.0, 3.0)) {
                        e.knockback(1.5, getX() - e.getX(), getZ() - e.getZ());
                        launch(e, 0.4);
                    }
                }
            }
            default -> {}
        }
        if (attackTick >= attack.length) endAttack();
    }

    private void jumpAt(LivingEntity target, double maxDist) {
        Vec3 to = target != null ? target.position() : position().add(forward().scale(4));
        Vec3 d = to.subtract(position()).multiply(1, 0, 1);
        double dist = Math.min(d.length(), maxDist);
        Vec3 dir = d.lengthSqr() > 1e-4 ? d.normalize() : forward();
        jumpVel = dir.scale(dist / 18.0);
        this.setDeltaMovement(jumpVel.x, 0.75, jumpVel.z);
        this.hasImpulse = true;
        this.airborne = true;
        playSound(SoundEvents.SLIME_JUMP, 2.0F, 0.6F);
    }

    private void landCheck(ServerLevel sl) {
        if (!airborne) return;
        if (!this.onGround()) {
            this.setDeltaMovement(jumpVel.x, this.getDeltaMovement().y, jumpVel.z);
            return;
        }
        airborne = false;
        this.setDeltaMovement(this.getDeltaMovement().multiply(0.2, 1, 0.2));
        for (LivingEntity e : inRadius(position(), 3.5, 2.5)) {
            if (hitThisAttack.add(e.getUUID()) && damage(e, dmg(8, 10), 1.2)) launch(e, 0.35);
        }
        ring(sl, position(), 3.5, isPhase2() ? SPORE2 : SPORE);
        sl.sendParticles(ParticleTypes.SPORE_BLOSSOM_AIR, getX(), getY() + 0.5, getZ(), 30, 1.5, 0.3, 1.5, 0);
        playSound(SoundEvents.SLIME_SQUISH, 2.5F, 0.5F);
        shake(6);
    }

    private void ring(ServerLevel sl, Vec3 c, double r, Vector3f col) {
        int n = Math.max(12, (int) (r * 5));
        for (int k = 0; k < n; k++) {
            double a = k * Mth.TWO_PI / n;
            sl.sendParticles(new DustParticleOptions(col, 1.3F), c.x + Math.cos(a) * r, c.y + 0.15, c.z + Math.sin(a) * r, 1, 0, 0, 0, 0);
        }
    }

    // ============================================================ client
    @Override
    protected void clientTick() {
        if (random.nextInt(isPhase2() ? 2 : 4) == 0) {
            level().addParticle(new DustParticleOptions(isPhase2() ? SPORE2 : SPORE, 0.9F), getX() + (random.nextDouble() - 0.5) * 3.5,
                    getY() + 3.0 + random.nextDouble() * 0.6, getZ() + (random.nextDouble() - 0.5) * 3.5, 0, -0.01, 0);
        }
    }

    @Override
    protected void deathParticles() {
        level().addParticle(ParticleTypes.SPORE_BLOSSOM_AIR, getX() + (random.nextDouble() - 0.5) * 3, getY() + random.nextDouble() * 3,
                getZ() + (random.nextDouble() - 0.5) * 3, 0, 0.05, 0);
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        this.attack = Attack.NONE;
        if (!level().isClientSide) {
            playSound(SoundEvents.PUFFER_FISH_DEATH, 2.0F, 0.5F);
            // 子分も胞子になって消える
            for (MushroomMinionEntity m : level().getEntitiesOfClass(MushroomMinionEntity.class, getBoundingBox().inflate(40))) m.discard();
        }
    }

    @Override
    protected SoundEvent getAmbientSound() { return SoundEvents.MOOSHROOM_CONVERT; }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.SLIME_HURT; }

    @Override
    protected SoundEvent getDeathSound() { return null; }

    @Override
    public int getAmbientSoundInterval() { return 240; }

    // ============================================================ GeckoLib
    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        AnimationController<MushroomKingEntity> main = new AnimationController<>(this, "main", 3, state -> {
            if (this.isDeadOrDying()) return state.setAndContinue(DEATH);
            return state.setAndContinue(state.isMoving() ? WALK : IDLE);
        });
        for (Attack a : Attack.values()) {
            if (a.anim != null) main.triggerableAnim(a.name(), RawAnimation.begin().thenPlay(A + a.anim));
        }
        main.triggerableAnim("death", DEATH);
        controllers.add(main);
    }
}
