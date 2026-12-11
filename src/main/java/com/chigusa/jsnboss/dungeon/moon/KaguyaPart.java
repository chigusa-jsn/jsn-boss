package com.chigusa.jsnboss.dungeon.moon;

import com.chigusa.jsnboss.dungeon.DungeonMob;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.UUID;

/** かぐや姫のギミックで出てくるもの（光る竹・五つの宝・月の使者）の共通部分。かぐや姫がいなくなると消える */
public abstract class KaguyaPart extends DungeonMob {
    protected UUID owner;
    private int orphan;

    protected KaguyaPart(EntityType<? extends Monster> type, Level level) {
        super(type, level, Tier.WEAK, BossEvent.BossBarColor.PINK);
        this.xpReward = 0;
    }

    public static AttributeSupplier.Builder partAttributes(double hp) {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, hp).add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.MOVEMENT_SPEED, 0.0).add(Attributes.FOLLOW_RANGE, 32.0);
    }

    public void setOwner(Kaguya k) { this.owner = k.getUUID(); }

    protected Kaguya kaguya() {
        if (owner == null || !(level() instanceof ServerLevel sl)) return null;
        Entity e = sl.getEntity(owner);
        return e instanceof Kaguya k && k.isAlive() ? k : null;
    }

    @Override protected boolean stationary() { return true; }
    @Override protected List<Move> moves() { return List.of(); }
    @Override protected void tickMove(Move m, int t, net.minecraft.world.entity.LivingEntity target) {}
    @Override public boolean isPushable() { return false; }
    @Override public boolean removeWhenFarAway(double d) { return false; }
    @Override protected boolean shouldDropLoot() { return false; }

    @Override
    protected void bossAiStep() {
        if (kaguya() == null) {
            if (++orphan > 40) discard();
            return;
        }
        orphan = 0;
        partTick();
        super.bossAiStep();
    }

    protected void partTick() {}

    /** かぐや姫に壊されたことを知らせる */
    protected abstract void broken(Kaguya k);

    @Override
    public void die(DamageSource source) {
        super.die(source);
        Kaguya k = kaguya();
        if (k != null && !level().isClientSide) broken(k);
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {}
}
