package com.efkrdnz.magical.magic.primordial;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.entity.primordial.PrimordialEntity;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicDamageService;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingUseTotemEvent;

@EventBusSubscriber(modid = MagicalMod.MODID)
public final class PrimordialDamage {
    public static final ResourceKey<DamageType> TYPE = ResourceKey.create(Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath("magical", "primordial"));
    private PrimordialDamage() {}
    public static void hurt(PrimordialEntity cast, LivingEntity target, float damage) {
        if (!(cast.level() instanceof ServerLevel level) || cast.exempts(target.getId()) || target.isInvulnerable()) return;
        DamageSource source = new DamageSource(level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(TYPE), cast, cast.owner());
        MagicDamageService.hurt(target, source, damage, cast.skillId());
    }
    public static boolean finalEnding(DamageSource source) {
        return source.getDirectEntity() instanceof PrimordialEntity cast && cast.skillId().equals(MagicContent.DOOM.id());
    }
    @SubscribeEvent public static void totem(LivingUseTotemEvent event) {
        if (finalEnding(event.getSource()) || PrimordialUnnaming.blocks(event.getEntity())) event.setCanceled(true);
    }
}
