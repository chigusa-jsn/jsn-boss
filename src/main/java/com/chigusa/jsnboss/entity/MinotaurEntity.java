package com.chigusa.jsnboss.entity;

import com.chigusa.jsnboss.registry.ModEntities;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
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

import java.util.List;
import java.util.UUID;

/**
 * 三面六臂のミノタウロス。牛の頭が3つ、腕が6本（上：大斧、真ん中：大弓、下：魔法の光）。
 * 斧・弓・魔法と、3つの頭が同時に吐く「三頭の咆哮」を使い分ける。
 * HP が半分になると体が光って3体（斧の牛・弓の牛・魔法の牛）に分裂する。3体とも倒すと勝ち。
 */
public class MinotaurEntity extends MinotaurBase {
    private static final String A = "animation.minotaur.";
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop(A + "idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop(A + "walk");
    private static final RawAnimation DEATH = RawAnimation.begin().thenPlayAndHold(A + "death");

    public MinotaurEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, BossEvent.BossBarColor.RED, BossEvent.BossBarColor.PURPLE);
        this.xpReward = 150;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 2400.0)
                .add(Attributes.ARMOR, 10.0)
                .add(Attributes.ATTACK_DAMAGE, 14.0)
                .add(Attributes.MOVEMENT_SPEED, 0.28)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.9)
                .add(Attributes.FOLLOW_RANGE, 40.0)
                .add(Attributes.STEP_HEIGHT, 1.5);
    }

    @Override
    protected boolean isInvulnerableNow() { return attack == Attack.SPLIT; }

    @Override
    protected void bossAiStep() {
        LivingEntity target = this.getTarget();
        if (attack != Attack.NONE) {
            tickAttack(target);
            return;
        }
        if (getHealth() <= getMaxHealth() * 0.5F) {
            startAttack(Attack.SPLIT);
            return;
        }
        if (globalCooldown > 0) globalCooldown--;
        cooldowns.replaceAll((k, v) -> Math.max(0, v - 1));
        if (target == null || !target.isAlive()) return;
        this.getLookControl().setLookAt(target, 30.0F, 30.0F);
        if (this.tickCount % 8 == 0 || this.getNavigation().isDone()) this.getNavigation().moveTo(target, 1.0);
        if (globalCooldown > 0) return;

        double dist = Math.sqrt(distanceToSqr(target));
        boolean sight = hasLineOfSight(target);
        List<Attack> pool = pool();
        if (dist < 5) {
            add(pool, Attack.AXE_SLAM, 3);
            add(pool, Attack.SPIN, 3);
            add(pool, Attack.ROAR, 1);
        } else if (dist < 12) {
            add(pool, Attack.AXE_SLAM, 2);
            add(pool, Attack.CHARGE, 3);
            add(pool, Attack.ROAR, 2);
            add(pool, Attack.MAGIC_CIRCLE, 2);
            if (sight) add(pool, Attack.TRIPLE_ARROW, 2);
        } else {
            add(pool, Attack.CHARGE, 2);
            add(pool, Attack.MAGIC_CIRCLE, 3);
            if (sight) add(pool, Attack.TRIPLE_ARROW, 3);
        }
        if (!pool.isEmpty()) startAttack(pool.get(random.nextInt(pool.size())));
    }

    @Override
    protected void tickSpecial(int t, LivingEntity target) {
        if (attack != Attack.SPLIT || !(level() instanceof ServerLevel sl)) return;
        // 分裂：体が光って、残りの体力を3体で分け合う
        if (t < 44 && t % 3 == 0) {
            sl.sendParticles(new DustParticleOptions(PURPLE, 2.0F), getX(), getY() + 2, getZ(), 20, 1.2, 1.8, 1.2, 0);
            sl.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 2, getZ(), 4, 1.2, 1.8, 1.2, 0.05);
        }
        if (t == 10) playSound(SoundEvents.RAVAGER_ROAR, 3.0F, 0.5F);
        if (t == 46) split(sl);
    }

    private void split(ServerLevel sl) {
        float each = Math.max(50, getHealth() / 3.0F);
        EntityType<?>[] types = {ModEntities.MINOTAUR_AXE.get(), ModEntities.MINOTAUR_BOW.get(), ModEntities.MINOTAUR_MAGIC.get()};
        MinotaurSplitEntity[] made = new MinotaurSplitEntity[3];
        for (int i = 0; i < 3; i++) {
            @SuppressWarnings("unchecked")
            MinotaurSplitEntity e = new MinotaurSplitEntity((EntityType<? extends Monster>) types[i], sl);
            Vec3 at = position().add(forward().yRot((i - 1) * 1.6F).scale(i == 0 ? 1.5 : 3.5));
            e.moveTo(at.x, groundY(at.x, getY() + 2, at.z), at.z, getYRot(), 0);
            e.setHealth(Math.min(e.getMaxHealth(), each));
            if (getTarget() != null) e.setTarget(getTarget());
            made[i] = e;
        }
        UUID[] ids = {made[0].getUUID(), made[1].getUUID(), made[2].getUUID()};
        for (MinotaurSplitEntity e : made) {
            e.link(ids);
            sl.addFreshEntity(e);
        }
        sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, getX(), getY() + 2, getZ(), 1, 0, 0, 0, 0);
        sl.sendParticles(new DustParticleOptions(PURPLE, 2.5F), getX(), getY() + 2, getZ(), 150, 2.5, 2, 2.5, 0);
        playSound(SoundEvents.GENERIC_EXPLODE.value(), 2.0F, 0.7F);
        shake(20);
        this.bossEvent.removeAllPlayers();
        this.discard();
    }

    @Override
    protected void clientTick() {
        if (random.nextInt(3) == 0) {
            level().addParticle(new DustParticleOptions(PURPLE, 1.0F), getX() + (random.nextDouble() - 0.5) * 3, getY() + 1 + random.nextDouble() * 2,
                    getZ() + (random.nextDouble() - 0.5) * 3, 0, 0.02, 0);
        }
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        this.attack = Attack.NONE;
        if (!level().isClientSide) playSound(SoundEvents.RAVAGER_DEATH, 2.0F, 0.5F);
    }

    @Override
    public float getVoicePitch() { return 0.5F; }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        AnimationController<MinotaurEntity> main = new AnimationController<>(this, "main", 3, state -> {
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
