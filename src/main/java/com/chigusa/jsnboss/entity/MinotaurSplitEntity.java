package com.chigusa.jsnboss.entity;

import com.chigusa.jsnboss.registry.ModEntities;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * ミノタウロスの分身（第2形態）。斧の牛・弓の牛・魔法の牛の3体で、ボスバーは3体の体力の合計。
 * 斧：近づいて振り下ろし・回転斬り・突進。弓：距離を取って射る。魔法：浮いて魔法陣と、ほかの2体の回復。
 * 3体とも倒すと勝ち。最後に倒れた1体がドロップと核を落とす。
 * ギミック（2本目）三つの顔：15秒ごとに1体の顔が光る（4秒）。光る顔と目が合うと動けなくなる。
 *   光っている間に背中から叩くと2倍のダメージ。
 */
public class MinotaurSplitEntity extends MinotaurBase {
    public static final int AXE = 0, BOW = 1, MAGIC = 2;
    private static final float EACH_MAX = 400.0F;

    private final int role;
    private final String A;
    private final List<UUID> group = new ArrayList<>();

    public MinotaurSplitEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, BossEvent.BossBarColor.PURPLE, BossEvent.BossBarColor.PURPLE);
        this.role = type == ModEntities.MINOTAUR_AXE.get() ? AXE : type == ModEntities.MINOTAUR_BOW.get() ? BOW : MAGIC;
        this.A = "animation." + (role == AXE ? "minotaur_axe" : role == BOW ? "minotaur_bow" : "minotaur_magic") + ".";
        this.xpReward = 80;
        this.bossEvent.setName(Component.translatable("entity.jsnboss.minotaur"));
        if (role == MAGIC) this.setNoGravity(true);
    }

    public static AttributeSupplier.Builder createAttributes(int role) {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, EACH_MAX)
                .add(Attributes.ARMOR, role == AXE ? 12.0 : 6.0)
                .add(Attributes.ATTACK_DAMAGE, 12.0)
                .add(Attributes.MOVEMENT_SPEED, role == AXE ? 0.32 : role == BOW ? 0.3 : 0.26)
                .add(Attributes.KNOCKBACK_RESISTANCE, role == AXE ? 0.9 : 0.5)
                .add(Attributes.FOLLOW_RANGE, 40.0)
                .add(Attributes.STEP_HEIGHT, 1.2);
    }

    void link(UUID[] ids) {
        group.clear();
        for (UUID id : ids) group.add(id);
    }

    @Override
    public void setCustomName(Component name) {
        super.setCustomName(name);
        this.bossEvent.setName(Component.translatable("entity.jsnboss.minotaur"));
    }

    /** ほかの2体がもう倒れているか（核を配るのは最後の1体だけ） */
    public boolean isLastAlive() {
        return others().isEmpty();
    }

    private List<MinotaurSplitEntity> others() {
        List<MinotaurSplitEntity> out = new ArrayList<>();
        if (!(level() instanceof ServerLevel sl)) return out;
        for (UUID id : group) {
            if (id.equals(getUUID())) continue;
            Entity e = sl.getEntity(id);
            if (e instanceof MinotaurSplitEntity m && m.isAlive()) out.add(m);
        }
        return out;
    }

    // ---- ボスバー：3体の体力の合計。生きている中で一番前の1体だけが見せる
    @Override
    protected float bossBarProgress() {
        float hp = getHealth();
        for (MinotaurSplitEntity m : others()) hp += m.getHealth();
        return Mth.clamp(hp / (EACH_MAX * 3), 0, 1);
    }

    @Override
    protected int bossBarsLeft() { return 0; }

    @Override
    protected void updateBossBar() {
        super.updateBossBar();
        boolean visible = true;
        for (MinotaurSplitEntity m : others()) if (m.role < role) visible = false;
        if (this.bossEvent.isVisible() != visible) this.bossEvent.setVisible(visible);
    }

    @Override
    protected int magicCircleExtra() { return 3; }

    @Override
    protected int nextGlobalCooldown() { return role == AXE ? 26 : 34; }

    // ---- ギミック：三つの顔
    private int glareTicks, glareCd = 160;
    private static final org.joml.Vector3f GLARE = new org.joml.Vector3f(1.0F, 0.85F, 0.3F);

    /** 生きている中でいちばん番号の小さい1体が、だれの顔を光らせるか決める */
    private void tickGlare(ServerLevel sl) {
        boolean leader = true;
        for (MinotaurSplitEntity m : others()) if (m.role < role) leader = false;
        if (leader && --glareCd <= 0) {
            List<MinotaurSplitEntity> all = new ArrayList<>(others());
            all.add(this);
            MinotaurSplitEntity pick = all.get(random.nextInt(all.size()));
            pick.glareTicks = 80;
            glareCd = 300;
            Gimmicks.title(this, "§6三つの顔", "§f光る顔と目を合わせるな！ 背中を叩け！");
        }
        if (glareTicks <= 0) return;
        glareTicks--;
        Vec3 head = position().add(0, getBbHeight() * 0.85, 0).add(forward().scale(0.8));
        if (glareTicks % 3 == 0) sl.sendParticles(new DustParticleOptions(GLARE, 2.0F), head.x, head.y, head.z, 6, 0.3, 0.3, 0.3, 0);
        if (glareTicks % 5 != 0) return;
        for (ServerPlayer p : Gimmicks.fighters(this, 16)) {
            Vec3 toP = p.position().subtract(position()).multiply(1, 0, 1).normalize();
            Vec3 look = p.getLookAngle().multiply(1, 0, 1).normalize();
            boolean infront = forward().dot(toP) > 0.5, looking = look.dot(toP.scale(-1)) > 0.6;
            if (!infront || !looking || !p.hasLineOfSight(this)) continue;
            p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, 30, 5));
            p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.WEAKNESS, 30, 2));
            damage(p, 3.0F, 0);
            p.displayClientMessage(Component.literal("§6光る顔と目が合ってしまった…"), true);
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (glareTicks > 0 && source.getEntity() instanceof LivingEntity att) {
            Vec3 toA = att.position().subtract(position()).multiply(1, 0, 1).normalize();
            if (forward().dot(toA) < -0.2) {                     // 背中から
                amount *= 2.0F;
                if (level() instanceof ServerLevel sl) sl.sendParticles(ParticleTypes.CRIT, getX(), getY() + 2, getZ(), 15, 0.6, 0.6, 0.6, 0.2);
            }
        }
        return super.hurt(source, amount);
    }

    // ============================================================ AI
    @Override
    protected void bossAiStep() {
        LivingEntity target = this.getTarget();
        if (level() instanceof ServerLevel sl) tickGlare(sl);
        if (role == MAGIC) hover();
        if (attack != Attack.NONE) {
            tickAttack(target);
            return;
        }
        if (globalCooldown > 0) globalCooldown--;
        cooldowns.replaceAll((k, v) -> Math.max(0, v - 1));
        if (target == null || !target.isAlive()) {
            for (MinotaurSplitEntity m : others()) if (m.getTarget() != null) { setTarget(m.getTarget()); break; }
            return;
        }
        this.getLookControl().setLookAt(target, 30.0F, 30.0F);
        double dist = Math.sqrt(distanceToSqr(target));
        if (this.tickCount % 8 == 0) {
            if (role == AXE || dist > (role == BOW ? 16 : 14)) this.getNavigation().moveTo(target, 1.0);
            else if (dist < (role == BOW ? 9 : 7)) {
                Vec3 away = position().add(position().subtract(target.position()).multiply(1, 0, 1).normalize().scale(6));
                this.getNavigation().moveTo(away.x, away.y, away.z, 1.2);
            } else this.getNavigation().stop();
        }
        if (globalCooldown > 0) return;
        boolean sight = hasLineOfSight(target);
        List<Attack> pool = pool();
        switch (role) {
            case AXE -> {
                if (dist < 5) { add(pool, Attack.AXE_SLAM, 3); add(pool, Attack.SPIN, 3); }
                else add(pool, Attack.CHARGE, 3);
                if (dist < 10) add(pool, Attack.AXE_SLAM, 1);
            }
            case BOW -> {
                if (sight) { add(pool, Attack.TRIPLE_ARROW, 4); add(pool, Attack.POWER_SHOT, 2); }
            }
            default -> {
                if (dist < 5) add(pool, Attack.MAGIC_BURST, 4);
                add(pool, Attack.MAGIC_CIRCLE, 3);
                boolean hurt = false;
                for (MinotaurSplitEntity m : others()) if (m.getHealth() < m.getMaxHealth() * 0.8F) hurt = true;
                if (hurt) add(pool, Attack.HEAL, 3);
            }
        }
        if (!pool.isEmpty()) startAttack(pool.get(random.nextInt(pool.size())));
    }

    /** 魔法の牛：地面から2.5ブロックくらいに浮いて動く */
    private void hover() {
        double want = groundY(getX(), getY() + 1, getZ()) + 2.5;
        Vec3 v = getDeltaMovement();
        setDeltaMovement(v.x, Mth.clamp((want - getY()) * 0.15, -0.2, 0.2), v.z);
        this.fallDistance = 0;
    }

    @Override
    protected void tickSpecial(int t, LivingEntity target) {
        if (attack != Attack.HEAL || !(level() instanceof ServerLevel sl)) return;
        // 回復：光の糸でほかの2体の体力を戻す（先に魔法の牛を倒すと回復が止まる）
        for (MinotaurSplitEntity m : others()) {
            if (t >= 10 && t <= 30 && t % 2 == 0) {
                Vec3 a = position().add(0, 2, 0), b = m.position().add(0, 1.5, 0);
                for (int i = 0; i <= 10; i++) {
                    Vec3 at = a.lerp(b, i / 10.0);
                    sl.sendParticles(new DustParticleOptions(PURPLE, 1.0F), at.x, at.y, at.z, 1, 0, 0, 0, 0);
                }
            }
            if (t == 30) {
                m.heal(60);
                sl.sendParticles(ParticleTypes.HEART, m.getX(), m.getY() + m.getBbHeight() + 0.3, m.getZ(), 5, 0.5, 0.2, 0.5, 0);
            }
        }
        if (t == 10) playSound(SoundEvents.EVOKER_PREPARE_WOLOLO, 2.0F, 0.8F);
    }

    // 最後に倒れた1体だけがドロップを落とす（ルートテーブルは minotaur のもの）
    @Override
    protected void dropFromLootTable(DamageSource source, boolean recentlyHit) {
        if (!others().isEmpty() || !(level() instanceof ServerLevel sl)) return;
        var table = sl.getServer().reloadableRegistries().getLootTable(
                net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE,
                        com.chigusa.jsnboss.BossConstants.id("entities/minotaur")));
        var params = new net.minecraft.world.level.storage.loot.LootParams.Builder(sl)
                .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.THIS_ENTITY, this)
                .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, position())
                .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.DAMAGE_SOURCE, source)
                .create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.ENTITY);
        table.getRandomItems(params, this::spawnAtLocation);
    }

    /** 最後の1体かどうか（核を配るとき用） */
    public boolean isLastOfGroup() { return others().isEmpty(); }

    @Override
    protected void clientTick() {
        if (role == MAGIC && random.nextInt(2) == 0) {
            level().addParticle(new DustParticleOptions(PURPLE, 1.0F), getX() + (random.nextDouble() - 0.5) * 1.5, getY() + random.nextDouble() * 0.5,
                    getZ() + (random.nextDouble() - 0.5) * 1.5, 0, -0.02, 0);
        }
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        this.attack = Attack.NONE;
        if (!level().isClientSide) playSound(SoundEvents.RAVAGER_DEATH, 1.6F, 0.7F);
    }

    @Override
    public float getVoicePitch() { return role == AXE ? 0.55F : role == BOW ? 0.75F : 0.9F; }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        ListTag list = new ListTag();
        for (UUID id : group) list.add(NbtUtils.createUUID(id));
        tag.put("Group", list);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        group.clear();
        for (Tag t : tag.getList("Group", Tag.TAG_INT_ARRAY)) group.add(NbtUtils.loadUUID(t));
        this.bossEvent.setName(Component.translatable("entity.jsnboss.minotaur"));
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        RawAnimation idle = RawAnimation.begin().thenLoop(A + "idle");
        RawAnimation walk = RawAnimation.begin().thenLoop(A + "walk");
        RawAnimation death = RawAnimation.begin().thenPlayAndHold(A + "death");
        AnimationController<MinotaurSplitEntity> main = new AnimationController<>(this, "main", 3, state -> {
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
