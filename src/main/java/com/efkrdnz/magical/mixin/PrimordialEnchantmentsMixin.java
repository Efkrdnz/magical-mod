package com.efkrdnz.magical.mixin;

import com.efkrdnz.magical.magic.primordial.PrimordialUnnaming;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Gameplay iterations go silent; serialized enchantments and item tooltips remain intact. */
@Mixin(EnchantmentHelper.class)
public abstract class PrimordialEnchantmentsMixin {
    @Inject(method = "runIterationOnEquipment", at = @At("HEAD"), cancellable = true)
    private static void primordial$equipment(LivingEntity entity, EnchantmentHelper.EnchantmentInSlotVisitor visitor, CallbackInfo ci) {
        if (PrimordialUnnaming.blocks(entity)) ci.cancel();
    }
    @Inject(method = "runIterationOnItem(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/enchantment/EnchantmentHelper$EnchantmentVisitor;)V", at = @At("HEAD"), cancellable = true)
    private static void primordial$item(ItemStack item, EnchantmentHelper.EnchantmentVisitor visitor, CallbackInfo ci) {
        if (PrimordialUnnaming.blocksEnchantments(item)) ci.cancel();
    }
    @Inject(method = "runIterationOnItem(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/EquipmentSlot;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/enchantment/EnchantmentHelper$EnchantmentInSlotVisitor;)V", at = @At("HEAD"), cancellable = true)
    private static void primordial$slot(ItemStack item, EquipmentSlot slot, LivingEntity entity, EnchantmentHelper.EnchantmentInSlotVisitor visitor, CallbackInfo ci) {
        if (PrimordialUnnaming.blocks(entity)) ci.cancel();
    }
}
