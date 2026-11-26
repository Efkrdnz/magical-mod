package com.efkrdnz.magical.magic.apex;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

class ErosionPlanTest {
    @Test
    void integrityStagesOrderBudgetAndRetryAreExact() {
        assertEquals(4.0D, ErosionPlan.integrity(-1), 0.0D);
        assertEquals(12.0D, ErosionPlan.integrity(1.5D), 0.0D);
        assertEquals(80.0D, ErosionPlan.integrity(50), 0.0D);
        assertEquals(5, ErosionPlan.crackStage(80, 40));
        ErosionPlan plan = new ErosionPlan();
        BlockPos near = new BlockPos(0, 0, 0);
        BlockPos far = new BlockPos(10, 0, 0);
        plan.add(far, 0, 10);
        plan.add(near, 0, 1);
        plan.expose(far, 4);
        plan.expose(near, 4);
        assertEquals(1, plan.advance(1, cell -> ErosionPlan.Result.CHANGED));
        assertEquals(1, plan.size(), "the far cell waits; it is not lost to the budget");
        assertEquals(0, plan.advance(1, cell -> ErosionPlan.Result.REFUSED));
        assertEquals(0, plan.advance(1, cell -> ErosionPlan.Result.REFUSED));
        assertEquals(0, plan.advance(1, cell -> ErosionPlan.Result.REFUSED));
        assertEquals(0, plan.size(), "a refusal is retried twice, then dropped");
    }
}
