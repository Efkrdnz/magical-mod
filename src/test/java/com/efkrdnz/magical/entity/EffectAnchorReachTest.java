package com.efkrdnz.magical.entity;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.efkrdnz.magical.client.renderer.confluence.ConfluenceMotion;
import com.efkrdnz.magical.client.renderer.rift.ShardGeometry;
import org.junit.jupiter.api.Test;

/**
 * An effect's culling box is its entity's REACH, while what it draws is decided in a client class
 * the common entity cannot name. A REACH short of the drawing makes the effect vanish while part of
 * it is still on screen, so each is held here to the farthest thing its renderer draws.
 */
class EffectAnchorReachTest {
    @Test
    void theRiftShardCullsNoCloserThanTheTipOfItsCorona() {
        assertTrue(RiftShardEntity.REACH >= ShardGeometry.REACH);
        float splinter = (float) Math.hypot(ShardGeometry.SPLINTER_ORBIT, ShardGeometry.SPLINTER_RISE)
                + ShardGeometry.SPLINTER_SCALE * ShardGeometry.TOP + ShardGeometry.SPLINTER_FIN + ShardGeometry.BOB;
        assertTrue(RiftShardEntity.REACH >= splinter, "a splinter's corona reaches " + splinter);
    }

    @Test
    void theConfluenceCullsNoCloserThanItsFallsJetsOrShells() {
        assertTrue(ConfluenceEntity.REACH >= ConfluenceMotion.REACH);
        assertTrue(ConfluenceEntity.REACH >= ConfluenceMotion.JET_LENGTH);
        assertTrue(ConfluenceEntity.REACH >= ConfluenceMotion.SHELL_REACH * 1.08F);
    }
}
