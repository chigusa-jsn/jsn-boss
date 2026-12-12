package com.chigusa.jsnboss.entity;

import com.chigusa.jsnboss.registry.ModEntities;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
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
 * 骸骨の双子。剣士（黒い骨・曲刀と丸盾）と弓使い（青白い骨・長弓）の2体で1つのボス。
 * ボスバーは2体の体力の合計。剣士が前、弓使いが後ろで戦い、連携技を使う。
 * どちらかが倒れると、残った方が倒れた方の魂を吸い込んで「双魂の骸骨騎士」に合体する（第2形態）。
 * 剣士のスポーンエッグから出すと、弓使いが隣に一緒に現れる。
 * ギミック 魂の糸：2体は光る糸でつながっていて、糸にさわるとダメージ。
 *   片方を倒してから10秒以内にもう片方も倒さないと、倒れた方が半分の体力で起き上がる。
 */
public class SkeletonTwinEntity extends AbstractBoss {

    public enum Attack {
        NONE(0, 0, null),
        // 剣士
        SLASH3(34, 40, "slash3"),
        THRUST(26, 60, "thrust"),
        GUARD(40, 150, "guard"),
        LAUNCH(30, 180, "launch"),
        WARP_SLAM(44, 0, "warp_slam"),
        // 弓使い
        SHOOT3(30, 40, "shoot3"),
        RAIN(44, 150, "rain"),
        BACKSTEP(18, 70, "backstep"),
        WARP_ARROW(30, 220, "warp_arrow"),
        AIR_SHOT(24, 0, "air_shot"),
        // 合体
        MERGE(60, 0, "merge");

        public final int length, cooldown;
        public final String anim;

        Attack(int length, int cooldown, String anim) {
            this.length = length;
            this.cooldown = cooldown;
            this.anim = anim;
        }
    }

    private final boolean sword;
    private final String A;
    private UUID partnerId;
    /** 相方がもう倒れた（自分が倒れたら、相方の魂を呼んで合体する） */
    private boolean partnerDown;
    private boolean spawnedPartner;

    private Attack attack = Attack.NONE;
    private Attack lastAttack = Attack.NONE;
    private int attackTick;
    private int globalCooldown = 40;
    private final Map<Attack, Integer> cooldowns = new EnumMap<>(Attack.class);
    private final Set<UUID> hitThisAttack = new HashSet<>();
    private LivingEntity comboTarget;
    private AbstractArrow warpArrow;
    private Vec3 rainAt = Vec3.ZERO, mergeFrom = Vec3.ZERO;

    public SkeletonTwinEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, BossEvent.BossBarColor.PURPLE, BossEvent.BossBarColor.WHITE);
        this.sword = type == ModEntities.SKELETON_TWIN_SWORD.get();
        this.A = sword ? "animation.skeleton_twin_sword." : "animation.skeleton_twin_bow.";
        this.xpReward = 100;
        this.bossEvent.setName(Component.translatable("entity.jsnboss.skeleton_twins"));
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 1000.0)
                .add(Attributes.ARMOR, 6.0)
                .add(Attributes.ATTACK_DAMAGE, 10.0)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.5)
                .add(Attributes.FOLLOW_RANGE, 40.0)
                .add(Attributes.STEP_HEIGHT, 1.2);
    }

    public boolean isSword() { return sword; }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 16.0F));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public void setCustomName(Component name) {
        super.setCustomName(name);
        this.bossEvent.setName(Component.translatable("entity.jsnboss.skeleton_twins"));
    }

    @Override
    protected boolean isInvulnerableNow() { return attack == Attack.MERGE; }

    // ============================================================ 相方
    private SkeletonTwinEntity partner() {
        if (partnerId == null || !(level() instanceof ServerLevel sl)) return null;
        Entity e = sl.getEntity(partnerId);
        return e instanceof SkeletonTwinEntity t && t.isAlive() ? t : null;
    }

    /** 剣士が出たとき、隣に弓使いを呼ぶ */
    private void spawnPartnerIfNeeded() {
        if (spawnedPartner || !sword) return;
        spawnedPartner = true;
        if (partnerId != null) return;
        SkeletonTwinEntity bow = new SkeletonTwinEntity(ModEntities.SKELETON_TWIN_BOW.get(), level());
        Vec3 at = position().add(forward().yRot(Mth.HALF_PI).scale(3));
        bow.moveTo(at.x, groundY(at.x, getY() + 2, at.z), at.z, getYRot(), 0);
        bow.partnerId = this.getUUID();
        bow.spawnedPartner = true;
        this.partnerId = bow.getUUID();
        level().addFreshEntity(bow);
    }

    // ---- ボスバー：2体の体力の合計。剣士だけが見せる（剣士が倒れたら弓使いが見せる）
    @Override
    protected float bossBarProgress() {
        SkeletonTwinEntity p = partner();
        float hp = getHealth() + (p != null ? p.getHealth() : 0);
        return Mth.clamp(hp / (getMaxHealth() * 2), 0, 1);
    }

    @Override
    protected int bossBarsLeft() { return 2; }

    @Override
    protected void updateBossBar() {
        super.updateBossBar();
        boolean visible = sword || partner() == null;
        if (this.bossEvent.isVisible() != visible) this.bossEvent.setVisible(visible);
    }

    // ---- ギミック：魂の糸
    private int reviveTimer;
    private static final int REVIVE_TIME = 200;

    private void tickSoulThread(ServerLevel sl) {
        SkeletonTwinEntity p = partner();
        if (sword && p != null && attack != Attack.MERGE) {          // 糸は剣士が引く
            Vec3 a = position().add(0, 1.2, 0), b = p.position().add(0, 1.2, 0);
            double len = a.distanceTo(b);
            if (tickCount % 2 == 0) {
                int n = (int) Math.min(40, len * 1.5);
                for (int i = 0; i <= n; i++) {
                    Vec3 q = a.lerp(b, i / (double) n);
                    sl.sendParticles(i % 3 == 0 ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.SOUL, q.x, q.y, q.z, 1, 0, 0, 0, 0);
                }
            }
            if (tickCount % 10 == 0 && len > 1) {
                for (ServerPlayer pl : Gimmicks.fighters(this, 40)) {
                    Vec3 c = pl.position().add(0, 1.0, 0);
                    double f = Mth.clamp(c.subtract(a).dot(b.subtract(a)) / (len * len), 0, 1);
                    if (c.distanceTo(a.lerp(b, f)) < 1.0 && damage(pl, 5.0F, 0.3)) {
                        pl.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.WITHER, 30, 0));
                    }
                }
            }
        }
        if (reviveTimer > 0 && partnerDown && partner() == null && attack != Attack.MERGE) {
            reviveTimer--;
            if (reviveTimer % 4 == 0) sl.sendParticles(ParticleTypes.SOUL, mergeFrom.x, mergeFrom.y + 0.5 + (REVIVE_TIME - reviveTimer) / 100.0, mergeFrom.z, 4, 0.4, 0.3, 0.4, 0.01);
            if (reviveTimer % 20 == 0 && reviveTimer > 0)
                for (ServerPlayer pl : Gimmicks.fighters(this, 48)) pl.displayClientMessage(net.minecraft.network.chat.Component.literal("§b魂の呼び戻し… あと" + reviveTimer / 20 + "秒"), true);
            if (reviveTimer == 0) revivePartner(sl);
        }
    }

    /** 倒れた相方が、半分の体力で起き上がる */
    private void revivePartner(ServerLevel sl) {
        SkeletonTwinEntity t = new SkeletonTwinEntity(sword ? ModEntities.SKELETON_TWIN_BOW.get() : ModEntities.SKELETON_TWIN_SWORD.get(), sl);
        t.moveTo(mergeFrom.x, groundY(mergeFrom.x, mergeFrom.y + 2, mergeFrom.z), mergeFrom.z, getYRot(), 0);
        t.setHealth(t.getMaxHealth() * 0.5F);
        t.partnerId = this.getUUID();
        t.spawnedPartner = true;
        if (getTarget() != null) t.setTarget(getTarget());
        sl.addFreshEntity(t);
        this.partnerId = t.getUUID();
        this.partnerDown = false;
        sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, t.getX(), t.getY() + 1, t.getZ(), 40, 0.4, 1.0, 0.4, 0.05);
        playSound(SoundEvents.SKELETON_HORSE_DEATH, 2.0F, 0.5F);
        Gimmicks.title(this, "§c相方が起き上がった！", "§f2体を、ほぼ同時に倒そう");
    }

    // ============================================================ AI
    @Override
    protected void bossAiStep() {
        if (level() instanceof ServerLevel sl) tickSoulThread(sl);
        spawnPartnerIfNeeded();
        LivingEntity target = this.getTarget();
        if (attack != Attack.NONE) {
            tickAttack(target);
            return;
        }
        if (globalCooldown > 0) globalCooldown--;
        cooldowns.replaceAll((k, v) -> Math.max(0, v - 1));
        SkeletonTwinEntity p = partner();
        if (target == null || !target.isAlive()) {
            if (p != null && p.getTarget() != null) this.setTarget(p.getTarget());
            return;
        }
        this.getLookControl().setLookAt(target, 30.0F, 30.0F);
        double dist = Math.sqrt(distanceToSqr(target));
        if (sword) {
            if (this.tickCount % 8 == 0 || this.getNavigation().isDone()) this.getNavigation().moveTo(target, 1.1);
        } else if (this.tickCount % 10 == 0) {
            // 弓使い：10〜16ブロックを保つ。相方から離れすぎない
            if (p != null && distanceToSqr(p) > 20 * 20) this.getNavigation().moveTo(p, 1.1);
            else if (dist < 8) {
                Vec3 away = position().add(position().subtract(target.position()).multiply(1, 0, 1).normalize().scale(6));
                this.getNavigation().moveTo(away.x, away.y, away.z, 1.2);
            } else if (dist > 16) this.getNavigation().moveTo(target, 1.0);
            else this.getNavigation().stop();
        }
        if (globalCooldown <= 0) {
            Attack next = chooseAttack(target, dist);
            if (next != null) startAttack(next);
        }
    }

    private Attack chooseAttack(LivingEntity target, double dist) {
        List<Attack> pool = new ArrayList<>();
        boolean sight = hasLineOfSight(target);
        SkeletonTwinEntity p = partner();
        if (sword) {
            if (dist < 4) {
                add(pool, Attack.SLASH3, 4);
                add(pool, Attack.GUARD, 1);
                if (p != null && p.attack == Attack.NONE) add(pool, Attack.LAUNCH, 3);
            } else if (dist < 9) {
                add(pool, Attack.THRUST, 3);
                add(pool, Attack.GUARD, 1);
            }
        } else {
            if (dist < 6) add(pool, Attack.BACKSTEP, 4);
            if (sight) add(pool, Attack.SHOOT3, 4);
            add(pool, Attack.RAIN, 2);
            if (sight && p != null && p.attack == Attack.NONE) add(pool, Attack.WARP_ARROW, 2);
        }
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
        this.cooldowns.put(done, done.cooldown);
        this.globalCooldown = sword ? 26 : 30;
        this.comboTarget = null;
    }

    /** 相方からの連携のお願い（手が空いていれば受ける） */
    private void requestCombo(Attack a, LivingEntity target, AbstractArrow arrow) {
        if (this.attack != Attack.NONE || !isAlive()) return;
        this.comboTarget = target;
        this.warpArrow = arrow;
        startAttack(a);
    }

    // ============================================================ attacks
    private void tickAttack(LivingEntity target) {
        int t = ++this.attackTick;
        ServerLevel sl = (ServerLevel) level();
        switch (attack) {
            case SLASH3 -> {                        // 三連斬り
                if (t < 6) face(target, 30);
                if (t == 8 || t == 16 || t == 26) {
                    hitArc(4.0, 70, t == 26 ? 14 : 10, t == 26 ? 1.5 : 0.6);
                    playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.5F, t == 26 ? 0.7F : 1.0F);
                    if (target != null) face(target, 40);
                    this.setDeltaMovement(forward().scale(0.35));
                }
            }
            case THRUST -> {                        // 踏み込み突き
                if (t < 10) face(target, 25);
                if (t == 10) {
                    this.setDeltaMovement(forward().scale(1.4).add(0, 0.1, 0));
                    this.hasImpulse = true;
                    playSound(SoundEvents.PLAYER_ATTACK_STRONG, 1.5F, 0.8F);
                }
                if (t >= 10 && t <= 16) {
                    for (LivingEntity e : inArc(3.0, 35)) {
                        if (hitThisAttack.add(e.getUUID())) damage(e, 13, 1.2);
                    }
                }
            }
            case GUARD -> {                         // 丸盾で正面の攻撃を防ぐ（後ろに回れば当たる）
                if (target != null) face(target, 15);
            }
            case LAUNCH -> {                        // 連携：打ち上げ → 弓使いが空中を射抜く
                if (t < 8) face(target, 30);
                if (t == 12) {
                    playSound(SoundEvents.PLAYER_ATTACK_KNOCKBACK, 1.5F, 0.8F);
                    for (LivingEntity e : inArc(4.0, 60)) {
                        if (damage(e, 8, 0)) {
                            launch(e, 1.1);
                            SkeletonTwinEntity p = partner();
                            if (p != null) p.requestCombo(Attack.AIR_SHOT, e, null);
                        }
                    }
                }
            }
            case WARP_SLAM -> {                     // 連携：弓使いの矢が刺さった所へ飛んでたたきつける
                AbstractArrow a = warpArrow;
                boolean landed = a == null || a.isRemoved() || a.getDeltaMovement().lengthSqr() < 0.01 || t >= 30;
                if (t < 34 && landed) {
                    Vec3 at = a != null ? a.position() : (comboTarget != null ? comboTarget.position() : position());
                    sl.sendParticles(ParticleTypes.SOUL, getX(), getY() + 1, getZ(), 20, 0.4, 0.8, 0.4, 0.02);
                    this.teleportTo(at.x, groundY(at.x, at.y + 2, at.z), at.z);
                    sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, at.x, at.y + 0.2, at.z, 40, 1.5, 0.2, 1.5, 0.05);
                    hitRadius(position(), 3.5, 15, 1.4);
                    playSound(SoundEvents.ENDERMAN_TELEPORT, 1.5F, 0.7F);
                    playSound(SoundEvents.GENERIC_EXPLODE.value(), 1.0F, 1.6F);
                    shake(8);
                    if (a != null) a.discard();
                    warpArrow = null;
                    attackTick = 34;
                }
            }
            case SHOOT3 -> {                        // すばやい三連射
                if (target != null) face(target, 30);
                if (target != null && (t == 10 || t == 15 || t == 20)) shootAt(target.getEyePosition(), 2.2F, 9, 1.0F);
            }
            case RAIN -> {                          // 矢の雨：空へ射って、予告の円に降らせる
                if (t == 8) {
                    rainAt = target != null ? target.position() : position();
                    for (int i = 0; i < 3; i++) shootDir(new Vec3(0, 1, 0), 2.0F, 0, 4.0F);
                    playSound(SoundEvents.ARROW_SHOOT, 1.5F, 0.6F);
                }
                if (t >= 8 && t < 22) {
                    for (int k = 0; k < 16; k++) {
                        double a = k * Mth.TWO_PI / 16;
                        sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, rainAt.x + Math.cos(a) * 4, rainAt.y + 0.1, rainAt.z + Math.sin(a) * 4, 1, 0, 0, 0, 0);
                    }
                }
                if (t >= 22 && t <= 40 && t % 2 == 0) {
                    for (int i = 0; i < 3; i++) {
                        double a = random.nextDouble() * Mth.TWO_PI, r = Math.sqrt(random.nextDouble()) * 4;
                        Arrow arrow = makeArrow(7);
                        arrow.setPos(rainAt.x + Math.cos(a) * r, rainAt.y + 14, rainAt.z + Math.sin(a) * r);
                        arrow.setDeltaMovement(0, -1.6, 0);
                        level().addFreshEntity(arrow);
                    }
                }
            }
            case BACKSTEP -> {                      // 後ろへ跳んで距離を取り、着地前に1本
                if (t == 2) {
                    Vec3 away = target != null ? position().subtract(target.position()).multiply(1, 0, 1).normalize() : forward().scale(-1);
                    this.setDeltaMovement(away.x * 1.1, 0.45, away.z * 1.1);
                    this.hasImpulse = true;
                    playSound(SoundEvents.SKELETON_STEP, 1.5F, 0.8F);
                }
                if (t == 10 && target != null) {
                    face(target, 180);
                    shootAt(target.getEyePosition(), 2.2F, 9, 1.0F);
                }
            }
            case WARP_ARROW -> {                    // 連携：光る矢を放つ → 剣士がそこへ飛んでくる
                if (target != null) face(target, 25);
                if (t == 14 && target != null) {
                    Arrow arrow = makeArrow(6);
                    Vec3 from = getEyePosition();
                    Vec3 d = target.position().subtract(from);
                    arrow.setPos(from.x, from.y - 0.2, from.z);
                    arrow.shoot(d.x, d.y + d.horizontalDistance() * 0.15, d.z, 1.8F, 0);
                    arrow.setGlowingTag(true);
                    level().addFreshEntity(arrow);
                    playSound(SoundEvents.ARROW_SHOOT, 1.5F, 1.4F);
                    SkeletonTwinEntity p = partner();
                    if (p != null) p.requestCombo(Attack.WARP_SLAM, target, arrow);
                }
            }
            case AIR_SHOT -> {                      // 連携：打ち上がった相手を空中で射抜く
                LivingEntity c = comboTarget;
                if (c != null) face(c, 40);
                if (c != null && c.isAlive() && (t == 8 || t == 12 || t == 16)) shootAt(c.position().add(0, c.getBbHeight() * 0.5, 0), 3.0F, 8, 0.3F);
            }
            case MERGE -> {                         // 倒れた方の魂を吸い込んで合体
                Vec3 me = position().add(0, 1.4, 0);
                if (t < 48) {
                    for (int i = 0; i < 4; i++) {
                        double f = ((t * 4 + i) % 40) / 40.0;
                        Vec3 at = mergeFrom.add(0, 1, 0).lerp(me, f);
                        sl.sendParticles(ParticleTypes.SOUL, at.x, at.y + Math.sin(f * Math.PI) * 2, at.z, 1, 0.1, 0.1, 0.1, 0);
                        sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, at.x, at.y + Math.sin(f * Math.PI) * 2, at.z, 1, 0.1, 0.1, 0.1, 0);
                    }
                    if (t % 10 == 0) playSound(SoundEvents.SOUL_ESCAPE.value(), 2.0F, 0.6F);
                }
                if (t == 50) becomeKnight();
            }
            case NONE -> {}
        }
        if (attack != Attack.NONE && attackTick >= attack.length) endAttack();
    }

    private Arrow makeArrow(float damage) {
        Arrow arrow = new Arrow(level(), this, new ItemStack(Items.ARROW), null);
        arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
        arrow.setBaseDamage(damage / 2.0);
        return arrow;
    }

    private void shootAt(Vec3 at, float speed, float damage, float spread) {
        Vec3 from = getEyePosition();
        Vec3 d = at.subtract(from);
        Arrow arrow = makeArrow(damage);
        arrow.setPos(from.x, from.y - 0.2, from.z);
        arrow.shoot(d.x, d.y + d.horizontalDistance() * 0.12, d.z, speed, spread);
        level().addFreshEntity(arrow);
        playSound(SoundEvents.SKELETON_SHOOT, 1.2F, 0.9F + random.nextFloat() * 0.2F);
    }

    private void shootDir(Vec3 dir, float speed, float damage, float spread) {
        Vec3 from = getEyePosition();
        Arrow arrow = makeArrow(damage);
        arrow.setPos(from.x, from.y, from.z);
        arrow.shoot(dir.x, dir.y, dir.z, speed, spread);
        level().addFreshEntity(arrow);
    }

    // ============================================================ 盾
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (attack == Attack.GUARD && source.getEntity() != null && !source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_SHIELD)) {
            Vec3 to = source.getEntity().position().subtract(position()).multiply(1, 0, 1);
            if (to.lengthSqr() > 1e-4 && to.normalize().dot(forward()) > 0.3) {
                playSound(SoundEvents.SHIELD_BLOCK, 1.5F, 0.8F);
                amount *= 0.15F;
            }
        }
        return super.hurt(source, amount);
    }

    // ============================================================ 合体
    @Override
    public void die(DamageSource source) {
        // 2体とも倒れたら合体：最後の1体は倒れる代わりに、相方の魂を呼んで骨騎士になる
        if (!level().isClientSide && partnerDown && partner() == null && attack != Attack.MERGE
                && !source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            this.setHealth(1.0F);
            beginMerge(mergeFrom);
            return;
        }
        super.die(source);
        this.attack = Attack.NONE;
        if (!level().isClientSide) {
            playSound(SoundEvents.SKELETON_DEATH, 2.0F, 0.6F);
            SkeletonTwinEntity p = partner();
            if (p != null) p.onPartnerDown(this.position());
        }
    }

    /** 相方が倒れた：その場所を覚えておく（合体はまだ。自分も倒れたときに合体する） */
    private void onPartnerDown(Vec3 at) {
        this.partnerDown = true;
        this.mergeFrom = at;
        this.reviveTimer = REVIVE_TIME;
        Gimmicks.title(this, "§b魂の呼び戻し", "§f10秒以内にもう1体も倒さないと、起き上がる！");
        playSound(SoundEvents.SOUL_ESCAPE.value(), 2.0F, 0.6F);
        if (level() instanceof ServerLevel sl)
            sl.sendParticles(ParticleTypes.SOUL, at.x, at.y + 1, at.z, 20, 0.5, 0.8, 0.5, 0.02);
    }

    private void beginMerge(Vec3 from) {
        this.mergeFrom = from;
        this.attack = Attack.NONE;
        startAttack(Attack.MERGE);
        playSound(SoundEvents.WITHER_SPAWN, 1.0F, 1.6F);
    }

    private void becomeKnight() {
        if (!(level() instanceof ServerLevel sl)) return;
        SkeletonKnightEntity k = new SkeletonKnightEntity(ModEntities.SKELETON_KNIGHT.get(), sl);
        k.moveTo(getX(), getY(), getZ(), getYRot(), 0);
        k.setLean(sword);
        if (getTarget() != null) k.setTarget(getTarget());
        if (hasCustomName()) k.setCustomName(getCustomName());
        sl.addFreshEntity(k);
        sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, getX(), getY() + 1.5, getZ(), 120, 1.2, 1.5, 1.2, 0.08);
        sl.sendParticles(ParticleTypes.SOUL, getX(), getY() + 1.5, getZ(), 60, 1.2, 1.5, 1.2, 0.05);
        playSound(SoundEvents.WITHER_SKELETON_AMBIENT, 2.0F, 0.5F);
        shake(15);
        this.bossEvent.removeAllPlayers();
        this.discard();
    }

    // ============================================================ client / save
    @Override
    protected void clientTick() {
        if (random.nextInt(4) == 0) {
            level().addParticle(ParticleTypes.SOUL_FIRE_FLAME, getX() + (random.nextDouble() - 0.5) * 0.8, getY() + 2.6 + random.nextDouble() * 0.3,
                    getZ() + (random.nextDouble() - 0.5) * 0.8, 0, 0.01, 0);
        }
    }

    @Override
    protected void deathParticles() {
        level().addParticle(ParticleTypes.SOUL, getX() + (random.nextDouble() - 0.5), getY() + random.nextDouble() * 2.5, getZ() + (random.nextDouble() - 0.5), 0, 0.05, 0);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (partnerId != null) tag.putUUID("Partner", partnerId);
        tag.putBoolean("PartnerDown", partnerDown);
        tag.putDouble("MergeX", mergeFrom.x); tag.putDouble("MergeY", mergeFrom.y); tag.putDouble("MergeZ", mergeFrom.z);
        tag.putBoolean("SpawnedPartner", spawnedPartner);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID("Partner")) partnerId = tag.getUUID("Partner");
        partnerDown = tag.getBoolean("PartnerDown");
        if (tag.contains("MergeX")) mergeFrom = new Vec3(tag.getDouble("MergeX"), tag.getDouble("MergeY"), tag.getDouble("MergeZ"));
        spawnedPartner = tag.getBoolean("SpawnedPartner");
        this.bossEvent.setName(Component.translatable("entity.jsnboss.skeleton_twins"));
    }

    @Override
    protected SoundEvent getAmbientSound() { return SoundEvents.SKELETON_AMBIENT; }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.SKELETON_HURT; }

    @Override
    protected SoundEvent getDeathSound() { return null; }

    @Override
    public float getVoicePitch() { return sword ? 0.6F : 0.8F; }

    // ============================================================ GeckoLib
    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        RawAnimation idle = RawAnimation.begin().thenLoop(A + "idle");
        RawAnimation walk = RawAnimation.begin().thenLoop(A + "walk");
        RawAnimation guard = RawAnimation.begin().thenLoop(A + "guard");
        RawAnimation death = RawAnimation.begin().thenPlayAndHold(A + "death");
        AnimationController<SkeletonTwinEntity> main = new AnimationController<>(this, "main", 3, state -> {
            if (this.isDeadOrDying()) return state.setAndContinue(death);
            if (!state.isMoving()) return state.setAndContinue(idle);
            return state.setAndContinue(walk);
        });
        for (Attack a : Attack.values()) {
            if (a.anim != null) main.triggerableAnim(a.name(), RawAnimation.begin().thenPlay(A + a.anim));
        }
        main.triggerableAnim("death", death);
        controllers.add(main);
    }
}
