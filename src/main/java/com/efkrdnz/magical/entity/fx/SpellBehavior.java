package com.efkrdnz.magical.entity.fx;

import com.efkrdnz.magical.magic.MagicSkillDefinition;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
/**
 * Server-side behaviour of a {@link SpellEffectEntity}, registered per skill id in
 * {@link SpellBehaviors}. Stateless: all state lives in the entity's synced data / NBT.
 */
public interface SpellBehavior {
    /** Called once after spawn (server). */
    default void onSpawn(SpellEffectEntity entity) {
    }

    /** Called every server tick while alive. */
    void tick(SpellEffectEntity entity);

    /** Called when life runs out or the entity is discarded through {@link SpellEffectEntity#finish()}. */
    default void onExpire(SpellEffectEntity entity) {
    }

    /** Called after NBT load (chunk reload) so long-lived effects can re-acquire resources. */
    default void onLoad(SpellEffectEntity entity) {
    }

    /** Return true when the behaviour handled a counter and the controller must remain alive. */
    default boolean onCountered(SpellEffectEntity entity, ServerPlayer defender,
            MagicSkillDefinition counterSkill, Vec3 clashPosition) {
        return false;
    }

    /** Return true when the behaviour handled a Gluttony devour and the controller must remain alive. */
    default boolean onGluttonyCountered(SpellEffectEntity entity, ServerPlayer defender, Vec3 clashPosition) {
        return false;
    }
}
