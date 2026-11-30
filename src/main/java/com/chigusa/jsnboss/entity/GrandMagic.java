package com.chigusa.jsnboss.entity;

import com.chigusa.jsnboss.vfx.CircleOptions;
import com.chigusa.jsnboss.vfx.Circles;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * ユグドラシル（世界樹・神樹・精霊）の大魔法。その場（精霊は地上に降りて）で20秒詠唱する。詠唱中も攻撃は通る。
 * 周りの地面を市松模様（1マス3ブロック）に分け、3〜5秒ごとに片方の色のマスへ魔法を撃つ。
 * 波ごとに「空から落ちてくる」と「地面から噴き出す」が代わるがわる来て、狙われるマスの色も入れ替わる。
 * 落ちてくる魔法は空に魔法陣、噴き出す魔法は地面に魔法陣の予告が 1.5 秒出るので、反対の色のマスへ移ればかわせる。
 */
public class GrandMagic {
    public static final int LENGTH = 400;
    private static final double CELL = 3.0;
    private static final int GRID = 4;
    private static final int WARN = 30;
    private static final double SKY = 10.0;

    /** 予告中の1マスぶんの魔法 */
    private record Strike(double x, double y, double z, int at, boolean fromSky) {}

    private final List<Strike> strikes = new ArrayList<>();
    private Vec3 center = Vec3.ZERO;
    private int wave, next;

    /** 落ちてくる魔法・噴き出す魔法の色と、陣の柄 */
    public record Style(Vector3f sky, Vector3f ground, int skyCircle, int groundCircle, ParticleOptions skyBurst, ParticleOptions groundBurst) {}

    public void begin(ServerLevel sl, Vec3 feet, Style style) {
        this.center = feet;
        this.wave = 0;
        this.next = 20;
        this.strikes.clear();
        Circles.grand(sl, feet, style.groundCircle(), 6.0F, LENGTH);
    }

    public boolean active() { return !strikes.isEmpty(); }

    /** 詠唱中の毎 tick。t は詠唱が始まってからの tick */
    public void tick(ServerLevel sl, AbstractBoss boss, int t, Style style, double skip) {
        if (t != next || t > LENGTH - WARN - 10) return;
        boolean fromSky = wave % 2 == 0;
        int parity = wave % 2;                             // 落ちる→噴く→落ちる…で、狙うマスの色も毎回入れ替わる
        wave++;
        next = t + 60 + boss.getRandom().nextInt(41);      // 3〜5秒ごと
        for (int i = -GRID; i <= GRID; i++) {
            for (int j = -GRID; j <= GRID; j++) {
                if (Math.floorMod(i + j, 2) != parity) continue;
                double x = center.x + i * CELL, z = center.z + j * CELL;
                if (Math.hypot(x - boss.getX(), z - boss.getZ()) < skip) continue;     // 自分の足もとは空ける
                double y = boss.groundY(x, center.y + 4, z);
                strikes.add(new Strike(x, y, z, boss.tickCount + WARN, fromSky));
                if (fromSky) {
                    Circles.circle(sl, new Vec3(x, y + SKY, z), style.skyCircle(), 1.3F, WARN + 6, CircleOptions.CHARGE | CircleOptions.SKY);
                    sl.sendParticles(new DustParticleOptions(style.sky(), 1.2F), x, y + 0.15, z, 6, 0.6, 0, 0.6, 0);
                } else {
                    Circles.circle(sl, new Vec3(x, y + 0.06, z), style.groundCircle(), 1.3F, WARN + 6, CircleOptions.CHARGE);
                }
            }
        }
        boss.playSound(fromSky ? SoundEvents.AMETHYST_BLOCK_RESONATE : SoundEvents.ROOTED_DIRT_BREAK, 2.5F, fromSky ? 1.2F : 0.6F);
        boss.playSound(SoundEvents.BELL_RESONATE, 2.0F, fromSky ? 1.4F : 0.8F);
    }

    /** 予告が終わった魔法を当てる（詠唱が終わっても残りは最後まで出す）。毎 tick 呼ぶ */
    public void tickStrikes(ServerLevel sl, AbstractBoss boss, float damage, Style style) {
        if (strikes.isEmpty()) return;
        boolean sound = false;
        for (var it = strikes.iterator(); it.hasNext(); ) {
            Strike s = it.next();
            int left = s.at() - boss.tickCount;
            if (s.fromSky() && left > 0 && left <= 6) {          // 落ちてくる光の筋
                double h = SKY * left / 6.0;
                sl.sendParticles(new DustParticleOptions(style.sky(), 2.0F), s.x(), s.y() + h, s.z(), 3, 0.15, 0.4, 0.15, 0);
            }
            if (left > 0) continue;
            it.remove();
            if (s.fromSky()) {
                sl.sendParticles(style.skyBurst(), s.x(), s.y() + 0.3, s.z(), 8, 0.6, 0.2, 0.6, 0.05);
                sl.sendParticles(new DustParticleOptions(style.sky(), 2.2F), s.x(), s.y() + 0.5, s.z(), 10, 0.7, 0.3, 0.7, 0);
            } else {
                for (int h = 0; h < 4; h++)
                    sl.sendParticles(new DustParticleOptions(style.ground(), 2.0F), s.x(), s.y() + h, s.z(), 4, 0.4, 0.3, 0.4, 0);
                sl.sendParticles(style.groundBurst(), s.x(), s.y() + 1, s.z(), 8, 0.5, 1.0, 0.5, 0.05);
            }
            for (LivingEntity e : boss.inRadius(new Vec3(s.x(), s.y(), s.z()), CELL * 0.62, 3.0)) {
                if (e.hurt(boss.damageSources().mobAttack(boss), damage)) {
                    e.setDeltaMovement(e.getDeltaMovement().x * 0.3, s.fromSky() ? 0.2 : 0.9, e.getDeltaMovement().z * 0.3);
                    e.hurtMarked = true;
                }
            }
            sound = true;
        }
        if (sound) {
            sl.playSound(null, center.x, center.y, center.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 1.0F, 1.5F);
        }
    }

    public void clear() { strikes.clear(); }

    // ---- 形態ごとの見た目
    public static final Style NATURE = new Style(new Vector3f(1.0F, 0.86F, 0.35F), new Vector3f(0.35F, 0.85F, 0.4F),
            Circles.HOLY, Circles.NATURE, ParticleTypes.END_ROD, ParticleTypes.SPORE_BLOSSOM_AIR);
    public static final Style AUTUMN = new Style(new Vector3f(1.0F, 0.55F, 0.2F), new Vector3f(0.75F, 0.3F, 0.15F),
            Circles.FIRE, Circles.EARTH, ParticleTypes.FLAME, ParticleTypes.CRIMSON_SPORE);
    public static final Style DIVINE = new Style(new Vector3f(1.0F, 0.95F, 0.7F), new Vector3f(1.0F, 0.7F, 0.85F),
            Circles.HOLY, Circles.STAR, ParticleTypes.END_ROD, ParticleTypes.CHERRY_LEAVES);
    public static final Style SPIRIT = new Style(new Vector3f(0.55F, 1.0F, 0.85F), new Vector3f(0.7F, 0.6F, 1.0F),
            Circles.STAR, Circles.RUNE, ParticleTypes.END_ROD, ParticleTypes.ENCHANT);
}
