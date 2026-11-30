package com.chigusa.jsnboss.entity;

import com.chigusa.jsnboss.registry.ModEntities;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import com.chigusa.jsnboss.registry.ModEffects;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.UUID;

/** ドローンの弾：光る小さな弾（小型ドローンの弾は色ごとに状態異常つき）。少しだけ狙った相手へ曲がる。ブロックに当たると消える */
public class DroneShotEntity extends Projectile {
    private static final EntityDataAccessor<Boolean> CYAN =
            SynchedEntityData.defineId(DroneShotEntity.class, EntityDataSerializers.BOOLEAN);
    /** 状態異常の種類（0 = なし）。小型ドローンが撃つたびにランダムで選ぶ */
    private static final EntityDataAccessor<Integer> EFFECT =
            SynchedEntityData.defineId(DroneShotEntity.class, EntityDataSerializers.INT);
    public static final int EFFECT_COUNT = 8;
    /** 弾の色：毒・鈍化・弱体化・盲目・空腹・浮遊・炎・断食 */
    private static final Vector3f[] EFFECT_COLOR = {
            new Vector3f(0.35F, 0.85F, 0.25F), new Vector3f(0.55F, 0.75F, 1.0F), new Vector3f(0.55F, 0.55F, 0.6F),
            new Vector3f(0.12F, 0.1F, 0.16F), new Vector3f(0.6F, 0.4F, 0.2F), new Vector3f(0.95F, 0.95F, 1.0F),
            new Vector3f(1.0F, 0.5F, 0.1F), new Vector3f(0.95F, 0.8F, 0.4F)};
    private static final Vector3f PURPLE = new Vector3f(0.77F, 0.36F, 1.0F);
    private static final Vector3f CYAN_C = new Vector3f(0.31F, 0.9F, 1.0F);

    private float damage = 6.0F;
    private UUID targetId;

    public DroneShotEntity(EntityType<? extends DroneShotEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public static void shoot(AbstractBoss owner, Vec3 pos, LivingEntity target, float damage, boolean cyan) {
        shoot(owner, pos, target, damage, cyan, 0);
    }

    /** effect：1〜EFFECT_COUNT で状態異常つきの弾 */
    public static void shoot(AbstractBoss owner, Vec3 pos, LivingEntity target, float damage, boolean cyan, int effect) {
        DroneShotEntity e = new DroneShotEntity(ModEntities.DRONE_SHOT.get(), owner.level());
        e.setOwner(owner);
        e.setPos(pos);
        Vec3 aim = target.getEyePosition().subtract(pos).normalize().scale(0.9);
        e.setDeltaMovement(aim);
        e.damage = damage;
        e.targetId = target.getUUID();
        e.entityData.set(CYAN, cyan);
        e.entityData.set(EFFECT, effect);
        owner.level().addFreshEntity(e);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(CYAN, false);
        builder.define(EFFECT, 0);
    }

    @Override
    public void tick() {
        super.tick();
        Vec3 v = this.getDeltaMovement();
        if (level().isClientSide) {
            this.setPos(getX() + v.x, getY() + v.y, getZ() + v.z);
            int fx = this.entityData.get(EFFECT);
            if (fx > 0 && fx <= EFFECT_COUNT) {
                Vector3f c = EFFECT_COLOR[fx - 1];
                level().addParticle(new DustParticleOptions(c, 1.6F), getX(), getY(), getZ(), 0, 0, 0);
                level().addParticle(new DustParticleOptions(c, 0.8F), getX() - v.x * 0.5, getY() - v.y * 0.5, getZ() - v.z * 0.5, 0, 0, 0);
                if (fx == 7) level().addParticle(ParticleTypes.SMALL_FLAME, getX(), getY(), getZ(), 0, 0, 0);
                return;
            }
            level().addParticle(new DustParticleOptions(this.entityData.get(CYAN) ? CYAN_C : PURPLE, 1.2F), getX(), getY(), getZ(), 0, 0, 0);
            level().addParticle(this.entityData.get(CYAN) ? ParticleTypes.END_ROD : ParticleTypes.PORTAL, getX(), getY(), getZ(), 0, 0, 0);
            return;
        }
        if (this.tickCount > 60) { this.discard(); return; }
        // 最初の 25 tick だけ、少し相手の方へ曲がる
        if (this.tickCount < 25 && targetId != null && level() instanceof ServerLevel sl
                && sl.getEntity(targetId) instanceof LivingEntity t && t.isAlive()) {
            Vec3 want = t.getEyePosition().subtract(position()).normalize().scale(0.9);
            v = v.add(want.subtract(v).scale(0.06)).normalize().scale(0.9);
            this.setDeltaMovement(v);
        }
        this.setPos(getX() + v.x, getY() + v.y, getZ() + v.z);
        if (!level().noCollision(this, this.getBoundingBox())) { this.discard(); return; }
        LivingEntity owner = this.getOwner() instanceof LivingEntity le ? le : null;
        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(0.4),
                e -> e.isAlive() && !(e instanceof AbstractBoss) && !e.isSpectator())) {
            if (e.hurt(this.damageSources().mobProjectile(this, owner), damage)) applyEffect(e);
            this.discard();
            return;
        }
    }

    /** 当たった相手に状態異常をつける（短め） */
    private void applyEffect(LivingEntity e) {
        switch (this.entityData.get(EFFECT)) {
            case 1 -> e.addEffect(new MobEffectInstance(MobEffects.POISON, 80, 0), this);
            case 2 -> e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 1), this);
            case 3 -> e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 0), this);
            case 4 -> e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60, 0), this);
            case 5 -> e.addEffect(new MobEffectInstance(MobEffects.HUNGER, 120, 1), this);
            case 6 -> e.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 30, 0), this);
            case 7 -> e.igniteForSeconds(3.0F);
            case 8 -> e.addEffect(new MobEffectInstance(ModEffects.FASTING, 100, 0), this);
            default -> {
            }
        }
    }
}
