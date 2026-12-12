package com.chigusa.jsnboss.entity;

import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 炎の騎士。
 * 技はすべて「状態機械」で動く：startAttack() で技を始め、tickAttack() で
 * アニメーションの決まったタイミング（tick）に当たり判定や弾の発射を行う。
 * 1 tick = 0.05 秒。アニメーションの秒数 × 20 = tick。
 * ギミック 燭台：まわりに燭台が4つ立ち、灯っているあいだ騎士は炎に守られる（受けるダメージ半分）。
 *   燭台を叩くと火が消える。騎士はときどき火を灯し直す。4つ同時に消すと炎が尽きて動けなくなる。
 */
public class FireKnightEntity extends AbstractBoss implements com.chigusa.jsnboss.dungeon.GimmickPart.Host {


    // ------------------------------------------------------------ animations
    private static final String A = "animation.fire_knight.";
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop(A + "idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop(A + "walk");
    private static final RawAnimation DEATH = RawAnimation.begin().thenPlayAndHold(A + "death");

    /** 技の一覧。length = アニメーションの長さ(tick)、cooldown = 同じ技を再び使えるまでの tick */
    public enum Attack {
        NONE(0, 0, null),
        SWEEP(30, 40, "attack_sweep"),
        COMBO(48, 80, "attack_combo"),
        DASH(32, 70, "attack_dash"),
        LEAP(44, 120, "attack_leap"),
        PILLAR(36, 100, "attack_pillar"),
        FIREBALL(28, 60, "attack_fireball"),
        WAVE_V(26, 80, "attack_wave_v"),
        WAVE_H(24, 60, "attack_wave_h"),
        PHASE_CHANGE(50, 0, "phase_change");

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
    private int globalCooldown = 40;
    private final Map<Attack, Integer> cooldowns = new EnumMap<>(Attack.class);

    private Vec3 dashDir = Vec3.ZERO;
    private boolean leapLanded;
    private final Set<UUID> hitThisAttack = new HashSet<>();
    /** 1回の火柱の技で、同じ相手には1本しか当たらないようにする */
    public final Set<UUID> pillarHits = new HashSet<>();

    public FireKnightEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, BossEvent.BossBarColor.RED, BossEvent.BossBarColor.BLUE);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 1500.0)
                .add(Attributes.ARMOR, 10.0)
                .add(Attributes.ARMOR_TOUGHNESS, 4.0)
                .add(Attributes.ATTACK_DAMAGE, 12.0)
                .add(Attributes.MOVEMENT_SPEED, 0.27)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.FOLLOW_RANGE, 40.0)
                .add(Attributes.STEP_HEIGHT, 1.5);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 16.0F));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    protected void clientTick() {
        ambientParticles();
    }


    // ============================================================ ギミック：燭台
    private final List<UUID> candles = new ArrayList<>();
    private int candleTimer, candleCd = 200;
    private static final int CANDLE_TIME = 600;

    private int litCandles(ServerLevel sl) {
        int n = 0;
        for (Entity e : Gimmicks.alive(sl, candles)) if (((com.chigusa.jsnboss.dungeon.GimmickPart) e).tag == 1) n++;
        return n;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (candleTimer > 0 && level() instanceof ServerLevel sl && litCandles(sl) > 0) {
            amount *= 0.5F;
            sl.sendParticles(ParticleTypes.FLAME, getX(), getY() + 1.2, getZ(), 6, 0.5, 0.6, 0.5, 0.02);
        }
        return super.hurt(source, amount);
    }

    @Override
    public void partBroken(com.chigusa.jsnboss.dungeon.GimmickPart part, DamageSource source) {}

    @Override
    public boolean partHit(com.chigusa.jsnboss.dungeon.GimmickPart part, DamageSource source) {
        if (source.getEntity() instanceof ServerPlayer && part.tag == 1 && level() instanceof ServerLevel sl) {
            part.tag = 0;
            playSound(SoundEvents.FIRE_EXTINGUISH, 1.5F, 1.0F);
            sl.sendParticles(ParticleTypes.SMOKE, part.getX(), part.getY() + 1.4, part.getZ(), 12, 0.3, 0.1, 0.1, 0.02);
            if (litCandles(sl) == 0) {
                endCandles(sl);
                stagger(140);
                Gimmicks.title(this, "§a燭台の火が消えた！", "§f騎士の炎が尽きた。今がチャンス");
            }
        }
        return true;
    }

    private boolean tickGimmick(ServerLevel sl) {
        if (attack == Attack.PHASE_CHANGE) return false;
        if (candleTimer > 0) {
            candleTimer--;
            List<Entity> cs = Gimmicks.alive(sl, candles);
            for (Entity e : cs) {
                if (((com.chigusa.jsnboss.dungeon.GimmickPart) e).tag != 1) continue;
                if (tickCount % 3 == 0) sl.sendParticles(ParticleTypes.FLAME, e.getX(), e.getY() + 1.3, e.getZ(), 3, 0.3, 0.05, 0.05, 0.005);
                if (tickCount % 8 == 0) Gimmicks.line(sl, e.position().add(0, 1.3, 0), position().add(0, 1.4, 0), ParticleTypes.SMALL_FLAME, 1.2);
            }
            if (candleTimer % 100 == 50) {                           // 消えた燭台を1つ灯し直す
                for (Entity e : cs) if (((com.chigusa.jsnboss.dungeon.GimmickPart) e).tag == 0) {
                    ((com.chigusa.jsnboss.dungeon.GimmickPart) e).tag = 1;
                    Gimmicks.line(sl, position().add(0, 1.4, 0), e.position().add(0, 1.3, 0), ParticleTypes.FLAME, 0.5);
                    playSound(SoundEvents.FIRECHARGE_USE, 1.5F, 0.8F);
                    break;
                }
            }
            if (candleTimer % 20 == 0) Gimmicks.bar(this, 48, "§6燭台 灯っている " + litCandles(sl) + " / 4   あと" + candleTimer / 20 + "秒");
            if (candleTimer == 0) {
                playSound(SoundEvents.BLAZE_SHOOT, 3.0F, 0.5F);
                sl.sendParticles(ParticleTypes.FLAME, getX(), getY() + 1, getZ(), 150, 4, 0.5, 4, 0.1);
                for (ServerPlayer p : Gimmicks.fighters(this, 9)) if (damage(p, dmg(12, 15), 1.2)) p.igniteForSeconds(4);
                Gimmicks.title(this, "§c炎があふれ出した！", "");
                endCandles(sl);
            }
        } else if (attack == Attack.NONE && getHealth() <= getMaxHealth() * 0.9F && --candleCd <= 0) {
            double a0 = random.nextDouble() * Math.PI * 2;
            for (int i = 0; i < 4; i++) {
                double a = a0 + i * Math.PI / 2;
                var c = Gimmicks.part(this, com.chigusa.jsnboss.registry.ModDungeon.CANDELABRA.get(), getX() + Math.cos(a) * 9, getY(), getZ() + Math.sin(a) * 9, 1);
                if (c != null) candles.add(c.getUUID());
            }
            candleTimer = CANDLE_TIME;
            playSound(SoundEvents.BLAZE_AMBIENT, 2.0F, 0.6F);
            Gimmicks.title(this, "§6燭台", "§f燭台を叩いて、4つ同時に火を消せ！");
        }
        return false;
    }

    private void endCandles(ServerLevel sl) {
        for (Entity e : Gimmicks.alive(sl, candles)) e.discard();
        candles.clear();
        candleTimer = 0;
        candleCd = 900;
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
        if (getPhase() == 1 && getHealth() <= getMaxHealth() * 0.5F) {
            startAttack(Attack.PHASE_CHANGE);
            return;
        }

        if (globalCooldown > 0) globalCooldown--;
        cooldowns.replaceAll((k, v) -> Math.max(0, v - 1));
        if (target == null || !target.isAlive()) return;

        this.getLookControl().setLookAt(target, 30.0F, 30.0F);
        if (this.tickCount % 10 == 0 || this.getNavigation().isDone()) {
            this.getNavigation().moveTo(target, 1.0);
        }
        if (globalCooldown <= 0) {
            Attack next = chooseAttack(target);
            if (next != null) startAttack(next);
        }
    }

    /** 距離で技を選ぶ。近いと剣、離れると火の玉や斬撃。 */
    private Attack chooseAttack(LivingEntity target) {
        double dist = Math.sqrt(this.distanceToSqr(target.getX(), this.getY(), target.getZ()))
                - (this.getBbWidth() + target.getBbWidth()) / 2.0;
        boolean sight = this.hasLineOfSight(target);
        List<Attack> pool = new ArrayList<>();
        if (!isPhase2()) {
            if (dist < 3.5) { add(pool, Attack.SWEEP, 5); add(pool, Attack.PILLAR, 1); }
            else if (dist < 11) { add(pool, Attack.DASH, 4); add(pool, Attack.PILLAR, 3); if (sight) add(pool, Attack.WAVE_H, 3); }
            else if (sight) { add(pool, Attack.FIREBALL, 4); add(pool, Attack.WAVE_H, 2); add(pool, Attack.PILLAR, 2); }
        } else {
            if (dist < 3.5) { add(pool, Attack.COMBO, 5); add(pool, Attack.SWEEP, 2); add(pool, Attack.LEAP, 1); }
            else if (dist < 13) { add(pool, Attack.DASH, 3); add(pool, Attack.LEAP, 3); add(pool, Attack.PILLAR, 3); if (sight) add(pool, Attack.WAVE_V, 3); }
            else if (sight) { add(pool, Attack.FIREBALL, 4); add(pool, Attack.LEAP, 2); add(pool, Attack.WAVE_V, 2); add(pool, Attack.PILLAR, 2); }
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
        this.leapLanded = false;
        this.hitThisAttack.clear();
        if (a == Attack.PILLAR) this.pillarHits.clear();
        this.getNavigation().stop();
        this.triggerAnim("main", a.name());
    }

    private void endAttack() {
        Attack done = this.attack;
        this.attack = Attack.NONE;
        this.lastAttack = done;
        if (done == Attack.PHASE_CHANGE) {
            this.globalCooldown = 10;
            return;
        }
        this.cooldowns.put(done, done.cooldown);
        this.globalCooldown = isPhase2() ? 26 : 44;
        // 第2形態の縦斬撃は、そのまま横斬撃につなげて2連発にする
        if (done == Attack.WAVE_V && isPhase2()) startAttack(Attack.WAVE_H);
    }

    @Override
    protected void onPhaseChanged(int phase) {
        AttributeInstance speed = this.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) speed.setBaseValue(phase >= 2 ? 0.33 : 0.27);
    }

    /** 変身中は無敵 */
    @Override
    protected boolean isInvulnerableNow() {
        return attack == Attack.PHASE_CHANGE;
    }

    @Override
    protected void deathParticles() {
        ParticleOptions fire = isPhase2() ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.FLAME;
        int n = Math.max(0, 6 - this.deathTime / 10);
        for (int i = 0; i < n; i++) {
            level().addParticle(fire, getX() + (random.nextDouble() - 0.5) * 1.5, getY() + random.nextDouble() * 3,
                    getZ() + (random.nextDouble() - 0.5) * 1.5, 0, 0.05, 0);
        }
        level().addParticle(ParticleTypes.LARGE_SMOKE, getX() + (random.nextDouble() - 0.5), getY() + random.nextDouble() * 2.5,
                getZ() + (random.nextDouble() - 0.5), 0, 0.03, 0);
    }

    // ============================================================ attacks
    private void tickAttack(LivingEntity target) {
        int t = ++this.attackTick;
        switch (attack) {
            case SWEEP -> {                         // 横なぎ  当たり 0.75秒
                if (t < 13) face(target, 25);
                if (t == 15) { swingSound(); hitArc(5.0, 75, dmg(12, 16), 1.0); }
            }
            case COMBO -> {                         // 3連撃  0.5 / 1.0 / 1.7秒
                if (t < 9 || (t > 11 && t < 18) || (t > 21 && t < 30)) face(target, 25);
                if (t == 10) { swingSound(); hitArc(5.0, 75, 12, 0.6); }
                if (t == 20) { swingSound(); hitArc(5.0, 75, 12, 0.6); }
                if (t == 34) {
                    hitArc(5.5, 60, 18, 1.4);
                    impact(this.position().add(forward().scale(3.0)), 3.0F, 12);
                }
            }
            case DASH -> {                          // 突進斬り  0.6〜0.9秒で突進、0.9秒で斬る
                if (t < 12) face(target, 25);
                if (t == 12) {
                    dashDir = target != null
                            ? new Vec3(target.getX() - getX(), 0, target.getZ() - getZ()).normalize()
                            : forward();
                    playSound(SoundEvents.RAVAGER_ROAR, 1.5F, 1.3F);
                }
                if (t >= 12 && t <= 18) {
                    this.setDeltaMovement(dashDir.x * 1.3, this.getDeltaMovement().y, dashDir.z * 1.3);
                    this.hasImpulse = true;
                    for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class,
                            this.getBoundingBox().inflate(0.8), this::canHit)) {
                        if (hitThisAttack.add(e.getUUID())) damage(e, dmg(15, 20), 1.6);
                    }
                }
                if (t == 18) {
                    swingSound();
                    hitArc(4.5, 60, dmg(15, 20), 1.6);
                    this.setDeltaMovement(this.getDeltaMovement().multiply(0.2, 1, 0.2));
                }
            }
            case LEAP -> {                          // 跳躍叩きつけ  0.4秒で跳ぶ、1.2秒ごろ着地
                if (t < 8) face(target, 30);
                if (t == 8) {
                    Vec3 to = target != null ? target.position().subtract(position()) : forward().scale(6);
                    Vec3 flat = new Vec3(to.x, 0, to.z);
                    double dist = Math.max(0, flat.length() - 2.0);
                    double speed = Math.min(1.6, dist / 8.4);
                    Vec3 dir = flat.lengthSqr() > 1e-4 ? flat.normalize() : forward();
                    this.setDeltaMovement(dir.x * speed, 0.65, dir.z * speed);
                    this.hasImpulse = true;
                    playSound(SoundEvents.RAVAGER_ROAR, 1.5F, 0.8F);
                }
                if (t > 12 && !leapLanded && (this.onGround() || t >= 30)) {
                    leapLanded = true;
                    hitRadius(this.position(), 5.0, dmg(18, 22), 1.8);
                    impact(this.position(), 5.0F, 20);
                }
            }
            case PILLAR -> {                        // 火柱  0.9秒で剣を突き刺す、その1秒後に噴き出す
                if (t < 16) face(target, 25);
                if (t == 18 && target != null) {
                    impact(this.position().add(forward().scale(2.0)), 1.5F, 6);
                    spawnPillar(target.getX(), target.getY(), target.getZ());
                    if (isPhase2()) {
                        Vec3 lead = target.getDeltaMovement().multiply(12, 0, 12);
                        spawnPillar(target.getX() + lead.x, target.getY(), target.getZ() + lead.z);
                        double a = this.random.nextDouble() * Math.PI * 2;
                        double r = 2.5 + this.random.nextDouble();
                        spawnPillar(target.getX() + Math.cos(a) * r, target.getY(), target.getZ() + Math.sin(a) * r);
                    }
                }
            }
            case FIREBALL -> {                      // 火の玉  0.8秒で発射
                if (t <= 16) face(target, 25);
                if (t == 16 && target != null) {
                    Vec3 start = this.position().add(forward().scale(1.6)).add(0, 2.6, 0);
                    Vec3 aim = target.getEyePosition().subtract(start).normalize();
                    int count = isPhase2() ? 3 : 1;
                    for (int i = 0; i < count; i++) {
                        float spread = (i - (count - 1) / 2.0F) * 15.0F * Mth.DEG_TO_RAD;
                        KnightFireballEntity.shoot(this, start, aim.yRot(spread).scale(0.9), isPhase2(), dmg(9, 12));
                    }
                    playSound(SoundEvents.BLAZE_SHOOT, 2.0F, 0.6F);
                }
            }
            case WAVE_V, WAVE_H -> {                // 飛ぶ斬撃  縦0.65秒 / 横0.55秒で発射
                boolean vertical = attack == Attack.WAVE_V;
                int release = vertical ? 13 : 11;
                if (t < release - 1) face(target, 25);
                if (t == release) {
                    swingSound();
                    Vec3 dir = forward();
                    Vec3 start = this.position().add(dir.scale(1.5));
                    FlameSlashEntity.shoot(this, start, dir.scale(1.0), vertical, isPhase2(), dmg(10, 14));
                }
            }
            case PHASE_CHANGE -> {                  // 第2形態へ  1.0秒で炎が青く爆発
                if (t == 20) {
                    setPhase(2);
                    playSound(SoundEvents.GENERIC_EXPLODE.value(), 3.0F, 0.6F);
                    playSound(SoundEvents.RAVAGER_ROAR, 3.0F, 0.5F);
                    shake(30);
                    if (level() instanceof ServerLevel sl) {
                        sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, getX(), getY() + 2, getZ(), 250, 1.5, 1.5, 1.5, 0.2);
                        sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, getX(), getY() + 1.5, getZ(), 1, 0, 0, 0, 0);
                    }
                    // 周りのプレイヤーを吹き飛ばす（ダメージはなし）
                    for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class,
                            this.getBoundingBox().inflate(6.0), this::canHit)) {
                        e.knockback(2.0, getX() - e.getX(), getZ() - e.getZ());
                        e.setDeltaMovement(e.getDeltaMovement().add(0, 0.5, 0));
                        e.hurtMarked = true;
                    }
                }
            }
            default -> {}
        }
        if (t >= attack.length) endAttack();
    }

    /** 地面を叩いた演出：揺れ、音、地面の破片、炎の輪 */
    private void impact(Vec3 at, float radius, int shakeTicks) {
        shake(shakeTicks);
        playSound(SoundEvents.GENERIC_EXPLODE.value(), 1.5F, 0.7F);
        playSound(SoundEvents.ANVIL_LAND, 1.0F, 0.5F);
        if (!(level() instanceof ServerLevel sl)) return;
        ParticleOptions fire = isPhase2() ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.FLAME;
        BlockState ground = level().getBlockState(BlockPos.containing(at.x, at.y - 0.5, at.z));
        int ring = (int) (radius * 12);
        for (int i = 0; i < ring; i++) {
            double a = Math.PI * 2 * i / ring;
            double x = at.x + Math.cos(a) * radius, z = at.z + Math.sin(a) * radius;
            sl.sendParticles(fire, x, at.y + 0.1, z, 2, 0.1, 0.05, 0.1, 0.03);
            if (!ground.isAir()) {
                sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), x, at.y + 0.1, z, 3, 0.2, 0.1, 0.2, 0.15);
            }
        }
        sl.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y + 0.5, at.z, 3, radius * 0.4, 0.2, radius * 0.4, 0);
        sl.sendParticles(ParticleTypes.LARGE_SMOKE, at.x, at.y + 0.3, at.z, 20, radius * 0.5, 0.2, radius * 0.5, 0.02);
    }

    private void spawnPillar(double x, double y, double z) {
        FirePillarEntity.spawn(this, x, groundY(x, y, z), z, isPhase2(), false);
    }

    private void swingSound() {
        playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.5F, 0.6F);
        playSound(SoundEvents.FIRECHARGE_USE, 1.0F, 0.8F);
    }

    /** 兜と肩から立ちのぼる炎、ひびから漏れる煙 */
    private void ambientParticles() {
        ParticleOptions fire = isPhase2() ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.FLAME;
        float yaw = this.yBodyRot * Mth.DEG_TO_RAD;
        double rx = -Mth.cos(yaw), rz = -Mth.sin(yaw);
        if (this.random.nextInt(2) == 0) {
            level().addParticle(fire, getX() + (random.nextDouble() - 0.5) * 0.4, getY() + 3.35,
                    getZ() + (random.nextDouble() - 0.5) * 0.4, 0, 0.05 + random.nextDouble() * 0.03, 0);
        }
        for (int side = -1; side <= 1; side += 2) {
            if (this.random.nextInt(3) == 0) {
                level().addParticle(fire, getX() + rx * side * 0.95 + (random.nextDouble() - 0.5) * 0.3, getY() + 2.85,
                        getZ() + rz * side * 0.95 + (random.nextDouble() - 0.5) * 0.3, 0, 0.04, 0);
            }
        }
        if (this.random.nextInt(5) == 0) {
            level().addParticle(ParticleTypes.SMOKE, getX() + (random.nextDouble() - 0.5), getY() + 1.0 + random.nextDouble() * 1.6,
                    getZ() + (random.nextDouble() - 0.5), 0, 0.02, 0);
        }
        if (this.random.nextInt(isPhase2() ? 4 : 8) == 0) {
            level().addParticle(isPhase2() ? ParticleTypes.SOUL : ParticleTypes.LAVA, getX(), getY() + 2.0, getZ(), 0, 0, 0);
        }
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        this.attack = Attack.NONE;
        if (!level().isClientSide) playSound(SoundEvents.WITHER_DEATH, 2.0F, 0.7F);
    }

    // ============================================================ sounds
    @Override
    protected SoundEvent getAmbientSound() { return SoundEvents.BLAZE_AMBIENT; }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.IRON_GOLEM_HURT; }

    @Override
    protected SoundEvent getDeathSound() { return null; }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.IRON_GOLEM_STEP, 1.0F, 0.7F);
    }

    @Override
    public float getVoicePitch() { return 0.6F; }

    // ============================================================ GeckoLib
    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        AnimationController<FireKnightEntity> main = new AnimationController<>(this, "main", 4, state -> {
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
