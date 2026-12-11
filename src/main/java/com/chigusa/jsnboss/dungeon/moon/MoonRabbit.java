package com.chigusa.jsnboss.dungeon.moon;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * 月うさぎ（おとなしい）。月の地上をぴょんぴょん跳ねる。白玉米を持っているとついてくる。
 * 白玉米を渡すと、杵でお餅をついて白玉粉を2つくれる（1分に1回）。
 */
public class MoonRabbit extends PathfinderMob implements GeoEntity {
    private static final String NATURAL_TAG = com.chigusa.jsnboss.dungeon.DungeonMob.NATURAL_TAG;
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private int pounding;
    private int cooldown;
    /** 月の牧草で仲良くなった飼い主（いなければ null） */
    private java.util.UUID owner;

    public MoonRabbit(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 10.0).add(Attributes.MOVEMENT_SPEED, 0.3);
    }

    private static Item item(String id) {
        return BuiltInRegistries.ITEM.getOptional(ResourceLocation.fromNamespaceAndPath("jsn_craft", id)).orElse(null);
    }

    private static boolean isRice(ItemStack s) {
        Item rice = item("shiratama_rice");
        return rice != null && s.is(rice);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new PanicGoal(this, 1.6));
        goalSelector.addGoal(3, new TemptGoal(this, 1.1, MoonRabbit::isRice, false));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 6.0F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        Item hay = item("moon_hay");
        if (hay != null && stack.is(hay)) {                             // 月の牧草：ペットになる
            if (!level().isClientSide) {
                stack.consume(1, player);
                owner = player.getUUID();
                setPersistenceRequired();
                removeTag(NATURAL_TAG);
                if (level() instanceof ServerLevel sl) sl.sendParticles(ParticleTypes.HEART, getX(), getY() + 0.8, getZ(), 5, 0.3, 0.3, 0.3, 0);
                playSound(SoundEvents.RABBIT_AMBIENT, 1.0F, 1.5F);
                player.displayClientMessage(net.minecraft.network.chat.Component.literal("月うさぎがなついた！"), true);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (!isRice(stack)) return super.mobInteract(player, hand);
        if (pounding > 0 || cooldown > 0) return InteractionResult.sidedSuccess(level().isClientSide);
        if (!level().isClientSide) {
            stack.consume(1, player);
            pounding = 40;
            setPersistenceRequired();
            removeTag(NATURAL_TAG);
            getNavigation().stop();
            triggerAnim("main", "pound");
            playSound(SoundEvents.RABBIT_AMBIENT, 1.0F, 1.2F);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide) return;
        if (cooldown > 0) cooldown--;
        if (owner != null && pounding == 0 && tickCount % 10 == 0 && level().getPlayerByUUID(owner) instanceof Player o && o.isAlive()) {
            double d = distanceTo(o);
            if (d > 20) {
                teleportTo(o.getX() + random.nextGaussian(), o.getY(), o.getZ() + random.nextGaussian());
                getNavigation().stop();
            } else if (d > 5) getNavigation().moveTo(o, 1.3);
        }
        if (pounding > 0) {
            getNavigation().stop();
            if (pounding == 35 || pounding == 25 || pounding == 15) playSound(SoundEvents.WOOD_HIT, 1.0F, 0.9F);
            if (--pounding == 0) {
                Item flour = item("shiratama_flour");
                if (flour != null) spawnAtLocation(new ItemStack(flour, 2));
                if (level() instanceof ServerLevel sl) sl.sendParticles(ParticleTypes.HEART, getX(), getY() + 0.8, getZ(), 3, 0.3, 0.2, 0.3, 0);
                playSound(SoundEvents.RABBIT_JUMP, 1.0F, 1.3F);
                cooldown = owner != null ? 600 : 1200;              // ペットは30秒に1回
            }
        }
    }

    @Override
    public void addAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (owner != null) tag.putUUID("Owner", owner);
    }

    @Override
    public void readAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID("Owner")) owner = tag.getUUID("Owner");
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return getTags().contains(NATURAL_TAG);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        RawAnimation idle = RawAnimation.begin().thenLoop("animation.moon_rabbit.idle");
        RawAnimation walk = RawAnimation.begin().thenLoop("animation.moon_rabbit.walk");
        RawAnimation death = RawAnimation.begin().thenPlayAndHold("animation.moon_rabbit.death");
        AnimationController<MoonRabbit> main = new AnimationController<>(this, "main", 3, state -> {
            if (isDeadOrDying()) return state.setAndContinue(death);
            return state.setAndContinue(state.isMoving() ? walk : idle);
        });
        main.triggerableAnim("pound", RawAnimation.begin().thenPlay("animation.moon_rabbit.pound"));
        controllers.add(main);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
