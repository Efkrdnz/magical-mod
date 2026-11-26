package com.efkrdnz.magical.magic.apex;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.entity.apex.CycloneEntity;
import com.efkrdnz.magical.entity.fx.SpellEffectEntity;
import com.efkrdnz.magical.entity.fx.ThrownSpellEntity;
import com.efkrdnz.magical.gametest.GameTestChunks;
import com.efkrdnz.magical.gametest.GameTestPlayers;
import com.efkrdnz.magical.magic.MagicCastingService;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicPrice;
import com.efkrdnz.magical.magic.MagicSkillTuning;
import com.efkrdnz.magical.magic.PlayerMagicState;
import com.efkrdnz.magical.magic.cast.HoldService;
import com.efkrdnz.magical.magic.primordial.StormElement;
import com.efkrdnz.magical.registry.MagicalAttachments;
import com.efkrdnz.magical.registry.MagicalEntities;
import java.util.Comparator;
import java.util.List;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * The Cyclone against a real level. The arithmetic is pinned by {@code CycloneTest}; what only a level
 * shows is pinned here: the held cast and its release, no roof as shelter, the gate that feeds on its
 * owner's spells and dispels a stranger's, the refusal before the bill, the acquittal, and COSMETIC.
 * Each is a batch of its own on a stone stage outside the template, every cast ended before and after.
 */
@GameTestHolder(MagicalMod.MODID)
@PrefixGameTestTemplate(false)
public final class CycloneGameTests {
    private static final String TEMPLATE = "unwaking_empty";
    private static final BlockPos FOOT = new BlockPos(2, 1, 40);
    private static final int REACH = 28;
    private static final TicketType<ChunkPos> STAGE = TicketType.create("magical_cyclone_stage", Comparator.comparingLong(ChunkPos::toLong));

    private CycloneGameTests() {}

    private static void stage(GameTestHelper helper, boolean forced) {
        ServerLevel level = helper.getLevel();
        BlockPos from = helper.absolutePos(FOOT.offset(-REACH - 8, 0, -REACH - 8));
        BlockPos to = helper.absolutePos(FOOT.offset(REACH + 8, 0, REACH + 8));
        for (int x = Math.min(from.getX(), to.getX()) >> 4; x <= Math.max(from.getX(), to.getX()) >> 4; x++) {
            for (int z = Math.min(from.getZ(), to.getZ()) >> 4; z <= Math.max(from.getZ(), to.getZ()) >> 4; z++) {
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

    /** Stone at the stage's floor with the air above it cleared, or all of it given back to air. */
    private static void ground(GameTestHelper helper, boolean lay) {
        ServerLevel level = helper.getLevel();
        BlockPos centre = helper.absolutePos(FOOT);
        for (int dx = -REACH; dx <= REACH; dx++) {
            for (int dz = -REACH; dz <= REACH; dz++) {
                BlockPos column = centre.offset(dx, 0, dz);
                for (int dy = lay ? 0 : -10; dy <= 10; dy++) {
                    Block block = lay && dy == 0 ? Blocks.STONE : Blocks.AIR;
                    level.setBlock(column.above(dy), block.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
            }
        }
    }

    private static void end(GameTestHelper helper) {
        for (CycloneEntity storm : helper.getLevel().getEntities(MagicalEntities.CYCLONE.get(), storm -> true)) {
            storm.discard();
        }
        ApexService.clear(helper.getLevel().getServer());
    }

    private static ServerPlayer caster(GameTestHelper helper, ApexTerrainMode mode, BlockPos at, String name) {
        end(helper);
        stage(helper, true);
        ground(helper, true);
        ServerPlayer player = GameTestPlayers.survival(helper, at, name);
        ApexService.terrainOverride(player, mode);
        PlayerMagicState state = player.getData(MagicalAttachments.MAGIC_STATE);
        state.unlock(MagicContent.CYCLONE.id());
        state.equip(0, MagicContent.CYCLONE.id());
        state.setMana(state.maxMana());
        return player;
    }

    private static Vec3 foot(GameTestHelper helper) {
        return helper.absoluteVec(Vec3.atBottomCenterOf(FOOT.above()));
    }

    /** A storm on the stage's foot, touched down at once; the caster stands south of it, looking at it. */
    private static CycloneEntity formed(GameTestHelper helper, ServerPlayer caster) {
        Vec3 foot = foot(helper);
        caster.lookAt(EntityAnchorArgument.Anchor.EYES, foot);
        CycloneEntity storm = CycloneEntity.create(caster, MagicContent.CYCLONE.resolve(MagicSkillTuning.DEFAULT), foot);
        helper.assertTrue(storm != null, "the cast was refused");
        helper.getLevel().addFreshEntity(storm);
        storm.formNow();
        return storm;
    }

    private static Husk sturdyHusk(GameTestHelper helper, BlockPos at) {
        Husk husk = helper.spawn(EntityType.HUSK, at);
        husk.setNoAi(true);
        husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1024.0D);
        husk.setHealth(1024.0F);
        return husk;
    }

    private static List<CycloneEntity> storms(GameTestHelper helper) {
        return List.copyOf(helper.getLevel().getEntities(MagicalEntities.CYCLONE.get(), storm -> true));
    }

    private static void pass(GameTestHelper helper) {
        end(helper);
        ground(helper, false);
        stage(helper, false);
        helper.succeed();
    }

    /** Held, it touches down at the charge; let go at half the charge, it unravels and leaves the short cooldown. */
    @GameTest(template = TEMPLATE, timeoutTicks = 320, batch = "cyclone_1")
    public static void aHeldCastFormsAtTheChargeAndALetGoOneUnravels(GameTestHelper helper) {
        ServerPlayer caster = caster(helper, ApexTerrainMode.COSMETIC, FOOT.offset(0, 1, -16), "cyclone-hold-test");
        PlayerMagicState state = caster.getData(MagicalAttachments.MAGIC_STATE);
        int charge = Cyclone.chargeTicks(0);
        int second = charge + 20;
        int release = second + charge / 2;
        Runnable cast = () -> {
            // into the stone, not along its face: a ray that grazes the top can miss it
            caster.lookAt(EntityAnchorArgument.Anchor.EYES, foot(helper).subtract(0.0D, 0.5D, 0.0D));
            MagicPrice.waiving(caster, () -> MagicCastingService.castById(caster, MagicContent.CYCLONE.id(), false));
        };
        for (int tick = 1; tick <= 300; tick++) {
            boolean hold = tick < release;
            helper.runAtTickTime(tick, () -> HoldService.setHeld(caster, 0, hold));
        }
        helper.runAtTickTime(1, () -> {
            cast.run();
            helper.assertTrue(storms(helper).size() == 1, "probe: storms " + storms(helper).size() + ", cooling " + state.skillCooldown(MagicContent.CYCLONE.id())
                    + ", mana " + state.mana() + "/" + state.maxMana() + ", unlocked " + state.hasUnlocked(MagicContent.CYCLONE.id())
                    + ", blocker " + com.efkrdnz.magical.magic.status.MagicStatusService.castBlocker(caster) + ", look " + caster.getLookAngle()
                    + ", xrot " + caster.getXRot() + ", live " + ApexService.liveCount(helper.getLevel().getServer()));
        });
        helper.runAtTickTime(3, () -> {
            Vec3 aimed = com.efkrdnz.magical.magic.skill.water.CycloneSkill.aimFoot(caster);
            helper.assertTrue(storms(helper).size() == 1, "the held cast raised " + storms(helper).size() + " storms; foot " + aimed
                    + ", sky " + (aimed != null && com.efkrdnz.magical.magic.primordial.PrimordialService.opensToSky(helper.getLevel(), BlockPos.containing(aimed)))
                    + ", cooling " + state.isSkillOnCooldown(MagicContent.CYCLONE.id()) + ", held " + HoldService.isHeldSkill(caster, MagicContent.CYCLONE.id())
                    + ", eye " + caster.getEyePosition() + ", look " + caster.getLookAngle() + ", want " + foot(helper)
                    + ", stone " + helper.getBlockState(FOOT) + ", live " + ApexService.liveCount(helper.getLevel().getServer())
                    + ", refuses " + com.efkrdnz.magical.magic.cast.SkillCastRegistry.get(MagicContent.CYCLONE.id()).refuses(caster, false));
        });
        helper.runAtTickTime(charge - 4, () -> {
            List<CycloneEntity> all = storms(helper);
            helper.assertTrue(all.size() == 1 && all.get(0).phase() == CycloneEntity.FORMING, "one storm forming before the charge ends: "
                    + all.size() + (all.isEmpty() ? "" : " phase " + all.get(0).phase() + " at " + all.get(0).timelineTick()));
        });
        helper.runAtTickTime(charge + 4, () -> {
            List<CycloneEntity> all = storms(helper);
            helper.assertTrue(all.size() == 1 && all.get(0).phase() == CycloneEntity.FORMED, "touched down at the charge");
            end(helper);
            state.setSkillCooldown(MagicContent.CYCLONE.id(), 0);
        });
        helper.runAtTickTime(second, () -> {
            cast.run();
            helper.assertTrue(storms(helper).size() == 1, "the second cast raised " + storms(helper).size() + " storms");
        });
        helper.runAtTickTime(release - 2, () -> helper.assertTrue(storms(helper).size() == 1, "the second cast is forming"));
        helper.runAtTickTime(release + Cyclone.DISPEL_TICKS + 6, () -> {
            helper.assertTrue(storms(helper).isEmpty(), "a storm let go before it touched down unravels");
            int left = state.skillCooldown(MagicContent.CYCLONE.id());
            helper.assertTrue(left > 0 && left <= Cyclone.DISPEL_COOLDOWN, "and leaves the short cooldown, got " + left);
            pass(helper);
        });
    }

    /** A husk under two blocks of stone sixteen out is struck, and the roof is worn away. */
    @GameTest(template = TEMPLATE, timeoutTicks = 140, batch = "cyclone_2")
    public static void noRoofIsShelter(GameTestHelper helper) {
        ServerPlayer caster = caster(helper, ApexTerrainMode.LASTING, FOOT.offset(0, 1, -20), "cyclone-roof-test");
        BlockPos at = FOOT.offset(16, 1, 0);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                helper.setBlock(at.offset(dx, 3, dz), Blocks.STONE);
                helper.setBlock(at.offset(dx, 4, dz), Blocks.STONE);
            }
        }
        Husk husk = sturdyHusk(helper, at);
        helper.runAtTickTime(1, () -> formed(helper, caster));
        helper.runAtTickTime(110, () -> {
            helper.assertTrue(husk.getHealth() < 1024.0F, "the husk under the roof was never struck");
            int standing = 0;
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    standing += helper.getBlockState(at.offset(dx, 3, dz)).isAir() ? 0 : 1;
                    standing += helper.getBlockState(at.offset(dx, 4, dz)).isAir() ? 0 : 1;
                }
            }
            helper.assertTrue(standing == 0, standing + " roof blocks still stand");
            pass(helper);
        });
    }

    /** The caster's own spell feeds the storm its element; a stranger's is dispelled. */
    @GameTest(template = TEMPLATE, timeoutTicks = 60, batch = "cyclone_3")
    public static void itFeedsOnItsOwnersSpellAndEatsAStrangers(GameTestHelper helper) {
        ServerPlayer caster = caster(helper, ApexTerrainMode.COSMETIC, FOOT.offset(0, 1, -20), "cyclone-feed-test");
        ServerPlayer stranger = GameTestPlayers.another(helper, FOOT.offset(0, 1, 20), "cyclone-stranger-test");
        CycloneEntity[] storm = new CycloneEntity[1];
        ThrownSpellEntity[] theirs = new ThrownSpellEntity[1];
        helper.runAtTickTime(1, () -> storm[0] = formed(helper, caster));
        helper.runAtTickTime(3, () -> {
            helper.assertTrue(storm[0].state().calm(), "a fresh storm is dust");
            throwInto(helper, storm[0], caster, -4.0D);
        });
        helper.runAtTickTime(10, () -> {
            var fed = storm[0].state();
            helper.assertTrue(fed.element() == StormElement.EMBER && fed.stacks() == 1,
                    "the owner's fire must make the storm Ember I, got " + fed.element() + " " + fed.stacks());
            theirs[0] = throwInto(helper, storm[0], stranger, 4.0D);
        });
        helper.runAtTickTime(18, () -> {
            helper.assertTrue(theirs[0].isRemoved(), "a stranger's spell in the funnel is dispelled");
            helper.assertTrue(storm[0].state().element() == StormElement.EMBER && storm[0].state().stacks() == 1,
                    "and feeds the storm nothing");
            pass(helper);
        });
    }

    private static ThrownSpellEntity throwInto(GameTestHelper helper, CycloneEntity storm, ServerPlayer owner, double side) {
        Vec3 from = storm.position().add(side, 3.0D, 0.0D);
        Vec3 dir = new Vec3(-Math.signum(side), 0.0D, 0.0D);
        SpellEffectEntity template = SpellEffectEntity.create(helper.getLevel(), MagicContent.SLAG_ROLLER,
                MagicContent.SLAG_ROLLER.resolve(MagicSkillTuning.DEFAULT), owner, from, 60, 0.5F, dir, 7);
        ThrownSpellEntity thrown = ThrownSpellEntity.create(helper.getLevel(), template, from, dir.scale(0.3D), 0.0F, 1.0F, 0, 60);
        helper.getLevel().addFreshEntity(thrown);
        return thrown;
    }

    /** Under a roof the storm is refused before anything is billed. */
    @GameTest(template = TEMPLATE, timeoutTicks = 40, batch = "cyclone_4")
    public static void aRoofedSiteIsRefusedBeforeTheBill(GameTestHelper helper) {
        ServerPlayer caster = caster(helper, ApexTerrainMode.COSMETIC, FOOT.offset(0, 1, -16), "cyclone-refuse-test");
        PlayerMagicState state = caster.getData(MagicalAttachments.MAGIC_STATE);
        for (int dx = -8; dx <= 8; dx++) {
            for (int dz = -24; dz <= 0; dz++) {
                helper.setBlock(FOOT.offset(dx, 6, dz), Blocks.STONE);
            }
        }
        helper.runAtTickTime(2, () -> {
            caster.setYRot(0.0F);
            caster.setXRot(20.0F);
            int mana = state.mana();
            MagicPrice.waiving(caster, () -> MagicCastingService.castById(caster, MagicContent.CYCLONE.id(), false));
            helper.assertTrue(state.mana() == mana, "a refused storm must not touch mana");
            helper.assertTrue(!state.isSkillOnCooldown(MagicContent.CYCLONE.id()), "nor start the cooldown");
            helper.assertTrue(storms(helper).isEmpty(), "and nothing may form");
            pass(helper);
        });
    }

    /** A defender who answered the storm is never struck by it. */
    @GameTest(template = TEMPLATE, timeoutTicks = 60, batch = "cyclone_5")
    public static void anAcquittedDefenderTakesNoDamage(GameTestHelper helper) {
        ServerPlayer caster = caster(helper, ApexTerrainMode.COSMETIC, FOOT.offset(0, 1, -20), "cyclone-judge-test");
        ServerPlayer defender = GameTestPlayers.another(helper, FOOT.offset(6, 1, 0), "cyclone-defender-test");
        Husk husk = sturdyHusk(helper, FOOT.offset(-6, 1, 0));
        float[] before = new float[1];
        helper.runAtTickTime(1, () -> {
            CycloneEntity storm = formed(helper, caster);
            ApexService.cast(storm).acquittal().add(defender);
            storm.addExempt(defender);
            before[0] = defender.getHealth();
        });
        helper.runAtTickTime(45, () -> {
            helper.assertTrue(husk.getHealth() < 1024.0F, "the husk beside them was struck");
            helper.assertTrue(defender.getHealth() >= before[0], "the acquitted defender was struck: " + defender.getHealth());
            pass(helper);
        });
    }

    /** COSMETIC: the storm stands, and not one block changes. */
    @GameTest(template = TEMPLATE, timeoutTicks = 100, batch = "cyclone_6")
    public static void cosmeticChangesNoBlock(GameTestHelper helper) {
        ServerPlayer caster = caster(helper, ApexTerrainMode.COSMETIC, FOOT.offset(0, 1, -20), "cyclone-cosmetic-test");
        CycloneEntity[] storm = new CycloneEntity[1];
        helper.runAtTickTime(1, () -> storm[0] = formed(helper, caster));
        helper.runAtTickTime(80, () -> {
            ApexCast cast = ApexService.cast(storm[0]);
            helper.assertTrue(cast != null && cast.terrain().changed() == 0 && storm[0].torn() == 0,
                    "COSMETIC changed " + (cast == null ? -1 : cast.terrain().changed()) + " blocks");
            int stone = 0;
            for (int dx = -12; dx <= 12; dx++) {
                stone += helper.getBlockState(FOOT.offset(dx, 0, 0)).is(Blocks.STONE) ? 1 : 0;
            }
            helper.assertTrue(stone == 25, "the floor under the storm changed: " + stone + " of 25 stone");
            pass(helper);
        });
    }
}
