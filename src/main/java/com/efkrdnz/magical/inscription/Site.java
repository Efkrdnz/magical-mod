package com.efkrdnz.magical.inscription;

import com.efkrdnz.magical.network.InscriptionLivePayload;
import com.efkrdnz.magical.network.InscriptionLivePayload.Where;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Where an inscribed item runs: in a hand, on a body, thrown, or set on a wall. */
interface Site {
    /** Whose magic it is: who holds it, or who threw or placed it. */
    ServerPlayer owner();

    ServerLevel level();

    /** Where what it casts comes out. */
    Vec3 at();

    /** Where what it throws off is seen, clear of its holder's own eyes. */
    Vec3 end();

    /** The way it casts when it is not aimed at anybody: where its holder looks, or the way it is going. */
    Vec3 look(Vec3 origin);

    /** What it last struck, or null once that is too long ago. */
    LivingEntity struck();

    /** Who last struck its holder, or null. */
    LivingEntity striker();

    /** The nearest hostile in sight, or null. */
    LivingEntity nearest(double reach);

    /** Nobody is holding it. */
    boolean loose();

    Where where();

    void send(InscriptionLivePayload payload);

    /** Nothing may leave it now: a turret still turning toward what it means to hit. */
    default boolean holdsFire() {
        return false;
    }

    /** How far a caster aimed at the nearest enemy looks for one. */
    default double reach() {
        return InscriptionCast.NEAREST_REACH;
    }
}
