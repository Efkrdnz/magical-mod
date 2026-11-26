package com.efkrdnz.magical.magic.kinesis;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.magic.skill.kinesis.BrawlService;
import com.efkrdnz.magical.magic.skill.kinesis.FinishService;
import com.efkrdnz.magical.magic.skill.kinesis.GuardService;
import com.efkrdnz.magical.magic.skill.kinesis.ReadyHands;
import com.efkrdnz.magical.magic.skill.kinesis.puppet.StringCuts;
import com.efkrdnz.magical.magic.skill.kinesis.puppet.PuppetWork;
import com.efkrdnz.magical.magic.skill.kinesis.puppet.StringService;
import com.efkrdnz.magical.magic.skill.kinesis.rend.CrackService;
import com.efkrdnz.magical.magic.skill.kinesis.soul.SoulEvents;
import com.efkrdnz.magical.magic.skill.kinesis.sound.ResoundService;
import com.efkrdnz.magical.magic.skill.kinesis.steel.BladeCatch;
import com.efkrdnz.magical.magic.skill.kinesis.steel.SwordhandService;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Where the world tells the Esper line something: the ready hands' own tick and the blows they take,
 * and the ends of a session - nothing a mind holds outlives the server or the wielder's logging out.
 */
@EventBusSubscriber(modid = MagicalMod.MODID)
public final class KinesisEvents {
    private KinesisEvents() {}

    /** Before the apex casts are dropped, so a Great Puppet still has its session to give its ground back through. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onServerStoppingFirst(ServerStoppingEvent event) {
        com.efkrdnz.magical.magic.skill.kinesis.puppet.GreatPuppetService.settleAll(event.getServer());
    }

    /** Before the save, or a held mob is written to disk without its gravity and hangs there for good. */
    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        KinesisService.clear();
        ReadyHands.clear();
        SoulEvents.stopping();
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        ReadyHands.tick(event.getServer());
        CrackService.tick(event.getServer());
        SoulEvents.tick(event.getServer());
        ResoundService.tick(event.getServer());
        SwordhandService.tick(event.getServer());
        StringService.tick(event.getServer());
        com.efkrdnz.magical.magic.skill.kinesis.puppet.GreatPuppetService.tick(event.getServer());
        PuppetWork.tick(event.getServer());
        com.efkrdnz.magical.magic.skill.kinesis.puppet.Ties.tick(event.getServer());
    }

    /** First of all: a body in a finisher is out of play, and neither hurts nor is hurt. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onBlowAtAFinisher(LivingIncomingDamageEvent event) {
        if (FinishService.refuses(event.getEntity(), event.getSource())) {
            event.setCanceled(true);
        }
    }

    /** Before anyone else hears of a death that is to be put off, or they would hear of it twice. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onDying(LivingDeathEvent event) {
        if (!event.getEntity().level().isClientSide && FinishService.dying(event.getEntity(), event.getSource())) {
            event.setCanceled(true);
        }
    }

    /** Before the barrier, the passives and the sins have spent anything on a blow that does not land. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof ServerPlayer victim && (GuardService.takes(victim, event.getSource(), event.getAmount())
                || BladeCatch.takes(victim, event.getSource(), event.getAmount()))
                || GuardService.takesForVow(event.getEntity(), event.getSource(), event.getAmount())) {
            event.setCanceled(true);
        }
    }

    /** With a weapon that has been caught there is nothing to strike with. */
    @SubscribeEvent
    public static void onAttack(AttackEntityEvent event) {
        if (!event.getEntity().level().isClientSide && !BladeCatch.mayStrike(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    /** A fall the hands end costs its wielder nothing. */
    @SubscribeEvent
    public static void onFall(LivingFallEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && BrawlService.fell(player, event.getDistance())) {
            event.setCanceled(true);
        }
    }

    /** What a blast reaches of a string is burnt through. */
    @SubscribeEvent
    public static void onBlast(ExplosionEvent.Detonate event) {
        if (event.getLevel() instanceof ServerLevel level) {
            StringCuts.blast(level, event.getExplosion().center(), event.getExplosion().radius());
            com.efkrdnz.magical.magic.skill.kinesis.puppet.GreatPuppetService.blast(level, event.getExplosion().center(), event.getExplosion().radius());
        }
    }

    /** Last, because a death may still be bought out of; dying mends the hands. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            ReadyHands.forget(player.getUUID());
        }
        if (!event.getEntity().level().isClientSide) {
            FinishService.died(event.getEntity(), event.getSource());
            SoulEvents.died(event.getEntity(), event.getSource());
        }
    }

    /** The clocks are still running: the client that has just come back is told. */
    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            ReadyHands.tell(player);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        KinesisService.forget(event.getEntity().getUUID());
        ReadyHands.away(event.getEntity().getUUID());
        CrackService.forget(event.getEntity().getUUID());
        ResoundService.forget(event.getEntity().getUUID());
        SwordhandService.forget(event.getEntity().getUUID());
        if (event.getEntity() instanceof ServerPlayer player) {
            SoulEvents.leaving(player);
        }
    }
}
