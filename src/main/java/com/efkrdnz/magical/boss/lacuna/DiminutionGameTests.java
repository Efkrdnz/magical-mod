package com.efkrdnz.magical.boss.lacuna;

import com.efkrdnz.magical.MagicalMod;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** A body shrunk the way the Lacuna's globe shrinks it, in a live level. */
@GameTestHolder(MagicalMod.MODID)
@PrefixGameTestTemplate(false)
public final class DiminutionGameTests {
    private static final String TEMPLATE = "unwaking_empty";

    private DiminutionGameTests() {}

    @GameTest(template = TEMPLATE, timeoutTicks = 20, batch = "lacuna_diminution_1")
    public static void aBodyShrinksWholeAndComesBackWhole(GameTestHelper helper) {
        Husk husk = helper.spawn(EntityType.HUSK, new BlockPos(2, 2, 2));
        husk.setNoAi(true);
        float height = husk.getBbHeight();
        double speed = husk.getAttributeValue(Attributes.MOVEMENT_SPEED);
        double gravity = husk.getAttributeValue(Attributes.GRAVITY);

        DiminutionService.apply(husk, Diminution.GLOBE);
        helper.assertTrue(Math.abs(husk.getBbHeight() - height * Diminution.GLOBE) < 1.0E-3, "the body is " + husk.getBbHeight() + " tall");
        helper.assertTrue(Math.abs(husk.getAttributeValue(Attributes.MOVEMENT_SPEED) - speed * Diminution.GLOBE) < 1.0E-6, "its stride was not scaled");
        helper.assertTrue(Math.abs(husk.getAttributeValue(Attributes.GRAVITY) - gravity * Diminution.GLOBE) < 1.0E-6, "its gravity was not scaled");
        helper.assertTrue(Math.abs(DiminutionService.factor(husk) - Diminution.GLOBE) < 1.0E-9, "the factor does not read back");

        // A second factor replaces the first rather than stacking on it.
        DiminutionService.apply(husk, 0.5);
        helper.assertTrue(Math.abs(husk.getBbHeight() - height * 0.5) < 1.0E-3, "a second factor stacked on the first");

        DiminutionService.clear(husk);
        helper.assertTrue(Math.abs(husk.getBbHeight() - height) < 1.0E-3, "it did not come back whole");
        helper.assertTrue(Math.abs(husk.getAttributeValue(Attributes.MOVEMENT_SPEED) - speed) < 1.0E-9, "its stride did not come back");
        helper.assertTrue(DiminutionService.factor(husk) == Diminution.WHOLE, "a whole body reads as shrunk");
        helper.succeed();
    }
}
