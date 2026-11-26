package com.efkrdnz.magical.magic.skill.kinesis.rend;

import com.efkrdnz.magical.boss.unwaking.UnwakingCapabilities;
import com.efkrdnz.magical.entity.rend.TearEntity;
import com.efkrdnz.magical.entity.rend.TearEntity.State;
import com.efkrdnz.magical.magic.CounterableSkillThreat;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.PlayerMagicState;
import com.efkrdnz.magical.magic.SpacePocketService;
import com.efkrdnz.magical.magic.SpaceWalkerSeals;
import com.efkrdnz.magical.magic.SpaceWaypoint;
import com.efkrdnz.magical.magic.kinesis.KinesisService;
import com.efkrdnz.magical.magic.kinesis.rend.GateMath;
import com.efkrdnz.magical.magic.kinesis.rend.TearSize;
import com.efkrdnz.magical.magic.kinesis.rend.TearSize.Kind;
import com.efkrdnz.magical.magic.mind.DreamService;
import com.efkrdnz.magical.magic.service.HeldEntityService;
import com.efkrdnz.magical.magic.skill.kinesis.KinesisHand;
import com.efkrdnz.magical.network.RendSnapPayload;
import com.efkrdnz.magical.registry.MagicalAttachments;
import com.efkrdnz.magical.registry.MagicalChunkTickets;
import com.efkrdnz.magical.registry.MagicalSounds;
import com.efkrdnz.magical.tower.site.TowerGuard;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;

/**
 * One wielder's gate: two ends that are one place, or the seam the first of them waits as. The wielder
 * chooses where it goes while they pull: {@code Join}, which is this opening and the next, or one of
 * Space Walker's waypoints. The chunks of both ends are held while the pair stands; a seam holds none
 * and is only a place remembered.
 */
final class GateService {
    private static final int SEAM_TICKS = 12000;
    private static final double STEP_UP = 1.1D;

    /** Where a seam keeps its place. */
    private record Seam(ResourceKey<Level> dimension, Vec3 at, float yaw, float height, long until) {}

    private record Ticket(ServerLevel level, UUID owner, ChunkPos chunk) {
        void hold(boolean held) {
            MagicalChunkTickets.REND_GATES.forceChunk(level, owner, chunk.x, chunk.z, held, true);
        }
    }

    private final List<Ticket> tickets = new ArrayList<>();
    private TearEntity near;
    private TearEntity far;
    private long until;
    private Seam seam;
    private TearEntity seamShown;
    private int choice;

    // ---- which ----

    boolean has(TearEntity tear) {
        return tear == near || tear == far || tear == seamShown;
    }

    List<TearEntity> standing() {
        List<TearEntity> all = new ArrayList<>();
        for (TearEntity tear : new TearEntity[] {near, far, seamShown}) {
            if (TearService.live(tear)) {
                all.add(tear);
            }
        }
        return all;
    }

    TearEntity other(TearEntity tear) {
        return tear == near ? far : tear == far ? near : null;
    }

    /** It is not ours any more: something else is ending it. */
    void release(TearEntity tear) {
        if (tear == near || tear == far) {
            near = null;
            far = null;
            letGo();
        } else if (tear == seamShown) {
            seamShown = null;
            seam = null;
        }
    }

    void close() {
        closePair();
        closeSeam();
    }

    private void closePair() {
        for (TearEntity tear : new TearEntity[] {near, far}) {
            if (tear != null) {
                tear.close();
            }
        }
        near = null;
        far = null;
        letGo();
    }

    private void closeSeam() {
        if (seamShown != null) {
            seamShown.close();
        }
        seamShown = null;
        seam = null;
    }

    private void letGo() {
        tickets.forEach(ticket -> ticket.hold(false));
        tickets.clear();
    }

    private void hold(ServerPlayer player, ServerLevel level, Vec3 at) {
        Ticket ticket = new Ticket(level, player.getUUID(), new ChunkPos(BlockPos.containing(at)));
        ticket.hold(true);
        tickets.add(ticket);
    }

    void tick(MinecraftServer server, long now) {
        if ((near != null || far != null) && (now >= until || !TearService.live(near) || !TearService.live(far))) {
            closePair();
        }
        if (seam == null) {
            return;
        }
        if (now >= seam.until()) {
            closeSeam();
            return;
        }
        ServerLevel level = server.getLevel(seam.dimension());
        if (!TearService.live(seamShown) && level != null && now % 20 == 0 && level.isPositionEntityTicking(BlockPos.containing(seam.at()))) {
            ServerPlayer owner = seamShown == null ? null : server.getPlayerList().getPlayer(seamShown.owner());
            if (owner != null) {
                seamShown = TearEntity.open(owner, level, seam.at(), seam.yaw(), State.SEAM, TearEntity.SEAM_WIDTH, seam.height());
            }
        }
    }

    // ---- where to ----

    private static List<SpaceWaypoint> waypoints(ServerPlayer player) {
        PlayerMagicState state = player.getData(MagicalAttachments.MAGIC_STATE);
        return state.hasUnlocked(MagicContent.SPACE_WALKER.id()) ? state.spaceWaypoints() : List.of();
    }

    void choose(ServerPlayer player, int step) {
        choice = Math.floorMod(choice + step, waypoints(player).size() + 1);
    }

    private SpaceWaypoint chosen(ServerPlayer player) {
        List<SpaceWaypoint> all = waypoints(player);
        return choice >= 1 && choice <= all.size() ? all.get(choice - 1) : null;
    }

    Component where(ServerPlayer player) {
        SpaceWaypoint waypoint = chosen(player);
        if (waypoint != null) {
            return Component.translatable("message.magical.kinesis.rend.to_waypoint", waypoint.name(), SpaceWalkerSeals.prettyDimension(waypoint.dimension()));
        }
        return Component.translatable("message.magical.kinesis.rend." + (seam == null ? "to_seam" : "to_join"));
    }

    private static ServerLevel level(MinecraftServer server, SpaceWaypoint waypoint) {
        ResourceLocation id = ResourceLocation.tryParse(waypoint.dimension());
        return id == null ? null : server.getLevel(ResourceKey.create(Registries.DIMENSION, id));
    }

    /** Why a door or a gate may not open here, or go where it would; null when it may. */
    Component refusal(ServerPlayer player, TearEntity tear, TearSize size) {
        Component sealed = Component.translatable("message.magical.kinesis.rend.sealed");
        ServerLevel here = player.serverLevel();
        if (forbidden(here, player.position()) || forbidden(here, tear.face(), size.width())) {
            return sealed;
        }
        if (size.kind() == Kind.DOOR) {
            return player.server.getLevel(SpacePocketService.POCKET_DIMENSION) == null
                    ? Component.translatable("message.magical.pocket_missing_dimension")
                    : UnwakingCapabilities.refuseTravel(player, SpacePocketService.POCKET_DIMENSION) ? sealed : null;
        }
        SpaceWaypoint waypoint = chosen(player);
        ServerLevel there = waypoint != null ? level(player.server, waypoint) : seam != null ? player.server.getLevel(seam.dimension()) : here;
        Vec3 at = waypoint != null ? Vec3.atBottomCenterOf(waypoint.pos()) : seam != null ? seam.at() : player.position();
        return there == null || forbidden(there, at) || UnwakingCapabilities.refuseTravel(player, there.dimension()) ? sealed : null;
    }

    /** In the middle of an opening or at either side of it, which can be blocks from where its wielder stands. */
    private static boolean forbidden(ServerLevel level, GateMath.Face face, double width) {
        Vec3 side = face.right().scale(width * 0.5D);
        return forbidden(level, face.at()) || forbidden(level, face.at().add(side)) || forbidden(level, face.at().subtract(side));
    }

    static boolean forbidden(ServerLevel level, Vec3 at) {
        return SpaceWalkerSeals.isSealed(level.dimension()) || DreamService.isDream(level, at.x, at.z)
                || TowerGuard.protects(level, BlockPos.containing(at)) || TowerGuard.inAura(level, at);
    }

    // ---- opening ----

    void open(ServerPlayer player, TearEntity tear, TearSize size, long now) {
        float wide = (float) size.width();
        float high = (float) size.height();
        SpaceWaypoint waypoint = chosen(player);
        if (waypoint != null) {
            ServerLevel there = level(player.server, waypoint);
            Vec3 at = Vec3.atBottomCenterOf(waypoint.pos()).add(0.0D, TearSize.BELOW, 0.0D);
            pair(player, tear, there, at, player.getYRot(), wide, high, now);
        } else if (seam != null) {
            Seam other = seam;
            closeSeam();
            pair(player, tear, player.server.getLevel(other.dimension()), other.at(), other.yaw(), wide, high, now);
        } else {
            closePair();
            seam = new Seam(tear.level().dimension(), tear.position(), tear.yaw(), Math.min(high, 4.0F), now + SEAM_TICKS);
            seamShown = tear;
            tear.become(State.SEAM, TearEntity.SEAM_WIDTH, seam.height());
            player.displayClientMessage(Component.translatable("message.magical.kinesis.rend.seam"), true);
        }
    }

    private void pair(ServerPlayer player, TearEntity tear, ServerLevel there, Vec3 at, float yaw, float wide, float high, long now) {
        closePair();
        if (there == null) {
            tear.close();
            return;
        }
        hold(player, player.serverLevel(), tear.position());
        hold(player, there, at);
        there.getChunkAt(BlockPos.containing(at));
        near = tear;
        near.become(State.GATE, wide, high);
        far = TearEntity.open(player, there, at, yaw, State.GATE, wide, high);
        if (far == null) {
            closePair();
            return;
        }
        until = now + Kind.GATE.life();
        near.setFarSky(sky(there, at));
        far.setFarSky(sky(player.serverLevel(), tear.position()));
        there.playSound(null, at.x, at.y, at.z, MagicalSounds.REND_OPEN.get(), SoundSource.PLAYERS, 1.6F, 0.9F);
    }

    private static int sky(ServerLevel level, Vec3 at) {
        return level.getBiome(BlockPos.containing(at)).value().getSkyColor() & 0xFFFFFF;
    }

    // ---- through ----

    boolean carry(ServerPlayer wielder, TearEntity from, Entity entity, Vec3 at, Vec3 way) {
        TearEntity to = other(from);
        if (!TearService.live(to) || !(to.level() instanceof ServerLevel there) || !passes(wielder, entity, there)) {
            return false;
        }
        GateMath.Face in = from.face();
        GateMath.Face out = to.face();
        Vec3 middle = GateMath.out(in, out, at, way);
        Vec3 target = middle.subtract(0.0D, entity.getBbHeight() * 0.5D, 0.0D);
        if (entity instanceof ServerPlayer player) {
            target = room(player, there, target);
            if (target == null) {
                player.displayClientMessage(Component.translatable("message.magical.kinesis.rend.no_room_there"), true);
                return false;
            }
        }
        if (HeldEntityService.isHeld(entity)) {
            HeldEntityService.release(entity);
        }
        KinesisHand.letGoOf(wielder, entity);
        Vec3 velocity = GateMath.turn(in, out, entity instanceof ServerPlayer ? way : entity.getDeltaMovement());
        float yaw = entity.getYRot() + to.yaw() - from.yaw();
        Entity arrived = entity.teleport(new TeleportTransition(there, target, velocity, yaw, entity.getXRot(), TeleportTransition.DO_NOTHING));
        if (arrived == null) {
            return false;
        }
        arrived.fallDistance = 0.0F;
        arrived.setDeltaMovement(velocity);
        arrived.hasImpulse = true;
        arrived.hurtMarked = true;
        if (arrived == entity && !(arrived instanceof ServerPlayer)) {
            RendSnapPayload.send(arrived.getSelfAndPassengers().filter(one -> !(one instanceof ServerPlayer)).toList());
        }
        to.passed(arrived);
        there.playSound(null, middle.x, middle.y, middle.z, MagicalSounds.REND_PASS.get(), SoundSource.PLAYERS, 0.7F, 1.0F);
        from.level().playSound(null, at.x, at.y, at.z, MagicalSounds.REND_PASS.get(), SoundSource.PLAYERS, 0.7F, 0.9F);
        return true;
    }

    private static boolean passes(ServerPlayer wielder, Entity entity, ServerLevel there) {
        boolean isThing = entity instanceof ServerPlayer || entity == wielder.getVehicle() || KinesisService.movable(wielder, entity);
        if (!isThing || entity instanceof Projectile && entity instanceof CounterableSkillThreat) {
            return false;
        }
        HeldEntityService.Hold hold = HeldEntityService.get(entity);
        if (hold != null && !wielder.getUUID().equals(hold.holder)) {
            return false;
        }
        return entity.getSelfAndPassengers().allMatch(one -> mayTravel(one, there));
    }

    private static boolean mayTravel(Entity entity, ServerLevel there) {
        if (entity.getType().is(Tags.EntityTypes.BOSSES) || UnwakingCapabilities.controlled(entity)) {
            return false;
        }
        return !(entity instanceof ServerPlayer player) || !UnwakingCapabilities.refuseTravel(player, there.dimension());
    }

    /** Where a player fits at the far end: there, or a step up from it; null for nowhere. */
    private static Vec3 room(ServerPlayer player, ServerLevel there, Vec3 at) {
        AABB box = player.getBoundingBox().move(at.subtract(player.position())).deflate(1.0E-3D);
        for (double up = 0.0D; up <= STEP_UP; up += 0.275D) {
            if (there.noCollision(player, box.move(0.0D, up, 0.0D))) {
                return at.add(0.0D, up, 0.0D);
            }
        }
        return null;
    }
}
