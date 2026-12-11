package com.chigusa.jsnboss.dungeon.moon;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;

/** 光る竹（かぐや姫の「光る竹さがし」）。本物だけ、節からかすかに金色の粒が出る */
public class KaguyaBamboo extends KaguyaPart {
    public boolean real;

    public KaguyaBamboo(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    @Override
    protected void partTick() {
        if (real && tickCount % 6 == 0 && level() instanceof ServerLevel sl) {
            double y = getY() + 1 + random.nextInt(3) * 1.0;
            sl.sendParticles(ParticleTypes.WAX_ON, getX(), y, getZ(), 1, 0.15, 0.05, 0.15, 0);
        }
    }

    public static net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder createAttributes() {
        return partAttributes(20.0);
    }

    @Override
    protected void clientTick() {
        if (random.nextInt(10) == 0) level().addParticle(ParticleTypes.END_ROD, getRandomX(0.4), getY() + random.nextDouble() * 4, getRandomZ(0.4), 0, 0.01, 0);
    }

    @Override
    protected void broken(Kaguya k) { k.bambooBroken(this); }
}
