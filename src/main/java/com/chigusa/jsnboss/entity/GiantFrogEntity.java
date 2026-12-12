package com.chigusa.jsnboss.entity;

import net.minecraft.world.entity.Entity;
import net.minecraft.server.level.ServerPlayer;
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
import net.minecraft.world.entity.AreaEffectCloud;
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
 * 毒沼の大ガエル（HP 1700）。沼のぬし。
 * 舌で引き寄せる・毒の玉を吐いて毒の沼を作る・跳びつぶし・鳴き声の衝撃波で戦う。
 * 第2形態（HP半分）：毒が体じゅうに回って目が赤くなり、三連跳びと「毒の雨」を使う。
 * 毒の沼は見た目と効果だけで、ブロックは置かない・壊さない。自分は毒が効かない。
 * ギミック 丸呑み：だれか1人を丸呑みにする。8秒以内にみんなで（呑まれた人も中から）120ダメージ
 *   与えると吐き出して目を回す。間に合わないと強い毒といっしょに吐き出される。
 */
public class GiantFrogEntity extends AbstractBoss {
    private static final String A = "animation.giant_frog.";
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop(A + "idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop(A + "walk");
    private static final RawAnimation DEATH = RawAnimation.begin().thenPlayAndHold(A + "death");

    private static final Vector3f TOXIC = new Vector3f(0.55F, 0.95F, 0.25F);
    private static final Vector3f VENOM = new Vector3f(0.75F, 0.35F, 1.0F);
    private static final Vector3f TONGUE = new Vector3f(0.9F, 0.35F, 0.5F);

    public enum Attack {
        NONE(0, 0, null),
        TONGUE(32, 90, "tongue"),
        SPIT(30, 80, "spit"),
        LEAP(44, 110, "leap"),
        CROAK(36, 160, "croak"),
        TRIPLE_LEAP(84, 220, "triple_leap"),
        TOXIC_RAIN(52, 260, "toxic_rain"),
        PHASE_CHANGE(60, 0, "phase_change");

        public final int length, cooldown;
        public final String anim;

        Attack(int length, int cooldown, String anim) {
            this.length = length;
            this.cooldown = cooldown;
            this.anim = anim;
        }
    }

    /** 飛んでいく毒の玉（放物線）→ 落ちたところに毒の沼 */
    private record Glob(Vec3 from, Vec3 to, int start, int flight, float radius, int seconds) {}

    private Attack attack = Attack.NONE;
    private Attack lastAttack = Attack.NONE;
    private int attackTick;
    private int globalCooldown = 40;
    private final Map<Attack, Integer> cooldowns = new EnumMap<>(Attack.class);
    private final Set<UUID> hitThisAttack = new HashSet<>();
    private final List<Glob> globs = new ArrayList<>();
    private boolean airborne;
    private Vec3 jumpVel = Vec3.ZERO;

    public GiantFrogEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, BossEvent.BossBarColor.GREEN, BossEvent.BossBarColor.PURPLE);
        this.xpReward = 200;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 1700.0)
                .add(Attributes.ARMOR, 8.0)
                .add(Attributes.ATTACK_DAMAGE, 12.0)
                .add(Attributes.MOVEMENT_SPEED, 0.24)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.8)
                .add(Attributes.FOLLOW_RANGE, 40.0)
                .add(Attributes.STEP_HEIGHT, 1.5);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 16.0F));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    /** 毒のぬしなので、毒は効かない */
    @Override
    public boolean canBeAffected(MobEffectInstance effect) {
        if (effect.is(MobEffects.POISON)) return false;
        return super.canBeAffected(effect);
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) { return false; }

    @Override
    protected boolean isInvulnerableNow() { return attack == Attack.PHASE_CHANGE; }

    // ============================================================ AI

    // ============================================================ ギミック：丸呑み
    private UUID swallowed;
    private int swallowTimer, swallowCd = 240;
    private float swallowDamage;
    private static final int SWALLOW_TIME = 160;
    private static final float SWALLOW_BREAK = 120.0F;

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean r = super.hurt(source, amount);
        if (r && swallowTimer > 0) swallowDamage += amount;
        return r;
    }

    private boolean tickGimmick(ServerLevel sl) {
        if (attack == Attack.PHASE_CHANGE) return false;
        if (swallowTimer > 0) {
            swallowTimer--;
            Entity e = swallowed != null ? sl.getEntity(swallowed) : null;
            if (!(e instanceof ServerPlayer p) || !p.isAlive()) { swallowTimer = 0; swallowed = null; return false; }
            p.teleportTo(getX(), getY() + 0.6, getZ());
            p.setDeltaMovement(Vec3.ZERO);
            p.fallDistance = 0;
            p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 30, 0, false, false));
            if (swallowTimer % 20 == 0) {
                p.hurt(damageSources().magic(), 2.0F);
                Gimmicks.bar(this, 48, "§2丸呑み！ カエルを叩いて吐き出させろ  " + (int) Math.min(SWALLOW_BREAK, swallowDamage) + " / " + (int) SWALLOW_BREAK + "  あと" + swallowTimer / 20 + "秒");
            }
            if (tickCount % 4 == 0) sl.sendParticles(ParticleTypes.ITEM_SLIME, getX(), getY() + 1.5, getZ(), 4, 0.8, 0.5, 0.8, 0.05);
            if (swallowDamage >= SWALLOW_BREAK) {
                spitOut(p, false);
                stagger(120);
                Gimmicks.title(this, "§a吐き出させた！", "§f大ガエルが目を回している。今がチャンス");
            } else if (swallowTimer == 0) {
                spitOut(p, true);
            }
        } else if (attack == Attack.NONE && getHealth() <= getMaxHealth() * 0.9F && --swallowCd <= 0) {
            List<ServerPlayer> fs = Gimmicks.fighters(this, 16);
            if (fs.isEmpty()) return false;
            ServerPlayer p = fs.get(random.nextInt(fs.size()));
            Gimmicks.line(sl, position().add(0, 1.2, 0), p.position().add(0, 1, 0), new DustParticleOptions(new org.joml.Vector3f(1.0F, 0.45F, 0.6F), 1.5F), 0.4);
            playSound(SoundEvents.FROG_EAT, 3.0F, 0.5F);
            swallowed = p.getUUID();
            swallowTimer = SWALLOW_TIME;
            swallowDamage = 0;
            swallowCd = 800;
            Gimmicks.title(p, "§2丸呑みにされた！", "§f中からカエルを叩け！");
            for (ServerPlayer o : fs) if (o != p) Gimmicks.title(o, "§2" + p.getName().getString() + " が丸呑みにされた！", "§fカエルを叩いて吐き出させろ！");
        }
        return false;
    }

    private void spitOut(ServerPlayer p, boolean failed) {
        swallowTimer = 0;
        swallowed = null;
        Vec3 f = forward();
        p.teleportTo(getX() + f.x * 2.5, getY() + 1.0, getZ() + f.z * 2.5);
        p.setDeltaMovement(f.x * 1.2, 0.5, f.z * 1.2);
        p.hurtMarked = true;
        playSound(SoundEvents.FROG_TONGUE, 3.0F, 0.5F);
        if (failed) {
            damage(p, dmg(14, 16), 0);
            p.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 1));
            heal(80.0F);
            Gimmicks.title(p, "§c吐き出された…", "§f強い毒にやられた");
        }
    }

    @Override
    protected void onStagger() {
        attack = Attack.NONE;
    }

    @Override
    protected void bossAiStep() {
        LivingEntity target = this.getTarget();
        if (level() instanceof ServerLevel gsl && tickGimmick(gsl)) return;
        tickGlobs();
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
        if (isPhase2()) {
            add(pool, Attack.TOXIC_RAIN, 2);
            if (dist > 4) add(pool, Attack.TRIPLE_LEAP, 2);
        }
        if (dist < 4) {
            add(pool, Attack.CROAK, 3);
            add(pool, Attack.LEAP, 1);
            add(pool, Attack.SPIT, 1);
        } else if (dist < 13) {
            if (sight) add(pool, Attack.TONGUE, 3);
            add(pool, Attack.SPIT, 3);
            add(pool, Attack.LEAP, 3);
            add(pool, Attack.CROAK, 1);
        } else {
            if (sight && dist < 16) add(pool, Attack.TONGUE, 2);
            add(pool, Attack.SPIT, 2);
            add(pool, Attack.LEAP, 3);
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
        this.globalCooldown = done == Attack.PHASE_CHANGE ? 10 : (isPhase2() ? 22 : 34);
    }

    private Vec3 mouth() {
        return position().add(forward().scale(2.0)).add(0, 1.3, 0);
    }

    // ============================================================ attacks
    private void tickAttack(LivingEntity target) {
        int t = ++this.attackTick;
        ServerLevel sl = (ServerLevel) level();
        switch (attack) {
            case TONGUE -> {                        // 舌  0.5 秒でビュッと伸ばし、当たると引き寄せる
                if (t < 9) face(target, 30);
                if (t == 9) playSound(SoundEvents.FROG_TONGUE, 2.5F, 0.6F);
                if (t == 10 && target != null) {
                    Vec3 from = mouth();
                    Vec3 to = target.getEyePosition().subtract(0, 0.4, 0);
                    Vec3 d = to.subtract(from);
                    double len = Math.min(d.length(), 16.0);
                    boolean ahead = d.multiply(1, 0, 1).normalize().dot(forward()) > 0.75;
                    boolean hit = ahead && d.length() <= 16.0 && hasLineOfSight(target);
                    Vec3 n = d.normalize();
                    for (double k = 0; k < len; k += 0.4) {
                        Vec3 q = from.add(n.scale(k));
                        sl.sendParticles(new DustParticleOptions(TONGUE, 1.6F), q.x, q.y, q.z, 1, 0, 0, 0, 0);
                    }
                    if (hit && damage(target, dmg(8, 10), 0)) {
                        // 口の前まで引き寄せる
                        Vec3 pull = from.subtract(target.position()).multiply(1, 0, 1);
                        double dist = pull.length();
                        if (dist > 2.5) {
                            Vec3 v = pull.normalize().scale(Math.min(2.4, 0.35 + dist * 0.16));
                            target.setDeltaMovement(v.x, 0.35, v.z);
                            target.hurtMarked = true;
                        }
                        if (isPhase2()) target.addEffect(new MobEffectInstance(MobEffects.POISON, 60, 0), this);
                        playSound(SoundEvents.SLIME_ATTACK, 2.0F, 0.6F);
                    }
                }
            }
            case SPIT -> {                          // 毒吐き  0.65 秒に毒の玉を吐く。落ちたところが毒の沼になる
                if (t < 12) face(target, 25);
                if (t == 13 && target != null) {
                    int n = isPhase2() ? 3 : 1;
                    for (int i = 0; i < n; i++) {
                        Vec3 at = target.position();
                        if (i > 0) {
                            double a = random.nextDouble() * Mth.TWO_PI, r = 3 + random.nextDouble() * 3;
                            at = at.add(Math.cos(a) * r, 0, Math.sin(a) * r);
                        }
                        lob(at, isPhase2() ? 3.0F : 2.5F, isPhase2() ? 7 : 6);
                    }
                    playSound(SoundEvents.LLAMA_SPIT, 2.5F, 0.5F);
                }
            }
            case LEAP -> {                          // 跳びつぶし  0.5 秒ためて相手のところへ跳び、腹から落ちる
                if (t < 10) face(target, 30);
                if (t == 10) jumpAt(target, 16.0, 1.0);
                if (t > 12) landCheck(sl, 5.0, dmg(14, 16), isPhase2());
            }
            case TRIPLE_LEAP -> {                   // 三連跳び（第2形態）  1.4 秒ごとに3回
                int k = (t - 1) % 28;
                if (k < 6) face(target, 40);
                if (k == 6) jumpAt(target, 12.0, 0.8);
                if (k > 8) landCheck(sl, 4.0, 12.0F, true);
                if (k == 27) hitThisAttack.clear();
            }
            case CROAK -> {                         // 鳴き声  鳴き袋をふくらませて衝撃波（2回）。吐き気
                if (t == 4) playSound(SoundEvents.FROG_AMBIENT, 3.0F, 0.4F);
                if (t == 18 || t == 26) {
                    shockRing(sl, 8.0F);
                    for (LivingEntity e : inRadius(position(), 8.0, 3.0)) {
                        if (damage(e, dmg(6, 8), 1.6)) {
                            launch(e, 0.3);
                            e.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 100, 0), this);
                        }
                    }
                    playSound(SoundEvents.FROG_LONG_JUMP, 3.0F, 0.4F);
                    playSound(SoundEvents.WARDEN_SONIC_BOOM, 0.6F, 1.8F);
                    shake(8);
                }
            }
            case TOXIC_RAIN -> {                    // 毒の雨（第2形態）  空へ毒を吐き上げ、周りに毒の玉が降る
                if (t == 12 || t == 26) {
                    sl.sendParticles(new DustParticleOptions(TOXIC, 2.0F), getX(), getY() + 3, getZ(), 40, 0.5, 2.5, 0.5, 0);
                    playSound(SoundEvents.LLAMA_SPIT, 3.0F, 0.4F);
                    List<Player> players = sl.getEntitiesOfClass(Player.class, getBoundingBox().inflate(20, 8, 20),
                            p -> !p.isSpectator() && !p.isCreative());
                    for (int i = 0; i < 6; i++) {
                        Vec3 base = players.isEmpty() ? position() : players.get(random.nextInt(players.size())).position();
                        double a = random.nextDouble() * Mth.TWO_PI, r = i == 0 ? 0 : 2 + random.nextDouble() * 5;
                        Vec3 at = base.add(Math.cos(a) * r, 0, Math.sin(a) * r);
                        Vec3 sky = new Vec3(at.x, getY() + 14, at.z);
                        globs.add(new Glob(sky, at, this.tickCount + i * 3, 24, 2.0F, 4));
                    }
                }
            }
            case PHASE_CHANGE -> {                  // 第2形態へ  大きく鳴いて、毒が体じゅうに回る
                if (t == 32) {
                    setPhase(2);
                    shake(15);
                    playSound(SoundEvents.FROG_DEATH, 3.0F, 0.4F);
                    playSound(SoundEvents.WARDEN_SONIC_BOOM, 1.0F, 1.4F);
                    sl.sendParticles(new DustParticleOptions(VENOM, 2.0F), getX(), getY() + 1.5, getZ(), 120, 2.5, 1.2, 2.5, 0);
                    sl.sendParticles(new DustParticleOptions(TOXIC, 2.0F), getX(), getY() + 1.5, getZ(), 80, 2.5, 1.2, 2.5, 0);
                    shockRing(sl, 7.0F);
                    for (LivingEntity e : inRadius(position(), 7.0, 4.0)) {
                        e.knockback(2.5, getX() - e.getX(), getZ() - e.getZ());
                        launch(e, 0.6);
                    }
                    puddle(position(), 4.0F, 8);
                }
            }
            default -> {}
        }
        if (attackTick >= attack.length) endAttack();
    }

    /** target の方へ放物線で跳ぶ（届くのは maxDist まで） */
    private void jumpAt(LivingEntity target, double maxDist, double up) {
        Vec3 to = target != null ? target.position() : position().add(forward().scale(6));
        Vec3 d = to.subtract(position()).multiply(1, 0, 1);
        double dist = Math.min(d.length(), maxDist);
        Vec3 dir = d.lengthSqr() > 1e-4 ? d.normalize() : forward();
        // 滞空は up 1.0 でだいたい 24 tick。空中では横の速さを保つ（landCheck）
        Vec3 v = dir.scale(dist / (24.0 * up));
        this.jumpVel = v;
        this.setDeltaMovement(v.x, up, v.z);
        this.hasImpulse = true;
        this.airborne = true;
        playSound(SoundEvents.FROG_LONG_JUMP, 2.5F, 0.5F);
    }

    /** 着地したら衝撃（1回の跳びにつき1回） */
    private void landCheck(ServerLevel sl, double radius, float amount, boolean leavePuddle) {
        if (!airborne) return;
        if (!this.onGround()) {
            // 空中では跳んだ向きに同じ速さで進み続ける
            this.setDeltaMovement(jumpVel.x, this.getDeltaMovement().y, jumpVel.z);
            return;
        }
        airborne = false;
        this.setDeltaMovement(this.getDeltaMovement().multiply(0.2, 1, 0.2));
        for (LivingEntity e : inRadius(position(), radius, 3.0)) {
            if (hitThisAttack.add(e.getUUID()) && damage(e, amount, 1.5)) launch(e, 0.45);
        }
        shockRing(sl, (float) radius);
        sl.sendParticles(ParticleTypes.ITEM_SLIME, getX(), getY() + 0.3, getZ(), 60, radius * 0.4, 0.3, radius * 0.4, 0.2);
        playSound(SoundEvents.SLIME_SQUISH, 3.0F, 0.4F);
        playSound(SoundEvents.GENERIC_EXPLODE.value(), 0.8F, 1.6F);
        shake(10);
        if (leavePuddle) puddle(position(), 2.5F, 5);
    }

    private void shockRing(ServerLevel sl, float r) {
        int n = Math.max(16, (int) (r * 6));
        for (int k = 0; k < n; k++) {
            double a = k * Mth.TWO_PI / n;
            sl.sendParticles(new DustParticleOptions(isPhase2() ? VENOM : TOXIC, 1.8F), getX() + Math.cos(a) * r, getY() + 0.3, getZ() + Math.sin(a) * r, 1, 0, 0.1, 0, 0);
            if (k % 2 == 0) sl.sendParticles(ParticleTypes.SPLASH, getX() + Math.cos(a) * r * 0.6, getY() + 0.3, getZ() + Math.sin(a) * r * 0.6, 2, 0.2, 0.1, 0.2, 0.1);
        }
    }

    /** 口から毒の玉を放物線で飛ばす */
    private void lob(Vec3 at, float radius, int seconds) {
        globs.add(new Glob(mouth(), at, this.tickCount, 18, radius, seconds));
    }

    /** 飛んでいる毒の玉を動かし、落ちたら毒の沼にする */
    private void tickGlobs() {
        if (globs.isEmpty() || !(level() instanceof ServerLevel sl)) return;
        globs.removeIf(g -> {
            int k = this.tickCount - g.start();
            if (k < 0) {
                // 毒の雨：降ってくる場所に予告の円
                if (k > -40 && this.tickCount % 3 == 0) ring(sl, g.to(), g.radius(), TOXIC);
                return false;
            }
            double f = Math.min(1.0, k / (double) g.flight());
            Vec3 p = g.from().lerp(g.to(), f).add(0, g.from().y > g.to().y + 8 ? 0 : Math.sin(f * Math.PI) * 4, 0);
            sl.sendParticles(new DustParticleOptions(TOXIC, 2.2F), p.x, p.y, p.z, 3, 0.15, 0.15, 0.15, 0);
            sl.sendParticles(ParticleTypes.ITEM_SLIME, p.x, p.y, p.z, 1, 0.1, 0.1, 0.1, 0);
            if (this.tickCount % 3 == 0) ring(sl, g.to(), g.radius(), VENOM);
            if (f < 1.0) return false;
            Vec3 ground = new Vec3(g.to().x, groundY(g.to().x, g.to().y + 2, g.to().z), g.to().z);
            for (LivingEntity e : inRadius(ground, g.radius() * 0.7, 2.5)) {
                if (e.hurt(this.damageSources().mobAttack(this), dmg(5, 6))) e.addEffect(new MobEffectInstance(MobEffects.POISON, 80, 0), this);
            }
            puddle(ground, g.radius(), g.seconds());
            level().playSound(null, ground.x, ground.y, ground.z, SoundEvents.SLIME_BLOCK_FALL, net.minecraft.sounds.SoundSource.HOSTILE, 1.5F, 0.6F);
            return true;
        });
    }

    private void ring(ServerLevel sl, Vec3 c, float r, Vector3f col) {
        double y = groundY(c.x, c.y + 2, c.z) + 0.15;
        for (int k = 0; k < 12; k++) {
            double a = k * Mth.TWO_PI / 12;
            sl.sendParticles(new DustParticleOptions(col, 1.2F), c.x + Math.cos(a) * r, y, c.z + Math.sin(a) * r, 1, 0, 0, 0, 0);
        }
    }

    /** 毒の沼（バニラの残留する雲。ブロックは置かない） */
    private void puddle(Vec3 at, float radius, int seconds) {
        AreaEffectCloud cloud = new AreaEffectCloud(level(), at.x, at.y, at.z);
        cloud.setOwner(this);
        cloud.setRadius(radius);
        cloud.setRadiusOnUse(0);
        cloud.setRadiusPerTick(0);
        cloud.setDuration(seconds * 20);
        cloud.setWaitTime(4);
        cloud.setParticle(new DustParticleOptions(TOXIC, 1.2F));
        cloud.addEffect(new MobEffectInstance(MobEffects.POISON, 60, isPhase2() ? 1 : 0));
        level().addFreshEntity(cloud);
    }

    // ============================================================ client
    @Override
    protected void clientTick() {
        if (random.nextInt(isPhase2() ? 2 : 5) == 0) {
            level().addParticle(new DustParticleOptions(isPhase2() ? VENOM : TOXIC, 1.0F), getX() + (random.nextDouble() - 0.5) * 2.5,
                    getY() + 1.8 + random.nextDouble() * 0.6, getZ() + (random.nextDouble() - 0.5) * 3, 0, 0.02, 0);
        }
        if (random.nextInt(8) == 0) {
            level().addParticle(ParticleTypes.DRIPPING_WATER, getX() + (random.nextDouble() - 0.5) * 2.5, getY() + 0.6,
                    getZ() + (random.nextDouble() - 0.5) * 3, 0, 0, 0);
        }
    }

    @Override
    protected void deathParticles() {
        level().addParticle(new DustParticleOptions(TOXIC, 1.5F), getX() + (random.nextDouble() - 0.5) * 2.5, getY() + random.nextDouble() * 2,
                getZ() + (random.nextDouble() - 0.5) * 3, 0, 0.05, 0);
        level().addParticle(ParticleTypes.ITEM_SLIME, getX() + (random.nextDouble() - 0.5) * 2.5, getY() + random.nextDouble() * 2,
                getZ() + (random.nextDouble() - 0.5) * 3, 0, 0.05, 0);
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        this.attack = Attack.NONE;
        this.globs.clear();
        if (!level().isClientSide) playSound(SoundEvents.FROG_DEATH, 2.5F, 0.4F);
    }

    @Override
    protected SoundEvent getAmbientSound() { return SoundEvents.FROG_AMBIENT; }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.FROG_HURT; }

    @Override
    protected SoundEvent getDeathSound() { return null; }

    @Override
    public float getVoicePitch() { return 0.4F; }

    @Override
    protected float getSoundVolume() { return 2.0F; }

    // ============================================================ GeckoLib
    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        AnimationController<GiantFrogEntity> main = new AnimationController<>(this, "main", 3, state -> {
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
