package com.chigusa.jsnboss.entity;

import com.chigusa.jsnboss.registry.ModEntities;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

/**
 * ケルピーの「泡の牢」。ゆっくり相手を追いかけ、触れた相手を閉じ込めて約10ブロック打ち上げる。
 * 上で泡が弾けると相手は落ちて、落下ダメージを受ける。泡は3回たたくと割れて早く出られる。
 */
public class BubbleEntity extends Entity {
    private static final EntityDataAccessor<Boolean> HOLDING =
            SynchedEntityData.defineId(BubbleEntity.class, EntityDataSerializers.BOOLEAN);
    private static final int SEEK_LIFE = 140, RISE = 40, HOLD = 55;

    private AbstractBoss owner;
    private UUID targetId, capturedId;
    private float damage = 4.0F;
    private int age, holdTicks, hp = 3;

    public BubbleEntity(EntityType<? extends BubbleEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public static void shoot(AbstractBoss owner, Vec3 from, LivingEntity target, Vec3 dir, float damage) {
        BubbleEntity b = new BubbleEntity(ModEntities.BUBBLE.get(), owner.level());
        b.owner = owner;
        b.damage = damage;
        if (target != null) b.targetId = target.getUUID();
        b.setPos(from.x, from.y, from.z);
        b.setDeltaMovement(dir.normalize().scale(0.25));
        owner.level().addFreshEntity(b);
        owner.level().playSound(null, from.x, from.y, from.z, SoundEvents.BUBBLE_COLUMN_UPWARDS_INSIDE, SoundSource.HOSTILE, 1.5F, 0.8F);
    }

    public boolean holding() { return this.entityData.get(HOLDING); }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(HOLDING, false);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            if (random.nextInt(3) == 0) {
                double r = holding() ? 1.2 : 0.7;
                level().addParticle(ParticleTypes.BUBBLE_POP, getX() + (random.nextDouble() - 0.5) * r * 2,
                        getY() + 0.8 + (random.nextDouble() - 0.5) * r * 2, getZ() + (random.nextDouble() - 0.5) * r * 2, 0, 0.02, 0);
            }
            return;
        }
        if (!(level() instanceof ServerLevel sl)) return;
        if (capturedId == null) {
            if (++age > SEEK_LIFE || owner == null || !owner.isAlive()) {
                pop();
                return;
            }
            Entity t = targetId != null ? sl.getEntity(targetId) : null;
            Vec3 v = getDeltaMovement();
            if (t instanceof LivingEntity lt && lt.isAlive()) {
                Vec3 want = lt.position().add(0, lt.getBbHeight() * 0.5 - 0.8, 0).subtract(position());
                if (want.lengthSqr() > 1e-4) v = v.scale(0.9).add(want.normalize().scale(0.03));
                if (v.length() > 0.28) v = v.normalize().scale(0.28);
            }
            setDeltaMovement(v);
            setPos(getX() + v.x, getY() + v.y, getZ() + v.z);
            for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(0.2), owner::canHit)) {
                if (isHeld(e)) continue;
                capture(e);
                break;
            }
        } else {
            Entity c = sl.getEntity(capturedId);
            if (!(c instanceof LivingEntity held) || !held.isAlive()) {
                pop();
                return;
            }
            holdTicks++;
            if (holdTicks <= RISE) setPos(getX(), getY() + 0.25, getZ());
            Vec3 to = position().add(0, 0.1, 0).subtract(held.position());
            held.setDeltaMovement(to.scale(0.6));
            held.hurtMarked = true;
            held.fallDistance = 0;
            held.setAirSupply(held.getMaxAirSupply());
            if (holdTicks >= HOLD) pop();
        }
    }

    /** ほかの泡にもう閉じ込められている相手は狙わない */
    private boolean isHeld(LivingEntity e) {
        return !level().getEntitiesOfClass(BubbleEntity.class, e.getBoundingBox().inflate(2),
                b -> b != this && e.getUUID().equals(b.capturedId)).isEmpty();
    }

    private void capture(LivingEntity e) {
        capturedId = e.getUUID();
        entityData.set(HOLDING, true);
        setPos(e.getX(), e.getY() - 0.1, e.getZ());
        setDeltaMovement(Vec3.ZERO);
        e.hurt(owner.damageSources().mobAttack(owner), damage);
        level().playSound(null, getX(), getY(), getZ(), SoundEvents.PLAYER_SPLASH, SoundSource.HOSTILE, 1.2F, 0.8F);
    }

    private void pop() {
        if (level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.SPLASH, getX(), getY() + 0.8, getZ(), 40, 0.8, 0.8, 0.8, 0.1);
            sl.sendParticles(ParticleTypes.BUBBLE_POP, getX(), getY() + 0.8, getZ(), 20, 0.8, 0.8, 0.8, 0.05);
        }
        level().playSound(null, getX(), getY(), getZ(), SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, SoundSource.HOSTILE, 2.0F, 0.7F);
        discard();
    }

    // ---- 3回たたくと割れる
    @Override
    public boolean isPickable() { return true; }

    @Override
    public boolean isAttackable() { return true; }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide || isRemoved()) return false;
        if (source.getEntity() == owner) return false;
        level().playSound(null, getX(), getY(), getZ(), SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, SoundSource.HOSTILE, 1.0F, 1.4F);
        if (--hp <= 0) pop();
        return true;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
