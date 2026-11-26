package com.efkrdnz.magical.classes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.efkrdnz.magical.magic.PlayerMagicState;
import java.util.List;
import java.util.Set;
import net.minecraft.SharedConstants;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** An Esper walks one path: owning one child of the fork shuts every other. */
class EsperForkTest {

    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath("magical", path);
    }

    @Test
    void aTakenSiblingShutsTheOthersAndNotItself() {
        List<ResourceLocation> paths = List.of(id("telekinetic"), id("pyrokinetic"), id("hydrokinetic"));
        Set<ResourceLocation> owned = Set.of(id("pyrokinetic"));
        assertEquals(id("pyrokinetic"), MagicalClasses.siblingTaken(id("telekinetic"), paths, owned::contains));
        assertEquals(id("pyrokinetic"), MagicalClasses.siblingTaken(id("hydrokinetic"), paths, owned::contains));
        assertNull(MagicalClasses.siblingTaken(id("pyrokinetic"), paths, owned::contains), "the path taken is not shut by itself");
        assertNull(MagicalClasses.siblingTaken(id("telekinetic"), paths, ignored -> false), "nothing taken, nothing shut");
    }

    @Test
    void onlyEsperIsAnExclusiveFork() {
        assertTrue(MagicalClasses.exclusiveFork(MagicalClasses.ESPER));
        for (MagicalClassDefinition definition : MagicalClasses.all()) {
            if (!MagicalClasses.ESPER.equals(definition.id())) {
                assertFalse(MagicalClasses.exclusiveFork(definition.id()), definition.id() + " became a fork");
            }
        }
    }

    @Test
    void theLineIsSecretAndOneRungPerTier() {
        List<ResourceLocation> line = List.of(MagicalClasses.ESPER, MagicalClasses.TELEKINETIC, MagicalClasses.FAR_HAND,
                MagicalClasses.HUNDRED_HANDS, MagicalClasses.WORLD_LIFTER, MagicalClasses.UNMOVED_MOVER);
        for (int rung = 0; rung < line.size(); rung++) {
            MagicalClassDefinition definition = MagicalClasses.get(line.get(rung));
            assertTrue(definition.secret(), definition.id() + " is visible");
            assertEquals(rung, definition.tier(), definition.id() + " tier");
        }
        assertTrue(MagicalClasses.get(MagicalClasses.ESPER).rewardSkills().isEmpty(), "Esper is a milestone: it grants nothing");
        assertFalse(MagicalClasses.startingRoots().contains(MagicalClasses.get(MagicalClasses.ESPER)), "never offered at first spawn");
    }

    @Test
    void evolvingAlongThePathWorksAndTheCostIsSpent() {
        PlayerMagicState state = new PlayerMagicState();
        assertTrue(state.unlockClass(MagicalClasses.ESPER));
        state.addClassXp(MagicalClasses.ESPER, 100);
        assertTrue(state.canEvolveClass(MagicalClasses.TELEKINETIC));
        assertTrue(state.evolveClass(MagicalClasses.TELEKINETIC));
        assertEquals(100 - MagicalClasses.COST_KINESIS_1, state.classXpPool(MagicalClasses.ESPER));
        assertNull(MagicalClasses.forkTakenInstead(MagicalClasses.TELEKINETIC, state::hasClass), "a path does not shut itself");
    }
}
