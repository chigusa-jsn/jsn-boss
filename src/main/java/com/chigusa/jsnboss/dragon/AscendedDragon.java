package com.chigusa.jsnboss.dragon;

import com.chigusa.jsnboss.BossConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.boss.EnderDragonPart;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.DragonFireball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.dimension.end.EndDragonFight;
import net.minecraft.world.level.levelgen.feature.SpikeFeature;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.EntityMobGriefingEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 五つ首の終焉竜：終焉の祭壇で「強化版」を選んだときだけ現れる、強くなったエンダードラゴン。
 * バニラのドラゴンそのもの（飛び方・クリスタルでの回復はそのまま）に、HP 4000・3つの形態・技を足す。
 *  第1形態（HP 2/3 まで）：首1本（虚空）。虚空の弾、影のエンダーマン、クリスタルの一部がバリアで守られる
 *  第2形態（1/3 まで）：首3本（＋炎・氷）。炎の息・氷の息。形態が変わるとクリスタルが一部復活
 *  第3形態：首5本（＋雷・星）。落雷の列・星の光。台に降りると「五元の咆哮」
 * 地形は壊さない（突っ込んだときのブロック破壊も止める）。
 * ギミック（第1形態）虚空の裂け目：みんなの近くに裂け目が3つ開き、まわりを吸いこむ。裂け目の中に2秒立つと閉じる。
 *   12秒以内に全部閉じると、ドラゴンが裂け目に引きずりこまれて地面近くで動けなくなる。開いたままだと爆発して回復。
 * ギミック（第2形態）墜落：突撃が黒曜石の柱にぶつかると、ドラゴンが墜落して動けなくなる（柱の陰に隠れて誘う）。
 * ギミック（第3形態）五つの封印石：島に5色の封印石が現れる。石の上に2.5秒立つと、その色の首の技が止まる。
 *   40秒以内に5つとも封印すると墜落して動けなくなる。間に合わないと五元の咆哮と回復。
 * 動けないあいだは受けるダメージ1.5倍。
 */
@EventBusSubscriber(modid = BossConstants.MODID)
public final class AscendedDragon {
    /** プレス（紫の円）の固定ダメージ：ユグドラシルと同じ格6 */
    public static final float PRESS_TRUE_DAMAGE = 50.0F;
    public static final String TAG = "jsnboss_ascended";
    private static final String BARRIER_TAG = "jsnboss_barrier";
    private static final String SHADOW_TAG = "jsnboss_shadow";
    public static final String NAME_KEY = "entity.jsnboss.ascended_dragon";
    public static final float MAX_HP = 4000.0F;
    /** 見た目の大きさ（長さ1.26倍 ≒ 体積2倍） */
    public static final float SIZE = 1.26F;

    private static final Vector3f VOID = new Vector3f(0.75F, 0.35F, 1.0F);
    private static final Vector3f ICE = new Vector3f(0.6F, 0.95F, 1.0F);
    private static final Vector3f STAR = new Vector3f(1.0F, 0.95F, 0.6F);

    /** 次にエンドに現れるドラゴンを強化版にする（祭壇で選んだとき） */
    private static final Map<String, Boolean> PENDING = new HashMap<>();

    /** 形態・技のタイマー（ドラゴンごと） */
    private static final class State {
        int stage = 1;
        int fireball = 80, shadow = 200, breath = 120, thunder = 160, star = 220, roar = 0;
        int breathTick = -1, roarTick = -1;
        Vec3 breathTarget = Vec3.ZERO;
        final List<Vec3[]> starMarks = new ArrayList<>();   // {位置, (爆発するtick,0,0)}
        ServerBossEvent bar;
        // 突撃・プレス
        int move = 200, moveTick = -1;
        boolean press;
        Vec3 moveFrom = Vec3.ZERO, moveTo = Vec3.ZERO, moveDir = Vec3.ZERO;
        double moveLeft, groundY;
        // ギミック
        int gimCd = 600, gimTimer, stun;
        Vec3 stunPos = Vec3.ZERO;
        final List<Vec3> spots = new ArrayList<>();
        final int[] fill = new int[5];
        final boolean[] sealed = new boolean[5];
        boolean stage2Told;
    }

    private static final Map<UUID, State> STATES = new HashMap<>();

    private AscendedDragon() {}

    public static void setPending(ServerLevel level) { PENDING.put(level.dimension().location().toString(), true); }

    public static boolean is(Entity e) {
        return e instanceof EnderDragon && e.getTags().contains(TAG);
    }

    /** クライアントでも分かるように、名前で見分ける */
    public static boolean isClient(Entity e) {
        return e instanceof EnderDragon && e.hasCustomName() && e.getCustomName().getContents() instanceof TranslatableContents tc
                && tc.getKey().equals(NAME_KEY);
    }

    /** 今の形態（体力から決める）：1〜3 */
    public static int stageOf(LivingEntity d) {
        float f = d.getHealth() / d.getMaxHealth();
        return f > 2.0F / 3 ? 1 : f > 1.0F / 3 ? 2 : 3;
    }

    /** ドラゴンの体の前の向き（体の向きから。真ん中の頭が横を向いても変わらない） */
    public static Vec3 forwardOf(EnderDragon d, float partial) {
        float yaw = Mth.rotLerp(partial, d.yRotO, d.getYRot()) * Mth.DEG_TO_RAD;
        return new Vec3(Mth.sin(yaw), 0, -Mth.cos(yaw));
    }

    /** 首の根元（体の前、肩のあたり） */
    public static Vec3 neckBase(EnderDragon d, float partial) {
        EnderDragonPart body = d.body;
        Vec3 b = new Vec3(Mth.lerp(partial, body.xo, body.getX()), Mth.lerp(partial, body.yo, body.getY()), Mth.lerp(partial, body.zo, body.getZ()));
        return b.add(forwardOf(d, partial).scale(2.0)).add(0, 1.2, 0);
    }

    /**
     * 首の位置（サーバーとクライアントで同じ計算）。i=0 が真ん中（バニラの首）、1〜4 が足された首。
     * 足された首は体の前に、内側（1・2）と外側（3・4）に並ぶ。
     */
    public static Vec3 headPos(EnderDragon d, int i, float partial) {
        EnderDragonPart head = d.head;
        if (i == 0) return new Vec3(Mth.lerp(partial, head.xo, head.getX()), Mth.lerp(partial, head.yo, head.getY()), Mth.lerp(partial, head.zo, head.getZ()));
        Vec3 fwd = forwardOf(d, partial);
        Vec3 side = new Vec3(-fwd.z, 0, fwd.x);
        double s = (i == 1 || i == 3) ? -1 : 1;
        double out = i <= 2 ? 2.6 : 5.0, ahead = i <= 2 ? 5.0 : 3.8, up = i <= 2 ? 0.4 : -0.2;
        return neckBase(d, partial).add(fwd.scale(ahead)).add(side.scale(s * out)).add(0, up, 0);
    }

    // ============================================================ 出現
    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (!(event.getEntity() instanceof EnderDragon d) || !(event.getLevel() instanceof ServerLevel sl)) return;
        String key = sl.dimension().location().toString();
        if (!d.getTags().contains(TAG) && Boolean.TRUE.equals(PENDING.remove(key))) {
            d.addTag(TAG);
            d.getAttribute(Attributes.MAX_HEALTH).setBaseValue(MAX_HP);
            d.setHealth(MAX_HP);
            d.setCustomName(Component.translatable(NAME_KEY));
            raiseBarrier(sl);
            sl.players().forEach(p -> p.sendSystemMessage(Component.translatable("message.jsnboss.ascended_dragon_appears")));
        }
    }

    @SubscribeEvent
    public static void onLeave(EntityLeaveLevelEvent event) {
        State st = STATES.remove(event.getEntity().getUUID());
        if (st != null && st.bar != null) st.bar.removeAllPlayers();
    }

    // ============================================================ 地形を壊さない
    @SubscribeEvent
    public static void onGrief(EntityMobGriefingEvent event) {
        Entity e = event.getEntity();
        if (e instanceof EnderDragonPart part) e = part.parentMob;
        if (is(e)) event.setCanGrief(false);
    }

    // ============================================================ 毎tick
    @SubscribeEvent
    public static void onTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof EnderDragon d) || !(d.level() instanceof ServerLevel sl) || !is(d)) return;
        State st = STATES.computeIfAbsent(d.getUUID(), u -> new State());
        updateBar(sl, d, st);
        if (!d.isAlive() || d.getHealth() <= 0) return;

        int stage = stageOf(d);
        if (stage != st.stage) {
            if (stage > st.stage) {
                onStageUp(sl, d, stage);
                st.gimTimer = 0;
                st.gimCd = 400;
                st.spots.clear();
            }
            st.stage = stage;
        }
        if (d.tickCount % 10 == 0) barrierParticles(sl);

        if (tickStun(sl, d, st)) return;
        Player target = sl.getNearestPlayer(d, 160);
        if (target == null || target.isCreative() || target.isSpectator()) return;
        tickGimmick(sl, d, st, stage);

        // ---- 第1形態から突撃、第2形態からプレスも
        if (tickMove(sl, d, st, target, stage)) {
            tickStars(sl, d, st);
            return;
        }

        // ---- 第1形態から：虚空の弾、影のエンダーマン
        if (!sealed(st, 0) && --st.fireball <= 0) {
            st.fireball = stage == 1 ? 90 : 120;
            Vec3 from = headPos(d, 0, 1);
            Vec3 dir = target.getEyePosition().subtract(from);
            DragonFireball fb = new DragonFireball(sl, d, dir.normalize());
            fb.setPos(from.x, from.y, from.z);
            sl.addFreshEntity(fb);
            sl.playSound(null, from.x, from.y, from.z, SoundEvents.ENDER_DRAGON_SHOOT, SoundSource.HOSTILE, 3.0F, 0.8F);
        }
        if (stage == 1 && --st.shadow <= 0) {
            st.shadow = 400;
            int have = sl.getEntitiesOfClass(EnderMan.class, d.getBoundingBox().inflate(160), m -> m.getTags().contains(SHADOW_TAG)).size();
            for (int i = have; i < 3; i++) {
                EnderMan m = EntityType.ENDERMAN.create(sl);
                if (m == null) continue;
                double a = sl.random.nextDouble() * Mth.TWO_PI;
                double x = target.getX() + Math.cos(a) * 6, z = target.getZ() + Math.sin(a) * 6;
                int y = sl.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, (int) x, (int) z);
                if (y <= sl.getMinBuildHeight()) continue;
                m.moveTo(x, y, z, 0, 0);
                m.addTag(SHADOW_TAG);
                m.setTarget(target);
                m.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 60, 0, false, false));
                sl.addFreshEntity(m);
                sl.sendParticles(ParticleTypes.PORTAL, x, y + 1, z, 40, 0.5, 1, 0.5, 0.5);
            }
        }

        // ---- 第2形態から：炎の息（首1）と氷の息（首2）を交互に
        if (stage >= 2) tickBreath(sl, d, st, target);

        // ---- 第3形態：落雷の列（首3）、星の光（首4）、台に降りたら五元の咆哮
        if (stage >= 3) {
            if (!sealed(st, 3) && --st.thunder <= 0) {
                st.thunder = 140;
                thunderLine(sl, d, target);
            }
            if (!sealed(st, 4) && --st.star <= 0) {
                st.star = 200;
                for (Player p : sl.getEntitiesOfClass(Player.class, d.getBoundingBox().inflate(80), p -> !p.isSpectator())) {
                    for (int k = 0; k < 3; k++) {
                        double a = sl.random.nextDouble() * Mth.TWO_PI, r = k == 0 ? 0 : 2 + sl.random.nextDouble() * 4;
                        st.starMarks.add(new Vec3[]{new Vec3(p.getX() + Math.cos(a) * r, p.getY(), p.getZ() + Math.sin(a) * r),
                                new Vec3(d.tickCount + 30, 0, 0)});
                    }
                }
            }
            if (st.roar > 0) st.roar--;
            if (st.roarTick < 0 && st.roar <= 0 && d.getPhaseManager().getCurrentPhase().isSitting()) {
                st.roarTick = 0;
                st.roar = 400;
            }
            if (st.roarTick >= 0) fiveRoar(sl, d, st);
        }
        tickStars(sl, d, st);
    }


    // ============================================================ ギミック
    private static boolean sealed(State st, int head) { return st.gimTimer > 0 && stageOf0(st) == 3 && st.sealed[head]; }

    private static int stageOf0(State st) { return st.stage; }

    private static List<ServerPlayer> fighters(ServerLevel sl, EnderDragon d) {
        List<ServerPlayer> out = new ArrayList<>();
        for (ServerPlayer p : sl.players())
            if (p.isAlive() && !p.isSpectator() && !p.isCreative() && p.distanceToSqr(d) < 160 * 160) out.add(p);
        return out;
    }

    private static void title(ServerLevel sl, EnderDragon d, String t, String sub) {
        for (ServerPlayer p : fighters(sl, d)) com.chigusa.jsnboss.entity.Gimmicks.title(p, t, sub);
    }

    private static void bar(ServerLevel sl, EnderDragon d, String text) {
        for (ServerPlayer p : fighters(sl, d)) p.displayClientMessage(Component.literal(text), true);
    }

    private static boolean inside(Player p, Vec3 c, double r) {
        return p.position().subtract(c).horizontalDistanceSqr() <= r * r && Math.abs(p.getY() - c.y) < 4;
    }

    private static double ground(ServerLevel sl, double x, double z) {
        return sl.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, (int) Math.floor(x), (int) Math.floor(z));
    }

    /** 動けなくする：pos のあたりに降ろして止める */
    private static void stun(ServerLevel sl, EnderDragon d, State st, Vec3 pos, int ticks) {
        st.stun = ticks;
        st.stunPos = pos;
        st.moveTick = -1;
        st.roarTick = -1;
        st.breathTick = -1;
        d.getPhaseManager().setPhase(net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.HOVERING);
        sl.playSound(null, pos.x, pos.y, pos.z, SoundEvents.ENDER_DRAGON_HURT, SoundSource.HOSTILE, 6.0F, 0.5F);
        sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, pos.x, pos.y, pos.z, 1, 0, 0, 0, 0);
    }

    private static boolean tickStun(ServerLevel sl, EnderDragon d, State st) {
        if (st.stun <= 0) return false;
        st.stun--;
        Vec3 dir = forwardOf(d, 1);
        place(d, st.stunPos.add(0, Math.sin(st.stun * 0.3) * 0.1, 0), dir);
        if (st.stun % 5 == 0) {
            Vec3 h = headPos(d, 0, 1);
            sl.sendParticles(ParticleTypes.CRIT, h.x, h.y + 1.5, h.z, 10, 1.0, 0.3, 1.0, 0.1);
            sl.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, d.getX(), d.getY(), d.getZ(), 3, 2, 0.3, 2, 0.01);
        }
        if (st.stun == 0) d.getPhaseManager().setPhase(net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.HOLDING_PATTERN);
        tickStars(sl, d, st);
        return true;
    }

    /** 墜落：柱の、ドラゴンが来た側の地面に落ちる */
    private static void crash(ServerLevel sl, EnderDragon d, State st, Vec3 pillar, int radius) {
        Vec3 back = st.moveDir.multiply(1, 0, 1);
        back = back.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : back.normalize().scale(-(radius + 6));
        double x = pillar.x + back.x, z = pillar.z + back.z;
        double gy = ground(sl, x, z);
        if (gy <= sl.getMinBuildHeight()) gy = 64;
        st.moveTick = -1;
        st.move = 220;
        stun(sl, d, st, new Vec3(x, gy + 1.5, z), 140);
        sl.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, net.minecraft.world.level.block.Blocks.OBSIDIAN.defaultBlockState()),
                pillar.x - back.x * 0.3, d.getY(), pillar.z - back.z * 0.3, 120, 2, 3, 2, 0.3);
        sl.playSound(null, x, gy, z, SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 5.0F, 0.4F);
        title(sl, d, "§a柱にぶつかって墜落した！", "§f終焉竜が動けない。今がチャンス");
    }

    private static void tickGimmick(ServerLevel sl, EnderDragon d, State st, int stage) {
        if (stage == 2 && !st.stage2Told) {
            st.stage2Told = true;
            title(sl, d, "§6墜落", "§f柱の陰に隠れて、突撃を黒曜石の柱にぶつけろ！");
        }
        if (st.gimTimer > 0) {
            st.gimTimer--;
            if (stage == 1) tickRifts(sl, d, st);
            else if (stage == 3) tickSeals(sl, d, st);
            else st.gimTimer = 0;
            return;
        }
        if (stage == 2 || st.moveTick >= 0 || st.roarTick >= 0 || --st.gimCd > 0) return;
        List<ServerPlayer> fs = fighters(sl, d);
        if (fs.isEmpty()) return;
        st.spots.clear();
        java.util.Arrays.fill(st.fill, 0);
        java.util.Arrays.fill(st.sealed, false);
        if (stage == 1) {
            for (int i = 0; i < 3; i++) {
                ServerPlayer p = fs.get(i % fs.size());
                double a = sl.random.nextDouble() * Mth.TWO_PI, r = 5 + sl.random.nextDouble() * 4;
                double x = p.getX() + Math.cos(a) * r, z = p.getZ() + Math.sin(a) * r;
                double gy = ground(sl, x, z);
                if (gy <= sl.getMinBuildHeight() + 1) { x = p.getX(); z = p.getZ(); gy = p.getY(); }
                st.spots.add(new Vec3(x, gy, z));
            }
            st.gimTimer = 240;
            title(sl, d, "§5虚空の裂け目", "§f裂け目の中に立って、3つとも閉じろ！");
        } else {
            double r0 = 20;
            for (int i = 0; i < 5; i++) {
                Vec3 at = null;
                for (double r = r0; r >= 8 && at == null; r -= 4) {
                    double a = i * Mth.TWO_PI / 5 + 0.3;
                    double x = Math.cos(a) * r, z = Math.sin(a) * r, gy = ground(sl, x, z);
                    if (gy > sl.getMinBuildHeight() + 1) at = new Vec3(x, gy, z);
                }
                st.spots.add(at != null ? at : new Vec3(0, ground(sl, 0, 0), 0));
            }
            st.gimTimer = 800;
            title(sl, d, "§d五つの封印石", "§f石の上に立って、5本の首を封じろ！");
        }
        sl.playSound(null, d.getX(), d.getY(), d.getZ(), SoundEvents.END_PORTAL_SPAWN, SoundSource.HOSTILE, 3.0F, 0.6F);
    }

    private static void endGimmick(State st) {
        st.gimTimer = 0;
        st.gimCd = 1200;
        st.spots.clear();
        java.util.Arrays.fill(st.sealed, false);
    }

    private static void tickRifts(ServerLevel sl, EnderDragon d, State st) {
        int open = 0;
        Vec3 last = null;
        for (int i = 0; i < st.spots.size(); i++) {
            Vec3 c = st.spots.get(i);
            if (st.fill[i] >= 40) continue;
            open++;
            last = c;
            if (d.tickCount % 2 == 0) {
                for (int k = 0; k < 16; k++) {
                    double a = k * Mth.TWO_PI / 16 + d.tickCount * 0.15;
                    sl.sendParticles(new DustParticleOptions(VOID, 1.6F), c.x + Math.cos(a) * 2.5, c.y + 0.2, c.z + Math.sin(a) * 2.5, 1, 0, 0, 0, 0);
                }
                sl.sendParticles(ParticleTypes.REVERSE_PORTAL, c.x, c.y + 0.5, c.z, 6, 1.2, 0.3, 1.2, 0.05);
            }
            for (ServerPlayer p : fighters(sl, d)) {
                Vec3 to = c.subtract(p.position()).multiply(1, 0, 1);
                double dist = to.length();
                if (dist < 8 && dist > 0.6) {                         // 吸いこむ
                    Vec3 pull = to.normalize().scale(0.045);
                    p.push(pull.x, 0, pull.z);
                    p.hurtMarked = true;
                }
                if (inside(p, c, 2.5)) {
                    st.fill[i]++;
                    if (d.tickCount % 20 == 0) p.hurt(d.damageSources().magic(), 2.0F);
                }
            }
            if (st.fill[i] >= 40) {
                sl.sendParticles(ParticleTypes.FLASH, c.x, c.y + 1, c.z, 1, 0, 0, 0, 0);
                sl.playSound(null, c.x, c.y, c.z, SoundEvents.END_PORTAL_FRAME_FILL, SoundSource.HOSTILE, 3.0F, 0.8F);
                open--;
            }
        }
        if (st.gimTimer % 20 == 0) bar(sl, d, "§5虚空の裂け目 のこり " + open + "   あと" + st.gimTimer / 20 + "秒");
        if (open == 0) {
            Vec3 at = last != null ? last : st.spots.get(0);
            endGimmick(st);
            stun(sl, d, st, at.add(0, 3, 0), 120);
            title(sl, d, "§a裂け目を閉じた！", "§f終焉竜が引きずりこまれた。今がチャンス");
        } else if (st.gimTimer == 0) {
            for (int i = 0; i < st.spots.size(); i++) {
                if (st.fill[i] >= 40) continue;
                Vec3 c = st.spots.get(i);
                sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, c.x, c.y + 1, c.z, 1, 0, 0, 0, 0);
                hitPlayers(sl, d, c, 6.0, 4.0, 12.0F, null);
                d.heal(100.0F);
            }
            title(sl, d, "§c裂け目が爆発した…", "§f終焉竜の体力が戻った");
            endGimmick(st);
        }
    }

    private static void tickSeals(ServerLevel sl, EnderDragon d, State st) {
        int done = 0;
        for (int i = 0; i < 5 && i < st.spots.size(); i++) {
            Vec3 c = st.spots.get(i);
            if (!st.sealed[i]) {
                for (ServerPlayer p : fighters(sl, d)) if (inside(p, c, 2.0)) { st.fill[i]++; break; }
                if (st.fill[i] >= 50) {
                    st.sealed[i] = true;
                    Vec3 h = headPos(d, i, 1);
                    sl.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, h.x, h.y, h.z, 30, 1, 1, 1, 0.02);
                    sl.playSound(null, c.x, c.y, c.z, SoundEvents.CHAIN_PLACE, SoundSource.HOSTILE, 3.0F, 0.6F);
                }
            }
            if (st.sealed[i]) done++;
            if (d.tickCount % 3 == 0) {
                Vector3f col = colorOf(i);
                for (int k = 0; k < 14; k++) {
                    double a = k * Mth.TWO_PI / 14;
                    sl.sendParticles(new DustParticleOptions(col, st.sealed[i] ? 2.0F : 1.2F), c.x + Math.cos(a) * 2, c.y + 0.2, c.z + Math.sin(a) * 2, 1, 0, 0, 0, 0);
                }
                sl.sendParticles(new DustParticleOptions(col, 2.0F), c.x, c.y + 1 + (d.tickCount % 30) * 0.2, c.z, 2, 0.15, 0.3, 0.15, 0);
                if (st.sealed[i]) {
                    Vec3 h = headPos(d, i, 1);
                    sl.sendParticles(new DustParticleOptions(col, 1.0F), h.x, h.y, h.z, 3, 0.5, 0.5, 0.5, 0);
                }
            }
        }
        if (st.gimTimer % 20 == 0) bar(sl, d, "§d封じた首 " + done + " / 5   あと" + st.gimTimer / 20 + "秒");
        if (done >= 5) {
            endGimmick(st);
            double gy = ground(sl, 0, 0);
            stun(sl, d, st, new Vec3(0, (gy > sl.getMinBuildHeight() ? gy : 64) + 3, 0), 160);
            title(sl, d, "§a五つの首を封じた！", "§f終焉竜が墜落した。今がチャンス");
        } else if (st.gimTimer == 0) {
            d.heal(80.0F * (5 - done));
            st.roarTick = 0;
            st.roar = 400;
            title(sl, d, "§c封印がとけた…", "§f五元の咆哮が来る！");
            endGimmick(st);
        }
    }

    /** 動けないあいだは受けるダメージ1.5倍 */
    @SubscribeEvent
    public static void onIncoming(LivingIncomingDamageEvent event) {
        if (!is(event.getEntity())) return;
        State st = STATES.get(event.getEntity().getUUID());
        if (st != null && st.stun > 0) event.setAmount(event.getAmount() * 1.5F);
    }

    // ============================================================ 形態が上がったとき
    private static void onStageUp(ServerLevel sl, EnderDragon d, int stage) {
        sl.playSound(null, d.getX(), d.getY(), d.getZ(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 6.0F, stage == 2 ? 0.8F : 0.6F);
        for (int i = 1; i <= (stage == 2 ? 2 : 4); i++) {
            Vec3 h = headPos(d, i, 1);
            sl.sendParticles(new DustParticleOptions(stage == 2 ? (i == 1 ? new Vector3f(1, 0.4F, 0.1F) : ICE) : STAR, 3.0F), h.x, h.y, h.z, 60, 1.5, 1.5, 1.5, 0);
            sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, h.x, h.y, h.z, 1, 0, 0, 0, 0);
        }
        // バリアは解けて、こわされたクリスタルが2つ復活
        for (EndCrystal c : sl.getEntitiesOfClass(EndCrystal.class, new AABB(-160, -64, -160, 160, 320, 160), c -> c.getTags().contains(BARRIER_TAG))) {
            c.setInvulnerable(false);
            c.removeTag(BARRIER_TAG);
        }
        reviveCrystals(sl, 2);
        sl.players().forEach(p -> p.sendSystemMessage(Component.translatable("message.jsnboss.ascended_dragon_stage" + stage)));
    }

    /** エンドの柱の上で、クリスタルがなくなった所に n 個まで戻す（ブロックは置かない） */
    private static void reviveCrystals(ServerLevel sl, int n) {
        List<SpikeFeature.EndSpike> spikes = new ArrayList<>(SpikeFeature.getSpikesForLevel(sl));
        java.util.Collections.shuffle(spikes, new java.util.Random(sl.random.nextLong()));
        for (SpikeFeature.EndSpike s : spikes) {
            if (n <= 0) break;
            Vec3 at = new Vec3(s.getCenterX() + 0.5, s.getHeight() + 1, s.getCenterZ() + 0.5);
            if (!sl.getEntitiesOfClass(EndCrystal.class, new AABB(at, at).inflate(2)).isEmpty()) continue;
            if (!sl.getBlockState(BlockPos.containing(at.x, at.y - 1, at.z)).isSolid()) continue;
            EndCrystal c = new EndCrystal(sl, at.x, at.y, at.z);
            c.setShowBottom(false);
            sl.addFreshEntity(c);
            sl.sendParticles(ParticleTypes.END_ROD, at.x, at.y + 1, at.z, 40, 0.6, 1, 0.6, 0.1);
            n--;
        }
    }

    /** 第1形態：クリスタルのうち3つをバリアで守る */
    private static void raiseBarrier(ServerLevel sl) {
        List<EndCrystal> all = sl.getEntitiesOfClass(EndCrystal.class, new AABB(-160, -64, -160, 160, 320, 160));
        java.util.Collections.shuffle(all, new java.util.Random(sl.random.nextLong()));
        for (int i = 0; i < Math.min(3, all.size()); i++) {
            all.get(i).setInvulnerable(true);
            all.get(i).addTag(BARRIER_TAG);
        }
    }

    private static void barrierParticles(ServerLevel sl) {
        for (EndCrystal c : sl.getEntitiesOfClass(EndCrystal.class, new AABB(-160, -64, -160, 160, 320, 160), c -> c.getTags().contains(BARRIER_TAG))) {
            for (int k = 0; k < 12; k++) {
                double a = k * Mth.TWO_PI / 12;
                sl.sendParticles(new DustParticleOptions(VOID, 1.5F), c.getX() + Math.cos(a) * 1.8, c.getY() + 1, c.getZ() + Math.sin(a) * 1.8, 1, 0, 0.6, 0, 0);
            }
        }
    }

    // ============================================================ 炎と氷の息
    private static void tickBreath(ServerLevel sl, EnderDragon d, State st, Player target) {
        if (st.breathTick < 0) {
            if (--st.breath > 0) return;
            st.breath = 110;
            st.breathTick = 0;
            st.breathTarget = target.position();
        }
        int t = st.breathTick++;
        boolean fire = (d.tickCount / 110) % 2 == 0;
        int head = fire ? 1 : 2;
        if (sealed(st, head)) { st.breathTick = -1; return; }
        Vec3 from = headPos(d, head, 1);
        Vec3 to = st.breathTarget.add(0, 1, 0);
        if (t == 0) sl.playSound(null, from.x, from.y, from.z, fire ? SoundEvents.BLAZE_SHOOT : SoundEvents.GLASS_BREAK, SoundSource.HOSTILE, 4.0F, 0.5F);
        if (t >= 10 && t <= 40) {
            Vec3 dir = to.subtract(from);
            for (int i = 0; i < 16; i++) {
                Vec3 at = from.add(dir.scale(sl.random.nextDouble()));
                if (fire) sl.sendParticles(ParticleTypes.FLAME, at.x, at.y, at.z, 2, 0.4, 0.4, 0.4, 0.02);
                else sl.sendParticles(new DustParticleOptions(ICE, 1.8F), at.x, at.y, at.z, 2, 0.4, 0.4, 0.4, 0);
            }
            // 着弾地点のまわり（半径3）
            sl.sendParticles(fire ? ParticleTypes.FLAME : ParticleTypes.SNOWFLAKE, to.x, to.y - 0.8, to.z, 12, 2, 0.2, 2, 0.02);
            if (t % 5 == 0) {
                for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, new AABB(to, to).inflate(3, 2, 3),
                        e -> e instanceof Player p && !p.isSpectator() && !p.isCreative())) {
                    if (e.hurt(d.damageSources().mobAttack(d), 4)) {
                        if (fire) e.igniteForSeconds(4);
                        else {
                            e.setTicksFrozen(Math.min(e.getTicksRequiredToFreeze() + 40, e.getTicksFrozen() + 40));
                            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 2));
                        }
                    }
                }
            }
        }
        if (t >= 44) st.breathTick = -1;
    }

    // ============================================================ 突撃・プレス
    /** 技の途中なら true（そのtickはほかの技を出さない） */
    private static boolean tickMove(ServerLevel sl, EnderDragon d, State st, Player target, int stage) {
        if (st.moveTick < 0) {
            if (--st.move > 0 || st.roarTick >= 0 || d.getPhaseManager().getCurrentPhase().isSitting()) return false;
            if (target.distanceTo(d) > 90) { st.move = 40; return false; }
            int gy = sl.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, target.getBlockX(), target.getBlockZ());
            st.press = stage >= 2 && gy > sl.getMinBuildHeight() && target.onGround() && sl.random.nextBoolean();
            st.groundY = gy;
            st.moveTick = 0;
            st.moveLeft = 0;
            st.moveFrom = d.position();
            st.moveTo = target.position();
            d.getPhaseManager().setPhase(net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.HOVERING);
            sl.playSound(null, d.getX(), d.getY(), d.getZ(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 6.0F, st.press ? 0.6F : 0.9F);
        }
        int t = st.moveTick++;
        boolean done = st.press ? tickPress(sl, d, st, target, t) : tickCharge(sl, d, st, target, t);
        if (done) {
            st.moveTick = -1;
            st.move = stage == 1 ? 260 : stage == 2 ? 220 : 180;
            d.getPhaseManager().setPhase(net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.HOLDING_PATTERN);
        }
        return true;
    }

    /** ドラゴンを pos に置いて dir の方を向かせる（バニラの飛び方より優先） */
    private static void place(EnderDragon d, Vec3 pos, Vec3 dir) {
        d.setPos(pos.x, pos.y, pos.z);
        d.setDeltaMovement(Vec3.ZERO);
        if (dir.horizontalDistanceSqr() > 1e-4) d.setYRot((float) (Mth.atan2(dir.x, -dir.z) * Mth.RAD_TO_DEG));
    }

    private static void hitPlayers(ServerLevel sl, EnderDragon d, Vec3 at, double r, double h, float dmg, Vec3 push) {
        hitPlayers(sl, d, at, r, h, dmg, push, false);
    }

    /** truly：固定ダメージ（防具・エンチャント・耐性などの効果・盾を無視。炎の騎士の蒼炎と同じ種類） */
    private static void hitPlayers(ServerLevel sl, EnderDragon d, Vec3 at, double r, double h, float dmg, Vec3 push, boolean truly) {
        for (Player p : sl.getEntitiesOfClass(Player.class, new AABB(at.x - r, at.y - h, at.z - r, at.x + r, at.y + h, at.z + r),
                p -> !p.isSpectator() && !p.isCreative())) {
            if (p.position().multiply(1, 0, 1).distanceTo(at.multiply(1, 0, 1)) > r) continue;
            if (!p.hurt(truly ? com.chigusa.jsnboss.registry.ModDamageTypes.blueFire(sl, d) : d.damageSources().mobAttack(d), dmg)) continue;
            Vec3 out = push != null ? push : p.position().subtract(at).multiply(1, 0, 1).normalize().scale(1.3).add(0, 0.9, 0);
            p.push(out.x, out.y, out.z);
            p.hurtMarked = true;
        }
    }

    /** 突撃：1.2秒ためて、プレイヤーへ一直線に突っ込む */
    private static boolean tickCharge(ServerLevel sl, EnderDragon d, State st, Player target, int t) {
        Vec3 pos = d.position();
        if (t < 24) {
            Vec3 dir = target.getEyePosition().subtract(pos);
            place(d, st.moveFrom, dir);
            if (t % 3 == 0) {      // 進む道に紫の線（予告）
                Vec3 n = dir.normalize();
                for (int k = 2; k < dir.length(); k += 2) {
                    Vec3 q = pos.add(n.scale(k));
                    sl.sendParticles(new DustParticleOptions(VOID, 2.0F), q.x, q.y, q.z, 1, 0.2, 0.2, 0.2, 0);
                }
            }
            if (t == 23) {
                st.moveDir = dir.normalize();
                st.moveLeft = Math.min(dir.length() + 18, 80);
                sl.playSound(null, pos.x, pos.y, pos.z, SoundEvents.ENDER_DRAGON_FLAP, SoundSource.HOSTILE, 6.0F, 0.6F);
            }
            return false;
        }
        double step = 1.7;
        Vec3 next = pos.add(st.moveDir.scale(step));
        int gy = sl.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, (int) Math.floor(next.x), (int) Math.floor(next.z));
        if (gy > sl.getMinBuildHeight() && next.y < gy + 2) next = new Vec3(next.x, gy + 2, next.z);     // 地面にはもぐらない
        if (stageOf(d) >= 2) {                                    // 墜落：柱にぶつかった
            for (SpikeFeature.EndSpike sp : SpikeFeature.getSpikesForLevel(sl)) {
                double dx = next.x - (sp.getCenterX() + 0.5), dz = next.z - (sp.getCenterZ() + 0.5);
                if (dx * dx + dz * dz < (sp.getRadius() + 3.0) * (sp.getRadius() + 3.0) && next.y < sp.getHeight() + 2) {
                    crash(sl, d, st, new Vec3(sp.getCenterX() + 0.5, 0, sp.getCenterZ() + 0.5), sp.getRadius());
                    return true;
                }
            }
        }
        place(d, next, st.moveDir);
        st.moveLeft -= step;
        Vec3 center = next.add(st.moveDir.scale(3)).add(0, 1, 0);
        sl.sendParticles(ParticleTypes.CLOUD, center.x, center.y, center.z, 6, 1.5, 1, 1.5, 0.05);
        hitPlayers(sl, d, center, 5.0, 4.0, 14.0F, st.moveDir.multiply(1, 0, 1).normalize().scale(1.8).add(0, 0.7, 0));
        return st.moveLeft <= 0 || t > 90;
    }

    /** プレス：プレイヤーの真上に飛んで、影の円の中に落ちてくる */
    private static boolean tickPress(ServerLevel sl, EnderDragon d, State st, Player target, int t) {
        if (t <= 30) st.moveTo = target.position();
        Vec3 above = new Vec3(st.moveTo.x, st.groundY + 16, st.moveTo.z);
        Vec3 face = target.position().subtract(d.position());
        if (t % 3 == 0 && t < 70) {     // 落ちてくる場所に円（予告）
            for (int k = 0; k < 24; k++) {
                double a = k / 24.0 * Mth.TWO_PI;
                sl.sendParticles(new DustParticleOptions(VOID, 2.5F), st.moveTo.x + Math.cos(a) * 7, st.groundY + 0.2, st.moveTo.z + Math.sin(a) * 7, 1, 0, 0, 0, 0);
            }
            sl.sendParticles(ParticleTypes.PORTAL, st.moveTo.x, st.groundY + 0.5, st.moveTo.z, 10, 3, 0.1, 3, 0.2);
        }
        if (t <= 30) {          // 真上へ
            double f = t / 30.0;
            f = f * f * (3 - 2 * f);
            place(d, st.moveFrom.lerp(above, f), face);
            return false;
        }
        if (t <= 48) {          // ためる
            place(d, above.add(0, Math.sin(t * 0.8) * 0.15, 0), face);
            if (t == 48) sl.playSound(null, above.x, above.y, above.z, SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 6.0F, 0.5F);
            return false;
        }
        if (st.moveLeft >= 0 && t > 48 && d.getY() > st.groundY + 1.01) {   // 落ちる
            double y = Math.max(st.groundY + 1, d.getY() - 2.2);
            place(d, new Vec3(above.x, y, above.z), face);
            if (y <= st.groundY + 1) {
                Vec3 at = new Vec3(above.x, st.groundY, above.z);
                hitPlayers(sl, d, at, 7.0, 5.0, PRESS_TRUE_DAMAGE, null, true);   // プレス：格6の固定ダメージ
                sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, at.x, at.y + 1, at.z, 1, 0, 0, 0, 0);
                sl.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, at.x, at.y + 0.5, at.z, 40, 4, 0.3, 4, 0.03);
                sl.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 5.0F, 0.6F);
                sl.playSound(null, at.x, at.y, at.z, SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 3.0F, 0.5F);
                st.moveLeft = -t;      // 着地したtickを覚える
            }
            return false;
        }
        if (st.moveLeft >= 0) st.moveLeft = -t;
        place(d, new Vec3(above.x, st.groundY + 1, above.z), face);
        return t + st.moveLeft > 16;     // 着地して少し止まってから飛び立つ
    }

    // ============================================================ 落雷の列（見た目だけの雷＋ダメージ）
    private static void thunderLine(ServerLevel sl, EnderDragon d, Player target) {
        Vec3 from = headPos(d, 3, 1).multiply(1, 0, 1).add(0, target.getY(), 0);
        Vec3 to = target.position();
        Vec3 dir = to.subtract(from).multiply(1, 0, 1);
        if (dir.lengthSqr() < 1) dir = new Vec3(1, 0, 0);
        dir = dir.normalize();
        for (int k = 0; k < 7; k++) {
            Vec3 at = to.add(dir.scale((k - 3) * 3.0));
            int y = sl.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, (int) Math.floor(at.x), (int) Math.floor(at.z));
            if (y <= sl.getMinBuildHeight()) continue;
            LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(sl);
            if (bolt == null) continue;
            bolt.moveTo(at.x, y, at.z);
            bolt.setVisualOnly(true);
            sl.addFreshEntity(bolt);
            for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, new AABB(at.x - 1.5, y - 1, at.z - 1.5, at.x + 1.5, y + 3, at.z + 1.5),
                    e -> e instanceof Player p && !p.isSpectator() && !p.isCreative())) {
                e.hurt(d.damageSources().lightningBolt(), 8);
            }
        }
    }

    // ============================================================ 星の光（予告の光の柱 → 1.5秒後に落ちる）
    private static void tickStars(ServerLevel sl, EnderDragon d, State st) {
        if (st.starMarks.isEmpty()) return;
        st.starMarks.removeIf(m -> {
            Vec3 at = m[0];
            int when = (int) m[1].x;
            if (d.tickCount < when) {
                if (d.tickCount % 3 == 0) {
                    for (int k = 0; k < 8; k++) {
                        double a = k * Mth.TWO_PI / 8;
                        sl.sendParticles(new DustParticleOptions(STAR, 1.2F), at.x + Math.cos(a) * 2, at.y + 0.2, at.z + Math.sin(a) * 2, 1, 0, 0, 0, 0);
                    }
                    sl.sendParticles(ParticleTypes.END_ROD, at.x, at.y + 10 - (when - d.tickCount) * 0.3, at.z, 1, 0, 0, 0, 0);
                }
                return false;
            }
            sl.sendParticles(ParticleTypes.END_ROD, at.x, at.y + 2, at.z, 60, 0.6, 2, 0.6, 0.1);
            sl.sendParticles(new DustParticleOptions(STAR, 2.5F), at.x, at.y + 1, at.z, 30, 1.5, 0.5, 1.5, 0);
            sl.playSound(null, at.x, at.y, at.z, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.HOSTILE, 3.0F, 0.6F);
            for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(2, 3, 2),
                    e -> e instanceof Player p && !p.isSpectator() && !p.isCreative())) {
                e.hurt(d.damageSources().magic(), 12);
            }
            return true;
        });
    }

    // ============================================================ 五元の咆哮（台に降りたとき）
    private static void fiveRoar(ServerLevel sl, EnderDragon d, State st) {
        int t = st.roarTick++;
        Vec3 c = d.position();
        if (t == 0) {
            sl.playSound(null, c.x, c.y, c.z, SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 8.0F, 0.4F);
            sl.players().forEach(p -> { if (p.distanceToSqr(d) < 64 * 64) p.sendSystemMessage(Component.translatable("message.jsnboss.ascended_dragon_roar")); });
        }
        if (t < 30) {    // ためる：5つの頭が光る
            for (int i = 0; i < 5; i++) {
                Vec3 h = headPos(d, i, 1);
                sl.sendParticles(new DustParticleOptions(colorOf(i), 2.0F), h.x, h.y, h.z, 4, 0.6, 0.6, 0.6, 0);
            }
            return;
        }
        if (t <= 70 && t % 8 == 0) {     // 5回の波：まわり18ブロック
            int kind = ((t - 30) / 8) % 5;
            for (int k = 0; k < 48; k++) {
                double a = k * Mth.TWO_PI / 48, r = 4 + (t - 30) * 0.35;
                sl.sendParticles(new DustParticleOptions(colorOf(kind), 2.5F), c.x + Math.cos(a) * r, c.y + 0.5, c.z + Math.sin(a) * r, 1, 0, 0.3, 0, 0);
            }
            for (Player p : sl.getEntitiesOfClass(Player.class, d.getBoundingBox().inflate(18, 8, 18), p -> !p.isSpectator() && !p.isCreative())) {
                if (!p.hurt(d.damageSources().mobAttack(d), 6)) continue;
                switch (kind) {
                    case 0 -> p.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 20, 1));
                    case 1 -> p.igniteForSeconds(4);
                    case 2 -> p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 2));
                    case 3 -> p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 0));
                    default -> p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40, 0));
                }
            }
        }
        if (t > 72) st.roarTick = -1;
    }

    private static Vector3f colorOf(int head) {
        return switch (head) {
            case 0 -> VOID;
            case 1 -> new Vector3f(1.0F, 0.45F, 0.15F);
            case 2 -> ICE;
            case 3 -> new Vector3f(1.0F, 0.9F, 0.3F);
            default -> STAR;
        };
    }

    // ============================================================ ボスバー（3本）
    private static void updateBar(ServerLevel sl, EnderDragon d, State st) {
        if (st.bar == null) {
            st.bar = new ServerBossEvent(Component.translatable(NAME_KEY), BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.NOTCHED_10);
            st.bar.setDarkenScreen(true);
            st.bar.setCreateWorldFog(true);
        }
        EndDragonFight fight = sl.getDragonFight();
        if (fight != null) fight.dragonEvent.setVisible(false);
        float hp = Math.max(0, d.getHealth()), third = MAX_HP / 3;
        int stage = stageOf(d);
        float prog = d.isAlive() ? Mth.clamp((hp - (3 - stage) * third) / third, 0, 1) : 0;
        st.bar.setProgress(prog);
        BossEvent.BossBarOverlay ov = stage == 1 ? BossEvent.BossBarOverlay.NOTCHED_10 : stage == 2 ? BossEvent.BossBarOverlay.NOTCHED_6 : BossEvent.BossBarOverlay.PROGRESS;
        if (st.bar.getOverlay() != ov) st.bar.setOverlay(ov);
        if (d.tickCount % 20 == 0) {
            for (ServerPlayer p : sl.players()) {
                boolean near = p.distanceToSqr(d) < 192 * 192;
                if (near && !st.bar.getPlayers().contains(p)) st.bar.addPlayer(p);
                else if (!near && st.bar.getPlayers().contains(p)) st.bar.removePlayer(p);
            }
        }
    }

    // ============================================================ 倒したとき
    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof EnderDragon d) || !is(d) || !(d.level() instanceof ServerLevel sl)) return;
        for (EnderMan m : sl.getEntitiesOfClass(EnderMan.class, d.getBoundingBox().inflate(200), m -> m.getTags().contains(SHADOW_TAG))) m.discard();
        for (EndCrystal c : sl.getEntitiesOfClass(EndCrystal.class, new AABB(-160, -64, -160, 160, 320, 160), c -> c.getTags().contains(BARRIER_TAG))) {
            c.setInvulnerable(false);
            c.removeTag(BARRIER_TAG);
        }
        // 五元竜の核と欠片を近くの全員に
        com.chigusa.jsnboss.emblem.EmblemEvents.giveCore(sl, d, "five_dragon");
        // ボス曲のレコードを近くの全員に
        var disc = com.chigusa.jsnboss.registry.ModDiscs.DISCS.get("ascended_dragon");
        if (disc != null) {
            for (ServerPlayer p : sl.players()) {
                if (p.distanceToSqr(d) > 160 * 160) continue;
                ItemStack s = new ItemStack(disc.get());
                if (!p.getInventory().add(s)) p.drop(s, false);
            }
        }
    }

    // ============================================================ 祭壇から呼ぶ
    /**
     * エンドの出口ポータルのまわりにエンドクリスタルを4つ置いて、バニラの再召喚を始める。
     * ascended が true なら、出てくるドラゴンを強化版にする。うまくいかなかったら理由のキーを返す（成功は null）
     */
    public static String summon(ServerLevel sl, boolean ascended) {
        if (sl.dimension() != Level.END) return "message.jsnboss.altar_not_end";
        EndDragonFight fight = sl.getDragonFight();
        if (fight == null) return "message.jsnboss.altar_not_end";
        if (!sl.getDragons().isEmpty()) return "message.jsnboss.altar_dragon_alive";
        if (!fight.hasPreviouslyKilledDragon()) return "message.jsnboss.altar_first_dragon";
        fight.tryRespawn();                  // ポータルの場所を探してもらう（クリスタルがないのでまだ始まらない）
        BlockPos portal = fight.portalLocation;
        if (portal == null) return "message.jsnboss.altar_no_portal";
        BlockPos above = portal.above(1);
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            BlockPos at = above.relative(dir, 3);
            if (!sl.getEntitiesOfClass(EndCrystal.class, new AABB(at)).isEmpty()) continue;
            EndCrystal c = new EndCrystal(sl, at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
            c.setShowBottom(false);
            sl.addFreshEntity(c);
        }
        if (ascended) setPending(sl);
        fight.tryRespawn();
        if (!sl.getDragons().isEmpty() || fight.respawnStage != null) return null;
        PENDING.remove(sl.dimension().location().toString());
        return "message.jsnboss.altar_failed";
    }
}
