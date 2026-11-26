package com.efkrdnz.magical.inscription;

import com.efkrdnz.magical.inscription.core.Charge;
import com.efkrdnz.magical.inscription.core.Engine;
import com.efkrdnz.magical.inscription.core.Trigger;
import com.efkrdnz.magical.magic.service.Bodies;
import com.efkrdnz.magical.registry.MagicalEntities;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * A thrown shell: it bounces twice, lies still, and its circuit runs all the while with the state it had in
 * the hand. Whoever threw it picks it up by walking over it; left lying it is an item again.
 */
public final class ThrownShellEntity extends Entity implements ItemSupplier {
    private static final EntityDataAccessor<ItemStack> ITEM = SynchedEntityData.defineId(ThrownShellEntity.class, EntityDataSerializers.ITEM_STACK);
    private static final int BOUNCES = 2;
    private static final int LIES_TICKS = 1200;
    private static final int PICK_UP_AFTER = 10;
    private static final int STRUCK_TICKS = 20;
    private static final int CLEAR_OF_THROWER = 5;
    private static final double GRAVITY = 0.05D;
    private static final double AIR = 0.98D;
    private static final double WATER = 0.85D;
    private static final double BOUNCE = 0.45D;
    private static final double SLIDE = 0.6D;
    private static final double STILL_SQR = 0.0016D;

    private UUID owner;
    private int bounces;
    private int lain;
    private Working working;
    private int moments;
    private LivingEntity struck;
    private int struckAt;

    public ThrownShellEntity(EntityType<? extends ThrownShellEntity> type, Level level) {
        super(type, level);
    }

    /** Thrown out of the hand, what runs in it running on. */
    static ThrownShellEntity thrown(ServerPlayer thrower, ItemStack stack, Working working, Vec3 from, Vec3 speed) {
        ThrownShellEntity shell = new ThrownShellEntity(MagicalEntities.THROWN_SHELL.get(), thrower.level());
        shell.entityData.set(ITEM, stack);
        shell.owner = thrower.getUUID();
        shell.working = working;
        shell.moments = Trigger.THROWN.bit();
        shell.setPos(from);
        shell.setDeltaMovement(speed);
        return shell;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(ITEM, ItemStack.EMPTY);
    }

    @Override
    public ItemStack getItem() {
        return entityData.get(ITEM);
    }

    boolean isOwnedBy(Player player) {
        return player.getUUID().equals(owner);
    }

    boolean isLying() {
        return lain > 0;
    }

    // ---------------------------------------------------------------- flying

    @Override
    public void tick() {
        super.tick();
        fly();
        if (level() instanceof ServerLevel server) {
            if (getItem().isEmpty()) {
                discard();
                return;
            }
            touch(server);
            lain = isStill() ? lain + 1 : 0;
            if (lain >= LIES_TICKS) {
                drop(server);
                return;
            }
            if (server.getGameTime() % Engine.TICKS_A_STEP == 0L) {
                step(server);
            }
        }
    }

    private boolean isStill() {
        return onGround() && getDeltaMovement().horizontalDistanceSqr() < STILL_SQR;
    }

    private void fly() {
        Vec3 before = getDeltaMovement().add(0.0D, -GRAVITY, 0.0D);
        move(MoverType.SELF, before);
        double x = horizontalCollision && hit(before.x, getX() - xOld) ? -before.x * BOUNCE : before.x;
        double z = horizontalCollision && hit(before.z, getZ() - zOld) ? -before.z * BOUNCE : before.z;
        double y = before.y;
        if (verticalCollision) {
            boolean again = before.y < -0.15D && bounces < BOUNCES;
            y = before.y > 0.0D ? 0.0D : again ? -before.y * BOUNCE : 0.0D;
            if (again) {
                bounces++;
                clink(before.length());
            }
            x *= SLIDE;
            z *= SLIDE;
        } else if (horizontalCollision) {
            clink(before.length());
        }
        double drag = isInWater() ? WATER : AIR;
        setDeltaMovement(x * drag, y * drag, z * drag);
    }

    private static boolean hit(double wanted, double went) {
        return Math.abs(went) < Math.abs(wanted) - 1.0E-4D;
    }

    private void clink(double speed) {
        if (!level().isClientSide()) {
            level().playSound(null, getX(), getY(), getZ(), SoundEvents.COPPER_HIT, SoundSource.PLAYERS, (float) Math.min(0.8D, 0.2D + speed), 1.3F);
        }
    }

    /** A body in its way is what it has struck, and stops it. */
    private void touch(ServerLevel server) {
        if (isStill() || getDeltaMovement().lengthSqr() < 0.02D) {
            return;
        }
        for (LivingEntity body : Bodies.of(server, LivingEntity.class, getBoundingBox().inflate(0.1D), LivingEntity::isAlive)) {
            boolean own = body.getUUID().equals(owner) && tickCount < CLEAR_OF_THROWER;
            if (!own && !body.isSpectator() && body != struck) {
                struck = body;
                struckAt = tickCount;
                setDeltaMovement(getDeltaMovement().multiply(-0.15D, 0.3D, -0.15D));
                hurtMarked = true;
                clink(0.4D);
                return;
            }
        }
    }

    // ---------------------------------------------------------------- running

    private void step(ServerLevel server) {
        Vec3 at = getBoundingBox().getCenter();
        ServerPlayer thrower = LooseSite.owner(server, owner, at);
        ItemStack stack = getItem();
        if (thrower == null || !Inscription.has(stack)) {
            return;
        }
        Site site = site(server, thrower, at);
        Charge before = ChargeCodec.of(stack);
        if (working == null || !working.still(stack)) {
            working = Working.begin(stack);
        }
        int triggers = InscriptionInputs.loose(site, working.run, ChargeCodec.of(stack), this, moments) | (isLying() ? Trigger.LANDED.bit() : 0);
        moments = 0;
        boolean spent = working.step(stack, triggers, site);
        if (spent) {
            working.over(site);
            InscriptionFx.broken(server, at, stack);
            discard();
        } else if (!ChargeCodec.of(stack).equals(before)) {
            entityData.set(ITEM, stack.copy());
        }
        if (tickCount % LooseSite.TELL_EVERY == 0 && working.alight()) {
            site.send(working.now(site));
        }
    }

    private Site site(ServerLevel server, ServerPlayer thrower, Vec3 at) {
        Vec3 speed = getDeltaMovement();
        Vec3 way = isStill() || speed.lengthSqr() < 1.0E-4D ? new Vec3(0.0D, 1.0D, 0.0D) : speed.normalize();
        LivingEntity still = struck != null && struck.isAlive() && tickCount - struckAt <= STRUCK_TICKS ? struck : null;
        return new LooseSite(thrower, server, at, way, still, this, blockPosition());
    }

    private void drop(ServerLevel server) {
        server.addFreshEntity(new ItemEntity(server, getX(), getY() + 0.1D, getZ(), getItem().copy()));
        discard();
    }

    @Override
    public void playerTouch(Player player) {
        if (!level().isClientSide() && lain >= PICK_UP_AFTER && isOwnedBy(player) && !isRemoved() && player.getInventory().add(getItem().copy())) {
            player.take(this, 1);
            discard();
        }
    }

    // ---------------------------------------------------------------- the rest of it

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return false;
    }

    @Override
    protected MovementEmission getMovementEmission() {
        return MovementEmission.NONE;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        entityData.set(ITEM, ItemStack.parse(registryAccess(), tag.getCompound("Item")).orElse(ItemStack.EMPTY));
        owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
        bounces = tag.getInt("Bounces");
        lain = tag.getInt("Lain");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (!getItem().isEmpty()) {
            tag.put("Item", getItem().save(registryAccess()));
        }
        if (owner != null) {
            tag.putUUID("Owner", owner);
        }
        tag.putInt("Bounces", bounces);
        tag.putInt("Lain", lain);
    }
}
