package com.efkrdnz.magical.inscription;

import com.efkrdnz.magical.network.InscriptionLivePayload;
import com.efkrdnz.magical.network.InscriptionLivePayload.Where;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/** A machine, as the circuit in its core sees it: nobody holds it, and it looks the way its head looks. */
record MachineSite(MachineBlockEntity machine, ServerPlayer owner, ServerLevel level) implements Site {
    @Override
    public Vec3 at() {
        return machine.muzzle();
    }

    @Override
    public Vec3 end() {
        return machine.muzzle();
    }

    @Override
    public Vec3 look(Vec3 origin) {
        return machine.lookFrom(origin);
    }

    @Override
    public LivingEntity struck() {
        return null;
    }

    @Override
    public LivingEntity striker() {
        return null;
    }

    @Override
    public LivingEntity nearest(double reach) {
        return machine.nearest(owner, reach);
    }

    @Override
    public boolean loose() {
        return true;
    }

    @Override
    public Where where() {
        return Where.placed(machine.getBlockPos());
    }

    @Override
    public void send(InscriptionLivePayload payload) {
        PacketDistributor.sendToPlayersTrackingChunk(level, new ChunkPos(machine.getBlockPos()), payload);
    }

    @Override
    public boolean holdsFire() {
        return machine.holdsFire();
    }

    @Override
    public double reach() {
        return machine.reach();
    }
}
