package com.efkrdnz.magical.inscription;

import com.efkrdnz.magical.inscription.core.Engine;
import com.efkrdnz.magical.inscription.core.Trigger;
import com.efkrdnz.magical.magic.skill.kinesis.soul.SpiritService;
import com.efkrdnz.magical.magic.primordial.PrimordialUnnaming;
import com.efkrdnz.magical.magic.status.MagicStatus;
import com.efkrdnz.magical.magic.status.MagicStatusService;
import com.efkrdnz.magical.tower.site.TowerGuard;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Inscribed items on somebody, a holder at a time. Each is a {@link Working}, stepped every two ticks;
 * what is in it is on its stack. It stops when it is put away, and its current with it.
 */
public final class InscriptionRuntimes {
    /** How many of one holder's run at once. */
    private static final int MOST = 8;
    private static final Map<UUID, InscriptionHolder> HOLDERS = new HashMap<>();

    private InscriptionRuntimes() {
    }

    // ---------------------------------------------------------------- what others ask

    static InscriptionHolder of(ServerPlayer player) {
        return HOLDERS.get(player.getUUID());
    }

    /** Whether anything inscribed runs for them at all. */
    static boolean allows(ServerPlayer player) {
        return player.isAlive() && !player.isSpectator() && !TowerGuard.forbidsMagic(player) && !SpiritService.isOut(player)
                && !MagicStatusService.has(player, MagicStatus.SOULLESS) && !PrimordialUnnaming.blocks(player);
    }

    static void forget(ServerPlayer player) {
        InscriptionHolder holder = HOLDERS.remove(player.getUUID());
        if (holder != null) {
            for (Place place : Place.all()) {
                stop(player, holder, place);
            }
        }
    }

    static void forgetAll() {
        HOLDERS.clear();
    }

    /** Somebody who has just come near is told what is alight. */
    static void show(ServerPlayer holder, ServerPlayer viewer) {
        InscriptionHolder kept = of(holder);
        if (kept != null) {
            kept.running.forEach((place, item) -> PacketDistributor.sendToPlayer(viewer, item.now(new HeldSite(holder, kept, place))));
        }
    }

    // ---------------------------------------------------------------- a tick

    static void tick(ServerPlayer player) {
        InscriptionHolder holder = of(player);
        if (holder != null && (holder.dimension != player.level().dimension() || !allows(player))) {
            forget(player);
            holder = null;
        }
        if (holder == null) {
            holder = begin(player);
        }
        if (holder == null) {
            return;
        }
        for (Place place : Place.all()) {
            refresh(player, holder, place);
        }
        InscriptionKey.tick(player, holder);
        if (player.level().getGameTime() % Engine.TICKS_A_STEP == 0L) {
            step(player, holder);
        }
        if (holder.running.isEmpty() && !holder.down) {
            forget(player);
        }
    }

    /** What they hold begins to run, if it is inscribed and may, or null. A key can be pressed before the tick that sees it. */
    static InscriptionHolder begin(ServerPlayer player) {
        InscriptionHolder holder = of(player);
        if (holder == null && holdsOne(player) && allows(player)) {
            holder = new InscriptionHolder(player.level().dimension());
            HOLDERS.put(player.getUUID(), holder);
            for (Place place : Place.all()) {
                refresh(player, holder, place);
            }
        }
        return holder;
    }

    private static boolean holdsOne(ServerPlayer player) {
        for (Place place : Place.all()) {
            if (place.running(player) != null) {
                return true;
            }
        }
        return false;
    }

    private static void refresh(ServerPlayer player, InscriptionHolder holder, Place place) {
        Working item = holder.running.get(place);
        ItemStack stack = place.stack(player);
        if (item != null && item.still(stack) && place.running(player) != null) {
            return;
        }
        stop(player, holder, place);
        if (place.running(player) != null && holder.running.size() < MOST) {
            holder.running.put(place, Working.begin(stack));
        }
    }

    private static void stop(ServerPlayer player, InscriptionHolder holder, Place place) {
        Working item = holder.running.remove(place);
        holder.takeMoments(place);
        if (item != null) {
            item.over(new HeldSite(player, holder, place));
        }
    }

    /** What runs in this hand goes on running somewhere else. Null when nothing does. */
    static Working release(ServerPlayer player, Place place) {
        InscriptionHolder holder = begin(player);
        Working item = holder == null ? null : holder.running.get(place);
        if (item != null) {
            stop(player, holder, place);
        }
        return item;
    }

    // ---------------------------------------------------------------- a step

    private static void step(ServerPlayer player, InscriptionHolder holder) {
        Place button = holder.down && !holder.sneaking ? holder.with(Trigger.BUTTON) : null;
        for (Place place : Place.all()) {
            Working item = holder.running.get(place);
            if (item != null) {
                step(player, holder, place, item, place == button || grips(player, place));
            }
        }
    }

    private static void step(ServerPlayer player, InscriptionHolder holder, Place place, Working item, boolean button) {
        ItemStack stack = place.stack(player);
        int triggers = InscriptionInputs.read(player, item.run, ChargeCodec.of(stack), button, holder.takeMoments(place));
        boolean spent = item.step(stack, triggers, new HeldSite(player, holder, place));
        if (spent && stack.getItem() instanceof InscribedShellItem) {
            stop(player, holder, place);
            InscriptionFx.broken(player.serverLevel(), place.end(player), stack);
            stack.shrink(1);
        }
    }

    /** A shell that is held tight has its button down. */
    private static boolean grips(ServerPlayer player, Place place) {
        return place.isHand() && player.isUsingItem() && player.getUseItem().getItem() instanceof InscribedShellItem
                && player.getUsedItemHand() == (place == Place.MAIN ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND);
    }

    /** Something momentary happened to the item in this place. */
    static void happened(ServerPlayer player, Place place, Trigger moment) {
        InscriptionHolder holder = of(player);
        if (holder != null && holder.running.containsKey(place)) {
            holder.happened(place, moment);
        }
    }

    static void struckBy(ServerPlayer player, LivingEntity striker) {
        InscriptionHolder holder = of(player);
        if (holder != null && striker != null) {
            holder.struckBy(striker, player.level().getGameTime());
        }
    }
}
