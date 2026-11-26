package com.efkrdnz.magical.inscription;

import com.efkrdnz.magical.magic.service.Bodies;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Too much for the thing it came to. No block is broken, and nobody is killed by what is their own. */
final class InscriptionBurst {
    private static final float DAMAGE = 3.0F;
    private static final float DAMAGE_A_LEVEL = 4.0F;
    private static final double REACH = 1.5D;
    private static final double REACH_A_LEVEL = 0.5D;

    /** Whose own item is going off, while it is. */
    private static ServerPlayer under;

    private InscriptionBurst() {
    }

    static float damage(int level) {
        return DAMAGE + DAMAGE_A_LEVEL * level;
    }

    static double reach(int level) {
        return REACH + REACH_A_LEVEL * level;
    }

    static void at(Site site, Vec3 where, int level) {
        ServerPlayer owner = site.owner();
        ServerLevel world = site.level();
        InscriptionFx.burst(site, where, level);
        double reach = reach(level);
        for (LivingEntity body : Bodies.of(world, LivingEntity.class, new AABB(where, where).inflate(reach),
                body -> body != owner && body.isAlive() && !(body instanceof Player player && player.isSpectator()))) {
            if (body.getBoundingBox().distanceToSqr(where) <= reach * reach) {
                body.hurtServer(world, owner.damageSources().indirectMagic(owner, owner), damage(level));
            }
        }
        boolean near = owner.level() == world && owner.getBoundingBox().distanceToSqr(where) <= reach * reach;
        if (!site.loose() || near) {
            ServerPlayer before = under;
            under = owner;
            try {
                owner.hurtServer(world, owner.damageSources().magic(), damage(level));
            } finally {
                under = before;
            }
        }
    }

    /** Whether this is the owner of something that is going off. */
    static boolean under(LivingEntity body) {
        return body != null && body == under;
    }
}
