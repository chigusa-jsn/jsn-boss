package com.chigusa.jsnboss.registry;

import com.chigusa.jsnboss.BossConstants;
import com.chigusa.jsnboss.entity.FireKnightEntity;
import com.chigusa.jsnboss.entity.FirePillarEntity;
import com.chigusa.jsnboss.entity.FlameSlashEntity;
import com.chigusa.jsnboss.entity.FrostFieldEntity;
import com.chigusa.jsnboss.entity.IceSpearEntity;
import com.chigusa.jsnboss.entity.IceSpikeEntity;
import com.chigusa.jsnboss.entity.IceWitchEntity;
import com.chigusa.jsnboss.entity.GraveHandEntity;
import com.chigusa.jsnboss.entity.ShockwaveEntity;
import com.chigusa.jsnboss.entity.ZombieKingEntity;
import com.chigusa.jsnboss.entity.DarkMageEntity;
import com.chigusa.jsnboss.entity.DarkOrbEntity;
import com.chigusa.jsnboss.entity.BladeDragonEntity;
import com.chigusa.jsnboss.entity.BladeSpikeEntity;
import com.chigusa.jsnboss.entity.FlyingSwordEntity;
import com.chigusa.jsnboss.entity.FoxfireEntity;
import com.chigusa.jsnboss.entity.LightPillarEntity;
import com.chigusa.jsnboss.entity.LightSwordEntity;
import com.chigusa.jsnboss.entity.WhiteFoxEntity;
import com.chigusa.jsnboss.entity.TornadoEntity;
import com.chigusa.jsnboss.entity.BlackHoleEntity;
import com.chigusa.jsnboss.entity.BoulderEntity;
import com.chigusa.jsnboss.entity.ChainBlastEntity;
import com.chigusa.jsnboss.entity.CreeperMotherEntity;
import com.chigusa.jsnboss.entity.MineEntity;
import com.chigusa.jsnboss.entity.DroneShotEntity;
import com.chigusa.jsnboss.entity.EnderSentinelEntity;
import com.chigusa.jsnboss.entity.FallenValkyrieEntity;
import com.chigusa.jsnboss.entity.FeatherShotEntity;
import com.chigusa.jsnboss.entity.FenrirEntity;
import com.chigusa.jsnboss.entity.GoldenFruitEntity;
import com.chigusa.jsnboss.entity.YggdrasilEntity;
import com.chigusa.jsnboss.entity.IronSpiderEntity;
import com.chigusa.jsnboss.entity.MissileEntity;
import com.chigusa.jsnboss.entity.FissureEntity;
import com.chigusa.jsnboss.entity.GroundBoltEntity;
import com.chigusa.jsnboss.entity.RockGiantEntity;
import com.chigusa.jsnboss.entity.RockPillarEntity;
import com.chigusa.jsnboss.entity.LightningMarkEntity;
import com.chigusa.jsnboss.entity.ThunderLionEntity;
import com.chigusa.jsnboss.entity.WindBladeEntity;
import com.chigusa.jsnboss.entity.WindCatEntity;
import com.chigusa.jsnboss.entity.KnightFireballEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(Registries.ENTITY_TYPE, BossConstants.MODID);

    /** 幅1.6 × 高さ3.5ブロック */
    public static final DeferredHolder<EntityType<?>, EntityType<FireKnightEntity>> FIRE_KNIGHT =
            ENTITY_TYPES.register("fire_knight", () -> EntityType.Builder.of(FireKnightEntity::new, MobCategory.MONSTER)
                    .sized(1.6F, 3.5F).fireImmune().clientTrackingRange(10).build("fire_knight"));

    public static final DeferredHolder<EntityType<?>, EntityType<KnightFireballEntity>> KNIGHT_FIREBALL =
            ENTITY_TYPES.register("knight_fireball", () -> EntityType.Builder.<KnightFireballEntity>of(KnightFireballEntity::new, MobCategory.MISC)
                    .sized(0.8F, 0.8F).clientTrackingRange(6).updateInterval(1).noSave().build("knight_fireball"));

    public static final DeferredHolder<EntityType<?>, EntityType<FlameSlashEntity>> FLAME_SLASH =
            ENTITY_TYPES.register("flame_slash", () -> EntityType.Builder.<FlameSlashEntity>of(FlameSlashEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F).clientTrackingRange(6).updateInterval(1).noSave().build("flame_slash"));

    public static final DeferredHolder<EntityType<?>, EntityType<FirePillarEntity>> FIRE_PILLAR =
            ENTITY_TYPES.register("fire_pillar", () -> EntityType.Builder.<FirePillarEntity>of(FirePillarEntity::new, MobCategory.MISC)
                    .sized(1.0F, 1.0F).clientTrackingRange(8).noSave().build("fire_pillar"));

    // ------------------------------------------------------------ 氷の魔女
    /** 幅1.2 × 高さ3.1ブロック */
    public static final DeferredHolder<EntityType<?>, EntityType<IceWitchEntity>> ICE_WITCH =
            ENTITY_TYPES.register("ice_witch", () -> EntityType.Builder.<IceWitchEntity>of(IceWitchEntity::new, MobCategory.MONSTER)
                    .sized(1.2F, 3.1F).immuneTo(net.minecraft.world.level.block.Blocks.POWDER_SNOW).clientTrackingRange(10).build("ice_witch"));

    /** 分身（見た目は同じ、HP1、ボスバーなし） */
    public static final DeferredHolder<EntityType<?>, EntityType<IceWitchEntity>> ICE_WITCH_CLONE =
            ENTITY_TYPES.register("ice_witch_clone", () -> EntityType.Builder.<IceWitchEntity>of(IceWitchEntity::new, MobCategory.MONSTER)
                    .sized(1.2F, 3.1F).clientTrackingRange(10).noSave().noSummon().build("ice_witch_clone"));

    public static final DeferredHolder<EntityType<?>, EntityType<IceSpearEntity>> ICE_SPEAR =
            ENTITY_TYPES.register("ice_spear", () -> EntityType.Builder.<IceSpearEntity>of(IceSpearEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F).clientTrackingRange(6).updateInterval(1).noSave().build("ice_spear"));

    public static final DeferredHolder<EntityType<?>, EntityType<IceSpikeEntity>> ICE_SPIKE =
            ENTITY_TYPES.register("ice_spike", () -> EntityType.Builder.<IceSpikeEntity>of(IceSpikeEntity::new, MobCategory.MISC)
                    .sized(1.0F, 1.0F).clientTrackingRange(8).noSave().build("ice_spike"));

    public static final DeferredHolder<EntityType<?>, EntityType<FrostFieldEntity>> FROST_FIELD =
            ENTITY_TYPES.register("frost_field", () -> EntityType.Builder.<FrostFieldEntity>of(FrostFieldEntity::new, MobCategory.MISC)
                    .sized(1.0F, 0.5F).clientTrackingRange(8).noSave().build("frost_field"));

    // ------------------------------------------------------------ ゾンビの王
    /** 幅2.2 × 高さ4.0ブロック */
    public static final DeferredHolder<EntityType<?>, EntityType<ZombieKingEntity>> ZOMBIE_KING =
            ENTITY_TYPES.register("zombie_king", () -> EntityType.Builder.<ZombieKingEntity>of(ZombieKingEntity::new, MobCategory.MONSTER)
                    .sized(2.2F, 4.0F).clientTrackingRange(10).build("zombie_king"));

    public static final DeferredHolder<EntityType<?>, EntityType<ShockwaveEntity>> SHOCKWAVE =
            ENTITY_TYPES.register("shockwave", () -> EntityType.Builder.<ShockwaveEntity>of(ShockwaveEntity::new, MobCategory.MISC)
                    .sized(1.0F, 0.5F).clientTrackingRange(10).noSave().build("shockwave"));

    public static final DeferredHolder<EntityType<?>, EntityType<GraveHandEntity>> GRAVE_HAND =
            ENTITY_TYPES.register("grave_hand", () -> EntityType.Builder.<GraveHandEntity>of(GraveHandEntity::new, MobCategory.MISC)
                    .sized(1.0F, 1.0F).clientTrackingRange(8).noSave().build("grave_hand"));

    // ------------------------------------------------------------ 闇の魔導士
    /** 幅1.0 × 高さ2.6ブロック */
    public static final DeferredHolder<EntityType<?>, EntityType<DarkMageEntity>> DARK_MAGE =
            ENTITY_TYPES.register("dark_mage", () -> EntityType.Builder.<DarkMageEntity>of(DarkMageEntity::new, MobCategory.MONSTER)
                    .sized(1.0F, 2.6F).clientTrackingRange(10).build("dark_mage"));

    public static final DeferredHolder<EntityType<?>, EntityType<DarkOrbEntity>> DARK_ORB =
            ENTITY_TYPES.register("dark_orb", () -> EntityType.Builder.<DarkOrbEntity>of(DarkOrbEntity::new, MobCategory.MISC)
                    .sized(0.6F, 0.6F).clientTrackingRange(6).updateInterval(1).noSave().build("dark_orb"));

    // ------------------------------------------------------------ 影刃竜
    /** 幅3.0 × 高さ2.4ブロック（体は鼻先から尻尾まで約5.5ブロック） */
    public static final DeferredHolder<EntityType<?>, EntityType<BladeDragonEntity>> BLADE_DRAGON =
            ENTITY_TYPES.register("blade_dragon", () -> EntityType.Builder.<BladeDragonEntity>of(BladeDragonEntity::new, MobCategory.MONSTER)
                    .sized(3.0F, 2.4F).clientTrackingRange(12).build("blade_dragon"));

    public static final DeferredHolder<EntityType<?>, EntityType<FlyingSwordEntity>> FLYING_SWORD =
            ENTITY_TYPES.register("flying_sword", () -> EntityType.Builder.<FlyingSwordEntity>of(FlyingSwordEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F).clientTrackingRange(6).updateInterval(1).noSave().build("flying_sword"));

    public static final DeferredHolder<EntityType<?>, EntityType<BladeSpikeEntity>> BLADE_SPIKE =
            ENTITY_TYPES.register("blade_spike", () -> EntityType.Builder.<BladeSpikeEntity>of(BladeSpikeEntity::new, MobCategory.MISC)
                    .sized(1.0F, 2.5F).clientTrackingRange(8).noSave().build("blade_spike"));

    // ------------------------------------------------------------ 光の白狐
    /** 幅2.0 × 高さ2.6ブロック */
    public static final DeferredHolder<EntityType<?>, EntityType<WhiteFoxEntity>> WHITE_FOX =
            ENTITY_TYPES.register("white_fox", () -> EntityType.Builder.<WhiteFoxEntity>of(WhiteFoxEntity::new, MobCategory.MONSTER)
                    .sized(2.0F, 2.6F).clientTrackingRange(10).build("white_fox"));

    /** 分身（見た目は第1形態のまま、HP1、ボスバーなし） */
    public static final DeferredHolder<EntityType<?>, EntityType<WhiteFoxEntity>> WHITE_FOX_CLONE =
            ENTITY_TYPES.register("white_fox_clone", () -> EntityType.Builder.<WhiteFoxEntity>of(WhiteFoxEntity::new, MobCategory.MONSTER)
                    .sized(2.0F, 2.6F).clientTrackingRange(10).noSave().noSummon().build("white_fox_clone"));

    public static final DeferredHolder<EntityType<?>, EntityType<FoxfireEntity>> FOXFIRE =
            ENTITY_TYPES.register("foxfire", () -> EntityType.Builder.<FoxfireEntity>of(FoxfireEntity::new, MobCategory.MISC)
                    .sized(0.6F, 0.6F).clientTrackingRange(6).updateInterval(1).noSave().build("foxfire"));

    public static final DeferredHolder<EntityType<?>, EntityType<LightPillarEntity>> LIGHT_PILLAR =
            ENTITY_TYPES.register("light_pillar", () -> EntityType.Builder.<LightPillarEntity>of(LightPillarEntity::new, MobCategory.MISC)
                    .sized(1.0F, 1.0F).clientTrackingRange(8).noSave().build("light_pillar"));

    public static final DeferredHolder<EntityType<?>, EntityType<LightSwordEntity>> LIGHT_SWORD =
            ENTITY_TYPES.register("light_sword", () -> EntityType.Builder.<LightSwordEntity>of(LightSwordEntity::new, MobCategory.MISC)
                    .sized(1.0F, 2.5F).clientTrackingRange(8).noSave().build("light_sword"));

    // ------------------------------------------------------------ 風の猫
    /** 幅2.0 × 高さ2.2ブロック */
    public static final DeferredHolder<EntityType<?>, EntityType<WindCatEntity>> WIND_CAT =
            ENTITY_TYPES.register("wind_cat", () -> EntityType.Builder.<WindCatEntity>of(WindCatEntity::new, MobCategory.MONSTER)
                    .sized(2.0F, 2.2F).clientTrackingRange(10).build("wind_cat"));

    public static final DeferredHolder<EntityType<?>, EntityType<WindBladeEntity>> WIND_BLADE =
            ENTITY_TYPES.register("wind_blade", () -> EntityType.Builder.<WindBladeEntity>of(WindBladeEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F).clientTrackingRange(6).updateInterval(1).noSave().build("wind_blade"));

    public static final DeferredHolder<EntityType<?>, EntityType<TornadoEntity>> TORNADO =
            ENTITY_TYPES.register("tornado", () -> EntityType.Builder.<TornadoEntity>of(TornadoEntity::new, MobCategory.MISC)
                    .sized(1.5F, 3.0F).clientTrackingRange(8).updateInterval(1).noSave().build("tornado"));

    // ------------------------------------------------------------ 雷の獅子
    /** 幅2.6 × 高さ2.4ブロック */
    public static final DeferredHolder<EntityType<?>, EntityType<ThunderLionEntity>> THUNDER_LION =
            ENTITY_TYPES.register("thunder_lion", () -> EntityType.Builder.<ThunderLionEntity>of(ThunderLionEntity::new, MobCategory.MONSTER)
                    .sized(2.6F, 2.4F).clientTrackingRange(10).build("thunder_lion"));

    public static final DeferredHolder<EntityType<?>, EntityType<LightningMarkEntity>> LIGHTNING_MARK =
            ENTITY_TYPES.register("lightning_mark", () -> EntityType.Builder.<LightningMarkEntity>of(LightningMarkEntity::new, MobCategory.MISC)
                    .sized(1.0F, 0.5F).clientTrackingRange(8).noSave().build("lightning_mark"));

    public static final DeferredHolder<EntityType<?>, EntityType<GroundBoltEntity>> GROUND_BOLT =
            ENTITY_TYPES.register("ground_bolt", () -> EntityType.Builder.<GroundBoltEntity>of(GroundBoltEntity::new, MobCategory.MISC)
                    .sized(0.8F, 0.8F).clientTrackingRange(8).updateInterval(1).noSave().build("ground_bolt"));

    // ------------------------------------------------------------ 岩の巨人
    /** 幅3.2 × 高さ4.4ブロック */
    public static final DeferredHolder<EntityType<?>, EntityType<RockGiantEntity>> ROCK_GIANT =
            ENTITY_TYPES.register("rock_giant", () -> EntityType.Builder.<RockGiantEntity>of(RockGiantEntity::new, MobCategory.MONSTER)
                    .sized(3.2F, 4.4F).clientTrackingRange(10).build("rock_giant"));

    public static final DeferredHolder<EntityType<?>, EntityType<RockPillarEntity>> ROCK_PILLAR =
            ENTITY_TYPES.register("rock_pillar", () -> EntityType.Builder.<RockPillarEntity>of(RockPillarEntity::new, MobCategory.MISC)
                    .sized(1.2F, 3.0F).clientTrackingRange(8).noSave().build("rock_pillar"));

    public static final DeferredHolder<EntityType<?>, EntityType<BoulderEntity>> BOULDER =
            ENTITY_TYPES.register("boulder", () -> EntityType.Builder.<BoulderEntity>of(BoulderEntity::new, MobCategory.MISC)
                    .sized(1.4F, 1.4F).clientTrackingRange(10).updateInterval(1).noSave().build("boulder"));

    public static final DeferredHolder<EntityType<?>, EntityType<FissureEntity>> FISSURE =
            ENTITY_TYPES.register("fissure", () -> EntityType.Builder.<FissureEntity>of(FissureEntity::new, MobCategory.MISC)
                    .sized(1.0F, 0.5F).clientTrackingRange(8).updateInterval(1).noSave().build("fissure"));

    // ------------------------------------------------------------ 虚空の監視者
    /** 幅1.4 × 高さ4.5ブロック（エンダーマンのように細長い） */
    public static final DeferredHolder<EntityType<?>, EntityType<EnderSentinelEntity>> ENDER_SENTINEL =
            ENTITY_TYPES.register("ender_sentinel", () -> EntityType.Builder.<EnderSentinelEntity>of(EnderSentinelEntity::new, MobCategory.MONSTER)
                    .sized(1.4F, 4.5F).clientTrackingRange(10).build("ender_sentinel"));

    public static final DeferredHolder<EntityType<?>, EntityType<DroneShotEntity>> DRONE_SHOT =
            ENTITY_TYPES.register("drone_shot", () -> EntityType.Builder.<DroneShotEntity>of(DroneShotEntity::new, MobCategory.MISC)
                    .sized(0.4F, 0.4F).clientTrackingRange(8).updateInterval(1).noSave().build("drone_shot"));

    public static final DeferredHolder<EntityType<?>, EntityType<BlackHoleEntity>> BLACK_HOLE =
            ENTITY_TYPES.register("black_hole", () -> EntityType.Builder.<BlackHoleEntity>of(BlackHoleEntity::new, MobCategory.MISC)
                    .sized(1.0F, 1.0F).clientTrackingRange(10).noSave().build("black_hole"));

    // ------------------------------------------------------------ マザークリーパー
    /** 幅2.4 × 高さ4.2ブロック */
    public static final DeferredHolder<EntityType<?>, EntityType<CreeperMotherEntity>> CREEPER_MOTHER =
            ENTITY_TYPES.register("creeper_mother", () -> EntityType.Builder.<CreeperMotherEntity>of(CreeperMotherEntity::new, MobCategory.MONSTER)
                    .sized(2.4F, 4.2F).clientTrackingRange(10).build("creeper_mother"));

    public static final DeferredHolder<EntityType<?>, EntityType<MineEntity>> MINE =
            ENTITY_TYPES.register("mine", () -> EntityType.Builder.<MineEntity>of(MineEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F).clientTrackingRange(8).noSave().build("mine"));

    public static final DeferredHolder<EntityType<?>, EntityType<ChainBlastEntity>> CHAIN_BLAST =
            ENTITY_TYPES.register("chain_blast", () -> EntityType.Builder.<ChainBlastEntity>of(ChainBlastEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F).clientTrackingRange(8).noSave().build("chain_blast"));

    // ------------------------------------------------------------ フェンリル
    /** 幅2.4 × 高さ2.8ブロック */
    public static final DeferredHolder<EntityType<?>, EntityType<FenrirEntity>> FENRIR =
            ENTITY_TYPES.register("fenrir", () -> EntityType.Builder.<FenrirEntity>of(FenrirEntity::new, MobCategory.MONSTER)
                    .sized(2.4F, 2.8F).clientTrackingRange(10).build("fenrir"));

    // ------------------------------------------------------------ 鋼鉄の機甲蜘蛛
    /** 幅3.6 × 高さ2.6ブロック */
    public static final DeferredHolder<EntityType<?>, EntityType<IronSpiderEntity>> IRON_SPIDER =
            ENTITY_TYPES.register("iron_spider", () -> EntityType.Builder.<IronSpiderEntity>of(IronSpiderEntity::new, MobCategory.MONSTER)
                    .sized(3.6F, 2.6F).clientTrackingRange(10).build("iron_spider"));

    public static final DeferredHolder<EntityType<?>, EntityType<MissileEntity>> MISSILE =
            ENTITY_TYPES.register("missile", () -> EntityType.Builder.<MissileEntity>of(MissileEntity::new, MobCategory.MISC)
                    .sized(0.4F, 0.4F).clientTrackingRange(8).updateInterval(1).noSave().build("missile"));

    // ------------------------------------------------------------ 堕ちた戦乙女
    /** 幅1.4 × 高さ3.8ブロック */
    public static final DeferredHolder<EntityType<?>, EntityType<FallenValkyrieEntity>> FALLEN_VALKYRIE =
            ENTITY_TYPES.register("fallen_valkyrie", () -> EntityType.Builder.<FallenValkyrieEntity>of(FallenValkyrieEntity::new, MobCategory.MONSTER)
                    .sized(1.4F, 3.8F).clientTrackingRange(12).build("fallen_valkyrie"));

    public static final DeferredHolder<EntityType<?>, EntityType<FeatherShotEntity>> FEATHER_SHOT =
            ENTITY_TYPES.register("feather_shot", () -> EntityType.Builder.<FeatherShotEntity>of(FeatherShotEntity::new, MobCategory.MISC)
                    .sized(0.4F, 0.4F).clientTrackingRange(8).updateInterval(1).noSave().build("feather_shot"));

    // ------------------------------------------------------------ ユグドラシル
    /** 幅3.4 × 高さ6.0ブロック（幹の部分） */
    public static final DeferredHolder<EntityType<?>, EntityType<YggdrasilEntity>> YGGDRASIL =
            ENTITY_TYPES.register("yggdrasil", () -> EntityType.Builder.<YggdrasilEntity>of(YggdrasilEntity::new, MobCategory.MONSTER)
                    .sized(5.4F, 10.0F).clientTrackingRange(16).build("yggdrasil"));

    public static final DeferredHolder<EntityType<?>, EntityType<GoldenFruitEntity>> GOLDEN_FRUIT =
            ENTITY_TYPES.register("golden_fruit", () -> EntityType.Builder.<GoldenFruitEntity>of(GoldenFruitEntity::new, MobCategory.MISC)
                    .sized(0.8F, 0.8F).clientTrackingRange(10).noSave().noSummon().build("golden_fruit"));

    // ------------------------------------------------------------ ユグドラシルの精霊
    /** 幅1.4 × 高さ3.6ブロック（浮いている） */
    public static final DeferredHolder<EntityType<?>, EntityType<com.chigusa.jsnboss.entity.YggdrasilSpiritEntity>> YGGDRASIL_SPIRIT =
            ENTITY_TYPES.register("yggdrasil_spirit", () -> EntityType.Builder.<com.chigusa.jsnboss.entity.YggdrasilSpiritEntity>of(com.chigusa.jsnboss.entity.YggdrasilSpiritEntity::new, MobCategory.MONSTER)
                    .sized(1.4F, 3.6F).fireImmune().clientTrackingRange(16).build("yggdrasil_spirit"));

    public static final DeferredHolder<EntityType<?>, EntityType<com.chigusa.jsnboss.entity.SpiritFairyEntity>> SPIRIT_FAIRY =
            ENTITY_TYPES.register("spirit_fairy", () -> EntityType.Builder.<com.chigusa.jsnboss.entity.SpiritFairyEntity>of(com.chigusa.jsnboss.entity.SpiritFairyEntity::new, MobCategory.MONSTER)
                    .sized(0.7F, 1.0F).clientTrackingRange(10).build("spirit_fairy"));

    // ------------------------------------------------------------ 亜種の弾
    public static final DeferredHolder<EntityType<?>, EntityType<com.chigusa.jsnboss.mob.MobBoltEntity>> MOB_BOLT =
            ENTITY_TYPES.register("mob_bolt", () -> EntityType.Builder.<com.chigusa.jsnboss.mob.MobBoltEntity>of(com.chigusa.jsnboss.mob.MobBoltEntity::new, MobCategory.MISC)
                    .sized(0.4F, 0.4F).clientTrackingRange(8).updateInterval(1).noSave().build("mob_bolt"));

    // ---- 泡沢のケルピー
    public static final DeferredHolder<EntityType<?>, EntityType<com.chigusa.jsnboss.entity.KelpieEntity>> KELPIE =
            ENTITY_TYPES.register("kelpie", () -> EntityType.Builder.<com.chigusa.jsnboss.entity.KelpieEntity>of(com.chigusa.jsnboss.entity.KelpieEntity::new, MobCategory.MONSTER)
                    .sized(2.0F, 3.4F).clientTrackingRange(10).build("kelpie"));

    public static final DeferredHolder<EntityType<?>, EntityType<com.chigusa.jsnboss.entity.BubbleEntity>> BUBBLE =
            ENTITY_TYPES.register("bubble", () -> EntityType.Builder.<com.chigusa.jsnboss.entity.BubbleEntity>of(com.chigusa.jsnboss.entity.BubbleEntity::new, MobCategory.MISC)
                    .sized(1.4F, 1.7F).clientTrackingRange(8).updateInterval(1).noSave().build("bubble"));

    // ---- 骸骨の双子・双魂の骸骨騎士
    public static final DeferredHolder<EntityType<?>, EntityType<com.chigusa.jsnboss.entity.SkeletonTwinEntity>> SKELETON_TWIN_SWORD =
            ENTITY_TYPES.register("skeleton_twin_sword", () -> EntityType.Builder.<com.chigusa.jsnboss.entity.SkeletonTwinEntity>of(com.chigusa.jsnboss.entity.SkeletonTwinEntity::new, MobCategory.MONSTER)
                    .sized(0.9F, 2.6F).clientTrackingRange(10).build("skeleton_twin_sword"));

    public static final DeferredHolder<EntityType<?>, EntityType<com.chigusa.jsnboss.entity.SkeletonTwinEntity>> SKELETON_TWIN_BOW =
            ENTITY_TYPES.register("skeleton_twin_bow", () -> EntityType.Builder.<com.chigusa.jsnboss.entity.SkeletonTwinEntity>of(com.chigusa.jsnboss.entity.SkeletonTwinEntity::new, MobCategory.MONSTER)
                    .sized(0.9F, 2.6F).clientTrackingRange(10).build("skeleton_twin_bow"));

    public static final DeferredHolder<EntityType<?>, EntityType<com.chigusa.jsnboss.entity.SkeletonKnightEntity>> SKELETON_KNIGHT =
            ENTITY_TYPES.register("skeleton_knight", () -> EntityType.Builder.<com.chigusa.jsnboss.entity.SkeletonKnightEntity>of(com.chigusa.jsnboss.entity.SkeletonKnightEntity::new, MobCategory.MONSTER)
                    .sized(1.2F, 3.3F).clientTrackingRange(10).build("skeleton_knight"));

    // ---- 三面六臂のミノタウロスと分身
    public static final DeferredHolder<EntityType<?>, EntityType<com.chigusa.jsnboss.entity.MinotaurEntity>> MINOTAUR =
            ENTITY_TYPES.register("minotaur", () -> EntityType.Builder.<com.chigusa.jsnboss.entity.MinotaurEntity>of(com.chigusa.jsnboss.entity.MinotaurEntity::new, MobCategory.MONSTER)
                    .sized(2.2F, 4.2F).clientTrackingRange(10).build("minotaur"));

    public static final DeferredHolder<EntityType<?>, EntityType<com.chigusa.jsnboss.entity.MinotaurSplitEntity>> MINOTAUR_AXE =
            ENTITY_TYPES.register("minotaur_axe", () -> EntityType.Builder.<com.chigusa.jsnboss.entity.MinotaurSplitEntity>of(com.chigusa.jsnboss.entity.MinotaurSplitEntity::new, MobCategory.MONSTER)
                    .sized(1.4F, 3.2F).clientTrackingRange(10).build("minotaur_axe"));

    public static final DeferredHolder<EntityType<?>, EntityType<com.chigusa.jsnboss.entity.MinotaurSplitEntity>> MINOTAUR_BOW =
            ENTITY_TYPES.register("minotaur_bow", () -> EntityType.Builder.<com.chigusa.jsnboss.entity.MinotaurSplitEntity>of(com.chigusa.jsnboss.entity.MinotaurSplitEntity::new, MobCategory.MONSTER)
                    .sized(1.2F, 3.0F).clientTrackingRange(10).build("minotaur_bow"));

    public static final DeferredHolder<EntityType<?>, EntityType<com.chigusa.jsnboss.entity.MinotaurSplitEntity>> MINOTAUR_MAGIC =
            ENTITY_TYPES.register("minotaur_magic", () -> EntityType.Builder.<com.chigusa.jsnboss.entity.MinotaurSplitEntity>of(com.chigusa.jsnboss.entity.MinotaurSplitEntity::new, MobCategory.MONSTER)
                    .sized(1.2F, 2.8F).clientTrackingRange(10).build("minotaur_magic"));

    // ---- 夜翼の大怪鳥
    public static final DeferredHolder<EntityType<?>, EntityType<com.chigusa.jsnboss.entity.NightBirdEntity>> NIGHT_BIRD =
            ENTITY_TYPES.register("night_bird", () -> EntityType.Builder.<com.chigusa.jsnboss.entity.NightBirdEntity>of(com.chigusa.jsnboss.entity.NightBirdEntity::new, MobCategory.MONSTER)
                    .sized(4.0F, 2.0F).clientTrackingRange(12).build("night_bird"));

    // ---- 毒沼の大ガエル
    public static final DeferredHolder<EntityType<?>, EntityType<com.chigusa.jsnboss.entity.GiantFrogEntity>> GIANT_FROG =
            ENTITY_TYPES.register("giant_frog", () -> EntityType.Builder.<com.chigusa.jsnboss.entity.GiantFrogEntity>of(com.chigusa.jsnboss.entity.GiantFrogEntity::new, MobCategory.MONSTER)
                    .sized(3.0F, 2.4F).clientTrackingRange(10).build("giant_frog"));

    // ---- キノコの王様と子分
    public static final DeferredHolder<EntityType<?>, EntityType<com.chigusa.jsnboss.entity.MushroomKingEntity>> MUSHROOM_KING =
            ENTITY_TYPES.register("mushroom_king", () -> EntityType.Builder.<com.chigusa.jsnboss.entity.MushroomKingEntity>of(com.chigusa.jsnboss.entity.MushroomKingEntity::new, MobCategory.MONSTER)
                    .sized(2.0F, 3.2F).clientTrackingRange(10).build("mushroom_king"));
    public static final DeferredHolder<EntityType<?>, EntityType<com.chigusa.jsnboss.entity.MushroomMinionEntity>> MUSHROOM_MINION =
            ENTITY_TYPES.register("mushroom_minion", () -> EntityType.Builder.<com.chigusa.jsnboss.entity.MushroomMinionEntity>of(com.chigusa.jsnboss.entity.MushroomMinionEntity::new, MobCategory.MONSTER)
                    .sized(0.7F, 1.1F).clientTrackingRange(8).build("mushroom_minion"));

    private ModEntities() {}
}
