package com.efkrdnz.magical.magic.apex;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ApexBudgetTest {
    @Test
    void refusedWorkConsumesNothingAndTheNextTickRefills() {
        ApexBudget budget = new ApexBudget(192);
        budget.refill(1);
        assertTrue(budget.take(96));
        assertTrue(budget.take(96));
        assertFalse(budget.take(1));
        assertEquals(0, budget.available());
        budget.refill(2);
        assertEquals(192, budget.available());
    }
}
