package com.chigusa.jsnboss.dungeon.moon;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/** 月の敵が落とす月の素材（jsn_craft のアイテムを名前で探す。入っていなければ何も落とさない） */
public final class MoonLoot {
    /** chance の確率で、jsn_craft:&lt;id&gt; を min〜max 個落とす */
    public static void drop(LivingEntity mob, String id, int min, int max, float chance) {
        if (mob.getRandom().nextFloat() >= chance) return;
        BuiltInRegistries.ITEM.getOptional(ResourceLocation.fromNamespaceAndPath("jsn_craft", id)).ifPresent(item ->
                mob.spawnAtLocation(new ItemStack(item, min + mob.getRandom().nextInt(max - min + 1))));
    }

    private MoonLoot() {}
}
