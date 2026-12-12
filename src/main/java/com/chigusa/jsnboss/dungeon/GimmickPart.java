package com.chigusa.jsnboss.dungeon;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.UUID;

/**
 * ボスのギミックで置くもの（避雷針・毛玉・発電機・卵など）の共通部分。
 * 持ち主のボス（Host）がいなくなると消える。壊された・叩かれたことを持ち主に知らせる。
 */
public class GimmickPart extends DungeonMob {
    /** ギミックの持ち主（ボス）が実装する */
    public interface Host {
        /** 壊された */
        void partBroken(GimmickPart part, DamageSource source);
        /** 叩かれた（true を返すとダメージは受けない） */
        default boolean partHit(GimmickPart part, DamageSource source) { return false; }
        /** 毎tick（動かしたいときに） */
        default void partTick(GimmickPart part) {}
    }

    private UUID owner;
    private int orphan;
    /** ギミックごとに自由に使う番号 */
    public int tag;

    public GimmickPart(EntityType<? extends Monster> type, Level level) {
        super(type, level, Tier.WEAK, BossEvent.BossBarColor.WHITE);
        this.xpReward = 0;
    }

    public static AttributeSupplier.Builder attributes(double hp) {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, hp).add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.MOVEMENT_SPEED, 0.0).add(Attributes.FOLLOW_RANGE, 32.0);
    }

    public static AttributeSupplier.Builder small() { return attributes(20.0); }
    public static AttributeSupplier.Builder sturdy() { return attributes(60.0); }

    public void setOwner(Entity host) { this.owner = host.getUUID(); }

    public Host host() {
        if (owner == null || !(level() instanceof ServerLevel sl)) return null;
        Entity e = sl.getEntity(owner);
        return e instanceof Host h && e.isAlive() ? h : null;
    }

    @Override protected boolean stationary() { return true; }
    @Override protected List<Move> moves() { return List.of(); }
    @Override protected void tickMove(Move m, int t, LivingEntity target) {}
    @Override public boolean isPushable() { return false; }
    @Override public boolean removeWhenFarAway(double d) { return false; }
    @Override protected boolean shouldDropLoot() { return false; }
    @Override protected boolean showsBossBar() { return false; }

    @Override
    protected void bossAiStep() {
        Host h = host();
        if (h == null) {
            if (++orphan > 40) discard();
            return;
        }
        orphan = 0;
        h.partTick(this);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide || isRemoved()) return false;
        Host h = host();
        if (h != null && h.partHit(this, source)) return false;
        return super.hurt(source, amount);
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        Host h = host();
        if (h != null && !level().isClientSide) h.partBroken(this, source);
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {}
}
