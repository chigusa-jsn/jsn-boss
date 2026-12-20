package com.chigusa.jsnboss.registry;

import com.chigusa.jsnboss.dungeon.DungeonMob;
import com.chigusa.jsnboss.dungeon.fire.*;
import com.chigusa.jsnboss.dungeon.ice.*;
import com.chigusa.jsnboss.dungeon.undead.*;
import com.chigusa.jsnboss.dungeon.dark.*;
import com.chigusa.jsnboss.dungeon.wind.*;
import com.chigusa.jsnboss.dungeon.thunder.*;
import com.chigusa.jsnboss.dungeon.earth.*;
import com.chigusa.jsnboss.dungeon.voidset.*;
import com.chigusa.jsnboss.dungeon.nature.*;
import com.chigusa.jsnboss.dungeon.machine.*;
import com.chigusa.jsnboss.dungeon.elite.*;
import com.chigusa.jsnboss.dungeon.moon.*;
import com.chigusa.jsnboss.dungeon.endisle.*;
import com.chigusa.jsnboss.dungeon.GimmickPart;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import static com.chigusa.jsnboss.registry.ModEntities.ENTITY_TYPES;
import static com.chigusa.jsnboss.registry.ModItems.ITEMS;

/**
 * ダンジョンモブ（自然には湧かない。スポーンエッグ・/summon・Party Dungeon のスポナー専用）。
 * 登録した順にクリエイティブタブ「ダンジョンモブ」に並ぶ。
 */
public final class ModDungeon {
    /** 全部のダンジョンモブ（id → 種類） */
    public static final Map<String, DeferredHolder<EntityType<?>, ? extends EntityType<? extends DungeonMob>>> TYPES = new LinkedHashMap<>();
    public static final List<DeferredItem<DeferredSpawnEggItem>> EGGS = new ArrayList<>();
    /** 見た目の大きさ（モデルを拡大して描く。当たり判定は登録の大きさ） */
    public static final Map<String, Float> RENDER_SCALE = new HashMap<>();
    /** 半透明で描くモブ */
    public static final java.util.Set<String> TRANSLUCENT = new java.util.HashSet<>();
    /** 中ボス id → ボスバーの色（ARGB） */
    public static final Map<String, Integer> MID_BAR_COLOR = new HashMap<>();
    private static final Map<String, Supplier<AttributeSupplier.Builder>> ATTRS = new HashMap<>();

    // ------------------------------------------------------------ 炎
    public static final DeferredHolder<EntityType<?>, EntityType<FlameSquire>> FLAME_SQUIRE =
            mob("flame_squire", FlameSquire::new, 0.8F, 2.3F, true, FlameSquire::createAttributes, 0x3A3640, 0xFF7A20);
    public static final DeferredHolder<EntityType<?>, EntityType<LavaArmor>> LAVA_ARMOR =
            mob("lava_armor", LavaArmor::new, 1.2F, 2.6F, true, LavaArmor::createAttributes, 0x2A2422, 0xFF5A10);
    public static final DeferredHolder<EntityType<?>, EntityType<FlameEye>> FLAME_EYE =
            mob("flame_eye", FlameEye::new, 1.2F, 1.6F, true, FlameEye::createAttributes, 0xF0E4D4, 0xFF6A10);
    public static final DeferredHolder<EntityType<?>, EntityType<EmberImp>> EMBER_IMP =
            mob("ember_imp", EmberImp::new, 0.6F, 1.3F, true, EmberImp::createAttributes, 0xC8402A, 0xFFE040);
    public static final DeferredHolder<EntityType<?>, EntityType<CinderBat>> CINDER_BAT =
            mob("cinder_bat", CinderBat::new, 0.9F, 0.8F, true, CinderBat::createAttributes, 0x3A2420, 0xFF7A20);

    // ------------------------------------------------------------ 氷
    public static final DeferredHolder<EntityType<?>, EntityType<FrostMaiden>> FROST_MAIDEN =
            mob("frost_maiden", FrostMaiden::new, 0.7F, 2.1F, false, FrostMaiden::createAttributes, 0x5AA0D8, 0xE8F6FF);
    public static final DeferredHolder<EntityType<?>, EntityType<PackAlpha>> PACK_ALPHA =
            mob("pack_alpha", PackAlpha::new, 1.6F, 1.9F, false, PackAlpha::createAttributes, 0x9AA2AC, 0x7AD8FF);
    public static final DeferredHolder<EntityType<?>, EntityType<FrostKnight>> FROST_KNIGHT =
            mob("frost_knight", FrostKnight::new, 1.0F, 2.4F, false, FrostKnight::createAttributes, 0x9AD8F4, 0x2A5A84);
    public static final DeferredHolder<EntityType<?>, EntityType<FrostfangBear>> FROSTFANG_BEAR =
            mob("frostfang_bear", FrostfangBear::new, 1.6F, 1.7F, false, FrostfangBear::createAttributes, 0xE8EEF2, 0x7AD8FF);
    public static final DeferredHolder<EntityType<?>, EntityType<FrostSprite>> FROST_SPRITE =
            mob("frost_sprite", FrostSprite::new, 0.6F, 1.0F, false, FrostSprite::createAttributes, 0xF4FBFF, 0x9AD8F4);
    public static final DeferredHolder<EntityType<?>, EntityType<IcicleCrawler>> ICICLE_CRAWLER =
            mob("icicle_crawler", IcicleCrawler::new, 0.9F, 0.6F, false, IcicleCrawler::createAttributes, 0x4A6A84, 0xBFEAFF);

    // ------------------------------------------------------------ アンデッド
    public static final DeferredHolder<EntityType<?>, EntityType<RottingGuard>> ROTTING_GUARD =
            mob("rotting_guard", RottingGuard::new, 0.9F, 2.6F, false, RottingGuard::createAttributes, 0x6A8A5A, 0x7A4A2A);
    public static final DeferredHolder<EntityType<?>, EntityType<GraveReaper>> GRAVE_REAPER =
            mob("grave_reaper", GraveReaper::new, 0.8F, 2.3F, false, GraveReaper::createAttributes, 0x2A2630, 0x7AF0A0);
    public static final DeferredHolder<EntityType<?>, EntityType<BoneJuggernaut>> BONE_JUGGERNAUT =
            mob("bone_juggernaut", BoneJuggernaut::new, 1.1F, 2.4F, false, BoneJuggernaut::createAttributes, 0xD8D0B8, 0x3A3A42);
    public static final DeferredHolder<EntityType<?>, EntityType<CrawlingBones>> CRAWLING_BONES =
            mob("crawling_bones", CrawlingBones::new, 0.8F, 0.5F, false, CrawlingBones::createAttributes, 0xD8D0B8, 0x7AF0A0);
    public static final DeferredHolder<EntityType<?>, EntityType<GraveWisp>> GRAVE_WISP =
            mob("grave_wisp", GraveWisp::new, 0.6F, 1.0F, false, GraveWisp::createAttributes, 0xA8F0E0, 0x0A1A18);

    // ------------------------------------------------------------ 闇
    public static final DeferredHolder<EntityType<?>, EntityType<ShadowApprentice>> SHADOW_APPRENTICE =
            mob("shadow_apprentice", ShadowApprentice::new, 0.7F, 2.1F, false, ShadowApprentice::createAttributes, 0x3A2A52, 0xC060FF);
    public static final DeferredHolder<EntityType<?>, EntityType<ShadowAssassin>> SHADOW_ASSASSIN =
            mob("shadow_assassin", ShadowAssassin::new, 0.6F, 2.0F, false, ShadowAssassin::createAttributes, 0x1E1A26, 0x7A2A52);
    public static final DeferredHolder<EntityType<?>, EntityType<Grimoire>> GRIMOIRE =
            mob("grimoire", Grimoire::new, 0.9F, 0.8F, false, Grimoire::createAttributes, 0x4A1A2A, 0xE0D4B8);
    public static final DeferredHolder<EntityType<?>, EntityType<ShadeImp>> SHADE_IMP =
            mob("shade_imp", ShadeImp::new, 0.5F, 1.2F, false, ShadeImp::createAttributes, 0x16121E, 0xD080FF);
    public static final DeferredHolder<EntityType<?>, EntityType<DarkEye>> DARK_EYE =
            mob("dark_eye", DarkEye::new, 0.6F, 0.6F, false, DarkEye::createAttributes, 0x2A1E2E, 0xA040FF);

    // ------------------------------------------------------------ 風
    public static final DeferredHolder<EntityType<?>, EntityType<WhirlLynx>> WHIRL_LYNX =
            mob("whirl_lynx", WhirlLynx::new, 1.2F, 1.6F, false, WhirlLynx::createAttributes, 0xA8C4B4, 0x8AF0C8);
    public static final DeferredHolder<EntityType<?>, EntityType<GaleEagle>> GALE_EAGLE =
            mob("gale_eagle", GaleEagle::new, 1.2F, 1.1F, false, GaleEagle::createAttributes, 0x6A4A32, 0xF0ECE4);
    public static final DeferredHolder<EntityType<?>, EntityType<TornadoSpirit>> TORNADO_SPIRIT =
            mob("tornado_spirit", TornadoSpirit::new, 0.8F, 1.7F, false, TornadoSpirit::createAttributes, 0xA8F0D8, 0x3A987A);
    public static final DeferredHolder<EntityType<?>, EntityType<WindPuff>> WIND_PUFF =
            mob("wind_puff", WindPuff::new, 0.7F, 0.8F, false, WindPuff::createAttributes, 0xF4FBF8, 0x7AD070);
    public static final DeferredHolder<EntityType<?>, EntityType<GaleWeasel>> GALE_WEASEL =
            mob("gale_weasel", GaleWeasel::new, 0.6F, 0.5F, false, GaleWeasel::createAttributes, 0xA87A4A, 0x8AF0C8);

    // ------------------------------------------------------------ 雷
    public static final DeferredHolder<EntityType<?>, EntityType<ThunderLioness>> THUNDER_LIONESS =
            mob("thunder_lioness", ThunderLioness::new, 1.2F, 1.6F, false, ThunderLioness::createAttributes, 0xC8A060, 0x7AD8FF);
    public static final DeferredHolder<EntityType<?>, EntityType<VoltSentinel>> VOLT_SENTINEL =
            mob("volt_sentinel", VoltSentinel::new, 1.0F, 2.5F, false, VoltSentinel::createAttributes, 0xC87A4A, 0x7AD8FF);
    public static final DeferredHolder<EntityType<?>, EntityType<StormLizard>> STORM_LIZARD =
            mob("storm_lizard", StormLizard::new, 1.3F, 0.9F, false, StormLizard::createAttributes, 0x3A4A62, 0x7AD8FF);
    public static final DeferredHolder<EntityType<?>, EntityType<SparkJelly>> SPARK_JELLY =
            mob("spark_jelly", SparkJelly::new, 0.7F, 1.0F, false, SparkJelly::createAttributes, 0x7AC0FF, 0xE8F8FF);
    public static final DeferredHolder<EntityType<?>, EntityType<VoltBeetle>> VOLT_BEETLE =
            mob("volt_beetle", VoltBeetle::new, 0.7F, 0.5F, false, VoltBeetle::createAttributes, 0x2A3A5A, 0x7AD8FF);

    // ------------------------------------------------------------ 大地
    public static final DeferredHolder<EntityType<?>, EntityType<BoulderGolem>> BOULDER_GOLEM =
            mob("boulder_golem", BoulderGolem::new, 1.5F, 2.4F, false, BoulderGolem::createAttributes, 0x8A8A84, 0xFFB040);
    public static final DeferredHolder<EntityType<?>, EntityType<StoneTortoise>> STONE_TORTOISE =
            mob("stone_tortoise", StoneTortoise::new, 1.7F, 1.3F, false, StoneTortoise::createAttributes, 0x8A8A84, 0x5A8A3A);
    public static final DeferredHolder<EntityType<?>, EntityType<ClayBrute>> CLAY_BRUTE =
            mob("clay_brute", ClayBrute::new, 1.3F, 2.2F, false, ClayBrute::createAttributes, 0xB0704A, 0x6A3E24);
    public static final DeferredHolder<EntityType<?>, EntityType<PebbleGolem>> PEBBLE_GOLEM =
            mob("pebble_golem", PebbleGolem::new, 0.6F, 0.9F, false, PebbleGolem::createAttributes, 0x9A968C, 0xFFB040);
    public static final DeferredHolder<EntityType<?>, EntityType<BurrowMole>> BURROW_MOLE =
            mob("burrow_mole", BurrowMole::new, 0.7F, 0.5F, false, BurrowMole::createAttributes, 0x3A3036, 0xE8A0A8);

    // ------------------------------------------------------------ 虚空
    public static final DeferredHolder<EntityType<?>, EntityType<VoidScout>> VOID_SCOUT =
            mob("void_scout", VoidScout::new, 0.7F, 2.6F, false, VoidScout::createAttributes, 0x1A1220, 0xC070FF);
    public static final DeferredHolder<EntityType<?>, EntityType<VoidStalker>> VOID_STALKER =
            mob("void_stalker", VoidStalker::new, 0.7F, 2.0F, false, VoidStalker::createAttributes, 0x241A30, 0xE080FF);
    public static final DeferredHolder<EntityType<?>, EntityType<RiftWraith>> RIFT_WRAITH =
            mob("rift_wraith", RiftWraith::new, 0.8F, 1.8F, false, RiftWraith::createAttributes, 0x4A2A6A, 0xFFFFFF);
    public static final DeferredHolder<EntityType<?>, EntityType<VoidShard>> VOID_SHARD =
            mob("void_shard", VoidShard::new, 0.5F, 0.9F, false, VoidShard::createAttributes, 0x8A40D0, 0xF0D0FF);
    public static final DeferredHolder<EntityType<?>, EntityType<WatcherMote>> WATCHER_MOTE =
            mob("watcher_mote", WatcherMote::new, 0.6F, 0.6F, false, WatcherMote::createAttributes, 0x2A2234, 0xC070FF);

    // ------------------------------------------------------------ 自然
    public static final DeferredHolder<EntityType<?>, EntityType<SporeNursery>> SPORE_NURSERY =
            mob("spore_nursery", SporeNursery::new, 2.0F, 3.2F, false, SporeNursery::createAttributes, 0x5AA04A, 0x8AE06A);
    public static final DeferredHolder<EntityType<?>, EntityType<VenusSnapper>> VENUS_SNAPPER =
            mob("venus_snapper", VenusSnapper::new, 1.2F, 2.4F, false, VenusSnapper::createAttributes, 0x7AC04A, 0xC03040);
    public static final DeferredHolder<EntityType<?>, EntityType<ThornStag>> THORN_STAG =
            mob("thorn_stag", ThornStag::new, 1.2F, 2.2F, false, ThornStag::createAttributes, 0x7A6A4A, 0x4A8A3A);
    public static final DeferredHolder<EntityType<?>, EntityType<MushroomSoldier>> MUSHROOM_SOLDIER =
            mob("mushroom_soldier", MushroomSoldier::new, 0.6F, 0.95F, false, MushroomSoldier::createAttributes, 0xE8DCC0, 0xC02A2A);
    public static final DeferredHolder<EntityType<?>, EntityType<SeedSquirrel>> SEED_SQUIRREL =
            mob("seed_squirrel", SeedSquirrel::new, 0.5F, 0.7F, false, SeedSquirrel::createAttributes, 0xB06A3A, 0xF0DCC0);

    // ------------------------------------------------------------ 機械
    public static final DeferredHolder<EntityType<?>, EntityType<ReconDrone>> RECON_DRONE =
            mob("recon_drone", ReconDrone::new, 1.6F, 1.4F, false, ReconDrone::createAttributes, 0x4A4E56, 0xFF3A2A);
    public static final DeferredHolder<EntityType<?>, EntityType<CogTank>> COG_TANK =
            mob("cog_tank", CogTank::new, 1.6F, 1.2F, false, CogTank::createAttributes, 0xC89A3A, 0x2A2C32);
    public static final DeferredHolder<EntityType<?>, EntityType<SteamAutomaton>> STEAM_AUTOMATON =
            mob("steam_automaton", SteamAutomaton::new, 1.0F, 2.3F, false, SteamAutomaton::createAttributes, 0xC89A3A, 0xFF8A20);
    public static final DeferredHolder<EntityType<?>, EntityType<ClockworkMouse>> CLOCKWORK_MOUSE =
            mob("clockwork_mouse", ClockworkMouse::new, 0.5F, 0.4F, false, ClockworkMouse::createAttributes, 0xA8ACB4, 0xC89A3A);
    public static final DeferredHolder<EntityType<?>, EntityType<MiniDrone>> MINI_DRONE =
            mob("mini_drone", MiniDrone::new, 0.7F, 0.6F, false, MiniDrone::createAttributes, 0x4A4E56, 0xFF3A2A);

    // ------------------------------------------------------------ 残りの中ボス
    public static final DeferredHolder<EntityType<?>, EntityType<BladeWyvern>> BLADE_WYVERN =
            mob("blade_wyvern", BladeWyvern::new, 1.8F, 1.4F, false, BladeWyvern::createAttributes, 0x3A3E4A, 0xE080FF);
    public static final DeferredHolder<EntityType<?>, EntityType<BlackwingAttendant>> BLACKWING_ATTENDANT =
            mob("blackwing_attendant", BlackwingAttendant::new, 0.8F, 2.0F, false, BlackwingAttendant::createAttributes, 0x2A2630, 0xD4A84A);
    public static final DeferredHolder<EntityType<?>, EntityType<FoxfireMaiden>> FOXFIRE_MAIDEN =
            mob("foxfire_maiden", FoxfireMaiden::new, 0.7F, 1.9F, false, FoxfireMaiden::createAttributes, 0xF4F0EC, 0xC02A2A);
    public static final DeferredHolder<EntityType<?>, EntityType<TreantWarden>> TREANT_WARDEN =
            mob("treant_warden", TreantWarden::new, 1.5F, 2.9F, false, TreantWarden::createAttributes, 0x6A4A2E, 0x5A9A42);

    // ------------------------------------------------------------ 月（自然に湧く。湧かせるのは jsn_craft）
    public static final DeferredHolder<EntityType<?>, EntityType<RegolithWorm>> REGOLITH_WORM =
            mob("regolith_worm", RegolithWorm::new, 1.0F, 0.6F, false, RegolithWorm::createAttributes, 0xA8A8A2, 0x7AC8FF);
    public static final DeferredHolder<EntityType<?>, EntityType<MoonWolf>> MOON_WOLF =
            mob("moon_wolf", MoonWolf::new, 1.0F, 1.4F, false, MoonWolf::createAttributes, 0xB8C2CE, 0xFFE27A);
    public static final DeferredHolder<EntityType<?>, EntityType<StarJelly>> STAR_JELLY =
            mob("star_jelly", StarJelly::new, 0.8F, 1.0F, false, StarJelly::createAttributes, 0x6A8CFF, 0xFFE27A);
    public static final DeferredHolder<EntityType<?>, EntityType<ShadowRay>> SHADOW_RAY =
            mob("shadow_ray", ShadowRay::new, 1.6F, 0.5F, false, ShadowRay::createAttributes, 0x1E2238, 0x7AD8FF);
    public static final DeferredHolder<EntityType<?>, EntityType<MeteorBeetle>> METEOR_BEETLE =
            mob("meteor_beetle", MeteorBeetle::new, 0.9F, 0.7F, true, MeteorBeetle::createAttributes, 0x4A4044, 0xFF8A2A);
    public static final DeferredHolder<EntityType<?>, EntityType<MeteorGolem>> METEOR_GOLEM =
            mob("meteor_golem", MeteorGolem::new, 1.6F, 3.0F, true, MeteorGolem::createAttributes, 0x3E3436, 0xFF7A1A);
    public static final DeferredHolder<EntityType<?>, EntityType<Stardust>> STARDUST =
            mob("stardust", Stardust::new, 0.6F, 0.6F, true, Stardust::createAttributes, 0xFFF4C0, 0xC8A8FF);
    public static final DeferredHolder<EntityType<?>, EntityType<CometKnight>> COMET_KNIGHT =
            mob("comet_knight", CometKnight::new, 0.8F, 2.2F, false, CometKnight::createAttributes, 0xE8ECF4, 0x3A4AB8);

    public static final DeferredHolder<EntityType<?>, EntityType<GlowBat>> GLOW_BAT =
            mob("glow_bat", GlowBat::new, 0.7F, 0.7F, false, GlowBat::createAttributes, 0x3A3A5A, 0xFFE27A);
    public static final DeferredHolder<EntityType<?>, EntityType<MoonShade>> MOON_SHADE =
            mob("moon_shade", MoonShade::new, 0.7F, 2.2F, false, MoonShade::createAttributes, 0x1A1830, 0x7AD8FF);
    public static final DeferredHolder<EntityType<?>, EntityType<FrostChild>> FROST_CHILD =
            mob("frost_child", FrostChild::new, 0.6F, 1.3F, false, FrostChild::createAttributes, 0xF0F8FF, 0x5A8AD8);
    public static final DeferredHolder<EntityType<?>, EntityType<FrostSpider>> FROST_SPIDER =
            mob("frost_spider", FrostSpider::new, 1.6F, 1.0F, false, FrostSpider::createAttributes, 0xDCEAF6, 0x4AD0FF);
    public static final DeferredHolder<EntityType<?>, EntityType<CrystalLizard>> CRYSTAL_LIZARD =
            mob("crystal_lizard", CrystalLizard::new, 0.8F, 0.5F, false, CrystalLizard::createAttributes, 0x4A3A6A, 0xC89AFF);
    public static final DeferredHolder<EntityType<?>, EntityType<CrystalGuardian>> CRYSTAL_GUARDIAN =
            mob("crystal_guardian", CrystalGuardian::new, 1.6F, 3.0F, false, CrystalGuardian::createAttributes, 0xD8D4E8, 0xC89AFF);

    public static final DeferredHolder<EntityType<?>, EntityType<RabbitSoldier>> RABBIT_SOLDIER =
            mob("rabbit_soldier", RabbitSoldier::new, 0.7F, 2.0F, false, RabbitSoldier::createAttributes, 0xF4F2FA, 0xC0304A);
    public static final DeferredHolder<EntityType<?>, EntityType<MoonGhost>> MOON_GHOST =
            mob("moon_ghost", MoonGhost::new, 0.7F, 2.0F, false, MoonGhost::createAttributes, 0xC8D0F4, 0x7AD8FF);

    /** 玉兎（月の都のボス。鐘を鳴らすと臼から出てくる。呼ぶのは jsn_craft） */
    public static final DeferredHolder<EntityType<?>, EntityType<Gyokuto>> GYOKUTO =
            mob("gyokuto", Gyokuto::new, 1.6F, 3.4F, false, Gyokuto::createAttributes, 0xF8F6FF, 0xC0304A);

    /** かぐや姫（大きな月の都の祭壇に月の光珠を捧げると降りてくる。呼ぶのは jsn_craft）と、ギミックで出てくるもの */
    public static final DeferredHolder<EntityType<?>, EntityType<Kaguya>> KAGUYA =
            mob("kaguya", Kaguya::new, 1.2F, 3.0F, true, Kaguya::createAttributes, 0xF4E8F8, 0x5A3A9A);
    public static final DeferredHolder<EntityType<?>, EntityType<KaguyaBamboo>> KAGUYA_BAMBOO =
            mob("kaguya_bamboo", KaguyaBamboo::new, 0.7F, 4.0F, true, KaguyaBamboo::createAttributes, 0xC8FFB0, 0xFFF0A0);
    public static final DeferredHolder<EntityType<?>, EntityType<MoonEnvoy>> MOON_ENVOY =
            mob("moon_envoy", MoonEnvoy::new, 1.4F, 2.0F, true, MoonEnvoy::createAttributes, 0xF4F4FF, 0x3A3A7A);
    public static final DeferredHolder<EntityType<?>, EntityType<KaguyaTreasure>> TREASURE_BOWL =
            ModDungeon.<KaguyaTreasure>mob("treasure_bowl", (t, l) -> new KaguyaTreasure(t, l, 0), 0.8F, 0.8F, true, KaguyaTreasure::createAttributes, 0x5A5A64, 0xFFE27A);
    public static final DeferredHolder<EntityType<?>, EntityType<KaguyaTreasure>> TREASURE_BRANCH =
            ModDungeon.<KaguyaTreasure>mob("treasure_branch", (t, l) -> new KaguyaTreasure(t, l, 1), 0.8F, 0.8F, true, KaguyaTreasure::createAttributes, 0xE0B84A, 0xFFE27A);
    public static final DeferredHolder<EntityType<?>, EntityType<KaguyaTreasure>> TREASURE_ROBE =
            ModDungeon.<KaguyaTreasure>mob("treasure_robe", (t, l) -> new KaguyaTreasure(t, l, 2), 0.8F, 0.8F, true, KaguyaTreasure::createAttributes, 0xE8E4DC, 0xFFE27A);
    public static final DeferredHolder<EntityType<?>, EntityType<KaguyaTreasure>> TREASURE_JEWEL =
            ModDungeon.<KaguyaTreasure>mob("treasure_jewel", (t, l) -> new KaguyaTreasure(t, l, 3), 0.8F, 0.8F, true, KaguyaTreasure::createAttributes, 0x4AD0FF, 0xFFE27A);
    public static final DeferredHolder<EntityType<?>, EntityType<KaguyaTreasure>> TREASURE_SHELL =
            ModDungeon.<KaguyaTreasure>mob("treasure_shell", (t, l) -> new KaguyaTreasure(t, l, 4), 0.8F, 0.8F, true, KaguyaTreasure::createAttributes, 0xF0D8C8, 0xFFE27A);

    // ------------------------------------------------------------ ボスのギミックで置くもの
    public static final DeferredHolder<EntityType<?>, EntityType<GimmickPart>> LIGHTNING_ROD =
            mob("lightning_rod", GimmickPart::new, 0.9F, 2.4F, true, GimmickPart::sturdy, 0xC87A4A, 0x9AE8FF);
    public static final DeferredHolder<EntityType<?>, EntityType<GimmickPart>> STONE_PILLAR =
            mob("stone_pillar", GimmickPart::new, 1.0F, 2.4F, true, GimmickPart::sturdy, 0x8A7A68, 0xC060FF);
    public static final DeferredHolder<EntityType<?>, EntityType<GimmickPart>> GENERATOR =
            mob("generator", GimmickPart::new, 1.0F, 1.5F, true, () -> GimmickPart.attributes(80.0), 0x8A909A, 0xFF5A3A);
    public static final DeferredHolder<EntityType<?>, EntityType<GimmickPart>> SPIDER_DRONE =
            mob("spider_drone", GimmickPart::new, 0.7F, 0.5F, true, () -> GimmickPart.attributes(12.0), 0x8A909A, 0xFF3A3A);
    public static final DeferredHolder<EntityType<?>, EntityType<GimmickPart>> NIGHT_EGG =
            mob("night_egg", GimmickPart::new, 1.0F, 1.0F, true, () -> GimmickPart.attributes(40.0), 0x2A2E4A, 0x9AE0FF);
    public static final DeferredHolder<EntityType<?>, EntityType<GimmickPart>> SHADOW_BLADE =
            mob("shadow_blade", GimmickPart::new, 0.8F, 1.6F, true, () -> GimmickPart.attributes(30.0), 0x1A1424, 0xFF2A3A);
    public static final DeferredHolder<EntityType<?>, EntityType<GimmickPart>> RUNE_STONE =
            mob("rune_stone", GimmickPart::new, 1.0F, 1.8F, true, () -> GimmickPart.attributes(60.0), 0x7A8290, 0xFFD75A);
    public static final DeferredHolder<EntityType<?>, EntityType<GimmickPart>> KING_CROWN =
            mob("king_crown", GimmickPart::new, 0.8F, 0.7F, true, () -> GimmickPart.attributes(60.0), 0xC8A040, 0x3AFF6A);
    public static final DeferredHolder<EntityType<?>, EntityType<GimmickPart>> STONE_LANTERN =
            mob("stone_lantern", GimmickPart::new, 0.8F, 1.5F, true, () -> GimmickPart.attributes(60.0), 0xC8C4BC, 0xFFF6D0);
    public static final DeferredHolder<EntityType<?>, EntityType<GimmickPart>> WATER_SEAL =
            mob("water_seal", GimmickPart::new, 0.8F, 1.0F, true, () -> GimmickPart.attributes(40.0), 0xE8D8C0, 0x3AB0FF);
    public static final DeferredHolder<EntityType<?>, EntityType<GimmickPart>> CREEPER_EGG =
            mob("creeper_egg", GimmickPart::new, 0.8F, 0.9F, true, () -> GimmickPart.attributes(30.0), 0x4AB04A, 0x1A5A1A);
    public static final DeferredHolder<EntityType<?>, EntityType<GimmickPart>> CANDELABRA =
            mob("candelabra", GimmickPart::new, 0.8F, 1.7F, true, () -> GimmickPart.attributes(60.0), 0x3A3A40, 0xFF9A2A);
    public static final DeferredHolder<EntityType<?>, EntityType<GimmickPart>> VOID_CRYSTAL =
            mob("void_crystal", GimmickPart::new, 0.7F, 1.6F, true, () -> GimmickPart.attributes(40.0), 0x5A1A8A, 0xC080FF);
    public static final DeferredHolder<EntityType<?>, EntityType<GimmickPart>> WITHERED_ROOT =
            mob("withered_root", GimmickPart::new, 1.0F, 1.4F, true, () -> GimmickPart.attributes(80.0), 0x3A2A22, 0xC060FF);
    public static final DeferredHolder<EntityType<?>, EntityType<GimmickPart>> SPROUT =
            mob("sprout", GimmickPart::new, 0.6F, 0.7F, true, () -> GimmickPart.attributes(30.0), 0x5AA040, 0xFF9A3A);
    public static final DeferredHolder<EntityType<?>, EntityType<GimmickPart>> WHITE_FLOWER =
            mob("white_flower", GimmickPart::new, 0.8F, 0.9F, true, () -> GimmickPart.attributes(40.0), 0x5AA040, 0xF4F4FF);
    public static final DeferredHolder<EntityType<?>, EntityType<GimmickPart>> ELEMENT_CRYSTAL =
            mob("element_crystal", GimmickPart::new, 0.6F, 1.2F, true, () -> GimmickPart.attributes(30.0), 0xD8E8FF, 0x8AA0C8);
    public static final DeferredHolder<EntityType<?>, EntityType<GimmickPart>> YARN_BALL =
            mob("yarn_ball", GimmickPart::new, 1.2F, 1.2F, true, GimmickPart::small, 0xE86A8A, 0xFFE27A);

    // ------------------------------------------------------------ エンドの外側の島（jsn-Craft の虚ろの社・砦・天空の塔）
    public static final DeferredHolder<EntityType<?>, EntityType<UtsuroMusha>> UTSURO_MUSHA =
            mob("utsuro_musha", UtsuroMusha::new, 0.8F, 2.4F, false, UtsuroMusha::createAttributes, 0x2A1A40, 0xC890FF);
    public static final DeferredHolder<EntityType<?>, EntityType<UkiTourou>> UKI_TOUROU =
            mob("uki_tourou", UkiTourou::new, 0.7F, 1.2F, true, UkiTourou::createAttributes, 0xF0E4C8, 0xB070FF);
    public static final DeferredHolder<EntityType<?>, EntityType<ShishouKui>> SHISHOU_KUI =
            mob("shishou_kui", ShishouKui::new, 1.1F, 0.9F, false, ShishouKui::createAttributes, 0x2A2038, 0x9A6AE0);
    public static final DeferredHolder<EntityType<?>, EntityType<UtsuroTaisho>> UTSURO_TAISHO =
            mob("utsuro_taisho", UtsuroTaisho::new, 1.2F, 3.6F, false, UtsuroTaisho::createAttributes, 0x1A1028, 0xFFE080);
    public static final DeferredHolder<EntityType<?>, EntityType<OoTourou>> OO_TOUROU =
            mob("oo_tourou", OoTourou::new, 1.4F, 3.0F, true, OoTourou::createAttributes, 0xC8CBA0, 0xB070FF);
    public static final DeferredHolder<EntityType<?>, EntityType<ShishouJoou>> SHISHOU_JOOU =
            mob("shishou_joou", ShishouJoou::new, 1.8F, 1.6F, false, ShishouJoou::createAttributes, 0x120C1A, 0xE0C8FF);
    public static final DeferredHolder<EntityType<?>, EntityType<TokoyoMamoribito>> TOKOYO_MAMORIBITO =
            mob("tokoyo_mamoribito", TokoyoMamoribito::new, 1.2F, 3.8F, true, TokoyoMamoribito::createAttributes, 0xE8E4F4, 0xFFE080);

    /** 月うさぎ（おとなしい。ダンジョンモブではないので TYPES には入れない） */
    public static final DeferredHolder<EntityType<?>, EntityType<MoonRabbit>> MOON_RABBIT = ENTITY_TYPES.register("moon_rabbit",
            () -> EntityType.Builder.of(MoonRabbit::new, MobCategory.CREATURE).sized(0.5F, 0.7F).clientTrackingRange(8).build("moon_rabbit"));
    static {
        EGGS.add(ITEMS.register("moon_rabbit_spawn_egg", () -> new DeferredSpawnEggItem(MOON_RABBIT, 0xF8F6FF, 0xE04A6A, new Item.Properties())));
    }

    static {
        MID_BAR_COLOR.put("flame_squire", 0xFFFF6A20);
        MID_BAR_COLOR.put("blade_wyvern", 0xFFD080FF);
        MID_BAR_COLOR.put("blackwing_attendant", 0xFFD4A84A);
        MID_BAR_COLOR.put("foxfire_maiden", 0xFF7AB8FF);
        MID_BAR_COLOR.put("treant_warden", 0xFF6ACC4A);
        RENDER_SCALE.put("blade_wyvern", 1.5F);
        RENDER_SCALE.put("treant_warden", 1.3F);
        MID_BAR_COLOR.put("recon_drone", 0xFFFF5040);
        RENDER_SCALE.put("recon_drone", 1.3F);
        RENDER_SCALE.put("cog_tank", 1.2F);
        MID_BAR_COLOR.put("spore_nursery", 0xFF8AE06A);
        RENDER_SCALE.put("spore_nursery", 1.4F);
        RENDER_SCALE.put("venus_snapper", 1.3F);
        RENDER_SCALE.put("thorn_stag", 1.2F);
        MID_BAR_COLOR.put("void_scout", 0xFFC070FF);
        TRANSLUCENT.add("rift_wraith");
        MID_BAR_COLOR.put("boulder_golem", 0xFFC8A050);
        RENDER_SCALE.put("boulder_golem", 1.2F);
        RENDER_SCALE.put("stone_tortoise", 1.2F);
        MID_BAR_COLOR.put("thunder_lioness", 0xFFFFE04A);
        RENDER_SCALE.put("thunder_lioness", 1.4F);
        RENDER_SCALE.put("storm_lizard", 1.3F);
        TRANSLUCENT.add("spark_jelly");
        MID_BAR_COLOR.put("whirl_lynx", 0xFF7AF0B8);
        RENDER_SCALE.put("whirl_lynx", 1.4F);
        RENDER_SCALE.put("gale_eagle", 1.6F);
        TRANSLUCENT.add("tornado_spirit");
        MID_BAR_COLOR.put("shadow_apprentice", 0xFFB060FF);
        MID_BAR_COLOR.put("rotting_guard", 0xFF8ACC5A);
        RENDER_SCALE.put("rotting_guard", 1.25F);
        TRANSLUCENT.add("grave_wisp");
        MID_BAR_COLOR.put("frost_maiden", 0xFF6AC8FF);
        MID_BAR_COLOR.put("pack_alpha", 0xFFB8D8F0);
        RENDER_SCALE.put("pack_alpha", 1.5F);
        RENDER_SCALE.put("frostfang_bear", 1.3F);
        MID_BAR_COLOR.put("meteor_golem", 0xFFFF7A1A);
        RENDER_SCALE.put("meteor_golem", 1.3F);
        RENDER_SCALE.put("moon_wolf", 1.3F);
        RENDER_SCALE.put("shadow_ray", 1.5F);
        RENDER_SCALE.put("stardust", 1.5F);
        TRANSLUCENT.add("star_jelly");
        TRANSLUCENT.add("moon_shade");
        TRANSLUCENT.add("moon_ghost");
        RENDER_SCALE.put("gyokuto", 1.5F);
        RENDER_SCALE.put("kaguya", 1.4F);
        RENDER_SCALE.put("moon_envoy", 1.4F);
        TRANSLUCENT.add("kaguya");
        TRANSLUCENT.add("moon_envoy");
        for (String t : new String[]{"treasure_bowl", "treasure_branch", "treasure_robe", "treasure_jewel", "treasure_shell"}) RENDER_SCALE.put(t, 1.5F);
        MID_BAR_COLOR.put("crystal_guardian", 0xFFC89AFF);
        RENDER_SCALE.put("crystal_guardian", 1.3F);
        RENDER_SCALE.put("frost_spider", 1.2F);
        RENDER_SCALE.put("crystal_lizard", 1.4F);
        RENDER_SCALE.put("glow_bat", 1.2F);
        TRANSLUCENT.add("utsuro_musha");
        TRANSLUCENT.add("utsuro_taisho");
        TRANSLUCENT.add("tokoyo_mamoribito");
        MID_BAR_COLOR.put("utsuro_taisho", 0xFFC890FF);
        RENDER_SCALE.put("utsuro_taisho", 1.5F);
        MID_BAR_COLOR.put("oo_tourou", 0xFFB070FF);
        RENDER_SCALE.put("oo_tourou", 1.6F);
        MID_BAR_COLOR.put("shishou_joou", 0xFFE0C8FF);
        RENDER_SCALE.put("shishou_joou", 1.6F);
        MID_BAR_COLOR.put("tokoyo_mamoribito", 0xFFFFF0C0);
        RENDER_SCALE.put("tokoyo_mamoribito", 1.8F);
    }

    private static <T extends DungeonMob> DeferredHolder<EntityType<?>, EntityType<T>> mob(
            String id, EntityType.EntityFactory<T> factory, float w, float h, boolean fireImmune,
            Supplier<AttributeSupplier.Builder> attrs, int eggBg, int eggFg) {
        DeferredHolder<EntityType<?>, EntityType<T>> type = ENTITY_TYPES.register(id, () -> {
            EntityType.Builder<T> b = EntityType.Builder.of(factory, MobCategory.MONSTER).sized(w, h).clientTrackingRange(10);
            if (fireImmune) b = b.fireImmune();
            return b.build(id);
        });
        TYPES.put(id, type);
        ATTRS.put(id, attrs);
        EGGS.add(ITEMS.register(id + "_spawn_egg", () -> new DeferredSpawnEggItem(type, eggBg, eggFg, new Item.Properties())));
        return type;
    }

    public static void onAttributes(EntityAttributeCreationEvent event) {
        for (var e : TYPES.entrySet()) event.put(e.getValue().get(), ATTRS.get(e.getKey()).get().build());
        event.put(MOON_RABBIT.get(), MoonRabbit.createAttributes().build());
    }

    /** BossSetup から呼んで、このクラスを読み込ませる（ここの登録を有効にする） */
    public static void init() {}

    private ModDungeon() {}
}
