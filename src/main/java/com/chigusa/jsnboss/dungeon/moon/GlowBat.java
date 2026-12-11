package com.chigusa.jsnboss.dungeon.moon;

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

/** 光蝙蝠（弱い敵・HP60）。月の洞窟を飛ぶ、おなかが光るコウモリ。噛みつきと、まぶしい光で目をくらませる */
public class GlowBat extends DungeonMob {
    static final Move BITE = new Move("bite", 16, 24, 0, 2.2, 3, false);
    static final Move FLASH = new Move("flash", 20, 120, 0, 8, 1, true);
    private static final List<Move> MOVES = List.of(BITE, FLASH);

    public GlowBat(EntityType<? extends Monster> type, Level level) {
        super(type, level, Tier.WEAK, BossEvent.BossBarColor.YELLOW);
        setNoGravity(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 60.0).add(Attributes.ATTACK_DAMAGE, 5.0).add(Attributes.MOVEMENT_SPEED, 0.36)
                .add(Attributes.FOLLOW_RANGE, 20.0).add(Attributes.FLYING_SPEED, 0.36);
    }

    @Override protected boolean flying() { return true; }
    @Override protected double hoverHeight() { return 1.2; }
    @Override protected List<Move> moves() { return MOVES; }

    @Override
    protected void tickMove(Move m, int t, LivingEntity target) {
        if (m == BITE) {
            if (t == 5 && target != null) setDeltaMovement(aim(target).scale(0.6));
            if (t == 8) { hitAround(1.6, 5.0F, 0.2); playSound(SoundEvents.BAT_HURT, 1.0F, 0.6F); }
        } else if (m == FLASH) {
            if (t == 10) {
                for (LivingEntity e : inRadius(position().subtract(0, 2, 0), 7, 5)) e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 50, 0));
                if (level() instanceof ServerLevel sl) sl.sendParticles(ParticleTypes.FLASH, getX(), getY() + 0.5, getZ(), 1, 0, 0, 0, 0);
                playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 1.5F, 2.0F);
            }
        }
    }

    @Override
    protected void clientTick() {
        if (random.nextInt(4) == 0) level().addParticle(ParticleTypes.WAX_ON, getRandomX(0.4), getY() + 0.3, getRandomZ(0.4), 0, -0.02, 0);
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        MoonLoot.drop(this, "moonlight_drop", 1, 1, 0.4F);
    }
}
