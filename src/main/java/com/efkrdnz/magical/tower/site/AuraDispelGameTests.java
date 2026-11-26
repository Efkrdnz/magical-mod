package com.efkrdnz.magical.tower.site;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.entity.MagicCircleEffectEntity;
import com.efkrdnz.magical.registry.MagicalEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * The aura in a live level: a ray aimed in from outside ends at the shell, a magic hit never lands on
 * a body inside it while a plain one does, and a body of magic inside it is gone within a tick or two
 * while one just outside lives on. The aura is one static, so the three run as one test, and it is
 * scoped to this test's own bounds ({@code TowerGuard.testAura}) because the tests around it run at
 * the same time.
 */
@GameTestHolder(MagicalMod.MODID)
@PrefixGameTestTemplate(false)
public final class AuraDispelGameTests {
    private static final float RADIUS = 1.5F;

    private AuraDispelGameTests() {}

    @GameTest(template = "unwaking_empty", timeoutTicks = 40, batch = "tower_aura")
    public static void theAuraUndoesMagicThatTouchesIt(GameTestHelper helper) {
        Vec3 centre = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(2, 1, 2)));
        AuraVolume aura = new AuraVolume(centre.x, centre.y, centre.z, RADIUS, RADIUS, 3.0F);
        TowerGuard.testAura(aura, helper.getBounds());
        try {
            Vec3 from = new Vec3(aura.x() + 2.4D, aura.y() + 1.0D, aura.z());
            Vec3 to = new Vec3(aura.x() - 2.4D, aura.y() + 1.0D, aura.z());
            Vec3 end = TowerGuard.clip(helper.getLevel(), from, to);
            helper.assertTrue(Math.abs(end.x - (aura.x() + RADIUS)) < 0.05D, "a ray must end where it meets the shell: " + end);
            Vec3 by = TowerGuard.clip(helper.getLevel(), from.add(0.0D, 0.0D, 2.0D), to.add(0.0D, 0.0D, 2.0D));
            helper.assertTrue(by.equals(to.add(0.0D, 0.0D, 2.0D)), "a ray that passes by must run its full length: " + by);

            Husk husk = helper.spawn(EntityType.HUSK, new BlockPos(2, 1, 2));
            husk.setNoAi(true);
            float full = husk.getHealth();
            husk.hurtServer(helper.getLevel(), helper.getLevel().damageSources().indirectMagic(husk, null), 6.0F);
            helper.assertTrue(husk.getHealth() == full, "a magic hit must not land inside the aura: " + husk.getHealth());
            husk.invulnerableTime = 0;
            husk.hurtServer(helper.getLevel(), helper.getLevel().damageSources().generic(), 6.0F);
            helper.assertTrue(husk.getHealth() < full, "a plain hit still lands inside the aura: " + husk.getHealth());
        } catch (RuntimeException e) {
            TowerGuard.testAura(null, null);
            throw e;
        }
        MagicCircleEffectEntity inside = helper.spawn(MagicalEntities.MAGIC_CIRCLE_EFFECT.get(), new BlockPos(2, 2, 2));
        MagicCircleEffectEntity outside = helper.spawn(MagicalEntities.MAGIC_CIRCLE_EFFECT.get(), new BlockPos(4, 2, 4));
        helper.runAfterDelay(3, () -> {
            boolean gone = inside.isRemoved();
            boolean kept = !outside.isRemoved();
            TowerGuard.testAura(null, null);
            helper.assertTrue(gone, "a body of magic touching the aura must be dispelled at once");
            helper.assertTrue(kept, "a body of magic clear of the aura must be left alone");
            helper.succeed();
        });
    }
}
