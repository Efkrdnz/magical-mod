package com.efkrdnz.magical.magic.skill.kinesis.soul;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.magic.status.MagicStatus;
import com.efkrdnz.magical.magic.status.MagicStatusService;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.ICancellableEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityMountEvent;
import net.neoforged.neoforge.event.entity.EntityTravelToDimensionEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.entity.player.PlayerXpEvent;
import net.neoforged.neoforge.event.level.BlockEvent;

/** Where the world meets a body without its soul, or a soul without its body. */
@EventBusSubscriber(modid = MagicalMod.MODID)
public final class SoulEvents {
    private SoulEvents() {}

    // ---- called from where the hands are told the same ----

    public static void tick(MinecraftServer server) {
        ReapService.tick(server);
        SiphonService.tick(server);
        SpiritService.tick(server);
        ExchangeService.tick(server);
    }

    /** Before the save: nobody is written down out of their body. */
    public static void stopping() {
        MinecraftServer server = net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer();
        if (server != null) {
            SpiritService.clear(server);
        }
        ExchangeService.clear();
    }

    public static void died(LivingEntity body, DamageSource source) {
        if (body instanceof ServerPlayer player) {
            SpiritService.end(player, false);
        }
        ReapService.died(body, source);
    }

    public static void leaving(ServerPlayer player) {
        SpiritService.end(player, true);
        ReapService.forget(player.getUUID());
    }

    // ---- a spirit ----

    /** First of all, with the finishers: a spirit has nothing to hurt. The void sends it home. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onHurt(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !SpiritService.isOut(player)) {
            return;
        }
        boolean isVoid = event.getSource().is(DamageTypes.FELL_OUT_OF_WORLD);
        if (isVoid) {
            SpiritService.home(player, false);
        }
        if (isVoid || !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onTarget(LivingChangeTargetEvent event) {
        LivingEntity wanted = event.getNewAboutToBeSetTarget();
        if (event.getEntity().level().isClientSide) {
            return;
        }
        LivingEntity instead = ExchangeService.hunts(event.getEntity(), wanted);
        instead = instead == null ? null : SpiritService.instead(instead);
        if (instead != wanted) {
            event.setNewAboutToBeSetTarget(instead);
        }
    }

    /** It has no hands of its own, and neither has a body nobody is in. */
    private static boolean handless(Player player) {
        return !Spirits.none(player.level().isClientSide) && Spirits.isOut(player)
                || !player.level().isClientSide && MagicStatusService.has(player, MagicStatus.SOULLESS);
    }

    private static void refuse(Player player, ICancellableEvent event) {
        if (handless(player)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onAttack(AttackEntityEvent event) {
        refuse(event.getEntity(), event);
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onUse(PlayerInteractEvent.RightClickBlock event) {
        refuse(event.getEntity(), event);
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onUse(PlayerInteractEvent.RightClickItem event) {
        refuse(event.getEntity(), event);
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onUse(PlayerInteractEvent.EntityInteract event) {
        refuse(event.getEntity(), event);
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onUse(PlayerInteractEvent.EntityInteractSpecific event) {
        refuse(event.getEntity(), event);
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onMine(PlayerInteractEvent.LeftClickBlock event) {
        refuse(event.getEntity(), event);
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onBreak(BlockEvent.BreakEvent event) {
        refuse(event.getPlayer(), event);
    }

    @SubscribeEvent
    public static void onPickup(ItemEntityPickupEvent.Pre event) {
        if (handless(event.getPlayer())) {
            event.setCanPickup(TriState.FALSE);
        }
    }

    @SubscribeEvent
    public static void onOrb(PlayerXpEvent.PickupXp event) {
        refuse(event.getEntity(), event);
    }

    @SubscribeEvent
    public static void onMount(EntityMountEvent event) {
        if (event.isMounting() && event.getEntityMounting() instanceof Player player && Spirits.isOut(player)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onTravel(EntityTravelToDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && SpiritService.isOut(player)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onSeen(PlayerEvent.StartTracking event) {
        if (event.getEntity() instanceof ServerPlayer viewer && event.getTarget() instanceof ServerPlayer player) {
            SpiritService.seen(viewer, player);
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            SpiritService.recover(player);
        }
    }

    // ---- a body ----

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide && event.getEntity() instanceof LivingEntity body) {
            SoulRules.joined(body);
            com.efkrdnz.magical.magic.skill.kinesis.puppet.PuppetWork.joined(body);
            com.efkrdnz.magical.magic.skill.kinesis.puppet.Ties.joined(body);
        }
    }
}
