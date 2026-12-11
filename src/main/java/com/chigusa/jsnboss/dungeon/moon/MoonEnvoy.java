package com.chigusa.jsnboss.dungeon.moon;

import com.chigusa.jsnboss.entity.DroneShotEntity;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;

import java.util.List;

/** 月の使者（かぐや姫の「月の迎え」）。雲に乗ってゆっくり降りてくる。地面に着くとかぐや姫が回復する */
public class MoonEnvoy extends KaguyaPart {
    static final Move LIGHT = new Move("light", 20, 50, 0, 30, 1, true);
    private static final List<Move> MOVES = List.of(LIGHT);
    private double floorY = Double.NaN;

    public MoonEnvoy(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    public void setGround(double y) { this.floorY = y; }

    @Override protected List<Move> moves() { return MOVES; }

    @Override
    protected void tickMove(Move m, int t, LivingEntity target) {
        if (t == 8 && target != null) {
            DroneShotEntity.shoot(this, eyePos(), target, 6.0F, true);
            playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 1.2F, 1.6F);
        }
    }

    @Override
    protected void partTick() {
        setDeltaMovement(0, -0.045, 0);
        hurtMarked = true;
        if (Double.isNaN(floorY)) floorY = groundY(getX(), getY() - 1, getZ());
        if (getY() <= floorY + 0.3 || onGround()) {
            Kaguya k = kaguya();
            if (k != null) k.envoyLanded(this);
            if (level() instanceof ServerLevel sl) sl.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 1, getZ(), 40, 0.5, 1, 0.5, 0.1);
            discard();
        }
    }

    public static net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder createAttributes() {
        return partAttributes(150.0);
    }

    @Override
    protected void clientTick() {
        if (random.nextInt(2) == 0) level().addParticle(ParticleTypes.CLOUD, getRandomX(0.8), getY(), getRandomZ(0.8), 0, -0.02, 0);
    }

    @Override
    protected void broken(Kaguya k) { k.envoyKilled(this); }
}
