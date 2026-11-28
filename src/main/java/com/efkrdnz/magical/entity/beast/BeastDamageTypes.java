package com.efkrdnz.magical.entity.beast;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.magic.physics.SpellNature;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;

/**
 * A beast's lightning. Vanilla lightning's death message and its {@code is_lightning} tag, so what
 * resists lightning resists it; the causing entity is always the beast, so the kill and the ward
 * check both know whose it was. Its nature is PLASMA, read by the Space laws and by another beast's
 * resistance.
 */
public final class BeastDamageTypes {
    public static final ResourceKey<DamageType> BEAST_LIGHTNING = ResourceKey.create(Registries.DAMAGE_TYPE,
            ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "beast_lightning"));

    public static final int LIGHTNING_NATURES = SpellNature.PLASMA.bit();

    /**
     * A beast's fire: vanilla burning's death message and its {@code is_fire} tag, so what does not
     * burn is not hurt; the causing entity is the beast. Its natures are COMBUSTION and HEAT.
     */
    public static final ResourceKey<DamageType> BEAST_FIRE = ResourceKey.create(Registries.DAMAGE_TYPE,
            ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "beast_fire"));

    public static final int FIRE_NATURES = SpellNature.mask(SpellNature.COMBUSTION, SpellNature.HEAT);

    /**
     * A beast's cold (the Rimeplume Owl's gaze, quills and screech): vanilla freezing's death message
     * and its {@code is_freezing} tag, so what does not freeze is spared what freezing spares. Its
     * nature is COLD.
     */
    public static final ResourceKey<DamageType> BEAST_FROST = ResourceKey.create(Registries.DAMAGE_TYPE,
            ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "beast_frost"));

    public static final int FROST_NATURES = SpellNature.COLD.bit();

    private BeastDamageTypes() {
    }

    /** {@code direct} is the ember, the burning ground or the ring that landed, or null for the beast itself. */
    public static DamageSource fire(ServerLevel level, Entity direct, Entity beast) {
        return new DamageSource(level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(BEAST_FIRE),
                direct == null ? beast : direct, beast);
    }

    /** {@code direct} is the quill or shard that landed, or null for the owl itself. */
    public static DamageSource frost(ServerLevel level, Entity direct, Entity beast) {
        return new DamageSource(level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(BEAST_FROST),
                direct == null ? beast : direct, beast);
    }

    /** {@code direct} is the bolt, trail or arc that landed, or null when the beast struck itself. */
    public static DamageSource lightning(ServerLevel level, Entity direct, Entity beast) {
        return new DamageSource(level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(BEAST_LIGHTNING),
                direct == null ? beast : direct, beast);
    }
}
