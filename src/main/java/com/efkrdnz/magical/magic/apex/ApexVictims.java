package com.efkrdnz.magical.magic.apex;

import com.efkrdnz.magical.MagicalConfig;
import com.efkrdnz.magical.magic.service.Bodies;
import com.efkrdnz.magical.magic.service.SkillTargets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The only body scan a catastrophe may use. */
public final class ApexVictims {
    public static final int CAP = 64;
    private ApexVictims() {}

    public static List<LivingEntity> scan(ServerLevel level, ApexCast cast, AABB box) {
        Entity caster = cast.caster();
        Vec3 centre = box.getCenter();
        List<LivingEntity> out = new ArrayList<>();
        for (LivingEntity body : Bodies.of(level, LivingEntity.class, box, LivingEntity::isAlive)) {
            if (body == caster || SkillTargets.isOwnedBy(caster, body) || cast.acquittal().spares(level, body)) {
                continue;
            }
            // a creature's allies are its kind (a golem's are golems); a player's teammates only by config
            if ((MagicalConfig.APEX_SPARES_TEAMMATES.get() || !(caster instanceof net.minecraft.world.entity.player.Player))
                    && caster.isAlliedTo(body)) {
                continue;
            }
            out.add(body);
        }
        out.sort(Comparator.comparingDouble(body -> body.distanceToSqr(centre)));
        return out.size() <= CAP ? out : List.copyOf(out.subList(0, CAP));
    }
}
