package com.efkrdnz.magical.magic.apex;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.entity.apex.EventHorizonEntity;
import com.efkrdnz.magical.gametest.GameTestChunks;
import com.efkrdnz.magical.gametest.GameTestPlayers;
import com.efkrdnz.magical.mixin.ServerGamePacketListenerImplAccessor;
import com.efkrdnz.magical.classes.MagicalClasses;
import com.efkrdnz.magical.magic.MagicCastingService;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicFusionService;
import com.efkrdnz.magical.magic.MagicPrice;
import com.efkrdnz.magical.magic.MagicSkillTuning;
import com.efkrdnz.magical.magic.PlayerMagicState;
import com.efkrdnz.magical.magic.skill.fusion.EventHorizonSkill;
import com.efkrdnz.magical.registry.MagicalAttachments;
import com.efkrdnz.magical.registry.MagicalEntities;
import java.util.Comparator;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Event Horizon against a real level: the server pulls what it owns, and never a player.
 *
 * <p>The pull on a player is made by that player's own client ({@code client/apex/EventHorizonClient}),
 * because a velocity the server writes onto a player goes nowhere - the same split, and the same
 * silent failure, that {@code SpaceLawGameTests} and {@code SwordKeelGameTests} hold. What the
 * server does own is pinned here: a husk is drawn to the core, a player's velocity is never
 * written and never marked for a resend, and the gravity cut the client half depends on is on
 * while the well stands and gone the moment it ends - and is never one a save could carry.
 */
@GameTestHolder(MagicalMod.MODID)
@PrefixGameTestTemplate(false)
public final class EventHorizonGameTests {

    private static final String TEMPLATE = "unwaking_empty";
    private static final BlockPos HUSK = new BlockPos(0, 2, 2);
    private static final BlockPos STAND = new BlockPos(2, 2, 0);
    /** The core hangs four blocks east of the husk and a block above its middle. */
    private static final Vec3 CORE = new Vec3(4.5D, 4.0D, 2.5D);
    /** A velocity this small is the floor's own settling, not a push. */
    private static final double STILL = 1.0E-6D;

    private EventHorizonGameTests() {}

    private static void floor(GameTestHelper helper) {
        for (int x = 0; x < 5; x++) {
            for (int z = 0; z < 5; z++) {
                helper.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
            }
        }
    }

    private static Husk husk(GameTestHelper helper) {
        Husk husk = helper.spawn(EntityType.HUSK, HUSK);
        husk.setNoAi(true);
        return husk;
    }

    /**
     * A well at the core, after ending every other one in the level: a field is forty blocks
     * across and the test structures stand ten apart, so a well an earlier test left standing
     * would hold the bodies of this one.
     */
    private static EventHorizonEntity well(GameTestHelper helper, int fall) {
        endWells(helper);
        EventHorizonEntity well = EventHorizonEntity.create(helper.getLevel(), helper.absoluteVec(CORE), fall, true);
        helper.getLevel().addFreshEntity(well);
        return well;
    }

    private static void endWells(GameTestHelper helper) {
        for (EventHorizonEntity standing : helper.getLevel().getEntities(MagicalEntities.EVENT_HORIZON.get(), well -> true)) {
            standing.discard();
        }
    }

    /** Ends this test's well with it, then passes. */
    private static void pass(GameTestHelper helper) {
        endWells(helper);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 80, batch = "event_horizon_1")
    public static void theServerPullsAHuskAndNeverAPlayer(GameTestHelper helper) {
        floor(helper);
        ServerPlayer player = GameTestPlayers.survival(helper, STAND, "horizon-test");
        Husk husk = husk(helper);
        double[] before = new double[1];
        helper.runAtTickTime(1, () -> {
            well(helper, 160);
            before[0] = husk.getBoundingBox().getCenter().distanceTo(helper.absoluteVec(CORE));
            player.setDeltaMovement(Vec3.ZERO);
        });
        // Several ticks apart, so a write on one tick of the scan clock rather than every tick is caught too.
        for (int tick : new int[] {3, 6, 11, 17, 24}) {
            int at = tick;
            helper.runAtTickTime(at, () -> {
                Vec3 motion = player.getDeltaMovement();
                helper.assertTrue(motion.lengthSqr() < STILL,
                        "the server wrote the player's velocity at tick " + at + " (" + motion + "); it cannot deliver"
                                + " one, so the pull belongs in EventHorizonClient and the well will look dead to a human");
                helper.assertFalse(player.hurtMarked, "a player must never be marked for a velocity resend");
                player.setDeltaMovement(Vec3.ZERO);
            });
        }
        helper.runAtTickTime(25, () -> {
            helper.assertTrue(ApexGravity.cutOn(player) == 1.0D,
                    "a player inside twenty must have all of their gravity cut, got " + ApexGravity.cutOn(player));
            double after = husk.getBoundingBox().getCenter().distanceTo(helper.absoluteVec(CORE));
            helper.assertTrue(after < before[0] - 1.0D,
                    "the husk must fall toward the core: it was " + before[0] + " away and is " + after);
            pass(helper);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 80, batch = "event_horizon_2")
    public static void theCutComesOffWhenTheWellEndsAndIsNeverSaved(GameTestHelper helper) {
        floor(helper);
        ServerPlayer player = GameTestPlayers.survival(helper, STAND, "horizon-test");
        Husk husk = husk(helper);
        EventHorizonEntity[] well = new EventHorizonEntity[1];
        helper.runAtTickTime(1, () -> well[0] = well(helper, 10));
        helper.runAtTickTime(8, () -> {
            helper.assertTrue(ApexGravity.cutOn(husk) > 0.0D && ApexGravity.cutOn(player) > 0.0D,
                    "both bodies must wear the cut while the well stands");
            CompoundTag saved = new CompoundTag();
            player.saveWithoutId(saved);
            helper.assertFalse(saved.toString().contains(ApexGravity.MODIFIER.toString()),
                    "the cut must be transient, or a relog would keep a player weightless for good");
        });
        // Ten ticks of Fall and twenty of Settle, then one more for the discard.
        helper.runAtTickTime(1 + 10 + GravityWell.SETTLE_TICKS + 3, () -> {
            helper.assertTrue(well[0].isRemoved(), "the well must end when its Settle does");
            helper.assertTrue(ApexGravity.cutOn(husk) == 0.0D, "the husk must have its gravity back");
            helper.assertTrue(ApexGravity.cutOn(player) == 0.0D, "the player must have their gravity back");
            pass(helper);
        });
    }

    /**
     * A held player never runs up vanilla's floating count, and a released one starts from nothing.
     *
     * <p>The kick limit divides by gravity, so it is infinite while the well holds them, but the
     * count under it is not: on a dedicated server a player who hung at the core for the whole Fall
     * was kicked the tick the Settle gave their gravity back. The count is planted high here, as
     * if they had already hung there a long time, and must read nothing while held and after.
     */
    @GameTest(template = TEMPLATE, timeoutTicks = 80, batch = "event_horizon_4")
    public static void aHeldPlayerIsNeverKickedForFloating(GameTestHelper helper) {
        floor(helper);
        ServerPlayer player = GameTestPlayers.survival(helper, STAND, "horizon-test");
        var counter = (ServerGamePacketListenerImplAccessor) player.connection;
        helper.runAtTickTime(1, () -> well(helper, 10));
        helper.runAtTickTime(6, () -> counter.magical$setAboveGroundTickCount(500));
        helper.runAtTickTime(8, () -> helper.assertTrue(counter.magical$aboveGroundTickCount() == 0,
                "a held player's floating count must be kept at nothing, got " + counter.magical$aboveGroundTickCount()));
        // Late in the Settle, while a quarter of their gravity is still cut, plant it again: the
        // tick the well lets go must find nothing. (Planted after the release it would be floating
        // the player really did after letting go, and vanilla is right to count that.)
        helper.runAtTickTime(1 + 10 + 14, () -> {
            helper.assertTrue(ApexGravity.cutOn(player) > 0.0D, "the Settle must still hold the player here");
            counter.magical$setAboveGroundTickCount(500);
        });
        helper.runAtTickTime(1 + 10 + GravityWell.SETTLE_TICKS + 3, () -> {
            helper.assertTrue(ApexGravity.cutOn(player) == 0.0D, "the player must have their gravity back");
            helper.assertTrue(counter.magical$aboveGroundTickCount() == 0,
                    "a released player must fall with a fresh count, got " + counter.magical$aboveGroundTickCount());
            pass(helper);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 80, batch = "event_horizon_3")
    public static void aBodyThatLeavesTheFieldGetsItsGravityBack(GameTestHelper helper) {
        floor(helper);
        Husk husk = husk(helper);
        helper.runAtTickTime(1, () -> well(helper, 600));
        helper.runAtTickTime(4, () -> helper.assertTrue(ApexGravity.cutOn(husk) > 0.0D, "the husk must be held"));
        helper.runAtTickTime(5, () -> {
            Vec3 away = helper.absoluteVec(Vec3.atBottomCenterOf(HUSK)).add(0.0D, 0.0D, GravityWell.FADE_RADIUS + 20.0D);
            husk.teleportTo(away.x, away.y, away.z);
        });
        // One scan later the body is no longer in the field and the well lets go of it.
        helper.runAtTickTime(5 + EventHorizonEntity.SCAN_INTERVAL + 2, () -> {
            helper.assertTrue(ApexGravity.cutOn(husk) == 0.0D, "a body out of the field must have its gravity back");
            pass(helper);
        });
    }

    // ------------------------------------------------------------------ the cast

    /**
     * Casts are below. Each is a batch of its own and stands outside the template's walled box
     * (barrier stops a ray and a body), ending every cast before and after it, since the dimension
     * holds three and a field is two hundred blocks across. A cast that changes the ground shrinks
     * the field through {@link EventHorizon#testRadius}, so the strip stays near the stage it builds.
     */
    private static ServerPlayer caster(GameTestHelper helper, String name, ApexTerrainMode mode, BlockPos at) {
        endWells(helper);
        ApexService.clear(helper.getLevel().getServer());
        EventHorizon.testRadius = 0.0D;
        EventHorizon.testSeed = 0L;
        forceStage(helper, true);
        ServerPlayer player = GameTestPlayers.survival(helper, at, name);
        ApexService.terrainOverride(player, mode);
        return player;
    }

    private static EventHorizonEntity cast(GameTestHelper helper, ServerPlayer caster, Vec3 core, boolean grounded) {
        return cast(helper, caster, core, grounded, MagicSkillTuning.DEFAULT);
    }

    private static EventHorizonEntity cast(GameTestHelper helper, ServerPlayer caster, Vec3 core, boolean grounded, MagicSkillTuning tuning) {
        EventHorizonEntity well = EventHorizonEntity.create(caster, MagicContent.EVENT_HORIZON.resolve(tuning), core, grounded);
        helper.assertTrue(well != null, "the cast was refused");
        helper.getLevel().addFreshEntity(well);
        return well;
    }

    private static void ground(GameTestHelper helper, int fromZ, int toZ) {
        for (int x = -2; x <= 6; x++) {
            for (int z = fromZ; z <= toZ; z++) {
                helper.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
            }
        }
    }

    private static Husk sturdyHusk(GameTestHelper helper, BlockPos at) {
        Husk husk = helper.spawn(EntityType.HUSK, at);
        husk.setNoAi(true);
        husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1024.0D);
        husk.setHealth(1024.0F);
        return husk;
    }

    private static void castPass(GameTestHelper helper) {
        ApexService.clear(helper.getLevel().getServer());
        EventHorizon.testRadius = 0.0D;
        EventHorizon.testSeed = 0L;
        forceStage(helper, false);
        pass(helper);
    }

    /**
     * The runner force-loads only the chunks under each template, and an entity ticks only in a
     * chunk that is entity-ticking: a core, a husk or an airborne core forty-eight blocks out that
     * lands in the chunk next door is loaded but frozen. The forced-chunk set is the runner's and it
     * unforces a neighbour's chunks when it cleans up after that neighbour, so a cast test holds its
     * own stage with a ticket of its own, which ticks entities whatever the simulation distance.
     */
    private static void forceStage(GameTestHelper helper, boolean forced) {
        BlockPos from = helper.absolutePos(new BlockPos(-20, 0, -20));
        BlockPos to = helper.absolutePos(new BlockPos(24, 0, 64));
        int minX = Math.min(from.getX(), to.getX()) >> 4;
        int maxX = Math.max(from.getX(), to.getX()) >> 4;
        int minZ = Math.min(from.getZ(), to.getZ()) >> 4;
        int maxZ = Math.max(from.getZ(), to.getZ()) >> 4;
        ServerLevel level = helper.getLevel();
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                ChunkPos pos = new ChunkPos(x, z);
                if (forced) {
                    level.getChunkSource().addRegionTicket(STAGE, pos, 2, pos, true);
                } else {
                    level.getChunkSource().removeRegionTicket(STAGE, pos, 2, pos, true);
                }
            }
        }
        if (forced) {
            GameTestChunks.awaitTicking(level, from, to);
        }
    }

    /** A strip seed whose patches fall across the far stage (forty-nine of its ninety columns, four deep). */
    private static final long STRIP_SEED = 21L;

    private static final TicketType<ChunkPos> STAGE = TicketType.create("magical_apex_stage", Comparator.comparingLong(ChunkPos::toLong));

    /**
     * The runner lays templates about ten blocks apart, and a stage this size reaches into the
     * neighbours' boxes and their barrier: a husk rising to the core stops under a stranger's ceiling.
     * Batches run one at a time, so the stage is cleared before it is built.
     */
    private static void clear(GameTestHelper helper, BlockPos from, BlockPos to) {
        ServerLevel level = helper.getLevel();
        for (BlockPos pos : BlockPos.betweenClosed(helper.absolutePos(from), helper.absolutePos(to))) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    /**
     * A husk falls up to the core, is billed for the fall and bitten on landing, is thrown out at the
     * Implosion, and has its gravity back when the cast ends; a bystanding player is held but never
     * has a velocity written.
     */
    @GameTest(template = TEMPLATE, timeoutTicks = 280, batch = "event_horizon_cast_1")
    public static void aHuskFallsToTheCoreIsBittenAndThrownOut(GameTestHelper helper) {
        clear(helper, new BlockPos(-3, 1, 6), new BlockPos(7, 16, 42));
        ground(helper, 8, 24);
        ServerPlayer caster = caster(helper, "horizon-cast-test", ApexTerrainMode.COSMETIC, new BlockPos(2, 2, 40));
        ServerPlayer bystander = GameTestPlayers.another(helper, new BlockPos(2, 2, 22), "horizon-bystander-test");
        Husk husk = sturdyHusk(helper, new BlockPos(2, 2, 12));
        Vec3 core = helper.absoluteVec(new Vec3(2.5D, 13.0D, 12.5D));
        float[] health = new float[2];
        double[] distance = new double[1];
        helper.runAtTickTime(1, () -> cast(helper, caster, core, false));
        helper.runAtTickTime(1 + EventHorizon.LENSING_END, () -> {
            health[0] = husk.getHealth();
            bystander.setDeltaMovement(Vec3.ZERO);
        });
        helper.runAtTickTime(1 + EventHorizon.LENSING_END + 40, () -> {
            float taken = health[0] - husk.getHealth();
            helper.assertTrue(taken > EventHorizon.corePin(520.0D) + 1.0D,
                    "the husk must be billed for its fall and bitten by the core, took " + taken);
            helper.assertTrue(husk.getBoundingBox().getCenter().distanceTo(core) <= GravityWell.coreRadius(EventHorizon.RADIUS_BASE) + 0.5D,
                    "the husk must be pinned on the core");
            helper.assertTrue(bystander.getDeltaMovement().lengthSqr() < STILL && !bystander.hurtMarked,
                    "the server must never write a player's velocity");
            helper.assertTrue(ApexGravity.cutOn(bystander) == 1.0D, "a player in the field must have their gravity cut");
        });
        helper.runAtTickTime(1 + EventHorizon.IMPLOSION - 1, () -> {
            health[1] = husk.getHealth();
            distance[0] = husk.getBoundingBox().getCenter().distanceTo(core);
        });
        helper.runAtTickTime(1 + EventHorizon.IMPLOSION + 3, () -> {
            float taken = health[1] - husk.getHealth();
            helper.assertTrue(taken >= EventHorizon.implosion(520.0D, 0, EventHorizon.editCap(EventHorizon.RADIUS_BASE)) - 1.0D,
                    "the Implosion must land, took " + taken);
            double now = husk.getBoundingBox().getCenter().distanceTo(core);
            helper.assertTrue(now > distance[0] + 2.0D, "the Implosion must throw the husk out: " + distance[0] + " -> " + now);
        });
        helper.runAtTickTime(1 + EventHorizon.TOTAL + 3, () -> {
            helper.assertTrue(ApexGravity.cutOn(husk) == 0.0D && ApexGravity.cutOn(bystander) == 0.0D,
                    "every body must have its gravity back when the cast ends");
            castPass(helper);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100, batch = "event_horizon_cast_2")
    public static void theCasterAndTheirWolfAreNotPulled(GameTestHelper helper) {
        clear(helper, new BlockPos(-3, 1, 6), new BlockPos(7, 10, 24));
        ground(helper, 8, 24);
        ServerPlayer caster = caster(helper, "horizon-owner-test", ApexTerrainMode.COSMETIC, new BlockPos(2, 2, 20));
        Wolf wolf = helper.spawn(EntityType.WOLF, new BlockPos(4, 2, 20));
        wolf.tame(caster);
        Husk husk = sturdyHusk(helper, new BlockPos(0, 2, 20));
        Vec3 core = helper.absoluteVec(new Vec3(2.5D, 6.0D, 12.5D));
        helper.runAtTickTime(1, () -> cast(helper, caster, core, false));
        helper.runAtTickTime(1 + EventHorizon.LENSING_END + 6, () -> {
            helper.assertTrue(ApexGravity.held(husk), "the husk must be held");
            helper.assertFalse(ApexGravity.held(caster), "the caster must be anchored");
            helper.assertFalse(ApexGravity.held(wolf), "the caster's wolf must be anchored");
            castPass(helper);
        });
    }

    /**
     * The caster is never touched, over the whole timeline of a grounded cast that eats and flies its
     * masses: no gravity cut, no velocity, no impulse, not a block moved; and the core stays put.
     */
    @GameTest(template = TEMPLATE, timeoutTicks = 300, batch = "event_horizon_cast_8")
    public static void theCasterStandsStillThroughTheWholeCast(GameTestHelper helper) {
        clear(helper, new BlockPos(-3, 1, 6), new BlockPos(7, 16, 42));
        ground(helper, 8, 38);
        ServerPlayer caster = caster(helper, "horizon-still-test", ApexTerrainMode.LASTING, new BlockPos(2, 2, 36));
        EventHorizon.testRadius = 40.0D;
        sturdyHusk(helper, new BlockPos(2, 2, 16));
        Vec3 core = helper.absoluteVec(new Vec3(2.5D, 4.0D, 12.5D));
        Vec3[] start = new Vec3[2];
        double gravity = caster.getAttributeValue(Attributes.GRAVITY);
        EventHorizonEntity[] well = new EventHorizonEntity[1];
        helper.runAtTickTime(1, () -> {
            start[0] = caster.position();
            start[1] = caster.getDeltaMovement();
            well[0] = cast(helper, caster, core, true);
        });
        for (int t = 2; t <= 1 + EventHorizon.TOTAL; t++) {
            int at = t;
            helper.runAtTickTime(t, () -> {
                helper.assertTrue(caster.position().distanceToSqr(start[0]) < STILL,
                        "the caster must not move, at tick " + at + ": " + start[0] + " -> " + caster.position());
                helper.assertTrue(caster.getDeltaMovement().distanceToSqr(start[1]) < STILL,
                        "the caster's velocity must not be written, at tick " + at + ": " + caster.getDeltaMovement());
                helper.assertFalse(caster.hurtMarked, "the caster must never be marked for a velocity, at tick " + at);
                helper.assertTrue(caster.getAttributeValue(Attributes.GRAVITY) == gravity && !ApexGravity.held(caster),
                        "the caster's gravity must not be cut, at tick " + at);
                helper.assertTrue(well[0].isRemoved() || well[0].position().distanceToSqr(core) < STILL,
                        "the core must stay where it was set, at tick " + at + ": " + well[0].position());
            });
        }
        helper.runAtTickTime(1 + EventHorizon.TOTAL + 3, () -> castPass(helper));
    }

    /** Walls are floors: stone between a body and the core holds it. The pull is the point, so the ground is left alone. */
    @GameTest(template = TEMPLATE, timeoutTicks = 240, batch = "event_horizon_cast_3")
    public static void aWallPastTheAppetiteHoldsAHuskBehindIt(GameTestHelper helper) {
        clear(helper, new BlockPos(-3, 1, 6), new BlockPos(7, 10, 41));
        ground(helper, 8, 40);
        ServerPlayer caster = caster(helper, "horizon-wall-test", ApexTerrainMode.COSMETIC, new BlockPos(2, 2, 6));
        for (int x = -3; x <= 7; x++) {
            for (int y = 2; y <= 9; y++) {
                helper.setBlock(new BlockPos(x, y, 30), Blocks.STONE);
                helper.setBlock(new BlockPos(x, y, 31), Blocks.STONE);
            }
        }
        Husk husk = sturdyHusk(helper, new BlockPos(2, 2, 33));
        // level with the husk's middle, so the pull runs straight into the wall and never along it
        Vec3 core = helper.absoluteVec(new Vec3(2.5D, 2.0D + husk.getBbHeight() * 0.5D, 14.5D));
        helper.runAtTickTime(1, () -> cast(helper, caster, core, true));
        helper.runAtTickTime(1 + 200, () -> {
            helper.assertTrue(husk.isAlive(), "the husk must survive behind the wall");
            helper.assertTrue(husk.getZ() >= helper.absoluteVec(new Vec3(0.0D, 0.0D, 32.0D)).z - 0.01D,
                    "the husk must stay behind the wall, it is at " + husk.position());
            helper.assertTrue(husk.getHealth() == husk.getMaxHealth(), "a body held by a wall it was resting near takes nothing");
            for (int x = -3; x <= 7; x++) {
                for (int y = 1; y <= 9; y++) {
                    for (int z = 8; z <= 40; z++) {
                        helper.setBlock(new BlockPos(x, y, z), Blocks.AIR);
                    }
                }
            }
            castPass(helper);
        });
    }

    /**
     * Into solid stone: no hole outside the crater but the strip's few layers off the top, a chest is
     * never eaten, and the cast stops at its cap. A field of forty, so the cap (2240) is reached long
     * before the crater is whole and the strip stays near the stage.
     */
    @GameTest(template = TEMPLATE, timeoutTicks = 300, batch = "event_horizon_cast_4")
    public static void theBiteDigsNothingOutsideItsCraterSkipsAChestAndStopsAtTheCap(GameTestHelper helper) {
        ServerPlayer caster = caster(helper, "horizon-bite-test", ApexTerrainMode.LASTING, new BlockPos(2, 2, 50));
        EventHorizon.testRadius = 40.0D;
        int cap = EventHorizon.editCap(40.0D);
        ServerLevel level = helper.getLevel();
        // over the template, whose chunk the runner keeps ticking; the cube starts above its barrier roof
        BlockPos centre = helper.absolutePos(new BlockPos(2, 22, 2));
        int reach = 15;
        for (BlockPos pos : BlockPos.betweenClosed(centre.offset(-reach, -reach, -reach), centre.offset(reach, reach, reach))) {
            level.setBlock(pos, Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        BlockPos chest = centre.offset(3, 0, 0);
        level.setBlock(chest, Blocks.CHEST.defaultBlockState(), Block.UPDATE_CLIENTS);
        EventHorizonEntity[] well = new EventHorizonEntity[1];
        int[] changed = new int[1];
        helper.runAtTickTime(1, () -> well[0] = cast(helper, caster, Vec3.atCenterOf(centre), true));
        helper.runAtTickTime(1 + EventHorizon.IMPLOSION - 1, () -> changed[0] = ApexService.cast(well[0]).terrain().changed());
        helper.runAtTickTime(1 + EventHorizon.TOTAL + 3, () -> {
            helper.assertTrue(well[0].isRemoved(), "the cast must end on time; t " + well[0].timelineTick() + " changed " + changed[0]);
            helper.assertTrue(changed[0] >= cap - 100 && changed[0] <= cap, "the cast must write to its cap of " + cap + " and no further: " + changed[0]);
            helper.assertTrue(level.getBlockState(chest).is(Blocks.CHEST), "a chest is never eaten");
            int stripped = centre.getY() + reach - 2;
            for (BlockPos pos : BlockPos.betweenClosed(centre.offset(-reach, -reach, -reach), centre.offset(reach, reach, reach))) {
                if (level.getBlockState(pos).isAir() && pos.getY() < stripped) {
                    BlockPos off = pos.subtract(centre);
                    helper.assertTrue(EventHorizon.biteReach(off.getX(), off.getY(), off.getZ()) <= EventHorizon.CRATER_RADIUS,
                            "nothing outside the crater may be carved below the strip's layers, found a hole at " + off);
                }
            }
            for (BlockPos pos : BlockPos.betweenClosed(centre.offset(-reach, -reach, -reach), centre.offset(reach, reach, reach))) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
            castPass(helper);
        });
    }

    /**
     * Height is the dial: a core twenty above the ground takes no bite at all, and the strip reaches
     * only the footprint the field touches, a layer deep there, and takes the leaves under it first.
     */
    @GameTest(template = TEMPLATE, timeoutTicks = 280, batch = "event_horizon_cast_5")
    public static void anAirborneCoreTakesNoBiteAndOnlyTheTopOfTheGround(GameTestHelper helper) {
        clear(helper, new BlockPos(-3, 1, 6), new BlockPos(7, 26, 42));
        for (int x = -2; x <= 6; x++) {
            for (int z = 8; z <= 30; z++) {
                for (int y = 1; y <= 3; y++) {
                    helper.setBlock(new BlockPos(x, y, z), Blocks.STONE);
                }
            }
        }
        helper.setBlock(new BlockPos(2, 4, 14), Blocks.OAK_LEAVES);
        ServerPlayer caster = caster(helper, "horizon-air-test", ApexTerrainMode.LASTING, new BlockPos(2, 2, 40));
        EventHorizon.testRadius = 40.0D;
        Vec3 core = helper.absoluteVec(new Vec3(2.5D, 24.0D, 14.5D));
        EventHorizonEntity[] well = new EventHorizonEntity[1];
        helper.runAtTickTime(1, () -> well[0] = cast(helper, caster, core, false));
        helper.runAtTickTime(1 + EventHorizon.IMPLOSION + 5, () -> {
            for (int x = -2; x <= 6; x++) {
                for (int z = 8; z <= 30; z++) {
                    helper.assertTrue(helper.getBlockState(new BlockPos(x, 1, z)).is(Blocks.STONE)
                                    && helper.getBlockState(new BlockPos(x, 2, z)).is(Blocks.STONE),
                            "an airborne core must take no bite and strip no deeper than a layer, at " + x + "," + z);
                }
            }
            for (int x = -3; x <= 7; x++) {
                for (int z = 6; z <= 42; z++) {
                    for (int y = 1; y <= 4; y++) {
                        helper.setBlock(new BlockPos(x, y, z), Blocks.AIR);
                    }
                }
            }
            castPass(helper);
        });
    }

    /** Three points of Size widen the field to 124, and the core that pins and the Implosion with it. */
    @GameTest(template = TEMPLATE, timeoutTicks = 20, batch = "event_horizon_cast_9")
    public static void threeSizePointsWidenTheField(GameTestHelper helper) {
        ServerPlayer caster = caster(helper, "horizon-size-test", ApexTerrainMode.COSMETIC, new BlockPos(2, 2, 40));
        Vec3 core = helper.absoluteVec(new Vec3(2.5D, 13.0D, 12.5D));
        EventHorizonEntity plain = cast(helper, caster, core, false);
        double plainRadius = plain.radius();
        ApexService.clear(helper.getLevel().getServer());
        endWells(helper);
        EventHorizonEntity wide = cast(helper, caster, core, false, new MagicSkillTuning(0, 0, 3, 0, 0));
        helper.assertTrue(Math.abs(plainRadius - EventHorizon.RADIUS_BASE) < 1.0E-3D, "no points must give the base radius: " + plainRadius);
        helper.assertTrue(Math.round(wide.radius()) == 124L, "three Size points must give a field of 124: " + wide.radius());
        helper.assertTrue(Math.abs(wide.implosionRadius() - EventHorizon.implosionRadius(wide.radius())) < 1.0E-6D
                        && wide.coreRadius() > plain.coreRadius(),
                "the Implosion and the core must follow the field");
        castPass(helper);
    }

    /**
     * Past the crater the strip takes the top of the ground and nothing under its deepest gouge: on a
     * stage of grass over six of stone, columns twenty-one to thirty out, just past the crater's rim,
     * lose their top in patches, and the stone {@link EventHorizon#GOUGE_DEPTH_MAX} under the top stands
     * in every one of them. The seed is fixed, so the patches fall the same way every run; on a random
     * one this window is bare about one cast in twenty.
     */
    @GameTest(template = TEMPLATE, timeoutTicks = 280, batch = "event_horizon_cast_10")
    public static void theStripTakesTheTopOfTheGroundFarOutAndNothingUnder(GameTestHelper helper) {
        clear(helper, new BlockPos(-3, 1, 6), new BlockPos(7, 16, 44));
        int top = 7;
        for (int x = -2; x <= 6; x++) {
            for (int z = 8; z <= 42; z++) {
                for (int y = 1; y < top; y++) {
                    helper.setBlock(new BlockPos(x, y, z), Blocks.STONE);
                }
                helper.setBlock(new BlockPos(x, top, z), Blocks.GRASS_BLOCK);
            }
        }
        ServerPlayer caster = caster(helper, "horizon-strip-test", ApexTerrainMode.LASTING, new BlockPos(2, top + 1, 42));
        EventHorizon.testRadius = 40.0D;
        EventHorizon.testSeed = STRIP_SEED;
        Vec3 core = helper.absoluteVec(new Vec3(2.5D, top + 3.0D, 12.5D));
        EventHorizonEntity[] well = new EventHorizonEntity[1];
        int[] changed = new int[1];
        helper.runAtTickTime(1, () -> well[0] = cast(helper, caster, core, true));
        helper.runAtTickTime(1 + EventHorizon.IMPLOSION - 1, () -> changed[0] = ApexService.cast(well[0]).terrain().changed());
        helper.runAtTickTime(1 + EventHorizon.IMPLOSION + 5, () -> {
            int stripped = 0;
            int columns = 0;
            int under = top - EventHorizon.GOUGE_DEPTH_MAX;
            for (int x = -2; x <= 6; x++) {
                for (int z = 33; z <= 42; z++) {
                    columns++;
                    if (!helper.getBlockState(new BlockPos(x, top, z)).is(Blocks.GRASS_BLOCK)) {
                        stripped++;
                    }
                    helper.assertTrue(helper.getBlockState(new BlockPos(x, under, z)).is(Blocks.STONE),
                            "nothing under the deepest gouge may go past the crater, at " + x + "," + z);
                }
            }
            helper.assertTrue(stripped >= 4, "the strip must take the top of the ground past the crater: " + stripped + " of " + columns
                    + " (the cast changed " + changed[0] + " of " + EventHorizon.editCap(40.0D) + ", read " + well[0].columnsRead() + " columns)");
            for (int x = -3; x <= 7; x++) {
                for (int z = 6; z <= 44; z++) {
                    for (int y = 1; y <= top; y++) {
                        helper.setBlock(new BlockPos(x, y, z), Blocks.AIR);
                    }
                }
            }
            castPass(helper);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 20, batch = "event_horizon_cast_6")
    public static void theFusionConsumesFallenFirmamentAndDiaspora(GameTestHelper helper) {
        ServerPlayer player = GameTestPlayers.survival(helper, new BlockPos(2, 2, 2), "horizon-fusion-test");
        PlayerMagicState state = player.getData(MagicalAttachments.MAGIC_STATE);
        state.unlockClass(MagicalClasses.MAGIC_ORIGINATOR);
        state.unlock(MagicContent.FALLEN_FIRMAMENT.id());
        state.unlock(MagicContent.DIASPORA.id());
        helper.assertTrue(MagicFusionService.create(player, state, MagicContent.FALLEN_FIRMAMENT.id(), MagicContent.DIASPORA.id()),
                "the fusion must succeed");
        helper.assertTrue(state.hasUnlocked(MagicContent.EVENT_HORIZON.id()), "Event Horizon must be created");
        helper.assertFalse(state.hasUnlocked(MagicContent.FALLEN_FIRMAMENT.id()), "Fallen Firmament must be consumed");
        helper.assertFalse(state.hasUnlocked(MagicContent.DIASPORA.id()), "Diaspora must be consumed");
        helper.succeed();
    }

    /** A near core is taken; the debug waiver casts a 260 bill from a pool of 100. */
    @GameTest(template = TEMPLATE, timeoutTicks = 40, batch = "event_horizon_cast_7")
    public static void aNearCoreIsTakenAndTheWaiverPays(GameTestHelper helper) {
        clear(helper, new BlockPos(-3, 1, 6), new BlockPos(7, 16, 60));
        ground(helper, 6, 40);
        ServerPlayer caster = caster(helper, "horizon-aim-test", ApexTerrainMode.COSMETIC, new BlockPos(2, 2, 8));
        PlayerMagicState state = caster.getData(MagicalAttachments.MAGIC_STATE);
        state.unlock(MagicContent.EVENT_HORIZON.id());
        state.setMana(state.maxMana());
        caster.setYRot(0.0F);
        // the floor eight blocks out: a near core is taken, the caster is exempt from their own well
        caster.setXRot(11.4F);
        EventHorizonSkill.Core near = EventHorizonSkill.coreFor(caster);
        helper.assertTrue(near != null && near.grounded(), "a near core on the ground must be taken");
        int mana = state.mana();
        // steeply up, at nothing within 96: the core hangs 64 along the look and the waiver pays for it
        caster.setXRot(-60.0F);
        EventHorizonSkill.Core air = EventHorizonSkill.coreFor(caster);
        helper.assertTrue(air != null && !air.grounded(), "a crosshair on nothing must hang the core in the air");
        helper.assertTrue(MagicContent.EVENT_HORIZON.resolve(MagicSkillTuning.DEFAULT).manaCost() > state.maxMana(), "the test needs a cost beyond the pool");
        MagicPrice.waiving(caster, () -> MagicCastingService.castById(caster, MagicContent.EVENT_HORIZON.id(), false));
        // the core hangs sixty-four blocks out, where the chunk may not have loaded yet, so the cast is
        // read off the clock it starts rather than off the entity
        helper.assertTrue(state.isSkillOnCooldown(MagicContent.EVENT_HORIZON.id()),
                "the waiver must cast a skill whose price is beyond the pool");
        helper.assertTrue(state.mana() == mana, "the waiver must take nothing");
        castPass(helper);
    }
}
