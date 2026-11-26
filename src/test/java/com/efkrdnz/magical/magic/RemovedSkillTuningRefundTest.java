package com.efkrdnz.magical.magic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

import net.minecraft.SharedConstants;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * Tuning spent on a skill the mod no longer has (Fault Line and the rest of the old Primordial five)
 * comes back as a refund on load, once: the dead entry is not saved again, so a second load finds
 * nothing to refund.
 */
class RemovedSkillTuningRefundTest {

    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void tuningOnARemovedSkillIsRefundedOnceAndThenForgotten() {
        assertNull(MagicContent.get(ResourceLocation.fromNamespaceAndPath("magical", "fault_line")), "Fault Line is gone");
        CompoundTag tag = new PlayerMagicState().save();
        CompoundTag tuning = tag.getCompound("tuning");
        tuning.put("magical:fault_line", new MagicSkillTuning(2, 1, 0, 0, 1).save());
        tuning.put("magical:skyfall", MagicSkillTuning.DEFAULT.save());
        tag.put("tuning", tuning);

        PlayerMagicState loaded = PlayerMagicState.load(tag);
        assertEquals(1, loaded.takePendingTuningRefunds(), "the spent points on Fault Line come back; an empty entry refunds nothing");

        CompoundTag resaved = loaded.save();
        assertFalse(resaved.getCompound("tuning").contains("magical:fault_line"), "the dead entry is not written again");
        assertEquals(0, PlayerMagicState.load(resaved).takePendingTuningRefunds(), "a second round trip refunds nothing");
    }
}
