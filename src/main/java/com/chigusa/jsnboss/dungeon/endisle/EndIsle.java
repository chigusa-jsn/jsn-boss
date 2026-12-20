package com.chigusa.jsnboss.dungeon.endisle;

import com.chigusa.jsnboss.dungeon.DungeonMob;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

/** エンドの島の敵の共通：手下を呼ぶ */
final class EndIsle {
    /** owner のまわりに id の手下を n 体（近くに cap 体以上いれば呼ばない） */
    static void summon(DungeonMob owner, String id, int n, LivingEntity target, int cap) {
        if (!(owner.level() instanceof ServerLevel sl)) return;
        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.fromNamespaceAndPath("jsnboss", id));
        int near = sl.getEntitiesOfClass(Mob.class, owner.getBoundingBox().inflate(16), e -> e.isAlive() && e.getType() == type).size();
        for (int i = 0; i < n && near + i < cap; i++) {
            var e = type.create(sl);
            if (!(e instanceof Mob m)) return;
            double a = owner.getRandom().nextDouble() * Math.PI * 2;
            double x = owner.getX() + Math.cos(a) * 3, z = owner.getZ() + Math.sin(a) * 3;
            m.moveTo(x, owner.groundY(x, owner.getY() + 2, z), z, owner.getYRot(), 0);
            if (target != null) m.setTarget(target);
            sl.addFreshEntity(m);
            sl.sendParticles(net.minecraft.core.particles.ParticleTypes.REVERSE_PORTAL, x, m.getY() + 1, z, 30, 0.4, 0.8, 0.4, 0.05);
        }
    }

    private EndIsle() {}
}
