package com.efkrdnz.magical.inscription;

import com.efkrdnz.magical.inscription.core.Charge;
import com.efkrdnz.magical.inscription.core.Run;
import com.efkrdnz.magical.inscription.core.Trigger;
import com.efkrdnz.magical.magic.service.SkillTargets;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

/** What is true of a holder now, as bits of {@link Trigger}. Only what the circuit has a contact for is asked. */
final class InscriptionInputs {
    private static final float LOW = 0.3F;
    private static final double ENEMY_REACH = 8.0D;
    private static final float FELL = 3.0F;
    private static final int FIRE_REACH = 3;
    private static final long DAY = 24000L;
    private static final long DUSK = 13000L;
    private static final long DAWN = 23000L;

    private InscriptionInputs() {
    }

    /** @param moments the momentary ones that have happened to this item since it was last asked */
    static int read(ServerPlayer holder, Run run, Charge charge, boolean button, int moments) {
        int bits = moments | Trigger.HELD.bit();
        bits |= button ? Trigger.BUTTON.bit() : 0;
        bits |= charge.switched() ? Trigger.SWITCH.bit() : 0;
        bits |= charge.pulled() ? 0 : Trigger.PIN.bit();
        bits |= holder.isShiftKeyDown() ? Trigger.SNEAK.bit() : 0;
        bits |= holder.onGround() ? 0 : Trigger.AIRBORNE.bit();
        bits |= holder.fallDistance > FELL ? Trigger.FALLING.bit() : 0;
        bits |= holder.getHealth() < holder.getMaxHealth() * LOW ? Trigger.LOW.bit() : 0;
        bits |= holder.isOnFire() ? Trigger.BURNING.bit() : 0;
        bits |= run.has(Trigger.WET) && holder.isInWaterOrRain() ? Trigger.WET.bit() : 0;
        bits |= run.has(Trigger.NIGHT) && isNight(holder.level()) ? Trigger.NIGHT.bit() : 0;
        bits |= run.has(Trigger.ENEMY) && nearest(holder, ENEMY_REACH) != null ? Trigger.ENEMY.bit() : 0;
        return bits;
    }

    /** What is true of a thing nobody holds. {@code body} is the thing itself, or null for a block. */
    static int loose(Site site, Run run, Charge charge, Entity body, int moments) {
        ServerLevel level = site.level();
        BlockPos pos = BlockPos.containing(site.at());
        int bits = moments;
        bits |= charge.switched() ? Trigger.SWITCH.bit() : 0;
        bits |= charge.pulled() ? 0 : Trigger.PIN.bit();
        bits |= run.has(Trigger.BURNING) && (body == null ? isFireNear(level, pos) : body.isOnFire() || body.isInLava()) ? Trigger.BURNING.bit() : 0;
        bits |= run.has(Trigger.WET) && (level.isRainingAt(pos) || level.getFluidState(pos).is(FluidTags.WATER)
                || body != null && body.isInWater()) ? Trigger.WET.bit() : 0;
        bits |= run.has(Trigger.NIGHT) && isNight(level) ? Trigger.NIGHT.bit() : 0;
        bits |= run.has(Trigger.ENEMY) && site.nearest(ENEMY_REACH) != null ? Trigger.ENEMY.bit() : 0;
        return bits;
    }

    private static boolean isFireNear(ServerLevel level, BlockPos pos) {
        for (BlockPos near : BlockPos.withinManhattan(pos, FIRE_REACH, FIRE_REACH, FIRE_REACH)) {
            if (level.getBlockState(near).is(BlockTags.FIRE)) {
                return true;
            }
        }
        return false;
    }

    static boolean isNight(Level level) {
        long time = level.getDayTime() % DAY;
        return !level.dimensionType().hasFixedTime() && time >= DUSK && time < DAWN;
    }

    /** The nearest hostile in sight, or null. */
    static LivingEntity nearest(ServerPlayer holder, double reach) {
        LivingEntity best = null;
        for (LivingEntity hostile : SkillTargets.hostilesWithin(holder.serverLevel(), holder, holder.position(), reach)) {
            boolean nearer = best == null || hostile.distanceToSqr(holder) < best.distanceToSqr(holder);
            if (nearer && holder.hasLineOfSight(hostile)) {
                best = hostile;
            }
        }
        return best;
    }
}
