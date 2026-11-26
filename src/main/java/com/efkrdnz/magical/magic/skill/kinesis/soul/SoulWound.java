package com.efkrdnz.magical.magic.skill.kinesis.soul;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.magic.MagicDamageService;
import com.efkrdnz.magical.magic.MagicSkillDefinition;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/** What is done to a soul, as its body feels it: magic that no armour, shield or enchantment is in the way of. */
public final class SoulWound {
    public static final ResourceKey<DamageType> TYPE = ResourceKey.create(Registries.DAMAGE_TYPE,
            ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "soul_wound"));

    private SoulWound() {}

    public static DamageSource source(ServerLevel level, Entity direct, Entity causing) {
        return new DamageSource(level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(TYPE), direct, causing);
    }

    /** It lands whatever else has just landed. */
    public static void hurt(Entity causing, LivingEntity body, float amount, MagicSkillDefinition skill) {
        if (amount > 0.0F && body.isAlive() && body.level() instanceof ServerLevel level) {
            body.invulnerableTime = 0;
            MagicDamageService.hurt(body, source(level, causing, causing), amount, skill.id());
        }
    }
}
