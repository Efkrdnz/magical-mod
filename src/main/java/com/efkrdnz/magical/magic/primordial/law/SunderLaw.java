package com.efkrdnz.magical.magic.primordial.law;

import com.efkrdnz.magical.entity.primordial.PrimordialEntity;
import com.efkrdnz.magical.magic.apex.ApexQuake;
import com.efkrdnz.magical.magic.primordial.PrimordialDamage;
import com.efkrdnz.magical.magic.primordial.PrimordialEdits;
import com.efkrdnz.magical.magic.primordial.PrimordialTerrain;
import com.efkrdnz.magical.magic.primordial.shape.MovingGround;
import com.efkrdnz.magical.magic.primordial.shape.SunderShape;
import com.efkrdnz.magical.mixin.ServerGamePacketListenerImplAccessor;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Sunder on the server. The geometry is {@link SunderShape}'s; this is what it does to bodies and
 * which blocks it moves.
 *
 * <ul>
 *   <li>The seam bites: a body the chasm opens under is cut (a third of its health, set alight) and
 *       falls.</li>
 *   <li>A piece tears loose: its blocks are taken out from under the clients' drawing of it and kept
 *       here ({@link GroundLift}), and every body standing on it is carried - a mob by this class, a
 *       player by their own client, with the server keeping their flight count at nothing.</li>
 *   <li>It comes down: whatever stands in the hole under it is crushed, a shock runs out, and the
 *       kept blocks are written back {@link SunderShape#drop} lower, cracked.</li>
 * </ul>
 */
public final class SunderLaw extends PrimordialLaw {
    private static final float CUT_SLICE = 0.3F;
    private static final float CRUSH_SLICE = 0.75F;

    private final SunderShape shape;
    private final GroundLift lift;
    private final IntOpenHashSet cut = new IntOpenHashSet();
    private final boolean[] landed;
    private final boolean[] raised;

    public SunderLaw(PrimordialEntity cast) {
        super(cast);
        this.shape = SunderShape.of(cast.perk(), cast.radius(), cast.duration(), cast.angle());
        this.lift = new GroundLift(cast, shape, SunderLaw::cracked);
        this.landed = new boolean[shape.pieces()];
        this.raised = new boolean[shape.pieces()];
        if (shape.layout() == SunderShape.Layout.RING && cast.owner() != null && !cast.scenario()) {
            // The ring is cut round its caster, and the island it lifts carries them; a scenario keeps
            // its aim, so the distance asked for says whether the caller stands on the island or the cut.
            cast.setPos(cast.owner().getX(), cast.owner().getY(), cast.owner().getZ());
        }
    }

    public SunderShape shape() {
        return shape;
    }

    @Override
    public int length() {
        return shape.length();
    }

    @Override
    public int aftermath() {
        return 400;
    }

    @Override
    public AABB reach() {
        double across = shape.extent() + 4.0D;
        return cast.getBoundingBox().inflate(across, 0.0D, across)
                .expandTowards(0.0D, SunderShape.CAP_UP + SunderShape.RISE_HEIGHT + 12.0D, 0.0D)
                .expandTowards(0.0D, -SunderShape.CHASM_DEPTH - 4.0D, 0.0D);
    }

    /** The slab starts coming out under its copy during the omen; see {@link SunderShape#PRELIFT}. */
    @Override
    public int planAt() {
        return Math.min(0, shape.removeFrom(0) - 5);
    }

    @Override
    public void prepareGround(ServerLevel level) {
        lift.capture(level);
    }

    @Override
    public void omenTick(ServerLevel level, List<LivingEntity> bodies, int age) {
        lift.carry(lift.withOwner(bodies), age);
    }

    @Override
    public void begin(ServerLevel level) {
        lift.capture(level);
        Vec3 c = cast.position();
        level.playSound(null, c.x, c.y + 60.0D, c.z, SoundEvents.BEACON_DEACTIVATE, SoundSource.HOSTILE, 8.0F, 0.5F);
        level.playSound(null, c.x, c.y, c.z, SoundEvents.WARDEN_SONIC_CHARGE, SoundSource.HOSTILE, 8.0F, 0.6F);
    }

    @Override
    public void tick(ServerLevel level, List<LivingEntity> bodies, int age) {
        if (!lift.captured()) {
            return;
        }
        sound(level, age);
        if (age <= SunderShape.SEAM_TICKS + SunderShape.OPEN_TICKS + 4) {
            bite(bodies, age);
        }
        lift.carry(lift.withOwner(bodies), age);
        for (int p = 0; p < shape.pieces(); p++) {
            if (!raised[p] && age >= shape.liftAt(p)) {
                raised[p] = true;
                tearLoose(level, p);
            }
            if (!landed[p] && age >= shape.landAt(p)) {
                landed[p] = true;
                land(level, bodies, p);
            }
        }
    }

    private void sound(ServerLevel level, int age) {
        Vec3 c = cast.position();
        if (age == SunderShape.SEAM_TICKS) {
            level.playSound(null, c.x, c.y, c.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.HOSTILE, 10.0F, 0.5F);
            level.playSound(null, c.x, c.y, c.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 8.0F, 0.4F);
            ApexQuake.shake(level, c, 1.4D, shape.extent() * 2.0D, 30);
        }
        if (age > SunderShape.SEAM_TICKS && age < SunderShape.SEAM_TICKS + SunderShape.OPEN_TICKS && age % 5 == 0) {
            level.playSound(null, c.x, c.y, c.z, SoundEvents.DEEPSLATE_BREAK, SoundSource.HOSTILE, 6.0F, 0.4F);
        }
        for (int p = 0; p < shape.pieces(); p++) {
            if (shape.airborne(p, age) && !shape.severance() && age % 30 == 0) {
                Vec3 at = centre(p).add(0.0D, shape.dy(p, age), 0.0D);
                level.playSound(null, at.x, at.y, at.z, SoundEvents.GRAVEL_BREAK, SoundSource.HOSTILE, 5.0F, 0.5F);
            }
        }
    }

    /** The chasm opening under a body cuts it, once. */
    private void bite(List<LivingEntity> bodies, int age) {
        for (LivingEntity body : bodies) {
            double s = shape.s(body.getX() - cast.getX(), body.getZ() - cast.getZ());
            double a = shape.a(body.getX() - cast.getX(), body.getZ() - cast.getZ());
            if (!shape.chasm(s, a) || age < shape.chasmDue(s, a) || cut.contains(body.getId())) {
                continue;
            }
            cut.add(body.getId());
            PrimordialDamage.hurt(cast, body, Math.max(body.getMaxHealth() * CUT_SLICE, cast.stats().damage() * 0.5F));
            body.igniteForSeconds(4.0F);
        }
    }

    private void tearLoose(ServerLevel level, int p) {
        Vec3 at = centre(p);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.WARDEN_EMERGE, SoundSource.HOSTILE, 10.0F, 0.5F);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 8.0F, 0.3F);
        ApexQuake.shake(level, at, 1.8D, shape.extent() * 2.0D, 40);
    }

    /** It comes down: the hole under it crushes what stands in it, and a shock runs out over the ground. */
    private void land(ServerLevel level, List<LivingEntity> bodies, int p) {
        Vec3 at = centre(p);
        if (!shape.severance()) {
            for (LivingEntity body : bodies) {
                double s = shape.s(body.getX() - cast.getX(), body.getZ() - cast.getZ());
                double a = shape.a(body.getX() - cast.getX(), body.getZ() - cast.getZ());
                if (shape.piece(s, a) == p && !lift.carrying(p, body.getId())
                        && body.getY() < lift.standAt(body.getBlockX(), body.getBlockZ()) - 0.5D) {
                    PrimordialDamage.hurt(cast, body, Math.max(body.getMaxHealth() * CRUSH_SLICE, cast.stats().damage()));
                } else if (shape.piece(s, a) != p && body.position().distanceTo(at) < shape.extent() * 1.2D && !(body instanceof Player)) {
                    Vec3 out = new Vec3(body.getX() - at.x, 0.0D, body.getZ() - at.z).normalize().scale(0.8D);
                    body.setDeltaMovement(body.getDeltaMovement().add(out.x, 0.5D, out.z));
                    body.hurtMarked = true;
                }
            }
            level.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 12.0F, 0.3F);
            level.playSound(null, at.x, at.y, at.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.HOSTILE, 8.0F, 0.4F);
            ApexQuake.shake(level, at, 2.6D, shape.extent() * 3.0D, 60);
        } else {
            level.playSound(null, at.x, at.y, at.z, SoundEvents.DEEPSLATE_BREAK, SoundSource.HOSTILE, 10.0F, 0.3F);
            ApexQuake.shake(level, at, 1.6D, shape.extent() * 2.0D, 40);
        }
    }

    private Vec3 centre(int p) {
        return cast.position().add(shape.x(shape.centreS(p), shape.centreA(p)), 0.0D, shape.z(shape.centreS(p), shape.centreA(p)));
    }

    @Override
    public PrimordialTerrain.Custom custom() {
        return lift.custom();
    }

    /** A block put back down after the fall: cracked where it can be, broken to rubble now and then. */
    static BlockState cracked(BlockState state, BlockPos pos) {
        int roll = Math.floorMod(pos.getX() * 73428767 ^ pos.getY() * 912931 ^ pos.getZ() * 19349663, 100);
        if (state.is(Blocks.STONE_BRICKS)) return Blocks.CRACKED_STONE_BRICKS.defaultBlockState();
        if (state.is(Blocks.DEEPSLATE_BRICKS)) return Blocks.CRACKED_DEEPSLATE_BRICKS.defaultBlockState();
        if (state.is(Blocks.DEEPSLATE_TILES)) return Blocks.CRACKED_DEEPSLATE_TILES.defaultBlockState();
        if (state.is(Blocks.NETHER_BRICKS)) return Blocks.CRACKED_NETHER_BRICKS.defaultBlockState();
        if (state.is(Blocks.POLISHED_BLACKSTONE_BRICKS)) return Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
        if (state.is(Blocks.STONE) && roll < 30) return Blocks.COBBLESTONE.defaultBlockState();
        if (state.is(Blocks.DEEPSLATE) && roll < 30) return Blocks.COBBLED_DEEPSLATE.defaultBlockState();
        if ((state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.DIRT)) && roll < 25) return Blocks.COARSE_DIRT.defaultBlockState();
        return state;
    }

    @Override
    public Supplier<PrimordialEdits> planner(ServerLevel level) {
        int floor = Math.max(level.getMinY() + 1, lift.oy() - SunderShape.CHASM_DEPTH);
        int lining = Block.getId(Blocks.MAGMA_BLOCK.defaultBlockState());
        int cap = cap();
        MovingGround.Heights read = lift.heights();
        int x0 = lift.ox();
        int y0 = lift.oy();
        int z0 = lift.oz();
        return () -> shape.plan(read, x0, y0, z0, floor, lining, cap);
    }

    @Override
    public boolean finishes(int payload, int age) {
        return lift.finishes(payload, age);
    }

    @Override
    public int cap() {
        return 900_000;
    }
}
