package com.efkrdnz.magical.inscription;

import com.efkrdnz.magical.inscription.core.Charge;
import com.efkrdnz.magical.inscription.core.Part;
import com.efkrdnz.magical.inscription.core.Trigger;
import com.efkrdnz.magical.magic.MagicSinService;
import com.efkrdnz.magical.magic.PlayerMagicState;
import com.efkrdnz.magical.network.InscriptionActPayload;
import com.efkrdnz.magical.registry.MagicalAttachments;
import com.efkrdnz.magical.registry.MagicalSounds;
import com.efkrdnz.magical.tower.site.TowerGuard;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * The Inscription key: held it presses Buttons, tapped it throws Switches, tapped sneaking it pulls Pins,
 * and held sneaking it pours. It goes to the main hand's item if that has such a part, else to the other.
 */
final class InscriptionKey {
    static final int TAP_TICKS = 6;
    static final int POUR_A_TICK = 2;
    private static final int SWING_TICKS = 4;
    private static final int DOWN_TICKS = 2;
    private static final int POUR_SOUND_TICKS = 4;
    private static final int SYNC_TICKS = 5;

    private InscriptionKey() {
    }

    static void act(ServerPlayer player, InscriptionActPayload.Act act) {
        boolean press = act == InscriptionActPayload.Act.DOWN || act == InscriptionActPayload.Act.DOWN_SNEAKING;
        InscriptionHolder holder = press ? InscriptionRuntimes.begin(player) : InscriptionRuntimes.of(player);
        if (holder == null) {
            if (press) {
                // Says why, where that is why.
                TowerGuard.allowsMagic(player);
            }
            return;
        }
        long now = player.level().getGameTime();
        switch (act) {
            case DOWN -> down(holder, now, false);
            case DOWN_SNEAKING -> down(holder, now, true);
            case UP -> up(player, holder, now);
            case SWING -> {
                if (now - holder.lastSwing >= SWING_TICKS) {
                    holder.lastSwing = now;
                    InscriptionRuntimes.happened(player, Place.MAIN, Trigger.SWING);
                }
            }
        }
    }

    private static void down(InscriptionHolder holder, long now, boolean sneaking) {
        if (!holder.down && now - holder.lastDown >= DOWN_TICKS) {
            holder.down = true;
            holder.sneaking = sneaking;
            holder.lastDown = now;
        }
    }

    private static void up(ServerPlayer player, InscriptionHolder holder, long now) {
        boolean tap = holder.down && now - holder.lastDown < TAP_TICKS;
        boolean sneaking = holder.sneaking;
        stop(player, holder);
        if (tap && sneaking) {
            pull(player, holder);
        } else if (tap) {
            toggle(player, holder);
        }
    }

    private static void stop(ServerPlayer player, InscriptionHolder holder) {
        holder.down = false;
        holder.pouring = false;
        if (holder.owesSync) {
            holder.owesSync = false;
            player.getData(MagicalAttachments.MAGIC_STATE).sync(player);
        }
    }

    private static void toggle(ServerPlayer player, InscriptionHolder holder) {
        Place place = holder.with(Trigger.SWITCH);
        if (place != null) {
            ItemStack stack = place.stack(player);
            Charge charge = ChargeCodec.of(stack);
            ChargeCodec.set(stack, charge.switched(!charge.switched()));
            click(player, place, charge.switched() ? 0.9F : 1.15F);
        }
    }

    private static void pull(ServerPlayer player, InscriptionHolder holder) {
        for (Place place : Place.all()) {
            Working item = holder.running.get(place);
            ItemStack stack = place.stack(player);
            Charge charge = ChargeCodec.of(stack);
            if (item != null && item.run.has(Trigger.PIN) && !charge.pulled()) {
                ChargeCodec.set(stack, charge.pulled(true));
                click(player, place, 1.5F);
                return;
            }
        }
    }

    private static void click(ServerPlayer player, Place place, float pitch) {
        InscriptionFx.sound(player.serverLevel(), place.end(player), MagicalSounds.INSCRIPTION_SWITCH.get(), 0.6F, pitch);
    }

    // ---------------------------------------------------------------- pouring

    static void tick(ServerPlayer player, InscriptionHolder holder) {
        if (!holder.down || !holder.sneaking || player.level().getGameTime() - holder.lastDown < TAP_TICKS) {
            return;
        }
        for (Place place : Place.all()) {
            Working item = holder.running.get(place);
            if (item == null) {
                continue;
            }
            ItemStack stack = place.stack(player);
            Charge charge = ChargeCodec.of(stack);
            Part battery = charge.thirsty(item.run.circuit());
            if (battery != null) {
                pour(player, holder, place, stack, charge, battery);
                return;
            }
        }
        holder.pouring = false;
    }

    private static void pour(ServerPlayer player, InscriptionHolder holder, Place place, ItemStack stack, Charge charge, Part battery) {
        PlayerMagicState state = player.getData(MagicalAttachments.MAGIC_STATE);
        int amount = Math.min(POUR_A_TICK, charge.wants(battery));
        if (!MagicSinService.spendManaForSkill(player, state, amount)) {
            if (holder.pouring) {
                player.displayClientMessage(Component.translatable("message.magical.not_enough_mana"), true);
            }
            stop(player, holder);
            return;
        }
        holder.pouring = true;
        holder.owesSync = true;
        Charge next = charge.poured(battery, amount);
        ChargeCodec.set(stack, next);
        boolean full = next.full(battery) > charge.full(battery);
        long now = player.level().getGameTime();
        if (full || now % POUR_SOUND_TICKS == 0L) {
            InscriptionFx.poured(player.serverLevel(), place.end(player), Inscription.of(stack).drawing().light(), full);
        }
        if (full || now % SYNC_TICKS == 0L) {
            holder.owesSync = false;
            state.sync(player);
        }
    }
}
