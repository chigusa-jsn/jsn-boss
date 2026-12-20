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

/** 紫晶の女王（中ボス・HP950）。大きな虚晶の群生の主。かみつく、結晶の棘の列、全方向に結晶、紫晶喰いを呼ぶ、丸まって守る */
public class ShishouJoou extends DungeonMob {
    static final Move BITE = new Move("bite", 18, 22, 0, 3.5, 4, false);
    static final Move SPIKES = new Move("spikes", 28, 90, 2, 16, 3, true);
    static final Move BURST = new Move("burst", 32, 130, 0, 10, 2, false);
    static final Move CALL = new Move("call", 32, 360, 0, 20, 1, false);
    static final Move CURL = new Move("curl", 40, 220, 0, 10, 1, false);
    private static final List<Move> MOVES = List.of(BITE, SPIKES, BURST, CALL, CURL);

    public ShishouJoou(EntityType<? extends Monster> type, Level level) {
        super(type, level, Tier.MID, BossEvent.BossBarColor.PURPLE);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 950.0).add(Attributes.ARMOR, 18.0).add(Attributes.ARMOR_TOUGHNESS, 4.0)
                .add(Attributes.ATTACK_DAMAGE, 14.0).add(Attributes.MOVEMENT_SPEED, 0.22).add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.FOLLOW_RANGE, 32.0).add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override protected List<Move> moves() { return MOVES; }

    @Override
    protected void tickMove(Move m, int t, LivingEntity target) {
        if (m == BITE) {
            if (t == 8) { hitFront(4.0, 60, 14.0F, 0.8); playSound(SoundEvents.SPIDER_AMBIENT, 1.5F, 0.4F); }
        } else if (m == SPIKES) {
            if (t == 12 && target != null) {
                Vec3 dir = target.position().subtract(position()).multiply(1, 0, 1).normalize();
                for (int i = 1; i <= 9; i++) {
                    double x = getX() + dir.x * i * 1.6, z = getZ() + dir.z * i * 1.6;
                    IceSpikeEntity.spawn(this, x, groundY(x, getY() + 1, z), z, 6 + i * 2, IceSpikeEntity.SPIKE, 12.0F);
                }
                playSound(SoundEvents.AMETHYST_CLUSTER_PLACE, 2.0F, 0.6F);
            }
        } else if (m == BURST) {
            if (t == 14 || t == 22) {
                double off = t == 22 ? Math.PI / 12 : 0;
                for (int i = 0; i < 12; i++) {
                    double a = off + i * Math.PI * 2 / 12;
                    Vec3 dir = new Vec3(Math.cos(a), 0.05, Math.sin(a));
                    IceSpearEntity.shoot(this, new Vec3(getX(), getY() + 1.4, getZ()).add(dir.scale(1.5)), dir.scale(0.7), 9.0F, 0, true);
                }
                playSound(SoundEvents.AMETHYST_CLUSTER_BREAK, 2.0F, 0.8F);
            }
        } else if (m == CALL) {
            if (t == 14) { EndIsle.summon(this, "shishou_kui", 2, target, 4); playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 2.0F, 0.6F); }
        } else if (m == CURL) {
            if (t == 3) { setGuarding(true, 0.2F); playSound(SoundEvents.AMETHYST_BLOCK_RESONATE, 1.5F, 0.6F); }
            if (t == 36) setGuarding(false, 1.0F);
        }
    }

    @Override
    protected void clientTick() {
        if (random.nextInt(3) == 0) level().addParticle(ParticleTypes.END_ROD, getRandomX(0.8), getY() + 1.5 + random.nextDouble(), getRandomZ(0.8), 0, 0.02, 0);
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        MoonLoot.drop(this, "utsuro_shard", 8, 16, 1.0F);
        MoonLoot.drop(this, "utsuro_silver_ingot", 1, 3, 1.0F);
        MoonLoot.drop(this, "utsuro_silver_template", 1, 1, 0.5F);
        MoonLoot.drop(this, "tokoyo_feather", 1, 1, 0.5F);
    }
}
