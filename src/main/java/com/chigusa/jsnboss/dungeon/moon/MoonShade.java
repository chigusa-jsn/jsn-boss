package com.chigusa.jsnboss.dungeon.moon;

import com.chigusa.jsnboss.entity.DarkOrbEntity;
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

/** 月影（強い敵・HP320）。洞窟の暗がりにひそむ影。爪、相手の後ろへ瞬間移動、影の弾 */
public class MoonShade extends DungeonMob {
    static final Move CLAW = new Move("claw", 20, 24, 0, 3.0, 4, false);
    static final Move BLINK = new Move("blink", 20, 90, 3, 14, 2, true);
    static final Move ORB = new Move("orb", 24, 60, 4, 18, 3, true);
    private static final List<Move> MOVES = List.of(CLAW, BLINK, ORB);

    public MoonShade(EntityType<? extends Monster> type, Level level) {
        super(type, level, Tier.STRONG, BossEvent.BossBarColor.PURPLE);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 320.0).add(Attributes.ARMOR, 6.0).add(Attributes.ATTACK_DAMAGE, 11.0)
                .add(Attributes.MOVEMENT_SPEED, 0.27).add(Attributes.FOLLOW_RANGE, 28.0);
    }

    @Override protected List<Move> moves() { return MOVES; }

    @Override
    protected void tickMove(Move m, int t, LivingEntity target) {
        if (m == CLAW) {
            if (t == 7 || t == 12) { hitFront(3.0, 70, 9.0F, 0.3); playSound(SoundEvents.PHANTOM_BITE, 1.0F, 0.6F); }
            if (t == 12) for (LivingEntity e : inArc(3.0, 70)) e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 0));
        } else if (m == BLINK) {
            if (t == 9 && target != null) {
                Vec3 back = Vec3.directionFromRotation(0, target.getYRot()).scale(-2.0);
                blinkTo(target.getX() + back.x, target.getZ() + back.z, target.getY());
                face(target, 180.0F);
            }
            if (t == 14) hitFront(3.0, 80, 12.0F, 0.5);
        } else if (m == ORB) {
            if (t == 12 && target != null) {
                Vec3 d = aim(target);
                DarkOrbEntity.shoot(this, target, eyePos().add(d), d.scale(0.5), 8.0F, false);
                playSound(SoundEvents.EVOKER_CAST_SPELL, 1.0F, 1.2F);
            }
        }
    }

    @Override
    protected void clientTick() {
        if (random.nextInt(3) == 0) level().addParticle(ParticleTypes.SQUID_INK, getRandomX(0.6), getY() + random.nextDouble() * 2, getRandomZ(0.6), 0, 0.01, 0);
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        MoonLoot.drop(this, "silence_crystal", 1, 2, 0.6F);
        MoonLoot.drop(this, "moonlight_drop", 1, 2, 0.5F);
    }
}
