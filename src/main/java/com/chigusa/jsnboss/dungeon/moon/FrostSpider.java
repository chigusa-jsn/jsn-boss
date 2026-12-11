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

/** 霜の蜘蛛（強い敵・HP300）。霜の晶洞の主。凍える牙、氷の糸（足止め）、飛びかかり */
public class FrostSpider extends DungeonMob {
    static final Move BITE = new Move("bite", 16, 20, 0, 2.8, 4, false);
    static final Move WEB = new Move("web", 24, 80, 3, 14, 2, true);
    static final Move LEAP = new Move("leap", 24, 70, 4, 10, 2, true);
    private static final List<Move> MOVES = List.of(BITE, WEB, LEAP);

    public FrostSpider(EntityType<? extends Monster> type, Level level) {
        super(type, level, Tier.STRONG, BossEvent.BossBarColor.BLUE);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 300.0).add(Attributes.ARMOR, 10.0).add(Attributes.ATTACK_DAMAGE, 11.0)
                .add(Attributes.MOVEMENT_SPEED, 0.3).add(Attributes.FOLLOW_RANGE, 28.0).add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override protected List<Move> moves() { return MOVES; }
    @Override public boolean canFreeze() { return false; }

    @Override
    protected void tickMove(Move m, int t, LivingEntity target) {
        if (m == BITE) {
            if (t == 6) {
                for (LivingEntity e : hitFront(3.0, 60, 11.0F, 0.3)) chill(e, 60);
                playSound(SoundEvents.SPIDER_AMBIENT, 1.0F, 0.6F);
            }
        } else if (m == WEB) {
            if (t == 12 && target != null) {
                Vec3 dir = aim(target);
                IceSpearEntity.shoot(this, eyePos().add(dir.scale(0.8)), dir.scale(0.9), 6.0F, 80, false);
                if (level() instanceof ServerLevel sl)
                    for (LivingEntity e : inRadius(target.position(), 2.5, 2)) e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 3));
                playSound(SoundEvents.GLASS_BREAK, 0.8F, 1.6F);
            }
        } else if (m == LEAP) {
            if (t == 8 && target != null) {
                Vec3 d = target.position().subtract(position()).multiply(1, 0, 1).normalize();
                setDeltaMovement(d.x * 1.2, 0.6, d.z * 1.2);
                hurtMarked = true;
            }
            if (t > 9 && t < 20) for (LivingEntity e : hitAround(2.0, 12.0F, 0.6)) chill(e, 40);
        }
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        MoonLoot.drop(this, "eternal_dew", 1, 1, 0.35F);
        MoonLoot.drop(this, "helium_crystal", 1, 2, 0.7F);
    }
}
