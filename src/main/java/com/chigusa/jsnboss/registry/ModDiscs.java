package com.chigusa.jsnboss.registry;

import com.chigusa.jsnboss.BossConstants;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.JukeboxSong;
import net.minecraft.world.item.Rarity;
import net.neoforged.neoforge.registries.DeferredItem;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static com.chigusa.jsnboss.registry.ModItems.ITEMS;

/**
 * ボス曲のレコード。曲は全部オリジナルなので、ジュークボックスで流せる。
 * 曲の中身は data/jsnboss/jukebox_song/&lt;曲&gt;.json（tools/disc_gen.py で作る）。ボスを倒すと落とす。
 */
public final class ModDiscs {
    /** 曲の名前（sounds の music.&lt;名前&gt;）。ボス図鑑の順 */
    public static final List<String> SONGS = List.of(
            "fire_knight", "ice_witch", "zombie_king", "dark_mage", "blade_dragon", "white_fox", "wind_cat",
            "thunder_lion", "rock_giant", "ender_sentinel", "creeper_mother", "fenrir", "iron_spider",
            "fallen_valkyrie", "yggdrasil", "spirit_phase4", "spirit_phase5", "kelpie", "skeleton_twins", "minotaur", "night_bird", "ascended_dragon", "giant_frog", "mushroom_king");

    public static final Map<String, DeferredItem<Item>> DISCS = new LinkedHashMap<>();

    static {
        for (String song : SONGS) {
            ResourceKey<JukeboxSong> key = ResourceKey.create(Registries.JUKEBOX_SONG, BossConstants.id(song));
            DISCS.put(song, ITEMS.register("music_disc_" + song,
                    () -> new Item(new Item.Properties().stacksTo(1).rarity(Rarity.RARE).jukeboxPlayable(key))));
        }
    }

    public static void init() {}

    private ModDiscs() {}
}
