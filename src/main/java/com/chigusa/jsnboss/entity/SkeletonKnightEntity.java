package com.chigusa.jsnboss.entity;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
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
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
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
 * 双魂の骸骨騎士（骸骨の双子の第2形態）。黒と青白の骨が半分ずつの、4本腕の騎士。
 * 上の2本で曲刀、下の2本で長弓。先に倒した方で動き方が変わる（剣士が残る＝剣寄り、弓使いが残る＝弓寄り）。
 * ギミック 鏡写し：胸の炎が8秒ごとに黒と青白に変わる。黒い炎の間は近くからの攻撃を、
 *   青白い炎の間は矢・魔法などの離れた攻撃を跳ね返す（攻撃した人に3割返る）。炎を見て攻め方を変える。
 */
public class SkeletonKnightEntity extends AbstractBoss {
    private static final String A = "animation.skeleton_knight.";
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop(A + "idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop(A + "walk");
    private static final RawAnimation DEATH = RawAnimation.begin().thenPlayAndHold(A + "death");

    public enum Attack {
        NONE(0, 0, null),
        RISE(40, 0, "rise"),
        SLASH2(24, 30, "slash2"),
        SHOOT(22, 40, "shoot"),
        SLASH_SHOOT(36, 90, "slash_shoot"),
        ARROW_RING(54, 200, "arrow_ring"),
        PHANTOM(40, 160, "phantom");

        public final int length, cooldown;
        public final String anim;

        Attack(int length, int cooldown, String anim) {
            this.length = length;
            this.cooldown = cooldown;
            this.anim = anim;
        }
    }

    private boolean swordLean = true;
    private boolean risen;
    private Attack attack = Attack.NONE;
    private Attack lastAttack = Attack.NONE;
    private int attackTick;
    private int globalCooldown = 20;
    private final Map<Attack, Integer> cooldowns = new EnumMap<>(Attack.class);
    private final Set<UUID> hitThisAttack = new HashSet<>();
    private final List<Arrow> ring = new ArrayList<>();
    private Vec3 ringCenter = Vec3.ZERO, phantomAt = Vec3.ZERO;

    public SkeletonKnightEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, BossEvent.BossBarColor.WHITE, BossEvent.BossBarColor.WHITE);
        this.xpReward = 300;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 2000.0)
                .add(Attributes.ARMOR, 8.0)
                .add(Attributes.ATTACK_DAMAGE, 12.0)
                .add(Attributes.MOVEMENT_SPEED, 0.32)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.8)
                .add(Attributes.FOLLOW_RANGE, 40.0)
                .add(Attributes.STEP_HEIGHT, 1.5);
    }

    /** true：剣士が残った（剣寄り）、false：弓使いが残った（弓寄り） */
    public void setLean(boolean sword) { this.swordLean = sword; }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 16.0F));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    // ---- ボスバー：双子のバーの次の1本（これが最後）
    @Override
    protected float bossBarProgress() {
        // 1000 + 1000 の2本
        float half = getMaxHealth() * 0.5F, hp = getHealth();
        return Mth.clamp(hp > half ? (hp - half) / half : hp / half, 0, 1);
    }

    @Override
    protected int bossBarsLeft() { return getHealth() > getMaxHealth() * 0.5F ? 1 : 0; }

    @Override
    protected boolean isInvulnerableNow() { return attack == Attack.RISE; }

    // ---- ギミック：鏡写し（true = 黒い炎：近くからの攻撃を返す）
    private boolean blackFlame = true;
    private int stanceTimer = 160;
    private boolean mirrorAnnounced;
    private static final org.joml.Vector3f BLACK = new org.joml.Vector3f(0.15F, 0.1F, 0.2F);
    private static final org.joml.Vector3f PALE = new org.joml.Vector3f(0.6F, 0.9F, 1.0F);

    private void tickMirror(ServerLevel sl) {
        if (attack == Attack.RISE) return;
        if (!mirrorAnnounced) {
            mirrorAnnounced = true;
            Gimmicks.title(this, "§b鏡写し", "§f黒い炎：近くの攻撃を返す ／ 青白い炎：矢と魔法を返す");
        }
        if (--stanceTimer <= 0) {
            blackFlame = !blackFlame;
            stanceTimer = 160;
            playSound(SoundEvents.SOUL_ESCAPE.value(), 2.0F, blackFlame ? 0.5F : 1.4F);
            for (ServerPlayer p : Gimmicks.fighters(this, 40))
                p.displayClientMessage(net.minecraft.network.chat.Component.literal(blackFlame
                        ? "§8黒い炎：近くからの攻撃が返される（弓で狙え）" : "§b青白い炎：矢と魔法が返される（近づいて斬れ）"), true);
        }
        if (tickCount % 3 == 0) {
            Vec3 chest = position().add(0, getBbHeight() * 0.62, 0).add(forward().scale(0.5));
            sl.sendParticles(new net.minecraft.core.particles.DustParticleOptions(blackFlame ? BLACK : PALE, 2.0F), chest.x, chest.y, chest.z, 5, 0.2, 0.2, 0.2, 0);
            sl.sendParticles(blackFlame ? ParticleTypes.SMOKE : ParticleTypes.SOUL_FIRE_FLAME, chest.x, chest.y, chest.z, 2, 0.15, 0.15, 0.15, 0.01);
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!level().isClientSide && attack != Attack.RISE && source.getEntity() instanceof LivingEntity att && att != this) {
            boolean ranged = source.getDirectEntity() instanceof net.minecraft.world.entity.projectile.Projectile
                    || source.is(net.minecraft.world.damagesource.DamageTypes.MAGIC) || source.is(net.minecraft.world.damagesource.DamageTypes.INDIRECT_MAGIC);
            if (ranged != blackFlame) {                         // 跳ね返す
                att.hurt(damageSources().thorns(this), amount * 0.3F);
                playSound(SoundEvents.SHIELD_BLOCK, 1.5F, blackFlame ? 0.6F : 1.4F);
                if (level() instanceof ServerLevel sl)
                    sl.sendParticles(ParticleTypes.ENCHANTED_HIT, getX(), getY() + 1.5, getZ(), 12, 0.6, 0.6, 0.6, 0.2);
                return false;
            }
        }
        return super.hurt(source, amount);
    }

    // ============================================================ AI
    @Override
    protected void bossAiStep() {
        if (level() instanceof ServerLevel sl) tickMirror(sl);
        LivingEntity target = this.getTarget();
        if (!risen) {
            risen = true;
            startAttack(Attack.RISE);
        }
        tickRing();
        // 2本目（赤い魂）に入ったら怒る：少し速く、技の間隔も短く
        if (!isPhase2() && getHealth() <= getMaxHealth() * 0.5F) enrage();
        if (attack != Attack.NONE) {
            tickAttack(target);
            return;
        }
        if (globalCooldown > 0) globalCooldown--;
        cooldowns.replaceAll((k, v) -> Math.max(0, v - 1));
        if (target == null || !target.isAlive()) return;

        this.getLookControl().setLookAt(target, 30.0F, 30.0F);
        double dist = Math.sqrt(distanceToSqr(target));
        if (this.tickCount % 8 == 0) {
            if (swordLean || dist > 14) this.getNavigation().moveTo(target, swordLean ? 1.15 : 1.0);
            else if (dist < 7) {
                Vec3 away = position().add(position().subtract(target.position()).multiply(1, 0, 1).normalize().scale(6));
                this.getNavigation().moveTo(away.x, away.y, away.z, 1.1);
            } else this.getNavigation().stop();
        }
        if (globalCooldown <= 0) {
            Attack next = chooseAttack(target, dist);
            if (next != null) startAttack(next);
        }
    }

    private Attack chooseAttack(LivingEntity target, double dist) {
        List<Attack> pool = new ArrayList<>();
        boolean sight = hasLineOfSight(target);
        int melee = swordLean ? 2 : 1, ranged = swordLean ? 1 : 2;
        if (dist < 4.5) {
            add(pool, Attack.SLASH2, 3 * melee);
            add(pool, Attack.SLASH_SHOOT, 2 * melee);
        }
        if (sight && dist > 3) add(pool, Attack.SHOOT, 3 * ranged);
        add(pool, Attack.ARROW_RING, 1 + ranged);
        add(pool, Attack.PHANTOM, 1 + melee);
        if (pool.isEmpty()) return null;
        return pool.get(random.nextInt(pool.size()));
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
        this.cooldowns.put(done, isPhase2() ? done.cooldown * 3 / 4 : done.cooldown);
        this.globalCooldown = isPhase2() ? 14 : 22;
    }

    private static final net.minecraft.resources.ResourceLocation ENRAGE_SPEED =
            net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("jsnboss", "knight_enrage");

    private void enrage() {
        setPhase(2);
        var speed = getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null && !speed.hasModifier(ENRAGE_SPEED))
            speed.addPermanentModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(ENRAGE_SPEED, 0.2,
                    net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        if (level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.FLAME, getX(), getY() + 1.5, getZ(), 80, 1.0, 1.4, 1.0, 0.06);
            sl.sendParticles(new net.minecraft.core.particles.DustParticleOptions(new org.joml.Vector3f(1.0F, 0.3F, 0.4F), 1.6F),
                    getX(), getY() + 1.5, getZ(), 60, 1.0, 1.4, 1.0, 0);
        }
        playSound(SoundEvents.WITHER_SKELETON_AMBIENT, 2.0F, 0.4F);
        shake(10);
    }

    // ============================================================ attacks
    private void tickAttack(LivingEntity target) {
        int t = ++this.attackTick;
        ServerLevel sl = (ServerLevel) level();
        switch (attack) {
            case RISE -> {                          // 合体して立ち上がる
                if (t == 10) playSound(SoundEvents.WITHER_SKELETON_AMBIENT, 2.5F, 0.4F);
                if (t < 30) sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, getX(), getY() + 1.5, getZ(), 4, 0.8, 1.2, 0.8, 0.03);
            }
            case SLASH2 -> {                        // 上の2本の曲刀で2回斬る
                if (t < 6) face(target, 30);
                if (t == 8 || t == 16) {
                    hitArc(4.5, 75, 13, 0.8);
                    playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.5F, 0.8F);
                    if (target != null) face(target, 40);
                }
            }
            case SHOOT -> {                         // 下の2本の長弓で2本同時に
                if (target != null) face(target, 30);
                if (t == 12 && target != null) {
                    for (int i = -1; i <= 1; i += 2) {
                        Vec3 at = target.getEyePosition().add(forward().yRot(Mth.HALF_PI).scale(i * 0.6));
                        shootAt(at, 2.4F, 10, 0.6F);
                    }
                }
            }
            case SLASH_SHOOT -> {                   // 斬って射る：曲刀で打ち上げ、空中を自分で射抜く
                if (t < 8) face(target, 30);
                if (t == 10) {
                    playSound(SoundEvents.PLAYER_ATTACK_KNOCKBACK, 1.5F, 0.7F);
                    for (LivingEntity e : inArc(4.5, 60)) {
                        if (damage(e, 10, 0)) launch(e, 1.1);
                    }
                }
                if ((t == 18 || t == 22 || t == 26) && target != null) {
                    face(target, 60);
                    shootAt(target.position().add(0, target.getBbHeight() * 0.5, 0), 3.0F, 9, 0.3F);
                }
            }
            case ARROW_RING -> {                    // 骨の矢の結界：まわりに矢を並べ、少しして一斉に内側へ
                if (t == 12 && target != null) {
                    ringCenter = target.position().add(0, 1.0, 0);
                    clearRing();
                    int n = 16;
                    for (int i = 0; i < n; i++) {
                        double a = i * Mth.TWO_PI / n;
                        Arrow arrow = makeArrow(8);
                        arrow.setNoGravity(true);
                        arrow.setPos(ringCenter.x + Math.cos(a) * 7, ringCenter.y, ringCenter.z + Math.sin(a) * 7);
                        Vec3 in = ringCenter.subtract(arrow.position()).normalize();
                        arrow.setDeltaMovement(in.scale(0.001));
                        arrow.setYRot((float) (Mth.atan2(in.x, in.z) * Mth.RAD_TO_DEG));
                        level().addFreshEntity(arrow);
                        ring.add(arrow);
                    }
                    playSound(SoundEvents.WITHER_SKELETON_AMBIENT, 1.5F, 1.4F);
                }
                if (t > 12 && t < 34) {
                    for (Arrow a : ring) {
                        if (!a.isRemoved()) {
                            a.setDeltaMovement(Vec3.ZERO);
                            sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, a.getX(), a.getY(), a.getZ(), 1, 0, 0, 0, 0);
                        }
                    }
                }
                if (t == 34) {
                    for (Arrow a : ring) {
                        if (a.isRemoved()) continue;
                        Vec3 in = ringCenter.subtract(a.position());
                        a.shoot(in.x, in.y, in.z, 1.6F, 0);
                    }
                    playSound(SoundEvents.ARROW_SHOOT, 2.0F, 0.6F);
                }
            }
            case PHANTOM -> {                       // 幻の双子：一瞬だけ分かれて、前と後ろから挟み撃ち
                if (t == 10 && target != null) {
                    Vec3 look = Vec3.directionFromRotation(0, target.getYRot());
                    phantomAt = target.position().add(look.scale(2.5));
                    Vec3 behind = target.position().subtract(look.scale(2.5));
                    sl.sendParticles(ParticleTypes.SOUL, getX(), getY() + 1.5, getZ(), 30, 0.6, 1.2, 0.6, 0.03);
                    this.teleportTo(behind.x, groundY(behind.x, behind.y + 2, behind.z), behind.z);
                    face(target, 180);
                    playSound(SoundEvents.ENDERMAN_TELEPORT, 1.5F, 0.6F);
                }
                if (t >= 10 && t < 20) {
                    sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, phantomAt.x, phantomAt.y + 1.4, phantomAt.z, 6, 0.4, 1.0, 0.4, 0.01);
                    sl.sendParticles(ParticleTypes.SOUL, phantomAt.x, phantomAt.y + 1.4, phantomAt.z, 2, 0.4, 1.0, 0.4, 0.01);
                }
                if (t == 20) {
                    hitArc(4.5, 70, 14, 1.0);
                    for (LivingEntity e : inRadius(phantomAt, 2.8, 3.0)) damage(e, 12, 1.0);
                    sl.sendParticles(ParticleTypes.SWEEP_ATTACK, phantomAt.x, phantomAt.y + 1.2, phantomAt.z, 3, 0.6, 0.3, 0.6, 0);
                    playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 2.0F, 0.6F);
                    shake(8);
                }
            }
            case NONE -> {}
        }
        if (attack != Attack.NONE && attackTick >= attack.length) endAttack();
    }

    /** 並べた矢は撃つまで止めておく。撃った矢は少しして片づける */
    private void tickRing() {
        ring.removeIf(a -> a.isRemoved() || a.tickCount > 120);
    }

    private void clearRing() {
        for (Arrow a : ring) a.discard();
        ring.clear();
    }

    private Arrow makeArrow(float damage) {
        Arrow arrow = new Arrow(level(), this, new ItemStack(Items.ARROW), null);
        arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
        arrow.setBaseDamage(damage / 2.0);
        return arrow;
    }

    private void shootAt(Vec3 at, float speed, float damage, float spread) {
        Vec3 from = getEyePosition().subtract(0, 0.6, 0);
        Vec3 d = at.subtract(from);
        Arrow arrow = makeArrow(damage);
        arrow.setPos(from.x, from.y, from.z);
        arrow.shoot(d.x, d.y + d.horizontalDistance() * 0.12, d.z, speed, spread);
        level().addFreshEntity(arrow);
        playSound(SoundEvents.SKELETON_SHOOT, 1.4F, 0.7F);
    }

    // ============================================================ client / misc
    @Override
    protected void clientTick() {
        if (isPhase2() && random.nextInt(2) == 0) {       // 2本目：赤い魂の火
            level().addParticle(random.nextBoolean() ? ParticleTypes.FLAME
                            : new net.minecraft.core.particles.DustParticleOptions(new org.joml.Vector3f(1.0F, 0.3F, 0.4F), 1.2F),
                    getX() + (random.nextDouble() - 0.5) * 1.2, getY() + 1 + random.nextDouble() * 2.4,
                    getZ() + (random.nextDouble() - 0.5) * 1.2, 0, 0.02, 0);
        } else if (random.nextInt(2) == 0) {
            level().addParticle(random.nextBoolean() ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.SOUL,
                    getX() + (random.nextDouble() - 0.5) * 1.2, getY() + 1 + random.nextDouble() * 2.4,
                    getZ() + (random.nextDouble() - 0.5) * 1.2, 0, 0.02, 0);
        }
    }

    @Override
    protected void deathParticles() {
        level().addParticle(ParticleTypes.SOUL, getX() + (random.nextDouble() - 0.5) * 1.5, getY() + random.nextDouble() * 3, getZ() + (random.nextDouble() - 0.5) * 1.5, 0, 0.06, 0);
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        this.attack = Attack.NONE;
        clearRing();
        if (!level().isClientSide) playSound(SoundEvents.WITHER_SKELETON_DEATH, 2.0F, 0.5F);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("SwordLean", swordLean);
        tag.putBoolean("Risen", risen);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("SwordLean")) swordLean = tag.getBoolean("SwordLean");
        risen = tag.getBoolean("Risen");
    }

    @Override
    protected SoundEvent getAmbientSound() { return SoundEvents.WITHER_SKELETON_AMBIENT; }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.WITHER_SKELETON_HURT; }

    @Override
    protected SoundEvent getDeathSound() { return null; }

    @Override
    public float getVoicePitch() { return 0.6F; }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        AnimationController<SkeletonKnightEntity> main = new AnimationController<>(this, "main", 3, state -> {
            if (this.isDeadOrDying()) return state.setAndContinue(DEATH);
            if (!state.isMoving()) return state.setAndContinue(IDLE);
            return state.setAndContinue(WALK);
        });
        for (Attack a : Attack.values()) {
            if (a.anim != null) main.triggerableAnim(a.name(), RawAnimation.begin().thenPlay(A + a.anim));
        }
        main.triggerableAnim("death", DEATH);
        controllers.add(main);
    }
}
