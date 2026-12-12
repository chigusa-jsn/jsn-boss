package com.chigusa.jsnboss.entity;

import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Bogged;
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
import java.util.List;
import java.util.Map;

/**
 * ユグドラシル（高精細モデル）。一歩も動かない巨大な世界樹。とても硬く、遠くまで攻撃が届く。
 * 周りに浮かぶ黄金の実（GoldenFruitEntity）が毎秒 HP を回復するので、まず実を壊すのが攻略のコツ。
 * 第2形態（HP4500以下）「怒れる世界樹」：葉が紅葉し、光が赤橙に。実が2つ生え直し、大地の脈動を使う。
 * 第3形態「神樹」：第2形態で倒されると一度だけ復活する（最大HP4500で満タン）。白金と桃色の花が咲き乱れ、
 * 光の花びらの嵐・天の光柱・浄化の波・開花（実が生え直す）を使う。/kill では復活しない。
 * ギミック（世界樹）枯れの根：まわりに枯れの根が4本生え、そこから枯れが広がる（入ると衰弱）。根があるあいだ
 *   世界樹は回復する。4本とも壊すと世界樹が苦しんでよろける。30秒放っておくと根を吸いこんで大きく回復する。
 * ギミック（怒れる世界樹）種まき：みんなの近くに種をまく。15秒で芽が育ち、森の番兵になって世界樹も回復する。
 *   芽を全部つむと世界樹がよろける。
 * ギミック（神樹）白い花の結界：結界で無敵になり、まわりに白い花が4つ咲く。花は1つ摘んでから8秒以内に
 *   4つとも摘まないと咲き直す。全部摘むと結界が割れてよろける。40秒たつと浄化の大波。
 */
public class YggdrasilEntity extends AbstractBoss implements com.chigusa.jsnboss.dungeon.GimmickPart.Host {
    public static final String GUARD_TAG = "jsnboss_ygg_guard";
    private static final int MAX_GUARDS = 4;

    private static final String A = "animation.yggdrasil.";
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop(A + "idle");
    private static final RawAnimation DEATH = RawAnimation.begin().thenPlayAndHold(A + "death");
    private static final Vector3f GREEN = new Vector3f(0.48F, 1.0F, 0.8F);
    private static final Vector3f EMBER = new Vector3f(1.0F, 0.5F, 0.15F);

    /** length = アニメーションの長さ(tick)、cooldown = 同じ技を再び使えるまで(tick) */
    public enum Attack {
        NONE(0, 0, null),
        SLAM(40, 60, "slam"),
        ROOT_SPIKES(36, 80, "root_spikes"),
        ROOT_SWEEP(36, 120, "root_sweep"),
        POLLEN(36, 160, "pollen"),
        SEEDS(32, 100, "seeds"),
        SUMMON(36, 400, "summon"),
        PULSE(44, 240, "pulse"),
        PHASE_CHANGE(60, 0, "phase_change"),
        REBIRTH(100, 0, "rebirth"),
        PETAL_STORM(44, 120, "petal_storm"),
        LIGHT_PILLARS(40, 140, "invoke"),
        PURIFY(44, 180, "pulse"),
        BLOOM(36, 600, "summon"),
        GRAND_MAGIC(GrandMagic.LENGTH, 0, "invoke");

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
    /** 生やす黄金の実の数（出現時 4、第2形態で +2）。読み込み直したときにも使う */
    private int fruitsToSpawn = 4;
    /** 第3形態に生まれ変わったか（一度だけ） */
    private boolean reborn;

    // ============================================================ size（形態ごとに大きくなる）
    public static final float SIZE_P1 = 1.7F, SIZE_P2 = 2.2F, SIZE_P3 = 2.8F;
    private static final float GROW_PER_TICK = 0.02F;
    private static final EntityDataAccessor<Float> SIZE =
            SynchedEntityData.defineId(YggdrasilEntity.class, EntityDataSerializers.FLOAT);

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SIZE, SIZE_P1);
    }

    /** 見た目の倍率（第1形態 1.7 → 第2形態 2.2 → 第3形態 2.8） */
    public float getSizeScale() {
        return this.entityData == null ? SIZE_P1 : this.entityData.get(SIZE);
    }

    /** 第1形態を 1 としたときの大きさ。技の届く範囲などに掛ける */
    public float sk() {
        return getSizeScale() / SIZE_P1;
    }

    private float targetSize() {
        if (isPhase3() || attack == Attack.REBIRTH) return SIZE_P3;
        if (isPhase2() || attack == Attack.PHASE_CHANGE) return SIZE_P2;
        return SIZE_P1;
    }

    private void setSizeScale(float v) {
        this.entityData.set(SIZE, v);
        this.refreshDimensions();
    }

    /** 変身中に少しずつ育つ */
    private void growTowardTarget() {
        float cur = getSizeScale(), tgt = targetSize();
        if (cur == tgt) return;
        setSizeScale(cur < tgt ? Math.min(tgt, cur + GROW_PER_TICK) : Math.max(tgt, cur - GROW_PER_TICK));
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (SIZE.equals(key)) this.refreshDimensions();
    }

    @Override
    public EntityDimensions getDefaultDimensions(Pose pose) {
        return super.getDefaultDimensions(pose).scale(sk());
    }
    private static final Vector3f GOLD = new Vector3f(1.0F, 0.9F, 0.55F);
    private static final Vector3f PINK = new Vector3f(1.0F, 0.78F, 0.9F);

    public YggdrasilEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, BossEvent.BossBarColor.GREEN, BossEvent.BossBarColor.RED);
        this.xpReward = 400;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 9000.0)
                .add(Attributes.ARMOR, 16.0)
                .add(Attributes.ARMOR_TOUGHNESS, 6.0)
                .add(Attributes.ATTACK_DAMAGE, 20.0)
                .add(Attributes.MOVEMENT_SPEED, 0.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.FOLLOW_RANGE, 40.0);
    }

    @Override
    protected void registerGoals() {
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, false));
    }

    @Override
    protected boolean isInvulnerableNow() {
        return attack == Attack.PHASE_CHANGE || attack == Attack.REBIRTH || barrierUp;
    }

    public boolean isPhase3() { return getPhase() >= 3; }

    @Override
    protected double bossBarRange() { return 96.0; }

    @Override
    protected void onPhaseChanged(int phase) {
        if (phase >= 3) this.bossEvent.setColor(BossEvent.BossBarColor.YELLOW);
    }

    /** 自分の番兵や黄金の実には攻撃を当てない */
    @Override
    protected boolean canHit(LivingEntity e) {
        return super.canHit(e) && !e.getTags().contains(GUARD_TAG) && !(e instanceof GoldenFruitEntity);
    }

    /** 木なので毒や衰弱などの悪い効果は効かない */
    @Override
    public boolean canBeAffected(MobEffectInstance effect) {
        return effect.getEffect().value().getCategory() != MobEffectCategory.HARMFUL && super.canBeAffected(effect);
    }

    @Override
    public boolean isPushable() { return false; }

    @Override
    protected void doPush(Entity entity) {}

    @Override
    public void push(double x, double y, double z) {}

    // ============================================================ AI

    // ============================================================ ギミック
    private final List<UUID> gParts = new ArrayList<>();
    private final List<Vec3> flowerSpots = new ArrayList<>();
    private int gTimer, gCd = 300, gKind, flowerWindow;
    private boolean barrierUp;
    private static final int ROOT_TIME = 600, SEED_TIME = 300, FLOWER_TIME = 800;
    private static final org.joml.Vector3f ROT = new org.joml.Vector3f(0.45F, 0.2F, 0.55F);
    private static final org.joml.Vector3f WHITE = new org.joml.Vector3f(1.0F, 1.0F, 0.95F);

    @Override
    public void partBroken(com.chigusa.jsnboss.dungeon.GimmickPart part, DamageSource source) {
        gParts.remove(part.getUUID());
        if (!(level() instanceof ServerLevel sl) || gTimer <= 0) return;
        if (gKind == 3) {
            playSound(SoundEvents.AZALEA_LEAVES_BREAK, 2.0F, 1.4F);
            if (flowerWindow <= 0) flowerWindow = 160;           // 1つ目を摘んだ：ここから8秒
        }
        if (gParts.isEmpty()) {
            String t = gKind == 1 ? "§a枯れの根をぜんぶ壊した！" : gKind == 2 ? "§a芽をぜんぶつんだ！" : "§a白い花の結界が割れた！";
            endGimmick(sl);
            stagger(gKind == 3 ? 160 : 140);
            playSound(SoundEvents.GLASS_BREAK, 3.0F, 0.5F);
            Gimmicks.title(this, t, "§f世界樹がよろけている。今がチャンス");
        }
    }

    private boolean tickGimmick(ServerLevel sl) {
        if (attack == Attack.PHASE_CHANGE || attack == Attack.REBIRTH) return false;
        int kindNow = isPhase3() ? 3 : isPhase2() ? 2 : 1;
        if (gTimer > 0 && gKind != kindNow) endGimmick(sl);
        if (gTimer > 0) {
            gTimer--;
            List<Entity> ps = Gimmicks.alive(sl, new ArrayList<>(gParts));
            switch (gKind) {
                case 1 -> {                                         // 枯れの根
                    int t = ROOT_TIME - gTimer;
                    double r = Math.min(5.0, 1.5 + t / 80.0);
                    for (Entity e : ps) {
                        if (tickCount % 4 == 0) Gimmicks.ring(sl, e.position().add(0, 0.1, 0), r, new DustParticleOptions(ROT, 1.4F), 16);
                        if (tickCount % 10 == 0) Gimmicks.line(sl, e.position().add(0, 1, 0), position().add(0, 3, 0), new DustParticleOptions(ROT, 1.0F), 2.0);
                        if (tickCount % 20 == 0) for (ServerPlayer p : Gimmicks.fighters(e, r + 1))
                            if (Gimmicks.inside(p, e.position(), r)) p.addEffect(new MobEffectInstance(MobEffects.WITHER, 50, 1));
                    }
                    if (tickCount % 20 == 0) heal(12.0F * ps.size());
                    if (gTimer % 20 == 0) Gimmicks.bar(this, 64, "§5枯れの根 のこり " + ps.size() + "   あと" + gTimer / 20 + "秒");
                    if (gTimer == 0) {
                        heal(300.0F * ps.size() / 4.0F + 100.0F);
                        for (ServerPlayer p : Gimmicks.fighters(this, 24)) if (damage(p, 10.0F, 0.5)) p.addEffect(new MobEffectInstance(MobEffects.WITHER, 100, 1));
                        Gimmicks.title(this, "§c根を吸いこんだ…", "§f世界樹の体力が戻った");
                        endGimmick(sl);
                    }
                }
                case 2 -> {                                         // 種まき
                    if (tickCount % 6 == 0) for (Entity e : ps)
                        sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, e.getX(), e.getY() + 0.6, e.getZ(), 2, 0.3, 0.3, 0.3, 0);
                    if (gTimer % 20 == 0) Gimmicks.bar(this, 64, "§a芽 のこり " + ps.size() + "   育つまで あと" + gTimer / 20 + "秒");
                    if (gTimer == 0) {
                        for (Entity e : ps) {
                            net.minecraft.world.entity.monster.Bogged b = EntityType.BOGGED.create(sl);
                            if (b != null) {
                                b.moveTo(e.getX(), e.getY(), e.getZ(), random.nextFloat() * 360F, 0);
                                b.finalizeSpawn(sl, sl.getCurrentDifficultyAt(b.blockPosition()), MobSpawnType.MOB_SUMMONED, null);
                                b.addTag(GUARD_TAG);
                                if (getTarget() != null) b.setTarget(getTarget());
                                sl.addFreshEntity(b);
                            }
                            heal(100.0F);
                            sl.sendParticles(ParticleTypes.COMPOSTER, e.getX(), e.getY() + 0.5, e.getZ(), 20, 0.4, 0.6, 0.4, 0);
                        }
                        if (!ps.isEmpty()) Gimmicks.title(this, "§c芽が育ってしまった…", "§f森の番兵が現れ、世界樹の体力が戻った");
                        endGimmick(sl);
                    }
                }
                default -> {                                        // 白い花の結界
                    if (tickCount % 3 == 0) {
                        double R = 5.0 * sk();
                        for (int k = 0; k < 6; k++) {
                            double a = random.nextDouble() * Math.PI * 2, b = random.nextDouble() * Math.PI / 2;
                            sl.sendParticles(ParticleTypes.END_ROD, getX() + Math.cos(a) * Math.cos(b) * R, getY() + Math.sin(b) * R * 1.4,
                                    getZ() + Math.sin(a) * Math.cos(b) * R, 1, 0, 0, 0, 0);
                        }
                        for (Entity e : ps) sl.sendParticles(new DustParticleOptions(WHITE, 1.2F), e.getX(), e.getY() + 1.0, e.getZ(), 2, 0.3, 0.2, 0.3, 0);
                    }
                    if (flowerWindow > 0 && --flowerWindow == 0 && !ps.isEmpty()) {     // 間に合わなかった：咲き直す
                        for (Vec3 at : flowerSpots) {
                            boolean taken = false;
                            for (Entity e : ps) if (e.position().distanceToSqr(at) < 1) taken = true;
                            if (taken) continue;
                            var f = Gimmicks.part(this, com.chigusa.jsnboss.registry.ModDungeon.WHITE_FLOWER.get(), at.x, at.y, at.z, 0);
                            if (f != null) gParts.add(f.getUUID());
                        }
                        playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 2.0F, 1.2F);
                        Gimmicks.bar(this, 64, "§f花が咲き直した… 8秒以内に4つとも摘もう");
                    } else if (gTimer % 20 == 0) {
                        Gimmicks.bar(this, 64, "§f白い花 のこり " + ps.size() + (flowerWindow > 0 ? "  §e咲き直すまで " + (flowerWindow / 20 + 1) + "秒" : "") + "   §7あと" + gTimer / 20 + "秒");
                    }
                    if (gTimer == 0) {
                        playSound(SoundEvents.BEACON_POWER_SELECT, 3.0F, 0.5F);
                        sl.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 2, getZ(), 300, 12, 1, 12, 0.3);
                        for (ServerPlayer p : Gimmicks.fighters(this, 28)) damage(p, 16.0F, 1.5);
                        heal(300.0F);
                        Gimmicks.title(this, "§c浄化の大波！", "§f神樹の体力が戻った");
                        endGimmick(sl);
                    }
                }
            }
        } else if (attack == Attack.NONE && getHealth() <= getMaxHealth() * (kindNow == 1 ? 0.95F : 0.9F) && --gCd <= 0) {
            startGimmick(sl, kindNow);
        }
        return false;
    }

    private void startGimmick(ServerLevel sl, int kind) {
        gKind = kind;
        gParts.clear();
        flowerSpots.clear();
        flowerWindow = 0;
        double a0 = random.nextDouble() * Math.PI * 2;
        if (kind == 1) {
            for (int i = 0; i < 4; i++) {
                double a = a0 + i * Math.PI / 2, r = 6.0 * sk() + 4;
                var p = Gimmicks.part(this, com.chigusa.jsnboss.registry.ModDungeon.WITHERED_ROOT.get(), getX() + Math.cos(a) * r, getY(), getZ() + Math.sin(a) * r, 0);
                if (p != null) gParts.add(p.getUUID());
            }
            gTimer = ROOT_TIME;
            playSound(SoundEvents.WITHER_AMBIENT, 2.0F, 0.5F);
            Gimmicks.title(this, "§5枯れの根", "§f枯れが広がる前に、根を4本とも壊せ！");
        } else if (kind == 2) {
            List<ServerPlayer> fs = Gimmicks.fighters(this, 48);
            for (int i = 0; i < 5; i++) {
                Vec3 c = fs.isEmpty() ? position() : fs.get(i % fs.size()).position();
                double a = random.nextDouble() * Math.PI * 2, r = 3 + random.nextDouble() * 5;
                double x = c.x + Math.cos(a) * r, z = c.z + Math.sin(a) * r;
                Gimmicks.line(sl, position().add(0, getBbHeight() * 0.7, 0), new Vec3(x, c.y + 1, z), ParticleTypes.COMPOSTER, 1.5);
                var p = Gimmicks.part(this, com.chigusa.jsnboss.registry.ModDungeon.SPROUT.get(), x, c.y, z, 0);
                if (p != null) gParts.add(p.getUUID());
            }
            gTimer = SEED_TIME;
            playSound(SoundEvents.AZALEA_LEAVES_PLACE, 3.0F, 0.6F);
            Gimmicks.title(this, "§a種まき", "§f15秒で芽が育つ！ 芽をぜんぶつめ！");
        } else {
            for (int i = 0; i < 4; i++) {
                double a = a0 + i * Math.PI / 2, r = 6.0 * sk() + 6;
                double x = getX() + Math.cos(a) * r, z = getZ() + Math.sin(a) * r;
                var p = Gimmicks.part(this, com.chigusa.jsnboss.registry.ModDungeon.WHITE_FLOWER.get(), x, getY(), z, 0);
                if (p != null) { gParts.add(p.getUUID()); flowerSpots.add(p.position()); }
            }
            barrierUp = true;
            gTimer = FLOWER_TIME;
            playSound(SoundEvents.BEACON_ACTIVATE, 3.0F, 0.8F);
            Gimmicks.title(this, "§f白い花の結界", "§f神樹は無敵！ 8秒以内に白い花を4つとも摘め！");
        }
        if (gParts.isEmpty()) endGimmick(sl);
    }

    private void endGimmick(ServerLevel sl) {
        for (Entity e : Gimmicks.alive(sl, gParts)) e.discard();
        gParts.clear();
        flowerSpots.clear();
        flowerWindow = 0;
        barrierUp = false;
        gTimer = 0;
        gCd = 1000;
    }

    @Override
    protected void onStagger() {
        attack = Attack.NONE;
    }

    @Override
    protected void bossAiStep() {
        this.setDeltaMovement(0, this.getDeltaMovement().y, 0);    // 一歩も動かない
        if (level() instanceof ServerLevel gsl) grandMagic.tickStrikes(gsl, this, 14.0F, magicStyle());
        if (attack != Attack.GRAND_MAGIC && attack != Attack.REBIRTH && attack != Attack.PHASE_CHANGE) grandTimer++;
        growTowardTarget();
        if (fruitsToSpawn > 0) {
            for (int i = 0; i < fruitsToSpawn; i++) GoldenFruitEntity.spawn(this, Math.PI * 2 * i / fruitsToSpawn + random.nextDouble() * 0.3);
            fruitsToSpawn = 0;
        }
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
        face(target, 2);                                           // ゆっくり向きを変える
        if (grandTimer >= GRAND_EVERY) {                           // 大魔法：約45秒ごと
            grandTimer = 0;
            startAttack(Attack.GRAND_MAGIC);
            return;
        }
        if (globalCooldown <= 0) {
            Attack next = chooseAttack(target);
            if (next != null) startAttack(next);
        }
    }

    private Attack chooseAttack(LivingEntity target) {
        double dist = Math.sqrt(this.distanceToSqr(target.getX(), this.getY(), target.getZ())) - this.getBbWidth() / 2.0;
        List<Attack> pool = new ArrayList<>();
        if (isPhase3()) {
            int fruits = level().getEntitiesOfClass(GoldenFruitEntity.class, this.getBoundingBox().inflate(14 * sk())).size();
            if (fruits < 2) add(pool, Attack.BLOOM, 2);
            add(pool, Attack.PETAL_STORM, 3);
            add(pool, Attack.LIGHT_PILLARS, 3);
            add(pool, Attack.ROOT_SPIKES, 2);
            if (dist < 10) {
                add(pool, Attack.SLAM, 3);
                add(pool, Attack.PURIFY, 3);
            }
            return pool.isEmpty() ? null : pool.get(this.random.nextInt(pool.size()));
        }
        if (isPhase2()) {
            if (countGuards() < MAX_GUARDS - 1) add(pool, Attack.SUMMON, 1);   // 森の番兵は第2形態だけ
            add(pool, Attack.PULSE, 2);
        }
        if (dist < 9) {
            add(pool, Attack.SLAM, 4);
            add(pool, Attack.ROOT_SWEEP, 3);
            add(pool, Attack.POLLEN, 2);
        } else {
            add(pool, Attack.ROOT_SPIKES, 4);
            add(pool, Attack.SEEDS, 3);
            add(pool, Attack.POLLEN, 2);
            if (dist < 12) add(pool, Attack.ROOT_SWEEP, 1);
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
        this.triggerAnim("main", a.name());
        if (a == Attack.GRAND_MAGIC && level() instanceof ServerLevel gsl) {
            grandMagic.begin(gsl, position(), magicStyle());
            playSound(SoundEvents.EVOKER_PREPARE_SUMMON, 3.0F, 0.5F);
        }
    }

    // ---- 大魔法（全形態）
    private static final int GRAND_EVERY = 900;
    private final GrandMagic grandMagic = new GrandMagic();
    private int grandTimer = 300;

    private GrandMagic.Style magicStyle() {
        return isPhase3() ? GrandMagic.DIVINE : isPhase2() ? GrandMagic.AUTUMN : GrandMagic.NATURE;
    }

    private void endAttack() {
        Attack done = this.attack;
        this.attack = Attack.NONE;
        this.lastAttack = done;
        this.cooldowns.put(done, done.cooldown);
        this.globalCooldown = done == Attack.PHASE_CHANGE || done == Attack.REBIRTH ? 10 : (isPhase3() ? 20 : isPhase2() ? 24 : 40);
    }

    private List<Player> players(double r) {
        return level().getEntitiesOfClass(Player.class, this.getBoundingBox().inflate(r, 12, r),
                p -> p.isAlive() && !p.isSpectator() && !p.isCreative());
    }

    private List<LivingEntity> victims(LivingEntity target, double r) {
        List<LivingEntity> v = new ArrayList<>(players(r));
        if (v.isEmpty() && target != null) v.add(target);
        return v;
    }

    // ============================================================ attacks
    private void tickAttack(LivingEntity target) {
        int t = ++this.attackTick;
        switch (attack) {
            case GRAND_MAGIC -> {                   // 大魔法  20秒。市松模様のマスへ、落ちる魔法と噴き出す魔法が代わるがわる
                if (level() instanceof ServerLevel gsl) {
                    grandMagic.tick(gsl, this, t, magicStyle(), 3.0 * sk());
                    if (t % 6 == 0) gsl.sendParticles(new DustParticleOptions(GOLD, 2.0F), getX(), getY() + 8 * sk(), getZ(), 8, 2.5, 1.5, 2.5, 0);
                }
            }
            case SLAM -> {                          // 枝の叩きつけ  0.9 秒に前方を叩く
                if (t < 12) face(target, 6);
                if (t == 18) {
                    for (LivingEntity e : inArc(13.0 * sk(), 60)) {
                        if (damage(e, dmg(20, 24), 1.5)) launch(e, 0.6);
                    }
                    shake(12);
                    playSound(SoundEvents.GENERIC_EXPLODE.value(), 1.5F, 0.6F);
                    playSound(SoundEvents.WOOD_BREAK, 3.0F, 0.4F);
                    if (level() instanceof ServerLevel sl) {
                        Vec3 c = this.position().add(forward().scale(9 * sk()));
                        sl.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, c.x, getY() + 0.3, c.z, 12, 2, 0.1, 2, 0.02);
                        sl.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK,
                                net.minecraft.world.level.block.Blocks.DIRT.defaultBlockState()), c.x, getY() + 0.3, c.z, 50, 2.5, 0.2, 2.5, 0.2);
                    }
                }
            }
            case ROOT_SPIKES -> {                   // 根の突き上げ  0.8 秒に爪を地面へ刺すと、足元から根が出る
                if (t == 16) {
                    for (LivingEntity v : victims(target, 32)) {
                        Vec3 p = v.position().add(v.getDeltaMovement().scale(6));
                        RockPillarEntity.spawnRoot(this, p.x, p.z, 16, dmg(16, 20));
                        if (isPhase2()) {
                            for (int i = 0; i < 2; i++) {
                                double a = random.nextDouble() * Math.PI * 2, r = 1.8 + random.nextDouble() * 1.5;
                                RockPillarEntity.spawnRoot(this, p.x + Math.cos(a) * r, p.z + Math.sin(a) * r, 20 + i * 4, 20.0F);
                            }
                        }
                    }
                    playSound(SoundEvents.ROOTED_DIRT_BREAK, 3.0F, 0.5F);
                }
            }
            case ROOT_SWEEP -> {                    // 根のなぎ払い  地面を走る輪（ジャンプで避ける）
                if (t == 12) {
                    ShockwaveEntity.spawn(this, getX(), getY(), getZ(), 17.0F * sk(), 0.5F, dmg(12, 15));
                    playSound(SoundEvents.ROOTED_DIRT_BREAK, 3.0F, 0.4F);
                    shake(8);
                }
            }
            case POLLEN -> {                        // 毒の花粉  プレイヤーの足元に毒の霧
                if (t == 16) {
                    for (LivingEntity v : victims(target, 28)) {
                        AreaEffectCloud cloud = new AreaEffectCloud(level(), v.getX(), v.getY(), v.getZ());
                        cloud.setOwner(this);
                        cloud.setRadius(3.0F);
                        cloud.setDuration(120);
                        cloud.setWaitTime(10);
                        cloud.setRadiusPerTick(-0.01F);
                        cloud.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 1));
                        if (isPhase2()) cloud.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 160, 0));
                        level().addFreshEntity(cloud);
                    }
                    playSound(SoundEvents.SPORE_BLOSSOM_BREAK, 3.0F, 0.5F);
                    if (level() instanceof ServerLevel sl) {
                        sl.sendParticles(ParticleTypes.SPORE_BLOSSOM_AIR, getX(), getY() + 8.5 * sk(), getZ(), 80, 4, 1.5, 4, 0.05);
                    }
                }
            }
            case SEEDS -> {                         // 種の爆弾  冠から種を放り投げる
                if (t == 16) {
                    int n = isPhase2() ? 8 : 5;
                    List<LivingEntity> vs = victims(target, 32);
                    Vec3 from = this.position().add(0, 9.0 * sk(), 0);
                    for (int i = 0; i < n && !vs.isEmpty(); i++) {
                        LivingEntity v = vs.get(i % vs.size());
                        double a = random.nextDouble() * Math.PI * 2, r = i < vs.size() ? 0 : 1.5 + random.nextDouble() * 4;
                        BoulderEntity.throwSeed(this, from, v.position().add(Math.cos(a) * r, 0, Math.sin(a) * r), dmg(10, 12));
                    }
                    playSound(SoundEvents.AZALEA_LEAVES_BREAK, 3.0F, 0.5F);
                }
            }
            case SUMMON -> {                        // 森の番兵召喚  根元から苔むしたスケルトン（ボグド）
                if (t == 20 && level() instanceof ServerLevel sl) {
                    int n = Math.min(4, MAX_GUARDS - countGuards());
                    for (int i = 0; i < n; i++) {
                        Bogged b = EntityType.BOGGED.create(sl);
                        if (b == null) continue;
                        double a = Math.PI * 2 * i / Math.max(1, n) + random.nextDouble(), r = 5.5 * sk();
                        double x = getX() + Math.cos(a) * r, z = getZ() + Math.sin(a) * r;
                        b.moveTo(x, groundY(x, getY() + 3, z), z, random.nextFloat() * 360F, 0);
                        b.finalizeSpawn(sl, sl.getCurrentDifficultyAt(b.blockPosition()), MobSpawnType.MOB_SUMMONED, null);
                        b.addTag(GUARD_TAG);
                        if (target != null) b.setTarget(target);
                        sl.addFreshEntity(b);
                        sl.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK,
                                net.minecraft.world.level.block.Blocks.ROOTED_DIRT.defaultBlockState()), x, b.getY() + 0.5, z, 20, 0.4, 0.5, 0.4, 0.1);
                    }
                    playSound(SoundEvents.BOGGED_AMBIENT, 2.0F, 0.6F);
                }
            }
            case PULSE -> {                         // 大地の脈動（第2形態）  根の輪が外へ何重にも広がる
                if (t == 20) {
                    for (int ring = 0; ring < 5; ring++) {
                        double r = 4 * sk() + ring * 3.2;
                        int n = (int) (r * 2.2);
                        double off = random.nextDouble();
                        for (int i = 0; i < n; i++) {
                            double a = Math.PI * 2 * (i + off) / n;
                            RockPillarEntity.spawnRoot(this, getX() + Math.cos(a) * r, getZ() + Math.sin(a) * r, 8 + ring * 7, 18.0F);
                        }
                    }
                    shake(16);
                    playSound(SoundEvents.WARDEN_SONIC_BOOM, 2.0F, 0.5F);
                }
            }
            case REBIRTH -> {                       // 第3形態へ（復活）  2.5 秒に花が咲き、満タンで起き上がる
                if (t == 1) playSound(SoundEvents.WARDEN_DEATH, 2.0F, 0.6F);
                if (t < 48 && t % 4 == 0 && level() instanceof ServerLevel sl) {
                    sl.sendParticles(new DustParticleOptions(GOLD, 2.0F), getX(), getY() + 6.8 * sk(), getZ(), 10, 3, 2, 3, 0);
                }
                if (t == 50) {
                    setPhase(3);
                    var hp = this.getAttribute(Attributes.MAX_HEALTH);
                    if (hp != null && !hp.hasModifier(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("jsnboss", "ygg_rebirth"))) {
                        hp.addPermanentModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(
                                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("jsnboss", "ygg_rebirth"), -0.5,
                                net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
                    }
                    this.setHealth(this.getMaxHealth());
                    fruitsToSpawn = 3;
                    shake(25);
                    playSound(SoundEvents.BEACON_ACTIVATE, 4.0F, 0.6F);
                    playSound(SoundEvents.AMETHYST_BLOCK_RESONATE, 4.0F, 0.5F);
                    if (level() instanceof ServerLevel sl) {
                        sl.sendParticles(ParticleTypes.FLASH, getX(), getY() + 6.8 * sk(), getZ(), 1, 0, 0, 0, 0);
                        sl.sendParticles(ParticleTypes.CHERRY_LEAVES, getX(), getY() + 8.5 * sk(), getZ(), 300, 6, 3, 6, 0.05);
                        sl.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 6.8 * sk(), getZ(), 120, 3, 3, 3, 0.2);
                    }
                    for (LivingEntity e : inRadius(this.position(), 12.0 * sk(), 8.0 * sk())) {
                        e.knockback(3.0, getX() - e.getX(), getZ() - e.getZ());
                        launch(e, 0.7);
                    }
                }
            }
            case PETAL_STORM -> {                   // 光の花びらの嵐  冠から花びらの刃をらせん状に3回撒く
                if (t == 12 || t == 22 || t == 32) {
                    int wave = (t - 12) / 10;
                    for (int i = 0; i < 16; i++) {
                        double a = Math.PI * 2 * i / 16 + wave * 0.2;
                        Vec3 dir = new Vec3(Math.cos(a), -0.05, Math.sin(a));
                        FeatherShotEntity.shoot(this, this.position().add(dir.scale(4.5 * sk())).add(0, (2.5 + wave * 1.0) * sk(), 0), dir.scale(0.7), 9.0F);
                    }
                    playSound(SoundEvents.CHERRY_LEAVES_BREAK, 3.0F, 0.6F);
                }
            }
            case LIGHT_PILLARS -> {                 // 天の光柱  全員の足元と周りに金の光の柱
                if (t == 18) {
                    for (LivingEntity v : victims(target, 32)) {
                        LightPillarEntity.spawn(this, v.getX(), groundY(v.getX(), v.getY() + 3, v.getZ()), v.getZ(), 18.0F);
                        for (int i = 0; i < 3; i++) {
                            double a = Math.PI * 2 * i / 3 + random.nextDouble(), r = 3.0;
                            double x = v.getX() + Math.cos(a) * r, z = v.getZ() + Math.sin(a) * r;
                            LightPillarEntity.spawn(this, x, groundY(x, v.getY() + 3, z), z, 18.0F);
                        }
                    }
                    for (int i = 0; i < 6; i++) {
                        double a = random.nextDouble() * Math.PI * 2, r = 5 * sk() + random.nextDouble() * 10;
                        double x = getX() + Math.cos(a) * r, z = getZ() + Math.sin(a) * r;
                        LightPillarEntity.spawn(this, x, groundY(x, getY() + 3, z), z, 18.0F);
                    }
                    playSound(SoundEvents.BEACON_POWER_SELECT, 3.0F, 1.4F);
                }
            }
            case PURIFY -> {                        // 浄化の波  光の輪が2重に広がる（ジャンプで避ける）
                if (t == 20 || t == 30) {
                    ShockwaveEntity.spawn(this, getX(), getY(), getZ(), 16.0F * sk(), 0.55F, 16.0F);
                    shake(10);
                    playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 4.0F, 0.6F);
                    if (level() instanceof ServerLevel sl) {
                        sl.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 0.5, getZ(), 60, 4, 0.2, 4, 0.2);
                    }
                }
            }
            case BLOOM -> {                         // 開花  黄金の実が3つ生え直す
                if (t == 20) {
                    int now = level().getEntitiesOfClass(GoldenFruitEntity.class, this.getBoundingBox().inflate(14 * sk())).size();
                    fruitsToSpawn = Math.max(0, 3 - now);
                    playSound(SoundEvents.AZALEA_LEAVES_PLACE, 4.0F, 0.6F);
                    if (level() instanceof ServerLevel sl) {
                        sl.sendParticles(ParticleTypes.CHERRY_LEAVES, getX(), getY() + 8.5 * sk(), getZ(), 120, 5, 2, 5, 0.05);
                    }
                }
            }
            case PHASE_CHANGE -> {                  // 第2形態へ  1.5 秒に葉が紅葉し、実が2つ生え直す
                if (t == 30) {
                    setPhase(2);
                    shake(20);
                    fruitsToSpawn = 2;
                    playSound(SoundEvents.WARDEN_ROAR, 3.0F, 0.6F);
                    if (level() instanceof ServerLevel sl) {
                        sl.sendParticles(new DustParticleOptions(EMBER, 2.0F), getX(), getY() + 8.5 * sk(), getZ(), 150, 4, 2, 4, 0);
                        sl.sendParticles(ParticleTypes.FLAME, getX(), getY() + 5.1 * sk(), getZ(), 60, 2, 2, 2, 0.05);
                    }
                    for (LivingEntity e : inRadius(this.position(), 11.0 * sk(), 8.0 * sk())) {
                        e.knockback(2.5, getX() - e.getX(), getZ() - e.getZ());
                        launch(e, 0.6);
                    }
                }
            }
            default -> {}
        }
        if (attackTick >= attack.length) endAttack();
    }

    private int countGuards() {
        return level().getEntitiesOfClass(Bogged.class, this.getBoundingBox().inflate(32), b -> b.isAlive() && b.getTags().contains(GUARD_TAG)).size();
    }

    // ============================================================ boss bar
    @Override
    protected float bossBarProgress() {
        if (isPhase3()) return net.minecraft.util.Mth.clamp(getHealth() / getMaxHealth(), 0.0F, 1.0F);
        return super.bossBarProgress();
    }

    @Override
    protected int bossBarsLeft() {
        return isPhase3() ? 0 : isPhase2() ? 1 : 2;
    }

    @Override
    public void die(DamageSource source) {
        // 第2形態で倒されたら、一度だけ「神樹」として復活する（/kill では復活しない）
        if (!level().isClientSide && isPhase2() && !isPhase3() && !reborn
                && !source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            reborn = true;
            this.setHealth(1.0F);
            this.startAttack(Attack.REBIRTH);
            return;
        }
        super.die(source);
        this.attack = Attack.NONE;
        if (!level().isClientSide) {
            playSound(SoundEvents.WARDEN_DEATH, 2.0F, 0.5F);
            // 神樹が倒れると、幹の中からユグドラシルの精霊が現れる（第4・第5形態）
            if (isPhase3() && !source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) {
                YggdrasilSpiritEntity.emergeFrom(this);
            }
            for (GoldenFruitEntity f : level().getEntitiesOfClass(GoldenFruitEntity.class, this.getBoundingBox().inflate(14 * sk()))) f.discard();
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        // 黄金の実は保存されないので、残っている数を覚えておいて読み込み時に生やし直す
        tag.putInt("Fruits", level().getEntitiesOfClass(GoldenFruitEntity.class, this.getBoundingBox().inflate(14 * sk())).size() + fruitsToSpawn);
        tag.putBoolean("Reborn", reborn);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Fruits")) fruitsToSpawn = tag.getInt("Fruits");
        reborn = tag.getBoolean("Reborn");
        setSizeScale(targetSize());
    }

    // ============================================================ client
    @Override
    protected void clientTick() {
        if (isPhase3()) {                                           // 舞い散る花びらと光
            if (random.nextInt(2) == 0) {
                double a = random.nextDouble() * Math.PI * 2, r = random.nextDouble() * 6;
                level().addParticle(ParticleTypes.CHERRY_LEAVES, getX() + Math.cos(a) * r, getY() + 8.5 * sk() + random.nextDouble() * 2,
                        getZ() + Math.sin(a) * r, 0, -0.02, 0);
            }
            if (random.nextInt(4) == 0) {
                level().addParticle(new DustParticleOptions(random.nextBoolean() ? GOLD : PINK, 1.2F), getX() + (random.nextDouble() - 0.5) * 8,
                        getY() + 3.4 * sk() + random.nextDouble() * 4, getZ() + (random.nextDouble() - 0.5) * 8, 0, 0.02, 0);
            }
            return;
        }
        if (random.nextInt(2) == 0) {                               // 舞い落ちる葉と胞子
            double a = random.nextDouble() * Math.PI * 2, r = random.nextDouble() * 5;
            level().addParticle(new DustParticleOptions(isPhase2() ? EMBER : GREEN, 1.2F), getX() + Math.cos(a) * r,
                    getY() + 6.8 * sk() + random.nextDouble() * 2, getZ() + Math.sin(a) * r, 0, -0.04, 0);
        }
        if (random.nextInt(6) == 0) {
            level().addParticle(isPhase2() ? ParticleTypes.SMALL_FLAME : ParticleTypes.SPORE_BLOSSOM_AIR,
                    getX() + (random.nextDouble() - 0.5) * 8, getY() + 5.1 * sk() + random.nextDouble() * 3, getZ() + (random.nextDouble() - 0.5) * 8, 0, 0, 0);
        }
    }

    @Override
    protected void deathParticles() {
        level().addParticle(new DustParticleOptions(isPhase2() ? EMBER : GREEN, 1.5F), getX() + (random.nextDouble() - 0.5) * 6,
                getY() + random.nextDouble() * 6, getZ() + (random.nextDouble() - 0.5) * 6, 0, -0.05, 0);
    }

    @Override
    protected SoundEvent getAmbientSound() { return SoundEvents.WOOD_STEP; }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.WOOD_HIT; }

    @Override
    protected SoundEvent getDeathSound() { return null; }

    @Override
    public float getVoicePitch() { return 0.5F; }

    // ============================================================ GeckoLib
    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        AnimationController<YggdrasilEntity> main = new AnimationController<>(this, "main", 4, state -> {
            if (this.isDeadOrDying()) return state.setAndContinue(DEATH);
            return state.setAndContinue(IDLE);
        });
        for (Attack a : Attack.values()) {
            if (a.anim != null) main.triggerableAnim(a.name(), RawAnimation.begin().thenPlay(A + a.anim));
        }
        main.triggerableAnim("death", DEATH);
        controllers.add(main);
    }
}
