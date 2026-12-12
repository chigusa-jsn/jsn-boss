package com.chigusa.jsnboss.entity;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** ボスのギミックで使う道具（タイトル表示・戦っている人・輪の粒） */
public final class Gimmicks {
    /** まわり r ブロックで戦っている人（生きていて、観戦・クリエイティブでない） */
    public static List<ServerPlayer> fighters(Entity boss, double r) {
        List<ServerPlayer> out = new ArrayList<>();
        if (!(boss.level() instanceof ServerLevel sl)) return out;
        for (ServerPlayer p : sl.players())
            if (p.isAlive() && !p.isSpectator() && !p.isCreative() && p.distanceToSqr(boss) < r * r) out.add(p);
        return out;
    }

    /** まわり64ブロックの全員に、画面の真ん中の大きな文字 */
    public static void title(Entity boss, String title, String sub) {
        if (!(boss.level() instanceof ServerLevel sl)) return;
        for (ServerPlayer p : sl.players()) if (p.distanceToSqr(boss) < 64 * 64) title(p, title, sub);
    }

    public static void title(ServerPlayer p, String title, String sub) {
        p.connection.send(new ClientboundSetTitlesAnimationPacket(5, 45, 12));
        p.connection.send(new ClientboundSetTitleTextPacket(Component.literal(title)));
        p.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal(sub)));
    }

    /** 地面に輪（粒） */
    public static void ring(ServerLevel sl, Vec3 c, double r, ParticleOptions p, int n) {
        for (int i = 0; i < n; i++) {
            double a = i * Math.PI * 2 / n;
            sl.sendParticles(p, c.x + Math.cos(a) * r, c.y + 0.15, c.z + Math.sin(a) * r, 1, 0, 0, 0, 0);
        }
    }

    /** 横の距離 r 以内・高さの差 4 以内 */
    public static boolean inside(Entity e, Vec3 c, double r) {
        double dx = e.getX() - c.x, dz = e.getZ() - c.z;
        return dx * dx + dz * dz <= r * r && Math.abs(e.getY() - c.y) < 4;
    }

    private Gimmicks() {}

    /** ギミック用の置きものを、地面の上に置く */
    public static com.chigusa.jsnboss.dungeon.GimmickPart part(AbstractBoss boss, net.minecraft.world.entity.EntityType<com.chigusa.jsnboss.dungeon.GimmickPart> type,
                                                               double x, double yHint, double z, int tag) {
        if (!(boss.level() instanceof ServerLevel sl)) return null;
        var p = type.create(sl);
        if (p == null) return null;
        p.moveTo(x, boss.groundY(x, yHint + 3, z), z, sl.random.nextFloat() * 360, 0);
        p.setOwner(boss);
        p.tag = tag;
        sl.addFreshEntity(p);
        return p;
    }

    /** 生きているものだけ返す（いなくなったものはリストから消す） */
    public static List<Entity> alive(ServerLevel sl, List<java.util.UUID> ids) {
        List<Entity> out = new ArrayList<>();
        ids.removeIf(u -> { Entity e = sl.getEntity(u); if (e == null || !e.isAlive()) return true; out.add(e); return false; });
        return out;
    }

    /** まわりの全員に、画面下の小さな文字 */
    public static void bar(Entity boss, double r, String text) {
        for (ServerPlayer p : fighters(boss, r)) p.displayClientMessage(Component.literal(text), true);
    }

    /** a から b へ、点々の線 */
    public static void line(ServerLevel sl, Vec3 a, Vec3 b, ParticleOptions p, double step) {
        int n = Math.max(1, (int) (a.distanceTo(b) / step));
        for (int i = 0; i <= n; i++) {
            Vec3 q = a.lerp(b, i / (double) n);
            sl.sendParticles(p, q.x, q.y, q.z, 1, 0, 0, 0, 0);
        }
    }

    /** 戦っている人たちの真ん中（いなければ boss の位置） */
    public static Vec3 center(Entity boss, double r) {
        List<ServerPlayer> fs = fighters(boss, r);
        if (fs.isEmpty()) return boss.position();
        Vec3 sum = Vec3.ZERO;
        for (ServerPlayer p : fs) sum = sum.add(p.position());
        return sum.scale(1.0 / fs.size());
    }
}
