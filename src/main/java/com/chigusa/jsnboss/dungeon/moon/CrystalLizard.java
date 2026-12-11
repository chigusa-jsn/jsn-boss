package com.chigusa.jsnboss.dungeon.moon;

import com.chigusa.jsnboss.entity.IceSpearEntity;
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

/** 晶蜥蜴（弱い敵・HP90）。背中に月の水晶が生えたトカゲ。噛みつきと、水晶のかけらを吐く */
public class CrystalLizard extends DungeonMob {
    static final Move BITE = new Move("bite", 12, 18, 0, 2.2, 3, false);
    static final Move SPIT = new Move("spit", 20, 50, 2, 12, 2, true);
    private static final List<Move> MOVES = List.of(BITE, SPIT);

    public CrystalLizard(EntityType<? extends Monster> type, Level level) {
        super(type, level, Tier.WEAK, BossEvent.BossBarColor.PURPLE);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 90.0).add(Attributes.ARMOR, 8.0).add(Attributes.ATTACK_DAMAGE, 6.0)
                .add(Attributes.MOVEMENT_SPEED, 0.3).add(Attributes.FOLLOW_RANGE, 20.0);
    }

    @Override protected List<Move> moves() { return MOVES; }

    @Override
    protected void tickMove(Move m, int t, LivingEntity target) {
        if (m == BITE) {
            if (t == 5) { hitFront(2.4, 55, 6.0F, 0.2); playSound(SoundEvents.SILVERFISH_HURT, 1.0F, 0.9F); }
        } else if (m == SPIT) {
            if (t == 9 && target != null) {
                Vec3 dir = aim(target).add(0, 0.1, 0).normalize();
                IceSpearEntity.shoot(this, new Vec3(getX(), getY() + 0.5, getZ()).add(dir.scale(0.6)), dir.scale(0.8), 5.0F, 0, true);
                playSound(SoundEvents.AMETHYST_CLUSTER_BREAK, 1.0F, 1.4F);
            }
        }
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        MoonLoot.drop(this, "moon_crystal", 1, 1, 0.4F);
    }
}
