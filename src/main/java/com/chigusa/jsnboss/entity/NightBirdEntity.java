package com.chigusa.jsnboss.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 夜翼の大怪鳥。骨と膜の翼を持つ巨大な夜の鳥。ずっと空を飛び、相手の上空を回りながら襲ってくる。
 * 急降下・つかみ上げ（上空へ運んで落とす）・夜鳥の群れ・羽根の雨。
 * 急降下の瞬間に大怪鳥の方を見ていると、見切られて急降下が外れ、少しのあいだ落ちてくる（攻撃のチャンス）。
 * 第2形態「明けない夜」：まわりが暗くなり、飛んでいるあいだは姿が消える。技の瞬間だけ現れる。
 * 暗視がついている人には、いつも姿が見えて輪郭が光る。
 */
public class NightBirdEntity extends AbstractBoss {
    private static final String A = "animation.night_bird.";
    private static final RawAnimation FLY = RawAnimation.begin().thenLoop(A + "fly");
    private static final RawAnimation DEATH = RawAnimation.begin().thenPlayAndHold(A + "death");
    private static final Vector3f PALE = new Vector3f(0.6F, 0.9F, 1.0F);
    private static final String MINION_TAG = "jsnboss_night_minion";

    public enum Attack {
        NONE(0, 0, null),
        DIVE(56, 90, "dive"),
        GRAB(84, 260, "grab"),
        BOMB_RUN(70, 160, "bomb_run"),
        SWARM(40, 320, "swarm"),
        FEATHER_RAIN(50, 120, "feather_rain"),
        STUNNED(50, 0, "stunned"),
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
    private int globalCooldown = 60;
    private final Map<Attack, Integer> cooldowns = new EnumMap<>(Attack.class);
    private double orbitAngle;
    private Vec3 home;
    private Vec3 diveFrom = Vec3.ZERO, diveTo = Vec3.ZERO, runDir = Vec3.ZERO;
    private boolean hitDive;
    private UUID grabbed;
    private float damageWhileCarrying;

    public NightBirdEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, BossEvent.BossBarColor.BLUE, BossEvent.BossBarColor.PURPLE);
        this.xpReward = 250;
        this.setNoGravity(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 1800.0)
                .add(Attributes.ARMOR, 6.0)
                .add(Attributes.ATTACK_DAMAGE, 12.0)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.FLYING_SPEED, 0.6)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.FOLLOW_RANGE, 64.0);
    }

    @Override
    protected void registerGoals() {
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, false));
    }

    @Override
    protected boolean isInvulnerableNow() { return attack == Attack.PHASE_CHANGE; }

    @Override
    public boolean isNoGravity() { return attack != Attack.STUNNED; }

    // ---- 明けない夜でも、暗視がついている人には姿が見えて、輪郭が光る（暗闇の中でも分かる）
    @Override
    public boolean isInvisibleTo(Player player) {
        if (player.hasEffect(MobEffects.NIGHT_VISION)) return false;
        return super.isInvisibleTo(player);
    }

    @Override
    public boolean isCurrentlyGlowing() {
        if (level().isClientSide && isPhase2() && com.chigusa.jsnboss.client.ClientChecks.localHasNightVision()) return true;
        return super.isCurrentlyGlowing();
    }

    // ============================================================ 飛び方
    /** 真下の地面（40ブロックまで探す） */
    private double floorBelow(double x, double y, double z) {
        BlockPos.MutableBlockPos pos = BlockPos.containing(x, y, z).mutable();
        for (int i = 0; i < 40 && level().getBlockState(pos.below()).isAir(); i++) pos.move(0, -1, 0);
        return pos.getY();
    }

    /** 相手の上空を大きく回る。相手がいないときは、最初にいた場所の上空を回る（どこまでも上がっていかない） */
    private void orbit(LivingEntity target, double radius, double height) {
        if (home == null) home = position();
        Vec3 center = target != null ? target.position() : home;
        orbitAngle += isPhase2() ? 0.034 : 0.025;
        Vec3 want = center.add(Math.cos(orbitAngle) * radius, 0, Math.sin(orbitAngle) * radius);
        double ground = floorBelow(want.x, center.y + height, want.z);
        double y = Math.max(center.y, ground) + height;
        y = Math.min(y, center.y + height + 6);                 // 高くなりすぎない
        flyTo(new Vec3(want.x, y, want.z), 0.45);
    }

    private void flyTo(Vec3 want, double speed) {
        LivingEntity t = getTarget();
        double base = t != null ? t.getY() : (home != null ? home.y : getY());
        if (want.y > base + 22) want = new Vec3(want.x, base + 22, want.z);
        Vec3 d = want.subtract(position());
        Vec3 v = getDeltaMovement().scale(0.8);
        if (isPhase2()) speed *= 1.3;                           // 第2形態は少し速い
        if (d.length() > 0.3) v = v.add(d.normalize().scale(Math.min(speed, d.length()) * 0.2));
        setDeltaMovement(v);
        faceMotion();
    }

    private void faceMotion() {
        Vec3 v = getDeltaMovement();
        if (v.horizontalDistanceSqr() > 1e-3) {
            float yaw = (float) (Mth.atan2(v.z, v.x) * Mth.RAD_TO_DEG) - 90.0F;
            setYRot(Mth.approachDegrees(getYRot(), yaw, 12));
            yBodyRot = getYRot();
            yHeadRot = getYRot();
        }
    }

    // ============================================================ AI
    @Override
    protected void bossAiStep() {
        LivingEntity target = this.getTarget();
        if (isPhase2()) darkNight();
        if (attack != Attack.NONE) {
            setInvisible(false);
            tickAttack(target);
            return;
        }
        if (!isPhase2() && getHealth() <= getMaxHealth() * 0.5F) {
            startAttack(Attack.PHASE_CHANGE);
            return;
        }
        setInvisible(isPhase2());
        if (globalCooldown > 0) globalCooldown--;
        cooldowns.replaceAll((k, v) -> Math.max(0, v - 1));
        orbit(target, 12, 10);
        if (target == null || !target.isAlive() || globalCooldown > 0) return;

        List<Attack> pool = new ArrayList<>();
        add(pool, Attack.DIVE, 4);
        add(pool, Attack.FEATHER_RAIN, 3);
        add(pool, Attack.GRAB, 2);
        add(pool, Attack.BOMB_RUN, 3);
        if (countMinions() < 3) add(pool, Attack.SWARM, 1);
        if (!pool.isEmpty()) startAttack(pool.get(random.nextInt(pool.size())));
    }

    private void add(List<Attack> pool, Attack a, int weight) {
        if (cooldowns.getOrDefault(a, 0) > 0 || a == lastAttack) return;
        for (int i = 0; i < weight; i++) pool.add(a);
    }

    private void startAttack(Attack a) {
        this.attack = a;
        this.attackTick = 0;
        this.hitDive = false;
        this.triggerAnim("main", a.name());
    }

    private void endAttack() {
        Attack done = this.attack;
        this.attack = Attack.NONE;
        this.lastAttack = done;
        this.cooldowns.put(done, done.cooldown);
        this.globalCooldown = isPhase2() ? 30 : 45;
        releaseGrab();
    }

    // ============================================================ attacks
    private void tickAttack(LivingEntity target) {
        int t = ++this.attackTick;
        ServerLevel sl = (ServerLevel) level();
        switch (attack) {
            case DIVE -> {                          // 急降下：舞い上がって鳴き、相手めがけて突っ込む
                if (t <= 20) {
                    if (target != null) flyTo(target.position().add(0, 14, 0), 0.4);
                    if (t == 6) playSound(SoundEvents.PHANTOM_SWOOP, 3.0F, 0.5F);
                    sl.sendParticles(new DustParticleOptions(PALE, 1.5F), getX(), getY() + 1, getZ(), 4, 1.5, 0.5, 1.5, 0);
                }
                if (t == 20 && target != null) {
                    diveFrom = position();
                    diveTo = target.position();
                    if (lookingAtMe(target)) {               // 見切られた！
                        playSound(SoundEvents.PHANTOM_HURT, 3.0F, 0.6F);
                        sl.sendParticles(ParticleTypes.FLASH, getX(), getY() + 1, getZ(), 1, 0, 0, 0, 0);
                        startAttack(Attack.STUNNED);
                        return;
                    }
                }
                if (t > 20 && t <= 42) {
                    Vec3 d = diveTo.subtract(position());
                    if (d.length() > 1.0) setDeltaMovement(d.normalize().scale(isPhase2() ? 2.0 : 1.6));
                    else setDeltaMovement(getDeltaMovement().scale(0.5).add(0, 0.2, 0));
                    faceMotion();
                    if (!hitDive) {
                        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(1.0), this::canHit)) {
                            if (damage(e, dmg(16, 19), 1.8)) {
                                launch(e, 0.4);
                                hitDive = true;
                            }
                        }
                    }
                    sl.sendParticles(ParticleTypes.CLOUD, getX(), getY() + 0.5, getZ(), 2, 0.8, 0.3, 0.8, 0.01);
                }
                if (t > 42) flyTo(position().add(getDeltaMovement().multiply(1, 0, 1).normalize().scale(4)).add(0, 3, 0), 0.6);
            }
            case STUNNED -> {                       // 見切られて落ちてくる：受けるダメージ1.5倍
                if (t == 1) setDeltaMovement(0, -0.6, 0);
                double floor = floorBelow(getX(), getY(), getZ());
                if (getY() < floor + 1.5) setDeltaMovement(getDeltaMovement().multiply(0.5, 0, 0.5));
                if (t % 5 == 0) sl.sendParticles(ParticleTypes.CRIT, getX(), getY() + 2.2, getZ(), 8, 1.0, 0.2, 1.0, 0.1);
                if (t >= 44) setDeltaMovement(0, 0.3, 0);
            }
            case GRAB -> {                          // つかみ上げ：急降下でつかんで上空へ運び、落とす
                if (t <= 14 && target != null) flyTo(target.position().add(0, 9, 0), 0.4);
                if (t == 14 && target != null) {
                    diveTo = target.position();
                    playSound(SoundEvents.PHANTOM_SWOOP, 3.0F, 0.7F);
                }
                if (t > 14 && t <= 34 && grabbed == null) {
                    Vec3 d = diveTo.add(0, 2.0, 0).subtract(position());
                    setDeltaMovement(d.length() > 0.8 ? d.normalize().scale(1.3) : Vec3.ZERO);
                    faceMotion();
                    for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(1.2), this::canHit)) {
                        grabbed = e.getUUID();
                        damageWhileCarrying = 0;
                        damage(e, dmg(6, 8), 0);
                        playSound(SoundEvents.PHANTOM_BITE, 2.5F, 0.6F);
                        break;
                    }
                }
                if (grabbed != null) {
                    Entity e = sl.getEntity(grabbed);
                    if (!(e instanceof LivingEntity held) || !held.isAlive()) {
                        releaseGrab();
                    } else {
                        setDeltaMovement(0.08 * Math.cos(t * 0.1), 0.32, 0.08 * Math.sin(t * 0.1));
                        Vec3 to = position().subtract(0, 2.4, 0).subtract(held.position());
                        held.setDeltaMovement(to.scale(0.7));
                        held.hurtMarked = true;
                        held.fallDistance = 0;
                        if (t >= 70 || damageWhileCarrying >= 40) {
                            playSound(SoundEvents.PHANTOM_FLAP, 3.0F, 0.6F);
                            releaseGrab();
                            attackTick = Math.max(attackTick, 74);
                        }
                    }
                }
                if (t > 34 && grabbed == null) flyTo(position().add(0, 2, 0), 0.4);
            }
            case BOMB_RUN -> {                      // 爆撃：相手の上をまっすぐ横切りながら、真下に爆弾を落とす
                if (t <= 16 && target != null) {
                    Vec3 away = position().subtract(target.position()).multiply(1, 0, 1);
                    away = away.lengthSqr() < 1e-3 ? new Vec3(1, 0, 0) : away.normalize();
                    flyTo(target.position().add(away.scale(14)).add(0, 9, 0), 0.6);
                    runDir = away.scale(-1);
                    if (t == 8) playSound(SoundEvents.PHANTOM_SWOOP, 3.0F, 0.9F);
                }
                if (t > 16 && t <= 62) {
                    setDeltaMovement(runDir.x * (isPhase2() ? 1.0 : 0.8), (target != null ? (target.getY() + 9 - getY()) * 0.1 : 0), runDir.z * (isPhase2() ? 1.0 : 0.8));
                    faceMotion();
                    if (t % (isPhase2() ? 3 : 5) == 0) {
                        Vec3 from = position().add(0, -0.5, 0);
                        double ground = floorBelow(getX(), getY(), getZ());
                        BoulderEntity.throwTnt(this, from, new Vec3(getX() + runDir.x * 1.5, ground, getZ() + runDir.z * 1.5), dmg(12, 14));
                        playSound(SoundEvents.TNT_PRIMED, 1.5F, 1.2F);
                    }
                }
                if (t > 62) flyTo(position().add(runDir.scale(4)).add(0, 2, 0), 0.4);
            }
            case SWARM -> {                         // 夜鳥の群れ：小さな夜鳥（ファントム）を呼ぶ
                if (target != null) orbit(target, 12, 10);
                if (t == 10) playSound(SoundEvents.PHANTOM_AMBIENT, 3.0F, 0.5F);
                if (t == 20) {
                    int n = isPhase2() ? 4 : 3;
                    for (int i = 0; i < n; i++) {
                        Phantom ph = EntityTypeHolder.phantom(sl);
                        if (ph == null) continue;
                        double a = i * Mth.TWO_PI / n;
                        ph.moveTo(getX() + Math.cos(a) * 3, getY(), getZ() + Math.sin(a) * 3, getYRot(), 0);
                        ph.setPhantomSize(0);
                        ph.addTag(MINION_TAG);
                        ph.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 20 * 60 * 10, 0, false, false));
                        if (target != null) ph.setTarget(target);
                        ph.setPersistenceRequired();
                        sl.addFreshEntity(ph);
                        sl.sendParticles(ParticleTypes.LARGE_SMOKE, ph.getX(), ph.getY(), ph.getZ(), 10, 0.4, 0.4, 0.4, 0.02);
                    }
                }
            }
            case FEATHER_RAIN -> {                  // 羽根の雨：上から羽根の刃を降らせる
                if (target != null) flyTo(target.position().add(0, 12, 0), 0.4);
                if (t >= 14 && t <= 44 && t % 2 == 0 && target != null) {
                    for (int i = 0; i < (isPhase2() ? 3 : 2); i++) {
                        double a = random.nextDouble() * Mth.TWO_PI, r = random.nextDouble() * 5;
                        Vec3 at = target.position().add(Math.cos(a) * r, 0, Math.sin(a) * r);
                        Vec3 from = position().add((random.nextDouble() - 0.5) * 6, -1, (random.nextDouble() - 0.5) * 6);
                        FeatherShotEntity.shoot(this, from, at.subtract(from).normalize().scale(1.4), dmg(7, 8));
                    }
                    if (t % 6 == 0) playSound(SoundEvents.PHANTOM_FLAP, 2.0F, 1.2F);
                }
            }
            case PHASE_CHANGE -> {                  // 第2形態「明けない夜」
                flyTo(position().add(0, 0.5, 0), 0.2);
                if (t == 20) {
                    setPhase(2);
                    shake(15);
                    playSound(SoundEvents.PHANTOM_DEATH, 3.0F, 0.4F);
                    sl.sendParticles(ParticleTypes.SQUID_INK, getX(), getY() + 1, getZ(), 200, 4, 2, 4, 0.1);
                    sl.sendParticles(new DustParticleOptions(PALE, 2.0F), getX(), getY() + 1, getZ(), 120, 4, 2, 4, 0);
                }
            }
            default -> {}
        }
        if (attack != Attack.NONE && attackTick >= attack.length) endAttack();
    }

    /** 相手が大怪鳥の方を見ているか（見ていれば急降下を見切られる） */
    private static boolean lookingAtMe(LivingEntity target, NightBirdEntity me) {
        Vec3 look = target.getViewVector(1.0F).normalize();
        Vec3 to = me.position().add(0, 1, 0).subtract(target.getEyePosition()).normalize();
        return look.dot(to) > 0.9;
    }

    private boolean lookingAtMe(LivingEntity target) { return target instanceof Player && lookingAtMe(target, this); }

    private void releaseGrab() {
        grabbed = null;
        damageWhileCarrying = 0;
    }

    /** 明けない夜：近くのプレイヤーを暗くする */
    private void darkNight() {
        if (tickCount % 40 != 0 || !(level() instanceof ServerLevel sl)) return;
        for (ServerPlayer p : sl.players()) {
            if (p.distanceToSqr(this) < 48 * 48 && !p.isSpectator())
                p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 80, 0, false, false));
        }
    }

    private int countMinions() {
        return level().getEntitiesOfClass(Phantom.class, getBoundingBox().inflate(48), p -> p.getTags().contains(MINION_TAG)).size();
    }

    @Override
    public void addAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (home != null) { tag.putDouble("HomeX", home.x); tag.putDouble("HomeY", home.y); tag.putDouble("HomeZ", home.z); }
    }

    @Override
    public void readAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("HomeY")) home = new Vec3(tag.getDouble("HomeX"), tag.getDouble("HomeY"), tag.getDouble("HomeZ"));
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (attack == Attack.STUNNED) amount *= 1.5F;
        boolean r = super.hurt(source, amount);
        if (r && grabbed != null) damageWhileCarrying += amount;
        return r;
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        this.attack = Attack.NONE;
        releaseGrab();
        setInvisible(false);
        setNoGravity(false);
        if (!level().isClientSide) {
            playSound(SoundEvents.PHANTOM_DEATH, 3.0F, 0.4F);
            for (Phantom p : level().getEntitiesOfClass(Phantom.class, getBoundingBox().inflate(64), p -> p.getTags().contains(MINION_TAG))) p.discard();
        }
    }

    // ============================================================ client / sounds
    @Override
    protected void clientTick() {
        if (random.nextInt(isPhase2() ? 1 : 3) == 0) {
            level().addParticle(isPhase2() ? ParticleTypes.SQUID_INK : new DustParticleOptions(PALE, 1.0F),
                    getX() + (random.nextDouble() - 0.5) * 6, getY() + random.nextDouble() * 1.5, getZ() + (random.nextDouble() - 0.5) * 6, 0, -0.02, 0);
        }
    }

    @Override
    protected void deathParticles() {
        level().addParticle(ParticleTypes.LARGE_SMOKE, getX() + (random.nextDouble() - 0.5) * 4, getY() + random.nextDouble() * 2, getZ() + (random.nextDouble() - 0.5) * 4, 0, 0.05, 0);
    }

    @Override
    protected SoundEvent getAmbientSound() { return SoundEvents.PHANTOM_AMBIENT; }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.PHANTOM_HURT; }

    @Override
    protected SoundEvent getDeathSound() { return null; }

    @Override
    public float getVoicePitch() { return 0.4F; }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        AnimationController<NightBirdEntity> main = new AnimationController<>(this, "main", 4, state -> {
            if (this.isDeadOrDying()) return state.setAndContinue(DEATH);
            return state.setAndContinue(FLY);
        });
        for (Attack a : Attack.values()) {
            if (a.anim != null) main.triggerableAnim(a.name(), RawAnimation.begin().thenPlay(A + a.anim));
        }
        main.triggerableAnim("death", DEATH);
        controllers.add(main);
    }

    /** ファントムを作る（EntityType を直接書くと読み込み順で困ることがあるので分けておく） */
    private static final class EntityTypeHolder {
        static Phantom phantom(ServerLevel sl) { return EntityType.PHANTOM.create(sl); }
    }
}
