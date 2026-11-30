package com.chigusa.jsnboss.registry;

import com.chigusa.jsnboss.BossConstants;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(BossConstants.MODID);

    /** テスト用のスポーンエッグ（黒地に溶岩色の斑点） */
    public static final DeferredItem<DeferredSpawnEggItem> FIRE_KNIGHT_SPAWN_EGG =
            ITEMS.register("fire_knight_spawn_egg",
                    () -> new DeferredSpawnEggItem(ModEntities.FIRE_KNIGHT, 0x1D1A24, 0xFF7A1C, new Item.Properties()));

    public static final DeferredItem<DeferredSpawnEggItem> ICE_WITCH_SPAWN_EGG =
            ITEMS.register("ice_witch_spawn_egg",
                    () -> new DeferredSpawnEggItem(ModEntities.ICE_WITCH, 0x1D2B53, 0x7FE3FF, new Item.Properties()));

    public static final DeferredItem<DeferredSpawnEggItem> ZOMBIE_KING_SPAWN_EGG =
            ITEMS.register("zombie_king_spawn_egg",
                    () -> new DeferredSpawnEggItem(ModEntities.ZOMBIE_KING, 0x4A1D4F, 0xC9A227, new Item.Properties()));

    public static final DeferredItem<DeferredSpawnEggItem> DARK_MAGE_SPAWN_EGG =
            ITEMS.register("dark_mage_spawn_egg",
                    () -> new DeferredSpawnEggItem(ModEntities.DARK_MAGE, 0x1B1426, 0xB06BFF, new Item.Properties()));

    public static final DeferredItem<DeferredSpawnEggItem> BLADE_DRAGON_SPAWN_EGG =
            ITEMS.register("blade_dragon_spawn_egg",
                    () -> new DeferredSpawnEggItem(ModEntities.BLADE_DRAGON, 0x17181F, 0xFF3048, new Item.Properties()));

    public static final DeferredItem<DeferredSpawnEggItem> WHITE_FOX_SPAWN_EGG =
            ITEMS.register("white_fox_spawn_egg",
                    () -> new DeferredSpawnEggItem(ModEntities.WHITE_FOX, 0xFBFAF6, 0xE0402A, new Item.Properties()));

    public static final DeferredItem<DeferredSpawnEggItem> YGGDRASIL_SPAWN_EGG =
            ITEMS.register("yggdrasil_spawn_egg",
                    () -> new DeferredSpawnEggItem(ModEntities.YGGDRASIL, 0x4A3524, 0x7AFFD0, new Item.Properties()));

    public static final DeferredItem<DeferredSpawnEggItem> YGGDRASIL_SPIRIT_SPAWN_EGG =
            ITEMS.register("yggdrasil_spirit_spawn_egg",
                    () -> new DeferredSpawnEggItem(ModEntities.YGGDRASIL_SPIRIT, 0xEEF4EE, 0x3CB878, new Item.Properties()));

    public static final DeferredItem<DeferredSpawnEggItem> KELPIE_SPAWN_EGG =
            ITEMS.register("kelpie_spawn_egg",
                    () -> new DeferredSpawnEggItem(ModEntities.KELPIE, 0x1F6670, 0x9FF6FF, new Item.Properties()));

    public static final DeferredItem<DeferredSpawnEggItem> SKELETON_TWINS_SPAWN_EGG =
            ITEMS.register("skeleton_twins_spawn_egg",
                    () -> new DeferredSpawnEggItem(ModEntities.SKELETON_TWIN_SWORD, 0x2E2A36, 0xD4E0E8, new Item.Properties()));

    public static final DeferredItem<DeferredSpawnEggItem> SKELETON_KNIGHT_SPAWN_EGG =
            ITEMS.register("skeleton_knight_spawn_egg",
                    () -> new DeferredSpawnEggItem(ModEntities.SKELETON_KNIGHT, 0x2E2A36, 0xC9A227, new Item.Properties()));

    public static final DeferredItem<DeferredSpawnEggItem> MINOTAUR_SPAWN_EGG =
            ITEMS.register("minotaur_spawn_egg",
                    () -> new DeferredSpawnEggItem(ModEntities.MINOTAUR, 0x5A3A2A, 0xC86BFF, new Item.Properties()));

    public static final DeferredItem<DeferredSpawnEggItem> MUSHROOM_KING_SPAWN_EGG =
            ITEMS.register("mushroom_king_spawn_egg",
                    () -> new DeferredSpawnEggItem(ModEntities.MUSHROOM_KING, 0xA8542A, 0x8FF0E0, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> GIANT_FROG_SPAWN_EGG =
            ITEMS.register("giant_frog_spawn_egg",
                    () -> new DeferredSpawnEggItem(ModEntities.GIANT_FROG, 0x4F7030, 0xC86BFF, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> NIGHT_BIRD_SPAWN_EGG =
            ITEMS.register("night_bird_spawn_egg",
                    () -> new DeferredSpawnEggItem(ModEntities.NIGHT_BIRD, 0x1C2234, 0x9FF0FF, new Item.Properties()));

    public static final DeferredItem<net.minecraft.world.item.BlockItem> END_ALTAR =
            ITEMS.registerSimpleBlockItem("end_altar", ModBlocks.END_ALTAR, new Item.Properties().rarity(net.minecraft.world.item.Rarity.EPIC));

    public static final DeferredItem<DeferredSpawnEggItem> FALLEN_VALKYRIE_SPAWN_EGG =
            ITEMS.register("fallen_valkyrie_spawn_egg",
                    () -> new DeferredSpawnEggItem(ModEntities.FALLEN_VALKYRIE, 0x3A3F4A, 0x9FF4FF, new Item.Properties()));

    public static final DeferredItem<DeferredSpawnEggItem> IRON_SPIDER_SPAWN_EGG =
            ITEMS.register("iron_spider_spawn_egg",
                    () -> new DeferredSpawnEggItem(ModEntities.IRON_SPIDER, 0x7A8089, 0xFF9A2A, new Item.Properties()));

    public static final DeferredItem<DeferredSpawnEggItem> FENRIR_SPAWN_EGG =
            ITEMS.register("fenrir_spawn_egg",
                    () -> new DeferredSpawnEggItem(ModEntities.FENRIR, 0x8F949C, 0xF0BC38, new Item.Properties()));

    public static final DeferredItem<DeferredSpawnEggItem> CREEPER_MOTHER_SPAWN_EGG =
            ITEMS.register("creeper_mother_spawn_egg",
                    () -> new DeferredSpawnEggItem(ModEntities.CREEPER_MOTHER, 0x4FA83A, 0xC23A2A, new Item.Properties()));

    public static final DeferredItem<DeferredSpawnEggItem> ENDER_SENTINEL_SPAWN_EGG =
            ITEMS.register("ender_sentinel_spawn_egg",
                    () -> new DeferredSpawnEggItem(ModEntities.ENDER_SENTINEL, 0x14101E, 0xC45CFF, new Item.Properties()));

    public static final DeferredItem<DeferredSpawnEggItem> ROCK_GIANT_SPAWN_EGG =
            ITEMS.register("rock_giant_spawn_egg",
                    () -> new DeferredSpawnEggItem(ModEntities.ROCK_GIANT, 0x7A7468, 0x4FE0A0, new Item.Properties()));

    public static final DeferredItem<DeferredSpawnEggItem> THUNDER_LION_SPAWN_EGG =
            ITEMS.register("thunder_lion_spawn_egg",
                    () -> new DeferredSpawnEggItem(ModEntities.THUNDER_LION, 0xC8923A, 0x7FE3FF, new Item.Properties()));

    public static final DeferredItem<DeferredSpawnEggItem> WIND_CAT_SPAWN_EGG =
            ITEMS.register("wind_cat_spawn_egg",
                    () -> new DeferredSpawnEggItem(ModEntities.WIND_CAT, 0xCDD6CF, 0x3AA688, new Item.Properties()));

    private ModItems() {}
}
