package com.efkrdnz.magical.magic.incantation;

import java.util.List;
import java.util.function.Consumer;
import net.minecraft.resources.ResourceLocation;

/**
 * What a held staff does to a press: scales its mana and its cooldown, adds to its breath, and stamps
 * every body it makes with the staff's potency and spread and each socketed modifier. Pure, so the
 * server's press and the Grimoire's reading agree.
 */
public record Imbuement(double manaScale, double rechargeScale, int extraBreath, double damage, double spread,
                        List<ResourceLocation> sockets) {

    /** Bare hands. */
    public static final Imbuement NONE = new Imbuement(1.0D, 1.0D, 0, 0.0D, 0.0D, List.of());

    public Imbuement {
        sockets = List.copyOf(sockets);
    }

    public static Imbuement of(StaffTier tier, List<ResourceLocation> sockets) {
        return new Imbuement(tier.manaScale(), tier.rechargeScale(), tier.extraBreath(), tier.damage(), tier.spread(), sockets);
    }

    /** The staff's own buffs with its sockets dark: what a press too poor to feed them gets. */
    public Imbuement withoutSockets() {
        return sockets.isEmpty() ? this : new Imbuement(manaScale, rechargeScale, extraBreath, damage, spread, List.of());
    }

    /** One body's state as it leaves the frame; a socket that is not a plain modifier stamps nothing. */
    public void stamp(ShotState state) {
        if (damage != 0.0D) {
            state.addDamage(damage);
        }
        if (spread != 0.0D) {
            state.addSpread(spread);
        }
        for (ResourceLocation socket : sockets) {
            Consumer<ShotState> effect = ModifierVerses.stampOf(socket);
            if (effect != null) {
                effect.accept(state);
            }
        }
    }

    /** What the sockets cost per press, before the staff's mana scale: each socketed modifier's own mana. */
    public int socketMana(VerseCatalogue catalogue) {
        int mana = 0;
        for (ResourceLocation socket : sockets) {
            Verse verse = catalogue.get(socket);
            if (verse != null && ModifierVerses.socketable(socket)) {
                mana += verse.mana();
            }
        }
        return mana;
    }

    public int cooldown(int ticks) {
        return Math.max(0, (int) Math.round(ticks * rechargeScale));
    }
}
