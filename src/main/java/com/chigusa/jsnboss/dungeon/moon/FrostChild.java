package com.chigusa.jsnboss.dungeon.moon;

import com.chigusa.jsnboss.mob.MobBoltEntity;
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

/** 霜の子（弱い敵・HP70）。霜の晶洞で遊ぶ、氷の角の子ども。雪玉を投げて、触ると凍える */
public class FrostChild extends DungeonMob {
    static final Move THROW = new Move("throw", 18, 36, 2, 14, 3, true);
    static final Move TOUCH = new Move("touch", 16, 30, 0, 2.0, 2, false);
    private static final List<Move> MOVES = List.of(THROW, TOUCH);

    public FrostChild(EntityType<? extends Monster> type, Level level) {
        super(type, level, Tier.WEAK, BossEvent.BossBarColor.BLUE);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 70.0).add(Attributes.ARMOR, 2.0).add(Attributes.ATTACK_DAMAGE, 4.0)
                .add(Attributes.MOVEMENT_SPEED, 0.3).add(Attributes.FOLLOW_RANGE, 20.0);
    }

    @Override protected double keepDistance() { return 5.0; }
    @Override protected List<Move> moves() { return MOVES; }
    @Override public boolean canFreeze() { return false; }

    @Override
    protected void tickMove(Move m, int t, LivingEntity target) {
        if (m == THROW) {
            if (target != null) face(target, 30.0F);
            if (t == 9 && target != null) {
                Vec3 dir = aim(target).add(0, 0.08, 0).normalize();
                MobBoltEntity.shoot(this, eyePos().add(dir.scale(0.5)), dir.scale(0.7), MobBoltEntity.FROST, 4.0F);
                playSound(SoundEvents.SNOWBALL_THROW, 1.0F, 1.3F);
            }
        } else if (m == TOUCH) {
            if (t == 6) {
                for (LivingEntity e : hitFront(2.2, 60, 4.0F, 0.2)) chill(e, 60);
                playSound(SoundEvents.POWDER_SNOW_STEP, 1.0F, 1.2F);
            }
        }
    }

    @Override
    protected void clientTick() {
        if (random.nextInt(4) == 0) level().addParticle(ParticleTypes.SNOWFLAKE, getRandomX(0.5), getY() + 1.2, getRandomZ(0.5), 0, -0.02, 0);
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        MoonLoot.drop(this, "helium_crystal", 1, 1, 0.4F);
        MoonLoot.drop(this, "eternal_dew", 1, 1, 0.08F);
    }
}
