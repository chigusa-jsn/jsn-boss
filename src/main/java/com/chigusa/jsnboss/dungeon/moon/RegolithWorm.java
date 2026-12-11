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

/** レゴリスワーム（弱い敵・HP90）。月の砂にもぐって近づき、足元から飛び出して噛む */
public class RegolithWorm extends DungeonMob {
    static final Move BITE = new Move("bite", 16, 20, 0, 2.5, 3, false);
    static final Move BURROW = new Move("burrow", 40, 120, 3, 12, 2, false);
    private static final List<Move> MOVES = List.of(BITE, BURROW);
    private LivingEntity burrowTarget;

    public RegolithWorm(EntityType<? extends Monster> type, Level level) {
        super(type, level, Tier.WEAK, BossEvent.BossBarColor.WHITE);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 90.0).add(Attributes.ARMOR, 6.0).add(Attributes.ATTACK_DAMAGE, 6.0)
                .add(Attributes.MOVEMENT_SPEED, 0.24).add(Attributes.FOLLOW_RANGE, 24.0);
    }

    @Override protected List<Move> moves() { return MOVES; }

    @Override
    protected void tickMove(Move m, int t, LivingEntity target) {
        if (m == BITE) {
            if (t == 6) { hitFront(2.6, 60, 6.0F, 0.3); playSound(SoundEvents.SILVERFISH_HURT, 1.0F, 0.5F); }
        } else if (m == BURROW) {
            if (t == 0) burrowTarget = target;
            if (t < 10 || t > 28) sand(6);
            if (t == 22 && burrowTarget != null && burrowTarget.isAlive()) {         // 相手の足元へ
                double x = burrowTarget.getX() + (random.nextDouble() - 0.5), z = burrowTarget.getZ() + (random.nextDouble() - 0.5);
                teleportTo(x, groundY(x, burrowTarget.getY() + 1, z), z);
            }
            if (t == 28) {
                for (LivingEntity e : hitAround(1.8, 8.0F, 0.2)) launch(e, 0.6);
                playSound(SoundEvents.SAND_BREAK, 1.5F, 0.6F);
            }
        }
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return (current() == BURROW && moveTick() > 10 && moveTick() < 28) || super.isInvulnerableTo(source);
    }

    private void sand(int n) {
        if (level() instanceof ServerLevel sl)
            sl.sendParticles(ParticleTypes.WHITE_ASH, getX(), getY() + 0.2, getZ(), n * 3, 0.6, 0.1, 0.6, 0.02);
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        MoonLoot.drop(this, "silver_sand", 1, 3, 0.8F);
        MoonLoot.drop(this, "moon_silver_grain", 1, 1, 0.25F);
    }
}
