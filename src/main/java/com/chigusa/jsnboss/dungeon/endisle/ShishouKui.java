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

/** 紫晶喰い（弱い敵・HP160）。虚晶をかじる大きな甲虫。かみつく、結晶を吐く、丸まって守る */
public class ShishouKui extends DungeonMob {
    static final Move BITE = new Move("bite", 16, 20, 0, 2.8, 4, false);
    static final Move SPIT = new Move("spit", 20, 70, 3, 12, 2, true);
    static final Move CURL = new Move("curl", 40, 160, 0, 8, 1, false);
    private static final List<Move> MOVES = List.of(BITE, SPIT, CURL);

    public ShishouKui(EntityType<? extends Monster> type, Level level) {
        super(type, level, Tier.WEAK, BossEvent.BossBarColor.PURPLE);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 160.0).add(Attributes.ARMOR, 14.0).add(Attributes.ATTACK_DAMAGE, 8.0)
                .add(Attributes.MOVEMENT_SPEED, 0.2).add(Attributes.KNOCKBACK_RESISTANCE, 0.6).add(Attributes.FOLLOW_RANGE, 24.0).add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override protected List<Move> moves() { return MOVES; }

    @Override
    protected void tickMove(Move m, int t, LivingEntity target) {
        if (m == BITE) {
            if (t == 7) { hitFront(3.0, 50, 9.0F, 0.4); playSound(SoundEvents.SPIDER_AMBIENT, 1.0F, 0.6F); }
        } else if (m == SPIT) {
            if (t == 9 && target != null) {
                IceSpearEntity.shoot(this, eyePos(), aim(target).scale(0.8), 7.0F, 0, true);
                playSound(SoundEvents.AMETHYST_CLUSTER_BREAK, 1.2F, 1.2F);
            }
        } else if (m == CURL) {
            if (t == 3) { setGuarding(true, 0.2F); playSound(SoundEvents.AMETHYST_BLOCK_RESONATE, 1.0F, 0.6F); }
            if (t == 36) setGuarding(false, 1.0F);
        }
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        MoonLoot.drop(this, "utsuro_shard", 2, 5, 1.0F);
    }
}
