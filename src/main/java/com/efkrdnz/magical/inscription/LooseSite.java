package com.efkrdnz.magical.inscription;

import com.efkrdnz.magical.magic.service.SkillTargets;
import com.efkrdnz.magical.network.InscriptionLivePayload;
import com.efkrdnz.magical.network.InscriptionLivePayload.Where;
import com.efkrdnz.magical.tower.site.TowerGuard;
import com.efkrdnz.magical.tower.site.TowerShape;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * An inscribed thing nobody is holding.
 *
 * @param body the thing itself, or null for a block
 * @param way  where it casts when it is aimed at nobody
 */
record LooseSite(ServerPlayer owner, ServerLevel level, Vec3 at, Vec3 way, LivingEntity struck, Entity body, BlockPos block) implements Site {
    /** How many of one owner's are set loose in one level at once. */
    static final int MOST = 24;
    /** How often whoever has come near is told again what is alight. */
    static final int TELL_EVERY = 40;

    /** Whoever it is, if they are here to have it run for them, or null. */
    static ServerPlayer owner(ServerLevel level, UUID owner, Vec3 at) {
        ServerPlayer player = owner == null ? null : level.getServer().getPlayerList().getPlayer(owner);
        boolean here = player != null && player.level() == level && InscriptionRuntimes.allows(player);
        return here && TowerGuard.zoneAt(level, at.x, at.y, at.z) == TowerShape.Zone.OUTSIDE ? player : null;
    }

    @Override
    public Vec3 end() {
        return at;
    }

    @Override
    public Vec3 look(Vec3 origin) {
        return way;
    }

    @Override
    public LivingEntity striker() {
        return null;
    }

    @Override
    public LivingEntity nearest(double reach) {
        for (LivingEntity hostile : SkillTargets.hostilesWithin(level, owner, at, reach)) {
            Vec3 to = hostile.getBoundingBox().getCenter();
            boolean clear = level.clip(new ClipContext(at, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, hostile)).getType()
                    == HitResult.Type.MISS;
            if (clear) {
                return hostile;
            }
        }
        return null;
    }

    @Override
    public boolean loose() {
        return true;
    }

    @Override
    public Where where() {
        return body == null ? Where.placed(block) : Where.loose(body.getId());
    }

    @Override
    public void send(InscriptionLivePayload payload) {
        if (body != null) {
            PacketDistributor.sendToPlayersTrackingEntity(body, payload);
        } else {
            PacketDistributor.sendToPlayersTrackingChunk(level, new ChunkPos(block), payload);
        }
    }
}
