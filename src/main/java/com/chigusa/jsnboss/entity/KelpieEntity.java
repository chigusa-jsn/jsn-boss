package com.chigusa.jsnboss.entity;

import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FluidState;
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
 * 泡沢のケルピー。水をまとった馬。水の上も歩ける。
 * 泡の牢（打ち上げて落下ダメージ）・波の突進・水柱・渦潮・いななきで戦う。
 * 第2形態（HP半分）：体がもっと透き通り、泡を3つずつ飛ばし、部屋いっぱいの「大波」を使う。
 * 水はすべて見た目だけで、水ブロックは置かない。
 * ギミック 水位：水かさがどんどん増え、深くなるほど動きにくく、息が苦しくなる。ケルピーは水の中で回復する。
 *   まわりの水封じの貝を3つとも割ると水が引いて、ケルピーは陸に取り残されて動けなくなる。
 */
public class KelpieEntity extends AbstractBoss implements com.chigusa.jsnboss.dungeon.GimmickPart.Host {
    private static final String A = "animation.kelpie.";
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop(A + "idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop(A + "walk");
    private static final RawAnimation RUN = RawAnimation.begin().thenLoop(A + "run");
    private static final RawAnimation DEATH = RawAnimation.begin().thenPlayAndHold(A + "death");

    private static final Vector3f AQUA = new Vector3f(0.5F, 0.9F, 1.0F);

    public enum Attack {
        NONE(0, 0, null),
        BUBBLE(30, 110, "bubble"),
        WAVE_CHARGE(34, 90, "wave_charge"),
        PILLAR(36, 130, "pillar"),
        WHIRLPOOL(64, 220, "whirlpool"),
        REAR(30, 80, "rear"),
        BIG_WAVE(76, 320, "big_wave"),
        PHASE_CHANGE(60, 0, "phase_change");

        public final int length, cooldown;
        public final String anim;

        Attack(int length, int cooldown, String anim) {
            this.length = length;
            this.cooldown = cooldown;
            this.anim = anim;
        }
    }

    /** 予告してから噴き上がる水柱 */
    private record Pillar(double x, double y, double z, int at) {}

    private Attack attack = Attack.NONE;
    private Attack lastAttack = Attack.NONE;
    private int attackTick;
    private int globalCooldown = 40;
    private final Map<Attack, Integer> cooldowns = new EnumMap<>(Attack.class);
    private final Set<UUID> hitThisAttack = new HashSet<>();
    private final List<Pillar> pillars = new ArrayList<>();
    private Vec3 chargeDir = Vec3.ZERO;

    public KelpieEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, BossEvent.BossBarColor.BLUE, BossEvent.BossBarColor.WHITE);
        this.xpReward = 250;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 1800.0)
                .add(Attributes.ARMOR, 8.0)
                .add(Attributes.ATTACK_DAMAGE, 12.0)
                .add(Attributes.MOVEMENT_SPEED, 0.32)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.7)
                .add(Attributes.FOLLOW_RANGE, 40.0)
                .add(Attributes.STEP_HEIGHT, 1.5);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 16.0F));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    // ---- 水の馬：水の上に立てて、おぼれず、流されない
    @Override
    public boolean canStandOnFluid(FluidState fluid) { return fluid.is(FluidTags.WATER); }

    @Override
    public boolean isPushedByFluid() { return false; }

    @Override
    protected boolean isInvulnerableNow() { return attack == Attack.PHASE_CHANGE; }

    // ============================================================ AI

    // ============================================================ ギミック：水位
    private final List<UUID> seals = new ArrayList<>();
    private int floodTimer, floodCd = 240;
    private double floodBase;
    private static final int FLOOD_TIME = 360;
    private static final org.joml.Vector3f WATER = new org.joml.Vector3f(0.3F, 0.6F, 1.0F);

    @Override
    public void partBroken(com.chigusa.jsnboss.dungeon.GimmickPart part, DamageSource source) {
        seals.remove(part.getUUID());
        playSound(SoundEvents.GLASS_BREAK, 1.5F, 1.3F);
        if (seals.isEmpty() && floodTimer > 0 && level() instanceof ServerLevel sl) {
            endFlood(sl);
            stagger(140);
            Gimmicks.title(this, "§a水が引いた！", "§fケルピーが陸に取り残された。今がチャンス");
        }
    }

    private double floodLevel() {
        int t = FLOOD_TIME - floodTimer;
        return Math.min(2.6, t / 100.0);
    }

    private boolean tickGimmick(ServerLevel sl) {
        if (attack == Attack.PHASE_CHANGE) return false;
        if (floodTimer > 0) {
            floodTimer--;
            double lv = floodLevel(), y = floodBase + lv;
            if (tickCount % 3 == 0) {
                for (int i = 0; i < 40; i++) {
                    double a = random.nextDouble() * Math.PI * 2, r = Math.sqrt(random.nextDouble()) * 16;
                    sl.sendParticles(i % 4 == 0 ? ParticleTypes.SPLASH : new DustParticleOptions(WATER, 1.4F),
                            getX() + Math.cos(a) * r, y, getZ() + Math.sin(a) * r, 1, 0, 0, 0, 0);
                }
            }
            for (ServerPlayer p : Gimmicks.fighters(this, 20)) {
                double depth = y - p.getY();
                if (depth <= 0.2) continue;
                p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 10, depth > 1.2 ? 2 : 0, false, false));
                if (depth > 1.4 && tickCount % 20 == 0) p.hurt(damageSources().drown(), 3.0F);
            }
            if (tickCount % 20 == 0 && getY() < y) heal(15.0F);
            if (floodTimer % 20 == 0) Gimmicks.bar(this, 48, "§9水位 " + String.format("%.1f", lv) + "  貝のこり " + seals.size() + "   あと" + floodTimer / 20 + "秒");
            if (floodTimer == 0) {
                playSound(SoundEvents.GENERIC_SPLASH, 3.0F, 0.5F);
                for (ServerPlayer p : Gimmicks.fighters(this, 16)) damage(p, dmg(14, 16), 1.5);
                Gimmicks.title(this, "§c大波が押し寄せた！", "");
                endFlood(sl);
            }
        } else if (attack == Attack.NONE && getHealth() <= getMaxHealth() * 0.9F && --floodCd <= 0) {
            floodBase = getY();
            double a0 = random.nextDouble() * Math.PI * 2;
            for (int i = 0; i < 3; i++) {
                double a = a0 + i * Math.PI * 2 / 3;
                var s = Gimmicks.part(this, com.chigusa.jsnboss.registry.ModDungeon.WATER_SEAL.get(), getX() + Math.cos(a) * 9, getY(), getZ() + Math.sin(a) * 9, 0);
                if (s != null) seals.add(s.getUUID());
            }
            floodTimer = FLOOD_TIME;
            playSound(SoundEvents.AMBIENT_UNDERWATER_ENTER, 3.0F, 0.6F);
            Gimmicks.title(this, "§9水位", "§f水かさが増していく！ 水封じの貝を3つ割れ！");
        }
        return false;
    }

    private void endFlood(ServerLevel sl) {
        for (Entity e : Gimmicks.alive(sl, seals)) e.discard();
        seals.clear();
        floodTimer = 0;
        floodCd = 900;
    }

    @Override
    protected void onStagger() {
        attack = Attack.NONE;
    }

    @Override
    protected void bossAiStep() {
        LivingEntity target = this.getTarget();
        if (level() instanceof ServerLevel gsl && tickGimmick(gsl)) return;
        this.setAirSupply(this.getMaxAirSupply());   // 水の馬なのでおぼれない
        tickPillars();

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
        if (this.tickCount % 8 == 0 || this.getNavigation().isDone()) this.getNavigation().moveTo(target, 1.0);
        if (globalCooldown <= 0) {
            Attack next = chooseAttack(target);
            if (next != null) startAttack(next);
        }
    }

    private Attack chooseAttack(LivingEntity target) {
        double dist = Math.sqrt(this.distanceToSqr(target.getX(), this.getY(), target.getZ()))
                - (this.getBbWidth() + target.getBbWidth()) / 2.0;
        boolean sight = this.hasLineOfSight(target);
        List<Attack> pool = new ArrayList<>();
        if (isPhase2()) add(pool, Attack.BIG_WAVE, 2);
        if (dist < 4) {
            add(pool, Attack.REAR, 4);
            add(pool, Attack.WHIRLPOOL, 1);
            add(pool, Attack.PILLAR, 2);
        } else if (dist < 14) {
            if (sight) add(pool, Attack.BUBBLE, 3);
            add(pool, Attack.WAVE_CHARGE, 3);
            add(pool, Attack.PILLAR, 3);
            add(pool, Attack.WHIRLPOOL, 2);
        } else {
            if (sight) add(pool, Attack.BUBBLE, 3);
            add(pool, Attack.WAVE_CHARGE, 2);
            add(pool, Attack.PILLAR, 2);
            add(pool, Attack.WHIRLPOOL, 2);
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
        this.getNavigation().stop();
        this.triggerAnim("main", a.name());
    }

    private void endAttack() {
        Attack done = this.attack;
        this.attack = Attack.NONE;
        this.lastAttack = done;
        this.cooldowns.put(done, done.cooldown);
        this.globalCooldown = done == Attack.PHASE_CHANGE ? 10 : (isPhase2() ? 22 : 34);
    }

    // ============================================================ attacks
    private void tickAttack(LivingEntity target) {
        int t = ++this.attackTick;
        ServerLevel sl = (ServerLevel) level();
        switch (attack) {
            case BUBBLE -> {                        // 泡の牢  0.6 秒に泡を吐く（第2形態は3つ）
                if (t < 12) face(target, 25);
                if (t == 12) {
                    Vec3 head = position().add(forward().scale(2.2)).add(0, 2.4, 0);
                    int n = isPhase2() ? 3 : 1;
                    for (int i = 0; i < n; i++) {
                        Vec3 dir = forward().yRot((i - (n - 1) / 2.0F) * 30 * Mth.DEG_TO_RAD).add(0, -0.15, 0);
                        BubbleEntity.shoot(this, head, target, dir, dmg(4, 5));
                    }
                    playSound(SoundEvents.HORSE_BREATHE, 2.0F, 0.6F);
                }
            }
            case WAVE_CHARGE -> {                   // 波の突進  0.5 秒から波を引いて駆け抜ける
                if (t < 10) face(target, 25);
                if (t == 10) {
                    chargeDir = target != null ? target.position().subtract(position()).multiply(1, 0, 1).normalize() : forward();
                    playSound(SoundEvents.HORSE_GALLOP, 2.5F, 0.6F);
                    playSound(SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 2.0F, 0.8F);
                }
                if (t >= 10 && t <= 26) {
                    this.setDeltaMovement(chargeDir.x * 1.3, this.getDeltaMovement().y, chargeDir.z * 1.3);
                    this.hasImpulse = true;
                    for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(0.8), this::canHit)) {
                        if (hitThisAttack.add(e.getUUID()) && damage(e, dmg(14, 17), 3.0)) launch(e, 0.35);
                    }
                    Vec3 side = new Vec3(-chargeDir.z, 0, chargeDir.x);
                    for (int s = -1; s <= 1; s += 2) {
                        Vec3 w = position().add(side.scale(s * 1.4));
                        sl.sendParticles(ParticleTypes.SPLASH, w.x, getY() + 0.3, w.z, 8, 0.3, 0.2, 0.3, 0.2);
                        sl.sendParticles(ParticleTypes.FALLING_WATER, w.x, getY() + 0.8, w.z, 3, 0.4, 0.3, 0.4, 0);
                    }
                }
                if (t == 27) this.setDeltaMovement(this.getDeltaMovement().multiply(0.2, 1, 0.2));
            }
            case PILLAR -> {                        // 水柱  前足で地面をたたき、相手の足もとに水柱の予告を出す
                if (t < 14) face(target, 25);
                if (t == 16 && target != null) {
                    int n = isPhase2() ? 5 : 3;
                    addPillar(target.getX(), target.getZ(), 22);
                    for (int i = 1; i < n; i++) {
                        double a = random.nextDouble() * Mth.TWO_PI, r = 2.5 + random.nextDouble() * 3.5;
                        addPillar(target.getX() + Math.cos(a) * r, target.getZ() + Math.sin(a) * r, 22 + i * 4);
                    }
                    playSound(SoundEvents.GENERIC_SPLASH, 2.0F, 0.6F);
                    shake(6);
                }
            }
            case WHIRLPOOL -> {                     // 渦潮  回りながら近くの相手を引き寄せ、最後にはじく
                if (t >= 10 && t <= 50) {
                    double radius = 12.0;
                    for (LivingEntity e : inRadius(position(), radius, 4.0)) {
                        Vec3 to = position().subtract(e.position()).multiply(1, 0, 1);
                        double d = to.length();
                        if (d < 1.5) continue;
                        Vec3 in = to.normalize(), around = new Vec3(-in.z, 0, in.x);
                        e.setDeltaMovement(e.getDeltaMovement().add(in.scale(0.09).add(around.scale(0.05))));
                        e.hurtMarked = true;
                    }
                    if (t % 2 == 0) {
                        for (int k = 0; k < 16; k++) {
                            double a = (t * 0.25) + k * Mth.TWO_PI / 16, r = 2 + (k % 4) * 2.5;
                            sl.sendParticles(ParticleTypes.SPLASH, getX() + Math.cos(a) * r, getY() + 0.2, getZ() + Math.sin(a) * r, 2, 0.1, 0.05, 0.1, 0.05);
                            sl.sendParticles(ParticleTypes.BUBBLE_POP, getX() + Math.cos(a) * r, getY() + 0.4, getZ() + Math.sin(a) * r, 1, 0.1, 0.1, 0.1, 0);
                        }
                    }
                    if (t % 10 == 0) playSound(SoundEvents.BUBBLE_COLUMN_WHIRLPOOL_INSIDE, 2.0F, 0.7F);
                }
                if (t == 52) {
                    hitRadius(position(), 4.5, dmg(12, 14), 2.0);
                    sl.sendParticles(ParticleTypes.SPLASH, getX(), getY() + 0.5, getZ(), 120, 3, 0.5, 3, 0.4);
                    playSound(SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 2.5F, 0.6F);
                    shake(10);
                }
            }
            case REAR -> {                          // いななき  前足を上げて 0.8 秒に踏みつけ、水しぶきの衝撃波
                if (t < 8) face(target, 30);
                if (t == 4) playSound(SoundEvents.HORSE_ANGRY, 2.5F, 0.5F);
                if (t == 16) {
                    Vec3 c = position().add(forward().scale(1.8));
                    hitRadius(c, 5.0, dmg(15, 18), 1.8);
                    sl.sendParticles(ParticleTypes.SPLASH, c.x, getY() + 0.3, c.z, 100, 2.5, 0.3, 2.5, 0.3);
                    playSound(SoundEvents.GENERIC_EXPLODE.value(), 1.0F, 1.5F);
                    playSound(SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 2.0F, 0.7F);
                    shake(10);
                }
            }
            case BIG_WAVE -> {                      // 大波（第2形態）  1.5 秒ためて、外へ広がる波。跳ぶか高い所でかわせる
                if (t == 2) playSound(SoundEvents.HORSE_ANGRY, 3.0F, 0.4F);
                if (t <= 30) {
                    for (int k = 0; k < 12; k++) {
                        double a = k * Mth.TWO_PI / 12 + t * 0.1;
                        sl.sendParticles(ParticleTypes.FALLING_WATER, getX() + Math.cos(a) * 2.5, getY() + 0.2 + t * 0.08, getZ() + Math.sin(a) * 2.5, 1, 0, 0, 0, 0);
                    }
                    if (t % 6 == 0) playSound(SoundEvents.BUBBLE_COLUMN_UPWARDS_AMBIENT, 2.0F, 0.6F);
                }
                if (t == 30) {
                    playSound(SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 3.0F, 0.4F);
                    shake(20);
                }
                if (t >= 30 && t <= 52) {
                    double r = (t - 30) * 1.0;
                    for (LivingEntity e : inRadius(position(), r + 0.6, 2.5)) {
                        double d = Math.sqrt(e.distanceToSqr(getX(), e.getY(), getZ()));
                        if (d < r - 1.6 || !hitThisAttack.add(e.getUUID())) continue;
                        if (!e.onGround() || e.getY() > getY() + 2.0) continue;    // 跳んでいる・高い所にいるとかわせる
                        if (damage(e, 14.0F, 0)) {
                            Vec3 out = e.position().subtract(position()).multiply(1, 0, 1).normalize();
                            e.setDeltaMovement(out.x * 2.0, 0.5, out.z * 2.0);
                            e.hurtMarked = true;
                        }
                    }
                    int n = Math.max(12, (int) (r * 6));
                    for (int k = 0; k < n; k++) {
                        double a = k * Mth.TWO_PI / n;
                        double x = getX() + Math.cos(a) * r, z = getZ() + Math.sin(a) * r;
                        sl.sendParticles(ParticleTypes.SPLASH, x, getY() + 0.3, z, 2, 0.15, 0.4, 0.15, 0.1);
                        if (k % 3 == 0) sl.sendParticles(new DustParticleOptions(AQUA, 1.6F), x, getY() + 0.9, z, 1, 0.1, 0.3, 0.1, 0);
                    }
                }
            }
            case PHASE_CHANGE -> {                  // 第2形態へ  前足を上げて体が水に透き通る
                if (t == 28) {
                    setPhase(2);
                    shake(15);
                    playSound(SoundEvents.HORSE_DEATH, 2.5F, 0.5F);
                    playSound(SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 3.0F, 0.5F);
                    sl.sendParticles(ParticleTypes.SPLASH, getX(), getY() + 1.5, getZ(), 200, 3, 1.5, 3, 0.5);
                    sl.sendParticles(new DustParticleOptions(AQUA, 2.0F), getX(), getY() + 1.5, getZ(), 100, 2.5, 1.5, 2.5, 0);
                    for (LivingEntity e : inRadius(position(), 7.0, 4.0)) {
                        e.knockback(2.5, getX() - e.getX(), getZ() - e.getZ());
                        launch(e, 0.6);
                    }
                }
            }
            default -> {}
        }
        if (attackTick >= attack.length) endAttack();
    }

    private void addPillar(double x, double z, int delay) {
        pillars.add(new Pillar(x, groundY(x, getY() + 3, z), z, this.tickCount + delay));
    }

    /** 予告の水たまり → 時間になったら水柱が噴き上がって打ち上げる */
    private void tickPillars() {
        if (pillars.isEmpty() || !(level() instanceof ServerLevel sl)) return;
        pillars.removeIf(p -> {
            int left = p.at() - this.tickCount;
            if (left > 0) {
                if (this.tickCount % 2 == 0) {
                    for (int k = 0; k < 8; k++) {
                        double a = k * Mth.TWO_PI / 8 + this.tickCount * 0.2;
                        sl.sendParticles(ParticleTypes.SPLASH, p.x() + Math.cos(a) * 1.5, p.y() + 0.1, p.z() + Math.sin(a) * 1.5, 1, 0, 0, 0, 0);
                    }
                    sl.sendParticles(ParticleTypes.BUBBLE_POP, p.x(), p.y() + 0.2, p.z(), 3, 0.6, 0.05, 0.6, 0);
                }
                return false;
            }
            for (int h = 0; h < 8; h++) {
                sl.sendParticles(ParticleTypes.SPLASH, p.x(), p.y() + h, p.z(), 14, 0.5, 0.4, 0.5, 0.15);
                sl.sendParticles(ParticleTypes.FALLING_WATER, p.x(), p.y() + h, p.z(), 4, 0.6, 0.3, 0.6, 0);
            }
            sl.sendParticles(new DustParticleOptions(AQUA, 2.0F), p.x(), p.y() + 4, p.z(), 30, 0.5, 3, 0.5, 0);
            level().playSound(null, p.x(), p.y(), p.z(), SoundEvents.PLAYER_SPLASH_HIGH_SPEED, net.minecraft.sounds.SoundSource.HOSTILE, 1.5F, 0.8F);
            for (LivingEntity e : inRadius(new Vec3(p.x(), p.y(), p.z()), 1.8, 3.0)) {
                if (e.hurt(this.damageSources().mobAttack(this), dmg(10, 12))) {
                    e.setDeltaMovement(e.getDeltaMovement().x * 0.3, 1.25, e.getDeltaMovement().z * 0.3);
                    e.hurtMarked = true;
                }
            }
            return true;
        });
    }

    // ============================================================ client
    @Override
    protected void clientTick() {
        if (random.nextInt(isPhase2() ? 1 : 2) == 0) {
            level().addParticle(ParticleTypes.FALLING_WATER, getX() + (random.nextDouble() - 0.5) * 2.5, getY() + 0.5 + random.nextDouble() * 2.5,
                    getZ() + (random.nextDouble() - 0.5) * 3, 0, 0, 0);
        }
        if (random.nextInt(3) == 0) {
            level().addParticle(ParticleTypes.SPLASH, getX() + (random.nextDouble() - 0.5) * 2.5, getY() + 0.2,
                    getZ() + (random.nextDouble() - 0.5) * 3, 0, 0.05, 0);
        }
    }

    @Override
    protected void deathParticles() {
        level().addParticle(ParticleTypes.SPLASH, getX() + (random.nextDouble() - 0.5) * 2.5, getY() + random.nextDouble() * 2.5,
                getZ() + (random.nextDouble() - 0.5) * 3, 0, 0.1, 0);
        level().addParticle(ParticleTypes.BUBBLE_POP, getX() + (random.nextDouble() - 0.5) * 2.5, getY() + random.nextDouble() * 2.5,
                getZ() + (random.nextDouble() - 0.5) * 3, 0, 0.05, 0);
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        this.attack = Attack.NONE;
        this.pillars.clear();
        if (!level().isClientSide) playSound(SoundEvents.HORSE_DEATH, 2.0F, 0.5F);
    }

    @Override
    protected SoundEvent getAmbientSound() { return SoundEvents.HORSE_AMBIENT; }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.HORSE_HURT; }

    @Override
    protected SoundEvent getDeathSound() { return null; }

    @Override
    public float getVoicePitch() { return 0.6F; }

    // ============================================================ GeckoLib
    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        AnimationController<KelpieEntity> main = new AnimationController<>(this, "main", 3, state -> {
            if (this.isDeadOrDying()) return state.setAndContinue(DEATH);
            if (!state.isMoving()) return state.setAndContinue(IDLE);
            return state.setAndContinue(this.getDeltaMovement().horizontalDistanceSqr() > 0.012 ? RUN : WALK);
        });
        for (Attack a : Attack.values()) {
            if (a.anim != null) main.triggerableAnim(a.name(), RawAnimation.begin().thenPlay(A + a.anim));
        }
        main.triggerableAnim("death", DEATH);
        controllers.add(main);
    }
}
