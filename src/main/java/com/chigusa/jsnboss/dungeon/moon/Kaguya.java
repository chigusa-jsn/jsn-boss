package com.chigusa.jsnboss.dungeon.moon;

import com.chigusa.jsnboss.dungeon.DungeonMob;
import com.chigusa.jsnboss.entity.BoulderEntity;
import com.chigusa.jsnboss.entity.FeatherShotEntity;
import com.chigusa.jsnboss.entity.LightSwordEntity;
import com.chigusa.jsnboss.entity.LightningMarkEntity;
import com.chigusa.jsnboss.registry.ModDungeon;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * かぐや姫（ボス・HP4000＝1000×4本）。大きな月の都の祭壇に月の光珠を捧げると降りてくる。
 *  1本目：光る竹さがし（2回）　2本目：五つの難題（2回）　3本目：月の迎え（2回）　4本目：3つがランダムに次々
 *  ふつうの技：光の竹（足もとから光の槍）・月の光線・羽衣の舞（羽根を撒く）・扇の風
 */
public class Kaguya extends DungeonMob {
    static final Move BAMBOO = new Move("bamboo", 32, 70, 0, 24, 3, true);
    static final Move BEAM = new Move("beam", 44, 90, 3, 24, 3, true);
    static final Move DANCE = new Move("dance", 60, 140, 0, 20, 2, false);
    static final Move FAN = new Move("fan", 20, 40, 0, 5, 3, false);
    /** ギミック用（技としては選ばれない） */
    static final Move STUN = new Move("stun", 100, 0, 99, 0, 0, false);
    static final Move PRAY = new Move("pray", 60, 0, 99, 0, 0, false);
    private static final List<Move> MOVES = List.of(BAMBOO, BEAM, DANCE, FAN, STUN, PRAY);
    private static final float BAR = 1000.0F;

    private enum G { NONE, BAMBOO, TREASURE, ENVOY }

    private G gimmick = G.NONE;
    private int gTicks, stun, randomCd = 200, idle;
    private int done;               // どの段階のギミックをもうやったか（ビット）
    private int wanted = -1;
    private final List<UUID> parts = new ArrayList<>();
    private BlockPos home;
    private Vec3 beamDir = Vec3.ZERO;

    public Kaguya(EntityType<? extends Monster> type, Level level) {
        super(type, level, Tier.MID, BossEvent.BossBarColor.PURPLE);
        this.xpReward = 500;
        setNoGravity(true);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 4000.0).add(Attributes.ARMOR, 14.0).add(Attributes.ARMOR_TOUGHNESS, 6.0)
                .add(Attributes.ATTACK_DAMAGE, 16.0).add(Attributes.MOVEMENT_SPEED, 0.3).add(Attributes.FLYING_SPEED, 0.3)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0).add(Attributes.FOLLOW_RANGE, 48.0);
    }

    @Override protected boolean flying() { return true; }
    @Override protected double hoverHeight() { return 3.5; }
    @Override protected double keepDistance() { return 8.0; }
    @Override protected List<Move> moves() { return MOVES; }

    // ============================================================ ボスバー（1000×4本）
    private int bar() { return Mth.clamp(5 - (int) Math.ceil(getHealth() / BAR), 1, 4); }

    @Override
    protected float bossBarProgress() {
        return Mth.clamp((getHealth() - (4 - bar()) * BAR) / BAR, 0.0F, 1.0F);
    }

    @Override
    protected int bossBarsLeft() { return isAlive() ? 4 - bar() : 0; }

    // ============================================================ ダメージ
    @Override
    protected boolean isInvulnerableNow() {
        return gimmick == G.BAMBOO || gimmick == G.TREASURE;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (stun > 0) amount *= 1.5F;                                   // 気絶中は大ダメージ
        return super.hurt(source, amount);
    }

    // ============================================================ 毎tick
    @Override
    protected void bossAiStep() {
        if (home == null) {
            long a = getPersistentData().getLong("jsn_altar");
            home = a != 0 ? BlockPos.of(a).above(2) : blockPosition();
        }
        if (!(level() instanceof ServerLevel sl)) return;
        // だれもいなくなったら帰る（祭壇に光珠を捧げればまた来る）
        if (sl.getNearestPlayer(this, 48) == null) {
            if (++idle > 1200) { clearParts(); discard(); return; }
        } else idle = 0;

        if (gimmick == G.BAMBOO || gimmick == G.TREASURE) {
            setDeltaMovement(getDeltaMovement().scale(0.6));
            tickGimmick(sl);
            return;
        }
        if (gimmick == G.ENVOY) tickGimmick(sl);
        if (stun > 0) {
            stun--;
            setDeltaMovement(getDeltaMovement().scale(0.5).add(0, -0.02, 0));
            return;
        }
        if (gimmick == G.NONE && current() == null && checkGimmicks(sl)) return;
        // 祭壇から離れすぎない
        if (position().distanceTo(Vec3.atCenterOf(home)) > 36) {
            setDeltaMovement(Vec3.atCenterOf(home).subtract(position()).normalize().scale(0.6));
            setTarget(null);
        }
        super.bossAiStep();
    }

    private boolean checkGimmicks(ServerLevel sl) {
        float h = getHealth();
        if (bit(0, h <= 3800)) { startBamboo(sl, 10); return true; }
        if (bit(1, h <= 3300)) { startBamboo(sl, 10); return true; }
        if (bit(2, h <= 2950)) { startTreasure(sl); return true; }
        if (bit(3, h <= 2400)) { startTreasure(sl); return true; }
        if (bit(4, h <= 1950)) { startEnvoy(sl, 3); return true; }
        if (bit(5, h <= 1400)) { startEnvoy(sl, 3); return true; }
        if (h <= 1000) {                                                // ラスト1本：3つがランダムに
            if (bit(6, true)) titleAll(sl, "§d満ちる月", "§fすべての難題が、あなたを試す");
            if (--randomCd <= 0) {
                randomCd = 260;
                switch (random.nextInt(3)) {
                    case 0 -> startBamboo(sl, 8);
                    case 1 -> startTreasure(sl);
                    default -> startEnvoy(sl, 2);
                }
                return true;
            }
        }
        return false;
    }

    /** まだやっていなくて cond なら、やったことにして true */
    private boolean bit(int i, boolean cond) {
        if (!cond || (done & (1 << i)) != 0) return false;
        done |= 1 << i;
        return true;
    }

    private void tickGimmick(ServerLevel sl) {
        gTicks--;
        if (gimmick == G.BAMBOO) {
            if (gTicks <= 0) endBamboo(sl, null);
        } else if (gimmick == G.TREASURE) {
            if (tickCount % 4 == 0) sl.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 1.2, getZ(), 3, 1.2, 1.2, 1.2, 0.01);
            if (gTicks <= 0) {
                for (Entity e : alive(sl)) if (e instanceof KaguyaTreasure t) counter(sl, t.kind);
                endTreasure(sl, false);
            }
        } else if (gimmick == G.ENVOY) {
            if (gTicks <= 0 || alive(sl).isEmpty()) { clearParts(); gimmick = G.NONE; }
        }
    }

    private List<Entity> alive(ServerLevel sl) {
        List<Entity> out = new ArrayList<>();
        for (UUID u : parts) {
            Entity e = sl.getEntity(u);
            if (e != null && e.isAlive()) out.add(e);
        }
        return out;
    }

    private void clearParts() {
        if (level() instanceof ServerLevel sl) for (Entity e : alive(sl)) e.discard();
        parts.clear();
    }

    private <T extends KaguyaPart> T part(ServerLevel sl, EntityType<T> type, double x, double y, double z) {
        T p = type.create(sl);
        if (p == null) return null;
        p.moveTo(x, y, z, random.nextFloat() * 360, 0);
        p.setOwner(this);
        sl.addFreshEntity(p);
        parts.add(p.getUUID());
        return p;
    }

    private void titleAll(ServerLevel sl, String title, String sub) {
        for (ServerPlayer p : sl.players()) {
            if (p.distanceToSqr(this) > 64 * 64) continue;
            p.connection.send(new ClientboundSetTitlesAnimationPacket(5, 50, 15));
            p.connection.send(new ClientboundSetTitleTextPacket(Component.literal(title)));
            p.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal(sub)));
        }
    }

    private List<ServerPlayer> fighters(ServerLevel sl) {
        List<ServerPlayer> out = new ArrayList<>();
        for (ServerPlayer p : sl.players())
            if (!p.isSpectator() && !p.isCreative() && p.distanceToSqr(this) < 40 * 40) out.add(p);
        return out;
    }

    // ============================================================ 光る竹さがし
    private void startBamboo(ServerLevel sl, int n) {
        clearParts();
        gimmick = G.BAMBOO;
        gTicks = 600;
        titleAll(sl, "§a光る竹さがし", "§f「さがしてごらんなさい」 本物の竹を切って！");
        sl.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 1, getZ(), 60, 0.6, 1.2, 0.6, 0.1);
        playSound(SoundEvents.ILLUSIONER_MIRROR_MOVE, 2.0F, 1.2F);
        int real = random.nextInt(n);
        Vec3 c = Vec3.atCenterOf(home);
        for (int i = 0; i < n; i++) {
            double a = i * Math.PI * 2 / n + random.nextDouble() * 0.4, r = 6 + random.nextDouble() * 8;
            double x = c.x + Math.cos(a) * r, z = c.z + Math.sin(a) * r;
            int y = sl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(x), Mth.floor(z));
            KaguyaBamboo b = part(sl, ModDungeon.KAGUYA_BAMBOO.get(), x, y, z);
            if (b != null) b.real = i == real;
        }
        setInvisible(true);
        moveTo(c.x, c.y + 12, c.z);
    }

    void bambooBroken(KaguyaBamboo b) {
        if (!(level() instanceof ServerLevel sl) || gimmick != G.BAMBOO) return;
        if (b.real) {
            endBamboo(sl, b.position());
        } else {                                                        // ニセ物：敵が出てくる
            boolean ghost = random.nextBoolean();
            var type = ghost ? ModDungeon.MOON_GHOST.get() : ModDungeon.RABBIT_SOLDIER.get();
            var m = type.create(sl);
            if (m != null) {
                m.moveTo(b.getX(), b.getY() + (ghost ? 1 : 0), b.getZ(), 0, 0);
                m.addTag(NATURAL_TAG);
                sl.addFreshEntity(m);
            }
            sl.sendParticles(ParticleTypes.SMOKE, b.getX(), b.getY() + 1, b.getZ(), 20, 0.3, 1, 0.3, 0.02);
            playSound(SoundEvents.BAMBOO_BREAK, 1.5F, 0.6F);
        }
    }

    private void endBamboo(ServerLevel sl, Vec3 found) {
        clearParts();
        gimmick = G.NONE;
        setInvisible(false);
        if (found != null) {
            moveTo(found.x, found.y + 0.5, found.z);
            titleAll(sl, "§e見つかってしまいました", "§f今がチャンス！");
            setHealth(Math.max(1, getHealth() - 120));
            stun(sl);
        } else {
            Vec3 c = Vec3.atCenterOf(home);
            moveTo(c.x, c.y + 4, c.z);
            titleAll(sl, "§c見つけられませんでしたね", "");
            for (ServerPlayer p : fighters(sl)) spears(sl, p.getX(), p.getY(), p.getZ(), 14.0F);
        }
    }

    private void stun(ServerLevel sl) {
        stun = 100;
        triggerAnim("main", "stun");
        sl.sendParticles(ParticleTypes.FLASH, getX(), getY() + 1, getZ(), 1, 0, 0, 0, 0);
        playSound(SoundEvents.AMETHYST_CLUSTER_BREAK, 2.0F, 0.6F);
    }

    // ============================================================ 五つの難題
    private void startTreasure(ServerLevel sl) {
        clearParts();
        gimmick = G.TREASURE;
        gTicks = 800;
        wanted = random.nextInt(5);
        triggerAnim("main", "pray");
        titleAll(sl, "§d五つの難題", "§f「" + KaguyaTreasure.NAMES[wanted] + "を持ってきて」 本物を壊して！");
        playSound(SoundEvents.BEACON_POWER_SELECT, 2.0F, 1.4F);
        List<EntityType<? extends KaguyaTreasure>> types = List.of(ModDungeon.TREASURE_BOWL.get(), ModDungeon.TREASURE_BRANCH.get(),
                ModDungeon.TREASURE_ROBE.get(), ModDungeon.TREASURE_JEWEL.get(), ModDungeon.TREASURE_SHELL.get());
        int off = random.nextInt(5);                                     // 並びは毎回入れ替わる
        Vec3 c = Vec3.atCenterOf(home);
        for (int i = 0; i < 5; i++) {
            double a = (i + off) * Math.PI * 2 / 5;
            double x = c.x + Math.cos(a) * 8, z = c.z + Math.sin(a) * 8;
            int y = sl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(x), Mth.floor(z));
            part(sl, types.get(i), x, y + 1.5, z);
        }
        moveTo(c.x, c.y + 3, c.z);
    }

    void treasureBroken(KaguyaTreasure t) {
        if (!(level() instanceof ServerLevel sl) || gimmick != G.TREASURE) return;
        if (t.kind == wanted) {
            titleAll(sl, "§e本物でした", "§f結界が解けた！");
            endTreasure(sl, true);
        } else {
            titleAll(sl, "§cちがいます…", "§f「" + KaguyaTreasure.NAMES[wanted] + "を持ってきて」");
            counter(sl, t.kind);
        }
    }

    private void endTreasure(ServerLevel sl, boolean ok) {
        clearParts();
        gimmick = G.NONE;
        wanted = -1;
        if (ok) stun(sl);
    }

    /** まちがった宝の反撃 */
    private void counter(ServerLevel sl, int kind) {
        for (ServerPlayer p : fighters(sl)) {
            switch (kind) {
                case 0 -> { for (int i = 0; i < 3; i++) BoulderEntity.drop(this, p.getX() + random.nextGaussian(), p.getZ() + random.nextGaussian(), 14, 14.0F); }
                case 1 -> spears(sl, p.getX(), p.getY(), p.getZ(), 14.0F);
                case 2 -> {
                    p.igniteForSeconds(6);
                    damage(p, 8.0F, 0);
                    sl.sendParticles(ParticleTypes.FLAME, p.getX(), p.getY() + 1, p.getZ(), 40, 0.6, 1, 0.6, 0.05);
                }
                case 3 -> LightningMarkEntity.spawn(this, p.getX(), p.getZ(), 20, 16.0F);
                default -> {
                    if (damage(p, 8.0F, 0)) {
                        Vec3 away = p.position().subtract(position()).multiply(1, 0, 1).normalize().scale(1.4);
                        p.setDeltaMovement(away.x, 1.0, away.z);
                        p.hurtMarked = true;
                    }
                    sl.sendParticles(ParticleTypes.CLOUD, p.getX(), p.getY() + 0.5, p.getZ(), 30, 0.6, 0.3, 0.6, 0.1);
                }
            }
        }
        playSound(SoundEvents.EVOKER_CAST_SPELL, 2.0F, 0.8F);
    }

    // ============================================================ 月の迎え
    private void startEnvoy(ServerLevel sl, int n) {
        clearParts();
        gimmick = G.ENVOY;
        gTicks = 600;
        titleAll(sl, "§b月の迎え", "§f使者が地面に着く前に倒して！");
        playSound(SoundEvents.BEACON_ACTIVATE, 2.0F, 0.6F);
        Vec3 c = Vec3.atCenterOf(home);
        for (int i = 0; i < n; i++) {
            double a = i * Math.PI * 2 / n + random.nextDouble();
            double x = c.x + Math.cos(a) * 10, z = c.z + Math.sin(a) * 10;
            int y = sl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(x), Mth.floor(z));
            MoonEnvoy e = ModDungeon.MOON_ENVOY.get().create(sl);
            if (e == null) continue;
            e.setGround(y);
            e.moveTo(x, y + 18, z, 0, 0);
            e.setOwner(this);
            sl.addFreshEntity(e);
            parts.add(e.getUUID());
        }
    }

    void envoyLanded(MoonEnvoy e) {
        if (!(level() instanceof ServerLevel sl)) return;
        heal(300.0F);
        titleAll(sl, "§c使者が降り立った", "§fかぐや姫の体力が回復した…");
        sl.sendParticles(ParticleTypes.HEART, getX(), getY() + 2, getZ(), 10, 0.6, 0.6, 0.6, 0);
        playSound(SoundEvents.BEACON_POWER_SELECT, 2.0F, 1.8F);
    }

    void envoyKilled(MoonEnvoy e) {
        playSound(SoundEvents.AMETHYST_BLOCK_BREAK, 1.5F, 1.2F);
    }

    // ============================================================ ふつうの技
    private void spears(ServerLevel sl, double x, double y, double z, float dmg) {
        LightSwordEntity.spawnSpear(this, x, groundY(x, y + 1, z), z, 16, dmg);
        for (int i = 0; i < 4; i++) {
            double a = i * Math.PI / 2 + random.nextDouble(), r = 2.2;
            double px = x + Math.cos(a) * r, pz = z + Math.sin(a) * r;
            LightSwordEntity.spawnSpear(this, px, groundY(px, y + 1, pz), pz, 22, dmg);
        }
    }

    @Override
    protected void tickMove(Move m, int t, LivingEntity target) {
        if (!(level() instanceof ServerLevel sl)) return;
        if (m == BAMBOO) {
            if (t == 16) {
                for (ServerPlayer p : fighters(sl)) spears(sl, p.getX(), p.getY(), p.getZ(), 13.0F);
                playSound(SoundEvents.BAMBOO_PLACE, 2.0F, 0.6F);
            }
        } else if (m == BEAM) {
            if (t < 16) {
                if (target != null) beamDir = target.position().add(0, 1, 0).subtract(eyePos()).normalize();
                sl.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 1.5, getZ(), 4, 0.5, 0.5, 0.5, 0.05);
                if (t == 0) playSound(SoundEvents.BEACON_AMBIENT, 2.0F, 1.6F);
            } else if (t <= 40) {
                if (target != null && t < 30) {                         // ゆっくり追いかける
                    Vec3 want = target.position().add(0, 1, 0).subtract(eyePos()).normalize();
                    beamDir = beamDir.add(want.subtract(beamDir).scale(0.06)).normalize();
                }
                Vec3 from = eyePos();
                for (int i = 1; i <= 24; i += 2) {
                    Vec3 p = from.add(beamDir.scale(i));
                    sl.sendParticles(ParticleTypes.END_ROD, p.x, p.y, p.z, 1, 0.05, 0.05, 0.05, 0);
                }
                if (t % 4 == 0) {
                    for (ServerPlayer p : fighters(sl)) {
                        Vec3 to = p.position().add(0, 1, 0).subtract(from);
                        double along = to.dot(beamDir);
                        if (along < 0 || along > 24) continue;
                        if (to.subtract(beamDir.scale(along)).length() < 1.4) damage(p, 7.0F, 0.2);
                    }
                }
                if (t == 16) playSound(SoundEvents.BEACON_POWER_SELECT, 2.0F, 2.0F);
            }
        } else if (m == DANCE) {
            Vec3 c = Vec3.atCenterOf(home);
            double a = t * 0.12;
            Vec3 goal = new Vec3(c.x + Math.cos(a) * 9, c.y + 5, c.z + Math.sin(a) * 9);
            setDeltaMovement(goal.subtract(position()).scale(0.2));
            if (t % 6 == 0) {
                List<ServerPlayer> fs = fighters(sl);
                if (!fs.isEmpty()) {
                    ServerPlayer p = fs.get(random.nextInt(fs.size()));
                    Vec3 d = p.position().add(0, 1, 0).subtract(eyePos()).normalize();
                    FeatherShotEntity.shoot(this, eyePos(), d.scale(0.8), 8.0F);
                }
                playSound(SoundEvents.PHANTOM_FLAP, 1.0F, 1.6F);
            }
        } else if (m == FAN) {
            if (t == 9) {
                for (LivingEntity e : hitFront(5.0, 70, 12.0F, 2.0)) launch(e, 0.5);
                sl.sendParticles(ParticleTypes.CLOUD, getX(), getY() + 1, getZ(), 30, 2, 0.5, 2, 0.1);
                playSound(SoundEvents.PHANTOM_FLAP, 2.0F, 0.8F);
            }
        }
    }

    @Override
    protected void clientTick() {
        if (isInvisible()) return;
        if (random.nextInt(2) == 0) level().addParticle(ParticleTypes.END_ROD, getRandomX(1.0), getY() + random.nextDouble() * 2.5, getRandomZ(1.0), 0, -0.01, 0);
    }

    // ============================================================ 倒れる
    @Override
    public void die(DamageSource source) {
        clearParts();
        setInvisible(false);
        super.die(source);
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        MoonLoot.drop(this, "star_crystal", 3, 5, 1.0F);
        MoonLoot.drop(this, "star_core", 1, 2, 1.0F);
        MoonLoot.drop(this, "moon_core", 2, 3, 1.0F);
        MoonLoot.drop(this, "eternal_dew", 2, 4, 1.0F);
        MoonLoot.drop(this, "moonlight_drop", 5, 8, 1.0F);
        MoonLoot.drop(this, "moon_crystal", 3, 5, 1.0F);
        MoonLoot.drop(this, "moon_folding_screen", 1, 1, 1.0F);
        MoonLoot.drop(this, "moon_bamboo_lantern", 2, 4, 1.0F);
    }

    // ============================================================ 保存
    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("KaguyaDone", done);
        if (home != null) tag.putLong("KaguyaHome", home.asLong());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        done = tag.getInt("KaguyaDone");
        if (tag.contains("KaguyaHome")) home = BlockPos.of(tag.getLong("KaguyaHome"));
        setInvisible(false);
    }
}
