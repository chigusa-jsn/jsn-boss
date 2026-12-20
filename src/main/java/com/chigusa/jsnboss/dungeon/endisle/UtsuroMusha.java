package com.chigusa.jsnboss.dungeon.endisle;

import com.chigusa.jsnboss.dungeon.DungeonMob;
import com.chigusa.jsnboss.dungeon.moon.MoonLoot;
import com.chigusa.jsnboss.entity.*;
import com.chigusa.jsnboss.mob.MobBoltEntity;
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

/** 虚ろ武者（強い敵・HP220）。紫の霧の鎧武者。斬る、ワープして背後から斬る、踏み込み斬り */
public class UtsuroMusha extends DungeonMob {
    static final Move SLASH = new Move("slash", 18, 22, 0, 3.6, 4, false);
    static final Move WARP = new Move("warp", 20, 100, 4, 14, 2, true);
    static final Move DASH = new Move("dash", 20, 70, 3, 9, 2, true);
    private static final List<Move> MOVES = List.of(SLASH, WARP, DASH);

    public UtsuroMusha(EntityType<? extends Monster> type, Level level) {
        super(type, level, Tier.STRONG, BossEvent.BossBarColor.PURPLE);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 220.0).add(Attributes.ARMOR, 10.0).add(Attributes.ATTACK_DAMAGE, 10.0)
                .add(Attributes.MOVEMENT_SPEED, 0.3).add(Attributes.FOLLOW_RANGE, 32.0).add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override protected List<Move> moves() { return MOVES; }

    @Override
    protected void tickMove(Move m, int t, LivingEntity target) {
        if (m == SLASH) {
            if (t == 8) { hitFront(3.8, 60, 11.0F, 0.6); playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.0F, 0.7F); }
        } else if (m == WARP) {
            if (t == 6 && target != null) {
                Vec3 back = target.getLookAngle().multiply(1, 0, 1).normalize().scale(-2.0);
                blinkTo(target.getX() + back.x, target.getZ() + back.z, target.getY());
                playSound(SoundEvents.ENDERMAN_TELEPORT, 1.0F, 0.8F);
                face(target, 180.0F);
            }
            if (t == 12) { hitFront(3.8, 70, 12.0F, 0.6); playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.0F, 0.6F); }
        } else if (m == DASH) {
            if (t == 6 && target != null) dash(target.position().subtract(position()).multiply(1, 0, 1).normalize(), 1.3);
            if (t >= 7 && t <= 13) for (LivingEntity e : hitAround(1.8, 10.0F, 0.6)) launch(e, 0.2);
        }
    }

    @Override
    protected void clientTick() {
        if (random.nextInt(3) == 0) level().addParticle(ParticleTypes.REVERSE_PORTAL, getRandomX(0.5), getY() + random.nextDouble() * 2, getRandomZ(0.5), 0, 0.02, 0);
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        MoonLoot.drop(this, "raw_utsuro", 1, 2, 0.6F);
        MoonLoot.drop(this, "utsuro_tear", 1, 1, 0.15F);
    }
}
