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

/** 星海月（弱い敵・HP70）。静かの海をふわふわ漂い、近くの相手を星の光でしびれさせる */
public class StarJelly extends DungeonMob {
    static final Move ZAP = new Move("zap", 24, 50, 0, 5, 1, true);
    private static final List<Move> MOVES = List.of(ZAP);

    public StarJelly(EntityType<? extends Monster> type, Level level) {
        super(type, level, Tier.WEAK, BossEvent.BossBarColor.BLUE);
        setNoGravity(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 70.0).add(Attributes.MOVEMENT_SPEED, 0.2)
                .add(Attributes.FOLLOW_RANGE, 20.0).add(Attributes.FLYING_SPEED, 0.2);
    }

    @Override protected boolean flying() { return true; }
    @Override protected double hoverHeight() { return 1.5; }
    @Override protected List<Move> moves() { return MOVES; }

    @Override
    protected void tickMove(Move m, int t, LivingEntity target) {
        if (t == 12) {
            for (LivingEntity e : inRadius(position(), 4.5, 4.0)) {
                if (damage(e, 5.0F, 0.2)) { shock(e, 50); sparkLine(position().add(0, 0.6, 0), e.position().add(0, 1, 0)); }
            }
            playSound(SoundEvents.AMETHYST_BLOCK_RESONATE, 1.2F, 1.6F);
        }
    }

    @Override
    protected void clientTick() {
        if (random.nextInt(4) == 0) level().addParticle(ParticleTypes.END_ROD, getRandomX(0.5), getY() + 0.2, getRandomZ(0.5), 0, -0.02, 0);
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        MoonLoot.drop(this, "moonlight_drop", 1, 1, 0.5F);
        MoonLoot.drop(this, "star_fragment", 1, 1, 0.3F);
    }
}
