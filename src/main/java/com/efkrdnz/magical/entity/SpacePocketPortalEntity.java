package com.efkrdnz.magical.entity;

import com.efkrdnz.magical.magic.SpacePocketService;
import com.efkrdnz.magical.magic.SpaceWalkerService;
import com.efkrdnz.magical.magic.service.Bodies;
import com.efkrdnz.magical.registry.MagicalEntities;
import com.efkrdnz.magical.magic.skill.kinesis.rend.PocketExits;
import com.efkrdnz.magical.magic.skill.kinesis.rend.TearService;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class SpacePocketPortalEntity extends Entity {
    public static final int MODE_ENTRY_PORTAL = 0;
    public static final int MODE_EXIT_DOOR = 1;

    private static final EntityDataAccessor<Integer> MODE = SynchedEntityData.defineId(SpacePocketPortalEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> LIFE = SynchedEntityData.defineId(SpacePocketPortalEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> RADIUS = SynchedEntityData.defineId(SpacePocketPortalEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> YAW = SynchedEntityData.defineId(SpacePocketPortalEntity.class, EntityDataSerializers.FLOAT);
    /** Farther from its door than anything in a room is. */
    private static final double ROOM = 48.0D;
    private final Set<UUID> recentlyTeleported = new HashSet<>();
    private ResourceLocation targetDimension;
    private Vec3 targetPosition = Vec3.ZERO;
    private float targetYaw;
    private float targetPitch;
    private UUID closeWhenEnteredBy;
    private boolean slowFallingOnArrival;
    private final Map<UUID, Back> back = new HashMap<>();
    private boolean isLoaded;

    /** Where this door leads one player, whatever it leads to for anybody else. */
    private record Back(ResourceLocation dimension, Vec3 at, float yaw, float pitch) {}

    public SpacePocketPortalEntity(EntityType<? extends SpacePocketPortalEntity> entityType, Level level) {
        super(entityType, level);
        noPhysics = true;
    }

    public static SpacePocketPortalEntity create(ServerLevel level, Vec3 position, float yaw, int mode, int life, ResourceKey<Level> targetDimension, Vec3 targetPosition, float targetYaw, float targetPitch) {
        return create(level, position, yaw, mode, life, targetDimension, targetPosition, targetYaw, targetPitch, null, false);
    }

    public static SpacePocketPortalEntity create(ServerLevel level, Vec3 position, float yaw, int mode, int life, ResourceKey<Level> targetDimension, Vec3 targetPosition, float targetYaw, float targetPitch, UUID closeWhenEnteredBy) {
        return create(level, position, yaw, mode, life, targetDimension, targetPosition, targetYaw, targetPitch, closeWhenEnteredBy, false);
    }

    public static SpacePocketPortalEntity create(ServerLevel level, Vec3 position, float yaw, int mode, int life, ResourceKey<Level> targetDimension, Vec3 targetPosition, float targetYaw, float targetPitch, UUID closeWhenEnteredBy, boolean slowFallingOnArrival) {
        SpacePocketPortalEntity portal = new SpacePocketPortalEntity(MagicalEntities.SPACE_POCKET_PORTAL.get(), level);
        portal.setPos(position.x, position.y, position.z);
        portal.entityData.set(MODE, mode);
        portal.entityData.set(LIFE, life);
        portal.entityData.set(RADIUS, mode == MODE_EXIT_DOOR ? 1.45F : 1.9F);
        portal.entityData.set(YAW, yaw);
        portal.targetDimension = targetDimension.location();
        portal.targetPosition = targetPosition;
        portal.targetYaw = targetYaw;
        portal.targetPitch = targetPitch;
        portal.closeWhenEnteredBy = closeWhenEnteredBy;
        portal.slowFallingOnArrival = slowFallingOnArrival;
        return portal;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(MODE, MODE_ENTRY_PORTAL);
        builder.define(LIFE, 200);
        builder.define(RADIUS, 1.5F);
        builder.define(YAW, 0.0F);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) {
            return;
        }
        int life = entityData.get(LIFE);
        if (life >= 0 && tickCount > life) {
            discard();
            return;
        }
        if (mode() == MODE_EXIT_DOOR) {
            if (tickCount % 20 == 1 && tidy(level)) {
                return;
            }
            throughByHand(level);
        }
        if (tickCount % 3 != 0) {
            return;
        }
        recentlyTeleported.removeIf(uuid -> level.getGameTime() % 20 == 0);
        AABB area = getBoundingBox().inflate(radius(), mode() == MODE_EXIT_DOOR ? 1.8D : 1.3D, radius());
        for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, area, player -> player.isAlive() && distanceToSqr(player) <= radius() * radius() + 2.0D)) {
            if (!recentlyTeleported.add(player.getUUID())) {
                continue;
            }
            Back own = back.get(player.getUUID());
            if (own != null) {
                SpacePocketService.teleportThroughPortal(player, own.dimension(), own.at(), own.yaw(), own.pitch());
                if (player.level() != level || distanceToSqr(player) > ROOM * ROOM) {
                    back.remove(player.getUUID());
                }
            } else {
                SpacePocketService.teleportThroughPortal(player, targetDimension, targetPosition, targetYaw, targetPitch);
            }
            if (slowFallingOnArrival) {
                SpaceWalkerService.applySlowFallingIfMidAir(player);
            }
            if (player.getUUID().equals(closeWhenEnteredBy)) {
                discard();
            }
            break;
        }
    }

    /**
     * Forgets whoever has left the room by another way, and is the only one: a room opened before what was saved
     * in it had loaded has two. True when it is gone itself.
     */
    private boolean tidy(ServerLevel level) {
        back.keySet().removeIf(who -> {
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(who);
            return player != null && (player.level() != level || distanceToSqr(player) > ROOM * ROOM);
        });
        for (SpacePocketPortalEntity other : level.getEntitiesOfClass(SpacePocketPortalEntity.class, getBoundingBox().inflate(2.0D),
                door -> door != this && door.isAlive() && door.mode() == MODE_EXIT_DOOR)) {
            if (isLoaded && (!other.isLoaded || other.getId() > getId())) {
                other.leadsBackAs(this);
                discard();
                return true;
            }
        }
        return false;
    }

    /** This player leaves by it to where they are now. */
    public void leadBack(ServerPlayer player) {
        back.put(player.getUUID(), new Back(player.level().dimension().location(), player.position(), player.getYRot(), player.getXRot()));
    }

    /** Whoever the other led back this one does. */
    public void leadsBackAs(SpacePocketPortalEntity other) {
        other.back.forEach(back::putIfAbsent);
    }

    /** A creature a hand has just let go of at the door goes out by it, as fast as it was going; no other ever does. */
    private void throughByHand(ServerLevel level) {
        ServerLevel there = targetDimension == null ? null
                : level.getServer().getLevel(ResourceKey.create(Registries.DIMENSION, targetDimension));
        if (there == null || TearService.isSealed(there, targetPosition)) {
            return;
        }
        AABB door = getBoundingBox().inflate(radius(), 1.8D, radius());
        for (Mob mob : Bodies.of(level, Mob.class, door.inflate(4.0D), mob -> mob.isAlive() && PocketExits.mayLeave(mob))) {
            if (door.intersects(mob.getBoundingBox().expandTowards(PocketExits.going(mob)))) {
                PocketExits.leave(mob, there, targetPosition, targetYaw);
            }
        }
    }

    public int mode() {
        return entityData.get(MODE);
    }

    public int life() {
        return entityData.get(LIFE);
    }

    public float radius() {
        return entityData.get(RADIUS);
    }

    public float yaw() {
        return entityData.get(YAW);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        isLoaded = true;
        entityData.set(MODE, tag.getInt("Mode"));
        entityData.set(LIFE, tag.getInt("Life"));
        entityData.set(RADIUS, tag.getFloat("Radius"));
        entityData.set(YAW, tag.getFloat("Yaw"));
        if (tag.contains("TargetDimension")) {
            targetDimension = ResourceLocation.parse(tag.getString("TargetDimension"));
        }
        targetPosition = new Vec3(tag.getDouble("TargetX"), tag.getDouble("TargetY"), tag.getDouble("TargetZ"));
        targetYaw = tag.getFloat("TargetYaw");
        targetPitch = tag.getFloat("TargetPitch");
        if (tag.hasUUID("CloseWhenEnteredBy")) {
            closeWhenEnteredBy = tag.getUUID("CloseWhenEnteredBy");
        }
        slowFallingOnArrival = tag.getBoolean("SlowFallingOnArrival");
        back.clear();
        for (Tag entry : tag.getList("Back", Tag.TAG_COMPOUND)) {
            CompoundTag one = (CompoundTag) entry;
            ResourceLocation dimension = ResourceLocation.tryParse(one.getString("Dimension"));
            if (dimension != null && one.hasUUID("Who")) {
                back.put(one.getUUID("Who"), new Back(dimension, new Vec3(one.getDouble("X"), one.getDouble("Y"), one.getDouble("Z")),
                        one.getFloat("Yaw"), one.getFloat("Pitch")));
            }
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("Mode", mode());
        tag.putInt("Life", life());
        tag.putFloat("Radius", radius());
        tag.putFloat("Yaw", yaw());
        if (targetDimension != null) {
            tag.putString("TargetDimension", targetDimension.toString());
        }
        tag.putDouble("TargetX", targetPosition.x);
        tag.putDouble("TargetY", targetPosition.y);
        tag.putDouble("TargetZ", targetPosition.z);
        tag.putFloat("TargetYaw", targetYaw);
        tag.putFloat("TargetPitch", targetPitch);
        if (closeWhenEnteredBy != null) {
            tag.putUUID("CloseWhenEnteredBy", closeWhenEnteredBy);
        }
        tag.putBoolean("SlowFallingOnArrival", slowFallingOnArrival);
        ListTag list = new ListTag();
        back.forEach((who, where) -> {
            CompoundTag one = new CompoundTag();
            one.putUUID("Who", who);
            one.putString("Dimension", where.dimension().toString());
            one.putDouble("X", where.at().x);
            one.putDouble("Y", where.at().y);
            one.putDouble("Z", where.at().z);
            one.putFloat("Yaw", where.yaw());
            one.putFloat("Pitch", where.pitch());
            list.add(one);
        });
        tag.put("Back", list);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < SpellEntityVisibility.RENDER_DISTANCE_SQR;
    }

    @Override
    public boolean isNoGravity() {
        return true;
    }

    @Override
    public boolean hurtServer(ServerLevel level, net.minecraft.world.damagesource.DamageSource damageSource, float amount) {
        return false;
    }
}
