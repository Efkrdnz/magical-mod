package com.efkrdnz.magical.magic;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.entity.MagicOpponentEntity;
import com.efkrdnz.magical.entity.SovereignAegisEntity;
import com.efkrdnz.magical.gametest.GameTestPlayers;
import com.efkrdnz.magical.registry.MagicalAttachments;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * The two wards after the tier shift, in a live level.
 *
 * <p>The shift put the old top row below the apex, so a player's Crucible stopped piercing. An
 * Ascendant casts one tier above its book ({@link ApexCaster}), which is what keeps its Crucible
 * going through a raised Ultimate Protection; neither a clone nor a player gets that. And the
 * boss's own ward now opens only to what is still at the apex.
 */
@GameTestHolder(MagicalMod.MODID)
@PrefixGameTestTemplate(false)
public final class ApexGameTests {

    private static final String TEMPLATE = "unwaking_empty";
    private static final BlockPos STAND = new BlockPos(2, 2, 2);
    private static final BlockPos OPPOSITE = new BlockPos(2, 2, 6);
    private static final float HIT = 50.0F;

    private ApexGameTests() {}

    @GameTest(template = TEMPLATE, timeoutTicks = 40, batch = "apex_ward_1")
    public static void anAscendantsCrucibleGoesThroughARaisedWardAndNobodyElses(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer warded = GameTestPlayers.survival(helper, STAND, "warded-test");
        ServerPlayer caster = GameTestPlayers.another(helper, OPPOSITE, "caster-test");
        PlayerMagicState state = warded.getData(MagicalAttachments.MAGIC_STATE);
        state.setMana(state.maxMana());
        MagicSkillDefinition protection = MagicContent.AEGIS_ULTIMATE_PROTECTION;
        SovereignAegisEntity.toggleUltimate(level, warded, protection.resolve(state.tuningFor(protection.id())));
        helper.assertTrue(SovereignAegisEntity.hasUltimate(warded), "the test needs Ultimate Protection standing");

        MagicOpponentEntity ascendant = MagicOpponentEntity.ascendant(level, 8);
        MagicOpponentEntity clone = MagicOpponentEntity.cloneFrom(caster, 5);
        float fromAscendant = crucibleInto(warded, ascendant);
        float fromClone = crucibleInto(warded, clone);
        float fromPlayer = crucibleInto(warded, caster);

        if (SovereignAegisEntity.hasUltimate(warded)) {
            SovereignAegisEntity.toggleUltimate(level, warded, protection.resolve(state.tuningFor(protection.id())));
        }
        helper.assertTrue(fromAscendant == HIT,
                "an Ascendant casts one tier above its book, so its Crucible must reach the apex and go through: " + fromAscendant);
        helper.assertTrue(fromClone == 0.0F, "a clone is the player's copy and gets no boost: " + fromClone);
        helper.assertTrue(fromPlayer == 0.0F, "a player's Crucible is below the apex since the shift: " + fromPlayer);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 40, batch = "apex_ward_2")
    public static void aWardedAscendantRefusesCrucibleAndJudgementBreaksIt(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = GameTestPlayers.survival(helper, STAND, "breaker-test");
        MagicOpponentEntity ascendant = MagicOpponentEntity.ascendant(level, 9);
        Vec3 at = GameTestPlayers.onFloor(helper, OPPOSITE);
        ascendant.moveTo(at.x, at.y, at.z, 180.0F, 0.0F);
        ascendant.setNoAi(true);
        // The ward is raised by the boss's own burst, which a test cannot wait for; the save tag is
        // the one door to it from outside. The barrier an Ascendant spawns with goes through the
        // same door, because it would soak a hit the ward let through and hide what the ward did.
        CompoundTag tag = ascendant.saveWithoutId(new CompoundTag());
        tag.putInt("WardTicks", 200);
        tag.getCompound("MagicState").putInt("barrier", 0);
        ascendant.load(tag);
        level.addFreshEntity(ascendant);
        helper.assertTrue(ascendant.isWarded(), "the test needs the tier 9 ward standing");

        float health = ascendant.getHealth();
        DamageSource source = level.damageSources().indirectMagic(player, player);
        MagicDamageService.hurt(ascendant, source, 20.0F, MagicContent.CRUCIBLE.id());
        boolean refused = ascendant.getHealth() == health && ascendant.isWarded();
        MagicDamageService.hurt(ascendant, source, 20.0F, MagicContent.JUDGEMENT.id());
        boolean landed = ascendant.getHealth() < health;
        boolean broken = !ascendant.isWarded();
        ascendant.discard();

        helper.assertTrue(refused, "a player's Crucible is below the apex since the shift and must be deleted by the ward");
        helper.assertTrue(landed, "Judgement is at the apex and must land through the ward");
        helper.assertTrue(broken, "and the one thing that gets through takes the ward with it");
        helper.succeed();
    }

    /** What a raised Ultimate Protection lets through of a Crucible {@code caster} threw at {@code target}. */
    private static float crucibleInto(ServerPlayer target, Entity caster) {
        DamageSource source = target.serverLevel().damageSources().indirectMagic(caster, caster);
        ResourceLocation previous = Apex.beginAttribution(MagicContent.CRUCIBLE.id());
        try {
            return SovereignAegisEntity.rewriteIncomingDamage(target, source, HIT);
        } finally {
            Apex.endAttribution(previous);
        }
    }
}
