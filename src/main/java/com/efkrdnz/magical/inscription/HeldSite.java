package com.efkrdnz.magical.inscription;

import com.efkrdnz.magical.network.InscriptionLivePayload;
import com.efkrdnz.magical.network.InscriptionLivePayload.Where;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/** An item somebody has on them. */
record HeldSite(ServerPlayer owner, InscriptionHolder holder, Place place) implements Site {
    private static final double SIGHT = 24.0D;

    @Override
    public ServerLevel level() {
        return owner.serverLevel();
    }

    @Override
    public Vec3 at() {
        return place.at(owner);
    }

    @Override
    public Vec3 end() {
        return place.end(owner);
    }

    /** From wherever it comes out to where the holder is looking. */
    @Override
    public Vec3 look(Vec3 origin) {
        return owner.getEyePosition().add(owner.getLookAngle().scale(SIGHT)).subtract(origin).normalize();
    }

    @Override
    public LivingEntity struck() {
        return holder.struck(place, owner.level().getGameTime());
    }

    @Override
    public LivingEntity striker() {
        return holder.striker(owner.level().getGameTime());
    }

    @Override
    public LivingEntity nearest(double reach) {
        return InscriptionInputs.nearest(owner, reach);
    }

    @Override
    public boolean loose() {
        return false;
    }

    @Override
    public Where where() {
        return Where.held(owner.getId(), place.ordinal());
    }

    @Override
    public void send(InscriptionLivePayload payload) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(owner, payload);
    }
}
