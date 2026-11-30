package com.efkrdnz.magical.inscription;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.inscription.core.Trigger;
import com.efkrdnz.magical.registry.MagicalDataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.inventory.GrindstoneMenu;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.GrindstoneEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

@EventBusSubscriber(modid = MagicalMod.MODID)
public final class InscriptionEvents {
    private InscriptionEvents() {
    }

    @SubscribeEvent
    public static void onTick(ServerTickEvent.Post event) {
        for (ServerPlayer player : event.getServer().getPlayerList().getPlayers()) {
            InscriptionRuntimes.tick(player);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            InscriptionRuntimes.forget(player);
            InscriptionService.forget(player);
            Cantrips.forget(player);
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            InscriptionRuntimes.forget(player);
            InscriptionService.shut(player);
        }
    }

    @SubscribeEvent
    public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            InscriptionService.shut(player);
        }
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent event) {
        InscriptionRuntimes.forgetAll();
    }

    @SubscribeEvent
    public static void onTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof ServerPlayer holder && event.getEntity() instanceof ServerPlayer viewer) {
            InscriptionRuntimes.show(holder, viewer);
        }
    }

    /** Nobody is killed by what they hold. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onBurst(LivingDamageEvent.Pre event) {
        if (InscriptionBurst.under(event.getEntity())) {
            event.setNewDamage(Math.min(event.getNewDamage(), Math.max(0.0F, event.getEntity().getHealth() - 1.0F)));
        }
    }

    @SubscribeEvent
    public static void onDamage(LivingDamageEvent.Post event) {
        if (event.getNewDamage() <= 0.0F) {
            return;
        }
        landed(event.getEntity(), event.getSource());
    }

    /**
     * A blow that landed on a body, whether its health took it or not: the victim's STRUCK and the
     * striker's STRIKE. Called from {@link #onDamage} for what reaches health, and from
     * {@code MagicGameplayEvents.onIncomingDamage} when the barrier or Mana Skin took the whole of
     * it - there nothing reaches health, no damage event carries a number above zero, and a
     * wielder struck through their barrier was never told they had been struck.
     */
    public static void landed(LivingEntity victim, DamageSource source) {
        if (victim instanceof ServerPlayer hurt && !InscriptionBurst.under(hurt)) {
            InscriptionRuntimes.struckBy(hurt, source.getEntity() instanceof LivingEntity striker ? striker : null);
            for (Place place : Place.all()) {
                InscriptionRuntimes.happened(hurt, place, Trigger.STRUCK);
            }
        }
        if (source.getEntity() instanceof ServerPlayer striker && striker != victim) {
            struck(striker, source, victim);
        }
    }

    /** The item that hurt it: what a blow was struck with, or what an arrow was shot from. */
    private static void struck(ServerPlayer striker, DamageSource source, LivingEntity victim) {
        ItemStack weapon = source.getWeaponItem();
        Inscription inscription = weapon == null ? null : Inscription.of(weapon);
        boolean blow = source.getDirectEntity() != striker || source.is(DamageTypes.PLAYER_ATTACK) || source.is(DamageTypes.MACE_SMASH);
        InscriptionHolder holder = InscriptionRuntimes.of(striker);
        if (inscription == null || holder == null || !blow) {
            return;
        }
        for (Place place : Place.all()) {
            Working item = holder.running.get(place);
            if (item != null && item.id.equals(inscription.id())) {
                holder.struck(place, victim, striker.level().getGameTime());
                holder.happened(place, Trigger.STRIKE);
                return;
            }
        }
    }

    // ---------------------------------------------------------------- the grindstone

    @SubscribeEvent
    public static void onGrind(GrindstoneEvent.OnPlaceItem event) {
        ItemStack only = only(event);
        if (only.isEmpty() && (Inscription.has(event.getTopItem()) || Inscription.has(event.getBottomItem()))) {
            // Two ground into one would lose what is cut into one of them.
            event.setCanceled(true);
        } else if (!only.isEmpty() && event.getOutput().isEmpty()) {
            // Only what is cut into it: its enchantments are the next grind's, or a mistake at the table costs both.
            ItemStack clean = only.copy();
            clean.remove(MagicalDataComponents.INSCRIPTION.get());
            clean.remove(MagicalDataComponents.INSCRIPTION_CHARGE.get());
            event.setOutput(clean);
            event.setXp(0);
        }
    }

    @SubscribeEvent
    public static void onGround(GrindstoneEvent.OnTakeItem event) {
        ItemStack only = only(event);
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (only.isEmpty() || server == null) {
            return;
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            // The event does not say whose stone it is. The stack is one player's and nobody else's.
            if (player.containerMenu instanceof GrindstoneMenu stone
                    && (stone.getSlot(GrindstoneMenu.INPUT_SLOT).getItem() == only || stone.getSlot(GrindstoneMenu.ADDITIONAL_SLOT).getItem() == only)) {
                InscriptionService.giveBack(player, Inscription.of(only));
                return;
            }
        }
    }

    /** The one inscribed item in it, if that is all there is. */
    private static ItemStack only(GrindstoneEvent event) {
        ItemStack top = event.getTopItem();
        ItemStack bottom = event.getBottomItem();
        ItemStack only = top.isEmpty() ? bottom : bottom.isEmpty() ? top : ItemStack.EMPTY;
        return Inscription.has(only) ? only : ItemStack.EMPTY;
    }
}
