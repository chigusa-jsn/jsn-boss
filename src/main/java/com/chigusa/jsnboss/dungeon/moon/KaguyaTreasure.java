package com.chigusa.jsnboss.dungeon.moon;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;

/** 五つの難題の宝。kind：0 仏の御石の鉢／1 蓬莱の玉の枝／2 火鼠の皮衣／3 龍の首の珠／4 燕の子安貝 */
public class KaguyaTreasure extends KaguyaPart {
    public static final String[] NAMES = {"仏の御石の鉢", "蓬莱の玉の枝", "火鼠の皮衣", "龍の首の珠", "燕の子安貝"};
    public final int kind;

    public KaguyaTreasure(EntityType<? extends Monster> type, Level level, int kind) {
        super(type, level);
        this.kind = kind;
        setNoGravity(true);
        setCustomName(Component.literal("§e" + NAMES[kind]));
        setCustomNameVisible(true);
    }

    public static net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder createAttributes() {
        return partAttributes(30.0);
    }

    @Override
    protected void clientTick() {
        if (random.nextInt(6) == 0) level().addParticle(ParticleTypes.END_ROD, getRandomX(0.5), getY() + 0.3, getRandomZ(0.5), 0, 0.02, 0);
    }

    @Override
    protected void broken(Kaguya k) { k.treasureBroken(this); }
}
