package com.chigusa.jsnboss.client;

import com.chigusa.jsnboss.BossConstants;
import com.chigusa.jsnboss.entity.AbstractBoss;
import com.chigusa.jsnboss.registry.ModEntities;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;

/** クライアント側：描画の登録と、画面の揺れ */
public final class BossClientEvents {

    @EventBusSubscriber(modid = BossConstants.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class ModBus {
        @SubscribeEvent
        public static void registerParticles(net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent event) {
            event.registerSpriteSet(com.chigusa.jsnboss.vfx.ModParticles.SPELL_CIRCLE.get(), SpellCircleParticle.Provider::new);
        }

        @SubscribeEvent
        public static void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
            event.registerLayerDefinition(AscendedDragonRenderer.LAYER, AscendedDragonRenderer::createLayer);
        }

        @SubscribeEvent
        public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
            // 五つ首の終焉竜のために、エンダードラゴンの見た目を置き換える（ふつうのドラゴンは今までどおり）
            event.registerEntityRenderer(net.minecraft.world.entity.EntityType.ENDER_DRAGON, AscendedDragonRenderer::new);
            event.registerEntityRenderer(ModEntities.FIRE_KNIGHT.get(), FireKnightRenderer::new);
            // ダンジョンモブはどれも同じ作り（entity/<id> のモデル・アニメ・テクスチャ）
            for (var e : com.chigusa.jsnboss.registry.ModDungeon.TYPES.entrySet()) {
                String id = e.getKey();
                @SuppressWarnings("unchecked")
                var type = (net.minecraft.world.entity.EntityType<com.chigusa.jsnboss.dungeon.DungeonMob>) (Object) e.getValue().get();
                float shadow = type.getWidth() * 0.6F;
                float scale = com.chigusa.jsnboss.registry.ModDungeon.RENDER_SCALE.getOrDefault(id, 1.0F);
                event.registerEntityRenderer(type, ctx -> new DungeonMobRenderer(ctx, id, shadow, scale));
            }
            event.registerEntityRenderer(com.chigusa.jsnboss.registry.ModDungeon.MOON_RABBIT.get(), MoonRabbitRenderer::new);
            // 火の玉・斬撃・火柱はパーティクルで見せるので、モデルは描かない
            event.registerEntityRenderer(ModEntities.KNIGHT_FIREBALL.get(), NoopRenderer::new);
            event.registerEntityRenderer(ModEntities.FLAME_SLASH.get(), NoopRenderer::new);
            event.registerEntityRenderer(ModEntities.FIRE_PILLAR.get(), NoopRenderer::new);

            event.registerEntityRenderer(ModEntities.ICE_WITCH.get(), IceWitchRenderer::new);
            event.registerEntityRenderer(ModEntities.ICE_WITCH_CLONE.get(), IceWitchRenderer::new);
            event.registerEntityRenderer(ModEntities.ICE_SPEAR.get(), NoopRenderer::new);
            event.registerEntityRenderer(ModEntities.ICE_SPIKE.get(), NoopRenderer::new);
            event.registerEntityRenderer(ModEntities.FROST_FIELD.get(), NoopRenderer::new);

            event.registerEntityRenderer(ModEntities.ZOMBIE_KING.get(), ZombieKingRenderer::new);
            event.registerEntityRenderer(ModEntities.SHOCKWAVE.get(), NoopRenderer::new);
            event.registerEntityRenderer(ModEntities.GRAVE_HAND.get(), NoopRenderer::new);

            event.registerEntityRenderer(ModEntities.DARK_MAGE.get(), DarkMageRenderer::new);
            event.registerEntityRenderer(ModEntities.DARK_ORB.get(), NoopRenderer::new);

            event.registerEntityRenderer(ModEntities.BLADE_DRAGON.get(), BladeDragonRenderer::new);
            event.registerEntityRenderer(ModEntities.FLYING_SWORD.get(), FlyingSwordRenderer::new);
            event.registerEntityRenderer(ModEntities.BLADE_SPIKE.get(), BladeSpikeRenderer::new);

            event.registerEntityRenderer(ModEntities.WHITE_FOX.get(), WhiteFoxRenderer::new);
            event.registerEntityRenderer(ModEntities.WHITE_FOX_CLONE.get(), WhiteFoxRenderer::new);
            event.registerEntityRenderer(ModEntities.FOXFIRE.get(), NoopRenderer::new);
            event.registerEntityRenderer(ModEntities.LIGHT_PILLAR.get(), NoopRenderer::new);
            event.registerEntityRenderer(ModEntities.LIGHT_SWORD.get(), LightSwordRenderer::new);

            event.registerEntityRenderer(ModEntities.WIND_CAT.get(), WindCatRenderer::new);
            event.registerEntityRenderer(ModEntities.WIND_BLADE.get(), NoopRenderer::new);
            event.registerEntityRenderer(ModEntities.TORNADO.get(), NoopRenderer::new);

            event.registerEntityRenderer(ModEntities.THUNDER_LION.get(), ThunderLionRenderer::new);
            event.registerEntityRenderer(ModEntities.LIGHTNING_MARK.get(), NoopRenderer::new);
            event.registerEntityRenderer(ModEntities.GROUND_BOLT.get(), NoopRenderer::new);

            event.registerEntityRenderer(ModEntities.ROCK_GIANT.get(), RockGiantRenderer::new);
            event.registerEntityRenderer(ModEntities.ROCK_PILLAR.get(), RockPillarRenderer::new);
            event.registerEntityRenderer(ModEntities.BOULDER.get(), BoulderRenderer::new);
            event.registerEntityRenderer(ModEntities.FISSURE.get(), NoopRenderer::new);

            event.registerEntityRenderer(ModEntities.ENDER_SENTINEL.get(), EnderSentinelRenderer::new);
            event.registerEntityRenderer(ModEntities.DRONE_SHOT.get(), NoopRenderer::new);
            event.registerEntityRenderer(ModEntities.BLACK_HOLE.get(), NoopRenderer::new);

            event.registerEntityRenderer(ModEntities.CREEPER_MOTHER.get(), CreeperMotherRenderer::new);
            event.registerEntityRenderer(ModEntities.MINE.get(), MineRenderer::new);
            event.registerEntityRenderer(ModEntities.CHAIN_BLAST.get(), NoopRenderer::new);

            event.registerEntityRenderer(ModEntities.FENRIR.get(), FenrirRenderer::new);

            event.registerEntityRenderer(ModEntities.IRON_SPIDER.get(), IronSpiderRenderer::new);
            event.registerEntityRenderer(ModEntities.MISSILE.get(), NoopRenderer::new);

            event.registerEntityRenderer(ModEntities.FALLEN_VALKYRIE.get(), FallenValkyrieRenderer::new);
            event.registerEntityRenderer(ModEntities.FEATHER_SHOT.get(), NoopRenderer::new);

            event.registerEntityRenderer(ModEntities.YGGDRASIL.get(), YggdrasilRenderer::new);
            event.registerEntityRenderer(ModEntities.GOLDEN_FRUIT.get(), GoldenFruitRenderer::new);
            event.registerEntityRenderer(ModEntities.YGGDRASIL_SPIRIT.get(), YggdrasilSpiritRenderer::new);
            event.registerEntityRenderer(ModEntities.SPIRIT_FAIRY.get(), SpiritFairyRenderer::new);

            event.registerEntityRenderer(ModEntities.KELPIE.get(), KelpieRenderer::new);
            event.registerEntityRenderer(ModEntities.BUBBLE.get(), BubbleRenderer::new);
            event.registerEntityRenderer(ModEntities.SKELETON_TWIN_SWORD.get(), ctx -> new SimpleBossRenderer<>(ctx, "skeleton_twin_sword", 0.6F));
            event.registerEntityRenderer(ModEntities.SKELETON_TWIN_BOW.get(), ctx -> new SimpleBossRenderer<>(ctx, "skeleton_twin_bow", 0.6F));
            event.registerEntityRenderer(ModEntities.SKELETON_KNIGHT.get(), ctx -> new SimpleBossRenderer<>(ctx, "skeleton_knight", 0.9F));
            event.registerEntityRenderer(ModEntities.GIANT_FROG.get(), GiantFrogRenderer::new);
            event.registerEntityRenderer(ModEntities.MUSHROOM_KING.get(), MushroomKingRenderer::new);
            event.registerEntityRenderer(ModEntities.MUSHROOM_MINION.get(), MushroomKingRenderer.Minion::new);
            event.registerEntityRenderer(ModEntities.NIGHT_BIRD.get(), ctx -> new SimpleBossRenderer<>(ctx, "night_bird", 1.5F));
            event.registerEntityRenderer(ModEntities.MINOTAUR.get(), ctx -> new SimpleBossRenderer<>(ctx, "minotaur", 1.4F));
            event.registerEntityRenderer(ModEntities.MINOTAUR_AXE.get(), ctx -> new SimpleBossRenderer<>(ctx, "minotaur_axe", 0.9F));
            event.registerEntityRenderer(ModEntities.MINOTAUR_BOW.get(), ctx -> new SimpleBossRenderer<>(ctx, "minotaur_bow", 0.8F));
            event.registerEntityRenderer(ModEntities.MINOTAUR_MAGIC.get(), ctx -> new SimpleBossRenderer<>(ctx, "minotaur_magic", 0.6F));

            VariantRenderers.register(event);
        }
    }

    @EventBusSubscriber(modid = BossConstants.MODID, value = Dist.CLIENT)
    public static final class GameBus {
        private static final double SHAKE_RANGE = 24.0;

        /** 近くのボスが地面を叩いたら、距離に応じてカメラを揺らす */
        @SubscribeEvent
        public static void onCamera(ViewportEvent.ComputeCameraAngles event) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null || mc.level == null) return;
            float strength = 0.0F;
            for (AbstractBoss knight : mc.level.getEntitiesOfClass(AbstractBoss.class,
                    mc.player.getBoundingBox().inflate(SHAKE_RANGE))) {
                int shake = knight.getShake();
                if (shake <= 0) continue;
                float falloff = 1.0F - (float) (knight.distanceTo(mc.player) / SHAKE_RANGE);
                strength = Math.max(strength, Math.min(1.0F, shake / 10.0F) * Math.max(0.0F, falloff));
            }
            if (strength <= 0.0F) return;
            double time = mc.player.tickCount + event.getPartialTick();
            event.setPitch((float) (event.getPitch() + Math.sin(time * 2.7) * strength * 2.5));
            event.setYaw((float) (event.getYaw() + Math.cos(time * 3.1) * strength * 2.0));
            event.setRoll((float) (event.getRoll() + Math.sin(time * 1.9) * strength * 1.5));
        }
    }

    private BossClientEvents() {}
}
