package com.chigusa.jsnboss.dungeon.moon;

import com.chigusa.jsnboss.entity.DroneShotEntity;
import com.chigusa.jsnboss.dungeon.DungeonMob;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** 星くず（弱い敵・HP50）。流星群といっしょに降ってくる小さな星。くるくる回りながら光の弾を撃つ */
public class Stardust extends DungeonMob {
    static final Move SHOOT = new Move("shoot", 16, 28, 1, 16, 1, true);
    private static final List<Move> MOVES = List.of(SHOOT);

    public Stardust(EntityType<? extends Monster> type, Level level) {
        super(type, level, Tier.WEAK, BossEvent.BossBarColor.YELLOW);
        setNoGravity(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 50.0).add(Attributes.MOVEMENT_SPEED, 0.32)
                .add(Attributes.FOLLOW_RANGE, 24.0).add(Attributes.FLYING_SPEED, 0.32);
    }

    @Override protected boolean flying() { return true; }
    @Override protected double hoverHeight() { return 3.0; }
    @Override protected double keepDistance() { return 6.0; }
    @Override protected List<Move> moves() { return MOVES; }

    @Override
    protected void tickMove(Move m, int t, LivingEntity target) {
        if (target == null) return;
        face(target, 30.0F);
        if (t == 7) {
            DroneShotEntity.shoot(this, eyePos(), target, 5.0F, false);
            playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 1.5F, 1.8F);
        }
    }

    @Override
    protected void clientTick() {
        if (random.nextInt(2) == 0) level().addParticle(ParticleTypes.END_ROD, getRandomX(0.3), getY() + 0.4, getRandomZ(0.3), 0, 0, 0);
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        MoonLoot.drop(this, "stardust_crystal", 1, 1, 0.6F);
        MoonLoot.drop(this, "star_fragment", 1, 1, 0.5F);
    }
}
