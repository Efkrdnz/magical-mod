package com.efkrdnz.magical.inscription;

import com.efkrdnz.magical.inscription.core.Charge;
import com.efkrdnz.magical.inscription.core.Circuit;
import com.efkrdnz.magical.inscription.core.Engine;
import com.efkrdnz.magical.inscription.core.Part;
import com.efkrdnz.magical.inscription.core.SlotLevels;
import com.efkrdnz.magical.inscription.core.Trigger;
import com.efkrdnz.magical.machine.ManaNetwork;
import com.efkrdnz.magical.machine.ManaNode;
import com.efkrdnz.magical.machine.core.RelaySignal;
import com.efkrdnz.magical.machine.core.TurretAim;
import com.efkrdnz.magical.magic.service.SkillTargets;
import com.efkrdnz.magical.registry.MagicalBlockEntities;
import com.efkrdnz.magical.registry.MagicalSounds;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * A machine and what runs in it: the core, whose it is, what a turret is looking at and which way its
 * head turns. The core runs as a slab's does, while whoever put it in is in this level, and its slots are
 * filled from the mana network the machine is on rather than by hand.
 */
public final class MachineBlockEntity extends BlockEntity implements ManaNode {
    /** How many of one owner's machines run in one level at once. */
    public static final int MOST = 32;
    /** How much mana a step it pours from the network into its core. */
    public static final int POUR_A_STEP = 20;
    /** How far a turret sees. */
    public static final double RANGE = 24.0D;
    /** How far a relay looks for an enemy in front of it. */
    public static final double RELAY_SIGHT = 16.0D;
    /** Where a turret's head turns, above the bottom of its block. */
    public static final double PIVOT = 0.78D;
    /** How far in front of the pivot what it casts comes out. */
    public static final double MUZZLE = 0.62D;
    /** How far clear of its own block anything it casts or sees by starts. */
    private static final double CLEAR = 0.05D;
    private static final int BUTTON_TICKS = 20;
    private static final int SIGHT_EVERY = 4;
    private static final int TELL_EVERY = 10;
    private static final Set<MachineBlockEntity> LOADED = Collections.newSetFromMap(new WeakHashMap<>());

    private ItemStack core = ItemStack.EMPTY;
    private UUID owner;
    private long buttonUntil;
    private boolean wasPowered;
    private Working working;
    private boolean dirty;
    private LivingEntity target;
    private int targetId = -1;
    private TurretAim aim;
    /** On a client: where its head is now and was a tick ago, and how many slots it has ready. */
    private TurretAim shownAim;
    private TurretAim shownAimO;
    private int ready;

    public MachineBlockEntity(BlockPos pos, BlockState state) {
        super(MagicalBlockEntities.MACHINE.get(), pos, state);
    }

    public MachineKind kind() {
        return getBlockState().getBlock() instanceof MachineBlock block ? block.kind() : MachineKind.TURRET;
    }

    public Direction facing() {
        return getBlockState().getOptionalValue(MachineBlock.FACING).orElse(Direction.NORTH);
    }

    public ItemStack core() {
        return core;
    }

    public int targetId() {
        return targetId;
    }

    /** The way it looks when there is nothing to look at. */
    public TurretAim home() {
        return new TurretAim(facing().toYRot(), 0.0F);
    }

    public Vec3 pivot() {
        return new Vec3(worldPosition.getX() + 0.5D, worldPosition.getY() + PIVOT, worldPosition.getZ() + 0.5D);
    }

    /** Where what it casts comes out: a turret's barrel, a relay's front edge. */
    public Vec3 muzzle() {
        if (kind() == MachineKind.RELAY) {
            Vec3 way = facing().getUnitVec3();
            return Vec3.atBottomCenterOf(worldPosition).add(0.0D, 0.4D, 0.0D).add(way.scale(0.7D));
        }
        double[] look = aim().look();
        Vec3 pivot = pivot();
        Vec3 way = new Vec3(look[0], look[1], look[2]);
        return pivot.add(way.scale(Math.max(MUZZLE, outOfBlock(pivot, way) + CLEAR)));
    }

    /**
     * How far along this way a ray from inside its own block leaves it. The pivot is inside the turret's
     * collision box, and a ray or a spell that starts in a block meets that block before anything else.
     */
    private double outOfBlock(Vec3 from, Vec3 way) {
        return new AABB(worldPosition).clip(from.add(way.scale(2.0D)), from).map(from::distanceTo).orElse(0.0D);
    }

    private TurretAim aim() {
        if (aim == null) {
            aim = home();
        }
        return aim;
    }

    // ---------------------------------------------------------------- what a hand does

    /** Whether one more of this player's may run here. */
    boolean mayTake(ServerPlayer player) {
        if (player.getUUID().equals(owner) && !core.isEmpty()) {
            return true;
        }
        return LOADED.stream().filter(machine -> machine.level == level && !machine.isRemoved()
                && player.getUUID().equals(machine.owner) && !machine.core.isEmpty()).count() < MOST;
    }

    /** @return the core that was in it, or nothing */
    ItemStack insert(ItemStack placed, ServerPlayer player) {
        ItemStack old = eject();
        core = placed;
        owner = player.getUUID();
        if (level instanceof ServerLevel server) {
            wasPowered = powered(server);
        }
        if (level instanceof ServerLevel server) {
            InscriptionFx.sound(server, muzzle(), MagicalSounds.INSCRIPTION_SWITCH.get(), 0.7F, 0.8F);
        }
        changed();
        return old;
    }

    /** The core comes out, and whoever was told what is alight in it is told it has gone out. */
    ItemStack eject() {
        if (core.isEmpty()) {
            return ItemStack.EMPTY;
        }
        if (level instanceof ServerLevel server) {
            stop(server);
            setOutput(false);
        }
        ItemStack out = core;
        core = ItemStack.EMPTY;
        target = null;
        targetId = -1;
        changed();
        return out;
    }

    void press() {
        if (level instanceof ServerLevel server) {
            buttonUntil = server.getGameTime() + BUTTON_TICKS;
            InscriptionFx.sound(server, muzzle(), MagicalSounds.INSCRIPTION_SWITCH.get(), 0.6F, 1.2F);
        }
    }

    /** What a look at it says: its core, the mana its network holds, and what it has in its sights. */
    Component reading() {
        Inscription inscription = Inscription.of(core);
        Component name = inscription == null ? Component.translatable("message.magical.machine.no_core")
                : Component.literal(inscription.drawing().name().isEmpty() ? core.getHoverName().getString() : inscription.drawing().name());
        int held = level == null ? 0 : ManaNetwork.held(level, worldPosition);
        Component sights = target == null ? Component.translatable("message.magical.machine.no_target") : target.getDisplayName();
        return Component.translatable("message.magical.machine.reading", name, held, sights);
    }

    // ---------------------------------------------------------------- what it sees

    /** A caster's target: a turret's own, or for a relay the nearest enemy in sight of its front. */
    LivingEntity nearest(ServerPlayer owner, double reach) {
        if (kind() == MachineKind.TURRET) {
            return target != null && target.isAlive() && target.distanceToSqr(pivot()) <= reach * reach ? target : null;
        }
        return seek(owner, muzzle(), reach);
    }

    double reach() {
        return kind() == MachineKind.TURRET ? RANGE : RELAY_SIGHT;
    }

    /** A turret is still turning toward what it has in its sights: nothing leaves it yet. */
    boolean holdsFire() {
        return kind() == MachineKind.TURRET && target != null && !aim().on(want());
    }

    Vec3 lookFrom(Vec3 origin) {
        if (target != null && target.isAlive()) {
            Vec3 way = target.getBoundingBox().getCenter().subtract(origin);
            if (way.lengthSqr() > 1.0E-4D) {
                return way.normalize();
            }
        }
        double[] look = kind() == MachineKind.TURRET ? aim().look() : home().look();
        return new Vec3(look[0], look[1], look[2]);
    }

    private TurretAim want() {
        if (target == null) {
            return home();
        }
        Vec3 to = target.getBoundingBox().getCenter().subtract(pivot());
        return TurretAim.toward(to.x, to.y, to.z);
    }

    private LivingEntity seek(ServerPlayer owner, Vec3 from, double reach) {
        if (!(level instanceof ServerLevel server) || owner == null) {
            return null;
        }
        List<LivingEntity> hostiles = SkillTargets.hostilesWithin(server, owner, from, reach);
        hostiles.sort(Comparator.comparingDouble(hostile -> hostile.distanceToSqr(from)));
        for (LivingEntity hostile : hostiles) {
            if (hostile.distanceToSqr(from) <= reach * reach && sees(from, hostile)) {
                return hostile;
            }
        }
        return null;
    }

    private boolean sees(Vec3 from, Entity body) {
        Vec3 to = body.getBoundingBox().getCenter();
        Vec3 way = to.subtract(from);
        if (way.lengthSqr() < 1.0E-6D) {
            return true;
        }
        way = way.normalize();
        double clear = new AABB(worldPosition).contains(from) ? outOfBlock(from, way) + CLEAR : 0.0D;
        Vec3 start = from.add(way.scale(clear));
        return level.clip(new ClipContext(start, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, body)).getType() == HitResult.Type.MISS;
    }

    private void look(ServerLevel server, ServerPlayer placer) {
        if (server.getGameTime() % SIGHT_EVERY == 0L) {
            boolean keep = target != null && target.isAlive() && !target.isRemoved() && target.level() == server
                    && target.distanceToSqr(pivot()) <= RANGE * RANGE && sees(pivot(), target);
            LivingEntity next = keep ? target : placer == null ? null : seek(placer, pivot(), RANGE);
            int nextId = next == null ? -1 : next.getId();
            target = next;
            if (nextId != targetId) {
                targetId = nextId;
                changed();
            }
        }
        aim = aim().toward(want(), TurretAim.TURN_A_TICK);
    }

    // ---------------------------------------------------------------- running

    void serverTick() {
        if (!(level instanceof ServerLevel server)) {
            return;
        }
        boolean running = Inscription.has(core);
        ServerPlayer placer = running ? LooseSite.owner(server, owner, pivot()) : null;
        if (kind() == MachineKind.TURRET) {
            look(server, placer);
        }
        if (server.getGameTime() % Engine.TICKS_A_STEP == 0L) {
            if (running && placer != null) {
                step(server, placer);
            } else {
                // Its switch flips on an edge it sees: one that came while it stood idle is not news.
                wasPowered = powered(server);
                if (running) {
                    stop(server);
                    setOutput(false);
                }
            }
        }
        if (dirty && server.getGameTime() % TELL_EVERY == 0L) {
            dirty = false;
            setChanged();
            server.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    private void step(ServerLevel server, ServerPlayer placer) {
        MachineSite site = new MachineSite(this, placer, server);
        Charge before = ChargeCodec.of(core);
        if (working == null || !working.still(core)) {
            working = Working.begin(core);
        }
        Circuit circuit = working.run.circuit();
        boolean powered = powered(server);
        Charge charge = ChargeCodec.of(core);
        if (powered && !wasPowered) {
            charge = charge.switched(!charge.switched());
        }
        wasPowered = powered;
        charge = poured(server, circuit, charge);
        ChargeCodec.set(core, charge);
        int triggers = InscriptionInputs.loose(site, working.run, charge, null, 0);
        triggers |= server.getGameTime() < buttonUntil ? Trigger.BUTTON.bit() : 0;
        triggers |= powered ? Trigger.POWERED.bit() : 0;
        triggers |= working.run.has(Trigger.SIGHTED) && sighted(placer) ? Trigger.SIGHTED.bit() : 0;
        triggers |= working.run.has(Trigger.FED) && fed(server, circuit) ? Trigger.FED.bit() : 0;
        working.step(core, triggers, site);
        if (kind() == MachineKind.RELAY) {
            setOutput(RelaySignal.on(circuit, working.run.state()));
        }
        if (!ChargeCodec.of(core).equals(before)) {
            dirty = true;
        }
        if (server.getGameTime() % LooseSite.TELL_EVERY == 0L && working.alight()) {
            site.send(working.now(site));
        }
    }

    /** The first battery with room in it drinks from the network, a little a step. */
    private Charge poured(ServerLevel server, Circuit circuit, Charge charge) {
        Part thirsty = charge.thirsty(circuit);
        if (thirsty == null) {
            return charge;
        }
        int got = ManaNetwork.take(server, worldPosition, Math.min(POUR_A_STEP, charge.wants(thirsty)));
        return got > 0 ? charge.poured(thirsty, got) : charge;
    }

    private boolean sighted(ServerPlayer placer) {
        return kind() == MachineKind.TURRET ? target != null : seek(placer, muzzle(), RELAY_SIGHT) != null;
    }

    /** The network holds a slot for its cheapest battery, or anything at all when it has none. */
    private boolean fed(ServerLevel server, Circuit circuit) {
        int cheapest = Integer.MAX_VALUE;
        for (Part part : circuit.parts()) {
            if (part.holdsSlots()) {
                cheapest = Math.min(cheapest, SlotLevels.mana(part.value()));
            }
        }
        int held = ManaNetwork.held(server, worldPosition);
        return cheapest == Integer.MAX_VALUE ? held > 0 : held >= cheapest;
    }

    /** A relay hears only its back and its sides, never its own front; a turret hears every side. */
    private boolean powered(ServerLevel server) {
        if (kind() != MachineKind.RELAY) {
            return server.hasNeighborSignal(worldPosition);
        }
        Direction front = facing();
        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (side != front && server.getSignal(worldPosition.relative(side), side) > 0) {
                return true;
            }
        }
        return false;
    }

    private void setOutput(boolean on) {
        BlockState state = getBlockState();
        if (level == null || kind() != MachineKind.RELAY || !state.hasProperty(MachineBlock.POWERED) || state.getValue(MachineBlock.POWERED) == on) {
            return;
        }
        // While it is being broken the level already holds what replaces it and this still remembers the
        // relay: writing that back would put the relay up again after it had dropped.
        if (!level.getBlockState(worldPosition).is(state.getBlock())) {
            return;
        }
        level.setBlock(worldPosition, state.setValue(MachineBlock.POWERED, on), Block.UPDATE_ALL);
        level.updateNeighborsAt(worldPosition.relative(facing()), state.getBlock());
    }

    /** Whoever it runs for has gone, or the core has: its current goes out, and what is in it stays. */
    private void stop(ServerLevel server) {
        if (working != null) {
            working.over(new LooseSite(null, server, pivot(), Vec3.ZERO, null, null, worldPosition));
            working = null;
        }
    }

    // ---------------------------------------------------------------- on a client

    void clientTick() {
        if (level == null) {
            return;
        }
        TurretAim want = home();
        Entity seen = targetId < 0 ? null : level.getEntity(targetId);
        if (seen != null) {
            Vec3 to = seen.getBoundingBox().getCenter().subtract(pivot());
            want = TurretAim.toward(to.x, to.y, to.z);
        }
        shownAimO = shownAim == null ? home() : shownAim;
        shownAim = shownAimO.toward(want, TurretAim.TURN_A_TICK);
        if (level.getGameTime() % TELL_EVERY == 0L) {
            ready = readySlots();
        }
    }

    /** Where a client draws its head, between the last tick and this one. */
    public TurretAim shownAim(float partial) {
        TurretAim now = shownAim == null ? home() : shownAim;
        TurretAim was = shownAimO == null ? now : shownAimO;
        float yaw = was.yaw() + TurretAim.wrap(now.yaw() - was.yaw()) * partial;
        return new TurretAim(yaw, was.pitch() + (now.pitch() - was.pitch()) * partial);
    }

    /** How many slots its core has ready to cast, on a client. */
    public int ready() {
        return ready;
    }

    private int readySlots() {
        Circuit circuit = ChargeCodec.circuit(core);
        if (circuit == null) {
            return 0;
        }
        Charge charge = ChargeCodec.of(core);
        int full = 0;
        for (Part part : circuit.parts()) {
            full += charge.full(part);
        }
        return full;
    }

    // ---------------------------------------------------------------- kept and sent

    private void changed() {
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    public void onLoad() {
        super.onLoad();
        ManaNetwork.changed();
        if (level instanceof ServerLevel) {
            LOADED.add(this);
        }
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        ManaNetwork.changed();
        if (level instanceof ServerLevel) {
            LOADED.remove(this);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        core = tag.contains("Core") ? ItemStack.parse(registries, tag.getCompound("Core")).orElse(ItemStack.EMPTY) : ItemStack.EMPTY;
        owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
        wasPowered = tag.getBoolean("Powered");
        targetId = tag.contains("Target") ? tag.getInt("Target") : -1;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (!core.isEmpty()) {
            tag.put("Core", core.save(registries));
        }
        if (owner != null) {
            tag.putUUID("Owner", owner);
        }
        tag.putBoolean("Powered", wasPowered);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        if (!core.isEmpty()) {
            tag.put("Core", core.save(registries));
        }
        tag.putInt("Target", targetId);
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    /** For tests and commands: the turret's target, as the server has it. */
    public LivingEntity target() {
        return target;
    }
}
