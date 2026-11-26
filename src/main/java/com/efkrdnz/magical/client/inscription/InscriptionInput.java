package com.efkrdnz.magical.client.inscription;

import com.efkrdnz.magical.client.MagicalKeyMappings;
import com.efkrdnz.magical.inscription.Inscription;
import com.efkrdnz.magical.inscription.Place;
import com.efkrdnz.magical.inscription.core.Carry;
import com.efkrdnz.magical.network.InscriptionActPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

/** The Inscription key and the attack key, as the server hears of them. It is told only with something inscribed on them. */
public final class InscriptionInput {
    private static boolean down;
    private static boolean attackDown;
    private static boolean swung;

    private InscriptionInput() {
    }

    /** From the attack half of the interaction event: the press itself, not the mining that goes on while it is held. */
    public static void onAttack() {
        swung |= !attackDown;
    }

    public static void tick(Minecraft minecraft) {
        LocalPlayer player = minecraft.player;
        boolean works = player != null && minecraft.screen == null && !player.isSpectator() && runsAny(player);
        boolean press = works && MagicalKeyMappings.WORK_INSCRIPTION.isDown();
        if (press != down) {
            down = press;
            if (player != null) {
                send(!press ? InscriptionActPayload.Act.UP
                        : player.isShiftKeyDown() ? InscriptionActPayload.Act.DOWN_SNEAKING : InscriptionActPayload.Act.DOWN);
            }
        }
        if (swung && works && Place.MAIN.running(player) != null) {
            send(InscriptionActPayload.Act.SWING);
        }
        swung = false;
        attackDown = player != null && minecraft.options.keyAttack.isDown();
    }

    private static boolean runsAny(LocalPlayer player) {
        for (Place place : Place.all()) {
            if (place.running(player) != null) {
                return true;
            }
        }
        return false;
    }

    private static void send(InscriptionActPayload.Act act) {
        PacketDistributor.sendToServer(new InscriptionActPayload(act));
    }
}
