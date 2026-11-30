package com.efkrdnz.magical.magic.golem;

import com.efkrdnz.magical.entity.blast.MagicExplosionEntity;
import com.efkrdnz.magical.entity.golem.GolemBoltEntity;
import com.efkrdnz.magical.entity.golem.GolemEntity;
import com.efkrdnz.magical.entity.verse.VerseBodyEntity;
import com.efkrdnz.magical.magic.Apex;
import com.efkrdnz.magical.magic.MagicAttribute;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicSkillDefinition;
import javax.annotation.Nullable;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.common.Tags;

/**
 * The attribute a hit arrived in, or null for a hit with none (a blade, an arrow, a fall), which a
 * golem meets with its stone ({@link GolemNature#physical}).
 *
 * <p>Asked in order of how sure the answer is: a blast says its own attribute, a golem's bolt or
 * blow its golem's, an incantation's body its school; then the skill the damage funnel or a spell's
 * own entity names ({@link Apex#skillOf}); and last the vanilla tags, so lava and a fire aspect sword
 * are Fire, drowning is Water, and a splash of harming is Arcane.
 */
public final class GolemDamage {
    private GolemDamage() {}

    @Nullable
    public static MagicAttribute attributeOf(DamageSource source) {
        MagicAttribute carried = carriedBy(source.getDirectEntity());
        if (carried != null) {
            return carried;
        }
        ResourceLocation skill = Apex.skillOf(source);
        if (skill != null) {
            MagicSkillDefinition definition = MagicContent.get(skill);
            if (definition != null) {
                return definition.attribute();
            }
        }
        if (source.getDirectEntity() == source.getEntity() && source.getEntity() instanceof GolemEntity golem) {
            return golem.attribute();
        }
        if (source.is(DamageTypeTags.IS_FIRE)) {
            return MagicAttribute.FIRE;
        }
        if (source.is(DamageTypeTags.IS_DROWNING)) {
            return MagicAttribute.WATER;
        }
        if (source.is(Tags.DamageTypes.IS_MAGIC)) {
            return MagicAttribute.ARCANE;
        }
        return null;
    }

    @Nullable
    private static MagicAttribute carriedBy(@Nullable Entity entity) {
        if (entity instanceof MagicExplosionEntity blast) {
            return blast.spec().attribute();
        }
        if (entity instanceof GolemBoltEntity bolt) {
            return bolt.attribute();
        }
        if (entity instanceof VerseBodyEntity verse) {
            return MagicAttribute.fromSchool(verse.school());
        }
        return null;
    }
}
