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

/** 月狼（強い敵・HP320）。月の高地を走る銀の狼。噛みつき、飛びかかり、遠吠えで仲間を速くする */
public class MoonWolf extends DungeonMob {
    static final Move BITE = new Move("bite", 14, 16, 0, 2.6, 4, false);
    static final Move POUNCE = new Move("pounce", 28, 70, 3, 10, 3, true);
    static final Move HOWL = new Move("howl", 32, 240, 0, 16, 1, false);
    private static final List<Move> MOVES = List.of(BITE, POUNCE, HOWL);

    public MoonWolf(EntityType<? extends Monster> type, Level level) {
        super(type, level, Tier.STRONG, BossEvent.BossBarColor.BLUE);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 320.0).add(Attributes.ARMOR, 8.0).add(Attributes.ATTACK_DAMAGE, 11.0)
                .add(Attributes.MOVEMENT_SPEED, 0.34).add(Attributes.FOLLOW_RANGE, 32.0).add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override protected List<Move> moves() { return MOVES; }

    @Override
    protected void tickMove(Move m, int t, LivingEntity target) {
        if (m == BITE) {
            if (t == 6) { hitFront(2.8, 55, 11.0F, 0.4); playSound(SoundEvents.WOLF_GROWL, 1.0F, 0.8F); }
        } else if (m == POUNCE) {
            if (t == 9 && target != null) {
                Vec3 d = target.position().subtract(position()).multiply(1, 0, 1).normalize();
                setDeltaMovement(d.x * 1.3, 0.55, d.z * 1.3);
                hurtMarked = true;
                playSound(SoundEvents.WOLF_AMBIENT, 1.0F, 0.6F);
            }
            if (t > 10 && t < 22) hitAround(1.6, 13.0F, 0.8);
        } else if (m == HOWL) {
            if (t == 10) {
                playSound(SoundEvents.WOLF_HOWL, 2.0F, 0.7F);
                for (MoonWolf w : level().getEntitiesOfClass(MoonWolf.class, getBoundingBox().inflate(16)))
                    w.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 200, 1));
                if (level() instanceof ServerLevel sl)
                    sl.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 1.5, getZ(), 20, 0.6, 0.6, 0.6, 0.05);
            }
        }
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        MoonLoot.drop(this, "moon_silver_grain", 1, 3, 1.0F);
        MoonLoot.drop(this, "moonlight_drop", 1, 1, 0.4F);
    }
}
