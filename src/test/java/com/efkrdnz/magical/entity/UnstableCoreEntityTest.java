package com.efkrdnz.magical.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class UnstableCoreEntityTest {
    @Test
    void theSizeIsClampedOnTheWayIn() {
        assertEquals(1.0F, UnstableCoreEntity.clampSize(1.0F));
        assertEquals(3.5F, UnstableCoreEntity.clampSize(3.5F));
        assertEquals(UnstableCoreEntity.MIN_SIZE, UnstableCoreEntity.clampSize(0.0F));
        assertEquals(UnstableCoreEntity.MIN_SIZE, UnstableCoreEntity.clampSize(-4.0F));
        assertEquals(UnstableCoreEntity.MAX_SIZE, UnstableCoreEntity.clampSize(1000.0F));
        assertEquals(UnstableCoreEntity.DEFAULT_SIZE, UnstableCoreEntity.clampSize(Float.NaN));
    }
}
