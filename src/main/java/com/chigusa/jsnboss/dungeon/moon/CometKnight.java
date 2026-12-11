package com.chigusa.jsnboss.dungeon.moon;

import com.chigusa.jsnboss.entity.LightSwordEntity;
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

/** 彗星の騎士（強い敵・HP380）。大きな流れ星に乗って降りてくる騎士。斬りつけ、突進、彗星の剣を降らせる */
public class CometKnight extends DungeonMob {
    static final Move SLASH = new Move("slash", 20, 20, 0, 3.2, 4, false);
    static final Move DASH = new Move("dash", 28, 70, 4, 12, 3, true);
    static final Move COMET = new Move("comet", 36, 140, 0, 14, 2, true);
    private static final List<Move> MOVES = List.of(SLASH, DASH, COMET);

    public CometKnight(EntityType<? extends Monster> type, Level level) {
        super(type, level, Tier.STRONG, BossEvent.BossBarColor.BLUE);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 380.0).add(Attributes.ARMOR, 12.0).add(Attributes.ARMOR_TOUGHNESS, 3.0)
                .add(Attributes.ATTACK_DAMAGE, 13.0).add(Attributes.MOVEMENT_SPEED, 0.27)
                .add(Attributes.FOLLOW_RANGE, 32.0).add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override protected List<Move> moves() { return MOVES; }

    @Override
    protected void tickMove(Move m, int t, LivingEntity target) {
        if (m == SLASH) {
            if (t == 11) { hitFront(3.4, 70, 13.0F, 0.6); playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.0F, 0.8F); }
        } else if (m == DASH) {
            if (t == 8) playSound(SoundEvents.FIREWORK_ROCKET_LAUNCH, 1.2F, 0.8F);
            if (t >= 8 && t <= 18) {
                dash(forward(), 0.9);
                hitAround(1.8, 12.0F, 1.0);
                if (level() instanceof ServerLevel sl) sl.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 1, getZ(), 4, 0.3, 0.5, 0.3, 0.02);
            }
        } else if (m == COMET) {
            if (t == 14 && target != null) {
                for (int i = 0; i < 5; i++) {
                    double a = i * Math.PI * 2 / 5, r = i == 0 ? 0 : 2.5;
                    LightSwordEntity.spawn(this, target.getX() + Math.cos(a) * r, target.getY(), target.getZ() + Math.sin(a) * r, 20, 11.0F);
                }
                playSound(SoundEvents.TRIDENT_THUNDER.value(), 0.8F, 1.6F);
            }
        }
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        MoonLoot.drop(this, "star_fragment", 2, 3, 1.0F);
        MoonLoot.drop(this, "stardust_crystal", 1, 1, 0.8F);
        MoonLoot.drop(this, "star_crystal", 1, 1, 0.25F);
    }
}
