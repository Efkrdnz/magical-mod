package com.efkrdnz.magical.boss.lacuna;

import com.efkrdnz.magical.MagicalMod;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;

/**
 * Puts a {@link Diminution} on a living body as one transient modifier per attribute, all under
 * one id, so a body is shrunk to exactly one factor and set whole again in one call. Transient:
 * nothing of it is saved, which is why the globe keeps its own record of who it shrank.
 */
public final class DiminutionService {

    /** The one modifier id every scaled attribute carries. */
    public static final ResourceLocation MODIFIER = ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "diminution");

    private DiminutionService() {}

    /** Shrinks a body to this factor of its size, replacing whatever factor it had. */
    public static void apply(LivingEntity body, double factor) {
        double s = Diminution.clamp(factor);
        if (s >= Diminution.WHOLE) {
            clear(body);
            return;
        }
        for (Diminution.Scaled scaled : Diminution.at(s)) {
            AttributeInstance instance = instance(body, scaled.attribute());
            if (instance != null) {
                instance.addOrUpdateTransientModifier(new AttributeModifier(MODIFIER, scaled.multiplier() - 1.0,
                        AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
            }
        }
        body.refreshDimensions();
    }

    /** Sets a body whole again. */
    public static void clear(LivingEntity body) {
        for (Diminution.Scaled scaled : Diminution.at(Diminution.WHOLE)) {
            AttributeInstance instance = instance(body, scaled.attribute());
            if (instance != null) {
                instance.removeModifier(MODIFIER);
            }
        }
        body.refreshDimensions();
    }

    /** The factor a body is shrunk to, read back off its scale. */
    public static double factor(LivingEntity body) {
        AttributeInstance scale = instance(body, "scale");
        if (scale == null) {
            return Diminution.WHOLE;
        }
        AttributeModifier modifier = scale.getModifier(MODIFIER);
        return modifier == null ? Diminution.WHOLE : modifier.amount() + 1.0;
    }

    private static AttributeInstance instance(LivingEntity body, String attribute) {
        Holder<Attribute> holder = BuiltInRegistries.ATTRIBUTE.get(ResourceLocation.withDefaultNamespace(attribute)).orElse(null);
        return holder == null ? null : body.getAttribute(holder);
    }
}
